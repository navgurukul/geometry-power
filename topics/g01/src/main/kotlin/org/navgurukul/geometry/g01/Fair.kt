package org.navgurukul.geometry.g01

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.abs
import kotlin.math.min
import kotlin.random.Random

// A small fair on the salt, from above: tents with striped roofs and a few people, well away from the ropes. A rope that is laid as it should be is hung with flags, all the way to where it runs out of sight.

/** Where the tents and the people stand: beside the row through [a] in direction [u], never on it, in a place [size] large. Worked out once. */
internal class Fair(size: Size, a: Offset, u: Offset, d: Float, seed: Int) { val tents = ArrayList<Offset>(); val folk = ArrayList<Pair<Offset, Offset>>()
    init { val r = Random(seed); fun far(o: Offset): Float { return abs((o - a).dot(u.left)) }; val w = size.width; val h = size.height
        val free = (0..40).map { Offset(44 * d + r.nextFloat() * (w - 88 * d), 44 * d + r.nextFloat() * (h - 88 * d)) }.filter { far(it) > 84 * d }.sortedByDescending { far(it) }
        for (o in free) if (tents.size < 2 && tents.all { (it - o).getDistance() > 130 * d && ((it - a).dot(u.left) > 0) != ((o - a).dot(u.left) > 0) }) tents += o
        for ((i, t) in tents.withIndex()) for (k in 0 until 2 - i) { val on = (a + u * (t - a).dot(u) - t).unit(); val o = t + on * (40 * d) + u * ((if (k == 0) -17 else 15) * d); if (far(o) > 40 * d) folk += o to on } } }

/** Tents, then the people who stand before them and look at the ropes. */
internal fun DrawScope.fair(f: Fair) { f.tents.forEachIndexed { i, o -> tent(o, (if (i == 0) 31 else 26) * density, if (i == 0) Salt.rani else Salt.sweet) }; f.folk.forEachIndexed { i, (o, u) -> walker(o, u, 0f, if (i == 0) Salt.blue else if (i == 1) Salt.sunDark else Salt.rani, 7 * density) } }
private fun DrawScope.tent(at: Offset, r: Float, c: Color) { val d = density; val o = at - Offset(r, r); val z = Size(2 * r, 2 * r); drawCircle(Salt.shade.copy(alpha = 0.16f), r, at + Offset(4 * d, 6 * d)); drawCircle(Color(0xFFFFFAF0), r, at)
    for (i in 0 until 6) drawArc(c.copy(alpha = 0.82f), i * 60f, 30f, true, o, z); for (i in 0 until 12) { val e = at + ray(i * 30.0) * r; drawLine(Salt.ropeDark.copy(alpha = 0.6f), e, e + (e - at).unit() * (6 * d), 1.4f * d, StrokeCap.Round) }
    drawCircle(Salt.ink.copy(alpha = 0.25f), r, at, style = Stroke(1.2f * d)); drawCircle(Color.White, 3.4f * d, at); drawCircle(Salt.ropeDark, 3.4f * d, at, style = Stroke(1.6f * d)) }

private val FLAGS = listOf(Salt.red, Salt.sun, Salt.sweet, Salt.blue)
/** Little flags hung along a rope from [from] to [to], as far as [k] of the way, none of them on a post. */
internal fun DrawScope.flags(from: Offset, to: Offset, k: Float, posts: List<Offset>) { val d = density; val long = (to - from).getDistance(); if (long < 20 * d) return; val u = (to - from) / long; val n = u.left.let { if (it.y < 0) -it else it }; val n0 = (long / (21 * d)).toInt().coerceAtLeast(1); val gap = long / n0
    for (i in 0 until n0) { val s = (i + 0.5f) * gap; if (s > long * k) break; val o = from + u * s; if (posts.any { (it - o).getDistance() < 24 * d }) continue; val w = min(6.5f * d, gap * 0.36f); val a = o - u * w + n * (3 * d); val b = o + u * w + n * (3 * d); val e = o + n * (17 * d)
        drawPath(shape { moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(e.x, e.y); close() }, FLAGS[i % 4]) } }
