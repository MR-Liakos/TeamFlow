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
import taskmanager.composeapp.generated.resources.loginimage
import androidx.compose.ui.input.key.*


@OptIn(ExperimentalResourceApi::class)
@Composable
fun LoginScreen(
    onNavigateToRegister: () -> Unit = {},
    onLoginSuccess: () -> Unit = {},
    scope: CoroutineScope
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    val emailRequester = remember { FocusRequester() }
    val passRequester = remember { FocusRequester() }
    val submitRequester = remember { FocusRequester() }
    val googleRequester = remember { FocusRequester() }
    val signupRequester = remember { FocusRequester() }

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

    fun validateForm(): Boolean {
        val emailValidation = validateEmail(email)
        val passwordValidation = validatePassword(password)

        emailError = emailValidation
        passwordError = passwordValidation

        return emailValidation == null && passwordValidation == null
    }

    Row(modifier = Modifier.fillMaxSize()) {
        // ΑΡΙΣΤΕΡΗ ΠΛΕΥΡΑ (Φόρμα) - 50%
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(Color.White),
            contentAlignment = Alignment.Center
        )
        {
            Column(
                modifier = Modifier
                    .widthIn(max = 450.dp)
                    .padding(horizontal = 48.dp, vertical = 32.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Welcome Back!",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Login to your account",
                        fontSize = 16.sp,
                        color = Color.Gray
                    )

                    Spacer(Modifier.height(40.dp))

                    OutlinedTextField(
                        value = email,
                        onValueChange = {
                            val cleaned = it.replace(" ", "")
                            email = cleaned
                            emailError = emailError?.let { _ -> validateEmail(cleaned) }
                        },
                        label = { Text("Email Address") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(emailRequester)
                            .handleTabKey(
                                onTab = { passRequester.requestFocus() }
                            )
                        ,
                        shape = RoundedCornerShape(8.dp),
                        isError = emailError != null,
                        supportingText = {
                            emailError?.let { err ->
                                Text(text = err, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    )


                    Spacer(Modifier.height(20.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            passwordError = passwordError?.let { _ -> validatePassword(it) }
                        },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(passRequester)
                            .handleTabKey(
                                onTab = { submitRequester.requestFocus() }
                            )
                        ,
                        shape = RoundedCornerShape(8.dp),
                        isError = passwordError != null,
                        supportingText = {
                            passwordError?.let {
                                Text(text = it, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    )

                    Spacer(Modifier.height(32.dp))

                    Button(
                        onClick = {
                            if (!validateForm()) return@Button

                            errorMessage = null
                            isLoading = true

                            scope.launch {
                                val success = AppState().login(email, password)
                                isLoading = false

                                if (success) {
                                    onLoginSuccess()
                                } else {
                                    errorMessage = "Invalid credentials"
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        enabled = !isLoading
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Login")
                        }
                    }

                    errorMessage?.let {
                        Text(
                            text = it,
                            color = Color.Red,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }



                    Spacer(Modifier.height(32.dp))

                    Row {
                        Text("Don't have an account? ", color = Color.Gray)
                        Text(
                            "Sign Up",
                            color = primaryColor,
                            fontWeight = FontWeight.Bold,
                            textDecoration = TextDecoration.Underline,
                            modifier = Modifier
                                .focusRequester(signupRequester)
                                .handleTabKey(
                                    onTab = { emailRequester.requestFocus() }
                                )
                                .clickable {
                                onNavigateToRegister()

                            }
                        )
                    }
                }
            }
        }

        // ΔΕΞΙΑ ΠΛΕΥΡΑ (Εικόνα) - 50%
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            Image(
                painter = painterResource(Res.drawable.loginimage),
                contentDescription = "Login Image",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
    }
}