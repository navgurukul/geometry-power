package org.navgurukul.geometry.g25

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Scene
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Three colours mean the same thing in every scene: orange from the centre out, teal right across, rose along the rim. */
internal object Hue {
    val ink = Color(0xFF2B1D22); val cream = Color(0xFFFFF6E6); val deep = Color(0xFF7E3CBE)
    val spoke = Color(0xFFB84300); val spokeLight = Color(0xFFFFB45E)
    val across = Color(0xFF00706A); val acrossLight = Color(0xFF6FE6D6)
    val rim = Color(0xFFB3125E); val rimLight = Color(0xFFFF9DC4)
    val night = Color(0xFF1A1738); val dusk = Color(0xFF3A2450)
    val go = Color(0xFFC2410C)
    val flame = Color(0xFFFF8A1F); val ember = Color(0xFFE2470F); val gold = Color(0xFFFFD36B)
    val cold = Color(0xFF9CC9FF); val hot = Color(0xFFFF6B4A)
    val wood = Color(0xFF8A5A34); val woodDark = Color(0xFF5B381F); val woodLight = Color(0xFFC08A55)
}

/** Units on the screen: where the origin lies, and how many pixels a unit takes. y goes up. Cheap: make it while drawing. */
internal class V(val o: Offset, val u: Float) {
    fun at(p: P) = Offset((o.x + p.x * u).toFloat(), (o.y - p.y * u).toFloat())
    fun at(x: Double, y: Double) = Offset((o.x + x * u).toFloat(), (o.y - y * u).toFloat())
    fun back(q: Offset) = P((q.x - o.x) / u.toDouble(), (o.y - q.y) / u.toDouble())
    fun px(d: Double) = (d * u).toFloat()
}
internal fun Offset.toward(deg: Double, r: Float) = Offset((x + r * cos(deg * PI / 180)).toFloat(), (y - r * sin(deg * PI / 180)).toFloat())
internal fun mix(a: Offset, b: Offset, k: Float) = a + (b - a) * k
internal fun Path.lay(v: V, ps: List<P>, close: Boolean = true) { rewind(); ps.forEachIndexed { i, p -> val q = v.at(p); if (i == 0) moveTo(q.x, q.y) else lineTo(q.x, q.y) }; if (close) close() }

/** Pens and paths that a scene keeps, so that nothing new is made for each picture. */
internal class Kit25(val d: Float, val set: GeoSetter) {
    val path = Path(); val other = Path()
    fun pen(dp: Float) = pens.getOrPut(dp) { Stroke(dp * d, cap = StrokeCap.Round, join = StrokeJoin.Round) }
    fun flat(dp: Float) = flats.getOrPut(dp) { Stroke(dp * d, cap = StrokeCap.Butt, join = StrokeJoin.Miter) }
    private val pens = HashMap<Float, Stroke>(); private val flats = HashMap<Float, Stroke>()
    val dash = PathEffect.dashPathEffect(floatArrayOf(7 * d, 6 * d)); val dots = PathEffect.dashPathEffect(floatArrayOf(0.1f, 9 * d))
    val dashed = Stroke(2f * d, cap = StrokeCap.Round, pathEffect = dash)
}
@Composable internal fun rememberKit(): Kit25 { val set = rememberGeo(); val d = LocalDensity.current.density; return remember(set, d) { Kit25(d, set) } }

/** Words on a small card, its middle at [at], kept inside the drawing. */
internal fun DrawScope.tag(k: Kit25, text: String, at: Offset, ink: Color = Hue.ink, size: Float = 15f, card: Color = Hue.cream, edge: Color? = null) {
    val b = k.set.set(text, display(size.sp, ink)); val px = 7 * k.d; val py = 4.5f * k.d; val w = b.w + 2 * px; val h = b.h + 2 * py; val m = 3 * k.d
    val x = (at.x - w / 2).coerceIn(m, maxOf(m, this.size.width - w - m)); val y = (at.y - h / 2).coerceIn(m, maxOf(m, this.size.height - h - m)); val r = CornerRadius(8 * k.d)
    if (card.alpha > 0) { drawRoundRect(Color.Black.copy(alpha = 0.16f), Offset(x, y + 1.5f * k.d), Size(w, h), r); drawRoundRect(card, Offset(x, y), Size(w, h), r) }
    if (edge != null) drawRoundRect(edge, Offset(x, y), Size(w, h), r, style = k.flat(1.5f)); b.draw(this, Offset(x + px, y + py)) }
