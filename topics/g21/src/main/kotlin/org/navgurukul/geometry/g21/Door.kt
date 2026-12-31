package org.navgurukul.geometry.g21

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// How low a door? A heavy slab is tipped from edge to edge, and a beam comes down until it touches.

private val ROOM = down(Color(0xFFDCE8E4), Color(0xFFF4EFE2), Color(0xFFE6DAC3))
internal const val SHORT = 0; internal const val MID = 1; internal const val LONG = 2

/** The slab on its edge [i], rolling to the next one by [k]; the beam at [beam]; the chalk mark that was bet. */
internal class Works(val slab: Slab, start: Int) {
    var i by mutableIntStateOf(start); var k by mutableFloatStateOf(0f); var rolling by mutableStateOf(false); var back by mutableStateOf(false)
    val top = 206.0; var beam by mutableDoubleStateOf(top); var falling by mutableStateOf(false); var chalk by mutableDoubleStateOf(20.0); var bet by mutableStateOf(false)
    /** The stick that was taken out, and how far it has swung upright. */
    var stick by mutableStateOf(""); var stand by mutableFloatStateOf(0f)
    val door get() = slab.door(i); val down get() = same(beam, door); val seen = mutableStateListOf<Int>()
    fun ps(): List<P> { val p = slab.on(i); if (k <= 0f) return p; val c = p[1]; val turn = -(180 - angle(p[0], p[1], p[2])) * ease(k); return p.map { spin(it, c, turn) } }
    fun lines(): List<Pair<String, P>> { val p = slab.on(i); val t = p[2]; return listOf("square" to P(t.x, 0.0), "middle" to P(p[1].x / 2, 0.0), "side" to if (abs(t.x - p[0].x) < abs(t.x - p[1].x)) p[0] else p[1]) }
    fun next() { if (rolling) return; rolling = true; back = false; beam = top; falling = false; bet = false; stick = ""; stand = 0f }
}

@Composable
internal fun DoorWay(stage: Stage) { var at by remember { mutableIntStateOf(0) }; val last = remember { Make.of(if (stage.depth >= 3) Make.BACK else Make.HEIGHT, stage.rng, stage.world) }
    if (at == 0) Doors(stage) { at = 1 } else AskView(stage, last) { stage.done(Keep.door) } }

