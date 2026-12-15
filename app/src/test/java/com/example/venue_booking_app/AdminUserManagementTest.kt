package com.example.venue_booking_app

import com.example.venue_booking_app.ui.adminRoleId
import com.example.venue_booking_app.ui.parseAdminUsers
import com.example.venue_booking_app.ui.AdminUserAccount
import com.example.venue_booking_app.ui.isEnabledForAccess
import com.google.gson.JsonParser
import org.junit.Assert.*
import org.junit.Test

class AdminUserManagementTest {
    @Test fun unverifiedUsersAreDisabledEvenWhenMarkedActiveByApi() {
        val user = AdminUserAccount("1", "Alice", "a@test.com", "Lecturer", true, false)
        assertFalse(user.isEnabledForAccess)
        assertTrue(user.copy(isEmailVerified = true).isEnabledForAccess)
    }
    @Test fun verifiedUsersStillRequireAnActiveAccount() {
        val user = AdminUserAccount("1", "Alice", "a@test.com", "Lecturer", false, true)
        assertFalse(user.isEnabledForAccess)
        assertTrue(user.copy(isActive = true).isEnabledForAccess)
    }
    @Test fun roleRequestsUseBackendRoleIds() {
        assertEquals(1, adminRoleId("Administrator"))
        assertEquals(2, adminRoleId("Lecturer"))
    }
    @Test fun userListPreservesVerificationAndDisabledStatus() {
        val users = parseAdminUsers(JsonParser.parseString("""[
            {"id":"1","firstName":"Alice","lastName":"Smith","email":"a@test.com","roleName":"Administrator","isActive":true,"isEmailVerified":true},
            {"id":"2","email":"b@test.com","roleName":"Lecturer","isActive":false,"isEmailVerified":false}
        ]"""))
        assertEquals("Alice Smith", users[0].name)
        assertTrue(users[0].isEmailVerified)
        assertFalse(users[1].isEmailVerified)
        assertFalse(users[1].isActive)
    }
    @Test(expected = IllegalArgumentException::class) fun unsupportedRolesCannotBeSubmitted() {
        adminRoleId("Unknown")
    }
}
