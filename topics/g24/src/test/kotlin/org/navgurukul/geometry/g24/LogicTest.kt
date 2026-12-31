package org.navgurukul.geometry.g24

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.World
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

class LogicTest {
    private val rng = Random(24)
    private fun each(n: Int = 1500, use: (Quest) -> Unit) { for (f in Make.FAMILIES) repeat(n) { val q = Make.one(f, rng, World()); assertEquals(f, q.family); use(q) } }

    @Test fun numbersAreWrittenPlainly() { assertEquals("12", dec(12.0, 2)); assertEquals("8.7", len(8.66)); assertEquals("0.57", len(0.5736)); assertEquals("0.5", share(0.5)); assertEquals("−2.4", dec(-2.4, 1)); assertEquals("0", dec(-0.001, 1)); assertEquals("10.3", len(10.26)) }

    @Test fun everyProblemIsSoundAndItsWrongAnswersAreWrong() = each { q ->
        assertTrue("$q ${q.difficulty}", q.difficulty in 0.05..1.0); assertTrue(q.deep in 1..4); assertTrue(q.ask.length < 150); assertEquals(3, q.hints.size)
        for ((b, a) in q.bugAnswers) { assertTrue(b in Bug.ALL); assertNotEquals("$q", q.answer, a); if (q is Count) assertFalse("$q: $b gives $a, which would be marked right", q.right(a.toDouble())) }
        assertFalse("a hint gives the answer away: $q ${q.hints}", q is Count && q.answer.length > 2 && q.hints.any { Regex("(^|[^0-9.])${Regex.escape(q.answer)}($|[^0-9.])").containsMatchIn(it) })
        if (q is Count) { assertTrue("$q", q.right(q.truth)); assertEquals(q.answer, q.heard(q.truth)); assertTrue("the answer as written must be right: $q", q.right(q.answer.toDouble())); assertTrue(q.truth.isFinite() && q.truth > 0)
            for ((b, a) in q.bugAnswers) assertEquals("$q $b", a, q.heard(a.toDouble())); val far = q.truth * 7.3 + 100; assertNotEquals(q.answer, q.heard(far)); assertTrue(q.means(far).isNotBlank()) } }

    @Test fun truthsAreWorkedOutAgainAnotherWay() = each { q -> when (q) {
        is SameLean -> { val up = q.p2 * (q.t.toDouble() / q.p); assertEquals(if (q.share) up / q.p2 else up, q.truth, 1e-9) }
        is FindSide -> { val t = rightAngled(q.hyp, q.a.toDouble()); val have = when (q.job.have) { Role.ADJ -> t[0] far t[1]; Role.OPP -> t[1] far t[2]; Role.HYP -> t[0] far t[2] }; val want = when (q.job.want) { Role.ADJ -> t[0] far t[1]; Role.OPP -> t[1] far t[2]; Role.HYP -> t[0] far t[2] }; assertEquals(q.s.toDouble(), have, 1e-6); assertEquals(want, q.truth, 1e-6); assertTrue(q.a !in 41..49) }
        is FindCorner -> { val t = rightAngled(q.hyp, q.truth); val len = mapOf(Role.ADJ to (t[0] far t[1]), Role.OPP to (t[1] far t[2]), Role.HYP to (t[0] far t[2])); assertEquals(q.top.toDouble(), len.getValue(q.trig.top), 1e-6); assertEquals(q.low.toDouble(), len.getValue(q.trig.low), 1e-6) }
        is LiftMore -> { assertTrue(q.truth < 2 * q.before); assertTrue(q.truth <= q.p + 1e-9) }
        is Steeper -> { val x = q.one.up * q.two.along; val y = q.two.up * q.one.along; assertEquals(if (x == y) "same" else if (x > y) "A" else "B", q.answer) }
        is TallThing -> { val high = if (q.askD) q.high else q.truth; val d = if (q.askD) q.truth else q.d.toDouble(); assertEquals(q.a.toDouble(), sight(d, high, q.e), 1e-6) }
        is NameIt -> { val named = Trig.entries.filter { NameIt.pair(it.top, it.low) == q.answer || it.short == q.answer }; assertEquals(listOf(q.trig), named); assertEquals(3, q.letters.values.toSet().size) } } }

