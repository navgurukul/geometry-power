package org.navgurukul.geometry.g07

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.bench.Heard
import org.navgurukul.geometry.bench.TopicBench
import org.navgurukul.geometry.bench.dragOn
import org.navgurukul.geometry.bench.has
import org.navgurukul.geometry.bench.letGo
import org.junit.Assert.fail
import org.navgurukul.geometry.core.geo.flip
import org.navgurukul.geometry.bench.offers
import org.navgurukul.geometry.bench.roundOn
import org.navgurukul.geometry.bench.sees
import org.navgurukul.geometry.bench.tapOn
import org.navgurukul.geometry.core.learn.Evidence
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.regular
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Mode
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.LocalTilt
import org.navgurukul.geometry.kit.geo.Tilt
import org.robolectric.annotation.Config
import kotlin.random.Random

/** Plays every way in, every repair, the game, Ask and Prove to the end, with fingers and with taps. */
class G07Test : TopicBench(G07) {
    private fun see(vararg t: String) = t.forEach { assertTrue("'$it' is not on screen: ${words()}", sees(it)) }
    private fun last(h: Heard) = h.answers.last()
    /** A picture, with at most two sentences on it. */
    private fun snap(name: String) = shoot(name).also { long(name); val n = Regex("[.?!](?=[\"'”]?(\\s|$))").findAll(words()).count(); assertTrue("$name says $n sentences at once: ${words()}", n <= 2) }
    /** The words above the work: at most two lines, and one line under them, with letters of the usual size. */
    private fun long(name: String) { val top = rule.onAllNodes(androidx.compose.ui.test.hasTestTag("words"), useUnmergedTree = true).fetchSemanticsNodes().firstOrNull() ?: return; if (font > 1.05f) return
        fun look(n: androidx.compose.ui.semantics.SemanticsNode) { n.config.getOrNull(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult)?.let { a -> val out = ArrayList<androidx.compose.ui.text.TextLayoutResult>(); rule.runOnUiThread { a.action?.invoke(out) }; out.firstOrNull()?.let { t -> val most = if (t.layoutInput.style.fontSize.value > 17.5f) 2 else 1; if (t.lineCount > most) lengthy += "$name: ${t.lineCount} lines: ${t.layoutInput.text.text}" } }; n.children.forEach(::look) }
        look(top) }
    private val lengthy = LinkedHashSet<String>()
    @org.junit.After fun captionsAreShort() { lengthy.forEach { println("LONG $it") }; assertTrue(lengthy.joinToString("\n"), lengthy.isEmpty()) }
    private fun said() = rule.onAllNodes(SemanticsMatcher("named") { it.config.getOrNull(SemanticsProperties.ContentDescription) != null }).fetchSemanticsNodes().map { it.config[SemanticsProperties.ContentDescription].joinToString() }
    private fun at(name: String): Offset = rule.onAllNodes(SemanticsMatcher("named $name") { n -> n.config.getOrNull(SemanticsProperties.ContentDescription)?.any { it.startsWith(name) } == true }).fetchSemanticsNodes().first().let { it.positionInRoot + Offset(it.size.width / 2f, it.size.height / 2f) }
    private fun tapAt(o: Offset, ms: Long = 400) { rule.onRoot().performTouchInput { down(o); up() }; tick(ms) }
    private fun stroke(ps: List<Offset>) { rule.onRoot().performTouchInput { down(ps[0]) }; for (p in ps.drop(1)) { rule.onRoot().performTouchInput { moveTo(p) }; tick(16) }; letGo() }
    /** Opens one problem as Ask does. */
    private fun ask(p: Problem, still: Boolean = false): Heard { val h = Heard(); val s = Stage(Mode.ASK, World(), Random(5), still, 0.6, { 0.5 }, report = { h.answers += it }, finish = { h.done = true; h.keep = it }, topic = "g07"); heardNow = h; put { CompositionLocalProvider(org.navgurukul.geometry.kit.LocalStill provides still) { G07.Ask(s, p) } }; return h }

    // ---- a question at the end of anything: answered carelessly once to hear the truth, then again as it should be ----

    private fun careless(h: Heard) { val n = h.answers.size; when {
        has("rim") -> { tapOn("line 1"); tapOn("line 2"); tapOn("All 2 lines", ms = 1500) }
        has("strip") -> { repeat(9) { tapOn("one more", ms = 40) }; tapOn("So many", ms = 4600) }
        has("corners") -> tapOn("corner ", ms = 1800)
        has("open") -> { for (p in listOf("-0.25, -0.25", "-0.75, 0.5", "0.25, -0.75")) tapOn("place $p", ms = 60); tapOn(if (sees("4 holes")) "4 holes" else "3 holes", ms = 3000) }
        has("cloth") -> { for (y in 4 downTo 0) if (sees("spot 4, $y")) tapOn("spot 4, $y", ms = 60); tapOn("Fold it", ms = 1500) }
        has("card") -> { val free = said().first { it.startsWith("Holes at") }; tapOn("cell " + listOf("A1", "B1", "A2", "C3").first { it !in free }); tapOn("Open the gate", ms = 6000); if (sees("Show me one")) tapOn("Show me one") }
        has("floor") -> { tapOn("thread 1"); tapOn("thread 2"); tapOn("These 2", ms = 1200) }
        has("tailgate") -> { tapOn("plank "); tapOn(if (sees("Fold them")) "Fold them" else "Half turn", ms = 2200) }
        else -> { tapOn("1"); tapOn("Only these") } }; assertEquals("one answer", n + 1, h.answers.size) }
    /** What has to be tapped to be right, read off the screen after an answer. */
    private fun truth(e: Evidence): List<String> { val d = said(); return when {
        has("rim") -> d.filter { it.startsWith("fold line ") }.map { it.removePrefix("fold ") }.let { if (it.isEmpty()) listOf("No line folds it") else it + (if (it.size == 1) "Just this line" else "All ${it.size} lines") }
        has("strip") || has("hole") -> List(e.rightAnswer!!.toInt()) { "one more" } + "So many"
        has("corners") -> listOf("corner ${e.rightAnswer}")
        has("open") -> d.first { "Holes at" in it }.substringAfter("Holes at ").split("; ").map { "place $it" }.let { it + (if (it.size == 1) "1 hole" else "${it.size} holes") }
        has("cloth") -> e.rightAnswer!!.split(" ").map { "spot " + it.drop(1).dropLast(1).replace(",", ", ") } + "Fold it"
        has("card") -> d.first { "Rings at" in it }.substringAfter("Rings at ").split(", ").map { "cell $it" } + "Open the gate"
        has("floor") -> (1..4).filter { i -> d.any { it == "thread $i, works" } }.map { "thread $it" }.let { if (it.isEmpty()) listOf("Not one works") else it + (if (it.size == 1) "Only this one" else "These ${it.size}") }
        has("tailgate") -> e.rightAnswer!!.split(" ").map { "plank $it" } + (if (e.family == COUNT_FOLDS) "Fold them" else "Half turn")
        else -> if (e.rightAnswer == WhatFollows.CAN_NOT) listOf("The clue can't tell") else e.rightAnswer!!.split(" ") + "Only these" } }
    /** [play] goes to the last question and stops there. Answers it badly, then plays again and answers it well, to the very end. */
    private fun toTheEnd(name: String, leave: String, play: () -> Heard): Heard { val a = play(); val lucky = has("corners") || has("card"); careless(a); snap("$name-end-wrong"); val e = last(a); if (!lucky) assertFalse("$name: ${e.given} was meant to be wrong", e.correct); val steps = truth(e)
        val b = play(); val n = b.answers.size; for (s in steps) tapOn(if (s == "1 hole" && sees("Only this hole")) "Only this hole" else s, ms = 120); tick(6000); snap("$name-end-right")
        assertEquals(n + 1, b.answers.size); assertTrue("$name: ${last(b).given} is not ${last(b).rightAnswer}, tapped $steps. ${words()}", last(b).correct); assertFalse(b.done); tapOn(leave); assertTrue("$name goes on after its end: ${words()}", b.done); return b }

    // ---- every way in, from its first screen to its last: the bench plays them at both ends of their depth, with movement and without ----

