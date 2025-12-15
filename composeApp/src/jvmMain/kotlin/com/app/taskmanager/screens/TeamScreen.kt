package com.app.taskmanager.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.taskmanager.components.CreateTaskModal
import com.app.taskmanager.components.TaskCard
import com.app.taskmanager.components.TaskDetailsDialog
import com.app.taskmanager.db.Project
import com.app.taskmanager.db.TokenManager
import com.app.taskmanager.db.TeamRole
import com.app.taskmanager.db.Services
import com.app.taskmanager.db.Task
import com.app.taskmanager.db.TaskStatusOption
import com.app.taskmanager.db.TokenManager.getUserId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun TeamLayout(
    team: Project,
) {
    var isCreateModalOpen by remember { mutableStateOf(false) }
    var selectedTask by remember { mutableStateOf<Task?>(null) }

    // State για τη διαγραφή
    var taskToDelete by remember { mutableStateOf<Task?>(null) }

    var userId: String? by remember { mutableStateOf("") }
    userId = getUserId()

    val currentUsername = remember { TokenManager.getUsername() ?: "Unknown User" }

    val currentUserRole = team.roleEnum   // owner, admin, member
    val isLoadingTasks = remember { mutableStateOf(true) }
    val tasksError = remember { mutableStateOf<String?>(null) }
    val tasks = remember { mutableStateListOf<Task>() }
    val scope = rememberCoroutineScope()

    // --- TASK STATE ---
    LaunchedEffect(team.id) {
        isLoadingTasks.value = true
        tasksError.value = null

        try {
            val loadedTasks = withContext(Dispatchers.IO) {
                Services().getProjectTasks(team.id)
            }
            tasks.clear()
            tasks.addAll(loadedTasks)
        } catch (e: Exception) {
            tasksError.value = "Failed to load tasks: ${e.message}"
            e.printStackTrace()
        } finally {
            isLoadingTasks.value = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .padding(32.dp)
    ) {

        // --- HEADER ---
        TeamHeader(
            teamName = team.name,
            totalTasks = tasks.size,
            teamStatus = team.status,
            username = currentUsername,
            userRole = currentUserRole,
            onCreateClick = { isCreateModalOpen = true }
        )

        Spacer(modifier = Modifier.height(32.dp))

        // --- KANBAN COLUMNS ---
        if (isLoadingTasks.value) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (tasksError.value != null) {
            Text(text = tasksError.value ?: "Error", color = Color.Red, fontSize = 18.sp)
        } else {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                TaskStatusOption.entries.forEach { status ->
                    val statusTasks = tasks.filter { it.status == status }

                    KanbanColumn(
                        modifier = Modifier.weight(1f),
                        status = status,
                        tasks = statusTasks,
                        onTaskClick = { task -> selectedTask = task },
                        onDeleteClick = { task ->
                            // Ανοίγουμε το Dialog επιβεβαίωσης
                            taskToDelete = task
                        },
                        team = team,
                    )
                }
            }
        }
    }

    // --- CREATE TASK MODAL ---
    if (isCreateModalOpen) {
        CreateTaskModal(
            teamid = team.id,
            onDismiss = { isCreateModalOpen = false },
            onCreateTask = { title, desc, priority, status, assigneeId, date, labels ->
                scope.launch {
                    try {
                        isCreateModalOpen = false

                        val newTask = withContext(Dispatchers.IO) {
                            Services().createTask(
                                projectId = team.id,
                                title = title,
                                description = desc,
                                status = status,
                                priority = priority,
                                createdById = userId?.toLong() ?: 0L,
                                assignedToId = assigneeId,
                                dueDate = date,
                                label = labels.joinToString(",")
                            )
                        }

                        tasks.add(newTask)

                    } catch (e: Exception) {
                    }
                }
            }

        )
    }

    // --- TASK DETAILS MODAL ---
    if (selectedTask != null) {
        TaskDetailsDialog(
            task = selectedTask!!,
            userRole = currentUserRole,
            currentUserId = userId?.toInt() ?: 0,
            onDismiss = { selectedTask = null },
            onUpdateStatus = { taskId, newStatus ->
                scope.launch {
                    try {
                        val updatedTask = withContext(Dispatchers.IO) {
                            Services().updateTaskStatus(
                                taskId = taskId.toLong(),
                                newStatus = newStatus,
                                updatedById = userId?.toLong() ?: 0L
                            )
                        }
                        withContext(Dispatchers.Main) {
                            val idx = tasks.indexOfFirst { it.id == taskId.toLong() }
                            if (idx != -1) {
                                tasks[idx] = updatedTask
                                selectedTask = updatedTask
                            }
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                        tasksError.value = "Failed to update task: ${e.message}"
                    }
                }
            }
        )
    }

    // --- DELETE CONFIRMATION DIALOG ---
    val task = taskToDelete
    if (task != null) {
        AlertDialog(
            onDismissRequest = { taskToDelete = null },
            title = { Text("Delete Task") },
            text = { Text("Are you sure you want to delete '${task.title}'? This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        Services().deleteTask(task.id, userId?.toLong() ?: 0)
                        tasks.remove(task)
                        taskToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { taskToDelete = null }) {
                    Text("Cancel")
                }
            },
            containerColor = Color.White
        )
    }

}


@Composable
fun TeamHeader(
    teamName: String,
    totalTasks: Int,
    teamStatus: String,
    username: String,
    userRole: TeamRole,
    onCreateClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(horizontalAlignment = Alignment.Start) {
            Text(
                text = teamName,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A)
            )
            Text(
                text = "$totalTasks total tasks",
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFF475569)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            if ((userRole == TeamRole.ADMIN || userRole == TeamRole.OWNER) && teamStatus == "onProgress") {
                Button(
                    onClick = onCreateClick,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6200EE)),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Create",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Create Task")
                }

                Box(
                    modifier = Modifier
                        .height(32.dp)
                        .width(1.dp)
                        .background(Color(0xFFE2E8F0))
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { }
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = username,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    Text(
                        text = userRole.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF64748B)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Box(
                    modifier = Modifier.size(42.dp).clip(CircleShape).background(Color(0xFFE0E7FF)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Person, null, tint = Color(0xFF4F46E5))
                }
            }
        }
    }
}

