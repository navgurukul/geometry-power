package org.navgurukul.geometry.g03

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sight
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

class LogicTest {
    /** A generator that never stops must fail by itself. */
    @get:org.junit.Rule val limit: org.junit.rules.Timeout = org.junit.rules.Timeout.seconds(40)
    private val r = Random(33)

    // ---- the first probe of the brief

    @Test fun theFirstProbe() { val c = Corner(37, 12.0)
        assertEquals("37", LayTool(c).answer); assertEquals(mapOf(Bug.OTHER to "143", Bug.TEN to "47", Bug.TENS to "40", Bug.EDGE to "32"), LayTool(c).bugAnswers)
        val g = GapRead(Corner(65), Span3(20, 85)); assertEquals("65", g.answer); assertEquals(mapOf(Bug.END to "85", Bug.OTHER to "75"), g.bugAnswers)
        assertEquals("75", ReadTool(Corner(60), bare = true).bugAnswers[Bug.MARKS]); assertEquals("60", ReadTool(Corner(63)).bugAnswers[Bug.TENS]); assertEquals("80", TwoTools(Corner(40), 2.0).bugAnswers[Bug.BIG]); assertEquals("60", TwoTools(Corner(40), 1.5).bugAnswers[Bug.BIG])
        assertEquals("110", ShareCorner(listOf(30, 50), 1).bugAnswers[Bug.ADDS]); assertEquals("50", ShareCorner(listOf(30, 50), 1).answer) }

    // ---- tools

    @Test fun rowsOfATool() { repeat(5000) { val turn = r.nextDouble() * 360; val t = r.nextDouble() * 179.9; val tool = Tool(turn); assertEquals(t, tool.first(turn + t), 1e-6); assertEquals(180 - t, tool.second(turn + t), 1e-6) }; assertEquals(0.0, Tool(0.0).first(0.0), 1e-6); assertEquals(0.0, Tool(50.0).first(50.0), 1e-6) }
    /** The edge formula against plain geometry: where a ray from the corner's point meets the rim, seen from the hole. */
    @Test fun edgeReadingIsTrue() { for (t in 5..175) { val a = Math.toRadians(t.toDouble()); var lo = 0.0; var hi = 2.0; repeat(60) { val m = (lo + hi) / 2; val x = m * Math.cos(a); val y = m * Math.sin(a) - EDGE_DEEP; if (x * x + y * y < 1) lo = m else hi = m }
        assertEquals(Math.toDegrees(Math.atan2(lo * Math.sin(a) - EDGE_DEEP, lo * Math.cos(a))), edgeReading(t.toDouble()), 1e-6); assertEquals(edgeReading(t.toDouble()), readingAt(t.toDouble(), EDGE_DEEP), 1e-9); assertEquals(t.toDouble(), readingAt(t.toDouble(), 0.0), 1e-9) }
        assertEquals(90.0, edgeReading(90.0), 1e-9) }
    @Test fun wordsForNumbers() { assertEquals("40° + 7° = 47°", inSlats(47)); assertEquals("4 × 10° = 40°", inSlats(40)); assertEquals("7°", inSlats(7)); assertEquals("67° − 20° = 47°", takeAway(20, 67)); assertEquals("67° − 20° = 47°", takeAway(67, 20)); assertEquals(60, nearTen(63)); assertEquals(70, nearTen(65)) }

    // ---- problems

