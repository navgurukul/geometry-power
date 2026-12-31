package org.navgurukul.geometry.kit

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.BasicText
import org.navgurukul.geometry.kit.geo.Geo
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

/** 'Quoted' words show bold and coloured with the quote marks hidden, as in all our apps. Apostrophes inside words are left alone. */
fun quoted(text: String, color: Color = Ella.purpleDark): AnnotatedString = buildAnnotatedString {
    var at = 0
    for (m in Regex("(?<![\\p{L}\\d])'((?:[^']|(?<=\\p{L})'(?=\\p{L}))+)'(?!\\p{L})").findAll(text)) { append(text.substring(at, m.range.first)); withStyle(SpanStyle(color = color, fontWeight = FontWeight.Bold)) { append(m.groupValues[1]) }; at = m.range.last + 1 }
    append(text.substring(at))
}

/** Something the app says: short, plain, one or two sentences. Signs such as ∠ △ ∥ ⟂ √ are drawn by [Geo]. */
@Composable
fun Say(text: String, modifier: Modifier = Modifier, style: TextStyle = sans(18.sp, weight = FontWeight.SemiBold), glow: Color = Ella.purpleDark) = Geo(quoted(text, glow), modifier, style)

/** Buttons side by side, or one under the other when their words do not fit in one line. */
@OptIn(ExperimentalLayoutApi::class)
@Composable fun Buttons(modifier: Modifier = Modifier, content: @Composable () -> Unit) = FlowRow(modifier, Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(10.dp, Alignment.CenterVertically), Alignment.CenterVertically) { content() }

/** A soft card. */
@Composable
fun Sheet(modifier: Modifier = Modifier, color: Color = Ella.white, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.fillMaxWidth().background(color, RoundedCornerShape(24.dp)).padding(16.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally, content)

/**
 * Keys for typing maths, so no phone keyboard is needed. [keys] is rows of keys split by spaces; "del" rubs out one mark.
 * Signs are easy to tell apart: − is wide, × has a tinted key, and letters are slanted.
 */
@Composable
fun MathKeys(value: String, onValue: (String) -> Unit, modifier: Modifier = Modifier, keys: List<String> = NUMBER_KEYS, max: Int = 24) {
    Column(modifier.fillMaxWidth(), Arrangement.spacedBy(7.dp)) {
        keys.forEach { row -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(7.dp)) {
            row.split(' ').forEach { k ->
                val sign = !k[0].isDigit()
                Press({ onValue(if (k == "del") value.dropLast(1) else typed(value, k, max)) }, Modifier.weight(1f).height(50.dp).semantics { contentDescription = SAID[k] ?: k }, color = if (sign) Ella.lilac else Ella.white, shape = RoundedCornerShape(16.dp)) {
                    if (k in "√π°") Geo(k, style = display(24.sp)) else if (k[0].isLetter() && k != "del") MathView(k, size = 24.sp) else if (k == "²") Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(15.dp).border(1.5.dp, Ella.muted, RoundedCornerShape(4.dp))); T("²", display(24.sp)) } else T(if (k == "del") "⌫" else k, display(24.sp))
                }
            } } }
    }
}
/** What the line says after one more key. A 0 in front of a whole number goes away, so nobody is marked wrong for 07. */
internal fun typed(value: String, key: String, max: Int): String {
    val lone = value.endsWith("0") && value.dropLast(1).lastOrNull().let { it == null || !it.isDigit() && it != '.' }
    val next = if (lone && key[0].isDigit()) value.dropLast(1) + key else value + key
    return if (next.length <= max) next else value
}
private val SAID = mapOf("²" to "squared", "del" to "rub out", "−" to "minus", "+" to "plus", "×" to "times", "/" to "over", "=" to "equals", "^" to "to the power")
val NUMBER_KEYS = listOf("1 2 3 4 5", "6 7 8 9 0", "− / del")
/** Whole numbers, above or below zero. */
val SIGNED_KEYS = listOf("1 2 3 4 5", "6 7 8 9 0", "− del")
val ALGEBRA_KEYS = listOf("1 2 3 4 5", "6 7 8 9 0", "x + − × /", "( ) ² ^ = del")

/** The line a learner is writing, drawn as maths when it can be read and as typed until then. */
@Composable
fun Written(value: String, modifier: Modifier = Modifier, empty: String = "?") = Box(modifier.heightIn(min = 60.dp).background(Ella.white, RoundedCornerShape(18.dp)).padding(horizontal = 18.dp, vertical = 10.dp)
    .clearAndSetSemantics { contentDescription = if (value.isEmpty()) "Nothing written yet" else "You wrote $value" }, Alignment.Center) {
    if (value.isEmpty()) T(empty, display(28.sp, Ella.muted)) else if (value.any { it in "√π°" }) Geo(value, style = display(28.sp)) else MathView(value, size = 28.sp)
}

