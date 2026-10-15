package com.example.venue_booking_app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.venue_booking_app.RetrofitClient
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

data class AdminUserAccount(
    val id: String,
    val name: String,
    val email: String,
    val role: String,
    val isActive: Boolean
)

data class AdminReservation(
    val id: String,
    val userName: String,
    val userEmail: String,
    val venueName: String,
    val venueCode: String,
    val location: String,
    val startTime: String,
    val endTime: String,
    val type: String,
    val purpose: String,
    val status: String
)

@Composable
fun AdminPortalScreen(
    token: String,
    onBackClick: () -> Unit,
    onLogoutClick: () -> Unit
) {
    var selectedTab by remember {
        mutableStateOf(AdminPortalTab.Users)
    }
    var users by remember {
        mutableStateOf(sampleAdminUsers())
    }
    var usingLiveUsers by remember { mutableStateOf(false) }
    var reservations by remember {
        mutableStateOf(emptyList<AdminReservation>())
    }
    var isLoading by remember {
        mutableStateOf(false)
    }
    var errorMessage by remember {
        mutableStateOf<String?>(null)
    }
    var errorDialogMessage by remember {
        mutableStateOf<String?>(null)
    }
    var showTimetableImportDialog by remember {
        mutableStateOf(false)
    }

    LaunchedEffect(errorMessage) {
        if (
            errorMessage?.contains("sign in", ignoreCase = true) == true ||
            errorMessage?.let { isFailureStatus(it) } == true
        ) {
            errorDialogMessage = errorMessage
        }
    }

    LaunchedEffect(token) {
        if (token.isBlank()) {
            errorMessage = "Sign in again to load live admin data."
            return@LaunchedEffect
        }

        isLoading = true
        errorMessage = null

        loadAdminPortalData(
            token = token,
            onSuccess = { loadedUsers, loadedReservations ->
                if (loadedUsers.isNotEmpty()) {
                    users = loadedUsers
                    usingLiveUsers = true
                }
                reservations = loadedReservations
                errorMessage = when {
                    loadedUsers.isEmpty() && loadedReservations.isEmpty() ->
                        "No live admin entries were returned."
                    loadedUsers.isEmpty() ->
                        "Live reservations loaded. User accounts are using fallback data."
                    loadedReservations.isEmpty() ->
                        "Live users loaded. No reservations were returned by the API."
                    else -> null
                }
                isLoading = false
            },
            onError = {
                errorMessage = it
                isLoading = false
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E1729))
            .padding(16.dp)
    ) {
        ScreenHeader(
            title = "Admin Portal",
            onBackClick = onBackClick
        )

        Spacer(modifier = Modifier.height(14.dp))

        TabRow(
            selectedTabIndex = selectedTab.ordinal,
            containerColor = Color(0xFF111A2B),
            contentColor = Color.White
        ) {
            AdminPortalTab.entries.forEach { tab ->
                Tab(
                    selected = selectedTab == tab,
                    onClick = {
                        selectedTab = tab
                    },
                    text = {
                        Text(tab.title)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (isLoading || errorMessage != null) {
            AdminStatusBanner(
                isLoading = isLoading,
                message = errorMessage
            )

            Spacer(modifier = Modifier.height(10.dp))
        }

        Box(
            modifier = Modifier.weight(1f)
        ) {
            when (selectedTab) {
                AdminPortalTab.Users -> UserManagementPanel(
                    users = users,
                    onRoleChange = { userId, role ->
                        users = updateUserRole(users, userId, role)
                    },
                    onToggleStatus = { userId ->
                        users = toggleUserStatus(users, userId)
                    },
                    onDelete = { userId ->
                        users = users.filterNot { it.id == userId }
                    }
                )

                AdminPortalTab.Reservations -> ReservationManagementPanel(
                    reservations = reservations,
                    onCancel = { reservationId ->
                        reservations =
                            updateReservationStatus(
                                reservations,
                                reservationId,
                                "Cancelled"
                            )
                    },
                    onReallocate = { reservationId ->
                        reservations =
                            updateReservationStatus(
                                reservations,
                                reservationId,
                                "Reallocation needed"
                            )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = {
                showTimetableImportDialog = true
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF66A5FF),
                contentColor = Color.White
            )
        ) {
            Text(
                text = "Timetable Import & Room Allocation",
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = onLogoutClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = Color(0xFFFF8A8A)
            )
        ) {
            Text(
                text = "Logout",
                fontWeight = FontWeight.Bold
            )
        }
    }

    if (showTimetableImportDialog) {
        TimetableImportRoomAllocationDialog(
            lecturers = if (usingLiveUsers) users.filter { it.role.equals("Lecturer", ignoreCase = true) } else emptyList(),
            onDismiss = {
                showTimetableImportDialog = false
            }
        )
    }

    AppErrorDialog(
        title = "Admin portal error",
        message = errorDialogMessage,
        onDismiss = {
            errorDialogMessage = null
        }
    )
}

@Composable
private fun AdminDropdownField(
    label: String,
    value: String,
    expanded: Boolean,
    options: List<String>,
    onExpandedChange: (Boolean) -> Unit,
    onSelect: (String) -> Unit
) {
    Box(
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedButton(
            onClick = {
                onExpandedChange(true)
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = Color.White
            )
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = label,
                    color = Color(0xFF9EABC1),
                    fontSize = 12.sp
                )
                Text(
                    text = value,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = {
                onExpandedChange(false)
            }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(option)
                    },
                    onClick = {
                        onSelect(option)
                    }
                )
            }
        }
    }
}

@Composable
private fun adminTextFieldColors() =
    OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedLabelColor = Color(0xFFAAA8FF),
        unfocusedLabelColor = Color(0xFF9EABC1),
        focusedBorderColor = Color(0xFF66A5FF),
        unfocusedBorderColor = Color(0xFF2C3A55),
        cursorColor = Color(0xFF66A5FF)
    )

@Composable
private fun AdminStatusBanner(
    isLoading: Boolean,
    message: String?
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF111A2B)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = Color(0xFFAAA8FF)
                )
            }

            Text(
                text = if (isLoading) {
                    "Loading live admin data..."
                } else {
                    message.orEmpty()
                },
                color = if (isLoading) {
                    Color(0xFFADB9CD)
                } else {
                    Color(0xFFFFC66D)
                },
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun UserManagementPanel(
    users: List<AdminUserAccount>,
    onRoleChange: (String, String) -> Unit,
    onToggleStatus: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    AdminSectionCard(
        title = "User Accounts & Role Management",
        subtitle = "${users.size} accounts · Manage Administrators & Lecturers"
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(users, key = { it.id }) { user ->
                UserAccountRow(
                    user = user,
                    onRoleChange = {
                        onRoleChange(user.id, it)
                    },
                    onToggleStatus = {
                        onToggleStatus(user.id)
                    },
                    onDelete = {
                        onDelete(user.id)
                    }
                )
            }
        }
    }
}

