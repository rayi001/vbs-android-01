package com.example.venue_booking_app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.venue_booking_app.RetrofitClient
import com.google.gson.JsonObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun csvCell(value: String): String = "\"${value.replace("\"", "\"\"")}\""

@Composable
internal fun AdminReportsPanel(token: String) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var report by remember { mutableStateOf<JsonObject?>(null) }
    var statistics by remember { mutableStateOf<JsonObject?>(null) }
    var health by remember { mutableStateOf<JsonObject?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var remind by remember { mutableStateOf(false) }
    suspend fun refresh() {
        busy = true
        message = null
        try {
            val stats = RetrofitClient.api.getAdminResource("api/Booking/statistics", "Bearer $token")
            stats.requireSuccess(); statistics = stats.body()?.asJsonObject
            val utilization = RetrofitClient.api.getAdminResource("api/Booking/utilization-report", "Bearer $token")
            utilization.requireSuccess(); report = utilization.body()?.asJsonObject
            val status = RetrofitClient.api.getAdminResource("api/Health", "Bearer $token")
            if (status.code() == 503) {
                health = runCatching { com.google.gson.JsonParser.parseString(status.errorBody()?.string()).asJsonObject }.getOrNull()
            } else { status.requireSuccess(); health = status.body()?.asJsonObject }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            message = e.message ?: "Unable to load reports."
        } finally { busy = false }
    }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        val snapshot = report
        if (uri != null && snapshot != null) scope.launch {
            try {
                val rows = snapshot.getAsJsonArray("roomUtilization")
                val columns = listOf("venueName", "venueCode", "location", "capacity", "totalBookings", "totalHoursBooked", "utilizationPercentage")
                val csv = buildString {
                    appendLine("Room,Code,Location,Capacity,Bookings,Hours,Utilization (%)")
                    rows?.forEach { element -> appendLine(columns.joinToString(",") { csvCell(element.asJsonObject.field(it)) }) }
                }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(csv) }
                        ?: error("Unable to save report.")
                }
                message = "Report saved."
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                message = e.message
            }
        }
    }
    LaunchedEffect(token) { refresh() }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Reports & system health", style = MaterialTheme.typography.titleLarge)
        OutlinedButton(enabled = !busy, onClick = { remind = true }) { Text("Send upcoming booking reminders") }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(enabled = !busy, onClick = { scope.launch { refresh() } }) { Text("Refresh") }
            OutlinedButton(enabled = !busy && report != null, onClick = { save.launch("venue-utilization.csv") }) { Text("Save CSV") }
        }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            statistics?.let { stats -> item {
                ReportCard("Booking totals", listOf("Total" to stats.field("totalBookings"), "Pending" to stats.field("pendingBookings"),
                    "Confirmed" to stats.field("confirmedBookings"), "Cancelled" to stats.field("cancelledBookings"), "Active rooms" to stats.field("activeVenues")))
            } }
            report?.let { data ->
                item { ReportCard("Utilization", listOf("Average utilization (%)" to data.field("overallAverageUtilizationPercentage"),
                    "Peak hour" to data.field("busiestPeakHour"), "Cancellation rate (%)" to data.field("overallCancellationRatePercentage"))) }
                data.getAsJsonArray("roomUtilization")?.forEach { element ->
                    val row = element.asJsonObject
                    item { ReportCard("${row.field("venueName")} (${row.field("venueCode")})", listOf("Location" to row.field("location"),
                        "Bookings" to row.field("totalBookings"), "Hours booked" to row.field("totalHoursBooked"), "Utilization (%)" to row.field("utilizationPercentage"))) }
                }
                data.getAsJsonArray("peakHours")?.forEach { element ->
                    val row = element.asJsonObject
                    item { Text("${row.field("hourSlot")}: ${row.field("bookingCount")} bookings (${row.field("percentageOfTotalBookings")}%)") }
                }
            }
            health?.let { status ->
                item { ReportCard("System health", listOf("Status" to status.field("status"), "Checked at" to status.field("timestamp"))) }
                status.getAsJsonObject("services")?.entrySet()?.forEach { service ->
                    val data = service.value.asJsonObject
                    item { ReportCard(service.key, listOf("Status" to data.field("status"), "Description" to data.field("description"), "Duration (ms)" to data.field("durationMs"))) }
                }
            }
        }
    }
    if (remind) AlertDialog(onDismissRequest = { if (!busy) remind = false },
        title = { Text("Send upcoming reminders?") }, text = { Text("Send email reminders for eligible upcoming bookings?") }, confirmButton = {
            TextButton(enabled = !busy, onClick = {
                busy = true
                scope.launch {
                    try {
                        val response = RetrofitClient.api.sendUpcomingReminders("Bearer $token")
                        response.requireSuccess(); message = response.body().actionMessage("Upcoming reminders processed.")
                        remind = false
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        remind = false; message = e.message
                    } finally { busy = false }
                }
            }) { Text(if (busy) "Sending..." else "Send") }
        }, dismissButton = { TextButton(enabled = !busy, onClick = { remind = false }) { Text("Cancel") } })
}

@Composable
private fun ReportCard(title: String, rows: List<Pair<String, String>>) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            rows.forEach { (label, value) -> Text("$label: ${value.ifBlank { "—" }}") }
        }
    }
}
