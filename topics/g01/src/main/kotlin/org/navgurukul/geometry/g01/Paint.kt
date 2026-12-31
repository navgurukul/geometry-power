package org.navgurukul.geometry.g01

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.sans
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** A white salt plain: pale ground, painted bamboo, coir rope, and one well of sweet water. */
internal object Salt {
    val ink = Color(0xFF2B3440); val soft = Color(0xFF5D6770); val glow = Color(0xFF0A6480); val white = Color(0xFFFFFFFF)
    val crust = Color(0xFFF9F6F0); val crack = Color(0xFFDFD7C8)
    val red = Color(0xFFD63E2A); val redDark = Color(0xFF9C2415); val blue = Color(0xFF2B5FB4); val blueDark = Color(0xFF173B78); val sun = Color(0xFFF6AE1E); val sunDark = Color(0xFFA36300)
    val rope = Color(0xFFB07A3C); val ropeDark = Color(0xFF754A1B); val ropeLight = Color(0xFFE6C08A)
    val post = Color(0xFF3A5062); val postDark = Color(0xFF223240); val shade = Color(0x33203040)
    val sweet = Color(0xFF0F8F94); val sweetDark = Color(0xFF0A5B60); val sweetWash = Color(0xFFBFE8E6); val stone = Color(0xFF9A9186); val stoneDark = Color(0xFF6C645B); val deep = Color(0xFF2A3A42)
    val skin = Color(0xFF96603A); val hair = Color(0xFF241A18); val rani = Color(0xFFC2336B); val raniDark = Color(0xFF8E1F4C); val sheet = Color(0xFFFFFCF3); val sheetEdge = Color(0xFFE4D7B8)
    val yes = Color(0xFF2F7A3B); val no = Color(0xFFB3261E)
}

// ------------------------------------------------------------------------------------------------ places

private const val RAD = PI / 180
/** One step in direction [deg], anticlockwise from the right, on a screen whose y goes down. */
internal fun ray(deg: Double) = Offset(cos(deg * RAD).toFloat(), -sin(deg * RAD).toFloat())
internal operator fun Offset.times(k: Double) = this * k.toFloat()
internal fun mix(a: Offset, b: Offset, k: Float) = a + (b - a) * k
internal fun mix(a: Float, b: Float, k: Float) = a + (b - a) * k
internal fun Offset.unit(): Offset { val l = getDistance(); return if (l < 1e-4f) Offset(1f, 0f) else this / l }
internal val Offset.left get() = Offset(y, -x)
internal fun Offset.dot(o: Offset) = x * o.x + y * o.y
/** One path used over and over while drawing, so that a scene that moves makes no new one for every frame. Draw it before the next one is shaped. */
internal val pen = Path()
internal inline fun shape(build: Path.() -> Unit): Path { pen.rewind(); pen.build(); return pen }
private val dashes = HashMap<Long, PathEffect>()
/** Dashes [on] pixels long with gaps of [off], made once for each pair. */
internal fun dash(on: Float, off: Float): PathEffect { if (dashes.size > 80) dashes.clear(); return dashes.getOrPut((on.toRawBits().toLong() shl 32) xor (off.toRawBits().toLong() and 0xffffffffL)) { PathEffect.dashPathEffect(floatArrayOf(on, off)) } }
/** Smoothly from 0 at [a] to 1 at [b]. */
internal fun ramp(x: Float, a: Float, b: Float): Float { val k = ((x - a) / (b - a)).coerceIn(0f, 1f); return k * k * (3 - 2 * k) }

