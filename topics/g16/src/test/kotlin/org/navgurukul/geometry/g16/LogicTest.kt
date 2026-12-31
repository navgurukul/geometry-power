package org.navgurukul.geometry.g16

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.carries
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.World
import kotlin.math.abs
import kotlin.random.Random

class LogicTest {
    private val rng = Random(16)
    private fun near(a: P, b: P, by: Double = 1e-6) = assertTrue("$a is not $b", (a far b) < by)
    private fun line(): Pair<P, P> { val a = P(rng.nextDouble(-6.0, 6.0), rng.nextDouble(-6.0, 6.0)); return a to a + P.polar(1.0, rng.nextDouble(360.0)) }

    /** The big idea itself: side by side, a slide of twice the gap; crossing, a turn of twice the angle; swapped, the other way; tied, no change. */
    /** Which hand holds the scarf is what the game asks, so its tag stays in sight as long as the dancer does. */
    @Test fun aTagStaysInSight() { val size = Size(720f, 900f); val r = 19f; assertEquals(Offset(701f, 400f), onSheet(Offset(735f, 400f), Offset(690f, 410f), size, r)); assertEquals(Offset(300f, 400f), onSheet(Offset(300f, 400f), Offset(310f, 380f), size, r)); assertEquals(Offset(19f, 881f), onSheet(Offset(-12f, 910f), Offset(5f, 880f), size, r)); assertEquals(Offset(760f, 400f), onSheet(Offset(760f, 400f), Offset(740f, 400f), size, r)) }
    @Test fun twoFlipsAddUp() { repeat(5000) { val (a, b) = line(); val u = b - a; val gap = rng.nextDouble(0.3, 5.0); val f = Move.flip(a, b); val g = Move.flip(a + u.left * gap, b + u.left * gap)
        assertTrue((f then g).same(Move.slide(u.left * (2 * gap)))); assertTrue((g then f).same((f then g).undo())); val push = u.left * rng.nextDouble(-4.0, 4.0); assertTrue("tied", (Move.flip(a + push, b + push) then Move.flip(a + push + u.left * gap, b + push + u.left * gap)).same(f then g))
        val t = rng.nextDouble(3.0, 87.0); val h = Move.flip(a, a + spin(u, P.O, t)); val s = f then h; assertEquals(Move.Way.SPIN, s.way); near(s.centre!!, a); assertEquals(2 * t, s.turn, 1e-6); assertTrue((h then f).same(s.undo())); assertFalse((h then f).same(s))
        val w = rng.nextDouble(360.0); assertTrue((Move.flip(a, a + spin(u, P.O, w)) then Move.flip(a, a + spin(u, P.O, w + t))).same(s)); val square = Move.flip(a, a + u.left); assertTrue((f then square).same(square then f))
        val (c, d) = line(); val three = f then h then Move.flip(c, d); assertTrue("three flips turn her over, always", three.over && three.way in listOf(Move.Way.FLIP, Move.Way.GLIDE)); assertTrue(!(three then f).over) } }

    /** Same shape, same size, anywhere: the building of `always-three` never needs more than three ribbons, and never leaves anyone behind. */
    @Test fun threeAreAlwaysEnough() { val need = HashMap<Int, Int>(); repeat(4000) { i -> val s = Make.shape(rng); val m = when (i % 5) { 0 -> Move.flip(line().first, line().second); 1 -> line().let { Move.glide(it.first, it.second, 3.0) }; 2 -> Move.slide(3, -2); 3 -> Move.spin(line().first, rng.nextDouble(10.0, 350.0)); else -> Move.STAY }; val to = m.apply(s); val ls = Three.lay(s, to)
        val all = ls.map { Move.flip(it.first, it.second) }.total(); s.indices.forEach { near(all.apply(s[it]), to[it], 1e-4) }; assertTrue(ls.size <= 3); assertEquals("the hand says odd or even", m.over, ls.size % 2 == 1); need.merge(ls.size, 1, Int::plus)
        assertTrue("fewest", FewestFlips.flips(m) <= ls.size) }; assertTrue("$need", need.keys.containsAll(listOf(0, 1, 2, 3))) }
    /** No single flip does the work of a slide or a turn, no two do the work of a glide: the counts are the fewest. */
    @Test fun countsAreTheFewest() { repeat(3000) { val (a, b) = line(); val (c, d) = line(); val f = Move.flip(a, b); val g = f then Move.flip(c, d); if (!g.same(Move.STAY)) assertEquals(2, FewestFlips.flips(g)); assertEquals(1, FewestFlips.flips(f)); assertFalse(g.over); val (e, h) = line(); val k = g then Move.flip(e, h); assertTrue(FewestFlips.flips(k) in listOf(1, 3)) } }

