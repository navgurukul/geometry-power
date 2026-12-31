package org.navgurukul.geometry.g04

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.Judged
import org.navgurukul.geometry.core.geo.Reason
import org.navgurukul.geometry.core.geo.Reasoner
import org.navgurukul.geometry.core.geo.SameAngle
import org.navgurukul.geometry.core.geo.SumIs
import org.navgurukul.geometry.core.learn.World
import kotlin.math.abs
import kotlin.random.Random

class LogicTest {
    private val world = World()
    private fun subsets(n: Int, k: Int): List<Set<Int>> = (0 until (1 shl n)).filter { Integer.bitCount(it) == k }.map { b -> (0 until n).filter { b shr it and 1 == 1 }.toSet() }

    @Test fun `every line gives both its sides 180, and corners across agree`() { val rng = Random(1); repeat(4000) { val m = pond(rng.nextInt(1, 5), rng.nextInt(0, 3), rng, 5) ?: return@repeat
        assertTrue("$m", m.sound); for (s in m.sides) assertEquals(180, m.sum(s)); for (c in 0 until m.n) m.across(c)?.let { assertEquals(m.sizes[c], m.sizes[it]); assertEquals(c, m.across(it)) } } }

    /** What "it can be told" means, checked against every other pond in tens with the same ropes. */
    @Test fun `a corner is settled exactly when no other pond fits`() { val rng = Random(2); var no = 0; var yes = 0
        repeat(900) { val m = pond(rng.nextInt(1, 4), rng.nextInt(0, 3), rng, 10) ?: return@repeat; if (m.n > 7) return@repeat; val known = m.sizes.indices.shuffled(rng).take(rng.nextInt(1, m.n)).toSet(); val lines = (0 until m.n).map { m.line(it) }; val ls = lines.distinct()
            // Every way to turn the other lines by up to 60° that keeps their order.
            val ways = ArrayList<List<Int>>(); fun go(i: Int, d: Map<Int, Int>) { if (i == ls.size) { val s = List(m.n) { m.sizes[it] + d.getValue(lines[(it + 1) % m.n]) - d.getValue(lines[it]) }; if (s.all { it > 0 } && known.all { s[it] == m.sizes[it] }) ways += s; return }; for (k in -6..6) go(i + 1, d + (ls[i] to 10 * k)) }
            go(1, mapOf(ls[0] to 0)); for (c in m.sizes.indices) { val free = ways.map { it[c] }.distinct().size > 1; if (m.settles(known, c)) { assertFalse("$m $known $c", free); yes++ } else { no++; val o = m.other(known, c); assertNotNull("$m $known $c", o); assertTrue(o!!.sound); assertTrue(known.all { o.sizes[it] == m.sizes[it] }); assertNotEquals(m.sizes[c], o.sizes[c]) } } }
        assertTrue("$yes $no", yes > 200 && no > 150) }

    @Test fun `every step found is true, and the steps reach all that is settled in ponds with enough told`() { val rng = Random(3); var n = 0
        repeat(3000) { val m = pond(rng.nextInt(2, 5), rng.nextInt(0, 3), rng, 5) ?: return@repeat; val known = m.sizes.indices.shuffled(rng).take(rng.nextInt(1, m.n)).toSet()
            for (f in m.finds(known)) { assertEquals("$m $known $f", m.sizes[f.at], f.size); assertTrue(m.settles(known, f.at)); n++ }
            for (f in m.solve(known)) assertEquals(m.sizes[f.at], f.size)
            val goal = (m.sizes.indices - known).randomOrNull(rng) ?: return@repeat; m.chain(known, goal)?.let { c -> var k = known; for (f in c) { assertTrue(f.from.all { it in k }); k = k + f.at }; assertTrue(goal in k) } }
        assertTrue("$n", n > 2000) }

    @Test fun `the shared reasoner agrees with every step`() { val rng = Random(4); var n = 0
        while (n < 25) { val m = pond(rng.nextInt(2, 4), rng.nextInt(0, 2), rng, 5) ?: continue; val known = m.sizes.indices.shuffled(rng).take(m.n - rng.nextInt(1, 4)).toSet(); val f = m.finds(known).randomOrNull(rng) ?: continue; n++
            val r = Reasoner(known.map { m.fact(it) }, m.figure(17.0)); val j = r.check(m.fact(f.at), f.why.reason, f.from.map { m.fact(it) }); assertTrue("$m $known $f: $j", j is Judged.Right) } }

