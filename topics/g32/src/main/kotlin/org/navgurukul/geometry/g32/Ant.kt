package org.navgurukul.geometry.g32

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Eye
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Scene3
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private val DOTTED = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(1f, 14f))
internal val THREAD = Color(0xFF2E3192); internal val CLAY = Color(0xFFC8643C)
/** The brick of the lesson lying down, and its three walks: over the front and the top, over two walls, and along an edge. */
internal val LAID = Brick(19, 9, 9); internal val NEAR = tenth(LAID.shortest.toDouble()); internal val WALL = tenth(LAID.line(Brick.Over.WALLS).toDouble()); internal val EDGE = tenth(LAID.faceThenEdge.toDouble())
private val PALE_CLAY = Color(0xFFF2D3BC)

/** A brick whose second face can swing up until it lies in one plane with the first, and a thread over the edge between them. */
@Stable internal class Block(val brick: Brick, over: Brick.Over, val still: Boolean, t: Double = -1.0) {
    var over by mutableStateOf(over); var bead by mutableDoubleStateOf(if (t < 0) brick.tight(over) else t); var open by mutableDoubleStateOf(0.0); var goal by mutableStateOf<Double?>(null); var pull by mutableStateOf<Double?>(null); val eye = Eye(home(over), 27.0)
    private fun home(o: Brick.Over) = if (o == Brick.Over.LEFT_TOP) -34.0 else 32.0
    fun away(to: Double) { if (still) { open = to; goal = null } else goal = to }
    fun tighten() { if (still) bead = brick.tight(over) else pull = brick.tight(over) }
    fun choose(o: Brick.Over) { over = o; bead = brick.tight(o); open = 0.0; goal = null; pull = null; eye.turn = home(o); eye.lift = 27.0 }
    val busy get() = goal != null || pull != null
    fun step(dt: Float) { goal?.let { g -> val by = dt / 1.1; open = if (g > open) min(g, open + by) else max(g, open - by); if (open == g) goal = null }; pull?.let { g -> val by = dt * 0.9; bead = if (g > bead) min(g, bead + by) else max(g, bead - by); if (bead == g) pull = null } }
    private val axis get() = brick.edge(over)
    private fun sign(): Double { val (p, q) = axis; val f = brick.solid.faces[brick.faces(over).second].map { brick.solid.corners[it] }; val c = f.reduce(V3::plus) / 4.0; val m = brick.solid.middle; return if ((spin(c, p, q - p, 90.0) far m) > (spin(c, p, q - p, -90.0) far m)) 90.0 else -90.0 }
    private val swing by lazy { Brick.Over.entries.associateWith { o -> this.over.let { was -> this.over = o; sign().also { this.over = was } } } }
    private fun moved(p: V3): V3 { val (a, b) = axis; val u = ease(open); return if (u == 0.0) p else spin(p, a, b - a, swing.getValue(over) * u) }
    fun faces(): List<List<V3>> = brick.solid.faces.mapIndexed { i, f -> f.map { brick.solid.corners[it] }.let { ps -> if (i == brick.faces(over).second) ps.map(::moved) else ps } }
    fun thread(t: Double = bead): List<V3> { val (p, q) = axis; return listOf(brick.a, p + (q - p) * t, moved(brick.b)) }
    fun length(t: Double = bead) = brick.via(over, t)
    fun sight(size: Size): Scene3 { val u = ease(open); val was = open; val flat = run { val (a, b) = axis; val s = swing.getValue(over); brick.solid.faces[brick.faces(over).first].map { brick.solid.corners[it] } + brick.solid.faces[brick.faces(over).second].map { spin(brick.solid.corners[it], a, b - a, s) } }; check(was == open)
        val turn = mix(eye.turn, if (over == Brick.Over.LEFT_TOP) -90.0 else 0.0, u); val lift = mix(eye.lift, 0.0, u); val r = turn * PI / 180; val x = V3(cos(r), sin(r), 0.0); val us = flat.map { it dot x }; val zs = flat.map { it.z }; val c0 = brick.solid.middle; val c1 = flat.reduce(V3::plus) / flat.size.toDouble() + x * ((us.max() + us.min()) / 2 - us.average()) + V3(0.0, 0.0, (zs.max() + zs.min()) / 2 - zs.average()); val reach = sqrt((brick.w * brick.w + brick.d * brick.d + brick.h * brick.h).toDouble()) / 2
        val k0 = min(size.width, size.height * 1.05f) * 0.385 / reach; val k1 = min(size.width * 0.70 / (us.max() - us.min()).coerceAtLeast(1.0), size.height * 0.78 / (zs.max() - zs.min()).coerceAtLeast(1.0)); return sight(turn, lift, c0 * (1 - u) + c1 * u, Offset(size.width / 2, size.height / 2), mix(k0, k1, u).toFloat()) } }