@Composable
private fun ReservationManagementPanel(
    reservations: List<AdminReservation>,
    onCancel: (String) -> Unit,
    onReallocate: (String) -> Unit
) {
    AdminSectionCard(
        title = "All Reservations",
        subtitle = "${reservations.size} reservations · Review and update bookings"
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (reservations.isEmpty()) {
                item {
                    Text(
                        text = "No reservations found.",
                        color = Color(0xFF9EABC1),
                        fontSize = 14.sp
                    )
                }
            }

            items(reservations, key = { it.id }) { reservation ->
                ReservationRow(
                    reservation = reservation,
                    onCancel = {
                        onCancel(reservation.id)
                    },
                    onReallocate = {
                        onReallocate(reservation.id)
                    }
                )
            }
        }
    }
}

@Composable
private fun AdminSectionCard(
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1B2940)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = subtitle,
                    color = Color(0xFF9EABC1),
                    fontSize = 13.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            content()
        }
    }
}

@Composable
private fun UserAccountRow(
    user: AdminUserAccount,
    onRoleChange: (String) -> Unit,
    onToggleStatus: () -> Unit,
    onDelete: () -> Unit
) {
    var roleExpanded by remember {
        mutableStateOf(false)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF202D42)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp)
                ) {
                    Text(
                        text = user.name,
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = user.email,
                        color = Color(0xFF9EABC1),
                        fontSize = 14.sp
                    )
                }

                StatusPill(
                    text = if (user.isActive) "Active" else "Disabled",
                    color = if (user.isActive) {
                        Color(0xFF2ED89B)
                    } else {
                        Color(0xFFFF8A8A)
                    }
                )
            }

            Box(
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = {
                        roleExpanded = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color.White
                    )
                ) {
                    Text(user.role)
                }

                DropdownMenu(
                    expanded = roleExpanded,
                    onDismissRequest = {
                        roleExpanded = false
                    }
                ) {
                    adminRoles().forEach { role ->
                        DropdownMenuItem(
                            text = {
                                Text(role)
                            },
                            onClick = {
                                onRoleChange(role)
                                roleExpanded = false
                            }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onToggleStatus,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFF454E)
                    )
                ) {
                    Text(if (user.isActive) "Disable" else "Enable")
                }

                Button(
                    onClick = onDelete,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFE9272F)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete")
                }
            }
        }
    }
}

