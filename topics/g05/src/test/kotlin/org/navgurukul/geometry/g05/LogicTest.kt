package org.navgurukul.geometry.g05

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import org.navgurukul.geometry.core.geo.Fact
import org.navgurukul.geometry.core.geo.Figure
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.Reasoner
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.World
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

class LogicTest {
    private val rng = Random(11)
    /** The corner at [p] of a line that reads [t], measured on real points. */
    private fun measured(p: Place, t: Double, b: Double): Double = angle(P.polar(1.0, b + if (p.ahead) 0.0 else 180.0), P.O, P.polar(1.0, b + t + if (p.left) 0.0 else 180.0))

    @Test fun cornersAreWhatADrawingShows() { for (i in 0 until 4000) { val t = rng.nextInt(20, 161); val b = rng.nextDouble(360.0); for (p in Place.entries) { assertEquals(corner(p, t).toDouble(), measured(p, t.toDouble(), b), 1e-6); assertEquals(t, reading(p, corner(p, t))); assertEquals(p.by(t.toDouble()), measured(p, t.toDouble(), b), 1e-6)
        // The fan is drawn between the road and the line, and its middle lies inside.
        val from = p.from(t.toDouble()); val ends = setOf(norm(from).roundToInt() % 360, norm(from + p.by(t.toDouble())).roundToInt() % 360); assertEquals(setOf(if (p.ahead) 0 else 180, (t + if (p.left) 0 else 180) % 360), ends) }; assertEquals(corner(Place.AL, t), corner(Place.AL.across, t)); assertEquals(corner(Place.AR, t), corner(Place.AR.across, t)) } }

    @Test fun meetingsAreWhereTheLinesMeet() { for (i in 0 until 5000) { val t1 = rng.nextInt(20, 161).toDouble(); val t2 = rng.nextInt(20, 161).toDouble(); val gap = rng.nextDouble(10.0, 80.0); val b = rng.nextDouble(360.0); val p = P.O; val q = P.polar(gap, b); val m = meeting(t1, t2, gap); val real = meet(p, p + P.polar(1.0, b + t1), q, q + P.polar(1.0, b + t2))
        if (t1 == t2) { assertNull(m); continue }; m!!; assertNotNull(real); val on = p + P.polar(m.out * (if (m.left) 1 else -1), b + t1); assertTrue("$t1 $t2", on far real!! < 1e-6 * (1 + m.out)); assertEquals(m.deg, angle(p, real, q), 1e-6)
        // They come together on the side where the inside corners make less than 180.
        val inside = if (m.left) t1 + (180 - t2) else (180 - t1) + t2; assertTrue(inside < 180) } }
    @Test fun numbersOfTheBrief() { assertEquals(325, meeting(64.0, 58.0)!!.metres); assertFalse(meeting(64.0, 58.0)!!.left); assertEquals(668, meeting(64.0, 61.0)!!.metres); assertEquals(2042, meeting(64.0, 63.0)!!.metres); assertEquals("2,674 m", metres(2674.2))
        val b = Boards.CHECKED; assertEquals(listOf(setOf('A', 'B', 'D')), b.fleets); val c = b.clash(setOf('A', 'C'))!!; assertEquals(91, c.out.roundToInt()); assertTrue(c.left); assertEquals(52, c.deg); val e = b.clash(setOf('A', 'E'))!!; assertEquals(2674, e.out.roundToInt()); assertFalse(e.left); assertEquals(3, e.deg)
        assertEquals(Sent.MOST, b.judge(setOf('A', 'B', 'D'))); assertEquals(Sent.FEWER, b.judge(setOf('A', 'B'))); assertEquals(Sent.CLASH, b.judge("ABDE".toSet())); assertEquals(Sent.NOBODY, b.judge(setOf('A'))) }

