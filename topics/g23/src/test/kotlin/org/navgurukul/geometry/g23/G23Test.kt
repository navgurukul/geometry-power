package org.navgurukul.geometry.g23

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.bench.Heard
import org.navgurukul.geometry.bench.TopicBench
import org.navgurukul.geometry.bench.dragOn
import org.navgurukul.geometry.bench.offers
import org.navgurukul.geometry.bench.roundOn
import org.navgurukul.geometry.bench.sees
import org.navgurukul.geometry.bench.tapOn
import org.navgurukul.geometry.bench.type
import org.navgurukul.geometry.core.geo.Kind
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.kit.Mode
import org.robolectric.annotation.Config
import kotlin.math.abs
import kotlin.random.Random

class G23Test : TopicBench(G23) {
    private val seen: Seen get() = rule.onNodeWithTag("scene").fetchSemanticsNode().config[Shown] as Seen
    private fun drag(a: P, b: P, steps: Int = 14, hold: Boolean = false) { val s = seen; dragOn("scene", steps, hold) { s.at(a) to s.at(b) } }
    private fun touch(p: S) { val s = seen; dragOn("scene", 1) { s.at(p.p) to s.at(p.p) + Offset(1f, 0f) } }
    /** Pulls something round the place [o], from the place [from], by [by] degrees. */
    private fun pull(o: P, from: P, by: Double) { val s = seen; val c = s.at(o); val f = s.at(from); roundOn("scene", by, (from - o).dir, (f - c).getDistance()) { c } }
    private fun go(name: String, ms: Long = 900) = tapOn(name, ms = ms)
    private fun beat(b: String) = assertEquals("On screen: ${onScreen()}", b, seen.beat)
    private var pics: String? = null; private var n = 0; private var tight = false
    private fun pic(s: String) { val name = pics ?: return; val it = "$name-${(++n).toString().padStart(2, '0')}-$s"; if (tight) { if (n % 5 == 1) shoot(it); fits(it) } else shoot(it) }
    private fun film(name: String, h: () -> Unit) { pics = name; n = 0; h(); pics = null }

    // ---------------------------------------------------------------- answering any question
    private fun pairs(text: String) = Regex("""\((.+?), (.+?)\)""").findAll(text).map { it.groupValues[1] to it.groupValues[2] }.toList()
    private fun dotsOf(text: String) = pairs(text).map { (x, y) -> S(wholeOf(x)!!, wholeOf(y)!!) }
    private fun fill(text: String, boxes: List<String>) = pairs(text).flatMap { it.toList() }.forEachIndexed { i, v -> tapOn("${boxes[i]}:", ms = 100); type(v) }
    /** Gives an answer to the question on screen, true or mistaken, and goes on. */
    private fun answer(h: Heard, wish: Boolean = true) { val q = seen.what as Quest; val right = wish || q is NameQ && q.best == Kind.SQUARE /* it has no wrong name among the four */; beat("ASK"); pic("ask-${q.family}"); val was = h.answers.size; val wrong = q.bugAnswers.values.lastOrNull(); val give = if (right) q.answer else wrong; val two = listOf("Across", "Up")
        when (q) { is StepQ, is MiddleQ -> { fill(give ?: "(9, 9)", two); go("Check", 300) }; is FarQ, is SteepQ -> { type(give ?: "9"); go("Check", 300) }; is SameWayQ -> go(if (right) q.answer else "${q.choices.first { "$it" != q.answer }}", 300)
            is SquareOnQ -> { if (q.dots) touch(q.at + dotsOf(give!!)[0]) else fill(give!!, two); go("Check", 300) }; is LastQ -> { if (q.dots) dotsOf(give!!).forEach(::touch) else fill(give!!, listOf("First across", "First up", "Second across", "Second up")); go("Check", 300) }
            is NameQ -> { val x = if (right) q.best else NameQ.CHOICES.first { it !in q.has }; go(x.say.replaceFirstChar { it.uppercase() }, 300) }; is RowQ -> go(if (q.yes == right) "In one row" else "Not in one row", 300); else -> throw AssertionError("$q") }
        tick(2200); assertEquals("one answer to $q", was + 1, h.answers.size); val a = h.answers.last(); assertEquals("$q: ${a.given}", right, a.correct); assertEquals(q.family, a.family); if (right) assertEquals(q.answer.takeIf { q !is SquareOnQ && q !is LastQ } ?: a.given, a.given) else if (wrong != null && q !is NameQ) assertEquals("$q", wrong, a.given); if (q.dots) assertNotNull("$q: look", a.look)
        beat("TOLD"); pic("told-${q.family}") }

