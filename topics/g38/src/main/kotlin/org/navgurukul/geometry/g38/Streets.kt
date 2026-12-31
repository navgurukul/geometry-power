package org.navgurukul.geometry.g38

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.side
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

// The town: blocks of houses from above, and streets between them. A crossing has whole numbers; [Tilted] turns the whole plan.

private val STREET = Color(0xFFFFF7E3); private val ROOFS = listOf(Color(0xFFE98F6F), Color(0xFFF0B08C), Color(0xFFE2A25B), Color(0xFFD97B6C), Color(0xFFEBC48A)); private val PARK = Color(0xFF9CCB8B); private val TREE = Color(0xFF5FA067)

/** What a town looks like is settled by where a block lies, so it never changes while it is walked through. */
private fun kind(x: Int, y: Int) = Math.floorMod(x * 73856093 xor y * 19349663, 97)

/** Blocks of [w] by [h] steps, drawn over the whole picture, turned [lean] degrees about the origin. */
internal fun DrawScope.blocks(p: Plot, lean: Double, w: Double = 1.0, h: Double = 1.0, dim: Float = 0f) { drawRect(STREET); val o = p.at(P.O); val far = (size.width + size.height) / p.scale; val nx = (far / w).toInt() + 1; val ny = (far / h).toInt() + 1; val gap = 0.13f * min(p.px(w), p.px(h)); val seen = Rect(-p.px(w), -p.px(h), size.width + p.px(w), size.height + p.px(h))
    rotate(-lean.toFloat(), o) { for (x in -nx..nx) for (y in -ny..ny) { val a = Offset(o.x + p.px(x * w), o.y - p.px((y + 1) * h)); val c = P.polar(P((x + 0.5) * w, (y + 0.5) * h).len, P((x + 0.5) * w, (y + 0.5) * h).dir + lean); if (!seen.contains(p.at(c))) continue
        val at = a + Offset(gap, gap); val s = Size(p.px(w) - 2 * gap, p.px(h) - 2 * gap); val k = kind(x, y); val round = CornerRadius(s.minDimension * 0.12f)
        if (k % 7 == 0) { drawRoundRect(PARK, at, s, round); for ((u, v) in listOf(0.3f to 0.35f, 0.7f to 0.3f, 0.5f to 0.72f)) drawCircle(TREE, s.minDimension * 0.16f, at + Offset(s.width * u, s.height * v)) }
        else { val roof = ROOFS[k % ROOFS.size]; drawRoundRect(Color(0x33573A20), at + Offset(gap * 0.5f, gap * 0.6f), s, round); drawRoundRect(roof, at, s, round); val i = s.minDimension * 0.2f; when (k % 4) { 0 -> drawRoundRect(Color(0x30FFFFFF), at + Offset(i, i), Size(s.width - 2 * i, s.height - 2 * i), round); 1 -> drawLine(Color(0x40FFFFFF), at + Offset(s.width * 0.5f, i * 0.4f), at + Offset(s.width * 0.5f, s.height - i * 0.4f), s.minDimension * 0.05f); 2 -> { drawRoundRect(PARK, at + Offset(i * 1.3f, i * 1.3f), Size(s.width - 2.6f * i, s.height - 2.6f * i), round) }; else -> drawRect(Color(0x26000000), at + Offset(s.width * 0.62f, s.height * 0.16f), Size(i, i)) } } } }
    if (dim > 0f) drawRect(STREET.copy(alpha = dim)) }

/** The town in the space it is given. [half]: how many blocks are seen on each side of [mid] at least. A finger's place comes in blocks, with the plan turned back. */
@Composable internal fun BoxWithConstraintsScope.Streets(tag: String, says: String, half: Double, lean: Double, mid: P = P.O, tall: Double = half, w: Double = 1.0, h: Double = 1.0, dim: Float = 0f, step: Any? = Unit, onDown: (P) -> Boolean = { false }, onMove: (at: P, by: P) -> Unit = { _, _ -> }, onUp: (at: P, tapped: Boolean) -> Unit = { _, _ -> }, spots: @Composable (Plot) -> Unit = {}, draw: DrawScope.(Plot) -> Unit) {
    val plot = rememberStreets(half, tall, mid); fun back(p: P) = P.polar(p.len, p.dir - lean)
    Canvas(Modifier.fillMaxSize().clipToBounds()) { blocks(plot, lean, w, h, dim) }
    Canvas(Modifier.fillMaxSize().clipToBounds().testTag(tag).semantics { contentDescription = says }.fingerFor(step, { onDown(back(plot.back(it))) }, { at, by -> onMove(back(plot.back(at)), back(P(by.x / plot.scale.toDouble(), -by.y / plot.scale.toDouble()))) }, { at, t -> onUp(back(plot.back(at)), t) })) { val p = Plot(plot.rect, plot.bounds); draw(p) }
    spots(plot) }
