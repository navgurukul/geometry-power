package org.navgurukul.geometry.g17

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.arc
import org.navgurukul.geometry.kit.geo.inCorner
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.ray
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.ring
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// The frame that gives where it is loose: used at the fair and wherever someone has to feel which parts hold.

/** A frame lying on its cloth. Pull a corner and it gives as far as its tight parts let it; let go and it springs home the way it came. */
@Stable internal class Rig(val t: Tri, val home: List<P>, private val still: Boolean, tight: Set<Part> = emptySet(), val letters: String = "ABC") {
    var tight by mutableStateOf(tight); private set
    var ps by mutableStateOf(home); private set
    var road by mutableStateOf<Road?>(null); private set
    var held by mutableStateOf<Int?>(null); private set
    /** Something ran to its end. */ var stop by mutableStateOf(false); private set
    /** Pulls that went somewhere since the clamps were last changed. */ var pulls by mutableIntStateOf(0); private set
    /** The road the last such pull ran on, and which corner. */ var last by mutableStateOf<Pair<Int, Road>?>(null); private set
    var moved by mutableDoubleStateOf(0.0); private set
    var shaking by mutableStateOf<Int?>(null); private set
    /** The frame at the farthest point of the last pull. */ var far = home; private set
    private val back = ArrayList<List<P>>(); private var at = 0f; private var wait = 0f; private var clock = 0f; private var aim = P.O; private var went = 0.0
    val stiff get() = stiff(tight)
    /** Numbers that wrote themselves: nobody tightened them, yet they are settled. */
    val told get() = if (stiff && pulls > 0) Part.entries.filter { it !in tight } else emptyList()
    fun name(p: Part) = p.say(letters).let { if (p.pole) it.toList().sorted().joinToString("") else it }
    /** "AB, BC and ∠A". */ fun list(s: Collection<Part>) = listed(s.sorted().filter { it.pole }.map(::name).sorted() + s.sorted().filter { !it.pole }.map(::name))
    fun around() = Span(home.middle - P(5.4, 5.4), home.middle + P(5.4, 5.4))
    fun size(p: Part) = if (p in tight || p in told) t.show(p) else null
    fun clamp(p: Part) = set(if (p in tight) tight - p else tight + p)
    fun set(s: Set<Part>) { if (s == tight) return; tight = s; pulls = 0; last = null; rest() }
    fun rest() { ps = home; back.clear(); held = null; shaking = null; road = null; stop = false }
    fun grab(v: Int) { shaking = null; if (back.isEmpty()) { back += ps; went = 0.0 } else while (back.size > at.toInt() + 1 && back.size > 1) back.removeAt(back.lastIndex); at = back.size - 1f; held = v; went = 0.0 }
    /** Returns true when the frame has just run into its end stop. */
    fun pull(to: P, room: Span): Boolean { val v = held ?: return false; val q = Frame.pull(ps, tight, v, to, room); road = q.road; val hit = q.stop && !stop; stop = q.stop; if ((q.ps[v] far back.last()[v]) > 0.05) { back += q.ps; at = back.size - 1f }; ps = q.ps; if ((ps[v] far home[v]) > went) { went = ps[v] far home[v]; far = ps }; moved = went; return hit }
    /** Returns true when the pull was long enough to feel something. */
    fun letGo(): Boolean { val v = held ?: return false; held = null; stop = false; wait = if (still) 1.1f else 0.12f; at = back.size - 1f; val far = went > 0.55; if (far) { pulls++; last = v to (road ?: Road.Free) }; if (!far) rest(); return far }
    /** Shakes the corner that can move the most, for anyone who would rather not drag. */
    fun shake(room: Span) { rest(); val v = Frame.loosest(tight); fun far(d: Double) = Frame.pull(home, tight, v, home[v] + P.polar(2.2, d), room).ps.let { q -> if (stiff) q[v] far home[v] else (0..2).sumOf { (q[it] far home[it]) } }
        aim = P.polar(2.2, (0 until 12).map { it * 30.0 + 11 }.maxBy(::far)); grab(v); shaking = v; clock = 0f
        if (still) { pull(home[v] + aim, room); shaking = null; went = maxOf(went, 1.0); letGo() } }
    fun step(dt: Float, room: Span) { val v = shaking
        if (v != null) { clock += dt; val k = clock / 1.1; pull(home[v] + aim * sin(2 * PI * k), room); if (k >= 1) { shaking = null; went = maxOf(went, 1.0); letGo() }; return }
        if (held != null || back.isEmpty()) return; if (wait > 0) { wait -= dt; return }; if (still) { rest(); return }
        at -= maxOf(1f, back.size * dt / 0.28f); if (at <= 0) { ps = home; back.clear(); road = null } else ps = back[at.toInt()] }
}

