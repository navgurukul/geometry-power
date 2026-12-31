package org.navgurukul.geometry.g20

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.learn.World
import kotlin.math.abs
import kotlin.random.Random

class LogicTest {
    private val world = World()
    private fun some(n: Int, make: (Random) -> Q): List<Q> = (0 until n).map { make(Random(it)) }

    // ------------------------------------------------------------------------------------------------ the loop
    @Test fun foldsKeepTheEdgeAndPushesAddTwo() { val r = Random(1); repeat(1500) { var c = Loop.box(r.nextInt(2, 8), r.nextInt(2, 7)); repeat(14) {
        assertEquals(1, Loop.rings(c).size); assertTrue(Loop.joined(c)); val ring = Loop.rings(c).single(); assertEquals("the loop touches itself nowhere", ring.size, ring.toSet().size); assertEquals(ring.size, Loop.edge(c)); assertEquals(4 * c.size - 2 * Loop.touches(c), Loop.edge(c))
        val fs = Loop.folds(c); val ps = Loop.pushes(c); val was = Loop.edge(c)
        if (fs.isNotEmpty() && (ps.isEmpty() || r.nextInt(3) > 0)) { val f = fs.random(r); assertTrue(f.corner in ring && f.a in ring && f.b in ring && f.far !in ring); assertEquals(f.corner.p + f.far.p, f.a.p + f.b.p); c = c - f.cell; assertEquals("a fold keeps the edge", was, Loop.edge(c)) }
        else if (ps.isNotEmpty()) { val p = ps.random(r); assertTrue(p.rod in Loop.rods(c)); c = c - p.cell; assertEquals("a push needs two more", was + 2, Loop.edge(c)) } } } }
    /** From 5 × 4: never fewer than 8 squares, and 8 can be reached; an order may stick at 9 or 10, and nowhere else. */
    @Test fun howSmallALoopCanGet() { val seen = HashSet<Set<At>>(); val stuck = HashSet<Int>(); val todo = arrayListOf(Loop.box(5, 4)); while (todo.isNotEmpty()) { val c = todo.removeAt(todo.size - 1); if (!seen.add(c)) continue; val f = Loop.folds(c); if (f.isEmpty()) stuck += c.size; for (x in f) todo += c - x.cell }
        assertEquals(8, seen.minOf { it.size }); assertEquals(Loop.least(18), 8); assertTrue("$stuck", stuck.min() == 8 && stuck.max() <= 11) }
    @Test fun rectangles() { assertEquals(listOf(10 to 1, 9 to 2, 8 to 3, 7 to 4, 6 to 5), Loop.byEdge(22)); assertEquals(listOf(50, 28, 22, 20), Loop.byInside(24).map { 2 * (it.first + it.second) }.sortedDescending()); for (e in 4..60 step 2) { val i = Loop.byEdge(e).map { it.first * it.second }; assertEquals("fatter holds more, always", i.sorted().distinct(), i) }
        for (l in 1..30) for (w in 1..l) for (a in 1..30) for (b in 1..a) if (l + w == a + b && l * w == a * b) assertEquals(l to w, a to b) }
    @Test fun whyFiveByFourBeatsSixByThree() { for (l in 2..12) for (w in 2..l) assertEquals(l - (w - 1), l * w - (l + 1) * (w - 1)) }

    /** Twelve buns on 6 × 4 spaces, every way there is: 2,704,156 of them, kept as bits. */
    @Test fun buns() { val n = 24; val right = (0 until n).filter { it % 6 != 5 }.fold(0) { a, i -> a or (1 shl i) }; var few = 99; var most = 0; var x = (1 shl 12) - 1; val end = 1 shl n
        while (x < end) { val t = Integer.bitCount(x and (x shr 1) and right) + Integer.bitCount(x and (x shr 6)); val e = 48 - 2 * t; if (e < few) few = e
            if (e > most) { var s = x and -x; while (true) { val g = (s or ((s and right) shl 1) or ((s shr 1) and right) or (s shl 6) or (s shr 6)) and x; if (g == s) break; s = g }; if (s == x) most = e }
            val c = x and -x; val r = x + c; x = (((r xor x) ushr 2) / c) or r }
        assertEquals(Tray.FEWEST, few); assertEquals(Tray.MOST, most); assertEquals(Tray.FEWEST, Loop.edge(Loop.box(4, 3)))
        val r = Random(3); repeat(3000) { val s = HashSet<At>(); while (s.size < 11) s += At(r.nextInt(6), r.nextInt(4)); val c = At(r.nextInt(6), r.nextInt(4)); if (c !in s) assertEquals(Loop.edge(s) + Tray.change(Tray.touching(c, s)), Loop.edge(s + c)) } }

