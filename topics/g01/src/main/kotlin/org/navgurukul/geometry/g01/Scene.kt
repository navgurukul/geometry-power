package org.navgurukul.geometry.g01

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.MathKeys
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.latest
import org.navgurukul.geometry.kit.sans
import kotlin.math.roundToInt

/** A number that glides to where it is sent, or is there at once when the phone asks for less movement. */
@Stable
internal class Glide(private val scope: CoroutineScope, private val still: Boolean, start: Float) {
    var at by mutableFloatStateOf(start); private set
    var busy by mutableStateOf(false); private set
    private var job: Job? = null
    /** Takes hold of it, as a finger does: whatever it was doing stops. */
    fun set(v: Float) { job?.cancel(); busy = false; at = v }
    fun to(v: Float, spec: AnimationSpec<Float>, then: () -> Unit = {}) { job?.cancel(); if (still || v == at) { at = v; busy = false; then(); return }
        busy = true; val from = at; job = scope.launch { animate(from, v, animationSpec = spec) { x, _ -> at = x }; at = v; busy = false; then() } }
    fun to(v: Float, ms: Int = 600, then: () -> Unit = {}) = to(v, tween(ms, easing = FastOutSlowInEasing), then)
    fun bounce(v: Float, then: () -> Unit = {}) = to(v, spring(0.62f, Spring.StiffnessMediumLow), then)
}
@Composable internal fun rememberGlide(vararg key: Any?, start: Float = 0f): Glide { val s = rememberCoroutineScope(); val still = LocalStill.current; return remember(*key) { Glide(s, still, start) } }

/** The colours of the ground: noon on the salt, evening on the salt, fields, a pale work table, or bare paper. */
internal enum class Land(val top: Color, val low: Color, val crack: Color?, val shine: Color = Color.White) { NOON(Color(0xFFFBF9F4), Color(0xFFF1ECE1), Color(0xFFDFD7C8)), DUSK(Color(0xFFFBE4D6), Color(0xFFEBC7C4), Color(0xFFD6A9A6), Color(0x99FFF3EA)), FIELDS(Color(0xFFF1E8C8), Color(0xFFE5D9AE), null), TABLE(Color(0xFFE6EEF1), Color(0xFFD2DEE4), null), PAPER(Color(0xFFFFFFFF), Color(0xFFF7F7F4), null) }
@Composable internal fun rememberCrust(cell: Dp = 74.dp): Crust { val px = with(LocalDensity.current) { cell.toPx() }; return remember(px) { Crust(px) } }
@Composable internal fun Ground(land: Land, modifier: Modifier = Modifier.fillMaxSize()) { val crust = rememberCrust(); Canvas(modifier) { drawRect(Brush.verticalGradient(listOf(land.top, land.low))); land.crack?.let { c -> with(crust) { lay(crack = c, shine = land.shine) } } } }

/** One or two short sentences at the top of a scene: two lines for [say], and one for [more]. That room is always kept, so that nothing under a finger moves when the words change. */
@Composable
internal fun Words(say: String, more: String? = null, modifier: Modifier = Modifier) = Column(modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 4.dp).heightIn(min = with(LocalDensity.current) { 74.sp.toDp() }).semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(3.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
    // Lines of about the same length: no word is left alone on the last one.
    Say(say, Modifier.testTag("say"), sans(19.sp, Salt.ink, FontWeight.SemiBold, TextAlign.Center).copy(lineBreak = LineBreak.Heading), Salt.glow)
    if (more != null) Say(more, Modifier.testTag("more"), sans(16.sp, Salt.soft, FontWeight.Medium, TextAlign.Center).copy(lineBreak = LineBreak.Heading), Salt.glow) }

/** What the screens here are laid out in: words, then the scene in all the room that is left, then controls. [scene] gets its size in pixels. */
@Composable
internal fun Place(say: String, more: String? = null, land: Land = Land.NOON, pad: @Composable ColumnScope.() -> Unit = {}, scene: @Composable BoxScope.(size: Size) -> Unit) = Box(Modifier.fillMaxSize()) { Ground(land)
    Column(Modifier.fillMaxSize().padding(bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) { Words(say, more)
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) { val d = LocalDensity.current; val room = with(d) { Size(maxWidth.toPx(), maxHeight.toPx()) }
            // When the controls below change, the scene glides to its new size instead of jumping.
            val high by animateFloatAsState(room.height, if (LocalStill.current) snap() else tween(320), label = "room"); scene(Size(room.width, high)) }
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally, pad) } }

