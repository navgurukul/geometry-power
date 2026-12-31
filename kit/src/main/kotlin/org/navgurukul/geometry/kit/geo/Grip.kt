package org.navgurukul.geometry.kit.geo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.latest
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * One or two fingers holding something on a [Plot]: where each took hold ([from]) and where it is now ([to]), y up, the finger that came first leading.
 * What they did since then: [grow] times as big and [turn] degrees round (anticlockwise above 0, going on past 180 and 360), both about the place midway
 * between them at first ([about]), then a [slide]. [move] is all of it at once, to use on points.
 */
class Grip(val from: List<P>, val to: List<P> = from, val turn: Double = 0.0, private val least: Double = 0.0) {
    val two get() = from.size > 1
    val about: P get() = from.middle()
    val slide: P get() = to.middle() - about
    val grow: Double get() = if (two) max(gap(to), 1e-9) / max(gap(from), 1e-9) else 1.0
    val move: Move get() = Move.grow(about, grow) then Move.spin(about, turn) then Move.slide(slide)
    /** The same fingers a moment later. */
    fun on(now: List<P>): Grip { val by = if (!two || (to[0] far to[1]) < least / 4 || (now[0] far now[1]) < least / 4) 0.0 else norm((now[1] - now[0]).dir - (to[1] - to[0]).dir).let { if (it > 180) it - 360 else it }; return Grip(from, now, turn + by, least) }
    /** Fingertips are thick: closer than [least] tells nothing more. */
    private fun gap(ps: List<P>) = max(ps[0] far ps[1], least)
    private fun List<P>.middle() = if (size > 1) (this[0] + this[1]) / 2.0 else this[0]
}

/**
 * Two fingers that turn, stretch and slide what lies on [plot], followed from the first pixel. Keep the move so far and add to it:
 *
 *     var film by remember { mutableStateOf(Move.STAY) }; var was by remember { mutableStateOf(Move.STAY) }
 *     Modifier.grip({ plot }, onEnd = { was = film }) { film = was then it.move }
 *
 * Use only the part you want: `it.grow` alone for a zoom, `it.to` for what stands under each finger. A lone finger is left to others (beads, buttons) unless [one] is
 * true: then it slides, and a second one ends that and starts a grip of two. Always give a way for one finger too: [GripHandle] or [GripKeys].
 */
fun Modifier.grip(plot: () -> Plot, one: Boolean = false, onEnd: (Grip) -> Unit = {}, onGrip: (Grip) -> Unit): Modifier = composed {
    val see = latest(plot); val tell = latest(onGrip); val end = latest(onEnd); val lone = latest(one); val least = with(LocalDensity.current) { 24.dp.toPx() }
    pointerInput(Unit) { awaitPointerEventScope { var ids = emptyList<PointerId>(); var g: Grip? = null; var spent = false // spent: two became one, and that one waits until all are up
        fun stop() { g?.let { end.f(it) }; g = null; ids = emptyList() }
        while (true) {
            // Two fingers are taken before anything lying on the figure hears of them; one finger only if nothing there wanted it.
            val e = awaitPointerEvent(PointerEventPass.Initial); val down = e.changes.filter { it.pressed }; if (down.isEmpty()) { stop(); spent = false }
            if (ids.size == 2 && ids.any { id -> down.none { it.id == id } }) { stop(); spent = true }
            fun at(id: PointerId) = down.first { it.id == id }.position.let { see.f().back(it) }
            fun follow(took: List<PointerId>) { val now = took.map(::at); val was = g
                if (was == null || ids != took) { stop(); ids = took; g = Grip(now, least = see.f().steps(least)) } else if (down.any { it.id in took && it.positionChanged() }) g = was.on(now).also { tell.f(it) } }
            if (down.size >= 2 && (ids.size == 2 || !spent)) { follow(if (ids.size == 2) ids else (ids + down.map { it.id }.filter { it !in ids }).take(2)); down.forEach { it.consume() } }
            awaitPointerEvent(PointerEventPass.Main)
            if (lone.f && !spent && down.size == 1 && ids.size < 2) { val c = down[0]; if (ids.isEmpty() && c.previousPressed) continue; if (c.isConsumed) stop() else { follow(listOf(c.id)); c.consume() } }
        } } }
}

/**
 * A handle on a stalk from [about], for one finger: carrying it round turns the figure, and carrying it in or out stretches it when [grows]. It tells the same [Grip] as two
 * fingers would with one held still on [about]. [at] is where it stands now: let it ride on the figure, as in `film.apply(start)`. Put it in the same Box as the drawing. In tests: "handle".
 */
