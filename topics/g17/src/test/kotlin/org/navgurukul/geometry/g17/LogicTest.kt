package org.navgurukul.geometry.g17

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.Fact
import org.navgurukul.geometry.core.geo.Figure
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.Reasoner
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.carry
import org.navgurukul.geometry.core.geo.simple
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.geo.Span
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

class LogicTest {
    private val ABC = Tri(7.0, 5.0, 8.0) // BC 7, CA 5, AB 8

    @Test fun partsKnowTheirPlaces() { assertEquals(Part.A, Part.BC.faces); assertEquals(Part.AB, Part.C.faces); assertEquals("QR", Part.BC.say("PQR")); assertEquals("∠Q", Part.B.say("PQR")); assertEquals(60.0, ABC[Part.A], 1e-9); assertEquals("38°", ABC.show(Part.B)); assertEquals("82°", ABC.show(Part.C)); assertEquals(Part.AB, Part.poleOf(1, 0))
        for (t in Nice.wide) for (p in Part.entries) { val v = t.ps; val real = if (p.pole) v[(p.i + 1) % 3] far v[(p.i + 2) % 3] else angle(v[(p.i + 1) % 3], v[p.i], v[(p.i + 2) % 3]); assertEquals("$t $p", real, t[p], 1e-6) }
        for (t in Nice.wide) assertEquals(180, listOf(Part.A, Part.B, Part.C).sumOf { t.show(it).dropLast(1).toInt() }) }

    /** A blunt search over all triangles near this one's size: how many different ones keep the parts? */
    private fun search(t: Tri, s: Set<Part>): Count { val far = 40.0; val found = ArrayList<Tri>()
        // Fix what is tight, sweep one loose part, and watch the last condition change sign.
        if (s.count { it.pole } == 0) return Count.ENDLESS
        if (s.size < 3) return Count.ENDLESS
        if (s.size == 3 && s.count { it.pole } == 1 || s.count { it.pole } == 3) return Count.ONE
        val base = s.filter { it.pole }.take(2); if (base.size < 2) return Count.ONE; val rest = Part.entries.first { it.pole && it !in base }; val check = s.first { it !in base }
        fun miss(x: Double): Double { val m = mapOf(base[0].i to t[base[0]], base[1].i to t[base[1]], rest.i to x); val u = Tri(m.getValue(0), m.getValue(1), m.getValue(2)); return u[check] - t[check] }
        val lo = abs(t[base[0]] - t[base[1]]) + 1e-7; val hi = min(far, t[base[0]] + t[base[1]] - 1e-7); val n = 4000; var was = miss(lo)
        for (i in 1..n) { val x = lo + (hi - lo) * i / n; val now = miss(x); if (was == 0.0 || was * now < 0) found += Tri(1.0, 1.0, 1.0); was = now }
        return if (found.size >= 2) Count.TWO else Count.ONE }
    @Test fun theRuleAgreesWithASearch() { val r = Random(1); var n = 0
        for (t in Nice.wide.shuffled(r).take(40)) for (s in THREES) { if (!Nice.fair(t, s)) continue; n++; assertEquals("$t $s", search(t, s), builds(t, s)) }; assertTrue("$n", n > 500)
        assertEquals(16, THREES.count { builds(ABC, it) == Count.ONE }); assertEquals(Count.TWO, builds(ABC, setOf(Part.AB, Part.BC, Part.A))); assertEquals("3", num(twin(ABC, setOf(Part.AB, Part.BC, Part.A)).b))
        for (t in Nice.wide) { assertEquals(Count.ENDLESS, builds(t, setOf(Part.A, Part.B, Part.C))); for (f in Part.entries.toList().choose(4)) assertEquals("four parts settle it", Count.ONE, builds(t, f.toSet())); for (f in Part.entries.toList().choose(2)) assertEquals(Count.ENDLESS, builds(t, f.toSet())) }
        // A square corner with the pole facing it and one more: always one.
        for (t in Nice.wide.filter { abs(it[Part.C] - 90) < 1e-6 }) { assertEquals(Count.ONE, builds(t, setOf(Part.C, Part.AB, Part.BC))); assertEquals(Count.ONE, builds(t, setOf(Part.C, Part.AB, Part.CA))) } }
    @Test fun solvingGivesEveryTriangle() { val r = Random(2); repeat(4000) { val t = Nice.wide.random(r); val s = THREES.random(r) + (if (r.nextInt(4) == 0) setOf(Part.entries.random(r)) else emptySet()); if (!stiff(s)) return@repeat; val got = solve(s.associateWith { t[it] }); assertEquals("$t $s", if (builds(t, s) == Count.TWO) 2 else 1, got.size); assertTrue(got.any { it.same(t) }); for (u in got) for (p in s) assertEquals(t[p], u[p], 1e-4) } }
    @Test fun whatComesBackKeepsTheTightParts() { val r = Random(3); for (t in Nice.frames) for (n in 1..6) for (s in Part.entries.toList().choose(n).map { it.toSet() }) { val u = returned(t, s, r); for (p in s) assertEquals("$t $s", t[p], u[p], 1e-4); assertEquals("$t $s $u", builds(t, s) == Count.ONE, u.same(t)); if (!u.same(t)) assertTrue("$t $s $u easy to see", !u.same(t, 0.7)) } }

