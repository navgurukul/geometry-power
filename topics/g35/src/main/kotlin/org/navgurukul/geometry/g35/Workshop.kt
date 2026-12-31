package org.navgurukul.geometry.g35

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin

/** The big elephant while it is made: how far it has been pulled each way, and from where we look at it. */
@Stable internal class Potter(val k: Double, val up: Ease, val long: Ease, val wide: Ease, val turn: Ease, val under: Ease, val sag: Ease, val legs: Ease) {
    var held by mutableStateOf<Way?>(null); var walking by mutableStateOf(false)
    enum class Way { UP, LONG, WIDE }
    fun of(w: Way) = when (w) { Way.UP -> up; Way.LONG -> long; Way.WIDE -> wide }
    val pull get() = Pull(up.v, long.v, wide.v, legs.v, sag.v)
    val busy get() = up.busy || long.busy || wide.busy || turn.busy || under.busy || sag.busy
    /** As seen from the side, it is the chalk outline. */
    val fits get() = up.v == k && long.v == k
    val done get() = fits && wide.v == k
    /** Turned far enough to see how thin it is. */
    val seen get() = abs(sin(turn.v * PI / 180)) > 0.5
    val lift get() = mix(17 * abs(sin(turn.v * PI / 180)), -48.0, under.v)
    /** Pulled to the nearest half, so that bags are whole or half. */
    fun settle(w: Way, most: Double = k) { val e = of(w); e.go((Math.round(e.v * 2) / 2.0).coerceIn(1.0, most), 160) }
}
@Composable internal fun rememberPotter(k: Double, still: Boolean, start: Pull = Pull(), turn: Double = 0.0): Potter { val s = rememberCoroutineScope(); return remember { fun e(v: Double) = Ease(v, s, still)
    Potter(k, e(start.up), e(start.long), e(start.wide), e(turn), e(0.0), e(0.0), e(1.0)) } }

/** Where things stand: the small one left, the big one right, the bags on the bench below. [alone]: only the big one. */
internal class Ground(val area: Size, val k: Double, val dp: Float, val alone: Boolean = false, bench: Float = 0.40f) { val floor = area.height * (1 - bench)
    val u = min(area.width * 0.95f / (if (alone) 1.4 * k + 0.25 else 1.4 * (1 + k) + 0.32).toFloat(), (floor - 20 * dp) / (k * 1.10).toFloat())
    private val left = (area.width - u * (if (alone) 1.4 * k else 1.4 * (1 + k) + 0.22).toFloat()) / 2
    val small = Offset(left + 0.58f * u, floor); val bigAt = Offset(if (alone) left + (0.58 * k * u).toFloat() else (left + (1.62 + 0.58 * k) * u).toFloat(), floor)
    fun look(o: Offset, p: Potter) = Look3(mix(p.turn.v, if (p.turn.v < 0) -28.0 else 28.0, p.under.v), p.lift, o - Offset(0f, (p.under.v * u * 0.42 * (if (o == small) 1.0 else k)).toFloat()), u)
    /** One bag on the bench, and where the block of them stands. */
    val bag = min((area.height - floor - 26 * dp) / (k * 1.34).toFloat(), 34 * dp); val bags = Look3(-32.0, 24.0, Offset((bag * k * 0.80f).toFloat() + 22 * dp, area.height - (0.36 * k * bag).toFloat() - 8 * dp), bag) }