    // ---------------------------------------------------------------- the ways in
    private fun elbow(h: Heard) { if (h.depth <= 1) { beat("POUR"); pic("pour"); val s = seen.what as Start; val sq = s.square; drag(s.at.p, (s.at + S(s.step.x, 0)).p); assertTrue(onScreen(), sees("You stopped at")); pic("half"); drag((s.at + S(s.step.x, 0)).p, s.end.p); beat("POURED"); pic("poured"); go("Carry it"); beat("CARRY"); assertFalse(offers("Pour here")); drag(s.at.p, (s.at + S(0, 3)).p); pic("carry"); go("Pour here"); beat("MEET"); pic("meet"); go("Never", 1800); beat("NEVER"); pic("never"); go("Next side"); beat("MARK"); val bad = s.end + s.step.swapped; touch(if (pics == null) sq[2] else bad); pic("mark"); go("That dot"); assertEquals(pics == null, h.answers[0].correct); if (pics != null) assertEquals(h.answers[0].bugAnswers[Bug.SWAP], h.answers[0].given)
            beat("TURN"); pic("turn"); pull(sq[1].p, (s.end + s.step).p, if (pics == null) 90.0 else -80.0); if (pics != null) { assertTrue(onScreen(), sees("right")); pic("turnright"); pull(sq[1].p, (s.end + s.step.right).p, 172.0) }; beat("TURNED"); pic("turned"); go("Next corner"); beat("TURN"); pic("turn2"); go("Quarter turn", 1800); pic("turn3"); go("Quarter turn", 1800); beat("SUN"); pic("sun"); if (pics == null) go("Let the sun rise", 2500) else { val s0 = seen; dragOn("scene") { Offset(width - 100f, height - 40f) to Offset(width - 100f, height * 0.3f) }; assertEquals("SUN", s0.beat) }; tick(3200); beat("DAY"); pic("day"); go("One question"); answer(h) }
        else if (h.depth == 2) { beat("ASK"); pic("numbers"); val s = seen.what as Start; val u = s.step; go("${if (pics == null) u.left else u.minused}", 1500); assertEquals(pics == null, h.answers[0].correct); beat("LAID"); pic("laid"); go("Turn the elbow"); beat("TURN"); if (pics == null) go("Quarter turn", 1800) else { pic("turn"); pull(P(-1, -2), P(-1, -2) + u.p, 85.0) }; beat("TURNED"); pic("turned"); go("How steep is it?"); beat("LAY"); assertFalse(offers("How long is it?")); go("Once more"); pic("lay"); go("Once more"); pic("lay2"); go("How long is it?"); beat("SWING"); pic("swing"); if (pics == null) go("Swing it down", 2200) else pull(s.at.p, s.end.p, 1.0 - u.p.dir); beat("SWUNG"); pic("swung"); go("Stand tiles on the rods", 2000); pic("tiles"); go("Where is its middle?"); beat("FOLD"); pic("fold"); if (pics == null) repeat(3) { go("Bead right") } else drag(s.at.p + u.p * 0.2, s.at.p + u.p * 0.5); beat("HALF"); pic("half"); go("One question"); answer(h) }
        else { answer(h); go("Go on"); beat("ROD"); pic("rod"); go(if (offers("4")) "4" else "3"); pic("rodtold"); go("Turn it"); pic("rodturn"); go("Quarter turn", 1800); beat("TURNED"); pic("rodturned"); go("The test"); beat("ZERO"); pic("zero"); val u = seen.what as S; touch(S(1, 3)); pic("zerono"); touch(u.left); pic("zeroyes"); touch(u.right); touch(u.left * 2); tick(1500); beat("FOUND"); pic("found"); go("One question"); answer(h) }; go("Done") }
    private fun called(h: Heard) { val deep = h.depth >= 2; if (!deep) { beat("WALK"); pic("walk"); touch((seen.more as S).swapped); assertTrue(onScreen(), sees("Across comes first")); pic("walkwrong"); touch(seen.more as S); pic("walked"); go("Next"); beat("BACK"); touch(seen.more as S); pic("back"); go("Next") }; beat("CALL"); pic("call"); @Suppress("UNCHECKED_CAST") val sq = seen.what as List<S>; repeat(3) { go("Next corner") }; pic("call4"); go("Draw it"); beat("DRAW"); pic("draw")
        if (pics != null) { val s = seen; for (i in 0..3) dragOn("sketch") { s.at(sq[i].p * 0.9) to s.at(sq[(i + 1) % 4].p * 0.95) }; pic("drawn"); go("That is it") } else { go("Show me four pictures"); beat("PICK"); go("A level square") }; beat("SUN"); pic("sun"); go("Let the sun rise", 2200); tick(3600); beat("SEEN"); pic("seen")
        if (deep) { go("Why a square?"); beat("STEPS"); pic("steps"); touch(sq[0] + S(0, 0)); for (i in 1..4) if (seen.beat == "STEPS" && offers("Side $i")) go("Side $i"); beat("TURNS"); pic("turns") }; go("Now I call"); beat("MINE"); pic("mine"); for (x in listOf(S(0, 0), S(3, 1), S(2, 4), S(1, 3))) touch(x + S(-1, -1)); pic("minefour"); go("Let the sun rise", 2600); beat("RISEN"); pic("notsquare"); assertFalse(offers("One question")); go("Call again"); beat("MINE"); assertTrue("no help after a miss: ${onScreen()}", sees("Turned a quarter")); pic("minehelp"); touch(S(1, 3)); touch(S(-2, 2)); val m = seen.more as List<*>; assertNotNull("moved to $m", squareOf(m.filterIsInstance<S>().toSet())); go("Let the sun rise", 2600); tick(1800); pic("square"); go("One question"); answer(h); go("Done") }
    private fun string(h: Heard) { beat("BET"); pic("bet"); go("4"); beat("SWING"); pic("swing"); val s = seen; val a = s.what as Double; if (pics == null) repeat(12) { go("Swing to the next dot", 700) } else { pull(P.O, P.polar(5.0, a), 120.0); pic("some"); go("That is all"); pic("more"); pull(P.O, P.polar(5.0, a + 120), 245.0) }; beat("ALL"); pic("all"); go("Why so many?"); beat("WHY"); pic("why"); touch(S(4, 3)); pic("why43"); touch(S(-3, 4)); go("A close one"); beat("CLOSE"); pic("close"); go("It touches"); beat("MISS"); pic("miss"); go("One question"); answer(h); go("Done") }
    private fun nearly(h: Heard) { for (i in 0..2) { beat("LOOK"); val b = seen.what as Bet; pic("look$i"); go("I bet it is"); beat("STEPS"); pic("steps$i"); val say = if (pics != null && i == 0) !b.yes else b.yes; go(if (b.row) (if (say) "In one row" else "Not in one row") else if (say) "Square" else "Not square"); assertEquals(say == b.yes, h.answers.last().correct); beat("TRY"); assertFalse("the answer shows before the test: ${onScreen()}", sees("Yes:") || sees("Look again")); pic("try$i"); if (pics == null) go(if (b.row) "Pull the thread" else "Quarter turn", 2600) else { if (b.row) { drag(P.O, b.dots[2].p * 0.5); beat("TRY"); drag(P.O, b.dots[2].p) } else pull(P.O, b.u.p, 80.0); tick(1600) }; beat("TRUTH"); pic("truth$i"); go(if (i < 2) "Next bet" else if (h.depth >= 3) "My turn to fool" else "One question") }
        if (h.depth >= 3) { beat("SMALL"); pic("small"); val u = seen.what as S; touch((-5..5).flatMap { x -> (-5..5).map { S(x, it) } }.filter { !it.still && fools(u, it) }.maxBy { it.y }); beat("ONE"); pic("one"); go("One question") }; answer(h); go("Done") }
    /** The lines of the page that must stand whole on the screen, with nothing to push up. */
    private fun whole(vararg lines: String) { if (tight) fits("the page at ${seen.beat}", *lines) }
    private fun page(h: Heard) { if (h.depth <= 2) { beat("READ"); pic("read"); val r = seen.what as NameQ; val sum = tied(test(r.u, r.v)); whole("A to B", "B to C", sum, "Sides", "So it is"); go("A to B"); pic("readab"); go(sum); pic("readtest"); go("Sides"); pic("readlong"); go("I have read it"); beat("WHICH"); pic("which"); go(sum); assertTrue(onScreen(), sees("A square has them too")); pic("whichno"); go("Sides"); beat("FOUND"); pic("found"); go("Turn the page"); beat("STEP"); pic("rain"); whole("B to C"); val q = seen.what as NameQ
            if (pics != null) { fill("(9, 9)", listOf("Across", "Up")); go("Write"); beat("STEP"); assertFalse(h.answers.last().correct); pic("rainno") }; fill("${q.v}", listOf("Across", "Up")); go("Write"); beat("SUM"); pic("sum"); whole("B to C", tied(test(q.u, q.v))); type(n(q.u dot q.v)); go("Write"); beat("ROOT"); pic("root"); whole("B to C", "Sides"); type("${q.v.sq}"); go("Write"); beat("NAME"); pic("name"); whole("Sides", "So it is"); val was = h.answers.size; go("Parallelogram"); beat("NAME"); assertEquals("a true name that says less is no mistake", was, h.answers.size); assertTrue(onScreen(), sees("True, it is")); pic("nameloose")
            if (pics != null) { go("Square"); beat("NAME"); pic("nameno"); assertFalse(h.answers.last().correct); assertEquals(Kind.SQUARE.say, h.answers.last().bugAnswers[Bug.EQUAL]) }; go("Rhombus"); beat("FULL"); pic("full"); assertEquals("only the first name counts", was + 1, h.answers.size); assertEquals("name-it", h.answers.last().family); assertEquals(pics == null, h.answers.last().correct) }
        else { beat("WRONG"); pic("wrong"); val w = seen.more as Work; whole("A to B", "B to C", "Sides", "So it is"); val ab = w.u != w.q.u; go("So it is"); assertTrue(onScreen(), sees("Look higher up")); pic("wrongno"); go(if (ab) "B to C" else "A to B"); assertTrue(onScreen(), sees("That line is")); pic("rightline"); go(if (ab) "A to B" else "B to C"); beat("FIX"); pic("fix"); fill("${if (ab) w.q.u else w.q.v}", listOf("Across", "Up")); go("Write"); assertTrue(h.answers.last().correct); beat("FIXED"); pic("fixed") }; go("Only addresses"); answer(h); go("Done") }
    private fun twist(h: Heard) { val deep = h.depth >= 4; if (deep) { beat("LETTERS"); pic("letters"); if (pics != null) { tapOn("Across:"); type("b"); tapOn("Up:"); type("a"); go("Check"); pic("lettersno"); tapOn("Up:"); tapOn("⌫"); type("−a"); go("Check"); assertTrue("a right turn is square-on too: ${onScreen()}", sees("square-on too")); pic("lettersright"); tapOn("Across:"); tapOn("⌫"); tapOn("Up:"); repeat(2) { tapOn("⌫") } }; tapOn("Across:"); type("−b"); tapOn("Up:"); type("a"); go("Check") }
        else { beat("BREAK"); pic("break"); assertFalse(offers("Find the reason")); for (x in listOf(S(3, 1), S(-2, 3), S(4, -1), S(4, 2))) touch(x); pic("tried"); go("Find the reason") }
        beat("SAME"); pic("same"); go("Bottom corner"); pic("sameno"); go("Top corner"); beat("TOGETHER"); pic("together"); go("Put them together", 2200); pic("ninety"); go("Back to the row"); beat("REST"); pic("rest"); if (pics != null) { type("45"); go("Check"); pic("restno") }; type("90"); go("Check", 1500); beat("ALL"); pic("all"); go("Only these two"); go("Any rods will do")
        if (deep) { beat("STAND"); pic("stand"); for (x in listOf(S(1, 0), S(1, 1), S(2, 0), S(2, 2), S(3, 0), S(3, 1)).take(if (pics == null) 6 else 4)) touch(x); pic("stood"); if (pics == null) go("Why not the rest?") else { go("I think that is all"); beat("NEVER"); pic("never"); go("3"); go("Check"); pic("neverno"); for (k in listOf("3", "6", "7")) go(k); go("Check") }; beat("REASON"); pic("reason"); go("One question") }; answer(h); go("Done") }

