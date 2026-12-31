package org.navgurukul.geometry.g13

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.learn.Drag
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.GripKeys
import org.navgurukul.geometry.kit.geo.grip
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

// The signature: go round an island by boat. Every corner opens a fan of foam. Squeeze the island to a dot and only the turning is left: one full disc.

/** How far the foam reaches from a corner, and how much sea an island scene shows, in dp. */
internal const val FOAM = 42.0
internal const val SEA = 330f

internal object Keep {
    fun home(example: String) = Keepsake("One turn takes you home. The outside corners of any shape make one full turn. An inside corner and its outside make a half turn.", "n × 180° − 360° = (n − 2) × 180°", example)
    fun cuts(example: String) = Keepsake("Cut a shape from corner to corner, until every piece has three corners. There are always two pieces fewer than sides, and each makes a half turn.", "(n − 2) × 180°", example)
    fun sides(example: String) = Keepsake("Equal sides do not make equal corners. Only when the corners are equal too does each one get the same share.", "all equal: one corner = 180° − 360° ÷ n", example)
    fun post(example: String) = Keepsake("Tiles fill a point when their corners make 360°.", "a + b + c + … = 360°", example)
}

private enum class Beat { SAIL, FOG, BIG, PULL, SAND, ASK }
@Composable
internal fun IslandWay(stage: Stage) { val d = stage.depth; var mine by remember { mutableStateOf("") }
    // Someone who has been round before works out the turn they cannot see. They need no second trip to believe that it is 360°.
    var beat by remember { mutableStateOf(if (d >= 3) Beat.FOG else Beat.SAIL) }
    when (beat) {
        Beat.SAIL -> SailRound(stage) { mine = it; beat = Beat.BIG }
        Beat.FOG -> FogRound(stage) { mine = it; beat = Beat.PULL }
        Beat.BIG -> SevenCorners(stage) { beat = if (d <= 1) Beat.ASK else Beat.PULL }
        Beat.PULL -> PullShores(stage, dentOnly = d >= 3) { mine = it; beat = if (d >= 3) Beat.SAND else Beat.ASK }
        Beat.SAND -> FillWithSand(stage) { mine = it; beat = Beat.ASK }
        Beat.ASK -> { val q = remember { if (d >= 3) Make.catching(Bug.ALWAYS, Fam.INSIDE, stage.rng, stage.level(), stage.world) else Make.catching(Bug.GROWS, Fam.TURN, stage.rng, if (d <= 1) 0.15 else 0.4, stage.world) }; AskView(stage, q) { stage.done(Keep.home(mine)) } } } }

/** The place of an island scene on its canvas: SEA dp across, a little more where there is room. */
@Composable internal fun Sea(content: @Composable (View) -> Unit) = BoxWithConstraints(Modifier.fillMaxSize()) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); content(View(Offset(w / 2, h / 2), P.O, min(min(w, h) / SEA, 1.3f * d))) }

/** An island with four corners, none too sharp to sail round. */
internal fun fourShores(stage: Stage): List<P> { var q = isle(4, stage.rng); repeat(30) { if (wholeTurns(q).all { it in 45..130 }) return stage.sit(q, 200.0, 200.0); q = isle(4, stage.rng) }; return stage.sit(q, 200.0, 200.0) }
/** Deeper: five corners, and at the third one the shore runs in, so that the boat must swing back. */
internal fun bayShores(stage: Stage): List<P> { var q = isle(5, stage.rng, dent = true); repeat(60) { val ts = wholeTurns(q); if (ts.all { it in 45..130 || it in -85..-40 }) return stage.sit(q.indices.map { q[(it + ts.indexOfFirst { t -> t < 0 } + 2) % 5] }, 210.0, 210.0); q = isle(5, stage.rng, dent = true) }
    return stage.sit(isle(5, stage.rng, turns = listOf(110, 120, -50, 95, 85)), 210.0, 210.0) }
