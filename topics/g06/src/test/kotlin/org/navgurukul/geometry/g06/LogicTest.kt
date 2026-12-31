package org.navgurukul.geometry.g06

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.corners
import org.navgurukul.geometry.core.geo.kinds
import org.navgurukul.geometry.core.geo.Kind
import org.navgurukul.geometry.core.geo.simple
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sight
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

class LogicTest {
    private val r = Random(6)
    private fun look() = Sight.fresh().next(r, r.nextDouble())

    @Test fun eachWrongRuleGivesItsOwnAnswerOnTheProbe() {
        val p = IsIt(Makes.probe()); assertEquals("a b c d", p.answer)
        assertEquals(mapOf(NEEDS_LEVEL to "a c d", NEEDS_FAT to "a b d", NEEDS_MATCH to "a b", POINTS_DO to "a b c d e", GAP_FINE to "a b c d f"), p.bugAnswers)
        val l = CountName(ELL.sized(100.0), false); assertEquals("6", l.answer); assertEquals("5", l.bugAnswers[SKIPS_INNER]); assertEquals("no name", CountName(ELL.sized(100.0), true).bugAnswers[REGULAR_ONLY]); assertEquals("hexagon", CountName(ELL, true).answer) }

    @Test fun oneFaultAndOnlyOne() { repeat(3000) { val f = Fault.entries.random(r); val t = tri(r.nextDouble(36.0, 70.0), r.nextDouble(36.0, 74.0)); val e = t.spoil(f, r).sit(look(), r)
        assertEquals("$f", listOf(f.word), e.fails); assertFalse(e.isTriangle); assertEquals(f, faultOf(e)); assertTrue("$f crosses itself", e.clean())
        if (f == Fault.EXTRA) { assertEquals(4, e.ps.size); assertTrue("${corners(e.ps)}", corners(e.ps).max() <= 156.5) }
        if (f == Fault.GAP) { assertEquals(3, e.sides); assertEquals(2, e.corners); val wide = (0..200).minOf { i -> e.ps.last() far (e.ps[0] + (e.ps[1] - e.ps[0]) * (i / 200.0)) }; assertTrue("gap only $wide", wide > 11) }
        if (f == Fault.SOFT) assertTrue(e.ps.indices.all { i -> val at = e.rail.pts.minOf { it far e.ps[i] }; at > 5 }) } }

    @Test fun truePosesStayTrue() { repeat(3000) { val e = Makes.one(r, null, look()); assertTrue(e.isTriangle); assertTrue(Kind.TRIANGLE in kinds(e.ps)); assertTrue("${corners(e.ps)}", corners(e.ps).min() >= 9.9); assertEquals(100.0, e.reach, 0.01); val s = e.ps.indices.map { e.ps[it] far e.ps[(it + 1) % 3] }; assertTrue(s.min() >= 15.9) } }

    @Test fun theTapeKnowsOnlyTheEdge() {
        // Any triangle, however it is turned or stretched, prints the same tape from any start, either way.
        repeat(2000) { val e = Makes.one(r, null, look()).map(2.4) { it * 2.4 }; val w = Walk(e); w.cling(e.rail.at(r.nextDouble(e.rail.length)), 1.0); w.go((if (r.nextBoolean()) 1 else -1) * e.rail.length * 2.1)
            assertTrue(w.home); assertEquals(listOf(Mark.NOTCH, Mark.BAR, Mark.NOTCH, Mark.BAR, Mark.NOTCH, Mark.BAR), w.printed.marks); assertEquals(3, w.printed.done) }
        repeat(1500) { val f = Fault.entries.random(r); val e = Makes.one(r, f, look()); val t = e.tape(); when (f) { Fault.EXTRA -> { assertEquals(4, t.bars); assertTrue(t.home) }; Fault.GAP -> { assertFalse(t.home); assertTrue(t.stuck) }; else -> { assertTrue(t.bent); assertTrue(t.home); assertEquals(3, t.bars) } } }
        val l = ELL.sized(200.0).tape(); assertEquals(6, l.bars); assertEquals(1, l.marks.count { it == Mark.INNER }) }

