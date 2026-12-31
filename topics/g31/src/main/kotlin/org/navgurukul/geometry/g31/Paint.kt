package org.navgurukul.geometry.g31

import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Things and people, drawn small. Outlines are made once, in dp, and set down by moving, turning and scaling the page.

/** Whose it is: orange stripes, blue dots, pink waves. The pattern always goes with the colour. */
internal val COATS = listOf(Color(0xFFFF9330), Color(0xFF58B4FF), Color(0xFFFF7FB0))
internal val DEEP = listOf(Color(0xFFB4500A), Color(0xFF0F5E9E), Color(0xFFB01F62))
internal const val ASHA = 0; internal const val DEV = 1; internal const val MEENA = 2

private fun path(make: Path.() -> Unit) = Path().apply(make)
private val SHIRT = path { addOval(Rect(-13f, -7.5f, 13f, 7.5f)) }
private val BADGE = path { addOval(Rect(-10f, -10f, 10f, 10f)) }
private val STAR = path { for (i in 0 until 10) { val r = if (i % 2 == 0) 10f else 4.4f; val a = (-90 + i * 36) * PI / 180; val x = (cos(a) * r).toFloat(); val y = (sin(a) * r).toFloat(); if (i == 0) moveTo(x, y) else lineTo(x, y) }; close() }
private val CROWN = List(3) { k -> path { val n = 9 + k; for (i in 0 until n) { val a = i * 2 * PI / n + k; val r = 11.5f + (i * 7 + k * 5) % 4 * 0.8f; val x = (cos(a) * r).toFloat(); val y = (sin(a) * r).toFloat(); if (i == 0) moveTo(x, y); val b = (i + 1) * 2 * PI / n + k; val q = 11.5f + ((i + 1) % n * 7 + k * 5) % 4 * 0.8f; val m = (a + b) / 2; quadraticTo((cos(m) * 17f).toFloat(), (sin(m) * 17f).toFloat(), (cos(b) * q).toFloat(), (sin(b) * q).toFloat()) }; close() } }
private val EAR = path { moveTo(0f, 0f); lineTo(3f, -7f); lineTo(6.5f, -1f); close() }
private val TAIL = path { moveTo(9f, 6f); cubicTo(19f, 6f, 18f, -6f, 13f, -5f) }
private val WAVE = path { moveTo(-14f, 0f); for (i in 0 until 5) { val x = -14f + i * 6f; quadraticTo(x + 1.5f, -3.4f, x + 3f, 0f); quadraticTo(x + 4.5f, 3.4f, x + 6f, 0f) } }

/** Draws with 1 unit = 1 dp, the origin at [at], turned [deg] clockwise as you see it. */
internal inline fun DrawScope.set(at: Offset, deg: Float = 0f, big: Float = 1f, draw: DrawScope.() -> Unit) { val k = density * big; withTransform({ translate(at.x, at.y); rotate(deg, Offset.Zero); scale(k, k, Offset.Zero) }, draw) }

private fun DrawScope.cloth(kind: Int, shape: Path) { val base = COATS[kind]; drawPath(shape, base); clipPath(shape) { when (kind) {
    ASHA -> for (i in -4..4) drawLine(DEEP[0], Offset(i * 4.6f - 5f, 11f), Offset(i * 4.6f + 5f, -11f), 1.9f)
    DEV -> for (i in -3..3) for (j in -2..2) drawCircle(DEEP[1], 1.35f, Offset(i * 4.6f + (j and 1) * 2.3f, j * 4f))
    else -> for (j in -2..2) set1(0f, j * 4.6f) { drawPath(WAVE, DEEP[2], style = Stroke(1.6f)) } } } }
private inline fun DrawScope.set1(x: Float, y: Float, draw: DrawScope.() -> Unit) = withTransform({ translate(x, y) }, draw)
/** The small sign beside a number: whose it is. */
internal fun DrawScope.swatch(kind: Int) = withTransform({ translate(size.width / 2, size.height / 2); scale(size.width / 20f, size.height / 20f, Offset.Zero) }) { cloth(kind, BADGE) }
internal fun DrawScope.badge(at: Offset, kind: Int, big: Float = 1f) { set(at, big = big) { drawCircle(Color.White, 12f, Offset.Zero); cloth(kind, BADGE) } }