    @Test fun theBriefsOwnExamples() {
        val turn = Deck.turn(90); val right = Deck.slide(3, 0); assertEquals("(0, 5)", AfterList(listOf(Deck.slide(4, 0), turn), P(1, 0), true).answer); assertEquals("(4, 1)", say(Deck.end(listOf(turn, Deck.slide(4, 0)), P(1, 0))))
        val q = AfterList(listOf(turn, right), P(2, 0), true); assertEquals("(3, 2)", q.answer); assertEquals("(0, 5)", q.bugAnswers[Bug.OWN]); assertNull("both rules say the same here, so only one is blamed", q.bugAnswers[Bug.ORDER])
        val r = LastSpot(true, listOf(1.0, 4.0), 0.0, true, 0.0); assertEquals("6, right hand", r.answer); assertEquals(mapOf(Bug.GAP to "3, right hand", Bug.ORDER to "−6, right hand", Bug.FLIPS to "6, left hand"), r.bugAnswers)
        val poles = Move.spin(P.O, -90.0) then Move.spin(P(4, 0), 90.0); assertEquals("slide 4 right and 4 down", poles.name())
        assertEquals("slide 8 right", (Move.flip(P(2, 0), P(2, 1)) then Move.flip(P(6, 0), P(6, 1))).name()); assertEquals("8", RoundAgain(45, true, "").answer); assertEquals("16", RoundAgain(45, true, "").bugAnswers[Bug.GAP]); assertEquals("12", RoundAgain(30, true, "").answer); assertEquals("8", RoundAgain(135, false, "").answer)
        assertTrue("flip, turn back in the same order leaves it upside down", Act.after(listOf(Act.FLIP, Act.RIGHT, Act.FLIP, Act.LEFT)).same(Move.spin(P.O, 180.0)))
        // The clear sheet of Prove: sideways then bottom to top; sideways then over the corner-to-corner line.
        val side = Move.flip(P.O, P(0, 1)); assertEquals("half turn", (side then Move.flip(P.O, P(1, 0))).name()); assertEquals("quarter turn clockwise", (side then Move.flip(P.O, P(1, 1))).name())
        // Meena and Tara: 4 right and an upright line, twice 4 apart; a level line, no difference.
        val p = P(-1, 2); val s = Move.slide(4, 0); assertEquals(8.0, (s then side).apply(p) far (side then s).apply(p), 1e-9); val level = Move.flip(P.O, P(1, 0)); assertEquals(0.0, (s then level).apply(p) far (level then s).apply(p), 1e-9) }

    /** Walks round and round by hand until the print lies on the first one again. */
    @Test fun ringsClose() { for (d in Make.TURNS + Make.LONG) { var a = 0; var n = 0; do { a = (a + d) % 360; n++ } while (a != 0); assertEquals("$d", "$n", RoundAgain(d, false, "").answer) }
        for (d in Make.CROSSED) { var at = 7.0; var n = 0; do { at = norm(2 * (if (n % 2 == 0) 0.0 else d.toDouble()) - at); n++ } while (!(n % 2 == 0 && abs(short(at - 7)) < 1e-6)); assertEquals("$d", "$n", RoundAgain(d, true, "").answer) } }