    /** Any answer to the last question ends the way in. */
    private fun leave(h: Heard) { careless(h); tick(4000); tapOn("Keep this"); assertTrue("it goes on: ${words()}", h.done); assertNotNull(h.keep) }
    /** Whatever papers come, each is turned, flipped and turned again, until the page of numbers is there. */
    private fun papers() { repeat(24) { if (sees("Down is always 0")) return; val next = listOf("Once round", "On to a fit", "Flip it over", "Turn it all the way", "Next").firstOrNull { offers(it) && !(it == "Once round" && offers("Flip it over")) }; if (next != null) tapOn(next, ms = if (next == "Next" || next == "Flip it over") 900 else 4200) else { repeat(3) { tapOn("one more", ms = 40) }; tapOn("So many") } }; fail("the papers never end: ${words()}") }
    override val walks: Map<String, (Heard) -> Unit> = mapOf(
        "corner-home" to { h -> if (h.depth < 3) cornerPlay(h, true) else { cornerOpens(h); val box = last(h).correct; tapOn("So bend it"); repeat(3) { tapOn(if (box) "make AD longer" else "turn AD left") }; see("all four folds match"); tapOn("Next: its hole"); tapOn("Once round", ms = 4200); tapOn("Flip it over", ms = 900); tapOn("Once round", ms = 4200); tapOn("Next paper") }; papers(); tapOn("One fresh shape"); leave(h) },
        "snip-first" to { h -> snipPlay(h, false); leave(h) },
        "cut-on-fold" to { h -> kurtaPlay(h); kurtaByEye(h); leave(h) },
        "upside-words" to { h -> wordsPlay(h, false); leave(h) },
        "spoil-it" to { h -> rangoliPlay(h, false); leave(h) },
        "every-try" to { h -> triesPlay(h, false); leave(h) })
    /** Other dice, other poses, and the depths in the middle. */
    @Test fun walksWithOtherDice() { for (a in G07.info.approaches) for (d in a.depth) for (seed in listOf(11, 27, 64)) { val h = open(Mode.TEACH, a.id, depth = d, seed = seed + d, level = 0.25 * d); try { walks.getValue(a.id)(h) } catch (e: Throwable) { throw AssertionError("${a.id}, depth $d, seed ${seed + d}: ${e.message}", e) } } }

    // ---- whoever keeps missing is helped on, and nobody is stuck ----

    @Test fun helpAfterEveryMiss() {
        open(Mode.TEACH, "snip-first", depth = 2, seed = 9); repeat(3) { i -> assertEquals("told where only after two misses", i > 1, sees("Cut on one of the thick folds")); tapOn("punch 0.25, 0.25"); tapOn("Open it", ms = 2200); see("4 holes"); tapOn("Take a new sheet") }; snap("h-snip-2"); tapOn("punch 0.0, 0.5"); tapOn("Open it", ms = 2200); see("Just as it was ordered"); tapOn("Another order"); repeat(2) { tapOn("punch 0.5, 0.0"); tapOn("Open it", ms = 2200); tapOn("Take a new sheet") }; see("Cut the corner where both folds meet"); snap("h-snip-1"); tapOn("punch 0.0, 0.0"); tapOn("Open it", ms = 2200); see("Just as it was ordered")
        // Half a word: every wrong end is answered with one letter to put right, until none is left.
        val w = open(Mode.TEACH, "upside-words", depth = 2, seed = 9); tapOn("letter Z"); tapOn("letter Z"); var goes = 0; while (!sees("The last letter is the first one")) { assertTrue("still wrong: ${words()}", goes++ < 4); tapOn("Half turn", ms = 1800); if (sees("The last letter is the first one")) break; val (from, to) = Regex("Turned round, (\\w) (?:becomes|stays) (\\w)").find(words())!!.destructured; val now = said().first { it.startsWith("Your plank says ") }.removePrefix("Your plank says "); val i = now.length - 1 - (0..1).first { "${now[it]}" == from && "${now[now.length - 1 - it]}" != to }; val tail = now.drop(i + 1); repeat(now.length - i) { tapOn("Rub out") }; for (c in to + tail) tapOn("letter $c") }; assertEquals(1, w.answers.size)
        // Ella's dot: the folds are shown one after another; the turns are laid one by one.
        val r = open(Mode.TEACH, "spoil-it", depth = 3, seed = 9); val d = dot(); put7(-d); tapOn("Fold it and see", ms = 1100); repeat(5) { tapOn("Show me a fold", ms = 700); see("a ring shows") }; put7(P(d.y, d.x)); see("One fold works again"); tapOn("A harder one"); val e = dot(); assertFalse("no help before a try", offers("Lay one for me")); for (q in listOf(P(0.0, 0.5), P(0.5, 0.0), -e)) put7(q); tapOn("Turn it and see"); snap("h-spin"); repeat(4) { if (offers("Lay one for me")) tapOn("Lay one for me") }; see("All 4 turns, and not one fold"); assertEquals(2, r.answers.size); assertFalse(last(r).correct)
        open(Mode.TEACH, "spoil-it", depth = 2, seed = 9); put7(P(0.3, 0.6)); tapOn("Save one fold"); put7(P(0.0, 0.75)); tapOn("Which folds work?", ms = 900); tapOn("Mend the rest"); assertFalse(offers("Lay one for me")); for (q in listOf(P(0.3, 0.6), P(-0.5, 0.2), P(0.2, -0.4), P(0.6, 0.35), P(-0.3, -0.6), P(0.35, 0.1))) put7(q); snap("h-mend"); repeat(4) { if (offers("Lay one for me")) tapOn("Lay one for me") }; see("Four dots, and all is well again")
        // A page of four landings, all judged wrong, still goes on to the end.
        val t = open(Mode.TEACH, "every-try", depth = 4, seed = 9); settle("wrong", "A on B", "A on D", "A on C", "A stays"); tapOn("Another shape"); settle("wrong-2", "A on B", "A on D"); see("A on B fails, because"); tapOn("One to think about"); leave(t)
    }
    /** Marks that are all wrong: each fold is then tried, and says why. */
    @Test fun wrongMarksAreTried() { for (depth in 2..3) { val h = open(Mode.TEACH, "corner-home", depth = depth, seed = 5); for (n in listOf("A on B", "A on D", "A on C", "A stays")) tapOn(n); tapOn("These 4 places"); assertFalse(last(h).correct); assertEquals(HALVES, last(h).bugAnswers.entries.first { it.value == last(h).given }.key); see("Now fold it"); assertFalse(offers("So bend it")); for (n in listOf("A on B", "A on D", "A on C", "A stays")) tapOn(n, ms = 900); tapOn("Open it again"); snap("h-marks-$depth"); see(if (depth == 2) "Four places, four misses" else "Only two match"); assertTrue(offers("So bend it")) } }

    // ---- a slow finger: about sixty small steps, and nothing may hold it back ----

    /** Round the middle of [tag], [by] degrees in sixty steps. */
    private fun creep(tag: String, by: Double, from: Double = 20.0) { val n = rule.onAllNodes(androidx.compose.ui.test.hasTestTag(tag)).fetchSemanticsNodes().first(); val c = n.positionInRoot + Offset(n.size.width / 2f, n.size.height / 2f); val r = 0.34f * minOf(n.size.width, n.size.height); stroke((0..60).map { val a = (from + by * it / 60) * Math.PI / 180; c + Offset(kotlin.math.cos(a).toFloat(), -kotlin.math.sin(a).toFloat()) * r }) }
    @Test fun aSlowFingerGetsThere() {
        val h = open(Mode.TEACH, "corner-home", depth = 1, seed = 3); tapOn("No fold will"); val from = corner('A'); val to = corner('B'); dragOn(steps = 60) { from to to }; see("A sits on B"); tapOn("Open it again"); for (n in listOf("A on D", "A on C", "A stays")) tapOn(n, ms = 900); tapOn("Open it again"); tapOn("So bend it"); val d = tag("mend D"); val square = d(5.0, 90.0); dragOn(steps = 60) { d to square }; see("A is square"); val e = tag("mend D"); val even = d(8.0, 90.0); dragOn(steps = 60) { e to even }; see("all four folds match")
        tapOn("Next: its hole"); creep("hole", 60.0); see("does not fit here", "1 notch"); creep("hole", 60.0); creep("hole", 60.0); see("in its hole", "2 notches"); creep("hole", 50.0); see("does not fit here"); assertFalse(h.done)
        for (way in listOf(1, -1)) { open(Mode.REPAIR, HALVES, suspect = HALVES, seed = 2); creep("halves", 95.0 * way); snap("slow-halves-$way"); see("one turned " + (if (way < 0) "-" else "") + "9"); creep("halves", 90.0 * way); see("covers the other half exactly") }
        open(Mode.REPAIR, UPRIGHT, suspect = UPRIGHT, seed = 2); creep("page", 24.0); see("There is one"); creep("page", 45.0); see("2 so far")
        open(Mode.REPAIR, ADDS, suspect = ADDS, seed = 2); dragOn("needle", steps = 60) { Offset(width / 2f, height * 0.2f) to Offset(width / 2f, height * 0.95f) }; see("went through 2 layers")
        open(Mode.TEACH, "cut-on-fold", depth = 1, seed = 6); spots("-3, 2", "-3, -1"); drag(P(-3, 2) to P(-3, 3), steps = 60); tapOn("Fold the cloth", ms = 1500); see("It fits")
        ask(WaysRound(Shapes.tidy(regular(5)))); val s = rule.onAllNodes(androidx.compose.ui.test.hasTestTag("strip")).fetchSemanticsNodes().first(); val o = s.positionInRoot + Offset(54f, s.size.height / 2f); dragOn(steps = 60) { o to o + Offset((s.size.width - 88f) * 5 / 9, 0f) }; see("The strip shows 5 notches") }

