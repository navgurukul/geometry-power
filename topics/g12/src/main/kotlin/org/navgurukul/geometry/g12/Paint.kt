package org.navgurukul.geometry.g12

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.sans
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// The bead seller's stall and everything on it: a papaya wall, a cobalt trunk with marigold edges, brass bars, a sea-green tray, glass beads. And small shared controls.

internal object Hue {
    val ink = Color(0xFF1B2450); val wallTop = Color(0xFFFFDCC2); val wallLow = Color(0xFFF8B796); val cobalt = Color(0xFF2B4FB0); val deep = Color(0xFF1A3280); val marigold = Color(0xFFFFC02E); val brass = Color(0xFFD69B2D); val brassLight = Color(0xFFFFE08A); val brassDark = Color(0xFF8A5710)
    val sea = Color(0xFF16A394); val seaDark = Color(0xFF0A6B63); val cream = Color(0xFFFFF8EC); val wood = Color(0xFF8E4331); val woodDark = Color(0xFF632A20); val bad = Color(0xFFC2114E); val leaf = Color(0xFF1C7A48); val word = Color(0xFFB3123E); val pale = Color(0xFF5B6187)
    val wall = Brush.verticalGradient(listOf(wallTop, wallLow)); val paper = Brush.verticalGradient(listOf(Color(0xFFFFFBF3), Color(0xFFFBEFDD)))
    val BEADS = listOf(Color(0xFFE5304F), Color(0xFF2F6BE0), Color(0xFFFFB31A), Color(0xFF18A77E), Color(0xFF8A46D8), Color(0xFFF2703F), Color(0xFF19A9D6))
    /** Two colours for two pairs of matching sides: never the only sign of a match. */
    val one = Color(0xFFD5266A); val two = Color(0xFF2456C7)
}

// ---- Floor and controls ----

/** [say] at the top (and [more], quieter), the [scene] in all the room there is, and [pad] below, never lower than [room]: a figure must not move while a finger holds it. Words take [lines] lines, and one more in big letters. */
@Composable
internal fun Floor(say: String, ground: Brush, more: String = "", light: Boolean = false, lines: Int = 2, room: Dp = 58.dp, pad: @Composable ColumnScope.() -> Unit = {}, scene: @Composable BoxWithConstraintsScope.() -> Unit) { val font = LocalDensity.current.fontScale; val ink = if (light) Color(0xFFFFFAF0) else Hue.ink; val glow = if (light) Hue.marigold else Hue.word
    Column(Modifier.fillMaxSize().background(ground)) {
        // The place for words keeps its height, so the work does not jump when a sentence grows.
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp).heightIn(min = (25 * (if (font > 1.1f) lines + 1 else lines) * font + if (more.isEmpty()) 0f else 21 * font).dp).semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.Center, Alignment.CenterHorizontally) {
            Say(say, style = sans(19.sp, ink, FontWeight.SemiBold, TextAlign.Center), glow = glow); if (more.isNotEmpty()) Say(more, style = sans(16.sp, ink.copy(alpha = 0.85f), align = TextAlign.Center), glow = glow) }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), content = scene)
        Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp, top = 4.dp).heightIn(min = room), Arrangement.spacedBy(9.dp, Alignment.CenterVertically), Alignment.CenterHorizontally, pad) } }

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Bar(content: @Composable () -> Unit) = FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(8.dp)) { content() }
/** The one main action. */
@Composable internal fun Go(text: String, enabled: Boolean = true, tight: Boolean = false, onClick: () -> Unit) = Press(onClick, Modifier.heightIn(min = 52.dp), color = if (enabled) Ella.purple else Color(0xFFD9CFC9), shape = RoundedCornerShape(30.dp), border = null, enabled = enabled) { T(text, display(21.sp, if (enabled) Color.White else Color(0xFF6B5F5A)), Modifier.padding(horizontal = if (tight) 17.dp else 26.dp, vertical = 12.dp)) }
/** A quieter choice. */
@Composable internal fun Pick(text: String, on: Boolean = false, enabled: Boolean = true, says: String? = null, tight: Boolean = false, wide: Dp = 0.dp, onClick: () -> Unit) = Press(onClick, Modifier.heightIn(min = 52.dp).widthIn(min = wide).let { m -> if (says == null) m else m.semantics { contentDescription = says } }, color = if (on) Ella.lilac else Color.White, shape = RoundedCornerShape(16.dp), border = if (on) Ella.purple else Hue.ink.copy(alpha = 0.16f), enabled = enabled) {
    Geo(text, Modifier.padding(horizontal = if (tight) 9.dp else 14.dp, vertical = 12.dp), sans(17.sp, if (!enabled) Hue.pale.copy(alpha = 0.55f) else if (on) Ella.purpleDark else Hue.ink, FontWeight.SemiBold, TextAlign.Center)) }
