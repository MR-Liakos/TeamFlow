package com.app.taskmanager.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Group
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.taskmanager.components.CreateTeamDialog
import com.app.taskmanager.components.EmptyStateView
import com.app.taskmanager.db.AppState
import com.app.taskmanager.db.Project
import com.app.taskmanager.db.Services
import com.app.taskmanager.db.TokenManager.getUsername
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun parseColorFromString(colorString: String): Color {
    return try {
        // Αν είναι hex format (0xFF9500 ή #FF9500)
        if (colorString.startsWith("0x") || colorString.startsWith("#")) {
            val hex = colorString.removePrefix("0x").removePrefix("#")
            Color(hex.toLong(16))
        }
        // Αν είναι Color(...) format
        else if (colorString.startsWith("Color(")) {
            // Extract τα RGBA values
            val values = colorString
                .removePrefix("Color(")
                .substringBefore(")")
                .split(",")
                .mapNotNull { it.trim().toFloatOrNull() }

            if (values.size >= 4) {
                Color(
                    red = values[0],
                    green = values[1],
                    blue = values[2],
                    alpha = values[3]
                )
            } else {
                Color.Red
            }
        } else {
            Color.Gray
        }
    } catch (e: Exception) {
        println("Failed to parse color: $colorString")
        e.printStackTrace()
        Color.Gray
    }
}


@Composable
fun GroupsScreen(
    appState: AppState,
    onTeamClick: (Project) -> Unit,
    userId: String?
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    appState.currentUsername = getUsername() ?: "Null"

    // State για τα projects
    var projects by remember { mutableStateOf<List<Project>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    // 🔧 FIX 1: Δημιούργησε coroutineScope και services
    val coroutineScope = rememberCoroutineScope()
    val services = remember { Services() }

    // 🔧 FIX 2: Function για να φορτώνεις projects
    fun loadProjects() {
        userId?.let { id ->
            coroutineScope.launch {
                isLoading = true
                error = null
                try {
                    val result = withContext(Dispatchers.IO) {
                        services.getUserProjects(id.toLong())
                    }
                    projects = result
                } catch (e: Exception) {
                    error = e.message
                } finally {
                    isLoading = false
                }
            }
        }
    }


    // Φόρτωσε τα projects κατά την εκκίνηση
    LaunchedEffect(userId) {
        loadProjects()
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Welcome, ${appState.currentUsername}!",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            if (!projects.isEmpty()) {
                Button(
                    onClick = { showCreateDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = primaryColor)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Create Team",
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Create Team")
                }
            }
        }
        Spacer(Modifier.height(12.dp))



        // 🔧 FIX 3: Πρόσθεσε loading/error states στο UI
        Box(modifier = Modifier.weight(1f)) {
            when {
                // Περίπτωση 1: Φορτώνει και δεν έχουμε δεδομένα -> Spinner
                isLoading && projects.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                // Περίπτωση 2: Έγινε λάθος και δεν έχουμε δεδομένα -> Error UI
                error != null && projects.isEmpty() -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Error: $error",
                            color = Color.Red,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { loadProjects() }) {
                            Text("Retry")
                        }
                    }
                }
                // Περίπτωση 3: Δεν φορτώνει πια, και η λίστα είναι άδεια -> Empty State
                projects.isEmpty() -> {
                    EmptyStateView(
                        onCreateClick = { showCreateDialog = true }
                    )
                }
                // Περίπτωση 4: Έχουμε δεδομένα -> Grid
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(projects) { team ->
                            GroupCard(
                                team = team,
                                onClick = { onTeamClick(team) },
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }

    if (showCreateDialog) {
        CreateTeamDialog(
            onDismiss = { showCreateDialog = false },
            onCreateTeam = { teamName, description, color ->
                userId?.let { id ->
                    coroutineScope.launch {
                        isLoading = true
                        try {
                            services.createProject(
                                userId = id.toLong(),
                                name = teamName,
                                description = description,
                                color = color.toString(),
                                status = "onProgress"
                            )

                            loadProjects()
                        } catch (e: Exception) {
                            error = "Failed to create project: ${e.message}"
                        } finally {
                            isLoading = false
                        }
                    }
                }
                showCreateDialog = false
            }
        )
    }
}
@Composable
fun GroupCard(team: Project, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .defaultMinSize(minHeight = 220.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // ΠΡΩΤΟ CHILD: Icon + Title + Description
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // 1. Εικονίδιο + Τίτλος
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(parseColorFromString(team.color), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Group,
                            contentDescription = "Team Icon",
                            tint = Color.White
                        )
                    }
                    Spacer(Modifier.width(16.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // 🔥 Status Badge πάνω από το όνομα
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .background(
                                    color = when (team.status?.lowercase()) {
                                        "onprogress", "in progress" -> Color(0xFF4CAF50).copy(alpha = 0.1f)
                                        "archived" -> Color(0xFFF44336).copy(alpha = 0.1f)
                                        else -> Color.Gray.copy(alpha = 0.1f)
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(
                                        color = when (team.status?.lowercase()) {
                                            "onprogress", "in progress" -> Color(0xFF4CAF50)
                                            "archived" -> Color(0xFFF44336)
                                            else -> Color.Gray
                                        },
                                        shape = CircleShape
                                    )
                            )

                            Text(
                                text = when (team.status?.lowercase()) {
                                    "onprogress", "in progress" -> "Active"
                                    "archived" -> "Archived"
                                    else -> team.status ?: "Unknown"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp,
                                color = when (team.status?.lowercase()) {
                                    "onprogress", "in progress" -> Color(0xFF4CAF50)
                                    "archived" -> Color(0xFFF44336)
                                    else -> Color.Gray
                                }
                            )
                        }

                        // Το όνομα
                        Text(
                            text = team.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // 2. Η Πληροφορία
                team.description?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }

            // ΔΕΥΤΕΡΟ CHILD: Γραμμή και Stats (Τέρμα Κάτω)
            Column {
                HorizontalDivider(modifier = Modifier.padding(bottom = 12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatItem(
                        icon = Icons.Default.Group,
                        count = team.member_count,
                        text = "members"
                    )
                    StatItem(
                        icon = Icons.Default.CheckCircleOutline,
                        count = team.task_count,
                        text = "tasks"
                    )
                }
            }
        }
    }
}

@Composable
private fun StatItem(icon: ImageVector, count: Int, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = text,
            modifier = Modifier.size(16.dp),
            tint = Color.Gray
        )
        Text(
            text = "$count $text",
            style = MaterialTheme.typography.bodySmall,
            color = Color.Gray
        )
    }
}