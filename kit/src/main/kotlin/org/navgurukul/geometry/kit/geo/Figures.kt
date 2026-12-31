package org.navgurukul.geometry.kit.geo

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.AngleIs
import org.navgurukul.geometry.core.geo.Corner
import org.navgurukul.geometry.core.geo.Dot
import org.navgurukul.geometry.core.geo.Face
import org.navgurukul.geometry.core.geo.Fact
import org.navgurukul.geometry.core.geo.Figure
import org.navgurukul.geometry.core.geo.LengthIs
import org.navgurukul.geometry.core.geo.Midpoint
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.Parallel
import org.navgurukul.geometry.core.geo.Parallelogram
import org.navgurukul.geometry.core.geo.Part
import org.navgurukul.geometry.core.geo.Ring
import org.navgurukul.geometry.core.geo.SameAngle
import org.navgurukul.geometry.core.geo.SameLength
import org.navgurukul.geometry.core.geo.Side
import org.navgurukul.geometry.core.geo.SquareOn
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.letters
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.core.geo.neat
import org.navgurukul.geometry.kit.Ella

// Drawing a whole live Figure, the pieces a fact talks about, and the schoolbook marks for what is given.

/** The box a figure needs, its circles included. A figure with nothing in it yet gets a page of 10 by 10. */
fun Figure.span(): Span { if (points.isEmpty()) return Span(P(0, 0), P(10, 10)); val s = points.map { Span.of(listOf(this[it])) } + circles.map { Span.of(circle(it)) }; return Span(P(s.minOf { it.lo.x }, s.minOf { it.lo.y }), P(s.maxOf { it.hi.x }, s.maxOf { it.hi.y })) }

/** 27/5 reads better as 5.4 on a drawing; 1/3 and 5√2 stay exact. */
private fun short(n: Number): String { val d = n.toDouble(); return if (kotlin.math.abs(d * 100 - Math.round(d * 100)) < 1e-9) neat(d) else neat(n) }
/** The soft insides of a figure's shapes. Goes under everything else. */
fun DrawScope.insides(plot: Plot, fig: Figure, fill: Color = SOFT) = fig.faces.forEach { f -> area(plot, f.map { fig[it] }, fill) }
/** A figure's circles, lines, sides and points, without its insides ([insides]) or its letters ([letterTags]). [but] leaves out points drawn some other way.
 * [sharp] draws no points and gives its faces (not loose sides) truly sharp corners, for when learners must judge a corner itself. */
fun DrawScope.figure(plot: Plot, fig: Figure, color: Color = Ella.ink, width: Dp = Nib.line, dots: Boolean = true, but: Set<String> = emptySet(), sharp: Boolean = false) {
    for (c in fig.circles) ring(plot, fig.circle(c), color, width)
    for (l in fig.lines) fig.line(l).let { (a, b) -> line(plot, a, b, color, width) }
    val drawn = if (sharp) fig.faces.flatMap { f -> f.indices.map { Side(f[it], f[(it + 1) % f.size]) } }.toSet() else emptySet(); if (sharp) for (f in fig.faces) shape(plot, f.map { fig[it] }, color, null, width, sharp = true)
    for (s in fig.sides) if (s !in drawn) side(plot, fig[s.a], fig[s.b], color, width)
    if (dots && !sharp) for (p in fig.points) if (p !in but) dot(plot, fig[p], color) }
/** The letters of a figure, for [names]. */
fun letterTags(fig: Figure, only: Collection<String> = fig.points, color: Color = Ella.ink, size: Float = 19f): List<Tag> = only.map { name(it, fig[it], color, size) }

/** Lights up pieces of a figure, such as fact.parts(). Draw it before the figure's own lines. Points, sides, corners, shapes and circles each light up in their own way. */
fun DrawScope.glow(plot: Plot, fig: Figure, parts: Collection<Part>, color: Color = Ella.sun) = parts.forEach { p -> val soft = color.copy(alpha = color.alpha * 0.55f)
    when (p) {
        is Dot -> drawCircle(soft, 15.dp.toPx(), plot.at(fig[p.a]))
        is Side -> glow(plot, fig[p.a], fig[p.b], color)
        is Corner -> { val v = plot.at(fig[p.v]); val arm = minOf((plot.at(fig[p.a]) - v).getDistance(), (plot.at(fig[p.b]) - v).getDistance()); if (arm > 1) corner(plot, fig[p.a], fig[p.v], fig[p.b], color, size = (cornerSize(plot, fig[p.v], angle(fig[p.a], fig[p.v], fig[p.b]), arm) * 1.25f / density).dp, square = false) }
        is Face -> { val ps = p.points.map { fig[it] }; area(plot, ps, color.copy(alpha = 0.3f)); for (i in ps.indices) glow(plot, ps[i], ps[(i + 1) % ps.size], color, 11.dp) }
        is Ring -> p.circle(fig)?.let { drawCircle(soft, plot.px(it.r), plot.at(it.c), style = Stroke(14.dp.toPx())) }
        else -> {} } }

