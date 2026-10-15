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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
    onBackClick: () -> Unit
) {
    var errorDialogMessage by remember {
        mutableStateOf<String?>(null)
    }

    LaunchedEffect(errorMessage) {
        errorDialogMessage = errorMessage
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E1729))
            .padding(16.dp)
    ) {
        ScreenHeader(
            title = "My Bookings",
            onBackClick = onBackClick
        )

        Spacer(
            modifier = Modifier.height(18.dp)
        )

        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = Color(0xFFAAA8FF)
                )
            }
            return@Column
        }

        if (bookings.isEmpty()) {
            Text(
                text = errorMessage ?: "You have no bookings.",
                color = if (errorMessage == null) {
                    Color(0xFFADB9CD)
                } else {
                    Color(0xFFFF8A8A)
                }
            )
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(bookings) { booking ->
                BookingCard(booking = booking)
            }
        }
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
            color = Color.White,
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
    booking: BookingResponse
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1B2940)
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
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    booking.location?.takeIf { it.isNotBlank() }?.let {
                        Text(
                            text = it,
                            color = Color(0xFFADB9CD),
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
        color = Color(0xFF111A2B)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                color = Color(0xFF8F9CB1),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = value,
                color = Color.White,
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
            color = Color(0xFF8F9CB1),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = value,
            color = Color(0xFFADB9CD),
            fontSize = 14.sp
        )
    }
}

private fun statusColor(status: String): Color {
    return when (status.lowercase()) {
        "approved", "confirmed", "accepted" -> Color(0xFF63D9A1)
        "pending" -> Color(0xFFFFC66D)
        "cancelled", "canceled", "rejected" -> Color(0xFFFF8A8A)
        else -> Color(0xFFAAA8FF)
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
