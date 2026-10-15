package com.example.venue_booking_app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.venue_booking_app.UserResponse

@Composable
fun ProfileScreen(
    user: UserResponse?,
    onBackClick: () -> Unit,
    onLogoutClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E1729))
            .padding(16.dp)
    ) {
        ScreenHeader(
            title = "User Profile",
            onBackClick = onBackClick
        )

        Spacer(
            modifier = Modifier.height(18.dp)
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF1B2940)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProfileAvatar(
                        name = user?.displayName
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = user?.displayName ?: "AIS User",
                            color = Color.White,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            text = user?.displayRole ?: "User",
                            color = Color(0xFFAAA8FF),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                HorizontalDivider(
                    color = Color(0xFF2C3A55)
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProfileRow(
                        label = "Full name",
                        value = user?.displayName ?: "Not available"
                    )

                    ProfileRow(
                        label = "Email",
                        value = user?.email ?: "Not available"
                    )

                    ProfileRow(
                        label = "Role",
                        value = user?.displayRole ?: "User"
                    )

                    ProfileRow(
                        label = "User ID",
                        value = user?.userId
                            ?: user?.id
                            ?: "Not available"
                    )
                }
            }
        }

        Spacer(
            modifier = Modifier.weight(1f)
        )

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
            Text("Logout")
        }
    }
}

@Composable
private fun ProfileAvatar(
    name: String?
) {
    Box(
        modifier = Modifier
            .size(70.dp)
            .background(
                Color(0xFF625DF5),
                CircleShape
            )
            .border(
                width = 1.dp,
                color = Color(0xFF8E8BFF),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = profileInitials(name),
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun ProfileRow(
    label: String,
    value: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF111A2B)
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = 14.dp,
                vertical = 11.dp
            ),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                color = Color(0xFF8F9DB4),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = value,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

fun profileInitials(
    name: String?
): String {
    val parts = name
        ?.trim()
        ?.split(Regex("\\s+"))
        ?.filter { it.isNotBlank() }
        .orEmpty()

    return parts
        .take(2)
        .mapNotNull { it.firstOrNull()?.uppercase() }
        .joinToString("")
        .ifBlank { "U" }
}
