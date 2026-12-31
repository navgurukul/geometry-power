package org.navgurukul.geometry.g09

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

// Three sticks: lying loose, laid along the longest, lifted by a finger. The two short ones are pinned to the ends of the longest and lie ON it, so flat is truly flat.

internal fun num(x: Double): String { val v = Math.round(x * 10) / 10.0; return (if (v == Math.rint(v)) "${v.toInt()}" else "$v").replace("-", "−") }
/** 4 + 6 > 9, always the hard check: the two shorter against the longest. */
internal fun check(t: List<Int>): String { val (s, m, l) = t.sorted(); return "$s + $m ${if (s + m > l) ">" else if (s + m == l) "=" else "<"} $l" }

/** Where three sticks lie on the screen once the shorter two are pinned to the longest. */
internal class Seat(val t: List<Double>, r: Rect, u: Float, val tilt: Double = 0.0, most: Float = 26f) { val lay: Lay; val who: List<Int>; val k: Float; val o: Offset
    init { val (l, w) = Lay.of(t); lay = l; who = w; val high = if (l.closes) l.top.y else 0.0; val lean = sin(abs(tilt) * PI / 180) * l.l
        k = minOf((r.width - 52 * u) / l.l.toFloat(), (r.height - 62 * u) / max(high + lean, 1.0).toFloat(), most * u); val along = ray(tilt); val up = ray(tilt + 90); val mid = along * (l.l / 2 * k) + up * (high * k * 0.5)
        o = r.center + Offset(0f, 4 * u) - mid }
    fun at(p: P) = o + ray(tilt) * (p.x * k) + ray(tilt + 90) * (p.y * k)
    val end get() = at(P(lay.l, 0.0))
    fun left(lift: Double) = at(lay.tipLeft(lift)); fun right(lift: Double) = at(lay.tipRight(lift)) }

/** Three sticks on their pins at any lift. [says] writes the lengths, in the order the sticks were given. */
internal fun DrawScope.pinned(set: GeoSetter, s: Seat, liftL: Double, liftR: Double, u: Float, says: List<String?> = s.t.map { num(it) }, woods: List<Wood> = Woods.three, fill: Boolean = true) { val (i, j, k) = s.who; val a = s.o; val b = s.end; val tl = s.left(liftL); val tr = s.right(liftR); val met = s.lay.closes && (tl - tr).getDistance() < 1.5f * u
    if (met && fill) drawPath(pathOf(listOf(a, b, tl)), Hue.brass.copy(alpha = 0.28f)); stick(a, b, woods[i], 19 * u, u); stick(a, tl, woods[j], 12 * u, u); stick(b, tr, woods[k], 12 * u, u); pin(a, u); pin(b, u); if (met) pin(tl, u)
    val down = ray(s.tilt - 90); val low = liftL < 12 && liftR < 12; says[i]?.let { stamp(set, it, (a + b) / 2f + down * (26 * u), u) }
    says[j]?.let { val m = (a + tl) / 2f; if (low) stamp(set, it, m - down * (25 * u), u) else length(set, it, a, tl, u, -down + ray(s.tilt + 180) * 0.6f) }; says[k]?.let { val m = (b + tr) / 2f; if (low) stamp(set, it, m - down * (25 * u), u) else length(set, it, b, tr, u, -down + ray(s.tilt) * 0.6f) } }

/** The whole story of three sticks as [g] goes from 0 to 1: they lie on the longest, then rise and meet, or try and fail. */
internal fun DrawScope.laying(set: GeoSetter, s: Seat, g: Float, u: Float, says: List<String?> = s.t.map { num(it) }, woods: List<Wood> = Woods.three, light: Boolean = false, unit: String = "") { val lay = s.lay; val up = part(g, 0.35f, 0.85f).toDouble(); val wob = sin((g - 0.35f).coerceIn(0f, 0.5f) * 2 * PI) * 24; val down = ray(s.tilt - 90)
    if (lay.closes) pinned(set, s, lay.upLeft * up, lay.upRight * up, u, says, woods) else { if (g in 0.36f..0.99f) { chalkArc(s.o, (lay.left * s.k).toFloat(), s.tilt, s.tilt + 24, u, if (light) Hue.chalk else Hue.pale); chalkArc(s.end, (lay.right * s.k).toFloat(), 156 + s.tilt, 180 + s.tilt, u, if (light) Hue.chalk else Hue.pale) }; pinned(set, s, wob, wob, u, says, woods) }
    val a = s.left(0.0); val b = s.right(0.0); val good = if (light) Color(0xFFFFE08A) else Hue.tealDeep; val bad = if (light) Color(0xFFFFC2AE) else Hue.tomatoDeep
    if (lay.closes && g in 0.05f..0.34f) { bracket(b, a, -down * (15 * u), u, good); stamp(set, "${num(lay.spare)}$unit to spare", (a + b) / 2f - down * (52 * u), u, Color.White, Hue.tealDeep, 15f) }
    if (!lay.closes && (g < 0.35f || g > 0.86f)) if (lay.flat) { drawCircle(bad, 11 * u, a, style = androidx.compose.ui.graphics.drawscope.Stroke(2.4f * u)); stamp(set, "no inside", a - down * (54 * u), u, Color.White, Hue.tomatoDeep, 15f) } else { bracket(a, b, -down * (13 * u), u, bad); stamp(set, "${num(-lay.spare)}$unit short", (a + b) / 2f - down * (56 * u), u, Color.White, Hue.tomatoDeep, 15f) } }

