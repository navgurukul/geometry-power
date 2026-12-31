package org.navgurukul.geometry.g12

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.foot
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.simple
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.core.geo.Reason
import kotlin.math.abs
import kotlin.random.Random

class LogicTest {
    private val r = Random(12)
    private fun wild() = para(3 + 9 * r.nextDouble(), 3 + 9 * r.nextDouble(), 25 + 130 * r.nextDouble()).let { ps -> val t = 360 * r.nextDouble(); ps.map { spin(it, P.O, t) } }

    /** The tray of the story: level all the way when the sides match, level for one moment when they do not. */
    @Test fun theTray() { val good = Rig(); for (x in -500..500) { val p = good.at(x / 10.0)!!; assertEquals(0.0, p.tilt, 1e-9); assertEquals(12.0, p.b far p.c, 1e-9); assertEquals(10.0, p.c far p.d, 1e-9) }
        val neat = Rig(hole = 8.0); assertEquals(11.5, neat.levelAt, 0.05); assertEquals(0.0, neat.at(neat.levelAt)!!.tilt, 1e-9); for ((by, want) in listOf(5 to 2.5, 10 to 5.0)) assertEquals(want, neat.at(neat.levelAt + by)!!.tilt, 0.1)
        for (x in -50..400) { val p = neat.at(x / 10.0)!!; assertEquals(8.0, p.b far p.c, 1e-9); assertEquals(10.0, p.c far p.d, 1e-9) }
        val steps = (8..13).map { Rig(hole = it.toDouble()).at(40.0)!!.tilt }; assertEquals(listOf(15L, 12, 8, 4, 0), steps.take(5).map { Math.round(it) }); assertTrue("one hole too far tips it the other way: $steps", steps[5] < -2) }
    /** A trunk to be built: the right arm and the right pins stay level wherever they go, and every other choice tips so far that anyone sees it, whatever the learner is told to change. */
    @Test fun trunksToBuild() { for (o in Order.ALL) { assertTrue("${o.arms} ${o.pins}", o.arm in o.arms && o.base in o.pins && o.arms.size == 4 && o.pins.size == 4); assertTrue("the other number is there too, for whoever mixes them up", o.base in o.arms && o.arm in o.pins)
        for (right in o.arms) for (hole in o.pins) { val rig = o.rig(right, hole); val (lo, hi) = rig.reach(); assertTrue("$right $hole reaches $lo to $hi", lo < 0 && hi >= 15); val tilts = (lo.toInt()..hi.toInt()).map { x -> val q = rig.at(x.toDouble())!!; assertEquals(o.arm.toDouble(), q.a far q.b, 1e-9); assertEquals(right.toDouble(), q.c far q.d, 1e-9); assertEquals(hole.toDouble(), q.b far q.c, 1e-9); assertEquals(o.base.toDouble(), q.a far q.d, 1e-9); abs(q.tilt) }
            assertEquals(if (right != o.arm) "arm" else if (hole != o.base) "pins" else null, o.wrong(right, hole)); if (o.wrong(right, hole) == null) assertTrue(tilts.all { it < 1e-9 }) else assertTrue("$right and $hole with ${o.base}, ${o.arm} tips only ${tilts.max()}", tilts.max() > Order.TIPS) } } }
    @Test fun theFingerLeadsTheArm() = repeat(500) { val x = r.nextInt(-60, 60).toDouble(); assertEquals(x, leanTo(P(10 * kotlin.math.sin(rad(x)), 10 * kotlin.math.cos(rad(x)))), 1e-9) }
    /** The threads of the story, 15.6 both, become 11.9 and 18.6. */
    @Test fun threadsOfTheTray() { val a = Rig().at(0.0)!!; assertEquals(15.6, a.a far a.c, 0.05); assertEquals(15.6, a.b far a.d, 0.05); val b = Rig().at(25.0)!!; assertEquals(listOf("11.9", "18.6"), listOf(b.a far b.c, b.b far b.d).sorted().map(::tidy)); assertTrue(mid(b.a, b.c).near(mid(b.b, b.d), 1e-9)) }

