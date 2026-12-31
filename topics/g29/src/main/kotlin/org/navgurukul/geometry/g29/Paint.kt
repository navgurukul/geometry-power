package org.navgurukul.geometry.g29

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Look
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

/** Three colours mean the same in every scene: blue is the way something goes, gold the rib or spoke that held it, green the square corner between them. */
internal object Hue {
    val ink = Color(0xFF1E2A33); val card = Color(0xFFFDFEFE)
    val cloth = Color(0xFFC92A3C); val clothDark = Color(0xFFA31327); val clothLight = Color(0xFFE2505C); val panel = Color(0xFFD63A49)
    val path = Color(0xFF1668E3); val pathDark = Color(0xFF0D50B8); val pathLight = Color(0xFF8FC6FF)
    val rib = Color(0xFFFFB72B); val ribDark = Color(0xFF855000); val ribLight = Color(0xFFFFD36E)
    val square = Color(0xFF12805F); val squareDark = Color(0xFF0B6B4E); val squareLight = Color(0xFF7BE3BE); val squareWash = Color(0xFFD9F4E8)
    val lead = Color(0xFF4B4E5C); val cut = Color(0xFFB3225F); val iron = Color(0xFF2E3438); val steel = Color(0xFF8C9AA5)
}

/** The plane on the screen: [c] lies at [o], a unit takes [u] pixels, and all is turned by [turn] degrees. y goes up. Cheap: make it while drawing. */
internal class View(val o: Offset, val u: Float, val turn: Double = 0.0, val c: P = P.O) {
    private val co = cos(turn * PI / 180); private val si = sin(turn * PI / 180)
    fun at(p: P): Offset { val x = p.x - c.x; val y = p.y - c.y; return Offset((o.x + (x * co - y * si) * u).toFloat(), (o.y - (x * si + y * co) * u).toFloat()) }
    fun back(q: Offset): P { val x = (q.x - o.x) / u.toDouble(); val y = (o.y - q.y) / u.toDouble(); return P(x * co + y * si + c.x, y * co - x * si + c.y) }
    fun px(d: Double) = (d * u).toFloat()
    companion object { /** Fits [ps], turned, into [size] with [pad] pixels free. */
        fun fit(ps: List<P>, size: Size, pad: Float, turn: Double = 0.0, most: Float = Float.MAX_VALUE): View { val v = View(Offset.Zero, 1f, turn); val qs = ps.map(v::at); val l = qs.minOf { it.x }; val r = qs.maxOf { it.x }; val t = qs.minOf { it.y }; val b = qs.maxOf { it.y }
            val u = minOf((size.width - 2 * pad) / max(r - l, 1e-3f), (size.height - 2 * pad) / max(b - t, 1e-3f), most); return View(Offset(size.width / 2 - (l + r) / 2 * u, size.height / 2 - (t + b) / 2 * u), u, turn) } }
}
internal fun Offset.toward(deg: Double, r: Float) = Offset((x + r * cos(deg * PI / 180)).toFloat(), (y - r * sin(deg * PI / 180)).toFloat())
/** Direction on the screen from here to [q], anticlockwise from the right. */
internal fun Offset.dirTo(q: Offset) = norm(kotlin.math.atan2((y - q.y).toDouble(), (q.x - x).toDouble()) * 180 / PI)
internal fun mix(a: Offset, b: Offset, k: Float) = a + (b - a) * k
internal fun mix(a: P, b: P, k: Double) = a + (b - a) * k
internal fun near(a: Offset, b: Offset, px: Float) = (a - b).getDistance() <= px
internal fun easy(k: Float) = k.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
internal fun part(k: Float, from: Float, to: Float) = ((k - from) / (to - from)).coerceIn(0f, 1f)
internal fun pulse(t: Float, still: Boolean) = if (still) 0.5f else (0.5 + 0.5 * sin(t * 3.2)).toFloat()

/** How many degrees a figure through [ps] is turned to stand as this look wants. */
internal fun Look.lean(rng: Random, ps: List<P>): Double { val f = posing(ps, rng); return (f(P(1.0, 0.0)) - f(P.O)).dir }

