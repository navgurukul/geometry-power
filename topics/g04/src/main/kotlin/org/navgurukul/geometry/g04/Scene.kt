package org.navgurukul.geometry.g04

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.MathKeys
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.sans
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** The pond's colours, a little after sunset. */
internal object Hue {
    val night = Color(0xFF1C1F45); val violet = Color(0xFF4A3568); val ember = Color(0xFF8A4A62)
    val cream = Color(0xFFFFF4E0); val gold = Color(0xFFFFD27A); val ink = Color(0xFF2A2340); val soft = Color(0xFF6B6480)
    val waterTop = Color(0xFF26356B); val waterLow = Color(0xFF7A4F7C); val waterDark = Color(0xFF12152F)
    val step = Color(0xFFB88A78); val stepLow = Color(0xFF8C6167); val stepEdge = Color(0xFFE0B79C)
    val rope = Color(0xFFF1DDB2); val twist = Color(0xFFB4935A); val wood = Color(0xFF7A5236); val woodLight = Color(0xFFC49468)
    val gone = Color(0xFF6C6F9C)
    val dusk = Brush.verticalGradient(listOf(night, violet, ember))
    val paper = Brush.verticalGradient(listOf(Color(0xFFFFF8EC), Color(0xFFF6E8D6)))
}
/** The lamps of a corner: a colour and a shape of their own, so nobody has to go by colour. */
internal enum class Lamp(val color: Color, val word: String) { ROUND(Color(0xFFFFC44D), "round"), FLOWER(Color(0xFFFF86AC), "flower"), SQUARE(Color(0xFF74E3B4), "square"), POINT(Color(0xFF8FCBFF), "pointed") }

// ------------------------------------------------------------------------------------------------ directions on the screen

private const val RAD = (PI / 180).toFloat()
/** One step in direction [deg], anticlockwise from the right, on a screen whose y goes down. */
internal fun ray(deg: Double) = Offset(cos(deg * RAD).toFloat(), -sin(deg * RAD).toFloat())
internal fun ray(deg: Int) = ray(deg.toDouble())
internal operator fun Offset.times(k: Double) = this * k.toFloat()
internal fun dirOf(o: Offset) = norm(atan2(-o.y, o.x) * 180.0 / PI)
/** The short way from one direction to another, −180 to 180. */
internal fun step(from: Double, to: Double): Double = norm(to - from).let { if (it > 180) it - 360 else it }
/** Smoothly from 0 at [a] to 1 at [b]. */
internal fun ramp(x: Float, a: Float, b: Float): Float { val k = ((x - a) / (b - a)).coerceIn(0f, 1f); return k * k * (3 - 2 * k) }
internal fun mix(a: Offset, b: Offset, k: Float) = a + (b - a) * k
internal fun mix(a: Double, b: Double, k: Float) = a + (b - a) * k

/**
 * A number that springs to where it is sent, keeping its speed when it is sent somewhere else on the way: a tight rope between its notches.
 * [goal] is where it is going, [at] where it is drawn.
 */
@Stable
internal class Taut(start: Double, private val scope: CoroutineScope, private val still: Boolean) {
    private val a = Animatable(start.toFloat(), 0.01f); private var job: Job? = null
    var goal by mutableStateOf(start); private set
    val at get() = a.value.toDouble()
    val busy get() = a.isRunning
    fun to(v: Double, damp: Float = 0.52f, stiff: Float = 900f, then: () -> Unit = {}) { goal = v; job?.cancel(); job = scope.launch { if (still) a.snapTo(v.toFloat()) else a.animateTo(v.toFloat(), spring(damp, stiff)); then() } }
    /** At an even, watchable pace. */
    fun walk(v: Double, ms: Int = 900, then: () -> Unit = {}) { goal = v; job?.cancel(); job = scope.launch { if (still) a.snapTo(v.toFloat()) else a.animateTo(v.toFloat(), tween(ms, easing = FastOutSlowInEasing)); then() } }
    fun set(v: Double) { goal = v; job?.cancel(); job = scope.launch { a.snapTo(v.toFloat()) } }
}
@Composable internal fun rememberTaut(start: Double, still: Boolean, vararg key: Any?): Taut { val s = rememberCoroutineScope(); return remember(*key) { Taut(start, s, still) } }

// ------------------------------------------------------------------------------------------------ the pond

