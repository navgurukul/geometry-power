package org.navgurukul.geometry.core.geo

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class FigureTest {
    private val tri = Figure().free("A", 0, 0).free("B", 6, 0).free("C", 2, 5).face("ABC")

    @Test fun everythingRestingOnAPointFollowsIt() { val f = tri.mid("M", "AB").foot("H", "C", "AB").circle("k", "C", "H").meet("X", "CM", "k", 1)
        assertEquals(P(3, 0), f["M"]); assertEquals(P(2, 0), f["H"]); val g = f.drag("B", P(6, 8)); assertEquals(P(3, 4), g["M"]); assertTrue("CH ⟂ AB".f().holds(g)); assertTrue("C: H X".f().holds(g)); assertTrue("C-X-M".f().holds(g) || "C-M-X".f().holds(g))
        assertEquals(P(6, 0), f["B"]); assertSame("a worked-out point cannot be pulled", f, f.drag("M", P(9, 9))); assertTrue(f.canDrag("A")); assertFalse(f.canDrag("M")) }
    @Test fun pointsOnLinesAndCirclesSlide() { val f = tri.on("D", "BC", 0.5).circle("k", "A", "B").on("E", "k", 200.0)
        val g = f.drag("D", P(100, -100)).drag("E", P(0, 9)); assertTrue("B-D-C".f().holds(g)); assertTrue(g["E"].near(P(0, 6), 1e-9)); val loose = tri.on("D", "BC", 1.5).drag("D", P(-2, 10)); assertTrue(loose["D"].near(P(-2, 10), 1e-9)) }
    @Test fun aFigureStopsWhereItCannotGoFurther() { val f = Figure().free("O", 0, 0).free("R", 2, 0).free("A", -5, 1).free("B", 5, 1).circle("k", "O", "R").meet("X", "AB", "k").join("AB")
        val g = f.drag("B", P(5, 60)); assertTrue(g["B"].y > 1); assertTrue(g["X"].len in 1.99..2.01); assertTrue(g["B"].y < 60) }

    /** The recipe's own facts hold however it is pulled about. */
    @Test fun factsOfTheRecipeAlwaysHold() { val rng = Random(1); val all = recipes(); var n = 0
        for ((name, f) in all) { val facts = f.facts(); assertTrue(name, facts.isNotEmpty())
            for (t in facts) assertTrue("$name: $t", t.holds(f, 1e-7)); repeat(150) { val g = f.shake(rng); for (t in facts) { n++; if (t is InRow || t is AngleIs || t is SameAngle || t is Parallelogram) continue; assertTrue("$name: $t in $g", t.holds(g, 1e-7)) } }
            repeat(40) { val g = f.shake(rng, sameOrder = true); assertTrue("$name lost its order: $g from $f", f.sameLayout(g)); for (t in facts) assertTrue("$name: $t in $g", t.holds(g, 1e-7)) } }
        assertTrue(n > 5000) }
    private fun recipes() = listOf("middle" to tri.mid("M", "AB").mid("N", "AC").join("MN"), "foot" to tri.foot("H", "C", "AB").join("CH"), "parallel" to tri.parallel("l", "C", "AB").on("P", "l", 0.6).on("Q", "l", -0.5), "square" to tri.square("s", "A", "BC").meet("H", "s", "BC"),
        "halve" to tri.halve("b", "BAC").meet("D", "b", "BC").join("AD"), "ray" to tri.ray("r", "A", "B", 25.0).meet("D", "r", "BC"), "copied corner" to tri.ray("r", "B", "C", "BAC", back = true).on("D", "r", 1.0), "fixed" to Figure().free("A", 0, 0).at("B", "A", 5.0, 20.0).at("C", "A", "B", 4.0, 50.0).face("ABC"),
        "same length" to Figure().free("A", 0, 0).free("B", 5, 0).copy("C", "A", "B", "AB", 40.0).face("ABC"), "circle" to Figure().free("O", 0, 0).free("A", 4, 0).circle("k", "O", "A").on("B", "k", 100.0).on("C", "k", 220.0).face("ABC").again("D", "k", "A", "O"),
        "round" to tri.around("k", "O", "ABC"), "inside" to tri.inside("k", "I", "ABC"), "touch" to Figure().free("O", 0, 0).free("R", 0, 2).circle("k", "O", "R").free("P", 6, 1).touch("S", "P", "k").touch("T", "P", "k", 1).join("PS", "PT", "OS", "OT"),
        "spin" to tri.free("O", 8, 6).spin("D", "A", "O", 70.0), "flip" to tri.free("D", 7, 7).flip("E", "D", "BC"), "grow" to tri.grow("D", "B", "A", 1.5).grow("E", "C", "A", 1.5).join("DE"), "slide" to tri.slide("D", "C", "A", "B").face("ABDC"))
    @Test fun touchingAndGrowing() { for ((n, f) in recipes()) when (n) { "touch" -> assertTrue("PS = PT".f().holds(f)); "grow" -> { assertTrue("DE ∥ BC".f().holds(f)); assertTrue(Ratio("AD", "AB", 3, 2) in f.facts()) }; "slide" -> assertTrue("ABDC parallelogram".f() in f.facts()); "parallel" -> assertTrue(f.facts().any { it is Parallel }); "halve" -> assertTrue("∠BAD = ∠DAC".f() in f.facts()); "ray" -> assertTrue("∠BAD = 25".f() in f.facts()) } }

    @Test fun shakenFiguresAreCleanAndDifferent() { val rng = Random(2); repeat(1500) { val g = tri.shake(rng); assertTrue("$g", g.room() > 0.5); assertTrue(g["C"] far tri["C"] > 1e-6) }
        val four = Figure.of("ABCD", P(0, 0), P(5, 0), P(6, 4), P(1, 5)); repeat(1500) { assertTrue(convex(four.shake(rng).ps("ABCD"))) } }
    @Test fun shakingCanKeepFacts() { val rng = Random(3); val keep = listOf("AB = AC".f(), "∠BAC = 40".f()); repeat(500) { val g = tri.shake(rng, keep); for (k in keep) assertTrue(k.holds(g, 1e-7)); assertTrue("∠ABC = 70".f().holds(g, 1e-6)) } }
    @Test fun turning() { val f = Figure().free("A", 1, 1).at("B", "A", 5.0, 0.0).circle("k", "A", "B").on("C", "k", 90.0).face("ABC").turned(30.0); assertTrue(f["B"].let { it - f["A"] }.dir in 29.9..30.1); assertTrue("∠BAC = 90".f().holds(f)); assertTrue("AB = 5".f().holds(f)) }

    @Test fun alwaysSometimesNever() { val rng = Random(4)
        fun say(f: Figure, t: String) = when (val v = f.verdict(t.f(), rng)) { is Verdict.Always -> "always"; is Verdict.Sometimes -> { assertTrue(t, t.f().holds(v.yes)); assertTrue("$t should be plainly untrue in ${v.no}", t.f().off(v.no) > 0.05); assertTrue(v.no.room() > 0.6); "sometimes" }; is Verdict.Never -> { assertTrue(t.f().off(v.no) > 0.05); "never" } }
        val four = Figure.of("ABCD", P(0, 0), P(5, 0), P(6, 4), P(1, 5)); val gram = Figure().free("A", 0, 0).free("B", 5, 0).free("D", 2, 3).slide("C", "D", "A", "B").face("ABCD").meet("M", "AC", "BD").join("AC", "BD")
        val round = Figure().free("O", 0, 0).free("A", 4, 0).circle("k", "O", "A").on("B", "k", 80.0).on("C", "k", 220.0).join("OA", "OB", "CA", "CB"); val half = Figure().free("O", 0, 0).free("A", 4, 0).circle("k", "O", "A").again("B", "k", "A", "O").on("C", "k", 70.0).face("ABC")
        for ((f, t, want) in listOf(Triple(tri, "∠ABC + ∠BCA + ∠CAB = 180", "always"), Triple(tri, "AB = AC", "sometimes"), Triple(tri, "∠ABC = 90", "sometimes"), Triple(tri, "∠ABC + ∠BCA = 180", "never"), Triple(tri, "AB + BC = CA", "never"),
            Triple(tri.mid("M", "AB").mid("N", "AC"), "MN ∥ BC", "always"), Triple(tri.mid("M", "AB").mid("N", "AC"), "MN = BC", "never"), Triple(tri.mid("M", "BC").join("AM"), "AM ⟂ BC", "sometimes"), Triple(tri.mid("M", "BC").join("AM"), "area ABM = area ACM", "always"),
            Triple(four, "∠ABC + ∠BCD + ∠CDA + ∠DAB = 360", "always"), Triple(four, "AC = BD", "sometimes"), Triple(four, "ABCD parallelogram", "sometimes"), Triple(gram, "AB = CD", "always"), Triple(gram, "M mid AC", "always"), Triple(gram, "AC = BD", "sometimes"), Triple(gram, "AC ⟂ BD", "sometimes"), Triple(gram, "AC ∥ BD", "never"),
            Triple(round, "∠AOB = 2∠ACB", "sometimes"), Triple(half, "∠ACB = 90", "always"), Triple(half, "CA = CB", "sometimes"), Triple(half, "∠ACB = 80", "never"))) assertEquals(t, want, say(f, t))
        val v = tri.verdict("AB = AC".f(), rng) as Verdict.Sometimes; for (p in v.no.ps("ABC")) assertTrue("${v.no} is on round places", p.x == Math.rint(p.x) && p.y == Math.rint(p.y)); println("Plain picture of AB ≠ AC: ${v.no}")
        val t0 = System.nanoTime(); repeat(20) { gram.verdict("AC = BD".f(), rng) }; println("verdict takes ${(System.nanoTime() - t0) / 20_000_000} ms") }
    /** A loosened figure still knows which points stand on a side on purpose, and still minds one that comes there by accident. */
    @Test fun looseFiguresKeepTheirRoom() { val f = tri.mid("M", "BC").on("D", "AB", 0.4).meet("X", "AM", "CD").join("AM", "CD"); val l = f.loose(); assertEquals(f.room(), l.room(), 1e-9); assertTrue(l.rows().isEmpty()); assertEquals(f.room(), l.turned(40.0).loose().room(), 1e-9)
        assertTrue("a point drifting off its side is too near it", l.drag("M", f["M"] + P(0.02, 0.03)).room() < 0.1); assertTrue(tri.free("Q", 0, 0).drag("Q", mid(tri["A"], tri["B"])).room() < 0.01)
        val g = Figure.of("ABMC", P(3, 5), P(0, 0), P(3, 0), P(6, 0)).loose(); assertTrue("a shape may list a point along its side", g.room() > 0.5); assertTrue(g.room() == g.loose().room()) }
    /** A compass carries a length and says nothing about corners. */
    @Test fun aCompassCarriesOnlyALength() { val rng = Random(9); val f = tri.free("P", 9, 1).free("Q", 14, 2).compass("k", "P", "AB").on("X", "k", 70.0).meet("Y", "k", "PQ").join("PX", "PQ"); assertEquals(f["A"] far f["B"], f["P"] far f["X"], 1e-9); assertEquals(f["A"] far f["B"], f["P"] far f["Y"], 1e-9)
        assertTrue("PX = AB".f() in f.facts() && "PY = AB".f() in f.facts()); assertTrue(f.facts().none { it is AngleIs || it is SameAngle }); repeat(200) { val g = f.shake(rng); assertTrue(g.facts().all { it.holds(g, 1e-7) }); assertEquals(g["A"] far g["B"], g["P"] far g["X"], 1e-9) }
        assertTrue(Reasoner(f.facts(), f).follows("PX = PY".f())); val far = f.drag("B", f["B"] + P(1, -1)); assertEquals(far["A"] far far["B"], far["P"] far far["X"], 1e-9) }

    /** Equal corners also "hold" when a triangle is squashed flat, but then its sides need not match. A shaken figure must never be that one: it would call a true fact untrue. */
    @Test fun aCornerIsNeverSquashedFlat() { val f = Figure().free("A", 4, 4.01).free("C", 6.95, 7.97).free("E", 5.64, 5.87).join("AC", "AE", "CE"); val keep = listOf(Fact.read("∠CAE = ∠ACE")!!); val start = f.fit(keep)!!; val goal = Fact.read("AE = CE")!!
        val flat = Figure().free("A", 5.17, 3.03).free("C", 6.28, 8.58).free("E", 5.17 + 1.11 * 0.62, 3.03 + 5.55 * 0.62).join("AC", "AE", "CE"); assertTrue("both corners are 0°", keep[0].holds(flat, 1e-6)); assertTrue(!goal.holds(flat, 1e-6)); assertTrue(start.squashed(flat)); assertTrue(!start.sameLayout(flat)); assertTrue(!start.squashed(start))
        for (order in listOf(true, false)) for (seed in 1..150) { val g = start.shake(Random(seed), keep, order); assertTrue("$seed: $g", !start.squashed(g) && goal.holds(g, 2e-5)) } }
}
