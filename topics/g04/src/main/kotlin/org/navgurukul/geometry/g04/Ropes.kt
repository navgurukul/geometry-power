package org.navgurukul.geometry.g04

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Drag
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.latest
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * One or two tight ropes over the pond, moving from ten to ten, and the 36 lamps they keep apart. Ends go round: 0 is one end of the first rope and 2 its other end,
 * 1 and 3 are the ends of the second. Corner i lies between end i and the next. No rope can pass another. A lamp knows whose side it is on, and hops when that changes.
 */
@Stable
internal class Ropes(scope: CoroutineScope, private val still: Boolean, a: Int, b: Int? = null) {
    val one = Taut(a.toDouble(), scope, still); val up = Taut((b ?: (a + 90)).toDouble(), scope, still); val down = Taut(up.goal + 180, scope, still)
    var two by mutableStateOf(b != null); var cut by mutableStateOf(false)
    /** How many notches ropes have been pulled through by hand. */
    var notches by mutableIntStateOf(0)
    /** True while a finger has an end. What changes the page waits until it lets go. */
    var held by mutableStateOf(false)
    /** For each lamp: how far through its hop it is, and who had it before. */
    val hop = FloatArray(36) { 1f }; val was = IntArray(36)
    var stir: () -> Unit = {}; var feel: (List<Int>) -> Unit = {}
    private val g1 get() = one.goal.roundToInt(); private val g2 get() = up.goal.roundToInt(); private val g3 get() = down.goal.roundToInt()
    val ends get() = if (two) listOf(0, 1, 2, 3) else listOf(0, 2)
    fun goal(end: Int): Int = when (end) { 0 -> g1; 1 -> g2; 2 -> g1 + 180; else -> g3 }
    fun at(end: Int): Double = when (end) { 0 -> one.at; 1 -> up.at; 2 -> one.at + 180; else -> down.at }
    /** The size of every corner, in order. */
    val sizes: List<Int> get() = if (!two) listOf(180, 180) else listOf(g2 - g1, g1 + 180 - g2, g3 - g1 - 180, g1 + 360 - g3)
    val meet get() = Meet(sizes, if (!two) listOf(0 to 1) else if (cut) listOf(0 to 2) else listOf(0 to 2, 1 to 3))
    /** Which corner lamp [k] floats in. */
    fun owner(k: Int): Int { val r = Math.floorMod(5 + 10 * k - g1, 360); return if (!two) (if (r < 180) 0 else 1) else if (r < g2 - g1) 0 else if (r < 180) 1 else if (r < g3 - g1) 2 else 3 }
    fun corner(dir: Double): Int { val r = norm(dir - one.at); return if (!two) (if (r < 180) 0 else 1) else if (r < up.at - one.at) 0 else if (r < 180) 1 else if (r < down.at - one.at) 2 else 3 }
    fun middle(c: Int): Double = if (!two) one.at + 90 + 180 * c else at(c) + (if (c == 3) one.at + 360 - down.at else at(c + 1) - at(c)) / 2
    /** What is drawn between end [c] and the next: its opening, in degrees. */
    fun open(c: Int): Double = if (!two) 180.0 else if (c == 3) one.at + 360 - down.at else at(c + 1) - at(c)

