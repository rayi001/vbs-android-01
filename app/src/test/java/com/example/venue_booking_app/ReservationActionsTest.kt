package com.example.venue_booking_app

import com.example.venue_booking_app.ui.reservationActions
import com.example.venue_booking_app.ui.parseAdminReservations
import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Test

class ReservationActionsTest {
    @Test fun pendingReservationsAllowConfirmationAndRejection() {
        assertEquals(listOf("Confirm", "Reject"), reservationActions("Pending"))
    }
    @Test fun confirmedReservationsAllowReallocationAndCancellation() {
        assertEquals(listOf("Reallocate", "Unconfirm (Cancel)"), reservationActions("Confirmed"))
    }
    @Test fun inactiveReservationsAllowReconfirmation() {
        listOf("Cancelled", "Rejected").forEach {
            assertEquals(listOf("Re-Confirm"), reservationActions(it))
        }
    }
    @Test fun parserPreservesVenueIdForDestinationExclusion() {
        val bookings = parseAdminReservations(JsonParser.parseString("""[{"id":"booking-1","venueId":"room-1","status":"Confirmed"}]"""))
        assertEquals("room-1", bookings.single().venueId)
    }
}