internal fun DrawScope.brick(v: Scene3, b: Block, path: Path, set: GeoSetter, ink: Color, sizes: Boolean, threads: List<Triple<List<V3>, Color, Int>>, bead: Boolean, real: Brick = b.brick) { val fs = b.faces(); val px = 1.dp.toPx(); val (f1, f2) = b.brick.faces(b.over); val u = ease(b.open)
    if (v.toward.z > 0.04) shade(v, fs, path, Color(0x33401808)); val away = BooleanArray(6) { outward(fs[it]) dot v.toward <= 1e-6 }
    for (f in order(v, fs)) { if (away[f] && u == 0.0) continue; val o = fs[f].map(v::at); val n = outward(fs[f]).let { if (away[f]) -it else it }; val c = shaded(if (f == f1 || f == f2) lerp(CLAY, PALE_CLAY, 0.62f) else CLAY, light(v, n)); path.shape(o); drawPath(path, c)
        for (i in 0 until 26) { val s = ((i * 37 + f * 11) % 97) / 97.0; val t = ((i * 61 + f * 29) % 89) / 89.0; drawCircle(Color(0x2E3A1206), (1f + i % 3) * px * 0.7f, o.at(0.04 + s * 0.92, 0.04 + t * 0.92)) }; path.shape(o); drawPath(path, Color(0xFF55220F), style = Stroke(2 * px, join = StrokeJoin.Round)) }
    if (u == 0.0) for (e in b.brick.solid.edges) if (away[e.left] && away[e.right]) { path.shape(listOf(v.at(b.brick.solid.corners[e.a]), v.at(b.brick.solid.corners[e.b])), false); drawPath(path, Color(0x8C55220F), style = Stroke(1.6f * px, pathEffect = DASH)) }
    val (p, q) = b.brick.edge(b.over); if (bead) drawLine(Color(0xFFFFE08A), v.at(p), v.at(q), 4 * px, StrokeCap.Round)
    for ((t, c, dash) in threads) { path.shape(t.map(v::at), false); drawPath(path, Color(0xB3FFFFFF), style = Stroke(7 * px, cap = StrokeCap.Round, join = StrokeJoin.Round)); drawPath(path, c, style = Stroke(3.6f * px, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = when (dash) { 1 -> DASH; 2 -> DOTTED; else -> null })) }
    val a = v.at(b.thread()[0]); val z = v.at(b.thread()[2]); ant(a, z - a); sugar(z); if (bead) { val m = v.at(b.thread()[1]); drawCircle(Color(0x59FFFFFF), 17 * px, m); drawCircle(Color.White, 11 * px, m); drawCircle(THREAD, 8.5f * px, m) }
    val big = display(17.sp, ink); val s = v.at(b.brick.solid.middle); fun out(at: Offset, by: Float): Offset { val d = at - s; val l = d.getDistance().coerceAtLeast(1f); return at + d / l * by }; geo(set, "A", out(a, 22 * px), big); val c0 = b.brick; if (u == 0.0 && c0.to != c0.d) { val e = v.at(V3(c0.w / 2.0, c0.d / 2.0, c0.h.toDouble())) - v.at(V3(c0.w / 2.0, -c0.d / 2.0, c0.h.toDouble())); val n = Offset(e.y, -e.x) / e.getDistance().coerceAtLeast(1f); val at = z + (if (n.y < 0) n else -n) * (22 * px); drawCircle(Color(0xE6FFF1E4), 11.5f * px, at); geo(set, "B", at, big) } else geo(set, "B", out(z, 22 * px), big)
    if (sizes) { val c = b.brick; val w = c.w / 2.0; val d = c.d / 2.0; val h = c.h.toDouble(); val dim: TextStyle = display(15.sp, ink)
        if (u == 0.0) { val right = v.toward.x > 0; geo(set, "${real.w} cm", out(v.at(V3(0.0, -d, 0.0)), 15 * px) + Offset(0f, 3 * px), dim); geo(set, "${real.d} cm", out(v.at(V3(if (right) w else -w, 0.0, 0.0)), 24 * px) + Offset(0f, 5 * px), dim); geo(set, "${real.h} cm", v.at(V3(if (right) -w else w, -d, h / 2)) + Offset((if (right) -26 else 26) * px, 0f), dim) }
        else if (u > 0.98) { val ps = fs[f1] + fs[f2]; val os = ps.map(v::at); val l = os.minOf { it.x }; val r = os.maxOf { it.x }; val t = os.minOf { it.y }; val bot = os.maxOf { it.y }; val wide = when (b.over) { Brick.Over.WALLS -> "${c.w} + ${c.d}"; Brick.Over.FRONT_TOP -> "${c.w}"; else -> "${c.d}" }; val high = when (b.over) { Brick.Over.WALLS -> "${c.h}"; Brick.Over.FRONT_TOP -> "${c.h} + ${c.d}"; else -> "${c.h} + ${c.w}" }; geo(set, wide, Offset((l + r) / 2, bot + 16 * px), dim); geo(set, high, Offset(if (b.over == Brick.Over.LEFT_TOP) l - 0f else r, (t + bot) / 2) + Offset((if (b.over == Brick.Over.LEFT_TOP) -30 else 30) * px, 0f), dim) } } }
