package org.navgurukul.geometry.g13

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.navgurukul.geometry.bench.Heard
import org.navgurukul.geometry.bench.TopicBench
import org.navgurukul.geometry.bench.offers
import org.navgurukul.geometry.bench.sees
import org.navgurukul.geometry.bench.slide
import org.navgurukul.geometry.bench.tapOn
import org.navgurukul.geometry.bench.type

// A play-through for every way in, for any seed and any depth. On the way each step is checked: no answer before it was asked for, no main button before anything was done, short words, true sums.

// ---------------------------------------------------------------------------------------------------- eyes and hands

internal fun TopicBench.need(text: String) = assertTrue("'$text' is missing. On screen: ${onScreen()}", sees(text))
internal fun TopicBench.lacks(text: String) = assertTrue("'$text' should not be there. On screen: ${onScreen()}", !sees(text))
internal fun TopicBench.waits(button: String) = assertFalse("'$button' is live too early. On screen: ${onScreen()}", offers(button))
/** The middle of what is described so, in pixels of the screen. */
internal fun TopicBench.at(says: String): Offset = rule.onAllNodes(hasContentDescription(says, substring = true)).fetchSemanticsNodes().let { assertTrue("no '$says'. On screen: ${words()}", it.isNotEmpty()); (it.firstOrNull { n -> n.config[SemanticsProperties.ContentDescription].any { t -> t == says } } ?: it[0]).boundsInRoot.center }
internal fun TopicBench.box(tag: String) = rule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().first().boundsInRoot
/** Everything a screen reader would say. */
internal fun TopicBench.said(): List<String> = rule.onAllNodes(hasContentDescription("", substring = true)).fetchSemanticsNodes().flatMap { it.config[SemanticsProperties.ContentDescription] }
/** Hands in what is typed. With big letters the button is shorter. */
internal fun TopicBench.hand(ms: Long = 400) = tapOn(if (offers("OK")) "OK" else "Done", ms = ms)
/** One stroke of the finger through all of [ps]. */
internal fun TopicBench.stroke(ps: List<Offset>, hold: Boolean = false, steps: Int = 10, each: () -> Unit = {}) { val root = rule.onRoot(); root.performTouchInput { down(ps[0]) }; tick(16); for ((x, y) in ps.zipWithNext()) for (i in 1..steps) { root.performTouchInput { moveTo(x + (y - x) * (i / steps.toFloat())) }; tick(16); each() }; if (!hold) { root.performTouchInput { up() }; tick(300) } }
/** How many lines the main words take. */
internal fun TopicBench.lines(): Int = rule.onAllNodes(hasTestTag("caption"), useUnmergedTree = true).fetchSemanticsNodes().maxOfOrNull { n -> ArrayList<TextLayoutResult>().also { n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(it) }.firstOrNull()?.lineCount ?: 0 } ?: 0

// ---------------------------------------------------------------------------------------------------- sums

private const val NUM = "\\(?−?\\d+°?\\)?"
private val CHAIN = Regex("$NUM(?: [+−×÷] $NUM)+(?: = $NUM(?: [+−×÷] $NUM)*)+")
/** Works out "5 × 180° − 360°" and "(5 − 2) × 180°". */
internal fun worth(s: String): Double { val t = Regex("\\d+|[()+−×÷]").findAll(s).map { it.value }.toList(); var i = 0
    lateinit var sum: () -> Double
    fun one(): Double = when (val x = t[i++]) { "(" -> sum().also { i++ }; "−" -> -one(); else -> x.toDouble() }
    fun product(): Double { var a = one(); while (i < t.size && t[i] in listOf("×", "÷")) a = if (t[i++] == "×") a * one() else a / one(); return a }
    sum = { var a = product(); while (i < t.size && t[i] in listOf("+", "−")) a = if (t[i++] == "+") a + product() else a - product(); a }
    return sum() }
