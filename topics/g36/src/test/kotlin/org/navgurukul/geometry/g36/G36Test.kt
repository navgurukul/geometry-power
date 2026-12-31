package org.navgurukul.geometry.g36

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.bench.Heard
import org.navgurukul.geometry.bench.TopicBench
import org.navgurukul.geometry.bench.dragOn
import org.navgurukul.geometry.bench.offers
import org.navgurukul.geometry.bench.sees
import org.navgurukul.geometry.bench.tapOn
import org.navgurukul.geometry.bench.type
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Mode
import org.robolectric.annotation.Config
import kotlin.random.Random

class G36Test : TopicBench(G36) {
    private var film: String? = null; private var shot = 0; private var short = false
    private fun snap(ms: Long = 0) { if (ms > 0) tick(ms); film?.let { val n = "film-$it-${"%02d".format(shot++)}"; shoot(n); long(n) }; if (short) fits(film ?: "short") }
    private val tooLong = LinkedHashSet<String>()
    /** Words above the scene that take more lines than a caption may: two (three only while a hint is open), and two for what stands below. */
    private fun long(where: String) { for (n in rule.onAllNodes(SemanticsMatcher("words") { it.config.getOrNull(SemanticsProperties.Text) != null && it.config.getOrNull(SemanticsActions.GetTextLayoutResult) != null }, useUnmergedTree = true).fetchSemanticsNodes()) { if (n.boundsInRoot.top > 240) continue
        val out = ArrayList<TextLayoutResult>(); rule.runOnUiThread { n.config[SemanticsActions.GetTextLayoutResult].action?.invoke(out) }; val t = out.firstOrNull() ?: continue; if (t.lineCount > 2) tooLong += "LONG $where: ${t.lineCount} lines: ${t.layoutInput.text.text}" }
        // The caption as a whole: two sentences at most. What a word means may stand beside them.
        // Say draws its own words, so its lines are counted by height: three lines are over 130 pixels here.
        for (n in rule.onAllNodes(SemanticsMatcher("caption") { it.config.getOrNull(SemanticsProperties.LiveRegion) != null }, useUnmergedTree = true).fetchSemanticsNodes()) { for (c in n.children) if (c.boundsInRoot.height > 120) tooLong += "TALL $where: ${c.boundsInRoot.height}: ${texts(c)}"; val all = texts(n).filter { !it.startsWith("Lanky") && !it.startsWith("'Lanky") }; if (all.sumOf { t -> Regex("[.?!](?=[”'’]?(\\s|$))").findAll(t).count() } > 2) tooLong += "MANY $where: ${all.joinToString(" / ")}" } }
    private fun texts(n: SemanticsNode): List<String> = (n.config.getOrNull(SemanticsProperties.Text)?.map { it.text } ?: emptyList()) + n.children.flatMap(::texts)
    private fun short() { tooLong.forEach { println(it) }; assertTrue(tooLong.joinToString("\n"), tooLong.isEmpty()) }
    private fun filmed(name: String, go: () -> Unit) { film = name; shot = 0; try { go() } finally { film = null } }
    private fun tap(vararg names: String, ms: Long = 300) { for (n in names) tapOn(n, ms = ms) }
    private fun touch(tag: String, x: Float, y: Float, ms: Long = 200) { rule.onNodeWithTag(tag).performTouchInput { click(Offset(width * x, height * y)) }; tick(ms) }
    private fun dots(ps: List<P>) { for (p in ps) tap("dot ${p.x.toInt() + 1}, ${p.y.toInt() + 1}", ms = 80) }
    private fun said(like: Regex): MatchResult = like.find(onScreen()) ?: throw AssertionError("nothing like $like on: ${onScreen()}")
    private fun names(kind: String): List<String> = rule.onAllNodes(SemanticsMatcher("is a $kind") { n -> n.config.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull()?.startsWith(kind) == true }).fetchSemanticsNodes().map { it.config[SemanticsProperties.ContentDescription].first() }
    /** Three taps on the paper or the slate, in parts of its width and height. */
    private fun draw(a: Pair<Float, Float>, b: Pair<Float, Float>, c: Pair<Float, Float>, ms: Long = 1700) { for ((k, p) in listOf(a, b, c).withIndex()) touch("draw", p.first, p.second, if (k == 2) ms else 100) }
    /** In what order to tap the dots of [to], when each tap moves the nearest corner. */
    private fun moves(from: List<P>, to: List<P>): List<P> { fun all(xs: List<P>): List<List<P>> = if (xs.size < 2) listOf(xs) else xs.flatMap { x -> all(xs - x).map { listOf(x) + it } }
        return all(to).first { order -> var now = from; for (q in order) if (q !in now) { val near = now.minBy { it far q }; now = now.map { if (it == near) q else it } }; now.toSet() == to.toSet() && now.indexOf(to[0]).let { k -> val turned = List(4) { now[(k + it) % 4] }; turned == to || turned == listOf(to[0], to[3], to[2], to[1]) } }.filter { it !in from } }

