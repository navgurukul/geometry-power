package org.navgurukul.geometry.g15

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.learn.Look
import kotlin.math.abs
import kotlin.random.Random

class LogicTest {
    private val r = Random(5)
    private fun p(m: Double = 6.0) = P(r.nextDouble(-m, m), r.nextDouble(-m, m))
    private fun P.ok(o: P) = near(o, 1e-5)

    @Test fun twinsAreTrue() { repeat(4000) { val g = Glass(p(), P.polar(1.0, r.nextDouble(360.0))); val a = p(); val t = g.twin(a); assertTrue(Move.flip(g.at, g.to).apply(a).ok(t)); assertTrue(g.twin(t).ok(a)); assertTrue(g.foot(a).ok(mid(a, t))); assertEquals(g.off(a), -g.off(t), 1e-5)
        repeat(3) { val x = g.on(r.nextDouble(-9.0, 9.0)); assertEquals(x far a, x far t, 1e-5) }; assertEquals(abs((t - a) dot g.run), 0.0, 1e-4); if (a far t > 0.1) assertTrue(Glass.between(a, t).same(g, 1e-3)) } }
    /** A thing drawn with a [Pose] is flipped as each of its points is. */
    @Test fun posesFlipTruly() { repeat(500) { val g = Glass(p(), P.polar(1.0, r.nextDouble(360.0))); val o = Pose(p(), r.nextDouble(360.0), r.nextBoolean()); val l = p(2.0); fun put(o: Pose): P { return o.at + Move.spin(P.O, o.deg).apply(if (o.over) P(l.x, -l.y) else l) }
        assertTrue(g.twin(put(o)).ok(put(o.twin(g)))) } }
    @Test fun names() { for ((g, n) in listOf(Glass.up(3) to "x = 3", Glass.across(-2) to "y = −2", Glass.rising(1) to "y = x + 1", Glass.falling(-3) to "y = −x − 3", Glass(P(0, 1), P(1, 2)) to "y = 2x + 1", Glass(P.O, P(2, -1)) to "y = −x/2", Glass(P(1, 2), P(-1, -2)) to "y = 2x")) assertEquals(n, g.name()) }

    /** The examples of the design, one by one. */
    @Test fun wrongRulesDoWhatTheySay() { val m = Glass(P.O, P(1, 2)); val a = P(4, 3); assertEquals(P(0, 5), m.twin(a)); assertEquals(listOf(P(-1, 3)), Wrong.pages(m, a)); assertEquals(P(2, 4), Wrong.onGlass(m, a))
        val s = listOf(P(4, 1), P(4, -1)); val d = Glass.rising(0); assertEquals(listOf(P(0, 5), P(0, 3)), Wrong.slid(d, s)); assertEquals(listOf(P(1, 4), P(-1, 4)), d.twins(s)); assertEquals(2, Wrong.pages(d, P(4, 1)).size)
        val c = listOf(P(-1, 2), P(3, 1)); assertEquals(listOf(P(-1, 2), P(-3, 1)), Wrong.oneSide(Glass.up(0), c)); assertEquals(P(1, 2), Glass.up(0).twin(c[0])); assertNull(Wrong.oneSide(Glass.up(0), s))
        val n = Address(Address.Way.ACROSS, 0, P(3, 2), false); assertEquals("(3, −2)", n.answer); assertEquals("(−3, 2)", n.bugAnswers[Bug.NUMBER]); val h = Address(Address.Way.UP, 3, P(5, 2), false); assertEquals("(1, 2)", h.answer); assertEquals("(−5, 2)", h.bugAnswers[Bug.HOME])
        val k = HowMuch(HowMuch.What.BACK, 6, 20, 40); assertEquals("12", k.answer); assertEquals("24", k.bugAnswers[Bug.BACK]) }
    /** The rules for addresses that the app teaches. */
    @Test fun addressRules() { for (k in -4..4) for (a in -5..5) for (b in -5..5) { val p = P(a, b); assertEquals(P(2 * k - a, b), Glass.up(k).twin(p)); assertEquals(P(a, 2 * k - b), Glass.across(k).twin(p)); assertEquals(P(b - k, a + k), Glass.rising(k).twin(p)); assertEquals(P(k - b, k - a), Glass.falling(k).twin(p)) } }

