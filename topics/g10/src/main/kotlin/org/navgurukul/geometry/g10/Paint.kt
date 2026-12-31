package org.navgurukul.geometry.g10

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.geo
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// The place: a town fair at dawn, before the crowd. Jute ropes, a red sign bar, brass, striped canvas. Everything is drawn by code.

internal object Hue {
    val ink = Color(0xFF2E2145); val soft = Color(0xFF6A5C7E); val rope = Color(0xFFB9813C); val ropeDark = Color(0xFF7A4F1F); val ropeLight = Color(0xFFEBC588)
    val bar = Color(0xFFD5442C); val barDark = Color(0xFF8F2417); val cream = Color(0xFFFFF6E3); val brass = Color(0xFFE9B23F); val brassDark = Color(0xFF99650F)
    /** The two ends of the bar, and what they wear once they match. */
    val left = Color(0xFF0B7285); val right = Color(0xFFB4530A); val same = Color(0xFF8A2BE2); val odd = Color(0xFF6A5C7E); val mark = Color(0xFFE0115F)
    /** The three strings of the fan. */
    val mid = Color(0xFF2E2145); val square = Color(0xFF0B7285); val half = Color(0xFFC2185B)
    val peach = Color(0xFFFCE9DA); val glow = Color(0xFFB0264B); val bad = Color(0xFFC62828)
    val DAWN = Brush.verticalGradient(0f to Color(0xFFC6DCF1), 0.42f to Color(0xFFF7E9EA), 0.8f to Color(0xFFFFD9B4), 1f to Color(0xFFFFC491))
    val DUSK = Brush.verticalGradient(0f to Color(0xFF16243F), 0.55f to Color(0xFF1F3A4F), 1f to Color(0xFF35505A))
    val STALL = Brush.verticalGradient(listOf(Color(0xFFFFF3DF), Color(0xFFF7DDC0)))
    val FIELD = Brush.verticalGradient(0f to Color(0xFFD5ECF5), 0.55f to Color(0xFFF2F5DC), 1f to Color(0xFFC9DFA0))
    val HARBOUR = Brush.verticalGradient(listOf(Color(0xFFE2F1F6), Color(0xFFFFF4E6)))
}

/** A direction in degrees, anticlockwise, as a step on the screen. */
internal fun ray(deg: Double) = Offset(cos(deg * PI / 180).toFloat(), -sin(deg * PI / 180).toFloat())
internal fun mix(a: Offset, b: Offset, t: Float) = a + (b - a) * t
internal fun mix(a: P, b: P, t: Double) = a + (b - a) * t
internal fun Offset.unit(): Offset { val l = getDistance(); return if (l < 1e-4f) Offset.Zero else this / l }
internal fun ease(t: Float): Float { val x = t.coerceIn(0f, 1f); return x * x * (3 - 2 * x) }
/** The part of [t] between [from] and [to], eased. */
internal fun part(t: Float, from: Float, to: Float) = ease((t - from) / (to - from))
/** Paths to draw with and forget. They go round, so that a scene in motion makes no new ones; never keep one. */
private object Pens { private val all = Array(64) { Path() }; private var next = 0; fun path(): Path { val p = all[next]; next = (next + 1) % all.size; p.rewind(); return p } }
/** A dashed line of [on] and [off] pixels, made once for each pattern and not on every frame. */
internal fun dash(on: Float, off: Float): PathEffect { for (i in DASHES.indices) if (DASHES[i].on == on && DASHES[i].off == off) return DASHES[i].effect; if (DASHES.size > 40) DASHES.clear(); return PathEffect.dashPathEffect(floatArrayOf(on, off)).also { DASHES += Dash(on, off, it) } }
private class Dash(val on: Float, val off: Float, val effect: PathEffect)
private val DASHES = ArrayList<Dash>()
internal fun pathOf(o: List<Offset>, closed: Boolean = true) = Pens.path().apply { o.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }; if (closed) close() }

