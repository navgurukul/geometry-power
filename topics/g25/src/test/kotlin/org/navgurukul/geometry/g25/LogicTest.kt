package org.navgurukul.geometry.g25

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.World
import kotlin.math.PI
import kotlin.math.abs
import kotlin.random.Random

class LogicTest {
    private fun many(n: Int = 6000, each: (Q) -> Unit) { val r = Random(25); repeat(n) { i -> val w = World(mapOf(Life.entries.random(r) to 6.0)); each(Make.one(r, Make.ALL[i % Make.ALL.size], w, r.nextDouble())) } }

    // ------------------------------------------------ questions

    @Test fun noWrongRuleIsEverMarkedRight() = many { q -> for ((bug, a) in q.bugAnswers) { assertTrue(bug, bug in Bug.ALL); assertNotEquals("${q.say} $bug", q.answer, a)
        if (q.truth != null) { val v = read(a)!!; assertFalse("${q.say}: $bug gives $a, and that passes for ${q.answer}", q.right(v)); assertEquals("${q.say}: $bug", a, q.given(v)); assertTrue(q.bug(a) != null) } } }
    @Test fun goodWaysToWriteAnAnswerAllPass() = many { q -> val t = q.truth ?: return@many; assertTrue("${q.say} ${q.answer}", q.right(read(q.answer)!!)); assertEquals(q.answer, q.given(t))
        val c = when (val x = q.task) { is Task.Roll -> x.w * x.turns; is Task.Wider -> x.by.toDouble(); is Task.Share -> x.w.toDouble() * x.k / x.n; else -> return@many }
        for (p in listOf(3.14, 22 / 7.0, PI)) assertTrue("${q.say} with $p", q.right(c * p)); assertTrue(q.right(read("${nice(c, 6)}π")!!)) }
    @Test fun dividingByThreePointOneFourPassesToo() = many { q -> when (val x = q.task) { is Task.Back -> for (p in listOf(3.14, 22 / 7.0)) assertTrue(q.say, q.right(x.rim / p / x.turns / if (x.askSpoke) 2 else 1)); is Task.Rope -> for (p in listOf(3.14, 22 / 7.0)) assertTrue(q.say, q.right(100.0 * x.by / p / 2)); else -> {} } }
    @Test fun theAnswersAreTrue() = many { q -> when (val t = q.task) {
        is Task.Dots -> { assertEquals(t.dots.filter { abs(it.far - t.r) < 1e-9 }.joinToString(" ") { it.name }, q.answer); assertEquals(1, t.dots.count { it.far == 0.0 }); assertTrue(q.say, t.dots.any { it.far > t.r } && t.dots.any { it.far < t.r && it.far > 0 }); assertTrue(q.bugAnswers.getValue(Bug.INSIDE).split(" ").size > q.answer.split(" ").size)
            if (!t.told) assertTrue(t.dots.all { it.far == t.r.toDouble() || abs(it.far - t.r) >= 0.45 * t.r }) }
        is Task.Rings -> assertEquals(t.outlines.filter { Loops.best(Loops.of(it.kind, it.squash)).second < 0.02 }.joinToString(" ") { it.name }, q.answer)
        is Task.Wide -> { assertEquals(if (t.askSpoke) t.r else 2 * t.r, q.truth!!, 1e-9); t.chord?.let { assertTrue(it < 2 * t.r && it != t.r) } }
        is Task.Apart -> assertEquals(if (Ring.apart(t.r.toDouble(), t.x.toDouble()) != null) "yes" else "no", q.answer)
        is Task.Roll -> { assertEquals(PI * t.w * t.turns, q.truth!!, 1e-6); assertTrue(t.rolls || t.turns == 1); if (t.spoke) assertEquals(q.say, 0.0, t.w % 2, 0.0) }
        is Task.Back -> assertEquals(t.rim, q.truth!! * (if (t.askSpoke) 2 else 1) * PI * t.turns, 1e-6)
        is Task.Wider -> assertEquals(PI * (t.old + t.by) - PI * t.old, q.truth!!, 1e-6); is Task.Rope -> assertEquals(100.0 * t.by, 2 * PI * q.truth!!, 1e-6)
        is Task.Share -> { assertEquals(PI * t.w / t.n * t.k, q.truth!!, 1e-6); assertTrue(q.truth >= 25) } } }
    @Test fun wordsAreShort() { var worst = ""; fun hear(s: String) { val bare = s.replace("'", ""); if (bare.length > worst.length) worst = bare; assertTrue("${bare.length}: $s", bare.length <= 96) }
        many { q -> hear(q.say); hear(why(q)); for (h in q.hints) assertTrue(h, h.length <= 80); val r = Random(q.say.length); if (q.truth != null) for (v in q.bugAnswers.values.map { read(it)!! } + listOf(0.0, q.truth * 0.7, q.truth * 1.4, 9999.0).filter { !q.right(it) }) hear(off(q, q.given(v), v)) else if (q.task is Task.Apart) hear(off(q, if (q.answer == "yes") "no" else "yes", 0.0))
            else { val names = listOf("A", "B", "C", "D", "E").take(if (q.task is Task.Dots) (q.task as Task.Dots).dots.size else 5); val g = names.filter { r.nextBoolean() }.ifEmpty { listOf("A") }.joinToString(" "); if (g != q.answer) { val said = off(q, g, 0.0); hear(said); assertFalse(said, "null" in said) } } }; println("longest: $worst") }
    /** What is said after a wrong answer must be true of that very answer. */
    @Test fun whatIsSaidOfAWrongAnswerIsTrue() = many { q -> val t = q.task; val r = Random(q.answer.hashCode()); if (t is Task.Dots) { val names = t.dots.map { it.name }; val g = names.filter { r.nextBoolean() }.ifEmpty { listOf("A") }; if (g.joinToString(" ") != q.answer) { val s = off(q, g.joinToString(" "), 0.0); val named = s.replace("'", "").first().toString(); val d = t.dots.first { it.name == named }; assertTrue(s, (named in g) != (d.far == t.r.toDouble())) } }
        if (t is Task.Roll && t.rolls) { assertTrue(off(q, "", q.truth!! * 0.6).contains("not down again")); assertTrue(off(q, "", q.truth * 1.5).contains("before that")) } }
    /** "=" stands only before the whole value; what was rounded has "≈". */
    @Test fun sumsSayWhenTheyAreRounded() { var exact = 0; var about = 0; many { q -> if (q.rule.isNotEmpty()) { val equal = " = " in q.rule; val (left, shown) = q.rule.split(if (equal) " = " else " ≈ "); assertEquals(q.answer, shown); val v = read(left.replace("2 × ", "2×").replace(" ", ""))!!; assertEquals(q.rule, q.truth!!, v, 1e-6); val off = abs(v - read(shown)!!); if (equal) { exact++; assertTrue(q.rule, off < 1e-6) } else { about++; assertTrue(q.rule, off > 1e-7 && off <= 0.05 + 1e-9) } } }; assertTrue("$exact, $about", exact > 100 && about > 1000)
        assertEquals("= 14", gives(14.0)); assertEquals("≈ 188.5", gives(60 * PI)); assertEquals("≈ 3.14", gives(PI, 2)) }
    @Test fun thePlainestTurnIsPlain() { val r = Random(12); repeat(300) { val q = Make.plain(r, World(mapOf(Life.entries.random(r) to 6.0))); val t = q.task as Task.Roll; assertTrue(q.say, t.rolls && !t.spoke && t.turns == 1 && "one full turn" in q.say && "radius" !in q.say); assertEquals(PI * t.w, q.truth!!, 1e-9) } }
    @Test fun askedForDifficultyIsMet() { val r = Random(3); val fams = HashSet<String>(); for (w in listOf(0.1, 0.3, 0.5, 0.7)) { val ds = List(200) { Make.near(r, w, World()).also { fams += it.family }.difficulty }; assertTrue("$w ${ds.average()}", abs(ds.average() - w) < 0.12) }; assertEquals(Make.ALL.toSet(), fams) }

