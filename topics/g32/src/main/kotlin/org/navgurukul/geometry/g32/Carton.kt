package org.navgurukul.geometry.g32

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Eye
import org.navgurukul.geometry.kit.geo.Scene3
import org.navgurukul.geometry.kit.latest
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** What a finger does to the carton now. */
internal enum class Act { LOOK, CUT, LAY, CLOSE, SIDES }

/** A carton on the table: which edges are cut, which panels hang loose, and how far it has been laid flat. */
@Stable internal class Carton(val shell: Shell, turn: Double, lift: Double, val still: Boolean, first: Set<Int> = emptySet(), val root: Int = 0, shut: Boolean = false) {
    val eye = Eye(turn, lift); val solid = shell.solid
    var cut by mutableStateOf(first); private set
    var hang = shell.hang(first, root); private set
    var loose by mutableStateOf(shell.loose(first, root)); private set
    private val at = DoubleArray(solid.edges.size); private val pace = DoubleArray(solid.edges.size)
    /** 0 as a box, 1 flat on the table. */
    var flat by mutableFloatStateOf(0f)
    /** Where [flat] is going by itself, once the finger has let go. */
    var goal by mutableStateOf<Float?>(null); private set
    /** Where it was sent, until someone has heard that it came there. */
    var sent by mutableStateOf<Float?>(null)
    var busy by mutableStateOf(first.isNotEmpty()); private set
    private var beat by mutableIntStateOf(0)
    /** The piece a cut has taken off, and how far it has fallen; the squeeze of a hand that presses down. */
    var fallen by mutableStateOf(emptySet<Int>()); var fall by mutableFloatStateOf(0f); var squeeze by mutableFloatStateOf(0f)
    /** Both ways each edge appears: on which panel, and as which of its sides. */
    val sides: List<List<Pair<Int, Int>>> = solid.edges.indices.map { e -> shell.faces.flatMap { f -> shell.along[f].indices.filter { shell.along[f][it] == e }.map { f to it } } }
    val done get() = shell.liesFlat(cut)
    /** Loose panels are held shut: once the box has been closed again, so that every red side lies on its twin, or to show the cuts on a whole box. */
    var held by mutableStateOf(shut); private set
    fun hold(shut: Boolean) { held = shut; if (still) settle() else busy = true }
    private fun settle() { for (e in at.indices) at[e] = if (e in loose && !held) AJAR else 0.0; beat++ }
    init { if (still) settle() }