/** How wide such a card is, in pixels. */
internal fun wide(k: Kit25, text: String, size: Float = 15f) = k.set.set(text, display(size.sp, Hue.ink)).w + 14 * k.d

/** A piece of rim: from [from] degrees, [by] degrees anticlockwise. */
internal fun DrawScope.bow(c: Offset, r: Float, from: Double, by: Double, color: Color, pen: Stroke) = drawArc(color, -from.toFloat(), -by.toFloat(), false, c - Offset(r, r), Size(2 * r, 2 * r), style = pen)

// ---------------------------------------------------------------- people, seen from above

internal class Who(val name: String, val girl: Boolean, val cloth: Color, val stripe: Color, val skin: Color, val hair: Int) { val her get() = if (girl) "her" else "him"; val she get() = if (girl) "she" else "he" }
internal object People {
    private val cloths = listOf(Color(0xFFE8A21C) to Color(0xFFB4491A), Color(0xFF1F9C93) to Color(0xFFF4E2B8), Color(0xFFD9427A) to Color(0xFFFFD0A6), Color(0xFF7DA83A) to Color(0xFF3E6420), Color(0xFF5E86D8) to Color(0xFFDCE8FF), Color(0xFFB66BD0) to Color(0xFF5E2B78), Color(0xFFE46A3B) to Color(0xFFFFE2B0), Color(0xFFEFE3CF) to Color(0xFFC0392B))
    private val skins = listOf(Color(0xFFC68A5E), Color(0xFFA66A42), Color(0xFFDDA77B), Color(0xFF8A5434))
    fun some(rng: Random, n: Int): List<Who> { val names = World.NAMES.shuffled(rng); val from = rng.nextInt(cloths.size); return List(n) { i -> val name = names[i % names.size]; val c = cloths[(from + i * 3) % cloths.size]; Who(name, girl(name), c.first, c.second, skins[rng.nextInt(skins.size)], rng.nextInt(4)) } }
    private fun girl(name: String) = Scene(org.navgurukul.geometry.core.learn.Life.FARM, name, "", "", "", "", "", "", "", 1..2, 1..2).girl
}

/**
 * Somebody sitting wrapped in a blanket, seen from above, turned to [face] (degrees, where they look). [r]: how big, from the middle to a shoulder.
 * Cold ones shake and draw their arms in, hot ones lean away and drip, the others hold out their hands. [t] moves them; 0 stands still.
 */
