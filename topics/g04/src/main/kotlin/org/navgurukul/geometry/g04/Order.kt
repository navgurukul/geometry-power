package org.navgurukul.geometry.g04

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.SketchPad
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberSketch
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

private val FLOOR get() = Skin.RANGOLI.ground.sky
private val WHITE = Color(0xFFFFF7EC); private val PETALS = listOf(Color(0xFFFFC44D), Color(0xFFFF7FA8), Color(0xFF7FE0C0), Color(0xFF8FC6FF))
private enum class Job { SIXTY, SQUARE, LIST, WRITE }

/** Orders for a floor of red earth: two straight lines of white powder, with the corners somebody asked for. Some orders can be filled, and some never can. */
@Composable
internal fun OrderWay(stage: Stage) { val jobs = remember { if (stage.depth <= 1) listOf(Job.SIXTY, Job.SQUARE, Job.WRITE) else if (stage.depth == 2) listOf(Job.SQUARE, Job.LIST, Job.WRITE) else listOf(Job.LIST, Job.SQUARE, Job.WRITE) }; var i by remember { mutableIntStateOf(0) }; var last by remember { mutableStateOf(crossing(60)) }
    if (i >= jobs.size) LaunchedEffect(Unit) { stage.done(keep(last)) } else key(i) { when (jobs[i]) { Job.LIST -> ListJob(stage) { i++ }; Job.WRITE -> WriteJob(stage) { last = it; i++ }; else -> Powder(stage, jobs[i] == Job.SQUARE) { i++ } } } }

/** How many degrees off may still be called near, however unsure the learner's eye is said to be. */
internal const val NEAR = 8
/** Two lines of powder through one point, with whatever grows in the corners. */
private fun DrawScope.floor(c: Offset, u: Float, dirs: List<Double>, arms: List<Float>, bloom: Float, colors: List<Color> = PETALS) { for (i in dirs.indices) { val a = dirs[i]; val by = (dirs[(i + 1) % dirs.size] - a).mod(360.0); if (bloom > 0f) { wedge(c, 62 * u * bloom, a, by, colors[i % 4].copy(alpha = 0.55f)); val n = maxOf(1, (by / 22).roundToInt()); for (k in 0 until n) { val e = a + by * (k + 0.5) / n; drawCircle(colors[i % 4], 6.5f * u * bloom, c + ray(e) * (74 * u * bloom)); drawCircle(WHITE, 2.2f * u * bloom, c + ray(e) * (74 * u * bloom)) } } }
    for (i in dirs.indices) powder(c, c + ray(dirs[i]) * arms[i], u); drawCircle(WHITE, 5 * u, c) }

