package org.navgurukul.geometry.g27

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.Fact
import org.navgurukul.geometry.core.geo.Judged
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.around
import org.navgurukul.geometry.core.geo.foot
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.learn.World
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.random.Random

class LogicTest {
    private val r = Random(27)
    private fun near(want: Double, got: Double, by: Double = 1e-9, what: String = "") = assertTrue("$what: wanted $want, got $got", abs(want - got) <= by)

    @Test fun numbersReadWell() { assertEquals("188.5", nice(188.496)); assertEquals("8", nice(8.04)); assertEquals("0.42", nice(0.4249, 2)); assertEquals("−3", nice(-3.0)); assertEquals("0", nice(-0.01)); assertEquals("26", nice(25.96, 0)); assertEquals("100", nice(100.0)); assertEquals(8.0, read("8")!!, 0.0); assertEquals(8.5, read("8.5")!!, 0.0); assertNull(read("")); assertNull(read(".")) }
    @Test fun turningIsTheShortWay() = repeat(3000) { val a = r.nextDouble(-900.0, 900.0); val b = r.nextDouble(-900.0, 900.0); val s = swing(a, b); assertTrue(s in -180.0..180.0); near(0.0, abs(((a + s - b) % 360 + 540) % 360 - 180), 1e-6); val l = lean(a, b); assertTrue(l in -90.0..90.0); near(0.0, abs(((a + l - b) % 180 + 270) % 180 - 90), 1e-6) }