    /** A finger that goes round the outline, a little off it, gets home on every shape, and goes back when it goes back. Half of them start right beside a corner, where a shake can send it down the wrong side first. */
    @Test fun aRealFingerGetsHome() { repeat(6000) { k -> val e = (if (k % 4 == 0) splinter() else if (k % 4 == 1) ring(r.nextInt(4, 8), r.nextInt(2), true, r).sized(230.0) else Makes.one(r, null, look()).sized(230.0)).let { x -> val t = r.nextDouble(360.0); if (k % 4 == 0) x.map { spin(it, P.O, t) } else x }
        val w = Walk(e); val off = P(r.nextDouble(-4.5, 4.5), r.nextDouble(-4.5, 4.5)); val from = if (r.nextBoolean()) r.nextDouble(e.rail.length) else e.rail.stops.random(r).at + r.nextDouble(-12.0, 12.0); assertTrue(w.cling(e.rail.at(from) + off, 24.0)); val way = if (r.nextBoolean()) 1 else -1
        var s = 0.0; while (s < e.rail.length * 2.2 && !w.home) { s += r.nextDouble(3.0, 14.0); w.reach(e.rail.at(from + way * s) + off + P(r.nextDouble(-2.5, 2.5), r.nextDouble(-2.5, 2.5))) }
        assertTrue("stuck at ${w.gone} of ${e.rail.length}, shape $k ${corners(e.ps)}", w.home); assertEquals(e.sides, w.printed.done) }
        // Back the way it came rubs the tape out.
        val e = tri(60.0, 60.0, 200.0); val w = Walk(e); w.cling(e.ps[0], 5.0); w.go(250.0); assertEquals(1, w.printed.done); w.go(-250.0); assertEquals(0, w.printed.bars)
        // By steps, as with the button.
        repeat(300) { val x = Makes.one(r, (Fault.entries + null).random(r), look()); val v = Walk(x); v.cling(x.rail.at(x.rail.stops[0].at), 1.0); var n = 0; while (!v.home && !v.stuck) { val d = v.toNext(); assertTrue("no next step", abs(d) > 1e-9); v.go(d); assertTrue(n++ < 12) }; if (x.open) assertTrue(v.stuck) else assertEquals(x.sides, n) } }

    /** People do not trace: they look at the hole, not the edge. This finger lags and cuts corners, runs on past every point before it turns, and wanders up to 12 off the edge. */
    @Test fun aCarelessFingerGetsHome() { var lost = 0; var held = 0; val worst = HashMap<Int, Int>(); val n = 600
        repeat(n) { k -> val e = (if (k % 3 == 0) splinter() else if (k % 3 == 1) Makes.one(r, null, Look(thin = 1.0)).sized(240.0) else Makes.one(r, null, look()).sized(230.0)).let { x -> val t = r.nextDouble(360.0); x.map { spin(it, P.O, t) } }
            val w = Walk(e); val side = r.nextInt(3); val from = e.rail.stops[side].at + (if (side < 2) e.rail.stops[side + 1].at - e.rail.stops[side].at else e.rail.length - e.rail.stops[side].at) * r.nextDouble(0.3, 0.7); val way = if (r.nextBoolean()) 1 else -1; w.cling(e.rail.at(from), 24.0); val beat = r.nextDouble(6.28); var at = e.rail.at(from); var s = 0.0; var still = 0; var most = 0.0
            while (s < e.rail.length * 1.6 && !w.home) { val goal = from + way * s; val tip = e.rail.stops.any { val d = ((it.at - goal) * way).mod(e.rail.length); d < 5 || d > e.rail.length - 5 }
                val here = e.rail.at(goal); val wide = e.rail.heading(goal).left * (12 * sin(s / 23 + beat)); val over = if (tip) e.rail.heading(goal - way * 8) * (way * r.nextDouble(8.0, 20.0)) else P.O
                at = at + (here + wide + over - at) * 0.45; w.reach(at); if (abs(w.gone) > most + 0.5) { most = abs(w.gone); still = 0 } else if (++still > 60) held++; s += r.nextDouble(2.0, 9.0) }
            if (!w.home) { lost++; worst[k % 3] = (worst[k % 3] ?: 0) + 1 } }
        println("SAY careless fingers lost: $lost of $n, by kind $worst, held up $held"); assertTrue("$lost of $n never got home, by kind $worst", lost == 0 && held < 60) }

