package org.navgurukul.geometry.g30

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.Corner
import org.navgurukul.geometry.core.geo.Fact
import org.navgurukul.geometry.core.geo.Figure
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.Reasoner
import org.navgurukul.geometry.core.geo.SameAngle
import org.navgurukul.geometry.core.geo.SameLength
import org.navgurukul.geometry.core.geo.Side
import org.navgurukul.geometry.core.geo.Verdict
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.learn.World
import kotlin.math.abs
import kotlin.math.min
import kotlin.random.Random

class LogicTest {
    private val r = Random(30)
    private fun near(want: Double, got: Double, by: Double = 1e-9, what: String = "") = assertTrue("$what: wanted $want, got $got", abs(want - got) <= by)
    private fun gap(d: Double = 150.0, turn: Double = r.nextDouble() * 360): Window { val a = P(r.nextDouble(100.0, 200.0), r.nextDouble(100.0, 200.0)); return Window(mapOf("A" to a, "B" to a + P.polar(d, turn)), listOf(Rail("A", "B"))) }
    private fun corner(deg: Double = r.nextDouble(40.0, 70.0), l: Double = 180.0, s: Double = l / r.nextDouble(1.8, 2.4), left: Boolean = r.nextBoolean()): Window { val o = P(60, 60); val t = r.nextDouble() * 360; return Window(mapOf("O" to o, "X" to o + P.polar(l, t), "Y" to o + P.polar(s, if (left) t + deg else t - deg)), listOf(Rail("O", "X"), Rail("O", "Y"))) }
    private fun wall(on: Boolean): Window { val t = r.nextDouble() * 360; val a = P(100, 100); val b = a + P.polar(200.0, t); val f = a + P.polar(r.nextDouble(70.0, 130.0), t); return Window(mapOf("A" to a, "B" to b, "P" to if (on) f else f + P.polar(80.0, t + 90)), listOf(Rail("A", "B", Run.LINE))) }

    // ---------------------------------------------------------------- hands and windows

