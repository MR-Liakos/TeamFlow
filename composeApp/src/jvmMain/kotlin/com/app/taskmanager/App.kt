package com.app.taskmanager

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import com.app.taskmanager.db.AppState
import com.app.taskmanager.db.Project
import com.app.taskmanager.screens.MainLayout
import com.app.taskmanager.screens.SplashScreen
import com.app.taskmanager.screens.TeamDashboard //
import kotlinx.coroutines.launch
import org.jetbrains.compose.ui.tooling.preview.Preview

enum class ScreenRoute {
    Splash,
    Auth,
    Main,
    TeamDashboard
}

@Composable
@Preview
fun App(appState: AppState) {
    MaterialTheme {
        var currentScreen by remember { mutableStateOf(ScreenRoute.Splash) }
        var isLoggedIn by remember { mutableStateOf(false) }


        val scope = rememberCoroutineScope()

        LaunchedEffect(Unit) {
            isLoggedIn = appState.checkLogin()
            // Αν είναι συνδεδεμένος πάει στο Main (Groups), αλλιώς Auth
            currentScreen = if (isLoggedIn) ScreenRoute.Main else ScreenRoute.Auth
        }
        var activeTeam by remember { mutableStateOf<Project?>(null) }

        when (currentScreen) {
            ScreenRoute.Splash -> SplashScreen()

            ScreenRoute.Auth -> AuthNavigation(
                onLoginSuccess = {
                    isLoggedIn = true
                    currentScreen = ScreenRoute.Main
                },
                scope
            )

            // 1. ΤΟ ΚΕΝΤΡΙΚΟ ΜΕΝΟΥ (Επιλογή Ομάδας)
            ScreenRoute.Main -> MainLayout(
                onUserLogout = {
                    scope.launch {
                        appState.logout()
                        isLoggedIn = false
                        currentScreen = ScreenRoute.Auth
                    }
                },
                onTeamSelected = { team: Project ->
                    activeTeam = team
                    currentScreen = ScreenRoute.TeamDashboard
                },
                scope = scope,
                appState = appState
            )

            // 2. ΤΟ ΠΕΡΙΒΑΛΛΟΝ ΤΗΣ ΟΜΑΔΑΣ (Workspace)
            ScreenRoute.TeamDashboard -> {
                activeTeam?.let { team ->
                    TeamDashboard(
                        team = team,
                        onBackToMain = {
                            activeTeam = null
                            currentScreen = ScreenRoute.Main
                        },
                        onTeamChangeName = { newName ->
                            activeTeam = team.copy(name = newName)
                        },
                        onTeamChangeStatus = { newStatus ->
                            activeTeam = team.copy(status = newStatus)
                        }

                    )
                }
            }
        }
    }
}