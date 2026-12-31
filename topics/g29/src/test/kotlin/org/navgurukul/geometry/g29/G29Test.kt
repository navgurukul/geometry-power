package org.navgurukul.geometry.g29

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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.bench.Heard
import org.navgurukul.geometry.bench.TopicBench
import org.navgurukul.geometry.bench.offers
import org.navgurukul.geometry.bench.sees
import org.navgurukul.geometry.bench.tapOn
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Mode
import org.robolectric.annotation.Config
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

class G29Test : TopicBench(G29) {
    private fun told(): String = rule.onAllNodes(SemanticsMatcher("described") { it.config.getOrNull(SemanticsProperties.ContentDescription) != null }).fetchSemanticsNodes().joinToString(" | ") { it.config[SemanticsProperties.ContentDescription].joinToString() }
    private fun room(tag: String) = rule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().first().boundsInRoot
    private fun said(text: String) = sees(text) || sees(text.replace(Regex("([\\d½]) (m|cm|mm)(?![\\p{L}\\d])"), "$1\u00A0$2"))
    private fun need(text: String) = assertTrue("'$text' is missing. On screen: ${onScreen()}", said(text))
    private fun lacks(text: String) = assertFalse("'$text' should not be there. On screen: ${onScreen()}", said(text))
    private fun stroke(ps: List<Offset>, steps: Int = 8, rest: Boolean = true) { val root = rule.onRoot(); root.performTouchInput { down(ps[0]) }; tick(16); for ((x, y) in ps.zipWithNext()) for (i in 1..steps) { root.performTouchInput { moveTo(x + (y - x) * (i / steps.toFloat())) }; tick(16) }; if (rest) tick(120); root.performTouchInput { up() }; tick(300) }
    private fun touch(p: Offset, ms: Long = 400) { rule.onRoot().performTouchInput { down(p) }; tick(30); rule.onRoot().performTouchInput { up() }; tick(ms) }
    private fun number(n: String, ms: Long = 500, end: String = "Done") { for (c in n) tapOn("$c", ms = 60); tapOn(end, ms = ms) }
    private fun waitFor(name: String, most: Int = 40) { var k = 0; while (!offers(name) && k++ < most) tick(200); assertTrue("'$name' never came. On screen: ${onScreen()}", offers(name)) }
    private fun next(name: String = "Go on", ms: Long = 500) { waitFor(name); tapOn(name, ms = ms) }
    private fun many(name: String, n: Int, ms: Long = 60) = repeat(n) { tapOn(name, ms = ms) }
    private fun find(p: String): List<String> { val text = told() + " | " + onScreen(); return Regex(p).find(text)?.groupValues ?: throw AssertionError("No $p in $text") }

    /** The way that is being photographed on its way through, or null. */
    private var pics: String? = null; private var nth = 0
    /** Pictures of the walks take minutes, so they are only taken while this file is there: topics/g29/build/want-pictures. */
    private val wanted = java.io.File("build/want-pictures").exists()
    private var strict = false
    private fun snap(name: String) { sums(); if (strict) fits("${pics ?: ""} $name"); if (wanted) pics?.let { shoot("walk-$it-${"%02d".format(nth++)}-$name") } }

    /** Every sum and every comparison on the screen has to be true. */
    private fun sums() { val t = onScreen().replace('−', '-'); for (m in Regex("(\\d+(?:\\.\\d+)?) ([+-]) (\\d+(?:\\.\\d+)?) = (\\d+(?:\\.\\d+)?)(?![\\d.]| [+-])").findAll(t)) { val (a, o, b, c) = m.destructured; assertEquals(m.value, c.toDouble(), if (o == "+") a.toDouble() + b.toDouble() else a.toDouble() - b.toDouble(), 1e-6) }; for (m in Regex("(\\d+(?:\\.\\d+)?) < (\\d+(?:\\.\\d+)?)").findAll(t)) assertTrue(m.value, m.groupValues[1].toDouble() < m.groupValues[2].toDouble()) }
    /** Whichever of these is offered. */
    private fun either(vararg names: String) = names.firstOrNull { offers(it) } ?: throw AssertionError("None of ${names.toList()} on ${onScreen()} | ${told()}")
    /** Answers whatever question is on the screen, rightly or not, and leaves it. */
    private fun answerAny() { tick(400); snap("ask"); assertFalse(offers("Go on")); when { offers("Cuts") -> tapOn("Cuts"); offers("Let go") || sees("Straight on, the way it was going") -> { assertFalse(offers("Let go")); tapOn("Straight on, the way it was going"); tapOn("Let go") }; offers("One place on along the rim") -> { assertFalse(offers("From here")); many("One place on along the rim", 3); tapOn("From here") }
            sees("An umbrella from above") -> { assertFalse(offers("Spin")); val y = yard(); val m = y.aimed()!![0]; tapRim("figure", m * 30.0, 1.0); snap("set"); tapOn("Spin") }; else -> { if (sees("Corner O")) tapOn("Corner " + find("How big is ∠([A-Z]{3})")[1]); number("7") } }
        tick(1000); snap("answered"); if (offers("Show me why")) { tapOn("Show me why", ms = 2000); snap("why") } else tick(1500); snap("reason"); next() }
    /** The yard as it is described, with the cards that are offered. */
    private fun yard(): Yard { val t = told(); val gs = Regex("(\\w+) at ([\\d.]+) degrees, ([\\d.]+) spokes away").findAll(t).map { m -> val (n, f, d) = m.destructured; Guest(n, f.toDouble(), d.toDouble().let { if (abs(it - 1.41) < 0.001) kotlin.math.sqrt(2.0) else it }, n != "Nani" && n != "Postman") }.distinct().toList()
        val cards = Regex("Drop \\d, (anticlockwise|clockwise)").findAll(t).map { if (it.groupValues[1] == "clockwise") -1 else 1 }.toList(); return Yard(gs, cards.ifEmpty { listOf(if (onScreen().contains("↺")) 1 else -1) }, if (offers("5 degrees on along the rim") || !sees("Rib 0, at 0 degrees") && sees("Drop 1, ")) 72 else 12) }
    /** Touches the picture [tag] in direction [a], [r] spokes from the middle, where a yard is drawn. */
    private fun rimAt(tag: String, a: Double, r: Double, out: Double): Offset { val b = room(tag); val u = min(b.width, b.height) / 2 / out; return b.center + Offset((u * r * kotlin.math.cos(a * Math.PI / 180)).toFloat(), (-u * r * kotlin.math.sin(a * Math.PI / 180)).toFloat()) }
    private fun tapRim(tag: String, a: Double, r: Double) = touch(rimAt(tag, a, r, 2.5))