    // ------------------------------------------------ the circle itself

    @Test fun chordsGrowToTheDiameterAndNoFurther() { val r = Random(1); repeat(5000) { val s = r.nextDouble(1.0, 20.0); val a = r.nextDouble() * 360; val b = r.nextDouble() * 360; val c = Ring.chord(s, a - b); assertEquals(P.polar(s, a) far P.polar(s, b), c, 1e-9); assertTrue(c <= 2 * s + 1e-9); val back = Ring.apart(s, c)!!; assertEquals(c, Ring.chord(s, back), 1e-6) }; assertNull(Ring.apart(5.0, 10.01)); assertEquals(180.0, Ring.apart(5.0, 10.0)!!, 1e-6) }
    @Test fun straightStepsSqueezeTheRim() { assertEquals(3.0, Ring.inside(6), 1e-12); assertEquals(4.0, Ring.outside(4), 1e-12); var n = 6; while (n <= 96) { assertTrue(Ring.inside(n) < PI && PI < Ring.outside(n)); assertTrue(Ring.inside(2 * n) > Ring.inside(n) && Ring.outside(2 * n) < Ring.outside(n)); n *= 2 }; assertEquals("3.106", nice(Ring.inside(12), 3)); assertEquals("3.141", nice(Ring.inside(96), 3)); assertEquals("3.143", nice(Ring.outside(96), 3)) }
    @Test fun aRopeLiftsTheSameRoundAnything() { for (w in listOf(22.0, 20_000.0, 1.2742e9)) assertEquals(Ring.lift(100.0), (Ring.width(Ring.rim(w) + 100) - w) / 2, 1e-3); assertEquals("15.9", nice(Ring.lift(100.0))) }
    @Test fun onlyACircleHasACentre() { for (kind in Kind.entries) for (s in listOf(0.6, 0.72, 0.85)) { val (c, u) = Loops.best(Loops.of(kind, s)); if (kind == Kind.CIRCLE) { assertTrue(u < 1e-3); assertTrue(c.len < 1e-3) } else assertTrue("$kind $s: $u", u > 0.10) } }
    @Test fun theSoftTriangleIsAsWideEveryWay() { val ps = Loops.of(Kind.SOFT3); for (d in 0 until 180) assertEquals(2.0, Loops.wide(ps, d.toDouble()), 0.002) }
    @Test fun theBestHolesAreWhatTheScreenSays() { assertEquals("3", nice(Trial.OVAL.best.second, 0)); assertEquals("6", nice(Trial.SOFT.best.second, 0)); assertTrue(Trial.ROUND.best.second < 0.01)
        val r = Random(2); for (t in listOf(Trial.OVAL, Trial.SOFT)) repeat(300) { val h = P.polar(r.nextDouble() * 14, r.nextDouble() * 360); assertTrue(Roller(t.ps, h).bob > SPILL) } }
    /** The learner reads two distances and then how far the cup rose: the third must be the difference of the first two. */
    @Test fun theThreeNumbersOfACupAgree() { val r = Random(9); for (t in Trial.entries) repeat(400) { val h = P.polar(r.nextDouble() * 13, r.nextDouble() * 360); val near = t.ps.minOf { it far h }; val far = t.ps.maxOf { it far h }; val said = bobs(near, far)
        if (far - near >= 1) assertEquals(read(nice(far, 0))!! - read(nice(near, 0))!!, read(said)!!, 1e-9); assertEquals(Roller(t.ps, h).bob, read(said)!!, 1.3) }; assertEquals("3", Trial.OVAL.best.first.let { h -> bobs(Trial.OVAL.ps.minOf { it far h }, Trial.OVAL.ps.maxOf { it far h }) }); assertEquals("6", Trial.SOFT.best.first.let { h -> bobs(Trial.SOFT.ps.minOf { it far h }, Trial.SOFT.ps.maxOf { it far h }) }) }
    @Test fun wheelsRollWithoutSlipping() { val w = Roller(Trial.ROUND.ps, P.O); assertEquals(PI * 40, w.rim, 0.05); for (d in 0..720 step 30) { assertEquals(20.0, w.high(d.toDouble()), 0.01); assertEquals(PI * 40 * d / 360, w.along(d.toDouble()), 0.6) }
        val off = Roller(Trial.ROUND.ps, P(3, 0)); assertEquals(6.0, off.bob, 0.02); assertEquals(off.rim, off.along(360.0), 0.6)
        for (t in Trial.entries) { val x = Roller(t.ps, P(2, 1)); assertEquals(t.ps.maxOf { it far P(2, 1) } - t.ps.minOf { it far P(2, 1) }, x.bob, 0.3); var before = -1e9; for (d in 0..360 step 5) { val a = x.along(d.toDouble()); assertTrue("${t.name} $d", a > before - 0.2); before = a } } }

