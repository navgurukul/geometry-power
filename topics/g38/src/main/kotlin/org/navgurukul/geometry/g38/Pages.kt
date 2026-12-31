package org.navgurukul.geometry.g38

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.atan2
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans

// A page of the Rule Book, laid on the moon or on the town, and one drawing that tries to break it.

/** One page being tried on one ground. The learner pulls the drawing about, or asks for another one. */
internal class Trying(val fact: Fact, val ground: Ground, val lean: Double = 0.0) {
    val moon = if (ground == Ground.MOON) OnMoon(fact) else null; val town = if (ground == Ground.MOON) null else InTown(fact)
    private var m by mutableStateOf(moon?.steps?.first() ?: Sketched(emptyList())); var t by mutableStateOf(town?.steps?.first() ?: Sketched(emptyList())); private set
    /** How many drawings have been tried; nothing is read out before the first. */ var tries by mutableIntStateOf(0); private set
    var aim by mutableStateOf(Aim.HOME)
    /** Fair places found so far, for the page about them. */ var fairMoon by mutableStateOf(listOf<V3>()); private set
    var fairTown by mutableStateOf(listOf<P>()); private set
    /** The page has been broken by some drawing. */ var broke by mutableStateOf(false); private set
    private var at = 0; private var from: Sketched<V3>? = null; private var goal: Sketched<V3>? = null; private var part by mutableFloatStateOf(1f); val moving get() = part < 1f
    val drawn: Sketched<V3> get() { val a = from; val b = goal; val k = part.let { it * it * (3 - 2 * it) }.toDouble(); if (part >= 1f || a == null || b == null) return m
        val d = Sketched(b.ps.mapIndexed { i, p -> val q = a.ps[i]; val s = q + (p - q) * k; if (s.len < 0.05) p else s.unit }, a.t + (b.t - a.t) * k); return if (fact == Fact.EQUAL || fact == Fact.SQUARES) moon!!.pull(d, 1, d.ps[1]) else d }
    val read: Read get() = if (moon != null) moon.read(drawn) else town!!.read(t)
    /** What the ends of the drawing are, for the learner's own finger. */
    fun moonTo(d: Sketched<V3>, settle: Boolean = false) { m = d; part = 1f; tries = maxOf(tries, 1); if (settle || fact != Fact.FAIR) judge() }
    fun townTo(d: Sketched<P>) { t = d; tries = maxOf(tries, 1); judge() }
    /** Looks at the drawing as it stands: is the page broken by it? */
    fun judge() { if (fact == Fact.FAIR) { if (moon != null) { val p = m.ps[2]; if (abs(Ball.gap(p, m.ps[0]) - Ball.gap(p, m.ps[1])) < 0.01 && fairMoon.none { Ball.gap(it, p) < 9 }) fairMoon = fairMoon + p } else if (InTown.even(t) && fairTown.none { it.near(t.ps[2]) }) fairTown = fairTown + t.ps[2] }
        if (broken(fact, ground, if (moon != null) moon.read(m) else town!!.read(t), fairTown)) broke = true }
    /** The next ready drawing. */
    fun next(still: Boolean) { tries++; val n = (moon?.steps?.size ?: town!!.steps.size); at = if (at < n - 1) at + 1 else 1; if (moon != null) { aim = Aim.HOME; from = m; goal = moon.steps[at]; m = moon.steps[at]; part = if (still) 1f else 0f; if (still) judge() } else { t = town!!.steps[at]; judge() } }
    fun frame(dt: Float) { if (part < 1f) { part = (part + dt / 0.7f).coerceAtMost(1f); if (part >= 1f) judge() } }
    /** The last ready drawing, the one that breaks the page if anything does. */
    fun last() { if (moon != null) { m = moon.steps.last(); part = 1f } else { t = town!!.steps.last(); if (fact == Fact.FAIR) fairTown = town.steps.map { it.ps[2] } }; if (fact == Fact.FAIR && moon != null) fairMoon = moon.steps.map { it.ps[2] }.filter { abs(it.x) < 1e-6 }; tries++; judge() }
}