    // ------------------------------------------------------------------------------------------------ questions
    @Test fun everyQuestionIsSound() { for (f in Fam.ALL) for (q in some(2500) { Make.one(it, world, f) }) { assertEquals(f, q.family); assertTrue(q.answer.isNotBlank()); assertTrue(q.difficulty in 0.0..1.0); assertTrue(q.stage in 1..4)
        for ((b, a) in q.bugAnswers) { assertTrue(b in Bug.ALL); assertFalse("$f $b says the truth", a == q.answer); if (q.typed) assertEquals("written one way", tidy(a), a) }
        if (q.choices.isNotEmpty()) { assertTrue(q.answer in q.choices.map { it.first }); assertTrue(q.bugAnswers.values.all { b -> b in q.choices.map { it.first } }) }; if (q.typed) assertEquals(tidy(q.answer), q.answer)
        for (d in 1..4) { assertTrue(q.say(d).length in 10..175); assertTrue(Make.nudges(q, d).size == 2) }
        assertTrue(q.told(q.answer).startsWith("Yes")); for (w in q.bugAnswers.values) assertFalse(q.told(w), q.told(w).startsWith("Yes")); if (q.typed) for (w in listOf("0", "1", "7.5", "999")) if (w != q.answer) assertTrue(q.told(w).length in 10..170) } }
    @Test fun theBigNumbers() { for (q in some(3000) { Make.bite(it) }) { q as Bite; val d = when (q.cut) { Bite.Cut.CORNER -> 0; Bite.Cut.SIDE -> 2 * q.b; Bite.Cut.HOLE -> 2 * (q.a + q.b); Bite.Cut.END -> -2 * q.a }; assertEquals(q.piece.size + q.left.size, q.whole.size); assertTrue("smaller", q.left.size < q.whole.size); assertEquals(d, q.after - q.before); assertEquals(q.answer, if (q.much) "${q.after}" else Bite.way(d)); assertEquals(if (q.cut == Bite.Cut.HOLE) 2 else 1, Loop.rings(q.left).size); assertTrue("joined", Loop.joined(q.left)); assertTrue(q.sum, q.sum.endsWith("= ${q.after}")); assertEquals(q.after, add(q.sum)) }
        for (q in some(2000) { Make.rows(it, world) }) { q as Rows; assertEquals(q.l * q.wide, q.answer.toDouble(), 1e-9); assertTrue(2 * (q.l + q.wide) != q.l * q.wide) }
        for (q in some(3000) { Make.walk(it, world) }) { q as Walk; assertEquals("${2 * (q.l + q.w)}", q.answer); assertEquals(q.edge, add(q.sum)); assertTrue(q.edge != q.inside) }
        for (q in some(3000) { Make.more(it) }) { q as HoldsMore; val (a, b) = q.holds; if (q.much) assertEquals("${abs(a - b)}", q.answer) else assertEquals(if (a > b) "A" else "B", q.answer); if (q.kind == HoldsMore.Kind.SAME) assertEquals(q.round[0], q.round[1]); if (q.kind == HoldsMore.Kind.LESS) assertTrue(q.round[1 - q.best] > q.round[q.best]) }
        for (q in some(3000) { Make.missing(it, world) }) { q as Missing; assertEquals("${if (!q.then) q.other else if (q.edge) q.a * q.other else 2 * (q.a + q.other)}", q.answer) }
        for (q in some(1000) { Make.both(it) }) { q as Both; assertEquals("only one pair", 1, (1..60).flatMap { l -> (1..l).map { l to it } }.count { (l, w) -> 2 * (l + w) == q.round && l * w == q.inside }); assertTrue(maxOf(q.l, q.w) <= 14 && minOf(q.l, q.w) <= 11) }
        for (q in some(3000) { Make.joined(it) }) { q as Joined; if (q.squares == null) assertEquals(2 * (q.a + q.b + q.s), q.answer.toInt()) else { val ring = Loop.rings(q.cells).single(); assertEquals("the outline touches itself nowhere", ring.size, ring.toSet().size); assertEquals("the drawn outline is the whole edge", ring.size, q.answer.toInt()); assertTrue(Loop.joined(q.cells)); assertEquals("${4 * q.cells.size}", q.bugAnswers[Bug.JOIN]) }; assertEquals(q.answer.toInt(), Loop.edge(q.cells)) }
        for (q in some(2000) { Make.tiles(it, world) }) { q as Tiles; assertEquals(0, 100 % q.tile); assertEquals("${q.l * q.w * (100 / q.tile) * (100 / q.tile)}", q.answer); if (!q.cm) assertTrue("nobody tiles ${q.place!!.what}", listOf("floor", "court", "room", "roof", "stage").any { it in q.place!!.what }) } }
    /** A ring of squares round a hole has two outlines, and one that closes on itself at a corner is no single loop. */
    @Test fun plainLoops() { assertTrue(Loop.plain(Loop.box(3, 2))); val ring = Loop.box(3, 3) - At(1, 1); assertFalse(Loop.plain(ring)); assertFalse("a hole that is open only at a corner", Loop.plain(ring - At(2, 2))); assertTrue(Loop.plain(ring - At(2, 1))) }
    /** What was cut away lies clear of the mat, and of the place it came from. */
    @Test fun thePieceLiesClear() { for (q in some(1500) { Make.bite(it) }) { q as Bite; val by = lies(q); for (c in q.piece) { val m = c.middle + by; assertTrue("${q.cut} ${q.spot}", m.x < -0.89 || m.y < -0.89 || m.x > q.l + 0.89 || m.y > q.w + 0.89) } } }
    /** A question with a figure is read at a glance: about two lines on a small phone. */
    @Test fun fewWords() { for (f in Fam.ALL) for (q in some(400) { Make.one(it, world, f) }) if (!(q is HoldsMore && !q.drawn) && !(q is Missing && !q.drawn) && !(q is Joined && !q.drawn)) for (d in 1..4) assertTrue("${q.say(d).length}: ${q.say(d)}", q.say(d).length <= 76) }
    private fun add(sum: String): Int = sum.substringBefore(" = ").replace(" ", "").replace("−", "+-").split("+").sumOf { it.toInt() }
    /** The brief's own examples. */
    @Test fun knownCases() { assertEquals("20", Bite(6, 4, 2, 1, Bite.Cut.CORNER, much = true).answer); assertEquals("22", Bite(6, 4, 2, 1, Bite.Cut.SIDE, 0, much = true).answer); assertEquals("shorter", Bite(6, 4, 2, 1, Bite.Cut.SIDE, 0).bugAnswers[Bug.GROW]); assertEquals("longer", Bite(6, 4, 2, 1, Bite.Cut.SIDE, 0).answer)
        assertEquals("12", Rows(3, 6, Rows.Form.FULL).bugAnswers[Bug.SWAP]); assertEquals("12.5", Rows(5, 5, Rows.Form.BARE).answer); assertEquals("10", Walk(6, 4, Walk.Form.TWO).bugAnswers[Bug.WRITTEN]); assertEquals("18", Walk(6, 5, Walk.Form.SQUARES).bugAnswers[Bug.CORNER]); assertEquals("same", HoldsMore(5 to 4, 7 to 2).bugAnswers[Bug.SAME]); assertEquals("A", HoldsMore(5 to 4, 7 to 2).answer)
        assertEquals("5", Missing(4, 6, true).bugAnswers[Bug.SIDE]); assertEquals("6", Missing(4, 6, true).answer); val j = Joined(5, 4, 3); assertEquals("24", j.answer); assertEquals("30", j.bugAnswers[Bug.JOIN]); val t = Tiles(3, 2, 20); assertEquals("150", t.answer); assertEquals("30", t.bugAnswers[Bug.ONCE])
        assertEquals("70", Proof.sheet(30, 20).answer); assertEquals("50", Proof.sheet(30, 20).bugAnswers[Bug.GROW]); assertEquals("400", Proof.swap(30, 20).answer); assertEquals(30 * 30 - 50 * 10, 400); assertEquals("Teak", Proof.forests.bugAnswers[Bug.GROW]) }
    @Test fun sheets() { for ((l, w) in listOf(30 to 20, 40 to 30, 24 to 16, 28 to 20)) { val p = Proof.sheet(l, w); assertEquals(2 * (l / 2 + w), p.answer.toInt()); assertTrue(p.answer.toInt() > l + w); assertTrue(p.bugAnswers.values.none { it == p.answer }) }; for ((s, by) in listOf(30 to 20, 20 to 10, 25 to 15, 40 to 30)) assertEquals(s * s - (s + by) * (s - by), Proof.swap(s, by).answer.toInt()) }
    @Test fun asHardAsWanted() { for (i in 0..20) for (k in 0 until 40) { val want = i / 20.0; val q = Make.near(Random(100 * i + k), want, world); assertTrue("$want gave ${q.difficulty}", abs(q.difficulty - want.coerceIn(0.10, 0.65)) < 0.16) } }
    @Test fun everySlipCanBeCaught() { for (b in Bug.ALL) for (k in 0 until 60) { val q = Make.catching(Random(k), b, 0.3, world); assertTrue(b in q.bugAnswers); assertTrue(q.bugAnswers[b] != q.answer) } }
    @Test fun onlyThingsThatAreThere() { assertEquals("12.5", tidy("012.50")); assertEquals("0", tidy("0.")); assertEquals("3", tidy("3.")); assertNull(tidy("")); assertNull(tidy(".")); assertEquals("100", tidy("100")); assertEquals("0.5", tidy(typed(typed("", "."), "5"))) }

