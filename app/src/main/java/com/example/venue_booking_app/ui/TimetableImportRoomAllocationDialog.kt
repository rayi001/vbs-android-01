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

@Composable
internal fun TimetableImportRoomAllocationDialog(
    lecturers: List<AdminUserAccount>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var lecturerId by rememberSaveable { mutableStateOf<String?>(null) }
    var fileUri by rememberSaveable { mutableStateOf<String?>(null) }
    var fileName by rememberSaveable { mutableStateOf("No file chosen") }
    var expanded by remember { mutableStateOf(false) }
    var status by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedLecturer = lecturers.firstOrNull { it.id == lecturerId }
    val selection = selectedLecturer?.name ?: "All Registered Lecturers (Master System Import)"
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
    val purple = Color(0xFF625DF5)
    val muted = Color(0xFF9EABC1)
    val outline = Color(0xFF2C3A55)

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(16.dp).widthIn(max = 840.dp),
            color = Color(0xFF111A2B),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, Color(0xFF383D73))
        ) {
            Column(
                modifier = Modifier.heightIn(max = 720.dp)
                    .background(Brush.linearGradient(listOf(Color(0xFF1B2940), Color(0xFF111A2B))))
                    .verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(12.dp), color = purple.copy(alpha = .18f)) {
                        Icon(Icons.Default.CalendarMonth, null, tint = Color(0xFFAAA8FF), modifier = Modifier.padding(10.dp).size(24.dp))
                    }
                    Text("Admin Timetable Import & Room Allocation", color = Color.White,
                        fontSize = 21.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f).padding(start = 12.dp))
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, "Close timetable import", tint = muted)
                    }
                }
                Surface(shape = RoundedCornerShape(8.dp), color = purple.copy(alpha = .2f)) {
                    Text("Admin Only", color = Color(0xFFAAA8FF), fontWeight = FontWeight.Bold,
                        fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                }
                HorizontalDivider(color = outline)
                Text("Select a registered lecturer from the system below to import and auto-allocate their 12-week weekly room reservations for the entire semester.",
                    color = muted, fontSize = 14.sp, lineHeight = 22.sp)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Select Registered Lecturer", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Box {
                        OutlinedButton(
                            onClick = { expanded = true }, modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, outline),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFF0E1729), contentColor = Color.White),
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Text(selection, modifier = Modifier.weight(1f), fontSize = 14.sp)
                            Icon(Icons.Default.ExpandMore, "Select lecturer", tint = muted)
                        }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false },
                            containerColor = Color(0xFF1B2940)) {
                            DropdownMenuItem(text = { Text("All Registered Lecturers (Master System Import)", color = Color.White) },
                                onClick = { lecturerId = null; expanded = false; status = null })
                            lecturers.forEach { lecturer ->
                                DropdownMenuItem(text = {
                                    Column {
                                        Text(lecturer.name, color = Color.White)
                                        Text(lecturer.email, color = muted, fontSize = 12.sp)
                                    }
                                }, onClick = { lecturerId = lecturer.id; expanded = false; status = null })
                            }
                        }
                    }
                    if (lecturers.isEmpty()) Text("Registered lecturers will appear when live user accounts are available.", color = muted, fontSize = 12.sp)
                }
                Surface(color = Color(0xFF0E1729), shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, outline)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = { picker.launch(arrayOf("text/*", "application/vnd.ms-excel", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")) },
                            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, outline), contentPadding = PaddingValues(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)) {
                            Icon(Icons.Default.AttachFile, null, tint = Color(0xFFAAA8FF))
                            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                                Text("Choose File", fontWeight = FontWeight.SemiBold)
                                Text(fileName, color = muted, fontSize = 12.sp)
                            }
                        }
                        Button(onClick = { status = "Selected $fileName for $selection. Timetable import is not connected to the server yet; no reservations were created." },
                            enabled = fileUri != null, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = purple, contentColor = Color.White,
                                disabledContainerColor = purple.copy(alpha = .3f), disabledContentColor = muted)) {
                            Icon(Icons.Default.FileUpload, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Import File", fontWeight = FontWeight.Bold)
                        }
                        HorizontalDivider(color = outline)
                        Button(onClick = { status = "Semester 3 timetable import is not connected to the server yet; no reservations were created." },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00AC83), contentColor = Color.White)) {
                            Icon(Icons.Default.Bolt, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import Semester 3 Timetable", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
                status?.let {
                    Surface(color = Color(0xFF1B2940), shape = RoundedCornerShape(12.dp)) {
                        Text(it, color = Color(0xFFFFC66D), fontSize = 13.sp, modifier = Modifier.padding(14.dp))
                    }
                }
            }
        }
    }
}
