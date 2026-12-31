package org.navgurukul.geometry.g27

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** Four colours mean the same thing in every scene: red is thread, white is chalk (halfway and square-on), gold is the centre, blue is the rim. */
internal object Hue {
    val ink = Color(0xFF2A1D16); val cream = Color(0xFFFFF7E8); val plum = Color(0xFF7E3CBE)
    val thread = Color(0xFFC62F1D); val threadLight = Color(0xFFFF8E74); val threadLit = Color(0xFFF0523A)
    val chalk = Color(0xFFFFFDF4); val chalkDark = Color(0xFF6A4A12)
    val gold = Color(0xFFFFC53D); val goldDark = Color(0xFF946000)
    val rim = Color(0xFF16499A); val rimLight = Color(0xFF8CD3FF); val glaze = Color(0xFF17908F); val body = Color(0xFFF8EFDC); val clay = Color(0xFFC86F42); val clayDark = Color(0xFF8E4526)
    val go = Color(0xFFFFB52B); val brass = Color(0xFFD9A441); val brassDark = Color(0xFF8A6015)
    val soil = Color(0xFF3E2A1E); val soilDark = Color(0xFF241711); val soilLight = Color(0xFF6A4A34)
}

/** Units on the screen: where the origin lies, and how many pixels a unit takes. y goes up. Cheap: make it while drawing. */
internal class V(val o: Offset, val u: Float) {
    fun at(p: P) = Offset((o.x + p.x * u).toFloat(), (o.y - p.y * u).toFloat())
    fun back(q: Offset) = P((q.x - o.x) / u.toDouble(), (o.y - q.y) / u.toDouble())
    fun px(d: Double) = (d * u).toFloat()
}
internal fun Offset.toward(deg: Double, r: Float) = Offset((x + r * cos(deg * PI / 180)).toFloat(), (y - r * sin(deg * PI / 180)).toFloat())
internal fun mix(a: Offset, b: Offset, k: Float) = a + (b - a) * k
internal fun Path.lay(v: V, ps: List<P>, close: Boolean = true): Path { rewind(); for (i in ps.indices) { val q = v.at(ps[i]); if (i == 0) moveTo(q.x, q.y) else lineTo(q.x, q.y) }; if (close) close(); return this }

/** Pens and paths that a scene keeps, so that nothing new is made for each picture. */
internal class Kit27(val d: Float, val set: GeoSetter) {
    val path = Path(); val other = Path(); val third = Path()
    fun pen(dp: Float) = pens.getOrPut(dp) { Stroke(dp * d, cap = StrokeCap.Round, join = StrokeJoin.Round) }
    fun flat(dp: Float) = flats.getOrPut(dp) { Stroke(dp * d, cap = StrokeCap.Butt, join = StrokeJoin.Miter) }
    fun dashed(dp: Float) = dashes.getOrPut(dp) { Stroke(dp * d, cap = StrokeCap.Round, pathEffect = dash) }
    /** A pen of so many pixels, for what grows with the figure. */
    fun wide(px: Float): Stroke { if (wides.size > 48) wides.clear(); return wides.getOrPut(px) { Stroke(px) } }
    private val wides = HashMap<Float, Stroke>()
    private val pens = HashMap<Float, Stroke>(); private val flats = HashMap<Float, Stroke>(); private val dashes = HashMap<Float, Stroke>()
    val dash: PathEffect = PathEffect.dashPathEffect(floatArrayOf(7 * d, 7 * d)); val gritty: PathEffect = PathEffect.dashPathEffect(floatArrayOf(9 * d, 1.6f * d, 4 * d, 1.1f * d, 13 * d, 2f * d))
    val glaze = Glaze()
}
@Composable internal fun rememberKit(): Kit27 { val set = rememberGeo(); val d = LocalDensity.current.density; return remember(set, d) { Kit27(d, set) } }

