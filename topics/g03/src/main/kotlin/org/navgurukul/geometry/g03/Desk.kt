package org.navgurukul.geometry.g03

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.MathKeys
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.sans
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** The colours of a paper fan on a cool desk. The first row of numbers is always purple and outside, the second always orange and inside. */
internal object Hue {
    val ink = Color(0xFF1B2944); val soft = Color(0xFF52607A)
    val desk = Color(0xFFE2F3EF); val deskLow = Color(0xFFBFE2DD)
    val slat = Color(0xFFFF9A80); val slatDeep = Color(0xFFF2765A); val slat2 = Color(0xFFFFB199); val slat2Deep = Color(0xFFF78E73)
    val cream = Color(0xFFFFF9EA); val gold = Color(0xFFC98A1B)
    val first = Color(0xFF6A2BB8); val second = Color(0xFFB04300)
    val firstWash = Color(0xFFF0E5FC); val secondWash = Color(0xFFFFE8D3)
    val you = Color(0xFF0E7288); val over = Color(0xFFC2185B); val chalk = Color(0xFFFDFBF2)
    val ground = Brush.verticalGradient(listOf(desk, deskLow))
}

// ------------------------------------------------------------------------------------------------ places on the screen

private const val RAD = PI / 180
/** One step in direction [deg], anticlockwise from the right, on a screen whose y goes down. */
internal fun ray(deg: Double) = Offset(cos(deg * RAD).toFloat(), -sin(deg * RAD).toFloat())
internal operator fun Offset.times(k: Double) = this * k.toFloat()
internal fun dirOf(o: Offset) = norm(atan2(-o.y.toDouble(), o.x.toDouble()) / RAD)

/** Where a corner's point [c] lies, and how many pixels one unit is. A scene is about 350 units across, so on a small phone one unit is one dp. */
internal class View(val c: Offset, val u: Float, val w: Float, val h: Float) {
    fun at(deg: Double, r: Double) = c + ray(deg) * (r * u)
    fun deg(o: Offset) = dirOf(o - c)
    fun far(o: Offset) = (o - c).getDistance() / u
    fun on(o: Offset, k: Float = 1f) = View(o, u * k, w, h)
}

/** How far from the point one can go in direction [deg] before the picture ends, in units. */
internal fun View.free(deg: Double, room: Float = 10f): Double { val d = ray(deg); fun to(at: Float, step: Float, end: Float) = if (step > 1e-4f) (end - room * u - at) / step else if (step < -1e-4f) (room * u - at) / step else Float.MAX_VALUE
return (min(to(c.x, d.x, w), to(c.y, d.y, h)) / u).toDouble() }

/** The part of a drawing that has to be seen, in units from the corner's point, y down. */
internal data class Fit(val l: Float, val t: Float, val r: Float, val b: Float) {
    operator fun plus(o: Fit) = Fit(min(l, o.l), min(t, o.t), maxOf(r, o.r), maxOf(b, o.b))
    fun wider(by: Float) = Fit(l - by, t - by, r + by, b + by)
    /** Also what lies [r] units out in direction [deg], with a little room round it. */
    fun and(deg: Double, far: Double, room: Float = 16f): Fit { val o = ray(deg) * far; return this + Fit(o.x - room, o.y - room, o.x + room, o.y + room) }
    /** The same room, moved by [o] units. */
    fun moved(o: Offset) = Fit(l + o.x, t + o.y, r + o.x, b + o.y)
}
/** Room for a slice from [from], [by] degrees wide and [r] long, with its point. */
internal fun reach(from: Double, by: Double, r: Double, room: Float = 14f): Fit { var f = Fit(-10f, -10f, 10f, 10f); val n = (abs(by) / 6).toInt() + 1; for (i in 0..n) f = f.and(from + by * i / n, r, room); return f }
/** Room for a half-round tool whose first zero points along [turn], with its strip. */
internal fun half(turn: Double, r: Double = RIM) = reach(turn - 7, 194.0, r, 4f)

/** How far keys that lie on a scene stay from the sides of the screen. */
internal val SIDE = 14.dp