/** Where places of the plane go on the screen: turned by [deg], one scale [k] both ways, the middle [c] of the plane at [o]. */
internal class Fit(val c: P, val o: Offset, val k: Float, val deg: Double = 0.0) {
    fun at(p: P): Offset { val q = spin(p, c, deg) - c; return Offset((o.x + q.x * k).toFloat(), (o.y - q.y * k).toFloat()) }
    fun at(x: Double, y: Double) = at(P(x, y))
    fun back(s: Offset): P = spin(c + P((s.x - o.x) / k.toDouble(), (o.y - s.y) / k.toDouble()), c, -deg)
    /** One step along the plane's own x, as seen. */
    val along get() = ray(deg)
    companion object { /** Fits [ps], turned by [deg], into [box] with [pad] free all round; at most [most] pixels to a step. */
        fun of(ps: List<P>, box: Rect, pad: Float, deg: Double = 0.0, most: Float = 1e6f): Fit { val c = ps[0]; val q = ps.map { spin(it, c, deg) }; val l = q.minOf { it.x }; val r = q.maxOf { it.x }; val b = q.minOf { it.y }; val t = q.maxOf { it.y }
            val k = minOf(((box.width - 2 * pad) / max(r - l, 1e-6)).toFloat(), ((box.height - 2 * pad) / max(t - b, 1e-6)).toFloat(), most)
            return Fit(spin(P((l + r) / 2, (b + t) / 2), c, -deg), box.center, k, deg) } }
}

/**
 * The direction a row should take on the page, 0 to 360, for this look. [left]: whether it should run leftwards; null for either.
 * A row that lies aslant stands on no side, so a look that asks for a tilt gets it whole: else nearly every row would lie almost level, and "straight means level" would be learnt here.
 */
internal fun slant(look: Look, r: Random, left: Boolean? = null): Double { val q = (if (look.tilt * 45 >= 8) look.copy(noBase = 1.0) else look).pose(listOf(P(0, 0), P(4, 0)), r, closed = false); val d = (q[1] - q[0]).dir; return if (left == null || (cos(d * RAD) < 0) == left) d else (d + 180) % 360 }
/** The same direction, but leaning at most [most] degrees from level, for a space that is wide and low. */
internal fun lower(deg: Double, most: Double): Double { val back = cos(deg * RAD) < 0; val up = ((if (back) 180 - deg else deg) + 540) % 360 - 180; val lean = up.coerceIn(-most, most); return ((if (back) 180 - lean else lean) + 360) % 360 }
/** What was drawn: a row lying at [deg], with [others] things beside it. */
internal fun rowLook(deg: Double, others: Int = 0, small: Double = 0.0) = Look.of(listOf(P.O, P.polar(1.0, deg)), others = others, closed = false).copy(small = small)

// ------------------------------------------------------------------------------------------------ the crust

/** Salt dries into plates. One tile of cracks, [w] by [h] pixels, that fits onto itself on every side. */
internal class Crust(cell: Float, seed: Int = 5) { private val n = 6; private val m = 8; private val step = cell * 0.866f; val w = n * cell; val h = m * step; val path = Path()
    init { val r = cell / 1.732f; fun shake(kind: Int, i: Int, j: Int): Offset { val g = Random(seed + 31 * (kind + 2 * (Math.floorMod(i, n) + n * Math.floorMod(j, m)))); return Offset(g.nextFloat() - 0.5f, g.nextFloat() - 0.5f) * (cell * 0.42f) }
        fun mid(i: Int, j: Int) = Offset((i + if (Math.floorMod(j, 2) == 1) 0.5f else 0f) * cell, j * step)
        fun top(i: Int, j: Int) = mid(i, j) + Offset(0f, -r) + shake(0, i, j)
        fun low(i: Int, j: Int) = mid(i, j) + Offset(0f, r) + shake(1, i, j)
        for (j in 0 until m) for (i in 0 until n) { val right = if (j % 2 == 1) i + 1 else i; val a = top(i, j); val b = low(right, j - 1); val c = top(right, j + 1); val d = low(i, j); path.moveTo(a.x, a.y); path.lineTo(b.x, b.y); path.lineTo(c.x, c.y); path.lineTo(d.x, d.y) } }
    fun DrawScope.lay(shift: Offset = Offset.Zero, crack: Color = Salt.crack, shine: Color = Color.White, alpha: Float = 1f) { val d = density
        var x = Math.floorMod(shift.x.toInt(), w.toInt()) - w * 1.0f; while (x < size.width + w * 0.2f) { var y = Math.floorMod(shift.y.toInt(), h.toInt()) - h; while (y < size.height + h * 0.2f) {
            translate(x + d, y + 1.2f * d) { drawPath(path, shine.copy(alpha = alpha), style = Stroke(1.6f * d, join = StrokeJoin.Round)) }; translate(x, y) { drawPath(path, crack.copy(alpha = alpha), style = Stroke(1.1f * d, join = StrokeJoin.Round)) }; y += h }; x += w } }
}

