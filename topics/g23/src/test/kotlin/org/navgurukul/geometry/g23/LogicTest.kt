package org.navgurukul.geometry.g23

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.geo.Kind
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.area
import org.navgurukul.geometry.core.geo.holds
import org.navgurukul.geometry.core.geo.kinds
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.World
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

/** Whole-number answers, each checked a second way: by measuring in the plane. */
class LogicTest {
    private val r = Random(9)
    private fun s(m: Int = 6) = S(r.nextInt(-m, m + 1), r.nextInt(-m, m + 1))
    private fun step(m: Int = 6): S { while (true) { val x = s(m); if (!x.still) return x } }

    @Test fun turnsAndTests() { repeat(4000) { val u = step(); val v = step(); assertTrue(spin(u.p, P.O, 90.0).near(u.left.p, 1e-9)); assertTrue(spin(u.p, P.O, -90.0).near(u.right.p, 1e-9)); assertEquals(0, u dot u.left); assertEquals(0, u dot u.right)
        val a = corner(u, v); assertEquals(u dot v == 0, abs(a - 90) < 1e-6); assertEquals(u cross v == 0, a < 1e-4 || a > 180 - 1e-4); if (u dot v != 0) assertNotEquals("90°", degrees(u, v)) } }
    @Test fun words() { assertEquals("(−1, 3)", "${S(3, 1).left}"); assertEquals("−½", half(-1)); assertEquals("1½", half(3)); assertEquals("4", half(8)); assertEquals("(−2½, −2½)", halves(S(-5, -5))); assertEquals("−3 + 3", sum(-3, 3)); assertEquals("6 − 6", sum(6, -6)); assertEquals("3 across, 1 up", walk(S(3, 1))); assertEquals("2 back, 4 down", walk(S(-2, -4))); assertEquals("3 × (−1) + 1 × 3", test(S(3, 1), S(-1, 3))); assertEquals("−3 × 1 + (−1) × (−3)", test(S(-3, -1), S(1, -3))); assertEquals("1/2", slope(S(4, 2))); assertEquals("37°", degrees(S(3, 1), S(3, -1))); assertEquals("53°", degrees(S(3, 1), S(1, 3))); assertEquals("62°", degrees(S(4, 1), S(1, 4))) }
    /** The examples of the design. */
    @Test fun design() { assertEquals("(−1, 3)", SquareOnQ(S.O, S(3, 1), false, false).answer); assertEquals(mapOf(Bug.SAME to "(3, 1)", Bug.MINUS to "(3, −1)", Bug.SWAP to "(1, 3)"), SquareOnQ(S.O, S(3, 1), false, false).bugAnswers)
        val f = FarQ(S(-2, 1), S(1, 5), false); assertEquals("5", f.answer); assertEquals("4", f.bugAnswers[Bug.COUNT]); assertEquals("√17", f.bugAnswers[Bug.LOST]); val m = MiddleQ(S(-2, 1), S(1, 5), false, false); assertEquals("(−½, 3)", m.answer); assertEquals("(1½, 2)", m.bugAnswers[Bug.GAP]); assertEquals("(3, 2)", MiddleQ(S(2, 1), S(8, 5), false, false).bugAnswers[Bug.GAP]); assertEquals("(5, 3)", MiddleQ(S(2, 1), S(8, 5), false, false).answer)
        assertEquals("2", SteepQ(S.O, S(4, 2), false).bugAnswers[Bug.RUN]); assertEquals(listOf(1, 2, 4, 5, 8, 9, 10), standing(10)); assertEquals(12, touched(25).size); assertEquals(25 - 24, Bet.FIRST.miss); assertEquals("87°", degrees(Bet.SECOND.u, Bet.SECOND.v)); assertEquals("trees", "50", FarQ(S(-1, -2), S(2, 2), true, Ground.TREES).answer)
        assertEquals(1, Street.KNOWN.ways().size); assertEquals("A+F|B+C|D+E", Street.KNOWN.say(Street.KNOWN.ways()[0])) }
    @Test fun namesAgreeWithThePlane() { var n = 0; repeat(6000) { val u = step(); val v = step(); if (u cross v == 0) return@repeat; val q = ring(s(), u, v); val c = closest(made(u, v))!!; assertEquals(made(u, v) - Kind.CONVEX, names(q).filter { it in made(u, v) }.toSet() - Kind.CONVEX); if (corner(u, v).let { abs(it - 90) < 1.5 && u dot v != 0 }) return@repeat; if (u.sq != v.sq && abs(sqrt(u.sq.toDouble()) - sqrt(v.sq.toDouble())) < 0.1) return@repeat
        val k = kinds(q.map { it.p }, 0.004); n++; for (x in listOf(Kind.SQUARE, Kind.RECTANGLE, Kind.RHOMBUS, Kind.PARALLELOGRAM)) assertEquals("$q $x, closest $c", x in k, x in names(q)) }; assertTrue(n > 3000) }
    @Test fun squaresAreFound() { repeat(2000) { val u = step(); val q = ring(s(), u, u.left); val o = squareOf(q.shuffled(r).toSet())!!; assertEquals(q.toSet(), o.toSet()); assertEquals(u.sq.toDouble(), area(o.map { it.p }), 1e-9); assertNull(squareOf((q.drop(1) + (q[0] + step(2))).toSet().takeIf { it.size == 4 && it != q.toSet() } ?: emptySet())) } }

