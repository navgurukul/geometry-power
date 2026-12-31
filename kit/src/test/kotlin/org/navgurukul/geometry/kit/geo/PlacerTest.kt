package org.navgurukul.geometry.kit.geo

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.corners
import org.navgurukul.geometry.core.geo.simple
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/** Words on thousands of made-up figures: they must touch nothing, and stay put while a figure is pulled. One pixel is one dp here. */
class PlacerTest {
    private val area = Rect(0f, 0f, 340f, 300f)
    private class Scene(val wants: List<Want>, val ink: Ink, val put: List<Put>)
    /** A polygon with letters, corner arcs and sizes, and lengths on [lengths] of its sides. */
    private fun scene(ps: List<Offset>, p: Placer, lengths: Int, sizes: Boolean): Scene { val ink = Ink(); val n = ps.size
        for (i in 0 until n) { ink.line(ps[i], ps[(i + 1) % n], 1.5f); ink.dot(ps[i], 4.5f) }
        val r = FloatArray(n) { 0f }
        if (sizes) for (i in 0 until n) { val v = ps[i]; val a = ps[(i + 1) % n] - v; val b = ps[(i + n - 1) % n] - v; r[i] = min(24f, max(9f, min(a.getDistance(), b.getDistance()) * 0.46f)); val from = Placer.deg(a); var by = ((Placer.deg(b) - from) % 360 + 360) % 360; if (by > 180) by -= 360; ink.arc(v, r[i], from, by, 1.25f) }
        val w = ArrayList<Want>(); for (i in 0 until n) w += p.point("ABCDEF"[i].toString(), 13f, 12f, ps[i], ink, null)
        for (i in 0 until lengths) w += p.side("side$i", 36f, 14f, ps[i], ps[(i + 1) % n], null, ink)
        if (sizes) for (i in 0 until n) w += p.corner("corner$i", 25f, 11f, ps[(i + 1) % n], ps[i], ps[(i + n - 1) % n], false, r[i], ink)
        return Scene(w, ink, p.place(w, ink, area)) }
    /** Clear space round each word: to anything drawn, and to other words. */
    private fun clear(s: Scene, i: Int): Float { val w = s.wants[i]; val c = s.put[i].at; var m = 40f
        for (j in 0 until s.ink.n) m = min(m, s.ink.clear(j, c.x - w.w / 2, c.y - w.h / 2, c.x + w.w / 2, c.y + w.h / 2, 40f))
        for (j in s.wants.indices) if (j != i) { val o = s.put[j].at; m = min(m, max(abs(c.x - o.x) - (w.w + s.wants[j].w) / 2, abs(c.y - o.y) - (w.h + s.wants[j].h) / 2)) }; return m }
    private fun poly(r: Random, n: Int, least: Double): List<Offset> { while (true) { val p = List(n) { P(30 + r.nextDouble() * 280, 30 + r.nextDouble() * 240) }; if (simple(p) && corners(p).all { it > least && it < 360 - least && abs(it - 180) > 12 } && p.indices.all { (p[it] far p[(it + 1) % n]) > 55 }) return p.map { Offset(it.x.toFloat(), it.y.toFloat()) } } }

    @Test fun wordsTouchNothing() { val r = Random(3); var words = 0; var bad = 0; var tight = 0; var out = 0; val t = System.nanoTime()
        repeat(3000) { k -> val s = scene(poly(r, 3 + k % 3, 22.0), Placer(1f), k % 4, k % 2 == 0)
            for (i in s.wants.indices) { words++; val c = clear(s, i); if (c < 0) bad++; if (c < 3) tight++; val w = s.wants[i]; val a = s.put[i].at; if (a.x - w.w / 2 < 0 || a.y - w.h / 2 < 0 || a.x + w.w / 2 > area.right || a.y + w.h / 2 > area.bottom) out++ } }
        println("SAY words $words touching $bad tight $tight outside $out in ${(System.nanoTime() - t) / 1000000} ms")
        assertTrue("$bad of $words words touch something", bad < words * 0.002); assertTrue("$tight of $words are within 3dp", tight < words * 0.01); assertTrue("$out of $words run off the drawing", out < words * 0.001) }

    @Test fun lettersStayCloseToTheirPoints() { val r = Random(4); repeat(2000) { k -> val s = scene(poly(r, 3 + k % 3, 22.0), Placer(1f), 1, false)
        for (i in 0 until s.wants.size - 1) { val w = s.wants[i]; val a = s.put[i].at; val g = hypot(max(0f, abs(a.x - w.home.x) - w.w / 2), max(0f, abs(a.y - w.home.y) - w.h / 2)); assertTrue("a letter $g away", g < 25) } } }

    /** A corner is pulled slowly along a wandering path. A word may change sides now and then, when it must; it may not flicker. */
    @Test fun wordsDoNotJumpAboutWhileAFigureIsPulled() { val r = Random(5); var jumps = 0; var steps = 0; var moves = 0; var back = 0; var bad = 0
        repeat(150) { k -> val ps = poly(r, 3 + k % 2, 25.0).toMutableList(); val p = Placer(1f); var old: List<Offset>? = null; val lastJump = HashMap<Int, Pair<Int, Offset>>(); var way = r.nextDouble() * 6.28
            for (n in 0 until 100) { way += (r.nextDouble() - 0.5) * 0.4; val to = ps[0] + Offset(kotlin.math.cos(way).toFloat(), kotlin.math.sin(way).toFloat()) * 2f; if (to.x !in 25f..315f || to.y !in 25f..275f) { way += 2.0; continue }; ps[0] = to
                val s = scene(ps, p, 2, true); for (i in s.wants.indices) if (clear(s, i) < 0) bad++
                val at = s.put.mapIndexed { i, x -> x.at - s.wants[i].home }; val b = old; if (b != null) for (i in at.indices) { steps++; val d = (at[i] - b[i]).getDistance(); if (d > 16) { jumps++; lastJump[i]?.let { (m, o) -> if (n - m < 12 && (o - at[i]).getDistance() < 10) back++ }; lastJump[i] = n to b[i] }; if (d > 4) moves++ }; old = at } }
        println("SAY jumps $jumps moves $moves there-and-back $back touching $bad of $steps"); assertTrue("$bad touching while pulled", bad < steps * 0.005); assertTrue("$jumps jumps in $steps", jumps < steps * 0.012); assertTrue("$back jumped straight back", back < steps * 0.0008) }

