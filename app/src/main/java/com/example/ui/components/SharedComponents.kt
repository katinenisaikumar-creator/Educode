package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.ClassRoomEntity
import com.example.data.model.UserEntity
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueBorder
import com.example.ui.theme.BrandBlueDark
import com.example.ui.theme.BrandBlueSoft
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ClassroomPalette
import com.example.ui.theme.ErrorBg
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.InputBorder
import com.example.ui.theme.InputFill
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SuccessBg
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningBg
import com.example.util.NetworkAndNotificationHelper
import com.example.util.QrCodeGenerator
import com.example.util.StudentCodeGenerator

data class PasswordEvaluation(
    val hasMinLength: Boolean,
    val hasUpperAndLower: Boolean,
    val hasDigit: Boolean,
    val hasSpecialChar: Boolean
) {
    val score: Int
        get() = listOf(hasMinLength, hasUpperAndLower, hasDigit, hasSpecialChar).count { it }

    val isStrong: Boolean
        get() = hasMinLength && hasUpperAndLower && hasDigit && hasSpecialChar

    val label: String
        get() = when (score) {
            0, 1 -> "Weak"
            2 -> "Fair"
            3 -> "Good"
            else -> "Strong"
        }

    fun validationError(): String? = when {
        !hasMinLength -> "Use at least 8 characters for a strong password."
        !hasUpperAndLower -> "Include both uppercase (A-Z) and lowercase (a-z) letters."
        !hasDigit -> "Include at least one number (0-9)."
        !hasSpecialChar -> "Include at least one symbol (like @, #, $, !)."
        else -> null
    }
}