    @Test fun aPulledFrameKeepsItsTightParts() { val r = Random(4); val room = Span(P(-6.3, -6.3), P(6.3, 6.3)); var moved = 0; var stops = 0
        repeat(6000) { val t = Nice.frames.random(r); val c = org.navgurukul.geometry.core.geo.centroid(t.ps); val turn = r.nextDouble() * 360; val flip = r.nextBoolean(); var ps = t.ps.map { it - c }.map { if (flip) P(-it.x, it.y) else it }.map { org.navgurukul.geometry.core.geo.spin(it, P.O, turn) }; val s = Part.entries.shuffled(r).take(r.nextInt(0, 5)).toSet(); val v = r.nextInt(3)
            repeat(5) { val q = Frame.pull(ps, s, v, P(r.nextDouble(-7.0, 7.0), r.nextDouble(-7.0, 7.0)), room); val u = Tri.of(q.ps); for (p in s) assertEquals("$t $s pulling $v", t[p], u[p], 1e-3); if (q.stop) stops++; if ((q.ps[v] far ps[v]) > 0.5) moved++; ps = q.ps } }
        assertTrue("$moved", moved > 9000); assertTrue(stops > 100) }
    /** A stiff frame that is dragged or shaken stops with all of it in sight, and still answers the finger. */
    @Test fun aStiffFrameStaysInSight() { val r = Random(12); val room = Span(P(-6.3, -6.3), P(6.3, 6.3)); var went = 0; for (t in Nice.frames) repeat(12) { val c = org.navgurukul.geometry.core.geo.centroid(t.ps); val turn = r.nextDouble() * 360; var ps = t.ps.map { org.navgurukul.geometry.core.geo.spin(it - c, P.O, turn) }; val s = Span.of(ps); if (s.w > 12 || s.h > 12) return@repeat; val v = r.nextInt(3)
        for (k in 0..5) { val was = ps; ps = Frame.pull(ps, setOf(Part.AB, Part.BC, Part.CA), v, P(r.nextDouble(-9.0, 9.0), r.nextDouble(-9.0, 9.0)), room).ps; val now = Span.of(ps); if (now.w <= 12.6 && now.h <= 12.6) assertTrue("$t corner $v: $ps", ps.all { room.wider(1e-6).has(it) }); assertTrue(Tri.of(ps).same(t, 1e-6)); if ((was[v] far ps[v]) > 0.5) went++ } }; assertTrue("$went", went > 300) }
    @Test fun aLooseFrameGives() { val room = Span(P(-6.3, -6.3), P(6.3, 6.3)); for (t in Nice.frames) { val c = org.navgurukul.geometry.core.geo.centroid(t.ps); val ps = t.ps.map { it - c }
        for (n in 0..3) for (s in Part.entries.toList().choose(n).map { it.toSet() }) { val v = Frame.loosest(s); val far = (0 until 12).maxOf { k -> val q = Frame.pull(ps, s, v, ps[v] + P.polar(1.6, k * 30.0), room).ps; Part.entries.maxOf { abs(Tri.of(q)[it] - t[it]) } }; if (stiff(s)) assertTrue("$t $s stays", far < 1e-3) else assertTrue("$t $s gives when corner $v is shaken: $far", far > 0.4) } } }

