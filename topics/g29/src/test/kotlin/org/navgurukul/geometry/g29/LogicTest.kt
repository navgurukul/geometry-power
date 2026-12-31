package org.navgurukul.geometry.g29

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.World
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class LogicTest {
    private val rng = Random(29); private val world = World()
    private fun near(a: Double, b: Double, by: Double = 1e-9) = abs(a - b) <= by
    /** How far a line through [p] in direction [dir] passes from [q]. */
    private fun off(p: P, dir: Double, q: P) = abs(P.polar(1.0, dir) cross (q - p))

    // ------------------------------------------------------------ what a circle lets go of

    @Test(timeout = 60000) fun `what is let go just touches, all land on one ring, and the wrong paths are other paths`() { repeat(5000) { val t = Throw(rng.nextDouble() * 360, if (rng.nextBoolean()) 1 else -1); val s = rng.nextDouble() * 3
        assertEquals("the path passes one spoke from the middle", 1.0, off(t.tip, t.dir, P.O), 1e-9); assertEquals(90.0, angle(P.O, t.tip, t.at(1.0)), 1e-7); assertEquals("all drops are equally far", Touch.ring(s), t.at(s).len, 1e-9)
        assertTrue((t.bent(2.4) far t.at(2.4)) > 0.9); assertTrue((t.out(2.4) far t.at(2.4)) > 3); assertEquals(3.4, t.out(2.4).len, 1e-9); assertTrue("bending on starts along the path", (t.bent(0.05) far t.at(0.05)) < 0.002) }
        // The numbers in the design: an umbrella of half a metre, a flight of 1.2 m, spinning ↺ with the rib to the right.
        val b = Throw(0.0, 1).bent(2.4) * 0.5; assertEquals(-0.14, b.x, 0.005); assertEquals(0.93, b.y, 0.005); val a = Throw(0.0, 1).at(2.4) * 0.5; assertEquals(0.5, a.x, 1e-9); assertEquals(1.2, a.y, 1e-9); assertEquals(1.3, Touch.ring(2.4) * 0.5, 1e-9) }

    @Test(timeout = 60000) fun `a finger's line is read as the idea behind it`() { repeat(3000) { val t = Throw(rng.nextDouble() * 360, if (rng.nextBoolean()) 1 else -1); fun line(f: (Double) -> P) = List(14) { f(it * 2.0 / 13) + P(rng.nextDouble() - 0.5, rng.nextDouble() - 0.5) * 0.06 }
        assertEquals(Touch.Idea.ON, Touch.read(line(t::at), t)); assertEquals(Touch.Idea.OUT, Touch.read(line(t::out), t)); assertEquals(Touch.Idea.BEND, Touch.read(line(t::bent), t)); assertEquals(Touch.Idea.BACK, Touch.read(line(Throw(t.a, -t.way)::at), t))
        val ring = List(14) { P.polar(1.0, t.a + t.way * it * 9.0) }; assertEquals("on round the ring itself", Touch.Idea.BEND, Touch.read(ring, t)); assertNull(Touch.read(listOf(t.tip, t.at(0.2)), t)) }
        for (i in Touch.Idea.entries.filter { it != Touch.Idea.SLANT }) for (w in listOf(1, -1)) { val t = Throw(75.0, w); assertEquals("a chosen path is the one it shows", i, Touch.read(laid(drawnBy(i), t), t)); val back = kept(laid(drawnBy(i), t), t); back.zip(drawnBy(i)).forEach { (p, q) -> assertTrue((p far q) < 1e-9) } } }

    @Test(timeout = 60000) fun `from outside two ribs reach a friend, equally far, one for each way round`() { repeat(5000) { val f = rng.nextDouble() * 360; val d = 1.2 + rng.nextDouble() * 1.2; val x = P.polar(d, f); val far = listOf(1, -1).map { w -> val t = Throw(Touch.rib(f, d, w), w); assertTrue("it runs through her", off(t.tip, t.dir, x) < 1e-9); assertTrue(((x - t.tip) dot P.polar(1.0, t.dir)) > 0); assertEquals(Touch.reach(d), x far t.tip, 1e-9); x far t.tip }; assertEquals(far[0], far[1], 1e-9)
        // The wrong rules: along the rib, the other line, and the ring of two spokes.
        for (w in listOf(1, -1)) { assertEquals(f, Touch.ribBy(Bug.OUT, f, d, w)!!, 1e-9); assertEquals(Touch.rib(f, d, -w), Touch.ribBy(Bug.OTHER, f, d, w)!!, 1e-9); val b = Throw(Touch.ribBy(Bug.BEND, f, d, w)!!, w); assertTrue("bent on, it would reach her", (0..700).any { (b.bent(it * 0.01) far x) < 0.02 }) } }
        // The example of the design: a friend at 90°, two spokes out.
        assertEquals(30.0, Touch.rib(90.0, 2.0, 1), 1e-9); assertEquals(150.0, Touch.rib(90.0, 2.0, -1), 1e-9) }

    // ------------------------------------------------------------ the game

    @Test(timeout = 60000) fun `the checked yard has one plan, and it is the one worked out by hand`() { val y = Yard.CHECKED; assertEquals(listOf(listOf(0, 3, 9)), y.plans()); assertTrue(y.wins(listOf(3, 0, 9))); assertEquals("↺0° ↺90° ↻270°", y.write(listOf(3, 0, 9))); assertTrue(Yard.fair(y, listOf(0, 3, 9)))
        assertEquals("Postman", y.hit(7, -1)?.name); assertEquals("Nani", y.hit(5, 1)?.name); assertEquals("Meena", y.hit(3, -1)?.name); assertEquals("Dev", y.hit(3, 1)?.name); assertEquals("Asha", y.hit(9, -1)?.name)
        var all = 0; var good = 0; for (a in 0 until 12) for (b in a + 1 until 12) for (c in 0 until 12) if (c != a && c != b) { all++; if (y.wins(listOf(a, b, c))) good++ }; assertEquals(660, all); assertEquals(1, good) }

    @Test(timeout = 60000) fun `every made yard has exactly one plan, elders in the way, and no wrong rule wins`() { for (level in 1..4) repeat(if (level < 4) 60 else 25) { val y = Yard.make(rng, level); val (f, e) = Yard.people(level); val n = y.friends.size; if (level != 1) assertTrue(n == f && y.guests.size == f + e || y === Yard.CHECKED); val ps = y.plans(); assertEquals(1, ps.size); assertTrue(y.wins(ps[0])); assertFalse(Yard.crowded(y.guests)); assertTrue(y.cards.size == n)
        for (b in listOf(Bug.OUT, Bug.OTHER, Bug.BEND)) y.by(b, ps[0])?.let { assertFalse("$b must not win", y.wins(it)) }
        // A plan which follows one wrong rule throughout is put down to a rule that does give it.
        for (b in listOf(Bug.OUT, Bug.OTHER)) y.by(b, ps[0])?.let { p -> val named = y.blame(p, ps[0]); if (p.indices.all { i -> y.hits[p[i] to y.cards[i]]?.friend != true }) assertNotNull(named); if (named != null) { val bad = p.indices.filter { y.hits[p[it] to y.cards[it]]?.friend != true }; assertTrue(bad.all { i -> y.friends.any { g -> abs(swing(Touch.ribBy(named, g.f, g.d, y.cards[i])!!, y.deg(p[i]))) <= y.step / 2 + 1e-6 } }) } }
        assertNull("a true plan has no blame", y.blame(ps[0], ps[0])) } }

    @Test(timeout = 60000) fun `in an open yard the nearest mark always reaches, and the plan found works`() { repeat(150) { val y = Yard.make(rng, 5); assertEquals(72, y.marks); val aim = y.aimed(); assertNotNull(aim); assertTrue(y.wins(aim!!)); assertTrue(y.plans(1).isNotEmpty()) }
        repeat(20000) { val g = Guest("x", rng.nextDouble() * 360, 1.35 + rng.nextDouble() * 0.65, true); val w = if (rng.nextBoolean()) 1 else -1; val m = Math.round(Touch.rib(g.f, g.d, w) / 5) * 5.0; assertNotNull("the nearest mark reaches", Yard.first(Throw(m, w), listOf(g))) } }

    @Test(timeout = 60000) fun `two set drops meet in one place, equally far along`() { repeat(500) { val m = Yard.meeting(rng); assertEquals(2, m.wet(m.p)); for (t in m.throws) { assertTrue(off(t.tip, t.dir, m.p) < 1e-9); assertTrue(((m.p - t.tip) dot P.polar(1.0, t.dir)) > 0) }; assertEquals(m.p far m.throws[0].tip, m.p far m.throws[1].tip, 1e-9); assertTrue(m.d in 1.27..2.01); assertEquals("behind the umbrella nobody gets wet", 0, m.wet(P.polar(1.9, m.f + 180))) } }

    @Test(timeout = 60000) fun `plans are counted the same way by hand`() { repeat(200) { val gs = Yard.SPOTS.shuffled(rng).take(3).mapIndexed { i, (f, d) -> Guest("$i", f, d, i < 2) }; val y = Yard(gs, List(2) { if (rng.nextBoolean()) 1 else -1 }); var n = 0; for (a in 0 until 12) for (b in 0 until 12) if (a != b && (y.cards[0] != y.cards[1] || a < b) && y.wins(listOf(a, b))) n++; assertEquals(n, y.plans().size) } }

    // ------------------------------------------------------------ lines, bars, huts

    @Test(timeout = 60000) fun `a slanting line through the rim comes out twice as far round, and its nearest spot is inside`() { repeat(5000) { val lean = 1 + rng.nextDouble() * 88; val w = if (rng.nextBoolean()) 1 else -1; val t = Throw(rng.nextDouble() * 360, w); val out = P.polar(1.0, t.a + w * Wire.arc(lean)); assertTrue("the second bead lies on the line", off(t.tip, t.dir + w * lean, out) < 1e-9)
        assertEquals("the lean is half the arc", lean, angle(t.at(1.0), t.tip, out), 1e-7); assertEquals("and with the spoke 90 less that", 90 - lean, angle(P.O, t.tip, out), 1e-7); val c = P.polar(1.0, t.a + w * (Wire.arc(lean) + (360 - Wire.arc(lean)) * rng.nextDouble().coerceIn(0.05, 0.95))); assertEquals("across the ring it looks as wide", lean, angle(t.tip, c, out), 1e-6)
        assertTrue(off(t.tip, t.dir + w * lean, P.O) < 1) }
        assertEquals(1.99, Wire.inside(4.9, 5.0), 0.005); assertEquals(2, Wire.meets(4.9, 5.0)); assertEquals(1, Wire.meets(5.0, 5.0)); assertEquals(0, Wire.meets(5.1, 5.0)); assertEquals(2.5, Wire.inside(7.9, 8.0), 0.03) }

    @Test(timeout = 60000) fun `a pot in a stand leans on equal pieces, and only one bead closes the ring`() { val s = Stand(26.0, 28.0, 30.0); assertEquals(14.0, s.pa, 1e-9); assertEquals(12.0, s.pb, 1e-9); assertEquals(16.0, s.pc, 1e-9); assertEquals(8.0, s.r, 1e-9)
        repeat(3000) { val (x, y, z) = List(3) { 3.0 + rng.nextInt(20) }; val t = Stand(x + y, y + z, z + x); assertEquals(x, t.pa, 1e-9); assertEquals(y, t.pb, 1e-9); assertEquals(z, t.pc, 1e-9); assertEquals(t.ab, t.a far t.b, 1e-9); assertEquals(t.bc, t.b far t.c, 1e-7); assertEquals(t.ca, t.c far t.a, 1e-7)
            for ((a, b) in listOf(t.a to t.b, t.b to t.c, t.c to t.a)) assertEquals("the pot touches each bar", t.r, off(a, (b - a).dir, t.o), 1e-7); val v = rng.nextDouble() * 9 + 0.5; assertEquals("out and back always make the same", 2 * x, v + t.back(v), 1e-9) } }

    @Test(timeout = 60000) fun `a frame round a hoop has opposite bars with one sum`() { repeat(300) { val f = Frame.make(rng); assertEquals(f.bars[0] + f.bars[2], f.bars[1] + f.bars[3]); for (i in 0..3) { val a = f.ps[i]; val b = f.ps[(i + 1) % 4]; assertEquals("the drawn bars are as long as they say", f.bars[i].toDouble(), a far b, 1e-6); assertEquals("each touches the hoop", f.r, off(a, (b - a).dir, P.O), 1e-6) }; assertTrue(f.r > 4) }
        assertEquals(80, Table(40).wide); assertEquals(16.6, Table(40).gap, 0.05) }

    // ------------------------------------------------------------ questions

    @Test(timeout = 60000) fun `every question has its true answer, and wrong rules give wrong ones`() { val seen = HashMap<String, Int>(); repeat(12000) { val q = Make.near(rng, rng.nextDouble(), world); seen.merge(q.family, 1, Int::plus); check(q) }; assertEquals(Make.ALL.toSet(), seen.keys); for ((f, n) in seen) assertTrue("$f only $n times", n > 300) }

    private fun check(q: Q) { assertTrue(q.difficulty in 0.0..1.0); assertTrue("${q.family} ${q.bugAnswers} ${q.answer}", q.answer !in q.bugAnswers.values); assertTrue(q.bugAnswers.keys.all { it in Bug.ALL }); assertEquals(2, q.hints.size)
        for (d in 1..4) for (s in listOf(q.ask(d), q.why) + q.hints + q.bugAnswers.values.map(q::means) + q.means("1")) { assertTrue("too long: $s", s.length <= 124); assertFalse(s, "null" in s || "Wrong" in s || "NaN" in s) }
        when (val t = q.task) {
            is Task.Meets -> { val n = if (t.d == t.r) 1 else if (t.d < t.r) 2 else 0; assertEquals("$n", q.answer); val share = abs(t.d - t.r) / t.r; assertEquals("near enough only below 5%", n != 1 && share < 0.05, Bug.NEAR in q.bugAnswers) }
            is Task.Fly -> if (t.back) assertEquals(q.answer.toDouble(), t.t.a, 1e-6) else { val dir = q.answer.toDouble(); assertEquals(1.0, off(t.t.tip, dir, P.O), 1e-9); assertEquals("and it keeps its way round", t.t.way.toDouble(), Math.signum(t.t.tip cross P.polar(1.0, dir)), 0.0) }
            is Task.Wet -> { val way = if (q.answer.startsWith("↺")) 1 else -1; val m = q.answer.drop(1).removeSuffix("°").toDouble(); val y = t.yard; assertEquals(y.friends[0], Yard.first(Throw(m, way), y.guests)); for ((b, v) in q.bugAnswers) { val w = if (v.startsWith("↺")) 1 else -1; val r = v.drop(1).removeSuffix("°").toDouble(); assertTrue("$b must miss", Yard.first(Throw(r, w), y.guests)?.friend != true) }
                if (t.free) assertTrue("the other way someone stands in the line", Yard(y.guests, listOf(-way), y.marks).plans().isEmpty()) }
            is Task.Square -> { val f = Fig(q, org.navgurukul.geometry.core.learn.Look.PLAIN, Random(q.key)); val a = when (t.part) { Task.Part.SPOKE -> angle(f["O"], f["X"], f["T"]); Task.Part.PAIR -> angle(f["A"], f["X"], f["B"]); Task.Part.CHORD -> angle(f["O"], f["T"], f["Q"]) }; assertEquals(q.answer.toDouble(), a, 1e-7) }
            is Task.Pot -> { val s = Stand(t.ab.toDouble(), t.bc.toDouble(), t.ca.toDouble()); assertEquals(q.answer.toDouble(), s.pa, 1e-9) }
            is Task.Far -> { val f = Fig(q, org.navgurukul.geometry.core.learn.Look.PLAIN, Random(q.key)); assertEquals(t.t, (f["T"] far f["X"]) * t.r, 1e-7); assertEquals(t.d.toDouble(), f["X"].len * t.r, 1e-7); assertEquals(90.0, angle(f["O"], f["T"], f["X"]), 1e-7); assertEquals(if (t.askR) t.r.toDouble() else t.t, org.navgurukul.geometry.core.geo.Exact.parse(q.answer)!!.toDouble(), 1e-7); q.bugAnswers[Bug.LONG]?.let { assertTrue("the wrong length is longer than OX", org.navgurukul.geometry.core.geo.Exact.parse(it)!!.toDouble() > t.d) } }
            is Task.Lean -> { val f = Fig(q, org.navgurukul.geometry.core.learn.Look.PLAIN, Random(q.key)); assertEquals(q.answer.toDouble(), angle(f["X"], f["T"], f["Q"]), 1e-7); if (t.far) { assertEquals(q.answer.toDouble(), angle(f["T"], f["C"], f["Q"]), 1e-7); assertEquals("the given corner is drawn as it is told", abs(90 - t.arc / 2.0), angle(f["O"], f["T"], f["Q"]), 1e-7) } }
            is Task.Proof -> { val c = t.chase; assertEquals(q.answer.toDouble(), c.size(c.goal), 1e-7); assertEquals(c.x.toDouble(), c.size(c.told), 1e-7) } } }

    @Test(timeout = 60000) fun `typed answers are read kindly but truly`() { val far = Make.far(rng, 5, 13, false, false); assertEquals("12", far.answer); assertEquals("12", far.heard("12")); assertEquals("12", far.heard("√144")); assertEquals(far.bugAnswers[Bug.LONG], far.heard("√194")); val root = Make.far(rng, 4, 9, false, false); assertEquals(root.answer, root.heard("√65")); assertEquals(root.answer, root.heard("8.06")); assertNull(root.heard("√"))
        repeat(300) { val q = Make.lean(rng, rng.nextBoolean(), false, false); assertEquals(q.answer, q.heard(q.answer)); if (q.answer != "33") assertFalse(q.heard("33") == q.answer) } }

    @Test(timeout = 60000) fun `questions come out about as hard as asked`() { for (w in 1..8) { val want = w / 10.0; val got = List(400) { Make.near(rng, want, world).difficulty }; assertEquals("asked for $want", want, got.average(), 0.1) }; for (b in Bug.ALL) repeat(40) { assertTrue(b in Make.forBug(rng, b, world).bugAnswers) } }

    @Test(timeout = 60000) fun `the reasoner finds every corner of a proof, and refuses false ones`() { for (k in Chase.Kind.entries) { val c = Chase.make(rng, k); for (a in c.open + c.goal) { val n = Math.round(c.size(a)).toInt(); assertTrue("$k: ∠$a = $n must follow", c.holds(a, n)); assertFalse("$k: ∠$a = ${n + 1}", c.holds(a, n + 1)) }
        val steps = c.reasoner.routes(c.claim(c.goal, Math.round(c.size(c.goal)).toInt()), 1).first().size; println("PROOF $k takes $steps steps"); assertTrue("$k: ${k.steps} said, $steps found", steps in 2..6); assertEquals("$k", steps, k.steps) } }

    @Test(timeout = 60000) fun `huts are fifteen degrees apart, and look so from the far shore`() { for (n in 1..11) { val t = P(1.0, 0.0); val h = P.polar(1.0, n * 30.0); assertEquals(n * 15.0, (h - t).dir - 90, 1e-9); for (a in listOf(n * 30.0 + 10, (n * 30.0 + 360) / 2, 350.0)) if (a > n * 30 && a < 360) assertEquals(n * 15.0, angle(t, P.polar(1.0, a), h), 1e-7) } }

    @Test(timeout = 60000) fun `the ring on OX meets the wheel exactly where lines from X touch it`() { repeat(2000) { val d = 1.5 + rng.nextDouble(); val x = P(d, 0.0); val m = Circle(P(d / 2, 0.0), d / 2); for (i in listOf(1, -1)) { val a = P.polar(1.0, i * Touch.half(d)); assertTrue(near(a far m.c, m.r)); assertEquals(90.0, angle(P.O, a, x), 1e-6) }; val p = m.c + P.polar(m.r, 10 + rng.nextDouble() * 160); assertEquals("every corner on it is square", 90.0, angle(P.O, p, x), 1e-6) }
        assertEquals(sin(30 * PI / 180), 0.5, 1e-12); assertEquals(sqrt(3.0), Touch.reach(2.0), 1e-12) }

    @Test(timeout = 60000) fun `the lens shows both beads or the gap, never more than it can hold`() { for (i in 1..600) { val d = 4 + i * 0.004; val room = 130f; val mm = 20f; val p = power(d, 5.0, mm, room); val half = Wire.inside(d, 5.0) / 2; if (p > 1) { assertTrue("beads at $d", half * mm * p <= room); assertTrue(d <= 5 || (d - 5) * mm * p <= room) } }; assertEquals(5.0, power(4.9, 5.0, 20f, 140f), 0.1) }

    @Test(timeout = 60000) fun `the thread hangs at the nearest spot, and twice as far the wire leaves the wheel`() { val rng = Random(8); repeat(3000) { val r = 1 + rng.nextDouble() * 9; val lean = -60 + rng.nextDouble() * 120; val t = P(r, 0.0); fun at(f: Double): P { return t + P.polar(f, 90 + lean) }; val f = Wire.foot(lean, r); val near = at(f).len; assertEquals(r * kotlin.math.cos(lean * Math.PI / 180), near, 1e-9); for (by in listOf(-0.01, 0.01)) assertTrue(at(f + by).len > near); assertEquals(r, at(2 * f).len, 1e-9) } }
    @Test(timeout = 60000) fun `a wrong piece at A leaves C with two pieces that differ, a right one does not`() { val rng = Random(9); repeat(3000) { val q = Make.pot(rng, rng.nextBoolean(), true); val t = q.task as Task.Pot; for (g in 1..30) { val (a, b) = t.atC(g.toDouble()); assertEquals(g == t.x, abs(a - b) < 1e-9); if (g != t.x) assertTrue(q.means("$g").length in 10..124) } } }

    @Test(timeout = 60000) fun `a ball let go flies square to its string, and every wind has its own true reason`() { for (at in 0..3) for (way in listOf(1, -1)) { val w = Whirl(at, way); assertEquals(norm(w.to * 90.0), Throw(at * 90.0, way).dir, 1e-9); assertEquals("spinning ↺, what is let go in the east flies north", "north", Whirl(0, 1).answer(false)); assertEquals("and to fly north, spinning ↻, it is let go in the west", "west", Whirl(2, -1).answer(true).also { assertEquals(1, Whirl(2, -1).to) })
        for (aim in listOf(false, true)) { val truth = w.answer(aim); val bugs = w.bugs(aim); assertTrue(truth !in bugs.values); assertEquals(2, bugs.values.toSet().size)
            // Flying outwards, a ball goes to the wind it is in. For the other spin, a ball in the same wind goes the opposite way.
            if (aim) { assertEquals(WINDS[w.to], bugs[Bug.OUT]); assertEquals(w.to, Whirl(WINDS.indexOf(bugs[Bug.OTHER]), -way).to) } else { assertEquals(WINDS[at], bugs[Bug.OUT]); assertEquals(WINDS[Whirl(at, -way).to], bugs[Bug.OTHER]) }
            for (g in 0..3) { val s = w.means(aim, g); assertTrue("too long: $s", s.length <= 104); assertEquals(s, WINDS[g] == truth, s.startsWith("Yes")); assertTrue(s, "'${WINDS[w.to]}'" in s) }; assertTrue(w.ask(aim).length <= 110) } } }

    @Test(timeout = 60000) fun `what is said of a wrong rib is what the drop really does`() { val rng = Random(31); var free = 0; repeat(400) { val near = rng.nextBoolean(); val q = Make.wet(rng, near, if (rng.nextBoolean()) 12 else 72, !near && rng.nextBoolean()); val t = q.task as Task.Wet; val y = t.yard; val her = y.friends[0].name; if (t.free) { free++; assertFalse(q.ask(2), "not Postman" in q.ask(2)) }
        for (w in listOf(1, -1)) for (m in 0 until y.marks) { val given = Yard(y.guests, listOf(w), y.marks).write(listOf(m)); if (given == q.answer) continue; val met = Yard.first(Throw(y.deg(m), w), y.guests); if (met?.friend == true) continue; val s = q.means(given); val back = Yard.first(Throw(y.deg(m), -w), y.guests); assertTrue(s, s.length <= 124)
            if ("runs into" in s) assertTrue(s, met != null && called(met.name) in s) else if ("past" in s) assertNull("$s but it meets ${met?.name}", met) else if ("spun the 'other'" in s) assertEquals(s, her, back?.name) else if ("is in the way" in s) assertTrue(s, back != null && !back.friend && called(back.name) in s) else if ("points at" in s) assertTrue(s, abs(swing(y.friends[0].f, y.deg(m))) <= y.step / 2 + 1e-6) else assertTrue(s, "bending" in s) } }; assertTrue(free > 40) }

    @Test(timeout = 60000) fun `hints and reasons fit the figure they stand under`() { val rng = Random(32); repeat(400) { val wide = rng.nextBoolean(); val q = Make.lean(rng, wide, false, false); val t = q.task as Task.Lean; val f = Fig(q, org.navgurukul.geometry.core.learn.Look.PLAIN, Random(q.key)); val at = angle(f["O"], f["T"], f["Q"]); assertEquals("the hint of ${t.arc}°: ${q.hints[1]}", q.answer.toDouble(), if ("together" in q.hints[1]) 90 + at else 90 - at, 1e-7)
            val far = Make.lean(rng, wide, true, false); val g = Fig(far, org.navgurukul.geometry.core.learn.Look.PLAIN, Random(far.key)); assertEquals("O between TX and TQ, as it is told", "O lies between" in says(far), angle(g["X"], g["T"], g["Q"]) > 90); far.bugAnswers[Bug.LEFT]?.let { assertTrue(far.means(it), "C is" in far.means(it)); assertEquals(it.toDouble(), angle(g["O"], g["T"], g["Q"]), 1e-7) } }
        for (kind in Task.Kind.entries) { val q = Make.fly(rng, kind, false); val t = q.task as Task.Fly; assertTrue(t.hold in q.means("1")); for (n in listOf("rib", "string", "spoke")) if (n != t.hold) assertFalse("$kind: $n in ${q.means("1")}", n in q.means("1")) }
        repeat(400) { val q = Make.pot(rng, false, true); val t = q.task as Task.Pot; assertTrue("CA" in q.means(q.bugAnswers.getValue(Bug.MIDDLE))); if (t.ab != t.ca) assertTrue(q.means(nice(t.ab / 2.0)), "bar AB" in q.means(nice(t.ab / 2.0))) } }

    @Test(timeout = 60000) fun `everything round that a question names is drawn as itself and can have its spoke`() { val rng = Random(33); repeat(6000) { val q = Make.near(rng, rng.nextDouble(), world); if (q.task is Task.Meets || q.task is Task.Square && !q.task.bare || q.task is Task.Lean && !q.task.bare || q.task is Task.Far) assertTrue(q.thing, q.stuff != Stuff.PAGE) else assertEquals(Stuff.PAGE, q.stuff)
        (q.task as? Task.Far)?.let { t -> assertTrue("${q.thing} with a spoke of ${t.r} cm", when (q.thing) { "a lid" -> t.r in 3..6; "a roti" -> t.r in 7..11; "a plate" -> t.r in 9..15; "a drum skin" -> t.r in 13..28; else -> false }) } } }

    @Test(timeout = 60000) fun `the Rule Book tells only what was done`() { assertFalse("Nani" in Keep.game(3).toString()); assertTrue("When the postman stood" in Keep.game(2, "Postman").toString()); assertTrue("When Nani stood" in Keep.game(5, "Nani").toString()); assertFalse("my own" in Keep.game(6).toString())
        for (d in listOf(35, 40, 60)) { assertTrue("$d cm" in Keep.table(Table(d), false).toString() && "${2 * d} cm" in Keep.table(Table(d), false).toString()); assertTrue(nice(Table(d).gap) in Keep.table(Table(d), true).toString()) }; val f = Frame.make(Random(1)); assertTrue("${f.bars[0]} + ${f.bars[2]} = ${f.bars[1]} + ${f.bars[3]}" in Keep.frame(f).toString()); assertTrue("in the west, it flew south" in Keep.wind(Whirl(2, 1)).toString()) }
}
