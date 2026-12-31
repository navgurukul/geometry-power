package org.navgurukul.geometry.g01

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.gap
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.World
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.PI
import kotlin.random.Random

class LogicTest {
    private val w = World()
    private val five = listOf(Post('Q', -1.0), Post('A', 0.0), Post('R', 0.5), Post('B', 1.0), Post('P', 2.0))

    /** The brief's own table of wrong ideas. */
    @Test fun wrongRulesSayWhatTheyShould() { val q = OnIt(five, Name(Sort.RAY, 'B', 'A'), true)
        assertEquals("QR", q.answer); assertEquals("PR", q.bugAnswers[Bug.EITHER]); assertEquals("PQR", q.bugAnswers[Bug.BOTH]); assertEquals("R", q.bugAnswers[Bug.INK])
        val l = OnIt(five, Name(Sort.LINE, 'A', 'B'), false); assertEquals("PQR", l.answer); assertEquals("R", l.bugAnswers[Bug.INK]); assertEquals(setOf(Bug.INK), l.bugAnswers.keys)
        val s = OnIt(five, Name(Sort.SEGMENT, 'A', 'B'), false); assertEquals("R", s.answer); assertTrue(s.bugAnswers.isEmpty()) }

    /** What is said to a wrong answer is true, whichever posts were tapped: "runs on through" names only posts past an end, and "stands between" only posts between. */
    @Test fun whatIsSaidIsTrue() { val r = Random(31); val between = Regex("^([A-Z]) stands between ([A-Z]) and ([A-Z]), so it is on the (\\w+)\\.$"); val through = Regex("runs on through ([A-Z, and]+)\\.$"); val nears = HashSet<Sort>(); var farther = 0
        repeat(1500) { val q = Make.onIt(r); val os = q.others.map { it.name }; for (m in 0 until (1 shl os.size)) { val g = os.filterIndexed { i, _ -> m shr i and 1 == 1 }; if (g.toSet() == q.on().toSet()) continue; val s = q.why(g)
            fun u(c: Char) = q.u(q.posts.first { it.name == c })
            between.find(s)?.let { val c = it.groupValues[1][0]; assertTrue(s, u(c) in 0.0..1.0 && c in q.on() && c !in g && it.groupValues[4] == q.name.sort.word); nears += q.name.sort }
            through.find(s)?.let { val cs = it.groupValues[1].filter { c -> c.isUpperCase() }.toSet(); assertTrue(s, cs.isNotEmpty() && cs.all { c -> c in q.on() && c !in g && u(c) !in 0.0..1.0 }); farther++ }
            if ("Nothing before" in s) assertTrue(s, g.any { u(it) < 0 }); if ("beside" in s) assertTrue(s, q.posts.first { it.name == s[0] }.off != 0.0 && s[0] in g); if ("does not get to" in s) assertTrue(s, s.dropLast(1).last().let { it in g && it !in q.on() }) } }
        assertEquals(Sort.entries.toSet(), nears); assertTrue(farther > 1000) }

    /** The picture from the eye cannot tell which letter comes first, so it lays no such wrong rule at a learner's door. */
    @Test fun fromTheEye() { val r = Random(32); repeat(500) { val q = Make.fromEye(r); val behind = q.others.filter { it.off == 0.0 && it.t > 1 }.map { it.name }; assertEquals(text(behind), q.answer); assertEquals(setOf(Bug.INK), q.bugAnswers.keys); assertNotEquals(q.answer, q.bugAnswers[Bug.INK]); assertTrue(q.posts.none { it.t < 1 }) } }
    /** A drawing that stops at A and B: next to each other, a post of the line past an end, and no letter used twice. */
    @Test fun drawnPiece() { val r = Random(33); repeat(4000) { val q = Make.drawn(r); assertEquals(q.posts.size, q.posts.map { it.name }.toSet().size); assertEquals(3, q.answer.length + 1); assertNotEquals(q.answer, q.bugAnswers[Bug.INK]); val (a, b) = q.t('A') to q.t('B'); assertTrue(a < b && q.posts.none { it.off == 0.0 && it.t > a && it.t < b }) } }