    @Test fun trueRecipesHoldEverywhere() = repeat(300) { i -> val g = gap(); val c = corner(); val s = min(c["X"] far c["O"], c["Y"] far c["O"]); val off = wall(false); val on = wall(true)
        for ((goal, w, st) in listOf(Triple(Goal.SIDES, g, Recipe.sides(g)), Triple(Goal.HALF, g, Recipe.half(g, taken("A", "B"))), Triple(Goal.HALF, g, Recipe.half(g, Guess(r.nextDouble(80.0, 200.0)))), Triple(Goal.CORNER, c, Recipe.corner(c, s * 0.8)), Triple(Goal.CORNER, c, Recipe.corner(c, s * 0.7, s)),
            Triple(Goal.SQUARE, off, Recipe.square(off, 100.0)), Triple(Goal.SQUARE, on, Recipe.square(on, 50.0, 90.0)), Triple(Goal.BEYOND, g, Recipe.beyond(g)))) { val v = judge(goal, w, st, Random(i)); assertTrue("$goal $st: ${v.what} here ${v.here}", v.always); assertTrue("$goal was tried in ${v.tried}", v.tried >= 4) } }
    @Test fun falseRecipesFailSomewhere() = repeat(300) { i -> val g = gap(); val c = corner(); val sq = wall(i % 2 == 0)
        for ((goal, w, st, bug) in listOf(F(Goal.SIDES, g, Recipe.sidesByEye(g, P.polar(150.0, (g["B"] - g["A"]).dir + 60)), Bug.EYE), F(Goal.HALF, g, Recipe.halfByEye(g), Bug.EYE), F(Goal.HALF, g, Recipe.half(g, Guess(90.0), Guess(120.0)), Bug.CHANGE), F(Goal.CORNER, c, Recipe.cornerByEye(c), Bug.EYE),
            F(Goal.CORNER, c, Recipe.cornerEnds(c), Bug.ENDS), F(Goal.CORNER, c, Recipe.cornerFar(c), Bug.FAR), F(Goal.CORNER, c, Recipe.cornerHalvers(c), Bug.HALVERS), F(Goal.SQUARE, sq, Recipe.squareByEye(sq), Bug.EYE))) { val v = judge(goal, w, st, Random(i)); assertFalse("$bug passed", v.always); assertEquals(bug, fault(goal, w, st, v.what)) } }
    private data class F(val goal: Goal, val w: Window, val steps: List<Step>, val bug: String)
    /** The numbers in the design's table of wrong ideas: a corner of 60° with arms 120 and 60. */
    @Test fun theWrongLinesLeanAsTheDesignSays() { val w = Window(mapOf("O" to P.O, "X" to P(120, 0), "Y" to P.polar(60.0, 60.0)), listOf(Rail("O", "X"), Rail("O", "Y")))
        fun lean(s: List<Step>) = Made(w, s).lean(s.size - 1)
        near(30.0, lean(Recipe.corner(w, 40.0)), 1e-6); near(40.9, lean(Recipe.cornerEnds(w)), 0.05); near(19.1, lean(Recipe.cornerFar(w)), 0.05); near(0.0, lean(Recipe.cornerHalvers(w)), 1e-6) }
    /** A second opinion: the app's own live figure, shaken hundreds of times. */
    @Test fun theLiveFigureAgrees() { val g = gap(150.0, 0.0); val c = corner(60.0, 180.0, 90.0, true); val f = Random(3)
        fun ask(w: Window, st: List<Step>, fact: (Twin) -> String): Verdict { val t = figure(w, st)!!; return t.figure.verdict(Fact.read(fact(t))!!, f) }
        val sides = Plan(g).apply { swing("A", taken("A", "B")); swing("B", taken("A", "B")); lath("A", cross(0, 1)[0]) }.steps; for (x in listOf("AK1 = AB", "K1B = AB")) assertTrue(x, ask(g, sides) { x } is Verdict.Always)
        val half = Recipe.half(g, taken("A", "B")); assertTrue(ask(g, half) { "K1K2 ⟂ AB" } is Verdict.Always)
        val short = if ((c["X"] far c["O"]) < (c["Y"] far c["O"])) "X" else "Y"; val long = if (short == "X") "Y" else "X"
        val even = Plan(c).apply { val i = swing("O", taken("O", short)); val p = cross(if (long == "X") -1 else -2, i).last(); val a = swing(p, taken(p, short)); val b = swing(short, taken(p, short)); lath("O", farthest(cross(a, b), "O")) }.steps
        val t = figure(c, even)!!; val last = t.names[(even.last() as Lath).b]!!; assertTrue(judge(Goal.CORNER, c, even).always)
        // The figure lets either arm be the longer one, so ask only of pictures like ours.
        repeat(40) { val s = t.figure.shake(f, sameOrder = true); near(angle(s["X"], s["O"], s[last]), angle(s["Y"], s["O"], s[last]), 1e-6) }
        for (st in listOf(Recipe.cornerEnds(c), Recipe.cornerFar(c))) { val u = figure(c, st)!!; val m = u.names[(st.last() as Lath).b]!!; assertFalse(u.figure.verdict(Fact.read("∠XO$m = ∠YO$m")!!, f) is Verdict.Always) } }
    @Test fun twoSwings() { assertEquals(0, meetings(5, 5, 12)); assertEquals(1, meetings(6, 6, 12)); assertEquals(2, meetings(7, 7, 12)); assertEquals(1, meetings(16, 4, 12)); assertEquals(0, meetings(17, 4, 12)); near(6.0, cutAt(7.0, 7.0, 12.0)); near(4.667, cutAt(7.0, 9.0, 12.0), 1e-3)
        repeat(4000) { val a = r.nextInt(1, 20); val b = r.nextInt(1, 20); val d = r.nextInt(1, 20); val ps = meet(Circle(P.O, a.toDouble()), Circle(P(d, 0), b.toDouble())); assertEquals("$a $b $d", meetings(a, b, d), ps.size); for (p in ps) near(cutAt(a.toDouble(), b.toDouble(), d.toDouble()), p.x, 1e-6) }
        assertEquals(1, stepsIn(10.0, 3.0)); assertEquals(2, stepsIn(14.0, 3.0)); assertEquals(0, stepsIn(5.0, 3.0)); repeat(2000) { val d = r.nextDouble(2.0, 60.0); val s = r.nextDouble(1.0, 9.0); stepsIn(d, s)?.let { n -> val left = d - 2 * n * s; assertTrue(left > 0 && left < 2 * s) } } }
    /** However wide two equal swings are, their crossings never leave one line, and it halves the gap. */
    @Test fun equalSwingsNeverLeaveOneLine() = repeat(3000) { val w = gap(r.nextDouble(60.0, 260.0)); val rad = (w["A"] far w["B"]) * r.nextDouble(0.501, 3.0); for (p in meet(Circle(w["A"], rad), Circle(w["B"], rad))) near(0.0, ((p - mid(w["A"], w["B"])) dot (w["B"] - w["A"]).unit), 1e-6) }

