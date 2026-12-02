package com.example.vitrine

import android.view.View
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.vitrine.data.model.AuthResponse
import com.example.vitrine.data.model.AuthUser
import com.example.vitrine.data.model.UserMetadata
import com.example.vitrine.ui.profile.ProfileActivity
import com.example.vitrine.utils.SessionManager
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProfileBackTest {
    @Test
    fun editableProfileShowsAccountDetailsAndBackClosesIt() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val sessions = SessionManager(context)
        assertNull("Use an emulator without a signed-in account", sessions.getSession())
        try {
            val user = AuthUser("profile-test", "profile@example.test", UserMetadata("Test User", "group", "+966555123456"))
            assertTrue(sessions.saveSession(AuthResponse("access", "refresh", 3600, "bearer", user)))

            ActivityScenario.launch(ProfileActivity::class.java).use { scenario ->
                scenario.onActivity { activity ->
                    val name = activity.findViewById<TextInputEditText>(R.id.profile_name)
                    val phone = activity.findViewById<TextInputEditText>(R.id.profile_phone)
                    val email = activity.findViewById<TextView>(R.id.profile_email_value)
                    assertEquals("Test User", name.text.toString())
                    assertEquals("+966555123456", phone.text.toString())
                    assertEquals("profile@example.test", email.text.toString())
                    assertTrue(activity.findViewById<View>(R.id.logout).isShown)

                    name.setText("")
                    assertTrue(activity.findViewById<View>(R.id.profile_save).performClick())
                    val nameLayout = activity.findViewById<TextInputLayout>(R.id.profile_name_layout)
                    assertEquals(activity.getString(R.string.profile_name_required), nameLayout.error)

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
