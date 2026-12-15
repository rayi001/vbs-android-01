package com.example.venue_booking_app

import com.example.venue_booking_app.ui.validateRegistrationInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RegisterValidationTest {
    @Test
    fun registrationValidationRejectsMissingAndInvalidFields() {
        assertEquals(
            "Please enter your first name.",
            validateRegistrationInput("", "User", "test@example.com", "password1", "password1")
        )
        assertEquals(
            "Please enter your last name.",
            validateRegistrationInput("Test", "", "test@example.com", "password1", "password1")
        )
        assertEquals(
            "Please enter a valid email address.",
            validateRegistrationInput("Test", "User", "invalid-email", "password1", "password1")
        )
        assertEquals(
            "Password must contain at least 8 characters.",
            validateRegistrationInput("Test", "User", "test@example.com", "short", "short")
        )
        assertEquals(
            "Passwords do not match.",
            validateRegistrationInput("Test", "User", "test@example.com", "password1", "password2")
        )
    }

    @Test
    fun registrationRejectsMalformedEmailAddresses() {
        listOf("@example.com", "user@", "user@example", "user name@example.com", "user@@example.com").forEach { email ->
            assertEquals("Please enter a valid email address.",
                validateRegistrationInput("Test", "User", email, "password1", "password1"))
        }
        assertNull(validateRegistrationInput("Test", "User", "  test@example.com  ", "password1", "password1"))
    }

    @Test
    fun registrationValidationAcceptsValidInput() {
        assertNull(
            validateRegistrationInput(
                firstName = "Test",
                lastName = "User",
                email = "test@example.com",
                password = "password1",
                confirmPassword = "password1"
            )
        )
    }
}
