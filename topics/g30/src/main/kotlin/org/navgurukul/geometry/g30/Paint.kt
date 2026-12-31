package org.navgurukul.geometry.g30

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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.foot
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.arc
import org.navgurukul.geometry.kit.geo.ring
import org.navgurukul.geometry.kit.geo.side
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

internal val SHEET = Span(P(0, 0), P(Boards.W, Boards.W))
/** Where the paper lies in a space: as wide as it goes, a little taller than wide where there is room. */
internal fun DrawScope.paperRect() = paperRect(size, density)
internal fun paperRect(size: Size, dp: Float): Rect { val w = size.width - 20 * dp; val h = min(size.height - 8 * dp, w * 1.3f); return Rect(Offset(10 * dp, (size.height - h) / 2 - 1 * dp), Size(w, h)) }
/** The working square in the middle of the paper. */
internal fun sheetPlot(size: Size, dp: Float): Plot { val r = paperRect(size, dp); val s = min(r.width, r.height); return Plot(Rect(r.center - Offset(s / 2, s / 2), Size(s, s)), SHEET) }

internal fun DrawScope.paper(r: Rect, tone: Color = Hue.paper) { val d = density; val c = CornerRadius(5 * d)
    drawRoundRect(Color.Black.copy(alpha = 0.16f), r.topLeft + Offset(2 * d, 7 * d), r.size, c); drawRoundRect(Color.Black.copy(alpha = 0.12f), r.topLeft + Offset(1 * d, 3 * d), r.size, c)
    drawRoundRect(tone, r.topLeft, r.size, c); drawRoundRect(Hue.paperEdge, r.topLeft, r.size, c, style = Stroke(1 * d))
    val i = 7 * d; drawRoundRect(Hue.paperEdge.copy(alpha = 0.55f), r.topLeft + Offset(i, i), Size(r.width - 2 * i, r.height - 2 * i), CornerRadius(3 * d), style = Stroke(1 * d))
    // A small eight-pointed star cut in each corner, as on the old plans.
    for (i in 0..3) eight(Offset(if (i % 2 == 0) r.left + 17 * d else r.right - 17 * d, if (i < 2) r.top + 17 * d else r.bottom - 17 * d), 6.4f * d, 3.6f * d, Hue.paperEdge) }

/** A mark pricked in the paper. */
internal fun DrawScope.mark(plot: Plot, p: P, color: Color = Hue.ink, big: Boolean = true, ground: Color = Hue.paper) { val c = plot.at(p); val d = density; val r = (if (big) 5.5f else 4f) * d
    drawCircle(ground, r + 2 * d, c); drawCircle(color, r, c); drawCircle(ground.copy(alpha = 0.9f), r * 0.32f, c); plot.ink.dot(c, r + d) }
/** A place found by two strokes: a small ring, so it is not taken for a mark that was there from the start. */
internal fun DrawScope.found(plot: Plot, p: P, color: Color = Hue.ink, ground: Color = Hue.paper, r: Float = 5f) { val c = plot.at(p); val d = density; drawCircle(ground, (r + 1.5f) * d, c); drawCircle(color, r * d, c, style = Stroke(2.2f * d)); plot.ink.dot(c, (r + 1.5f) * d) }

