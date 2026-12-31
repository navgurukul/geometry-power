package org.navgurukul.geometry.g33

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.Solid
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Scene3
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.geo
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Space seen from [turn] and [lift], with [about] at the place [c] on the screen and [k] pixels to a centimetre. */
internal fun sight(turn: Double, lift: Double, about: V3, c: Offset, k: Float) = Scene3(Plot(Rect(c, 100f), Span(P(-100.0 / k, -100.0 / k), P(100.0 / k, 100.0 / k))), turn, lift, about)

/** The six dyes of the soap, and what else the bench is made of. Each dye has a number too, so nobody needs to tell colours apart. */
internal object Dye {
    /** Bottom, top, front, right, back, left. */
    private val SIX = listOf(Color(0xFF0FA3A0), Color(0xFFF4B400), Color(0xFFE5404F), Color(0xFF2F6BE8), Color(0xFF3FA142), Color(0xFF9A48D0), Color(0xFFB8642B), Color(0xFF6B7A8F))
    fun of(skin: Int) = SIX[skin.mod(8)]
    /** Two lids and a round skin. */
    fun can(skin: Int) = if (skin == 1) Color(0xFFFF8A6B) else Color(0xFF17A79A)
    val SOAP = Color(0xFFFFFBF1); val SHADE = Color(0xFFE5DCF3); val WIRE = Color(0xFF5B5566); val LINE = Color(0xFFD1003F); val WOOD = Color(0xFFB9793E); val INK = Color(0xFF2A1B45)
}

/** Light comes from over the left shoulder. */
internal fun lit(view: Scene3, n: V3) = max(0.0, (n dot view.right) * -0.38 + (n dot view.up) * 0.62 + (n dot view.toward) * 0.66).toFloat().coerceAtMost(1f)
internal fun shaded(c: Color, light: Float): Color { val l = if (c.red > 0.95f && c.green > 0.95f) maxOf(light, 0.50f) /* white soap glows a little of itself */ else light; return (if (l > 0.62f) lerp(c, Color.White, (l - 0.62f) * 0.55f) else lerp(c, Color(c.red * 0.42f, c.green * 0.34f, c.blue * 0.52f), (0.62f - l) * 0.95f)).copy(alpha = c.alpha) }

/** What drawing needs to know of a solid, worked out once, with room to lay it out without making anything new for each frame. Only for solids without dents. */
internal class Model(val s: Solid) {
    class E(val a: Int, val b: Int, val l: Int, val r: Int, val real: Boolean)
    val normals = normalsOf(s)
    val edges: List<E> = run { val seen = HashMap<Long, Int>(); val out = ArrayList<E>(); s.faces.forEachIndexed { i, f -> for (k in f.indices) { val a = f[k]; val b = f[(k + 1) % f.size]; val j = seen.remove(b * 1000003L + a); if (j == null) seen[a * 1000003L + b] = i else out += E(b, a, j, i, s.skins[j] != s.skins[i]) } }; out }
    val xs = FloatArray(s.corners.size); val ys = FloatArray(s.corners.size); val front = BooleanArray(s.faces.size); val glow = FloatArray(s.faces.size)
    val path = Path(); val round = s.round
    fun lay(v: Scene3, rig: Rig?) { for (i in s.corners.indices) { val o = v.at(if (rig == null) s.corners[i] else rig.at(s.corners[i])); xs[i] = o.x; ys[i] = o.y }; for (i in s.faces.indices) { val n = if (rig == null) normals[i] else rig.way(normals[i]); front[i] = (n dot v.toward) > 1e-9; glow[i] = lit(v, if (front[i]) n else -n) } }
    fun face(i: Int) { path.rewind(); s.faces[i].forEachIndexed { k, v -> if (k == 0) path.moveTo(xs[v], ys[v]) else path.lineTo(xs[v], ys[v]) }; path.close() }
}
private val plain = Paint().apply { isAntiAlias = false }
/** Draws a solid without dents: its faces by [paint], its edges, and with [hidden] the ones behind, dashed. [see] below 1 lets one look through. */
internal fun DrawScope.model(v: Scene3, m: Model, rig: Rig? = null, ink: Color = Dye.INK, width: Float = 2.4f, hidden: Boolean = false, see: Float = 1f, paint: (Int) -> Color) { m.lay(v, rig); val px = 1.dp.toPx(); val canvas = drawContext.canvas
    fun fill(i: Int, a: Float) { m.face(i); plain.color = shaded(paint(m.s.skins[i]), m.glow[i]).let { it.copy(alpha = it.alpha * a) }; canvas.drawPath(m.path, plain) }
    if (see < 1f) for (i in m.s.faces.indices) if (!m.front[i]) fill(i, see * 0.5f)
    if (hidden) for (e in m.edges) if (e.real && !m.front[e.l] && !m.front[e.r]) drawLine(ink.copy(alpha = 0.5f), Offset(m.xs[e.a], m.ys[e.a]), Offset(m.xs[e.b], m.ys[e.b]), 1.7f * px, StrokeCap.Round, if (m.round) null else dash(px))
    for (i in m.s.faces.indices) if (m.front[i]) fill(i, see)
    if (width > 0) for (e in m.edges) if (if (e.real) m.front[e.l] || m.front[e.r] else m.front[e.l] != m.front[e.r]) drawLine(ink, Offset(m.xs[e.a], m.ys[e.a]), Offset(m.xs[e.b], m.ys[e.b]), width * px, StrokeCap.Round) }