/** Someone's finger takes the boat round the corners. [round] gets the sum it made. */
@Composable
internal fun SailRound(stage: Stage, next: (String) -> Unit) {
    val ps = remember { if (stage.depth >= 2) bayShores(stage) else fourShores(stage) }; val n = ps.size
    val trip = remember { Voyage(ps) }; val shown = remember { wholeTurns(ps) }; val growth = remember { Growth(ps, 4) }; var tick by remember { mutableIntStateOf(0) }; var auto by remember { mutableStateOf(false) }; var nudge by remember { mutableStateOf(false) }
    val sounds = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val order = remember { List(n) { (it + 1) % n } }
    fun heard(e: Voyage.Did) { tick++; when (e) { Voyage.Did.CORNER -> { auto = false; buzz(); sounds.thud() }; Voyage.Did.CLICK -> { buzz(); nudge = false; sounds.note(392.0 * Math.pow(2.0, trip.met / 6.0)) }; Voyage.Did.HOME -> { auto = false; sounds.good() }; else -> Unit } }
    val time = rememberFrames(!stage.still, awake) { dt -> if (auto) { awake.stir(); heard(trip.step(dt * 150.0, 0.0)) } }
    tick; val home = trip.home; val done = remember(trip.met) { order.take(trip.met) }; val turning = trip.turning
    val line = remember(tick) { val now = done.map { shown[it] } + if (turning && abs(trip.swing) >= 1) listOf(trip.swing.roundToInt()) else emptyList(); if (now.isEmpty()) "" else added(now) + if (home) " = 360°" else "" }
    val say = when { home -> "Home again, facing as it 'began'. That was one full turn."; turning && trip.met == 0 -> "Now swing the bow until it points along the 'next' shore."; turning && trip.turns[trip.next] < 0 -> "Here the shore runs in. Swing the bow 'back' the other way."; turning -> "Swing the bow again."; trip.met == 0 -> "Push the boat once round the island."; trip.met == 1 -> "The foam shows how far it 'turned'. Sail on."; done.isNotEmpty() && shown[done.last()] < 0 -> "The stripes give some turning 'back'. Sail on."; else -> "Go on, right round to where you 'began'." }
    Deck(say, Ground.SEA, backdrop = { waves(time.value, density) }, pad = { Sum(line.ifEmpty { "0°" }); Steady { if (home) Go("Go on") { next(added(order.map { shown[it] }) + " = 360°") } else if (turning) Hold("Swing 10°", "Swing the bow 10 degrees") { heard(trip.step(0.0, 10.0)) } else Tab("Sail on") { awake.stir(); if (stage.still) heard(trip.on()) else auto = true } } }) {
        Sea { v -> val set = rememberGeo(); val held = remember { BooleanArray(1) }; val off = remember { arrayOf(P.O) }; val trail = remember { ArrayList<Triple<Number, Number, Number>>() }; val born = remember { System.nanoTime() }
            // The land and the foam that is laid have a layer of their own: they are drawn again only when a corner is done.
            Canvas(Modifier.fillMaxSize().graphicsLayer { }) { val u = v.u; island(ps, growth, u, at = v::at); fans(ps, shown, FOAM.toFloat() * u, u, set, only = { it in done }, at = v::at) }
            Canvas(Modifier.fillMaxSize().graphicsLayer { }.testTag("sea").wakes(awake).semantics { contentDescription = "An island with $n corners. The boat has gone round ${trip.met} of them" }
                .finger(onDown = { o -> val b = v.at(trip.at); val c = v.at(ps[trip.next]); val near = near(o, b, 40 * v.u) || trip.turning && near(o, c, 90 * v.u); held[0] = near && !trip.home; if (held[0]) { auto = false; off[0] = if (trip.turning) P.O else trip.at - v.back(o); trail.clear(); if (trip.turning) heard(trip.pull(v.back(o))) }; held[0] },
                    onMove = { o, _ -> val p = v.back(o); trail += Triple((System.nanoTime() - born) / 1_000_000, p.x, p.y); val e = trip.pull(p + off[0]); if (e == Voyage.Did.CORNER) off[0] = P.O; if (e != Voyage.Did.NOTHING) heard(e) },
                    onUp = { _, tapped -> if (!tapped && held[0]) nudge = stage.hand(trail).most.let { it == Drag.STUCK || it == Drag.STILL } })) { tick; val u = v.u; val t = time.value
                val start = mid(ps[0], ps[1]); val h0 = trip.along(0); if (trip.met > 0) { val g = v.at(start + P.polar(12.0, h0 - 90)); drawCircle(Color.White.copy(alpha = 0.55f), 17 * u, g, style = Stroke(1.6f * u, pathEffect = dashes(u, 4f, 4f))); arrowTo(g - ray(h0) * (10 * u), g + ray(h0) * (13 * u), u, Hue.ink.copy(alpha = 0.55f), 2.2f) }
                if (trip.turning) { val c = v.at(ps[trip.next]); val a = trip.along(trip.shore); drawLine(Hue.ink, c, c + ray(a) * (58 * u), 2 * u, StrokeCap.Round, dashes(u)); foam(c, a, trip.swing, FOAM.toFloat() * u, u); val b = ps[(trip.next + 1) % n]; if (trip.met == 0 || nudge) { val to = (b - ps[trip.next]).dir; val pulse = 0.5f + 0.5f * kotlin.math.sin(t * 4); val e = v.at(ps[trip.next]) + ray(to) * (58 * u); drawArc(Hue.coral.copy(alpha = 0.35f + 0.5f * pulse), -a.toFloat(), -(trip.turns[trip.next]).toFloat(), false, c - Offset(58 * u, 58 * u), androidx.compose.ui.geometry.Size(116 * u, 116 * u), style = Stroke(2.4f * u, cap = StrokeCap.Round, pathEffect = dashes(u, 3f, 6f))); drawCircle(Hue.coral, 4.5f * u, e) } }
                boat(v.at(trip.at), trip.head, u, wake = if (trip.turning || trip.s < 4 || trip.home) 0f else 0.7f, halo = if (home) 0f else 0.6f + 0.4f * kotlin.math.sin(t * 3)); if (trip.met == 0 && !trip.turning) { val b = v.at(trip.at); arrowTo(b + ray(h0) * (26 * u), b + ray(h0) * (50 * u + 4 * u * kotlin.math.sin(t * 3)), u, Hue.coral) } } } } }
