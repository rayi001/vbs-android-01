package com.example.venue_booking_app

import com.example.venue_booking_app.ui.AdminAuditTrailEntry
import com.example.venue_booking_app.ui.filterAuditTrail
import com.example.venue_booking_app.ui.parseAuditTrail
import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Test

class AdminAuditTrailScreenTest {
    @Test
    fun parseAuditTrailAcceptsApiShape() {
        val json = JsonParser.parseString(
            """
            {
              "auditLogs": [
                {
                  "auditId": "101",
                  "actorName": "Admin User",
                  "eventName": "Room updated",
                  "entityName": "Room Catalog",
                  "message": "Auditorium capacity changed",
                  "eventTime": "2026-10-08T10:15:00",
                  "level": "Info"
                }
              ]
            }
            """.trimIndent()
        )

        val entries = parseAuditTrail(json)

        assertEquals(1, entries.size)
        assertEquals("101", entries.first().id)
        assertEquals("Admin User", entries.first().actor)
        assertEquals("Room updated", entries.first().action)
        assertEquals("Room Catalog", entries.first().entity)
    }

    @Test
    fun parseAuditTrailAcceptsDatabaseStyleShape() {
        val json = JsonParser.parseString(
            """
            [
              {
                "log_id": 9,
                "user_email": "admin@example.com",
                "action": "DELETE",
                "table_name": "bookings",
                "description": "Cancelled booking 44",
                "created_at": "2026-10-08 11:00:00",
                "severity": "Warning"
              }
            ]
            """.trimIndent()
        )

        val entries = parseAuditTrail(json)

        assertEquals(1, entries.size)
        assertEquals("9", entries.first().id)
        assertEquals("admin@example.com", entries.first().actor)
        assertEquals("bookings", entries.first().entity)
        assertEquals("Warning", entries.first().severity)
    }

    @Test
    fun filterAuditTrailSearchesAcrossImportantFields() {
        val entries = listOf(
            auditEntry("1", "Alice", "Login", "Auth", "Successful login"),
            auditEntry("2", "Bob", "Update", "Room Catalog", "Changed B201")
        )

        assertEquals(
            listOf("2"),
            filterAuditTrail(entries, "catalog").map { it.id }
        )
        assertEquals(
            listOf("1"),
            filterAuditTrail(entries, "alice").map { it.id }
        )
    }

    private fun auditEntry(
        id: String,
        actor: String,
        action: String,
        entity: String,
        detail: String
    ): AdminAuditTrailEntry =
        AdminAuditTrailEntry(
            id = id,
            actor = actor,
            action = action,
            entity = entity,
            detail = detail,
            createdAt = "2026-10-08",
            severity = "Info"
        )
}