    /** Rows lie every way: about as far from level as the look asks, leaning left and right, steep and gentle; and never more than a low space allows. */
    @Test fun rowsLieEveryWay() { val r = Random(34); fun off(d: Double) = d.mod(180.0).let { minOf(it, 180 - it) }
        val seen = IntArray(4); var level = 0; var n = 0
        for (t in listOf(0.0, 0.1, 0.4, 0.7, 1.0)) for (no in if (t < 0.2) listOf(0.0) else listOf(0.0, 1.0)) repeat(200) { for (left in listOf(null, true, false)) { val d = slant(Look(tilt = t, noBase = no), r, left); if (t < 1) assertEquals(t * 45, off(d), 4.0) else assertTrue("$d", off(d) > 41); if (left != null) assertEquals(left, kotlin.math.cos(d * PI / 180) < 0); if (t >= 0.4) { seen[(d / 90).toInt() % 4]++; n++; if (abs(kotlin.math.sin(d * PI / 180)) < 0.17) level++ }
            val low = lower(d, 30.0); assertTrue(abs(kotlin.math.sin(low * PI / 180)) <= 0.5 + 1e-9); assertEquals(kotlin.math.cos(d * PI / 180) < 0, kotlin.math.cos(low * PI / 180) < 0); if (abs(kotlin.math.sin(d * PI / 180)) < 0.49) assertEquals(0.0, ((d - low + 540) % 360) - 180, 1e-6) } }
        assertEquals("rows that look level", 0, level); for (s in seen) assertTrue("${seen.toList()}", s > n / 8) }

    /** Which posts are on it, worked out again with distances alone, after turning the row any way. */
    @Test fun onItAgreesWithDistances() { val r = Random(1); repeat(4000) { val q = Make.onIt(r); val turn = r.nextDouble(0.0, 360.0); fun at(c: Char) = spin(q.posts.first { it.name == c }.p, P.O, turn)
    val a = at(q.name.a); val b = at(q.name.b)
        val on = q.others.map { it.name }.filter { c -> val p = at(c); val far = b + (b - a) * 50.0; val back = a - (b - a) * 50.0; when (q.name.sort) { Sort.SEGMENT -> gapToPiece(p, a, b); Sort.RAY -> gapToPiece(p, a, far); Sort.LINE -> gapToPiece(p, back, far) } < 1e-6 }
        assertEquals(text(on), q.answer); for ((bug, x) in q.bugAnswers) assertNotEquals("$bug must show itself", q.answer, x)
        for (i in q.posts.indices) for (j in 0 until i) assertTrue(q.posts[i].p far q.posts[j].p >= 1 - 1e-9); assertEquals(q.posts.size, q.posts.map { it.name }.toSet().size) } }

    @Test fun anyNameOfTheSameRopeIsRight() { val q = OnIt(five, Name(Sort.LINE, 'A', 'B'), false); val ls = "QARBP"; for (a in ls) for (b in ls) if (a != b) { assertTrue(q.same(Name(Sort.LINE, a, b))); assertFalse(q.same(Name(Sort.RAY, a, b))) }
        val y = OnIt(five, Name(Sort.RAY, 'A', 'B'), false); assertTrue(y.same(Name(Sort.RAY, 'A', 'P'))); assertTrue(y.same(Name(Sort.RAY, 'A', 'R'))); assertFalse(y.same(Name(Sort.RAY, 'A', 'Q'))); assertFalse(y.same(Name(Sort.RAY, 'B', 'A'))); assertFalse(y.same(Name(Sort.RAY, 'R', 'B')))
        val s = OnIt(five, Name(Sort.SEGMENT, 'A', 'B'), false); assertTrue(s.same(Name(Sort.SEGMENT, 'B', 'A'))); assertFalse(s.same(Name(Sort.SEGMENT, 'A', 'P'))) }

    /** Two names are the same rope exactly when they cover the same places, tried at many places far and near. */
    @Test fun sameRopeAgreesWithThePlaces() { val r = Random(2); repeat(3000) { val q = Make.sameRope(r); val tries = List(400) { -3 + it * 0.025 }; val cover = q.names.map { n -> tries.map { x -> Rule.TRUE.on(n.sort, (x - q.t(n.a)) / (q.t(n.b) - q.t(n.a))) } }; val g = q.groups()
        for (i in q.names.indices) for (j in 0 until i) assertEquals("${q.names[i].said} ${q.names[j].said}", cover[i] == cover[j], g[i] == g[j]); assertTrue(q.bugAnswers.values.none { it == q.answer }); assertEquals(q.names.size, q.names.toSet().size); assertEquals(q.answer, q.write(g)); assertTrue(g.toSet().size < q.names.size) } }