    override val walks: Map<String, (Heard) -> Unit> = mapOf("stiff-elbow" to { h -> elbow(h) }, "called-out" to { h -> called(h) }, "five-string" to { h -> string(h) }, "nearly" to { h -> nearly(h) }, "smudged-page" to { h -> page(h) }, "any-elbow" to { h -> twist(h) })
    private fun way(id: String, depth: Int, seed: Int = 1) { film("$id$depth") { val h = open(Mode.TEACH, id, depth = depth, seed = seed); walks.getValue(id)(h); assertTrue(onScreen(), h.done); assertNotNull(h.keep) } }
    @Test fun p_elbow1() = way("stiff-elbow", 1)
    @Test fun p_elbow2() = way("stiff-elbow", 2)
    @Test fun p_elbow3() = way("stiff-elbow", 3)
    @Test fun p_called() { way("called-out", 1); way("called-out", 2, 4) }
    @Test fun p_string() = way("five-string", 2)
    @Test fun p_nearly() { way("nearly", 2); way("nearly", 3, 5) }
    @Test fun p_page() { way("smudged-page", 2); way("smudged-page", 3, 3) }
    @Test fun p_twist() { way("any-elbow", 3); way("any-elbow", 4, 2) }

    // ---------------------------------------------------------------- repairs
    private fun mend(h: Heard, bug: String) { when (bug) {
        Bug.SAME -> { pic("carry"); drag((seen.what as S).p, (seen.more as S).p); tick(900); pic("laid"); go("Then what is square-on?"); round() }
        Bug.MINUS -> { pic("seat"); pull(P(-1, 0), P.polar(2.0, 60.0) + P(-1, 0), (seen.more as Double) - 62.0); pic("sat"); go("Then what is square-on?"); round() }
        Bug.SWAP -> { pic("walk"); repeat(3) { go("Swap and pour") }; pic("lost"); go("Then what is square-on?"); round() }
        Bug.LOST -> { pic("row"); repeat(3) { go("Walk right") }; pic("past"); drag(P(1, 0), P(3, 0)); pic("counted"); go("Now a new one") }
        Bug.RUN -> { pic("tilt"); drag(P(2, -1), P(2, 3)); pic("steep"); go("across ÷ up"); pic("told"); go("Now a new one") }
        Bug.GAP -> { pic("lamp"); drag(P.O, P(1, 2)); pic("middle"); go("Now a new one") }
        Bug.COUNT -> { pic("line"); pull(P(-2, -1), P(2, 2), -36.0); tick(1600); pic("down"); go("Now a new one") }
        Bug.EQUAL -> { pic("seat"); go("Lay it on the side", 1500); beat("SEAT1"); pic("leans"); repeat(8) { if (seen.beat == "SEAT1") go("Next dot") }; beat("SEAT2"); pic("fits"); go("Now a new one") } }
        answer(h, pics == null); go("Done"); assertTrue(h.done); assertNotNull(h.keep) }
    private fun round() { beat("TURN"); val a = seen.what as S; val u = seen.more as S; pic("round"); if (pics == null) go("Quarter turn", 1800) else pull(a.p, (a + u).p, 88.0); beat("TURNED"); pic("rounded"); go("Now a new one") }
    @Test fun q_repairs() { for (b in Bug.ALL) film("mend-$b") { mend(open(Mode.REPAIR, b, suspect = b), b) } }
    @Test fun q_repairsStill() { for ((i, b) in Bug.ALL.withIndex()) mend(open(Mode.REPAIR, b, suspect = b, still = i % 2 == 0, depth = 3, seed = 10 + i), b) }

