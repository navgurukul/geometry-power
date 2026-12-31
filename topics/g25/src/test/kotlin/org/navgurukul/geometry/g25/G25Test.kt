package org.navgurukul.geometry.g25

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.bench.Heard
import org.navgurukul.geometry.bench.TopicBench
import org.navgurukul.geometry.bench.offers
import org.navgurukul.geometry.bench.sees
import org.navgurukul.geometry.bench.tapOn
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Mode
import org.robolectric.annotation.Config
import kotlin.math.PI
import kotlin.math.abs
import kotlin.random.Random

class G25Test : TopicBench(G25) {
    private fun nodes(says: String) = rule.onAllNodes(hasContentDescription(says, substring = true)).fetchSemanticsNodes()
    private fun told(): String = rule.onAllNodes(SemanticsMatcher("described") { it.config.getOrNull(SemanticsProperties.ContentDescription) != null }).fetchSemanticsNodes().joinToString(" | ") { it.config[SemanticsProperties.ContentDescription].joinToString() }
    /** The middle of the first thing described so, in pixels of the screen. */
    private fun at(says: String): Offset = nodes(says).let { assertTrue("no '$says'. On screen: ${onScreen()}", it.isNotEmpty()); (it.firstOrNull { n -> n.config[SemanticsProperties.ContentDescription].any { t -> t == says } } ?: it[0]).boundsInRoot.center }
    private fun room(tag: String) = rule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().first().boundsInRoot
    private fun need(text: String) = assertTrue("'$text' is missing. On screen: ${onScreen()}", said(text))
    private fun lacks(text: String) = assertFalse("'$text' should not be there. On screen: ${onScreen()}", said(text))
    /** A number and its unit are held together by a space that does not break. */
    private fun said(text: String) = sees(text) || sees(text.replace(Regex("([\\d½]) (m|cm|km)(?![\\p{L}\\d])"), "$1\u00A0$2"))
    private fun stroke(ps: List<Offset>, steps: Int = 8) { val root = rule.onRoot(); root.performTouchInput { down(ps[0]) }; tick(16); for ((x, y) in ps.zipWithNext()) for (i in 1..steps) { root.performTouchInput { moveTo(x + (y - x) * (i / steps.toFloat())) }; tick(16) }; root.performTouchInput { up() }; tick(300) }
    private fun touch(p: Offset, ms: Long = 400) { rule.onRoot().performTouchInput { down(p) }; tick(30); rule.onRoot().performTouchInput { up() }; tick(ms) }
    private fun type(s: String) { val names = mapOf('π' to "pi", '×' to "times", '÷' to "divided by", '+' to "plus", '−' to "minus"); for (c in s) tapOn(names[c] ?: "$c", ms = 60) }
    private fun number(n: String, ms: Long = 2200) { type(n); tapOn("Done", ms = ms) }
    private fun waitFor(name: String, most: Int = 40) { var k = 0; while (!offers(name) && k++ < most) tick(200); assertTrue("'$name' never came. On screen: ${onScreen()}", offers(name)) }
    private fun next(name: String = "Go on", ms: Long = 500) { waitFor(name); tapOn(name, ms = ms) }
    private fun many(name: String, n: Int, ms: Long = 60) = repeat(n) { tapOn(name, ms = ms) }
    /** The way that is being photographed on its way through, or null. */
    private var pics: String? = null; private var nth = 0
    /** Pictures of the walks take minutes, so they are only taken while this file is there: topics/g25/build/want-pictures. */
    private val wanted = java.io.File("build/want-pictures").exists()
    private var strict = false
    private fun snap(name: String) { if (strict) fits("${pics ?: ""} $name"); if (wanted) pics?.let { shoot("walk-$it-${"%02d".format(nth++)}-$name") } }

    /** Answers whatever question is on the screen, and leaves it. */
    private fun answerAny(right: Boolean? = null) { tick(400); snap("ask"); when { offers("rub out") -> number("7"); offers("No, never") -> tapOn("No, never", ms = 2000); else -> { val one = nodes("Dot ").ifEmpty { nodes("Shape ") }; if (one.isNotEmpty()) tapOn(one[0].config[SemanticsProperties.ContentDescription].first()) else tapOn("from the centre"); tapOn("That's all", ms = 2000) } }
        snap("answered"); if (offers("Show why")) { tapOn("Show why", ms = 1800); snap("why") }; next() }

    // ------------------------------------------------ each way in, to its end