/** One drawing in all the room it is given, that a finger can touch. When [step] changes while a finger is down, that stroke ends, so one long pull never does two steps. [over] holds the places to tap. With [up] the drawing is [tall] units high, sits in the middle, and has its point that far below its top. With [fit] just that part fills the room, and when it changes the picture glides over. */
@Composable
internal fun Scene(says: String, modifier: Modifier = Modifier.fillMaxSize(), tag: String = "scene", span: Float = 352f, tall: Float = 328f, cx: Float = 0.5f, cy: Float = 0.5f, up: Float? = null, fit: Fit? = null, step: Any? = null, onDown: ((View, Offset) -> Boolean)? = null,
    onMove: (View, Offset, Offset) -> Unit = { _, _, _ -> }, onUp: (View, Offset, Boolean) -> Unit = { _, _, _ -> }, over: @Composable BoxScope.(View) -> Unit = {}, draw: DrawScope.(View, Pen) -> Unit) = BoxWithConstraints(modifier) {
    val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val d = LocalDensity.current.density
    val goal = remember(w, h, span, tall, cx, cy, up, fit) { if (fit == null) { val u = min(w / span, h / tall); View(Offset(w * cx, if (up == null) h * cy else (h - tall * u) / 2 + up * u), u, w, h) }
        else { val u = min(min((w - 20 * d) / (fit.r - fit.l), h / (fit.b - fit.t)), 1.75f * d); View(Offset(w / 2 - (fit.l + fit.r) / 2 * u, h / 2 - (fit.t + fit.b) / 2 * u), u, w, h) } }
    val move: AnimationSpec<Float> = if (LocalStill.current || fit == null) snap() else tween(420, easing = FastOutSlowInEasing); val gx by animateFloatAsState(goal.c.x, move, label = "x"); val gy by animateFloatAsState(goal.c.y, move, label = "y"); val gu by animateFloatAsState(goal.u, move, label = "u")
    val v = if (gx == goal.c.x && gy == goal.c.y && gu == goal.u) goal else View(Offset(gx, gy), gu, w, h); val pen = rememberPen()
    Canvas(Modifier.fillMaxSize().testTag(tag).semantics { contentDescription = says }.then(if (onDown == null) Modifier else Modifier.systemGestureExclusion().fingerFor(step, { onDown(v, it) }, { at, by -> onMove(v, at, by) }, { at, tap -> onUp(v, at, tap) }))) { draw(v, pen) }
    // Says where the corner's point lies and how long 100 units are, for tests that must touch the right place.
    Box(Modifier.offset { IntOffset(v.c.x.roundToInt(), v.c.y.roundToInt()) }.size(with(LocalDensity.current) { (100 * v.u).toDp() }).testTag("point"))
    over(v)
}

/** Something that glides to where it should be. */
@Stable internal class Glide(start: Double, private val scope: CoroutineScope, private val still: Boolean) {
    var v by mutableDoubleStateOf(start); private set
    var busy by mutableStateOf(false); private set
    private var job: Job? = null
    val f get() = v.toFloat()
    fun set(x: Double) { job?.cancel(); busy = false; v = x }
    fun hold() { job?.cancel(); busy = false }
    fun to(goal: Double, ms: Int = 450, then: () -> Unit = {}) { job?.cancel(); if (still || abs(goal - v) < 1e-9) { v = goal; busy = false; then(); return }
        busy = true; val from = v; job = scope.launch { animate(0f, 1f, animationSpec = tween(ms, easing = FastOutSlowInEasing)) { k, _ -> v = from + (goal - from) * k }; v = goal; busy = false; then() } }
}
@Composable internal fun rememberGlide(start: Double = 0.0, vararg key: Any?): Glide { val s = rememberCoroutineScope(); val still = LocalStill.current; return remember(*key) { Glide(start, s, still) } }

// ------------------------------------------------------------------------------------------------ writing on a drawing

internal class Art(val body: Path, val ones: Path, val fives: Path, val tens: Path)
/** Writes numbers on drawings, and keeps the outlines of tools so that they are worked out only once. */
internal class Pen(private val m: TextMeasurer, private val d: Density) {
    private val arts = HashMap<Any, Art>(); private val paths = HashMap<Any, Path>()
    /** An outline that stays the same from frame to frame, worked out once for each [key]. */
    fun path(key: Any, make: Path.() -> Unit) = paths.getOrPut(key) { if (paths.size > 48) paths.clear(); Path().apply(make) }
    fun art(key: Any, make: () -> Art) = arts.getOrPut(key) { if (arts.size > 24) arts.clear(); make() }
    fun lay(text: String, px: Float): TextLayoutResult = m.measure(text, with(d) { display(px.toSp()) })
}
@Composable internal fun rememberPen(): Pen { val m = rememberTextMeasurer(220); val d = LocalDensity.current; return remember(m, d) { Pen(m, d) } }