    /** The reasoner knows nothing of readings: it must agree about every pair of corners. A, B on the lower line, C, D on the upper, P and Q the crossings, R beyond Q. */
    @Test fun theReasonerAgrees() { val t = 64.0; val b = 80.0; val p = P.O; val q = P.polar(4.0, b); val fig = Figure().free("P", p).free("Q", q).free("A", p + P.polar(3.0, b + t)).free("C", q + P.polar(3.0, b + t)).free("D", q - P.polar(3.0, b + t)).free("B", p - P.polar(3.0, b + t)).join("PQ", "PA", "QC", "QD", "PB")
        val lines = listOf(Fact.read("A-P-B")!!, Fact.read("C-Q-D")!!); val given = lines + Fact.read("PA ∥ QC")!!; val r = Reasoner(given, fig); assertTrue("alternate", r.follows(Fact.read("∠APQ = ∠DQP")!!)); assertTrue("co-interior", r.follows(Fact.read("∠APQ + ∠CQP = 180")!!)); assertFalse("same side is not equal", r.follows(Fact.read("∠APQ = ∠CQP")!!)); val free = Reasoner(lines, fig); assertFalse("nothing without the promise", free.follows(Fact.read("∠APQ = ∠DQP")!!)); assertTrue("and back again", Reasoner(lines + Fact.read("∠APQ = ∠DQP")!!, fig).follows(Fact.read("PA ∥ QC")!!)) }

    @Test fun questionsAreSoundAndSoAreTheWrongRules() { val seen = HashMap<String, Int>(); val bugs = HashSet<String>(); val worlds = Life.entries.map { World(mapOf(it to 9.0)) }
        for (i in 0 until 20000) { val want = rng.nextDouble(); val q = Make.near(rng, want, worlds.random(rng)); seen.merge(q.family, 1, Int::plus); bugs += q.bugAnswers.keys; assertTrue("$q", q.difficulty in 0.0..1.0); val b = rng.nextDouble(360.0)
            when (q) {
                is OtherCorner -> { assertTrue(q.a in 25..155 && abs(q.a - 90) > 10); assertEquals("$q", q.truth.toDouble(), measured(q.to, q.t.toDouble(), b), 1e-6); assertEquals("$q", q.a.toDouble(), measured(q.from, q.t.toDouble(), b), 1e-6); if (q.pair == Pair2.COINTERIOR) assertEquals(180, q.a + q.truth); if (q.pair == Pair2.CARRIED || q.pair == Pair2.ALTERNATE) assertEquals(q.a, q.truth) }
                is EverMeet -> { val m = meeting(q.t1.toDouble(), q.t2.toDouble()); assertEquals("$q", if (m == null) "never" else "meet", q.answer); assertEquals(q.c1.toDouble(), measured(q.p1, q.t1.toDouble(), b), 1e-6); assertEquals(q.c2.toDouble(), measured(q.p2, q.t2.toDouble(), b), 1e-6); assertEquals("never", q.bugAnswers[Bug.TOUCH]); assertEquals(if (q.c1 == q.c2) "never" else "meet", q.bugAnswers[Bug.PROVES]); assertTrue(q.t1 == q.t2 || abs(q.t1 - q.t2) in 2..40)
                    assertEquals("too wide or too narrow", q.c1 - measured(q.p1, q.t2.toDouble(), b), q.spare.toDouble(), 1e-6)
                    for (x in 0..6) { val c = q.copy(bearing = rng.nextDouble(20.0, 160.0)); if (c.bugAnswers[Bug.LEVEL] == "never") assertTrue(c.never) } }
                is TurnToFit -> { assertNull(meeting(q.t1.toDouble(), (q.t2 + q.turn).toDouble())); assertTrue(abs(q.turn) in 1..40); assertTrue(q.bugAnswers.values.none { it == q.answer }); assertEquals(q.way, q.answer.contains(' ')); for (s in -30..30) if (s != q.turn && s != 0 && q.t2 + s in 1..179) { assertNotNull(meeting(q.t1.toDouble(), (q.t2 + s).toDouble())); assertTrue(q.say(s) != q.answer || !q.way) } }
                is EnoughToKnow -> { assertEquals(q.marks || q.same, q.answer != "can't tell"); if (q.marks) assertEquals(reading(q.from, q.a), q.t2) else assertTrue(reading(q.from, q.a) != q.t2 || q.same); if (q.known) assertEquals(q.worked.toDouble(), measured(q.to, reading(q.from, q.a).toDouble(), b), 1e-6) }
                is Bend -> { assertTrue(q.p in 20..75 && q.q in 20..75 && q.p + q.q <= 150 && abs(q.p - q.q) >= 5); assertEquals(if (q.findQ) q.q else q.p + q.q, q.answer.toInt()); assertTrue(q.bugAnswers.values.all { abs(it.toInt() - q.truth) >= 5 && it.toInt() > 0 }) }
                is WhichFleet -> { assertEquals(1, q.board.fleets.size); assertTrue(q.board.tracks.size in 3..6); assertEquals(Sent.MOST, q.board.judge(q.answer.toSet())); assertTrue(q.board.tracks.all { q.board.shown(it) in 20..160 }) } }
            assertTrue("$q", q.bugAnswers.values.none { it.isEmpty() }) }
        assertEquals(6, seen.size); assertTrue("$seen", seen.values.all { it > 700 }); assertEquals(Bug.ALL.toSet(), bugs) }
    @Test fun difficultyIsWhatWasAskedFor() { for (d in listOf(0.1, 0.3, 0.5, 0.7, 0.9)) { val got = List(600) { Make.near(rng, d, World()).difficulty }; assertTrue("$d: ${got.average()}", abs(got.average() - d) < 0.09) } }

