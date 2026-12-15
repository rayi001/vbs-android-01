package com.example.venue_booking_app.ui

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.venue_booking_app.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.time.LocalDateTime

internal fun validateBookingTimes(start: String, end: String): Pair<LocalDateTime, LocalDateTime> {
    val from = try { LocalDateTime.parse(start.trim()) }
        catch (_: Exception) { error("Enter the start as YYYY-MM-DDTHH:MM.") }
    val to = try { LocalDateTime.parse(end.trim()) }
        catch (_: Exception) { error("Enter the end as YYYY-MM-DDTHH:MM.") }
    require(from.isAfter(LocalDateTime.now())) { "The booking must start in the future." }
    require(to.isAfter(from)) { "End time must be after start time." }
    return from to to
}

internal fun recurringBookingRequest(venueId: String, start: LocalDateTime, end: LocalDateTime,
    occurrences: Int, purpose: String, documentType: String, features: List<String>): RecurringBookingRequest {
    require(occurrences in 1..52) { "Choose between 1 and 52 weekly occurrences." }
    require(start.toLocalDate() == end.toLocalDate() && end.isAfter(start)) { "Recurring bookings must end later on the same day." }
    val timeFormat = java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss")
    return RecurringBookingRequest(venueId, start.toLocalDate().atStartOfDay().toString(),
        start.toLocalDate().plusWeeks(occurrences.toLong() - 1).atStartOfDay().toString(),
        start.format(timeFormat), end.format(timeFormat), start.dayOfWeek.value % 7,
        purpose.trim(), documentType, features)
}

