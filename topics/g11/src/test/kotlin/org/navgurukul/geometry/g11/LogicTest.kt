package org.navgurukul.geometry.g11

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.Fact
import org.navgurukul.geometry.core.geo.Figure
import org.navgurukul.geometry.core.geo.Judged
import org.navgurukul.geometry.core.geo.Kind
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.Reasoner
import org.navgurukul.geometry.core.geo.convex
import org.navgurukul.geometry.core.geo.kinds
import org.navgurukul.geometry.core.geo.make
import org.navgurukul.geometry.core.geo.traits
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class LogicTest {
    private val four = NAMES.toSet()
    private fun cross(p: Double, r: Double, s: Double, t: Double): List<P> { val u = P(cos(t), -sin(t)); return listOf(P(-p, 0.0), u * r, P(1 - p, 0.0), u * -s) }

    @Test fun thereAre43SortsAndEveryExampleIsOfItsSort() {
        assertEquals(43, SORTS.size); assertEquals(43, SORTS.map { it.bits }.toSet().size)
        for (s in SORTS) for (q in s.shapes) { assertTrue(convex(q)); assertEquals("loosely, $s", s.bits, vows(q, 1e-3)); assertEquals(s.bits, vows(q, 1e-9))
            assertEquals("$s", s.names, kinds(q).filter { it in four }.toSet()); assertEquals(s.names, named(vows(q)))
            val t = traits(q); assertEquals(s keeps Vow.HALVED, t.diagonalsHalved); assertEquals(s keeps Vow.SAME, t.equalDiagonals); assertEquals(s keeps Vow.SQUARE_ON, t.diagonalsSquareOn); assertEquals(s keeps Vow.ONE_SQUARE, t.squareCorners.isNotEmpty()) }
    }
    /** Shapes with one to four things forced by hand, and shapes on a 9 by 9 grid: none is of a 44th sort. */
    @Test fun noOtherSortTurnsUp() { val r = Random(5); val known = SORTS.map { it.bits }.toSet(); val met = HashSet<Int>()
        repeat(200_000) { val p = if (r.nextInt(3) == 0) 0.5 else 0.1 + 0.8 * r.nextDouble(); val t = if (r.nextInt(3) == 0) PI / 2 else 0.4 + 2.3 * r.nextDouble(); val len = if (r.nextInt(3) == 0) 1.0 else 0.4 + 1.8 * r.nextDouble(); val cut = when (r.nextInt(4)) { 0 -> 0.5; 1 -> p; 2 -> 1 - p; else -> 0.1 + 0.8 * r.nextDouble() }
            val q = cross(p, len * cut, len * (1 - cut), t); val b = vows(q, 1e-9); if (b == vows(q, 1e-3)) { assertTrue("a new sort: ${Integer.toBinaryString(b)}", b in known); met += b } }
        val seen = HashSet<Int>(); repeat(150_000) { val q = List(4) { P(r.nextInt(9), r.nextInt(9)) }; if (convex(q)) { val b = vows(q, 1e-9); assertTrue("a new sort on the grid: ${Integer.toBinaryString(b)}", b in known); met += b; seen += b } }
        assertTrue("met only ${met.size}", met.size > 25) }
    @Test fun namesAreAsInMathematics() { val r = Random(2)
        for (k in NAMES) repeat(200) { val q = make(k, r); assertEquals("$k", k.names.filter { it in four }.toSet(), named(vows(q))) }
        for (k in NAMES) assertTrue(k.vow.isNotBlank() && k.many.endsWith("s")) }

    @Test fun sticksEarnTheNamesTheirThreadHas() { val r = Random(3); var kites = 0; var traps = 0; var plain = 0
        repeat(20_000) { val s = Sticks(reach = 90 + 190 * r.nextDouble(), turn = 10 + 160 * r.nextDouble(), gold = if (r.nextInt(3) == 0) 0.5 else r.nextDouble(), red = if (r.nextInt(3) == 0) 0.5 else r.nextDouble()).held().settled()
            val q = s.tips; assertTrue("$s", convex(q)); assertEquals("$s", kinds(q, 0.002).filter { it in four }.toSet(), s.names); assertEquals("$s", named(vows(q, 1e-7)), s.names)
            assertTrue("off the paper: $s", q.all { it.len < 140.01 }); if (top(s.names) == Kind.KITE) kites++; if (top(s.names) == Kind.TRAPEZIUM) traps++; if (s.names.size == 1) plain++ }
        assertTrue("$kites $traps $plain", kites > 50 && traps > 50 && plain > 50) }

    @Test fun pegsHoldWhatTheBriefCounted() {
        val rect = Pegs.every(Kind.RECTANGLE); assertEquals(130, rect.size); assertEquals(50, rect.count { Pegs.look(it) < 2 }); assertEquals(80, rect.count { Pegs.look(it) >= 2 }); assertEquals(10, rect.count { Pegs.look(it) == 3 })
        val all = Pegs.loops { _, _, _, _, _, _, _, _ -> true }; val zub = all.filter { Pegs.square(it).size >= 2 }; assertEquals(1080, zub.count { Kind.RECTANGLE !in Pegs.names(it) }); assertTrue(rect.all { Pegs.square(it).size == 4 })
        for (q in all) { val n = Pegs.names(q); val real = kinds(q.map { it.p }, 1e-6).filter { it in four }.toSet(); assertEquals("$q", real, n) }
        assertTrue(Pegs.twins(rect[0], rect[0].drop(1) + rect[0][0])) }

    @Test fun theProblemsTellTheTruth() { val r = Random(9); val count = HashMap<String, Int>()
        for (f in 0..6) repeat(1500) { val p = Makes.one(r, f); assertTrue(p.difficulty in 0.0..1.0); assertTrue(p.bugAnswers.none { it.value == p.answer }); assertTrue(Bug.ALL.containsAll(p.bugAnswers.keys)); for (b in p.bugAnswers.keys) count.merge("${p.family} $b", 1, Int::plus)
            when (p) {
                is TrueNames -> { assertTrue(p.kind in p.offered && p.offered.size in 4..5); p.ps?.let { assertEquals(p.kind.names.filter { it in four }.toSet(), named(vows(it))) }; assertEquals("words ${p.words} for ${p.kind}", p.kind.names.filter { it in four }.toSet(), fits(p.words).map { it.names }.reduce { a, b -> a intersect b }) }
                is EverySome -> { if (p.a != null && p.a in p.b.names) { assertEquals("every", p.answer); assertTrue(p.no.isEmpty()) }; if (p.answer == "some") assertTrue(p.yes.isNotEmpty() && p.no.isNotEmpty()); if (p.answer == "never") { assertNull(p.a); assertTrue(p.yes.isEmpty()) } }
                is ReadSticks -> { val k = named(vows(p.tips)); assertEquals("$p", top(k), p.kind); assertTrue(convex(p.tips)) }
                is MustIt -> { assertTrue(p.sorts.isNotEmpty()); val yes = p.sorts.count { p.kind in it.names }; assertEquals(if (yes == p.sorts.size) "must" else if (yes > 0) "might" else "can't", p.answer) }
                is OneMore -> { assertTrue(p.right.isNotEmpty() && p.right.size < p.offered.size && p.right.size <= 4 && p.offered.size <= 5); for (v in p.offered) if (v !in p.right) assertTrue(fits(listOf(v)).filter { p.from in it.names }.any { p.to !in it.names }) }
                is BothNames -> assertTrue(p.kind.names.containsAll(setOf(p.a, p.b)))
                is MakeOne -> assertEquals(p.ways.isEmpty(), p.answer == "none") } }
        for (b in Bug.ALL) assertTrue("nothing shows $b", count.keys.any { it.endsWith(" $b") }) }
    /** What the brief says of single promises. */
    @Test fun oneMoreWord() { val P = Kind.PARALLELOGRAM
        for (v in listOf(Vow.ONE_SQUARE, Vow.SAME)) assertTrue(OneMore.works(P, Kind.RECTANGLE, v)); for (v in listOf(Vow.NEIGHBOURS, Vow.SQUARE_ON)) assertTrue(OneMore.works(P, Kind.RHOMBUS, v)); assertFalse(OneMore.works(P, Kind.RECTANGLE, Vow.OPPOSITE))
        assertEquals(Kind.SQUARE, top(BothNames.shared(Kind.KITE, Kind.RECTANGLE))); assertEquals(Kind.RHOMBUS, top(BothNames.shared(Kind.KITE, P))); assertEquals(Kind.RHOMBUS, top(BothNames.shared(Kind.KITE, Kind.TRAPEZIUM)))
        assertEquals("might", must(Kind.SQUARE, listOf(Vow.EVEN))); assertEquals("must", must(Kind.SQUARE, listOf(Vow.EVEN), among = believed(Bug.EVEN))); assertEquals("might", must(Kind.RECTANGLE, listOf(Vow.SAME))); assertEquals("might", must(Kind.RHOMBUS, listOf(Vow.SQUARE_ON))); assertEquals("might", must(Kind.SQUARE, listOf(Vow.SAME, Vow.SQUARE_ON))) }
    /** "Just one square corner" never fits anything with two parallel sides: tried on many right-angled ones, made by hand. */
    @Test fun justOneSquareCorner() { assertEquals("some", EverySome.truth(Kind.KITE, null)); for (k in listOf(Kind.TRAPEZIUM, Kind.PARALLELOGRAM, Kind.RECTANGLE, Kind.RHOMBUS, Kind.SQUARE)) assertEquals("never", EverySome.truth(k, null))
        val r = Random(4); repeat(20_000) { val h = 1 + r.nextDouble() * 5; val a = 1 + r.nextDouble() * 6; val x = if (r.nextInt(3) == 0) 0.0 else r.nextDouble() * 6 - 3; val b = 1 + r.nextDouble() * 6; assertTrue(squares(listOf(P.O, P(a, 0.0), P(x + b, h), P(x, h))) != 1) } }

    @Test fun theLane() { val board = Lane(listOf(Vow.HALVED, Vow.SAME, Vow.SQUARE_ON, Vow.EVEN, Vow.BOX)); assertEquals(8, board.size); assertTrue(board.fair)
        assertEquals(listOf(0), board.best(board.full)); val a = board.after(board.full, 0); assertEquals(4, Integer.bitCount(a)); val b = board.after(a, 1); assertEquals(2, Integer.bitCount(b)); assertEquals(0, board.falls(b, 4)); assertEquals(1, Integer.bitCount(board.after(b, 2)))
        var n = 0; var tested = 0; var fooled = 0; val vs = Vow.entries; val r = Random(1); var wins = 0; var games = 0
        for (i in vs.indices) for (j in i + 1 until 12) for (k in j + 1 until 12) for (l in k + 1 until 12) for (m in l + 1 until 12) { val x = Lane(listOf(vs[i], vs[j], vs[k], vs[l], vs[m])); if (!x.fair) continue; n++
            // Anyone who knows can win, against anything; random words seldom do.
            for (sure in listOf(true, false)) { var left = x.full; var mine = true; var over = false; var won = false
                while (!over) { val use = x.useful(left); if (use.isEmpty()) { won = !mine; over = true } else { val w = if (!mine) x.ella(left, r)!! else if (sure) x.best(left).random(r) else x.words.indices.random(r); if (x.falls(left, w) == 0) { won = false; over = true } else { left = x.after(left, w); mine = !mine } } }
                if (sure) assertTrue(won) else { games++; if (won) wins++ } }
            val f = x.fooled(Bug.EVEN); if (f != null) { tested++; if (f !in x.best(x.full).map { x.words[it] }) fooled++ } }
        assertEquals(384, n); assertTrue("$wins of $games", wins < games * 0.2); assertTrue("$tested", tested > 20); assertEquals(tested, fooled) }
    @Test fun dealtLanesAreFair() { val r = Random(8); for (n in 4..7) repeat(40) { val l = Lane.deal(n, r); assertEquals(n, l.words.size); assertTrue(l.fair) }; repeat(20) { val l = Lane.deal(5, r, open = true); assertTrue(l.size <= 12 && l.row(l.full) >= 3) } }

    @Test fun loopholesKeepEveryWord() { val r = Random(6); for (k in NAMES.drop(1)) for (a in Vow.entries) for (b in Vow.entries) { val w = setOf(a, b); val s = loophole(w, k, r); if (s == null) assertTrue(fits(w).all { k in it.names }) else { assertTrue(s keeps w); assertFalse(k in s.names) } } }
    /** Equal sticks cut in half make four square corners: the app's own reasoner agrees, by the route the way in walks. */
    @Test fun whyTheCornersAreSquare() { val fig = Figure.of("ABCD", P(-3, 0), P(1, -2.8284271247461903), P(3, 0), P(-1, 2.8284271247461903)).free("M", P.O).join("AM").join("MC").join("BM").join("MD")
        val given = listOf("M mid AC", "M mid BD", "MA = MB", "MB = MC").map { Fact.read(it)!! }; val r = Reasoner(given, fig); val seen = ArrayList(given)
        for (t in listOf("∠MAB = ∠MBA", "∠MBC = ∠MCB")) { val f = Fact.read(t)!!; assertTrue(t, r.check(f, null, seen) is Judged.Right || r.follows(f)); seen += f }
        assertNotNull(Fact.read("∠ABC = 90")); assertTrue(r.follows(Fact.read("∠ABC = 90")!!)) }

    /** Whole games: someone who plays well always wins from level 2 up, and every game ends. */
    @Test fun matchesEndAndCanBeWon() { val r = Random(9); for (level in 1..7) { var wins = 0; var lost = 0; repeat(60) { val m = Match.deal(level, r); if (m.turn == Turn.WHO) m.first(m.lane.wins(m.lane.full)); var n = 0
        while (m.turn != Turn.OVER) { assertTrue(n++ < 40); when (m.turn) { Turn.ME -> { val left = m.left; val l = m.lane; m.mine(if (level == 1) l.useful(left).maxBy { l.row(l.after(left, it)) } else l.best(left).firstOrNull() ?: l.useful(left).first()) }; Turn.ELLA -> { val seen = m.left; m.hers(); if (level != 6) assertTrue(m.left != seen) }; Turn.DOUBT -> if (m.bluff) m.doubt() else m.believe(); else -> error("") } }
        if (m.won) wins++; if (!m.won && m.slip == null) lost++ }; assertEquals("level $level", 60, wins)
        // Someone who says anything at all: the game must still end, and what was lost can be taken back.
        repeat(80) { val m = Match.deal(level, r); if (m.turn == Turn.WHO) m.first(r.nextBoolean()); var n = 0; while (m.turn != Turn.OVER) { assertTrue(n++ < 40); when (m.turn) { Turn.ME -> m.mine(m.lane.words.indices.filter { w -> m.said.none { it.second == w } }.random(r)); Turn.ELLA -> m.hers(); Turn.DOUBT -> if (r.nextBoolean()) m.doubt() else m.believe(); else -> error("") } }
            if (m.idle) assertTrue(m.slip != null); if (m.slip != null && !m.won) { val (b, _) = m.slip!!; m.back(); assertEquals(b, m.left); assertEquals(Turn.ME, m.turn); assertTrue(m.lane.useful(b).isNotEmpty()) } } } }

    /** The number that the proof tells: zubs on the board that are no rectangle. */
    @Test fun zubsAreCounted() { val all = Pegs.loops { _, _, _, _, _, _, _, _ -> true }; val zubs = all.filter(::zub); assertEquals(ZUBS, zubs.count { Kind.RECTANGLE !in Pegs.names(it) }); assertTrue(Pegs.every(Kind.SQUARE).all(::zub)); assertEquals(130, zubs.count { Kind.RECTANGLE in Pegs.names(it) }) }
    /** Every two lengths a tape can take between the eight nails: what the app says of them is what a tape in whole centimetres shows, on a straight frame and on each leaning one. */
    @Test fun whatTwoLengthsTell() { val straight = Frame(0.0); assertTrue(straight.box); assertEquals(219 to 219, straight.diagonals); val bent = Frame.LEANS.map { Frame(it) }; assertTrue(bent.none { it.box }); val all = (0..7).flatMap { a -> (0 until a).map { a to it } }; val n = HashMap<Frame.Pair2, Int>()
        fun Frame.cm(p: Pair<Int, Int>) = cm(p.first, p.second)
        for (p in all) for (q in all) if (p != q) { val t = Frame.tells(p, q); assertEquals(t, Frame.tells(q, p)); n.merge(t, 1, Int::plus); val m = "$p $q $t"
            when (t) { Frame.Pair2.TELLS -> { assertEquals(m, straight.cm(p), straight.cm(q)); for (f in bent) assertTrue(m, f.cm(p) != f.cm(q)) }; Frame.Pair2.ALWAYS -> for (f in bent + straight) assertEquals(m, f.cm(p), f.cm(q))
                Frame.Pair2.FIXED -> for (f in bent) { assertEquals(m, straight.cm(p), f.cm(p)); assertEquals(m, straight.cm(q), f.cm(q)) }; Frame.Pair2.LONE -> { assertTrue(m, straight.cm(p) != straight.cm(q)); assertTrue(m, bent.any { it.cm(p) != straight.cm(p) || it.cm(q) != straight.cm(q) }) } } }
        assertEquals(Frame.Pair2.TELLS, Frame.tells(0 to 2, 1 to 3)); assertEquals("mirrored lengths tell it too", Frame.Pair2.TELLS, Frame.tells(0 to 5, 1 to 7)); assertEquals(4, n.size); println("tape: $n of ${all.size * (all.size - 1)}") }

    /** The claims in the proof, tried on every shape the board of pegs can hold: those said to hold do, and those said to break have a shape that breaks them. */
    @Test fun claimsAreTrueOrBreak() { val all = Pegs.loops { _, _, _, _, _, _, _, _ -> true }.filter(Pegs::convex); assertEquals(Claim.ALL.size, Claim.ALL.map { it.say }.toSet().size)
        for (c in Claim.ALL) { val on = all.filter { c.about(it) }; assertTrue(c.say, on.size > 5); assertEquals(c.say, c.holds, on.none { c.breaks(it) }); assertTrue(c.bugs.values.none { it == c.answer }); if (c.holds) assertTrue(c.say, Bug.EXCLUDE in c.bugs) else assertTrue(c.say, c.bugs.values.all { it == Claim.HOLDS } && c.bugs.isNotEmpty()) } }
    @Test fun claimsAreDealtFairly() { val r = Random(7); val pool = (Pegs.every(Kind.TRAPEZIUM) + Pegs.every(Kind.KITE)).toSet()
        for (c in Claim.ALL) repeat(60) { val four = Claim.deal(c, r); assertEquals(4, four.size); assertEquals(c.say, if (c.holds) 0 else 1, four.count { c.breaks(it) }); assertTrue(c.say, four.any { c.about(it) }); assertTrue(c.say, four.count { !c.about(it) } >= 2); assertTrue(four.all { it in pool && Claim.clear(it) })
            // What the wrong idea would hand over lies there to be handed over.
            if (c.holds) for (b in c.bugs.values) assertTrue("${c.say} $b", four.any { c.given(it) == b && c.about(it) })
            for (q in four + listOf(null)) { val t = c.tell(q); assertTrue("$t", t.count { it == '.' } <= 2 && "null" !in t) }
            // Said of a shape that the claim is not about: it is indeed not, and the reason given is true.
            for (q in four) if (!c.about(q)) assertTrue(c.tell(q), "says nothing about it" in c.tell(q)) }
        repeat(500) { val t = Claim.three(r); assertEquals(3, t.toSet().size); assertTrue(t.any { it.holds } && t.any { !it.holds }) } }
    /** Orders that cannot be filled, and what a wrong rule would hand over for them. */
    @Test fun ordersThatCannotBeFilled() { val none = MakeOne.ORDERS.filter { it.answer == "none" }; assertEquals(2, none.size); for (p in none) { assertTrue(p.not!! in p.kind.names); assertEquals(p.kind.say, p.bugAnswers[Bug.EXCLUDE]); for (q in Pegs.every(p.kind)) assertEquals(p.kind.say, p.said(q)) }; assertEquals("rectangle", none.first { it.kind == Kind.RECTANGLE }.bugAnswers[Bug.LEAN])
        for (p in MakeOne.ORDERS) for (q in Pegs.every(p.kind)) assertEquals(p.ok(q), p.said(q) == "fits") }
    /** The hint after a short row in the first lane: the word it names does leave a longer row than the one that was said. */
    @Test fun theFirstLaneHintIsTrue() { val r = Random(12); var seen = 0; repeat(300) { val m = Match.deal(1, r); var n = 0; while (m.turn != Turn.OVER) { assertTrue(n++ < 20); m.mine(m.lane.useful(m.left).random(r)) }; val s = m.slip; if (!m.won) assertTrue(s != null); if (s != null) { seen++; val l = m.lane; assertTrue(l.row(l.after(s.first, m.better(s.first))) > l.row(l.after(s.first, s.second))) } }; assertTrue("$seen", seen > 30) }
    /** Doors she makes from words: a square only when the words let nothing else through, and then it is square. */
    @Test fun wordsThatForceASquare() { val pen = listOf(Vow.OPPOSITE, Vow.EVEN, Vow.ONE_SQUARE, Vow.HALVED, Vow.SAME, Vow.SQUARE_ON); var low = 0; for (a in pen) for (b in pen) for (c in pen) { val w = setOf(a, b, c); if (must(Kind.RECTANGLE, w) != "must") continue; val sq = must(Kind.SQUARE, w) == "must"; if (sq) low++; val door = if (sq) leaning(90.0, 90.0, 90.0) else leaning(90.0); assertTrue("$w", w.all { vows(door) keeps it }) }; assertTrue(low > 5) }
    /** Lanterns to order: which can be made and which nobody can is tried on many sticks, and what is said when one is done is true of every one that fits. */
    /** The two halves of a corner add to 90°, however the number is written; a near miss and half of it do not. */
    @Test fun ninetyInAnyWriting() { val full = org.navgurukul.geometry.core.geo.Exact.of(90); val same = org.navgurukul.geometry.core.geo.Exact.Typed.SAME
        for (t in listOf("90", "090", "90.0", "180/2")) assertEquals(t, same, full.judge(t))
        for (t in listOf("89", "91", "45", "180", "9")) assertNotEquals(t, same, full.judge(t)) }

    @Test fun ordersForSticksAreTrue() { val r = Random(14); val many = Order.ALL + List(20_000) { Sticks(reach = 90 + 190 * r.nextDouble(), turn = if (r.nextBoolean()) 90.0 else 20 + 140 * r.nextDouble(), gold = if (r.nextBoolean()) 0.5 else 0.2 + 0.6 * r.nextDouble()).let { if (r.nextInt(3) == 0) it.copy(reach = it.long) else it }.held().settled() }
        for (o in Order.EVERY) { val fit = many.filter(o::fits); assertEquals(o.say, o.ways.isEmpty(), fit.isEmpty()); assertEquals(o.say, o.ways.isEmpty(), o.won.startsWith("Nobody can")); assertTrue(o.say, o.wrong.keys.all { it in Bug.ALL }); assertTrue(o.wrong.values.none { it == if (o.ways.isEmpty()) Order.NOBODY else "made it" })
            if ("is a 'square'." in o.won) assertTrue(o.say, fit.all { Kind.SQUARE in it.names }); if ("only 'one' stick" in o.won) assertTrue(fit.all { (it.gold == 0.5) != (it.red == 0.5) }); if ("both sticks are cut" in o.won) assertTrue(fit.all { it.halved }); if ("not both are cut" in o.won) assertTrue(fit.none { it.halved })
            for (s in many.take(400)) if (!o.fits(s)) assertTrue(o.lack(s), o.lack(s).endsWith("."))
            // What a wrong rule would hand over for an order nobody can fill can be made on the bench.
            if (o.ways.isEmpty()) for (w in o.wrong.values) assertTrue("$w", Order.ALL.any { k -> o.yes.all { it in k.names } && top(k.names).a == w }) }
        repeat(300) { val d = Order.deal(r); assertEquals(3, d.toSet().size); assertEquals(1, d.count { it.ways.isEmpty() }); assertTrue(d[0].ways.isNotEmpty()) } }
    /** Rectangles on one side: counted again from every rectangle the board holds. */
    @Test fun rectanglesOnOneSide() { val rect = Pegs.every(Kind.RECTANGLE); assertTrue("${Pegs.three.size} ${Pegs.lone.size}", Pegs.three.size >= 4 && Pegs.lone.size > 5)
        for ((list, n) in listOf(Pegs.three to 3, Pegs.lone to 1)) for ((s, q) in list) { val (a, b) = s; val again = rect.filter { w -> (0..3).any { setOf(w[it], w[(it + 1) % 4]) == setOf(a, b) } }; assertEquals("$s", n, again.size); assertEquals(again.map { it.toSet() }.toSet(), q.map { it.toSet() }.toSet()); assertEquals(1, q.count { Kind.SQUARE in Pegs.names(it) }); assertTrue(q.all { it[0] == a && it[1] == b && Kind.RECTANGLE in Pegs.names(it) }); assertTrue(a.x != b.x && a.y != b.y)
            val odd = Pegs.odd(a, b); assertTrue("$s", odd.isNotEmpty() && odd.all { it[0] == a && it[1] == b && Kind.RECTANGLE !in Pegs.names(it) && Pegs.square(it).isEmpty() }) } }
    /** An order that says too much: whichever words go first, it can be cut to where none can be spared, and it still forces a rectangle. */
    @Test fun wordyOrdersCanBeCutDown() { val door = vows(leaning(90.0)); for (w in WORDY) { assertEquals(4, w.toSet().size); assertTrue("$w", w.all { door keeps it }); assertEquals("must", must(Kind.RECTANGLE, w)); val ends = HashSet<Set<Vow>>(); fun cut(on: List<Vow>) { val go = on.filter { v -> must(Kind.RECTANGLE, on - v) == "must" }; assertEquals(go.firstOrNull(), spare(on, Kind.RECTANGLE)); if (go.isEmpty()) ends += on.toSet() else go.forEach { cut(on - it) } }; cut(w); assertTrue("$w $ends", ends.isNotEmpty() && ends.all { it.size < 4 && must(Kind.RECTANGLE, it) == "must" }) }; assertTrue(WORDY.any { Vow.SAME in it && must(Kind.RECTANGLE, listOf(Vow.SAME), among = believed(Bug.STICKS)) == "must" }) }
    /** Ropes that lost their labels: every tile lies where it belongs, only one label fits each rope, and what is said of the tile that speaks against a label is true. */
    @Test fun lostLabelsCanBeReadOff() { val reds = HashSet<String>(); repeat(200) { seed -> val l = Laid(Random(seed)); reds += l.red.say
        for (t in l.tiles + l.fresh) { assertEquals("${t.kind}", t.kind.names.filter { it in four }.toSet(), named(t.bits)); assertEquals("nearly something else: ${t.kind}", t.bits, vows(t.q, 0.05)) }
        assertTrue(l.kites.all { l.zone(it) == if (l.red.kind == Kind.KITE) Zone.RED else Zone.BLUE }); assertTrue(l.slabs.all { l.zone(it) == if (l.red.kind == Kind.KITE) Zone.BLUE else Zone.RED }); assertEquals(Zone.BOTH, l.zone(l.both)); assertEquals(Zone.BOTH, l.zone(l.fresh))
        for (red in listOf(true, false)) for (x in Label.ALL) { val t = l.against(x, red); assertEquals(x.say, x === if (red) l.red else l.blue, t == null); if (t != null) assertFalse("${t.kind} ${x.lacks}", t.bits keeps when (x.kind) { Kind.KITE -> Vow.NEIGHBOURS; Kind.PARALLELOGRAM -> Vow.ONE_PARALLEL; Kind.RHOMBUS -> Vow.EVEN; else -> Vow.BOX }) } }; assertEquals(2, reds.size) }
    @Test fun allPlacesOfProofComeUp() { val n = IntArray(3); for (seed in 0 until 3000) n[place(Random(seed))]++; assertTrue(n.toList().toString(), n.all { it > 850 }) }
}