/** Somebody seen from above, looking [deg] (0 is up the screen, clockwise). [stride] swings the feet and arms; [reach] stretches the arms out. */
internal fun DrawScope.runner(at: Offset, kind: Int, deg: Float, stride: Float = 0f, reach: Float = 0f, big: Float = 1f) {
    // The sun is low: every shadow is long and falls the same way.
    set(at, big = big) { drawLine(Color(0x47000000), Offset(2f, 2f), Offset(21f, 24f), 13f, StrokeCap.Round) }
    set(at, deg, big) { val s = sin(stride) * 6f; val skin = if (kind == DEV) Color(0xFF8A5637) else Color(0xFFA86B45)
        drawLine(Color(0xFF23314A), Offset(-4.5f, 1f), Offset(-4.5f, -5f - s), 5f, StrokeCap.Round); drawLine(Color(0xFF23314A), Offset(4.5f, 1f), Offset(4.5f, -5f + s), 5f, StrokeCap.Round)
        val y = -3f - 11f * reach; drawLine(skin, Offset(-11f, 0f), Offset(-11f + 6f * reach, y + s * 0.8f * (1 - reach)), 4.4f, StrokeCap.Round); drawLine(skin, Offset(11f, 0f), Offset(11f - 6f * reach, y - s * 0.8f * (1 - reach)), 4.4f, StrokeCap.Round)
        cloth(kind, SHIRT); drawOval(Color(0xFFFFFFFF).copy(alpha = 0.5f), Offset(-13f, -7.5f), Size(26f, 15f), style = Stroke(0.9f))
        // A cap, with its peak to the front.
        drawCircle(Color(0xFF221722), 6.6f, Offset(0f, 0.8f)); drawArc(DEEP[kind], 180f, 180f, true, Offset(-6.4f, -9.6f), Size(12.8f, 12.4f)); drawCircle(COATS[kind], 5.2f, Offset(0f, -0.4f)); drawCircle(DEEP[kind], 1.2f, Offset(0f, -0.4f)) } }

/** A white ball, [high] dp up in the air: the higher, the further from its shadow and the bigger. */
internal fun DrawScope.ball(at: Offset, high: Float = 0f, held: Float = 0f) { if (held > 0f) set(at) { drawCircle(Color.White.copy(alpha = 0.20f), 14f + 10f * held, Offset.Zero) }
    set(at) { drawOval(Color(0x66000000), Offset(-5f + high * 0.5f, -3.4f + high * 0.6f), Size(11f, 8f)) }
    set(at - Offset(0f, high * density), -28f, 1f + high / 60f) { drawCircle(Color(0xFFFFFDF5), 7f, Offset.Zero); drawCircle(Color(0xFFD8CDBB), 7f, Offset.Zero, style = Stroke(1f)); drawLine(Color(0xFFC1272D), Offset(-6.6f, 0f), Offset(6.6f, 0f), 1.7f); for (i in -2..2) drawLine(Color(0xFFC1272D), Offset(i * 2.4f, -2.2f), Offset(i * 2.4f, 2.2f), 0.7f) } }
internal fun DrawScope.star(at: Offset, big: Float = 1f, turn: Float = 0f) { if (big > 0.01f) set(at, turn, big) { drawPath(STAR, Color(0xFF6B4300), style = Stroke(3.4f, join = StrokeJoin.Round)); drawPath(STAR, Color(0xFFFFD34D)) } }

