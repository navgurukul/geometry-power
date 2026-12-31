package org.navgurukul.geometry.g28

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.Fact
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.Reasoner
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.convex
import org.navgurukul.geometry.core.geo.corners
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.World
import kotlin.math.abs
import kotlin.random.Random

/** The mathematics on its own, with no screen: thousands of random cases in a few seconds. */
class LogicTest {
    private val r = Random(28)
    private fun close(a: Double, b: Double, by: Double = 1e-6, say: String = "") = assertTrue("$say: $a is not $b", abs(a - b) <= by)

    @Test fun aRimCornerIsHalfOfWhatItLooksAt() { repeat(4000) { val c = 10 + r.nextDouble() * 330; val p = c / 2 + 3 + r.nextDouble() * (360 - c - 6); val s = Seen(c, norm(p)); close(angle(s.a, s.at, s.b), Rule.rim(c), 1e-6, "c $c, p $p")
        assertEquals("the middle lies inside the corner", s.holdsMiddle, run { val f = (s.a - s.at).dir; val w = norm((s.b - s.at).dir - f).let { if (it > 180) it - 360 else it }; val m = norm((P.O - s.at).dir - f).let { if (it > 180) it - 360 else it }; if (w > 0) m in 0.0..w else m in w..0.0 }) } }
    @Test fun theSticksStayOnTheirRing() { repeat(3000) { val g = Ring(50 + r.nextDouble() * 100); val t = g.tip(g.keep(r.nextDouble() * 360)); close(angle(g.a, t, g.b), g.deg, 1e-6); assertTrue(t.y > 0); close((t - g.o).len, g.r); close(Ring(g.deg).phi(t), g.keep(g.phi(t)), 1e-6)
        // Inside the ring the sticks must open, outside they must close: on this side of the nails.
        val out = g.o + (t - g.o) * (1.02 + r.nextDouble() * 0.4); val inn = g.o + (t - g.o) * (1 - r.nextDouble() * 0.3 - 0.02); if (out.y > 1) assertTrue(angle(g.a, out, g.b) < g.deg); if (inn.y > 1) assertTrue(angle(g.a, inn, g.b) > g.deg) }
        close(Ring(60.0).r, 92.376, 1e-3); close(Ring(60.0).up, 46.188, 1e-3); close(Ring(90.0).up, 0.0)
        // 120° on the other side closes the ring that 60° left open. Nothing else does.
        for (x in listOf(60, 90, 120, 150)) { val low = Ring(x.toDouble()); val same = abs(low.r - Ring(60.0).r) < 1e-9 && abs(-low.up - Ring(60.0).up) < 1e-9; assertEquals("$x", x == 120, same) } }