@Composable
private fun ReservationRow(
    reservation: AdminReservation,
    onCancel: () -> Unit,
    onReallocate: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF202D42)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp)
                ) {
                    Text(
                        text = reservation.userName,
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = reservation.userEmail,
                        color = Color(0xFF9EABC1),
                        fontSize = 14.sp
                    )
                }

                StatusPill(
                    text = reservation.status,
                    color = reservationStatusColor(reservation.status)
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReservationDetailBlock(
                    label = reservation.venueName,
                    value = "${reservation.venueCode} - ${reservation.location}"
                )
                ReservationDetailBlock(
                    label = "Start",
                    value = reservation.startTime
                )
                ReservationDetailBlock(
                    label = "End",
                    value = reservation.endTime
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(
                    text = reservation.type,
                    color = Color(0xFF9B5DF5)
                )
                Text(
                    text = reservation.purpose,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onReallocate,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color(0xFF66A5FF)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reallocate")
                }

                Button(
                    onClick = onCancel,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFF454E)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cancel")
                }
            }
        }
    }
}

@Composable
private fun ReservationDetailBlock(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(
                color = Color(0xFF111A2B),
                shape = RoundedCornerShape(10.dp)
            )
            .border(
                width = 1.dp,
                color = Color(0xFF2C3A55),
                shape = RoundedCornerShape(10.dp)
            )
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = value,
            color = Color(0xFF9EABC1),
            fontSize = 13.sp
        )
    }
}

@Composable
private fun StatusPill(
    text: String,
    color: Color
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = color.copy(alpha = 0.16f)
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(
                horizontal = 12.dp,
                vertical = 6.dp
            )
        )
    }
}

fun adminRoles(): List<String> =
    listOf("Administrator", "Lecturer")

fun timetableImportTerms(): List<String> =
    listOf("Semester 1", "Semester 2", "Summer School")

fun roomAllocationModes(): List<String> =
    listOf("Best fit", "Capacity first", "Accessibility first")

fun buildTimetableAllocationSummary(
    timetableName: String,
    term: String,
    allocationMode: String,
    minimumCapacity: String
): String {
    val batch = timetableName.ifBlank { "New timetable batch" }
    val capacity = minimumCapacity.ifBlank { "0" }

    return "$batch will be imported for $term using $allocationMode room allocation with capacity $capacity+."
}

fun updateUserRole(
    users: List<AdminUserAccount>,
    userId: String,
    role: String
): List<AdminUserAccount> =
    users.map { user ->
        if (user.id == userId) {
            user.copy(role = role)
        } else {
            user
        }
    }

fun toggleUserStatus(
    users: List<AdminUserAccount>,
    userId: String
): List<AdminUserAccount> =
    users.map { user ->
        if (user.id == userId) {
            user.copy(isActive = !user.isActive)
        } else {
            user
        }
    }

fun updateReservationStatus(
    reservations: List<AdminReservation>,
    reservationId: String,
    status: String
): List<AdminReservation> =
    reservations.map { reservation ->
        if (reservation.id == reservationId) {
            reservation.copy(status = status)
        } else {
            reservation
        }
    }

private suspend fun loadAdminPortalData(
    token: String,
    onSuccess: (List<AdminUserAccount>, List<AdminReservation>) -> Unit,
    onError: (String) -> Unit
) {
    val cleanToken = token.trim()
    if (cleanToken.isBlank()) {
        onError("Sign in again to load admin data.")
        return
    }

    try {
        coroutineScope {
            val usersRequest = async {
                loadFirstAdminResource(
                    token = cleanToken,
                    paths = adminUserPaths()
                )
            }
            val reservationsRequest = async {
                loadFirstAdminResource(
                    token = cleanToken,
                    paths = adminReservationPaths()
                )
            }

            val userResult = usersRequest.await()
            val reservationResult = reservationsRequest.await()
            val users = userResult.getOrNull()
                ?.let { parseAdminUsers(it) }
                .orEmpty()
            val reservations = reservationResult.getOrNull()
                ?.let { parseAdminReservations(it) }
                .orEmpty()

            if (users.isEmpty() && reservations.isEmpty()) {
                val reason = userResult.exceptionOrNull()?.message
                    ?: reservationResult.exceptionOrNull()?.message
                    ?: "The admin API returned no entries."
                onError(reason)
            } else {
                onSuccess(users, reservations)
            }
        }
    } catch (exception: Exception) {
        onError(exception.message ?: "Cannot load admin data.")
    }
}

