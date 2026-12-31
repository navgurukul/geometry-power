package org.navgurukul.geometry.g30

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.flip
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.side
import kotlin.math.max
import kotlin.math.roundToInt

/** What came out in one window when the steps were done there. */
internal class Shown(val goal: Goal, val made: Made, val what: String?) {
    val short = made.broke != null
    val off = if (short || what == null) 1.0 else made.off(goal)[what] ?: 1.0
    val ok = !short && off < 1e-6
    val says get() = if (short) "Too short here: a crossing is missing" else if (ok) "Right here" else "Not right here"
    /** The line that should fold one side onto the other. */
    val line: Pair<P, P>? get() = if (short) null else what?.takeIf { it.startsWith("s") }?.drop(1)?.toIntOrNull()?.let { made.rule(it) }?.let { it.a to it.b }
    val ps: List<P> get() = made.window.ps + if (goal == Goal.SIDES && what != null) listOfNotNull(made.at[what]) else emptyList()
}
/** Steps for the plot of every window alike, so a wide gap looks wide. */
internal fun scaleFor(all: List<Shown>, r: Rect): Float { val g = all.first().goal; val k = if (g == Goal.SIDES) all.maxOf { s -> val a = s.made.window["A"]; s.ps.maxOf { it far a } } * 2.06 else all.maxOf { s -> val b = Span.of(s.ps); max(b.w, b.h) } * 1.22; return (r.width / k).toFloat() }
internal fun DrawScope.outcome(s: Shown, r: Rect, scale: Float, t: Float) { val w = s.made.window; val c = if (s.goal == Goal.SIDES) w["A"] else Span.of(s.ps).mid; val h = P(r.width / scale / 2.0, r.height / scale / 2.0); val mid = Rect(r.left, r.top + r.height * 0.06f, r.right, r.bottom + r.height * 0.06f)
    val plot = Plot(mid, Span(c - h, c + h)); val d = density; val pen = if (s.ok) Color(0xFF5A3410) else Hue.cream; val show = part(t, 0f, 0.5f); val end = part(t, 0.45f, 1f)
    if (s.goal == Goal.SIDES) { val a = plot.at(w["A"]); val b = plot.at(w["B"]); val x = s.what?.let { s.made.at[it] }?.let(plot::at); if (x == null) { rails(plot, w, pen, 2.4.dp); strokes(plot, s.made, thin = true, color = { pen.copy(alpha = 0.75f * show) }); for (p in w.ps) drawCircle(pen, 3f * d, plot.at(p)); return }; star(a, b, x, t, stone = if (s.ok) Hue.marble else Color(0xFFCDBFC7), light = if (s.ok) Color(0xFFFFF3C4) else Color(0xFF6E5F86)); return }
    s.line?.let { (a, b) ->
        if (s.goal == Goal.HALF || s.goal == Goal.CORNER) { val ends = if (s.goal == Goal.HALF) listOf(w["A"], w["B"]) else listOf(w["X"], w["Y"]); val o = if (s.goal == Goal.CORNER) w["O"] else null
            // Each side's own piece of stone, as it lies when folded over: two that match close up into one.
            val x = ends[0]; val y = ends[1]; val m = meet(x, y, a, b) ?: mid(x, y); val u = (b - a).unit * ((x far y) * 0.62); for ((k, e) in listOf(x, y).withIndex()) {
                val ps = if (o == null) listOf(e, m + u, m - u) else { val l = minOf(x far o, y far o); val dir = (b - a).unit * (if (((b - a) dot ((x - o).unit + (y - o).unit)) > 0) l * 1.18 else -l * 1.18); listOf(o, o + (e - o).unit * l, o + dir) }
                piece(plot, ps, (if (k == 0) Hue.glowPale else Color(0xFFFFD27A)).copy(alpha = (if (s.ok) 0.95f else 0.34f) * end)) } }
        if (s.goal == Goal.SQUARE && s.ok) { val f = meet(a, b, w["A"], w["B"]); if (f != null) for (k in listOf(-1.0, 1.0)) { val u = (w["B"] - w["A"]).unit * (k * 62.0); val v = (b - a).unit * 62.0; piece(plot, listOf(f, f + u, f + v), (if (k < 0) Hue.glowPale else Color(0xFFFFD27A)).copy(alpha = 0.95f * end)) } }
        }
    rails(plot, w, pen, 2.4.dp); strokes(plot, s.made, thin = true, color = { pen.copy(alpha = 0.75f * show) }, lathColor = lerp(pen, if (s.ok) Hue.lath else Hue.seaText, 0.8f).copy(alpha = show))
    if (!s.ok && !s.short) s.line?.let { (a, b) -> // Where the fold really puts the first side.
        val (from, to) = when (s.goal) { Goal.HALF -> w["A"] to w["B"]; Goal.CORNER -> w["X"] to w["Y"]; else -> w["A"] to w["B"] }; val hit = flip(from, a, b); if (s.goal == Goal.CORNER) side(plot, w["O"], hit, Hue.miss.copy(alpha = end), 2.4.dp) else if (s.goal == Goal.SQUARE) side(plot, w["P"].let { p -> meet(a, b, w["A"], w["B"]) ?: p }, hit, Hue.miss.copy(alpha = end), 2.4.dp)
        else { drawLine(Hue.miss.copy(alpha = end), plot.at(hit), plot.at(to), 3 * d, StrokeCap.Round) }; drawCircle(Hue.miss.copy(alpha = end), 3.4f * d, plot.at(hit)) }
    for ((n, p) in w.marks) if (n != "P" || s.goal == Goal.SQUARE) drawCircle(pen, 3f * d, plot.at(p))
    if (s.goal == Goal.BEYOND && s.what != null) s.made.at[s.what]?.let { drawCircle(if (s.ok) Hue.good else Hue.miss, 4 * d, plot.at(it)) } }

