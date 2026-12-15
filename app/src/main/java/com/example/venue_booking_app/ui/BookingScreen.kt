package com.example.venue_booking_app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import com.example.venue_booking_app.RetrofitClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.venue_booking_app.BookingResponse
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

@Composable
fun BookingsScreen(
    bookings: List<BookingResponse>,
    isLoading: Boolean,
    errorMessage: String? = null,
    onBackClick: () -> Unit,
    token: String = "",
    onRefresh: () -> Unit = {}
) {
    var selected by remember { mutableStateOf<BookingResponse?>(null) }
    var editing by remember { mutableStateOf<BookingResponse?>(null) }
    var reminder by remember { mutableStateOf<BookingResponse?>(null) }
    var actionNotice by remember { mutableStateOf<String?>(null) }
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All") }
    var cancelling by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var errorDialogMessage by remember {
        mutableStateOf<String?>(null)
    }

    LaunchedEffect(errorMessage) {
        errorDialogMessage = errorMessage
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .padding(16.dp)
    ) {
        ScreenHeader(
            title = "My Bookings",
            onBackClick = onBackClick
        )

        Spacer(
            modifier = Modifier.height(18.dp)
        )

        TextButton(onClick = onRefresh, enabled = !isLoading && !cancelling) { Text("Refresh bookings") }
        actionNotice?.let { Text(it, color = AppColors.Muted) }
        OutlinedTextField(search, { search = it }, label = { Text("Search room or purpose") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        var filterMenu by remember { mutableStateOf(false) }
        Box {
            TextButton(onClick = { filterMenu = true }) { Text("Status: $filter") }
            DropdownMenu(filterMenu, { filterMenu = false }) {
                (listOf("All") + bookings.map { it.displayStatus }.distinct()).forEach { status ->
                    DropdownMenuItem(text = { Text(status) }, onClick = { filter = status; filterMenu = false })
                }
            }
        }

        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = AppColors.PrimaryLight
                )
            }
            return@Column
        }

        if (bookings.isEmpty()) {
            Text(
                text = errorMessage ?: "You have no bookings.",
                color = if (errorMessage == null) {
                    AppColors.Muted
                } else {
                    AppColors.DangerText
                }
            )
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(bookings.filter { (filter == "All" || it.displayStatus == filter) &&
                listOf(it.roomName, it.purpose.orEmpty()).any { text -> text.contains(search.trim(), true) } }) { booking ->
                BookingCard(booking = booking, onCancel = if (token.isNotBlank() &&
                    !booking.id.orEmpty().ifBlank { booking.bookingId.orEmpty() }.isBlank() &&
                    booking.displayStatus.lowercase() in listOf("pending", "confirmed", "approved")) {
                    { selected = booking }
                } else null, onEdit = if (token.isNotBlank() &&
                    !(booking.id ?: booking.bookingId).isNullOrBlank() &&
                    booking.displayStatus.lowercase() in listOf("pending", "confirmed", "approved")) {
                    { editing = booking }
                } else null, onReminder = if (token.isNotBlank() &&
                    !(booking.id ?: booking.bookingId).isNullOrBlank() && booking.displayStatus.equals("Confirmed", true)) {
                    { reminder = booking }
                } else null)
            }
        }
    }

    editing?.let { booking ->
        BookingEditorDialog(token = token, booking = booking, onDismiss = { editing = null },
            onSaved = { editing = null; onRefresh() })
    }
    reminder?.let { booking ->
        AlertDialog(onDismissRequest = { if (!cancelling) reminder = null }, title = { Text("Send booking reminder?") },
            text = { Text("Send an email reminder for ${booking.roomName}?") }, confirmButton = {
                TextButton(enabled = !cancelling, onClick = {
                    cancelling = true
                    scope.launch {
                        try {
                            val response = RetrofitClient.api.sendBookingReminder(booking.id ?: booking.bookingId!!, "Bearer $token")
                            response.requireSuccess(); actionNotice = response.body().actionMessage("Reminder sent.")
                            reminder = null
                        } catch (e: Exception) {
                            if (e is CancellationException) throw e
                            reminder = null; errorDialogMessage = e.message
                        } finally { cancelling = false }
                    }
                }) { Text(if (cancelling) "Sending..." else "Send") }
            }, dismissButton = { TextButton(enabled = !cancelling, onClick = { reminder = null }) { Text("Cancel") } })
    }
    selected?.let { booking ->
        AlertDialog(onDismissRequest = { if (!cancelling) selected = null },
            title = { Text("Cancel booking?") },
            text = { Text("Cancel your reservation for ${booking.roomName} on ${formatBookingDate(booking.startTime)}?") },
            confirmButton = {
                TextButton(enabled = !cancelling, onClick = {
                    cancelling = true
                    scope.launch {
                        try {
                            val response = RetrofitClient.api.cancelMyBooking(
                                booking.id.orEmpty().ifBlank { booking.bookingId.orEmpty() }, "Bearer $token")
                            response.requireSuccess()
                            selected = null
                            onRefresh()
                        } catch (e: Exception) {
                            if (e is CancellationException) throw e
                            selected = null
                            errorDialogMessage = e.message ?: "Unable to cancel booking."
                        } finally { cancelling = false }
                    }
                }) { Text(if (cancelling) "Cancelling..." else "Cancel booking") }
            }, dismissButton = {
                TextButton(enabled = !cancelling, onClick = { selected = null }) { Text("Keep booking") }
            })
    }

    AppErrorDialog(
        title = "Bookings error",
        message = errorDialogMessage,
        onDismiss = {
            errorDialogMessage = null
        }
    )
}