/** Draw two lines yourself. First by eye, near 60°; then the order nobody can fill: exactly one square corner. */
@Composable
private fun Powder(stage: Stage, square: Boolean, next: () -> Unit) { val sketch = rememberSketch(); val set = rememberGeo(); val sounds = LocalSounds.current; var x by remember { mutableStateOf<Cross?>(null) }; var open by remember { mutableIntStateOf(0) }; var note by remember { mutableStateOf<String?>(null) }; var said by remember { mutableStateOf(false) }; var near by remember { mutableStateOf(false) }; var eye by remember { mutableIntStateOf(0) }; var made by remember { mutableIntStateOf(0) }; var seen by remember { mutableStateOf(false) }; val bloom = remember { Animatable(0f) }
    LaunchedEffect(said, seen) { if (said && (!square || seen)) { if (stage.still) bloom.snapTo(1f) else bloom.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) } }
    LaunchedEffect(Unit) { stage.asked() }; val awake = rememberAwake(); val t = rememberFrames(!stage.still && x == null, awake); val hint = remember { stage.rng.nextInt(20, 70).toDouble() }; var one by remember { mutableStateOf(false) }
    fun lay(c: Cross, by: Double = c.open) { val slack = stage.slack(Sense.ANGLE, 90.0).coerceAtMost(8.0); open = (if (square && abs(by - 90) <= slack) 90 else by.roundToInt()).coerceIn(5, 175); x = c; made++; sounds.pop(); if (square && open == 90) { seen = true; sounds.good() } }
    fun heard() { val s = sketch.strokes; when (ink(s.last())) { Ink.STRAIGHT -> note = null; Ink.SHORT -> { sketch.undo(); note = "That was very short. Draw right across the floor."; return }; Ink.BENT -> { sketch.undo(); note = "That one bends. Make it one straight pull."; return } }
        if (s.size >= 2) { val c = cross(s[s.size - 2], s.last()); if (c == null) { sketch.undo(); note = "Let the second line run right across the first." } else lay(c) }; one = s.size == 1 }
    fun turn(by: Int) { val c = x ?: return; open = (open + by).let { if (by > 0) (it / 5) * 5 else ((it + 4) / 5) * 5 }.coerceIn(5, 175); if (square && open == 90) { seen = true; sounds.good() } else sounds.note(260.0 + open, 90, 0.15f); made++; x = c }
    val z = listOf(open, 180 - open, open, 180 - open); val squares = if (open == 90) 4 else 0; val best = if (open <= 90) open else 180 - open
    // Lines the app laid are nobody's guess yet: a hand must have been on them.
    val mine = made > 1 || sketch.strokes.isNotEmpty()
    val say = when { x == null -> (if (square) "Make exactly one square corner." else "Make one corner of about 60°.").let { Told(if (one || note != null) it else "$it Draw two straight lines that cross.", note ?: if (one) "Now draw the second line across it." else null) }; !square && !said -> Told(if (mine) "Is one of these corners about 60°? You may still turn a line." else "Turn a line until one corner looks like 60° to you."); !square -> Told(if (near) "$eye°, by eye alone. That is near enough." else "By eye that was $eye°. This is how 60° looks.")
        said && seen -> Told("Right, nobody can. One square corner leaves 90° for each neighbour."); said -> Told("Show why: turn a line until one corner is square, and count."); squares == 4 -> Told("That made four square corners at once. Can you keep just one?"); else -> Told("No square corner yet. Turn a line, or say what you think.") }
    val sum = when { !square && said -> "${if (near) best else 60}°, ${180 - (if (near) best else 60)}°, ${if (near) best else 60}°, ${180 - (if (near) best else 60)}°"; square && said && seen -> "180° − 90° = 90°"; else -> null }
    Shore(say.say, FLOOR, Modifier.wakes(awake), more = say.more, foot = 112.dp, pad = { if (x == null) Card("Lay two lines for me", size = 15f) { val a = stage.turnFor(crossing(40), 0); lay(Cross(org.navgurukul.geometry.core.geo.P.O, a, a + 40, List(4) { 118.0 })) } else if (sum != null) { Sum(sum); Go("Go on", onClick = next) }
        else { Bar { Card("↻ 5°", says = "Turn a line back 5°") { turn(-5) }; Card("↺ 5°", says = "Turn a line on 5°") { turn(5) }; Card("Rub out", size = 15f) { x = null; one = false; sketch.clear() } }
            if (!square) Go("Yes, about 60°", mine) { said = true; eye = best; near = stage.estimated(Sense.ANGLE, best.toDouble(), 60.0) && abs(best - 60) <= NEAR; if (near) sounds.good() else { sounds.thud(); val c = x!!; x = c; open = 60 } } else if (!said) Bar { Card("It can't be made") { said = true; if (seen) sounds.good() } } } }) { w, h ->
        val dens = LocalDensity.current; val d = dens.density; val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val u = fitU(W, H, 150f, d)
        val c = x; if (c == null) SketchPad({ heard() }, Modifier.fillMaxSize(), sketch, tidy = false, color = WHITE, width = 5.dp, says = "The floor. Draw a straight line with a finger.", onEmpty = { one = false; note = null }, under = { dots(d); if (!one) { val e = ray(hint) * (112 * u); val m = Offset(size.width / 2, size.height / 2); val k = if (stage.still) 0.7f else ((t.value * 0.42f) % 1.3f).coerceAtMost(1f); drawLine(WHITE.copy(alpha = 0.22f), m - e, m + e, 5 * u, StrokeCap.Round, dashed(2 * u, 11 * u)); val f = mix(m - e, m + e, k); powder(m - e, f, u * 0.8f, WHITE.copy(alpha = 0.5f)); drawCircle(WHITE.copy(alpha = 0.25f), 17 * u, f); drawCircle(WHITE.copy(alpha = 0.7f), 8 * u, f) } })
        else { val mid = Offset(W / 2, H / 2); val from = if (sketch.strokes.isEmpty()) mid else Offset((c.at.x * d).toFloat(), H - (c.at.y * d).toFloat()); val slide = remember(c) { Animatable(0f) }; LaunchedEffect(c) { if (stage.still) slide.snapTo(1f) else slide.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }; val turning = rememberTaut(open.toDouble(), stage.still, c); LaunchedEffect(open) { if (turning.goal != open.toDouble()) turning.to(open.toDouble(), 0.75f, 400f) }
            Canvas(Modifier.fillMaxSize().testTag("floor").semantics { contentDescription = if (said || square) "Four corners: ${z.joinToString { deg(it) }}" else "Two lines of powder that cross" }) { dots(d); val k = slide.value; val at = mix(from, mid, k); val a = c.one; val o = turning.at; val dirs = listOf(a, a + o, a + 180, a + 180 + o); val arms = c.arms.map { (it * d).toFloat().let { r -> r + (min(maxOf(r, 84 * u), 138 * u) - r) * k } }
                floor(at, u, dirs, arms, bloom.value); if (square && open == 90) for (i in 0..3) squareMark(at, dirs[i], dirs[i] + 90, 17 * u, Hue.gold, 3 * u); if (k > 0.9f && (said || square)) for (i in 0..3) { val wide = if (i % 2 == 0) o else 180 - o; val look = dirs[i] + wide / 2; tag(set, deg(z[i]), at + ray(look) * clear(look, wide, set.box(deg(z[i]), 20f, density), 4.5f * u, 50 * u, 116 * u), 20f, Hue.cream, Skin.RANGOLI.ground.patch) } } } } }