    @Test fun `a redrawn figure keeps its lines straight and is plainly out`() { val rng = Random(5); var n = 0; repeat(2000) { val m = pond(rng.nextInt(2, 4), rng.nextInt(0, 2), rng, 5) ?: return@repeat; val c = rng.nextInt(m.n); val r = m.redrawn(rng, listOf(c)) ?: return@repeat; n++; assertTrue(r.sound); assertEquals(m.pairs, r.pairs); assertTrue(abs(r.sizes[c] - m.sizes[c]) >= 15) }; assertTrue(n > 800) }

    @Test fun `questions hit their mark in every family`() { val rng = Random(6); val seen = HashMap<String, Int>(); val bugs = HashSet<String>(); var off = 0.0; val total = 12000; var opens = 0; var knowns = 0
        repeat(total) { i -> val want = (i % 20) / 20.0 + 0.025; val q = Make.near(rng, want, world); seen.merge(q.family, 1, Int::plus); bugs += q.bugAnswers.keys; off += abs(q.difficulty - want)
            assertTrue(q.meet.sound); assertTrue(q.drawn.sound || q.form == Form.APART); assertEquals(q.meet.pairs, q.drawn.pairs); assertTrue("${q.family} ${q.bugAnswers} ${q.answer}", q.answer !in q.bugAnswers.values); assertEquals(q.bugAnswers.size, q.bugAnswers.values.toSet().size); assertTrue(q.bugAnswers.keys.all { it in Bug.ALL }); assertTrue(q.asked.none { it in q.given })
            // "It can be told" and "it can't" are both worked out, not written down.
            if (q.form == Form.SIZE) { val told = q.asked.all { q.meet.settles(q.given, it) } || (q.asked.size > 1 && q.meet.tied(q.given).let { t -> t[q.asked.first()] == t[(q.asked.last() + 1) % q.meet.n] }); assertEquals("${q.family} ${q.meet} ${q.given} ${q.asked}", q.known, told); if (q.known) assertEquals(q.answer.toInt(), q.meet.sum(q.asked)) }
            if (!q.toSize && q.known && q.form != Form.CHAIN) assertTrue("${q.family} ${q.meet} ${q.drawn} ${q.asked}", abs(q.drawn.sum(q.asked) - q.meet.sum(q.asked)) >= 15)
            if (q.family == "can-it-be-known") { assertFalse(q.toSize); if (q.known) knowns++ else opens++ }
            if (q.form == Form.CHAIN) { assertEquals(q.meet.sizes[q.asked[0]], q.chain.last().size); assertTrue(q.chain.size in 2..3); assertTrue(q.mayBeOpen.not()) }
            if (q.form == Form.TIMES) assertEquals(180, q.meet.sizes[0] + q.meet.sizes[1]) }
        assertEquals(8, seen.size); assertTrue("$seen", seen.values.all { it > 300 }); assertEquals(Bug.ALL.toSet(), bugs); assertTrue("off ${off / total}", off / total < 0.12); assertTrue("$opens $knowns", opens > 80 && knowns > 80) }

    @Test fun `every wrong idea has a question that shows it`() { val rng = Random(7); for (b in Bug.ALL) repeat(300) { val q = Make.after(b, rng, world); assertTrue("$b", b in q.bugAnswers); assertNotEquals(q.answer, q.bugAnswers[b]) } }

    @Test fun `the board worked out by hand`() { val b = Boards.CHECKED; assertTrue(b.pond.sound); assertEquals(10, b.choices.size); assertEquals(4, b.choices.count { b.settled(it) })
        // Light 5 and one from each pair.
        for (c in b.choices) assertEquals(4 in c && (0 in c) != (3 in c) && (2 in c) != (6 in c), b.settled(c))
        assertEquals(mapOf(3 to 50, 6 to 70, 1 to 60, 5 to 40), b.pond.solve(setOf(0, 2, 4)).associate { it.at to it.size })
        // The second pond of the design, 50 80 50 50 20 60 50, agrees with lanterns on 1, 4 and 5.
        val two = Meet(listOf(50, 80, 50, 50, 20, 60, 50), b.pond.pairs); assertTrue(two.sound); assertNotNull(b.other(setOf(0, 3, 4))); assertTrue(listOf(0, 3, 4).all { two.sizes[it] == b.pond.sizes[it] }) }