    @Test fun straightTracks() { val r = Random(3); repeat(4000) { val q = Make.straight(r); val s = q.tracks.filter { it.straight }; assertTrue(s.isNotEmpty() && s.size < q.tracks.size); for (t in q.tracks) assertTrue(t.straight || abs(t.bulge) in 0.0399..0.1201); assertEquals(s.any { it.off > 10 }, q.slanted); if (q.slanted) assertNotEquals(q.answer, q.bugAnswers[Bug.LEVEL]); assertTrue(q.difficulty in 0.0..1.0) } }
    @Test fun whoOut() { val r = Random(4); repeat(3000) { val q = Make.whoOut(r); val ps = q.at.indices.map { P(q.at[it], q.off(it)) }; val out = ps.indices.filter { gap(ps[it], ps.first(), ps.last()) > 1e-9 }; assertEquals(if (out.isEmpty()) NONE else "${q.letter(out.single())}", q.answer); assertEquals(q.at, q.at.sorted()); for (i in 1 until q.at.size) assertTrue((q.at[i] - q.at[i - 1]) * 300 >= 48) } }
    @Test fun lengths() { val r = Random(5); repeat(4000) { val q = Make.cutTape(r, w); assertEquals("${q.to - q.from}", q.answer); assertTrue(q.from in 1..60 && q.len in 2..40 && q.from % q.step == 0 && q.len % q.step == 0); for (x in q.bugAnswers.values) assertNotEquals(q.answer, x)
        val f = Make.fence(r, w); val walked = (1 until f.n).sumOf { f.gap }; assertEquals(walked, f.length); assertEquals(if (f.find) (0..f.length step f.gap).count() else walked, f.answer.toInt()); for (x in f.bugAnswers.values) assertNotEquals(f.answer, x) } }
    @Test fun detours() { val r = Random(6); repeat(4000) { val q = Make.detour(r); val d = extra(P(0, 0), P(q.d, 0), P(q.c, 0)); assertEquals(d, q.answer.toDouble(), 1e-6) }
        assertEquals(182.0, extra(P(0, 0), P(900, 0), P(450, 300)), 0.5); assertEquals(200.0, extra(P(0, 0), P(900, 0), P(1000, 0)), 1e-6); assertEquals(0.0, extra(P(0, 0), P(900, 0), P(333, 0)), 0.0) }
    @Test fun countingLines() { val r = Random(7); var stuck = 0; var rows = 0; repeat(3000) { val q = Make.howMany(r); if (q == null) { stuck++; return@repeat }; assertEquals(q.lines().size, q.answer.toInt()); if (q.k > 0) { rows++; assertTrue(q.lines().any { it.size == q.k }); assertNotEquals(q.answer, q.bugAnswers[Bug.NEW_NAME]) }; for (i in q.ps.indices) for (j in 0 until i) assertTrue(q.ps[i] far q.ps[j] >= 1.4) }; assertTrue("stuck $stuck", stuck < 60); assertTrue(rows > 600) }

    @Test fun checksTellTheWrongRule() { val r = Random(8); for (b in Bug.all) repeat(300) { val p = check(b, r, w); assertTrue("$b in ${p.family}", p.bugAnswers[b] != null && p.bugAnswers[b] != p.answer) } }

    // ------------------------------------------------------------------------------------------------ rope strokes

