package com.example.venue_booking_app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val AdminSuccess = AppColors.Success
val AdminWarning = AppColors.Warning
val AdminDanger = AppColors.Danger

@Composable
fun AdminPortalTheme(content: @Composable () -> Unit) {
    VenueBookingTheme(content)
}

@Composable
fun AdminBadge(text: String, color: Color) {
    Surface(color = color.copy(alpha = 0.15f), contentColor = color,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)) {
        Text(text, modifier = androidx.compose.ui.Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelMedium)
    }
}

