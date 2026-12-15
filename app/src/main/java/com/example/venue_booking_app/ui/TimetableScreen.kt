package com.example.venue_booking_app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.venue_booking_app.RetrofitClient
import com.example.venue_booking_app.RoomResponse
import com.google.gson.JsonObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun JsonObject.field(name: String): String = get(name)?.takeUnless { it.isJsonNull }?.asString.orEmpty()

@Composable
internal fun TimetableScreen(token: String, isAdmin: Boolean, onBack: () -> Unit) {
    val canReviewImports = isAdmin && token.isNotBlank()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember(canReviewImports) { mutableStateOf(0) }
    var entries by remember { mutableStateOf(emptyList<JsonObject>()) }
    var requests by remember { mutableStateOf(emptyList<JsonObject>()) }
    var rooms by remember { mutableStateOf(emptyList<RoomResponse>()) }
    var venueId by remember { mutableStateOf<String?>(null) }
    var roomMenu by remember { mutableStateOf(false) }
    var format by remember { mutableStateOf("ics") }
    var formatMenu by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var review by remember { mutableStateOf<Pair<JsonObject, String>?>(null) }
    var notes by remember { mutableStateOf("") }
    suspend fun refresh() {
        busy = true
        message = null
        try {
            if (tab == 0) {
                val response = RetrofitClient.api.getTimetable()
                response.requireSuccess()
                entries = response.body()?.asJsonArray?.map { it.asJsonObject }.orEmpty()
                val roomResponse = RetrofitClient.api.getRooms()
                roomResponse.requireSuccess()
                rooms = roomResponse.body().orEmpty()
            } else if (canReviewImports) {
                val response = RetrofitClient.api.getAdminImportRequests("Bearer $token")
                response.requireSuccess()
                requests = response.body()?.asJsonArray?.map { it.asJsonObject }.orEmpty()
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            message = e.message ?: "Unable to load timetable."
        } finally { busy = false }
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) {
            busy = true
            scope.launch {
                try {
                    val response = RetrofitClient.api.exportTimetable(format, venueId)
                    response.requireSuccess()
                    withContext(Dispatchers.IO) {
                        requireNotNull(response.body()) { "Empty export response." }.use { body ->
                            context.contentResolver.openOutputStream(uri)?.use { output ->
                                body.byteStream().use { it.copyTo(output) }
                            } ?: error("Unable to save the export.")
                        }
                    }
                    message = "Timetable saved."
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    message = e.message ?: "Export failed."
                } finally { busy = false }
            }
        }
    }
    LaunchedEffect(tab, token) { refresh() }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ScreenHeader("Timetables", onBack)
        TabRow(tab) {
            Tab(tab == 0, { tab = 0 }, text = { Text("Schedule & export") })
            if (canReviewImports) Tab(tab == 1, { tab = 1 }, text = { Text("Import approvals") })
        }
        OutlinedButton(enabled = !busy, onClick = { scope.launch { refresh() } }) { Text("Refresh") }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        message?.let { Text(it) }
        if (tab == 0) {
            Box {
                OutlinedButton(enabled = !busy, onClick = { roomMenu = true }) { Text(rooms.firstOrNull { it.id == venueId }?.roomName ?: "All rooms") }
                DropdownMenu(roomMenu, { roomMenu = false }) {
                    DropdownMenuItem(text = { Text("All rooms") }, onClick = { venueId = null; roomMenu = false })
                    rooms.forEach { room -> DropdownMenuItem(text = { Text(room.roomName) }, onClick = { venueId = room.id; roomMenu = false }) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box {
                    OutlinedButton(enabled = !busy, onClick = { formatMenu = true }) { Text(format.uppercase()) }
                    DropdownMenu(formatMenu, { formatMenu = false }) {
                        listOf("ics", "csv", "pdf", "html", "txt").forEach { value ->
                            DropdownMenuItem(text = { Text(value.uppercase()) }, onClick = { format = value; formatMenu = false })
                        }
                    }
                }
                Button(enabled = !busy, onClick = { export.launch("timetable.$format") }) { Text("Save export") }
            }
            OutlinedTextField(query, { query = it }, label = { Text("Search course or lecturer") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            val visible = entries.filter { (venueId == null || it.field("venueId") == venueId) &&
                listOf("courseCode", "lecturerName", "description", "venueName").any { key -> it.field(key).contains(query.trim(), true) } }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (visible.isEmpty() && !busy) item { Text("No matching timetable entries.") }
                items(visible) { entry ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${entry.field("courseCode")} · ${entry.field("venueName")}", style = MaterialTheme.typography.titleMedium)
                            Text("${entry.field("dayOfWeek")} ${entry.field("startTime")} – ${entry.field("endTime")}")
                            Text(entry.field("lecturerName"))
                            Text(entry.field("description"))
                        }
                    }
                }
            }
        } else if (canReviewImports) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (requests.isEmpty() && !busy) item { Text("No import requests.") }
                items(requests) { request ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(request.field("fileName"), style = MaterialTheme.typography.titleMedium)
                            Text("${request.field("lecturerName")} · ${request.field("lecturerEmail")}")
                            Text("${request.field("status")} · ${request.field("requestedAt")}")
                            Text("${request.field("importedRows")} entries · ${request.field("generatedBookings")} bookings")
                            if (request.field("adminNotes").isNotBlank()) Text(request.field("adminNotes"))
                            if (request.field("status").equals("Pending", true)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(enabled = !busy, onClick = { review = request to "approve"; notes = "" }) { Text("Approve") }
                                OutlinedButton(enabled = !busy, onClick = { review = request to "reject"; notes = "" }) { Text("Reject") }
                            }
                        }
                    }
                }
            }
        }
    }
    review?.takeIf { canReviewImports }?.let { (request, action) ->
        AlertDialog(onDismissRequest = { if (!busy) review = null }, title = { Text(if (action == "approve") "Approve import?" else "Reject import?") },
            text = { Column {
                Text(if (action == "approve") "This imports the timetable and creates reservations for ${request.field("lecturerName")}." else "Enter an optional explanation.")
                if (action == "reject") OutlinedTextField(notes, { notes = it }, enabled = !busy, label = { Text("Notes") })
            } }, confirmButton = {
                TextButton(enabled = !busy, onClick = {
                    busy = true
                    scope.launch {
                        try {
                            val response = RetrofitClient.api.reviewTimetableImport(request.field("id"), action, "Bearer $token", mapOf("notes" to notes))
                            response.requireSuccess()
                            review = null
                            refresh()
                            message = if (action == "approve") "Import approved and processed." else "Import rejected."
                        } catch (e: Exception) {
                            if (e is CancellationException) throw e
                            review = null
                            message = e.message ?: "Unable to review request."
                        } finally { busy = false }
                    }
                }) { Text("Confirm") }
            }, dismissButton = { TextButton(enabled = !busy, onClick = { review = null }) { Text("Cancel") } })
    }
}