/** Words on a small card, its middle at [at], kept inside the drawing. */
internal fun DrawScope.tag(k: Kit27, text: String, at: Offset, ink: Color = Hue.ink, size: Float = 15f, card: Color = Hue.cream, edge: Color? = null) {
    val b = k.set.set(text, display(size.sp, ink)); val px = 7 * k.d; val py = 4.5f * k.d; val w = b.w + 2 * px; val h = b.h + 2 * py; val m = 3 * k.d
    val x = (at.x - w / 2).coerceIn(m, max(m, this.size.width - w - m)); val y = (at.y - h / 2).coerceIn(m, max(m, this.size.height - h - m)); val r = CornerRadius(8 * k.d)
    if (card.alpha > 0) { drawRoundRect(Color.Black.copy(alpha = 0.22f), Offset(x, y + 1.5f * k.d), Size(w, h), r); drawRoundRect(card, Offset(x, y), Size(w, h), r) }
    if (edge != null) drawRoundRect(edge, Offset(x, y), Size(w, h), r, style = k.flat(1.5f)); b.draw(this, Offset(x + px, y + py)) }

// ---------------------------------------------------------------- the plate

/** The painted plate, 1 in radius, laid out once: a blue band with beads, a green wave, and a flower that only the middle knows of. */
internal class Glaze { val wave = Path(); val petals = Path(); val small = Path(); val cracks: List<List<P>>
    init { val n = 220; for (i in 0..n) { val a = i * 2 * PI / n; val r = 0.70 + 0.030 * sin(a * 22); val x = (r * cos(a)).toFloat(); val y = -(r * sin(a)).toFloat(); if (i == 0) wave.moveTo(x, y) else wave.lineTo(x, y) }; wave.close()
        fun petal(p: Path, a: Double, from: Double, to: Double, half: Double) { fun at(r: Double, d: Double) = Offset((r * cos(a + d)).toFloat(), -(r * sin(a + d)).toFloat())
            val s = at(from, 0.0); val e = at(to, 0.0); val l = at((from + to) / 2, half); val r = at((from + to) / 2, -half); p.moveTo(s.x, s.y); p.quadraticTo(l.x, l.y, e.x, e.y); p.quadraticTo(r.x, r.y, s.x, s.y); p.close() }
        for (i in 0 until 8) { petal(petals, i * PI / 4, 0.07, 0.36, 0.62); petal(small, (i + 0.5) * PI / 4, 0.12, 0.44, 0.30) }
        val rng = Random(5); cracks = List(4) { emptyList<P>() }.mapIndexed { i, _ -> val a = 70.0 + i * 62; List(7) { j -> P.polar(0.12 + 0.15 * j - (if (j == 6) 0.02 else 0.0), a + rng.nextDouble(-7.0, 7.0) * (if (j in 1..5) 1 else 0) + j * (if (i % 2 == 0) 2.5 else -2.0)) } } }
    companion object { private val BEADS = 40; val beads = List(BEADS) { P.polar(0.875, it * 360.0 / BEADS) } } }
/** The whole face of a plate. [flower]: with the painting in the middle, which would give the centre away. */
internal fun DrawScope.face(k: Kit27, v: V, flower: Boolean = true) { val c = v.o; val u = v.u; val g = k.glaze; drawCircle(Hue.body, u, c); drawCircle(Color(0xFFE9DAB9), u * 0.80f, c, style = k.wide(u * 0.012f))
    drawCircle(Hue.rim, u * 0.875f, c, style = k.wide(u * 0.125f)); for (b in Glaze.beads) drawCircle(Hue.body, u * 0.024f, v.at(b)); drawCircle(Hue.glaze, u * 0.795f, c, style = k.wide(u * 0.02f)); drawCircle(Hue.rim, u * 0.985f, c, style = k.wide(u * 0.03f))
    withTransform({ translate(c.x, c.y); scale(u, u, Offset.Zero) }) { drawPath(g.wave, Hue.glaze, style = k.wide(0.020f)); if (flower) { drawPath(g.small, Hue.glaze); drawPath(g.petals, Hue.rim); drawCircle(Hue.gold, 0.085f, Offset.Zero); drawCircle(Hue.clayDark, 0.085f, Offset.Zero, style = k.wide(0.012f)) } } }
