package org.navgurukul.geometry.g32

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.core.geo.hull
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.geo.Eye
import org.navgurukul.geometry.kit.geo.Scene3
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min

/** Six squares in the hand: each hinge has its own spring, so panels fold one after another or all together. */
@Stable internal class Folder(val mat: Mat, turn: Double, lift: Double, val still: Boolean) {
    val eye = Eye(turn, lift); private val n = mat.cells.size
    private val at = DoubleArray(n); private val pace = DoubleArray(n); private val want = DoubleArray(n); private val wait = DoubleArray(n)
    var busy by mutableStateOf(false); private set
    private var beat by mutableIntStateOf(0)
    private var held = false
    /** Panels that would lie on another one stop a little before it, so that both are seen. */
    private val most: DoubleArray = DoubleArray(n) { 1.0 }.also { m -> if (!mat.closes) Shapes.clashes(mat.cells).forEach { l -> l.drop(1).forEach { if (it != 0) m[it] = 0.86 } } }
    private var mid = V3.O; private var reach = 1.0
    /** How large it is drawn: 1 leaves room for the open mat. */
    var near by mutableFloatStateOf(1f)
    init { aim(1.0) }
    private fun aim(share: Double) { val ps = mat.bent { min(want[it], most[it]) }.flatten(); val lo = V3(ps.minOf { it.x }, ps.minOf { it.y }, ps.minOf { it.z }); val hi = V3(ps.maxOf { it.x }, ps.maxOf { it.y }, ps.maxOf { it.z }); val c = (lo + hi) / 2.0; val r = ps.maxOf { it far c }.coerceAtLeast(1.32); mid += (c - mid) * share; reach += (r - reach) * share }
    /** Sends some panels to [to]: 0 flat, 1 folded; each [gap] seconds after the one before. */
    fun fold(ps: Collection<Int>, to: Double = 1.0, gap: Double = 0.0) { held = false; ps.forEachIndexed { i, p -> want[p] = to; wait[p] = i * gap; if (still) at[p] = min(to, most[p]) }; if (still) aim(1.0) else busy = true; beat++ }
    fun foldAll(to: Double = 1.0, gap: Double = 0.0) = fold(mat.net.hinges.map { it.face }.let { if (to > 0.5) it.reversed() else it }, to, gap)
    /** The finger has them. */
    fun hold(ps: Collection<Int>, v: Double) { held = true; for (p in ps) { at[p] = min(v.coerceIn(0.0, 1.0), most[p]); pace[p] = 0.0 }; beat++ }
    fun how(p: Int): Double { beat; return at[p] }
    val folded: Set<Int> get() { beat; return want.indices.filter { want[it] > 0.5 }.toSet() }
    fun step(dt: Float) { var moving = false; if (!held) for (i in at.indices) { if (wait[i] > 0) { wait[i] -= dt.toDouble(); moving = true; continue }; val to = min(want[i], most[i]); if (at[i] == to) continue; pace[i] += ((to - at[i]) * 95 - pace[i] * 17) * dt; at[i] += pace[i] * dt
            if (at[i] > most[i]) { at[i] = most[i]; pace[i] = 0.0 }; if (at[i] < 0) { at[i] = 0.0; pace[i] = 0.0 }; if (abs(at[i] - to) < 0.003 && abs(pace[i]) < 0.03) { at[i] = to; pace[i] = 0.0 } else moving = true }
        if (!held) { val c = mid; val r = reach; aim(1 - exp(-dt * 5.0)); if ((c far mid) + abs(r - reach) > 0.0004) moving = true }
        busy = moving; beat++ }
    private val shut by lazy { mat.bent { 1.0 } }
    /** From the middle of the folded box to the middle of a panel. */
    private fun out(panel: Int): V3 { val lo = shut.flatten(); val c = V3((lo.minOf { it.x } + lo.maxOf { it.x }) / 2, (lo.minOf { it.y } + lo.maxOf { it.y }) / 2, (lo.minOf { it.z } + lo.maxOf { it.z }) / 2); return shut[panel].reduce(V3::plus) / 4.0 - c }
    private fun towards(d: V3, by: Double) = if (abs(d.x) + abs(d.y) < 0.1) eye.turn else atan2(d.x, -d.y) * 180 / PI + by
    /** Where to stand to see both panels at the edge that this side makes with [mate]: from below, if one of them is the bottom. */
    fun before(side: Int, mate: Int): Pair<Double, Double> { val a = out(side / 4); val b = out(mate / 4); val low = min(a.z, b.z); return towards(a + b, 20.0) to if (max(a.z, b.z) > 0.2) 34.0 else if (low < -0.2) -30.0 else 22.0 }
    /** Where to stand so that this panel faces us, or lies on top. */
    fun facing(panel: Int): Pair<Double, Double> { val d = out(panel); return towards(d, 24.0) to if (abs(d.z) > 0.2) 40.0 else 30.0 }
    val below get() = min(10.0, eye.lift)
    suspend fun look(at: Pair<Double, Double>, ms: Int = 700) { if (still) { eye.turn = at.first; eye.lift = at.second } else eye.go(at.first, at.second, ms) }
    /** Turns the folded box so that this side and the one it meets are in front of us. */
    suspend fun show(side: Int, ms: Int = 700) = look(before(side, mat.meets[side].let { if (it < 0) side else it }), ms)
    fun faces(): List<List<V3>> { beat; return mat.bent { at[it] } }
    fun sight(size: Size): Scene3 { beat; return sight(eye.turn, eye.lift, mid, Offset(size.width / 2, size.height / 2), min(min(size.width, size.height) * 0.47f / reach.toFloat(), min(size.width, size.height) * 0.36f) * near) }
    /** What its outline looked like on the page, lying flat. */
    fun look(turn: Double = eye.turn): Look { val v = sight(turn, 90.0, V3.O, Offset.Zero, 1f); return Look.of(hull(mat.outline.map { v.flat(V3(it.x, it.y, 0.0)) }, 1e-6)) }
}
internal fun outlook(cells: List<Cell>, turn: Double = 0.0): Look = Folder(Mat(cells), turn, 90.0, true).look()