/** Depth 1 begins with the lowest door; depth 2 on the short edge, whose tip hangs outside; depth 3 asks which edge has the lowest door, and then works the others out before the beam comes. */
@Composable
private fun Doors(stage: Stage, onDone: () -> Unit) { val z = remember { Works(Slab.ONE, if (stage.depth == 2) SHORT else if (stage.depth == 1) LONG else MID) }; var step by remember { mutableStateOf(if (stage.depth == 1) "bet" else if (stage.depth == 2) "stick" else "which") }; var moved by remember { mutableStateOf(false) }; var typed by remember { mutableStateOf("") }; var said by remember { mutableStateOf<String?>(null) }; var goal by remember { mutableIntStateOf(-1) }; val sounds = LocalSounds.current
    val s = z.slab; val e = nice(s.sides[z.i]); val h = nice(z.door); LaunchedEffect(step, z.i) { if (step in setOf("bet", "stick", "work", "which")) stage.asked() }
    fun heightQ() = Q(Make.HEIGHT, 0.35, "square", mapOf(Bug.MIDDLE to "middle", Bug.SLANT to "side"), Task.Height(s.sides[z.i], z.door, s.on(z.i)[2].x, z.lines().map { Task.Line(it.first, it.second) }), "", "cm", emptyList(), 2)
    fun backQ() = Q(Make.BACK, 0.55, num(z.door), mapOf(Bug.MIDDLE to num(s.middle(z.i)), Bug.SLANT to num(s.sides.filterIndexed { j, _ -> j != z.i }.min())).filterValues { it != num(z.door) }, Task.Back(s.on(z.i), s.sides[z.i], z.door, s.double / 2, null), "", "cm", emptyList(), 3)
    /** A bet by eye: how high the tip stands. Nothing is worked out yet. */
    fun eyeQ() = Q(Make.HEIGHT, 0.15, num(z.door), backQ().bugAnswers, Task.Height(s.sides[z.i], z.door, s.on(z.i)[2].x, z.lines().map { Task.Line(it.first, it.second) }), "", "cm", emptyList(), 2)
    fun look() = lookAt(s.on(z.i))
    fun lower() { val near = stage.estimated(Sense.LENGTH, z.chalk, z.door); stage.answered(eyeQ(), num(z.chalk), near, guess = 0.3, stage = 2, turned = 0.0, look = look()); z.bet = true; z.falling = true; step = "falls"; sounds.pop() }
    /** The edge that was chosen for the lowest door: the slab goes over until it stands there, and the beam follows. */
    fun choose(j: Int) { if (step != "which") return; goal = j; val low = (0..2).minByOrNull { s.door(it) }!!; stage.answered(Q(Make.BACK, 0.40, num(s.sides[low]), emptyMap(), Task.Back(s.on(z.i), s.sides[z.i], z.door, s.double / 2, null), "", "cm", emptyList(), 2), num(s.sides[j]), j == low, guess = 0.33, stage = 2, turned = 0.0, look = look()); if (z.i == j) { z.falling = true; step = "falls" } else { z.next(); step = "over" } }
    /** What comes when the slab lies on a new edge. */
    fun landed() { if (step == "over") { if (z.i == goal) { z.falling = true; step = "falls" } else z.next(); return }; moved = false; typed = ""; said = null; z.chalk = 20.0; step = if (stage.depth == 3 || z.seen.size >= 2) "work" else if (z.i == SHORT) "stick" else "bet" }
    val sum = z.seen.joinToString("   ") { "${nice(s.sides[it])} × ${nice(s.door(it))}" }
    val say = when (step) {
        "bet" -> if (z.seen.isEmpty()) "How 'low' can a door be, and still let this slab 'through' as it stands?" else "Now it stands on its '$e' edge. How 'low' can this door be?"
        "which" -> "On which edge must the slab stand, to go through the 'lowest' door?"
        "over" -> "Over it goes, onto its '${nice(s.sides[goal])}' edge."
        "stick" -> "On its '$e' edge, which line is as long as the 'door' is high?"
        "falls" -> "The beam comes down…"
        "roll" -> "Over it goes, onto its next 'edge'."
        "down" -> when (z.stick) { "" -> if (goal >= 0) "It touches at '$h cm'. The others will show if any door is 'lower'." else "It touches at '$h cm': as high as the 'tip' is above the floor."; "square" -> "Yes: '$h cm', straight down. It is 'outside', and still the 'height'."; "middle" -> "That line is '${nice(Math.round(s.middle(z.i)).toDouble())}', and it leans. The beam came down to '$h'."; else -> "That edge is '${nice(s.sides.filterIndexed { j, _ -> j != z.i }.min())}', and it leans. The beam came down to '$h'." }
        "work" -> if (z.seen.size == 1) "'${nice(s.sides[z.seen[0]])} × ${nice(s.door(z.seen[0]))}' covers the slab twice. On its '$e' edge, how 'high' is the door?" else "One slab, two sums, one answer. On its '$e' edge, how 'high' is the door?"
        "worked" -> if (said == num(z.door)) "It touches at '$h cm', as you said." else "It touches at '$h cm'. You said $said. Edge × 'door' is ${nice(s.double)} every time."
        else -> if (goal >= 0) "Edge × 'door' is always '${nice(s.double)}'. So the 'longest' edge has the lowest door." else "Edge × 'door' is '${nice(s.double)}' all three times. That is 'twice' the slab." }
    Place(say, ROOM, high = 130, pad = { when (step) {
        "bet" -> { Reach { Pick("Down 5", enabled = z.chalk > 10) { z.chalk -= 5; moved = true }; Sum("${nice(z.chalk)} cm"); Pick("Up 5", enabled = z.chalk < z.top - 5) { z.chalk += 5; moved = true } }; Go("Let the beam down", moved) { lower() } }
        "which" -> Reach { for (j in 0..2) Pick("On ${nice(s.sides[j])}") { choose(j) } }
        "stick" -> { Tell("Tap one of the three lines.", style = org.navgurukul.geometry.kit.sans(17.sp, Hue.ink)) }
        "down", "worked" -> { Reach { for (j in z.seen) Sum("${nice(s.sides[j])} × ${nice(s.door(j))} = '${nice(s.double)}'", size = 15) }; Go(if (z.seen.size < 3) "Tip it over" else "Go on") { if (z.seen.size < 3) { z.next(); step = "roll" } else step = "end" } }
        "roll" -> Pick("Tip it over") { if (!z.rolling) z.next() }
        "work" -> { if (sum.isNotEmpty() && z.seen.size > 1) Sum(z.seen.joinToString("  =  ") { "${nice(s.sides[it])} × ${nice(s.door(it))}" } + "  =  '${nice(s.double)}'", size = 15); Keys(typed, { typed = it }, "cm") { t -> said = t; stage.answered(backQ().heard(t), t, right(t, num(z.door)), stage = 3, turned = 0.0, look = look()); z.falling = true; step = "falls" } }
        "end" -> { Sum(listOf(LONG, MID, SHORT).joinToString(" = ") { "${nice(s.sides[it])} × ${nice(s.door(it))}" }, size = 16); Go("Go on", onClick = onDone) } } }) {
        SlabScene(stage.still, z, step, chalk = step == "bet", sticks = step == "stick", every = step == "which", onEdge = { choose(it) }, onMoved = { moved = true }, onLanded = { landed() }, onStick = { id -> z.stick = id; stage.answered(heightQ(), id, guess = 0.33, stage = 2, turned = 0.0, look = look()); z.falling = true; step = "falls" }) { if (z.i !in z.seen) z.seen += z.i; step = if (said != null) "worked" else "down"; if (said == null || said == num(z.door)) sounds.good() } } }