    @Test fun lightKeepsItsRules() { val f = DarkRoom.FIRST; assertTrue(f.fair); assertEquals(4.0, f.spot, 1e-9); assertEquals(5.0, f.middle, 1e-9); assertEquals(DarkRoom.Lit.SHOE, f.shine(5.0).second); assertEquals(DarkRoom.Lit.KEYS, f.shine(4.0).second); assertEquals("11.2", num(f.steps)); assertTrue("${DarkRoom.ALL.size} rooms", DarkRoom.ALL.size > 15)
        for (d in DarkRoom.ALL) { val (ps, lit) = d.shine(d.spot); assertEquals(DarkRoom.Lit.KEYS, lit); assertEquals(d.steps, (ps[0] far ps[1]) + (ps[1] far d.keys), 1e-9); assertEquals(d.torch far d.twin, d.steps, 1e-9)
            // The way in and the way out lean the same against the mirror.
            repeat(12) { val m = r.nextDouble(0.3, d.l); val (q, _) = d.shine(m); val i = (q[1] - q[0]).unit; val o = (q[2] - q[1]).unit; assertEquals(i.x, o.x, 1e-9); assertEquals(i.y, -o.y, 1e-9); assertTrue(q[2].x in d.left - 1e-6..d.right + 1e-6 && q[2].y <= d.roof + 1e-6) }
            assertTrue("halfway never lights the keys", d.shine(d.middle).second != DarkRoom.Lit.KEYS) } }
    @Test fun nooks() { val n = Nook(P(6, 4), P(4, 1)); assertEquals(P(0, 1), n.first); assertEquals(P(2, 0), n.then); assertTrue(n.fair); assertEquals(P(-4, -1), n.twice); assertTrue(Nook.ALL.size.toString(), Nook.ALL.size >= 8)
        for (x in Nook.ALL) { val s = x.shine(x.first.y); assertEquals(4, s.size); assertTrue(s[1].ok(x.first) && s[2].ok(x.then) && s[3].ok(x.lamp)); assertEquals(x.torch far x.twice, s.zipWithNext().sumOf { (a, b) -> a far b }, 1e-6)
            // The level mirror first can never work: the straight line to the other twin's twin meets the upright mirror first.
            assertTrue(x.torch.x - x.torch.y * (x.torch.x + x.lamp.x) / (x.torch.y + x.lamp.y) < 0) } }
    @Test fun walksAndGlass() { val w = Walk(5.0, 1.0, 6.0); assertEquals(5.0, w.best, 1e-9); assertEquals("8.49", two(w.least)); assertEquals("8.99", two(w.total(w.middle))); for (i in 0..600) assertTrue(w.total(i / 100.0) >= w.least - 1e-9)
        val c = Walk(800.0, 200.0, 1000.0); assertEquals(800.0, c.best, 1e-9); assertEquals("1414", num(Math.round(c.least).toDouble())); assertEquals(68.0, c.total(500.0) - c.least, 1.0)
        val s = Stand(160.0, 150.0); assertEquals(80.0, s.need, 1e-9); assertEquals(75.0, s.low, 1e-9); assertEquals(155.0, s.high, 1e-9); assertEquals(0.0 to 160.0, s.sees(75.0, 155.0)); val (a, b) = s.sees(100.0, 106.0); assertEquals(12.0, b - a, 1e-9)
        // The same worked out with rays: from the eye, past each edge of the glass, to where the twin stands. The rule must say the same from every distance.
        repeat(300) { val who = Stand(r.nextDouble(100.0, 200.0), 0.0).let { Stand(it.tall, it.tall - 10) }; val lo = r.nextDouble(0.0, who.tall - 10); val hi = r.nextDouble(lo + 5, who.tall + 5); val (from, to) = who.sees(lo, hi)
            for (d in listOf(20.0, 40.0, 90.0, 300.0)) { val wall = Glass.up(0); val eye = P(-d, who.eye); val body = Glass(wall.twin(P(-d, 0)), P(0, 1)); fun past(y: Double): Double { return meet(eye, P(0.0, y), body.at, body.to)!!.y.coerceIn(0.0, who.tall) }; assertEquals(from, past(lo), 1e-6); assertEquals(to, past(hi), 1e-6) }
            // A light from the twin's shoe through the lower edge is, folded back, a light that bounces as a mirror demands.
            val down = P(0.0, who.low); val out = (down - P(-60.0, 0.0)).unit; val back = (P(-60.0, who.eye) - down).unit; assertEquals(out.x, -back.x, 1e-9); assertEquals(out.y, back.y, 1e-9) } }
    /** Any order that respects what leans on what is a good proof, and no other. */
    @Test fun reasonsMayComeInAnyGoodOrder() { assertEquals(REASONS.size, Chain.size); fun orders(l: List<Int>): List<List<Int>> { return if (l.isEmpty()) listOf(l) else l.flatMap { x -> orders(l - x).map { listOf(x) + it } } }
        val good = orders(REASONS.indices.toList()).filter { o -> o.indices.all { Chain.may(o[it], o.take(it)) } }.toSet(); assertEquals(setOf(listOf(0, 1, 2, 3), listOf(0, 2, 1, 3), listOf(2, 0, 1, 3)), good); assertFalse(Chain.may(-1, emptyList())); assertFalse(Chain.may(0, listOf(0)))
        // The ones that lean on something say so with their first word: that is the hint given.
        for (i in REASONS.indices) assertEquals(!Chain.may(i, emptyList()), REASONS[i].startsWith("So ")) }
    /** Square to the mirror a stick and its twin lie on one line, but point opposite ways. */
    @Test fun sameWayMeansSameWay() { val k = TwinTruth.Kind.SAME_WAY; val g = Glass.up(0); assertTrue(k.holds(Stick(P(2, 3), P(2, -2), g))); assertFalse(k.holds(Stick(P(1, 1), P(4, 1), g))); assertFalse(k.holds(Stick(P(1, 1), P(3, 2), g))) }
    @Test fun wordsAfterAnAnswerAreTrue() { val g = Glass.up(0); val a = P(3, 0); fun say(p: P): String { return tellTwin(read(p, g.twin(a), emptyMap(), 0.4), g, a, p) }; assertEquals("3 in front, but yours is 4.5 behind. It must be just 'as far'.", say(P(-4.5, 0.2))); assertTrue(say(P(-3.1, 1.0)), say(P(-3.1, 1.0)).contains("81°"))
        repeat(3000) { val h = Glass(p(), P.polar(1.0, r.nextDouble(180.0))); val q = p(); val put = p(); if (abs(h.off(q)) < 0.7) return@repeat; val s = tellTwin(read(put, h.twin(q), emptyMap(), 0.4), h, q, put); assertFalse(s, s.contains("90°")); Regex("""^([\d.]+) in front, but yours is ([\d.]+) behind""").find(s)?.let { assertTrue(s, it.groupValues[1] != it.groupValues[2]) } }
        val low = HowMuch(HowMuch.What.LOW, 140); assertEquals("70", low.answer); assertTrue(low.right("070")); assertFalse(low.right("")); assertFalse(low.right("71")); assertTrue(tellHowMuch(low, "80").contains("down to 20 cm")); assertTrue(tellHowMuch(low, "145").contains("nothing")); assertTrue(tellHowMuch(low, "900").contains("nothing")); assertEquals(150.0 to 150.0, Stand(150.0, 140.0).sees(145.0, 160.0))
        repeat(200) { val b = Make.howMuch(r, HowMuch.What.BACK); assertTrue("she is 160 cm tall", b.bugAnswers.getValue(Bug.BACK).toDouble() <= 160); assertTrue(b.c <= FAR && b.b >= 40) }
        val v = Address(Address.Way.RISING, 2, P(3, 1), false); assertEquals(setOf(P(-5, 1), P(3, 9)), Wrong.pages(v.g, v.p).toSet()); for (p in listOf(P(-5, 1), P(3, 9))) { val s = v.read(p, 0.1); assertEquals(Bug.PAGE, s.bug); assertEquals("(−5, 1)", s.text) }
        assertTrue("${DarkRoom.LONG.size}", DarkRoom.LONG.size >= 4); assertTrue(DarkRoom.FIRST.let { f -> DarkRoom.LONG.any { it.p == f.p && it.q == f.q && it.l == f.l } }) }
    @Test fun clocks() { assertEquals("8:20", clock(clockTwin(3 * 60 + 40))); assertEquals(setOf("12:00", "6:00"), (0 until 720).filter { clockTwin(it) == it }.map { clock(it) }.toSet())
        // The hands themselves, flipped over the upright line through the middle.
        for (t in 0 until 720 step 7) { val g = Glass.up(0); val o = clockTwin(t); fun hand(d: Double): P { return P.polar(1.0, 90 - d) }
            assertTrue(g.twin(hand(t * 0.5)).ok(hand(o * 0.5))); assertTrue(g.twin(hand(t % 60 * 6.0)).ok(hand(o % 60 * 6.0))) } }