    @Test fun everyAnswerIsTrueInItsFigure() { val seen = HashMap<String, Int>(); repeat(9000) { val q = Make.of(r, Make.ALL[it % 7], World(), r.nextDouble()); seen.merge(q.family, 1, Int::plus); val f = Fig(q, Look(tilt = r.nextDouble(), small = r.nextDouble()), r); assertTrue("${q.task}: ${q.answer}", f.honest())
        when (val t = q.task) {
            is Task.Four -> { val got = corners(t.ps); for (i in 0..3) close(got[i], t.sizes[i], 1e-5, "$t"); assertTrue(convex(t.ps)); close(t.sizes.sum(), 360.0); if (!t.find) { assertEquals("$t", fits(t.ps, 1e-7), q.answer == Q.YES); assertEquals(abs(t.sizes[0] + t.sizes[2] - 180) < 1e-9, q.answer == Q.YES) } }
            is Task.Across -> { close(angle(f["P"], f["A"], f["B"]), t.a, 1e-6); if (t.hidden) assertTrue("the string must miss the middle to be seen", abs(t.arc - 180) >= 20) else close(angle(f["A"], f["P"], f["B"]), 90.0) }
            is Task.Marks -> { val s = 360.0 / t.n; assertTrue(t.from >= 1 && t.from + t.g < t.n); close(angle(f["A"], f["P"], f["B"]), s * t.g / 2, 1e-6) }
            is Task.Spoke -> { close(angle(f["B"], f["A"], f["O"]), t.a); if (t.back) close(t.a.toString().toDouble(), q.answer.toDouble()) }
            is Task.Two -> { close(angle(f["A"], f["P"], f["B"]), t.e); assertTrue("places apart", abs(norm(t.p - t.q)).let { minOf(it, 360 - it) } > 15) }
            is Task.Half -> { close(angle(f["A"], f["O"], f["B"]), t.c); close(angle(f["A"], f["P"], f["B"]), t.c / 2) }
            is Task.Short -> { close(angle(f["A"], f["P"], f["B"]), 180 - t.c / 2); close(angle(f["A"], f["O"], f["B"]), t.c) } }
        q.answer.toDoubleOrNull()?.let { a -> if (q.unit == "°") for ((b, v) in q.bugAnswers) v.toDoubleOrNull()?.let { x -> assertTrue("$b says $x, truth $a in ${q.task}", abs(x - a) >= 4) } }
        assertTrue(q.bugAnswers.values.none { it == q.answer }); assertTrue(q.answer == Q.YES || q.answer == Q.NO || q.answer == Q.CANT || q.answer.toDouble() > 0) }
        assertEquals(7, seen.size) }
    @Test fun whatIsHeard() { repeat(2000) { val q = Make.of(r, Make.ALL[it % 7], World(), r.nextDouble()); assertEquals(q.answer, q.heard(q.answer)); for ((b, v) in q.bugAnswers) if (v != Q.WIDER) assertEquals("$b in ${q.task}", v, q.bugAnswers[q.bug(q.heard(v))]); assertEquals(null, q.bug(q.answer)); for (d in 1..4) assertTrue(q.ask(d).length in 20..130)
        for (g in q.bugAnswers.values + q.answer + "7") assertTrue(q.means(g).length > 10); assertTrue(q.why.length > 20 && q.sum.length > 5); assertTrue("${q.task}: ${q.hints}", q.hints.none { h -> Regex("(?<!\\d)${Regex.escape(q.answer)}°").containsMatchIn(h) }) }
        val near = generateSequence { Make.two(r, "a plate", false, true) }.first { (it.task as Task.Two).e.let { e -> e < 80 && e != 44.0 } }; assertEquals(Q.WIDER, near.heard("88"))
        // The middle's corner, the other side's, and what no corner of a triangle can have are other mistakes.
        val e = (near.task as Task.Two).e; for (x in listOf(2 * e, 180 - e, 180.0, 400.0)) assertNull("$x at $e", near.bug(near.heard(nice(x))))
        val back = Make.short(r, "a plate", true); assertFalse("it is the small corner itself, not half of it", "half" in back.means(back.bugAnswers.getValue(Bug.SMALL))); val there = Make.short(r, "a plate", false); assertTrue("half of the" in there.means(there.bugAnswers.getValue(Bug.SMALL)))
        assertEquals(Bug.NEAR, near.bug(Q.WIDER)); assertNull(near.bug(near.heard("5"))) }
    @Test fun theWrongRules() { val q = Make.half(Random(1), "a plate", false, false); val c = (q.task as Task.Half).c; assertEquals(nice(c / 2), q.answer); assertEquals(nice(c), q.bugAnswers[Bug.SAME])
        // The first question of the design: 80° in the middle.
        assertEquals(160.0, Rule.rimBy(Bug.OTHER, 80.0)!!, 0.0); assertEquals(80.0, Rule.rimBy(Bug.SAME, 80.0)!!, 0.0); assertEquals(10.0, Rule.rimBy(Bug.SUM, 80.0)!!, 0.0); assertEquals(50.0, Rule.rimBy(Bug.SMALL, 260.0)!!, 0.0)
        for (b in Bug.ALL) repeat(200) { val p = Make.forBug(r, b, World()); assertTrue("$b never shows in ${p.task}", b in p.bugAnswers) } }
    @Test fun difficultiesReachEverywhere() { for (w in listOf(0.0, 0.1, 0.2, 0.3, 0.4, 0.5, 0.6, 0.7, 0.8)) { val qs = List(300) { Make.near(r, w, World()) }; assertTrue("$w: ${qs.sumOf { abs(it.difficulty - w) } / 300}", qs.sumOf { abs(it.difficulty - w) } / 300 < if (w < 0.05) 0.14 else 0.11); assertTrue("$w: only ${qs.map { it.family }.toSet()}", qs.map { it.family }.toSet().size >= if (w in 0.15..0.6) 3 else 1) } }