    // ---------------------------------------------------------------- the game
    private fun lay(plan: List<Set<Int>>) { val d = seen.what as Deal; for ((door, set) in plan.withIndex()) for (i in set) { go("Stencil ${d.street.stencils[i].text}", 120); go("${NEIGHBOURS[door]}:", 120) } }
    @Test fun r_gameWon() { film("game-won") { val h = open(Mode.PLAY, level = 0.5); for (k in 1..3) { beat("NIGHT"); val s = seen.more as Street; if (k == 1) pic("night"); assertFalse(offers("Let the sun rise")); lay(s.ways()[0]); pic("full$k-level${s.level}"); go("Let the sun rise", 2200); beat("DAY"); pic("day$k"); assertEquals(k, h.answers.size); assertTrue(h.answers.last().correct); assertEquals(s.level.coerceAtMost(5) == 5, h.answers.last().family == "middle"); go(if (k < 3) "Next street" else "Set a street") }
        beat("SET"); pic("set"); assertFalse(offers("Done")); val st = (seen.what as Deal).street; assertTrue(st.ways().isEmpty()); mendStreet(st); pic("set2"); assertTrue((seen.what as Deal).street.ways().isNotEmpty()); go("Done"); assertTrue(h.done); assertNotNull(h.keep) } }
    /** Finds the stencil and the push that make a broken street winnable, and does it with the arrows. */
    private fun mendStreet(st: Street) { val pushes = listOf(S(-1, 0), S(1, 0), S(0, -1), S(0, 1), S(-1, -1), S(-1, 1), S(1, -1), S(1, 1)); val (i, d) = st.stencils.indices.flatMap { i -> pushes.map { i to it } }.first { (i, d) -> val s = st.stencils[i].step + d; !s.still && abs(s.x) <= 6 && abs(s.y) <= 6 && st.copy(stencils = st.stencils.mapIndexed { k, x -> if (k == i) Stencil.of(s) else x }).ways().isNotEmpty() }
        go("Stencil ${st.stencils[i].text}"); if (d.x != 0) go(if (d.x > 0) "Step right" else "Step left"); if (d.y != 0) go(if (d.y > 0) "Step up" else "Step down") }
    @Test fun r_gameLost() { film("game-lost") { val h = open(Mode.PLAY, level = 0.3, seed = 3); val s = seen.more as Street; val bad = (0 until 200).asSequence().map { s.stencils.indices.shuffled(Random(it)).chunked(2).map { x -> x.toSet() } }.first { !s.works(it) }; lay(bad); for (k in 1..3) { go("Let the sun rise", 2200); pic("bad$k"); assertEquals("only the first sunrise counts", 1, h.answers.size); assertFalse(h.answers[0].correct); if (k < 3) { assertFalse(offers("Show me")); go("Change it"); pic("again$k") } }
        go("Show me"); pic("shown"); assertTrue(onScreen(), sees("too high")); go("Next street"); for (k in 2..3) { val t = seen.more as Street; lay(t.ways()[0]); go("Let the sun rise", 2200); go(if (k < 3) "Next street" else "Done") }; assertTrue(h.done); assertEquals(3, h.answers.size) } }
    /** A door gives a stencil back when it is tapped, and every level can be laid out on a small phone. */
    @Test @Config(qualifiers = SHORT) fun r_gameSmall() { film("game-small") { tight = true; for (l in 1..5) { open(Mode.PLAY, level = (l - 1) / 5.0 + 0.05, seed = l); val s = seen.more as Street; assertEquals(l, s.level); lay(s.ways()[0]); shoot("game-small-$l"); fits("street $l"); val x = s.stencils[s.ways()[0][0].first()]; go("Take back ${x.text}"); assertFalse(offers("Let the sun rise")); go("${NEIGHBOURS[0]}:"); go("Let the sun rise", 2200); assertTrue(onScreen(), offers("Next street")); shoot("game-small-$l-day"); fits("street $l by day") }; tight = false } }