/** What stands for a place in the learner's own world: people run, the rest stand still under their pattern. */
internal fun DrawScope.stand(duo: Duo, at: Offset, kind: Int, deg: Float = 0f, stride: Float = 0f, reach: Float = 0f) { when (duo) {
    Duo.FIELD -> runner(at, kind, deg, stride, reach, 1.28f)
    Duo.TAXI -> { set(at) { drawLine(Color(0x47000000), Offset(3f, 3f), Offset(12f, 14f), 18f, StrokeCap.Round) }; set(at, 24f) { drawRoundRect(Color(0xFF1C1C22), Offset(-9.5f, -17f), Size(19f, 34f), R6); drawRoundRect(Color(0xFFFFD23C), Offset(-8.5f, -16f), Size(17f, 32f), R6); drawRoundRect(Color(0xFF2B3A4A), Offset(-7f, -9.5f), Size(14f, 6f), R2); drawRoundRect(Color(0xFF2B3A4A), Offset(-7f, 9f), Size(14f, 4f), R2) }; set(at, big = 0.78f) { cloth(kind, BADGE); drawCircle(Color.White, 10f, Offset.Zero, style = Stroke(1.4f)) } }
    Duo.STALL -> { set(at) { drawLine(Color(0x47000000), Offset(3f, 3f), Offset(12f, 14f), 20f, StrokeCap.Round); drawRoundRect(Color(0xFFFFFFFF), Offset(-15f, -15f), Size(30f, 30f), R6) }; set(at, big = 1.3f) { cloth(kind, BADGE) } }
    Duo.TOWER -> { set(at) { for (i in 1..2) drawCircle(COATS[kind].copy(alpha = 0.5f), 11f + 5f * i, Offset.Zero, style = Stroke(1.5f)); for (i in 0..2) { val a = i * 2 * PI / 3 + 0.5; drawLine(Color(0xFFE6E8EE), Offset.Zero, Offset((cos(a) * 15).toFloat(), (sin(a) * 15).toFloat()), 3f, StrokeCap.Round) } }; set(at, big = 0.95f) { cloth(kind, BADGE); drawCircle(Color.White, 10f, Offset.Zero, style = Stroke(1.4f)) } }
    Duo.PUMP -> { set(at) { drawLine(Color(0x47000000), Offset(3f, 3f), Offset(12f, 14f), 18f, StrokeCap.Round); drawCircle(Color(0xFFB9B3A8), 15f, Offset.Zero); drawLine(Color(0xFF4A5560), Offset(0f, 0f), Offset(15f, -15f), 4f, StrokeCap.Round) }; set(at) { cloth(kind, BADGE); drawCircle(Color(0xFF4A5560), 10f, Offset.Zero, style = Stroke(2f)) } } } }
private val R6 = androidx.compose.ui.geometry.CornerRadius(6f, 6f); private val R2 = androidx.compose.ui.geometry.CornerRadius(2f, 2f)
/** A pin on the figure that no letter may sit on. */
internal fun DrawScope.pinned(plot: org.navgurukul.geometry.kit.geo.Plot, p: org.navgurukul.geometry.core.geo.P, color: Color = Color(0xFFE23D4B), held: Float = 0f) { val c = plot.at(p); pin(c, color, held); plot.ink.dot(c, 9.dp.toPx()); plot.ink.dot(c - Offset(0f, 18.dp.toPx()), 12.dp.toPx()) }
/** "You": a pin that stands on its place. */
internal fun DrawScope.pin(at: Offset, color: Color = Color(0xFFE23D4B), held: Float = 0f, lift: Float = 0f) { set(at) { drawOval(Color(0x55000000), Offset(-6f, -3f), Size(13f, 7f)); if (held > 0f) drawCircle(color.copy(alpha = 0.18f), 16f + 8f * held, Offset.Zero) }
    set(at - Offset(0f, lift * density)) { drawPath(PIN, color); drawPath(PIN, Color.White, style = Stroke(1.5f)); drawCircle(Color.White, 3.8f, Offset(0f, -18f)) } }
private val PIN = path { moveTo(0f, 0f); cubicTo(-3f, -8f, -9.5f, -11f, -9.5f, -18f); cubicTo(-9.5f, -30.5f, 9.5f, -30.5f, 9.5f, -18f); cubicTo(9.5f, -11f, 3f, -8f, 0f, 0f); close() }
internal fun DrawScope.flag(at: Offset, color: Color, held: Float = 0f) { set(at) { drawOval(Color(0x44000000), Offset(-4f, -2f), Size(13f, 6f)); if (held > 0f) drawCircle(color.copy(alpha = 0.2f), 16f + 8f * held, Offset.Zero); drawLine(Color(0xFF3B2A1B), Offset(0f, 0f), Offset(0f, -30f), 2.4f, StrokeCap.Round); drawPath(FLAG, color) } }
private val FLAG = path { moveTo(1f, -30f); quadraticTo(9f, -34f, 20f, -28f); quadraticTo(13f, -24f, 19f, -17f); quadraticTo(9f, -21f, 1f, -16f); close() }

