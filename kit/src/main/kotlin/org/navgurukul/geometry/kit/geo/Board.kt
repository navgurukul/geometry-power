package org.navgurukul.geometry.kit.geo

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Fact
import org.navgurukul.geometry.core.geo.Figure
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.Part
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.latest
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.min
import kotlin.math.round
import kotlin.math.roundToInt

/** A finger's path while it held a point: milliseconds since it took hold, then where it was on the screen in dp. For stage.hand. */
typealias Trail = List<Triple<Long, Float, Float>>

/**
 * A live figure to pull about. Points in [free] are beads with a 48dp reach; all that rests on them follows. The figure is yours to keep:
 *
 *     var fig by remember { mutableStateOf(Figure.of("ABC", …)) }
 *     Board(fig, { fig = it }, free = setOf("C"), snap = 1.0, given = facts) { plot -> side(plot, fig["C"], fig["M"], dash = true) }
 *
 * [extra] is drawn over the soft insides and under the lines and points, [over] on top of them, and words always last: pass yours in [tags] so that they find
 * clear places among the letters. With [snap] = 1.0 a point stands only on whole numbers; [magnets] are places that catch a point when it comes near.
 * Those who cannot drag tap a bead and get four arrows; a screen reader gets the same moves as actions.
 * Take a point out of [free] to fix it where it is, even under the finger.
 * The view is set by the first figure (or by [view]) and stays still. For a new puzzle in the same place, wrap the Board in key(puzzle).
 * [sharp] leaves out the dots of fixed points and draws truly sharp corners.
 * In tests a bead has the tag "point A".
 */
