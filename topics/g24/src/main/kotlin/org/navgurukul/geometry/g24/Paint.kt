package org.navgurukul.geometry.g24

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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.GeoSetter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// Everything the places share: metres on the screen, cane, thread and stone, cloud, hills, people, palms, and words on small plates.

/** Metres on the screen: 0, 0 stands at [o] and one metre is [k] pixels, y going up. */
internal class Field(val o: Offset, val k: Float) {
    fun at(p: P) = Offset(o.x + (p.x * k).toFloat(), o.y - (p.y * k).toFloat())
    fun at(x: Double, y: Double) = Offset(o.x + (x * k).toFloat(), o.y - (y * k).toFloat())
    fun back(p: Offset) = P(((p.x - o.x) / k).toDouble(), ((o.y - p.y) / k).toDouble()) }

/** How far the ground is lifted off the scene's lower edge when a figure uses only [need] of its [high] pixels: a tall screen shows more land in front, not more empty sky. */
internal fun rise(high: Float, need: Float) = ((high - need) * 0.42f).coerceIn(0f, high * 0.27f)
internal fun DrawScope.dp(x: Float) = x * density
private fun unit(o: Offset): Offset { val l = o.getDistance(); return if (l < 1e-4f) Offset(1f, 0f) else o / l }
internal fun turned(o: Offset, deg: Double): Offset { val c = cos(deg * PI / 180).toFloat(); val s = sin(deg * PI / 180).toFloat(); return Offset(o.x * c - o.y * s, o.x * s + o.y * c) }

// ------------------------------------------------------------------------------------------------ words on the picture

/** Words on a small plate, its middle at [at], kept inside the drawing. Gives back where it stands. */
internal fun DrawScope.label(set: GeoSetter, text: String, at: Offset, back: Color = Hue.night, ink: Color = Color(0xFFFFF7E2), size: Int = 16): Rect { val b = set.set(text, display(size.sp, ink)); val w = max(b.w + dp(13f), dp(25f)); val h = b.h + dp(9f); val m = dp(3f)
    val x = (at.x - w / 2).coerceIn(m, max(m, this.size.width - w - m)); val y = (at.y - h / 2).coerceIn(m, max(m, this.size.height - h - m)); drawRoundRect(back, Offset(x, y), Size(w, h), CornerRadius(dp(6f))); b.draw(this, Offset(x + (w - b.w) / 2, y + (h - b.h) / 2)); return Rect(Offset(x, y), Size(w, h)) }
/** Words with nothing behind them, their middle at [at]. */
internal fun DrawScope.write(set: GeoSetter, text: String, at: Offset, ink: Color, size: Int = 16) { val b = set.set(text, display(size.sp, ink)); b.draw(this, Offset((at.x - b.w / 2).coerceIn(dp(3f), max(dp(3f), this.size.width - b.w - dp(3f))), at.y - b.h / 2)) }
/** A measure from [a] to [b] with a tick at each end, its words on a plate [off] dp to one side. */
internal fun DrawScope.gauge(set: GeoSetter, a: Offset, b: Offset, text: String, color: Color, off: Float = 0f, size: Int = 16, plate: Boolean = true) { val u = unit(b - a); val n = Offset(-u.y, u.x) * dp(off); val t = Offset(-u.y, u.x) * dp(5f); val p = a + n; val q = b + n
    drawLine(color, p, q, dp(2.4f), StrokeCap.Round); for (e in listOf(p, q)) drawLine(color, e - t, e + t, dp(2.4f), StrokeCap.Round); if (text.isNotEmpty()) { if (plate) label(set, text, (p + q) / 2f, color, Color.White, size) else write(set, text, (p + q) / 2f, color, size) } }
