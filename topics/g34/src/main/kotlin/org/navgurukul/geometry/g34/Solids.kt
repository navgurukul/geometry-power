package org.navgurukul.geometry.g34

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.core.geo.hull
import org.navgurukul.geometry.core.learn.Look
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

// Every solid of the questions, drawn true to its numbers in any pose, clear as glass, with whatever is inside.

/** Its floor, about the middle, one step a centimetre. Round ones have none. */
internal fun Body.ground(): List<P> = when (sort) { Sort.BOX, Sort.TENT -> listOf(P(-a / 2.0, -b / 2.0), P(a / 2.0, -b / 2.0), P(a / 2.0, b / 2.0), P(-a / 2.0, b / 2.0)); Sort.WEDGE -> listOf(P(-a / 2.0, -b / 3.0), P(a / 2.0, -b / 3.0), P(0.0, 2 * b / 3.0)); Sort.SLAB -> middle(outline).let { m -> outline.map { P(it.x - m.x, it.y - m.y) } }.let { if (twiceSigned(it) > 0) it else it.reversed() }; else -> emptyList() }
internal val Body.tip get() = V3(lean.toDouble(), 0.0, h.toDouble())
/** Points that hold its outline, in its own directions. */
internal fun Body.rim3(): List<V3> { fun ring(z: Double, r: Double) = List(24) { V3(r * cos(it * PI / 12), r * sin(it * PI / 12), z) }
    return when (sort) { Sort.CAN -> ring(0.0, a.toDouble()) + ring(h.toDouble(), a.toDouble()); Sort.CONE -> ring(0.0, a.toDouble()) + tip
    Sort.BOWL -> (0..8).flatMap { i -> val z = a * i / 8.0; ring(z, Vessel(Sort.BOWL, a, a).reach(z)) }; Sort.BALL -> (0..12).flatMap { i -> val t = PI * i / 12; ring(a - a * cos(t), a * sin(t)) }; Sort.TENT -> ground().map { V3(it.x, it.y, 0.0) } + tip; else -> ground().flatMap { listOf(V3(it.x, it.y, 0.0), V3(it.x, it.y, h.toDouble())) } } }
/** Where the eye must stand so that all of [ps] just fits into [room]. */
internal fun fitted(ps: List<V3>, room: Rect, turn: Double, lift: Double, most: Float = Float.MAX_VALUE): See { val one = See(Offset.Zero, 1f, turn, lift); val o = ps.map(one::at); val l = o.minOf { it.x }; val r = o.maxOf { it.x }; val t = o.minOf { it.y }; val b = o.maxOf { it.y }; val k = min(most, min(room.width / (r - l).coerceAtLeast(0.01f), room.height / (b - t).coerceAtLeast(0.01f))); return See(room.center - Offset((l + r) / 2, (t + b) / 2) * k, k, turn, lift) }
/** How the figure lies on the screen, as [Look] tells it. */
internal fun sight(see: See, ps: List<V3>, room: Size): Look { val o = ps.map(see::at); val out = hull(o.map { P(it.x.toDouble(), -it.y.toDouble()) }); val l = if (out.size < 3) Look() else Look.of(out, closed = true); val w = o.maxOf { it.x } - o.minOf { it.x }; val h = o.maxOf { it.y } - o.minOf { it.y }; return l.copy(small = (1 - maxOf(w / room.width, h / room.height) * 1.15).coerceIn(0.0, 1.0)) }

