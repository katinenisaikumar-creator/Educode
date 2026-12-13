package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueBorder
import com.example.ui.theme.BrandBlueDark
import com.example.ui.theme.BrandBlueSoft
import com.example.ui.theme.SuccessBg
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.OtpVerificationManager
import com.example.util.OtpVerificationMode
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.delay

/**
 * Real-time Firebase Phone Auth OTP verification widget.
 * Supports E.164 country codes, live SMS delivery, Google Play instant auto-verification,
 * 6-digit auto-submit verification, and 60s resend cooldown.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OtpVerificationBox(
    flowKey: String,
    recipient: String,
    isVerified: Boolean,
    mode: OtpVerificationMode = OtpVerificationMode.SIGN_IN,
    onBeforeSendValidate: () -> String?,
    onVerified: () -> Unit,
    onError: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var countryCode by remember { mutableStateOf("+91") }
    var verificationId by remember(flowKey) { mutableStateOf<String?>(null) }
    var resendToken by remember(flowKey) { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var sentToPhone by remember(flowKey) { mutableStateOf("") }
    var otpInput by remember(flowKey) { mutableStateOf("") }
    var cooldownSec by remember(flowKey) { mutableIntStateOf(0) }
    var isSending by remember(flowKey) { mutableStateOf(false) }
    var isVerifying by remember(flowKey) { mutableStateOf(false) }

    LaunchedEffect(cooldownSec) {
        if (cooldownSec > 0) {
            delay(1000L)
            cooldownSec -= 1
        }
    }

    fun submitVerification(code: String) {
        val vId = verificationId ?: return
        if (code.length != 6 || isVerifying) return
        isVerifying = true
        onError(null)
        OtpVerificationManager.verifyFirebaseOtpCode(
            verificationId = vId,
            otpCode = code,
            mode = mode,
            onVerified = {
                isVerifying = false
                onVerified()
            },
            onError = { msg ->
                isVerifying = false
                onError(msg)
            }
        )
    }

    fun sendFirebaseOtp(useResendToken: Boolean) {
        val validationError = onBeforeSendValidate()
        if (validationError != null) {
            onError(validationError)
            return
        }
        onError(null)
        isSending = true
        OtpVerificationManager.startFirebasePhoneOtp(
            context = context,
            rawPhone = recipient,
            defaultCountryCode = countryCode,
            mode = mode,
            resendToken = if (useResendToken) resendToken else null,
            onCodeSent = { vId, token, e164Phone ->
                isSending = false
                verificationId = vId
                resendToken = token
                sentToPhone = e164Phone
                cooldownSec = 60
                otpInput = ""
                onError(null)
            },
            onAutoVerified = { e164Phone ->
                isSending = false
                isVerifying = false
                sentToPhone = e164Phone
                onError(null)
                onVerified()
            },
            onError = { msg ->
                isSending = false
                isVerifying = false
                onError(msg)
            }
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (isVerified) {
            Surface(
                color = SuccessBg,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = SuccessGreen,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (sentToPhone.isNotBlank()) {
                            "Verified $sentToPhone via Firebase SMS"
                        } else {
                            "Phone Verified with Firebase OTP"
                        },
                        color = SuccessGreen,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else if (verificationId == null) {
            val trimmedRecipient = recipient.trim()
            if (!trimmedRecipient.startsWith("+")) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("+91" to "IN +91", "+1" to "US +1", "+44" to "UK +44", "+61" to "AU +61").forEach { (cc, label) ->
                        val selected = countryCode == cc
                        FilterChip(
                            selected = selected,
                            onClick = { countryCode = cc },
                            label = { Text(label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandBlueSoft,
                                selectedLabelColor = BrandBlueDark,
                                containerColor = Color.White,
                                labelColor = TextPrimary
                            )
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = { sendFirebaseOtp(useResendToken = false) },
                enabled = !isSending,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("reg_send_otp_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BrandBlue)
            ) {
                if (isSending) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = BrandBlue
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Sending Live SMS OTP...", color = BrandBlue, fontWeight = FontWeight.SemiBold)
                } else {
                    Icon(Icons.Rounded.Sms, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    val previewPhone = OtpVerificationManager.formatE164Phone(recipient, countryCode)
                    Text(
                        text = if (previewPhone != null) "Send Live SMS OTP to $previewPhone" else "Send Firebase SMS OTP",
                        color = BrandBlue,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        } else {
            Surface(
                color = BrandBlueSoft,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BrandBlueBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Sms, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Real-time SMS OTP sent to $sentToPhone. Enter the 6-digit code (verifies automatically on 6th digit).",
                        color = BrandBlueDark,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StudentInputField(
                    value = otpInput,
                    onValueChange = { next ->
                        val digits = next.filter { it.isDigit() }.take(6)
                        otpInput = digits
                        onError(null)
                        if (digits.length == 6) {
                            submitVerification(digits)
                        }
                    },
                    placeholder = "6-digit SMS OTP",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("reg_otp_input")
                )
                Button(
                    onClick = { submitVerification(otpInput) },
                    enabled = otpInput.length == 6 && !isVerifying,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("reg_verify_otp_button")
                ) {
                    if (isVerifying) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Text("Verify")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        verificationId = null
                        otpInput = ""
                        cooldownSec = 0
                        onError(null)
                    },
                    enabled = !isSending && !isVerifying
                ) {
                    Text(
                        text = "Change Number",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                TextButton(
                    onClick = { sendFirebaseOtp(useResendToken = true) },
                    enabled = cooldownSec == 0 && !isSending
                ) {
                    Text(
                        text = when {
                            isSending -> "Sending..."
                            cooldownSec > 0 -> "Resend OTP in ${cooldownSec}s"
                            else -> "Resend OTP"
                        },
                        color = if (cooldownSec > 0 || isSending) TextSecondary else BrandBlue,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