    // ------------------------------------------------------------------------------------------------ clerks and ink
    @Test fun clerks() { assertEquals(listOf(4 to 4, 6 to 3), Clerk.lucky(Bug.SWAP).sortedBy { it.first }); assertEquals(Clerk.lucky(Bug.SWAP), Clerk.lucky(Bug.SWAP, 60).filter { it.first <= 9 }); assertEquals(2, Clerk.lucky(Bug.SWAP, 60).size); assertTrue(Clerk.lucky(Bug.WRITTEN, 60).isEmpty()); assertTrue(Clerk.lucky(Bug.CORNER, 60).isEmpty()); for (b in Clerk.SLIPS) for ((l, w) in listOf(6 to 4, 5 to 3)) assertTrue(Clerk.lights(b, l, w) != Clerk.lights(null, l, w))
        val rim = Loop.box(6, 4) - Loop.box(4, 2, 1, 1); assertEquals(Clerk.lights(Bug.CORNER, 6, 4), rim.size)
        for (l in 1..12) for (w in 1..12) { val all = Loop.box(l, w); assertEquals("$l by $w", all.count { c -> (0..3).any { c.to(it) !in all } }, Clerk.lights(Bug.CORNER, l, w)); assertTrue(Clerk.lights(Bug.CORNER, l, w) < 2 * (l + w)) } }
    @Test fun ink() { for ((_, s) in Ink.shapes) { assertEquals(Ink.ALL, Ink.long(s), 1e-6); assertFalse(Ink.crosses(s)) }; val (thin, square, round) = Ink.shapes.map { Ink.holds(it.second) }; assertEquals(36.0, thin, 1e-6); assertEquals(100.0, square, 1e-6); assertEquals(127.0, round, 0.5)
        val r = Random(5); repeat(400) { val n = r.nextInt(5, 30); val loop = Ink.full((0 until n).map { i -> org.navgurukul.geometry.core.geo.P.polar(1 + 3 * r.nextDouble(), 360.0 * i / n) }); assertEquals(Ink.ALL, Ink.long(loop), 1e-6); assertTrue("nothing beats round", Ink.holds(loop) < 127.4); val b = Ink.bay(loop) ?: return@repeat; val out = Ink.flip(loop, b, 1.0); assertEquals("a dent turned over keeps the line", Ink.ALL, Ink.long(out), 1e-6); if (!Ink.crosses(loop) && !Ink.crosses(out)) assertTrue(Ink.holds(out) > Ink.holds(loop)) }
        assertTrue(Ink.crosses(listOf(org.navgurukul.geometry.core.geo.P(0, 0), org.navgurukul.geometry.core.geo.P(2, 2), org.navgurukul.geometry.core.geo.P(2, 0), org.navgurukul.geometry.core.geo.P(0, 2)))) }