    /** It still never jumps across: in the middle of the splinter a finger on its other long side does not pull the hole over. */
    @Test fun itNeverJumpsAcross() { val e = splinter(); val tip = e.rail.stops.map { it.at }; val w = Walk(e); w.cling(e.rail.at(tip[0]), 2.0); w.go(110.0); val was = w.gone; val here = e.rail.at(w.s!!); val over = e.rail.pts.zipWithNext().map { (a, b) -> org.navgurukul.geometry.core.geo.foot(here, a, b) }.filter { it far here in 5.0..60.0 }.minBy { it far here }
        repeat(20) { w.reach(over) }; assertTrue("from $was to ${w.gone}", abs(w.gone - was) < 12); assertEquals(0, w.printed.done) }

    @Test fun problemsAnswerThemselves() { val seen = HashSet<String>(); val bugs = HashSet<String>()
        repeat(4000) { val want = r.nextDouble(); val p = Makes.any(r, want); seen += p.family; bugs += p.bugAnswers.filter { it.value != p.answer }.keys; assertTrue(p.difficulty in 0.0..1.0)
            when (p) {
                is IsIt -> { assertEquals(6, p.shapes.size); assertTrue(p.shapes.count { it.isTriangle } in 2..4); assertTrue(p.shapes.all { it.fails.size < 2 }) }
                is WhatBroke -> assertEquals(p.shape.fails.firstOrNull() ?: "none", p.answer)
                is CountName -> { assertTrue(p.n in 3..10 && p.inward in 0..2); assertTrue("shape ${p.shape.ps}", simple(p.shape.ps)); assertTrue(p.shape.rail.stops.size == p.n) }
                is LetterWalk -> { assertTrue(p.walks(p.answer)); assertNotNull(p.bugAnswers[ANY_ORDER]); assertFalse(p.walks(p.bugAnswers[ANY_ORDER]!!)) }
                is ThreeLines -> { assertEquals(1, p.cloth.wins.size); assertTrue(p.bugAnswers.values.all { it != p.answer }) }
                is WordTest -> assertTrue(p.answer in listOf(WORKS, LETS_IN, KEEPS_OUT)) } }
        assertEquals(7, seen.size); assertEquals(BUGS.toSet(), bugs) }

    @Test fun quickEnoughForAPhone() { for (f in listOf(IS_IT, WHAT_BROKE, COUNT_NAME, LETTER_WALK, DRAW_TO_ORDER, THREE_LINES, WORD_TEST)) { val t = System.nanoTime(); repeat(60) { Makes.of(f, r, r.nextDouble()) }; val ms = (System.nanoTime() - t) / 60e6; println("SAY $f $ms ms"); assertTrue("$f takes $ms ms", ms < 40) } }

    @Test fun ringsAreFair() { for (n in 3..10) for (i in 0..(if (n < 4) 0 else if (n < 6) 1 else 2)) repeat(60) { val e = ring(n, i, true, r); assertEquals(n, e.ps.size); assertEquals("n $n in $i ${corners(e.ps)}", i, inwards(e)); assertTrue(simple(e.ps)) } }

    @Test fun lettersWalkEightWaysOf24() { fun orders(s: List<Char>): List<String> = if (s.size == 1) listOf("${s[0]}") else s.flatMap { c -> orders(s - c).map { "$c$it" } }
        repeat(200) { val p = Makes.lettered(r, 4, r.nextInt(2), look()); assertEquals(8, orders(p.letters).count { p.walks(it) }) }
        assertEquals(6, orders("ABC".toList()).count { LetterWalk(tri(50.0, 60.0), "ABC".toList()).walks(it) }) 
        // P and Q above S and R: a page reads P, Q, S, R.
        val box = Edge(listOf(P(0, 1), P(1, 1), P(1, 0), P(0, 0))); assertEquals("PQSR", LetterWalk(box, "PQRS".toList()).bugAnswers[ANY_ORDER]) }