    // ---- corner-home ----

    /** Where the true corner of a tab is: 17dp inwards. */
    private fun corner(i: Char): Offset { val all = "ABCD".map { at("corner $it") }; val m = all.reduce(Offset::plus) / 4f; val o = at("corner $i"); val d = o - m; return o - d / d.getDistance() * 34f }
    private fun pull(a: Char, b: Char, hold: Boolean = false) { val from = corner(a); val to = corner(b); dragOn(steps = 16, hold = hold) { from to to } }
    /** The first task: a bet at depth 1, and later every place named before a fold is made. */
    private fun cornerOpens(h: Heard, right: Boolean = true) { when (h.depth) { 1 -> { see("Could one straight"); tapOn("Yes, it could"); see("Pull one") }; 2 -> { see("Where could A land"); snap("c-mark-2"); if (right) tapOn("Nowhere") else { tapOn("A on C"); snap("c-mark-2-one"); tapOn("Only there") }; assertEquals(right, last(h).correct); see("Now fold it") }
            else -> { see("In your head"); val box = false.let { tapOn("A on B"); tapOn("A on D"); snap("c-mark-3"); tapOn("These 2 places"); last(h).correct }; see("Now fold it"); for ((n, ok) in listOf("A on B" to box, "A on D" to box, "A on C" to !box, "A stays" to !box)) { tapOn(n, ms = 900); snap("c-deep-" + (if (box) "box-" else "rhombus-") + n.takeLast(1)); assertEquals("$n: ${words()}", ok, sees("all the rest fits too")) }; tapOn("Open it again"); snap("c-deep-${if (box) "box" else "rhombus"}-all"); see(if (box) "Just the two you marked: A on B and A on D" else "Only two match: A on C and A stays") } } }
    private fun cornerToPapers(depth: Int, taps: Boolean): Heard { val h = open(Mode.TEACH, "corner-home", depth = depth, seed = 3); cornerPlay(h, taps); return h }
    private fun cornerPlay(h: Heard, taps: Boolean) { val depth = h.depth; cornerOpens(h, taps); if (!taps && depth == 2) snap("c-pull-0")
        if (taps) { tapOn("corner A"); tapOn("corner B", ms = 900); see("A sits on B"); tapOn("Open it again"); for (n in listOf("A on D", "A on C", "A stays")) { tapOn(n, ms = 900); see("sits on") }; tapOn("Open it again") }
        else { val mid = (corner('A') + corner('B')) / 2f; val from = corner('A'); dragOn(steps = 12, hold = true) { from to mid }; snap("c-pull-half"); letGo(); tick(500); see(if (depth == 1) "Pull one" else "Now fold it"); pull('A', 'B'); snap("c-pull-AB"); see("A sits on B", "Some blue is left bare"); if (depth > 1) see("5.0 cm"); tapOn("Open it again"); pull('A', 'D'); snap("c-pull-AD"); if (depth > 1) see("8.0 cm"); tapOn("Open it again"); pull('A', 'C'); snap("c-pull-AC"); see("Bare blue here, hanging orange there"); tapOn("Open it again"); pull('B', 'D'); snap("c-pull-stays"); see("B sits on D"); if (depth > 1) see("5.6 cm"); tapOn("Open it again") }
        see("Four places, four misses"); snap("c-pull-all"); tapOn("So bend it"); see("Pull D"); assertFalse(h.done)
        if (taps) { repeat(3) { tapOn("turn AD left") }; see("A is square"); repeat(3) { tapOn("make AD longer") }; see("all four folds match") }
        else { see("Next: its hole"); bend(5.0, 91.0); snap("c-mend-square"); see("A is square", "Side goes onto side"); bend(8.1, 90.0); snap("c-mend-all"); see("all four folds match"); bend(7.9, 65.0); snap("c-mend-even"); see("AD = AB", "Corner goes onto corner"); bend(4.0, 50.0); snap("c-mend-thin") }
        tapOn("Next: its hole"); see("When does it drop"); if (taps) tapOn("Once round", ms = 4200) else { roundOn("hole", 200.0); snap("c-hole-1"); roundOn("hole", 175.0) }; snap("c-hole-2"); see("order 2"); tapOn("Flip it over", ms = 900); snap("c-hole-3"); if (taps) tapOn("Once round", ms = 4200) else roundOn("hole", -372.0); snap("c-hole-4"); see("up 2, down 0"); tapOn("Next paper") }
    private fun tag(t: String) = rule.onAllNodes(androidx.compose.ui.test.hasTestTag(t)).fetchSemanticsNodes().first().positionInRoot
    /** Where D has to go so that AD is [long] and leans [deg] from AB. */
    private fun d(long: Double, deg: Double): Offset { val a = tag("mend A"); val v = (tag("mend B") - a) * (long / 8).toFloat(); val r = -deg * Math.PI / 180; val c = kotlin.math.cos(r).toFloat(); val s = kotlin.math.sin(r).toFloat(); return a + Offset(v.x * c - v.y * s, v.x * s + v.y * c) }
    private fun bend(long: Double, deg: Double) { val from = tag("mend D"); val to = d(long, deg); dragOn(steps = 14) { from to to } }

    @Test fun cornerByTaps() { toTheEnd("corner", "Keep this") { val h = cornerToPapers(1, true); for (i in 0..1) { tapOn("Once round", ms = 4200); tapOn("Flip it over", ms = 900); tapOn("Once round", ms = 4200); snap("c-paper-$i"); tapOn("Next") }; snap("c-ledger"); see("Down is always 0"); tapOn("One fresh shape"); h }.let { assertNotNull(it.keep); assertNotNull(last(it).look) } }
    @Test fun cornerByFinger() { toTheEnd("corner2", "Keep this") { val h = cornerToPapers(2, false); for (i in 0..2) { tapOn("Once round", ms = 4200); tapOn("Flip it over", ms = 900); tapOn("Once round", ms = 4200); snap("c2-paper-$i"); tapOn("Next") }; snap("c2-ledger"); tapOn("One fresh shape"); h } }
    /** The rectangle and the rhombus: two of the four places match, and the other two only make equal halves. */
    @Test fun cornerDeep() { val met = HashSet<Boolean>(); for (seed in 1..12) { val h = open(Mode.TEACH, "corner-home", depth = 3, seed = seed); cornerOpens(h); val box = last(h).correct; if (!met.add(box)) continue; if (!box) assertEquals("B D", last(h).given); tapOn("So bend it"); see("two folds match", "Pull D until all four do"); assertFalse("nothing was bent yet", offers("Next: its hole")); if (box) bend(8.1, 90.0) else repeat(3) { tapOn("turn AD left") }; see("all four folds match"); snap("c3-mend"); tapOn("Next: its hole"); see("The first paper again"); tapOn("Once round", ms = 4200); tapOn("Flip it over", ms = 900); tapOn("Once round", ms = 4200); see("Up 2, down 2"); snap("c3-first"); tapOn("Next paper")
            tapOn("Once round", ms = 4200); tapOn("Flip it over", ms = 900); tapOn("Once round", ms = 4200); see("Up 3, down 0"); tapOn("Next"); see("The last paper"); tapOn("Once round", ms = 4200); tapOn("Flip it over", ms = 900); if (offers("On to a fit")) { see("Orange up. Find one place"); tapOn("On to a fit", ms = 1500) }; see("It fits face down once", "1 notch", "Orange up: not known yet"); snap("c3-star"); roundOn("hole", 170.0); see("1 notch", "Orange up: not known yet")
            // One time too few is told apart from far too many.
            repeat(if (box) 5 else 7) { tapOn("one more", ms = 60) }; tapOn("So many", ms = 200); if (!box) { see("Does it fit so often?"); snap("c3-star-many"); tapOn("Turn it all the way") }; tick(4200); snap("c3-star-done-$box"); assertEquals(box, last(h).correct); assertEquals(WHAT_FOLLOWS, last(h).family); see("Up 5, down 5"); tapOn("Next"); see("Down is always 0"); snap("c3-ledger"); tapOn("One fresh shape"); careless(h); tapOn("Keep this"); assertTrue(h.done); assertTrue(h.keep!!.example, (if (box) "rectangle" else "rhombus") in h.keep!!.example) }; assertEquals(2, met.size) }

