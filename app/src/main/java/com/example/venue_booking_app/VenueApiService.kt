package com.example.venue_booking_app

import com.google.gson.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Url
import retrofit2.http.Multipart
import retrofit2.http.Part
import retrofit2.http.PUT
import retrofit2.http.Path
import okhttp3.MultipartBody

interface VenueApiService {
    @POST("api/Booking/{id}/send-reminder")
    suspend fun sendBookingReminder(@Path("id") id: String,
        @Header("Authorization") authorization: String): Response<JsonElement>

    @POST("api/Booking/trigger-reminders")
    suspend fun sendUpcomingReminders(@Header("Authorization") authorization: String): Response<JsonElement>
    @GET("api/Venue/daily-availability")
    suspend fun getDailyAvailability(@retrofit2.http.Query("date") date: String): Response<JsonElement>
    @POST("api/Feature")
    suspend fun createFeature(@Header("Authorization") authorization: String,
        @Body request: Map<String, String>): Response<JsonElement>

    @POST("api/DocumentType")
    suspend fun createDocumentType(@Header("Authorization") authorization: String,
        @Body request: Map<String, String>): Response<JsonElement>

    @PUT("api/DocumentType/{id}")
    suspend fun updateDocumentType(@Path("id") id: String, @Header("Authorization") authorization: String,
        @Body request: DocumentTypeRequest): Response<JsonElement>

    @retrofit2.http.DELETE("api/DocumentType/{id}")
    suspend fun deleteDocumentType(@Path("id") id: String,
        @Header("Authorization") authorization: String): Response<JsonElement>

    @GET("api/user/profile")
    suspend fun getMyProfile(@Header("Authorization") authorization: String): Response<UserResponse>

    @PUT("api/user/profile")
    suspend fun updateMyProfile(@Header("Authorization") authorization: String,
        @Body request: UpdateProfileRequest): Response<UserResponse>

    @Multipart
    @POST("api/user/upload-avatar")
    suspend fun uploadAvatar(@Header("Authorization") authorization: String,
        @Part file: MultipartBody.Part): Response<JsonElement>

    @PUT("api/Venue/{id}/toggle-maintenance")
    suspend fun toggleRoomMaintenance(@Path("id") id: String,
        @Header("Authorization") authorization: String): Response<JsonElement>

    @retrofit2.http.DELETE("api/Venue/{id}")
    suspend fun deleteRoom(@Path("id") id: String,
        @Header("Authorization") authorization: String): Response<JsonElement>

    @GET("api/Timetable/all")
    suspend fun getTimetable(): Response<JsonElement>

    @GET("api/Timetable/my-requests")
    suspend fun getMyImportRequests(@Header("Authorization") authorization: String): Response<JsonElement>

    @GET("api/Timetable/admin/requests")
    suspend fun getAdminImportRequests(@Header("Authorization") authorization: String): Response<JsonElement>

    @Multipart
    @POST("api/Timetable/request-import-document")
    suspend fun requestTimetableImport(@Header("Authorization") authorization: String,
        @Part file: MultipartBody.Part): Response<JsonElement>

    @POST("api/Timetable/request-import-original")
    suspend fun requestOriginalTimetable(@Header("Authorization") authorization: String): Response<JsonElement>

    @POST("api/Timetable/admin/requests/{id}/{action}")
    suspend fun reviewTimetableImport(@Path("id") id: String, @Path("action") action: String,
        @Header("Authorization") authorization: String, @Body request: Map<String, String>): Response<JsonElement>

    @POST("api/Booking/check-availability")
    suspend fun checkAvailability(@Body request: AvailabilityRequest): Response<AvailabilityResponse>

    @POST("api/Booking/recurring")
    suspend fun createRecurringBooking(@Header("Authorization") authorization: String,
        @Body request: RecurringBookingRequest): Response<JsonElement>

    @PUT("api/Booking/{id}")
    suspend fun updateBooking(@Path("id") id: String, @Header("Authorization") authorization: String,
        @Body request: UpdateBookingRequest): Response<JsonElement>

    @Multipart
    @POST("api/Booking/upload-document")
    suspend fun uploadBookingDocument(@Header("Authorization") authorization: String,
        @Part file: MultipartBody.Part): Response<JsonElement>

    @GET("api/DocumentType")
    suspend fun getDocumentTypes(): Response<JsonElement>

