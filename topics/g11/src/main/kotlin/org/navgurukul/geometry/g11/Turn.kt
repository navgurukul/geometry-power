package org.navgurukul.geometry.g11

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.Kind
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.MainButton

import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.rememberTilt
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.square
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** A builder's round level: yellow ring, green tube, a bubble that always finds the top. */
private object Tool { val ground = Color(0xFF2C3543); val soft = Color(0xFF39455A); val ink = Color(0xFFF6F3E6); val glow = Color(0xFFFFD23F); val body = Color(0xFFFFC21A); val dark = Color(0xFFB07A00); val deep = Color(0xFF1B2230); val liquid = Color(0xFFB9E34C); val liquidDark = Color(0xFF7DAF1D); val bubble = Color(0xFFF4FFD9); val glass = Color(0xFFEAF2F4); val main = Color(0xFFE0522B) }

/** Four equal sides, [deg] in one corner, the middle at the origin. */
internal fun evenSided(deg: Double, side: Double = 1.0): List<P> { val h = deg / 2 * PI / 180; val a = side * cos(h); val b = side * sin(h); return listOf(P(-a, 0.0), P(0.0, -b), P(a, 0.0), P(0.0, b)) }
/** The direction square-on to each side, outwards. */
private fun outward(q: List<P>) = List(4) { val m = (q[it] + q[(it + 1) % 4]) / 2.0; val e = q[(it + 1) % 4] - q[it]; val n = P(e.y, -e.x); (if ((n dot m) > 0) n else -n).dir }
/** From −180 to 180. */
private fun off(deg: Double) = norm(deg + 180) - 180

/** The glass and what is fixed to it. [turn] is how far the ring has been turned, anticlockwise. */
private class Glass(start: Double) { var turn by mutableDoubleStateOf(start); var bubble by mutableDoubleStateOf(90.0); var speed = 0.0; var held by mutableStateOf(false) }

/**
 * A square fixed to the glass of the phone, inside a level. Turning the phone (or the ring) turns the square; the bubble stays on top. Each side has its own pair of lines on
 * the tube: when the bubble rests between them, that side lies flat. [onFlat] tells which side does, or null.
 */