    // ---- snip-first ----

    private fun foldUp(k: Int, from: Int = 0) { val first = from; val m = at("A sheet folded"); val by = listOf(Offset(260f, 0f), Offset(0f, -260f), Offset(190f, 190f)); val from = listOf(Offset(-180f, 0f), Offset(150f, 180f), Offset(90f, -190f)); for (i in first until k) { dragOn(steps = 12, hold = i == 0) { (m + from[i]) to (m + from[i] + by[i]) }; if (i == 0) { snap("s-fold-half"); letGo() }; tick(700) } }
    /** A loop cut in the packet, about [x], [y] in the sheet's own measure, [r] big. */
    private fun loop(x: Double, y: Double, r: Double) { val c = at("punch 0.0, 0.0"); val u = (at("punch 0.5, 0.0").x - c.x) * 2.0; stroke((0..14).map { i -> val a = 2 * Math.PI * i / 14; c + Offset(((x + r * kotlin.math.cos(a)) * u).toFloat(), (-(y + r * kotlin.math.sin(a)) * u).toFloat()) }) }
    /** The two orders of depth 2: a miss first, by a tap, and then the cut on a fold, by finger or by tap. */
    private fun snipOrders(h: Heard, fingers: Boolean) { see("opens with only 2 holes"); snap("s-order-0"); assertFalse(offers("Open it")); tapOn("punch 0.5, 0.5"); snap("s-order-cut"); tapOn("Take a new sheet"); tapOn("punch 0.5, 0.5"); tapOn("Open it", ms = 2200); snap("s-order-miss"); see("4 holes: it touches no fold", "The order was only 2 holes"); assertFalse(last(h).correct); tapOn("Take a new sheet"); see("The folded edges are drawn thick"); snap("s-order-thick")
        if (fingers) { loop(0.93, 0.5, 0.13); see("That cuts the open rim"); loop(0.5, 0.0, 0.12) } else tapOn("punch 0.5, 0.0"); tapOn("Open it", ms = 2200); snap("s-order-2"); see("2 holes: it touches one fold", "Just as it was ordered"); assertEquals("only the first try is told", 1, h.answers.size); tapOn("Another order")
        see("now cut it for only 1 hole"); if (fingers) loop(0.02, 0.02, 0.15) else tapOn("punch 0.0, 0.0"); tapOn("Open it", ms = 2200); snap("s-order-1"); see("1 hole: it touches both folds"); assertTrue(last(h).correct); tapOn("Fold it once more") }
    private fun snipToAsk(depth: Int, fingers: Boolean): Heard { val h = open(Mode.TEACH, "snip-first", depth = depth, seed = 4); snipPlay(h, fingers); return h }
    private fun snipPlay(h: Heard, fingers: Boolean) { val depth = h.depth; if (depth > 1) snipOrders(h, fingers); val had = h.answers.size; for (k in (if (depth == 1) 1..2 else 3..3)) { see(if (depth > 1) "Folded twice already: fold it once more" else "Fold the sheet over"); if (depth > 1) { if (fingers) foldUp(3, from = 2) else tapOn("Fold it for me", ms = 900) } else if (fingers) foldUp(k) else repeat(k) { tapOn("Fold it for me", ms = 900) }; see("Draw one shape"); if (fingers) { loop(0.7, 0.35, 0.13); tick(200) } else tapOn("Snip for me"); see("Before it opens"); if (k > 1 && fingers) snap("s-cut-$k")
            val c = at("A sheet folded"); val u = 250f; val spots = (if (k == 1) listOf(P(-0.7, 0.35)) else if (k == 2) listOf(P(-0.7, 0.35), P(-0.7, -0.35), P(0.7, -0.35)) else listOf(0.7 to 0.35, 0.35 to 0.7).flatMap { (x, y) -> listOf(P(x, y), P(-x, y), P(x, -y), P(-x, -y)) }.drop(1)); if (fingers) { for (s in spots) tapAt(c + Offset((s.x * u).toFloat(), (-s.y * u).toFloat()), 100); snap("s-dots-$k"); tapOn("Open it", ms = 900) } else tapOn("Nowhere else", ms = 900)
            repeat(5) { if (sees("Open one more")) { if (it == 0 && fingers) snap("s-open-$k"); tapOn("Open one more", ms = 900) } }; snap("s-done-$k${if (fingers) "" else "-tap"}"); if (fingers) { assertTrue("${last(h).given} of ${last(h).rightAnswer}", last(h).correct); see("one snip: ${1 shl k} holes") } else assertFalse(last(h).correct); assertEquals(had + (if (depth > 1) 1 else k), h.answers.size); tapOn(if (sees("One to guess")) "One to guess alone" else "Fold once more") } }
    @Test fun snipByFinger() { toTheEnd("snip", "Keep this") { snipToAsk(2, true) }.let { assertNotNull(it.keep); assertEquals("4", it.answers[2].bugAnswers[ADDS]) } }
    @Test fun snipByTaps() { toTheEnd("snip1", "Keep this") { snipToAsk(1, false) }; snipToAsk(1, true).let { assertFalse(it.answers[0].bugAnswers.containsKey(ADDS)); assertEquals("3", it.answers[1].bugAnswers[ADDS]) }; toTheEnd("snip2", "Keep this") { snipToAsk(2, false) } }

    // ---- cut-on-fold ----