/** [b] lying as [lay], [q] of its height filled with [fill] from its floor (from its tip when [fromTip]). */
internal fun DrawScope.body(see: See, lay: Lay, b: Body, q: Double, fill: Color, ink: Color, pen: Pen, glass: Color = Color.White, fromTip: Boolean = false, strong: Float = 0.86f) { val u = 1.dp.toPx(); val line = Stroke(2.4f * u, join = StrokeJoin.Round); val thin = Stroke(1.4f * u, pathEffect = DASHED); val a = b.a.toDouble(); val h = b.h.toDouble(); val eye = see.toward dot lay.z; val some = fill.copy(alpha = strong); val lit = shaded(fill, 0.95f).copy(alpha = strong)
    when (b.sort) {
        Sort.CAN -> { pen.a.round(see, lay, 0.0, a, h, a); drawPath(pen.a, glass.copy(alpha = 0.22f)); pen.b.disc(see, lay, if (eye > 0) 0.0 else h, a); drawPath(pen.b, ink.copy(alpha = 0.5f), style = thin); if (q > 0) { side(see, lay, 0.0, a, h * q, a, some, pen); pen.b.disc(see, lay, if (eye > 0) h * q else 0.0, a); drawPath(pen.b, lit) }
            pen.a.round(see, lay, 0.0, a, h, a); drawPath(pen.a, ink, style = line); pen.b.disc(see, lay, if (eye > 0) h else 0.0, a); drawPath(pen.b, glass.copy(alpha = if (q > 0) 0.12f else 0.30f)); drawPath(pen.b, ink, style = line) }
        Sort.CONE -> { fun r(z: Double) = a * (1 - z / h)
            pen.a.round(see, lay, 0.0, a, h, 0.0); drawPath(pen.a, glass.copy(alpha = 0.22f)); if (q > 0) { val z1 = if (fromTip) h * (1 - q) else 0.0; val z2 = if (fromTip) h else h * q; side(see, lay, z1, r(z1), z2, r(z2), some, pen); val top = if (fromTip) z1 else z2; if (r(top) > 0.02 && (eye > 0) != fromTip) { pen.b.disc(see, lay, top, r(top)); drawPath(pen.b, lit) } }
            pen.a.round(see, lay, 0.0, a, h, 0.0); drawPath(pen.a, ink, style = line); pen.b.disc(see, lay, 0.0, a); if (eye < 0) { drawPath(pen.b, glass.copy(alpha = 0.16f)); drawPath(pen.b, ink, style = line) } else drawPath(pen.b, ink.copy(alpha = 0.55f), style = thin) }
        Sort.BALL -> { val c = see.at(lay.at(0.0, 0.0, a)); val r = b.a * see.k; drawCircle(glass.copy(alpha = 0.22f), r, c); if (q > 0) { val z = 2 * a * q; val reach = domeReach(a, z - a); val o = lay.at(0.0, 0.0, 0.0); val flat = Lay(V3(o.x, o.y, o.z)); pen.a.rewind(); pen.a.addOval(Rect(c, r)); val y = see.at(o.x, o.y, o.z + z).y; clipPath(pen.a) { drawRect(some, Offset(c.x - r, y), Size(2 * r, 3 * r)) }; pen.b.disc(see, flat, z, reach); drawPath(pen.b, lit) }
            drawCircle(ink, r, c, style = line); pen.b.disc(see, Lay(lay.at(0.0, 0.0, a)), 0.0, a); drawPath(pen.b, ink.copy(alpha = 0.45f), style = thin) }
        Sort.BOWL -> { val v = Vessel(Sort.BOWL, b.a, b.a); glass(see, lay, v, glass, ink, pen, true); if (q > 0) water(See(see.at(lay.o), see.k, 0.0, see.lift), v, V3.O, 0.0, v.upTo(a * q), fill, pen); glass(see, lay, v, glass, ink, pen, false) }
        Sort.SLAB -> slab(see, lay, b, q, fill, ink, pen)
        else -> { val g = b.ground(); val pointed = b.sort == Sort.TENT; fun at(p: P, t: Double) = lay.at(if (pointed) V3(p.x + (b.tip.x - p.x) * t, p.y - p.y * t, h * t) else V3(p.x, p.y, h * t))
            val n = g.size
            fun near(ps: List<V3>): Boolean { val v = (ps[1] - ps[0]) cross (ps[2] - ps[0]); return v dot see.toward > 0 }
            fun face(ps: List<V3>, col: Color, st: Stroke?) { pen.a.rewind(); ps.forEachIndexed { i, p -> pen.a.go(see.at(p), i == 0) }; pen.a.close(); if (st == null) drawPath(pen.a, col) else drawPath(pen.a, col, style = st) }
            val low = g.map { at(it, 0.0) }.reversed(); val high = g.map { at(it, 1.0) }; val walls = g.indices.map { i -> val p = g[i]; val e = g[(i + 1) % n]; if (pointed) listOf(at(p, 0.0), at(e, 0.0), lay.at(b.tip)) else listOf(at(p, 0.0), at(e, 0.0), at(e, 1.0), at(p, 1.0)) }.sortedBy { w -> see.near((w[0] + w[1]) / 2.0 + if (pointed) V3.O else (w[3] - w[0]) / 2.0) }
            val all = listOf(low) + (if (pointed) emptyList() else listOf(high)); for (f in all + walls) if (!near(f)) face(f, ink.copy(alpha = 0.5f), thin); for (f in all + walls) if (near(f)) face(f, glass.copy(alpha = 0.20f), null)
            if (q > 0) { for (i in g.indices.sortedBy { i -> see.near((at(g[i], 0.0) + at(g[(i + 1) % n], 0.0)) / 2.0) }) { val p = g[i]; val e = g[(i + 1) % n]; val w = listOf(at(p, 0.0), at(e, 0.0), at(e, q), at(p, q)); if (near(w)) { val nrm = ((w[1] - w[0]) cross (w[2] - w[0])).unit; face(w, shaded(fill, see.light(nrm)).copy(alpha = strong), null) } }; val top = g.map { at(it, q) }; if (q < 0.999 || !pointed) if (near(top)) face(top, lit, null); if (near(low)) face(low, shaded(fill, see.light(-lay.z)).copy(alpha = strong), null) }
            for (f in all + walls) if (near(f)) face(f, ink, line) } } }