@Composable private fun Level(q: List<P>, glass: Glass, modifier: Modifier, onFlat: (Int?) -> Unit, landed: Collection<Int>, marks: Set<Mark>, live: Boolean = true) = BoxWithConstraints(modifier) { val box = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); val c = Offset(box.width / 2, box.height / 2); val tilt = rememberTilt(); val still = LocalStill.current; val awake = rememberAwake(); val scope = rememberCoroutineScope(); var job by remember { mutableStateOf<Job?>(null) }; val normals = remember(q) { outward(q) }; val bits = remember(q) { vows(q, 1e-7) }; val buzz = rememberBuzz(); val sound = LocalSounds.current; var flat by remember(q) { mutableStateOf<Int?>(null) }
    fun up() = 90 + (tilt.value?.turn ?: 0.0)
    fun nearest() = (0..3).minBy { abs(off(up() - normals[it] - glass.turn)) }
    // The bubble hurries to the top and swings a little past it.
    rememberFrames(awake = awake) { dt -> val a = off(up() - glass.bubble); if (still) glass.bubble = norm(up()) else { glass.speed += (a * 70 - glass.speed * 9) * dt; glass.bubble = norm(glass.bubble + glass.speed * dt) }
        if (abs(a) > 0.5) awake.stir()
        val n = nearest(); val now = if (abs(off(up() - normals[n] - glass.turn)) < 2.0 && !glass.held) n else null; if (now != flat) { flat = now; if (now != null) { buzz(); sound.note(587.3, 200, 0.2f) }; onFlat(now) } }
    fun turnTo(to: Double) { job?.cancel(); if (still) glass.turn = to else job = scope.launch { val from = glass.turn; Animatable(0f).animateTo(1f, tween(260)) { glass.turn = from + (to - from) * value }; glass.turn = to }; awake.stir() }
    fun settle() { val n = nearest(); val a = off(up() - normals[n] - glass.turn); if (abs(a) < 9) turnTo(glass.turn + a) }
    fun dir(o: Offset) = atan2(-(o.y - c.y).toDouble(), (o.x - c.x).toDouble()) * 180 / PI
    var last by remember { mutableDoubleStateOf(0.0) }
    Canvas(Modifier.fillMaxSize().testTag("level").wakes(awake).semantics { contentDescription = "A shape with four equal sides, fixed to a round glass with a level round it" }.finger(
        onDown = { at -> if (live) { job?.cancel(); glass.held = true; last = dir(at) }; live }, onMove = { at, _ -> val d = dir(at); glass.turn += off(d - last); last = d }, onUp = { _, _ -> glass.held = false; settle() })) {
        val r = size.minDimension / 2 - 3.dp.toPx(); fun at(deg: Double, k: Float) = c + Offset(cos(deg * PI / 180).toFloat(), -sin(deg * PI / 180).toFloat()) * (r * k)
        drawCircle(Tool.deep.copy(alpha = 0.5f), r, c + Offset(0f, 5.dp.toPx())); drawCircle(Tool.dark, r, c); drawCircle(Tool.body, r * 0.985f, c)
        for (i in 0 until 48) { val a = i * 7.5 + glass.turn; drawLine(Tool.dark.copy(alpha = 0.55f), at(a, 0.93f), at(a, 0.975f), 2.4.dp.toPx(), StrokeCap.Round) }
        val tube = r * 0.115f; val mid = r * 0.83f; drawCircle(Tool.deep, mid, c, style = Stroke(tube + 4.dp.toPx())); drawCircle(Tool.liquid, mid, c, style = Stroke(tube)); drawCircle(Color.White.copy(alpha = 0.35f), mid + tube * 0.22f, c, style = Stroke(tube * 0.16f))
        val b = 17.0; fun arc(k: Double, w: Float, col: Color) = drawArc(col, -(glass.bubble + k / 2).toFloat(), k.toFloat(), false, c - Offset(mid, mid), Size(mid * 2, mid * 2), style = Stroke(w, cap = StrokeCap.Round))
        arc(b - 6, tube * 0.86f, Tool.liquidDark.copy(alpha = 0.6f)); arc(b - 7, tube * 0.70f, Tool.bubble)
        for ((i, n) in normals.withIndex()) for (s in listOf(-1, 1)) { val a = n + glass.turn + s * b * 0.62; drawLine(if (i == flat) Tool.main else Tool.deep, at(a, 0.765f), at(a, 0.895f), (if (i == flat) 4.5f else 3f) * density, StrokeCap.Round) }
        drawCircle(Tool.deep, r * 0.755f, c); drawCircle(Tool.glass, r * 0.74f, c)
        val plot = Plot(Rect(c.x - r * 0.66f, c.y - r * 0.66f, c.x + r * 0.66f, c.y + r * 0.66f), GLASS); val ps = q.map { spin(it, P.O, glass.turn) }; val o = ps.map(plot::at)
        drawPath(outline(o.map { it + Offset(0f, 6.dp.toPx()) }), Color(0xFF1B2230).copy(alpha = 0.16f)); panel(o, plot.at(P.O), 1f, Color(0xFFFF7A4D), Color(0xFFE8552C)); marks(plot, ps, bits, marks); drawPath(outline(o), Wood.thread, style = Stroke(3.5.dp.toPx(), join = StrokeJoin.Round))
        // The side that lies flat, and a plumb line down each of its neighbours that stands upright.
        flat?.let { f -> val u = up() - 90; for (i in listOf(f, (f + 2) % 4)) drawLine(Tool.main, o[i], o[(i + 1) % 4], 6.5.dp.toPx(), StrokeCap.Round)
            for (i in listOf((f + 1) % 4, (f + 3) % 4)) { val s = o[i]; val e = o[(i + 1) % 4]; val top = if ((s - c).let { it.x * cos((u + 90) * PI / 180) - it.y * sin((u + 90) * PI / 180) } > (e - c).let { it.x * cos((u + 90) * PI / 180) - it.y * sin((u + 90) * PI / 180) }) s else e
                val down = Offset(cos((u - 90) * PI / 180).toFloat(), -sin((u - 90) * PI / 180).toFloat()); val l = (e - s).getDistance() * 1.06f; drawLine(Tool.ground, top, top + down * l, 2.dp.toPx(), StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))); drawCircle(Tool.ground, 5.dp.toPx(), top + down * l) } }
        for ((i, n) in normals.withIndex()) if (i in landed) { val m = c + (o[i] + o[(i + 1) % 4] - c * 2f) / 2f * 0.72f; drawCircle(Color.White, 9.dp.toPx(), m); val z = 4.5.dp.toPx(); drawPath(outline(listOf(m + Offset(-z, 0f), m + Offset(-z * 0.2f, z * 0.8f), m + Offset(z, -z * 0.8f)), false), Tool.main, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) }
        drawArc(Color.White.copy(alpha = 0.5f), 200f, 60f, false, c - Offset(r * 0.68f, r * 0.68f), Size(r * 1.36f, r * 1.36f), style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
    } }
