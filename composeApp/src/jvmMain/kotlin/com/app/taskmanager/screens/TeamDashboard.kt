package com.app.taskmanager.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.app.taskmanager.components.TeamSidebar
import com.app.taskmanager.db.Project

enum class TeamRoute {
    Board,
    Members,
    Settings
}

@Composable
fun TeamDashboard(
    team: Project,
    onBackToMain: () -> Unit,
    onTeamChangeName: (String) -> Unit,
    onTeamChangeStatus:(String) -> Unit,
    ) {
    var currentView by remember { mutableStateOf(TeamRoute.Board) }

    Row(modifier = Modifier.fillMaxSize()) {

        // 1. ΤΟ SIDEBAR ΤΗΣ ΟΜΑΔΑΣ
        TeamSidebar(
            teamName = team.name,
            currentView = currentView,
            onViewSelect = { currentView = it },
            onBackClick = onBackToMain
        )

        // 2. ΤΟ ΠΕΡΙΕΧΟΜΕΝΟ ΤΗΣ ΟΜΑΔΑΣ
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(Color(0xFFF8FAFC)) // Slate-50
        ) {
            when (currentView) {
                TeamRoute.Board -> {
                    TeamLayout(
                        team = team,
                    )
                }
                TeamRoute.Members -> {
                    TeamMembers(
                        team = team,
                    )

                }
                TeamRoute.Settings -> {
                    TeamSettingsScreen(
                        team = team,
                        onTeamDeleted = onBackToMain,
                        onTeamChangeName = { newName ->
                            onTeamChangeName(newName)
                        },
                        onTeamChangeStatus = {status->
                            onTeamChangeStatus(status)
                        }
                    )
                }
            }
        }
    }
}