/** A stone rim with 36 notches, one every 10°, and water that still holds the last light. [dark] from 0 to 1 puts the light out. */
internal fun DrawScope.water(c: Offset, r: Float, u: Float, dark: Float, t: Float, rimmed: Boolean = true) {
    if (rimmed) { drawCircle(Color(0x44000000), r + 25 * u, c + Offset(0f, 5 * u)); drawCircle(Hue.stepLow, r + 22 * u, c); drawCircle(Hue.step, r + 20 * u, c - Offset(0f, 1.5f * u)); drawCircle(Hue.stepLow.copy(alpha = 0.75f), r + 10 * u, c, style = Stroke(1.5f * u))
        for (k in 0 until 36) { val d = ray(k * 10); val big = k % 9 == 0; drawLine(Hue.stepEdge.copy(alpha = if (big) 0.95f else 0.6f), c + d * (r + (if (big) 11 else 14) * u), c + d * (r + 19 * u), (if (big) 2.2f else 1.4f) * u, StrokeCap.Round) } }
    drawCircle(Deep.at(c.y, r, dark), r + 2 * u, c)
    drawCircle(Color(0x66000022), r + 1 * u, c, style = Stroke(5 * u))
    // Slow rings on the water.
    for (i in 0..2) { val k = ((t * 0.07f + i / 3f) % 1f); drawCircle(Color.White.copy(alpha = 0.09f * (1 - k) * (1 - dark * 0.5f)), r * (0.15f + 0.82f * k), c, style = Stroke(1.4f * u)) }
}
/** The colour of the water, mixed again only when the pond or the light has changed: a new brush in every frame would be a new shader in every frame. */
internal object Deep { private var y = Float.NaN; private var r = 0f; private var dark = 0f; private var kept: Brush = Hue.dusk
    fun at(cy: Float, radius: Float, d: Float): Brush { if (cy != y || radius != r || d != dark) { y = cy; r = radius; dark = d; kept = Brush.verticalGradient(listOf(lerp(Hue.waterTop, Hue.waterDark, d * 0.75f), lerp(Hue.waterLow, Hue.waterDark, d * 0.8f)), cy - radius, cy + radius) }; return kept } }
/** One path for all the small shapes drawn in a frame, wiped before each. Only the screen's own thread draws. */
internal val scrap by lazy(LazyThreadSafetyMode.NONE) { Path() }
private val DASHES = HashMap<Pair<Float, Float>, PathEffect>()
internal fun dashed(on: Float, off: Float): PathEffect { if (DASHES.size > 60) DASHES.clear(); return DASHES.getOrPut(on to off) { PathEffect.dashPathEffect(floatArrayOf(on, off)) } }

/** The wedge of a corner. Drawn under everything. */
internal fun DrawScope.wedge(c: Offset, r: Float, from: Double, by: Double, color: Color) = drawArc(color, -from.toFloat(), -by.toFloat(), true, c - Offset(r, r), Size(r * 2, r * 2))
internal fun DrawScope.arcLine(c: Offset, r: Float, from: Double, by: Double, color: Color, w: Float, dash: Boolean = false) = drawArc(color, -from.toFloat(), -by.toFloat(), false, c - Offset(r, r), Size(r * 2, r * 2), style = Stroke(w, cap = StrokeCap.Round, pathEffect = if (dash) dashed(w * 0.1f, w * 2.4f) else null))

private fun petals(c: Offset, r: Float, n: Int, color: Color, sc: DrawScope) { for (i in 0 until n) sc.drawCircle(color, r * 0.46f, c + ray(90.0 + 360.0 * i / n) * (r * 0.58f)) }
/** A small shape that belongs to a corner: a dot, a flower, a square or a point. */
internal fun DrawScope.badge(l: Lamp, c: Offset, r: Float, color: Color) { when (l) { Lamp.ROUND -> drawCircle(color, r * 0.92f, c); Lamp.FLOWER -> petals(c, r, 5, color, this)
    Lamp.SQUARE -> drawRoundRect(color, c - Offset(r * 0.82f, r * 0.82f), Size(r * 1.64f, r * 1.64f), CornerRadius(r * 0.32f)); Lamp.POINT -> { val p = scrap; p.rewind(); for (i in 0..2) { val o = c + ray(90.0 + 120 * i) * (r * 1.12f); if (i == 0) p.moveTo(o.x, o.y) else p.lineTo(o.x, o.y) }; p.close(); drawPath(p, color); drawPath(p, color, style = Stroke(r * 0.3f, join = StrokeJoin.Round)) } } }
