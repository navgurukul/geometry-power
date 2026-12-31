package org.navgurukul.geometry.g06

import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.bench.Heard
import org.navgurukul.geometry.bench.TopicBench
import org.navgurukul.geometry.bench.dragOn
import org.navgurukul.geometry.bench.letGo
import org.navgurukul.geometry.bench.sees
import org.navgurukul.geometry.bench.slide
import org.navgurukul.geometry.bench.tapOn
import org.navgurukul.geometry.bench.type
import org.navgurukul.geometry.bench.words
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Mode
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Tilt
import org.navgurukul.geometry.core.learn.World
import kotlin.random.Random

class G06Test : TopicBench(G06) {
    private fun see(vararg t: String) = t.forEach { assertTrue("'$it' is not on screen: ${words()}", sees(it)) }
    /** Taps, lets the tap be noticed, and only then lets time pass: tapOn alone waits before the screen has changed. */
    private fun go(name: String, ms: Long = 900) { tapOn(name, ms = 16); tick(ms) }
    private fun last(h: Heard) = h.answers.last()
    /** A picture. What a scene says at the top must fit on two lines, whenever one is taken. */
    private fun pic(name: String) = shoot(name).also { twoLines(name) }
    private fun twoLines(where: String) { rule.onAllNodes(androidx.compose.ui.test.SemanticsMatcher("words") { androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult in it.config }).fetchSemanticsNodes().forEach { n -> val out = ArrayList<androidx.compose.ui.text.TextLayoutResult>(); n.config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action?.invoke(out)
        for (l in out) if (l.layoutInput.style.fontSize.value == 19f) assertTrue("$where: ${l.lineCount} lines: ${l.layoutInput.text}", l.lineCount <= 2) } }
    /** Opens one problem as Ask does. */
    private fun ask(p: Problem, mode: Mode = Mode.ASK): Heard { val h = Heard(); val r = Random(5); val s = Stage(mode, World(), r, false, 0.6, { 0.5 }, report = { h.answers += it }, finish = { h.done = true; h.keep = it }, topic = "g06"); put { G06.Ask(s, p) }; return h }
    /** Plays [way] twice with the same dice: once to hear what is true of the last few shapes, and once to answer that, or as [bug] would. */
    private fun sorted(bug: String? = null, way: () -> Heard): Heard { fun tell(h: Heard, s: String) { see("Tap every triangle"); for (l in s.split(" ")) tapOn("shape $l", ms = 100); tapOn("These ones"); assertEquals(s, last(h).given) }
        val a = way(); tell(a, "a"); val e = last(a); assertEquals(3, e.rightAnswer!!.split(" ").size); assertEquals(1 / 16.0, e.guess, 1e-9); assertNotNull(e.look)
        val b = way(); tell(b, if (bug == null) e.rightAnswer!! else e.bugAnswers.getValue(bug)); assertEquals(bug == null, last(b).correct); pic("t-${b.answers.size}-${bug ?: "right"}"); assertFalse(b.done); tapOn("Keep this"); assertTrue(b.done); assertNotNull(b.keep); return b }
    /** Answers a last fresh shape that a screen shows, whatever it is, and leaves. */
    private fun fresh(h: Heard, right: Boolean = true) { when {
        sees("Does one of these words fail") -> tapOn(if (right) "straight" else "None fails")
        else -> throw AssertionError("What is this? ${words()}") }; tapOn("Keep this") }

    // ---- every way in, played to its end ----

    override val walks: Map<String, (Heard) -> Unit> = mapOf("by-touch" to ::walkTouch, "where-stop" to ::walkStop, "draw-three" to ::walkDraw, "one-thing-wrong" to ::walkTwins, "go-closer" to ::walkCloser, "fewest-words" to ::walkWords)
    private fun walkTouch(h: Heard) {
        if (h.depth == 1) { see("follow its edge"); round(); see("Which one is it"); tapOn("a long thin splinter"); see("the very same tape") } else { see("still unseen"); round(); tapOn(org.navgurukul.geometry.core.geo.sidesName(taped())); assertTrue(last(h).correct); see("straight sides, closed") }
        tapOn("Another cloth"); round(); if (h.depth == 1) { tapOn("Lift the cloth"); tapOn("No") } else tapOn("straight"); assertTrue(last(h).correct); tapOn("Pull one about"); squash(); tapOn("Now break it")
        for (t in listOf("Bend", "Cut", "Add a corner")) { tapOn(t); tapOn("side 1"); if (t != "Add a corner") tapOn("Mend it") }; tapOn("Next"); for (w in listOf("ABC", "BCA", "CBA")) { for (c in w) tapOn("corner $c", ms = 100); tick(800) }; tapOn("Keep this") }
    /** Pulls one corner towards the line through the other two, and past it, until the three lie in a row. */
    private fun squash() { val names = listOf("point A", "point B", "point C"); var n = 0; while (!sees("Flat") && n++ < 4) { val at = names.map { rule.onNodeWithTagCentre(it) }; val m = (at[1] + at[2]) / 2f; dragOn("point A", steps = 24) { center to center + (m - at[0]) } }; see("Flat") }
    private fun walkStop(h: Heard) { slide("squeeze", 0.95f); tapOn("Still a triangle"); assertTrue(last(h).correct); slide("squeeze", 1f); tapOn("Now turn one"); slide("turn", 0.4f); tapOn("Still one"); assertTrue(last(h).correct); slide("turn", 1f); tapOn("Next"); for (i in 0..20) { if (sees("Now it looks right")) break; slide("level", i / 20f) }; tapOn("Next"); see("Tap every triangle"); tapOn("shape a"); tapOn("These ones"); tapOn("Keep this") }
    private fun walkDraw(h: Heard) { if (h.depth == 1) { see("Draw any triangle"); draw(0.2f to 0.8f, 0.8f to 0.8f, 0.5f to 0.2f); tapOn("Hang it up"); draw(0.15f to 0.2f, 0.9f to 0.35f, 0.8f to 0.5f); tapOn("Hang it up"); draw(0.15f to 0.85f, 0.25f to 0.2f, 0.85f to 0.8f); tapOn("Hang it up"); assertTrue(words(), sees("Draw one") || sees("Draw a") || sees("Draw the")); draw(0.5f to 0.85f, 0.2f to 0.35f, 0.27f to 0.2f); tapOn("Hang it up"); if (!sees("Keep my flags")) tapOn("Hang it up"); if (!sees("Keep my flags")) tapOn("Hang it up"); tapOn("Keep my flags") }
        else { var n = 0; while (!sees("Keep my flags") && n++ < 6) { when { sees("points up") -> draw(0.2f to 0.2f, 0.8f to 0.2f, 0.5f to 0.8f); sees("level side") -> draw(0.2f to 0.35f, 0.85f to 0.55f, 0.35f to 0.9f); sees("same length") -> draw(0.15f to 0.75f, 0.9f to 0.75f, 0.35f to 0.4f); sees("is thin") -> draw(0.15f to 0.3f, 0.9f to 0.35f, 0.85f to 0.55f); else -> { see("closed, with 3 straight sides"); tapOn("Nobody can"); break } }; tapOn("Show her"); assertTrue("${words()} ${last(h).given}", sees("What else?")); tapOn("What else?") }; assertTrue(h.answers.all { it.correct }); tapOn("Keep my flags") } }
    private fun walkTwins(h: Heard) { tick(6000); tapOn("I will finish one"); tick(2600); tapOn("where they part"); tapOn("straight"); assertTrue(last(h).correct); tapOn("Now all of it"); tapOn("Slide them together", ms = 1600); tapOn("where they part"); tapOn("straight"); assertTrue(last(h).correct); tapOn("One alone"); see("Does one of these words fail"); tapOn("closed"); tapOn("Keep this") }
    private fun walkCloser(h: Heard) { repeat(3) { tapOn("Next spot", ms = 1200); tapOn("None fails"); tapOn(if (it < 2) "Another thing" else "One last") }; assertEquals(3, h.answers.size); assertEquals("one of the three is a triangle", 1, h.answers.count { it.correct }); see("Does one of these words fail"); tapOn("straight"); tapOn("Keep this") }
    private fun walkWords(h: Heard) { if (h.depth == 4) { see("never go"); tapOn("straight", ms = 2200); assertTrue(last(h).correct); tapOn("Find a short list"); tapOn("3 corners"); go("Draw", 2200); tapOn("3 corners"); tapOn("3 sides") } else { see("only a triangle"); for (w in listOf("closed", "straight", "3 sides")) tapOn(w) }; go("Draw", 2200); tapOn("Test me"); tapOn("Only some"); tapOn("Keep this") }
    /** The same with other dice: other shapes, other poses, other orders. */
    @Test fun walksWithOtherDice() { for (seed in 2..6) for (a in G06.info.approaches) for (d in setOf(a.depth.first, a.depth.last)) { val h = open(Mode.TEACH, a.id, depth = d, seed = seed, still = seed % 2 == 0); try { walks.getValue(a.id)(h) } catch (e: AssertionError) { throw AssertionError("${a.id} at depth $d, seed $seed: ${e.message}", e) }; assertTrue("${a.id} at depth $d, seed $seed", h.done && h.keep != null) } }