private var dashes: Pair<Float, PathEffect>? = null
internal fun dash(px: Float): PathEffect = dashes?.takeIf { it.first == px }?.second ?: PathEffect.dashPathEffect(floatArrayOf(5 * px, 6 * px)).also { dashes = px to it }
/** A ball, which looks the same from everywhere. */
internal fun DrawScope.globe(v: Scene3, mid: V3, r: Double, c: Color, ink: Color, see: Float = 1f, width: Float = 2.4f) { val o = v.at(mid); val px = v.plot.px(r)
    drawCircle(Brush.radialGradient(0f to lerp(c, Color.White, 0.55f).copy(alpha = see), 0.5f to c.copy(alpha = see), 1f to lerp(c, Color(0xFF140A2A), 0.42f).copy(alpha = see), center = o + Offset(-px * 0.34f, -px * 0.42f), radius = px * 1.55f), px, o); if (width > 0) drawCircle(ink, px, o, style = Stroke(width * 1.dp.toPx())) }
/** A ball with a piece cut off, round as it is: its outline is what is left of the ball's own, closed by the rim of the cut. [n] points out of what is left. */
internal fun DrawScope.capped(v: Scene3, mid: V3, r: Double, at: V3, n: V3, path: Path, c: Color, inside: Color, ink: Color, width: Float = 2.4f) { val d = ((at - mid) dot n).coerceIn(-r, r); val px = 1.dp.toPx(); val u = (if (abs(n.z) < 0.9) V3.Z else V3.X).let { (it - n * (it dot n)).unit }; val w = n cross u; val rr = kotlin.math.sqrt((r * r - d * d).coerceAtLeast(0.0)); fun ring(i: Int) = v.at(mid + n * d + (u * cos(i * PI / 36) + w * sin(i * PI / 36)) * rr)
    val rim = List(72) { ring(it) }; val out = (0 until 120).map { mid + (v.right * cos(it * PI / 60) + v.up * sin(it * PI / 60)) * r }.filter { ((it - at) dot n) <= 1e-9 }.map(v::at); val hull = org.navgurukul.geometry.core.geo.hull((rim + out).map { P(it.x.toDouble(), it.y.toDouble()) }, 1e-6).map { Offset(it.x.toFloat(), it.y.toFloat()) }
    val o = v.at(mid); val k = v.plot.px(r); path.shape(hull); drawPath(path, Brush.radialGradient(0f to lerp(c, Color.White, 0.55f), 0.5f to c, 1f to lerp(c, Color(0xFF140A2A), 0.42f), center = o + Offset(-k * 0.34f, -k * 0.42f), radius = k * 1.55f)); drawPath(path, ink, style = Stroke(width * px, join = StrokeJoin.Round))
    if ((n dot v.toward) > 1e-6) { path.shape(rim); drawPath(path, shaded(inside, lit(v, n))); drawPath(path, ink, style = Stroke(width * px)) } }
/** Any of our solids. */
internal fun DrawScope.body(v: Scene3, m: Model, rig: Rig? = null, ink: Color = Dye.INK, width: Float = 2.4f, hidden: Boolean = false, see: Float = 1f, paint: (Int) -> Color) { if (m.s.name == "sphere") globe(v, m.s.middle.let { rig?.at(it) ?: it }, m.s.corners.maxOf { it.z } / 2, paint(0), ink, see, width) else model(v, m, rig, ink, width, hidden, see, paint) }

/** A line on the solid, in space. */
internal fun Path.run3(v: Scene3, ps: List<V3>, closed: Boolean = false) { rewind(); ps.forEachIndexed { i, p -> val o = v.at(p); if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }; if (closed) close() }
internal fun Path.shape(ps: List<Offset>, closed: Boolean = true) { rewind(); ps.forEachIndexed { i, o -> if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }; if (closed) close() }