    // ------------------------------------------------------------------------------------------------ the loaf
    @Test fun knownLoaves() { val o = Baker.classic; assertEquals(listOf(Want(10, 9), Want(2, 12), Want(10, 9)), o.wants); assertEquals(22, o.tin.crust); assertEquals(18, o.tin.rimSquares); assertEquals(List(3) { Want(8, 12) }, Baker.fair.wants); assertTrue(o.filled(o.tin.pieces(emptySet<Rod>()).let { (0..2).map { k -> o.answer.filterValues { it == k }.keys } })); assertEquals(29, Tin.corner.squares); assertEquals(22, Tin.corner.crust); assertEquals(29, Tin.notch.squares); assertEquals(24, Tin.notch.crust)
        assertFalse("no straight cuts", o.wants.sortedWith(Tin.ORDER) in o.tin.straight(3)) }
    @Test fun everyLoafCanBeFilled() { for (level in 1..5) for (k in 0 until 60) { val o = Baker.make(Random(1000 * level + k), level); val ps = (0 until o.pieces).map { p -> o.answer.filterValues { it == p }.keys }; assertEquals(o.tin.cells, ps.flatten().toSet()); assertTrue(ps.all { Loop.joined(it) }); assertTrue("level $level", o.filled(ps)); assertEquals(o.asked.answer, o.given(ps)); assertEquals(o.people, o.names.size.coerceAtMost(o.people))
        for ((i, w) in o.wants.withIndex()) { assertTrue(w.crust >= 2 && w.squares >= 4); assertTrue(w.squares >= o.tin.leastFor(w.crust)); assertEquals(w, o.tin.want(ps[i])) }; if (!o.rest) { assertEquals(o.tin.crust, o.wants.sumOf { it.crust }); assertEquals(o.tin.squares, o.wants.sumOf { it.squares }); assertNull(Baker.impossible(o.tin, o.wants)) }
        if (level in 2..4) { val soft = o.wants.indices.maxBy { o.wants[it].squares }; assertEquals("Nani", o.names[soft]); assertTrue(o.wants.indices.all { it == soft || o.wants[it].crust > o.wants[soft].crust }) } } }
    /** Quick enough to be made while a screen opens. */
    @Test fun madeInTime() { for (t in listOf(Tin.small, Tin.loaf, Tin.corner, Tin.notch, Tin.fair)) { val at = System.nanoTime(); val n = Tin(t.cells).straight(3).size; val ms = (System.nanoTime() - at) / 1e6; println("STRAIGHT ${t.squares}: $n in $ms ms"); assertTrue("$ms ms", ms < 2500) } }
    /** Whoever takes a corner square for one crust can never fill the orders: the rim squares do not reach. */
    @Test fun cornersOnceNeverFills() { val o = Baker.classic; assertTrue(o.wants.sumOf { it.crust } > o.tin.rimSquares); val g = o.given(listOf(setOf(At(0, 0)), Loop.box(6, 4, 0, 1), Loop.box(5, 1, 1, 0))); assertTrue(g != o.asked.answer); assertTrue("missed in another way: $g", g != Order.ONCE)
        val one = Order(Tin.small, listOf(Want(4, 8)), listOf("Kabir"), 1, emptyMap(), rest = true); fun serve(p: Set<At>) = one.given(listOf(p, one.tin.cells - p))
        val once = setOf(At(0, 0), At(1, 0), At(0, 1), At(0, 2), At(1, 1), At(2, 1), At(1, 2), At(2, 2)); assertEquals("four rim squares, and five crusts", Want(5, 8), one.tin.want(once)); assertEquals(Order.ONCE, serve(once)); assertEquals(Order.ONCE, one.asked.bugAnswers[Bug.CORNER])
        val soft = Loop.box(3, 2, 1, 1) + At(1, 0) + At(2, 0); assertEquals("two rim squares, and two crusts: that is something else", "2 & 8", serve(soft)); assertEquals(one.asked.answer, serve(setOf(At(0, 0), At(1, 0), At(0, 1), At(1, 1), At(2, 1), At(3, 1), At(1, 2), At(2, 2)))) }
    /** The fewest squares for so much crust, against every joined piece of a small loaf. */
    @Test fun leastSquares() { for (tin in listOf(Tin(Loop.box(4, 3)), Tin(Loop.box(4, 4)), Tin(Loop.box(5, 3) - At(4, 2)))) { val cells = tin.cells.toList(); val best = HashMap<Int, Int>(); for (m in 1 until (1 shl cells.size)) { val p = cells.filterIndexed { i, _ -> m and (1 shl i) != 0 }.toSet(); val c = tin.crustOf(p); if (p.size < (best[c] ?: 99) && Loop.joined(p)) best[c] = p.size }
        for ((c, n) in best) if (c > 0) assertTrue("crust $c: ${tin.leastFor(c)} against $n", tin.leastFor(c) <= n) }; assertEquals(8, Tin.loaf.leastFor(10)); assertNotNull(Baker.impossible(Tin.loaf, listOf(Want(10, 7), Want(2, 12), Want(10, 11)))) }
    @Test fun cutsAreDrawnAndFolded() { val r = Random(7); var folds = 0; repeat(500) { val o = Baker.make(r, r.nextInt(2, 6)); var c = Cuts(o.tin, o.cuts); var k = 0; while (!c.full && k++ < 400) { c = if (c.now.isEmpty()) c.start(c.starts().random(r)) else c.next().let { n -> if (n.isEmpty()) c.rub() else c.step(n.random(r)) } }; if (!c.full) return@repeat
        assertEquals(o.pieces, c.pieces.size); assertTrue(c.pieces.all { Loop.joined(it) }); assertEquals(o.tin.cells.size, c.pieces.sumOf { it.size }); assertEquals(o.tin.crust, c.pieces.sumOf { o.tin.crustOf(it) }); repeat(4) { val b = c.bends(); if (b.isEmpty()) return@repeat; val was = c.pieces.map { o.tin.crustOf(it) }.sorted(); val size = c.pieces.map { it.size }.sorted(); c = c.fold(b.keys.random(r)); folds++
            assertEquals(o.pieces, c.pieces.size); assertEquals("a fold moves no crust", was, c.pieces.map { o.tin.crustOf(it) }.sorted()); val now = c.pieces.map { it.size }.sorted(); assertEquals(size.sum(), now.sum()) } }; assertTrue(folds > 200) }
    @Test fun aLoafCutByHand() { val o = Baker.classic; var c = Cuts(o.tin, 2); fun go(vararg p: At) { c = c.start(p[0]); for (q in p.drop(1)) c = c.step(q) }; go(At(3, 0), At(3, 1), At(2, 1), At(1, 1), At(1, 2), At(1, 3), At(2, 3), At(2, 4), At(2, 5)); assertEquals(1, c.done.size); go(At(3, 1), At(4, 1), At(5, 1), At(5, 2), At(5, 3), At(4, 3), At(4, 4), At(4, 5)); assertTrue(c.full); assertTrue("${c.pieces.map(o.tin::want)}", o.filled(c.pieces)); assertEquals("10 & 9, 2 & 12, 10 & 9", o.asked.answer); assertEquals(o.asked.answer, o.given(c.pieces)) }
}
