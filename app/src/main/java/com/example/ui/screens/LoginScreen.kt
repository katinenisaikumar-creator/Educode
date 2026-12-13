package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.UserEntity
import com.example.ui.AuthViewModel
import com.example.ui.components.OtpVerificationBox
import com.example.ui.components.PasswordValidator
import com.example.ui.components.StrongPasswordGuidance
import com.example.ui.components.StrongPasswordInput
import com.example.ui.components.StudentBookLogo
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.ErrorBg
import com.example.ui.theme.ErrorBorder
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.InputBorder
import com.example.ui.theme.InputFill
import com.example.ui.theme.OuterBackground
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.GoogleSignInButton
import com.example.util.OtpVerificationManager
import com.example.util.OtpVerificationMode
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    authViewModel: AuthViewModel,
    loginError: String?,
    onNavigateToRegister: () -> Unit
) {
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var showForgotDialog by remember { mutableStateOf(false) }
    var showPhoneOtpDialog by remember { mutableStateOf(false) }
    val pendingOtpPhone by authViewModel.pendingOtpPhoneForLogin.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OuterBackground)
            .safeDrawingPadding()
            .imePadding()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 460.dp)
                .shadow(8.dp, RoundedCornerShape(28.dp), ambientColor = Color(0x180F172A)),
            shape = RoundedCornerShape(28.dp),
            color = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top & Middle Form
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(8.dp))

                    StudentBookLogo(size = 86.dp)

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = "Educode",
                        style = TextStyle(
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 34.sp,
                            letterSpacing = 0.5.sp,
                            brush = Brush.linearGradient(
                                colors = listOf(BrandBlue, BrandIndigo)
                            )
                        )
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Log in with Student ID or Phone Number",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // Error card shown ONLY when a login attempt fails
                    AnimatedVisibility(visible = loginError != null) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp)
                                .testTag("login_error_banner"),
                            shape = RoundedCornerShape(14.dp),
                            color = ErrorBg,
                            border = BorderStroke(1.dp, ErrorBorder)
                        ) {
                            Text(
                                text = loginError.orEmpty(),
                                color = ErrorRed,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = identifier,
                        onValueChange = {
                            identifier = it
                            if (loginError != null) authViewModel.clearLoginError()
                        },
                        placeholder = { Text("Student ID or Phone Number", color = TextMuted) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = InputFill,
                            unfocusedContainerColor = InputFill,
                            focusedBorderColor = BrandBlue,
                            unfocusedBorderColor = InputBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_identifier_input")
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            if (loginError != null) authViewModel.clearLoginError()
                        },
                        placeholder = { Text("Password", color = TextMuted) },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(
                                onClick = { passwordVisible = !passwordVisible },
                                modifier = Modifier.testTag("toggle_password_visibility")
                            ) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                    tint = TextSecondary
                                )
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = InputFill,
                            unfocusedContainerColor = InputFill,
                            focusedBorderColor = BrandBlue,
                            unfocusedBorderColor = InputBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_password_input")
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = { authViewModel.loginWithIdentifierAndPassword(identifier, password) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .shadow(6.dp, RoundedCornerShape(16.dp), ambientColor = BrandBlue.copy(alpha = 0.35f))
                            .testTag("login_submit_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandBlue,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = "Log In",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Log in with Phone OTP",
                            style = MaterialTheme.typography.labelLarge,
                            color = BrandBlue,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showPhoneOtpDialog = true }
                                .padding(horizontal = 8.dp, vertical = 8.dp)
                                .testTag("phone_otp_login_link")
                        )

                        Text(
                            text = "Forgot password?",
                            style = MaterialTheme.typography.labelLarge,
                            color = BrandBlue,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showForgotDialog = true }
                                .padding(horizontal = 8.dp, vertical = 8.dp)
                                .testTag("forgot_password_link")
                        )
                    }
                }

                // Bottom OR + Google Sign-In + Create new account
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = InputBorder)
                        Text(
                            text = "OR",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextMuted,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), color = InputBorder)
                    }

                    GoogleSignInButton(
                        onAuthSuccess = { authViewModel.clearLoginError() },
                        onAuthError = { msg -> authViewModel.setLoginError(msg) }
                    )

                    OutlinedButton(
                        onClick = onNavigateToRegister,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("create_account_button"),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, BrandBlue),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.White,
                            contentColor = BrandBlue
                        )
                    ) {
                        Text(
                            text = "Create new account",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showForgotDialog) {
        ForgotPasswordDialog(
            authViewModel = authViewModel,
            onDismiss = { showForgotDialog = false }
        )
    }

    if (showPhoneOtpDialog || pendingOtpPhone != null) {
        PhoneOtpLoginDialog(
            initialPhone = pendingOtpPhone.orEmpty(),
            onDismiss = {
                showPhoneOtpDialog = false
                authViewModel.clearPendingOtpLogin()
            },
            onVerified = {
                showPhoneOtpDialog = false
                authViewModel.clearPendingOtpLogin()
            }
        )
    }
}

