package com.example.venue_booking_app

import com.google.gson.annotations.SerializedName

data class ResendVerificationRequest(val email: String)
data class UserRoleRequest(val roleId: Int)
data class UserStatusRequest(val isActive: Boolean)

data class PasswordResetRequest(val email: String)
data class ChangePasswordRequest(val currentPassword: String, val newPassword: String)
data class AvailabilityRequest(val venueId: String, val startTime: String, val endTime: String,
    val requiredFeatureIds: List<String> = emptyList())
data class AvailabilityResponse(val isAvailable: Boolean, val reason: String?, val conflictType: String?)
data class UpdateBookingRequest(val startTime: String, val endTime: String, val purpose: String,
    val documentType: String, val requiredFeatureIds: List<String>? = null)
data class RecurringBookingRequest(val venueId: String, val startDate: String, val endDate: String,
    val startTime: String, val endTime: String, val dayOfWeek: Int, val purpose: String,
    val documentType: String, val requiredFeatureIds: List<String> = emptyList())
data class UpdateProfileRequest(val firstName: String, val lastName: String, val email: String, val profileImageUrl: String?)
data class DocumentTypeRequest(val name: String, val description: String, val isActive: Boolean)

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
    val roleName: String?,
    val profileImageUrl: String? = null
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
    val purpose: String?,
    val venueId: String? = null,
    val documentType: String? = null,
    val documentUrl: String? = null,
    val requiredFeatures: String? = null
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
