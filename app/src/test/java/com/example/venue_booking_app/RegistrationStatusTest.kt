package com.example.venue_booking_app

import com.example.venue_booking_app.ui.registrationStatus
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Response

class RegistrationStatusTest {
    private fun error(code: Int, body: String) = Response.error<RegisterResponse>(
        code, body.toResponseBody("application/json".toMediaType()))

    @Test fun missingSmtpConfigurationExplainsTheActualCause() {
        val status = registrationStatus(error(503,
            """{"accountCreated":true,"message":"Account created, but cannot send the verification email. Email delivery is not configured."}"""))
        assertTrue(status.accountCreated)
        assertTrue(status.isError)
        assertTrue(status.message.startsWith("Your account was created."))
        assertTrue(status.message.contains("email service is not configured"))
        assertTrue(status.message.contains("Resend verification email"))
    }

    @Test fun savedAccountWithSmtpFailureRemainsAnErrorAndAllowsRecovery() {
        val status = registrationStatus(error(503,
            """{"accountCreated":true,"message":"Account created, but cannot send email. SMTP 587"}"""))
        assertTrue(status.accountCreated)
        assertTrue(status.isError)
        assertTrue(status.message.contains("Resend verification email"))
        assertFalse(status.message.contains("SMTP 587"))
    }

    @Test fun errorsWithoutFailureKeywordsAreStillErrors() {
        val status = registrationStatus(error(400, """{"message":"Email already exists."}"""))
        assertTrue(status.isError)
        assertFalse(status.accountCreated)
        assertEquals("Email already exists.", status.message)
    }

    @Test fun resendParsesJsonStringErrors() {
        val status = registrationStatus(error(400, "\"This email address has already been verified.\""), resend = true)
        assertTrue(status.isError)
        assertEquals("This email address has already been verified.", status.message)
    }

    @Test fun malformedServerResponsesUseSafeFallback() {
        val status = registrationStatus(error(502, "<html>Proxy error</html>"))
        assertTrue(status.isError)
        assertFalse(status.message.contains("<html>"))
    }
}
