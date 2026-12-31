package org.navgurukul.geometry.g38

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.kit.Awake
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.latest
import org.navgurukul.geometry.kit.wakes
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

internal val PAINT = Color(0xFFFF5C39)
internal val PAINT2 = Color(0xFF12B5A6)
internal val INK = Color(0xFF1C2048)
internal val CREAM = Color(0xFFFFFAEC)
internal val GOLD = Color(0xFFFFC94D)

/** Paths that are used again and again, so that no picture has to make new ones. Take one, fill it, draw it at once. */
internal object Pens { private val all = Array(96) { Path() }; private var next = 0; fun path(): Path { val p = all[next]; next = (next + 1) % all.size; p.rewind(); return p } }

/** What a ball is made of. */
internal class Skin(val light: Color, val mid: Color, val dark: Color, val pit: Color, val rim: Color, val glow: Color, val bare: Boolean = false)
internal object Skins {
    val moon = Skin(Color(0xFFFFF6DC), Color(0xFFE3D5B4), Color(0xFF9C8C78), Color(0xFFB9A888), Color(0xFFFFFBEC), Color(0x33FFEBC0))
    /** Clear enough to see the far side through it. */
    val glass = Skin(Color(0x66C9FFF0), Color(0x3D57BFAE), Color(0x66207468), Color(0x00000000), Color(0xFF9FF0DD), Color(0x2281FFE0), bare = true)
    val rubber = Skin(Color(0xFFFFB08F), Color(0xFFE8613C), Color(0xFF9E2F1C), Color(0x00000000), Color(0xFFFFD5C4), Color(0x22000000), bare = true)
    val sea = Skin(Color(0xFFBFEFF0), Color(0xFF6CC3CB), Color(0xFF1F7688), Color(0x00000000), Color(0xFFE6FFFF), Color(0x3381E8F0), bare = true)
    val orange = Skin(Color(0xFFFFD08A), Color(0xFFF79A2B), Color(0xFFB65B0A), Color(0x00000000), Color(0xFFFFE9C4), Color(0x22000000), bare = true)
}

/** Everything that draws one ball: its craters, and the pens and paths it uses again for every picture. Where it stands on the screen ([c], [r]) and how it is turned ([aim]) is set before drawing. */
internal class Orb(seed: Int, val skin: Skin = Skins.moon) {
    private class Pit(val at: V3, val r: Double, val deep: Float)
    private val pits: List<Pit>; private val dust: List<V3>
    init { val rng = Random(seed); fun any(): V3 { while (true) { val v = V3(rng.nextDouble(-1.0, 1.0), rng.nextDouble(-1.0, 1.0), rng.nextDouble(-1.0, 1.0)); if (v.len in 0.1..1.0) return v.unit } }
        val got = ArrayList<Pit>(); if (!skin.bare) { var tries = 0; while (got.size < 34 && tries++ < 900) { val r = if (got.size < 5) rng.nextDouble(11.0, 16.0) else rng.nextDouble(2.2, 7.5); val v = any(); if (got.all { Ball.gap(it.at, v) > it.r + r + 3 }) got += Pit(v, r, rng.nextDouble(0.55, 1.0).toFloat()) } }
        pits = got; dust = if (skin.bare) emptyList() else List(110) { any() } }
    var aim = Aim.HOME; var c = Offset.Zero; var r = 0f
    private val front = Path(); private val back = Path(); private val patch = Path(); private val mark = Path()
    private var brush: Brush? = null; private var held = Offset.Unspecified to 0f
    private val dashes = HashMap<Float, PathEffect>()

    fun x(p: V3) = c.x + (p dot aim.right).toFloat() * r
    fun y(p: V3) = c.y - (p dot aim.up).toFloat() * r
    /** Towards the eye when above 0. */
    fun near(p: V3) = p dot aim.out
    fun at(p: V3, high: Float = 1f) = Offset(c.x + (p dot aim.right).toFloat() * r * high, c.y - (p dot aim.up).toFloat() * r * high)
    fun under(o: Offset) = aim.under(((o.x - c.x) / r).toDouble(), ((c.y - o.y) / r).toDouble())
    fun has(o: Offset, by: Float = 1f) = (o - c).getDistance() <= r * by