/** A kitten seen from the side, sitting. [wet] makes it unhappy, [hop] lifts it. */
internal fun DrawScope.kitten(at: Offset, wet: Boolean = false, hop: Float = 0f, held: Float = 0f, time: Float = 0f) { set(at) { drawOval(Color(0x40000000), Offset(-12f, 4f), Size(26f, 8f)); if (held > 0f) drawCircle(Color.White.copy(alpha = 0.28f), 22f + 6f * held, Offset(0f, -4f)) }
    set(at - Offset(0f, hop * density)) { val fur = Color(0xFFF08A3C); val dark = Color(0xFFB9551A)
        withTransform({ rotate(sin(time * 2.2f) * 7f, Offset(9f, 6f)) }) { drawPath(TAIL, fur, style = Stroke(4.6f, cap = StrokeCap.Round)) }
        drawOval(fur, Offset(-9f, -8f), Size(20f, 17f)); for (i in 0..2) drawLine(dark, Offset(2f + i * 3.4f, -7f + i), Offset(1f + i * 3.4f, -2f + i), 1.6f, StrokeCap.Round); drawOval(Color(0xFFFFF1E0), Offset(-7.5f, -1f), Size(8f, 9f))
        withTransform({ translate(-12.5f, -13f) }) { drawPath(EAR, fur) }; withTransform({ translate(-3.5f, -13f) }) { drawPath(EAR, fur) }
        drawCircle(fur, 8.4f, Offset(-4.5f, -9f)); drawLine(dark, Offset(-4.5f, -17f), Offset(-4.5f, -14f), 1.5f, StrokeCap.Round); val ink = Color(0xFF2A1A12)
        if (wet) { drawLine(ink, Offset(-9f, -10.5f), Offset(-6.5f, -9f), 1.4f, StrokeCap.Round); drawLine(ink, Offset(0f, -10.5f), Offset(-2.5f, -9f), 1.4f, StrokeCap.Round) } else { drawCircle(ink, 1.5f, Offset(-7.6f, -9.6f)); drawCircle(ink, 1.5f, Offset(-1.6f, -9.6f)) }
        drawCircle(Color(0xFFE0567A), 1.2f, Offset(-4.6f, -6.6f)); drawLine(ink.copy(alpha = 0.5f), Offset(-13f, -7f), Offset(-9f, -6.6f), 0.7f); drawLine(ink.copy(alpha = 0.5f), Offset(4f, -7f), Offset(0f, -6.6f), 0.7f) } }

/** A tree from above. [n] picks one of three crowns. */
internal fun DrawScope.tree(at: Offset, n: Int, lit: Float = 0f, big: Float = 1f) { set(at, big = big) { drawCircle(Color(0x33000000), 13f, Offset(5f, 6f)) }; if (lit > 0f) set(at, big = big) { drawCircle(Color(0xFFD42A35).copy(alpha = 0.9f * lit), 18f, Offset.Zero, style = Stroke(2.6f)) }
    set(at, n * 47f, big) { drawPath(CROWN[n % 3], Color(0xFF2F6B2C)); withTransform({ translate(-1.6f, -2.2f); scale(0.72f, 0.72f, Offset.Zero) }) { drawPath(CROWN[(n + 1) % 3], Color(0xFF4C9240)) }; withTransform({ translate(-3f, -4f); scale(0.36f, 0.36f, Offset.Zero) }) { drawPath(CROWN[(n + 2) % 3], Color(0xFF7DBB56)) } } }

/** A round tent from above, [r] pixels wide on each side of its pole. */
internal fun DrawScope.tent(c: Offset, r: Float, alpha: Float = 1f, turn: Float = 0f) { if (r < 1f) return; drawCircle(Color(0x30000000), r, c + Offset(5 * density, 7 * density)); val n = 16; val box = Size(2 * r, 2 * r); val o = c - Offset(r, r)
    for (i in 0 until n) drawArc((if (i % 2 == 0) Color(0xFFD9303B) else Color(0xFFFFF6E4)).copy(alpha = alpha), turn + i * 360f / n, 360f / n + 0.4f, true, o, box)
    drawCircle(Color(0x26000000), r * 0.5f, c, style = Stroke(r * 0.02f + 1f)); drawCircle(Color(0xFF8E1620).copy(alpha = alpha), r, c, style = Stroke(2 * density)); drawCircle(Color(0xFFFFC93C).copy(alpha = alpha), 5 * density, c); drawCircle(Color(0xFF6B3A00).copy(alpha = alpha), 5 * density, c, style = Stroke(1.4f * density)) }