/** Signs that appear because of what was done. */
@Composable internal fun Slip(text: String, light: Boolean = false, tight: Boolean = false) = Box(Modifier.background(if (light) Color(0x2EFFFFFF) else Color.White, RoundedCornerShape(14.dp)).border(1.dp, Hue.ink.copy(alpha = 0.10f), RoundedCornerShape(14.dp)).padding(horizontal = if (tight) 7.dp else 14.dp, vertical = 8.dp), Alignment.Center) { Geo(text, style = display(19.sp, if (light) Color.White else Hue.ink)) }

/** Signs laid on the counter below the trunk: the place for buttons keeps its height, so nothing moves under a finger that is still pulling. */
@Composable internal fun BoxWithConstraintsScope.Signs(vararg texts: String) = Box(Modifier.align(Alignment.BottomCenter).padding(horizontal = 4.dp, vertical = 10.dp)) { val big = LocalDensity.current.fontScale > 1.1f; Bar { for (t in texts) Slip(t, tight = big) } }

/** Runs from 0 to 1 whenever [key] changes to something that is not null or 0; at once when still. */
@Composable internal fun rememberRun(key: Any?, still: Boolean, ms: Int): State<Float> { val t = remember { mutableFloatStateOf(if (key == null || key == 0 || key == false) 0f else if (still) 1f else 0f) }
    LaunchedEffect(key) { if (key == null || key == 0 || key == false) { t.floatValue = 0f; return@LaunchedEffect }; if (still) { t.floatValue = 1f; return@LaunchedEffect }; t.floatValue = 0f; val from = withFrameNanos { it }; while (t.floatValue < 1f) withFrameNanos { t.floatValue = ((it - from) / 1e6f / ms).coerceIn(0f, 1f) } }
    return t }

/** Scenery that stays as it is while other things move over it. It has a layer of its own, so that a moving thing does not have it drawn again; [keys] say when it is really different. */
@Composable internal fun Backdrop(vararg keys: Any?, draw: DrawScope.() -> Unit) { val first = remember(*keys) { draw }; Canvas(Modifier.fillMaxSize().graphicsLayer {}, first) }

// ---- Small geometry of the screen ----