    // ---- a slow finger, in many small steps: it gets there, and nothing slides away under it ----

    /** Hears how far the scene moves on the screen while a finger is on it. */
    private fun steady(where: String, act: () -> Unit) { var most = 0f; val was = org.navgurukul.geometry.kit.onSlip; org.navgurukul.geometry.kit.onSlip = { most = maxOf(most, it) }; try { act() } finally { org.navgurukul.geometry.kit.onSlip = was }; assertTrue("$where moved ${most / 2} dp under the finger: ${words()}", most < 2f) }
    private fun lever(tag: String, from: Float, to: Float) = steady(tag) { dragOn(tag, steps = 60) { Offset(52f + (width - 104f) * from, height * 0.42f) to Offset(52f + (width - 104f) * to, height * 0.42f) } }
    /** Goes along [pts] on the screen, about 7dp at a time. */
    private fun trace(pts: List<Offset>) { val root = rule.onNode(androidx.compose.ui.test.isRoot()); root.performTouchInput { down(pts[0]) }; for ((a, b) in pts.zipWithNext()) { val n = ((b - a).getDistance() / 14f).toInt() + 1; for (i in 1..n) { root.performTouchInput { moveTo(a + (b - a) * (i / n.toFloat())) }; tick(16) } }; root.performTouchInput { up() }; tick(500) }
    private fun fresh() = Heard().let { h -> h to Stage(Mode.TEACH, World(), Random(7), false, 0.6, { 0.5 }, report = { h.answers += it }, finish = { h.done = true; h.keep = it }, topic = "g06", depth = 2) }

    @Test fun leversStayPut() { open(Mode.TEACH, "where-stop", depth = 1); lever("squeeze", 0f, 0.6f); tapOn("Not any more"); lever("squeeze", 0.6f, 1f); see("Flat"); lever("squeeze", 1f, 0.9f); see("Open it a hair"); tapOn("Now turn one"); lever("turn", 0f, 0.4f); tapOn("Still one"); lever("turn", 0.4f, 1f); tapOn("Next"); lever("level", 0.5f, 0f); lever("level", 0f, 1f); see("Same shape on the glass"); tapOn("Next"); see("Tap every triangle")
        open(Mode.TEACH, "go-closer"); lever("zoom", 0f, 0.95f); see("closed", "None fails"); steady("glass") { dragOn("glass", steps = 60) { center to center + Offset(150f, 90f) } }; open(Mode.REPAIR, NEEDS_FAT); lever("squeeze", 0f, 1f); see("Flat"); open(Mode.REPAIR, POINTS_DO); lever("zoom", 0f, 0.9f); see("Which one still has")
        for (seed in 1..12) { open(Mode.PROVE, seed = seed); if (!sees("blue paper")) continue; lever("turn", 0.5f, 1f); steady("papers") { dragOn("papers", steps = 60) { Offset(width * 0.55f, height * 0.28f) to Offset(width * 0.5f, height * 0.6f) } }; return }; throw AssertionError("no two papers") }

    @Test fun boardsStayPut() { open(Mode.REPAIR, REGULAR_ONLY); steady("the hexagon") { dragOn("point A", steps = 60) { center to center + Offset(-300f, 60f) } }; pic("k-six"); see("Is this still"); open(Mode.REPAIR, NEEDS_MATCH); steady("the three sides") { dragOn("point C", steps = 60) { center to center + Offset(150f, -190f) } }; tapOn("They match"); steady("the three sides again") { dragOn("point C", steps = 60) { center to center + Offset(-250f, 170f) } }
        val (_, s) = fresh(); put { PullIt(s) {} }; steady("the pulled one") { squash() }; steady("open again") { dragOn("point A", steps = 60) { center to center + Offset(40f, 130f) } }; assertFalse("a slow finger opens it again", sees("nothing is inside")); see("triangle")
        open(Mode.TEACH, "one-thing-wrong", still = true); tick(300); tapOn("I will finish one"); tick(300); tapOn("where they part"); tapOn("straight"); tapOn("Now all of it"); steady("the films") { dragOn("films", steps = 60) { Offset(width * 0.75f, height * 0.6f) to Offset(width * 0.42f, height * 0.6f) } }; see("Touch the place") }

    /** The loose end pulled home by a finger, not by the button. */
    @Test fun gapClosedByHand() { open(Mode.REPAIR, GAP_FINE); go("Pour", 4000); see("ran out"); val b = android.graphics.BitmapFactory.decodeFile(pic("k-gap").path); val box = rule.onNodeWithTagBox("dye"); var n = 0; var x = 0.0; var y = 0.0
        for (j in box.top.toInt() until box.bottom.toInt() step 2) for (i in box.left.toInt() until box.right.toInt() step 2) { val c = b.getPixel(i, j); if (kotlin.math.abs(android.graphics.Color.red(c) - 0xF7) < 6 && kotlin.math.abs(android.graphics.Color.green(c) - 0xA9) < 6 && kotlin.math.abs(android.graphics.Color.blue(c) - 0x28) < 6) { n++; x += i; y += j } }
        assertTrue("no handle", n > 20); val at = Offset((x / n).toFloat(), (y / n).toFloat()); var shut = false; for (d in 0 until 12) { val to = at + Offset((kotlin.math.cos(d * Math.PI / 6) * 130).toFloat(), (kotlin.math.sin(d * Math.PI / 6) * 130).toFloat()); steady("the wire") { trace(listOf(at, to)) }; if (sees("Pour again")) { shut = true; break } }; assertTrue(words(), shut) }

