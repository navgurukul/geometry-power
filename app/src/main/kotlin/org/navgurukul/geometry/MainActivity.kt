package org.navgurukul.geometry

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.InfiniteAnimationPolicy
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.navgurukul.geometry.ui.App
import org.navgurukul.geometry.ui.Phone
import java.io.File
import java.io.IOException

class Held : ViewModel() { lateinit var brain: Brain; val ready get() = ::brain.isInitialized }

class MainActivity : ComponentActivity(), Phone {
    private lateinit var brain: Brain
    /** Whatever goes wrong with a file, the learner hears about it: a copy they only think they have is worse than none. */
    private fun tried(orElse: String, f: () -> Unit) = try { f() } catch (_: IOException) { brain.tell(orElse) } catch (_: RuntimeException) { brain.tell(orElse) }
    private val save = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { u -> if (u != null) tried(NOT_SAVED) {
        (contentResolver.openOutputStream(u, "wt") ?: throw IOException()).use { it.write(brain.backup().toByteArray()) }; brain.tell("Your copy is saved. Keep it somewhere safe.") } }
    private val open = registerForActivityResult(ActivityResultContracts.OpenDocument()) { u -> if (u != null) tried(NOT_OPENED) {
        val t = (contentResolver.openInputStream(u) ?: throw IOException()).use { it.readBytes() }; brain.restore(if (t.size < 5_000_000) String(t) else "") } }
    private val rest = Rest()

    @OptIn(ExperimentalComposeUiApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The app is light whatever the phone's own theme is, so the clock and the battery must stay dark on it. App turns them white over the door and the night sky.
        enableEdgeToEdge(SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { false }, SystemBarStyle.auto(Color.argb(0xE6, 255, 255, 255), Color.argb(0x80, 27, 27, 27)) { false })
        val held = ViewModelProvider(this)[Held::class.java]
        if (!held.ready) held.brain = Brain(AllTopics.list, Store(applicationContext))
        brain = held.brain
        val still = Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        setContent(if (rests) window.decorView.createLifecycleAwareWindowRecomposer(rest, lifecycle) else null) { App(brain, this, still) }
    }
    override fun onUserInteraction() { super.onUserInteraction(); rest.stir(lifecycleScope) }
    override fun onResume() { super.onResume(); rest.stir(lifecycleScope) }

    override fun onStart() { super.onStart(); brain.back() }
    override fun onStop() { if (!isChangingConfigurations) brain.left(); super.onStop() }

    private fun go(i: Intent) = try { startActivity(i); true } catch (_: ActivityNotFoundException) { false }
    override fun shareRule(words: String, symbols: String) { ShareCard.share(this, Card("A rule I found", listOf(words, symbols).filter { it.isNotBlank() }), "$words\nI found this in Geometry Power, a free app:", whatsApp = false) }
    override fun shareLog() { tried("The file could not be made. The phone may be full.") {
        val f = File(cacheDir, "share").apply { mkdirs() }.let { File(it, "geometry-power-learning-log.txt") }; f.writeText(brain.logToShare())
        val u = FileProvider.getUriForFile(this, "$packageName.share", f)
        go(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_STREAM, u).putExtra(Intent.EXTRA_EMAIL, arrayOf(getString(R.string.log_email))).putExtra(Intent.EXTRA_SUBJECT, "Geometry Power learning log").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION).apply { clipData = android.content.ClipData.newRawUri("", u) }, null))
    } }
    override fun saveBackup() { tried(NOT_SAVED) { save.launch("geometry-power.json") } }
    override fun openBackup() { tried(NOT_OPENED) { open.launch(arrayOf("application/json", "text/*", "application/octet-stream")) } }
    override fun rate() { go(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName"))) || go(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$packageName"))) }
    override fun privacy() { go(Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.privacy_url)))) }
    override fun moreApps() { go(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/search?q=pub:NavGurukul&c=apps"))) }

    internal companion object {
        /** Tests that drive the clock themselves switch this off. */
        var rests = true
        const val NOT_SAVED = "The copy could not be saved. Try another folder."
        const val NOT_OPENED = "That file could not be opened. Nothing here has changed."
    }
}

/** Lets motion that never ends, such as Ella's breathing and blinking, stop a while after the last touch. A phone left on a table is then not drawing for ever. */
class Rest(private val after: Long = 15_000) : InfiniteAnimationPolicy {
    private val awake = MutableStateFlow(true); private var nap: Job? = null
    val asleep get() = !awake.value
    override suspend fun <R> onInfiniteOperation(block: suspend () -> R): R { awake.first { it }; return block() }
    fun stir(scope: CoroutineScope) { awake.value = true; nap?.cancel(); nap = scope.launch { delay(after); awake.value = false } }
}