private suspend fun loadFirstAdminResource(
    token: String,
    paths: List<String>
): Result<JsonElement> {
    var lastError = "Admin endpoint was not found."

    paths.forEach { path ->
        try {
            val response =
                RetrofitClient.api.getAdminResource(
                    url = path,
                    authorization = "Bearer $token"
                )

            if (response.isSuccessful) {
                val body = response.body()
                if (body != null && !body.isJsonNull) {
                    return Result.success(body)
                }
                lastError = "$path returned an empty response."
            } else {
                lastError = "$path failed with HTTP ${response.code()}."
            }
        } catch (exception: Exception) {
            lastError = exception.message ?: "Cannot connect to $path."
        }
    }

    return Result.failure(IllegalStateException(lastError))
}

fun parseAdminUsers(
    body: JsonElement
): List<AdminUserAccount> =
    extractJsonArray(
        body = body,
        arrayKeys = userArrayKeys()
    )
        .mapNotNull { element ->
            val item = element.takeIf { it.isJsonObject }?.asJsonObject
                ?: return@mapNotNull null
            val firstName = item.text("firstName", "first_name", "FirstName")
            val lastName = item.text("lastName", "last_name", "LastName")
            val name = item.text(
                "fullName",
                "full_name",
                "name",
                "userName",
                "UserName"
            )
                ?: listOfNotNull(firstName, lastName)
                    .joinToString(" ")
                    .ifBlank { null }
                ?: item.text("email", "Email")
                ?: "Unknown user"
            val email = item.text("email", "Email")
                ?: "Email unavailable"
            val id = item.text("id", "userId", "user_id", "UserId")
                ?: email
            val role = normalizeAdminRole(
                item.text("roleName", "role", "Role", "role_name")
            )
            val statusText = item.text("status", "Status")
            val isActive = item.boolean("isActive", "active")
                ?: !statusText.equals("Inactive", ignoreCase = true) &&
                    !statusText.equals("Disabled", ignoreCase = true)

            AdminUserAccount(
                id = id,
                name = name,
                email = email,
                role = role,
                isActive = isActive
            )
        }

fun parseAdminReservations(
    body: JsonElement
): List<AdminReservation> =
    extractJsonArray(
        body = body,
        arrayKeys = reservationArrayKeys()
    )
        .mapNotNull { element ->
            val item = element.takeIf { it.isJsonObject }?.asJsonObject
                ?: return@mapNotNull null
            val id = item.text("id", "bookingId", "booking_id", "BookingId")
                ?: return@mapNotNull null
            val userName = item.text(
                "userName",
                "bookedBy",
                "bookedByName",
                "fullName",
                "userFullName",
                "full_name",
                "user_full_name",
                "name"
            ) ?: "Unknown user"
            val userEmail = item.text("userEmail", "user_email", "email", "Email")
                ?: "Email unavailable"
            val roomId = item.text("roomId", "room_id", "venueId", "venue_id")
            val venueName = item.text("venueName", "roomName", "room_name", "venue_name")
                ?: roomId?.let { "Room $it" }
                ?: "Unknown venue"
            val venueCode = item.text("venueCode", "roomCode", "room_code", "code")
                ?: roomId
                ?: "-"
            val location = item.text("location", "venueLocation", "venue_location")
                ?: "Location unavailable"
            val bookingDate = item.text("bookingDate", "booking_date", "date")
            val startTime = item.text("startTime", "start_time", "bookingStart", "start")
                ?: "Start unavailable"
            val endTime = item.text("endTime", "end_time", "bookingEnd", "end")
                ?: "End unavailable"

            AdminReservation(
                id = id,
                userName = userName,
                userEmail = userEmail,
                venueName = venueName,
                venueCode = venueCode,
                location = location,
                startTime = combineBookingDateAndTime(bookingDate, startTime),
                endTime = combineBookingDateAndTime(bookingDate, endTime),
                type = item.text("documentType", "document_type", "type", "bookingType")
                    ?: "General",
                purpose = item.text("purpose", "description")
                    ?: "No purpose provided",
                status = item.text("status", "Status")
                    ?: "Unknown"
            )
        }