    // ------------------------------------------------ each way in, to its end

    private fun wetLines() = find("(\\d) wet lines")[1].toInt()
    private fun letOne(turns: Int = 3) { val n = wetLines(); var k = 0; do { tick(1200); many("Turn a little, anticlockwise", turns, 120); tick(500); tapOn("Let go", ms = 1500) } while (wetLines() == n && k++ < 8); assertEquals(n + 1, wetLines()) }
    private fun aimAt() { tick(1500); var k = 0; val want = if (find("should spin (\\w+)")[1] == "clockwise") -1 else 1; do { val rib = find("gold rib at (\\d+) degrees")[1].toDouble(); val her = find("stands at (\\d+) degrees")[1].toDouble(); val to = norm(her - want * Touch.half(Touch.ring(Touch.FLIGHT))); var by = swing(rib, to) * want; if (by < 10) by += 360; many(if (want > 0) "Turn a little, anticlockwise" else "Turn a little, clockwise", (by / 15).roundToInt(), 40); tick(800); snap("aimed"); tapOn("Let go", ms = 1500) } while (!offers("Go on") && k++ < 4) }
    private fun letGo(h: Heard) { when {
        h.depth <= 1 -> { snap("bet"); assertFalse(offers("Whirl and see")); lacks("⟂"); tapOn("Bending on, round the ring"); snap("drawn"); tapOn("Whirl and see"); snap("whirl"); tapOn("Let go"); need("needs a whirl"); letOne(); need("You drew it"); snap("first"); next(); letOne(5); snap("two"); letOne(4); need("Three drops"); snap("three"); next(); snap("card"); assertFalse(offers("Go on")); lacks("⟂"); tapOn("Lay the paper there"); need("It fits"); snap("laid"); many("Lay the paper there", 2, 300); need("rib ⟂ path"); snap("fits"); next()
            snap("shape"); assertFalse(offers("Let them go")); tapOn("A star"); tapOn("Let them go"); many("Turn a little, clockwise", 2, 200); snap("all"); tapOn("Let go", ms = 400); snap("ring-grows"); tick(1500); need("Not a star"); snap("ring"); next() }
        h.depth == 2 -> { snap("aim"); aimAt(); need("Splash"); snap("hit"); next(); snap("back"); aimAt(); need("Two' ribs".replace("'", "")); snap("both"); next(); many("Lay the paper there", 2, 300); snap("fits"); next(); snap("fold"); lacks("XA = XB"); tapOn("Fold it over", ms = 300); snap("folding"); if (offers("Fold it over")) tapOn("Fold it over", ms = 1500); tick(800); need("XA = XB"); snap("folded"); next() }
        else -> { snap("throw"); letOne(); snap("thrown"); next(); snap("cane"); assertFalse(offers("Go on")); lacks("20°"); tapOn("Lean it 10 degrees more", ms = 1500); need("10° → 20°"); snap("ten"); many("Lean it 10 degrees more", 2, 1500); need("30° → 60°"); snap("thirty"); next(); snap("flag"); lacks("70°"); assertFalse(offers("Lean it")); many("Flag 10 degrees on", 6); snap("flagged"); tapOn("Lean it", ms = 2500); need("Your flag says 60°"); need("lean = arc ÷ 2"); snap("leant"); next(); snap("home"); many("Lean it back", 3, 1500); need("One bead"); snap("one"); next(); snap("words"); tapOn("The place where both lines meet"); need("only one"); tapOn("The wet line"); snap("tangent"); tapOn("The place where both lines meet"); tapOn("The piece of cane inside the ring"); need("half of the arc"); snap("named"); next() } }
        answerAny() }
    private fun story(h: Heard) { val deep = h.depth >= 2; for (i in 0..2) { snap("tale"); assertFalse(offers("See it")); tapOn(if (i == 0) "Bending on, round the ring" else "Straight on, the way it was going"); snap("bet"); tapOn("See it", ms = 700); snap("going"); waitFor("Go on"); snap("seen"); if (deep && i == 2) need("turned wheel") else need("Dead straight"); next() }
        snap("films"); assertFalse(offers("Go on")); tapOn("Lay the next film", ms = 400); snap("laying"); many("Lay the next film", 2, 1100); snap("laid"); if (deep) { assertFalse(offers("Go on")); tapOn("The film of the train"); need("lies alone"); tapOn("The film of the scooter", ms = 1200); need("still steers"); snap("odd") } else need("All one picture"); next()
        snap("held"); assertFalse(offers("Go on")); if (deep) { tapOn("The train"); need("went round"); tapOn("The rail"); snap("rail"); tapOn("The string"); tapOn("The turned front wheel") } else { tapOn("The water in the air"); need("went round"); tapOn("The hose, left of the opening"); snap("hose"); tapOn("The string"); tapOn("The rail") }; snap("all-held"); next(); answerAny() }
    private fun lens(h: Heard) { if (h.depth <= 2) { if (h.depth <= 1) { snap("slide"); lacks("mm"); assertFalse(offers("Take the lens")); many("Push the wire in a little", 10); snap("slid"); tapOn("Take the lens"); assertEquals(Triple(Sense.LENGTH, 4.8, 5.0), h.estimates.single().let { Triple(it.first, (it.second * 1000).roundToInt() / 1000.0, it.third) }) } else { snap("say"); assertFalse(offers("Take the lens")); tapOn("Touches"); tapOn("Take the lens") }
            waitFor("Go on"); snap("lens"); need("two"); next(); snap("fine"); assertFalse(offers("Go on")); many("Screw out by 0.02 millimetres", if (h.depth <= 1) 10 else 5, 80); need("Now it touches"); snap("one"); next(); snap("thread"); assertFalse(offers("Go on")); many("Push the wire in by 0.4 millimetres", 1); need("wo beads"); snap("cuts"); many("Pull the wire out by 0.4 millimetres", 2); need("Shorter"); snap("misses"); next() }
        else { if (h.depth >= 4) { snap("tilt"); assertFalse(offers("Go on")); tapOn("Turn the wire a little, clockwise"); need("second"); many("Turn the wire a little, clockwise", 2); need("smallest slant"); snap("tilted"); next() }
            snap("foot"); assertFalse(offers("Go on")); lacks("< 5"); var k = 0; val a = either("Slide the thread left", "Slide the thread up"); val b = either("Slide the thread right", "Slide the thread down"); while (!offers("Go on") && k++ < 9) tapOn(a, ms = 80); k = 0; while (!offers("Go on") && k++ < 30) tapOn(b, ms = 80); need("nearer than T"); assertEquals(find("(\\S+) < 5")[1].toDouble(), find("thread is (\\S+) millimetres long")[1].toDouble(), 0.06); snap("nearest"); next(); if (h.depth <= 3) { snap("out"); assertFalse(offers("Go on")); tapOn("The far place where the wire meets the rim"); need("So it cuts"); snap("cuts"); next(); snap("turn"); k = 0; while (!offers("Go on") && k++ < 7) tapOn("Turn the wire a little, anticlockwise", ms = 100); k = 0; while (!offers("Go on") && k++ < 20) tapOn("Turn the wire a little, clockwise", ms = 100); need("OT ⟂ wire"); snap("square"); next() }
            else { snap("strips"); tapOn(STRIPS[2]); need("Begin"); for (s in STRIPS) tapOn(s); snap("ordered"); next() } }
        answerAny() }
    private fun bars() = find("Bar AB is (\\d+), BC (\\d+), CA (\\d+)").drop(1).map { it.toDouble() }.let { Stand(it[0], it[1], it[2]) }
    private fun pot(h: Heard) { val s = bars(); if (h.depth <= 2) { snap("middle"); assertFalse(offers("Put the pot in")); for ((n, bar, to) in listOf(Triple("AB", s.ab, s.pa), Triple("BC", s.bc, s.pb), Triple("CA", s.ca, s.pc))) { if (!offers("Choose the bead on bar $n")) continue; tapOn("Choose the bead on bar $n"); val by = to - bar / 2.0; many(if (by > 0) "Move this bead 1 on" else "Move this bead 1 back", kotlin.math.ceil(abs(by) - 1e-6).toInt(), 150); snap("bead-$n") }; need("All three match"); tapOn("Put the pot in", ms = 1500); need("middle"); snap("in"); next() }
        else { snap("chain"); assertFalse(offers("Go on")); many("Move the bead 1 on", 3, 200); need("always the same"); snap("same"); next(); snap("pair"); var k = 0; while (!offers("Go on") && k++ < 30) tapOn("Move the bead 1 on", ms = 100); tick(900); need("÷ 2 = ${nice(s.pa)}"); snap("closed"); next(); snap("choose"); lacks("less"); tapOn("Bar AB"); tapOn("Bar CA"); many("Bar BC", 2, 200); need("less"); snap("sum"); next() }
        answerAny() }
    private fun huts(h: Heard) { if (h.depth <= 3) { snap("path"); assertFalse(offers("Go on")); lacks("15°"); many("Turn a little on", 9, 100); need("every"); snap("turned"); next(); snap("worked"); tapOn("Next hut"); number("30"); need("corner inside"); snap("fade"); number("60"); number("30"); need("equal"); number("15"); number("75"); snap("alone"); number("90"); number("45"); snap("last"); number("45"); need("half"); snap("half"); next(); val x = find("stands (\\d+)° of shore")[1].toInt(); snap("new"); lacks("half"); number("$x"); need("smaller"); number(nice(x / 2.0)); need("Half again"); snap("found"); next() }
        else { snap("letters"); tapOn("180 − x"); need("equal"); tapOn("90 − x ÷ 2"); snap("tile"); tapOn("x ÷ 2"); need("Half the shore"); snap("tiles"); next(); snap("eight"); lacks("120°"); number("120"); need("Half of 240°"); snap("past"); next() }
        snap("across"); assertFalse(offers("Go on")); many("Walk on", 2, 300); need("both look".replace("both", "Both")); snap("walked"); next(); answerAny() }
    private fun where(h: Heard) { if (h.depth <= 3) { snap("try"); assertFalse(offers("Take the lens")); many("Swing the line a little, anticlockwise", 2); snap("swung"); tapOn("Take the lens"); assertEquals(Sense.ANGLE, h.estimates.single().first); waitFor("Go on"); snap("lens"); next() } else { snap("trace"); assertFalse(offers("Go on")); tapOn("Slide it on"); snap("tracing"); var k = 0; while (offers("Slide it on") && k++ < 14) tapOn("Slide it on", ms = 80); need("one ring"); snap("traced"); next() }
        snap("ring"); assertFalse(offers("Go on")); var k = 0; while (!offers("Go on") && k++ < 4) tapOn("Slide the middle left", ms = 80); k = 0; while (!offers("Go on") && k++ < 24) tapOn("Slide the middle right", ms = 80); k = 0; while (!offers("Go on") && k++ < 24) tapOn("Slide the middle left", ms = 80); need("OM = MX"); snap("fits"); next(); snap("cross"); assertFalse(offers("Go on")); tapOn("A place where wheel and ring meet, one side"); need("one more"); snap("one"); tapOn("A place where wheel and ring meet, the other side"); snap("two"); next(); tick(1500); need("XA = XB"); snap("lines"); next(); answerAny() }
    override val walks: Map<String, (Heard) -> Unit> = mapOf("let-go" to ::letGo, "same-story" to ::story, "lens" to ::lens, "pot-stand" to ::pot, "tea-huts" to ::huts, "exactly-where" to ::where)