    @Test fun harbours() { for (run in listOf(P(1, 1), P(1, -1), P(1, 2), P(2, 1), P(-1, 2))) for (legs in 2..3) repeat(20) { val h = Harbour.make(run, legs, r); assertTrue(h.mine.size == legs + 1); assertTrue(h.mine.all { isWhole(it) }); assertTrue(h.mine.all { h.glass.off(it) * h.glass.off(h.mine[0]) > 1 })
        // The arrows alone get the twin home, tile by tile, and never through a rock.
        var at = h.start; for ((a, b) in h.mine.zipWithNext()) { val d = (b - a).unit; repeat((a far b).toInt()) { val to = neat(at + d); assertTrue(h.free(h.glass.twin(to))); at = h.go(at, to); assertTrue("$at $to", at.near(to, 1e-3)); at = to } }; assertTrue(h.home(h.glass.twin(at)))
        // Wild pulls never leave the channel, and never jump to another part of it: along the channel the twin gets no further than the pull was long, but for a little sliding.
        fun way(p: P): Double { var gone = 0.0; var best = 1e9; var at0 = 0.0; for ((a, b) in h.channel.zipWithNext()) { val u = (b - a).unit; val t = ((p - a) dot u).coerceIn(0.0, a far b); val off = p far (a + u * t); if (off < best) { best = off; at0 = gone + t }; gone += a far b }; return at0 }
        at = h.start; repeat(40) { val to = P(r.nextDouble(-5.0, 5.0), r.nextDouble(-6.0, 6.0)); val was = at; at = h.go(at, to); assertTrue(h.off(h.glass.twin(at)) < Harbour.ROOM + 0.01); assertTrue("$was $at $to", abs(way(h.glass.twin(at)) - way(h.glass.twin(was))) <= 1.5 * (was far to) + 1) } } }

