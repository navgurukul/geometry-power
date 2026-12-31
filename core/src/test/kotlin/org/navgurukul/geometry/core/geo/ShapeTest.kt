package org.navgurukul.geometry.core.geo

import org.junit.Assert.*
import org.junit.Test
import org.navgurukul.geometry.core.geo.Kind.*
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

class ShapeTest {
    private val r = Random(21)
    private fun ps(vararg v: Number) = v.toList().chunked(2).map { (x, y) -> P(x, y) }
    /** The same figure somewhere else: turned, perhaps flipped, a millionth to a million times as big, named from another corner, maybe the other way round. */
    private fun moved(ps: List<P>): List<P> { val k = Math.pow(10.0, r.nextDouble(-6.0, 6.0)); val v = Move.grow(P.O, k) then Move.spin(P.O, r.nextDouble(360.0)) then (if (r.nextBoolean()) Move.flip(P.O, P(1, 2)) else Move.STAY) then Move.slide(P(r.nextDouble(-20.0, 20.0), r.nextDouble(-20.0, 20.0)) * k)
        val s = r.nextInt(ps.size); return v.apply(List(ps.size) { ps[(it + s) % ps.size] }).let { if (r.nextBoolean()) it.reversed() else it } }
    private val h3 = sqrt(3.0)
    private val book = listOf(
        ps(0, 0, 2, 0, 1, h3) to EQUILATERAL.names + TRIANGLE, ps(0, 0, 4, 0, 2, 5) to ISOSCELES.names + ACUTE, ps(0, 0, 3, 0, 0, 3) to ISOSCELES.names + RIGHT, ps(0, 0, 8, 0, 4, 1) to ISOSCELES.names + OBTUSE, ps(0, 0, 4, 0, 0, 3) to SCALENE.names + RIGHT, ps(0, 0, 7, 0, 3, 5) to SCALENE.names + ACUTE, ps(0, 0, 4, 0, -3, 2) to SCALENE.names + OBTUSE,
        ps(0, 0, 100, 0, 50, 1) to ISOSCELES.names + OBTUSE, ps(0, 0, 2, 0, 1, 50) to ISOSCELES.names + ACUTE, ps(0, 0, 5, 0, 0, 50) to SCALENE.names + RIGHT,
        ps(0, 0, 2, 0, 2, 2, 0, 2) to SQUARE.names, ps(0, 0, 5, 0, 5, 2, 0, 2) to RECTANGLE.names, ps(0, 0, 100, 0, 100, 1, 0, 1) to RECTANGLE.names, ps(3, 0, 0, 2, -3, 0, 0, -2) to RHOMBUS.names, ps(50, 0, 0, 1, -50, 0, 0, -1) to RHOMBUS.names, ps(0, 0, 5, 0, 7, 3, 2, 3) to PARALLELOGRAM.names,
        ps(0, 0, 6, 0, 4, 3, 1, 3) to TRAPEZIUM.names, ps(0, 0, 6, 0, 5, 3, 1, 3) to TRAPEZIUM.names, ps(0, 0, 6, 0, 4, 3, 0, 3) to TRAPEZIUM.names, ps(0, 0, 2, 3, 0, 4, -2, 3) to KITE.names + CONVEX, ps(0, 0, 2, -1, 0, 4, -2, -1) to KITE.names + CONCAVE, ps(0, 0, 5, 1, 6, 5, 1, 3) to setOf(QUADRILATERAL, CONVEX), ps(0, 0, 6, 0, 2, 1, 1, 5) to setOf(QUADRILATERAL, CONCAVE),
        regular(6) to REGULAR.names, regular(5) to REGULAR.names, regular(4) to SQUARE.names, regular(3) to EQUILATERAL.names, regular(12) to REGULAR.names, ps(0, 0, 4, 0, 5, 2, 2, 4, -1, 2) to setOf(CONVEX), ps(0, 0, 4, 0, 4, 4, 2, 1, 0, 4) to setOf(CONCAVE), ps(0, 0, 4, 0, 4, 1, 1, 1, 1, 4, 0, 4) to setOf(CONCAVE),
        // a square with an extra point on one side is still a square
        ps(0, 0, 1, 0, 2, 0, 2, 2, 0, 2) to SQUARE.names)

