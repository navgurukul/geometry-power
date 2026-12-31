package org.navgurukul.geometry

import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onRoot
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Opens the app's first screen under Robolectric: no emulator, runs with the other unit tests.
 * Catches the "crashes on launch" and "first screen throws" kind of bug on every push.
 * It does not replace a check on a real phone: Firebase Test Lab does that before production.
 * Org rule (navgurukul app-playbook): every app keeps this test. If the first screen needs something Robolectric
 * can't run (a bound service, Play services, a native library, a WebView), stub that part here; never delete the test.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class LaunchSmokeTest {
    /** The test moves the clock. On the pretend phone's own clock, launching never returns: Ella blinks for ever, with no time between frames. */
    @get:Rule val compose = createEmptyComposeRule()

    @Test fun firstScreenOpensAndDraws() {
        compose.mainClock.autoAdvance = false; MainActivity.rests = false // RestTest opens the same screen with the app's own clock.
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            compose.mainClock.advanceTimeBy(1000)
            assertEquals(Lifecycle.State.RESUMED, scenario.state)
            compose.onRoot().assertExists()
            scenario.onActivity { assertFalse(it.isFinishing) }
        }
    }
}