internal fun DrawScope.sitter(k: Kit25, c: Offset, r: Float, face: Double, who: Who, feel: Feel?, t: Float = 0f, dim: Float = 0f, lift: Float = 0f) {
    val shake = if (feel == Feel.COLD && t > 0f) sin(t * 46f) * 0.05f * r else 0f; val lean = if (feel == Feel.HOT) -0.14f * r else 0f
    val cloth = if (feel == Feel.COLD) lerp(who.cloth, Color(0xFF6F8FC0), 0.35f) else if (feel == Feel.HOT) lerp(who.cloth, Color(0xFFFF7A4A), 0.18f) else who.cloth; fun dark(c: Color) = if (dim > 0f) lerp(c, Hue.night, dim) else c
    drawOval(Color.Black.copy(alpha = 0.30f), c.toward(face + 180, r * (0.34f + lift * 0.5f)) - Offset(r * 1.02f, r * 0.98f), Size(r * 2.04f, r * 1.96f))
    rotate((-face).toFloat(), c) { translate(c.x + lean + shake * 0.4f, c.y + shake) { // here x runs towards the fire
        val out = if (feel == Feel.FINE) 1f + (if (t > 0f) 0.04f * sin(t * 2.2f) else 0f) else 0f
        if (out > 0f) for (s in SIDES) { drawLine(dark(cloth), Offset(0.10f * r, s * 0.62f * r), Offset(0.74f * r * out, s * 0.42f * r), 0.34f * r, StrokeCap.Round); drawCircle(dark(who.skin), 0.17f * r, Offset(0.92f * r * out, s * 0.36f * r)) }
        val wide = if (feel == Feel.COLD) 0.84f else 1f
        drawOval(dark(lerp(cloth, Color.Black, 0.25f)), Offset(-0.78f * r, -wide * r), Size(1.42f * r, 2 * wide * r)); drawOval(dark(cloth), Offset(-0.70f * r, -wide * r * 0.95f), Size(1.32f * r, 1.90f * wide * r))
        for (s in SIDES) drawArc(dark(who.stripe), if (s > 0) 40f else -100f, 60f, false, Offset(-0.52f * r, -wide * r * 0.74f), Size(0.98f * r, 1.48f * wide * r), style = k.pen(if (r > 14 * k.d) 2.4f else 1.4f))
        drawCircle(dark(who.skin), 0.46f * r, Offset(0.20f * r, 0f)); drawCircle(dark(lerp(who.skin, Color.Black, 0.12f)), 0.09f * r, Offset(0.66f * r, 0f))
        val hair = dark(HAIR); drawCircle(hair, 0.46f * r, Offset(0.06f * r, 0f))
        when (who.hair) { 0 -> drawCircle(hair, 0.22f * r, Offset(-0.50f * r, 0f)); 1 -> { drawCircle(dark(who.stripe), 0.42f * r, Offset(0.04f * r, 0f)); drawCircle(dark(lerp(who.stripe, Color.Black, 0.18f)), 0.42f * r, Offset(0.04f * r, 0f), style = k.pen(1.2f)); drawCircle(dark(lerp(who.stripe, Color.White, 0.4f)), 0.09f * r, Offset(0.04f * r, 0f)) }; 2 -> for (s in SIDES) drawCircle(hair, 0.18f * r, Offset(-0.18f * r, s * 0.46f * r)); else -> {} } } }
    if (feel == Feel.COLD) for (s in SIDES) for (i in 0..1) { val a = c.toward(face + s * (78 + i * 26), r * (1.18f + 0.05f * i)); shiver(k, a, r * 0.42f, face + s * (78 + i * 26)) }
    if (feel == Feel.HOT) for (i in 0..2) { val go = if (t > 0f) (t * 0.9f + i / 3f) % 1f else 0.35f + 0.1f * i; val a = c.toward(face + 180 + (i - 1) * 52, r * (0.95f + 0.7f * go)); drop(k, a, r * 0.21f * (1 - 0.4f * go), face + 180 + (i - 1) * 52, Color(0xFFBFE6FF).copy(alpha = 1f - go * 0.55f)) }
}
private val SIDES = floatArrayOf(-1f, 1f); private val HAIR = Color(0xFF241A1E)
/** A small zigzag: somebody shakes with cold. */
private fun DrawScope.shiver(k: Kit25, at: Offset, l: Float, deg: Double) { val p = k.path; p.rewind(); val a = (deg + 90) * PI / 180; val u = Offset(cos(a).toFloat(), -sin(a).toFloat()); val n = Offset(u.y, -u.x)
    for (i in 0..4) { val q = at + u * (l * (i / 4f - 0.5f) * 2) + n * (if (i % 2 == 0) l * 0.28f else -l * 0.28f); if (i == 0) p.moveTo(q.x, q.y) else p.lineTo(q.x, q.y) }; drawPath(p, Hue.cold, style = k.pen(if (l > 6 * k.d) 2f else 1.3f)) }
/** A drop of sweat, its tip pointing back along [deg]. */
internal fun DrawScope.drop(k: Kit25, at: Offset, r: Float, deg: Double, color: Color) { val tip = at.toward(deg + 180, r * 2f); val a = at.toward(deg + 90, r * 0.9f); val b = at.toward(deg - 90, r * 0.9f); val p = k.path; p.rewind(); p.moveTo(tip.x, tip.y); p.lineTo(a.x, a.y); p.lineTo(b.x, b.y); p.close(); drawPath(p, color); drawCircle(color, r, at) }