    @Test fun everyProblemIsSound() { repeat(20000) { i -> val want = i / 19999.0; val p = Make.near(r, want); assertTrue(p.difficulty in 0.0..1.0); assertTrue("${p.family} ${p.truth}", p.truth in 10..180); assertTrue(p.need in 1..3)
        assertTrue(p.bugAnswers.keys.all { it in Bug.ALL }); assertFalse("$p", p.answer in p.bugAnswers.values); assertTrue(p.bugAnswers.values.all { it.toInt() > 0 })
        p.corner?.let { c -> val (a, o, b) = c.ps; assertEquals(c.t.toDouble(), angle(a, o, b), 1e-6); assertTrue(minOf(c.a, c.b) >= 56) }
        when (p) { is ReadTool -> { assertTrue(p.truth in 15..165 && p.truth !in 80..100 && p.truth % 10 != 1 && p.truth % 10 != 9); if (p.bare) assertEquals(0, p.truth % 15) else { val row = if (p.leftZero) p.tool.second(p.c.from) else p.tool.first(p.c.end); assertEquals(p.truth.toDouble(), row, 1e-6); assertEquals(0.0, if (p.leftZero) p.tool.second(p.c.end) else p.tool.first(p.c.from), 1e-6) } }
            is GapRead -> { assertTrue(p.one.r1 >= 10 && p.one.r2 <= 170); if (p.second == null) { assertTrue(Make.clear(p.one)); assertEquals(p.one.r1.toDouble(), p.tool.first(p.c.from), 1e-6); assertEquals(p.one.r2.toDouble(), p.tool.first(p.c.end), 1e-6) }
                else { val u = p.second!!; assertTrue(p.truth > 85); for (s in listOf(p.one, u)) assertTrue(s.r1 >= 35 && s.r2 <= 120); assertEquals(u.r1.toDouble(), p.tool2!!.first(p.c.from + p.one.t), 1e-6); assertEquals(u.r2.toDouble(), p.tool2!!.first(p.c.end), 1e-6) } }
            is LayTool -> assertTrue(p.truth in LayTool.SIZES)
            is DrawIt -> assertTrue(p.truth in 20..160 && p.truth !in 80..100)
            is ShareCorner -> { assertTrue(p.whole <= 175 && p.parts.all { it >= 15 } && p.parts.size in 2..4); assertEquals(p.whole, p.truth + p.shown.sum() - if (p.missing == null) p.whole else 0) }
            is Overlap -> { assertTrue(p.w <= 180 && p.shared >= 15 && p.w - p.a >= 15 && p.w - p.b >= 15); if (!p.askWhole) assertEquals(p.a + p.b - p.w, p.truth) }
            is TwoTools -> assertTrue(p.truth in 20..80); is SayIt -> assertTrue(p.truth in 10..170); is PieceDraw, is Layers -> throw AssertionError("$p has no place outside its own way in") } } }
    @Test fun wantedDifficultyIsMet() { for (k in 0..20) { val want = k / 20.0; val off = List(400) { abs(Make.near(r, want).difficulty - want) }.average(); assertTrue("$want is off by $off", off < 0.17) }; assertEquals(8, List(4000) { Make.near(r, r.nextDouble()).family }.toSet().size) }
    /** On the chosen sizes the truth and all four slips stay at least 3° apart, so ± 1 can never mix them up. The list was worked out by a separate program from that rule, for 23 to 157. It is not the list in the brief: 145 breaks the rule, for there the printed number is 150 and the edge reading 151, and the brief leaves out sizes that keep it, such as 25 and 65. */
    @Test fun loosePredictionsAreClear() { assertEquals(listOf(23, 25, 26, 27, 33, 35, 36, 37, 45, 46, 47, 55, 56, 57, 65, 66, 67, 113, 114, 123, 124, 133, 134, 143, 144, 147, 153, 154, 157), LayTool.SIZES); for (t in LayTool.SIZES) { val all = (LayTool(Corner(t)).bugAnswers.values.map { it.toInt() } + t).sorted(); assertEquals("$t", 5, all.size); assertTrue("$t: $all", all.zipWithNext().all { (a, b) -> b - a >= 3 }) } }
    @Test fun whatIsReported() { val p = LayTool(Corner(37)); for (n in 36..38) { assertEquals("37", p.told(n)); assertNull(p.slip(n)) }; assertEquals("143", p.told(142)); assertEquals(Bug.OTHER, p.slip(142)); assertEquals(Bug.EDGE, p.slip(33)); assertEquals(Bug.TENS, p.slip(40)); assertNull("41 is no printed number: the small marks were read", p.slip(41)); assertEquals("41", p.told(41)); assertEquals("60", p.told(60)); assertNull(p.slip(60))
        val g = GapRead(Corner(65), Span3(20, 85)); assertEquals("85", g.told(160)); assertEquals(Bug.END, g.slip(160)); assertEquals("85", g.told(85)); assertEquals("66", g.told(66)); assertEquals(null, g.slip(66))
        val two = GapRead(Corner(120), Span3(40, 100), Span3(50, 110)); assertEquals("120", two.answer); assertEquals(Bug.END, two.slip(210)) }
    /** Nobody is marked wrong for being one small mark off where the arm lies between the longer marks, once for each arm that is read. On the longer marks, and with the readings written out, the number is exact. */
    @Test fun carefulReadingsCount() { val p = ReadTool(Corner(57)); for (n in 56..58) assertEquals("57", p.told(n)); assertEquals("59", p.told(59)); assertNull(p.slip(59)); assertEquals(Bug.TENS, p.slip(60)); assertEquals("56", ReadTool(Corner(55)).told(56)); assertEquals("61", ReadTool(Corner(60), bare = true).told(61))
        val g = GapRead(Corner(57), Span3(43, 100)); for (n in 55..59) assertEquals("57", g.told(n)); assertEquals("60", g.told(60)); assertEquals("58", g.copy(written = true).told(58)); assertEquals("66", GapRead(Corner(65), Span3(20, 85)).told(66))
        repeat(20000) { val q = Make.near(r, r.nextDouble()); if (!q.byEye) { assertEquals("$q", q.answer, q.told(q.truth + q.within)); assertEquals("$q", q.answer, q.told(q.truth - q.within)); assertFalse("$q", q.told(q.truth + q.within + 1) == q.answer)
            // No slip lies so near that a careful reading could be taken for it.
            for ((bug, says) in q.bugAnswers) assertTrue("$q $bug", abs(says.toInt() - q.truth) > q.within) } } }
    /** With the hole on the point nobody has used the plastic edge, whatever number they say. */
    @Test fun theEdgeIsBlamedOnlyWhenItWasUsed() { for (t in LayTool.SIZES) { val e = edgeReading(t.toDouble()).roundToInt(); assertEquals(Bug.EDGE, LayTool(Corner(t)).slip(e)); val q = LayTool(Corner(t), hole = true); assertNull(q.slip(e)); assertFalse("edge" in after(q, e, false)); assertEquals(LayTool(Corner(t)).bugAnswers - Bug.EDGE, q.bugAnswers) } }
    /** An estimate can be good enough for a beginner's eye and still be far off. Then nothing calls it close or good. */
    @Test fun praiseIsEarned() { for (t in 10..170) for (n in 1..180) for (q in listOf(SayIt(Corner(t)), DrawIt(Corner(t), eye = true))) { val w = after(q, n, true); if ("good" in w || "close" in w || "Exactly" in w || "What an eye" in w) { assertTrue("$t, $n: $w", abs(n - t) <= 6); assertTrue("$t, $n: $w", abs(n - t) <= maxOf(2.0, 0.2 * t)) } else assertTrue("$t, $n: $w", abs(n - t) > 2) }; assertTrue(close(47, 45)); assertFalse(close(26, 20)) }
    /** A wrong rule's own answer is always reported as that rule, and shown words never call it right. */
    @Test fun slipsAreNamed() { repeat(6000) { val p = Make.near(r, r.nextDouble()); if (!p.byEye) for ((bug, said) in p.bugAnswers) { val n = said.toInt(); assertEquals("$p", said, p.told(n)); assertTrue("$p $bug", p.slip(n) != null); if (p.bugAnswers.values.count { it == said } == 1) assertEquals(bug, p.slip(n)); val w = after(p, n, false); assertTrue(w, w.isNotBlank() && !w.startsWith("Yes")); assertTrue(w, "${p.truth}" in w) } } }
    @Test fun wordsAreShort() { repeat(6000) { val p = Make.near(r, r.nextDouble()); for (w in listOf(words(p, 1), words(p, 2), words(p, 3), after(p, p.truth, true), after(p, 17, false), sum(p))) { assertTrue(w, w.length <= 120); assertTrue(w, w.split(Regex("[.?!](?= [A-Z])")).size <= 3); assertEquals(w, 0, w.count { it == '\'' } % 2) } } }
    /** The sums shown are true ones. */
    @Test fun sumsAreTrue() { repeat(6000) { val p = Make.near(r, r.nextDouble()); val s = sum(p); if (" = " in s) { val (left, right) = s.replace("°", "").split(" = "); var v = 0; var sign = 1; for (w in left.split(" ")) when (w) { "+" -> sign = 1; "−" -> sign = -1; "×" -> sign = 0; else -> if (sign == 0) v *= w.toInt() else v += sign * w.toInt() }; assertEquals(s, right.toInt(), v); if (p !is ShareCorner || p.missing == null) assertEquals(s, p.truth, v) } } }
    /** A guess that is wider than the whole is laid in from the first arm, so its dashed line lies outside the corner and never comes round into it again. */
    @Test fun wideGuessesStickOut() { val q = ShareCorner(listOf(60, 88), 1); assertEquals(148, q.whole); assertEquals(0, q.guessFrom(208)); assertEquals(60, q.guessFrom(100)); assertEquals(60, q.guessFrom(88)); assertEquals(0, ShareCorner(listOf(60, 88)).guessFrom(20))
        repeat(4000) { val p = Make.near(r, r.nextDouble()); if (p is ShareCorner) for (n in p.bugAnswers.values.map { it.toInt() } + (p.whole + 1) + r.nextInt(1, p.whole + 1)) { val end = p.guessFrom(n) + n; assertTrue("$p says $n", end < 360 && (n <= p.whole || end > p.whole)) } } }
    /** A reading that is taken as right, though not exact, says both numbers; and no other answer is ever told it was close. */
    @Test fun closeIsCalledClose() { val p = LayTool(Corner(47)); assertEquals("You read 46°, and the fan says 47°. That is close enough.", after(p, 46, true)); assertEquals("Yes, 47° fills it.", after(p, 47, true)); assertEquals("You drew 63°. That is as good as 65°.", after(DrawIt(Corner(65)), 63, true)) }
    /** The stories hold only what is known. The question is asked once, under them. */
    @Test fun storiesAreShort() { repeat(8000) { val p = Make.near(r, r.nextDouble()); if (p.corner == null) { val s = story(p); assertTrue(s, s.isNotBlank() && '?' !in s && s.split(Regex("\\.(?= |$)")).count { it.isNotBlank() } <= 2); assertTrue(words(p, 2), words(p, 2).endsWith("?")); val shown = if (p is ShareCorner) p.shown.map { "$it°" } else listOf("${(p as Overlap).a}°", "${p.b}°"); assertTrue(s, shown.all { it in s }); assertFalse("$s gives it away", p is ShareCorner && p.missing != null && p.truth !in p.shown && p.truth != p.whole && Regex("\\b${p.truth}°").containsMatchIn(s)) } } }
    @Test fun turningKeepsTheSize() { for (look in listOf(Look(), Look(tilt = 1.0, noBase = 1.0), Look(upsideDown = 1.0), Look(small = 1.0), Look(thin = 1.0, crowded = 1.0)) + List(200) { Sight.fresh().next(r) }) repeat(20) { val p = Make.near(r, r.nextDouble()); val q = p.sat(look, r); assertEquals(p.answer, q.answer); assertEquals(p.bugAnswers, q.bugAnswers); q.corner?.let { assertTrue(minOf(it.a, it.b) >= 56 && maxOf(it.a, it.b) <= 156); assertTrue(q.turned in 0.0..45.0) } } }