/** Two brass legs, a needle on the left foot and a pencil on the right, seen from a little above: the hinge stands up from the paper. */
internal fun hinge(pin: Offset, tip: Offset, dp: Float, lean: Float = 0f): Offset { val m = (pin + tip) / 2f; val d = (tip - pin).getDistance(); val leg = max(104f * dp, d * 0.60f); val h = sqrt(max(0f, leg * leg - d * d / 4)); return m + Offset(h * (0.10f + lean), -max(h * 0.80f, 24f * dp)) }
internal fun DrawScope.compass(pin: Offset, tip: Offset, held: Boolean, lean: Float = 0f, alpha: Float = 1f, pencil: Color = Hue.ink, grip: Boolean = true, /** When given, letters keep clear of the legs. */ plot: Plot? = null) { val d = density; val top = hinge(pin, tip, d, lean); plot?.ink?.run { line(pin, top, 6 * d); line(tip, top, 6 * d) }; fun c(x: Color) = x.copy(alpha = x.alpha * alpha)
    // Its shadow falls to the right.
    val sh = Offset(9 * d, 7 * d); for (f in listOf(pin, tip)) drawLine(Color.Black.copy(alpha = 0.10f * alpha), top + sh, f + Offset(1 * d, 1 * d), 7 * d, StrokeCap.Round)
    if (grip) { drawCircle(c(pencil.copy(alpha = 0.13f)), 21 * d, tip); drawCircle(c(pencil.copy(alpha = 0.55f)), 21 * d, tip, style = Stroke(1.5f * d, pathEffect = if (held) null else dashed(d))) }
    leg(top, along(top, pin, 0.86f), 8.5f * d, 4.6f * d, c(Hue.brass), c(Hue.brassDark), c(Hue.brassPale)); drawLine(c(Hue.steel), along(top, pin, 0.85f), pin, 2.6f * d, StrokeCap.Round); drawLine(c(Color(0xFF4B5360)), along(top, pin, 0.95f), pin, 1.6f * d, StrokeCap.Round)
    leg(top, along(top, tip, 0.52f), 8.5f * d, 6f * d, c(Hue.brass), c(Hue.brassDark), c(Hue.brassPale)); leg(along(top, tip, 0.44f), along(top, tip, 0.86f), 8f * d, 8f * d, c(pencil), c(lerp(pencil, Color.Black, 0.4f)), c(lerp(pencil, Color.White, 0.45f)))
    val w0 = along(top, tip, 0.86f); val n = (tip - top).let { Offset(-it.y, it.x) / it.getDistance() } * (4 * d); shape(c(Color(0xFFEBCF9C))) { moveTo(w0.x + n.x, w0.y + n.y); lineTo(tip.x, tip.y); lineTo(w0.x - n.x, w0.y - n.y); close() }; drawLine(c(pencil), along(top, tip, 0.955f), tip, 2.6f * d, StrokeCap.Round)
    val ferrule = along(top, tip, 0.47f); drawCircle(c(Hue.brassDark), 7.2f * d, ferrule); drawCircle(c(if (held) Hue.miss else Hue.brassPale), 4.2f * d, ferrule)
    drawLine(c(Hue.brassDark), top - Offset(0f, 4 * d), top - Offset(-1 * d, 19 * d), 8 * d, StrokeCap.Round); drawLine(c(Hue.brass), top - Offset(0f, 4 * d), top - Offset(-1 * d, 19 * d), 5 * d, StrokeCap.Round)
    drawCircle(c(Hue.brassDark), 10.5f * d, top); drawCircle(c(Hue.brass), 8.8f * d, top); drawCircle(c(Hue.brassPale), 4 * d, top - Offset(1.5f * d, 1.5f * d)) }
private fun along(a: Offset, b: Offset, t: Float) = a + (b - a) * t
private fun DrawScope.leg(a: Offset, b: Offset, wa: Float, wb: Float, body: Color, edge: Color, shine: Color) { val v = b - a; val l = v.getDistance(); if (l < 1f) return; val n = Offset(-v.y, v.x) / l
    fun quad(k: Float, color: Color) = shape(color) { val p = n * (wa * k / 2); val q = n * (wb * k / 2); moveTo(a.x + p.x, a.y + p.y); lineTo(b.x + q.x, b.y + q.y); lineTo(b.x - q.x, b.y - q.y); lineTo(a.x - p.x, a.y - p.y); close() }
    quad(1.28f, edge); quad(0.96f, body); val o = n * (-wa * 0.16f); drawLine(shine, a + o, b + o, min(wa, wb) * 0.24f) }

/** A long flat piece of teak. */
internal fun DrawScope.teak(a: Offset, b: Offset, alpha: Float = 1f) { val v = b - a; val l = v.getDistance(); if (l < 2f) return; val u = v / l; val d = density; val n = Offset(-u.y, u.x); val s = a - u * (34 * d); val e = b + u * (34 * d); val w = 21 * d; val o = n * (w / 2 + 1.5f * d)
    drawLine(Color.Black.copy(alpha = 0.16f * alpha), s + o + Offset(2 * d, 5 * d), e + o + Offset(2 * d, 5 * d), w); drawLine(Color(0xFF7A4A22).copy(alpha = alpha), s + o, e + o, w); drawLine(Color(0xFFA86C35).copy(alpha = alpha), s + o - n * (1.5f * d), e + o - n * (1.5f * d), w * 0.8f)
    for (k in listOf(-0.22f, 0.08f, 0.26f)) drawLine(Color(0xFF7A4A22).copy(alpha = 0.35f * alpha), s + o + n * (w * k), e + o + n * (w * k), 1 * d); for (c in listOf(s, e)) drawCircle(Hue.brass.copy(alpha = alpha), 3 * d, c + o + (if (c == s) u else -u) * (10 * d)) }

