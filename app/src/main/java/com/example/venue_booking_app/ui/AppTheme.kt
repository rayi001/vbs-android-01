package com.example.venue_booking_app.ui

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

/** Shared palette for screens, dialogs, form fields, and system bars. */
object AppColors {
    val Background = Color(0xFF0F172A)
    val Surface = Color(0xFF1E293B)
    val Input = Color(0xFF111827)
    val Outline = Color(0xFF334155)
    val Muted = Color(0xFF94A3B8)
    val Disabled = Color(0xFF64748B)
    val Text = Color(0xFFF8FAFC)
    val Primary = Color(0xFF6366F1)
    val PrimaryLight = Color(0xFFA5B4FC)
    val PrimaryDark = Color(0xFF4F46E5)
    val Success = Color(0xFF10B981)
    val SuccessText = Color(0xFF6EE7B7)
    val Warning = Color(0xFFF59E0B)
    val WarningText = Color(0xFFFCD34D)
    val Danger = Color(0xFFEF4444)
    val DangerText = Color(0xFFFCA5A5)
}

private val AppColorScheme = darkColorScheme(
    primary = AppColors.Primary, onPrimary = AppColors.Text,
    primaryContainer = AppColors.PrimaryDark, onPrimaryContainer = AppColors.Text,
    secondary = AppColors.Success, onSecondary = AppColors.Text,
    secondaryContainer = AppColors.Input, onSecondaryContainer = AppColors.SuccessText,
    tertiary = AppColors.PrimaryLight, onTertiary = AppColors.Input,
    background = AppColors.Background, onBackground = AppColors.Text,
    surface = AppColors.Surface, onSurface = AppColors.Text,
    surfaceVariant = AppColors.Input, onSurfaceVariant = AppColors.Muted,
    surfaceDim = AppColors.Background, surfaceBright = AppColors.Surface,
    surfaceContainerLowest = AppColors.Background,
    surfaceContainerLow = AppColors.Surface, surfaceContainer = AppColors.Surface,
    surfaceContainerHigh = AppColors.Surface, surfaceContainerHighest = AppColors.Surface,
    surfaceTint = AppColors.Surface,
    outline = AppColors.Outline, outlineVariant = AppColors.Outline,
    error = AppColors.DangerText, onError = AppColors.Input,
    errorContainer = AppColors.Input, onErrorContainer = AppColors.DangerText,
    inverseSurface = AppColors.Text, inverseOnSurface = AppColors.Input,
    inversePrimary = AppColors.PrimaryDark
)

@Composable
fun VenueBookingTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = AppColorScheme) {
        CompositionLocalProvider(LocalContentColor provides AppColors.Text, content = content)
    }
}