    /** Gives some honest answer to whatever question ends a way in or a repair, and leaves. */
    private fun leave(h: Heard) { val n = h.answers.size; snap()
        when { offers("First: always") -> tap("First: always", "Turned: sometimes", "Those two stamps"); offers("always") -> tap("sometimes"); sees("These break it") -> { tapOn("A. "); snap(); tap("These break it") }; sees("This breaks it") -> { dots(listOf(P(0, 0), P(5, 0), P(2, 4))); snap(); tap("This breaks it") }
            sees("Turn these") -> { val c = names("Card "); tap(c[0], c[1]); snap(); tap("Turn these") }; offers("Not settled yet") -> tap("Not settled yet"); offers("They say the same") -> tap("They say the same"); else -> throw AssertionError("No question here: ${onScreen()}") }
        assertEquals("one answer at the end", n + 1, h.answers.size); assertFalse(h.done); snap(1200); tap("Finish"); assertTrue(h.done); assertNotNull(h.keep) }

    private fun land() { snap(); tap("Throw one for me", ms = 700); snap(); tick(900); snap() }
    private fun edges(until: () -> Boolean) { repeat(8) { if (until()) return; tap("Next edge", ms = 150) }; assertTrue(onScreen(), until()) }
    private fun loud() { snap(); edges { sees("enough to break") || offers("sometimes") }; snap(500); spots(5) { offers("sometimes") }; snap(); tap("always"); assertTrue(onScreen(), sees("Look at the dark part")); tap("sometimes"); snap(400); tap("Next claim") }
    private fun thin() { snap(); tap("Throw 1,000", ms = 900); snap(1600); tap("Yes, always"); snap(); edges { offers("The one") }; snap(); tap("The thousand", "The one"); snap(1000); tap("Go on") }
    private fun tape() { snap(); tapOn("Lay the 'if' on the sheet", ms = 600); snap(900); spots(6); snap(); assertTrue(onScreen(), offers("always")); tap("always"); snap(400); tap("Next") }
    /** Tries places inside the hill, by finger. */
    private fun spots(n: Int, done: () -> Boolean = { offers("always") || sees("Build one instead") }) { val at = tries(); for (p in at) { touch("sheet", p.first, p.second, 60); if (done()) return } ; assertTrue("never enough of $n: ${onScreen()}", false) }
    private fun tries() = (3..7).flatMap { y -> (2..8).map { x -> x / 10f to y / 10f } }
    private fun turn() { snap(); tap("Turn it round", ms = 700); snap(1000); edges { offers("sometimes") }; snap(); tap("always"); tap("sometimes"); snap(400); tap("Next") }
    private fun reason() { snap(); spots(6); snap(); tap("Build one instead"); snap(); tap("Left side square"); snap(); tap("Right side square"); snap(400); tap("sometimes"); tap("always"); snap(300); tap("Next") }

    private fun cards(vararg names: String, go: String) { snap(); for (n in names) tap("Card $n", ms = 80); snap(); tap("Turn them", ms = 700); snap(900); tap(go) }
    private fun meal(c: Claim, go: String) { val a = c.verdict(); val b = c.reverse.verdict(); snap(); tap("Near end: ${a.say}"); snap(); tap("Turn the table", ms = 500); snap(700); tap("Far end: ${b.say}"); repeat(4) { val words = said(Regex("In hand: A triangle: ([^|\\]]+)")).groupValues[1]; val s = SORTS.first { it.words == words }; val l = if (c.p!!.test(s) && c.q.test(s)) Lie.BOTH else if (c.p.test(s)) Lie.MINE else if (c.q.test(s)) Lie.YOURS else Lie.OFF; if (it == 0) { val wrong = Lie.entries.first { x -> x != l }; tap("Lay it ${wrong.say}"); assertTrue(onScreen(), sees("It belongs ${l.say}")); snap() } else { if (it == 2) snap(); tap("Lay it ${l.say}") } }; snap(900); tap(go) }
    private fun window(deep: Boolean) { snap(); if (!deep) repeat(5) { k -> tap("Set one for me", ms = if (k == 3) 500 else 2200); if (k == 3) { snap(); tick(1700) } }; snap(); type("32"); tap("Bet 32"); snap(); tap("Rim 45°", ms = 1500); snap(2800); assertTrue(onScreen(), sees("31, not 32")); tap("So how many is enough?"); tap("1,000 times"); snap(); tap("No number"); snap()
        if (deep) { tap("A pattern with a reason"); snap(); type("5"); tap("5 new ones"); snap(); type("6"); tap("6 new ones"); snap() }; tap("Now you") }

