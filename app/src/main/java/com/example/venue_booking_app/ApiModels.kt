package com.example.venue_booking_app

import com.google.gson.annotations.SerializedName

data class LoginRequest(
    val email: String,
    val password: String
)

data class LoginResponse(
    val token: String?,
    val accessToken: String?,
    val user: UserResponse?,
    val userId: String?,
    val id: String?,
    val email: String?,
    val firstName: String?,
    val lastName: String?,
    val role: String?,
    val roleName: String?
)

data class RegisterRequest(
    val firstName: String,
    val lastName: String,
    val email: String,
    val password: String
)

data class RegisterResponse(
    val message: String?,
    val token: String?,
    val accessToken: String?,
    val user: UserResponse?,
    val userId: String?,
    val id: String?,
    val email: String?,
    val firstName: String?,
    val lastName: String?,
    val role: String?,
    val roleName: String?
)

data class CreateBookingRequest(
    val venueId: String,
    val startTime: String,
    val endTime: String,
    val purpose: String,
    val documentType: String = "General",
    val documentUrl: String? = null,
    val requiredFeatureIds: List<String> = emptyList()
)

data class UserResponse(
    val userId: String?,
    val id: String?,
    val firstName: String?,
    val lastName: String?,
    val fullName: String?,
    val email: String?,
    val role: String?,
    val roleName: String?
) {
    val displayName: String
        get() = fullName
            ?: listOfNotNull(firstName, lastName)
                .joinToString(" ")
                .ifBlank { email ?: "AIS User" }

    val displayRole: String
        get() = roleName ?: role ?: "User"
}

data class FeatureResponse(
    val id: String?,
    val name: String?,
    val description: String?
)

data class CreateRoomRequest(
    val name: String,
    val code: String,
    val location: String,
    val capacity: Int,
    val type: String,
    val imageUrls: List<String>,
    val featureIds: List<String>
)

data class RoomImageUploadResponse(val imageUrl: String?)

data class UpdateRoomRequest(
    val name: String,
    val code: String,
    val location: String,
    val capacity: Int,
    val type: String,
    val imageUrls: List<String>,
    val featureIds: List<String>,
    val isUnderMaintenance: Boolean
)

data class RoomResponse(
    val id: String?,
    @SerializedName("name")
    val venueName: String?,
    @SerializedName("code")
    val venueCode: String?,
    val location: String?,
    val capacity: Int,
    @SerializedName("type")
    val venueType: String?,
    val features: List<FeatureResponse>?,
    val isUnderMaintenance: Boolean,
    val imageUrls: List<String>? = emptyList()
) {
    val roomName: String
        get() = venueName ?: "Unnamed venue"

    val roomCode: String?
        get() = venueCode

    val roomType: String?
        get() = venueType

    val isAvailable: Boolean
        get() = !isUnderMaintenance
}

data class BookingResponse(
    val id: String?,
    val bookingId: String?,
    val venueName: String?,
    val venueCode: String?,
    val location: String?,
    val startTime: String?,
    val endTime: String?,
    val status: String?,
    val purpose: String?
) {
    val roomName: String
        get() = venueName ?: "Unknown venue"

    val bookingDate: String
        get() = startTime?.substringBefore("T") ?: "Date unavailable"

    val displayTime: String
        get() = listOfNotNull(startTime, endTime)
            .joinToString(" - ")
            .ifBlank { "Time unavailable" }

    val displayStatus: String
        get() = status ?: "Unknown"
}

data class BookingListResponse(
    val value: List<BookingResponse>?,
    val items: List<BookingResponse>?,
    @SerializedName("Count")
    val count: Int?
) {
    val bookings: List<BookingResponse>
        get() = value ?: items ?: emptyList()
}
