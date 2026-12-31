package org.navgurukul.geometry.g19

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.Reason
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.carry
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.core.math.r
import org.navgurukul.geometry.g19.Web.Companion.good
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

class LogicTest {
    private val world = World()

    @Test fun numbersReadBack() { for (n in 1..200) for (d in listOf(1, 2, 3, 4, 5, 7, 8, 12)) { val v = rat(n, d); assertEquals(num(v), v, Exact.parse(num(v))!!.rational) } }

    @Test fun websCanBeTied() { val rng = Random(1); repeat(3000) { i -> val w = if (i == 0) Web.FIRST else Web.make(rng); assertTrue(with(Web) { w.good() }); assertEquals(360.0, (0..4).sumOf { a -> (((w.dirs[(a + 1) % 5] - w.dirs[a]) % 360) + 360) % 360 }, 1e-6)
        for (j in 0..4) { assertTrue(w.outer(j).isInt); assertTrue(w.fits(j, w.out(j + 1))); assertEquals(0.0, w.turned(j, w.out(j), w.out(j + 1)), 1e-6); assertFalse("adder at $j of ${w.inner}", w.adder(j + 1) != w.outer(j + 1) && w.fits(j, w.adder(j + 1).toDouble()) && abs((w.adder(j + 1) - w.outer(j + 1)).toDouble()) > 1.01) }
        assertFalse(w.fits(0, w.adder(1).toDouble())); assertTrue(w.turned(0, w.out(0), w.out(1) + 3) > 0); assertTrue(w.turned(0, w.out(0), w.out(1) - 3) < 0); val t = w.turnedBy(77.0, true); assertEquals(w.turned(0, 9.0, 20.0), t.turned(0, 9.0, 20.0), 1e-6) }
        assertEquals("21", num(Web.FIRST.outer(4))); assertEquals("2|1.6|1.4|1.3|1.3", (0..4).joinToString("|") { one(Web.lopsided(Web.FIRST.inner, 5, it)) }) }

    @Test fun everyQuestionIsRight() { val rng = Random(2); val seen = HashSet<String>(); val met = HashSet<String>()
        repeat(12000) { val f = Make.FAMILIES[it % 6]; val q = Make.of(f, rng, world); assertEquals(f, q.family); assertTrue("$f ${q.difficulty}", q.difficulty in 0.0..1.0); seen += f; met += q.bugAnswers.keys; assertFalse(q.answer in q.bugAnswers.values); assertEquals(2, q.hints.size)
            when (q) { is TieNext -> { val w = Web(listOf(0.0, q.gap, 180.0), listOf(q.p, q.q, 9), q.k); assertEquals(0.0, w.turned(0, q.p2.toDouble(), q.truth.toDouble()), 1e-6); assertTrue(q.truth.isInt && q.p2.isInt); q.bugAnswers[Bug.ADD]?.let { b -> assertTrue(abs(w.turned(0, q.p2.toDouble(), Exact.parse(b)!!.toDouble())) > 0.4) } }
                is LongThread -> { val (o, a, b, c, d) = q.figure; assertEquals(q.a.toDouble(), o far a, 1e-6); assertEquals((q.a + q.b).toDouble(), o far c, 1e-6); assertEquals(q.t.toDouble(), a far b, 1e-6); val off = angle(a + (b - a), a, a + (d - c)); if (q.told) { assertEquals(0.0, off, 1e-5); assertEquals(q.far.toDouble(), c far d, 1e-6) } else { assertTrue("off $off", off > 1.5); assertEquals(CANT, q.answer) }; assertTrue(q.a + q.b == 0 || q.k > 1.r); assertTrue("corner ${angle(a, o, b)}", angle(a, o, b) > 14) }
                is SameShape -> { val x = triangle(q.a.first.toDouble(), q.a.second.toDouble()); val y = triangle(q.b.first.toDouble(), q.b.second.toDouble()); val can = listOf(listOf(0, 1, 2), listOf(0, 2, 1), listOf(1, 0, 2), listOf(1, 2, 0), listOf(2, 0, 1), listOf(2, 1, 0)).any { o -> carry(x, o.map { y[it] }, mayGrow = true, slack = 1e-6) != null }; assertEquals("${q.a} ${q.b}", can, q.same) }
                is GrownCorner -> assertEquals("${q.a}°", q.answer)
                is WhichSide -> { val s = sided(q.s[0].toDouble(), q.s[1].toDouble(), q.s[2].toDouble()); for (i in 0..2) facing(s, i).let { (a, b) -> assertEquals(q.s[i].toDouble(), a far b, 1e-6) }; assertTrue(q.answer != q.bugAnswers[Bug.ADD]); val big = s.map { p -> P(-p.x, p.y) * q.k.toDouble() }.map { p -> P.polar(p.len, p.dir + 130) }; val posed = q.posed(s, big); facing(big, q.asked).let { (a, b) -> assertEquals(posed.truth.toDouble(), a far b, 1e-6) }; met += posed.bugAnswers.keys }
                is Shadow -> { assertEquals(q.stick / q.shade.toDouble(), q.high.toDouble() / q.far, 1e-9); assertTrue(q.high.toDouble() in 300.0..3000.0) }
                is PhoneHides -> assertEquals(1.0, share(q.high.toDouble(), q.steps.toDouble(), q.arm.toDouble()), 1e-9)
                is TrueLine -> { val w = Web(listOf(0.0, q.gap, 180.0), listOf(q.p, q.q, 9), 1.r); assertEquals(q.same, abs(w.turned(0, q.p2.toDouble(), q.q2.toDouble())) < 1e-6) }; is Told -> error("not asked") } }
        assertEquals(Make.FAMILIES.toSet(), seen); assertEquals(Bug.ALL.toSet(), met) }

