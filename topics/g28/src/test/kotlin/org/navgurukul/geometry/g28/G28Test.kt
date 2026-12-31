package org.navgurukul.geometry.g28

import androidx.compose.runtime.mutableStateOf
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.bench.Heard
import org.navgurukul.geometry.bench.TopicBench
import org.navgurukul.geometry.bench.offers
import org.navgurukul.geometry.bench.sees
import org.navgurukul.geometry.bench.tapOn
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Mode
import org.navgurukul.geometry.kit.geo.Tilt
import org.robolectric.annotation.Config
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class G28Test : TopicBench(G28) {
    private fun nodes(says: String) = rule.onAllNodes(hasContentDescription(says, substring = true)).fetchSemanticsNodes()
    private fun told(): String = rule.onAllNodes(SemanticsMatcher("described") { it.config.getOrNull(SemanticsProperties.ContentDescription) != null }).fetchSemanticsNodes().joinToString(" | ") { it.config[SemanticsProperties.ContentDescription].joinToString() }
    private fun room(tag: String) = rule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().first().boundsInRoot
    private fun said(text: String) = sees(text) || sees(text.replace(Regex("([\\d½]) (m|cm|gaps?)(?![\\p{L}\\d])"), "$1\u00A0$2").replace(Regex("(?<![\\p{L}\\d])(\\d?[ab]) ([−+]) (\\d?[ab])(?![\\p{L}\\d])"), "$1\u00A0$2\u00A0$3"))
    private fun need(text: String) = assertTrue("'$text' is missing. On screen: ${onScreen()}", said(text))
    private fun lacks(text: String) = assertFalse("'$text' should not be there. On screen: ${onScreen()}", said(text))
    private fun stroke(ps: List<Offset>, steps: Int = 8, rest: Boolean = true) { val root = rule.onRoot(); root.performTouchInput { down(ps[0]) }; tick(16); for ((x, y) in ps.zipWithNext()) for (i in 1..steps) { root.performTouchInput { moveTo(x + (y - x) * (i / steps.toFloat())) }; tick(16) }; if (rest) tick(200); root.performTouchInput { up() }; tick(300) }
    private fun touch(p: Offset, ms: Long = 400) { rule.onRoot().performTouchInput { down(p) }; tick(30); rule.onRoot().performTouchInput { up() }; tick(ms) }
    private fun number(n: String, ms: Long = 500) { for (c in n) tapOn("$c", ms = 60); tapOn("Done", ms = ms) }
    private fun waitFor(name: String, most: Int = 40) { var k = 0; while (!offers(name) && k++ < most) tick(200); assertTrue("'$name' never came. On screen: ${onScreen()}", offers(name)) }
    private fun next(name: String = "Go on", ms: Long = 500) { waitFor(name); tapOn(name, ms = ms) }
    private fun many(name: String, n: Int, ms: Long = 60) = repeat(n) { tapOn(name, ms = ms) }
    /** Taps [name] until [text] is there. */
    private fun until(text: String, name: String, most: Int = 30, ms: Long = 260) { var k = 0; while (!said(text) && k++ < most) tapOn(name, ms = ms); need(text) }

    /** The way that is being photographed on its way through, or null. */
    private var pics: String? = null; private var nth = 0
    /** Pictures of the walks take minutes, so they are only taken while this file is there: topics/g28/build/want-pictures. */
    private val wanted = java.io.File("build/want-pictures").exists()
    private var strict = false
    private fun snap(name: String) { if (strict) fits("${pics ?: ""} $name"); if (wanted) pics?.let { shoot("walk-$it-${"%02d".format(nth++)}-$name") } }

    /** Answers whatever question is on the screen, and leaves it. */
    private fun answerAny() { tick(300); snap("ask"); if (offers("rub out")) number("7") else tapOn("Yes, one ring does"); snap("answered"); if (offers("Show why")) { tapOn("Show why", ms = 2000); snap("why") }; next() }

    // ------------------------------------------------ each way in, to its end

    private fun sweepAll() { assertFalse(offers("Go on")); many("Slide the tip left", 7, 260); snap("left"); many("Slide the tip right", 14, 260); tick(800) }
    private fun bend(h: Heard) { snap("loose"); assertFalse(offers("Go on")); until("Inside, the sticks must open", "Inward"); snap("inside"); until("Outside they close", "Outward"); snap("outside"); next(); snap("guess"); lacks("120°"); assertFalse(offers("Fill it and see")); many("10 degrees more", 2); snap("guessed"); tapOn("Fill it and see"); assertEquals(Triple(Sense.ANGLE, 80.0, 120.0), h.estimates.single()); snap("fill"); tapOn("Put one in", ms = 700); need("empty"); snap("one"); tapOn("Put one in", ms = 700); need("∠AOB = 2 × 60° = 120°"); snap("two"); next() }
    private fun nails(h: Heard) { when {
        h.depth <= 1 -> { snap("bet"); assertFalse(offers("Pull and see")); tapOn("A roof"); snap("roof"); tapOn("Pull and see"); snap("slide"); lacks("round"); sweepAll(); need("piece of a ring"); snap("drawn"); next(); tapOn("Mark here"); assertFalse("the same place twice", offers("Mark here")); many("Slide the tip left", 2, 700); tapOn("Mark here"); snap("two"); many("Slide the tip left", 3, 700); tapOn("Mark here"); need("∠APB = ∠AQB = ∠ARB = 60°"); snap("three"); next(); bend(h) }
        h.depth == 2 -> { snap("shy"); tapOn("It opens"); tapOn("Pull and see"); many("Slide the tip right", 8, 260); tick(600); need("Still 60°"); snap("close"); next(); bend(h) }
        else -> { snap("screw"); many("Open the screw 5 degrees", 12); need("stands at 80 degrees"); snap("wide"); assertFalse(offers("Go on")); many("Close the screw 5 degrees", 6); need("stands at 50 degrees"); snap("narrow"); next(); snap("string"); assertFalse(offers("Go on")); many("Open the screw 5 degrees", 8); need("half a ring"); snap("half"); next(); snap("piece"); tapOn("The frame of 90 degrees", ms = 1600); need("bulges"); snap("bulge"); tapOn("The frame of 150 degrees", ms = 1600); need("Too flat"); snap("flat"); assertFalse(offers("Go on")); tapOn("The frame of 120 degrees", ms = 1800); need("closes the ring"); snap("closed"); next(); snap("big"); tapOn("Slide together", ms = 1500); need("60° + 120° = 180°"); snap("straight"); next() } }
        answerAny() }
    private fun turn(h: Heard) { snap("stand"); lacks("half"); lacks("twice"); fun sweep() { var k = 0; while (offers("Turn right") && k++ < 40) tapOn("Turn right", ms = 250); tick(400) }; sweep(); need("You turned"); snap("swept")
        if (h.depth <= 1) { for (to in listOf("Walk along the rim", "Walk along the rim", "Walk to the middle")) { next(to, 1100); assertFalse(offers("Turn and see")); snap("bet"); tapOn(if (to.endsWith("middle")) "More" else "Less"); tapOn("Turn and see"); tapOn("Turn right"); snap("turning"); sweep(); need(if (to.endsWith("middle")) "twice as much" else "gain"); snap("seen") } }
        else { next("Walk to the rim", 1100); snap("rim"); assertFalse(offers("Turn and see")); many("5 degrees less", 3); tapOn("Turn and see"); sweep(); assertEquals(Sense.ANGLE, h.estimates.single().first); need("half of"); snap("half"); next("Walk along the rim", 1100); tapOn(listOf("30° again", "35° again", "40° again").first { offers(it) }); tapOn("Turn and see"); sweep(); need("at a slant"); snap("close"); next("Walk between the flags", 1100); snap("short"); tapOn("More"); tapOn("Turn and see"); sweep(); need("other piece"); snap("between") }
        next(); answerAny() }
    private fun rim(h: Heard) { fun paint() { assertFalse(offers("Go on")); var k = 0; while (offers("Paint a bit more") && k++ < 20) tapOn("Paint a bit more", ms = 120) }
        if (h.depth <= 2) { snap("watch"); assertFalse(!h.still && offers("Go on")); tick(3000); need("half: 50°"); snap("watched"); next(); need("Half of it is painted"); snap("begun"); paint(); snap("full"); number("140"); need("That is what the middle sees"); snap("same"); number("70"); need("half: 70°"); snap("half"); next(); snap("alone"); paint(); number("110"); need("half: 110°"); next() }
        else { snap("alone"); paint(); snap("full"); number("65"); need("half of the bare piece"); number("115"); next(); snap("guess"); lacks("65°"); number("65"); need("65°"); snap("guessed"); next() }
        snap("pull"); assertFalse(offers("Go on")); until("Past the peg", "Pull P one way"); tick(900); need("= 180°"); snap("past"); next(); answerAny() }
    private fun cake(h: Heard) { if (h.depth <= 2) { snap("eye"); assertFalse(offers("Cut")); many("Knife one way", 11); snap("knife"); tapOn("Cut", ms = 1000); need(" to "); snap("by-eye"); assertEquals(Sense.AREA, h.estimates.single().first); next(); snap("paper"); assertFalse(offers("Cut here")); many("Slide the corner one way", 2); tapOn("Twist the paper left"); snap("moved"); tapOn("Cut here", ms = 1000); need("50 to 50"); snap("half"); next() }
        else { snap("pick"); tapOn("The corner of 60 degrees"); tapOn("Slide the corner one way"); snap("sixty"); tapOn("Cut here", ms = 1000); need("20 to 80"); snap("little"); tapOn("The corner of 120 degrees"); tapOn("Slide the corner one way"); tapOn("Cut here", ms = 1000); need("too much"); snap("much"); tapOn("The corner of 90 degrees"); many("Twist the paper right", 2); tapOn("Cut here", ms = 1000); need("exactly half"); snap("half"); next() }
        assertFalse(offers("Cut here")); many("Slide the corner one way", 5); snap("again"); tapOn("Cut here", ms = 1000); need("cross in the middle"); snap("crossing"); next()
        if (h.depth <= 2) { snap("sixty"); lacks("20 to 80"); tapOn("Yes, in half"); tapOn("Cut here", ms = 1000); need("20 to 80"); snap("third") } else { snap("why"); lacks("180°"); number("90"); need("on the rim"); number("180"); need("straight line"); snap("straight") }
        next(); answerAny() }
    /** The corners told by number only. */
    private fun four() = Regex("corners in order: ([^|]+)").find(told())!!.groupValues[1].split(", ").map { it.filter(Char::isDigit).toInt() }
    private fun hoop(h: Heard) { fun swim(yes: Boolean) { snap("bet"); assertFalse(offers("Let it grow")); tapOn(if (yes) "Yes, all four" else "No, one is left out"); tapOn("Let it grow"); snap("low"); var k = 0; while (offers("Grow a little") && k++ < 12) tapOn("Grow a little", ms = 700); tick(500); snap("stop") }
        if (h.depth <= 2) { swim(true); need("all four"); next(); swim(true); need("left out"); next(); swim(false); need("all four"); next(); swim(true); next(); snap("sizes"); lacks("180°"); number("90"); need("Add the"); number("180"); need("∠A + ∠C = 180°"); snap("sum"); next("Try one with numbers"); snap("numbers"); val c = four(); tapOn("Yes, all four"); need("${c[0]}° + ${c[2]}° = ${c[0] + c[2]}°"); need(if (c[0] + c[2] == 180) "touches all four" else "One post is left out"); snap("told"); next() }
        else { val both = List(2) { val c = four(); val fits = c[0] + c[2] == 180; swim(true); need("A + C = ${c[0] + c[2]}°"); need(if (fits) "all four" else "left out"); next(); fits }; assertEquals("one fits and one does not", setOf(true, false), both.toSet()); snap("pull"); assertFalse(offers("Go on")); until("B + D = 180°", "Pull D outward"); need("180°"); snap("on"); next() }
        answerAny() }
    private fun why(h: Heard) { val deep = h.depth >= 4; snap("line"); assertFalse(offers("Go on")); if (deep) { tapOn("A to B"); need("nothing about"); snap("ab"); tapOn("O to AB"); need("stays"); tapOn("P through O") } else tapOn("Draw it for me"); need("spokes"); snap("two"); next()
        snap("tap"); tapOn("The corner ∠OPA"); tapOn("The corner ∠POA"); need("different"); snap("missed"); tapOn("The corner ∠OAP"); tapOn("The corner ∠OPA"); need("other triangle"); snap("pair"); tapOn("The corner ∠OPB"); tapOn("The corner ∠OBP"); need("Two pairs"); snap("pairs"); next()
        snap("lay"); if (deep) { many("Lay one b", 2, 800); need("take away"); snap("bb"); many("Take one a away", 2, 800); need("2b − 2a = 2 × (b − a)") } else { tapOn("Move one", ms = 800); snap("a"); many("Move one", 3, 800); need("2a + 2b = 2 × (a + b)") }; snap("laid"); next()
        snap("pull"); assertFalse(offers("Go on")); var k = 0; val to = "Pull P left"; while (!offers("Go on") && k++ < 12) tapOn(to, ms = 200); need(if (deep) "you add" else "you take away"); snap("crossed"); next()
        snap("open"); lacks("90°"); until("So how big", "Open the middle corner"); snap("flat"); number("180"); need("What is half"); number("90"); need("always 90°"); snap("free"); next(); answerAny() }
    override val walks: Map<String, (Heard) -> Unit> = mapOf("two-nails" to ::nails, "turn-to-see" to ::turn, "paint-the-rim" to ::rim, "fair-cut" to ::cake, "swell-hoop" to ::hoop, "why-two" to ::why)

    private fun tour(way: String, vararg depths: Int) { for (d in depths) { pics = "$way-$d"; nth = 0; val h = open(Mode.TEACH, way, depth = d, seed = 5); walks.getValue(way)(h); assertTrue("not done. On screen: ${onScreen()}", h.done); assertNotNull(h.keep); println("KEEP $way $d: ${h.keep}") } }
    @Test fun t_tourNails() = tour("two-nails", 1, 2, 3)
    @Test fun t_tourTurn() = tour("turn-to-see", 1, 2)
    @Test fun t_tourRim() = tour("paint-the-rim", 2, 3)
    @Test fun t_tourCake() = tour("fair-cut", 2, 3)
    @Test fun t_tourHoop() = tour("swell-hoop", 2, 3)
    @Test fun t_tourWhy() = tour("why-two", 3, 4)

    // ------------------------------------------------ the repairs

    private fun play(bug: String) { when (bug) {
        Bug.OTHER -> { tapOn("Lay it at O", ms = 700); need("still room"); snap("one"); tapOn("Lay it at O", ms = 700); need("∠AOB = 2 × ∠APB"); snap("two"); next() }
        Bug.SAME -> { tapOn("Slide it in", ms = 700); need("stays 55°"); snap("half"); tapOn("Slide it in", ms = 900); need("leaves half"); snap("in"); next() }
        Bug.SUM -> { assertFalse(offers("Go on")); many("Pull A and B apart", 2); snap("wider"); many("Pull A and B apart", 2); need("sum changes"); snap("open"); next() }
        Bug.SMALL -> { lacks("130°"); var k = 0; while (offers("Paint a bit more") && k++ < 20) tapOn("Paint a bit more", ms = 100); snap("full"); number("50"); need("the painted one"); snap("fifty"); number("130"); need("half: 130°"); snap("told"); next() }
        Bug.NEAR -> { tapOn("Cut a copy", ms = 800); need("right up to"); many("Slide P one way", 2); tapOn("Slide P one way"); tapOn("Slide P one way"); snap("near"); tapOn("Cut a copy", ms = 800); need("They match"); many("Slide P the other way", 2); tapOn("Cut a copy", ms = 800); need("exactly on each other"); snap("pile"); next() }
        Bug.OPP -> { many("Cut out a corner", 2, 800); need("50° + 130° = 180°"); snap("edge"); assertFalse(offers("Go on")); many("Pull B and D apart", 2, 200); need("whole rim"); snap("moved"); next() }
        Bug.THROUGH -> { lacks("102°"); tapOn("Yes, 90°"); tapOn("Lift the coin", ms = 1000); need("misses"); snap("lifted"); many("Pull B the other way", 3, 200); need("Only now"); snap("through"); next() }
        else -> { tapOn("Yes, all four"); tapOn("Let it grow"); var k = 0; while (offers("Grow a little") && k++ < 12) tapOn("Grow a little", ms = 700); tick(400); need("left out"); snap("out"); next(); snap("pull"); until("B + D = 180°", "Pull D outward"); snap("on"); next() } } }
    private fun repair(bug: String, still: Boolean) { val h = open(Mode.REPAIR, bug, suspect = bug, still = still, seed = 3); val where = "$bug${if (still) ", still" else ""}"; snap("first"); play(bug); tick(300); assertEquals("$where: the question comes after the repair", 0, h.answers.size); answerAny(); assertTrue(where, h.done); assertEquals(1, h.answers.size); assertTrue("$where: the question must be able to show the wrong rule again: ${h.answers[0].bugAnswers}", bug in h.answers[0].bugAnswers); assertNotNull(h.answers[0].look); assertNotNull(h.keep) }
    @Test fun u_everyRepairPlaysThrough() { for (b in Bug.ALL) { pics = "mend-$b"; nth = 0; repair(b, false); pics = null; repair(b, true) } }

    // ------------------------------------------------ the game

    private fun list(s: String, r: Regex) = r.findAll(s).map { it.groupValues[1].toInt() }.toList()
    private fun hallOn(): Hall { val t = told(); val pics = list(t, Regex("Panel (\\d+), a picture")).toSet(); val lamps = list(t, Regex("The lamp of (\\d+) degrees")).distinct(); val hooks = (if ("hook in the middle" in t) listOf(Hall.MIDDLE) else emptyList()) + list(t, Regex("hook between (\\d+) and")); assertTrue("no hall in: $t", lamps.isNotEmpty() && hooks.isNotEmpty()); return Hall(0, hooks, lamps, pics, emptyList()) }
    private fun hookName(h: Int) = if (h == Hall.MIDDLE) "The hook in the middle" else "The hook between $h and ${Hall.wrap(h + 1)}"
    private fun hang(hall: Hall, plan: List<Hang>) { for ((i, g) in plan.withIndex()) { tapOn("The lamp of ${hall.lamps[g.lamp]} degrees", ms = 120); if (hall.hooks.size > 1) tapOn(hookName(hall.hooks[i]), ms = 120); tapOn("Panel ${g.start}, a", ms = 120) } }
    @Test fun v_theGameWonLevelByLevel() { pics = "game"; val h = open(Mode.PLAY, level = 0.0, seed = 3); for (level in 1..5) { tick(300); val hall = hallOn(); snap("hall$level"); assertFalse(offers("Switch on")); val best = hall.answers(1).single(); hang(hall, best); lacks("Lit: "); snap("ready$level"); tapOn("Switch on", ms = 1900); need("Every picture once"); snap("won$level"); assertEquals(level, h.answers.size); assertTrue("${h.answers.last()}", h.answers.last().correct); assertEquals(if (level == 5) Make.FOUR else Make.MARKS, h.answers.last().family); tapOn("Next hall") }
        // The last hall is one's own.
        tick(300); snap("own"); need("set a hall for Ella"); tapOn("The lamp of 60 degrees"); tapOn(rule.onAllNodes(hasContentDescription("The hook between", substring = true)).fetchSemanticsNodes().first().config[SemanticsProperties.ContentDescription].first()); tapOn("The lamp of 80 degrees"); tapOn("The hook in the middle"); snap("lit"); var k = 1; while (!offers("Let Ella try") && k < 18) tapOn("Panel ${k++}, a", ms = 100); snap("apart"); tapOn("Let Ella try"); need("Ella finds"); snap("ella"); next(); assertTrue(h.done); assertEquals(5, h.answers.size) }
    @Test fun v_theGameLostAndMended() { pics = "lost"; val h = open(Mode.PLAY, level = 0.6, seed = 4); val hall = hallOn(); val best = hall.answers(1).single(); assertEquals(2, hall.hooks.size)
        // The lamp of someone who thinks it lights the same from everywhere.
        val wall = hall.hooks.indexOfFirst { it != Hall.MIDDLE }; val right = best[wall]; val twice = hall.lamps.indexOf(2 * hall.lamps[right.lamp]); val wrong = if (twice >= 0 && best.none { it.lamp == twice }) twice else hall.lamps.indices.first { l -> best.none { it.lamp == l } && Hall.nearest(hall.lamps[l], hall.hooks[wall], right.start) != null }
        val plan = best.mapIndexed { i, g -> if (i == wall) Hang(wrong, Hall.nearest(hall.lamps[wrong], hall.hooks[wall], right.start)!!) else g }; hang(hall, plan); tapOn("Switch on", ms = 1900); need("From the wall"); assertTrue("it names the lamp that hangs on the wall. On screen: ${onScreen()}", said("From the wall, ${hall.lamps[wrong]}° reaches ${hall.lamps[wrong] / 10} panels")); snap("lost"); assertEquals(1, h.answers.size); assertFalse(h.answers[0].correct); if (wrong == twice) assertEquals(h.answers[0].bugAnswers[Bug.SAME], h.answers[0].given); assertFalse(offers("Next hall"))
        hang(hall, best); lacks("Lit: "); tapOn("Switch on", ms = 1900); need("Every picture once"); assertEquals("only the first plan counts", 1, h.answers.size); snap("mended"); tapOn("That's enough"); assertTrue(h.done); assertNotNull(h.keep) }
    @Test fun v_theGameStill() { val h = open(Mode.PLAY, level = 0.0, seed = 9, still = true); val hall = hallOn(); tapOn("Panel 3, a"); need("take a lamp"); hang(hall, hall.answers(1).single()); tapOn("Switch on"); need("Every picture once"); tapOn("That's enough"); assertTrue(h.done) }

    // ------------------------------------------------ asking and proving

    private val families = Make.ALL
    private fun askOf(family: String, seed: Int, want: Double = 0.5) = Make.of(Random(seed), family, World(), want)
    private fun give(q: Q, what: String) = when (what) { Q.YES -> tapOn("Yes, one ring does", ms = 600); Q.NO -> tapOn("No, it can't", ms = 600); Q.CANT -> tapOn("Can't tell", ms = 600); Q.WIDER -> number("${(q.task as Task.Two).e.toInt() + 11}", 600); else -> number(what, 600) }
    @Test fun w_everyFamilyAskedRight() { for ((i, f) in families.withIndex()) for (s in 1..2) { val q = askOf(f, 10 * i + s, if (s == 1) 0.15 else 0.8); val h = open(Mode.ASK, problem = q, seed = s, depth = 1 + (i + s) % 4); if (wanted) shoot("asked-$f-$s"); assertFalse("the answer is told", q.typed && q.answer != Q.CANT && Regex("(?<!\\d)${q.answer}°").containsMatchIn(told())); give(q, q.answer); tick(1600); if (wanted) shoot("asked-$f-$s-right"); need("That's it"); need(q.sum); assertEquals(1, h.answers.size); assertTrue(h.answers[0].correct); assertNotNull(h.answers[0].look); assertEquals(q.stage, h.answers[0].stage); next(); assertTrue(h.done); assertNotNull(h.keep) } }
    @Test fun w_everyFamilyAskedWrong() { for ((i, f) in families.withIndex()) { val q = (1..200).map { askOf(f, 100 * i + it, 0.5) }.first { it.bugAnswers.isNotEmpty() }; val (bug, v) = q.bugAnswers.entries.last(); val h = open(Mode.ASK, problem = q, seed = i, still = i % 2 == 0); give(q, v); if (wanted) shoot("asked-$f-wrong"); assertFalse(h.answers.single().correct); assertEquals(v, h.answers[0].given); assertTrue(bug, bug in h.answers[0].bugAnswers); lacks("Wrong"); assertFalse(offers("Go on")); tapOn("Show why", ms = 1800); need(q.sum); if (wanted) shoot("asked-$f-why"); next(); assertTrue(h.done); assertEquals(1, h.answers.size) } }
    @Test fun w_hintsAreCounted() { val q = askOf(Make.HALF, 3); val h = open(Mode.ASK, problem = q); tapOn("Hint"); tapOn("One more hint"); if (wanted) shoot("asked-hints"); give(q, q.answer); assertEquals(2, h.answers.single().hints) }

    @Test fun x_theRocks() { val t = seedOf { !it.first }; val h = open(Mode.PROVE, seed = t, depth = 2); if (wanted) shoot("prove-rocks-0"); val m = Regex("ring the lights look (\\d+)° apart. Boat 1 reads (\\d+)°").find(words())!!; val ring = m.groupValues[1].toInt(); fun put(e: Int, wrong: Boolean = false) { tapOn(if (e == ring) "On the ring" else if ((e < ring) != wrong) "Outside" else "Inside") }; assertFalse(offers("Next boat")); put(m.groupValues[2].toInt()); tapOn("Next boat"); if (wanted) shoot("prove-rocks-1"); put(Regex("Boat 2 reads (\\d+)°").find(words())!!.groupValues[1].toInt()); tapOn("That's where they are", ms = 1300); if (wanted) shoot("prove-rocks-2"); assertTrue("${h.answers}", h.answers.single().correct); assertEquals(Make.TWO, h.answers[0].family); need("clear of the rocks"); next(); assertTrue(h.done)
        val w = open(Mode.PROVE, seed = t, depth = 2); put(m.groupValues[2].toInt(), wrong = true); tapOn("Next boat"); tapOn("Inside"); tapOn("That's where they are", ms = 1300); if (wanted) shoot("prove-rocks-wrong"); assertFalse(w.answers.single().correct); need("would read"); next(); assertTrue(w.done) }
    @Test fun x_theStar() { val t = seedOf { it.first }; for (right in listOf(true, false)) { val h = open(Mode.PROVE, seed = t, depth = 3); val tips = Regex("tips have ([\\d, ]+) degrees").find(told())!!.groupValues[1].split(", ").map { it.toInt() }; if (wanted) shoot("prove-star-0"); val last = 180 - tips.sum(); number(if (right) "$last" else "${last + 180}", 2600); if (wanted) shoot("prove-star-$right"); assertEquals(right, h.answers.single().correct); if (!right) assertEquals(h.answers[0].given, h.answers[0].bugAnswers[Bug.SAME]); need("180° − ${tips.sum()}° = $last°"); next(); assertTrue(h.done) } }
    /** A seed with which the harder proof begins with the star, or with the rocks. */
    private fun seedOf(ok: (Pair<Boolean, Int>) -> Boolean): Int = (1..40).first { s -> open(Mode.PROVE, seed = s, depth = 3, ms = 200); ok((sees("five-pointed") || told().contains("five-pointed")) to s) }

    // ------------------------------------------------ with a finger

    private fun ang(c: Offset, r: Float, d: Double) = c + Offset((r * cos(d * Math.PI / 180)).toFloat(), (-r * sin(d * Math.PI / 180)).toFloat())
    /** Upright figures, so that a finger knows where things are. */
    private val flat = Look()
    private val dp get() = 2f
    private fun board(deg: Double, rad: Double, mid: P): V { val b = room("board"); val s = b.size; return V(b.center, ((min(s.width, s.height) / 2 - 4 * dp) / rad).toFloat(), 0.0, mid) }
    @Test fun y_drawTheGuessAndPullTheKnob() { val h = open(Mode.TEACH, "two-nails", depth = 1, look = flat); val r = Ring(60.0); val v = board(60.0, 148.0, r.o); stroke((0..12).map { v.at(P(-80 * cos(it * Math.PI / 12), 120 * sin(it * Math.PI / 12))) }, 3); need("a round line"); assertTrue(offers("Pull and see")); tapOn("Pull and see"); val foot = r.o - P(0.0, r.r); fun knob(phi: Double): Offset { return v.at(r.tip(phi).let { it + (it - foot).unit * 40.0 }) }
        stroke((0..16).map { knob(132.0 + it * 6) }, 3); stroke((0..36).map { knob(228.0 - it * 7) }, 3); need("as you said"); if (wanted) shoot("finger-nails"); assertEquals(0, h.answers.size) }
    /** Only the piece between the pegs will do. A finger that runs all round the rim says nothing about what P sees, so that stroke comes off again. */
    @Test fun y_paintWithAFinger() { open(Mode.TEACH, "paint-the-rim", depth = 3, look = flat); val b = room("tray"); val r = min(b.width, b.height) / 2 - 38 * dp; val a = b.center.dirTo(room("peg A").center); assertFalse(offers("rub out")); fun paint(from: Int, to: Int) = stroke((0..12).map { ang(b.center, r, a + from + (to - from) * it / 12.0) }, 4)
        paint(3, 110); need("110 degrees are painted"); assertFalse("half of it is not all of it", offers("rub out")); paint(100, 455); need("do not reach over there"); need("110 degrees are painted"); assertFalse("all round is no answer", offers("rub out")); if (wanted) shoot("finger-stray")
        paint(100, 240); assertTrue("a little past the peg is only a broad finger. On screen: ${onScreen()}", offers("rub out")) }
    private fun spot(says: String): Offset = rule.onAllNodes(hasContentDescription(says)).fetchSemanticsNodes().first().boundsInRoot.center
    @Test fun y_swellWithAFinger() { open(Mode.TEACH, "swell-hoop", depth = 2, look = flat); tapOn("No, one is left out"); tapOn("Let it grow"); val a = spot("The handle of the hoop"); tapOn("Grow a little", ms = 900); val b = spot("The handle of the hoop"); val u = (b - a) / (b - a).getDistance(); assertTrue((b - a).getDistance() > 10); stroke(listOf(b, b + u * 60f, b + u * 260f), 12); need("all four") }
    @Test fun y_turnWithAFinger() { open(Mode.TEACH, "turn-to-see", depth = 1, look = flat); val b = room("field"); val you = Offset(b.center.x, b.top + b.height * 0.73f); stroke((0..4).map { ang(you, 150 * dp, 110.0 - it * 7) }, 4); lacks("You turned"); repeat(4) { if (offers("Turn right")) stroke((0..8).map { ang(you, 150 * dp, 60.0 + it * 7) }, 4) }; need("You turned"); if (wanted) shoot("finger-turn") }
    private fun held(turn: Double) = Tilt(0.0, 85.0, turn)
    private fun sweptNow() = Regex("line has turned (\\d+) degrees").find(told())!!.groupValues[1].toInt()
    /** The whole phone is turned, clockwise like a steering wheel: the field stays where it is in the room, and the line goes from flag to flag. */
    @Test fun y_turnThePhoneItself() { for (depth in 1..2) { val tilt = mutableStateOf<Tilt?>(held(3.0)); open(Mode.TEACH, "turn-to-see", depth = depth, tilting = tilt); fun to(x: Double) { tilt.value = held(x); tick(60) }; need(if (depth == 1) "Turn the phone" else "turn the phone")
        repeat(8) { to(3.0 + if (it % 2 == 0) 1.4 else -1.4) }; assertEquals("a hand that trembles", 0, sweptNow()); for (x in 3 downTo -60 step 3) to(x.toDouble()); assertEquals("the wrong way round", 0, sweptNow()); lacks("You turned"); for (x in -60..40 step 2) to(x.toDouble()); assertTrue("${sweptNow()}", sweptNow() > 15); if (wanted) shoot("phone-turn-$depth"); for (x in 40..100 step 2) to(x.toDouble()); need("You turned") }
        // Without a sensor nobody is told to turn a phone.
        open(Mode.TEACH, "turn-to-see", depth = 1); lacks("the phone"); need("Drag the field") }
    /** While a finger or a button turns the field, the phone may be held anyhow: afterwards it goes on from there. */
    @Test fun y_theFingerAndThePhoneDoNotFight() { val tilt = mutableStateOf<Tilt?>(held(0.0)); open(Mode.TEACH, "turn-to-see", depth = 1, tilting = tilt, look = flat); val b = room("field"); val you = Offset(b.center.x, b.top + b.height * 0.73f); val root = rule.onRoot(); root.performTouchInput { down(ang(you, 150 * dp, 60.0)) }; tick(16)
        for (i in 1..16) { root.performTouchInput { moveTo(ang(you, 150 * dp, 60.0 + i)) }; tilt.value = held(i * 2.0); tick(20) }; root.performTouchInput { up() }; tick(200); val n = sweptNow(); assertTrue("$n", n in 5..14); tilt.value = held(33.0); tick(200); tilt.value = held(32.0); tick(200); assertEquals(n, sweptNow()); tapOn("Turn right", ms = 600); val m = sweptNow(); assertTrue("$n, then $m", m > n + 5); tilt.value = held(33.0); tick(200); assertEquals(m, sweptNow()) }
    @Test fun y_drawTheLineWithAFinger() { open(Mode.TEACH, "why-two", depth = 3, look = flat); val b = room("paper"); val r = min(b.width, b.height) / 2 - 30 * dp; val p = ang(b.center, r, 82.0); stroke(listOf(p, b.center), 8); lacks("spokes"); stroke(listOf(p, b.center, ang(b.center, r, 262.0)), 10); need("spokes") }
    /** The chart lies a little turned, so this aims well inside the ring. */
    @Test fun y_pullTheBoats() { val h = open(Mode.PROVE, seed = seedOf { !it.first }, depth = 2, look = flat); val b = room("chart"); val u = b.width / 320; val low = b.bottom - 30 * dp - (b.height - 60 * dp - 256 * u).coerceAtLeast(0f) * 0.4f; fun at(x: Int, y: Int) = Offset(b.center.x + x * u, low - y * u)
        assertFalse(offers("Next boat")); stroke(listOf(at(-130, 244), at(-10, 80)), 10); tapOn("Next boat"); assertFalse(offers("That's where they are")); stroke(listOf(at(130, 244), at(15, 90)), 10); tapOn("That's where they are", ms = 1300); assertEquals("inside, inside", h.answers.single().given); assertFalse(h.answers[0].correct); need("would read") }
    @Test fun y_slideThePaperWithAFinger() { open(Mode.TEACH, "fair-cut", depth = 2, look = flat); val b = room("cake"); stroke(listOf(b.center + Offset(90 * dp, 0f), b.center + Offset(20 * dp, 0f)), 10); assertTrue(offers("Cut")); tapOn("Cut", ms = 1000); next(); val r = min(b.width / 2 - 50 * dp, b.height / 2 - 50 * dp) + 24 * dp; stroke((0..8).map { ang(b.center, r, 200.0 + it * 6) }, 3); assertTrue(offers("Cut here")); if (wanted) shoot("finger-paper") }

    // ------------------------------------------------ small screens

    private fun everything(pic: String) { strict = true; for (a in G28.info.approaches) for (d in setOf(a.depth.first, a.depth.last)) { pics = "$pic-${a.id}-$d"; nth = 0; val h = open(Mode.TEACH, a.id, depth = d, seed = 5); walks.getValue(a.id)(h); assertTrue(h.done) }; for (b in Bug.ALL) { pics = "$pic-mend-$b"; nth = 0; repair(b, false) } }
    @Config(qualifiers = SHORT) @Test fun z_everyStepFitsAShortPhone() = everything("small")
    @Test fun z_everyStepFitsBigLetters() { font = 1.3f; everything("large") }
}
