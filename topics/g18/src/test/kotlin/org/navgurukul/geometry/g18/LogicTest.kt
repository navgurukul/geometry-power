package org.navgurukul.geometry.g18

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.carry
import org.navgurukul.geometry.core.geo.holds
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.core.math.Rat
import kotlin.math.abs
import kotlin.math.cos
import kotlin.random.Random

/** Answers are worked out a second way here, never read from the question itself. */
class LogicTest {
    private val families = listOf("grow-spot", "other-side", "name-number", "find-nail", "same-or-spoilt", "map-way", "two-zooms", "what-keeps")
    private fun value(s: String) = Exact.parse(s)!!.rational!!
    private fun spot(s: String) = s.trim('(', ')').split(", ").map { value(it).toDouble() }.let { (x, y) -> P(x, y) }
    private fun sides(ps: List<P>) = ps.indices.map { ps[it] far ps[(it + 1) % ps.size] }

    @Test fun everyAnswerIsTrue() { val rng = Random(1); val w = World(); val shown = families.associateWith { HashSet<String>() }
        for (f in families) repeat(1500) { val q = Make.of(f, rng, w); assertEquals(f, q.family); assertTrue("${q.difficulty}", q.difficulty in 0.1..1.0); assertTrue(q.stage in 1..4); assertTrue(q.hints.isNotEmpty()); shown.getValue(f) += q.bugAnswers.keys
            assertTrue("$f: a wrong idea gives the right answer", q.answer !in q.bugAnswers.values); assertTrue(q.bugAnswers.keys.all { it in Bug.ALL })
            when (q) {
                is GrowSpot -> { val k = q.k.toDouble(); val at = spot(q.answer); assertTrue(at.near(Move.grow(q.c, k).apply(q.p), 1e-9)); assertEquals(k, (at far q.c) / (q.p far q.c), 1e-9); assertEquals(0.0, (q.p - q.c) cross (at - q.c), 1e-9)
                    for ((b, s) in q.bugAnswers) { val p = spot(s); val d = q.p - q.c; assertTrue(p.x in 0.0..12.0 && p.y in 0.0..12.0); assertTrue("$b", p.near(when (b) { Bug.SHAPE -> P(q.p.x + k * d.x, q.p.y + k * d.y); Bug.HOME -> P(k * q.p.x, k * q.p.y); else -> P(q.c.x + k * d.x, q.p.y) }, 1e-9)); if (!q.grid) assertTrue((p far at) >= 3.0) else assertEquals(p, P(Math.round(p.x).toInt(), Math.round(p.y).toInt())) } }
                is OtherSide -> { val small = q.form.corners(q.a.toDouble(), q.b.toDouble()); val b2 = value(q.answer).toDouble(); val big = q.form.corners(q.a2.toDouble(), b2); assertNotNull("not the same shape", carry(small, big, mayGrow = true)); q.bugAnswers.values.forEach { assertTrue(carry(small, q.form.corners(q.a2.toDouble(), value(it).toDouble()), mayFlip = false, mayGrow = true) == null) }; assertTrue(q.a != q.b) }
                is NameNumber -> { val v = value(q.answer).toDouble(); assertEquals(q.a2.toDouble(), q.a.toDouble() * v, 1e-9); q.bugAnswers[Bug.ADD]?.let { assertEquals(q.a2.toDouble() - q.a.toDouble(), value(it).toDouble(), 1e-9) }; q.bugAnswers[Bug.BACK]?.let { assertEquals(1 / v, value(it).toDouble(), 1e-9) } }
                is FindNail -> { val n = spot(q.answer); assertEquals(q.c, n); for (i in q.ps.indices) { assertTrue(q.qs[i].near(n + (q.ps[i] - n) * q.k.toDouble(), 1e-9)); assertTrue(q.ps[i].x in 0.0..12.0 && q.qs[i].x in 0.0..12.0 && q.ps[i].y in 0.0..12.0 && q.qs[i].y in 0.0..12.0) } }
                is SameOrSpoilt -> { val r = sides(q.ps).zip(sides(q.qs)) { a, b -> b / a }; val n = q.ps.size; val even = r.all { abs(it - r[0]) < 1e-6 } && q.ps.indices.all { abs(angle(q.ps[(it + n - 1) % n], q.ps[it], q.ps[(it + 1) % n]) - angle(q.qs[(it + n - 1) % n], q.qs[it], q.qs[(it + 1) % n])) < 1e-6 }; assertEquals("${q.how}", if (even) SameOrSpoilt.TRUE else SameOrSpoilt.SPOILT, q.answer)
                    val bent = q.ps.indices.maxOf { abs(angle(q.ps[(it + n - 1) % n], q.ps[it], q.ps[(it + 1) % n]) - angle(q.qs[(it + n - 1) % n], q.qs[it], q.qs[(it + 1) % n])) }; if (!even) assertTrue("${q.how} is spoilt too little to see: $r, $bent°", r.max() / r.min() > 1.15 || bent > 8) }
                is MapWay -> { val cm = if (q.toMap) value(q.answer) else q.cm; val km = if (q.toMap) q.km else value(q.answer); assertEquals(q.s.toDouble() * cm.toDouble() / q.zoom.toDouble(), km.toDouble(), 1e-9); assertTrue(cm.toDouble() in 2.0..12.0) }
                is TwoZooms -> { val v = value(q.answer).toDouble(); if (q.undo) assertEquals(12.0, 12 * q.k1.toDouble() * v, 1e-9) else assertEquals(12 * q.k1.toDouble() * q.k2!!.toDouble(), 12 * v, 1e-9) }
                is WhatKeeps -> assertTrue(q.answer in WhatKeeps.SAYS) } }
        // Every wrong idea can show in at least one family, and those of the design show where the design says.
        assertEquals(Bug.ALL.toSet(), shown.values.flatten().toSet()); assertEquals(setOf(Bug.SHAPE, Bug.HOME, Bug.ONE), shown["grow-spot"]); assertEquals(setOf(Bug.ADD, Bug.BACK, Bug.ONE), shown["other-side"]); assertEquals(setOf(Bug.ADD, Bug.SHAPE, Bug.BACK), shown["name-number"]); assertEquals(setOf(Bug.HOME, Bug.MIDDLE), shown["find-nail"]); assertEquals(setOf(Bug.ADD, Bug.ONE), shown["same-or-spoilt"]) }

