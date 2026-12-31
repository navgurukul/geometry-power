package org.navgurukul.geometry.g04

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.kit.geo.GeoSetter
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** What a figure lies on, and the ink that can be read there. */
internal class Ground(val sky: Brush, val light: Boolean, val patch: Color, val ink: Color, val mark: Color, val ask: Color) { val words get() = if (light) Hue.cream else Hue.ink; val glow get() = if (light) Hue.gold else Color(0xFF9A2F5E) }
private fun down(vararg c: Long) = Brush.verticalGradient(c.map { Color(it) })
internal val Skin.ground: Ground get() = GROUNDS.getValue(this)
private val GROUNDS = mapOf(
    Skin.ROPE to Ground(Hue.dusk, true, Color(0xAA12152F), Hue.cream, Hue.gold, Color(0xFFFF9DBB)),
    Skin.ROAD to Ground(down(0xFFEAF3D8, 0xFFCFE3B4), false, Color(0xE6FFFFFF), Hue.ink, Color(0xFF1C6E8C), Color(0xFFC2326B)),
    Skin.WOOD to Ground(down(0xFFFBF1E0, 0xFFEBD6B5), false, Color(0xE6FFFFFF), Hue.ink, Color(0xFF23698F), Color(0xFFB5305F)),
    Skin.ROTI to Ground(down(0xFF31505A, 0xFF1E333C), true, Color(0xD9FFFFFF), Hue.ink, Color(0xFF1C6E8C), Color(0xFFB5305F)),
    Skin.LIGHT to Ground(down(0xFF14141F, 0xFF26222F), true, Color(0xB314141F), Hue.cream, Color(0xFF8FCBFF), Color(0xFFFF9DBB)),
    Skin.RANGOLI to Ground(down(0xFFA6503A, 0xFF7E3527), true, Color(0x99401710), Hue.cream, Hue.gold, Color(0xFFFFB8CF)))

/**
 * Lines that meet, placed on the screen. [dirs] is the direction of every ray and [pairs] the rays that are one straight line; [arms] how much of [r] each one reaches.
 * Straight is drawn straight, whatever the sizes say.
 */
internal class Lines(val c: Offset, val r: Float, val u: Float, val dirs: List<Double>, val pairs: List<Pair<Int, Int>>, val arms: List<Double> = List(dirs.size) { 1.0 }, val side: Float = Skin.ROPE.side) {
    val n get() = dirs.size; fun dir(i: Int) = dirs[i.mod(n)]; fun tip(i: Int) = c + ray(dir(i)) * (r * arms[i.mod(n)])
    fun open(i: Int, to: Int = i + 1) = norm(dir(to) - dir(i)).let { if (it == 0.0) 360.0 else it }
    fun mid(i: Int, to: Int = i + 1) = dir(i) + open(i, to) / 2
    val halves = dirs.indices.filter { i -> pairs.none { it.first == i || it.second == i } }
    /** Where a patch of this size sits in the corner from ray [i] to ray [to], clear of both. */
    fun seat(box: Size, i: Int, to: Int = i + 1, least: Float = 54f, most: Float = 118f) = c + ray(mid(i, to)) * clear(mid(i, to), open(i, to), box, side * u, least * u, most * u, 13 * u)
    /** The corner under a finger, or null when it is too far out. */
    fun at(p: Offset): Int? { if (!close(p, c, r * 1.12f)) return null; val d = dirOf(p - c); return dirs.indices.minByOrNull { norm(d - dir(it)) } }
    companion object {
        /** The meeting [m] turned by [turn]; [k] from 0 to 1 slides it into [to], which has the same ropes in the same order. */
        fun of(c: Offset, r: Float, u: Float, m: Meet, turn: Double, arms: List<Double> = List(m.n) { 1.0 }, to: Meet = m, k: Float = 0f, side: Float = Skin.ROPE.side) = Lines(c, r, u, m.rays.indices.map { mix(m.rays[it].toDouble(), to.rays[it].toDouble(), k) + turn }, m.pairs, arms, side) } }