    private fun spots(vararg s: String) = s.forEach { tapOn("spot $it", ms = 120) }
    private fun nums(like: String) = Regex(like + " (-?\\d), (-?\\d)").find(said().first { it.startsWith("A cloth with") })!!.destructured.let { (x, y) -> P(x.toInt(), y.toInt()) }
    private fun dot(p: P) = "${p.x.toInt()}, ${p.y.toInt()}"
    /** The flap that the topic dealt: found by its first corner and where that printed. */
    private fun flap(): HalfFig { val from = nums("corner 1 at"); val to = nums("print at"); return (0..200).map { FindFold.flap(Random(it)) }.first { it.loose[0].near(from, 0.1) && it.twin[0].near(to, 0.1) } }
    /** Depth 2 opens the other way round: the print is there, and the fold is to be found. */
    private fun kurtaFind(h: Heard): HalfFig { see("where was the fold"); val f = flap(); snap("k-find-0"); assertFalse(offers("Fold it there")); val m = (f.loose[0] + f.twin[0]) / 2.0; val up = P(m.x, if (m.y > 0) m.y - 3 else m.y + 3); tapOn("dot ${dot(m)}"); tapOn("dot ${dot(up)}"); snap("k-find-upright"); tapOn("Fold it there", ms = 1500); snap("k-find-miss"); see("Halfway, yes. But the corner must go straight across"); assertEquals("an upright fold", UPRIGHT, last(h).bugAnswers.entries.first { it.value == last(h).given }.key); tapOn("Open it again", ms = 700); see("Move the fold")
        val far = listOf(P(-4, 4), P(4, 4), P(4, -4), P(-4, -4)).first { q -> f.loose[0].let { flip(it, m, q) }.let { !it.near(f.twin[0], 0.1) } && !q.near(up, 0.1) }; tapOn("dot ${dot(far)}"); tapOn("Fold it there", ms = 1500); snap("k-find-miss-2"); tapOn("Open it again", ms = 700); see("It goes through the ring"); snap("k-find-ring")
        val good = (-4..4).flatMap { x -> (-4..4).map { P(x, it) } }.first { FindFold(f.loose[0], f.twin[0]).right(m, it) }; tapOn("dot ${dot(m)}"); tapOn("dot ${dot(good)}"); tapOn("Fold it there", ms = 1500); snap("k-find-right"); see("There it was: halfway"); assertEquals("only the first try is told", 1, h.answers.size); tapOn("Chalk the rest"); return f }
    private fun kurtaToAsk(depth: Int): Heard { val h = open(Mode.TEACH, "cut-on-fold", depth = depth, seed = 6); kurtaPlay(h); return h }
    private fun kurtaPlay(h: Heard) { heard = h; val depth = h.depth
        if (depth > 1) { val f = kurtaFind(h); see("The rest of a bag flap"); snap("k-flap-0"); spots(dot(f.spun[1]), dot(f.spun[2])); tapOn("Fold the cloth", ms = 1500); snap("k-flap-miss"); see("Corner 2 prints at the tip of the arrow"); assertFalse(last(h).correct); tapOn("Open it again", ms = 700); snap("k-flap-guides"); see("Move corner 2 along its line"); assertFalse("nothing was moved yet", offers("Fold the cloth")); spots(dot(f.twin[1])); see("Move corner 3 along its line"); drag(f.spun[2] to f.twin[2]); see("Moved: now fold"); tapOn("Fold the cloth", ms = 1500); snap("k-flap-fit"); see("It fits"); assertEquals(2, h.answers.size); tapOn("Cut it", ms = 1300); snap("k-flap-cut"); tapOn("Next"); see("The front of a kurta"); return }
        see("half a pocket")
        // First the copy by a half turn, which a fold does not make.
        spots("-3, -3", "-3, 1"); snap("k-spun"); tapOn("Fold the cloth", ms = 1500); snap("k-spun-fold"); see("This half is turned round", "Not matching: corner 1, 2"); assertEquals(last(h).bugAnswers[HALF_TURN], last(h).given); assertNotNull(last(h).look); tapOn("Open it again", ms = 700)
        drag(P(-3, -3) to P(-3, 3)); drag(P(-3, 1) to P(-3, -1)); snap("k-mended"); tapOn("Fold the cloth", ms = 1500); snap("k-fit"); see("It fits"); assertEquals("one answer for one piece", 1, h.answers.size); tapOn("Cut it", ms = 1300); snap("k-cut"); see("One cut through both layers"); tapOn("Next")
        see("half a collar"); snap("k-collar"); spots("-3, 0", "-1, 1", "0, 4"); tapOn("Fold the cloth", ms = 1500); snap("k-collar-fit"); see("It fits"); assertTrue(last(h).correct); tapOn("Cut it", ms = 1300); tapOn("Next"); see("The front of a kurta"); snap("k-kurta") }
    /** Drags something lying on the cloth's own measure from one place to another. */
    private fun drag(m: Pair<P, P>, name: String = "Half a figure", steps: Int = 12) { val c = at(name); val w = rule.onAllNodes(androidx.compose.ui.test.hasTestTag("cloth")).fetchSemanticsNodes().first().size; val u = (minOf(w.width, w.height) - 16) / 9.1f; fun o(p: P) = c + Offset((p.x * u).toFloat(), (-p.y * u).toFloat())
    dragOn(steps = steps) { o(m.first) to o(m.second) } }
    @Test fun kurtaToTheEnd() { for (d in 1..2) toTheEnd("kurta$d", "Keep this") { val h = kurtaToAsk(d); for (p in listOf("-2.0, 3.0", "-3.5, 1.0", "-2.0, 0.5", "-3.0, -3.0")) tapOn("spot $p", ms = 120); snap("k-kurta-1"); tapOn("Fold the cloth", ms = 1500); snap("k-kurta-2"); see("prints at the tip of the arrow"); assertTrue("an estimate by eye is told", h.estimates.isNotEmpty()); assertEquals(3, h.answers.size)
        // Set each corner right by its own twin, found from the numbered corners given.
        tapOn("Open it again", ms = 700); snap("k-kurta-guides"); see("just as far from the fold"); val fig = kurta(d); for (i in 0..3) drag(listOf(P(-2.0, 3.0), P(-3.5, 1.0), P(-2.0, 0.5), P(-3.0, -3.0))[i] to fig.twin[i]); tapOn("Fold the cloth", ms = 1500); snap("k-kurta-3"); see("It fits"); assertEquals(3, h.answers.size); tapOn("Cut it", ms = 1300); snap("k-kurta-4"); tapOn("Next"); h } }
    /** The same piece as the topic turned: every lean whose twins lie where the answer says, and of those the middle one. */
    private fun kurta(depth: Int): HalfFig { val twin = heard!!.answers.last { it.family == OTHER_HALF }.rightAnswer!!; val fits = (-33..33).filter { kotlin.math.abs(it) >= 24 }.map { l -> HalfFig(P(0, 2.3), P(0, -3.6), listOf(P(1.0, 3.5), P(2.6, 2.9), P(1.7, 1.1), P(2.4, -3.6))).map { org.navgurukul.geometry.core.geo.spin(it, P(0, -0.3), l.toDouble()) } }.filter { write(it.twin) == twin }; assertTrue("depth $depth", fits.isNotEmpty()); return fits[fits.size / 2] }
    private fun half(v: Double) = Math.round(v * 2).coerceIn(-8, 8) / 2.0
    /** The kurta without dots, laid carelessly and then put right by taps alone, one corner after another, as the words ask for it. */
    private fun kurtaByEye(h: Heard) { for (p in listOf("-2.0, 3.0", "-3.5, 1.0", "-2.0, 0.5", "-3.0, -3.0")) tapOn("spot $p", ms = 60); tapOn("Fold the cloth", ms = 1500); val fig = kurta(h.depth); repeat(3) { if (!sees("Open it again")) return@repeat; tapOn("Open it again", ms = 700); repeat(4) { Regex("Move corner (\\d)").find(words())?.let { m -> val q = fig.twin[m.groupValues[1].toInt() - 1]; tapOn("spot ${half(q.x)}, ${half(q.y)}", ms = 60) } }; tapOn("Fold the cloth", ms = 1500) }; assertTrue(words(), sees("It fits") || sees("Near enough to sew")); snap("k-kurta-tapped"); tapOn("Cut it", ms = 1300); tapOn("Next") }
    private var heard: Heard? = null

    // ---- upside-words ----

    /** Depth 2 opens with half a word: first finished as a fold would do it, then turned. */
    private fun wordsHalf(h: Heard, right: Boolean) { see("Finish the word"); val given = said().first { it.startsWith("Your plank says ") }.removePrefix("Your plank says "); snap("w-half-0"); val p = HalfWord(given); val folded = given + given.dropLast(1).reversed(); assertFalse(offers("Half turn")); tapOn("Rub out"); see("Your plank says $given"); if (!right) { for (c in folded.drop(given.length)) tapOn("letter $c"); snap("w-half-folded"); tapOn("Half turn", ms = 1800); snap("w-half-wrong"); see("Upside down it says ${Letters.turned(folded)}", "Turned round, "); assertEquals(TURNS, last(h).bugAnswers.entries.first { it.value == last(h).given }.key); repeat(2) { tapOn("Rub out") } }; for (c in p.answer.drop(given.length)) tapOn("letter $c"); tapOn("Half turn", ms = 1800); snap("w-half-right"); see("'${p.answer}'".trim('\'') + " reads the same"); assertEquals("only the first try is told", 1, h.answers.size); assertEquals(right, last(h).correct); tapOn("Next") }
    private fun wordsToAsk(depth: Int, sure: Boolean, seed: Int = 2): Heard { val h = open(Mode.TEACH, "upside-words", depth = depth, seed = seed); wordsPlay(h, sure); return h }
    private fun wordsPlay(h: Heard, sure: Boolean) { val depth = h.depth; if (depth == 1) { if (sure) { tapOn("plank SWIMS"); tapOn("plank NOON") } else { tapOn("plank DICE"); tapOn("plank MOM") }; snap("w-bet"); tapOn("Half turn", ms = 700); snap("w-turning"); tick(1500); snap("w-turned"); assertEquals(sure, last(h).correct); see("stay the same"); if (!sure) assertEquals("DICE and MOM have fold lines", TURNS, last(h).bugAnswers.entries.first { it.value == last(h).given }.key); tapOn("Next") }
        else { wordsHalf(h, sure); see("level line"); tapOn("plank HOH"); if (sure) tapOn("plank KID") else tapOn("plank SIS"); tapOn("Fold them", ms = 900); snap("w-folding"); tick(1200); snap("w-folded-$sure"); assertEquals(sure, last(h).correct); see(if (sure) "HOH does both" else "SIS turns onto itself, but it does not fold"); tapOn("Next") }
        see("your own word"); for (c in "SOW") tapOn("letter $c"); tapOn("Half turn", ms = 1800); snap("w-own-wrong"); see("Upside down it says MOS"); tapOn("Rub out"); tapOn("letter S"); snap("w-own"); tapOn("Half turn", ms = 1800); snap("w-own-right"); see("SOS reads the same"); tapOn("One last bet") }
    @Test fun wordsToTheEnd() { toTheEnd("words", "Keep this") { wordsToAsk(1, false) }; toTheEnd("words2", "Keep this") { wordsToAsk(2, true) }; for (seed in 3..5) wordsToAsk(2, false, seed) }
    /** The upright phone, really turned upside down, answers; but not while it is shaken about. */
    @Test fun phoneTurned() { val tilt = mutableStateOf<Tilt?>(Tilt(0.0, 85.0, 3.0)); val h = open(Mode.TEACH, "upside-words", depth = 1, tilting = tilt); see("Tap the ones"); tilt.value = Tilt(0.0, 85.0, 170.0); tick(500); assertEquals("no bet yet", 0, h.answers.size); tilt.value = Tilt(0.0, 85.0, 5.0); tick(300); tapOn("plank SWIMS"); tapOn("plank NOON"); see("Turn your phone over"); tilt.value = Tilt(0.0, 85.0, -172.0); tick(500); assertEquals(1, h.answers.size); assertTrue(last(h).correct); snap("w-phone"); tilt.value = Tilt(0.0, 85.0, 0.0); tick(500); see("Half turn"); tapOn("Next"); see("your own word") }