/** One piece of a plate, lying on something. [v] has the radius of its plate as unit; [turn] turns it about that plate's centre. */
internal fun DrawScope.sherd(k: Kit27, v: V, s: Sherd, turn: Double = 0.0, lift: Float = 0f, plain: Boolean = false) {
    withTransform({ rotate(-turn.toFloat(), v.o) }) { val p = k.path.lay(v, s.outline); val drop = (3 + 5 * lift) * k.d; val sh = Offset(0f, drop).turnedBack(-turn)
        withTransform({ translate(sh.x, sh.y) }) { drawPath(p, Color.Black.copy(alpha = 0.34f)); if (lift > 0f) drawPath(p, Color.Black.copy(alpha = 0.10f), style = k.pen(6f)) }
        clipPath(p) { if (plain) glazeOnly(k, v) else face(k, v, flower = false) }
        // The break shows the baked clay under the glaze.
        val torn = k.other; torn.rewind(); val from = v.at(s.rim.last()); torn.moveTo(from.x, from.y); for (q in s.torn) { val o = v.at(q); torn.lineTo(o.x, o.y) }; val end = v.at(s.rim.first()); torn.lineTo(end.x, end.y)
        drawPath(torn, Hue.clayDark, style = k.pen(4.2f)); drawPath(torn, Hue.clay, style = k.pen(2.4f)) } }
private fun DrawScope.glazeOnly(k: Kit27, v: V) { drawCircle(Hue.body, v.u, v.o); drawCircle(Hue.glaze, v.u * 0.955f, v.o, style = k.wide(v.u * 0.09f)); drawCircle(Hue.rim, v.u * 0.86f, v.o, style = k.flat(1.6f)) }
private fun Offset.turnedBack(deg: Double): Offset { val a = -deg * PI / 180; val c = cos(a).toFloat(); val s = sin(a).toFloat(); return Offset(x * c - y * s, x * s + y * c) }
/** The seams of a plate that was put together again. */
internal fun DrawScope.seams(k: Kit27, v: V, turn: Double) { for (c in k.glaze.cracks) { val p = k.path; p.rewind(); c.forEachIndexed { i, q -> val o = v.at(P.polar(q.len, q.dir + turn)); if (i == 0) p.moveTo(o.x, o.y) else p.lineTo(o.x, o.y) }; drawPath(p, Hue.gold, style = k.pen(2.6f)); drawPath(p, Hue.brassDark.copy(alpha = 0.55f), style = k.pen(0.9f)) } }

/** Part of a circle: from [from] degrees, [by] degrees anticlockwise. */
internal fun DrawScope.bow(c: Offset, r: Float, from: Double, by: Double, color: Color, pen: Stroke) = drawArc(color, -from.toFloat(), -by.toFloat(), false, c - Offset(r, r), Size(2 * r, 2 * r), style = pen)

// ---------------------------------------------------------------- thread, chalk, pins

