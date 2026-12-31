package org.navgurukul.geometry.g27

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.bench.Heard
import org.navgurukul.geometry.bench.TopicBench
import org.navgurukul.geometry.bench.dragOn
import org.navgurukul.geometry.bench.offers
import org.navgurukul.geometry.bench.roundOn
import org.navgurukul.geometry.bench.sees
import org.navgurukul.geometry.bench.tapOn
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Mode
import org.robolectric.annotation.Config
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

class G27Test : TopicBench(G27) {
    private fun nodes(says: String) = rule.onAllNodes(hasContentDescription(says, substring = true)).fetchSemanticsNodes()
    /** The middle of the first thing described so, in pixels of the screen. */
    private fun at(says: String): Offset = nodes(says).let { assertTrue("no '$says'. On screen: ${onScreen()}", it.isNotEmpty()); (it.firstOrNull { n -> n.config[SemanticsProperties.ContentDescription].any { t -> t == says } } ?: it[0]).boundsInRoot.center }
    private fun room(tag: String) = rule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().first().boundsInRoot
    private fun need(text: String) = assertTrue("'$text' is missing. On screen: ${onScreen()}", said(text))
    private fun lacks(text: String) = assertFalse("'$text' should not be there. On screen: ${onScreen()}", said(text))
    /** A number and its unit are held together by a space that does not break. */
    private fun said(text: String) = sees(text) || sees(text.replace(Regex("([\\d½]) (m|cm|km|mm)(?![\\p{L}\\d])"), "$1\u00A0$2"))
    private fun stroke(ps: List<Offset>, steps: Int = 8, hold: Boolean = false) { val root = rule.onRoot(); root.performTouchInput { down(ps[0]) }; tick(16); for ((x, y) in ps.zipWithNext()) for (i in 1..steps) { root.performTouchInput { moveTo(x + (y - x) * (i / steps.toFloat())) }; tick(16) }; if (!hold) { root.performTouchInput { up() }; tick(300) } }
    private fun touch(p: Offset, ms: Long = 400) { rule.onRoot().performTouchInput { down(p) }; tick(30); rule.onRoot().performTouchInput { up() }; tick(ms) }
    private fun number(n: String, ms: Long = 2200) { for (c in n) tapOn("$c", ms = 60); tapOn("Done", ms = ms) }
    private fun waitFor(name: String, most: Int = 40) { var k = 0; while (!offers(name) && k++ < most) tick(200); assertTrue("'$name' never came. On screen: ${onScreen()}", offers(name)) }
    private fun next(name: String = "Go on", ms: Long = 500) { waitFor(name); tapOn(name, ms = ms) }
    private fun many(name: String, n: Int, ms: Long = 60) = repeat(n) { tapOn(name, ms = ms) }
    private fun until(done: String, most: Int = 40, step: () -> Unit) { var k = 0; while (!offers(done) && k++ < most) step(); assertTrue("'$done' never came. On screen: ${onScreen()}", offers(done)) }
    /** The way that is being photographed on its way through, or null. Pictures take minutes, so they are only taken while build/want-pictures is there. */
    private var pics: String? = null; private var nth = 0; private val wanted = java.io.File("build/want-pictures").exists(); private var strict = false
    /** How many sentences stand above the scene. A cheer of a word or two is not counted. */
    private fun sentences(s: String) = s.split(Regex("(?<=[.?!])\\s+")).count { it.trim().split(' ', '\u00A0').size > 2 }
    private fun snap(name: String) { assertTrue("too much to read at once: ${asked()}", sentences(asked()) <= 2); if (strict) fits("${pics ?: ""} $name"); if (wanted) pics?.let { shoot("walk-$it-${"%02d".format(nth++)}-$name") } }

    /** Answers whatever question is on the screen, and leaves it. */
    private fun answerAny() { tick(400); snap("ask"); val wide = Regex("(\\d+)[ \u00A0]cm")
        when { offers("rub out") -> number("7"); nodes("Thread, ").isNotEmpty() -> tapOn("Thread, ", ms = 2200); offers("Equally far") -> tapOn("Equally far", ms = 2200); offers("One plate") -> tapOn("One plate", ms = 2200); offers("None") -> tapOn("Just one", ms = 2200); offers("Place 1") -> { assertFalse(offers("It was here")); tapOn("Place 1"); snap("pinned"); tapOn("It was here", ms = 2200) }
            else -> tapOn(wide.find(words())!!.value, ms = 2200) }
        snap("answered"); if (offers("Show why")) { tapOn("Show why", ms = 2400); snap("why") }; next() }

    // ------------------------------------------------ each way in, to its end