internal fun DrawScope.arrowTo(a: Offset, b: Offset, u: Float, color: Color, width: Float = 3f) { val l = (b - a).getDistance(); if (l < 2) return; val d = (b - a) / l; val n = Offset(-d.y, d.x); val k = 8.5f * u; drawLine(color, a, b - d * (k * 0.6f), width * u, StrokeCap.Round); drawPath(pathOf(listOf(b, b - d * (k * 1.25f) + n * (k * 0.7f), b - d * (k * 1.25f) - n * (k * 0.7f))), color) }

/** Two fingers or a slider that shrink something to a dot: k is 1 for whole, 0 for a dot. Near the dot it falls in by itself. */
internal class Pinch(val k: () -> Float, val set: (Float) -> Unit, val end: () -> Unit)
@Composable internal fun rememberPinch(still: Boolean, onShut: () -> Unit): Pinch { val a = remember { Animatable(1f) }; val scope = rememberCoroutineScope(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); var was by remember { mutableStateOf(false) }
    fun shut(k: Float) { if (k < 0.03f && !was) { was = true; buzz(); sounds.good(); onShut() }; if (k > 0.3f) was = false }
    return remember { Pinch({ a.value }, { v -> scope.launch { a.snapTo(v.coerceIn(0f, 1f)) }; shut(v) }, { scope.launch { if (a.value < 0.2f) { if (still) a.snapTo(0f) else a.animateTo(0f, spring(stiffness = 300f)); shut(0f) } } }) } }
/** The two-finger half of a [Pinch], for the scene. */
@Composable internal fun Modifier.pinches(p: Pinch, v: View): Modifier { val was = remember { floatArrayOf(1f) }; val on = remember { BooleanArray(1) }; return grip({ plotOf(v) }, onEnd = { on[0] = false; p.end() }) { g -> if (g.two) { if (!on[0]) { on[0] = true; was[0] = p.k().coerceAtLeast(0.12f) }; p.set((was[0] * g.grow).toFloat().let { if (it < 0.13f) 0f else it }) } } }