    @Test fun wordsAreCheckedOnEveryWay() { assertEquals(250, WAYS.size); assertEquals(250, WAYS.toSet().size)
        val works = (1 until 64).map { m -> WORDS.filterIndexed { i, _ -> m shr i and 1 == 1 }.toSet() }.filter { verdict(it) == WORKS }
        assertEquals(SHORTEST.toSet(), works.filter { w -> works.none { it != w && w.containsAll(it) } }.toSet())
        for (w in WORD_TESTS) assertEquals("$w", verdict(w) == LETS_IN, sneaks(w).isNotEmpty())
        assertEquals(WORKS, verdict(setOf(STRAIGHT, THREE, CORNERS3))); assertEquals(LETS_IN, verdict(setOf(STRAIGHT, CORNERS3))); assertEquals(KEEPS_OUT, verdict(setOf(CLOSED, STRAIGHT, THREE, LEVEL))); assertNull(verdict(setOf(CLOSED, LEVEL)))
        assertEquals(setOf(WORKS, LETS_IN, KEEPS_OUT), WORD_TESTS.map { verdict(it) }.toSet()) }

    /** Ella does exactly what she is told, and never crosses her own line. */
    @Test fun ellaObeys() { repeat(1500) { val words = WORDS.filter { r.nextBoolean() }.toSet(); val w = oddest(words, r); val e = w.draw(words, r); assertTrue("$w crosses", e.clean())
        if (w.n > 1) { assertEquals(w.n, e.sides); assertEquals(w.corners, e.corners) }; if (CLOSED in words) assertFalse(e.open); if (STRAIGHT in words) assertTrue(e.straight); if (THREE in words) assertEquals(3, e.sides); if (CORNERS3 in words) assertEquals(3, e.corners)
        if (sneaks(words).isEmpty()) assertTrue(e.isTriangle) else assertFalse(e.isTriangle)
        val n = e.ps.size; val s = List(e.sides) { e.ps[it] far e.ps[(it + 1) % n] }
        if (MATCH in words && w.n > 1) assertTrue("$s", s.max() - s.min() < 0.02 * s.max())
        if (LEVEL in words && w.n > 1) assertTrue("no level side in $w", List(e.sides) { offLevel(e.ps[(it + 1) % n] - e.ps[it]) }.min() < 0.01) } }

    @Test fun theCheckedCloth() { val c = Tailor.FIRST; assertEquals(35, c.choices.size); assertEquals("BDF", c.write(c.answer)); assertEquals(1, c.wins.size)
        val cut = { s: String -> c.cut(s.map { it - 'A' }) }; assertTrue(cut("BEF") is Cut.Stained); assertTrue(cut("BCD") is Cut.Torn); assertTrue(cut("ADF") is Cut.Bent)
        val plain = Cloth(c.lines.map { Chalk(it.a, it.b) }, emptyList(), emptyList()); assertEquals(9, plain.wins.size); assertEquals(5, Cloth(plain.lines, c.stars, emptyList()).wins.size)
        val a = corners(c.flag()).map { Math.round(it) }.sorted(); assertEquals(listOf(28L, 69L, 83L), a); assertNotNull(c.beads)
        assertEquals(mapOf(POINTS_DO to "ADF", GAP_FINE to "BCD"), ThreeLines(c).bugAnswers); assertEquals(1, Tailor.FOUR.wins.size) }

    @Test fun clothsHaveOneAnswer() { val start = System.nanoTime(); val back = IntArray(6)
        for (level in 1..5) repeat(160) { val c = Tailor.cloth(level, r, look()); if (c === Tailor.FIRST || c === Tailor.FOUR) back[level]++; assertEquals(1, c.wins.size); assertNotNull(c.beads); assertEquals(if (level == 5) 4 else 3, c.sides); val win = c.cut(c.answer); assertTrue(win is Cut.Won)
            assertTrue(c.stars.all { org.navgurukul.geometry.core.geo.holds(c.flag(), it) }); if (level in 3..4) { assertNotNull(c.trap { it is Cut.Bent }); assertNotNull(c.trap { it is Cut.Torn }) }
            for (w in c.choices) when (val x = c.cut(w)) { is Cut.Torn -> assertNotNull(c.lines[x.line].gap); is Cut.Bent -> assertTrue(c.lines[x.line].bow != 0.0); is Cut.Crossed -> assertEquals(4, c.sides); else -> {} } }
        println("SAY cloths fell back ${back.toList()}, ${(System.nanoTime() - start) / 800e6} ms each"); assertTrue("too often the spare cloth ${back.toList()}", back.sum() < 20) }