/** The drawing, on its ground, for a finger. */
@Composable internal fun BoxWithConstraintsScope.Ground(tr: Trying, still: Boolean, orb: Orb, live: Boolean = true, most: Int = 128) { val set = rememberGeo(); val buzz = rememberBuzz(); var grab by remember(tr) { mutableIntStateOf(-1) }; var turn by remember { mutableStateOf(0.0) }; rememberFrames(tr.moving) { tr.frame(it) }
    val told = if (tr.tries == 0) "Nothing has been pulled yet." else tr.read.let { "${it.left}, ${it.right}." }
    if (tr.moon != null) { val b = tr.moon; Globe(orb, "ground", "A drawing on the moon: ${tr.fact.page}. $told", most, step = tr, onDown = { o -> grab = if (live) b.free.filter { orb.near(tr.drawn.ps[it]) > -0.05 }.minByOrNull { (orb.at(tr.drawn.ps[it]) - o).getDistance() }?.takeIf { (orb.at(tr.drawn.ps[it]) - o).getDistance() < orb.r * 0.42f } ?: -1 else -1; turn = way(o, orb.c); live },
            onMove = { o, by -> val d = tr.drawn; val dial = b.dial; if (dial != null) { val now = way(o, orb.c); val u = o - orb.c; val l = u.getDistance().coerceAtLeast(1f); val more = when (tr.fact) { Fact.NEVER -> Ball.metres(by.y / orb.r / RAD); Fact.CROSS -> ((now - turn + 540) % 360 - 180); else -> (u.x * by.x + u.y * by.y) / l / orb.r * 75.0 }; turn = now; tr.moonTo(Sketched(d.ps, (d.t + more).coerceIn(dial.start, dial.endInclusive))) }
                else if (grab >= 0) { val was = tr.broke; tr.moonTo(b.pull(d, grab, orb.under(o))); if (tr.broke && !was) buzz() } else tr.aim = tr.aim.rolled(by.x, by.y, orb.r) }, onUp = { _, _ -> if (grab >= 0) tr.moonTo(tr.drawn, settle = true) }) { o -> o.aim = tr.aim; moonPage(o, tr.fact, tr.drawn, set, live, tr.fairMoon) } }
    else { val b = tr.town!!; Streets("ground", "A drawing in the town: ${tr.fact.page}. $told", 4.4, tr.lean, step = tr, onDown = { p -> grab = if (live) b.free.minByOrNull { tr.t.ps[it] far p }?.takeIf { (tr.t.ps[it] far p) < 1.4 } ?: -1 else -1; turn = p.dir; live },
            onMove = { p, by -> val d = tr.t; val dial = b.dial; if (dial != null) { val more = when (tr.fact) { Fact.NEVER -> by.y; Fact.CROSS -> ((p.dir - turn + 540) % 360 - 180); else -> (p dot by) / p.len.coerceAtLeast(0.3) * 0.7 }; turn = p.dir; tr.townTo(Sketched(d.ps, (d.t + more).coerceIn(dial.start, dial.endInclusive))) } else if (grab >= 0) { val was = tr.broke; val n = b.pull(d, grab, p); if (n.ps != d.ps) { tr.townTo(n); if (tr.broke && !was) buzz() } } }) { plot -> townPage(plot, tr.lean, tr.fact, tr.t, set, live, tr.fairTown) } } }
private fun way(o: Offset, c: Offset) = atan2((c.y - o.y).toDouble(), (o.x - c.x).toDouble()) / RAD

private fun Fact.names() = when (this) { Fact.SQUARES -> "CAB"; Fact.TOTAL, Fact.DETOUR, Fact.EQUAL -> "ABC"; Fact.ONE -> "AB"; Fact.FAIR -> "ABM"; else -> "" }
private fun DrawScope.bead(o: Offset, free: Boolean, color: Color = PAINT) { if (free) { drawCircle(INK.copy(alpha = 0.3f), 13.5.dp.toPx(), o); drawCircle(CREAM, 12.dp.toPx(), o); drawCircle(color, 8.5.dp.toPx(), o) } else { drawCircle(CREAM, 7.dp.toPx(), o); drawCircle(INK, 5.dp.toPx(), o) } }

