package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.os.CancellationSignal
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

object NetworkAndNotificationHelper {

    private const val CHANNEL_ID = "student_reminders_channel"
    private const val CLASSROOM_CHANNEL_ID = "classroom_messages_channel"
    private const val OTP_CHANNEL_ID = "otp_verification_channel"

    fun observeDeviceOnline(context: Context): Flow<Boolean> = callbackFlow {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        fun checkNow(): Boolean = runCatching {
            val net = cm.activeNetwork ?: return@runCatching false
            val caps = cm.getNetworkCapabilities(net) ?: return@runCatching false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(true)

        trySend(checkNow())

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(true)
            }

            override fun onLost(network: Network) {
                trySend(checkNow())
            }
        }

        runCatching { cm.registerDefaultNetworkCallback(callback) }
        awaitClose {
            runCatching { cm.unregisterNetworkCallback(callback) }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val reminderChannel = NotificationChannel(
                CHANNEL_ID,
                "Attendance & QR Approvals",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Daily attendance reminders and QR certificate access alerts"
            }
            val classroomChannel = NotificationChannel(
                CLASSROOM_CHANNEL_ID,
                "Classroom Messages & Complaints",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Messages from classroom teachers and anonymous student feedback"
            }
            val otpChannel = NotificationChannel(
                OTP_CHANNEL_ID,
                "OTP Verification Codes",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "One-time verification codes for Educode account security"
            }
            nm.createNotificationChannel(reminderChannel)
            nm.createNotificationChannel(classroomChannel)
            nm.createNotificationChannel(otpChannel)
        }
    }

    fun sendLocalNotification(context: Context, id: Int, title: String, message: String) {
        sendNotificationInternal(context, CHANNEL_ID, id, title, message)
    }

    fun sendClassroomNotification(context: Context, id: Int, title: String, message: String) {
        sendNotificationInternal(context, CLASSROOM_CHANNEL_ID, id, title, message)
    }

    fun sendOtpNotification(context: Context, recipientMasked: String, otpCode: String) {
        sendNotificationInternal(
            context = context,
            channelId = OTP_CHANNEL_ID,
            id = (recipientMasked + System.currentTimeMillis()).hashCode(),
            title = "Educode Verification Code",
            message = "Your 6-digit OTP for $recipientMasked is $otpCode. Valid for 5 minutes. Do not share this code."
        )
    }

    private fun sendNotificationInternal(
        context: Context,
        channelId: String,
        id: Int,
        title: String,
        message: String
    ) {
        ensureNotificationChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        try {
            NotificationManagerCompat.from(context).notify(id, builder.build())
        } catch (_: SecurityException) {
            // Ignored if notification permission was revoked at runtime
        }
    }

    fun canUseBiometric(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        val bm = context.getSystemService(BiometricManager::class.java) ?: return false
        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            bm.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK
            )
        } else {
            @Suppress("DEPRECATION")
            bm.canAuthenticate()
        }
        return result == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun authenticateBiometric(
        context: Context,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onFallbackToPin: () -> Unit
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P || !canUseBiometric(context)) {
            onFallbackToPin()
            return
        }
        val executor = ContextCompat.getMainExecutor(context)
        val prompt = BiometricPrompt.Builder(context)
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButton("Use App PIN", executor) { _, _ ->
                onFallbackToPin()
            }
            .build()

        prompt.authenticate(
            CancellationSignal(),
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    onFallbackToPin()
                }
            }
        )
    }
}
