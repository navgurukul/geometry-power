package org.navgurukul.geometry.kit.geo

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.Corner
import org.navgurukul.geometry.core.geo.Figure
import org.navgurukul.geometry.core.geo.Side
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.centroid
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/** Words on the crowded figures that proofs need: seven letters, cevians, circles, sizes and lengths at once. One pixel is one dp. */
class BusyDrawingsTest {
    private val area = Rect(0f, 0f, 340f, 300f)
    private val recipes = listOf<Triple<Figure, List<String>, List<String>>>(
        Triple(Figure().free("A", 0, 0).free("B", 8, 0).free("C", 3, 6).face("ABC").mid("M", "AB").foot("H", "C", "AB").halve("l", "ACB").meet("D", "l", "AB").join("CM", "CH", "CD"), listOf("CAB", "CBA"), listOf("AC", "CB")),
        Triple(Figure().free("A", 0, 0).free("B", 8, 0).free("C", 3, 6).face("ABC").around("k", "O", "ABC").join("OA", "OB", "OC"), listOf("AOB", "ACB"), listOf("OA")),
        Triple(Figure().free("A", 0, 0).free("B", 8, 0).free("C", 9, 5).free("D", 1, 6).face("ABCD").meet("X", "AC", "BD").join("AC", "BD"), listOf("AXB", "BXC", "DAB"), listOf("AB", "BC", "CD", "DA")),
        Triple(Figure().free("A", 0, 0).free("B", 8, 0).free("C", 3, 6).face("ABC").mid("D", "BC").mid("E", "CA").mid("F", "AB").meet("G", "AD", "BE").join("AD", "BE", "CF", "DE", "EF", "FD"), listOf("ABC"), listOf("AF", "FB")),
        Triple(Figure().free("A", 0, 0).free("B", 8, 1).free("P", 2, 5).parallel("l", "P", "AB").on("Q", "l", 0.9).free("X", 4, -2).free("Y", 5, 8).meet("U", "XY", "AB").meet("V", "XY", "PQ").join("AB", "PQ", "XY"), listOf("AUV", "PVY"), listOf("UV")))
    @Test fun aCrowdStaysReadable() { val r = Random(13); var words = 0; var bad = 0; var tight = 0; var out = 0; var unsaid = 0; val by = IntArray(recipes.size)
        repeat(1500) { k -> val (f0, sizes, lengths) = recipes[k % recipes.size]; val f = f0.shake(r).turned(r.nextDouble(360.0)); if (f.room() < 0.5) return@repeat; val plot = Plot.fit(f.span(), Size(area.width, area.height), 30f); val ink = Ink(); val p = Placer(1f); fun o(n: String) = plot.at(f[n])
            for (c in f.circles) f.circle(c).let { ink.arc(plot.at(it.c), plot.px(it.r), 0f, 360f, 1.5f) }; for (s in f.sides) ink.line(o(s.a), o(s.b), 1.5f); for (n in f.points) ink.dot(o(n), 4.5f)
            fun size(c: Corner) = cornerArc(angle(f[c.a], f[c.v], f[c.b]), (o(c.a) - o(c.v)).getDistance(), (o(c.b) - o(c.v)).getDistance())
            val cs = sizes.map { Corner(it) }; for (c in cs) { val from = Placer.deg(o(c.a) - o(c.v)); ink.arc(o(c.v), size(c), from, swing(from, Placer.deg(o(c.b) - o(c.v)), false), 1.25f) }
            val w = f.points.map { p.point(it, 13f, 12f, o(it), ink, null) } + lengths.map { Side(it) }.map { p.side("len$it", 30f, 14f, o(it.a), o(it.b), plot.at(centroid(f.points.map { n -> f[n] })), ink) } + cs.map { p.corner("deg$it", 27f, 11f, o(it.a), o(it.v), o(it.b), false, size(it), ink) }
            val put = p.place(w, ink, area); for ((i, x) in put.withIndex()) { words++; val a = w[i]; val l = x.at.x - a.w / 2; val t = x.at.y - a.h / 2; var m = 40f; for (j in 0 until ink.n) m = min(m, ink.clear(j, l, t, l + a.w, t + a.h, 40f)); for (j in put.indices) if (j != i) m = min(m, max(abs(x.at.x - put[j].at.x) - (a.w + w[j].w) / 2, abs(x.at.y - put[j].at.y) - (a.h + w[j].h) / 2))
                if (m < 0) { bad++; by[k % recipes.size]++; if (!x.touching) unsaid++ }; if (m < 2) tight++; if (l < 0 || t < 0 || l + a.w > area.right || t + a.h > area.bottom) out++ } }
        println("SAY busy words $words touching $bad ${by.toList()} (without paper under them $unsaid) tight $tight outside $out")
        assertTrue("$bad of $words touch", bad < words * 0.01); assertTrue("$unsaid touch and have no paper under them", unsaid < words * 0.002); assertTrue("$out run off", out < words * 0.002) }
    private fun cornerArc(deg: Double, a: Float, b: Float) = min(24f, max(9f, min(a, b) * 0.46f)).let { if (deg < 30) min(34f, it * 1.3f) else it }
}