    fun put(now: Set<Int>) { cut = now; hang = shell.hang(now, root); loose = shell.loose(now, root); if (still) settle(); for (e in at.indices) if (e in now) { at[e] = 0.0; pace[e] = 0.0 }; busy = true; beat++ }
    /** Lets it go on to flat (1) or back to a box (0). */
    fun go(to: Float) { sent = to; held = to == 0f && done; if (still) settle(); if (still) { flat = to; goal = null; beat++ } else { goal = to; busy = true } }
    fun hold() { goal = null; sent = null }
    fun step(dt: Float) { var moving = false
        for (e in at.indices) { val want = if (e in loose && !held) AJAR else 0.0; if (at[e] == want && pace[e] == 0.0) continue; pace[e] += ((want - at[e]) * 190 - pace[e] * 11) * dt; at[e] += pace[e] * dt; if (abs(at[e] - want) < 0.002 && abs(pace[e]) < 0.02) { at[e] = want; pace[e] = 0.0 } else moving = true }
        goal?.let { g -> val by = dt / 1.05f; flat = if (g > flat) min(g, flat + by) else maxOf(g, flat - by); if (flat == g) goal = null else moving = true }
        busy = moving; beat++ }
    fun open(e: Int): Double = at[e] + (1 - at[e]) * ease(flat.toDouble())
    /** The panels as they are now. */
    fun faces(): List<List<V3>> { beat; val fs = shell.posed(hang) { if (it in loose) open(it) else 0.0 }; if (squeeze == 0f && fall == 0f) return fs; val q = squeeze.toDouble(); val u = fall.toDouble(); val s = if (u < 0.4) ease(u / 0.4) else if (u < 0.7) 1.0 else ease((1 - u) / 0.3)
        val side = V3(cos(eye.turn * PI / 180), sin(eye.turn * PI / 180), 0.0); val away = fallen.map { solid.normal(it) }.fold(V3.O) { a, b -> a + b }.unit
        return fs.mapIndexed { i, f -> val o = if (i in fallen) away * (0.55 * s) + side * (0.35 * s) else V3.O; f.map { p -> V3(p.x * (1 + 0.10 * q) + 0.10 * q * p.z, p.y * (1 + 0.10 * q), p.z * (1 - 0.22 * q)) + o } } }
    private var matFor: Set<Int>? = null; private var matPoints: List<V3> = emptyList()
    private fun lying(): List<V3> { if (matFor != cut) { matFor = cut; matPoints = shell.posed(hang) { 1.0 }.let { fs -> shell.faces.flatMap { fs[it] } } }; return matPoints }
    fun sight(size: Size): Scene3 { val mid = Offset(size.width / 2, size.height / 2); val k0 = min(size.width, size.height) * 0.37f / solid.reach.toFloat(); if (flat == 0f || !done) return sight(eye.turn, eye.lift, solid.middle, mid, k0)
        val t = ease(flat.toDouble()); val r = eye.turn * PI / 180; val x = V3(cos(r), sin(r), 0.0); val y = V3(-sin(r), cos(r), 0.0); val ps = lying(); val us = ps.map { it dot x }; val vs = ps.map { it dot y }; val w = us.max() - us.min(); val h = vs.max() - vs.min(); val c = x * ((us.max() + us.min()) / 2) + y * ((vs.max() + vs.min()) / 2)
        val zoom = ease(flat * 1.7); val k1 = min(size.width * 0.92f / w, size.height * 0.92f / h).toFloat().coerceAtMost(k0 * 1.05f); return sight(eye.turn, mix(eye.lift, 90.0, t), solid.middle * (1 - t) + c * t, mid, mix(k0.toDouble(), k1.toDouble(), zoom).toFloat()) }
    /** The way to stand so that both panels at edge e are seen: from below, if one of them is the bottom. */
    suspend fun face(e: Int, ms: Int) { val n = solid.normal(solid.edges[e].left) + solid.normal(solid.edges[e].right); val to = if (abs(n.x) + abs(n.y) < 0.1) eye.turn else atan2(n.x, -n.y) * 180 / PI + 18; val up = if (n.z < -0.2) -28.0 else if (n.z > 0.2) 34.0 else 24.0; if (still) { eye.turn = to; eye.lift = up } else eye.go(to, up, ms) }
    fun edgeName(e: Int) = solid.edges[e].let { "Edge ${e + 1}: ${name(it.left)} and ${name(it.right)}" }
    fun name(f: Int) = solid.faceName(f).let { if (it == "side") "side ${f - (if (solid.name.endsWith("pyramid")) 0 else 1)}" else it }
    companion object { const val AJAR = 0.24 } }

/** The part of an edge that is being slit right now: from where to where, as shares of its length. */
internal class Slit(val edge: Int, val from: Float, val to: Float) { val share get() = to - from }

/**
 * Draws a carton: tape on every edge that holds, two red lips where it was cut, teal creases where it folds. [marks]: (panel, edge) lit up. [see] lets one look through it.
 */
