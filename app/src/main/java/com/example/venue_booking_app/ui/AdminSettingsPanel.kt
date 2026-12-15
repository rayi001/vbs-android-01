package com.example.venue_booking_app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.venue_booking_app.DocumentTypeRequest
import com.example.venue_booking_app.RetrofitClient
import com.google.gson.JsonObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun AdminSettingsPanel(token: String) {
    val scope = rememberCoroutineScope()
    var documents by remember { mutableStateOf(emptyList<JsonObject>()) }
    var features by remember { mutableStateOf(emptyList<JsonObject>()) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf(false) }
    var featureMode by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<JsonObject?>(null) }
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var active by remember { mutableStateOf(true) }
    var deleting by remember { mutableStateOf<JsonObject?>(null) }
    suspend fun refresh() {
        busy = true
        try {
            val docs = RetrofitClient.api.getDocumentTypes()
            docs.requireSuccess(); documents = docs.body()?.asJsonArray?.map { it.asJsonObject }.orEmpty()
            val response = RetrofitClient.api.getAdminResource("api/Feature", "Bearer $token")
            response.requireSuccess(); features = response.body()?.asJsonArray?.map { it.asJsonObject }.orEmpty()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            message = e.message
        } finally { busy = false }
    }
    fun open(document: JsonObject?, feature: Boolean) {
        selected = document; featureMode = feature
        name = document?.field("name").orEmpty(); description = document?.field("description").orEmpty()
        active = document?.get("isActive")?.asBoolean ?: true
        message = null; editing = true
    }
    LaunchedEffect(token) { refresh() }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Document types & equipment", style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(enabled = !busy, onClick = { open(null, false) }) { Text("Add type") }
            OutlinedButton(enabled = !busy, onClick = { open(null, true) }) { Text("Add equipment") }
        }
        OutlinedButton(enabled = !busy, onClick = { scope.launch { message = null; refresh() } }) { Text("Refresh") }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Text("Document types", style = MaterialTheme.typography.titleMedium) }
            documents.forEach { document -> item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(document.field("name")); Text(document.field("description"))
                        Text(if (document.get("isActive")?.asBoolean == true) "Active" else "Inactive")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(enabled = !busy, onClick = { open(document, false) }) { Text("Edit") }
                            TextButton(enabled = !busy, onClick = { deleting = document }) { Text("Delete") }
                        }
                    }
                }
            } }
            item { Text("Equipment", style = MaterialTheme.typography.titleMedium) }
            features.forEach { feature -> item {
                Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) { Text(feature.field("name")); Text(feature.field("description")) } }
            } }
        }
    }
    if (editing) AlertDialog(onDismissRequest = { if (!busy) editing = false },
        title = { Text(if (featureMode) "Add equipment" else if (selected == null) "Add document type" else "Edit document type") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it }, enabled = !busy, label = { Text("Name") })
            OutlinedTextField(description, { description = it }, enabled = !busy, label = { Text("Description") })
            if (selected != null) Row { Checkbox(active, { active = it }, enabled = !busy); Text("Active", Modifier.padding(top = 12.dp)) }
            message?.let { Text(it) }
        } }, confirmButton = {
            TextButton(enabled = !busy && name.isNotBlank(), onClick = {
                busy = true
                scope.launch {
                    try {
                        val request = mapOf("name" to name.trim(), "description" to description.trim())
                        val response = if (featureMode) RetrofitClient.api.createFeature("Bearer $token", request)
                            else if (selected == null) RetrofitClient.api.createDocumentType("Bearer $token", request)
                            else RetrofitClient.api.updateDocumentType(selected!!.field("id"), "Bearer $token", DocumentTypeRequest(name.trim(), description.trim(), active))
                        response.requireSuccess(); editing = false; refresh(); message = "Saved."
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        message = e.message
                    } finally { busy = false }
                }
            }) { Text("Save") }
        }, dismissButton = { TextButton(enabled = !busy, onClick = { editing = false }) { Text("Cancel") } })
    deleting?.let { document ->
        AlertDialog(onDismissRequest = { if (!busy) deleting = null }, title = { Text("Delete document type?") },
            text = { Text("Delete ${document.field("name")}? This cannot be undone.") }, confirmButton = {
                TextButton(enabled = !busy, onClick = {
                    busy = true
                    scope.launch {
                        try {
                            val response = RetrofitClient.api.deleteDocumentType(document.field("id"), "Bearer $token")
                            response.requireSuccess(); deleting = null; refresh()
                        } catch (e: Exception) {
                            if (e is CancellationException) throw e
                            deleting = null; message = e.message
                        } finally { busy = false }
                    }
                }) { Text("Delete") }
            }, dismissButton = { TextButton(enabled = !busy, onClick = { deleting = null }) { Text("Cancel") } })
    }
}
