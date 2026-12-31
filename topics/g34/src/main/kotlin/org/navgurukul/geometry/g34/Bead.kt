package org.navgurukul.geometry.g34

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** A glass box with a bead inside. What is wanted ([w], [at], …) is whole when nothing is held; what is shown follows it softly. */
internal class Cage(w: Int, d: Int, h: Int, at: V3, turn: Double = 32.0, lift: Double = 24.0) {
    var w by mutableIntStateOf(w); var d by mutableIntStateOf(d); var h by mutableIntStateOf(h); var at by mutableStateOf(at); var turn by mutableDoubleStateOf(turn); var lift by mutableDoubleStateOf(lift); var apart by mutableDoubleStateOf(0.0)
    /** What is on the screen now: the sizes, the bead, and how the eye stands. */
    var size by mutableStateOf(V3(w.toDouble(), d.toDouble(), h.toDouble())); private set
    var bead by mutableStateOf(at); private set
    var pose by mutableStateOf(V3(turn, lift, 0.0)); private set
    val rooms get() = Rooms(w, d, h, at.x, at.y, at.z)
    fun step(dt: Float, still: Boolean) { fun go(a: V3, b: V3, rate: Float): V3 { if (still) return b; val v = b - a; return if (v.len < 0.004) b else a + v * (1.0 - exp(-rate * dt)) }
        size = go(size, V3(w.toDouble(), d.toDouble(), h.toDouble()), 7f); bead = go(bead, at, 14f); pose = go(pose, V3(turn, lift, apart * 10), 6f) }
    val spread get() = pose.z / 10
    /** The bead [by] centimetres along rail [axis] (0 across, 1 back, 2 up), kept inside. */
    fun moved(axis: Int, by: Double): V3 = when (axis) { 0 -> V3((at.x + by).coerceIn(0.0, w.toDouble()), at.y, at.z); 1 -> V3(at.x, (at.y + by).coerceIn(0.0, d.toDouble()), at.z); else -> V3(at.x, at.y, (at.z + by).coerceIn(0.0, h.toDouble())) }
    fun settle() { at = V3(at.x.roundToInt().toDouble(), at.y.roundToInt().toDouble(), at.z.roundToInt().toDouble()) }
    /** New walls: the bead keeps its place among them. */
    fun resize(w1: Int, d1: Int, h1: Int) { val f = V3(at.x / w, at.y / d, at.z / h); w = w1; d = d1; h = h1; at = V3(f.x * w1, f.y * d1, f.z * h1) }
    fun wall(axis: Int, to: Int) = resize(if (axis == 0) to else w, if (axis == 1) to else d, if (axis == 2) to else h)
    val corner get() = (at.x == 0.0 || at.x == w.toDouble()) && (at.y == 0.0 || at.y == d.toDouble()) && (at.z == 0.0 || at.z == h.toDouble()) }

internal val AXES = listOf(V3.X, V3.Y, V3.Z)
private val DIM = Color(0x66FFF0DC); private val THREAD = Color(0xB3FFE9C4)

/** The rooms between six walls and the bead [t], furthest first. Rooms of colour [strong] (3: all) are solid, the rest are coloured air. [apart]: how far each has been pulled out, in centimetres. */
internal fun DrawScope.rooms(see: See, size: V3, t: V3, pen: Pen, strong: Int, apart: Double = 0.0, only: (Int) -> Boolean = { true }, frame: Color = DIM) { val c = corners(size.x, size.y, size.z); val px = 1.dp.toPx(); val dist = doubleArrayOf(t.z, size.z - t.z, t.x, size.x - t.x, t.y, size.y - t.y)
    val mid = size / 2.0; val hidden = c.indices.minBy { see.near(c[it]) }; val whole = (1 - apart * 2).coerceIn(0.0, 1.0).toFloat()
    if (whole > 0) for ((a, b) in EDGES) if (a == hidden || b == hidden) edge(see, c[a], c[b], frame.copy(alpha = frame.alpha * 0.55f * whole), 1.6f, dash = true)
    val order = (0..5).filter { dist[it] > 0.03 && only(it) }.sortedBy { i -> val w = WALLS[i]; see.near((c[w[0]] + c[w[2]]) * 0.375 + t * 0.25 + OUT[i] * apart) }
    for (i in order) { val off = OUT[i] * apart; val b = WALLS[i].map { c[it] + off }; val tip = t + off; val col = Glass.ROOMS[i / 2]; val solid = strong == i / 2 || strong == 3; val heart = (b[0] + b[2]) * 0.375 + tip * 0.25
        tent(see, b, tip, heart, OUT[i], col, solid, i / 2, pen, px) }
    if (whole > 0) for ((a, b) in EDGES) if (a != hidden && b != hidden) edge(see, c[a], c[b], frame.copy(alpha = frame.alpha * whole), 2.2f)
    if (whole > 0.9f && (mid - t).len > 0) for (p in c) edge(see, p, t, THREAD.copy(alpha = 0.35f), 1.1f) }

