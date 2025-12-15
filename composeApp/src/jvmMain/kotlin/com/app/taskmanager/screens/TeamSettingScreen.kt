package com.app.taskmanager.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.taskmanager.db.Project
import com.app.taskmanager.db.ProjectMember
import com.app.taskmanager.db.Services
import com.app.taskmanager.db.TokenManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun TeamSettingsScreen(
    team: Project,
    onTeamDeleted: () -> Unit,
    onTeamChangeName: (String) -> Unit,
    onTeamChangeStatus:(String) -> Unit,
) {
    val currentUserId = TokenManager.getUserId()?.toLongOrNull() ?: -1L
    val scope = rememberCoroutineScope()

    // State για τα μέλη που θα φορτώσουμε εσωτερικά
    var members by remember { mutableStateOf<List<ProjectMember>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(team.id) {
        isLoading = true
        try {
            // Όπως ακριβώς το κάνεις και στο TeamMembers.kt
            val loadedMembers = withContext(Dispatchers.IO) {
                Services().getProjectMembers(team.id)
            }
            members = loadedMembers
        } catch (e: Exception) {
            println("Error loading members for settings: ${e.message}")
        } finally {
            isLoading = false
        }
    }

    // Βρίσκουμε τον ρόλο του χρήστη
    val currentUserMember = members.find { it.userId == currentUserId }
    val isOwner = currentUserMember?.role?.equals("owner", ignoreCase = true) == true

    // State για τα Dialogs
    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showLeaveDialog by remember { mutableStateOf(false) }
    var showArchiveDialog by remember { mutableStateOf(false) }
    var showUnArchiveDialog by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    // Κεντρικό Container
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC)),
        contentAlignment = Alignment.TopCenter
    ) {
        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 800.dp)
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(24.dp)
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        tint = Color(0xFF1E293B),
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Settings: ${team.name}",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E293B)
                    )
                }

                Text(
                    text = if (isOwner) "You are the owner here." else "You are just a member.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF64748B),
                    modifier = Modifier.padding(bottom = 32.dp, start = 44.dp)
                )

                // --- SECTION 1: Βασικά ---
                SettingsSectionTitle("General Settings")

                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column {
                        if (isOwner) {

                            SettingsItem(
                                icon = Icons.Default.Edit,
                                title = "Change Team Name",
                                description = "Change Name.",
                                onClick = { showRenameDialog = true }
                            )
                            Divider(color = Color(0xFFF1F5F9))
                            if (team.status == "onProgress"){
                                SettingsItem(
                                    icon = Icons.Default.Archive,
                                    title = "Archived",
                                    description = "Is the project finished?.",
                                    onClick = {
                                        showArchiveDialog = true
                                    }
                                )
                            }else{
                                SettingsItem(
                                    icon = Icons.Default.Unarchive,
                                    title = "Unarchived",
                                    description = "Restore the team.",
                                    onClick = {
                                        showUnArchiveDialog = true
                                    }
                                )

                            }
                        } else {
                            SettingsItem(
                                icon = Icons.Default.Info,
                                title = "Informations",
                                description = "Owner Name: ${members.find { it.role == "owner" }?.userName ?: "-"}",
                                onClick = { }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))



                Spacer(modifier = Modifier.height(32.dp))

                // --- SECTION 3: Danger Zone ---
                SettingsSectionTitle("Dangerous Area", isDestructive = true)

                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
                    shape = RoundedCornerShape(12.dp),
                    border = ButtonDefaults.outlinedButtonBorder.copy(width = 1.dp, brush = androidx.compose.ui.graphics.SolidColor(Color(0xFFFECACA)))
                ) {
                    Column {
                        if (isOwner) {
                            SettingsItem(
                                icon = Icons.Default.DeleteForever,
                                title = "Delete Team",
                                description = "This cannot be undone.",
                                isDestructive = true,
                                onClick = { showDeleteDialog = true }
                            )
                        } else {
                            SettingsItem(
                                icon = Icons.Default.ExitToApp,
                                title = "Leave Team",
                                description = "It was good as it lasted.",
                                isDestructive = true,
                                onClick = { showLeaveDialog = true }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(50.dp))
            }
        }
    }

    // --- DIALOGS ---

    if (showRenameDialog) {
        RenameTeamDialog(
            currentName = team.name,
            onDismiss = { showRenameDialog = false },
            onConfirm = { newName ->
                Services().changeProjectName(currentUserId,team.id,newName)
                onTeamChangeName(newName)
                showRenameDialog = false
            }
        )
    }

    if (showDeleteDialog) {
        ConfirmActionDialog(
            title = "Are you sure;",
            text = "You delete the '${team.name}'. Everything will be deleted.",
            confirmButtonText = "YES, DELETE",
            onDismiss = { showDeleteDialog = false },
            onConfirm = {
                scope.launch {
                    try {
                        val (success, error) = withContext(Dispatchers.IO) {
                            Services().deleteProject(currentUserId, team.id)
                        }

                        showDeleteDialog = false

                        if (success) {
                            // Πηγαίνουμε στο Groups screen
                            onTeamDeleted()
                        } else {
                            println("Delete failed: $error")
                        }

                    } catch (e: Exception) {
                        showDeleteDialog = false
                        println("Exception: ${e.message}")
                    }
                }



            }
        )
    }
    if (showArchiveDialog) {
        AlertDialog(
            onDismissRequest = { showArchiveDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.Archive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = "Archive Team",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to archive the Team",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            try {
                                showArchiveDialog = false

                                withContext(Dispatchers.IO) {
                                    Services().archiveProject(currentUserId, team.id)
                                }

                                onTeamChangeStatus("archived")

                            } catch (e: Exception) {
                                // handle error if needed
                            }
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text("Yes, Archive")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showArchiveDialog = false }
                ) {
                    Text("Cansel")
                }
            }
        )
    }

    if (showUnArchiveDialog) {
        AlertDialog(
            onDismissRequest = { showUnArchiveDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.Archive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = "Unarchived",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to restore the Team; ",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            try {
                                showUnArchiveDialog = false

                                withContext(Dispatchers.IO) {
                                    Services().unarchiveProject(currentUserId, team.id)
                                }
                                onTeamChangeStatus("onProgress")

                            } catch (e: Exception) {
                            }
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text("Yes, Restore")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showUnArchiveDialog = false }
                ) {
                    Text("Άκυρο")
                }
            }
        )
    }
    if (showLeaveDialog) {
        ConfirmActionDialog(
            title = "Leave Team;",
            text = "Are you sure you want to leave the Team; .",
            confirmButtonText = "Leave",
            onDismiss = { showLeaveDialog = false },
            onConfirm = {
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            Services().leaveTeam(currentUserId,team.id)
                        }
                        onTeamDeleted()
                    } catch (e: Exception) {
                        // Handle Error
                    }
                    showLeaveDialog = false
                    // Navigation back logic should be handled by caller usually
                }
            }
        )
    }
}