    /** The sum a learner would make from the two-place numbers on the keys must count as right. */
    @Test fun roundedNumbersStillGiveARightAnswer() = each { q -> when (q) {
        is FindSide -> { val r = two(q.job.trig.of(q.a.toDouble())); assertTrue("$q", q.right(if (q.job.divides) q.s / r else q.s * r)) }
        is LiftMore -> assertTrue("$q", q.right(q.p * two(sinD(2.0 * q.a))))
        is TallThing -> { val r = two(tanD(q.a.toDouble())); assertTrue("$q", q.right(if (q.askD) (q.high - q.e) / r else q.d * r + q.e)) }
        is FindCorner -> { val r = two(q.top.toDouble() / q.low); val best = (1..89).minBy { abs(two(q.trig.of(it.toDouble())) - r) }; assertTrue("$q $best", q.right(best.toDouble())) }
        else -> {} } }

    @Test fun wrongRulesDoWhatTheirNamesSay() { val q = SameLean(5, 3, 3.0, false, true); assertEquals("9", q.answer); assertEquals("13", q.bugAnswers[Bug.ADD]); assertEquals("1.8", SameLean(5, 3, 3.0, true, true).bugAnswers[Bug.BIGGER]); assertEquals("0.6", SameLean(5, 3, 3.0, true, true).answer)
        val c = FindCorner(Trig.SIN, 5, 10, Story.POLE); assertEquals("30", c.answer); assertEquals("45", c.bugAnswers[Bug.HALF]); assertEquals("60", c.bugAnswers[Bug.SWAP]); assertEquals("30", c.heard(31.0)); assertEquals("45", c.heard(46.0)); assertEquals("38", c.heard(38.0))
        val d = FindSide(Job(Role.HYP, Role.OPP), 30, 6, Story.POLE); assertEquals("12", d.answer); assertEquals("3", d.bugAnswers[Bug.TIMES]); assertEquals("6.9", d.bugAnswers[Bug.SWAP]); assertEquals("8.7", FindSide(Job(Role.OPP, Role.HYP), 30, 10, Story.POLE).bugAnswers[Bug.SWAP])
        val p = TallThing(12, 45, 1.5, "palm", false, true); assertEquals("13.5", p.answer); assertEquals("12", p.bugAnswers[Bug.EYE]); assertEquals("8.7", LiftMore(10, 30, true).answer); assertEquals("10", LiftMore(10, 30, true).bugAnswers[Bug.HALF]); assertEquals("B", Steeper(Slope("A", 2, 10), Slope("B", 1, 2), "m", true).answer); assertEquals("A", Steeper(Slope("A", 2, 10), Slope("B", 1, 2), "m", true).bugAnswers[Bug.HIGHER]) }

    @Test fun everyWrongIdeaHasQuestionsThatShowIt() { for ((b, f) in SHOWS) { val n = (1..400).count { val q = Make.one(f, rng, World()); b in q.bugAnswers && q.seen }; assertTrue("$b shows in $n of 400 of $f", n > 25) }; assertEquals(Bug.ALL.toSet(), SHOWS.keys) }
    @Test fun askedForDifficultyIsMet() { for (i in 0..20) { val want = i / 20.0; val got = (1..60).map { Make.near(rng, want, World()).difficulty }; if (want in 0.15..0.85) assertTrue("$want ${got.average()}", abs(got.average() - want) < 0.12) } }
    @Test fun sparesAreSound() { for ((f, q) in Make.SPARE) { assertEquals(f, q.family); if (q is Count) assertTrue(q.right(q.truth)) } }