/** Pens and paths that a scene keeps, so that nothing new is made for each picture. */
internal class Kit29(val d: Float, val set: GeoSetter) {
    val path = Path(); val other = Path()
    fun pen(dp: Float) = pens.getOrPut(dp) { Stroke(dp * d, cap = StrokeCap.Round, join = StrokeJoin.Round) }
    fun flat(dp: Float) = flats.getOrPut(dp) { Stroke(dp * d, cap = StrokeCap.Butt, join = StrokeJoin.Miter) }
    fun dashed(dp: Float) = dashes.getOrPut(dp) { Stroke(dp * d, cap = StrokeCap.Round, pathEffect = dash) }
    private val pens = HashMap<Float, Stroke>(); private val flats = HashMap<Float, Stroke>(); private val dashes = HashMap<Float, Stroke>()
    val dash: PathEffect = PathEffect.dashPathEffect(floatArrayOf(7 * d, 7 * d))
}
@Composable internal fun rememberKit(): Kit29 { val set = rememberGeo(); val d = LocalDensity.current.density; return remember(set, d) { Kit29(d, set) } }

/** Words on a small card, its middle at [at], kept inside the drawing. */
internal fun DrawScope.tag(k: Kit29, text: String, at: Offset, ink: Color = Hue.ink, size: Float = 16f, card: Color = Hue.card, edge: Color? = null) {
    val b = k.set.set(text, display(size.sp, ink)); val px = 6.5f * k.d; val py = 4.5f * k.d; val w = b.w + 2 * px; val h = b.h + 2 * py; val m = 3 * k.d
    val x = (at.x - w / 2).coerceIn(m, max(m, this.size.width - w - m)); val y = (at.y - h / 2).coerceIn(m, max(m, this.size.height - h - m)); val r = CornerRadius(8 * k.d)
    if (card.alpha > 0) { drawRoundRect(Color.Black.copy(alpha = 0.18f), Offset(x, y + 1.6f * k.d), Size(w, h), r); drawRoundRect(card, Offset(x, y), Size(w, h), r) }
    if (edge != null) drawRoundRect(edge, Offset(x, y), Size(w, h), r, style = k.flat(1.6f)); b.draw(this, Offset(x + px, y + py)) }
/** Part of a circle: from [from] degrees, [by] degrees anticlockwise. */
internal fun DrawScope.bow(c: Offset, r: Float, from: Double, by: Double, color: Color, pen: Stroke) = drawArc(color, -from.toFloat(), -by.toFloat(), false, c - Offset(r, r), Size(2 * r, 2 * r), style = pen)
internal fun DrawScope.slice(c: Offset, r: Float, from: Double, by: Double, color: Color) = drawArc(color, -from.toFloat(), -by.toFloat(), true, c - Offset(r, r), Size(2 * r, 2 * r))
internal fun DrawScope.rod(k: Kit29, a: Offset, b: Offset, color: Color, wide: Float = 3f, dash: Boolean = false) = drawLine(color, a, b, wide * k.d, StrokeCap.Round, if (dash) k.dash else null)
/** A spoke or rib: gold, with a dark edge, so that it stands out on pale things too. */
internal fun DrawScope.spoke(k: Kit29, a: Offset, b: Offset, wide: Float = 3.6f) { rod(k, a, b, Hue.ribDark, wide + 2f); rod(k, a, b, Hue.rib, wide) }
/** A corner at [at] from direction [from], [by] degrees anticlockwise: its soft inside, its edge and its size. A square one, and only that, gets a square. */
internal fun DrawScope.corner(k: Kit29, at: Offset, from: Double, by: Double, color: Color, r: Float = 28f, label: String? = null, wash: Float = 0.24f, size: Float = 16f, card: Color = Hue.card, out: Float = 0f) {
    val px = r * k.d; if (abs(by - 90) < 0.2) { val s = px * 0.66f; val a = at.toward(from, s); val c = at.toward(from + 90, s); val b = a + (c - at); val p = k.other; p.rewind(); p.moveTo(at.x, at.y); p.lineTo(a.x, a.y); p.lineTo(b.x, b.y); p.lineTo(c.x, c.y); p.close(); drawPath(p, color.copy(alpha = wash)); drawPath(p, color, style = k.pen(2.6f)) }
    else if (by > 0.5) { slice(at, px, from, by, color.copy(alpha = wash)); bow(at, px, from, by, color, k.pen(2.8f)) }
    if (label != null) tag(k, label, at.toward(from + by / 2, (out + if (by >= 100) r + 10 else max(r + 10, min(r + 24, (19 / sin(max(by, 16.0) / 2 * PI / 180)).toFloat()))) * k.d), color, size, card) }
