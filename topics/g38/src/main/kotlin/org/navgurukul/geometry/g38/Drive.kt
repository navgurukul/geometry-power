package org.navgurukul.geometry.g38

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.kit.Awake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor

// Pulling the ground under a rover that stays in the middle. A straight pull is a straight walk: her heading cannot drift.

/** Walks of [each] metres with square corners between them, on both grounds at once. [lean] is the way she faces on the screen as she starts, anticlockwise from the right. */
internal class Drive(val order: List<Tile>, val lean: Double, start: Aim, val each: Double = 100.0) {
    /** Which walk she is on; the number of walks when she has done them all. */ var leg by mutableIntStateOf(0)
    /** Metres along it. */ var on by mutableDoubleStateOf(0.0)
    /** She drives by herself to the end of this walk. */ var auto by mutableStateOf(false)
    /** The finger pulls, but not along her way. */ var lost by mutableStateOf(false)
    private var stray = 0f
    private val turns = order.runningFold(0.0) { a, t -> a + when (t) { Tile.ON -> 0.0; Tile.RIGHT -> -90.0; Tile.LEFT -> 90.0 } }.drop(1)
    /** The way she faces on the screen during walk [i]. */
    fun way(i: Int = leg) = lean + turns[i.coerceAtMost(order.size - 1)]
    private val aims = order.indices.runningFold(start) { a, i -> a.go(way(i), Ball.deg(each)) }
    private val flats = order.indices.runningFold(P.O) { a, i -> a + P.polar(each, way(i)) }
    val over get() = leg >= order.size
    val aim get() = if (over) aims.last() else aims[leg].go(way(), Ball.deg(on))
    val place get() = if (over) flats.last() else flats[leg] + P.polar(on, way())
    /** The start and each corner so far, on the ball and in the yard. */
    fun stop(i: Int) = aims[i].out
    fun flat(i: Int) = flats[i]
    val end get() = aims.last().out
    /** All of it, for playing the whole trip: where things are after [m] metres of driving. */
    val total get() = each * order.size
    private fun at(m: Double) = (m / each).toInt().coerceIn(0, order.size - 1)
    fun aimAt(m: Double) = at(m).let { aims[it].go(way(it), Ball.deg(m - it * each)) }
    fun placeAt(m: Double) = at(m).let { flats[it] + P.polar(m - it * each, way(it)) }
    fun wayAt(m: Double) = way(at(m))
    fun legsAt(m: Double): List<Leg> = (0..at(m)).mapNotNull { i -> val d = minOf(each, m - i * each); if (d <= 0) null else Leg(aims[i].out, aims[i].heading(way(i)), Ball.deg(d)) }
    fun walkedAt(m: Double): List<P> = flats.take(at(m) + 1) + placeAt(m)
    fun legs(): List<Leg> = (0..minOf(leg, order.size - 1)).mapNotNull { i -> val d = if (i < leg) each else on; if (d <= 0) null else Leg(aims[i].out, aims[i].heading(way(i)), Ball.deg(d)) }
    fun walked(): List<P> = flats.take(minOf(leg, order.size) + 1) + if (over) emptyList() else listOf(place)
    /** The finger moved [by] pixels, and a metre is [px] pixels. True when this walk has just ended. */
    fun pull(by: Offset, px: Float): Boolean { if (over || auto) return false; val w = way() * RAD; val along = -(by.x * kotlin.math.cos(w) - by.y * kotlin.math.sin(w)); val off = abs(by.x * kotlin.math.sin(w) + by.y * kotlin.math.cos(w))
        stray = (stray + (off.toFloat() - along.toFloat().coerceAtLeast(0f)) / px).coerceIn(0f, 60f); if (stray > 45) lost = true; return step(along / px) }
    /** [by] more metres. The end of a walk is caught a little early, so that nobody has to hit it exactly. */
    fun step(by: Double): Boolean { if (over) return false; on = (on + by).coerceIn(0.0, each); if (on < each - 3.4) return false; leg++; on = 0.0; auto = false; lost = false; stray = 0f; return true }
}
@Composable internal fun rememberDriving(d: Drive, still: Boolean, onLeg: () -> Unit) { val buzz = rememberBuzz(); val sound = LocalSounds.current
    rememberFrames(d.auto) { dt -> if (d.auto && d.step(if (still) 200.0 else dt * 115.0)) { buzz(); sound.pop(); onLeg() } } }