    // ---- the eye

    /** Whoever comes back draws first, and still meets four narrow corners and four wide ones. */
    @Test fun eightCornersDrawnFirst() { repeat(300) { val rs = eyeRounds(r, drawFirst = true) { not -> Real.entries.filter { it !in not }.random(r) }; assertEquals(listOf(true, true, true, false, false, false, false, false), rs.map { it.draw }); assertEquals(8, rs.map { it.c.t }.toSet().size); assertEquals(4, rs.count { it.c.t < 90 }); assertTrue(rs.any { it.real != null }); for (x in rs) x.real?.let { assertTrue(x.c.t in it.range) } } }
    @Test fun habits() { assertEquals("You see narrow corners as 'wider' and wide corners as 'narrower'.", Habit.of(listOf(Seen(30, 40), Seen(150, 135))).say); assertEquals("Your eye does not lean to either side.", Habit.of(listOf(Seen(30, 31), Seen(150, 149))).say); assertEquals(5.0, Habit.of(listOf(Seen(30, 40), Seen(150, 150))).miss, 1e-9); assertEquals("You see wide corners as 'narrower' than they are.", Habit.of(listOf(Seen(30, 30), Seen(150, 135))).say); assertTrue(Habit.of(listOf(Seen(30, 30))).say.isNotBlank()) }
    @Test fun eightCornersForAnEye() { repeat(300) { val rs = eyeRounds(r) { not -> Real.entries.filter { it !in not }.random(r) }; assertEquals(8, rs.size); assertEquals(3, rs.count { it.draw }); assertEquals(8, rs.map { it.c.t }.toSet().size); assertEquals(4, rs.count { it.c.t < 90 }); for (x in rs) x.real?.let { assertTrue("${it.thing} at ${x.c.t}", x.c.t in it.range) } } }
    /** Every thing is a name the learner's worlds really use, so it can be drawn. */
    @Test fun thingsHaveRealNames() { val names = org.navgurukul.geometry.core.learn.World.SHAPES.values.flatten().map { it.name }; for (x in Real.entries) assertTrue(x.thing, x.thing in names) }