internal fun DrawScope.dashed(a: Offset, b: Offset, color: Color, w: Float = 2f, on: Float = 6f, off: Float = 6f) = drawLine(color, a, b, dp(w), StrokeCap.Round, dashes(on, off))
private val DASHES = HashMap<Pair<Float, Float>, PathEffect>()
/** The same few dashes again and again, so nothing new is made on each frame. */
internal fun DrawScope.dashes(on: Float, off: Float): PathEffect = DASHES.getOrPut(dp(on) to dp(off)) { PathEffect.dashPathEffect(floatArrayOf(dp(on), dp(off))) }
/** A handle that says: pull me, along [u] (or anywhere, when null). */
internal fun DrawScope.grab(o: Offset, u: Offset? = null, color: Color = Hue.red, ink: Color = Color.White, pulse: Float = 0f) { drawCircle(color.copy(alpha = 0.22f), dp(21f + 3f * pulse), o); drawCircle(Color(0xFF3A0D08), dp(14f), o); drawCircle(color, dp(12.3f), o)
    if (u != null) { val d = unit(u); val n = Offset(-d.y, d.x); val k = dp(7f); val h = dp(3.3f); val w = dp(2.2f); drawLine(ink, o - d * k, o + d * k, w, StrokeCap.Round); for (s in listOf(-1f, 1f)) for (j in listOf(-1f, 1f)) drawLine(ink, o + d * (k * s), o + d * ((k - h) * s) + n * (h * j), w, StrokeCap.Round) } }
/** The corner at [o] between level ground and a line rising [a] degrees; [left] when it rises to the left. */
internal fun DrawScope.lean(o: Offset, a: Double, r: Float, color: Color, fill: Boolean = true, left: Boolean = false, w: Float = 2.6f) { val k = dp(r); val from = if (left) 180f else 0f; val by = (if (left) a else -a).toFloat(); if (fill) drawArc(color.copy(alpha = 0.26f), from, by, true, o - Offset(k, k), Size(2 * k, 2 * k)); drawArc(color, from, by, false, o - Offset(k, k), Size(2 * k, 2 * k), style = Stroke(dp(w), cap = StrokeCap.Round)) }
/** Where the size of a lean of [a] degrees at [o] is written so that its plate touches neither line: inside the corner, and under the level line when the corner is too narrow. [r]: how many dp out at least; not [under]: further out instead, where there is no room below. */
internal fun DrawScope.leanSpot(o: Offset, a: Double, r: Float = 58f, left: Boolean = false, under: Boolean = true): Offset { val s = if (left) -1 else 1; if (a < 29.5 && under) return o + Offset(dp(r * 0.62f * s), dp(18f)); val h = a / 2; val far = max(r.toDouble(), (18 * cosD(a) + 20 * sinD(a)) / sinD(h)); val t = ((a - 35) / 25).coerceIn(0.0, 1.0)
    val x = (20 + 34 / tanD(a.coerceIn(14.0, 80.0))) * (1 - t) + far * cosD(h) * t; val y = 16 * (1 - t) + far * sinD(h) * t; return o + Offset(dp(x.toFloat() * s), -dp(y.toFloat())) }

// ------------------------------------------------------------------------------------------------ cane, thread, small steps

/** A pole of cane from [a] to [b], [metres] long, with a ring at every metre and a red one at every fifth. */
internal fun DrawScope.cane(a: Offset, b: Offset, metres: Double, w: Float = 8f, rings: Boolean = true, body: Color = Hue.cane) { val u = unit(b - a); val n = Offset(-u.y, u.x); val h = dp(w); drawLine(Hue.caneDark, a, b, h + dp(2.6f), StrokeCap.Round); drawLine(body, a, b, h, StrokeCap.Round); val s = n * (h * 0.22f); drawLine(Hue.caneLit, a - s, b - s, h * 0.24f, StrokeCap.Round)
    if (rings) for (i in 1..floor(metres + 1e-6).toInt()) { val c = a + (b - a) * (i / metres); val five = i % 5 == 0; val e = n * (h * (if (five) 0.62f else 0.52f)); drawLine(if (five) Hue.caneDark else Hue.caneDark.copy(alpha = 0.75f), c - e, c + e, dp(if (five) 5.4f else 1.8f)); if (five) drawLine(Hue.red, c - e * 0.86, c + e * 0.86, dp(3.4f)) } }