    @Test fun boardsHaveOneBestFleet() { for (level in 1..7) for (i in 0 until 700) { val b = Boards.make(level, rng); assertEquals(level, b.level); assertEquals("$b", 1, b.fleets.size); val best = b.fleets[0]; assertTrue(best.size >= 2 && best.size < b.tracks.size); assertTrue("$b", b.tracks.all { b.shown(it) in 20..160 && (it.lamp2 == null || b.shown2(it) in 20..160) })
        // By force: every group of tracks, judged by where the lines really meet.
        var most = 0; for (mask in 1 until (1 shl b.tracks.size)) { val g = b.tracks.filterIndexed { k, _ -> mask shr k and 1 == 1 }; if (g.size < 2) continue; val safe = g.indices.all { x -> (x + 1 until g.size).all { y -> val p = b.foot(g[x]); val q = b.foot(g[y]); val u = P.polar(1.0, 90.0 + g[x].t); val v = P.polar(1.0, 90.0 + g[y].t); abs(u.x * v.y - u.y * v.x) < 1e-9 && (p far q) > 1 } }; assertEquals("$b $g", safe, b.clash(g.map { it.name[0] }.toSet()) == null); if (safe) most = maxOf(most, g.size) }; assertEquals("$b", most, best.size)
        if (level == 3) assertTrue("matching numbers must not win", b.sameNumbers()?.toSet() != best); if (level == 6) { val (g, f) = b.turnGoal!!; assertEquals(Sent.MOST, b.judge(f + g.first, mapOf(g.first to g.second))); assertEquals(Sent.FEWER, b.judge(f)); val far = b.tracks.first { it.name[0] !in f && it.name[0] != g.first }; assertEquals(Sent.WIDER, b.judge(f + far.name[0], mapOf(far.name[0] to b.by(f.first()).t - far.t))) }
        if (level == 7) { val a = b.by('A'); val hit = meet(P.O, P(0, 1), b.second, b.second + P.polar(1.0, 90.0 - b.plus!!)); assertNotNull(hit); val onSecond = angle(P.polar(1.0, 90.0 - b.plus!!), P.O, P.polar(1.0, 90.0 + a.t)); assertEquals("a second road that leans right adds its lean", onSecond, (a.t + b.plus!!).toDouble().let { if (it > 180) 360 - it else it }, 1e-6) } } }
    @Test fun guessingRarelyWins() { var random = 0; var same = 0; val n = 4000; for (i in 0 until n) { val b = Boards.make(3, rng); val g = b.tracks.filter { rng.nextBoolean() }.map { it.name[0] }.toSet(); if (g.size > 1 && b.judge(g) == Sent.MOST) random++; if (b.sameNumbers()?.let { b.judge(it.toSet()) } == Sent.MOST) same++ }; assertTrue("$random", random < n * 0.07); assertEquals(0, same) }

    @Test fun zigzagsAndRoutesClose() { for (i in 0 until 3000) { val z = Zigzag.two(rng); assertTrue(z.fits); val (c0, c1, c2, c3) = z.corners; assertEquals(c1 - c0, c2 - c3); assertTrue(z.legs.all { it in 0.0..180.0 }); val d = rng.nextInt(-30, 31).toDouble(); val parts = listOf(c0, c1 - c0, c3); val r = Route(parts, d, androidx.compose.ui.geometry.Size(700f, 800f), 2f)
        for (route in listOf(r, Route(listOf(c0, c3), d, androidx.compose.ui.geometry.Size(700f, 800f), 2f))) { fun dir(a: Int, b: Int) = dirOf(route.points[b] - route.points[a])
            val n = route.points.size
            for (k in 1..route.bends) { val open = abs(step(dir(k, k - 1), dir(k, k + 1))); assertEquals(route.whole(k).toDouble(), open, 0.1); for (c in route.cut(k)) { val end = c.from + c.by; assertTrue(abs(step(end, dir(k, k - 1))) < 0.1 || abs(step(end, dir(k, k + 1))) < 0.1) } }
            assertEquals(0.0, step(route.ends[0].from + route.ends[0].by, dir(0, 1)), 0.1); assertEquals(0.0, step(route.ends[1].from + route.ends[1].by, dir(n - 1, n - 2)), 0.1) } } }

