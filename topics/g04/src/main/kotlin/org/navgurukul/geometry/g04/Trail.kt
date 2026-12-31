package org.navgurukul.geometry.g04

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private object Map4 { val land = Brush.verticalGradient(listOf(Color(0xFFF3F1DC), Color(0xFFDDE8C6))); val ink = Color(0xFF26402F); val trail = Color(0xFFE2572B); val road = Color(0xFFFFFDF7); val edge = Color(0xFF9C8F70); val told = Color(0xFF1C6E8C)
    val ground = Ground(land, false, Color(0xE6FFFFFF), ink, told, trail) }

/** A line for a finger to follow: [n] points from one end to the other. */
internal class Track(val points: List<Offset>) { fun near(p: Offset) = points.indices.minBy { (points[it] - p).getDistanceSquared() }; fun off(p: Offset) = (points[near(p)] - p).getDistance() }
internal fun roadTrack(l: Lines, a: Int, b: Int) = Track(List(41) { k -> val x = k / 20f; if (x <= 1f) mix(l.tip(a), l.c, x) else mix(l.c, l.tip(b), x - 1f) })
internal fun cornerTrack(l: Lines, i: Int, r: Float) = Track(List(31) { k -> l.c + ray(l.dir(i) + l.open(i) * k / 30.0) * r })

/** What one walk is about: the road from end [a], the known corners on its side, and the one to find. */
internal class Trek(val lines: Lines, val m: Meet, val a: Int, val told: List<Int>, val goal: Int, val given: List<Int>, /** The arc that a finger follows in a corner. */ val around: (Int) -> Track)

/**
 * Three straight roads and two known corners. Follow the whole road and it gives 180°; follow the known corners and they are taken away. Each round leaves more to the learner.
 * Someone who comes back meets known corners that lie on no side together with '?': one must first be carried to its twin.
 */
@Composable
internal fun TrailWay(stage: Stage) { var round by remember { mutableIntStateOf(0) }; var last by remember { mutableStateOf(three(40, 75)) }
    if (round < if (stage.depth >= 3) 2 else 3) key(round) { Walk(stage, round) { last = it; round++ } } else AskView(stage, remember { Make.near(stage.rng, if (stage.depth >= 3) 0.55 else 0.3, stage.world, if (stage.depth >= 3) "three-through" else "one-side") }) { stage.done(keep(last)) } }