/** One step in direction [deg], anticlockwise from the right, as the screen has it. */
internal fun ray(deg: Double) = Offset(cos(deg * PI / 180).toFloat(), -sin(deg * PI / 180).toFloat())
internal fun mix(a: Offset, b: Offset, t: Float) = a + (b - a) * t
internal fun mix(a: P, b: P, t: Double) = a + (b - a) * t
internal fun mix(a: List<P>, b: List<P>, t: Double) = a.indices.map { mix(a[it], b[it], t) }
internal fun ease(t: Float) = t.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
/** The part of a movement from [from] to [to], both between 0 and 1. */
internal fun part(t: Float, from: Float, to: Float) = ease((t - from) / (to - from))
internal fun near(a: Offset, b: Offset, r: Float) = (a - b).getDistance() < r
internal fun gapTo(p: Offset, a: Offset, b: Offset): Float { val d = b - a; val l = d.x * d.x + d.y * d.y; val t = if (l < 1e-6f) 0f else (((p.x - a.x) * d.x + (p.y - a.y) * d.y) / l).coerceIn(0f, 1f); return (p - a - d * t).getDistance() }
/** All of [ps] inside [box], [pad] pixels clear, never more than [most] pixels to a step. */
internal fun plotIn(box: Rect, ps: List<P>, pad: Float, most: Float = Float.MAX_VALUE): Plot { val s = Span.of(ps); val w = max(1f, box.width - 2 * pad); val h = max(1f, box.height - 2 * pad); val k = min(most.toDouble(), min(w / max(s.w, 1e-6), h / max(s.h, 1e-6))); val half = P(w / k / 2, h / k / 2); return Plot(Rect(box.left + pad, box.top + pad, box.left + pad + w, box.top + pad + h), Span(s.mid - half, s.mid + half)) }
internal fun pathOf(ps: List<Offset>, closed: Boolean = true) = Path().apply { ps.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }; if (closed) close() }
/** Dashes for each size of [u], made once: they are asked for in every frame. */
private val DASHES = HashMap<Float, PathEffect>()
internal fun dashes(u: Float) = DASHES.getOrPut(u) { PathEffect.dashPathEffect(floatArrayOf(7 * u, 5 * u)) }
/** One path that is used again and again for what moves; a canvas keeps its own copy of what it was given. */
private val SCRATCH = Path()
private fun trace(ps: List<Offset>, closed: Boolean): Path { SCRATCH.rewind(); for (i in ps.indices) { val p = ps[i]; if (i == 0) SCRATCH.moveTo(p.x, p.y) else SCRATCH.lineTo(p.x, p.y) }; if (closed) SCRATCH.close(); return SCRATCH }
internal fun DrawScope.fill(color: Color, a: Offset, b: Offset, c: Offset) { SCRATCH.rewind(); SCRATCH.moveTo(a.x, a.y); SCRATCH.lineTo(b.x, b.y); SCRATCH.lineTo(c.x, c.y); SCRATCH.close(); drawPath(SCRATCH, color) }
/** A shape that moves: filled, and with a line round it when [line] says how. */
internal fun DrawScope.shape(ps: List<Offset>, color: Color, line: Stroke? = null, closed: Boolean = true) = if (line == null) drawPath(trace(ps, closed), color) else drawPath(trace(ps, closed), color, style = line)

// ---- Things ----

/** Glass of each colour for a bead of size 1 at the origin. A tray holds forty beads and is drawn sixty times a second, so the glass is made once. */
private val GLASS = HashMap<Color, Brush>()
private fun glass(c: Color) = GLASS.getOrPut(c) { Brush.radialGradient(listOf(lerp(c, Color.White, 0.55f), c, lerp(c, Color.Black, 0.38f)), Offset(-0.3f, -0.35f), 1.55f) }
/** A glass bead: a shadow, the glass and a glint. */
internal fun DrawScope.bead(c: Offset, r: Float, color: Color, alpha: Float = 1f, shade: Boolean = true) { if (shade) drawOval(Color(0xFF4A1D12).copy(alpha = 0.22f * alpha), c + Offset(-r * 0.95f, r * 0.42f), Size(r * 2.1f, r * 0.95f))
    withTransform({ translate(c.x, c.y); scale(r, r, Offset.Zero) }) { drawCircle(glass(color), 1f, Offset.Zero, alpha) }; drawCircle(Color.White.copy(alpha = 0.85f * alpha), r * 0.24f, c - Offset(r * 0.36f, r * 0.4f)) }
/** A flat brass bar with a pin at each end. */
internal fun DrawScope.bar(a: Offset, b: Offset, w: Float, light: Color = Hue.brassLight, color: Color = Hue.brass, dark: Color = Hue.brassDark, alpha: Float = 1f, pins: Boolean = true) { val l = (b - a).getDistance(); if (l < 0.5f) return; val n = Offset(-(b - a).y, (b - a).x).let { if (it.y < 0) it * -1f else it } / l * (w / 2)
    drawLine(Color(0xFF4A1D12).copy(alpha = 0.20f * alpha), a + Offset(0f, w * 0.28f), b + Offset(0f, w * 0.28f), w * 1.06f, StrokeCap.Round); drawLine(dark.copy(alpha = alpha), a, b, w, StrokeCap.Round); drawLine(color.copy(alpha = alpha), a, b, w * 0.76f, StrokeCap.Round); drawLine(light.copy(alpha = 0.55f * alpha), a - n * 0.18f, b - n * 0.18f, w * 0.38f, StrokeCap.Round); drawLine(light.copy(alpha = 0.9f * alpha), a - n * 0.34f, b - n * 0.34f, w * 0.16f, StrokeCap.Round); if (pins) { pin(a, w * 0.42f, alpha); pin(b, w * 0.42f, alpha) } }
