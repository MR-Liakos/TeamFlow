package com.app.taskmanager.db


import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.*


class AppState {
    var currentToken by mutableStateOf<String?>(null)
    var currentUsername by mutableStateOf<String?>(null)
    var currentUserEmail by mutableStateOf<String?>(null)
    var errorMessage by mutableStateOf<String?>(null)
    var isLoading by mutableStateOf(false)
    var isCheckingAuth by mutableStateOf(true)

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    suspend fun checkLogin(): Boolean {
        return try {
            val localToken = withContext(Dispatchers.IO) { TokenManager.getToken() }
            val localEmail = withContext(Dispatchers.IO) { TokenManager.getEmail() }

            if (localToken != null && localEmail != null) {
                val validation = withContext(Dispatchers.IO) {
                    AuthService.validateToken(localToken)
                }

                if (validation != null && validation.valid) {
                    TokenManager.saveUsername(validation.username)
                    true
                } else {
                    withContext(Dispatchers.IO) { TokenManager.clearToken() }
                    false
                }
            } else {
                false
            }
        } catch (e: Exception) {
            withContext(Dispatchers.IO) { TokenManager.clearToken() }
            false
        }
    }


    suspend fun login(email: String, password: String): Boolean {
        return try {
            val result = withContext(Dispatchers.IO) {
                AuthService.loginWithToken(email, password)
            }

            if (result != null && result.success && result.token != null) {

                withContext(Dispatchers.IO) {
                    TokenManager.saveToken(result.token, email,result.userId)
                    TokenManager.saveUsername(result.username)
                }

                currentToken = result.token
                currentUserEmail = email
                currentUsername = result.username

                println("✅ Login successful for: ${result.username} ($email)")
                true
            } else {
                println("❌ Login failed: Invalid credentials")
                false
            }
        } catch (e: Exception) {
            println("⚠️ Login error: ${e.message}")
            false
        }
    }



    suspend fun register(username: String, email: String, password: String): Boolean {
        isLoading = true
        errorMessage = null
        try {
            // Client-side validation
            if (username.length < 3) { errorMessage = "Username too short"; return false }
            if (!email.contains("@")) { errorMessage = "Invalid email"; return false }
            if (password.length < 6) { errorMessage = "Password too short"; return false }

            // Κάλεσε API / database
            val result = withContext(Dispatchers.IO) {
                AuthService.registerUser(username, email, password)
            }

            if (result?.success == true && result.token != null) {
                // Αποθήκευση token locally
                withContext(Dispatchers.IO) {
                    TokenManager.saveToken(result.token, email,result.userId)
                    TokenManager.saveUsername(username)
                }

                currentToken = result.token
                currentUserEmail = email
                return true
            } else {
                errorMessage = result?.errorMessage ?: "Registration failed"
                return false
            }

        } catch (e: Exception) {
            errorMessage = "Registration error: ${e.message}"
            return false
        } finally {
            isLoading = false
        }
    }



    suspend fun logout() {
        isLoading = true
        try {
            val token = currentToken

            if (token != null) {
                // Διαγραφή token από τη βάση
                val deleted = withContext(Dispatchers.IO) {
                    AuthService.logout(token)
                }

                if (deleted) {
                    println("Token deleted from database")
                } else {
                    println("Failed to delete token from database")
                }
            }

            // Διαγραφή local encrypted data
            withContext(Dispatchers.IO) {
                TokenManager.clearToken()
            }

            // Clear state
            currentToken = null
            currentUserEmail = null
            errorMessage = null

            println("Logout successful")
        } catch (e: Exception) {
            println("Logout error: ${e.message}")
            e.printStackTrace()

            // Ακόμα και με error, κάνε clear τα local data
            withContext(Dispatchers.IO) {
                TokenManager.clearToken()
            }
            currentToken = null
            currentUserEmail = null
        } finally {
            isLoading = false
        }
    }

}