/** What the hand holds: the three knobs, each at the middle of the side it pulls. */
internal object Knobs { private val AT = mapOf(Potter.Way.UP to floatArrayOf(-0.09f, 0f, 0.93f), Potter.Way.LONG to floatArrayOf(-0.60f, 0f, 0.62f), Potter.Way.WIDE to floatArrayOf(-0.09f, -0.27f, 0.60f))
    private fun out(w: Potter.Way, see: Look3) = when (w) { Potter.Way.UP -> floatArrayOf(0f, 0f, 1f); Potter.Way.LONG -> floatArrayOf(-1f, 0f, 0f); else -> floatArrayOf(0f, if (see.ct >= 0) -1f else 1f, 0f) }
    /** The way it goes on the screen, for one height more. */
    fun way(w: Potter.Way, see: Look3): Offset { val o = out(w, see); return Offset(see.u * (o[0] * see.ct + o[1] * see.st), -see.u * (-o[0] * see.sl * see.st + o[1] * see.sl * see.ct + o[2] * see.cl)) }
    fun at(w: Potter.Way, see: Look3, p: Pull, dp: Float): Offset { val a = AT.getValue(w); val y = if (w == Potter.Way.WIDE) out(w, see)[1] * 0.27f else a[1]; val o = see.at(a[0] * p.long, y * p.wide, (a[2] - 0.24 * p.sag) * p.up); val d = way(w, see); return o + d / d.getDistance().coerceAtLeast(1f) * (if (w == Potter.Way.WIDE) 4 * dp else 17 * dp) }
    fun shows(w: Potter.Way, see: Look3) = way(w, see).getDistance() > 0.30f * see.u
    /** How much a movement of the finger pulls. */
    fun pulled(w: Potter.Way, see: Look3, by: Offset): Double { val d = way(w, see); val reach = when (w) { Potter.Way.UP -> 0.93f; Potter.Way.LONG -> 0.60f; else -> 0.27f }; return ((by.x * d.x + by.y * d.y) / (d.getDistanceSquared() * reach)).toDouble() } }