    private fun tour(way: String, vararg depths: Int) { for (d in depths) { pics = "$way-$d"; nth = 0; val h = open(Mode.TEACH, way, depth = d, seed = 5); walks.getValue(way)(h); assertTrue("not done. On screen: ${onScreen()}", h.done); assertNotNull(h.keep); assertEquals(1, h.answers.size); println("KEEP $way $d: ${h.keep}") } }
    @Test fun t_tourLetGo() = tour("let-go", 1, 2, 3)
    @Test fun t_tourStory() = tour("same-story", 1, 2)
    @Test fun t_tourLens() = tour("lens", 1, 2, 3, 4)
    @Test fun t_tourPot() = tour("pot-stand", 2, 3)
    @Test fun t_tourHuts() = tour("tea-huts", 3, 4)
    @Test fun t_tourWhere() = tour("exactly-where", 3, 4)
    @Test @Config(qualifiers = SHORT) fun u_everyStepFitsAShortPhone() { strict = true; for ((w, ds) in listOf("let-go" to 1..3, "same-story" to 1..2, "lens" to 1..4, "pot-stand" to 2..3, "tea-huts" to 3..4, "exactly-where" to 3..4)) for (d in ds) { pics = "short-$w-$d"; nth = 0; val h = open(Mode.TEACH, w, depth = d, seed = 9, still = true); walks.getValue(w)(h); assertTrue(h.done) } }