    private fun stroke(posts: List<P>, vararg via: P): Laid? { val s = Sweep(posts, via[0]); var l: Laid? = null; for (i in 1 until via.size) for (k in 1..30) l = s.to(via[i - 1] + (via[i] - via[i - 1]) * (k / 30.0)); return l }
    @Test fun oneStrokeLaysTheFourRopes() { val r = Random(9); repeat(500) { val a = P(r.nextDouble(0.0, 300.0), r.nextDouble(0.0, 300.0)); val u = P.polar(1.0, r.nextDouble(0.0, 360.0)); val b = a + u * r.nextDouble(80.0, 200.0); val ps = listOf(a, b); fun n(l: Laid?) = l?.name { "AB"[it] }?.let { if (it.sort != Sort.RAY) it.copy(a = 'A', b = 'B') else it }?.said
    val s = u * 45.0
        assertEquals("segment AB", n(stroke(ps, a, b))); assertEquals("ray AB", n(stroke(ps, a, b + s))); assertEquals("ray BA", n(stroke(ps, b, a - s))); assertEquals("line AB", n(stroke(ps, a - s, b + s))); assertEquals("line AB", n(stroke(ps, b + s, a - s))); assertEquals("segment AB", n(stroke(ps, a, b + s, b))); assertNull(stroke(ps, a, a + u * 30.0)) } }
    @Test fun aStrokeEndsAtThePostItReached() { val row = List(4) { P(80.0 * it, 0) }; fun n(l: Laid?) = l?.name { "KLMN"[it] }?.said
        assertEquals("segment KM", n(stroke(row, row[0], row[2]))); assertEquals("ray LN", n(stroke(row, row[1], P(270, 0)))); assertEquals("ray MK", n(stroke(row, row[2], P(-40, 0)))); assertEquals("ray KL", n(stroke(row, row[0], P(112, 4)))) }

    // ------------------------------------------------------------------------------------------------ the wells

    @Test fun theCheckedField() { val f = Field(listOf(P(4, 1), P(1, 4), P(2, 5)), listOf(P(0, 3), P(3, 6), P(5, 0), P(6, 3), P(2, 3), P(3, 3)), 3); assertEquals(3, f.need()); assertTrue(Wells.ok(f)); val d = Dig(f, 2)
        assertFalse(d.ask(Laid(1, 2, true, true))); assertEquals(listOf(2, 3, 4, 5), d.fits()); assertTrue(d.ask(Laid(1, 0, false, true))); assertEquals(listOf(2, 4), d.fits()); assertFalse(d.ask(Laid(0, 1))); assertEquals(listOf(2), d.fits())
        val q = LeftOver(d, 3); assertEquals("well 3", q.answer); assertNull(d.against(2)); assertEquals("segment AB", d.against(4)!!.first.name { 'A' + it }.said) }
    /** Every field can be settled by good play and not by segments or lines alone, whichever well is sweet; and it is made in no time. */
    @Test fun fieldsAreFair() { val r = Random(10); var most = 0; val t = System.nanoTime(); for (l in 0..5) repeat(40) { val f = Wells.field(r, l) { n -> assertTrue("level $l fell back", n > 0); most = maxOf(most, n) }; val (np, nw, ropes) = Wells.LEVELS[l]; assertEquals(np, f.posts.size); assertEquals(nw, f.wells.size); assertEquals(ropes, f.need()); assertTrue(Wells.ok(f)); assertEquals(nw + np, (f.wells + f.posts).toSet().size)
            for (s in f.wells.indices) { val d = Dig(f, s); val plan = Plans(f.asks().toIntArray()); while (d.fits().size > 1) { val m = plan.first(d.fits().fold(0) { x, i -> x or (1 shl i) })!!; d.ask(ropeFor(f, m)) }; assertEquals(listOf(s), d.fits()); assertTrue(d.asked.size <= ropes) } }
        for (l in 0..5) { var worst = 0L; repeat(60) { val s = System.nanoTime(); Wells.field(r, l); worst = maxOf(worst, System.nanoTime() - s) }; println("fields at $l: at worst ${worst / 1e6} ms") }
        println("fields: at most $most tries, ${(System.nanoTime() - t) / 240e6} ms each") }
    private fun ropeFor(f: Field, m: Int): Laid { for (a in f.posts.indices) for (b in f.posts.indices) if (a != b) for (l in listOf(Laid(a, b), Laid(a, b, false, true), Laid(a, b, true, true))) if (f.bits(l) == m) return l; error("no rope says $m") }
    @Test fun keptFieldsAreFairToo() { for (l in 0..3) { val f = Wells.kept(l); assertTrue("kept field $l needs ${f.need()} of ${f.ropes}, segments ${f.need(setOf(Sort.SEGMENT))}, lines ${f.need(setOf(Sort.LINE))}", Wells.ok(f)) } }
    /** Random ropes seldom settle a hard field: knowing pays. */
    @Test fun guessingLoses() { val r = Random(12); var sure = 0; val n = 600; val fs = List(30) { Wells.field(r, 5) }; repeat(n) { val f = fs[it % 30]; val d = Dig(f, r.nextInt(7)); repeat(3) { val (a, b) = f.posts.indices.shuffled(r); d.ask(Laid(a, b, r.nextBoolean(), r.nextBoolean())) }; if (d.fits().size == 1) sure++ }; assertTrue("random play was sure $sure of $n", sure < n * 0.3) }
    @Test fun twinsAreToldTruly() { val r = Random(13); repeat(300) { val all = (0..6).flatMap { x -> (0..6).map { P(x, it) } }.shuffled(r); val f = Field(all.take(2), all.drop(2).take(4), 1); assertEquals(f.need() == Field.NEVER, f.twins().isNotEmpty()) } }