/** The corner at [at] between two places, the short way round. */
internal fun DrawScope.between(k: Kit29, at: Offset, a: Offset, b: Offset, color: Color, r: Float = 28f, label: String? = null, wash: Float = 0.24f, size: Float = 16f, card: Color = Hue.card, out: Float = 0f) { val x = at.dirTo(a); val y = at.dirTo(b); val f = if (norm(y - x) <= 180) x else y; corner(k, at, f, norm((if (f == x) y else x) - f).let { if (it > 180) 360 - it else it }, color, r, label, wash, size, card, out) }
internal fun DrawScope.arrowHead(k: Kit29, tip: Offset, dir: Double, color: Color, long: Float = 9f, wide: Float = 3f) { val p = k.other; p.rewind(); val a = tip.toward(dir + 148, long * k.d); val b = tip.toward(dir - 148, long * k.d); p.moveTo(a.x, a.y); p.lineTo(tip.x, tip.y); p.lineTo(b.x, b.y); drawPath(p, color, style = k.pen(wide)) }
/** A small ball to hold on to. */
internal fun DrawScope.knob(k: Kit29, at: Offset, held: Boolean, t: Float, still: Boolean, color: Color = Hue.cloth) { drawCircle(color.copy(alpha = if (held) 0.32f else 0.13f + 0.12f * pulse(t, still)), 25 * k.d, at); drawCircle(Color.Black.copy(alpha = 0.22f), 14 * k.d, at + Offset(0f, 2 * k.d)); drawCircle(Color.White, 14.5f * k.d, at); drawCircle(color, 11.5f * k.d, at); for (i in -1..1) drawLine(Color.White.copy(alpha = 0.9f), at + Offset(i * 4f * k.d, -4.5f * k.d), at + Offset(i * 4f * k.d, 4.5f * k.d), 1.8f * k.d, StrokeCap.Round) }

// ---------------------------------------------------------------- small pictures on buttons

/** An arrow that goes round, ↺ when [way] is +1. */
internal fun spinIcon(way: Int, color: Color = Hue.clothDark): DrawScope.() -> Unit = { val r = size.minDimension * 0.36f; val c = center; val w = size.minDimension * 0.11f; val from = if (way > 0) 60.0 else 120.0; val by = way * 285.0
    drawArc(color, -from.toFloat(), -by.toFloat(), false, c - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(w, cap = StrokeCap.Round)); val e = c.toward(from + by, r); val dir = from + by + way * 100; val l = size.minDimension * 0.26f; for (q in listOf(145.0, -145.0)) drawLine(color, e, e.toward(dir + q, l), w, StrokeCap.Round) }
/** A ring with its rib at [a], and a path that leaves it by this idea. */
internal fun pathIcon(t: Throw, idea: Touch.Idea, color: Color = Hue.lead): DrawScope.() -> Unit = { val u = size.minDimension / 5.4f; val m = P.polar(1.0, t.a) * 0.6 + P.polar(0.75, t.dir); val v = View(center, u, c = m); val o = v.at(P.O); drawCircle(Hue.clothLight, u, o); val tip = v.at(t.tip); drawLine(Hue.rib, o, tip, u * 0.24f, StrokeCap.Round)
    val at: (Double) -> P = when (idea) { Touch.Idea.OUT -> t::out; Touch.Idea.BEND -> t::bent; Touch.Idea.BACK -> Throw(t.a, -t.way)::at; else -> t::at }; val w = u * 0.3f; var was = tip; for (i in 1..10) { val n = v.at(at(i * 0.2)); drawLine(color, was, n, w, StrokeCap.Round); was = n }; val d = v.at(at(1.9)).dirTo(was); for (q in listOf(142.0, -142.0)) drawLine(color, was, was.toward(d + q, u * 0.62f), w, StrokeCap.Round); drawCircle(Hue.path, u * 0.3f, tip) }

