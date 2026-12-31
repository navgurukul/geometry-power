package org.navgurukul.geometry.kit.geo

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.Solid
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.core.geo.holds
import org.navgurukul.geometry.core.geo.hull
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.latest
import org.navgurukul.geometry.kit.rememberFrames
import java.util.WeakHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/** Where we look from, in degrees: [turn] walks round the solid (0 from the front, 90 from the right), [lift] climbs above it (90 from the top). */
@Stable
class Eye(turn: Double = 28.0, lift: Double = 24.0) { var turn by mutableDoubleStateOf(turn); var lift by mutableDoubleStateOf(lift)
    /** Glides to a new place, the short way round. For [Solid.FRONT] and the like: `eye.go(Solid.TOP)`. */
    suspend fun go(turn: Double, lift: Double, ms: Int = 500) { val t0 = this.turn; val l0 = this.lift; var by = (turn - t0) % 360; if (by > 180) by -= 360; if (by < -180) by += 360; animate(0f, 1f, animationSpec = tween(ms)) { k, _ -> this.turn = t0 + by * k; this.lift = l0 + (lift - l0) * k } }
    suspend fun go(from: V3, ms: Int = 500) { val l = asin((from.z / from.len).coerceIn(-1.0, 1.0)) * 180 / PI; go(if (abs(l) > 89.9) 0.0 else atan2(from.x, -from.y) * 180 / PI, l, ms) } }
@Composable fun rememberEye(turn: Double = 28.0, lift: Double = 24.0) = remember { Eye(turn, lift) }

/** Space seen by an [eye], laid on a [plot] whose middle is [about]. Parallel edges stay parallel: nothing shrinks with distance. */
class Scene3(val plot: Plot, turn: Double, lift: Double, val about: V3) {
    constructor(plot: Plot, eye: Eye, about: V3) : this(plot, eye.turn, eye.lift, about)
    private val t = turn * PI / 180; private val l = lift * PI / 180
    val right = V3(cos(t), sin(t), 0.0)
    /** From the solid to the eye. */
    val toward = V3(sin(t) * cos(l), -cos(t) * cos(l), sin(l))
    val up = toward cross right
    /** A place in space as a place on the plot, for tags and all the flat drawing. */
    fun flat(v: V3) = (v - about).let { P(it dot right, it dot up) }
    fun at(v: V3) = plot.at(flat(v))
    /** Bigger is nearer to us. */
    fun near(v: V3) = (v - about) dot toward
    companion object { /** Room for a solid however it is turned. */ fun fit(solid: Solid, eye: Eye, size: Size, pad: Float) = fit(solid.middle, solid.reach, eye, size, pad)
        fun fit(about: V3, reach: Double, eye: Eye, size: Size, pad: Float) = Scene3(Plot.fit(Span(P(-reach, -reach), P(reach, reach)), size, pad), eye, about) } }

/** A piece of a solid someone has touched. For round solids a face is a whole real face (the side of a can) and an edge a whole rim. */
sealed interface Pick { data class Face(val skin: Int) : Pick; data class Edge(val i: Int) : Pick; data class Corner(val i: Int) : Pick
    enum class Kind { FACE, EDGE, CORNER }
    companion object { val ALL = Kind.entries.toSet() } }

/** What drawing needs to know of a solid, worked out once. */
private class Mesh(val s: Solid) {
    class E(val a: Int, val b: Int, val l: Int, val r: Int, val real: Boolean)
    val normals = s.faces.indices.map { s.normal(it) }
    val edges: List<E> = run { val seen = HashMap<Long, Int>(); val out = ArrayList<E>(); s.faces.forEachIndexed { i, f -> for (k in f.indices) { val a = f[k]; val b = f[(k + 1) % f.size]; val j = seen.remove(b * 1000003L + a); if (j == null) seen[a * 1000003L + b] = i else out += E(b, a, j, i, s.skins[j] != s.skins[i]) } }; out }
    /** Which rim each edge is part of, named by the first of its pieces. */
    val rim: List<Int> = s.edges.map { e -> if (!s.round) -1 else s.edges.indexOfFirst { setOf(s.skins[it.left], s.skins[it.right]) == setOf(s.skins[e.left], s.skins[e.right]) } }.mapIndexed { i, r -> if (r < 0) i else r }
    val points: List<Int> = if (!s.round) s.corners.indices.toList() else { val with = HashMap<Int, MutableList<Int>>(); s.faces.forEachIndexed { i, f -> for (v in f) with.getOrPut(v) { ArrayList() } += i }
        if (s.name == "sphere") emptyList() else s.corners.indices.filter { v -> abs(s.corners[v].x) + abs(s.corners[v].y) < 1e-9 * s.reach && with[v].orEmpty().let { f -> f.size > 2 && f.map { s.skins[it] }.toSet().size == 1 } } }
}
private val meshes = WeakHashMap<Solid, Mesh>()
private fun mesh(s: Solid) = meshes.getOrPut(s) { Mesh(s) }
private val fill = Paint().apply { isAntiAlias = false } // so that neighbouring pieces of a curved face show no seams; the ink covers the rough outer edge