/** A place a screen reader (or a test) can find and press, and that a finger passes through: the scene below follows the finger itself. Centred at [at] pixels. */
@Composable internal fun Hush(says: String, at: Offset, size: Dp = 48.dp, enabled: Boolean = true, onTap: () -> Unit) = QuietSpot(says, at, size, enabled, onTap)
@Composable internal fun Here(content: @Composable BoxScope.() -> Unit) = Box(Modifier.fillMaxSize(), content = content)

/** Things side by side. With large letters they go on to a second line. */
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Bar(modifier: Modifier = Modifier, gap: Dp = 10.dp, content: @Composable () -> Unit) = FlowRow(modifier, Arrangement.spacedBy(gap, Alignment.CenterHorizontally), Arrangement.spacedBy(8.dp)) { content() }

/** The main button. While it cannot be pressed it is a pale outline, and the words above say what it waits for. */
@Composable internal fun Go(text: String, on: Boolean = true, wide: Dp = 150.dp, onClick: () -> Unit) = Press(onClick, Modifier.heightIn(min = 54.dp).widthIn(min = wide), color = if (on) Ella.purple else Color(0x14203040), shape = RoundedCornerShape(30.dp), border = null, enabled = on) {
    T(text, sans(20.sp, if (on) Ella.white else Salt.ink.copy(alpha = 0.55f), FontWeight.Bold, TextAlign.Center), Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) }
/** A quieter choice: a painted wooden tag. */
@Composable internal fun Tag(text: String, picked: Boolean = false, modifier: Modifier = Modifier, enabled: Boolean = true, size: Float = 17f, says: String? = null, onClick: () -> Unit) = Press(onClick, modifier.graphicsLayer { alpha = if (enabled) 1f else 0.45f }.heightIn(min = 50.dp).widthIn(min = 56.dp).let { m -> if (says != null) m.semantics { contentDescription = says } else m }, color = if (picked) Salt.sun else Color.White, shape = RoundedCornerShape(13.dp), border = if (picked) Salt.sunDark else Color(0x33203040), borderWidth = if (picked) 2.5.dp else 1.dp, enabled = enabled) {
    Geo(text, Modifier.padding(horizontal = 13.dp, vertical = 10.dp), sans(size.sp, Salt.ink, if (picked) FontWeight.Bold else FontWeight.SemiBold, TextAlign.Center)) }
/** A round button that asks for a thought to go on with. */
@Composable internal fun Nudge(onTap: () -> Unit) = Press(onTap, Modifier.size(54.dp).semantics { contentDescription = "Give me a nudge" }, color = Color.White, shape = CircleShape, border = Color(0x33203040)) { T("?", display(22.sp, Salt.glow)) }
/** A round button with an arrow pointing [deg] degrees anticlockwise from the right. [far] draws two. */
@Composable internal fun Way(says: String, deg: Double, far: Boolean = false, enabled: Boolean = true, onTap: () -> Unit) = Press(onTap, Modifier.size(54.dp).graphicsLayer { alpha = if (enabled) 1f else 0.4f }.semantics { contentDescription = says }, color = Color.White, shape = CircleShape, border = Color(0x33203040), enabled = enabled) {
    Canvas(Modifier.size(54.dp)) { val u = ray(deg); val n = u.left; val k = 8.dp.toPx(); if (!far) drawLine(Salt.ink, center - u * (k * 1.35f), center + u * (k * 1.25f), 3.dp.toPx(), StrokeCap.Round); for (i in if (far) listOf(-0.75f, 0.75f) else listOf(0f)) { val t = center + u * (k * ((if (far) 0.5f else 1.35f) + i)); val a = t - u * k + n * k; val b = t - u * k - n * k; drawPath(shape { moveTo(a.x, a.y); lineTo(t.x, t.y); lineTo(b.x, b.y) }, Salt.ink, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) } } }