internal fun DrawScope.moonPage(o: Orb, f: Fact, d: Sketched<V3>, set: GeoSetter, live: Boolean, fair: List<V3> = emptyList()) = with(o) { ball(); val ps = d.ps; val free = if (live) OnMoon(f).free else emptySet()
    fun edge(a: V3, b: V3, k: Color = PAINT, dashed: Boolean = false) = between(a, b, k, 4.5f, wet = !dashed, dashed = dashed)
    fun mark(v: V3, a: V3, b: V3, k: Color = INK) { val x = Ball.ahead(v, a); val y = Ball.ahead(v, b); if (x != null && y != null) bend(v, x, y, k, minOf(11.0, Ball.gap(v, a) * 0.4, Ball.gap(v, b) * 0.4)) }
    fun tag(i: Int) { val p = ps[i]; val mid = ps.reduce(V3::plus); val u = Offset(((p - mid * (1.0 / ps.size)) dot aim.right).toFloat(), -((p - mid * (1.0 / ps.size)) dot aim.up).toFloat()).let { if (it.getDistance() < 0.05f) Offset(0f, -1f) else it / it.getDistance() }; if (near(p) > -0.05) plate(set, "${f.names()[i]}", at(p) + u * (if (i in free) 26 else 20).dp.toPx(), 15f) }
    when (f) {
        Fact.TOTAL -> { fill(ps, PAINT.copy(alpha = 0.2f)); for (i in 0..2) { mark(ps[i], ps[(i + 1) % 3], ps[(i + 2) % 3]); edge(ps[i], ps[(i + 1) % 3]) } }
        Fact.NEVER -> { val up = V3.Y; row(up, 0.0, Color.White.copy(alpha = 0.85f), 3.5f); ps.forEachIndexed { i, p -> val k = if (i == 0) PAINT else PAINT2; for (s in listOf(-1.0, 1.0)) if ((i == 0) == (s < 0)) bend(p, up, (up cross p) * s, INK, 8.0, 2f, fill = false); road(p, up, Ball.deg(d.t), k, 5f, wet = true) }; ps.forEachIndexed { i, p -> val q = Ball.on(p, up, Ball.deg(d.t)); val h = up * cosd(Ball.deg(d.t)) - p * sind(Ball.deg(d.t)); if (near(q) > 0.15) rover(q, h, if (i == 0) PAINT else PAINT2, 0.62f) else drawCircle(if (i == 0) PAINT else PAINT2, 7.dp.toPx(), at(q)) } }
        Fact.DETOUR -> { edge(ps[0], ps[1], INK); edge(ps[0], ps[2]); edge(ps[2], ps[1]) }
        Fact.EQUAL -> { fill(ps, PAINT.copy(alpha = 0.18f)); mark(ps[1], ps[0], ps[2]); mark(ps[2], ps[0], ps[1]); edge(ps[1], ps[2], INK); edge(ps[0], ps[1]); edge(ps[0], ps[2]) }
        Fact.CROSS -> { val x = ps[0]; val u = Aim.HOME.to(x).heading(15.0); val v = Aim.HOME.to(x).heading(15.0 + d.t); bend(x, u, v, PAINT, 20.0); bend(x, -u, -v, PAINT, 20.0); road(x, u, 360.0, INK, 4f); road(x, v, 360.0, INK, 4f) }
        Fact.SQUARES -> { fill(ps, PAINT.copy(alpha = 0.18f)); mark(ps[0], ps[1], ps[2]); edge(ps[1], ps[2], INK); edge(ps[0], ps[1]); edge(ps[0], ps[2]) }
        Fact.ONE -> if (Ball.gap(ps[0], ps[1]) > 179.9) { val a = ps[0]; for (k in 0..5) road(a, Aim.HOME.to(a).heading(k * 60.0 + 10), 180.0, if (k % 2 == 0) PAINT else PAINT2, 3.5f) } else edge(ps[0], ps[1])
        Fact.FAIR -> { if (fair.size >= 3) row(V3.X, 0.0, PAINT2, 3.5f); if (d.t >= 0) { edge(ps[0], ps[2], PAINT, true); edge(ps[1], ps[2], PAINT, true) }; for (p in fair) if (near(p) > 0) { drawCircle(CREAM, 7.dp.toPx(), at(p)); drawCircle(PAINT2, 5.dp.toPx(), at(p)) } }
        Fact.SIZE -> { val h = OnMoon.even(d.t); fill(h, PAINT.copy(alpha = 0.2f)); for (i in 0..2) { mark(h[i], h[(i + 1) % 3], h[(i + 2) % 3]); edge(h[i], h[(i + 1) % 3]) }; if (live) for (p in h) bead(at(p), true) } }
    if (f != Fact.NEVER && f != Fact.CROSS) for (i in ps.indices) { if (near(ps[i]) > -0.05) bead(at(ps[i]), i in free); tag(i) } }