/** How far a line of this kind reaches to either side of its own middle. */
internal val Skin.side get() = when (this) { Skin.ROPE -> 3.5f; Skin.ROAD -> 13.5f; Skin.WOOD -> 10.5f; Skin.ROTI -> 2.5f; else -> 4.5f }
/** [text] in the corner from ray [i] to ray [to], where neither side runs through it. */
internal fun DrawScope.number(l: Lines, i: Int, set: GeoSetter, text: String, size: Float, color: Color, patch: Color, alpha: Float = 1f, to: Int = i + 1, least: Float = 54f) = tag(set, text, l.seat(set.box(text, size, density), i, to, least), size, color, patch, alpha)
/** What a reason leans on: an arc over every stretch of corners it speaks of. One side of a line is half a turn, corners across are two arcs face to face, and all the way round is a ring. */
internal fun DrawScope.grounds(l: Lines, m: Meet, cs: Set<Int>, r: Float, color: Color, k: Float = 1f) { if (cs.isEmpty() || k <= 0f) return; for (run in m.runs(cs)) { val a = l.dir(run.first()); val by = if (run.size == l.n) 360.0 else l.open(run.first(), run.last() + 1); val cut = if (by >= 359) 0.0 else 2.5; arcLine(l.c, r * l.u, a + cut, (by - 2 * cut) * k, color, 4.2f * l.u)
    if (cut > 0 && k >= 1f) for (e in listOf(a + cut, a + by - cut)) drawLine(color, l.c + ray(e) * ((r - 6) * l.u), l.c + ray(e) * ((r + 6) * l.u), 4.2f * l.u, StrokeCap.Round) } }

/** The lines themselves, made of [skin]. */
internal fun DrawScope.lines(l: Lines, skin: Skin) { val u = l.u; val c = l.c
    fun each(draw: (Offset, Offset, Boolean) -> Unit) { for ((a, b) in l.pairs) draw(l.tip(a), l.tip(b), true); for (h in l.halves) draw(c, l.tip(h), false) }
    when (skin) {
        Skin.ROPE -> { for (h in l.halves) rope(c + ray(l.dir(h)) * (13 * u), l.tip(h), u); each { a, b, w -> if (w) rope(a, b, u) }; post(c, u); for (h in l.halves) knot(c + ray(l.dir(h)) * (13 * u), u); for (i in l.dirs.indices) { drawCircle(Hue.wood, 6.5f * u, l.tip(i)); drawCircle(Hue.woodLight, 4 * u, l.tip(i)) } }
        Skin.ROAD -> { val dash = dashed(9 * u, 9 * u); each { a, b, _ -> drawLine(Color(0xFFB9A98C), a, b, 27 * u) }; each { a, b, _ -> drawLine(Color(0xFF6B7078), a, b, 22 * u) }; drawCircle(Color(0xFF6B7078), 11.5f * u, c)
            for (i in l.dirs.indices) { val d = ray(l.dir(i)); drawLine(Color(0xFFFFF6D8), c + d * (24 * u), l.tip(i), 1.8f * u, pathEffect = dash) }; drawCircle(Color(0xFFFFF6D8), 3 * u, c) }
        Skin.WOOD -> { each { a, b, _ -> plank(a, b, u) }; drawCircle(Color(0x44000000), 7.5f * u, c + Offset(0f, 1.5f * u)); drawCircle(Color(0xFF8F979E), 7 * u, c); drawCircle(Color(0xFFD5DBDF), 5 * u, c - Offset(0.8f * u, 0.8f * u)); drawLine(Color(0xFF59626A), c - Offset(3.4f * u, 1.5f * u), c + Offset(3.4f * u, 1.5f * u), 1.6f * u) }
        Skin.ROTI -> { each { a, b, _ -> drawLine(Color(0xFF274049), a, b, 4.5f * u) } }
        Skin.LIGHT -> { each { a, b, _ -> drawLine(Color(0x22FFE9A8), a, b, 18 * u, StrokeCap.Round); drawLine(Color(0x44FFE9A8), a, b, 9 * u, StrokeCap.Round); drawLine(Color(0xFFFFF3C9), a, b, 3 * u, StrokeCap.Round) }; drawCircle(Color(0x66FFF3C9), 9 * u, c); drawCircle(Color.White, 3.4f * u, c) }
        Skin.RANGOLI -> { each { a, b, _ -> powder(a, b, u) }; for (i in 0 until 8) drawCircle(Color(0xFFFFF7EC), 1.8f * u, c + ray(45.0 * i) * (9 * u)); drawCircle(Color(0xFFFFF7EC), 4 * u, c) } } }