    @Test fun clearSpaceIsMeasuredRightly() { val r = Random(6); repeat(20000) { val ink = Ink(); fun o() = Offset(r.nextFloat() * 100, r.nextFloat() * 100)
        val a = o(); val b = o(); ink.line(a, b, 2f); val l = r.nextFloat() * 80; val t = r.nextFloat() * 80; val w = 5 + r.nextFloat() * 20; val h = 5 + r.nextFloat() * 20
        val got = ink.clear(0, l, t, l + w, t + h, 200f); var least = 1e9f; for (i in 0..200) { val q = a + (b - a) * (i / 200f); least = min(least, hypot(max(max(l - q.x, q.x - l - w), 0f), max(max(t - q.y, q.y - t - h), 0f))) }
        if (least > 1f) assertEquals(least - 2, got, 0.6f) else if (least == 0f) assertTrue(got < 0) } }

    @Test fun aPlotNeverStretches() { val r = Random(10); repeat(5000) { val ps = List(2 + r.nextInt(5)) { P(r.nextDouble() * 90 - 45, r.nextDouble() * 60 - 30) }; val box = Size(100 + r.nextFloat() * 400, 100 + r.nextFloat() * 400); val q = Plot.fit(ps, box, 20f)
        for (p in ps) { val o = q.at(p); assertTrue(o.x in 19.9f..box.width - 19.9f && o.y in 19.9f..box.height - 19.9f); assertTrue(q.back(o) far p < 1e-3) }; assertEquals((ps[0] far ps[1]) * q.scale, (q.at(ps[0]) - q.at(ps[1])).getDistance().toDouble(), 0.01) } }
    @Test fun marksKeepOneDirection() { val r = Random(11); repeat(5000) { val a = r.nextDouble() * 6.3; val d = Offset(kotlin.math.cos(a).toFloat(), kotlin.math.sin(a).toFloat()); assertEquals(oneWay(d), oneWay(-d)) 
        val f = r.nextFloat() * 360 - 180; val t = r.nextFloat() * 360 - 180; val s = swing(f, t, false); assertTrue(s > -180.4f && s <= 179.8f); assertEquals(360f, abs(s) + abs(swing(f, t, true)), 0.01f) }
        assertEquals(-180f, swing(0f, 180f, false), 0.01f); assertEquals("the other side when the arms change places", -180f, swing(180f, 0f, false), 0.01f) }

    @Test fun placingIsQuick() { val r = Random(9); val all = List(300) { poly(r, 4, 25.0) to poly(r, 3, 25.0) }; val p = Placer(1f); var best = Long.MAX_VALUE
        repeat(4) { var t = System.nanoTime(); for ((q, _) in all) scene(q, Placer(1f), 4, true); val hard = (System.nanoTime() - t) / 1000 / all.size; t = System.nanoTime(); for ((_, q) in all) repeat(10) { k -> scene(q.map { o -> o + Offset(k * 0.5f, 0f) }, p, 2, true) }; val pull = (System.nanoTime() - t) / 10000 / all.size
            best = minOf(best, pull); if (it == 3) { println("SAY 12 words from nothing $hard, 8 words while pulled $pull microseconds"); assertTrue("far slower than it was: $best", best < 2000) /* usually under 100; other builds share this laptop */ } } }

    @Test fun ofManyWordsNoneIsLost() { val ink = Ink(); val p = Placer(1f); val w = List(14) { p.point("P$it", 13f, 12f, Offset(170f + it % 4, 150f + it / 4), ink, null) }; assertEquals(14, p.place(w, ink, area).size) }

    /** In a small or thin figure there is little room, but 30° written beside the 110° corner is a lie. */
    @Test fun aSizeStandsAtItsOwnCorner() { val r = Random(12); var bad = 0; var led = 0; var n = 0
        repeat(3000) { k -> var ps: List<Offset>; var q: List<P>
            do { val at = Offset(80 + r.nextFloat() * 180, 80 + r.nextFloat() * 140); val big = 25 + r.nextFloat() * 60; ps = List(3 + k % 2) { val a = r.nextDouble() * 6.283; at + Offset(kotlin.math.cos(a).toFloat(), kotlin.math.sin(a).toFloat()) * big }
                q = ps.map { P(it.x.toDouble(), it.y.toDouble()) } } while (!simple(q) || corners(q).any { it < 14 || it > 166 } || q.indices.any { (q[it] far q[(it + 1) % q.size]) < 24 })
            val s = scene(ps, Placer(1f), 0, true)
            for (i in ps.indices) { n++; val c = s.put[ps.size + i]; if (c.lead) { led++; continue }; val mine = (c.at - ps[i]).getDistance(); if (ps.indices.any { it != i && (c.at - ps[it]).getDistance() < mine }) bad++ } }
        println("SAY sizes $n beside the wrong corner $bad outside with a line $led"); assertTrue("$bad of $n sizes stand nearer another corner", bad < n * 0.002) }
}
