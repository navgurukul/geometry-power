package org.navgurukul.geometry.g21

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// The hillside, cut open and seen from the side: two stone walls and the slope between them.

/** The hill, the level somebody wants, and how far the cut earth has swung. */
internal class Slope(a: Double, b: Double, val w: Double, level: Double = 0.0) {
    var a by mutableDoubleStateOf(a); var b by mutableDoubleStateOf(b)
    /** How high the ground is to be made; the spade stands where the slope is that high. */
    var level by mutableDoubleStateOf(level)
    /** 0: the earth is where it was. 1: the cut wedge has made half a turn about the spade. */
    var swing by mutableFloatStateOf(0f); var digging by mutableStateOf(false)
    /** 0 to 1: earth that found no room in the hollow is thrown on a heap. */
    var heap by mutableFloatStateOf(0f)
    val hill get() = Hill(a, b, w); val low get() = min(a, b); val high get() = max(a, b)
    val fits get() = same(level, hill.mean)
    val done get() = swing >= 1f
    fun keep(l: Double) = l.coerceIn(low, high)
    fun undig() { swing = 0f; heap = 0f; digging = false }
    fun dig() { swing = 0f; heap = 0f; digging = true }
    fun turnTo(x: Double, y: Double) { undig(); a = x; b = y }
}
/** A heap on level ground [w] wide that holds [more]: the three corners, from the ground at height [l], no taller than [top] when there is room. It is as big as the earth that was left over. */
internal fun heapOf(more: Double, w: Double, l: Double, top: Double): List<P> { val b = min(0.92 * w, max(sqrt(3.2 * more), 2 * more / (top - l))); return listOf(P((w - b) / 2, l), P((w + b) / 2, l), P(w / 2 + 0.06 * b, l + 2 * more / b)) }
/** What the finger does just now. */
internal enum class Task1 { CHALK, SPADE, WALLS, FAR, REST }

/** Hills far away and layers of soil, made once for the size of the scene. */
internal class Land(val size: Size, val v: V, u: Float) {
    val sky = Brush.verticalGradient(listOf(HIGH, Color(0xFFE6F1E4), Color(0xFFFFF0D2)), 0f, v.o.y)
    private fun ridge(base: Float, amp: Float, seed: Int) = Path().apply { val r = Random(seed); val f = List(3) { 0.6f + r.nextFloat() }; moveTo(0f, size.height); for (i in 0..24) { val x = size.width * i / 24; lineTo(x, base - amp * (sin(i * 0.31f * f[0] + seed) + 0.5f * sin(i * 0.7f * f[1]) + 0.3f * sin(i * 1.3f * f[2]))) }; lineTo(size.width, size.height); close() }
    val far = ridge(v.o.y - 0.52f * v.o.y, 22 * u, 3); val near = ridge(v.o.y - 0.34f * v.o.y, 18 * u, 8)
    /** Wavy bands of soil, from the top down. */
    val bands = List(7) { i -> Path().apply { val y = v.o.y - v.u * (9.2f - i * 1.5f); val r = Random(i); val k = r.nextFloat() * 6; moveTo(0f, y); for (j in 0..20) lineTo(size.width * j / 20, y + 5 * u * sin(j * 0.6f + k) + 3 * u * sin(j * 1.7f + k)) } }
    val stones = Random(5).let { r -> List(34) { Triple(Offset(r.nextFloat() * size.width, v.o.y - r.nextFloat() * v.u * 10f), 2f * u + r.nextFloat() * 4 * u, r.nextFloat()) } }
    /** Specks in the fresh earth, as shares of its three corners. */
    val specks = Random(9).let { r -> List(26) { val a = r.nextDouble(); val b = r.nextDouble() * (1 - a); doubleArrayOf(a, b, 1 - a - b, 0.6 + r.nextDouble()) } }
    val earth = Brush.verticalGradient(listOf(Color(0xFFA9683C), Color(0xFF8B5230), Color(0xFF6B3D26)), v.o.y - v.u * 10, v.o.y)
    /** Rock under the soil, in slabs, down to the bottom of the scene; and terraces cut long ago in the far hills. */
    val rock = Path().apply { var y = v.o.y + 44 * u; var i = 0; while (y < size.height) { moveTo(0f, y); for (j in 0..8) lineTo(size.width * j / 8, y + 3 * u * sin(j * 1.3f + i)); y += 26 * u; i++ } }
    val terraces = Path().apply { for (i in 0..5) { val y = v.o.y - 0.30f * v.o.y + i * 13 * u; moveTo(size.width * (0.50f - 0.03f * i), y); quadraticTo(size.width * 0.72f, y - 9 * u, size.width, y + 3 * u) } }
    val clouds = listOf(Offset(0.22f, 0.16f), Offset(0.60f, 0.07f), Offset(0.95f, 0.26f)).map { Offset(it.x * size.width, it.y * v.o.y) }
    companion object { val HIGH = Color(0xFFBFE2EE); val ROCK = Color(0xFF4A2C1D)
        fun plot(w: Float, h: Float, d: Float, wide: Double, tall: Double): V { val u = min((w - 84 * d) / wide.toFloat(), (h - 40 * d - 52 * d) / tall.toFloat()); val spare = h - 92 * d - u * tall.toFloat(); return V(Offset((w - u * wide.toFloat()) / 2, h - 40 * d - 0.36f * spare), u) } }
}

