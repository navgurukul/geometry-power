package org.navgurukul.geometry.g28

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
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
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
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

/** Three colours mean the same in every scene: red is a corner on the rim, blue the corner at the middle, gold the piece of rim they look at. */
internal object Hue {
    val ink = Color(0xFF2B2119); val cream = Color(0xFFFFF9EC); val snow = Color(0xFFFFFDF8)
    val rim = Color(0xFFB92B18); val rimLight = Color(0xFFFFA18B); val lath = Color(0xFFD2492F); val lathDark = Color(0xFF8E2413); val lathLight = Color(0xFFF08B6F)
    val home = Color(0xFF1F43A3); val homeLight = Color(0xFFA9C6FF); val blue = Color(0xFF3E6BE0)
    val gold = Color(0xFFF3A712); val goldDark = Color(0xFF855000); val goldLight = Color(0xFFFFD569)
    val go = Color(0xFF0A6660); val goDark = Color(0xFF06413D); val steel = Color(0xFF7C8894); val steelLight = Color(0xFFDDE5EA)
    val bench = Color(0xFF4A3526)
}

/** Units on the screen: [c] of the plane lies at [o], a unit takes [u] pixels, and the plane is turned by [turn] degrees. y goes up. Cheap: make it while drawing. */
internal class V(val o: Offset, val u: Float, val turn: Double = 0.0, val c: P = P.O) {
    private val co = cos(turn * PI / 180); private val si = sin(turn * PI / 180)
    fun at(p: P): Offset { val x = p.x - c.x; val y = p.y - c.y; return Offset((o.x + (x * co - y * si) * u).toFloat(), (o.y - (x * si + y * co) * u).toFloat()) }
    fun back(q: Offset): P { val x = (q.x - o.x) / u.toDouble(); val y = (o.y - q.y) / u.toDouble(); return P(x * co + y * si + c.x, y * co - x * si + c.y) }
    fun px(d: Double) = (d * u).toFloat()
}
internal fun Offset.toward(deg: Double, r: Float) = Offset((x + r * cos(deg * PI / 180)).toFloat(), (y - r * sin(deg * PI / 180)).toFloat())
/** Direction on the screen from this place to [q], anticlockwise from the right. */
internal fun Offset.dirTo(q: Offset) = norm(kotlin.math.atan2((y - q.y).toDouble(), (q.x - x).toDouble()) * 180 / PI)
internal fun mix(a: Offset, b: Offset, k: Float) = a + (b - a) * k
internal fun mix(a: P, b: P, k: Double) = a + (b - a) * k
internal fun Path.lay(v: V, ps: List<P>, close: Boolean = true): Path { rewind(); for (i in ps.indices) { val q = v.at(ps[i]); if (i == 0) moveTo(q.x, q.y) else lineTo(q.x, q.y) }; if (close) close(); return this }
internal fun near(a: Offset, b: Offset, px: Float) = (a - b).getDistance() <= px
internal fun easy(k: Float) = k.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
internal fun part(k: Float, from: Float, to: Float) = ((k - from) / (to - from)).coerceIn(0f, 1f)
/** The shortest signed way from one direction to another. */
internal fun way(from: Double, to: Double): Double { val d = norm(to - from); return if (d > 180) d - 360 else d }

/** Pens and paths that a scene keeps, so that nothing new is made for each picture. */
internal class Kit28(val d: Float, val set: GeoSetter) {
    val path = Path(); val other = Path()
    fun pen(dp: Float) = pens.getOrPut(dp) { Stroke(dp * d, cap = StrokeCap.Round, join = StrokeJoin.Round) }
    fun flat(dp: Float) = flats.getOrPut(dp) { Stroke(dp * d, cap = StrokeCap.Butt, join = StrokeJoin.Miter) }
    fun dashed(dp: Float) = dashes.getOrPut(dp) { Stroke(dp * d, cap = StrokeCap.Round, pathEffect = dash) }
    private val pens = HashMap<Float, Stroke>(); private val flats = HashMap<Float, Stroke>(); private val dashes = HashMap<Float, Stroke>()
    val dash: PathEffect = PathEffect.dashPathEffect(floatArrayOf(7 * d, 7 * d))
}
@Composable internal fun rememberKit(): Kit28 { val set = rememberGeo(); val d = LocalDensity.current.density; return remember(set, d) { Kit28(d, set) } }