    /** The big idea: half a turn about M lands every part on its match, and so they are equal. */
    @Test fun halfATurnExplainsIt() = repeat(3000) { val ps = wild(); val m = middle(ps); val at = "ABCDM".toList().zip(ps + m).toMap(); for (part in HalfTurn.SIDES + HalfTurn.CORNERS + HalfTurn.HALVES) { val to = HalfTurn.image(part); assertEquals(part, HalfTurn.image(to)); assertTrue(to != part)
        fun size(s: String): Double { return s.map { at.getValue(it) }.let { if (it.size == 3) angle(it[0], it[1], it[2]) else it[0] far it[1] } }; assertEquals(size(part), size(to), 1e-7); assertEquals(HalfTurn.name(part.map { c -> "ABCDM".first { at.getValue(it).near(spin(at.getValue(c), m, 180.0), 1e-9) } }.joinToString("")), to) } }
    @Test fun promisesAreKeptByEveryParallelogram() = repeat(2000) { val ps = wild(); for (p in Promise.entries) if (p != Promise.THREADS) assertTrue("$p", Tray.kept(ps, listOf(p))) }
    /** Sixteen pairs leave no choice. All the others, and every single promise, can be kept by something that is plainly no parallelogram. */
    @Test fun whichPromisesForceIt() { assertEquals(16, Tray.FORCED.size); assertEquals(36, Tray.PAIRS.size)
        for (ps in Promise.entries.map { setOf(it) } + Tray.PAIRS) { val b = Tray.breaker(ps, Random(5), if (Tray.must(ps)) 160 else 600); if (Tray.must(ps)) assertNull("$ps should force it: $b", b) else { assertNotNull("nothing breaks $ps", b); assertTrue(Tray.kept(b!!, ps) && Tray.spoiled(b) && Tray.fair(b) && simple(b)) } } }
    /** The brief's trap: small grids show no breaker, but there is one. */
    @Test fun sidesAndCornersAreNotEnough() { val q = listOf(P(0, 0), P(10, 0), P(13.95, 1.17), P(5.61, 6.69)); assertTrue(Tray.kept(q, listOf(Promise.SAME_AB, Promise.CORNER_B), 0.05) || Tray.kept(q, listOf(Promise.SAME_AB, Promise.CORNER_A), 0.05)); assertTrue(Tray.spoiled(q)) }
    @Test fun pullingKeepsPromises() { var moved = 0; repeat(1500) { val from = para(9.0, 7.0, 68.0); val ps = (if (r.nextBoolean()) Tray.PAIRS.random(r) else setOf(Promise.entries.filter { it != Promise.THREADS }.random(r))); if (Promise.THREADS in ps) return@repeat; val k = r.nextInt(4); val to = from[k] + P.polar(4 * r.nextDouble(), 360 * r.nextDouble()); val q = Tray.pull(from, k, to, ps) ?: return@repeat
        moved++; assertTrue(q[k].near(to, 1e-9)); assertTrue(Tray.kept(q, ps, 1e-5)); if (Tray.must(ps)) assertTrue("$ps ${Tray.miss(q)}", Tray.miss(q) < 0.01) }; assertTrue("$moved", moved > 900) }