/** Every sum in [text] is true. */
internal fun trueSums(text: String) { for (m in CHAIN.findAll(text.replace(Regex(" (pieces|corners|feet)(?= ×)"), ""))) { val v = m.value.split(" = ").map(::worth); for (x in v) assertEquals("${m.value} in $text", v[0], x, 1e-9) } }

/** What must hold on every screen: two lines of main words, three for someone who has asked for big letters. */
internal fun TopicBench.look(where: String) { val n = lines(); val big = rule.onAllNodes(hasTestTag("caption"), useUnmergedTree = true).fetchSemanticsNodes().any { it.layoutInfo.density.fontScale > 1.2f }; assertTrue("$where: the main words take $n lines: ${words()}", n <= if (big) 3 else 2); trueSums(words()) }

// ---------------------------------------------------------------------------------------------------- the ways in

/** Answers the question at the end, whatever it is, and leaves. */
internal fun TopicBench.lastQuestion(h: Heard, say: String = "360") { assertEquals("told too early", 0, h.answers.size); assertFalse(h.done); look("question"); waits("Go on")
    if (sees("Nothing written yet")) { waits("Done"); type(say); hand(2600) } else { need("It covers"); tapOn("It can't", ms = 900); if (h.answers.isEmpty()) { look("why"); tapOn("Its corner does not go into") }; tick(2600) }
    val a = h.answers.single(); assertEquals(a.given == a.rightAnswer, a.correct); look("answered"); tapOn("Go on"); assertTrue(h.done) }

internal fun TopicBench.sailHome() { repeat(120) { if (!sees("Home again")) { waits("Go on"); if (offers("Sail on")) { look("shore"); tapOn("Sail on", ms = 2500) } else tapOn("Swing the bow 10 degrees", ms = 60) } }; need("Home again"); need("= 360°"); look("home") }
/** [misses] wrong turns in the fog, then the right one, worked out from the turns that are told. */
internal fun TopicBench.throughTheFog(misses: Int, pictures: String? = null) { need("Fog hides the last corner"); lacks("= 360°"); waits("Sail on"); waits("Go on"); look("fog"); pictures?.let { shoot("$it-1") }
    val truth = 360 - worth(Regex("([^|]*) \\+ \\?").find(words())!!.groupValues[1]).toInt(); assertTrue("$truth", truth in 45..130)
    fun swing(to: Int) { repeat(80) { val now = Regex("swung (\\d+) degrees").find(said().joinToString())!!.groupValues[1].toInt(); if (now != to) tapOn(if (now < to) "Swing the bow 5 degrees" else "Swing the bow 5 degrees back", ms = 40) } }
    repeat(misses) { i -> swing(truth + if (i == 0) -10 else 15); need("+ ${truth + if (i == 0) -10 else 15}°"); look("bow"); if (i == 0) pictures?.let { shoot("$it-2") }; tapOn("Sail on", ms = 2400); lacks("Home, facing"); waits("Go on"); need(if (i == 0) "lost its way" else "Once round is 360° in all"); look("lost"); if (i == 0) pictures?.let { shoot("$it-3") } }
    swing(truth); tapOn("Sail on", ms = 2400); need("Home, facing as it began"); need("+ $truth° = 360°"); look("out of the fog"); pictures?.let { shoot("$it-4") }; tapOn("Go on") }
/** Pushes corners in past the line between their neighbours, one after the other, until one points in. */
private fun TopicBench.dent(n: Int, done: String) { for (i in 1..n) if (!sees(done)) { waits("Go on"); val p = at("Corner $i"); val m = (at("Corner ${i % n + 1}") + at("Corner ${(i + n - 2) % n + 1}")) / 2f; stroke(listOf(p, m + (m - p) * 0.6f), steps = 60) }; need(done) }
internal fun TopicBench.squeeze() { slide("squeeze", 1f); tick(900) }