/** The keys for someone who would rather not pull. */
@Composable internal fun Steps(d: Drive, onLeg: () -> Unit) = Keys { Cap("Forward 10") { if (!d.auto && d.step(10.0)) onLeg() }; Cap("Forward 100") { d.auto = true } }

/** The practice yard: flat, with a slab every 50 m. Its middle is where [mid] says, in metres. */
@Composable internal fun BoxWithConstraintsScope.Yard(tag: String, says: String, metre: Float, mid: () -> P, modifier: Modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 4.dp), step: Any? = Unit, onDown: (P) -> Boolean = { false }, onMove: (by: Offset, px: Float) -> Unit = { _, _ -> }, onUp: (at: P, tapped: Boolean) -> Unit = { _, _ -> }, spots: @Composable (Plot) -> Unit = {}, draw: DrawScope.(Plot) -> Unit) {
    BoxWithConstraints(modifier) { val d = LocalDensity.current; val px = with(d) { metre.dp.toPx() }; val box = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); fun plot() = flat(box, mid(), px)
        Canvas(Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)).testTag(tag).semantics { contentDescription = says }.fingerFor(step, { onDown(plot().back(it)) }, { _, by -> onMove(by, px) }, { at, tapped -> onUp(plot().back(at), tapped) })) { val p = plot(); slabs(p); draw(p) }
        spots(plot()) } }
private val SLAB = Color(0xFF59639A); private val JOINT = Color(0xFF7681B8)
private fun DrawScope.slabs(p: Plot) { drawRect(SLAB); val s = p.seen(Rect(Offset.Zero, size)); val w = 1.5.dp.toPx()
    for (i in ceil(s.lo.x / 50).toInt()..floor(s.hi.x / 50).toInt()) { val x = p.at(P(i * 50.0, 0.0)).x; drawLine(JOINT.copy(alpha = if (i % 2 == 0) 0.9f else 0.4f), Offset(x, 0f), Offset(x, size.height), w) }
    for (i in ceil(s.lo.y / 50).toInt()..floor(s.hi.y / 50).toInt()) { val y = p.at(P(0.0, i * 50.0)).y; drawLine(JOINT.copy(alpha = if (i % 2 == 0) 0.9f else 0.4f), Offset(0f, y), Offset(size.width, y), w) } }

/** Fresh paint along a way in the yard. */
internal fun DrawScope.painted(p: Plot, ps: List<P>, color: Color) { for (i in 1 until ps.size) side(p, ps[i - 1], ps[i], INK.copy(alpha = 0.45f), 6.5.dp); for (i in 1 until ps.size) side(p, ps[i - 1], ps[i], color, 4.5.dp) }
/** A flag that stands in the yard. */
internal fun DrawScope.post(o: Offset, color: Color, k: Float = 1f) { val s = k.dp.toPx(); drawCircle(INK.copy(alpha = 0.35f), 4 * s, o); drawLine(INK, o, o + Offset(0f, -27 * s), 2.5f * s, StrokeCap.Round); val p = Pens.path().apply { moveTo(o.x, o.y - 27 * s); lineTo(o.x + 17 * s, o.y - 21 * s); lineTo(o.x, o.y - 14 * s); close() }; drawPath(p, color) }
/** Which way to pull the ground: an arrow lying on it, behind her. */
internal fun DrawScope.hint(o: Offset, way: Double, color: Color, from: Float = 34f, long: Float = 44f) { val u = Offset(-cosd(way).toFloat(), sind(way).toFloat()); val n = Offset(-u.y, u.x); val a = o + u * from.dp.toPx(); val b = o + u * (from + long).dp.toPx(); val w = 5.dp.toPx(); val h = 11.dp.toPx()
    drawLine(INK.copy(alpha = 0.5f), a, b, w * 1.8f, StrokeCap.Round); drawLine(color, a, b, w, StrokeCap.Round); for (s in listOf(-1f, 1f)) { drawLine(INK.copy(alpha = 0.5f), b, b - u * h + n * (h * 0.8f * s), w * 1.8f, StrokeCap.Round) }; for (s in listOf(-1f, 1f)) drawLine(color, b, b - u * h + n * (h * 0.8f * s), w, StrokeCap.Round) }