private val GLASS = Span(P(-0.98, -0.98), P(0.98, 0.98))
private val TICKS = setOf(Mark.EQUAL)
private val SQUARED = setOf(Mark.EQUAL, Mark.CORNERS)

/** Two keys that turn the ring, for those who would rather tap. A side that is nearly flat comes to lie quite flat. */
@Composable private fun RingKeys(g: Glass, q: List<P>) { val tilt = rememberTilt(); fun up() = 90 + (tilt.value?.turn ?: 0.0)
    fun step(by: Double) { val n = outward(q).minBy { abs(off(up() - it - g.turn - by)) }; val a = off(up() - n - g.turn); g.turn += if (abs(a) > 0.1 && abs(a - by) <= 7.5) a else by }
    Side { Key("↺ 15°", "turn the ring 15 degrees left") { step(15.0) }; Key("↻ 15°", "turn the ring 15 degrees right") { step(-15.0) } } }
@Composable private fun how(stage: Stage) = if (rememberTilt().value?.turn != null && !stage.moving) "Turn the phone, or the ring." else "Turn the ring."

/** For someone who comes back: four equal sides, no mark in any corner, and a corner that may be off by a few degrees. Only a flat side and a plumb line can tell. */
@Composable private fun NearlySquare(stage: Stage) { val degs = remember { listOf(90.0, listOf(80.0, 82.0, 98.0, 100.0).random(stage.rng)).shuffled(stage.rng) }; var n by remember { mutableIntStateOf(0) }; if (n == degs.size) { WhichSquares(stage, "Keep this", bare = true); return }
    val deg = degs[n]; val q = remember(n) { evenSided(deg) }; val glass = remember(n) { Glass((if (stage.rng.nextBoolean()) 1 else -1) * (5 + stage.pose().tilt * 9)) }; val landed = remember(n) { mutableStateListOf<Int>() }; var said by remember(n) { mutableStateOf("") }; val sound = LocalSounds.current; val truth = if (deg == 90.0) "a square" else "no square"
    LaunchedEffect(n) { stage.asked() }
    fun say(x: String) { said = x; if (x == truth) sound.good() else sound.thud(); stage.answered(Told(Fam.NAMES, 0.35, truth, if (deg == 90.0) mapOf(Bug.TILT to "no square") else mapOf(Bug.EVEN to "a square")), x, guess = 0.5, look = Look.of(q.map { spin(it, P.O, glass.turn) }), stage = 2, turned = abs(glass.turn)) }
    val task = if (said.isNotEmpty()) { if (deg == 90.0) "Both neighbours stand 'upright': every corner is 90°. It is a 'square'." else "The neighbours lean: its corners are ${minOf(deg, 180 - deg).toInt()}° and ${maxOf(deg, 180 - deg).toInt()}°. So it is no 'square'." }
        else if (landed.isEmpty()) (if (n == 0) "Four equal sides: is it a 'square'? Lay one 'flat' to find out." else "Now this one. Is it a 'square'?") else "One side is 'flat'. Look at its neighbours: is it a 'square'?"
    Bay(task, if (said.isEmpty() && landed.isEmpty()) how(stage) else "", Tool.ground, Tool.ink, Tool.glow, low = 110, pad = { if (said.isNotEmpty()) MainButton(if (n == 0) "Another one" else "Three more", { n++ }, color = Tool.main) else { RingKeys(glass, q); if (landed.isNotEmpty()) Side { Pick("A 'square'") { say("a square") }; Pick("A 'rhombus', but no square") { say("no square") } } } }) {
        androidx.compose.runtime.key(n) { Level(q, glass, Modifier.square(), { f -> if (f != null && f !in landed) landed += f }, emptyList(), if (said.isEmpty()) TICKS else SQUARED, said.isEmpty()) } } }