    @Test fun questionsAreTrue() { val seen = HashMap<String, Int>(); val w = World(); repeat(9000) { val q = Make.any(r, w); seen.merge(q.family, 1, Int::plus); assertTrue("$q ${q.difficulty}", q.difficulty in 0.1..0.95); assertFalse("$q", q.answer in q.bugAnswers.values); assertTrue(q.answer.isNotBlank())
        when (q) { is StepQ -> { assertEquals(q.b, q.a + q.step); if (!q.start) assertTrue(q.answer == "${q.step}"); if (q.a.x > 0 && q.a.y > 0 && !q.start) assertTrue(q.bugAnswers.isEmpty()) }
            is FarQ -> { assertEquals((q.a.p far q.b.p) * q.ground.apart, q.truth.toDouble(), 1e-9); assertEquals(Exact.Typed.SAME, q.judge(q.answer)); q.bugAnswers.values.forEach { assertEquals("$q $it", Exact.Typed.OFF, q.judge(it)) } }
            is MiddleQ -> { val m = mid(q.a.p, q.b.p); val t = q.answer.trim('(', ')').split(", ").map { twiceOf(it)!! / 2.0 }; assertTrue("$q", P(t[0], t[1]).near(if (q.other) q.b.p else m, 1e-9)); assertEquals(q.halved, m.x % 1 != 0.0 || m.y % 1 != 0.0) }
            is SteepQ -> { assertTrue(q.step.x != 0); assertEquals(q.step.y.toDouble() / q.step.x, Exact.parse(q.answer)!!.toDouble(), 1e-9); q.bugAnswers[Bug.RUN]?.let { assertEquals(Exact.Typed.OFF, q.judge(it)) } }
            is SameWayQ -> { assertEquals(1, q.choices.count { it cross q.step == 0 }); assertEquals(4, q.choices.toSet().size) }
            is SquareOnQ -> { val k = if (q.twice) 2 else 1; assertTrue(q.right(q.step.left * k) && q.right(q.step.right * k)); assertFalse(q.right(S.O)); for (b in listOf(q.step, q.step.minused, q.step.swapped)) assertFalse("$q $b", q.right(b * k)); assertEquals(3, q.bugAnswers.size); assertTrue(q.dots.not() || (q.at + q.step.left * k).let { abs(it.x) <= 5 && abs(it.y) <= 5 }) }
            is LastQ -> { for (t in q.truth) { assertTrue("$q $t", q.right(t)); assertTrue(q.right(t.reversed())); val all = setOf(q.a, q.b) + t; assertNotNull("$q $t", squareOf(all)); val o = squareOf(all)!!; assertEquals(q.opposite, abs(o.indexOf(q.a) - o.indexOf(q.b)) == 2) }; assertEquals(2, q.bugAnswers.size) }
            is NameQ -> { assertTrue(q.best in names(q.corners)); assertTrue(q.best in NameQ.CHOICES); if (q.dots) assertTrue(q.corners.all { abs(it.x) <= 6 && abs(it.y) <= 6 }); assertEquals(q.bugAnswers.containsKey(Bug.EQUAL), q.best == Kind.RHOMBUS) }
            is RowQ -> assertEquals(q.yes, abs((q.b - q.a).p cross (q.c - q.b).p) < 1e-9); is SquareQ -> {}; else -> {} } }
        assertEquals(setOf("step", "far", "middle", "steep", "square-on", "last-corners", "name-it", "in-row"), seen.keys); assertTrue("$seen", seen.values.all { it > 300 }) }
    @Test fun askedDifficultyIsMet() { var off = 0.0; val fam = HashMap<Int, HashSet<String>>(); repeat(3000) { val want = it / 2999.0; val q = Make.near(r, want, World()); off += abs(q.difficulty - want); fam.getOrPut((want * 4).toInt().coerceAtMost(3)) { HashSet() } += q.family }; assertTrue("${off / 3000}", off / 3000 < 0.12); assertTrue("$fam", fam.values.all { it.size >= 3 }) }