/** A block on a floor with notches: its walls hide one another, so it is painted solid, the far walls first. Each square on it is one square centimetre. */
private fun DrawScope.slab(see: See, lay: Lay, b: Body, q: Double, fill: Color, ink: Color, pen: Pen) { val u = 1.dp.toPx(); val line = Stroke(2.4f * u, join = StrokeJoin.Round); val g = b.ground(); val h = b.h.toDouble(); val n = g.size
    fun wall(i: Int, t: Double): List<V3> { val p = g[i]; val e = g[(i + 1) % n]
        return listOf(lay.at(p.x, p.y, 0.0), lay.at(e.x, e.y, 0.0), lay.at(e.x, e.y, h * t), lay.at(p.x, p.y, h * t)) }
    fun way(w: List<V3>) = ((w[1] - w[0]) cross (w[2] - w[0])).unit
    fun face(ps: List<V3>, col: Color) { pen.a.rewind(); ps.forEachIndexed { i, p -> pen.a.go(see.at(p), i == 0) }; pen.a.close(); drawPath(pen.a, col) }
    val left = g.indices.filter { way(wall(it, 1.0)) dot see.toward > 0 }.toMutableList()
    /** Whether wall [a] can stand before wall [c]. */ fun hides(a: Int, c: Int): Boolean { val x = wall(a, 1.0); val y = wall(c, 1.0); val nx = way(x); val ny = way(y); return y.any { (it - x[0]) dot nx < -1e-6 } && x.any { (it - y[0]) dot ny > 1e-6 } }
    while (left.isNotEmpty()) { val i = left.firstOrNull { a -> left.none { it != a && hides(a, it) } } ?: left.minBy { val w = wall(it, 1.0); see.near((w[0] + w[2]) / 2.0) }; left.remove(i); val w = wall(i, 1.0); val lit = see.light(way(w)); face(w, shaded(PALE, lit)); if (q > 0) face(wall(i, q), shaded(fill, lit)); face(w, Color.Transparent); drawPath(pen.a, ink, style = line) }
    val top = g.map { lay.at(it.x, it.y, h) }; face(top, if (q > 0.999) shaded(fill, 0.95f) else PALE); val m = middle(b.outline)
    clipPath(pen.a) { for (i in 0..6) { drawLine(ink.copy(alpha = 0.6f), see.at(lay.at(i - m.x, -m.y, h)), see.at(lay.at(i - m.x, 6 - m.y, h)), 1.1f * u); drawLine(ink.copy(alpha = 0.6f), see.at(lay.at(-m.x, i - m.y, h)), see.at(lay.at(6 - m.x, i - m.y, h)), 1.1f * u) } }; drawPath(pen.a, ink, style = line) }