internal fun DrawScope.thread(k: Kit27, a: Offset, b: Offset, color: Color = Hue.threadLit, wide: Float = 3.2f) { drawLine(Color.Black.copy(alpha = 0.30f), a + Offset(0f, 2.2f * k.d), b + Offset(0f, 2.2f * k.d), wide * k.d, StrokeCap.Round); drawLine(color, a, b, wide * k.d, StrokeCap.Round); drawLine(Color.White.copy(alpha = 0.35f), a, b, wide * 0.28f * k.d, StrokeCap.Round) }
/** A brass clip on the rim. */
internal fun DrawScope.clip(k: Kit27, at: Offset, r: Float = 6.5f) { drawCircle(Color.Black.copy(alpha = 0.3f), r * k.d, at + Offset(0f, 1.8f * k.d)); drawCircle(Hue.brassDark, r * k.d, at); drawCircle(Hue.brass, (r - 1.6f) * k.d, at); drawCircle(Color.White.copy(alpha = 0.65f), r * 0.26f * k.d, at - Offset(1.4f * k.d, 1.6f * k.d)) }
internal fun DrawScope.knot(k: Kit27, at: Offset, held: Boolean = false, hint: Float = 0f) { if (hint > 0f || held) drawCircle(Hue.chalk.copy(alpha = if (held) 0.24f else 0.20f * hint), (if (held) 25f else 16f + 9f * hint) * k.d, at); drawCircle(Color.Black.copy(alpha = 0.3f), 10 * k.d, at + Offset(0f, 2f * k.d)); drawCircle(Hue.thread, 10 * k.d, at); drawCircle(Hue.threadLit, 7.6f * k.d, at); drawCircle(Hue.chalk, 2.9f * k.d, at) }
/** A line of chalk on dark ground. */
internal fun DrawScope.chalk(k: Kit27, a: Offset, b: Offset, wide: Float = 3f, color: Color = Hue.chalk) { if ((b - a).getDistance() < 0.5f) return; val w = wide * k.d; drawLine(color.copy(alpha = color.alpha * 0.30f), a, b, w * 1.8f, StrokeCap.Round); drawLine(color.copy(alpha = color.alpha * 0.95f), a, b, w, StrokeCap.Round, k.gritty) }
/** The small square where a line stands square-on: at [at], one arm along [deg], the other a quarter turn on. */
internal fun DrawScope.squareMark(k: Kit27, at: Offset, deg: Double, color: Color = Hue.chalk, size: Float = 12f, wide: Float = 2.2f) { val s = size * k.d; val a = at.toward(deg, s); val c = at.toward(deg + 90, s); val b = a + (c - at); val p = k.path; p.rewind(); p.moveTo(a.x, a.y); p.lineTo(b.x, b.y); p.lineTo(c.x, c.y); drawPath(p, color, style = k.flat(wide)) }
/** Where the centre is, or is said to be. */
internal fun DrawScope.home(k: Kit27, at: Offset, r: Float = 7f, color: Color = Hue.gold) { drawCircle(color.copy(alpha = 0.28f), r * 2.1f * k.d, at); drawCircle(Hue.ink, (r + 1.6f) * k.d, at); drawCircle(color, r * k.d, at); drawCircle(Hue.ink, r * 0.28f * k.d, at) }
/** A small flag on a stick: a guess. */
internal fun DrawScope.flag(k: Kit27, at: Offset, color: Color = Hue.threadLight, tall: Float = 30f) { val top = at - Offset(0f, tall * k.d); drawOval(Color.Black.copy(alpha = 0.35f), at - Offset(6 * k.d, 2.5f * k.d), Size(12 * k.d, 5 * k.d)); drawLine(Hue.cream, at, top, 2.4f * k.d, StrokeCap.Round); val p = k.path; p.rewind(); p.moveTo(top.x, top.y); p.lineTo(top.x + 18 * k.d, top.y + 6 * k.d); p.lineTo(top.x, top.y + 12 * k.d); p.close(); drawPath(p, color); drawPath(p, Hue.ink.copy(alpha = 0.5f), style = k.flat(1f)); drawCircle(color, 3 * k.d, at) }
/** The two parts of a thread, written beside it: [a] and [b] are its ends, [x] where it is parted. They stand on the side of [toward]. */
internal fun DrawScope.parts(k: Kit27, a: Offset, x: Offset, b: Offset, one: String, two: String, toward: Offset, same: Boolean, size: Float = 14f) { val d = b - a; val l = max(1f, d.getDistance()); val u = d / l; val n0 = Offset(-u.y, u.x); val n = if ((toward - x).let { it.x * n0.x + it.y * n0.y } >= 0) n0 else n0 * -1f; val col = if (same) Color(0xFF2E6B00) else Hue.ink
    fun put(text: String, m: Offset, way: Float) { val w = wide(k, text, size) / 2; val h = 13.5f * k.d; val off = w * abs(n.x) + h * abs(n.y) + 5 * k.d; val part = if (way < 0) (x - a).getDistance() else (b - x).getDistance(); val need = w * abs(u.x) + h * abs(u.y) + 3 * k.d - part / 2; tag(k, text, m + n * off + u * (way * max(0f, need)), col, size) }
    put(one, mix(a, x, 0.5f), -1f); put(two, mix(x, b, 0.5f), 1f) }