// ---------------------------------------------------------------- the yard after rain

/** Wet flagstones, each a little different, with the sky lying in the puddles. */
@Composable internal fun Stones(dusk: Boolean = false, puddles: Boolean = true) = Spacer(Modifier.fillMaxSize().drawWithCache {
    val r = Random(29); val d = density; val rows = ArrayList<Triple<Offset, Size, Color>>(); val lo = if (dusk) Color(0xFF9FB3C4) else Color(0xFFC0CFD5); val hi = if (dusk) Color(0xFFB1C2D0) else Color(0xFFD2DDE1); var y = -20 * d
    while (y < size.height) { val h = (62 + r.nextInt(26)) * d; var x = -r.nextInt(60) * d; while (x < size.width) { val w = (70 + r.nextInt(74)) * d; rows += Triple(Offset(x + 1.6f * d, y + 1.6f * d), Size(w - 3.2f * d, h - 3.2f * d), lerp(lo, hi, r.nextFloat())); x += w }; y += h }
    val pools = List(if (puddles) 5 else 0) { Offset(r.nextFloat() * size.width, (0.12f + 0.84f * r.nextFloat()) * size.height) to Size((70 + r.nextInt(90)) * d, (20 + r.nextInt(26)) * d) }; val seam = if (dusk) Color(0xFF8799AA) else Color(0xFFACBEC6); val c = CornerRadius(7 * d)
    onDrawBehind { drawRect(seam); for ((o, s, q) in rows) { drawRoundRect(q, o, s, c); drawLine(Color.White.copy(alpha = 0.28f), o + Offset(6 * d, 1.2f * d), o + Offset(s.width - 6 * d, 1.2f * d), 1.4f * d) }
        for ((o, s) in pools) { drawOval(Color(0xFFE6F2F7).copy(alpha = 0.55f), o - Offset(s.width / 2, s.height / 2), s); drawOval(Color.White.copy(alpha = 0.5f), o - Offset(s.width * 0.3f, s.height * 0.28f), Size(s.width * 0.42f, s.height * 0.2f)) } } })

/** An umbrella from above. Its rib tips lie on a circle [r] from the middle: that circle is what matters, so the cloth is cut round. [gold]: the rib that holds the drop we watch, always the first. */
internal fun DrawScope.umbrella(k: Kit29, c: Offset, r: Float, turn: Double, ribs: Int = 8, gold: Boolean = true, fade: Float = 1f) { val s = 360.0 / ribs; val d = k.d
    drawCircle(Color.Black.copy(alpha = 0.16f * fade), r, c + Offset(2 * d, 7 * d))
    for (i in 0 until ribs) slice(c, r, turn + i * s, s, (if (i % 2 == 0) Hue.cloth else Hue.panel).copy(alpha = fade))
    if (ribs % 2 == 1) slice(c, r, turn, s, Hue.clothLight.copy(alpha = fade))
    // Cloth sinks a little between the ribs.
    for (i in 0 until ribs) { val m = c.toward(turn + (i + 0.5) * s, r * 0.62f); drawCircle(Color.Black.copy(alpha = 0.05f * fade), r * 0.2f, m); bow(c, r * 0.80f, turn + i * s + s * 0.14, s * 0.72, Color.White.copy(alpha = 0.13f * fade), k.pen(1.6f)) }
    drawCircle(Color.White.copy(alpha = 0.85f * fade), r - 0.9f * d, c, style = k.flat(1.8f))
    for (i in 0 until ribs) { val g = gold && i == 0; val q = c.toward(turn + i * s, r); drawLine(if (g) Hue.rib else Color(0xFF7E0F1E).copy(alpha = 0.75f * fade), c, q, (if (g) 5f else 1.8f) * d, StrokeCap.Round); if (!g) drawCircle(Color(0xFFF4F7F8).copy(alpha = fade), 2.6f * d, q) }
    drawCircle(Color(0xFF5E0B17).copy(alpha = fade), 7.5f * d, c); drawCircle(Color(0xFFF4F7F8).copy(alpha = fade), 4f * d, c); if (gold) drawCircle(Hue.rib, 3f * d, c) }
