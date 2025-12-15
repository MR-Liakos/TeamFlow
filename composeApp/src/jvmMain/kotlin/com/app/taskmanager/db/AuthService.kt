package com.app.taskmanager.db


import com.app.taskmanager.db.Database.useConnection

data class LoginResult(
    val success: Boolean,
    val userId: Long?,
    val token: String?,
    val username: String? = null

)

data class RegisterResult(
    val success: Boolean,
    val userId: Long?,
    val token: String?,
    val errorMessage: String?,
    val username: String? = null
)

data class ValidationResult(
    val valid: Boolean,
    val userId: Long?,
    val email: String?,
    val username: String? = null
)

// ============================================
// AUTH SERVICE
// ============================================
object AuthService {


    /**
     * Login με stored function - επιστρέφει token και encryption key
     */
    fun loginWithToken(email: String, password: String): LoginResult? {
        return try {
            useConnection { conn ->
                val sql = "SELECT * FROM login_user(?, ?)"
                conn.prepareStatement(sql).use { stmt ->
                    stmt.setString(1, email)
                    stmt.setString(2, password)
                    stmt.executeQuery().use { rs ->
                        if (rs.next()) {
                            val success = rs.getBoolean("p_success")
                            val userId = rs.getLong("p_user_id")
                            val token = rs.getString("p_token")
                            val username = rs.getString("p_username")

                            if (success && token != null) {
                                LoginResult(true, userId, token, username)
                            } else {
                                LoginResult(false, null, null, null)
                            }
                        } else {
                            LoginResult(false, null, null, null)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            println("Database error: ${e.message}")
            null
        }
    }

    /**
     * Register νέου χρήστη - επιστρέφει token για auto-login
     */
    fun registerUser(username: String, email: String, password: String): RegisterResult? {
        return try {
            useConnection { conn ->
                val sql = "SELECT * FROM register_user(?, ?, ?)"
                conn.prepareStatement(sql).use { stmt ->
                    stmt.setString(1, username)
                    stmt.setString(2, email)
                    stmt.setString(3, password)

                    stmt.executeQuery().use { rs ->
                        if (rs.next()) {
                            val success = rs.getBoolean("p_success")
                            val userId = rs.getLong("p_user_id")
                            val token = rs.getString("p_token")
                            val errorMessage = rs.getString("p_error_message")

                            if (success && token != null) {
                                println(" Registration successful")
                                println(" User ID: $userId")
                                println(" Token: ${token.take(20)}...")
                                RegisterResult(true, userId, token, null)
                            } else {
                                println(" Registration failed: $errorMessage")
                                RegisterResult(false, null, null, errorMessage)
                            }
                        } else {
                            RegisterResult(false, null, null, "Unknown error")
                        }
                    }
                }
            }
        } catch (e: Exception) {
            println(" Registration error: ${e.message}")
            e.printStackTrace()
            null
        }
    }

    /**
     * Validate token - επιστρέφει validation info και encryption key
     */
    fun validateToken(token: String): ValidationResult? {
        return try {
            useConnection { conn ->
                val sql = "SELECT * FROM validate_token(?)"
                conn.prepareStatement(sql).use { stmt ->
                    stmt.setString(1, token)
                    stmt.executeQuery().use { rs ->
                        if (rs.next()) {
                            val valid = rs.getBoolean("p_valid")
                            val userId = rs.getLong("p_user_id")
                            val email = rs.getString("p_email")
                            val username = rs.getString("p_username")

                            ValidationResult(valid, userId, email, username)
                        } else {
                            ValidationResult(false, null, null, null)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            println("Token validation error: ${e.message}")
            null
        }
    }


    /**
     * Logout - διαγραφή token από DB
     */
    fun logout(token: String): Boolean {
        return try {
            useConnection { conn ->
                val sql = "SELECT delete_token(?)"
                conn.prepareStatement(sql).use { stmt ->
                    stmt.setString(1, token)
                    stmt.execute()

                    println(" Token deleted from database")
                    true
                }
            }
        } catch (e: Exception) {
            println(" Logout error: ${e.message}")
            e.printStackTrace()
            false
        }
    }
}