    private fun knot(h: Heard) { if (h.depth <= 2) { snap("bet"); assertFalse(offers("Now show me")); tapOn("Soil, place 5"); snap("flag"); tapOn("Now show me"); assertEquals(1, h.estimates.size); snap("push"); assertFalse(offers("Take its line on")); many("Push", 3); need("equal"); snap("pushed"); many("Push", 5); need("Straight"); snap("straight"); next("Take its line on"); snap("on"); until("Another thread") { tapOn("Draw on", ms = 60) }; snap("line"); tapOn("Another thread"); snap("short"); tapOn("Push the knot", ms = 1200); need("left your line"); snap("off"); many("Turn the line right", 7); snap("turned"); tapOn("Push the knot", ms = 1200); need("square-on"); snap("knot"); next("Draw it on", 1200) }
        else { snap("chips"); assertFalse(offers("Draw them on")); many("Turn the line left", 6); snap("one"); tapOn("Other line"); many("Turn the line right", 7); need("Both lines"); snap("both"); next("Draw them on", 1200) }
        snap("cross"); tapOn("The knot of a thread"); need("leaves the rim"); snap("notthere"); tapOn("Where the lines cross"); snap("string"); many("Pull it on", 3); snap("half"); while (offers("Pull it on")) tapOn("Pull it on", ms = 60); tick(1200)
        if (h.depth <= 2) { need("26 cm wide"); snap("mended"); tapOn("Try my flag"); need("flag"); snap("myflag"); next() } else { snap("whole"); assertFalse(offers("Go on")); many("Push it in", 4, 100); need("40 cm"); snap("grows"); while (offers("Push it in") && !sees("In a row")) tapOn("Push it in", ms = 60); need("no plate"); snap("row"); next() }
        if (h.depth >= 2) { snap("stick"); many("Wheel it", 4); snap("wheel"); until("Go on") { tapOn("Wheel it", ms = 60) }; snap("ring"); next(); snap("pull"); assertFalse(offers("There")); tapOn(if (h.still) "Smaller ring" else "Bigger ring"); tapOn("There"); assertEquals(h.still, h.answers.last().correct); until("Go on") { tapOn("Wheel it", ms = 60) }; need("5 cm"); snap("long"); next(); need("chord"); snap("name"); next() }
        answerAny() }
    private fun flat(h: Heard) { if (h.depth <= 1) { snap("bet"); tapOn("Neither"); val a = h.answers.single(); assertEquals(Bug.FLAT, a.bugAnswers.entries.first { it.value == a.given }.key); assertFalse(offers("Go on")); snap("try"); tapOn("Lay A on"); snap("a"); tapOn("Lay B on"); snap("b"); next(); snap("glass"); lacks("6 mm"); for (n in listOf("A", "B", "the big one")) tapOn("Stick on $n"); need("Which one"); snap("sticks"); tapOn("Piece A"); if (!offers("Go on")) { need("5 mm"); snap("notthis"); tapOn("Piece B") }; need("same plate"); snap("same"); next() }
        else { snap("roll"); assertFalse(offers("Go on")); many("Slide the stick left", 3); snap("left"); many("Slide the stick right", 5); need("6 mm"); next(); snap("wider"); assertFalse(offers("There")); many(if (h.still) "Higher" else "Lower", 3); tapOn("There", ms = 1600); assertEquals(!h.still, h.answers.last().correct); need("5 mm"); snap("less"); next(); snap("heap"); for (i in 0..3) tapOn("Piece ${'A' + i}"); snap("sticks"); assertFalse(offers("These two")); var done = false; for (i in 0..3) for (j in 0 until i) if (!done) { tapOn("Piece ${'A' + j}", ms = 60); tapOn("Piece ${'A' + i}", ms = 60); tapOn("These two"); done = offers("Go on"); if (!done) { need("rises the same"); tapOn("Piece ${'A' + j}", ms = 60); tapOn("Piece ${'A' + i}", ms = 60) } }; snap("pair"); next() }
        answerAny() }
    private fun hole(h: Heard) { if (h.depth <= 1) { snap("free"); assertFalse(offers("Go on")); tapOn("Nail 5"); tapOn("Nail 9", ms = 700); snap("weaving"); tick(1400); need("nobody drew it"); snap("hole"); next(ms = 1800); snap("lamp"); tapOn(if (h.still) "One nail more" else "One nail less", ms = 1900); if (!h.still) { val a = h.answers.last(); assertEquals(Bug.FAR, a.bugAnswers.entries.first { it.value == a.given }.key) }; snap("first"); until("Go on") { tapOn(if (said("cut the lamp")) "One nail less" else "One nail more", ms = 1900) }; snap("fits"); next(); snap("wide"); until("Go on") { tapOn(if (said("cut the lamp") || said("Which thread")) "One nail less" else "One nail more", ms = 1900) }; snap("widefits"); next() }
        else { snap("bead"); assertFalse(offers("Here")); many("Bead on", 7); tapOn("Here"); assertEquals(1, h.estimates.size); need("middle"); snap("middles"); next(ms = 1900); snap("ring"); assertFalse(offers("There")); many(if (h.still) "Bigger ring" else "Smaller ring", 3); tapOn("There", ms = 1900); assertEquals(!h.still, h.answers.last().correct); need("7 cm"); snap("seven"); next(ms = 1900); snap("lamp"); until("Go on") { tapOn("One nail more", ms = 1900) }; snap("fits"); next() }
        many("One nail more", 3, 1900); until("Go on") { tapOn("One nail more", ms = 300) }; tick(1600); need("gone"); snap("gone"); next(); answerAny() }
    private fun thali(h: Heard) { if (h.depth >= 3) { snap("bad"); assertFalse(offers("Try a smaller one")); if (!h.still) { var k = 0; val f = listOf("Turn the tip left", "Turn the tip right"); while (!offers("Try a smaller one") && k++ < 30) tapOn(if (k <= 15) f[0] else f[1], ms = 60); if (offers("Try a smaller one")) { snap("lucky"); tapOn("Try a smaller one", ms = 1200); need("misses"); snap("caught"); next("Mend the card") } }; mendCard(); snap("true"); tapOn("Try a smaller one", ms = 1200); need("every thali"); snap("works"); next() }
        else if (h.depth == 2) { snap("grains"); assertFalse(offers("Drop a grain")); repeat(4) { if (offers("Push out")) tapOn("Push out"); if (it == 0) snap("sits"); tapOn("Drop a grain"); if (it < 3) many("Round the rim, left", 4) }; snap("four"); tapOn("The middle of the phone's edge"); need("equally far"); snap("notthere"); tapOn("The middle, where they lead"); need("2.5 cm"); snap("past"); next(ms = 1200); snap("why"); next() }
        else { snap("have"); if (h.still) { tapOn("I have one here"); snap("real"); many("Grain dropped", 4); snap("real4"); next(ms = 1200) } else { tapOn("Use a drawn one"); snap("drawn"); assertFalse(offers("Draw its line")); tapOn("Push out"); need("Both corners"); snap("sits"); tapOn("Draw its line"); tapOn("Push out"); need("Too near"); many("Round the rim, left", 5); snap("again"); tapOn("Draw its line"); snap("cross"); tapOn("The middle of the phone's edge"); snap("notthere"); tapOn("The middle, where they lead", ms = 1200) }; need("middle"); snap("why"); next() }
        answerAny() }
    /** Brings the arrow's foot to the middle and stands it up, going by what is said of it. */
    private fun mendCard() { fun off(rx: String) = Regex(rx).find(nodes("A round thali").first().config[SemanticsProperties.ContentDescription].joinToString())?.groupValues?.get(1)?.toDouble() ?: 0.0
        for ((rx, one, two) in listOf(Triple("arrow ([\\d.]+) cm", "Foot left", "Foot right"), Triple("leaning ([\\d.]+)", "Turn the tip left", "Turn the tip right"))) { var k = 0; var way = one; while (off(rx) > 0 && k++ < 40) { val was = off(rx); tapOn(way, ms = 60); if (off(rx) > was) way = if (way == one) two else one } }; assertTrue(onScreen(), cardIsTrue()) }
    private fun cardIsTrue() = sees("A round thali and a phone, its arrow halfway and square-on")
    private fun dots(h: Heard) { if (h.depth <= 1) { snap("one"); touch(paper().at(P(0.5, 0.5))); assertTrue("a tap on the paper puts a ring's centre there. On screen: ${onScreen()}", sees(", 1 rings")); snap("first"); many("Print one", 2, 700); need("no end"); snap("many"); tapOn("Another", ms = 700); next() }
        if (h.depth <= 2) { snap("two"); assertFalse(offers("Go on")); val c = room("paper"); assertFalse(offers("Print this ring")); tapOn("Centre up"); tapOn("Print this ring"); need("misses"); snap("misses"); for (s in listOf(-0.5, 0.0, 0.5)) { twoDots(s); tapOn("Print this ring", ms = 700) }; assertTrue(c.width > 0); need("row"); snap("row"); next() }
        if (h.depth >= 2) { snap("three"); assertFalse(offers("Go on") || offers("Print this ring")); tapOn("Centre down"); tapOn("Print this ring"); need("misses"); if (offers("Show the lines")) tapOn("Show the lines"); snap("lines"); threeDots(); need("all three"); lacks("misses"); snap("aimed"); tapOn("Print this ring", ms = 700); need("second"); snap("found"); assertFalse(offers("Go on") || offers("Print this ring")); val told = h.answers.size; tapOn(if (h.still) "There is no other" else "There is another"); assertEquals(told + 1, h.answers.size); assertEquals(h.still, h.answers.last().correct); if (!h.still) { need("Then show it"); snap("claims"); tapOn("Centre up"); tapOn("Print this ring"); need("misses"); threeDots(); tapOn("Print this ring", ms = 700); assertEquals("one question, one answer", told + 1, h.answers.size) }; need("same"); snap("same"); next(); snap("push"); assertFalse(offers("Go on")); val ends = spots(); many("Push it in", 2); assertEquals("only the middle drop moves", listOf(ends[0], ends[2]), listOf(spots()[0], spots()[2])); snap("grows"); until("Go on") { tapOn("Push it in", ms = 60) }; need("side by side"); snap("none"); next() }
        if (h.depth >= 3) { snap("four"); assertFalse(offers("Print the ring")); tapOn("Drop up"); tapOn("Print the ring"); need("must lie on it"); snap("notyet"); tapOn("Print the ring"); need("show their centre"); snap("lines"); fourDots(); snap("moved"); tapOn("Print the ring", ms = 700); assertEquals(1, h.estimates.size); need("Any place"); snap("ring"); next() }
        answerAny(); assertEquals("a keepsake says only what was done", h.depth >= 3, "fourth" in h.keep!!.words) }
    private fun spokes(h: Heard) { snap("pick"); tapOn("Line OC"); need("nowhere"); snap("oc"); tapOn("Line OA"); need("One"); tapOn("Line OB"); snap("parts"); tapOn("Side OA"); tapOn("Side OM"); need("need not be equal"); snap("shaken"); if (h.depth >= 4) { tapOn("Side AM"); tapOn("Side MB"); need("find out"); snap("notyet") }; tapOn("Side OA"); need("as long as"); tapOn("Side OB"); snap("spokes"); if (h.depth <= 3) { tapOn("Side MB"); tapOn("Side AM"); snap("halves") }; tapOn("Side OM"); snap("fold"); assertFalse(offers("Go on")); tapOn("Fold it"); snap("folding"); while (offers("Fold it")) tapOn("Fold it"); snap("folded"); next()
        if (h.depth <= 3) { snap("corner"); number("45", 500); need("180"); snap("not90"); number("90", 500); need("OM ⟂ AB"); snap("square"); next() } else { snap("any"); assertFalse(offers("Go on")); tapOn("Swing the line"); snap("swung"); many("Nearer O", 4); need("through O"); snap("through"); val told = h.answers.size; until("Go on") { tapOn("Swing the line", ms = 60) }; snap("always"); next(); assertEquals("nothing was asked there", told, h.answers.size) }
        answerAny() }
    override val walks: Map<String, (Heard) -> Unit> = mapOf("knot-trail" to ::knot, "flat-liar" to ::flat, "empty-ring" to ::hole, "phone-in-thali" to ::thali, "any-dots" to ::dots, "two-spokes" to ::spokes)