    // ---------------------------------------------------------------- the game

    @Test fun everyWallCanBeWonAndTempts() { for ((level, seeds) in Boards.GOOD) { assertTrue(seeds.size >= 20); for (s in seeds) { val b = Boards.make(level, s, sure = true); assertNotNull("level $level, $s", b); assertNotNull(Boards.hit(b!!, b.key)); assertEquals(b.key.size, b.strokes); assertEquals(3, b.windows.size)
            for ((i, w) in b.windows.withIndex()) { assertTrue("level $level, $s: ${w.ps}", w.ps.all { it.x in 30.0..298.0 && it.y in 30.0..298.0 }); if (level != 3 && level != 5) assertTrue(w.ps.all { (it far b.gold[i]) >= 30 }) }
            if (level == 2 || level == 4) { val here = Boards.all(b, b.strokes, 1); assertTrue("level $level, $s tempts nobody", here.any { Boards.hit(b, it) == null }); assertTrue("level $level, $s: ${here.count { Boards.hit(b, it) != null }} ways", here.count { Boards.hit(b, it) != null } in 1..2); for (n in 1 until b.strokes) assertTrue("level $level, $s has a shorter way", Boards.all(b, n).isEmpty()) } } } }
    @Test fun theWallFromTheDesign() { val b = Boards.FIRST; val pairs = Boards.pairs(b); assertEquals(66, pairs.size); assertEquals(4, pairs.count { Boards.hit(b, it, 1) != null }); assertEquals(1, pairs.count { Boards.hit(b, it) != null }); near(240.0, b.gold[1].x, 2.0); near(Boards.W - 135, b.gold[1].y, 2.0) }
    /** Tapping about does not win. */
    @Test fun luckRarelyWins() { for ((level, most) in listOf(1 to 0.36, 2 to 0.04)) { var wins = 0; var all = 0; for (s in Boards.GOOD[level]!!) { val b = Boards.make(level, s, true)!!; val p = Boards.pairs(b); all += p.size; wins += p.count { Boards.hit(b, it) != null } }; println("SAID luck at level $level: ${100.0 * wins / all}%"); assertTrue(wins.toDouble() / all < most) } }
    @Test fun aShorterWayIsFound() { val b = Boards.make(1, Boards.GOOD[1]!![0], true)!!; assertNotNull(Boards.shorter(Board(6, b.windows, b.gold, 3, b.key), 3)); val h = Boards.make(3, Boards.GOOD[3]!![0], true)!!; val t = System.nanoTime(); val s = Boards.shorter(h, 4); println("SAID the hunt took ${(System.nanoTime() - t) / 1000000} ms and found $s"); if (s != null) assertNotNull(Boards.hit(h, s)) }

    // ---------------------------------------------------------------- questions