/** The mark that a rib leaves on the stones when its drop goes. */
internal fun DrawScope.print(k: Kit29, c: Offset, tip: Offset, strong: Float = 1f) { rod(k, c, tip, Color(0xFF7A4A00).copy(alpha = 0.35f * strong), 5f); rod(k, c, tip, Hue.rib.copy(alpha = 0.55f + 0.45f * strong), 3f) }
internal fun DrawScope.drop(k: Kit29, at: Offset, r: Float = 7f) { val p = r * k.d; drawCircle(Color.Black.copy(alpha = 0.18f), p, at + Offset(1 * k.d, 2.5f * k.d)); drawCircle(Color.White, p + 1.4f * k.d, at); drawCircle(Hue.path, p, at); drawCircle(Color.White.copy(alpha = 0.85f), p * 0.3f, at - Offset(p * 0.3f, p * 0.35f)) }
/** The wet line on the stones, and what lies at its end. */
internal fun DrawScope.wet(k: Kit29, a: Offset, b: Offset, strong: Float = 1f, splash: Float = 0f) { rod(k, a, b, Color.White.copy(alpha = 0.55f * strong), 7f); rod(k, a, b, Hue.path.copy(alpha = 0.35f + 0.65f * strong), 4.2f); if (splash > 0) splash(k, b, splash, strong) }
internal fun DrawScope.splash(k: Kit29, at: Offset, s: Float, strong: Float = 1f) { drawCircle(Hue.path.copy(alpha = 0.22f * strong), 11 * k.d * s, at); drawCircle(Hue.path.copy(alpha = (0.9f - 0.45f * s) * strong), (6 + 10 * s) * k.d, at, style = k.flat(1.8f)); for (i in 0..5) drawCircle(Hue.path.copy(alpha = 0.7f * strong), 1.9f * k.d, at.toward(i * 60.0 + 20, 13 * k.d * s)) }
/** A pencil line on the stones. */
internal fun DrawScope.pencil(k: Kit29, ps: List<Offset>, strong: Float = 1f, color: Color = Hue.lead) { if (ps.size < 2) return; val p = k.path; p.rewind(); p.moveTo(ps[0].x, ps[0].y); for (i in 1 until ps.size) p.lineTo(ps[i].x, ps[i].y); drawPath(p, Color.White.copy(alpha = 0.55f * strong), style = k.pen(6f)); drawPath(p, color.copy(alpha = strong), style = k.dashed(3.2f)) }
/** Which way round, drawn just outside a ring. */
internal fun DrawScope.around(k: Kit29, c: Offset, r: Float, from: Double, way: Int, color: Color = Hue.clothDark, by: Double = 46.0) { bow(c, r, from, way * by, color, k.pen(3.6f)); arrowHead(k, c.toward(from + way * by, r), from + way * (by + 96), color, 10f, 3.6f) }
/** A corner of folded paper: always square. Its point is at [at], its edges run towards [from] and [from] + 90. */
internal fun DrawScope.paper(k: Kit29, at: Offset, from: Double, side: Float, up: Boolean = false, alpha: Float = 1f) { val s = side * k.d; val a = at.toward(from, s); val c = at.toward(from + 90, s); val b = a + (c - at); val p = k.other
    if (up) { p.rewind(); p.moveTo(at.x, at.y + 6 * k.d); p.lineTo(a.x, a.y + 6 * k.d); p.lineTo(b.x, b.y + 6 * k.d); p.lineTo(c.x, c.y + 6 * k.d); p.close(); drawPath(p, Color.Black.copy(alpha = 0.18f)) }
    p.rewind(); p.moveTo(at.x, at.y); p.lineTo(a.x, a.y); p.lineTo(b.x, b.y); p.lineTo(c.x, c.y); p.close(); drawPath(p, Color(0xFFFFFDF2).copy(alpha = 0.88f * alpha)); drawPath(p, Hue.square.copy(alpha = alpha), style = k.pen(2.2f)); val q = at + (b - at) * 0.24f; val m = at.toward(from, s * 0.24f); val n = at.toward(from + 90, s * 0.24f); drawLine(Hue.square.copy(alpha = alpha), m, q, 2 * k.d); drawLine(Hue.square.copy(alpha = alpha), n, q, 2 * k.d) }