@Composable
internal fun BookingEditorDialog(token: String, room: RoomResponse? = null,
    booking: BookingResponse? = null, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var start by remember { mutableStateOf(booking?.startTime?.take(16) ?: LocalDateTime.now().plusDays(1).withHour(9).withMinute(0).withSecond(0).withNano(0).toString()) }
    var end by remember { mutableStateOf(booking?.endTime?.take(16) ?: LocalDateTime.now().plusDays(1).withHour(10).withMinute(0).withSecond(0).withNano(0).toString()) }
    var activeTimeField by remember { mutableStateOf<BookingTimeField?>(null) }
    var purpose by remember { mutableStateOf(booking?.purpose.orEmpty()) }
    var documentType by remember { mutableStateOf(booking?.documentType ?: "General") }
    var types by remember { mutableStateOf(emptyList<String>()) }
    var expanded by remember { mutableStateOf(false) }
    var recurring by remember { mutableStateOf(false) }
    var weeks by remember { mutableStateOf("12") }
    var features by remember { mutableStateOf(emptySet<String>()) }
    var availableFeatures by remember { mutableStateOf(room?.features.orEmpty()) }
    var featureLoadFailed by remember { mutableStateOf(false) }
    var metadataLoading by remember { mutableStateOf(true) }
    var document by remember { mutableStateOf<Uri?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var complete by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { document = it }
    LaunchedEffect(Unit) {
        if (booking != null) {
            try {
                val response = RetrofitClient.api.getFeatures()
                response.requireSuccess()
                availableFeatures = response.body().orEmpty()
                val names = booking.requiredFeatures.orEmpty().split(",").map { it.trim() }
                features = availableFeatures.filter { it.name in names }.mapNotNull { it.id }.toSet()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                featureLoadFailed = true
                message = "Unable to load booking features. Close and reopen this form to try again."
            }
        }
        try {
            val response = RetrofitClient.api.getDocumentTypes()
            response.requireSuccess()
            types = response.body()?.asJsonArray?.filter { it.asJsonObject.get("isActive")?.asBoolean == true }
                ?.mapNotNull { it.asJsonObject.get("name")?.asString }.orEmpty()
            if (booking == null && types.isNotEmpty()) documentType = types.first()
        } catch (e: Exception) { if (e is CancellationException) throw e }
        finally { metadataLoading = false }
    }
    fun execute(checkOnly: Boolean) {
        if (busy || featureLoadFailed || metadataLoading) return
        val times = try {
            validateBookingTimes(start, end).also {
                if (!checkOnly) require(purpose.isNotBlank()) { "Enter the purpose of your booking." }
                if (recurring) {
                    require(it.first.toLocalDate() == it.second.toLocalDate()) { "Recurring bookings must start and end on the same day." }
                    require(weeks.toIntOrNull() in 1..52) { "Choose between 1 and 52 weekly occurrences." }
                }
            }
        } catch (e: Exception) { message = e.message; return }
        val venueId = room?.id ?: booking?.venueId
        if (venueId.isNullOrBlank() && (checkOnly || booking == null)) { message = "The venue ID is missing."; return }
        busy = true
        message = null
        scope.launch {
            try {
                val from = times.first.toString()
                val to = times.second.toString()
                if (checkOnly) {
                    val response = RetrofitClient.api.checkAvailability(AvailabilityRequest(venueId!!, from, to, features.toList()))
                    response.requireSuccess()
                    val result = requireNotNull(response.body()) { "Empty availability response." }
                    message = (if (result.isAvailable) "Available. " else "Unavailable. ") + result.reason.orEmpty()
                } else if (booking != null) {
                    val response = RetrofitClient.api.updateBooking(booking.id ?: booking.bookingId ?: error("Missing booking ID."),
                        "Bearer $token", UpdateBookingRequest(from, to, purpose.trim(), documentType, features.toList()))
                    response.requireSuccess()
                    message = "Booking updated."
                    complete = true
                } else if (recurring) {
                    val response = RetrofitClient.api.createRecurringBooking("Bearer $token", recurringBookingRequest(
                        venueId!!, times.first, times.second, weeks.toInt(), purpose, documentType, features.toList()))
                    response.requireSuccess()
                    val data = response.body()?.asJsonObject
                    val skipped = data?.get("skippedDates")?.asJsonArray?.joinToString("\n") { it.asString }.orEmpty()
                    message = "Created ${data?.get("totalBookingsCreated")?.asInt ?: 0} bookings." +
                        if (skipped.isBlank()) "" else "\nSkipped dates:\n$skipped"
                    complete = true
                } else {
                    var url: String? = null
                    document?.let { uri ->
                        val part = withContext(Dispatchers.IO) { readUploadPart(context, uri) }
                        val upload = RetrofitClient.api.uploadBookingDocument("Bearer $token", part)
                        upload.requireSuccess()
                        url = upload.body()?.asJsonObject?.get("documentUrl")?.asString ?: error("Upload returned no document URL.")
                    }
                    val response = RetrofitClient.api.createBooking("Bearer $token", CreateBookingRequest(
                        venueId!!, from, to, purpose.trim(), documentType, url, features.toList()))
                    response.requireSuccess()
                    message = "Booking submitted."
                    complete = true
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                message = e.message ?: "Unable to save booking."
            } finally { busy = false }
        }
    }
    AlertDialog(onDismissRequest = { if (!busy) { if (complete) onSaved() else onDismiss() } },
        title = { Text(if (booking == null) "Book ${room?.roomName}" else "Edit booking") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!complete) {
                    if (booking == null) {
                        val startDateTime = LocalDateTime.parse(start)
                        val endDateTime = LocalDateTime.parse(end)
                        BookingDateDropdownField(startDateTime.toLocalDate(), "Start date", enabled = !busy) { date ->
                            val endDate = endDateTime.toLocalDate()
                            start = date.atTime(startDateTime.toLocalTime()).toString()
                            if (endDate == startDateTime.toLocalDate() || endDate.isBefore(date)) {
                                end = date.atTime(endDateTime.toLocalTime()).toString()
                            }
                            message = null
                        }
                        PickerValueField(
                            value = formatBookingSlotForDisplay(startDateTime.toLocalTime()),
                            label = "Start time",
                            enabled = !busy,
                            onClick = { activeTimeField = BookingTimeField.Start }
                        )
                        BookingDateDropdownField(endDateTime.toLocalDate(), "End date", enabled = !busy) { date ->
                            end = date.atTime(endDateTime.toLocalTime()).toString()
                            message = null
                        }
                        PickerValueField(
                            value = formatBookingSlotForDisplay(endDateTime.toLocalTime()),
                            label = "End time",
                            enabled = !busy,
                            onClick = { activeTimeField = BookingTimeField.End }
                        )
                    } else {
                        Text("Use local date and time: YYYY-MM-DDTHH:MM")
                        OutlinedTextField(start, { start = it; message = null }, label = { Text("Start") }, enabled = !busy, singleLine = true)
                        OutlinedTextField(end, { end = it; message = null }, label = { Text("End") }, enabled = !busy, singleLine = true)
                    }
                    OutlinedTextField(purpose, { purpose = it }, label = { Text("Purpose") }, enabled = !busy)
                    Box {
                        OutlinedButton(enabled = !busy, onClick = { expanded = true }) { Text("Type: $documentType") }
                        DropdownMenu(expanded, { expanded = false }) {
                            (types + documentType).distinct().forEach { type ->
                                DropdownMenuItem(text = { Text(type) }, onClick = { documentType = type; expanded = false })
                            }
                        }
                    }
                    availableFeatures.forEach { feature ->
                            feature.id?.let { id ->
                                Row {
                                    Checkbox(id in features, enabled = !busy, onCheckedChange = { features = if (it) features + id else features - id })
                                    Text(feature.name.orEmpty(), Modifier.padding(top = 12.dp))
                                }
                            }
                    }
                    if (booking == null) {
                        Row {
                            Checkbox(recurring, enabled = !busy, onCheckedChange = { recurring = it })
                            Text("Repeat weekly", Modifier.padding(top = 12.dp))
                        }
                        if (recurring) OutlinedTextField(weeks, { weeks = it }, label = { Text("Occurrences (1–52)") }, enabled = !busy, singleLine = true)
                        else OutlinedButton(enabled = !busy, onClick = { picker.launch(arrayOf("application/pdf", "text/*", "application/msword", "application/vnd.openxmlformats-officedocument.wordprocessingml.document")) }) {
                            Text(if (document == null) "Attach document (optional)" else "Replace attached document")
                        }
                    }
                    if (booking == null) OutlinedButton(enabled = !busy, onClick = { execute(true) }) { Text("Check availability") }
                }
                message?.let { Text(it) }
            }
        }, confirmButton = {
            TextButton(enabled = !busy && !metadataLoading && !featureLoadFailed, onClick = { if (complete) onSaved() else execute(false) }) {
                Text(if (complete) "Done" else if (metadataLoading) "Loading..." else if (busy) "Saving..." else "Submit")
            }
        }, dismissButton = { if (!complete) TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } })

    activeTimeField?.let { field ->
        val isStart = field == BookingTimeField.Start
        val dateTime = LocalDateTime.parse(if (isStart) start else end)
        BookingTimePickerDialog(
            title = if (isStart) "Select start time" else "Select end time",
            selectedTime = dateTime.toLocalTime(),
            onTimeSelected = { time ->
                val updated = dateTime.toLocalDate().atTime(time).toString()
                if (isStart) start = updated else end = updated
                message = null
                activeTimeField = null
            },
            onDismiss = { activeTimeField = null }
        )
    }
}

internal fun readUploadPart(context: android.content.Context, uri: Uri): MultipartBody.Part {
    val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
        if (it.moveToFirst()) it.getString(0) else null
    } ?: "document"
    val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
        val output = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            require(output.size() + count <= 10 * 1024 * 1024) { "Choose a file smaller than 10 MB." }
            output.write(buffer, 0, count)
        }
        require(output.size() > 0) { "The selected file is empty." }
        output.toByteArray()
    } ?: error("Unable to open the selected document.")
    return MultipartBody.Part.createFormData("file", name,
        bytes.toRequestBody((context.contentResolver.getType(uri) ?: "application/octet-stream").toMediaType()))
}