@Composable
fun Board(
    figure: Figure, onDrag: (Figure) -> Unit, modifier: Modifier = Modifier.fillMaxSize(),
    free: Set<String> = figure.points.filterTo(HashSet()) { figure.canDrag(it) }, snap: Double = 0.0, magnets: List<P> = emptyList(), view: Span? = null,
    letters: Collection<String> = figure.points, tags: List<Tag> = emptyList(), given: List<Fact> = emptyList(), glow: Collection<Part> = emptyList(),
    color: Color = Ella.purple, ink: Color = Ella.ink, fill: Color = SOFT, paper: Color = Ella.bg, says: String = "", sharp: Boolean = false,
    onHold: (String) -> Unit = {}, onLift: (String, Trail) -> Unit = { _, _ -> }, under: DrawScope.(Plot) -> Unit = {}, over: DrawScope.(Plot) -> Unit = {}, extra: DrawScope.(Plot) -> Unit = {},
) = BoxWithConstraints(modifier) {
    val d = LocalDensity.current; val box = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); val first = remember { figure.span() }; val still = LocalStill.current
    val seen = view ?: first; fun plot() = with(d) { if (view != null) Plot.fit(seen, box, 4.dp.toPx()) else Plot.fit(seen, box, min(box.minDimension * 0.17f, 56.dp.toPx())) }
    val plot = remember(seen, box, d) { plot() }; val room = remember(plot) { with(d) { val m = min(20.dp.toPx(), box.minDimension / 6); plot.seen(androidx.compose.ui.geometry.Rect(m, m, box.width - m, box.height - m)) } }
    val names = rememberNames(); val buzz = rememberBuzz(); val now = latest(figure); val send = latest(onDrag)
    var held by remember { mutableStateOf<String?>(null) }; var picked by remember { mutableStateOf<String?>(null) }; var touched by remember { mutableStateOf(false) }
    val hold = remember { Hold() }; val dp = d.density

    fun near(q: P): P { val e = plot.steps(11 * dp); magnets.filter { it far q < e }.minByOrNull { it far q }?.let { return it }
        return if (snap > 0) P(round(q.x / snap) * snap, round(q.y / snap) * snap) else q }
    fun move(name: String, to: P) { send.f(now.f.drag(name, room.keep(to))) }
    fun nudge(name: String, x: Int, y: Int) { touched = true; val by = if (snap > 0) snap else plot.steps(8 * dp); val p = now.f[name] + P(x * by, y * by); move(name, if (snap > 0) near(p) else p) }

    val grown by animateFloatAsState(if (held != null) 1f else 0f, label = "held")
    // Beads breathe a little until the first touch, to say "pull me", then rest.
    val t = remember { mutableStateOf(0f) }; val young by remember { derivedStateOf { t.value < 6f } }; val hello = !still && !touched && young && free.isNotEmpty()
    if (hello) rememberFrames { dt -> t.value += dt }

    Canvas(Modifier.fillMaxSize().semantics { contentDescription = says.ifEmpty { "A figure with points " + figure.points.joinToString(", ") } }.finger(
        onDown = { at -> val hit = free.filter { it in now.f }.map { it to (plot.at(now.f[it]) - at).getDistance() }.minByOrNull { it.second }?.takeIf { it.second < 30 * dp }
            if (hit == null) picked = null else { touched = true; held = hit.first; hold.start(plot.at(now.f[hit.first]), at, dp); onHold(hit.first) }; hit != null },
        onMove = { at, _ -> held?.takeIf { it in free }?.let { h -> hold.add(at, dp); if (hold.moving) { val to = near(plot.back(hold.from + at - hold.down)); if (to != hold.last) { if (snap > 0 || to in magnets) buzz(); hold.last = to; move(h, to) } } } },
        onUp = { at, tapped -> held?.let { h -> held = null; hold.add(at, dp); if (tapped) picked = if (picked == h) null else h else { picked = null; onLift(h, hold.trail.toList()) } } })) {
        val p = Plot(plot.rect, plot.bounds); for (f in free) if (f in figure) p.beads += figure[f]
        under(p); insides(p, figure, fill); glow(p, figure, glow); val numbers = given(p, figure, given); extra(p)
        val calm = if (hello) 0.5f - 0.5f * kotlin.math.cos(t.value * 3.6f) else 0f
        for (f in free) if (f in figure) { if (held == f) halo(p, figure[f], color, 14 * grown) else if (calm > 0) halo(p, figure[f], color, 6 * calm) }
        figure(p, figure, ink, but = free, sharp = sharp)
        for (f in free) if (f in figure) { dot(p, figure[f], color, grip = true); if (picked == f) { drawCircle(color, 20 * dp, plot.at(figure[f]), style = Stroke(2 * dp)); p.ink.dot(plot.at(figure[f]), 21 * dp) } }
        over(p); names(p, names, letterTags(figure, letters.filter { it in figure }) + numbers + tags, paper)
    }
    for (f in free) if (f in figure) { val c = plot.at(figure[f]); val h = 24 * dp
        Box(Modifier.offset { IntOffset((c.x - h).roundToInt(), (c.y - h).roundToInt()) }.size(48.dp).testTag("point $f").semantics {
            contentDescription = "Point $f, can be moved"; onClick("Show arrows to move it") { picked = if (picked == f) null else f; true }
            customActions = listOf(Triple("Move left", -1, 0), Triple("Move right", 1, 0), Triple("Move up", 0, 1), Triple("Move down", 0, -1)).map { (n, x, y) -> CustomAccessibilityAction(n) { nudge(f, x, y); true } } }) }
    picked?.takeIf { it in free && it in figure }?.let { f -> val c = plot.at(figure[f])
        // In the corner with the most clear space: far from the point it moves, and off every other point if it can be.
        val half = 78 * dp; val where = listOf(Alignment.TopStart to Offset(half, half), Alignment.TopEnd to Offset(box.width - half, half), Alignment.BottomStart to Offset(half, box.height - half), Alignment.BottomEnd to Offset(box.width - half, box.height - half))
            .maxBy { (_, at) -> val near = figure.points.minOf { (plot.at(figure[it]) - at).getDistance() }; minOf(near, half * 1.4f) * 10 + (c - at).getDistance() }.first
        Arrows(f, Modifier.align(where).padding(6.dp)) { x, y -> nudge(f, x, y) } }
}
private class Hold { var from = Offset.Zero; var down = Offset.Zero; var last: P? = null; var moving = false; val trail = ArrayList<Triple<Long, Float, Float>>(); private var t0 = 0L
    fun start(point: Offset, finger: Offset, dp: Float) { from = point; down = finger; last = null; moving = false; trail.clear(); t0 = System.nanoTime(); add(finger, dp) }
    /** A tremble of under 1dp is not yet a pull, so a tap never moves the point. */
    fun add(at: Offset, dp: Float) { if ((at - down).getDistance() > dp) moving = true; if (trail.size < 4000) trail += Triple((System.nanoTime() - t0) / 1_000_000, at.x / dp, at.y / dp) } }

/** Four arrows for people who would rather tap than drag: x to the right, y up. */
@Composable
fun Arrows(what: String, modifier: Modifier = Modifier, onStep: (x: Int, y: Int) -> Unit) = Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
    Way("$what up", 0f) { onStep(0, 1) }
    Row(horizontalArrangement = Arrangement.spacedBy(48.dp)) { Way("$what left", -90f) { onStep(-1, 0) }; Way("$what right", 90f) { onStep(1, 0) } }
    Way("$what down", 180f) { onStep(0, -1) }
}
@Composable private fun Way(says: String, deg: Float, onTap: () -> Unit) = Press(onTap, Modifier.size(48.dp).semantics { contentDescription = says }, color = Ella.white.copy(alpha = 0.94f), shape = CircleShape, border = Ella.edge) {
    Canvas(Modifier.size(20.dp)) { rotate(deg) { drawPath(Path().apply { moveTo(size.width * 0.12f, size.height * 0.66f); lineTo(size.width / 2, size.height * 0.28f); lineTo(size.width * 0.88f, size.height * 0.66f) }, Ella.purpleDark, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) } } }
