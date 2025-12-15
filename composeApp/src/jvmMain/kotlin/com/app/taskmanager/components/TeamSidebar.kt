package com.app.taskmanager.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.taskmanager.screens.TeamRoute

@Composable
fun TeamSidebar(
    teamName: String,
    currentView: TeamRoute,
    onViewSelect: (TeamRoute) -> Unit,
    onBackClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(260.dp)
            .background(Color(0xFF1E293B))
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            // Header: Team Name
            Text(
                text = teamName,
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 24.dp, horizontal = 8.dp)
            )

            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
            Spacer(Modifier.height(24.dp))

            // Menu Items
            TeamNavItem(
                text = "Board",
                icon = Icons.Default.Dashboard,
                isSelected = currentView == TeamRoute.Board,
                onClick = { onViewSelect(TeamRoute.Board) }
            )
            TeamNavItem(
                text = "Members",
                icon = Icons.Default.People,
                isSelected = currentView == TeamRoute.Members,
                onClick = { onViewSelect(TeamRoute.Members) }
            )
            TeamNavItem(
                text = "Settings",
                icon = Icons.Default.Settings,
                isSelected = currentView == TeamRoute.Settings,
                onClick = { onViewSelect(TeamRoute.Settings) }
            )
        }

        // Footer: Back to Main Menu
        Button(
            onClick = onBackClick,
            colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.1f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text("Back to Groups")
        }
    }
}

@Composable
fun TeamNavItem(
    text: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val bg = if (isSelected) Color(0xFF334155) else Color.Transparent // Slate-700 selected
    val contentColor = if (isSelected) Color.White else Color(0xFF94A3B8) // Slate-400 inactive

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(text, color = contentColor, fontWeight = FontWeight.Medium)
    }
    Spacer(Modifier.height(4.dp))
}