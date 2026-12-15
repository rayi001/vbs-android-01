package com.example.venue_booking_app.ui

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun RegisterScreen(
    onRegister: (
        firstName: String,
        lastName: String,
        email: String,
        password: String,
        updateStatus: (RegistrationStatus) -> Unit
    ) -> Unit,
    onResendVerification: (String, (RegistrationStatus) -> Unit) -> Unit,
    onBackClick: () -> Unit
) {
    var firstName by rememberSaveable {
        mutableStateOf("")
    }

    var lastName by rememberSaveable {
        mutableStateOf("")
    }

    var email by rememberSaveable {
        mutableStateOf("")
    }

    var password by remember {
        mutableStateOf("")
    }

    var confirmPassword by remember {
        mutableStateOf("")
    }

    var message by rememberSaveable {
        mutableStateOf("")
    }

    var loading by remember {
        mutableStateOf(false)
    }


    var statusIsError by rememberSaveable { mutableStateOf(false) }
    var emailSent by rememberSaveable { mutableStateOf(false) }
    var registeredEmail by rememberSaveable { mutableStateOf("") }
    var resendCooldown by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val backgroundColour = AppColors.Background
    val cardColour = AppColors.Surface
    val fieldColour = AppColors.Surface
    val labelColour = AppColors.Muted
    val purpleColour = AppColors.Primary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColour)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = cardColour
            ),
            elevation = CardDefaults.cardElevation(
                defaultElevation = 12.dp
            )
        ) {
            Column(
                modifier = Modifier.padding(24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Register Account",
                        color = AppColors.Text,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(
                        modifier = Modifier.weight(1f)
                    )

                    TextButton(
                        onClick = onBackClick
                    ) {
                        Text(
                            text = "X",
                            color = labelColour,
                            fontSize = 28.sp
                        )
                    }
                }

                Spacer(
                    modifier = Modifier.height(20.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement =
                        Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        RegisterLabel("First Name")

                        Spacer(
                            modifier = Modifier.height(6.dp)
                        )

                        RegisterInput(
                            value = firstName,
                            onValueChange = {
                                firstName = it
                            },
                            placeholder = "John",
                            enabled = !loading && registeredEmail.isBlank(),
                            fieldColour = fieldColour
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        RegisterLabel("Last Name")

                        Spacer(
                            modifier = Modifier.height(6.dp)
                        )

                        RegisterInput(
                            value = lastName,
                            onValueChange = {
                                lastName = it
                            },
                            placeholder = "Doe",
                            enabled = !loading && registeredEmail.isBlank(),
                            fieldColour = fieldColour
                        )
                    }
                }

                Spacer(
                    modifier = Modifier.height(16.dp)
                )

                RegisterLabel("Email Address")

                Spacer(
                    modifier = Modifier.height(6.dp)
                )

                RegisterInput(
                    value = email,
                    onValueChange = {
                        email = it
                    },
                    placeholder = "john.doe@university.edu",
                    enabled = !loading && registeredEmail.isBlank(),
                    fieldColour = fieldColour
                )

                Spacer(
                    modifier = Modifier.height(16.dp)
                )

                RegisterLabel("Password")

                Spacer(
                    modifier = Modifier.height(6.dp)
                )

                RegisterInput(
                    value = password,
                    onValueChange = {
                        password = it
                    },
                    placeholder = "Enter password",
                    enabled = !loading && registeredEmail.isBlank(),
                    fieldColour = fieldColour,
                    isPassword = true
                )

                Spacer(
                    modifier = Modifier.height(16.dp)
                )

                RegisterLabel("Confirm Password")

                Spacer(
                    modifier = Modifier.height(6.dp)
                )

                RegisterInput(
                    value = confirmPassword,
                    onValueChange = {
                        confirmPassword = it
                    },
                    placeholder = "Re-enter password",
                    enabled = !loading && registeredEmail.isBlank(),
                    fieldColour = fieldColour,
                    isPassword = true
                )

                if (message.isNotBlank()) {
                    Spacer(
                        modifier = Modifier.height(10.dp)
                    )

                    Text(
                        text = message,
                        color = if (statusIsError) AppColors.DangerText else AppColors.SuccessText,
                        fontSize = 14.sp
                    )
                }

                Spacer(
                    modifier = Modifier.height(22.dp)
                )

                Button(
                    onClick = {
                        val validationError =
                            validateRegistrationInput(
                                firstName = firstName,
                                lastName = lastName,
                                email = email,
                                password = password,
                                confirmPassword = confirmPassword
                            )

                        if (validationError != null) {
                            statusIsError = true
                            message = validationError
                        } else {
                            loading = true
                            onRegister(
                                firstName.trim(),
                                lastName.trim(),
                                email.trim(),
                                password
                            ) { status ->
                                loading = status.loading
                                message = status.message
                                statusIsError = status.isError
                                if (status.accountCreated) {
                                    registeredEmail = email.trim()
                                    emailSent = !status.isError
                                    password = ""
                                    confirmPassword = ""
                                }
                            }
                        }
                    },
                    enabled = !loading && registeredEmail.isBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = purpleColour,
                        contentColor = AppColors.Text
                    )
                ) {
                    Text(
                        text = if (loading) {
                            "Please wait..."
                        } else if (registeredEmail.isNotBlank()) {
                            if (emailSent) "Check your email" else "Account created"
                        } else {
                            "Create Account"
                        },
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(
                    modifier = Modifier.height(10.dp)
                )

                if (registeredEmail.isNotBlank() || message.contains("already exists", ignoreCase = true)) {
                    Text(
                        text = if (emailSent) "Open the verification link in your email before signing in. Check your spam folder too." else "Your account needs email verification. Use Resend verification email to request a new link.",
                        color = labelColour,
                        fontSize = 14.sp
                    )
                    TextButton(
                        enabled = !loading && !resendCooldown && isRegistrationEmailValid(registeredEmail.ifBlank { email }),
                        onClick = {
                            loading = true
                            onResendVerification(registeredEmail.ifBlank { email.trim() }) { status ->
                                loading = status.loading
                                message = status.message
                                statusIsError = status.isError
                                if (!status.loading && !status.isError) {
                                    emailSent = true
                                    resendCooldown = true
                                    scope.launch { delay(60_000); resendCooldown = false }
                                }
                            }
                        }
                    ) {
                        Text(if (resendCooldown) "Wait before resending" else "Resend verification email")
                    }
                }
                OutlinedButton(
                    onClick = onBackClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Back to Login",
                        color = AppColors.PrimaryLight
                    )
                }
            }
        }
    }

}