@Composable
fun ScreenHeader(
    title: String,
    onBackClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement =
            Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            color = AppColors.Text,
            fontSize = 25.sp
        )

        TextButton(
            onClick = onBackClick
        ) {
            Text("Back")
        }
    }
}

@Composable
private fun BookingCard(
    booking: BookingResponse,
    onCancel: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onReminder: (() -> Unit)? = null
) {
    val uriHandler = LocalUriHandler.current
    var mediaError by remember { mutableStateOf<String?>(null) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.Surface
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = booking.roomName,
                        color = AppColors.Text,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    booking.location?.takeIf { it.isNotBlank() }?.let {
                        Text(
                            text = it,
                            color = AppColors.Muted,
                            fontSize = 14.sp
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = statusColor(booking.displayStatus).copy(alpha = 0.16f)
                ) {
                    Text(
                        text = booking.displayStatus,
                        color = statusColor(booking.displayStatus),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(
                            horizontal = 12.dp,
                            vertical = 6.dp
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BookingInfoBlock(
                    label = "Date",
                    value = formatBookingDate(booking.startTime),
                    modifier = Modifier.weight(1f)
                )
                BookingInfoBlock(
                    label = "Time",
                    value = formatBookingTimeRange(
                        booking.startTime,
                        booking.endTime
                    ),
                    modifier = Modifier.weight(1f)
                )
            }

            if (!booking.purpose.isNullOrBlank()) {
                BookingDetailRow(
                    label = "Purpose",
                    value = booking.purpose
                )
            }
            booking.documentUrl?.takeIf { it.isNotBlank() }?.let { url ->
                TextButton(onClick = {
                    try { uriHandler.openUri(apiMediaUrl(url)) }
                    catch (e: Exception) { mediaError = "Unable to open the attached document." }
                }) { Text("Open attached document") }
            }
            mediaError?.let { Text(it, color = AppColors.DangerText) }
            onCancel?.let { action ->
                OutlinedButton(onClick = action) { Text("Cancel booking") }
            }
            onEdit?.let { action ->
                OutlinedButton(onClick = action) { Text("Edit booking") }
            }
            onReminder?.let { action -> OutlinedButton(onClick = action) { Text("Send reminder") } }
        }
    }
}

@Composable
private fun BookingInfoBlock(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = AppColors.Input
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                color = AppColors.Muted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = value,
                color = AppColors.Text,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun BookingDetailRow(
    label: String,
    value: String
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            color = AppColors.Muted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = value,
            color = AppColors.Muted,
            fontSize = 14.sp
        )
    }
}

private fun statusColor(status: String): Color {
    return when (status.lowercase()) {
        "approved", "confirmed", "accepted" -> AppColors.SuccessText
        "pending" -> AppColors.WarningText
        "cancelled", "canceled", "rejected" -> AppColors.DangerText
        else -> AppColors.PrimaryLight
    }
}

private fun formatBookingDate(value: String?): String {
    val date = parseDateTime(value)?.toLocalDate()
        ?: value?.substringBefore("T")?.let { parseDate(it) }

    return date?.format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
        ?: "Date unavailable"
}

private fun formatBookingTimeRange(
    startTime: String?,
    endTime: String?
): String {
    val start = parseDateTime(startTime)?.toLocalTime()
        ?: startTime?.substringAfter("T", startTime)?.let { parseTime(it) }
    val end = parseDateTime(endTime)?.toLocalTime()
        ?: endTime?.substringAfter("T", endTime)?.let { parseTime(it) }

    return when {
        start != null && end != null -> "${formatTime(start)} - ${formatTime(end)}"
        start != null -> formatTime(start)
        end != null -> formatTime(end)
        else -> "Time unavailable"
    }
}

private fun parseDateTime(value: String?): LocalDateTime? {
    if (value.isNullOrBlank()) {
        return null
    }

    val normalizedValue = value.substringBefore(".")
    return parseLocalDateTime(normalizedValue)
        ?: parseOffsetDateTime(value)
}

private fun parseDate(value: String): LocalDate? {
    return try {
        LocalDate.parse(value)
    } catch (_: DateTimeParseException) {
        null
    }
}

private fun parseTime(value: String): LocalTime? {
    val normalizedValue = value
        .substringBefore(".")
        .removeSuffix("Z")
        .substringBefore("+")
        .let {
            val offsetStart = it.indexOf('-', startIndex = 1)
            if (offsetStart == -1) it else it.substring(0, offsetStart)
        }

    return try {
        LocalTime.parse(normalizedValue)
    } catch (_: DateTimeParseException) {
        null
    }
}

private fun formatTime(value: LocalTime): String {
    return value.format(DateTimeFormatter.ofPattern("HH:mm"))
}

private fun parseLocalDateTime(value: String): LocalDateTime? {
    return try {
        LocalDateTime.parse(value)
    } catch (_: DateTimeParseException) {
        null
    }
}

private fun parseOffsetDateTime(value: String): LocalDateTime? {
    return try {
        OffsetDateTime.parse(value).toLocalDateTime()
    } catch (_: DateTimeParseException) {
        null
    }
}