private fun DrawScope.ant(at: Offset, to: Offset) { val u = to / to.getDistance().coerceAtLeast(1f); val n = Offset(-u.y, u.x); val r = 4.2f * 1.dp.toPx(); val c = Color(0xFF22120C); for ((i, k) in listOf(-1.7f, 0f, 1.5f).withIndex()) { val m = at + u * (k * r); drawCircle(c, r * listOf(1.15f, 0.75f, 0.9f)[i], m) }; for (k in listOf(-0.6f, 0f, 0.6f)) for (s in listOf(-1f, 1f)) { val m = at + u * (k * r); drawLine(c, m, m + n * (s * r * 2.1f) + u * (k * r * 1.2f), r * 0.3f, StrokeCap.Round) }; for (s in listOf(-1f, 1f)) drawLine(c, at + u * (2.1f * r), at + u * (3.3f * r) + n * (s * r * 0.9f), r * 0.26f, StrokeCap.Round) }
private fun DrawScope.sugar(at: Offset) { val r = 5.5f * 1.dp.toPx(); for ((x, y) in listOf(-0.9f to 0.2f, 0.9f to 0.2f, 0f to -0.9f)) { val o = at + Offset(x * r - r * 0.75f, y * r - r * 0.75f); drawRect(Color.White, o, Size(r * 1.5f, r * 1.5f)); drawRect(Color(0xFF7D6A62), o, Size(r * 1.5f, r * 1.5f), style = Stroke(r * 0.22f)) } }