    override val walks: Map<String, (Heard) -> Unit> = mapOf(
        "rub-sheet" to { h -> when (h.depth) { 1 -> { land(); tap("Another"); snap(); draw(0.1f to 0.2f, 0.9f to 0.3f, 0.3f to 0.42f); snap(); tap("Pick up the wax"); loud(); thin() }; 2 -> { land(); tap("Pick up the wax"); loud(); tape() }; 3 -> { land(); tap("Pick up the wax"); tape(); turn() }; else -> { land(); tap("Pick up the wax"); turn(); reason() } }; leave(h) },
        "draw-breaker" to { h -> snap(); if (h.depth == 1) { draw(0.2f to 0.85f, 0.7f to 0.85f, 0.2f to 0.3f, 600); snap(1200); if (sees("Wipe the slate") && !offers("Next sign")) { tap("Wipe the slate"); draw(0.1f to 0.85f, 0.9f to 0.85f, 0.1f to 0.45f) }; snap(1000); tap("Next sign"); snap(); draw(0.15f to 0.8f, 0.5f to 0.2f, 0.85f to 0.8f); snap(); assertTrue(onScreen(), sees("Both lamps")); tap("Wipe the slate"); draw(0.1f to 0.7f, 0.9f to 0.7f, 0.5f to 0.5f); snap(1200); tap("Now without lamps") }
            else { draw(0.1f to 0.7f, 0.9f to 0.7f, 0.5f to 0.5f); snap(1200); tap("Next sign"); snap(); draw(0.46f to 0.9f, 0.54f to 0.9f, 0.5f to 0.1f); snap(1200); tap("Next sign"); snap(); draw(0.1f to 0.8f, 0.9f to 0.8f, 0.3f to 0.6f); snap(); assertTrue(onScreen(), offers("Wipe the slate")); tap("Wipe the slate"); draw(0.1f to 0.7f, 0.9f to 0.7f, 0.5f to 0.5f); snap(1200); tap("Now without lamps") }; leave(h) },
        "must-turn" to { h -> if (h.depth == 2) { snap(); tap("Card no ticket", "Card age 4", "Turn them", ms = 1500); snap(); assertTrue(onScreen(), sees("got away")); tap("Choose again"); cards("no ticket", "age 9", go = "Now triangles"); cards("a wide corner", "all sides different", go = "Now you") } else { cards("a wide corner", "all sides different", go = "Now a train"); cards("no ticket", "age 9", go = "Compare them"); snap(); tap("Card age 4"); snap(); tap("Card age 9"); snap(); tap("One more", "Card age 4", "Now you") }; leave(h) },
        "across-table" to { h -> if (h.depth == 2) { meal(Claim(Prop.SQUARE, Prop.NO_WIDE), "Another claim"); meal(Claim(Prop.TWO, Prop.TWO_CORNERS), "Must both ends agree?") } else { meal(Claim.K, "Another claim"); meal(Claim(Prop.SHARP, Prop.NO_WIDE), "Must both ends agree?") }; snap(); tap("Always"); snap(); tap("Sometimes"); snap(); tap("Now you"); leave(h) },
        "worked-five" to { h -> window(h.depth >= 3); leave(h) },
        "two-books" to { h -> snap(); tap("Hold one up"); snap(); tap("Hold up another", "Hold up another"); snap(); tap("Finish one yourself"); snap(); dots(listOf(P(5, 4))); snap(); tap("Now a whole one"); snap(); dots(listOf(P(0, 0), P(0, 5), P(4, 3))); snap(); tap("One more pair"); snap(); dots(listOf(P(5, 1), P(5, 4), P(1, 4))); snap(); dots(listOf(P(1, 3))); snap(); tap("They say the same"); snap(); tap("Now you"); leave(h) })

    @Test fun filmEveryWay() { for (a in G36.info.approaches) for (d in a.depth) filmed("${a.id}-$d") { val h = open(Mode.TEACH, a.id, depth = d, seed = 3 + d); walks.getValue(a.id)(h) }; short() }
    @Config(qualifiers = SHORT) @Test fun shortPhonePlaysEveryWay() { short = true; for (a in G36.info.approaches) for (d in a.depth) filmed("short-${a.id}-$d") { val h = open(Mode.TEACH, a.id, depth = d, seed = 3 + d); walks.getValue(a.id)(h) } }

    // ---- Repairs