/** All the drawing of the workshop, with what it keeps between frames. */
internal class Bench(private val dp: Float) { val brush = Brush35(); private val path = Path(); private var chalk: Path? = null; private var chalkU = 0f
    private val pen = Stroke(2.2f * dp, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(7 * dp, 5 * dp)))
    /** The wall, its lime wash in broad strokes, a shelf of pots and paint, and the bench in front. [top]: how high the work reaches; what does not fit above it is left out. */
    fun DrawScope.room(floor: Float, light: Light, bench: Boolean = true, top: Float = floor) { val c = Color.White; if (top > 128 * dp) shelfOn(minOf(top - 34 * dp, 118 * dp), light)
        for (i in 0..8) { val y = floor * (0.07f + 0.115f * i); val x = size.width * ((i * 37 % 60) / 100f - 0.1f); drawLine(c.copy(alpha = 0.022f), Offset(x, y), Offset(x + size.width * (0.4f + (i * 23 % 40) / 100f), y - 6 * dp), 26 * dp, StrokeCap.Round) }
        if (!bench) return; val top = Color(0xFF8A4A33); drawRect(Color(0xFF5B2A24), Offset(0f, floor), Size(size.width, size.height - floor)); drawRect(top, Offset(0f, floor), Size(size.width, 7 * dp)); drawRect(Color(0x33000000), Offset(0f, floor + 7 * dp), Size(size.width, 5 * dp))
        for (i in 1..3) { val y = floor + (size.height - floor) * i / 3.6f; drawLine(Color(0x24000000), Offset(0f, y), Offset(size.width, y - 3 * dp), 1.5f * dp) }; for (i in 0..5) { val x = size.width * ((i * 41 % 97) / 97f); val y = floor + (size.height - floor) * ((i * 29 % 83) / 90f + 0.1f); drawLine(Color(0x18FFFFFF), Offset(x, y), Offset(x + 34 * dp, y - 1 * dp), 1.2f * dp, StrokeCap.Round) } }
    /** Paint pots, brushes and a string of marigolds, in the half light. */
    private fun DrawScope.shelfOn(y: Float, light: Light) { val w = size.width; fun dim(c: Long, a: Float = 0.62f) = lerp(light.high, Color(c), a)
        val wood = dim(0xFF8A4A33); drawRect(Color(0x26000000), Offset(w * 0.07f, y + 6 * dp), Size(w * 0.50f, 9 * dp)); drawRect(wood, Offset(w * 0.05f, y), Size(w * 0.50f, 7 * dp)); for (x in listOf(0.11f, 0.47f)) { path.rewind(); path.moveTo(w * x, y + 7 * dp); path.lineTo(w * x + 9 * dp, y + 7 * dp); path.lineTo(w * x, y + 24 * dp); path.close(); drawPath(path, wood) }
        for ((i, col) in listOf(0xFFF6BC3AL, 0xFFC23A4AL, 0xFF7FB65AL).withIndex()) { val x = w * (0.10f + 0.085f * i); val r = 11 * dp; val h = 21 * dp; path.rewind(); path.moveTo(x - r * 0.86f, y - h); path.cubicTo(x - r * 1.35f, y - h * 0.55f, x - r * 1.1f, y, x - r * 0.7f, y); path.lineTo(x + r * 0.7f, y); path.cubicTo(x + r * 1.1f, y, x + r * 1.35f, y - h * 0.55f, x + r * 0.86f, y - h); path.close(); drawPath(path, dim(0xFFB4552F)); drawOval(dim(col, 0.8f), Offset(x - r * 0.86f, y - h - 3 * dp), Size(r * 1.72f, 6 * dp)) }
        val jar = w * 0.385f; for ((dx, lean) in listOf(-3f to -7f, 2f to 1f, 6f to 9f)) { val tip = Offset(jar + (dx + lean) * dp, y - 47 * dp); drawLine(dim(0xFFD9A76A), Offset(jar + dx * dp, y - 16 * dp), tip, 2.6f * dp, StrokeCap.Round); drawLine(dim(0xFF3B1B1C), tip, tip + Offset(lean * 0.25f * dp, -9 * dp), 4.6f * dp, StrokeCap.Round) }; drawRoundRect(dim(0xFFE9DCC0), Offset(jar - 10 * dp, y - 24 * dp), Size(21 * dp, 24 * dp), CornerRadius(3 * dp)); drawRect(dim(0xFF1E8A9A), Offset(jar - 10 * dp, y - 16 * dp), Size(21 * dp, 4 * dp))
        for (i in 0..15) { val t = i / 15f; val x = w * (0.64f + 0.34f * t); val hang = 4 * t * (1 - t); drawCircle(dim(if (i % 2 == 0) 0xFFFFA928 else 0xFFF2542D, 0.7f), 4.2f * dp, Offset(x, y - 44 * dp + 38 * dp * hang)) } }
    /** A potter's wheel under a figure. From below it is glass. */
    fun DrawScope.wheel(see: Look3, r: Float, glass: Boolean) { val ry = r * abs(see.sl); val o = see.at; val h = 5 * dp; if (glass) { drawOval(Color(0x3DBFF3FF), Offset(o.x - r, o.y - ry), Size(2 * r, 2 * ry)); drawOval(Color(0x99E9FCFF), Offset(o.x - r, o.y - ry), Size(2 * r, 2 * ry), style = Stroke(1.6f * dp)); return }
        drawOval(Color(0xFF3B1B1C), Offset(o.x - r, o.y - ry + h), Size(2 * r, 2 * ry + 1)); drawRect(Color(0xFF3B1B1C), Offset(o.x - r, o.y), Size(2 * r, h)); drawOval(Color(0xFFB98A5C), Offset(o.x - r, o.y - ry), Size(2 * r, 2 * ry + 1)); if (ry > 3 * dp) { drawOval(Color(0x40FFFFFF), Offset(o.x - r * 0.93f, o.y - ry * 0.93f), Size(r * 1.86f, ry * 1.86f), style = Stroke(1 * dp))
            for (i in 0..5) { val a = i * PI / 3; val c = cos(a).toFloat() * r / see.u; val s = sin(a).toFloat() * r / see.u; drawLine(Color(0x22000000), Offset(see.x(c * 0.7f, s * 0.7f), see.y(c * 0.7f, s * 0.7f, 0f)), Offset(see.x(c * 0.9f, s * 0.9f), see.y(c * 0.9f, s * 0.9f, 0f)), 2 * dp, StrokeCap.Round) } } }
    /** The outline of one [k] times as big, in chalk on the wall behind. */
    fun DrawScope.chalk(at: Offset, u: Float, k: Double, alpha: Float) { if (alpha <= 0.02f) return; val s = (u * k).toFloat(); val c = chalk.takeIf { chalkU == s } ?: Figures.outline(Figures.ELEPHANT, s).also { chalk = it; chalkU = s }; translate(at.x, at.y) { drawPath(c, Color(0xFFF7F3E8).copy(alpha = 0.10f * alpha)); drawPath(c, Color(0xFFF7F3E8).copy(alpha = 0.85f * alpha), style = pen) } }
    /** Only the outline of one [k] times as big, wherever it is dragged to. */
    private var shape: Path? = null; private val grown = Path(); private val by = androidx.compose.ui.graphics.Matrix()
    fun DrawScope.ghost(at: Offset, u: Float, k: Double) { val c = shape ?: Figures.outline(Figures.ELEPHANT, 100f).also { shape = it }; grown.rewind(); grown.addPath(c); by.reset(); by.translate(at.x, at.y); by.scale((u * k / 100).toFloat(), (u * k / 100).toFloat()); grown.transform(by); drawPath(grown, Color(0x24F7F3E8)); drawPath(grown, Color(0xFFF7F3E8), style = pen) }
    /** An elephant on its wheel. [k]: how wide the wheel is. */
    fun DrawScope.stands(see: Look3, p: Pull, k: Double, dressed: Boolean, tiles: Boolean = false, clay: (Dye) -> Dye = { it }) { val below = see.sl < -0.05f; if (!below) wheel(see, (0.66 * k * see.u).toFloat(), false)
        val b = Figures.ELEPHANT; val bare: (Dye) -> Dye = { if (!dressed && (it === Dye.GOLD || it === Dye.RED)) clay(Dye.CLAY) else clay(it) }; brush.beast(this, b, see, p, bare); if (dressed) brush.garland(this, b, see, p, 2.7f * dp)
        if (below) { wheel(see, (0.66 * k * see.u).toFloat(), true); if (tiles) soles(see, p) } }
    /** Its feet from below. A quarter of a tile was under each foot of the small one. */
    fun DrawScope.soles(see: Look3, p: Pull) { val b = Figures.ELEPHANT; val e = b.sole; fun at(x: Double, y: Double) = see.at(x, y, 0.0)
        for (s in b.soles) { val cx = s.x * p.long; val cy = s.y * p.wide; val hx = e * p.long; val hy = e * p.wide; path.rewind(); listOf(at(cx - hx, cy - hy), at(cx + hx, cy - hy), at(cx + hx, cy + hy), at(cx - hx, cy + hy)).forEachIndexed { i, o -> if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }; path.close(); drawPath(path, Color(0xFFFFD166)); drawPath(path, Color(0xFF6B2A12), style = Stroke(1.6f * dp, join = StrokeJoin.Round))
            for (i in 1 until ceil(p.long - 0.02).toInt()) drawLine(Color(0xFF6B2A12), at(cx - hx + 2 * e * i, cy - hy), at(cx - hx + 2 * e * i, cy + hy), 1.6f * dp); for (i in 1 until ceil(p.wide - 0.02).toInt()) drawLine(Color(0xFF6B2A12), at(cx - hx, cy - hy + 2 * e * i), at(cx + hx, cy - hy + 2 * e * i), 1.6f * dp) } }
    /** Tiles in a tray, whole ones counted: four quarters make one. */
    fun DrawScope.tiles(at: Offset, side: Float, p: Pull, most: Int) { val n = ceil(p.long - 0.02).toInt(); val m = ceil(p.wide - 0.02).toInt(); for (j in 0 until m) for (i in 0 until n) { val w = min(1.0, p.long - i).toFloat(); val h = min(1.0, p.wide - j).toFloat(); val o = at + Offset(i * side, j * side); drawRoundRect(Color(0xFF6B2A12), o, Size(side * w, side * h), CornerRadius(3 * dp)); if (side * w > 3 * dp && side * h > 3 * dp) drawRoundRect(Color(0xFFFFD166), o + Offset(1.3f * dp, 1.3f * dp), Size(side * w - 2.6f * dp, side * h - 2.6f * dp), CornerRadius(2 * dp)) } }
    fun DrawScope.tile(o: Offset, s: Float) { drawRoundRect(Color(0xFF6B2A12), o, Size(s, s), CornerRadius(3 * dp)); drawRoundRect(Color(0xFFFFD166), o + Offset(1.3f * dp, 1.3f * dp), Size(s - 2.6f * dp, s - 2.6f * dp), CornerRadius(2 * dp)) }
    /** What lies under four feet, pushed together: one tile. */
    fun DrawScope.quarters(at: Offset, s: Float) { val q = s / 2; for (j in 0..1) for (i in 0..1) tile(at + Offset(i * (q + 1 * dp), j * (q + 1 * dp)), q); val y = at.y + q; val x = at.x + s + 5 * dp; for (d in listOf(-3f, 3f)) drawLine(Color(0xFFFFF7EA), Offset(x, y + d * dp), Offset(x + 11 * dp, y + d * dp), 2.4f * dp, StrokeCap.Round); tile(Offset(x + 16 * dp, y - q), s) }
    /** Bags laid in rows on the bench. */
    fun DrawScope.shelf(n: Int, from: Offset, bag: Float, row: Int, pop: Float = 1f) { for (i in 0 until n) { val s = bag * (if (i == n - 1) 0.6f + 0.4f * pop else 1f); val o = Offset(from.x + (i % row) * bag * 1.42f, from.y + (i / row) * bag * 1.30f); brush.bag(this, Look3(-24.0, 20.0, o, s), -0.5f, -0.5f, 0f) } }
}
@Composable internal fun rememberBench(): Bench { val d = LocalDensity.current.density; return remember(d) { Bench(d) } }

