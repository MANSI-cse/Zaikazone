package com.zaikazone

import android.content.Context
import android.widget.Toast
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth

object FirebaseInitializer {
    fun ensureConfigured(context: Context): Boolean {
        if (FirebaseApp.getApps(context).isNotEmpty()) return true
        val apiKey = BuildConfig.FIREBASE_API_KEY
        val appId = BuildConfig.FIREBASE_APP_ID
        val projectId = BuildConfig.FIREBASE_PROJECT_ID
        if (apiKey.isBlank() || appId.isBlank() || projectId.isBlank()) {
            Toast.makeText(
                context,
                "Firebase is not configured. See android/README.md.",
                Toast.LENGTH_LONG
            ).show()
            return false
        }
        FirebaseApp.initializeApp(
            context,
            FirebaseOptions.Builder()
                .setApiKey(apiKey)
                .setApplicationId(appId)
                .setProjectId(projectId)
                .build()
        )
        return FirebaseAuth.getInstance().app.name.isNotEmpty()
    }
}