internal fun DrawScope.townPage(plot: Plot, lean: Double, f: Fact, d: Sketched<P>, set: GeoSetter, live: Boolean, fair: List<P> = emptyList()) { fun to(p: P) = P.polar(p.len, p.dir + lean);
    val ps = d.ps; val qs = ps.map(::to); val free = if (live) InTown(f).free else emptySet(); val mid = if (qs.isEmpty()) P.O else qs.reduce(P::plus) / qs.size.toDouble()
    fun line(a: P, b: P, k: Color = PAINT, w: Float = 4.5f) { side(plot, a, b, Color.White.copy(alpha = 0.85f), (w + 3).dp); side(plot, a, b, k, w.dp) }
    fun tri(t: List<P>) { drawPath(Pens.path().apply { t.forEachIndexed { i, p -> val o = plot.at(p); if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }; close() }, PAINT.copy(alpha = 0.22f)) }
    fun sized(v: P, a: P, b: P) { val g = angle(a, v, b); val u = ((a - v).unit + (b - v).unit).unit; plate(set, "${num(g, 0)}°", plot.at(v) + Offset(u.x.toFloat(), -u.y.toFloat()) * 36.dp.toPx(), 14f) }
    when (f) {
        Fact.TOTAL -> { tri(qs); for (i in 0..2) corner(plot, qs[(i + 1) % 3], qs[i], qs[(i + 2) % 3], INK); for (i in 0..2) line(qs[i], qs[(i + 1) % 3]) }
        Fact.NEVER -> { line(to(P(-9, -3)), to(P(9, -3)), Color(0xFF8A7F6C)); for ((i, p) in ps.withIndex()) { val e = P(p.x, p.y + d.t); line(to(p), to(e), if (i == 0) PAINT else PAINT2); person(plot.at(to(e)), if (i == 0) PAINT else PAINT2) } }
        Fact.DETOUR -> { walk(plot, Town.way(ps[0], ps[1], 1), INK, 4.5f, ::to); walk(plot, Town.way(ps[0], ps[2], 0), PAINT, 4.5f, ::to); walk(plot, Town.way(ps[2], ps[1], 0), PAINT, 4.5f, ::to) }
        Fact.EQUAL -> { tri(qs); corner(plot, qs[0], qs[1], qs[2], INK); corner(plot, qs[0], qs[2], qs[1], INK); line(qs[1], qs[2], INK); line(qs[0], qs[1]); line(qs[0], qs[2]); for (i in 1..2) walk(plot, Town.way(ps[0], ps[i], 2), CLOTH.copy(alpha = 0.75f), 2.5f, ::to) }
        Fact.CROSS -> { val o = qs[0]; val u = P.polar(9.0, 15.0); val v = P.polar(9.0, 15.0 + d.t); val at = plot.at(o); val wide = (40 + 0.9 * (50 - d.t).coerceIn(0.0, 30.0)).dp; val big = wide.toPx(); for (s in listOf(0f, 180f)) { drawArc(Color.White, -(15 + d.t).toFloat() + s, d.t.toFloat(), true, at - Offset(big, big), Size(big * 2, big * 2)); drawArc(PAINT.copy(alpha = 0.55f), -(15 + d.t).toFloat() + s, d.t.toFloat(), true, at - Offset(big, big), Size(big * 2, big * 2)) }; corner(plot, o + u, o, o + v, PAINT, fill = false, square = false, size = wide); corner(plot, o - u, o, o - v, PAINT, fill = false, square = false, size = wide); line(o - u, o + u, INK, 4f); line(o - v, o + v, INK, 4f) }
        Fact.SQUARES -> { tri(qs); corner(plot, qs[1], qs[0], qs[2], INK); walk(plot, Town.way(ps[1], ps[2], 0), INK, 4.5f, ::to); walk(plot, listOf(ps[0], ps[1]), PAINT, 4.5f, ::to); walk(plot, listOf(ps[0], ps[2]), PAINT, 4.5f, ::to) }
        Fact.ONE -> { val n = Town.ways(ps[0], ps[1]); for (i in 0 until minOf(n, 5)) walk(plot, Town.way(ps[0], ps[1], i), listOf(PAINT, PAINT2, CLOTH, MINE, INK)[i], 4f, ::to) }
        Fact.FAIR -> { if (fair.size >= 3 && !InTown.inRow(fair)) for (x in -9..9) for (y in -9..9) { val p = P(x, y); if (Town.far(p, ps[0]) == Town.far(p, ps[1])) chalk(plot.at(to(p)), CLOTH.copy(alpha = 0.45f), 0.6f) }; for (p in fair) chalk(plot.at(to(p)), CLOTH, 0.85f); walk(plot, Town.way(ps[2], ps[0], 0), PAINT.copy(alpha = 0.7f), 3f, ::to); walk(plot, Town.way(ps[2], ps[1], 0), PAINT2.copy(alpha = 0.8f), 3f, ::to) }
        Fact.SIZE -> { val t = ps.map { to(it * d.t) }; tri(t); for (i in 0..2) corner(plot, t[(i + 1) % 3], t[i], t[(i + 2) % 3], INK); for (i in 0..2) line(t[i], t[(i + 1) % 3]); if (live) for (p in t) bead(plot.at(p), true) } }
    if (f != Fact.NEVER && f != Fact.CROSS && f != Fact.SIZE) for (i in ps.indices) { bead(plot.at(qs[i]), i in free); val u = (qs[i] - mid).let { if (it.len < 0.2) P(0, 1) else it.unit }; plate(set, "${f.names()[i]}", plot.at(qs[i]) + Offset(u.x.toFloat(), -u.y.toFloat()) * (if (i in free) 25 else 19).dp.toPx(), 15f) } }