    @Test fun moreThanThreePoles() { val r = Random(5); for (n in 4..6) repeat(200) { val ps = Make.loop(r, n); assertEquals(n - 3, Loop.give(ps, emptyList())); assertEquals(0, Loop.give(ps, (2..n - 2).map { Brace(0, it) })); assertEquals(max(0, n - 4), Loop.give(ps, listOf(Brace(1, 3, 2)))) }
        val sq = Make.loop(r, 4); val q = Loop.lean(sq, emptyList(), 2, sq[2] + P(2, 0), setOf(0, 1))!!; for (i in 0..3) assertEquals(sq[i] far sq[(i + 1) % 4], q[i] far q[(i + 1) % 4], 1e-3); assertTrue((q[2] far sq[2]) > 0.8) }
    @Test fun countingForFewest() { val r = Random(6); for ((k, all) in STRIPS) for (code in all) { val s = Strip.read(code); assertEquals(k, s.tris.size); assertTrue(code, Boards.flat(s)); assertTrue(s.shape.all { t -> t.c in 3.99..9.01 }); assertEquals(2 * k + 1, rank(s.pts, s.bits.map { Fewest.measure(s, it) })); assertEquals(5 * k + 1, s.bits.size) }
        repeat(400) { val q = Make.fewest(r); if (q.strip != null) { val s = q.strip; val on = q.tight.map { Fewest.measure(s, it) }; assertEquals("none wasted", q.tight.size, if (on.isEmpty()) 0 else rank(s.pts, on)); assertEquals(q.answer.toInt(), 2 * q.k + 1 - q.tight.size) } else { val n = q.n; val poles = if (q.polesTight) n else 0; assertEquals(q.answer.toInt(), 2 * n - 3 - poles); if (q.polesTight) assertEquals(q.answer.toInt(), Loop.give(q.loop!!, emptyList())) } } }