    /** Round a shape under the cloth, by a finger that follows its edge: at both depths, and round the walls of a room. */
    @Test fun aFingerReadsTheCloth() { val (_, s) = fresh(); val r = Random(4)
        fun over(tag: String, e: Edge, from: P, k: (Float) -> Float) { val b = rule.onNodeWithTagBox(tag); val z = k(b.width); val down = b.center + Offset(0f, 40f); val s0 = e.rail.nearest(from); val pts = (0..90).map { e.rail.at(s0 + e.rail.length * 1.35 * it / 90) }; steady(tag) { trace(listOf(down) + pts.map { down + Offset(((it.x - from.x) * z).toFloat(), (-(it.y - from.y) * z).toFloat()) }) } }
        for (p in listOf(CountName(DART.sized(210.0), true), CountName(ELL.sized(210.0), true), buried(r, Look(tilt = 0.7)))) { put { Unseen(s, p) {} }; over("cloth", p.shape, clear(p.shape)) { it / 328 }; see("Home! What is this shape called"); pic("k-unseen") }
        val thin = splinter().let { e -> val c = e.middle; e.map { it - c } }; for (deep in listOf(false, true)) { val soft = Edge(tri(60.0, 60.0, 196.0).let { e -> val c = e.middle; e.ps.map { it - c } }, soft = mapOf(0 to 46.0, 1 to 46.0, 2 to 46.0)); if (!deep) { val one = hidden(thin); put { First(s, one, thin) {} }; over("cloth", thin, one.hole) { it / 328 }; see("Home! Two of these") }
            val two = hidden(soft); val st = Stage(Mode.TEACH, World(), Random(7), false, 0.6, depth = if (deep) 2 else 1); put { Second(st, two, soft, {}) {} }; over("cloth", soft, two.hole) { it / 328 }; see("Home, with three pieces") }
        val room = ELL.sized(236.0); put { RoundTheRoom(s, room) {} }; val b = rule.onNodeWithTagBox("room"); val v = laid(room, b.size, 38 * b.width / 324f); val s0 = room.rail.length * 0.06; steady("the room") { trace((0..80).map { b.topLeft + v.at(room.rail.at(s0 + room.rail.length * 1.35 * it / 80)) }) }; see("Home: 6 corners") }

    /** Letters by one long stroke: the button that comes at the end must not push the shape away. */
    @Test fun lettersInOneStroke() { fun at(c: Char) = rule.onNode(androidx.compose.ui.test.hasContentDescription("corner $c")).fetchSemanticsNode().let { it.positionInRoot + Offset(it.size.width / 2f, it.size.height / 2f) }
        open(Mode.REPAIR, ANY_ORDER); for (c in "PQSR") tapOn("corner $c"); tapOn("Walk the edge"); steady("the box") { trace("SPQR".map(::at)) }; see("keeps to the edge"); val p = Makes.lettered(Random(4), 5, 0, Look(tilt = 0.6)); val h = ask(p); steady("letters") { trace(p.answer.map(::at)) }; assertTrue(last(h).correct) }

    // ---- by-touch ----

    /** Depth one: the splinter, read with a real finger at first. */
    @Test fun touchTheSplinter() { val h = open(Mode.TEACH, "by-touch", seed = 3, depth = 1); pic("a-touch-0"); see("edge")
        dragOn("cloth", steps = 40, hold = true) { Offset(width / 2f, height * 0.5f + (KNOB * width / 328).toFloat() + 60f) to Offset(width / 2f, height * 0.5f) }; pic("a-touch-1"); letGo()
        repeat(6) { if (!sees("Home!")) tapOn("Next bit") }; pic("a-touch-2"); see("Home!"); go("a neat triangle", 1500); pic("a-touch-3"); see("It was the splinter", "triangle"); tapOn("Another cloth"); assertFalse(h.done) }
    /** How many sides the tape shows, as it is read out. */
    private fun taped() = rule.onAllNodes(androidx.compose.ui.test.hasContentDescription("The tape says", substring = true)).fetchSemanticsNodes().first().config[androidx.compose.ui.semantics.SemanticsProperties.ContentDescription].first().let { Regex("straight|bent").findAll(it).count() }
    private fun round() { repeat(16) { if (sees("Home!") || sees("Home,")) return; tapOn("Next bit", ms = 100) }; throw AssertionError("never home: ${words()}") }

    @Test fun touchToTheEnd() { val h = open(Mode.TEACH, "by-touch", seed = 3); pic("a-name-0"); see("still unseen"); assertFalse("the count is given away", sees("sides")); repeat(3) { tapOn("Next bit") }; pic("a-name-1"); round(); pic("a-name-2"); see("What is this shape called"); val many = taped(); val right = org.navgurukul.geometry.core.geo.sidesName(many)
        tapOn("no name", ms = 1500); pic("a-name-3"); assertFalse(last(h).correct); assertEquals(right, last(h).rightAnswer); assertEquals(COUNT_NAME, last(h).family); assertTrue(SKIPS_INNER in last(h).bugAnswers); see("It has a name", right, "closed + straight + $many sides"); tapOn("Another cloth")
        tapOn("Next bit"); tapOn("Next bit"); pic("a-touch-4"); repeat(6) { if (!sees("Home")) tapOn("Next bit") }; pic("a-touch-5"); see("one of these words fail"); assertEquals("each word stands there once", 3, listOf("closed", "straight", "3 sides").sumOf { rule.onAllNodes(androidx.compose.ui.test.hasText(it)).fetchSemanticsNodes().size }); go("None fails", 1300); pic("a-touch-6"); see("straight, no")
        assertEquals(NONE, last(h).given); assertFalse(last(h).correct); assertEquals(NONE, last(h).bugAnswers[POINTS_DO]); assertEquals(WHAT_BROKE, last(h).family); tapOn("Pull one about"); pic("a-pull-0")
        // Pull the top corner until the three lie in one row.
        val names = listOf("point A", "point B", "point C"); var n = 0; while (!sees("Flat") && n++ < 3) { val at = names.map { rule.onNodeWithTagCentre(it) }; val a = at[0]; val m = (at[1] + at[2]) / 2f; dragOn("point A", steps = 24, hold = true) { center to center + (m - a) }; if (n == 1) pic("a-pull-1"); letGo() }
        see("Flat"); dragOn("point A", steps = 10) { center to center + Offset(60f, 150f) }; pic("a-pull-2"); see("triangle"); tapOn("Now break it"); pic("a-break-0")
        tapOn("Bend"); tapOn("side 1"); pic("a-break-1"); see("straight, no", "Straight is out"); tapOn("Cut"); tapOn("side 2"); see("Closed and straight are out"); tapOn("Mend it"); tapOn("Cut"); tapOn("side 2"); pic("a-break-2"); see("closed, no"); tapOn("Mend it"); tapOn("Add a corner"); tapOn("side 1"); see("quadrilateral"); assertFalse(sees("try another tool")); tapOn("side 3"); see("pentagon"); tapOn("side 2"); pic("a-break-3"); see("hexagon"); tapOn("Next")
        for (w in listOf("BCA", "BCA", "ACB", "ABC")) { for (c in w) tapOn("corner $c", ms = 200); if (w == "BCA") { pic("a-letters-0"); if (sees("already")) pic("a-letters-2") }; tick(900) }; pic("a-letters-1"); see("BCA"); tapOn("Keep this"); assertTrue(h.done); assertNotNull(h.keep) }
    private fun androidx.compose.ui.test.junit4.ComposeTestRule.onNodeWithTagCentre(tag: String): Offset { val n = onNode(androidx.compose.ui.test.hasTestTag(tag)).fetchSemanticsNode(); return n.positionInRoot + Offset(n.size.width / 2f, n.size.height / 2f) }

