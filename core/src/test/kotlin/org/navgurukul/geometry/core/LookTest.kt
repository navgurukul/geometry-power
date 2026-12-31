package org.navgurukul.geometry.core

import org.junit.Assert.*
import org.junit.Test
import org.navgurukul.geometry.core.geo.*
import org.navgurukul.geometry.core.learn.*
import kotlin.math.abs
import kotlin.random.Random

class LookTest {
    private val tri = listOf(P(0, 0), P(4, 0), P(2, 3.46)); private val square = listOf(P(0, 0), P(3, 0), P(3, 3), P(0, 3))
    private fun turned(ps: List<P>, d: Double) = ps.map { spin(it, centroid(ps), d) }
    private fun any(r: Random): List<P> { while (true) { val n = 3 + r.nextInt(4); val c = P(r.nextDouble() * 20, r.nextDouble() * 20); val ps = List(n) { c + P.polar(1 + 4 * r.nextDouble(), 360.0 * it / n + r.nextDouble() * 40) }; if (simple(ps) && area(ps) > 0.5) return ps } }

    @Test fun plainFiguresLookPlain() {
        for (ps in listOf(tri, square, listOf(P(0, 0), P(5, 0), P(5, 3), P(0, 3)), regular(6, from = 0.0), regular(30))) assertTrue("$ps ${Look.of(ps)}", Look.of(ps).all.all { it < 0.1 })
        assertEquals(1.0, Look.of(turned(square, 45.0)).let { minOf(it.tilt, it.noBase) }, 0.01); assertEquals(0.0, Look.of(turned(square, 45.0)).upsideDown, 0.01)
        val down = Look.of(turned(tri, 180.0)); assertTrue("$down", down.tilt < 0.02 && down.upsideDown > 0.95 && down.noBase > 0.95)
        assertTrue(Look.of(listOf(P(0, 0), P(8, 0), P(8, 1), P(0, 1))).thin > 0.9); assertEquals(1.0, Look.of(tri, room = 40.0).small, 1e-9); assertEquals(0.0, Look.of(tri, room = 6.0).small, 1e-9)
        assertEquals(0.5, Look.of(tri, marked = 0.5, others = 3).let { (it.unmarked + it.crowded) / 2 }, 1e-9)
        // An open figure: the arms of an angle, lying flat, then pointing down.
        assertTrue(Look.of(listOf(P(4, 0), P.O, P(3, 3)), closed = false).all.all { it < 0.35 }); assertTrue(Look.of(listOf(P(4, 0), P.O, P(3, -3)), closed = false).noBase == 1.0)
        assertEquals(Look.PLAIN, Look.of(emptyList())); assertEquals(Look.PLAIN, Look.of(listOf(P.O)))
    }
    /** Turning and scaling must never change what the figure is. */
    @Test fun aPoseKeepsTheShape() { val r = Random(1)
        repeat(1500) { val ps = any(r); val room = if (r.nextBoolean()) 40.0 else 0.0; val qs = Sim.anyLook(r).pose(ps, r, room = room); val k = perimeter(qs) / perimeter(ps); assertTrue(k > 0)
            for (i in ps.indices) for (j in ps.indices) assertEquals((ps[i] far ps[j]) * k, qs[i] far qs[j], 1e-6 * k); assertTrue("mirrored", signedArea(ps) * signedArea(qs) > 0)
            assertTrue("moved away", centroid(ps) far centroid(qs) < 1e-6 * 20); if (room == 0.0) assertEquals(1.0, k, 1e-9) } }
    /** A pose comes about as near to the look asked for as any turn of that figure can. Some looks contradict themselves (turned, yet on a level side); then near is all there is. */
    @Test fun aPoseFitsTheLook() { val r = Random(2)
        fun off(a: Look, b: Look) = listOf("tilt", "upsideDown", "noBase").sumOf { (a[it] - b[it]) * (a[it] - b[it]) }
        repeat(300) { val ps = any(r); val want = Sim.anyLook(r); val got = Look.of(want.pose(ps, r)); val best = (0 until 720).minOf { off(Look.of(turned(ps, it / 2.0)), want) }; assertTrue("$want $got best $best", off(got, want) < best + 0.1) }
        var up = 0; repeat(200) { if (Look.of(Look.only("upsideDown").with("noBase", 1.0).pose(tri, r)).upsideDown > 0.9) up++ }; assertEquals(200, up)
        val seen = (1..60).map { Look(tilt = 0.4).pose(tri, r).let { q -> (q[1] - q[0]).dir.toInt() } }.toSet(); assertTrue("the same look is always the same picture", seen.size > 4)
    }
    /** How poses used to be found, turning every point and measuring anew for each turn: slow and plain. The quick way must give the same turn. */
    private fun plainly(look: Look, ps: List<P>, rng: Random, closed: Boolean): (P) -> P { val c = centroid(ps); fun off(d: P) = (d.dir % 180).let { minOf(it, 180 - it) }
        fun sides(q: List<P>): List<P> { val s = q.zipWithNext { a, b -> b - a } + if (closed && q.size > 2) listOf(q[0] - q.last()) else emptyList(); val most = s.maxOf { it.len }; return s.filter { it.len > 0.2 * most } }
        val row = !closed && sides(ps).let { s -> s.all { abs(it.unit cross s[0].unit) < 0.02 } }
        fun score(t: Double): Double { val q = ps.map { spin(it, c, t) }; if (q.size > 12) return look.tilt * look.tilt + look.upsideDown * look.upsideDown + look.noBase * look.noBase; val low = q.minOf { it.y }; val high = q.maxOf { it.y }; val wide = q.maxOf { it.x } - q.minOf { it.x }; val near = maxOf(wide, high - low) * 0.02
            val rests = q.indices.filter { closed || it < q.size - 1 }.maxOf { i -> val a = q[i]; val b = q[(i + 1) % q.size]; if (minOf(a.y, b.y) > low + near) 0.0 else (1 - off(b - a) / 8).coerceAtLeast(0.0) * (a far b) / wide }
            val area = signedArea(q); val mid = if (!closed || abs(area) < 1e-9) centroid(q).y else q.indices.sumOf { val a = q[it]; val b = q[(it + 1) % q.size]; (a.y + b.y) * (a cross b) } / (6 * area)
            val up = if (q.size < 3 || high - low < near) 0.0 else ((mid - low) / (high - low) - 0.5) * 6; fun gap(a: Double, b: Double) = (a.coerceIn(0.0, 1.0) - b).let { it * it }
            return gap(sides(q).minOf(::off) / 45, look.tilt) + gap(up, look.upsideDown) + (if (row) 0.0 else gap(1 - 2 * rests, look.noBase)) }
        val from = rng.nextDouble() * 2; val rough = (List(180) { from + it * 2 } + sides(ps).flatMap { listOf(-it.dir, 180 - it.dir) }).map { it to score(it) }; val near = rough.minOf { it.second } + 0.15
        val all = rough + rough.filter { it.second <= near }.flatMap { (t, _) -> listOf(t - 1.0, t - 0.5, t + 0.5) }.map { it to score(it) }; val best = all.minOf { it.second }; val turn = all.filter { it.second <= best + 0.004 }.random(rng).first; return { spin(it, c, turn) } }
    /** A row of points stands on nothing, so "no level side" says nothing about it: only the tilt counts. */
    @Test fun aRowLeansAsMuchAsAsked() { val r = Random(8); for (row in listOf(listOf(P(0, 0), P(6, 0)), listOf(P(0, 0), P(2, 0), P(7, 0)))) for (tilt in listOf(0.0, 0.4, 0.7, 1.0)) for (base in listOf(0.0, 1.0)) { val got = Look.of(Look(tilt = tilt, noBase = base).pose(row, r, closed = false), closed = false).tilt; assertEquals("asked $tilt", tilt, got, 0.06) } }
    @Test fun quickPosesAreTheSamePoses() { val r = Random(12); var same = 0; val n = 1500; var slow = 0L; var quick = 0L
        val odd = listOf(listOf(P(0, 0), P(5, 1)), listOf(P(4, 0), P.O, P(3, 3)), square, tri, regular(5), regular(14), listOf(P(0, 0), P(4, 0), P(4, 0.3), P(0, 3)))
        repeat(n) { i -> val ps = if (i % 5 == 0) odd.random(r) else any(r); val open = i % 7 == 0; val look = Sim.anyLook(r); val t0 = System.nanoTime(); val a = plainly(look, ps, Random(i), !open); val t1 = System.nanoTime(); val b = look.posing(ps, Random(i), closed = !open); if (i > n / 3) { slow += t1 - t0; quick += System.nanoTime() - t1 }; if (ps.all { a(it).near(b(it), 1e-6) }) same++ }
        println("SIM poses: the same turn in $same of $n, %.0f µs instead of %.0f".format(quick / 1e3 / (n * 2 / 3), slow / 1e3 / (n * 2 / 3))); assertTrue("$same of $n", same >= n - 3); assertTrue("not much quicker", quick * 3 < slow) }
    @Test fun stretchingIsOnlyDoneWhenAllowed() { val r = Random(3)
        repeat(300) { val ps = any(r); val want = Look(tilt = r.nextDouble(), thin = 0.4 + 0.5 * r.nextDouble()); val was = Look.of(ps).thin; val got = Look.of(want.pose(ps, r, mayStretch = true)).thin; assertEquals("was $was", maxOf(was, want.thin), got, 0.12)
            assertEquals(was, Look.of(want.pose(ps, r)).thin, 0.06)
            val kept = want.pose(ps, r, mayStretch = true) { false }; assertEquals((ps[0] far ps[1]) / (ps[1] far ps[2]), (kept[0] far kept[1]) / (kept[1] far kept[2]), 1e-6) }
    }
    @Test fun extraPartsMoveWithTheFigure() { val r = Random(4); repeat(200) { val ps = any(r); val go = Sim.anyLook(r).posing(ps, r, mayStretch = true); val m = mid(ps[0], ps[1]); assertTrue(go(m) far mid(go(ps[0]), go(ps[1])) < 1e-6) } }