    // ---------------------------------------------------------------- roofs
    @Test fun theBoardOfTheDesign() { val b = Boards.read(Boards.FIRST, 4); val s = b.strip; assertEquals("ABC", s.names(0)); assertEquals(8.0, s.pts[0] far s.pts[1], 1e-9); assertEquals(5.0, s.pts[1] far s.pts[3], 1e-9); assertEquals(8.0, s.pts[2] far s.pts[3], 1e-9); assertEquals(5.0, s.pts[2] far s.pts[4], 1e-9); assertEquals(7.0, s.pts[3] far s.pts[4], 1e-9)
        assertEquals(55, b.open.choose(2).size); val wins = Boards.wins(b); assertEquals(4, wins.size); assertTrue("never a clamp for the middle", wins.none { w -> w.any { it.tri == 1 } })
        // Clamping the middle: CDE then fits two ways, with DE 7 or about 5.6.
        val mid = Roof.judge(s, b.tight + Bit(1, Part.C) + Bit(0, Part.A)); assertFalse(mid.home); assertEquals(listOf(5.6, 7.0), listOf(num(mid.rival!![2].b), num(s.shape[2].b)).map { it.toDouble() }.sorted()) }
    @Test fun everyBoardCanBeWonAndGuessingFails() { for ((level, all) in BOARDS) { assertTrue("$level has ${all.size}", all.size >= 40); for (line in all) { val b = Boards.read(line, level); val k = b.strip.tris.size; assertEquals(line, 2 * k + 1, b.tight.size + b.spare); assertFalse(Roof.judge(b.strip, b.tight).home); val wins = Boards.wins(b); val ways = b.open.choose(b.spare); assertTrue(line, wins.isNotEmpty()); if (level > 1) assertTrue(line, wins.size <= (if (level < 4) 0.34 else 0.2001) * ways.size); assertTrue(Boards.flat(b.strip)) } }
        for (code in STRIPS.getValue(2)) { val s = Strip.read(code); val sets = s.bits.choose(5); val good = sets.count { Roof.judge(s, it.toSet()).home }; assertTrue("$code $good of ${sets.size}", good in 20..sets.size / 2) } }
    /** Rivals keep every tight part, and a roof with only one way never gets one: tried by building roofs at random. */
    @Test fun rivalsAreHonest() { val r = Random(7); repeat(1500) { val s = Strip.read(STRIPS.getValue(r.nextInt(1, 5)).random(r)); val tight = s.bits.shuffled(r).take(r.nextInt(1, 2 * s.tris.size + 3)).toSet(); val a = Roof.judge(s, tight, r)
            val rival = a.rival; if (rival != null) { for (b in tight) for (t in s.homes(b)) assertEquals("${tight.map { s.say(it) }}", s.size(b), rival[t][s.inside(b, t)!!], 1e-3 + if (a.order.isEmpty() && rival[0].a / s.shape[0].a in 1.119..1.121) 9.0 else 0.0); assertTrue(rival.indices.any { !rival[it].same(s.shape[it]) })
                val ps = s.lay(rival); for (t in s.tris.indices) assertTrue("laid true", Tri.of(s.tris[t].map { ps[it] }).same(rival[t], 1e-6)) }
            else { assertEquals(s.tris.indices.toSet(), a.order.toSet()); assertTrue(rank(s.pts, tight.map { Fewest.measure(s, it) }) == 2 * s.tris.size + 1) }
            // Fewer sizes than ways to change can never be enough.
            if (tight.size < 2 * s.tris.size + 1) assertTrue(rival != null) } }
    /** Whenever the count of new facts falls short the roof can move, and the engine says so. */
    @Test fun looseRoofsAreNeverCalledHome() { val r = Random(8); repeat(1500) { val s = Strip.read(STRIPS.getValue(r.nextInt(2, 5)).random(r)); val tight = s.bits.shuffled(r).take(2 * s.tris.size + 1 + r.nextInt(2)).toSet(); if (rank(s.pts, tight.map { Fewest.measure(s, it) }) < 2 * s.tris.size + 1) assertFalse(Roof.judge(s, tight, r).home) } }