    private val mends: Map<String, (Heard) -> Unit> = mapOf(
        Bug.FEW to { _ -> snap(); tap("Pin it"); snap(); repeat(4) { tap("Pin it") }; snap(); tap("Yes, always"); snap(); edges { sees("Now you") }; snap(); tap("Now you") },
        Bug.ONE_FIT to { _ -> snap(); tap("Look for a breaker"); snap(); repeat(6) { tap("Split further left", ms = 60) }; snap(); repeat(12) { tap("Split further right", ms = 60) }; snap(); tap("sometimes"); snap(); tap("always"); snap(400); tap("Now you") },
        Bug.NOT_ENOUGH to { _ -> snap(); repeat(3) { tap("Test a triangle") }; snap(); tap("Test a triangle", ms = 1200); snap(); tap("Add one that fits", "Add one that fits"); snap(); tap("Every … but one"); snap(); tap("Some", ms = 1000); snap(); tap("Now you") },
        Bug.IF_GONE to { _ -> snap(); tap("Let it in"); snap(); assertTrue(onScreen(), sees("not for it")); tap("Turn it away"); snap(); tap("Let it in", ms = 600); snap(); tap("No wide corner", "Turn it away"); snap(); tap("Let it in", "A wide corner"); snap(600); tap("Now you") },
        Bug.FIT to { _ -> snap(); tap("Yes, it breaks it"); snap(); tap("Change it"); snap(); repeat(5) { tap("Push it in", ms = 80) }; snap(); if (offers("Push it in")) tap("Push it in"); snap(); tap("Now you") },
        Bug.REVERSE to { _ -> snap(); tap("sometimes"); snap(); tap("always"); snap(); tap("Swap if and then", ms = 500); snap(900); tap("always"); snap(); tap("sometimes"); snap(); tap("Now you") },
        Bug.NAMED to { _ -> snap(); repeat(4) { k -> val face = names("Card ").single().removePrefix("Card ").substringBefore(". "); val seen = List(2) { tap("Card $face", ms = 700); if (k == 0) snap(); names("Card ").single().substringAfter("turned: ").substringBefore(". ") }; assertEquals("both backs are shown", 2, seen.toSet().size); val r = rule(seen + face); val must = face in r.must; assertEquals(must, seen.any { r.broken(face, it) })
            if (k < 2) { tap(if (must) "Leave it" else "Must be turned", ms = 700); assertTrue(onScreen(), sees(if (must) "breaks the rule" else "rule kept")); snap() }; tap(if (must) "Must be turned" else "Leave it"); if (k == 1) snap() }; snap(); tap("Now you") },
        Bug.TRUE_ENOUGH to { _ -> snap(); tap("Push right"); snap(); tap("Yes, a square"); snap(); tap("and four corners"); snap(500); tap("and one square corner"); snap(600); tap("Now you") })
    private fun rule(faces: List<String>): Rule { return org.navgurukul.geometry.core.learn.Life.entries.flatMap { l -> (1..30).map { Rules.story(Random(it), World(mapOf(l to 1.0))) } }.first { r -> faces.all { it in r.faces } } }
    @Test fun everyRepairIsPlayed() { assertEquals(Bug.ALL.toSet(), mends.keys); for (b in Bug.ALL) for (still in listOf(false, true)) { fun go() { val h = open(Mode.REPAIR, b, suspect = b, seed = 5, still = still); mends.getValue(b)(h); assertTrue(h.answers.isEmpty()); leave(h); assertTrue("$b must be able to show itself", h.answers.single().let { it.bugAnswers[b] != null && it.bugAnswers[b] != it.rightAnswer }) }; if (still) go() else filmed("mend-$b") { go() } }; short() }
    /** The doors by finger alone: past a door, or down the hatch before it. A wrong way is refused, and says why. */
    @Test fun trianglesAreDraggedThroughTheDoors() { val h = open(Mode.REPAIR, Bug.IF_GONE, suspect = Bug.IF_GONE, seed = 5); film = "finger-doors"; fun at(room: Int, x: Float, y: Float) = dragOn("doors", steps = 16) { Offset(width * (if (room == 0) 0.24f else 0.68f), height * 0.42f) to Offset(width * x, height * y) }
        at(0, 0.62f, 0.42f); assertTrue(onScreen(), sees("not for it")); tick(500); at(0, 0.3f, 0.5f); assertTrue("dropped nowhere: nothing happens", sees("First door")); tick(500); at(0, 0.24f, 0.88f); assertTrue(onScreen(), sees("Turned away")); tick(500); at(0, 0.24f, 0.88f); assertTrue(onScreen(), sees("two of its sides")); tick(500); at(0, 0.62f, 0.42f); assertTrue(onScreen(), sees("Second door")); tick(500); snap()
        at(1, 0.68f, 0.88f); assertTrue(onScreen(), sees("more than 90")); tick(500); at(1, 0.95f, 0.42f); assertTrue(onScreen(), sees("Through both doors")); tick(500); at(0, 0.24f, 0.88f); tick(500); at(0, 0.62f, 0.42f); tick(500); at(1, 0.95f, 0.42f); assertTrue(onScreen(), sees("it is wide")); tick(500); at(1, 0.68f, 0.88f); assertTrue(onScreen(), sees("Only one broke it")); snap(600); film = null; assertTrue(h.answers.isEmpty()) }
    @Config(qualifiers = SHORT) @Test fun shortPhoneMends() { short = true; for (b in Bug.ALL) filmed("short-mend-$b") { val h = open(Mode.REPAIR, b, suspect = b, seed = 5); mends.getValue(b)(h); leave(h) } }

