package org.navgurukul.geometry.g07

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.flip
import org.navgurukul.geometry.core.geo.foot
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** The paper-cutter's bench: glazed paper, blue in front and orange behind, a white sheet with a hole, a plum cutting mat. */
internal object Cut {
    val ground = Color(0xFFFBEDE8); val mat = Color(0xFF6E4260); val matLine = Color(0xFF875678); val sheet = Color(0xFFFFFDFA); val shade = Color(0xFF3B2033)
    val blue = Color(0xFF2E6CE3); val blueDeep = Color(0xFF173F94); val orange = Color(0xFFFF922E); val orangeDeep = Color(0xFFA84700)
    val line = Color(0xFF6A2A57); val pencil = Color(0xFF75606E); val glow = Color(0xFF8A2F6E)
}

/** A screen at the bench. */
@Composable internal fun BenchRoom(task: String, under: String = "", hands: Dp = mainHigh(), pad: @Composable ColumnScope.() -> Unit = {}, content: @Composable () -> Unit) = Table(task, under, Cut.ground, glow = Cut.glow, hands = hands, pad = pad, content = content)

internal fun Offset.unit(): Offset { val l = getDistance(); return if (l < 1e-6f) Offset.Zero else this / l }
/** Room for a shape turning about its middle, with [more] times its reach. */
internal fun roundPlot(c: Cutout, size: Size, pad: Float, more: Double = 1.0) = Plot.fit(Span(c.middle - P(c.reach * more, c.reach * more), c.middle + P(c.reach * more, c.reach * more)), size, pad)

internal fun DrawScope.mat(r: Rect = Rect(Offset.Zero, size), round: Dp = 18.dp) { val k = CornerRadius(round.toPx()); drawRoundRect(Cut.mat, r.topLeft, r.size, k); val g = 22.dp.toPx(); val w = 1.dp.toPx()
    var x = r.left + g; while (x < r.right - 4) { drawLine(Cut.matLine, Offset(x, r.top + 5 * density), Offset(x, r.bottom - 5 * density), w); x += g }; var y = r.top + g; while (y < r.bottom - 4) { drawLine(Cut.matLine, Offset(r.left + 5 * density, y), Offset(r.right - 5 * density, y), w); y += g } }
/** The mat with the white sheet on it. */
internal fun DrawScope.bench(pad: Dp = 11.dp) { mat(); val p = pad.toPx(); val s = Size(size.width - 2 * p, size.height - 2 * p); drawRoundRect(Cut.shade.copy(alpha = 0.35f), Offset(p + 1.5f * density, p + 3 * density), s, CornerRadius(4.dp.toPx())); drawRoundRect(Cut.sheet, Offset(p, p), s, CornerRadius(4.dp.toPx())) }