    private fun warm(h: Heard) { if (h.depth <= 1) { snap("seat"); repeat(3) { var k = 0; while (!offers("Next friend") && k++ < 30) { if (offers("Go on")) break; if (said("too far") || said("shivers")) tapOn("In", ms = 250) else if (said("too near") || said("sweats")) tapOn("Out", ms = 250) else if (said("Find a place")) tapOn("Round", ms = 250) else tapOn("Round", ms = 250) }; if (it == 1) snap("seated"); next(if (it < 2) "Next friend" else "Go on") } }
        snap("draw"); assertFalse(offers("Seat people there")); tapOn("Out"); tapOn("Round"); tapOn("Round"); tapOn("In"); many("Round", 3); tapOn("In"); many("Round", 4); snap("drawn"); tapOn("Seat people there", ms = 1800); snap("sat"); assertEquals(1, h.estimates.size); next("Seat them right"); tick(1200); snap("walking"); tick(3000); snap("ring"); next(); tapOn("A place beside the fire", ms = 800); need("nearer"); snap("beside"); tapOn("The place where the fire burns", ms = 800); snap("centre"); next()
        if (h.depth <= 1) { snap("threads"); for (i in listOf(1, 6, 12)) tapOn(", place $i", ms = 700); need("radius"); snap("radius"); next(); snap("bench"); assertTrue(offers("Nobody will")); for (i in 2..5) tapOn("bench, place $i"); snap("marked"); tapOn("Light the fire", ms = 1500); snap("lit"); assertEquals(Make.RING, h.answers.last().family); assertTrue("${h.answers.last()}", h.answers.last().correct); need("8 people sweat"); next() }
        else { snap("bread"); assertFalse(offers("This is the longest")); tapOn(", place 4", ms = 700); tapOn(", place 7", ms = 700); snap("passed"); tapOn("This is the longest"); need("longer"); tapOn(", place 15", ms = 700); tapOn("This is the longest", ms = 1000); need("diameter"); snap("diameter"); next(ms = 3000); need("arc"); snap("arcs"); next()
            if (sees("This cloth is")) { snap("cloth"); assertFalse(offers("Lay them")); many("Half a cloth fewer", 1); tapOn("Lay them"); snap("lay"); tapOn("Lay one cloth", ms = 900); tapOn("Lay one cloth", ms = 900); snap("two"); tapOn("Lay one cloth", ms = 900); need("still bare"); snap("bare"); next(); snap("wood"); tapOn("As many as before", ms = 4200); need("Three again"); assertTrue(h.answers.last().correct); snap("again"); next(); need("3.14"); snap("pi"); next() } }
        answerAny() }
    private fun cup(h: Heard) { repeat(2) { if (offers("Some hole will")) { snap("bet"); assertFalse(sees("rises and falls")); tapOn("Some hole will"); assertEquals("a soft triangle is not even smooth, so no sign of 'smooth is round'", if (h.answers.size == 1 && h.depth <= 2) mapOf(Bug.OVAL to "some") else emptyMap<String, String>(), h.answers.last().bugAnswers); assertFalse(h.answers.last().correct); snap("drill"); assertFalse(offers("Push")); tapOn("Hole 1 cm left"); tapOn("Push", ms = 1500); snap("rolling"); tick(3000); need("rose and fell"); snap("spilt"); tapOn("Move the hole"); snap("rims"); tapOn("Hole 1 cm up"); tapOn("Push", ms = 4000); tapOn("No hole can", ms = 4000); need("best there is"); snap("best"); next() }
            else { snap("round"); tapOn("Hole 1 cm right"); tapOn("Push", ms = 4000); need("rose and fell"); tapOn("Move the hole"); many("Hole 1 cm right", 4); many("Hole 1 cm down", 6); snap("middle"); tapOn("Push", ms = 4000); need("Level all the way"); snap("level"); next() } }; answerAny() }
    private fun coin(h: Heard) { snap("which"); tapOn("No. Give me one"); repeat(2) { snap("fit"); var k = 0; while (offers("It fits") || k == 0) { if (sees("There is a gap")) tapOn("Tighter", ms = 60) else tapOn("Wider", ms = 60); k++; if (offers("It fits")) tapOn("It fits", ms = 60); if (k > 200) throw AssertionError("never fits. ${onScreen()}") }
            if (offers("There")|| sees("Where will its mark")) { snap("say"); tapOn("Down"); tapOn("There"); snap("said") }; snap("roll"); assertFalse(offers("Here")); k = 0; while (!sees("How many") && !sees("widths'") && !offers("Go on") && k++ < 60) { tapOn("Roll on", ms = 40); if (k == 12) snap("half"); if (k >= 20 && offers("Here")) tapOn("Here", ms = 40) }; tick(2200); need("widths"); snap("laid"); next() }; need("3.14"); snap("both"); next(); if (h.depth <= 1) { need("one full turn"); lacks("radius") }; answerAny() }
    private fun bangle(h: Heard) { snap("order"); tapOn("From the centre", ms = 1100); tapOn("Right across", ms = 1100); snap("two"); tapOn("Round the rim", ms = 1100); snap("three"); tapOn("Try them on"); snap("hand"); tapOn("Bangle 12", ms = 1600); need("Too loose"); snap("loose"); assertEquals(Bug.SPOKE, h.answers.last().let { a -> a.bugAnswers.entries.first { it.value == a.given }.key }); tapOn("Bangle 1.9", ms = 1600); need("one finger"); snap("finger"); tapOn("Bangle 6", ms = 1600); need("It fits"); snap("fits"); assertEquals(1, h.answers.size); next(); need("diameter"); snap("names"); next(ms = 2000); snap("thread"); number("9.5", 800); assertEquals("9.5", h.answers.last().given); snap("off"); assertEquals(Bug.TWICE, h.answers.last().let { a -> a.bugAnswers.entries.first { it.value == a.given }.key }); next("Now one alone"); need("radius"); snap("alone"); number("2×3.2×3.14"); assertTrue(h.answers.last().correct); snap("right"); next() }
    private fun steps(h: Heard) { if (h.depth <= 3) { snap("bet"); assertFalse(offers("Walk it")); many("One step more", 3); tapOn("Walk it"); snap("walk"); tapOn("Swing it", ms = 900); snap("one"); many("Swing it", 5, 900); tick(1500); need("Exactly six"); snap("home"); next() }
        else { snap("lay"); for (i in 1..3) tapOn("side $i"); snap("equal"); next(); snap("fill"); many("One more corner", 6); need("360"); snap("full"); next() }
        tick(1500); snap("which"); tapOn(if (h.still) "The rim" else "Just the same", ms = 1600); if (!h.still) assertEquals(Bug.THREE, h.answers.last().let { a -> a.bugAnswers.entries.first { it.value == a.given }.key }); snap("bulge"); next(ms = 1600); snap("box"); next(); snap("more"); tapOn("Twice as many"); snap("twelve"); many("Twice as many", 3); need("3.141"); snap("many"); next(); answerAny() }
    private fun rope(h: Heard) { snap("ball"); assertFalse(offers("Next rope")); many("Higher", 5); snap("higher"); next("Next rope"); many("Higher", 2); next("Next rope"); snap("earth"); tapOn("Lower"); tapOn("Add 1 metre", ms = 2500); assertEquals("0", h.answers.last().given); need("16 cm"); snap("up"); next("But why?"); snap("house"); tapOn("More corners"); snap("six"); tapOn("Smaller house"); snap("smaller"); many("Smaller house", 3); need("one circle"); snap("circle"); next(); snap("sum"); number("100÷3.14", 800); assertTrue(h.answers.last().correct); snap("wide"); next(); answerAny() }
    override val walks: Map<String, (Heard) -> Unit> = mapOf("warm-ring" to ::warm, "full-cup" to ::cup, "coin-roll" to ::coin, "bangle-call" to ::bangle, "six-steps" to ::steps, "one-metre-more" to ::rope)