private enum class Leg { BET, WATCH, SQUEEZE }
/** Seven corners: bet, watch, then squeeze the island away. */
@Composable
private fun SevenCorners(stage: Stage, next: () -> Unit) { var leg by remember { mutableStateOf(Leg.BET) }; var bet by remember { mutableStateOf("") }
    val ps = remember { stage.sit(isle(7, stage.rng, turns = listOf(40, 65, 50, 60, 45, 55, 45).shuffled(stage.rng)), 205.0, 205.0) }
    val trip = remember { Voyage(ps) }; val shown = remember { wholeTurns(ps) }; val growth = remember { Growth(ps, 9) }; var tick by remember { mutableIntStateOf(0) }; var shut by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val awake = rememberAwake(); val pinch = rememberPinch(stage.still) { shut = true }; val order = remember { List(7) { (it + 1) % 7 } }
    fun start(b: String) { bet = b; leg = Leg.WATCH; awake.stir(); if (stage.still) { trip.finish(); leg = Leg.SQUEEZE } }
    val time = rememberFrames(!stage.still, awake) { dt -> if (leg == Leg.WATCH) { awake.stir(); val e = trip.step(dt * 210.0, dt * 170.0); tick++; if (e == Voyage.Did.CLICK) sounds.note(392.0 * Math.pow(2.0, trip.met / 9.0), 180, 0.2f); if (trip.home) { leg = Leg.SQUEEZE; sounds.good() } } }
    val k = pinch.k(); val flat = k < 0.03f
    val say = when { leg == Leg.BET -> "'Seven' corners now. Will the boat turn more, less or the same?"; leg == Leg.WATCH -> "Watch the foam add up."; flat -> "The island is gone, the 'turning' is not: one full disc."; shut -> "Open it again. The foam goes back to its corners."; k < 0.97f -> "The sides shrink. Does the 'foam' shrink?"; else -> (if (bet == "same") "The same again: '360°'." else "Still '360°'.") + " Now squeeze the island to a dot." }
    val sum = if (leg == Leg.BET) "" else { val now = order.take(trip.met).map { shown[it] }; if (now.isEmpty()) "0°" else added(now) + if (trip.home) " = 360°" else "" }; tick
    Deck(say, Ground.SEA, backdrop = { waves(time.value, density) }, pad = { if (leg == Leg.BET) Bar { Tab("More") { start("more") }; Tab("The same") { start("same") }; Tab("Less") { start("less") } } else { Sum(sum); if (leg == Leg.SQUEEZE) { Squeeze(k, pinch.end, pinch.set); Go("Go on", shut, next) } } }) {
        Sea { v -> val set = rememberGeo(); Canvas(Modifier.fillMaxSize().testTag("sea").wakes(awake).then(if (leg == Leg.SQUEEZE) Modifier.pinches(pinch, v) else Modifier).semantics { contentDescription = if (flat) "The foam makes one full disc" else "An island with 7 corners" }) { tick; val u = v.u; val kk = pinch.k(); squeezed(ps, shown, growth, kk, v, u, set, over = { if (kk > 0.6f) boat(v.at(trip.at * kk.toDouble()), trip.head, u, wake = if (leg == Leg.WATCH && !trip.turning) 0.8f else 0f) }, dots = if (trip.home && kk > 0.6f) listOf(-7.0, 0.0, 7.0).map { v.at(trip.at * kk.toDouble() + P.polar(it, trip.head)) } else emptyList()) { it in order.take(trip.met) }
            if (trip.turning) foam(v.at(ps[trip.next]), trip.along(trip.shore), trip.swing, FOAM.toFloat() * u, u) } } } }
/** An island on its way to a dot, with its foam at full size. */
internal fun DrawScope.squeezed(ps: List<P>, shown: List<Int>, g: Growth?, k: Float, v: View, u: Float, set: GeoSetter?, over: DrawScope.() -> Unit = {}, dots: List<Offset> = emptyList(), only: (Int) -> Boolean = { true }) { val inward = part(1 - k, 0.55f, 0.95f); fun at(p: P) = v.at(p * k.toDouble())
    if (k > 0.01f) island(ps, g, u, k, at = ::at); fans(ps, shown, FOAM.toFloat() * u, u, set, inward, only, dots = dots, over = over, at = ::at); if (k < 0.03f) { drawCircle(Hue.foamEdge, FOAM.toFloat() * u, v.o, style = Stroke(2 * u)); drawCircle(Hue.ink, 2.6f * u, v.o) } }