/** Dashes are asked for on every frame, so each kind is made once. */
private val DASHES = HashMap<Pair<Float, Float>, PathEffect>()
internal fun dashed(on: Float, off: Float): PathEffect = DASHES.getOrPut(on to off) { if (DASHES.size > 80) DASHES.clear(); PathEffect.dashPathEffect(floatArrayOf(on, off)) }

/** Writes [text] with the middle of its letters at [at], [px] tall, turned clockwise by [turn]. */
internal fun DrawScope.write(pen: Pen, text: String, at: Offset, px: Float, color: Color = Hue.ink, turn: Float = 0f, halo: Color? = null) { if (color.alpha < 0.02f) return
    val l = pen.lay(text, px); val o = at - Offset(l.size.width / 2f, l.firstBaseline - px * 0.31f)
    rotate(turn, at) { if (halo != null) drawText(l, halo, o, drawStyle = Stroke(px * 0.3f, join = StrokeJoin.Round)); drawText(l, color, o) } }
/** A number on a small round label. */
internal fun DrawScope.label(pen: Pen, text: String, at: Offset, px: Float, color: Color, ground: Color = Color.White) { val l = pen.lay(text, px); val w = l.size.width + px * 0.8f; val h = px * 1.45f
    drawRoundRect(Color(0x22000000), at - Offset(w / 2, h / 2 - px * 0.12f), Size(w, h), CornerRadius(h / 2)); drawRoundRect(ground, at - Offset(w / 2, h / 2), Size(w, h), CornerRadius(h / 2)); drawRoundRect(color, at - Offset(w / 2, h / 2), Size(w, h), CornerRadius(h / 2), Stroke(px * 0.11f)); write(pen, text, at, px, color) }
/** Keeps a label inside the drawing. */
internal fun View.keep(o: Offset, mx: Float = 26f, my: Float = 14f) = Offset(o.x.coerceIn(min(mx * u, w / 2), maxOf(w - mx * u, w / 2)), o.y.coerceIn(min(my * u, h / 2), maxOf(h - my * u, h / 2)))

// ------------------------------------------------------------------------------------------------ corners, fans, tools

/** The slice from [from], [by] degrees anticlockwise (clockwise below 0). */
internal fun DrawScope.slice(v: View, from: Double, by: Double, r: Double, color: Color) { val p = (r * v.u).toFloat(); drawArc(color, -from.toFloat(), -by.toFloat(), true, v.c - Offset(p, p), Size(2 * p, 2 * p)) }
internal fun DrawScope.bow(v: View, from: Double, by: Double, r: Double, color: Color, w: Float, dash: Boolean = false, round: Boolean = false) { val p = (r * v.u).toFloat(); drawArc(color, -from.toFloat(), -by.toFloat(), false, v.c - Offset(p, p), Size(2 * p, 2 * p), style = Stroke(w * v.u, cap = if (round) StrokeCap.Round else StrokeCap.Butt, pathEffect = if (dash) dashed(6 * v.u, 5 * v.u) else null)) }
internal fun DrawScope.arm(v: View, deg: Double, len: Double, color: Color = Hue.ink, w: Float = 4.2f, dash: Boolean = false, from: Double = 0.0) = drawLine(color, v.at(deg, from), v.at(deg, len), w * v.u, StrokeCap.Round, if (dash) dashed(w * 1.9f * v.u, w * 2.5f * v.u) else null)
internal fun DrawScope.corner(v: View, c: Corner, color: Color = Hue.ink, w: Float = 4.2f) { arm(v, c.from, c.a.toDouble(), color, w); arm(v, c.end, c.b.toDouble(), color, w); drawCircle(color, 5.2f * v.u, v.c) }
/**
 * One arm that lies over a tool with rim [r]: full where the plastic is plain, a thin line where it crosses the two rows of numbers and the marks, and full again past the rim.
 * So the corner can be seen, and so can the number under it. [on] is its colour on the tool, [out] beside it.
 */