/** The plane in the scene, with room round [ps] for corners to be pulled about. */
@Composable internal fun rememberPlot(size: Size, ps: List<P>, reach: Double): Plot = remember(size, ps, reach) { val s = Span.of(ps); val c = s.c; Plot.fit(Span(P(minOf(c.x - reach, s.lo.x - 1), minOf(c.y - reach * 0.8, s.lo.y - 1)), P(maxOf(c.x + reach, s.hi.x + 1), maxOf(c.y + reach * 0.8, s.hi.y + 1.8))), size, 4f) }
private val Span.c get() = (lo + hi) / 2.0
/** Everything one can see, a finger's width in from the edge. */
@Composable internal fun rememberRoom(plot: Plot, size: Size, by: Int = 26): Span { val px = with(LocalDensity.current) { by.dp.toPx() }; return remember(plot, size) { plot.seen(Rect(px, px * 1.5f, size.width - px, size.height - px)) } }
@Composable internal fun rememberCloth(plot: Plot, ps: List<P>, one: Color = Hue.rose, two: Color = Color(0xFFFFF1DC)): Cloth { val gap = with(LocalDensity.current) { 9.dp.toPx() }; return remember(plot, ps, one) { Cloth(ps.map(plot::at), gap, one, two) } }

/** Chalk on the ground: where a corner can still go. */
internal fun DrawScope.road(plot: Plot, r: Road?, v: P?, chalk: Color = Hue.chalk) { val edge = Color(0x59512A08)
    for ((c, w) in listOf(edge to 7.dp, chalk to 3.5.dp)) when (r) { null, Road.Free, Road.Stiff -> Unit
        is Road.Ring -> ring(plot, Circle(r.c, r.r), c, w)
        is Road.Ray -> ray(plot, r.from, r.from + r.dir, c, w)
        is Road.Arc -> { val from = (r.a - r.on.c).dir; var by = norm((r.b - r.on.c).dir - from); val mine = v?.let { norm((it - r.on.c).dir - from) } ?: 0.0; if (mine > by) by -= 360; arc(plot, r.on, from, by, c, w) }
        is Road.Swell -> v?.let { side(plot, r.from, r.from + (it - r.from) * 4.0, c, w) } } }

/**
 * The size of corner [i] of [ps]. In a small or thin triangle a number pushed along the middle of its corner ends up beside another corner and seems to belong there. So it is written smaller when room is short,
 * and outside, next to its own letter in [outer], when even that would stand nearer to another corner.
 */
internal fun DrawScope.cornerTag(plot: Plot, ps: List<P>, i: Int, text: String, color: Color, outer: Color, size: Float, key: String): Tag = cornerIn(plot, ps, i, text, color, size, key) ?: near(text, ps[i], (ps[i] - centroid(ps)).dir, outer, 14f, key)
/** The same, or null when it does not fit inside: for a triangle with neighbours, where "outside" is another triangle. */
internal fun DrawScope.cornerIn(plot: Plot, ps: List<P>, i: Int, text: String, color: Color, size: Float, key: String): Tag? { val v = plot.at(ps[i]); val a = plot.at(ps[(i + 1) % 3]); val b = plot.at(ps[(i + 2) % 3])
    val la = (a - v).getDistance(); val lb = (b - v).getDistance(); val lc = (a - b).getDistance(); val round = abs((a.x - v.x) * (b.y - v.y) - (a.y - v.y) * (b.x - v.x)) / (la + lb + lc).coerceAtLeast(1f)
    val s = min(size, round / (density * fontScale) * 0.5f).coerceAtLeast(12f); val em = s * fontScale * density; val w = em * (0.58f * (text.length - 1) + 0.4f); val h = em * 1.2f
    val ua = (a - v) / la.coerceAtLeast(1f); val ub = (b - v) / lb.coerceAtLeast(1f); val u = (ua + ub).let { it / it.getDistance().coerceAtLeast(1e-3f) }; var t = h * 0.5f + 5 * density
    for (e in listOf(ua, ub)) t = max(t, (5 * density + (w * abs(e.y) + h * abs(e.x)) / 2) / abs(u.x * e.y - u.y * e.x).coerceAtLeast(0.02f))
    val c = v + u * t; return if (t < 0.9f * min((c - a).getDistance(), (c - b).getDistance())) inCorner(text, ps[(i + 1) % 3], ps[i], ps[(i + 2) % 3], false, color, s, key) else null }

