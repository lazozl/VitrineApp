package com.example.vitrine

import android.view.View
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.vitrine.data.model.AuthResponse
import com.example.vitrine.data.model.AuthUser
import com.example.vitrine.utils.SessionManager
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TeamNavigationTest {
    @Test
    fun searchAndFavoritesAreReachableFromTheMainMenu() {
        val sessions = SessionManager(InstrumentationRegistry.getInstrumentation().targetContext)
        assertNull("Use an emulator without a signed-in account", sessions.getSession())
        try {
            val user = AuthUser("navigation-test", "navigation@example.test", null)
            assertTrue(sessions.saveSession(AuthResponse("access", "refresh", 3600, "bearer", user)))
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                scenario.onActivity { activity ->
                    assertTrue(activity.findViewById<View>(R.id.open_search).performClick())
                }
                scenario.onActivity { activity ->
                    assertTrue(activity.findViewById<View>(R.id.etSearchQuery).isShown)
                    assertTrue(activity.findViewById<View>(R.id.btnSearchBack).performClick())
                }
                scenario.onActivity { activity ->
                    assertTrue(activity.findViewById<View>(R.id.main_menu).isShown)
                    assertTrue(activity.findViewById<View>(R.id.open_favorites).performClick())
                }
                scenario.onActivity { activity ->
                    assertTrue(activity.findViewById<View>(R.id.tvFavoritesTitle).isShown)
                    assertTrue(activity.findViewById<View>(R.id.btnFavoritesBack).performClick())
                }
                scenario.onActivity { activity ->
                    assertTrue(activity.findViewById<View>(R.id.main_menu).isShown)
                }
            }
        } finally {
            sessions.clearSession()
        }
    }
}
