package org.navgurukul.geometry.g26

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.GeoSetter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// How ropes, round and straight, are drawn. A bent rope keeps the length of its middle line and its thickness, so it always covers the same.

/** Paths and pens kept from frame to frame. */
internal class Pens(val d: Float) { val marks = Path(); val a = Path(); val b = Path(); val fine: PathEffect = PathEffect.dashPathEffect(floatArrayOf(3 * d, 5 * d)); val long: PathEffect = PathEffect.dashPathEffect(floatArrayOf(8 * d, 6 * d)) }
@Composable internal fun rememberPens(): Pens { val d = LocalDensity.current.density; return remember(d) { Pens(d) } }

internal class Tone(val fill: Color, val edge: Color)
internal val COIR = Tone(Hue.coir, Hue.coirEdge); internal val TAR = Tone(Hue.tar, Hue.tarEdge)
internal val FADED = Tone(Color(0xFFD9CDB8), Color(0xFFB9AB92)); internal val ROSE = Tone(Color(0xFFE9A0A0), Color(0xFFB05A5A)); internal val LEAF = Tone(Color(0xFF9CC57B), Color(0xFF56803A)); internal val SKY = Tone(Color(0xFF8FC3DE), Color(0xFF3F7E9F))
/** Neighbouring ropes take turns, so each can be told from the next without its colour alone: the dark ones carry the twist the other way. */
internal fun toneOf(k: Int) = if (k % 2 == 0) COIR else TAR

/** Where a rope lies: the middle of its middle line, which way its round side looks (degrees anticlockwise, 0 to the right), and how far it is still bent. */
internal data class Lie(val m: Offset, val out: Float, val bend: Float)
internal fun mix(a: Lie, b: Lie, k: Float) = Lie(mix(a.m, b.m, k), mix(a.out, b.out, k), mix(a.bend, b.bend, k))
internal fun way(deg: Float) = Offset(cos(deg * PI / 180).toFloat(), -sin(deg * PI / 180).toFloat())
/** The place [s] along the middle line, counted from its middle, going round clockwise on the screen. */
internal fun Lie.at(s: Float, long: Float, aside: Float = 0f): Offset { val u = way(out); if (abs(bend) < 1f) return m + Offset(-u.y, u.x) * s + u * aside
    val r = long / (bend * PI / 180).toFloat(); val c = m - u * r; return c + way(out - s / r * (180 / PI).toFloat()) * (r + aside) }

/** One rope. [long] and [wide] in pixels. */
internal fun DrawScope.rope(p: Pens, at: Lie, long: Float, wide: Float, tone: Tone, alpha: Float = 1f, flip: Boolean = false, twist: Boolean = true) {
    val u = way(at.out); val edge = tone.edge.copy(alpha = tone.edge.alpha * alpha); val fill = tone.fill.copy(alpha = tone.fill.alpha * alpha); val inner = wide - max(1.2f * p.d, min(3f * p.d, wide * 0.16f)); val straight = abs(at.bend) < 1f; val r = if (straight) 0f else long / (at.bend * PI / 180).toFloat()
    if (straight) { val t = Offset(-u.y, u.x) * (long / 2); drawLine(edge, at.m - t, at.m + t, wide); drawLine(fill, at.m - t, at.m + t, inner); if (wide > 9 * p.d) drawLine(Color.White.copy(alpha = 0.20f * alpha), at.m - t + u * (wide * 0.2f), at.m + t + u * (wide * 0.2f), wide * 0.16f) }
    else { val c = at.m - u * r; val from = -at.out - at.bend / 2; val box = Size(2 * r, 2 * r); val lo = c - Offset(r, r); drawArc(edge, from, at.bend, false, lo, box, style = Stroke(wide)); drawArc(fill, from, at.bend, false, lo, box, style = Stroke(inner))
        if (wide > 9 * p.d) { val q = r + wide * 0.2f; drawArc(Color.White.copy(alpha = 0.20f * alpha), from, at.bend, false, c - Offset(q, q), Size(2 * q, 2 * q), style = Stroke(wide * 0.16f)) } }
    if (!twist || wide < 7 * p.d) return
    val gap = max(wide * 0.55f, 9 * p.d); val n = (long / gap).toInt(); if (n < 1) return; p.marks.rewind(); val lean = wide * (if (flip) -0.24f else 0.24f); val h = wide * 0.33f
    for (i in 0 until n) { val s = (i + 0.5f) * long / n - long / 2; val a = at.at(s - lean, long, -h); val b = at.at(s + lean, long, h); p.marks.moveTo(a.x, a.y); p.marks.lineTo(b.x, b.y) }
    drawPath(p.marks, tone.edge.copy(alpha = 0.55f * alpha), style = Stroke(1.5f * p.d, cap = StrokeCap.Round)) }

/** Where a straightened round goes: [corner] is the top left of its box, which runs down the screen, or to the right when [flat]. */
internal class Box2(val corner: Offset, val flat: Boolean)
/** Where a rope of [un] lies, [k] of the way from the round (middle at [c]) to its box. [u]: pixels in one unit of length. */
internal fun lie(un: Unrolled, s: Strand, c: Offset, box: Box2, u: Float, k: Float, apart: Float = 0f): Lie {
    val dir = s.dir.toFloat(); val a = Lie(c + way(dir) * (s.rho * u).toFloat() + way(dir) * apart, dir, s.turn.toFloat()); if (k <= 0f) return a
    val along = ((s.from + s.long / 2) * u).toFloat(); val across = ((s.lane + 0.5) * s.wide * u).toFloat(); val to = if (box.flat) box.corner + Offset(along, across) else box.corner + Offset(across, along)
    // The nearer of the two ways to lie straight, so no rope turns further than it must.
    val base = if (box.flat) 90f else 0f; var turn = (dir - base) % 180f; if (turn > 90f) turn -= 180f; if (turn < -90f) turn += 180f
    val e = ease(k); val b = Lie(to, dir - turn, 0f); return mix(a, b, e) }