private val soil = Path(); private val piece = Path(); private val mound = Path(); private val hollow = Path(); private val stem = Path()

/**
 * The hill as it is now. [chalk]: a level line that is only wished for. [goal]: marks the wall tops should be pulled to. [told]: the lengths that are written.
 * [grows]: 0 to 1, rice coming up on level ground.
 */
internal fun DrawScope.hillside(set: GeoSetter, s: Slope, land: Land, u: Float, t: Float, dashes: Dashes, chalk: Double? = null, spade: Boolean = false, goal: Pair<Double, Double>? = null, grips: Task1 = Task1.REST, grows: Float = 0f, slopeTold: Boolean = true, wallA: String? = null, wallB: String? = null, wideTold: String? = null, known: Double? = null) {
    val v = land.v; val hill = s.hill; val w = s.w
    drawRect(land.sky); val sun = Offset(size.width * 0.80f, v.o.y - v.u * 9.6f).let { it.copy(y = max(it.y, 34 * u)) }; drawCircle(Color.White.copy(alpha = 0.35f), 30 * u, sun); drawCircle(Color(0xFFFFE9A8), 20 * u, sun); drawPath(land.far, Color(0xFFB9D6CB)); drawPath(land.near, Color(0xFF9CC4A4)); drawPath(land.terraces, Color(0xFF7FAE88), style = Stroke(2.4f * u))
    for ((i, c) in land.clouds.withIndex()) { val k = 1f - 0.22f * i; val m = c + Offset(6 * u * sin(t * 0.15f + i), 0f); for ((x, y, r) in listOf(Triple(-22f, 3f, 12f), Triple(-6f, -4f, 17f), Triple(14f, 0f, 14f), Triple(28f, 5f, 9f))) drawCircle(Color.White.copy(alpha = 0.75f), r * k * u, m + Offset(x * k * u, y * k * u)) }
    val cut = spade; val l = s.level; val up = hill.b > hill.a; val sx = hill.x(s.keep(l)); val foot = P(sx, l)
    // The earth that stays where it is.
    val left = if (cut) min(s.a, l) else s.a; val right = if (cut) min(s.b, l) else s.b
    soil.lay(v, if (cut) listOf(P(0.0, 0.0), P(w, 0.0), P(w, right), foot, P(0.0, left)) else listOf(P(0.0, 0.0), P(w, 0.0), P(w, right), P(0.0, left)))
    drawPath(soil, land.earth); clipPath(soil) { for ((i, b) in land.bands.withIndex()) drawPath(b, (if (i % 2 == 0) Color(0xFF5B321E) else Color(0xFFD49A62)).copy(alpha = 0.34f), style = Stroke((if (i % 3 == 0) 7 else 4) * u)); for ((c, r, k) in land.stones) drawOval(Color(0xFFE3C8A6).copy(alpha = 0.22f + 0.25f * k), c, Size(r * 1.6f, r)) }
    // Bedrock and the line of the base.
    drawRect(Land.ROCK, Offset(0f, v.o.y), Size(size.width, size.height - v.o.y)); drawPath(land.rock, Color(0xFF6A4330), style = Stroke(2 * u)); drawRect(Color(0xFF6A4330), Offset(0f, v.o.y), Size(size.width, 3 * u))
    // Grass, where nobody has cut.
    fun turf(p: P, q: P) { val a = v.at(p); val b = v.at(q); if ((b - a).getDistance() < 2 * u) return; drawLine(Hue.grassDark, a, b, 7 * u, StrokeCap.Butt); drawLine(Hue.grass, a - Offset(0f, 1.6f * u), b - Offset(0f, 1.6f * u), 4.5f * u, StrokeCap.Butt); val n = ((b - a).getDistance() / (11 * u)).toInt(); for (i in 1 until n) { val m = mix(a, b, i / n.toFloat()); val h = (5 + 3 * ((i * 7) % 3)) * u; val k = 1.2f * u * sin(t * 1.1f + i); drawLine(Hue.grass, m, m + Offset(k - 1.5f * u, -h), 1.8f * u, StrokeCap.Round); drawLine(Hue.shoot, m, m + Offset(k + 2 * u, -h * 0.8f), 1.5f * u, StrokeCap.Round) } }
    if (!cut) turf(P(0.0, s.a), P(w, s.b)) else if (s.swing <= 0f) { turf(if (up) P(0.0, s.a) else foot, if (up) foot else P(w, s.b)) }
    if (cut) { val high = if (up) listOf(foot, P(w, l), P(w, s.b)) else listOf(foot, P(0.0, l), P(0.0, s.a)); val lowOne = if (up) listOf(foot, P(0.0, l), P(0.0, s.a)) else listOf(foot, P(w, l), P(w, s.b))
        if (hill.hollow(l) > 1e-6) { hollow.lay(v, lowOne); drawPath(hollow, Color.White.copy(alpha = 0.42f)); strokes(hollow, u, Hue.clayDark.copy(alpha = 0.75f)); drawPath(hollow, Hue.clayDark, style = Stroke(1.8f * u, pathEffect = dashes.fine)) }
        // The cut wedge, on its way round.
        if (hill.cut(l) > 1e-6) { val turn = 180.0 * ease(s.swing) * if (up) 1 else -1; val now = high.map { spin(it, foot, turn) }; val lift = sin(PI.toFloat() * ease(s.swing)); if (s.swing > 0f) { piece.lay(v, high); drawPath(piece, Color.White.copy(alpha = 0.25f)); drawPath(piece, Hue.clayDark.copy(alpha = 0.6f), style = Stroke(1.6f * u, pathEffect = dashes.fine)) }
            fun earth(into: Path, ps: List<P>, lift: Float) { into.lay(v, ps); sheet(into, u, Hue.clay, Hue.clayDark, lift); for (k in land.specks) { val q = ps[0] * k[0] + ps[1] * k[1] + ps[2] * k[2]; drawCircle(if (k[3] > 1.1) Hue.clayLight else Hue.clayDark.copy(alpha = 0.55f), (1.7f * k[3].toFloat()) * u, v.at(q)) } }
            // What does not fit between the walls is thrown on a heap in the middle, as big as it is.
            val over = hill.left(l); if (s.done && over > 1e-6) { clipRect(left = v.at(0.0, 0.0).x, right = v.at(w, 0.0).x) { earth(piece, now, 0f) }
                heapOf(over * ease(s.heap).coerceAtLeast(0.001f), w, l, s.high).let { earth(mound, it, 0f) } } else earth(piece, now, lift) }
        val a = v.at(0.0, l); val b = v.at(w, l); drawLine(Color.White.copy(alpha = 0.9f), a, b, 4.5f * u); drawLine(Hue.up, a, b, 2.4f * u, pathEffect = dashes.long)
        if (grows > 0) for (i in 0..18) { val m = v.at(w * (i + 0.5) / 19, l); val h = ease(part(grows, i * 0.02f, 0.6f + i * 0.02f)) * 15 * u; val k = 1.6f * u * sin(t * 1.2f + i * 0.8f); for (z in -1..1) drawLine(if (z == 0) Hue.shoot else Hue.grass, m, m + Offset(z * 3.6f * u + k, -h * (1 - 0.2f * abs(z))), 2.1f * u, StrokeCap.Round) } }
    pillar(v.at(0.0, 0.0), v.u * s.a.toFloat(), -1, land, u, 1); pillar(v.at(w, 0.0), v.u * s.b.toFloat(), 1, land, u, 4)
    goal?.let { (p, q) -> for ((x, y, k) in listOf(Triple(0.0, p, -1), Triple(w, q, 1))) { val m = v.at(x, y); drawLine(Hue.up, m + Offset(k * -8f * u, 0f), m + Offset(k * 34f * u, 0f), 2.4f * u, pathEffect = dashes.fine) } }
    // What is written: the walls, the width, and the slope, which nobody needs.
    val a0 = v.at(0.0, s.a); val b0 = v.at(w, s.b)
    val gripA = grips == Task1.WALLS; val gripB = grips == Task1.WALLS || grips == Task1.FAR
    if (chalk == null || !(s.a > s.b)) label(set, wallA ?: "${nice(s.a)} m", a0 + Offset(-14 * u, if (gripA) -31 * u else -16 * u), u, Hue.up); if (chalk == null || s.a > s.b) label(set, wallB ?: "${nice(s.b)} m", b0 + Offset(14 * u, if (gripB) -31 * u else -16 * u), u, Hue.up)
    if (chalk != null) { val top = if (s.a > s.b) a0 else b0; label(set, "${nice(s.high)} m", top + Offset((if (s.a > s.b) -14 else 14) * u, -16 * u), u, Hue.up) }
    span(v.at(0.0, 0.0), v.at(w, 0.0), 13 * u, u, Color(0xFFCFE6FF)); label(set, wideTold ?: "${nice(w)} m wide", v.at(w / 2, 0.0) + Offset(0f, 24 * u), u, Hue.along)
    if (slopeTold && abs(s.a - s.b) > 0.2 && !cut) { val e = (b0 - a0); val m = mix(a0, b0, 0.5f); val n = Offset(e.y, -e.x) / e.getDistance(); rotate((atan2(e.y, e.x) * 180 / PI).toFloat(), m + n * (22 * u)) { label(set, "slope ${tenth(hill.slope)} m", m + n * (22 * u), u, Hue.ink.copy(alpha = 0.8f), Color.White.copy(alpha = 0.75f), 14f) } }
    if (chalk != null) { val x = if (s.a > s.b) 0.0 else w; val side = if (s.a > s.b) -1 else 1; val m = v.at(x, chalk); drawLine(Color.White, v.at(0.0, chalk), v.at(w, chalk), 2.6f * u, pathEffect = dashes.long); for (k in 0..(2 * (s.high - s.low)).toInt()) { val y = v.at(x, s.low + k / 2.0); drawLine(Color.White, y, y + Offset(side * (if (k % 2 == 0) 10 else 6) * u, 0f), 2 * u) }; grip(m + Offset(side * 6 * u, 0f), Offset(0f, 1f), u, Hue.up, 0.5f + 0.5f * sin(t * 3)); label(set, "${nice(chalk)} m", m + Offset(-side * 38 * u, -15 * u), u, Hue.up) }
    if (known != null && !cut) { drawLine(Color.White, v.at(0.0, known), v.at(w, known), 4.5f * u); drawLine(Hue.up, v.at(0.0, known), v.at(w, known), 2.4f * u, pathEffect = dashes.long); label(set, "level ${nice(known)} m", v.at(if (s.a > s.b) w * 0.17 else w * 0.83, known) + Offset(0f, (if (abs(s.high - known) * v.u > 44 * u) -15 else 16) * u), u, Hue.up) }
    if (cut) { label(set, "${nice(l)} m", v.at(if (up) w else 0.0, l) + Offset((if (up) -26 else 26) * u, (if (s.swing > 0.5f && grows <= 0f) 15 else -15) * u), u, Hue.up)
        if (s.done && !s.fits && (hill.left(l) < 0 || s.heap >= 1f)) { val more = hill.left(l)
            val c = if (more > 0) heapOf(more, w, l, s.high).let { t -> val high = (t[2].y - l) * v.u; if (high > 96 * u) v.at(t[0] * 0.33 + t[1] * 0.33 + t[2] * 0.34) + Offset(0f, 4 * u) else v.at(t[2]) + Offset(0f, -16 * u) } else (if (up) (P(0.0, l) + P(0.0, s.a) + P(sx * 0.35, l)) / 3.0 else (P(w, l) + P(w, s.b) + P(w - (w - sx) * 0.35, l)) / 3.0).let { v.at(it) } + Offset((if (up) 40 else -40) * u, 0f)
            label(set, "${nice(abs(more))} m² ${if (more > 0) "left over" else "bare"}", c, u, Hue.cover, Color(0xFFFFEBD2), 16f) }
        if (!s.digging && !s.done) spadeAt(v.at(foot), u, 1.5f * u * sin(t * 2.2f), if (up) -1 else 1) }
    if (gripA) grip(a0 + Offset(-v.u * 0.28f, 0f), Offset(0f, 1f), u, Hue.up, 0.5f + 0.5f * sin(t * 3)); if (gripB) grip(b0 + Offset(v.u * 0.28f, 0f), Offset(0f, 1f), u, Hue.up, 0.5f + 0.5f * sin(t * 3))
}