/** Letters, and the numbers that are known, on a frame. */
internal fun DrawScope.frameTags(plot: Plot, ps: List<P>, letters: String, ink: Color, size: (Part) -> String?, told: Collection<Part> = emptyList(), odd: Collection<Part> = emptyList()): List<Tag> { val m = centroid(ps); val out = ArrayList<Tag>(9)
    for (i in 0..2) out += name("${letters[i]}", ps[i], ink, 20f, "n$i")
    for (p in Part.entries) { val s = size(p) ?: continue; val u = ps[(p.i + 1) % 3]; val w = ps[(p.i + 2) % 3]; val c = if (p in odd) ODD else if (p in told) Hue.roseDark else ink; out += if (p.pole) onSide(s, u, w, m, c, 19f, "s${p.i}") else cornerTag(plot, ps, p.i, s, c, c, 16f, "c${p.i}") }
    return out }

/** The fairground scene with a [rig] in it. [after] draws what else belongs to this step, between the cloth and the frame. */
@Composable internal fun BoxScope.RigScene(size: Size, rig: Rig, plot: Plot, beat: String, live: Boolean, cloth: Boolean = true, ink: Color = Hue.fair.ink, paper: Color = Color(0xFFFFF1DC), shown: () -> Float = { 1f }, more: Any? = null, onPulled: (Int) -> Unit = {}, ground: @Composable () -> Unit = { FairGround() }, after: DrawScope.() -> Unit = {}) { val names = rememberNames(); val room = rememberRoom(plot, size); val awake = rememberAwake(); val buzz = rememberBuzz(); val sounds = LocalSounds.current; val under = rememberCloth(plot, rig.home); val near = with(LocalDensity.current) { 46.dp.toPx() }
    // One place hears of every pull, by finger, by shaking or without movement.
    val heard = remember(rig) { intArrayOf(rig.pulls) }
    rememberFrames(awake = awake) { dt -> rig.step(dt, room); val n = rig.pulls; val new = n > heard[0]; heard[0] = n; if (new) { sounds.thud(); onPulled(rig.last!!.first) } }
    ground()
    Canvas(Modifier.fillMaxSize().testTag("scene").wakes(awake).semantics { contentDescription = "A frame of three poles on its cloth. " + (if (rig.tight.isEmpty()) "Every part is loose." else "Tight: ${listed(rig.tight.sorted().map { "${rig.name(it)} ${rig.t.show(it)}" })}."); shows(Seen(beat, plot::at, rig, more)) }
        .fingerFor(beat, onDown = { o -> val v = (0..2).minBy { (plot.at(rig.ps[it]) - o).getDistance() }; val ok = live && (plot.at(rig.ps[v]) - o).getDistance() < near; if (ok) rig.grab(v); ok }, onMove = { o, _ -> if (rig.pull(plot.back(o), room)) { buzz(); sounds.pop() } }, onUp = { _, _ -> rig.letGo() })) {
        plot.ink.clear(); if (cloth) under.draw(this); road(plot, rig.road.takeIf { rig.held != null || rig.shaking != null || rig.ps !== rig.home }, rig.held?.let { rig.ps[it] } ?: rig.last?.let { rig.ps[it.first] }); after()
        val a = shown(); if (a > 0f) { frame(plot, rig.ps, rig.tight, alpha = a, grips = live); if (a > 0.95f) names(plot, names, frameTags(plot, rig.ps, rig.letters, ink, { p -> if (beat == "CALL" && p !in rig.tight) null else rig.size(p) }, rig.told), paper); if (rig.stop) rig.held?.let { stopMark(plot, rig.ps[it]) } } }
    if (live) for (v in 0..2) QuietSpot("Corner ${rig.letters[v]}", plot.at(rig.home[v])) { rig.shake(room) } }