    // ------------------------------------------------ with a real finger

    @Test fun f_fingerWhirlsAndLiftingLetsGo() { val h = open(Mode.TEACH, "let-go", depth = 1, seed = 3); val rib = find("points to (\\d+) degrees")[1].toDouble(); val way = if (find("It spins (\\w+)")[1] == "clockwise") -1 else 1; val out = 2.88; val t = Throw(rib, way)
        fun at(p: P) = rimAt("yard", p.dir, p.len, out)
        stroke(listOf(at(t.tip), at(t.at(0.8)), at(t.at(1.7)))); need("Your pencil line stays"); shoot("finger-bet"); tapOn("Whirl and see")
        // Round by a quarter turn, and lift.
        stroke(List(10) { rimAt("yard", rib + way * it * 10.0, 1.62, out) }, 3, rest = false); tick(1500); need("As you drew it"); need("1 wet lines"); shoot("finger-let-go"); next(); assertFalse(h.done)
        tick(1500); val r2 = find("gold rib at (\\d+) degrees")[1].toDouble(); stroke(List(8) { rimAt("yard", r2 - it * 9.0, 1.62, out) }, 3); tick(1200); assertTrue(wetLines() in 1..2) }
    @Test fun f_fingerDrawsAStraightOutPath() { open(Mode.TEACH, "same-story", depth = 1, seed = 4); tick(1800); val a = find("mark is at (\\d+) degrees")[1].toDouble(); stroke(listOf(rimAt("tale", a, 1.0, 2.5), rimAt("tale", a, 2.2, 2.5))); need("That is your guess"); tapOn("See it", ms = 2000); need("Dead straight"); shoot("finger-out") }
    @Test fun f_fingerCaneAndFlag() { val h = open(Mode.TEACH, "let-go", depth = 3, seed = 6); letOne(); next(); many("Lean it 10 degrees less", 3, 1200); need("30° → 60°"); next(); val lean = find("Say it leans (\\d+)°")[1].toInt()
        // A finger on the ring moves the flag. Where it stands tells where T is.
        var t = -1.0; for (a in 0 until 360 step 60) { touch(rimAt("yard", a.toDouble(), 1.0, 2.88), 200); val n = flag(); if (n in 5..145) { t = norm(a - n.toDouble()); break } }; assertTrue("no flag stood anywhere", t >= 0); touch(rimAt("yard", t + 2 * lean - 30, 1.0, 2.88), 100); assertEquals(2.0 * lean - 30, flag().toDouble(), 5.1)
        stroke(listOf(rimAt("yard", t + 2 * lean - 30, 1.1, 2.88), rimAt("yard", t + 2 * lean, 1.1, 2.88))); assertEquals(2.0 * lean, flag().toDouble(), 5.1); assertFalse(h.done); tapOn("Lean it", ms = 2500); need("Right at your flag"); next()
        // And the cane is pulled back by its knob, until it only touches. It was laid on a path that went anticlockwise.
        fun knob(l: Double): Offset { val p = P.polar(1.0, t) + P.polar(1.75, t + 90 + l); return rimAt("yard", p.dir, p.len, 2.88) }; assertFalse(offers("Go on")); stroke(listOf(knob(lean.toDouble()), knob(12.0), knob(0.0)), 6); need("One bead"); assertTrue(offers("Go on")) }
    private fun flag() = onScreen().split(" | ").firstNotNullOfOrNull { Regex("(\\d+)°").matchEntire(it) }?.let { it.groupValues[1].toInt() } ?: 0
    @Test fun f_oneLongDragDoesNotRunOn() { open(Mode.TEACH, "lens", depth = 1, seed = 8); many("Push the wire in a little", 6); tapOn("Take the lens"); waitFor("Go on"); need("A gap of"); next(); val c = room("bench").center; val far = Offset(300f, 0f)
        // Three times across the page: the first touch ends the step, and what is left of the pull does nothing.
        stroke(listOf(c, c + far, c - far, c + far, c - far), 30); need("Now it touches"); lacks("shortest"); assertTrue(offers("Go on")) }

