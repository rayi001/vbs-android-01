package com.example.venue_booking_app

import com.example.venue_booking_app.ui.isAdminUser
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeScreenTest {
    @Test
    fun isAdminUserAllowsAdminRoles() {
        assertTrue(isAdminUser(userWithRole("Administrator")))
        assertTrue(isAdminUser(userWithRole("Admin")))
    }

    @Test
    fun isAdminUserRejectsLecturerAndMissingUser() {
        assertFalse(isAdminUser(userWithRole("Lecturer")))
        assertFalse(isAdminUser(null))
    }

    private fun userWithRole(
        role: String
    ): UserResponse =
        UserResponse(
            userId = "1",
            id = null,
            firstName = "Test",
            lastName = "User",
            fullName = null,
            email = "test@example.com",
            role = role,
            roleName = null
        )
}