    @Test fun touchAndStopEarly() { val h = open(Mode.TEACH, "by-touch", seed = 8, depth = 1); repeat(6) { if (!sees("Home!")) tapOn("Next bit") }; tapOn("a shape with four sides"); tapOn("Another cloth"); repeat(7) { if (!sees("Lift the cloth")) tapOn("Next bit") }; tapOn("Lift the cloth"); see("Is it a triangle?"); pic("a-touch-7"); tapOn("No"); assertTrue(last(h).correct); assertEquals("yes", last(h).bugAnswers[POINTS_DO]); assertEquals(IS_IT, last(h).family); tapOn("Stop here"); assertTrue(h.done) }

    // ---- the other ways in ----

    @Test fun whereToStop() { sorted { whereOnce() } }
    private fun whereOnce(): Heard { val h = open(Mode.TEACH, "where-stop", depth = 1); pic("b-where-0"); slide("squeeze", 0.55f); pic("b-where-1"); tapOn("Not any more"); assertEquals("no", last(h).given); assertNotNull(last(h).look); slide("squeeze", 0.9f); pic("b-where-2"); slide("squeeze", 1f); pic("b-where-3"); see("Flat"); tapOn("Now turn one")
        slide("turn", 0.3f); pic("b-where-4"); tapOn("Not any more"); assertEquals("no", last(h).bugAnswers[NEEDS_LEVEL]); slide("turn", 0.9f); pic("b-where-5"); tapOn("Next"); pic("b-where-6"); for (i in 0..20) { if (sees("Now it looks right")) break; slide("level", i / 20f) }; pic("b-where-7"); see("never moved"); tapOn("Next"); pic("b-where-8"); return h }
    @Test fun whereToStopNever() { val h = open(Mode.TEACH, "where-stop", depth = 1, seed = 4); slide("squeeze", 0.96f); tapOn("Still a triangle"); assertTrue(last(h).correct); slide("squeeze", 1f); tapOn("Now turn one"); slide("turn", 0.2f); tapOn("Still one"); assertTrue(last(h).correct); slide("turn", 1f); tapOn("Next"); see("lever"); assertFalse(sees("wheel")) }
    /** The phone itself turns the water: some turn between 28 and 41 degrees, one way or the other, makes it look right. */
    @Test fun phoneAsWheel() { val tilt = androidx.compose.runtime.mutableStateOf<Tilt?>(Tilt(0.0, 85.0, 3.0)); val s = Stage(Mode.REPAIR, World(), Random(2), false, 0.6); put { androidx.compose.runtime.CompositionLocalProvider(org.navgurukul.geometry.kit.geo.LocalTilt provides tilt.value) { G06.Repair(s, NEEDS_LEVEL) } }
        see("wheel"); assertFalse(sees("never moved")); for (d in listOf(-41, -37, -33, -28, 28, 33, 37, 41)) { tilt.value = Tilt(0.0, 85.0, 3.0 + d); tick(300); if (sees("never moved")) { pic("b-wheel"); return } }; throw AssertionError("The phone turns nothing: ${words()}") }

    private fun draw(vararg q: Pair<Float, Float>) { val pts = q.toList() + q[0]; val root = rule.onNodeWithTagBox("sketch"); stroke(pts.map { p -> Offset(root.left + root.width * p.first, root.top + root.height * p.second) }) }
    @Test fun drawFour() { val h = open(Mode.TEACH, "draw-three", depth = 1); pic("c-draw-0")
        draw(0.2f to 0.8f, 0.8f to 0.8f, 0.5f to 0.25f); pic("c-draw-1"); tapOn("Hang it up"); see("different"); draw(0.2f to 0.8f, 0.8f to 0.8f, 0.5f to 0.27f); tapOn("Hang it up"); pic("c-draw-2"); see("flag 1 again")
        draw(0.15f to 0.8f, 0.9f to 0.8f, 0.2f to 0.2f); tapOn("Hang it up"); draw(0.3f to 0.85f, 0.7f to 0.85f, 0.9f to 0.2f); tapOn("Hang it up"); pic("c-draw-3"); see("level side"); draw(0.2f to 0.3f, 0.85f to 0.5f, 0.4f to 0.85f); tapOn("Hang it up"); pic("c-draw-4")
        assertEquals(DRAW_TO_ORDER, last(h).family); assertTrue(last(h).correct); tapOn("Keep my flags"); assertTrue(h.done) }
    /** Depth two: she says something of every triangle, and one drawing proves her wrong. A miss is told why, "Nobody can" is met with one that does, and the last claim stands. */
    @Test fun proveHerWrong() { val h = open(Mode.TEACH, "draw-three", depth = 2); pic("c-wrong-0"); see("Every triangle points up", "Prove her wrong"); draw(0.2f to 0.8f, 0.8f to 0.8f, 0.5f to 0.25f); see("Does this one prove her wrong"); pic("c-wrong-1"); tapOn("Rub out the last line"); see("Prove her wrong with one triangle"); draw(0.2f to 0.8f, 0.8f to 0.8f, 0.5f to 0.25f); tapOn("Show her"); pic("c-wrong-2"); see("points up too")
        assertEquals(Break.KEEPS, last(h).given); assertFalse(last(h).correct); draw(0.2f to 0.25f, 0.8f to 0.25f, 0.5f to 0.8f); tapOn("Show her"); pic("c-wrong-3"); see("Yours points down"); assertEquals("only the first answer counts", 1, h.answers.size)
        tapOn("What else?"); pic("c-wrong-4"); see("Every triangle has a level side"); tapOn("Nobody can"); pic("c-wrong-5"); see("Look: no side of this one is level"); assertFalse(last(h).correct); assertEquals(Break.NOBODY, last(h).bugAnswers[NEEDS_LEVEL]); tapOn("What else?"); see("nearly the same length"); draw(0.15f to 0.3f, 0.9f to 0.35f, 0.85f to 0.55f); tapOn("Show her"); assertTrue(last(h).correct); pic("c-wrong-6"); see("short side"); tapOn("What else?")
        see("closed, with 3 straight sides"); draw(0.2f to 0.8f, 0.8f to 0.7f, 0.4f to 0.25f); tapOn("Show her"); pic("c-wrong-7"); see("Can anyone break this"); tapOn("Nobody can"); pic("c-wrong-8"); see("Nobody can. Those words"); assertEquals(4, h.answers.size); tapOn("Keep my flags"); assertTrue(h.done); assertEquals("Your triangle had one short side.", h.keep!!.example) }
    private fun androidx.compose.ui.test.junit4.ComposeTestRule.onNodeWithTagBox(tag: String) = onNode(androidx.compose.ui.test.hasTestTag(tag)).fetchSemanticsNode().let { androidx.compose.ui.geometry.Rect(it.positionInRoot, androidx.compose.ui.geometry.Size(it.size.width.toFloat(), it.size.height.toFloat())) }
    private fun stroke(pts: List<Offset>) { val root = rule.onNode(androidx.compose.ui.test.isRoot()); root.performTouchInput { down(pts[0]) }; for ((a, b) in pts.zipWithNext()) for (i in 1..14) { root.performTouchInput { moveTo(a + (b - a) * (i / 14f)) }; tick(20) }; root.performTouchInput { up() }; tick(700) }
    @Test fun drawByTaps() { val h = open(Mode.TEACH, "draw-three", depth = 1); tapOn("Tap three corners instead"); val b = rule.onNodeWithTagBox("dots"); fun tap(x: Float, y: Float) { val at = Offset(b.left + b.width * x, b.top + b.height * y); stroke(listOf(at, at)) }
        tap(0.2f, 0.7f); tap(0.8f, 0.75f); tap(0.4f, 0.2f); pic("c-taps"); tapOn("close the shape"); tapOn("Hang it up"); see("different"); assertFalse(h.done) }