/** The red loop round a pole that runs in direction [u]. */
internal fun DrawScope.loop(o: Offset, u: Offset, held: Boolean = false, pulse: Float = 0f) { val d = unit(u); val n = Offset(-d.y, d.x); drawCircle(Hue.red.copy(alpha = 0.20f + 0.08f * pulse), dp(if (held) 25f else 19f + 3f * pulse), o); val e = n * dp(9f); drawLine(Color(0xFF5E0F0A), o - e, o + e, dp(12f), StrokeCap.Round); drawLine(Hue.red, o - e, o + e, dp(8.6f), StrokeCap.Round); for (s in listOf(-1f, 1f)) drawLine(Color(0xFFFF9C8C), o - e * 0.8f + d * dp(1.8f * s), o + e * 0.8f + d * dp(1.8f * s), dp(1.2f), StrokeCap.Round) }
/** A thread down from [o], [long] pixels, a stone at its end, swung [turn] degrees aside. Gives back the stone's place. */
internal fun DrawScope.thread(o: Offset, long: Float, turn: Double = 0.0, color: Color = Hue.up, stone: Boolean = true, w: Float = 2.6f, dash: Boolean = false): Offset { val e = o + turned(Offset(0f, long), turn); if (dash) dashed(o, e, color, w) else drawLine(color, o, e, dp(w), StrokeCap.Round); if (stone) stone(e); return e }
internal fun DrawScope.stone(e: Offset) { val c = e - Offset(0f, dp(5f)); drawOval(Color(0xFF39434C), c - Offset(dp(9.2f), dp(6.2f)), Size(dp(18.4f), dp(12.4f))); drawOval(Hue.stone, c - Offset(dp(7.6f), dp(4.8f)), Size(dp(15.2f), dp(9.6f))); drawOval(Color(0xFFA7B1B9), c - Offset(dp(4.8f), dp(3.8f)), Size(dp(6.4f), dp(2.8f))) }
/** Thread that is too long for its place: it lies in a heap at [e]. [more] is how many metres of it lie there. */
internal fun DrawScope.heap(path: Path, e: Offset, more: Double, color: Color) { val n = (6 + more * 3).toInt().coerceAtMost(40); val wide = dp((9 + 2.4f * more.toFloat()).coerceAtMost(34f)); path.again(n * 2, false) { val t = it / (n * 2f - 1); Offset(e.x + wide * sin(it * 1.35f) * (1 - 0.35f * t), e.y - dp(2f) - dp(9f) * t * (0.55f + 0.45f * abs(cos(it * 0.9f)))) }; drawPath(path, color, style = Stroke(dp(2.6f), cap = StrokeCap.Round, join = StrokeJoin.Round)) }
/** The small step of the metre from [i] to i + 1 of a pole leaning [a]: along, then up. [grow] from 0 to 1 while it clicks in. */
internal fun DrawScope.step(path: Path, f: Field, a: Double, i: Int, grow: Float = 1f, alpha: Float = 1f, lit: Boolean = false, dark: Boolean = false) { val p = f.at(i * cosD(a), i * sinD(a)); val x = Offset((cosD(a) * f.k).toFloat(), 0f) * grow; val y = Offset(0f, -(sinD(a) * f.k).toFloat()) * grow
    path.rewind(); path.moveTo(p.x, p.y); path.lineTo(p.x + x.x, p.y); path.lineTo(p.x + x.x, p.y + y.y); path.close(); drawPath(path, (if (lit) Color(0xFFFFE07A) else Color(0xFFFFF3C4)).copy(alpha = (if (dark) 0.35f else 0.85f) * alpha)); drawLine((if (dark) Hue.alongLit else Hue.along).copy(alpha = alpha), p, p + x, dp(2.4f), StrokeCap.Round); drawLine((if (dark) Hue.upLit else Hue.up).copy(alpha = alpha), p + x, p + x + y, dp(2.4f), StrokeCap.Round) }

// ------------------------------------------------------------------------------------------------ cloud and hills