internal fun TopicBench.walkIsland(h: Heard) { if (h.depth >= 3) throughTheFog(if (h.still) 2 else 1) else { need("Push the boat"); sailHome(); tapOn("Go on"); need("Seven corners now"); lacks("360"); look("bet"); waits("Go on"); tapOn(if (h.still) "The same" else "Less", ms = 14000); need("360°"); waits("Go on"); look("squeeze"); squeeze(); need("one full disc"); look("disc"); tapOn("Go on") }
    if (h.depth == 2) { need("Can it turn more"); waits("Go on"); look("pull"); val a = at("Corner 2"); val c = box("sea").center - a; stroke(listOf(a, a + Offset(c.x * 0.15f - c.y * 0.25f, c.y * 0.15f + c.x * 0.25f)), steps = 60); need("Still 360°"); for (i in 1..5) if (sees("Still 360°")) { waits("Go on"); tapOn("Shore $i") }; need("Nobody can"); look("nobody"); tapOn("Go on") }
    if (h.depth >= 2) { if (!sees("swings back")) { need("Now push a corner"); waits("Go on") }; look("push"); dent(Regex("with (\\d) corners").find(said().joinToString())!!.groupValues[1].toInt(), "swings back"); look("dent"); squeeze(); need("One full disc is left"); look("one disc"); tapOn("Go on") }
    if (h.depth >= 3) { need("Tap a corner"); waits("Go on"); look("sand"); for (i in 1..5) { tapOn("Fill corner $i", ms = 700); look("sand $i") }; need("5 × 180° = 900°"); squeeze(); need("5 × 180° − 360° = 540°"); look("sand left"); tapOn("Go on"); need("two half turns"); look("two"); tapOn("Go on") }
    lastQuestion(h) }

/** Says how often two loops will wind the ribbon, from what can be seen of them; [right] or not. */
internal fun TopicBench.foretell(right: Boolean = true, pictures: String? = null) { for (i in 1..2) { val seen = said().first { "loop" in it }; assertFalse(seen, Regex("wound|once|twice|times").containsMatchIn(seen)); waits("Go on"); look("loop $i"); pictures?.let { shoot("$it-$i") }
    val curls = Regex("with (\\d) curls").find(seen)?.groupValues?.get(1)?.toInt() ?: 0; val truth = if ("inside" in seen) 1 + curls else if ("outside" in seen) curls - 1 else 1; val names = listOf("Not at all", "Once", "Twice", "3 times", "4 times")
    tapOn(names[if (right) truth else 0], ms = 4600); if (i == 1) need(if (right) "Yes, ${names[truth].lowercase()}" else "It wound ${names[truth].lowercase()}") else need(if (truth == 1) "one turn is left" else "${names[truth]}, the other way"); look("loop $i told"); pictures?.let { shoot("$it-$i-told") }; tapOn("Go on") } }
internal fun TopicBench.walkLoop(h: Heard) { val ms = 4600L; if (h.depth >= 4) foretell(!h.still) else { need("Draw any loop"); waits("Go on"); look("any"); tapOn("Try a figure of eight", ms = ms); need("unwound"); look("eight"); tapOn("Try an oval", ms = ms); need("It wound once"); look("once"); tapOn("Go on") }
    waits("Go on"); lacks("Try a"); look("order"); tapOn("Show me some loops"); for (x in listOf("an oval", "an oval", "a curl")) { tapOn("Try $x", ms = ms); look(x) }
    if (h.depth >= 4) { need("That wound it twice"); waits("Go on"); tapOn("Try two curls", ms = ms); need("3 times: three full turns") } else need("Twice: two full turns"); look("wound"); tapOn("Go on")
    if (h.depth < 4) { need("no ribbon"); tapOn("Show me some loops"); tapOn("Try a bean", ms = ms); need("That wound it once"); waits("Go on"); tapOn("Try a figure of eight", ms = ms); need("Nothing left"); look("none"); tapOn("Go on") }
    need("half"); look("half"); if (h.still) { for (x in listOf("a figure of eight", "a curl")) { tapOn("Try $x", ms = ms); need("no half"); waits("Go on"); look("no half") } }; tapOn("Nobody can"); need("only whole turns"); look("whole"); tapOn("Go on", ms = 7600)
    if (h.depth >= 3) { need(if (h.depth >= 4) "Eight tips" else "Five tips"); waits("Done"); look("star"); val each = if (h.depth >= 4) 135 else 144; for (x in listOf(if (h.depth >= 4) "45" else "72", "90")) { type(x); hand(); waits("Go on"); look("star $x") }; need("shared by"); type("0$each"); hand(); need("turns of $each° make"); look("star done"); tapOn("Go on") }
    lastQuestion(h) }

