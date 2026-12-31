package org.navgurukul.geometry.g31

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.along
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.learn.Drag
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Awake
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Plot

import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.ring
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

// The cricket ground: who runs, where the ball comes down, and the grass that remembers who was nearer.

/** Asha and Dev, 40 m apart, turned for this learner's eye, and the way out to where Meena stands. */
internal class Turf(stage: Stage, gap: Int = 40) { val posed = posed(stage, listOf(P(-gap / 2, 0), P(gap / 2, 0)), closed = false); val a = posed.f(P(-gap / 2, 0)); val d = posed.f(P(gap / 2, 0)); val centre = mid(a, d); private val side = if (stage.rng.nextBoolean()) 1.0 else -1.0
    /** Square-on to AD, one metre long. */ val out = (d - a).left.unit * side
    fun meena(m: Double) = centre + out * m
    /** How far along the border a place lies: 0 in the middle, above 0 on Meena's side. */ fun along(p: P) = (p - centre) dot out
    /** The nearest place on the border that is still on the ground. */ fun rail(p: P) = centre + out * along(p).coerceIn(-38.0, 38.0)
    companion object { const val H = 44.0; val SPAN = Span(P(-H, -H), P(H, H)); val NAMES = listOf("Asha", "Dev", "Meena"); val LETTERS = listOf("A", "D", "M") } }

/** One high ball: where it came down, and how far each had to run. [bump]: all of them reach it together. */
internal class Shot(val from: P, val at: P, val homes: List<P>, val bump: Boolean, val n: Int) { val far = homes.map { it far at }; val first = far.indices.minBy { far[it] }
    /** Where everyone is when the race is [t] done. All run equally fast; it ends when the first gets there, and nobody stands on the ball. */
    fun where(i: Int, t: Float): P { val run = far[first] * t; val stop = (far[i] - 3.4).coerceAtLeast(0.0); return along(homes[i], at, minOf(run, stop) / far[i].coerceAtLeast(1e-6)) } }
/** One estimate by eye that several lengths are equal: the shortest against the longest, in the order they were met, so that it does not always look as if the eye had said too much. */
internal fun evenly(stage: Stage, far: List<Double>): Boolean { val i = far.indices.minBy { far[it] }; val j = far.indices.maxBy { far[it] }; return stage.estimated(Sense.LENGTH, far[minOf(i, j)], far[maxOf(i, j)]) }
/** A bet: near enough for this learner's eye counts, and then the wind carries the ball the last bit, so that the numbers never lie. */
internal fun shoot(stage: Stage, tap: P, homes: List<P>, n: Int): Shot { val far = homes.map { it far tap }; val low = far.min(); val high = far.max(); val fair = if (homes.size == 2) settle(tap, homes[0], homes[1]) else spot(homes[0], homes[1], homes[2]); val near = evenly(stage, far) && high - low <= 5
    val drift = fair != null && (fair far tap) <= 6 && near || fair != null && (fair far tap) < 1.2; return Shot(tap, if (drift) fair!! else tap, homes, drift, n) }

/** Why they did not all bump, and where to move the ball so that they will. */
internal fun late(far: List<Double>): Pair<String, String> { val (first, last) = ends(far, 0.5); val n = Turf.NAMES; return if (first.size > 1) "'${n[first[0]]}' and '${n[first[1]]}' bump, but '${n[last[0]]}' comes late." to "Move the ball towards ${n[last[0]]}." else if (last.size > 1) "'${n[first[0]]}' is there long before the others." to "Move the ball away from ${n[first[0]]}." else "'${n[first[0]]}' is first, and '${n[last[0]]}' is last." to "Move the ball towards ${n[last[0]]}." }

/** Everything that lives on the ground. */
internal class Ground(val blades: Blades?) { var tick by mutableIntStateOf(0); var ball by mutableStateOf<P?>(null); var held by mutableStateOf(false); var stars by mutableStateOf(listOf<P>()); var shot by mutableStateOf<Shot?>(null) }
@Composable internal fun rememberGround(rubs: Boolean, still: Boolean) = remember { Ground(if (rubs) Blades(Span(P(-62.0, -92.0), P(62.0, 92.0)), still) else null) }

private val ROPE = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
/** Mown bands and the boundary rope. */
internal fun DrawScope.turf(plot: Plot) { val w = 34.dp.toPx(); var x = size.width / 2 % (2 * w) - 2 * w; while (x < size.width) { drawRect(Color.White.copy(alpha = 0.028f), Offset(x, 0f), Size(w, size.height)); x += 2 * w }
    drawCircle(Color.White.copy(alpha = 0.30f), plot.px(47.0), plot.at(P.O), style = Stroke(2.dp.toPx(), pathEffect = ROPE)) }

/**
 * The ground with [homes] on it. [run] is how far the race for [Ground.shot] has gone. [fair] draws whole fair lines (0 to 1: how much of each).
 * [ways] shows the way from each to the ball.
 */