    // ------------------------------------------------ repairs

    private fun mend(bug: String, seed: Int = 5, play: () -> Unit) { pics = "mend-$bug"; nth = 0; val h = open(Mode.REPAIR, bug, seed = seed); snap("start"); assertFalse(offers("Go on")); play(); next(); answerAny(); assertTrue(h.done); assertNotNull(h.keep); val a = h.answers.single(); assertTrue("the question after a repair can show the rule", bug in a.bugAnswers); println("KEEP mend $bug: ${h.keep}") }
    @Test fun r_flashes() = mend(Bug.OUT) { assertFalse(offers("Let go")); many("Flash", 4, 300); snap("flashed"); assertFalse(offers("Let go")); many("Turn the arrow anticlockwise", 2); tapOn("Let go", ms = 1700); need("Never outwards"); snap("gone") }
    @Test fun r_cuts() = mend(Bug.BEND) { val b = room("hose"); val u = min(b.width, b.height) / 2 / 2.6f; touch(b.center + Offset(u, 0f), 1200); need("Straight"); snap("one"); tapOn("Cut it for me", ms = 1200); tapOn("Cut it for me", ms = 1200); need("remembers"); snap("three") }
    @Test fun r_mirror() = mend(Bug.OTHER) { tapOn("Let go", ms = 1300); need("away from her"); snap("away"); tapOn("Turn the rib"); assertFalse(offers("Let go")); val f = find("stands at (\\d+)")[1].toDouble(); val rib = find("rib is at (\\d+)")[1].toDouble(); val to = norm(2 * f - rib); val by = swing(rib, to); many(if (by > 0) "Turn the rib anticlockwise" else "Turn the rib clockwise", (abs(by) / 15).roundToInt()); snap("mirrored"); tapOn("Let go", ms = 1300); need("mirror pictures"); snap("hit") }
    @Test fun r_ant() = mend(Bug.ANY) { many("Lead it on", 3, 200); snap("wet"); need("in the pond"); var k = 0; while (offers("Lead it on") && k++ < 8) tapOn("Lead it on", ms = 200); need("came out at Q"); snap("out"); lacks("50°"); tapOn("Lay the paper on it"); need("50°"); snap("paper"); many("Swing it out by 10°", 4, 200); need("OT ⟂ line"); snap("dry") }
    @Test fun r_closer() = mend(Bug.NEAR) { lacks("cuts"); tapOn("Closer"); snap("nearer"); many("Closer", 2, 300); snap("near"); tapOn("One place where the wire meets the ring"); tapOn("The other place where the wire meets the ring"); need("4.9 < 5"); snap("two") }
    @Test fun r_swung() = mend(Bug.LONG) { lacks("12"); tapOn("The side XT"); need("Is it?"); snap("said"); many("Swing it down", 2, 200); snap("half"); tapOn("Swing it down"); need("= 12"); snap("down") }
    @Test fun r_balloon() = mend(Bug.MIDDLE) { many("Blow", 3, 200); need("always equal"); snap("half"); var k = 0; while (offers("Blow") && k++ < 9) tapOn("Blow", ms = 200); need("third bar"); snap("full") }
    @Test fun r_shrink() = mend(Bug.LEFT) { lacks("90 −"); tapOn("Pull it in"); snap("sixty"); many("Pull it in", 2, 200); need("20° → 10°"); snap("small") }
    @Test fun r_fingers() { open(Mode.REPAIR, Bug.NEAR, seed = 7); val b = room("closer"); val bar = b.bottom - 22 * 2; stroke(listOf(Offset(b.left + 34 * 2, bar), Offset(b.right - 34 * 2, bar)), 12); need("in at one place"); for (n in listOf("One place where", "The other place where")) tapOn(n); need("4.9 < 5")
        open(Mode.REPAIR, Bug.OUT, seed = 7); val spins = if (onScreen().contains("↺")) 1 else -1; many("Flash", 4, 300); val a = find("the last at (\\d+) degrees")[1].toDouble(); assertFalse(offers("Let go")); val t = Throw(a, spins); val tip = rimAt("flashes", a, 1.0, 2.75); val p = t.at(1.0); stroke(listOf(tip, rimAt("flashes", p.dir, p.len, 2.75))); tapOn("Let go", ms = 1700); need("Your arrow was right")
        open(Mode.REPAIR, Bug.ANY, seed = 7); many("Lead it on", 6, 100); need("came out at Q") }

    // ------------------------------------------------ the game