    @Test fun aQuestionForEveryBug() { val rng = Random(3); for (b in Bug.ALL) repeat(200) { val q = Make.showing(b, rng, world); if (q is WhichSide) assertEquals(Bug.PAGE, b) else assertTrue(b, b in q.bugAnswers) } }
    @Test fun asHardAsAsked() { val rng = Random(4); for (d in listOf(0.1, 0.3, 0.5, 0.7, 0.85)) assertTrue("$d", List(400) { abs(Make.near(rng, d, world).difficulty - d) }.average() < 0.12) }

    @Test fun boardsCanBeCrossed() { val rng = Random(5); for (level in 1..5) { val luck = ArrayList<Double>(); repeat(if (level == 4) 12 else 150) { val b = Board.make(level, rng); assertTrue("level $level", b.fair()); assertTrue(b.crosses(b.key)); assertTrue(b.wins.isNotEmpty()); assertTrue(b.wins.none { b.crosses(it, adds = true) && it == b.key }); luck += b.luck; assertEquals(b.gap, b.beams(b.key)[b.nearest(b.beams(b.key))]); assertEquals(when (level) { 1 -> 1; 4 -> 3; else -> 2 }, b.count) }; println("level $level: luck ${"%.3f".format(luck.average())}"); val t0 = System.nanoTime(); repeat(100) { Board.make(level, rng) }; println("level $level: one board takes ${"%.1f".format((System.nanoTime() - t0) / 1e8)} ms"); assertTrue(luck.average() < if (level == 1) 0.5 else 0.2) }
        for (l in 1..6) assertTrue("known $l", Board.known(l).fair()); val k = Board.known(2); assertEquals("25", num(k.gap)); assertEquals(27, k.plans().size); assertEquals(1, k.wins.size); assertEquals("16 20 24 25 30", k.beams(k.key).joinToString(" ") { num(it) }) }

