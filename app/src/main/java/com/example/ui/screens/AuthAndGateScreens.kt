package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.LocalAccount
import com.example.data.local.LocalAuthRepository
import com.example.ui.components.AnimatedGifLayer
import com.example.ui.theme.UltronBorder
import com.example.ui.theme.UltronCrimson
import com.example.ui.theme.UltronCyan
import com.example.ui.theme.UltronEmerald
import com.example.ui.theme.UltronFrost
import com.example.ui.theme.UltronSteel
import com.example.ui.theme.UltronSurfaceElevated
import com.example.ui.theme.UltronViolet
import com.example.ui.theme.UltronVoid
import kotlinx.coroutines.launch

@Composable
fun UltronSignInScreen(
    authRepository: LocalAuthRepository,
    hasExistingAccounts: Boolean,
    onAuthSuccess: (LocalAccount) -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var isSignUpMode by rememberSaveable { mutableStateOf(!hasExistingAccounts) }
    LaunchedEffect(hasExistingAccounts) {
        if (!hasExistingAccounts) {
            isSignUpMode = true
        }
    }

    // New Account fields
    var signUpUsername by rememberSaveable { mutableStateOf("") }
    var signUpEmail by rememberSaveable { mutableStateOf("") }
    var signUpPassword by rememberSaveable { mutableStateOf("") }
    var signUpConfirmPassword by rememberSaveable { mutableStateOf("") }
    var showSignUpPassword by remember { mutableStateOf(false) }
    var showSignUpConfirm by remember { mutableStateOf(false) }

    // Old Account fields
    var loginIdentifier by rememberSaveable { mutableStateOf("") }
    var loginPassword by rememberSaveable { mutableStateOf("") }
    var showLoginPassword by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun submitNewAccount() {
        if (isLoading) return
        errorMessage = null
        keyboardController?.hide()
        focusManager.clearFocus()
        isLoading = true
        scope.launch {
            val res = authRepository.registerAccount(
                rawUsername = signUpUsername,
                rawEmail = signUpEmail,
                password = signUpPassword,
                confirmPassword = signUpConfirmPassword
            )
            isLoading = false
            res.onSuccess(onAuthSuccess)
                .onFailure { err -> errorMessage = err.localizedMessage ?: "Account creation failed." }
        }
    }

    fun submitOldAccount() {
        if (isLoading) return
        errorMessage = null
        keyboardController?.hide()
        focusManager.clearFocus()
        isLoading = true
        scope.launch {
            val res = authRepository.loginAccount(
                rawIdentifier = loginIdentifier,
                password = loginPassword
            )
            isLoading = false
            res.onSuccess(onAuthSuccess)
                .onFailure { err -> errorMessage = err.localizedMessage ?: "Login failed." }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(UltronVoid),
        contentAlignment = Alignment.Center
    ) {
        AnimatedGifLayer(
            resId = R.raw.ultron_portal_ambient,
            targetAlpha = 0.72f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            UltronVoid.copy(alpha = 0.80f),
                            Color.Transparent,
                            UltronVoid.copy(alpha = 0.48f)
                        )
                    )
                )
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = UltronSurfaceElevated.copy(alpha = 0.92f)),
            border = BorderStroke(1.dp, UltronViolet.copy(alpha = 0.58f)),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .statusBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val logoFloat = rememberInfiniteTransition(label = "signin_logo_3d")
                val logoYaw by logoFloat.animateFloat(
                    initialValue = -7f,
                    targetValue = 7f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 3200, easing = EaseInOutSine),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "signin_yaw"
                )
                val logoPitch by logoFloat.animateFloat(
                    initialValue = 4f,
                    targetValue = -4f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 2700, easing = EaseInOutSine),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "signin_pitch"
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = UltronVoid,
                    border = BorderStroke(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(listOf(UltronViolet, UltronCyan))
                    ),
                    shadowElevation = 14.dp,
                    modifier = Modifier
                        .size(width = 88.dp, height = 96.dp)
                        .graphicsLayer {
                            cameraDistance = 12f * density
                            rotationY = logoYaw
                            rotationX = logoPitch
                        }
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ultron_king_logo),
                        contentDescription = "Ultron AI 3D Emblem",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Text(
                    text = "ULTRON // ACCESS NODE",
                    style = MaterialTheme.typography.titleLarge,
                    color = UltronFrost,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (isSignUpMode) {
                        "Naya account banayein — Username, Email aur Password 2 baar daalein."
                    } else {
                        "Purana account kholne ke liye Username (ya Email) aur Password daalein."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = UltronSteel,
                    textAlign = TextAlign.Center
                )

                // Segmented switcher: New Account | Old Account
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(UltronVoid)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AuthModeTabButton(
                        title = "New Account",
                        selected = isSignUpMode,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tab_new_account"),
                        onClick = {
                            isSignUpMode = true
                            errorMessage = null
                        }
                    )
                    AuthModeTabButton(
                        title = "Old Account",
                        selected = !isSignUpMode,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tab_old_account"),
                        onClick = {
                            isSignUpMode = false
                            errorMessage = null
                        }
                    )
                }

                val textFieldColors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = UltronVoid,
                    unfocusedContainerColor = UltronVoid,
                    focusedBorderColor = UltronCyan,
                    unfocusedBorderColor = UltronBorder,
                    focusedTextColor = UltronFrost,
                    unfocusedTextColor = UltronFrost
                )

                if (isSignUpMode) {
                    OutlinedTextField(
                        value = signUpUsername,
                        onValueChange = { signUpUsername = it.filter { ch -> !ch.isWhitespace() } },
                        label = { Text("Username", color = UltronSteel) },
                        placeholder = { Text("ultron_boss", color = UltronSteel.copy(alpha = 0.55f)) },
                        leadingIcon = { Icon(Icons.Default.AlternateEmail, contentDescription = null, tint = UltronCyan) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Ascii,
                            imeAction = ImeAction.Next
                        ),
                        colors = textFieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("signup_username_input")
                    )

                    OutlinedTextField(
                        value = signUpEmail,
                        onValueChange = { signUpEmail = it.trim() },
                        label = { Text("Email Address", color = UltronSteel) },
                        placeholder = { Text("you@example.com", color = UltronSteel.copy(alpha = 0.55f)) },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = UltronCyan) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        colors = textFieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("signup_email_input")
                    )

                    OutlinedTextField(
                        value = signUpPassword,
                        onValueChange = { signUpPassword = it },
                        label = { Text("Password", color = UltronSteel) },
                        placeholder = { Text("Min 6 characters", color = UltronSteel.copy(alpha = 0.55f)) },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = UltronCyan) },
                        trailingIcon = {
                            IconButton(onClick = { showSignUpPassword = !showSignUpPassword }) {
                                Icon(
                                    imageVector = if (showSignUpPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (showSignUpPassword) "Hide password" else "Show password",
                                    tint = UltronSteel
                                )
                            }
                        },
                        visualTransformation = if (showSignUpPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Next
                        ),
                        colors = textFieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("signup_password_input")
                    )

                    val passwordsMatch = signUpConfirmPassword.isNotEmpty() && signUpPassword == signUpConfirmPassword
                    val passwordsMismatch = signUpConfirmPassword.isNotEmpty() && signUpPassword != signUpConfirmPassword

                    OutlinedTextField(
                        value = signUpConfirmPassword,
                        onValueChange = { signUpConfirmPassword = it },
                        label = { Text("Confirm Password (2nd Time)", color = UltronSteel) },
                        placeholder = { Text("Re-enter same password", color = UltronSteel.copy(alpha = 0.55f)) },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = UltronViolet) },
                        trailingIcon = {
                            IconButton(onClick = { showSignUpConfirm = !showSignUpConfirm }) {
                                Icon(
                                    imageVector = if (showSignUpConfirm) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (showSignUpConfirm) "Hide confirm password" else "Show confirm password",
                                    tint = UltronSteel
                                )
                            }
                        },
                        visualTransformation = if (showSignUpConfirm) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        isError = passwordsMismatch,
                        supportingText = when {
                            passwordsMismatch -> {
                                { Text("Dono passwords match nahi kar rahe", color = UltronCrimson) }
                            }
                            passwordsMatch -> {
                                { Text("Passwords matched", color = UltronEmerald) }
                            }
                            else -> null
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { submitNewAccount() }),
                        colors = textFieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("signup_confirm_password_input")
                    )
                } else {
                    OutlinedTextField(
                        value = loginIdentifier,
                        onValueChange = { loginIdentifier = it.trim() },
                        label = { Text("Username or Email", color = UltronSteel) },
                        placeholder = { Text("Enter username or email", color = UltronSteel.copy(alpha = 0.55f)) },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = UltronCyan) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        colors = textFieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_username_input")
                    )

                    OutlinedTextField(
                        value = loginPassword,
                        onValueChange = { loginPassword = it },
                        label = { Text("Password", color = UltronSteel) },
                        placeholder = { Text("Enter your password", color = UltronSteel.copy(alpha = 0.55f)) },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = UltronCyan) },
                        trailingIcon = {
                            IconButton(onClick = { showLoginPassword = !showLoginPassword }) {
                                Icon(
                                    imageVector = if (showLoginPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (showLoginPassword) "Hide password" else "Show password",
                                    tint = UltronSteel
                                )
                            }
                        },
                        visualTransformation = if (showLoginPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { submitOldAccount() }),
                        colors = textFieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_password_input")
                    )
                }

                AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = UltronCrimson.copy(alpha = 0.14f)),
                        border = BorderStroke(1.dp, UltronCrimson.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = UltronFrost,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        if (isSignUpMode) submitNewAccount() else submitOldAccount()
                    },
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = UltronCyan,
                        contentColor = UltronVoid
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag(if (isSignUpMode) "create_account_button" else "login_account_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = UltronVoid,
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (isSignUpMode) "Creating Account..." else "Logging In...",
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Text(
                            text = if (isSignUpMode) "Create Account & Enter" else "Login with Username",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthModeTabButton(
    title: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) UltronViolet.copy(alpha = 0.30f) else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, UltronViolet.copy(alpha = 0.85f)) else null,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) UltronFrost else UltronSteel
            )
        }
    }
}

@Composable
fun GateLoadingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(UltronVoid),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CircularProgressIndicator(color = UltronCyan)
            Text("Initializing Ultron profile...", style = MaterialTheme.typography.bodyMedium, color = UltronSteel)
        }
    }
}
