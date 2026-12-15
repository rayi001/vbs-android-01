package com.example.venue_booking_app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import com.example.venue_booking_app.RetrofitClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.venue_booking_app.RoomResponse

@Composable
@OptIn(ExperimentalLayoutApi::class)
fun AdminRoomCatalogScreen(
    rooms: List<RoomResponse>,
    isLoading: Boolean,
    errorMessage: String?,
    onBackClick: () -> Unit,
    onRefreshClick: () -> Unit,
    token: String = ""
) {
    var showAddRoom by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<RoomResponse?>(null) }
    var actionRoom by remember { mutableStateOf<RoomResponse?>(null) }
    var deleting by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var actionError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    var search by remember {
        mutableStateOf("")
    }
    var availabilityFilter by remember {
        mutableStateOf(AdminRoomAvailabilityFilter.All)
    }

    val filteredRooms =
        filterAdminRoomCatalog(
            rooms = rooms,
            search = search,
            availabilityFilter = availabilityFilter
        )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .padding(16.dp)
    ) {
        ScreenHeader(
            title = "Room Catalog Management",
            onBackClick = onBackClick
        )

        Spacer(modifier = Modifier.height(14.dp))

        androidx.compose.material3.Button(
            onClick = { showAddRoom = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = AppColors.Primary)
        ) { Text("+ Add Rooms", fontWeight = FontWeight.Bold) }
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = search,
            onValueChange = {
                search = it
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = {
                Text(
                    text = "Search room name, code, location...",
                    color = AppColors.Muted
                )
            },
            colors = adminCatalogTextFieldColors()
        )

        Spacer(modifier = Modifier.height(12.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AdminRoomAvailabilityFilter.entries.forEach { filter ->
                FilterChipButton(
                    text = filter.label,
                    selected = availabilityFilter == filter,
                    onClick = {
                        availabilityFilter = filter
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (isLoading || errorMessage != null) {
            AdminCatalogStatusBanner(
                isLoading = isLoading,
                message = errorMessage,
                onRefreshClick = onRefreshClick
            )

            Spacer(modifier = Modifier.height(12.dp))
        }

        AdminCatalogSectionCard(
            title = "Room Catalog",
            subtitle = "${filteredRooms.size} of ${rooms.size} rooms from API"
        ) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!isLoading && filteredRooms.isEmpty()) {
                    item {
                        Text(
                            text = errorMessage ?: "No rooms found.",
                            color = if (errorMessage == null) {
                                AppColors.Muted
                            } else {
                                AppColors.DangerText
                            },
                            fontSize = 14.sp
                        )
                    }
                }

                items(filteredRooms, key = { it.id ?: it.roomName }) { room ->
                    Column {
                        AdminRoomCatalogRow(room = room)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(enabled = !saving && !isLoading, onClick = { editing = room }) { Text("Edit") }
                            OutlinedButton(enabled = !saving && !isLoading, onClick = { actionRoom = room; deleting = false; actionError = null }) {
                                Text(if (room.isUnderMaintenance) "Restore availability" else "Set maintenance")
                            }
                            OutlinedButton(enabled = !saving && !isLoading, onClick = { actionRoom = room; deleting = true; actionError = null }) { Text("Delete") }
                        }
                    }
                }
            }
        }
    }
    if (showAddRoom) {
        AddRoomDialog(token = token, onDismiss = { showAddRoom = false },
            onCreated = { showAddRoom = false; onRefreshClick() })
    }
    editing?.let { room ->
        AddRoomDialog(token, onDismiss = { editing = null }, onCreated = { editing = null; onRefreshClick() }, existingRoom = room)
    }
    actionRoom?.let { room ->
        AlertDialog(onDismissRequest = { if (!saving) actionRoom = null }, title = { Text(if (deleting) "Delete room?" else "Change room availability?") },
            text = { Column {
                Text(if (deleting) "Delete ${room.roomName}? This cannot be undone." else "${room.roomName} will be marked ${if (room.isUnderMaintenance) "available" else "under maintenance"}.")
                actionError?.let { Text(it) }
            } }, confirmButton = {
                TextButton(enabled = !saving, onClick = {
                    saving = true
                    scope.launch {
                        try {
                            val id = requireNotNull(room.id) { "Room ID is missing." }
                            val response = if (deleting) RetrofitClient.api.deleteRoom(id, "Bearer $token")
                                else RetrofitClient.api.toggleRoomMaintenance(id, "Bearer $token")
                            response.requireSuccess()
                            actionRoom = null; onRefreshClick()
                        } catch (e: Exception) {
                            if (e is CancellationException) throw e
                            actionError = e.message ?: "Unable to update room."
                        } finally { saving = false }
                    }
                }) { Text(if (saving) "Saving..." else "Confirm") }
            }, dismissButton = { TextButton(enabled = !saving, onClick = { actionRoom = null }) { Text("Cancel") } })
    }
}