    @Test fun twins() { val h = open(Mode.TEACH, "one-thing-wrong", ms = 300); pic("d-twins-0"); tick(6000); pic("d-twins-1"); see("One word is enough"); go("I will finish one", 2600); pic("d-twins-2"); tapOn("where they part"); pic("d-twins-3"); tapOn("closed"); pic("d-twins-4"); assertEquals(CLOSED, last(h).given); assertFalse(last(h).correct); assertEquals(1, last(h).hints)
        tapOn("Now all of it"); dragOn("films", steps = 16) { Offset(width * 0.25f, height * 0.4f) to Offset(width * 0.45f, height * 0.4f) }; tick(900); see("Slide them together"); pic("d-twins-6"); dragOn("films", steps = 16) { Offset(width * 0.7f, height * 0.6f) to Offset(width * 0.55f, height * 0.6f) }; tick(900); assertFalse(sees("Slide them together")); pic("d-twins-5"); tapOn("where they part"); tapOn("straight"); assertTrue(last(h).correct); assertEquals(3 - 1, h.answers.size); tapOn("One alone"); fresh(h); assertTrue(h.done) }

    @Test fun closer() { val h = open(Mode.TEACH, "go-closer", seed = 5); pic("e-close-0"); slide("zoom", 0.3f); pic("e-close-1"); go("Next spot", 1200); pic("e-close-2"); tapOn("None fails"); pic("e-close-3"); assertEquals(NONE, last(h).given); assertEquals(NONE, last(h).bugAnswers[POINTS_DO]); tapOn("Another thing"); pic("e-close-4"); slide("zoom", 0.7f); pic("e-close-5"); tapOn("straight"); tapOn("Another thing"); pic("e-close-6"); go("Next spot", 1200); pic("e-close-7"); tapOn("None fails"); tapOn("One last"); fresh(h); assertTrue(h.done); assertEquals(4, h.answers.size) }
    @Test fun closerThings() { for ((i, r) in Real.entries.withIndex()) { put { org.navgurukul.geometry.kit.Room { Glass(r, 1f, P.O, Modifier.size(324.dp, 318.dp)) {}; Glass(r, 7f, r.edge.ps[1], Modifier.size(324.dp, 318.dp)) {} } }; pic("e-real-$i") } }

    @Test fun fewestWords() { val h = open(Mode.TEACH, "fewest-words", depth = 3); pic("f-words-0"); tapOn("3 sides"); go("Draw", 900); pic("f-words-1"); tick(1500); pic("f-words-2"); see("triangle"); tapOn("closed"); go("Draw", 2200); tapOn("straight"); tapOn("level"); go("Draw", 2200); pic("f-words-3"); see("shut out")
        tapOn("level"); tapOn("3 corners"); go("Draw", 2200); see("spare"); tapOn("closed"); go("Draw", 2200); pic("f-words-4"); see("Nothing spare", "3 corners"); tapOn("Test me"); pic("f-words-5"); val p = last5(h); assertNotNull(p) }
    private fun last5(h: Heard): Any { tapOn("Every triangle, nothing else"); assertEquals(WORD_TEST, last(h).family); pic("f-words-6"); tapOn("Keep this"); assertTrue(h.done); return h }
    @Test fun wordsDeeper() { val h = open(Mode.TEACH, "fewest-words", depth = 4); pic("f-deep-0"); see("never go"); go("closed", 2200); pic("f-deep-1"); see("So closed can go"); assertFalse(last(h).correct); assertEquals(STRAIGHT, last(h).rightAnswer); go("straight", 700); pic("f-deep-2"); tick(1600); pic("f-deep-3"); see("So straight can never go"); assertEquals(1, h.answers.size)
        tapOn("Find a short list"); pic("f-deep-4"); see("Now find another", "straight, 3 sides, 3 corners"); assertFalse(sees("Test me")); tapOn("3 sides"); go("Draw", 2200); pic("f-deep-5"); see("Another short list"); tapOn("Test me"); assertFalse(h.done) }
    /** Right at once: then no list is known yet. Four draws that find none bring help, and doing what it says finds one. */
    @Test fun wordsHelp() { val h = open(Mode.TEACH, "fewest-words", depth = 4, still = true); tapOn("straight"); assertTrue(last(h).correct); tapOn("Find a short list"); see("until nothing is spare"); go("Draw"); see("spare"); for (w in listOf("level", "sides match", "closed")) { assertFalse(sees("Help me")); tapOn(w); go("Draw") }
        tapOn("Help me"); pic("f-help"); see("Take sides match away"); tapOn("sides match"); go("Draw"); tapOn("Help me"); see("Take level away"); tapOn("level"); go("Draw"); see("another way"); assertFalse(sees("Help me")); tapOn("3 corners"); tapOn("closed"); go("Draw"); see("Another short list"); tapOn("Test me"); tapOn("Only some"); tapOn("Keep this"); assertTrue(h.done); assertTrue(h.keep!!.example, "shut real triangles out" in h.keep!!.example) }

    // ---- repairs ----