/** One tent on the floor [b] with its [tip]. Red is plain, blue is dotted, yellow is striped. */
internal fun DrawScope.tent(see: See, b: List<V3>, tip: V3, heart: V3, out: V3, col: Color, solid: Boolean, kind: Int, pen: Pen, px: Float, alpha: Float = 1f) {
    if (out dot see.toward > 0) { pen.a.rewind(); for (j in b.indices) pen.a.go(see.at(b[j]), j == 0); pen.a.close(); drawPath(pen.a, (if (solid) shaded(col, see.light(out)) else col.copy(alpha = 0.13f)).let { it.copy(alpha = it.alpha * alpha) }); drawPath(pen.a, col.copy(alpha = (if (solid) 0.9f else 0.4f) * alpha), style = Stroke(1.2f * px, join = StrokeJoin.Round)) }
    for (j in b.indices) { val p = b[j]; val q = b[(j + 1) % b.size]; var n = (q - p) cross (tip - p); if (n.len < 1e-6) continue; if (n dot (p - heart) < 0) n = -n; if (n dot see.toward <= 1e-9) continue; val u = n.unit
        val a = see.at(p); val e = see.at(q); val o = see.at(tip); pen.a.rewind(); pen.a.moveTo(a.x, a.y); pen.a.lineTo(e.x, e.y); pen.a.lineTo(o.x, o.y); pen.a.close()
        drawPath(pen.a, (if (solid) shaded(col, see.light(u)) else col.copy(alpha = 0.13f)).let { it.copy(alpha = it.alpha * alpha) })
        val mark = (if (solid) Color(0xFF2A0F0A).copy(alpha = 0.42f) else col.copy(alpha = 0.38f)).let { it.copy(alpha = it.alpha * alpha) }
        for (k in 1..7) { val t = k / 8f; val l = a + (o - a) * t; val r = e + (o - e) * t; when (kind) { 0 -> drawLine(mark, l, r, 0.9f * px); 1 -> { val m = ((r - l).getDistance() / (9 * px)).toInt(); for (s in 1..m) drawCircle(mark, 1.5f * px, l + (r - l) * (s / (m + 1f))) }; else -> if (k % 2 == 1) drawLine(mark, l, r, 3f * px) } }
        drawPath(pen.a, col.copy(alpha = (if (solid) 1f else 0.5f) * alpha), style = Stroke(1.3f * px, join = StrokeJoin.Round)) } }

private val PAIRS = listOf(listOf("below", "above"), listOf("left", "right"), listOf("front", "back")); private val COLOURS = listOf("Red", "Blue", "Yellow")
/** Each colour's share as one bar, all three just as long, each split between its two rooms. */
@Composable internal fun Bars(rooms: Rooms, unit: String, air: Air, modifier: Modifier = Modifier, flat: Boolean = false, thick: Dp = 25.dp) { val geo = rememberGeo(); val all = if (flat) rooms.w * rooms.d else rooms.all; val share = if (flat) all / 2.0 else all / 3.0
    val each = if (flat) listOf(rooms.d * rooms.x / 2 to rooms.d * (rooms.w - rooms.x) / 2, rooms.w * rooms.y / 2 to rooms.w * (rooms.d - rooms.y) / 2) else rooms.each
    fun split(p: Pair<Double, Double>): Pair<String, String> { val a = tidy(p.first, if (share % 1.0 == 0.0) 0 else 1); return a to tidy(share - a.toDouble(), 1) }
    Column(modifier.fillMaxWidth(), Arrangement.spacedBy(5.dp)) { each.forEachIndexed { k, p -> val i = if (flat) k + 1 else k; val (a, b) = split(p); val col = Glass.ROOMS[i]
        Canvas(Modifier.fillMaxWidth().height(thick).semantics { contentDescription = "${COLOURS[i]}: $a $unit ${PAIRS[i][0]}, $b $unit ${PAIRS[i][1]}" }) { val px = 1.dp.toPx(); val r = CornerRadius(6 * px); val gap = if (min(p.first, p.second) < share * 0.008) 0f else 3 * px; val x = ((size.width - gap) * (p.first / share)).toFloat().coerceIn(0f, size.width - gap)
            fun part(from: Float, w: Float, text: String) { if (w < 2 * px) return; drawRoundRect(col, Offset(from, 0f), Size(w, size.height), r); if (i == 1) { var q = from + 8 * px; while (q < from + w - 4 * px) { drawCircle(Color(0x33000022), 1.6f * px, Offset(q, 5 * px)); drawCircle(Color(0x33000022), 1.6f * px, Offset(q, size.height - 5 * px)); q += 10 * px } } else if (i == 2) { var q = from + 7 * px; while (q < from + w - 4 * px) { drawLine(Color(0x26201000), Offset(q, 3 * px), Offset(q, size.height - 3 * px), 3 * px); q += 10 * px } }
                val style = display(17.sp, Color(0xFF1B0A08)); val box = geo.set("$text $unit", style).takeIf { w > it.w + 14 * px } ?: geo.set(text, style); if (w > box.w + 6 * px) { if (i > 0) drawRoundRect(col, Offset(from + w / 2 - box.w / 2 - 4 * px, 2 * px), Size(box.w + 8 * px, size.height - 4 * px), r); box.draw(this, Offset(from + w / 2 - box.w / 2, size.height / 2 - box.h / 2)) } }
            part(0f, x, a); part(x + gap, size.width - gap - x, b) } } } }

