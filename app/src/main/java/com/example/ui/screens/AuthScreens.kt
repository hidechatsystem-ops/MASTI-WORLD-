package com.example.ui.screens

import android.util.Patterns
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.firebase.GoogleSignInButton
import com.example.ui.components.GlassCard
import com.example.ui.components.MastiAmbientBackground
import com.example.ui.components.MastiAnimatedLogo
import com.example.ui.components.NeonGlowButton
import com.example.ui.components.rememberReducedMotion
import com.example.ui.theme.LocalMastiColors
import kotlin.math.roundToInt

enum class AuthView {
    WELCOME,
    LOGIN,
    SIGNUP,
    FORGOT_PASSWORD
}

private enum class LegalDialogType {
    TERMS,
    PRIVACY
}

@Composable
fun AuthFlowScreen(
    initialEmail: String = "",
    initialRememberMe: Boolean = true,
    onRememberMeChange: (Boolean, String) -> Unit = { _, _ -> },
    onAuthSuccess: () -> Unit
) {
    var currentView by remember { mutableStateOf(AuthView.WELCOME) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var errorTriggerCount by remember { mutableStateOf(0) }
    var legalDialog by remember { mutableStateOf<LegalDialogType?>(null) }

    val mastiColors = LocalMastiColors.current
    val reducedMotion = rememberReducedMotion()
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(errorTriggerCount, statusMessage) {
        if (statusMessage != null && errorTriggerCount > 0 && !reducedMotion) {
            val offsets = listOf(-16f, 16f, -12f, 12f, -6f, 6f, 0f)
            offsets.forEach { target ->
                shakeOffset.animateTo(target, animationSpec = tween(durationMillis = 42))
            }
        } else {
            shakeOffset.snapTo(0f)
        }
    }

    val raiseError: (String) -> Unit = { message ->
        statusMessage = message
        errorTriggerCount += 1
    }

    MastiAmbientBackground(showParticles = true, reducedMotion = reducedMotion) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.widthIn(max = 520.dp)
            ) {
                if (currentView != AuthView.WELCOME) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        IconButton(onClick = {
                            statusMessage = null
                            currentView = AuthView.WELCOME
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Welcome")
                        }
                        Text(
                            text = when (currentView) {
                                AuthView.LOGIN -> "Sign In"
                                AuthView.SIGNUP -> "Create Account"
                                AuthView.FORGOT_PASSWORD -> "Reset Password"
                                AuthView.WELCOME -> ""
                            },
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                } else {
                    Spacer(Modifier.height(16.dp))
                }

                MastiAnimatedLogo(
                    size = if (currentView == AuthView.WELCOME) 118.dp else 76.dp,
                    showLightSweep = true,
                    reducedMotion = reducedMotion
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "MASTI WORLD",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Your Friends. Your Videos. Your Masti.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = mastiColors.neonPurple,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))

                if (statusMessage != null) {
                    Surface(
                        color = mastiColors.warnAmber.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, mastiColors.warnAmber),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp)
                            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                            .testTag("auth_status_banner")
                    ) {
                        Text(
                            text = statusMessage!!,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                AnimatedContent(targetState = currentView, label = "auth_view_transition") { view ->
                    when (view) {
                        AuthView.WELCOME -> {
                            WelcomeCard(
                                onAuthSuccess = onAuthSuccess,
                                onAuthError = raiseError,
                                onNavigateLogin = { statusMessage = null; currentView = AuthView.LOGIN },
                                onNavigateSignup = { statusMessage = null; currentView = AuthView.SIGNUP },
                                onOpenTerms = { legalDialog = LegalDialogType.TERMS },
                                onOpenPrivacy = { legalDialog = LegalDialogType.PRIVACY }
                            )
                        }
                        AuthView.LOGIN -> {
                            EmailAuthCard(
                                isSignup = false,
                                initialEmail = initialEmail,
                                initialRememberMe = initialRememberMe,
                                onRememberMeChange = onRememberMeChange,
                                onAuthSuccess = onAuthSuccess,
                                onAuthError = raiseError,
                                onSwitchMode = { statusMessage = null; currentView = AuthView.SIGNUP },
                                onForgotPassword = { statusMessage = null; currentView = AuthView.FORGOT_PASSWORD },
                                onInfoNotice = raiseError,
                                onOpenTerms = { legalDialog = LegalDialogType.TERMS },
                                onOpenPrivacy = { legalDialog = LegalDialogType.PRIVACY }
                            )
                        }
                        AuthView.SIGNUP -> {
                            EmailAuthCard(
                                isSignup = true,
                                initialEmail = initialEmail,
                                initialRememberMe = initialRememberMe,
                                onRememberMeChange = onRememberMeChange,
                                onAuthSuccess = onAuthSuccess,
                                onAuthError = raiseError,
                                onSwitchMode = { statusMessage = null; currentView = AuthView.LOGIN },
                                onForgotPassword = { statusMessage = null; currentView = AuthView.FORGOT_PASSWORD },
                                onInfoNotice = raiseError,
                                onOpenTerms = { legalDialog = LegalDialogType.TERMS },
                                onOpenPrivacy = { legalDialog = LegalDialogType.PRIVACY }
                            )
                        }
                        AuthView.FORGOT_PASSWORD -> {
                            ForgotPasswordCard(
                                initialEmail = initialEmail,
                                onBackToLogin = { statusMessage = null; currentView = AuthView.LOGIN },
                                onInfoNotice = raiseError
                            )
                        }
                    }
                }
            }
        }
    }

    legalDialog?.let { type ->
        AlertDialog(
            onDismissRequest = { legalDialog = null },
            containerColor = mastiColors.secondaryBackground,
            title = {
                Text(
                    text = if (type == LegalDialogType.TERMS) "Terms of Service" else "Privacy Policy",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (type == LegalDialogType.TERMS) {
                        "By signing in to MASTI WORLD, you agree to upload only original or licensed videos, respect community safety guidelines, and avoid harassment or spam. Accounts violating community safety may be reported and restricted."
                    } else {
                        "MASTI WORLD protects your account with Firebase Authentication and zero-trust Firestore rules. Your private email and account preferences in users/{uid} are strictly owner-only and are never shown in public search results."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = mastiColors.mutedText
                )
            },
            confirmButton = {
                TextButton(onClick = { legalDialog = null }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun WelcomeCard(
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onNavigateLogin: () -> Unit,
    onNavigateSignup: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit
) {
    val mastiColors = LocalMastiColors.current
    GlassCard(glowingBorder = true, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Enter the Neon Social Arena",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Stream trending creator drops, challenge friends in cyber mini-games, and chat with privacy-first safety shields.",
            style = MaterialTheme.typography.bodyMedium,
            color = mastiColors.mutedText
        )
        Spacer(Modifier.height(18.dp))

        GoogleSignInButton(
            label = "Continue with Google",
            onAuthSuccess = onAuthSuccess,
            onAuthError = onAuthError
        )

        Spacer(Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = onNavigateLogin,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("welcome_login_button")
            ) {
                Text("Continue with Email")
            }
            OutlinedButton(
                onClick = onNavigateSignup,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("welcome_signup_button")
            ) {
                Text("Create Account")
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                Icons.Filled.Shield,
                contentDescription = null,
                tint = mastiColors.safeGreen,
                modifier = Modifier.padding(end = 6.dp)
            )
            Text(
                text = "Protected by Firebase Authentication & privacy-first safety shields.",
                style = MaterialTheme.typography.labelSmall,
                color = mastiColors.mutedText
            )
        }
        Spacer(Modifier.height(8.dp))
        LegalLinksRow(onOpenTerms = onOpenTerms, onOpenPrivacy = onOpenPrivacy)
    }
}

@Composable
private fun EmailAuthCard(
    isSignup: Boolean,
    initialEmail: String,
    initialRememberMe: Boolean,
    onRememberMeChange: (Boolean, String) -> Unit,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onSwitchMode: () -> Unit,
    onForgotPassword: () -> Unit,
    onInfoNotice: (String) -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit
) {
    val mastiColors = LocalMastiColors.current
    var fullName by remember { mutableStateOf("") }
    var email by remember(initialEmail) { mutableStateOf(initialEmail) }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    var rememberMe by remember(initialRememberMe) { mutableStateOf(initialRememberMe) }

    GlassCard(glowingBorder = true, modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !isSignup,
                onClick = { if (isSignup) onSwitchMode() },
                label = { Text("Login") },
                modifier = Modifier.testTag("auth_chip_login")
            )
            FilterChip(
                selected = isSignup,
                onClick = { if (!isSignup) onSwitchMode() },
                label = { Text("Create Account") },
                modifier = Modifier.testTag("auth_chip_signup")
            )
        }
        Spacer(Modifier.height(12.dp))

        if (isSignup) {
            OutlinedTextField(
                value = fullName,
                onValueChange = { if (it.length <= 50) fullName = it },
                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                label = { Text("Full Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signup_full_name_input")
            )
            Spacer(Modifier.height(10.dp))
        }

        OutlinedTextField(
            value = email,
            onValueChange = { email = it.trim() },
            leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
            label = { Text("Email Address") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auth_email_input")
        )
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
            trailingIcon = {
                IconButton(
                    onClick = { passwordVisible = !passwordVisible },
                    modifier = Modifier.testTag("toggle_password_visibility")
                ) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (passwordVisible) "Hide password" else "Show password"
                    )
                }
            },
            label = { Text("Password") },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auth_password_input")
        )

        if (isSignup) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it },
                leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                trailingIcon = {
                    IconButton(
                        onClick = { confirmPasswordVisible = !confirmPasswordVisible },
                        modifier = Modifier.testTag("toggle_confirm_password_visibility")
                    ) {
                        Icon(
                            imageVector = if (confirmPasswordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (confirmPasswordVisible) "Hide confirm password" else "Show confirm password"
                        )
                    }
                },
                label = { Text("Confirm Password") },
                visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signup_confirm_password_input")
            )
        }

        Spacer(Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = rememberMe,
                    onCheckedChange = { checked ->
                        rememberMe = checked
                        onRememberMeChange(checked, email)
                    },
                    modifier = Modifier.testTag("auth_remember_me_checkbox")
                )
                Text("Remember Me", style = MaterialTheme.typography.bodyMedium)
            }
            if (!isSignup) {
                TextButton(
                    onClick = onForgotPassword,
                    modifier = Modifier.testTag("forgot_password_link")
                ) {
                    Text("Forgot password?")
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        NeonGlowButton(
            text = if (isSignup) "Create Account with Email" else "Continue with Email",
            onClick = {
                val trimmedEmail = email.trim()
                onRememberMeChange(rememberMe, trimmedEmail)
                when {
                    isSignup && fullName.trim().length < 2 ->
                        onInfoNotice("Please enter your full name (at least 2 characters).")
                    trimmedEmail.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches() ->
                        onInfoNotice("Please enter a valid email address.")
                    password.length < 6 ->
                        onInfoNotice("Password must be at least 6 characters long.")
                    isSignup && password != confirmPassword ->
                        onInfoNotice("Passwords do not match. Please re-enter.")
                    else ->
                        onInfoNotice(
                            "Email/Password authentication is not provisioned in this AI Studio environment (Google Sign-In is active). Enable Email/Password in Firebase Console or tap Continue with Google below."
                        )
                }
            },
            testTag = if (isSignup) "email_signup_submit" else "email_login_submit",
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(14.dp))
        Text(
            text = "Or authenticate directly with Google:",
            style = MaterialTheme.typography.labelMedium,
            color = mastiColors.mutedText
        )
        Spacer(Modifier.height(8.dp))
        GoogleSignInButton(
            label = "Continue with Google",
            onAuthSuccess = onAuthSuccess,
            onAuthError = onAuthError
        )
        Spacer(Modifier.height(10.dp))
        LegalLinksRow(onOpenTerms = onOpenTerms, onOpenPrivacy = onOpenPrivacy)
    }
}