    private inline fun change(byHand: Boolean, move: () -> Unit) { val before = IntArray(36) { owner(it) }; move(); val jumped = (0 until 36).filter { owner(it) != before[it] }; if (jumped.isEmpty()) return
        for (k in jumped) { was[k] = before[k]; hop[k] = if (still) 1f else 0f }; if (byHand) { notches++; feel(jumped) }; stir() }
    /** Where [end] would stand if it were pulled towards direction [to]: it stops one lamp short of the next rope. */
    private fun stop(end: Int, to: Double): Int { val from = goal(end); val lamp = (from + step(from.toDouble(), to).let { (it / 10).roundToInt() * 10 })
        return when { !two -> lamp; end == 0 || end == 2 -> { val a = if (end == 0) lamp else lamp - 180; val lo = maxOf(g2 - 170, g3 - 350); val hi = minOf(g2 - 10, g3 - 190); a.coerceIn(lo, hi) + if (end == 0) 0 else 180 }
            end == 1 -> lamp.coerceIn(g1 + 10, g1 + 170); else -> lamp.coerceIn(g1 + 190, g1 + 350) } }
    fun canPull(end: Int, by: Int) = end in ends && stop(end, goal(end) + by.toDouble()) != goal(end)
    /** Sends [end] towards direction [to]. True when it moved. */
    fun pull(end: Int, to: Double, byHand: Boolean = true): Boolean { val from = goal(end); val go = stop(end, to); if (go == from) return false
        change(byHand) { when (end) { 0 -> one.to(go.toDouble()); 2 -> one.to(go - 180.0); 1 -> { up.to(go.toDouble()); if (!cut) down.to(go + 180.0) }; else -> { down.to(go.toDouble()); if (!cut) up.to(go - 180.0) } } }
        return true }
    /** Swings the ropes to stand so, by themselves. */
    fun lay(a: Int, b: Int, ms: Int = 1000, then: () -> Unit = {}) { val a0 = turnTo(one.goal, a.toDouble()); val b0 = a0 + Math.floorMod(b - a, 180); change(false) { one.walk(a0, ms); up.walk(b0, ms); down.walk(b0 + 180, ms, then) } }
    fun step(dt: Float) { for (k in 0 until 36) if (hop[k] < 1f) hop[k] = (hop[k] + dt / 0.42f).coerceAtMost(1f) }
}
@Composable internal fun rememberRopes(still: Boolean, a: Int, b: Int? = null, vararg key: Any?): Ropes { val s = rememberCoroutineScope(); return remember(*key) { Ropes(s, still, a, b) } }

/** The picture of a corner as the app should judge it: its two arms, and how many more lines run past. */
internal fun lookOf(m: Meet, turn: Double, c: List<Int>, arm: (Int) -> Double = { 1.0 }, room: Double = 0.0): Look { val from = c.first(); val to = (c.last() + 1) % m.n; val more = (0 until m.n).map { m.line(it) }.toSet() - m.line(from) - m.line(to)
    return Look.of(listOf(P.polar(arm(from), m.rays[from] + turn), P.O, P.polar(arm(to), m.rays[to] + turn)), room, others = more.size, closed = false) }
/** How the next figure should be turned, in degrees, for the corner [c] to sit as the app asks. */
internal fun Stage.turnFor(m: Meet, c: Int): Double { val ps = listOf(P.polar(1.0, m.rays[c].toDouble()), P.O, P.polar(1.0, m.rays[(c + 1) % m.n].toDouble())); val f = pose().posing(ps, rng, closed = false); return (f(P(1.0, 0.0)) - f(P.O)).dir }

/** Where everything on the pond is, in pixels. [below] is kept free under it for tiles. */
internal class Lay(val w: Float, val h: Float, val d: Float, val below: Float = 0f) { val u = fitU(w, h - below, 170f, d); val c = Offset(w / 2, (h - below) / 2)
    val rim get() = 134 * u; fun lampAt(k: Int) = c + ray(5 + 10 * k) * (120 * u); fun end(deg: Double) = c + ray(deg) * (148 * u)
    /** Tile [i] of [n], in a row at the foot. */
    fun tile(i: Int, n: Int): Rect { val tw = minOf(76 * d, (w - 16 * d) / n - 6 * d); val th = 50 * d; val gap = 7 * d; val left = w / 2 - (n * tw + (n - 1) * gap) / 2 + i * (tw + gap); return Rect(Offset(left, h - th - 2 * d), Size(tw, th)) } }