    @Test fun questionsAreFair() { val w = World(); val fams = HashMap<String, Int>(); val seen = HashMap<String, Int>()
        repeat(12000) { i -> val q = Make.near(rng, (i % 101) / 100.0, w); fams.merge(q.family, 1, Int::plus); assertTrue(q.difficulty in 0.0..1.0); for ((b, a) in q.bugAnswers) { seen.merge(b, 1, Int::plus); assertTrue("$b", a != q.answer && a.isNotBlank()) }; check(q) }
        assertEquals("$fams", 9, fams.size); assertEquals("$seen", Bug.ALL.toSet(), seen.keys) }
    @Test fun everyFamilyCanBeMade() { val w = World(); for (f in listOf("last-spot", "one-for-two", "same-either-way", "after-list", "take-back", "fewest-flips", "name-it", "round-again")) repeat(1500) { val q = Make.any(rng, f, w); assertEquals(f, q.family); check(q) }; for (b in Bug.ALL) repeat(200) { assertTrue(b, Make.showing(rng, b, w).shows(b)) } }
    private fun check(q: Quest) { when (q) {
        is LastSpot -> { // The chain on a line or round a peg against real flips of the plane.
            var m = Move.STAY; for (l in q.lines) m = m then if (q.row) Move.flip(P(l, 0), P(l, 1)) else Move.flip(P.O, P.polar(1.0, l)); val end = m.apply(if (q.row) P(q.from, 0) else P.polar(5.0, q.from)); near(end, if (q.row) P(q.all.last(), 0) else P.polar(5.0, q.all.last())); assertEquals(m.over, q.over)
            if (q.row) assertTrue(q.all.all { abs(it) <= 7 }) else assertTrue(q.all.all { it % 30 < 1e-6 }); q.bugAnswers[Bug.GAP]?.let { val v = it.substringBefore(',').removeSuffix("°").replace('−', '-').toDouble(); assertTrue(it, if (q.row) abs(v) <= 7 && v == Math.rint(v) else v % 15 < 1e-6) } }
        is OneForTwo -> { assertTrue(q.answer, !q.truth.over && q.truth.way != Move.Way.STAY); if (q.how == OneForTwo.Kind.SIDE || q.how == OneForTwo.Kind.POLES) assertEquals(Move.Way.SLIDE, q.truth.way) else assertEquals(Move.Way.SPIN, q.truth.way); if (q.how == OneForTwo.Kind.CROSS) { assertEquals(norm(2 * q.much), norm(q.truth.turn), 1e-6); near(q.truth.centre!!, P.O) }
            if (q.truth.way == Move.Way.SPIN) assertEquals("${q.truth.turn}", 0.0, abs(q.truth.turn / 15 - Math.rint(q.truth.turn / 15)), 1e-6) else assertTrue(q.truth.step.let { abs(it.x) <= 8 && abs(it.y) <= 8 }) }
        is Either -> { var met = 0; repeat(20) { val p = P(rng.nextDouble(-6.0, 6.0), rng.nextDouble(-6.0, 6.0)); if ((q.a.move.apply(q.b.move.apply(p)) far q.b.move.apply(q.a.move.apply(p))) < 1e-6) met++ }; assertEquals(if (q.same) 20 else 0, if (met < 3) 0 else met); assertEquals(q.same, (Deck.end(listOf(q.a, q.b), q.from) far Deck.end(listOf(q.b, q.a), q.from)) < 0.1) }
        is AfterList -> { assertTrue(Deck.walk(q.cards, q.from).all { abs(it.x) <= 6 && abs(it.y) <= 6 && it.x == Math.rint(it.x) && it.y == Math.rint(it.y) }); near(q.end, q.cards.map { it.move }.total().apply(q.from)) }
        is TakeBack -> { assertTrue(Act.mends(q.done, q.back.reversed())); q.bugAnswers[Bug.UNDO]?.let { assertFalse(Act.mends(q.done, q.back)) } }
        is FewestFlips -> { assertEquals(1, carries(q.shape, q.to, slack = 1e-3).size); assertTrue((q.shape + q.to).all { abs(it.x) < 6.6 && abs(it.y) < 6.6 }) }
        is NameIt -> { val all = carries(q.shape, q.to, slack = 1e-3); assertEquals("only one move can do it", 1, all.size); assertEquals(q.answer, one(all[0])); near(q.lure.apply(q.shape[0]), q.to[0]); q.bugAnswers[Bug.CORNER]?.let { assertTrue(q.shape.indices.any { i -> (q.lure.apply(q.shape[i]) far q.to[i]) > 0.5 }) } }
        is RoundAgain -> assertTrue(q.answer.toInt() in 2..36)
        is MendIt -> assertTrue(q.board.solves(q.board.mend)) } }