    @Test fun everyQuestionIsSound() { val seen = HashMap<String, Int>(); val traps = HashSet<String>(); repeat(6000) { i -> val q = Make.of(r, Make.ALL[i % 8], World(), r.nextDouble()); seen.merge(q.family, 1, Int::plus); traps += q.bugAnswers.keys; check(q)
            assertTrue(q.difficulty in 0.0..1.0); assertTrue(q.bugAnswers.values.none { it == q.answer || it.isBlank() }); for (d in 1..4) assertTrue(q.ask(d).split(" ").size <= 32); assertTrue(q.hints.size >= 2) }; assertEquals(8, seen.size); println("SAID traps in questions: $traps")
        for (b in Bug.ALL) repeat(40) { val q = Make.forBug(r, b, World()); assertTrue(b, b in q.bugAnswers); check(q) } }
    @Test fun questionsComeAsHardAsAsked() { var far = 0.0; repeat(800) { val w = it / 799.0; far += abs(Make.near(r, w, World()).difficulty - w) }; assertTrue("off by ${far / 800}", far / 800 < 0.16) }
    /** Works each answer out again in another way. */
    private fun check(q: Q) { when (val t = q.task) {
        is Task.Arc -> { val on = t.dots.filter { abs((it.value far t.a) - t.r) < 1e-6 }.keys; assertEquals(q.answer, Make.letters(on)); assertTrue(on.size in 2..4); for ((n, p) in t.dots) { if (n !in on) assertTrue(abs((p far t.a) / t.r - 1) > 0.27); assertTrue(p.x in 20.0..308.0 && p.y in 20.0..308.0) }
            assertTrue("the pin B lies plainly off the ring", abs((t.b far t.a) / t.r - 1) >= Make.OFF); assertTrue(t.dots.values.all { (it far t.b) > 30 }) }
        is Task.Walk -> { var at = 0; repeat(t.n) { at += t.p }; assertTrue(at < t.ticks); repeat(t.m) { at -= t.q }; assertEquals(q.answer, "$at"); assertTrue(at > 0) }
        is Task.Meet -> assertEquals(q.answer, "${meet(Circle(P.O, t.r1.toDouble()), Circle(P(t.d, 0), t.r2.toDouble())).size}")
        is Task.Cut -> { val x = meet(Circle(P.O, t.r1.toDouble()), Circle(P(t.d, 0), t.r2.toDouble())); assertEquals(2, x.size); val m = t.d / 2.0; assertEquals(q.answer, if (abs(x[0].x - m) < 1e-9) Q.MID else if (x[0].x < m) Q.NEAR_A else Q.NEAR_B) }
        is Task.Holds -> { val v = judge(t.goal, t.window, t.steps, r); assertEquals("${t.goal} ${t.bug} ${v.here}", q.answer, if (v.always) Q.YES else Q.NO); assertEquals(t.steps.size, t.pages.last()); if (t.bug != null) assertEquals(t.bug, fault(t.goal, t.window, t.steps, v.what)); assertTrue(t.pages.size in 1..6) }
        is Task.Make -> { val s = Make.steps(t.goal, t.window, null, r)!!; assertTrue(judge(t.goal, t.window, s, r).always); for (b in q.bugAnswers.keys) Make.steps(t.goal, t.window, b, r)?.let { w -> val v = judge(t.goal, t.window, w, r); assertFalse(v.always); assertEquals(q.bugAnswers[b], Q.say(fault(t.goal, t.window, w, v.what))) } }
        is Task.Miss -> { assertTrue("${t.goal} ${t.steps}", judge(t.goal, t.window, t.steps, r).always); val names = Make.names(Made(t.window, t.steps), t.letters); for ((b, a) in q.bugAnswers) { val s = Boards.strokes(Made(t.window, t.steps, t.hidden)).first { Boards.say(it) { n -> names[n] ?: n } == a }; assertFalse("$b holds", judge(t.goal, t.window, t.steps.mapIndexed { i, x -> if (i == t.hidden) s else x }, r).always) } }
        is Task.Facts -> { assertEquals(q.answer, Make.letters(Make.promised(t))); for (a in t.arcs) for (m in a.marks) near(t.ps.getValue(a.pin) far t.ps.getValue(m), t.arcs.first { it.opening == a.opening }.let { t.ps.getValue(it.pin) far t.ps.getValue(it.marks[0]) }, 1e-6) } } }
    /** What the arcs promise, and nothing more: the app's reasoner is asked too. */
    @Test fun theReasonerAgreesAboutPromises() { for (corner in listOf(false, true)) for (same in listOf(false, true)) for (wide in listOf(false, true)) { val q = Make.facts(Random(4), corner, same, wide); val t = q.task as Task.Facts; val names = t.ps.keys.toList(); var f = Figure(); for ((n, p) in t.ps) f = f.free(n, p); for (s in t.sides) f = f.join(s)
            val legs = t.arcs.flatMap { a -> a.marks.map { a.opening to Side(a.pin, it) } }; val given = legs.groupBy { it.first }.values.flatMap { g -> g.drop(1).map { SameLength(g[0].second, it.second) } }; val rs = Reasoner(given, f); assertEquals(4, names.size)
            for (x in t.among) { val fact: Fact = if (corner) SameAngle(Corner(t.like), Corner(x)) else SameLength(Side(t.like), Side(x)); assertEquals("${t.like} and $x, same $same", x in Make.promised(t), rs.follows(fact)) } } }
    // ---------------------------------------------------------------- the ways in