/** The sky over the fair with its tents, drawn once: it never moves. */
@Composable internal fun Dawn(tents: Boolean = true) = Canvas(Modifier.fillMaxSize().graphicsLayer {}) { val u = density; drawRect(Hue.DAWN)
    val sun = Offset(size.width * 0.78f, size.height * 0.80f); drawCircle(Brush.radialGradient(listOf(Color(0xCCFFF6D8), Color(0x66FFE3A8), Color(0x00FFE3A8)), sun, 150 * u), 150 * u, sun)
    if (!tents) return@Canvas
    val g = size.height; val far = Color(0xFFE3A99A); drawPath(Path().apply { moveTo(0f, g - 64 * u); cubicTo(size.width * 0.3f, g - 96 * u, size.width * 0.6f, g - 44 * u, size.width, g - 82 * u); lineTo(size.width, g); lineTo(0f, g); close() }, far.copy(alpha = 0.42f))
    tent(Offset(size.width * 0.13f, g), 128 * u, 104 * u, Color(0xFFCE6F62), u); tent(Offset(size.width * 0.93f, g), 150 * u, 122 * u, Color(0xFF7D8FB8), u); tent(Offset(size.width * 0.5f, g), 92 * u, 68 * u, Color(0xFFD9A25B), u) }
private fun DrawScope.tent(foot: Offset, w: Float, h: Float, color: Color, u: Float) { val top = foot - Offset(0f, h); val l = foot + Offset(-w / 2, -h * 0.42f); val r = foot + Offset(w / 2, -h * 0.42f); val pale = lerp(color, Color(0xFFFFEBD6), 0.62f); val c = lerp(color, Color(0xFFFFD9B4), 0.30f)
    drawRect(lerp(c, pale, 0.35f), Offset(l.x + w * 0.06f, l.y), Size(w * 0.88f, h * 0.42f))
    for (i in 0 until 6) drawPath(pathOf(listOf(top, l + Offset(w * i / 6, 0f), l + Offset(w * (i + 1) / 6, 0f))), if (i % 2 == 0) c else pale)
    for (i in 0 until 6) drawArc(if (i % 2 == 0) c else pale, 0f, 180f, true, l + Offset(w * i / 6, -w / 24), Size(w / 6, w / 9)); drawLine(c, top, top - Offset(0f, 13 * u), 1.6f * u); drawPath(pathOf(listOf(top - Offset(0f, 13 * u), top - Offset(-11 * u, 10 * u), top - Offset(0f, 6 * u))), color); if (r.x < 0) return }

/** A wooden frame, two posts and a beam, with a brass hook whose clip is at [at]. Words keep off it when [ink] is given. */
internal fun DrawScope.beam(at: Offset, u: Float, ink: Plot? = null, posts: Boolean = true) { val y = at.y - 30 * u; val h = 15 * u; ink?.ink?.line(Offset(0f, y + h / 2), Offset(size.width, y + h / 2), h / 2 + 2 * u)
    if (posts) for (x in listOf(1.5f * u, size.width - 11.5f * u)) { drawRect(Color.Black.copy(alpha = 0.08f), Offset(x + 3 * u, y), Size(10 * u, size.height - y + 400 * u)); drawRect(Color(0xFF8A5A3A), Offset(x, y), Size(10 * u, size.height - y + 400 * u)); drawRect(Color(0xFFB07B52), Offset(x, y), Size(2.6f * u, size.height - y + 400 * u)) }
    drawRect(Color.Black.copy(alpha = 0.10f), Offset(0f, y + h), Size(size.width, 4 * u)); drawRect(Color(0xFF8A5A3A), Offset(0f, y), Size(size.width, h)); drawRect(Color(0xFFB07B52), Offset(0f, y), Size(size.width, 3.5f * u)); for (i in 0..5) drawLine(Color(0x33000000), Offset(size.width * (0.06f + 0.18f * i), y + 8 * u), Offset(size.width * (0.15f + 0.18f * i), y + 8 * u), 1.2f * u)
    drawLine(Hue.brassDark, Offset(at.x, y + h - 2 * u), Offset(at.x, at.y - 9 * u), 6 * u); drawLine(Hue.brass, Offset(at.x - u, y + h - 2 * u), Offset(at.x - u, at.y - 9 * u), 2.4f * u) }