    /** Every floor has exactly one change that mends it, and pushing by the whole miss never does. */
    @Test fun floorsHaveOneMend() { var most = 0; var first = 0; var whole = 0; var picks = 0.0; val kinds = HashMap<String, Int>(); repeat(1500) { i -> val b = Drums.make(rng, 1 + i % 5); most = maxOf(most, Drums.tried); assertEquals("ribbons at level ${1 + i % 5}", listOf(2, 2, 3, 3, 4)[i % 5], b.ribs.size); assertTrue("${Drums.tried} tries at level ${1 + i % 5}", Drums.tried < 900); if (i % 5 == 0) first = maxOf(first, Drums.tried); assertEquals(1, b.changes.count { b.solves(it) }); assertTrue(b.solves(b.mend)); assertTrue(b.changes.contains(b.mend)); picks += 1.0 / b.changes.size
        kinds.merge("${1 + i % 5}${b.mend::class.simpleName}", 1, Int::plus); val miss = b.miss(b.ribs); assertFalse(miss.home); assertTrue(b.miss(b.mend.on(b.ribs)).home); val m = b.mend
        if (m is Change.Push) { assertFalse("a push never changes hand or facing", miss.hand || miss.facing); val r = b.ribs[m.i]; val far = if (r.lie.slanted) abs(r.steps(m.k)) * Math.sqrt(2.0) / 2 else abs(r.steps(m.k)); assertEquals("she misses by twice the push", 2 * far, miss.by.len, 1e-6); assertFalse(b.solves(Change.Push(m.i, 2 * m.k, m.slanted))); whole++ }
        if (m is Change.Take) assertTrue(miss.hand); if (m is Change.Swap) assertFalse(miss.hand)
        // The spots by whole numbers alone, without Move.
        var p = b.leader; var over = false; var way = b.facing; for (r in b.ribs) { p = when (r.lie) { Lie.UPRIGHT -> P(r.c - p.x, p.y); Lie.LEVEL -> P(p.x, r.c - p.y); Lie.RISING -> P(p.y - r.c, p.x + r.c); Lie.FALLING -> P(r.c - p.y, r.c - p.x) }; over = !over; way = 2 * r.way.dir - way }
        val last = b.row().last(); near(last.apply(P.O), p); assertEquals(over, last.over); assertEquals(0.0, abs(short(last.facing() - way)), 1e-6) }
        println("SAY floors: most tries $most (first floors $first), chance of a random change ${picks / 1500}, $kinds"); assertTrue(whole > 500); assertTrue("random changes rarely win: ${picks / 1500}", picks / 1500 < 0.09) }
    @Test fun theCheckedFloor() { val b = Drums.CHECKED; assertEquals(listOf(P(0, 5), P(-2, 5), P(5, -2), P(-1, -2)), b.row().map { it.apply(P.O) }.map { P(Math.rint(it.x) + 0.0, Math.rint(it.y) + 0.0) }); near(b.miss(b.ribs).by, P(0, 4)); assertEquals(1, b.changes.count { b.solves(it) }); near(b.miss(Change.Push(0, 8).on(b.ribs)).by, P(0, -4)) }
    @Test fun spoiledFloors() { repeat(400) { val b = Drums.spoil(rng); assertTrue(b.miss(b.ribs).home); val swaps = b.changes.filterIsInstance<Change.Swap>(); assertTrue(swaps.any { Drums.mendingPush(it.on(b.ribs), b.goal) == null }); assertTrue(swaps.any { Drums.mendingPush(it.on(b.ribs), b.goal) != null }); for (c in b.changes) { val rs = c.on(b.ribs); val p = Drums.mendingPush(rs, b.goal); if (p != null) assertTrue(Drums.total(p.on(rs)).same(b.goal)); if (c is Change.Take) assertNull("one ribbon fewer: the hand is wrong for ever", p); if (c is Change.Push) assertNotNull(p) } } }