private fun DrawScope.dots(d: Float) { val g = 34 * d; var y = (size.height % g) / 2; while (y < size.height) { var x = (size.width % g) / 2; while (x <= size.width) { drawCircle(Color(0x30FFF7EC), 1.7f * d, Offset(x, y)); x += g }; y += g } }

/** Where one number of an order stands: the middle of its corner and how wide that corner is drawn. While nothing is laid, a quarter each. */
private class Seat(val mid: Double, val open: Double) { fun at(c: Offset, u: Float, box: Size) = c + ray(mid) * clear(mid, open, box, 3 * u, 62 * u, 92 * u) }
private val QUARTERS = List(4) { Seat(45.0 + 90 * it, 90.0) }
/** The seats on their way from four quarters to the corners the order really asks for. */
private fun seats(n: List<Int>, k: Float): List<Seat> { var a = 45.0 - n[0] / 2.0; return List(4) { i -> val m = a + n[i] / 2.0; a += n[i]; Seat(mix(45.0 + 90 * i, m, k), mix(90.0, n[i].toDouble(), k)) } }
/** The order on its paper: four numbers round a point, and no lines, for they are what is asked. */
private fun DrawScope.paper(set: GeoSetter, c: Offset, u: Float, nums: List<String>, picked: Collection<Int> = emptyList(), marks: Color = Color(0xFFB5305F), seats: List<Seat> = QUARTERS) { rotate(-2.2f, c) { drawRoundRect(Color(0x44000000), c - Offset(112 * u, 100 * u) + Offset(3 * u, 5 * u), Size(224 * u, 208 * u), CornerRadius(7 * u)); drawRoundRect(Color(0xFFFFF9EA), c - Offset(112 * u, 104 * u), Size(224 * u, 208 * u), CornerRadius(7 * u)); drawCircle(Color(0xFFBF3B3B), 6 * u, c - Offset(0f, 92 * u)) }
    for (i in 0..3) { val s = seats[i]; val gap = s.open * 0.08; if (i in picked) wedge(c, 86 * u, s.mid - s.open / 2 + 2, s.open - 4, marks.copy(alpha = 0.22f)); arcLine(c, 34 * u, s.mid - s.open / 2 + gap, s.open - 2 * gap, Color(0xFFB7A988), 2 * u); tag(set, nums[i], s.at(c, u, set.box(nums[i], 23f, density)), 23f, Hue.ink, Color.Transparent) }; drawCircle(Hue.ink, 4.5f * u, c) }

