package org.navgurukul.geometry

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowChoreographer
import java.time.Duration

/** The real activity on the app's own clock: it opens, Ella moves, and a while after the last touch nothing moves any more until someone comes back. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi")
class RestTest {
    @Before fun ourClock() { MainActivity.rests = true; ShadowChoreographer.setFrameDelay(Duration.ofMillis(16)) }
    @After fun back() { ShadowChoreographer.reset() }

    /** A phone in dark mode: the clock is white over the purple door, and dark over the pale rooms behind it. */
    @Config(qualifiers = "w360dp-h740dp-night-xhdpi")
    @Test fun theClockCanBeReadOnEveryGround() { ActivityScenario.launch(MainActivity::class.java).use { s -> ShadowChoreographer.setPaused(true); fun run() = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500))
            fun dark(): Boolean { var out = false; s.onActivity { out = androidx.core.view.WindowCompat.getInsetsController(it.window, it.window.decorView).isAppearanceLightStatusBars }; return out }
            run(); assertFalse(dark()); s.onActivity { it.onUserInteraction(); ViewModelProvider(it)[Held::class.java].brain.onward() }; run(); assertTrue(dark()); s.onActivity { ViewModelProvider(it)[Held::class.java].brain.go(Place.Sky) }; run(); assertFalse(dark()) } }

    @Test fun nothingMovesForEver() {
        fun run(ms: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))
        // Launching waits until nothing moves, so that it comes back at all is the first proof.
        ActivityScenario.launch(MainActivity::class.java).use { s -> ShadowChoreographer.setPaused(true)
            fun picture(): IntArray { var out = IntArray(0); s.onActivity { a -> val v = a.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(Canvas(b)); out = IntArray(v.width * v.height); b.getPixels(out, 0, v.width, 0, 0, v.width, v.height) }; return out }
            fun moves() = (1..6).count { val was = picture(); run(400); !was.contentEquals(picture()) }
            run(600); assertTrue("something is drawn", picture().toSet().size > 20)
            s.onActivity { it.onUserInteraction(); ViewModelProvider(it)[Held::class.java].brain.onward() }; run(600); assertTrue("Ella is alive", moves() >= 3)
            run(16_000); assertEquals("and rests", 0, moves())
            s.onActivity { it.onUserInteraction() }; run(100); assertTrue("until a touch", moves() >= 3) }
    }
}