/** A wall of stones, [tall] pixels high, standing to the left (−1) or right (1) of [foot]. */
private fun DrawScope.pillar(foot: Offset, tall: Float, side: Int, land: Land, u: Float, seed: Int) { val wide = land.v.u * 0.62f; val x = if (side < 0) foot.x - wide else foot.x; if (tall < 1f) return
    drawRect(Hue.stoneDark, Offset(x, foot.y - tall), Size(wide, tall)); val row = land.v.u * 0.5f; var y = foot.y; var i = 0; while (y > foot.y - tall + 0.5f) { val h = min(row, y - (foot.y - tall)); val k = 0.36f + 0.28f * (((i * 5 + seed) % 7) / 7f); var at = x; for (part in listOf(k, 1 - k)) { val bw = wide * part; if (h > 3 * u) drawRoundRect(listOf(Hue.stone, Hue.stoneLight, Color(0xFFCBBFAE), Color(0xFFB0A799))[(i + seed + (part * 10).toInt()) % 4], Offset(at + 1f * u, y - h + 1f * u), Size(bw - 2f * u, h - 1.6f * u), CornerRadius(3 * u)); at += bw }; y -= row; i++ }
    drawRoundRect(Hue.stoneLight, Offset(x - 2 * u, foot.y - tall - 3 * u), Size(wide + 4 * u, 6 * u), CornerRadius(3 * u)); drawRoundRect(Hue.stoneDark, Offset(x - 2 * u, foot.y - tall - 3 * u), Size(wide + 4 * u, 6 * u), CornerRadius(3 * u), style = Stroke(1.2f * u)) }