private val PUFF = Brush.radialGradient(0f to Color.White, 0.58f to Color.White, 0.80f to Color.White.copy(alpha = 0.55f), 1f to Color.White.copy(alpha = 0f), center = Offset.Zero, radius = 100f)
private val SHADE = Brush.radialGradient(0f to Color(0xFFD3DEE6), 0.6f to Color(0xFFD9E3EA), 1f to Color(0x00D9E3EA), center = Offset.Zero, radius = 100f)
/** One soft puff of cloud, [r] pixels round. */
internal fun DrawScope.puff(o: Offset, r: Float, alpha: Float = 1f, shade: Boolean = false) { if (alpha <= 0.01f || r < 1f) return; withTransform({ translate(o.x, o.y); scale(r / 100, r / 100, Offset.Zero) }) { drawCircle(if (shade) SHADE else PUFF, 100f, Offset.Zero, alpha.coerceAtMost(1f)) } }
/** A cloud of a few puffs, [w] pixels wide. */
internal fun DrawScope.cloud(o: Offset, w: Float, alpha: Float = 1f) { puff(o + Offset(0f, w * 0.07f), w * 0.40f, alpha * 0.8f, true); puff(o + Offset(-w * 0.27f, w * 0.05f), w * 0.22f, alpha); puff(o + Offset(w * 0.28f, w * 0.05f), w * 0.21f, alpha); puff(o + Offset(-w * 0.06f, -w * 0.05f), w * 0.29f, alpha); puff(o + Offset(w * 0.13f, -w * 0.02f), w * 0.25f, alpha) }
/** Cloud that lies over a leaning pole from [from] metres on, for as far as [to]: nobody can see what is behind it. [thin] 0 to 1 lets it part. */
internal fun DrawScope.bank(f: Field, a: Double, from: Double, to: Double, r: Double = 2.5, alpha: Float = 1f) { var i = 0; var d = from + r * 0.62; while (d <= to + r) { val o = f.at(d * cosD(a) + (if (i % 2 == 0) 0.5 else -0.4), d * sinD(a) + (if (i % 3 == 0) 0.4 else -0.5)); puff(o + Offset(0f, dp(9f)), (r * 1.06 * f.k).toFloat(), alpha, true); d += r * 0.55; i++ }
    i = 0; d = from + r * 0.62; while (d <= to + r) { val o = f.at(d * cosD(a) + (if (i % 2 == 0) 0.5 else -0.4), d * sinD(a) + (if (i % 3 == 0) 0.4 else -0.5)); puff(o, (r * (if (i % 2 == 0) 1.0 else 0.9) * f.k).toFloat(), alpha); d += r * 0.55; i++ } }
/** Cloud over everything further than [from] metres from the pole's foot, whatever its lean. */
internal fun DrawScope.fog(f: Field, from: Double, to: Double, alpha: Float = 1f) { for (pass in 0..1) { var d = from + 1.6; var row = 0; while (d < to + 2) { val n = (d * 1.75 / 2.3).toInt() + 2; for (j in -1..n) { val low = asinD((1.7 / d).coerceAtMost(0.9)); val a = low + (j + 1) * (96.0 - low) / (n + 1) + (if (row % 2 == 0) 0 else 5); val r = 1.95 + 0.25 * ((j * 7 + row * 3) % 3); val o = f.at(d * cosD(a), d * sinD(a)); if (pass == 0) puff(o + Offset(0f, dp(8f)), ((r + 0.15) * f.k).toFloat(), alpha, true) else puff(o, (r * f.k).toFloat(), alpha) }; d += 1.75; row++ } } }

/** Cloud over the whole scene, down to [to] pixels: row upon row of puffs, each with a soft shade round its head. */
internal fun DrawScope.cover(alpha: Float, to: Float = size.height, slide: Float = 0f) { if (alpha <= 0.01f) return; val r = dp(48f); val rows = (to / (r * 0.82f)).toInt().coerceAtLeast(1); for (i in 0..rows) { val y = to * i / rows - r * 0.35f; for (pass in 0..1) { var x = -r + (if (i % 2 == 0) 0f else r * 0.55f) + (if (i % 2 == 0) slide else -slide); var j = i * 5; while (x < size.width + r) { val k = 0.86f + 0.28f * ((j * 37 % 10) / 10f); val o = Offset(x, y + dp(9f) * ((j * 53 % 10) / 10f)); if (pass == 0) puff(o - Offset(0f, dp(4f)), r * k * 1.16f, alpha, true) else puff(o, r * k * 1.06f, alpha); x += r * 1.1f; j++ } } }
    if (alpha > 0.6f) for ((x, y, s) in listOf(Triple(0.30f, 0.42f, 1f), Triple(0.42f, 0.36f, 0.8f), Triple(0.52f, 0.45f, 0.9f), Triple(0.72f, 0.58f, 0.7f))) { val o = Offset(size.width * x + slide, to * y); for (d in listOf(-1f, 1f)) drawLine(Color(0xFF7D99A6).copy(alpha = alpha), o, o + Offset(dp(9f) * s * d, -dp(4f) * s), dp(2f), StrokeCap.Round) } }