    /** The middle of every thread lies square-on from the centre, whatever the plate and wherever the thread. */
    @Test fun aThreadsMiddleLiesSquareOnFromTheCentre() = repeat(4000) { val o = P(r.nextDouble(-9.0, 9.0), r.nextDouble(-9.0, 9.0)); val c = Circle(o, r.nextDouble(1.0, 30.0)); val a = c.at(r.nextDouble() * 360); val b = c.at(r.nextDouble() * 360); if ((a far b) < 0.05) return@repeat; val m = mid(a, b); near(0.0, ((m - o) dot (b - a)) / (a far b), 1e-6); near(Rim.out(c.r, a far b), m far o, 1e-5); near(a far b, Rim.thread(c.r, m far o), 1e-4)
        if (m far o > 0.02 * c.r) { val gap = Rim.gap(c.r, a far b); near(2 * c.r, Rim.width(a far b, gap), 1e-3 * c.r) }; near(Rim.reach(c.r, m far o), Rim.half(c.r, a far b), 1e-3) }
    @Test fun theNumbersOfTheStoryAreTrue() {
        near(5.0, Rim.out(13.0, 24.0)); near(12.0, Rim.out(13.0, 10.0)); assertEquals(6, Make.rise(13.0)); assertEquals(8, Make.rise(10.0)); assertEquals(5, Make.rise(17.0))
        for ((gap, wide) in listOf(8.0 to 26, 4.0 to 40, 2.0 to 74, 1.0 to 145)) near(wide.toDouble(), Chips.width(24.0, gap)!!); assertNull(Chips.width(24.0, 0.0)); assertNull(Chips.ring(24.0, 0.0))
        assertEquals("14", nice(Nails.thread(3))); assertEquals("12.1", nice(Nails.hole(3))); assertEquals("24.2", nice(Nails.thread(6))); assertEquals("7", nice(Nails.hole(6))); assertEquals("0", nice(Nails.hole(9))); assertEquals("28", nice(Nails.thread(9))); assertEquals(9, Nails.skip(0, 9)); assertEquals(8, Nails.skip(1, 11)); assertEquals(1, Nails.skip(0, 17))
        // The phone in the thali: 13.5 cm out, 16 long, so 2.5 past the centre.
        assertEquals("13.5", nice(Rim.out(14.0, 7.5))); assertEquals("2.5", nice(16 - Rim.out(14.0, 7.5)))
        // The repair with the outward push starts at 25.3 cm.
        assertEquals("25.3", nice(Rim.thread(13.0, 3.0))); near(13.0, hypot(12.0, 5.0)); near(24.5, hypot(24.0, 5.0), 0.05) }
    @Test fun aMiddleChipPushedInAlwaysMakesTheRingGrow() { var last = 0.0; for (i in 80 downTo 1) { val w = Chips.width(24.0, i / 10.0)!!; assertTrue(w > last); last = w; val o = Chips.ring(24.0, i / 10.0)!!; near(w, 2 * o.r, 1e-6 * w) } }
    @Test fun equalSkipsLeaveARoundHole() { for (k in 1..9) for (i in 0 until 18) { val a = P.polar(14.0, i * 20.0); val b = P.polar(14.0, (i + k) * 20.0); near(Nails.thread(k), a far b, 1e-9); near(Nails.hole(k), mid(a, b).len, 1e-9); for (t in 0..20) assertTrue((a + (b - a) * (t / 20.0)).len >= Nails.hole(k) - 1e-9) }; for (k in 1..8) { assertTrue(Nails.thread(k + 1) > Nails.thread(k)); assertTrue(Nails.hole(k + 1) < Nails.hole(k)) } }
    /** A finder card is right in every dish only when its arrow starts halfway and stands square-on. A crooked one can be right in one size only. */
    @Test fun aCrookedCardIsRightInOneSizeOnly() { for (r0 in listOf(9.0, 10.5, 14.0, 20.0)) near(0.0, miss(r0, 7.5, 0.0, 0.0)); repeat(3000) { val f = r.nextDouble(0.3, 3.0) * if (r.nextBoolean()) 1 else -1; val d = Rim.out(14.0, 7.5); val t = -Math.toDegrees(kotlin.math.atan(f / d)); near(0.0, miss(14.0, 7.5, f, t), 1e-9); assertTrue(abs(miss(10.5, 7.5, f, t)) > 0.05)
        // The same, measured on the drawing itself.
        val a = r.nextDouble() * 360; val l = r.nextDouble(-20.0, 20.0); val u = P.polar(1.0, a); val foot = u * d - u.left * f; val dir = P.polar(1.0, a + 180 + l); near(abs(miss(14.0, 7.5, f, l)), abs((foot) cross dir), 1e-9) } }
    @Test fun aSherdNeverShowsTheCentre() { for (seed in 1..12) for (by in listOf(46.0, 70.0, 98.0, 118.0, 131.0, 140.0)) { val s = Sherd(30.0, by, seed, 0.46); for (p in s.torn) assertTrue(p.len in 0.2..0.97); for (p in s.rim) near(1.0, p.len); assertTrue(s.outline.size == s.rim.size + s.torn.size) } }
    @Test fun threePlacesFixOneRing() { repeat(4000) { val ps = List(3) { P(r.nextDouble(-1.0, 1.0), r.nextDouble(-1.0, 1.0)) }; val o = around(ps[0], ps[1], ps[2]) ?: return@repeat; assertEquals(1, Rings.count(ps)); for (p in ps) near(o.r, p far o.c, 1e-6 * max(1.0, o.r)) }; repeat(500) { val a = P(r.nextDouble(-1.0, 1.0), r.nextDouble(-1.0, 1.0)); val u = P.polar(1.0, r.nextDouble() * 360); assertEquals(0, Rings.count(listOf(a, a + u * 0.6, a + u * 1.3))); assertEquals(0, Rings.count(listOf(a, a + u * 0.6, a + u * 1.3, a + u.left))) }; assertNull(Rings.count(listOf(P(0, 0)))); assertNull(Rings.count(listOf(P(0, 0), P(1, 0))))
        repeat(2000) { val o = Circle(P(r.nextDouble(-1.0, 1.0), r.nextDouble(-1.0, 1.0)), r.nextDouble(0.2, 1.0)); val ps = List(2) { P(r.nextDouble(-1.0, 1.0), r.nextDouble(-1.0, 1.0)) }; if ((ps[0] far ps[1]) < 0.05) return@repeat; val one = Rings.settle(o, ps.take(1)); near(one.r, ps[0] far one.c, 1e-9); val two = Rings.settle(o, ps); for (p in ps) near(two.r, p far two.c, 1e-9) } }