private enum class T0 { NAME, FLAT, NEXT, SAME, OTHER, PICK }
/** "You turned it. Did it change?": a square on its corner is turned until it sits. [short] is the repair: no second shape. */
@Composable internal fun TurnPhone(stage: Stage, short: Boolean = false, last: String = "Keep this") { if (stage.depth >= 2 && !short) { NearlySquare(stage); return }
    var at by remember { mutableStateOf(T0.NAME) }; val sq = remember { evenSided(90.0) }; val wide = remember { listOf(62.0, 66.0, 114.0).random(stage.rng) }; val lean = remember { evenSided(wide) }
    val first = remember { (if (stage.rng.nextBoolean()) 1 else -1) * (4 + stage.pose().tilt * 9) }; val glass = remember { Glass(first) }; val other = remember { Glass(17.0) }; var flat by remember { mutableStateOf<Int?>(null) }; val landed = remember { mutableStateListOf<Int>() }; var said by remember { mutableStateOf<String?>(null) }; var guess by remember { mutableStateOf("") }; val sound = LocalSounds.current
    LaunchedEffect(Unit) { stage.asked() }
    fun land(f: Int?) { flat = f; if (f != null) { if (f !in landed) landed += f; if (at == T0.FLAT) at = T0.NEXT else if (at == T0.NEXT && landed.any { (it + f) % 2 == 1 }) { at = T0.SAME; said = null; stage.asked() } } }
    if (at == T0.PICK) { WhichSquares(stage, last); return }
    fun answer(p: Told, given: String, depth: Int, q: List<P>, g: Glass) { stage.answered(p, given, guess = 0.5, look = Look.of(q.map { spin(it, P.O, g.turn) }), stage = depth, turned = 45.0); if (given == p.answer) sound.good(); said = given }
    val task = when (at) { T0.NAME -> "This paper is stuck to the glass. What is it?"; T0.FLAT -> "Turn it until a side lies 'flat': the bubble rests between two lines."; T0.NEXT -> "One side is 'flat', its neighbours 'upright'. Now lay the 'next' side flat."
        T0.SAME -> if (said == null) "Flat again. While you turned, did any side or corner 'change'?" else if (guess == "a square") "Nothing did. It was a 'square' all the time, as you said." else "Nothing did. So it was a 'square' all the time, also on its corner."
        else -> if (said == null) "Four equal sides again. Can one lie 'flat' while the next stands 'upright'?" else "Never: its corners stay ${Math.round(minOf(wide, 180 - wide))}° and ${Math.round(maxOf(wide, 180 - wide))}°. It is a 'rhombus', but no 'square'." }
    val under = when (at) { T0.NAME -> if (short) "All its sides are equally long." else ""; T0.FLAT -> how(stage); else -> "" }
    Bay(task, under, Tool.ground, Tool.ink, Tool.glow, low = 110, pad = {
        if (at == T0.FLAT || at == T0.NEXT || at == T0.OTHER && said == null) RingKeys(if (at == T0.OTHER) other else glass, if (at == T0.OTHER) lean else sq)
        when (at) {
            T0.NAME -> { val p = Told(Fam.NAMES, 0.2, "a square", mapOf(Bug.TILT to "no square")); Side { Pick("A 'square'") { guess = "a square"; answer(p, "a square", 1, sq, glass); at = T0.FLAT; said = null }; Pick("A 'rhombus', but no square") { guess = "no square"; answer(p, "no square", 1, sq, glass); at = T0.FLAT; said = null } } }
            T0.SAME -> if (said == null) { val p = Told(Fam.NAMES, 0.25, "nothing changed", mapOf(Bug.TILT to "it changed")); Side { Pick("Nothing changed") { answer(p, "nothing changed", 2, sq, glass) }; Pick("Something did") { answer(p, "it changed", 2, sq, glass) } } } else MainButton(if (short) "Three more" else "Try this one", { said = null; landed.clear(); flat = null; at = if (short) T0.PICK else T0.OTHER; stage.asked() }, color = Tool.main)
            T0.OTHER -> if (said == null) { val p = Told(Fam.MUST, 0.35, "never", mapOf(Bug.EVEN to "it can")); if (landed.isNotEmpty()) Side { Pick("Yes, it can") { answer(p, "it can", 2, lean, other) }; Pick("Never") { answer(p, "never", 2, lean, other) } } } else MainButton("Three more", { at = T0.PICK; stage.asked() }, color = Tool.main)
            else -> Unit } }) {
        if (at == T0.OTHER) Level(lean, other, Modifier.square(), { flat = it; if (it != null && it !in landed) landed += it }, landed, SQUARED, said == null) else Level(sq, glass, Modifier.square(), ::land, landed, if (at == T0.NAME) emptySet() else SQUARED, at == T0.FLAT || at == T0.NEXT) } }

