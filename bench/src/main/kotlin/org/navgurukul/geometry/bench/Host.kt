package org.navgurukul.geometry.bench

import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import androidx.activity.ComponentActivity
import androidx.test.core.app.ApplicationProvider
import org.junit.rules.ExternalResource
import org.robolectric.Shadows.shadowOf

/** Tells the pretend phone about the empty activity that Compose tests draw in. Use with @get:Rule(order = 0), before the compose rule. */
class Host : ExternalResource() {
    override fun before() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>(); val name = ComponentName(app.packageName, ComponentActivity::class.java.name)
        val pm = shadowOf(app.packageManager)
        pm.addOrUpdateActivity(ActivityInfo().apply { packageName = name.packageName; this.name = name.className; applicationInfo = app.applicationInfo; exported = true
            theme = android.R.style.Theme_Material_Light_NoActionBar /* the real app has no title bar either */ })
        pm.addIntentFilterForActivity(name, IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) })
    }
}