    @Test fun `every board can be won, and hanging anywhere is not enough`() { val rng = Random(8); for (l in 1..5) { var fallback = 0; repeat(400) { val b = Boards.make(l, rng); if (b === Boards.CHECKED) fallback++; assertTrue(b.pond.sound); assertTrue(b.plan.sound); assertEquals(b.pond.pairs, b.plan.pairs); val good = b.choices.count { b.settled(it) }; assertTrue(good > 0); if (l >= 3) assertTrue(good * 2 <= b.choices.size)
        assertTrue(b.pond.sizes.all { it in 20..150 }); if (b.square != null) assertEquals(90, b.pond.sizes[b.square])
        for (c in b.choices) if (b.settled(c)) assertEquals(b.n, (b.told + c).size + b.pond.solve(b.told + c).size) else { val o = b.other(c); assertNotNull(o); assertTrue(o!!.first.sound); assertTrue((b.told + c).all { k -> o.first.sizes[k] == b.pond.sizes[k] }) } }; assertTrue("level $l fell back $fallback", fallback < 4) } }

    /** Random hooks and a random split of what is left: how often does that cover the pond? */
    @Test fun `guessing does not win`() { val rng = Random(9); var won = 0; repeat(4000) { val b = Boards.make(3, rng); val c = b.choices.random(rng); val rest = b.pond.sizes.indices - c; val left = rest.sumOf { b.pond.sizes[it] }; val s = split(left, rest.size, 20, rng, 10) ?: return@repeat; if (rest.indices.all { s[it] == b.pond.sizes[rest[it]] }) won++ }; assertTrue("$won", won < 100) }

    @Test fun `proof tasks say one thing only`() { val rng = Random(10); repeat(2000) { val p = Prove4.paths(rng, it % 2 == 0); assertEquals(360, p.gaps.sum()); assertEquals(if (it % 2 == 0) 1 else 0, p.straight.size); val m = Prove4.sticks(rng); assertTrue(m.sound); assertEquals(m.sizes[0], m.sizes[1]); assertNotEquals(m.sizes[0], m.sizes[2]); val q = Prove4.pillar(rng); assertEquals(180, q.out + q.corner); assertNotEquals(q.out, q.corner) } }

