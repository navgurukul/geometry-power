package org.navgurukul.geometry.g10

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.bench.Heard
import org.navgurukul.geometry.bench.TopicBench
import org.navgurukul.geometry.bench.dragOn
import org.navgurukul.geometry.bench.letGo
import org.navgurukul.geometry.bench.roundOn
import org.navgurukul.geometry.bench.sees
import org.navgurukul.geometry.bench.offers
import org.navgurukul.geometry.bench.tapOn as pressOn
import org.navgurukul.geometry.bench.type
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Gauge
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.Sight
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.Mode
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.quoted
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Tilt
import org.robolectric.annotation.Config
import kotlin.math.abs
import kotlin.random.Random

/** Every way in, every repair, the game, the questions and the proof, played by hand to their ends. */
class G10Test : TopicBench(G10) {
    private fun said(tag: String): String = rule.onNodeWithTag(tag).fetchSemanticsNode().config[SemanticsProperties.ContentDescription].joinToString()
    private fun numbers(t: String) = Regex("\\d+(\\.\\d+)?").findAll(t).map { it.value }.toList()
    private fun must(text: String) = assertTrue("not on screen: '$text'. On screen: ${words()}", sees(text))
    /** Off while a play-through runs again with other seeds: the pictures are the same ones. */
    private var pics = true
    private fun pic(name: String) { if (!pics) return; shoot(name); tick(300); shoot(name) }
    private fun snap(name: String) { if (pics) shoot(name) }
    private fun lacks(text: String) = assertFalse("should not be on screen: '$text'. On screen: ${words()}", sees(text))
    /** A button that is there, but does not work before something was done. */
    private fun waits(name: String) { must(name); assertFalse("'$name' works before anything was done", offers(name)) }