    /** The puzzle a learner sets can be set, takes more than one star, and its flag lies inside no other. */
    @Test fun ownPuzzles() { val t0 = System.nanoTime(); val few = IntArray(8); val lucky = ArrayList<Double>(); repeat(150) { val g = Tailor.goal(r, look()); few[g.few]++; lucky += g.luck; assertTrue(g.flag in g.cloth.fits(emptyList())); assertTrue(g.cloth.lines.all { it.bow == 0.0 && it.gap == null }); assertTrue(g.cloth.takes(P(0.5, 0.5), emptyList()) || g.cloth.lines.any { it.far(P(0.5, 0.5)) <= 0.25 })
            val f = g.cloth.flag(g.flag); val spots = (2..48).flatMap { x -> (2..48).map { P(x / 5.0, it / 5.0) } }.filter { org.navgurukul.geometry.core.geo.holds(f, it) && g.cloth.takes(it, emptyList()) }; assertEquals(listOf(g.flag), g.cloth.fits(spots)) }
        println("SAY own puzzles by fewest stars: ${few.toList()}, luck ${lucky.sorted().let { listOf(it[15], it[75], it[135]) }}, ${(System.nanoTime() - t0) / 150e6} ms each"); assertEquals(0, few[0] + few[1]); assertTrue("two blind stars win too often", lucky.average() < 0.15) }
    /** Of the three walks along four lines, one is plain, one has a corner pointing in and one crosses itself. */
    @Test fun fourLinesThreeWalks() { var k = 0; while (k < 2000) { val ls = List(4) { Tailor.across(P(r.nextDouble(2.0, 8.0), r.nextDouble(2.0, 8.0)), P(r.nextDouble(2.0, 8.0), r.nextDouble(2.0, 8.0))) }; if (ls.any { it == null }) continue; val c = Cloth(ls.map { Chalk(it!!.first, it.second) }, emptyList(), emptyList(), 4); val cuts = c.choices.map { c.cut(it) }; if (cuts.any { it is Cut.NeverMeet }) continue; k++
        assertEquals(1, cuts.count { it is Cut.Crossed }); val won = c.wins.map { inwards(Edge(c.flag(it))) }.sorted(); assertEquals(listOf(0, 1), won) } }

    @Test fun overlapsNeverHaveSeven() { var most = 0; repeat(60000) { val a = List(3) { P(r.nextDouble(10.0), r.nextDouble(10.0)) }; val b = List(3) { P(r.nextDouble(10.0), r.nextDouble(10.0)) }; if (abs(org.navgurukul.geometry.core.geo.signedArea(a)) < 1 || abs(org.navgurukul.geometry.core.geo.signedArea(b)) < 1) return@repeat; most = maxOf(most, overlap(a, b).size) }; assertEquals(6, most)
        val t = tri(60.0, 60.0).ps.let { q -> val c = org.navgurukul.geometry.core.geo.centroid(q); q.map { it - c } }; assertEquals(6, overlap(t, t.map { spin(it, P.O, 180.0) }).size) }

    @Test fun theSnippedCornerAndTheLongThinOne() { for (n in 3..8) { val e = ring(n, 0, true, r).ps; val i = r.nextInt(n); val a = e[(i + n - 1) % n]; val b = e[(i + 1) % n]; val q = e.take(i) + (e[i] + (a - e[i]) * 0.3) + (e[i] + (b - e[i]) * 0.3) + e.drop(i + 1); assertEquals(n + 1, org.navgurukul.geometry.core.geo.trueCorners(q).size) }
        fun corner(x: Double, y: Double, z: Double) = Math.acos((y * y + z * z - x * x) / (2 * y * z)) * 180 / Math.PI
        assertEquals(1.1, corner(2.0, 90.0, 91.0), 0.15); assertEquals(60.0, corner(90.0, 2.0, 91.0), 1.0); assertEquals(119.0, corner(91.0, 2.0, 90.0), 1.0) }