    @Test fun aWrongPinholeAlwaysShows() = repeat(120) { i -> val h = pinholes(Random(i), i % 2 == 0); assertEquals(6, h.at.size); assertEquals(4, h.arcs.size); assertEquals(4, h.arcs.map { it.pin }.toSet().size)
        for (c in h.arcs) { for ((n, p) in h.at) if (n == c.pin) near(0.0, drift(c, p), 1e-9) else assertTrue("$n nearly fits", drift(c, p) >= 9); val o = c.o.c + P.polar(c.o.r + 26, c.from + c.by / 2); assertTrue(o.x in 40.0..288.0) }
        val same = h.arcs.indices.flatMap { a -> (0 until a).map { b -> a to b } }.count { (a, b) -> h.arcs[a].o.r == h.arcs[b].o.r }; assertEquals(if (i % 2 == 0) 1 else 0, same) }
    /** Right in two windows, wrong in the third, whichever way they are turned; and everything that matters lies on the paper. */
    @Test fun oneWindowIsDark() = repeat(400) { i -> val d = dark(r, i % 2 == 0); val by = r.nextDouble() * 360; val ws = d.windows.map { w -> middled(w.map { org.navgurukul.geometry.core.geo.spin(it, MIDDLE, by) }, d.steps) }; val what = judge(d.goal, ws[2], d.steps).what!!
        assertTrue("a line is judged: $what", what.startsWith("s")); assertEquals(listOf(true, true, false), ws.map { Shown(d.goal, Made(it, d.steps), what).ok }); assertTrue((Made(ws[2], d.steps).off(d.goal)[what] ?: 0.0) > 0.05)
        val m = Made(ws[2], d.steps); for (p in ws[2].ps + used(d.steps).map { m.at.getValue(it) }) assertTrue("$p is off the paper", p.x in 18.0..310.0 && p.y in 18.0..310.0)
        val names = Desk(ws[2], listOf("P", "Q"), d.steps, only = used(d.steps)).called; for (s in d.steps.indices) assertFalse(told(d.steps, s) { names[it] ?: it }.contains(Regex("\\d\\."))) }
    /** The letters to be seen on a full paper follow one another, and no two marks share one. */
    @Test fun lettersFollowOneAnother() = repeat(200) { val c = Make.window(Goal.CORNER, r); val s = min(c["X"] far c["O"], c["Y"] far c["O"]); val d = Desk(c, lettersFor(Goal.CORNER), Recipe.corner(c, s * 0.8)); val used = used(d.steps); assertEquals(3, used.size); assertEquals(listOf("P", "Q", "R"), used.map { d.called[it] }); assertEquals(d.called.size, d.called.values.toSet().size)
        assertTrue(used.none(d::old)); assertTrue("the last stroke's crossings stand out", d.marks.any { '.' in it && it !in used && !d.old(it) }); assertTrue(d.marks.any(d::old)) }
    @Test fun walkingInKeepsTheMiddle() { for (n in 1..3) repeat(60) { val d = walkIn(r, n); val left = d - 6 * n; assertTrue(left > 0); assertEquals(2, meetings(3, 3, left.toInt())); if (n > 1) assertEquals(0, meetings(3, 3, (left + 6).toInt())); near(d / 2, 3 * n + left / 2) } }
    /** The pins may pass each other. Then it still works, but only until they are too far apart again. */
    @Test fun whatIsSaidOfTheWalkIsTrue() { val kinds = HashSet<String>(); for (need in 1..3) repeat(80) { val d = walkIn(r, need); for (n in 1..4) { val c = meet(Circle(P(3 * n, 0), 3.0), Circle(P(d - 3 * n, 0.0), 3.0)); assertEquals("$d, $n in", c.size == 2, reaches(d, n)); val s = walked(d, n, need)
            assertEquals(s, c.size < 2, "too short" in s); assertEquals(s, 3.0 * n > d - 3 * n, "passed" in s); assertTrue(s.replace("'", "").length <= 76); kinds += s.filter { it.isLetter() }; if (c.size == 2) near(d / 2, c[0].x, 1e-9); assertTrue("a way back from $n", reaches(d, need)) } }; assertTrue("$kinds", kinds.size >= 4) }
    @Test fun onePondRopeStaysDry() { for (p in PONDS) { val dry = p.ropes.filter { x -> val c = meet(Circle(P.O, x.toDouble()), Circle(P(p.d, 0), x.toDouble())); c.size == 2 && abs(c[0].y) > p.out }; assertEquals(listOf(p.right), dry); assertTrue("the gap itself is not on offer", p.d !in p.ropes); val q = PondProblem(p); assertEquals("${p.right} m", q.answer); assertEquals(0, meetings(q.bugAnswers.getValue(Bug.MEET).removeSuffix(" m").toInt(), q.bugAnswers.getValue(Bug.MEET).removeSuffix(" m").toInt(), p.d)); for (x in p.ropes + null) assertTrue(p.why(x).length < 74) } }
    /** Whether these facts alone, about marks placed so, make the two corners at O equal. */
    private fun pays(facts: List<String>, at: Map<String, P>): Boolean { var f = Figure(); for ((n, p) in at) f = f.free(n, p); for (s in listOf("OP", "OQ", "PR", "QR", "OR")) f = f.join(s); val given = facts.filter { it != "OR = OR" }.mapNotNull { Fact.read(it) }; return "OR = OR" in facts && Reasoner(given, f).follows(SameAngle(Corner("POR"), Corner("QOR"))) }
    /** Of all threes, only the three the arcs promise pay for equal corners. */
    @Test fun onlyPromisesPay() { val p = P.polar(140.0, 34.0); val q = P.polar(140.0, -34.0); val at = mapOf("O" to P.O, "P" to p, "Q" to q, "R" to meet(Circle(p, 151.0), Circle(q, 151.0)).maxBy { it.x }); val all = PROMISED + LOOKS
        for (a in all.indices) for (b in 0 until a) for (c in 0 until b) { val three = listOf(all[a], all[b], all[c]); if (three.none { it in LOOKS }) assertTrue(pays(three, at)) }; for (k in PROMISED) assertFalse("without $k", pays(PROMISED - k, at)) }
    /** Another true way to a square-on line: it holds, and nobody says of it what is only so of the usual way. */
    @Test fun otherTrueWaysAreTrue() = repeat(200) { val w = wall(false); val s = Plan(w).apply { val i = swing("A", taken("A", "P")); val j = swing("B", taken("B", "P")); val far = pair(i, j).firstOrNull { id -> !Made(window, steps).at.getValue(id).near(window["P"], 1.0) }!!; lath("P", far) }.steps; val v = judge(Goal.SQUARE, w, s, r); assertTrue("held in ${v.tried}: ${v.here}", v.always); assertFalse(fairly(Goal.SQUARE, Made(w, s), v.what))
        val u = Recipe.square(w, 100.0); assertTrue(fairly(Goal.SQUARE, Made(w, u), judge(Goal.SQUARE, w, u, r).what)); val g = gap(); val h = Recipe.half(g, taken("A", "B")); assertTrue(fairly(Goal.HALF, Made(g, h), judge(Goal.HALF, g, h, r).what)) }