/** The glass box on its bench, and a finger in it. [rails]: which ways the bead may go now. [turns]: a finger turns the box instead. */
@Composable internal fun BoxScene(stage: Stage, cage: Cage, step: Any, rails: List<Int>, turns: Boolean, strong: Int, modifier: Modifier = Modifier, onTurned: (Double) -> Unit = {}, onPulled: (Double) -> Unit = {}, flat: Boolean = false, room: Double = 0.0, over: DrawScope.(See, Pen) -> Unit = { _, _ -> }, only: (Int) -> Boolean = { true }, stretch: ((axis: Int, by: Int) -> Unit)? = null, onMoved: () -> Unit = {}) = BoxWithConstraints(modifier) { val box = constraints.box(); val unit = px(); val pen = remember { Pen() }; val awake = rememberAwake(); val sounds = LocalSounds.current; val buzz = rememberBuzz()
    var held by remember { mutableStateOf(false) }; var rail by remember { mutableIntStateOf(-1) }; var way by remember { mutableStateOf(Offset.Zero) }
    val time = rememberFrames(awake = awake) { dt -> cage.step(dt, stage.still) }
    fun see(): See { val s = cage.size; val tip = cage.pose.y * Math.PI / 180; val out = 2 * (cage.spread + room); val across = sqrt(s.x * s.x + s.y * s.y) + out; val up = across * sin(tip) + (s.z + out) * cos(tip); return See(Offset(box.width / 2, box.height / 2), min((box.width - 40 * unit) / across, (box.height - 34 * unit) / up).toFloat(), cage.pose.x, cage.pose.y, s / 2.0) }
    fun hear(was: V3) { val a = listOf(was.x, was.y, was.z); val b = listOf(cage.at.x, cage.at.y, cage.at.z); if (a.zip(b).any { (p, q) -> p.roundToInt() != q.roundToInt() }) { sounds.note(260 + 34 * (cage.at.x + cage.at.y + 2 * cage.at.z)); buzz() } }
    fun nudge(axis: Int, by: Int) { if (axis !in rails) return; val was = cage.at; cage.at = cage.moved(axis, by.toDouble()); cage.settle(); hear(was); awake.stir(); if (cage.at != was) onMoved() }
    fun walls() = rails.flatMap { a -> listOf(a to 1, a to -1) }.filter { (a, s) -> cage.moved(a, s.toDouble()) != cage.at }
    fun mid(axis: Int, side: Int): Offset { val s = cage.size; val v = s / 2.0 + AXES[axis] * (side * 0.5 * (if (axis == 0) s.x else if (axis == 1) s.y else s.z)); return see().at(v) }
    val glow = remember(box) { Brush.radialGradient(listOf(Color(0x59FFB65C), Color(0x00FFB65C)), Offset(box.width / 2, box.height * 0.45f), box.maxDimension * 0.62f) }
    Canvas(Modifier.fillMaxSize().testTag("box").wakes(awake).semantics { contentDescription = "A glass ${if (flat) "pane, ${cage.w} by ${cage.d}" else "box, ${cage.w} by ${cage.d} by ${cage.h}"} cm. The bead is ${tidy(cage.at.x)} from the left, ${tidy(cage.at.y)} from the front${if (flat) "" else ", ${tidy(cage.at.z)} up"}." }
        .fingerFor(step, { held = true; rail = -1; way = Offset.Zero; turns || rails.isNotEmpty() || stretch != null }, { _, by -> val see = see()
            if (stretch != null) { way += by; if (rail < 0 && way.getDistance() > 8 * unit) rail = (0..2).maxBy { a -> val s = see.way(AXES[a]); abs(s.x * way.x + s.y * way.y) / s.getDistance().coerceAtLeast(0.01f) }; if (rail >= 0) { val s = see.way(AXES[rail]); val t = (s.x * way.x + s.y * way.y) / s.getDistanceSquared(); if (abs(t) >= 0.9f) { way = Offset.Zero; stretch(rail, if (t > 0) 1 else -1); buzz() } } }
            else if (turns) { cage.turn += by.x / unit * 0.55; onTurned(abs(by.x / unit * 0.55)); onPulled((by.getDistance() / unit).toDouble()) }
            else if (flat) { val v = see.right * (by.x / see.k).toDouble() + see.up * (-by.y / see.k).toDouble(); val was = cage.at; cage.at = V3((cage.at.x + v.x).coerceIn(0.0, cage.w.toDouble()), (cage.at.y + v.y).coerceIn(0.0, cage.d.toDouble()), 0.0); hear(was); onMoved() }
            else { way += by; if (rail < 0 && way.getDistance() > 8 * unit) { rail = rails.maxBy { a -> val s = see.way(AXES[a]); abs(s.x * way.x + s.y * way.y) / s.getDistance().coerceAtLeast(0.01f) }; val s = see.way(AXES[rail]); val was = cage.at; cage.at = cage.moved(rail, ((s.x * way.x + s.y * way.y) / s.getDistanceSquared()).toDouble()); hear(was); onMoved() }
                else if (rail >= 0) { val s = see.way(AXES[rail]); val was = cage.at; cage.at = cage.moved(rail, ((s.x * by.x + s.y * by.y) / s.getDistanceSquared()).toDouble()); hear(was); onMoved() } } },
            { at, tapped -> held = false; if (stretch != null) Unit else if (rail >= 0 || flat) { cage.settle(); onMoved() } else if (tapped && !turns) walls().minByOrNull { (a, s) -> (mid(a, s) - at).getDistance() }?.let { (a, s) -> nudge(a, s) } })) {
        drawRect(glow, Offset(-size.width, -size.height), Size(size.width * 3, size.height * 3)); val see = see()
        if (flat) pane(see, cage.size, cage.bead, pen) else rooms(see, cage.size, cage.bead, pen, strong, cage.spread, only)
        over(see, pen)
        if (cage.spread < 0.05) ball(see.at(cage.bead), (if (held) 12 else 10) * unit, Glass.BRASS) }
    // The small arrows round the bead sway, so they have a sheet of their own: the box is drawn again only when it changes.
    if (!turns && stretch == null) { val ways = if (flat) FLAT_WAYS else walls(); Canvas(Modifier.fillMaxSize()) { if (held || cage.spread >= 0.05 || ways.isEmpty()) return@Canvas; val far = (31 + 2.5f * sin(time.value * 3f)) * unit; val see = see(); val c = see.at(cage.bead)
        for ((a, s) in ways) { val w = see.way(AXES[a]) * s.toFloat(); val u = w / w.getDistance().coerceAtLeast(1e-3f); val p = c + u * far; val n = Offset(-u.y, u.x) * (5 * unit); val back = p - u * (6 * unit); drawLine(Color(0xB31A0D0B), p, back + n, 5f * unit, StrokeCap.Round); drawLine(Color(0xB31A0D0B), p, back - n, 5f * unit, StrokeCap.Round); drawLine(Glass.IVORY, p, back + n, 2.6f * unit, StrokeCap.Round); drawLine(Glass.IVORY, p, back - n, 2.6f * unit, StrokeCap.Round) } } }
    if (!turns && stretch == null) for ((a, s) in walls()) QuietSpot("Bead 1 cm ${WAY[a][if (s > 0) 1 else 0]}", mid(a, s)) { nudge(a, s) } }
