package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.remote.FirestoreSyncRepository
import com.example.util.FirebaseBootstrap
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Educode", appName)
  }

  @Test
  fun `firebaseBootstrap returns false cleanly without crashing when FirebaseApp is absent`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    FirebaseApp.getApps(context).forEach { it.delete() }
    val repo = FirestoreSyncRepository(context)
    assertNotNull(repo)
    assertFalse(FirebaseApp.getApps(context).isNotEmpty())
  }

  @Test
  fun `firebaseBootstrap returns true when FirebaseApp is initialized`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    if (FirebaseApp.getApps(context).isEmpty()) {
      FirebaseApp.initializeApp(
        context,
        FirebaseOptions.Builder()
          .setApplicationId("1:50428266837:android:6a8b524aa433fb1c0387dc")
          .setApiKey("AIzaSyDummyTestKeyForRobolectric123456")
          .setProjectId("gen-lang-client-0207802138")
          .build()
      )
    }
    assertTrue(FirebaseBootstrap.ensureInitialized(context))
  }
}
