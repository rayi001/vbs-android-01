package com.example.venue_booking_app

import com.example.venue_booking_app.ui.submitLogin
import com.example.venue_booking_app.ui.isFailureStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LoginScreenTest {
    @Test
    fun submitLoginRejectsMissingCredentials() {
        var actionCalled = false
        var validationMessage = ""

        submitLogin(
            email = "",
            password = "password",
            onLogin = { _, _, _ ->
                actionCalled = true
            },
            onValidationError = {
                validationMessage = it
            },
            updateStatus = { _, _ -> }
        )

        assertFalse(actionCalled)
        assertEquals("Enter email and password.", validationMessage)
    }

    @Test
    fun submitLoginTrimsEmailAndRunsProvidedAction() {
        var actionCalled = false
        var submittedEmail = ""
        var submittedPassword = ""

        submitLogin(
            email = " admin@example.com ",
            password = "secret",
            onLogin = { email, password, _ ->
                actionCalled = true
                submittedEmail = email
                submittedPassword = password
            },
            onValidationError = {},
            updateStatus = { _, _ -> }
        )

        assertTrue(actionCalled)
        assertEquals("admin@example.com", submittedEmail)
        assertEquals("secret", submittedPassword)
    }

    @Test
    fun failureStatusRecognizesCommonApiErrors() {
        assertTrue(isFailureStatus("Login failed: 401"))
        assertTrue(isFailureStatus("Cannot connect to API."))
        assertTrue(isFailureStatus("Your login token is invalid or expired."))
        assertFalse(isFailureStatus("Account created."))
        assertFalse(isFailureStatus(""))
    }
}