internal fun DrawScope.sight(v: View, deg: Double, len: Double, r: Double = RIM, on: Color = Hue.ink, out: Color = on, w: Float = 4.2f) { arm(v, deg, min(len, r - 47), on, w); if (len > r - 47) arm(v, deg, min(len, r + 2), on, 1.5f, from = r - 47); if (len > r + 6) arm(v, deg, len, out, w, from = r + 5) }
/** Both arms of a corner over a tool. The point shows through the tool's hole. */
internal fun DrawScope.over(v: View, c: Corner, r: Double = RIM) { sight(v, c.from, c.a.toDouble(), r); sight(v, c.end, c.b.toDouble(), r); drawCircle(Hue.ink, 3.4f * v.u, v.c) }
/** Arms too short to reach a rim [r] units out, run on with a ruler. */
internal fun DrawScope.longer(v: View, c: Corner, r: Double) { if (c.a < r - 2) arm(v, c.from, r, Hue.soft, 1.7f, dash = true, from = c.a + 5.0); if (c.b < r - 2) arm(v, c.end, r, Hue.soft, 1.7f, dash = true, from = c.b + 5.0) }
/** The names A, O and B, for those who talk in letters. A and B stand beside the ends of their arms, outside the corner; O lies on the empty side. */
internal fun DrawScope.letters(v: View, pen: Pen, c: Corner, color: Color = Hue.ink, beside: Double = 14.0) { val px = 17 * v.u; write(pen, "A", v.keep(v.at(c.from, c.a - 5.0) + ray(c.from - 90) * (beside * v.u), 10f, 10f), px, color); write(pen, "B", v.keep(v.at(c.end, c.b - 5.0) + ray(c.end + 90) * (beside * v.u), 10f, 10f), px, color); write(pen, "O", v.at(c.from + c.t / 2.0 + 180, 17.0), px, color) }
/** Someone's guess: a dashed arm with a word at its end. */
internal fun DrawScope.guessArm(v: View, pen: Pen, deg: Double, len: Double, word: String, line: Color = Hue.you) { arm(v, deg, len, line, 3.6f, dash = true); label(pen, word, v.keep(v.at(deg, len + 14), 34f), 13 * v.u, Hue.you) }

internal const val FAN = 132.0
/**
 * A paper fan, [open] degrees wide from direction [from]; [way] −1 opens it clockwise. Every slat is 10° and folded once, at 5°. With [pleats] the last slat is opened into
 * its ten thin pleats; on a small fan only those inside the corner are drawn, for the others would be a smudge past its arm. What lies past [stop] sticks out of the corner and is shown so.
 */
internal fun DrawScope.fan(v: View, pen: Pen, from: Double, open: Double, way: Int = 1, r: Double = FAN, row: Color = Hue.first, numbers: Boolean = true, pleats: Float = 0f, stop: Double = 999.0, rivet: Boolean = true, alpha: Float = 1f) {
    fun Color.a() = copy(alpha = this.alpha * alpha)
    fun d(x: Double) = from + way * x
    val whole = open.let { if (it % 10 > 9.999) ceil(it) else it }; val spread = pleats > 0 && whole % 10 > 0.01; val solid = if (spread) (whole / 10).toInt() * 10.0 else whole
    if (solid > 0.05) {
        bow(v, d(0.0), way * solid, r + 1.5, Color(0x1F000000).a(), 5f)
        var i = 0; while (i * 5 < solid - 0.01) { val lo = i * 5.0; val by = min(5.0, solid - lo); val even = i / 2 % 2 == 0; val lit = i % 2 == 0
            slice(v, d(lo), way * by, r, (if (even) (if (lit) Hue.slat else Hue.slatDeep) else if (lit) Hue.slat2 else Hue.slat2Deep).a()); i++ }
        bow(v, d(0.0), way * solid, r * 0.885, Hue.cream.a(), (r * 0.19).toFloat()); bow(v, d(0.0), way * solid, r * 0.985, Hue.gold.a(), (r * 0.018).toFloat())
        var k = 0; while (k <= solid + 0.01) { drawLine((if (k % 10 == 0) Color.White.copy(alpha = 0.85f) else Color(0x33A03A20)).a(), v.at(d(k.toDouble()), 12.0), v.at(d(k.toDouble()), r * 0.79), (if (k % 10 == 0) 1.5f else 1f) * v.u); if (k % 10 == 0) drawLine(Hue.gold.a(), v.at(d(k.toDouble()), r * 0.79), v.at(d(k.toDouble()), r), 1.1f * v.u); k += 5 }
        if (numbers) { val px = (r * 0.088 * v.u).toFloat(); var n = 10; while (n <= solid + 0.01) { val back = (if (n < 100) 3.9 else 5.4); val at = d(n - back); write(pen, "$n", v.at(at, r * 0.885), px, row.a(), (90 - at).toFloat()); n += 10 } } }
    if (spread) { val base = solid; val out = r * (1 + 0.055 * pleats)
        for (j in 0..9) { val inside = base + j + 1 <= whole + 0.01; if (inside) { slice(v, d(base + j), way * 1.0, out, (if (j % 2 == 0) Hue.slatDeep else Hue.cream).a()) } else if (r > 100) drawLine(Hue.soft.copy(alpha = 0.45f * pleats * alpha), v.at(d(base + j + 1), r * 0.3), v.at(d(base + j + 1), out), 0.9f * v.u) }
        val here = whole - base; bow(v, d(base), way * here, out - 1, Hue.gold.a(), 2.2f) }
    if (whole > stop + 0.05) { slice(v, d(stop), way * (whole - stop), r + 3, Hue.over.copy(alpha = 0.55f * alpha)); bow(v, d(stop), way * (whole - stop), r + 5, Hue.over.a(), 4f) }
    if (rivet) { drawCircle(Hue.gold.a(), 7.5f * v.u, v.c); drawCircle(Color(0xFFF4D58A).a(), 4f * v.u, v.c - Offset(1.2f, 1.2f) * v.u) }
}
/** The bead that pulls the fan, just past its rim so that the finger hides nothing. */
internal fun DrawScope.grip(v: View, deg: Double, r: Double = FAN + 18, color: Color = Hue.ink, pulse: Float = 0f) { val o = v.at(deg, r); drawLine(color, v.at(deg, r - 18), o, 2.4f * v.u); drawCircle(color.copy(alpha = 0.16f), (17 + 5 * pulse) * v.u, o); drawCircle(Color.White, 13.5f * v.u, o); drawCircle(color, 11.5f * v.u, o)
    // Two small heads: it goes round, both ways.
    val out = ray(deg) * (3.6 * v.u); for (s in -1..1 step 2) { val along = ray(deg + 90 * s); val tip = o + along * (6.5 * v.u); val back = tip - along * (4.0 * v.u); drawLine(Color.White, back + out, tip, 2f * v.u, StrokeCap.Round); drawLine(Color.White, back - out, tip, 2f * v.u, StrokeCap.Round) } }