// --- REUSABLE COMPONENTS ---

@Composable
fun SettingsSectionTitle(title: String, isDestructive: Boolean = false) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = if (isDestructive) Color(0xFFDC2626) else Color(0xFF64748B),
        modifier = Modifier.padding(bottom = 12.dp, start = 8.dp)
    )
}

@Composable
fun SettingsItem(
    icon: ImageVector,
    title: String,
    description: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit,
    trailingContent: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp, horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (isDestructive) Color(0xFFFECACA) else Color(0xFFF1F5F9)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isDestructive) Color(0xFFDC2626) else Color(0xFF475569),
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (isDestructive) Color(0xFFDC2626) else Color(0xFF1E293B)
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = if (isDestructive) Color(0xFFEF4444) else Color(0xFF64748B),
                lineHeight = 16.sp
            )
        }

        if (trailingContent != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailingContent()
        } else {
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = Color(0xFFCBD5E1)
            )
        }
    }
}



@Composable
fun RenameTeamDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember { mutableStateOf(currentName) }

    AlertDialog(
        containerColor = Color.White,
        onDismissRequest = onDismiss,
        title = { Text("Change Name") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("New Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { if (text.isNotBlank()) onConfirm(text) },
                enabled = text.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F172A))
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cansel", color = Color.Gray) }
        }
    )
}

@Composable
fun ConfirmActionDialog(
    title: String,
    text: String,
    confirmButtonText: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        containerColor = Color.White,
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold, color = Color(0xFFDC2626)) },
        text = { Text(text, color = Color(0xFF334155)) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
            ) {
                Text(confirmButtonText, color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = Color.Gray) }
        }
    )
}