/** Light comes from over the left shoulder. */
private fun lit(view: Scene3, n: V3) = max(0.0, (n dot view.right) * -0.42 + (n dot view.up) * 0.66 + (n dot view.toward) * 0.62).toFloat()
private fun shade(c: Color, light: Float) = lerp(Color.White, c, 0.10f + 0.52f * (1 - light).coerceIn(0f, 1f)).copy(alpha = c.alpha)

/**
 * Draws a solid. [color] is its paint, or [paint] face by face (by real face, see [Solid.skins]; null for the usual). [glass] lets you see through: draw what is inside
 * first. [hidden] dashes the edges behind. Pieces in [chosen] light up. Draw several in one [view], furthest first.
 */
fun DrawScope.solid(view: Scene3, s: Solid, color: Color = Ella.purple, ink: Color = Ella.ink, glass: Boolean = false, hidden: Boolean = true, edges: Boolean = true, width: Dp = Nib.line, chosen: Collection<Pick> = emptyList(), glow: Color = Ella.sun, paint: (Int) -> Color? = { null }) {
    if (s.name == "sphere") { ball(view, s, color, ink, glass, hidden, width, chosen, glow, paint); return }
    val m = mesh(s); val o = s.corners.map(view::at); val front = BooleanArray(s.faces.size) { m.normals[it] dot view.toward > 1e-9 }; val canvas = drawContext.canvas; val path = Path()
    fun face(i: Int, see: Float) { val skin = s.skins[i]; val c = if (chosen.any { it is Pick.Face && it.skin == skin }) glow else paint(skin) ?: color
        path.rewind(); s.faces[i].forEachIndexed { k, v -> if (k == 0) path.moveTo(o[v].x, o[v].y) else path.lineTo(o[v].x, o[v].y) }; path.close(); fill.color = shade(c, lit(view, if (front[i]) m.normals[i] else -m.normals[i])).let { it.copy(alpha = it.alpha * see) }; canvas.drawPath(path, fill) }
    val w = width.toPx(); fun edge(e: Mesh.E, w: Float) = drawLine(ink, o[e.a], o[e.b], w, StrokeCap.Round)
    fun shows(e: Mesh.E) = if (e.real) front[e.l] || front[e.r] else front[e.l] != front[e.r]
    if (glass) for (i in s.faces.indices) if (!front[i]) face(i, 0.30f)
    val behind = if (hidden && edges) m.edges.filter { it.real && !front[it.l] && !front[it.r] } else emptyList()
    for (e in behind) view.plot.ink.line(o[e.a], o[e.b], 1.dp.toPx())
    if (glass && s.convex) dashed(o, behind, ink, s.round)
    for (p in chosen) if (p is Pick.Edge) s.edges.forEachIndexed { i, e -> if (m.rim[i] == m.rim.getOrNull(p.i)) drawLine(glow.copy(alpha = 0.75f), o[e.a], o[e.b], 14.dp.toPx(), StrokeCap.Round) }
    if (s.convex) { for (i in s.faces.indices) if (front[i]) face(i, if (glass) 0.42f else 1f)
        for (p in chosen) if (p is Pick.Edge) s.edges.forEachIndexed { i, e -> if (m.rim[i] == m.rim.getOrNull(p.i) && (front[e.left] || front[e.right])) { drawLine(glow, o[e.a], o[e.b], 12.dp.toPx(), StrokeCap.Round); view.plot.ink.line(o[e.a], o[e.b], 6.dp.toPx()) } }
        if (edges) { val seen = m.edges.filter(::shows); for (e in seen) view.plot.ink.line(o[e.a], o[e.b], w / 2); if (s.round) for (run in runs(seen)) drawPath(trace(o, run), ink, style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round)) else for (e in seen) edge(e, w) } }
    else { // Dents: paint from the back to the front, then look along each edge to see which parts of it something nearer hides.
        for (i in s.faces.indices.filter { front[it] }.sortedBy { view.near(s.middle(it)) }) face(i, if (glass) 0.42f else 1f)
        if (edges) { val pieces = if (s.round) 1 else 24; val cover = Cover(view, s, m, front); val seen = ArrayList<List<Offset>>(); val veiled = ArrayList<List<Offset>>()
            for (e in m.edges) { if (!e.real && !shows(e)) continue; val a = s.corners[e.a]; val b = s.corners[e.b]; val hid = BooleanArray(pieces) { cover.hides(a + (b - a) * ((it + 0.5) / pieces), e) }; var from = 0
                for (k in 1..pieces) if (k == pieces || hid[k] != hid[from]) { val part = listOf(from, k).map { o[e.a] + (o[e.b] - o[e.a]) * (it / pieces.toFloat()) }; if (!hid[from]) seen += part else if (e.real) veiled += part; from = k } }
            for (p in seen) view.plot.ink.line(p[0], p[1], w / 2)
            if (hidden) for (p in veiled) view.plot.ink.line(p[0], p[1], 1.dp.toPx())
            val pen = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round); for (l in joined(seen)) drawPath(l, ink, style = pen); if (hidden) for (l in joined(veiled)) drawPath(l, ink.copy(alpha = ink.alpha * 0.5f), style = dashPen()) } }
    if (!glass && s.convex) dashed(o, behind, ink, s.round)
    for (p in chosen) if (p is Pick.Corner && p.i in o.indices) { drawCircle(glow.copy(alpha = 0.7f), 13.dp.toPx(), o[p.i]); drawCircle(ink, 5.dp.toPx(), o[p.i]); view.plot.ink.dot(o[p.i], 13.dp.toPx()) }
}
/** Edges behind the solid. The pieces of a rim are joined first, or the dashes would run together. */
private fun DrawScope.dashed(o: List<Offset>, es: List<Mesh.E>, ink: Color, round: Boolean) { if (es.isEmpty()) return; val pen = dashPen(); val c = ink.copy(alpha = ink.alpha * 0.5f)
    if (!round) { for (e in es) drawPath(Path().apply { moveTo(o[e.a].x, o[e.a].y); lineTo(o[e.b].x, o[e.b].y) }, c, style = pen); return }
    for (run in runs(es)) drawPath(trace(o, run), c, style = pen) }
