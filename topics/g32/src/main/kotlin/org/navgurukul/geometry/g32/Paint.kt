package org.navgurukul.geometry.g32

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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Scene3
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.core.learn.Life
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

// Card, tape, crates, fruit: everything that is drawn with a pen.

/** Space seen from [turn] and [lift] with the point [about] at [middle] on the screen, one step being [unit] pixels. */
internal fun sight(turn: Double, lift: Double, about: V3, middle: Offset, unit: Float) = Scene3(Plot(Rect(middle - Offset(unit / 2, unit / 2), Size(unit, unit)), Span(P(-0.5, -0.5), P(0.5, 0.5))), turn, lift, about)

/** The paints of one kind of card. */
internal class Card(val out: Color, val ins: Color, val tape: Color, val line: Color, val cut: Color, val fold: Color) { companion object {
    val KRAFT = Card(Color(0xFFD1A06A), Color(0xFFE6C598), Color(0xFFF2DDB4), Color(0xFF4A2E12), Color(0xFFE5382A), Color(0xFF1C8C7E))
    val WHITE = Card(Color(0xFFF3EDE0), Color(0xFFFFFBF1), Color(0xFFFFFFFF), Color(0xFF3A4A45), Color(0xFFE5382A), Color(0xFF1C8C7E))
    val BLUE = Card(Color(0xFF2F78B7), Color(0xFFF6FAFF), Color(0xFFDDEBF7), Color(0xFF1B2C37), Color(0xFFD9301F), Color(0xFF07877A))
    val MANGO = Card(Color(0xFFF08A24), Color(0xFFFFE3A6), Color(0xFFFFF0C9), Color(0xFF50270A), Color(0xFFD9301F), Color(0xFF1C7A6B))
    val GLASS = Card(Color(0xFF8CCFC4), Color(0xFFB7E3DB), Color(0xFFDDF4EF), Color(0xFF17423C), Color(0xFFE5382A), Color(0xFF07665E)) } }

internal fun outward(f: List<V3>) = ((f[1] - f[0]) cross (f[2] - f[1])).unit
/** Light comes over the left shoulder: 0 in the dark, 1 full on. */
internal fun light(v: Scene3, n: V3) = max(0.0, (n dot v.right) * -0.45 + (n dot v.up) * 0.62 + (n dot v.toward) * 0.64).toFloat()
internal fun shaded(c: Color, l: Float) = if (l > 0.8f) lerp(c, Color.White, (l - 0.8f) * 0.7f).copy(alpha = c.alpha) else lerp(c, Color(0xFF1B0D16), (0.8f - l) * 0.55f).copy(alpha = c.alpha)

/** The order in which flat pieces are painted: the furthest first, judged by which side of each other's plane they lie on. */
internal fun order(v: Scene3, fs: List<List<V3>>, which: List<Int> = fs.indices.toList()): List<Int> { val e = 1e-6
    val n = which.associateWith { i -> outward(fs[i]).let { if (it dot v.toward < 0) -it else it } }
    fun over(a: Int, b: Int) = fs[b].all { (it - fs[a][0]) dot n.getValue(a) >= -e } && fs[b].any { (it - fs[a][0]) dot n.getValue(a) > e } || fs[a].all { (it - fs[b][0]) dot n.getValue(b) <= e } && fs[a].any { (it - fs[b][0]) dot n.getValue(b) < -e }
    val left = which.sortedBy { i -> fs[i].sumOf { v.near(it) } / fs[i].size }.toMutableList(); val out = ArrayList<Int>(left.size)
    while (left.isNotEmpty()) { val i = left.firstOrNull { a -> left.all { b -> a == b || over(a, b) || !over(b, a) } } ?: left[0]; left.remove(i); out += i }; return out }

