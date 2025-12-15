package com.app.taskmanager.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.taskmanager.db.AppState
import com.app.taskmanager.db.Project
import com.app.taskmanager.db.Services
import com.app.taskmanager.db.TokenManager.getUserId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.painterResource
import taskmanager.composeapp.generated.resources.Res
import taskmanager.composeapp.generated.resources.logoapp
import com.app.taskmanager.db.TokenManager
import com.app.taskmanager.db.UserInvitation
import kotlinx.coroutines.Dispatchers

enum class MainScreenRoute {
    Groups,
    Invites,
    Settings,
    Logs
}

@Composable
fun MainLayout(
    onUserLogout: () -> Unit,
    scope: CoroutineScope,
    onTeamSelected: (Project) -> Unit,
    appState: AppState
){
    var userId: String? by remember { mutableStateOf("") }
    userId = getUserId()
    var invites = remember { mutableStateListOf<UserInvitation>() }
    var invitesError by remember { mutableStateOf<String?>(null) }
    val email = TokenManager.getEmail() ?: ""
    var hasInvites by remember { mutableStateOf(false) }


    var currentScreen by remember {
        mutableStateOf(
            if (email == "admin@admin.com")
                MainScreenRoute.Logs
            else
                MainScreenRoute.Groups
        )
    }
    LaunchedEffect(email) {
        invitesError = null

        try {
            val loadedInvites = withContext(Dispatchers.IO) {
                Services().getUserInvitations(email)
            }

            invites.clear()
            invites.addAll(loadedInvites)

        } catch (e: Exception) {
            invitesError = e.message
        } finally {
            if (!invites.isEmpty()) hasInvites = true
        }
    }
    var selectedTeam by remember { mutableStateOf<Project?>(null) }

    Row(modifier = Modifier.fillMaxSize()) {

        // 1. ΤΟ NAVIGATION BAR (ΑΡΙΣΤΕΡΑ)
        AppNavigationBar(
            email = email,
            currentScreen = currentScreen,
            onScreenSelect = { newScreen ->
                currentScreen = newScreen
                selectedTeam = null
            },
            hasInvites = hasInvites,
            onLogoutClick = {
                onUserLogout()
            }
        )

        // 2. ΤΟ ΠΕΡΙΕΧΟΜΕΝΟ (ΔΕΞΙΑ)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(
                    start = 48.dp,
                    top = 48.dp,
                    end = 48.dp
                )
                .background(Color.White)
        ) {
            // ΛΟΓΙΚΗ ΠΛΟΗΓΗΣΗΣ:
            if (selectedTeam != null) {
                // Α. Αν έχει επιλεγεί team, δείξε το TeamLayout
                TeamLayout(
                    team = selectedTeam!!,
                )
            } else {
                // Β. Αλλιώς δείξε το κανονικό μενού
                when (currentScreen) {
                    MainScreenRoute.Groups -> GroupsScreen(
                        appState = appState,
                        onTeamClick = { team ->
                            selectedTeam = team
                            onTeamSelected(team)
                        },
                        userId = userId
                    )
                    MainScreenRoute.Invites -> InvitesScreen()
                    MainScreenRoute.Settings -> MainSettingsScreen(scope, appState, onLogoutClick = onUserLogout)
                    MainScreenRoute.Logs->LogsPage()
                }
            }
        }
    }
}


// 2. ΤΟ NAVIGATION BAR (ΤΟ DESIGN)
@OptIn(ExperimentalResourceApi::class)
@Composable
fun AppNavigationBar(
    email:  String,
    currentScreen: MainScreenRoute,
    onScreenSelect: (MainScreenRoute) -> Unit,
    hasInvites: Boolean,
    onLogoutClick: () -> Unit
) {
    val navBrush = Brush.verticalGradient(
        colors = listOf(primaryColor, primaryColorLight)
    )

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(280.dp)
            .background(navBrush)
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Πάνω μέρος: logo + nav items
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 24.dp)
        ) {
            Image(
                painter = painterResource(Res.drawable.logoapp),
                contentDescription = "Task Manager Logo",
                modifier = Modifier.width(180.dp)
            )

            Spacer(Modifier.height(32.dp))
        if (email == "admin@admin.com") {
            NavItem(
                text = "App Logs",
                isSelected = currentScreen == MainScreenRoute.Logs,
                icon = Icons.Default.Group,
                onClick = { onScreenSelect(MainScreenRoute.Logs) }
            )
        }else{
            NavItem(
                text = "My Groups",
                isSelected = currentScreen == MainScreenRoute.Groups,
                icon = Icons.Default.Group,
                onClick = { onScreenSelect(MainScreenRoute.Groups) }
            )
            NavItem(
                text = "Invites",
                isSelected = currentScreen == MainScreenRoute.Invites,
                icon = Icons.Default.MailOutline,
                hasBadge = hasInvites,
                onClick = { onScreenSelect(MainScreenRoute.Invites) }
            )
            NavItem(
                text = "Settings",
                isSelected = currentScreen == MainScreenRoute.Settings,
                icon = Icons.Default.Settings,
                onClick = { onScreenSelect(MainScreenRoute.Settings) }
            )
        }
        }

        // Κάτω μέρος: logout
        Box(modifier = Modifier.padding(bottom = 24.dp)) {
            NavItem(
                text = "Logout",
                isSelected = false,
                icon = Icons.AutoMirrored.Filled.Logout,
                onClick = { onLogoutClick() }
            )
        }
    }
}

@Composable
fun NavItem(
    text: String,
    isSelected: Boolean,
    icon: ImageVector,
    hasBadge: Boolean = false,
    onClick: () -> Unit
) {
    val backgroundColor = if (isSelected) {
        Color.White.copy(alpha = 0.95f)
    } else {
        Color.Transparent
    }

    val contentColor = if (isSelected) {
        primaryColor
    } else {
        Color.White
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor)
            .clickable { onClick() }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = text,
            tint = contentColor
        )

        Spacer(Modifier.width(16.dp))

        Text(
            text = text,
            color = contentColor,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp
        )

        if (hasBadge) {
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(Color(0xFFFF4444))
            )
        }
    }
    Spacer(Modifier.height(8.dp))
}