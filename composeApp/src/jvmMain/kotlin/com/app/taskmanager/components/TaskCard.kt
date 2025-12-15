package com.app.taskmanager.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.taskmanager.db.PriorityLevel
import com.app.taskmanager.db.Project
import com.app.taskmanager.db.ProjectMember
import com.app.taskmanager.db.Services
import com.app.taskmanager.db.Task
import com.app.taskmanager.db.TaskStatusOption
import com.app.taskmanager.db.TokenManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

private val Slate100 = Color(0xFFF1F5F9)
private val Slate200 = Color(0xFFE2E8F0)
private val Slate400 = Color(0xFF94A3B8)
private val Slate500 = Color(0xFF64748B)
private val Slate600 = Color(0xFF475569)
private val Slate700 = Color(0xFF334155)

private val Blue100 = Color(0xFFDBEAFE)
private val Blue700 = Color(0xFF1D4ED8)

private val Purple100 = Color(0xFFF3E8FF)
private val Purple700 = Color(0xFF7E22CE)

private val Green100 = Color(0xFFDCFCE7)
private val Green600 = Color(0xFF16A34A)
private val Green700 = Color(0xFF15803D)

private val Yellow600 = Color(0xFFCA8A04)
private val Red600 = Color(0xFFDC2626)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskCard(
    task: Task,
    team: Project,
    onClick: () -> Unit,
    onDeleteClick: (Task) -> Unit
) {
    // State για το Dropdown Menu
    var expanded by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var members by remember { mutableStateOf<List<ProjectMember>>(emptyList()) }
    val currentUserId = TokenManager.getUserId()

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
    val currentUserMember = remember(members, currentUserId) {
        members.find { it.userId == currentUserId?.toLong() }
    }
    // Helper για ημερομηνία
    fun formatDate(timestamp: Long?): String {
        if (timestamp == null) return "No date"
        val sdf = SimpleDateFormat("MMM dd", Locale.US)
        return sdf.format(Date(timestamp))
    }

    // Helper για τα αρχικά
    fun getInitials(name: String): String {
        return name
            .split(" ")
            .mapNotNull { it.firstOrNull()?.toString() }
            .take(2)
            .joinToString("")
            .uppercase()
    }

    val priorityColor = when (task.priority) {
        PriorityLevel.low -> Green600
        PriorityLevel.medium -> Yellow600
        PriorityLevel.high -> Red600
    }

    val (statusBg, statusText) = when (task.status) {
        TaskStatusOption.TODO -> Slate100 to Slate700
        TaskStatusOption.IN_PROGRESS -> Blue100 to Blue700
        TaskStatusOption.IN_REVIEW -> Purple100 to Purple700
        TaskStatusOption.DONE -> Green100 to Green700
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = androidx.compose.foundation.BorderStroke(1.dp, Slate200),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // --- HEADER (ID & Menu) ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = "#${task.id}", // Έβαλα και το # για στυλ
                    color = Slate500,
                    fontSize = 12.sp
                )

                // Menu Icon wrapped in Box for Dropdown positioning
                Box {
                    Icon(
                        imageVector = Icons.Default.MoreHoriz,
                        contentDescription = "More options",
                        tint = Slate400,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable { expanded = true } // Άνοιγμα μενού
                    )
                    if( currentUserMember?.role == "owner" || currentUserMember?.role == "admin") {

                    // --- DROPDOWN MENU ---
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        containerColor = Color.White,
                        modifier = Modifier.background(Color.White)
                    ) {

                        HorizontalDivider(thickness = 0.5.dp, color = Slate200)
                // Delete Option
                DropdownMenuItem(
                    text = { Text("Delete", color = Red600, fontWeight = FontWeight.Medium) },
                    onClick = {
                        expanded = false
                        onDeleteClick(task)
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = null,
                            tint = Red600,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                )
            }
                    }
                }
            }

            // --- TITLE ---
            Text(
                text = task.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = Color.Black
            )

            // --- DESCRIPTION ---
            task.description?.takeIf { it.isNotBlank() }?.let { desc ->
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate600,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 14.sp
                )
            }

            // --- LABELS ---
            if (task.labels.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    task.labels.forEach { label ->
                        Surface(
                            color = Slate100,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = label,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                fontSize = 12.sp,
                                color = Color.Black
                            )
                        }
                    }
                }
            }

            // --- FOOTER SECTION ---
            HorizontalDivider(color = Slate100, thickness = 1.dp)

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left side: Priority & Date
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Priority
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Flag,
                            contentDescription = "Priority",
                            tint = priorityColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    // Date
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = "Due Date",
                            tint = Slate600,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = formatDate(task.dueDate?.toLong()),
                            fontSize = 12.sp,
                            color = Slate600
                        )
                    }
                }

                // Right side: Assignee Avatar
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE0E7FF)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = getInitials(task.assignedToName ?: "?"),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF3730A3)
                    )
                }
            }

            // --- STATUS BADGE (Full Width) ---
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = statusBg,
                shape = RoundedCornerShape(16.dp)
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = task.status.label,
                        color = statusText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}