    private fun tour(way: String, depth: Int, knows: Set<String> = emptySet()) { pics = "$way-$depth"; val h = open(Mode.TEACH, way, depth = depth, knows = knows, seed = 5); walks.getValue(way)(h); assertTrue("not done. On screen: ${onScreen()}", h.done); assertTrue(h.keep != null); println("KEEP $way $depth: ${h.keep}") }
    @Test fun t_tourWarm1() = tour("warm-ring", 1)
    @Test fun t_tourWarm2() { tour("warm-ring", 2, setOf("g20")) }
    @Test fun t_tourCup() { tour("full-cup", 2); tour("full-cup", 3) }
    @Test fun t_tourCoin() { tour("coin-roll", 1); tour("coin-roll", 3) }
    @Test fun t_tourBangle() = tour("bangle-call", 2)
    @Test fun t_tourSteps() { tour("six-steps", 3); tour("six-steps", 4) }
    @Test fun t_tourRope() = tour("one-metre-more", 3)

    private fun everything(pic: String) { strict = true; for (a in G25.info.approaches) for (d in setOf(a.depth.first, a.depth.last)) { pics = "$pic-${a.id}-$d"; nth = 0; val h = open(Mode.TEACH, a.id, depth = d, knows = setOf("g20"), seed = 5); walks.getValue(a.id)(h); assertTrue(h.done) }
        for (b in Bug.ALL) { pics = "$pic-mend"; mend(b, pic = null, play = played(b)) }; pics = "$pic-game"; val h = open(Mode.PLAY, level = 0.0, seed = 3); for (level in 1..4) { snap("bed$level"); setUp(solve(level)); snap("ready$level"); tapOn("Push", ms = 4500); snap("won$level"); tapOn("Next bed") }; assertEquals(4, h.answers.size) }
    @Config(qualifiers = SHORT) @Test fun t_everyStepFitsAShortPhone() = everything("small")
    @Test fun t_everyStepFitsBigLetters() { font = 1.3f; everything("large") }