    @Test fun sumsAreReadTheSchoolWay() { assertEquals(12.0, Sum.value("6÷sin30")!!, 1e-9); assertEquals(13.5, Sum.value("12×tan45+1.5")!!, 1e-9); assertEquals(6 * sinD(30.0), Sum.value("6sin30")!!, 1e-9); assertEquals(14.0, Sum.value("2+3×4")!!, 1e-9); assertEquals(1.0, Sum.value("12÷4÷3")!!, 1e-9); assertEquals(0.5, Sum.value("2.5−2.5×0.8")!!, 1e-9); assertNull(Sum.value("6÷")); assertNull(Sum.value("")); assertNull(Sum.value("6÷0")); assertNull(Sum.value("5×tan90")); assertNull(Sum.value("×3")); assertEquals("6 ÷ sin 30°", Sum.show("6÷sin30"))
        assertEquals("6÷", Sum.add("6×", "÷")); assertEquals("", Sum.add("", "×")); assertEquals("0.", Sum.add("", ".")); assertEquals("6×", Sum.add("6×sin30", "del")); assertEquals("5", Sum.add("0", "5")); assertEquals("1.5", Sum.add("1.5", ".")); assertEquals("6sin30", Sum.add("6", "sin30")); assertEquals("sin30", Sum.add("sin30", "4"))
        val keys = listOf("1", "2", "0", "5", ".", "×", "÷", "+", "−", "sin30", "cos30", "tan60", "del"); repeat(20000) { var s = ""; repeat(rng.nextInt(1, 14)) { s = Sum.add(s, keys.random(rng)); val v = Sum.value(s); assertTrue(v == null || v.isFinite()); assertEquals(s, Sum.pieces(s).joinToString("")) } } }

    @Test fun nineLiftsMakeTheWholePole() { assertEquals(10.0, Lifts.GAIN.sum(), 1e-9); assertEquals(listOf(1.7, 1.7, 1.6, 1.4, 1.3, 1.0, 0.7, 0.4, 0.2), Lifts.GAIN.toList()); assertEquals(5.0, Lifts.HIGH[3], 1e-9); assertTrue((1..8).all { Lifts.GAIN[it] <= Lifts.GAIN[it - 1] })
        assertEquals(24, Lifts.OLD.size); assertEquals(Lifts.LINE, Lifts.OLD.sum()); assertEquals(1719, Lifts.OLD.take(8).sum()); assertEquals(8, Lifts.HALFWAY); assertEquals(Lifts.LINE, 2 * Lifts.OLD.take(8).sum()); assertEquals(30.0, 8 * 3.75, 1e-9); var sum = 0; for ((i, g) in Lifts.OLD.withIndex()) { sum += g; assertEquals("lift ${i + 1}", Lifts.LINE * sinD((i + 1) * 3.75), sum.toDouble(), 2.0) }; assertTrue((1 until 24).none { Lifts.OLD.take(it).sum() == 1719 && it != 8 }) }

    @Test fun boardsHaveOneWayAndGuessingRarelyFindsIt() { for (level in 1..5) { val spare = Water.SPARE.getValue(level); repeat(if (level == 4) 60 else 200) { n -> val b = if (n == 0) spare else Water.board(level, rng); assertEquals(level, b.level); if (level < 5) assertTrue("$b", abs(b.along - b.down) >= 1.5)
        if (level == 5) { val a = Water.run(listOf(b.pipes[0], b.length), listOf(b.laid.toDouble(), b.plan[0].toDouble())); assertTrue("$b", Water.lands(a, b)); val swapped = Water.run(listOf(b.pipes[0], b.length), listOf(b.laid.toDouble(), 90.0 - b.plan[0])); if (abs(b.plan[0] - 45) > 4) assertFalse("$b", Water.lands(swapped, b)) }
        else { val ways = Water.plans(b).filter { (l, a) -> Water.works(l, a.map { it.toDouble() }, b) }; assertEquals("$b", 1, ways.size); assertEquals(b.plan, ways[0].second); assertTrue(b.plan.all { it in b.cards }); assertEquals(b.cards.size, b.cards.toSet().size)
            if (level == 1) assertEquals(listOf(b.length), ways[0].first); if (level >= 3) assertTrue(b.rock != null); if (level == 3) assertTrue(Water.hits(Water.run(b.pipes, b.plan.reversed().map { it.toDouble() }), b.rock) != null) } } } }
    @Test fun theBoardInTheBriefWorksOut() { val b = Water.SPARE.getValue(4); assertEquals(120, Water.plans(b).size); val end = Water.run(b.pipes, b.partners.map { it.toDouble() }).last(); assertEquals(4.0, end.x - b.along, 0.3); assertEquals(-4.0, end.y - b.down, 0.3); assertTrue(Water.hits(Water.run(b.pipes, listOf(50.0, 40.0, 80.0)), b.rock) != null) }
    @Test fun aRockIsHitOnlyWhereThePipeIsLowerThanItsTop() { val r = Rock(3.0, 6.0, 6.0); repeat(20000) { val run = Water.run(listOf(10, 10), listOf(rng.nextInt(5, 86).toDouble(), rng.nextInt(5, 86).toDouble())); val hit = Water.hits(run, r); val slow = (0..2000).any { i -> val t = i / 1000.0; val a = if (t < 1) run[0] + (run[1] - run[0]) * t else run[1] + (run[2] - run[1]) * (t - 1); a.x > r.from + 1e-6 && a.x < r.to - 1e-6 && a.y > r.top + 0.02 }; if (slow) assertTrue("$run", hit != null); if (hit != null) { assertTrue(hit.x in r.from - 1e-6..r.to + 1e-6); assertTrue(hit.y >= r.top - 1e-6) } } }