    @Test fun everyTrueNameHoweverItIsTurned() { for ((q, names) in book) repeat(150) { val m = moved(q); assertEquals("$q", names, kinds(m)) } }
    @Test fun namesBringTheirFamily() { assertEquals(setOf(SQUARE, RECTANGLE, RHOMBUS, PARALLELOGRAM, KITE, TRAPEZIUM, QUADRILATERAL, CONVEX, REGULAR), SQUARE.names); assertFalse(RECTANGLE in RHOMBUS.names); assertTrue(ACUTE in EQUILATERAL.names); assertEquals("an isosceles triangle", ISOSCELES.a); assertEquals("a square", SQUARE.a)
        repeat(4000) { val k = Kind.entries.random(r); val has = kinds(moved(if (r.nextBoolean()) make(k, r, r.nextBoolean()) else nearly(k, r))); for (n in has) assertTrue("$has", has.containsAll(n.names)) } }
    @Test fun noNameForWhatIsNoShape() { repeat(300) { for (q in listOf(ps(0, 0, 2, 2, 2, 0, 0, 2), ps(0, 0, 1, 1, 3, 3), ps(0, 0, 1, 0), ps(1, 1, 1, 1, 1, 1), ps(0, 0, 4, 0, 1, 2, 3, 2))) assertTrue(kinds(moved(q)).isEmpty()) }; assertEquals("no shape", called(ps(0, 0, 2, 2, 2, 0, 0, 2))); assertEquals(listOf("its sides cross"), lacks(SQUARE, ps(0, 0, 2, 2, 2, 0, 0, 2))) }