    // ---- The game

    private val tales: Map<String, Tale> = (Prop.entries + Four.entries).let { ms -> (ms.map { Tale(null, it) } + ms.flatMap { p -> ms.filter { it != p && (it is Prop) == (p is Prop) }.map { Tale(p, it) } }).associateBy { it.say() } }
    private fun tellers() = names("Tale ").map { tales.getValue(it.substringAfter(": ").removeSuffix(" Silenced.").removeSuffix(" Honest.")) }
    private fun plan(t: List<Tale>): List<List<P>> { val among = if (t[0].q is Four) Nights.fours else Nights.threes; for (n in 1..3) { fun go(k: Int, got: List<List<P>>): List<List<P>>? = if (k == 0) got.takeIf { g -> t.count { x -> g.any { x.of(it) == Case.BREAKS } } == t.size - 1 } else among.firstNotNullOfOrNull { go(k - 1, got + listOf(it)) }
        go(n, emptyList())?.let { return it } }; throw AssertionError("cannot be won: $t") }
    private fun make(shapes: List<List<P>>) { for ((i, s) in shapes.withIndex()) { if (shapes.size > 1) tap("Drawing ${i + 1}", ms = 100); dots(s) } }
    @Test fun theGameIsWonAtEveryLevel() { for ((level, want) in listOf(1 to 0.1, 2 to 0.3, 3 to 0.5, 4 to 0.7, 5 to 0.8)) for (still in listOf(false, true)) { fun go() { val h = open(Mode.PLAY, level = want, seed = 20 + level, still = still); val t = tellers(); val p = plan(t); assertEquals(Nights.make(level, Random(1)).draws, p.size); val honest = t.indices.first { i -> p.none { t[i].of(it) == Case.BREAKS } }; snap()
            tapOn("Tale 1"); snap(); if (level == 4) { tapOn("Tale ${honest + 1}"); snap(); tap("This one will stand") } else tapOn("Tale 1"); make(p); snap(); tap(if (p.size == 1) "Show it" else "Show them", ms = 900); snap(1300L * p.size); assertTrue(onScreen(), sees("All silent but one")); assertEquals(1, h.answers.size); assertTrue(h.answers[0].correct); assertEquals("draw-breaker", h.answers[0].family); tapOn("Tale ${honest + 1}"); snap(); tap("That is enough"); assertTrue(h.done); assertNotNull(h.keep) }; if (still) go() else filmed("game-$level") { go() } }; short() }
    @Test fun theGameIsLostThenMended() = filmed("game-lost") { val h = open(Mode.PLAY, level = 0.5, seed = 23); val t = tellers(); val p = plan(t); val bad = listOf(p[0], p[0], p[0]); make(listOf(bad[0])); tap("Drawing 2", ms = 100); dots(p[0]); tap("Drawing 3", ms = 100); dots(p[0]); snap(); tap("Show them", ms = 5000); snap(); assertTrue(onScreen(), sees("still stand")); assertEquals(1, h.answers.size); assertFalse(h.answers[0].correct); val up = t.indices.first { i -> t[i].of(p[0]) != Case.BREAKS && p.any { t[i].of(it) == Case.BREAKS } }; tapOn("Tale ${up + 1}"); snap(); tap("Change one"); snap()
        for (i in 1..2) { tap("Drawing ${i + 1}", ms = 100); dots(p[0] + p[i]) }; snap(); tap("Show them", ms = 5000); snap(); assertTrue(onScreen(), sees("All silent but one")); assertEquals("only the first showing is reported", 1, h.answers.size); tap("A harder night"); snap(); assertTrue(names("Tale ").size >= 5); assertFalse(h.done) }
    /** Whoever loses twice may see it done, and may then leave or try a night no harder. */
    @Test fun nobodyIsKeptOnTheRoof() = filmed("game-shown") { val h = open(Mode.PLAY, level = 0.5, seed = 23); val p = plan(tellers()); for (i in 1..3) { tap("Drawing $i", ms = 100); dots(p[0]) }; tap("Show them", ms = 5000); assertFalse(offers("Show me a way")); tap("Change one", "Show them", ms = 5000); snap(); tap("Show me a way", ms = 5000); snap(); assertTrue(onScreen(), sees("All silent but one")); assertEquals("being shown is no answer", 1, h.answers.size); assertFalse(h.answers[0].correct); assertFalse(offers("A harder night")); val many = names("Tale ").size; tap("Another night"); assertEquals(many, names("Tale ").size); for (i in 1..3) { tap("Drawing $i", ms = 100); dots(p[0]) }; tap("Show them", ms = 5000); tap("Change one", "Show them", ms = 5000); tap("Show me a way", ms = 5000); tap("That is enough"); assertTrue(h.done) }
    /** Ella was unlucky, but where is the breaker? A drawing that breaks nothing is told so, and nobody has to find one. */
    @Test fun aBreakerCanBeAskedFor() = filmed("game-6c") { for (find in listOf(false, true)) { var seed = 1; lateinit var h: Heard; while (true) { h = open(Mode.PLAY, level = 0.95, seed = seed++); tap("If one corner is wide …", "… it is not lanky", "Tell it", ms = 3700); if (offers("She was unlucky")) break; assertTrue("never unlucky", seed < 40) }; tap("She was unlucky"); if (!find) snap(); assertTrue(h.answers.isEmpty()); dots(listOf(P(0, 0), P(3, 0), P(0, 4))); tap("Show it"); assertTrue(onScreen(), sees("does not have the 'if'") || sees("does not have the if")); if (!find) snap()
        dots(listOf(P(0, 0), P(3, 0), P(0, 4))); if (find) { dots(listOf(P(0, 0), P(1, 0), P(6, 1))); tap("Show it"); val a = h.answers.single(); assertTrue(a.correct); assertEquals(0, a.hints); assertTrue(sees("There it is")) } else { tap("I cannot find one"); val a = h.answers.single(); assertTrue("it is not always so: that much was right", a.correct); assertEquals(1, a.hints); assertTrue(onScreen(), sees("did not find")) }; snap(); tap("That is enough"); assertTrue(h.done) } }
    @Test fun aTaleOfOnesOwn() { filmed("game-6") { val h = open(Mode.PLAY, level = 0.95, seed = 4); snap(); tap("If one corner is wide …"); snap(); tap("… the other two are sharp"); snap(); tap("Tell it", ms = 900); snap(3000); tap("She was unlucky"); snap(); assertFalse(h.answers.single().correct); assertEquals("verdict", h.answers[0].family); tap("Tell another"); tap("Every triangle …", "… it is lanky".replace("lanky", "not lanky"), "Tell it", ms = 3600); snap(); if (offers("It is true")) { tap("It is true"); assertFalse(h.answers.last().correct) }; snap(); tap("That is enough"); assertTrue(h.done) }
        filmed("game-6b") { val h = open(Mode.PLAY, level = 0.95, seed = 4, still = true); tap("If one corner is wide …", "… the other two are sharp", "Tell it"); tap("It is true"); snap(); assertTrue(h.answers.single().correct); tap("That is enough"); assertTrue(h.done) }; short() }
    @Config(qualifiers = SHORT) @Test fun shortPhonePlaysTheGame() { short = true; for ((level, want) in listOf(3 to 0.5, 5 to 0.8, 6 to 0.95)) filmed("short-game-$level") { val h = open(Mode.PLAY, level = want, seed = 20 + level); snap(); if (level < 6) { val p = plan(tellers()); tapOn("Tale 2"); snap(); make(p); snap(); tap("Show them", ms = 5000); snap(); assertFalse(h.answers.isEmpty()) } } }