/** Words on a small card, its middle at [at], kept inside the drawing. */
internal fun DrawScope.tag(k: Kit28, text: String, at: Offset, ink: Color = Hue.ink, size: Float = 16f, card: Color = Hue.cream, edge: Color? = null) {
    val b = k.set.set(text, display(size.sp, ink)); val px = 6.5f * k.d; val py = 4.5f * k.d; val w = b.w + 2 * px; val h = b.h + 2 * py; val m = 3 * k.d
    val x = (at.x - w / 2).coerceIn(m, max(m, this.size.width - w - m)); val y = (at.y - h / 2).coerceIn(m, max(m, this.size.height - h - m)); val r = CornerRadius(7 * k.d)
    if (card.alpha > 0) { drawRoundRect(Color.Black.copy(alpha = 0.20f), Offset(x, y + 1.6f * k.d), Size(w, h), r); drawRoundRect(card, Offset(x, y), Size(w, h), r) }
    if (edge != null) drawRoundRect(edge, Offset(x, y), Size(w, h), r, style = k.flat(1.6f)); b.draw(this, Offset(x + px, y + py)) }
/** Part of a circle: from [from] degrees, [by] degrees anticlockwise. */
internal fun DrawScope.bow(c: Offset, r: Float, from: Double, by: Double, color: Color, pen: Stroke) = drawArc(color, -from.toFloat(), -by.toFloat(), false, c - Offset(r, r), Size(2 * r, 2 * r), style = pen)
/** A slice: the inside of a corner at [c]. */
internal fun DrawScope.slice(c: Offset, r: Float, from: Double, by: Double, color: Color) = drawArc(color, -from.toFloat(), -by.toFloat(), true, c - Offset(r, r), Size(2 * r, 2 * r))
/** A corner at [at] from direction [from], [by] degrees anticlockwise: its soft inside, its edge, and what is written in it. A square one gets a square. */
internal fun DrawScope.corner(k: Kit28, at: Offset, from: Double, by: Double, color: Color, r: Float = 30f, label: String? = null, wash: Float = 0.26f, size: Float = 16f, out: Float = 0f, card: Color = Hue.cream, ink: Color = color) {
    val px = r * k.d; if (abs(by - 90) < 0.2) { val s = px * 0.72f; val a = at.toward(from, s); val c = at.toward(from + 90, s); val b = a + (c - at); val p = k.other; p.rewind(); p.moveTo(at.x, at.y); p.lineTo(a.x, a.y); p.lineTo(b.x, b.y); p.lineTo(c.x, c.y); p.close(); drawPath(p, color.copy(alpha = wash)); drawPath(p, color, style = k.pen(2.4f)) }
    else { slice(at, px, from, by, color.copy(alpha = wash)); bow(at, px, from, by, color, k.pen(2.8f)) }
    if (label != null) tag(k, label, at.toward(from + by / 2, room(by, out + r) * k.d), ink, size, card) }
/** How far out a number must stand to fit between the arms of a corner, in dp. */
internal fun room(by: Double, r: Float): Float = if (by >= 100) r + 8 else max(r + 8, (17 / sin(max(by, 14.0) / 2 * PI / 180)).toFloat())
/** The corner at [at] between the directions to [a] and [b], on the side that holds the way from a to b going anticlockwise. */
internal fun DrawScope.between(k: Kit28, at: Offset, a: Offset, b: Offset, color: Color, r: Float = 30f, label: String? = null, wash: Float = 0.26f, size: Float = 16f, card: Color = Hue.cream, ink: Color = color) { val f = at.dirTo(a); corner(k, at, f, norm(at.dirTo(b) - f), color, r, label, wash, size, 0f, card, ink) }

// ---------------------------------------------------------------- the yard: nails, laths, pencil

internal fun DrawScope.nail(k: Kit28, at: Offset, name: String? = null, away: Double = 270.0, glow: Float = 0f) { val r = 6.5f * k.d; if (glow > 0) { drawCircle(Hue.gold.copy(alpha = 0.30f * glow), r * 3.2f, at); drawCircle(Hue.gold.copy(alpha = 0.45f * glow), r * 2f, at) }
    drawCircle(Color.Black.copy(alpha = 0.30f), r, at + Offset(1.5f * k.d, 2.6f * k.d)); drawCircle(Color(0xFF4F5963), r, at); drawCircle(Hue.steel, r * 0.86f, at); drawCircle(Hue.steelLight, r * 0.55f, at - Offset(r * 0.18f, r * 0.2f)); drawCircle(Color.White, r * 0.2f, at - Offset(r * 0.3f, r * 0.35f))
    if (name != null) tag(k, name, at.toward(away, 22 * k.d), Hue.ink, 17f) }
