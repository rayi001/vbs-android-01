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
    onLogoutClick: () -> Unit
) {
    val name = user?.displayName ?: "AIS User"
    val role = user?.displayRole ?: "User"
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
            .background(Color(0xFF0E1729))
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
                        color = Color.White,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Campus room dashboard",
                        color = Color(0xFF9EABC1),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Surface(
                    onClick = if (isAdmin) {
                        onSystemAuditTrailClick
                    } else {
                        {}
                    },
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF1B2940)
                ) {
                    Text(
                        text = if (isAdmin) {
                            "Audit"
                        } else {
                            role
                        },
                        color = Color(0xFFC1BFFF),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(
                            horizontal = 14.dp,
                            vertical = 8.dp
                        )
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF1B2940)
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
                                            Color(0xFF625DF5),
                                            Color(0xFF9B5DE5)
                                        )
                                    ),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initials.ifBlank { "AU" },
                                color = Color.White,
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
                                color = Color(0xFF9EABC1),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = name,
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )
                            StatusPill(
                                text = role,
                                color = Color(0xFFC1BFFF)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HomeMetric(
                            label = "Role",
                            value = if (isAdmin) "Admin" else "User",
                            modifier = Modifier.weight(1f)
                        )
                        HomeMetric(
                            label = "Access",
                            value = if (isAdmin) "Full" else "Standard",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SectionLabel("Quick actions")

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HomeActionCard(
                        title = "Explore Rooms",
                        subtitle = "Find available campus spaces",
                        icon = Icons.Default.MeetingRoom,
                        accentColor = Color(0xFF66A5FF),
                        modifier = Modifier.weight(1f),
                        onClick = onExploreRoomsClick
                    )

                    HomeActionCard(
                        title = "My Bookings",
                        subtitle = "Check current reservations",
                        icon = Icons.Default.CalendarMonth,
                        accentColor = Color(0xFFAAA8FF),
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
                        accentColor = Color(0xFFAAA8FF),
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
                            accentColor = Color(0xFF2ED89B),
                            modifier = Modifier.weight(1f),
                            onClick = onAdminRoomCatalogClick
                        )

                        HomeActionCard(
                            title = "Audit Trail",
                            subtitle = "Review system activity",
                            icon = Icons.Default.History,
                            accentColor = Color(0xFFFFC66D),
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
                    contentColor = Color(0xFFFF9A9A)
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
            containerColor = Color(0xFF1A263B)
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
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = subtitle,
                    color = Color(0xFF9EABC1),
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
    accentColor: Color = Color(0xFF66A5FF),
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1A263B)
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
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = subtitle,
                    color = Color(0xFF9EABC1),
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
private fun HomeMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF111A2B)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                color = Color(0xFF9EABC1),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = value,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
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
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(
                horizontal = 10.dp,
                vertical = 5.dp
            )
        )
    }
}

@Composable
private fun SectionLabel(
    text: String
) {
    Text(
        text = text,
        color = Color(0xFF9EABC1),
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold
    )
}