    // ---------------------------------------------------------------- questions
    @Test fun s_asks() { val r = Random(6); val kinds = listOf<() -> Quest>({ Make.step(r, false, true) }, { Make.step(r, true, false) }, { Make.far(r, true, true, Ground.TREES) }, { Make.far(r, false, true, Ground.SITE) }, { Make.far(r, true, false) }, { Make.middle(r, true, false, true) }, { Make.middle(r, false, true, true, Ground.SITE) }, { Make.steep(r, true) }, { Make.steep(r, false) }, { Make.sameWay(r) }, { Make.squareOn(r, false, true) }, { Make.squareOn(r, true, false) }, { Make.last(r, false, true) }, { Make.last(r, true, true, Ground.TREES) }, { Make.last(r, false, false) },
        { Make.name(r, Kind.RHOMBUS, false, true, false) }, { Make.name(r, Kind.PARALLELOGRAM, true, true, false, Ground.TREES) }, { Make.name(r, Kind.SQUARE, false, false, false) }, { Make.row(r, true, true) }, { Make.row(r, false, true) }, { Make.row(r, false, false) })
        for ((i, k) in kinds.withIndex()) for (right in listOf(true, false)) { val q = k(); film("q${(i + 1).toString().padStart(2, '0')}${if (right) "" else "x"}") { val h = open(Mode.ASK, problem = q, seed = i, still = i % 3 == 2); if (!right && offers("Hint")) { go("Hint"); go("More") }; answer(h, right); assertEquals(if (right || !sees("Done")) 0 else h.answers[0].hints, h.answers[0].hints); go("Done"); assertTrue(h.done); assertEquals(1, h.answers.size) } } }
    /** A true name that says less is not marked wrong: the question asks for the one that says more. */
    @Test fun s_looseNames() { val q = NameQ(S(-2, -3), S(3, 1), S(-1, 3), true); val h = open(Mode.ASK, problem = q); go("Rectangle"); assertEquals(0, h.answers.size); assertTrue(onScreen(), sees("says")); assertFalse(offers("Rectangle")); go("Square", 2500); assertTrue(h.answers.single().correct); assertEquals(1, h.answers[0].hints) }
    /** √20 may be written as 2√5 or 4.47; what cannot be read is no answer. */
    @Test fun s_typedInAnyForm() { val q = FarQ(S(-2, -1), S(2, 1), true); for (x in listOf("√20", "2√5", "4.47")) { val h = open(Mode.ASK, problem = q); type("√"); go("Check"); assertEquals(0, h.answers.size); assertTrue(sees("could not read")); tapOn("⌫"); type(x); go("Check"); assertTrue(x, h.answers.single().correct); assertEquals(q.answer, h.answers[0].given) } }
    @Test @Config(qualifiers = SHORT) fun s_asksSmall() { val r = Random(8); tight = true; for (i in 0 until 14) { val q = Make.any(r, org.navgurukul.geometry.core.learn.World()); film("small-q$i") { val h = open(Mode.ASK, problem = q, seed = i); fits("${q.family} asked"); answer(h, i % 2 == 0); go("Done") } }; tight = false }