    // ------------------------------------------------------------------------------------------------ proof, and the eye

    @Test fun tornMaps() { val r = Random(14); repeat(1000) { val m = TornMap.make(r); assertTrue(m.meet.x > TornMap.W + 1.5); for (one in listOf(true, false)) { val a = m.road(one, 0.0); val b = m.road(one, 6.0); assertTrue(b.y in 0.3..7.7 && a.y in 0.3..7.7); assertTrue(gap(m.meet, a, b) < 1e-9) }; assertTrue(m.road(false, 6.0).y - m.road(true, 6.0).y > 0.4); assertNotEquals(m.answer, m.said(P(8, 1))) } }
    @Test fun cameras() { val r = Random(15); repeat(500) { val c = Camera.make(r); assertEquals(2, c.answer.length); assertEquals(setOf(Bug.LOOKS), c.bugAnswers.keys); for (s in c.spots) assertEquals(s.off == 0.0 && (s.t < 0 || s.t > 2), s.name in c.answer); for (b in c.bugAnswers.values) assertNotEquals(c.answer, b) } }
    /** Within 5 cm at 20 m the pole is quite covered; a hand's width further it is not. */
    @Test fun hiding() { assertTrue(Sees.hidden(0.049, Sees.C)); assertFalse(Sees.hidden(0.06, Sees.C)); assertTrue(Sees.hidden(0.0, 80.0)); assertTrue(Sees.hidden(0.3, 80.0)); assertFalse(Sees.hidden(1.0, 80.0)); assertEquals(Sees.across(1.0, 20.0), atan(0.05) * 180 / PI, 1e-9) }
    @Test fun distancesInWords() { assertEquals("70 m", metres(70.0)); assertEquals("1 km", metres(1000.0)); assertEquals("100 km", metres(100_000.0)); assertEquals("10 000 000 km", metres(1e10)); assertEquals("1.5 km", metres(1500.0)) }
    @Test fun everyDifficultyIsMet() { val r = Random(16); val seen = HashSet<String>(); repeat(1200) { seen += Make.any(r, it / 1199.0, w).family }; assertEquals(8, seen.size) }