    @Test fun startsAreFair() { assertTrue(Start.FIRST in Start.ALL); assertTrue(Start.ALL.size >= 5); for (s in Start.ALL) { assertTrue(s.square.all { abs(it.x) <= 5 && abs(it.y) <= 5 }); assertFalse(holds(s.square.map { it.p }, P.O) && s.square.any { it.still }); assertNotNull(squareOf(s.square.toSet())); assertTrue((s.end + s.step).let { it.x <= 5 && it.y <= 5 }) }
        for (s in FOLDS) { for (k in 0..3) assertTrue("$s", (s.at + s.step * k).let { abs(it.x) <= 5 && abs(it.y) <= 5 }); assertTrue("$s ends a little past its rod", s.step.p.len > s.step.x && s.step.p.len < s.step.x + 1); assertTrue("$s: a half to find", (s.at + s.end).let { it.x % 2 != 0 || it.y % 2 != 0 }); for (e in listOf(s.step.left, s.step.right, s.step)) assertTrue("$s", (S(-1, -2) + e).let { abs(it.x) <= 5 && abs(it.y) <= 5 }) } }
    @Test fun calledSquares() { repeat(1000) { val q = called(r); assertNotNull(squareOf(q.toSet())); assertFalse((q[1] - q[0]).flat); assertTrue(q.all { abs(it.x) <= 5 && abs(it.y) <= 5 }) } }
    /** An eye cannot settle these: a row misses by less than a third of a step, a corner by less than 8 degrees. */
    @Test fun betsAreClose() { repeat(1500) { val yes = it % 2 == 0; val a = Bet.row(r, yes); assertEquals(yes, a.yes); assertTrue("$a ${a.off}", a.off < 0.34); assertTrue(a.dots.last().let { d -> abs(d.x) <= 13 && abs(d.y) <= 10 }); val b = Bet.corner(r, yes); assertEquals(yes, b.yes); assertTrue("$b", abs(corner(b.u, b.v) - 90) < 8.01); assertEquals(yes, b.u dot b.v == 0) } }