private val FLAT_WAYS = listOf(0 to 1, 0 to -1, 1 to 1, 1 to -1)
private val WAY = listOf(listOf("left", "right"), listOf("to the front", "to the back"), listOf("down", "up"))
/** The flat pane: four triangles between the sides and the bead. */
private fun DrawScope.pane(see: See, s: V3, t: V3, pen: Pen) { val c = corners(s.x, s.y, 0.0).take(4); val px = 1.dp.toPx(); for (i in 0..3) { val a = see.at(c[i]); val e = see.at(c[(i + 1) % 4]); val o = see.at(t.x, t.y, 0.0); val k = if (i % 2 == 0) 2 else 1; val col = Glass.ROOMS[k]; pen.a.rewind(); pen.a.moveTo(a.x, a.y); pen.a.lineTo(e.x, e.y); pen.a.lineTo(o.x, o.y); pen.a.close(); drawPath(pen.a, col.copy(alpha = 0.88f)); for (j in 1..9) { val u = j / 10f; val l = a + (o - a) * u; val r = e + (o - e) * u; if (k == 2) { if (j % 2 == 1) drawLine(Color(0x33301800), l, r, 4 * px) } else { val m = ((r - l).getDistance() / (12 * px)).toInt(); for (q in 1..m) drawCircle(Color(0x40001440), 1.8f * px, l + (r - l) * (q / (m + 1f))) } }; drawPath(pen.a, Glass.IVORY, style = Stroke(2f * px, join = StrokeJoin.Round)) } }