/** One lath: its inner edge runs from [tip] in direction [dir] of the screen. [side] is 1 when its wood lies anticlockwise of that edge. */
private fun DrawScope.lath(k: Kit28, tip: Offset, dir: Double, side: Int, long: Float, wide: Float, over: Float, body: Color, light: Color, dark: Color, alpha: Float) {
    val s = tip.toward(dir + 180, over); val e = tip.toward(dir, long); val n = (Offset.Zero).toward(dir + 90 * side, 1f); val p = k.path; p.rewind(); val a = s; val b = e; val c = e + n * wide; val d0 = s + n * wide
    p.moveTo(a.x, a.y); p.lineTo(b.x, b.y); p.lineTo(c.x, c.y); p.lineTo(d0.x, d0.y); p.close()
    if (alpha > 0.5f) withTransform({ translate(1.5f * k.d, 4 * k.d) }) { drawPath(p, Color.Black.copy(alpha = 0.22f)) }
    drawPath(p, body.copy(alpha = alpha)); drawLine(light.copy(alpha = alpha * 0.9f), s + n * wide * 0.72f, e + n * wide * 0.72f, 1.6f * k.d); drawLine(light.copy(alpha = alpha * 0.45f), s + n * wide * 0.42f, e + n * wide * 0.42f, 1.1f * k.d); drawPath(p, dark.copy(alpha = alpha), style = k.flat(1.3f)) }
/** The frame: two laths whose inner edges meet at [tip], the pencil point, and run in the directions [to1] and [to2] (screen degrees, to2 anticlockwise after to1). */
internal fun DrawScope.frame(k: Kit28, tip: Offset, to1: Double, to2: Double, long: Float, alpha: Float = 1f, label: String? = null, wash: Float = 0.24f, loose: Boolean = false) {
    val open = norm(to2 - to1); val w = 13 * k.d; val half = open / 2 * PI / 180; val over = (w / kotlin.math.tan(half.coerceIn(0.2, 1.45))).toFloat() * 0.5f + 9 * k.d
    lath(k, tip, to2, 1, long, w, over, Hue.lath, Hue.lathLight, Hue.lathDark, alpha); lath(k, tip, to1, -1, long, w, over, Hue.lath, Hue.lathLight, Hue.lathDark, alpha)
    if (alpha > 0.5f) { val back = to1 + open / 2 + 180; val at = tip.toward(back, (w / 2 / sin(half.coerceIn(0.3, 1.57))).toFloat()); drawCircle(Color.Black.copy(alpha = 0.3f), 6.2f * k.d, at + Offset(0f, 1.4f * k.d)); drawCircle(Color(0xFFB98A2C), 6 * k.d, at); drawCircle(Color(0xFFF2CC6B), 4.6f * k.d, at)
        drawLine(Color(0xFF6B4A0E), at.toward(back + 70 + if (loose) 35 else 0, 4 * k.d), at.toward(back + 250 + if (loose) 35 else 0, 4 * k.d), 1.8f * k.d) }
    corner(k, tip, to1, open, Hue.rim.copy(alpha = alpha), 27f, label, wash * alpha, 17f)
    drawCircle(Hue.ink.copy(alpha = alpha), 3.2f * k.d, tip) }
/** The knob on a short arm beyond the tip, so that no finger hides the line. */
internal fun DrawScope.knob(k: Kit28, tip: Offset, at: Offset, held: Boolean, hint: Float = 0f) { val a = tip + (at - tip) * 0.32f; drawLine(Color.Black.copy(alpha = 0.22f), a + Offset(1f * k.d, 3f * k.d), at + Offset(1f * k.d, 3 * k.d), 9 * k.d, StrokeCap.Round); drawLine(Hue.lathDark, a, at, 9 * k.d, StrokeCap.Round); drawLine(Hue.lath, a, at, 6.4f * k.d, StrokeCap.Round)
    if (hint > 0 || held) drawCircle(Hue.go.copy(alpha = if (held) 0.26f else 0.22f * hint), (if (held) 29f else 19f + 9f * hint) * k.d, at); grip(k, at) }