internal fun DrawScope.pin(c: Offset, r: Float, alpha: Float = 1f) { drawCircle(Hue.ink.copy(alpha = alpha), r * 1.12f, c); drawCircle(Color(0xFFEAF0FF).copy(alpha = alpha), r * 0.74f, c); drawCircle(Hue.ink.copy(alpha = 0.55f * alpha), r * 0.25f, c) }

/** A small label that can be read on anything. */
internal fun DrawScope.stamp(set: GeoSetter, text: String, at: Offset, u: Float, color: Color = Hue.ink, size: Float = 16f, alpha: Float = 1f, paper: Color = Color(0xFFFFFDF8)) { if (alpha <= 0.02f) return; val b = set.set(text, display(size.sp, color.copy(alpha = alpha))); val w = max(b.w + 13 * u, b.h + 4 * u); val h = b.h + 3 * u; val c = Offset(at.x.coerceIn(w / 2 + 2 * u, max(w / 2 + 2 * u, this.size.width - w / 2 - 2 * u)), at.y.coerceIn(h / 2 + 1, max(h / 2 + 1, this.size.height - h / 2 - 1)))
    drawRoundRect(Color(0xFF4A1D12).copy(alpha = 0.16f * alpha), c + Offset(-w / 2, -h / 2 + 1.6f * u), Size(w, h), CornerRadius(h / 2)); drawRoundRect(paper.copy(alpha = alpha), c - Offset(w / 2, h / 2), Size(w, h), CornerRadius(h / 2)); drawRoundRect(color.copy(alpha = 0.35f * alpha), c - Offset(w / 2, h / 2), Size(w, h), CornerRadius(h / 2), style = Stroke(1.2f * u)); b.draw(this, c - Offset(b.w / 2, b.h / 2)) }
internal fun DrawScope.dashed(a: Offset, b: Offset, u: Float, color: Color = Hue.ink, width: Float = 2.2f) = drawLine(color, a, b, width * u, StrokeCap.Round, dashes(u))
internal fun DrawScope.arrowTo(a: Offset, b: Offset, u: Float, color: Color, width: Float = 3f) { val l = (b - a).getDistance(); if (l < 2) return; val d = (b - a) / l; val n = Offset(-d.y, d.x); val k = 9 * u; drawLine(color, a, b - d * (k * 0.5f), width * u, StrokeCap.Round); fill(color, b, b - d * k + n * (k * 0.55f), b - d * k - n * (k * 0.55f)) }
/** A slice of a corner, [by] degrees anticlockwise from [from]. */
internal fun DrawScope.wedge(c: Offset, from: Double, by: Double, r: Float, color: Color, u: Float, alpha: Float = 0.75f, rim: Boolean = true) { if (by <= 0.05) return; val o = Offset(c.x - r, c.y - r); drawArc(color.copy(alpha = alpha), -from.toFloat(), -by.toFloat(), true, o, Size(2 * r, 2 * r)); if (rim) drawArc(lerp(color, Hue.ink, 0.45f), -from.toFloat(), -by.toFloat(), false, o, Size(2 * r, 2 * r), style = Stroke(1.8f * u)) }
/** Strokes across a side for "equal": [n] of them. */
internal fun DrawScope.strokes(a: Offset, b: Offset, n: Int, u: Float, color: Color, at: Float = 0.5f, alpha: Float = 1f) { val l = (b - a).getDistance(); if (l < 1) return; val d = (b - a) / l; val h = Offset(-d.y, d.x) * (8.5f * u); val m = mix(a, b, at); for (i in 0 until n) { val c = m + d * ((i - (n - 1) / 2f) * 6 * u); drawLine(Color.White.copy(alpha = 0.9f * alpha), c - h * 1.1f, c + h * 1.1f, 5.6f * u, StrokeCap.Round); drawLine(color.copy(alpha = alpha), c - h, c + h, 3f * u, StrokeCap.Round) } }
/** Arrowheads along a side for "parallel", pointing the way a → b: [n] of them. */
internal fun DrawScope.heads(a: Offset, b: Offset, n: Int, u: Float, color: Color, at: Float = 0.5f, alpha: Float = 1f) { val l = (b - a).getDistance(); if (l < 1) return; val d = (b - a) / l; val h = Offset(-d.y, d.x) * (7 * u); val m = mix(a, b, at); for ((w, c) in listOf(6.4f to Color.White, 3.2f to color)) for (i in 0 until n) { val t = m + d * ((i - (n - 1) / 2f) * 7.5f * u + 4 * u); val s = t - d * (7 * u); val o = c.copy(alpha = c.alpha * alpha); drawLine(o, s + h, t, w * u, StrokeCap.Round); drawLine(o, s - h, t, w * u, StrokeCap.Round) } }