    /** Never more than three taps with Turn and Flip. */
    @Test fun photosMendInThree() { val tools = listOf(Act.RIGHT, Act.FLIP); val all = HashSet<Int>(); for (a in Act.entries) for (b in Act.entries) for (c in Act.entries) { val n = Act.fewest(Act.after(listOf(a, b, c)), tools)!!; all += n.size; assertTrue(n.size <= 3); assertTrue(Act.mends(listOf(a, b, c), n)) }; assertEquals(setOf(0, 1, 2, 3), all) }
    /** Two different points of a page fix a move: A alone never does. */
    @Test fun oneCornerIsNotEnough() { repeat(1000) { val s = Make.shape(rng); val t = Move.spin(P(1, 2), rng.nextDouble(20.0, 340.0)); val to = t.apply(s); val slide = Move.slide(to[0] - s[0]); near(slide.apply(s[0]), to[0]); assertTrue((slide.apply(s[1]) far to[1]) > 0.1); val o = meet(mid(s[0], to[0]), mid(s[0], to[0]) + (to[0] - s[0]).left, mid(s[1], to[1]), mid(s[1], to[1]) + (to[1] - s[1]).left); if (o != null && (s[0] far to[0]) > 0.1 && (s[1] far to[1]) > 0.1 && abs(short((to[1] - s[1]).dir * 2 - (to[0] - s[0]).dir * 2)) > 8) near(o, P(1, 2), 1e-4) } }

    @Test fun `a drawn path is read as what it is, however shaky`() { val rng = Random(5); var unread = 0; var n = 0
        for (crossed in listOf(false, true)) for (k in Way.STEPS.indices) for (sw in listOf(false, true)) { val d = Dance.make(crossed, 37.0, k, sw && crossed); val o = d.options.map { it.second }
            for (i in o.indices) for (j in 0 until i) assertTrue("paths $i and $j of dance $k (crossed $crossed) look alike: ${Way.off(o[i], o[j])}", Way.off(o[i], o[j]) > 0.45)
            for (i in o.indices) repeat(40) { val big = rng.nextDouble(0.6, 1.5); val hand = Way.resample(o[i], rng.nextInt(9, 60)).map { it * big + P(rng.nextDouble(-0.13, 0.13), rng.nextDouble(-0.13, 0.13)) }; n++; val r = Way.read(hand, o); if (r == null) unread++ else assertEquals("dance $k crossed $crossed path $i", i, r) } }
        assertTrue("$unread of $n not read", unread < n / 20); assertEquals(null, Way.read(listOf(P(0, 0), P(0.1, 0), P(0.1, 0.1), P(0, 0.1)), Dance.make(false, 0.0, 0, false).options.map { it.second })) }
    @Test fun `the dance keeps its promises`() { for (k in Way.STEPS.indices) { val a = Dance.make(false, 20.0, k, false); val by = a.all[2][0] - a.path[0]; for (i in a.path.indices) assertTrue((a.all[2][i] far a.path[i] + by) < 1e-6)
        for (sw in listOf(false, true)) { val c = Dance.make(true, 20.0, k, sw); assertEquals(if (sw) -90.0 else 90.0, c.total.turn, 1e-6); for (p in c.all.flatten()) assertTrue("$p", p.len < 5.6) } } }