/** The slab under the cloth: [misses] wrong numbers for each question first. */
internal fun TopicBench.underTheCloth(misses: Int, pictures: String? = null) { val all = Regex("make (\\d+)°").find(words())!!.groupValues[1].toInt(); val n = all / 180; need("How many sides"); lacks("$n sides"); waits("Go on"); look("cloth"); pictures?.let { shoot("$it-1") }
    repeat(misses) { i -> type("${n + 2 - i}"); hand(900); need(if (i == 0) "${n + 2} sides give ${n + 2} pieces from the middle: ${180 * (n + 2)}°" else "How many of them make"); waits("Go on"); look("cloth no"); if (i == 0) pictures?.let { shoot("$it-2") } }
    type("$n"); hand(1200); need("Yes, $n sides"); lacks("${all - 360}"); look("own"); pictures?.let { shoot("$it-3") }
    repeat(misses) { i -> type(if (i == 0) "$all" else "180"); hand(600); need(if (i == 0) "no corners of the slab" else "Take off 360°"); waits("Go on"); look("own no") }
    type("${all - 360}"); hand(1200); need("$all° − 360° = ${all - 360}°"); look("own yes"); pictures?.let { shoot("$it-4") }; tapOn("Go on") }
internal fun TopicBench.walkCuts(h: Heard) { if (h.depth >= 4) underTheCloth(if (h.still) 2 else 1) else { need("The same slab, twice"); waits("Go on"); look("two slabs"); tapOn("Cut Asha", ms = 900); look("Asha"); tapOn("Cut Dev", ms = 900); need("two totals"); look("totals"); tapOn(if (h.still) "Asha" else "Dev", ms = 900); lacks("360°"); look("tips"); tapOn("Tip at corner 2"); need("own"); look("own tip"); for (i in 1..6) { tapOn("Tip $i at the middle", ms = 120); look("tip $i") }; tick(1000); need("6 × 180° − 360° = 720°"); look("Dev too"); tapOn("Go on") }
    val n = Regex("with (\\d) sides").find(said().joinToString())!!.groupValues[1].toInt(); assertEquals(if (h.depth >= 4) 9 else 8, n); look("dot"); tapOn("Cut to corner 1"); need("edge"); look("edge"); for (i in 2..n - 1) { waits("Go on"); tapOn("Cut to corner $i"); look("cut $i") }; tick(900); look("all cut")
    waits("Done"); for (x in listOf("360", "90")) { type(x); hand(); waits("Go on"); look("side $x") }; need("Half of 360° is 180°"); type("180"); hand(); look("side")
    if (h.depth >= 3) { waits("Go on"); tapOn("360°"); need("how much is extra"); waits("Go on"); look("corner"); tapOn("Nothing", ms = 1400); need("nothing to take off"); look("nothing") }; tapOn("Go on"); lastQuestion(h, "1080") }