    private fun play(plan: List<Int>, y: Yard) { for ((i, w) in y.cards.withIndex()) { tapOn("Drop ${i + 1}, ${if (w > 0) "anticlockwise" else "clockwise"}", ms = 60); tapOn("Rib ${plan[i]}, at ${plan[i] * 30} degrees", ms = 60) } }
    private fun spin(ms: Long = 4600) { waitFor("Spin"); tapOn("Spin", ms = ms) }
    @Test fun g_wonFromLevelOne() { pics = "game"; nth = 0; val h = open(Mode.PLAY, level = 0.0, seed = 5); snap("level1"); for (level in 1..4) { tick(300); val y = yard(); assertEquals(Yard.people(level).first, y.friends.size); assertFalse(offers("Spin")); play(y.plans(1)[0], y); snap("set$level"); tapOn("Spin", ms = 700); if (level == 3) snap("whirl"); tick(900); if (level == 3) snap("flight"); tick(3200); need("That's enough"); snap("won$level"); next("Next yard") }
        assertEquals(4, h.answers.size); for (a in h.answers) { assertTrue(a.correct); assertEquals(a.rightAnswer, a.given); assertEquals("find-rib", a.family) }
        tick(300); val y = yard(); assertEquals(72, y.marks); snap("level5"); val aim = y.aimed()!!; for ((i, m) in aim.withIndex()) { tapOn("Drop ${i + 1}, ", ms = 60); touch(rimAt("yard", m * 5.0, 1.0, 2.3), 100) }
        for ((i, m) in aim.withIndex()) { tapOn("Drop ${i + 1}, ", ms = 60); val now = find("Drop ${i + 1}, \\w+, at (\\d+)")[1].toDouble() / 5; val by = swing(now * 5, m * 5.0) / 5; many(if (by > 0) "Move this drop on by 5 degrees" else "Move this drop back by 5 degrees", abs(by).roundToInt()) }; snap("marks"); spin(); need("That's enough"); snap("won5"); assertTrue(h.answers.last().correct); next("Next yard")
        tick(300); snap("level6"); val a = find("One drop sits at (\\d+) degrees")[1].toDouble(); val b = find("one at (\\d+) degrees")[1].toDouble(); val half = norm(b - a) / 2; val m = Yard.meeting(Random(1)).copy(a = a, b = b); assertEquals(half, norm(m.f - a), 1e-9); assertFalse(offers("Spin")); tapOn("Walk her round, clockwise"); tapOn("Spin", ms = 4600); need("past her"); assertFalse(offers("That's enough")); snap("missed6"); tapOn("Move her"); tapOn("Walk her round, clockwise"); tapOn("Spin", ms = 4600); need("past her"); assertTrue("nobody is kept here", offers("That's enough")); tapOn("Move her"); snap("trail6"); touch(rimAt("meet", m.f, m.d, 2.3)); snap("moved6"); tapOn("Spin", ms = 4600); need("Both drops"); snap("won6"); next("Make a yard")
        tick(300); snap("own"); assertFalse(offers("Play it")); touch(rimAt("own", 60.0, 2.0, 2.3)); snap("own-moved"); assertTrue(Regex("\\d+\\+? plan").containsMatchIn(onScreen())); tapOn("That's enough"); assertTrue(h.done); println("KEEP game: ${h.keep}") }
    @Test fun g_lostThenMended() { pics = "lost"; nth = 0; val h = open(Mode.PLAY, level = 0.5, seed = 11); val y = yard(); val best = y.plans(1)[0]; val wrong = y.by(Bug.OUT, best) ?: listOf(0, 1, 2); play(wrong, y); spin(); snap("lost"); assertFalse(sees("Next yard")); val a = h.answers.single(); assertFalse(a.correct); assertEquals(y.write(best), a.rightAnswer); assertEquals("the rib that points at them", Bug.OUT, a.bugAnswers.entries.firstOrNull { it.value == a.given }?.key)
        tapOn("Show me a line"); need("one for ↺, one for ↻"); snap("line"); for ((i, m) in wrong.withIndex()) if (y.cards.isNotEmpty() && m !in best) { tapOn("Drop ${i + 1}, ", ms = 60) }; for (i in y.cards.indices) { tapOn("Drop ${i + 1}, ", ms = 60); if (!sees("Drop ${i + 1}, ${if (y.cards[i] > 0) "anticlockwise" else "clockwise"}, not placed")) { val now = find("Drop ${i + 1}, \\w+, at (\\d+)")[1].toInt() / 30; tapOn("Rib $now, ", ms = 60) } }
        play(best, y); spin(); need("That's enough"); snap("mended"); assertEquals("only the first plan is evidence", 1, h.answers.size); tapOn("That's enough"); assertTrue(h.done) }
    @Test fun g_stillShowsWhatHappened() { val h = open(Mode.PLAY, level = 0.0, seed = 2, still = true); val y = yard(); play(y.plans(1)[0], y); tapOn("Spin"); need("Splash"); assertTrue(h.answers.single().correct) }

    // ------------------------------------------------ questions