/** How wide a card with [text] is, in pixels. */
internal fun wide(k: Kit27, text: String, size: Float = 15f) = k.set.set(text, display(size.sp, Hue.ink)).w + 14 * k.d

// ---------------------------------------------------------------- grounds

/** A ground has a layer of its own, so that it is not laid down again for every picture of what moves on it. */
internal val STILL = Modifier.fillMaxSize().graphicsLayer()
/** Dark, damp soil with grit, small stones and old roots. Drawn once and left alone. */
@Composable internal fun Soil() { val k = rememberKit(); val grit = remember { val r = Random(8); List(330) { Grit(r.nextFloat(), r.nextFloat(), 0.5f + r.nextFloat() * r.nextFloat() * 2.6f, r.nextInt(4)) } }
    val base = remember { Brush.verticalGradient(listOf(Color(0xFF4A3223), Color(0xFF3B271B), Color(0xFF2B1C14))) }
    Canvas(STILL) { drawRect(base); for (g in grit) drawCircle(GRIT[g.kind], g.r * k.d, Offset(g.x * size.width, g.y * size.height)); val r = Random(3)
        repeat(9) { val at = Offset(r.nextFloat() * size.width, r.nextFloat() * size.height); val s = (5 + r.nextInt(7)) * k.d; val w = s * 1.5f; drawOval(Color.Black.copy(alpha = 0.28f), at + Offset(0f, 2 * k.d), Size(w, s)); drawOval(lerp(Hue.soilLight, Color(0xFF9C8672), r.nextFloat() * 0.5f), at, Size(w, s)); drawOval(Color.White.copy(alpha = 0.10f), at + Offset(w * 0.18f, s * 0.14f), Size(w * 0.4f, s * 0.3f)) }
        repeat(4) { val x = r.nextFloat() * size.width; val y = r.nextFloat() * size.height; val p = k.path; p.rewind(); p.moveTo(x, y); p.quadraticTo(x + 24 * k.d, y - 14 * k.d + r.nextInt(20), x + 46 * k.d, y + 6 * k.d); p.quadraticTo(x + 58 * k.d, y + 14 * k.d, x + 66 * k.d, y + 4 * k.d); drawPath(p, Color(0x55A98262), style = k.pen(1.3f)) } } }
private class Grit(val x: Float, val y: Float, val r: Float, val kind: Int)
private val GRIT = listOf(Color(0x669A7455), Color(0x77170D08), Color(0x44D6B48E), Color(0x66120A06))
@Composable internal fun Plain(brush: Brush) = Canvas(STILL) { drawRect(brush) }
/** Woven cloth. */
@Composable internal fun Cloth(top: Color, low: Color, line: Color, step: Float = 7f) { val k = rememberKit(); val b = remember(top, low) { Brush.verticalGradient(listOf(top, low)) }; Canvas(STILL) { drawRect(b); val s = step * k.d; var x = 0f; while (x < size.width) { drawLine(line, Offset(x, 0f), Offset(x, size.height), k.d * 0.8f); x += s }; var y = 0f; while (y < size.height) { drawLine(line, Offset(0f, y), Offset(size.width, y), k.d * 0.8f); y += s } } }
/** A page from a field notebook: squared, with a red margin. */
@Composable internal fun Page() { val k = rememberKit(); Canvas(STILL) { drawRect(Color(0xFFFBF5E3)); val s = 18 * k.d; val c = Color(0x2A4C7FA8); var x = s; while (x < size.width) { drawLine(c, Offset(x, 0f), Offset(x, size.height), k.d); x += s }; var y = s; while (y < size.height) { drawLine(c, Offset(0f, y), Offset(size.width, y), k.d); y += s }; drawLine(Color(0x44D0453A), Offset(12 * k.d, 0f), Offset(12 * k.d, size.height), 1.4f * k.d) } }

internal fun near(a: Offset, b: Offset, px: Float) = (a - b).getDistance() <= px
internal fun easy(k: Float) = k.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
internal fun part(k: Float, from: Float, to: Float) = ((k - from) / (to - from)).coerceIn(0f, 1f)
internal fun big(a: Double) = abs(a)