/** A number on a small card, with the mark of the corner it belongs to. */
internal fun DrawScope.tile(set: GeoSetter, r: Rect, text: String, l: Lamp?, on: Boolean, held: Boolean = false, alpha: Float = 1f) { val ro = CornerRadius(r.height * 0.28f); val d = r.height / 50f; val face = if (l != null) l.color else Hue.cream
    if (on) { drawRoundRect(Color(0x55000000).copy(alpha = 0.33f * alpha), r.topLeft + Offset(0f, (if (held) 7 else 3) * d), r.size, ro); drawRoundRect(face.copy(alpha = alpha), r.topLeft, r.size, ro); if (held) drawRoundRect(Color.White, r.topLeft, r.size, ro, style = Stroke(3 * d)) }
    else { drawRoundRect(Color(0x2212152F), r.topLeft, r.size, ro); drawRoundRect(face.copy(alpha = 0.75f * alpha), r.topLeft, r.size, ro, style = Stroke(2 * d)) }
    val ink = if (on) Hue.ink else face; val x = if (l != null) r.left + 15 * d else 0f; if (l != null) badge(l, Offset(x, r.center.y), 6 * d, if (on) Hue.ink.copy(alpha = 0.75f) else face)
    tag(set, text, Offset(if (l != null) r.center.x + 9 * d else r.center.x, r.center.y), 21f, ink, Color.Transparent, alpha) }

/**
 * The pond with its ropes: a finger pulls an end from the first pixel, or taps a corner. [near]: the least room between the post and a number. [light] says how brightly a corner's lamps burn, [say] what is written in it.
 * What a finger can do, a screen reader and a tap can do too: the ends are chosen by a tap and moved by the two buttons of [Turns].
 */
