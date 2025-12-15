package com.app.taskmanager.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Group
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.taskmanager.db.LogEntry
import com.app.taskmanager.db.Services
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext


fun prettyJson(json: String?): String {
    if (json.isNullOrBlank()) return "-"
    return json
        .replace("{", "{\n  ")
        .replace("}", "\n}")
        .replace(",", ",\n  ")
}

@Composable
fun LogsPage() {

    var isLoading by remember { mutableStateOf(true) }
    var logs by remember { mutableStateOf<List<LogEntry>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        isLoading = true
        try {
            logs = withContext(Dispatchers.IO) {
                Services().getLogs()
            }
        } catch (e: Exception) {
            error = e.message ?: "Failed to load logs"
        } finally {
            isLoading = false
        }
    }


    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {

        when {
            isLoading -> {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(12.dp))
                    Text("Loading logs...")
                }
            }

            error != null -> {
                Text(
                    text = error!!,
                    color = Color.Red,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            else -> {
                Column {
                    Text(
                        text = "Activity Logs",
                        style = MaterialTheme.typography.headlineMedium
                    )

                    Spacer(Modifier.height(16.dp))

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(logs) { log ->
                            LogCard(log)
                        }
                    }
                }
            }
        }
    }
}


@Composable
fun LogCard(log: LogEntry) {

    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = log.operation,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = log.changedAt.toString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            }
            Spacer(Modifier.height(6.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Group,
                    contentDescription = null,
                    tint = Color.Gray,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (log.changedBy != null)
                        "Changed by user #${log.changedBy}"
                    else
                        "Changed by system",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            }

            Spacer(Modifier.height(6.dp))

            Text(
                text = "Table: ${log.tableName} | Record ID: ${log.recordId}",
                style = MaterialTheme.typography.bodyMedium
            )

            log.changedBy?.let {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Changed by user #$it",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            }

            Spacer(Modifier.height(8.dp))

            // Toggle
            Text(
                text = if (expanded) "Hide changes" else "View changes",
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable { expanded = !expanded }
            )

            // Changes
            if (expanded) {
                Spacer(Modifier.height(12.dp))

                ChangesBlock(
                    title = "Old Data",
                    data = log.oldData,
                    background = Color(0xFFFFEBEE) // light red
                )

                Spacer(Modifier.height(8.dp))

                ChangesBlock(
                    title = "New Data",
                    data = log.newData,
                    background = Color(0xFFE8F5E9) // light green
                )
            }
        }
    }
}

@Composable
fun ChangesBlock(
    title: String,
    data: String?,
    background: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .padding(12.dp)
    ) {
        Text(
            text = title,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = prettyJson(data),
            fontSize = 12.sp,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
        )
    }
}