    // ---------------------------------------------------------------- questions

    @Test fun everyQuestionIsSound() { val seen = HashMap<String, Int>(); val traps = HashSet<String>(); repeat(12000) { i -> val want = r.nextDouble(); val q = Make.one(r, Make.ALL[i % 8], World(), want); seen.merge(q.family, 1, Int::plus); assertTrue(q.difficulty in 0.0..1.0); assertTrue(q.answer.isNotEmpty()); assertTrue(q.say.isNotEmpty()); traps += q.bugAnswers.filter { it.value != q.answer }.keys
            assertTrue("${q.say} counts the learner's answer against its own rule", q.bugAnswers.all { it.key in Bug.ALL }); q.truth?.let { t -> assertEquals(q.answer, q.given(t)); assertTrue(q.right(read(q.answer)!!)); for ((b, a) in q.bugAnswers) read(a)?.let { v -> assertFalse("$b passes: ${q.say} $a", q.right(v)); assertEquals("$b: ${q.say}", a, q.given(v)) } }
            for (a in q.bugAnswers.values) assertTrue(off(q, a, read(a)).isNotEmpty()); assertTrue(why(q).isNotEmpty()); assertTrue(Keep.ask(q).words.isNotEmpty()); check(q) }; assertEquals(8, seen.size); assertEquals(Bug.ALL.toSet(), traps) }
    /** Works each answer out again in another way: by measuring the figure. */
    private fun check(q: Q) { when (val t = q.task) {
        is Task.Halves -> { val h = t.c / 2.0; val told = t.through || t.centre && t.square; assertEquals(if (told) nice(h) else Make.OPEN, q.answer); val d = Rim.out(t.r, t.c.toDouble()); if (!told) assertTrue(abs(t.cut - 0.5) >= 0.13) else near(0.5, t.cut); if (t.centre && !t.square && !t.through) assertTrue("the line from O can't reach there", d > 0.05); assertTrue(t.r >= h - 1e-9) }
        is Task.Nearer -> { val best = t.cs.minByOrNull { c -> val (a, b) = lay(t.r.toDouble(), c.toDouble(), 33.0); gapToPiece(P.O, a, b) }!!; assertEquals("$best", q.answer); assertEquals(t.cs.size, t.cs.toSet().size); assertTrue(t.cs.all { it < 2 * t.r }); assertEquals("${t.cs.minByOrNull { c -> -Rim.out(t.r.toDouble(), c.toDouble()) }}", q.bugAnswers[Bug.FAR]) }
        is Task.Same -> { val (a, b) = lay(t.r, t.c.toDouble(), 10.0); near(t.d.toDouble(), gapToPiece(P.O, a, b), 1e-6); if (t.wide != null) { assertTrue(Rim.out(t.r * t.wide, t.c.toDouble()) > t.d); assertEquals("wider", q.answer) } else assertEquals(if (t.askLong) "${t.c}" else "${t.d}", q.answer) }
        is Task.Pieces -> { assertEquals(if (t.ra == t.rb) Make.ONE_PLATE else if (t.ra > t.rb) Make.A_WIDER else Make.B_WIDER, q.answer); assertTrue(t.a < t.b - 25); if (t.ra != t.rb) assertTrue("${t.ra} and ${t.rb} rise alike", Make.rise(t.ra) != Make.rise(t.rb)) }
        is Task.Pin -> { val ps = t.dots?.map { P.polar(1.0, it) } ?: listOf(0.0, 0.5, 1.0).map { P.polar(1.0, t.from + t.by * it) }; near(0.0, around(ps[0], ps[1], ps[2])!!.c.len, 1e-6); assertTrue("the trap lies ${longest(t).len * t.r} from the centre", longest(t).len * t.r >= 31); assertTrue(t.r in 80.0..125.0) }
        is Task.Many -> { val n = Rings.count(t.dots, 0.02); assertEquals(when (n) { null -> Make.ENDLESS; 0 -> Make.NONE; else -> Make.ONE }, q.answer); assertTrue(t.dots.indices.all { i -> (0 until i).all { (t.dots[i] far t.dots[it]) > 0.3 } }) }
        is Task.Full -> { near((t.r * t.r).toDouble(), (t.a * t.a + t.d * t.d).toDouble()); assertEquals(when (t.ask) { Task.Ask.WIDTH -> "${2 * t.r}"; Task.Ask.THREAD -> "${2 * t.a}"; else -> "${t.d}" }, q.answer) }
        is Task.Gap -> { val o = around(P(-t.a, 0), P(0, t.h), P(t.a, 0))!!; near(t.w.toDouble(), 2 * o.r, 1e-6); assertEquals(if (t.ask == Task.Ask.GAP) "${t.h}" else "${t.w}", q.answer); assertTrue(t.h < t.a) }
        Task.Scene -> Unit } }
    /** "Can't tell" is right about half the time, so it is neither a safe bet nor a trick. */
    @Test fun halfOfTheHalvesCanBeTold() { val n = (1..4000).count { Make.one(r, Make.HALVES, World(), r.nextDouble()).answer == Make.OPEN }; assertTrue("$n of 4000", n in 1800..2200) }
    /** However wide an estimate a learner is allowed, the middle of the longest thread is not the centre. */
    @Test fun theTrapIsNeverTheCentre() = repeat(4000) { val t = Make.one(r, Make.PIN, World(), r.nextDouble()).task as Task.Pin; for (share in listOf(0.08, 0.25, 0.42, 0.8)) { val room = pinRoom(t, share * t.r); assertTrue("room $room of ${t.r}", room >= 12 && room <= longest(t).len * t.r - 8) }; assertEquals(0.08 * t.r, pinRoom(t, 0.08 * t.r), 12.0) }
    private fun sentences(s: String) = s.split(Regex("(?<=[.?!])\\s+")).count { it.trim().split(' ').size > 2 }
    /** What is said of a wrong answer is true for any number that can be typed, and never more than two sentences. */
    @Test fun whatIsSaidOfAWrongNumberIsTrue() { repeat(6000) { i -> val q = Make.one(r, Make.ALL[i % 8], World(), r.nextDouble()); assertTrue(q.say, sentences(q.say) <= 2); assertTrue(why(q), sentences(why(q)) <= 2); for (h in q.hints) assertTrue(h, sentences(h) <= 2); for (g in q.bugAnswers.values + Make.OPEN) assertTrue(off(q, g, read(g)), sentences(off(q, g, read(g))) <= 2)
            if (q.truth == null) return@repeat; val s = Math.round(r.nextDouble(0.0, 3.0) * q.truth * 10) / 10.0; if (q.right(s)) return@repeat; val w = off(q, q.given(s), s); assertTrue(w, sentences(w) <= 2); assertFalse(w, "NaN" in w)
            when (val t = q.task) { is Task.Halves -> if (s > t.c + 0.05) assertTrue(w, "longer than" in w) else if (s < t.c - 0.05) assertTrue(w, "'${nice(t.c - s)} cm' for the other" in w)
                is Task.Gap -> if (t.ask == Task.Ask.GAP) { val half = Rim.thread(t.w / 2.0, abs(t.w / 2.0 - s)) / 2; if ("run out" in w) assertTrue("$w ${q.say}", half < t.a) else if ("not reach" in w) assertTrue("$w ${q.say}", half > t.a) else if ("bigger" in w) assertEquals(t.w - t.h.toDouble(), s, 0.6) else assertTrue(w, s >= t.w) } else assertEquals(w, s < t.w, "sharply" in w)
                is Task.Full -> when (t.ask) { Task.Ask.OUT -> if ("past the" in w) assertTrue(w, s >= t.r) else assertEquals(w, Rim.thread(t.r.toDouble(), s) / 2 < t.a, "stick out" in w); Task.Ask.THREAD -> assertEquals(w, s > 2 * t.a, "stick out" in w); else -> assertEquals(w, s > 2 * t.r, "runs past" in w) }
                else -> Unit } }
        // The piece that bends more is named, whichever it is.
        repeat(500) { val q = Make.one(r, Make.PLATE, World(), 0.4); val t = q.task as Task.Pieces; if (t.ra != t.rb) assertTrue(off(q, if (q.answer == Make.A_WIDER) Make.B_WIDER else Make.A_WIDER, null), "${if (t.ra < t.rb) "A" else "B"} bends 'more'" in off(q, if (q.answer == Make.A_WIDER) Make.B_WIDER else Make.A_WIDER, null)) } }
    @Test fun aWidthNearTheEdgeIsStillRight() { var n = 0; repeat(4000) { val q = Make.one(r, if (it % 2 == 0) Make.FULL else Make.GAP, World(), 0.8); val t = q.truth!!; assertTrue(q.right(t + 0.49)); assertTrue(q.right(t - 0.49)); assertFalse(q.right(t + max(1.0, t * 0.03))); if (q.bugAnswers.isNotEmpty()) n++ }; assertTrue(n > 1000); assertEquals(16, Make.TRIPLES.size); println("${Make.GAPS.size} pairs of stick and gap"); assertTrue(Make.GAPS.size >= 30) }
    @Test fun aQuestionCanBeAskedForByItsWrongRule() { for (b in Bug.ALL) repeat(60) { val q = Make.of(r, Make.home(b), World(), r.nextDouble(), b); assertTrue("$b is not in ${q.say}", q.bugAnswers[b] != null && q.bugAnswers[b] != q.answer) } }
    @Test fun slantedLinesReallyMissTheMiddle() = repeat(3000) { val q = Make.one(r, Make.HALVES, World(), 0.4); val t = q.task as Task.Halves; if (q.answer == Make.OPEN) assertTrue(abs(t.cut - 0.5) * t.c >= 0.8) }