/** The clip that holds the rope: it slides through, and pinches when it is let go. */
internal fun DrawScope.clip(at: Offset, u: Float) { drawCircle(Hue.brassDark, 10 * u, at); drawCircle(Hue.brass, 8.4f * u, at); drawCircle(Color(0xFFFFE9B0), 3 * u, at - Offset(2.4f * u, 2.4f * u)); drawCircle(Hue.brassDark, 2.6f * u, at) }
/** Twisted jute from [a] to [b]. [slid] moves the twist along, so that a rope pulled through the clip is seen to move. */
internal fun DrawScope.rope(a: Offset, b: Offset, u: Float, slid: Float = 0f, w: Float = 5.4f) { drawLine(Color.Black.copy(alpha = 0.12f), a + Offset(2 * u, 3 * u), b + Offset(2 * u, 3 * u), w * u, StrokeCap.Round); drawLine(Hue.ropeDark, a, b, w * u, StrokeCap.Round); drawLine(Hue.rope, a, b, (w - 1.6f) * u, StrokeCap.Round)
    drawLine(Hue.ropeLight, a + (b - a).unit() * slid.mod(8.5f * u), b, (w - 2.8f) * u, StrokeCap.Butt, dash(4.5f * u, 4 * u)) }
/** The painted sign bar from [b] to [c], with rings at its ends and a white dot at its middle. */
internal fun DrawScope.signBar(b: Offset, c: Offset, u: Float, dot: Boolean = true, lit: Float = 0f, w: Float = 15f) { if (lit > 0) drawLine(Color(0xFFFFD54A).copy(alpha = 0.7f * lit), b, c, (w + 12) * u, StrokeCap.Round)
    drawLine(Color.Black.copy(alpha = 0.16f), b + Offset(2 * u, 5 * u), c + Offset(2 * u, 5 * u), w * u, StrokeCap.Round); drawLine(Hue.barDark, b, c, w * u, StrokeCap.Round); drawLine(Hue.bar, b, c, (w - 3.4f) * u, StrokeCap.Round); val n = (c - b).unit().let { Offset(it.y, -it.x) }.let { if (it.y > 0) -it else it } * (w * 0.23f * u); val d = (c - b) * 0.04f
    drawLine(Color(0xFFFF9F7F).copy(alpha = 0.8f), b + n + d, c + n - d, 2 * u, StrokeCap.Round); for (p in listOf(b, c)) { drawCircle(Hue.brassDark, 5.6f * u, p); drawCircle(Hue.brass, 4.2f * u, p) }
    if (dot) { val m = (b + c) / 2f; drawCircle(Hue.barDark, 6 * u, m); drawCircle(Color.White, 4.8f * u, m) } }
/** A string with a brass weight at its end, pulled straight. */
internal fun DrawScope.plumb(from: Offset, to: Offset, u: Float, color: Color = Hue.ink, bob: Boolean = true, w: Float = 2.2f) { drawLine(Color.White.copy(alpha = 0.75f), from, to, (w + 2.4f) * u, StrokeCap.Round); drawLine(color, from, to, w * u, StrokeCap.Round); if (!bob) return
    val d = (to - from).unit(); val n = Offset(d.y, -d.x); drawPath(pathOf(listOf(to - d * (2 * u) + n * (3 * u), to + d * (4 * u) + n * (6.5f * u), to + d * (19 * u), to + d * (4 * u) - n * (6.5f * u), to - d * (2 * u) - n * (3 * u))), Hue.brassDark); drawPath(pathOf(listOf(to + n * (2 * u), to + d * (4.5f * u) + n * (4.6f * u), to + d * (15 * u), to + d * (4.5f * u))), Hue.brass) }