    /** Every path the borrowed line is asked about: it lies well inside the board, also on a short phone, and the corner at a line that slants [Route.tip] off is the one that is written there. */
    @Test fun aBentPathStaysOnTheBoard() { val sizes = listOf(Triple(720f, 920f, 2f), Triple(720f, 800f, 2f), Triple(720f, 520f, 1.6f), Triple(720f, 400f, 1.2f)); for (i in 0 until 4000) { val b = Make.bend(rng, false, false); val z = Zigzag.two(rng).corners; val tip = if (i % 3 == 0) 0 else rng.nextInt(4, 9) * if (b.q < 30 || rng.nextBoolean()) 1 else -1; val d = rng.nextDouble(-32.0, 32.0) + if (rng.nextBoolean()) 180 else 0; val (w, h, u) = sizes[i % 4]
        for (r in listOf(Route(listOf(b.p, b.q), d, Size(w, h), u, tip), Route(listOf(z[0], z[1] - z[0], z[3]), d, Size(w, h), u))) { val ps = r.points; assertTrue("$d ${r.parts} in $w x $h: $ps", ps.all { it.x in 50 * u..w - 50 * u && it.y in 30 * u..h - 30 * u })
            val hi = ps.last(); val leg = dirOf(ps[ps.size - 2] - hi); val line = if (r.bends == 1) d + r.tip else d + 180; val written = r.parts.last() + r.tip; assertTrue(written in 20..85); assertEquals(written.toDouble(), abs(step(line, leg)), 0.1); assertEquals(r.tip == 0, abs(step(line, d)).let { minOf(it, 180 - it) } < 1e-6)
            // What the learner is told: the part of the bend beyond the borrowed line is as wide as the corner at the last line exactly when the two lines never meet.
            assertEquals(r.tip == 0, r.parts.last() == written) } } }
    /** Two corners for the bet from numbers alone: never in the same place, and they settle the matter on which side the tracks meet. */
    @Test fun twoMeasuredCornersSettleIt() { for (t in (54..74) + (106..126)) for (off in listOf(-5, -4, -3, 3, 4, 5)) for (spot in listOf(Place.BL, Place.AR, Place.BR)) { val told = corner(spot, t + off); val q = EverMeet(Place.AL, t, spot, told, 88, 88); assertEquals("meet", q.answer); assertEquals(t + off, q.t2); assertEquals(off > 0, meeting(t.toDouble(), (t + off).toDouble())!!.left)
        // "Beside it a straight road leaves …", or "straight through from it is … too": what the place above on the left really reads.
        assertEquals((if (spot.kind == 1) 180 - told else told).toDouble(), measured(Place.AL, (t + off).toDouble(), 77.0), 1e-6); assertEquals(spot.kind == 1, spot.ahead != Place.AL.ahead != (spot.left != Place.AL.left)) } }
    /** What is said to somebody who laid the second track a little wrong: too little means they meet ahead, too much behind, and turning it the way that is asked for ends at 180°. */
    @Test fun turningTheTrackTheWayThatIsSaid() { for (t in 60..118) for (d in -14..14) { if (d == 0) continue; val w = Walk(t, d); val sum = w.c1 + w.c2; assertEquals(180 - d, sum); assertEquals(d > 0, w.meet!!.left); assertEquals("make it more", d > 0, sum < 180); assertTrue(w.c2 in 40..140); assertTrue("the walk is not endless", w.end / maxOf(150.0, w.end / 5) <= 5.01) } }