    fun DrawScope.ball() { val key = c to r; if (brush == null || held != key) { held = key; brush = Brush.radialGradient(0f to skin.light, 0.55f to skin.mid, 1f to skin.dark, center = c - Offset(r * 0.38f, r * 0.42f), radius = r * 1.62f) }
        drawCircle(skin.glow, r * 1.09f, c); drawCircle(skin.glow, r * 1.045f, c); drawCircle(brush!!, r, c)
        for (d in dust) { val z = near(d); if (z > 0.12) drawCircle(skin.pit.copy(alpha = 0.55f), r * 0.010f, at(d)) }
        for (p in pits) { val z = near(p.at); if (z < 0.06) continue; val k = cos(p.r * RAD).toFloat(); val o = Offset(c.x + (p.at dot aim.right).toFloat() * r * k, c.y - (p.at dot aim.up).toFloat() * r * k); val long = r * sin(p.r * RAD).toFloat(); val short = (long * z).toFloat(); val way = (atan2(o.y - c.y, o.x - c.x) * 180 / Math.PI).toFloat()
            rotate(way, o) { drawOval(skin.pit.copy(alpha = 0.75f * p.deep), Offset(o.x - short, o.y - long), Size(short * 2, long * 2)) }
            val s = o + Offset(long * 0.16f, long * 0.18f); rotate(way, s) { drawOval(skin.mid.copy(alpha = 0.8f), Offset(s.x - short * 0.78f, s.y - long * 0.78f), Size(short * 1.56f, long * 1.56f)) } }
        drawCircle(skin.rim.copy(alpha = 0.5f), r, c, style = Stroke(1.5.dp.toPx())) }