    /** No family falls back on the same figure again and again. */
    @Test fun figuresVary() { for (f in listOf("grow-spot", "find-nail", "same-or-spoilt", "other-side")) { val rng = Random(11); val met = HashMap<String, Int>(); repeat(1500) { val q = Make.of(f, rng, World()); met.merge(when (q) { is GrowSpot -> "${q.c} ${q.p} ${q.k}"; is FindNail -> "${q.ps} ${q.c} ${q.k}"; is SameOrSpoilt -> "${q.ps} ${q.qs}"; is OtherSide -> "${q.a} ${q.b} ${q.k}"; else -> "" }, 1, Int::plus) }; val most = met.maxBy { it.value }; assertTrue("$f: ${most.value} of 1500 are ${most.key}", most.value < 90) } }
    /** What is laid on the second shape is a true copy of the first, shares a corner with it, and has the size of every corner that was not pulled. */
    @Test fun theCopyLaidOnItIsTrue() { val rng = Random(12); for (how in How.entries) repeat(200) { val q = Make.sameOrSpoilt(rng, how, it % 2 == 0, 0.5); val w = { s: List<P> -> s.maxOf { p -> p.x } - s.minOf { p -> p.x } }; val h = { s: List<P> -> s.maxOf { p -> p.y } - s.minOf { p -> p.y } }
        if (how == How.CORNER) { assertEquals(q.ps.size - 1, q.ps.indices.count { i -> (q.ps[i] * q.fit).near(q.qs[i], 1e-9) }); assertTrue((q.ps[q.shared] * q.fit).near(q.qs[q.shared], 1e-9)) } else { assertTrue(w(q.ps) * q.fit <= w(q.qs) + 1e-9 && h(q.ps) * q.fit <= h(q.qs) + 1e-9); assertEquals(q.same, abs(w(q.ps) * q.fit - w(q.qs)) + abs(h(q.ps) * q.fit - h(q.qs)) < 1e-9) } } }
    @Test fun roundingIsAdmitted() { assertEquals("about 1.3", roughly(19.0 / 15)); assertEquals("1.4", roughly(1.4)); assertEquals("1½", roughly(1.5)); assertEquals("1⅓", roughly(4.0 / 3)); assertEquals("about 1.2", roughly(7.0 / 6)) }