    @Test fun theRiver() { val rng = Random(6); River(40, 53, 67).let { assertEquals(1.06, it.bases, 0.005); assertEquals("42.5", one(it.rope)); assertEquals("41.4 43.7", "${one(it.least)} ${one(it.most)}"); assertFalse("1.06 × 40 is 42.4, not 42.5", it.agrees) }; assertEquals("1.12 44.8", "${one2(River.FIRST.bases)} ${one(River.FIRST.rope)}"); assertEquals("44.8", one(1.12 * 40)); repeat(2000) { val r = if (it == 0) River.FIRST else River.make(rng); assertEquals(one(one2(r.bases).toDouble() * r.wide), one(r.rope)); assertTrue(r.p - River.START > 10 && r.q - River.START > 10); assertTrue(r.least < r.rope && r.rope < r.most && r.most - r.least < 6); val a = P(rng.nextInt(9), rng.nextInt(9)); val b = a + P.polar(5.0, rng.nextDouble() * 360); for (o in listOf(true, false)) { val t = River.tip(a, b, r.p.toDouble(), r.q.toDouble(), o)!!; assertEquals(r.p.toDouble(), angle(b, a, t), 1e-6); assertEquals(r.q.toDouble(), angle(a, b, t), 1e-6); assertEquals(r.bases, (a far t) / 5, 1e-6); assertEquals(o, ((b - a) cross (t - a)) < 0) } } }

    /** One corner of 50°: the same three corners in another order are the same shape, and never counted as a new one. */
    @Test fun aFlippedShapeIsNoNewShape() { val rng = Random(7); fun corners(b: Double) = corners3(listOf(P.O, P(10.0, 0.0), Free50.far(b)))
        for (b in listOf(25.0, 40.0, 60.0, 70.0, 94.0)) { val c = corners(b); assertEquals(50.0, c[0], 1e-6); assertEquals(b, c[1], 1e-6); assertEquals(130 - b, c[2], 1e-6); assertTrue("the top leaves the drawing", Free50.far(b).len <= 17.01) }
        assertFalse(Free50.isNew(70.0, listOf(60.0))); assertTrue(Free50.isOldFlipped(70.0, listOf(60.0))); assertFalse(Free50.isOldFlipped(60.0, listOf(60.0))); assertFalse(Free50.isOldFlipped(65.0, listOf(65.0)))
        repeat(300) { val seen = arrayListOf(Free50.FROM); repeat(60) { val b = rng.nextDouble(Free50.LEAST, Free50.MOST); if (Free50.isNew(b, seen)) seen += b }; assertTrue(seen.size >= 3); for (i in seen.indices) for (j in 0 until i) { val x = corners(seen[i]).sorted(); val y = corners(seen[j]).sorted(); assertTrue("${seen[i]} and ${seen[j]}", x.zip(y).maxOf { (p, q) -> abs(p - q) } > 3.4) } } }
    /** What the page shows first, 8 and 9, are not twins, however the page leans. */
    @Test fun theLowestSidesAreNotTwins() { for (d in -14..14) { val a = Twins.small(d.toDouble()); val b = Twins.big(d.toDouble()); for (i in 0..2) { assertEquals(Twins.SMALL[i].toDouble(), facing(a, i).let { (x, y) -> x far y }, 1e-6); assertEquals(Twins.BIG[i].toDouble(), facing(b, i).let { (x, y) -> x far y }, 1e-6); assertEquals(Twins.SMALL[i] * 3, Twins.BIG[i] * 2) }; assertEquals(8, Twins.SMALL[byPage(a).first()]); assertEquals("leaning $d", 9, Twins.BIG[byPage(b).first()]); assertNotNull(carry(a, b, mayGrow = true, slack = 1e-6)) } }
    /** Ella lays plans anywhere. She may find a way across, or stop with none, and the screen has to say which. */
    @Test fun ellaMayNotFindIt() { val b = Board.known(2); var found = 0; for (seed in 0 until 300) { val tried = b.ella(Random(seed)); assertTrue(tried.size in 1..40); assertTrue(tried.dropLast(1).none { b.crosses(it) }); if (b.crosses(tried.last())) found++ else assertEquals(40, tried.size) }; assertTrue("found $found of 300", found in 200..260) }
    /** A plate stands clear of its knot, wherever the knot is and whichever way its spoke runs. */
    @Test fun platesKeepClearOfKnots() { val room = androidx.compose.ui.geometry.Size(720f, 700f); val rng = Random(9); repeat(4000) { val o = androidx.compose.ui.geometry.Offset(rng.nextInt(20, 700).toFloat(), rng.nextInt(20, 680).toFloat()); val a = rng.nextDouble(6.3); val u = androidx.compose.ui.geometry.Offset(kotlin.math.cos(a).toFloat(), kotlin.math.sin(a).toFloat()); val c = clearOf(o, u, 74f, 32f, 20f, room, 8f); assertTrue(c.x in 82f..638f && c.y in 40f..660f); assertTrue("knot $o under a plate at $c", abs(c.x - o.x) >= 74 + 13 || abs(c.y - o.y) >= 32 + 13) } }