    /** What the field says about two cards is the real reason, for every pair of cards that any part of the topic can deal. */
    @Test fun `why they meet and why they part`() { val seen = HashSet<String>(); repeat(6000) { i -> val (a, b) = Make.cards(rng, i % 6); val m = Deck.swaps(a, b); val f = listOf(a, b).firstOrNull { it.how == How.FLIP }; val s = listOf(a, b).firstOrNull { it.how == How.SLIDE }; val t = listOf(a, b).firstOrNull { it.how == How.TURN }; seen += "${setOf(a.how, b.how)}$m"
        if (m) { val why = whyMeet(a, b); if (a.how == How.TURN && b.how == How.TURN) assertEquals(why, a.pole, b.pole); if (f != null && s != null) assertTrue(why, if (f.level) s.by.y == 0.0 else s.by.x == 0.0); if (f != null && t != null) assertTrue(why, abs(t.anti) == 180.0 && abs(f.move.apply(t.pole!!) far t.pole) < 1e-9); assertFalse("a slide and a turn never swap", s != null && t != null) }
        else { val why = whyPart(a, b); if (a.how == How.TURN && b.how == How.TURN) assertTrue(why, a.pole != b.pole); if (f != null && s != null) assertTrue(why, if (f.level) s.by.y != 0.0 else s.by.x != 0.0); if (f != null && t != null) assertTrue(why, abs(t.anti) == 90.0); assertFalse("two slides always swap", a.how == How.SLIDE && b.how == How.SLIDE) } }; assertTrue("$seen", seen.size >= 7) }
    /** The arrows on the keys agree with where the ribbon goes on the screen, however the floor lies; and the gap's arrow and the slide's arrow never lie on each other. */
    @Test fun `keys point where things go`() { for (turn in 0 until 360 step 7) for (x in listOf(-6.0, 0.0, 5.0)) { val f = Floor16(turn.toDouble(), at = P(x, 0.4)); val (back, on) = f.keys(); val u = turnedBy(P(1, 0), f.turn); val way = mapOf(Icon.LEFT to P(-1, 0), Icon.RIGHT to P(1, 0), Icon.UP to P(0, 1), Icon.DOWN to P(0, -1)); assertTrue("$turn", (way.getValue(on) dot u) > 0.7); assertTrue("$turn", (way.getValue(back) dot u) < -0.7)
        for (ruled in listOf(false, true)) { f.ruled = ruled; val (a, _) = f.gapEnds(); val (c, d) = f.slideEnds(); val v = turnedBy(P(0, 1), f.turn); assertTrue(((a - c) dot v).let { abs(it) } > 3.5); assertEquals(f.last - x, (d - c) dot u, 1e-6) } } }
    @Test fun `a chalk mark counts only when it is on the right side`() { for (push in listOf(1.0, 1.5)) for (k in -12..12) { val far = k / 2.0; assertEquals("$far for $push", abs(far - 2 * push) < 0.6 && abs(far - 2 * push) < abs(far - push) - 1e-9, chalked(far, push)) }; assertFalse(chalked(-3.0, 1.5)); assertFalse(chalked(1.0, 1.0)); assertTrue(chalked(2.0, 1.0)) }
    /** Two cards of one pair are never the same card, or "the other order" would mean nothing. */
    @Test fun `no pair is one card twice`() { repeat(6000) { val (a, b) = Make.cards(rng, it % 6); assertTrue("$a, $b", a.text != b.text) } }
    /** The hint about a turn names the thing that the card after the turn names, and that card is one the turn matters for. */
    @Test fun `what stands still is what the card names`() { repeat(3000) { val q = Make.after(rng, 2 + it % 2, turnFirst = it % 3 != 0, flip = it % 5 == 0, grid = true); val (way, what) = landmark(q.cards); assertTrue(way, q.cards.any { c -> c.text.endsWith(way) } && what in listOf("gate", "tree") && way.endsWith(what)); if (q.bugAnswers[Bug.OWN] != null) assertTrue("${q.cards}: $way", q.cards.indices.any { i -> q.cards[i].text.endsWith(way) && q.cards.take(i).any { c -> c.how == How.TURN } }); assertTrue(stands(q.cards).endsWith("The $what stands still.")) } }
    /** What the app says about a wrong undo tap is so: the tap it names is there, or is undone already. */
    @Test fun `a strange undo is named truly`() { for (a in Act.entries) for (b in Act.entries) for (c in Act.entries) { val done = listOf(a, b, c); if (done.toSet().size < 3) continue; for (left in 1..3) { assertTrue(cards(done).size >= 2); for (p in cards(done)) { if (done.take(left).any { it.undo == p }) continue; val s = strange(p, done, left); if ("was tapped" in s) assertTrue(s, p in done.take(left) && p.undo != p) else { val named = Act.entries.first { "'${it.says}' is undone" in s }; assertTrue("$done $left: $s", named in done.drop(left) && named !in done.take(left)) } } } } }
    /** The hints of the game, over many floors: twice as far for upright and level ribbons, up or down and across for slanted ones, and no small push where they say so. */
    @Test fun `hints of the game are so`() { val seen = HashSet<String>(); repeat(1200) { i -> val b = Drums.make(rng, 1 + i % 5); fun last(rs: List<Rib>): P { return (b.stand then Drums.total(rs)).apply(P.O) }
        b.ribs.forEachIndexed { j, r -> val by = last(b.ribs.mapIndexed { k, q -> if (k == j) q.pushed(if (q.lie.slanted) 1 else 2) else q }) - last(b.ribs); if (r.lie.slanted) { assertEquals(1.0, abs(by.x), 1e-6); assertEquals(1.0, abs(by.y), 1e-6) } else { assertEquals(2.0, by.len, 1e-6); assertTrue(abs(by.x) < 1e-6 || abs(by.y) < 1e-6) } }
        val h = hintFor(Gig(b), 1); seen += h; if ("No small push" in h) { assertTrue(b.mend is Change.Swap); assertTrue(b.changes.none { it is Change.Push && b.solves(it) }) }; if ("slanted" in h) assertTrue(b.ribs[(b.mend as Change.Push).i].lie.slanted); if ("upright or level" in h) assertFalse(b.ribs[(b.mend as Change.Push).i].lie.slanted)
        (b.mend as? Change.Push)?.let { c -> val s = pushedSo(c, b); val d = last(c.on(b.ribs)) - last(b.ribs); for (v in listOf(d.x, d.y)) if (abs(v) > 0.1) assertTrue(s, "moved" in s && num(abs(v)) in s.substringAfter("moved")); assertTrue(s, ("slanted" in s) == b.ribs[c.i].lie.slanted) } }; assertTrue("$seen", seen.size >= 4) }