/** Where one stick lies: its middle on the screen, and its slant. */
internal class Lie(val mid: Offset, val deg: Double) { fun a(long: Float) = mid - ray(deg) * (long / 2); fun b(long: Float) = mid + ray(deg) * (long / 2)
    fun to(o: Lie, g: Float) = Lie(mix(mid, o.mid, g), deg + shortWay(deg, o.deg).let { if (it > 90) it - 180 else if (it < -90) it + 180 else it } * g) }
/** Sticks thrown down: every one at its own slant, none crossing. [long] in pixels. */
internal fun scattered(r: Rect, long: List<Float>, u: Float, rng: Random): List<Lie> { val each = r.height / long.size; return long.mapIndexed { i, l -> val room = max(0f, (r.width - l) / 2 - 20 * u); val steep = min(14.0, Math.toDegrees(kotlin.math.asin(((each - 34 * u) / l).coerceIn(0.02f, 0.9f).toDouble()))); val d = (0.35 + 0.65 * rng.nextDouble()) * steep * (if (rng.nextBoolean()) 1 else -1)
    Lie(Offset(r.center.x + room * (rng.nextFloat() * 2 - 1) * 0.9f, r.top + each * (i + 0.5f)), d) } }
internal fun DrawScope.loose(set: GeoSetter, lies: List<Lie>, long: List<Float>, says: List<String>, u: Float, woods: List<Wood> = Woods.three, thick: Float = 14f, size: Float = 16f) { for (i in lies.indices) { val a = lies[i].a(long[i]); val b = lies[i].b(long[i]); stick(a, b, woods[i % 3], thick * u, u); if (long[i] < 58 * u) stamp(set, says[i], b + Offset(24 * u, 0f), u, size = size) else stamp(set, says[i], (a + b) / 2f, u, size = size) } }
/** The seat of each stick when laid, so loose sticks can travel there without changing length. */
internal fun Seat.lies(): List<Lie> { val out = arrayOfNulls<Lie>(3); out[who[0]] = Lie((o + end) / 2f, tilt); out[who[1]] = Lie((o + left(0.0)) / 2f, tilt); out[who[2]] = Lie((end + right(0.0)) / 2f, tilt); return out.map { it!! } }

// ---------------------------------------------------------------------------------------------------------------- lifted by a finger

/** Two sticks on pins that a finger can swing. Wrong sets are never snapped shut. */
internal class Swing(val t: List<Int>) { val lay: Lay; val who: List<Int>; init { val (l, w) = Lay.ofInts(t); lay = l; who = w }
    var l by mutableFloatStateOf(0f); var r by mutableFloatStateOf(0f); var topL by mutableFloatStateOf(0f); var topR by mutableFloatStateOf(0f); var joined by mutableStateOf(false); var goal by mutableStateOf<Pair<Float, Float>?>(null)
    /** How many times a tip was let go, and which were ever lifted. */
    var tries by mutableIntStateOf(0); var liftedL by mutableStateOf(false); var liftedR by mutableStateOf(false)
    val apart get() = lay.tipLeft(l.toDouble()) far lay.tipRight(r.toDouble())
    fun set(i: Int, deg: Float) { val up = (if (i == 0) lay.upLeft else lay.upRight).toFloat(); val other = if (i == 0) topR >= lay.upRight - 4 else topL >= lay.upLeft - 4
        val v = if (lay.closes && other && abs(deg - up) < 5) up else deg.coerceIn(0f, 170f); if (i == 0) { l = v; topL = max(topL, v); if (v > 8) liftedL = true } else { r = v; topR = max(topR, v); if (v > 8) liftedR = true }; if (lay.closes && abs(l - lay.upLeft) < 0.7 && abs(r - lay.upRight) < 0.7) { l = lay.upLeft.toFloat(); r = lay.upRight.toFloat(); joined = true } }
    /** Without dragging: both tips go up together, or down again. */
    fun lift() { goal = if (lay.closes) lay.upLeft.toFloat() to lay.upRight.toFloat() else if (up) 0f to 0f else 34f to 34f }
    fun flat() { goal = 0f to 0f }
    /** Sticks that cannot meet are standing up, so the next thing to do with both is to lay them down. */
    val up get() = !lay.closes && (l > 10 || r > 10)
    fun step(dt: Float, still: Boolean) { val (a, b) = goal ?: return; val most = if (still) 999f else 95 * dt; fun near(x: Float, to: Float) = x + (to - x).coerceIn(-most, most)
        val nl = near(l, a); val nr = near(r, b); l = nl; r = nr; topL = max(topL, nl); topR = max(topR, nr); if (nl > 8) liftedL = true; if (nr > 8) liftedR = true; if (abs(l - a) < 0.01f && abs(r - b) < 0.01f) { goal = null; tries++; if (lay.closes && a > 0) joined = true } } }