@Composable
private fun PhoneOtpLoginDialog(
    initialPhone: String,
    onDismiss: () -> Unit,
    onVerified: () -> Unit
) {
    var phoneInput by remember(initialPhone) { mutableStateOf(initialPhone) }
    var otpVerified by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        containerColor = Color.White,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Sms, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text("Log in with Phone OTP", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Verify your registered phone number with Firebase SMS OTP to sync your account across phones.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = { phoneInput = it; errorMsg = null },
                    label = { Text("Phone Number (e.g. +919876543210)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OtpVerificationBox(
                    flowKey = "login_phone_${phoneInput.filter(Char::isDigit)}",
                    recipient = phoneInput,
                    isVerified = otpVerified,
                    onBeforeSendValidate = {
                        if (OtpVerificationManager.formatE164Phone(phoneInput) == null) {
                            "Enter a valid phone number (10 digits or +country code)."
                        } else null
                    },
                    onVerified = {
                        otpVerified = true
                        onVerified()
                    },
                    onError = { errorMsg = it }
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@Composable
private fun ForgotPasswordDialog(
    authViewModel: AuthViewModel,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var step by remember { mutableIntStateOf(1) }
    var identifier by remember { mutableStateOf("") }
    var resetPhone by remember { mutableStateOf("") }
    var otpVerified by remember { mutableStateOf(false) }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showNewPassword by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun cancelReset() {
        authViewModel.setPasswordResetFlow(false)
        if (otpVerified) {
            Firebase.auth.signOut()
        }
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = ::cancelReset,
        shape = RoundedCornerShape(22.dp),
        containerColor = Color.White,
        title = {
            Text(
                when (step) {
                    1 -> "Reset Password"
                    2 -> "Verify Phone OTP"
                    else -> "Create Strong Password"
                },
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (step) {
                    1 -> {
                        Text(
                            "Enter your registered Phone Number (or Student ID on this device) to receive a live Firebase SMS OTP.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        OutlinedTextField(
                            value = identifier,
                            onValueChange = { identifier = it; errorMsg = null },
                            label = { Text("Phone Number or Student ID") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    2 -> {
                        if (resetPhone.isNotBlank()) {
                            OtpVerificationBox(
                                flowKey = "forgot_pw_${resetPhone.filter(Char::isDigit)}",
                                recipient = resetPhone,
                                isVerified = otpVerified,
                                mode = OtpVerificationMode.SIGN_IN,
                                onBeforeSendValidate = {
                                    if (OtpVerificationManager.formatE164Phone(resetPhone) == null) {
                                        "No valid phone number on this account for Firebase SMS OTP."
                                    } else null
                                },
                                onVerified = {
                                    otpVerified = true
                                    step = 3
                                },
                                onError = { errorMsg = it }
                            )
                        }
                    }
                    3 -> {
                        StrongPasswordGuidance(password = newPassword)
                        StrongPasswordInput(
                            value = newPassword,
                            onValueChange = { newPassword = it; errorMsg = null },
                            placeholder = "New Strong Password",
                            showPassword = showNewPassword,
                            onToggleShow = { showNewPassword = !showNewPassword }
                        )
                        StrongPasswordInput(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it; errorMsg = null },
                            placeholder = "Confirm Password",
                            showPassword = showNewPassword,
                            onToggleShow = { showNewPassword = !showNewPassword }
                        )
                    }
                }
                if (errorMsg != null) {
                    Text(errorMsg!!, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            if (step != 2) {
                Button(
                    onClick = {
                        when (step) {
                            1 -> {
                                scope.launch {
                                    val user = authViewModel.repo.findUserForReset(identifier)
                                    val phoneToVerify = when {
                                        user != null && OtpVerificationManager.formatE164Phone(user.phone) != null -> user.phone
                                        OtpVerificationManager.formatE164Phone(identifier) != null -> identifier.trim()
                                        else -> null
                                    }
                                    if (phoneToVerify == null) {
                                        errorMsg = "Enter a valid 10-digit Phone Number (or Student ID saved on this phone)."
                                    } else {
                                        resetPhone = phoneToVerify
                                        otpVerified = false
                                        errorMsg = null
                                        authViewModel.setPasswordResetFlow(true)
                                        step = 2
                                    }
                                }
                            }
                            3 -> {
                                val pwError = PasswordValidator.evaluate(newPassword).validationError()
                                when {
                                    pwError != null -> errorMsg = pwError
                                    newPassword != confirmPassword -> errorMsg = "Passwords do not match."
                                    else -> {
                                        authViewModel.completePasswordReset(
                                            newPassword = newPassword,
                                            onError = { errorMsg = it },
                                            onSuccess = onDismiss
                                        )
                                    }
                                }
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                ) {
                    Text(if (step == 3) "Save Password" else "Continue")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = ::cancelReset) { Text("Cancel", color = TextSecondary) }
        }
    )
}