/** A rubber stop: two short bars. */
/** A size that came back wrong. Dark enough to read on the pink cloth. */ private val ODD = Color(0xFF8F1A05)
internal fun DrawScope.stopMark(plot: Plot, p: P) { val c = plot.at(p); for (k in -1..1 step 2) drawLine(Hue.bad, c + Offset(k * 19.dp.toPx(), -9.dp.toPx()), c + Offset(k * 19.dp.toPx(), 9.dp.toPx()), 5.dp.toPx(), StrokeCap.Round) }

/** What the last pull showed, in words. */
internal fun Rig.felt(): String { val (v, r) = last ?: return ""; val c = letters[v]
    return when (r) { Road.Free -> "$c goes anywhere."; Road.Stiff -> "It is stiff: the whole frame comes along."
        is Road.Ring -> "$c can only go round a ring."; is Road.Ray -> "$c can only slide along one line."; is Road.Arc -> "$c keeps its corner, so it runs along an arc."; is Road.Swell -> "Its corners stay the same, but its size does not." } }

/** The six clamps: poles above, corners below. */
@Composable internal fun Clamps(rig: Rig, on: Boolean = true, open: (Part) -> Boolean = { true }, onTap: (Part) -> Unit) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { for (row in listOf(listOf(Part.AB, Part.BC, Part.CA), listOf(Part.A, Part.B, Part.C))) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { for (p in row) PartChip(p, p in rig.tight, rig.name(p), rig.size(p), Modifier.weight(1f), on && open(p)) { onTap(p) } } }

/** A small picture of three tight parts, with a tick when they bring the same frame back. */
@Composable internal fun Three(ps: List<P>, s: Set<Part>, home: Boolean?, side: Int = 44, says: String) { val u = remember(ps) { val b = Span.of(ps); val c = (b.lo + b.hi) / 2.0; val k = 1 / maxOf(b.hi.x - b.lo.x, b.hi.y - b.lo.y); ps.map { (it - c) * k } }
    Canvas(Modifier.size(side.dp).semantics { contentDescription = says }) { three(u, s, home) } }
private fun DrawScope.three(u: List<P>, s: Set<Part>, home: Boolean?) { val w = size.width; drawRoundRect(Color(0xF2FFFDF8), cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.16f)); fun at(p: P) = Offset(w * (0.5f + 0.68f * p.x.toFloat()), w * (0.5f - 0.68f * p.y.toFloat()))
    for (p in Part.entries) if (!p.pole && p in s) { val v = at(u[p.i]); val a = heading(at(u[(p.i + 1) % 3]) - v); var by = heading(at(u[(p.i + 2) % 3]) - v) - a; while (by > 180) by -= 360; while (by < -180) by += 360; val r = w * 0.2f; drawArc(Hue.brass, a, by, true, v - Offset(r, r), Size(2 * r, 2 * r)) }
    for (p in Part.entries) if (p.pole) { val a = at(u[(p.i + 1) % 3]); val b = at(u[(p.i + 2) % 3]); if (p in s) drawLine(Hue.steel, a, b, w * 0.09f, StrokeCap.Round) else drawLine(Color(0xFFB9A98F), a, b, w * 0.03f, StrokeCap.Round) }
    if (home != null) { val c = Offset(w * 0.83f, w * 0.83f); drawCircle(if (home) Hue.good else Hue.bad, w * 0.15f, c); val t = w * 0.045f; val r = w * 0.065f; if (home) { drawLine(Color.White, c + Offset(-r, 0f), c + Offset(-r * 0.2f, r * 0.8f), t, StrokeCap.Round); drawLine(Color.White, c + Offset(-r * 0.2f, r * 0.8f), c + Offset(r, -r * 0.8f), t, StrokeCap.Round) } else { drawLine(Color.White, c - Offset(r, r) * 0.8f, c + Offset(r, r) * 0.8f, t, StrokeCap.Round); drawLine(Color.White, c + Offset(r, -r) * 0.8f, c + Offset(-r, r) * 0.8f, t, StrokeCap.Round) } } }