/** Hooks the band on the first peg that is ready for it. */
private fun TopicBench.hook() = tapOn(said().first { it.startsWith("Hook the band on peg") }, ms = 700)
/** A band for a total: [misses] bands that are too small are handed in first, and one peg too many goes on and off again where there is room. */
internal fun TopicBench.bandFor(misses: Int, pictures: String? = null) { val want = Regex("make (\\d+)°").find(words())!!.groupValues[1].toInt(); val n = want / 180 + 2; val go = "It makes $want°"; waits(go); waits("Take one off"); look("band"); pictures?.let { shoot("$it-1") }
    for (i in 4..n) { hook(); if (i < n && i - 4 < misses) { tapOn(go); need(if (i == 4) "4 corners hold 2 pieces: 360°. You want $want°" else "How many pieces make $want°"); waits(go); waits("Go on"); look("band no"); if (i == 4) pictures?.let { shoot("$it-2") } } }
    if (n < 7) { hook(); tapOn("Take one off") }; need("round $n pegs"); look("band ready"); tapOn(go); need("Yes: ${n - 2} pieces"); need("${n - 2} pieces × 180° = $want°"); look("made"); pictures?.let { shoot("$it-3") } }
internal fun TopicBench.walkPegs(h: Heard) { if (h.depth >= 3) { bandFor(if (h.still) 2 else 1); tapOn(Regex("And \\d+ corners").find(words())!!.value) } else { need("Three pegs"); waits("Go on"); look("three"); tapOn("Show me", ms = 2500); need("180° + 180° = 360°"); look("shown"); tapOn("Go on"); waits("Go on"); look("shines"); hook(); need("Five corners"); lacks("540"); look("five")
        for (x in listOf("360", "720")) { type(x); hand(); waits("Go on"); look("five $x") }; need("what is 3 × 180°"); type("540"); hand(); need("3 pieces × 180° = 540°"); look("five yes"); tapOn("Go on"); need("any peg, twice"); hook(); look("six"); hook(); need("Seven corners"); lacks("900"); type("1260"); hand(); look("seven no"); type("900"); hand(); need("5 pieces × 180° = 900°"); look("seven"); tapOn(if (h.depth <= 1) "Go on" else "And 20 corners?") }
    lastQuestion(h, "720") }

private fun TopicBench.piece(way: String) { for (c in way) tapOn(if (c == 'L') "Bend left" else "Bend right", ms = 60) }
/** Ten slabs that are home already: [misses] wrong bends, then 36°. */
internal fun TopicBench.tenSlabs(misses: Int, pictures: String? = null) { need("Ten equal slabs close this path"); lacks("36"); waits("Done"); look("hoop"); pictures?.let { shoot("$it-1") }
    repeat(misses) { i -> val x = if (i == 0) 30 else 72; type("$x"); hand(1700); need(if (i == 0) "10 bends of 30° make 300°. Such a path stays open" else "all ten bends together"); lacks("36°"); waits("Go on"); look("hoop $x"); pictures?.let { shoot("$it-${i + 2}") } }
    type("36"); hand(1700); need("360° ÷ 10 = 36°"); look("hoop yes"); pictures?.let { shoot("$it-4") }; tapOn("Go on") }
internal fun TopicBench.walkPath(h: Heard) { val ms = 5400L; if (h.depth >= 3) tenSlabs(if (h.still) 2 else 1) else { need("How many until it is home"); lacks("360"); look("ring"); tapOn(if (h.still) "10 copies" else "5 copies", ms = ms); need("Ten"); need("10 × 36° = 360°"); look("ring home"); tapOn("Go on") }
    need("your own piece"); waits("Go on"); look("free"); piece("LLL"); look("bet"); tapOn("Never", ms = ms); need("3 full turns"); need("10 × 108° = 1080°"); look("free home"); tapOn("Go on")
    need("five copies"); piece("L"); for (i in 1..3) { tapOn("5 copies", ms = ms); need(if (i < 3) "It took 10 copies of 36°" else "each bends 72°"); waits("Go on"); look("five no $i"); tapOn("Take one off"); piece("L") }; piece("L"); tapOn("5 copies", ms = ms); need("Just as you said"); look("five"); tapOn("Go on")
    need("never comes home"); piece("L"); for (i in 1..3) { tapOn("Never", ms = ms); need("copies"); waits("Go on"); look("never no $i"); tapOn("Take one off"); piece("L") }; piece("R"); tapOn("Never", ms = ms); need("cancel"); look("never"); tapOn("Go on")
    if (h.depth >= 3) { need("Home after two copies"); piece("L"); for (i in 1..3) { tapOn("2 copies", ms = ms); waits("Go on"); look("two no $i"); tapOn("Take one off"); piece("L") }; need("each bends 180°".takeIf { sees(it) } ?: "how many copies"); piece("LLLL"); tapOn("2 copies", ms = ms); need("bend both ways"); waits("Go on"); look("two, one way"); piece("LR"); tapOn("2 copies", ms = ms); need("2 × 180° = 360°"); look("two"); tapOn("Go on") }
    lastQuestion(h, "150") }