    @Test fun theDesignsOwnNumbers() { val q = GrowSpot(P(1, 1), P(3, 2), 3.r, true); assertEquals("(7, 4)", q.answer); assertEquals(mapOf(Bug.SHAPE to "(9, 5)", Bug.HOME to "(9, 6)", Bug.ONE to "(7, 2)"), q.bugAnswers); assertTrue(Rule.toMiddle(P(1, 1), P(3, 2), 3.0, P(6, 6)).near(P(12, 9)))
        val s = OtherSide(4.r, 10.r, rat(3, 2), false, Outline.FRAME, "a" to "b"); assertEquals("15", s.answer); assertEquals("12", s.bugAnswers[Bug.ADD]); assertEquals("6⅔", s.bugAnswers[Bug.BACK]); assertEquals("6", TwoZooms(2.r, 3.r).answer); assertEquals("5", TwoZooms(2.r, 3.r).bugAnswers[Bug.ZOOMS])
        assertEquals("1¼", TwoZooms(rat(4, 5), null).answer); val add = Rule.add(P.O, P(3, 4), 3.0); assertTrue(add.near(P(4.8, 6.4), 1e-9)) }

    @Test fun wantedDifficultyIsMet() { val rng = Random(2); for (i in 2..17) { val want = i / 20.0; // the hardest question here is about 0.8
            val off = List(60) { abs(Make.near(rng, want, World()).difficulty - want) }.average(); assertTrue("want $want, off by $off", off < 0.2) } }
    @Test fun repairsAskWhatShowsTheIdea() { val rng = Random(3); for (b in Bug.ALL) repeat(200) { val q = Make.showing(b, rng, World()); assertTrue(b in q.bugAnswers) } }

    @Test fun claimsHoldAsOftenAsTheySay() { val rng = Random(4); val met = Claim.entries.associateWith { intArrayOf(0, 0) }
        repeat(3000) { val ps = List(3) { P(rng.nextDouble(0.0, 9.0), rng.nextDouble(0.0, 9.0)) }; if (abs((ps[1] - ps[0]) cross (ps[2] - ps[0])) < 1.5) return@repeat; val c = P(rng.nextDouble(-3.0, 12.0), rng.nextDouble(-3.0, 12.0)); val k = listOf(0.5, 0.75, 1.5, 2.0, 3.0).random(rng); val qs = ps.map { Rule.truth(c, it, k) }; val i = rng.nextInt(3); val j = (i + 1) % 3; val l = (i + 2) % 3; val far = P(rng.nextDouble(-9.0, 9.0), rng.nextDouble(-9.0, 9.0))
            fun tell(q: Claim, yes: Boolean) { met.getValue(q)[if (yes) 1 else 0]++ }
            tell(Claim.CORNERS, abs(angle(ps[j], ps[i], ps[l]) - angle(qs[j], qs[i], qs[l])) < 1e-6); tell(Claim.PARALLEL, abs((ps[j] - ps[i]) cross (qs[j] - qs[i])) < 1e-6); tell(Claim.ONE_STILL, Rule.truth(c, c, k).near(c) && !Rule.truth(c, c + far, k).near(c + far)); tell(Claim.LENGTHS, abs((ps[j] far ps[i]) - (qs[j] far qs[i])) < 1e-9); tell(Claim.STILL_INSIDE, holds(ps, c)) }
        for ((q, n) in met) assertEquals("$q ${n.toList()}", q.truth, if (n[0] == 0) "always" else if (n[1] == 0) "never" else "sometimes") }

    @Test fun numbersAreReadAsTheyAreWritten() { for (d in listOf(1, 2, 3, 4, 5, 6, 8)) for (n in 1..60) { val r = Rat.of(n, d); assertEquals(num(r), r, value(num(r).replace(' ', '+').let { if ('+' in it) "$n/$d" else it })) }; assertEquals("−2", num((-2).r)); assertEquals("(4½, 3)", place(P(4.5, 3.0))) }

    // -------------------------------------------------------------------------------------------- the game

