package com.example.venue_booking_app

import com.example.venue_booking_app.ui.profileInitials
import org.junit.Assert.assertEquals
import org.junit.Test

class ProfileScreenTest {
    @Test
    fun profileInitialsUseFirstTwoNameParts() {
        assertEquals("JD", profileInitials("Jane Doe"))
        assertEquals("MJ", profileInitials("Mary Jane Watson"))
    }

    @Test
    fun profileInitialsHandleSingleBlankAndMissingNames() {
        assertEquals("A", profileInitials("Alice"))
        assertEquals("U", profileInitials(""))
        assertEquals("U", profileInitials(null))
    }
}