    // ---- Asking

    private fun answer(q: Q, right: Boolean) { when (val t = q.task) {
        is Task.Judge -> tap(if (right) q.answer else Verdict.entries.first { it.say != q.answer }.say)
        is Task.Tap -> { val bad = q.answer.split(", "); for (l in LETTERS.take(t.tris.size)) if ((l in bad) == right) { tapOn("$l. ", ms = 80); if (!right) break }; snap(); tap("These break it") }
        is Task.Draw -> { val on = ON_DOTS.entries.filter { (s, _) -> (t.claim.of(s) == Case.BREAKS) == right }.minBy { it.key.words }.value.maxBy { org.navgurukul.geometry.core.geo.area(it) }; dots(on); snap(); tap("This breaks it") }
        is Task.Both -> { val (a, b) = q.answer.split(", "); val w = if (right) b else Verdict.entries.first { it.say != b }.say; tap("First: $a", "Turned: $w"); snap(); tap("Those two stamps") }
        is Task.Turn -> { for (f in if (right) t.rule.must else listOf(t.rule.yes, t.rule.good)) tap("Card $f", ms = 80); snap(); tap("Turn these") }
        is Task.Now -> tap(mapOf(BROKEN to "It is broken", CERTAIN to "It is certain", OPEN to "Not settled yet").entries.first { (it.key == q.answer) == right }.value)
        is Task.Split -> if (t.word.same == right) tap("They say the same") else { dots(moves(t.start, if (right) splitter(t.word)!! else listOf(P(1, 1), P(4, 1), P(4, 4), P(1, 4)))); snap(); tap("This splits them") } } }
    @Test fun everyFamilyIsAskedRightAndWrong() { val r = Random(6); for (f in Make.FAMILIES) for (k in 0 until 4) { val q = Make.of(f, r, World()); val right = k % 2 == 0; filmed("ask-$f-$k") { val h = open(Mode.ASK, problem = q, seed = k + 1, still = k == 3); assertFalse("nothing is told before the answer: ${words()}", sees("breaks it.") || sees("because")); snap(); if (k > 1) { tap("A hint"); snap(); tap("Another hint"); assertFalse(offers("Another hint")) }
            answer(q, right); val a = h.answers.single(); assertEquals("$f ${q.answer} / ${a.given}", right, a.correct); if (right) assertEquals(q.answer, a.given); assertEquals(if (k > 1) 2 else 0, a.hints); assertEquals(f, a.family); assertNotNull(a.stage); assertFalse(h.done); snap(1100); tap("Finish"); assertTrue(h.done); assertEquals(1, h.answers.size) } }; short() }
    @Config(qualifiers = SHORT) @Test fun shortPhoneAsks() { short = true; val r = Random(16); for (f in Make.FAMILIES) for (k in 0 until 3) { val q = Make.of(f, r, World()); filmed("short-ask-$f-$k") { val h = open(Mode.ASK, problem = q, seed = k + 1); tap("A hint"); snap(); answer(q, k > 0); snap(1100); tap("Finish"); assertTrue(h.done) } } }
    @Test fun wrongIdeasAreNamedByWhatTheyGive() { val r = Random(8); val q = Make.showing(Bug.NAMED, r, World()); val h = open(Mode.ASK, problem = q); answer(q, false); assertEquals(q.bugAnswers[Bug.NAMED], h.answers.single().given)
        val k = Make.draw(Claim.K); val g = open(Mode.ASK, problem = k); dots(listOf(P(0, 0), P(5, 0), P(1, 1))); tap("This breaks it"); assertEquals("a wide one with no two sides the same forgets the 'if'", k.bugAnswers[Bug.IF_GONE], g.answers.single().given); val e = open(Mode.ASK, problem = k); dots(listOf(P(0, 0), P(4, 0), P(0, 4))); tap("This breaks it"); assertEquals(k.bugAnswers[Bug.FIT], e.answers.single().given) }