/** The bead as something to find by name. Fingers pass through to the drawing under it. */
@Composable internal fun Bead(v: View, deg: Double, r: Double = FAN + 18, says: String = "The bead", onTap: () -> Unit) = QuietSpot(says, v.at(deg, r), onTap = onTap)

internal enum class Skin(val body: Color, val edge: Color, val tick: Color) { PAPER(Color(0xF2FFF6E4), Color(0xFFE58B72), Hue.ink), GLASS(Color(0xB8F2FAFF), Color(0xFF5E93B0), Hue.ink), BRASS(Color(0xFFF3D083), Color(0xFF8A5A10), Color(0xFF3B2703)) }
internal const val RIM = 134.0
private fun toolArt(r: Float, lo: Int, hi: Int, step: Int, foot: Float, u: Float): Art {
    fun p(deg: Double, k: Float) = ray(deg) * k
    fun Path.to(o: Offset) = lineTo(o.x, o.y)
    fun Path.go(o: Offset) = moveTo(o.x, o.y)
    val body = Path().apply { val box = androidx.compose.ui.geometry.Rect(Offset.Zero, r)
        if (lo == 0 && hi == 180) { moveTo(r, foot); lineTo(r, 0f); arcTo(box, 0f, -180f, false); lineTo(-r, foot); close() }
        else { // A broken edge at each end, and the hole still there.
            fun jag(deg: Double, out: Boolean) { val n = 9; for (i in if (out) 0..n else n downTo 0) { val k = i / n.toFloat(); to(p(deg + (if (i % 2 == 0) 2.6 else -1.8) * (0.4 + k), r * (0.1f + 0.9f * k))) } }
            go(p(lo - 4.0, r * 0.1f)); jag(lo - 4.0, true); arcTo(box, -(lo - 4f), -(hi - lo + 8f), false); jag(hi + 4.0, false); to(p(hi + 60.0, r * 0.1f)); to(p(hi + 110.0, r * 0.1f)); to(p(lo - 70.0, r * 0.1f)); close() } }
    fun ticks(which: (Int) -> Boolean, long: Float) = Path().apply { for (a in lo..hi) if (which(a)) { go(p(a.toDouble(), r - 1.5f * u)); to(p(a.toDouble(), r - long * u)) } }
    return if (step == 1) Art(body, ticks({ it % 5 != 0 }, 5.5f), ticks({ it % 10 == 5 }, 9f), ticks({ it % 10 == 0 }, 11.5f)) else Art(body, Path(), Path(), ticks({ it % step == 0 }, 20f)) }
/**
 * A half-round tool with its hole at [at] and its first zero in direction [turn]. [lo]..[hi] is the part that is left of it. [step] 1 marks every degree; anything else
 * marks only those and has no numbers. [strip]: plastic goes on below the zero line, as on most bought ones.
 */