/** A round button that turns something, anticlockwise when [left]. */
@Composable internal fun Round(says: String, left: Boolean, onTap: () -> Unit) = Press(onTap, Modifier.size(54.dp).semantics { contentDescription = says }, color = Color.White, shape = CircleShape, border = Color(0x33203040)) {
    Canvas(Modifier.size(54.dp)) { val r = 11.dp.toPx(); val s = if (left) -1f else 1f; val o = Offset(r, r); drawArc(Salt.ink, if (left) -20f else 200f, s * 270f, false, center - o, Size(2 * r, 2 * r), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
        val a = if (left) 70.0 else 110.0; val t = center + Offset(kotlin.math.cos(Math.toRadians(a)).toFloat(), kotlin.math.sin(Math.toRadians(a)).toFloat()) * r; val u = Offset(-kotlin.math.sin(Math.toRadians(a)).toFloat(), kotlin.math.cos(Math.toRadians(a)).toFloat()) * s; head(t + u * (7.dp.toPx()), u, Salt.ink, 11.dp.toPx()) } }

/** The sign of a rope, large, and the word for it. */
@Composable internal fun Sign(name: Name?, modifier: Modifier = Modifier, word: Boolean = true) = Row(modifier.heightIn(min = 58.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { if (name != null) { Geo(name.sign, style = display(38.sp, Salt.ink)); if (word) T(name.sort.word, sans(24.sp, Salt.glow, FontWeight.Bold)) } }

/** Slides something between 0 and 1: drag, tap a place, or let a screen reader set it. [thumb] draws the grip. */
@Composable
internal fun Slide(tag: String, says: String, value: Float, modifier: Modifier = Modifier, enabled: Boolean = true, onEnd: () -> Unit = {}, thumb: DrawScope.(Offset) -> Unit, onValue: (Float) -> Unit) { val go = latest(onValue); var wide by remember { mutableFloatStateOf(1f) }; val inset = with(LocalDensity.current) { 26.dp.toPx() }
    fun put(x: Float) { go.f(((x - inset) / (wide - 2 * inset)).coerceIn(0f, 1f)) }
    Canvas(modifier.fillMaxWidth().height(56.dp).testTag(tag).semantics { contentDescription = says; progressBarRangeInfo = ProgressBarRangeInfo(value, 0f..1f); if (enabled) setProgress { go.f(it.coerceIn(0f, 1f)); true } }.finger(onDown = { if (enabled) put(it.x); enabled }, onMove = { at, _ -> put(at.x) }, onUp = { _, _ -> onEnd() })) { wide = size.width; val y = size.height / 2
        drawLine(Color(0x26203040), Offset(inset, y), Offset(size.width - inset, y), 6.dp.toPx(), StrokeCap.Round); val x = inset + (size.width - 2 * inset) * value; drawLine(Salt.glow, Offset(inset, y), Offset(x, y), 6.dp.toPx(), StrokeCap.Round)
        drawCircle(Salt.shade, 22.dp.toPx(), Offset(x, y + 2.dp.toPx())); drawCircle(Color.White, 21.dp.toPx(), Offset(x, y)); drawCircle(Salt.glow, 21.dp.toPx(), Offset(x, y), style = Stroke(2.dp.toPx())); thumb(Offset(x, y)) } }

/** Digits, what was typed, and the button that says "this is it". */
@Composable internal fun ColumnScope.Digits(value: String, unit: String, button: String, max: Int = 3, onValue: (String) -> Unit, onGo: () -> Unit) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) { Box(Modifier.heightIn(min = 54.dp).widthIn(min = 92.dp).semantics(mergeDescendants = true) {}, Alignment.Center) { T(if (value.isEmpty()) "? $unit" else "$value $unit", display(30.sp, if (value.isEmpty()) Salt.soft else Salt.ink)) }; Go(button, value.isNotEmpty(), 120.dp) { onGo() } }
    MathKeys(value, onValue, keys = listOf("1 2 3 4 5", "6 7 8 9 0 del"), max = max) }

/** What a scene is asking about, for tests that play it. */
internal val Shown = SemanticsPropertyKey<Any>("Shown")
internal fun SemanticsPropertyReceiver.shows(what: Any) { this[Shown] = what }

/** The friend on the plain, by name, and the words that go with it. */
internal class Pal(val name: String) { val boy = name in setOf("Ravi", "Sam", "Kabir", "Omar", "Dev"); val she = if (boy) "he" else "she"; val her = if (boy) "his" else "her"; val him = if (boy) "him" else "her"; val cap = if (boy) "He" else "She" }
@Composable internal fun rememberPal(stage: org.navgurukul.geometry.kit.Stage) = remember { Pal(stage.scene().who) }