@Composable
internal fun BoxScope.PondView(w: Dp, h: Dp, s: Ropes, stage: Stage, t: State<Float>, below: Dp = 0.dp, pulls: List<Int> = s.ends, sel: Int = -1, onSel: (Int) -> Unit = {}, marked: Set<Int> = emptySet(), light: (Int) -> Float = { 1f }, dark: () -> Float = { 0f }, grow: () -> Float = { 1f }, says: (Int) -> String = { "" },
    onCorner: ((Int) -> Unit)? = null, onHand: (Drag) -> Unit = {}, lampOf: (Int) -> Lamp = { Lamp.entries[it] }, under: DrawScope.(Lay) -> Unit = {}, over: DrawScope.(Lay, GeoSetter) -> Unit = { _, _ -> }, mine: (Lay, Offset) -> Boolean = { _, _ -> false }, onMine: (at: Offset, up: Boolean, tapped: Boolean) -> Unit = { _, _, _ -> }, spoken: String = "", names: Boolean = true, near: Float = 52f) {
    val set = rememberGeo(); val dens = LocalDensity.current; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val lay = with(dens) { Lay(w.toPx(), h.toPx(), density, below.toPx()) }
    val hold = remember { intArrayOf(-1, 0) }; val trail = remember { ArrayList<Triple<Number, Number, Number>>() }; val chosen = latest(onSel); val corner = latest(onCorner); val hand = latest(onHand)
    s.feel = { jumped -> buzz(); for (k in jumped.take(2)) sounds.note(294.0 * (1 + (k % 9) / 9.0), 170, 0.16f) }
    Canvas(Modifier.fillMaxSize().testTag("pond").semantics { shows(s); contentDescription = spoken.ifEmpty { "A pond with " + (if (s.two) "two ropes over it. Corners: " else "one rope over it. Sides: ") + s.sizes.indices.joinToString(", ") { i -> says(i).ifEmpty { if (light(i) < 0.5f) "dark" else lampWord(s.sizes[i] / 10) } } } }.finger(
        onDown = { p -> trail.clear(); val e = pulls.minByOrNull { (lay.end(s.at(it)) - p).getDistance() }
            if (e != null && close(lay.end(s.at(e)), p, 38 * lay.d)) { hold[0] = e; s.held = true; chosen.f(e); true } else if (mine(lay, p)) { hold[0] = -2; onMine(p, false, false); true } else if (corner.f != null && close(p, lay.c, lay.rim)) { hold[0] = -1; true } else { hold[0] = -3; false } },
        onMove = { p, _ -> trail += Triple(trail.size * 16, p.x / lay.d, p.y / lay.d); if (hold[0] >= 0) s.pull(hold[0], dirOf(p - lay.c)) else if (hold[0] == -2) onMine(p, false, false) },
        onUp = { p, tapped -> s.held = false; if (hold[0] >= 0) { if (trail.size > 6) hand.f(stage.hand(trail).most) } else if (hold[0] == -2) onMine(p, true, tapped) else if (tapped) corner.f?.invoke(s.corner(dirOf(p - lay.c))); hold[0] = -3 })) {
        val now = t.value; val c = lay.c; val u = lay.u; val dk = dark(); val g = grow(); water(c, lay.rim, u, dk, now); under(lay)
        for (m in marked) { wedge(c, 104 * u, s.at(m), s.open(m), lampOf(m).color.copy(alpha = 0.30f)); arcLine(c, 104 * u, s.at(m), s.open(m), lampOf(m).color, 3 * u) }
        for (k in 0 until 36) { val o = s.owner(k); val hop = s.hop[k]; val l = if (hop < 0.5f) lampOf(s.was[k]) else lampOf(o); val v = light(if (hop < 0.5f) s.was[k] else o); lamp(l, lay.lampAt(k), u, v, hop, sin(now * 3.1f + k * 1.7f)) }
        if (s.two) { val r1 = c + ray(s.up.at) * (148 * u * g); val r2 = c + ray(s.down.at) * (148 * u * g); if (s.cut) { rope(c + ray(s.up.at) * (13 * u), r1, u); rope(c + ray(s.down.at) * (13 * u), r2, u) } else if (g > 0f) { rope(c, r1, u); rope(c, r2, u) } }
        rope(lay.end(s.one.at), lay.end(s.one.at + 180), u); post(c, u); if (s.two && s.cut) { knot(c + ray(s.up.at) * (13 * u), u); knot(c + ray(s.down.at) * (13 * u), u) }
        for (e in s.ends) { val p = if (e % 2 == 1) c + ray(s.at(e)) * (148 * u * g) else lay.end(s.at(e)); if (e % 2 == 1 && g < 0.9f) continue; if (e in pulls) grip(p, u, e == sel) else { drawCircle(Hue.wood, 7 * u, p); drawCircle(Hue.woodLight, 4.4f * u, p) } }
        for (i in s.sizes.indices) { val x = says(i); if (x.isNotEmpty() && (i % 2 == 0 && !s.two || g > 0.9f || !s.two)) { val look = s.middle(i); tag(set, x, c + ray(look) * clear(look, s.open(i), set.box(x, 21f, density), 3.5f * u, near * u, 94 * u, 13 * u), 21f) } }
        over(lay, set) }
    if (names) Here { for (e in pulls) QuietSpot("Rope end ${e + 1}" + if (e == sel) ", chosen" else "", lay.end(s.goal(e).toDouble())) { onSel(e) }
        if (onCorner != null) for (i in s.sizes.indices) QuietSpot("Corner ${i + 1}, " + says(i).ifEmpty { "dark" } + if (i in marked) ", marked" else "", lay.c + ray(s.goal(if (s.two) i else 2 * i) + s.sizes[i] / 2.0) * ((if (s.sizes[i] < 40) 92 else 70) * lay.u), if (s.sizes[i] < 40) 32.dp else 48.dp) { onCorner(i) } } }

/** One notch either way, for the end that is chosen. The arrows say which way the end goes round: no corner grows with one arrow alone. */
@Composable internal fun androidx.compose.foundation.layout.FlowRowScope.Turns(s: Ropes, sel: Int, middle: @Composable () -> Unit) { Card("↻ 10°", says = "Pull 10° clockwise", on = s.canPull(sel, -10)) { s.pull(sel, s.goal(sel) - 10.0) }; middle(); Card("↺ 10°", says = "Pull 10° anticlockwise", on = s.canPull(sel, 10)) { s.pull(sel, s.goal(sel) + 10.0) } }
/** True for a hand that goes round and round with no question of its own: a good moment for a nudge. */
internal val Drag.lost get() = this == Drag.WANDERING || this == Drag.STUCK