    /** Fills [front] and [back] with the straight way from [from]; no point is made on the way, only numbers. */
    private fun trace(from: V3, ahead: V3, deg: Double) { front.rewind(); back.rewind(); val n = ceil(abs(deg) / 4).toInt().coerceAtLeast(1)
        val fx = from dot aim.right; val fy = from dot aim.up; val fz = from dot aim.out; val hx = ahead dot aim.right; val hy = ahead dot aim.up; val hz = ahead dot aim.out; var was = 0; var px = 0f; var py = 0f
        for (i in 0..n) { val t = deg * i / n * RAD; val co = cos(t); val si = sin(t); val z = fz * co + hz * si; val px2 = c.x + ((fx * co + hx * si) * r).toFloat(); val py2 = c.y - ((fy * co + hy * si) * r).toFloat(); val side = if (z >= -1e-6) 1 else -1; val path = if (side > 0) front else back
            if (side != was) { if (i == 0) path.moveTo(px2, py2) else { path.moveTo(px, py); path.lineTo(px2, py2) } } else path.lineTo(px2, py2); was = side; px = px2; py = py2 } }
    private fun dash(w: Float) = dashes.getOrPut(w) { PathEffect.dashPathEffect(floatArrayOf(w * 1.6f, w * 2.4f)) }
    /** A straight way over the ball: solid in front, dashed where it runs behind. [wet]: fresh paint, with a shine on it. */
    fun DrawScope.road(from: V3, ahead: V3, deg: Double, color: Color, width: Float = 4.5f, wet: Boolean = false, behind: Float = 0.42f, dashed: Boolean = false) { trace(from, ahead, deg); val w = width.dp.toPx()
        if (behind > 0) drawPath(back, color.copy(alpha = color.alpha * behind), style = Stroke(w * 0.7f, cap = StrokeCap.Butt, pathEffect = dash(w * 0.7f)))
        if (wet) drawPath(front, INK.copy(alpha = 0.35f), style = Stroke(w * 1.45f, cap = StrokeCap.Round, join = StrokeJoin.Round)); drawPath(front, color, style = Stroke(w, cap = if (dashed) StrokeCap.Butt else StrokeCap.Round, join = StrokeJoin.Round, pathEffect = if (dashed) dash(w) else null))
        if (wet) drawPath(front, Color.White.copy(alpha = 0.38f), style = Stroke(w * 0.28f, cap = StrokeCap.Round)) }
    fun DrawScope.between(a: V3, b: V3, color: Color, width: Float = 4f, wet: Boolean = false, dashed: Boolean = false, behind: Float = 0.42f) { val h = Ball.ahead(a, b) ?: return; road(a, h, Ball.gap(a, b), color, width, wet, behind, dashed) }
    /** A whole circle round the ball at [high] degrees above the plane square to [pole]: a row of the globe, or, at 0, a straight way all round. */
    fun DrawScope.row(pole: V3, high: Double, color: Color, width: Float = 1.5f, behind: Float = 0.25f, from: Double = 0.0, by: Double = 360.0, start: V3? = null) { val u = start ?: (if (abs(pole.y) < 0.9) pole cross V3.Y else pole cross V3.X).unit; val v = pole cross u; val k = cosd(high); val o = pole * sind(high); front.rewind(); back.rewind(); var was = 0; var px = 0f; var py = 0f; val n = ceil(abs(by) / 5).toInt().coerceAtLeast(2)
        val ox = o dot aim.right; val oy = o dot aim.up; val oz = o dot aim.out; val ux = (u dot aim.right) * k; val uy = (u dot aim.up) * k; val uz = (u dot aim.out) * k; val vx = (v dot aim.right) * k; val vy = (v dot aim.up) * k; val vz = (v dot aim.out) * k
        for (i in 0..n) { val t = (from + by * i / n) * RAD; val co = cos(t); val si = sin(t); val z = oz + uz * co + vz * si; val qx = c.x + ((ox + ux * co + vx * si) * r).toFloat(); val qy = c.y - ((oy + uy * co + vy * si) * r).toFloat(); val side = if (z >= -1e-6) 1 else -1; val path = if (side > 0) front else back; if (side != was) { if (i == 0) path.moveTo(qx, qy) else { path.moveTo(px, py); path.lineTo(qx, qy) } } else path.lineTo(qx, qy); was = side; px = qx; py = qy }
        val w = width.dp.toPx(); if (behind > 0) drawPath(back, color.copy(alpha = color.alpha * behind), style = Stroke(w)); drawPath(front, color, style = Stroke(w)) }
    /** The inside of a figure with straight sides, as far as it can be seen: what lies behind is drawn in to the edge. */
    fun DrawScope.fill(ps: List<V3>, color: Color) { patch.rewind(); var first = true
        for (i in ps.indices) { val a = ps[i]; val b = ps[(i + 1) % ps.size]; val h = Ball.ahead(a, b) ?: continue; val g = Ball.gap(a, b); val n = ceil(g / 5).toInt().coerceAtLeast(1)
            for (k in 0 until n) { val t = g * k / n * RAD; val co = cos(t); val si = sin(t); val z = (a dot aim.out) * co + (h dot aim.out) * si; var x = (a dot aim.right) * co + (h dot aim.right) * si; var y = (a dot aim.up) * co + (h dot aim.up) * si; if (z < 0) { val l = hypot(x, y).coerceAtLeast(1e-9); x /= l; y /= l }
                val qx = c.x + (x * r).toFloat(); val qy = c.y - (y * r).toFloat(); if (first) { patch.moveTo(qx, qy); first = false } else patch.lineTo(qx, qy) } }
        patch.close(); drawPath(patch, color) }
    /** The true corner at [v] between the ways [a] and [b]: a small square when it is square, else an arc, lying on the ball. */
    fun DrawScope.bend(v: V3, a: V3, b: V3, color: Color, size: Double = 11.0, width: Float = 2.5f, fill: Boolean = true) { if (near(v) < 0.02) return; val deg = atan2((a cross b).len, a dot b) / RAD; if (deg < 0.5) return; mark.rewind(); val o = at(v)
        if (abs(deg - 90) < 0.3) { val p = at(Ball.on(v, a, size)); val q = at(Ball.on(v, (a + b).unit, size * 1.4142)); val s = at(Ball.on(v, b, size)); mark.moveTo(p.x, p.y); mark.lineTo(q.x, q.y); mark.lineTo(s.x, s.y) }
        else { val n = (b - a * (a dot b)).unit; val m = ceil(deg / 9).toInt().coerceAtLeast(2); for (i in 0..m) { val t = deg * i / m; val p = at(Ball.on(v, a * cosd(t) + n * sind(t), size)); if (i == 0) mark.moveTo(p.x, p.y) else mark.lineTo(p.x, p.y) } }
        if (fill) { patch.rewind(); patch.addPath(mark); patch.lineTo(o.x, o.y); patch.close(); drawPath(patch, color.copy(alpha = 0.32f)) }; drawPath(mark, color, style = Stroke(width.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) }
    /** Where to write the size of that corner. */
    fun inside(v: V3, a: V3, b: V3, out: Double = 20.0): Offset { val m = a + b; return at(Ball.on(v, if (m.len < 1e-6) (v cross a).unit else m.unit, out)) }
    /** A flag stuck in the ground. Behind the ball it shows as a ghost. */
    fun DrawScope.flag(p: V3, color: Color, tall: Float = 1f) { val z = near(p); val o = at(p); val out = Offset(((p dot aim.right) * 14).toFloat().dp.toPx(), (-(p dot aim.up) * 14 - 24).toFloat().dp.toPx()) * tall; val t = o + out; val a = if (z < -0.02) 0.35f else 1f; val w = 2.5.dp.toPx()
        drawCircle(INK.copy(alpha = 0.4f * a), 3.5.dp.toPx(), o); drawLine(INK.copy(alpha = a), o, t, w, StrokeCap.Round); mark.rewind(); mark.moveTo(t.x, t.y); mark.lineTo(t.x + 17.dp.toPx() * tall, t.y + 5.dp.toPx() * tall); mark.lineTo(t.x + (o.x - t.x) * 0.42f, t.y + (o.y - t.y) * 0.42f); mark.close(); drawPath(mark, color.copy(alpha = a)); drawPath(mark, INK.copy(alpha = 0.55f * a), style = Stroke(1.2.dp.toPx(), join = StrokeJoin.Round)) }
    /** A rover seen from above, lying on the ball wherever it stands: near the edge it is foreshortened. */
    fun DrawScope.rover(p: V3, ahead: V3, color: Color, k: Float = 1f) { val z = near(p).toFloat(); if (z < -0.05f) return; val o = at(p); val way = atan2((p dot aim.up), (p dot aim.right)); val hx = ahead dot aim.right; val hy = ahead dot aim.up; val e = aim.out; val flat = ahead - e * (ahead dot e)
        // The way she faces, undone from the foreshortening that the transform puts back.
        val rad = hx * cos(way) + hy * sin(way); val side = -hx * sin(way) + hy * cos(way); val turn = (atan2(side, rad / z.toDouble().coerceAtLeast(0.2)) + way) / RAD; if (flat.len < 1e-6 && z > 0.9f) return
        withTransform({ rotate(-(way / RAD).toFloat(), o); scale(z.coerceAtLeast(0.2f), 1f, o); rotate((way / RAD).toFloat(), o) }) { rover(o, turn, color, k) } }
}

/** A rover from above, facing [way] degrees anticlockwise from the right. About 46dp long. */
internal fun DrawScope.rover(o: Offset, way: Double, color: Color, k: Float = 1f) = rotate(-way.toFloat(), o) { fun box(x: Float, y: Float, w: Float, h: Float, c: Color, round: Float) { val s = k.dp.toPx(); drawRoundRect(c, Offset(o.x + (x - w / 2) * s, o.y + (y - h / 2) * s), Size(w * s, h * s), CornerRadius(round * s)) }
    box(1f, 2.5f, 42f, 36f, INK.copy(alpha = 0.22f), 9f)
    for (x in listOf(-14f, 0f, 14f)) for (y in listOf(-14.5f, 14.5f)) { box(x, y, 10f, 7f, INK, 2.5f); box(x, y, 3f, 7f, Color(0xFF5A6090), 1f) }
    box(0f, 0f, 38f, 24f, INK, 7f); box(0f, 0f, 35.5f, 21.5f, CREAM, 6f); box(-8f, 0f, 14f, 21.5f, color, 4f); box(-8f, 0f, 1.5f, 21.5f, INK.copy(alpha = 0.35f), 0f); box(-8f, 0f, 14f, 1.5f, INK.copy(alpha = 0.35f), 0f)
    box(15.5f, -7f, 4f, 5f, GOLD, 1.5f); box(15.5f, 7f, 4f, 5f, GOLD, 1.5f); val s = k.dp.toPx(); drawCircle(INK, 5.2f * s, Offset(o.x + 6.5f * s, o.y)); drawCircle(color, 3.4f * s, Offset(o.x + 6.5f * s, o.y)) }

/** A few quiet stars. */
internal fun DrawScope.stars(seed: Int = 7, n: Int = 46) { val r = Random(seed); repeat(n) { val o = Offset(size.width * r.nextFloat(), size.height * r.nextFloat()); drawCircle(Color.White.copy(alpha = 0.15f + 0.45f * r.nextFloat()), (0.7f + 1.1f * r.nextFloat()).dp.toPx(), o) } }

/** A ball in the space it is given, touched by one finger. The finger's place is told in pixels, with the ball it lies on. */
@Composable
internal fun BoxWithConstraintsScope.Globe(orb: Orb, tag: String, says: String, most: Int = 118, step: Any? = Unit, awake: Awake? = null, middle: Offset = Offset(0.5f, 0.5f), room: Float = 0f, onDown: (Offset) -> Boolean = { false }, onMove: (at: Offset, by: Offset) -> Unit = { _, _ -> }, onUp: (at: Offset, tapped: Boolean) -> Unit = { _, _ -> }, spots: @Composable () -> Unit = {}, draw: DrawScope.(Orb) -> Unit) {
    val d = LocalDensity.current; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat()
    remember(orb, w, h, d, middle, most) { orb.c = Offset(w * middle.x, h * middle.y); orb.r = with(d) { min(min(w / 2 - 18.dp.toPx(), h / 2 - (16 + room).dp.toPx()), maxOf((most * 1.18f).dp.toPx(), w * 0.34f)).coerceAtLeast(30.dp.toPx()) }; true }
    Canvas(Modifier.fillMaxSize().clipToBounds().testTag(tag).semantics { contentDescription = says }.let { if (awake != null) it.wakes(awake) else it }.fingerFor(step, onDown, onMove, onUp)) { draw(orb) }
    spots() }

/** Words on a ball: a pale plate behind them, so that they can be read over craters and paint. */
internal fun DrawScope.plate(set: GeoSetter, text: String, at: Offset, size: Float = 17f, color: Color = INK, ground: Color = CREAM.copy(alpha = 0.92f)) { val st = display(size.sp, color); val b = set.set(text, st); val px = 6.dp.toPx(); val py = 4.dp.toPx(); val o = Offset(at.x.coerceIn(b.w / 2 + px + 2, maxOf(b.w / 2 + px + 2, this.size.width - b.w / 2 - px - 2)), at.y.coerceIn(b.h / 2 + py + 2, maxOf(b.h / 2 + py + 2, this.size.height - b.h / 2 - py - 2)))
    drawRoundRect(ground, Offset(o.x - b.w / 2 - px, o.y - b.h / 2 - py), Size(b.w + 2 * px, b.h + 2 * py), CornerRadius(7.dp.toPx())); geo(set, text, o, st) }

/** A flat piece of ground with its middle at [mid]; one step is [step] pixels. */
internal fun flat(size: Size, mid: P, step: Float) = Plot(androidx.compose.ui.geometry.Rect(Offset.Zero, size), Span(mid - P(size.width / step / 2, size.height / step / 2), mid + P(size.width / step / 2, size.height / step / 2)))