    // ------------------------------------------------ every repair, by its own means

    private fun mend(bug: String, still: Boolean = false, pic: String? = "mend-", play: () -> Unit) { if (pic != null) { pics = pic + bug; nth = 0 }; val h = open(Mode.REPAIR, bug, suspect = bug, still = still, seed = 4); snap("open"); play(); assertTrue(h.answers.isEmpty()); next(); answerAny(); assertTrue("not done. On screen: ${onScreen()}", h.done); assertTrue(h.keep != null); assertEquals(1, h.answers.size); assertTrue("$bug cannot show here: ${h.answers[0]}", bug in h.answers[0].bugAnswers); assertEquals(home(bug), h.answers[0].family) }
    private fun played(bug: String): () -> Unit = when (bug) {
        Bug.OVAL -> { { assertFalse(offers("There is no such place")); tapOn("Fire Left"); tapOn("Fire Up"); need("too"); snap("moved"); tapOn("Fire Right"); tapOn("There is no such place"); need("bend"); snap("bend"); tapOn("Pull it out"); snap("less"); many("Pull it out", 3, 200); need("circle"); snap("round") } }
        Bug.INSIDE -> { { tapOn("The fire, in the centre"); need("Ouch"); snap("ouch"); tapOn("A place inside the circle"); need("inside"); snap("inside"); for (i in 1..3) tapOn("A place on the line, $i"); need("All three"); snap("three") } }
        Bug.SPOKE -> { { assertFalse(offers("Roll it")); tapOn("Farther"); tapOn("Roll it"); snap("start"); many("Roll on", 4, 200); need("top"); snap("top"); many("Roll on", 4, 200); need("only half"); snap("down") } }
        Bug.ACROSS -> { { tapOn("Slide it one way"); need("How long can it get"); snap("slid"); many("Slide it one way", 4, 200); need("diameter"); snap("middle") } }
        Bug.CHORD -> { { tapOn("Further round"); snap("further"); many("Further round", 3, 200); need("straight over the fire"); snap("across") } }
        Bug.TWICE -> { { many("Pull it on", 4, 200); need("bare"); snap("two"); tapOn("One width more"); many("Pull it on", 2, 200); need("still bare"); snap("three"); tapOn("And a bit"); tapOn("Pull it on"); need("Three widths"); snap("closed") } }
        Bug.THREE -> { { tapOn("Roll", ms = 4000); need("late"); snap("late"); var k = 0; while (!offers("Go on") && k++ < 12) { tapOn(if (said("early")) "Wet spots 2 centimetres closer" else "Wet spots 2 centimetres further apart", ms = 60); tapOn("Roll", ms = 4000); if (k == 1) snap("later") }; need("3.14"); snap("wet") } }
        else -> { { tapOn("+ 1\u00A0cm"); need("gapes"); snap("one"); repeat(6) { if (!offers("Go on")) tapOn("+", nth = 1) }; need("closes"); snap("closed") } } }
    @Test fun t_repairsBreakTheirRule() { for (b in Bug.ALL) try { mend(b, play = played(b)) } catch (e: AssertionError) { throw AssertionError("$b: ${e.message}", e) } }
    @Test fun t_repairsWithoutMovement() { for (b in Bug.ALL) try { mend(b, still = true, pic = null, play = played(b)) } catch (e: AssertionError) { throw AssertionError("$b: ${e.message}", e) } }

    // ------------------------------------------------ the game