/** Writes [text] flat on a face, as if printed there: seen at a slant when the face is. [up] is which way its letters stand. */
internal fun DrawScope.printed(v: Scene3, set: GeoSetter, at: V3, n: V3, up: V3, text: String, high: Double, color: Color) { if ((n dot v.toward) < 0.08) return; val right = up cross n; val st = display(40.sp, color); val b = set.set(text, st); val s = high / b.up
    val o = v.at(at); val rx = v.at(at + right * s) - o; val ry = v.at(at - up * s) - o; val c = drawContext.canvas; c.save(); val m = Matrix(); m.values[0] = rx.x; m.values[1] = rx.y; m.values[4] = ry.x; m.values[5] = ry.y; m.values[12] = o.x; m.values[13] = o.y; c.concat(m); b.draw(this, Offset(-b.w / 2, -b.up / 2)); c.restore() }
/** The numbers of the dyes on a block, turned the right way on each face. */
internal fun DrawScope.numbers(v: Scene3, set: GeoSetter, m: Model, rig: Rig? = null, high: Double = 1.5, only: (Int) -> Boolean = { it <= 5 }) { val s = m.s; if (m.round) return
    for (i in s.faces.indices) { if (!only(s.skins[i])) continue; val n = m.normals[i]; val up = if (abs(n.z) > 0.9) V3(0.0, if (n.z > 0) 1.0 else -1.0, 0.0) else (V3.Z - n * n.z).unit; val c = s.middle(i)
        // Never bigger than the face it is printed on.
        val f = s.faces[i]; val room = f.indices.minOf { k -> val a = s.corners[f[k]]; val b = s.corners[f[(k + 1) % f.size]]; ((c - a) cross (b - a)).len / (b - a).len.coerceAtLeast(1e-9) }; if (room < high * 0.22) continue
        printed(v, set, rig?.at(c) ?: c, rig?.way(n) ?: n, rig?.way(up) ?: up, "${s.skins[i] + 1}", min(high, room * 1.15), Color.White.copy(alpha = 0.95f)) } }

/** The wire: two wooden toggles and steel between them. */
internal fun DrawScope.wire(a: Offset, b: Offset, px: Float, color: Color = Dye.WIRE) { val d = b - a; val l = d.getDistance(); if (l < 1f) return; val u = d / l; val n = Offset(-u.y, u.x)
    drawLine(Color.White.copy(alpha = 0.7f), a + n * px, b + n * px, 1.2f * px); drawLine(color, a, b, 2.4f * px, StrokeCap.Round)
    for (o in listOf(a, b)) { drawLine(Color(0xFF6E431C), o - n * 11f * px, o + n * 11f * px, 9.5f * px, StrokeCap.Round); drawLine(Dye.WOOD, o - n * 11f * px, o + n * 11f * px, 7f * px, StrokeCap.Round) } }

/** A turntable under a solid: a disc with marks round its rim that go with the turn. */
internal fun DrawScope.turntable(v: Scene3, middle: V3, r: Double, turn: Double, lift: Double, px: Float, color: Color = Color(0xFF8A76B8)) { val c = v.at(V3(middle.x, middle.y, 0.0)); val k = v.plot.scale; val rx = (r * k).toFloat(); val ry = (rx * sin(max(0.0, lift) * PI / 180)).toFloat(); val t = 15 * px * cos(lift * PI / 180).toFloat() + 3 * px
    drawOval(Color(0x22140A2A), Offset(c.x - rx * 1.04f, c.y + t - ry * 0.9f), Size(rx * 2.2f, ry * 2 + 9 * px))
    val low = lerp(color, Color(0xFF140A2A), 0.30f); drawRect(low, Offset(c.x - rx, c.y), Size(2 * rx, t)); drawOval(low, Offset(c.x - rx, c.y + t - ry), Size(2 * rx, 2 * ry))
    for (i in 0 until 24) { val a = (i * 15.0 - turn) * PI / 180; if (sin(a) > 0) continue; val x = c.x + rx * cos(a).toFloat(); val y = c.y - ry * sin(a).toFloat(); drawLine(Color.White.copy(alpha = 0.55f), Offset(x, y + t * 0.25f), Offset(x, y + t * 0.8f), 2.2f * px, StrokeCap.Round) }
    drawOval(color, Offset(c.x - rx, c.y - ry), Size(2 * rx, 2 * ry)); drawOval(Color.White.copy(alpha = 0.35f), Offset(c.x - rx, c.y - ry), Size(2 * rx, 2 * ry), style = Stroke(1.5f * px)) }

