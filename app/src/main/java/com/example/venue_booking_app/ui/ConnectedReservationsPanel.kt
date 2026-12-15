package com.example.venue_booking_app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.venue_booking_app.RetrofitClient
import com.example.venue_booking_app.RoomResponse
import com.google.gson.JsonParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

fun reservationActions(status: String): List<String> = when (status.lowercase()) {
    "pending" -> listOf("Confirm", "Reject")
    "confirmed" -> listOf("Reallocate", "Unconfirm (Cancel)")
    else -> listOf("Re-Confirm")
}

@Composable
fun ConnectedReservationsPanel(token: String) {
    val scope = rememberCoroutineScope()
    var reservations by remember(token) { mutableStateOf(emptyList<AdminReservation>()) }
    var loading by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var message by remember(token) { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All") }
    var selected by remember { mutableStateOf<AdminReservation?>(null) }
    var action by remember { mutableStateOf("") }
    var comment by remember { mutableStateOf("") }
    var rooms by remember { mutableStateOf(emptyList<RoomResponse>()) }
    var roomId by remember { mutableStateOf("") }
    var roomsLoading by remember { mutableStateOf(false) }
    var dialogError by remember { mutableStateOf<String?>(null) }
    val authorization = "Bearer ${token.removePrefix("Bearer ").trim()}"

    suspend fun refresh() {
        loading = true
        message = null
        try {
            check(token.isNotBlank()) { "Sign in again to load reservations." }
            val response = RetrofitClient.api.getAllReservations(authorization)
            check(response.isSuccessful) { adminApiError(response) }
            reservations = parseAdminReservations(checkNotNull(response.body()) { "Empty response from server." })
        } catch (e: CancellationException) { throw e
        } catch (e: Exception) { message = e.message ?: "Unable to load reservations." }
        finally { loading = false }
    }

    LaunchedEffect(token) { refresh() }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("All Reservations", style = MaterialTheme.typography.titleLarge)
        Text("${reservations.size} total  |  ${reservations.count { it.status.equals("Pending", true) }} pending  |  ${reservations.count { it.status.equals("Confirmed", true) }} confirmed")
        OutlinedTextField(query, { query = it }, label = { Text("Search user, room or purpose") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        var filtersExpanded by remember { mutableStateOf(false) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box {
                OutlinedButton(onClick = { filtersExpanded = true }) { Text("Status: $filter") }
                DropdownMenu(filtersExpanded, { filtersExpanded = false }) {
                    listOf("All", "Pending", "Confirmed", "Cancelled", "Rejected").forEach { status ->
                        DropdownMenuItem(text = { Text(status) }, onClick = { filter = status; filtersExpanded = false })
                    }
                }
            }
            OutlinedButton(onClick = { scope.launch { refresh() } }, enabled = !loading && !saving) { Text("Refresh") }
        }
        if (loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        val visible = reservations.filter {
            (filter == "All" || it.status.equals(filter, true)) &&
                listOf(it.userName, it.userEmail, it.venueName, it.venueCode, it.purpose).any { field -> field.contains(query.trim(), true) }
        }
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (visible.isEmpty() && !loading) item { Text(if (message == null) "No matching reservations." else "Use Refresh to try again.") }
            items(visible, key = { it.id }) { booking ->
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(booking.userName, style = MaterialTheme.typography.titleMedium)
                        Text(booking.userEmail, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${booking.venueName} (${booking.venueCode})  |  ${booking.location}")
                        Text("Start: ${booking.startTime}\nEnd: ${booking.endTime}")
                        Text("${booking.type}  |  ${booking.purpose}")
                        AdminBadge(booking.status, when (booking.status.lowercase()) { "confirmed" -> AdminSuccess; "pending" -> AdminWarning; else -> AdminDanger })
                        reservationActions(booking.status).forEach { label ->
                            OutlinedButton(enabled = !saving && !loading, colors = ButtonDefaults.outlinedButtonColors(contentColor = when (label) { "Confirm", "Re-Confirm" -> AdminSuccess; "Reject", "Unconfirm (Cancel)" -> AdminDanger; else -> MaterialTheme.colorScheme.primary }), modifier = Modifier.fillMaxWidth(), onClick = {
                                selected = booking
                                action = label
                                comment = ""
                                roomId = ""
                                rooms = emptyList()
                                dialogError = null
                                if (label == "Reallocate") scope.launch {
                                    roomsLoading = true
                                    try {
                                        val response = RetrofitClient.api.getRooms()
                                        check(response.isSuccessful) { "Unable to load rooms (HTTP ${response.code()})." }
                                        rooms = response.body().orEmpty().filter { it.id != null && it.id != booking.venueId && !it.isUnderMaintenance }
                                    } catch (e: CancellationException) { throw e
                                    } catch (e: Exception) { dialogError = e.message }
                                    finally { roomsLoading = false }
                                }
                            }) { Text(label) }
                        }
                    }
                }
            }
        }
    }
    selected?.let { booking ->
        val needsComment = action in listOf("Reject", "Reallocate", "Unconfirm (Cancel)")
        AlertDialog(
            onDismissRequest = { if (!saving) selected = null },
            title = { Text(action) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${booking.userName}  |  ${booking.venueName}\n${booking.startTime}  |  ${booking.endTime}")
                    if (action == "Reallocate") {
                        var expanded by remember { mutableStateOf(false) }
                        Box {
                            OutlinedButton(onClick = { expanded = true }, enabled = !roomsLoading && !saving) {
                                Text(rooms.find { it.id == roomId }?.roomName ?: if (roomsLoading) "Loading rooms..." else "Select destination room")
                            }
                            DropdownMenu(expanded, { expanded = false }) {
                                rooms.forEach { room ->
                                    DropdownMenuItem(text = { Text("${room.roomName} (${room.roomCode})  |  ${room.capacity} seats  |  ${room.location}") }, onClick = { roomId = room.id.orEmpty(); expanded = false })
                                }
                            }
                        }
                        if (!roomsLoading && rooms.isEmpty()) Text("No alternative active rooms available.")
                    }
                    OutlinedTextField(comment, { comment = it }, enabled = !saving, label = { Text(if (needsComment) "Reason / admin comment (required)" else "Approval notes (optional)") })
                    dialogError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    if (saving) LinearProgressIndicator(Modifier.fillMaxWidth())
                }
            },
            dismissButton = { TextButton(enabled = !saving, onClick = { selected = null }) { Text("Back") } },
            confirmButton = {
                TextButton(enabled = !saving && (!needsComment || comment.isNotBlank()) && (action != "Reallocate" || roomId.isNotBlank()), onClick = {
                    saving = true
                    dialogError = null
                    scope.launch {
                        try {
                            val endpoint = when (action) {
                                "Reject" -> "reject"
                                "Reallocate" -> "reallocate"
                                "Unconfirm (Cancel)" -> "cancel-with-comment"
                                else -> "approve"
                            }
                            val body = when (endpoint) {
                                "reject" -> mapOf("reason" to comment.trim())
                                "reallocate" -> mapOf("newVenueId" to roomId, "comment" to comment.trim())
                                "cancel-with-comment" -> mapOf("comment" to comment.trim())
                                else -> mapOf("notes" to comment.trim())
                            }
                            val response = RetrofitClient.api.manageReservation(booking.id, endpoint, authorization, body)
                            check(response.isSuccessful) { adminApiError(response) }
                            selected = null
                            refresh()
                            if (message != null) message = "Change saved. Refresh failed: $message"
                        } catch (e: CancellationException) { throw e
                        } catch (e: Exception) { dialogError = e.message ?: "Unable to save reservation." }
                        finally { saving = false }
                    }
                }) { Text(if (saving) "Saving..." else action) }
            }
        )
    }
}

internal fun adminApiError(response: retrofit2.Response<*>): String {
    if (response.code() == 401) return "Your session has expired. Sign in again."
    if (response.code() == 403) return "Administrator permission is required."
    val body = response.errorBody()?.string()
    return runCatching { val error = JsonParser.parseString(body); if (error.isJsonPrimitive) error.asString else error.asJsonObject.get("message").asString }.getOrNull()
        ?: "Admin request failed (HTTP ${response.code()})."
}