    /** Reads the bed from the screen and works it out as a learner would: where the pattern starts again is one turn. */
    private fun wets() = Regex("Wet spots at ([\\d, ]+)\\.").find(told())!!.groupValues[1].split(", ").map { it.trim().toInt() }
    private fun solve(level: Int): Setup { val wet = wets(); val long = Regex("A bed (\\d+) cent").find(told())!!.groupValues[1].toInt(); val n = if (level >= 3) 3 else level
        for (w in 15..100) { val rim = PI * w; if (n > wet.size) continue; val from = wet.take(n).map { it / rim * 12 }; if (from.any { it > 11.5 || abs(it - Math.round(it)) > 0.45 }) continue; val s = Setup(w.toDouble(), from.map { Math.round(it).toInt() }.toSet()); val b = Bed(long, wet, s, emptyList(), true); if (s.pegs.size == n && b.sown(s)) return s }; throw AssertionError("cannot solve $wet") }
    private fun setUp(s: Setup) { for (i in s.pegs) if (offers("Hole $i")) tapOn("Hole $i", ms = 100)
        if (offers("Wheel, across ${nice(s.width)}")) tapOn("Wheel, across ${nice(s.width)}", ms = 100) else if (offers("Wheel, radius ${nice(s.width / 2)}")) tapOn("Wheel, radius ${nice(s.width / 2)}", ms = 100) else { var now = 50; val to = s.width.toInt(); while (abs(to - now) >= 10) { tapOn(if (to > now) "10 centimetres wider" else "10 centimetres narrower", ms = 30); now += if (to > now) 10 else -10 }; if (to == now && now == 50) { tapOn("1 centimetres wider", ms = 30); now++ }; while (to != now) { tapOn(if (to > now) "1 centimetres wider" else "1 centimetres narrower", ms = 30); now += if (to > now) 1 else -1 } } }
    @Test fun t_theGameIsWonByWorkingItOut() { pics = "game"; val h = open(Mode.PLAY, level = 0.0, seed = 3); for (level in 1..5) { snap("bed$level"); assertFalse(offers("Push")); setUp(solve(level)); snap("ready$level"); tapOn("Push", ms = 1700); if (level == 3) snap("rolling"); tick(3000); need("Every seed has water"); snap("won$level"); assertEquals(level, h.answers.size); assertTrue("${h.answers.last()}", h.answers.last().correct); assertEquals(Make.SHARE, h.answers.last().family); tapOn("Next bed") }
        need("make a bed for Ella"); assertFalse(offers("Sow it first")); tapOn("Hole 4"); tapOn("Hole 7"); snap("make"); tapOn("Sow it first", ms = 4500); need("She found your wheel"); snap("ella"); tapOn("Done for today"); assertTrue(h.done); println("KEEP game ${h.keep}"); assertTrue(h.keep != null) }
    @Test fun t_aWrongWheelLosesAndTellsWhy() { pics = "lost"; val h = open(Mode.PLAY, level = 0.0, seed = 3); val s = solve(1); val three = "Wheel, across ${Math.round(PI * s.width / 3)}"; tapOn(three); tapOn("Push", ms = 4500); snap("three"); assertEquals(Bug.THREE, h.answers.last().let { a -> a.bugAnswers.entries.first { it.value == a.given }.key }); assertFalse(h.answers.last().correct); need("too far"); tapOn("Hint"); need("start again"); tapOn("Wheel, ", nth = 0, ms = 60); setUp(s); tapOn("Push", ms = 4500); need("Every seed has water"); assertEquals("only first pushes are answers", 1, h.answers.size); tapOn("Enough for now"); assertTrue(h.done) }
    @Test fun t_gameWithoutMovement() { val h = open(Mode.PLAY, level = 0.0, seed = 8, still = true); setUp(solve(1)); tapOn("Push", ms = 300); need("Every seed has water"); tapOn("Enough for now"); assertTrue(h.done); assertTrue(h.answers.single().correct) }
    @Test fun t_theOnePegStays() { val h = open(Mode.PLAY, level = 0.0, seed = 3); tapOn("Hole 3"); tapOn("Hole 7"); assertTrue(told(), told().contains("pegs in 0")); setUp(solve(1)); tapOn("Push", ms = 4500); assertTrue(h.answers.single().correct) }
    @Test fun t_threeLossesEndNothing() { val h = open(Mode.PLAY, level = 0.6, seed = 3); repeat(3) { tapOn("Hole ${3 + it}", ms = 60); tapOn("Wheel, ", nth = it, ms = 60); if (offers("Push")) tapOn("Push", ms = 4500) }; assertTrue(h.answers.size <= 1); assertFalse(h.done); assertNull(h.keep) }

    // ------------------------------------------------ questions, right and wrong

    private fun pick(family: String, seed: Int, want: Double, fits: (Q) -> Boolean = { true }): Q { val r = Random(seed); return generateSequence { Make.one(r, family, World(), want) }.first(fits) }
    private fun say(q: Q, a: String) { when (q.task) { is Task.Dots -> for (n in a.split(" ")) tapOn(if ((q.task as Task.Dots).told) "$n is" else "Dot $n", ms = 60); is Task.Rings -> for (n in a.split(" ")) tapOn("Shape $n", ms = 60); is Task.Apart -> { tapOn(if (a == "yes") "Yes, they can" else "No, never", ms = 2200); return }; else -> { number(a); return } }; tapOn("That's all", ms = 2200) }
    @Test fun t_everyFamilyIsAskedRightAndWrong() { pics = "ask"; for ((i, f) in Make.ALL.withIndex()) for (hard in listOf(0.1, 0.9)) { val q = pick(f, 30 + i, hard) { it.bugAnswers.isNotEmpty() }
            var h = open(Mode.ASK, problem = q, seed = i); snap("$f-$hard"); if (q.truth != null) { lacks("= ${q.answer}"); lacks("≈ ${q.answer}") } else lacks("Only"); say(q, q.answer); snap("$f-$hard-right"); assertEquals(q.answer, h.answers.single().given); assertTrue(h.answers.single().correct); need("Yes"); next(); assertTrue(h.done); assertTrue(h.keep != null)
            for ((bug, a) in q.bugAnswers.entries.take(if (hard > 0.5) 1 else 3)) { h = open(Mode.ASK, problem = q, seed = i); say(q, a); snap("$f-$hard-$bug"); val e = h.answers.single(); assertFalse(e.correct); assertEquals(bug, q.bug(e.given!!).let { b -> if (q.bugAnswers[b] == q.bugAnswers[bug]) bug else b }); lacks("Wrong"); next("Show why", 1900); next(); assertTrue(h.done) } } }
    @Test fun t_hintsCostAndHelp() { val q = pick(Make.TURN, 3, 0.3); val h = open(Mode.ASK, problem = q); tapOn("Hint"); need("from the middle"); tapOn("Hint"); say(q, q.answer); assertEquals(2, h.answers.single().hints) }