    @Test fun walksEndWhereTheRopeRunsOut() { for (t in 60..118) for (d in listOf(-8, -5, -3, 0, 3, 4, 6, 7, 25, 30)) { val w = Walk(t, d); assertEquals(40 * kotlin.math.sin(t * RAD), w.rope(40 * kotlin.math.cos(t * RAD)), 1e-9); val m = w.meet; if (d == 0) { assertNull(m); assertEquals(w.rope(0.0), w.rope(600.0), 1e-9); assertEquals(180, w.c1 + w.c2) } else if (d > 0) { assertTrue(m!!.left); assertEquals(0.0, w.rope(m.out), 1e-6); assertTrue(w.c1 + w.c2 < 180); assertTrue(w.end > w.start) } else { assertFalse(m!!.left); assertEquals(0.0, w.rope(-m.out), 1e-6); assertTrue(w.rope(200.0) > w.rope(0.0)); assertTrue(w.c1 + w.c2 > 180) }
        // The rope is square to the first track and its other end is on the second.
        for (far in listOf(30.0, 90.0)) { val p = P.polar(-20.0, 0.0) + P.polar(far, t.toDouble()); val q = P.polar(20.0, 0.0) + P.polar(w.other(far), (t + d).toDouble()); assertEquals(0.0, (q - p) dot P.polar(1.0, t.toDouble()), 1e-6); assertEquals(abs(w.rope(far)), p far q, 1e-6) } } }

