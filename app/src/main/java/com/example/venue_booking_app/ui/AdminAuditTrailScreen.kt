package com.example.venue_booking_app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.venue_booking_app.RetrofitClient
import com.google.gson.JsonArray
import com.google.gson.JsonElement

data class AdminAuditTrailEntry(
    val id: String,
    val actor: String,
    val action: String,
    val entity: String,
    val detail: String,
    val createdAt: String,
    val severity: String
)

@Composable
fun AdminAuditTrailScreen(
    token: String,
    onBackClick: () -> Unit
) {
    var entries by remember {
        mutableStateOf(emptyList<AdminAuditTrailEntry>())
    }
    var isLoading by remember {
        mutableStateOf(false)
    }
    var errorMessage by remember {
        mutableStateOf<String?>(null)
    }
    var refreshTick by remember {
        mutableStateOf(0)
    }
    var search by remember {
        mutableStateOf("")
    }

    LaunchedEffect(token, refreshTick) {
        isLoading = true
        errorMessage = null

        loadAuditTrail(
            token = token,
            onSuccess = {
                entries = it
                isLoading = false
                errorMessage = null
            },
            onError = {
                entries = emptyList()
                errorMessage = it
                isLoading = false
            }
        )
    }

    val filteredEntries =
        filterAuditTrail(
            entries = entries,
            search = search
        )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .padding(16.dp)
    ) {
        ScreenHeader(
            title = "System Audit Trail",
            onBackClick = onBackClick
        )

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedTextField(
            value = search,
            onValueChange = {
                search = it
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = {
                Text(
                    text = "Search actor, action, entity...",
                    color = AppColors.Muted
                )
            },
            colors = auditTextFieldColors()
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (isLoading || errorMessage != null) {
            AuditStatusBanner(
                isLoading = isLoading,
                message = errorMessage,
                onRefreshClick = {
                    refreshTick += 1
                }
            )

            Spacer(modifier = Modifier.height(12.dp))
        }

        AuditSectionCard(
            title = "Audit Events",
            subtitle = "${filteredEntries.size} of ${entries.size} entries from API"
        ) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!isLoading && filteredEntries.isEmpty()) {
                    item {
                        Text(
                            text = errorMessage ?: "No audit entries found.",
                            color = if (errorMessage == null) {
                                AppColors.Muted
                            } else {
                                AppColors.DangerText
                            },
                            fontSize = 14.sp
                        )
                    }
                }

                items(filteredEntries, key = { it.id }) { entry ->
                    AuditTrailRow(entry = entry)
                }
            }
        }
    }
}

fun filterAuditTrail(
    entries: List<AdminAuditTrailEntry>,
    search: String
): List<AdminAuditTrailEntry> =
    entries.filter { entry ->
        search.isBlank() ||
            entry.actor.contains(search, ignoreCase = true) ||
            entry.action.contains(search, ignoreCase = true) ||
            entry.entity.contains(search, ignoreCase = true) ||
            entry.detail.contains(search, ignoreCase = true)
    }

fun parseAuditTrail(
    body: JsonElement
): List<AdminAuditTrailEntry> =
    extractAuditArray(body)
        .mapIndexedNotNull { index, element ->
            val item = element.takeIf { it.isJsonObject }?.asJsonObject
                ?: return@mapIndexedNotNull null
            val id = item.auditText(
                "id",
                "auditId",
                "audit_id",
                "logId",
                "log_id",
                "eventId",
                "event_id"
            ) ?: "audit-$index"

            AdminAuditTrailEntry(
                id = id,
                actor = item.auditText(
                    "actor",
                    "actorName",
                    "userName",
                    "user_name",
                    "fullName",
                    "full_name",
                    "email",
                    "userEmail",
                    "user_email"
                ) ?: "System",
                action = item.auditText(
                    "action",
                    "event",
                    "eventName",
                    "event_name",
                    "operation",
                    "activity"
                ) ?: "Activity",
                entity = item.auditText(
                    "entity",
                    "entityName",
                    "entity_name",
                    "tableName",
                    "table_name",
                    "resource",
                    "module"
                ) ?: "System",
                detail = item.auditText(
                    "detail",
                    "details",
                    "description",
                    "message",
                    "changes",
                    "metadata"
                ) ?: "No details provided",
                createdAt = item.auditText(
                    "createdAt",
                    "created_at",
                    "timestamp",
                    "eventTime",
                    "event_time",
                    "date"
                ) ?: "Time unavailable",
                severity = item.auditText(
                    "severity",
                    "level",
                    "status",
                    "type"
                ) ?: "Info"
            )
        }

private suspend fun loadAuditTrail(
    token: String,
    onSuccess: (List<AdminAuditTrailEntry>) -> Unit,
    onError: (String) -> Unit
) {
    val cleanToken = token.trim()
    if (cleanToken.isBlank()) {
        onError("Sign in again to load system audit trail.")
        return
    }

    var lastError = "System audit trail endpoint was not found."
    var hasBlockingFailure = false

    auditTrailPaths().forEach { path ->
        try {
            val response =
                RetrofitClient.api.getAdminResource(
                    url = path,
                    authorization = "Bearer $cleanToken"
                )

            if (response.isSuccessful) {
                val body = response.body()
                if (body != null && !body.isJsonNull) {
                    val entries = parseAuditTrail(body)
                    if (entries.isNotEmpty()) {
                        onSuccess(entries)
                        return
                    }
                    lastError = "$path returned no audit entries."
                } else {
                    lastError = "$path returned an empty response."
                }
            } else if (response.code() == 401 || response.code() >= 500) {
                hasBlockingFailure = true
                lastError = "$path failed with HTTP ${response.code()}."
            } else {
                lastError = "$path failed with HTTP ${response.code()}."
            }
        } catch (exception: Exception) {
            hasBlockingFailure = true
            lastError = exception.message ?: "Cannot connect to $path."
        }
    }

    if (hasBlockingFailure) {
        onError(lastError)
    } else {
        onSuccess(emptyList())
    }
}