    // ---- three people, and the broken piece

    @Test fun threePeopleAndTheirMarks() { repeat(3000) { val s = Make.span(r, true); val by = How.entries.associateWith { Person("x", it).says(s) }; assertEquals(3, by.values.toSet().size); val marks = listOf(0, 1).flatMap { a -> listOf(0, 1).map { Mark3(a, it) } }
        // Each answer can be made with the marks, and two marks of one row always give the corner.
        for (n in by.values) assertTrue(marks.any { workings(s, listOf(it))!!.second == n } || marks.any { a -> marks.any { b -> a != b && workings(s, listOf(a, b))!!.second == n } }); for (row in 0..1) assertEquals(s.t, workings(s, listOf(Mark3(0, row), Mark3(1, row)))!!.second) } }

    /** The way counts, not the number that comes out: every choice of marks is given to the one who used just those, and no other choice gives anybody's number by chance. */
    @Test fun wayAndNumberAgree() { val marks = listOf(0, 1).flatMap { a -> listOf(0, 1).map { Mark3(a, it) } }; val picks = marks.map { listOf(it) } + marks.flatMap { a -> marks.filter { it != a }.map { listOf(a, it) } }
        val all = (10..125 step 5).flatMap { a -> (a + 35..minOf(a + 110, 160) step 5).map { Span3(a, it) } }.filter { Make.clear(it) && Make.lone(it) }; assertTrue("${all.size} spans", all.size > 150)
        for (s in all) for (p in picks) { val n = workings(s, p)!!.second; val by = How.entries.firstOrNull { Person("x", it).says(s) == n }; assertEquals("$s $p", by, wayOf(p)) }; repeat(2000) { assertTrue(Make.three(r) in all) } }
    /** While the tool turns between its stops, the number at one arm is never the corner; so "that is not this corner" and "none of them is the corner" are always true. */
    @Test fun oneArmIsNeverTheCorner() { for (t in 20..110) for (r1 in 5..175 - t) assertTrue(Person("x", How.END).says(Span3(r1, r1 + t)) != t); repeat(3000) { val s = Make.three(r); for (h in listOf(How.END, How.ROWS)) assertTrue(Person("x", h).says(s) != s.t) } }
    /** A tool that turns anticlockwise shows less at an arm that stays: that is what the round arrows promise. */
    @Test fun turningAndReading() { for (a in 0..150 step 7) assertTrue(Tool(20.0).first(20.0 + a + 10) > Tool(25.0).first(20.0 + a + 10)) }
    /** A corner drawn with the broken piece: the right mark and the tempting one are both on it, and no other place for the arm gives the tempting size. */
    @Test fun drawingWithThePiece() { val seen = HashSet<Pair<Int, Int>>(); repeat(3000) { val q = Make.piece(r); val t = q.truth; seen += q.r1 to t; assertTrue(q.r1 >= PIECE_LO && q.r1 + t <= PIECE_HI && t in PIECE_LO..PIECE_HI); assertEquals("${t - q.r1}", q.bugAnswers[Bug.END]); assertEquals(q.r1.toDouble(), q.tool.first(q.c.from), 1e-6); assertEquals(q.r1 + t.toDouble(), q.tool.first(q.c.end), 1e-6)
        for (m in PIECE_LO..PIECE_HI) { val n = abs(m - q.r1); assertEquals("$q at $m", abs(m - t) <= q.within, q.slip(n) == Bug.END); assertEquals(m - q.r1 in t - q.within..t + q.within, q.told(n) == q.answer) } }; assertTrue("$seen", seen.size >= 12) }
    /** A fan without numbers: only whole slats, or a count that starts one slat late, are known slips. */
    @Test fun fanWithoutNumbers() { for (t in listOf(34, 37, 43, 46, 47, 53, 56, 58, 63, 64)) { val q = DrawIt(Corner(t), fan = true); assertEquals(setOf(Bug.TEN, Bug.TENS), q.bugAnswers.keys); assertEquals(Bug.TEN, q.slip(t - 10)); assertEquals(Bug.TENS, q.slip(nearTen(t))); assertNull(q.slip(180 - t)); assertEquals(q.answer, q.told(t + 1)) } }
    /** Folded paper: every number of layers shares 90° out in whole degrees, and every corner on the mat can be filled from the three pieces. */
    @Test fun foldedPaper() { for (n in Layers.SIZES) { assertEquals(90, n * Layers(n).truth); assertTrue("folded in halves and thirds", generateSequence(n) { if (it % 2 == 0) it / 2 else if (it % 3 == 0) it / 3 else null }.last() == 1) }
        fun fills(t: Int): Boolean = t == 0 || listOf(90, 45, 30).any { it <= t && fills(t - it) }
        for (t in listOf(45, 30, 90, 60, 75, 120, 135, 105)) assertTrue("$t", fills(t))
        assertTrue((1..29).none { fills(it) }) }

