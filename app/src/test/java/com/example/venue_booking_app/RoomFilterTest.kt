package com.example.venue_booking_app

import com.example.venue_booking_app.ui.featureOptions
import com.example.venue_booking_app.ui.AdminRoomAvailabilityFilter
import com.example.venue_booking_app.ui.filterAdminRoomCatalog
import com.example.venue_booking_app.ui.filterRooms
import com.example.venue_booking_app.ui.bookingDateOptions
import com.example.venue_booking_app.ui.bookingTimeOptions
import com.example.venue_booking_app.ui.formatBookingDateForApi
import com.example.venue_booking_app.ui.formatBookingDateForDisplay
import com.example.venue_booking_app.ui.formatBookingSlot
import com.example.venue_booking_app.ui.formatBookingSlotForDisplay
import com.example.venue_booking_app.ui.isValidBookingDateTimeRange
import com.example.venue_booking_app.ui.isValidBookingTimeRange
import com.example.venue_booking_app.ui.parseBookingDateDisplay
import com.example.venue_booking_app.ui.parseBookingSlot
import com.example.venue_booking_app.ui.roomTypeOptions
import com.example.venue_booking_app.ui.validateBookingSelection
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class RoomFilterTest {
    private val rooms = listOf(
        RoomResponse(
            id = "aud",
            venueName = "Auditorium",
            venueCode = "AUD1",
            location = "Building F",
            capacity = 500,
            venueType = "Auditorium",
            features = listOf(
                FeatureResponse("air", "Air Conditioning", null),
                FeatureResponse("mic", "Microphones", null)
            ),
            isUnderMaintenance = false
        ),
        RoomResponse(
            id = "lab",
            venueName = "Computer Lab B201",
            venueCode = "B201",
            location = "Building B",
            capacity = 35,
            venueType = "Computer Lab",
            features = listOf(
                FeatureResponse("wifi", "WiFi", null),
                FeatureResponse("computers", "Computers", null)
            ),
            isUnderMaintenance = false
        ),
        RoomResponse(
            id = "conf",
            venueName = "Conference Room C101",
            venueCode = "C101",
            location = "Building C",
            capacity = 20,
            venueType = "Conference Room",
            features = listOf(
                FeatureResponse("whiteboard", "Whiteboard", null)
            ),
            isUnderMaintenance = false
        )
    )

    @Test
    fun searchMatchesRoomNameCodeAndLocation() {
        assertEquals(
            listOf("Auditorium"),
            filterRooms(rooms, "aud", "All Room Types", null, emptySet())
                .map { it.roomName }
        )

        assertEquals(
            listOf("Computer Lab B201"),
            filterRooms(rooms, "B201", "All Room Types", null, emptySet())
                .map { it.roomName }
        )

        assertEquals(
            listOf("Conference Room C101"),
            filterRooms(rooms, "Building C", "All Room Types", null, emptySet())
                .map { it.roomName }
        )
    }

    @Test
    fun roomTypeAndCapacityFiltersCombine() {
        assertEquals(
            listOf("Auditorium"),
            filterRooms(rooms, "", "Auditorium", 100, emptySet())
                .map { it.roomName }
        )

        assertEquals(
            emptyList<String>(),
            filterRooms(rooms, "", "Conference Room", 30, emptySet())
                .map { it.roomName }
        )
    }

    @Test
    fun selectedFeaturesRequireEveryFeature() {
        assertEquals(
            listOf("Auditorium"),
            filterRooms(
                rooms,
                "",
                "All Room Types",
                null,
                setOf("Air Conditioning", "Microphones")
            ).map { it.roomName }
        )

        assertEquals(
            emptyList<String>(),
            filterRooms(
                rooms,
                "",
                "All Room Types",
                null,
                setOf("Air Conditioning", "WiFi")
            ).map { it.roomName }
        )
    }

    @Test
    fun optionsAreDistinctAndSorted() {
        assertEquals(
            listOf(
                "All Room Types",
                "Auditorium",
                "Computer Lab",
                "Conference Room"
            ),
            roomTypeOptions(rooms)
        )

        assertEquals(
            listOf(
                "Air Conditioning",
                "Computers",
                "Microphones",
                "Whiteboard",
                "WiFi"
            ),
            featureOptions(rooms)
        )
    }

    @Test
    fun adminRoomCatalogFilterSearchesAndFiltersAvailability() {
        val roomsWithMaintenance =
            rooms + RoomResponse(
                id = "maint",
                venueName = "Seminar Room D101",
                venueCode = "D101",
                location = "Building D",
                capacity = 24,
                venueType = "Seminar Room",
                features = emptyList(),
                isUnderMaintenance = true
            )

        assertEquals(
            listOf("Seminar Room D101"),
            filterAdminRoomCatalog(
                rooms = roomsWithMaintenance,
                search = "D101",
                availabilityFilter = AdminRoomAvailabilityFilter.All
            ).map { it.roomName }
        )

        assertEquals(
            listOf("Auditorium", "Computer Lab B201", "Conference Room C101"),
            filterAdminRoomCatalog(
                rooms = roomsWithMaintenance,
                search = "",
                availabilityFilter = AdminRoomAvailabilityFilter.Available
            ).map { it.roomName }
        )

        assertEquals(
            listOf("Seminar Room D101"),
            filterAdminRoomCatalog(
                rooms = roomsWithMaintenance,
                search = "",
                availabilityFilter = AdminRoomAvailabilityFilter.Maintenance
            ).map { it.roomName }
        )
    }

    @Test
    fun bookingSlotsAllowOnlyHalfHourTimesDuringOpeningHours() {
        assertEquals(LocalTime.of(8, 0), parseBookingSlot("8:00"))
        assertEquals(LocalTime.of(8, 30), parseBookingSlot("08:30"))
        assertEquals(LocalTime.of(18, 0), parseBookingSlot("18:00"))
        assertEquals(LocalTime.of(9, 0), parseBookingSlot(" 09:00 "))
        assertEquals(LocalTime.of(8, 0), parseBookingSlot("08:00 AM"))
        assertEquals(LocalTime.of(18, 0), parseBookingSlot("06:00 PM"))

        assertNull(parseBookingSlot("07:30"))
        assertNull(parseBookingSlot("18:30"))
        assertNull(parseBookingSlot("09:15"))
        assertNull(parseBookingSlot("09:45"))
        assertNull(parseBookingSlot("abc"))
        assertNull(parseBookingSlot(""))
    }

    @Test
    fun bookingSlotsAreFormattedWithTwoDigitHours() {
        assertEquals(
            "08:00",
            formatBookingSlot(LocalTime.of(8, 0))
        )
        assertEquals(
            "08:00 AM",
            formatBookingSlotForDisplay(LocalTime.of(8, 0))
        )
        assertEquals(
            "06:00 PM",
            formatBookingSlotForDisplay(LocalTime.of(18, 0))
        )
    }

    @Test
    fun bookingDateUsesDayMonthYearDisplayAndIsoApiFormat() {
        val date = LocalDate.of(2026, 10, 5)

        assertEquals("05-10-2026", formatBookingDateForDisplay(date))
        assertEquals(date, parseBookingDateDisplay("05-10-2026"))
        assertEquals("2026-10-05", formatBookingDateForApi(date))
        assertNull(parseBookingDateDisplay("2026-10-05"))
        assertNull(parseBookingDateDisplay("05/10/2026"))
        assertNull(parseBookingDateDisplay("31-02-2026"))
    }

    @Test
    fun bookingDateOptionsStartFromToday() {
        val options =
            bookingDateOptions(
                startDate = LocalDate.of(2026, 10, 5),
                days = 3
            )

        assertEquals(
            listOf(
                LocalDate.of(2026, 10, 5),
                LocalDate.of(2026, 10, 6),
                LocalDate.of(2026, 10, 7)
            ),
            options
        )
    }

    @Test
    fun bookingTimeOptionsUseOnlyHalfHourSlotsFromEightToSix() {
        val options = bookingTimeOptions()

        assertEquals("08:00 AM", options.first())
        assertEquals("06:00 PM", options.last())
        assertEquals(21, options.size)
        assertEquals(
            listOf(
                "08:00 AM",
                "08:30 AM",
                "09:00 AM",
                "09:30 AM",
                "10:00 AM",
                "10:30 AM",
                "11:00 AM",
                "11:30 AM",
                "12:00 PM",
                "12:30 PM",
                "01:00 PM",
                "01:30 PM",
                "02:00 PM",
                "02:30 PM",
                "03:00 PM",
                "03:30 PM",
                "04:00 PM",
                "04:30 PM",
                "05:00 PM",
                "05:30 PM",
                "06:00 PM"
            ),
            options
        )
        assertTrue(options.all {
            it.contains(":00 ") || it.contains(":30 ")
        })
        assertFalse("08:15" in options)
        assertFalse("18:30" in options)
        assertFalse("07:30" in options)
    }

    @Test
    fun bookingTimeRangeRequiresEndAfterStart() {
        assertTrue(
            isValidBookingTimeRange(
                LocalTime.of(9, 0),
                LocalTime.of(9, 30)
            )
        )

        assertFalse(
            isValidBookingTimeRange(
                LocalTime.of(9, 0),
                LocalTime.of(9, 0)
            )
        )

        assertFalse(
            isValidBookingTimeRange(
                LocalTime.of(10, 0),
                LocalTime.of(9, 30)
            )
        )
    }

    @Test
    fun bookingTodayWithAlreadyPassedStartTimeFails() {
        val today = LocalDate.of(2026, 10, 5)

        assertFalse(
            isValidBookingDateTimeRange(
                date = today,
                startTime = LocalTime.of(9, 0),
                endTime = LocalTime.of(9, 30),
                now = LocalDateTime.of(2026, 10, 5, 10, 0)
            )
        )
    }

    @Test
    fun bookingTodayWithFutureStartTimePasses() {
        val today = LocalDate.of(2026, 10, 5)

        assertTrue(
            isValidBookingDateTimeRange(
                date = today,
                startTime = LocalTime.of(10, 30),
                endTime = LocalTime.of(11, 0),
                now = LocalDateTime.of(2026, 10, 5, 10, 0)
            )
        )
    }

    @Test
    fun bookingPastDateFailsEvenWhenTimeLooksValid() {
        assertFalse(
            isValidBookingDateTimeRange(
                date = LocalDate.of(2026, 10, 4),
                startTime = LocalTime.of(10, 30),
                endTime = LocalTime.of(11, 0),
                now = LocalDateTime.of(2026, 10, 5, 10, 0)
            )
        )
    }

    @Test
    fun bookingValidationReturnsCalendarErrorForPastDate() {
        assertEquals(
            "Choose today or a future date.",
            validateBookingSelection(
                date = LocalDate.of(2026, 10, 4),
                startTime = "10:30",
                endTime = "11:00",
                now = LocalDateTime.of(2026, 10, 5, 10, 0)
            )
        )
    }

    @Test
    fun bookingValidationReturnsClockErrorsForBadTimeChoices() {
        assertEquals(
            "Choose a start time using 30-minute slots from 08:00 AM to 06:00 PM.",
            validateBookingSelection(
                date = LocalDate.of(2026, 10, 5),
                startTime = "07:30",
                endTime = "11:00",
                now = LocalDateTime.of(2026, 10, 5, 10, 0)
            )
        )

        assertEquals(
            "Choose an end time using 30-minute slots from 08:00 AM to 06:00 PM.",
            validateBookingSelection(
                date = LocalDate.of(2026, 10, 5),
                startTime = "10:30",
                endTime = "18:30",
                now = LocalDateTime.of(2026, 10, 5, 10, 0)
            )
        )

        assertEquals(
            "End time must be after start time.",
            validateBookingSelection(
                date = LocalDate.of(2026, 10, 5),
                startTime = "11:00",
                endTime = "10:30",
                now = LocalDateTime.of(2026, 10, 5, 10, 0)
            )
        )
    }

    @Test
    fun bookingValidationRejectsAlreadyPassedTodaySlot() {
        assertEquals(
            "Choose a future booking start time.",
            validateBookingSelection(
                date = LocalDate.of(2026, 10, 5),
                startTime = "09:30",
                endTime = "10:30",
                now = LocalDateTime.of(2026, 10, 5, 10, 0)
            )
        )
    }

    @Test
    fun bookingValidationAllowsFutureDateAndTimeRange() {
        assertNull(
            validateBookingSelection(
                date = LocalDate.of(2026, 10, 6),
                startTime = "09:30",
                endTime = "10:30",
                now = LocalDateTime.of(2026, 10, 5, 10, 0)
            )
        )
    }
}
