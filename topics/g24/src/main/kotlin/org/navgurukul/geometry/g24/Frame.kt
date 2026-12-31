package org.navgurukul.geometry.g24

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role as Kind
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job as Work
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.latest
import org.navgurukul.geometry.kit.sans
import kotlin.math.max
import kotlin.math.min

// The colours of each place, the frame round every screen, its buttons and keys, and time.

/** One place's colours: sky from top to bottom, the floor its buttons stand on, ink for words, a colour for lit words, the main button. */
internal class Tone(val top: Color, val mid: Color, val low: Color, val floor: Color, val ink: Color, val glow: Color, val key: Color, val keyInk: Color) {
    val sky = Brush.verticalGradient(0f to top, 0.45f to mid, 1f to low); val dark = ink.red > 0.6f; val soft = ink.copy(alpha = 0.84f) }
internal object Hue {
    /** A green hillside under monsoon cloud. */ val hill = Tone(Color(0xFFDCE6EE), Color(0xFFC3DAD9), Color(0xFF8FC29C), Color(0xFF3E7D46), Color(0xFF14283A), Color(0xFFB0204A), Color(0xFFF2B632), Color(0xFF2B1C00))
    /** A builder's level: charcoal and lime. */ val level = Tone(Color(0xFF2A2F33), Color(0xFF23282B), Color(0xFF1C2023), Color(0xFF15181A), Color(0xFFF4F7EE), Color(0xFFCDF24E), Color(0xFFCDF24E), Color(0xFF1D2600))
    /** A grove of palms at noon. */ val grove = Tone(Color(0xFFBFEDF2), Color(0xFFD8F3EC), Color(0xFFF3F6D6), Color(0xFF7DBE54), Color(0xFF0B3340), Color(0xFFB12A12), Color(0xFF0C6B78), Color.White)
    /** Palm-leaf pages and indigo. */ val leaf = Tone(Color(0xFFF8EBCD), Color(0xFFF1DDB2), Color(0xFFE6C78E), Color(0xFFD9B272), Color(0xFF3A230C), Color(0xFF7A1F5C), Color(0xFF2F3C96), Color.White)
    /** A courtyard of red clay. */ val court = Tone(Color(0xFF93402A), Color(0xFF84371F), Color(0xFF742D1A), Color(0xFF5E2213), Color(0xFFFFF5E9), Color(0xFFFFE08A), Color(0xFFFFE9BF), Color(0xFF5E2213))
    /** Coloured paper on a pale table. */ val fold = Tone(Color(0xFFEAF1FA), Color(0xFFDCE7F5), Color(0xFFC9D9EE), Color(0xFFBACDE8), Color(0xFF1B2340), Color(0xFFB3165F), Color(0xFFC01C6B), Color.White)
    /** A gorge at dusk, water shining. */ val gorge = Tone(Color(0xFF3B3566), Color(0xFF26406A), Color(0xFF14414F), Color(0xFF0C2A36), Color(0xFFF2FAFF), Color(0xFFFFD166), Color(0xFF55D6EA), Color(0xFF06262C))
    /** A fair in the evening. */ val fair = Tone(Color(0xFF43204F), Color(0xFF6B2F5E), Color(0xFFB4566A), Color(0xFF3A1B3F), Color(0xFFFFF3EC), Color(0xFFFFD37A), Color(0xFFFFB454), Color(0xFF38140B))

    /** Up (thread, opposite), along (ground, adjacent) and the slope (pole, hypotenuse): the same three colours everywhere, darker on light ground and lighter on dark. */
    val up = Color(0xFFBE1E4E); val along = Color(0xFF1C5FB0); val slope = Color(0xFF9A6206); val upLit = Color(0xFFFF9DB4); val alongLit = Color(0xFF9AD0FF); val slopeLit = Color(0xFFFFD774)
    val red = Color(0xFFE23A2E); val cane = Color(0xFFE2B04A); val caneDark = Color(0xFF6E4712); val caneLit = Color(0xFFF9DD92); val card = Color(0xFFFFFCF2); val night = Color(0xFF14202B); val stone = Color(0xFF66717A); val water = Color(0xFF55D6EA)
    fun of(r: Role, dark: Boolean) = when (r) { Role.OPP -> if (dark) upLit else up; Role.ADJ -> if (dark) alongLit else along; Role.HYP -> if (dark) slopeLit else slope }
}