    @GET("api/Timetable/export")
    @retrofit2.http.Streaming
    suspend fun exportTimetable(@retrofit2.http.Query("format") format: String,
        @retrofit2.http.Query("venueId") venueId: String?): Response<okhttp3.ResponseBody>

    @POST("api/Auth/change-password")
    suspend fun changePassword(@Header("Authorization") authorization: String,
        @Body request: ChangePasswordRequest): Response<JsonElement>

    @POST("api/Booking/{id}/cancel")
    suspend fun cancelMyBooking(@Path("id") id: String,
        @Header("Authorization") authorization: String): Response<JsonElement>

    @Multipart
    @POST("api/Timetable/admin/import-document")
    suspend fun importAdminTimetable(@Header("Authorization") authorization: String,
        @Part file: MultipartBody.Part,
        @Part("lecturerId") lecturerId: okhttp3.RequestBody?): Response<JsonElement>

    @POST("api/Timetable/admin/import-original")
    suspend fun importOriginalTimetable(@Header("Authorization") authorization: String,
        @Body request: Map<String, String>): Response<JsonElement>

    @GET("api/user")
    suspend fun getAdminUsers(@Header("Authorization") authorization: String): Response<JsonElement>

    @PUT("api/user/{id}/role")
    suspend fun setUserRole(@Path("id") id: String, @Header("Authorization") authorization: String,
        @Body request: UserRoleRequest): Response<JsonElement>

    @PUT("api/user/{id}/status")
    suspend fun setUserStatus(@Path("id") id: String, @Header("Authorization") authorization: String,
        @Body request: UserStatusRequest): Response<JsonElement>

    @retrofit2.http.DELETE("api/user/{id}")
    suspend fun deleteAdminUser(@Path("id") id: String, @Header("Authorization") authorization: String): Response<JsonElement>

    @POST("api/admin/users/{id}/verify-email")
    suspend fun verifyAdminUserEmail(@Path("id") id: String, @Header("Authorization") authorization: String): Response<JsonElement>

    @GET("api/Booking/all")
    suspend fun getAllReservations(@Header("Authorization") authorization: String): Response<JsonElement>

    @POST("api/Booking/{id}/{action}")
    suspend fun manageReservation(
        @Path("id") id: String,
        @Path("action") action: String,
        @Header("Authorization") authorization: String,
        @Body request: Map<String, String>
    ): Response<JsonElement>

    @POST("api/EmailVerification/resend")
    suspend fun resendVerification(@Body request: ResendVerificationRequest): Response<RegisterResponse>

    @GET("api/Auth/sso-config")
    suspend fun getSsoConfig(): Response<JsonElement>

    @POST("api/password-reset/request")
    suspend fun requestPasswordReset(@Body request: PasswordResetRequest): Response<JsonElement>

    @GET("api/Feature")
    suspend fun getFeatures(): Response<List<FeatureResponse>>

    @Multipart
    @POST("api/Venue/upload-image")
    suspend fun uploadRoomImage(@Header("Authorization") authorization: String,
        @Part file: MultipartBody.Part): Response<RoomImageUploadResponse>

    @POST("api/Venue")
    suspend fun createRoom(@Header("Authorization") authorization: String,
        @Body request: CreateRoomRequest): Response<RoomResponse>

    @GET("api/Venue/{id}")
    suspend fun getRoom(@Path("id") id: String): Response<RoomResponse>

    @PUT("api/Venue/{id}")
    suspend fun updateRoom(@Path("id") id: String,
        @Header("Authorization") authorization: String,
        @Body request: UpdateRoomRequest): Response<RoomResponse>

    @POST("api/Auth/login")
    suspend fun login(
        @Body request: LoginRequest
    ): Response<LoginResponse>

    @POST("api/Auth/register")
    suspend fun register(
        @Body request: RegisterRequest
    ): Response<RegisterResponse>

    @GET("api/Venue")
    suspend fun getRooms(): Response<List<RoomResponse>>

    @GET("api/Booking/my-bookings")
    suspend fun getMyBookings(
        @Header("Authorization")
        authorization: String
    ): Response<JsonElement>

    @POST("api/Booking")
    suspend fun createBooking(
        @Header("Authorization")
        authorization: String,
        @Body request: CreateBookingRequest
    ): Response<BookingResponse>

    @GET
    suspend fun getAdminResource(
        @Url url: String,
        @Header("Authorization")
        authorization: String
    ): Response<JsonElement>
}