private val stone = Path(); private val vein = Path()
/** Pale marble with grey veins that turn with it. */
internal fun DrawScope.marble(v: V, ps: List<P>, u: Float) { stone.lay(v, ps); sheet(stone, u, Color(0xFFF7F4EF), Color(0xFF8C8478), 0.2f, 3f); val (a, b, c) = ps; fun at(p: Double, q: Double) = v.at(a * (1 - p - q) + b * p + c * q)
    clipPath(stone) { for ((k, z) in listOf(0.12 to 0.55, 0.35 to 0.30, 0.62 to 0.7, 0.8 to 0.2).withIndex()) { vein.rewind(); for (j in 0..10) { val x = j / 10.0; val y = z.first + 0.06 * sin(x * 7 + k) + (z.second - z.first) * x; val p = at(y * (1 - x * 0.7), x * 0.95); if (j == 0) vein.moveTo(p.x, p.y) else vein.lineTo(p.x, p.y) }; drawPath(vein, Color(0xFFB9B2A6).copy(alpha = 0.6f), style = Stroke((if (k % 2 == 0) 2.2f else 1.2f) * u)) } } }

/** A window with a round top and morning in it; [foot] is the middle of its sill. */
private fun DrawScope.arch(foot: Offset, wide: Float, tall: Float, u: Float) { vein.rewind(); val l = foot.x - wide / 2; val r = foot.x + wide / 2; val s = foot.y - tall + wide / 2; vein.moveTo(l, foot.y); vein.lineTo(l, s); vein.cubicTo(l, s - wide * 0.66f, r, s - wide * 0.66f, r, s); vein.lineTo(r, foot.y); vein.close(); drawPath(vein, Color(0xFFBFE2EE)); clipPath(vein) { drawCircle(Color(0xFFFFF0C2), wide * 0.2f, Offset(foot.x + wide * 0.18f, s)); drawOval(Color(0xFF9CC4A4), Offset(l - wide * 0.2f, foot.y - tall * 0.22f), Size(wide * 1.1f, tall * 0.5f)); drawOval(Color(0xFF7FAE88), Offset(foot.x - wide * 0.1f, foot.y - tall * 0.16f), Size(wide, tall * 0.4f)) }; drawPath(vein, Color(0xFF8A7A62), style = Stroke(4 * u)); drawLine(Color(0xFF8A7A62), Offset(foot.x, foot.y), Offset(foot.x, s - wide * 0.48f), 2.6f * u); drawLine(Color(0xFF8A7A62), Offset(l, s), Offset(r, s), 2.6f * u); drawRect(Color(0xFFC9B79B), Offset(l - 8 * u, foot.y), Size(wide + 16 * u, 6 * u)) }