// ------------------------------------------------------------------------------------------------ for tests

internal val Shown = SemanticsPropertyKey<Any>("g24")
/** What a scene shows, for tests: [at] turns a place of the scene into pixels of the node tagged "scene". */
internal class Seen(val beat: String, val at: (P) -> Offset, val what: Any? = null, val more: Any? = null)
internal fun SemanticsPropertyReceiver.shows(x: Any) { this[Shown] = x }

// ------------------------------------------------------------------------------------------------ the frame

/** Words above on the sky, the scene in the middle, buttons below on the floor. The scene takes what is left; if that is less than [least] dp, everything scrolls. [pads]: the least height of the buttons' part, so the scene does not jump from step to step. */
@Composable
internal fun Place(t: Tone, say: String, under: String = "", least: Int = 230, pads: Int = 0, pad: @Composable ColumnScope.() -> Unit, scene: @Composable BoxScope.(Size) -> Unit) {
    val font = LocalDensity.current.fontScale
    Layout({
        Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 4.dp).heightIn(min = (76 * font).dp).testTag("words").semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(3.dp, Alignment.CenterVertically)) {
            Say(knit(say), style = sans(19.sp, t.ink, FontWeight.SemiBold), glow = t.glow)
            if (under.isNotEmpty()) Say(knit(under), style = sans(16.sp, t.soft), glow = t.glow) }
        BoxWithConstraints(Modifier.fillMaxSize(), Alignment.TopStart) { scene(Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())) }
        Column(Modifier.fillMaxWidth().background(t.floor).heightIn(min = pads.dp).padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 14.dp), Arrangement.spacedBy(9.dp, Alignment.Bottom), Alignment.CenterHorizontally, pad)
    }, Modifier.fillMaxSize().background(t.sky).verticalScroll(rememberScrollState())) { items, c ->
        val free = c.copy(minHeight = 0); val words = items[0].measure(free); val keys = items[2].measure(free); val high = max(c.minHeight - words.height - keys.height, least.dp.roundToPx()); val middle = items[1].measure(c.copy(minHeight = high, maxHeight = high))
        layout(c.maxWidth, words.height + high + keys.height) { middle.place(0, words.height); words.place(0, 0); keys.place(0, words.height + high) } }
}

/** The one main action: a length of cane with a ring near each end. */
@Composable internal fun Go(t: Tone, text: String, on: Boolean = true, slim: Boolean = false, onTap: () -> Unit) { val c = if (on) t.key else (if (t.floor.green > 0.35f && !t.dark) Color(0x59FFFFFF) else Color(0x33FFFFFF)); val ring = if (on) lerp(t.key, Color.Black, 0.3f) else Color(0x40000000)
    Press(onTap, Modifier.heightIn(min = 52.dp), c, RoundedCornerShape(12.dp), if (on) ring else Color(0x33000000), 1.5.dp, enabled = on) { Box(Modifier.drawBehind { val edge = (if (slim) 9 else 13).dp.toPx(); for (x in listOf(edge, size.width - edge)) for (d in listOf(-1.8f, 1.8f)) drawLine(ring, Offset(x + d.dp.toPx(), 0f), Offset(x + d.dp.toPx(), size.height), 1.6f.dp.toPx()) }.heightIn(min = 52.dp).padding(horizontal = if (slim) 20.dp else 30.dp, vertical = 9.dp), Alignment.Center) {
        Geo(text, style = display(21.sp, if (on) t.keyInk else if (t.dark || t.floor.red < 0.45f) Color(0xE6FFFFFF) else Color(0xCC14283A))) } } }