    // ---------------------------------------------------------------- proofs
    private fun phone(h: Heard, right: Boolean) { beat("PHONE0"); pic("phone"); val a = seen.what as S; val b = seen.more as S; val f = FarQ(a, b, true); val m = MiddleQ(a, b, false, true); type(if (right) f.answer else f.bugAnswers.getValue(Bug.COUNT)); go("Check"); beat("PHONE1"); pic("far"); go("Next"); pic("ask2"); fill(if (right) m.answer else m.bugAnswers.getValue(Bug.GAP), listOf("Across", "Down")); go("Check"); beat("PHONE3"); pic("mid"); go("Done"); assertTrue(h.done); assertEquals(listOf("far" to right, "middle" to right), h.answers.map { it.family to it.correct }) }
    private fun knight(h: Heard, right: Boolean) { beat("KNIGHT0"); pic("board"); val o = seen.what as S; if (!right) { touch(o + S(1, 1)); pic("nojump"); for (x in listOf("(2, 1)", "(1, 2)", "(−2, −1)", "(−1, −2)")) go(x); beat("KNIGHT1"); pic("leans"); assertFalse(h.answers[0].correct); go("Jump again") }; var at = o; for (s in listOf(S(2, 1), S(-1, 2), S(-2, -1), S(1, -2))) { at += s; touch(at) }; tick(1600); beat("KNIGHT2"); pic("square"); go(if (right) "No, never" else "Yes, it can"); pic("why"); go("Done"); assertTrue(h.done); assertEquals(listOf("square-on" to right, "name-it" to right), h.answers.map { it.family to it.correct }) }
    @Test fun t_proves() { for (right in listOf(true, false)) { film("prove2-$right") { phone(open(Mode.PROVE, depth = 2, seed = if (right) 1 else 2), right) }; film("prove3-$right") { knight(open(Mode.PROVE, depth = 3, still = right), right) } } }