/** A piece of arc in pencil: whole and even when its opening was taken, broken when it was only guessed. [from] and [by] in degrees. */
internal fun DrawScope.swung(plot: Plot, o: Circle, from: Double, by: Double, color: Color, guessed: Boolean = false, width: Dp = 2.6.dp) { if (abs(by) >= 359.9) ring(plot, o, color, width, dash = guessed) else if (abs(by) > 0.05) arc(plot, o, from, by, color, width, dash = guessed) }

/** Which bits of a ring a schoolbook would draw: short pieces round the crossings that matter. Degrees from and by. */
internal fun bits(m: Made, step: Int, half: Double = 17.0): List<Pair<Double, Double>> = m.bits.getOrPut(step to half) { pieces(m, step, half) }
private fun pieces(m: Made, step: Int, half: Double): List<Pair<Double, Double>> { val r = m.ring(step) ?: return emptyList(); val g = m.window.rails.size; val used = m.steps.flatMap { s -> when (s) { is Lath -> listOf(s.a, s.b); is Swing -> listOf(s.pin); else -> emptyList() } }.toSet()
    val on = m.at.filter { (id, _) -> id.split(".").let { q -> q.size == 3 && (q[0] == "${g + step}" || q[1] == "${g + step}") } }; val want = on.filter { it.key in used }.ifEmpty { val free = on.filter { it.key in m.shown }; free.filter { it.key.split(".")[0].toInt() >= g }.ifEmpty { free } }
    if (want.isEmpty()) return listOf(0.0 to 360.0); return want.values.map { (it - r.o.c).dir - half to 2 * half } }

/** The strokes of a piece of work. [ring] says which part of each swing is drawn (degrees from, by); by default, short pieces where they cross. */
internal fun DrawScope.strokes(plot: Plot, m: Made, upTo: Int = m.steps.size, thin: Boolean = false, color: (Int) -> Color = { shade(m, it) }, lathColor: Color = Hue.lath, solid: Boolean = false, ring: (Int) -> List<Pair<Double, Double>> = { bits(m, it) }) { val r = plot.rect
    for (i in 0 until min(upTo, m.steps.size)) { m.ring(i)?.let { k -> val broken = k.by is Guess && !solid; for ((from, by) in ring(i)) if (by < 359 || thin) swung(plot, k.o, from, by, color(i), broken, if (thin) 1.7.dp else 2.6.dp) else { swung(plot, k.o, from, by, color(i).copy(alpha = 0.42f), broken, 1.7.dp); for ((f, b) in bits(m, i, 13.0)) if (b < 359) swung(plot, k.o, f, b, color(i), broken) } }
        m.rule(i)?.let { k -> run(plot, k.a, k.b, r, lathColor, if (thin) 2.dp else 3.dp) } } }
internal fun shade(m: Made, step: Int): Color { val s = m.steps.getOrNull(step) as? Swing ?: return Hue.ink; val first = (m.steps.firstOrNull { it is Swing } as Swing).pin; return if (s.pin == first || s.pin == "A") Hue.one else Hue.two }
/** The whole line through two places, as far as the edge of [r]. */
internal fun DrawScope.run(plot: Plot, a: P, b: P, r: Rect, color: Color, width: Dp, dash: Boolean = false, by: Float = 1f) { val s = plot.at(a); val v = plot.at(b) - s; val l = v.getDistance(); if (l < 0.5f) return; val u = v / l; var lo = -1e6f; var hi = 1e6f
    for ((x, d, m, n) in listOf(floatArrayOf(s.x, u.x, r.left + 9 * density, r.right - 9 * density), floatArrayOf(s.y, u.y, r.top + 9 * density, r.bottom - 9 * density))) { if (abs(d) < 1e-5f) { if (x < m || x > n) return } else { val p = (m - x) / d; val q = (n - x) / d; lo = max(lo, min(p, q)); hi = min(hi, max(p, q)) } }
    if (hi <= lo) return; val c = (lo + hi) / 2; val h = (hi - lo) / 2 * by; side(plot, plot.back(s + u * (c - h)), plot.back(s + u * (c + h)), color, width, dash) }
/** What was there before anyone drew: a gap, two arms, a wall. */
internal fun DrawScope.rails(plot: Plot, w: Window, color: Color = Hue.ink, width: Dp = 3.dp) { for (r in w.rails) if (r.run == Run.LINE) run(plot, w[r.a], w[r.b], plot.rect, color, width) else side(plot, w[r.a], w[r.b], color, width, dash = r.a == "A") }