    // Aiming on the paper, by the drops that are seen there.
    private var turned = 0.0
    private fun paper(): V { val m = room("paper"); val d = 2f; val u = min(m.width / 2 - 14 * d, m.height / 2.3f); return V(m.center, u) }
    private fun drag(from: P, to: P) = paper().let { stroke(listOf(it.at(from), it.at(to))) }
    private fun spots() = Regex("at ([−\\d., ;]+)").find(nodes("Paint on paper").first().config[SemanticsProperties.ContentDescription].joinToString())!!.groupValues[1].split(";").map { s -> s.trim().split(",").map { it.trim().replace('−', '-').toDouble() / 100 }.let { P(it[0], it[1]) } }
    private fun twoDots(s: Double) { val (a, b) = spots(); touch(paper().at((a + b) / 2.0 + (b - a).unit.left * s)) }
    private fun threeDots() { val (a, b, c) = spots(); touch(paper().at(org.navgurukul.geometry.core.geo.around(a, b, c)!!.c)) }
    private fun fourDots() { val ps = spots(); val o = org.navgurukul.geometry.core.geo.around(ps[0], ps[1], ps[2])!!; drag(ps[3], o.c + (ps[3] - o.c).unit * o.r) }

    private fun tour(way: String, depth: Int, knows: Set<String> = emptySet(), seed: Int = 5) { pics = "$way-$depth"; nth = 0; val h = open(Mode.TEACH, way, depth = depth, knows = knows, seed = seed); walks.getValue(way)(h); assertTrue("not done. On screen: ${onScreen()}", h.done); assertTrue(h.keep != null); println("KEEP $way $depth: ${h.keep}") }
    @Test fun t_tourKnot1() = tour("knot-trail", 1)
    @Test fun t_tourKnot2() = tour("knot-trail", 2)
    @Test fun t_tourKnot3() = tour("knot-trail", 3, setOf("g22"))
    @Test fun t_tourFlat() { tour("flat-liar", 1); tour("flat-liar", 2) }
    @Test fun t_tourHole() { tour("empty-ring", 1); tour("empty-ring", 2) }
    @Test fun t_tourThali() { tour("phone-in-thali", 1); tour("phone-in-thali", 2); tour("phone-in-thali", 3) }
    @Test fun t_tourDots() { tour("any-dots", 1); tour("any-dots", 2); tour("any-dots", 3) }
    @Test fun t_tourSpokes() { tour("two-spokes", 3); tour("two-spokes", 4, setOf("g22")) }

    // ------------------------------------------------ questions, answered by what is on the screen