    // ---- spoil-it ----

    private fun floor(x: Double, y: Double): Offset { val n = rule.onAllNodes(androidx.compose.ui.test.hasTestTag("floor")).fetchSemanticsNodes().first(); val c = n.positionInRoot + Offset(n.size.width / 2f, n.size.height / 2f); val u = (minOf(n.size.width, n.size.height) - 16) / 2.4f; return c + Offset((x * u).toFloat(), (-y * u).toFloat()) }
    private fun put7(p: P) = tapAt(floor(p.x, p.y), 150)
    /** Where the first of the extra dots lies: the four places off the lines are known. */
    private fun dot(): P = P.polar(0.72, Regex("at (\\d+)°").find(said().first { it.startsWith("A rangoli with") })!!.groupValues[1].toDouble())
    /** Depth 3 opens spoiled: one more dot has to win a fold back. The place opposite only makes a half turn. */
    private fun rangoliTwin(h: Heard, right: Boolean) { see("Add just one more dot", "folds left: not known yet"); snap("r-twin-0"); val d = dot(); assertFalse(offers("Fold it and see")); if (!right) { put7(-d); see("folds left: not known yet"); snap("r-twin-laid"); tapOn("Fold it and see", ms = 1100); snap("r-twin-half"); see("That is a half turn away", "a ring shows"); assertEquals(HALF_TURN, last(h).bugAnswers.entries.first { it.value == last(h).given }.key); tapOn("Show me a fold", ms = 1100); snap("r-twin-ring"); dragOn(steps = 60) { floor(-d.x, -d.y) to floor(d.y, d.x) }; snap("r-twin-won") } else { put7(P(d.y, d.x)); tapOn("Fold it and see", ms = 1100) }; see("One fold works again", "Folds left: 1", "Turns left: 1"); assertEquals("only the first try is told", 1, h.answers.size); assertEquals(right, last(h).correct); tapOn("A harder one") }
    private fun rangoliToAsk(depth: Int, turned: Boolean = true, seed: Int = 5): Heard { val h = open(Mode.TEACH, "spoil-it", depth = depth, seed = seed); rangoliPlay(h, turned); return h }
    private fun rangoliPlay(h: Heard, turned: Boolean) { val depth = h.depth; if (depth > 2) rangoliTwin(h, turned) else { put7(P(0.3, 0.6)); snap("r-spoiled"); see("every fold is spoiled"); see("Folds left: 0"); tapOn("Save one fold"); see("Drag the dot", "folds left: not known yet")
        // Nothing gives the answer away before it is said, and a dot that was never moved is no answer.
        put7(P(0.0, 0.75)); see("Drag the dot", "folds left: not known yet"); assertFalse("no thread may say that it works", sees(", works")); val q = P(0.3, 0.6); put7(q); tapOn("Which folds work?", ms = 1100); snap("r-which"); see("Folds left: 0"); assertFalse(last(h).correct); assertEquals("0", last(h).given)
        dragOn(steps = 14) { floor(q.x, q.y) to floor(0.02, 0.75) }; snap("r-saved"); see("One fold lives", "Folds left: 1"); assertEquals("only the first try is told", 1, h.answers.size); tapOn("Mend the rest"); put7(P(0.75, 0.0)); see("Folds left: 1"); put7(P(0.0, -0.75)); snap("r-mending"); put7(P(-0.75, 0.0)); snap("r-mended"); see("Four dots, and all is well"); tapOn("One more rangoli") }
        if (depth > 2) { val one = h.answers.size; snap("r-spin-0"); val d = dot(); if (turned) { for (i in 1..3) put7(org.navgurukul.geometry.core.geo.spin(d, P.O, 90.0 * i)); see("folds left: not known yet"); tapOn("Turn it and see"); assertTrue(last(h).correct) } else { for (p in listOf(P(-d.x, d.y), P(d.x, -d.y), -d)) put7(p); tapOn("Turn it and see"); snap("r-spin-folds"); see("2 folds work"); assertEquals(last(h).bugAnswers[TURNS], last(h).given); tapOn("Sweep away"); for (i in 1..3) put7(org.navgurukul.geometry.core.geo.spin(d, P.O, 90.0 * i)) }
            snap("r-spin"); see("All 4 turns, and not one fold"); assertEquals("told once", one + 1, h.answers.size); tapOn("One more rangoli"); assertEquals(one + 1, h.answers.size) }; see("The dots were added later"); snap("r-ask") }
    /** The dot laid on a line at the first go: said once, seen, and only then on. */
    @Test fun rangoliSavedAtOnce() { val h = open(Mode.TEACH, "spoil-it", depth = 2, seed = 5); put7(P(0.3, 0.6)); tapOn("Save one fold"); put7(P(0.0, 0.75)); tapOn("Which folds work?", ms = 900); see("One fold lives", "Folds left: 1"); assertEquals(listOf(true), h.answers.map { it.correct }); tapOn("Mend the rest"); see("Now mend it"); for (seed in 5..8) rangoliToAsk(3, turned = false, seed = seed) }
    @Test fun rangoliToTheEnd() { toTheEnd("rangoli", "Keep this") { rangoliToAsk(2) }; toTheEnd("rangoli3", "Keep this") { rangoliToAsk(3) } }

    // ---- every-try ----

    private fun settle(name: String, vararg live: String) { for (n in listOf("A on B", "A on D", "A on C", "A stays")) { assertFalse(offers("That is settled")); tapOn(n + if (n in live) " works" else " fails") }; snap("e-$name"); tapOn("That is settled", ms = 1200); snap("e-$name-done") }
    private fun triesToAsk(depth: Int, sure: Boolean): Heard { val h = open(Mode.TEACH, "every-try", depth = depth, seed = 7); triesPlay(h, sure); return h }
    private fun triesPlay(h: Heard, sure: Boolean) { val depth = h.depth; if (depth == 3) { snap("e-0"); repeat(4) { tapOn("Next line"); snap("e-ella-$it") }; see("Four places, four reasons"); tapOn("Now a triangle"); snap("e-gap-0"); for ((i, s) in listOf("BC", "BC", "AB").withIndex()) { if (i == 2) see("A stays and C lands on B"); val which = if (sure || i > 0) s else "AB"; tapOn("side $which", ms = 1000); snap("e-gap-${i + 1}"); tapOn("Next place") }; see("Three places, three reasons"); tapOn("One on your own")
            if (sure) settle("kite", "A stays") else settle("kite-none"); assertEquals(sure, last(h).correct); see("A stays"); tapOn("One last shape") }
        else { see("It looks like a square"); snap("e-almost-0"); if (sure) settle("almost") else settle("almost-all", "A on B", "A on D", "A on C", "A stays"); assertEquals(sure, last(h).correct); see(if (sure) "Not one works" else "A on B fails, because"); if (!sure) assertEquals(SIDES, last(h).bugAnswers.entries.first { it.value == last(h).given }.key); tapOn("A stays", ms = 900); snap("e-almost-fold"); tapOn("Another shape"); if (sure) settle("diamond", "A on C", "A stays") else settle("diamond-one", "A on C"); assertEquals(sure, last(h).correct); see(if (sure) "work, so a rhombus has two" else "Look again at A stays"); tapOn("One to think about") } }
    @Test fun triesToTheEnd() { toTheEnd("tries", "Keep this") { triesToAsk(3, true) }; triesToAsk(3, false); toTheEnd("tries4", "Keep this") { triesToAsk(4, false) }; triesToAsk(4, true) }

    // ---- repairs ----