private fun DrawScope.dashPen(): Stroke { val w = 2.dp.toPx(); return Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * 2.2f, w * 3f))) }
/** Short straight bits drawn as few long lines, each going on where the last one ended. */
private fun joined(bits: List<List<Offset>>): List<Path> { val at = HashMap<Pair<Int, Int>, ArrayList<Int>>(); fun key(o: Offset) = (o.x * 4).roundToInt() to (o.y * 4).roundToInt()
    bits.forEachIndexed { i, b -> for (e in b) at.getOrPut(key(e)) { ArrayList(2) } += i }; val used = BooleanArray(bits.size)
    fun on(p: Offset): Offset? { val i = at[key(p)]!!.firstOrNull { !used[it] } ?: return null; used[i] = true; return if (key(bits[i][0]) == key(p)) bits[i][1] else bits[i][0] }
    return bits.indices.mapNotNull { i -> if (used[i]) return@mapNotNull null; used[i] = true; val run = ArrayDeque(bits[i]); while (true) run.addLast(on(run.last()) ?: break); while (true) run.addFirst(on(run.first()) ?: break)
        Path().apply { run.forEachIndexed { k, q -> if (k == 0) moveTo(q.x, q.y) else lineTo(q.x, q.y) } } } }
/** Finds out whether some face stands between us and a point on the solid. */
private class Cover(val view: Scene3, val s: Solid, val m: Mesh, front: BooleanArray) { private val fs = s.faces.indices.filter { front[it] }; private val flat = fs.map { f -> s.faces[f].map { view.flat(s.corners[it]) } }; private val box = flat.map { Span.of(it) }; private val e = 1e-3 * s.reach
    fun hides(p: V3, of: Mesh.E): Boolean { val q = view.flat(p); return fs.indices.any { k -> val f = fs[k]; f != of.l && f != of.r && box[k].has(q) && ((s.corners[s.faces[f][0]] - p) dot m.normals[f]) / (m.normals[f] dot view.toward) > e && holds(flat[k], q) } } }