    /** What is asked, in plain words. */
    private fun asked() = words().substringBefore(" | ").replace('\u00A0', ' ')
    /** The right answer, worked out here from the words alone. Null when only the figure tells it. */
    private fun honest(): String? { val w = asked(); val n = Regex("(\\d+) cm").findAll(w).map { it.groupValues[1].toDouble() }.toList(); fun hyp(a: Double, b: Double) = kotlin.math.hypot(a, b)
            fun leg(r: Double, a: Double) = kotlin.math.sqrt(r * r - a * a)
        return when { "How long must AO be" in w || "from the centre O and is square-on" in w -> nice(n[0] / 2); "How long must AP be" in w -> Make.OPEN; "nearest the centre" in w -> (if (n.isNotEmpty()) n.max() else nodes("Thread, ").maxOf { it.config[SemanticsProperties.ContentDescription].joinToString().filter(Char::isDigit).toDouble() }).let { nice(it) }
            "On which plate" in w -> "wider"; "How long is the other" in w -> nice(n[1]); "How far from the centre is the other" in w -> nice(n[1]); "thread lies across" in w && "How wide" in w -> nice(2 * hyp(n[0] / 2, n[1])); "How long is a thread" in w -> nice(2 * leg(n[0] / 2, n[1])); "How far from the centre" in w -> nice(leg(n[1] / 2, n[0] / 2))
            "How wide was the whole" in w -> nice(n[1] * n[1] / 4 / n[0] + n[0]); "How tall is the smaller part" in w -> nice(n[1] / 2 - leg(n[1] / 2, n[0] / 2)); "straight row. How many" in w || "a fourth beside" in w -> Make.NONE; "not in a row" in w || "rectangle" in w -> Make.ONE; "One lamp" in w || "Two lamps" in w || "this dot" in w || "both dots" in w -> Make.ENDLESS; else -> null } }
    private fun tell(given: String) { val n = given.toDoubleOrNull(); when { given == Make.OPEN -> tapOn("Can't tell", ms = 2200); offers("rub out") -> number(given); offers("Thread, $given cm") -> tapOn("Thread, $given cm", ms = 2200); n != null -> tapOn("$given\u00A0cm", ms = 2200)
        else -> tapOn(mapOf("small" to "The small plate", "wider" to "The wide plate", "equal" to "Equally far", Make.ONE_PLATE to "One plate", Make.A_WIDER to "A's was wider", Make.B_WIDER to "B's was wider", Make.NONE to "None", Make.ONE to "Just one", Make.ENDLESS to "No end of them").getValue(given), ms = 2200) } }
    /** From an answer to the end of the question. */
    private fun leave(ok: Boolean) { if (ok) { need("Yes."); assertFalse(offers("Show why")) } else { lacks("Yes."); lacks("Wrong"); snap("off"); waitFor("Show why"); tapOn("Show why", ms = 2400) }; snap("why"); next() }
    private fun askOne(q: Q, given: String, seed: Int, still: Boolean, hint: Boolean = false) { val where = "${q.family} '${q.say}' answered $given"; val h = open(Mode.ASK, problem = q, seed = seed, still = still); snap("asked"); assertFalse(where, offers("Go on") || offers("Show why"))
        honest()?.let { assertEquals("from the words of $where", q.answer, it) }; if (hint && offers("Hint")) { tapOn("Hint"); snap("hint"); tapOn("Hint") }; val hints = if (hint && offers("Hint")) 2 else 0
        assertTrue("$where: nobody can ask for help", !hint || hints == 2); val before = if (hint || rule.onAllNodes(hasTestTag("figure")).fetchSemanticsNodes().isEmpty()) null else room("figure")
        tell(given); val a = h.answers.single(); assertEquals(where, given, a.given); assertEquals(where, given == q.answer, a.correct); assertEquals(where, hints, a.hints); assertEquals(where, q.family, a.family); if (before != null) assertEquals("$where: the figure jumped", before, room("figure")); leave(a.correct); assertTrue(where, h.done && h.keep!!.words.isNotBlank()); assertEquals(1, h.answers.size) }
    private fun askAll(family: String) { val r = Random(family.hashCode()); var bugs = 0
        for (i in 0 until 9) { val q = Make.one(r, family, World(), i / 8.0); if (i == 8) strict = true; pics = if (i < 4) "ask-$family-$i" else null; nth = 0; askOne(q, q.answer, i, i % 3 == 2, hint = i % 2 == 0)
            for ((b, g) in q.bugAnswers) if (g != q.answer) { bugs++; pics = if (i < 4) "ask-$family-$i-$b" else null; nth = 0; askOne(q, g, i, i % 3 == 1); assertEquals(b, q.bug(g)) }
            // An answer that no rule gives.
            pics = if (i < 2) "ask-$family-$i-else" else null; nth = 0; if (q.truth != null) askOne(q, nice(q.truth!! + 1.7), i, false) else if (q.task is Task.Many) askOne(q, listOf(Make.NONE, Make.ONE, Make.ENDLESS).first { it != q.answer && it !in q.bugAnswers.values }, i, false) }
        strict = false; assertTrue("$family never showed a wrong rule", bugs > 0 || family == Make.SAME || family == Make.HALVES) }
    @Test fun n_askHalves() = askAll(Make.HALVES)
    @Test fun n_askNearer() = askAll(Make.NEARER)
    @Test fun n_askSame() = askAll(Make.SAME)
    @Test fun n_askPlate() = askAll(Make.PLATE)
    @Test fun n_askMany() = askAll(Make.MANY)
    @Test fun n_askFull() = askAll(Make.FULL)
    @Test fun n_askGap() = askAll(Make.GAP)
    /** The place is pinned: each named place is tried. Exactly one is the centre, and exactly one is the middle of the longest thread. */
    @Test fun n_askPin() { val r = Random(3); for (i in 0..2) { val q = Make.one(r, Make.PIN, World(), 0.1 + 0.4 * i); val said = ArrayList<String>()
        for (n in 1..7) { pics = if (n < 3) "ask-pin-$i-$n" else null; nth = 0; val h = open(Mode.ASK, problem = q, seed = 4 + i, still = n % 2 == 0); assertFalse(offers("It was here")); tapOn("Place $n"); tapOn("It was here", ms = 2200); val a = h.answers.single(); said += a.given!!; if (!a.correct) assertEquals(a.given == q.bugAnswers.getValue(Bug.ACROSS), said("longest thread")); leave(a.correct); assertTrue(h.done) }
        assertEquals("$said", 1, said.count { it == q.answer }); assertTrue("$said", said.count { it == q.bugAnswers.getValue(Bug.ACROSS) } in 1..2) } }