    private fun mend(bug: String, seed: Int = 2, play: () -> Unit) { toTheEnd("mend-$bug", "That is it") { val h = open(Mode.REPAIR, bug, suspect = bug, seed = seed); play(); assertEquals("nothing to answer yet", 0, h.answers.size); h }.let { assertTrue("$bug could not show itself in ${it.answers.last().bugAnswers}", bug in it.answers.last().bugAnswers) } }
    @Test fun repairHalves() = mend(HALVES) { for (i in 0..1) { if (i == 0) { roundOn("halves", 185.0, from = 20.0, hold = true); snap("m-halves-turn"); letGo() } else tapOn("Turn it for me", ms = 1300); see("covers the other half exactly"); snap("m-halves-$i"); tapOn("Fold it instead", ms = 1300); snap("m-halves-fold-$i"); see("sticks out"); tapOn(if (i == 0) "Another line" else "Now a new one") } }
    @Test fun repairUpright() = mend(UPRIGHT) { roundOn("page", 26.0); snap("m-upright-1"); see("There is one"); repeat(3) { tapOn("Turn it for me", ms = 1100) }; snap("m-upright-4"); see("Four fold lines"); tapOn("Now a new one") }
    @Test fun repairSides() = mend(SIDES) { for (n in listOf(3, 4)) { repeat(n) { tapOn("Fold the next one", ms = 1300); if (it == 1) snap("m-sides-$n-1") }; snap("m-sides-$n"); see("$n sides, but only"); tapOn(if (n == 3) "Now four sides" else "Now a new one") } }
    @Test fun repairTurns() = mend(TURNS) { tapOn("Once round", ms = 4200); see("home 3 times"); tapOn("Flip it over", ms = 900); snap("m-turns-1"); tapOn("Once round", ms = 4200); snap("m-turns-2"); see("never drops"); tapOn("Now a new one") }
    @Test fun repairStart() = mend(START) { roundOn("hole", 150.0); snap("m-start-1"); tapOn("Once round", ms = 4200); see("Six marks"); snap("m-start-2"); tapOn("Join the ends", ms = 700); snap("m-start-3"); tick(1500); snap("m-start-4"); see("Mark 6 is mark 1 again"); tapOn("Now a new one") }
    @Test fun repairLast() = mend(LAST) { roundOn("hole", 95.0); see("2 pictures"); snap("m-last-1"); roundOn("hole", 270.0); snap("m-last-2"); see("Four pictures"); tapOn("Now a new one") }
    @Test fun repairHalfTurn() = mend(HALF_TURN) { for ((i, s) in listOf("-3, -2", "-2, -3", "-1, 3").withIndex()) { tapOn("spot $s"); tapOn("Fold the page", ms = 400); if (i == 0) snap("m-ink-half"); tick(1600); snap("m-ink-$i"); see(if (i == 0) "A half turn goes there" else "Just there"); tapOn(if (i < 2) "Another blot" else "One to finish") } }
    @Test fun repairAdds() = mend(ADDS) { dragOn("needle", steps = 24) { Offset(width / 2f, height * 0.2f) to Offset(width / 2f, height * 0.95f) }; snap("m-layers-1"); if (!sees("went through 2")) tapOn("Push for me", ms = 1000); for (k in 2..3) { tapOn("Fold it once more"); tapOn("Push for me", ms = 2600); snap("m-layers-$k"); see("went through ${1 shl k} layers") }; tapOn("Open it", ms = 2500); snap("m-layers-open"); see("8 holes"); tapOn("One more sheet") }

    // ---- the game ----

    /** The order on screen, worked out from what the screen says, and answered. */
    private fun orders(h: Heard, right: Boolean, n: Int, name: String): Boolean { if (sees("Now you give Ella")) { tapOn("up 2"); tapOn("down 0"); snap("$name-order"); tapOn("Punch it, Ella"); snap("$name-ella"); val c = said().firstOrNull { it.startsWith("Holes at") }; val fine = c != null && holes(c, 4).let { Card.FOUR.up(it) == 2 && Card.FOUR.down(it) == 0 }; tapOn(if (fine == right) "Let it through" else "Stop it", ms = 4500); snap("$name-ella-done"); assertEquals(right, last(h).correct); return true }
        val line = words(); val (up, down) = Regex("works (\\d) ways? face up and (\\d) face down").find(line)!!.destructured.let { (a, b) -> a.toInt() to b.toInt() }; val d = said(); val card = if (d.any { it == "cell 24" }) Card.SIX else if (d.any { it == "cell E5" }) Card.FIVE else Card.FOUR; val now = holes(d.first { it.startsWith("Holes at") }, card); val punch = Regex("Punch (\\d)").find(line)!!.groupValues[1].toInt()
        if (!card.can(up, down)) { if (right) { tapOn("No such card"); snap("$name-$n-stamp"); see("Right: no such card") } else { free(card, now, punch); tapOn("Open", ms = 9000); snap("$name-$n-none"); see("no card gives") }; assertEquals(right, last(h).correct); return true }
        if (right) { val best = card.fewest(now, up, down)!!; assertEquals(punch, best.cost); for (c in Card.bits(best.cards[0] xor now)) tapOn("cell " + card.name(c).removePrefix("cell "), ms = 60); if (n == 0) snap("$name-plan"); tapOn("Open", ms = 1500); if (n == 0) snap("$name-run"); tick(6500); snap("$name-$n"); see("They are on the train"); assertTrue(last(h).correct) }
        else { free(card, now, punch); val m = holes(said().first { it.startsWith("Holes at") }.replace("Dots at", ","), card); tapOn("Open", ms = 8000); if (!(card.up(m) == up && card.down(m) == down)) { snap("$name-$n-lost"); see("This one gives"); tapOn("way 2", ms = 700); snap("$name-$n-why"); assertFalse(last(h).correct); tapOn("Show me one"); snap("$name-$n-one"); see("The rings show") } }; return true }
    private fun holes(s: String, n: Int) = holes(s, if (n == 4) Card.FOUR else Card.FIVE)
    private fun holes(s: String, card: Card): Int { val names = (0 until card.size).associateBy { card.name(it) }; return Regex("cell \\d+|[A-E]\\d").findAll(s).mapNotNull { names[it.value] }.fold(0) { m, i -> m or (1 shl i) } }
    private fun free(card: Card, now: Int, punch: Int) = (0 until card.size).filter { now shr it and 1 == 0 }.take(punch).forEach { tapOn("cell " + card.name(it).removePrefix("cell "), ms = 60) }
    @Test fun gameWonAndLost() { val h = open(Mode.PLAY, level = 0.1, seed = 3); for (n in 0..5) { orders(h, n != 1, n, "g-low"); assertEquals(n + 1, h.answers.size); tapOn(if (n < 5) "Next" else "Send", ms = 900) }; tick(2500); snap("g-train"); see("The train leaves"); assertFalse(h.done); tapOn("Another train"); see("face up"); orders(h, true, 6, "g-low"); tapOn("Next"); tapOn("Stop here"); see("home early"); tapOn("Done"); assertTrue(h.done); assertNotNull(h.keep) }
    @Test fun gameToItsHighestStep() { val h = open(Mode.PLAY, level = 0.95, seed = 9); for (n in 0..5) { orders(h, n < 4, n, "g-high"); tapOn(if (n < 5) "Next" else "Send", ms = 900) }; tick(2500); see("The train leaves"); snap("g-train-high"); tapOn("Done"); assertTrue(h.done) }
    @Test fun gameNoSuchCard() { var met = 0; var stamped = false; for (seed in 1..20) { if (met >= 2 && stamped) break; val h = open(Mode.PLAY, level = 0.6, seed = seed); val w = Regex("works (\\d) ways? face up and (\\d) face down").find(words())!!.destructured.let { (a, b) -> a.toInt() to b.toInt() }; if (Card.FOUR.can(w.first, w.second)) { if (!stamped) { tapOn("No such card"); snap("g-stamp-wrong"); see("There is one", "Rings at"); assertFalse(last(h).correct); stamped = true }; continue }; met++; orders(h, met > 1, 0, "g-none") }; assertTrue("met $met orders nobody can fill", met >= 2); assertTrue("a card that can be made was never called impossible", stamped) }

    // ---- asked and proved ----