private fun trace(o: List<Offset>, run: List<Int>) = Path().apply { run.forEachIndexed { i, v -> if (i == 0) moveTo(o[v].x, o[v].y) else lineTo(o[v].x, o[v].y) } }
/** Edges joined end to end into long lines. */
private fun runs(es: List<Mesh.E>): List<List<Int>> { val at = HashMap<Int, ArrayList<Mesh.E>>(); for (e in es) { at.getOrPut(e.a) { ArrayList(2) } += e; at.getOrPut(e.b) { ArrayList(2) } += e }; val used = HashSet<Mesh.E>()
    fun on(v: Int): Int? { val e = at[v]!!.firstOrNull { it !in used } ?: return null; used += e; return if (e.a == v) e.b else e.a }
    return es.mapNotNull { e -> if (!used.add(e)) return@mapNotNull null; val run = ArrayDeque(listOf(e.a, e.b)); while (true) run.addLast(on(run.last()) ?: break); while (true) run.addFirst(on(run.first()) ?: break); run } }
/** A ball looks the same from everywhere, so its middle belt shows how it is turned. */
private fun DrawScope.ball(view: Scene3, s: Solid, color: Color, ink: Color, glass: Boolean, hidden: Boolean, width: Dp, chosen: Collection<Pick>, glow: Color, paint: (Int) -> Color?) {
    val m = s.middle; val r = s.corners.maxOf { it.z } / 2; val c = view.at(m); val px = view.plot.px(r); val p = if (chosen.any { it is Pick.Face }) glow else paint(s.skins[0]) ?: color; val see = if (glass) 0.4f else 1f
    drawCircle(Brush.radialGradient(0f to shade(p, 1f).copy(alpha = see), 0.55f to shade(p, 0.72f).copy(alpha = see), 1f to shade(p, 0.12f).copy(alpha = see), center = c + Offset(-px * 0.36f, -px * 0.44f), radius = px * 1.5f), px, c)
    for (back in listOf(true, false)) { if (back && !hidden) continue; val pts = (0..72).map { m + V3(cos(it * PI / 36), sin(it * PI / 36), 0.0) * r }; val run = ArrayList<List<V3>>(); var now = ArrayList<V3>()
        for (v in pts) if ((view.near(v) < 0) == back) now += v else if (now.isNotEmpty()) { run += now; now = ArrayList() }; if (now.isNotEmpty()) run += now
        for (q in (if (run.size > 1 && (view.near(pts[0]) < 0) == back) listOf(run.last() + run.first()) + run.drop(1).dropLast(1) else run)) path(view.plot, q.map(view::flat), ink.copy(alpha = if (back) 0.4f else 0.6f), Nib.thin, dash = back) }
    ring(view.plot, org.navgurukul.geometry.core.geo.Circle(view.flat(m), r), ink, width) }

/** A soft shadow on the table, under a solid that stands on it. Draw it first. */
fun DrawScope.shadow(view: Scene3, s: Solid, color: Color = Ella.ink.copy(alpha = 0.07f)) { if (view.toward.z < 0.05) return
    val o = hull(s.corners.map { view.flat(V3(it.x + it.z * 0.22, it.y + it.z * 0.14, 0.0)) }); if (o.size > 2) drawPath(Path().apply { o.map(view.plot::at).forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }; close() }, color) }

/** Loose flat pieces in space, such as a net while it folds (`fold(net, t)`), a cut face or a blade. Both sides are painted; nearer pieces cover further ones. [paint] by piece. */
fun DrawScope.sheets(view: Scene3, faces: List<List<V3>>, color: Color = Ella.purple, ink: Color = Ella.ink, width: Dp = Nib.line, paint: (Int) -> Color? = { null }) {
    val e = 1e-6 * faces.flatten().maxOf { it far faces[0][0] }.coerceAtLeast(1e-9)
    val n = faces.map { f -> f.indices.map { (f[it] - f[0]) cross (f[(it + 1) % f.size] - f[0]) }.reduce(V3::plus).unit.let { if (it dot view.toward < 0) -it else it } }
    /** Whether piece b hides part of piece a, judged by which side of each other's plane they lie on. */
    fun over(a: Int, b: Int) = faces[b].all { (it - faces[a][0]) dot n[a] >= -e } && faces[b].any { (it - faces[a][0]) dot n[a] > e } || faces[a].all { (it - faces[b][0]) dot n[b] <= e } && faces[a].any { (it - faces[b][0]) dot n[b] < -e }
    val left = faces.indices.sortedBy { i -> faces[i].sumOf { view.near(it) } / faces[i].size }.toMutableList()
    while (left.isNotEmpty()) { val i = if (left.size > 40) left[0] else left.firstOrNull { a -> left.all { b -> a == b || over(a, b) || !over(b, a) } } ?: left[0]; left.remove(i)
        val o = faces[i].map(view::at); val p = Path().apply { o.forEachIndexed { k, q -> if (k == 0) moveTo(q.x, q.y) else lineTo(q.x, q.y) }; close() }
        drawPath(p, shade(paint(i) ?: color, lit(view, n[i]))); drawPath(p, ink, style = Stroke(width.toPx(), join = StrokeJoin.Round)); for (k in o.indices) view.plot.ink.line(o[k], o[(k + 1) % o.size], width.toPx() / 2) } }