    @Test fun hoopsStopAtTheRightPost() { assertEquals(listOf(true, false, true, true), listOf(Pool.BOX, Pool.LEAN, Pool.KITE, Pool.SLANT).map { it.fits }); for (p in listOf(Pool.BOX, Pool.LEAN, Pool.KITE, Pool.SLANT)) { val c = p.hoop.at(p.stop); for (i in listOf(0, 1) + p.hit) close(c.c far p.ps[i], c.r, 1e-6, p.name); assertEquals(p.fits, p.hit.size == 2); for (i in listOf(2, 3) - p.hit.toSet()) assertTrue("the last post must be outside the hoop", (c.c far p.ps[i]) > c.r + 0.05); assertTrue(p.low < p.stop - 0.2)
            // Nothing is touched while it still swells.
            for (h in 0..9) { val e = p.hoop.at(p.low + (p.stop - p.low) * h / 10); for (i in 2..3) assertTrue("${p.name} already holds a post", (e.c far p.ps[i]) > e.r) } }
        assertEquals(listOf(70.0, 110.0, 70.0, 110.0), Pool.LEAN.sizes); assertEquals(90.0, Pool.KITE.sizes[1], 0.0); assertEquals(90.0, Pool.KITE.sizes[3], 0.0)
        repeat(400) { val a = 60.0 + r.nextInt(12) * 5; val b = 60.0 + r.nextInt(12) * 5; val ps = onRing(listOf(a, b, 180 - a, 180 - b), r); if (ps != null) { assertTrue(fits(ps)); val m = Pool.made(listOf(a, b, 180 - a, 180 - b), r); assertTrue(m.fits) } } }
    @Test fun theNumbersOfTheHoopChange() { val seen = HashSet<List<Double>>(); repeat(200) { val fit = it % 2 == 0; val p = Pool.some(fit, r); seen += p.sizes; assertEquals(fit, p.fits); assertEquals(fit, p.sizes[0] + p.sizes[2] == 180.0); assertEquals(360.0, p.sizes.sum(), 0.0); for ((x, y) in p.sizes.zip(corners(p.ps))) close(x, y, 1e-6); assertTrue("${p.sizes}", p.clear); assertTrue(p.low < p.stop - 0.2) }; assertTrue("only ${seen.size}", seen.size > 40) }
    /** The Rule Book only tells what was on screen: the first two halls have no hook in the middle. */
    @Test fun theGameKeepsWhatWasSeen() { for (level in 1..4) repeat(40) { val h = Hall.make(level, r); val middle = Hall.MIDDLE in h.hooks; assertEquals("level $level", level >= 3, middle); assertEquals(middle, "from the middle" in Keep.game(level, middle).words) } }
    @Test fun thePhoneTurnsTheLine() { val p = Phone(); assertNull(p.turned(170.0, -20.0)); assertNull("a hand trembles", p.turned(172.0, -20.0)); close(p.turned(-175.0, -20.0)!!, -5.0); close(p.turned(171.0, -5.0)!!, -19.0); p.rest(); assertNull(p.turned(100.0, 8.0)); close(p.turned(90.0, 8.0)!!, -2.0) }
    @Test fun fairCuts() { close(Rule.share(180.0), 0.5); assertEquals("20 to 80", parts(Rule.share(120.0))); assertEquals("20 to 80", parts(Rule.share(240.0))); repeat(3000) { val s = Sheet(listOf(60.0, 90.0, 120.0).random(r), r.nextDouble() * 360, 0.0).let { it.twist((r.nextDouble() - 0.5) * 200) }; val f = P.polar(1.0, s.p); val a = P.polar(1.0, s.a); val b = P.polar(1.0, s.b); close(angle(a, f, b), s.w, 1e-6, "$s"); if (s.w == 90.0) { close(a far b, 2.0); close(s.share, 0.5) }
        // The part beyond the cut, counted by throwing dots.
        if (it < 6) { val n = 60000; var k = 0; repeat(n) { val q = P.polar(kotlin.math.sqrt(r.nextDouble()), r.nextDouble() * 360); if (((b - a) cross (q - a)) < 0) k++ }; close(k / n.toDouble(), s.share, 0.01, "$s") } } }

