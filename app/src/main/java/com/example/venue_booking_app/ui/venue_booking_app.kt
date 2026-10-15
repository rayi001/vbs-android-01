package com.example.venue_booking_app.ui

import androidx.compose.runtime.*
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.venue_booking_app.*
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch
import retrofit2.Response

object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val HOME = "home"
    const val ADMIN = "admin"
    const val ADMIN_ROOM_CATALOG = "admin_room_catalog"
    const val ADMIN_AUDIT_TRAIL = "admin_audit_trail"
    const val ROOMS = "rooms"
    const val BOOKINGS = "bookings"
    const val PROFILE = "profile"
}

@Composable
fun venue_booking_app() {

    val navController = rememberNavController()
    val coroutineScope = rememberCoroutineScope()

    var token by remember {
        mutableStateOf("")
    }

    var currentUser by remember {
        mutableStateOf<UserResponse?>(null)
    }

    var rooms by remember {
        mutableStateOf<List<RoomResponse>>(emptyList())
    }

    var bookings by remember {
        mutableStateOf<List<BookingResponse>>(emptyList())
    }

    var roomsLoading by remember {
        mutableStateOf(false)
    }

    var bookingsLoading by remember {
        mutableStateOf(false)
    }

    var roomsError by remember {
        mutableStateOf<String?>(null)
    }

    var bookingsError by remember {
        mutableStateOf<String?>(null)
    }

    NavHost(
        navController = navController,
        startDestination = Routes.LOGIN
    ) {

        composable(Routes.LOGIN) {
            val loginAction: LoginAction = { email, password, updateStatus ->
                coroutineScope.launch {
                    updateStatus(
                        true,
                        "Signing in..."
                    )

                    try {
                        val response =
                            RetrofitClient.api.login(
                                LoginRequest(
                                    email = email,
                                    password = password
                                )
                            )

                        if (response.isSuccessful) {
                            val result = response.body()

                            if (result != null) {
                                val loginToken =
                                    result.accessToken
                                        ?: result.token
                                        ?: ""

                                if (loginToken.isBlank()) {
                                    updateStatus(
                                        false,
                                        "Login response did not include a token."
                                    )
                                } else {
                                    token = loginToken
                                    currentUser = result.user
                                        ?: UserResponse(
                                            userId = result.userId,
                                            id = result.id,
                                            firstName = result.firstName,
                                            lastName = result.lastName,
                                            fullName = null,
                                            email = result.email,
                                            role = result.role,
                                            roleName = result.roleName
                                        )

                                    updateStatus(
                                        false,
                                        ""
                                    )

                                    navController.navigate(
                                        Routes.HOME
                                    ) {
                                        popUpTo(Routes.LOGIN) {
                                            inclusive = true
                                        }
                                    }
                                }
                            } else {
                                updateStatus(
                                    false,
                                    "Empty API response."
                                )
                            }
                        } else {
                            updateStatus(
                                false,
                                "Login failed: ${
                                    response.code()
                                }"
                            )
                        }

                    } catch (exception: Exception) {
                        updateStatus(
                            false,
                            exception.message
                                ?: "Cannot connect to API."
                        )
                    }
                }
            }

            LoginScreen(
                onLogin = loginAction,

                onRegisterClick = {
                    navController.navigate(
                        Routes.REGISTER
                    )
                }
            )
        }

        composable(Routes.REGISTER) {
            RegisterScreen(
                onRegister = {
                        firstName,
                        lastName,
                        email,
                        password,
                        updateStatus ->

                    coroutineScope.launch {
                        updateStatus(
                            true,
                            "Creating account..."
                        )

                        try {
                            val response =
                                RetrofitClient.api.register(
                                    RegisterRequest(
                                        firstName = firstName,
                                        lastName = lastName,
                                        email = email,
                                        password = password
                                    )
                                )

                            if (response.isSuccessful) {
                                updateStatus(
                                    false,
                                    "Account created."
                                )
                                val result = response.body()
                                val registerToken =
                                    result?.accessToken
                                        ?: result?.token
                                        ?: ""

                                if (registerToken.isNotBlank()) {
                                    token = registerToken
                                    currentUser = result?.user
                                        ?: UserResponse(
                                            userId = result?.userId,
                                            id = result?.id,
                                            firstName = result?.firstName
                                                ?: firstName,
                                            lastName = result?.lastName
                                                ?: lastName,
                                            fullName = null,
                                            email = result?.email ?: email,
                                            role = result?.role,
                                            roleName = result?.roleName
                                                ?: "Lecturer"
                                        )

                                    navController.navigate(
                                        Routes.HOME
                                    ) {
                                        popUpTo(Routes.LOGIN) {
                                            inclusive = true
                                        }
                                    }
                                } else {
                                    navController.popBackStack()
                                }
                            } else {
                                updateStatus(
                                    false,
                                    "Registration failed: ${
                                        response.code()
                                    }"
                                )
                            }
                        } catch (exception: Exception) {
                            updateStatus(
                                false,
                                exception.message
                                    ?: "Cannot connect to API."
                            )
                        }
                    }
                },

                onBackClick = {
                    navController.popBackStack()
                }
            )
        }

        composable(Routes.HOME) {
            HomeScreen(
                user = currentUser,

                onExploreRoomsClick = {
                    navController.navigate(Routes.ROOMS)
                },

                onBookingsClick = {
                    if (token.isBlank()) {
                        navigateToLogin(navController)
                    } else {
                        navController.navigate(Routes.BOOKINGS)
                    }
                },

                onProfileClick = {
                    navController.navigate(Routes.PROFILE)
                },

                onAdminPortalClick = {
                    navController.navigate(Routes.ADMIN)
                },

                onAdminRoomCatalogClick = {
                    navController.navigate(Routes.ADMIN_ROOM_CATALOG)
                },

                onSystemAuditTrailClick = {
                    navController.navigate(Routes.ADMIN_AUDIT_TRAIL)
                },

                onLogoutClick = {
                    token = ""
                    currentUser = null
                    rooms = emptyList()
                    bookings = emptyList()

                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.HOME) {
                            inclusive = true
                        }
                    }
                }
            )
        }

        composable(Routes.ADMIN_AUDIT_TRAIL) {
            LaunchedEffect(currentUser) {
                if (!isAdminUser(currentUser)) {
                    navController.navigate(Routes.HOME) {
                        launchSingleTop = true
                    }
                }
            }

            AdminAuditTrailScreen(
                token = token,
                onBackClick = {
                    navController.navigate(Routes.HOME) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(Routes.ADMIN_ROOM_CATALOG) {
            var refreshTick by remember {
                mutableStateOf(0)
            }

            LaunchedEffect(currentUser, refreshTick) {
                if (!isAdminUser(currentUser)) {
                    navController.navigate(Routes.HOME) {
                        launchSingleTop = true
                    }
                    return@LaunchedEffect
                }

                roomsLoading = true
                roomsError = null

                loadRooms(
                    onSuccess = {
                        rooms = it
                        roomsLoading = false
                    },
                    onError = {
                        rooms = emptyList()
                        roomsError = it
                        roomsLoading = false
                    }
                )
            }

            AdminRoomCatalogScreen(
                token = token,
                rooms = rooms,
                isLoading = roomsLoading,
                errorMessage = roomsError,
                onBackClick = {
                    navController.navigate(Routes.HOME) {
                        launchSingleTop = true
                    }
                },
                onRefreshClick = {
                    refreshTick += 1
                }
            )
        }

        composable(Routes.ADMIN) {
            AdminPortalScreen(
                token = token,
                onBackClick = {
                    navController.navigate(Routes.HOME) {
                        launchSingleTop = true
                    }
                },
                onLogoutClick = {
                    token = ""
                    currentUser = null
                    rooms = emptyList()
                    bookings = emptyList()
                    navigateToLogin(navController)
                }
            )
        }

        composable(Routes.ROOMS) {
            LaunchedEffect(Unit) {
                roomsLoading = true
                roomsError = null

                loadRooms(
                    onSuccess = {
                        rooms = it
                        roomsLoading = false
                    },
                    onError = {
                        rooms = emptyList()
                        roomsError = it
                        roomsLoading = false
                    }
                )
            }

            RoomsScreen(
                rooms = rooms,
                isLoading = roomsLoading,
                errorMessage = roomsError,
                onBackClick = {
                    navController.popBackStack()
                },
                onBookRoomClick = { room, date, startTime, endTime ->
                    if (token.isBlank()) {
                        navigateToLogin(navController)
                    } else {
                        coroutineScope.launch {
                            roomsLoading = true
                            roomsError = null

                            createBooking(
                                token = token,
                                room = room,
                                date = date,
                                startTime = startTime,
                                endTime = endTime,
                                onSuccess = {
                                    roomsLoading = false
                                    navController.navigate(Routes.BOOKINGS)
                                },
                                onError = {
                                    roomsLoading = false
                                    roomsError = it
                                }
                            )
                        }
                    }
                }
            )
        }

        composable(Routes.BOOKINGS) {
            LaunchedEffect(token) {
                if (token.isBlank()) {
                    bookings = emptyList()
                    bookingsLoading = false
                    bookingsError = null
                    navigateToLogin(navController)
                    return@LaunchedEffect
                }

                bookingsLoading = true
                bookingsError = null

                loadBookings(
                    token = token,
                    onSuccess = {
                        bookings = it
                        bookingsLoading = false
                    },
                    onError = {
                        bookings = emptyList()
                        bookingsLoading = false
                        if (
                            it.contains("sign in", ignoreCase = true) ||
                            it.contains("token", ignoreCase = true) ||
                            it.contains("expired", ignoreCase = true)
                        ) {
                            token = ""
                            currentUser = null
                            bookingsError = null
                            navigateToLogin(navController)
                        } else {
                            bookingsError = it
                        }
                    }
                )
            }

            BookingsScreen(
                bookings = bookings,
                isLoading = bookingsLoading,
                errorMessage = bookingsError,
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }

        composable(Routes.PROFILE) {
            ProfileScreen(
                user = currentUser,
                onBackClick = {
                    navController.popBackStack()
                },
                onLogoutClick = {
                    token = ""
                    currentUser = null
                    navigateToLogin(navController)
                }
            )
        }
    }
}



private fun navigateToLogin(
    navController: NavHostController
) {
    navController.navigate(Routes.LOGIN) {
        popUpTo(0)
        launchSingleTop = true
    }
}

private suspend fun loadRooms(
    onSuccess: (List<RoomResponse>) -> Unit,
    onError: (String) -> Unit
) {
    try {
        val response =
            RetrofitClient.api.getRooms()

        if (response.isSuccessful) {
            onSuccess(response.body().orEmpty())
        } else {
            onError(
                apiErrorMessage(
                    response,
                    "Rooms request failed: HTTP ${response.code()}"
                )
            )
        }
    } catch (exception: Exception) {
        onError(apiConnectionMessage(exception))
    }
}

private suspend fun loadBookings(
    token: String,
    onSuccess: (List<BookingResponse>) -> Unit,
    onError: (String) -> Unit
) {
    val cleanToken = token.trim()
    if (cleanToken.isBlank()) {
        onError("Please sign in again before opening bookings.")
        return
    }

    try {
        val response =
            RetrofitClient.api.getMyBookings(
                authorization = "Bearer $cleanToken"
            )

        if (response.isSuccessful) {
            onSuccess(parseBookings(response.body()))
        } else if (response.code() == 401) {
            onError("Your login token is invalid or expired. Please sign in again.")
        } else {
            onError(
                apiErrorMessage(
                    response,
                    "Bookings request failed: HTTP ${response.code()}"
                )
            )
        }
    } catch (exception: Exception) {
        onError(apiConnectionMessage(exception))
    }
}

private suspend fun createBooking(
    token: String,
    room: RoomResponse,
    date: String,
    startTime: String,
    endTime: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    val cleanToken = token.trim()
    val venueId = room.id

    if (cleanToken.isBlank()) {
        onError("Please sign in again before booking a room.")
        return
    }

    if (venueId.isNullOrBlank()) {
        onError("This room is missing a venue ID.")
        return
    }

    try {
        val bookingStart =
            "${date}T${startTime}:00"
        val bookingEnd =
            "${date}T${endTime}:00"

        val response =
            RetrofitClient.api.createBooking(
                authorization = "Bearer $cleanToken",
                request = CreateBookingRequest(
                    venueId = venueId,
                    startTime = bookingStart,
                    endTime = bookingEnd,
                    purpose = "Android app booking for ${room.roomName}",
                    documentType = "General"
                )
            )

        if (response.isSuccessful) {
            onSuccess()
        } else if (response.code() == 401) {
            onError("Your login token is invalid or expired. Please sign in again.")
        } else if (response.code() == 400) {
            onError(
                apiErrorMessage(
                    response,
                    "Booking failed. The selected time may already be booked or invalid."
                )
            )
        } else {
            onError(
                apiErrorMessage(
                    response,
                    "Booking failed: HTTP ${response.code()}"
                )
            )
        }
    } catch (exception: Exception) {
        onError(apiConnectionMessage(exception))
    }
}

private fun parseBookings(
    body: JsonElement?
): List<BookingResponse> {
    if (body == null || body.isJsonNull) {
        return emptyList()
    }

    val gson = Gson()
    val listType =
        object : TypeToken<List<BookingResponse>>() {}.type

    return when {
        body.isJsonArray -> gson.fromJson(body, listType)

        body.isJsonObject -> {
            val jsonObject = body.asJsonObject
            val array =
                jsonObject.get("value")
                    ?: jsonObject.get("items")
                    ?: jsonObject.get("Value")
                    ?: jsonObject.get("Items")

            if (array != null && array.isJsonArray) {
                gson.fromJson(array, listType)
            } else {
                emptyList()
            }
        }

        else -> emptyList()
    }
}

private fun apiConnectionMessage(
    exception: Exception
): String =
    when (exception) {
        is ConnectException,
        is SocketTimeoutException,
        is UnknownHostException -> {
            "Cannot reach the API. Use Android Emulator with 10.0.2.2, or start the backend on your PC network IP for a real phone."
        }

        else -> exception.message ?: "Cannot connect to API."
    }

private fun apiErrorMessage(
    response: Response<*>,
    fallback: String
): String {
    val errorText =
        response.errorBody()?.string().orEmpty()

    if (errorText.isBlank()) {
        return fallback
    }

    return runCatching {
        val json =
            JsonParser.parseString(errorText).asJsonObject
        json.get("message")?.asString
            ?: json.get("title")?.asString
            ?: fallback
    }.getOrElse {
        errorText.ifBlank { fallback }
    }
}
