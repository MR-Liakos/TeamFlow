package com.app.taskmanager.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.app.taskmanager.db.TeamRole
import java.text.SimpleDateFormat
import java.util.*
import com.app.taskmanager.db.TaskStatusOption
import com.app.taskmanager.db.PriorityLevel
import com.app.taskmanager.db.Task


// Χρώματα
private val Slate200 = Color(0xFFE2E8F0)
private val Slate500 = Color(0xFF64748B)
private val Slate700 = Color(0xFF334155)
private val PrimaryColor = Color(0xFF6200EE) // Παράδειγμα Primary

@Composable
fun TaskDetailsDialog(
    task: Task,
    userRole: TeamRole,
    currentUserId: Int,
    onDismiss: () -> Unit,
    onUpdateStatus: (String, TaskStatusOption) -> Unit
) {

    fun canMoveToStatus(targetStatus: TaskStatusOption): Boolean {
        val isMyTask = task.assignedTo?.toInt() == currentUserId

        return when (userRole) {

            TeamRole.OWNER -> true
            // Owner = full access

            TeamRole.ADMIN -> true
            // Admin = full access

            TeamRole.MEMBER -> {
                // Member: μπορεί να αλλάξει ΜΟΝΟ δικά του tasks
                if (!isMyTask) return false
                targetStatus != TaskStatusOption.DONE
            }

            TeamRole.REVIEWER -> {
                // Reviewer:
                // - μπορεί να αλλάξει δικά του tasks (όχι σε DONE)
                // - μπορεί να κάνει approve tasks άλλων ΜΟΝΟ από IN_REVIEW → DONE
                if (isMyTask) {
                    targetStatus != TaskStatusOption.DONE
                } else {
                    task.status == TaskStatusOption.IN_REVIEW &&
                            targetStatus == TaskStatusOption.DONE
                }
            }
        }

    }

    // --- HELPERS ---
    fun formatDate(timestamp: Long?): String {
        if (timestamp == null) return "No date"
        val sdf = SimpleDateFormat("EEEE, MMMM dd, yyyy", Locale.US)
        return sdf.format(Date(timestamp))
    }

    fun getInitials(name: String): String {
        return name.split(" ").mapNotNull { it.firstOrNull()?.toString() }.take(2).joinToString("").uppercase()
    }

    // Status Logic
    val statusFlow = TaskStatusOption.values()
    val currentIndex = statusFlow.indexOf(task.status)
    val nextStatus = statusFlow.getOrNull(currentIndex + 1)
    val previousStatus = statusFlow.getOrNull(currentIndex - 1)

    // Priority Colors Helper
    val (priorityBg, priorityColor) = when (task.priority) {
        PriorityLevel.low -> Color(0xFFF0FDF4) to Color(0xFF16A34A) // Green
        PriorityLevel.medium -> Color(0xFFFEFCE8) to Color(0xFFCA8A04) // Yellow
        PriorityLevel.high -> Color(0xFFFEF2F2) to Color(0xFFDC2626) // Red
    }

    // Status Colors Helper
    fun getStatusColor(status: TaskStatusOption): Color {
        return when (status) {
            TaskStatusOption.TODO -> Color(0xFF64748B)
            TaskStatusOption.IN_PROGRESS -> Color(0xFF3B82F6)
            TaskStatusOption.IN_REVIEW -> Color(0xFFA855F7)
            TaskStatusOption.DONE -> Color(0xFF22C55E)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .width(700.dp) // Max-w-3xl equivalent
                .padding(16.dp)
                .wrapContentHeight()
                .heightIn(max = 800.dp),
            shape = RoundedCornerShape(12.dp),
            color = Color.White
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // --- HEADER ---
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = task.id.toString(),
                        color = Slate500,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                    Surface(
                        color = priorityBg,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Flag,
                                contentDescription = null,
                                tint = priorityColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${task.priority.label} Priority",
                                color = priorityColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = task.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )

                Spacer(Modifier.height(24.dp))

                // --- STATUS PROGRESS SECTION ---
                Surface(
                    color = Color(0xFFF8FAFC),
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Slate200),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        // Current Status Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Current Status", color = Slate700, fontWeight = FontWeight.SemiBold)
                            Surface(
                                color = getStatusColor(task.status),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text(
                                    text = task.status.label,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(Modifier.height(24.dp))

                        // --- TIMELINE VISUALIZATION ---
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            statusFlow.forEachIndexed { index, status ->
                                val isActive = index <= currentIndex
                                val isCurrent = status == task.status
                                val color = getStatusColor(status)

                                // 1. Step Item (Circle + Text)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.weight(1f) // Equal width
                                ) {
                                    // Circle
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .background(
                                                color = if (isActive) color else Slate200,
                                                shape = CircleShape
                                            )
                                            .border(
                                                width = if (isCurrent) 4.dp else 0.dp,
                                                color = if (isCurrent) color.copy(alpha = 0.3f) else Color.Transparent,
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = (index + 1).toString(),
                                            color = if (isActive) Color.White else Color(0xFF94A3B8), // Slate-400
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Spacer(Modifier.height(8.dp))

                                    // Label
                                    Text(
                                        text = status.label,
                                        fontSize = 12.sp,
                                        color = if (isActive) Slate700 else Color(0xFF94A3B8),
                                        textAlign = TextAlign.Center
                                    )
                                }

                                // 2. Connecting Line (if not last item)
                                if (index < statusFlow.size - 1) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 20.dp) // Align with circle center
                                            .weight(1f)
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(if (index < currentIndex) getStatusColor(statusFlow[index]) else Slate200)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(24.dp))

                        // --- ACTION BUTTONS ---
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {

                            // 1. Previous Button
                            if (previousStatus != null) {
                                // Έλεγχος και για το πίσω (προαιρετικό, εδώ το αφήνω πιο χαλαρό ή βάλε canMoveToStatus(previousStatus))
                                val canMoveBack = canMoveToStatus(previousStatus)

                                OutlinedButton(
                                    onClick = { onUpdateStatus(task.id.toString(), previousStatus) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    enabled = canMoveBack // Αν θες να μπλοκάρεις και το πίσω
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Move to ${previousStatus.label}")
                                }
                            } else {
                                Spacer(Modifier.weight(1f))
                            }

                            // 2. Next Button (STRICT CHECK HERE)
                            if (nextStatus != null) {
                                val canMove = canMoveToStatus(nextStatus)

                                Button(
                                    onClick = { onUpdateStatus(task.id.toString(), nextStatus) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (canMove) PrimaryColor else Color.Gray
                                    ),
                                    enabled = canMove // Disable if not allowed
                                ) {
                                    Text(if (canMove) "Move to ${nextStatus.label}" else "Restricted")
                                    Spacer(Modifier.width(8.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, modifier = Modifier.size(16.dp))
                                }
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))
                HorizontalDivider(color = Slate200)
                Spacer(Modifier.height(24.dp))

                // --- DESCRIPTION ---
                Text("Description", color = Slate700, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))

                task.description?.let {
                    Text(
                        text = it,
                        color = Slate500,
                        lineHeight = 24.sp
                    )
                }

                Spacer(Modifier.height(24.dp))
                HorizontalDivider(color = Slate200)
                Spacer(Modifier.height(24.dp))

                // --- DETAILS GRID ---
                Row(modifier = Modifier.fillMaxWidth()) {
                    // Assignee
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Person, null, tint = Slate700, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Assignee", fontWeight = FontWeight.Bold, color = Slate700)
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE0E7FF)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = getInitials(task.assignedToName ?: "Unknown"),
                                    color = Color(0xFF3730A3),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            task.assignedToName?.let { Text(it, color = Slate700) }
                        }
                    }

                    // Due Date
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CalendarToday, null, tint = Slate700, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Due Date", fontWeight = FontWeight.Bold, color = Slate700)
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Schedule, null, tint = Slate500, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(formatDate(task.dueDate?.toLong()), color = Slate700)
                        }
                    }
                }

                // --- LABELS ---
                if (task.labels.isNotEmpty()) {
                    Spacer(Modifier.height(24.dp))
                    HorizontalDivider(color = Slate200)
                    Spacer(Modifier.height(24.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Label, null, tint = Slate700, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Labels", fontWeight = FontWeight.Bold, color = Slate700)
                    }
                    Spacer(Modifier.height(12.dp))
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        task.labels.forEach { label ->
                            Surface(
                                color = Slate200,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = label,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    fontSize = 14.sp,
                                    color = Slate700
                                )
                            }
                        }
                    }
                }

                // Footer Close Button
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(onClick = onDismiss) {
                        Text("Close")
                    }
                }
            }
        }
    }
}