private fun extractJsonArray(
    body: JsonElement,
    arrayKeys: List<String>
): JsonArray =
    when {
        body.isJsonArray -> body.asJsonArray
        body.isJsonObject -> {
            val jsonObject = body.asJsonObject
            arrayKeys
                .asSequence()
                .mapNotNull { key -> jsonObject.get(key) }
                .firstOrNull { it.isJsonArray }
                ?.asJsonArray
                ?: arrayKeys
                    .asSequence()
                    .mapNotNull { key -> jsonObject.get(key) }
                    .filter { it.isJsonObject }
                    .map { extractJsonArray(it, arrayKeys) }
                    .firstOrNull { it.size() > 0 }
                ?: wrapperObjectKeys()
                    .asSequence()
                    .mapNotNull { key -> jsonObject.get(key) }
                    .filter { it.isJsonObject }
                    .map { extractJsonArray(it, arrayKeys) }
                    .firstOrNull { it.size() > 0 }
                ?: JsonArray()
        }
        else -> JsonArray()
    }

private fun userArrayKeys(): List<String> =
    listOf(
        "users",
        "Users",
        "userAccounts",
        "accounts",
        "value",
        "Value",
        "items",
        "Items",
        "data",
        "Data"
    )

private fun reservationArrayKeys(): List<String> =
    listOf(
        "bookings",
        "Bookings",
        "reservations",
        "Reservations",
        "bookingRequests",
        "reservationRequests",
        "value",
        "Value",
        "items",
        "Items",
        "data",
        "Data"
    )

private fun wrapperObjectKeys(): List<String> =
    listOf(
        "data",
        "Data",
        "result",
        "Result",
        "response",
        "Response",
        "payload",
        "Payload"
    )

private fun com.google.gson.JsonObject.text(
    vararg keys: String
): String? =
    keys
        .asSequence()
        .mapNotNull { key -> get(key) }
        .firstOrNull { !it.isJsonNull }
        ?.asString
        ?.takeIf { it.isNotBlank() }

private fun combineBookingDateAndTime(
    bookingDate: String?,
    time: String
): String =
    if (
        bookingDate.isNullOrBlank() ||
        time.contains(bookingDate) ||
        time.contains("T")
    ) {
        time
    } else {
        "$bookingDate $time"
    }

private fun com.google.gson.JsonObject.boolean(
    vararg keys: String
): Boolean? =
    keys
        .asSequence()
        .mapNotNull { key -> get(key) }
        .firstOrNull { !it.isJsonNull }
        ?.let {
            runCatching { it.asBoolean }.getOrNull()
        }

private fun normalizeAdminRole(
    value: String?
): String =
    when {
        value.equals("Admin", ignoreCase = true) ||
            value.equals("Administrator", ignoreCase = true) -> "Administrator"
        value.equals("Staff", ignoreCase = true) ||
            value.equals("Lecturer", ignoreCase = true) -> "Lecturer"
        value.isNullOrBlank() -> "Lecturer"
        else -> value
    }

private fun adminUserPaths(): List<String> =
    listOf(
        "api/Admin/users",
        "api/Users",
        "api/User",
        "api/Auth/users"
    )

private fun adminReservationPaths(): List<String> =
    listOf(
        "api/Admin/bookings",
        "api/Admin/Bookings",
        "api/Admin/booking",
        "api/Admin/reservations",
        "api/Admin/Reservations",
        "api/Booking/all",
        "api/Booking/all-bookings",
        "api/Booking/admin",
        "api/Booking/admin/all",
        "api/Booking/bookings",
        "api/Booking",
        "api/Bookings",
        "api/Reservation"
    )

private fun reservationStatusColor(status: String): Color =
    when (status.lowercase()) {
        "confirmed" -> Color(0xFF2ED89B)
        "cancelled", "canceled" -> Color(0xFFFF8A8A)
        "reallocation needed" -> Color(0xFFFFC66D)
        else -> Color(0xFFAAA8FF)
    }

private enum class AdminPortalTab(
    val title: String
) {
    Users("Users"),
    Reservations("Reservations")
}