    @Test fun everyPartOfLifeHasShapesOfTrueSizes() { val r = Random(5)
        assertEquals(Life.entries.toSet(), World.SHAPES.keys)
        for ((l, ts) in World.SHAPES) { assertTrue("$l", ts.map { it.form }.toSet().size >= 7); assertEquals(ts, World().scene(l, r).shapes) }
        for (t in World.SHAPES.values.flatten()) { assertFalse("$t", t.w.isEmpty() || t.h.isEmpty() || t.d.isEmpty() || t.w.first <= 0); assertTrue("$t", t.name.substringBefore(' ') in setOf("a", "an", "the")); assertTrue("$t", (t.unit == "°") == (t.form == Form.CORNER))
            repeat(20) { val s = t.sized(r); assertTrue("$s", s.w.first == s.w.last && s.w.first in t.w && s.h.first in t.h && s.d.first in t.d)
                when (t.form) { Form.RECTANGLE -> assertTrue("$s", s.w.first >= s.h.first && s.h.first > 0); Form.RAMP -> assertTrue("$s", s.w.first > s.h.first && s.h.first > 0); Form.TRIANGLE, Form.KITE, Form.CYLINDER, Form.CONE -> assertTrue("$s", s.h.first > 0)
                    Form.BOX -> assertTrue("$s", s.h.first > 0 && s.d.first > 0); Form.CORNER -> assertTrue("$s", s.w.first in 1..179); else -> assertEquals("$s", 0, s.h.first) } } }
        for (f in Form.entries) { assertTrue("$f", World.SHAPES.values.count { ts -> ts.any { it.form == f && !it.rough } } >= 3); repeat(20) { assertEquals(f, World().thing(f, r).form) } }
        val cook = World(mapOf(Life.COOKING to 20.0)); assertTrue((1..100).count { cook.thing(Form.CIRCLE, r).name in setOf("a plate", "a roti") } > 40)
        // What only looks like a triangle comes only when asked for, even to someone who cares for nothing but cooking.
        val names = List(2000) { (if (it % 2 == 0) cook else World()).thing(Form.TRIANGLE, r) }; assertTrue(names.none { it.rough }); assertTrue(names.map { it.name }.toSet().let { s -> s.size >= 5 && s.none { it in setOf("a samosa", "a triangle to strike", "a give-way sign", "a play button", "a pine tree") } })
        for (f in Form.entries) { val some = World.SHAPES.values.flatten().any { it.form == f && it.rough }; repeat(20) { val t = World().thing(f, r, rough = true); assertEquals(f, t.form); assertEquals(some, t.rough) } }
        assertNull(World().scene(Life.COOKING, r).shape(Form.TRIANGLE, r)); assertEquals("a samosa", World().scene(Life.COOKING, r).shape(Form.TRIANGLE, r, rough = true)!!.name)
        repeat(50) { val s = World.SHAPES.getValue(Life.BUILD).first { it.name == "a wheelchair ramp" }.sized(r); assertTrue("too steep: $s", s.w.first >= 11.5 * s.h.first) }
    }
}