/** What hangs under the bar: something from the learner's own world. It always hangs straight down, however the bar slants. */
internal enum class Wares { CUP, BALL, COIN, BELL, MANGO, KITE, STAR, LANTERN; companion object { fun of(l: Life) = when (l) { Life.COOKING -> CUP; Life.SPORT -> BALL; Life.MONEY, Life.SHOP -> COIN; Life.MUSIC -> BELL; Life.FARM, Life.NATURE -> MANGO; Life.GAMES, Life.ART -> KITE; Life.SCIENCE -> STAR; else -> LANTERN } } }
private val WARES = listOf(Color(0xFF2A9D8F), Color(0xFFE9A820), Color(0xFF6C63C7), Color(0xFFE07A5F))
internal fun DrawScope.wares(what: Wares, b: Offset, c: Offset, u: Float, swing: Float = 0f) { for (i in 0 until 4) { val p = mix(b, c, listOf(0.13f, 0.33f, 0.67f, 0.87f)[i]) + Offset(0f, 7 * u); val q = p + Offset(swing * 12 * u, 15 * u); drawLine(Hue.soft, p, q, 1.3f * u); ware(what, q, u, WARES[i]) } }
private fun DrawScope.ware(what: Wares, o: Offset, u: Float, c: Color) { val dark = lerp(c, Color.Black, 0.28f); val light = lerp(c, Color.White, 0.45f); fun at(x: Float, y: Float) = o + Offset(x * u, y * u)
    when (what) {
        Wares.CUP -> { drawPath(pathOf(listOf(at(-8f, 2f), at(8f, 2f), at(6f, 17f), at(-6f, 17f))), c); drawOval(dark, at(-8f, 0f), Size(16 * u, 4.5f * u)); drawArc(dark, -80f, 170f, false, at(3f, 5f), Size(9 * u, 8 * u), style = Stroke(2 * u)); drawLine(light, at(-4.5f, 6f), at(-3.6f, 14f), 1.8f * u, StrokeCap.Round) }
        Wares.BALL -> { drawCircle(c, 9 * u, at(0f, 9f)); drawArc(light, 200f, 110f, false, at(-6.4f, 2.6f), Size(12.8f * u, 12.8f * u), style = Stroke(1.8f * u)); drawArc(dark, -60f, 120f, false, at(-15f, 1f), Size(16 * u, 16 * u), style = Stroke(1.5f * u)) }
        Wares.COIN -> { drawCircle(Hue.brassDark, 8.6f * u, at(0f, 9f)); drawCircle(Hue.brass, 7.2f * u, at(0f, 9f)); drawRect(Hue.brassDark, at(-2f, 7f), Size(4 * u, 4 * u)) }
        Wares.BELL -> { drawPath(Path().apply { moveTo(o.x, o.y); cubicTo(o.x + 9 * u, o.y + 1 * u, o.x + 5 * u, o.y + 11 * u, o.x + 10 * u, o.y + 15 * u); lineTo(o.x - 10 * u, o.y + 15 * u); cubicTo(o.x - 5 * u, o.y + 11 * u, o.x - 9 * u, o.y + 1 * u, o.x, o.y); close() }, Hue.brass); drawLine(Hue.brassDark, at(-10f, 15f), at(10f, 15f), 2 * u, StrokeCap.Round); drawCircle(Hue.brassDark, 2.4f * u, at(0f, 18f)) }
        Wares.MANGO -> { drawPath(Path().apply { moveTo(o.x, o.y); cubicTo(o.x + 12 * u, o.y + 2 * u, o.x + 8 * u, o.y + 19 * u, o.x - 1 * u, o.y + 18 * u); cubicTo(o.x - 12 * u, o.y + 17 * u, o.x - 8 * u, o.y + 2 * u, o.x, o.y); close() }, Color(0xFFF2A51E)); drawPath(pathOf(listOf(at(0f, 0f), at(8f, -4f), at(5f, 2f))), Color(0xFF4C9A3F)); drawCircle(Color(0x55FFFFFF), 2.6f * u, at(-3f, 7f)) }
        Wares.KITE -> { drawPath(pathOf(listOf(at(0f, 0f), at(8f, 8f), at(0f, 21f), at(-8f, 8f))), c); drawPath(pathOf(listOf(at(0f, 0f), at(8f, 8f), at(0f, 8f))), light); drawPath(pathOf(listOf(at(0f, 8f), at(0f, 21f), at(-8f, 8f))), dark) }
        Wares.STAR -> drawPath(pathOf((0 until 10).map { i -> at(0f, 10f) + ray(90.0 + 36 * i) * ((if (i % 2 == 0) 10f else 4.4f) * u) }), c)
        Wares.LANTERN -> { drawOval(c, at(-8f, 1f), Size(16 * u, 16 * u)); drawOval(light, at(-3.5f, 1f), Size(7 * u, 16 * u)); drawRect(dark, at(-3.5f, -0.5f), Size(7 * u, 2.4f * u)); drawRect(dark, at(-3.5f, 15.6f), Size(7 * u, 2.4f * u)) } } }

