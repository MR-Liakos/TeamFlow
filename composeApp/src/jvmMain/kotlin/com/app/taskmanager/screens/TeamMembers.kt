package com.app.taskmanager.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.app.taskmanager.db.Project
import com.app.taskmanager.db.ProjectMember
import com.app.taskmanager.db.Services
import com.app.taskmanager.db.TokenManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.semantics.Role

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamMembers(
    team: Project,
) {
    var showInviteDialog by remember { mutableStateOf(false) }

    // State για το Change Role Dialog
    var showRoleDialog by remember { mutableStateOf(false) }
    var memberToEdit by remember { mutableStateOf<ProjectMember?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val currentUserId = TokenManager.getUserId()
    val scope = rememberCoroutineScope()

    // --- SNACKBAR ANTI-SPAM LOGIC ---
    var snackbarJob by remember { mutableStateOf<Job?>(null) }

    fun showSnack(message: String) {
        snackbarJob?.cancel() // Ακύρωση του προηγούμενου αν τρέχει
        snackbarJob = scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss() // Κλείσιμο του τρέχοντος UI
            snackbarHostState.showSnackbar(message, duration = SnackbarDuration.Short)
        }
    }
    // --------------------------------

    var members by remember { mutableStateOf<List<ProjectMember>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    // 🔥 ΔΙΟΡΘΩΣΗ: Υπολογισμός canInvite με σωστό τρόπο
    val currentUserMember = remember(members, currentUserId) {
        members.find { it.userId == currentUserId?.toLong() }
    }

    val isOwner = remember(currentUserMember) {
        currentUserMember?.role?.equals("owner", ignoreCase = true) == true
    }

    val isAdmin = remember(currentUserMember) {
        currentUserMember?.role?.equals("admin", ignoreCase = true) == true
    }

    val canInvite = isOwner || isAdmin

    // Φόρτωση μελών
    LaunchedEffect(team.id) {
        isLoading = true
        try {
            val loadedMembers = withContext(Dispatchers.IO) {
                Services().getProjectMembers(team.id)
            }
            members = loadedMembers
        } catch (e: Exception) {
            showSnack("Failed to load members: ${e.message}")
        } finally {
            isLoading = false
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = team.name, fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFF8F9FA),
                    scrolledContainerColor = Color.White
                )
            )
        },
        floatingActionButton = {
            if (canInvite) {
                ExtendedFloatingActionButton(
                    onClick = { showInviteDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    elevation = FloatingActionButtonDefaults.elevation(4.dp)
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Invite Member")
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF8F9FA))
        ) {
            if (isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (members.isEmpty()) {
                EmptyMembersState()
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    item {
                        MembersStats(
                            totalMembers = members.size,
                            ownerCount = members.count { it.role.equals("owner", ignoreCase = true) },
                            adminCount = members.count { it.role.equals("admin", ignoreCase = true) }
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            text = "All Members",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                        )
                    }

                    items(members.sortedByDescending { it.role == "owner" }, key = { it.memberId }) { member ->
                        MemberCard(
                            member = member,
                            isCurrentUser = member.userId == currentUserId?.toLong(),
                            viewerIsOwner = isOwner,
                            viewerIsAdmin = isAdmin,
                            onKick = {
                                scope.launch {
                                    try {
                                        // Call backend asynchronously
                                        withContext(Dispatchers.IO) {
                                            Services().kickMember(
                                                currentUserId?.toLong() ?: 0,
                                                member.userId,
                                                team.id
                                            )
                                        }

                                        //  Remove from local list to update UI immediately
                                        members = members.filter { it.userId != member.userId }

                                        showSnack("Kicked ${member.userName}")

                                    } catch (e: Exception) {
                                        showSnack("Error: ${e.message}")
                                    }
                                }
                            },
                            onChangeRole = {
                                memberToEdit = member
                                showRoleDialog = true
                            }
                        )

                    }
                }
            }
        }

        // --- DIALOGS ---

        if (showInviteDialog) {
            InviteDialog(
                projectName = team.name,
                onDismiss = { showInviteDialog = false },
                onSendInvite = { email ->
                    scope.launch {
                        try {
                            val result = withContext(Dispatchers.IO) {
                                Services().createInvitation(
                                    projectId = team.id,
                                    email = email,
                                    invitedBy = currentUserId?.toLong() ?: 0
                                )
                            }

                            if (result.invitationId != null) {
                                showSnack("Invitation sent to $email")
                                showInviteDialog = false
                            } else {
                                showSnack(result.message)
                            }

                        } catch (e: Exception) {
                            showSnack("Error: ${e.message}")
                        }
                    }
                }
            )
        }


        // Change Role Dialog
        if (showRoleDialog && memberToEdit != null) {
            ChangeRoleDialog(
                currentRole = memberToEdit!!.role,
                userName = memberToEdit!!.userName,
                onDismiss = {
                    showRoleDialog = false
                    memberToEdit = null
                },
                onRoleSelected = { newRole ->
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) {
                                Services().changeMemberRole(
                                    currentUserId?.toLong() ?: 0,
                                    memberToEdit!!.userId,
                                    team.id,
                                    newRole
                                )
                            }

                            // 🔥 Ενημέρωση τοπικής λίστας για άμεσο UI refresh
                            members = members.map {
                                if (it.userId == memberToEdit!!.userId) it.copy(role = newRole)
                                else it
                            }

                            showSnack("Updated ${memberToEdit!!.userName} to $newRole")

                        } catch (e: Exception) {
                            showSnack("Error: ${e.message}")
                        } finally {
                            showRoleDialog = false
                            memberToEdit = null
                        }
                    }
                }
            )
        }

    }
}