    // ---- The proof

    private fun proof(kind: String, depth: Int): Pair<Heard, Int> { for (seed in 1..40) { val h = open(Mode.PROVE, seed = seed, depth = depth, ms = 300); if (sees(kind)) return h to seed }; throw AssertionError("no proof with $kind") }
    @Test fun sixNotes() { filmed("prove-notes") { val h = proof("worth", 2).first; snap(); tap("It is certain"); snap(); tapOn("₹50"); tapOn("₹10"); tapOn("₹20"); snap(); tap("These two"); snap(); tap("Not settled yet"); snap(); assertTrue(h.answers.single().correct); assertEquals("what-now", h.answers[0].family); tap("Finish"); assertTrue(h.done) }
        filmed("prove-notes-wrong") { val h = proof("worth", 2).first; tap("Not settled yet", "None do", "It is certain"); snap(); assertFalse(h.answers.single().correct); assertEquals(h.answers[0].bugAnswers[Bug.FEW], h.answers[0].given); tap("Finish") }; val h = proof("worth", 2).first; tap("It is certain"); tapOn("₹10"); tapOn("₹50"); tap("These two", "Not settled yet"); assertFalse(h.answers.single().correct); snap(); short() }
    @Test fun oneCut() { filmed("prove-cut") { val h = proof("One straight cut", 3).first; snap(); tap("Cut", ms = 900); snap(); assertTrue(onScreen(), sees("Two pieces")); tap("Another shape"); dots(listOf(P(3, 4), P(3, 3), P(3, 2), P(3, 1))); snap(); tap("Cut", ms = 900); snap(); assertTrue(onScreen(), sees("3 pieces")); run { tap("Mend the claim"); snap(); tap("If it has no dent"); snap(); tap("always"); snap(); assertTrue(h.answers.single().correct); assertEquals("both-ways", h.answers[0].family); tap("Finish"); assertTrue(h.done) } }
        filmed("prove-cut-wrong") { val h = proof("One straight cut", 4).first; tap("Nothing breaks it"); tap("If it has four corners", "sometimes"); snap(); assertFalse(h.answers.single().correct); tap("Finish"); assertTrue(h.done) }; short() }
    @Test fun inWordsAlone() { filmed("prove-words") { val h = proof("Asha", 2).first; snap(); val c = SHOWN.first { sees(it.claim.say()) }.claim; tap(c.reverse.say()); snap(); tap("It breaks this one"); snap(); assertTrue(h.answers.single().correct); tap("Finish"); assertTrue(h.done) }
        filmed("prove-words-wrong") { val h = proof("Asha", 3).first; tap("It breaks neither"); snap(); assertFalse(h.answers.single().correct); assertEquals(h.answers[0].bugAnswers[Bug.REVERSE], h.answers[0].given); tap("Finish") }; short() }

    // ---- Fingers