    private fun winners(b: Board, k: Rat, from: Frame = Frame.ALL): List<P> { val out = ArrayList<P>(); for (x in 0..12) for (y in 0..12) { // a second, slower way: carry every head and look at the screen
            val z = WIDE / from.w; val c = P(x, y); val r = HEAD * z * k.toDouble(); fun lands(p: P) = c + ((p - from.lo) * z - c) * k.toDouble()
            if (b.family.map(::lands).all { it.x >= r - 1e-6 && it.y >= r - 1e-6 && it.x <= 12 - r + 1e-6 && it.y <= 12 - r + 1e-6 } && b.strangers.map(::lands).all { it.x <= -r + 1e-6 || it.y <= -r + 1e-6 || it.x >= 12 + r - 1e-6 || it.y >= 12 + r - 1e-6 }) out += c }; return out }
    private fun fair(b: Board) { val why = "level ${b.level}: ${b.family} ${b.strangers} ${b.key}"; assertEquals(4, b.family.size); assertEquals(6, b.strangers.size); assertEquals(why, 10, (b.family + b.strangers).toSet().size); assertTrue(why, b.wins(b.goal)); assertTrue(why, b.misses(b.goal).isEmpty()); assertTrue(b.misses(Frame.ALL).isNotEmpty()); assertTrue(why, b.key.all { it.second in b.cards && it.first.x in 0.0..12.0 && it.first.y in 0.0..12.0 })
        val from = if (b.level == 6) Frame.ALL.press(b.key[0].first, HALF) else Frame.ALL; val k = b.key.last().second
        if (b.level != 5) { val w = winners(b, k, from); assertEquals(why, w.toSet(), Boards.solve(b, k, from).toSet()); assertTrue(why, b.key.last().first in w); assertTrue("$why: ${w.size} dots", w.size in 1..5); if (b.level < 5) for (o in Boards.ZOOMS - k) assertTrue(why, winners(b, o).isEmpty()) } else assertTrue(why, b.key.map { it.second }.toSet() == b.cards.toSet())
        if (b.level < 6) { val m = P(Math.round(b.middle.x).toInt(), Math.round(b.middle.y).toInt()); for (z in Boards.ZOOMS) assertFalse("$why: the middle wins", b.wins(Frame.ALL.press(m, z))) } else { assertTrue("$why: the aunt is in the photo", Frame.ALL.gone(b.family[3])); assertTrue(b.family.take(3).all(Frame.ALL::whole)); assertTrue(why, from.whole(b.family[3])); assertTrue("$why: won without zooming out", Boards.ZOOMS.all { winners(b, it).isEmpty() })
            // Whoever lets her in from some other dot can nearly always still win.
            var open = 0; var good = 0; for (x in 0..12) for (y in 0..12) { val f = Frame.ALL.press(P(x, y), HALF); if (b.family.all(f::whole)) { open++; if (Boards.ZOOMS.any { z -> winners(b, z, f).isNotEmpty() }) good++ } }; assertTrue("$why: $good of $open openings", good >= 0.6 * open) }
        for (x in 0..12 step 4) for (y in 0..12 step 3) { val f = from.press(P(x, y), k); assertEquals(b.wins(f), b.misses(f).isEmpty()) }; assertTrue(b.asked().let { it.answer !in it.bugAnswers.values }) }
    @Test fun boardsAreFairAndQuick() { val rng = Random(5); for (level in 1..6) { val t = System.nanoTime(); var slow = 0L; repeat(120) { val a = System.nanoTime(); val b = Boards.make(level, rng); slow = maxOf(slow, System.nanoTime() - a); assertEquals(level, b.level); fair(b) }; println("SAY level $level: slowest board ${slow / 1000000} ms, ${(System.nanoTime() - t) / 1000000} ms in all"); assertTrue("level $level took ${slow / 1000000} ms", slow < 1_500_000_000) }
        for (level in 1..6) fair(Boards.make(level, rng, 0)) }
    @Test fun theDotUnderTheFingerStays() { val rng = Random(6); repeat(500) { val f = Frame.ALL.press(P(rng.nextInt(13), rng.nextInt(13)), listOf(HALF, 2.r).random(rng)); val d = P(rng.nextInt(13), rng.nextInt(13)); val k = Boards.ZOOMS.random(rng); val g = f.press(d, k); val w = f.lo + d * (f.w / 12); assertTrue(f.lands(w).near(d, 1e-9)); assertTrue(g.lands(w).near(d, 1e-9)); val o = P(rng.nextInt(13), rng.nextInt(13)); assertTrue(g.lands(o).near(Rule.truth(d, f.lands(o), k.toDouble()), 1e-9)) } }
    @Test fun aRandomPressHardlyEverWins() { val rng = Random(7); var won = 0; repeat(200) { val b = Boards.make(2, rng); won += Boards.ZOOMS.sumOf { Boards.solve(b, it).size } }; assertTrue("$won of ${200 * 507}", won / (200.0 * 507) < 0.01) }