    // ---- proof

    @Test fun theCrane() { val c = Crane(35, 160, 50); assertEquals(175, c.turned); assertEquals(75, c.between); assertEquals("175", c.all.answer); assertEquals("75", c.gap.answer); assertEquals("110", c.gap.bugAnswers[Bug.END]); repeat(3000) { val k = Crane.make(r); assertTrue(k.turned <= 360 && k.between >= 30 && k.top <= 170 && k.stop > k.start); assertEquals(k.turned, k.all.truth) } }
    @Test fun plasticTriangles() { assertEquals(listOf(15, 30, 45, 60, 75, 105, 120, 135, 150, 180), Plastic.can); assertTrue(Plastic.can.all { it % 15 == 0 }); repeat(500) { val s = Plastic.riddle(r); assertEquals(4, s.toSet().size); assertTrue(15 in s && s.any { it !in Plastic.can }); val q = PlasticAsk(s); assertTrue(q.answer.isNotBlank() && q.bugAnswers[Bug.ADDS] != q.answer) }; assertEquals("15,75,105", PlasticAsk(listOf(15, 75, 100, 105)).answer); assertEquals("75,105", PlasticAsk(listOf(15, 75, 100, 105)).bugAnswers[Bug.ADDS]) }

    // ---- the game

    private val checked = Garden(3, listOf(Band(Kind.CAT, 0, 20), Band(Kind.BED, 20, 85), Band(Kind.WASH, 85, 110), Band(Kind.BED, 110, 155), Band(Kind.PATH, 155, 180)), listOf(15, 25, 30, 40, 50))
    @Test fun theCheckedBoard() { assertEquals(1, checked.ways); assertTrue(checked.pour(listOf(110, 20, 125, 45, null)).won); assertTrue(checked.pour(checked.solve()!!).won)
        // The one who reads only the end mark pours 85° into the first bed and soaks the washing.
        val p = checked.pour(listOf(null, null, 20, 50, null).let { listOf(20, null, 35, 65, null) }); assertEquals(85, p.meant(checked.beds[0])); assertTrue(Kind.WASH in p.spoiled); assertFalse(p.won)
        assertEquals("85° − 20° = 65°", checked.sum(checked.beds[0])); assertEquals("65", checked.ask(checked.beds[0]).answer); assertEquals("85", checked.ask(checked.beds[0]).bugAnswers[Bug.END]) }
    @Test fun whatWaterDoes() { val g = checked; assertEquals("The water ran on and woke 'the cat'.", g.pour(listOf(10, null, null, null, null)).say); assertTrue(g.pour(listOf(null, null, null, null, null)).dry.size == 22); val twice = g.pour(listOf(20, 20, null, null, null)); assertEquals(3, twice.twice.size); val wall = g.pour(listOf(null, null, null, null, 150)); assertEquals(20, wall.over); assertEquals("The water went over 'the wall'.", wall.say); assertTrue("dry" in g.pour(listOf(null, 20, null, 45, null)).say) }
    @Test fun everyGardenIsFair() { for (level in 1..6) repeat(600) { val g = Gardens.make(level, r, { 28.0 }); assertEquals("level $level", 1, g.ways); assertEquals(0, g.bands.first().from % 5); assertTrue(g.nozzles.all { it % 5 == 0 && it >= 15 }); assertEquals(g.nozzles.size, g.nozzles.toSet().size); val s = g.solve()!!; assertTrue(g.pour(s).won)
        assertEquals(g.round, g.bands.sumOf { it.wide }); for ((a, b) in g.bands.sortedBy { it.from }.zipWithNext()) assertTrue("$g", b.from == a.to || g.round == 360)
        for (b in g.beds) { assertEquals(b.wide, g.ask(b).truth.also { assertEquals("${it}", g.ask(b).answer) }); if (g.round == 180) { assertTrue(b.from != 90 && b.to != 90); assertTrue(abs(abs(180 - b.from - b.to) - b.wide) >= 10) } }
        for (b in g.beds) assertTrue(g.sum(b), g.sum(b).endsWith("= ${b.wide}°"))
        if (level == 5) assertTrue(g.nozzles.sorted().zipWithNext().all { (a, b) -> b - a >= 25 }) } }
    /** Marks and sums of a garden whose numbers count from the left. */
    @Test fun leftWall() { repeat(300) { val g = Gardens.make(4, r); assertTrue(g.left); for (b in g.beds) { val q = g.ask(b); assertEquals(b.wide, q.truth); assertEquals(minOf(g.mark(b.from), g.mark(b.to)), q.one.r1) } } }
    /** Any way of placing nozzles wins only when the ground says so, counted here a second time in single degrees. */
    @Test fun wateringIsCountedRight() { repeat(4000) { val level = r.nextInt(1, 7); val g = Gardens.make(level, r); val at = g.nozzles.map { if (r.nextInt(3) == 0) null else 5 * r.nextInt(g.cells) }.let { if (r.nextInt(4) == 0) g.solve()!! else it }; val wet = IntArray(g.round); var over = 0
        at.forEachIndexed { i, s -> if (s != null) for (d in 0 until g.nozzles[i]) { val x = s + d; if (g.round == 360) wet[x % 360]++ else if (x < 180) wet[x]++ else over++ } }
        val fine = over == 0 && wet.indices.all { d -> val bed = g.beds.any { b -> b.has(d + 0.5) }; wet[d] == if (bed) 1 else 0 }; assertEquals(fine, g.pour(at).won) } }
    /** Tapping about does not win: random nozzles at the visible starts of the beds. */
    @Test fun guessingLoses() { var won = 0; val n = 6000; repeat(n) { val g = Gardens.make(3, r); val left = g.nozzles.indices.shuffled(r).toMutableList(); val at = arrayOfNulls<Int>(5); for (b in g.beds) { var p = b.from; while (p < b.to && left.isNotEmpty()) { val i = left.removeAt(0); at[i] = p; p += g.nozzles[i] } }; if (g.pour(at.toList()).won) won++ }; assertTrue("$won of $n", won < n * 0.05) }
    @Test fun ownGardens() { repeat(200) { val (e, ns) = Gardens.start(r); assertEquals(0, Gardens.own(e, ns).ways); assertTrue(e.zipWithNext().all { (a, b) -> b - a >= 10 }); assertTrue(Gardens.canBe(ns)) } }
    @Test fun craneLogsDiffer() { val n = 4000; val logs = List(n) { Crane.make(Random(it)) }; for (b in listOf(30, 40, 50, 60, 70)) assertTrue("$b comes back ${logs.count { it.back == b }} times", logs.count { it.back == b } > n / 12); assertTrue(logs.distinct().size > 60); for (c in logs) { assertEquals(c.top - c.start + c.back, c.turned); assertTrue(c.between in 30..150) } }
    @Test fun aPhoneOnItsLongEdge() { for (side in listOf(90.0, -90.0)) for (lean in -85..85) assertEquals("$side $lean", lean.toDouble(), steep(side - lean), 0.01); assertEquals(78.0, steep(12.0), 0.01) }
}
