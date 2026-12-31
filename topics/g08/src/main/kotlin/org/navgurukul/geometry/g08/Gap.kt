package org.navgurukul.geometry.g08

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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.PI

// Breaking corners off and laying them in a gap: the touch this topic is about.

/** How far the paint of a corner, and a gap beside it, reach, in steps of the plane. */
internal const val NOTCH = 48.0
/** The two far corners as they fill the gap beside corner [at]: where each starts, and its size. The one before lies on the rule, the one after against the pane. */
internal fun filled(ps: List<P>, at: Int): List<Pair<Double, Double>> { val prev = (at + 2) % 3; val next = (at + 1) % 3; val base = (ps[at] - ps[prev]).dir; val a = ps.inside(prev); return listOf(base to a, base + a to ps.inside(next)) }
internal fun baseOf(ps: List<P>, at: Int) = (ps[at] - ps[(at + 2) % 3]).dir
/** The pane turned so that the rule through corner [at] leans by at most [most] degrees: where the cutter needs the lower half, a steep rule would leave a tiny pane. */
internal fun eased(ps: List<P>, at: Int, most: Double = 30.0): List<P> { val lean = norm(baseOf(ps, at) + 90) % 180 - 90; return if (abs(lean) <= most) ps else ps.map { spin(it, P.O, (if (lean > 0) most else -most) - lean) } }
/** The places a drawing of a pane on its rule has to show. */
internal fun roomOf(ps: List<P>, at: Int, past: Double = 104.0): List<P> { val d = baseOf(ps, at); val v = ps[at]; val w = (ps[(at + 1) % 3] - v).dir; val open = norm(w - d); return ps + (v + P.polar(past, d)) + (ps[(at + 2) % 3] - P.polar(14.0, d)) + (v + P.polar(24.0, d - 90)) + (v + P.polar(NOTCH + 12, d + open / 2)) }

/** A pane standing on the brass rule by the side that ends at corner [at]. The rule runs on past it, and the gap there is bare until something lies in it. */
internal fun DrawScope.bench(ps: List<P>, at: Int, v: View, u: Float, tints: List<Tint?> = Tint.ACB, gone: Set<Int> = emptySet(), gap: Boolean = true, past: Double = 104.0, grown: Float = 1f, r: Float = reach(ps) * v.u) { val d = P.polar(1.0, baseOf(ps, at)); val a = ps[(at + 2) % 3]; val c = ps[at]
    rule(v.at(a - d * 14.0), v.at(c + d * (past * grown)), u); val from = baseOf(ps, at); if (gap) bare(v.at(c), from, 180 - ps.inside(at), NOTCH.toFloat() * v.u, u, alpha = grown); pane(ps, v, u, corners = tints, r = r, gone = gone) }

internal enum class Lies { HOME, AIR, ON, SEAT }
/** A corner that can be broken off, carried by its true tip, laid down and turned round it. */
internal class Loose(val id: Int, val deg: Double, val tint: Tint, val label: String, val home: P, val homeDir: Double, val says: String, /** Lies on the bench, and is no part of the pane. */ val shelf: Boolean = false) { var at by mutableStateOf(home); var dir by mutableStateOf(homeDir); var goal = home; var goalDir = homeDir; var lies by mutableStateOf(Lies.HOME); var lift by mutableFloatStateOf(0f)
    val middle get() = at + P.polar(NOTCH * 0.6, dir + deg / 2) }

/**
 * A gap at [tip], from direction [from], [size] degrees wide, and the [pieces] that may go into it. A piece drops in when its straight edges meet what bounds the gap.
 * With [spill], one that is too wide may lie there too, and sticks out.
 */