    // ---------------------------------------------------------------- what a learner must never meet
    /** The number of steps is no wrong length when the answer is asked in metres: the learner is told, not marked. */
    @Test fun w_metres() { val h = open(Mode.ASK, problem = FarQ(S(-1, -2), S(2, 2), true, Ground.TREES)); type("5"); go("Check"); assertEquals(0, h.answers.size); assertTrue(onScreen(), sees("metres")); repeat(1) { tapOn("⌫") }; type("50"); go("Check"); assertTrue(h.answers.single().correct) }
    /** 070 is 70. */
    @Test fun w_numbersNotText() { val h = open(Mode.PROVE, depth = 2, seed = 1); val a = seen.what as S; val b = seen.more as S; type(FarQ(a, b, true).answer); go("Check"); go("Next"); val m = a + b; fill("(0${m.x / 2}, ${m.y / 2})", listOf("Across", "Down")); go("Check"); assertTrue("${h.answers.last()}", h.answers.last().correct) }
    /** However long an arrow is pressed, the piece stays where it can be seen and carried on. */
    @Test fun w_arrowsStayOnTheFloor() { open(Mode.ASK, problem = SquareOnQ(S(1, 1), S(2, 1), false, true)); repeat(14) { go("Mark right", 60) }; repeat(20) { go("Mark up", 60) }; val m = (seen.more as List<*>).single() as S; val s = seen; val size = rule.onNodeWithTag("scene").fetchSemanticsNode().size; val o = s.at(m.p); assertTrue("$m at $o of $size", o.x in 0f..size.width.toFloat() && o.y in 0f..size.height.toFloat())
        open(Mode.REPAIR, Bug.SAME, suspect = Bug.SAME); repeat(12) { go("Carry right", 60) }; val at = seen.what as S; val o2 = seen.at(at.p); assertTrue("$at", o2.x in 0f..rule.onNodeWithTag("scene").fetchSemanticsNode().size.width.toFloat()) }
    /** A turn to the right is square-on too, and a longer line is not "just as long": both are said, not just refused. */
    @Test fun w_markKinds() { for ((k, words) in listOf<Pair<(S) -> S, String>>({ s: S -> s.right } to "a turn to the right", { s: S -> S(-s.y, s.x) } to "Just where")) { val h = open(Mode.TEACH, "stiff-elbow", depth = 1, seed = 1); val s = seen.what as Start; val sq = s.square; drag(s.at.p, (s.at + S(s.step.x, 0)).p); drag((s.at + S(s.step.x, 0)).p, s.end.p); go("Carry it"); drag(s.at.p, (s.at + S(0, 3)).p); go("Pour here"); go("Never", 1800); go("Next side"); touch(s.end + k(s.step)); go("That dot"); assertTrue(h.answers.single().correct); go("Quarter turn", 1800); beat("TURNED"); assertTrue(onScreen(), sees(words)); assertEquals(4, sq.size) } }

