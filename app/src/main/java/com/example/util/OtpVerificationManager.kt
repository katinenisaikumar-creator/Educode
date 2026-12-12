package com.example.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

sealed interface OtpVerifyResult {
    data object Verified : OtpVerifyResult
    data object Expired : OtpVerifyResult
    data object TooManyAttempts : OtpVerifyResult
    data class Invalid(val attemptsRemaining: Int) : OtpVerifyResult
}

/**
 * Firebase Phone Auth OTP verification helper + pure E.164 / validation utilities.
 */
object OtpVerificationManager {

    private const val OTP_TTL_MS = 5 * 60 * 1000L
    private const val RESEND_COOLDOWN_MS = 60 * 1000L
    private const val MAX_ATTEMPTS = 5

    private val secureRandom = SecureRandom()
    private val challenges = ConcurrentHashMap<String, OtpChallenge>()

    private data class OtpChallenge(
        val flowKey: String,
        val recipientHash: String,
        val otpHash: String,
        val expiresAtMillis: Long,
        val resendAvailableAtMillis: Long,
        val attemptsRemaining: Int
    )

    fun formatE164Phone(rawPhone: String, defaultCountryCode: String = "+91"): String? {
        val trimmed = rawPhone.trim()
        if (trimmed.isEmpty()) return null
        val digitsOnly = trimmed.filter { it.isDigit() }
        if (digitsOnly.length < 10 || digitsOnly.length > 15) return null
        return if (trimmed.startsWith("+")) {
            "+$digitsOnly"
        } else if (digitsOnly.length == 10) {
            val cleanCc = "+" + defaultCountryCode.filter { it.isDigit() }.ifEmpty { "91" }
            "$cleanCc$digitsOnly"
        } else {
            "+$digitsOnly"
        }
    }

    fun maskRecipient(phoneOrEmail: String): String {
        val trimmed = phoneOrEmail.trim()
        if (trimmed.contains("@")) {
            val parts = trimmed.split("@")
            val user = parts.firstOrNull().orEmpty()
            val domain = parts.getOrNull(1).orEmpty()
            return "${user.take(2)}••••@$domain"
        }
        val digits = trimmed.filter { it.isDigit() }
        return if (digits.length >= 4) "••••••${digits.takeLast(4)}" else trimmed
    }

    fun startFirebasePhoneOtp(
        context: Context,
        rawPhone: String,
        resendToken: PhoneAuthProvider.ForceResendingToken? = null,
        onCodeSent: (verificationId: String, token: PhoneAuthProvider.ForceResendingToken, e164Phone: String) -> Unit,
        onAutoVerified: () -> Unit,
        onError: (String) -> Unit
    ) {
        val e164Phone = formatE164Phone(rawPhone)
        if (e164Phone == null) {
            onError("Enter a valid phone number (10 digits or with country code like +919876543210).")
            return
        }
        val activity = context.findActivity()
        if (activity == null) {
            onError("Unable to attach verification to current screen. Please try again.")
            return
        }

        val auth = Firebase.auth
        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                signInWithPhoneCredential(
                    credential = credential,
                    onVerified = onAutoVerified,
                    onError = onError
                )
            }