/** A lamp afloat: a leaf bowl with a flame. [lit] 0 is out; [hop] runs from 0 to 1 while it changes sides. */
internal fun DrawScope.lamp(l: Lamp, at: Offset, u: Float, lit: Float, hop: Float, flick: Float) { val r = 6.4f * u; val up = sin(PI.toFloat() * hop.coerceIn(0f, 1f)); val c = at - Offset(0f, 5 * u * up); val k = if (hop < 1f) 0.75f + 0.55f * up + 0.25f * hop else 1f
    if (lit > 0.02f) { drawCircle(l.color.copy(alpha = 0.10f * lit), r * (3.1f + 0.25f * flick), c); drawCircle(l.color.copy(alpha = 0.17f * lit), r * 2f, c) }
    if (hop < 1f) drawCircle(l.color.copy(alpha = 0.7f * (1 - hop)), r * (1.2f + 2.6f * hop), at, style = Stroke(1.8f * u))
    badge(l, c, r * k, lerp(Hue.gone, l.color, lit))
    if (lit > 0.02f) { drawCircle(Color(0xFFFFFBEA).copy(alpha = lit), r * (0.40f + 0.05f * flick) * k, c) } }

/** A tight twisted rope from [a] to [b]. */
internal fun DrawScope.rope(a: Offset, b: Offset, u: Float, alpha: Float = 1f, color: Color = Hue.rope, twist: Color = Hue.twist) { val d = b - a; val l = d.getDistance(); if (l < 1f) return; val e = d / l; val n = Offset(e.y, -e.x)
    drawLine(Color(0x66000018).copy(alpha = 0.4f * alpha), a + Offset(0f, 3.5f * u), b + Offset(0f, 3.5f * u), 5.6f * u, StrokeCap.Round); drawLine(twist.copy(alpha = alpha), a, b, 5.8f * u, StrokeCap.Round); drawLine(color.copy(alpha = alpha), a, b, 4.2f * u, StrokeCap.Round)
    var s = 5 * u; while (s < l - 3 * u) { val m = a + e * s; drawLine(twist.copy(alpha = 0.8f * alpha), m - n * (1.9f * u) - e * (1.5f * u), m + n * (1.9f * u) + e * (1.5f * u), 1.2f * u); s += 6.5f * u } }
/** The end of a rope that a finger can take. */
internal fun DrawScope.grip(at: Offset, u: Float, on: Boolean, color: Color = Hue.gold) { drawCircle(color.copy(alpha = if (on) 0.38f else 0.2f), (if (on) 21 else 17) * u, at); drawCircle(Color(0x55000000), 12 * u, at + Offset(0f, 2 * u)); drawCircle(Color.White, 12 * u, at); drawCircle(color, 9.6f * u, at); drawCircle(Hue.wood, 3.4f * u, at) }
internal fun DrawScope.post(c: Offset, u: Float) { drawCircle(Color(0x55000000), 10.5f * u, c + Offset(0f, 2.5f * u)); drawCircle(Hue.wood, 9.5f * u, c); drawCircle(Hue.woodLight, 7.4f * u, c); drawCircle(Hue.wood.copy(alpha = 0.55f), 4.6f * u, c, style = Stroke(1.1f * u)); drawCircle(Hue.wood.copy(alpha = 0.7f), 1.5f * u, c) }
/** Where a rope stops at the post: a knot of its own colour. */
internal fun DrawScope.knot(at: Offset, u: Float, color: Color = Hue.rope) { drawCircle(Hue.twist, 5.4f * u, at); drawCircle(color, 3.8f * u, at); drawCircle(Hue.twist, 1.4f * u, at) }

/** Words on the water: a number on a soft dark patch, so it can be read over anything. */
internal fun DrawScope.tag(set: GeoSetter, text: String, at: Offset, size: Float = 21f, color: Color = Hue.cream, patch: Color = Color(0x8812152F), alpha: Float = 1f) { if (alpha <= 0.02f || text.isEmpty()) return
    val b = set.set(text, display(size.sp, color.copy(alpha = color.alpha * alpha))); val w = b.w + 14.dp.toPx(); val h = b.h + 11.dp.toPx(); if (patch.alpha > 0f) drawRoundRect(patch.copy(alpha = patch.alpha * alpha), at - Offset(w / 2, h / 2), Size(w, h), CornerRadius(h / 2)); b.draw(this, at - Offset(b.w / 2, b.h / 2)) }