/** The stall: cloth awning, threads of beads hanging in front of the wall, and a wooden counter from [table] down. */
internal fun DrawScope.stall(u: Float, table: Float) { val w = size.width; val n = max(6, (w / (46 * u)).toInt()); val s = w / n; val h = min(26 * u, table * 0.12f)
    if (table > 190 * u) { /* The threads hang down into the empty wall, and stop well above the highest tray. */ val drop = ((table - 160 * u) * 0.42f).coerceIn(16 * u, 74 * u) + ((table - 340 * u) * 0.7f).coerceIn(0f, 110 * u); for (i in 0 until n) { val x = s * (i + 0.5f); if (i % 2 == 1) { val m = (drop * (0.55f + 0.45f * ((i * 37) % 10) / 10f) / (8.4f * u)).toInt().coerceAtLeast(2); drawLine(Hue.ink.copy(alpha = 0.25f), Offset(x, h), Offset(x, h + m * 8.4f * u), u); for (k in 0 until m) bead(Offset(x, h + 8 * u + k * 8.4f * u), (if (k == m - 1) 5.4f else 3.7f) * u, Hue.BEADS[(i * 3 + k * (1 + i % 3)) % 7], shade = false) } } }
    for (i in 0 until n) { val c = if (i % 2 == 0) Hue.cobalt else Hue.cream; drawRect(c, Offset(s * i, 0f), Size(s + 1, h * 0.55f)); drawArc(c, 0f, 180f, true, Offset(s * i, h * 0.55f - s * 0.36f), Size(s, s * 0.72f)) }
    drawRect(Brush.verticalGradient(listOf(Color(0x33000000), Color.Transparent), 0f, h * 0.5f), Offset.Zero, Size(w, h * 0.5f))
    drawRect(Brush.verticalGradient(listOf(Hue.wood, Hue.woodDark), table, max(table + 1, size.height)), Offset(0f, table), Size(w, max(1f, size.height - table))); drawRect(Color(0xFFB96A4E), Offset(0f, table), Size(w, 5 * u))
    var y = table + 24 * u; while (y < size.height) { drawLine(Color.Black.copy(alpha = 0.13f), Offset(0f, y), Offset(w, y), 1.5f * u); y += 26 * u } }

