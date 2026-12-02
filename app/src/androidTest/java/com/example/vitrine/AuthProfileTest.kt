package com.example.vitrine

import android.view.View
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.vitrine.data.api.ApiClient
import com.example.vitrine.data.api.SupabaseConfig
import com.example.vitrine.data.model.AuthResponse
import com.example.vitrine.data.model.AuthUser
import com.example.vitrine.data.model.LoginRequest
import com.example.vitrine.data.model.UserMetadata
import com.example.vitrine.ui.profile.ProfileActivity
import com.example.vitrine.utils.SessionManager
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AuthProfileTest {
    private val sessions = SessionManager(InstrumentationRegistry.getInstrumentation().targetContext)

    @Test
    fun locallyExpiredAccessTokenIsRenewedBySupabase(): Unit = runBlocking {
        assumeTrue(InstrumentationRegistry.getArguments().getString("runLiveAuth") == "true")
        assertNull("Use an emulator without a signed-in account", sessions.getSession())
        try {
            withTimeout(30_000) {
                val login = ApiClient.service.login(
                    LoginRequest(SupabaseConfig.DEFAULT_TEST_EMAIL, SupabaseConfig.DEFAULT_TEST_PASSWORD),
                )
                assertTrue("Test login returned HTTP ${login.code()}", login.isSuccessful)
                val auth = checkNotNull(login.body())
                assertTrue(sessions.saveSession(auth.copy(expiresIn = 1)))
                delay(1_200)
                assertNull("The app still considers the access token usable", sessions.getAccessToken())
                assertTrue("Supabase refresh failed", sessions.refreshSession())

                val refreshed = checkNotNull(sessions.getSession())
                assertEquals(auth.user?.id, refreshed.userId)
                assertNotEquals(auth.accessToken, refreshed.accessToken)
                assertTrue(refreshed.expiresAt > System.currentTimeMillis())
                val products = ApiClient.service.getProducts("Bearer ${refreshed.accessToken}")
                assertTrue("Authenticated read returned HTTP ${products.code()}", products.isSuccessful)
            }
        } finally {
            sessions.clearSession()
        }
    }

    @Test
    fun profileDisplaysUpdatedMetadataAndValidatesInput(): Unit = runBlocking {
        assertNull("Use an emulator without a signed-in account", sessions.getSession())
        val user = AuthUser("profile-test", "profile@example.test", UserMetadata("Original Name", "group"))
        try {
            assertTrue(sessions.saveSession(AuthResponse("access", "refresh", 3600, "bearer", user)))
            val originalSession = checkNotNull(sessions.getSession())
            val updatedMetadata = UserMetadata("Updated Name", "ignored", "+966555123456")
            assertTrue(sessions.updateProfile(user.copy(userMetadata = updatedMetadata)))
            assertEquals(
                originalSession.copy(fullName = "Updated Name", phone = "+966555123456"),
                sessions.getSession(),
            )

            ActivityScenario.launch(ProfileActivity::class.java).use { scenario ->
                scenario.onActivity { activity ->
                    val name = activity.findViewById<TextInputEditText>(R.id.profile_name)
                    val phone = activity.findViewById<TextInputEditText>(R.id.profile_phone)
                    val email = activity.findViewById<TextView>(R.id.profile_email_value)
                    val save = activity.findViewById<View>(R.id.profile_save)
                    assertEquals("Updated Name", name.text.toString())
                    assertEquals("+966555123456", phone.text.toString())
                    assertEquals("profile@example.test", email.text.toString())

                    name.setText("")
                    save.performClick()
                    val nameLayout = activity.findViewById<TextInputLayout>(R.id.profile_name_layout)
                    assertEquals(activity.getString(R.string.profile_name_required), nameLayout.error)
                    name.setText("Updated Name")
                    phone.setText("12")
                    save.performClick()
                    val phoneLayout = activity.findViewById<TextInputLayout>(R.id.profile_phone_layout)
                    assertEquals(activity.getString(R.string.profile_phone_invalid), phoneLayout.error)

                    val toolbar = activity.findViewById<View>(R.id.profile_toolbar)
                    val matches = arrayListOf<View>()
                    toolbar.findViewsWithText(
                        matches,
                        activity.getString(R.string.profile_back),
                        View.FIND_VIEWS_WITH_CONTENT_DESCRIPTION,
                    )
                    val back = matches.single()
                    assertTrue(back.isShown)
                    assertTrue(back.performClick())
                    assertTrue(activity.isFinishing)
                }
            }
            assertEquals(user.id, sessions.getSession()?.userId)
        } finally {
            sessions.clearSession()
        }
    }
}