    // ---------------------------------------------------------------- what is said

    @Test fun whatIsSaidIsTrueAndShort() { val long = LinkedHashSet<String>(); fun bare(s: String) = s.replace("'", "")
        repeat(4000) { i -> val q = Make.of(r, Make.ALL[i % 8], World(), r.nextDouble()); val t = q.task
            for (g in q.bugAnswers.values + q.answer) { val (a, b) = after(q, g); if (bare(a).length > 72) long += "SAID long: $a"; if (bare(b).length > 46) long += "SAID long below: $b" }; for (d in 1..4) if (bare(q.ask(d)).length > 72) long += "SAID long: ${q.ask(d)}"; for (x in q.hints + q.setting) if (bare(x).length > 46) long += "SAID long below: $x"
            val said = after(q, q.answer).first; if (t is Task.Meet) { if ("shorter" in said) assertTrue(t.r1 + t.r2 < t.d); if ("inside" in said) assertTrue(abs(t.r1 - t.r2) > t.d); if ("within" in said) assertEquals(t.d, abs(t.r1 - t.r2)); assertEquals("${meetings(t.r1, t.r2, t.d)}", q.answer); if ("just" in said) assertEquals(t.d, t.r1 + t.r2); if ("once on each side" in said) assertEquals(2, meetings(t.r1, t.r2, t.d)) }
            if (t is Task.Cut && "smaller" in said) assertEquals("nearer A" in said, t.r1 < t.r2); if (t is Task.Holds && t.bug == Bug.HALVERS) { val m = Made(t.window, t.steps); val c = m.at.getValue((t.steps.last() as Lath).let { if (it.a == "O") it.b else it.a }); near(c far t.window["O"], c far t.window["X"], 1e-6); near(c far t.window["O"], c far t.window["Y"], 1e-6) }
            if (t is Task.Holds && t.bug == Bug.ENDS) assertTrue(abs((t.window["O"] far t.window["X"]) - (t.window["O"] far t.window["Y"])) > 5) }; long.sorted().distinctBy { it.replace(Regex("[A-Z0-9]"), "#") }.take(40).let { assertTrue(it.joinToString("\n"), it.isEmpty()) } }
    @Test fun findBoards() { if (!java.io.File("build/find-boards").exists()) return; for (level in 1..5) { val t = System.nanoTime(); val good = ArrayList<Int>(); var s = 0; while (good.size < (if (level == 4) 24 else 40) && (System.nanoTime() - t) / 1e9 < 45) { s++; if (Boards.make(level, s) != null) good += s }; println("SEEDS $level to intArrayOf(${good.joinToString(", ")}) // $s tried, ${(System.nanoTime() - t) / 1e9} s") } }
    /** What a wrong rule does must be seen: no window that stays empty, and a miss wide enough to notice. What a true one does is right in all three. */
    @Test fun windowsShowWhatIsWrong() { for (goal in listOf(Goal.SIDES, Goal.HALF, Goal.CORNER, Goal.SQUARE)) for (bug in Bug.ALL + null) repeat(120) { i -> val w = Make.window(goal, r); val s = Make.steps(goal, w, bug, r) ?: return@repeat; if (Made(w, s).broke != null) return@repeat; val v = judge(goal, w, s); val ws = telling(goal, w, s, v.what, Random(i), v.always); assertEquals(3, ws.size)
        for (x in ws) { val shown = Shown(goal, Made(x, s), v.what); assertFalse("$goal $bug: an empty window", shown.short); if (v.always) assertTrue(shown.ok) else assertTrue("$goal $bug: ${shown.off}", shown.off > 0.04) } } }
    /** An opening that cuts AB on both sides of P: neither cut falls on top of A or B. */
    @Test fun fairMarksLieClearOfTheEnds() = repeat(500) { val w = Make.window(Goal.SQUARE, r); val s = Make.steps(Goal.SQUARE, w, null, r)!!; val m = Made(w, s); val cut = s.filterIsInstance<Swing>().map { it.pin }.filter { '.' in it }.map { m.at.getValue(it) }; assertEquals(2, cut.size); for (c in cut) for (n in listOf("A", "B")) assertTrue("$c on $n", (c far w[n]) > 14); assertTrue(abs((w["P"] far w["A"]) - (w["P"] far w["B"])) > 1) }
    /** "In every window" is only fair to ask, and a shown way only fair to show, if the arcs reach in every window. */
    @Test fun trueWaysReachInEveryWindow() { for (goal in listOf(Goal.SIDES, Goal.HALF, Goal.CORNER, Goal.SQUARE)) for (bug in listOf(null, Bug.GAP)) repeat(400) { i -> val w = Make.window(goal, r); val s = Make.steps(goal, w, bug, r) ?: return@repeat; val what = judge(goal, w, s).what
            for (x in wall(goal, w, Random(i)) + List(10) { another(goal, w, r) }) { val m = Made(x, s); assertTrue("$goal $bug: ${m.broke}", m.broke == null); assertTrue(Shown(goal, m, what).ok) } }
        assertTrue(judge(Goal.BEYOND, Make.window(Goal.BEYOND, r), Recipe.beyond(Make.window(Goal.BEYOND, r))).always) }
}