// ------------------------------------------------------------------------------------------------ posts and ropes from above

/** The top of a post with its letter. [ring] is drawn round one that is chosen or lit; [tick] says yes or no beside it, so colour is never alone. */
internal fun DrawScope.peg(set: GeoSetter, at: Offset, letter: String, r: Float = 14.dp.toPx(), fill: Color = Salt.post, ink: Color = Color.White, ring: Color? = null, tick: Boolean? = null, alpha: Float = 1f) { val d = density
    drawCircle(Salt.shade.copy(alpha = 0.2f * alpha), r * 1.02f, at + Offset(2.5f * d, 3.5f * d))
    if (ring != null) drawCircle(ring.copy(alpha = alpha), r + 5 * d, at, style = Stroke(3.2f * d))
    drawCircle(Color.White.copy(alpha = alpha), r + 1.4f * d, at); drawCircle(fill.copy(alpha = fill.alpha * alpha), r, at); drawCircle(Color.White.copy(alpha = 0.22f * alpha), r * 0.8f, at + Offset(-r * 0.08f, -r * 0.1f), style = Stroke(1.2f * d))
    if (letter.isNotEmpty()) geo(set, letter, at + Offset(0f, 0.4f * d), display((r / d * 1.16f / fontScale).sp, ink.copy(alpha = alpha)))
    if (tick != null) mark(at + Offset(r * 0.95f, -r * 0.95f), tick, 7.5f * d, alpha) }