    @Test fun habitsAndWishes() { val level = tri(50.0, 60.0).ps; assertEquals(Habit.LEVEL, habit(listOf(level, tri(40.0, 80.0).ps, tri(20.0, 30.0).ps))); val t = level.map { spin(it, P.O, 25.0) }; assertFalse(has(Habit.LEVEL, t)); assertTrue(DrawToOrder.keeps(Wish.NO_LEVEL, t)); assertFalse(DrawToOrder.keeps(Wish.NO_LEVEL, level)); assertTrue(DrawToOrder.keeps(Wish.POINT_DOWN, level.map { spin(it, P.O, 180.0) })); assertTrue(DrawToOrder.keeps(Wish.ONE_IN, ELL.ps)); assertTrue(DrawToOrder(6, Wish.ONE_IN).right(ELL.ps))
        for (h in Habit.entries) assertTrue(h.say.isNotBlank())
        // What a drawing still lacks is said as it is: two corners that point in are not "none".
        assertEquals("no corner points 'in'", Wish.ONE_IN.missing(level)); assertEquals("'2' corners point in", Wish.ONE_IN.missing(TEE.ps)); assertFalse(DrawToOrder.keeps(Wish.ONE_IN, TEE.ps)) }

    /** Rounded corners still add up, and each stays within a degree of the truth. */
    @Test fun degreesAddUp() { repeat(3000) { val q = if (it % 3 == 0) ring(r.nextInt(4, 8), r.nextInt(2), true, r).ps else Makes.one(r, null, look()).ps; val c = corners(q); val w = whole(c); assertEquals(180 * (q.size - 2), w.sum()); for (i in c.indices) assertTrue(abs(w[i] - c[i]) < 1) }
        assertEquals(listOf(1, 60, 119), whole(listOf(1.1, 59.6, 119.3)).sorted()) }

    /** In the round window the sea is filled to the lowest side: once the water leans as the shape does, that side lies on it from end to end. */
    @Test fun theWaterMeetsTheSide() { repeat(500) { val off = r.nextDouble(28.0, 41.0) * (if (r.nextBoolean()) 1 else -1); val t = tri(60.0, 60.0, 196.0); val c = t.middle; val e = t.map { spin(it, c, off) - c }; val sea = depthOfSide(e, off)
        val level = e.ps.map { spin(it, P.O, -off).y + sea }.sorted(); assertEquals(0.0, level[0], 1e-6); assertEquals(0.0, level[1], 1e-6); assertTrue(level[2] > 100); assertTrue("the sea must be seen in the window", sea in 60.0..110.0) } }

    /** The long splinter told in words hangs with its point straight down, and no length changed. */
    @Test fun theSplinterHangs() { repeat(300) { val e = Makes.one(r, null, look()); val h = hung(e); assertEquals(0.0, h.ps[2].x, 1e-6); assertEquals(0.0, h.ps[0].x + h.ps[1].x, 1e-6); assertEquals(-(e.ps[2] far (e.ps[0] + e.ps[1]) / 2.0), h.ps[2].y, 1e-6); for (i in 0..2) assertEquals(e.ps[i] far e.ps[(i + 1) % 3], h.ps[i] far h.ps[(i + 1) % 3], 1e-6); assertEquals(org.navgurukul.geometry.core.geo.signedArea(e.ps), org.navgurukul.geometry.core.geo.signedArea(h.ps), 1e-5) } }

    /** The first corner is printed again at home, as it was. On the way round a room that can be the one that turns inward. */
    @Test fun homeIsTheFirstCorner() { val e = ELL.sized(200.0); val i = e.rail.stops.indexOfFirst { it.mark == Mark.INNER }; val w = Walk(e); assertTrue(w.cling(e.rail.at(e.rail.stops[i].at), 2.0)); w.go(e.rail.length); assertTrue(w.printed.home); assertEquals(Mark.INNER, w.printed.marks.first()); assertEquals(6, w.printed.bars) }

