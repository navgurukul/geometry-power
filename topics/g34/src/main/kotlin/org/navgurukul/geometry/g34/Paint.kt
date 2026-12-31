package org.navgurukul.geometry.g34

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.GeoSetter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

// Glass, water, brass: everything drawn with a pen. Round things are true ovals, not many-sided ones.

private const val RAD = PI / 180
/** Space on the screen: the point [about] lies at [c], one step is [k] pixels, and the eye walks round by [turn] and climbs by [lift] degrees. */
internal class See(val c: Offset, val k: Float, val turn: Double, val lift: Double, val about: V3 = V3.O) { private val t = turn * RAD; private val l = lift * RAD
    val right = V3(cos(t), sin(t), 0.0); /** From the scene to the eye. */ val toward = V3(sin(t) * cos(l), -cos(t) * cos(l), sin(l)); val up = V3(-sin(t) * sin(l), cos(t) * sin(l), cos(l))
    fun at(v: V3): Offset { val x = v.x - about.x; val y = v.y - about.y; val z = v.z - about.z; return Offset((c.x + k * (x * right.x + y * right.y)).toFloat(), (c.y - k * (x * up.x + y * up.y + z * up.z)).toFloat()) }
    fun at(x: Double, y: Double, z: Double) = at(V3(x, y, z))
    /** A step in space as a step on the screen. */
    fun way(v: V3) = Offset((k * (v dot right)).toFloat(), (-k * (v dot up)).toFloat())
    /** Bigger is nearer to us. */
    fun near(v: V3) = (v - about) dot toward }

/** How a solid lies in space: where the middle of its floor is, and which way its own three directions point. */
internal class Lay(val o: V3 = V3.O, val x: V3 = V3.X, val y: V3 = V3.Y, val z: V3 = V3.Z) { fun at(a: Double, b: Double, c: Double) = V3(o.x + x.x * a + y.x * b + z.x * c, o.y + x.y * a + y.y * b + z.y * c, o.z + x.z * a + y.z * b + z.z * c)
    fun at(v: V3) = at(v.x, v.y, v.z)
    fun moved(by: V3) = Lay(o + by, x, y, z)
    companion object { /** Tipped by [deg] towards the right. */ fun tipped(o: V3, deg: Double): Lay { val c = cos(deg * RAD); val s = sin(deg * RAD); return Lay(o, V3(c, 0.0, -s), V3.Y, V3(s, 0.0, c)) }
        /** Upside down. */ fun over(o: V3) = Lay(o, V3.X, -V3.Y, -V3.Z)
        /** Lying on its side, pointing along [deg] on the table. */ fun lying(o: V3, deg: Double): Lay { val z = V3(cos(deg * RAD), sin(deg * RAD), 0.0); return Lay(o, V3(-z.y, z.x, 0.0), V3.Z, z) } } }

/** Paths that are used again and again, so that nothing is made while a finger moves. */
internal class Pen { val a = Path(); val b = Path(); val c = Path().apply { fillType = PathFillType.EvenOdd } }
internal val DASHED = PathEffect.dashPathEffect(floatArrayOf(9f, 11f))
internal object Glass { val RED = Color(0xFFEE4B3E); val BLUE = Color(0xFF3E8BF2); val YELLOW = Color(0xFFF8BE33); val WATER = Color(0xFF2E9BE6); val PALE = Color(0xFF9ED8FF); val BRASS = Color(0xFFE2A53B); val IVORY = Color(0xFFFFF3DC); val CORAL = Color(0xFFFF7F66)
    val ROOMS = listOf(RED, BLUE, YELLOW) }

/** Light comes over the left shoulder: 0 in the dark, 1 full on. */
internal fun See.light(n: V3) = max(0.0, (n dot right) * -0.46 + (n dot up) * 0.60 + (n dot toward) * 0.65).toFloat()
internal fun shaded(c: Color, l: Float) = if (l > 0.78f) lerp(c, Color.White, (l - 0.78f) * 0.9f).copy(alpha = c.alpha) else lerp(c, Color(0xFF14080C), (0.78f - l) * 0.58f).copy(alpha = c.alpha)

