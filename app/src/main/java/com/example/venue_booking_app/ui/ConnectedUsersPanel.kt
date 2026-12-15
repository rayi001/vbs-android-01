package com.example.venue_booking_app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.venue_booking_app.RetrofitClient
import com.example.venue_booking_app.UserRoleRequest
import com.example.venue_booking_app.UserStatusRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

fun adminRoleId(role: String): Int = when (role) {
    "Administrator" -> 1
    "Lecturer" -> 2
    else -> throw IllegalArgumentException("Unsupported role: $role")
}

val AdminUserAccount.isEnabledForAccess: Boolean
    get() = isActive && isEmailVerified

@Composable
fun ConnectedUsersPanel(token: String, onUsersLoaded: (List<AdminUserAccount>) -> Unit) {
    val scope = rememberCoroutineScope()
    val onLoaded by rememberUpdatedState(onUsersLoaded)
    var users by remember(token) { mutableStateOf(emptyList<AdminUserAccount>()) }
    var availableRoles by remember(token) { mutableStateOf(emptyMap<String, Int>()) }
    var loading by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var message by remember(token) { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All") }
    var selected by remember { mutableStateOf<AdminUserAccount?>(null) }
    var action by remember { mutableStateOf("") }
    var newRole by remember { mutableStateOf("") }
    var dialogError by remember { mutableStateOf<String?>(null) }
    val authorization = "Bearer ${token.removePrefix("Bearer ").trim()}"

    suspend fun refresh() {
        loading = true
        message = null
        try {
            check(token.isNotBlank()) { "Sign in again to load user accounts." }
            val response = RetrofitClient.api.getAdminUsers(authorization)
            check(response.isSuccessful) { adminApiError(response) }
            users = parseAdminUsers(checkNotNull(response.body()) { "Empty user response from server." })
            onLoaded(users)
            val roles = RetrofitClient.api.getAdminResource("api/role", authorization)
            roles.requireSuccess()
            availableRoles = roles.body()?.asJsonArray?.associate { element ->
                val role = element.asJsonObject
                role.field("name") to role.get("id").asInt
            }.orEmpty()
        } catch (e: CancellationException) { throw e
        } catch (e: Exception) { message = e.message ?: "Unable to load user accounts." }
        finally { loading = false }
    }
    fun open(user: AdminUserAccount, label: String, role: String = "") {
        selected = user
        action = label
        newRole = role
        dialogError = null
    }
    LaunchedEffect(token) { refresh() }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("User Accounts & Role Management", style = MaterialTheme.typography.titleLarge)
        Text("${users.size} accounts | ${users.count { it.isEnabledForAccess }} active", color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(query, { query = it }, label = { Text("Search name or email") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            var expanded by remember { mutableStateOf(false) }
            Box {
                OutlinedButton(onClick = { expanded = true }) { Text("Status: $filter") }
                DropdownMenu(expanded, { expanded = false }) {
                    listOf("All", "Active", "Disabled", "Unverified").forEach { value ->
                        DropdownMenuItem(text = { Text(value) }, onClick = { filter = value; expanded = false })
                    }
                }
            }
            OutlinedButton(enabled = !loading && !saving, onClick = { scope.launch { refresh() } }) { Text("Refresh") }
        }
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        val visible = users.filter {
            (it.name.contains(query.trim(), true) || it.email.contains(query.trim(), true)) && when (filter) {
                "Active" -> it.isEnabledForAccess
                "Disabled" -> !it.isEnabledForAccess
                "Unverified" -> !it.isEmailVerified
                else -> true
            }
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (visible.isEmpty() && !loading) item { Text(if (message == null) "No matching user accounts." else "Use Refresh to try again.") }
            items(visible, key = { it.id }) { user ->
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(user.name, style = MaterialTheme.typography.titleMedium)
                        Text(user.email, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AdminBadge(if (user.isEnabledForAccess) "Active" else "Disabled", if (user.isEnabledForAccess) AdminSuccess else AdminDanger)
                            AdminBadge(if (user.isEmailVerified) "Verified" else "Unverified", if (user.isEmailVerified) AdminSuccess else AdminWarning)
                        }
                        var rolesExpanded by remember { mutableStateOf(false) }
                        Box {
                            OutlinedButton(enabled = !saving && !loading, onClick = { rolesExpanded = true }, modifier = Modifier.fillMaxWidth()) { Text("Role: ${user.role}") }
                            DropdownMenu(rolesExpanded, { rolesExpanded = false }) {
                                availableRoles.keys.forEach { role ->
                                    DropdownMenuItem(text = { Text(role) }, onClick = {
                                        rolesExpanded = false
                                        if (role != user.role) open(user, "Change role", role)
                                    })
                                }
                            }
                        }
                        if (!user.isEmailVerified) {
                            Text("Disabled until email is verified.", color = AdminWarning)
                            Button(enabled = !saving && !loading, onClick = { open(user, "Verify Email") }, modifier = Modifier.fillMaxWidth()) { Text("Verify Email") }
                        }
                        OutlinedButton(enabled = !saving && !loading && user.isEmailVerified, onClick = { open(user, if (user.isActive) "Disable" else "Enable") },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = if (user.isActive) AdminDanger else AdminSuccess), modifier = Modifier.fillMaxWidth()) {
                            Text(if (!user.isEmailVerified) "Enable (verification required)" else if (user.isActive) "Disable" else "Enable")
                        }
                        Button(enabled = !saving && !loading, onClick = { open(user, "Delete") }, colors = ButtonDefaults.buttonColors(containerColor = AdminDanger), modifier = Modifier.fillMaxWidth()) { Text("Delete") }
                    }
                }
            }
        }
    }
    selected?.let { user ->
        AlertDialog(onDismissRequest = { if (!saving) selected = null },
            title = { Text(if (action == "Change role") "Change role to $newRole?" else "$action user account?") },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${user.name}\n${user.email}")
                if (action == "Delete") Text("This permanently deletes the account and cannot be undone.")
                if (action == "Verify Email") Text("Mark this email address as verified as an administrator.")
                dialogError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (saving) LinearProgressIndicator(Modifier.fillMaxWidth())
            } },
            dismissButton = { TextButton(enabled = !saving, onClick = { selected = null }) { Text("Back") } },
            confirmButton = { TextButton(enabled = !saving, onClick = {
                saving = true
                dialogError = null
                scope.launch {
                    try {
                        val response = when (action) {
                            "Change role" -> RetrofitClient.api.setUserRole(user.id, authorization, UserRoleRequest(availableRoles[newRole] ?: error("Refresh the role list before retrying.")))
                            "Disable", "Enable" -> {
                                check(user.isEmailVerified) { "Verify the user's email before enabling the account." }
                                RetrofitClient.api.setUserStatus(user.id, authorization, UserStatusRequest(!user.isActive))
                            }
                            "Verify Email" -> RetrofitClient.api.verifyAdminUserEmail(user.id, authorization)
                            "Delete" -> RetrofitClient.api.deleteAdminUser(user.id, authorization)
                            else -> error("Unknown user action.")
                        }
                        check(response.isSuccessful) { adminApiError(response) }
                        selected = null
                        refresh()
                        if (message != null) message = "Change saved. Refresh failed: $message"
                    } catch (e: CancellationException) { throw e
                    } catch (e: Exception) { dialogError = e.message ?: "Unable to update account." }
                    finally { saving = false }
                }
            }, colors = ButtonDefaults.textButtonColors(contentColor = if (action in listOf("Delete", "Disable")) AdminDanger else MaterialTheme.colorScheme.primary)) { Text(if (saving) "Saving..." else action) } }
        )
    }
}
