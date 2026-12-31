package org.navgurukul.geometry.kit.geo

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Drawn
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.read
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.latest

/** What has been drawn on a [SketchPad]. Keep one with [rememberSketch] to rub out from outside, or to look at the strokes. */
class Sketch { internal val lines = mutableStateListOf<List<P>>()
    /** Each stroke, point by point. */
    val strokes: List<List<P>> get() = lines
    /** What it was read as; null while the pad is empty. */
    var drawn by mutableStateOf<Drawn?>(null); internal set
    fun undo() { if (lines.isNotEmpty()) { lines.removeAt(lines.size - 1); see() } }
    fun clear() { lines.clear(); drawn = null }
    internal var tap = 0.0
    internal fun see() { drawn = if (lines.isEmpty()) null else read(lines, tap = tap) } }
@Composable fun rememberSketch() = remember { Sketch() }

/**
 * Paper for drawing with a finger. The ink follows from the first pixel. After each stroke everything drawn so far is read, [onDrawn] hears what it looks like, and when
 * the reader is sure enough the ink settles into a clean outline ([tidy]). With [one] each stroke starts afresh.
 * Points are in the plane of [view], or in dp from the bottom left corner when there is none. Give people who cannot draw another way in, such as tapping corners.
 * Rubbing out: a round button appears at the top right. When it takes the last line away, [onEmpty] hears: forget there what was read, or a drawing that is gone can still be handed in. Once a drawing is handed in, switch the pad off with [enabled]: it keeps what is drawn, takes no more ink and shows no button.
 * In tests the pad has the tag "sketch".
 */
@Composable
fun SketchPad(onDrawn: (Drawn) -> Unit, modifier: Modifier = Modifier.fillMaxSize(), sketch: Sketch = rememberSketch(), view: Span? = null, one: Boolean = false, tidy: Boolean = true,
    color: Color = Ella.purple, width: Dp = 4.dp, says: String = "Paper to draw on", enabled: Boolean = true, onEmpty: () -> Unit = {}, under: DrawScope.(Plot) -> Unit = {}, over: DrawScope.(Plot) -> Unit = {}) = BoxWithConstraints(modifier) {
    val d = LocalDensity.current; val box = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); val tell = latest(onDrawn); val none = latest(onEmpty)
    val plot = remember(box, view, d) { if (view != null) Plot.fit(view, box, 0f) else Plot(Rect(Offset.Zero, box), Span(P.O, P(box.width / d.density, box.height / d.density))) }
    val now = remember { ArrayList<Offset>() }; val live = remember { Path() }; var tick by remember { mutableIntStateOf(0) }; val neat = remember { Animatable(0f) }; val still = LocalStill.current
    val done = sketch.drawn; val clean = tidy && done != null && done !is Drawn.Scribble && done.sure > 0.45
    LaunchedEffect(done, clean) { if (!clean) neat.snapTo(0f) else if (still) neat.snapTo(1f) else { neat.snapTo(0f); neat.animateTo(1f, tween(320, delayMillis = 180)) } }
    Canvas(Modifier.fillMaxSize().testTag("sketch").semantics { contentDescription = says; if (!enabled) disabled() }.finger(
        onDown = { at -> if (!enabled) return@finger false; if (one) sketch.clear(); now.clear(); live.reset(); now += at; live.moveTo(at.x, at.y); live.lineTo(at.x + 0.01f, at.y); tick++; true },
        onMove = { at, _ -> if (!enabled) return@finger; val p = now.last(); if ((at - p).getDistance() >= 1.5f) { val m = (p + at) / 2f; live.quadraticTo(p.x, p.y, m.x, m.y); now += at; tick++ } },
        onUp = { at, _ -> if (!enabled) { now.clear(); live.reset(); tick++; return@finger }; now += at; sketch.tap = plot.steps(7 * d.density); sketch.lines += now.map(plot::back); now.clear(); live.reset(); tick++; sketch.see(); sketch.drawn?.let { tell.f(it) } })) {
        tick; val p = Plot(plot.rect, plot.bounds); under(p); val w = width.toPx(); val pen = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round); val k = neat.value
        for (s in sketch.lines) drawPath(soft(s.map(p::at)), color.copy(alpha = color.alpha * (1 - 0.8f * k)), style = pen)
        if (k > 0 && done != null) { val t = done.tidy(); if (done is Drawn.Dot) dot(p, done.at, color.copy(alpha = k), 6.dp) else if (done is Drawn.Round) drawCircle(color.copy(alpha = k), p.px(done.circle.r), p.at(done.circle.c), style = pen) else path(p, t, color.copy(alpha = k), width, closed = done.closed) }
        drawPath(live, color, style = pen); over(p) }
    if (enabled && sketch.lines.isNotEmpty()) Press({ sketch.undo(); sketch.drawn.let { if (it == null) none.f() else tell.f(it) } }, Modifier.align(Alignment.TopEnd).padding(8.dp).size(48.dp).semantics { contentDescription = "Rub out the last line" }, shape = CircleShape, border = Ella.edge) { Back() }
}
/** Ink as one flowing line. */
private fun soft(o: List<Offset>) = Path().apply { if (o.isEmpty()) return@apply; moveTo(o[0].x, o[0].y); if (o.size < 3) { lineTo(o.last().x + 0.01f, o.last().y); return@apply }
    for (i in 1 until o.size) { val m = (o[i - 1] + o[i]) / 2f; quadraticTo(o[i - 1].x, o[i - 1].y, m.x, m.y) }; lineTo(o.last().x, o.last().y) }
/** An arrow bending back on itself. */
@Composable private fun Back() = Canvas(Modifier.size(22.dp)) { val w = Stroke(2.75.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round); val s = size.width
    drawPath(Path().apply { moveTo(s * 0.10f, s * 0.36f); lineTo(s * 0.64f, s * 0.36f); cubicTo(s * 1.02f, s * 0.36f, s * 1.02f, s * 0.88f, s * 0.64f, s * 0.88f); lineTo(s * 0.34f, s * 0.88f); moveTo(s * 0.32f, s * 0.12f); lineTo(s * 0.08f, s * 0.36f); lineTo(s * 0.32f, s * 0.60f) }, Ella.purpleDark, style = w) }