/** Pens and scissors: draws paper that folds. Keeps its paths, so nothing is made anew for each frame. */
internal class Pens { private val body = Path(); private val back = Path(); private val half = Path(); private val stay = Path(); private val extra = Path()
    private inline fun Path.trace(plot: Plot, ps: List<P>, move: (P) -> P = { it }): Path { rewind(); ps.forEachIndexed { i, p -> val o = plot.at(move(p)); if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }; close(); return this }
    fun path(plot: Plot, ps: List<P>) = extra.trace(plot, ps)
    /** The side of the line ab where [keep] lies, or the other one. */
    private fun side(plot: Plot, a: P, b: P, keep: P, other: Boolean): Path { val s = plot.at(a); val d = (plot.at(b) - s).unit() * 4000f; var n = Offset(-d.y, d.x); val k = plot.at(keep) - s; if ((n.x * k.x + n.y * k.y > 0) == other) n = -n
        half.rewind(); half.moveTo(s.x - d.x, s.y - d.y); half.lineTo(s.x + d.x, s.y + d.y); half.lineTo(s.x + d.x + n.x, s.y + d.y + n.y); half.lineTo(s.x - d.x + n.x, s.y - d.y + n.y); half.close(); return half }
    private fun DrawScope.edge(p: Path, c: Color, w: Float = 1.6f) = drawPath(p, c, style = Stroke(w * density, join = StrokeJoin.Round))
    /** A flat piece of paper; [lift] in dp raises it above the sheet. */
    fun DrawScope.paper(plot: Plot, ps: List<P>, over: Boolean = false, lift: Float = 0f, faint: Float = 1f) { val p = body.trace(plot, ps); val h = lift * density
        translate(h * 0.55f + 1.2f * density, h + 1.8f * density) { drawPath(p, Cut.shade.copy(alpha = (if (lift > 0) 0.26f else 0.22f) * faint)) }
        translate(-h * 0.2f, -h * 0.35f) { drawPath(p, (if (over) Cut.orange else Cut.blue).copy(alpha = faint)); edge(p, (if (over) Cut.orangeDeep else Cut.blueDeep).copy(alpha = faint)) } }
    /** The hole the shape was cut from: the mat shows through, darker under the upper left edge. */
    fun DrawScope.hole(plot: Plot, ps: List<P>, faint: Float = 1f) { val p = extra.trace(plot, ps); drawPath(p, Cut.mat.copy(alpha = faint)); clipPath(p) { translate(2.2f * density, 3f * density) { drawPath(p, Cut.shade.copy(alpha = 0.75f * faint), style = Stroke(5 * density)) } }; edge(p, Cut.shade.copy(alpha = 0.55f * faint), 1.2f) }
    fun DrawScope.outline(plot: Plot, ps: List<P>, c: Color, w: Dp = 2.dp, dash: Boolean = false) = drawPath(extra.trace(plot, ps), c, style = Stroke(w.toPx(), join = StrokeJoin.Round, pathEffect = if (dash) PathEffect.dashPathEffect(floatArrayOf(5 * density, 5 * density)) else null))
    /**
     * [ps] with everything beyond the line ab folded over it, share [t] of the way; [keep] is a point on the part that stays. Folded flat, what does not
     * match is hatched, by [show]: bare blue with pale strokes, hanging orange with dark ones, so it can be told apart without colours.
     */
    fun DrawScope.folded(plot: Plot, ps: List<P>, a: P, b: P, keep: P, t: Float, show: Float = 1f) { if (t <= 0.001f) { paper(plot, ps); return }
        val k = cos(PI * t).toFloat(); body.trace(plot, ps); fun lifted(p: P): P { val f = foot(p, a, b); return f + (p - f) * k.toDouble() }; back.trace(plot, ps) { lifted(it) }
        drawPath(body, Cut.pencil.copy(alpha = 0.5f), style = Stroke(1.6f * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4 * density, 5 * density)))) // where it lay
        val stays = stay.apply { rewind(); addPath(side(plot, a, b, keep, false)) }
        clipPath(stays) { translate(1.2f * density, 1.8f * density) { drawPath(body, Cut.shade.copy(alpha = 0.22f)) }; drawPath(body, Cut.blue); edge(body, Cut.blueDeep)
            if (t > 0.99f && show > 0) clipPath(body) { clipPath(back, ClipOp.Difference) { hatch(plot, ps, Color.White.copy(alpha = 0.75f * show), 45f) } } }
        if (k >= 0) clipPath(side(plot, a, b, keep, true)) { drawPath(back, lerp(Cut.blue, Cut.blueDeep, 0.55f * t)); edge(back, Cut.blueDeep) }
        else clipPath(stays) { translate(1.6f * density, 2.6f * density) { drawPath(back, Cut.shade.copy(alpha = 0.3f)) }; drawPath(back, lerp(Cut.orange, Cut.orangeDeep, 0.5f * (1 + k))); edge(back, Cut.orangeDeep)
            if (t > 0.99f && show > 0) clipPath(back) { clipPath(body, ClipOp.Difference) { hatch(plot, ps.map { flip(it, a, b) }, Cut.orangeDeep.copy(alpha = 0.9f * show), -45f) } } }
        // The folded edge: a soft dark band and a thin bright rim.
        clipPath(body) { val s = plot.at(a); val d = (plot.at(b) - s).unit() * 4000f; drawLine(Cut.shade.copy(alpha = 0.22f * t), s - d, s + d, 9 * density); drawLine(Color.White.copy(alpha = 0.55f), s - d, s + d, 1.2f * density) } }
    private fun DrawScope.hatch(plot: Plot, ps: List<P>, c: Color, deg: Float) { val o = ps.map { plot.at(it) }; val m = Offset((o.minOf { it.x } + o.maxOf { it.x }) / 2, (o.minOf { it.y } + o.maxOf { it.y }) / 2); val far = o.maxOf { (it - m).getDistance() }; val g = 7 * density
        rotate(deg, m) { var y = m.y - far; while (y <= m.y + far) { drawLine(c, Offset(m.x - far, y), Offset(m.x + far, y), 1.8f * density); y += g } } }
    /** A crease left in the paper, or a true fold line: dashed, and running on past the edge. */
    fun DrawScope.crease(plot: Plot, ps: List<P>, a: P, b: P, sure: Boolean, faint: Float = 1f, tone: Color = Color.White) { val s = plot.at(a); val u = (plot.at(b) - s).unit(); body.trace(plot, ps)
        if (!sure) clipPath(body) { drawLine(Cut.blueDeep.copy(alpha = 0.5f * faint), s - u * 4000f + Offset(0f, 1.4f * density), s + u * 4000f + Offset(0f, 1.4f * density), 1.6f * density); drawLine(tone.copy(alpha = 0.62f * faint), s - u * 4000f, s + u * 4000f, 1.8f * density) }
        else { val o = ps.map { val d = plot.at(it) - s; d.x * u.x + d.y * u.y }; val from = s + u * (o.min() - 13 * density); val to = s + u * (o.max() + 13 * density); val dash = PathEffect.dashPathEffect(floatArrayOf(9 * density, 7 * density))
            drawLine(Color.White.copy(alpha = 0.9f * faint), from, to, 5.5f * density, StrokeCap.Round); drawLine(Cut.line.copy(alpha = faint), from, to, 2.8f * density, StrokeCap.Round, dash) } }
}
@Composable internal fun rememberPens() = remember { Pens() }