    private fun ask(q: Q, seed: Int = 3, depth: Int = 3): Heard = open(Mode.ASK, problem = q, seed = seed, depth = depth)
    private fun leave(h: Heard, right: Boolean, given: String? = null) { val a = h.answers.single(); assertEquals("${a.family}: ${a.given} for ${a.rightAnswer}", right, a.correct); if (given != null) assertEquals(given, a.given); if (!right) tapOn("Show me why", ms = 1800) else tick(1800); snap("why"); next(); assertTrue(h.done); assertNotNull(h.keep) }
    private fun type(q: Q, s: String, ok: Boolean, seed: Int = 3) { pics = "ask-${q.family}-$seed"; nth = 0; val h = ask(q, seed); snap("asked"); assertFalse(offers("Go on")); for (c in s) tapOn(if (c == '√') "root" else if (c == '.') "point" else "$c", ms = 60); snap("typed"); tapOn("Done", ms = 1100); snap("said"); leave(h, ok, q.heard(s)) }
    @Test fun q_typedRightAndWrong() { val r = Random(8); val w = World(); for ((i, q) in listOf(Make.square(r, Task.Part.SPOKE, false, w), Make.square(r, Task.Part.PAIR, false, w), Make.square(r, Task.Part.CHORD, false, w), Make.square(r, Task.Part.CHORD, true, w), Make.pot(r, true, true), Make.pot(r, false, true), Make.pot(r, false, false), Make.far(r, 5, 13, false, false), Make.far(r, 6, 9, true, false), Make.far(r, 8, 17, false, true), Make.lean(r, false, false, false), Make.lean(r, true, false, false), Make.lean(r, false, true, false), Make.lean(r, true, true, true)).withIndex()) { val bad = q.bugAnswers.values.firstOrNull() ?: "7"; type(q, q.answer, true, 20 + i); type(q, bad, false, 40 + i) } }
    @Test fun q_threadsByBeads() { val r = Random(3); val w = World(); for ((i, q) in listOf(Make.meets(r, w, true, false), Make.meets(r, w, false, true, true), Make.meets(r, w, false, false)).withIndex()) { pics = "ask-meets-$i"; nth = 0; val names = listOf("Misses", "Touches", "Cuts"); val h = ask(q); snap("asked"); tapOn(names[q.answer.toInt()], ms = 400); leave(h, true); val wrong = (q.answer.toInt() + 1) % 3; val h2 = ask(q, 5); tapOn(names[wrong], ms = 400); snap("said"); leave(h2, false, "$wrong") } }
    @Test fun q_pathsAreDrawnOrFound() { val r = Random(4); for ((i, kind) in Task.Kind.entries.withIndex()) { val q = Make.fly(r, kind, false); val t = (q.task as Task.Fly).t; pics = "ask-fly-$i"; nth = 0; var h = ask(q); snap("asked"); assertFalse(offers("Let go")); tapOn("Straight out, along the rib"); snap("chosen"); tapOn("Let go", ms = 1100); snap("said"); leave(h, false, q.bugAnswers[Bug.OUT]); h = ask(q); tapOn("Bending on, round the ring"); tapOn("Let go", ms = 1100); leave(h, false, Make.BENDS)
            h = ask(q); val b = room("figure"); val u = (min(b.width, b.height) - 28 * 2) / 2 / 2.3f; fun at(p: P) = b.center + Offset((p.x * u).toFloat(), (-p.y * u).toFloat())
            stroke(listOf(at(t.tip), at(t.at(1.0)), at(t.at(1.8)))); assertTrue(offers("Let go")); snap("drawn"); tapOn("Let go", ms = 400); leave(h, true)
            val back = Make.fly(r, kind, true); pics = "ask-back-$i"; nth = 0; h = ask(back); snap("asked"); tapOn("One place on along the rim"); val a = back.answer.toInt() / 15; many("One place on along the rim", a); tapOn("One place back on the rim"); tapOn("One place on along the rim"); snap("held"); assertTrue(h.answers.isEmpty()); tapOn("From here", ms = 1100); leave(h, true, back.answer); for ((bug, v) in back.bugAnswers) { h = ask(back); many("One place on along the rim", v.toInt() / 15 + 1); tapOn("From here", ms = 1100); snap("said-$bug"); leave(h, false, v) } } }
    @Test fun q_ribsForAFriend() { val r = Random(6); for ((i, q) in listOf(Make.wet(r, false, 12, false), Make.wet(r, true, 72, false), Make.wet(r, false, 12, true), Make.wet(r, false, 72, true)).withIndex()) { val t = q.task as Task.Wet; pics = "ask-wet-$i"; nth = 0; val m = q.answer.drop(1).removeSuffix("°").toDouble(); val w = q.answer.first(); fun set(a: String) { if (t.free) tapOn(if (a.first() == '↺') "Spin it anticlockwise" else "Spin it clockwise"); val to = a.drop(1).removeSuffix("°").toDouble(); val b = room("figure"); val u = (min(b.width, b.height) - 28 * 2) / 2 / 2.24f; touch(b.center + Offset((u * kotlin.math.cos(to * Math.PI / 180)).toFloat(), (-u * kotlin.math.sin(to * Math.PI / 180)).toFloat())) }
            var h = ask(q); snap("asked"); assertFalse(offers("Spin")); set(q.answer); snap("set"); tapOn("Spin", ms = 300); leave(h, true); assertTrue(m >= 0 && w in "↺↻"); for ((b, v) in q.bugAnswers) { h = ask(q); set(v); tapOn("Spin", ms = 1100); snap("said-$b"); leave(h, false, v) } } }
    @Test fun q_chaseThroughAFigure() { val r = Random(9); for (k in Chase.Kind.entries) { val q = Make.proof(r, k); val c = (q.task as Task.Proof).chase; pics = "ask-proof-$k"; nth = 0; var h = ask(q, 4, 4); snap("asked"); number("11", end = "Write"); waitText("does not come to 11°"); for (a in c.open) { tapOn("Corner $a", ms = 60); number("${c.size(a).roundToInt()}", end = "Write"); waitText("$a ${c.size(a).roundToInt()} degrees") }; snap("chased"); assertTrue(h.answers.isEmpty()); number(q.answer); leave(h, true, q.answer); h = ask(q, 6, 4); tapOn("Corner ${c.goal}"); number("7"); snap("said"); leave(h, false, "7") } }
    private fun waitText(s: String) { var k = 0; while (!said(s) && k++ < 60) { Thread.sleep(50); tick(50) }; need(s); tick(100) }
    @Test fun q_hintsAndHalfWrittenThings() { val q = Make.far(Random(1), 5, 13, false, false); val h = ask(q); tapOn("Hint"); need("Draw the spoke"); tapOn("One more hint"); need("across"); tapOn("root"); assertFalse("a bare root is no number", offers("Done")); tapOn("rub out"); number("12"); val a = h.answers.single(); assertEquals(2, a.hints); assertTrue(a.correct); assertNotNull(a.look) }

