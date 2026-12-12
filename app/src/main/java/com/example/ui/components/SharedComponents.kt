package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.UserEntity
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueSoft
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.InputBorder
import com.example.ui.theme.InputFill
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.util.NetworkAndNotificationHelper
import com.example.util.QrCodeGenerator
import com.example.util.StudentCodeGenerator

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

            // Head
            drawCircle(
                color = ink,
                radius = w * 0.145f,
                center = Offset(w * 0.50f, h * 0.25f)
            )
            // Hair accent
            val hairPath = Path().apply {
                moveTo(w * 0.35f, h * 0.23f)
                quadraticTo(w * 0.45f, h * 0.08f, w * 0.65f, h * 0.16f)
                quadraticTo(w * 0.61f, h * 0.23f, w * 0.56f, h * 0.21f)
                close()
            }
            drawPath(hairPath, ink)

            // Shoulders / torso leaning forward
            val torsoPath = Path().apply {
                moveTo(w * 0.25f, h * 0.60f)
                quadraticTo(w * 0.28f, h * 0.38f, w * 0.48f, h * 0.38f)
                quadraticTo(w * 0.69f, h * 0.38f, w * 0.74f, h * 0.58f)
                lineTo(w * 0.62f, h * 0.62f)
                quadraticTo(w * 0.50f, h * 0.55f, w * 0.36f, h * 0.62f)
                close()
            }
            drawPath(torsoPath, ink)

            // Collar / Tie detail
            val tiePath = Path().apply {
                moveTo(w * 0.48f, h * 0.40f)
                lineTo(w * 0.52f, h * 0.40f)
                lineTo(w * 0.51f, h * 0.53f)
                lineTo(w * 0.49f, h * 0.53f)
                close()
            }
            drawPath(tiePath, Color.White)

            // Open Book (left & right angled pages)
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

            // Book spine shadow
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
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(BrandBlueSoft)
                    .border(1.5.dp, BrandBlue.copy(alpha = 0.25f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (user != null && user.photoUri.isNotBlank()) {
                    AsyncImage(
                        model = user.photoUri,
                        contentDescription = "Profile photo",
                        modifier = Modifier.size(44.dp),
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

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = user?.fullName ?: "Student",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (user != null) StudentCodeGenerator.formatCode(user.studentCode) else "--- ----",
                        fontFamily = JetBrainsMono,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = BrandBlue
                    )
                    if (user?.role == "TEACHER") {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = BrandBlueSoft,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "TEACHER",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandBlue,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }

            // Online / Offline status pill (tappable to toggle offline test mode)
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
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isOnline) SuccessGreen else WarningAmber)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isOnline) "Online" else "Offline",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isOnline) SuccessGreen else WarningAmber
                    )
                    if (pendingSyncCount > 0) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = "Pending sync",
                            tint = WarningAmber,
                            modifier = Modifier.size(13.dp)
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
                        Text("Verify with Fingerprint", color = BrandBlue)
                    }
                }
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) { pinInput = it; errorMsg = null } },
                    label = { Text("Enter 4-digit App PIN (Demo: $expectedPin)") },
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
                        errorMsg = "Incorrect PIN. Demo PIN is $expectedPin."
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                modifier = Modifier.testTag("pin_verify_confirm")
            ) {
                Text("Confirm")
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
        placeholder = { Text(placeholder, color = Color(0xFF94A3B8)) },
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