    @Test fun askEveryKind() { val r = Random(3); for (f in listOf(COUNT_FOLDS, WAYS_ROUND, OPEN_UP, OTHER_HALF, LANDS_ON, FEWEST_MORE, WHAT_FOLLOWS)) for (want in listOf(0.2, if (f == OTHER_HALF) 0.55 else 0.75)) { val p = Makes.of(f, r, want); val h = toTheEnd("ask-$f-${if (want < 0.3) "easy" else "hard"}", "Go on") { ask(p) }; assertEquals(f, last(h).family); if (f == COUNT_FOLDS || f == WAYS_ROUND || f == LANDS_ON) assertNotNull(f, last(h).look) } }
    @Test fun askHandMade() { val h = ask(OtherHalf(HalfFig(P(0, 4), P(0, -4), listOf(P(3, 3), P(2, -2))), grid = false, hand = true)); see("Draw the other half"); snap("a-hand-0"); val c = at("Half a figure"); val n = rule.onAllNodes(androidx.compose.ui.test.hasTestTag("cloth")).fetchSemanticsNodes().first().size; val u = (minOf(n.width, n.height) - 16) / 9.1f; fun o(p: P) = c + Offset((p.x * u).toFloat(), (-p.y * u).toFloat())
        fun draw(ps: List<P>) = stroke(ps.zipWithNext().flatMap { (a, b) -> List(8) { o(a + (b - a) * (it / 8.0)) } } + o(ps.last()))
        draw(listOf(P(0, 4), P(-2, 2), P(-3, -3), P(0, -4))); snap("a-hand-1"); tapOn("Rub it out"); draw(listOf(P(0, 4), P(-3, 3), P(-2, -2), P(0, -4))); tapOn("Fold it", ms = 1500); snap("a-hand-2"); assertTrue(last(h).correct); tapOn("Go on"); assertTrue(h.done)
        val s = ask(OtherHalf(HalfFig(P(0, 4), P(0, -4), listOf(P(3, 3), P(2, -2))), grid = false, hand = true)); draw(listOf(P(0, 4), P(-2, 2), P(-3, -3), P(0, -4))); tapOn("Fold it", ms = 1500); snap("a-hand-3"); assertEquals(last(s).bugAnswers[HALF_TURN], last(s).given) }
    @Test fun askToldInWords() { val h = ask(OpenUp(2, P.O, true)); see("snip the corner where both folds meet"); snap("a-told-0"); tapOn("place 0.0, 0.0"); tapOn("1 hole", ms = 3000); snap("a-told-1"); assertTrue(last(h).correct); see("One hole, in the middle"); val b = ask(WaysRound(Shapes.tidy(listOf(P(-3, -3), P(4, -3), P(-1, 4.5))))); tapOn("one more"); tapOn("one fewer"); tapOn("So many", ms = 4600); snap("a-none"); assertTrue("none and 1 are both true", last(b).correct); see("We count that one")
        val e = ask(OpenUp(1, P(0.0, 0.5))); tapOn("Only this hole", ms = 2500); snap("a-edge"); assertTrue(last(e).correct); see("On the fold the two pieces join up: one hole") }
    /** With 0 or 4 left, "can't tell" is no wrong answer: the learner is asked for both, and that counts as help. */
    @Test fun twoNumbersLeft() { val h = ask(WhatFollows(WhatFollows.Clue.TURNS, 4)); tapOn("The clue can't tell"); assertEquals(0, h.answers.size); see("only two can be"); snap("a-two"); tapOn("0"); tapOn("4"); tapOn("Only these"); assertTrue(last(h).correct); assertEquals(1, last(h).hints); snap("a-two-done")
        val f = ask(WhatFollows(WhatFollows.Clue.FOLDS, 4)); tapOn("The clue can't tell"); assertFalse(last(f).correct); see("Exactly 4") }
    /** Counting right but laying the wrong lines is not the same as being right, and is not taken for a wrong rule. */
    @Test fun rightCountWrongLines() { val p = CountFolds(Shapes.tidy(listOf(P(-3, -4), P(3, -4), P(0, 4.5)))); val wrong = p.cut.lines.indexOfFirst { !it.folds }; val h = ask(p); tapOn("line ${wrong + 1}"); tapOn("Just this line", ms = 1600); snap("a-count"); assertFalse(last(h).correct); assertEquals("1, but not these", last(h).given); see("bare blue here, hanging orange there", "It has 1 line of symmetry") }
    @Test fun proveBoth() { val met = HashSet<String>(); for (seed in 1..12) { val h = open(Mode.PROVE, seed = seed, depth = 3); val twins = has("twins"); for (good in listOf(true, false)) { if (!met.add("$twins $good")) continue; val g = open(Mode.PROVE, seed = seed, depth = 3); if (twins) twins(g, good) else painter(g, good); assertTrue(g.done); assertEquals(2, g.answers.size); assertEquals("${g.answers.map { it.given to it.rightAnswer }}", good, g.answers.all { it.correct }); assertNotNull(last(g).look) }; assertFalse(h.done); if (met.size == 4) break }; assertEquals(4, met.size) }
    private fun twins(h: Heard, good: Boolean) { val n = rule.onAllNodes(androidx.compose.ui.test.hasTestTag("twins")).fetchSemanticsNodes().first(); val from = n.positionInRoot + Offset(n.size.width * 0.33f, n.size.height * 0.60f); val to = at("side 4"); if (good) { dragOn(steps = 12, hold = true) { from to to + Offset(-30f, 60f) }; snap("p-twin-drag"); letGo(); if (!sees("joined, turned, on the 4")) { snap("p-twin-lost"); tapOn("side 4") } } else { tapOn("Flip it"); tapOn("side 4") }; snap("p-twin-$good-0"); tapOn("This shape", ms = 2500); snap("p-twin-$good-1"); assertEquals(good, last(h).correct); tapOn("One more"); tapOn(if (good) "side 5" else "side 3"); tapOn("This shape", ms = 2500); snap("p-twin-$good-2"); assertEquals(good, last(h).correct); tapOn("Done") }
    private fun painter(h: Heard, good: Boolean) { val first = parts(); assertEquals(8, first); if (good) { tapOn("part 1"); tapOn("part 2"); tapOn("Copy it", ms = 1500); snap("p-paint-copying"); tick(3500); see("Could you paint less"); assertEquals(0, h.answers.size); tapOn("part 2"); tapOn("Copy it", ms = 5000); assertEquals("asked to look again: that was help", 1, last(h).hints) } else { tapOn("part 1"); tapOn("part 2"); repeat(2) { tapOn("Copy it", ms = 5000); if (it == 0) tapOn("part 3") } }; snap("p-paint-$good-1"); assertEquals(1, h.answers.size); assertEquals(good, last(h).correct); if (!good) { tapOn("Show me"); snap("p-paint-show") }; tapOn("Another tile"); snap("p-paint-$good-2")
        val n = parts(); if (good) { val m = if (n == 12) 3 else 2; val want = Tile.all().first { it.wedges.size == n && it.name != "square" }; val one = ArrayList<Int>(); for (i in 0 until n) if (i !in want.covered(one.toSet())) one += i; assertEquals(n / m, one.size); one.forEach { tapOn("part ${it + 1}", ms = 60) } } else tapOn("part 1"); tapOn("Copy it", ms = 4000); snap("p-paint-$good-3"); assertEquals(good, last(h).correct); if (!good) { see("Some parts got no paint"); tapOn("Show me"); snap("p-paint-show-2") }; tapOn("Done") }
    private fun parts() = Regex("in (\\d+) parts").find(said().first { it.startsWith("A tile in") })!!.groupValues[1].toInt()

    /** The living picture in frames as the app has them: a door, a window, a wide one and the smallest badge. */
    @Test fun posterInItsFrames() { put { androidx.compose.foundation.layout.Column { for ((w, h) in listOf(200 to 270, 150 to 150, 300 to 130, 80 to 80)) androidx.compose.foundation.layout.Box(Modifier.padding(8.dp).size(w.dp, h.dp)) { G07.Poster(Modifier.fillMaxSize()) } } }; snap("posters"); tick(5200); snap("posters-open"); tick(15000); snap("posters-rest"); assertTrue(sees("A paper shape folded in half")) }
    @Config(qualifiers = SHORT) @Test fun shortPhonePlaysOn() { val h = open(Mode.TEACH, "corner-home", depth = 2); fits("bet"); tapOn("Nowhere"); fits("pull"); tapOn("A on B", ms = 900); snap("short-pull"); fits("pulled", "A sits on"); for (n in listOf("A on D", "A on C", "A stays")) tapOn(n, ms = 900); tapOn("Open it again"); tapOn("So bend it"); snap("short-mend"); fits("mend"); repeat(3) { tapOn("turn AD left") }; tapOn("Next: its hole"); snap("short-hole"); fits("hole"); assertFalse(h.done)
        open(Mode.PLAY, level = 0.1); tapOn("cell A1"); snap("short-game"); fits("game"); open(Mode.TEACH, "every-try", depth = 3); repeat(4) { tapOn("Next line") }; snap("short-tries"); fits("tries"); for (f in listOf(COUNT_FOLDS, WAYS_ROUND, OPEN_UP, OTHER_HALF, LANDS_ON, WHAT_FOLLOWS)) { ask(Makes.of(f, Random(4), 0.6)); fits(f); careless(h2()); snap("short-ask-$f"); fits("$f, answered") } }
    private fun h2(): Heard = heardNow
    private lateinit var heardNow: Heard
    @Test fun stillShowsTheEnds() { val h = ask(CountFolds(Shapes.tidy(regular(4))), still = true); tapOn("line 1"); tapOn("Just this line", ms = 100); snap("still-fold"); assertEquals(1, h.answers.size); ask(OpenUp(3, P(0.75, 0.25)), still = true); tapOn("Only this hole", ms = 200); snap("still-open"); see("8 layers, so 8 holes") }
}