/** The green hills behind a pole, worked out once for each size. [ground]: where the level grass begins. */
internal class Hills(area: Size, private val ground: Float, private val den: Float, seed: Int = 3) {
    private val r = kotlin.random.Random(seed); private val w = area.width
    private fun ridge(base: Float, rough: Float, humps: Int) = Path().apply { val s = w / humps; var y = base - rough * r.nextFloat(); moveTo(-4f, ground + 2); lineTo(-4f, y); for (i in 0 until humps) { val z = base - rough * (0.15f + r.nextFloat()); cubicTo(s * i + s * 0.4f, y - rough * 0.25f, s * i + s * 0.55f, z + rough * 0.1f, s * (i + 1) + 4, z); y = z }; lineTo(w + 4, ground + 2); close() }
    private val high = min(ground, area.height)
    val layers = listOf(ridge(ground - high * 0.34f, high * 0.20f, 3) to Color(0xFF9DBFC6), ridge(ground - high * 0.20f, high * 0.13f, 4) to Color(0xFF7DB09E), ridge(ground - high * 0.08f, high * 0.09f, 3) to Color(0xFF5F9F74))
    private val blades = List((w / (13 * den)).toInt()) { Offset((it + r.nextFloat()) * 13 * den, (3 + 9 * r.nextFloat()) * den) }
    /** Rows of tea bushes on the terraces in front, nearer rows taller. */
    private val tea = buildList { var y = ground + 26 * den; var tall = 13 * den; var i = 0; while (y < area.height + tall && i < 9) { val wide = tall * 2.1f; val p = Path(); var x = -wide * (if (i % 2 == 0) 0.2f else 0.7f); p.moveTo(x, area.height + 4); p.lineTo(x, y + tall * 0.4f); while (x < w + wide) { val k = 0.75f + 0.5f * r.nextFloat(); p.cubicTo(x + wide * 0.08f, y - tall * 0.42f * k, x + wide * 0.92f, y - tall * 0.42f * k, x + wide, y + tall * 0.4f); x += wide }; p.lineTo(x, area.height + 4); p.close(); add(p to lerp(Color(0xFF4F9A4F), Color(0xFF2F6B3B), (i / 5f).coerceAtMost(1f))); y += tall * 1.25f; tall *= 1.22f; i++ } }
    fun draw(s: DrawScope, time: Float = 0f) = with(s) { val drift = (time * dp(3.2f)) % (w * 1.5f); cloud(Offset((w * 0.24f + drift * 0.4f) % (w * 1.3f), ground - high * 0.80f), w * 0.34f, 0.5f); cloud(Offset((w * 0.86f + drift * 0.25f) % (w * 1.3f), ground - high * 0.62f), w * 0.26f, 0.4f)
        drawPath(layers[0].first, layers[0].second)
        puff(Offset(w * 0.20f + drift * 0.5f, ground - high * 0.24f), w * 0.20f, 0.55f); puff(Offset(w * 0.78f, ground - high * 0.13f), w * 0.18f, 0.7f); drawPath(layers[1].first, layers[1].second); puff(Offset(w * 0.45f + drift * 0.3f, ground - high * 0.08f), w * 0.22f, 0.45f); puff(Offset(w * 0.12f, ground - high * 0.05f), w * 0.16f, 0.4f); drawPath(layers[2].first, layers[2].second) }
    /** The level grass the pole stands on, down to the edge of the scene. */
    fun grass(s: DrawScope) = with(s) { drawRect(Color(0xFF3E7D46), Offset(0f, ground), Size(size.width, max(0f, size.height - ground) + 1)); drawRect(Color(0xFF6DB45B), Offset(0f, ground), Size(size.width, dp(4f))); for (b in blades) { drawLine(Color(0xFF6DB45B), Offset(b.x, ground + dp(1f)), Offset(b.x + dp(2.4f), ground - b.y * 0.55f), dp(1.8f), StrokeCap.Round); drawLine(Color(0xFF59A152), Offset(b.x, ground + b.y + dp(8f)), Offset(b.x + dp(2f), ground + b.y + dp(3f)), dp(1.6f), StrokeCap.Round) }; for ((p, c) in tea) { drawPath(p, c); drawPath(p, Color(0x3FD9F2A0), style = Stroke(dp(1.6f))) } }
}

// ------------------------------------------------------------------------------------------------ people, palms

