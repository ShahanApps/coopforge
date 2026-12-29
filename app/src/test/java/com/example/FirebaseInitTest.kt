package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ai.configureAppCheck
import com.example.ai.ensureFirebaseInitialized
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.ai.ai
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FirebaseInitTest {

    @Test
    fun `verify FirebaseOptions, ensureFirebaseInitialized, and Firebase ai`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val options = FirebaseOptions.fromResource(context)
        assertNotNull("Expected FirebaseOptions.fromResource to succeed", options)
        assertEquals(
            context.getString(R.string.google_app_id),
            options!!.applicationId
        )

        val app = ensureFirebaseInitialized(context)
        assertNotNull("Expected ensureFirebaseInitialized to return default app", app)
        assertEquals(FirebaseApp.DEFAULT_APP_NAME, app!!.name)

        configureAppCheck(context, null)
        assertTrue("Expected default FirebaseApp registered", FirebaseApp.getApps(context).isNotEmpty())
        assertNotNull("Expected Firebase.ai(app) instance", Firebase.ai(app = app))
    }
}