/** How far window [i] of [n] is open while [t] goes from 0 to 1. */
internal fun ajar(t: Float, i: Int, n: Int = 3) = part(t, i * 0.45f / n, i * 0.45f / n + 0.30f)
internal fun shining(t: Float, i: Int, n: Int = 3) = ((t - i * 0.45f / n - 0.15f) / 0.55f).coerceIn(0f, 1f)

/** A row of windows. [open] from 0 (all shut) to 1 (all open and their light come in). */
@Composable
internal fun Panes(shown: List<Shown>, open: () -> Float, modifier: Modifier = Modifier, says: (Int) -> String = { shown.getOrNull(it)?.says ?: "" }, picked: Int = -1, n: Int = 3, onTap: ((Int) -> Unit)? = null) =
    BoxWithConstraints(modifier.fillMaxWidth()) { val dp = LocalDensity.current.density; val size = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); val rs = arches(size, n, dp)
        Canvas(Modifier.fillMaxSize()) { val t = open(); val k = if (shown.isEmpty()) 1f else scaleFor(shown, rs[0].let { Rect(it.left + 6 * dp, it.top, it.right - 6 * dp, it.bottom) }); for ((i, r) in rs.withIndex()) { val s = shown.getOrNull(i); windowed(r, if (s == null) 0f else ajar(t, i, n), if (s?.ok == true) shining(t, i, n) else 0f, picked == i) { q -> if (s != null) outcome(s, q, k, shining(t, i, n)) } } }
        val shut = open() < 0.01f || shown.isEmpty()
        for ((i, r) in rs.withIndex()) { val name = "Window ${i + 1}. ${if (shut) "Its shutters are closed" else says(i)}"; if (onTap != null) Spot(name, r.center, (r.width / dp).dp) { onTap(i) } else Box(Modifier.offset { IntOffset(r.left.roundToInt(), r.top.roundToInt()) }.size((r.width / dp).dp, (r.height / dp).dp).semantics { contentDescription = name }) } }
@Composable internal fun Modifier.panesHigh(room: Dp): Modifier = height(if (room < 430.dp) 104.dp else 136.dp)