@Composable
private fun ForgotPasswordCard(
    initialEmail: String,
    onBackToLogin: () -> Unit,
    onInfoNotice: (String) -> Unit
) {
    var email by remember(initialEmail) { mutableStateOf(initialEmail) }
    GlassCard(glowingBorder = true, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Password Recovery",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Enter your email address to request a password reset link once Email/Password authentication is enabled in Firebase Console.",
            style = MaterialTheme.typography.bodyMedium,
            color = LocalMastiColors.current.mutedText
        )
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = email,
            onValueChange = { email = it.trim() },
            leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
            label = { Text("Account Email") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("forgot_password_email_input")
        )
        Spacer(Modifier.height(14.dp))
        NeonGlowButton(
            text = "Send Password Reset Email",
            onClick = {
                val trimmedEmail = email.trim()
                if (trimmedEmail.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
                    onInfoNotice("Please enter a valid email address.")
                } else {
                    onInfoNotice(
                        "Enable Email/Password Auth in Firebase Console to send reset emails. Google accounts recover access via Google Account Recovery."
                    )
                }
            },
            testTag = "forgot_password_submit",
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onBackToLogin, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Back to Login")
        }
    }
}

@Composable
private fun LegalLinksRow(
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        TextButton(onClick = onOpenTerms, modifier = Modifier.testTag("auth_terms_link")) {
            Text("Terms", style = MaterialTheme.typography.labelMedium)
        }
        Text("•", color = LocalMastiColors.current.mutedText)
        TextButton(onClick = onOpenPrivacy, modifier = Modifier.testTag("auth_privacy_link")) {
            Text("Privacy Policy", style = MaterialTheme.typography.labelMedium)
        }
    }
}