/** A white button with a letter, for the corners of paper that has moved. */
internal fun DrawScope.badge(set: GeoSetter, text: String, at: Offset, fill: Color = Color.White, ink: Color = Ella.ink, r: Dp = 11.dp) { drawCircle(Cut.shade.copy(alpha = 0.25f), r.toPx(), at + Offset(0f, 1.5f * density)); drawCircle(fill, r.toPx(), at); geo(set, text, at, display((r.value * 1.35f).sp, ink)) }
/** A pill with words over a drawing. */
internal fun DrawScope.pill(set: GeoSetter, text: String, at: Offset, fill: Color = Color.White, ink: Color = Ella.ink, big: Float = 14f): Rect { val b = set.set(text, sans(big.sp, ink, androidx.compose.ui.text.font.FontWeight.Bold)); val w = b.w + 16 * density; val h = b.h + 7 * density
    val l = (at.x - w / 2).coerceIn(4 * density, max(4 * density, size.width - w - 4 * density)); val t = (at.y - h / 2).coerceIn(4 * density, max(4 * density, size.height - h - 4 * density)); drawRoundRect(Cut.shade.copy(alpha = 0.2f), Offset(l, t + 1.5f * density), Size(w, h), CornerRadius(h / 2)); drawRoundRect(fill, Offset(l, t), Size(w, h), CornerRadius(h / 2)); geo(set, text, Offset(l + w / 2, t + h / 2), sans(big.sp, ink, androidx.compose.ui.text.font.FontWeight.Bold)); return Rect(Offset(l, t), Size(w, h)) }
internal fun DrawScope.tickMark(c: Offset, r: Float, color: Color, w: Float = r * 0.42f) { drawLine(color, c + Offset(-r * 0.75f, 0f), c + Offset(-r * 0.15f, r * 0.6f), w, StrokeCap.Round); drawLine(color, c + Offset(-r * 0.15f, r * 0.6f), c + Offset(r * 0.8f, -r * 0.65f), w, StrokeCap.Round) }
internal fun DrawScope.crossMark(c: Offset, r: Float, color: Color, w: Float = r * 0.42f) { val k = r * 0.62f; drawLine(color, c + Offset(-k, -k), c + Offset(k, k), w, StrokeCap.Round); drawLine(color, c + Offset(k, -k), c + Offset(-k, k), w, StrokeCap.Round) }
/** Part of a turn with a head: a drawn arrow for buttons. */
internal fun DrawScope.turnArrow(color: Color, clockwise: Boolean) { val r = size.minDimension * 0.36f; val c = center; val w = 3 * density; val s = if (clockwise) 1f else -1f
    drawArc(color, if (clockwise) 150f else 30f, 240f * s, false, c - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(w, cap = StrokeCap.Round)); val e = (if (clockwise) 30f else 150f) * (PI / 180).toFloat(); val tip = c + Offset(cos(e), kotlin.math.sin(e)) * r; val h = 6 * density
    drawLine(color, tip, tip + Offset(s * h * 0.65f, -h), w, StrokeCap.Round); drawLine(color, tip, tip + Offset(-s * h, -h * 0.35f), w, StrokeCap.Round) }

