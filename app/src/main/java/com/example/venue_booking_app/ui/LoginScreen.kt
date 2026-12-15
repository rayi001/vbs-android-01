package com.example.venue_booking_app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.venue_booking_app.RetrofitClient
import com.example.venue_booking_app.PasswordResetRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

 typealias LoginAction = (email: String, password: String,
    updateStatus: (loading: Boolean, message: String) -> Unit) -> Unit

@Composable
fun LoginScreen(onLogin: LoginAction, onRegisterClick: () -> Unit, onCloseClick: () -> Unit = {}) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var recovery by remember { mutableStateOf(false) }
    var recoveryEmail by rememberSaveable { mutableStateOf("") }
    var recoveryMessage by remember { mutableStateOf("") }
    var recoveryLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val blue = AppColors.PrimaryLight
    val muted = AppColors.Muted
    val border = AppColors.Outline
    val submit = {
        if (!loading) submitLogin(email, password, onLogin, { message = it }) { busy, status ->
            loading = busy
            message = status
        }
    }
    Box(Modifier.fillMaxSize().background(AppColors.Background).imePadding()
        .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center) {
        Card(Modifier.widthIn(max = 680.dp).fillMaxWidth(), shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, border),
            colors = CardDefaults.cardColors(containerColor = AppColors.Surface)) {
            Column(Modifier.padding(24.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Sign In", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = AppColors.Text)
                    IconButton(onClick = onCloseClick, enabled = !loading) {
                        Icon(Icons.Default.Close, contentDescription = "Close sign in", tint = muted)
                    }
                }
                Spacer(Modifier.height(22.dp))
                Text("Email Address", color = muted, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                LoginField(email, { email = it; message = "" }, "admin@university.edu", false, !loading)
                Spacer(Modifier.height(22.dp))
                Text("Password", color = muted, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                LoginField(password, { password = it; message = "" }, "•••••••••", true, !loading, submit)
                Spacer(Modifier.height(22.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Admin" to "admin@university.edu", "Lecturer" to "lecturer1@university.edu").forEach { (role, address) ->
                        OutlinedButton(onClick = { email = address; password = "Admin@123"; message = "" },
                            enabled = !loading, modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, border),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)) {
                            Text("🔑 Demo $role", color = AppColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                TextButton(onClick = { recoveryEmail = email; recoveryMessage = ""; recovery = true },
                    enabled = !loading, modifier = Modifier.align(Alignment.End)) {
                    Text("🔑 Forgot Password?", color = blue, textDecoration = TextDecoration.Underline)
                }
                if (message.isNotBlank()) {
                    Text(message, color = AppColors.DangerText, modifier = Modifier.padding(bottom = 12.dp))
                }
                Button(onClick = submit, enabled = !loading,
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                        .background(Brush.horizontalGradient(listOf(AppColors.Primary, AppColors.PrimaryDark)), RoundedCornerShape(10.dp)),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = AppColors.Text)) {
                    if (loading) {
                        CircularProgressIndicator(Modifier.size(18.dp), color = AppColors.Text, strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                    }
                    Text(if (loading) "Signing in..." else "Login", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(24.dp))
                HorizontalDivider(color = border)
                Text("OR ENTERPRISE SSO", color = muted, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 22.dp))
                listOf("Microsoft" to blue, "Google" to AppColors.Danger).forEach { (provider, color) ->
                    OutlinedButton(onClick = {
                        loading = true
                        scope.launch {
                            try {
                                val response = RetrofitClient.api.getSsoConfig()
                                message = if (response.isSuccessful) {
                                    "Enterprise sign-in requires your organization's $provider OAuth configuration. Please use email and password for now."
                                } else "Cannot load enterprise sign-in configuration (HTTP ${response.code()})."
                            } catch (exception: Exception) {
                                if (exception is CancellationException) throw exception
                                message = "Cannot connect to enterprise sign-in. Please try again."
                            } finally { loading = false }
                        }
                    }, enabled = !loading, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, color)) {
                        Text(if (provider == "Microsoft") "🌐 Sign in with Microsoft Entra ID" else "🔍 Sign in with Google Workspace",
                            color = color, fontSize = 15.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                }
                TextButton(onClick = onRegisterClick, enabled = !loading,
                    modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("Create an account", color = muted)
                }
            }
        }
    }
    if (recovery) AlertDialog(
        onDismissRequest = { if (!recoveryLoading) recovery = false },
        containerColor = AppColors.Surface, titleContentColor = AppColors.Text,
        title = { Text("Forgot Password?") },
        text = { Column {
            Text("Enter your account email to request a password reset.", color = muted)
            Spacer(Modifier.height(16.dp))
            LoginField(recoveryEmail, { recoveryEmail = it }, "Email address", false, !recoveryLoading)
            if (recoveryMessage.isNotBlank()) Text(recoveryMessage, color = muted, modifier = Modifier.padding(top = 12.dp))
        } },
        confirmButton = { TextButton(enabled = !recoveryLoading, onClick = {
            if (recoveryEmail.isBlank()) recoveryMessage = "Enter your email address."
            else {
                recoveryLoading = true
                scope.launch {
                    try {
                        val response = RetrofitClient.api.requestPasswordReset(PasswordResetRequest(recoveryEmail.trim()))
                        recoveryMessage = if (response.isSuccessful) "If an account exists, password reset instructions will be sent to your email."
                            else "Password reset request failed (HTTP ${response.code()}). Please try again."
                    } catch (exception: Exception) {
                        if (exception is CancellationException) throw exception
                        recoveryMessage = "Cannot connect to API. Please try again."
                    } finally { recoveryLoading = false }
                }
            }
        }) { Text(if (recoveryLoading) "Sending..." else "Send reset link") } },
        dismissButton = { TextButton(enabled = !recoveryLoading, onClick = { recovery = false }) { Text("Close") } }
    )
}

fun submitLogin(email: String, password: String, onLogin: LoginAction,
    onValidationError: (String) -> Unit, updateStatus: (Boolean, String) -> Unit) {
    if (email.isBlank() || password.isBlank()) {
        onValidationError("Enter email and password.")
        return
    }
    onLogin(email.trim(), password, updateStatus)
}

fun isFailureStatus(message: String): Boolean =
    listOf("failed", "cannot", "invalid", "expired", "required", "error").any { message.contains(it, ignoreCase = true) }

@Composable
private fun LoginField(value: String, onValueChange: (String) -> Unit, placeholder: String,
    password: Boolean, enabled: Boolean, onSubmit: () -> Unit = {}) {
    OutlinedTextField(value = value, onValueChange = onValueChange, enabled = enabled,
        modifier = Modifier.fillMaxWidth(), singleLine = true,
        placeholder = { Text(placeholder, color = AppColors.Muted) },
        shape = RoundedCornerShape(10.dp),
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else KeyboardType.Email,
            imeAction = if (password) ImeAction.Done else ImeAction.Next),
        keyboardActions = KeyboardActions(onDone = { onSubmit() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = AppColors.Surface, unfocusedContainerColor = AppColors.Surface,
            disabledContainerColor = AppColors.Surface, focusedBorderColor = AppColors.Primary,
            unfocusedBorderColor = AppColors.Outline, focusedTextColor = AppColors.Text,
            unfocusedTextColor = AppColors.Text, disabledTextColor = AppColors.Muted))
}