/** The brick, with a bead to slide along the edge and, when it [opens], a face that a finger can lay flat. */
@Composable internal fun BoxWithConstraintsScope.BrickBench(b: Block, hour: Hour, slides: Boolean, opens: Boolean, more: List<Triple<List<V3>, Color, Int>> = emptyList(), mine: Boolean = true, sizes: Boolean = true, /** Whose sizes are written on it, when it is only a sketch. */ real: Brick = b.brick, onSlide: () -> Unit = {}) { val size = constraints.box(); val px = dp(1.dp); val path = remember { Path() }; val set = rememberGeo(); var from by remember { mutableDoubleStateOf(0.0) }; var start by remember { mutableStateOf(Offset.Zero) }
    rememberFrames(on = b.busy) { b.step(it) }
    fun along(at: Offset): Double { val (p, q) = b.brick.edge(b.over); val v = b.sight(size); val s = v.at(p); val d = v.at(q) - s; return (((at - s).x * d.x + (at - s).y * d.y) / d.getDistanceSquared()).toDouble().coerceIn(0.0, 1.0) }
    Canvas(Modifier.fillMaxSize().testTag("bead").semantics { contentDescription = "A brick ${real.w} by ${real.d} by ${real.h} centimetres" + if (slides) ", with a thread over an edge: ${tenth(b.length())} centimetres" else ""; if (slides) { progressBarRangeInfo = ProgressBarRangeInfo(b.bead.toFloat(), 0f..1f); setProgress { b.bead = it.toDouble().coerceIn(0.0, 1.0); onSlide(); true } } }
        .fingerFor(slides to opens, { at -> start = at; from = b.open; if (slides) b.pull = null; if (opens) b.goal = null; true }, { at, by -> if (slides) { b.bead = along(at); onSlide() } else if (opens) b.open = (from + (start.y - at.y) / (size.height * 0.45f)).coerceIn(0.0, 1.0) else if (b.open == 0.0) { b.eye.turn = (b.eye.turn - by.x / px * 0.4).coerceIn(-70.0, 70.0); b.eye.lift = (b.eye.lift + by.y / px * 0.3).coerceIn(10.0, 60.0) } }, { _, tapped -> if (opens && !(tapped && b.open == from)) b.away(if (b.open > 0.35) 1.0 else 0.0) })) {
        val v = b.sight(size); floor(v, hour.ink.copy(alpha = 0.09f), 6.0, 7); brick(v, b, path, set, hour.ink, sizes, (if (mine) listOf(Triple(b.thread(), THREAD, 0)) else emptyList()) + more, slides, real) } }

/** Three small pictures of what a thread might look like once two faces lie flat. */
@Composable private fun Shape(kind: Int, says: String, on: Boolean, modifier: Modifier, onTap: () -> Unit) = Press(onTap, modifier.height(82.dp).semantics { contentDescription = says }, color = if (on) Color(0xFFFFE394) else Color(0xFFFFF7EC), shape = androidx.compose.foundation.shape.CutCornerShape(9.dp), border = null) { Canvas(Modifier.fillMaxSize().padding(10.dp)) { val w = 1.dp.toPx(); val l = size.width * 0.16f; val r = size.width * 0.84f; val m = size.height / 2; drawRect(lerp(CLAY, PALE_CLAY, 0.7f), Offset(l, 0f), Size(r - l, size.height)); drawLine(Color(0xFF55220F), Offset(l, m), Offset(r, m), 1.5f * w); val a = Offset(l, size.height); val z = Offset(r, 0f); val p = Path().apply { moveTo(a.x, a.y); when (kind) { 0 -> lineTo(z.x, z.y); 1 -> { lineTo(l + (r - l) * 0.22f, m); lineTo(z.x, z.y) }; else -> cubicTo(l + (r - l) * 0.62f, size.height, r, size.height * 0.62f, z.x, z.y) } }; drawPath(p, THREAD, style = Stroke(3.4f * w, cap = StrokeCap.Round, join = StrokeJoin.Round)) } }