/** What lies under the lines: water, bread, nothing. Drawn before corners are painted. */
internal fun DrawScope.under(l: Lines, skin: Skin) { val u = l.u; when (skin) {
    Skin.ROPE -> { drawCircle(Color(0x33000022), l.r + 6 * u, l.c); drawCircle(Deep.at(l.c.y, l.r, 0f), l.r + 2 * u, l.c); for (k in 1..3) drawCircle(Color.White.copy(alpha = 0.06f), l.r * k / 3.4f, l.c, style = Stroke(1.3f * u)) }
    Skin.ROTI -> { drawCircle(Color(0xFF9FB2B8), l.r + 16 * u, l.c); drawCircle(Color(0xFFCBD8DB), l.r + 12 * u, l.c); drawCircle(Color(0xFFB4C4C9), l.r + 4 * u, l.c); drawCircle(Color(0xFFE9C587), l.r, l.c); drawCircle(Color(0xFFD9A963), l.r, l.c, style = Stroke(5 * u)); for ((x, y, s) in TOAST) drawCircle(Color(0x55A5642C), s * u, l.c + Offset(x, y) * l.r) }
    else -> Unit } }
private val TOAST = Random(4).let { g -> List(22) { val a = g.nextDouble() * 360; val d = ray(a) * kotlin.math.sqrt(g.nextDouble()) * 0.88; Triple(d.x, d.y, 2.5f + 5f * g.nextFloat()) } }
private fun DrawScope.plank(a: Offset, b: Offset, u: Float) { val d = b - a; val l = d.getDistance().coerceAtLeast(1f); val e = d / l; val n = Offset(e.y, -e.x)
    drawLine(Color(0x33000000), a + Offset(0f, 3 * u), b + Offset(0f, 3 * u), 21 * u); drawLine(Color(0xFF9A6B3E), a, b, 21 * u); drawLine(Color(0xFFD9A86C), a + e * u, b - e * u, 18.5f * u); for (k in listOf(-5.5f, -1f, 4f)) drawLine(Color(0x55A06F3C), a + n * (k * u) + e * (4 * u), b + n * (k * u) - e * (4 * u), 1.1f * u) }
/** White powder let fall from between two fingers: solid in the middle, with grains beside it. */
internal fun DrawScope.powder(a: Offset, b: Offset, u: Float, color: Color = Color(0xFFFFF7EC)) { val d = b - a; val l = d.getDistance(); if (l < 1f) return; val e = d / l; val n = Offset(e.y, -e.x); drawLine(color.copy(alpha = 0.28f), a, b, 8 * u, StrokeCap.Round); drawLine(color, a, b, 4.2f * u, StrokeCap.Round)
    var s = 0f; var i = 0; while (s < l) { drawCircle(color.copy(alpha = 0.75f), (0.6f + 0.5f * (i % 3)) * u, a + e * s + n * ((GRAIN[i % GRAIN.size] * 6.5f) * u)); s += 4.5f * u; i++ } }
private val GRAIN = Random(9).let { g -> FloatArray(41) { g.nextFloat() * 2 - 1 } }

// ------------------------------------------------------------------------------------------------ corners and what is laid on them

/** The given corner: a wedge and an arc in its own colour, with its size. */
internal fun DrawScope.told(l: Lines, i: Int, g: Ground, set: GeoSetter, text: String, size: Float = 22f, alpha: Float = 1f) { arcLine(l.c, 34 * l.u, l.dir(i), l.open(i), g.mark.copy(alpha = alpha), 3 * l.u); number(l, i, set, text, size, g.ink, g.patch, alpha) }
/** The corner that is asked about, from ray [i] on to ray [to]. */
internal fun DrawScope.wanted(l: Lines, i: Int, to: Int, g: Ground, pulse: Float = 0f) { wedge(l.c, 84 * l.u, l.dir(i), l.open(i, to), g.ask.copy(alpha = 0.30f + 0.10f * pulse)); arcLine(l.c, 84 * l.u, l.dir(i), l.open(i, to), g.ask, 3 * l.u) }

/**
 * A cloth cut [said]° wide, laid on a corner that is [open]° wide, starting at direction [from]. Too small leaves a gap where the ground shows; too big ruffles up over the next line; the right one lies flat.
 * [k] from 0 to 1 unfolds it.
 */