@Composable
internal fun BoxWithConstraintsScope.Pitch(g: Ground, homes: List<P>, step: Any?, still: Boolean, run: State<Float>? = null, awake: Awake = rememberAwake(), fair: List<Triple<P, P, Float>> = emptyList(), ways: Boolean = false, ring: Circle? = null, ringed: Float = 1f, letters: Boolean = false, duo: Duo = Duo.FIELD, says: String = "The ground from above",
    onDown: (P) -> Boolean = { false }, onMove: (P, P) -> Unit = { _, _ -> }, onUp: (P, Boolean) -> Unit = { _, _ -> }, span: Span = Turf.SPAN, named: () -> List<Tag> = { emptyList() }, spots: @Composable (Plot) -> Unit = {}, more: DrawScope.(Plot) -> Unit = {}) {
    val time by rememberFrames(on = !still, awake = awake) { dt -> if (g.blades?.grow(dt) == true) g.tick++ }
    // The grass is a sheet of its own, kept as one picture (Offscreen): thousands of blades are drawn again only when one of them has changed, not whenever the ball glows.
    val sheet = rememberPlot(span); Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen; clip = true }) { g.tick; turf(sheet); g.blades?.draw(this, sheet, homes, BARE) }
    Plane(span, "pitch", says, step, awake = awake, onDown = onDown, onMove = onMove, onUp = onUp, spots = spots, tags = { homes.indices.map { name(if (letters) Turf.LETTERS[it] else Turf.NAMES[it], g.shot?.let { s -> s.where(it, run?.value ?: 1f) } ?: homes[it], CREAM, if (letters) 19f else 16f) } + named() }) { plot ->
        for ((p, q, k) in fair) if (k > 0f) { val c = plot.at(p); val e = plot.at(p + (q - p).unit * 200.0) - c; drawLine(Color(0x80081E22), c - e * k, c + e * k, 9.dp.toPx()); drawLine(CREAM, c - e * k, c + e * k, 3.5.dp.toPx()); plot.ink.line(c - e * k, c + e * k, 4.dp.toPx()) }
        val s = g.shot; val t = run?.value ?: 1f; val b = g.ball ?: s?.let { along(it.from, it.at, t.toDouble()) }
        if (ring != null && ringed > 0f) { ring(plot, Circle(ring.c, ring.r * ringed), GOLD, 3.dp) }
        if (b != null && (ways || s != null && t >= 1f)) homes.forEachIndexed { i, h -> side(plot, h, b, COATS[i], 3.dp, dash = true) }
        more(plot)
        val pulse = if (still) 0f else (sin(time * 3) * 0.05f); g.stars.forEach { star(plot.at(it), 1.05f + pulse, 0f); plot.ink.dot(plot.at(it), 10.dp.toPx()) }
        homes.forEachIndexed { i, h -> val p = s?.where(i, t) ?: h; val going = s != null && t > 0f && t < 1f; val to = b ?: P.O; stand(duo, plot.at(p), i, facing(p, if ((to far p) < 0.5) p + P(0, 1) else to), if (going) t * (s!!.far[s.first] * 0.9).toFloat() else 0f, if (s != null && t > 0.8f && (s.bump || i == s.first)) (t - 0.8f) * 5 else 0f); plot.ink.dot(plot.at(p), 15.dp.toPx()) }
        if (b != null) { ball(plot.at(b), if (s != null && g.ball == null) 46f * (1 - t) * (1 - t * 0.3f) else if (g.held) 7f else 0f, if (g.held) 1f else if (g.ball != null && !still) 0.35f + 0.35f * sin(time * 3.2f) else 0f); plot.ink.dot(plot.at(b), 8.dp.toPx()) }
        if (s != null && s.bump && t >= 1f) star(plot.at(s.at), 1.1f) }
    // The grass fades into the dusk, with no edge.
    Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(40.dp).background(FADE)) }
private val BARE = Color(0xFF3F7F68).copy(alpha = 0.75f)
private val FADE = androidx.compose.ui.graphics.lerp(Airs.dusk.top, Airs.dusk.low, 0.8f).let { Brush.verticalGradient(listOf(it.copy(alpha = 0f), it)) }

/** What each has to run, beside their own pattern. */
@Composable internal fun Distances(far: List<Double>?, on: Boolean = false, names: List<String> = Turf.NAMES) = Reach { val same = far != null && far.max() - far.min() < 0.05; val near = far != null && !same && far.map { num(it, 0) }.toSet().size < far.size; (far ?: List(2) { -1.0 }).forEachIndexed { i, m -> Note(if (m < 0) "– m" else "${num(m, if (near) 1 else 0)} m", i, on = on && same && far!!.min() >= 0, says = "${names[i]} ${if (m < 0) "not yet" else num(m, if (near) 1 else 0) + " metres"}") } }

/** A finger holding something. It also remembers its way, so that a finger that gets nowhere can be given a word of help. */
internal class Pull { var off = P.O; var on = false; private val way = ArrayList<Triple<Number, Number, Number>>()
    /** Milliseconds now. Tests set it, to have a slow finger without a slow test. */
    companion object { var clock: () -> Long = { System.nanoTime() / 1_000_000 } }
    fun take(finger: P, thing: P, reach: Double): Boolean { on = (finger far thing) <= reach; off = thing - finger; way.clear(); if (on) to(finger); return on }
    /** Where the held thing goes when the finger is at [p]. */
    fun to(p: P, ms: Long = clock()): P { if (way.size < 1500) way += Triple(ms, p.x, p.y); return p + off }
    /** Whether this drag, on a scene [wide] across, looks like someone who does not know where to go. */
    fun lost(stage: Stage, wide: Double) = stage.hand(way, wide).most == Drag.STUCK }
internal fun P.within(h: Double) = P(x.coerceIn(-h, h), y.coerceIn(-h, h))
internal fun close(x: Double, y: Double, by: Double) = abs(x - y) <= by
internal const val TURN = (PI / 180).toFloat()