    // ---------------------------------------------------------------- problems
    @Test fun answersAreWorkedOut() { val r = Random(9); val seen = HashMap<String, Int>(); val bugs = HashMap<String, Int>()
        repeat(6000) { i -> val q = Make.near(r, (i % 100) / 99.0, World()); seen.merge(q.family, 1, Int::plus); q.bugAnswers.forEach { (b, a) -> bugs.merge(b, 1, Int::plus); assertTrue(b in Bug.ALL); assertTrue(a != q.answer && a.isNotBlank()) }
            when (q) {
                is HowMany -> { assertEquals(builds(q.t, q.tight).say, q.answer); if (builds(q.t, q.tight) == Count.TWO) assertTrue(!twin(q.t, q.tight).same(q.t, 0.9)) }
                is ThirdPart -> { val good = q.answer.split(' ').map { Part.valueOf(it) }; for (p in q.loose) assertEquals(p in good, solveCount(q.t, q.tight + p) == 1) }
                is WhatMatches -> if (!q.words) { val m = carry(q.tw.one, q.tw.two); assertTrue(m != null); val two = Tri.of(q.tw.two); assertEquals(two.show(q.ask), q.answer); assertEquals(q.tw.over, m!!.over); assertTrue(q.twin != q.twin.toList().sorted().joinToString("")) }
                is SameOrNot -> { assertEquals(q.answer == "same", carry(q.a, q.b, anyOrder = true) != null); if (q.how == SameOrNot.How.FIVE) { val x = Part.entries.map { q.one.show(it) }; val y = Part.entries.map { q.two.show(it) }.toMutableList(); assertEquals("five sizes in both", 5, x.count { y.remove(it) }) }; if (q.how == SameOrNot.How.TWOWAY) for (p in q.shown) assertEquals(q.one[p], q.two[p], 1e-6) }
                is OtherOne -> { val t = q.t; assertEquals(60.0, t[Part.A], 1e-9); val u = twin(t, setOf(Part.AB, Part.BC, Part.A)); assertEquals(q.answer, num(u.b)) }
                is Fewest -> assertTrue(q.answer.toInt() in 1..13)
                is WhatFinishes -> { assertTrue(q.answer.isNotEmpty()); for (o in q.plan.offers) assertTrue(o.say(q.plan), !o.say(q.plan).contains("null")) }
                else -> error("${q.family} is for Prove only") } }
        assertEquals(setOf("how-many", "third-part", "what-matches", "same-or-not", "other-one", "fewest", "what-finishes"), seen.keys); assertTrue("$seen", seen.values.all { it > 150 }); assertEquals("$bugs", Bug.ALL.toSet(), bugs.keys) }
    private fun solveCount(t: Tri, s: Set<Part>) = if (!stiff(s)) 99 else solve(s.associateWith { t[it] }).size
    @Test fun wrongIdeasSayWhatTheySay() { val s = setOf(Part.AB, Part.BC, Part.A); val aaa = setOf(Part.A, Part.B, Part.C); val sas = setOf(Part.AB, Part.CA, Part.A)
        // The first question of the design: which bring the same frame back? Three poles; AB, CA and A; AB, BC and A; three corners.
        val four = listOf(setOf(Part.AB, Part.BC, Part.CA), sas, s, aaa); fun ones(b: String?) = four.map { (if (b == null) builds(ABC, it) else claim(b, ABC, it)) == Count.ONE }
        assertEquals(listOf(true, true, false, false), ones(null)); assertEquals(listOf(true, true, true, true), ones(Bug.ANY)); assertEquals(listOf(true, true, true, false), ones(Bug.LOOSE)); assertEquals(listOf(true, true, false, true), ones(Bug.CORNERS)); assertEquals(listOf(false, false, false, false), ones(Bug.SIX))
        val r = Random(10); for (b in Bug.ALL) repeat(60) { val q = Make.showing(b, r); assertTrue(q.shows(b)) } }
    @Test fun otherOnes() { assertEquals(8, OtherOne.ALL.size); for ((q, p, x) in OtherOne.ALL) assertTrue(Triple(q, p, q - x) in OtherOne.ALL) }