    // ---------------------------------------------------------------- small phones and big letters
    @Test @Config(qualifiers = SHORT) fun u_small() { tight = true; for (a in topic.info.approaches) film("small-${a.id}") { val h = open(Mode.TEACH, a.id, depth = a.depth.first, seed = 2, still = true); walks.getValue(a.id)(h) }; tight = false }
    @Test @Config(qualifiers = SHORT) fun u_smallDeep() { tight = true; for (a in topic.info.approaches) if (a.depth.last != a.depth.first) film("smalldeep-${a.id}") { val h = open(Mode.TEACH, a.id, depth = a.depth.last, seed = 2, still = true); walks.getValue(a.id)(h) }; for (b in Bug.ALL) film("smallmend-$b") { mend(open(Mode.REPAIR, b, still = true), b) }; for (d in 2..3) film("smallprove$d") { val h = open(Mode.PROVE, depth = d, still = true); if (d == 2) phone(h, true) else knight(h, true) }; tight = false }
    @Test fun u_bigLetters() { tight = true; font = 1.3f; for (a in topic.info.approaches) film("big-${a.id}") { val h = open(Mode.TEACH, a.id, depth = a.depth.last, seed = 2, still = true); walks.getValue(a.id)(h) }; film("big-game") { open(Mode.PLAY, level = 0.5, seed = 2); lay((seen.more as Street).ways()[0]); pic("full") }; tight = false }
    /** The poster as the table shows it, small and square, all through its round. */
    @Test fun v_poster() { for ((i, ms) in listOf(300L, 1700L, 3200L, 5200L, 8200L, 9600L).withIndex()) { put(ms) { Box(Modifier.size(180.dp)) { G23.Poster(Modifier.fillMaxSize()) } }; shoot("table-$i") } }
    /** The way a square looks to the eye is a true square: the floor is never stretched. */
    @Test fun v_evenFloor() { open(Mode.TEACH, "stiff-elbow", depth = 1); val s = seen; fun p(x: Int, y: Int) = s.at(P(x, y)).let { P(it.x, it.y) }
        assertEquals(90.0, angle(p(3, 1), p(0, 0), p(-1, 3)), 0.01); assertEquals(p(0, 0) far p(1, 0), p(0, 0) far p(0, 1), 0.01) }
}