// ---------------------------------------------------------------- people, seen from above

internal enum class Who { MEENA, DEV, ASHA, RAVI, NANI, POST }
internal fun who(name: String, girl: Boolean = true) = when (name) { "Meena" -> Who.MEENA; "Dev" -> Who.DEV; "Ravi" -> Who.RAVI; "Nani" -> Who.NANI; "Postman" -> Who.POST; "Asha" -> Who.ASHA; else -> if (girl) Who.ASHA else Who.DEV }
/** Someone [r] pixels wide to each side, looking towards [face]. [wet] from 0 to 1. Friends hold up their arms. */
internal fun DrawScope.person(k: Kit29, at: Offset, r: Float, who: Who, face: Double, wet: Float = 0f) { val skin = Color(0xFFB9794C); val hair = if (who == Who.NANI) Color(0xFFE9EAEE) else Color(0xFF2A1C17); val elder = who == Who.NANI || who == Who.POST
    val dress = when (who) { Who.MEENA -> Color(0xFF7B3FA6); Who.DEV -> Color(0xFF1E8A74); Who.ASHA -> Color(0xFFE88A1A); Who.RAVI -> Color(0xFF3D55B8); Who.NANI -> Color(0xFF8B8FA8); Who.POST -> Color(0xFF9A8348) }
    drawCircle(Color.Black.copy(alpha = 0.16f), r, at + Offset(1.5f * k.d, 4 * k.d))
    rotate(-(face - 90).toFloat(), at) { // now they look up the screen
        if (!elder) for (q in listOf(-1, 1)) { drawLine(dress, at + Offset(q * r * 0.62f, 0f), at + Offset(q * r * 0.72f, -r * 0.72f), r * 0.30f, StrokeCap.Round); drawCircle(skin, r * 0.19f, at + Offset(q * r * 0.70f, -r * 0.84f)) }
        drawOval(dress, at + Offset(-r, -r * 0.42f), Size(2 * r, r * 1.02f)); if (who == Who.POST) { drawLine(Color(0xFF5B4A22), at + Offset(-r * 0.7f, -r * 0.3f), at + Offset(r * 0.6f, r * 0.55f), r * 0.16f); drawRoundRect(Color(0xFF6E5A2B), at + Offset(r * 0.42f, r * 0.2f), Size(r * 0.62f, r * 0.55f), CornerRadius(r * 0.12f)) }
        if (who == Who.NANI) { drawArc(Color(0xFFB9BDD2), 20f, 140f, false, at + Offset(-r * 0.86f, -r * 0.5f), Size(r * 1.72f, r * 1.0f), style = k.flat(3f)); drawCircle(hair, r * 0.24f, at + Offset(0f, r * 0.60f)) }
        if (who == Who.MEENA || who == Who.ASHA) drawLine(hair, at + Offset(0f, r * 0.2f), at + Offset(r * 0.1f, r * 1.0f), r * 0.24f, StrokeCap.Round)
        drawCircle(skin, r * 0.50f, at + Offset(0f, -r * 0.08f)); if (who == Who.POST) { drawCircle(Color(0xFF6E5A2B), r * 0.52f, at); drawArc(Color(0xFF4E3F1C), 200f, 140f, true, at + Offset(-r * 0.46f, -r * 0.92f), Size(r * 0.92f, r * 0.9f)); drawCircle(Color(0xFF8B743A), r * 0.32f, at) } else { drawCircle(hair, r * 0.50f, at + Offset(0f, r * 0.06f)); drawCircle(skin, r * 0.13f, at + Offset(0f, -r * 0.56f)) } }
    if (wet > 0) { drawCircle(Hue.path.copy(alpha = 0.30f * wet), r * 1.08f, at); drawCircle(Hue.path, (1.05f + 0.22f * wet) * r, at, style = k.flat(2f)); for (i in 0..6) drawCircle(Hue.path, r * 0.13f, at.toward(i * 51.4 + 12, r * (0.9f + 0.5f * wet))) } }