    @Test fun revealingProblemsReveal() { for (b in BUGS) repeat(300) { val p = Makes.revealing(b, r, look()); assertTrue("$b", p.bugAnswers.containsKey(b)); assertTrue("$b gives the true answer ${p.answer}", p.bugAnswers[b] != p.answer)
        // A last question that can be won by a coin, or by saying yes to everything, shows nothing.
        if (p is IsIt) { assertTrue(p.posed); assertEquals(4, p.shapes.size); assertEquals(3, p.shapes.count { it.isTriangle }); assertEquals(1, p.shapes.count { it.clean() && !it.isTriangle }) } } }

    // ---- what comes for someone who returns ----

    /** Something with a corner pointing in lies under the cloth. Its name, the name without those corners, and "no name" are all there to choose, and a finger can read it. */
    @Test fun whatIsBuriedCanBeReadAndNamed() { val names = HashSet<String>()
        repeat(1200) { val p = buried(r, look()); val e = p.shape; names += p.answer; assertTrue(p.byName && p.inward in 1..2 && e.straight && !e.open && simple(e.ps)); assertEquals(210.0, e.reach, 0.01); assertTrue(e.rail.pts.all { abs(it.x) < 106 && abs(it.y) < 106 })
            val c = p.choices(); assertEquals("$c", 4, c.toSet().size); assertTrue(p.answer in c && p.said(p.n - p.inward) in c && CountName.NO_NAME in c); assertEquals(p.said(p.n - p.inward), p.bugAnswers[SKIPS_INNER]); assertTrue(p.bugAnswers.values.all { it in c && it != p.answer }); assertEquals("each has a name people use", emptyList<String>(), c - CountName.NAMES.toSet())
            // Nothing of the edge shows in the hole while it waits.
            val at = clear(e); assertTrue("${e.rail.at(e.rail.nearest(at)) far at}", (e.rail.at(e.rail.nearest(at)) far at) > HOLE)
            // Once round, a little off the edge, and also by steps.
            val w = Walk(e); val off = P(r.nextDouble(-4.5, 4.5), r.nextDouble(-4.5, 4.5)); val from = r.nextDouble(e.rail.length); assertTrue(w.cling(e.rail.at(from) + off, 24.0)); val way = if (r.nextBoolean()) 1 else -1; var s = 0.0; while (s < e.rail.length * 2.2 && !w.home) { s += r.nextDouble(2.0, 9.0); w.reach(e.rail.at(from + way * s) + off) }
            assertTrue("stuck at ${w.gone} of ${e.rail.length} on ${p.answer}", w.home); assertEquals(p.n, w.printed.done); assertEquals(p.inward, w.printed.marks.count { it == Mark.INNER }) }
        assertEquals(setOf("quadrilateral", "pentagon", "hexagon", "octagon"), names) }

    /** All she says is true of her own three. What she shows, or a learner's break, is a triangle that proves it wrong; and what she says next is always still true of everything on the string. */
    @Test fun everyClaimButTheLastCanBeBroken() { repeat(1000) { val hers = Claim.hers(r); assertEquals(Claim.UP, Claim.next(hers)); for (c in Claim.entries) assertTrue("$c", hers.all { c.holds(it) })
            val flags = ArrayList(hers); val said = ArrayList<Claim>(); while (true) { val c = Claim.next(flags); assertTrue("$c twice", c !in said); said += c; if (c == Claim.EDGE) break; val b = Claim.breaker(c, r); assertTrue(b.isTriangle); assertFalse("$c", c.holds(b.ps)); assertEquals(Break(c).answer, Break(c).said(b.ps)); flags += b.ps }
            assertEquals("each is said when each is broken alone", Claim.entries, said) }
        // The last one is true of every triangle there is, so nobody can break it.
        repeat(2000) { val e = Makes.one(r, null, look()); assertTrue(Claim.EDGE.holds(e.ps) && e.fails.isEmpty()) }; assertEquals(Break.NOBODY, Break(Claim.EDGE).answer); assertTrue(Break(Claim.EDGE).bugAnswers.isEmpty())
        for (c in Claim.entries - Claim.EDGE) assertEquals(mapOf(c.bug!! to Break.NOBODY), Break(c).bugAnswers)
        // Near the edge a drawing is judged as it is told: 7 degrees off level is not level.
        assertFalse(Claim.LEVEL.holds(tri(60.0, 60.0).map { spin(it, P.O, 7.0) }.ps)); assertTrue(Claim.LEVEL.holds(tri(60.0, 60.0).map { spin(it, P.O, 3.0) }.ps)) }