/** The one look of everything that a finger can pull in this topic. */
internal fun DrawScope.grip(k: Kit28, at: Offset, r: Float = 15f) { drawCircle(Color.Black.copy(alpha = 0.28f), r * k.d, at + Offset(0f, 2.6f * k.d)); drawCircle(Hue.goDark, r * k.d, at); drawCircle(Color(0xFF12897F), (r - 1.8f) * k.d, at); val w = 1.9f * k.d; for (i in -1..1) drawLine(Color.White.copy(alpha = 0.9f), at + Offset(i * 4.4f * k.d, -r * 0.34f * k.d), at + Offset(i * 4.4f * k.d, r * 0.34f * k.d), w, StrokeCap.Round) }
/** A line of soft pencil. */
internal fun DrawScope.pencil(k: Kit28, c: Offset, r: Float, from: Double, by: Double, wide: Float = 4f, color: Color = Color(0xFF3A3A44)) { if (by <= 0.2) return; bow(c, r, from, by, color.copy(alpha = color.alpha * 0.28f), k.pen(wide * 1.8f)); bow(c, r, from, by, color, k.pen(wide)) }
/** The middle of a ring. */
internal fun DrawScope.home(k: Kit28, at: Offset, name: String? = "O", away: Double = 90.0, r: Float = 5.5f, gap: Float = 19f) { drawCircle(Hue.cream, (r + 2) * k.d, at); drawCircle(Hue.home, r * k.d, at); if (name != null) tag(k, name, at.toward(away, gap * k.d), Hue.home, 16f) }
internal fun DrawScope.dot(k: Kit28, at: Offset, name: String? = null, away: Double = 90.0, color: Color = Hue.ink, ring: Color = Hue.cream, gap: Float = 21f, r: Float = 5.5f) { drawCircle(ring, (r + 2) * k.d, at); drawCircle(color, r * k.d, at); if (name != null) tag(k, name, at.toward(away, gap * k.d), color, 17f) }

// ---------------------------------------------------------------- grounds

/** Birch boards, their grain running along [turn]. Laid out once. */
@Composable internal fun Birch(turn: Double = 0.0, top: Color = Color(0xFFF6E6C8), low: Color = Color(0xFFEAD2A6)) { val k = rememberKit(); val b = remember(top, low) { Brush.verticalGradient(listOf(top, low)) }; val grain = remember { Grain(Random(28)) }
    Canvas(Modifier.fillMaxSize().clipToBounds()) { drawRect(b); val c = Offset(size.width / 2, size.height / 2); val s = max(size.width, size.height) * 1.5f
        withTransform({ rotate(-turn.toFloat(), c); translate(c.x - s / 2, c.y - s / 2); scale(s, s, Offset.Zero) }) { drawPath(grain.soft, Color(0x24A8692C), style = grain.wide); drawPath(grain.fine, Color(0x3C9A6430), style = grain.thin); drawPath(grain.seams, Color(0x33704214), style = grain.seam); drawPath(grain.seamLight, Color(0x55FFFFFF), style = grain.seam); drawPath(grain.eyes, Color(0x40905A28), style = grain.thin) } } }
private class Grain(r: Random) { val fine = Path(); val soft = Path(); val seams = Path(); val seamLight = Path(); val eyes = Path(); val thin = Stroke(0.0016f); val wide = Stroke(0.011f); val seam = Stroke(0.0028f)
    init { val boards = 6; for (b in 0 until boards) { val y0 = b / boards.toFloat(); val h = 1f / boards; seams.moveTo(0f, y0); seams.lineTo(1f, y0); seamLight.moveTo(0f, y0 + 0.003f); seamLight.lineTo(1f, y0 + 0.003f); val ex = 0.2f + 0.6f * r.nextFloat(); val ey = y0 + h * (0.3f + 0.4f * r.nextFloat()); val eye = b % 2 == 0
        for (i in 1..9) { val y = y0 + h * i / 10; val p = if (i % 4 == 0) soft else fine; var x = 0f; p.moveTo(0f, y); val lift = 0.004f + 0.006f * r.nextFloat(); while (x < 1f) { val n = x + 0.05f; val m = x + 0.025f; fun bend(q: Float) = y + lift * sin(q * 9 + i * 0.7f + b) + (if (eye) (y - ey) * 0.5f * kotlin.math.exp(-((q - ex) * (q - ex)) * 160) else 0f)
            p.quadraticTo(m, bend(m), n, bend(n)); x = n } }
        if (eye) for (q in 1..2) { val w = 0.012f * q; val z = 0.004f * q; eyes.addOval(androidx.compose.ui.geometry.Rect(ex - w, ey - z, ex + w, ey + z)) } } } }
@Composable internal fun Plain(top: Color, low: Color) { val b = remember(top, low) { Brush.verticalGradient(listOf(top, low)) }; Canvas(Modifier.fillMaxSize()) { drawRect(b) } }
/** Paper with a soft fleck, for cut-out shapes. */
@Composable internal fun Paper(color: Color, fleck: Color) { val k = rememberKit(); val dots = remember { val r = Random(6); FloatArray(3 * 260) { r.nextFloat() } }
    Canvas(Modifier.fillMaxSize()) { drawRect(color); for (i in 0 until 260) drawCircle(fleck, (0.5f + dots[3 * i + 2] * 1.3f) * k.d, Offset(dots[3 * i] * size.width, dots[3 * i + 1] * size.height)) } }
/** Smallest scale at which a circle of radius [r] units fits a box, with [pad] pixels free. */
internal fun fit(size: Size, r: Double, pad: Float) = ((min(size.width, size.height) / 2 - pad) / r).toFloat()