/** A line in space: a height, a walk over a box. */
fun DrawScope.path3(view: Scene3, ps: List<V3>, color: Color = Ella.pink, width: Dp = Nib.line, dash: Boolean = false) = path(view.plot, ps.map(view::flat), color, width, dash)

/** What is under a finger at [at]: corners first, then edges, then faces; what can be seen before what is behind. */
internal fun pick(view: Scene3, s: Solid, at: Offset, kinds: Set<Pick.Kind>, dp: Float): Pick? {
    val m = mesh(s); val front = BooleanArray(s.faces.size) { m.normals[it] dot view.toward > 1e-9 }; val q = view.plot.back(at); val seen = HashSet<Int>(); s.faces.forEachIndexed { i, f -> if (front[i]) seen += f }
    if (Pick.Kind.CORNER in kinds) m.points.map { it to (view.at(s.corners[it]) - at).getDistance() + if (it in seen) 0f else 14 * dp }.minByOrNull { it.second }?.takeIf { it.second < (if (kinds.size == 1) 34 else 24) * dp }?.let { return Pick.Corner(it.first) }
    if (Pick.Kind.EDGE in kinds) s.edges.indices.map { i -> val e = s.edges[i]; i to view.plot.px(gapToPiece(q, view.flat(s.corners[e.a]), view.flat(s.corners[e.b])).coerceAtMost(1e6)) + if (front[e.left] || front[e.right]) 0f else 10 * dp }.minByOrNull { it.second }?.takeIf { it.second < (if (Pick.Kind.FACE in kinds) 14 else 28) * dp }?.let { return Pick.Edge(m.rim[it.first]) }
    if (Pick.Kind.FACE in kinds) { if (s.name == "sphere") return if (view.flat(s.middle) far q <= s.corners.maxOf { it.z } / 2) Pick.Face(s.skins[0]) else null
        s.faces.indices.filter { front[it] && holds(s.faces[it].map { v -> view.flat(s.corners[v]) }, q) }.maxByOrNull { view.near(s.middle(it)) }?.let { return Pick.Face(s.skins[it]) } }
    return null }

/**
 * A solid to turn about with a finger, and to touch: [onPick] gets the face, edge or corner tapped, out of the [kinds] asked for (null for a tap beside it). Keep what was
 * picked yourself and hand it back in [chosen]. A tap that picks nothing brings up arrows for turning. [under] is drawn first, [extra] last, before the words in [tags]:
 * place tags with `view.flat(corner)`. In tests: tags "solid", "face 0", "edge 3", "corner 2".
 */