    /** Each name against its schoolbook definition, worked out here again from bare distances and angles. */
    @Test fun namesAgreeWithTheirDefinitions() { fun eq(a: Double, b: Double) = abs(a - b) < 1e-6 * maxOf(a, b)
        repeat(12_000) { val q = moved(if (r.nextInt(4) == 0) nearly(Kind.entries.random(r), r) else make(Kind.entries.random(r), r, r.nextBoolean())); val n = q.size; val has = kinds(q, 1e-7); val s = List(n) { q[it] far q[(it + 1) % n] }; val c = corners(q)
            fun right(i: Int) = abs(c[i] - 90) < 1e-6
            fun par(i: Int) = abs((q[(i + 1) % n] - q[i]).unit cross (q[(i + 3) % n] - q[(i + 2) % n]).unit) < 1e-8
            assertEquals("CONVEX $q $c", c.all { it < 180 }, CONVEX in has); assertEquals("CONCAVE $q $c", c.any { it > 180 }, CONCAVE in has); assertEquals("REGULAR $q $c", s.all { eq(it, s[0]) } && c.all { eq(it, c[0]) }, REGULAR in has)
            if (n == 3) { val same = (0..2).count { eq(s[it], s[(it + 1) % 3]) }; assertEquals("ISOSCELES $q $c", same >= 1, ISOSCELES in has); assertEquals("EQUILATERAL $q $c", same == 3, EQUILATERAL in has); assertEquals("SCALENE $q $c", same == 0, SCALENE in has); assertEquals("RIGHT $q $c", (0..2).any { right(it) }, RIGHT in has); assertEquals("OBTUSE $q $c", c.max() > 90.001, OBTUSE in has); assertEquals("ACUTE $q $c", c.max() < 89.999, ACUTE in has) }
            if (n == 4) { val p = par(0); val o = par(1); assertEquals("TRAPEZIUM $q $c", p || o, TRAPEZIUM in has); assertEquals("PARALLELOGRAM $q $c", p && o, PARALLELOGRAM in has); assertEquals("RECTANGLE $q $c", (0..3).all { right(it) }, RECTANGLE in has); assertEquals("RHOMBUS $q $c", s.all { eq(it, s[0]) }, RHOMBUS in has); assertEquals("SQUARE $q $c", s.all { eq(it, s[0]) } && right(0), SQUARE in has); assertEquals("KITE $q $c", eq(s[0], s[1]) && eq(s[2], s[3]) || eq(s[1], s[2]) && eq(s[3], s[0]), KITE in has) } } }
    @Test fun plainExamplesAreNeverSecretlySpecial() { val special = setOf(EQUILATERAL, ISOSCELES, RIGHT, KITE, TRAPEZIUM, PARALLELOGRAM, RECTANGLE, RHOMBUS, SQUARE, REGULAR)
        for (k in Kind.entries) { val seen = HashSet<List<P>>(); repeat(1500) { val q = make(k, r); seen += q; val has = kinds(q, 0.05); assertTrue("$k $q $has", k in has && k in kinds(q, 1e-6)); assertTrue("$k is also $has: $q", has.all { it in k.names || it !in special }); assertTrue(signedArea(q) > 0); assertTrue(corners(q).min() > 17); assertEquals(0.0, (q[1] - q[0]).let { if (k == KITE) 0.0 else abs(it.y) + minOf(0.0, it.x) }, 1e-9); assertTrue("$k $q", q.indices.all { (q[it] far q[(it + 1) % q.size]) in 1.4..20.0 }) }
            assertTrue("$k has only ${seen.size}", seen.size >= if (k == EQUILATERAL) 5 else if (k == SQUARE) 7 else if (k == REGULAR) 10 else 20) } }
    @Test fun otherExamplesIncludeSpecialOnes() { for (k in Kind.entries) { val all = List(600) { make(k, r, plain = false) }; for (q in all) assertTrue("$k $q", k in kinds(q, 1e-6)); if (k !in setOf(EQUILATERAL, SQUARE, SCALENE)) assertTrue("$k", all.map { kinds(it) }.distinct().size > 1) }
        assertTrue(List(300) { make(RECTANGLE, r, false) }.count { SQUARE in kinds(it) } in 60..240); assertTrue(List(300) { make(KITE, r, false) }.any { CONCAVE in kinds(it) }); assertTrue(List(300) { make(RIGHT, r, false) }.any { ISOSCELES in kinds(it) })
        for (n in 3..9) { assertEquals(n, make(REGULAR, r, n = n).size); if (n > 3) assertEquals(n, make(CONVEX, r, n = n).size); if (n in 4..8) assertEquals(n, make(CONCAVE, r, n = n).size) } }
    @Test fun nearlyIsVisiblyOff() { for (k in Kind.entries) repeat(1500) { val q = nearly(k, r); val has = kinds(q, 0.06); assertTrue("$k $q", simple(q) && signedArea(q) > 0); assertFalse("$k by a loose look: $q ${corners(q)}", k in has && k != ACUTE && k != OBTUSE && k != SCALENE && k != CONCAVE && k != CONVEX); assertFalse("$k $q", k in kinds(q)); assertTrue(lacks(k, q).isNotEmpty()) }
        repeat(500) { assertEquals(4, nearly(TRIANGLE, r).size); assertTrue(corners(nearly(TRIANGLE, r)).max() < 150); assertTrue(kinds(nearly(SQUARE, r)).let { RECTANGLE in it || RHOMBUS in it }); assertTrue(TRAPEZIUM in kinds(nearly(PARALLELOGRAM, r))); assertTrue(kinds(nearly(REGULAR, r)).let { it == setOf(CONVEX) }); assertTrue(CONCAVE in kinds(nearly(CONVEX, r))); assertEquals(1, corners(nearly(CONVEX, r)).count { it > 190 }) } }
    @Test fun lacksSaysWhyAndOnlyThen() { repeat(8000) { val q = moved(if (r.nextBoolean()) make(Kind.entries.random(r), r, false) else nearly(Kind.entries.random(r), r)); val k = Kind.entries.random(r); assertEquals(k in kinds(q), lacks(k, q).isEmpty()) }
        assertEquals(listOf("its sides are not all equal"), lacks(SQUARE, ps(0, 0, 5, 0, 5, 2, 0, 2))); assertEquals(listOf("only one pair of sides is parallel"), lacks(PARALLELOGRAM, ps(0, 0, 6, 0, 4, 3, 1, 3))); assertEquals(listOf("it has 5 sides, not 4"), lacks(KITE, regular(5))) }

