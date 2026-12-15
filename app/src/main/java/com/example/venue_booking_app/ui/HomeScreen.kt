package com.example.venue_booking_app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.venue_booking_app.UserResponse

@Composable
fun HomeScreen(
    user: UserResponse?,
    onExploreRoomsClick: () -> Unit,
    onBookingsClick: () -> Unit,
    onProfileClick: () -> Unit,
    onAdminPortalClick: () -> Unit,
    onAdminRoomCatalogClick: () -> Unit,
    onSystemAuditTrailClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onTimetableClick: () -> Unit = {},
    onAvailabilityClick: () -> Unit = {}
) {
    val name = user?.displayName ?: "AIS User"
    val isAdmin = isAdminUser(user)

    val initials = name
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") {
            it.first().uppercase()
        }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "AIS Venue Booking",
                        color = AppColors.Text,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Campus room dashboard",
                        color = AppColors.Muted,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (isAdmin) {
                    Surface(
                        onClick = onSystemAuditTrailClick,
                        shape = RoundedCornerShape(24.dp),
                        color = AppColors.Surface
                    ) {
                        Text(
                            text = "Audit",
                            color = AppColors.PrimaryLight,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(
                                horizontal = 14.dp,
                                vertical = 8.dp
                            )
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = AppColors.Surface
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(74.dp)
                                .background(
                                    brush = Brush.linearGradient(
                                        listOf(
                                            AppColors.Primary,
                                            AppColors.PrimaryLight
                                        )
                                    ),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initials.ifBlank { "AU" },
                                color = AppColors.Text,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Welcome back,",
                                color = AppColors.Muted,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = name,
                                color = AppColors.Text,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SectionLabel("Quick actions")
                HomeWideAction(title = "Daily availability", subtitle = "See hourly room availability for a date",
                    icon = Icons.Default.MeetingRoom, onClick = onAvailabilityClick)
                HomeWideAction(
                    title = "Timetables",
                    subtitle = if (isAdmin) {
                        "View schedules, export files, and review import requests"
                    } else {
                        "View schedules and export files"
                    },
                    icon = Icons.Default.CalendarMonth,
                    onClick = onTimetableClick
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HomeActionCard(
                        title = "Explore Rooms",
                        subtitle = "Find available campus spaces",
                        icon = Icons.Default.MeetingRoom,
                        accentColor = AppColors.PrimaryLight,
                        modifier = Modifier.weight(1f),
                        onClick = onExploreRoomsClick
                    )

                    HomeActionCard(
                        title = "My Bookings",
                        subtitle = "Check current reservations",
                        icon = Icons.Default.CalendarMonth,
                        accentColor = AppColors.PrimaryLight,
                        modifier = Modifier.weight(1f),
                        onClick = onBookingsClick
                    )
                }

                HomeWideAction(
                    title = "User Profile",
                    subtitle = "Review account details and permissions",
                    icon = Icons.Default.Person,
                    onClick = onProfileClick
                )
            }

            if (isAdmin) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionLabel("Admin tools")

                    HomeWideAction(
                        title = "Admin Portal",
                        subtitle = "Manage users, roles, reservations, timetable import, and room allocation",
                        icon = Icons.Default.AdminPanelSettings,
                        accentColor = AppColors.PrimaryLight,
                        onClick = onAdminPortalClick
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HomeActionCard(
                            title = "Room Catalog",
                            subtitle = "Maintain venue details",
                            icon = Icons.Default.Inventory2,
                            accentColor = AppColors.SuccessText,
                            modifier = Modifier.weight(1f),
                            onClick = onAdminRoomCatalogClick
                        )

                        HomeActionCard(
                            title = "Audit Trail",
                            subtitle = "Review system activity",
                            icon = Icons.Default.History,
                            accentColor = AppColors.WarningText,
                            modifier = Modifier.weight(1f),
                            onClick = onSystemAuditTrailClick
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onLogoutClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = AppColors.DangerText
                )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Logout",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

fun isAdminUser(
    user: UserResponse?
): Boolean {
    val role = user?.displayRole.orEmpty()
    return role.equals("Administrator", ignoreCase = true) ||
        role.equals("Admin", ignoreCase = true)
}

@Composable
private fun HomeActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier.height(156.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.Surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            IconBadge(
                icon = icon,
                color = accentColor
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = title,
                    color = AppColors.Text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = subtitle,
                    color = AppColors.Muted,
                    fontSize = 13.sp,
                    lineHeight = 17.sp
                )
            }
        }
    }
}

@Composable
private fun HomeWideAction(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color = AppColors.PrimaryLight,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.Surface
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            IconBadge(
                icon = icon,
                color = accentColor
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    color = AppColors.Text,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = subtitle,
                    color = AppColors.Muted,
                    fontSize = 13.sp,
                    lineHeight = 17.sp
                )
            }
        }
    }
}

@Composable
private fun IconBadge(
    icon: ImageVector,
    color: Color
) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .background(
                color = color.copy(alpha = 0.16f),
                shape = RoundedCornerShape(12.dp)
            )
            .border(
                width = 1.dp,
                color = color.copy(alpha = 0.32f),
                shape = RoundedCornerShape(12.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun SectionLabel(
    text: String
) {
    Text(
        text = text,
        color = AppColors.Muted,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold
    )
}