@Composable
fun GripHandle(plot: Plot, about: P, at: P, what: String = "it", grows: Boolean = false, color: Color = Ella.purple, onEnd: (Grip) -> Unit = {}, onGrip: (Grip) -> Unit) {
    val see = latest { Triple(plot, about, at) }; val tell = latest(onGrip); val end = latest(onEnd); val here = remember { arrayOf(Offset.Zero) }; val half = with(LocalDensity.current) { 24.dp.toPx() }
    fun turn(deg: Double) { val (_, a, b) = see.f(); val g = Grip(listOf(a, b)).on(listOf(a, a + (b - a).let { v -> Move.spin(P.O, deg).apply(v) })); tell.f(g); end.f(g) }
    Canvas(Modifier.offset { val c = plot.at(at); IntOffset((c.x - half).roundToInt(), (c.y - half).roundToInt()).also { here[0] = Offset(it.x.toFloat(), it.y.toFloat()) } }.size(48.dp).testTag("handle")
        .semantics { contentDescription = "A handle to turn $what"; customActions = listOf(CustomAccessibilityAction("Turn anticlockwise") { turn(15.0); true }, CustomAccessibilityAction("Turn clockwise") { turn(-15.0); true }) }
        // The handle moves while it is held, so the finger is followed on the page and not inside the handle.
        .pointerInput(Unit) { awaitEachGesture { val d = awaitFirstDown(); d.consume(); val (p, a, b) = see.f(); val off = p.at(b) - (here[0] + d.position); var g = Grip(listOf(a, b))
            while (true) { val c = awaitPointerEvent().changes.firstOrNull { it.id == d.id } ?: break; if (!c.pressed) break; if (!c.positionChanged() && c.position == c.previousPosition) continue; c.consume()
                val to = p.back(here[0] + c.position + off); if ((to far a) < p.steps(half / 4)) continue; g = g.on(listOf(a, if (grows) to else a + (to - a).unit * (b far a))); tell.f(g) }
            end.f(g) } }) {
        val c = center; val hub = plot.at(about) - (plot.at(at) - c); drawLine(color.copy(alpha = 0.55f), hub, c, 2.dp.toPx(), StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx())))
        drawCircle(Ella.white, 17.dp.toPx(), c); drawCircle(color, 17.dp.toPx(), c, style = Stroke(2.5.dp.toPx())); val u = (c - hub).let { it / it.getDistance().coerceAtLeast(1f) }; twoWays(color, Offset(-u.y, u.x)); if (grows) twoWays(color, u) }
}

/**
 * Buttons for those who would rather tap: turn by [turn] degrees either way, stretch by [grow] times and back, step by [slide]; leave one out with 0. Holding a button repeats it.
 * [onStep] gets the step as a Move about [about]: `film = film then it`.
 */
@Composable
fun GripKeys(about: P, modifier: Modifier = Modifier, what: String = "it", turn: Double = 5.0, grow: Double = 0.0, slide: Double = 0.0, onStep: (Move) -> Unit) = Column(modifier, Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
    if (turn != 0.0 || grow != 0.0) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (turn != 0.0) { Key("Turn $what anticlockwise", { onStep(Move.spin(about, turn)) }) { round(Ella.purpleDark, false) }; Key("Turn $what clockwise", { onStep(Move.spin(about, -turn)) }) { round(Ella.purpleDark, true) } }
        if (grow != 0.0) { Key("Make $what smaller", { onStep(Move.grow(about, 1 / grow)) }) { cross(false) }; Key("Make $what bigger", { onStep(Move.grow(about, grow)) }) { cross(true) } } }
    if (slide != 0.0) Arrows(what.replaceFirstChar { it.uppercase() }) { x, y -> onStep(Move.slide(x * slide, y * slide)) }
}
@Composable private fun Key(says: String, onTap: () -> Unit, draw: DrawScope.() -> Unit) { val tap = latest(onTap); var pressed by remember { mutableStateOf(false) }
    Box(Modifier.size(48.dp).clip(CircleShape).background(if (pressed) Ella.lilac else Ella.white.copy(alpha = 0.94f), CircleShape).border(1.dp, Ella.edge, CircleShape).semantics { contentDescription = says; role = Role.Button; onClick { tap.f(); true } }
        .pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume(); pressed = true
            try { val up = withTimeoutOrNull(420) { waitForUpOrCancellation() != null }; if (up == true) tap.f()
                if (up == null) while (true) { tap.f(); if (withTimeoutOrNull(70) { waitForUpOrCancellation(); true } != null) break } } finally { pressed = false } } }, Alignment.Center) { Canvas(Modifier.size(48.dp)) { draw() } } }
/** An arrow going round, as on a button that turns things. */
private fun DrawScope.round(color: Color, clockwise: Boolean) = scale(if (clockwise) 1f else -1f, 1f) { val r = 9.dp.toPx(); val s = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun way(deg: Double, by: Float) = (deg * Math.PI / 180).let { Offset(cos(it).toFloat(), sin(it).toFloat()) } * by
    drawArc(color, -60f, 270f, false, center - Offset(r, r), Size(2 * r, 2 * r), style = s); val tip = center + way(210.0, r); val a = 5.5.dp.toPx() // it ends at 210°, heading up
    val p = Path().apply { (tip + way(105.0 - 42, a)).let { moveTo(it.x, it.y) }; lineTo(tip.x, tip.y); (tip + way(105.0 + 42, a)).let { lineTo(it.x, it.y) } }; drawPath(p, color, style = s) }
/** An arrow with two heads through the middle: it can be carried either way along [u]. */
private fun DrawScope.twoWays(color: Color, u: Offset) { val side = Offset(-u.y, u.x); val r = 10.dp.toPx(); val a = 4.dp.toPx(); val w = 2.4.dp.toPx(); drawLine(color, center - u * r, center + u * r, w, StrokeCap.Round)
    for (k in listOf(-1f, 1f)) for (j in listOf(-1f, 1f)) drawLine(color, center + u * (r * k), center + u * ((r - a) * k) + side * (a * j), w, StrokeCap.Round) }
private fun DrawScope.cross(both: Boolean) { val r = 8.dp.toPx(); val w = 3.dp.toPx(); drawLine(Ella.purpleDark, center - Offset(r, 0f), center + Offset(r, 0f), w, StrokeCap.Round); if (both) drawLine(Ella.purpleDark, center - Offset(0f, r), center + Offset(0f, r), w, StrokeCap.Round) }