    // ------------------------------------------------ the fire, the storm

    @Test fun warmthDependsOnDistanceOnly() { assertEquals(Feel.FINE, Fire.feel(1.5)); assertEquals(Feel.FINE, Fire.feel(1.6)); assertEquals(Feel.FINE, Fire.feel(1.4)); assertEquals(Feel.COLD, Fire.feel(1.62)); assertEquals(Feel.HOT, Fire.feel(1.38)) }
    @Test fun inkIsReadFairly() { val r = Random(4); repeat(400) { val wob = r.nextDouble() * 0.08; val from = r.nextDouble() * 360; fun ring(d: Double, share: Double = 1.0) = listOf(List(90) { P.polar(d * (1 + (r.nextDouble() - 0.5) * wob), from + it * 360 * share / 89) })
        val km = 2.0 + r.nextInt(2); assertEquals("ring", judged(ring(km), km, 0.3)); assertEquals("part", judged(ring(km, 0.4), km, 0.3)); assertTrue(judged(ring(km * 1.5), km, 0.3).startsWith("ring of")); assertTrue(judged(ring(km * 0.5), km, 0.3) != "ring")
        val fill = listOf(List(400) { val a = it * 25.0; P.polar(km * it / 400, a) }); assertEquals("disc", judged(fill, km, 0.3)); assertEquals("nothing", judged(emptyList(), km, 0.3)); val seats = Fire.along(ring(1.5)); assertTrue(seats.size in 18..22); assertTrue(seats.zipWithNext().all { (a, b) -> a far b > 0.25 }) } }
    @Test fun oneMoreWitnessLeavesOnePlace() { val r = Random(5); repeat(500) { val s = Storm.make(r); assertEquals(s.km.toDouble(), s.strike.len, 1e-9); assertEquals(s.near.toDouble(), s.strike far s.friend, 1e-9)
        for (a in 0 until 360 step 2) { val p = P.polar(s.km.toDouble(), a.toDouble()); if (p far s.strike > 0.3) assertTrue(abs((p far s.friend) - s.near) > 0.01) } } }
    @Test fun neitherPathIsShorter() { val r = Random(6); repeat(500) { val p = Paths.make(r); assertEquals(p.big, p.two, 1e-9); assertTrue(p.a < p.b && p.a >= 3) } }

