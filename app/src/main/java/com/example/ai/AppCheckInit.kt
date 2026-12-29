package com.example.ai

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

private val firebaseInitLock = Any()

@Volatile
private var appCheckConfiguredForKey: String? = null

private fun resolveStringResource(context: Context, name: String): String? {
    val res = context.resources
    val candidatePackages = listOf(
        context.packageName,
        BuildConfig.APPLICATION_ID,
        "com.example"
    ).distinct()

    for (pkg in candidatePackages) {
        val id = runCatching { res.getIdentifier(name, "string", pkg) }.getOrDefault(0)
        if (id != 0) {
            val value = runCatching { context.getString(id) }.getOrNull()
            if (!value.isNullOrBlank()) return value
        }
    }

    // Fallback to generated R.string field lookup (compile-safe even if google-services.json is absent).
    val reflectedId = runCatching { R.string::class.java.getField(name).getInt(null) }.getOrDefault(0)
    if (reflectedId != 0) {
        val value = runCatching { context.getString(reflectedId) }.getOrNull()
        if (!value.isNullOrBlank()) return value
    }

    return null
}

private fun buildFirebaseOptionsFallback(context: Context): FirebaseOptions? {
    val appId = resolveStringResource(context, "google_app_id") ?: return null
    val apiKey = resolveStringResource(context, "google_api_key") ?: return null

    val builder = FirebaseOptions.Builder()
        .setApplicationId(appId)
        .setApiKey(apiKey)

    resolveStringResource(context, "project_id")?.let(builder::setProjectId)
    resolveStringResource(context, "gcm_defaultSenderId")?.let(builder::setGcmSenderId)
    resolveStringResource(context, "google_storage_bucket")?.let(builder::setStorageBucket)
    resolveStringResource(context, "firebase_database_url")?.let(builder::setDatabaseUrl)

    return builder.build()
}

fun ensureFirebaseInitialized(context: Context): FirebaseApp? = synchronized(firebaseInitLock) {
    val appContext = context.applicationContext ?: context
    FirebaseApp.getApps(appContext)
        .firstOrNull { it.name == FirebaseApp.DEFAULT_APP_NAME }
        ?.let { return it }

    val fromProvider = try {
        FirebaseApp.initializeApp(appContext)
    } catch (e: Exception) {
        Log.e(TAG, "FirebaseApp.initializeApp(context) threw an exception", e)
        null
    }
    if (fromProvider != null) return fromProvider

    val fallbackOptions = buildFirebaseOptionsFallback(appContext)
    if (fallbackOptions == null) {
        Log.e(
            TAG,
            "Firebase options are missing from this build (google_app_id/google_api_key not found in package ${appContext.packageName}). " +
                "Ensure app/google-services.json was present when building this APK."
        )
        return null
    }

    return try {
        FirebaseApp.initializeApp(appContext, fallbackOptions).also {
            Log.i(TAG, "Initialized default FirebaseApp via direct resource fallback.")
        }
    } catch (e: Exception) {
        Log.e(TAG, "Fallback FirebaseApp.initializeApp(context, options) failed", e)
        null
    }
}

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        val firebaseApp = ensureFirebaseInitialized(context)
        if (firebaseApp == null) {
            Log.e(TAG, "Skipping App Check setup because default FirebaseApp could not be initialized.")
            return
        }

        val appCheck = FirebaseAppCheck.getInstance(firebaseApp)
        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = firebaseApp.persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // Synchronous commit() ensures the secret is written before DebugAppCheckProviderFactory reads it.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(TAG, "No debug token found in Intent extra.")
            }

            if (appCheckConfiguredForKey != firebaseApp.persistenceKey) {
                appCheck.installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                appCheckConfiguredForKey = firebaseApp.persistenceKey
                Log.d(TAG, "DebugAppCheckProviderFactory installed.")
            }
        } else {
            val siteKey = resolveStringResource(context, RECAPTCHA_SITE_KEY_RES)
            if (!siteKey.isNullOrBlank()) {
                if (appCheckConfiguredForKey != firebaseApp.persistenceKey) {
                    appCheck.installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    appCheckConfiguredForKey = firebaseApp.persistenceKey
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                }
            } else {
                Log.e(TAG, "recaptcha_site_key string resource not found or blank.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