/** A page out of the Rule Book. [torn] from 0 to 1: it rips across. */
@Composable internal fun Page(fact: Fact, torn: Float, modifier: Modifier = Modifier, on: Boolean = false) = Box(modifier.fillMaxWidth().padding(horizontal = 14.dp).heightIn(min = 52.dp).drawBehind { leaf(torn, on) }.padding(start = 30.dp, end = 14.dp, top = 10.dp, bottom = 10.dp).semantics(mergeDescendants = true) { contentDescription = "Page: ${fact.page}${if (torn > 0.5f) ", torn" else ""}" }, Alignment.Center) { Geo(fact.page, style = sans(17.sp, Color(0xFF33261A), FontWeight.SemiBold, TextAlign.Center).copy(lineBreak = LineBreak.Heading)) }
private val PAPER = Color(0xFFFFFCF0)
private fun DrawScope.leaf(torn: Float, on: Boolean) { val w = size.width; val h = size.height; val cut = w * 0.56f; val z = 7.dp.toPx(); val teeth = 6
    fun half(left: Boolean) = Pens.path().apply { val x = if (left) 0f else w; moveTo(x, 0f); for (i in 0..teeth) lineTo(cut + (if (i % 2 == 0) -z else z) - (i - teeth / 2f) * 3.dp.toPx(), h * i / teeth); lineTo(x, h); close() }
    fun lines(from: Float, to: Float) { for (y in listOf(0.3f, 0.6f, 0.9f)) drawLine(Color(0x1A3A6FB0), Offset(from, h * y), Offset(to, h * y), 1.dp.toPx()) }
    for (left in listOf(true, false)) rotate((if (left) -1.4f else 2.2f) * torn, Offset(if (left) 0f else w, h)) { val p = half(left); drawPath(p, Color(0x30000000).copy(alpha = 0.16f)); drawPath(p, if (on) Color(0xFFFFE6A8) else PAPER); }
    if (torn < 0.05f) { lines(0f, w); drawLine(Color(0x66E0567A), Offset(20.dp.toPx(), 0f), Offset(20.dp.toPx(), h), 1.5.dp.toPx()); for (y in listOf(0.25f, 0.75f)) drawCircle(Color(0x40000000), 3.5.dp.toPx(), Offset(10.dp.toPx(), h * y)) } }

/** A window on the ground a page is being tried on. */
@Composable internal fun Window(modifier: Modifier, content: @Composable BoxWithConstraintsScope.() -> Unit) = BoxWithConstraints(modifier.clip(RoundedCornerShape(20.dp)).drawBehind { drawRect(Airs.night.ground); stars(12, 30) }, content = content)