/** An order of four corners. Some can be drawn with two straight lines and most cannot, and then two neighbours on the paper give it away. */
@Composable
private fun ListJob(stage: Stage, next: () -> Unit) { val o = remember { order4(stage.rng) }; val can = o.makeable; val n = o.asks.map { it!! }; var said by remember { mutableStateOf<Boolean?>(null) }; var picked by remember { mutableStateOf(listOf<Int>()) }; val sounds = LocalSounds.current; val set = rememberGeo(); val bend = remember { Animatable(0f) }
    LaunchedEffect(Unit) { stage.asked() }; LaunchedEffect(said) { if (said == true || said != null && can) { if (stage.still) bend.snapTo(1f) else bend.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) } }
    val two = picked.size == 2; val side = two && abs(picked[0] - picked[1]) != 2; val total = if (two) n[picked[0]] + n[picked[1]] else 0; val found = side && total != 180; val end = found || can && said != null
    val say = when { said == null -> Told("Can two straight lines make these four corners, in this order?"); can -> Told((if (said == true) "Yes, they can. " else "They can. ") + "Any two side by side make 180°."); found -> Told("There it is. Side by side on a straight line must make 180°."); two && !side -> Told("Those two are across from each other. Look at two side by side."); two -> Told("These two are fine together. Try another pair side by side."); said == true -> Told("Laid with those corners, the lines come out bent.", "Tap two side by side that give it away."); else -> Told("Which two corners side by side give it away? Tap them.") }
    Shore(say.say, FLOOR, more = say.more, foot = 112.dp, pad = { if (two && side) Sum("${deg(n[picked[0]])} + ${deg(n[picked[1]])} = ${deg(total)}"); if (said == null) Bar { for ((w, v) in listOf("Yes, they can" to true, "No, never" to false)) Card(w) { said = v; stage.answered(ask(o), if (v) "yes" else "no", guess = 0.5, stage = 3); if (v == can) sounds.good() else sounds.thud() } } else if (can) { Sum("${deg(n[0])} + ${deg(n[1])} = 180°"); Go("Go on", onClick = next) } else if (found) Go("Go on", onClick = next) }) { w, h ->
        val dens = LocalDensity.current; val d = dens.density; val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val u = fitU(W, H, 128f, d); val c = Offset(W / 2, H / 2); fun under(p: Offset): Int { val a = dirOf(p - c); val s = seats(n, bend.value); return (0..3).minBy { kotlin.math.abs(step(s[it].mid, a)) / s[it].open } }
        fun pick(i: Int) { if (said == null || end) return; picked = if (two || i in picked) listOf(i) else picked + i; sounds.note(330.0 + 50 * i, 150, 0.2f) }
        Canvas(Modifier.fillMaxSize().testTag("slip").semantics { shows(o); contentDescription = "An order for four corners, going round: " + n.joinToString { deg(it) } }.finger({ close(it, c, 100 * u) }, onUp = { p, tap -> if (tap) pick(under(p)) })) { dots(d); paper(set, c, u, n.map { deg(it) }, picked, seats = seats(n, bend.value))
            if (bend.value > 0f) { var a = 45.0 - n[0] / 2.0; for (i in 0..3) { powder(c, c + ray(a) * (98 * u * bend.value), u, Color(0xFF9A5B3A)); a += n[i] } } }
        if (said == null || said == false && !can) NotToSize(true)
        if (said != null && !end) Here { for (i in 0..3) QuietSpot("Corner ${i + 1}, ${deg(n[i])}" + if (i in picked) ", chosen" else "", seats(n, bend.value)[i].at(c, u, set.box(deg(n[i]), 23f, d)), 48.dp) { pick(i) } } } }