@Composable
fun Solid3(solid: Solid, modifier: Modifier = Modifier.fillMaxSize(), eye: Eye = rememberEye(), kinds: Set<Pick.Kind> = emptySet(), onPick: (Pick?) -> Unit = {}, chosen: Collection<Pick> = emptyList(),
    color: Color = Ella.purple, glass: Boolean = false, hidden: Boolean = true, turns: Boolean = true, onTable: Boolean = true, paint: (Int) -> Color? = { null }, says: String = "",
    tags: (Scene3) -> List<Tag> = { emptyList() }, under: DrawScope.(Scene3) -> Unit = {}, extra: DrawScope.(Scene3) -> Unit = {}) = BoxWithConstraints(modifier) {
    val d = LocalDensity.current; val dp = d.density; val box = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); val pad = 26 * dp; val names = rememberNames(); val tell = latest(onPick); val now = latest(solid)
    var arrows by remember { mutableStateOf(false) }; var spin by remember { mutableStateOf(Offset.Zero) }; var held by remember { mutableStateOf(false) }; val still = LocalStill.current; val pace = remember { Pace() }
    fun view() = Scene3.fit(now.f, eye, box, pad)
    fun turn(by: Offset) { eye.turn -= by.x / dp * 0.55; eye.lift = (eye.lift + by.y / dp * 0.45).coerceIn(-88.0, 88.0) }
    // Let go while moving and it turns on a little, then rests.
    val rolls by remember { derivedStateOf { spin != Offset.Zero && !held } }
    if (rolls && !still) rememberFrames { dt -> turn(spin * dt); spin *= exp(-dt * 4.5f); if (spin.getDistance() < 14 * dp) spin = Offset.Zero }
    Canvas(Modifier.fillMaxSize().testTag("solid").semantics { contentDescription = says.ifEmpty { "A ${solid.name}. Drag to turn it." }
        if (turns) { onClick("Show arrows to turn it") { arrows = !arrows; true }; customActions = listOf(Triple("Turn left", 20.0, 0.0), Triple("Turn right", -20.0, 0.0), Triple("See more of the top", 0.0, 15.0), Triple("See more of the bottom", 0.0, -15.0)).map { (n, x, y) -> CustomAccessibilityAction(n) { eye.turn += x; eye.lift = (eye.lift + y).coerceIn(-88.0, 88.0); true } } } }
        .finger(onDown = { val ours = turns || kinds.isNotEmpty(); if (ours) { held = true; spin = Offset.Zero; pace.start() }; ours }, onMove = { _, by -> if (turns) { turn(by); pace.add(by) } },
            onUp = { at, tapped -> held = false; if (tapped) { val p = if (kinds.isEmpty()) null else pick(view(), now.f, at, kinds, dp); if (p == null && turns) arrows = !arrows; if (kinds.isNotEmpty()) tell.f(p) } else if (turns) spin = pace.speed().let { if (it.getDistance() > 90 * dp) it * minOf(1f, 900 * dp / it.getDistance()) else Offset.Zero } })) {
        val v = view(); under(v); if (onTable) shadow(v, solid); solid(v, solid, color, glass = glass, hidden = hidden, chosen = chosen, paint = paint); extra(v); names(v.plot, names, tags(v)) }
    if (kinds.isNotEmpty()) { val m = mesh(solid); val h = 24 * dp // placed without redrawing the rest while it turns
        @Composable fun spot(p: Pick, name: String, tag: String, at: (V3) -> V3) { Box(Modifier.offset { val v = view(); val c = v.at(at(v.toward)); IntOffset((c.x - h).roundToInt(), (c.y - h).roundToInt()) }.size(48.dp).testTag(tag).semantics { contentDescription = name; onClick { tell.f(p); true } }) }
        if (Pick.Kind.FACE in kinds) solid.skins.distinct().forEach { k -> val f = solid.skins.indexOf(k); val of = solid.skins.indices.filter { solid.skins[it] == k }; spot(Pick.Face(k), "The ${solid.faceName(f)} face", "face $k") { eye -> if (solid.name == "sphere") solid.middle else solid.middle(of.maxBy { m.normals[it] dot eye }) } }
        if (Pick.Kind.EDGE in kinds) m.rim.distinct().forEach { i -> val e = solid.edges[i]; spot(Pick.Edge(i), "Edge between ${solid.faceName(e.left)} and ${solid.faceName(e.right)}", "edge $i") { (solid.corners[e.a] + solid.corners[e.b]) / 2.0 } }
        if (Pick.Kind.CORNER in kinds) m.points.forEachIndexed { n, i -> spot(Pick.Corner(i), "Corner ${n + 1}", "corner $i") { solid.corners[i] } } }
    if (arrows && turns) Arrows("Turn", Modifier.align(Alignment.BottomEnd).padding(6.dp)) { x, y -> eye.turn -= x * 15.0; eye.lift = (eye.lift - y * 15.0).coerceIn(-88.0, 88.0) }
}
/** How fast the finger was going just before it let go, in pixels a second. */
private class Pace { private val by = ArrayDeque<Pair<Long, Offset>>(); fun start() = by.clear(); fun add(d: Offset) { by.addLast(System.nanoTime() to d); while (by.size > 12) by.removeFirst() }
    fun speed(): Offset { val now = System.nanoTime(); val last = by.filter { now - it.first < 90_000_000 }; if (last.size < 3) return Offset.Zero; return last.fold(Offset.Zero) { s, d -> s + d.second } / ((now - last[0].first) / 1e9f).coerceAtLeast(0.016f) } }
