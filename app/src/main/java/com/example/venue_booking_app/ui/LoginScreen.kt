package com.example.venue_booking_app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

typealias LoginAction = (
    email: String,
    password: String,
    updateStatus: (
        loading: Boolean,
        message: String
    ) -> Unit
) -> Unit

@Composable
fun LoginScreen(
    onLogin: LoginAction,
    onRegisterClick: () -> Unit
) {
    var email by remember {
        mutableStateOf("")
    }

    var password by remember {
        mutableStateOf("")
    }

    var message by remember {
        mutableStateOf("")
    }

    var loading by remember {
        mutableStateOf(false)
    }

    var errorDialogMessage by remember {
        mutableStateOf<String?>(null)
    }

    val background = Color(0xFF080D18)
    val cardColour = Color(0xFF202C40)
    val fieldColour = Color(0xFF121D31)
    val purple = Color(0xFF5C57F5)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = cardColour
            )
        ) {
            Column(
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    text = "Sign In",
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(
                    modifier = Modifier.height(24.dp)
                )

                Text(
                    text = "Email Address",
                    color = Color(0xFFA7B3C8)
                )

                Spacer(
                    modifier = Modifier.height(6.dp)
                )

                DarkTextField(
                    value = email,
                    onValueChange = {
                        email = it
                    },
                    placeholder = "admin@university.edu",
                    isPassword = false,
                    fieldColour = fieldColour
                )

                Spacer(
                    modifier = Modifier.height(18.dp)
                )

                Text(
                    text = "Password",
                    color = Color(0xFFA7B3C8)
                )

                Spacer(
                    modifier = Modifier.height(6.dp)
                )

                DarkTextField(
                    value = password,
                    onValueChange = {
                        password = it
                    },
                    placeholder = "Enter password",
                    isPassword = true,
                    fieldColour = fieldColour
                )

                if (message.isNotBlank()) {
                    Spacer(
                        modifier = Modifier.height(10.dp)
                    )

                    Text(
                        text = message,
                        color = if (
                            message.contains(
                                "failed",
                                ignoreCase = true
                            ) ||
                            message.contains(
                                "cannot",
                                ignoreCase = true
                            ) ||
                            message.contains(
                                "invalid",
                                ignoreCase = true
                            )
                        ) {
                            Color(0xFFFF8A8A)
                        } else {
                            Color(0xFFB8C5D9)
                        }
                    )
                }

                Spacer(
                    modifier = Modifier.height(22.dp)
                )

                Button(
                    onClick = {
                        submitLogin(
                            email = email,
                            password = password,
                            onLogin = onLogin,
                            onValidationError = {
                                message = it
                                errorDialogMessage = it
                            },
                            updateStatus = { isLoading, status ->
                                loading = isLoading
                                message = status
                                if (!isLoading && isFailureStatus(status)) {
                                    errorDialogMessage = status
                                }
                            }
                        )
                    },
                    enabled = !loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = purple
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = if (loading) {
                            "Signing in..."
                        } else {
                            "Login"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }

                TextButton(
                    onClick = onRegisterClick,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = "Create an account",
                        color = Color(0xFFAAA8FF)
                    )
                }
            }
        }
    }

    AppErrorDialog(
        title = "Login error",
        message = errorDialogMessage,
        onDismiss = {
            errorDialogMessage = null
        }
    )
}

fun submitLogin(
    email: String,
    password: String,
    onLogin: LoginAction,
    onValidationError: (String) -> Unit,
    updateStatus: (
        loading: Boolean,
        message: String
    ) -> Unit
) {
    if (email.isBlank() || password.isBlank()) {
        onValidationError("Enter email and password.")
        return
    }

    onLogin(
        email.trim(),
        password,
        updateStatus
    )
}

fun isFailureStatus(
    message: String
): Boolean =
    message.contains("failed", ignoreCase = true) ||
        message.contains("cannot", ignoreCase = true) ||
        message.contains("invalid", ignoreCase = true) ||
        message.contains("expired", ignoreCase = true) ||
        message.contains("required", ignoreCase = true) ||
        message.contains("error", ignoreCase = true)

@Composable
private fun DarkTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isPassword: Boolean,
    fieldColour: Color
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = {
            Text(
                text = placeholder,
                color = Color(0xFF69758A)
            )
        },
        singleLine = true,
        shape = RoundedCornerShape(10.dp),
        visualTransformation =
            if (isPassword) {
                PasswordVisualTransformation()
            } else {
                androidx.compose.ui.text.input
                    .VisualTransformation.None
            },
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = fieldColour,
            unfocusedContainerColor = fieldColour,
            focusedBorderColor = Color(0xFF625DF5),
            unfocusedBorderColor = Color(0xFF344058),
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White
        )
    )
}
