package com.example.venue_booking_app.ui

import com.example.venue_booking_app.RegisterResponse
import com.google.gson.JsonParser
import retrofit2.Response

data class RegistrationStatus(
    val loading: Boolean = false,
    val message: String,
    val isError: Boolean = false,
    val accountCreated: Boolean = false
)

internal fun registrationStatus(response: Response<RegisterResponse>, resend: Boolean = false): RegistrationStatus {
    if (response.isSuccessful) return RegistrationStatus(
        message = if (resend) "Verification email has been resent. Check your inbox and spam folder."
            else "Account created. Check your email and open the verification link before signing in.",
        accountCreated = !resend
    )

    val raw = response.errorBody()?.string().orEmpty()
    val json = runCatching { JsonParser.parseString(raw).asJsonObject }.getOrNull()
    val created = runCatching { json?.get("accountCreated")?.asBoolean == true }.getOrDefault(false)
    val serverMessage = runCatching {
        json?.get("message")?.asString ?: json?.get("title")?.asString
            ?: JsonParser.parseString(raw).takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
    }.getOrNull()
    val message = when {
        response.code() == 503 && serverMessage?.contains("not configured", ignoreCase = true) == true ->
            (if (created) "Your account was created. " else "Verification email is unavailable. ") +
                "The server's email service is not configured. The administrator must configure SMTP before you can receive a verification link. " +
                "After setup, use Resend verification email."
        response.code() == 503 -> (if (created) "Your account was created, but the verification email could not be sent. " else "The verification email could not be sent. ") +
            "Please contact the administrator to check email delivery, then use Resend verification email."
        !serverMessage.isNullOrBlank() -> serverMessage
        else -> if (resend) "Could not resend verification email. Please try again. (HTTP ${response.code()})"
            else "Registration failed. Please try again. (HTTP ${response.code()})"
    }
    return RegistrationStatus(message = message, isError = true, accountCreated = created)
}