internal fun DrawScope.carton(v: Scene3, c: Carton, card: Card, path: Path, slit: Slit? = null, chosen: Int? = null, glow: Set<Int> = emptySet(), marks: Map<Pair<Int, Int>, Color> = emptyMap(), see: Float = 1f, prints: Boolean = true, shadow: Boolean = true, hidden: Boolean = true) {
    val fs = c.faces(); val shown = c.shell.faces; val flat = c.flat; val px = 1.dp.toPx()
    if (shadow) shade(v, shown.map { fs[it] }, path)
    val away = BooleanArray(fs.size) { outward(fs[it]) dot v.toward <= 1e-6 }
    for (f in order(v, fs, shown)) { val o = fs[f].map(v::at); val n = o.size; val mid = o.reduce(Offset::plus) / n.toFloat(); val normal = outward(fs[f]).let { if (away[f]) -it else it }; val l = light(v, normal); path.shape(o)
        val base = if (away[f]) card.ins else card.out; drawPath(path, shaded(if (f in glow) lerp(base, Color(0xFFFFC02E), 0.62f) else base, l).copy(alpha = if (see < 1f && away[f] && flat < 0.02f) see * 0.5f else see)); if (f in glow) strokes(path, o, 13 * px, Color(0x558A5200), 3 * px)
        if (prints && !away[f]) print(o, f, path, Color(0x8C7A4C1E))
        for (k in 0 until n) { val e = c.shell.along[f][k]; val a = o[k]; val b = o[(k + 1) % n]; val cutHere = e in c.cut
            if (e !in c.shell.joints) { drawLine(card.line, a, b, 2 * px, StrokeCap.Round); continue }
            marks[f to e]?.let { g -> val (p, q) = lip(a, b, mid, 5 * px); drawLine(g.copy(alpha = 0.9f), p, q, 11 * px, StrokeCap.Round) }
            if (cutHere) { val (p, q) = lip(a, b, mid, 1.9f * px); drawLine(card.cut, p, q, 3.4f * px, StrokeCap.Round); continue }
            val open = if (e in c.loose) c.open(e) else 0.0
            if (open < 0.6) { val w = 0.075f; val i = (o[(k + n - 1) % n] - a) * w + a; val j = (o[(k + 2) % n] - b) * w + b; path.shape(listOf(a, b, j, i)); drawPath(path, shaded(card.tape, l).copy(alpha = (0.62f * see * (1 - open / 0.6)).toFloat())) }
            if (e == chosen) { val (p, q) = lip(a, b, mid, 4 * px); drawLine(Color(0xFFFFC02E), p, q, 9 * px, StrokeCap.Round) }
            drawLine(if (open > 0.1) lerp(card.line, card.fold, ((open - 0.1) * 2.2).toFloat().coerceIn(0f, 1f)) else card.line, a, b, (if (open > 0.3) 3.2f else 2.6f) * px, StrokeCap.Round)
            if (slit != null && slit.edge == e) { val whole = c.solid.edges[e]; val along = c.solid.faces[f][k] == whole.a; val s = if (along) slit.from else 1 - slit.to; val t = if (along) slit.to else 1 - slit.from; val p = a + (b - a) * s; val q = a + (b - a) * t; drawLine(shaded(base, l * 0.8f), p, q, 4 * px, StrokeCap.Round); val (x, y) = lip(p, q, mid, 3.1f * px); drawLine(card.cut, x, y, 3.6f * px, StrokeCap.Round) } } }
    val veil = (1 - flat * 5).coerceIn(0f, 1f); if (hidden && veil > 0) for (e in c.shell.joints) { val (f, k) = c.sides[e][0]; val g = c.sides[e][1].first; if (!away[f] || !away[g]) continue; val p = fs[f]; path.shape(listOf(v.at(p[k]), v.at(p[(k + 1) % p.size])), false)
        drawPath(path, (if (e == chosen) Color(0xFFFFB727) else if (e in c.cut) card.cut else card.line).copy(alpha = (if (e == chosen || e in c.cut) 0.9f else 0.5f) * veil), style = androidx.compose.ui.graphics.drawscope.Stroke((if (e == chosen) 4 else 2) * px, pathEffect = DASH)) }
}

/** A place only tests and screen readers can press; it follows what it names without redrawing the rest. */
@Composable internal fun Ghost(says: String, at: () -> Offset, size: Dp = 44.dp, enabled: Boolean = true, onTap: () -> Unit) { val go = latest(onTap); val h = dp(size) / 2
    Box(Modifier.offset { val p = at(); IntOffset((p.x - h).roundToInt(), (p.y - h).roundToInt()) }.size(size).semantics { contentDescription = says; if (enabled) onClick { go.f(); true } }) }