    /** The repairs say "always" and "however": so they must hold from every start, for every turn, for every distance of the pins. */
    @Test fun `what the repairs show is so`() { for (n in 2..3) for (d in listOf(90, -90)) { val cs = listOf(Deck.slide(n, 0), Deck.turn(d)); repeat(200) { val p = P(rng.nextInt(-9, 10), rng.nextInt(-9, 10)); assertEquals(n * Math.sqrt(2.0), Deck.end(cs, p) far Deck.end(cs.reversed(), p), 1e-6); val both = listOf(cs[0], Deck.slide(0, 3)); near(Deck.end(both, p), Deck.end(both.reversed(), p)) } }
        for (d in listOf(90, 180, -90)) { val w = Deck.walk(listOf(Deck.turn(d), Deck.slide(3, 0)), P(2, -1)); near(w[2] - w[1], P(3, 0)); assertTrue(w.all { abs(it.x) <= 6 && abs(it.y) <= 6 }) }
        for (q in 0..3) for (far in 0..8) { val c = spin(P(far / 2.0, 0), P.O, 90.0 * q); val m = Move.spin(P.O, -90.0) then Move.spin(c, 90.0); if (far == 0) assertTrue(m.same(Move.STAY)) else { assertEquals(Move.Way.SLIDE, m.way); assertEquals(far / 2.0 * Math.sqrt(2.0), m.step.len, 1e-6) } } }
    /** The far-away tasks: a sheet turned over twice, a tile flipped again and again, a stencil. */
    @Test fun `far from the dance floor`() { for ((line, turn) in listOf(0.0 to 180.0, 45.0 to -90.0, 135.0 to 90.0)) { val s = Sheet16("", line); assertEquals(turn, short(s.turn).let { if (it == -180.0) 180.0 else it }, 1e-9); assertTrue(s.moves.total().same(Move.spin(P.O, turn))); assertTrue(abs(s.once) < abs(turn) + 1e-9 && abs(abs(s.once) * 2 - abs(turn)) < 1e-9) }
        repeat(3000) { val n = rng.nextInt(1, 9); val all = List(n) { line().let { (a, b) -> Move.flip(a, b) } }.total(); if (n % 2 == 1) assertFalse("an odd number of flips never brings it home", all.same(Move.STAY)); val (a, b) = line(); val one = List(n) { Move.flip(a, b) }.total(); assertEquals(n % 2 == 0, one.same(Move.STAY)) }
        for (d in 3..6) repeat(50) { val p = P(rng.nextDouble(-5.0, 5.0), rng.nextDouble(-5.0, 5.0)); val s = Move.slide(P(d, 0)); val x = rng.nextDouble(-3.0, 3.0); val up = Move.flip(P(x, 0), P(x, 1)); val level = Move.flip(P(0, x), P(1, x)); assertEquals(2.0 * d, (s then up).apply(p) far (up then s).apply(p), 1e-6); near((s then level).apply(p), (level then s).apply(p)) } }
    /** After a push the game says how far she moved. */
    @Test fun `the mended floor is told truly`() { repeat(400) { val b = Drums.make(rng, 1 + it % 5); val c = b.mend; if (c is Change.Push) { val s = abs(b.ribs[c.i].steps(c.k)); val d = (b.stand then b.goal).apply(P.O) - (b.stand then Drums.total(b.ribs)).apply(P.O); assertEquals(if (b.ribs[c.i].lie.slanted) s * Math.sqrt(2.0) else 2 * s, d.len, 1e-6); val say = whyMend(c, b); for (v in listOf(d.x, d.y)) if (abs(v) > 0.1) assertTrue("$say $d", num(abs(v)) in say) } } }
}
