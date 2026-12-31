package org.navgurukul.geometry.core.geo

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt
import kotlin.random.Random

/** Random figures at every size from a millionth to a million, so no fixed tolerance hides in the plane. */
class PlaneTest {
    private val r = Random(11)
    private fun size() = Math.pow(10.0, r.nextDouble(-6.0, 6.0))
    private fun p(s: Double = 1.0) = P(r.nextDouble(-s, s), r.nextDouble(-s, s))
    private fun same(a: Double, b: Double, s: Double) = assertEquals(a, b, 1e-6 * s)
    private fun same(a: P, b: P, s: Double) = assertTrue("$a $b", a.near(b, 1e-6 * s))
    private inline fun many(n: Int = 5000, f: (Double) -> Unit) = repeat(n) { f(size()) }
    private fun triangle(s: Double): List<P> { while (true) { val t = List(3) { p(s) }; if (corners(t).min() > 5) return t } }
    private fun convexOne(s: Double): List<P> { val at = p(3 * s); val t = List(r.nextInt(3, 9)) { r.nextDouble(360.0) }.sorted(); val ps = t.map { at + P(P.polar(s, it).x * 1.5, P.polar(s, it).y) }; return if (t.zipWithNext().all { (a, b) -> b - a > 5 } && t.first() + 360 - t.last() > 5) ps else convexOne(s) }