    /** Any four corners, even with sides crossed: the middles make a parallelogram, and one lap round it is as long as both diagonals. */
    @Test fun middlesOfAnything() = repeat(5000) { val q = List(4) { P(r.nextDouble() * 20, r.nextDouble() * 20) }; val m = middles(q); assertTrue((m[0] + m[2]).near(m[1] + m[3], 1e-9)); assertEquals((q[0] far q[2]) + (q[1] far q[3]), m.indices.sumOf { m[it] far m[(it + 1) % 4] }, 1e-9) }
    /** A shape rubbed out: from the first corner through every dot and as far again, it closes; and wherever the leash lets that corner go, no corner leaves the page. */
    @Test fun drawnBack() { repeat(600) { val gone = lost(r); val dots = middles(gone); assertTrue("the dots are plainly no line", dots.indices.all { i -> val a = angle(dots[(i + 3) % 4], dots[i], dots[(i + 1) % 4]); a in 40.0..140.0 }); val back = around(dots, gone[0]); for (i in 0..3) assertTrue(back[i].near(gone[i], 1e-9)); for (w in listOf(360.0 to 330.0, 360.0 to 480.0, 420.0 to 560.0)) { val lo = P(gone.minOf { it.x }, gone.minOf { it.y }); val hi = P(gone.maxOf { it.x }, gone.maxOf { it.y }); val k = minOf(1.0, (w.first - 110) / (hi.x - lo.x), (w.second - 110) / (hi.y - lo.y)); val on = gone.map { (it - (lo + hi) / 2.0) * k + P(w.first / 2, w.second / 2) }; val d = middles(on); val l = leash(d, on[0], w.first, w.second, 16.0)
        assertTrue("room to pull: $l", (l.second.x - l.first.x) > 60 && (l.second.y - l.first.y) > 60); repeat(8) { val a = l.first + P(r.nextDouble() * (l.second.x - l.first.x), r.nextDouble() * (l.second.y - l.first.y)); val q = around(d, a); for (i in 0..3) { assertTrue(mid(q[i], q[(i + 1) % 4]).near(d[i], 1e-9)); assertTrue("$q leaves the page", q[i].x in 15.9..w.first - 15.9 && q[i].y in 15.9..w.second - 15.9) } }
        var from = on[0]; repeat(3) { val to = open(d, from, l, r); assertTrue("moved for someone, it goes somewhere", (to far from) > 12); from = to } } } }
    /** The pin of a half turn is half-way from each corner to its twin, clear of both papers; a pin that is off throws every corner twice as far aside. */
    @Test fun pinsToFind() = repeat(2000) { val ps = listOf(P.O, P(4 + 2 * r.nextDouble(), 0.0), P(1 + 4 * r.nextDouble(), 2 + 2 * r.nextDouble())).let { t -> val g = 360 * r.nextDouble(); t.map { spin(it, P.O, g) } }; val s = Spun.make(ps, r); for (i in 0..2) { assertTrue(mid(ps[i], s.twin[i]).near(s.pin, 1e-9)); assertTrue(s.twin[i].near(spin(ps[i], s.pin, 180.0), 1e-9)); assertTrue("room for a mark between", (ps[i] far s.pin) > 1.1) }; val off = P.polar(3 * r.nextDouble(), 360 * r.nextDouble()); s.lands(s.pin + off).zip(s.twin) { a, b -> assertTrue((a - b).near(off * 2.0, 1e-9)) } }
    /** B in the fog is two tapes from A, the way the tape runs, and what is said of a wrong flag is so. */
    @Test fun inTheFog() = repeat(2000) { val l = Lost.make(r); assertEquals(2 * (l.m far l.n), l.a far l.b, 1e-9); assertEquals(0.0, l.b cross (l.n - l.m), 1e-7); assertTrue(mid(l.a, l.c).near(l.m, 1e-9) && mid(l.b, l.c).near(l.n, 1e-9)); assertTrue("the tape is not level", abs(l.b.dir.let { if (it > 180) it - 360 else it }) > 9.9)
        val near = l.b * (0.4 + 0.4 * r.nextDouble()); assertEquals(Lost.Miss.SHORT, l.miss(near)); assertEquals(Lost.Miss.LONG, l.miss(l.b * (1.2 + r.nextDouble()))); assertEquals(Lost.Miss.WAY, l.miss(l.n)); assertEquals(Lost.Miss.WAY, l.miss(spin(l.b, P.O, 25.0))) }
    /** "Not square corners" and "not equal sides" are said only of red shapes that have neither. */
    @Test fun squareOrNot() { assertEquals(0.0, squareness(para(4.0, 7.0, 90.0)), 1e-9); assertEquals(25.0, squareness(para(4.0, 7.0, 65.0)), 1e-9); assertEquals(25.0, squareness(para(4.0, 7.0, 115.0)), 1e-9) }
    @Test fun flattened() { assertFalse(inOneRow(listOf(P(0, 0), P(5, 4), P(6, 0), P(12, 0)))); /* the two diagonals run the same way */ assertTrue(inOneRow(listOf(P(0, 0), P(5, 4), P(8, 0), P(8, 4)))); assertTrue(inOneRow(listOf(P(0, 0), P(3, 5), P(9, 0), P(8, 5)))); assertFalse(inOneRow(wild())) }
    /** A pulled corner makes the dots stand in one row exactly, or leaves them plainly out of it: nobody is told of a row that is none. */
    @Test fun slipping() { var slid = 0; repeat(4000) { val q = List(4) { P(330 * r.nextDouble(), 400 * r.nextDouble()) }; val i = r.nextInt(4); val o = q[(i + 2) % 4]; val v = q[(i + 1) % 4] - q[(i + 3) % 4]; if (v.len < 60) return@repeat; val to = if (it % 2 == 0) q[i] else o + v * (0.4 + r.nextDouble()) + P(6 * r.nextDouble() - 3, 6 * r.nextDouble() - 3)
        val at = slip(q, i, to, 7.0); val now = q.toMutableList().also { l -> l[i] = at }; if (at == to) { if ((to far o) > 40) assertTrue("$now", foot(to, o, o + v) far to > 7.0) } else { slid++; assertTrue(at far to <= 7.0); assertTrue(inOneRow(now, 1e-9)); val m = middles(now); for (k in 1..3) assertTrue(gapToLine(m[k], o, v, m[0]) < 1e-6) } }; assertTrue("$slid", slid > 1000) }
    private fun gapToLine(p: P, o: P, v: P, from: P) = abs((p - from) cross v) / v.len
    /** Four taps in any order go round without crossing, and the shape inside them is open. */
    @Test fun tapsGoRound() { repeat(4000) { val q = List(4) { P(330 * r.nextDouble(), 400 * r.nextDouble()) }; val fresh = (1..3).all { freshCorner(q.take(it), q[it]) }; if (!fresh) return@repeat; val s = round(q); assertEquals(q.toSet(), s.toSet()); assertTrue(simple(s)); assertFalse("$s", inOneRow(s, 0.004)) }
        val zig = listOf(P(0, 100), P(100, 100), P(0, 0), P(100, 0)); assertTrue("as tapped, the inside is flat", inOneRow(zig)); assertFalse(inOneRow(round(zig), 0.012)); assertFalse(freshCorner(listOf(P(0, 0), P(100, 0)), P(50, 5))); assertTrue(freshCorner(listOf(P(0, 0), P(100, 0)), P(50, 40))) }
    @Test fun calledSpoiled() { assertEquals(Seen.WHOLE, seen(wild())); val q = para(9.0, 6.6, 66.0); assertEquals(Seen.NEARLY, seen(q.toMutableList().also { it[2] = it[2] + P(0.6, 0.0) })); assertEquals(Seen.SPOILED, seen(q.toMutableList().also { it[2] = it[2] + P(3, 0) })); for (ps in Tray.PAIRS.filter { !Tray.must(it) }) assertEquals(Seen.SPOILED, seen(Tray.breaker(ps, Random(4))!!)) }
    /** Four steps at most, always one that can be taken now, and never two false ones: along every order in which the proof can be made. */
    @Test fun stepsToChooseFrom() { val why = mapOf("∠BAC = ∠DCA" to Reason.ALTERNATE, "∠BCA = ∠DAC" to Reason.ALTERNATE, "AC = CA" to Reason.SHARED, "△ABC ≅ △CDA" to Reason.ASA, "AB = CD" to Reason.MATCHING); val seen = HashSet<Set<String>>()
        fun go(known: List<String>) { if (!seen.add(known.toSet())) return; val now = Argue.ready(known); for (c in Argue.claims) if (c !in known) assertEquals("$c after $known", c in now, Argue.judge(c, why.getValue(c), known) == Argue.Said.YES)
            for (gone in listOf(emptyList(), Argue.traps.take(1), Argue.traps)) { val l = Argue.offer(known, gone, (Argue.claims + Argue.traps).shuffled(r)); if ("AB = CD" in known) assertTrue(l.isEmpty()) else { assertTrue("$l", l.size <= 4 && l.any { it in now } && l.none { it in known || it in gone } && l.count { it in Argue.traps } == minOf(1, 2 - gone.size)); assertTrue("the goal is always there", "AB = CD" in l) } }; for (c in now) go(known + c) }
        go(emptyList()); assertTrue(setOf("∠BAC = ∠DCA", "∠BCA = ∠DAC", "AC = CA", "△ABC ≅ △CDA", "AB = CD") in seen); for (t in Argue.traps) for (w in Reason.entries) assertEquals(t, Argue.Said.NO, Argue.judge(t, w, emptyList())) }
    @Test fun hills() { val h = Hill(P(0, 0), 4.0, 2.0); assertTrue(h.holds(P(3, 0))); assertFalse(h.clear(P(-6, 0), P(6, 0))); assertTrue(h.clear(P(-6, 0), P(0, -9))); assertTrue(h.clear(P(-6, 3), P(6, 3))) }