/** Three shapes on glass, each at its own slant: tap the squares. Then each turns until it sits. [bare]: no mark tells which corners are square, and the one that is no square lies flat already. */
@Composable private fun WhichSquares(stage: Stage, last: String, bare: Boolean = false) { class One(val q: List<P>, val turn: Double, val square: Boolean) { val bits = vows(q, 1e-7) }; val still = LocalStill.current; val sound = LocalSounds.current
    val all = remember { val r = stage.rng; val lean = listOf(30.0, 45.0, 60.0).random(r); listOf(One(evenSided(90.0), 45.0 + lean - 45, true), if (bare) listOf(72.0, 75.0, 105.0).random(r).let { One(evenSided(it), it / 2, false) } else One(evenSided(listOf(70.0, 72.0, 110.0).random(r)), listOf(35.0, -35.0, 0.0).random(r), false), One(evenSided(90.0), listOf(0.0, 8.0, -8.0).random(r), true)).shuffled(r) }
    val on = remember { mutableStateListOf<Int>() }; var done by remember { mutableStateOf(false) }; val sit = remember { Animatable(0f) }; LaunchedEffect(done) { if (done) { if (still) sit.snapTo(1f) else sit.animateTo(1f, tween(1100)) } }
    fun name(c: Collection<Int>) = c.sorted().joinToString(" and ") { "${it + 1}" }.ifEmpty { "none" }
    val right = all.indices.filter { all[it].square }
    val level = { i: Int -> minOf(norm(all[i].turn + 45) % 90, 90 - norm(all[i].turn + 45) % 90) }
    // To someone who names by the slant, a square that lies nearly flat is still one.
    val p = remember { Told(Fam.NAMES, 0.3, name(right), mapOf(Bug.TILT to name(right.filter { level(it) < 20 }), Bug.EVEN to name(all.indices.toList())).filterValues { it != name(right) }) }; val ok = on.toSet() == right.toSet()
    Bay(if (!done) "Which of these are 'squares'? Tap them." else if (ok) "Only the two 'squares' have 'upright' neighbours now." else "The two in yellow rings have 'upright' neighbours: both are 'squares'.", if (done) "Turning changes the look, not the shape." else if (bare) "All sides are equal in each." else "", Tool.ground, Tool.ink, Tool.glow,
        pad = { if (done) MainButton(last, { stage.done(Keepsake("Turning a shape changes how it looks, not what it is. A square on its corner is still a square.", "", "Turn a 'diamond' until one side lies flat. If the next side stands upright, it was a square.")) }, color = Tool.main) else MainButton(if (on.size == 1) "Only this one" else "These", { done = true; if (ok) sound.good() else sound.thud(); stage.answered(p, name(on), guess = 0.14, look = Look.of(all[right[0]].q.map { spin(it, P.O, all[right[0]].turn) }), stage = if (bare) 2 else 1, turned = 45.0) }, color = Tool.main, enabled = on.isNotEmpty()) }) {
        BoxWithConstraints(Modifier.square()) { val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val r = minOf(w, h) * 0.235f; val at = listOf(Offset(w * 0.25f, h * 0.26f), Offset(w * 0.75f, h * 0.35f), Offset(w * 0.39f, h * 0.76f))
            Canvas(Modifier.fillMaxSize()) { for (i in 0..2) { val c = at[i]; val chosen = i in on; drawCircle(Tool.deep, r + 4.dp.toPx(), c + Offset(0f, 4.dp.toPx())); drawCircle(if (if (done) all[i].square else chosen) Tool.body else Tool.soft, r + 4.dp.toPx(), c); drawCircle(Tool.glass, r - 3.dp.toPx(), c); val o = all[i]; val flat = outward(o.q).map { off(90 - it - o.turn) }.minBy { abs(it) }; val q = o.q.map { spin(it, P.O, o.turn + flat * sit.value) }; val plot = Plot(Rect(c.x - r * 0.86f, c.y - r * 0.86f, c.x + r * 0.86f, c.y + r * 0.86f), GLASS); val ps = q.map(plot::at)
                panel(ps, c, 1f, Color(0xFFFF7A4D), Color(0xFFE8552C)); marks(plot, q, o.bits, if (bare && sit.value < 1f) TICKS else SQUARED, small = true); drawPath(outline(ps), Wood.thread, style = Stroke(3.dp.toPx(), join = StrokeJoin.Round))
                if (sit.value >= 1f) { val y = ps.minOf { it.y }; for (p in ps.filter { it.y < y + 2 }) { val e = p + Offset(0f, ps.maxOf { it.y } - y + 8.dp.toPx()); drawLine(Tool.ground, p, e, 1.6.dp.toPx(), StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))); drawCircle(Tool.ground, 3.5.dp.toPx(), e) } }
                val k = c + Offset(r * 0.78f, -r * 0.78f); if (chosen) { drawCircle(Tool.main, 12.dp.toPx(), k); val z = 5.dp.toPx(); drawPath(outline(listOf(k + Offset(-z, 0f), k + Offset(-z * 0.2f, z * 0.8f), k + Offset(z, -z * 0.8f)), false), Color.White, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) } } }
            for (i in 0..2) org.navgurukul.geometry.kit.Spot("shape ${i + 1}" + if (i in on) ", chosen" else "", at[i], (r * 2 / LocalDensity.current.density).dp, enabled = !done) { if (!on.remove(i)) on += i } } } }