    // ------------------------------------------------ the transfer tasks

    @Test fun p_tableAndFrame() { val seen = HashSet<String>(); for (d in 2..4) for (seed in 1..24) { var h = open(Mode.PROVE, depth = d, seed = seed); val frame = sees("hoop"); val gap = sees("gap"); if (sees("You whirl a ball") || !seen.add("$frame $gap")) continue; pics = "prove-$d-$frame"; nth = 0; snap("asked"); assertFalse(offers("Go on")); lacks("square")
            val answer = if (frame) find("bars are (\\d+), (\\d+), (\\d+)").drop(1).map { it.toInt() }.let { it[0] + it[2] - it[1] }.toString() else find("each (\\d+) centimetres").let { it[1].toInt() }.let { if (gap) nice(Table(it).gap) else "${2 * it}" }
            for (c in answer) tapOn(if (c == '.') "point" else "$c", ms = 60); snap("typed"); tapOn("Done", ms = 700); snap("said"); tick(1700); snap("why"); val a = h.answers.single(); assertTrue(a.correct); assertNotNull(a.look); assertEquals(if (frame) "pot-stand" else "square-fact", a.family); next(); assertTrue(h.done); assertNotNull(h.keep); println("KEEP prove: ${h.keep}"); if (!frame) assertTrue("the Rule Book tells of this very table: ${h.keep}", answer in h.keep.toString())
            h = open(Mode.PROVE, depth = d, seed = seed); val d1 = if (frame) "9" else find("each (\\d+) centimetres")[1]; number(if (gap) "9" else d1); if (!frame && !gap) need("one spoke"); assertFalse(h.answers.single().correct); tick(2000); next(); assertTrue(h.done) }; assertEquals(3, seen.size) }

    @Test fun p_ballToldInWords() { val seen = HashSet<Pair<Boolean, String?>>(); for (d in 2..4) for (seed in 1..14) { var h = open(Mode.PROVE, depth = d, seed = seed); if (!sees("You whirl a ball")) continue; val way = if (onScreen().contains("↺")) 1 else -1; val aim = sees("Where do you let go"); val told = find(if (aim) "it flies (\\w+)" else "Let go in the (\\w+)")[1]; assertEquals("the reverse is asked of those who go deep", d >= 3, aim)
            // Once round the winds, anticlockwise from above. On a string the way is a quarter turn on from the place.
            val winds = listOf("east", "north", "west", "south"); val i = winds.indexOf(told); assertTrue(told, i >= 0); val truth = winds[Math.floorMod(if (aim) i - way else i + way, 4)]; val north = find("North points to (\\d+)")[1].toDouble()
            for ((k, w) in winds.withIndex()) { val bug = if (w == truth) null else if (w == told) Bug.OUT else if (k == (winds.indexOf(truth) + 2) % 4) Bug.OTHER else ""; if (!seen.add(aim to bug)) continue; h = open(Mode.PROVE, depth = d, seed = seed); pics = "prove-wind-$aim-${bug?.ifEmpty { "back" } ?: "right"}"; nth = 0; assertFalse(offers("Let go")); lacks("square"); snap("asked"); val b = room("winds"); val r = min(b.width, b.height) / 2 - 60
                // Half of them with a finger, half as a screen reader would.
                if (k % 2 == 0) touch(b.center + Offset((r * kotlin.math.cos((north - 90 + k * 90) * Math.PI / 180)).toFloat(), (-r * kotlin.math.sin((north - 90 + k * 90) * Math.PI / 180)).toFloat())) else tapOn(w.replaceFirstChar(Char::uppercase)); assertTrue(h.answers.isEmpty()); snap("picked"); tapOn("Let go", ms = 1500); snap("flies"); tick(1500); snap("why"); val a = h.answers.single(); assertEquals(w, a.given); assertEquals(truth, a.rightAnswer); assertEquals(w == truth, a.correct); assertEquals("which-way", a.family); assertEquals(bug?.ifEmpty { null }, a.bugAnswers.entries.firstOrNull { it.value == w }?.key); need("string ⟂ path"); next(); assertTrue(h.done); assertNotNull(h.keep); if (w == truth) println("KEEP wind: ${h.keep}") } }; assertEquals("forward and back, right and in three wrong ways: $seen", 8, seen.size) }
    /** Every round thing a question can be about is drawn as itself, and has a ground of its own. */
    @Test fun q_everyRoundThing() { val r = Random(12); pics = "things"; nth = 0; for (name in ROUND + listOf("a lake", "a wheel")) { val old = Make.square(r, Task.Part.SPOKE, false, World()); val q = Q(old.family, old.difficulty, old.answer, old.bugAnswers, old.task, name, old.stage, old.key); assertTrue(name, q.stuff != Stuff.PAGE); val h = open(Mode.ASK, problem = q, seed = 3, depth = 2); need(name); snap(name.substringAfter(' ').replace(' ', '-')); assertTrue(h.answers.isEmpty()) } }
}
internal val ROUND = listOf("a plate", "a roti", "the centre circle", "a coin", "a lid", "a drum skin", "a cymbal", "a well", "a game piece", "a bus wheel", "a bike wheel", "a table top", "a camera lens", "a glass dish", "a rangoli")