    /** Two walks: the stall that is free for both is where they cross, and nowhere else; once one walk ends at E no place is, and E is short of the other walk by what is said. */
    @Test fun twoWalksHaveOneFreePlace() { val r = Random(41); repeat(300) { val w = Make.twoWalks(r); assertEquals(0.0 to 0.0, w.adds(P.O, false)); assertEquals(900.0, w.a far w.b, 1e-6); assertTrue(gapToPiece(P.O, w.c, w.e) > 140); assertEquals(w.short.toDouble(), w.e far P.O, 1e-6); assertEquals(0.0, gap(w.e, w.c, w.d), 1e-6); assertEquals(0.0, w.adds(P.O, true).first, 0.0); assertEquals(2.0 * w.short, w.adds(P.O, true).second, 1e-6)
        for (x in -60..60) for (y in -60..60) { val p = P(x * 10.0, y * 10.0); val (a, b) = w.adds(p, false); if (a == 0.0 && b == 0.0) assertTrue("$p", p far P.O < 1e-6); val (c, d) = w.adds(p, true); assertFalse("$p is free for both", c == 0.0 && d == 0.0) }
        // Where a stall settles is never further from the finger than allowed, and it is free for a walk or right under the finger.
        repeat(40) { val p = P(r.nextDouble(-600.0, 600.0), r.nextDouble(-500.0, 500.0)); for (late in listOf(false, true)) { val s = w.settle(p, 38.0, late); assertTrue((s far p) <= 38 * 1.3 + 1e-6); val (a, b) = w.adds(s, late); assertTrue(s == p || a == 0.0 || b == 0.0); if (a > 0) assertTrue("+ 0 m must mean free: $a", a > 0.5); if (b > 0) assertTrue("$b", b > 0.5) } } } }
    /** Under the cloth one bead, and only one, is in the row of A and B; it is each of the three about as often. */
    @Test fun oneBeadBeyondTheCloth() { val r = Random(42); val who = IntArray(5); repeat(900) { val p = Make.covered(r); fun q(i: Int): P { return P(p.at[i], p.off[i]) }; val inRow = (2..4).filter { gap(q(it), q(0), q(1)) < 1e-9 }; assertEquals(listOf(p.who), inRow); who[p.who]++; assertTrue((0..1).all { p.at[it] < Covered.FROM } && (2..4).all { p.at[it] > Covered.TO }); val between = p.off.drop(2).sorted(); assertTrue(between.zipWithNext().all { (a, b) -> b - a > 0.05 }) }; assertTrue(who.drop(2).all { it > 220 }) }
    /** With B fallen, the ray can still be laid by another post, and so can the ray the other way. What is said of a rope that is not it is true. */
    @Test fun aRayWithoutItsSecondPost() { val r = Random(43); var also = 0; repeat(600) { val q = Make.fallen(r); val stand = q.posts.filter { it.name != 'B' }.map { it.name }; val good = stand.filter { it != 'A' && q.same(Name(Sort.RAY, 'A', it)) }; val bad = stand.filter { it != 'A' && !q.same(Name(Sort.RAY, 'A', it)) }; assertTrue(good.isNotEmpty() && bad.isNotEmpty())
        for (a in stand) for (b in stand) if (a != b) for (s in Sort.entries) { val n = Name(s, a, b); val under = q.posts.filter { p -> p.name !in "AB" && Rule.TRUE.on(s, (p.t - q.t(a)) / (q.t(b) - q.t(a))) }.map { it.name }; assertEquals(under, q.under(n)); if (q.same(n)) { assertEquals(text(under), q.answer); continue }; val said = q.unlike(n); if ("the other way" in said) { also++; assertEquals('A', a); assertTrue((q.t(b) - q.t('A')) * (q.t('B') - q.t('A')) < 0) }; assertFalse("$n: $said", "starts at A. Ray AB starts at 'A'" in said) } }; assertTrue(also > 100) }
    /** On the map a finger within its own thickness of the row is on it; further off she is really beside it, and never out of the picture. */
    @Test fun whereAFingerSendsHer() { for (x in 0..80) for (y in -40..40) { val p = onMap(P(x.toDouble(), y / 2.0), 3.0); assertTrue(p.x in CLOSE..FAR); assertTrue(abs(Sees.across(p.y, p.x)) < 4.8); if (abs(y / 2.0) <= 3.0) assertEquals(0.0, p.y, 0.0) else assertTrue("$x $y", p.y * y > 0) }
        for (z in 11..62) assertTrue(Sees.hidden(0.0, z.toDouble())); assertFalse(Sees.hidden(0.0, 9.0)) }
    /** A pin may be too near or too far along the roads, and is told so with its sign, so that a learner's eye is not judged to lean one way. */
    @Test fun aPinHasTwoSides() { val r = Random(44); repeat(300) { val m = TornMap.make(r); assertEquals(0.0, m.past(m.meet), 1e-9); assertEquals(0.0, m.beside(m.meet), 1e-9); assertTrue(m.past(m.meet + P(1, 0)) > 0.8); assertTrue(m.past(m.meet - P(1, 0)) < -0.8); assertTrue(m.beside(m.meet + P(0, 1)) > 0.8) } }
}