/** Someone standing at [foot], eyes [eye] pixels up, looking right ([way] 1) or left (−1), under a rain shield of cane when [shield]. */
internal fun DrawScope.person(path: Path, foot: Offset, eye: Float, way: Float = 1f, cloth: Color = Color(0xFFB9304F), shield: Boolean = true, hair: Boolean = true, up: Double = 0.0) { val s = eye; fun p(x: Float, y: Float) = Offset(foot.x + way * x * s, foot.y - y * s)
val skin = Color(0xFF9A5B36)
    if (shield) { path.rewind(); val a = p(-0.10f, 1.30f); path.moveTo(a.x, a.y); p(-0.62f, 1.10f).let { b -> p(-0.42f, 0.34f).let { path.quadraticTo(b.x, b.y, it.x, it.y) } }; p(-0.16f, 0.62f).let { b -> p(-0.05f, 1.02f).let { path.quadraticTo(b.x, b.y, it.x, it.y) } }; p(0.24f, 1.12f).let { b -> path.quadraticTo(b.x, b.y, a.x, a.y) }; path.close(); drawPath(path, Color(0xFFC79A45)); drawPath(path, Hue.caneDark, style = Stroke(max(dp(1f), s * 0.025f), join = StrokeJoin.Round)); drawLine(Hue.caneDark.copy(alpha = 0.6f), p(-0.10f, 1.28f), p(-0.40f, 0.40f), max(1f, s * 0.018f)) }
    drawLine(Color(0xFF2E2740), p(-0.06f, 0.42f), p(-0.08f, 0.02f), s * 0.11f, StrokeCap.Round); drawLine(Color(0xFF2E2740), p(0.05f, 0.42f), p(0.07f, 0.02f), s * 0.11f, StrokeCap.Round)
    path.rewind(); listOf(p(-0.13f, 0.80f), p(0.12f, 0.80f), p(0.18f, 0.32f), p(-0.19f, 0.32f)).forEachIndexed { i, o -> if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }; path.close(); drawPath(path, cloth); drawPath(path, cloth, style = Stroke(s * 0.07f, join = StrokeJoin.Round))
    val u = turned(Offset(s * 0.34f * way, 0f), -up * way); drawLine(skin, p(0.06f, 0.74f), p(0.06f, 0.74f) + u, s * 0.075f, StrokeCap.Round)
    val head = p(-0.02f, 0.975f); if (hair) drawCircle(Color(0xFF1E1512), s * 0.135f, head + Offset(-way * s * 0.025f, -s * 0.02f)); drawCircle(skin, s * 0.115f, head + Offset(way * s * 0.018f, s * 0.012f)); drawCircle(Color(0xFF1E1512), max(1f, s * 0.018f), p(0.055f, 1.0f)) }
/** A slim palm, exactly [high] pixels from its foot to the tip of its newest leaf. [sway] bends the leaves a little. */
internal fun DrawScope.palm(path: Path, foot: Offset, high: Float, sway: Float = 0f) { val crown = foot - Offset(0f, high * 0.86f); val w = (high * 0.030f).coerceIn(dp(3f), dp(9f)); drawLine(Color(0xFF5D5138), foot, crown, w + dp(2f), StrokeCap.Round); drawLine(Color(0xFFB7A683), foot, crown, w, StrokeCap.Round); var y = high * 0.05f; while (y < high * 0.74f) { drawLine(Color(0xFF7A6B4C), Offset(foot.x - w / 2, foot.y - y), Offset(foot.x + w / 2, foot.y - y), dp(1.2f)); y += high * 0.055f }
    drawLine(Color(0xFF2F7F3A), foot - Offset(0f, high * 0.76f), crown, w * 1.25f, StrokeCap.Round); val l = high * 0.26f
    fun leaf(deg: Double, k: Float, c: Color) { val d = turned(Offset(1f, 0f), -deg); val tip = crown + Offset(d.x * l * k + sway * l * 0.05f, d.y * l * k * 0.45f + l * 0.38f * k * abs(d.x)); val mid = crown + Offset(d.x * l * k * 0.55f, d.y * l * k * 0.62f - l * 0.10f); val n = l * 0.10f * k; path.rewind(); path.moveTo(crown.x, crown.y); path.quadraticTo(mid.x, mid.y - n, tip.x, tip.y); path.quadraticTo(mid.x, mid.y + n * 1.4f, crown.x, crown.y); drawPath(path, c); drawPath(path, Color(0xFF1F5F2D), style = Stroke(dp(1f))) }
    leaf(170.0, 1f, Color(0xFF3E9447)); leaf(10.0, 1f, Color(0xFF3E9447)); leaf(145.0, 0.95f, Color(0xFF4FA653)); leaf(35.0, 0.95f, Color(0xFF4FA653)); leaf(200.0, 0.8f, Color(0xFF357F3E)); leaf(-20.0, 0.8f, Color(0xFF357F3E)); leaf(120.0, 0.7f, Color(0xFF66B95F)); leaf(60.0, 0.7f, Color(0xFF66B95F))
    val top = foot - Offset(0f, high); path.rewind(); path.moveTo(crown.x - w * 0.5f, crown.y); path.quadraticTo(crown.x - w * 0.55f, crown.y - high * 0.08f, top.x, top.y); path.quadraticTo(crown.x + w * 0.75f, crown.y - high * 0.06f, crown.x + w * 0.5f, crown.y); path.close(); drawPath(path, Color(0xFF7CCB6A)); drawPath(path, Color(0xFF1F5F2D), style = Stroke(dp(1f))) }