/** Little flecks inside the soap. Always in the same places of a unit square. */
internal val FLECKS = kotlin.random.Random(7).let { r -> List(70) { floatArrayOf(r.nextFloat(), r.nextFloat(), 0.6f + r.nextFloat() * 1.4f) } }
/** A cut face looked at straight, laid on [plot] with its rim in the colours of the faces it crossed. [rim] from 0 to 1 draws the rim round. */
internal fun DrawScope.opened(plot: Plot, cut: Cut, path: Path, px: Float, rim: Float = 1f, inside: Color = Dye.SOAP, fleck: Color = Dye.SHADE, dye: (Int) -> Color = { Dye.of(it) }, set: GeoSetter? = null, ink: Color = Dye.INK) { val o = cut.face.map(plot::at); path.shape(o); drawPath(path, inside); val box = path.getBounds()
    clipPath(path) { for (f in FLECKS) drawCircle(fleck, f[2] * 1.6f * px, Offset(box.left + f[0] * box.width, box.top + f[1] * box.height)) }
    drawPath(path, ink, style = Stroke(11f * px, join = StrokeJoin.Round)); val n = cut.sides.size; val mid = box.center
    for ((i, s) in cut.sides.withIndex()) { val t = (rim * n - i).coerceIn(0f, 1f); if (t <= 0f) continue; val ps = s.ps.map(plot::at); path.shape(part(ps, t), false); drawPath(path, dye(s.skin), style = Stroke(7.6f * px, cap = if (cut.curves == 1 && n == 1) StrokeCap.Round else StrokeCap.Butt, join = StrokeJoin.Round)) }
    if (set != null && rim >= 1f) for (s in cut.sides) { val m = plot.at(s.middle); val u = (m - mid).let { d -> d / hypot(d.x, d.y).coerceAtLeast(1f) }; val c = m + u * 17f * px; if (s.skin <= 5) badge(set, c, "${s.skin + 1}", dye(s.skin), px) } }
internal fun DrawScope.badge(set: GeoSetter, c: Offset, text: String, color: Color, px: Float, ink: Color = Color.White) { drawCircle(Color.White, 12.5f * px, c); drawCircle(color, 11f * px, c); geo(set, text, c, display(15.sp, ink)) }
/** The first share [t] of a line. */
internal fun part(ps: List<Offset>, t: Float): List<Offset> { if (t >= 1f || ps.size < 2) return ps; val all = ps.zipWithNext { a, b -> (b - a).getDistance() }; var left = all.sum() * t; val out = arrayListOf(ps[0]); for (i in all.indices) { if (left <= all[i]) { out += ps[i] + (ps[i + 1] - ps[i]) * (if (all[i] < 1e-6f) 0f else left / all[i]); return out }; left -= all[i]; out += ps[i + 1] }; return out }

/** Lays an outline in the middle of [r] with [share] of it filled. [most]: never more pixels to a unit than this. */
internal fun plotIn(ps: List<P>, r: Rect, share: Float, most: Float = Float.MAX_VALUE): Plot { val s = Span.of(ps); val k = min(min(r.width * share / max(s.w, 1e-6), r.height * share / max(s.h, 1e-6)).toFloat(), most); val h = P(100.0 / k, 100.0 / k); return Plot(Rect(r.center, 100f), Span(s.mid - h, s.mid + h)) }

/** A sheet of paper lying on the table. */
internal fun DrawScope.paper(r: Rect, px: Float, color: Color = Color(0xFFFFFEFA), lines: Color? = null) { val c = CornerRadius(14 * px); drawRoundRect(Color(0x26140A2A), r.topLeft + Offset(0f, 4 * px), r.size, c); drawRoundRect(color, r.topLeft, r.size, c)
    if (lines != null) { var y = r.top + 26 * px; while (y < r.bottom - 8 * px) { drawLine(lines, Offset(r.left + 10 * px, y), Offset(r.right - 10 * px, y), px); y += 24 * px } } }
/** Pencil or ink. */
internal fun DrawScope.stroke(path: Path, ps: List<Offset>, color: Color, w: Float, closed: Boolean = false, dashed: Boolean = false) { path.shape(ps, closed); drawPath(path, color, style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = if (dashed) dash(1.dp.toPx()) else null)) }

/** A small picture of one of the six solids, for choosing. */
internal fun DrawScope.tiny(b: Body, m: Model, r: Rect, color: Color, ink: Color, turn: Double = 28.0, lift: Double = 20.0, width: Float = 1.8f) { val k = min(r.width, r.height) * 0.46f / b.solid.reach.toFloat(); body(sight(turn, lift, b.solid.middle, r.center, k), m, ink = ink, width = width) { color } }