/** Something to say or to pick: a paper tag. */
@Composable internal fun Tag(text: String, picked: Boolean = false, on: Boolean = true, size: Int = 17, modifier: Modifier = Modifier, onTap: () -> Unit) = Press(onTap, modifier.heightIn(min = 48.dp), color = if (picked) Color(0xFFFFE9A8) else Hue.card.copy(alpha = if (on) 1f else 0.5f), shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 16.dp, bottomEnd = 16.dp), border = if (picked) Hue.night else Color(0x33000000), borderWidth = if (picked) 2.5.dp else 1.dp, enabled = on) {
    Geo(text, Modifier.padding(horizontal = 14.dp, vertical = 8.dp), sans(size.sp, Hue.night, FontWeight.SemiBold, TextAlign.Center)) }
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Line(gap: Int = 9, content: @Composable () -> Unit) = FlowRow(horizontalArrangement = Arrangement.spacedBy(gap.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) { content() }
/** What the finger has made so far, in numbers that move with it. */
@Composable internal fun Plate(text: String, modifier: Modifier = Modifier, size: Int = 20) = Box(modifier.heightIn(min = 42.dp).widthIn(min = 78.dp).background(Hue.night, RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 5.dp), Alignment.Center) { Geo(text, style = display(size.sp, Color(0xFFFFF7E2), FontWeight.Bold)) }

internal enum class Icon { LESS, MORE, LEFT, RIGHT, UP, DOWN, RISE, FALL }
/** A round button. Holding it repeats, a little faster each time. */
@Composable internal fun Key(says: String, icon: Icon, on: Boolean = true, onTap: () -> Unit) { val tap = latest(onTap); val live = latest(on); var down by remember { mutableStateOf(false) }
    Box(Modifier.size(50.dp).clip(CircleShape).background(if (!on) Hue.card.copy(alpha = 0.4f) else if (down) Color(0xFFFFE08A) else Hue.card, CircleShape).border(1.5.dp, Color(0x44000000), CircleShape).semantics { contentDescription = says; role = Kind.Button; if (on) onClick { tap.f(); true } else disabled() }
        .pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume(); if (!live.f) return@awaitEachGesture; down = true
            try { val quick = withTimeoutOrNull(360) { waitForUpOrCancellation() != null }; if (quick == true || quick == null) tap.f(); var wait = 160L
                if (quick == null) while (live.f) { if (withTimeoutOrNull(wait) { waitForUpOrCancellation(); true } != null) break; tap.f(); wait = (wait * 0.88).toLong().coerceAtLeast(55) } } finally { down = false } } }, Alignment.Center) {
        Canvas(Modifier.size(26.dp)) { icon(icon, Hue.night.copy(alpha = if (on) 1f else 0.4f)) } } }
private fun DrawScope.icon(icon: Icon, c: Color) { val r = size.width * 0.38f; val w = 3.dp.toPx(); fun l(x: Float, y: Float, u: Float, v: Float) = drawLine(c, center + Offset(x, y) * r, center + Offset(u, v) * r, w, StrokeCap.Round)
    fun arrow(dx: Float, dy: Float) { l(-dx, -dy, dx, dy); for (s in listOf(-1f, 1f)) l(dx, dy, dx * 0.3f - s * dy * 0.7f, dy * 0.3f + s * dx * 0.7f) }
    when (icon) { Icon.LESS -> l(-1f, 0f, 1f, 0f); Icon.MORE -> { l(-1f, 0f, 1f, 0f); l(0f, -1f, 0f, 1f) }; Icon.LEFT -> arrow(-1f, 0f); Icon.RIGHT -> arrow(1f, 0f); Icon.UP -> arrow(0f, -1f); Icon.DOWN -> arrow(0f, 1f)
        // A pole on level ground, with an arrow that lifts it or lets it down.
        else -> { val o = center + Offset(-r, r * 0.8f); drawLine(c, o, o + Offset(2.1f * r, 0f), w * 0.7f, StrokeCap.Round); drawLine(c, o, o + Offset(1.25f * r, -1.5f * r), w, StrokeCap.Round); val k = 1.75f * r; val up = icon == Icon.RISE; val from = if (up) -8f else -42f; drawArc(c, from, if (up) -34f else 34f, false, o - Offset(k, k), Size(2 * k, 2 * k), style = Stroke(w * 0.7f, cap = StrokeCap.Round))
            val a = Math.toRadians(if (up) -44.0 else -6.0); val tip = o + Offset(kotlin.math.cos(a).toFloat(), kotlin.math.sin(a).toFloat()) * k; val s = if (up) -1f else 1f; drawLine(c, tip, tip + Offset(0.55f * r * (if (up) 1f else 0.5f), -0.1f * r * s - (if (up) 0f else 0.55f * r)), w * 0.7f, StrokeCap.Round); drawLine(c, tip, tip + Offset(-0.05f * r - (if (up) 0f else 0.55f * r), (if (up) 0.6f else -0.3f) * r), w * 0.7f, StrokeCap.Round) } } }