    // ------------------------------------------------ the repairs

    private val works = mapOf(Bug.ANY to ("Swing the rod left" to "Only one way"), Bug.SQUARE to ("Slide on" to "Only halfway"), Bug.FAR to ("Push out" to "Longer is nearer"), Bug.FLAT to ("Uncover" to "same rim all along"), Bug.ACROSS to ("Centre down" to "26 cm wide"), Bug.WHOLE to ("Pull back" to "only half"), Bug.PARALLEL to ("Wheel it on" to "equally far out"), Bug.THREE to ("Push in" to "no ring at all"))
    @Test fun o_everyRepairIsPlayed() { for (bug in Bug.ALL) for (still in listOf(false, true)) { pics = if (still) null else "repair-$bug"; nth = 0; val h = open(Mode.REPAIR, bug, suspect = bug, still = still); val (way, end) = works.getValue(bug); snap("start"); assertFalse(offers("Go on")); tapOn(way, ms = 100); snap("one"); until("Go on") { tapOn(way, ms = 100) }; need(end); snap("end"); next()
        val truth = honest() ?: if (offers("None")) Make.NONE else null; tell(truth ?: Make.ONE_PLATE); val a = h.answers.single(); assertTrue("$bug can't show itself", a.bugAnswers.containsKey(bug)); if (truth != null) assertTrue("$bug: ${a.given} is not ${a.rightAnswer}", a.correct); leave(a.correct); assertTrue(bug, h.done && h.keep!!.words.isNotBlank()) } }
    /** The same by finger, on the plate itself. */
    @Test fun o_everyRepairByFinger() { fun pull(x: Float, y: Float) = dragOn("shop") { Offset(center.x - x / 2, center.y - y / 2) to Offset(center.x + x / 2, center.y + y / 2) }
        // Which way the middle of the thread lies: the first thing the workshop throws for.
        val m = Random(1).let { r -> org.navgurukul.geometry.core.learn.Life.entries.random(r); 360 * r.nextDouble() } * Math.PI / 180
        val moves = mapOf<String, () -> Unit>(Bug.ANY to { roundOn("shop", by = 44.0, from = 20.0) }, Bug.SQUARE to { pull(320f, 0f) }, Bug.FAR to { pull(300f * kotlin.math.cos(m).toFloat(), -300f * kotlin.math.sin(m).toFloat()) }, Bug.FLAT to { dragOn("shop") { Offset(center.x + 20, center.y) to Offset(center.x + 330, center.y) } }, Bug.ACROSS to { pull(0f, 100f) }, Bug.WHOLE to { pull(-90f, 0f) }, Bug.PARALLEL to { roundOn("shop", by = -80.0, from = 60.0) }, Bug.THREE to { pull(0f, 220f) })
        for (bug in Bug.ALL) { open(Mode.REPAIR, bug, suspect = bug); var k = 0; while (!offers("Go on") && k++ < 5) { moves.getValue(bug)(); if (bug in setOf(Bug.ACROSS, Bug.WHOLE)) finish(bug) }; assertTrue("$bug by finger. On screen: ${onScreen()}", offers("Go on")) } }
    /** Where the truth is one place, the finger comes near and a button does the rest. */
    private fun finish(bug: String) { val (on, back) = if (bug == Bug.ACROSS) "Centre down" to "Centre up" else "Pull back" to "Push out"; var k = 0; while (!offers("Go on") && k++ < 14) tapOn(if (k < 8 && offers(on)) on else back, ms = 60) }

    // ------------------------------------------------ the game, played beside a twin that knows the rules

