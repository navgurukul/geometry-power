package org.navgurukul.geometry.g14

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.carries
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.World
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class LogicTest {
    private val rng = Random(14)
    private fun quests(n: Int) = List(n) { Make.near(rng, it / (n - 1.0), World(mapOf(Life.entries.random(rng) to 9.0))) }
    private val abc = listOf(P(1, 1), P(2, 1), P(3, 4))

    /** The table of wrong ideas in the brief, worked out by the rules. */
    @Test fun theBriefsExample() { val c = 2; val turn = SpinTo(abc, P.O, 90.0, c)
        assertEquals("(−4, 3)", turn.answer); assertEquals(mapOf(Bug.MIDDLE to "(0, 3)", Bug.CORNER to "(−2, 3)", Bug.WAY to "(4, −3)"), turn.bugAnswers)
        val slide = SlideTo(abc, P(-4, 0), listOf(c), true, P.O, "tile"); assertEquals("(−1, 4)", slide.answer); assertEquals(mapOf(Bug.GAP to "(−3, 4)", Bug.MIRROR to "(3, −4)", Bug.STEERS to "(−3, 0)"), slide.bugAnswers)
        val pin = FindPin(abc, P.O, 90.0, true, false); assertEquals("(0, 0)", pin.answer); assertEquals("(0, 1)", pin.bugAnswers[Bug.HALF]); assertEquals("(2, 2)", pin.bugAnswers[Bug.MIDDLE])
        assertEquals("2 left", ReadSlide(abc, P(-4, 0), true, "tile").bugAnswers[Bug.GAP]); assertEquals("4 left", ReadSlide(abc, P(-4, 0), true, "tile").answer) }

    @Test fun placesInWords() { assertEquals("(−0.5, 2)", say(P(-0.5, 2))); assertEquals("(0, 0)", say(P(-0.0, -0.01))); assertEquals("3 right, 2 down", trip(P(3, -2))); assertEquals("4 up", trip(P(0, 4)))
        assertEquals("quarter turn clockwise", amount(-90.0, false)); assertEquals("half turn", amount(-180.0, true)); assertEquals("less than a quarter, anticlockwise", amount(40.0, false)); assertEquals("40° anticlockwise", amount(40.0, true)); assertEquals(-90.0, short(270.0), 1e-9) }

    /** No cut-out may fit on itself or on its mirror image, or two answers would be true. */
    @Test fun piecesHaveOneFit() { assertTrue("${Pieces.all.size}", Pieces.all.size > 50); repeat(3000) { val ps = Pieces.any(rng); assertTrue(ps.all(::onCross)); assertTrue(onCross(centroid(ps))); assertEquals("$ps", 1, carries(ps, ps).size) } }

    @Test fun everyProblemIsTrue() { val seen = HashMap<String, Int>(); val shown = HashMap<String, Int>(); var off = 0.0; val all = quests(6000)
        for ((i, q) in all.withIndex()) { seen.merge(q.family, 1, Int::plus); q.bugAnswers.keys.forEach { shown.merge(it, 1, Int::plus) }; assertTrue(q.bugAnswers.values.none { it == q.answer }); assertTrue("$q", q.difficulty in 0.0..1.0); off += abs(q.difficulty - i / 5999.0)
            when (q) {
                is SlideTo -> { assertTrue("$q", (q.ps + q.move.apply(q.ps) + listOf(q.tail, q.tail + q.by)).all { onCross(it) && abs(it.x) <= 6 && abs(it.y) <= 6 }); for ((k, p) in q.answer.split(") (").withIndex()) assertTrue(p.trim('(', ')') == say(q.ps[q.which[k]] + q.by).trim('(', ')')) }
                is ReadSlide -> { assertTrue(q.image.all { abs(it.x) <= 6 && abs(it.y) <= 6 }); val m = carries(q.ps, q.image, slack = 0.05); assertEquals("only one move fits: $q", 1, m.size); assertTrue(m[0].step.near(q.by)) }
                is SpinTo -> { val a = q.ps[q.which]; val b = q.move.apply(a); assertEquals(a far q.pin, b far q.pin, 1e-9); assertEquals(abs(q.deg), angle(a, q.pin, b), 1e-4); if (q.plain) assertTrue(q.scene.all(::onCross)); assertEquals(say(b), q.answer) }
                is FindPin -> { val m = carries(q.ps, q.image, slack = 0.05); assertEquals("$q", 1, m.size); assertTrue("$q", m[0].centre!!.near(q.pin, 1e-6)); assertEquals(q.answer, q.heard(q.pin)); for ((b, a) in q.bugAnswers) assertTrue("$b", a != q.answer); val h = Move.spin(mid(q.ps[0], q.image[0]), 180.0); if (!q.half) assertTrue("a pin halfway brings A home and leaves the others out", h.apply(q.ps[0]).near(q.image[0]) && q.ps.indices.drop(1).all { (h.apply(q.ps[it]) far q.image[it]) > 0.5 }) }
                is WhichMove -> { val real = carries(q.from, q.to, slack = 1e-5); when (q.how) { WhichMove.How.SLID, WhichMove.How.CARRIED -> { assertEquals("slide", q.answer); assertEquals(1, real.size) }; WhichMove.How.SPUN -> assertEquals("spin", q.answer); else -> assertEquals("neither", q.answer) }
                    // "Neither" must hold for the eye too: nothing that is nearly a slide or a spin.
                    if (q.answer == "neither") assertTrue("$q", carries(q.from, q.to, mayFlip = false, slack = 0.09).isEmpty()) }
                is WhatStays -> {}
                is EnoughSaid -> assertTrue(q.order.words(q.thing).endsWith(".")) } }
        assertEquals(setOf("slide-to", "read-slide", "spin-to", "find-pin", "which-move", "what-stays", "enough-said"), seen.keys); assertTrue("$seen", seen.values.all { it > 250 }); assertEquals("$shown", Bug.ALL.toSet(), shown.keys); assertTrue("$shown", shown.values.all { it > 90 }); println("SAY families $seen, shown $shown, off ${off / 6000}") }

    /** A repair ends with a question that its wrong rule gets wrong. */
    @Test fun repairsEndWithAQuestionThatShows() { for (b in Bug.ALL) repeat(400) { val q = Make.showing(b, rng, World()); assertTrue("$b: $q", q.shows(b)) } }

    /** A wrong tap is told as the wrong rule it comes from. */
    @Test fun wrongPinsAreHeard() { repeat(2000) { val q = Make.findPin(rng, true, false, true, false); for (i in q.ps.indices) { val at = whole(mid(q.ps[i], q.image[i])); if (!at.near(q.pin) && Bug.HALF in q.bugAnswers && !at.near(centroid(q.ps)) && !at.near(centroid(q.image))) assertEquals(q.bugAnswers[Bug.HALF], q.heard(at)) } } }

    /** What stays: every always, sometimes and never, by brute force. */
    @Test fun whatStaysIsSo() { for (spin in listOf(false, true)) for (c in Claim.entries) { var yes = 0; var no = 0
        repeat(3000) { n -> val ps = if (n % 3 == 0) listOf(P(1, 1), P(-1, 1), P(-1, -1), P(1, -1)) else Pieces.any(rng); val pin = if (n % 6 == 0) P.O else P(rng.nextInt(-5, 6), rng.nextInt(-5, 6)); val m = if (spin) Move.spin(pin, 15.0 * rng.nextInt(1, 24)) else Move.slide(P(rng.nextInt(1, 6), rng.nextInt(-5, 6))); val qs = m.apply(ps); val n4 = ps.size
            val so = when (c) { Claim.LENGTHS -> ps.indices.all { abs((ps[it] far ps[(it + 1) % n4]) - (qs[it] far qs[(it + 1) % n4])) < 1e-9 }; Claim.PARALLEL -> ps.indices.all { abs((ps[(it + 1) % n4] - ps[it]) cross (qs[(it + 1) % n4] - qs[it])) < 1e-9 }
                Claim.SAME_TRIP -> ps.indices.all { abs((ps[it] far qs[it]) - (ps[0] far qs[0])) < 1e-9 }; Claim.STILL -> m.centre != null }
            if (so) yes++ else no++ }
        val want = if (no == 0) "always" else if (yes == 0) "never" else "sometimes"; assertEquals("$spin $c $yes $no", want, WhatStays(spin, c, true).answer) } }

    /** How many places an order leaves open, counted by trying every way of filling its gaps. */
    @Test fun ordersCount() { val start = listOf(P(0, 0), P(2, 0), P(2, 1)); for (spin in listOf(false, true)) for (much in if (spin) listOf(null, 90, 180) else listOf(null, 3)) for (way in if (spin) listOf(null, 1, -1) else listOf(null, 0, 1, 2, 3)) for (pin in listOf(true, false)) { val o = Order(spin, much, way, pin); val ends = HashSet<String>()
        if (!spin) for (d in much?.let { listOf(it) } ?: (1..5)) for (w in way?.let { listOf(it) } ?: (0..3)) ends += say(shift(start, Order.STEP[w] * d.toDouble()))
        else for (c in if (pin) listOf(P(3, 2)) else listOf(P(3, 2), P(0, 0), P(-2, 1))) for (d in much?.let { listOf(it) } ?: listOf(30, 60, 90, 180)) for (w in way?.let { listOf(it) } ?: listOf(1, -1)) ends += say(Move.spin(c, d * w.toDouble()).apply(start))
        assertEquals("$o", if (ends.size > 2) "many" else "${ends.size}", o.count) } }

    @Test fun ways() { assertEquals("many", Order(true, 180, -1, false).count); assertEquals("1", Order(true, 180, null).count); assertEquals("2", Order(true, 90, null).count) }

    // ---- the game
    @Test fun theBriefsBoard() { val b = Dark.sample; assertEquals(675, Dark.moves.size); assertEquals(listOf(b.act), Dark.moves.filter { b.all(it) }); assertEquals(3, Dark.moves.count { b.lit(it).count { l -> l } == 3 }); assertEquals(listOf(cross(-3, -3), cross(-3, -1), cross(0, -1), cross(0, 0)), b.lands(b.act)); assertEquals(P(-1, 1), b.act.at.p) }
    @Test fun halvesMoveAsThePlaneDoes() { for (m in Dark.moves) repeat(3) { val p = cross(rng.nextInt(-3, 4), rng.nextInt(-3, 4)); assertTrue(m.on(p).p.near(m.move.apply(p.p), 1e-9)) } }
    @Test fun boardsHaveOneAnswer() { var worst = 0; for (level in 1..7) repeat(if (level < 4) 200 else 120) { val b = Dark.make(level, rng); worst = maxOf(worst, Dark.picks); val on = b.lands(b.act)
        assertTrue("$b", on.all { it.cross && onStage(it) }); assertTrue(b.props.toSet().size == b.props.size); if (level <= 5) { assertEquals("$b", listOf(b.act), Dark.moves.filter { b.all(it) }); assertTrue(b.lights.containsAll(on)) }
        when (level) { 1 -> assertEquals(Swing.PUSH, b.act.how); 2 -> assertEquals(Swing.HALF, b.act.how); 3 -> assertTrue(b.act.how == Swing.LEFT || b.act.how == Swing.RIGHT); 5 -> { assertEquals(6, b.lights.size); assertTrue(Dark.moves.count { m -> b.lit(m).count { it } == 3 } >= 2) }
            6 -> { assertEquals(2, b.lights.size); assertEquals("two props settle the move", listOf(b.act), Dark.moves.filter { m -> (0..1).all { m.on(b.props[it]) == b.lights[it] } }) }
            7 -> { assertEquals(2, b.props.size)
                // It can be done: some two places make a second move possible.
                val free = (-3..3).flatMap { x -> (-3..3).map { cross(x, it) } }.filter { it !in b.props && onStage(b.act.on(it)) && b.act.on(it).cross }; assertTrue("$b", free.any { r -> free.any { s -> r != s && Dark.second(b.props + r + s, b.act) != null } }) } }
        if (b.act.how != Swing.PUSH && level < 6) for (p in b.props) assertTrue(p far b.act.at >= 1.0) }
        println("SAY slowest board took $worst picks") }

    /** When only the place of the bolt is wrong, everything misses by one step: 2e·sin(θ/2). */
    @Test fun missesByOneStep() { repeat(4000) { val b = Dark.make(3 + it % 2, rng); val a = Act(b.act.how, if (b.act.how == Swing.PUSH) cross(rng.nextInt(-6, 7), rng.nextInt(-6, 7)) else Half(rng.nextInt(-6, 7), rng.nextInt(-6, 7))); val s = b.step(a); if (a == b.act) assertNull(s) else { assertNotNull(s); for (p in b.props) assertEquals(b.act.on(p), a.on(p) + s!!); if (a.how != Swing.PUSH) assertEquals(2 * (a.at far b.act.at) * sin(Math.toRadians(abs(a.how.deg) / 2.0)), hypot(s!!), 1e-9) } } }
    private fun hypot(h: Half) = h far Half(0, 0)
    /** The second move is found exactly when the four props look the same after a half or quarter turn. */
    @Test fun secondMoves() { var found = 0; repeat(4000) { n -> val ps = if (n % 2 == 0) { val a = cross(rng.nextInt(-3, 4), rng.nextInt(-3, 4)); val v = cross(rng.nextInt(1, 4), rng.nextInt(-2, 3)); val w = cross(rng.nextInt(-3, 0), rng.nextInt(-2, 3)); listOf(a, a + v, a + w, a + v + w) } else List(4) { cross(rng.nextInt(-3, 4), rng.nextInt(-3, 4)) }
        if (ps.toSet().size < 4) return@repeat; val act = Dark.moves.random(rng); if (ps.map(act::on).toSet() == ps.toSet()) return@repeat // doing nothing would do as well
        val s = Dark.second(ps, act); val turns = carriesSet(ps); assertEquals("$ps $act", turns, s != null); if (s != null) { found++; assertEquals(ps.map(act::on).toSet(), ps.map(s::on).toSet()); assertFalse(s.move.same(act.move)) } }; assertTrue(found > 500) }
    private fun carriesSet(ps: List<Half>): Boolean { val g = centroid(ps.map { it.p }); return listOf(90.0, 180.0).any { d -> ps.all { p -> ps.any { it.p.near(Move.spin(g, d).apply(p.p), 1e-9) } } } }

    // ---- strings, crane, wheel, dots
    @Test fun rowsCrossAtThePin() { repeat(1500) { val s = spun(rng); assertEquals(s.a far s.pin!!, s.a2 far s.pin, 1e-9); assertEquals(s.b far s.pin, s.b2 far s.pin, 1e-9); val x = org.navgurukul.geometry.core.geo.meet(mid(s.a, s.a2), mid(s.a, s.a2) + (s.a2 - s.a).left, mid(s.b, s.b2), mid(s.b, s.b2) + (s.b2 - s.b).left)!!; assertTrue("$s", x.near(s.pin, 1e-6)); assertTrue(angle(s.a, s.pin, s.b) in 35.0..145.0) }
        repeat(500) { val s = spun(rng, slid = true); assertNull(s.pin); assertTrue(abs((s.a2 - s.a) cross (s.b2 - s.b)) < 1e-9); assertTrue("two rows, seen to be two: $s", abs((s.b - s.a) dot s.move.step.unit) > 2) } }
    private fun look() = org.navgurukul.geometry.core.learn.Look.of(DoubleArray(7) { rng.nextDouble() })
    /** "Will C's row go through the same place?" It does, every time, and it is a row of its own to see. */
    @Test fun theThirdRowCrossesThereToo() { repeat(1500) { val s = spunThree(rng, 6.2); val o = s.pin!!; assertEquals(s.c far o, s.c2 far o, 1e-9); assertTrue("$s", onRow(o, s.c, s.c2).near(o, 1e-9)); fun way(p: P, q: P) = (q - p).left.unit
        for ((p, q) in listOf(s.a to s.a2, s.b to s.b2)) assertTrue("$s", abs(way(p, q) cross way(s.c, s.c2)) > sin(Math.toRadians(13.0))) } }
    /** "Only slid": a turn round one pin and as much back round another turns nothing, and moves every dot by the same step, which is never nothing. */
    @Test fun thereAndBackIsASlide() { repeat(1500) { val w = There.make(rng); val m = w.whole; assertEquals(Move.Way.SLIDE, m.way); assertEquals(2 * (w.one far w.two) * sin(Math.PI / 4), m.step.len, 1e-6); for (p in listOf(P(-90, 40), P(3, 7), w.one, w.two)) { val q = Move.spin(w.two, -w.deg).apply(Move.spin(w.one, w.deg).apply(p)); assertTrue(m.apply(p).near(q, 1e-6)); assertTrue((q - p).near(m.step, 1e-6)) } }
        // For any amount and any two pins, not only quarters.
        repeat(1500) { val a = P(rng.nextInt(-9, 10), rng.nextInt(-9, 10)); val b = a + P(rng.nextInt(1, 9), rng.nextInt(-9, 10)); val d = rng.nextInt(10, 181).toDouble(); val m = Move.spin(a, d) then Move.spin(b, -d); assertEquals(Move.Way.SLIDE, m.way); assertEquals(2 * (a far b) * sin(Math.toRadians(d / 2)), m.step.len, 1e-6) } }
    /** Where the ghosts stand and which way they face tells which one thing was not said, and nothing else fits. */
    @Test fun ghostsTellWhatWasNotSaid() { fun same(v: List<Double>, by: Double = 1e-6) = v.max() - v.min() < by
        for (g in Gap.entries) repeat(400) { val q = Silent.make(g, rng); val at = q.ends.map { it.apply(q.at) }; val turns = q.ends.map { short(it.turn) }; val slid = turns.all { abs(it) < 1e-6 }; val out = at.map { it far q.at }; val round = q.said.pin?.let { c -> at.map { it far c } }
            val fits = buildSet { if (slid && at.all { abs((it - q.at) cross (at[0] - q.at)) < 1e-6 && ((it - q.at) dot (at[0] - q.at)) > 0 } && !same(out, 1.0)) add(Gap.FAR); if (slid && same(out) && at.map { Math.round((it - q.at).dir / 45) % 8 }.toSet().size == 8) add(Gap.WAY)
                if (!slid && q.ends.size == 2 && same(round!!) && abs(turns[0] + turns[1]) < 1e-6) add(Gap.ROUND); if (!slid && q.ends.size > 4 && round != null && same(round) && turns.toSet().size == turns.size) add(Gap.MUCH); if (!slid && q.ends.size > 4 && same(turns) && at.map { Math.round(it.x) to Math.round(it.y) }.toSet().size > 6) add(Gap.PIN) }
            assertEquals("${q.said}", setOf(g), fits); assertTrue(g.words in Gap.ALL) } }
    /** A pin near the row goes to a place that is as far from both; elsewhere the finger is left alone. */
    @Test fun pinsAsFarFromRedAsFromBlue() { val dots = Dots.make(rng); repeat(1500) { val (red, blue) = twoDots(dots, rng); assertTrue((red far blue) in 70.0..135.0); val p = P(rng.nextDouble(-100.0, 100.0), rng.nextDouble(-110.0, 110.0)); val q = evenly(p, red, blue); if (q != p) { assertEquals(q far red, q far blue, 1e-6); assertTrue((q far p) < 10) } else assertTrue(abs((p far red) - (p far blue)) > 1e-9)
        val turn = Move.spin(q, 90.0); if (q != p) assertEquals("equal trails", red far turn.apply(red), blue far turn.apply(blue), 1e-6) } }
    /** One outline comes to lie on the flag, one would if the glass turned the other way, and the last one never does. They stand clear of one another. */
    @Test fun threeOutlinesOneFits() { var plain = 0; repeat(400) { val g = Trio.make(look(), rng); assertEquals(3, g.outs.size); fun lands(q: List<P>, by: Double) = Move.spin(g.nail, by).apply(q).zip(g.flag).all { (a, b) -> a.near(b, 1e-6) }
        assertEquals("$g", listOf(g.right), (0..2).filter { lands(g.outs[it], g.glass) }); assertEquals(listOf(g.other), (0..2).filter { lands(g.outs[it], -g.glass) }); val all = g.outs + listOf(g.flag); for (i in all.indices) for (k in 0 until i) assertFalse(Trio.touches(all[i], all[k])); assertTrue(all.flatten().all { abs(it.x) <= 6 && abs(it.y) <= 6 }); if (g.nail.near(P.O, 1e-9) && g.flag[0].near(P(3.4, -1.0), 1e-6)) plain++ }; assertTrue("$plain", plain < 5) }
    /** Of the five places left after two misses only one is as far from every point as from its twin. */
    @Test fun fivePlacesOneFits() { for (round in 1..2) repeat(400) { val g = Pane.make(round, look(), rng, free = true); val at = five(g, rng); assertEquals(5, at.toSet().size); assertEquals(listOf(g.nail), at.filter { p -> g.flag.zip(g.outline).all { (a, b) -> abs((p far a) - (p far b)) < 0.05 } }); for (i in at.indices) for (k in 0 until i) assertTrue((at[i] far at[k]) > 1.9) } }
    /** Lengths that look equal to one decimal are never said to differ. */
    @Test fun lengthsSideBySide() { assertEquals("4.3 = 4.3", lens(4.26, 4.29)); assertEquals("4.3 ≈ 4.3", lens(4.26, 4.34)); assertEquals("4.3 ≠ 4.4", lens(4.26, 4.4)); repeat(4000) { val a = rng.nextDouble(9.0); val b = a + rng.nextDouble(-0.3, 0.3); val (x, s, y) = lens(a, b).split(" "); assertEquals("$a $b", s == "≠", x != y) } }

    // ---- trails, drops and keys
    private val door = List(25) { P.polar(3.0, 90.0 * it / 24) } to List(25) { P.polar(8.0, 90.0 * it / 24) }
    private val push = List(25) { P(-4, 0) + P(0, -7) * (it / 24.0) } to List(25) { P(4, 0) + P(0, -7) * (it / 24.0) }
    private fun flip(ps: List<P>) = ps.map(Move.flip(ps.first(), ps.last())::apply)
    private fun straight(ps: List<P>) = List(9) { ps.first() + (ps.last() - ps.first()) * (it / 8.0) }
    @Test fun trailsAreJudgedByTheirBend() { val (a, b) = door; val (c, d) = push; assertEquals((1 - cos(Math.PI / 4)) / (2 * sin(Math.PI / 4)), abs(bend(a)), 1e-3); assertEquals(bend(a), bend(b), 1e-9); assertEquals(-bend(a), bend(flip(a)), 1e-9); assertEquals(0.0, bend(c), 1e-9)
        for (t in listOf(a, b, c, d)) assertTrue(fits(t, t, 1.0)); for (t in listOf(a, b)) { assertFalse("straight is not round", fits(straight(t), t, 1.0)); assertFalse("bent the wrong way", fits(flip(t), t, 1.0)) }; assertFalse(fits(emptyList(), a, 1.0))
        assertEquals("spin", heard(listOf(a, b), listOf(a, b))); assertEquals("slide", heard(listOf(c, d), listOf(c, d))); assertEquals("slide", heard(listOf(straight(b), straight(b).map { it - P(3, 0) }), listOf(a, b)))
        assertEquals("two scribbles are no spin", "neither", heard(listOf(flip(a), flip(b)), listOf(a, b))); assertEquals("neither", heard(listOf(b, a), listOf(a, b))); assertEquals("neither", heard(listOf(a, b), listOf(c, d))) }
    /** "Did any dot stay?" can only be asked if one truly did, or truly none. */
    @Test fun oneDotStaysOrNone() { val dots = Dots.make(rng); repeat(300) { val d = Drop.make(rng, it % 3 == 0, dots); assertEquals(if (d.slid) 0 else 1, dots.at.count { p -> d.move.apply(p) far p < 0.2 }) }
        repeat(300) { val m = Move.spin(P(rng.nextDouble(-300.0, 300.0), rng.nextDouble(-300.0, 300.0)), rng.nextDouble(-9.0, 9.0)); val d = Drop.by(m, dots) ?: return@repeat; if (!d.slid) { assertTrue(dots.near(d.c!!) far d.c < 1e-6); assertEquals(m.turn, d.deg, 1e-9) } } }
    /** Three quick presses of a turn key are three steps, even while the film still glides. */
    @Test fun quickPressesAddUp() { val t = Turntable(false).apply { pin = P.O }; fun run() { repeat(400) { t.step(0.016f) } }
         t.nudge(15.0); t.step(0.016f); t.nudge(15.0); t.step(0.016f); t.nudge(15.0); run(); assertEquals(45.0, t.turn, 1e-6); t.nudge(-15.0); t.nudge(-15.0); run(); assertEquals(15.0, t.turn, 1e-6); t.turn = 20.0; t.nudge(-15.0); run(); assertEquals(15.0, t.turn, 1e-6) }

    // ---- help in the game
    @Test fun cluesOfTheLastLevels() { repeat(150) { val s = Dark.make(7, rng); val (p, q) = Dark.helpers(s)!!; assertTrue(s.may(p) && s.may(q)); assertNotNull(Dark.second(s.props + p + q, s.act))
            val h = Dark.make(6, rng); val w = h.act.on(h.props[2]); assertFalse(h.flipped(w)); val a = h.act.on(h.props[0]).p; val b = h.act.on(h.props[1]).p; val m = Move.flip(a, b).apply(w.p); if ((m far w.p) > 0.1 && m.near(P(Math.round(m.x).toDouble(), Math.round(m.y).toDouble()), 1e-9)) assertTrue("$h", h.flipped(cross(Math.round(m.x).toInt(), Math.round(m.y).toInt()))) } }
    @Test fun cranes() { val c = Crane(P(2, 1), P(8, 5)); assertEquals("(3, 6) (7, 0)", Crane.words(c.quarter)); assertEquals("(5, 3)", Crane.words(c.half)); repeat(2000) { val k = Crane.make(rng); assertEquals(2, k.quarter.size); for (m in k.quarter) { assertEquals(m far k.p, m far k.q, 1e-9); assertEquals(90.0, angle(k.p, m, k.q), 1e-6) }
        // Nobody else on the crosses would do.
        val all = (-6..6).flatMap { x -> (-6..6).map { P(x, it) } }.filter { it != k.p && it != k.q && abs((it far k.p) - (it far k.q)) < 1e-9 }; assertEquals(k.quarter, all.filter { abs(angle(k.p, it, k.q) - 90) < 1e-6 }.toSet()); assertEquals(k.half, all.filter { abs(angle(k.p, it, k.q) - 180) < 1e-4 }.toSet()) } }
    @Test fun wheels() { val w = Wheel(20, 3, 1); assertEquals("20 right, 20 up", trip(w.slide)); repeat(500) { val v = Wheel.make(rng); assertEquals(v.r.toDouble(), abs(v.slide.x), 0.0); assertEquals(v.r.toDouble(), abs(v.slide.y), 0.0); assertTrue(Move.spin(P.O, 90.0 * v.way).apply(v.start).near(v.end)) } }
    @Test fun dotsAreEven() { val t = System.nanoTime(); val ds = scatter(224.0, 260.0, 11.0, rng); println("SAY ${ds.size} dots in ${(System.nanoTime() - t) / 1000000} ms"); assertTrue(ds.size in 900..1800); for (i in ds.indices) for (j in 0 until i) assertTrue(ds[i] far ds[j] >= 11.0) }
}