/** Less, what it is now, more. */
@Composable internal fun Stepper(text: String, less: String, more: String, canLess: Boolean = true, canMore: Boolean = true, icons: Pair<Icon, Icon> = Icon.LESS to Icon.MORE, onStep: (Int) -> Unit) = Line(8) { Key(less, icons.first, canLess) { onStep(-1) }; Plate(text); Key(more, icons.second, canMore) { onStep(1) } }

/** The learner's own sum: digits, the four signs, and the numbers of the corners at hand. It is worked out as it grows; [onDone] gets its value. With [keep] the learner can go on from what is worked out so far, where a sum on paper would need brackets. With [always] the button works on an empty line too, and [onDone] then gets NaN. */
@Composable internal fun SumKeys(t: Tone, text: String, unit: String, leans: List<Int>, trigs: List<Trig> = Trig.entries, done: String = "Check", onText: (String) -> Unit, side: (@Composable () -> Unit)? = null, keep: Boolean = false, always: Boolean = false, onDone: (Double) -> Unit) { val v = Sum.value(text); val kept = if (keep) Sum.kept(text) else null; val shown = if (text.isEmpty()) "? $unit" else Sum.show(text) + if (Sum.works(text) && v != null && kept == null) " = ${len(v)}" else ""
    val tall = (LocalDensity.current.fontScale * 0.94f).coerceIn(1f, 1.25f)
    @Composable fun key(k: String, modifier: Modifier, says: String = k, tint: Color = Hue.card, face: @Composable BoxScope.() -> Unit) = Press({ onText(Sum.add(text, k)) }, modifier.height((48 * tall).dp).semantics { contentDescription = says }, tint, RoundedCornerShape(12.dp), Color(0x33000000), content = face)
    Column(Modifier.widthIn(max = 420.dp).fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) { Plate(if (text.isNotEmpty() && unit.isNotEmpty() && kept == null && (!Sum.works(text) || v != null)) "$shown $unit" else shown, Modifier.weight(1f, false).testTag("sum"), size = if (shown.length > 24) 17 else 20); if (kept != null) Tag("= $kept") { onText(kept) }; side?.invoke() }
        for (few in leans.flatMap { a -> trigs.map { a to it } }.chunked(if (trigs.size == 3) 3 else 4)) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { for ((a, g) in few) key("${g.short}$a", Modifier.weight(1f), "${g.short} $a°", Color(0xFFFFE9A8)) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Geo("${g.short} $a°", style = display(17.sp, Hue.night)); Geo(share(g.of(a.toDouble())), style = sans(13.sp, Hue.night.copy(alpha = 0.8f), FontWeight.SemiBold)) } } }
        for (row in listOf("1 2 3 4 5 6", "7 8 9 0 . del")) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { for (k in row.split(' ')) key(k, Modifier.weight(1f), if (k == "del") "rub out" else k, if (k == "del") Color(0xFFE3E8EC) else Hue.card) { Geo(if (k == "del") "⌫" else k, style = display(22.sp, Hue.night)) } }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { for ((k, s) in listOf("×" to "times", "÷" to "divided by", "+" to "plus", "−" to "minus")) key(k, Modifier.weight(0.79f), s, Color(0xFFE3E8EC)) { Geo(k, style = display(24.sp, Hue.night)) }
            Box(Modifier.weight(2f), Alignment.Center) { Go(t, done, v != null || always, slim = true) { if (v != null) onDone(v) else if (always) onDone(Double.NaN) } } } } }