    @Test fun mendLevel() { sorted(NEEDS_LEVEL) { levelOnce() }; sorted { levelOnce() } }
    private fun levelOnce(): Heard { val h = open(Mode.REPAIR, NEEDS_LEVEL); pic("r-level-0"); for (i in 0..20) { if (sees("Now it looks right")) break; slide("level", i / 20f) }; pic("r-level-1"); tapOn("Next"); pic("r-level-2"); return h }
    @Test fun mendFat() { sorted(NEEDS_FAT) { fatOnce() }; sorted { fatOnce() } }
    private fun fatOnce(): Heard { val h = open(Mode.REPAIR, NEEDS_FAT); pic("r-fat-0"); slide("squeeze", 0.93f); pic("r-fat-1"); slide("squeeze", 1f); see("Flat"); tapOn("I see"); pic("r-fat-2"); return h }
    @Test fun mendMatch() { sorted { matchOnce() } }
    private fun matchOnce(): Heard { val h = open(Mode.REPAIR, NEEDS_MATCH); pic("r-match-0"); dragOn("point C", steps = 20) { center to center + Offset(90f, -120f) }; pic("r-match-1"); tapOn("They match"); assertEquals(1, h.estimates.size); var n = 0; while (!sees("No two sides match") && n++ < 4) dragOn("point C", steps = 20) { center to center + Offset(-110f, 60f) }; pic("r-match-2"); see("No two sides match"); tapOn("I see"); return h }
    @Test fun mendSoft() { val h = open(Mode.REPAIR, POINTS_DO); pic("r-soft-0"); slide("zoom", 0.75f); pic("r-soft-1"); tapOn("left glass"); pic("r-soft-2"); tapOn("I see"); fresh(h); assertEquals(NONE, last(h).bugAnswers[POINTS_DO]); assertTrue(last(h).correct); assertTrue(h.done) }
    @Test fun mendGap() { val h = open(Mode.REPAIR, GAP_FINE); pic("r-gap-0"); go("Pour", 1200); pic("r-gap-1"); tick(1600); pic("r-gap-2"); see("ran out"); tapOn("Close the gap"); pic("r-gap-3"); go("Pour", 1800); pic("r-gap-4"); see("Not a drop"); tapOn("I see"); fresh(h, right = false); assertEquals(NONE, last(h).given); assertEquals(NONE, last(h).bugAnswers[GAP_FINE]); assertTrue(h.done) }
    @Test fun mendRegular() { val h = open(Mode.REPAIR, REGULAR_ONLY); pic("r-six-0"); var n = 0; while (!sees("Is this still") && n++ < 4) dragOn("point A", steps = 20) { center to center + Offset(-110f, 40f) }; pic("r-six-1"); see("Is this still"); tapOn("Not any more"); pic("r-six-2"); assertEquals(COUNT_NAME, last(h).family); assertEquals("hexagon", last(h).rightAnswer); assertEquals(last(h).given, last(h).bugAnswers[REGULAR_ONLY]); tapOn("I see"); pic("r-six-3"); tapOn("no name"); assertEquals(REGULAR_ONLY, last(h).bugAnswers.keys.first { it == REGULAR_ONLY }); assertEquals("no name", last(h).given); pic("r-six-4"); tapOn("Keep this"); assertTrue(h.done) }
    @Test fun mendInner() { val h = open(Mode.REPAIR, SKIPS_INNER); pic("r-inner-0"); repeat(10) { if (!sees("Home")) tapOn("Next bit"); if (it == 3) pic("r-inner-1") }; pic("r-inner-2"); see("6"); tapOn("I see"); pic("r-inner-3"); for (i in 1..3) tapOn("corner place $i"); pic("r-inner-4"); tapOn("That is all"); pic("r-inner-5"); assertEquals("3", last(h).given); tapOn("Keep this"); assertTrue(h.done) }
    @Test fun mendOrder() { val h = open(Mode.REPAIR, ANY_ORDER); pic("r-order-0"); for (c in "PQSR") tapOn("corner $c"); pic("r-order-1"); see("crosses itself"); tapOn("Walk the edge"); for (c in "QRSP") tapOn("corner $c"); pic("r-order-2"); see("keeps to the edge"); tapOn("I see"); pic("r-order-3"); assertFalse(h.done) }

    // ---- Ask, by family, right and wrong ----

    @Test fun askIsIt() { val p = IsIt(Makes.probe()); val h = ask(p); for (l in "abcd") tapOn("shape $l", ms = 100); pic("q-isit-0"); tapOn("These ones"); pic("q-isit-1"); assertTrue(last(h).correct); assertEquals("a b c d", last(h).given); tapOn("Go on"); assertTrue(h.done)
        val g = ask(p); for (l in "abcde") tapOn("shape $l", ms = 100); tapOn("These ones"); pic("q-isit-2"); assertFalse(last(g).correct); assertEquals(last(g).given, last(g).bugAnswers[POINTS_DO]) }
    @Test fun askWhatBroke() { val tri = tri(50.0, 66.0); for ((i, f) in (Fault.entries + null).withIndex()) { val p = WhatBroke(if (f == null) tri else tri.spoil(f, Random(i), 0.6)); val h = ask(p); if (i == 0) pic("q-broke"); tapOn(if (f == null) "None fails" else f.word); pic("q-broke-$i"); assertTrue(last(h).correct); val g = ask(p); tapOn(if (f == Fault.GAP) "straight" else "closed"); pic("q-broke-wrong-$i"); assertFalse(last(g).correct); tapOn("Go on"); assertTrue(g.done) } }
    @Test fun askCount() { val p = CountName(TEE.sized(100.0), false, "The top of a T-shaped table, from above."); val h = ask(p); pic("q-count-0"); for (i in 1..8) tapOn("corner place $i", ms = 100); pic("q-count-1"); tapOn("That is all"); assertTrue(last(h).correct); assertEquals("8", last(h).given); assertNotNull(last(h).look); pic("q-count-2")
        val g = ask(p); for (i in 1..6) tapOn("corner place $i", ms = 100); tapOn("That is all"); assertFalse(last(g).correct); pic("q-count-3"); val n = ask(CountName(DART.sized(100.0), true, "A paper plane, from above.")); pic("q-name-0"); tapOn("quadrilateral"); assertTrue(last(n).correct); pic("q-name-1"); tapOn("Go on"); assertTrue(n.done) }
    @Test fun askLetters() { val p = Makes.lettered(Random(4), 5, 1, Look(tilt = 0.6)); val h = ask(p); val w = p.answer.drop(2) + p.answer.take(2); for (c in w.dropLast(1)) tapOn("corner $c", ms = 150); pic("q-letters-0"); tapOn("Take back"); for (c in w.takeLast(2)) tapOn("corner $c", ms = 150); tick(400); pic("q-letters-1"); assertTrue(last(h).correct); assertEquals(w, last(h).given); tapOn("Go on"); assertTrue(h.done)
        val g = ask(p); for (c in p.bugAnswers.getValue(ANY_ORDER)) tapOn("corner $c", ms = 150); tick(400); pic("q-letters-2"); assertFalse(last(g).correct) }
    @Test fun askDraw() { val h = ask(DrawToOrder(4, Wish.ONE_IN)); pic("q-draw-0"); val b = rule.onNodeWithTagBox("sketch"); val at = { x: Float, y: Float -> Offset(b.left + b.width * x, b.top + b.height * y) }; stroke(listOf(at(0.2f, 0.85f), at(0.5f, 0.6f), at(0.85f, 0.85f), at(0.5f, 0.15f), at(0.2f, 0.85f))); pic("q-draw-1"); tapOn("This is mine"); pic("q-draw-2"); assertTrue(last(h).correct); tapOn("Go on"); assertTrue(h.done)
        val g = ask(DrawToOrder(5, Wish.NO_LEVEL)); stroke(listOf(at(0.2f, 0.8f), at(0.8f, 0.8f), at(0.5f, 0.15f), at(0.2f, 0.8f))); tapOn("This is mine"); pic("q-draw-3"); assertFalse(last(g).correct); assertEquals("3 corners, a level side", last(g).given) }
    @Test fun askCloth() { val h = ask(ThreeLines(Tailor.FIRST)); pic("q-cloth-0"); for (l in "BDF") tapOn("line $l", ms = 100); pic("q-cloth-1"); go("Cut", 900); pic("q-cloth-2"); tick(2500); pic("q-cloth-3"); assertEquals("BDF", last(h).given); assertTrue(last(h).correct); tapOn("Go on"); assertTrue(h.done)
        val g = ask(ThreeLines(Tailor.FIRST)); for (l in "BCD") tapOn("line $l", ms = 100); go("Cut", 3000); pic("q-cloth-4"); assertEquals(last(g).given, last(g).bugAnswers[GAP_FINE]); see("stops"); tapOn("Go on"); assertTrue(g.done) }
    @Test fun askWords() { for (v in listOf(WORKS, LETS_IN, KEEPS_OUT)) { val p = WordTest(WORD_TESTS.first { verdict(it) == v }); val h = ask(p); if (v == WORKS) pic("q-words-0"); tapOn(mapOf(WORKS to "nothing else", LETS_IN to "and more", KEEPS_OUT to "Only some").getValue(v)); pic("q-words-${v.take(4).trim()}"); assertTrue(last(h).correct); tapOn("Go on"); assertTrue(h.done) } }