    @Test fun theKnownHall() { val h = Hall.KNOWN; assertEquals(4, h.couples.size); assertEquals(listOf(8), Hall.alone(h.people, h.glass)); val all = Hall.glasses(h.people); assertTrue(all[0].first.same(h.glass) && all[0].second == 4 && all[1].second < 4)
        val level = Glass(P(0, 0.5), P(1, 0)); assertEquals(2, Hall.couples(h.people, level).size); assertEquals("(0.6, 5.2)", place(h.glass.twin(P(3, 4)))); assertEquals("y = 2x + 1", h.glass.name()) }
    @Test fun hallsAreFair() { for (level in 1..6) { var guess = 0.0; var flat = 0; val n = 250; repeat(n) { val h = Hall.make(level, r); assertEquals(level, h.level); assertEquals(Hall.couplesAt(level), h.couples.size); val lone = Hall.alone(h.people, h.glass).toSet(); assertEquals(h.ghosts, lone); assertTrue(h.ghosts.size == 1 || level == 6)
            val all = Hall.glasses(h.people); assertTrue(all[0].first.same(h.glass)); assertTrue(all.size == 1 || all[1].second < all[0].second); assertNotNull(Hall.hooks(h.glass)); val (a, b) = Hall.hooks(h.glass)!!; assertTrue(a far b > 3.8)
            assertTrue(h.people.indices.all { i -> (0 until i).all { h.people[i] far h.people[it] >= 2 - 1e-9 } }); assertTrue(h.people.all { abs(it.x) <= 5 && abs(it.y) <= 5 && isWhole(it) && abs(h.glass.off(it)) > 0.6 }); if (h.ghosts.isNotEmpty()) assertTrue(h.ghosts.all { h.glass.off(h.people[it]) * h.real > 0 })
            val k = h.people.size; guess += h.couples.size / (k * (k - 1) / 2.0); if (all.any { (g, _) -> !g.slant && g.same(h.glass) }) flat++ }
        println("hall level $level: two at random give the glass in ${"%.0f".format(100 * guess / n)}%, level or upright glass $flat of $n"); if (level > 1) assertTrue(guess / n < 0.2); if (level > 1) assertEquals(0, flat) } }