    // ------------------------------------------------ the game

    @Test fun theCheckedBedHasOneAnswer() { val b = Beds.sure; val all = Beds.choices(b); assertEquals(275, all.size); assertEquals(listOf(b.truth), all.filter { b.sown(it) }); assertEquals(b.wet, b.seeds(b.truth).map { Math.round(it).toInt() })
        val three = Beds.byRule(b, Bug.THREE)!!; assertEquals(42.0, three.width, 0.0); assertFalse(b.sown(three)); val late = b.seeds(three).filter { b.spot(it) == null }.map { b.late(it) }; assertTrue("$late", late.isNotEmpty() && late.all { it > 0 }) }
    @Test fun everyBedCanBeSownInOneWay() { val r = Random(7); val seen = HashSet<Bed>(); for (level in 1..5) { val from = Beds.fellBack; repeat(if (level < 4) 120 else 60) { val b = Beds.make(r, level); seen += b; assertTrue(b.sown(b.truth)); assertTrue(b.wet.last() <= b.long); assertTrue(b.wet.zipWithNext().all { (x, y) -> y - x >= 13 })
            if (level < 4) { assertEquals(1, Beds.choices(b).count { b.sown(it) }); assertTrue(b.rack.any { it.width.toDouble() == b.truth.width }); assertEquals(b.rack.size, b.rack.map { it.label }.toSet().size); assertEquals(0, b.wet[0]) } else assertTrue(Beds.widths(b).size in 1..3)
            for (bug in listOf(Bug.THREE, Bug.TWICE, Bug.SPOKE)) Beds.byRule(b, bug)?.let { s -> assertFalse("$level $bug $b", b.sown(s)); assertEquals(s.write(), heardAs(b, s)); assertEquals(bug, Beds.problem(b, level).bug(s.write())) }; assertEquals(b.truth.write(), heardAs(b, b.truth)) }; assertTrue("level $level fell back ${Beds.fellBack - from} times", Beds.fellBack - from <= 2) }; assertTrue(seen.size > 300) }
    /** What Ella finds for a bed that the learner made sows that bed, and no smaller wheel with pegs in whole holes does. */
    @Test fun ellaFindsTheSmallestWheel() { var smaller = 0; var none = 0; for (w in 30..60 step 2) for (n in 0..3) for (p in Beds.extras(n).map { it + 0 }) { val b = Beds.lay(w, p, emptyList(), false); if (b == null) { none++; assertTrue("$w $p: only wet spots that run together may spoil a bed", p.sorted().let { s -> s.indices.any { i -> ((s[(i + 1) % s.size] - s[i] + 12) % 12).let { if (it == 0) 12 else it } * PI * w / 12 < 14 } }); continue }
            val t = Beds.again(p); if (t < 12) smaller++; val by = { t: Int -> Setup(w * t / 12.0, p.filter { it < t }.map { it * 12 / t }.toSet()) }; assertTrue("$w $p", b.sown(b.truth) && b.sown(by(t))); for (s in 1 until t) if (12 % s == 0) assertFalse("$w $p: $s holes would do too", b.sown(by(s))) }; assertTrue("$smaller $none", smaller > 20 && none > 20)
        assertEquals(6, Beds.again(setOf(0, 6))); assertEquals(4, Beds.again(setOf(0, 4, 8))); assertEquals(3, Beds.again(setOf(0, 3, 6, 9))); assertEquals(12, Beds.again(setOf(0, 4, 7))) }
    /** Tapping about does not win once there is more than one peg. */
    @Test fun guessingLoses() { val r = Random(8); fun wins(level: Int) = (1..60).map { Beds.make(r, level).let { b -> 1.0 / Beds.choices(b).size } }.average()
        assertTrue(wins(1) <= 0.21); assertTrue(wins(2) < 0.03); assertTrue(wins(3) < 0.01) }

