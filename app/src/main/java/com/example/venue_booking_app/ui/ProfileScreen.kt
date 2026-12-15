package com.example.venue_booking_app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.example.venue_booking_app.RetrofitClient
import com.example.venue_booking_app.ChangePasswordRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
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
    onLogoutClick: () -> Unit,
    token: String = "",
    onProfileSaved: (UserResponse) -> Unit = {}
) {
    var showPassword by remember { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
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
                containerColor = AppColors.Surface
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
                    RemoteProfilePhoto(user?.profileImageUrl) { ProfileAvatar(name = user?.displayName) }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = user?.displayName ?: "AIS User",
                            color = AppColors.Text,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            text = user?.displayRole ?: "User",
                            color = AppColors.PrimaryLight,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                HorizontalDivider(
                    color = AppColors.Outline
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

        if (token.isNotBlank()) {
            Button(onClick = { showEdit = true }, modifier = Modifier.fillMaxWidth()) { Text("Edit profile") }
            Button(onClick = { showPassword = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Change password")
            }
        }

        OutlinedButton(
            onClick = onLogoutClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = AppColors.DangerText
            )
        ) {
            Text("Logout")
        }
    }
    if (showPassword) ChangePasswordDialog(token, onDismiss = { showPassword = false })
    if (showEdit) EditProfileDialog(token, user, onDismiss = { showEdit = false },
        onSaved = { onProfileSaved(it); showEdit = false })
}

@Composable
private fun ChangePasswordDialog(token: String, onDismiss: () -> Unit) {
    var current by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var success by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    AlertDialog(onDismissRequest = { if (!busy) onDismiss() }, title = { Text("Change password") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!success) {
                    OutlinedTextField(current, { current = it }, label = { Text("Current password") },
                        enabled = !busy, singleLine = true, visualTransformation = PasswordVisualTransformation())
                    OutlinedTextField(password, { password = it }, label = { Text("New password") },
                        enabled = !busy, singleLine = true, visualTransformation = PasswordVisualTransformation())
                    OutlinedTextField(confirmation, { confirmation = it }, label = { Text("Confirm new password") },
                        enabled = !busy, singleLine = true, visualTransformation = PasswordVisualTransformation())
                }
                message?.let { Text(it) }
            }
        }, confirmButton = {
            if (success) TextButton(onClick = onDismiss) { Text("Done") }
            else TextButton(enabled = !busy && current.isNotBlank() && password.isNotBlank() && confirmation.isNotBlank(),
                onClick = {
                    if (password != confirmation) message = "New passwords do not match."
                    else if (password == current) message = "Choose a different new password."
                    else {
                        busy = true
                        message = null
                        scope.launch {
                            try {
                                val response = RetrofitClient.api.changePassword("Bearer $token", ChangePasswordRequest(current, password))
                                response.requireSuccess()
                                current = ""; password = ""; confirmation = ""
                                success = true
                                message = response.body().actionMessage("Password changed successfully.")
                            } catch (e: Exception) {
                                if (e is CancellationException) throw e
                                message = e.message ?: "Unable to change password."
                            } finally { busy = false }
                        }
                    }
                }) { Text(if (busy) "Saving..." else "Save") }
        }, dismissButton = { if (!success) TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun ProfileAvatar(
    name: String?
) {
    Box(
        modifier = Modifier
            .size(70.dp)
            .background(
                AppColors.Primary,
                CircleShape
            )
            .border(
                width = 1.dp,
                color = AppColors.PrimaryLight,
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = profileInitials(name),
            color = AppColors.Text,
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
        color = AppColors.Input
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
                color = AppColors.Muted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = value,
                color = AppColors.Text,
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