    @Test fun problemsRevealWhatTheySay() { val w = HashMap<String, Int>(); var seen = 0; repeat(6000) { i -> val q = Make.near(r, i / 5999.0); assertTrue(q.difficulty in 0.0..1.0); assertTrue(q.answer.isNotBlank()); assertFalse(q.answer in q.bugAnswers.values); assertTrue(Bug.ALL.containsAll(q.bugAnswers.keys)); q.bugAnswers.keys.forEach { w.merge(it, 1, Int::plus) }; if (q.bugAnswers.isNotEmpty()) seen++
        when (q) { is FindTwin -> { assertTrue(q.truth.ok(Move.flip(q.g.at, q.g.to).apply(q.p))); if (q.g.slant) assertTrue((q.pages + q.others.getValue(Bug.GLASS)).all { it far q.truth > 1.2 }) }
            is HangMirror -> { assertTrue(q.truth.twin(q.p).ok(q.q)); assertNotNull(Hall.hooks(q.truth)); if (q.truth.slant) assertFalse(q.page.same(q.truth)) }
            is FlipStick -> { assertTrue(q.truth.zip(q.ps).all { (t, p) -> q.g.twin(p).ok(t) }); assertEquals(q.across, q.stay != null) }
            is Address -> { assertTrue(isWhole(q.truth)); assertTrue(q.g.twin(q.truth).ok(q.p)) }
            is Bounce -> assertEquals(q.room.spot, Exact.parse(q.answer)!!.toDouble(), 1e-9)
            is HowMuch -> assertTrue(q.answer, Exact.parse(q.answer)!!.toDouble() > 0); is TwinTruth -> {} } }
        println("$seen of 6000 can show a wrong idea: $w"); assertEquals(Bug.ALL.toSet(), w.keys); assertTrue(seen > 3000) }
    @Test fun posedQuestionsStayTrue() { repeat(600) { val look = Look(tilt = r.nextDouble(), noBase = r.nextDouble()); val q = Make.findTwin(r, Make.WAYS.random(r), false).posed(look, r); assertTrue(q.g.twin(q.p).ok(q.truth)); val off = q.g.lean.mod(90.0); assertTrue("$off", off in 16.9..73.1); assertTrue(q.pages.all { it far q.truth > 0.7 })
        val h = Make.hangMirror(r, Make.WAYS.random(r), false).posed(look, r); assertTrue(h.truth.twin(h.p).ok(h.q)) } }
    @Test fun repairsHaveTheirQuestion() { for (b in Bug.ALL) for (d in 1..4) repeat(60) { val q = Make.showing(r, b, d); assertTrue("$b: ${q.family} ${q.bugAnswers}", q.shows(b)) } }
    @Test fun claims() { val want = mapOf(TwinTruth.Kind.SAME_WAY to "sometimes", TwinTruth.Kind.SAME_LONG to "always", TwinTruth.Kind.SQUARE to "always", TwinTruth.Kind.LEVEL to "sometimes", TwinTruth.Kind.NEARER to "never", TwinTruth.Kind.ONE_SIDE to "sometimes", TwinTruth.Kind.ON_IT to "sometimes"); for (k in TwinTruth.Kind.entries) assertEquals(k.name, want[k], k.truth) }
    /** A place put by hand is read as a wrong rule only when that rule really gives it. */
    @Test fun readingIsHonest() { val q = FindTwin(Glass(P.O, P(1, 2)), P(4, 3), true); assertEquals(Bug.PAGE, read(P(-0.8, 3.1), q.truth, q.others, 0.6).bug); assertTrue(read(P(0.4, 4.8), q.truth, q.others, 0.6).right); assertNull(read(P(3, 0), q.truth, q.others, 0.6).bug); assertEquals("(3, 0)", read(P(3, 0), q.truth, q.others, 0.6).text)
        repeat(2000) { val z = Make.findTwin(r, Make.WAYS.random(r), true); val put = p(); val s = read(put, z.truth, z.others, 0.7); if (s.bug != null) assertEquals(z.bugAnswers[s.bug], s.text); assertEquals(s.right, put far z.truth <= 0.7); assertEquals(s.right, s.text == z.answer) } }
}
