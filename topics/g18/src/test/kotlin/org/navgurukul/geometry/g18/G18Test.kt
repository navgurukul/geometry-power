package org.navgurukul.geometry.g18

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.bench.Heard
import org.navgurukul.geometry.bench.TopicBench
import org.navgurukul.geometry.bench.dragOn
import org.navgurukul.geometry.bench.letGo
import org.navgurukul.geometry.bench.offers
import org.navgurukul.geometry.bench.sees
import org.navgurukul.geometry.bench.tapOn
import org.navgurukul.geometry.bench.twistOn
import org.navgurukul.geometry.bench.type
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.geo.Tilt
import org.navgurukul.geometry.kit.Mode
import kotlin.math.roundToInt

class G18Test : TopicBench(G18) {
    private fun seen(): Seen = rule.onAllNodes(SemanticsMatcher("shows") { it.config.getOrNull(Shown) != null }).fetchSemanticsNodes().let { assertTrue("no scene on screen: ${words()}", it.isNotEmpty()); it.first().config[Shown] as Seen }
    /** A picture, and a check that there are at most two sentences and that they keep to their place. */
    private fun look(name: String) { shoot(name); tick(300); shoot(name); val n = rule.onAllNodes(hasTestTag("words")).fetchSemanticsNodes().firstOrNull() ?: return; val high = n.size.height / 2
        val text = n.children.joinToString(" / ") { c -> c.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text } ?: c.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString() ?: "" }; if (high > if ("hint" in name) 122 else 104) tall += "$name: $high dp for '$text'"
        val count = Regex("[.?!](?=\\s|$)").findAll(text.replace("...", "")).count(); if (count > if ("hint" in name) 4 else 3) tall += "$name: $count sentences in '$text'"; if (count > 2) println("THREE $name: $text"); if (text.split(' ').size > 40) tall += "$name: ${text.split(' ').size} words in '$text'" }
    private val tall = ArrayList<String>()
    @After fun wordsKeepTheirPlace() { assertTrue(tall.joinToString("\n"), tall.isEmpty()) }
    private fun drag(from: Offset, to: Offset, steps: Int = 14, hold: Boolean = false) = dragOn("scene", steps, hold) { from to to }
    private fun touch(p: P) { val o = seen().at(p); dragOn("scene", 1) { o to o + Offset(1f, 0f) } }
    private fun move(a: P, b: P, hold: Boolean = false) { val s = seen(); drag(s.at(a), s.at(b), hold = hold) }

    /** Lamp and horn, pulled and forced. */
    private fun pullTheLamp(x: String, still: Boolean, chalk: Int) { val photo = seen().what as Photo; val l = photo.lamp.unit; val h = photo.horn.unit
        look("$x-20"); if (still) repeat(kotlin.math.abs(chalk - 5)) { tapOn(if (chalk > 5) "Chalk further" else "Chalk nearer", ms = 100) } else { move(h * 5.0, h * chalk.toDouble()) }; look("$x-21"); tapOn("That is my mark"); look("$x-22")
        fun pull() { if (still) repeat(3) { tapOn("Lamp further", ms = 100) } else { move(l * 3.0, l * 4.5, hold = true); shoot("$x-23"); letGo(); move(l * 4.5, l * 6.05) } }
        pull(); tick(500); look("$x-24"); assertEquals("SAME", seen().beat); tapOn("Next", ms = 900); look("$x-25"); pull(); look("$x-26"); assertEquals("BENT", seen().beat); tapOn("2 times for all", ms = 900); look("$x-27"); tapOn("3 more for all", ms = 900); tapOn("2 times for all", ms = 900) }
    private fun stillSpot(h: Heard, x: String, depth: Int, still: Boolean, right: Boolean) { look("$x-01")
        when (depth) { 1 -> { if (still) tapOn("Open it for me", ms = 1600) else { twistOn("scene", grow = 1.15); assertEquals("OPEN", seen().beat); twistOn("scene", grow = 2.0, by = Offset(30f, 20f)) }; look("$x-02"); assertEquals("WHICH", seen().beat); val c = seen().what as P; if (still) tapOn(if (right) "a place with nothing on it" else "the horn") else touch(if (right) c + P(0.4, 0.3) else c + P(if (c.x > 3) -6 else 6, 1)); shoot("$x-03"); tick(1700); look("$x-04"); assertEquals(if (right) "FOUND" else "MISSED", seen().beat); tapOn("Next") }
            2 -> { val g = seen().what as P; if (still) { tapOn("the wheel".takeIf { offers(it) } ?: "the lamp", ms = 300); look("$x-02"); tapOn("Open", ms = 1600) } else { val a = seen().at(if (right) g else P(3.75, 9.0)); twistOn("scene", grow = 2.0, apart = 160f) { a } }; tick(1700); look("$x-03"); assertEquals(if (still || !right) "LEFT" else "STAYED", seen().beat); if (still || !right) { tapOn("Try again", ms = 700); touch(g + P(0.6, -0.4)); look("$x-04"); tapOn("Open", ms = 1500); tick(1700); look("$x-05"); assertTrue(words(), "stayed, and everything" in words()) }; assertEquals("STAYED", seen().beat); tapOn("Next") }
            else -> { val photo = seen().more as Photo; val c = seen().what as P; val now = photo.things.map { Rule.truth(c, it.at, 1.6) }; if (still) { tapOn("the lamp"); look("$x-02"); for (o in listOf("the horn", "the bird", "the tip of the roof")) if ("Two lines" !in words()) tapOn(o); assertTrue(words(), "Two lines" in words()); look("$x-03"); tapOn(if (right) "Where the lines cross" else "The middle of the photo") } else { touch(now[0]); look("$x-02"); for (o in now.drop(1).filter { it far now[0] > 2.5 }) if ("Two lines" !in words()) touch(o); assertTrue(words(), "Two lines" in words()); look("$x-03"); touch(if (right) c else c + P(5, 3)) }; tick(1700); look("$x-04"); tapOn("Next") } }
        pullTheLamp(x, still, if (right) 10 else 8); tapOn(if (depth == 1) "Keep this" else "Next")
        if (depth >= 2) { val l = (seen().what as Photo).lamp.unit; look("$x-30"); if (still) repeat(3) { tapOn("Lamp nearer", ms = 100) } else move(l * 6.0, l * 3.0); look("$x-31"); assertEquals("HALF", seen().beat); tapOn("Next", ms = 900); look("$x-32"); repeat(if (right) 2 else 1) { tapOn("A smaller number", ms = 100) }; if (!right) repeat(2) { tapOn("A bigger number", ms = 100) }; tapOn("Try it", ms = 1000); if (!still && !right) assertTrue("the number can change while it is tried", !offers("A bigger number")); shoot("$x-33"); tick(1500); look("$x-34"); tapOn(if (depth == 2) "Keep this" else "Next") }
        if (depth >= 3) { look("$x-40"); if (still) tapOn("the other lamp") else touch(P(9, 6)); look("$x-41"); tapOn("Open ×2", ms = 500); shoot("$x-42"); tick(1000); look("$x-43"); val c = seen().what as P; if (still) tapOn("Slide it for me", ms = 700) else { val s = seen(); val a = s.at(P(4, 4)); drag(a, a + (s.at(c) - s.at(P.O))) }; tick(600); look("$x-44"); assertEquals("FITS", seen().beat); tapOn("Keep this") }
        assertTrue(words(), h.done) }
    @Test fun m_stillSpot() { for ((seed, still) in listOf(3 to false, 4 to true)) for (depth in 1..3) { val right = (seed + depth) % 2 == 0; val h = open(Mode.TEACH, "still-spot", seed = seed + depth, still = still, depth = depth); stillSpot(h, "still$depth${if (still) "s" else ""}", depth, still, right); println("SAY still$depth ${h.answers.map { it.family + ":" + it.given + "/" + it.rightAnswer + it.bugAnswers.filterValues { b -> b == it.given }.keys }}") } }
    private fun tailors(h: Heard, x: String, still: Boolean, adds: Boolean) {
        fun cut(q: Quilt, i: Int, add: Boolean) { val (w, t) = if (add) q.adding(i) else q.times(i); val now = seen().what as Pair<*, *>; val w0 = now.first as org.navgurukul.geometry.core.math.Rat; val h0 = now.second as org.navgurukul.geometry.core.math.Rat
            if (still) { fun press(d: org.navgurukul.geometry.core.math.Rat, a: String, b: String) { val n = (d.toDouble() * 2).toInt(); repeat(kotlin.math.abs(n)) { tapOn(if (n > 0) a else b, ms = 60) } }; if (i > 0) press(w - w0, "Wider", "Narrower"); press(t - h0, "Taller", "Shorter") } else { val s = seen(); drag(s.at(P(w0.toDouble(), h0.toDouble())), s.at(P(w.toDouble(), t.toDouble()))) }
            assertEquals(w to t, seen().what) }
        val q = seen().more as Quilt; for (i in 0..3) { look("$x-1$i"); cut(q, i, adds); look("$x-1${i}b"); tapOn(if (i < 3) "Cut it" else "Cut and sew") }
        look("$x-20"); tapOn("Sew them", ms = 1300); tick(700); look("$x-21")
        if (adds) { assertEquals("PUCKER", seen().beat); tapOn("Cut the strip"); look("$x-22"); cut(q, 0, false); tapOn("Cut and sew"); tapOn("Sew them", ms = 1900); look("$x-23"); tapOn("Cut them again"); tapOn("Cut it"); for (i in 1..3) { cut(q, i, false); tapOn(if (i < 3) "Cut it" else "Cut and sew") }; tapOn("Sew them", ms = 1900); look("$x-24") }
        assertEquals("FLAT", seen().beat); tapOn("Next"); look("$x-30"); val k = seen().what as org.navgurukul.geometry.core.math.Rat; @Suppress("UNCHECKED_CAST") val at = (seen().more as List<org.navgurukul.geometry.core.math.Rat>).indexOf(k) - 2; repeat(kotlin.math.abs(at)) { tapOn(if (at > 0) "A bigger number" else "A smaller number", ms = 60) }; if (adds) { tapOn("A bigger number"); tapOn("Tell them", ms = 1300); look("$x-31"); tapOn("A smaller number") } else if (at == 0) { tapOn("A bigger number"); tapOn("A smaller number") }
        tapOn("Tell them", ms = 1300); look("$x-32"); tapOn("Keep this"); assertTrue(words(), h.done) }
    @Test fun m_fourTailors() { for ((seed, still, adds) in listOf(Triple(3, false, true), Triple(4, true, false), Triple(9, false, false))) { val h = open(Mode.TEACH, "four-tailors", seed = seed, still = still, depth = 2); tailors(h, "quilt$seed", still, adds); println("SAY quilt$seed ${h.answers.map { it.family + ":" + it.given + "/" + it.rightAnswer + it.bugAnswers.filterValues { b -> b == it.given }.keys }}") } }

    private fun said(h: Heard) = h.answers.map { it.family + ":" + it.given + "/" + it.rightAnswer + it.bugAnswers.filterValues { b -> b == it.given }.keys }
    @Suppress("UNCHECKED_CAST") private fun more() = seen().more as List<Any>
    private fun road(h: Heard, x: String, depth: Int, still: Boolean, right: Boolean) { val n = if (depth >= 3) 1 else 3
        for (i in 0 until n) { look("$x-$i-1"); val ella = depth < 3 && i == 0; val r = seen().what as Road
            if (ella) { tapOn("Lay the thread", ms = 900); shoot("$x-$i-2"); tick(1400) } else if (still) { while (offers("To the next bend")) tapOn("To the next bend", ms = 700); assertEquals("ROAD-PULL", seen().beat) } else { val from = ((more()[0] as Double) * r.n).toInt(); val ps = r.thread(); val s = seen(); val c = rule.onNodeWithTag("scene").fetchSemanticsNode().positionInRoot
                rule.onRoot().performTouchInput { down(s.at(ps[from]) + c) }; tick(16); for (j in from..r.n step 2) { rule.onRoot().performTouchInput { moveTo(s.at(ps[j]) + c) }; tick(16); if (j == r.n / 2 / 2 * 2) shoot("$x-$i-2") }; rule.onRoot().performTouchInput { moveTo(s.at(ps.last()) + c) }; tick(16); rule.onRoot().performTouchInput { up() }; tick(300); assertEquals("ROAD-PULL", seen().beat) }
            look("$x-$i-3"); if (still || ella) tapOn("Pull it straight", ms = 1700) else { val a = seen().at(P(4, 5)); drag(a, a + Offset(0f, 240f), hold = true); assertTrue("the thread follows the finger", more()[1] as Double in 0.05..0.59); shoot("$x-$i-4"); letGo(); tick(900) }; assertEquals("pulled past the middle, it goes straight by itself", "ROAD-BARS", seen().beat)
            look("$x-$i-5"); while (offers("One more bar")) tapOn("One more bar", ms = 200); look("$x-$i-6"); val truth = more()[3] as Int; if (ella) rule.onAllNodes(androidx.compose.ui.test.hasText("km = $truth km", substring = true) and androidx.compose.ui.test.hasClickAction())[0].performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick).also { tick(500) } else if (right) tapOn("$truth km") else { val w = Regex("\\d+ km").findAll(words()).map { it.value }.last { it != "$truth km" }; tapOn(w) }
            look("$x-$i-7"); tapOn("Next") }
        look("$x-81"); tapOn(words().split(" | ").first { it.startsWith("Zoom ×") }, ms = 700); shoot("$x-82"); tick(1000); look("$x-83"); tapOn(words().split(" | ").first { it.startsWith(if (right) "No, still" else "Yes, ") }); look("$x-84"); tapOn("Next"); look("$x-85"); val now = more()[3] as org.navgurukul.geometry.core.math.Rat; val picks = words().split(" | ").filter { it.endsWith(" km") && it.length < 9 }; tapOn(if (right) "${num(now)} km" else picks.last { it != "${num(now)} km" }); look("$x-86")
        if (depth < 3) tapOn("Keep this") else { tapOn("Next"); look("$x-87"); val k = (seen().what as List<*>)[1] as org.navgurukul.geometry.core.math.Rat; val flag = more()[1] as Int; val to = flag * k.toDouble() + if (right) 0.0 else 1.5; if (still) repeat((to * 2).roundToInt()) { tapOn("Flag on", ms = 50) } else { val s = seen(); val o = (s.what as List<*>)[0] as P; drag(s.at(o), s.at(o + P(to, 0.0))) }; look("$x-88"); tapOn("Here"); look("$x-89"); tapOn("Keep this") }
        assertTrue(words(), h.done) }
    @Test fun m_threadRoad() { for ((seed, still) in listOf(3 to false, 4 to true)) for (depth in 2..3) { val right = (seed + depth) % 2 == 0; val h = open(Mode.TEACH, "thread-road", seed = seed + depth, still = still, depth = depth); road(h, "road$depth${if (still) "s" else ""}", depth, still, right); println("SAY road$depth ${said(h)}") } }

    private fun lean(h: Heard, x: String, depth: Int, still: Boolean, held: MutableState<Tilt?>? = null) { look("$x-01"); val truth = seen().what as Double
        if (held != null) { tapOn("It is straight"); look("$x-02"); held.value = Tilt(0.0, 80.0 - truth); tick(300) } else if (still) repeat((truth / 3).roundToInt()) { tapOn("Lean it more", ms = 50) } else { val a = seen().more as androidx.compose.ui.geometry.Size; if (depth >= 2) drag(Offset(a.width * 0.85f, a.height / 2), Offset(a.width * 0.5f, a.height / 2)) else drag(Offset(a.width / 2, a.height * 0.15f), Offset(a.width / 2, a.height * 0.5f)) }
        look("$x-03"); tapOn("Now she looks right", ms = 900); look("$x-04"); tapOn("Mend the drawing")
        if (depth < 2) { look("$x-10"); val a = seen().more as androidx.compose.ui.geometry.Size; fun wh() = seen().what as List<*>
            if (still) { tapOn("Wider"); tapOn("She looks right"); look("$x-11"); while ((wh()[1] as Double) / (wh()[0] as Double) > 1.27) tapOn("Shorter", ms = 60) } else { drag(Offset(a.width * 0.8f, a.height * 0.6f), Offset(a.width * 0.83f, a.height * 0.6f)); tapOn("She looks right"); look("$x-11"); while ((wh()[1] as Double) / (wh()[0] as Double) > 1.29) drag(Offset(a.width * 0.8f, a.height * 0.6f), Offset(a.width * 0.81f, a.height * 0.6f), steps = 3) }
            look("$x-12"); tapOn("She looks right", ms = 700); look("$x-13"); assertEquals("GOOD", seen().beat); tapOn("Next") }
        else { look("$x-10"); if (!still) { tapOn("width + 5", ms = 1100); look("$x-11") }; tapOn("height × ⅔", ms = 1100); look("$x-12"); tapOn("width × 1½", ms = 1100); look("$x-13"); tapOn("Next") }
        look("$x-20"); if (still) repeat(12) { tapOn("Lean it more", ms = 50) } else { val a = seen().more as androidx.compose.ui.geometry.Size; drag(Offset(a.width / 2, 40f), Offset(a.width / 2, a.height * 0.4f)); look("$x-21"); drag(Offset(a.width / 2, a.height * 0.4f), Offset(a.width / 2, a.height * 0.75f)) }; look("$x-22"); tapOn("Keep this"); assertTrue(words(), h.done) }
    @Test fun m_leanBack() { for ((seed, still) in listOf(3 to false, 4 to true)) for (depth in 1..2) { val h = open(Mode.TEACH, "lean-back", seed = seed + depth, still = still, depth = depth); lean(h, "lean$depth${if (still) "s" else ""}", depth, still); println("SAY lean$depth ${said(h)} ${h.estimates}") }
        val held = mutableStateOf<Tilt?>(Tilt(0.0, 80.0)); val h = open(Mode.TEACH, "lean-back", seed = 5, depth = 1, tilting = held); lean(h, "lean-held", 1, false, held); assertTrue(h.estimates[0].let { kotlin.math.abs(it.second - it.third) < 0.1 }) }

    private fun tiles(h: Heard, x: String, depth: Int, still: Boolean, right: Boolean) { if (depth >= 4) { look("$x-00"); repeat(if (right) 7 else 4) { tapOn("More", ms = 60) }; look("$x-00b"); tapOn("Now let us lay them"); assertEquals("a guess is no answer", 0, h.answers.size) }
        fun lay(name: String) { look("$name-1"); var k = 0; while (seen().beat == "LAY") { if (offers("Lay a tile")) { tapOn("Lay a tile", ms = 400); continue }; @Suppress("UNCHECKED_CAST") val put = what()[0] as List<Cell>; @Suppress("UNCHECKED_CAST") val cells = what()[1] as List<Cell>; val c = cells.first { it !in put }; val up = what()[3] as Boolean; k++
                if (k == 2 && !still) { val l = (seen().more as Lay); move(what()[2] as P, org.navgurukul.geometry.core.geo.centroid(cells.first { it !in put && it.up != up }.corners(l.u, l.v))); look("$name-wrong") }
                if (c.up != up) { if (still) tapOn("Turn it half round") else touch(what()[2] as P); tick(400); if (k < 9) look("$name-turned") }; val l = seen().more as Lay; if (still) tapOn("Put it down") else { val m = org.navgurukul.geometry.core.geo.centroid(c.corners(l.u, l.v)); if (k == 1) { move(what()[2] as P, m + P(0.2, 0.1), hold = true); shoot("$name-hold"); letGo() } else move(what()[2] as P, m) }; tick(400) }; look("$name-9"); tapOn("Next") }
        lay("$x-a"); look("$x-20"); tapOn(if (right) "3" else "4"); look("$x-21"); tapOn("Look closer", ms = 900); look("$x-22"); if (still) for (i in 1..3) tapOn("Corner $i at the spot") else for (p in more1()) { touch(p); shoot("$x-23") }; look("$x-24"); assertEquals("HALF", seen().beat); tapOn("Next", ms = 900); look("$x-25"); tapOn(if (right) "Parallel to AB" else "It opens wider than AB"); look("$x-26"); tapOn("Next")
        lay("$x-b"); look("$x-40"); tapOn("Smaller tiles"); tapOn("Smaller tiles"); look("$x-41"); tapOn("Bigger tiles"); look("$x-42"); tapOn("Fill it", ms = 700); shoot("$x-43"); tick(1100); look("$x-44"); tapOn(if (right) "3 ÷ 2" else "3 − 2"); look("$x-45"); tapOn("Keep this"); assertTrue(words(), h.done) }
    @Suppress("UNCHECKED_CAST") private fun what() = seen().what as List<Any>
    @Suppress("UNCHECKED_CAST") private fun more1() = seen().what as List<P>
    @Test fun m_nineTiles() { for ((seed, still) in listOf(3 to false, 4 to true)) for (depth in 3..4) { val right = (seed + depth) % 2 == 0; val h = open(Mode.TEACH, "nine-tiles", seed = seed + depth, still = still, depth = depth); tiles(h, "tiles$depth${if (still) "s" else ""}", depth, still, right); println("SAY tiles$depth ${said(h)}") } }

    /** Gives this answer to the question on screen, as a finger would. */
    private fun answer(q: Quest, text: String) { when (q) { is GrowSpot, is FindNail -> { val (x, y) = text.trim('(', ')').split(", ").map { org.navgurukul.geometry.core.geo.Exact.parse(it)!!.toDouble() }; touch(P(x, y)); tapOn(if (q is GrowSpot) "It lands here" else "The nail was here", ms = 1500) }
        is SameOrSpoilt -> tapOn(if (text == SameOrSpoilt.TRUE) "Yes, a true copy" else "No, it is spoilt", ms = 1500); is WhatKeeps -> tapOn(text, ms = 1300)
        else -> { type(if (text.all { it in "0123456789./½⅓⅔¼¾" }) text else org.navgurukul.geometry.core.geo.Exact.parse(text)!!.rational!!.let { "${it.n}/${it.d}" }); tapOn("Check", ms = 2300) } } }
    @Test fun m_asks() { val r = kotlin.random.Random(5); val w = org.navgurukul.geometry.core.learn.World(); val all = ArrayList<Quest>(); val fams = listOf("grow-spot", "other-side", "name-number", "find-nail", "same-or-spoilt", "map-way", "two-zooms", "what-keeps")
        for (f in fams) { val made = List(60) { Make.of(f, r, w) }; val bugs = made.flatMap { it.bugAnswers.keys }.toSet(); for (b in bugs) all += made.first { b in it.bugAnswers && it !in all }; all += made.last(); all += made[30] }
        for ((i, q) in all.withIndex()) { val still = i % 5 == 4; val bug = q.bugAnswers.entries.elementAtOrNull(i % maxOf(1, q.bugAnswers.size)); val wrong = if (i % 4 == 3) null else bug; val h = open(Mode.ASK, problem = q, seed = i + 1, still = still, depth = 1 + i % 4); val x = "ask-${q.family}-$i"; look("$x-1"); if (i % 3 == 0) { var k = 0; while (offers("Hint")) { tapOn("Hint", ms = 900); look("$x-hint${++k}") }; assertEquals(q.hints.size, k) }
            // A claim can be tried out before it is judged, and trying is no answer.
            if (q is WhatKeeps) { assertEquals(q.picture || i % 3 == 0, offers("×½")); if (offers("×½")) { val was = seen().more as P; move(was, P(5.1, 5.3)); assertTrue((seen().more as P) far was > 1); tapOn("×½", ms = 700); look("$x-try"); tapOn("×1½", ms = 700); assertEquals(0, h.answers.size) } }
            answer(q, wrong?.value ?: q.answer); look("$x-2"); assertEquals(1, h.answers.size); val a = h.answers[0]; assertEquals(q.answer, a.rightAnswer); assertEquals("${q.family}: ${a.given}", wrong == null, a.correct); if (wrong != null) assertEquals(wrong.value, a.given); tapOn("Next"); assertTrue(h.done) } }

    private fun board() = seen().what as Board
    private fun press(b: Board, d: P, k: org.navgurukul.geometry.core.math.Rat, still: Boolean, x: String = "") { if (b.cards.size > 1 && offers(times(k))) tapOn(times(k), ms = 100); if (still) { tapOn("Pin left", ms = 60); val now = (what4()[1] as P); val by = d - now; repeat(kotlin.math.abs(by.x).toInt()) { tapOn(if (by.x > 0) "Pin right" else "Pin left", ms = 30) }; repeat(kotlin.math.abs(by.y).toInt()) { tapOn(if (by.y > 0) "Pin up" else "Pin down", ms = 30) } } else touch(d); if (x.isNotEmpty()) look("$x-pin"); tapOn("Press", ms = 600); if (x.isNotEmpty()) shoot("$x-go"); tick(800) }
    @Suppress("UNCHECKED_CAST") private fun what4() = seen().more as List<Any>
    private fun square(b: Board, x: String, still: Boolean) { tapOn(times(b.key[0].second)); look("$x-sq1"); tapOn("Keep it"); look("$x-sq2"); val d = b.key[0].first; if (still) { val now = what4()[3] as P; val by = d - now; repeat(kotlin.math.abs(by.x).toInt()) { tapOn(if (by.x > 0) "Square right" else "Square left", ms = 30) }; repeat(kotlin.math.abs(by.y).toInt()) { tapOn(if (by.y > 0) "Square up" else "Square down", ms = 30) } } else { val f = Frame.ALL.press(d, b.key[0].second); val m = f.lo + P(f.w / 2, f.w / 2); move(P(6, 6), m) }; look("$x-sq3"); tapOn("Keep it"); assertEquals("AIM", seen().beat) }
    /** Won at every level, lost first, and shown the way. */
    @Test fun m_game() { for ((i, v) in listOf(0.1, 0.4, 0.5, 0.7, 0.85, 0.95).withIndex()) for (still in listOf(false, true)) { val x = "game${i + 1}${if (still) "s" else ""}"; val h = open(Mode.PLAY, level = v, seed = 5 + i, still = still); look("$x-1"); val b = board(); assertEquals(i + 1, b.level)
        if (b.level == 4) square(b, x, still)
        if (!still && b.level == 6) { val a = b.family[3]; val shut = P(if (a.x > 12) 12 else 0, if (a.y > 12) 12 else 0); press(b, shut, HALF, false); look("$x-out"); assertEquals("MISS", seen().beat); assertTrue(words(), "Aunt is not in the photo yet" in words()); tapOn("Back", ms = 900); look("$x-again"); assertEquals(null, what4()[1]) }
        if (!still) { val m = P(b.middle.x.roundToInt(), b.middle.y.roundToInt()); press(b, if (b.level == 6) b.key[0].first else m, b.key[0].second, false, x); if (b.presses == 2) { look("$x-2"); press(b, if (b.level == 5) m else P(0, 0), b.key[1].second, false) }; if (seen().beat == "MISS") { look("$x-miss"); tapOn("Back", ms = 900); look("$x-back") } }
        if (still && b.level == 3) { repeat(3) { press(b, P(0, 0), b.key[0].second, true); tapOn("Back", ms = 700) }; tapOn("Show me"); look("$x-show"); assertEquals("SHOW", seen().beat); tapOn("Press", ms = 1500); look("$x-shown"); assertEquals("WIN", seen().beat); tapOn("Next photo", ms = 900); assertEquals(3, board().level); tapOn(times(board().key[0].second)); press(board(), board().key[0].first, board().key[0].second, true) }
        else for ((j, k) in b.key.withIndex()) press(b, k.first, k.second, still, if (still) "$x-w$j" else "")
        look("$x-win"); assertEquals("WIN", seen().beat); assertTrue(h.answers[0].family == "find-nail"); if (!still) { assertTrue(!h.answers[0].correct); assertTrue("what was given is the true answer", h.answers[0].given != h.answers[0].rightAnswer) }; if (still) assertEquals(b.level != 3, h.answers[0].correct); if (still) { tapOn("Next photo", ms = 900); look("$x-next"); assertEquals(if (b.level == 3) 4 else minOf(6, b.level + 1), board().level) } else { tapOn("Stop here"); assertTrue(h.done); assertTrue(h.keep != null) } } }

    /** What each repair lets the hands do, first the wrong way (or straight to the right one), up to its question. */
    private fun breakIt(bug: String, x: String, still: Boolean, wrong: Boolean) { look("$x-1"); fun n(name: String, times: Int) = repeat(times) { tapOn(name, ms = 40) }
        when (bug) {
            Bug.ADD -> { repeat(3) { tapOn("+2 and +2", ms = 850); look("$x-2$it") }; assertEquals("BOX", seen().beat); tapOn("Make it a bus"); look("$x-3"); assertTrue("nothing was mended yet", !offers("Now it is the bus")); tapOn("Roof lower"); if (wrong) { tapOn("Now it is the bus"); look("$x-4"); assertEquals("OFF", seen().beat) }; if (still) n("Roof lower", 3) else move(P(6, 7), P(6, 4)); look("$x-5"); tapOn("Now it is the bus"); assertEquals("SAME", seen().beat) }
            Bug.ONE -> { if (still) n("Wider", 4) else { move(P(10, 3.2), P(15, 3.2), hold = true); shoot("$x-2"); letGo(); move(P(15, 3.2), P(20.2, 3.2)) }; look("$x-3"); assertEquals("EGG", seen().beat); if (still) n("Higher", 4) else move(P(10, 6.5), P(10, 13.2)) }
            Bug.SHAPE -> { if (still) { tapOn("Flag right", ms = 60); n(if (wrong) "Flag left" else "Flag left", if (wrong) 0 else 3) } else touch(P(if (wrong) 6 else 3, 0)); look("$x-2"); tapOn("It lies here"); look("$x-3"); tapOn("Now 3 times"); n("Lay a thread", if (wrong) 4 else 3); tick(500); look("$x-4"); tapOn("3 times as far"); if (wrong) { look("$x-5"); assertEquals("OVER", seen().beat); tapOn("Take a thread away"); tapOn("3 times as far") }; assertEquals("DONE", seen().beat); tick(1000) }
            Bug.HOME -> { tapOn("Double every number", ms = 700); shoot("$x-2"); tick(1000); look("$x-3"); tapOn("Put them back", ms = 1000); if (wrong) { touch(P(10, 6)); look("$x-4"); tapOn("It lands here"); look("$x-5") }; if (still && !wrong) { tapOn("Pin right", ms = 40); tapOn("Pin right", ms = 40); tapOn("Pin down", ms = 40) } else touch(P(8, 5)); tapOn("It lands here", ms = 1100); assertEquals("DONE", seen().beat) }
            Bug.MIDDLE -> { touch(if (wrong) P(6, 6) else KITE_AT); look("$x-2"); tapOn("It will be here", ms = 600); shoot("$x-3"); tick(900); look("$x-4"); tapOn("Let me press", ms = 700); look("$x-5"); if (still) tapOn("Press the boat", ms = 1400) else { touch(P(1, 1)); tick(1400) }; look("$x-6") }
            Bug.CORNERS -> { val c = what() ; for (i in 0..2) { if (still) tapOn(listOf("Left corner", "Right corner", "Top corner")[i], ms = 600) else { val now = seen().more as P; move(now, c[i] as P) }; tick(500); look("$x-2$i") }; assertEquals("DONE", seen().beat) }
            Bug.BACK -> for (i in 0..1) { val end = seen().what as Int; if (still) { tapOn("Mark right", ms = 60); n(if (end < 12) "Mark left" else "Mark right", kotlin.math.abs(end - 12) - if (wrong) 1 else 0) } else touch(P(if (wrong) (if (i == 0) 18 else 8) else end, 0)); look("$x-${i}2"); tapOn("It ends here", ms = 1500); look("$x-${i}3"); tapOn(words().split(" | ").first { it.startsWith("Take ") }, ms = 500); shoot("$x-${i}4"); tick(900); look("$x-${i}5"); if (i == 0) tapOn("One more") }
            else -> { n("More steps", if (wrong) 4 else 5); look("$x-2"); tapOn("Zoom ×2", ms = 1200); look("$x-3"); tapOn("Zoom ×3", ms = 700); shoot("$x-4"); tick(1200) } }
        look("$x-8"); tapOn("Next") }
    private val KITE_AT = P(10.6, 10.35)
    @Test fun m_repairs() { for ((i, bug) in Bug.ALL.withIndex()) for (still in listOf(false, true)) { val wrong = !still; val x = "mend-$bug${if (still) "-s" else ""}"; val h = open(Mode.REPAIR, bug, suspect = bug, seed = 11 + i, still = still); breakIt(bug, x, still, wrong); assertEquals(words(), 0, h.answers.size)
        val q = seen().what as Quest; look("$x-9"); assertTrue("$bug cannot show in ${q.family}", bug in q.bugAnswers); answer(q, if (wrong) q.bugAnswers.getValue(bug) else q.answer); assertEquals(!wrong, h.answers[0].correct); tapOn("Next")
        if (wrong) { assertTrue(!h.done); val q2 = seen().what as Quest; answer(q2, q2.answer); assertTrue(h.answers[1].correct); tapOn("Next") }; assertTrue(h.done); assertTrue(h.keep != null) } }

    @Test fun m_prove() { val met = HashSet<String>(); for (seed in 1..24) { val still = seed % 3 == 0; val h = open(Mode.PROVE, seed = seed, still = still, depth = 3); val kind = seen().beat; val right = "$kind right" !in met; if (!right && "$kind wrong" in met) continue; met += "$kind ${if (right) "right" else "wrong"}"; val x = "prove-${kind.lowercase()}-${if (right) "right" else "wrong"}"; look("$x-1")
        when (kind) { "COPIER" -> { val k = seen().what as org.navgurukul.geometry.core.math.Rat; val v = if (right) k else 2.r - 1.r / k; val w = if (v.sign > 0) v else 1.r; type(num(w * 100.r).let { if (it.all { c -> c in "0123456789" }) it else "${(w * 100.r).n}/${(w * 100.r).d}" }); look("$x-2"); tapOn("Copy it", ms = 1600) }
            "MAP" -> { val f = seen().what as P; if (still) { tapOn("Pin left", ms = 40); tapOn("Pin right", ms = 40) }; touch(if (right) f + P(0.2, -0.1) else P(6, 6)); look("$x-2"); if (right || !still) tapOn("This one", ms = 1000) else tapOn("No such place", ms = 1000); shoot("$x-3"); tick(1900) }
            else -> { val (a, b) = (seen().what as Pair<*, *>).let { it.first as Int to it.second as Int }; tapOn(if (right) "No, another shape" else "Yes, the same shape", ms = 1100); look("$x-2"); tapOn("And for which photo?"); look("$x-3"); if (!right) { tapOn("Corner right"); tapOn("Now they match"); look("$x-4"); repeat(b - a) { tapOn("Corner down", ms = 40) }; tapOn("Corner left", ms = 40) } else move(P(a, b), P(12, 12)); look("$x-5"); tapOn("Now they match"); assertEquals("SQUARE", seen().beat) } }
        look("$x-9"); assertEquals(kind, right, h.answers[0].correct); tapOn("Next"); assertTrue(h.done); println("SAY $x ${said(h)}") }; assertEquals(met.toString(), 6, met.size) }

    private fun walk(id: String, play: (h: Heard, x: String, depth: Int, still: Boolean) -> Unit): Pair<String, (Heard) -> Unit> = id to { h -> play(h, "walk-$id-${h.depth}${if (h.still) "s" else ""}", h.depth, h.still) }

    /** Who the rules call outside must not show, and who they call whole must not be cut: no head is drawn further out than the rules reckon, nor much less far. */
    @Test fun m_headsReachAsFarAsTheRulesSay() { val n = 400; val size = 150f; val far = (size * HEAD / DRAWN).toFloat(); val path = Path()
        for (i in 0..10) { val map = ImageBitmap(n, n); CanvasDrawScope().draw(Density(2f), LayoutDirection.Ltr, Canvas(map), Size(n.toFloat(), n.toFloat())) { if (i < 5) ours(center, size, i) else stranger(path, center, size, i - 5) }
            val px = map.toPixelMap(); var out = 0f; for (x in 0 until n) for (y in 0 until n) if (px[x, y].alpha > 0.1f) out = maxOf(out, kotlin.math.abs(x + 0.5f - n / 2), kotlin.math.abs(y + 0.5f - n / 2)); assertTrue("head $i reaches $out, but $far is the most", out <= far + 0.6f); assertTrue("head $i reaches only $out of $far", out > 0.9f * far) } }
    override val walks = mapOf(walk("still-spot") { h, x, d, s -> stillSpot(h, x, d, s, true) }, walk("four-tailors") { h, x, _, s -> tailors(h, x, s, !s) }, walk("thread-road") { h, x, d, s -> road(h, x, d, s, s) }, walk("lean-back") { h, x, d, s -> lean(h, x, d, s) }, walk("nine-tiles") { h, x, d, s -> tiles(h, x, d, s, !s) })
}