/** A painted wooden sign: cream, with a coloured edge and a soft shadow. */
internal fun DrawScope.sign(o: List<Offset>, u: Float, edge: Color, fill: Color = Hue.cream, lift: Float = 5f, w: Float = 6f) { val p = pathOf(o); drawPath(pathOf(o.map { it + Offset(lift * 0.5f * u, lift * u) }), Color(0xFF5B3B2A).copy(alpha = 0.20f)); drawPath(p, fill); clipPath(p) { drawPath(p, edge.copy(alpha = 0.92f), style = Stroke(w * 2 * u, join = StrokeJoin.Miter, miter = 12f)) }; drawPath(p, lerp(edge, Color.Black, 0.35f), style = Stroke(1.6f * u, join = StrokeJoin.Round)) }
internal val EDGES = listOf(Color(0xFF2A9D8F), Color(0xFFD5442C), Color(0xFF3F6FB5), Color(0xFFDB8A12))
/** A soft filled corner at [v], from direction [from] and [by] degrees round, anticlockwise. */
internal fun wedge(v: Offset, from: Double, by: Double, r: Float) = Pens.path().apply { moveTo(v.x, v.y); arcTo(Rect(v, r), -from.toFloat(), -by.toFloat(), false); close() }

/** A word on a small tag. */
internal fun DrawScope.tag(set: GeoSetter, text: String, at: Offset, u: Float, ink: Color = Hue.ink, ground: Color = Color.White, size: Float = 17f, alpha: Float = 1f, edge: Color? = null) { if (alpha <= 0.02f) return; val st = display(size.sp, ink.copy(alpha = ink.alpha * alpha)); val b = set.set(text, st); val w = b.w + 14 * u; val h = max(b.h + 11 * u, 24 * u)
    val c = Offset(at.x.coerceIn(w / 2 + 3 * u, max(w / 2 + 3 * u, this.size.width - w / 2 - 3 * u)), at.y.coerceIn(h / 2 + 2 * u, max(h / 2 + 2 * u, this.size.height - h / 2 - 2 * u))); val r = CornerRadius(8 * u)
    drawRoundRect(ground.copy(alpha = ground.alpha * 0.94f * alpha), c - Offset(w / 2, h / 2), Size(w, h), r); if (edge != null) drawRoundRect(edge.copy(alpha = alpha), c - Offset(w / 2, h / 2), Size(w, h), r, style = Stroke(1.8f * u)); geo(set, text, c, st) }

/** Tells the word-placer about something thick that was drawn without the kit. */
internal fun Plot.block(a: P, b: P, half: Float) = ink.line(at(a), at(b), half)
/** The widest of [ps] in a frame of [w] × [h] with room all round, in pixels per step, never above [most]. */
internal fun scaleFor(ps: List<P>, w: Float, h: Float, most: Float): Float { val x = ps.maxOf { it.x } - ps.minOf { it.x }; val y = ps.maxOf { it.y } - ps.minOf { it.y }; return min(most, min(w / max(x, 1e-6).toFloat(), h / max(y, 1e-6).toFloat())) }
internal fun near(a: Offset, b: Offset, r: Float) = (a - b).getDistance() <= r
/** How far [p] is from the piece [a] to [b]. */
internal fun gapTo(p: Offset, a: Offset, b: Offset): Float { val d = b - a; val t = (((p - a).x * d.x + (p - a).y * d.y) / max(d.getDistanceSquared(), 1e-3f)).coerceIn(0f, 1f); return (p - a - d * t).getDistance() }
internal fun turnBetween(a: Offset, b: Offset): Double { var d = (kotlin.math.atan2(b.y, b.x) - kotlin.math.atan2(a.y, a.x)) * 180 / PI; if (d > 180) d -= 360; if (d < -180) d += 360; return if (abs(d) < 1e-9) 0.0 else d }
/** The whole canvas as a plane, one step to a pixel, for marks on things that were placed in pixels: see [Offset.page]. */
internal fun DrawScope.page() = Plot(Rect(0f, 0f, size.width, size.height), Span(P(0.0, -size.height.toDouble()), P(size.width.toDouble(), 0.0)))
internal fun Offset.page() = P(x.toDouble(), -y.toDouble())