/** Words with nothing behind them. */
internal fun DrawScope.word(set: GeoSetter, text: String, at: Offset, size: Float = 16f, color: Color = Hue.cream, bold: Boolean = true) = geo(set, text, at, sans(size.sp, color, if (bold) FontWeight.Bold else FontWeight.SemiBold))
/** Half the width and half the height of the patch that [tag] lays under [text]. */
internal fun GeoSetter.box(text: String, size: Float, d: Float): Size { val b = set(text, display(size.sp)); return Size(b.w / 2 + 7 * d, b.h / 2 + 5.5f * d) }
/**
 * How far from the point the middle of a patch must sit so that both sides of its corner pass it by. The corner is [open] degrees wide and its middle looks towards [mid]; a side is [side] thick either way.
 * No part of the patch comes nearer to the point than [post]. Words are wider than they are high, so a corner that lies on its side has room for them sooner than one that stands up.
 */
internal fun clear(mid: Double, open: Double, box: Size, side: Float, least: Float, most: Float, post: Float = 0f): Float { val half = min(open / 2, 90.0); val flat = (box.width - box.height).coerceAtLeast(0f); fun reach(edge: Double) = flat * abs(sin(edge * RAD)).toFloat() + box.height
    val near = max(least, if (post > 0f) post + flat * abs(cos(mid * RAD)).toFloat() + box.height else 0f)
    return ((max(reach(mid - half), reach(mid + half)) + side) / sin(half * RAD).toFloat().coerceAtLeast(0.01f)).coerceIn(near, max(near, most)) }

/** The mark of a square corner, along the two sides from [a] to [b]: a true square when the corner is drawn square, and pushed out of shape with it when it is not. */
internal fun DrawScope.squareMark(c: Offset, a: Double, b: Double, k: Float, color: Color, w: Float) { val u = ray(a) * k; val v = ray(b) * k; val p = scrap; p.rewind(); p.moveTo(c.x + u.x, c.y + u.y); p.lineTo(c.x + u.x + v.x, c.y + u.y + v.y); p.lineTo(c.x + v.x, c.y + v.y); drawPath(p, color, style = Stroke(w, join = StrokeJoin.Miter)) }
internal fun DrawScope.wrong(at: Offset, u: Float, color: Color, on: Color = Color.White) { drawCircle(on, 11 * u, at); drawCircle(color, 11 * u, at, style = Stroke(1.6f * u)); val e = 4.6f * u; drawLine(color, at - Offset(e, e), at + Offset(e, e), 3 * u, StrokeCap.Round); drawLine(color, at - Offset(e, -e), at + Offset(e, -e), 3 * u, StrokeCap.Round) }
internal fun DrawScope.tick(at: Offset, u: Float, color: Color) { val p = scrap; p.rewind(); p.moveTo(at.x - 7 * u, at.y + 0.5f * u); p.lineTo(at.x - 2 * u, at.y + 5.5f * u); p.lineTo(at.x + 7.5f * u, at.y - 5.5f * u); drawPath(p, color, style = Stroke(3 * u, cap = StrokeCap.Round, join = StrokeJoin.Round)) }

// ------------------------------------------------------------------------------------------------ the frame round every scene

/** What a scene is asking about, for tests that play it. */
internal val Shown = SemanticsPropertyKey<Any>("Shown")
internal fun SemanticsPropertyReceiver.shows(what: Any) { this[Shown] = what }

/** The room kept for [lines] lines of words. Large letters need one more line, but never so much that a short phone has no scene left. */
@Composable private fun kept(lines: Int): Dp { val font = LocalDensity.current.fontScale; val n = if (font > 1.15f && lines > 1) lines + 1 else lines; return (n * 25 * font + 3).dp.coerceAtMost((LocalConfiguration.current.screenHeightDp * 0.18f).dp) }
/** Never lower than it has been: a column that has once grown keeps its height, so what stands under it does not jump back and forth. */
@Composable private fun Modifier.steady(): Modifier { val most = remember { intArrayOf(0) }; return layout { m, c -> val p = m.measure(c.copy(minHeight = max(c.minHeight, min(most[0], c.maxHeight)))); most[0] = p.height; layout(p.width, p.height) { p.place(0, 0) } } }

/**
 * Words on top, then the scene in all the room that is left, then what a thumb can press. The words keep their place while they change, so the scene does not slide under a finger.
 * [lines] is the room kept for them: three is two lines and a smaller one below.
 */