    // ---- questions ----
    private fun truth(q: Q): String = when (q) { // measured on the figure, not worked out by the same sums
        is Lean -> Rig().at(q.x.toDouble())!!.let { "${Math.round(if (q.wide) angle(it.c, it.d, it.a) else angle(it.b, it.a, it.d))}" }
        is Other -> para(7.0, 5.0, q.a.toDouble()).let { "${Math.round(if (q.ask == 'C') angle(it[1], it[2], it[3]) else if (q.ask == 'B') angle(it[0], it[1], it[2]) else angle(it[2], it[3], it[0]))}" }
        is Halves -> { val a = q.shape(); val b = q.shape(q.q * 1.4, 80.0); assertEquals(a[0].len, b[0].len, 1e-9); fun of(s: List<P>): Double { return when (q.ask) { "AC" -> s[0] far s[2]; "MC" -> s[2].len; else -> s[1] far s[3] } }; if (abs(of(a) - of(b)) < 1e-6) tidy(of(a)) else CANT }
        is Part -> { val (a, b, c, d) = q.ps; assertEquals(q.p.toDouble(), angle(b, a, c), 1e-6); assertEquals(10.0, a far c, 1e-9); if (q.find) "${Math.round(angle(a, c, b))}" else if (angle(b, a, c) > angle(c, a, d)) "AB" else "AD" }
        is Must -> if (Tray.breaker(q.facts, Random(3), 300) == null) "must" else "might"
        is Fourth -> { val out = ArrayList<P>(); for (x in 0 until Fourth.SIZE) for (y in 0 until Fourth.SIZE) { val d = P(x, y); if (mid(q.a, q.c).near(mid(q.b, d), 1e-9) || q.all && (mid(q.a, q.b).near(mid(q.c, d), 1e-9) || mid(q.b, q.c).near(mid(q.a, d), 1e-9))) out += d }; Fourth.write(out) }
        is Half -> { fun tape(c: P, t: Double): Double { return mid(c, P.O) far (c + (P(q.b, 0) - c) * t) }; when (q.ask) { Half.Ask.UNEVEN -> if (abs(tape(P(30, 90), 0.3) - tape(P(30, 90), 0.7)) > 1) CANT else ""; Half.Ask.BASE -> tidy(2 * tape(P(30, 90), 0.5)); Half.Ask.MOVED -> tidy(tape(P(60, 180), 0.5)); else -> tidy(tape(P(30, 90), 0.5)) } }
        is Sew -> if (q.k == 1) Sew.write((0 until 36).filter { it !in q.cloth.beads && Sewing.holds(it, bits(q.cloth.beads)) != null }) else sewn(q)
        is Lap -> error("measured on its own"); is Flood -> error("measured on its own") }
    /** Whatever the dice say, there is a figure to show when something is not enough: a question that could not show one would seem to lie. */
    @Test fun thereIsAlwaysOneToShow() { for (ps in (Promise.entries.map { setOf(it) } + Tray.PAIRS).filter { !Tray.must(it) }) repeat(150) { s -> val b = Tray.breaker(ps, Random(s)); assertNotNull("$ps with $s", b); assertTrue("$ps $b", Tray.kept(b!!, ps, 1e-5) && seen(b) == Seen.SPOILED && Tray.fair(b)) } }
    /** A lap round the middles, measured in fields of every shape that has these two paths; and the paths of a parallelogram meet where the third corner is not needed. */
    @Test fun lapsAndFloods() { repeat(500) { val q = Lap(10 * r.nextInt(5, 15), 10 * r.nextInt(5, 15)); val u = P.polar(1.0, 360 * r.nextDouble()); val v = P.polar(1.0, 360 * r.nextDouble()); val s = r.nextDouble(); val t = r.nextDouble(); val m = middles(listOf(u * (-s * q.p), v * (-t * q.r), u * ((1 - s) * q.p), v * ((1 - t) * q.r))); assertEquals(q.answer.toDouble(), m.indices.sumOf { m[it] far m[(it + 1) % 4] }, 1e-7) }
        repeat(500) { val p = wild(); assertTrue(org.navgurukul.geometry.core.geo.meet(p[0], p[2], p[1], p[3])!!.near(mid(p[0], p[2]), 1e-6)) } }
    /** All a person reads at one time is two sentences: the question, a hint, or what comes after an answer. */
    private fun sentences(s: String) = Regex("[.!?](?=$|\\s)").findAll(s.replace("'?'", "x").replace("'", "").replace("marked ?", "marked?")).count()
    @Test fun neverMoreThanTwoSentences() { for (f in listOf(Fam.LEAN, Fam.OTHER, Fam.HALVES, Fam.CORNER, Fam.MUST, Fam.FOURTH, Fam.HALF, Fam.SEW)) repeat(if (f == Fam.SEW) 20 else 300) { val q = Make.of(f, r); for (d in 1..4) assertTrue(q.say(d), sentences(q.say(d)) <= 2); for (h in q.hints) assertTrue(h, sentences(h) <= 2)
        for (g in listOf(q.answer) + q.bugAnswers.values + q.choices.map { it.first } + (if (q.choices.isEmpty() && q !is Fourth && q !is Sew) listOf("1", "13", "90", "179", "180", "9999") else emptyList()) + if (q is Halves || q is Half) listOf(CANT) else emptyList()) { val t = told(q, g); if (q !is Sew) assertTrue("$t for $g", t.isNotBlank() && sentences(t) <= 2) } }; for (p in Tray.FORCED) assertEquals(whySure(p), 1, sentences(whySure(p))) }
    /** Hints of a promise that is not enough point at something that keeps it. */
    @Test fun hintsHelp() { for (p in Promise.entries.map { setOf(it) } + Tray.PAIRS) { val q = Must(p, true); val h = q.hints.last(); if (q.sure) assertTrue(h, "itself" in h) else assertFalse(h, "itself" in h) } }
    /** The beads of an answer laid one by one, each only where it closes a parallelogram with three that lie there already, on a plain plane. For a cloth that cannot be filled: everything beads can reach, and a flower outside it. */
    private fun sewn(q: Sew): String { val on = q.cloth.beads.map(::place).toMutableList(); fun closes(d: P): Boolean { return on.any { a -> on.any { b -> on.any { c -> abs((a - b) cross (c - b)) > 1e-9 && (a + c - b).near(d, 1e-9) } } } }
        if (q.answer == "can't") { while (true) { val d = (0 until 36).filter { it !in q.cloth.knots }.map(::place).firstOrNull { p -> on.none { it.near(p, 1e-9) } && closes(p) } ?: break; on += d }; return if (q.cloth.marks.any { m -> on.none { it.near(place(m), 1e-9) } }) "can't" else "it can" }
        val left = q.answer.split(" ").map { s -> s.split(",").let { P(it[0].toInt(), it[1].toInt()) } }.toMutableList(); if (left.size > q.cloth.most) return "too many"; while (left.isNotEmpty()) { val d = left.firstOrNull(::closes) ?: return "one hangs loose"; left -= d; on += d }; return if (q.cloth.marks.all { m -> on.any { it.near(place(m), 1e-9) } }) q.answer else "a flower is empty" }
    @Test fun everyFamilyIsRight() { val caught = HashSet<String>(); for (f in listOf(Fam.LEAN, Fam.OTHER, Fam.HALVES, Fam.CORNER, Fam.MUST, Fam.FOURTH, Fam.HALF, Fam.SEW)) repeat(if (f == Fam.MUST) 60 else if (f == Fam.SEW) 60 else 1200) { val q = Make.of(f, r); assertEquals(f, q.family); assertEquals("$f ${q.say(2)}", truth(q), q.answer); assertTrue(q.difficulty in 0.0..1.0)
            for ((b, a) in q.bugAnswers) { assertTrue("$f: $b gives the right answer in ${q.say(2)}", a != q.answer); caught += b }; for (d in 1..4) { val s = q.say(d); assertTrue(s, s.isNotBlank() && s.replace(Regex("(?<=\\w)'(?=s )"), "").count { it == '\'' } % 2 == 0) }; if (q.choices.isNotEmpty()) assertTrue(q.answer in q.choices.map { it.first }); assertTrue(q.hints.isNotEmpty()) }
        assertEquals("every wrong idea can be caught by some question", Bug.ALL.toSet(), caught) }
    @Test fun wrongRulesAsInTheBrief() { assertEquals(mapOf(Bug.LEANS to "90", Bug.NEXT to "65"), Lean(25, true).bugAnswers); assertEquals("115", Lean(25, true).answer); assertEquals("65", Lean(25, false).answer); assertEquals("115", Other(65, 'B').answer); val s = para(8.0, 5.0, 60.0); assertEquals(listOf(22L, 38L), listOf(angle(s[1], s[0], s[2]), angle(s[2], s[0], s[3])).map { Math.round(it) }); assertEquals("11.4", tidy(s[0] far s[2])); assertEquals("7", tidy(s[1] far s[3]))
        assertEquals("140", Half(280, Half.Ask.MOVED).answer); assertEquals("280", Half(280, Half.Ask.MOVED).bugAnswers[Bug.TALLER]); assertEquals(3, Fourth(P(0, 0), P(4, 1), P(1, 3), true).places.size); assertEquals("might", Must(setOf(Promise.PAR_AB, Promise.SAME_AD), true).answer); assertEquals("210", Lap(90, 120).answer) }
    @Test fun repairsAskWhereTheIdeaSlips() { for (b in Bug.ALL) repeat(200) { val q = Make.check(b, r); assertTrue("$b: ${q.say(2)}", b in q.bugAnswers || q is Lean && b == Bug.LEANS) } }
    @Test fun difficultyIsNearWhatWasAsked() { var off = 0.0; for (i in 0..600) off += abs(Make.near(r, i / 600.0, World()).difficulty - i / 600.0); assertTrue("${off / 601}", off / 601 < 0.1) }