/**
 * Marks what is given the way a schoolbook does: strokes across equal sides, arrowheads on parallel lines, matching arcs in equal corners, a small square at 90°.
 * Gives back the numbers to write, for [names]. Facts with no usual mark (such as "in one row") draw nothing. Goes under the figure's own lines.
 */
fun DrawScope.given(plot: Plot, fig: Figure, facts: List<Fact>): List<Tag> { if (facts.isEmpty() || fig.points.isEmpty()) return emptyList()
    val out = ArrayList<Tag>(); val mid = centroid(fig.points.map { fig[it] })
    fun <T : Part> groups(pairs: List<Pair<T, T>>): List<List<T>> { val g = ArrayList<MutableList<T>>()
        for ((a, b) in pairs) { val x = g.firstOrNull { a in it }; val y = g.firstOrNull { b in it }; when { x == null && y == null -> g += mutableListOf(a, b).also { if (a == b) it.removeAt(1) }; x == null -> y!! += a; y == null -> x += b; x !== y -> { x += y; g.remove(y) } } }; return g }
    val same = groups(facts.flatMap { f -> when (f) { is SameLength -> listOf(f.x to f.y); is Midpoint -> listOf(Side(f.of.a, f.m) to Side(f.m, f.of.b)); else -> emptyList() } })
    val along = groups(facts.flatMap { f -> when (f) { is Parallel -> listOf(f.x to f.y); is Parallelogram -> f.ps.let { listOf(Side(it[0], it[1]) to Side(it[2], it[3]), Side(it[1], it[2]) to Side(it[3], it[0])) }; else -> emptyList() } })
    val equal = groups(facts.filterIsInstance<SameAngle>().map { it.x to it.y }); val sized = facts.filterIsInstance<AngleIs>()
    val done = HashMap<String, Int>() // how many arcs already stand at a point, so the next goes outside them
    fun mark(c: Corner, color: Color, arcs: Int) { val v = plot.at(fig[c.v]); val n = done.merge(c.v, 1, Int::plus)!! - 1; val arm = minOf((plot.at(fig[c.a]) - v).getDistance(), (plot.at(fig[c.b]) - v).getDistance())
        corner(plot, fig[c.a], fig[c.v], fig[c.b], color, arcs, size = if (n == 0) null else ((cornerSize(plot, fig[c.v], angle(fig[c.a], fig[c.v], fig[c.b]), arm) / density) + 9 * n).dp) }
    val inks = listOf(Ella.purple, Ella.orange, Ella.blue)
    equal.forEachIndexed { i, g -> for (c in g.distinct().sortedBy { it.size(fig) }) mark(c, inks[i % 3], i % 3 + 1) }
    for (a in sized) { if (equal.none { a.x in it }) mark(a.x, Ella.purple, 1); if (kotlin.math.abs(a.deg.toDouble() - 90) > 0.01) out += inCorner(short(a.deg) + "°", fig[a.x.a], fig[a.x.v], fig[a.x.b], key = "deg" + a.x.key) }
    for (f in facts) if (f is SquareOn) { val a = fig[f.x.a]; val b = fig[f.x.b]; val c = fig[f.y.a]; val d = fig[f.y.b]; val x = meet(a, b, c, d) ?: continue
        fun arm(p: P, q: P) = if ((p far x) > (q far x)) p else q
        corner(plot, arm(a, b), x, arm(c, d), Ella.purple) }
    along.forEachIndexed { i, g -> for (s in g.distinct()) arrows(plot, fig[s.a], fig[s.b], i + 1, at = if (same.any { s in it }) 0.66 else 0.5) }
    same.forEachIndexed { i, g -> for (s in g.distinct()) ticks(plot, fig[s.a], fig[s.b], i + 1) }
    for (f in facts) if (f is LengthIs) out += onSide(short(f.len), fig[f.x.a], fig[f.x.b], mid, key = "len" + f.x.key)
    return out }