@Composable
private fun BoxWithConstraintsScope.SlabScene(still: Boolean, z: Works, step: Any?, chalk: Boolean, sticks: Boolean, onMoved: () -> Unit, onLanded: () -> Unit, onStick: (String) -> Unit, every: Boolean = false, onEdge: (Int) -> Unit = {}, onDown: () -> Unit) {
    val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val dashes = remember(d) { Dashes(d) }; val sounds = LocalSounds.current; val buzz = rememberBuzz()
    val u = min((w - 84 * d) / 215f, (h - 54 * d) / z.top.toFloat()); val floor = h - 34 * d
    val awake = rememberAwake(); val t by rememberFrames(true, awake) { dt ->
        if (z.rolling) { z.k = if (still) 1f else if (z.back) max(0f, z.k - dt / 0.5f) else min(1f, z.k + dt / 0.9f); if (z.k >= 1f) { z.i = (z.i + 1) % 3; z.k = 0f; z.rolling = false; sounds.thud(); buzz(); onLanded() } else if (z.back && z.k <= 0f) z.rolling = false }
        if (z.falling) { z.beam = if (still) z.door else max(z.door, z.beam - dt * (90 + (z.top - z.beam) * 1.6)); if (z.beam <= z.door) { z.beam = z.door; z.falling = false; sounds.thud(); buzz(); onDown() } }
        if (z.stick.isNotEmpty() && z.down) z.stand = if (still) 1f else min(1f, z.stand + dt / 0.8f) }
    // The slab stays in the middle of the doorway while it rolls.
    fun mid(ps: List<P>) = (ps.minOf { it.x } + ps.maxOf { it.x }) / 2
    val ps = z.ps(); val at = if (z.k <= 0f) mid(ps) else { val p = z.slab.on(z.i); val q = p.let { o -> val c = o[1]; val turn = -(180 - angle(o[0], o[1], o[2])); o.map { spin(it, c, turn) } }; mid(p) + (mid(q) - mid(p)) * ease(z.k) }
    val v = V(Offset(w / 2 - (at * u).toFloat(), floor), u); val x0 = w / 2 - 107.5f * u - 4 * d; val x1 = w / 2 + 107.5f * u + 4 * d; val grab = remember { doubleArrayOf(0.0, 0.0) }
    val says = "A three-sided slab of stone stands on its ${nice(z.slab.sides[z.i])} centimetre edge under a beam." + if (chalk) " The chalk mark is at ${nice(z.chalk)}." else ""
    Canvas(Modifier.fillMaxSize().testTag("slab").wakes(awake).semantics { contentDescription = says }.fingerFor(step, onDown = { p -> grab[0] = (if (chalk) p.y else p.x).toDouble(); grab[1] = z.chalk; chalk || every || step == "roll" && !z.rolling },
        onMove = { p, _ -> if (every) Unit else if (chalk) { val n = (Math.round((grab[1] + (grab[0] - p.y) / u) / 2) * 2.0).coerceIn(6.0, z.top - 4); if (n != z.chalk) { z.chalk = n; sounds.note(220 + 2 * n, 30, 0.06f); onMoved() } } else if (!z.rolling) z.k = ((p.x - grab[0]) / (170 * d)).toFloat().coerceIn(0f, 0.98f) },
        onUp = { p, tapped -> if (every) { val o = z.slab.on(z.i); val q = v.back(p); (0..2).minByOrNull { org.navgurukul.geometry.core.geo.gapToPiece(q, o[it], o[(it + 1) % 3]) }?.let { if (tapped && org.navgurukul.geometry.core.geo.gapToPiece(q, o[it], o[(it + 1) % 3]) * u < 40 * d) onEdge((z.i + it) % 3) } } else if (chalk) { if (tapped) { z.chalk = (Math.round((floor - p.y) / u / 2) * 2.0).coerceIn(6.0, z.top - 4); onMoved() } } else if (!z.rolling && z.k > 0f) { if (z.k > 0.3f) z.next() else { z.back = true; z.rolling = true } } })) {
        // A lime-washed wall and a stone floor.
        drawRect(Color(0xFFCFC2AA), Offset(0f, floor), Size(w, h - floor)); drawRect(Color(0xFFA89878), Offset(0f, floor), Size(w, 3 * d)); for (k in 0..6) drawLine(Color(0xFFB9AA8C), Offset(w * k / 6f + 10 * d, floor + 3 * d), Offset(w * k / 6f - 8 * d, h), 1.4f * d)
        val head = floor - (z.top * u).toFloat() - 12 * d; if (head > 110 * d) { val s = head - 44 * d; val k = min(s, 150 * d); arch(Offset(w / 2, head - 22 * d), k * 0.72f, k, d) }; drawRect(Color(0xFF7A4A2A), Offset(0f, 0f), Size(w, 9 * d)); drawRect(Color(0xFFA56B3F), Offset(0f, 0f), Size(w, 4 * d)); for (x in listOf(x0 + 22 * d, x1 - 22 * d)) { drawCircle(Color(0xFF5B4636), 9 * d, Offset(x, 14 * d)); drawCircle(Color(0xFFC9B79B), 4 * d, Offset(x, 14 * d)) }
        val yb = floor - (z.beam * u).toFloat(); drawRect(Color(0xFF6F8F95).copy(alpha = 0.16f), Offset(x0, yb), Size(x1 - x0, floor - yb))
        for (x in listOf(x0 - 13 * d, x1)) { drawRect(Color(0xFF7A4A2A), Offset(x, floor - (z.top * u).toFloat() - 12 * d), Size(13 * d, (z.top * u).toFloat() + 12 * d)); drawRect(Color(0xFFA56B3F), Offset(x + 2 * d, floor - (z.top * u).toFloat() - 12 * d), Size(4 * d, (z.top * u).toFloat() + 12 * d)) }
        val on = z.slab.on(z.i); val tip = on[2]
        if (sticks) for ((_, p) in z.lines()) drawLine(Color.White.copy(alpha = 0.95f), v.at(tip), v.at(p), 6 * d, StrokeCap.Round)
        marble(v, ps, d)
        if (z.k <= 0f) { val a = v.at(on[0]); val b = v.at(on[1]); drawLine(Hue.along, a, b, 5 * d, StrokeCap.Round); label(set, "${nice(z.slab.sides[z.i])} cm", mix(a, b, 0.5f) + Offset(0f, 17 * d), d, Hue.along)
            if (every) { val mid = v.at((on[0] + on[1] + on[2]) * (1 / 3.0)); for (j in 1..2) { val m = mix(v.at(on[j]), v.at(on[(j + 1) % 3]), 0.5f); val o = m - mid; val e = v.at(on[(j + 1) % 3]) - v.at(on[j]); val n = Offset(-e.y, e.x).let { it / it.getDistance() }.let { if (it.x * o.x + it.y * o.y < 0) it * -1f else it }; label(set, "${nice(z.slab.sides[(z.i + j) % 3])} cm", m + n * (20 * d), d, Hue.along) } }
            if (sticks) { if (overhang(on[1].x, tip.x) > 0) drawLine(Hue.ink.copy(alpha = 0.45f), v.at(if (tip.x > on[1].x) on[1].x else 0.0, 0.0), v.at(tip.x, 0.0), 1.6f * d, pathEffect = dashes.fine); for ((id, p) in z.lines()) drawLine(Hue.deep, v.at(tip), v.at(p), 3 * d, pathEffect = dashes.fine) }
            else if (z.down) { squareOn(v, tip, P(tip.x, 0.0), P(if (tip.x > on[1].x / 2) -1.0 else 1.0, 0.0), d, dashes); label(set, "${nice(z.door)}", v.at(tip.x, z.door * 0.5) + Offset((if (overhang(on[1].x, tip.x) > 0 && tip.x > 0) 22 else -20) * d, 0f), d, Hue.up)
                // The stick that was chosen stands up beside the door, to be held against it.
                if (z.stick.isNotEmpty() && z.stick != "square") { val p = z.lines().first { it.first == z.stick }.second; val far = tip far p; val q = spin(tip, p, (90 - (tip - p).dir) * ease(z.stand)); drawLine(Color.White, v.at(p), v.at(q), 6 * d, StrokeCap.Round); drawLine(Hue.deep, v.at(p), v.at(q), 3.4f * d, StrokeCap.Round); if (z.stand > 0.6f) label(set, nice(Math.round(far).toDouble()), v.at(q) + Offset(-4 * d, -12 * d), d, Hue.deep) } } }
        // The beam on its two ropes.
        for (x in listOf(x0 + 22 * d, x1 - 22 * d)) drawLine(Color(0xFF9A7B4F), Offset(x, 0f), Offset(x, yb - 12 * d), 2.4f * d); drawRoundRect(Color(0xFF6B3E20), Offset(x0 - 4 * d, yb - 15 * d), Size(x1 - x0 + 8 * d, 15 * d), CornerRadius(3 * d)); drawRoundRect(Color(0xFFB9783F), Offset(x0 - 4 * d, yb - 15 * d), Size(x1 - x0 + 8 * d, 9 * d), CornerRadius(3 * d)); for (k in 0..3) drawLine(Color(0xFF8A5428), Offset(x0 + (20 + k * 60) * d, yb - 11 * d), Offset(x0 + (52 + k * 60) * d, yb - 11 * d), 1.2f * d)
        if (chalk || z.bet) { val y = floor - (z.chalk * u).toFloat(); drawLine(Color.White, Offset(x0, y), Offset(x1, y), 4 * d); drawLine(Hue.up.copy(alpha = if (chalk) 1f else 0.6f), Offset(x0, y), Offset(x1, y), 2 * d, pathEffect = dashes.long); if (chalk) { grip(Offset(x1 + 2 * d, y), Offset(0f, 1f), d, Hue.up, 0.5f + 0.5f * sin(t * 3)); label(set, "${nice(z.chalk)} cm", Offset(x0 + 34 * d, y - 13 * d), d, Hue.up) } else label(set, "your ${nice(z.chalk)}", Offset(x0 + 36 * d, y + (if (abs(z.chalk - z.beam) * u < 24 * d) (if (z.chalk > z.beam) -26 else 14) else -12) * d), d, Hue.up, size = 14f) }
        if (z.down && z.k <= 0f && !z.rolling) label(set, "door ${nice(z.door)} cm", Offset(x1 - 46 * d, yb - 26 * d), d, Hue.up) }
    if (sticks && z.k <= 0f) { val tip = z.slab.on(z.i)[2]; for ((id, p) in z.lines()) Spot(when (id) { "square" -> "The line straight down to the floor"; "middle" -> "The line to the middle of the edge"; else -> "The line along the side" }, v.at(p + (tip - p) * (if (id == "square") 0.45 else if (id == "middle") 0.25 else 0.4))) { sounds.pop(); onStick(id) } }
}