/** Three corners at the post, and the dent worked out from them after [misses] wrong numbers. */
internal fun TopicBench.closeTheDent(misses: Int, pictures: String? = null) { need("This tile has a dent"); waits("Done"); waits("Go on"); look("dent"); pictures?.let { shoot("$it-1") }; tapOn("Half turn", ms = 900); look("dent 2"); tapOn("Half turn", ms = 900); need("Only the dent is missing"); look("dent 3"); pictures?.let { shoot("$it-2") }
    val three = worth(Regex("([^|]*) \\+ \\?").find(words())!!.groupValues[1]).toInt(); lacks("${360 - three}")
    repeat(misses) { i -> type(if (i == 0) "180" else "100"); hand(900); need(if (i == 0) "With 180° the corners would make ${three + 180}°" else "Three corners make $three°"); waits("Go on"); look("dent no") }
    type("${360 - three}"); hand(3600); need("The dent fits"); need("+ ${360 - three}° = 360°"); look("dent yes"); pictures?.let { shoot("$it-3") }; tapOn("Go on") }
internal fun TopicBench.walkTile(h: Heard) { if (h.depth >= 4) closeTheDent(if (h.still) 2 else 1) else { need("Nobody wants this tile"); waits("Go on"); look("bet"); tapOn(if (h.still) "Yes, it will" else "No", ms = 900); lacks("= 360°"); for (i in 1..3) { waits("Go on"); look("swing $i"); tapOn("Half turn", ms = 900) }; tick(2800); need("= 360°"); look("covers"); tapOn("Go on")
        val m = box("floor").center; need("Pull any corner"); waits("Go on"); look("pull"); for (i in 1..4) if (sees("Pull any corner") || sees("Try an even worse")) { waits("Go on"); val p = at("Corner $i"); val d = p - m; stroke(listOf(p, p + Offset(d.x * 0.1f - d.y * 0.35f, d.y * 0.1f + d.x * 0.35f)), steps = 60); look("pulled $i") }; if (h.depth >= 3) { need("Now push one corner in".takeIf { sees(it) } ?: "Even with a dent"); dent(4, "Even with a dent"); look("floor dent"); if (!offers("Go on")) { val p = at("Corner 1"); stroke(listOf(p, p + (p - m) * 0.2f)) } }; tapOn("Go on") }
    need("equal corners"); val c = Regex("(\\d+)° each").find(words())!!.groupValues[1].toInt(); val fit = 360 / c; look("neat"); repeat(fit) { waits("That wide"); tapOn("Lay one"); look("laid") }; need("How wide is the gap"); lacks("${360 - fit * c}°"); waits("That wide"); repeat(if (h.still) 30 else 3) { tapOn("Make the fan wider", ms = 40) }; tapOn("That wide", ms = 1200); assertEquals(1, h.estimates.size); need("the gap is ${360 - fit * c}°"); lacks("good eye"); look("gap"); waits("Go on"); tapOn(if (fit == 3) "Try a fourth" else "Try a third", ms = 900); need("° too wide"); look("too wide"); tapOn("Go on")
    lastQuestion(h) }