    @Test fun anglesAndTurns() = many { s -> val v = p(s); val a = r.nextDouble(360.0); val by = r.nextDouble(360.0); val x = v + P.polar(s * r.nextDouble(.1, 2.0), a); val y = v + P.polar(s * r.nextDouble(.1, 2.0), a + by)
        assertEquals(by, turn(x, v, y), 1e-6); assertEquals(minOf(by, 360 - by), angle(x, v, y), 1e-4); assertEquals(a, (x - v).dir, 1e-6); assertTrue(norm(by - 720) in 0.0..360.0); assertEquals(norm(-1e-20), norm(-1e-20).coerceIn(0.0, 359.9999999), 1e-6) }
    @Test fun footsFlipsSpins() = many { s -> val a = p(s); val b = p(s); val q = p(s); if (a far b < .05 * s) return@many
        val f = foot(q, a, b); assertEquals(0.0, ((q - f) dot (b - a)) / s / s, 1e-9); same(gap(q, a, b), q far f, s); same(0.0, gap(f, a, b), s); val g = flip(q, a, b); same(q, flip(g, a, b), s); same(mid(q, g), f, s); same(q far a, g far a, s)
        val d = r.nextDouble(-400.0, 400.0); val t = spin(q, a, d); same(q far a, t far a, s); same(q, spin(t, a, -d), s); same(gapToPiece(q, a, b), (0..2000).minOf { q far along(a, b, it / 2000.0) }, 2000 * s); assertTrue(gapToPiece(q, a, b) <= (0..50).minOf { q far along(a, b, it / 50.0) } + 1e-9 * s); same(grow(q, a, 3.0) far a, 3 * (q far a), s) }
    @Test fun crossings() = many { s -> val a = p(s); val b = p(s); val c = p(s); val d = p(s); val x = meet(a, b, c, d) ?: return@many
        val big = max(s, x.len); if (big < 100 * s) { assertTrue(gap(x, a, b) < 1e-6 * big); assertTrue(gap(x, c, d) < 1e-6 * big) }
        val cuts = ((b - a) cross (c - a)) * ((b - a) cross (d - a)) < 0 && ((d - c) cross (a - c)) * ((d - c) cross (b - c)) < 0; assertEquals(cuts, meetPieces(a, b, c, d) != null); assertNull(meet(a, b, a + P(s, s), b + P(s, s))) }
    @Test fun circles() = many { s -> val o = Circle(p(s), s * r.nextDouble(.2, 1.0)); val a = p(s); val b = p(s); if (a far b < .05 * s) return@many
        val hit = meet(a, b, o); val g = gap(o.c, a, b); if (abs(g - o.r) > 1e-4 * s) assertEquals(if (g < o.r) 2 else 0, hit.size); for (h in hit) { same(o.r, h far o.c, s); same(0.0, gap(h, a, b), s) }; if (hit.size == 2) assertTrue((hit[1] - hit[0]) dot (b - a) > 0)
        val q = o.at(33.0); assertEquals(1, meet(q, q + (q - o.c).left, o).size)
        val m = Circle(p(s), s * r.nextDouble(.2, 1.0)); val two = meet(o, m); val d = o.c far m.c; val reach = d < o.r + m.r && d > abs(o.r - m.r); if (abs(d - o.r - m.r) > 1e-4 * s && abs(d - abs(o.r - m.r)) > 1e-4 * s) assertEquals(if (reach) 2 else 0, two.size); for (h in two) { same(o.r, h far o.c, s); same(m.r, h far m.c, s) }
        val t = triangle(s); val c = around(t[0], t[1], t[2])!!; for (v in t) assertEquals(1.0, (v far c.c) / c.r, 1e-6); val i = inside(t[0], t[1], t[2]); for (k in 0..2) same(i.r, gap(i.c, t[k], t[(k + 1) % 3]), s); assertTrue(holds(t, i.c)); same(area(t) * 2, i.r * perimeter(t), s * s); assertNull(around(a, mid(a, b), b)) }
    @Test fun touchingCirclesMeetOnce() = many(2000) { s -> val c = p(s); val a = s * r.nextDouble(.3, 1.0); val b = s * r.nextDouble(.3, 1.0); val d = r.nextDouble(360.0); assertEquals(1, meet(Circle(c, a), Circle(c + P.polar(a + b, d), b)).size); if (abs(a - b) > .05 * s) assertEquals(1, meet(Circle(c, a), Circle(c + P.polar(abs(a - b), d), b)).size); assertTrue(meet(Circle(c, a), Circle(c, b)).isEmpty()) }
    @Test fun polygons() = many { s -> val q = convexOne(s); assertTrue(simple(q)); assertTrue(convex(q)); assertTrue(convex(q.reversed())); assertEquals(180.0 * (q.size - 2), corners(q).sum(), 1e-6); corners(q.reversed()).reversed().zip(corners(q)).forEach { (a, b) -> assertEquals(a, b, 1e-9) }
        assertTrue(signedArea(q) > 0); assertEquals(signedArea(q), -signedArea(q.reversed()), 1e-9 * s * s); assertTrue(holds(q, centroid(q))); assertFalse(holds(q, centroid(q) + P(9 * s, 0.0)))
        val x = q.toMutableList().also { java.util.Collections.swap(it, 0, 1) }; if (q.size > 3) assertFalse(simple(x)); assertFalse(simple(listOf(q[0], q[1], mid(q[0], q[1]), q[2]))); assertFalse(simple(listOf(q[0], mid(q[0], q[1]), q[1]))); assertFalse(simple(q + q.last())); val dent = q.toMutableList(); dent[0] = along(q[0], centroid(q), 0.97); if (q.size > 3 && simple(dent)) assertEquals(corners(dent).all { it < 180 }, convex(dent)) }
    @Test fun cuttingLosesNothing() = many { s -> val q = convexOne(s); val a = p(s) + q[0]; val b = p(s) + q[1]; if (a far b < .05 * s) return@many
        val (l, u) = cut(q, a, b); assertEquals(area(q) / s / s, (area(l) + area(u)) / s / s, 1e-6); for (v in l) assertTrue(((b - a).unit cross (v - a)) > -1e-6 * s); for (v in u) assertTrue(((b - a).unit cross (v - a)) < 1e-6 * s)
        // Through two corners: nothing doubled, nothing lost.
        if (q.size > 3) { val (m, n) = cut(q, q[0], q[2]); assertEquals(area(q) / s / s, (area(m) + area(n)) / s / s, 1e-6); assertEquals(q.size + 2, m.size + n.size) }; assertEquals(q.size, cut(q, q[0], q[1]).first.size); assertTrue(cut(q, q[0], q[1]).second.isEmpty()) }
    @Test fun regularOnes() { for (n in 3..40) { val q = regular(n, P(3, 4), 5.0); assertEquals(n * 25 * kotlin.math.sin(2 * PI / n) / 2, area(q), 1e-9); assertTrue(corners(q).all { abs(it - 180.0 * (n - 2) / n) < 1e-9 }); assertTrue(convex(q)) }; assertEquals(sqrt(2.0), P(0, 0) far P(1, 1), 1e-12) }
}