/** A fire from above, [r] across its stones' ring from the middle. [big] makes the flames larger. */
internal fun DrawScope.fire(k: Kit25, c: Offset, r: Float, t: Float, big: Float = 1f, lit: Boolean = true) {
    for (i in 0 until 9) { val a = i * 40.0 + 11; val q = c.toward(a, r); drawCircle(Color(0xFF3A3340), r * 0.30f, q + Offset(0f, r * 0.06f)); drawCircle(if (i % 2 == 0) Color(0xFF7D7480) else Color(0xFF968C94), r * 0.27f, q) }
    drawCircle(Color(0xFF2A1A1A), r * 0.86f, c)
    for (i in 0 until 3) { val a = 20.0 + i * 60; drawLine(Hue.woodDark, c.toward(a, r * 0.78f), c.toward(a + 180, r * 0.78f), r * 0.25f, StrokeCap.Round); drawLine(Hue.wood, c.toward(a, r * 0.72f), c.toward(a + 180, r * 0.72f), r * 0.13f, StrokeCap.Round) }
    if (!lit) { for (i in 0 until 5) drawCircle(Color(0xFFB5482A).copy(alpha = 0.7f), r * 0.10f, c.toward(i * 72.0, r * 0.3f)); return }
    for (layer in 0..2) { val size = r * big * (if (layer == 0) 0.98f else if (layer == 1) 0.70f else 0.40f); val col = if (layer == 0) Hue.ember else if (layer == 1) Hue.flame else Hue.gold; val p = k.path; p.rewind(); val n = 7
        for (i in 0 until n) { val a = i * 360.0 / n + layer * 22 + 9 * sin(t * (1.6f + layer * 0.5f)); val f = size * (0.86f + 0.17f * sin(t * (6.1f + layer) + i * 2.1f)); val tip = c.toward(a, f); val side = c.toward(a + 180.0 / n, size * 0.52f); val before = c.toward(a - 180.0 / n, size * 0.52f)
            if (i == 0) p.moveTo(before.x, before.y); val m1 = c.toward(a - 13, size * 0.72f); val m2 = c.toward(a + 9, size * 0.72f); p.quadraticTo(m1.x, m1.y, tip.x, tip.y); p.quadraticTo(m2.x, m2.y, side.x, side.y) }; p.close(); drawPath(p, col) }
    drawCircle(Color(0xFFFFF3C4), r * 0.16f * big, c) }

/** Cold ground at night, with what the fire lights. The light has no edge, so it shows no ring. */
internal class Glow(val at: Offset, r: Float, size: Size) {
    val ground = Brush.verticalGradient(listOf(Hue.night, Color(0xFF241C46)), 0f, size.height)
    val light = Brush.radialGradient(0f to Color(0xFFFFA24A).copy(alpha = 0.62f), 0.22f to Color(0xFFE0703A).copy(alpha = 0.42f), 0.55f to Color(0xFF8A3E55).copy(alpha = 0.24f), 1f to Color.Transparent, center = at, radius = r)
}
private class Speck(val x: Float, val y: Float, val r: Float, val kind: Int)
private val SPECKS = Random(25).let { r -> List(64) { Speck(r.nextFloat(), r.nextFloat(), 1f + r.nextFloat() * 2.2f, r.nextInt(5)) } }
internal fun DrawScope.nightGround(k: Kit25, g: Glow, lit: Float = 1f) { drawRect(g.ground)
    for (s in SPECKS) { val q = Offset(s.x * size.width, s.y * size.height); if (s.kind < 3) drawOval(Color(0xFF6B5B86).copy(alpha = 0.30f), q, Size(s.r * 2.6f * k.d, s.r * 1.6f * k.d)) else for (i in -1..1) drawLine(Color(0xFF4F7A6A).copy(alpha = 0.40f), q, q + Offset(i * 2.6f * k.d, -(5 + s.r) * k.d), 1.3f * k.d, StrokeCap.Round) }
    if (lit > 0f) drawRect(g.light, alpha = lit) }

// ---------------------------------------------------------------- wheels, ground, bangles