@Composable
private fun Walk(stage: Stage, round: Int, next: (Meet) -> Unit) { val deep = stage.depth >= 3; val m = remember { made<List<Int>>({ it.toSet().size == 3 }) { split(180, 3, 30, stage.rng) }.let { three(it[0], it[1]) } }; val goal = remember { stage.rng.nextInt(6) }
    // The road whose one side holds the goal and both corners that are told: the goal is first, in the middle or last on it.
    // When it is deep, '?' and the two known corners are every second corner, so any road leaves one of them on its far side.
    val given = remember { if (deep) listOf((goal + 2) % 6, (goal + 4) % 6) else emptyList() }; var carried by remember { mutableStateOf<Int?>(null) }; var held by remember { mutableIntStateOf(-1) }; var drag by remember { mutableStateOf<Offset?>(null) }
    val place = remember { stage.rng.nextInt(3) }; val a = (goal - if (deep) (if (carried == (goal + 5) % 6) 2 else 0) else place).mod(6); val b = (a + 3) % 6; val side = m.span(a, b); val told = side - goal; val known = if (deep) given + listOfNotNull(carried) else told; val turn = remember { stage.turnFor(m, goal) }
    val awake = rememberAwake(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); var step by remember { mutableIntStateOf(if (deep) -1 else 0) }; var far by remember { mutableFloatStateOf(0f) }; var back by remember { mutableStateOf(false) }; var ends by remember { mutableStateOf(listOf<Int>()) }; var typed by remember { mutableStateOf("") }; var said by remember { mutableStateOf<Int?>(null) }; var why by remember { mutableStateOf<Why?>(null) }; var missed by remember { mutableStateOf<String?>(null) }; val glow = rememberFrames(!stage.still && step in 0..2, awake); val arc = remember { Animatable(0f) }; val lay = remember { Animatable(0f) }; var hint by remember { mutableIntStateOf(0) }
    LaunchedEffect(step) { if (step == 3) stage.asked() }; LaunchedEffect(said) { if (said != null) { if (stage.still) lay.snapTo(1f) else lay.animateTo(1f, tween(650)) } }; LaunchedEffect(step >= 1) { if (step >= 1) { if (stage.still) arc.snapTo(1f) else arc.animateTo(1f, tween(700)) } }
    val n = m.sizes[goal]; val line = (listOf(180) + told.take((step - 1).coerceAtLeast(0)).map { m.sizes[it] }).joinToString(" − ") { deg(it) }
    fun done() { far = 0f; ends = emptyList(); missed = null; step++; sounds.note(330.0 * (1 + 0.25 * step), 320, 0.25f); buzz(); if (step == 3 && round == 0 && !deep) { said = n; sounds.good() } }
    /** A known corner laid down in corner [c]: only its twin, straight across, is as wide for certain. */
    fun carry(h: Int, c: Int?) { held = -1; drag = null; if (c == h) return; if (c == null) { missed = "Let it go inside one of the corners."; return }; if (c == (h + 3) % 6) { carried = c; step = 0; missed = null; sounds.good(); buzz() } else { missed = "That corner is not its twin. Go straight through the point."; sounds.thud() } }
    fun answer() { val v = typed.toInt(); said = v; stage.answered(Small(if (deep) "three-through" else "one-side", if (deep) 0.55 else 0.25, "$n", mapOf(Bug.TOTAL to "${180 + n}", Bug.LINE to "${180 - m.sizes[told[0]]}")), "$v", hints = hint + if (round == 1 && !deep) 1 else 0, look = lookOf(m, turn, listOf(goal)), stage = 2); if (v == n) sounds.good() else sounds.thud() }
    /** Nothing glows: the learner finds the road. */
    val plain = deep || round == 2
    val say = when { why == Why.STRAIGHT -> Told("Yes. It is the straight road that makes it sure."); why != null -> Told(if (why == Why.LOOKS) "A drawing can be a little off. What is always so here?" else if (why == Why.ACROSS) (if (deep) "That let you carry one across. Why do these three make 180°?" else "That is true of corners across, but we used three side by side.") else "All the way round is 360°. We used one side of a road."); said != null && said != n -> Told(meant(said!!, n), "The three corners on this side share 180°."); said != null && round == 0 -> Told(if (deep) "That fits. The corner you carried did the work." else "What is left belongs to the last corner."); said != null -> Told("That fits. Why must the three make 180°?")
        step == 3 -> Told(if (round == 1 && !deep) "The known corners are gone from the 180°. What is left for '?'" else "How wide is '?'", if (hint > 0) hints(2)[hint - 1] else null); missed != null -> Told(missed!!); step < 0 -> if (round == 0) Told("Carry one known corner to its twin, straight across the point.", "Then one road has all three on one side.") else Told("No road has '?' and both known corners on one side.", "What can you carry?"); plain && step == 0 -> Told("Which road has '?' and two known corners on one side? Follow it."); step == 0 -> Told("Follow the whole road with a finger, from one end to the other."); step == 1 -> Told("One side of a straight road is always 180°.", "Now follow the corner of ${deg(m.sizes[told[0]])}."); else -> Told("${deg(m.sizes[told[0]])} is taken away.", "Follow the corner of ${deg(m.sizes[told[1]])} too.") }
    val sum = if (said != null) sumLine(180, told.map { m.sizes[it] }, n) else if (step >= 1) "$line${if (step == 3) " = ?" else ""}" else null
    Shore(say.say, Map4.land, Modifier.wakes(awake), light = false, more = say.more, lines = 3, ink = Map4.ink, foot = 166.dp, pad = {
        if (sum != null && !(step == 3 && said == null)) Sum(sum, false)
        if (said != null) { if (round == 0 || why == Why.STRAIGHT || said != n) Go("Go on", light = false) { next(m) } else Bar { for (y in listOf(Why.LOOKS, Why.STRAIGHT, Why.ACROSS)) Card(y.tile, size = 15f) { why = y; if (y == Why.STRAIGHT) sounds.good() else sounds.thud() } } }
        else if (step == 3) { Bar { Slip(typed, false); if (plain && hint < 3) Card("A hint", size = 15f) { hint++ }; Go("Done", (typed.toIntOrNull() ?: 0) in 1..360, false, 96.dp, ::answer) }; Digits(typed) { typed = it.trimStart('0') } } }) { w, h ->
        val dens = LocalDensity.current; val d = dens.density; val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val u = fitU(W, H, 150f, d); val l = remember(W, H) { Lines.of(Offset(W / 2, H / 2), 132 * u, u, m, turn, side = 14f) }
        /** The arc to follow runs inside or outside the number of its corner, wherever there is most room for it. */
        fun around(i: Int): Track { val box = set.box(deg(m.sizes[i]), 20f, d); val at = (l.seat(box, i) - l.c).getDistance(); val reach = box.height + (box.width - box.height).coerceAtLeast(0f) * abs(ray(l.mid(i)).x); return cornerTrack(l, i, listOf(66f, 92f, 114f).map { it * u }.maxBy { min(abs(it - at) - reach, 12 * u) }) }
        val track = remember(l, step) { if (step == 0) roadTrack(l, a, b) else if (step in 1..2) around(told[step - 1]) else null }; val state = remember { intArrayOf(0, -1, -1) }
        fun endOf(p: Offset): Int? = (0..5).firstOrNull { close(l.tip(it), p, 30 * u) }
        /** The other way in: a tap on both ends of the road, or on the corner. */
        fun touch(c: Int?) { if (held >= 0 && c != held) carry(held, c) else { held = if (c != null && c in given && held != c) c else -1; if (held >= 0) sounds.pop() } }
        fun tap(p: Offset) { if (step < 0) touch(l.at(p)) else if (step == 0) { val e = endOf(p) ?: return; ends = (if (ends.size == 2 || e in ends) listOf(e) else ends + e); sounds.pop(); if (ends.size == 2) { if (ends.toSet() == setOf(a, b)) done() else { missed = if (m.mate(ends[0]) == ends[1]) "A whole road. But '?' and two known corners must lie on one side of it." else "Those ends are not one straight road. Look right across."; ends = emptyList(); sounds.thud() } } } else if (step <= 2) { if (l.at(p) == told[step - 1]) done() } }
        Canvas(Modifier.fillMaxSize().testTag("map").semantics { shows(Trek(l, m, a, told, goal, known, ::around)); contentDescription = "Three straight roads cross. Going round, their corners are 1 to 6. " + known.sorted().joinToString { "Corner ${it + 1} is ${deg(m.sizes[it])}" } + ". Corner ${goal + 1} is asked." }.finger(
            onDown = { p -> if (step < 0) { val c = l.at(p); state[0] = if (c != null && c in given) 4 else 0; state[1] = c ?: -1; state[2] = held; return@finger c != null }; val k = track ?: return@finger false; val i = k.near(p); if (far < 0.05f) { back = i > k.points.size / 2; state[0] = if (k.off(p) < 34 * u && (if (back) k.points.size - 1 - i else i) < k.points.size / 4) 1 else 2 } else state[0] = if (k.off(p) < 40 * u) 1 else 2
                if (state[0] == 2 && plain && step == 0 && endOf(p) != null) state[0] = 3; true },
            onMove = { p, _ -> if (state[0] == 4) { drag = p; held = state[1]; return@finger }; val k = track; if (state[0] == 1 && k != null && k.off(p) < 40 * u) { val i = k.near(p); val x = (if (back) k.points.size - 1 - i else i) / (k.points.size - 1f); if (x > far && x < far + 0.22f) { if ((x * 6).toInt() != (far * 6).toInt()) buzz(); far = x }; if (far > 0.93f) { state[0] = 0; done() } } },
            onUp = { p, tapped -> if (step < 0) { drag = null; if (tapped) { held = state[2]; tap(p) } else if (state[0] == 4) carry(state[1], l.at(p)); state[0] = 0; return@finger }
                if (tapped) tap(p) else if (state[0] == 3) missed = "Not that one. '?' and two known corners must lie on one side of it." else if (state[0] == 2) missed = if (step == 0) (if (plain) "Start at an end of a road, and follow it to its other end." else "Start at an end that glows, and go to the other.") else "Follow the glowing arc of the corner."; if (state[0] == 1 && far < 0.3f) far = 0f; state[0] = 0 })) {
            country(l.u); val g = Map4.ground; val pulse = sin(glow.value * 2.6f)
            for ((p, q) in l.pairs) drawLine(Map4.edge, l.tip(p), l.tip(q), 25 * u, StrokeCap.Round); for ((p, q) in l.pairs) drawLine(Map4.road, l.tip(p), l.tip(q), 20 * u, StrokeCap.Round)
            if (step >= 1) { val from = l.dir(a); wedge(l.c, 96 * u, from, 180.0 * arc.value, Map4.trail.copy(alpha = 0.13f)); arcLine(l.c, 96 * u, from, 180.0 * arc.value, Map4.trail, 3 * u) }
            for (i in told.take((step - 1).coerceAtLeast(0))) { wedge(l.c, 96 * u, l.dir(i), l.open(i), Map4.edge.copy(alpha = 0.55f)); var x = l.dir(i) + 5; while (x < l.dir(i) + l.open(i) - 2) { drawLine(Color.White.copy(alpha = 0.7f), l.c + ray(x) * (40 * u), l.c + ray(x) * (94 * u), 1.4f * u); x += 9 } }
            said?.let { cloth(l.c, 96 * u, u, l.dir(goal), l.open(goal), it.toDouble(), Map4.trail.copy(alpha = 0.45f), lay.value, Color(0xFFB02A2A)) }
            val k = track; if (k != null) { val top = k.points.size - 1; if (!(plain && step == 0)) { path4(k.points, top, false, Map4.trail.copy(alpha = 0.22f + 0.08f * pulse), 13 * u); for (i in 0..top step top) { val e = k.points[i]; drawCircle(Map4.trail.copy(alpha = 0.25f), (15 + 2 * pulse) * u, e); drawCircle(Color.White, 9 * u, e); drawCircle(Map4.trail, 6.5f * u, e) } }; val upto = (far * top).roundToInt(); if (upto > 0) { path4(k.points, upto, back, Map4.trail, 9 * u); val e = k.points[if (back) top - upto else upto]; drawCircle(Color.White, 11 * u, e); drawCircle(Map4.trail, 8 * u, e) } }
            for (e in ends) { drawCircle(Color.White, 12 * u, l.tip(e)); drawCircle(Map4.trail, 9 * u, l.tip(e)) }
            if (step < 0 && held >= 0) wedge(l.c, 96 * u, l.dir(held), l.open(held), Map4.told.copy(alpha = 0.22f))
            for (i in known) told(l, i, g, set, deg(m.sizes[i]), 20f); number(l, goal, set, if (said != null) deg(n) else "?", 23f, Color.White, Map4.trail)
            drag?.let { if (held >= 0) tag(set, deg(m.sizes[held]), it - Offset(0f, 34 * d), 22f, Color.White, Map4.told) } }
        if (step < 0) Here { for (i in 0..5) QuietSpot("Corner ${i + 1}, " + (if (i in given) deg(m.sizes[i]) else if (i == goal) "asked" else "empty") + if (i == held) ", held" else "", l.seat(set.box("90°", 20f, d), i), 48.dp) { touch(i) } }
        else if (step == 0) Here { for (e in 0..5) QuietSpot("Road end ${e + 1}" + if (!plain && (e == a || e == b)) ", glowing" else "", l.tip(e), 48.dp) { tap(l.tip(e)) } } else if (step <= 2) Here { val i = told[step - 1]; QuietSpot("Corner of ${deg(m.sizes[i])}, the corner to follow", l.seat(set.box("90°", 20f, d), i), 48.dp) { done() } } } }