/**
 * Draws the panels: red where a side is still open, teal where it folds, pale tape where two sides have been [joined]. [glow] is hatched as a clash.
 * [inside] paints on a panel, with its corners on the screen and whether we see its outside.
 */
internal fun DrawScope.panels(v: Scene3, m: Mat, fs: List<List<V3>>, card: Card, path: Path, joined: Set<Int> = emptySet(), marks: Map<Int, Color> = emptyMap(), glow: Set<Int> = emptySet(), shadow: Boolean = true, tint: (Int) -> Color? = { null }, see: Float = 1f, inside: DrawScope.(Int, List<Offset>, Boolean) -> Unit = { _, _, _ -> }) {
    val px = 1.dp.toPx(); if (shadow) shade(v, fs, path); val torn = if (m.torn.isNotEmpty() && fs.any { f -> f.any { it.z > 1e-3 } }) m.torn else emptySet()
    for (f in order(v, fs)) { val o = fs[f].map(v::at); val mid = o.reduce(Offset::plus) / o.size.toFloat(); val up = outward(fs[f]); val out = (up dot v.toward) < 0; val l = light(v, if (out) -up else up); val base = tint(f)?.let { if (out) lerp(it, Color.Black, 0.12f) else it } ?: if (out) card.out else card.ins
        path.shape(o); drawPath(path, shaded(base, l).copy(alpha = see)); inside(f, o, out); if (f in glow) strokes(path, o, 13 * px, Color(0xB3D9301F), 4 * px)
        for (k in 0 until 4) { val s = f * 4 + k; val a = o[k]; val b = o[(k + 1) % 4]; if ((b - a).getDistance() < 1f) continue
            marks[s]?.let { val (p, q) = lip(a, b, mid, 5 * px); drawLine(it, p, q, 11 * px, StrokeCap.Round) }
            if (s !in m.outer && s !in torn) drawLine(card.fold, a, b, 2.8f * px, StrokeCap.Round) else if (s in joined) { val (p, q) = lip(a, b, mid, 2.5f * px); drawLine(card.tape, p, q, 5 * px, StrokeCap.Butt); drawLine(card.line, a, b, 1.6f * px, StrokeCap.Round) } else { val (p, q) = lip(a, b, mid, 2f * px); drawLine(card.cut, p, q, 3.6f * px, StrokeCap.Round) } } } }

/** Where side s is on the screen. */
internal fun seg(v: Scene3, fs: List<List<V3>>, s: Int): Pair<Offset, Offset> = v.at(fs[s / 4][s % 4]) to v.at(fs[s / 4][(s % 4 + 1) % 4])
internal fun lipMid(v: Scene3, fs: List<List<V3>>, s: Int, by: Float): Offset { val (a, b) = seg(v, fs, s); val c = fs[s / 4].map(v::at).reduce(Offset::plus) / 4f; val (p, q) = lip(a, b, c, by); return (p + q) / 2f }
internal fun P.up(z: Double = 0.0) = V3(x, y, z)