internal fun Path.shape(o: List<Offset>, close: Boolean = true): Path { rewind(); o.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }; if (close) close(); return this }
/** Part of the shape so far, going the same way round as the others, so that overlapping shadows are not darker. */
private fun Path.also(o: List<Offset>) { val s = o.indices.sumOf { i -> val a = o[i]; val b = o[(i + 1) % o.size]; (a.x * b.y - a.y * b.x).toDouble() }; (if (s > 0) o else o.reversed()).forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }; close() }
/** The soft shadow of flat pieces on the floor. */
internal fun DrawScope.shade(v: Scene3, fs: List<List<V3>>, path: Path, color: Color = Color(0x47000A12), floor: Double = 0.0) { if (v.toward.z < 0.04) return; path.rewind(); for (f in fs) if (f.isNotEmpty()) path.also(f.map { p -> val z = p.z - floor; v.at(V3(p.x + z * 0.34 + 0.02, p.y + z * 0.20 - 0.02, floor)) }); drawPath(path, color) }
/** Flagstones: they turn with the eye, so one feels the turning. */
internal fun DrawScope.floor(v: Scene3, color: Color, step: Double = 1.6, far: Int = 6, z: Double = 0.0) { if (v.toward.z < 0.1) return; val w = 1.5.dp.toPx(); val m = far * step
    for (i in -far..far) { drawLine(color, v.at(V3(i * step, -m, z)), v.at(V3(i * step, m, z)), w); drawLine(color, v.at(V3(-m, i * step, z)), v.at(V3(m, i * step, z)), w) } }

/** Part of a side, moved a little towards the middle of its panel. */
internal fun lip(a: Offset, b: Offset, c: Offset, by: Float): Pair<Offset, Offset> { val d = b - a; val l = d.getDistance().coerceAtLeast(1e-3f); var n = Offset(-d.y, d.x) / l; if ((c - a).let { it.x * n.x + it.y * n.y } < 0) n = -n; val u = d / l * by; return a + n * by + u to b + n * by - u }
/** How far a finger at [p] is from the piece a to b. */
internal fun off(p: Offset, a: Offset, b: Offset): Float { val d = b - a; val l = d.getDistanceSquared(); val t = if (l < 1e-6f) 0f else (((p - a).x * d.x + (p - a).y * d.y) / l).coerceIn(0f, 1f); return (p - a - d * t).getDistance() }
internal val DASH = PathEffect.dashPathEffect(floatArrayOf(13f, 12f))
internal fun DrawScope.strokes(path: Path, o: List<Offset>, gap: Float, color: Color, width: Float) { val l = o.minOf { it.x }; val r = o.maxOf { it.x }; val t = o.minOf { it.y }; val b = o.maxOf { it.y }; path.shape(o); clipPath(path) { var x = l - (b - t); while (x < r) { drawLine(color, Offset(x, b), Offset(x + (b - t), t), width); x += gap } } }

/** A place on a four-sided panel: u along its first side, v up from it. */
internal fun List<Offset>.at(u: Double, v: Double): Offset = this[0] + (this[1] - this[0]) * u.toFloat() + (this[3] - this[0]) * v.toFloat()
/** What is printed on the outside of a carton: arrows for this way up, a fruit, a label. */
internal fun DrawScope.print(o: List<Offset>, kind: Int, path: Path, color: Color) { if (o.size != 4) return; val w = Stroke(((o[1] - o[0]).getDistance() * 0.028f).coerceAtLeast(1.5f), cap = StrokeCap.Round, join = StrokeJoin.Round)
    when (kind) { 2, 4 -> { for (x in listOf(0.36, 0.64)) { path.shape(listOf(o.at(x, 0.30), o.at(x, 0.70)), false); drawPath(path, color, style = w); path.shape(listOf(o.at(x - 0.09, 0.57), o.at(x, 0.70), o.at(x + 0.09, 0.57)), false); drawPath(path, color, style = w) }; path.shape(listOf(o.at(0.24, 0.22), o.at(0.76, 0.22)), false); drawPath(path, color, style = w) }
        3, 5 -> { path.shape(List(24) { val a = it * PI / 12; o.at(0.5 + 0.21 * cos(a), 0.47 + 0.19 * sin(a)) }); drawPath(path, color, style = w); for (d in listOf(-0.11, 0.0, 0.11)) { path.shape(listOf(o.at(0.5, 0.64), o.at(0.5 + d, 0.76 - kotlin.math.abs(d) * 0.4)), false); drawPath(path, color, style = w) } }
        1 -> { path.shape(listOf(o.at(0.0, 0.46), o.at(1.0, 0.46), o.at(1.0, 0.54), o.at(0.0, 0.54))); drawPath(path, Color(0x55FFF3D6)) } } }