            override fun onVerificationFailed(e: FirebaseException) {
                onError(mapFirebasePhoneError(e))
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                onCodeSent(verificationId, token, e164Phone)
            }
        }

        val optionsBuilder = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(e164Phone)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)

        if (resendToken != null) {
            optionsBuilder.setForceResendingToken(resendToken)
        }

        PhoneAuthProvider.verifyPhoneNumber(optionsBuilder.build())
    }

    fun verifyFirebaseOtpCode(
        verificationId: String,
        otpCode: String,
        onVerified: () -> Unit,
        onError: (String) -> Unit
    ) {
        val cleanCode = otpCode.filter { it.isDigit() }
        if (cleanCode.length != 6) {
            onError("Enter the 6-digit OTP code sent via SMS.")
            return
        }
        val credential = PhoneAuthProvider.getCredential(verificationId, cleanCode)
        signInWithPhoneCredential(
            credential = credential,
            onVerified = onVerified,
            onError = onError
        )
    }

    private fun signInWithPhoneCredential(
        credential: PhoneAuthCredential,
        onVerified: () -> Unit,
        onError: (String) -> Unit
    ) {
        Firebase.auth.signInWithCredential(credential)
            .addOnSuccessListener {
                onVerified()
            }
            .addOnFailureListener { ex ->
                onError(mapFirebasePhoneError(ex))
            }
    }

    private fun mapFirebasePhoneError(e: Exception): String {
        if (e is FirebaseAuthInvalidCredentialsException) {
            val code = e.errorCode
            return if (code.contains("VERIFICATION_CODE", ignoreCase = true) ||
                code.contains("SESSION_EXPIRED", ignoreCase = true)
            ) {
                "Invalid or expired OTP code. Check the SMS or request a new code."
            } else {
                "Invalid phone number or verification credential. Use format +919876543210."
            }
        }
        if (e is FirebaseTooManyRequestsException) {
            return "Too many SMS verification requests. Please wait a bit before trying again."
        }
        if (e is FirebaseAuthException) {
            val code = e.errorCode
            if (code == "ERROR_OPERATION_NOT_ALLOWED" ||
                code == "CONFIGURATION_NOT_FOUND" ||
                e.message?.contains("Phone", ignoreCase = true) == true &&
                e.message?.contains("enabled", ignoreCase = true) == true
            ) {
                return "Firebase Phone Auth is not enabled yet. Enable 'Phone' in Firebase Console -> Authentication -> Sign-in method."
            }
            if (code == "ERROR_INVALID_VERIFICATION_CODE") {
                return "Incorrect OTP code. Please check your SMS and try again."
            }
            if (code == "ERROR_SESSION_EXPIRED") {
                return "OTP expired. Tap Resend OTP to get a new SMS code."
            }
        }
        val msg = e.localizedMessage ?: "Firebase OTP verification failed."
        return if (msg.contains("BILLING_NOT_ENABLED", ignoreCase = true) ||
            msg.contains("SMS", ignoreCase = true) && msg.contains("region", ignoreCase = true)
        ) {
            "Firebase SMS requires Phone Auth & SMS region enabled in Firebase Console (or add a test phone number in Firebase Auth)."
        } else {
            msg
        }
    }

    internal fun issueChallengeInternal(
        flowKey: String,
        recipient: String,
        otpCode: String,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        challenges[flowKey] = OtpChallenge(
            flowKey = flowKey,
            recipientHash = sha256(recipient.trim().lowercase()),
            otpHash = sha256(otpCode.trim()),
            expiresAtMillis = nowMillis + OTP_TTL_MS,
            resendAvailableAtMillis = nowMillis + RESEND_COOLDOWN_MS,
            attemptsRemaining = MAX_ATTEMPTS
        )
    }

    fun verifyOtp(
        flowKey: String,
        enteredCode: String,
        nowMillis: Long = System.currentTimeMillis()
    ): OtpVerifyResult {
        val current = challenges[flowKey] ?: return OtpVerifyResult.Expired
        if (nowMillis > current.expiresAtMillis) {
            challenges.remove(flowKey)
            return OtpVerifyResult.Expired
        }
        if (current.attemptsRemaining <= 0) {
            return OtpVerifyResult.TooManyAttempts
        }
        val cleanInput = enteredCode.trim()
        if (cleanInput.length != 6 || !cleanInput.all { it.isDigit() }) {
            val left = (current.attemptsRemaining - 1).coerceAtLeast(0)
            challenges[flowKey] = current.copy(attemptsRemaining = left)
            return if (left == 0) OtpVerifyResult.TooManyAttempts else OtpVerifyResult.Invalid(left)
        }
        return if (sha256(cleanInput) == current.otpHash) {
            challenges.remove(flowKey)
            OtpVerifyResult.Verified
        } else {
            val left = (current.attemptsRemaining - 1).coerceAtLeast(0)
            challenges[flowKey] = current.copy(attemptsRemaining = left)
            if (left == 0) OtpVerifyResult.TooManyAttempts else OtpVerifyResult.Invalid(left)
        }
    }

    fun generateOtpForTestOrLive(): String {
        return (100000 + secureRandom.nextInt(900000)).toString()
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