internal fun DrawScope.cloth(c: Offset, r: Float, u: Float, from: Double, open: Double, said: Double, color: Color, k: Float = 1f, gap: Color = Color(0xFFFF5D73), edge: Color = Color(0x66000000)) { val lie = minOf(said, open) * k; wedge(c, r, from, lie, color); arcLine(c, r - 5 * u, from + 2, (lie - 4).coerceAtLeast(0.0), Color.White.copy(alpha = 0.75f), 1.6f * u, dash = true); drawLine(edge, c, c + ray(from + lie) * r, 1.6f * u)
    if (k < 0.98f) return
    if (said < open - 0.4) { wedge(c, r, from + said, open - said, gap.copy(alpha = 0.22f)); arcLine(c, r, from + said, open - said, gap, 3 * u, dash = true); var a = from + said + 4; while (a < from + open - 2) { drawLine(gap.copy(alpha = 0.6f), c + ray(a) * (r * 0.42f), c + ray(a) * (r * 0.94f), 1.4f * u); a += 8 } }
    else if (said > open + 0.4) { val over = minOf(said - open, 300.0); val n = (over / 7).toInt().coerceIn(2, 40); val p = scrap; p.rewind(); p.moveTo(c.x, c.y); for (i in 0..n * 4) { val a = from + open + over * i / (n * 4); val w = r * (0.94f + 0.055f * sin(i * PI / 2).toFloat()); val o = c + ray(a) * w; p.lineTo(o.x, o.y) }; p.close(); drawPath(p, color.copy(alpha = 0.62f)); drawPath(p, gap, style = Stroke(2 * u))
        for (i in 1 until n) { val a = from + open + over * i / n; drawLine(gap.copy(alpha = 0.5f), c + ray(a) * (r * 0.3f), c + ray(a) * (r * 0.9f), 1.6f * u) } } }

/** Two corners at two different places on one line: the picture for "on a line, so 180" where that says nothing. */
internal class Bends(val a: Offset, val b: Offset, val one: Offset, val two: Offset, val u: Float, val turn: Double, val p: Double, val x: Double, val arm: Float)
internal fun bends(c: Offset, r: Float, u: Float, turn: Double, p: Double, x: Double): Bends { val d = ray(turn); return Bends(c - d * r, c + d * r, c + d * (r * 0.42f), c - d * (r * 0.42f), u, turn, p, x, r * 0.72f) }
internal fun DrawScope.bends(b: Bends, skin: Skin) { val l = listOf(Lines(b.one, b.arm, b.u, listOf(b.turn + b.p), emptyList()), Lines(b.two, b.arm, b.u, listOf(b.turn + 180 - b.x), emptyList()))
    when (skin) { Skin.ROPE -> { for (h in l) rope(h.c, h.tip(0), b.u); rope(b.a, b.b, b.u); for (h in l) { knot(h.c, b.u); drawCircle(Hue.woodLight, 5 * b.u, h.tip(0)) } }
        Skin.ROAD -> { val w = Color(0xFF6B7078); for (h in l) drawLine(Color(0xFFB9A98C), h.c, h.tip(0), 27 * b.u); drawLine(Color(0xFFB9A98C), b.a, b.b, 27 * b.u); for (h in l) drawLine(w, h.c, h.tip(0), 22 * b.u); drawLine(w, b.a, b.b, 22 * b.u) }
        Skin.WOOD -> { for (h in l) plank(h.c, h.tip(0), b.u); plank(b.a, b.b, b.u) }
        Skin.LIGHT -> { for (h in l) { drawLine(Color(0x44FFE9A8), h.c, h.tip(0), 9 * b.u, StrokeCap.Round); drawLine(Color(0xFFFFF3C9), h.c, h.tip(0), 3 * b.u, StrokeCap.Round) }; drawLine(Color(0x44FFE9A8), b.a, b.b, 9 * b.u, StrokeCap.Round); drawLine(Color(0xFFFFF3C9), b.a, b.b, 3 * b.u, StrokeCap.Round) }
        else -> { for (h in l) powder(h.c, h.tip(0), b.u); powder(b.a, b.b, b.u) } } }
/** One of the two bends: its arc, and its number clear of both sides. */
internal fun DrawScope.bendTag(set: GeoSetter, g: Ground, at: Offset, from: Double, open: Double, text: String, asked: Boolean, u: Float, side: Float) { arcLine(at, 30 * u, from, open, if (asked) g.ask else g.mark, 3 * u); tag(set, text, at + ray(from + open / 2) * clear(from + open / 2, open, set.box(text, 21f, density), side * u, 50 * u, 100 * u), 21f, g.ink, g.patch) }
internal fun DrawScope.inside(p: Path, draw: DrawScope.() -> Unit) = clipPath(p, block = draw)

