package com.example.venue_booking_app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.venue_booking_app.RetrofitClient
import com.google.gson.JsonObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
internal fun DailyAvailabilityScreen(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    var rooms by remember { mutableStateOf(emptyList<JsonObject>()) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    suspend fun refresh() {
        val parsed = runCatching { LocalDate.parse(date) }.getOrNull()
        if (parsed == null) { message = "Enter a date as YYYY-MM-DD."; return }
        busy = true; message = null
        try {
            val response = RetrofitClient.api.getDailyAvailability(parsed.toString())
            response.requireSuccess()
            rooms = response.body()?.asJsonObject?.getAsJsonArray("venues")?.map { it.asJsonObject }.orEmpty()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            message = e.message ?: "Unable to load availability."
            rooms = emptyList()
        } finally { busy = false }
    }
    LaunchedEffect(Unit) { refresh() }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ScreenHeader("Daily availability", onBack)
        OutlinedTextField(date, { date = it }, enabled = !busy, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedButton(enabled = !busy, onClick = { scope.launch { refresh() } }) { Text("Load availability") }
        OutlinedTextField(query, { query = it }, label = { Text("Search room or location") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Text("Hourly slots are a guide. Check your exact times before booking.")
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        val visible = rooms.filter { room -> listOf("venueName", "venueCode", "location").any { room.field(it).contains(query.trim(), true) } }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (visible.isEmpty() && !busy && message == null) item { Text("No matching rooms.") }
            visible.forEach { room -> item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${room.field("venueName")} (${room.field("venueCode")})", style = MaterialTheme.typography.titleMedium)
                        Text("${room.field("location")} · ${room.field("capacity")} people")
                        Text("${room.field("availableSlots")} / ${room.field("totalSlots")} hourly slots available (${room.field("availabilityPercentage")}%)")
                        room.getAsJsonArray("hourlySlots")?.forEach { element ->
                            val slot = element.asJsonObject
                            Text("${slot.field("slotLabel")}: ${slot.field("statusReason")}")
                        }
                    }
                }
            } }
        }
    }
}
