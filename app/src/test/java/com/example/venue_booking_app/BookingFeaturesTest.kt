package com.example.venue_booking_app

import com.example.venue_booking_app.ui.recurringBookingRequest
import com.example.venue_booking_app.ui.validateBookingTimes
import com.example.venue_booking_app.ui.requireSuccess
import com.example.venue_booking_app.ui.csvCell
import com.google.gson.Gson
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Response
import java.time.LocalDateTime

class BookingFeaturesTest {
    @Test fun recurrenceUsesDotNetSundayAndInclusiveLastOccurrence() {
        val start = LocalDateTime.of(2099, 1, 4, 9, 0) // Sunday
        val request = recurringBookingRequest("room", start, start.plusHours(1), 3, " Lecture ", "Academic", listOf("projector"))
        assertEquals(0, request.dayOfWeek)
        assertEquals("2099-01-04T00:00", request.startDate)
        assertEquals("2099-01-18T00:00", request.endDate)
        assertEquals("09:00:00", request.startTime)
        assertEquals("10:00:00", request.endTime)
        assertEquals("Lecture", request.purpose)
        assertEquals(listOf("projector"), request.requiredFeatureIds)
    }
    @Test fun singleOccurrenceEndsOnItsFirstDay() {
        val start = LocalDateTime.of(2099, 1, 5, 9, 0)
        val request = recurringBookingRequest("room", start, start.plusHours(1), 1, "Lecture", "General", emptyList())
        assertEquals(request.startDate, request.endDate)
        assertEquals(1, request.dayOfWeek)
    }
    @Test fun invalidRecurrencesAreRejected() {
        val start = LocalDateTime.now().plusDays(2)
        listOf(0, 53, -1).forEach { count ->
            assertThrows(IllegalArgumentException::class.java) { recurringBookingRequest("room", start, start.plusHours(1), count, "x", "General", emptyList()) }
        }
        assertThrows(IllegalArgumentException::class.java) { recurringBookingRequest("room", start, start.plusDays(1), 2, "x", "General", emptyList()) }
    }
    @Test fun invalidBookingTimesAreRejected() {
        val start = LocalDateTime.now().plusDays(1)
        assertThrows(IllegalArgumentException::class.java) { validateBookingTimes(start.toString(), start.toString()) }
        assertThrows(IllegalArgumentException::class.java) { validateBookingTimes(start.toString(), start.minusHours(1).toString()) }
        assertThrows(IllegalArgumentException::class.java) { validateBookingTimes(start.minusDays(2).toString(), start.toString()) }
        assertThrows(IllegalStateException::class.java) { validateBookingTimes("bad date", start.toString()) }
    }
    @Test fun bookingPayloadRetainsEditFieldsFromBackend() {
        val result = Gson().fromJson("""{"id":"b1","venueId":"v1","documentType":"Lecture","documentUrl":"/uploads/documents/file.pdf","requiredFeatures":"Projector, Whiteboard","status":"Confirmed"}""", BookingResponse::class.java)
        assertEquals("v1", result.venueId)
        assertEquals("Lecture", result.documentType)
        assertEquals("Projector, Whiteboard", result.requiredFeatures)
        assertEquals("/uploads/documents/file.pdf", result.documentUrl)
    }
    @Test fun backendValidationMessagesAreShown() {
        val response = Response.error<Any>(400, """{"errors":{"StartTime":["Start time is invalid."],"Purpose":["Purpose is required."]}}""".toResponseBody("application/json".toMediaType()))
        val error = assertThrows(IllegalStateException::class.java) { response.requireSuccess() }
        assertTrue(error.message!!.contains("Start time is invalid."))
        assertTrue(error.message!!.contains("Purpose is required."))
    }
    @Test fun plainBackendErrorsAndForbiddenResponsesAreReadable() {
        val plain = Response.error<Any>(400, "\"Current password entered is incorrect.\"".toResponseBody())
        assertEquals("Current password entered is incorrect.", assertThrows(IllegalStateException::class.java) { plain.requireSuccess() }.message)
        val denied = Response.error<Any>(403, "".toResponseBody())
        assertTrue(assertThrows(IllegalStateException::class.java) { denied.requireSuccess() }.message!!.contains("permission"))
    }
    @Test fun csvPreservesCommasQuotesAndNewlines() {
        assertEquals("\"Room \"\"A\"\", level 1\nWest\"", csvCell("Room \"A\", level 1\nWest"))
    }
}