@Composable internal fun BoxWithConstraintsScope.rememberStreets(half: Double, tall: Double, mid: P): Plot { val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val d = LocalDensity.current; return remember(half, tall, mid, w, h, d) { flat(Size(w, h), mid, min(w / (2 * half), h / (2 * tall)).toFloat()) } }

/** A walk along the streets. */
internal fun DrawScope.walk(p: Plot, ps: List<P>, color: Color, width: Float = 5f, to: (P) -> P) { for (i in 1 until ps.size) side(p, to(ps[i - 1]), to(ps[i]), Color.White.copy(alpha = 0.9f * color.alpha), (width + 3.5f).dp); for (i in 1 until ps.size) side(p, to(ps[i - 1]), to(ps[i]), color, width.dp) }
/** Someone on foot, from above. */
internal fun DrawScope.person(o: Offset, color: Color, k: Float = 1f) { val s = k.dp.toPx(); val x = o.x; val y = o.y; drawOval(Color(0x4D402A18), Offset(x - 11 * s, y - 4 * s), Size(24 * s, 8 * s)); fun bar(a: Offset, b: Offset, w: Float, c: Color) = drawLine(c, a, b, w * s, StrokeCap.Round);
    val l = Offset(x, y - 13 * s); val u = Offset(x, y - 19 * s)
    for (d in listOf(-3.2f, 3.2f)) bar(Offset(x + d * s, y - 9 * s), Offset(x + d * s, y - 1.5f * s), 5.4f, INK); bar(l, u, 17f, INK); for (d in listOf(-1, 1)) bar(Offset(x + d * 6 * s, y - 20 * s), Offset(x + d * 9.5f * s, y - 11 * s), 6.4f, INK); for (d in listOf(-1, 1)) bar(Offset(x + d * 6 * s, y - 20 * s), Offset(x + d * 9.5f * s, y - 11 * s), 3.6f, color); bar(l, u, 14f, color)
    val h = Offset(x, y - 33 * s); drawCircle(INK, 8.6f * s, h); drawCircle(Color(0xFFA9683F), 7.2f * s, h); drawArc(Color(0xFF2E1C16), 170f, 200f, true, h - Offset(7.4f * s, 7.6f * s), Size(14.8f * s, 14f * s)); for (d in listOf(-2.6f, 2.6f)) drawCircle(INK, 1.05f * s, h + Offset(d * s, 1.6f * s)) }
/** A round well with water in it. */
internal fun DrawScope.well(o: Offset, k: Float = 1f, water: Color = Color(0xFF2F8FD0)) { val s = k.dp.toPx(); drawCircle(Color(0x40402A18), 14 * s, o + Offset(1 * s, 3 * s)); drawCircle(INK, 14 * s, o); drawCircle(Color(0xFFCFC7BC), 12.6f * s, o); for (i in 0..7) { val a = i * 45.0; drawLine(INK.copy(alpha = 0.35f), o + Offset(cosd(a).toFloat(), sind(a).toFloat()) * (8.6f * s), o + Offset(cosd(a).toFloat(), sind(a).toFloat()) * (12.4f * s), 1.2f * s) }; drawCircle(INK, 8.8f * s, o); drawCircle(water, 7.6f * s, o); drawArc(Color.White.copy(alpha = 0.7f), 190f, 80f, false, o - Offset(5 * s, 5 * s), Size(10 * s, 10 * s), style = Stroke(1.6f * s, cap = StrokeCap.Round)) }
/** A crossing that has been marked. */
internal fun DrawScope.chalk(o: Offset, color: Color, k: Float = 1f, on: Boolean = true) { val s = k.dp.toPx(); if (on) { drawCircle(Color.White, 10 * s, o); drawCircle(color, 8 * s, o); drawCircle(Color.White, 2.6f * s, o) } else { drawCircle(Color.White, 9 * s, o); drawCircle(color, 8 * s, o, style = Stroke(2.5f * s)) } }

/** A walk of whole blocks that a finger traces: it goes to the next crossing when the finger is well on its way there, and going straight back rubs a block out. */
internal class Trace(val most: Int) { var path = listOf(P.O); val at get() = path.last(); val long get() = path.size - 1
    fun to(p: P): Boolean { val c = at; val d = p - c; if (maxOf(abs(d.x), abs(d.y)) < 0.62) return false; val n = if (abs(d.x) >= abs(d.y)) P(c.x + (if (d.x > 0) 1 else -1), c.y) else P(c.x, c.y + if (d.y > 0) 1 else -1); return go(n) }
    fun go(n: P): Boolean { if (path.size > 1 && path[path.size - 2].near(n)) { path = path.dropLast(1); return true }; if (long >= most) return false; path = path + n; return true } }
internal val WAYS = listOf(Triple("←", "Left", P(-1, 0)), Triple("↑", "Up", P(0, 1)), Triple("↓", "Down", P(0, -1)), Triple("→", "Right", P(1, 0)))
internal fun name(p: P) = "(${num(p.x)}, ${num(p.y)})"
internal fun whole(p: P) = P(p.x.roundToInt() + 0.0, p.y.roundToInt() + 0.0)