    // ---------------------------------------------------------------- the game
    @Test fun streetsHaveOneWay() { for ((k, s) in Street.KEPT) assertEquals("kept $k: ${s.ways()}", 1, s.ways().size); val t0 = System.nanoTime(); val all = HashSet<Street>(); var bugs = 0; for (l in 1..5) repeat(60) { val s = Street.make(l, r); all += s; assertEquals(l, s.level); assertEquals("$s", 1, s.ways().size); assertEquals(2 * s.wants.size, s.stencils.size); val w = s.ways()[0]; assertTrue(s.works(w)); assertTrue(s.byBug.values.none { it == s.say(w) }); if (s.byBug.isNotEmpty()) bugs++
            // Every door's shape really is what was asked, measured in the plane.
            for (d in s.wants.indices) { val (a, b) = w[d].toList().map { s.stencils[it] }; assertTrue("$s", s.wants[d].kind in names(outline(a, b))); assertNull(fault(s.wants[d], a, b)) }
            assertEquals("the chance to be lucky", 1.0 / s.ways { _, _, _ -> true }.size, s.luck, 1e-12)
            // Lines from corner to corner are no sides: no wrong rule about sides may be blamed there.
            if (l == 5) assertTrue("$s", s.byBug.isEmpty())
            // What is kept from a street is true of its first door.
            val keep = kept(s); assertTrue("$keep", s.wants[0].a in keep.example!! && s.ways()[0][0].all { s.stencils[it].let { x -> if (l == 5) x.text else "${x.step}" } in keep.example!! }) }
        assertTrue("too few different streets: ${all.size}", all.size > 270); println("streets took ${(System.nanoTime() - t0) / 1_000_000} ms, wrong rules leave one plan in $bugs of 300") }
    @Test fun faultsAreTold() { var told = 0; repeat(4000) { val a = Stencil.of(step()); val b = Stencil.of(step()); for (w in Want.entries) { val f = fault(w, a, b); assertEquals("$w $a $b", w.kind in drawn(a, b), f == null); if (f != null) { told++; assertFalse("$w $a $b: $f", "90°" in f.replace("just under 90°", "").replace("just over 90°", "")); if ("not equal" in f) assertNotEquals(a.step.sq, b.step.sq) } } }; assertTrue(told > 4000)
        repeat(4000) { val c = s(2); val d = if (r.nextBoolean()) c else s(2); val u = step(4); val v = step(4); val a = Stencil(c - u, c + u, Stencil.Shows.ACROSS); val b = Stencil(d - v, d + v, Stencil.Shows.ACROSS); for (w in Want.entries) { val f = fault(w, a, b); if (w.kind in drawn(a, b)) assertNull(f) else { assertNotNull(f); if ("not equal" in f!!) assertNotEquals("$w $a $b", u.sq, v.sq); if ("not square-on" in f) assertNotEquals("$w $a $b", 0, u dot v) } } } }
    @Test fun dealing() { val s = Street.KNOWN; var d = Deal(s); assertFalse(d.full); d = d.take(0); assertEquals(0, d.held); assertNull(d.take(0).held); d = d.put(1); assertEquals(listOf(0), d.plan[1]); d = d.take(1).put(1).take(2).put(1); assertEquals("a full door gives back the older one", listOf(1, 2), d.plan[1]); assertTrue(0 in d.free); d = d.take(1); assertEquals(1, d.held); assertEquals(listOf(2), d.plan[1]); assertEquals(d.copy(held = null).plan, d.plan)
        // Meena can be served with (2, −4) and (4, 2), but then Karim never can.
        fun of(vararg p: List<Int>) = Deal(s, p.toList())
        val trap = of(listOf(2, 3), listOf(0, 5), listOf(1, 4)); assertNull(trap.fault(0)); assertFalse(trap.open()); val good = of(listOf(0, 5), listOf(1, 2), listOf(3, 4)); assertTrue(s.works(good.sets) && good.open()); val near = of(listOf(0, 5), listOf(2, 4), listOf(1, 3)); assertTrue(near.open()); assertFalse(s.works(near.sets)) }
    /** Someone who only swaps, or only changes a sign, never serves a street, whichever of their plans they try. The ideas about length may be lucky, but never when they leave one plan and are blamed for it. */
    @Test fun wrongRulesLose() { val plans = HashMap<String, Int>(); repeat(400) { val s = Street.make(1 + it % 4, r); for ((bug, rule) in Street.RULES) for (p in s.ways(rule)) { plans.merge(bug, 1, Int::plus); if (bug == Bug.SWAP || bug == Bug.MINUS) assertFalse("$bug wins $s", s.works(p)) }
        for ((bug, said) in s.byBug) { val only = s.ways(Street.RULES.getValue(bug)).map(s::say).toSet(); assertEquals("$bug has one plan in $s", setOf(said), only); assertFalse(s.works(s.ways(Street.RULES.getValue(bug))[0])) } }; assertTrue("the rules must leave plans to try: $plans", listOf(Bug.COUNT, Bug.EQUAL).all { (plans[it] ?: 0) > 40 }) }
    /** A broken street has no way, and one push of one stencil, or two, mends it. */
    @Test fun brokenStreets() { val all = HashSet<Street>(); repeat(80) { val s = Street.broken(r); all += s; assertTrue(s.ways().isEmpty()); assertTrue("$s", s.stencils.indices.any { i -> (-1..1).any { x -> (-1..1).any { y -> val e = s.stencils[i].step + S(x, y); !e.still && s.copy(stencils = s.stencils.mapIndexed { k, o -> if (k == i) Stencil.of(e) else o }).ways().isNotEmpty() } } }) }; assertTrue("${all.size}", all.size > 8) }
    /** The page with a lost minus: one early line is wrong, the other is right, and every later line follows the wrong one. */
    @Test fun wrongPages() { for (ab in listOf(true, false)) repeat(200) { val w = Work.wrong(r, ab); val c = w.c; assertEquals(ab, w.u != c[1] - c[0]); assertEquals(!ab, w.v != c[2] - c[1]); assertEquals(0, w.q.u dot w.q.v); assertNotEquals(0, w.u dot w.v); val fair = Work(w.q); for (p in listOf(Part.TEST, Part.LONG, Part.NAME)) assertNotEquals("three more lines are wrong", fair.line(p, false), w.line(p, false)); assertEquals(fair.line(if (ab) Part.BC else Part.AB, false), w.line(if (ab) Part.BC else Part.AB, false)); assertEquals(if (ab) Wrong.lost(c[0], c[1]) else Wrong.lost(c[1], c[2]), if (ab) w.u else w.v); assertFalse(closest(made(w.u, w.v)) == Kind.RECTANGLE || closest(made(w.u, w.v)) == Kind.SQUARE); assertEquals("D to C and A to D run like the sides opposite", listOf(w.q.u, w.q.v), listOf(c[2] - c[3], c[3] - c[0])) } }
    /** Slopes as they are shown: equal texts for one row, different ones for every pair the topic asks about. */
    @Test fun slopesAsShown() { assertEquals("'4 ÷ 5 = 0.8', but '5 ÷ 6 ≈ 0.83'", slopes(S(5, 4), S(6, 5))); assertEquals("'−1 ÷ 3 ≈ −0.33' and '−2 ÷ 6 ≈ −0.33'", slopes(S(3, -1), S(6, -2))); assertEquals("'3 ÷ 5 = 0.6', but '5 ÷ 8 ≈ 0.63'", slopes(S(5, 3), S(8, 5)))
        repeat(4000) { val b = Bet.row(r, it % 2 == 0); val (x, y) = Regex("[=≈] (−?[0-9.]+)").findAll(slopes(b.u, b.v)).map { m -> m.groupValues[1] }.toList(); assertEquals("$b", b.yes, x == y) } }
    @Test fun eyesCanBeFooled() { for ((u, e) in FOOLS) { assertFalse(fools(u, e)); assertTrue("$u", (-5..5).any { x -> (-5..5).any { !S(x, it).still && fools(u, S(x, it)) } }); assertTrue(corner(u, e) in 60.0..120.0) } }
    @Test fun fingersOnTheScreen() { for ((a, b) in TOUCHES) { assertNotNull("$a $b", (b - a).long.rational); assertTrue((a + b).let { it.x % 2 == 0 && it.y % 2 == 0 && it.x != it.y }); assertEquals(setOf(Bug.COUNT), FarQ(a, b, true).bugAnswers.keys); assertTrue(MiddleQ(a, b, false, true).bugAnswers.containsKey(Bug.GAP)) } }
    @Test fun justAsLong() { val q = SquareOnQ(S(1, 1), S(3, 1), false, true, same = true); assertTrue(q.right(S(-1, 3)) && q.right(S(1, -3))); assertFalse(q.right(S(-2, 6)) || q.right(S(3, 1)) || q.right(S.O)); val span = org.navgurukul.geometry.kit.geo.Span(P(-5.4, -5.4), P(5.4, 5.4)); assertEquals(S(5, -5), span.hold(S(9, -30))); assertEquals(S(2, 3), span.hold(S(2, 3))) }
    /** Every "never", "always" and "how many" on screen, tried out in full. */
    @Test fun neverAndAlways() { val near = (-6..6).flatMap { x -> (-6..6).map { y -> S(x, y) } }.filter { !it.still }
        assertEquals(listOf(3, 6, 7), (1..10).filter { size -> near.none { it.sq == size } })
        assertEquals(12, touched(25).size); assertEquals(4, touched(25).count { it.x == 0 || it.y == 0 }); assertTrue(near.filter { it.sq == 25 }.toSet() == touched(25).toSet())
        for (u in near) { assertEquals(0, u dot u.left); assertEquals(0, u cross u); assertTrue((u + u.left + u.left.left + u.left.left.left).still); if (!u.flat) assertEquals("$u: a changed sign is a quarter turn only for a line halfway between the rows", abs(u.x) == abs(u.y), u dot u.minused == 0); if (u.x + u.y != 0) assertFalse((u + u.swapped + u + u.swapped).still) }
        val jumps = near.filter { it.sq == 5 }; assertEquals(8, jumps.size); var squares = 0
        for (a in jumps) for (b in jumps) for (c in jumps) { val d = -(a + b + c); if (d in jumps && listOf(a dot b, b dot c, c dot d, d dot a).all { it == 0 } && setOf(S.O, a, a + b, a + b + c).size == 4) { squares++; assertNotNull(squareOf(setOf(S.O, a, a + b, a + b + c))) } }; assertEquals(16, squares) }
    @Test fun halvesAreRead() { assertEquals(-5, twiceOf("−2½")); assertEquals(1, twiceOf("½")); assertEquals(-1, twiceOf("−½")); assertEquals(8, twiceOf("4")); assertNull(twiceOf("−")); assertNull(wholeOf("2½")); assertEquals(-3, wholeOf("−3")) }
}
