package com.app.taskmanager.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.taskmanager.db.AppState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.painterResource
import taskmanager.composeapp.generated.resources.Res
import taskmanager.composeapp.generated.resources.sing


@OptIn(ExperimentalResourceApi::class)
@Composable
fun RegisterScreen(
    onNavigateToLogin: () -> Unit = {},
    onRegisterSuccess: () -> Unit = {},
    scope: CoroutineScope
) {
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var fullNameError by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var confirmPasswordError by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var registererror by remember { mutableStateOf<String?>(null) }

    val fullnameRequester = remember { FocusRequester() }
    val emailRequester = remember { FocusRequester() }
    val passverifyRequester = remember { FocusRequester() }
    val passRequester = remember { FocusRequester() }
    val submitRequester = remember { FocusRequester() }
    val googleRequester = remember { FocusRequester() }
    val signinRequester = remember { FocusRequester() }

    fun Modifier.handleTabKey(
        onTab: () -> Unit,
        onShiftTab: (() -> Unit)? = null
    ) = this.onPreviewKeyEvent { event ->
        if (event.key == Key.Tab && event.type == KeyEventType.KeyDown) {
            if (event.isShiftPressed && onShiftTab != null) {
                onShiftTab()
            } else if (!event.isShiftPressed) {
                onTab()
            }
            true // consume event
        } else {
            false
        }
    }

    fun validateFullName(name: String): String? {
        return when {
            name.isBlank() -> "Full name is required"
            name.contains(" ") -> "Email cannot contain spaces"
            name.length < 3 -> "Full name must be at least 3 characters"
            else -> null
        }
    }

    fun validateEmail(email: String): String? {
        return when {
            email.isBlank() -> "Email is required"
            email.contains(" ") -> "Email cannot contain spaces"
            !email.matches(Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) -> "Invalid email format"
            else -> null
        }
    }

    fun validatePassword(password: String): String? {
        return when {
            password.isBlank() -> "Password is required"
            password.contains(" ") -> "Password cannot contain spaces"
            password.length < 6 -> "Password must be at least 6 characters"
            else -> null
        }
    }

    fun validateConfirmPassword(password: String, confirmPassword: String): String? {
        return when {
            confirmPassword.isBlank() -> "Please confirm your password"
            password != confirmPassword -> "Passwords do not match"
            else -> null
        }
    }

    fun validateForm(): Boolean {
        val nameValidation = validateFullName(fullName)
        val emailValidation = validateEmail(email)
        val passwordValidation = validatePassword(password)
        val confirmPasswordValidation = validateConfirmPassword(password, confirmPassword)

        fullNameError = nameValidation
        emailError = emailValidation
        passwordError = passwordValidation
        confirmPasswordError = confirmPasswordValidation

        return nameValidation == null && emailValidation == null &&
                passwordValidation == null && confirmPasswordValidation == null
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // ΑΡΙΣΤΕΡΗ ΠΛΕΥΡΑ (Εικόνα) - 50%
        Image(
            painter = painterResource(Res.drawable.sing),
            contentDescription = "Register Image",
            modifier = Modifier
                .weight(1f)  // ΕΔΩ!
                .fillMaxHeight(),
            contentScale = ContentScale.Crop
        )

        // ΔΕΞΙΑ ΠΛΕΥΡΑ (Φόρμα) - 50%
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(0.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 450.dp)
                    .padding(horizontal = 48.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Create Account",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Sign up to get started",
                        fontSize = 16.sp,
                        color = Color.Gray
                    )

                    Spacer(Modifier.height(32.dp))

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = {
                            val cleaned = it.replace(" ", "")
                            fullName = cleaned
                            fullNameError = fullNameError?.let { validateFullName(cleaned) }
                        },
                        label = { Text("Full Name") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(fullnameRequester)
                            .handleTabKey(
                                onTab = { emailRequester.requestFocus() }
                            ),
                        shape = RoundedCornerShape(8.dp),
                        isError = fullNameError != null,
                        supportingText = {
                            if (fullNameError != null) {
                                Text(
                                    text = fullNameError!!,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    )

                    Spacer(Modifier.height(16.dp))

                    OutlinedTextField(
                        value = email,
                        onValueChange = {
                            email = it
                            if (emailError != null) {
                                emailError = validateEmail(it)
                            }
                        },
                        label = { Text("Email Address") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(emailRequester)
                            .handleTabKey(
                                onTab = { passRequester.requestFocus() }
                            ),
                        shape = RoundedCornerShape(8.dp),
                        isError = emailError != null,
                        supportingText = {
                            if (emailError != null) {
                                Text(
                                    text = emailError!!,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    )

                    Spacer(Modifier.height(16.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            if (passwordError != null) {
                                passwordError = validatePassword(it)
                            }
                            if (confirmPasswordError != null && confirmPassword.isNotBlank()) {
                                confirmPasswordError = validateConfirmPassword(it, confirmPassword)
                            }
                        },
                        label = { Text("Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(passRequester)
                            .handleTabKey(
                            onTab = { passverifyRequester.requestFocus() }
                        ),
                        shape = RoundedCornerShape(8.dp),
                        isError = passwordError != null,
                        supportingText = {
                            if (passwordError != null) {
                                Text(
                                    text = passwordError!!,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    )

                    Spacer(Modifier.height(16.dp))

                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = it
                            if (confirmPasswordError != null) {
                                confirmPasswordError = validateConfirmPassword(password, it)
                            }
                        },
                        label = { Text("Confirm Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(passverifyRequester)
                            .handleTabKey(
                                onTab = { submitRequester.requestFocus() }
                            ),
                        shape = RoundedCornerShape(8.dp),
                        isError = confirmPasswordError != null,
                        supportingText = {
                            if (confirmPasswordError != null) {
                                Text(
                                    text = confirmPasswordError!!,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    )

                    Spacer(Modifier.height(24.dp))

                    Button(
                        onClick = {
                            if (validateForm()) {
                                registererror = null
                                scope.launch {
                                    val success = AppState().register(fullName, email, password)

                                    if (success) {
                                        onRegisterSuccess()
                                    } else {
                                        registererror = "Email Already Exists"
                                    }

                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .focusRequester(submitRequester)
                            .handleTabKey(
                                onTab = { googleRequester.requestFocus() }
                            ),
                        colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                        shape = RoundedCornerShape(8.dp),
                        enabled = !isLoading
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Create Account", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    if (registererror != null) {
                        Text(
                            text = registererror!!,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.error
                        )
                    }


                    Spacer(Modifier.height(24.dp))

                    Row {
                        Text("Already have an account? ", color = Color.Gray)
                        Text(
                            "Login",
                            color = primaryColor,
                            fontWeight = FontWeight.Bold,
                            textDecoration = TextDecoration.Underline,
                            modifier = Modifier
                                .focusRequester(signinRequester)
                                .handleTabKey(
                                    onTab = { fullnameRequester.requestFocus() }
                                )
                                .clickable {
                                onNavigateToLogin()
                            }
                        )
                    }
                }
            }
        }
    }
}