/** So many corners the numbers still have room for. */
private const val MOST = 7
/** Corners that can be pulled, and shores that take a new one. Nobody can make it turn more, not even with a corner that points in. */
@Composable
internal fun PullShores(stage: Stage, dentOnly: Boolean, next: (String) -> Unit) { var ps by remember { mutableStateOf(stage.sit(isle(5, stage.rng), 200.0, 200.0)) }; var dent by remember { mutableStateOf(dentOnly) }; var tries by remember { mutableIntStateOf(0) }; var picked by remember { mutableIntStateOf(-1) }; var held by remember { mutableIntStateOf(-1) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); var shut by remember { mutableStateOf(false) }; val pinch = rememberPinch(stage.still) { shut = true }; val time = rememberFrames(!stage.still, awake); var keyed by remember { mutableIntStateOf(0) }
    val shown = wholeTurns(ps); val back = shown.any { it < 0 }; val k = pinch.k(); val flat = k < 0.03f; LaunchedEffect(back) { if (back && dent) { sounds.good(); buzz() } }
    fun move(i: Int, q: P): Boolean { if (i !in ps.indices) return false; val to = asFarAs(ps, i, q, 112.0) ?: return false; ps = ps.toMutableList().also { it[i] = to }; return true }
    fun add(i: Int, at: P) { if (ps.size >= MOST) { sounds.thud(); return }; val a = ps[i]; val b = ps[(i + 1) % ps.size]; val out = P.polar(1.0, (b - a).dir - 90); for (r in listOf(13.0, 7.0, 3.0)) { val now = ps.toMutableList().also { it.add(i + 1, at + out * r) }; if (open(now, 18.0) && org.navgurukul.geometry.core.geo.simple(now) && now[i + 1].len < 116) { ps = now; picked = -1; tries++; sounds.pop(); return } }; sounds.thud() }
    val say = when { flat && back -> "The 'stripes' take off what lies double. One full disc is left."; flat -> "One full disc 'again'."; dent && back -> "There the boat swings 'back', so that turn is taken off. Still 360°."; dent -> "Now push a corner 'in', past the line between its two neighbours."; tries == 0 -> "Can it turn 'more' than 360°? Pull a corner, or tap a shore."; tries < 3 -> if (ps.size < MOST) "Still 360°. Try a 'wilder' shape, or more corners." else "Still 360°. Try a 'wilder' shape."; else -> "Some turns grew, so others 'shrank'. Nobody can make it more." }
    Deck(say, Ground.SEA, backdrop = { waves(time.value, density) }, pad = { Sum(added(shown) + " = 360°", rows = if (ps.size > 5) 2 else 1); if (picked in ps.indices) GripKeys(P.O, what = "corner", turn = 0.0, slide = 7.0) { m -> if (move(picked, m.apply(ps[picked])) && ++keyed % 3 == 0) tries++ } else Squeeze(k, pinch.end, pinch.set)
        Go("Go on", if (dent) back || tries >= 6 else tries >= 3) { if (!dent) { dent = true; tries = 0; picked = -1; pinch.set(1f) } else next(added(shown) + " = 360°") } }) {
        Sea { v -> val set = rememberGeo(); val from = remember { arrayOf(P.O) }; Canvas(Modifier.fillMaxSize().testTag("sea").wakes(awake).pinches(pinch, v).semantics { contentDescription = "An island with ${ps.size} corners. Turns: " + shown.joinToString(", ") { if (it < 0) "${-it} degrees back" else "$it degrees" } }
            .finger(onDown = { o -> val i = ps.indices.minBy { (v.at(ps[it]) - o).getDistance() }; held = if (pinch.k() > 0.9f && near(v.at(ps[i]), o, 32 * v.u)) i else -1; from[0] = ps[i]; pinch.k() > 0.9f }, onMove = { o, _ -> if (held >= 0) move(held, v.back(o)) },
                onUp = { o, tapped -> val p = v.back(o); if (held >= 0) { if (tapped && from[0] far ps[held] < 3) picked = if (picked == held) -1 else held else if (from[0] far ps[held] > 5) tries++ } else if (tapped) { val j = ps.indices.minBy { gapToPiece(p, ps[it], ps[(it + 1) % ps.size]) }; if (gapToPiece(p, ps[j], ps[(j + 1) % ps.size]) < 24) add(j, org.navgurukul.geometry.core.geo.foot(p, ps[j], ps[(j + 1) % ps.size])) else picked = -1 }; held = -1 })) { val u = v.u; val kk = pinch.k(); val grips = if (kk > 0.9f) ps.map { v.at(it * kk.toDouble()) } else emptyList()
                squeezed(ps, shown, null, kk, v, u, set, dots = grips, over = { for ((i, c) in grips.withIndex()) { if (i == held || i == picked) drawCircle(Hue.gold.copy(alpha = 0.5f), 19 * u, c); drawCircle(Color.White, 9 * u, c); drawCircle(if (shown[i] < 0) Hue.coral else Hue.ink, 7 * u, c) } }) }
            if (k > 0.9f) { for (i in ps.indices) org.navgurukul.geometry.kit.QuietSpot("Corner ${i + 1}", v.at(ps[i])) { picked = if (picked == i) -1 else i }; for (i in ps.indices) org.navgurukul.geometry.kit.QuietSpot("Shore ${i + 1}", v.at(mid(ps[i], ps[(i + 1) % ps.size])), size = androidx.compose.ui.unit.Dp(24f)) { add(i, mid(ps[i], ps[(i + 1) % ps.size])) } } } } }

