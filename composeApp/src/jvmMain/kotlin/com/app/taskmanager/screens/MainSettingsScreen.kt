    package com.app.taskmanager.screens

    import androidx.compose.foundation.layout.Column
    import androidx.compose.runtime.Composable
    import androidx.compose.runtime.getValue
    import androidx.compose.runtime.mutableStateOf
    import androidx.compose.runtime.remember
    import androidx.compose.runtime.setValue
    import androidx.compose.foundation.background
    import androidx.compose.foundation.layout.*
    import androidx.compose.foundation.rememberScrollState
    import androidx.compose.foundation.verticalScroll
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.filled.Person
    import androidx.compose.material.icons.filled.Email
    import androidx.compose.material.icons.filled.Lock
    import androidx.compose.material.icons.filled.Check
    import androidx.compose.material3.*
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.text.input.PasswordVisualTransformation
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.unit.sp
    import com.app.taskmanager.db.AppState
    import com.app.taskmanager.db.Services
    import com.app.taskmanager.db.TokenManager
    import com.app.taskmanager.db.TokenManager.getUserId
    import com.app.taskmanager.db.TokenManager.saveEmail
    import com.app.taskmanager.db.TokenManager.saveUsername
    import kotlinx.coroutines.CoroutineScope
    import kotlinx.coroutines.Dispatchers
    import kotlinx.coroutines.launch
    import kotlinx.coroutines.withContext

    @Composable
    fun MainSettingsScreen(
        scope: CoroutineScope,
        appState: AppState,
        onLogoutClick: () -> Unit,
    ) {
        var userId: String? by remember { mutableStateOf("") }
        userId = getUserId()

        var username by remember { mutableStateOf(TokenManager.getUsername()?:"") }
        var email by remember { mutableStateOf(TokenManager.getEmail()?:"") }
        var password by remember { mutableStateOf("") }
        var confirmPassword by remember { mutableStateOf("") }

        var usernameError by remember { mutableStateOf<String?>(null) }
        var emailError by remember { mutableStateOf<String?>(null) }
        var passwordError by remember { mutableStateOf<String?>(null) }
        var confirmPasswordError by remember { mutableStateOf<String?>(null) }
        var showDeleteDialog by remember { mutableStateOf(false) }
        var infoMessage by remember { mutableStateOf<String?>(null) }

        var isUsernameLoading by remember { mutableStateOf(false) }
        var isEmailLoading by remember { mutableStateOf(false) }
        var isPasswordLoading by remember { mutableStateOf(false) }
        var isDeleteLoading by remember { mutableStateOf(false) }

        fun validatePassword(password: String, confirm: String): String? {
            return when {
                password.isBlank() -> "Password is required"
                password.length < 6 -> "Password must be at least 6 characters"
                password != confirm -> "Passwords do not match"
                else -> null
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF5F5F5))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header
                Text(
                    "Account Settings",
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp,
                    color = Color(0xFF1A1A1A)
                )
                Text(
                    "Manage your account information",
                    fontSize = 14.sp,
                    color = Color.Gray
                )

                Spacer(Modifier.height(8.dp))

                // Success Message Card
                infoMessage?.let {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = Color(0xFF4CAF50),
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                it,
                                color = Color(0xFF2E7D32),
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                // Username Section
                SettingsCard(
                    title = "Username",
                    icon = Icons.Default.Person
                ) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it; usernameError = null },
                        label = { Text("Username") },
                        isError = usernameError != null,
                        singleLine = true,
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primaryColor,
                            focusedLabelColor = primaryColor
                        )
                    )
                    usernameError?.let {
                        Text(
                            it,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Button(
                        onClick = {
                            scope.launch {
                                isUsernameLoading = true
                                try {
                                    val (success, error) = withContext(Dispatchers.IO) {
                                        Services().changeUsername(userId?.toLong() ?: -1, username)
                                    }

                                    if (success) {
                                        withContext(Dispatchers.IO) { saveUsername(username) }
                                        infoMessage = "Username updated successfully"
                                    } else {
                                        usernameError = error
                                    }
                                } catch (e: Exception) {
                                    usernameError = e.message
                                } finally {
                                    isUsernameLoading = false
                                }
                            }
                        },
                        enabled = !isUsernameLoading,
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        if (isUsernameLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Update Username", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Email Section
                SettingsCard(
                    title = "Email Address",
                    icon = Icons.Default.Email
                ) {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it; emailError = null },
                        label = { Text("Email") },
                        isError = emailError != null,
                        singleLine = true,
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primaryColor,
                            focusedLabelColor = primaryColor
                        )
                    )
                    emailError?.let {
                        Text(
                            it,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .padding(start = 4.dp, top = 4.dp)
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Button(
                        onClick = {
                            scope.launch {
                                isEmailLoading = true
                                try {
                                    val (success, error) = withContext(Dispatchers.IO) {
                                        Services().changeEmail(userId?.toLong() ?: -1, email)
                                    }

                                    if (success) {
                                        withContext(Dispatchers.IO) { saveEmail(email) }
                                        infoMessage = "Email updated successfully"
                                    } else {
                                        emailError = error
                                    }
                                } catch (e: Exception) {
                                    emailError = e.message
                                } finally {
                                    isEmailLoading = false
                                }
                            }
                        },
                        enabled = !isEmailLoading,
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        if (isEmailLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Update Email", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Password Section
                SettingsCard(
                    title = "Change Password",
                    icon = Icons.Default.Lock
                ) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; passwordError = null },
                        label = { Text("New Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primaryColor,
                            focusedLabelColor = primaryColor
                        )
                    )

                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it; confirmPasswordError = null },
                        label = { Text("Confirm Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primaryColor,
                            focusedLabelColor = primaryColor
                        )
                    )

                    passwordError?.let {
                        Text(
                            it,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .padding(start = 4.dp, top = 4.dp)
                        )
                    }
                    confirmPasswordError?.let {
                        Text(
                            it,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .padding(start = 4.dp, top = 4.dp)
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Button(
                        onClick = {
                            val validation = validatePassword(password, confirmPassword)
                            if (validation != null) {
                                passwordError = validation
                                return@Button
                            }
                            scope.launch {
                                isPasswordLoading = true
                                try {
                                    val (success, error) = withContext(Dispatchers.IO) {
                                        Services().changePassword(userId?.toLong() ?: -1, password)
                                    }

                                    if (success) {
                                        infoMessage = "Password updated successfully"
                                        password = ""
                                        confirmPassword = ""
                                    } else {
                                        passwordError = error
                                    }
                                } catch (e: Exception) {
                                    passwordError = e.message
                                } finally {
                                    isPasswordLoading = false
                                }
                            }
                        },
                        enabled = !isPasswordLoading,
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        if (isPasswordLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Update Password", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { showDeleteDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Delete Account", color = Color.White)
                }

    // Confirmation Dialog
                if (showDeleteDialog) {
                    AlertDialog(
                        onDismissRequest = { showDeleteDialog = false },
                        title = { Text("Delete Account") },
                        text = { Text("Are you sure you want to delete your account? This action cannot be undone.") },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    showDeleteDialog = false
                                    scope.launch {
                                        isDeleteLoading = true
                                        try {
                                            val success = withContext(Dispatchers.IO) {
                                                Services().deleteAccount(userId?.toLong() ?: -1)
                                            }

                                            if (success) {
                                                infoMessage = "Account deleted successfully"
                                                onLogoutClick()
                                            } else {
                                                infoMessage = "Failed to delete account"
                                            }
                                        } catch (e: Exception) {
                                            infoMessage = e.message
                                        } finally {
                                            isDeleteLoading = false
                                        }
                                    }
                                }
                            ) {
                                Text("Yes", color = Color.Red)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showDeleteDialog = false }) {
                                Text("Cancel")
                            }
                        }
                    )
                }
            }
        }
    }

    @Composable
    fun SettingsCard(
        title: String,
        icon: androidx.compose.ui.graphics.vector.ImageVector,
        content: @Composable ColumnScope.() -> Unit
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(bottom = 16.dp)

                ) {
                    Surface(
                        modifier = Modifier.size(40.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = primaryColor.copy(alpha = 0.1f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                icon,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Text(
                        title,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp,
                        color = Color(0xFF1A1A1A)
                    )
                }

                content()
            }
        }
    }