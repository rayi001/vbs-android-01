package com.example.venue_booking_app

import com.example.venue_booking_app.ui.validateNewRoom
import com.example.venue_booking_app.ui.isRoomImageUrl
import org.junit.Assert.*
import org.junit.Test

class AddRoomValidationTest {
    @Test fun requiresRoomDetailsAndPositiveCapacity() {
        assertNull(validateNewRoom("Lecture Room A101", "A101", "Building A", "40"))
        assertNotNull(validateNewRoom(" ", "A101", "Building A", "40"))
        assertNotNull(validateNewRoom("Room", " ", "Building A", "40"))
        assertNotNull(validateNewRoom("Room", "A101", " ", "40"))
        listOf("0", "-1", "2.5", "abc", "999999999999").forEach {
            assertNotNull(validateNewRoom("Room", "A101", "Building A", it))
        }
    }

    @Test fun acceptsOnlyWebImageUrlsWithHosts() {
        assertTrue(isRoomImageUrl("https://example.com/room.jpg"))
        assertTrue(isRoomImageUrl("http://127.0.0.1:5298/uploads/venues/room.jpg"))
        listOf("file:///photo.jpg", "content://photos/1", "https:///photo.jpg", "not a url", "javascript:alert(1)").forEach {
            assertFalse(isRoomImageUrl(it))
        }
    }
}