/** Sand fills each corner up to the dashes, so foam and sand make 180° five times. Take the foam away: one full turn less. */
@Composable
private fun FillWithSand(stage: Stage, next: (String) -> Unit) { val n = 5; val ps = remember { stage.sit(List(40) { isle(n, stage.rng) }.sortedBy { q -> -q.indices.minOf { q[it] far q[(it + 1) % n] } / reach(q) }.let { all -> all.firstOrNull { q -> wholeTurns(q).all { it in 40..110 } } ?: all[0] }, 210.0, 160.0).map { it + P(0.0, 28.0) } }; val pot = remember { P(0.0, ps.minOf { it.y } - FOAM - 14) }; val shown = remember { wholeTurns(ps) }; val growth = remember { Growth(ps, 2) }; val filled = remember { mutableStateListOf<Int>() }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); var shut by remember { mutableStateOf(false) }; val pinch = rememberPinch(stage.still) { shut = true }; var two by remember { mutableStateOf(false) }; val pours = remember { FloatArray(n) }; var pour by remember { mutableFloatStateOf(0f) }
    val time = rememberFrames(true, awake) { dt -> var more = false; for (i in filled) if (pours[i] < 1f) { pours[i] = if (stage.still) 1f else min(1f, pours[i] + dt * 1.8f); more = true }; if (more) { awake.stir(); pour += dt + 0.0001f } }
    val all = filled.size == n; val k = pinch.k(); val flat = k < 0.03f && all; val total = insideTotal(n)
    fun fill(i: Int) { if (i in filled) return; filled += i; buzz(); sounds.note(262.0 * Math.pow(2.0, filled.size / 6.0), 220) }
    val say = when { two || shut && !flat -> "360° is 'two' half turns. So $n corners keep only $n − 2 of them."; flat -> "One full turn of foam is out. The 'inside' corners keep '$total°'."; all -> "Foam and sand make 180° at 'every' corner. Now squeeze the 'foam' out."; filled.isEmpty() -> "Tap a corner. Sand fills it, up to the dashed line."; else -> "Foam and sand make one 'straight' line. Fill the others." }
    val sum = when { filled.isEmpty() -> ""; !all -> "${filled.size} × 180°"; two || shut && !flat -> "$n × 180° − 360° = ($n − 2) × 180°"; flat -> "$n × 180° − 360° = $total°"; else -> "$n × 180° = ${n * 180}°" }
    Deck(say, Ground.SEA, backdrop = { waves(time.value, density) }, pad = { if (sum.isNotEmpty()) Sum(sum); if (all) { Squeeze(k, pinch.end, pinch.set); Go("Go on", shut) { if (two) next("$n corners: $n × 180° − 360° = $total°") else two = true } } }) {
        Sea { v -> val set = rememberGeo(); Canvas(Modifier.fillMaxSize().testTag("sea").wakes(awake).then(if (all) Modifier.pinches(pinch, v) else Modifier).semantics { contentDescription = "An island with $n corners. ${filled.size} are filled with sand" }) { pour; val u = v.u; val kk = pinch.k(); val r = FOAM.toFloat() * u; val deep = min(r, (ps.indices.minOf { ps[it] far ps[(it + 1) % n] } / 2).toFloat() * u); island(ps, growth, u, at = v::at)
            for (i in filled) { val g = ease(pours[i]); val from = (ps[(i + 1) % n] - ps[i]).dir; val c = 180.0 - turns(ps)[i]; sandy(v.at(ps[i]), from, c * g, deep, u); if (g > 0.8f) write(set, "${180 - shown[i]}°", v.at(ps[i]) + ray(from + c / 2) * (deep * 0.62f), size = 15f) }
            for (i in ps.indices) { val a = (ps[i] - ps[(i + n - 1) % n]).dir; val c = v.at(ps[i]); if (i in filled || filled.isEmpty()) drawLine(Hue.ink.copy(alpha = 0.8f), c - ray(a) * (56 * u), c + ray(a) * (56 * u), 2 * u, StrokeCap.Round, dashes(u)) }
            fans(ps, shown, r, u, if (kk > 0.6f) set else null, at = { p -> mix(v.at(pot), v.at(p), kk) }); if (kk < 0.03f) { drawCircle(Hue.foamEdge, r, v.at(pot), style = Stroke(2 * u)); stamp(set, "360°", v.at(pot), u, size = 17f) } }
            if (!all) for (i in ps.indices) if (i !in filled) Spot("Fill corner ${i + 1}", v.at(ps[i]), androidx.compose.ui.unit.Dp(56f)) { fill(i) } } } }
