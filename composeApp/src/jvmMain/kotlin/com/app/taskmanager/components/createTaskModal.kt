package com.app.taskmanager.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.app.taskmanager.db.PriorityLevel
import com.app.taskmanager.db.ProjectMember
import com.app.taskmanager.db.Services
import com.app.taskmanager.db.TaskStatusOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*



@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateTaskModal(
    teamid: Long,
    onDismiss: () -> Unit,
    onCreateTask: (String, String, PriorityLevel, TaskStatusOption, Long, Long?, List<String>) -> Unit
) {
    // --- STATE VARIABLES ---
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    var priority by remember { mutableStateOf(PriorityLevel.medium) }
    var status by remember { mutableStateOf(TaskStatusOption.TODO) }

    var selectedAssigneeId by remember { mutableStateOf<Long>(0) }

    // Date Picker State
    var dueDateTimestamp by remember { mutableStateOf<Long?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()

    // Labels State
    var labels by remember { mutableStateOf(listOf<String>()) }
    var labelInput by remember { mutableStateOf("") }

    // Dropdown Expansions
    var isPriorityExpanded by remember { mutableStateOf(false) }
    var isStatusExpanded by remember { mutableStateOf(false) }
    var isAssigneeExpanded by remember { mutableStateOf(false) }
    var availableAssignees by remember { mutableStateOf(listOf<ProjectMember>()) }
    var isLoadingAssignees by remember { mutableStateOf(true) }


    LaunchedEffect(teamid) {
        isLoadingAssignees = true

        val members = withContext(Dispatchers.IO) {
            Services().getProjectMembers(teamid)
        }

        availableAssignees = members.map { member ->
            ProjectMember(
                memberId = member.userId,
                userName = member.userName,
                userId = member.userId,
                userEmail = member.userEmail,
                role = member.role,
                addedAt = member.addedAt,
            )
        }

        isLoadingAssignees = false
    }



    // --- LOGIC HELPERS ---
    fun handleAddLabel() {
        if (labelInput.isNotBlank() && !labels.contains(labelInput.trim())) {
            labels = labels + labelInput.trim()
            labelInput = ""
        }
    }

    fun handleRemoveLabel(label: String) {
        labels = labels - label
    }

    fun formatDate(timestamp: Long?): String {
        if (timestamp == null) return "Pick a date"
        val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.US)
        return sdf.format(Date(timestamp))
    }

    // --- UI ---

        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false) // Για να το κάνουμε πιο πλατύ
        ) {

            Surface(
                modifier = Modifier
                    .width(600.dp)
                    .padding(16.dp)
                    .wrapContentHeight(),
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                tonalElevation = 4.dp
            ) {

                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (isLoadingAssignees) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    } else {
                    // Header
                    Text(
                        text = "Create New Task",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Add a new task to your team. Fill in the details below.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray,
                        modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
                    )

                    // 1. Title Input
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Task Title *") },
                        placeholder = { Text("Enter task title") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        isError = title.isBlank()
                    )

                    Spacer(Modifier.height(16.dp))

                    // 2. Description Input
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description") },
                        placeholder = { Text("Describe the task in detail...") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 5
                    )

                    Spacer(Modifier.height(16.dp))

                    // 3. Row: Priority & Status
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        // Priority Dropdown
                        ExposedDropdownMenuBox(
                            expanded = isPriorityExpanded,
                            onExpandedChange = { isPriorityExpanded = !isPriorityExpanded },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                readOnly = true,
                                value = priority.label,
                                onValueChange = {},
                                label = { Text("Priority") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isPriorityExpanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = isPriorityExpanded,
                                onDismissRequest = { isPriorityExpanded = false }
                            ) {
                                PriorityLevel.entries.forEach { level ->
                                    DropdownMenuItem(
                                        text = { Text(level.label) },
                                        onClick = {
                                            priority = level
                                            isPriorityExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Status Dropdown
                        ExposedDropdownMenuBox(
                            expanded = isStatusExpanded,
                            onExpandedChange = { isStatusExpanded = !isStatusExpanded },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                readOnly = true,
                                value = status.label,
                                onValueChange = {},
                                label = { Text("Status") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isStatusExpanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = isStatusExpanded,
                                onDismissRequest = { isStatusExpanded = false }
                            ) {
                                TaskStatusOption.entries.forEach { opt ->
                                    DropdownMenuItem(
                                        text = { Text(opt.label) },
                                        onClick = {
                                            status = opt
                                            isStatusExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    // 4. Row: Assignee & Date
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        // Assignee Dropdown
                        ExposedDropdownMenuBox(
                            expanded = isAssigneeExpanded,
                            onExpandedChange = { isAssigneeExpanded = !isAssigneeExpanded },
                            modifier = Modifier.weight(1f)
                        ) {
                            val selectedName =
                                availableAssignees.find { it.userId == selectedAssigneeId }?.userName ?: "Unassigned"

                            OutlinedTextField(
                                readOnly = true,
                                value = selectedName,
                                onValueChange = {},
                                label = { Text("Assignee") },
                                placeholder = { Text("Select assignee") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isAssigneeExpanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth(),
                                isError = selectedAssigneeId.toInt() == 0,
                                supportingText = {
                                    if (selectedAssigneeId.toInt() == 0) {
                                        Text("Assignee is required",
                                            color = MaterialTheme.colorScheme.error
                                        )


                                    }
                                }
                            )
                            ExposedDropdownMenu(
                                expanded = isAssigneeExpanded,
                                onDismissRequest = { isAssigneeExpanded = false }
                            ) {
                                availableAssignees.forEach { user ->
                                    DropdownMenuItem(
                                        text = { Text(user.userName) },
                                        onClick = {
                                            selectedAssigneeId = user.userId
                                            isAssigneeExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Date Picker Trigger
                        OutlinedTextField(
                            value = formatDate(dueDateTimestamp),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Due Date") },
                            trailingIcon = {
                                Icon(
                                    Icons.Default.CalendarToday,
                                    contentDescription = "Date",
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showDatePicker = true },
                            enabled = false, // Disable typing, handle click on parent Box if needed or use proper interaction source
                            colors = OutlinedTextFieldDefaults.colors(
                                disabledTextColor = Color.Black,
                                disabledBorderColor = MaterialTheme.colorScheme.outline,
                                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )

                    }

                    // Date Picker Dialog Overlay
                    if (showDatePicker) {
                        DatePickerDialog(
                            onDismissRequest = { showDatePicker = false },
                            confirmButton = {
                                TextButton(onClick = {
                                    dueDateTimestamp = datePickerState.selectedDateMillis
                                    showDatePicker = false
                                }) { Text("OK") }
                            },
                            dismissButton = {
                                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
                            }
                        ) {
                            DatePicker(state = datePickerState)
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    // 5. Labels Section
                    Text("Labels", style = MaterialTheme.typography.bodySmall)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = labelInput,
                            onValueChange = { labelInput = it },
                            placeholder = { Text("Add a label") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = { handleAddLabel() }, shape = RoundedCornerShape(8.dp)) {
                            Text("Add")
                        }
                    }

                    // Chips Display
                    if (labels.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        OptIn(ExperimentalLayoutApi::class)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            labels.forEach { label ->
                                InputChip(
                                    selected = false,
                                    onClick = { handleRemoveLabel(label) },
                                    label = { Text(label) },
                                    trailingIcon = {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    },
                                    colors = InputChipDefaults.inputChipColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(32.dp))

                    // 6. Footer Actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(onClick = onDismiss) {
                            Text("Cancel")
                        }
                        Spacer(Modifier.width(12.dp))
                        Button(
                            onClick = {
                                if (title.isNotBlank() && selectedAssigneeId.toInt() != 0) {
                                    onCreateTask(
                                        title,
                                        description,
                                        priority,
                                        status,
                                        selectedAssigneeId,
                                        dueDateTimestamp,
                                        labels
                                    )
                                }
                            },
                            enabled = title.isNotBlank()
                        ) {
                            Text("Create Task")
                        }
                    }
                }
            }
        }
    }
}