object PasswordValidator {
    fun evaluate(password: String): PasswordEvaluation {
        return PasswordEvaluation(
            hasMinLength = password.length >= 8,
            hasUpperAndLower = password.any { it.isUpperCase() } && password.any { it.isLowerCase() },
            hasDigit = password.any { it.isDigit() },
            hasSpecialChar = password.any { !it.isLetterOrDigit() }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StrongPasswordGuidance(
    password: String,
    modifier: Modifier = Modifier
) {
    val eval = remember(password) { PasswordValidator.evaluate(password) }
    val barColor = when (eval.score) {
        0, 1 -> ErrorRed
        2, 3 -> WarningAmber
        else -> SuccessGreen
    }
    val barBg = when (eval.score) {
        0, 1 -> ErrorBg
        2, 3 -> WarningBg
        else -> SuccessBg
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = BrandBlueSoft,
        border = BorderStroke(1.dp, BrandBlueBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Use a strong password",
                        style = MaterialTheme.typography.labelLarge,
                        color = BrandBlueDark
                    )
                }
                if (password.isNotEmpty()) {
                    Surface(color = barBg, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = eval.label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = barColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { if (password.isEmpty()) 0f else (eval.score / 4f).coerceIn(0.15f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(6.dp)),
                color = if (password.isEmpty()) InputBorder else barColor,
                trackColor = Color.White
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PasswordRuleChip("8+ characters", eval.hasMinLength)
                PasswordRuleChip("A-Z & a-z", eval.hasUpperAndLower)
                PasswordRuleChip("Number (0-9)", eval.hasDigit)
                PasswordRuleChip("Symbol (@#!)", eval.hasSpecialChar)
            }
        }
    }
}

@Composable
private fun PasswordRuleChip(label: String, met: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = if (met) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (met) SuccessGreen else TextMuted,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = if (met) SuccessGreen else TextSecondary,
            fontWeight = if (met) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
fun StrongPasswordInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    showPassword: Boolean,
    onToggleShow: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = TextMuted) },
        singleLine = true,
        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
            IconButton(onClick = onToggleShow) {
                Icon(
                    imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = if (showPassword) "Hide password" else "Show password",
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
        modifier = modifier.fillMaxWidth()
    )
}

/**
 * Clean black-and-white silhouette of a student reading an open book inside a rounded white emblem,
 * matching the exact top logo on the login screen.
 */
@Composable
fun StudentBookLogo(modifier: Modifier = Modifier, size: Dp = 84.dp) {
    Surface(
        modifier = modifier
            .size(size)
            .shadow(10.dp, RoundedCornerShape(22.dp), ambientColor = Color(0x220F172A)),
        shape = RoundedCornerShape(22.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFF1F5F9))
    ) {
        Canvas(modifier = Modifier.padding(14.dp)) {
            val w = this.size.width
            val h = this.size.height
            val ink = Color(0xFF0A0A0A)

            drawCircle(
                color = ink,
                radius = w * 0.145f,
                center = Offset(w * 0.50f, h * 0.25f)
            )
            val hairPath = Path().apply {
                moveTo(w * 0.35f, h * 0.23f)
                quadraticTo(w * 0.45f, h * 0.08f, w * 0.65f, h * 0.16f)
                quadraticTo(w * 0.61f, h * 0.23f, w * 0.56f, h * 0.21f)
                close()
            }
            drawPath(hairPath, ink)

            val torsoPath = Path().apply {
                moveTo(w * 0.25f, h * 0.60f)
                quadraticTo(w * 0.28f, h * 0.38f, w * 0.48f, h * 0.38f)
                quadraticTo(w * 0.69f, h * 0.38f, w * 0.74f, h * 0.58f)
                lineTo(w * 0.62f, h * 0.62f)
                quadraticTo(w * 0.50f, h * 0.55f, w * 0.36f, h * 0.62f)
                close()
            }
            drawPath(torsoPath, ink)

            val tiePath = Path().apply {
                moveTo(w * 0.48f, h * 0.40f)
                lineTo(w * 0.52f, h * 0.40f)
                lineTo(w * 0.51f, h * 0.53f)
                lineTo(w * 0.49f, h * 0.53f)
                close()
            }
            drawPath(tiePath, Color.White)

            val leftPage = Path().apply {
                moveTo(w * 0.14f, h * 0.66f)
                lineTo(w * 0.49f, h * 0.74f)
                lineTo(w * 0.49f, h * 0.89f)
                quadraticTo(w * 0.31f, h * 0.83f, w * 0.12f, h * 0.84f)
                close()
            }
            val rightPage = Path().apply {
                moveTo(w * 0.86f, h * 0.66f)
                lineTo(w * 0.51f, h * 0.74f)
                lineTo(w * 0.51f, h * 0.89f)
                quadraticTo(w * 0.69f, h * 0.83f, w * 0.88f, h * 0.84f)
                close()
            }
            drawPath(leftPage, Color.White, style = Fill)
            drawPath(rightPage, Color.White, style = Fill)
            drawPath(leftPage, ink, style = Stroke(width = w * 0.045f))
            drawPath(rightPage, ink, style = Stroke(width = w * 0.045f))

            drawLine(
                color = ink,
                start = Offset(w * 0.50f, h * 0.74f),
                end = Offset(w * 0.50f, h * 0.90f),
                strokeWidth = w * 0.04f
            )
        }
    }
}

@Composable
fun StudentAppHeader(
    user: UserEntity?,
    isOnline: Boolean,
    pendingSyncCount: Int,
    unreadNotificationCount: Int,
    onToggleOnline: () -> Unit,
    onOpenQr: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    Surface(
        color = CardSurface,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(BrandBlueSoft)
                    .border(1.5.dp, BrandBlue.copy(alpha = 0.25f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (user != null && user.photoUri.isNotBlank()) {
                    AsyncImage(
                        model = user.photoUri,
                        contentDescription = "Profile photo",
                        modifier = Modifier.size(40.dp),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        text = user?.fullName?.take(1)?.uppercase() ?: "S",
                        style = MaterialTheme.typography.titleMedium,
                        color = BrandBlue,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = user?.fullName ?: "Student",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (user != null) StudentCodeGenerator.formatCode(user.studentCode) else "--- ----",
                        fontFamily = JetBrainsMono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = BrandBlue,
                        maxLines = 1
                    )
                    if (user?.role == "TEACHER") {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = BrandBlueSoft,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "TEACHER",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandBlue,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onToggleOnline)
                    .testTag("online_status_pill"),
                color = if (isOnline) Color(0xFFECFDF5) else Color(0xFFFFFBEB),
                border = BorderStroke(
                    1.dp,
                    if (isOnline) Color(0xFFA7F3D0) else Color(0xFFFDE68A)
                ),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isOnline) SuccessGreen else WarningAmber)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isOnline) "Online" else "Offline",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isOnline) SuccessGreen else WarningAmber,
                        maxLines = 1
                    )
                    if (pendingSyncCount > 0) {
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = "Pending sync",
                            tint = WarningAmber,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = onOpenQr,
                modifier = Modifier.testTag("header_qr_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.QrCode2,
                    contentDescription = "Student QR Code",
                    tint = TextPrimary
                )
            }