    // ---------------------------------------------------------------- why

    @Test fun theReasonerAgreesWithTheStory() { fun kind(j: Judged?) = j!!::class.simpleName
        val f = Spokes.forward; val b = Spokes.backward; assertEquals(10, f.size)
        assertEquals("Right", kind(f[setOf("OA", "OB")])); assertEquals("Right", kind(f[setOf("AM", "MB")])); assertEquals("Right", kind(b[setOf("OA", "OB")])); assertTrue(kind(b[setOf("AM", "MB")]) in setOf("Right", "TrueNotYet"))
        for ((name, t) in listOf("middle" to f, "square" to b)) for ((k, v) in t) if (k != setOf("OA", "OB") && k != setOf("AM", "MB")) assertEquals("$name $k", "False", kind(v)); assertTrue(Spokes.middle.follows(Fact.read("OM ⟂ AB")!!)); assertTrue(Spokes.square.follows(Fact.read("AM = MB")!!)) }
    @Test fun aLineFromTheCentreHalvesEveryThreadThroughIt() { for (l in -70..70 step 5) { val (a, b) = cut(0.0, l.toDouble()); near(a, b, 1e-9) }; for (o in listOf(0.5, 2.0, 5.0)) { val (a, b) = cut(o, 0.0); near(a, b, 1e-9); val (c, d) = cut(o, 30.0); assertTrue(abs(c - d) > 0.3) } }