/** `middle-line`: the stick to the middle against the stick straight down. */
@Composable
internal fun BeamFix(stage: Stage, onDone: () -> Unit) { val z = remember { Works(Slab.ONE, SHORT).also { it.stick = "middle" } }; var step by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current
    val say = when (step) { 0 -> "Is this stick as long as the 'door' is high? Lower the beam."; 1 -> "The beam comes down…"; 2 -> "The beam stopped at '120'. This stick leans, and is '173' long."; else -> "Straight down, 'square-on': that is the 'height', even 'outside' the slab." }
    Place(say, ROOM, high = 130, pad = { when (step) { 0 -> Go("Lower the beam") { z.falling = true; step = 1; sounds.pop() }; 2 -> Go("Then what is 120?") { z.stick = "square"; step = 3; sounds.good() }; 3 -> { Sum("'120 cm' high on the '70 cm' edge", size = 16); Go("Go on", onClick = onDone) }; else -> {} } }) {
        SlabScene(stage.still, z, step, chalk = false, sticks = false, onMoved = {}, onLanded = {}, onStick = {}) { step = 2 }; if (step <= 1) MiddleStick(z) } }
@Composable
private fun BoxWithConstraintsScope.MiddleStick(z: Works) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val u = min((w - 84 * d) / 215f, (h - 54 * d) / z.top.toFloat()); val on = z.slab.on(z.i); val v = V(Offset(w / 2 - ((on.minOf { it.x } + on.maxOf { it.x }) / 2 * u).toFloat(), h - 34 * d), u)
    Canvas(Modifier.fillMaxSize()) { val a = v.at(35.0, 0.0); val b = v.at(on[2]); drawLine(Color.White, a, b, 6 * d, StrokeCap.Round); drawLine(Hue.deep, a, b, 3.4f * d, StrokeCap.Round); drawCircle(Hue.deep, 5 * d, a) } }