    // ------------------------------------------------ small things

    @Test fun keysMakeReadableSums() { fun keys(s: String) = s.split(' ').fold("") { v, k -> typed(v, k) }
        assertEquals("60×3.14", keys("6 0 × 3 . 1 4")); assertEquals(188.4, read(keys("6 0 × 3 . 1 4"))!!, 1e-9); assertEquals(60 * PI, read(keys("6 0 π"))!!, 1e-9); assertEquals(19 / PI, read(keys("1 9 ÷ π"))!!, 1e-9); assertEquals("5", keys("0 5")); assertEquals("0.5", keys(". 5")); assertEquals("6+", keys("6 × +")); assertEquals("", keys("× del")); assertNull(read("6×")); assertNull(read("")) }
    @Test fun numbersReadWell() { assertEquals("188.5", nice(60 * PI)); assertEquals("8", nice(8.0)); assertEquals("0.42", nice(3 * PI - 9, 2)); assertEquals("0.71", nice(5 * PI - 15, 2)); assertEquals("−3", nice(-3.0)); assertEquals("0", nice(-0.01)) }
    @Test fun aRollOnTheGlassIsJudgedFairly() { assertTrue(Rolled(100.0, 314.0, false).fair); assertTrue(Rolled(100.0, 157.0, true).fair); assertFalse(Rolled(100.0, 157.0, false).fair); assertFalse(Rolled(100.0, 628.0, false).fair) }
}