/** A small round sign: a tick or a cross. */
internal fun DrawScope.mark(at: Offset, yes: Boolean, r: Float, alpha: Float = 1f) { val c = (if (yes) Salt.yes else Salt.no).copy(alpha = alpha); drawCircle(Color.White.copy(alpha = alpha), r + 1.5f * density, at); drawCircle(c, r, at); val p = pen; p.rewind(); if (yes) { p.moveTo(at.x - r * 0.45f, at.y + r * 0.02f); p.lineTo(at.x - r * 0.1f, at.y + r * 0.38f); p.lineTo(at.x + r * 0.5f, at.y - r * 0.38f) } else { val k = r * 0.38f; p.moveTo(at.x - k, at.y - k); p.lineTo(at.x + k, at.y + k); p.moveTo(at.x + k, at.y - k); p.lineTo(at.x - k, at.y + k) }
    drawPath(p, Color.White.copy(alpha = alpha), style = Stroke(r * 0.28f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }

/** How far from [s] in direction [u] the edge of [box] is. */
internal fun toEdge(s: Offset, u: Offset, box: Rect): Float { var t = 1e6f; if (u.x > 1e-5f) t = min(t, (box.right - s.x) / u.x); if (u.x < -1e-5f) t = min(t, (box.left - s.x) / u.x); if (u.y > 1e-5f) t = min(t, (box.bottom - s.y) / u.y); if (u.y < -1e-5f) t = min(t, (box.top - s.y) / u.y); return max(0f, t) }

/** Twisted coir from [a] to [b]. */
internal fun DrawScope.cord(a: Offset, b: Offset, w: Float = 6.dp.toPx(), color: Color = Salt.rope, dark: Color = Salt.ropeDark, light: Color = Salt.ropeLight, alpha: Float = 1f) { if ((b - a).getDistance() < 1f) return; val d = density
    drawLine(Salt.shade.copy(alpha = 0.16f * alpha), a + Offset(1.5f * d, 3 * d), b + Offset(1.5f * d, 3 * d), w, StrokeCap.Round)
    drawLine(dark.copy(alpha = alpha), a, b, w, StrokeCap.Round); drawLine(color.copy(alpha = alpha), a, b, w * 0.66f, StrokeCap.Round); drawLine(light.copy(alpha = 0.9f * alpha), a, b, w * 0.42f, StrokeCap.Butt, dash(w * 0.55f, w * 0.75f)) }
/** An arrowhead with its tip at [tip], saying: it goes on. */
internal fun DrawScope.head(tip: Offset, u: Offset, color: Color = Salt.ropeDark, k: Float = 13.dp.toPx(), alpha: Float = 1f) { if (k < 1f) return; val b = tip - u * k; val n = u.left * (k * 0.62f); drawPath(shape { moveTo(tip.x, tip.y); lineTo(b.x + n.x, b.y + n.y); lineTo(b.x + u.x * k * 0.25f, b.y + u.y * k * 0.25f); lineTo(b.x - n.x, b.y - n.y); close() }, color.copy(alpha = alpha)) }
/** The knot where a rope stops at a post. */
internal fun DrawScope.knot(at: Offset, r: Float, dark: Color = Salt.ropeDark, color: Color = Salt.rope, alpha: Float = 1f) { drawCircle(dark.copy(alpha = alpha), r, at, style = Stroke(6.dp.toPx())); drawCircle(color.copy(alpha = alpha), r, at, style = Stroke(3.6f.dp.toPx())) }

/** A rope held at [a] and [b]. [runA] and [runB] say how far it has run on past each, 0 (it stops there, with a knot) to 1 (off to the edge of [box], with an arrowhead). */
internal fun DrawScope.rope(a: Offset, b: Offset, runA: Float, runB: Float, box: Rect, r: Float = 14.dp.toPx(), w: Float = 6.dp.toPx(), color: Color = Salt.rope, dark: Color = Salt.ropeDark, light: Color = Salt.ropeLight, alpha: Float = 1f, knots: Boolean = true) { val u = (b - a).unit(); val h = 14.dp.toPx()
    val p = a - u * (toEdge(a, -u, box) * runA); val q = b + u * (toEdge(b, u, box) * runB)
    cord(if (runA > 0) p + u * (h * 0.7f * runA) else p, if (runB > 0) q - u * (h * 0.7f * runB) else q, w, color, dark, light, alpha)
    if (runA > 0.02f) head(p, -u, dark, h * ramp(runA, 0f, 0.5f), alpha) else if (knots) knot(a, r + 3.dp.toPx(), dark, color, alpha)
    if (runB > 0.02f) head(q, u, dark, h * ramp(runB, 0f, 0.5f), alpha) else if (knots) knot(b, r + 3.dp.toPx(), dark, color, alpha) }

/** A well from above: a ring of stones round water. [gone] is crossed out by the learner. */
internal fun DrawScope.well(set: GeoSetter, at: Offset, no: Int, gone: Boolean = false, chosen: Boolean = false, water: Color = Salt.deep, glow: Float = 0f, fits: Boolean = false, ink: Color = Color.White) { val d = density; val r = 15 * d; val al = if (gone) 0.5f else 1f
    if (glow > 0) for (i in 3 downTo 1) drawCircle(Salt.sweet.copy(alpha = 0.13f * glow), r + i * 9 * d * glow, at)
    drawCircle(Salt.shade.copy(alpha = 0.2f * al), r * 1.05f, at + Offset(2.5f * d, 4 * d)); drawCircle(Salt.stoneDark.copy(alpha = al), r, at)
    for (i in 0 until 9) drawArc(if (i % 2 == 0) Salt.stone.copy(alpha = al) else Color(0xFFB4AB9E).copy(alpha = al), i * 40f + 3, 34f, false, at - Offset(r - 2.4f * d, r - 2.4f * d), Size(2 * r - 4.8f * d, 2 * r - 4.8f * d), style = Stroke(4.4f * d))
    drawCircle(water.copy(alpha = al), r * 0.68f, at); geo(set, "$no", at + Offset(0f, 0.4f * d), display((14 / fontScale).sp, ink.copy(alpha = if (gone) 0.75f else 1f)))
    if (fits) drawCircle(Salt.sweet, r + 5 * d, at, style = Stroke(3 * d, pathEffect = dash(6 * d, 4 * d)))
    if (chosen) drawCircle(Salt.ink, r + 5 * d, at, style = Stroke(3 * d))
    if (gone) { val k = r * 1.05f; val c = Salt.no; drawLine(c, at + Offset(-k, -k), at + Offset(k, k), 3 * d, StrokeCap.Round); drawLine(c, at + Offset(k, -k), at + Offset(-k, k), 3 * d, StrokeCap.Round) } }

/** A child from above, walking in direction [u]; [phase] moves the feet. */
internal fun DrawScope.walker(at: Offset, u: Offset, phase: Float = 0f, shirt: Color = Salt.rani, k: Float = 9.dp.toPx()) { val n = u.left; val s = sin(phase * 2 * PI).toFloat()
    drawCircle(Salt.shade, k * 1.1f, at + Offset(k * 0.25f, k * 0.35f)); for (i in listOf(-1f, 1f)) drawLine(Salt.hair, at + n * (k * 0.42f * i), at + n * (k * 0.42f * i) + u * (k * 0.95f * s * i), k * 0.42f, StrokeCap.Round)
    drawLine(shirt, at - n * (k * 0.62f), at + n * (k * 0.62f), k * 0.95f, StrokeCap.Round); drawCircle(Salt.hair, k * 0.56f, at); drawCircle(Salt.skin, k * 0.3f, at + u * (k * 0.42f)) }

/** One thing of a row that stands at equal gaps, from above: a post, a flag, a pillar, a lamp or a tree. [lit]: the walk has come to it. */
internal fun DrawScope.standing(what: Lineup, o: Offset, r: Float, lit: Boolean) { val d = density; val ring = if (lit) Salt.sun else Color.White; val e = if (lit) 3f * d else 1.3f * d; drawCircle(Salt.shade, r * 1.1f, o + Offset(1.5f * d, 2.5f * d))
    when (what) { Lineup.PILLARS -> { val z = Size(2 * r, 2 * r); drawRect(ring, o - Offset(r + e, r + e), Size(2 * (r + e), 2 * (r + e))); drawRect(Salt.stoneDark, o - Offset(r, r), z); drawRect(Salt.stone, o - Offset(r * 0.6f, r * 0.6f), z * 0.6f) }
        Lineup.TREES -> { val g = Color(0xFF3F7D4E); drawCircle(ring, r * 1.2f + e, o); drawCircle(g, r * 1.2f, o); for (i in 0 until 5) drawCircle(Color(0xFF66A36B), r * 0.36f, o + ray(72.0 * i + 20) * (r * 0.66f)); drawCircle(Color(0xFF2B5C39), r * 0.3f, o) }
        Lineup.LAMPS -> { drawCircle(ring, r + e, o); drawCircle(Salt.post, r, o); drawCircle(if (lit) Color(0xFFFFF1B8) else Color(0xFFB9C4CC), r * 0.55f, o) }
        Lineup.FLAGS -> { drawCircle(ring, r * 0.7f + e, o); drawCircle(Salt.ropeDark, r * 0.7f, o); drawLine(Salt.ropeDark, o, o - Offset(0f, r * 1.8f), 2 * d, StrokeCap.Round); drawPath(shape { moveTo(o.x, o.y - r * 1.95f); lineTo(o.x + r * 1.4f, o.y - r * 1.4f); lineTo(o.x, o.y - r * 0.85f); close() }, Salt.red) }
        Lineup.FENCE -> { drawCircle(ring, r + e, o); drawCircle(Salt.ropeDark, r, o); drawCircle(Salt.rope, r * 0.62f, o) } } }

/** Whoever looks: a small open eye, looking along [u]. */
internal fun DrawScope.eye(at: Offset, u: Offset, k: Float = 12.dp.toPx()) { val d = density; val n = u.left; val a = at - n * k; val b = at + n * k
    val lid = shape { moveTo(a.x, a.y); val p = at + u * (k * 1.0f); quadraticTo(p.x, p.y, b.x, b.y); val q = at - u * (k * 1.0f); quadraticTo(q.x, q.y, a.x, a.y); close() }
    drawPath(lid, Color.White); drawPath(lid, Salt.ink, style = Stroke(2.2f * d, join = StrokeJoin.Round)); drawCircle(Salt.ink, k * 0.36f, at + u * (k * 0.12f)) }

/** A small flag on a stick, planted at [at]. */
internal fun DrawScope.flag(at: Offset, color: Color = Salt.red, k: Float = 30.dp.toPx()) { val d = density; drawOval(Salt.shade, at + Offset(-4 * d, -2 * d), Size(11 * d, 5 * d)); drawLine(Salt.ropeDark, at, at - Offset(0f, k), 2.6f * d, StrokeCap.Round); drawPath(shape { moveTo(at.x, at.y - k); lineTo(at.x + k * 0.62f, at.y - k * 0.8f); lineTo(at.x, at.y - k * 0.56f); close() }, color) }

/** Words on a small pale plate, easy to read on anything. With [off] the whole plate stands that far to the side of [at], whichever way that is, so that it never lies on the line it speaks of. */
internal fun DrawScope.plate(set: GeoSetter, text: String, to: Offset, size: Float = 15f, ink: Color = Salt.ink, ground: Color = Color.White, within: Rect? = null, alpha: Float = 1f, off: Offset = Offset.Zero) { val d = density; val st = sans(size.sp, ink.copy(alpha = alpha), FontWeight.Bold); val b = set.set(text, st); val w = b.w + 14 * d; val h = b.h + 10 * d
    val at = if (off == Offset.Zero) to else { val v = off.unit(); to + off + v * (abs(v.x) * w / 2 + abs(v.y) * h / 2) }
    val c = if (within == null) at else Offset(at.x.coerceIn(within.left + w / 2, max(within.left + w / 2, within.right - w / 2)), at.y.coerceIn(within.top + h / 2, max(within.top + h / 2, within.bottom - h / 2)))
    drawRoundRect(Salt.shade.copy(alpha = 0.12f * alpha), c - Offset(w / 2, h / 2 - 2 * d), Size(w, h), CornerRadius(9 * d)); drawRoundRect(ground.copy(alpha = ground.alpha * alpha), c - Offset(w / 2, h / 2), Size(w, h), CornerRadius(9 * d)); b.draw(this, c - Offset(b.w / 2, b.h / 2)) }

// ------------------------------------------------------------------------------------------------ standing on the plain

/** The plain as seen by someone standing on it, in a picture [w] wide: [k] pixels to a degree, the edge of the world at [horizon]. */
internal class Vista(val w: Float, val h: Float, val horizon: Float, val k: Float) {
    internal val air = Brush.verticalGradient(0f to Color(0xFF9CCFE2), 0.55f to Color(0xFFCFE8EA), 1f to Color(0xFFFCE9CF), endY = horizon); internal val salt = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF6F1E8), Color(0xFFEFE8DB)), horizon, h); internal val mist = Brush.verticalGradient(listOf(Color(0x00FFFFFF), Color(0xCCFFFFFF), Color(0x00FFFFFF)), horizon - h / 90, horizon + h / 70)
    fun x(x: Double, z: Double) = w / 2 + (Sees.across(x, z) * k).toFloat()
    fun y(up: Double, z: Double) = horizon - (Sees.up(up, z) * k).toFloat()
    /** Metres to the side for one pixel, at [z] ahead. */
    fun metres(z: Double) = z * PI / 180 / k
    /** Cracks in the salt, running away to the horizon: near ones, then far ones. */
    val cracks: List<Path> = listOf(1.6 to 9.0, 9.0 to 24.0, 24.0 to 70.0).mapIndexed { q, (from, to) -> Path().apply { val cell = 1.25 * (q + 1); val r = Random(9 + q); val half = to * (w / 2 / k + 3) * PI / 180; val rows = ((to - from) / cell).toInt(); val cols = (2 * half / cell).toInt()
        val grid = List(rows + 1) { j -> List(cols + 1) { i -> val z = from + j * cell + r.nextDouble(-0.3, 0.3) * cell; Offset(x(-half + (i + (j % 2) * 0.5 + r.nextDouble(-0.25, 0.25)) * cell, z), y(0.0, z)) } }
        for (j in 0 until rows) for (i in 0 until cols) { val a = grid[j][i]; if (a.x < -60 || a.x > w + 60) continue; val b = grid[j][i + 1]; val c = grid[j + 1][if (j % 2 == 0) i else i + 1]; if ((i + j) % 3 != 0) { moveTo(a.x, a.y); lineTo(b.x, b.y) }; moveTo(a.x, a.y); lineTo(c.x, c.y) } } }
}
internal fun DrawScope.sky(v: Vista) {
    drawRect(v.air, Offset.Zero, Size(size.width, v.horizon)); drawRect(v.salt, Offset(0f, v.horizon), Size(size.width, size.height - v.horizon))
    // A thin mist where the land meets the sky, and far birds that never move.
    drawRect(v.mist, Offset(0f, v.horizon - v.h / 90), Size(size.width, v.h / 90 + v.h / 70))
    v.cracks.forEachIndexed { i, p -> drawPath(p, Salt.crack.copy(alpha = floatArrayOf(0.95f, 0.75f, 0.45f)[i]), style = Stroke((1.5f - 0.35f * i) * density)) }
    for ((x, s) in listOf(0.80f to 1f, 0.845f to 0.8f, 0.875f to 0.95f, 0.13f to 0.7f)) flamingo(Offset(size.width * x, v.horizon + 3.dp.toPx() * s), 11.dp.toPx() * s) }