/** A wheel from the side, turned by [deg] clockwise. The rose dot on its rim is the mark; it starts at the bottom. */
internal fun DrawScope.wheel(k: Kit25, c: Offset, r: Float, deg: Double, tyre: Color = Color(0xFF3B3440), face: Color = Color(0xFFF7E7C6), spokes: Color = Color(0xFFB07A3E), mark: Boolean = true) {
    val w = (r * 0.13f).coerceIn(3 * k.d, 11 * k.d); drawCircle(face, r - w / 2, c); drawCircle(tyre, r - w / 2, c, style = Stroke(w))
    for (i in 0 until 8) { val a = i * 45.0 - deg; drawLine(spokes, c.toward(a, r * 0.12f), c.toward(a, r - w), (r * 0.05f).coerceIn(1.2f * k.d, 4 * k.d), StrokeCap.Round) }
    drawCircle(spokes, r * 0.15f, c); drawCircle(tyre, r * 0.06f, c)
    if (mark) { val m = c.toward(-90 - deg, r - w / 2); drawCircle(Color.White, w * 0.95f, m); drawCircle(Hue.rim, w * 0.72f, m) } }

/** A small flag stuck in the ground at [foot]. */
internal fun DrawScope.flag(k: Kit25, foot: Offset, high: Float, color: Color) { drawLine(Hue.woodDark, foot, foot - Offset(0f, high), 2.6f * k.d, StrokeCap.Round); val p = k.path; p.rewind(); p.moveTo(foot.x, foot.y - high); p.lineTo(foot.x + high * 0.55f, foot.y - high * 0.82f); p.lineTo(foot.x, foot.y - high * 0.62f); p.close(); drawPath(p, color) }

/** A length laid out: a line with a short stop at each end. */
internal fun DrawScope.span(k: Kit25, a: Offset, b: Offset, color: Color, dp: Float = 3f) { drawLine(color, a, b, dp * k.d, StrokeCap.Round); val l = (b - a).getDistance(); if (l < 1f) return; val n = Offset(-(b - a).y, (b - a).x) / l * (5 * k.d); drawLine(color, a - n, a + n, dp * k.d * 0.8f, StrokeCap.Round); drawLine(color, b - n, b + n, dp * k.d * 0.8f, StrokeCap.Round) }

/** A round wooden table, pond or plate for questions: a face with a fine rim. */
internal fun DrawScope.disc(k: Kit25, c: Offset, r: Float, face: Color, rim: Color, dp: Float = 3.5f) { drawCircle(Color.Black.copy(alpha = 0.10f), r, c + Offset(0f, 3 * k.d)); drawCircle(face, r, c); drawCircle(rim, r, c, style = k.flat(dp)) }

/** A round of soft bread. */
internal fun DrawScope.bread(k: Kit25, c: Offset, r: Float) { drawCircle(Color.Black.copy(alpha = 0.25f), r, c + Offset(0f, 2 * k.d)); drawCircle(Color(0xFFC98A45), r, c); drawCircle(Color(0xFFF0C98A), r * 0.84f, c); for (i in 0 until 5) drawCircle(Color(0xFFB87434), r * 0.11f, c.toward(i * 76.0 + 20, r * (0.28f + 0.09f * i))) }

/** A bangle lying flat: gold with small stones. */
internal fun DrawScope.bangle(k: Kit25, c: Offset, inner: Float, thick: Float, stones: Color = Hue.rim) { val r = inner + thick / 2; drawCircle(Color.Black.copy(alpha = 0.22f), r, c + Offset(0f, 2.5f * k.d), style = Stroke(thick)); drawCircle(Color(0xFFB47A12), r, c, style = Stroke(thick)); drawCircle(Color(0xFFFFD66B), r, c, style = Stroke(thick * 0.62f)); drawCircle(Color(0xFFFFF2C2), r - thick * 0.10f, c, style = Stroke(thick * 0.18f))
    val n = (2 * PI * r / (thick * 1.9f)).toInt().coerceIn(5, 40); for (i in 0 until n) drawCircle(stones, thick * 0.17f, c.toward(i * 360.0 / n, r)) }

internal fun rect(l: Float, t: Float, r: Float, b: Float) = Rect(l, t, r, b)
/** The short way from one direction to another, −180 to 180. */
internal fun swing(from: Double, to: Double): Double { var d = (to - from) % 360; if (d > 180) d -= 360; if (d <= -180) d += 360; return d }
internal fun even(a: Double, b: Double, by: Double = 1e-6) = abs(a - b) <= by