/** One path for every small shape, filled in again each time: nothing is made while things move. Only the drawing thread uses it. */
private val pen = Path()
internal fun DrawScope.shape(color: Color, build: Path.() -> Unit) { pen.reset(); pen.build(); drawPath(pen, color) }
/** One flat piece with these corners. */
internal fun DrawScope.piece(plot: Plot, ps: List<P>, color: Color) = shape(color) { for ((i, p) in ps.withIndex()) { val q = plot.at(p); if (i == 0) moveTo(q.x, q.y) else lineTo(q.x, q.y) }; close() }
/** Points of an eight-pointed star. */
private val RAYS = Array(16) { k -> (k * PI / 8 - PI / 2).let { Offset(cos(it).toFloat(), sin(it).toFloat()) } }
internal fun DrawScope.eight(c: Offset, out: Float, inner: Float, color: Color) = shape(color) { for (k in 0 until 16) { val q = if (k % 2 == 0) out else inner; val x = c.x + RAYS[k].x * q; val y = c.y + RAYS[k].y * q; if (k == 0) moveTo(x, y) else lineTo(x, y) }; close() }
private val dashes = HashMap<Float, PathEffect>()
/** The broken ring round something loose or half chosen. */
internal fun dashed(d: Float) = dashes.getOrPut(d) { PathEffect.dashPathEffect(floatArrayOf(5 * d, 4 * d)) }

// ------------------------------------------------------------------ the windows

/** A pointed palace arch inside [r]. */
private val arches = HashMap<Rect, Path>()
internal fun arch(r: Rect): Path { if (arches.size > 60) arches.clear(); return arches.getOrPut(r) { newArch(r) } }
private val lights = HashMap<Triple<Offset, Float, Int>, Brush>()
/** What is seen through a window: night at 0, full light at 1. */
private fun light(i: Rect, lit: Float): Brush { val n = (lit * 24).toInt(); if (lights.size > 160) lights.clear(); return lights.getOrPut(Triple(i.center, i.height, n)) { val t = n / 24f; Brush.radialGradient(listOf(lerp(Color(0xFF4A3E66), Color(0xFFFFE08C), t), lerp(Hue.night, Color(0xFFF0A13A), t)), i.center, i.height * 0.75f) } }
private fun newArch(r: Rect) = Path().apply { val x = r.center.x; val w = r.width; val h = r.height; moveTo(r.left, r.bottom); lineTo(r.left, r.top + h * 0.34f); cubicTo(r.left, r.top + h * 0.17f, x - w * 0.24f, r.top + h * 0.13f, x, r.top); cubicTo(x + w * 0.24f, r.top + h * 0.13f, r.right, r.top + h * 0.17f, r.right, r.top + h * 0.34f); lineTo(r.right, r.bottom); close() }
/** One window: a marble arch, what is behind it, and two shutters. [open] 0 is shut. [lit]: 1 the light comes in, 0 dusk. */
internal fun DrawScope.windowed(r: Rect, open: Float, lit: Float, picked: Boolean = false, within: DrawScope.(Rect) -> Unit) { val d = density
    if (picked) drawPath(arch(Rect(r.left - 3 * d, r.top - 4 * d, r.right + 3 * d, r.bottom + 3 * d)), Hue.go)
    drawPath(arch(Rect(r.left + 2 * d, r.top + 3 * d, r.right + 2 * d, r.bottom + 3 * d)), Color.Black.copy(alpha = 0.18f)); drawPath(arch(r), Hue.marble); drawPath(arch(r), Hue.marbleShade, style = Stroke(1 * d))
    val i = Rect(r.left + 6 * d, r.top + 9 * d, r.right - 6 * d, r.bottom - 6 * d); val hole = arch(i)
    clipPath(hole) { if (open > 0.01f) { drawRect(light(i, lit), i.topLeft, i.size); within(i) }
        if (open < 0.995f) { val w = i.width / 2 * (1 - 0.90f * open); for (left in listOf(true, false)) { val x = if (left) i.left else i.right - w; val far = lerp(Hue.shutter, Hue.shutterDark, open * 0.8f)
            drawRect(far, Offset(x, i.top), Size(w, i.height)); val n = 9; for (k in 0 until n) { val y = i.top + i.height * (0.10f + 0.86f * k / n); drawLine(Hue.shutterDark.copy(alpha = 0.65f), Offset(x + w * 0.16f, y), Offset(x + w * 0.84f, y), 2.2f * d) }
            drawRect(Hue.shutterDark, Offset(x, i.top), Size(w, i.height), style = Stroke(1.4f * d)); drawCircle(Hue.brass, 2.2f * d, Offset(if (left) x + w - 5 * d else x + 5 * d, i.center.y + 6 * d)) } } }
    drawPath(hole, Hue.marbleShade, style = Stroke(1.6f * d)) }