    // ---- the game ----

    @Test fun gameLostThenWon() { val h = open(Mode.PLAY, level = 0.5, seed = 6); pic("g-0"); val c = Tailor.cloth(levelFor(0.5, 0, 0.6), Random(1)); assertNotNull(c)
        // Try everything until it comes out: only the first cut is told.
        var hung = 0; var tries = 0; while (hung < 3 && tries < 200) { val won = winOne(tries == 0); tries += won; hung++; pic("g-won-$hung"); go("Hang it up", 900) }
        assertEquals(3, h.answers.size); assertFalse(h.answers[0].correct); see("Three flags"); pic("g-three"); tapOn("Lay my own stars"); pic("g-own-0"); see("no other"); val b = rule.onNodeWithTagBox("cloth"); stroke(listOf(b.center, b.center)); tapOn("Stop here"); assertTrue(h.done) }
    @Test fun ownPuzzle() { val g = Tailor.goal(Random(3)); var more = false; put { OwnStars(g, { more = true }, {}) {} }; pic("g-own-0"); see("no other"); val b = rule.onNodeWithTagBox("cloth")
        fun lay(p: P) { val at = b.topLeft + clothView(b.size).at(p); stroke(listOf(at, at)) }
        val f = g.cloth.flag(g.flag); lay((1..19).flatMap { x -> (1..19).map { P(x / 2.0, it / 2.0) } }.first { !org.navgurukul.geometry.core.geo.holds(f, it) && g.cloth.takes(it, emptyList()) }); pic("g-own-1"); see("off your flag"); assertTrue(more == false); tapOn("Take one back"); see("no other")
        for ((i, p) in g.stars.withIndex()) { lay(p); if (i == 0) { pic("g-own-2"); see("still hold") } }; pic("g-own-3"); see("Only", "one answer"); tapOn("Set another"); assertTrue(more) }
    @Test fun gameStop() { val h = open(Mode.PLAY, level = 0.2, seed = 2); repeat(3) { winOne(false); go("Hang it up") }; see("Three flags"); tapOn("Stop here"); assertTrue(h.done); assertTrue(h.keep!!.example, Regex("corners of \\d+°, \\d+°, \\d+°\\.") in h.keep!!.example) }
    /** The string fills again and again, and each time there is a way out, whether or not own stars were laid between. */
    @Test fun gameHasAnEndEveryTime() { val h = open(Mode.PLAY, level = 0.2, seed = 4); for (string in 1..3) { repeat(3) { assertFalse("asked to stop too soon", sees("Three flags")); winOne(false); go("Hang it up") }; see("Three flags", "Stop here"); assertEquals(3 * string, h.answers.size)
            if (string == 1) tapOn("Another cloth"); if (string == 2) { tapOn("Lay my own stars"); see("no other"); tapOn("Cut flags"); see("three lines") } }
        pic("g-third-string"); tapOn("Stop here"); assertTrue(h.done); assertTrue(h.keep!!.example.isNotEmpty()) }
    /** Cuts flags in turn until one comes away. The first cut can be made to fail. */
    private fun winOne(failFirst: Boolean): Int { val lines = ('A'..'H').filter { sees("line $it") }; var n = 0; val sets = ArrayList<List<Char>>(); for (i in lines.indices) for (j in i + 1 until lines.size) for (k in j + 1 until lines.size) sets += listOf(lines[i], lines[j], lines[k])
        var seen = false; for (s in sets) { for (l in lines) if (sees("line $l, chosen")) tapOn("line $l", ms = 64); for (l in s) tapOn("line $l", ms = 64); go("Cut", 1900); n++; if (sees("Hang it up")) { if (failFirst && n == 1) throw AssertionError("won at once: choose another seed"); return n }; if (!seen) { seen = true; pic("g-lost") } }; throw AssertionError("No cut works: ${words()}") }
    @Test fun gameWonFirst() { val h = open(Mode.PLAY, level = 0.2, seed = 1); val all = "ABCD"; for (out in all) { val g = open(Mode.PLAY, level = 0.2, seed = 1); for (l in all) if (l != out) tapOn("line $l", ms = 64); go("Cut", 2200); if (sees("Hang it up")) { assertTrue(last(g).correct); assertEquals(THREE_LINES, last(g).family); return } }; throw AssertionError("no answer in $h") }
    @Test fun gameFourSides() { open(Mode.PLAY, level = 0.95, seed = 3); winOne(false); go("Hang it up"); see("four-sided"); pic("g-four-0")
        val c = Tailor.FOUR; val h = ask(ThreeLines(c)); for (i in c.answer) tapOn("line ${c.name(i)}", ms = 100); pic("g-four-1"); go("Cut", 2200); pic("g-four-2"); assertTrue(last(h).correct)
        val g = ask(ThreeLines(c)); val a = c.answer; for (i in listOf(a[0], a[2], a[1], a[3])) tapOn("line ${c.name(i)}", ms = 100); go("Cut", 2200); pic("g-four-3"); assertFalse(last(g).correct) }

    // ---- proof ----

    @Test fun proveEachWay() { val seen = HashSet<String>(); for (seed in 1..12) { val h = open(Mode.PROVE, seed = seed); val way = when { sees("straight snip") -> "snip"; sees("blue paper") -> "two"; else -> "told" }; if (!seen.add(way)) continue
        when (way) {
            "snip" -> { pic("p-snip-0"); for (n in listOf("4", "4", "7")) { type(n); tapOn("That many") }; pic("p-snip-1"); assertEquals(listOf(true, false, true), h.answers.map { it.correct }); tapOn("Done") }
            "two" -> { pic("p-two-0"); slide("turn", 1f); repeat(4) { tapOn("left", ms = 80) }; repeat(9) { tapOn("down", ms = 80) }; pic("p-two-1"); tapOn("is the most"); pic("p-two-2"); tapOn("No, never"); pic("p-two-3"); assertTrue(last(h).correct); tapOn("Done") }
            else -> { pic("p-told-0"); tapOn("Yes"); pic("p-told-1"); tapOn("Next"); pic("p-told-2"); tapOn("None"); assertEquals(NONE, last(h).bugAnswers[POINTS_DO]); pic("p-told-3"); tapOn("Next"); val b = rule.onNodeWithTagBox("sketch"); val at = { x: Float, y: Float -> Offset(b.left + b.width * x, b.top + b.height * y) }; stroke(listOf(at(0.15f, 0.8f), at(0.5f, 0.62f), at(0.9f, 0.85f), at(0.7f, 0.2f), at(0.3f, 0.3f), at(0.15f, 0.8f))); pic("p-told-4"); tapOn("This is mine"); pic("p-told-5"); assertTrue(last(h).correct); tapOn("Done") } }
        assertTrue(h.done) }; assertEquals(3, seen.size) }