    // ------------------------------------------------ proof

    private fun ringOn(c: Offset, r: Float, by: Double = 360.0) = List(49) { c.toward(it * by / 48, r) }
    @Test fun t_thunderIsACircleNotADisc() { for ((n, seed) in listOf(2, 3, 5).withIndex()) { pics = "thunder$n"; nth = 0; val h = open(Mode.PROVE, depth = 2, seed = seed); snap("open"); assertFalse(offers("That's all")); val km = Regex("thunder (\\d+) seconds").find(onScreen())!!.groupValues[1].toInt() / 3; val m = room("map"); val u = minOf(m.width, m.height) / 10.4f; val c = m.center
            if (n == 0) stroke(ringOn(c, km * u), 2) else if (n == 1) stroke((0..160).map { c.toward(it * 24.0, km * u * it / 160) }, 1) else stroke(ringOn(c, km * u, 150.0), 2)
            snap("drawn"); tapOn("That's all", ms = 1700); assertEquals(listOf("ring", "disc", "part")[n], h.answers.last().given); assertEquals(n == 0, h.answers.last().correct); assertEquals(Make.ON, h.answers.last().family); snap("told"); next(); assertFalse(offers("There"))
            val storm = Random(seed).let { r -> org.navgurukul.geometry.core.learn.Life.entries.random(r); Storm.make(r) }; assertEquals(km, storm.km); need("${km + 1} km"); if (n == 1) { val g = room("map"); touch(V(g.center, minOf(g.width, g.height) / 10.4f).at(storm.strike)) } else tapOn("Right"); snap("spot"); tapOn("There", ms = 1700); assertEquals(2, h.answers.size); assertEquals(n == 1, h.answers.last().correct); snap("end"); next(); assertTrue(h.done); assertTrue(h.keep != null) } }
    @Test fun t_thunderCanBeDrawnWithButtons() { val h = open(Mode.PROVE, depth = 2, seed = 7, still = true); val km = Regex("thunder (\\d+) seconds").find(onScreen())!!.groupValues[1].toInt() / 3; many("Out", (km - 1) * 4); many("Round", 8); tapOn("That's all", ms = 600); assertTrue(h.answers.last().correct) }
    @Test fun t_neitherPathIsShorter() { for (right in listOf(true, false)) { pics = "paths-$right"; nth = 0; val h = open(Mode.PROVE, depth = 3, seed = 4); snap("open"); tapOn(if (right) "Neither" else "The two small ones", ms = 2200); assertEquals(right, h.answers.last().correct); snap("told"); next(); snap("many"); tapOn(if (right) "Just as long" else "Shorter than the arch", ms = 2200); assertEquals(2, h.answers.size); assertEquals(Make.GROWS, h.answers.last().family); snap("end"); next(); assertTrue(h.done) } }

    // ------------------------------------------------ fingers