    /** The reasoner agrees with the rule about which facts finish a proof, and facts that pair the wrong parts never do. */
    @Test fun finishingAgreesWithTheReasoner() { val r = Random(12); var yes = 0; var no = 0
        for (how in Plan.How.entries) repeat(if (how == Plan.How.APART) 40 else 25) { val p = Make.plan(r, how); val names = (p.one + p.two).toList().distinct(); var fig = Figure(); val at = HashMap<Char, P>(); p.one.forEachIndexed { i, c -> at[c] = p.first[i] }; p.two.forEachIndexed { i, c -> at[c] = p.second[i] }
            for (c in names) fig = fig.free("$c", at.getValue(c)); fig = fig.face(p.one).face(p.two); fun three(x: Part, n: String) = if (x.pole) x.say(n) else "∠${n[(x.i + 1) % 3]}${n[x.i]}${n[(x.i + 2) % 3]}"
            fun fact(a: Part, b: Part) = Fact.read("${three(a, p.one)} = ${three(b, p.two)}")!!
            val given = p.given.map { fact(it, it) } + (if (how == Plan.How.BOW) listOf(Fact.read("${p.one[1]}-${p.one[0]}-${p.two[1]}")!!, Fact.read("${p.one[2]}-${p.one[0]}-${p.two[2]}")!!) else emptyList()); val goal = if (p.goal != null) fact(p.goal, p.goal) else Fact.read("${p.one} ≅ ${p.two}")!!
            for (o in p.offers) if (o.matches) { val more = if (o.right) listOf(Fact.read("${three(o.part, p.one)} = 90")!!, Fact.read("${three(o.part, p.two)} = 90")!!) else listOf(fact(o.part, o.part)); val f = Reasoner(given + more, fig).follows(goal); assertEquals("$how given $given and ${o.say(p)} for $goal", p.joins(o), f); if (f) yes++ else no++ }
            else assertFalse(p.joins(o)) }
        assertTrue("$yes $no", yes > 60 && no > 40) }
    /** For a fact that pairs the wrong parts there are always two triangles that obey it, and all that was given, and differ. */
    @Test fun wrongPairsFinishNothing() { val r = Random(13); var n = 0
        /** Any triangle with these sizes, however odd. */
        fun any(known: Map<Part, Double>): Tri? { val k = LinkedHashMap(known); for (p in Part.entries.shuffled(r)) { if (stiff(k.keys)) break; if (p !in k && (p.pole || k.keys.count { !it.pole } < 2)) k[p] = if (p.pole) r.nextDouble(1.0, 25.0) else r.nextDouble(2.0, 170.0) }; return if (stiff(k.keys)) solve(k).randomOrNull(r) else null }
        while (n < 60) { val p = Make.plan(r, Plan.How.APART); val o = p.offers.firstOrNull { !it.matches } ?: continue; n++; val t = Tri.of(p.first); val known = p.known.associateWith { t[it] }
            val found = (0 until 6000).any { val u = if (o.other in known) any(known + (o.part to known.getValue(o.other))) else any(known); val v = if (u == null) null else any(known + (o.other to u[o.part])); u != null && v != null && !u.same(v, 0.05) && abs(u[o.part] - v[o.other]) < 1e-3 && p.known.all { abs(u[it] - v[it]) < 1e-3 } }
            assertTrue("${p.known} ${o.say(p)}", found) } }
    /** Every answer to the clamp question, right or wrong, can be given with the clamps there are. */
    @Test fun theTrayHoldsEveryAnswer() { val r = Random(22); var full = 0; repeat(2000) { val q = Make.fewest(r); for (a in listOf(q.answer) + q.bugAnswers.values) assertTrue("$a of ${q.answer}", a.toInt() in 0..Fewest.TRAY); if (q.bugAnswers[Bug.SIX] == "14") { full++; assertTrue(q.answer.toInt() < 12) } }; assertTrue("$full", full > 50) }
    /** "Two may fit" is said only of triangles where two do fit: a corner facing the longer side would settle it. */
    @Test fun aFactRefusedReallyLeavesTwo() { val r = Random(21); var refused = 0; for (how in Plan.How.entries) repeat(400) { val p = Make.plan(r, how); val t = Tri.of(p.first)
        for (o in p.offers) if (o.matches && !p.joins(o)) { val s = p.known + o.part; if (how == Plan.How.SHED) assertEquals(90.0, t[Part.B], 1e-6) else { refused++; assertNotEquals("${p.how} $s $t", Count.ONE, builds(t, s)) } } }; assertTrue("$refused", refused > 300) }
    @Test fun plansAreDrawable() { val r = Random(14); repeat(400) { val p = Make.plan(r); assertTrue(simple(p.first) && simple(p.second)); assertTrue(carry(p.first, p.second) != null); assertEquals(p.over, carry(p.first, p.second)!!.over) }  }

