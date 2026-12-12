package com.example.util

import android.content.Context
import com.google.firebase.FirebaseApp

object FirebaseBootstrap {
    fun ensureInitialized(context: Context): Boolean {
        val appContext = context.applicationContext
        if (FirebaseApp.getApps(appContext).isNotEmpty()) return true
        return runCatching {
            FirebaseApp.initializeApp(appContext) != null
        }.getOrDefault(false)
    }
}