internal class Gap(val tip: P, val from: Double, val size: Double, val pieces: List<Loose>, private val still: Boolean, private val spill: Boolean = false) {
    var heard: (String) -> Unit = {}; /** Something was asked of a piece, perhaps by a button outside the drawing. */ var stirred by mutableIntStateOf(0); private set; val on get() = pieces.firstOrNull { it.lies == Lies.ON }; val seated get() = pieces.filter { it.lies == Lies.SEAT }; val picked get() = pieces.firstOrNull { it.lies == Lies.AIR }
    /** Below 0 when too much lies in the gap. */
    val bare get() = size - seated.sumOf { it.deg }
    /** Where the first bare place starts, in the plane. */
    val bareFrom: Double get() { var at = 0.0; for (p in seated.sortedBy { norm(it.goalDir - from + 1) }) if (abs(norm(p.goalDir - from + 1) - 1 - at) < 2) at += p.deg; return from + at }
    private fun apart(a: Double, b: Double) = norm(a - b + 180) - 180
    fun seats(p: Loose): List<Double> { val taken = seated.filter { it !== p }.map { val s = norm(it.goalDir - from + 1) - 1; s to s + it.deg }.sortedBy { it.first }; val free = ArrayList<Pair<Double, Double>>(); var at = 0.0; for ((s, e) in taken) { if (s - at > 0.5) free += at to s; at = maxOf(at, e) }; if (size - at > 0.5) free += at to size
        return free.flatMap { (s, e) -> if (e - s >= p.deg - 0.6) listOf(s, e - p.deg).distinct() else if (spill) listOf(s, e - p.deg) else emptyList() }.map { from + it } }
    fun seat(p: Loose, within: Double): Boolean { val s = seats(p).minByOrNull { abs(apart(p.goalDir, it)) } ?: return false; if (abs(apart(p.goalDir, s)) > within) return false; p.goalDir -= apart(p.goalDir, s); p.lies = Lies.SEAT; heard("seat"); return true }
    fun lay(p: Loose) { stirred++; pieces.filter { it !== p && it.lies == Lies.ON }.forEach(::back); p.lies = Lies.ON; p.goal = tip; if (!seat(p, 8.0)) heard("lay") }
    fun lift(p: Loose) { stirred++; if (p.lies == Lies.HOME) heard("break"); p.lies = Lies.AIR }
    fun back(p: Loose) { stirred++; p.lies = Lies.HOME; p.goal = p.home; p.goalDir = p.homeDir + 360 * Math.round((p.dir - p.homeDir) / 360) }
    fun turn(p: Loose, by: Double, within: Double = 5.0) { stirred++; p.goalDir += by; seat(p, within) }
    /** Puts every piece in at once, one after the other. */
    fun fill() { var at = from; for (p in pieces) { p.lies = Lies.SEAT; p.goal = tip; p.goalDir = at; at += p.deg }; settle() }
    fun settle() = pieces.forEach { it.at = it.goal; it.dir = it.goalDir; it.lift = if (it.lies == Lies.AIR || it.lies == Lies.ON) 1f else 0f }
    fun step(dt: Float) { if (still) { settle(); return }; val k = 1 - exp(-dt * 17.0); val h = 1 - exp(-dt * 11.0); for (p in pieces) { if (!p.at.near(p.goal, 0.02)) p.at = p.at + (p.goal - p.at) * k else if (p.at != p.goal) p.at = p.goal; if (abs(p.goalDir - p.dir) > 0.03) p.dir += (p.goalDir - p.dir) * h else if (p.dir != p.goalDir) p.dir = p.goalDir
        val l = if (p.lies == Lies.AIR) 1f else if (p.lies == Lies.ON) 0.55f else 0f; if (abs(l - p.lift) > 0.01f) p.lift += (l - p.lift) * h.toFloat() else if (p.lift != l) p.lift = l } }
}

/** The pieces that are off the pane, those in the gap first. */
internal fun DrawScope.pieces(g: Gap, v: View, u: Float, set: GeoSetter, r: Double = NOTCH) { val late = ArrayList<Loose>()
    fun told(p: Loose) { val t = v.at(p.at)
        if (p.label.isNotEmpty()) stamp(set, p.label, t + ray(p.dir + p.deg / 2) * seat(p.deg, 15 * u, (r * v.u * 0.60).toFloat(), (r * v.u * 1.25).toFloat()), u, size = 15f)
        tip(t, u) }
    for (p in g.pieces.sortedBy { it.lies.ordinal.let { o -> if (o == Lies.SEAT.ordinal) -1 else o } }) { if (p.lies == Lies.HOME && !p.shelf && p.at.near(p.home, 0.5)) continue; val t = v.at(p.at); glass(RIMS[p.id].shard(t, p.dir, p.deg, (r * v.u).toFloat()), p.tint, u, lift = p.lift * 13)
        if (p.lies == Lies.SEAT) late += p else told(p) }; late.forEach(::told) }

/**
 * The bench a [Gap] is worked on. Pull a corner: after 12dp it snaps off and rides above the finger. Near the gap it clicks to the tip; push its rim to turn it.
 * Tapping does the same: a corner, then the gap. [swap]: a corner lying in the gap may be taken out again.
 */