@Composable
fun KanbanColumn(
    modifier: Modifier = Modifier,
    status: TaskStatusOption,
    tasks: List<Task>,
    onTaskClick: (Task) -> Unit,
    onDeleteClick: (Task) -> Unit,
    team: Project,
) {
    val statusColor = when (status) {
        TaskStatusOption.TODO -> Color(0xFF64748B)
        TaskStatusOption.IN_PROGRESS -> Color(0xFF1D4ED8)
        TaskStatusOption.IN_REVIEW -> Color(0xFF7E22CE)
        TaskStatusOption.DONE -> Color(0xFF15803D)
    }

    val badgeBgColor = when (status) {
        TaskStatusOption.TODO -> Color(0xFFF1F5F9)
        TaskStatusOption.IN_PROGRESS -> Color(0xFFDBEAFE)
        TaskStatusOption.IN_REVIEW -> Color(0xFFF3E8FF)
        TaskStatusOption.DONE -> Color(0xFFDCFCE7)
    }

    Column(modifier = modifier.fillMaxHeight()) {
        // Column Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
                .border(width = 0.dp, color = Color.Transparent, shape = RectangleShape),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = status.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = statusColor
                )
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(statusColor.copy(alpha = 0.4f))
                )
            }

            Surface(color = badgeBgColor, shape = CircleShape) {
                Text(
                    text = tasks.size.toString(),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    color = statusColor,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }

        // Task List
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            items(tasks) { task ->
                TaskCard(
                    task = task,
                    team = team,
                    onClick = { onTaskClick(task) },
                    onDeleteClick = { onDeleteClick(task) }
                )
            }

            if (tasks.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No tasks",
                            color = Color(0xFF94A3B8),
                            fontStyle = FontStyle.Italic
                        )
                    }
                }
            }
        }
    }
}