    @Test fun oneCutThreeAlike() { for (s in listOf(Sheet3.FIRST, Sheet3(6, 8, 10), Sheet3(5, 12, 13))) { assertEquals(90.0, angle(s.a, s.d, s.c), 1e-6); assertEquals(s.cut.toDouble(), s.c far s.d, 1e-9); assertEquals(s.nearA.toDouble(), s.a far s.d, 1e-9); assertEquals(s.nearB.toDouble(), s.b far s.d, 1e-9); for (p in listOf(s.small, s.middle)) assertNotNull(carry(p, s.whole, mayGrow = true, slack = 1e-6)) }; assertEquals("9 12 15 / 12 16 20 / 15 20 25", Sheet3.FIRST.table.joinToString(" / ") { it.joinToString(" ") { v -> num(v) } }); for ((x, y) in listOf(4 to 9, 9 to 16, 4 to 16, 9 to 25, 3 to 12, 5 to 20, 16 to 25)) assertEquals(0.0, sqrt((x * y).toDouble()) % 1, 1e-9) }

    @Test fun phonesTablesAndPages() { assertEquals(1.0, share(6.0, 24.0, 4.0), 1e-9); assertEquals(0.5, share(6.0, 48.0, 4.0), 1e-9); assertEquals(1.0, shareLeaning(0.25, 4.0, 0.0), 1e-9); assertTrue(shareLeaning(0.25, 4.0, 20.0) > 1.1); repeat(60) { val f = Folding.make(Random(it)); val feet = f.feet.toDouble(); val h = sqrt(f.leg.toDouble() * f.leg - ((feet + f.tops.toDouble()) / 2).let { w -> w * w }); val a = P(-feet / 2, 0.0); val c = P(f.tops.toDouble() / 2, h); val x = org.navgurukul.geometry.core.geo.meet(a, c, P(feet / 2, 0.0), P(-f.tops.toDouble() / 2, h))!!; assertEquals(f.cut.toDouble(), c far x, 1e-6); assertTrue(f.tops.isInt); assertTrue(f.told().bugAnswers.isNotEmpty()) }
        assertEquals("50", num(Folding(90, 36, 75).tops)); assertEquals("57 30", Folding(90, 36, 75).told().bugAnswers.values.joinToString(" ")); assertEquals(37.0, Ruled(5).lean, 0.2); for (n in listOf(3, 5, 7)) assertEquals(n.toDouble(), Ruled(n).let { it.spans(it.lean) }, 1e-9) }

    @Test fun reasonsAreJudgedByTheReasoner() { for ((i, c) in Links.STEPS.withIndex()) { assertTrue(c.fact, Links.judge(i, c.reason)); for (o in c.others) assertFalse("${c.fact} by $o", Links.judge(i, o)) }; assertEquals(setOf(Reason.AA, Reason.SHARED, Reason.CORRESPONDING), Links.STEPS.map { it.reason }.toSet()); assertTrue(PLAIN.keys.containsAll(Links.STEPS.flatMap { it.others + it.reason })) }
}