/** A round button with a drawn sign. */
@Composable internal fun RoundKey(says: String, modifier: Modifier = Modifier, enabled: Boolean = true, onTap: () -> Unit, draw: DrawScope.() -> Unit) = Press(onTap, modifier.size(52.dp).semantics { contentDescription = says }, shape = CircleShape, border = Ella.edge, enabled = enabled) { Canvas(Modifier.size(28.dp)) { draw() } }

/**
 * A strip of paper that pulls out of a slot, one notch for each way: the learner's way to give a number. Pull its end, or tap + and −.
 */
@Composable internal fun Strip(value: Int, onValue: (Int) -> Unit, modifier: Modifier = Modifier, most: Int = 9, enabled: Boolean = true) = Row(modifier.fillMaxWidth().height(62.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { val set = rememberGeo(); val buzz = rememberBuzz(); val notch = remember { Path() }
    fun to(v: Int) { val k = v.coerceIn(0, most); if (enabled && k != value) { buzz(); onValue(k) } }
    RoundKey("one fewer", enabled = enabled && value > 0, onTap = { to(value - 1) }) { drawLine(if (value > 0) Ella.ink else Ella.muted, Offset(size.width * .18f, center.y), Offset(size.width * .82f, center.y), 3.5f * density, StrokeCap.Round) }
    val dp = LocalDensity.current.density; var wide by remember { mutableFloatStateOf(1f) }
    fun pull(at: Offset) = to(((at.x - 27 * dp) / ((wide - 44 * dp) / most)).roundToInt())
    Canvas(Modifier.weight(1f).fillMaxHeight().testTag("strip").onSizeChanged { wide = it.width.toFloat() }.semantics { contentDescription = if (value == 1) "The strip shows 1 notch" else "The strip shows $value notches" }.finger(onDown = { if (enabled) pull(it); enabled }, onMove = { at, _ -> pull(at) })) {
        val h = size.height * 0.72f; val top = (size.height - h) / 2; val slot = 10 * density; val c = (size.width - slot - 34 * density) / most; val end = slot + c * value + 30 * density
        drawRoundRect(Cut.sheet, Offset(slot - 6 * density, top), Size(end - slot + 6 * density, h), CornerRadius(5 * density)); drawRoundRect(Cut.pencil.copy(alpha = 0.5f), Offset(slot - 6 * density, top), Size(end - slot + 6 * density, h), CornerRadius(5 * density), style = Stroke(1.2f * density))
        for (i in 0 until value) { val x = slot + c * (i + 0.5f) + 4 * density; val n = min(8 * density, c * 0.36f); drawPath(notch.apply { rewind(); moveTo(x - n, top - 1); lineTo(x, top + n * 1.5f); lineTo(x + n, top - 1); close() }, Cut.ground); drawLine(Cut.pencil, Offset(x - n, top), Offset(x, top + n * 1.5f), 1.4f * density, StrokeCap.Round); drawLine(Cut.pencil, Offset(x, top + n * 1.5f), Offset(x + n, top), 1.4f * density, StrokeCap.Round) }
        drawRoundRect(Cut.shade, Offset(slot - 9 * density, top - 7 * density), Size(9 * density, h + 14 * density), CornerRadius(4 * density))
        geo(set, "$value", Offset(end - 14 * density, size.height / 2 + 3 * density), display(23.sp, Cut.glow)) }
    RoundKey("one more", enabled = enabled && value < most, onTap = { to(value + 1) }) { val k = if (value < most) Ella.ink else Ella.muted; drawLine(k, Offset(size.width * .18f, center.y), Offset(size.width * .82f, center.y), 3.5f * density, StrokeCap.Round); drawLine(k, Offset(center.x, size.height * .18f), Offset(center.x, size.height * .82f), 3.5f * density, StrokeCap.Round) } }