// ------------------------------------------------------------------------------------------------ time

/** A number that glides to where it is sent. With less movement asked for it is simply there. */
@Stable internal class Ease(from: Double, private val still: Boolean, private val scope: CoroutineScope) {
    var v by mutableDoubleStateOf(from); private set
    var busy by mutableStateOf(false); private set
    private var job: Work? = null
    fun set(to: Double) { job?.cancel(); busy = false; v = to }
    fun go(to: Double, ms: Int = 800, then: () -> Unit = {}) { job?.cancel(); if (still || v == to) { v = to; busy = false; then(); return }; busy = true; val from = v
        job = scope.launch { val t0 = withFrameNanos { it }; while (true) { val k = withFrameNanos { (it - t0) / 1e6 / ms }; if (k >= 1) break; v = from + (to - from) * smooth(k) }; v = to; busy = false; then() } }
}
@Composable internal fun rememberEase(from: Double, still: Boolean): Ease { val s = rememberCoroutineScope(); return remember { Ease(from, still, s) } }
internal fun smooth(k: Double) = k.coerceIn(0.0, 1.0).let { it * it * (3 - 2 * it) }
/** The part of a glide from 0 to 1 that lies between [a] and [b], again from 0 to 1. */
internal fun within(v: Double, a: Double, b: Double) = smooth((v - a) / (b - a))
/** A stone on a thread: a pull sends it swinging, and the air calms it down. [turn] is in degrees from straight down. */
internal class Swing { var turn = 0.0; private set; private var speed = 0.0; private var was = Double.NaN
    /** [x]: where the upper end is now, in metres; [long]: the thread's length. True while it still moves. */
    fun step(dt: Float, x: Double, long: Double): Boolean { if (dt <= 0f) return true; val v = if (was.isNaN()) 0.0 else (x - was) / dt; was = x; push += ((v - push) * 0.35); val pull = push - last; last = push
        speed += (-pull * 16 / long.coerceIn(1.0, 8.0)).coerceIn(-90.0, 90.0); speed += (-turn * 26 / long.coerceIn(1.5, 9.0) - speed * 1.5) * dt * 1.6; turn = (turn + speed * dt).coerceIn(-24.0, 24.0); if (Math.abs(turn) < 0.05 && Math.abs(speed) < 0.4) { turn = 0.0; speed = 0.0 }; return turn != 0.0 }
    private var push = 0.0; private var last = 0.0
    fun rest() { turn = 0.0; speed = 0.0; was = Double.NaN; push = 0.0; last = 0.0 } }

internal operator fun Offset.times(k: Double) = this * k.toFloat()
/** Sums and measures that must not be torn apart at the end of a line. */
internal fun knit(s: String) = s.replace(Regex(" ([×÷=]) (?=['\\d(])"), "\u00A0$1\u00A0").replace(Regex("\\b(sin|cos|tan) (?=\\d)"), "$1\u00A0").replace(Regex("(?<=[0-9]'?) (?=(m|cm)\\b)"), "\u00A0")
internal fun lowest(a: Float, b: Float) = min(a, b)
/** Refills one Path, so nothing new is made on each frame. */
internal inline fun Path.again(n: Int, closed: Boolean, at: (Int) -> Offset): Path { rewind(); for (i in 0 until n) { val o = at(i); if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }; if (closed) close(); return this }