    /** The same night as on the screen: it is the first thing made from the seed. */
    private fun night(seed: Int): Night { val r = Random(seed); org.navgurukul.geometry.core.learn.Life.entries.random(r); return Night(r) }
    private fun ground(seed: Int, tag: String = "camp"): V { val m = room(tag); val v = night(seed).view(androidx.compose.ui.geometry.Size(m.width, m.height), 2f); return V(v.o + m.topLeft, v.u) }
    @Test fun t_aFingerFindsTheWarmPlace() { open(Mode.TEACH, "warm-ring", depth = 1, seed = 5); val v = ground(5); assertFalse(offers("Next friend")); val cold = v.at(P.polar(2.35, 262.0)); stroke(listOf(cold, cold + Offset(0f, -20f))); need("shivers"); stroke(listOf(v.at(P.O) + Offset(60f, 60f), v.at(P.O) + Offset(60f, 60f) - Offset(0f, v.px(1.6)))); tick(300); need("sweats")
        // Carried from where she is now to a place 1.5 m from the fire.
        touch(v.at(P.polar(1.5, 200.0))); need("just warm here"); tapOn("Next friend"); touch(v.at(P.polar(1.5, 205.0))); need("sits there"); touch(v.at(P.polar(1.5, 60.0))); need("just warm here"); tapOn("Next friend"); touch(v.at(P.polar(1.52, 300.0))); next(); val w = ground(5); stroke(ringOn(w.at(P.O), w.px(1.5)), 2); tapOn("Seat people there", ms = 2000); need("They are all just warm") }
    @Test fun t_aScribbleOverTheFireIsNotARing() { val h = open(Mode.TEACH, "warm-ring", depth = 2, seed = 6); val v = ground(6); stroke((0..160).map { v.at(P.polar(1.5 * it / 160, it * 24.0)) }, 1); tapOn("Seat people there", ms = 2000); need("in the fire"); assertEquals("a scribble is no estimate of a distance", 0, h.estimates.size) }
    @Test fun t_breadAndClothFollowTheFinger() { val h = open(Mode.TEACH, "warm-ring", depth = 2, seed = 5, knows = setOf("g20")); var v = ground(5); stroke(ringOn(v.at(P.O), v.px(1.5)), 2); tapOn("Seat people there", ms = 2000); next("Seat them right", 4500); next(); tapOn("The place where the fire burns", ms = 900); next(); v = ground(5); val t = night(5).turn; fun seat(i: Int) = v.at(P.polar(1.5, t + i * 22.5))
        stroke(listOf(seat(0), seat(5))); need("longer than"); tick(300); stroke(listOf(seat(5), seat(13))); tick(300); tapOn("This is the longest"); need("diameter"); next(); next(); tapOn("Half a cloth more"); tapOn("Lay them"); v = ground(5); stroke((0..50).map { v.at(P.polar(1.5, t + it * 7.0)) }, 2); need("still bare"); assertEquals(2, h.estimates.size) }
    /** One long pull does one step: the stick lands, and the finger has to come back for the next. */
    @Test fun t_theStickLandsOnceForEachPull() { open(Mode.TEACH, "six-steps", depth = 3, seed = 5); tapOn("One step more"); tapOn("Walk it"); val m = room("sand"); val c = m.center; val r = Random(5).let { x -> org.navgurukul.geometry.core.learn.Life.entries.random(x); x.nextDouble() * 360 }; val far = minOf(m.width / 2 - 52, m.height / 2 - 52); val pivot = c.toward(r, far); stroke((0..36).map { pivot.toward(r + 180 - it * 5, far) }, 2); assertTrue(told(), told().contains("1 steps are done")) }
    @Test fun t_theCoinRollsUnderTheFinger() { open(Mode.TEACH, "coin-roll", depth = 2, seed = 5); tapOn("No. Give me one"); val m = room("glass"); val c = m.center; val r = 0.079f * m.height; stroke(listOf(c + Offset(0.05f * m.height, 0f), c + Offset(r, 0f))); var k = 0; while (!said("Roll it down") && k++ < 30) { if (k > 1) tapOn(if (sees("gap")) "Tighter" else "Wider", ms = 40); tapOn("It fits", ms = 40) }; need("Roll it down"); val a = m.topLeft + Offset(150f, 160f)
        stroke(listOf(a, a + Offset(0f, PI.toFloat() * r)), 30); tapOn("Here"); need("Not a full turn"); lacks("widths"); k = 0; while (offers("Here") && k++ < 40) { stroke(listOf(a, a + Offset(0f, 24f)), 4); tapOn("Here", ms = 40) }; tick(2200); need("3.1 widths") }
    @Test fun t_ownThingIsMeasuredByTapping() { val h = open(Mode.TEACH, "coin-roll", depth = 3, seed = 5); need("every round thing"); tapOn("Yes, I have one"); many("Wider", 8); tapOn("It fits"); val m = room("glass"); touch(Offset(m.left + 200, m.top + m.height * 0.5f)); tapOn("There"); assertEquals(0, h.estimates.size); val ring = (0.05f * m.height + 8 * 4); touch(Offset(m.left + 68, m.top + 32 + 0.6f * PI.toFloat() * ring)); tapOn("Here"); need("Not a full turn"); touch(Offset(m.left + 68, m.top + 32 + 2 * 3.1f * ring)); tapOn("Here", ms = 2500); need("widths"); assertEquals(1, h.estimates.size) }
    @Test fun t_ropeAndHouseFollowTheFinger() { val h = open(Mode.TEACH, "one-metre-more", depth = 3, seed = 5); val m = room("ropes"); stroke(listOf(m.center, m.center - Offset(0f, 120f))); assertTrue(offers("Next rope")); tapOn("Next rope"); stroke(listOf(m.center, m.center - Offset(0f, 120f))); tapOn("Next rope"); val u = (m.height * 0.76f - 52) / 60; stroke(listOf(m.center, m.center - Offset(0f, 16 * u))); tapOn("Add 1 metre", ms = 2500); assertTrue("${h.answers.last()}", h.answers.last().correct); need("just as you said"); next("But why?"); val g = room("ropes"); stroke(listOf(g.center, g.center + Offset(-150f, 330f))); stroke(listOf(g.center, g.center + Offset(-150f, 330f))); need("one circle") }
    /** Up to the oval bench, whose light is still out. */
    private fun toBench(): Heard { val h = open(Mode.TEACH, "warm-ring", depth = 1, seed = 5, still = true); repeat(3) { var k = 0; while (!offers("Next friend") && !offers("Go on") && k++ < 30) tapOn(if (said("shivers") || k == 1 && it != 1) "In" else if (said("sweats") || k == 1) "Out" else "Round", ms = 250); next(if (it < 2) "Next friend" else "Go on") }; many("Round", 8); tapOn("Seat people there", ms = 2000); next("Seat them right", 4500); next(); tapOn("The place where the fire burns", ms = 900); next(); for (i in 1..3) tapOn(", place $i", ms = 700); next(); return h }
    @Test fun t_nobodyIsTooHotIsHeard() { val h = toBench(); tapOn("Nobody will", ms = 1500); assertEquals("none", h.answers.last().given); assertEquals(Bug.OVAL, h.answers.last().bugAnswers.entries.first { it.value == "none" }.key); need("nearer") }
    /** Neither one lucky tap, nor the ends, nor everybody at once counts as having seen where the bench lies nearer. */
    @Test fun t_theBenchIsNotPassedByTapping() { var h = toBench(); tapOn("bench, place 3"); tapOn("Light the fire", ms = 1500); assertFalse(h.answers.last().correct); need("8 people sweat"); h = toBench(); for (i in listOf(1, 6, 7, 12)) tapOn("bench, place $i"); tapOn("Light the fire", ms = 1500); assertEquals("wrong side", h.answers.last().given); need("The ends are 1.5 m away"); h = toBench(); for (i in 1..12) tapOn("bench, place $i", ms = 60); tapOn("Light the fire", ms = 1500); assertFalse(h.answers.last().correct); assertEquals(1, h.answers.size) }
    @Test fun t_aShortArcIsNotEveryPlace() { val h = open(Mode.TEACH, "warm-ring", depth = 2, seed = 6); val v = ground(6); stroke(ringOn(v.at(P.O), v.px(1.5), 90.0), 2); tapOn("Seat people there", ms = 2000); need("not every place yet"); assertEquals(1, h.estimates.size); next("Seat them right", 4500); need("circle") }
    @Test fun t_theFirstPassMayBeTheLongest() { open(Mode.TEACH, "warm-ring", depth = 2, seed = 5, still = true); many("Round", 8); tapOn("Seat people there", ms = 600); next("Seat them right"); next(); tapOn("The place where the fire burns", ms = 600); next(); tapOn(", place 9", ms = 600); tapOn("This is the longest", ms = 600); need("diameter") }
    /** A finger is never exact to a millimetre: near the middle the hole slips into it, and further off it stays where it was put. */
    @Test fun t_aFingerCanFindTheMiddleHole() { val h = open(Mode.TEACH, "full-cup", depth = 2, seed = 5, still = true); val m = room("cart"); val floor = m.height * 0.86f; val z = minOf(minOf(m.width / 118f, m.height / 88f) * 1.7f, (floor - (if (floor > 840) 248 else 76)) / 62f)
        stroke(listOf(m.center, m.center + Offset(8f * z, 9f * z))); tapOn("Push", ms = 600); need("rose and fell"); assertFalse(h.done); tapOn("Move the hole"); val far = Regex("hole, the furthest (\\d+)").find(told())!!.groupValues[1].toInt(); assertTrue(told(), far in 23..25); stroke(listOf(m.center, m.center + Offset(-2.4f * z, -2.3f * z))); tapOn("Push", ms = 600); need("Level all the way") }
    @Test fun t_aTakenSeatIsSaid() { open(Mode.REPAIR, Bug.INSIDE, suspect = Bug.INSIDE, seed = 4, still = true); tapOn("A place on the line, 1"); tapOn("A place on the line, 1"); need("sits there already"); tapOn("A place on the line, 2"); tapOn("A place on the line, 3"); need("All three") }
    @Test fun t_ellaSaysWhenASmallerWheelWouldDo() { val h = open(Mode.PLAY, level = 0.0, seed = 3, still = true); for (level in 1..5) { setUp(solve(level)); tapOn("Push", ms = 300); tapOn("Next bed") }; for (i in listOf(3, 6, 9)) tapOn("Hole $i"); tapOn("Sow it first", ms = 600); need("smaller wheel sows it too"); lacks("She found"); tapOn("Done for today"); assertTrue(h.done) }
}