    /** Of four words that work, three can go and one can not. Take one away from any short list, and strangers get in. */
    @Test fun onlyStraightMustStay() { assertEquals(STRAIGHT, MustStay().answer); assertEquals(WORKS, verdict(MustStay.FULL)); for (w in MustStay.FULL - STRAIGHT) assertTrue(w, MustStay.FULL - w in SHORTEST); assertTrue(sneaks(MustStay.FULL - STRAIGHT).isNotEmpty()); for (l in SHORTEST) for (w in l) assertTrue("$l without $w", sneaks(l - w).isNotEmpty())
        // An open path with three sides has two corners, whichever way it is drawn.
        assertTrue(WAYS.filter { !it.home && it.n == 3 }.all { it.corners == 2 }); for (w in listOf(MATCH, LEVEL)) for (l in SHORTEST) assertEquals(KEEPS_OUT, verdict(l + w)) }

    /** At first the two papers share a triangle that anybody can see, and no more than that: the rest is for the learner to find. A side too short to see is spoken of. */
    @Test fun twoPapersStartPlain() { fun mid(e: Edge): List<P> { val c = org.navgurukul.geometry.core.geo.centroid(e.ps); return e.ps.map { it - c } }
        repeat(800) { val a = mid(tri(60.0, 60.0, 178.0)); val b = mid(tri(r.nextDouble(54.0, 62.0), r.nextDouble(58.0, 66.0), 172.0)); val (at, turn) = laidOn(a, b, r); assertEquals(at, onSheet(b, at, turn)); val s = overlap(a, b.map { spin(it, P.O, turn) + at }); assertEquals(3, s.size); assertTrue("${shortest(s)}", shortest(s) > 34); assertEquals("The shared part has 3 sides", countOf(s)) }
        assertEquals("The shared part has 4 sides, one very short", countOf(listOf(P(0, 0), P(60, 0), P(33, 50), P(27, 50)))); assertEquals("They share nothing yet", countOf(emptyList())) }

    /** Whoever is stuck gets there by doing what each hint says, from any list. */
    @Test fun hintsLeadToAShortList() { for (m in 0 until 64) { var on = WORDS.filterIndexed { i, _ -> m shr i and 1 == 1 }.toSet(); var n = 0; while (on !in SHORTEST) { val (w, give) = nudge(on)!!; assertEquals("$w from $on", give, w !in on); on = if (give) on + w else on - w; assertTrue("round and round from $m", n++ < 7) }; assertEquals(null, nudge(on)) } }

    /** Two films part in more places than one: all of those count. Where the lines lie on each other, none does. */
    @Test fun whereTwoFilmsPart() { repeat(400) { val base = Makes.one(r, null, look().copy(thin = 0.1)); for (f in listOf(Fault.GAP, Fault.BENT, Fault.SOFT)) { val bad = base.spoil(f, r, 1.0); for (p in bad.faults()) assertTrue("$f", disagree(base, bad, p, 7.0))
            for (i in 0 until 60) { val q = bad.rail.at(bad.rail.length * i / 60.0); val off = base.rail.at(base.rail.nearest(q)) far q; if (off > 3.5) assertTrue("$f is $off apart here", disagree(base, bad, q, 7.0)) }
            // The middle of a whole side that nothing was done to.
            val far = (0 until 60).map { base.rail.at(base.rail.length * it / 60.0) }.filter { q -> (0..200).all { i -> val z = bad.rail.at(bad.rail.length * i / 200.001); (z far q) > 12 || (base.rail.at(base.rail.nearest(z)) far z) < 1e-6 } && (0..200).all { i -> val z = base.rail.at(base.rail.length * i / 200.001); (z far q) > 12 || (bad.rail.at(bad.rail.nearest(z)) far z) < 1e-6 } }
            assertTrue(far.all { !disagree(base, bad, it, 7.0) }) } } }
}