    /** Taps, and then reads the main words as a learner would: at most two sentences, in at most two lines, or three when the letters are large. On a short phone nothing may be cut off either. */
    private fun tapOn(name: String, nth: Int = 0, ms: Long = 400) { pressOn(name, nth, ms); caption(); if (strict) fits("after '$name'") }
    private var strict = false
    private val main = SemanticsMatcher("the main words") { n -> generateSequence(n.parent) { it.parent }.take(3).any { it.config.contains(SemanticsProperties.LiveRegion) } && n.config.getOrNull(SemanticsActions.GetTextLayoutResult) != null }
    private fun caption() { var all = 0; var said = 0; for (n in rule.onAllNodes(main, useUnmergedTree = true).fetchSemanticsNodes()) { val out = ArrayList<TextLayoutResult>(); n.config[SemanticsActions.GetTextLayoutResult].action!!(out); val text = n.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text } ?: continue; val most = if (font > 1.15f) 3 else 2
        all += out[0].lineCount; said += Regex("[.?!…](?=['’]? |['’]?$)").findAll(text).count(); if (out[0].lineCount > most) long += "${out[0].lineCount} lines: $text"; if (all > most + 1) long += "the words push the scene down: $text" }; if (said > 3) long += "$said sentences: ${words().take(200)}" }
    private val long = LinkedHashSet<String>()
    @After fun wordsWereShort() = assertTrue(long.joinToString("\n"), long.isEmpty())

    /** Every question and every answer to it, as generated, measured at the width of a small phone: two lines at most. */
    @Test fun everySentenceTakesTwoLines() { val r = Random(8); val texts = LinkedHashSet<String>(); for (f in Fam.ALL) repeat(500) { val q = Make.one(f, r); for (d in 1..4) texts += q.say(d); for (g in listOf(q.answer) + q.bugAnswers.values) texts += told(q, g) }; for (l in listOf(Life.SHOP, Life.BUILD, Life.FARM, Life.SPORT, Life.COOKING)) repeat(60) { Make.story(r, World(), l)?.let { texts += it.story!! } }; for (g in listOf("40+50", "60+80", "70+70")) texts += told(BothCorners(40), g); for (g in listOf("20", "75", "200")) for (w in listOf(false, true)) texts += told(MarkLaunch(30, w), g)
        val over = ArrayList<String>(); assertTrue(texts.size > 300); put { val m = rememberTextMeasurer(); val d = LocalDensity.current; remember { for (t in texts) { val n = m.measure(quoted(kept(t), Hue.glow), sans(19.sp, Hue.ink, FontWeight.SemiBold), constraints = Constraints(maxWidth = with(d) { 324.dp.roundToPx() })).lineCount; if (n > 2) over += "$n lines: $t" } } }; assertTrue(over.joinToString("\n"), over.isEmpty()) }

    /** Opens one question of our own choice. */
    private fun ask(q: Q, seed: Int = 3, depth: Int = 2, still: Boolean = false, level: Double = 0.4): Heard { val h = Heard(); val r = Random(seed); val s = Stage(Mode.ASK, World(), r, still, 0.6, { level }, report = { h.answers += it }, finish = { h.done = true; h.keep = it }, topic = "g10", depth = depth, poser = { x -> h.poses++; Sight.fresh().next(r, x) }, room = { k, t -> Gauge.fresh(k).slack(t) }, estimate = { k, a, b -> h.estimates += Triple(k, a, b) })
        put { CompositionLocalProvider(LocalStill provides still) { G10.Ask(s, q) } }; return h }
    /** Gives [text], one of the answers a [q] can have, with the controls it offers. */
    private fun give(q: Q, text: String) { when (q) { is MatchPair -> for (t in text.split(" ")) tapOn(if (q.arcs) "Side $t" else "Corner $t", ms = 200)
            is IsIt -> if (text == "none") tapOn("None match") else { for (t in text.split(" ")) tapOn("Side $t", ms = 200); tapOn("Done"); if (q.sides.size == 3 && text.length == 5) { must("every"); tapOn("Done") } }
            is Often -> tapOn(Often.truthWord(text)); is Both -> { val ways = text.split(" or ").map { it.split("+") }; for ((i, w) in ways.withIndex()) { if (i > 0) tapOn("another way"); for ((j, n) in w.withIndex()) { tapOn("Way ${i + 1}" + if (q is BothCorners) ", ${if (j == 0) "one" else "the other"} corner" else "", ms = 100); type(n) } }; tapOn("Done") }
            is FromTop -> if (q.ask == FromTop.Ask.WHERE) { tapOn("On BC, " + if (text == "middle") "in the middle" else text); must(if (text == "middle") "in the middle" else text.replace("near", "nearer")); tapOn("It lands here") } else { type(text); tapOn("Done") }; else -> { type(text); tapOn("Done") } }; tick(1800) }
    /** Reads whatever question is on screen, as a learner must, and answers it truly. */
    private fun solve() { val t = said("ask"); val names = Regex("Triangle ([A-Z]{3})").find(t)?.groupValues?.get(1) ?: "ABC"; val n = numbers(t).map { it.toDouble().toInt() }
        when { "wear the same mark" in t -> if ("Sides" in t) for (c in names.drop(1)) tapOn("Corner $c", ms = 200) else for (i in 1..2) tapOn("Side ${facing(names, i)}", ms = 200)
            "AB and AC match. Corner" in t -> { type("${if ("Corner A" in t) (180 - n[0]) / 2 else 180 - 2 * n[0]}"); tapOn("Done") }
            "degrees and corner" in t -> { val s = IsIt.matched(n[0], n[1], names); if (s.isEmpty()) tapOn("None match") else { for (x in s) tapOn("Side $x", ms = 200); tapOn("Done") } }
            else -> throw AssertionError("cannot read: $t") }; tick(1800) }
    private fun end(h: Heard, vararg families: String) { must("Go on"); assertFalse(h.done); tapOn("Go on"); assertTrue("never finished: ${words()}", h.done); assertEquals(families.toList(), h.answers.map { it.family }); h.keep?.let { assertTrue(it.words.isNotBlank()) } ?: throw AssertionError("nothing to keep") }

    // ------------------------------------------------------------------------------------------------ hang it level

    private fun ropes(): Pair<Int, Int> { val n = numbers(said("rig").substringAfter("left rope is")).map { it.toInt() }; return n[0] to n[1] }
    /** Taps rope through the clip until both sides match. */
    private fun even() { repeat(30) { val (a, b) = ropes(); if (a == b) return; tapOn(if (a < b) "more for the left" else "more for the right", ms = 60) }; throw AssertionError("never level: ${ropes()}") }
    /** The two corners at the bar, as the sign itself says them. */
    private fun ends() = numbers(said("rig").substringAfter("at the bar are")).map { it.toInt() }
    /** Hang it level, to its end. Each depth begins with a question of its own. */
    private fun hang(h: Heard) { val d = h.depth; if (h.still) tick(300)
        when (d) { 1 -> { bet(d); match(d) }; 2 -> { back(d, "Sleeves hide the ropes"); match(d) }; else -> { which(); fan(); back(d, "Now the ropes are hidden"); all() } }
        must("bench"); pic("p-rope$d-ask"); solve(); pic("p-rope$d-told"); must("isosceles"); assertTrue(h.answers.single().correct); assertTrue(h.answers.single().look != null); end(h, Fam.MATCH); assertTrue(h.keep!!.example.contains("corners")) }
    private fun bet(d: Int) { must("weighted string"); lacks("Now put it right"); tapOn("On the bar, near B", ms = 300); snap("p-rope$d-0"); tick(900); pic("p-rope$d-1"); must("middle"); tapOn("Now put it right"); tick(1500) }
    private fun match(d: Int) { must("put the sign right"); waits("Go on"); val (a, b) = ropes(); assertTrue("nothing to do", a != b); snap("p-rope$d-2"); even(); tick(1600); must("else matches"); waits("Go on"); lacks("same ropes, same corners"); lacks("AB = AC"); pic("p-rope$d-3"); tapOn("The bar"); must("level"); tapOn("The string on the bar"); must("square-on"); tapOn("The corner at the hook"); must("odd"); waits("Go on"); tapOn("The corner at B"); pic("p-rope$d-4"); val line = if (d == 1) "same ropes, same corners" else "AB = AC"; must(line)
        // Pulled apart again, the line goes and nothing else moves.
        tapOn("more for the left"); lacks(line); must("Bring them back"); even(); tick(1200); must(line); tapOn("Go on") }
    private fun back(d: Int, begins: String) { must(begins); tick(600); pic("p-rope$d-5"); waits("Sleeves off"); assertTrue("the ropes keep their secret, and there is something to do", said("rig").let { "Sleeves hide" in it && "rope is" !in it } && ends().let { (b, c) -> b != c })
        tapOn("more for the left", ms = 60); if (ends().let { (b, c) -> b != c }) waits("Sleeves off"); var i = 0; while (!said("rig").contains("The bar is level")) { val (b, c) = ends(); tapOn(if (b > c) "more for the left" else "more for the right", ms = 60); assertTrue(i++ < 40) }; tick(400); lacks("AB = AC"); tapOn("Sleeves off", ms = 1800); pic("p-rope$d-6"); must("AB = AC"); val (a, b) = ropes(); assertEquals(a, b); tapOn("Go on") }
    /** Three strings that look alike. Every one is tried: what it says is measured here again from the ropes. */
    private fun which() { must("Which one halves the corner"); lacks("median"); assertFalse("nothing is measured yet", "°" in words()); waits("Next"); pic("p-rope3-0"); tapOn("String 3"); must("cuts it into"); val parts = Regex("into (\\d+)° and (\\d+)°").find(words())!!.groupValues.drop(1).map { it.toInt() }; assertTrue("$parts", abs(parts[0] - parts[1]) > 5); waits("Next"); pic("p-rope3-0b"); tapOn("String 2"); must("halves it"); pic("p-rope3-0c"); tapOn("Next")
        must("square-on"); waits("Go on"); tapOn("String 2"); must("meets the bar at"); waits("Go on"); pic("p-rope3-0d"); tapOn("String 1"); if (!sees("90°")) { must("meets the bar at"); tapOn("String 3") }; must("90°"); must("middle"); pic("p-rope3-0e"); tapOn("Go on") }
    private fun fan() { must("three rules"); pic("p-rope3-7"); waits("Go on"); assertTrue(words() + onScreen(), sees("lands 187 cm") || sees("lands 13 cm")); even(); tick(1500); pic("p-rope3-8"); must("median"); tapOn("Go on") }
    private fun all() { must("Three bars"); waits("Go on"); pic("p-rope3-9"); tapOn("Hang it by C", ms = 500); snap("p-rope3-9b"); tick(1200); pic("p-rope3-10"); must("equilateral"); tapOn("Go on") }
    @Test fun hangItLevel() { for (depth in 1..3) hang(open(Mode.TEACH, "two-ropes", depth = depth, seed = depth + 1)) }
    /** The string to take can be tapped on the picture too, and a finger's pull does nothing to a bar that hangs fast. */
    @Test fun aStringIsPickedByFinger() { open(Mode.TEACH, "two-ropes", depth = 3, seed = 2); val was = said("rig"); dragOn("rig", steps = 20) { Offset(width * 0.3f, height * 0.5f) to Offset(width * 0.3f, height * 0.7f) }; assertEquals(was, said("rig")); lacks("cuts it"); for (i in 3..7) if (!sees("cuts it") && !sees("halves it")) dragOn("rig", steps = 2) { Offset(width * i / 10f, height * 0.55f).let { it to it } }; caption(); assertTrue(words(), sees("cuts it") || sees("halves it")) }
    @Test fun aFingerPullsTheRope() { val h = open(Mode.TEACH, "two-ropes", depth = 1, seed = 3); tapOn("On the bar, near C", ms = 1500); tapOn("Now put it right"); tick(1500); val (a, b) = ropes(); dragOn("rig", steps = 8, hold = true) { val s = if (a < b) Offset(width * 0.35f, height * 0.4f) else Offset(width * 0.65f, height * 0.4f); s to s + Offset(if (a < b) -60f else 60f, 60f) }; shoot("p-pull"); val (c, _) = ropes(); assertTrue("$a to $c", if (a < b) c > a else c < a); rule.runOnIdle { };  assertFalse(h.done) }
    /** In sixty small steps, right through the match and out on the other side: a slow finger gets as far as a quick one. */
    @Test fun aSlowFingerPullsThrough() { open(Mode.TEACH, "two-ropes", depth = 1, seed = 3); tapOn("On the bar, near C", ms = 1500); tapOn("Now put it right"); tick(1500); val (a, b) = ropes(); val even = (a + b) / 2; var met = false; var far = 0
        for (pull in 1..4) { dragOn("rig", steps = 60) { val x = if (a < b) 0.35f else 0.65f; val s = Offset(width * x, height * 0.35f); s to s + Offset(if (a < b) -36f else 36f, 66f) }; val (c, _) = ropes(); if (c == even) met = true; far = if (a < b) c - even else even - c }; assertTrue("it never got past the match: ${ropes()}", far > 8 || met && far > 0) }
    @Test fun whoWaitsIsShownWhichRopeToPull() { open(Mode.TEACH, "two-ropes", depth = 1, seed = 3); tapOn("On the bar, near C", ms = 1500); tapOn("Now put it right"); tick(6500); shoot("p-hint") }

    /** A scene that rests must wake when the rope is moved by a button. */
    @Test fun aRestingBarStillSettles() { val rig = Rig(200.0, 174.0, 214.0); val s = Stage(Mode.TEACH, World(), Random(1), false, 0.6, { 0.4 }, report = {}, finish = {}, topic = "g10", depth = 2, poser = { Sight.fresh().next(Random(1), it) }, room = { k, t -> Gauge.fresh(k).slack(t) }, estimate = { _, _, _ -> })
        put { androidx.compose.foundation.layout.BoxWithConstraints { HangView(s, rig, Show()) } }; tick(14000); rule.runOnIdle { rig.step(-40) }; tick(200); assertTrue("it swings", abs(rig.swing) > 1); tick(7000); assertTrue("left hanging at ${rig.swing}", abs(rig.swing) < 0.2f) }

    // ------------------------------------------------------------------------------------------------ the other ways in

    /** Go round the back, to its end. Someone new traces the sign; someone who comes back must make it look the same from behind with the ropes covered. */
    private fun behind(h: Heard, rule: Boolean = false) { val d = h.depth; if (d <= 3) { must("pane of glass"); tapOn("Trace it for me"); must("round the back"); lacks("Make it fit"); pic("p-back3-walk"); tapOn("Walk round the back", ms = 2500); must("not"); pic("p-back3-behind"); tapOn("Make it fit"); snap("p-back3-fit")
            waits("Why?"); fitIt(); must("It fits"); tick(600); pic("p-back3-fits"); tapOn("See the front", ms = 2500); tapOn("Why?"); front(d) }
        else {
            fun corners() = Regex("left corner is (\\d+) degrees, the right one (\\d+)").find(said("behind"))!!.groupValues.drop(1).map { it.toInt() }
            must("look the same from behind"); waits("Walk round"); assertTrue(said("behind"), "Cloth hides" in said("behind")); assertFalse("the ropes keep their secret", "rope is" in said("behind")); pic("p-back4-set"); val (b, c) = corners(); tapOn(if (b > c) "more for the left" else "more for the right"); val (b1, c1) = corners(); tapOn("Walk round", ms = 700); snap("p-back4-way"); tick(2600); must("another picture"); assertEquals("left and right change places", listOf(c1, b1), corners()); pic("p-back4-behind"); lacks("Uncover"); tapOn("Back to the front", ms = 3200); must("must the corners do"); assertEquals(listOf(b1, c1), corners())
            repeat(30) { val (x, y) = corners(); if (x != y) tapOn(if (x > y) "more for the left" else "more for the right", ms = 60) }; tapOn("Walk round", ms = 3200); must("same from behind"); pic("p-back4-same"); tapOn("Uncover the ropes", ms = 1500); must("matching ropes"); pic("p-back4-off"); tapOn("Why?")
            must("We only know that the corners match"); tapOn("one bar"); tapOn("AB and AC look the same"); must("not a reason"); tapOn("∠B = ∠C"); tapOn("one picture"); tapOn("AB = AC", ms = 700); pic("p-back4-back"); tapOn("Go on"); front(d) }
        if (rule) { tapOn("AAA"); must("only the shape"); tapOn("ASA"); must("show"); lacks("Go on"); tapOn("SAS"); must("shared"); pic("p-back4-rule"); tapOn("Go on") }
        pic("p-back$d-ask"); solve(); pic("p-back$d-told"); assertTrue(h.answers.single().correct); end(h, Fam.ISIT) }
    private fun fitIt() { repeat(30) { val t = said("behind"); if ("The tracing fits" in t) return; val (l, r) = numbers(t.substringAfter("left rope is")).map { it.toInt() }; tapOn(if (l < r) "more for the left" else "more for the right", ms = 60) }; throw AssertionError("never fits: ${said("behind")}") }
    private fun front(d: Int) { must("The ropes match"); tapOn("they look the same"); must("not a reason"); tapOn("the bar is level"); must("no reason"); tapOn("one picture"); must("what makes it so"); tapOn("one hook"); tapOn("AB = AC"); pic("p-back$d-why"); lacks("Go on"); tapOn("one picture"); tapOn("∠B = ∠C"); must("must"); pic("p-back$d-why2"); tapOn("Go on") }
    @Test fun goRoundTheBack() { behind(open(Mode.TEACH, "behind", depth = 3, seed = 7)); behind(open(Mode.TEACH, "behind", depth = 4, seed = 8, knows = setOf("g17")), rule = true) }
    /** The glass is traced by hand, one stroke does not also carry it round, and the arrows mean what is left and right on the screen, from behind as well. */
    @Test fun theGlassIsCarriedByHand() { open(Mode.TEACH, "behind", depth = 3, seed = 7); dragOn("behind", steps = 30) { Offset(width / 2f, 80f) to Offset(width * 0.18f, height * 0.42f) }; shoot("p-back-trace"); must("Trace it for me"); tapOn("Trace it for me")
        dragOn("behind", steps = 10, hold = true) { Offset(width * 0.3f, height * 0.6f) to Offset(width * 0.55f, height * 0.6f) }; pic("p-back3-half"); assertTrue(said("behind"), "from the side" in said("behind")); letGo(); tapOn("Walk round the back", ms = 2500); tapOn("Make it fit")
        fun left() = numbers(said("behind").substringAfter("left rope is"))[0].toInt()
        assertTrue("from behind" in said("behind")); val was = left(); tapOn("5 more for the left rope"); assertEquals(said("behind"), was + 5, left()) }

    private fun crossing() = Regex("bar at (\\d+)").find(said("farm"))!!.groupValues[1].toInt()
    private fun peg() = Regex("Your peg is at (\\d+)").find(words())!!.groupValues[1].toInt()
    private fun pegTo(x: Int) { repeat(90) { if (peg() == x) return; tapOn(if (peg() < x) "Peg one to the left" else "Peg one to the right", ms = 30) }; throw AssertionError("peg stuck at ${peg()}") }
    private fun level(x: Int) { waits("At the peg"); repeat(40) { val now = crossing(); if (now == x) { tick(100); if (offers("At the peg")) { tapOn("At the peg"); return } }; tapOn(if (now > x) "Left end up" else "Right end up", ms = 40) }; throw AssertionError("cannot level: ${words()}") }
    /** Is this ground level, to its end. Whoever comes back is told true level first, and asked for the string. */
    private fun farm(h: Heard) { val d = h.depth; if (d >= 3) { val here = crossing(); val true0 = Regex("On level ground it hangs at (\\d+)").find(words())!!.groupValues[1].toInt(); must("crosses at $here"); waits("Swap the feet"); pic("p-farm3-know"); val want = 2 * true0 - here; tapOn("Ring two to the right"); repeat(40) { val at = 52 + 2 * it; if (at < want) tapOn("Ring two to the right", ms = 20) }; repeat(40) { val at = 52 - 2 * it; if (at > want) tapOn("Ring two to the left", ms = 20) }; tapOn("Swap the feet", ms = 1500); assertEquals("a level turned round", want, crossing()); must("as you said"); must("half way"); pic("p-farm3-seen"); tapOn("Another frame"); must("Another bad frame") }
        val one = crossing(); tapOn("Mark it"); if (d < 3) { must("feet change places"); waits("Swap the feet"); assertFalse("no number on the bar is below nought", "\u2212" in words() + said("farm")); pic("p-farm-guess"); tapOn("Same place") }; tapOn("Swap the feet", ms = 250); snap("p-farm-flip"); tick(1200); must("It moved from"); val n = Regex("moved from (\\d+) to (\\d+)").find(words())!!.groupValues.drop(1).map { it.toInt() }; assertEquals(one, n[0]); tapOn("Mark it"); must("level"); waits("Try this peg"); pic("p-farm-half"); val half = (n[0] + n[1]) / 2
        // First a peg that is wrong: the frame itself shows it. The second time it is said how to find the right one.
        tapOn("Peg one to the left"); for (off in listOf(5, -6)) { pegTo(half + off); tapOn("Try this peg"); level(half + off); tapOn("Swap the feet", ms = 1500); must("It moved to"); lacks("It stays"); tapOn("It moved to"); must(if (off == 5) "Level is as far from" else "Go half of them") }
        pegTo(half); tapOn("Try this peg"); pic("p-farm-level"); level(half); pic("p-farm-true"); tapOn("Swap the feet", ms = 1500); must("It stays"); tapOn("It stays")
        must("equal legs"); lacks("Go on"); tapOn("Mark it"); tapOn("Swap the feet", ms = 1500); tapOn("Mark it"); must("middle"); pic("p-farm-equal"); tapOn("Go on"); pic("p-farm-ask"); solve(); assertTrue(h.answers.single().correct); end(h, Fam.FILL); assertEquals("their own marks are kept", "marks at ${n[0]} and ${n[1]}: level at $half", h.keep!!.example) }
    @Test fun isThisGroundLevel() { for (depth in 2..3) farm(open(Mode.TEACH, "farm-level", depth = depth, seed = 1 + depth)) }
    /** The ground is lifted in sixty small steps: it goes through the catch at the peg and out again. */
    @Test fun aSlowFingerLiftsTheGround() { open(Mode.TEACH, "farm-level", depth = 2, seed = 5); tapOn("Mark it"); tapOn("Same place"); tapOn("Swap the feet", ms = 1500); tapOn("Mark it"); val a = crossing(); dragOn("farm", steps = 60) { Offset(width * 0.2f, height * 0.42f) to Offset(width * 0.62f, height * 0.42f) }; val p = peg(); must("Your peg is at"); tapOn("Try this peg"); val up = a > p; dragOn("farm", steps = 60) { Offset(width * 0.15f, height * 0.9f) to Offset(width * 0.15f, height * (if (up) 0.35f else 1.3f)) }; assertTrue("the string stood at $a, the peg is at $p, and it only got to ${crossing()}", if (up) crossing() < p else crossing() > p) }
    @Test fun aRealTableAnswers() { val h = open(Mode.TEACH, "farm-level", depth = 2, seed = 5, tilt = Tilt(0.0, 80.0, 3.0)); wayToEqual(); tapOn("Use a real table"); must("obeys your table"); lacks("Go on"); pic("p-farm-real"); tapOn("Mark it"); tapOn("Swap the feet", ms = 1500); tapOn("Mark it"); must("leans by about 3°"); tapOn("Go on"); solve(); tapOn("Go on"); assertTrue(h.done) }
    private fun wayToEqual() { tapOn("Mark it"); tapOn("At the middle"); tapOn("Swap the feet", ms = 1500); val n = Regex("moved from (\\d+) to (\\d+)").find(words())!!.groupValues.drop(1).map { it.toInt() }; tapOn("Mark it"); val x = (n[0] + n[1]) / 2; repeat(90) { val at = Regex("Your peg is at (\\d+)").find(words())!!.groupValues[1].toInt(); if (at != x) tapOn(if (at < x) "Peg one to the left" else "Peg one to the right", ms = 30) }; tapOn("Try this peg")
        dragOn("farm", steps = 40) { val up = n[0] > n[1]; Offset(width * 0.15f, height * 0.9f) to Offset(width * 0.15f, height * (if (up) 0.6f else 1.15f)) }; repeat(60) { val now = Regex("bar at (\\d+)").find(said("farm"))!!.groupValues[1].toInt(); if (now != x) tapOn(if (now > x) "Left end up" else "Right end up", ms = 40) }; tapOn("At the peg"); tapOn("Swap the feet", ms = 1500); tapOn("It stays"); tapOn("Mark it"); tapOn("Swap the feet", ms = 1500); tapOn("Mark it") }

    /** Throw it straight across, to its end. */
    private fun toss(h: Heard) { if (!h.still) { must("straight across"); snap("p-toss-0") }; var n = 0; while (!sees("Take away the odd one")) { tick(500); assertTrue(n++ < 20) }; must("match"); pic("p-toss-1"); tapOn("Take away"); tapOn("Share the rest"); pic("p-toss-2"); tapOn("My turn", ms = 2500); val top = Regex("Corner A is (\\d+)").find(said("toss"))!!.groupValues[1].toInt()
        tapOn("The ring on side AB"); snap("p-toss-3"); tapOn("To corner A", ms = 1500); must("meet at A"); tapOn("The ring on side AB"); tapOn("To corner B", ms = 1500); must("touches"); pic("p-toss-4"); tapOn("The ring on side AB"); tapOn("To corner A", ms = 1500); must("Side AB does not touch corner C"); tapOn("The ring on side AB"); tapOn("To corner C", ms = 1500); must("is left for the two"); type("${180 - top}"); tapOn("Done"); must("both"); type("${(180 - top) / 2 + 1}"); tapOn("Done"); must("must make ${180 - top}°"); type("1"); tapOn("Done"); must("two equal parts"); type("${(180 - top) / 2}"); tapOn("Done"); must("Yes"); tapOn("Go on")
        must("Now two corners match"); pic("p-toss-5"); tapOn("The mark on corner B"); tapOn("To side BC", ms = 1500); must("touches"); tapOn("The mark on corner B"); tapOn("To side AC", ms = 1500); tapOn("The mark on corner C"); tapOn("To side AB", ms = 1500); must("AB = AC"); pic("p-toss-6"); tapOn("Now all alone"); solve(); pic("p-toss-7"); assertTrue(h.answers.single().correct); end(h, Fam.FILL) }
    @Test fun throwItAcross() = toss(open(Mode.TEACH, "across", seed = 6))

    /** Draws a triangle with a finger, corner to corner, in the middle of the paper. */
    private fun sketch(ps: List<P>) { fun Offset.o(p: P) = this + Offset(p.x.toFloat(), -p.y.toFloat())
        for (i in 0..2) dragOn("sketch", steps = 16) { center.o(ps[i]) to center.o(ps[(i + 1) % 3]) } }
    private fun mid(ps: List<P>) = ps.map { it - (ps[0] + ps[1] + ps[2]) / 3.0 }
    /** Taps a place for the third corner: [along] of the drawn side's length from [from] (-1 its left end, 0 its middle, 1 its right end), [by] degrees from the side. */
    private fun corner(from: Int, along: Double, by: Double) { val t = said("place"); val lean = Regex("leans (\u2212?)(\\d+)").find(t)!!.let { (if (it.groupValues[1].isEmpty()) 1 else -1) * it.groupValues[2].toDouble() }; dragOn("place", steps = 2) { val l = 0.32f * minOf(width, height); val e = center + Offset((l / 2 * from * kotlin.math.cos(Math.toRadians(lean))).toFloat(), (-l / 2 * from * kotlin.math.sin(Math.toRadians(lean))).toFloat()); val a = Math.toRadians(lean + by); val o = e + Offset((along * l * kotlin.math.cos(a)).toFloat(), (-along * l * kotlin.math.sin(a)).toFloat()); o to o }; caption() }
    /** One side is there: misses first, then a place where it is one of the pair, and one where it is the odd side. */
    private fun places(first: Int) { must("One side is drawn"); lacks("This one"); pic("p-place-0"); corner(-1, 0.6, 120.0); tapOn("This one"); must("no two sides match"); pic("p-place-1"); lacks("Another way"); corner(0, 0.1, 40.0); tapOn("This one"); must("almost one line")
        fun one(kind: Int) = if (kind == 0) corner(0, 0.5, 90.0) else corner(if (kind == 1) -1 else 1, 1.03, if (kind == 1) 100.0 else 75.0)
        one(first); tapOn("This one"); must(if (first == 0) "the drawn side is the odd one" else "the drawn side is one of them"); pic("p-place-2"); tapOn("Another way"); must(if (first == 0) "must be one of the two" else "must be the odd one"); lacks("This one"); one(first); tapOn("This one"); must("again"); lacks("every place"); one(if (first == 0) 2 else 0); tapOn("This one"); must("Two sides match"); pic("p-place-3"); tapOn("Show every place", ms = 1600); must("on this line or these two circles"); pic("p-place-4"); tapOn("Go on") }
    /** Not that one again, to its end: two, three or four drawings, each unlike the last. */
    private fun draw(h: Heard) { val d = h.depth; val roof = mid(iso(60.0 - 16, 400.0)); if (d < 3) { must("Draw a triangle"); waits("This one"); sketch(roof); pic("p-draw-0"); tapOn("This one"); must("roof"); pic("p-draw-1"); tapOn("Hang it"); sketch(roof); tapOn("This one"); must("bottom again"); assertFalse(h.done); sketch(roof.map { spin(it, P.O, 100.0) }); tapOn("This one"); tapOn("Hang it") } else places(h.answers.size)
        if (d >= 2) { must("square"); sketch(mid(iso(93.0, 420.0)).map { spin(it, P.O, 30.0) }); tapOn("This one"); must("square"); pic("p-draw-2"); tapOn("Hang it") }
        if (d >= 3) { must("wider"); sketch(mid(bySides(420.0, 230.0, 330.0))); tapOn("This one"); must("closest"); pic("p-draw-3"); tapOn("Draw instead"); sketch(mid(iso(125.0, 460.0)).map { spin(it, P.O, 200.0) }); tapOn("This one"); must("wide"); tapOn("Hang it") }
        pic("p-draw-4"); waits("Go on"); repeat(4) { if (sees("Turn the next one")) tapOn("Turn the next one", ms = 1100) }; must("every"); pic("p-draw-5"); tapOn("Go on"); solve(); assertTrue(h.answers.single().correct); end(h, Fam.MATCH) }
    @Test fun notThatOneAgain() { for (depth in 1..3) { val h = open(Mode.TEACH, "draw-odd", depth = depth, seed = 7); draw(h); assertEquals("one look for each drawing handed in", listOf(3, 4, 7)[depth - 1], h.estimates.size) } }
    /** Three misses, and the places show faintly: nobody is left guessing. */
    @Test fun whoKeepsMissingAPlaceIsShownWhere() { open(Mode.TEACH, "draw-odd", depth = 3, seed = 7); for (by in listOf(120.0, 135.0)) { corner(-1, 0.6, by); tapOn("This one"); must("no two sides match"); lacks("circle") }; corner(-1, 0.6, 110.0); tapOn("This one"); must("on the dotted line, or on a circle"); pic("p-place-help"); corner(0, 0.5, 90.0); tapOn("This one"); must("the drawn side is the odd one"); tapOn("Another way"); lacks("circle"); repeat(3) { corner(0, 0.5, 90.0); tapOn("This one") }; must("one of the circles"); pic("p-place-help2"); corner(-1, 1.0, 100.0); tapOn("This one"); must("the drawn side is one of them") }
    @Test fun aSidePairedFirst() { open(Mode.TEACH, "draw-odd", depth = 3, seed = 3); places(1) }
    private fun lengths() = Regex("AB is (\\d+), BC is (\\d+), CA is (\\d+)").find(onScreen())!!.groupValues.drop(1).map { it.toInt() }
    @Test fun cornersCanBePulledInstead() { val h = open(Mode.TEACH, "draw-odd", depth = 1, seed = 2); tapOn("Pull corners instead"); pic("p-draw-board"); waits("This one"); assertFalse(h.done); dragOn("point C", steps = 20) { center to center + Offset(70f, 0f) }; var n = 0; while (!sees("Two sides match now")) { dragOn("point C", steps = 6) { center to center + Offset(if (n % 8 < 4) -46f else 40f, if (n % 3 == 0) 40f else -30f) }; assertTrue("never matched: ${words()}", n++ < 60) }; pic("p-draw-board2")
        // Out of the catch again in small steps, and only the corner in the hand has moved.
        val (ab, _, _) = lengths(); for ((x, y) in listOf(60f to 60f, 60f to -60f, -70f to 20f)) if (sees("Two sides match now")) dragOn("point C", steps = 60) { center to center + Offset(x, y) }; lacks("Two sides match now"); assertEquals("a corner that nobody held has moved", ab, lengths()[0]); n = 0; while (!sees("Two sides match now")) { dragOn("point C", steps = 6) { center to center + Offset(if (n % 8 < 4) -46f else 40f, if (n % 3 == 0) 40f else -30f) }; assertTrue(n++ < 60) }; tapOn("This one"); tapOn("Hang it"); must("not") }

    /** The pegs as they are now: free, mine and Ella's. */
    private fun pegs(): Triple<List<Int>, List<Int>, List<Int>> { val f = ArrayList<Int>(); val m = ArrayList<Int>(); val e = ArrayList<Int>(); for (i in 0 until Pegs.N) { val n = "Peg ${"ABCD"[Pegs.col(i)]}${Pegs.row(i) + 1}, "; if (sees(n + "free")) f += i else if (sees(n + "yours")) m += i else e += i }; return Triple(f, m, e) }
    private fun peg(i: Int, ms: Long = 1100) = tapOn("Peg ${"ABCD"[Pegs.col(i)]}${Pegs.row(i) + 1}", ms = ms)
    /** Four ringed pegs, one of them safe. [miss]: first the others, one after the other. */
    private fun riddle(miss: Int) { must("Take the safe one"); lacks("Now play"); val (free, mine, hers) = pegs(); val on = mine + hers; assertEquals(4, on.size); val lit = free.filter { sees("Peg ${"ABCD"[Pegs.col(it)]}${Pegs.row(it) + 1}, free, ringed") }; assertEquals(4, lit.size); val (ok, bad) = lit.partition { Pegs.among(on + it).isEmpty() }; assertEquals(1, ok.size); pic("p-peg-riddle")
        tapOn("Swing a thread"); peg(on[0], 200); peg(bad[0], 300); must("equally far"); tapOn("Back to the pegs"); for (b in bad.take(miss)) { peg(b, 2000); must("A match"); lacks("Now play"); pic("p-peg-riddle-no") }; peg(ok[0], 600); must("Safe"); pic("p-peg-riddle-yes"); tapOn("Now play Ella") }
    /** Nobody makes a match, to its end: the learner plays with care and calls what Ella makes. */
    private fun match4(h: Heard) { if (h.depth > 1) riddle(1); must("Take a peg"); waits("Match!"); for (turn in 1..9) { val (free, mine, hers) = pegs(); val on = mine + hers; val m = Pegs.among(on)
            if (m.isNotEmpty()) { tapOn("Match!"); for (p in m[0].pegs) peg(p, 200); must("Well seen"); break }; val safe = free.filter { Pegs.among(on + it).isEmpty() }; peg((safe.ifEmpty { free }).first(), 1100); if (sees("Ella's round")) break }
        must("Another round"); tick(1700); tapOn("Go on"); solve(); assertTrue(h.answers.single().correct); end(h, Fam.MATCH) }
    @Test fun nobodyMakesAMatch() { var won = false; var lost = false; var missed = false; for (seed in 1..14) { if (won && lost && missed) break; val h = open(Mode.TEACH, "no-match", depth = if (seed == 1) 2 else 1, seed = seed, level = 0.1)
            if (seed == 1) { riddle(3); tapOn("Swing a thread"); peg(0, 200); peg(6, 300); pic("p-peg-thread"); tapOn("Back to the game") }
            for (turn in 1..9) { val (free, mine, hers) = pegs(); val on = mine + hers; val m = Pegs.among(on); if (m.isNotEmpty() && !missed && seed > 1 && won) { peg(free.first()); must("already"); missed = true; break }
                if (m.isNotEmpty()) { tapOn("Match!"); for (p in m[0].pegs) peg(p, 200); must("Well seen"); tick(1700); pic("p-peg-won"); won = true; tapOn("Go on"); solve(); assertTrue(h.answers.single().correct); end(h, Fam.MATCH); break }
                if (on.size == 4 && seed == 1) { tapOn("Match!"); for (p in on.take(3)) peg(p, 200); assertTrue(words(), sees("does not reach") || sees("one line")); pic("p-peg-no") }
                val safe = free.filter { Pegs.among(on + it).isEmpty() }; if (seed % 2 == 0 && on.size >= 2 && !lost || safe.isEmpty()) { peg(free.first { it !in safe }, 2200); must("Ella's round"); pic("p-peg-lost"); lost = true; tapOn("Another round", ms = 1500); must("Your turn"); break }; peg(safe.random(Random(seed))) } }; assertTrue("won $won lost $lost missed $missed", won && lost && missed) }

    // ------------------------------------------------------------------------------------------------ every way to its end

    override val walks: Map<String, (Heard) -> Unit> = mapOf("two-ropes" to ::hang, "behind" to { h -> behind(h) }, "farm-level" to ::farm, "across" to ::toss, "draw-odd" to ::draw, "no-match" to ::match4)
    /** The bench plays one seed. Others lay other figures, lean them otherwise and begin on the other side. */
    private fun play(seeds: IntRange) { pics = false; for (seed in seeds) for (a in G10.info.approaches) for (d in a.depth) { val h = open(Mode.TEACH, a.id, depth = d, seed = seed, still = seed % 2 == 0); try { walks.getValue(a.id)(h) } catch (e: AssertionError) { throw AssertionError("${a.id} at depth $d, seed $seed: ${e.message}", e) }; assertTrue("${a.id} $d $seed", h.done) } }
    @Test fun everyWayWithOtherSeeds() = play(2..5)
    @Test fun everyWayWithLargeLetters() { font = 1.3f; play(11..11) }
    @Config(qualifiers = SHORT) @Test fun everyWayOnAShortPhone() { strict = true; play(21..21) }

    // ------------------------------------------------------------------------------------------------ repairs

    private fun mend(bug: String, seed: Int = 5, look: () -> Unit) { val h = open(Mode.REPAIR, bug, suspect = bug, seed = seed); look(); pic("p-mend-$bug"); tapOn("Go on"); pic("p-mend-$bug-ask"); assertTrue(h.answers.isEmpty()); assertFalse(h.done); anyAnswer(); assertEquals(1, h.answers.size); assertTrue("the old rule must show here: ${h.answers[0].bugAnswers}", bug in h.answers[0].bugAnswers); tick(1600); pic("p-mend-$bug-told"); tapOn("Go on"); assertTrue(h.done) }
    private fun anyAnswer() { when { sees("Always") && sees("Never") -> { tapOn("Pull it to the right"); tapOn("Sometimes") }; sees("another way") -> { tapOn("Way 1, one", ms = 100); type("70"); tapOn("Way 1, the other", ms = 100); type("70"); tapOn("Done") }; sees("On BC, in the middle") -> { tapOn("On BC, in the middle"); assertTrue("laying it is not yet an answer", sees("It lands here")); tapOn("It lands here") }; else -> solve() } }
    @Test fun repairsPlayThrough() { mend(Bug.BOTTOM) { roundOn("dip", by = 100.0); var n = 0; while (!sees("wet now")) { tapOn("Turn it left", ms = 200); assertTrue(n++ < 12) }; must("matching") }
        mend(Bug.MEETS) { repeat(5) { tapOn("more for the left", ms = 60) }; must("have parted"); pic("p-mend-part"); even(); tick(900); must("odd one") }
        mend(Bug.SHARE) { tapOn("Lean in"); must("still do not meet"); repeat(12) { if (!sees("shared")) tapOn("Lean in", ms = 80) }; must("shared") }
        mend(Bug.ONE) { repeat(14) { if (!sees("Caught")) tapOn("Wider", ms = 60) }; must("Caught"); pic("p-mend-one1"); repeat(20) { if (!sees("twice")) tapOn("Closer", ms = 60) }; must("twice") }
        mend(Bug.ROOF) { tapOn("Swing it", ms = 2000); must("right at C"); pic("p-mend-roof1"); tapOn("Another sign"); tapOn("Swing it", ms = 2000); must("not enough") }
        mend(Bug.THREE) { tapOn("Cover AB"); must("is covered"); pic("p-mend-cloth"); tapOn("Cover BC"); tapOn("Cover AC"); must("also") }
        mend(Bug.MIDDLE) { must("50"); even(); tick(1500); must("median") }
        mend(Bug.CARRY) { dragOn("push") { Offset(width / 2f, height * 0.5f) to Offset(width * 0.8f, height * 0.5f) }; must("will not move"); tapOn("Four bars"); repeat(2) { tapOn("Push to the right") }; waits("Go on"); tapOn("Push to the right"); must("They do not match") } }
    @Config(qualifiers = SHORT) @Test fun repairsOnAShortPhone() { strict = true; pics = false; repairsPlayThrough() }
    @Test fun repairsWithLargeLetters() { font = 1.3f; pics = false; repairsPlayThrough() }
    /** Sixty small steps push the frame over as far as one long push: it catches at 90° and lets go again. */
    @Test fun aSlowFingerPushesTheFrame() { open(Mode.REPAIR, Bug.CARRY, seed = 5); waits("Four bars"); tapOn("Push to the right"); tapOn("Four bars"); waits("Go on"); dragOn("push", steps = 60) { Offset(width * 0.3f, height * 0.5f) to Offset(width * 0.85f, height * 0.5f) }; must("They do not match"); var back = 0; while (!sees("All 90° again")) { dragOn("push", steps = 12) { Offset(width * 0.5f, height * 0.5f) to Offset(width * 0.5f - 8f, height * 0.5f) }; assertTrue("never upright again: ${words()}", back++ < 60) }
        dragOn("push", steps = 60) { Offset(width * 0.5f, height * 0.5f) to Offset(width * 0.3f, height * 0.5f) }; must("They do not match") }
    @Test fun repairsByFinger() { open(Mode.REPAIR, Bug.SHARE, seed = 5); dragOn("lean", steps = 30) { Offset(width * 0.98f, height * 0.6f) to Offset(width * 0.62f, height * 0.2f) }; assertFalse(words(), sees("do they meet")); shoot("p-lean-finger"); open(Mode.REPAIR, Bug.ONE, seed = 5); dragOn("open", steps = 30) { Offset(width * 0.55f, height * 0.7f) to Offset(width * 0.97f, height * 0.2f) }; assertTrue(sees("Caught") || sees("twice")); 
        // The thread is swung by hand: about A, from B until it lies along AC.
        open(Mode.REPAIR, Bug.ROOF, seed = 5); must("Swing"); val box = rule.onNodeWithTag("thread").fetchSemanticsNode().size; val ps = iso(50.0, 100.0).let { p -> val c = org.navgurukul.geometry.core.geo.centroid(p); p.map { spin(it, c, -112.0) } }; val fit = Plot.fit(ps, androidx.compose.ui.geometry.Size(box.width.toFloat(), box.height.toFloat()), minOf(box.width, box.height) * 0.17f)
        dragOn("thread", steps = 20, hold = true) { fit.at(ps[1]) to mix(fit.at(ps[1]), fit.at(ps[2]), 0.5f) }; assertTrue(said("thread"), numbers(said("thread")).last().toInt() in 35..65); assertFalse(sees("right at C")); letGo(); dragOn("thread", steps = 20) { mix(fit.at(ps[1]), fit.at(ps[2]), 0.5f) to fit.at(ps[2]) }; tick(600); must("right at C") }

    // ------------------------------------------------------------------------------------------------ the game

    private fun to(name: String, now: Int, want: Int) { if (sees("Mark $now°") || name != "Mark") tapOn("$name $now°", ms = 60); repeat(abs(want - now)) { tapOn(if (want > now) "One degree more" else "One degree less", ms = 20) } }
    @Test fun theFirstTrain() { val h = open(Mode.PLAY, level = 0.2, seed = 3); val m = numbers(words()).first().toInt(); val s = Regex("Launch (\\d+)°").find(words())!!.groupValues[1].toInt(); to("Launch", s, 180 - m.coerceAtLeast(95)); pic("p-train-set"); tapOn("Let it run", ms = 900); shoot("p-train-run"); tick(1000); shoot("p-train-swing"); tick(2600); must("the lamp. The corners are"); pic("p-train-miss"); assertEquals(1, h.answers.size); assertFalse(h.answers[0].correct); assertEquals(Fam.MARK, h.answers[0].family); assertEquals("${2 * m}", h.answers[0].rightAnswer)
        tapOn("Change the plan"); to("Launch", 180 - m.coerceAtLeast(95), 2 * m); tapOn("Let it run", ms = 4500); must("By the lamp"); pic("p-train-hit"); assertEquals("only the first run is evidence", 1, h.answers.size); tapOn("Next train"); must("Set both"); pic("p-train-2"); assertFalse(h.done) }
    @Test fun trainsWithTunnels() { for ((level, name) in listOf(0.25 to "a", 0.65 to "wait")) { for (seed in 1..2) { val h = open(Mode.PLAY, level = level, seed = seed); if (level < 0.5) { val m = numbers(words()).first().toInt(); val s = Regex("Launch (\\d+)°").find(words())!!.groupValues[1].toInt(); to("Launch", s, 2 * m); tapOn("Let it run", ms = 4500); assertTrue(h.answers.single().correct); tapOn("Next train") }
            val lit = Regex("(\\d+) to (\\d+)").findAll(said("dial").substringAfter("seen from")).map { it.groupValues[1].toInt()..it.groupValues[2].toInt() }.toList(); val wait = sees("Radio"); val b = Round(if (wait) 4 else 2, lit, waiting = wait); val (m, s) = b.plans.first(); val m0 = Regex("Mark (\\d+)°").find(words())!!.groupValues[1].toInt(); val s0 = Regex("(Launch|Radio) (\\d+)°").find(words())!!.groupValues[2].toInt()
            to(if (wait) "Radio" else "Launch", s0, s + 1); tapOn("Mark $m0°"); tapOn("One degree more", ms = 40); tapOn("One degree less", ms = 40); to("Mark", m0, m); to(if (wait) "Radio" else "Launch", s + 1, s); pic("p-train-$name-set"); tapOn("Let it run", ms = 4500); must("By the lamp"); pic("p-train-$name-hit"); assertTrue(h.answers.last().correct); tapOn("Stop here"); assertTrue(h.done); assertEquals(if (wait) "radio at 180° − (180° − mark) ÷ 2" else "launch = 2 × mark", h.keep!!.symbols); assertEquals("$m° → $s°", h.keep!!.example) } } }
    @Test fun aTunnelStopsYou() { open(Mode.PLAY, level = 0.45, seed = 4); must("Launch it for the lamp"); val m = numbers(words()).first().toInt(); val s = Regex("Launch (\\d+)°").find(words())!!.groupValues[1].toInt(); to("Launch", s, 2 * m); tapOn("Let it run", ms = 4500); tapOn("Next train"); val m0 = Regex("Mark (\\d+)°").find(words())!!.groupValues[1].toInt(); tapOn("Mark $m0°"); repeat(10) { tapOn("One degree more", ms = 20) }; tapOn("Launch"); tapOn("One degree less", ms = 60); assertTrue(words(), sees("tunnel")); assertTrue("nothing leaves from a tunnel", runCatching { tapOn("Let it run") }.isFailure); pic("p-train-dark") }
    @Test fun aFingerTurnsTheHands() { open(Mode.PLAY, level = 0.2, seed = 3); val s = Regex("Launch (\\d+)°").find(words())!!.groupValues[1].toInt(); dragOn("dial", steps = 20) { Offset(width * 0.45f, height * 0.3f) to Offset(width * 0.75f, height * 0.65f) }; val now = Regex("Launch (\\d+)°").find(words())!!.groupValues[1].toInt(); assertTrue("$s to $now", now > s + 8) }
    @Test fun oldNotes() { val h = open(Mode.PLAY, level = 0.9, seed = 2); val a = Regex("lamp at (\\d+)").findAll(rule.onAllNodesText()).map { it.groupValues[1].toInt() }.toList(); assertEquals(6, a.size); val pair = a.flatMap { x -> a.filter { it == 2 * x }.map { x to it } }.single(); val other = a.first { it != pair.first && it != pair.second }; tapOn("lamp at $other "); tapOn("lamp at ${pair.second} "); pic("p-notes-pick"); tapOn("Fly between", ms = 4500); must("the lamp. The corners are"); pic("p-notes-miss"); assertFalse(h.answers.single().correct); tapOn("Read again"); tapOn("lamp at ${pair.first} "); tapOn("lamp at ${pair.second} "); tapOn("Fly between", ms = 4500); must("Found!"); pic("p-notes-hit"); assertEquals(1, h.answers.size)
        // Then the learner sets the riddle.
        tapOn("Next train"); must("set the riddle"); pic("p-dig-0"); waits("Ask Ella"); tapOn("Tunnel 1, from"); tapOn("one degree on"); tapOn("Ask Ella"); must("Ella has"); pic("p-dig-1"); tapOn("one degree back"); fun slide(i: Int, from: Int, to: Int) { tapOn("Tunnel $i, from"); repeat(abs(to - from)) { tapOn(if (to > from) "one degree on" else "one degree back", ms = 20) } }; slide(1, 20, 16); slide(2, 40, 31); val left = Tunnels.plans(listOf(16, 31, 62)); if (left.size != 1) throw AssertionError("$left"); tapOn("Ask Ella"); must("Only"); pic("p-dig-2"); tapOn("Stop here"); assertTrue(h.done) }
    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesText() = onAllNodes(androidx.compose.ui.test.SemanticsMatcher("speaks") { SemanticsProperties.ContentDescription in it.config }).fetchSemanticsNodes().joinToString(" | ") { it.config[SemanticsProperties.ContentDescription].joinToString() }

    // ------------------------------------------------------------------------------------------------ ask and prove

    private val samples: List<Q> = listOf(MatchPair(40, false, 0.5, "PQR"), MatchPair(104, true, 0.7, "KLM"), FillCorner(true, 40, 0.4), FillCorner(false, 35, 0.4), Make.farm(Random(1)), BothCorners(40), BothCorners(100), BothSides(5, 8), IsIt(50, 80, 0.4, "DEF"), IsIt(60, 60, 0.4, "DEF"), IsIt(47, 71, 0.4, "XYZ"),
        FromTop(Line3.SQUARE, FromTop.Ask.WHERE, 13, 15, 14, 60, 0.3), FromTop(Line3.HALF, FromTop.Ask.WHERE, 24, 14, 20, 60, 0.3), FromTop(Line3.MID, FromTop.Ask.ANGLE, 10, 10, 12, 74, 0.2), FromTop(Line3.HALF, FromTop.Ask.FAR, 10, 10, 18, 74, 0.2), FromTop(Line3.SQUARE, FromTop.Ask.HALF, 10, 10, 18, 74, 0.2), TwoInOne(28, TwoInOne.Ask.ADC, 0.2), TwoInOne(33, TwoInOne.Ask.DAC, 0.2), TwoInOne(25, TwoInOne.Ask.BAC, 0.2), MarkLaunch(27, false), MarkLaunch(50, true), MarkLaunch(23, false, chart = false), MarkLaunch(44, true, chart = false), Make.story(Random(2), World(), Life.SHOP)!!, Make.story(Random(2), World(), Life.BUILD)!!, Make.story(Random(2), World(), Life.SPORT)!!, (1..20).firstNotNullOf { Make.story(Random(it), World(), Life.COOKING) }) + Says.entries.map { Often(it) }
    @Test fun everyQuestionRight() { for ((i, q) in samples.withIndex()) { val h = ask(q, seed = i + 1); pic("q$i-a"); give(q, q.answer); assertEquals("$i ${q.answer}", 1, h.answers.size); val e = h.answers[0]; assertTrue("$i: said ${e.given}, right is ${e.rightAnswer}", e.correct); assertEquals(q.answer, e.given); if (h.poses > 0) assertTrue(e.look != null); pic("q$i-b"); assertFalse(h.done); tapOn("Go on"); assertTrue(h.done) } }
    @Test fun everyWrongRuleIsHeard() { var heard = 0; for ((i, q) in samples.withIndex()) for ((bug, text) in q.bugAnswers) { val h = ask(q, seed = i + 1); val now = if (bug == Bug.BOTTOM || bug == Bug.ROOF) continue else text; give(q, now); val e = h.answers.single(); assertFalse("$i $bug", e.correct); assertEquals("$i $bug", e.given, e.bugAnswers[bug]); pic("w$i-$bug"); must("Go on"); assertFalse(words(), sees("Wrong") || sees("Try again")); heard++ }; assertTrue("$heard", heard > 15) }
    @Test fun nudgesDeepenAndAreCounted() { val q = FillCorner(true, 40, 0.0); val h = ask(q); tapOn("Give me a nudge"); must(q.hints[0]); tapOn("Give me a nudge"); tapOn("Give me a nudge"); must(q.hints[2]); assertFalse(sees("Give me a nudge")); give(q, "70"); assertEquals(3, h.answers.single().hints) }
    @Test fun allThreeIsAskedForOnce() { val q = IsIt(60, 60, 0.4, "DEF"); val h = ask(q); tapOn("Side DE"); tapOn("Side DF"); tapOn("Done"); must("every"); assertTrue(h.answers.isEmpty()); tapOn("Side EF"); tapOn("Done"); assertTrue(h.answers.single().correct); assertEquals("asked again, it was not found alone", 1, h.answers.single().hints) }
    @Test fun stoppingAtTwoOfThreeIsHeard() { for (two in listOf("DE DF", "DE EF", "DF EF")) { val q = IsIt(60, 60, 0.4, "DEF"); val h = ask(q); give(q, two); val e = h.answers.single(); assertFalse(e.correct); assertEquals(two, e.bugAnswers[Bug.THREE]) } }
    @Test fun aFingerLaysTheString() { val q = FromTop(Line3.SQUARE, FromTop.Ask.WHERE, 13, 15, 14, 60, 0.3); val h = ask(q); must("Slide the string"); fun spot(n: String): Offset { return rule.onAllNodes(androidx.compose.ui.test.hasContentDescription(n)).fetchSemanticsNodes().single().boundsInRoot.center }; val from = rule.onNodeWithTag("ask").fetchSemanticsNode().positionInRoot
        val b = spot("On BC, near B") - from; val m = spot("On BC, in the middle") - from; val c = spot("On BC, near C") - from; dragOn("ask", steps = 14) { c to mix(m, c, 0.4f) }; must("nearer C"); pic("p-lay-c"); dragOn("ask", steps = 14) { c to mix(m, b, 0.08f) }; must("in the middle"); assertTrue("a string in the hand is no answer", h.answers.isEmpty()); dragOn("ask", steps = 14) { m to mix(b, m, 0.35f) }; must("nearer B"); pic("p-lay-b"); tapOn("It lands here", ms = 1800); val e = h.answers.single(); assertTrue(e.correct); assertEquals("near B", e.given) }
    @Test fun aClaimIsPulledBothWays() { val h = ask(Often(Says.FOUR)); val seen = HashSet<Boolean>(); repeat(9) { tapOn("Pull it to the right", ms = 60) }; repeat(18) { seen += said("ask").contains("Here it holds"); tapOn("Pull it to the left", ms = 60) }; assertTrue("it only ever fails: the square is easy to miss", false in seen); assertTrue(h.answers.isEmpty()); dragOn("ask", steps = 60) { Offset(width * 0.05f, height / 2f) to Offset(width * 0.5f, height / 2f) }; tapOn("Sometimes", ms = 1800); must("the corners change"); assertTrue(said("ask").contains("It holds.") && said("ask").contains("It fails.")); assertTrue(h.answers.single().correct) }
    @Test fun aMissingWayIsShown() { val q = BothCorners(40); val h = ask(q); give(q, "70+70"); assertEquals("70+70", h.answers.single().bugAnswers[Bug.ONE]); must("one more way") }
    /** Content with one way: it is the same wrong idea whichever way that is, and no other answer is put down to it. */
    @Test fun stoppingAtEitherWayIsHeard() { for ((q, t) in listOf(BothCorners(40) to "70+70", BothCorners(40) to "40+100", BothSides(5, 8) to "18", BothSides(5, 8) to "21")) { val h = ask(q); give(q, t); val e = h.answers.single(); assertFalse(e.correct); assertEquals(t, e.given); assertEquals(t, e.bugAnswers[Bug.ONE]) }; val h = ask(BothCorners(40)); give(BothCorners(40), "60+80"); val e = h.answers.single(); assertFalse(e.correct); assertFalse(e.given in e.bugAnswers.values) }

    @Test fun proveTheTree() { val seen = HashSet<String>(); for (seed in 1..8) { val h = open(Mode.PROVE, seed = seed, depth = 2); if (sees("Asha")) { val x = Regex("turns (\\d+)°").find(words())!!.groupValues[1].toInt(); val ok = "tree" !in seen; if (ok) dragOn("sketch", steps = 10) { Offset(100f, 100f) to Offset(width * 0.7f, height * 0.6f) }; must("Ravi"); type("$x"); pic("p-tree-a"); tapOn("Done"); must("bird"); assertTrue("one answer for both", h.answers.isEmpty()); type("${if (ok) 180 - 2 * x else x}"); pic("p-tree-a2"); tapOn("Done", ms = 1800); pic("p-tree-b$ok"); assertEquals(ok, h.answers.single().correct); if (!ok) assertEquals(h.answers[0].given, h.answers[0].bugAnswers[Bug.MEETS]); assertNull(h.answers[0].look); seen += "tree"; end(h, Fam.FILL) }
            else { val d = said("week"); val n = numbers(d).map { it.toInt() }; val names = Regex("Triangle ([A-Z]{3})").find(d)!!.groupValues[1]; for (s in IsIt.matched(n[0], n[1], names)) tapOn("Side $s"); tapOn("Done"); must("middle"); assertTrue("it still lies, and says so", "not to size" in said("week")); pic("p-week-a"); type("90"); tapOn("Each part of"); type("${n[1] / 2}"); tapOn("Done", ms = 1800); must("drawn true"); assertFalse(said("week"), "not to size" in said("week")); pic("p-week-b"); assertTrue(h.answers.all { it.correct && it.look != null }); seen += "week"; end(h, Fam.ISIT, Fam.TOP) } }; assertEquals(setOf("tree", "week"), seen) }
    @Test fun proveTheZigzag() { for (seed in 1..4) { val h = open(Mode.PROVE, seed = seed, depth = 3); val w = Regex("(\\d+)° apart").find(words())!!.groupValues[1].toInt(); val nth = listOf("first", "second", "third", "fourth", "fifth", "sixth").indexOfFirst { sees("does the $it one land") } + 1; assertTrue("$nth", nth >= 2); if (seed == 1) pic("p-zig-a"); type("${nth * w}"); tapOn("Done"); must("further out"); val fits = nth < Zigzag(w).most; tapOn(if (fits) "It fits" else "No room", ms = 1200); if (seed == 1) shoot("p-zig-m"); tick(4000); if (seed < 3) pic("p-zig-b$seed"); assertTrue(h.answers.single().correct); end(h, Fam.TWO) } }

    @Config(qualifiers = SHORT) @Test fun playsOnAShortPhone() { strict = true
        for ((i, q) in samples.withIndex()) { ask(q, seed = i); fits("question $i"); if (q is Both) { tapOn("another way"); tapOn("another way"); fits("three ways"); tapOn("Way 1"); type("5") ; if (i == 5) shoot("short-ways") } else { give(q, q.answer); fits("told $i", "Go on") } }
        for (s in 1..2) { open(Mode.PLAY, level = 0.65, seed = s); fits("game"); shoot("short-game$s") }; for (s in 1..3) { open(Mode.PROVE, seed = s, depth = 3); fits("zigzag"); shoot("short-zig") } }
}