internal fun DrawScope.tool(v: View, pen: Pen, turn: Double, at: Offset = v.c, r: Double = RIM, lo: Int = 0, hi: Int = 180, step: Int = 1, skin: Skin = Skin.GLASS, strip: Boolean = lo == 0, one: Float = 1f, two: Float = 1f, alpha: Float = 1f) {
    val u = v.u; val rp = (r * u).toFloat(); val foot = if (strip) (EDGE_DEEP * r * u).toFloat() else 0f; val art = pen.art(listOf(rp, lo, hi, step, foot)) { toolArt(rp, lo, hi, step, foot, u) }
    fun Color.a() = copy(alpha = this.alpha * alpha)
    translate(at.x, at.y) { rotate(-turn.toFloat(), Offset.Zero) { val w = View(Offset.Zero, u, v.w, v.h)
        translate(0f, 2.5f * u) { drawPath(art.body, Color(0x18000000).a()) }
        drawPath(art.body, skin.body.a())
        if (step == 1) { bow(w, lo.toDouble(), (hi - lo).toDouble(), r - 21, Hue.firstWash.copy(alpha = 0.75f * alpha * one), 15f); bow(w, lo.toDouble(), (hi - lo).toDouble(), r - 37, Hue.secondWash.copy(alpha = 0.8f * alpha * two), 15f) }
        drawPath(art.body, skin.edge.a(), style = Stroke(1.6f * u, join = StrokeJoin.Round))
        drawPath(art.ones, skin.tick.copy(alpha = 0.65f * alpha), style = Stroke(0.8f * u)); drawPath(art.fives, skin.tick.a(), style = Stroke(1.1f * u)); drawPath(art.tens, skin.tick.a(), style = Stroke((if (step == 1) 1.5f else 2.4f) * u))
        if (lo == 0) drawLine(skin.edge.a(), Offset(-rp, 0f), Offset(rp, 0f), 1.3f * u)
        if (step == 1) for (n in (lo + 9) / 10 * 10..hi step 10) { val t = (90 - n).toFloat(); val px = 11.4f * u * (r / RIM).toFloat().coerceAtLeast(0.85f)
            // The two ends would hang over the edge, so they stand a little inside.
            val nudge = if (strip) 0.0 else if (n == 0) 3.2 else if (n == 180) -3.2 else 0.0
            write(pen, "$n", ray(n + nudge) * ((r - 21) * u), px, Hue.first.copy(alpha = one * alpha), t); write(pen, "${180 - n}", ray(n + nudge) * ((r - 37) * u), px * (if (n <= 80) 0.88f else 0.96f), Hue.second.copy(alpha = two * alpha), t) }
        drawCircle(Color.White.a(), 5.5f * u, Offset.Zero); drawCircle(skin.edge.a(), 5.5f * u, Offset.Zero, style = Stroke(1.6f * u)); drawLine(skin.edge.a(), Offset(0f, -9 * u), Offset(0f, 9 * u), 1f * u); drawLine(skin.edge.a(), Offset(-9 * u, 0f), Offset(9 * u, 0f), 1f * u) } }
}

// ------------------------------------------------------------------------------------------------ the frame round every scene