private enum class Beat { BET, LEAN, PANE, HUNT, LOOK, SIDE, UP, CORNER, APART, TIP, WALLS, MAKE, SHARE, ANY, TWO, SLIDE, LIFT, STRETCH, FOUR }
private val ROAD = mapOf(1 to listOf(Beat.BET, Beat.LOOK, Beat.SIDE, Beat.UP, Beat.CORNER, Beat.APART), 2 to listOf(Beat.LEAN, Beat.TIP, Beat.WALLS, Beat.MAKE), 3 to listOf(Beat.PANE, Beat.SHARE, Beat.ANY, Beat.TWO), 4 to listOf(Beat.HUNT, Beat.SLIDE, Beat.LIFT, Beat.STRETCH, Beat.FOUR))

/** Way 1. A bead in a glass box parts it into six rooms, two of each colour. Wherever it goes, each colour keeps a third of the box: one share for each direction. */
@Composable internal fun BeadWay(stage: Stage) { val air = Air.BENCH; val road = ROAD[stage.depth.coerceIn(1, 4)]!!; val sounds = LocalSounds.current; val ownTurn = remember { 30.0 + stage.rng.nextInt(-5, 7) }
    val cage = remember { when (stage.depth) { 1 -> Cage(6, 6, 6, V3(3.0, 3.0, 6.0), ownTurn); 2 -> Cage(6, 4, 3, V3(6.0, 4.0, 3.0), ownTurn); 3 -> Cage(6, 4, 0, V3(2.0, 3.0, 0.0), 12.0, 90.0); else -> Cage(6, 6, 6, V3(2.0, 3.0, 4.0), ownTurn) } }
    var n by remember { mutableIntStateOf(0) }; val beat = road[n]; var bet by remember { mutableDoubleStateOf(0.0) }; var said by remember { mutableStateOf<String?>(null) }; var turned by remember { mutableDoubleStateOf(0.0) }; val from = remember(n) { cage.at }; val spots = remember(n) { HashSet<V3>() }; var tried by remember(n) { mutableIntStateOf(0) }; var goal by remember { mutableIntStateOf(0) }; var filled by remember { mutableStateOf<Int?>(null) }; var guess by remember { mutableStateOf("") }
    val geo = rememberGeo(); val spun = rememberRun(if (beat == Beat.APART && said == "turn") n else null, stage.still, 2600)
    fun on() { said = null; turned = 0.0; tried = 0; filled = null; n++; cage.apart = if (road[n] == Beat.APART) 1.1 else 0.0; when (road[n]) { Beat.LOOK -> cage.at = V3(3.0, 3.0, 3.0); Beat.ANY -> cage.at = V3(3.0, 2.0, 3.0); Beat.SHARE -> { cage.h = 4; cage.at = V3(2.0, 3.0, 2.0); cage.lift = 24.0; cage.turn = ownTurn }; Beat.TIP -> {}
        Beat.WALLS -> cage.at = V3(cage.w / 2.0, cage.d / 2.0, cage.h.toDouble()); Beat.MAKE -> { goal = listOf(20, 28, 40, 50, 60).random(stage.rng); if (goal * 3 == cage.w * cage.d * cage.h) goal = 32 }; Beat.STRETCH -> cage.at = V3(3.0, 3.0, 6.0); Beat.SLIDE, Beat.LIFT -> cage.settle(); else -> {} } }
    fun moved() { if (cage.at !in spots && cage.at.x % 1.0 == 0.0 && cage.at.y % 1.0 == 0.0 && cage.at.z % 1.0 == 0.0) { spots += cage.at; tried = spots.size } }
    val r = cage.rooms; val lid = cage.at.z == cage.h.toDouble(); val far = (cage.at - from).len; val red = r.red.first; val redNow = "${tidy(red)} ml"
    val say = when (beat) {
        Beat.BET -> "This r'red tent' stands on the whole floor. How many tentfuls fill the box?"
        Beat.LOOK -> if (turned < 80) "Glass sheets run to the bead now. Turn the box and count the rooms." else "Six rooms, all alike. So each holds a sixth of the box."
        Beat.SIDE -> if (far < 0.5) "Pull the bead sideways. Watch what each colour gets." else if (cage.at.x == 3.0) "One y'yellow' room gives, the other takes. r'Red' leans, but its share does not stir." else "One b'blue' room gives, the other takes. r'Red' leans, but its share does not stir."
        Beat.UP -> if (far < 0.5) "Now pull it up, all the way to the lid." else if (!lid) "Each centimetre moves 12 ml from the r'red' room above to the one below." else "At the lid this tent is 'all the red' there is. ${if (bet == 3.0) "Three tentfuls, as you said." else "You said ${halves(bet)} tentfuls: it takes 3."}"
        Beat.CORNER -> if (!cage.corner) "Pull the bead into a corner. How many rooms are left?" else "One room of each colour is left. The other three are flat."
        Beat.APART -> if (said == null) "Three tents, and they look alike. Are they?" else if (spun.value < 1f) "A third of a turn, and one tent lies on the next." else "Three just alike, one for each direction. So a tent is a 'third'."
        Beat.LEAN -> "The tip slid to a corner of the lid. How much does the tent hold now?"
        Beat.TIP -> if (tried < 2) "Pull the tip along the lid, and watch r'red'." else "It is a pile of thin cards. They only slide, so ${if (guess == "same") "it holds just as much, as you said" else "it still holds just as much"}."
        Beat.WALLS -> if (tried == 0) "Now change the box. Is the tent still a third?" else "Still a third. Its floor and its height change with the box."
        Beat.MAKE -> if (filled == null) "Make a box whose tent holds '$goal ml'." else if (filled == goal * 3) "'$goal ml', just right." else "This tent holds ${thirds(filled!!)} ml. We want '$goal ml'."
        Beat.PANE -> if (tried < 2) "Pull the bead about. Can b'blue' ever get more than y'yellow'?" else "Half and half, wherever it goes: 'two' directions, two equal shares."
        Beat.SHARE -> "Now it is a box, with a third colour. What share is r'red'?"
        Beat.ANY -> if (tried < 2) "Pull the bead about, and see." else if (guess == "third") "A third each, as you said, wherever the bead goes." else "A third each, wherever the bead goes."
        Beat.TWO -> if (said == null) "A triangle is half of its box, a tent is a third. Why?" else if (said == "three") "Yes, one equal share for each direction: two halves, three 'thirds'." else "Slopes may change, but the share stays. Count the directions: 'three'."
        Beat.HUNT -> if (tried < 3) "Find a spot for the bead where r'red' is not a third of the box." else "${tried.coerceAtMost(9)} spots, and r'red' has 72 of 216 each time. Is there any other?"
        Beat.SLIDE -> if (far < 0.5) "Then why? First pull it sideways." else "Every r'red' card only slides. No card grows, so sideways changes nothing."
        Beat.LIFT -> if (far < 0.5) "Now pull it up or down." else "What the r'red' room below gains, the one above loses. Together: 72 ml."
        Beat.STRETCH -> if (tried == 0) "Now pull a wall." else "All three colours change by the same share. So a third stays a third."
        Beat.FOUR -> if (said == null) "Two directions, halves. Three, thirds. What if space had 'four'?" else if (said == "quarter") "Yes, a quarter. Nobody can see such a box, but the counting still works." else "One equal share for each direction: with four, a 'quarter'." }
    Place(say, air, high = 134, pad = { when (beat) {
        Beat.BET -> { val pen = remember { Pen() }; Bet(bet, if (bet == 1.0) "tentful" else "tentfuls", air, { c, q, full -> tentMark(c, q, full, pen) }) { bet = it }; Go("Let the bead sink", bet > 0) { stage.estimated(Sense.VOLUME, 1 / bet, 1 / 3.0); on() } }
        Beat.LOOK -> { if (turned >= 80) Sum("216 ÷ 6 = 36 ml", air); Reach { Soft("Turn it", air) { cage.turn += 60; turned += 45 }; Go("Now pull the bead", turned >= 80) { on() } } }
        Beat.SIDE -> Reach { Soft("1 cm left", air, enabled = cage.at.x > 0) { cage.at = cage.moved(0, -1.0); moved() }; Soft("1 cm right", air, enabled = cage.at.x < cage.w) { cage.at = cage.moved(0, 1.0); moved() }; Go("Now up", tried >= 2) { on() } }
        Beat.UP -> { if (lid) Sum("r'floor × height ÷ 3' = 36 × 6 ÷ 3 = 72 ml", air); Reach { if (!lid) Soft("1 cm up", air) { cage.at = cage.moved(2, 1.0); moved() }; if (!lid) Soft("To the lid", air) { cage.at = cage.moved(2, 9.0); moved() }; Go("Why just three?", lid) { on() } } }
        Beat.CORNER -> Reach { Soft("To a corner", air, enabled = !cage.corner) { cage.at = V3(6.0, 6.0, 6.0); moved() }; Go("Pull them apart", cage.corner) { on() } }
        Beat.APART -> { if (spun.value >= 1f) Sum("tent = floor × height ÷ 3", air); if (said == null) Go("Turn one onto the next") { said = "turn"; sounds.good() } else Go("Keep this", spun.value >= 1f) { stage.done(Keep.bead(1, cage, 0)) } }
        Beat.LEAN -> Reach { for ((id, text) in listOf("less" to "Less", "same" to "Just as much", "more" to "More")) Soft(text, air) { guess = id; on() } }
        Beat.TIP -> Reach { Soft("1 cm left", air, enabled = cage.at.x > 0) { cage.at = cage.moved(0, -1.0); moved() }; Soft("1 cm right", air, enabled = cage.at.x < cage.w) { cage.at = cage.moved(0, 1.0); moved() }; Go("Change the box", tried >= 2) { on() } }
        Beat.WALLS, Beat.STRETCH -> { Walls(cage, air) { tried++ }; Sum("${cage.w} × ${cage.d} × ${cage.h} ÷ 3 = ${thirds(cage.w * cage.d * cage.h)} ml", air); Go(if (beat == Beat.WALLS) "Now make one" else "One more question", tried >= 2) { on() } }
        Beat.MAKE -> { Walls(cage, air) { filled = null; tried++ }; if (filled == goal * 3) Go("Keep this") { stage.done(Keep.bead(2, cage, goal)) } else Go("Fill the tent", tried > 0 && filled == null) { filled = cage.w * cage.d * cage.h; if (filled == goal * 3) sounds.good() else sounds.thud() } }
        Beat.PANE -> Go("Give it height", tried >= 2) { on() }
        Beat.SHARE -> Reach { for ((id, text) in SHARES) Soft(text, air) { guess = id; on() } }
        Beat.ANY -> Go("But why?", tried >= 2) { on() }
        Beat.TWO -> if (said == null) Reach { Soft("A box has three directions", air) { said = "three"; sounds.good() }; Soft("A tent has steeper sides", air) { said = "steep" } } else Go("Keep this") { stage.done(Keep.bead(3, cage, 0)) }
        Beat.HUNT -> Reach { Soft("To a corner", air) { cage.at = V3(if (cage.at.x == 6.0) 0.0 else 6.0, if (cage.at.x == 6.0) 6.0 else 0.0, 6.0); moved() }; Go("There is none", tried >= 3) { on() } }
        Beat.SLIDE -> Reach { Soft("1 cm sideways", air) { cage.at = cage.moved(0, if (cage.at.x > 3) -1.0 else 1.0); moved() }; Go("And up?", far >= 0.9) { on() } }
        Beat.LIFT -> Reach { Soft("1 cm up", air, enabled = !lid) { cage.at = cage.moved(2, 1.0); moved() }; Soft("1 cm down", air, enabled = cage.at.z > 0) { cage.at = cage.moved(2, -1.0); moved() }; Go("And the walls?", far >= 0.9) { on() } }
        Beat.FOUR -> if (said == null) Reach { for ((id, text) in SHARES) Soft(text, air) { said = id; if (id == "quarter") sounds.good() } } else Go("Keep this") { stage.done(Keep.bead(4, cage, 0)) } } }) {
        val flat = beat == Beat.PANE; val walls = beat in setOf(Beat.WALLS, Beat.STRETCH, Beat.MAKE) && filled != goal * 3; val bars = beat !in setOf(Beat.BET, Beat.LEAN, Beat.SHARE, Beat.APART, Beat.MAKE, Beat.TWO, Beat.FOUR) && !(beat == Beat.LOOK && turned < 80)
        val rails = when (beat) { Beat.SIDE, Beat.TIP, Beat.SLIDE -> listOf(0, 1); Beat.UP, Beat.LIFT -> listOf(2); Beat.CORNER, Beat.HUNT, Beat.ANY -> listOf(0, 1, 2); Beat.PANE -> listOf(0, 1); else -> emptyList() }
        val strong = when (beat) { Beat.BET, Beat.LEAN, Beat.TIP, Beat.UP, Beat.WALLS, Beat.MAKE, Beat.LIFT, Beat.SLIDE, Beat.STRETCH, Beat.HUNT -> 0; Beat.SIDE, Beat.SHARE, Beat.ANY -> 0; Beat.APART, Beat.CORNER -> if (cage.corner) 3 else 0; else -> 0 }; val open = beat == Beat.TWO || beat == Beat.FOUR
        Column(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
            BoxScene(stage, cage, n, rails, turns = rails.isEmpty() && !walls, strong, Modifier.weight(1f).fillMaxWidth(), onTurned = { turned += it }, flat = flat, room = if (open) 1.5 else 0.0, only = { i -> beat !in setOf(Beat.BET, Beat.LEAN, Beat.WALLS, Beat.MAKE) || i == 0 }, stretch = if (walls) ({ a, by -> val now = listOf(cage.w, cage.d, cage.h)[a]; if (now + by in 2..10) { cage.wall(a, now + by); filled = null; tried++ } }) else null, over = { see, pen -> if (open) for ((a, far) in listOf(2 to cage.size.z, 0 to cage.size.x, 1 to cage.size.y)) for (s in listOf(-1.0, 1.0)) { val c = cage.size / 2.0; val e = see.at(c + AXES[a] * (s * (far / 2 + 1.2))); arrow(see.at(c), e, Color(0xFF1A0D0B), 8f); arrow(see.at(c), e, Glass.ROOMS[listOf(1, 2, 0)[a]], 4.5f) }
                if (beat == Beat.LOOK && turned >= 80) { val c = corners(6.0, 6.0, 6.0); for (i in (0..5).sortedBy { see.near(OUT[it]) }) { val m = c[WALLS[i][0]] + c[WALLS[i][2]]; val p = see.at(m * 0.36 + cage.bead * 0.28); drawCircle(Color(0xE61A0D0B), 13.dp.toPx(), p); drawCircle(Glass.ROOMS[i / 2], 13.dp.toPx(), p, style = Stroke(2.dp.toPx())); write(geo, "${i + 1}", p, display(18.sp, Glass.IVORY)) } }
                if (beat == Beat.LEAN || beat == Beat.TIP && tried < 1) { val c = corners(cage.size.x, cage.size.y, 0.0); val t = V3(cage.size.x / 2, cage.size.y / 2, cage.size.z); for (i in 0..3) edge(see, c[i], t, Glass.IVORY, 1.8f, dash = true) }
                if (beat == Beat.APART && spun.value > 0f) { val s = cage.size; val at = cage.at; val away = V3(if (at.x == 0.0) s.x else 0.0, if (at.y == 0.0) s.y else 0.0, if (at.z == 0.0) s.z else 0.0); val c = corners(s.x, s.y, s.z); val i = (0..5).filter { (listOf(at.z, s.z - at.z, at.x, s.x - at.x, at.y, s.y - at.y))[it] > 0.03 }[0]; val e = (ease(spun.value * 2) + ease(spun.value * 2 - 1)) * 120.0; val off = OUT[i] * cage.spread; fun go(v: V3) = spin(v + off, at, at - away, e)
                    val b = WALLS[i].map { go(c[it]) }; val tip = go(at); tent(see, b, tip, (b[0] + b[2]) * 0.375 + tip * 0.25, ((b[1] - b[0]) cross (b[2] - b[0])).unit.let { u -> if (u dot (b[0] - tip) < 0) -u else u }, Glass.IVORY, true, 0, pen, 1.dp.toPx(), 0.72f) } }) { moved() }
            if (bars) Bars(r, if (flat) "cm²" else "ml", air, Modifier.padding(top = 6.dp), flat) }
        if (beat == Beat.MAKE || beat == Beat.LEAN) Box(Modifier.align(Alignment.TopCenter)) { Sum("${cage.w} × ${cage.d} × ${cage.h} cm", air) } }
}