/** A drum from above. [hit] is 1 when it has just been struck. */
internal fun DrawScope.drum(at: Offset, kind: Int, hit: Float) { set(at) { drawCircle(COATS[kind].copy(alpha = 0.10f + 0.25f * hit), 30f + 8f * hit, Offset.Zero); drawCircle(Color(0xFF3A1D16), 23f, Offset.Zero); for (i in 0 until 12) { val a = i * PI / 6; drawLine(Color(0xFFE9C79B), Offset((cos(a) * 18).toFloat(), (sin(a) * 18).toFloat()), Offset((cos(a + 0.26) * 23).toFloat(), (sin(a + 0.26) * 23).toFloat()), 1.6f) }
    val k = 1f - 0.08f * hit; drawCircle(lerp(Color(0xFFF3DDBE), Color.White, hit), 17.5f * k, Offset.Zero) }; set(at, big = 0.62f + 0.06f * hit) { cloth(kind, BADGE) } }
/** A small lamp on the ground, with its pool of light. */
internal fun DrawScope.lamp(at: Offset, on: Float, big: Float = 1f) { if (on > 0f) { set(at, big = big) { for (i in 3 downTo 1) drawCircle(Color(0xFFFFB454).copy(alpha = 0.13f * on), 9f * i, Offset.Zero) } }; set(at, big = big) { drawCircle(Color(0xFF6A4A22), 6.5f, Offset.Zero); drawCircle(lerp(Color(0xFF3B2A4A), Color(0xFFFFE3A0), on), 4.6f, Offset.Zero) } }
/** You, listening: one ear to each side. */
internal fun DrawScope.listener(at: Offset, left: Float, right: Float, deg: Float, held: Float) { set(at, deg) { drawCircle(Color(0xFFF3ECFF).copy(alpha = 0.10f + 0.10f * held), 21f + 5f * held, Offset.Zero); drawArc(COATS[ASHA].copy(alpha = left), 110f, 140f, false, Offset(-21f, -21f), Size(42f, 42f), style = Stroke(6f, cap = StrokeCap.Round)); drawArc(COATS[DEV].copy(alpha = right), -70f, 140f, false, Offset(-21f, -21f), Size(42f, 42f), style = Stroke(6f, cap = StrokeCap.Round))
    drawCircle(Color(0xFFF3ECFF), 13f, Offset.Zero, style = Stroke(1.6f)); drawCircle(Color(0xFFE6B083), 4.6f, Offset(-10.5f, 0f)); drawCircle(Color(0xFFE6B083), 4.6f, Offset(10.5f, 0f)); drawCircle(Color(0xFFB9A2E8), 10f, Offset.Zero); drawCircle(Color(0xFFE3D8FF), 4.6f, Offset(-2f, -2.6f)) } }

/** A few huts, seen a little from the front, that make a village. */
internal fun DrawScope.village(at: Offset, kind: Int) { set(at) { drawOval(Color(0x33000000), Offset(-17f, 2f), Size(38f, 12f)); for ((x, y, s) in HUTS) withTransform({ translate(x, y); scale(s, s, Offset.Zero) }) { drawRect(Color(0xFFFFF3DA), Offset(-6f, -7f), Size(12f, 9f)); drawRect(Color(0xFF6B4A2A), Offset(-1.6f, -4f), Size(3.2f, 6f)); drawPath(ROOF, COATS[kind]); drawPath(ROOF, DEEP[kind], style = Stroke(1.3f, join = StrokeJoin.Round)) } } }
private val HUTS = listOf(Triple(-10f, 1f, 0.9f), Triple(10f, 0f, 0.95f), Triple(0f, 7f, 1.15f)); private val ROOF = path { moveTo(-9f, -6f); lineTo(0f, -14f); lineTo(9f, -6f); close() }

// ---------------------------------------------------------------- the grass

/**
 * A field of blades. Each one, once rubbed, takes the pattern of whoever is nearest to it: nothing knows where a border should be, so when one shows, it is because
 * of thousands of small answers to "who is nearer?". Kept in plain arrays and drawn in four strokes, for a small phone.
 */