    @Test fun waxFollowsAFinger() { val h = open(Mode.TEACH, "rub-sheet", depth = 2, seed = 4); tap("Throw one for me", ms = 2000); tap("Pick up the wax"); snap(); film = "finger-rub"; dragOn("sheet", steps = 24) { Offset(width * 0.25f, height * 0.62f) to Offset(width * 0.75f, height * 0.7f) }; snap(); dragOn("sheet", steps = 24) { Offset(width * 0.7f, height * 0.5f) to Offset(width * 0.3f, height * 0.55f) }; snap(); film = null; assertTrue(sees("The wax is on")); assertFalse(h.done) }
    @Test fun aPlateTakesADraggedTriangle() { val c = Claim(Prop.SQUARE, Prop.NO_WIDE); open(Mode.TEACH, "across-table", depth = 2, seed = 4); tap("Near end: always", "Far end: sometimes"); val s = SORTS.first { it.words == said(Regex("In hand: A triangle: ([^|\\]]+)")).groupValues[1] }; val near = c.p!!.test(s); val far = c.q.test(s)
        dragOn("plates") { Offset(width * 0.885f, height * 0.86f) to Offset(width * 0.4f, height * 0.5f) }; val both = near && far; assertEquals("the middle is on both plates: ${onScreen()}", !both, sees("It belongs")); assertTrue(both || sees("It belongs ${(if (near) Lie.MINE else if (far) Lie.YOURS else Lie.OFF).say}")) }
    @Test fun aCornerIsPulledFlat() { open(Mode.REPAIR, Bug.FIT, suspect = Bug.FIT, look = org.navgurukul.geometry.core.learn.Look()); tap("No, it fits", "Change it"); assertFalse(offers("Now you")); dragOn("tip", steps = 30) { Offset(width * 0.5f, height * 0.2f) to Offset(width * 0.5f, height * 0.84f) }; assertTrue(onScreen(), sees("is a breaker") && offers("Now you")) }
    private fun rods() = Regex("stands at (\\d+)°, the right one at (\\d+)°").find(names("Two sides, hinged").single())!!.groupValues.drop(1).map { it.toInt() }
    @Test fun sidesArePulledUpByAFinger() { open(Mode.TEACH, "rub-sheet", depth = 4, seed = 7); tap("Throw one for me", ms = 2000); tap("Pick up the wax", "Turn it round", ms = 1500); edges { offers("sometimes") }; tap("sometimes", "Next"); spots(6); tap("Build one instead"); film = "finger-rods"; snap(); val (l, r) = rods(); dragOn("rods", steps = 20) { Offset(width * 0.3f, height * 0.6f) to Offset(width * 0.14f, height * 0.3f) }; val (l2, r2) = rods(); assertTrue("left $l to $l2", l2 > l + 10); assertEquals("only the side that was held", r, r2); snap(); dragOn("rods", steps = 20) { Offset(width * 0.7f, height * 0.6f) to Offset(width * 0.9f, height * 0.3f) }; val (l3, r3) = rods(); assertTrue("right $r to $r3", r3 > r + 10); assertEquals(l2, l3); snap(); film = null }
    /** On a slate: after three that break nothing, one may be asked for, and has to be drawn over. */
    @Test fun aBreakerIsFaintlyShownAfterThreeMisses() { film = "slate-shown"; val h = open(Mode.TEACH, "draw-breaker", depth = 2, seed = 5); repeat(3) { assertFalse(offers("Show me one")); draw(0.1f to 0.9f, 0.9f to 0.9f, 0.5f to 0.1f, 2200); assertTrue(onScreen(), offers("Wipe the slate")); if (it < 2) tap("Wipe the slate") }; tap("Show me one"); snap(); assertTrue(onScreen(), sees("Trace the faint one")); assertFalse("seeing it is not doing it", offers("Next sign")); film = null; assertFalse(h.done) }
    /** Two books that differ: whoever cannot part them is shown a shape that does, and it is not called their own. */
    @Test fun aSplitCanBeAskedFor() { film = "books-shown"; val h = open(Mode.TEACH, "two-books", depth = 3, seed = 6); tap("Hold one up", "Hold up another", "Hold up another", "Finish one yourself"); dots(listOf(P(5, 4))); tap("Now a whole one"); assertFalse(offers("Show me one")); repeat(3) { dots(listOf(P(5, 5), P(6, 5))) }; tap("Show me one"); snap(); assertTrue(onScreen(), sees("Here is one")); tap("One more pair"); rule.onNode(androidx.compose.ui.test.hasText("They say the same")).assertIsNotEnabled(); // no giving up before trying
         film = null; assertFalse(h.done) }
    @Test fun noIdleHandGivesAnAnswer() { for (l in listOf(0.1, 0.5, 0.95)) { val h = open(Mode.PLAY, level = l); tick(16000); assertTrue(h.answers.isEmpty()); assertFalse(h.done) } }
}
