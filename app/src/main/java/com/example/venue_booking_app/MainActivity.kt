package com.example.venue_booking_app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.venue_booking_app.ui.venue_booking_app
import com.example.venue_booking_app.ui.VenueBookingTheme
import com.example.venue_booking_app.ui.AppColors
import androidx.compose.ui.graphics.toArgb

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AppColors.Background.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(AppColors.Background.toArgb())
        )
        setContent {
            VenueBookingTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = AppColors.Background) {
                    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                        venue_booking_app()
                    }
                }
            }
        }
    }
}
