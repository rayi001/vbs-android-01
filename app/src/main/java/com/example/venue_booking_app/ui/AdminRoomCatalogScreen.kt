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
            .background(Color(0xFF0E1729))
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
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Color(0xFF625DF5))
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
                    color = Color(0xFF7F8897)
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
                                Color(0xFFADB9CD)
                            } else {
                                Color(0xFFFF8A8A)
                            },
                            fontSize = 14.sp
                        )
                    }
                }

                items(filteredRooms, key = { it.id ?: it.roomName }) { room ->
                    AdminRoomCatalogRow(room = room)
                }
            }
        }
    }
    if (showAddRoom) {
        AddRoomDialog(token = token, onDismiss = { showAddRoom = false },
            onCreated = { showAddRoom = false; onRefreshClick() })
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
private fun AdminRoomCatalogRow(
    room: RoomResponse
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF202D42)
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
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = room.roomCode ?: "No room code",
                        color = Color(0xFF9EABC1),
                        fontSize = 13.sp
                    )
                }

                CatalogStatusPill(
                    text = if (room.isAvailable) "Available" else "Maintenance",
                    color = if (room.isAvailable) {
                        Color(0xFF2ED89B)
                    } else {
                        Color(0xFFFF8A8A)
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
                    color = Color(0xFFAAA8FF),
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
                    "Loading room catalog from API..."
                } else {
                    message.orEmpty()
                },
                modifier = Modifier.weight(1f),
                color = if (isLoading) {
                    Color(0xFFADB9CD)
                } else {
                    Color(0xFFFF8A8A)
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
            Color(0xFF5C57F5)
        } else {
            Color(0xFF111A2B)
        },
        modifier = Modifier.border(
            width = 1.dp,
            color = if (selected) {
                Color(0xFF8E8BFF)
            } else {
                Color(0xFF2C3A55)
            },
            shape = RoundedCornerShape(24.dp)
        )
    ) {
        Text(
            text = text,
            color = Color.White,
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
        color = Color(0xFFADB9CD),
        fontSize = 14.sp
    )
}

@Composable
private fun adminCatalogTextFieldColors() =
    OutlinedTextFieldDefaults.colors(
        focusedContainerColor = Color(0xFF111A2B),
        unfocusedContainerColor = Color(0xFF111A2B),
        focusedBorderColor = Color(0xFF6D6AF8),
        unfocusedBorderColor = Color(0xFF2C3A55),
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        cursorColor = Color.White
    )