    private class Twin(val r: Random, var level: Int) { var g = Fields.make(level, r); var dig = Dig(g, r); fun next() { level++; g = Fields.make(level, r); dig = Dig(g, r) } }
    private fun game(level: Double, seed: Int, still: Boolean = false): Pair<Heard, Twin> { val r = Random(seed); org.navgurukul.geometry.core.learn.Life.entries.random(r); val h = open(Mode.PLAY, level = level, seed = seed, still = still); return h to Twin(r, if (level < 0.35) 1 else if (level < 0.7) 2 else 3) }
    private fun land(): V { val m = room("field"); val d = 2f; val u = (min(m.width, m.height) - 8 * d) / 20f; return V(Offset(m.center.x - 10 * u, m.center.y + 10 * u), u) }
    private fun tieUp(tw: Twin, i: Int, j: Int) { tapOn("Stone ${tw.dig.stones[i].name}"); tapOn("Stone ${tw.dig.stones[j].name}"); assertTrue(tw.dig.tie(i, j)); val b = tw.dig.beams.lastIndex; halve(tw, b) }
    private fun halve(tw: Twin, b: Int) { val on = tw.dig.beams[b].t < 0.5; var k = 0; while (said("It reads both") && k++ < 60) tapOn(if (on) "Slide the set square on" else "Slide the set square back", ms = 40); if (k !in 1..59) shoot("trouble"); assertTrue("never halfway, after $k steps. On screen: ${onScreen()}", k in 1..59); tw.dig.set(b, 0.5) }
    /** The two threads whose lines leave the smallest patch, among the stones in [of]. */
    private fun threads(tw: Twin, of: List<Int>): Pair<Pair<Int, Int>, Pair<Int, Int>> { val ps = of.flatMap { i -> of.filter { it < i }.map { it to i } }.filter { (i, j) -> tw.dig.stones[i].at far tw.dig.stones[j].at > 1 }; fun b(p: Pair<Int, Int>) = Beam.halfway(tw.dig.stones[p.first].at, tw.dig.stones[p.second].at)
        return ps.flatMap { p -> ps.filter { it != p }.map { p to it } }.minBy { (p, q) -> Patch.of(b(p), b(q))?.reach ?: 99.0 } }
    private fun findFire(tw: Twin, of: List<Int>, ring: Boolean = false) { val (p, q) = threads(tw, of); tieUp(tw, p.first, p.second); snap("beam"); tieUp(tw, q.first, q.second); snap("cross"); need("Put the pit there"); assertFalse(offers("Dig the pit")); tapOn("Beams crossing 1"); if (ring) { need("Try its ring first"); tapOn("Try its ring"); need("Its ring takes four stones"); snap("ring") } else need("covers the whole patch"); snap("pit"); tapOn("Dig the pit", ms = 1800); assertEquals(Found.FIRE, tw.dig.pit(tw.dig.patches().first().at)); need("The fire!"); need("${nice(2 * tw.g.house.r)} m"); snap("fire") }
    /** The two trenches that leave the smallest patch, for the metres there are: stones may slip, so the cheapest way that would just do is not good enough. */
    private fun sharpest(tw: Twin, a: P): Pair<P, P> { val o = tw.g.house; val first = (a - o.c).dir; fun free(q: P) = tw.g.trees.none { org.navgurukul.geometry.core.geo.gapToPiece(it, a, q) < Dirt.CLEAR + 0.3 }
        val ends = (30..330 step 10).map { o.at(first + it) }.filter { free(it) && (it far a) > 2.5 }; return ends.flatMap { p -> ends.map { p to it } }.filter { (p, q) -> (p far q) > 2.5 && (a far p) + (a far q) < tw.dig.left - 1.0 }.minBy { (p, q) -> Fields.best(listOf(a, p, q))?.reach ?: 9.0 } }
    /** Two trenches that are enough, pulled by finger. */
    private fun digByFinger(tw: Twin) { val a = tw.dig.stones[0].at; val (p, q) = sharpest(tw, a); for (e in listOf(p, q)) { val far = a + (e - a).unit * ((e far a) + 0.35); val v = land(); stroke(listOf(v.at(a), v.at(far))); snap("plan"); need("A trench of"); tapOn("Dig "); need("The wall!"); assertTrue(tw.dig.dig(tw.dig.plan(a, land().back(v.at(far)))) != null); snap("wall") } }
    /** The same with nothing but buttons: a direction, small turns, a length. */
    private fun digByTaps(tw: Twin) { val a = tw.dig.stones[0].at; val winds = listOf("east", "north-east", "north", "north-west", "west", "south-west", "south", "south-east"); class Way(val wind: Int, val turns: Int, val more: Int)
        fun to(w: Way, left: Double) = a + P.polar(min(9.0, left) + w.more, 45.0 * w.wind + 8.0 * w.turns)
            val all = (0..7).filter { i -> val e = a + P.polar(min(9.0, tw.dig.left), 45.0 * i); e.x in 0.5..19.5 && e.y in 0.5..19.5 }.flatMap { i -> (-3..3).flatMap { t -> (-4..3).map { Way(i, t, it) } } }
        fun hits(ws: List<Way>): Double { val c = Dig(tw.g, Random(1)); for (w in ws) c.dig(c.plan(a, to(w, c.left))) ?: return 9.0; return Fields.best(c.stones.map { it.at })?.reach ?: 9.0 }
        val good = all.filter { hits(listOf(it)) < 9.1 && Dig(tw.g, Random(1)).let { c -> c.dig(c.plan(a, to(it, c.left))) != null } }; val pair = good.asSequence().flatMap { x -> good.asSequence().filter { y -> y.wind != x.wind }.map { x to it } }.firstOrNull { (x, y) -> min(9.0, tw.dig.left).let { true } && hits(listOf(x, y)) < 0.40 } ?: error("taps can't solve this field")
        for (w in listOf(pair.first, pair.second)) { tapOn("Stone A"); tapOn("Trench ${winds[w.wind]}"); many(if (w.turns > 0) "Turn the trench left" else "Turn the trench right", kotlin.math.abs(w.turns)); many(if (w.more > 0) "Longer" else "Shorter", kotlin.math.abs(w.more)); val end = to(w, tw.dig.left); tapOn("Dig "); need("The wall!"); assertTrue(tw.dig.dig(tw.dig.plan(a, end)) != null) } }

    @Test fun p_gameFirstField() { for (seed in 1..3) for (still in listOf(false, true)) { pics = if (seed == 1 && !still) "game-1" else null; nth = 0; val (h, tw) = game(0.1, seed, still); snap("open"); findFire(tw, listOf(0, 1, 2)); val a = h.answers.single(); assertTrue(a.correct); assertEquals("fire", a.given); tapOn("Enough for now"); assertTrue(h.done); assertTrue(h.keep!!.example!!.contains("m wide, found from its stones")) } }
    @Test fun p_gameWithTrenches() { for (seed in 1..3) { pics = if (seed == 1) "game-2" else null; nth = 0; val (h, tw) = game(0.5, seed); assertEquals(2, tw.level); snap("open"); need("Pull a trench"); digByFinger(tw); findFire(tw, listOf(0, 1, 2)); assertTrue(h.answers.single().correct); tapOn("Enough for now"); assertTrue(h.keep!!.example!!.contains("m of trench")) } }
    @Test fun p_gameByTapsAlone() { for (seed in 4..6) { val (h, tw) = game(0.5, seed, still = true); digByTaps(tw); findFire(tw, listOf(0, 1, 2)); assertTrue(h.answers.single().correct) } }
    /** From the third field to the two houses, and then a house for Ella. */
    @Test fun p_gameToTheEnd() { pics = "game-3"; nth = 0; val (h, tw) = game(0.9, 5); assertEquals(3, tw.level); digByFinger(tw); findFire(tw, listOf(0, 1, 2)); next("Next field"); tw.next(); snap("trees"); digByFinger(tw); findFire(tw, listOf(0, 1, 2)); next("Next field"); tw.next(); need("Two houses"); snap("two"); findFire(tw, tw.dig.stones.indices.filter { tw.dig.stones[it].mine }, ring = true)
        assertEquals(3, h.answers.size); next("Bury one for Ella"); snap("bury"); tapOn("Smaller"); tapOn("Bigger"); tapOn("Bigger"); tapOn("Move the house"); dragOn("field") { center to center + Offset(60f, 40f) }; snap("mine"); tapOn("Bury it"); need("Ella digs"); tick(2000); snap("digs"); waitFor("Bury another"); need("Ella found"); snap("found"); tapOn("Bury another"); tapOn("Bury it"); waitFor("Another field"); tapOn("Another field"); need("Two houses"); assertFalse(h.done) }
    /** A set square that is not halfway sends the pit astray. The game says what that means, and lets one dig on. */
    @Test fun p_gameLostAndMended() { val seed = (1..400).first { s -> val r = Random(s); org.navgurukul.geometry.core.learn.Life.entries.random(r); val t = Twin(r, 1); t.dig.tie(0, 1); t.dig.tie(0, 2); val p = t.dig.patches().firstOrNull(); p != null && p.fits(p.at) && t.dig.pit(p.at) == Found.OFF_MIDDLE }
        pics = "game-lost"; nth = 0; val (h, tw) = game(0.1, seed); for (j in 1..2) { tapOn("Stone A"); tapOn("Stone ${"ABC"[j]}"); assertTrue(tw.dig.tie(0, j)) }; tapOn("Beams crossing 1"); tapOn("Dig the pit"); need("Only earth"); need("does not stand halfway"); snap("earth"); val a = h.answers.single(); assertFalse(a.correct); assertEquals(a.given, a.bugAnswers[Bug.SQUARE])
        tapOn("Dig on"); need("It reads both"); val v = land(); val b = tw.dig.beams[0]; val c = tw.dig.beams[1]; stroke(listOf(v.at(b.at), v.at(P((b.a.x + b.b.x) / 2, (b.a.y + b.b.y) / 2)))); snap("dragged"); touch(land().at(c.at)); var k = 0; while (said("It reads both") && k++ < 60) tapOn(if (c.t < 0.5) "Slide the set square on" else "Slide the set square back", ms = 40)
        need("cross"); snap("mended"); assertEquals("one field, one answer", 1, h.answers.size) }
    @Test fun p_gameOutOfTrench() { pics = "game-stuck"; nth = 0; var met = false; for (seed in 1..6) if (!met) { val (h, _) = game(0.5, seed); var k = 0; val winds = listOf("east", "north", "west", "south"); while (!offers("This field again") && k < 14) { tapOn("Stone A"); val w = (0..3).map { winds[(it + k / 3) % 4] }.firstOrNull { offers("Trench $it") }; if (w == null) break; tapOn("Trench $w"); if (!offers("Shorter")) break; many("Shorter", 4); if (rule.onAllNodes(hasContentDescription("Shorter")).fetchSemanticsNodes().isEmpty() && !sees("Dig ")) break; if (words().contains("That needs") || words().contains("leaves the field")) tapOn("No") else tapOn("Dig "); k++ }
            if (offers("This field again")) { met = true; need("Try the field again"); snap("stuck"); tapOn("This field again"); need("Pull a trench"); assertTrue(h.answers.isEmpty()) } }; assertTrue("never ran out", met) }