/** Adds the outline of a far-off palm to [path]: a bent trunk and seven leaves, all in one shade. */
internal fun Path.farPalm(foot: Offset, high: Float, bend: Float) { val c = Offset(foot.x + bend, foot.y - high); val w = high * 0.018f + 1f; moveTo(foot.x - w, foot.y); quadraticTo(foot.x - w, foot.y - high * 0.55f, c.x - w * 0.6f, c.y); lineTo(c.x + w * 0.6f, c.y); quadraticTo(foot.x + w, foot.y - high * 0.55f, foot.x + w, foot.y); close(); val l = high * 0.30f
    for ((dx, dy, k) in listOf(Triple(-1f, 0.42f, 1f), Triple(1f, 0.42f, 1f), Triple(-0.95f, -0.02f, 1f), Triple(0.95f, -0.02f, 1f), Triple(-0.6f, -0.42f, 0.9f), Triple(0.6f, -0.42f, 0.9f), Triple(0.05f, -0.62f, 0.75f))) { val t = c + Offset(dx, dy) * (l * k); val m = c + Offset(dx * 0.55f, min(dy, 0f) * 0.7f - 0.24f) * (l * k); val n = l * 0.10f; moveTo(c.x, c.y); quadraticTo(m.x, m.y - n * 0.4f, t.x, t.y); quadraticTo(m.x, m.y + n * 1.5f, c.x, c.y); close() } }
/** A clay pot, its mouth's middle at [o], [w] pixels wide; [full] 0 to 1. */
internal fun DrawScope.pot(path: Path, o: Offset, w: Float, full: Float = 0f) { val h = w * 0.82f; path.rewind(); path.moveTo(o.x - w * 0.30f, o.y); path.cubicTo(o.x - w * 0.66f, o.y + h * 0.35f, o.x - w * 0.48f, o.y + h, o.x - w * 0.16f, o.y + h); path.lineTo(o.x + w * 0.16f, o.y + h); path.cubicTo(o.x + w * 0.48f, o.y + h, o.x + w * 0.66f, o.y + h * 0.35f, o.x + w * 0.30f, o.y); path.close(); drawPath(path, Color(0xFFC8643A)); drawPath(path, Color(0xFF5E2410), style = Stroke(dp(1.6f), join = StrokeJoin.Round)); drawOval(Color(0xFF5E2410), o - Offset(w * 0.36f, w * 0.085f), Size(w * 0.72f, w * 0.17f)); drawOval(if (full > 0f) lerp(Color(0xFF2A1208), Hue.water, full.coerceAtMost(1f)) else Color(0xFF2A1208), o - Offset(w * 0.29f, w * 0.055f), Size(w * 0.58f, w * 0.11f)); drawLine(Color(0x99FFC09A), o + Offset(-w * 0.36f, h * 0.32f), o + Offset(-w * 0.33f, h * 0.62f), dp(2.4f), StrokeCap.Round) }
/** A phone seen from its side, lying along [u] with its middle at [o]: its top end is the one with the lit bar. */
internal fun DrawScope.slab(o: Offset, u: Offset, long: Float, lit: Color) { val d = unit(u); val a = o - d * (long / 2); val b = o + d * (long / 2); val n = Offset(d.y, -d.x); drawLine(Color(0xFF0C1013), a, b, dp(9.5f), StrokeCap.Round); drawLine(Color(0xFF55616B), a, b, dp(6.8f), StrokeCap.Round); drawLine(lit, a + n * dp(2.6f), b + n * dp(2.6f), dp(2.4f), StrokeCap.Round); drawCircle(lit, dp(3f), b) }
