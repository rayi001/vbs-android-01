package com.example.venue_booking_app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.venue_booking_app.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun EditProfileDialog(token: String, user: UserResponse?, onDismiss: () -> Unit, onSaved: (UserResponse) -> Unit) {
    var first by remember { mutableStateOf(user?.firstName.orEmpty()) }
    var last by remember { mutableStateOf(user?.lastName.orEmpty()) }
    var email by remember { mutableStateOf(user?.email.orEmpty()) }
    var photo by remember { mutableStateOf<Uri?>(null) }
    var imageUrl by remember { mutableStateOf(user?.profileImageUrl) }
    var busy by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { photo = it }
    LaunchedEffect(token) {
        try {
            val response = RetrofitClient.api.getMyProfile("Bearer $token")
            response.requireSuccess()
            response.body()?.let { first = it.firstName.orEmpty(); last = it.lastName.orEmpty(); email = it.email.orEmpty(); imageUrl = it.profileImageUrl }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            message = e.message
        } finally { busy = false }
    }
    AlertDialog(onDismissRequest = { if (!busy) onDismiss() }, title = { Text("Edit profile") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(first, { first = it }, label = { Text("First name") }, enabled = !busy, singleLine = true)
                OutlinedTextField(last, { last = it }, label = { Text("Last name") }, enabled = !busy, singleLine = true)
                OutlinedTextField(email, { email = it }, label = { Text("Email") }, enabled = !busy, singleLine = true)
                OutlinedButton(enabled = !busy, onClick = { picker.launch(arrayOf("image/*")) }) { Text(if (photo == null) "Choose profile photo" else "Photo selected") }
                message?.let { Text(it) }
            }
        }, confirmButton = {
            TextButton(enabled = !busy, onClick = {
                if (first.isBlank() || last.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
                    message = "Enter your first name, last name, and a valid email."
                } else {
                    busy = true
                    scope.launch {
                        try {
                            photo?.let {
                                val part = withContext(Dispatchers.IO) { readUploadPart(context, it) }
                                val response = RetrofitClient.api.uploadAvatar("Bearer $token", part)
                                response.requireSuccess()
                                imageUrl = response.body()?.asJsonObject?.get("profileImageUrl")?.asString ?: error("No photo URL returned.")
                            }
                            val response = RetrofitClient.api.updateMyProfile("Bearer $token", UpdateProfileRequest(first.trim(), last.trim(), email.trim(), imageUrl))
                            response.requireSuccess()
                            onSaved(requireNotNull(response.body()) { "No profile returned." })
                        } catch (e: Exception) {
                            if (e is CancellationException) throw e
                            message = e.message ?: "Unable to save profile."
                        } finally { busy = false }
                    }
                }
            }) { Text(if (busy) "Saving..." else "Save") }
        }, dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } })
}