private fun DrawScope.flamingo(at: Offset, k: Float) { val c = Color(0xFFEE8FA0); val w = k * 0.09f; drawLine(c, at, at - Offset(0f, k * 0.5f), w); drawOval(c, at + Offset(-k * 0.28f, -k * 0.68f), Size(k * 0.52f, k * 0.26f)); drawPath(shape { moveTo(at.x + k * 0.2f, at.y - k * 0.6f); cubicTo(at.x + k * 0.42f, at.y - k * 0.7f, at.x + k * 0.1f, at.y - k * 0.95f, at.x + k * 0.3f, at.y - k * 1.05f); lineTo(at.x + k * 0.4f, at.y - k * 0.96f) }, c, style = Stroke(w * 1.5f, cap = StrokeCap.Round)) }

/** Light on a round pole from side to side, for a pole one pixel wide: it is stretched to the width it is seen at. */
private val shine = HashMap<Color, Brush>()
private fun round(color: Color, dark: Color) = shine.getOrPut(color) { Brush.horizontalGradient(listOf(color, androidx.compose.ui.graphics.lerp(color, Color.White, 0.28f), color, dark), 0f, 1f) }
/** A bamboo pole standing [z] metres ahead and [x] to the side, true to size. [bands] tells it apart without colour. */
internal fun DrawScope.pole(v: Vista, x: Double, z: Double, color: Color, dark: Color, bands: Int = 0) { val l = v.x(x - Sees.THICK / 2, z); val r = v.x(x + Sees.THICK / 2, z); val t = v.y(Sees.TALL, z); val b = v.y(0.0, z); val w = r - l
    drawOval(Salt.shade, Offset(l, b - w * 0.16f), Size(w, w * 0.32f))
    withTransform({ translate(l, 0f); scale(w, 1f, Offset.Zero) }) { drawRoundRect(round(color, dark), Offset(0f, t), Size(1f, b - t), CornerRadius(0.2f, w * 0.2f)) }
    if (w > 3) { for (i in 1..4) { val y = t + (b - t) * i / 5f; drawLine(dark.copy(alpha = 0.7f), Offset(l, y), Offset(r, y), w * 0.08f) }; for (i in 0 until bands) { val y = t + (b - t) * (0.1f + 0.16f * i); drawRect(Color.White.copy(alpha = 0.92f), Offset(l, y), Size(w, (b - t) * 0.07f)) } }
    drawOval(androidx.compose.ui.graphics.lerp(color, Color.White, 0.45f), Offset(l, t - w * 0.14f), Size(w, w * 0.32f)) }