/** A spade with its blade in the ground at [c], leaning to [side]. */
internal fun DrawScope.spadeAt(c: Offset, u: Float, bob: Float, side: Int) = rotate(side * 24f, c) { val o = c + Offset(0f, bob - 2 * u); drawLine(Color(0xFF6B4423), o + Offset(0f, -20 * u), o + Offset(0f, -64 * u), 5.5f * u, StrokeCap.Round); drawLine(Color(0xFFB07A45), o + Offset(-1f * u, -20 * u), o + Offset(-1f * u, -63 * u), 2.4f * u, StrokeCap.Round)
    drawLine(Color(0xFF6B4423), o + Offset(-9 * u, -65 * u), o + Offset(9 * u, -65 * u), 5.5f * u, StrokeCap.Round); stem.trace(listOf(o + Offset(-10 * u, -26 * u), o + Offset(10 * u, -26 * u), o + Offset(9 * u, -7 * u), o + Offset(0f, 3 * u), o + Offset(-9 * u, -7 * u))); drawPath(stem, Color(0xFFE4E8EA)); drawPath(stem, Color(0xFF68747A), style = Stroke(2.2f * u, join = StrokeJoin.Round)); drawLine(Color(0xFF9AA6AB), o + Offset(0f, -24 * u), o + Offset(0f, -8 * u), 2 * u) }