/** The first [upto] steps of a track, from its other end when it is walked [back]. */
private fun DrawScope.path4(ps: List<Offset>, upto: Int, back: Boolean, color: Color, w: Float) { val p = scrap; p.rewind(); for (i in 0..upto) { val o = ps[if (back) ps.size - 1 - i else i]; if (i == 0) p.moveTo(o.x, o.y) else p.lineTo(o.x, o.y) }; drawPath(p, color, style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
private val TREES = listOf(Triple(0.07f, 0.09f, 9f), Triple(0.13f, 0.15f, 7f), Triple(0.93f, 0.12f, 9f), Triple(0.86f, 0.06f, 6.5f), Triple(0.95f, 0.74f, 8f), Triple(0.05f, 0.62f, 7f))
/** Fields, a river and trees, all well away from the numbers. */
private fun DrawScope.country(u: Float) { val w = size.width; val h = size.height; val p = scrap; p.rewind(); p.moveTo(-5f, h * 0.86f); p.cubicTo(w * 0.22f, h * 0.70f, w * 0.30f, h * 1.02f, w * 0.62f, h * 0.94f); p.cubicTo(w * 0.82f, h * 0.89f, w * 0.9f, h * 1.02f, w + 5f, h * 0.92f); drawPath(p, Color(0xFF9CCBE0), style = Stroke(11 * u, cap = StrokeCap.Round))
    for ((x, y, r) in TREES) { val c = Offset(w * x, h * y); drawOval(Color(0x22000000), c + Offset(-r * u, r * 0.5f * u), Size(2.4f * r * u, r * u)); drawCircle(Color(0xFF7BA85C), r * u, c); drawCircle(Color(0xFF93BD70), r * 0.6f * u, c - Offset(r * 0.25f * u, r * 0.25f * u)) } }