@Composable
internal fun Shore(say: String, ground: Brush, modifier: Modifier = Modifier, light: Boolean = true, more: String? = null, lines: Int = 3, ink: Color = if (light) Hue.cream else Hue.ink, glow: Color = if (light) Hue.gold else Color(0xFF9A2F5E), foot: Dp = 0.dp, pad: @Composable ColumnScope.() -> Unit = {}, scene: @Composable BoxScope.(w: Dp, h: Dp) -> Unit) {
    Column(modifier.fillMaxSize().background(ground).padding(bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 12.dp).steady().heightIn(min = kept(lines)).semantics { liveRegion = LiveRegionMode.Polite; shows(Told(say, more)) }, Arrangement.spacedBy(4.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
            Say(say, style = sans(19.sp, ink, FontWeight.SemiBold, TextAlign.Center).copy(lineBreak = LineBreak.Heading), glow = glow)
            if (more != null) Say(more, style = sans(16.sp, ink.copy(alpha = 0.88f), FontWeight.Medium, TextAlign.Center).copy(lineBreak = LineBreak.Heading), glow = glow) }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) { scene(maxWidth, maxHeight) }
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp).heightIn(min = foot), Arrangement.spacedBy(8.dp, Alignment.Bottom), Alignment.CenterHorizontally, pad) } }

@Composable internal fun Here(content: @Composable BoxScope.() -> Unit) = Box(Modifier.fillMaxSize(), content = content)
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Bar(modifier: Modifier = Modifier, gap: Dp = 8.dp, content: @Composable FlowRowScope.() -> Unit) = FlowRow(modifier, Arrangement.spacedBy(gap, Alignment.CenterHorizontally), Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically, content = content)

/** The main button. While it cannot be pressed it is a pale outline, and the words above say what it waits for. */
@Composable internal fun Go(text: String, on: Boolean = true, light: Boolean = true, wide: Dp = 140.dp, onClick: () -> Unit) = Press(onClick, Modifier.heightIn(min = 54.dp).widthIn(min = wide), color = if (on) Ella.purple else if (light) Color(0x26FFFFFF) else Color(0x14000000), shape = RoundedCornerShape(28.dp), border = if (on && light) Color(0x55FFFFFF) else null, enabled = on) {
    T(text, sans(20.sp, if (on) Ella.white else if (light) Hue.cream.copy(alpha = 0.62f) else Hue.ink.copy(alpha = 0.55f), FontWeight.Bold, TextAlign.Center), Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) }
/** A line of symbols that came out of what was just done. A long one is written smaller, to stay on one line. */
@Composable internal fun Sum(text: String, light: Boolean = true, size: Float = 23f) = Box(Modifier.heightIn(min = 44.dp).background(if (light) Color(0x33FFFFFF) else Color(0xCCFFFFFF), RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 6.dp).semantics { liveRegion = LiveRegionMode.Polite }, Alignment.Center) { Say(text, style = display(min(size, 600f / text.length / LocalDensity.current.fontScale).coerceAtLeast(13f).sp, if (light) Hue.cream else Hue.ink), glow = if (light) Hue.gold else Color(0xFF9A2F5E)) }
/** A choice, written on a small card. */
@Composable internal fun Card(text: String, modifier: Modifier = Modifier, picked: Boolean = false, on: Boolean = true, size: Float = 17f, color: Color = Color(0xFFFFFBF2), says: String? = null, onClick: () -> Unit) = Press(onClick, modifier.heightIn(min = 50.dp).widthIn(min = 56.dp).let { if (says != null) it.semantics { contentDescription = says } else it }, color = if (picked) Hue.gold else if (on) color else color.copy(alpha = 0.55f), shape = RoundedCornerShape(15.dp), border = if (picked) Color(0xFF9A6A10) else Color(0x33000000), borderWidth = if (picked) 2.5.dp else 1.dp, enabled = on) {
    Say(text, Modifier.padding(horizontal = 12.dp, vertical = 9.dp), sans(size.sp, Hue.ink, if (picked) FontWeight.Bold else FontWeight.SemiBold, TextAlign.Center), Color(0xFF9A2F5E)) }
/** Figures and a rubber, in two rows. */
@Composable internal fun Digits(value: String, modifier: Modifier = Modifier, onValue: (String) -> Unit) = MathKeys(value, onValue, modifier.widthIn(max = 420.dp), listOf("1 2 3 4 5", "6 7 8 9 0 del"), 3)

/** How big one step of a round design may be so that [r] steps each way fit in the room, whatever the phone. */
internal fun fitU(w: Float, h: Float, r: Float, d: Float) = min(min(w, h) / (2 * r), 1.35f * d)
internal fun near10(d: Double) = (d / 10).roundToInt() * 10
internal fun close(a: Offset, b: Offset, r: Float) = (a - b).getDistance() <= r
internal fun turnTo(from: Double, dir: Double) = from + step(norm(from), norm(dir))