    @Test fun proofsHold() { for (i in 0 until 4000) { val t = Torn.make(rng); val a = P(0, 0); val b = P(0, 1); val m = meet(a, a + P.polar(1.0, t.low.toDouble()), b, b + P.polar(1.0, t.high.toDouble())); assertEquals(m == null, t.never); if (m != null) assertEquals(if (m.x > 0) "right" else "left", t.answer); val g = rng.nextInt(50, 131).toDouble(); val (x, y) = t.reads(g); assertEquals(t.never, abs(x - y) < 1e-9)
        val r = TwoBends.make(rng); assertEquals(0.0, r.ends(r.same.first, r.same.second).let { minOf(it, 360 - it) }, 1e-9); assertEquals(180.0, r.ends(r.back.first, r.back.second), 1e-9); for (c in listOf(r.c, 180 - r.c)) for (l in listOf(true, false)) { val e = r.ends(c, l).let { minOf(it, 360 - it) }; if (c to l != r.same) assertTrue(e > 1); if (c to l != r.back) assertTrue(e < 179) }
        val s = Leaning.make(rng); val lean = reading(s.at3, s.c3) != s.level; assertEquals(s.third, lean); assertEquals(!s.third, reading(s.at2, s.c2) != s.level); val bent = reading(if (s.third) s.at3 else s.at2, if (s.third) s.c3 else s.c2); val left = P.polar(1.0, 180.0 - s.level + bent); assertEquals("the ball goes to the low end", if (left.y > 0) "right" else "left", s.rolls); assertEquals("${s.shelf} ${s.rolls}", s.answer)
        val at = if (s.third) s.at3 else s.at2; assertEquals("what a level shelf would make", s.needs.toDouble(), measured(at, s.level.toDouble(), 180.0 - s.level), 1e-6); assertTrue(abs(s.needs - s.has) in 2..4 && s.has in 60..120)
        // All corners taken to be alike: the shelf whose number is not the level one's, read as if in the level one's place.
        s.byNumbers?.let { x -> val k = x[0].digitToInt(); assertTrue((if (k == 2) s.c2 else s.c3) != s.level && (if (k == 2) s.c3 else s.c2) == s.level); val c = if (k == 2) s.c2 else s.c3; val l = P.polar(1.0, 180.0 - s.level + c); assertEquals(if (l.y > 0) "right" else "left", x.substringAfter(' ')) } } }
    @Test fun ladderOfTheBrief() { val s = Leaning(108, 2, true, Place.BR, Place.AR); assertEquals(108, s.c2); assertEquals(74, s.c3); assertEquals("3 right", s.answer); assertEquals("3 right", s.byNumbers); val r = Leaning(108, -2, true, Place.BR, Place.AR); assertEquals(70, r.c3); assertEquals("3 left", r.answer); assertEquals("3 right", r.byNumbers); assertEquals(72, r.needs) }
    @Test fun jobsAreTrue() { for (i in 0 until 2000) for (j in Job.four(rng)) { val m = meeting(j.t1.toDouble(), j.t2.toDouble()); assertEquals(j.know == 2, m != null); if (j.know == 1) { assertEquals("never", j.quest.answer); assertEquals("corners that match are equal", j.c1, j.c2) }; if (j.know == 0) assertEquals("${j.c2}", j.quest.answer); if (j.know == 2) assertEquals("can't tell", j.quest.answer) } }
    /** Every name and every lamp of a board can be read: inside the picture, and clear of each other. Drawn at two pixels to a dp. */
    @Test fun boardsCanBeRead() { val r = Random(4); val said = ArrayList<String>(); var n = 0
        for (high in listOf(1060f, 860f)) for (big in listOf(1f, 1.3f)) for (level in listOf(1, 2, 3, 4, 6, 7)) { var off = 0; var over = 0; var cut = 0; var behind = 0; repeat(60) { n++; val (b, way) = readable(big) { Boards.make(level, r).let { it to 90 + r.nextDouble(-20.0, 20.0) + (it.plus ?: 0) / 2.0 } }; assertEquals(level, b.level); val size = Size(720f, high); val u = 2f; val g = Ground(b, way, size, u, big); val plot = g.near.plot(size)
            val names = b.tracks.map { g.disc(it, Hands()) }; val lamps = b.tracks.flatMap { k -> val c = plot.at(g.feet.getValue(k.name[0])); val road = if (k.second) g.b - b.plus!! else g.b; val w = g.way(k, Hands()); listOf(g.thread(c, road, w - road, k.lamp) to g.lamp(c, road, w - road, k.lamp, g.more(k))) + (k.lamp2?.let { p -> val d = plot.at(g.second!!.first); listOf(g.thread(d, g.second.second, w - g.second.second, p) to g.lamp(d, g.second.second, w - g.second.second, p, g.more2(k))) } ?: emptyList()) }
            val half = 23 * big * u; if (lamps.any { (_, p) -> p.x < half || p.x > size.width - half || p.y < 14 * u || p.y > size.height - 14 * u } || names.any { it.x < 16 * u || it.x > size.width - 16 * u || it.y < 16 * u || it.y > size.height - 16 * u }) off++
            val things = names.map { it to 16f } + lamps.map { it.second to 23 * big }; for (i in things.indices) for (j in 0 until i) { val (p, x) = things[i]; val (q, y) = things[j]; if (abs(p.x - q.x) < (x + y) * u && abs(p.y - q.y) < ((if (x == 16f) 16f else 14 * big) + if (y == 16f) 16f else 14 * big) * u) over++ }
            fun side(a: Offset, c: Offset, p: Offset) = (c.x - a.x) * (p.y - a.y) - (c.y - a.y) * (p.x - a.x)
            for (i in lamps.indices) for (j in 0 until i) { val (a, c) = lamps[i]; val (p, q) = lamps[j]; if (side(a, c, p) * side(a, c, q) < 0 && side(p, q, a) * side(p, q, c) < 0) cut++ }
            for ((i, l) in lamps.withIndex()) for ((j, o) in things.withIndex()) if (j != names.size + i && (0..20).any { s -> val p = l.first + (l.second - l.first) * (s / 20f); abs(p.x - o.first.x) < (o.second - 1) * u && abs(p.y - o.first.y) < (if (o.second == 16f) 15f else 13 * big) * u }) behind++ }
            // Large letters on a full board cannot always be kept apart, but nearly always.
            if (if (big == 1f) off + over > 1 || cut + behind > 2 else off + over + cut + behind > 10) said += "of 60 boards, level $level, ${(high / 2).roundToInt()} dp high, letters $big: $off off the picture, $over covered, $cut threads crossed, $behind behind something" }
        assertEquals(1440, n); assertTrue(said.joinToString("\n"), said.isEmpty()) }
    /** The boards of a question are chosen to be read as well: at some way of the road nothing is in the way. */
    @Test fun askedBoardsCanBeRead() { val r = Random(5); var bad = 0; repeat(300) { i -> val b = Make.fleet(r, 3 + i % 4, i % 3 == 0, false).board; val way = readable(1f) { b to 90 + r.nextDouble(-20.0, 20.0) }.second; if (Ground(b, way, Size(720f, 1060f), 2f).tangle >= 3f) bad++ }; assertTrue("$bad of 300", bad <= 6) }
    @Test fun distancesInEveryWorld() { for (s in Skin.entries) for (d in listOf(0.5, 12.0, 40.0, 325.0, 2042.0, 90000.0)) assertTrue(Regex("[\\d,.]+ (cm|m)").matches(s.away(d))); assertEquals(Life.entries.size, Skin.entries.sumOf { it.lives.size }) }
}