/** Pulls the clay about: a knob near the finger is pulled, anything else walks us round. */
internal class Hands35(val potter: Potter, val may: () -> List<Potter.Way>, val walk: () -> Boolean, val most: () -> Double = { potter.k }, val see: () -> Look3, val dp: Float, val click: () -> Unit) { private var raw = 1.0
    fun down(o: Offset): Boolean { val v = see(); val near = may().filter { Knobs.shows(it, v) }.map { it to (Knobs.at(it, v, potter.pull, dp) - o).getDistance() }.minByOrNull { it.second }
        if (near != null && near.second < 34 * dp) { potter.held = near.first; raw = potter.of(near.first).v; potter.of(near.first).set(raw); return true }; if (walk()) { potter.walking = true; potter.turn.set(potter.turn.v); return true }; return false }
    fun move(by: Offset) { val w = potter.held; if (w != null) { raw += Knobs.pulled(w, see(), by); raw = raw.coerceIn(0.9, most() + 0.12); val v = magnet(raw.coerceIn(1.0, most())); if (v != potter.of(w).v) { if (v % 1.0 == 0.0) click(); potter.of(w).set(v) } } else if (potter.walking) potter.turn.set((potter.turn.v - by.x / dp * 0.55).coerceIn(-85.0, 85.0)) }
    /** Lets go without choosing the nearest half: where the clay ended, it stays. */
    fun free(w: Potter.Way) { potter.held = null; potter.walking = false; if (potter.of(w).v > most() - 0.12) potter.of(w).set(most()) }
    /** Gives the knob that was let go of. */
    fun up(): Potter.Way? { val w = potter.held; potter.held = null; potter.walking = false; w?.let { potter.settle(it, most()) }; return w } }
internal fun turned(e: Ease) = if (abs(e.v) > 1) sign(e.v) else 1.0