/** The poster: gold lies pinned, red turns slowly on it, and the paper between them is now a rhombus, now a rectangle's leaning cousin. */
@Composable internal fun TurningPoster(modifier: Modifier) { val still = LocalStill.current; val awake = rememberAwake(); val t = rememberFrames(!still, awake)
    Canvas(modifier.wakes(awake).semantics { contentDescription = "Two crossed sticks with a paper lantern stretched round their tips" }) { planks(); val r = Rect(Offset.Zero, size); val k = 178.0; val span = if (size.width < size.height) Span(P(-k, -k * size.height / size.width), P(k, k * size.height / size.width)) else Span(P(-k * size.width / size.height, -k), P(k * size.width / size.height, k)); val plot = Plot(r, span)
        val a = if (still) 0.0 else t.value * 2 * PI / 16; val turn = 90 - 42 * sin(a); val reach = 200 + 40 * cos(a * 0.5); val s = Sticks(turn = turn, reach = reach)
        val old = List(5) { i -> Sticks(turn = (90 - 42 * sin(a - 0.13 * (i + 1))), reach = 200 + 40 * cos((a - 0.13 * (i + 1)) * 0.5)).tips }
        sticksOn(plot, s, 24.0, old, marks = false); for (i in listOf(1, 3)) cap(plot.at(spin(s.tips[i], P.O, 24.0)), 0f, 0f) } }