    // ------------------------------------------------ proof

    private fun numbers() = Regex("(\\d+(?:\\.\\d+)?) (?:cm|m)\\b").findAll(asked()).map { it.groupValues[1].toDouble() }.toList()
    @Test fun q_provesOnThePond() { for (seed in 1..3) { pics = if (seed == 1) "prove-2" else null; nth = 0; val h = open(Mode.PROVE, depth = 2, seed = seed); snap("pond"); number(nice(numbers()[0])); snap("nearer"); tapOn("Still equal"); snap("lamps"); tapOn("No, none can"); assertEquals(3, h.answers.size); assertTrue("${h.answers}", h.answers.all { it.correct }); tick(2600); snap("end"); next(); assertTrue(h.done && h.keep != null) }
        val h = open(Mode.PROVE, depth = 2, seed = 9); number("99"); tapOn("RS is longer"); tapOn("Yes, one can"); assertTrue(h.answers.none { it.correct }); assertEquals("yes", h.answers.last().bugAnswers[Bug.THREE]); lacks("Wrong"); next(); assertTrue(h.done) }
    @Test fun q_provesOnTheWater() { val seen = HashSet<String>(); for (seed in 1..8) { pics = if (seed == 1) "prove-3" else null; nth = 0; val h = open(Mode.PROVE, depth = 3, seed = seed, knows = setOf("g22")); snap("ripples"); val half = numbers()[0] / 2; number(nice(half)); snap("line"); val (pq, a, b) = numbers(); assertEquals(2 * half, pq, 1e-9); number(nice(kotlin.math.sqrt(a * a - half * half) + kotlin.math.sqrt(b * b - half * half))); snap("box"); val (g, c, w) = numbers(); val whole = c * c / 4 / g + g; val fits = whole <= w; seen += "$fits"; tapOn(if (fits) "Yes, it fits" else "No, too wide"); assertEquals(3, h.answers.size); assertTrue("seed $seed: ${h.answers}", h.answers.all { it.correct }); next(); assertTrue(h.done && h.keep!!.symbols!!.isNotEmpty()) }
        assertEquals("the box must not always give one answer", 2, seen.size); val h = open(Mode.PROVE, depth = 3, seed = 2); number("1"); need("Three lamps"); tapOn("No, none can"); next(); assertTrue(h.done); assertEquals(listOf(false, true), h.answers.map { it.correct }) }

    // ------------------------------------------------ fingers on the scenes themselves

    /** The first way with no button that has a finger way instead. */
    @Test fun r_knotByFinger() { val look = org.navgurukul.geometry.core.learn.Look(); val seed = 7; val r = Random(seed); org.navgurukul.geometry.core.learn.Life.entries.random(r); val f = look.posing(listOf(P(-1.0, 0.0), P(1.0, 0.0), P(0.0, 0.7)), r); val m = (f(P(0, 1)) - f(P.O)).dir; val side = if (r.nextBoolean()) 1 else -1; val ox = r.nextDouble(0.35, 1.0) * if (r.nextBoolean()) 1 else -1; val oy = r.nextDouble(0.4, 1.0) * if (r.nextBoolean()) 1 else -1
        fun v(): V { val b = room("dig"); return Lie(androidx.compose.ui.geometry.Size(b.width, b.height), 2f, ox, oy).v.let { V(it.o + b.topLeft, it.u) } }
            fun at(p: P) = v().at(p)
            val out = P.polar(1.0, m)
        pics = "finger-knot"; nth = 0; val h = open(Mode.TEACH, "knot-trail", depth = 2, look = look, seed = seed); touch(at(out * 2.0)); snap("flag"); next("Now show me"); stroke(listOf(at(out * 5.0), at(out * 9.0)), hold = true); snap("pulled"); rule.onRoot().performTouchInput { up() }; tick(300); assertFalse("one stroke did two steps", offers("Another thread")); stroke(listOf(at(out * 9.0), at(out * 13.0))); need("Straight"); next("Take its line on"); stroke(listOf(at(out * 5.0), at(out * -9.0))); need("One line can't say"); next("Another thread")
        val a = m + 45.0 * side; val x = P.polar(13 * kotlin.math.cos(Math.toRadians(25.0)), a); fun s(t: Double) = x - P.polar(1.0, a + t) * 6.0
            stroke(listOf(at(s(35.0)), at(s(20.0)), at(s(8.0)), at(s(0.0)))); snap("swung"); next("Push the knot", 1200); need("That's its way"); next("Draw it on", 1200); touch(at(P(0.3, 0.2))); need("Pull the string round")
        fun rim(t: Double) = P.polar(13.0, m + 70 + t)
            stroke((0..23).map { at(rim(it * 10.0)) }, steps = 2); tick(1200); need("26 cm wide"); next(); roundOn("dig", by = 330.0, from = 0.0, r = 200f) { v().o - room("dig").topLeft }; need("A ring!"); next(); stroke(listOf(at(P(0.0, 12.0)), at(P(0.0, 6.0)))); snap("ring"); tapOn("There"); assertTrue(h.answers.last().correct) }
    @Test fun r_threadsByFinger() { val h = open(Mode.TEACH, "empty-ring", depth = 1); stroke(listOf(at("Nail 3"), at("Nail 9"))); tick(1600); need("round hole"); assertFalse(h.done); tapOn("Nail 2"); tapOn("Nail 6"); tick(1600); need("round hole") }
    @Test fun r_phoneByFinger() { val s = 3; open(Mode.TEACH, "phone-in-thali", depth = 1, seed = s); tapOn("Use a drawn one"); val c = room("thali").center; val h = at("A round thali and a phone"); assertEquals(c, h); var k = 0; while (!said("Both corners") && k++ < 12) { val g = 200 + 12.0 * k; stroke(listOf(c + Offset(0f, 0f).toward(g, 150f), c + Offset(0f, 0f).toward(g, 330f))) }; need("Both corners") }
    @Test fun r_spokesByFinger() { open(Mode.TEACH, "two-spokes", depth = 3); val o = room("plan").center; stroke(listOf(o, at("Pull a spoke to A"))); need("One"); stroke(listOf(o, at("Pull a spoke to B"))); need("Two triangles") }