private fun auditTrailPaths(): List<String> =
    listOf(
        "api/Admin/audit-trail",
        "api/Admin/audit",
        "api/Admin/audit-logs",
        "api/Admin/system-audit",
        "api/Admin/system-audit-trail",
        "api/Audit",
        "api/AuditTrail",
        "api/AuditLogs",
        "api/AuditLog",
        "api/SystemAudit",
        "api/SystemAuditTrail",
        "api/Logs"
    )

private fun extractAuditArray(
    body: JsonElement
): JsonArray =
    when {
        body.isJsonArray -> body.asJsonArray
        body.isJsonObject -> {
            val jsonObject = body.asJsonObject
            val wrappedArray = listOf(
                "value",
                "items",
                "auditTrail",
                "audit_trail",
                "auditLogs",
                "audit_logs",
                "logs",
                "events",
                "data",
                "Value",
                "Items"
            )
                .asSequence()
                .mapNotNull { key -> jsonObject.get(key) }
                .firstOrNull { it.isJsonArray }
                ?.asJsonArray

            wrappedArray ?: JsonArray().also { array ->
                if (jsonObject.hasAnyAuditField()) {
                    array.add(jsonObject)
                }
            }
        }
        else -> JsonArray()
    }

private fun com.google.gson.JsonObject.auditText(
    vararg keys: String
): String? =
    keys
        .asSequence()
        .mapNotNull { key -> get(key) }
        .firstOrNull { !it.isJsonNull }
        ?.let { element ->
            runCatching { element.asString }.getOrNull()
                ?: element.toString()
        }
        ?.takeIf { it.isNotBlank() }

private fun com.google.gson.JsonObject.hasAnyAuditField(): Boolean =
    listOf(
        "action",
        "event",
        "eventName",
        "event_name",
        "operation",
        "activity",
        "createdAt",
        "created_at",
        "timestamp",
        "eventTime",
        "event_time"
    ).any { key -> has(key) }

@Composable
private fun AuditSectionCard(
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.Surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
        ) {
            Text(
                text = title,
                color = AppColors.Text,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                color = AppColors.Muted,
                fontSize = 13.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            content()
        }
    }
}

@Composable
private fun AuditTrailRow(
    entry: AdminAuditTrailEntry
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = AppColors.Surface
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp)
                ) {
                    Text(
                        text = entry.action,
                        color = AppColors.Text,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = entry.actor,
                        color = AppColors.Muted,
                        fontSize = 14.sp
                    )
                }

                AuditStatusPill(
                    text = entry.severity,
                    color = auditSeverityColor(entry.severity)
                )
            }

            AuditDetailBlock("Entity", entry.entity)
            AuditDetailBlock("Time", entry.createdAt)

            Text(
                text = entry.detail,
                color = AppColors.Text,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun AuditDetailBlock(
    label: String,
    value: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = AppColors.Input,
                shape = RoundedCornerShape(10.dp)
            )
            .border(
                width = 1.dp,
                color = AppColors.Outline,
                shape = RoundedCornerShape(10.dp)
            )
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            color = AppColors.Text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = value,
            color = AppColors.Muted,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun AuditStatusPill(
    text: String,
    color: Color
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = color.copy(alpha = 0.16f)
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(
                horizontal = 12.dp,
                vertical = 6.dp
            )
        )
    }
}

@Composable
private fun AuditStatusBanner(
    isLoading: Boolean,
    message: String?,
    onRefreshClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = AppColors.Input
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = AppColors.PrimaryLight
                )
            }

            Text(
                text = if (isLoading) {
                    "Loading system audit trail..."
                } else {
                    message.orEmpty()
                },
                modifier = Modifier.weight(1f),
                color = if (isLoading) {
                    AppColors.Muted
                } else {
                    AppColors.WarningText
                },
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )

            if (!isLoading) {
                TextButton(onClick = onRefreshClick) {
                    Text("Retry")
                }
            }
        }
    }
}

private fun auditSeverityColor(
    severity: String
): Color =
    when (severity.lowercase()) {
        "error", "failed", "failure", "critical" -> AppColors.DangerText
        "warning", "warn" -> AppColors.WarningText
        "success", "completed" -> AppColors.SuccessText
        else -> AppColors.PrimaryLight
    }

@Composable
private fun auditTextFieldColors() =
    OutlinedTextFieldDefaults.colors(
        focusedContainerColor = AppColors.Input,
        unfocusedContainerColor = AppColors.Input,
        focusedBorderColor = AppColors.Primary,
        unfocusedBorderColor = AppColors.Outline,
        focusedTextColor = AppColors.Text,
        unfocusedTextColor = AppColors.Text,
        cursorColor = AppColors.Text
    )