/** Rectangles for [n] windows side by side. */
internal fun arches(size: Size, n: Int, dp: Float, wide: Float = 108f): List<Rect> { val g = 7 * dp; val w = min(wide * dp, (size.width - 20 * dp - g * (n - 1)) / n); val all = w * n + g * (n - 1); val h = min(size.height - 8 * dp, w * 1.28f); val x = (size.width - all) / 2; val y = (size.height - h) / 2; return List(n) { Rect(Offset(x + it * (w + g), y), Size(w, h)) } }

/** One tile of cut stone: a three-sided frame with a smaller opening in it. */
private fun DrawScope.tile(a: Offset, b: Offset, c: Offset, stone: Color, light: Color) { val m = (a + b + c) / 3f; fun p(k: Float, color: Color) = shape(color) { val u = m + (a - m) * k; val v = m + (b - m) * k; val w = m + (c - m) * k; moveTo(u.x, u.y); lineTo(v.x, v.y); lineTo(w.x, w.y); close() }
    p(0.97f, stone); p(0.60f, light); p(0.26f, stone) }
/**
 * Six copies of the triangle A, B, C, each turned on until its first side lies on the last side of the one before. Three equal gaps close up into a star.
 * Anything else shows what it is: steps in the rim, and a crack or an overlap at the end. [turn] lets them unfold one after another.
 */
internal fun DrawScope.star(a: Offset, b: Offset, c: Offset, grown: Float, stone: Color = Hue.marble, light: Color = Hue.glowPale, bad: Color = Hue.miss) { val v = b - a; val w = c - a; val th = kotlin.math.atan2(v.x * w.y - v.y * w.x, v.x * w.x + v.y * w.y); fun turn(o: Offset, r: Float) = Offset(o.x * cos(r) - o.y * sin(r), o.x * sin(r) + o.y * cos(r))
    val n = 6; for (k in 0 until n) { val t = (grown * n - k).coerceIn(0f, 1f); if (t <= 0f) break; val r = th * (k - 1 + t).coerceAtLeast(0f); tile(a, a + turn(v, r), a + turn(w, r), stone, light) }
    if (grown >= 1f) { val gap = 2 * PI.toFloat() - n * abs(th); if (abs(gap) > 0.02f) { val e = turn(w, th * (n - 1)); drawLine(bad, a, a + e, 2.4f * density, StrokeCap.Round); drawLine(bad, a, a + v, 2.4f * density, StrokeCap.Round) } } }

/** The paper folded along the line ab: the side where [from] lies comes over, [t] from 0 (flat) to 1 (lying on the other side). */
internal fun DrawScope.folded(plot: Plot, r: Rect, a: P, b: P, from: P, t: Float, on: DrawScope.(turn: (P) -> P) -> Unit) { val box = listOf(plot.back(r.topLeft), plot.back(r.bottomLeft), plot.back(r.bottomRight), plot.back(r.topRight)); val (l, q) = org.navgurukul.geometry.core.geo.cut(box, a, b); val mine = if (((b - a) cross (from - a)) > 0) l else q
    val k = cos(t * PI); val turn = { p: P -> val f = foot(p, a, b); f + (p - f) * k }; if (mine.size < 3) return
    fun poly(ps: List<P>) = Path().apply { ps.forEachIndexed { i, p -> val o = plot.at(p); if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }; close() }
    val hole = poly(mine); if (t > 0.001f) drawPath(hole, Color(0xFF55222A)); val flap = poly(mine.map(turn)); val over = k < 0
    if (t > 0.001f) drawPath(flap, lerp(if (over) Hue.paperBack.copy(alpha = 0.84f) else Hue.paper, Color(0xFF9C8A6A), (0.45f * sin(t * PI).toFloat()))) ; if (t > 0.001f) drawPath(flap, Hue.paperEdge, style = Stroke(1.4f * density, join = StrokeJoin.Round))
    on(turn) }

/** Ticks across a side, for "as long as". */
internal fun DrawScope.equalTick(plot: Plot, a: P, b: P, n: Int, color: Color) { val s = plot.at(a); val e = plot.at(b); val v = e - s; val l = v.getDistance(); if (l < 8f) return; val u = v / l; val m = (s + e) / 2f; val h = Offset(-u.y, u.x) * (6 * density); for (i in 0 until n) { val c = m + u * ((i - (n - 1) / 2f) * 5.5f * density); drawLine(Hue.paper, c - h * 1.25f, c + h * 1.25f, 5 * density); drawLine(color, c - h, c + h, 2.5f * density, StrokeCap.Round) } }
/** Direction from one place to another that a swing goes, by the shorter way round. */
internal fun sweepOf(c: P, from: P, to: P): Pair<Double, Double> { val a = (from - c).dir; return a to short((to - c).dir - a) }