@Composable
fun ChangeRoleDialog(
    currentRole: String,
    userName: String,
    onDismiss: () -> Unit,
    onRoleSelected: (String) -> Unit
) {
    // Οι διαθέσιμοι ρόλοι (εξαιρούμε τον OWNER γιατί μεταφορά ιδιοκτησίας είναι άλλη διαδικασία συνήθως)
    val availableRoles = listOf("admin", "member", "reviewer")

    // Εξαιρούμε τον ρόλο που έχει ήδη ο χρήστης
    val options = availableRoles.filter { !it.equals(currentRole, ignoreCase = true) }

    var selectedOption by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Change Role", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text("Select a new role for $userName:", style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
                Spacer(Modifier.height(16.dp))

                if (options.isEmpty()) {
                    Text("No other roles available.", fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
                }

                // Λίστα επιλογών (Radio Buttons style)
                options.forEach { role ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = (selectedOption == role),
                                onClick = { selectedOption = role },
                                role = Role.RadioButton
                            )
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = (selectedOption == role),
                            onClick = null // null γιατί το χειρίζεται το Row
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = role.uppercase(),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            // Μικρή περιγραφή για να ξέρει ο χρήστης τι κάνει
                            Text(
                                text = getRoleDescription(role),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.Gray
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onRoleSelected(selectedOption) },
                enabled = selectedOption.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Update Role")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        containerColor = Color.White,
        shape = RoundedCornerShape(16.dp)
    )
}
fun getRoleDescription(role: String): String {
    return when(role.lowercase()) {
        "admin" -> "Can manage members, tasks, and settings."
        "member" -> "Can create and complete tasks."
        "reviewer" -> "Can review tasks but cannot create new ones."
        "viewer" -> "Read-only access to the project."
        else -> ""
    }
}
@Composable
fun MembersStats(
    totalMembers: Int,
    ownerCount: Int,
    adminCount: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StatCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.Group,
            label = "Total",
            value = totalMembers.toString(),
            color = Color(0xFF2196F3)
        )
        StatCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.Star,
            label = "Owners",
            value = ownerCount.toString(),
            color = Color(0xFFE91E63)
        )
        StatCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.Security,
            label = "Admins",
            value = adminCount.toString(),
            color = Color(0xFF9C27B0)
        )
    }
}

@Composable
fun StatCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    value: String,
    color: Color
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp), // Flat design
        border = null, // Απλότητα
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray
            )
        }
    }
}