    // ---- a tall phone: the work fills it ----

    /** The highest stretch of bare ground on the screen, in dp. */
    private fun bare(name: String): Int { val b = android.graphics.BitmapFactory.decodeFile(pic(name).path); val ground = b.getPixel(3, 3); var most = 0; var run = 0; val row = IntArray(b.width); for (y in 0 until b.height) { b.getPixels(row, 0, b.width, 0, y, b.width, 1); if (row.all { it == ground }) { run++; most = maxOf(most, run) } else run = 0 }; return most / 2 }
    @Test fun noDeadSpace() { val out = ArrayList<String>(); fun look(name: String) { val d = bare("w-$name"); if (d > 96) out += "$name $d" }
        for (a in G06.info.approaches) { open(Mode.TEACH, a.id, depth = a.depth.first); look(a.id) }; for (b in BUGS) { open(Mode.REPAIR, b); look(b) }; open(Mode.PLAY); look("play"); for (i in 1..12) { open(Mode.PROVE, seed = i); look("prove-$i") }
        val r = Random(3); for (f in listOf(IS_IT, WHAT_BROKE, COUNT_NAME, LETTER_WALK, DRAW_TO_ORDER, THREE_LINES, WORD_TEST)) { ask(Makes.of(f, r, 0.4)); look(f) }; println("SAY bare: $out"); assertTrue("bare ground, dp high: $out", out.isEmpty()) }

    // ---- the short phone, after something has been done ----

    /** A corner of the screen as big as the smallest phone. The words that matter and the buttons must be inside it. */
    private fun short(part: @androidx.compose.runtime.Composable (Stage) -> Unit, mode: Mode, depth: Int = 2, seed: Int = 5): Heard { val h = Heard(); val s = Stage(mode, World(), Random(seed), false, 0.6, { 0.5 }, report = { h.answers += it }, finish = { h.done = true; h.keep = it }, topic = "g06", depth = depth); put { androidx.compose.foundation.layout.Box(Modifier.size(360.dp, 600.dp)) { part(s) } }; return h }
    private fun inside(text: String) { val low = rule.onAllNodes(androidx.compose.ui.test.hasText(text, substring = true)).fetchSemanticsNodes().filter { it.boundsInRoot.height > 0 }; assertTrue("'$text' is below the short screen: ${words()}", low.isNotEmpty() && low.all { it.boundsInRoot.bottom <= 1200 && it.boundsInRoot.height + 1 >= it.size.height }) }
    @Test fun shortWays() {
        short({ G06.Teach(it, "where-stop") }, Mode.TEACH, 1); slide("squeeze", 0.5f); tapOn("Not any more"); pic("s-where-0"); inside("closed + straight"); slide("squeeze", 1f); tapOn("Now turn one"); slide("turn", 0.3f); tapOn("Still one"); pic("s-where-1"); slide("turn", 1f); tapOn("Next"); for (i in 0..20) { if (sees("Now it looks right")) break; slide("level", i / 20f) }; pic("s-where-2"); inside("closed + straight")
        short({ G06.Teach(it, "one-thing-wrong") }, Mode.TEACH); tick(5000); pic("s-twins"); inside("3 sides")
        short({ G06.Teach(it, "fewest-words") }, Mode.TEACH, 3); for (w in listOf("closed", "straight", "3 sides")) tapOn(w); go("Draw", 1900); pic("s-words"); inside("Short lists so far")
        short({ G06.Teach(it, "go-closer") }, Mode.TEACH); go("Next spot"); tapOn("straight"); pic("s-close"); inside("3 sides")
        short({ G06.Teach(it, "draw-three") }, Mode.TEACH, 1); tapOn("Tap three corners instead"); pic("s-draw")
        short({ G06.Teach(it, "by-touch") }, Mode.TEACH, 1, 8); round(); pic("s-first-0"); go("a neat triangle"); pic("s-first-1"); inside("closed + straight")
        short({ G06.Teach(it, "draw-three") }, Mode.TEACH, 2); pic("s-wrong-0"); inside("Nobody can"); tapOn("Nobody can"); pic("s-wrong-1"); inside("What else?")
        short({ G06.Teach(it, "fewest-words") }, Mode.TEACH, 4); inside("3 corners"); go("closed", 2200); go("straight", 2200); pic("s-deep"); inside("Find a short list"); tapOn("Find a short list"); inside("Draw"); inside("Short lists so far")
        val h = short({ G06.Teach(it, "by-touch") }, Mode.TEACH, 2, 8); round(); pic("s-touch-0"); inside("no name"); go("no name"); pic("s-touch-1"); inside("closed + straight"); tapOn("Another cloth"); repeat(7) { if (!sees("Home")) tapOn("Next bit") }; pic("s-touch-4"); inside("None fails"); go("straight", 1300); pic("s-touch-2"); inside("3 sides"); tapOn("Pull one about"); pic("s-touch-3"); inside("closed + straight"); assertFalse(h.done) }
    @Test fun shortAnswers() {
        fun one(p: Problem) = short({ G06.Ask(it, p) }, Mode.ASK)
        one(WhatBroke(tri(50.0, 66.0).spoil(Fault.BENT, Random(1), 0.6))); tapOn("closed"); pic("s-broke"); inside("3 sides"); one(CountName(TEE.sized(100.0), false, "The top of a T-shaped table, from above.")); tapOn("corner place 1"); tapOn("That is all"); pic("s-count"); one(CountName(DART.sized(100.0), true, "A paper plane, from above.")); pic("s-name"); one(IsIt(Makes.probe())); tapOn("shape a"); tapOn("These ones"); pic("s-isit"); one(Makes.lettered(Random(4), 5, 1, Look(tilt = 0.6))); pic("s-letters"); one(DrawToOrder(4, Wish.ONE_IN)); pic("s-order"); one(WordTest(WORD_TESTS.first { verdict(it) == LETS_IN })); pic("s-test"); tapOn("Every triangle"); pic("s-test-2")
        short({ G06.Play(it) }, Mode.PLAY); val ls = ('A'..'H').filter { sees("line $it") }.take(3); for (l in ls) tapOn("line $l", ms = 64); go("Cut", 1900); pic("s-play")
        short({ G06.Repair(it, NEEDS_MATCH) }, Mode.REPAIR); dragOn("point C", steps = 20) { center to center + Offset(60f, -80f) }; tapOn("They match"); pic("s-match"); inside("closed + straight"); short({ G06.Repair(it, NEEDS_FAT) }, Mode.REPAIR); inside("closed + straight"); short({ G06.Repair(it, POINTS_DO) }, Mode.REPAIR); slide("zoom", 0.8f); tapOn("left glass"); pic("s-soft") }
}