/** The scene on top, from one side of the screen to the other, the words and the signs under it, near the thumb. The words keep their place while they change, so the scene never jumps. [side] keeps a scene away from the sides. */
@Composable
internal fun Page(say: String, ground: Brush, light: Boolean = false, line: String? = null, top: (@Composable () -> Unit)? = null, glow: Color = if (light) Color(0xFFFFD98A) else Hue.second, side: Dp = 0.dp, pad: @Composable ColumnScope.() -> Unit = {}, scene: @Composable BoxScope.() -> Unit) {
    // Room for two lines of words, or for three when the letters are large, so that new words never squeeze the scene.
    val ink = if (light) Hue.chalk else Hue.ink; val font = LocalDensity.current.fontScale; val lines = if (font > 1.15f) 3 else 2
    Column(Modifier.fillMaxSize().background(ground).padding(top = 10.dp, bottom = 12.dp), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
        if (top != null) Box(Modifier.padding(horizontal = SIDE)) { top() }
        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = side), content = scene)
        Box(Modifier.fillMaxWidth().padding(horizontal = SIDE).heightIn(min = (26 * lines * font).dp).semantics { liveRegion = LiveRegionMode.Polite }, Alignment.Center) { Say(say, style = sans(18.sp, ink, FontWeight.SemiBold, TextAlign.Center), glow = glow) }
        if (line != null) Box(Modifier.fillMaxWidth().padding(horizontal = SIDE).heightIn(min = (34 * font).dp), Alignment.Center) { if (line.isNotEmpty()) Geo(line, style = display(23.sp, ink)) }
        Column(Modifier.fillMaxWidth().padding(horizontal = SIDE), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally, content = pad) }
}
/** Buttons side by side. */
@Composable internal fun Keys(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) = Row(modifier.fillMaxWidth().heightIn(min = 54.dp), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically, content)
/** The main button. While it waits it is pale, and the words above say what for. */
@Composable internal fun Go(text: String, on: Boolean = true, modifier: Modifier = Modifier, light: Boolean = false, onClick: () -> Unit) = Press(onClick, modifier.heightIn(min = 54.dp).widthIn(min = 104.dp), color = if (on) Ella.purple else if (light) Color(0x33FFFFFF) else Color(0x1A1B2944), shape = RoundedCornerShape(30.dp), border = null, enabled = on) {
    // With large letters a little smaller, so that the words stay on one line beside the other keys.
    val big = LocalDensity.current.fontScale > 1.15f; T(text, display(if (big) 19.5.sp else 22.sp, if (on) Color.White else if (light) Hue.chalk.copy(alpha = 0.75f) else Hue.ink.copy(alpha = 0.6f)), Modifier.padding(horizontal = if (big) 14.dp else 20.dp, vertical = 10.dp)) }
/** A small round key such as +10, for those who would rather tap than pull. */
@Composable internal fun Step(text: String, says: String, on: Boolean = true, onTap: () -> Unit) = Press(onTap, Modifier.heightIn(min = 50.dp).widthIn(min = 50.dp).semantics { contentDescription = says }, color = Color.White.copy(alpha = if (on) 1f else 0.4f), shape = CircleShape, border = Color(0x331B2944), enabled = on) { T(text, sans(16.sp, Hue.ink.copy(alpha = if (on) 1f else 0.4f), FontWeight.Bold), Modifier.padding(horizontal = 9.dp)) }
/** Turns something by a small step. [way] 1 is anticlockwise. */
@Composable internal fun TurnKey(way: Int, says: String = if (way > 0) "Turn anticlockwise" else "Turn clockwise", on: Boolean = true, onTap: () -> Unit) = Press(onTap, Modifier.size(50.dp).semantics { contentDescription = says }, color = Color.White.copy(alpha = if (on) 1f else 0.4f), shape = CircleShape, border = Color(0x331B2944), enabled = on) {
    Canvas(Modifier.size(26.dp)) { val v = View(center, size.width / 26f, size.width, size.height); val ink = Hue.ink.copy(alpha = if (on) 1f else 0.4f); val from = if (way > 0) -30.0 else 210.0; bow(v, from, way * 220.0, 9.5, ink, 2.6f, round = true); val e = from + way * 226.0; val tip = v.at(e + way * 16, 9.5); val a = v.at(e - way * 8, 14.5); val b = v.at(e - way * 8, 4.5); drawPath(Path().apply { moveTo(tip.x, tip.y); lineTo(a.x, a.y); lineTo(b.x, b.y); close() }, ink) } }
/** A slip of paper with words on it, to choose or to hand to someone. */
@Composable internal fun Slip(text: String, modifier: Modifier = Modifier, picked: Boolean = false, on: Boolean = true, size: Float = 16f, says: String? = null, onTap: () -> Unit) = Press(onTap, modifier.heightIn(min = 48.dp).then(if (says != null) Modifier.semantics { contentDescription = says } else Modifier), color = if (picked) Color(0xFFFFE2A8) else Color.White.copy(alpha = if (on) 1f else 0.4f), shape = RoundedCornerShape(12.dp), border = if (picked) Hue.gold else Color(0x331B2944), borderWidth = if (picked) 2.5.dp else 1.dp, enabled = on) {
    Say(text, Modifier.padding(horizontal = 11.dp, vertical = 9.dp), sans(size.sp, Hue.ink.copy(alpha = if (on) 1f else 0.45f), FontWeight.SemiBold, TextAlign.Center), Hue.second) }