internal class Blades(val span: Span, /** With less movement, blades are full grown at once. */ private val quick: Boolean = false, val step: Double = 1.7) {
    private val nx = (span.w / step).toInt() + 2; private val ny = (span.h / step).toInt() + 2; val n = nx * ny
    val x = FloatArray(n) { (span.lo.x + (it % nx) * step).toFloat() }; val y = FloatArray(n) { (span.lo.y + (it / nx) * step).toFloat() }
    /** 0 not rubbed; from there it grows to 1. */ val lit = FloatArray(n); private val leaf = FloatArray(4 * n); private val pens = Array(3) { FloatArray(4 * n) }; private val used = IntArray(3); private var growing = false
    /** Rubs every blade within [r] of [p]. Gives back how many were new. */
    fun rub(p: P, r: Double): Int { var new = 0; val at = if (quick) 1f else 0.02f; val i0 = ((p.x - r - span.lo.x) / step).toInt().coerceIn(0, nx - 1); val i1 = ((p.x + r - span.lo.x) / step).toInt().coerceIn(0, nx - 1); val j0 = ((p.y - r - span.lo.y) / step).toInt().coerceIn(0, ny - 1); val j1 = ((p.y + r - span.lo.y) / step).toInt().coerceIn(0, ny - 1)
        for (j in j0..j1) for (i in i0..i1) { val k = j * nx + i; if (lit[k] > 0f) continue; val dx = x[k] - p.x; val dy = y[k] - p.y; if (dx * dx + dy * dy <= r * r) { lit[k] = at; new++; growing = true } }; return new }
    fun all() { for (k in 0 until n) if (lit[k] <= 0f) lit[k] = if (quick) 1f else 0.02f; growing = !quick }
    fun none() = lit.fill(0f)
    fun grow(dt: Float): Boolean { if (!growing) return false; growing = false; for (k in 0 until n) if (lit[k] > 0f && lit[k] < 1f) { lit[k] = minOf(1f, lit[k] + dt * 5f); growing = true }; return true }
    fun rubbed(p: P): Boolean { val i = Math.round((p.x - span.lo.x) / step).toInt(); val j = Math.round((p.y - span.lo.y) / step).toInt(); return i in 0 until nx && j in 0 until ny && lit[j * nx + i] > 0f }
    /** How much of the fair line between [a] and [d], from [from] to [to] along it, has been rubbed. */
    fun along(a: P, d: P, from: Double, to: Double): Double { val (m, q) = fairLine(a, d); val u = (q - m).unit; var hit = 0; val k = 24; for (i in 0..k) if (rubbed(m + u * (from + (to - from) * i / k))) hit++; return hit / (k + 1.0) }

    private val pen = Paint().apply { isAntiAlias = true; strokeCap = Paint.Cap.ROUND }; private val inks = COATS.map { it.toArgb() }
    fun draw(scope: DrawScope, plot: Plot, near: List<P>, plain: Color) = with(scope) { val s = plot.scale; val o = plot.at(P.O); val px = FloatArray(3); val py = FloatArray(3); val m = minOf(near.size, 3); for (i in 0 until m) { px[i] = near[i].x.toFloat(); py[i] = near[i].y.toFloat() }; used.fill(0); var plains = 0; val h = (step * s * 0.42).toFloat()
        for (k in 0 until n) { val bx = x[k]; val by = y[k]; val cx = o.x + bx * s; val cy = o.y - by * s; val g = lit[k]
            if (g <= 0f || m == 0) { leaf[plains++] = cx; leaf[plains++] = cy + h * 0.5f; leaf[plains++] = cx + h * 0.35f; leaf[plains++] = cy - h * 0.6f; continue }
            var who = 0; var least = Float.MAX_VALUE; for (i in 0 until m) { val dx = px[i] - bx; val dy = py[i] - by; val d = dx * dx + dy * dy; if (d < least) { least = d; who = i } }
            val a = pens[who]; var u = used[who]; val w = h * g
            when (who) { ASHA -> { a[u++] = cx - w; a[u++] = cy + w; a[u++] = cx + w; a[u++] = cy - w }; DEV -> { a[u++] = cx; a[u++] = cy; a[u++] = cx + 0.1f; a[u++] = cy }; else -> { val up = if ((k % nx) and 1 == 0) w * 0.7f else -w * 0.7f; a[u++] = cx - w * 1.05f; a[u++] = cy + up; a[u++] = cx + w * 1.05f; a[u++] = cy - up } }; used[who] = u }
        drawIntoCanvas { c -> val n0 = c.nativeCanvas; pen.color = plain.toArgb(); pen.strokeWidth = 1.5f * density; n0.drawLines(leaf, 0, plains, pen)
            for (i in 0..2) if (used[i] > 0) { pen.color = inks[i]; pen.strokeWidth = when (i) { ASHA -> 2.9f; DEV -> 4.3f; else -> 2.5f } * density; n0.drawLines(pens[i], 0, used[i], pen) } } } }

/** Which way to look, clockwise from up the screen, to face [to] from [from]. */
internal fun facing(from: P, to: P) = (90 - (to - from).dir).toFloat()
internal val CREAM = Color(0xFFFFF6E0); internal val GOLD = Color(0xFFFFD166)