    // ---------------------------------------------------------------- the game

    @Test fun everyFieldCanBeSolved() { val t0 = System.nanoTime(); for (level in 1..5) repeat(if (level == 5) 40 else 60) { val rng = Random(level * 1000 + it); val g = Fields.make(level, rng); val dig = Dig(g, rng); val o = g.house; assertTrue(o.c.x - o.r > 0.4 && o.c.x + o.r < 19.6 && o.c.y - o.r > 0.4 && o.c.y + o.r < 19.6); assertTrue((g.smudge far o.c) in 0.9..2.1); for (s in g.stones) if (s.mine) assertTrue(abs((s.at far o.c) - o.r) <= Dirt.SLIP + 1e-9)
            if (level in 2..4) { val first = (g.stones[0].at - o.c).dir; val (p, q) = Fields.solve(o, first, g.trees, g.metres)!!; val a = g.stones[0].at; for (e in listOf(p, q)) { val s = dig.dig(dig.plan(a, a + (e - a).unit * min(dig.left, (e far a) + 0.4))); assertNotNull("level $level field $it: no stone, ${dig.left} m left", s) } }
            val ids = dig.stones.indices.filter { dig.stones[it].mine }; val way = ids.flatMap { i -> ids.filter { j -> j > i }.map { j -> i to j } }; var best: Pair<Pair<Int, Int>, Pair<Int, Int>>? = null; var low = 9.0; for (x in way) for (y in way) if (x != y) { val p = Patch.of(Beam.halfway(dig.stones[x.first].at, dig.stones[x.second].at), Beam.halfway(dig.stones[y.first].at, dig.stones[y.second].at)) ?: continue; if (p.reach < low) { low = p.reach; best = x to y } }
            assertTrue("level $level field $it: the best patch is $low", low <= Dirt.PIT); dig.tie(best!!.first.first, best.first.second); dig.tie(best.second.first, best.second.second); for (i in 0..1) { assertFalse(dig.beams[i].halved); dig.set(i, 0.5) }; val patch = dig.patches().single(); assertEquals(Found.FIRE, dig.pit(patch.at)) }; println("fields ${(System.nanoTime() - t0) / 1_000_000} ms") }
    /** The promise of the game: true halfway beams, a patch that the pit covers, and the fire is in the pit. */
    @Test fun aCoveredPatchAlwaysHoldsTheFire() { var n = 0; repeat(60000) { val o = Circle(P(10, 10), r.nextDouble(4.0, 6.5)); val s = List(3) { slipped(o.at(r.nextDouble() * 360), r) }; if ((s[0] far s[1]) < 2.0 || (s[0] far s[2]) < 2.0) return@repeat; val p = Patch.of(Beam.halfway(s[0], s[1]), Beam.halfway(s[0], s[2])) ?: return@repeat; if (p.reach > Dirt.PIT) return@repeat; n++; assertTrue("${p.at far o.c} from the fire, patch ${p.reach}", (p.at far o.c) <= Dirt.PIT + 1e-9) }; assertTrue("only $n", n > 3000) }
    @Test fun theFieldWorkedByHand() { val g = Fields.known(3, Random(1)); val a = P(4.0, 11.5); val b = P(16.0, 11.5); val c = P(10.0, 15.5); val o = Circle(P(10, 9), 6.5); for (p in listOf(a, b, c)) near(6.5, p far o.c, 1e-9); val x = Beam.halfway(a, c); val y = Beam.halfway(b, c); val p = Patch.of(x, y)!!; near(0.0, p.at far o.c, 1e-9); near(0.49, p.reach, 0.006); near(7.2, a far c, 0.02); assertTrue(Patch.of(Beam.halfway(a, b), x)!!.reach > Dirt.PIT); assertEquals(20.0, g.metres, 0.0); near(16.0, (a far b) + 4.0) }
    @Test fun aSetSquareOffTheMiddleFindsEarth() { var earth = 0; repeat(300) { val rng = Random(it); val g = Fields.make(1, rng); val d = Dig(g, rng); d.tie(0, 1); d.tie(0, 2); d.set(0, 0.5); d.set(1, 0.36); val p = d.patches().firstOrNull() ?: return@repeat; if (p.reach > Dirt.PIT) return@repeat; val f = d.pit(p.at); if (f == Found.FIRE) assertTrue((p.at far g.house.c) <= Dirt.PIT + 1e-9) else { assertEquals(Found.OFF_MIDDLE, f); earth++ } }; assertTrue("only $earth", earth > 20) }
    @Test fun trenchesKeepTheRules() { val rng = Random(5); val g = Fields.known(4, rng); val d = Dig(g, rng); val a = g.stones[0].at; assertFalse(d.plan(a, P(4.0, 25.0)).good); assertTrue(d.plan(a, P(4.0, 25.0)).outside); assertTrue(d.plan(a, P(1.6, 2.4)).let { it.tree != null }); assertFalse(d.plan(a, a + P(0.2, 0.0)).good); val far = d.plan(a, P(19.0, 11.5)); assertTrue(far.good); val before = d.left; val s = d.dig(far)!!; assertEquals("B", s.name); assertTrue((s.at far P(16.0, 11.5)) < 0.35); near(before - (a far s.at), d.left, 0.4); assertNull(d.dig(d.plan(a, P(4.0, 25.0)))); assertNull(d.pit(P(10.0, 9.0))); assertEquals(0, d.pits); assertTrue(d.tie(0, 1)); assertFalse(d.tie(1, 0)); assertFalse(d.tie(0, 0)); val none = d.plan(P(10.0, 9.0), P(12.0, 9.0)); assertNull(d.dig(none)) }
    @Test fun twoHousesHaveOneRingOfFour() = repeat(60) { val g = Fields.make(5, Random(it)); assertEquals(5, g.stones.size); assertEquals(4, g.stones.count { s -> s.mine }); for (t in Fields.triples(5)) { val o = around(g.stones[t[0]].at, g.stones[t[1]].at, g.stones[t[2]].at) ?: continue; val on = g.stones.count { s -> abs((s.at far o.c) - o.r) < 0.5 }; if (t.any { i -> !g.stones[i].mine }) assertTrue("field $it: a false ring takes $on", on <= 4) } }
    @Test fun ellaFindsEveryHouse() = repeat(200) { val rad = r.nextDouble(4.0, 6.5); val h = Hunt(Circle(P(r.nextDouble(rad + 1, 19 - rad), r.nextDouble(rad + 1, 19 - rad)), rad), r); near(0.0, h.patch.at far h.house.c, 1e-6); assertTrue(h.patch.reach <= Dirt.PIT); assertTrue(h.metres < 4.3 * rad) }
    @Test fun footsAreMiddles() = repeat(500) { val o = Circle(P.O, 5.0); val a = o.at(r.nextDouble() * 360); val b = o.at(r.nextDouble() * 360); if ((a far b) > 0.1) near(0.0, foot(P.O, a, b) far mid(a, b), 1e-9); val m = mid(a, b); val e = meet(m, m + (b - a).left, P.O, P(1.0, 0.0)); if (e != null && sqrt(e dot e) < 1e3 && (a far b) > 0.1) near(0.0, e.len, 1e-4) }
    /** The set square moves in steps of a tenth of a metre, five at a time when far off. However long the thread, it comes to stand halfway. */
    @Test fun theSetSquareCanAlwaysBeHalved() { val r = Random(8); repeat(4000) { val long = r.nextDouble(1.0, 14.0); val dig = Dig(Fields.known(1, r), r); dig.beams += Beam(P(0.0, 0.0), P(long, 0.0), if (it % 2 == 0) 0.24 else 0.78); var k = 0
        val way = if (it % 2 == 0) 1 else -1; while (!dig.beams[0].halved && k++ < 60) dig.set(0, dig.step(0, way)); assertTrue("a thread of $long m", dig.beams[0].t == 0.5) } }
}