/** A straight strip of numbers from 0 to 180 to say how wide something looks. It is straight on purpose: a curved one would show the answer. */
@Composable
internal fun Strip(said: Int?, truth: Int? = null, modifier: Modifier = Modifier, onSay: ((Int) -> Unit)? = null) = BoxWithConstraints(modifier.fillMaxWidth().height(66.dp)) {
    val pen = rememberPen(); val w = constraints.maxWidth.toFloat(); val d = LocalDensity.current.density; val m = 20 * d
    fun x(n: Double) = m + (w - 2 * m) * (n / 180).toFloat()
    fun n(x: Float) = ((x - m) / (w - 2 * m) * 180).roundToInt().coerceIn(0, 180)
    val live = if (onSay == null) Modifier else Modifier.finger({ onSay(n(it.x)); true }, { at, _ -> onSay(n(at.x)) })
    Canvas(Modifier.fillMaxSize().testTag("strip").then(live).semantics { contentDescription = "Strip of numbers from 0 to 180" + (said?.let { ". You are at $it degrees" } ?: ""); if (onSay != null) { progressBarRangeInfo = ProgressBarRangeInfo((said ?: 0).toFloat(), 0f..180f); setProgress { onSay(it.roundToInt().coerceIn(0, 180)); true } } }) {
        val t = 33 * d; val b = size.height - 3 * d; drawRoundRect(Color(0x22000000), Offset(m - 13 * d, t + 2 * d), Size(w - 2 * m + 26 * d, b - t), CornerRadius(7 * d)); drawRoundRect(Hue.cream, Offset(m - 13 * d, t), Size(w - 2 * m + 26 * d, b - t), CornerRadius(7 * d))
        for (k in 0..180 step 5) { val long = if (k % 30 == 0) 10 else if (k % 10 == 0) 7 else 4; drawLine(Hue.soft, Offset(x(k.toDouble()), t), Offset(x(k.toDouble()), t + long * d), (if (k % 30 == 0) 1.8f else 1f) * d) }
        for (k in 0..180 step 30) write(pen, "$k", Offset(x(k.toDouble()), t + 19.5f * d), 13.5f * d, Hue.soft)
        // Two flags that would cover each other lean apart.
        fun flag(at: Double, text: String, color: Color, lean: Float) { val o = Offset(x(at), t); drawLine(color, Offset(o.x, t - 9 * d), Offset(o.x, b), 2.6f * d, StrokeCap.Round); label(pen, text, Offset((o.x + lean).coerceIn(24 * d, w - 24 * d), 14.5f * d), 15 * d, color) }
        val apart = if (said == null || truth == null) 999f else abs(x(min(said, 180).toDouble()) - x(truth.toDouble())) / d; val lean = if (apart >= 56) 0f else (56 - apart) / 2 * d * if (said!! <= truth!!) 1 else -1
        if (truth != null && truth != said) flag(truth.toDouble(), "$truth°", Hue.over, lean)
        // More than half a turn lies past the end of the strip.
        if (said != null) flag(min(said, 180).toDouble(), if (said > 180) "$said° ›" else "$said°", Hue.you, if (truth == said) 0f else -lean) else if (onSay != null) { val o = Offset(x(0.0), t); drawCircle(Hue.you.copy(alpha = 0.2f), 17 * d, Offset(o.x, t - 10 * d)); drawCircle(Hue.you, 11 * d, Offset(o.x, t - 10 * d)); val c = Offset(o.x + 4 * d, t - 10 * d); for (s in -1..1 step 2) drawLine(Color.White, c + Offset(-7 * d, 5 * s * d), c, 2.4f * d, StrokeCap.Round) } } }

private val DIGITS = listOf("1 2 3 4 5", "6 7 8 9 0 del")
/** Types a number of degrees. Nothing is wider than a whole turn, so more than 360 is not taken. */
@Composable
internal fun NumberPad(typed: String, onTyped: (String) -> Unit, go: String = "That wide", light: Boolean = false, onGo: (Int) -> Unit) { val n = typed.toIntOrNull(); val fine = n != null && n in 1..360
    Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Box(Modifier.heightIn(min = 54.dp).widthIn(min = 104.dp).background(Color.White, RoundedCornerShape(16.dp)).semantics(mergeDescendants = true) { contentDescription = if (typed.isEmpty()) "Nothing written yet" else "You wrote $typed degrees" }, Alignment.Center) { T(if (typed.isEmpty()) "?°" else "$typed°", display(28.sp, if (typed.isEmpty()) Hue.soft else Hue.ink), Modifier.padding(horizontal = 10.dp)) }
        Go(if (n != null && n > 360) "360° at most" else go, fine, Modifier.weight(1f), light) { if (fine) onGo(n!!) } }
    MathKeys(typed, onTyped, keys = DIGITS, max = 3) }
