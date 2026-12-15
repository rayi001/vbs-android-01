package com.example.venue_booking_app.ui

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.venue_booking_app.RetrofitClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

@Composable
internal fun TimetableImportRoomAllocationDialog(
    token: String,
    lecturers: List<AdminUserAccount>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var lecturerId by rememberSaveable { mutableStateOf<String?>(null) }
    var fileUri by rememberSaveable { mutableStateOf<String?>(null) }
    var fileName by rememberSaveable { mutableStateOf("No file chosen") }
    var expanded by remember { mutableStateOf(false) }
    var status by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedLecturer = lecturers.firstOrNull { it.id == lecturerId }
    val selection = selectedLecturer?.name ?: "Current administrator (default owner)"
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
            }.onSuccess { name ->
                fileUri = uri.toString()
                fileName = name ?: "Selected timetable file"
                status = null
            }.onFailure { status = "Unable to read this file. Please choose it again." }
        }
    }
    val purple = AppColors.Primary
    val muted = AppColors.Muted
    val outline = AppColors.Outline
    fun importTimetable(original: Boolean) {
        if (busy) return
        busy = true
        status = "Importing timetable..."
        scope.launch {
            try {
                val response = if (original) {
                    RetrofitClient.api.importOriginalTimetable("Bearer $token",
                        lecturerId?.let { mapOf("lecturerId" to it) } ?: emptyMap())
                } else {
                    val uri = Uri.parse(requireNotNull(fileUri))
                    val bytes = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            val output = java.io.ByteArrayOutputStream()
                            val buffer = ByteArray(8192)
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                require(output.size() + count <= 10 * 1024 * 1024) { "Choose a timetable smaller than 10 MB." }
                                output.write(buffer, 0, count)
                            }
                            output.toByteArray()
                        } ?: error("Unable to open the selected file. Choose it again.")
                    }
                    RetrofitClient.api.importAdminTimetable("Bearer $token",
                        MultipartBody.Part.createFormData("file", fileName,
                            bytes.toRequestBody("application/octet-stream".toMediaType())),
                        lecturerId?.toRequestBody("text/plain".toMediaType()))
                }
                response.requireSuccess()
                val result = response.body()?.asJsonObject
                status = "Import complete: ${result?.get("importedRows")?.asInt ?: 0} timetable entries, " +
                    "${result?.get("generatedBookings")?.asInt ?: 0} reservations created."
                val errors = result?.getAsJsonArray("errors")?.joinToString("\n") { it.asString }.orEmpty()
                if (errors.isNotBlank()) status += "\nSome rows could not be imported:\n$errors"
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                status = e.message ?: "Import failed. Please try again."
            } finally { busy = false }
        }
    }

    Dialog(onDismissRequest = { if (!busy) onDismiss() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(16.dp).widthIn(max = 840.dp),
            color = AppColors.Input,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, AppColors.Outline)
        ) {
            Column(
                modifier = Modifier.heightIn(max = 720.dp)
                    .background(Brush.linearGradient(listOf(AppColors.Surface, AppColors.Input)))
                    .verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(12.dp), color = purple.copy(alpha = .18f)) {
                        Icon(Icons.Default.CalendarMonth, null, tint = AppColors.PrimaryLight, modifier = Modifier.padding(10.dp).size(24.dp))
                    }
                    Text("Admin Timetable Import & Room Allocation", color = AppColors.Text,
                        fontSize = 21.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f).padding(start = 12.dp))
                    IconButton(enabled = !busy, onClick = onDismiss) {
                        Icon(Icons.Default.Close, "Close timetable import", tint = muted)
                    }
                }
                Surface(shape = RoundedCornerShape(8.dp), color = purple.copy(alpha = .2f)) {
                    Text("Admin Only", color = AppColors.PrimaryLight, fontWeight = FontWeight.Bold,
                        fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                }
                HorizontalDivider(color = outline)
                Text("Select a registered lecturer from the system below to import and auto-allocate their 12-week weekly room reservations for the entire semester.",
                    color = muted, fontSize = 14.sp, lineHeight = 22.sp)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Select Registered Lecturer", color = AppColors.Text, fontWeight = FontWeight.SemiBold)
                    Box {
                        OutlinedButton(
                            enabled = !busy, onClick = { expanded = true }, modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, outline),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = AppColors.Background, contentColor = AppColors.Text),
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Text(selection, modifier = Modifier.weight(1f), fontSize = 14.sp)
                            Icon(Icons.Default.ExpandMore, "Select lecturer", tint = muted)
                        }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false },
                            containerColor = AppColors.Surface) {
                            DropdownMenuItem(text = { Text("Current administrator (default owner)", color = AppColors.Text) },
                                onClick = { lecturerId = null; expanded = false; status = null })
                            lecturers.forEach { lecturer ->
                                DropdownMenuItem(text = {
                                    Column {
                                        Text(lecturer.name, color = AppColors.Text)
                                        Text(lecturer.email, color = muted, fontSize = 12.sp)
                                    }
                                }, onClick = { lecturerId = lecturer.id; expanded = false; status = null })
                            }
                        }
                    }
                    if (lecturers.isEmpty()) Text("Registered lecturers will appear when live user accounts are available.", color = muted, fontSize = 12.sp)
                }
                Surface(color = AppColors.Background, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, outline)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(enabled = !busy, onClick = { picker.launch(arrayOf("text/*", "application/pdf", "application/msword", "application/vnd.openxmlformats-officedocument.wordprocessingml.document")) },
                            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, outline), contentPadding = PaddingValues(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AppColors.Text)) {
                            Icon(Icons.Default.AttachFile, null, tint = AppColors.PrimaryLight)
                            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                                Text("Choose File", fontWeight = FontWeight.SemiBold)
                                Text(fileName, color = muted, fontSize = 12.sp)
                            }
                        }
                        Button(onClick = { importTimetable(false) },
                            enabled = fileUri != null && !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = purple, contentColor = AppColors.Text,
                                disabledContainerColor = purple.copy(alpha = .3f), disabledContentColor = muted)) {
                            Icon(Icons.Default.FileUpload, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Import File", fontWeight = FontWeight.Bold)
                        }
                        HorizontalDivider(color = outline)
                        Button(enabled = !busy, onClick = { importTimetable(true) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AppColors.Success, contentColor = AppColors.Text)) {
                            Icon(Icons.Default.Bolt, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import Semester 3 Timetable", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
                status?.let {
                    Surface(color = AppColors.Surface, shape = RoundedCornerShape(12.dp)) {
                        Text(it, color = AppColors.WarningText, fontSize = 13.sp, modifier = Modifier.padding(14.dp))
                    }
                }
            }
        }
    }
}