private enum class Go2 { SLIDE, BET, LAY, STRAIGHT, WALLS, OTHER, PICK3, TOLD3, LAY3, STAND, STOOD, ASK }
private fun pair(o: Brick.Over) = when (o) { Brick.Over.WALLS -> "Front + right"; Brick.Over.FRONT_TOP -> "Front + top"; Brick.Over.LEFT_TOP -> "Left + top" }
/** An ant, a brick and a thread: tight over an edge is straight on the flat sheet, but which sheet? */
@Composable internal fun AntWay(stage: Stage) { val hour = Hour.CLAY; val deep = stage.depth >= 3; val real = LAID; val sounds = LocalSounds.current
    var b by remember { mutableStateOf(Block(real, Brick.Over.FRONT_TOP, stage.still, if (deep) -1.0 else 1.0)) }; var now by remember { mutableStateOf(if (deep) Go2.PICK3 else Go2.SLIDE) }; var moved by remember { mutableStateOf(false) }; var note by remember { mutableStateOf("") }; var tries by remember { mutableIntStateOf(0) }; var bet by remember { mutableIntStateOf(-1) }; var tried by remember { mutableStateOf(emptySet<Brick.Over>()) }
    val q = remember { Make.walk(real, true, "a brick") }; val lazy = remember { Block(real, Brick.Over.WALLS, true) }
    if (now == Go2.ASK) { val w = remember { generateSequence { Make.brick(stage.rng, false) }.first { it.square(Brick.Over.WALLS) > it.square(it.best) }.let { Make.walk(it, true, "a box") }.also { stage.asked() } }; AskOne(stage, w, false, { t -> stage.answered(w, t.given, t.right, guess = t.guess, look = t.look, stage = 3) }) { stage.done(Keep.ant(deep)) }; return }
    val say = when (now) { Go2.SLIDE -> note.ifEmpty { "An ant at A, sugar at B. Slide the bead to make the thread 'shorter'." }
        Go2.BET -> "'$NEAR cm'. What shape will it be when the two pale faces lie flat?"
        Go2.LAY -> if (b.open < 1) "Slide 'up' to lay the top flat with the front." else ""
        Go2.STRAIGHT -> if (bet == 0) "'Straight', as you said. Any other line from A to B is longer." else "'Straight'! On a flat sheet, any other line from A to B is longer."
        Go2.WALLS -> "Now over the 'front' and 'right' walls. Is the tightest thread shorter?"
        Go2.OTHER -> if (b.open < 1) "Slide 'up' to lay the wall flat too." else "Straight again, but '$WALL cm'. So 'compare' the openings, too."
        Go2.PICK3 -> "Three ways for the ant, from A to B. Which thread is the 'shortest'?"
        Go2.TOLD3 -> if (bet == 2) "Yes: '$NEAR cm'. The other two only look as good." else "Measured: the 'dashed blue' one wins, with $NEAR cm. Why?"
        Go2.LAY3 -> if (b.open < 1) "Slide 'up' to lay the top flat with the front." else "On this sheet it is 'straight'. The walls give a straight line too, but $WALL cm."
        Go2.STAND -> if (note.isNotEmpty()) note else if (tried.isEmpty()) "Now it stands on end. Open two faces: which pair is best?" else if (tried.size < 2) "'${tenth(b.length())} cm' this way. Try another opening." else "'${tenth(b.length())} cm' this way. Which opening is best?"
        Go2.STOOD -> "Best is to add the two 'shorter' edges, 9 + 9, and go 19 the other way."
        Go2.ASK -> "" }
    Place(say, hour, high = 128, pad = { when (now) {
        Go2.SLIDE -> { Sum("thread '${tenth(b.length())} cm'", hour); Reach { Pick("‹", says = "Bead left", enabled = b.bead > 0) { b.bead = (b.bead - 0.05).coerceAtLeast(0.0); moved = true }; Pick("›", says = "Bead right", enabled = b.bead < 1) { b.bead = (b.bead + 0.05).coerceAtMost(1.0); moved = true }
            Go("The shortest", enabled = moved && b.pull == null) { if (b.length() - b.length(real.tight(b.over)) < 0.12) { sounds.good(); b.bead = real.tight(b.over); now = Go2.BET; note = "" } else if (++tries < 3) note = "It can be 'shorter' still. Watch the number while you slide." else { b.tighten(); note = "Pulled tight: '$NEAR cm'. No shorter over this edge."; tries = 0; moved = true } } } }
        Go2.BET -> { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) { listOf("One straight line", "Bent at the edge", "A curve").forEachIndexed { i, s -> Shape(i, s, bet == i, Modifier.weight(1f)) { bet = i } } }; Go("That one", enabled = bet >= 0) { now = Go2.LAY } }
        Go2.LAY -> { Sum("thread '$NEAR cm'", hour); Go("Lay it flat", enabled = b.goal == null && b.open < 1) { b.away(1.0) } }
        Go2.STRAIGHT -> { Sum("thread '$NEAR cm'", hour); Go("Go on") { bet = -1; b = Block(real, Brick.Over.WALLS, stage.still); now = Go2.WALLS } }
        Go2.WALLS -> Reach { Pick("Shorter", on = bet == 0) { bet = 0; now = Go2.OTHER }; Pick("The same", on = bet == 1) { bet = 1; now = Go2.OTHER }; Pick("Longer", on = bet == 2) { bet = 2; now = Go2.OTHER } }
        Go2.OTHER -> { Sum(if (b.open < 1) "front + top '$NEAR cm'" else "front + top '$NEAR',  walls '$WALL cm'", hour); if (b.open < 1) Go("Lay it flat", enabled = b.goal == null) { b.away(1.0) } else Go("One for you") { now = Go2.ASK } }
        Go2.PICK3 -> { Reach { Pick("Red dots", on = bet == 0, says = "Red dotted thread: across the front, then along an edge") { bet = 0 }; Pick("Green", on = bet == 1, says = "Green thread: over the two walls") { bet = 1 }; Pick("Blue dashes", on = bet == 2, says = "Blue dashed thread: over the front and the top") { bet = 2 } }; Go("That one", enabled = bet >= 0) { stage.answered(q, when (bet) { 0 -> real.faceThenEdge.show(); 1 -> real.line(Brick.Over.WALLS).show(); else -> q.answer }, guess = 1.0 / 3, stage = 3); now = Go2.TOLD3 } }
        Go2.TOLD3 -> { Sum("c'$EDGE'   f'$WALL'   '$NEAR cm'", hour); Go("See why") { now = Go2.LAY3 } }
        Go2.LAY3 -> { Sum("thread '$NEAR cm'", hour); if (b.open < 1) Go("Lay it flat", enabled = b.goal == null) { b.away(1.0) } else Go("Go on") { b = Block(Brick(9, 9, 19), Brick.Over.LEFT_TOP, stage.still); now = Go2.STAND } }
        Go2.STAND -> { Reach { for (o in Brick.Over.entries) Pick(pair(o), on = o in tried && b.over == o, enabled = !b.busy) { note = ""; b.choose(o); tried = tried + o; b.away(1.0) } }; Go("This is best", enabled = tried.size >= 2 && !b.busy) { if (b.over == Brick.Over.WALLS) { sounds.good(); now = Go2.STOOD } else note = "'${tenth(b.length())} cm' here. One of the three openings gives '$NEAR cm'." } }
        Go2.STOOD -> { Sum("9 + 9 and 19: '$NEAR cm'", hour); Go("One for you") { now = Go2.ASK } }
        Go2.ASK -> {} } }) { val three = now == Go2.PICK3 || now == Go2.TOLD3; val more = if (three) listOf(Triple(listOf(real.a, V3(real.w / 2.0, -real.d / 2.0, real.h.toDouble()), real.b), hour.cut, 2), Triple(lazy.thread(), Color(0xFF07786E), 0), Triple(b.thread(), THREAD, 1)) else emptyList()
        BrickBench(b, hour, slides = now == Go2.SLIDE, opens = now == Go2.LAY || now == Go2.LAY3 && b.open < 1 || now == Go2.OTHER && b.open < 1, more = more, mine = !three && (now != Go2.STAND || tried.isNotEmpty())) { moved = true; note = "" } }
    LaunchedEffect(now, b.open == 1.0) { if (now == Go2.LAY && b.open == 1.0) now = Go2.STRAIGHT }
}