/** A whole straightening, [run] from 0 (round) to 1 (box). The longest ropes go first. */
internal fun DrawScope.unroll(p: Pens, un: Unrolled, c: Offset, box: Box2, u: Float, run: Float, apart: Float = 0f, alpha: Float = 1f, calm: Boolean = false, tones: (Int) -> Tone = ::toneOf) { val n = un.n
    for (half in 0..1) for (j in 0 until n) { val i = half * n + j; val s = un.strands[i]; val turn = if (half == 0) j else n - 1 - j; val order = if (calm) (half * n + turn) / (2f * n) * 0.76f else turn / n.toFloat() * 0.35f + half * 0.2f; val k = part(run, order, order + if (calm) 0.24f else 0.45f); val ring = ((s.lo - un.c) / s.wide + 0.5).toInt()
        rope(p, lie(un, s, c, box, u, k, apart), (s.long * u).toFloat(), (s.wide * u).toFloat(), tones(ring), alpha, ring % 2 == 1) } }
/** The mat as it is made: whole rings. */
internal fun DrawScope.rings(p: Pens, c: Offset, u: Float, lo: Double, hi: Double, n: Int, alpha: Float = 1f, tones: (Int) -> Tone = ::toneOf) { val w = ((hi - lo) / n * u).toFloat()
    for (k in 0 until n) { val r = ((lo + (k + 0.5) * (hi - lo) / n) * u).toFloat(); val t = tones(k); rope(p, Lie(c + Offset(r, 0f), 0f, 359.99f), (2 * PI * r).toFloat(), w, t, alpha, k % 2 == 1) } }

/** Words written on a scene, on a soft plate. [side] -1 puts the plate to the left of [at], 1 to the right, 0 over it. */
internal fun DrawScope.plate(set: GeoSetter, text: String, at: Offset, color: Color, d: Float, size: Float = 16f, ground: Color = Color.White, side: Int = 0, style: TextStyle = display(size.sp, color)) { val b = set.set(text, style); val w = b.w + 13 * d; val h = b.h + 7 * d
    val x = when (side) { -1 -> at.x - w; 1 -> at.x; else -> at.x - w / 2 }.coerceIn(3 * d, max(3 * d, this.size.width - w - 3 * d)); val y = (at.y - h / 2).coerceIn(2 * d, max(2 * d, this.size.height - h - 2 * d))
    drawRoundRect(ground, Offset(x, y), Size(w, h), androidx.compose.ui.geometry.CornerRadius(9 * d)); b.draw(this, Offset(x + 6.5f * d, y + 3.5f * d)) }
/** A round handle that says "pull me". */
internal fun DrawScope.grip(at: Offset, d: Float, color: Color, held: Boolean = false) { drawCircle(color.copy(alpha = 0.22f), (if (held) 24 else 19) * d, at); drawCircle(Color.White, 12 * d, at); drawCircle(color, 9 * d, at) }
internal fun DrawScope.arrowTo(a: Offset, b: Offset, color: Color, d: Float, w: Float = 3f) { val l = (b - a).getDistance(); if (l < 1f) return; val t = (b - a) / l; val n = Offset(t.y, -t.x); drawLine(color, a, b, w * d, StrokeCap.Round); drawLine(color, b, b - t * (9 * d) + n * (6 * d), w * d, StrokeCap.Round); drawLine(color, b, b - t * (9 * d) - n * (6 * d), w * d, StrokeCap.Round) }
/** Part of a ring, from [start] over [turn] degrees anticlockwise. */
internal fun Path.wedge(c: Offset, lo: Float, hi: Float, start: Float, turn: Float) { rewind(); val o = Offset(hi, hi); val i = Offset(lo, lo)
    arcTo(androidx.compose.ui.geometry.Rect(c - o, c + o), -start, -turn, true); if (lo <= 0.01f) lineTo(c.x, c.y) else arcTo(androidx.compose.ui.geometry.Rect(c - i, c + i), -start - turn, turn, false); close() }
internal val ROUND_PEN = StrokeJoin.Round
/** A lime-washed yard in Kerala, and the shade of palm leaves on it. */
internal val YARD: Brush = down(Color(0xFFF5F0E6), Color(0xFFEDE4D4), Color(0xFFE0D3BD))
internal fun palm(w: Float, h: Float, d: Float) = Path().apply { fun leaf(root: Offset, dir: Float, long: Float) { val tip = root + way(dir) * long; for (i in 1..13) { val k = i / 13f; val c = mix(root, tip, k) + Offset(0f, 26 * d * k * k); for (s in listOf(-1, 1)) { val e = c + way(dir + s * (62 - 26 * k)) * (long * 0.40f * (1 - 0.62f * k)) + Offset(0f, 12 * d); val n = way(dir + s * 90) * (3.4f * d); moveTo(c.x - n.x, c.y - n.y); quadraticTo((c.x + e.x) / 2 + n.x * 2, (c.y + e.y) / 2 + n.y * 2, e.x, e.y); quadraticTo((c.x + e.x) / 2 - n.x, (c.y + e.y) / 2 - n.y, c.x + n.x, c.y + n.y); close() } } }
    leaf(Offset(-14 * d, h * 0.99f), 48f, w * 0.72f); leaf(Offset(-10 * d, h * 0.90f), 14f, w * 0.60f); leaf(Offset(w * 0.62f, -20 * d), 214f, w * 0.60f) }
internal val SHADE = Color(0xFF8E9A86).copy(alpha = 0.20f)
