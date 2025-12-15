package com.app.taskmanager

import androidx.compose.runtime.*
import com.app.taskmanager.screens.LoginScreen
import com.app.taskmanager.screens.RegisterScreen
import kotlinx.coroutines.CoroutineScope

enum class AuthScreen {
    LOGIN,
    REGISTER
}

@Composable
fun AuthNavigation(
    onLoginSuccess: () -> Unit = {},
    scope: CoroutineScope,
) {
    var currentScreen by remember { mutableStateOf(AuthScreen.LOGIN) }

    when (currentScreen) {
        AuthScreen.LOGIN -> {
            LoginScreen(
                onNavigateToRegister = {
                    currentScreen = AuthScreen.REGISTER
                },
                onLoginSuccess = onLoginSuccess,
                scope
            )
        }
        AuthScreen.REGISTER -> {
            RegisterScreen(
                onNavigateToLogin = {
                    currentScreen = AuthScreen.LOGIN
                },
                onRegisterSuccess = onLoginSuccess,
                scope
            )
        }
    }
}