/** Now the learner writes the order, from one corner, or at depth three from how two of them compare. The powder is laid just as they wrote it, bend and all. */
@Composable
private fun WriteJob(stage: Stage, next: (Meet) -> Unit) { val k = remember { if (stage.depth >= 3) listOf(2, 3, 4, 5, 8).random(stage.rng) else 0 }; val a = remember { if (k > 0) 180 / (k + 1) else made({ it !in 80..100 }) { 5 * stage.rng.nextInt(5, 31) } }; val m = remember { crossing(a) }; val told = if (k == 0) setOf(0) else emptySet(); val order = (0..3).filter { it !in told }; val put = remember { mutableStateMapOf<Int, String>() }; var on by remember { mutableIntStateOf(order[0]) }; var laid by remember { mutableStateOf(false) }; var tries by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current; val set = rememberGeo(); val grow = remember { Animatable(0f) }; val turn = remember { stage.turnFor(m, 0) }
    val vals = (0..3).map { if (it in told) a else put[it]?.toIntOrNull() ?: 0 }; val full = vals.all { it in 1..359 }; val times = k > 0 && maxOf(vals[0], vals[1]) == k * minOf(vals[0], vals[1]); val good = full && Slip4(vals).makeable && (k == 0 || times)
    LaunchedEffect(Unit) { stage.asked() }; LaunchedEffect(laid) { if (!laid) grow.snapTo(0f) else if (stage.still) grow.snapTo(1f) else grow.animateTo(1f, tween(1300, easing = FastOutSlowInEasing)) }
    fun lay() { laid = true; tries++; if (tries == 1) { if (k == 0) { stage.answered(ask4(m, 1), "${vals[1]}", look = lookOf(m, turn, listOf(1)), stage = 2); stage.answered(ask4(m, 2), "${vals[2]}", look = lookOf(m, turn, listOf(2)), stage = 2) } else stage.answered(askTimes(k), roundFrom(vals), stage = 3) }; if (good) sounds.good() else sounds.thud() }
    val gap = 360 - vals.sum(); val bent = (0..3).firstOrNull { vals[it] + vals[(it + 1) % 4] != 180 }
    val say = when { laid && good -> Told("Two straight lines, just as you wrote it."); laid && bent != null -> Told(if (gap > 0) "The powder leaves ${deg(gap)} open, and a line bends." else if (gap < 0) "The corners run ${deg(-gap)} over each other." else "It closes, but the lines come out bent.", "Side by side must make 180°."); laid -> Told("Straight lines, but the wide corner is not ${times(k)} the other."); k > 0 -> Told("One corner is ${times(k)} as wide as its neighbour.", if (tries > 1) "Cut 180° into ${k + 1} equal parts. How big is one?" else "Two straight lines cross. Write all four."); else -> Told("Two straight lines cross, and one corner is ${deg(a)}. Write the other three.", if (tries > 1) "Beside ${deg(a)} goes what is left of 180°." else null) }
    Shore(say.say, FLOOR, more = say.more, foot = 166.dp, pad = { if (laid) { if (good || bent != null) { val b = bent ?: 0; Sum("${deg(vals[b])} + ${deg(vals[(b + 1) % 4])} = ${deg(vals[b] + vals[(b + 1) % 4])}") }; Go(if (good) "Go on" else "Change it") { if (good) next(Meet(vals, m.pairs)) else laid = false } } else { Bar { Slip(put[on] ?: ""); if (order.all { (put[it]?.toIntOrNull() ?: 0) > 0 }) Go("Lay the powder", onClick = ::lay) else Go("Next corner", (put[on]?.toIntOrNull() ?: 0) > 0) { on = order.first { (put[it]?.toIntOrNull() ?: 0) == 0 } } }; Digits(put[on] ?: "") { put[on] = it.trimStart('0') } } }) { w, h ->
        val dens = LocalDensity.current; val d = dens.density; val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val u = fitU(W, H, 128f, d); val c = Offset(W / 2, H / 2)
        fun pick(i: Int) { if (!laid && i !in told) { on = i; sounds.note(330.0 + 50 * i, 120, 0.15f) } }
        Canvas(Modifier.fillMaxSize().testTag("slip").semantics { shows(m); contentDescription = "The order, going round: " + (0..3).joinToString { if (vals[it] > 0) deg(vals[it]) else "empty" } }.finger({ close(it, c, 100 * u) }, onUp = { p, tap -> if (tap) pick((dirOf(p - c) / 90).toInt().coerceIn(0, 3)) })) { dots(d)
            if (!laid) paper(set, c, u, (0..3).map { if (vals[it] > 0) deg(vals[it]) else if (it == on) "▁" else "…" }, listOf(on), Color(0xFF9A6A10)) else { val g = grow.value; val dirs = vals.runningFold(turn) { x, v -> x + v }; val total = vals.sum(); val end = dirs.last()
                if (good) floor(c, u, dirs.dropLast(1), List(4) { 116 * u * g }, ((g - 0.6f) / 0.4f).coerceIn(0f, 1f)) else { if (total < 360) { wedge(c, 92 * u, end, 360.0 - total, Color(0x55FF5D73)); arcLine(c, 92 * u, end, 360.0 - total, Color(0xFFFFB0BC), 3 * u, true) } else if (total > 360) wedge(c, 92 * u, turn, minOf(total - 360.0, 359.0), Color(0x77FF5D73)); for (x in dirs) powder(c, c + ray(x) * (116 * u * g), u); drawCircle(WHITE, 5 * u, c) }
                if (g > 0.9f) for (i in 0..3) { val look = dirs[i] + vals[i] / 2.0; tag(set, deg(vals[i]), c + ray(look) * clear(look, vals[i].toDouble(), set.box(deg(vals[i]), 19f, density), 4.5f * u, 54 * u, 114 * u, if (good) 87 * u else 13 * u), 19f, Hue.cream, Skin.RANGOLI.ground.patch) } } }
        if (!laid) NotToSize(true)
        if (!laid) Here { for (i in order) QuietSpot("Corner ${i + 1}, " + (if (vals[i] > 0) deg(vals[i]) else "empty") + if (i == on) ", chosen" else "", c + ray(45.0 + 90 * i) * (64 * u), 56.dp) { pick(i) } } } }
