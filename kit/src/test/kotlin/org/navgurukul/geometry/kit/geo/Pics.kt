package org.navgurukul.geometry.kit.geo

import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.navgurukul.geometry.kit.Ella
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** As bench/Host.kt, which can't be used here because :bench builds on this module. */
class Host : ExternalResource() {
    override fun before() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>(); val name = ComponentName(app.packageName, ComponentActivity::class.java.name); val pm = shadowOf(app.packageManager)
        pm.addOrUpdateActivity(ActivityInfo().apply { packageName = name.packageName; this.name = name.className; applicationInfo = app.applicationInfo; exported = true; theme = android.R.style.Theme_Material_Light_NoActionBar })
        pm.addIntentFilterForActivity(name, IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) })
    }
}

/** Puts parts of the kit on a small pretend phone and photographs them into build/shots. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi")
abstract class Pics {
    @get:Rule(order = 0) val host = Host()
    @get:Rule(order = 1) val rule = createComposeRule()
    private var show by mutableStateOf<@Composable () -> Unit>({})
    private var turn by mutableIntStateOf(0)
    private var font by mutableStateOf(1f)
    private var started = false
    protected lateinit var view: View

    fun put(ms: Long = 200, letters: Float = 1f, content: @Composable () -> Unit) { show = content; turn++; font = letters
        if (!started) { started = true; rule.mainClock.autoAdvance = false
            rule.setContent { view = LocalView.current; val d = LocalDensity.current; CompositionLocalProvider(LocalDensity provides Density(d.density, font)) { key(turn) { Box(Modifier.fillMaxSize().background(Ella.bg)) { show() } } } } }
        tick(ms) }
    fun tick(ms: Long = 200) { var left = ms; while (left > 0) { rule.mainClock.advanceTimeBy(minOf(16, left)); left -= 16 }; repeat(2) { rule.waitForIdle(); shadowOf(android.os.Looper.getMainLooper()).idle(); rule.mainClock.advanceTimeByFrame() } }
    fun shoot(name: String) { val b = Bitmap.createBitmap(view.rootView.width, view.rootView.height, Bitmap.Config.ARGB_8888); rule.runOnUiThread { view.rootView.draw(android.graphics.Canvas(b)) }
        val f = File(System.getProperty("shots") ?: "build/shots", "$name.png"); f.parentFile!!.mkdirs(); f.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 90, it) } }
}