    /** Folding on a fold line and turning by a share of a full turn must really put the outline on itself; and no other moves do. */
    @Test fun traitsAreReal() { repeat(4000) { val q = moved(make(Kind.entries.random(r), r, r.nextBoolean())); val t = traits(q); val size = q.maxOf { it far q[0] }; val n = q.size
            for ((a, b) in t.folds) { val f = q.map { flip(it, a, b) }; assertTrue(f.all { x -> q.any { it.near(x, 1e-6 * size) } }); assertTrue(q.indices.minOf { gapToPiece(a, q[it], q[(it + 1) % n]) } < 1e-6 * size) }
            val c = centroid(q); for (k in 1 until t.turns) assertTrue(q.all { x -> q.any { it.near(spin(x, c, 360.0 * k / t.turns), 1e-6 * size) } }); assertEquals("$q", t.turns + t.folds.size, carries(q, q).size)
            for (g in t.equalSides) for (i in g) assertEquals(1.0, (q[i] far q[(i + 1) % n]) / (q[g[0]] far q[(g[0] + 1) % n]), 0.02); for (i in t.squareCorners) assertEquals(90.0, corners(q)[i], 0.6); assertEquals(PARALLELOGRAM in kinds(q), t.diagonalsHalved) } }
    @Test fun traitsOfTheFamily() {
        fun t(vararg v: Number) = traits(ps(*v))
        val sq = t(0, 0, 2, 0, 2, 2, 0, 2); assertEquals(4, sq.folds.size); assertEquals(4, sq.turns); assertTrue(sq.equalDiagonals && sq.diagonalsSquareOn && sq.diagonalsHalved); assertEquals(listOf(listOf(0, 1, 2, 3)), sq.equalSides); assertEquals(listOf(0 to 2, 1 to 3), sq.parallel); assertEquals(listOf(0, 1, 2, 3), sq.squareCorners)
        val re = t(0, 0, 5, 0, 5, 2, 0, 2); assertEquals(2, re.folds.size); assertEquals(2, re.turns); assertTrue(re.equalDiagonals && !re.diagonalsSquareOn && re.diagonalsHalved); val pa = t(0, 0, 5, 0, 7, 3, 2, 3); assertEquals(0, pa.folds.size); assertEquals(2, pa.turns); assertFalse(pa.equalDiagonals); assertEquals(listOf(listOf(0, 2), listOf(1, 3)), pa.equalSides.sortedBy { it[0] })
        val ki = t(0, 0, 2, 3, 0, 4, -2, 3); assertEquals(listOf(P(0, 0) to P(0, 4)), ki.folds); assertEquals(1, ki.turns); assertTrue(ki.diagonalsSquareOn); assertEquals(listOf(1), ki.halved); val rh = t(3, 0, 0, 2, -3, 0, 0, -2); assertEquals(2, rh.folds.size); assertTrue(rh.diagonalsSquareOn && !rh.equalDiagonals); assertEquals(1, t(0, 0, 6, 0, 5, 3, 1, 3).folds.size); assertEquals(3, traits(regular(3)).folds.size); assertEquals(6, traits(regular(6)).turns); assertEquals(0, t(0, 0, 4, 0, 0, 3).folds.size) }
    @Test fun oneNameThatSaysMost() { for ((q, n) in listOf(regular(4) to "square", regular(6) to "regular hexagon", regular(3) to "equilateral triangle", ps(0, 0, 6, 0, 4, 3, 1, 3) to "trapezium", ps(0, 0, 4, 0, 0, 3) to "triangle", ps(0, 0, 4, 0, 5, 2, 2, 4, -1, 2) to "pentagon")) assertEquals(n, called(q)); assertEquals("17-sided shape", sidesName(17)) }
    @Test fun wobblyFiguresNeedALooserLook() { repeat(2000) { val q = make(SQUARE, r); val s = q[0] far q[1]; val w = q.map { it + P.polar(0.02 * s, r.nextDouble(360.0)) }; assertTrue(SQUARE in kinds(w, 0.08)); assertFalse(RHOMBUS in kinds(leaned(q, 12.0), 0.08) && RECTANGLE in kinds(leaned(q, 12.0), 0.08)) } }
    private fun leaned(q: List<P>, by: Double) = listOf(q[0], q[1], q[1] + (spin(q[2], q[1], by) - q[1]), spin(q[3], q[0], by))
}