@Composable
fun MemberCard(
    member: ProjectMember,
    isCurrentUser: Boolean,
    viewerIsOwner: Boolean,
    viewerIsAdmin: Boolean,
    onKick: () -> Unit,
    onChangeRole: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    // Logic: Ποιος μπορεί να πειράξει ποιον
    val canEdit = when {
        isCurrentUser -> false // Δεν μπορείς να kickάρεις τον εαυτό σου από εδώ συνήθως
        viewerIsOwner -> true // Ο Owner πειράζει όλους
        viewerIsAdmin && member.role != "owner" && member.role != "admin" -> true // Admin πειράζει members/viewers
        else -> false
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar με Gradient Border αν είναι Owner
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(
                        if (member.role == "owner")
                            Brush.linearGradient(listOf(Color(0xFFE91E63), Color(0xFFFF9800)))
                        else
                            androidx.compose.ui.graphics.SolidColor(Color(0xFFF0F0F0))
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (member.role != "owner") {
                    Text(
                        text = member.userName.take(1).uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.Gray,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = "Owner",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(Modifier.width(16.dp))

            // Details
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isCurrentUser) "${member.userName} (You)" else member.userName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isCurrentUser) MaterialTheme.colorScheme.primary else Color.Black
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = member.userEmail,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
                Spacer(Modifier.height(4.dp))
                // Role Badge (Small)
                RoleBadge(role = member.role)
            }

            // Menu Button (The "Kebab" Menu)
            if (canEdit) {
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            Icons.Default.MoreVert,
                            contentDescription = "Options",
                            tint = Color.Gray
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        containerColor = Color.White,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Change Role") },
                            onClick = {

                                showMenu = false
                                onChangeRole()
                            },
                            leadingIcon = {
                                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(20.dp))
                            }
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Remove Member", color = Color.Red) },
                            onClick = {

                                showMenu = false
                                onKick()
                            },
                            leadingIcon = {
                                Icon(Icons.Outlined.Delete, contentDescription = null, tint = Color.Red, modifier = Modifier.size(20.dp))
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RoleBadge(role: String) {
    val (bgColor, textColor) = when (role.lowercase()) {
        "owner" -> Color(0xFFFCE4EC) to Color(0xFFC2185B)
        "admin" -> Color(0xFFF3E5F5) to Color(0xFF7B1FA2)
        "reviewer" -> Color(0xFFFFF3E0) to Color(0xFFE65100)
        else -> Color(0xFFE3F2FD) to Color(0xFF1976D2) // Member/Viewer
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = role.uppercase(),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = textColor,
            fontSize = 10.sp
        )
    }
}


@Composable
fun EmptyMembersState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 60.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            modifier = Modifier.size(120.dp),
            shape = CircleShape,
            color = Color(0xFFF0F0F0)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Outlined.Group,
                    contentDescription = null,
                    modifier = Modifier.size(60.dp),
                    tint = Color.Gray.copy(alpha = 0.4f)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "No team members yet",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Color.Gray
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Invite your first team member to get started.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.LightGray,
            textAlign = TextAlign.Center
        )
    }
}



@Composable
fun InviteDialog(
    projectName: String,
    onDismiss: () -> Unit,
    onSendInvite: (String) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var isEmailValid by remember { mutableStateOf(true) }
    var isSending by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
            ) {
                // Header
                Text(
                    text = "Invite Team Member",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1A1A1A)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Invite someone to join $projectName",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Email Input
                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        isEmailValid = true // Reset validation on change
                    },
                    label = { Text("Email Address") },
                    placeholder = { Text("colleague@example.com") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = !isEmailValid,
                    supportingText = {
                        if (!isEmailValid) {
                            Text(
                                text = "Please enter a valid email address",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color.LightGray
                    )
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Cancel Button
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        enabled = !isSending
                    ) {
                        Text("Cancel")
                    }

                    // Send Button
                    Button(
                        onClick = {
                            if (email.isBlank() || !isValidEmail(email)) {
                                isEmailValid = false
                            } else {
                                isSending = true
                                onSendInvite(email)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        enabled = !isSending,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        if (isSending) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                Icons.Default.Send,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Send Invite")
                        }
                    }
                }
            }
        }
    }
}

fun isValidEmail(email: String): Boolean {
    val emailRegex = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$".toRegex()
    return email.matches(emailRegex)
}