/** Hints open one at a time and never hold the answer. [onOpen] gets how many are open now, for stage.answered(hints = …). */
@Composable
fun Hints(hints: List<String>, open: Int, onOpen: (Int) -> Unit, modifier: Modifier = Modifier) = Column(modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
    hints.take(open).forEach { Sheet(color = Ella.sunWash) { Say(it, style = sans(16.sp)) } }
    if (open < hints.size) QuietButton(if (open == 0) "Give me a nudge" else "One more nudge", { onOpen(open + 1) })
}

/** Asks how sure someone is before they see the answer. Gives 0.35, 0.65 or 0.95 for stage.answered(sure = …). */
@Composable
fun HowSure(modifier: Modifier = Modifier, onPick: (Double) -> Unit) = Row(modifier, Arrangement.spacedBy(8.dp)) {
    listOf("A guess" to 0.35, "Maybe" to 0.65, "Sure" to 0.95).forEach { (t, v) -> QuietButton(t, { onPick(v) }) }
}

/** Small sounds made on the phone. Silent when the learner turned sound off or audio isn't there. */
class Sounds(val on: Boolean) {
    /** A soft plucked note. Middle C is 261.6. */
    fun note(hz: Double, ms: Int = 260, loud: Float = 0.35f) { if (on) play(ms) { t -> sin(2 * PI * hz * t) * exp(-6.0 * t) * loud + sin(4 * PI * hz * t) * exp(-9.0 * t) * loud * 0.3 } }
    fun pop() { if (on) play(90) { t -> sin(2 * PI * (420 + 2600 * t) * t) * exp(-34.0 * t) * 0.4 } }
    fun thud() { if (on) play(160) { t -> sin(2 * PI * 95 * t) * exp(-22.0 * t) * 0.6 } }
    fun good() { note(523.3, 200, 0.22f); note(784.0, 340, 0.2f) }
    /** Two drums struck [apartMs] milliseconds apart, the second one first when below 0. One piece of sound holds both, so the gap is exact, to a twentieth of a millisecond. [first] and [second] are their notes in hertz. */
    fun strikes(apartMs: Double, first: Double = 170.0, second: Double = 230.0) { if (on) speaker(twoStrikes(apartMs, first, second)) }

    private fun play(ms: Int, wave: (Double) -> Double) = speaker(sampled(ms, wave))
    /** Where every sound ends up. Tests listen here. */
    internal var speaker: (ShortArray) -> Unit = ::send
    private fun send(b: ShortArray) {
        try {
            val n = b.size
            val t = AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build())
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(n * 2).setTransferMode(AudioTrack.MODE_STATIC).build()
            t.write(b, 0, n)
            t.setNotificationMarkerPosition(n - 1)
            t.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener { override fun onMarkerReached(x: AudioTrack) { x.release() }; override fun onPeriodicNotification(x: AudioTrack) = Unit })
            t.play()
        } catch (_: RuntimeException) { /* no audio here: the picture carries everything */ }
    }
    internal companion object { const val RATE = 22050
        fun sampled(ms: Int, wave: (Double) -> Double): ShortArray { val n = RATE * ms / 1000; return ShortArray(n) { (wave(it.toDouble() / RATE).coerceIn(-1.0, 1.0) * 32000 * minOf(1.0, (n - it) / 200.0)).toInt().toShort() } }
        /** A drum: a low note that dies away, and the short knock of the stick, which lets an ear tell a few milliseconds. */
        private fun drum(hz: Double, t: Double) = if (t < 0) 0.0 else sin(2 * PI * hz * t) * exp(-16.0 * t) * 0.36 + sin(2 * PI * 5.3 * hz * t) * exp(-170.0 * t) * 0.12
        fun twoStrikes(apartMs: Double, first: Double, second: Double): ShortArray { val gap = (if (apartMs.isFinite()) apartMs else 0.0).coerceIn(-2000.0, 2000.0) / 1000; return sampled((280 + 1000 * abs(gap)).toInt()) { t -> drum(first, t + minOf(gap, 0.0)) + drum(second, t - maxOf(gap, 0.0)) } } }
}
val LocalSounds = compositionLocalOf { Sounds(false) }

/** A light tap you can feel when something clicks into place. */
@Composable fun rememberBuzz(): () -> Unit { val h = LocalHapticFeedback.current; return remember(h) { { h.performHapticFeedback(HapticFeedbackType.TextHandleMove) } } }