    /** The real ropes, pulled about by hand at random, whole and cut. */
    @Test fun `ropes never pass each other and lamps count the corners`() { val rng = Random(11); assertNull(Meet(listOf(50, 130, 70, 110), listOf(0 to 2)).across(0)); var moved = 0
        for (cut in listOf(false, true)) repeat(60) { val s = Ropes(CoroutineScope(Dispatchers.Unconfined), true, 10 * rng.nextInt(36), null); val a = s.goal(0); s.up.set(a + 60.0); s.down.set(a + 240.0); s.two = true; s.cut = cut
            repeat(40) { val end = rng.nextInt(4); val was = (0..3).map { s.goal(it) }; if (s.pull(end, rng.nextDouble(360.0))) { moved++; assertNotEquals(was[end], s.goal(end)) } else assertEquals(was, (0..3).map { s.goal(it) })
                val z = s.sizes; assertEquals(360, z.sum()); assertTrue("$z", z.all { it >= 10 }); assertEquals(180, z[0] + z[1]); assertEquals(z.map { it / 10 }, (0..3).map { c -> (0 until 36).count { s.owner(it) == c } }); assertTrue(s.meet.sound); if (!cut) assertEquals(z[0], z[2]) } }
        assertTrue("$moved", moved > 2000) }
    /** Ella says "stuck" only when other ponds really fit: her steps reach everything the numbers settle. */
    @Test fun `whatever settles a board can be worked out step by step`() { val rng = Random(21); var n = 0; repeat(150) { val m = Boards.make(5, rng).pond; for (k in 1 until (1 shl m.n)) { val kept = (0 until m.n).filter { k shr it and 1 == 1 }.toSet(); val all = kept.size + m.solve(kept).size == m.n; assertEquals("$m $kept", m.settlesAll(kept), all); if (all) { n++; assertTrue(kept.size >= m.pairs.size + (m.n - 2 * m.pairs.size) - 1) } } }; assertTrue(n > 1000) }
    @Test fun `an order is read the same from any corner, and four equal corners are no crossing`() { for (k in Make.TIMES) { val q = askTimes(k); val lo = 180 / (k + 1); for (v in listOf(listOf(lo, k * lo, lo, k * lo), listOf(k * lo, lo, k * lo, lo))) assertEquals(q.answer, roundFrom(v)); assertNotEquals(q.answer, roundFrom(List(4) { lo })); assertNotEquals(q.answer, roundFrom(listOf(lo, lo, k * lo, k * lo))); assertNotEquals(q.answer, q.bugAnswers.getValue(Bug.TOTAL)) }
        val rng = Random(22); var can = 0; repeat(600) { val o = order4(rng); val z = o.asks.map { it!! }; if (o.makeable) can++; assertEquals(360, z.sum()); assertEquals(if (o.makeable) "yes" else "no", ask(o).answer)
            // Someone who gives 180° to corners across would say yes exactly when those make 180°.
            assertEquals(if (z[0] + z[2] == 180 && z[1] + z[3] == 180) "yes" else "no", ask(o).bugAnswers[Bug.ACROSS]) }; assertTrue("$can", can in 120..280) }
    /** The liar is named only when the tests that were made leave nobody else. */
    @Test fun `one suspect is the liar`() { val rng = Random(23); var one = 0; repeat(3000) { val q = Notes.make(2 + it % 2, rng); val tried = (0 until q.n).shuffled(rng).take(rng.nextInt(1, q.n)).associateWith { s -> q.total(q.side(s)) == 180 }; val who = q.suspects(tried); assertTrue(q.at in who); if (who.size == 1) one++ }; assertTrue("$one", one > 500) }
    /** The words that go with a wrong number are true of that number, whatever it is. */
    @Test fun `what is said about so many times is true`() { val rng = Random(24); for (k in Make.TIMES) repeat(6) { val q = made { Make.timesBigger(rng, world, k, true) }; for (v in 1..360) { if (v == q.number) continue; val t = verdict(q, "$v").say; val n = Regex("[0-9]+(?=°)").findAll(t).map { it.value.toInt() }.toList()
        when { "Beside" in t -> { assertEquals(180, n[0] + n[1]); assertNotEquals(t, n[2], k * n[3]); assertEquals(setOf(n[0], n[1]), setOf(n[2], n[3])) }; "One side" in t -> assertTrue(v >= 180); else -> { assertEquals(q.meet.sizes[1 - q.asked[0]], v); assertEquals("smaller" in t, v < q.number) } } } } }
    /** A reason is drawn as arcs: half a turn for one side, two equal arcs across, and a whole ring. */
    @Test fun `the arcs under a reason add up`() { val rng = Random(25); val seen = HashSet<Why>(); repeat(4000) { val m = pond(rng.nextInt(1, 5), rng.nextInt(0, 3), rng, 5) ?: return@repeat; val known = m.sizes.indices.shuffled(rng).take(rng.nextInt(1, m.n)).toSet(); for (f in m.finds(known)) { seen += f.why; val runs = m.runs(f.from.toSet() + f.at); assertEquals(f.from.toSet() + f.at, runs.flatten().toSet()); assertEquals("$m $f", when (f.why) { Why.STRAIGHT -> listOf(180); Why.ROUND -> listOf(360); else -> List(2) { m.sum(runs[0]) } }, runs.map { m.sum(it) })
        val t = because(m, f, "rope"); holds(t.sum!!); assertTrue(t.sum, t.sum.endsWith("= ${deg(f.size)}")); assertFalse("${t.say} ${f.size}", f.why == Why.ACROSS && deg(m.sum(runs[0])) !in "${t.say} ${t.sum}") } }; assertEquals(setOf(Why.STRAIGHT, Why.ACROSS, Why.ROUND), seen) }
    /** A patch with round ends, put where [clear] says, is passed by both sides of its corner. */
    @Test fun `no side of a corner runs through its number`() { val rng = Random(26); repeat(4000) { val open = rng.nextDouble(12.0, 340.0); val mid = rng.nextDouble(360.0); val box = Size(rng.nextInt(24, 70) / 2f, 12f); val d = clear(mid, open, box, 4f, 0f, 9999f); val at = ray(mid) * d.toDouble()
        for (e in listOf(mid - open / 2, mid + open / 2)) { val u = ray(e); for (k in -4..4) { val p = at + Offset((box.width - box.height) * k / 4f, 0f); val along = p.x * u.x + p.y * u.y; val far = if (along < 0) p.getDistance() else abs(p.x * u.y - p.y * u.x); assertTrue("$open $mid $box: $far", far >= box.height + 4f - 0.05f) } }
        val e = clear(mid, open, box, 4f, 0f, 9999f, 30f); for (k in -8..8) assertTrue((ray(mid) * e.toDouble() + Offset((box.width - box.height) * k / 8f, 0f)).getDistance() >= box.height + 30f - 0.05f) } }