fun sampleAdminUsers(): List<AdminUserAccount> =
    listOf(
        AdminUserAccount(
            id = "admin",
            name = "Alice Johnson",
            email = "admin@university.edu",
            role = "Administrator",
            isActive = true
        ),
        AdminUserAccount(
            id = "lecturer1",
            name = "Sarah Lecturer",
            email = "lecturer1@university.edu",
            role = "Lecturer",
            isActive = true
        ),
        AdminUserAccount(
            id = "sriman",
            name = "Sriman Red",
            email = "sriman@gmail.com",
            role = "Lecturer",
            isActive = true
        ),
        AdminUserAccount(
            id = "sriman2",
            name = "Sriman Reddy",
            email = "sriman22@gmail.com",
            role = "Lecturer",
            isActive = true
        ),
        AdminUserAccount(
            id = "sriman3",
            name = "Sriman Ded",
            email = "sriman09@gmail.com",
            role = "Lecturer",
            isActive = true
        ),
        AdminUserAccount(
            id = "john",
            name = "John Matthews",
            email = "john.matthews@university.edu",
            role = "Lecturer",
            isActive = false
        ),
        AdminUserAccount(
            id = "maria",
            name = "Maria Chen",
            email = "maria.chen@university.edu",
            role = "Administrator",
            isActive = true
        ),
        AdminUserAccount(
            id = "emma",
            name = "Emma Wilson",
            email = "emma.wilson@university.edu",
            role = "Lecturer",
            isActive = true
        )
    )

fun sampleAdminReservations(): List<AdminReservation> =
    listOf(
        AdminReservation(
            id = "booking1",
            userName = "Sarah Lecturer",
            userEmail = "lecturer1@university.edu",
            venueName = "Auditorium",
            venueCode = "AUD1",
            location = "Building F",
            startTime = "4 Dec 2026, 11:00 am",
            endTime = "4 Dec 2026, 12:00 pm",
            type = "General",
            purpose = "Overlap test adjacent booking",
            status = "Confirmed"
        ),
        AdminReservation(
            id = "booking2",
            userName = "Sarah Lecturer",
            userEmail = "lecturer1@university.edu",
            venueName = "Auditorium",
            venueCode = "AUD1",
            location = "Building F",
            startTime = "4 Dec 2026, 10:00 am",
            endTime = "4 Dec 2026, 11:00 am",
            type = "General",
            purpose = "Overlap test base booking",
            status = "Confirmed"
        ),
        AdminReservation(
            id = "booking3",
            userName = "Sriman Red",
            userEmail = "sriman@gmail.com",
            venueName = "Auditorium",
            venueCode = "AUD1",
            location = "Building F",
            startTime = "30 Oct 2026, 8:00 am",
            endTime = "30 Oct 2026, 9:00 am",
            type = "General",
            purpose = "Android app booking for Auditorium",
            status = "Confirmed"
        ),
        AdminReservation(
            id = "booking4",
            userName = "Sarah Lecturer",
            userEmail = "lecturer1@university.edu",
            venueName = "Auditorium",
            venueCode = "AUD1",
            location = "Building F",
            startTime = "25 Oct 2026, 9:00 am",
            endTime = "25 Oct 2026, 10:00 am",
            type = "General",
            purpose = "Android app booking for Auditorium plus 30",
            status = "Confirmed"
        ),
        AdminReservation(
            id = "booking5",
            userName = "Maria Chen",
            userEmail = "maria.chen@university.edu",
            venueName = "Computer Lab B201",
            venueCode = "B201",
            location = "Building B",
            startTime = "18 Oct 2026, 2:00 pm",
            endTime = "18 Oct 2026, 3:30 pm",
            type = "General",
            purpose = "Software workshop",
            status = "Confirmed"
        ),
        AdminReservation(
            id = "booking6",
            userName = "John Matthews",
            userEmail = "john.matthews@university.edu",
            venueName = "Conference Room C101",
            venueCode = "C101",
            location = "Building C",
            startTime = "12 Oct 2026, 10:00 am",
            endTime = "12 Oct 2026, 11:00 am",
            type = "General",
            purpose = "Department meeting",
            status = "Reallocation needed"
        ),
        AdminReservation(
            id = "booking7",
            userName = "Emma Wilson",
            userEmail = "emma.wilson@university.edu",
            venueName = "Auditorium",
            venueCode = "AUD1",
            location = "Building F",
            startTime = "5 Oct 2026, 1:00 pm",
            endTime = "5 Oct 2026, 2:00 pm",
            type = "General",
            purpose = "Guest lecture",
            status = "Cancelled"
        )
    )