    // ---- the cloth ----
    @Test fun aBeadLandsWhereHalfATurnPutsIt() = repeat(5000) { val (a, b, c) = List(3) { r.nextInt(36) }; if (Sewing.inLine(a, b, c)) return@repeat; val s = Sewing.spun(a, b, c); val p = spin(place(a), mid(place(b), place(c)), 180.0); if (s == null) assertTrue(p.x !in -0.01..5.01 || p.y !in -0.01..5.01) else { assertTrue(place(s).near(p, 1e-9)); assertNotNull(Sewing.holds(s, bits(listOf(a, b, c)))) } }
    @Test fun theCheckedCloth() { val c = Sewing.CHECKED; val win = listOf(spot(1, 2), spot(1, 5), spot(0, 1), spot(4, 5)); assertTrue(Sewing.fills(c, win)); assertEquals(4, Sewing.fewest(c)); assertNull(Sewing.fewest(c, 3)); assertEquals(listOf(win.sorted()), Sewing.answers(c)); assertTrue(Sewing.luck(c) in 1e-6..0.03); assertFalse(Sewing.fills(c, listOf(spot(1, 2), spot(1, 5), spot(4, 5)))); assertEquals("the one without partners", listOf(spot(4, 5)), Sewing.sew(c, listOf(spot(1, 2), spot(1, 5), spot(4, 5))).second) }
    @Test fun clothsNeedWhatTheySay() { val t = System.nanoTime(); for (k in 1..4) repeat(if (k == 1) 200 else 25) { val c = Sewing.make(k, r); if (k == 1) { assertEquals(3, java.lang.Long.bitCount(Sewing.open(c.beads, 0L))); return@repeat }; assertEquals(k, Sewing.fewest(c)); assertTrue(c.marks.none { it in c.knots || it in c.beads }); val a = Sewing.answers(c); assertTrue(a.isNotEmpty() && a.all { Sewing.fills(c, it) && Sewing.fills(c, it.shuffled(r)) }); assertTrue(Sewing.luck(c) <= if (k == 2) 0.18 else if (k == 3) 0.05 else 0.03) }
        println("cloths took ${(System.nanoTime() - t) / 1_000_000} ms"); assertTrue((System.nanoTime() - t) / 1e9 < 20) }
    @Test fun impossibleClothsAreImpossible() { repeat(100) { val c = Sewing.never(r); assertNull(Sewing.fewest(c, 6)); assertTrue(c.marks.any { it !in Sewing.reach(c.beads, 0L) }) }; assertEquals("only the nine all-even spots", 9, java.lang.Long.bitCount(Sewing.reach(listOf(spot(0, 0), spot(2, 0), spot(0, 2)), 0L))) }

    /** Loose beads: still while the tray is level, over the rim soon after it tips, and never through the floor. */
    @Test fun beadsRoll() { fun run(tilt: Double, seconds: Double): Spill { val s = Spill(LEFT_END.toDouble(), RIGHT_END.toDouble(), 3); var t = 0.0; while (t < seconds) { s.step(1 / 120.0, tilt, P(0, 10)); t += 1 / 120.0 }; return s }
        val level = run(0.0, 3.0); assertEquals(0, level.gone); assertEquals(0, level.moves); assertEquals(0, run(2.0, 3.0).moves)
        for (tilt in listOf(6.0, 10.0, 15.0, -10.0, -15.0)) { val s = run(tilt, 2.0); println("tilt $tilt after 1 s: ${run(tilt, 1.0).gone}, after 2 s: ${s.gone}, after 4 s: ${run(tilt, 4.0).gone}"); for (i in 0 until s.n) if (!s.left[i]) assertTrue("bead $i fell through at $tilt", s.y[i] >= TRAY_FLOOR + s.r[i] - 0.1) }
        assertTrue(run(15.0, 1.5).gone >= 4); assertTrue(run(-15.0, 1.5).gone >= 4) }
}
