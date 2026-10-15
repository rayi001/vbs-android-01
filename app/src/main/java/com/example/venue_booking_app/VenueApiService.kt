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