@Composable
internal fun BoxWithConstraintsScope.GapBench(g: Gap, room: List<P>, says: String, swap: Boolean = false, active: Boolean = true, under: DrawScope.(View, Float) -> Unit, over: DrawScope.(View, Float, GeoSetter) -> Unit = { _, _, _ -> }) {
    val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val v = remember(room, w, h) { View.fit(room, Rect(0f, 0f, w, h), 18 * d, d * 1.75f) }; val u = d * (v.u / d * 1.05f).coerceIn(0.74f, 1.2f); val set = rememberGeo(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); rememberFrames(awake = awake) { g.step(it) }
    LaunchedEffect(g.stirred) { awake.stir() }
    g.heard = { e -> when (e) { "break" -> { sounds.pop(); buzz() }; "seat" -> { sounds.note(1318.0, 240, 0.22f); sounds.note(1976.0, 160, 0.10f); buzz() }; else -> sounds.thud() } }
    val hold = remember(g) { Hold() }
    fun turnOf(p: Offset) = (p - v.at(g.tip)).let { atan2(-it.y, it.x) * 180 / PI }
    Canvas(Modifier.fillMaxSize().testTag("gap").wakes(awake).semantics { contentDescription = says }.finger(
        onDown = { p -> if (!active) return@finger false; hold.down = p; hold.piece = null; hold.turning = false; hold.landed = null; val c = v.at(g.tip); val lying = g.on
            if (lying != null && (p - c).getDistance() < 108 * d) { hold.piece = lying; hold.turning = true; hold.dir = turnOf(p) }
            else hold.piece = g.pieces.filter { (it.lies != Lies.SEAT || swap) && it.lies != Lies.ON }.map { it to min((p - v.at(it.middle)).getDistance(), (p - v.at(it.at)).getDistance() + 6 * d) }.filter { it.second < 46 * d }.minByOrNull { it.second }?.first
            true },
        onMove = { p, _ -> val x = hold.piece ?: return@finger; val far = (p - hold.down).getDistance()
            if (hold.turning) { if ((p - v.at(g.tip)).getDistance() > 14 * d) { val now = turnOf(p); val by = norm(now - hold.dir + 180) - 180; hold.dir = now; if (x.lies == Lies.ON) { x.goalDir += by; x.dir = x.goalDir; g.turn(x, 0.0, 4.0); if (x.lies == Lies.SEAT) hold.piece = null } } }
            else { if (x.lies == Lies.HOME || x.lies == Lies.SEAT) { if (far > 12 * d) { g.pieces.filter { o -> o !== x && o.lies == Lies.AIR }.forEach(g::back); g.lift(x) } }; val off = hold.landed; if (off != null && (p - off).getDistance() > 84 * d) { hold.landed = null; g.lift(x) }
                if (x.lies == Lies.AIR) { val ride = 56 * d * ((far - 12 * d) / (44 * d)).coerceIn(0f, 1f); val at = v.back(Offset(p.x.coerceIn(8 * d, w - 8 * d), (p.y - ride).coerceIn(8 * d, h - 8 * d))); x.goal = at; if ((v.at(at) - v.at(g.tip)).getDistance() < 30 * d) { g.lay(x); hold.landed = p } } } },
        onUp = { p, tapped -> val x = hold.piece; val c = v.at(g.tip)
            if (hold.turning) { if (x != null && x.lies == Lies.ON) g.seat(x, 9.0) }
            else if (tapped) { val inGap = (p - (c + ray(g.from + g.size / 2) * (26 * d))).getDistance() < 48 * d; val ready = g.picked
                if (ready != null && inGap) g.lay(ready) else if (x != null && x.lies == Lies.SEAT) g.back(x) else if (x != null && x.lies == Lies.HOME) pick(g, x) }
            hold.piece = null })) { under(v, u); pieces(g, v, u, set); over(v, u, set) }
    if (active) { for (p in g.pieces) if (p.lies == Lies.HOME) QuietSpot(p.says, v.at(p.middle)) { pick(g, p) } else if (p.lies == Lies.SEAT && swap) QuietSpot("${p.says}, in the gap", v.at(p.middle), 36.dp) { g.back(p) }
        g.picked?.let { p -> QuietSpot("The gap", v.at(g.tip) + ray(g.from + g.size / 2) * (26 * d)) { g.lay(p) } } } }
private class Hold { var down = Offset.Zero; var piece: Loose? = null; var turning = false; var dir = 0.0; var landed: Offset? = null }
private fun pick(g: Gap, p: Loose) { g.pieces.filter { it !== p && it.lies == Lies.AIR }.forEach(g::back); g.lift(p); p.goal = p.home + (g.tip - p.home).unit * 30.0 }

/** Buttons that turn the piece lying at the tip, for those who would rather tap. */
@Composable internal fun Turns(g: Gap) { val p = g.on ?: return; Bar { Tab("↺ 5°", says = "Turn it 5 degrees left") { g.turn(p, 5.0, 4.0) }; Tab("Half turn") { g.turn(p, 180.0) }; Tab("↻ 5°", says = "Turn it 5 degrees right") { g.turn(p, -5.0, 4.0) } } }