/** The trunk under the arms, seen from the front: [a] and [d] are the two pins it holds, one cm is [cm] pixels. */
internal fun DrawScope.trunk(a: Offset, d: Offset, cm: Float, floor: Float, u: Float) { val l = a.x - 3.2f * cm; val r = d.x + 3.2f * cm; val t = a.y + 0.75f * cm; val h = floor - t; val round = CornerRadius(5 * u)
    drawOval(Color(0xFF3A120A).copy(alpha = 0.28f), Offset(l - 6 * u, floor - 7 * u), Size(r - l + 12 * u, 15 * u))
    drawRoundRect(Hue.deep, Offset(l, a.y - 1.9f * cm), Size(1.0f * cm, 2.9f * cm), round); drawRoundRect(Hue.deep, Offset(r - 1.0f * cm, a.y - 1.9f * cm), Size(1.0f * cm, 2.9f * cm), round)
    drawRoundRect(Brush.verticalGradient(listOf(Hue.cobalt, Hue.deep), t, floor), Offset(l, t), Size(r - l, h), round); drawRoundRect(Hue.marigold, Offset(l + 4 * u, t + 4 * u), Size(r - l - 8 * u, h - 8 * u), CornerRadius(3 * u), style = Stroke(2 * u))
    // Painted flowers, as on a tin trunk.
    val cy = t + h / 2; for (i in 0..4) { val c = Offset(l + (r - l) * (i + 0.5f) / 5, cy); val k = min(0.95f * cm, h * 0.27f); if (i % 2 == 0) { for (j in 0..5) drawCircle(if (i == 2) Color(0xFFFF7D8F) else Hue.cream, k * 0.36f, c + ray(j * 60.0) * (k * 0.55f)); drawCircle(Hue.marigold, k * 0.30f, c) } else drawPath(pathOf(listOf(c - Offset(0f, k * 0.8f), c + Offset(k * 0.6f, 0f), c + Offset(0f, k * 0.8f), c - Offset(k * 0.6f, 0f))), Color(0xFF62D0BF)) }
    drawLine(Hue.brassDark, a, d, 0.62f * cm, StrokeCap.Round); drawLine(Hue.brass, a, d, 0.44f * cm, StrokeCap.Round) }

/** The tray: [b] is its left pin on the screen, [turn] its tilt in degrees (right end up above 0). It reaches from [from] to [to] cm along its floor. */
internal fun DrawScope.tray(b: Offset, turn: Double, cm: Float, from: Float, to: Float, u: Float, holes: IntRange? = null, alpha: Float = 1f, inside: DrawScope.() -> Unit = {}) = withTransform({ translate(b.x, b.y); rotate(-turn.toFloat(), Offset.Zero) }) {
    val l = from * cm; val r = to * cm; val top = -TRAY_RIM * cm
    drawRect(GLAZE, Offset(l, top), Size(r - l, -top), alpha); if (alpha > 0.9f) { for (i in 1..4) drawRect(SHADE_IN, Offset(l, top), Size(r - l, -top * 0.15f * i)); inside() }
    val rail = 0.98f * cm; drawRoundRect(Hue.seaDark.copy(alpha = alpha), Offset(l - 0.28f * cm, -rail / 2), Size(r - l + 0.56f * cm, rail * 1.06f), CornerRadius(rail / 2)); drawRoundRect(Hue.sea.copy(alpha = alpha), Offset(l - 0.18f * cm, -rail / 2), Size(r - l + 0.36f * cm, rail * 0.86f), CornerRadius(rail / 2))
    for (x in listOf(l, r)) drawLine(Hue.seaDark.copy(alpha = alpha), Offset(x, 0f), Offset(x, top), 0.36f * cm, StrokeCap.Round)
    if (holes != null) for (h in holes) { drawCircle(Hue.cream, 0.27f * cm, Offset(h * cm, 0f)); drawCircle(Hue.ink, 0.18f * cm, Offset(h * cm, 0f)) } }
private val GLAZE = lerp(Hue.sea, Color.White, 0.72f); private val SHADE_IN = Color(0x0A003A35)
internal const val TRAY_FLOOR = 0.5f
internal const val TRAY_RIM = 2.0f

/** Pencil paper on the counter, for figures with nothing around them. */
internal fun DrawScope.sheet(u: Float, m: Float = 10f * u) { drawRoundRect(Color(0xFF4A1D12).copy(alpha = 0.14f), Offset(m, m + 3 * u), Size(size.width - 2 * m, size.height - 2 * m), CornerRadius(12 * u)); drawRoundRect(Hue.paper, Offset(m, m), Size(size.width - 2 * m, size.height - 2 * m), CornerRadius(12 * u)) }