    // ------------------------------------------------ what was found wrong once

    /** A ring that is moved outwards says "farther", even by one step; and "the same" can be said too. */
    @Test fun u_whichWayTheRingWasMoved() { for ((taps, given) in listOf(listOf("Bigger ring") to "farther", listOf("Smaller ring") to "nearer", listOf("Bigger ring", "Smaller ring") to "the same")) { val h = open(Mode.TEACH, "empty-ring", depth = 2); many("Bead on", 1); tapOn("Here"); need("It touches with its middle"); lacks("Yes"); next(ms = 1900); assertFalse(offers("There")); taps.forEach { tapOn(it) }; tapOn("There", ms = 1900); val a = h.answers.last(); assertEquals(given, a.given); assertEquals(given == "nearer", a.correct); assertEquals(a.correct, said("Nearer the centre, yes")); if (!a.correct) need("not 12.1") } }
    @Test fun u_theSameCanBeSaidOfAWiderPlate() { for ((taps, given) in listOf(listOf("Lower", "Higher") to "the same", listOf("Higher") to "more", listOf("Lower") to "less")) { val h = open(Mode.TEACH, "flat-liar", depth = 2); many("Slide the stick left", 3); many("Slide the stick right", 5); next(); assertFalse(offers("There")); taps.forEach { tapOn(it) }; tapOn("There", ms = 1600); assertEquals(given, h.answers.last().given); assertEquals(given == "less", h.answers.last().correct); need("5 mm") } }
    /** Whoever turns from the real thali to the drawn one has not found the centre of a real one. */
    @Test fun u_aDrawnThaliIsNotCalledReal() { val h = open(Mode.TEACH, "phone-in-thali", depth = 1); tapOn("I have one here"); tapOn("Grain dropped"); tapOn("Use a drawn one"); tapOn("Push out"); tapOn("Draw its line"); many("Round the rim, left", 5); tapOn("Push out"); tapOn("Draw its line"); tapOn("The middle, where they lead", ms = 1200); next(); answerAny(); assertTrue(h.done); assertTrue("${h.keep}", "drawn thali" in h.keep!!.example!!) }
    /** A question in words only: lamps to set out and rings to pull, or a blank round thing to rule lines on. Nothing of it is an answer. */
    @Test fun u_somethingToHandleWhenThereAreOnlyWords() { val r = Random(5); val row = generateSequence { Make.one(r, Make.MANY, World(), 0.9) }.first { it.task.let { t -> t is Task.Many && t.told && t.dots.size == 3 } }; pics = "sketch-lamps"; nth = 0
        for (short in listOf(false, true)) { font = if (short) 1.3f else 1f; val h = open(Mode.ASK, problem = row, seed = 3); val b = room("sketch"); val c = b.center; snap("open"); assertFalse(offers("Undo")); dragOn("sketch") { Offset(center.x, height - 70f) to Offset(center.x, center.y) }; assertTrue(offers("Undo")); touch(c + Offset(-150f, 40f)); touch(c + Offset(140f, -60f)); snap("set"); stroke(listOf(c + Offset(0f, 150f), c)); snap("ring"); fits("lamps", "Undo"); many("Undo", 4); assertFalse("all is undone", offers("Undo")); assertTrue(h.answers.isEmpty()); tapOn("Hint"); snap("hint"); tell(row.answer); assertTrue(h.answers.single().correct) }; font = 1f
        for ((n, f) in listOf(Make.NEARER, Make.FULL, Make.GAP).withIndex()) { pics = "sketch-$f"; nth = 0; val q = generateSequence { Make.one(r, f, World(), 0.9) }.first { it.task.let { t -> t is Task.Nearer && !t.drawn || t is Task.Full && !t.drawn || t is Task.Gap && !t.drawn } }; val h = open(Mode.ASK, problem = q, seed = n); snap("open"); val b = room("sketch"); val c = b.center; stroke(listOf(c, c + Offset(200f, -60f))); stroke(listOf(c + Offset(-150f, -160f), c + Offset(170f, -140f))); snap("drawn"); assertTrue(offers("Undo")); many("Undo", 2); assertFalse(offers("Undo")); assertTrue(h.answers.isEmpty()) } }

    // ------------------------------------------------ a short phone, and large letters

    private fun everything() { strict = true; pics = null; for (a in G27.info.approaches) for (d in setOf(a.depth.first, a.depth.last)) { val h = open(Mode.TEACH, a.id, depth = d, seed = 2); try { walks.getValue(a.id)(h) } catch (e: AssertionError) { throw AssertionError("${a.id} at depth $d: ${e.message}", e) }; assertTrue(h.done) }
        for (bug in Bug.ALL) { open(Mode.REPAIR, bug, suspect = bug); snap(bug); until("Go on") { tapOn(works.getValue(bug).first, ms = 100) }; snap("$bug end") }
        val (_, tw) = game(0.5, 1); digByFinger(tw); findFire(tw, listOf(0, 1, 2)); strict = false }
    @Config(qualifiers = SHORT) @Test fun s_shortPhoneToTheEnd() = everything()
    @Test fun s_largeLettersToTheEnd() { font = 1.3f; everything() }
}
