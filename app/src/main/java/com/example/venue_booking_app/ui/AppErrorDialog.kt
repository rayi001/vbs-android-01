package com.example.venue_booking_app.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun AppErrorDialog(
    title: String = "Error",
    message: String?,
    onDismiss: () -> Unit
) {
    if (message.isNullOrBlank()) {
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(18.dp),
        containerColor = Color(0xFF1B2940),
        titleContentColor = Color.White,
        textContentColor = Color(0xFFADB9CD),
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(message)
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "OK",
                    color = Color(0xFFAAA8FF),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}