/** What the learner's own mat will hold. */
internal class Goods(val name: String, val skin: Color, val leaf: Color) { companion object {
    private val TOMATO = Goods("tomatoes", Color(0xFFE8432F), Color(0xFF4E9A2F)); private val MANGO = Goods("mangoes", Color(0xFFF7A823), Color(0xFF4E9A2F)); private val LIME = Goods("limes", Color(0xFFA5CB3A), Color(0xFF3F7F2A)); private val ONION = Goods("onions", Color(0xFFB2477A), Color(0xFFE2B36B)); private val FLOWER = Goods("marigolds", Color(0xFFFF9A1F), Color(0xFF4E9A2F)); private val ORANGE = Goods("oranges", Color(0xFFFF8A1E), Color(0xFF4E9A2F))
    fun of(l: Life) = when (l) { Life.FARM, Life.TRAVEL -> MANGO; Life.COOKING, Life.SCIENCE -> ONION; Life.ART, Life.MUSIC -> FLOWER; Life.SPORT, Life.PHONE -> ORANGE; Life.NATURE, Life.MONEY -> LIME; else -> TOMATO } } }
/** One fruit, from above. */
internal fun DrawScope.fruit(c: Offset, r: Float, g: Goods, path: Path, turn: Double = 0.3) { drawCircle(Color(0x33000A12), r, c + Offset(r * 0.22f, r * 0.26f)); drawCircle(lerp(g.skin, Color.Black, 0.18f), r, c); drawCircle(g.skin, r * 0.9f, c - Offset(r * 0.06f, r * 0.08f)); drawCircle(Color(0x66FFFFFF), r * 0.24f, c - Offset(r * 0.36f, r * 0.42f))
    path.rewind(); for (i in 0 until 10) { val a = turn + i * PI / 5; val q = r * if (i % 2 == 0) 0.46f else 0.13f; val p = c + Offset((q * cos(a)).toFloat(), (q * sin(a)).toFloat()); if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y) }; path.close(); drawPath(path, g.leaf) }
/** Where fruit lies on a mat: a few on every panel, never quite in rows. */
internal fun scatter(cells: Int, rng: Random): List<Triple<Int, Double, Double>> = (0 until cells).flatMap { c -> listOf(0.3 to 0.32, 0.7 to 0.34, 0.49 to 0.7).map { (x, y) -> Triple(c, x + (rng.nextDouble() - 0.5) * 0.12, y + (rng.nextDouble() - 0.5) * 0.12) } }

/** The bulb over the stall: a pool of warm light on the stones. */
internal fun lamp(size: Size, c: Color = Color(0xFFFFC871)) = Brush.radialGradient(0f to c.copy(alpha = 0.42f), 0.45f to c.copy(alpha = 0.16f), 1f to Color.Transparent, center = Offset(size.width * 0.5f, size.height * 0.5f), radius = size.width * 0.78f)
internal fun DrawScope.arrowHead(tip: Offset, dir: Offset, color: Color, r: Float, width: Float) { val l = dir.getDistance().coerceAtLeast(1e-3f); val u = dir / l; val n = Offset(-u.y, u.x); drawLine(color, tip, tip - u * r + n * r * 0.7f, width, StrokeCap.Round); drawLine(color, tip, tip - u * r - n * r * 0.7f, width, StrokeCap.Round) }
