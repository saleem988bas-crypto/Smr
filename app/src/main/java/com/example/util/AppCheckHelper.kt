package com.example.util

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

object AppCheckHelper {
    private const val TAG = "AppCheckHelper"

    fun configureAppCheck(context: Context, intent: Intent?) {
        try {
            val firebaseAppCheck = Firebase.appCheck
            intent?.getStringExtra("FIREBASE_APPCHECK_DEBUG_TOKEN")?.let { token ->
                context.getSharedPreferences("com.google.firebase.appcheck.debug.SHARED_PREFS", Context.MODE_PRIVATE)
                    .edit()
                    .putString("debug_token", token)
                    .commit()
            }
            firebaseAppCheck.installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(TAG, "Initialized App Check Provider successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize App Check", e)
        }
    }
}