/**
 * The hill to be worked on. [doing] is what the finger does; [step] ends a stroke when it changes. [chalk] and [onChalk]: the level that is only wished for.
 * [onDug]: the earth has come to rest. The walls go in whole metres, all else in halves.
 */
@Composable
internal fun BoxWithConstraintsScope.HillScene(still: Boolean, s: Slope, doing: Task1, step: Any?, tall: Double = 10.0, chalk: Double? = null, onChalk: (Double) -> Unit = {}, goal: Pair<Double, Double>? = null, onWalls: () -> Unit = {}, onDug: () -> Unit = {}, spade: Boolean = doing == Task1.SPADE, slopeTold: Boolean = true, known: Double? = null, wallB: String? = null) {
    val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val land = remember(w, h, s.w, tall) { Land(Size(w, h), Land.plot(w, h, d, s.w, tall), d) }; val v = land.v; val set = rememberGeo(); val dashes = remember(d) { Dashes(d) }; val sounds = LocalSounds.current; val buzz = rememberBuzz()
    val awake = rememberAwake(); var grown by remember(s) { mutableFloatStateOf(0f) }
    val t by rememberFrames(true, awake) { dt -> if (s.digging) { s.swing = if (still) 1f else min(1f, s.swing + dt / 0.95f); if (s.swing >= 1f) { s.digging = false; sounds.thud(); buzz(); if (s.fits) sounds.good(); onDug() } }
        if (s.done && !s.digging) s.heap = if (still) 1f else min(1f, s.heap + dt / 0.35f)
        grown = if (s.done && s.fits) (if (still) 1f else min(1f, grown + dt / 1.1f)) else 0f }
    val grab = remember { doubleArrayOf(0.0, 0.0) }; val which = remember { intArrayOf(0) }
    fun half(y: Double) = Math.round(y * 2) / 2.0
    fun level(p: Offset): Double { val q = v.back(p); val e = P(s.w, s.b - s.a); val along = ((q - P(0.0, s.a)) dot e) / (e dot e); return s.a + (s.b - s.a) * along }
    val says = when (doing) { Task1.CHALK -> "A slope between a wall of ${nice(s.a)} metres and a wall of ${nice(s.b)} metres, ${nice(s.w)} metres apart. The chalk mark is at ${nice(chalk ?: 0.0)} metres."; else -> "A slope between a wall of ${nice(s.a)} metres and a wall of ${nice(s.b)} metres." + if (spade) " The spade stands at ${nice(s.level)} metres." else "" }
    Canvas(Modifier.fillMaxSize().testTag("hill").wakes(awake).semantics { contentDescription = says }.fingerFor(step, onDown = { p ->
        when (doing) { Task1.CHALK -> { grab[0] = v.back(p).y; grab[1] = chalk ?: 0.0 }; Task1.SPADE -> { if (s.digging) { s.swing = 1f; s.digging = false; onDug() }; s.undig(); grab[0] = level(p); grab[1] = s.level }
            Task1.WALLS -> { which[0] = if (p.x < w / 2) 0 else 1; grab[0] = v.back(p).y; grab[1] = if (which[0] == 0) s.a else s.b }; Task1.FAR -> { s.undig(); which[0] = 1; grab[0] = v.back(p).y; grab[1] = s.b }; Task1.REST -> {} }; true },
        onMove = { p, _ -> when (doing) { Task1.CHALK -> { val n = half(s.keep(grab[1] + v.back(p).y - grab[0])); if (n != chalk) { sounds.note(260 + 26 * n, 40, 0.08f); onChalk(n) } }
            Task1.SPADE -> { val was = half(s.level); s.level = s.keep(grab[1] + level(p) - grab[0]); if (half(s.level) != was) sounds.note(200 + 20 * s.level, 40, 0.08f) }
            Task1.WALLS, Task1.FAR -> { val n = (grab[1] + v.back(p).y - grab[0]).let { Math.round(it).toDouble() }.coerceIn(0.0, tall); if (n != (if (which[0] == 0) s.a else s.b)) { if (which[0] == 0) s.a = n else s.b = n; sounds.note(180 + 22 * n, 60, 0.12f); buzz(); onWalls() } }; Task1.REST -> {} } },
        onUp = { p, tapped -> when (doing) { Task1.CHALK -> if (tapped) onChalk(half(s.keep(v.back(p).y))); Task1.SPADE -> { s.level = half(if (tapped) s.keep(level(p)) else s.level); s.dig(); sounds.pop() }; else -> {} } })) {
        hillside(set, s, land, d, t, dashes, if (doing == Task1.CHALK) chalk else null, spade, goal, doing, grown, slopeTold, wallB = wallB, known = known) }
}