    @Test fun theTwiceIsProvedWithoutItself() { for ((p, a, b) in listOf(Triple(82.0, 208.0, 330.0), Triple(30.0, 266.0, 334.0), Triple(152.0, 246.0, 318.0), Triple(70.0, 200.0, 310.0))) { val f = Proof.figure(p, a, b); close(f["D"] far (P.O - f["P"]), 0.0); close(f["A"] far P.polar(1.0, a), 0.0); val re = Reasoner(f.facts(), f, Proof.RULES); assertEquals(Proof.KNOWN, Proof.pairs(re))
        assertTrue("2a", re.follows(Fact.read("∠AOD = 2∠OPA")!!)); assertTrue("2b", re.follows(Fact.read("∠BOD = 2∠OPB")!!)); assertTrue("the twice follows", re.follows(Fact.read("∠AOB = 2∠APB")!!)); assertFalse(re.follows(Fact.read("∠OPA = ∠OPB")!!)) } }

    @Test fun theCheckedHall() { val h = Hall.first(); assertEquals(2052, h.plans()); val won = h.answers(); assertEquals(1, won.size); assertEquals(h.made, won[0]); assertEquals(listOf(80, 60), won[0].map { h.lamps[it.lamp] }); assertEquals(listOf(14, 1), won[0].map { it.start }); val flood = Hang(h.lamps.indexOf(120), 1); assertEquals(12, h.lit(listOf(null, flood)).count { it > 0 }); assertEquals((1..12).toList(), (1..18).filter { h.lit(listOf(null, flood))[it] > 0 })
        // Next night the hook hangs elsewhere, and other lamps are right.
        val g = Hall(3, listOf(Hall.MIDDLE, 3), h.lamps, h.pictures, emptyList()); val two = g.answers(); assertEquals(1, two.size); assertEquals(listOf(120, 40), two[0].map { g.lamps[it.lamp] }) }
    @Test fun everyHallHasOneAnswer() { val t = System.nanoTime(); var most = 0L; for (level in 1..5) repeat(120) { val s = System.nanoTime(); val h = Hall.make(level, r); most = maxOf(most, System.nanoTime() - s); assertTrue(h.won(h.made)); assertEquals(level, h.level); assertEquals(h.lamps.toSet().size, h.lamps.size); assertTrue(h.lamps.all { it in 20..160 }); assertEquals(when (level) { 1 -> 1; 4 -> 3; else -> 2 }, h.hooks.size)
        if (level < 5) { assertEquals("level $level", 1, h.answers().size); val n = Night(h); assertTrue("the wrong rule must be able to show", n.bugAnswers.isNotEmpty() || h.hooks.indices.all { h.hooks[it] == 0 || Hall.trap(h.lamps[h.made[it].lamp]) !in h.lamps }) } else { assertEquals(18, h.pictures.size); val sums = h.answers(60).map { p -> p.sumOf { h.lamps[it.lamp] } }.toSet(); assertEquals(setOf(180), sums) }
        val n = Night(h); assertEquals(n.answer, n.heard(h.made)); assertTrue(n.answer !in n.bugAnswers.values)
        // A lamp never lights the wall beside its own hook.
        for ((i, g) in h.made.withIndex()) if (h.hooks[i] != 0) for (j in 0 until Hall.panels(h.lamps[g.lamp], h.hooks[i])) assertFalse(Hall.wrap(g.start + j).let { it == h.hooks[i] || it == Hall.wrap(h.hooks[i] + 1) }) }
        println("SAY-NOT halls: ${(System.nanoTime() - t) / 1000000} ms for 600, slowest ${most / 1000000} ms") }
    @Test fun guessingLosesTheGame() { for ((level, most) in listOf(1 to 0.10, 2 to 0.05, 3 to 0.05, 4 to 0.02)) { var won = 0; val n = 4000; var h = Hall.make(level, r); repeat(n) { if (it % 40 == 0) h = Hall.make(level, r); val ls = h.lamps.indices.shuffled(r); val plan = h.hooks.indices.map { i -> (1..18).filter { s -> Hall.allowed(h.lamps[ls[i]], h.hooks[i], s) }.randomOrNull(r)?.let { s -> Hang(ls[i], s) } }; if (h.won(plan)) won++ }; assertTrue("level $level: ${won / n.toDouble()}", won / n.toDouble() < most) } }
    @Test fun panelsAreMeasuredFromTheHook() { for (hook in 1..18) for (i in 1..18) { fun edge(k: Int): P { return P.polar(1.0, 90.0 - 20 * k) }; val at = edge(hook); if (i == hook || i == Hall.wrap(hook + 1)) continue; close(angle(edge(i - 1), at, edge(i)), 10.0); close(angle(edge(i - 1), P.O, edge(i)), 20.0) } }