/** The friend who holds a pole, standing on its right: a girl with a long plait, or a [boy] in a blue kurta. [step] moves the feet. */
internal fun DrawScope.friend(v: Vista, x: Double, z: Double, step: Float = 0f, boy: Boolean = false) { val cloth = if (boy) Color(0xFF2C7C74) else Salt.rani; val dark = if (boy) Color(0xFF1B544E) else Salt.raniDark; val m = (v.y(0.0, z) - v.y(1.0, z)); val g = v.y(0.0, z); val px = v.x(x, z); val c = px + m * 0.33f; fun at(dx: Float, up: Float) = Offset(c + dx * m, g - up * m)
    val s = sin(step * 2 * PI).toFloat()
    drawOval(Salt.shade.copy(alpha = 0.16f), Offset(c - m * 0.2f, g - m * 0.025f), Size(m * 0.42f, m * 0.06f))
    for (i in listOf(-1f, 1f)) { drawLine(Color(0xFFF3E9D8), at(i * 0.055f, 0.45f), at(i * 0.055f + s * i * 0.1f, 0.05f), m * 0.09f, StrokeCap.Round); drawLine(Salt.ropeDark, at(i * 0.055f + s * i * 0.1f - 0.04f, 0.025f), at(i * 0.055f + s * i * 0.1f + 0.02f, 0.025f), m * 0.045f, StrokeCap.Round) }
    drawPath(shape { val a = at(-0.115f, 0.98f); val b = at(0.115f, 0.98f); val q = at(0.185f, 0.36f); val r = at(-0.185f, 0.36f); moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(q.x, q.y); quadraticTo(c, g - 0.31f * m, r.x, r.y); close() }, cloth)
    drawLine(dark, at(-0.17f, 0.395f), at(0.17f, 0.395f), m * 0.035f, StrokeCap.Round); if (!boy) drawPath(shape { val a = at(0.08f, 1.0f); moveTo(a.x, a.y); val b = at(-0.02f, 0.72f); val e = at(0.17f, 0.5f); quadraticTo(b.x, b.y, e.x, e.y) }, Salt.sun, style = Stroke(m * 0.05f, cap = StrokeCap.Round))
    val hand = Offset(px + m * 0.05f, g - 0.86f * m); drawLine(cloth, at(-0.09f, 0.93f), mix(at(-0.09f, 0.93f), hand, 0.55f), m * 0.085f, StrokeCap.Round); drawLine(Salt.skin, mix(at(-0.09f, 0.93f), hand, 0.5f), hand, m * 0.06f, StrokeCap.Round); drawCircle(Salt.skin, m * 0.042f, hand); drawLine(cloth, at(0.1f, 0.93f), at(0.17f, 0.66f), m * 0.08f, StrokeCap.Round); drawCircle(Salt.skin, m * 0.038f, at(0.175f, 0.63f))
    if (!boy) { drawLine(Salt.hair, at(0.07f, 1.13f), at(0.115f, 0.82f), m * 0.055f, StrokeCap.Round); drawCircle(Salt.sun, m * 0.03f, at(0.118f, 0.8f)) }
    drawLine(Salt.skin, at(0f, 1.0f), at(0f, 1.06f), m * 0.07f); drawCircle(Salt.hair, m * 0.118f, at(0.012f, 1.165f)); drawCircle(Salt.skin, m * 0.1f, at(-0.008f, 1.145f)); if (m > 40) { for (i in listOf(-0.045f, 0.025f)) drawCircle(Salt.hair, m * 0.012f, at(i, 1.15f)); drawPath(shape { val a = at(-0.045f, 1.115f); moveTo(a.x, a.y); val q = at(-0.01f, 1.09f); val e = at(0.025f, 1.115f); quadraticTo(q.x, q.y, e.x, e.y) }, Salt.raniDark, style = Stroke(m * 0.012f, cap = StrokeCap.Round)) } }