fun filterAdminRoomCatalog(
    rooms: List<RoomResponse>,
    search: String,
    availabilityFilter: AdminRoomAvailabilityFilter
): List<RoomResponse> =
    rooms.filter { room ->
        val matchesSearch =
            search.isBlank() ||
                room.roomName.contains(search, ignoreCase = true) ||
                room.roomCode.orEmpty().contains(search, ignoreCase = true) ||
                room.location.orEmpty().contains(search, ignoreCase = true)

        val matchesAvailability =
            when (availabilityFilter) {
                AdminRoomAvailabilityFilter.All -> true
                AdminRoomAvailabilityFilter.Available -> room.isAvailable
                AdminRoomAvailabilityFilter.Maintenance -> !room.isAvailable
            }

        matchesSearch && matchesAvailability
    }

enum class AdminRoomAvailabilityFilter(
    val label: String
) {
    All("All"),
    Available("Available"),
    Maintenance("Maintenance")
}

@Composable
private fun AdminCatalogSectionCard(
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
            containerColor = AppColors.Surface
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
                    color = AppColors.Text,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = subtitle,
                    color = AppColors.Muted,
                    fontSize = 13.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            content()
        }
    }
}

@Composable
private fun AdminRoomCatalogRow(
    room: RoomResponse
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = AppColors.Surface
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = room.roomName,
                        color = AppColors.Text,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = room.roomCode ?: "No room code",
                        color = AppColors.Muted,
                        fontSize = 13.sp
                    )
                }

                CatalogStatusPill(
                    text = if (room.isAvailable) "Available" else "Maintenance",
                    color = if (room.isAvailable) {
                        AppColors.SuccessText
                    } else {
                        AppColors.DangerText
                    }
                )
            }

            CatalogDetailText("Location", room.location ?: "Location unavailable")
            CatalogDetailText("Capacity", room.capacity.toString())
            CatalogDetailText("Type", room.roomType ?: "Room")

            val features =
                room.features.orEmpty()
                    .mapNotNull { it.name }
                    .filter { it.isNotBlank() }

            if (features.isNotEmpty()) {
                Text(
                    text = features.joinToString(", "),
                    color = AppColors.PrimaryLight,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
private fun CatalogStatusPill(
    text: String,
    color: Color
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = color.copy(alpha = 0.16f),
        modifier = Modifier.border(
            width = 1.dp,
            color = color.copy(alpha = 0.45f),
            shape = RoundedCornerShape(24.dp)
        )
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(
                horizontal = 10.dp,
                vertical = 6.dp
            )
        )
    }
}

@Composable
private fun AdminCatalogStatusBanner(
    isLoading: Boolean,
    message: String?,
    onRefreshClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = AppColors.Input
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
                    color = AppColors.PrimaryLight
                )
            }

            Text(
                text = if (isLoading) {
                    "Loading room catalog from API..."
                } else {
                    message.orEmpty()
                },
                modifier = Modifier.weight(1f),
                color = if (isLoading) {
                    AppColors.Muted
                } else {
                    AppColors.DangerText
                },
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )

            if (!isLoading) {
                TextButton(onClick = onRefreshClick) {
                    Text("Retry")
                }
            }
        }
    }
}

@Composable
private fun FilterChipButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = if (selected) {
            AppColors.Primary
        } else {
            AppColors.Input
        },
        modifier = Modifier.border(
            width = 1.dp,
            color = if (selected) {
                AppColors.PrimaryLight
            } else {
                AppColors.Outline
            },
            shape = RoundedCornerShape(24.dp)
        )
    ) {
        Text(
            text = text,
            color = AppColors.Text,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(
                horizontal = 16.dp,
                vertical = 9.dp
            )
        )
    }
}

@Composable
private fun CatalogDetailText(
    label: String,
    value: String
) {
    Text(
        text = "$label: $value",
        color = AppColors.Muted,
        fontSize = 14.sp
    )
}

@Composable
private fun adminCatalogTextFieldColors() =
    OutlinedTextFieldDefaults.colors(
        focusedContainerColor = AppColors.Input,
        unfocusedContainerColor = AppColors.Input,
        focusedBorderColor = AppColors.Primary,
        unfocusedBorderColor = AppColors.Outline,
        focusedTextColor = AppColors.Text,
        unfocusedTextColor = AppColors.Text,
        cursorColor = AppColors.Text
    )