/** A carton to work on. In [Act.CUT] a finger along an edge slits its tape, anywhere else it turns the carton. */
@Composable
internal fun BoxWithConstraintsScope.CartonBench(c: Carton, act: Act, hour: Hour, card: Card = Card.KRAFT, chosen: Int? = null, onChoose: (Int?) -> Unit = {}, onSlit: (Int) -> Unit = {}, onLaid: (Boolean) -> Unit = {}, onSide: (Pair<Int, Int>) -> Unit = {}, glow: Set<Int> = emptySet(), marks: Map<Pair<Int, Int>, Color> = emptyMap(), see: Float = 1f, prints: Boolean = true, light: Boolean = true, turns: Boolean = true, over: DrawScope.(Scene3) -> Unit = {}) {
    val size = constraints.box(); val px = dp(1.dp); val path = remember { Path() }; val pool = remember(size) { lamp(size) }; val buzz = rememberBuzz(); val sounds = LocalSounds.current
    var slit by remember { mutableStateOf<Slit?>(null) }; var start by remember { mutableFloatStateOf(0f) }; var from by remember { mutableFloatStateOf(0f) }; var used by remember { mutableStateOf(false) }
    rememberFrames(on = c.busy) { c.step(it) }
    val told = latest(onLaid)
    LaunchedEffect(c, c.sent, c.goal, c.flat == 0f || c.flat == 1f) { val to = c.sent; if (to != null && c.goal == null && c.flat == to) { c.sent = null; told.f(to == 1f) } }
    fun ends(e: Int, v: Scene3, fs: List<List<V3>>): Pair<Offset, Offset> { val (f, k) = c.sides[e][0]; val p = v.at(fs[f][k]); val q = v.at(fs[f][(k + 1) % fs[f].size]); return if (c.solid.faces[f][k] == c.solid.edges[e].a) p to q else q to p }
    fun nearest(at: Offset): Int? { val v = c.sight(size); val fs = c.faces(); val seen = c.shell.faces.filter { outward(fs[it]) dot v.toward > 0.02 }.toSet(); return c.shell.joints.filter { e -> e !in c.cut && c.sides[e].any { it.first in seen } }.map { e -> val (a, b) = ends(e, v, fs); e to off(at, a, b) }.minByOrNull { it.second }?.takeIf { it.second < 24 * px }?.first }
    fun share(e: Int, at: Offset): Float { val (a, b) = ends(e, c.sight(size), c.faces()); val d = b - a; val l = d.getDistanceSquared(); return if (l < 1f) 0f else (((at - a).x * d.x + (at - a).y * d.y) / l).coerceIn(0f, 1f) }
    fun turn(by: Offset) { c.eye.turn -= by.x / px * 0.5; if (c.flat < 0.5f) c.eye.lift = (c.eye.lift + by.y / px * 0.4).coerceIn(min(7.0, c.eye.lift), 82.0) }
    fun done(e: Int) { slit = null; used = true; buzz(); sounds.pop(); onSlit(e) }
    Canvas(Modifier.fillMaxSize().testTag("carton").semantics { contentDescription = "A carton: ${c.cut.size} edges cut, ${c.shell.joints.size - c.cut.size} still joined" }.fingerFor(act, onDown = { at -> used = false; slit = null; from = c.flat; start = at.y
        if (act == Act.CUT) nearest(at)?.let { e -> val s = share(e, at); slit = Slit(e, s, s) } else if (act == Act.LAY || act == Act.CLOSE) c.hold(); true },
        onMove = { at, by -> val s = slit; when { used -> {}
            act == Act.CUT && s != null -> { val t = share(s.edge, at); val n = Slit(s.edge, min(s.from, t), maxOf(s.to, t)); slit = n; if (n.share > 0.92f) done(n.edge) }
            act == Act.LAY || act == Act.CLOSE -> c.flat = (from + (at.y - start) / (size.height * 0.42f)).coerceIn(0f, 1f)
            turns -> turn(by) } },
        onUp = { at, tapped -> val s = slit; slit = null; when { used -> {}
            act == Act.CUT && tapped -> onChoose(nearest(at))
            act == Act.CUT && s != null && s.share >= 0.6f -> done(s.edge)
            act == Act.LAY || act == Act.CLOSE -> if (!tapped || c.flat != from) c.go(if (act == Act.LAY) (if (c.flat > 0.4f) 1f else 0f) else if (c.flat < 0.6f) 0f else 1f)
            act == Act.SIDES && tapped -> { val v = c.sight(size); val fs = c.faces(); c.cut.flatMap { c.sides[it] .map { (f, k) -> val o = fs[f].map(v::at); val mid = o.reduce(Offset::plus) / o.size.toFloat(); val (p, q) = lip(o[k], o[(k + 1) % o.size], mid, 6 * px); (f to c.shell.along[f][k]) to off(at, p, q) } }.minByOrNull { it.second }?.takeIf { it.second < 30 * px }?.let { onSide(it.first) } } } })) {
        val v = c.sight(size); if (light) drawRect(pool, Offset(-size.width, -size.height), Size(size.width * 3, size.height * 3)); floor(v, hour.ink.copy(alpha = if (hour.dark) 0.075f else 0.10f)); carton(v, c, card, path, slit, chosen, glow, marks, see, prints); over(v) }
    if (act == Act.CUT) for (e in c.shell.joints) if (e !in c.cut) androidx.compose.runtime.key(e) { Ghost(c.edgeName(e), { val (a, b) = ends(e, c.sight(size), c.faces()); (a + b) / 2f }) { onChoose(e) } }
    if (act == Act.SIDES) for (e in c.cut) for ((f, k) in c.sides[e]) androidx.compose.runtime.key(e, f) { Ghost("Red side ${e + 1}${if (c.sides[e][0].first == f) "a" else "b"}", { val v = c.sight(size); val o = c.faces()[f].map(v::at); (o[k] + o[(k + 1) % o.size]) / 2f }) { onSide(f to e) } }
    if (turns && act != Act.SIDES && act != Act.LAY && act != Act.CLOSE) { Pick("‹", says = "Turn left", modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)) { c.eye.turn -= 30 }; Pick("›", says = "Turn right", modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp)) { c.eye.turn += 30 } }
}