    // -------------------------------------------------------------------------------------------- the other places

    @Test fun onlyTimesSewsFlat() { val rng = Random(8); repeat(50) { val q = Quilt.make(rng); assertTrue(Sewn(q.pieces).flat); val good = Sewn(q.pieces.indices.map(q::times)); assertTrue(good.flat && good.same(q)); val bad = Sewn(q.pieces.indices.map(q::adding)); assertFalse(bad.flat); assertEquals(12.r, bad.leftHigh); assertEquals(16.r, bad.rightHigh); assertEquals(6.r, q.adding(0).first) } }
    @Test fun aThreadKeepsItsLength() { val rng = Random(9); repeat(60) { val long = rng.nextInt(4, 13).toDouble(); val r = Road.make(rng, long, 0.0, 0.0, 9.0, 7.0); for (bend in listOf(1.0, 0.6, 0.0)) assertEquals(long, r.thread(bend).zipWithNext { a, b -> a far b }.sum(), 1e-6); assertEquals(long, r.thread(0.0).let { it.first() far it.last() }, 1e-6); assertTrue(r.thread().all { it.x > -0.6 && it.x < 9.6 && it.y > -0.6 && it.y < 7.6 }); assertEquals(1.0, r.bends.last(), 0.0); assertEquals(long / 2, r.thread(1.0, part = 0.5).zipWithNext { a, b -> a far b }.sum(), 1e-6) } }
    @Test fun leaningHidesHeight() { for (k in listOf(1.25, 1.5, 2.0)) assertEquals(k, hides(leanFor(k)), 1e-9); assertEquals(60.0, leanFor(2.0), 1e-6); assertEquals(48.19, leanFor(1.5), 0.01); assertEquals(1.0, 2.0 * cos(leanFor(2.0) * Math.PI / 180), 1e-9) }
    @Test fun tilesFillTheBigTriangle() { val u = P(2.0, 0.4); val v = P(0.7, 1.8); val one = abs(u cross v) / 2; for (k in 2..5) { val cells = (1..k).flatMap { Cell.row(it) }; assertEquals(k * k, cells.size); assertEquals((1..k).map { 2 * it - 1 }, (1..k).map { Cell.row(it).size }); val big = listOf(P.O, u * k.toDouble(), v * k.toDouble())
            for (c in cells) { val t = c.corners(u, v); assertEquals(one, abs((t[1] - t[0]) cross (t[2] - t[0])) / 2, 1e-9); assertNotNull(carry(listOf(P.O, u, v), t, mayFlip = false)); val m = t.reduce(P::plus) / 3.0; assertTrue(holds(big, m)); assertEquals(1, cells.count { holds(it.corners(u, v), m) }) } } }
    @Test fun onePlaceLiesOnItself() { for (c in LAID) { val f = onItself(c); assertTrue(f.near(c + f / 3.0, 1e-9)); assertTrue("$c", f.x in 0.0..12.0 && f.y in 0.0..12.0 && c.x + 4 <= 12 && c.y + 4 <= 12); assertTrue("$c", (f far P(6, 6)) > 1.5 && (f far (c + P(2, 2))) > 1.5) } }
    @Test fun outlinesStayTheSameShape() { for (o in Outline.entries) for (k in listOf(0.5, 1.5, 3.0)) assertNotNull(carry(o.corners(4.0, 6.0), o.corners(4 * k, 6 * k).map { spin(it, P(1, 2), 40.0) }, mayFlip = false, mayGrow = true)) }
}
