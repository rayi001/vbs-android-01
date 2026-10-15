package com.example.venue_booking_app

import com.example.venue_booking_app.ui.AdminReservation
import com.example.venue_booking_app.ui.AdminUserAccount
import com.example.venue_booking_app.ui.adminRoles
import com.example.venue_booking_app.ui.buildTimetableAllocationSummary
import com.example.venue_booking_app.ui.parseAdminReservations
import com.example.venue_booking_app.ui.parseAdminUsers
import com.example.venue_booking_app.ui.roomAllocationModes
import com.example.venue_booking_app.ui.sampleAdminReservations
import com.example.venue_booking_app.ui.sampleAdminUsers
import com.example.venue_booking_app.ui.timetableImportTerms
import com.example.venue_booking_app.ui.toggleUserStatus
import com.example.venue_booking_app.ui.updateReservationStatus
import com.example.venue_booking_app.ui.updateUserRole
import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminPortalScreenTest {
    @Test
    fun adminRolesIncludeAdministratorAndLecturer() {
        assertEquals(
            listOf("Administrator", "Lecturer"),
            adminRoles()
        )
    }

    @Test
    fun updateUserRoleChangesOnlySelectedUser() {
        val users = listOf(
            AdminUserAccount("1", "Alice", "a@test.com", "Lecturer", true),
            AdminUserAccount("2", "Bob", "b@test.com", "Lecturer", true)
        )

        val updated = updateUserRole(users, "1", "Administrator")

        assertEquals("Administrator", updated[0].role)
        assertEquals("Lecturer", updated[1].role)
    }

    @Test
    fun toggleUserStatusChangesOnlySelectedUser() {
        val users = listOf(
            AdminUserAccount("1", "Alice", "a@test.com", "Lecturer", true),
            AdminUserAccount("2", "Bob", "b@test.com", "Lecturer", true)
        )

        val updated = toggleUserStatus(users, "1")

        assertFalse(updated[0].isActive)
        assertEquals(true, updated[1].isActive)
    }

    @Test
    fun updateReservationStatusChangesOnlySelectedReservation() {
        val reservations = listOf(
            adminReservation("1", "Confirmed"),
            adminReservation("2", "Confirmed")
        )

        val updated =
            updateReservationStatus(
                reservations,
                "2",
                "Cancelled"
            )

        assertEquals("Confirmed", updated[0].status)
        assertEquals("Cancelled", updated[1].status)
    }

    @Test
    fun sampleAdminPortalDataHasScrollableEntryCounts() {
        assertTrue(sampleAdminUsers().size >= 8)
        assertTrue(sampleAdminReservations().size >= 7)
    }

    @Test
    fun timetableImportPopupOptionsIncludeDefaultAdminChoices() {
        assertEquals(
            listOf("Semester 1", "Semester 2", "Summer School"),
            timetableImportTerms()
        )
        assertEquals(
            listOf("Best fit", "Capacity first", "Accessibility first"),
            roomAllocationModes()
        )
    }

    @Test
    fun timetableAllocationSummaryUsesEnteredValues() {
        val summary = buildTimetableAllocationSummary(
            timetableName = "2027 intake timetable",
            term = "Semester 1",
            allocationMode = "Best fit",
            minimumCapacity = "40"
        )

        assertEquals(
            "2027 intake timetable will be imported for Semester 1 using Best fit room allocation with capacity 40+.",
            summary
        )
    }

    @Test
    fun timetableAllocationSummaryFallsBackWhenInputsAreBlank() {
        val summary = buildTimetableAllocationSummary(
            timetableName = "",
            term = "Semester 2",
            allocationMode = "Capacity first",
            minimumCapacity = ""
        )

        assertEquals(
            "New timetable batch will be imported for Semester 2 using Capacity first room allocation with capacity 0+.",
            summary
        )
    }

    @Test
    fun parseAdminUsersAcceptsWebDatabaseShape() {
        val json = JsonParser.parseString(
            """
            {
              "items": [
                {
                  "user_id": "12",
                  "full_name": "Sarah Lecturer",
                  "email": "lecturer1@university.edu",
                  "role": "Staff",
                  "status": "Active"
                }
              ]
            }
            """.trimIndent()
        )

        val users = parseAdminUsers(json)

        assertEquals(1, users.size)
        assertEquals("12", users.first().id)
        assertEquals("Sarah Lecturer", users.first().name)
        assertEquals("Lecturer", users.first().role)
        assertTrue(users.first().isActive)
    }

    @Test
    fun parseAdminReservationsAcceptsWebDatabaseShape() {
        val json = JsonParser.parseString(
            """
            [
              {
                "booking_id": "44",
                "userName": "Sriman Red",
                "userEmail": "sriman@gmail.com",
                "venueName": "Auditorium",
                "venueCode": "AUD1",
                "location": "Building F",
                "startTime": "30 Oct 2026, 8:00 am",
                "endTime": "30 Oct 2026, 9:00 am",
                "documentType": "General",
                "purpose": "Android app booking",
                "status": "Confirmed"
              }
            ]
            """.trimIndent()
        )

        val reservations = parseAdminReservations(json)

        assertEquals(1, reservations.size)
        assertEquals("44", reservations.first().id)
        assertEquals("Sriman Red", reservations.first().userName)
        assertEquals("Auditorium", reservations.first().venueName)
        assertEquals("Confirmed", reservations.first().status)
    }

    @Test
    fun parseAdminReservationsAcceptsRawBookingTableShape() {
        val json = JsonParser.parseString(
            """
            {
              "bookings": [
                {
                  "booking_id": 44,
                  "user_id": 7,
                  "room_id": 3,
                  "booking_date": "2026-10-30",
                  "start_time": "08:00:00",
                  "end_time": "09:00:00",
                  "purpose": "Android app booking",
                  "status": "Confirmed"
                }
              ]
            }
            """.trimIndent()
        )

        val reservations = parseAdminReservations(json)

        assertEquals(1, reservations.size)
        assertEquals("44", reservations.first().id)
        assertEquals("Room 3", reservations.first().venueName)
        assertEquals("2026-10-30 08:00:00", reservations.first().startTime)
        assertEquals("2026-10-30 09:00:00", reservations.first().endTime)
    }

    @Test
    fun parseAdminReservationsAcceptsNestedResultWrapper() {
        val json = JsonParser.parseString(
            """
            {
              "success": true,
              "result": {
                "bookings": [
                  {
                    "bookingId": "88",
                    "bookedByName": "Admin Visible",
                    "email": "admin.visible@example.com",
                    "roomName": "Seminar Room",
                    "roomCode": "SR1",
                    "bookingStart": "2026-11-01T10:00:00",
                    "bookingEnd": "2026-11-01T11:00:00",
                    "purpose": "Nested API response",
                    "status": "Confirmed"
                  }
                ]
              }
            }
            """.trimIndent()
        )

        val reservations = parseAdminReservations(json)

        assertEquals(1, reservations.size)
        assertEquals("88", reservations.first().id)
        assertEquals("Admin Visible", reservations.first().userName)
        assertEquals("Seminar Room", reservations.first().venueName)
    }

    @Test
    fun parseAdminReservationsAcceptsNestedDataReservationsWrapper() {
        val json = JsonParser.parseString(
            """
            {
              "data": {
                "reservations": [
                  {
                    "id": "99",
                    "userFullName": "Reservation User",
                    "user_email": "reservation.user@example.com",
                    "venue_name": "Lecture Theatre",
                    "venueCode": "LT2",
                    "start": "2026-11-02T14:00:00",
                    "end": "2026-11-02T15:00:00",
                    "description": "Wrapped reservation response",
                    "Status": "Pending"
                  }
                ]
              }
            }
            """.trimIndent()
        )

        val reservations = parseAdminReservations(json)

        assertEquals(1, reservations.size)
        assertEquals("99", reservations.first().id)
        assertEquals("Reservation User", reservations.first().userName)
        assertEquals("Lecture Theatre", reservations.first().venueName)
        assertEquals("Pending", reservations.first().status)
    }

    private fun adminReservation(
        id: String,
        status: String
    ): AdminReservation =
        AdminReservation(
            id = id,
            userName = "Sarah Lecturer",
            userEmail = "lecturer1@university.edu",
            venueName = "Auditorium",
            venueCode = "AUD1",
            location = "Building F",
            startTime = "4 Dec 2026, 11:00 am",
            endTime = "4 Dec 2026, 12:00 pm",
            type = "General",
            purpose = "Test booking",
            status = status
        )
}
