package com.example.venue_booking_app.ui

import android.content.Context
import android.content.ClipData
import android.content.Intent
import android.content.ActivityNotFoundException
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.venue_booking_app.*
import com.google.gson.JsonParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import retrofit2.Response
import java.io.File

private val roomMuted = AppColors.Muted
private val roomPurple = AppColors.Primary

// Give the installed camera temporary access to the full-resolution output file.
private class RoomCameraCapture : ActivityResultContracts.TakePicture() {
    override fun createIntent(context: Context, input: Uri): Intent =
        super.createIntent(context, input).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            clipData = ClipData.newRawUri("Room photo", input)
        }
}

@Composable
internal fun AddRoomDialog(token: String, onDismiss: () -> Unit, onCreated: () -> Unit,
    existingRoom: com.example.venue_booking_app.RoomResponse? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by rememberSaveable { mutableStateOf(existingRoom?.roomName.orEmpty()) }
    var code by rememberSaveable { mutableStateOf(existingRoom?.roomCode.orEmpty()) }
    var location by rememberSaveable { mutableStateOf(existingRoom?.location.orEmpty()) }
    var capacity by rememberSaveable { mutableStateOf(existingRoom?.capacity?.toString() ?: "40") }
    var type by rememberSaveable { mutableStateOf(existingRoom?.roomType ?: "Lecture Room") }
    var maintenance by rememberSaveable { mutableStateOf(existingRoom?.isUnderMaintenance ?: false) }
    var photos by rememberSaveable { mutableStateOf(ArrayList(existingRoom?.imageUrls.orEmpty())) }
    var featureIds by rememberSaveable { mutableStateOf(ArrayList(existingRoom?.features.orEmpty().mapNotNull { it.id })) }
    var pendingCamera by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingFile by rememberSaveable { mutableStateOf<String?>(null) }
    var imageUrl by rememberSaveable { mutableStateOf("") }
    var createdId by rememberSaveable { mutableStateOf<String?>(null) }
    var features by remember { mutableStateOf<List<FeatureResponse>>(emptyList()) }
    var featuresLoading by remember { mutableStateOf(true) }
    var featuresError by remember { mutableStateOf<String?>(null) }
    var retryFeatures by remember { mutableStateOf(0) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var typeExpanded by remember { mutableStateOf(false) }
    val uploaded = remember { mutableMapOf<String, String>() }
    val locked = saving || createdId != null

    LaunchedEffect(retryFeatures) {
        featuresLoading = true
        featuresError = null
        try { features = requireRoomResponse(RetrofitClient.api.getFeatures()) }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { featuresError = e.message ?: "Unable to load equipment." }
        finally { featuresLoading = false }
    }

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        uris.forEach { uri -> runCatching {
            context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } }
        val combined = (photos + uris.map { it.toString() }).distinct()
        photos = ArrayList(combined.take(6))
        if (combined.size > 6) message = "A room can have up to 6 photos. Only the first 6 were selected."
    }
    val camera = rememberLauncherForActivityResult(RoomCameraCapture()) { success ->
        val capturedFile = pendingFile?.let { File(it) }
        if (success && pendingCamera != null && capturedFile?.length()?.let { it > 0L } == true && photos.size < 6) {
            photos = ArrayList(photos + pendingCamera!!)
            message = null
        } else {
            capturedFile?.delete()
            if (success) message = "The camera did not return a usable photo. Please take the photo again."
        }
        pendingCamera = null
        pendingFile = null
    }

    val closeDialog: () -> Unit = { if (createdId != null) onCreated() else onDismiss() }
    Dialog(onDismissRequest = { if (!saving) closeDialog() },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = !saving, dismissOnClickOutside = !saving)) {
        Surface(modifier = Modifier.fillMaxWidth().padding(16.dp).imePadding(),
            shape = RoundedCornerShape(24.dp), color = AppColors.Surface, border = BorderStroke(1.dp, AppColors.Outline)) {
            Column(Modifier.heightIn(max = 760.dp).verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (existingRoom == null) "Add New Venue / Room" else "Edit Venue / Room", color = AppColors.Text, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = closeDialog, enabled = !saving) { Icon(Icons.Default.Close, "Close add room", tint = roomMuted) }
                }
                RoomInput("Room Name", name, { name = it }, "Lecture Room A101", !locked)
                RoomInput("Room Code", code, { code = it }, "A101", !locked)
                RoomInput("Location / Building", location, { location = it }, "Building A", !locked)
                RoomInput("Capacity", capacity, { capacity = it }, "40", !locked, KeyboardType.Number)
                Column {
                    Text("Room Type", color = roomMuted, fontWeight = FontWeight.SemiBold)
                    Box {
                        OutlinedButton(onClick = { typeExpanded = true }, enabled = !locked, modifier = Modifier.fillMaxWidth()) {
                            Text(type, color = AppColors.Text, modifier = Modifier.weight(1f))
                            Icon(Icons.Default.ExpandMore, null, tint = roomMuted)
                        }
                        DropdownMenu(expanded = typeExpanded, onDismissRequest = { typeExpanded = false }, containerColor = AppColors.Input) {
                            listOf("Lecture Room", "Computer Lab", "Meeting Room", "Auditorium").forEach { option ->
                                DropdownMenuItem(text = { Text(option, color = AppColors.Text) }, onClick = { type = option; typeExpanded = false })
                            }
                        }
                    }
                }
                Text("Assigned Equipment & Features", color = roomMuted, fontWeight = FontWeight.SemiBold)
                Surface(shape = RoundedCornerShape(12.dp), color = AppColors.Input) {
                    Column(Modifier.fillMaxWidth().heightIn(max = 220.dp).verticalScroll(rememberScrollState()).padding(8.dp)) {
                        if (featuresLoading) CircularProgressIndicator(Modifier.padding(12.dp).size(24.dp), color = roomPurple)
                        featuresError?.let { Text(it, color = AppColors.DangerText, modifier = Modifier.padding(8.dp)); TextButton(onClick = { retryFeatures++ }) { Text("Retry equipment") } }
                        if (!featuresLoading && featuresError == null && features.isEmpty()) Text("No equipment features configured.", color = roomMuted, modifier = Modifier.padding(8.dp))
                        features.filter { !it.id.isNullOrBlank() }.forEach { feature ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = feature.id in featureIds, enabled = !locked,
                                    onCheckedChange = { checked -> featureIds = ArrayList(if (checked) featureIds + feature.id!! else featureIds - feature.id!!) },
                                    colors = CheckboxDefaults.colors(checkedColor = roomPurple, uncheckedColor = roomMuted))
                                Text(feature.name ?: "Equipment", color = AppColors.Text)
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Room Images / Photos", color = roomMuted, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Surface(color = roomPurple, shape = RoundedCornerShape(8.dp)) { Text("${photos.size} / 6", color = AppColors.Text, modifier = Modifier.padding(8.dp), fontWeight = FontWeight.Bold) }
                }
                if (photos.isEmpty()) Surface(shape = RoundedCornerShape(12.dp), color = AppColors.Input) {
                    Text("No images added yet. Add up to 6 photos per room.", color = roomMuted, modifier = Modifier.fillMaxWidth().padding(18.dp))
                }
                photos.forEachIndexed { index, photo ->
                    Surface(shape = RoundedCornerShape(12.dp), color = AppColors.Input) {
                        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            RoomPhotoPreview(photo)
                            Text(if (photo.startsWith("http")) photo else "Room photo ${index + 1}", color = roomMuted, fontSize = 12.sp,
                                maxLines = 2, modifier = Modifier.weight(1f).padding(10.dp))
                            IconButton(enabled = !locked, onClick = { photos = ArrayList(photos.filterIndexed { i, _ -> i != index }) }) {
                                Icon(Icons.Default.Delete, "Remove photo ${index + 1}", tint = AppColors.DangerText)
                            }
                        }
                    }
                }
                Button(onClick = {
                    try {
                        message = null
                        val directory = File(context.cacheDir, "room_photos").apply { mkdirs() }
                        val file = File.createTempFile("room_", ".jpg", directory)
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.roomphotos", file)
                        pendingCamera = uri.toString(); pendingFile = file.absolutePath
                        camera.launch(uri)
                    } catch (e: Exception) {
                        pendingFile?.let { File(it).delete() }; pendingCamera = null; pendingFile = null
                        message = if (e is ActivityNotFoundException)
                            "No camera app is available. Enable a camera app on your device or upload an image file."
                        else "Unable to open the camera. Please try again or upload an image file."
                    }
                }, enabled = !locked && photos.size < 6 && pendingCamera == null,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = roomPurple)) {
                    Icon(Icons.Default.PhotoCamera, null); Spacer(Modifier.width(8.dp)); Text("Open Camera")
                }
                OutlinedButton(onClick = { runCatching { gallery.launch(arrayOf("image/*")) }.onFailure { message = "Unable to open the image picker." } },
                    enabled = !locked && photos.size < 6, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.PhotoLibrary, null); Spacer(Modifier.width(8.dp)); Text("Upload Image File")
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = imageUrl, onValueChange = { imageUrl = it }, placeholder = { Text("https://example.com/room.jpg") },
                        enabled = !locked && photos.size < 6, modifier = Modifier.weight(1f), singleLine = true, colors = roomFieldColors())
                    Button(enabled = !locked && photos.size < 6 && imageUrl.isNotBlank(), onClick = {
                        val url = imageUrl.trim()
                        if (isRoomImageUrl(url)) { photos = ArrayList((photos + url).distinct()); imageUrl = ""; message = null }
                        else message = "Enter a valid HTTP or HTTPS image URL."
                    }, colors = ButtonDefaults.buttonColors(containerColor = roomPurple)) { Text("Add") }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(maintenance, { maintenance = it }, enabled = !locked, colors = CheckboxDefaults.colors(checkedColor = roomPurple, uncheckedColor = roomMuted))
                    Text("Under Maintenance / Deactivated", color = AppColors.Text, modifier = Modifier.weight(1f))
                }
                message?.let { Text(it, color = AppColors.WarningText, fontSize = 13.sp) }
                Button(onClick = {
                    val validation = validateNewRoom(name, code, location, capacity)
                    if (validation != null) { message = validation; return@Button }
                    if (imageUrl.isNotBlank()) { message = "Add the image URL or clear it before saving."; return@Button }
                    if (token.isBlank()) { message = "Please sign in as an administrator again."; return@Button }
                    saving = true; message = "Saving room..."
                    scope.launch {
                        try {
                            val authorization = "Bearer ${token.trim()}"
                            if (existingRoom != null) {
                                val urls = photos.map { photo ->
                                    if (isRoomImageUrl(photo) || photo.startsWith("/uploads/")) photo else uploaded[photo] ?: uploadLocalRoomPhoto(context, photo, authorization).also { uploaded[photo] = it }
                                }
                                requireRoomResponse(RetrofitClient.api.updateRoom(requireNotNull(existingRoom.id), authorization,
                                    UpdateRoomRequest(name.trim(), code.trim(), location.trim(), capacity.toInt(), type, urls, featureIds, maintenance)))
                                onCreated()
                                return@launch
                            }
                            if (createdId == null) {
                                val urls = photos.map { photo ->
                                    if (isRoomImageUrl(photo)) photo else uploaded[photo] ?: uploadLocalRoomPhoto(context, photo, authorization).also { uploaded[photo] = it }
                                }
                                val result = requireRoomResponse(RetrofitClient.api.createRoom(authorization,
                                    CreateRoomRequest(name.trim(), code.trim(), location.trim(), capacity.toInt(), type, urls, featureIds)))
                                createdId = result.id ?: error("Room was created but the server returned no ID. Refresh the catalog before retrying.")
                            }
                            if (maintenance) {
                                val room = requireRoomResponse(RetrofitClient.api.getRoom(createdId!!))
                                requireRoomResponse(RetrofitClient.api.updateRoom(createdId!!, authorization,
                                    UpdateRoomRequest(room.roomName, room.roomCode.orEmpty(), room.location.orEmpty(),
                                        room.capacity, room.roomType ?: type, room.imageUrls.orEmpty(),
                                        room.features.orEmpty().mapNotNull { it.id }, true)))
                            }
                            onCreated()
                        } catch (e: CancellationException) { throw e }
                        catch (e: Exception) { message = if (createdId != null) "Room created, but maintenance could not be set. Retry maintenance or close and refresh the catalog. ${e.message}" else e.message ?: "Unable to save room." }
                        finally { saving = false }
                    }
                }, enabled = !saving, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = roomPurple)) {
                    if (saving) CircularProgressIndicator(Modifier.size(20.dp), color = AppColors.Text, strokeWidth = 2.dp)
                    else Text(if (createdId != null) "Retry Maintenance" else "Save Room", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

internal fun validateNewRoom(name: String, code: String, location: String, capacity: String): String? = when {
    name.isBlank() -> "Enter a room name."
    code.isBlank() -> "Enter a room code."
    location.isBlank() -> "Enter a location / building."
    capacity.toIntOrNull()?.let { it > 0 } != true -> "Capacity must be a positive whole number."
    else -> null
}

internal fun isRoomImageUrl(value: String): Boolean = runCatching {
    val uri = java.net.URI(value)
    (uri.scheme == "http" || uri.scheme == "https") && !uri.host.isNullOrBlank()
}.getOrDefault(false)

private fun <T> requireRoomResponse(response: Response<T>): T {
    if (!response.isSuccessful) {
        val raw = response.errorBody()?.string().orEmpty()
        val detail = runCatching { JsonParser.parseString(raw).asJsonObject.let { it.get("message")?.asString ?: it.get("title")?.asString } }.getOrNull()
        error(detail ?: when (response.code()) { 401 -> "Your session expired. Please sign in again."; 403 -> "Administrator access is required."; else -> "Room API returned HTTP ${response.code()}." })
    }
    return response.body() ?: error("The room API returned an empty response.")
}

private suspend fun uploadLocalRoomPhoto(context: Context, photo: String, authorization: String): String = withContext(Dispatchers.IO) {
    val uri = Uri.parse(photo)
    val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
    require(mime.startsWith("image/")) { "Please select an image file." }
    val extension = android.webkit.MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: "jpg"
    val temporary = File.createTempFile("upload_", ".$extension", context.cacheDir)
    try {
        context.contentResolver.openInputStream(uri)?.use { input -> temporary.outputStream().use { output ->
            val buffer = ByteArray(8192)
            var total = 0L
            while (true) { val count = input.read(buffer); if (count < 0) break; total += count
                require(total <= 20L * 1024 * 1024) { "Each photo must be smaller than 20 MB." }; output.write(buffer, 0, count) }
        } } ?: error("Unable to read this photo. Please select it again.")
        require(temporary.length() > 0) { "The selected photo is empty." }
        val part = MultipartBody.Part.createFormData("file", temporary.name, temporary.asRequestBody(mime.toMediaType()))
        requireRoomResponse(RetrofitClient.api.uploadRoomImage(authorization, part)).imageUrl?.takeIf { it.isNotBlank() }
            ?: error("The server did not return an uploaded image URL.")
    } finally { temporary.delete() }
}

@Composable
private fun RoomPhotoPreview(photo: String) {
    val context = LocalContext.current
    val bitmap by produceState<android.graphics.Bitmap?>(null, photo) {
        if (!photo.startsWith("http")) value = withContext(Dispatchers.IO) {
            runCatching {
                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(Uri.parse(photo))?.use { BitmapFactory.decodeStream(it, null, options) }
                options.inSampleSize = 1
                while (maxOf(options.outWidth, options.outHeight) / options.inSampleSize > 256) options.inSampleSize *= 2
                options.inJustDecodeBounds = false
                context.contentResolver.openInputStream(Uri.parse(photo))?.use { BitmapFactory.decodeStream(it, null, options) }
            }.getOrNull()
        }
    }
    if (bitmap != null) Image(bitmap!!.asImageBitmap(), "Room photo preview", Modifier.size(64.dp), contentScale = ContentScale.Crop)
    else Icon(Icons.Default.Image, null, tint = roomMuted, modifier = Modifier.size(64.dp))
}

@Composable
private fun RoomInput(label: String, value: String, change: (String) -> Unit, placeholder: String, enabled: Boolean, keyboard: KeyboardType = KeyboardType.Text) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, color = roomMuted, fontWeight = FontWeight.SemiBold)
        OutlinedTextField(value, change, modifier = Modifier.fillMaxWidth(), enabled = enabled, singleLine = true,
            placeholder = { Text(placeholder) }, keyboardOptions = KeyboardOptions(keyboardType = keyboard), shape = RoundedCornerShape(12.dp), colors = roomFieldColors())
    }
}

@Composable
private fun roomFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = AppColors.Input, unfocusedContainerColor = AppColors.Input,
    focusedTextColor = AppColors.Text, unfocusedTextColor = AppColors.Text,
    focusedBorderColor = roomPurple, unfocusedBorderColor = AppColors.Outline,
    focusedPlaceholderColor = roomMuted, unfocusedPlaceholderColor = roomMuted, cursorColor = roomPurple)