private val PALE = Color(0xFFFBF7DF)

/** The sizes written on [b]: its reach or its width, its upright height unless that is hidden, its slope. Lines inside are drawn too. */
internal fun DrawScope.sizes(see: See, lay: Lay, b: Body, ink: Color, width: Boolean, hidden: Boolean, unit: String = "", height: Boolean = true, upright: Color = ink): List<Note> { val u = 1.dp.toPx(); val out = ArrayList<Note>(); val a = b.a.toDouble(); val h = b.h.toDouble(); val eye = see.toward dot lay.z; fun at(x: Double, y: Double, z: Double) = see.at(lay.at(x, y, z))
    val mid = lay.at(0.0, 0.0, h / 2).let(see::at)
    /** Away from the middle of the figure. */ fun away(p: Offset) = (p - mid).let { if (it.getDistance() < 1f) Offset(0f, 1f) else it }
    val e = V3(see.toward dot lay.x, see.toward dot lay.y, 0.0); val phi = if (e.len < 1e-6) 0.0 else atan2(e.y, e.x)
    fun across(z: Double) { val t = listOf(phi + PI / 2, phi - PI / 2).maxBy { at(a * cos(it), a * sin(it), z).x }; val r = at(a * cos(t), a * sin(t), z); val c = at(0.0, 0.0, z); val l = at(-a * cos(t), -a * sin(t), z); drawLine(ink, if (width) l else c, r, 2.4f * u); drawCircle(ink, 3.5f * u, c); if (width) drawCircle(ink, 3.5f * u, l); drawCircle(ink, 3.5f * u, r); val at = if (width) c else (c + r) / 2f; out += Note(if (width) "${2 * b.a} across" else "${b.a}", at, (c - mid).let { if (it.getDistance() < 2 * u) Offset(0f, -1f) else it }, ink, 18, 5f) }
    fun along(z1: Double, z2: Double) { val t = listOf(phi + PI / 2, phi - PI / 2).minBy { at(a * cos(it), a * sin(it), h / 2).let { p -> p.x - p.y * 0.4f } }; val p = (at(a * cos(t), a * sin(t), z1) + at(a * cos(t), a * sin(t), z2)) / 2f; out += Note("${b.h}", p, away(p), upright, 18, 5f) }
    when (b.sort) { Sort.CAN -> { across(if (eye > 0) h else 0.0); if (height) along(0.0, h) }
        Sort.CONE -> { across(0.0); if (!hidden && height) { drawLine(upright, at(0.0, 0.0, 0.0), at(0.0, 0.0, h), 2.2f * u, pathEffect = DASHED); square(see, lay.at(0.0, 0.0, 0.0), lay.x * cos(phi - PI / 2) + lay.y * sin(phi - PI / 2), lay.z, a * 0.14, upright); out += Note("${b.h}", at(0.0, 0.0, h * 0.42), Offset(-1f, 0f), upright, 18, 5f) }; if (b.slope > 0) { val t = listOf(phi + PI / 2, phi - PI / 2).maxBy { at(a * cos(it), a * sin(it), 0.0).x }; val p = (at(a * cos(t), a * sin(t), 0.0) + at(0.0, 0.0, h)) / 2f; out += Note("${b.slope}", p, away(p).copy(y = 0f), ink, 18, 6f) } }
        Sort.BALL -> { val c = at(0.0, 0.0, a); val r = Offset(b.a * see.k, 0f); drawLine(ink, if (width) c - r else c, c + r, 2.4f * u); drawCircle(ink, 3.5f * u, c); out += Note(if (width) "${2 * b.a} across" else "${b.a}", if (width) c else c + r / 2f, Offset(0f, -1f), ink, 18, 5f) }
        Sort.BOWL -> across(a)
        else -> { val g = b.ground(); fun p(i: Int, z: Double) = at(g[i].x, g[i].y, z)
            fun mark(p: Offset, q: Offset, t: String, col: Color = ink) { val m = (p + q) / 2f; val d = q - p; val n = Offset(-d.y, d.x); out += Note(t, m, if (n.x * (m - mid).x + n.y * (m - mid).y < 0) -n else n, col, 18, 6f) }
            /** The nearer of the edges that carry the same size. */ fun best(l: List<Triple<V3, V3, String>>) = l.maxBy { (s, t, _) -> see.near((s + t) / 2.0) }.let { (s, t, w) -> mark(see.at(s), see.at(t), w) }
            fun q(i: Int, z: Double) = lay.at(g[i].x, g[i].y, z)
            when (b.sort) { Sort.BOX -> { best(listOf(Triple(q(0, 0.0), q(1, 0.0), "${b.a}"), Triple(q(2, 0.0), q(3, 0.0), "${b.a}"))); best(listOf(Triple(q(1, 0.0), q(2, 0.0), "${b.b}"), Triple(q(3, 0.0), q(0, 0.0), "${b.b}"))); (0..3).maxBy { i -> p(i, h / 2).x }.let { mark(p(it, 0.0), p(it, h), "${b.h}", upright) } }
                Sort.TENT -> { best(listOf(Triple(q(0, 0.0), q(1, 0.0), "${b.a}"), Triple(q(2, 0.0), q(3, 0.0), "${b.a}"))); best(listOf(Triple(q(1, 0.0), q(2, 0.0), "${b.b}"), Triple(q(3, 0.0), q(0, 0.0), "${b.b}"))); if (!hidden && height) { val f = V3(b.lean.toDouble(), 0.0, 0.0); drawLine(upright, see.at(lay.at(f)), see.at(lay.at(b.tip)), 2.2f * u, pathEffect = DASHED); square(see, lay.at(f), if (b.lean > 0) -lay.x else lay.x, lay.z, b.a * 0.07, upright); out += Note("${b.h}", see.at(lay.at(b.tip.x, 0.0, h * 0.36)), Offset(-1f, 0f), upright, 18, 5f) }
                    if (b.slope > 0) { val m = listOf(V3(b.a / 2.0, 0.0, 0.0), V3(0.0, -b.b / 2.0, 0.0), V3(-b.a / 2.0, 0.0, 0.0), V3(0.0, b.b / 2.0, 0.0)).filter { see.near(lay.at(it)) > see.near(lay.o) }.maxBy { see.at(lay.at(it)).x }; val s = see.at(lay.at(m)); val t = see.at(lay.at(b.tip)); drawLine(ink, s, t, 2.4f * u); out += Note("${b.slope}", s + (t - s) * 0.45f, Offset(1f, -0.3f), ink, 18, 6f) } }
                Sort.WEDGE -> { val z = if (eye > 0) h else 0.0; val low = if (lay.z.z > 0.9) 0.0 else z; mark(p(0, low), p(1, low), "${b.a}"); val f = lay.at(0.0, -b.b / 3.0, z); val t = lay.at(0.0, 2 * b.b / 3.0, z); drawLine(upright, see.at(f), see.at(t), 2.2f * u, pathEffect = DASHED); square(see, f, lay.x, lay.y, b.b * 0.09, upright); val way = see.at(t) - see.at(f); out += Note("${b.b}", see.at(f) + way * 0.55f, Offset(way.y, -way.x).let { if (it.x + it.y > 0) -it else it }, upright, 17, 4f); listOf(2, 1).maxBy { i -> (p(i, h / 2) - mid).let { it.x } }.let { mark(p(it, 0.0), p(it, h), "${b.h} long") } }
                else -> { (g.indices).maxBy { i -> p(i, h / 2).x }.let { mark(p(it, 0.0), p(it, h), "${b.h}", upright) } } } } }
    return out }