fun validateRegistrationInput(
    firstName: String,
    lastName: String,
    email: String,
    password: String,
    confirmPassword: String
): String? =
    when {
        firstName.isBlank() -> "Please enter your first name."
        lastName.isBlank() -> "Please enter your last name."
        email.isBlank() -> "Please enter your email address."
        !isRegistrationEmailValid(email) -> "Please enter a valid email address."
        password.length < 8 -> "Password must contain at least 8 characters."
        password != confirmPassword -> "Passwords do not match."
        else -> null
    }

@Composable
private fun RegisterLabel(
    text: String
) {
    Text(
        text = text,
        color = AppColors.Muted,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
private fun RegisterInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    fieldColour: Color,
    isPassword: Boolean = false,
    enabled: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        placeholder = {
            Text(
                text = placeholder,
                color = AppColors.Muted
            )
        },
        singleLine = true,
        shape = RoundedCornerShape(10.dp),
        visualTransformation =
            if (isPassword) {
                PasswordVisualTransformation()
            } else {
                VisualTransformation.None
            },
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = fieldColour,
            unfocusedContainerColor = fieldColour,
            focusedBorderColor = AppColors.Primary,
            unfocusedBorderColor = AppColors.Outline,
            focusedTextColor = AppColors.Text,
            unfocusedTextColor = AppColors.Text,
            cursorColor = AppColors.Text
        )
    )
}

internal fun isRegistrationEmailValid(email: String): Boolean =
    email.trim().matches(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))