/** Plays a piece falling off and being taped back, or a hand that presses and gives up. */
@Composable internal fun Mishap(c: Carton, key: Any?, falls: Set<Int>?, after: () -> Unit) { val then = latest(after); LaunchedEffect(key) { if (key == null) return@LaunchedEffect
    if (falls != null) { c.fallen = falls; if (c.still) { c.fall = 0.55f; delay(1400) } else androidx.compose.animation.core.animate(0f, 1f, animationSpec = androidx.compose.animation.core.tween(1900, easing = androidx.compose.animation.core.LinearEasing)) { v, _ -> c.fall = v }; c.fall = 0f; c.fallen = emptySet() }
    else if (!c.still) { androidx.compose.animation.core.animate(0f, 1f, animationSpec = androidx.compose.animation.core.tween(260)) { v, _ -> c.squeeze = v }; androidx.compose.animation.core.animate(1f, 0f, animationSpec = androidx.compose.animation.core.spring(0.3f, 260f)) { v, _ -> c.squeeze = v }; c.squeeze = 0f }
    then.f() } }
/** Which corner of a square panel on paper each side of a cube's mat is: the kit counts a panel's sides from its own first corner, [Mat] from below. */
internal fun Carton.code(m: Mat, f: Int, e: Int): Int { val fs = shell.posed(hang) { 1.0 }; val o = fs[root].let { q -> q.reduce(V3::plus) / q.size.toDouble() }; val side = solid.corners.maxOf { it.z }; val k = shell.along[f].indexOf(e); val p = (fs[f][k] + fs[f][(k + 1) % 4]) / 2.0; val at = P((p.x - o.x) / side + 0.5, (p.y - o.y) / side + 0.5); return (0..3).map { f * 4 + it }.minBy { m.mid(it) far at } }