/** The swinging sticks, filling the scene. [chalk]: leave a trace of each swing. */
@Composable internal fun BoxWithConstraintsScope.SwingBench(s: Swing, stage: Stage, light: Boolean = true, tilt: Double = 0.0, over: DrawScope.(Seat, Float) -> Unit = { _, _ -> }) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo()
    // Room for the highest swing, not only for the roof they make.
    val seat = remember(s, w, h) { swingSeat(s.t, w, h, d, tilt) }
    var held by remember(s) { mutableStateOf(emptySet<Int>()) }
    LaunchedEffect(s.joined) { if (s.joined) { sounds.good(); buzz() } }
    rememberFrames(s.goal != null) { s.step(it, stage.still) }
    fun tip(i: Int) = if (i == 0) seat.left(s.l.toDouble()) else seat.right(s.r.toDouble())
    fun lift(i: Int, p: Offset): Float { val v = p - (if (i == 0) seat.o else seat.end); val a = norm(atan2(-v.y, v.x) * 180 / PI - tilt); val b = if (i == 0) a else norm(180 - a); return (if (b > 260) 0.0 else b).toFloat() }
    Canvas(Modifier.fillMaxSize().testTag("swing").semantics { contentDescription = "Sticks of ${s.t.joinToString(", ")}. The two shorter ones swing on the ends of the longest. " + if (s.joined) "Their tips have met." else "Their tips are ${num(s.apart)} apart." }.thumbs(
        grab = { p, held0 -> if (s.joined) -1 else { val i = (0..1).filter { it !in held0 }.minByOrNull { (tip(it) - p).getDistance() } ?: -1; if (i >= 0 && (tip(i) - p).getDistance() < 46 * d) { s.goal = null; held = held + i; i } else -1 } }, move = { i, p -> if (!s.joined) s.set(i, lift(i, p)) }, lift = { i -> held = held - i; s.tries++ })) { val u = d
        for (i in 0..1) { val top = (if (i == 0) s.topL else s.topR).toDouble(); if (top > 3) { val c = if (i == 0) seat.o else seat.end; val r = ((if (i == 0) s.lay.left else s.lay.right) * seat.k).toFloat(); if (i == 0) chalkArc(c, r, tilt, tilt + top, u, if (light) Hue.chalk else Hue.pale) else chalkArc(c, r, tilt + 180 - top, tilt + 180, u, if (light) Hue.chalk else Hue.pale) } }
        val a = tip(0); val b = tip(1); if (!s.joined) for (i in 0..1) drawCircle((if (light) Color.White else Hue.teal).copy(alpha = if (i in held) 0.42f else 0.24f), (if (i in held) 24 else 19) * u, tip(i))
        pinned(set, seat, s.l.toDouble(), s.r.toDouble(), u); if (!s.joined && s.apart * seat.k > 14 * u && (s.liftedL || s.liftedR)) { drawLine(if (light) Color(0xFFFFD0C0) else Hue.tomatoDeep, a, b, 2.4f * u, StrokeCap.Butt, dots(5 * u, 5 * u)); val away = if (s.l < 14 && s.r < 14) Offset(0f, -46 * u) else Offset(0f, -19 * u); stamp(set, num(s.apart), (a + b) / 2f + away, u, Color.White, Hue.tomatoDeep, 15f) }; over(seat, u) }
    if (!s.joined) for (i in 0..1) QuietSpot(if (i == 0) "Left tip" else "Right tip", tip(i), 48.dp) { s.lift() } }
/** Where a pair of swinging sticks sits in a scene, with room for the highest swing. */
internal fun swingSeat(t: List<Int>, w: Float, h: Float, d: Float, tilt: Double = 0.0): Seat { val lay = Lay.ofInts(t).first; val high = max(max(lay.left, lay.right) * 0.8, if (lay.closes) lay.top.y else 0.0).toFloat(); return low(t, w, h, d, tilt, minOf((w - 60 * d) / lay.l.toFloat(), (h - 82 * d) / high, 42 * d), high) }
/** A seat with a scale of its own, [k] pixels a step, its longest stick low in a [w] by [h] scene but no lower than swings of [high] steps need. */
internal fun low(t: List<Int>, w: Float, h: Float, d: Float, tilt: Double, k: Float, high: Float): Seat { val ts = t.map { it.toDouble() }; val lay = Lay.of(ts).first; val lift = if (lay.closes) (lay.top.y * k / 2).toFloat() else 0f; val c = min(h - 52 * d, h * 0.56f + high * k * 0.4f) - lift; return Seat(ts, Rect(-w * 3, c - 9 * h, w * 4, c + 9 * h), d, tilt, k / d) }