    @Test fun missesAreTold() { assertTrue(told(P(0.0, 2.0)).contains("too low")); assertTrue(told(P(4.0, -4.0)).let { "too high" in it && "too far" in it }); assertTrue("short" in told(P(-3.0, 0.0))); assertTrue("beside" in told(P(0.29, 0.29))); repeat(5000) { val m = P(rng.nextDouble(-4.0, 4.0), rng.nextDouble(-4.0, 4.0)); assertFalse(told(m), "ends ." in told(m)) }; assertEquals("5 + 9.4 m down, and 8.7 + 3.4 m along", made(listOf(10.0, 10.0), listOf(30.0, 70.0))) }
    @Test fun theFoldIsExact() { assertEquals("1", "${Half.short}"); assertEquals("√3", "${Half.fold}"); assertEquals(Half.sin60, Half.cos30); assertEquals(sinD(30.0), Half.sin30.toDouble(), 1e-12); assertEquals(cosD(30.0), Half.cos30.toDouble(), 1e-12); assertEquals(tanD(45.0), Half.tan45.toDouble(), 1e-12) }
    @Test fun proofsHaveOneAnswer() { for (s in Seat.ALL) { assertTrue(s.right(s.l - s.l * two(cosD(s.a.toDouble())))); assertFalse(s.right(s.swapped)); assertFalse(s.right(s.l * cosD(s.a.toDouble()))); assertFalse(s.right(s.l * sinD(s.a.toDouble()))); assertEquals(s.told.bugAnswers[Bug.SWAP], s.heard(s.swapped)); assertEquals(s.told.answer, s.heard(s.truth)) }; assertEquals("0.5", Seat(2.5, 37).told.answer)
        repeat(2000) { val t = Torn.one(rng); assertEquals(7, t.rows.toSet().size); assertTrue(t.a in t.rows && t.answer in t.rows); assertEquals(1, t.rows.count { abs(sinD(it.toDouble()) - cosD(t.a.toDouble())) < 0.004 }); assertEquals(7, t.rows.map { share(sinD(it.toDouble())) }.toSet().size) } }
    @Test fun saidOnScreenAndTrue() { assertEquals(7.1, 10 * sinD(45.0), 0.05); assertEquals(53.0, atanD(8.0 / 6), 0.2); assertEquals(1.33, two(tanD(53.0)), 0.01); assertEquals(10.0, 8 / sinD(53.0), 0.03); assertEquals(10.0, 6 / cosD(53.0), 0.04); assertEquals(5.7, tanD(80.0), 0.05); assertEquals(57.0, tanD(89.0), 0.4); assertEquals(63, atanD(2.0).roundToInt()); assertEquals(27, atanD(0.5).roundToInt()); assertEquals(13.9, 8 / cosD(55.0), 0.06); assertEquals(45.0, sight(12.0, 13.5), 1e-9); assertEquals(27, sight(24.0, 13.5).roundToInt()); assertEquals(63, sight(8.0, 17.5).roundToInt()); assertEquals(27, sight(20.0, 11.5).roundToInt()); assertEquals(4.8, atanD(45.0 / 540), 0.05); assertEquals(76.0, atanD(3.6 / 0.9), 0.05); assertEquals(1.96, tanD(63.0), 0.005); assertEquals(0.51, tanD(27.0), 0.005); assertEquals(6.67, perTen(atanD(2.0 / 3)), 0.01) }
    @Test fun aOrAn() { for (n in listOf(8.0, 8.5, 11.0, 11.9, 18.0, 80.0, 89.0)) assertEquals("$n", "an", an(n)); for (n in listOf(1.0, 7.9, 9.0, 10.0, 12.0, 17.9, 20.0, 28.0, 100.0, 118.0)) assertEquals("$n", "a", an(n)); each { q -> for (m in Regex("\\b([Aa]n?) (\\d+(?:\\.\\d+)?)").findAll(q.ask)) assertEquals(q.ask, an(m.groupValues[2].toDouble()), m.groupValues[1].lowercase()) } }
    private fun sentences(s: String) = Regex("[.?!](?=\\s|$)").findAll(s).count()
    /** Two short sentences at most, and each says something true of the number that was given. */
    @Test fun whatIsSaidIsShortAndTrue() = each(500) { q -> assertTrue("$q: ${q.ask}", sentences(q.ask) <= 2); for (h in q.hints) assertTrue(h, sentences(h) <= 1); assertTrue(q.why, sentences(q.why) <= 1)
        if (q is Count) for (k in listOf(0.1, 0.5, 0.9, 0.955, 1.05, 1.1, 1.6, 3.0)) { val x = q.truth * k; if (q.right(x)) continue; val m = q.means(x); assertTrue(m, sentences(m) <= 2); val ns = Regex("\\d+(?:\\.\\d+)?").findAll(m).map { it.value.toDouble() }.toList()
            when (q) { is TallThing -> if (!q.askD && "top" in m) { assertEquals(m, sight(q.d.toDouble(), x, q.e), ns[1], 0.5001); assertNotEquals(m, q.a.toDouble(), ns[1], 1e-9) }; is SameLean -> if ("each metre" in m) assertNotEquals(m, ns[0], ns.last(), 1e-9); is FindSide -> { val would = if (q.story == Story.BARE) ns[2] else ns[1]; assertEquals(m, q.s * k, would, 0.0501); assertNotEquals(m, q.s.toDouble(), would, 1e-9) }; is LiftMore -> if ("lean" in m) assertNotEquals(m, 2.0 * q.a, ns[1], 1e-9); else -> {} } }
        if (q is FindCorner) { assertEquals(q.why, q.truth, q.answer.toDouble(), 0.5001); for (x in 1..89) if (!q.right(x.toDouble())) { val (at, a, b) = Regex("\\d+(?:\\.\\d+)?").findAll(q.means(x.toDouble())).map { it.value.toDouble() }.toList(); assertEquals(x.toDouble(), at, 0.0); assertNotEquals(q.means(x.toDouble()), a, b, 1e-9) } }
        if (q is Steeper && !q.equal) assertNotEquals(q.why, share(q.one.rate), share(q.two.rate)) }
    @Test fun aSumCanGoOn() { assertEquals("14.3", Sum.kept("15.8−1.5")); assertEquals("0.333", Sum.kept("1÷3")); assertNull(Sum.kept("12")); assertNull(Sum.kept("")); assertNull(Sum.kept("3−5")); assertNull(Sum.kept("3−")); each(300) { q -> if (q is TallThing && q.askD) { val up = Sum.kept("${len(q.high)}−${dec(q.e, 1)}")!!; assertTrue("$q", q.right(Sum.value("$up÷tan${q.a}")!!)) } } }
    /** No straight pole is ever shorter than its thread, and no sine is ever above 1. */
    @Test fun neverAboveOne() { for (i in 0..9000) { val a = i / 100.0; assertTrue(sinD(a) <= 1.0); assertTrue(cosD(a) <= 1.0); assertEquals(1.0, sinD(a) * sinD(a) + cosD(a) * cosD(a), 1e-9); assertEquals(sinD(a), cosD(90 - a), 1e-9) } }
}