    // ---- later additions: what the screens claim
    /** The glass shop: every set of lengths that is called too little really allows another pane of the same kind with the same lengths, and nothing smaller than [Pane.need] is ever enough. */
    @Test fun theShopCutsAnotherPane() { val panes = listOf(20.0, 25.0, 30.0).map(Pane::round) + listOf(30.0, 40.0, 50.0).map(Pane::square) + Pane.box(40.0, 30.0) + Pane.box(52.0, 39.0) + Pane.diamond(48.0, 36.0)
        for (p in panes) for (bits in 0 until (1 shl p.told.size)) { val s = p.told.indices.filter { bits shr it and 1 == 1 }.toSet(); val u = p.rival(s); assertEquals("${p.name} $s", p.settled(s), u == null)
            if (u != null) { assertEquals(p.name, u.name); for (i in s) assertEquals("${p.name} ${p.told[i].name}", p.told[i].len, u.told[i].len, 1e-9); assertTrue(p.told.indices.any { abs(p.told[it].len - u.told[it].len) > 1 }); if (p.name == "rectangle") assertEquals(u.told[2].len, u.told[3].len, 1e-9) } else assertTrue(s.size >= p.need) }
        assertEquals(listOf(1, 1, 2, 2), listOf(Pane.round(20.0), Pane.square(30.0), Pane.box(40.0, 30.0), Pane.diamond(48.0, 36.0)).map { it.need })
        val shop = Shop(panes.take(1) + Pane.square(30.0) + Pane.box(40.0, 30.0)); assertEquals("1 1 2", shop.answer); assertEquals("1 1 2", shop.said(listOf(setOf(1), setOf(0), setOf(1, 3)))); assertFalse(shop.said(listOf(setOf(1), setOf(0), setOf(2, 3))) == shop.answer) }
    @Test fun threeCornersAndASideMakeThree() { for (d in OneSide.ALL) for (l in listOf(8.0, 10.0, 12.0)) { val q = OneSide(d, l); assertEquals("$d", 180, d.sum()); assertEquals("3", q.answer); q.all.forEachIndexed { i, t -> assertEquals(l, t[Part.entries[i]], 1e-9); for (k in 0..2) assertEquals(d[k].toDouble(), t[Part.corner(k)], 1e-6) }; assertEquals("the longest sides are told apart", 3, q.all.map { num(maxOf(it.a, it.b, it.c)) }.toSet().size) }
        assertEquals(listOf("10", "11.4", "15.3"), OneSide(listOf(40, 60, 80), 10.0).all.map { num(maxOf(it.a, it.b, it.c)) }.sortedBy { it.toDouble() }) }
    /** What is drawn over a frame as "another one" keeps every tight part and is not the same. */
    @Test fun othersKeepWhatIsTight() { val r = Random(21); repeat(1500) { val t = Nice.frames.random(r); val s = THREES.random(r).let { if (r.nextInt(3) == 0) it.take(2).toSet() else it }; if (!Nice.fair(t, s) && s.size == 3) return@repeat; val ps = t.ps; val list = others(t, ps, s, r)
        assertEquals("$t $s", builds(t, s) == Count.ONE, list.isEmpty()); for (o in list) { val u = Tri.of(o); for (p in s) assertEquals("$t $s $p", t[p], u[p], 1e-6); assertFalse(u.same(t, 0.01)) } } }
    /** "How long is PQ? Tap the side it will cover": the thing asked about is a side, and one of the sides on show has the right length. */
    @Test fun aSideToTapIsASide() { val r = Random(31); repeat(3000) { val q = Make.whatMatches(r, World(), false, trap = true, side = true); assertTrue(q.ask.pole); assertEquals(1, Part.entries.count { it.pole && q.tw.t.show(it) == q.answer }) } }
    /** The two sides of a page never touch, and the plate's flight stays on it when the name is read in order. */
    @Test fun platesLieApartAndFlyHome() { val r = Random(22); repeat(500) { val q = Make.whatMatches(r, World(), false); val l = Landing(q.tw, q.names, q.twin, null, r); assertTrue(Landing.clear(l.pad, l.plate, 0.3)); val f = Flight(l, listOf(0, 1, 2)); assertEquals(4, f.at.size); for (i in 0..2) assertEquals(0.0, f.at[3][i] far l.pad[i], 1e-6)
        assertEquals(0.0, f.at[1][0] far l.pad[0], 1e-9); for (ps in f.at) { assertTrue(Tri.of(ps).same(Tri.of(l.pad), 1e-6)); val u = (l.span.hi.y - l.span.lo.y) * 0.13; for (c in ps) assertTrue("$c outside ${l.span.lo} ${l.span.hi}", c.x > l.span.lo.x - u && c.x < l.span.hi.x + u && c.y > l.span.lo.y - u && c.y < l.span.hi.y + u) }
        val wrong = Flight(l, listOf(1, 0, 2)); assertEquals(0, wrong.miss); assertFalse(wrong.home) } }
    /** When a roof does not come home, the triangle that is blamed really has more than one shape. */
    @Test fun theBlameIsFair() { val r = Random(23); var n = 0; repeat(700) { val b = Boards.read(BOARDS.getValue(1 + r.nextInt(5)).random(r), 3); val pick = b.strip.bits.filter { it !in b.tight }.shuffled(r).take(b.spare); val tight = b.tight + pick; val a = Roof.judge(b.strip, tight, r); if (a.home) return@repeat; val (i, know) = Roof.stuck(b.strip, tight, a.order) ?: error("no one to blame"); n++; assertTrue("$know", builds(b.strip.shape[i], know) != Count.ONE); assertTrue(a.rival != null); for (bit in tight) assertEquals(b.strip.shape[bit.tri][bit.part], a.rival!![bit.tri][bit.part], 1e-3) }; assertTrue("$n", n > 200) }
    /** "Less" to "More": the pair shares three corners and two sides, and the short sides meet exactly as long as 1 + r > r². */
    /** The two plates lie every way round, never over each other, and the small one is laid truly into the big one. */
    @Test fun thePlatesTurn() { val r = Random(6); val ways = HashSet<Int>(); repeat(200) { val l = List(2) { org.navgurukul.geometry.core.learn.Look(tilt = r.nextDouble(), upsideDown = r.nextDouble(), noBase = r.nextDouble()) }; val f = Five.pick(r, l); assertTrue(Tri.of(f.a).same(f.one, 1e-6) && Tri.of(f.b).same(f.two, 1e-6)); assertTrue("$f", Landing.clear(f.a, f.b, 1.0)); assertTrue(Tri.of(f.laid).same(f.one, 1e-6)); val m = org.navgurukul.geometry.core.geo.centroid(f.b); assertTrue(f.laid.all { p -> org.navgurukul.geometry.core.geo.holds(f.b, p + (m - p) * 1e-3) }); ways += ((f.b[1] - f.b[0]).dir / 15).toInt() }; assertTrue("$ways", ways.size >= 8) }
    @Test fun stretchedPairsShareFive() { for (k in 1..15) { val x = 1 + k * 0.05; val s = List(4) { 60 * Math.pow(x, it - 1.0) }; val meets = s[0] + s[1] > s[2] + 1e-9; assertEquals(1 + x > x * x + 1e-9, meets); if (!meets) continue; val a = Tri(s[0], s[1], s[2]); val b = Tri(s[1], s[2], s[3]); for (p in listOf(Part.A, Part.B, Part.C)) assertEquals(a[p], b[p], 1e-9); assertFalse(a.same(b, 0.01)) } }
}