internal fun Path.poly(o: List<Offset>, close: Boolean = true): Path { rewind(); o.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }; if (close) close(); return this }
internal fun Path.go(p: Offset, first: Boolean) { if (first) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
/** One flat piece. */
internal fun DrawScope.flat(see: See, ps: List<V3>, color: Color, pen: Pen, line: Color? = null, width: Float = 1.5f, shade: Boolean = true) { val n = ((ps[1] - ps[0]) cross (ps[2] - ps[0])).unit.let { if (it dot see.toward < 0) -it else it }
    pen.a.rewind(); for (i in ps.indices) pen.a.go(see.at(ps[i]), i == 0); pen.a.close(); drawPath(pen.a, if (shade) shaded(color, see.light(n)) else color); if (line != null) drawPath(pen.a, line, style = Stroke(width.dp.toPx(), join = StrokeJoin.Round)) }
internal fun DrawScope.edge(see: See, a: V3, b: V3, color: Color, width: Float = 2f, dash: Boolean = false) = drawLine(color, see.at(a), see.at(b), width.dp.toPx(), StrokeCap.Round, if (dash) DASHED else null)

private const val N = 48
private val COS = DoubleArray(N + 1) { cos(it * 2 * PI / N) }; private val SIN = DoubleArray(N + 1) { sin(it * 2 * PI / N) }
internal fun Path.disc(see: See, lay: Lay, z: Double, r: Double, first: Boolean = true) { if (first) rewind(); for (i in 0 until N) go(see.at(lay.at(r * COS[i], r * SIN[i], z)), i == 0); close() }
internal fun Path.arc(see: See, lay: Lay, z: Double, r: Double, from: Double, to: Double, first: Boolean) { val m = max(2, (abs(to - from) / (2 * PI) * N).toInt() + 1); for (i in 0..m) { val a = from + (to - from) * i / m; go(see.at(lay.at(r * cos(a), r * sin(a), z)), first && i == 0) } }
private fun Lay.eye(see: See) = V3(see.toward dot x, see.toward dot y, see.toward dot z)
/** Where the outline of a round side begins and ends, as angles; null when only one of its discs shows. */
private fun rim(see: See, lay: Lay, z1: Double, r1: Double, z2: Double, r2: Double): Pair<Double, Double>? { val e = lay.eye(see); val m = hypot(e.x, e.y); val q = if (m < 1e-6) 9.0 else -(r1 - r2) * e.z / ((z2 - z1) * m); if (abs(q) >= 1) return null; val p = atan2(e.y, e.x); val a = acos(q); return p - a to p + a }
/** The outline of a round side from [z1] up to [z2]: a can, a cone or a piece of one. */
internal fun Path.round(see: See, lay: Lay, z1: Double, r1: Double, z2: Double, r2: Double): Path { rewind(); val (f, t) = rim(see, lay, z1, r1, z2, r2) ?: run { if (r1 >= r2) disc(see, lay, z1, r1) else disc(see, lay, z2, r2); return this }
    if (lay.eye(see).z >= 0) { arc(see, lay, z1, r1, f, t, true); arc(see, lay, z2, r2, t, f + 2 * PI, false) } else { arc(see, lay, z1, r1, t, f + 2 * PI, true); arc(see, lay, z2, r2, f, t, false) }; close(); return this }
/** The outline of half a ball standing on its round side, mouth up. */
internal fun Path.bowl(see: See, lay: Lay, r: Double): Path { rewind(); val e = lay.eye(see); val m = hypot(e.x, e.y); if (m < 1e-6) { disc(see, lay, r, r); return this }; val s = V3(-e.y / m, e.x / m, 0.0); val w = (e cross s).let { if (it.z < 0) it else -it }
    for (i in 0..24) { val a = i * PI / 24; go(see.at(lay.at(r * (s.x * cos(a) + w.x * sin(a)), r * (s.y * cos(a) + w.y * sin(a)), r + r * w.z * sin(a))), i == 0) }
    val p = atan2(e.y, e.x); val end = p + PI / 2 + PI; if (e.z >= 0) arc(see, lay, r, r, end, p + PI / 2, false) else arc(see, lay, r, r, end - 2 * PI, p + PI / 2, false); close(); return this }
internal fun Path.of(see: See, lay: Lay, b: Body): Path = when (b.sort) { Sort.CONE -> round(see, lay, 0.0, b.a.toDouble(), b.h.toDouble(), 0.0); Sort.BOWL -> bowl(see, lay, b.a.toDouble()); Sort.BALL -> { rewind(); val c = see.at(lay.at(0.0, 0.0, b.a.toDouble())); val r = b.a * see.k; addOval(Rect(c, r)); this }; else -> round(see, lay, 0.0, b.a.toDouble(), b.h.toDouble(), b.a.toDouble()) }

/** The painted side of something round, light on the left. [inside]: the far wall, seen through its mouth. */
internal fun DrawScope.side(see: See, lay: Lay, z1: Double, r1: Double, z2: Double, r2: Double, color: Color, pen: Pen, inside: Boolean = false) { val e = lay.eye(see); val m = 24; val step = 2 * PI / m
    for (i in 0 until m) { val a = i * step; val mid = a + step / 2; val n = V3((z2 - z1) * cos(mid), (z2 - z1) * sin(mid), r1 - r2).unit; val out = n dot e; if (inside == (out > 0)) continue; val b = a + step * 1.08
        val w = lay.x * n.x + lay.y * n.y + lay.z * n.z; pen.b.rewind(); pen.b.go(see.at(lay.at(r1 * cos(a), r1 * sin(a), z1)), true); pen.b.go(see.at(lay.at(r1 * cos(b), r1 * sin(b), z1)), false); pen.b.go(see.at(lay.at(r2 * cos(b), r2 * sin(b), z2)), false); pen.b.go(see.at(lay.at(r2 * cos(a), r2 * sin(a), z2)), false); pen.b.close()
        drawPath(pen.b, shaded(color, see.light(if (inside) -w else w))) } }
/** A lit ball. */
internal fun DrawScope.ball(c: Offset, r: Float, color: Color) { drawCircle(shaded(color, 0.28f), r, c); for (i in 1..6) { val t = i / 6f; drawCircle(shaded(color, 0.28f + 0.72f * t).copy(alpha = 0.55f), r * (1 - 0.13f * i), c + Offset(-r * 0.052f * i, -r * 0.066f * i)) } }

/** Clear glass: a breath of tint, a rim, and one streak of light. */
internal fun DrawScope.glass(see: See, lay: Lay, v: Vessel, tint: Color, ink: Color, pen: Pen, back: Boolean) { outline(see, lay, v, pen.a); if (back) { drawPath(pen.a, tint.copy(alpha = 0.20f)); pen.b.disc(see, lay, v.h, v.r); drawPath(pen.b, tint.copy(alpha = 0.16f)); drawPath(pen.b, ink.copy(alpha = 0.6f), style = Stroke(1.6.dp.toPx())); return }
    val w = 2.2.dp.toPx(); drawPath(pen.a, ink, style = Stroke(w, join = StrokeJoin.Round)); pen.b.rewind(); val e = lay.eye(see); val p = atan2(e.y, e.x); pen.b.arc(see, lay, v.h, v.r, p - PI / 2, p + PI / 2, true); drawPath(pen.b, ink, style = Stroke(w))
    val q = p - 0.95; pen.b.rewind(); for (i in 0..10) { val z = v.h * (0.14 + 0.72 * i / 10); val r = v.reach(z) * 0.93; pen.b.go(see.at(lay.at(r * cos(q), r * sin(q), z)), i == 0) }; drawPath(pen.b, Color(0x8CFFFFFF), style = Stroke(3.5.dp.toPx(), cap = StrokeCap.Round)) }
internal fun outline(see: See, lay: Lay, v: Vessel, path: Path) = when (v.sort) { Sort.CONE -> path.round(see, lay, 0.0, 0.0, v.h, v.r); Sort.BOWL -> path.bowl(see, lay, v.r); else -> path.round(see, lay, 0.0, v.r, v.h, v.r) }

/** What is in [v], level however it is tipped. [amount] in cubic centimetres; [at] is where the middle of its floor stands. */
internal fun DrawScope.water(see: See, v: Vessel, at: V3, deg: Double, amount: Double, color: Color, pen: Pen, top: Color = lerp(color, Color.White, 0.42f)) { if (amount < v.full * 0.0015) return; val lay = Lay.tipped(at, deg); val up = v.surface(deg, amount); val c = cos(deg * RAD); val s = sin(deg * RAD)
    // Where the level crosses the outline of the middle cut: the left wall, the floor, the right wall.
    var lo = 9e9; var hi = -9e9; var px = 0.0; var ph = 0.0; val n = 24
    fun meet(x: Double, z: Double, first: Boolean) { val h = z * c - x * s; val w = x * c + z * s; if (!first && (h - up) * (ph - up) <= 0 && abs(h - ph) > 1e-9) { val t = (up - ph) / (h - ph); val q = px + (w - px) * t; lo = min(lo, q); hi = max(hi, q) }; px = w; ph = h }
    for (i in 0..n) { val z = v.h * (1 - i / n.toDouble()); meet(-v.reach(z), z, i == 0) }; for (i in 0..n) { val z = v.h * i / n.toDouble(); meet(v.reach(z), z, false) }
    if (hi <= lo) return; val mx = (lo + hi) / 2; val zm = (mx * s + up * c).coerceIn(0.0, v.h); val xm = mx * c - up * s; val deep = sqrt(max(0.0, v.reach(zm).let { it * it } - xm * xm)); val a = (hi - lo) / 2
    outline(see, lay, v, pen.a); pen.b.rewind(); fun p(t: Double) = see.at(at.x + mx + a * cos(t), at.y + deep * sin(t), at.z + up)
    for (i in 0..24) pen.b.go(p(PI + i * PI / 24), i == 0); val far = ((v.h + v.r) * 2 * see.k).toFloat(); val r = p(0.0); val l = p(PI); pen.b.lineTo(r.x + 2, r.y + far); pen.b.lineTo(l.x - 2, l.y + far); pen.b.close()
    clipPath(pen.a) { drawPath(pen.b, color); val m = p(0.0).x - a * see.k * 0.5f; drawRect(Color(0x1F06283F), Offset(m.toFloat(), min(r.y, l.y)), Size(far, far)) }
    pen.b.rewind(); for (i in 0 until 40) pen.b.go(p(i * PI / 20), i == 0); pen.b.close(); clipPath(pen.a) { drawPath(pen.b, top) } }

/** A dark patch under something that stands on a table. */
internal fun DrawScope.shadow(see: See, at: V3, r: Double, color: Color = Color(0x40100408)) { val c = see.at(at.x + r * 0.18, at.y, at.z); val w = (r * see.k * 1.12).toFloat(); val h = w * max(0.10f, sin(see.lift * RAD).toFloat()); drawOval(color, Offset(c.x - w, c.y - h), Size(w * 2, h * 2)) }

/** A size written beside a figure: [at] is what it belongs to, [way] the direction to stand clear in. */
internal class Note(val text: String, val at: Offset, val way: Offset, val color: Color, val size: Int = 17, /** How far off it starts, in dp. */ val off: Float = 4f)
/** Writes the notes on small plates, each as near to its place as it can stand without lying over another. */
internal fun DrawScope.notes(all: List<Note>, geo: GeoSetter, plate: Color) { val d = 1.dp.toPx(); val put = ArrayList<Rect>(); for (n in all) { val b = geo.set(n.text, display(n.size.sp, n.color)); val w = b.w + 12 * d; val h = b.h + 9 * d; val l = n.way.getDistance(); val u = if (l < 1e-3f) Offset(0f, -1f) else n.way / l
        fun box(t: Float, turn: Double): Rect { val v = Offset((u.x * cos(turn) - u.y * sin(turn)).toFloat(), (u.x * sin(turn) + u.y * cos(turn)).toFloat()); val c = n.at + v * (t * d) + Offset(v.x * w / 2, v.y * h / 2); return Rect(Offset(c.x - w / 2, c.y - h / 2), Size(w, h)) }
        fun free(r: Rect) = r.left > 2 * d && r.top > 0 && r.right < size.width - 2 * d && r.bottom < size.height && put.none { it.inflate(2 * d).overlaps(r) }
        var best = box(n.off, 0.0); if (!free(best)) search@ for (t in 0..9) for (a in TURNS) { val r = box(n.off + t * 7, a); if (free(r)) { best = r; break@search } }
        put += best; val gap = (best.center - n.at).getDistance() - max(w, h) / 2; if (gap > 14 * d) drawLine(n.color.copy(alpha = 0.5f), n.at, best.center, 1.3f * d)
        drawRoundRect(plate, best.topLeft, best.size, CornerRadius(7 * d)); b.draw(this, best.topLeft + Offset(6 * d, 4.5f * d)) } }
private val TURNS = doubleArrayOf(0.0, 0.5, -0.5, 1.0, -1.0, 1.6, -1.6, 2.4, -2.4)
/** An arrow from [a] to [b]. */
internal fun DrawScope.arrow(a: Offset, b: Offset, color: Color, width: Float = 3f) { val d = 1.dp.toPx(); val u = (b - a).let { it / it.getDistance().coerceAtLeast(1e-3f) }; val n = Offset(-u.y, u.x); drawLine(color, a, b, width * d, StrokeCap.Round); for (q in listOf(n, -n)) drawLine(color, b, b - u * (9 * d) + q * (7 * d), width * d, StrokeCap.Round) }
/** A brass rod laid along something, with a little stop at each end. */
internal fun DrawScope.rod(a: Offset, b: Offset, color: Color, width: Float = 3f) { val d = 1.dp.toPx(); val u = b - a; val l = u.getDistance().coerceAtLeast(1e-3f); val n = Offset(-u.y, u.x) / l * (6 * d); drawLine(color, a, b, width * d, StrokeCap.Round); for (p in listOf(a, b)) drawLine(color, p - n, p + n, width * d, StrokeCap.Round) }
/** The small square that says 'stands upright'. */
internal fun DrawScope.square(see: See, at: V3, u: V3, w: V3, size: Double, color: Color) { val p = see.at(at + u * size); val q = see.at(at + u * size + w * size); val r = see.at(at + w * size); val s = 1.8.dp.toPx(); drawLine(color, p, q, s); drawLine(color, q, r, s) }
internal fun DrawScope.write(geo: GeoSetter, text: String, at: Offset, style: TextStyle) { val b = geo.set(text, style); b.draw(this, at - Offset(b.w / 2, b.h / 2)) }

/** Corners of a box, the floor first, going round from the front left. */
internal fun corners(w: Double, d: Double, h: Double) = listOf(0.0, h).flatMap { z -> listOf(V3(0.0, 0.0, z), V3(w, 0.0, z), V3(w, d, z), V3(0.0, d, z)) }
/** The six walls as corners, in pairs: floor and ceiling, left and right, front and back, each going round as seen from outside. */
internal val WALLS = listOf(listOf(3, 2, 1, 0), listOf(4, 5, 6, 7), listOf(0, 4, 7, 3), listOf(1, 2, 6, 5), listOf(0, 1, 5, 4), listOf(2, 3, 7, 6))
internal val OUT = listOf(-V3.Z, V3.Z, -V3.X, V3.X, -V3.Y, V3.Y)
internal val EDGES = listOf(0 to 1, 1 to 2, 2 to 3, 3 to 0, 4 to 5, 5 to 6, 6 to 7, 7 to 4, 0 to 4, 1 to 5, 2 to 6, 3 to 7)
/** A straight-sided solid pulled up from any floor, one step on squared paper being one step here. */
internal fun DrawScope.pulled(see: See, floor: List<P>, z1: Double, z2: Double, top: Double, color: Color, pen: Pen, line: Color, about: P, lid: Boolean = true) { fun p(q: P, z: Double, k: Double) = V3(about.x + (q.x - about.x) * k, about.y + (q.y - about.y) * k, z)
    val n = floor.size; val k1 = 1.0; val turned = twiceSigned(floor) > 0
    val walls = floor.indices.map { i -> val a = floor[i]; val b = floor[(i + 1) % n]; if (turned) a to b else b to a }.map { (a, b) -> listOf(p(a, z1, k1), p(b, z1, k1), p(b, z2, top), p(a, z2, top)) }.filter { w -> ((w[1] - w[0]) cross (w[3] - w[0])).let { if (it.len < 1e-9) (w[1] - w[0]) cross (w[2] - w[0]) else it } dot see.toward > 0 }.sortedBy { w -> see.near((w[0] + w[1]) / 2.0) }
    for (w in walls) flat(see, if (top < 1e-6) w.take(3) else w, color, pen, line, 1.2f); if (lid && top > 1e-6 && z2 > z1 - 1e-9) flat(see, floor.map { p(it, z2, top) }, color, pen, line, 1.6f) }
internal fun twiceSigned(ps: List<P>) = ps.indices.sumOf { i -> val p = ps[i]; val q = ps[(i + 1) % ps.size]; p.x * q.y - p.y * q.x }