    @Test fun rocksAndStars() { repeat(1500) { val t = Rocks.make(r); val g = Ring(t.ring.toDouble()); assertEquals(2, t.reads.size); for (e in t.reads) { val w = t.where(e.toDouble()); assertEquals(w, if (e < t.ring) Rocks.OUT else if (e > t.ring) Rocks.IN else Rocks.ON); val on = Ring(e.toDouble()).tip(90.0); val far = (on - g.o).len - g.r; assertTrue("$e $w", when (w) { Rocks.IN -> far < 0; Rocks.OUT -> far > 0; else -> abs(far) < 1e-9 }) }; assertTrue(g.r * 2 < 260)
        val s = Star.make(r); assertEquals(180, s.tips.sum()); val ps = s.at.map { P.polar(1.0, it) }; for (i in 0..4) close(angle(ps[(i + 2) % 5], ps[i], ps[(i + 3) % 5]), s.tips[i].toDouble(), 1e-6, "$i in ${s.tips}"); assertEquals("${s.tips[4]}", s.answer) } }
    @Test fun wordsAreTinted() { val t = tinted("The h'middle' of r'∠AOB' and P's s'whole rim' or 'plain'."); assertEquals("The middle of ∠AOB and P's whole rim or plain.", t.text); assertEquals(4, t.spanStyles.size); assertEquals("P's arms end at A's corner", tinted("P's arms end at A's corner").text); assertEquals("x r y", tinted("x r y").text); assertNotNull(tinted("r'P's corner' fits").spanStyles.single()) ; assertEquals("P's corner fits", tinted("r'P's corner' fits").text); assertEquals("30", typed("3", "0")); assertEquals("5", typed("0", "5")); assertEquals("", typed("5", "del")); assertEquals("123", typed("123", "4")) }
    /** No word of this topic shows its own markers. */
    @Test fun noMarkerIsLeft() { repeat(3000) { val q = Make.of(r, Make.ALL[it % 7], World(), r.nextDouble()); val all = (1..4).map(q::ask) + q.hints + q.why + q.sum + q.bugAnswers.values.map(q::means) + q.means("7") + q.means(Q.CANT); for (s in all) { val x = tinted(s).text; assertFalse("left over in: $x", Regex("(^|\\s)[hrs]?'").containsMatchIn(x)); assertFalse(x, "°°" in x) } } }
}