    @Test fun `chains of two and of three steps are both made`() { val rng = Random(12); for (steps in 2..3) for (off in listOf(false, true)) repeat(25) { val q = made { Make.reasonChain(rng, world, steps, false, off) }; assertEquals(steps, q.chain.size); assertEquals(!off, q.toSize); assertTrue(q.chain.flatMap { it.from }.toSet().containsAll(q.given)) } }
    /** Whichever sound reason is given for the right number, it counts; and what only looks so never does. */
    @Test fun `any sound reason is the right reason`() { val rng = Random(13); repeat(300) { val q = made { Make.reasonChain(rng, world, 2, false, false) }; val g = q.asked[0]; val known = q.meet.sizes.indices.toSet() - g; for (w in Why.entries) { val sound = q.meet.finds(known).any { it.at == g && it.why == w }; assertEquals(sound, q.said(q.number, w, known) == q.answer) }; assertFalse(q.said(q.number + 5, Why.STRAIGHT, known) == q.answer) } }
    @Test fun `two tiles with a corner in common settle a pair, and bending breaks just one`() { val t = (0..3).map { Tile4(it) }; for (a in t) for (b in t) { val p = proves(a, b); if (a == b || a.corners.intersect(b.corners).isEmpty()) assertNull(p) else { assertEquals(2, p!!.second - p.first); for (r in 0..3) assertEquals(1, listOf(a, b).count { it.breaks(r) }) } } }
    /** The same in the shared reasoner's words: from the two tiles, and never from "corners across match", the last tile follows. */
    @Test fun `the reasoner takes every route of two tiles`() { val m = crossing(50); val f = m.figure(20.0); for (i in 0..3) { val a = m.corner(i); val b = m.corner((i + 1) % 4); val c = m.corner((i + 2) % 4); val r = Reasoner(emptyList(), f); for ((x, y) in listOf(a to b, b to c)) assertTrue(r.check(SumIs(listOf(x, y), plus = 180), Reason.STRAIGHT) is Judged.Right); assertTrue(Reasoner(listOf(SumIs(listOf(a, b), plus = 180), SumIs(listOf(b, c), plus = 180)), f, Reason.all - Reason.ACROSS).follows(SameAngle(a, c))) } }
    @Test fun `every note has one liar, found by its misfits`() { val rng = Random(14); for (q in listOf(Notes.FIRST, Notes.SECOND) + List(2000) { Notes.make(2 + it % 2, rng) }) { assertTrue(q.truth.sound); val bad = (0 until q.n).filter { q.total(q.side(it)) != 180 }; assertEquals((0 until q.n).filter { q.at in q.side(it) }, bad); val suspects = (0 until q.n).filter { i -> bad.all { i in q.side(it) } && ((0 until q.n) - bad.toSet()).none { i in q.side(it) } }; assertEquals(listOf(q.at), suspects) } }
    @Test fun `orders for two straight lines`() { val rng = Random(15); repeat(3000) { val v = List(4) { 5 * rng.nextInt(1, 35) }; val s = Slip4(v); assertEquals(v[0] == v[2] && v[1] == v[3] && v[0] + v[1] == 180, s.makeable) }; for (a in 1..179) { val c = crossing(a).sizes; assertEquals(if (a == 90) 4 else 0, c.count { it == 90 }) } }
    @Test fun `strokes are read as they were meant`() { val rng = Random(16); repeat(2000) { val a = rng.nextDouble(0.0, 180.0); val by = rng.nextDouble(12.0, 168.0); fun stroke(d: Double) = List(25) { k -> org.navgurukul.geometry.core.geo.P.polar(-110 + 220.0 * k / 24, d) + org.navgurukul.geometry.core.geo.P(rng.nextDouble(-3.0, 3.0), rng.nextDouble(-3.0, 3.0)) }
        val s = stroke(a); val t = stroke(a + by); assertEquals(Ink.STRAIGHT, ink(s)); val c = cross(s, t); assertNotNull(c); assertEquals(by, c!!.open, 5.0) } }
    @Test fun `flights ask for what the wings will do`() { val rng = Random(17); repeat(300) { for (d in 1..2) for (f in flights(d, rng)) { assertTrue(abs(f.bank) in 5..25); assertTrue(f.dip > 0); assertEquals(if (f.over) 180 else f.dip + 2 * f.bend, if (f.over) f.truth + f.dip else f.truth) } } }
    /** The aims of someone who comes back can be reached notch by notch, are not true at the start, and the help given leads to them. */
    @Test fun `so much bigger than its neighbour`() { for (by in APART4) { val z = (180 + by) / 2; assertEquals(0, z % 10); assertTrue(z in 100..170); assertEquals(by, z - (180 - z)); assertEquals("take it away and halve", 180 - z, (180 - by) / 2); assertFalse("found already", z == 2 * (180 - z)) } }
    /** Every second corner: no side of a road holds all three, and once one known corner is carried across, just one side does. */
    @Test fun `one carried corner makes one road enough`() { val m = three(40, 75); for (goal in 0..5) { val given = listOf((goal + 2) % 6, (goal + 4) % 6); fun roads(known: Set<Int>) = (0..5).map { m.span(it, (it + 3) % 6) }.filter { s -> goal in s && (s - goal).all { it in known } }
        assertTrue(roads(given.toSet()).isEmpty()); for (g in given) { val to = (g + 3) % 6; assertEquals(m.sizes[g], m.sizes[to]); val one = roads(given.toSet() + to).single(); assertEquals(180, m.sum(one)); assertEquals(if (to == (goal + 5) % 6) (goal + 4) % 6 else goal, one.first()) } } }
    /** The liar and its twin are the only two across that differ. Three in a row hold just one of them, so one go on the bar settles it. */
    @Test fun `one go on the bar settles two`() { val rng = Random(31); repeat(2000) { val q = Notes.make(3, rng); val twin = (q.at + 3) % 6; for (i in 0..2) assertEquals(i != q.at % 3, q.says[i] == q.says[i + 3]); for (s in 0..5) { val side = q.side(s); assertTrue((q.at in side) != (twin in side)); assertEquals(q.at !in side, q.total(side) == 180) } } }
    /** Both proofs say the same two true things; only one of them may. */
    @Test fun `one of two proofs goes round in a circle`() { for (over in listOf(1, 3)) for (holds in 0..1) { val two = Pair4(over, holds); val t = if (over == 1) Tile4(0) to Tile4(1) else Tile4(3) to Tile4(2); assertEquals(0 to 2, proves(t.first, t.second)); for ((i, text) in two.texts.withIndex()) { val rows = text.split("\n"); assertEquals(3, rows.size); assertEquals("So a = c", rows[2]); assertEquals(t.first.text.toSet(), rows[0].substringBefore(" =").toSet()); assertEquals(t.second.text.toSet(), rows[1].substringBefore(" =").toSet()); assertEquals(i == holds, "one side of a line" in rows[1]); assertEquals(i != holds, "because a = c" in rows[1]) } } }
    /** Works out one printed line such as "180° − 30° − 25° = 125°". */
    private fun holds(line: String) { for (part in line.split(",  ")) { val (l, r) = part.replace("°", "").split(" = "); val w = l.split(" "); var v = w[0].toInt(); for (i in 1 until w.size step 2) { val x = w[i + 1].toInt(); v = when (w[i]) { "+" -> v + x; "−" -> v - x; "×" -> v * x; "÷" -> { assertEquals(line, 0, v % x); v / x }; else -> error(line) } }; assertEquals(line, r.toInt(), v) } }
    @Test fun `every printed sum is true, and ends in the answer`() { val rng = Random(18); var n = 0; var hidden = 0; repeat(6000) { val q = Make.near(rng, rng.nextDouble(), world); for (a in listOf(q.answer) + q.bugAnswers.values) { if (q.form == Form.CHAIN || !q.known) continue; val t = verdict(q, a); val sum = t.sum ?: continue; holds(sum); n++; if (q.form == Form.SIZE) { assertTrue(sum, sum.endsWith("= ${deg(q.number)}")); val seen = q.given.map { q.meet.sizes[it] }.toSet() + setOf(180, 360, q.number); if (Regex("[0-9]+").findAll(sum).any { it.value.toInt() !in seen }) hidden++ } }
            for (f in q.meet.solve(q.given)) holds(because(q.meet, f, "rope").sum!!) }; assertTrue("$n", n > 8000); assertEquals("sums that lean on a number nobody was told", 0, hidden) }
}