            IconButton(
                onClick = onOpenNotifications,
                modifier = Modifier.testTag("header_notifications_button")
            ) {
                BadgedBox(
                    badge = {
                        if (unreadNotificationCount > 0) {
                            Badge(containerColor = ErrorRed) {
                                Text(unreadNotificationCount.toString(), color = Color.White)
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = "Notifications",
                        tint = TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun QrCodeCanvas(
    content: String,
    modifier: Modifier = Modifier,
    size: Dp = 190.dp
) {
    val matrix = remember(content) { QrCodeGenerator.generateMatrix(content) }
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, InputBorder)
    ) {
        Canvas(modifier = Modifier.padding(14.dp)) {
            val n = matrix.size
            val cellW = this.size.width / n
            val cellH = this.size.height / n
            for (r in 0 until n) {
                for (c in 0 until n) {
                    if (matrix[r][c]) {
                        drawRoundRect(
                            color = Color(0xFF0F172A),
                            topLeft = Offset(c * cellW, r * cellH),
                            size = Size(cellW + 0.5f, cellH + 0.5f),
                            cornerRadius = CornerRadius(1.5f, 1.5f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OwnerVerificationDialog(
    title: String,
    subtitle: String,
    expectedPin: String,
    onDismiss: () -> Unit,
    onVerified: () -> Unit
) {
    val context = LocalContext.current
    var pinInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val hasBiometric = remember { NetworkAndNotificationHelper.canUseBiometric(context) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        containerColor = Color.White,
        icon = {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(BrandBlueSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (hasBiometric) Icons.Rounded.Fingerprint else Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = BrandBlue,
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        title = {
            Text(title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                if (hasBiometric) {
                    OutlinedButton(
                        onClick = {
                            NetworkAndNotificationHelper.authenticateBiometric(
                                context = context,
                                title = title,
                                subtitle = "Confirm owner identity",
                                onSuccess = onVerified,
                                onFallbackToPin = { errorMsg = "Enter your 4-digit App PIN below." }
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BrandBlue)
                    ) {
                        Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = BrandBlue)
                        Spacer(Modifier.width(8.dp))
                        Text("Use Fingerprint", color = BrandBlue, maxLines = 1)
                    }
                }
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) { pinInput = it; errorMsg = null } },
                    label = { Text("4-digit Vault PIN (Default: $expectedPin)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = InputFill,
                        unfocusedContainerColor = InputFill,
                        focusedBorderColor = BrandBlue,
                        unfocusedBorderColor = InputBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_verify_input")
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (pinInput == expectedPin) {
                        onVerified()
                    } else {
                        errorMsg = "Incorrect PIN. Please check and try again."
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                modifier = Modifier.testTag("pin_verify_confirm")
            ) {
                Text("Unlock")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
fun StudentInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = Color(0xFF94A3B8), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = singleLine,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        trailingIcon = trailingIcon,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = InputFill,
            unfocusedContainerColor = InputFill,
            focusedBorderColor = BrandBlue,
            unfocusedBorderColor = InputBorder,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary
        ),
        modifier = modifier.fillMaxWidth()
    )
}

/**
 * Uniform-size Google Classroom style colored banner card, identical height and layout for all users.
 */
@Composable
fun ClassroomBannerCard(
    room: ClassRoomEntity,
    subtitle: String,
    badgeText: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val startColor = Color(room.themeColorHex)
    val endColor = Color(ClassroomPalette.darkVariant(room.themeColorHex))

    Surface(
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(128.dp)
            .clip(RoundedCornerShape(20.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
                .background(Brush.linearGradient(colors = listOf(startColor, endColor)))
        ) {
            // Subtle decorative shapes matching Google Classroom banners
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.12f),
                    radius = size.height * 0.62f,
                    center = Offset(size.width * 0.92f, size.height * 0.20f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = size.height * 0.44f,
                    center = Offset(size.width * 0.78f, size.height * 0.92f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = room.subjectName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.90f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (trailingContent != null) {
                        Spacer(Modifier.width(8.dp))
                        trailingContent()
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "Code: ${room.classCode}",
                            fontFamily = JetBrainsMono,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.20f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = badgeText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Uniform fixed-size colored class selector bar item so every class bar looks consistent and colorful.
 */
@Composable
fun ClassroomColorBarItem(
    room: ClassRoomEntity,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = Color(room.themeColorHex)
    val dark = Color(ClassroomPalette.darkVariant(room.themeColorHex))
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) primary else CardSurface,
        border = BorderStroke(if (selected) 2.dp else 1.5.dp, if (selected) dark else primary.copy(alpha = 0.45f)),
        shadowElevation = if (selected) 3.dp else 0.dp,
        modifier = modifier
            .size(width = 164.dp, height = 60.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 6.dp, height = 38.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (selected) Color.White else primary)
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Text(
                    text = room.subjectName,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) Color.White else TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = room.classCode,
                    fontFamily = JetBrainsMono,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) Color.White.copy(alpha = 0.9f) else primary,
                    maxLines = 1
                )
            }
        }
    }
}