/** A sheet of map paper with its folds. */
internal fun DrawScope.sheet(r: Rect) { val d = density; drawRoundRect(Salt.shade.copy(alpha = 0.22f), r.topLeft + Offset(2 * d, 5 * d), r.size, CornerRadius(5 * d)); drawRoundRect(Salt.sheet, r.topLeft, r.size, CornerRadius(5 * d))
    for (i in 1..3) drawLine(Salt.sheetEdge.copy(alpha = 0.7f), Offset(r.left + r.width * i / 4, r.top), Offset(r.left + r.width * i / 4, r.bottom), 1.2f * d); drawLine(Salt.sheetEdge.copy(alpha = 0.7f), Offset(r.left, r.center.y), Offset(r.right, r.center.y), 1.2f * d); drawRoundRect(Salt.sheetEdge, r.topLeft, r.size, CornerRadius(5 * d), style = Stroke(1.5f * d)) }
/** A thin drawn line, dashed or whole. */
internal fun DrawScope.thin(a: Offset, b: Offset, color: Color = Salt.ink, w: Float = 2.5f.dp.toPx(), dash: Boolean = false, alpha: Float = 1f) = drawLine(color.copy(alpha = color.alpha * alpha), a, b, w, StrokeCap.Round, if (dash) dash(w * 2.4f, w * 2.4f) else null)
internal fun near(a: Double, b: Double, by: Double) = abs(a - b) <= by