private val SHARES = listOf("half" to "Half", "third" to "A third", "quarter" to "A quarter")
internal fun thirds(n: Int) = tidy(n / 3.0)
/** One tent, drawn small, for a row of bets. */
internal fun DrawScope.tentMark(c: Offset, r: Float, full: Boolean, pen: Pen, color: Color = Glass.RED) { val px = 1.dp.toPx(); fun p(x: Float, y: Float) = c + Offset(x * r, y * r)
    pen.a.poly(listOf(p(-0.95f, 0.45f), p(0.25f, 0.85f), p(0.1f, -0.9f))); pen.b.poly(listOf(p(0.25f, 0.85f), p(0.95f, 0.3f), p(0.1f, -0.9f)))
    if (full) { drawPath(pen.a, color); drawPath(pen.b, shaded(color, 0.35f)) }; val line = if (full) Color(0xFF2A0F0A) else Color(0x99FFF0DC); for (q in listOf(pen.a, pen.b)) drawPath(q, line, style = Stroke(1.5f * px, join = StrokeJoin.Round)) }
/** Which length is chosen, and one step more or less of it. */
@Composable internal fun Walls(cage: Cage, air: Air, most: Int = 10, onStep: () -> Unit) { var axis by remember { mutableIntStateOf(2) }; val now = listOf(cage.w, cage.d, cage.h); fun go(by: Int) { cage.wall(axis, now[axis] + by); onStep() }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { Soft("−", air, enabled = now[axis] > 2, says = "1 cm less", modifier = Modifier.width(48.dp), tight = true) { go(-1) }; listOf("wide", "deep", "tall").forEachIndexed { i, t -> Soft("${now[i]} $t", air, on = i == axis, modifier = Modifier.weight(1f), tight = true) { axis = i } }; Soft("+", air, enabled = now[axis] < most, says = "1 cm more", modifier = Modifier.width(48.dp), tight = true) { go(1) } } }
