package org.navgurukul.geometry.g31

import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.bench.Heard
import org.navgurukul.geometry.bench.TopicBench
import org.navgurukul.geometry.bench.dragOn
import org.navgurukul.geometry.bench.offers
import org.navgurukul.geometry.bench.sees
import org.navgurukul.geometry.bench.tapOn
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Mode
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.robolectric.annotation.Config
import kotlin.math.abs
import kotlin.math.round
import kotlin.random.Random

class G31Test : TopicBench(G31) {
    private var film: String? = null; private var shot = 0
    private fun snap(ms: Long = 0) { if (ms > 0) tick(ms); film?.let { val n = "film-$it-${"%02d".format(shot++)}"; shoot(n); long(n) } }
    private val tooLong = LinkedHashSet<String>()
    /** Words above the scene that take more lines than a caption may: two, or three for a question, and one for what stands below. */
    private fun long(where: String) { for (n in rule.onAllNodes(SemanticsMatcher("words") { it.config.getOrNull(SemanticsProperties.Text) != null && it.config.getOrNull(SemanticsActions.GetTextLayoutResult) != null }, useUnmergedTree = true).fetchSemanticsNodes()) { if (n.boundsInRoot.top > 260) continue
        val out = ArrayList<TextLayoutResult>(); rule.runOnUiThread { n.config[SemanticsActions.GetTextLayoutResult].action?.invoke(out) }; val t = out.firstOrNull() ?: continue; val big = t.layoutInput.style.fontSize.value > 17.5f
        if (t.lineCount > (if (!big) 1 else if (sees("nother hint") || sees("A hint") || where.startsWith("film-prove")) 3 else 2)) tooLong += "LONG $where: ${t.lineCount} lines: ${t.layoutInput.text.text}" } }
    private fun short() { tooLong.forEach { println(it) }; assertTrue(tooLong.joinToString("\n"), tooLong.isEmpty()) }
    private fun filmed(name: String, go: () -> Unit) { film = name; shot = 0; try { go() } finally { film = null } }
    private fun tap(vararg names: String, ms: Long = 300) { for (n in names) tapOn(n, ms = ms) }
    private fun until(what: String, most: Int = 14, go: () -> Unit) { repeat(most) { if (sees(what)) return; go() }; assertTrue("never saw '$what'. On screen: ${onScreen()}", sees(what)) }
    private fun touch(tag: String, x: Float, y: Float) { rule.onNodeWithTag(tag).performTouchInput { click(Offset(width * x, height * y)) }; tick(300) }
    private fun spots(kind: String): Map<String, Offset> = rule.onAllNodes(SemanticsMatcher("is a $kind") { n -> n.config.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull()?.startsWith(kind) == true }).fetchSemanticsNodes().associate { it.config[SemanticsProperties.ContentDescription].first().removePrefix(kind) to it.boundsInRoot.center }
    private fun said(like: Regex): MatchResult = like.find(onScreen()) ?: throw AssertionError("nothing like $like on: ${onScreen()}")

    /** Gives some honest answer to whatever question ends a way in, and leaves. */
    private fun leave(h: Heard) { snap(); val n = h.answers.size
        when { offers("Both at once") -> tap("Both at once"); offers("Both the same") -> tap("Both the same"); offers("There is none") -> { tap("Off to one side"); snap(); tap("That is all") }; offers("The same") -> tap("The same"); offers("Dot P") -> { tap("Dot P", "Dot S"); snap(); tap("That is all") }
            offers("Post further out") -> { tap("Post nearer the corner", "Post nearer the corner"); snap(); tap("This far") }; offers("Tape longer") -> { repeat(5) { tap("Tape longer", ms = 60) }; snap(); tap("This far") }; offers("One metre on") -> { repeat(3) { tap("One metre on", ms = 60) }; snap(); tap("Chalk it") }; offers("Turn it anticlockwise") -> { repeat(3) { tap("Turn it anticlockwise", ms = 60) }; snap(); tap("Chalk it") }
            offers("Towards the corner") -> { repeat(4) { tap("Towards the corner", ms = 60) }; snap(); tap("Hold it here") }; offers("No such place") -> { tap(if (offers("Ball up")) "Ball up" else "Flag up"); snap(); tap("Here") }; offers("Q") -> { tap("Q", ms = 700); snap(); tap("Here, at Q") }; else -> throw AssertionError("No question here: ${onScreen()}") }
        assertEquals("one answer at the end", n + 1, h.answers.size); assertFalse(h.done); snap(1700); tap("Finish"); assertTrue(h.done); assertNotNull(h.keep) }

    override val walks: Map<String, (Heard) -> Unit> = mapOf(
        "whose-catch" to { h -> snap(); when (h.depth) {
            1 -> { tap("Beside Dev", ms = 1800); snap(); assertTrue(onScreen(), sees("Dev gets there first")); tap("Halfway, further out", ms = 700); snap(); tick(1400); snap(); tap("There are more"); snap(); until("A border") { tap("Ten balls", ms = 350) }; snap(500); repeat(2) { k -> repeat(3) { tap(if (k == 0) "Ball up" else "Ball down", ms = 80) }; if (k == 1) repeat(6) { tap("Ball down", ms = 80) }; snap(); tap("Drop it here", ms = 1800) }; until("Every place equally far") { tap("Ball down", ms = 80); if (offersNow("Drop it here")) tap("Drop it here", ms = 1800) }; snap(1300); tap("Now you"); leave(h) }
            2 -> { tap("Halfway, further out", ms = 1800); snap(); until("Meena comes too") { tap("Ten balls", ms = 350) }; snap(); until("Put the ball where") { tap("Ten balls", ms = 350) }; snap(400); tap("Ball up", "Ball up"); snap(); tap("Drop it here", ms = 1800); snap(); tap("Where the three patterns meet"); tap("Drop it here", ms = 1800); snap(1000); assertTrue(onScreen(), sees("circumcentre")); tap("Now you"); leave(h) }
            3 -> { tap("Halfway", ms = 1800); snap(); tap("Further towards Meena", ms = 1800); snap(500); repeat(4) { tap("Meena 5 m in") }; snap(); assertTrue(sees("Halfway!")); repeat(2) { tap("Meena 5 m in") }; snap(); assertTrue(sees("behind")); repeat(2) { tap("Meena 5 m in") }; snap(); tap("Now you"); leave(h) }
            else -> { tap("Drop one on Dev's side"); snap(); tap("Where Asha's run crosses the border"); tick(700); snap(); tick(900); snap(); tap("By X"); tap("Straight"); snap(); tap("And with three?"); snap(); tap("PA = PD", "AD = DM", "These two"); snap(); tap("AD = DM", "PD = PM", "These two"); snap(1100); tap("Now you"); leave(h) } } },
        "one-beat" to { h -> snap(500); if (h.depth == 1) { tap("Between the drums", "Leave a lamp"); snap(400); for (s in listOf("Further out", "Far out", "Out on the other side", "Far out on the other side")) { tap(s, "Leave a lamp"); snap(300) }; snap(1600); assertTrue(sees("Lights on")); tap("Now you") } else { tap("Between orange and blue"); snap(600); assertFalse("the crossing is not given away", sees("Where two rows of lamps would cross")); tap("Between blue and pink"); snap(600); tap("Where two rows of lamps would cross"); snap(700); tap("Here"); snap(1700); tap("Now you") }; leave(h) },
        "last-dry" to { h -> snap(); if (h.depth == 1) { tap("Near a corner"); snap(); tap("Let the water in"); repeat(2) { tap("1 m more") }; snap(); repeat(2) { tap("1 m more") }; snap(1000); assertTrue(sees("incentre")); tap("Now you") } else { tap("Cut the next slice"); snap(900); tap("Cut the next slice", "Cut the next slice"); snap(900); tap("r bigger", "Build it"); snap(); repeat(3) { tap("r bigger") }; snap(); tap("Build it"); snap(); tap("Now you") }; leave(h) },
        "fingertip" to { h -> snap(); if (h.depth == 1) { tap("A place on the card", ms = 1500); snap(); tap("Take the ruler"); snap(); repeat(3) { i -> val left = sideOf(); until("on this edge", 12) { tap(left, ms = 120) }; snap(); tap("Draw the line"); if (i < 2) snap() }; snap(); tap("Where the lines cross"); snap(); tap("Now you") } else { tap("The same"); snap(800); repeat(4) { tap("Turn over the next") }; snap(); repeat(5) { tap("Turn over the next") }; snap(); tap("Now you") }; leave(h) },
        "all-and-only" to { h -> snap(); tap("Lay pieces instead"); snap(); if (h.depth == 2) { tap("line 1", "line 2", "square end 1", "Drop the rice", ms = 250); snap(700); snap(1500); tap("Mend my line", "square end 1", "round end 1", "round end 2") } else { tap("line 1", "Drop the rice"); snap(2200); tap("Mend my line", "line 3") }; snap(); tap("Drop the rice"); snap(2300); assertTrue(sees("rounds ends") || sees("round ends") || sees("two lines")); tap("Now you"); leave(h) },
        "fair-how" to { h -> snap(); if (h.depth == 2) { tap("Beside village M"); snap(); tap("Put it here"); snap(); tap("Beyond the long side"); snap(); tap("Put it here"); tick(900); snap(900); tap("Another job"); snap(); tap("Yes, the same place"); tap("Beyond the long side", "Put it here"); snap(); tap("The middle of the long side", "Put it here"); snap(); tap("Now you") }
            else { repeat(4) { tap("Shorter") }; snap(); tap("Shorter"); snap(); tap("Why?"); snap(); tap("AD = 8 km", "M is 2 km off", "These two"); snap(); tap("M is 2 km off", "PA + PD ≥ AD", "These two"); snap(1000); tap("Now you") }; leave(h) })
    /** Which arrow brings the ruler nearer: the one after which the card tips less. */
    private fun sideOf(): String { val names = listOf("Slide the ruler left", "Slide the ruler right"); repeat(12) { tap(names[0], ms = 60); if (sees("on this edge")) return names[0] }; return names[1] }

    /** Moves the finger on a strip until it is as far from one end as from the other. */
    private fun halfway() { fun gap() = said(Regex("([\\d.]+) cm from one end and ([\\d.]+) cm")).destructured.let { it.component1().toDouble() - it.component2().toDouble() }
        val ways = listOf("→", "←", "↓", "↑").filter { offers(it) }; assertEquals(2, ways.size); repeat(12) { val g = gap(); if (abs(g) < 0.05) return; tap(ways[0], ms = 60); if (abs(gap()) >= abs(g)) tap(ways[1], ms = 60, times = 2) }; assertTrue("never halfway: ${onScreen()}", abs(gap()) < 0.05) }
    private fun tap(name: String, ms: Long, times: Int) = repeat(times) { tap(name, ms = ms) }
    @Test fun filmEveryWay() { for (a in G31.info.approaches) for (d in a.depth) if (a.id to d !in listOf("last-dry" to 2, "fingertip" to 2, "all-and-only" to 1, "fair-how" to 3)) filmed("${a.id}-$d") { val h = open(Mode.TEACH, a.id, depth = d, seed = 3 + d); walks.getValue(a.id)(h) }; short() }
    @Test fun filmTheMiddleDepths() {
        filmed("last-dry-2") { val h = open(Mode.TEACH, "last-dry", depth = 2, seed = 5); snap(); repeat(2) { corner -> var (x, y) = said(Regex("is (\\d+)° from one and (\\d+)°")).destructured.let { it.component1().toInt() to it.component2().toInt() }; if (corner == 0) { tap(if (x < y) "Turn it clockwise" else "Turn it anticlockwise", "Send the water", ms = 2600); snap() }; repeat(20) { val m = said(Regex("is (\\d+)° from one and (\\d+)°")).destructured; x = m.component1().toInt(); y = m.component2().toInt(); if (abs(x - y) > 4) tap(if (x < y) "Turn it anticlockwise" else "Turn it clockwise", ms = 60) }; snap(); tap("Send the water", ms = 900); snap(); tick(1800); snap(); tap(if (corner == 0) "The next corner" else "All three walls"); snap() }; repeat(4) { tap("1 m more") }; snap(); assertTrue(sees("incentre")); tap("Now you"); leave(h) }
        filmed("fingertip-2") { val h = open(Mode.TEACH, "fingertip", depth = 2, seed = 5); snap(); repeat(3) { i -> if (i == 0) { val w = if (offers("→")) "→" else "↓"; tap(w); val m = said(Regex("([\\d.]+) cm from one end and ([\\d.]+) cm")).destructured; assertFalse(m.component1() == m.component2()) }; halfway(); snap(); tap("Hold it here"); if (i == 0) snap() }; snap(1000); tap("Median to the next side"); snap(900); tap("Lay it along"); snap(); tap("Lay it along", "Lay it along"); snap(); tap("Now you"); leave(h) }
        filmed("fair-how-3") { val h = open(Mode.TEACH, "fair-how", depth = 3, seed = 5); snap(); tap("Beside village M", "Put it here"); snap(); tap("The middle of the long side", "Put it here"); snap(); tap("Another job"); snap(); tap("Yes, the same place", "The middle of the long side", "Put it here"); snap(); tap("Beside village M", "Put it here"); snap(); tap("Now you"); leave(h) }; short() }

    // ---------------------------------------------------------------- the finger itself

    @Test fun fingersMoveThings() {
        filmed("hand-catch") { open(Mode.TEACH, "whose-catch", depth = 1, seed = 2); touch("pitch", 0.2f, 0.3f); snap(1700); tap("Halfway, further out", ms = 1800); tap("There are more"); repeat(6) { i -> dragOn("pitch", steps = 16) { Offset(width * 0.05f, height * (0.1f + i * 0.055f)) to Offset(width * 0.95f, height * (0.1f + i * 0.055f)) } }; snap(400); repeat(8) { i -> dragOn("pitch", steps = 16) { Offset(width * 0.05f, height * (0.42f + i * 0.07f)) to Offset(width * 0.95f, height * (0.42f + i * 0.07f)) } }; snap(400); assertTrue("the border shows: ${onScreen()}", sees("A border")) }
        filmed("hand-rice") { val h = open(Mode.TEACH, "all-and-only", depth = 2, seed = 4); dragOn("sketch", steps = 20) { Offset(width * 0.2f, height * 0.3f) to Offset(width * 0.8f, height * 0.35f) }; snap(); tap("Drop the rice"); snap(2300); assertTrue(sees("shine")); assertFalse(h.done) }
        filmed("hand-strip") { open(Mode.TEACH, "fingertip", depth = 2, seed = 5); val (p, q) = said(Regex("([\\d.]+) cm from one end and ([\\d.]+) cm")).destructured.let { it.component1().toDouble() to it.component2().toDouble() }; fun far() = said(Regex("([\\d.]+) cm from one end")).groupValues[1].toDouble()
            // The mark is where the card's corner is: drag from there across the card, and it slides along its strip only.
            val marks = listOf(0.15f to 0.55f, 0.85f to 0.75f); var slid = false; for ((x, y) in marks.flatMap { m -> listOf(-0.1f, -0.05f, 0f, 0.05f, 0.1f).map { m.first to m.second + it } }) { if (slid) break; dragOn("card", steps = 12) { Offset(width * x, height * y) to Offset(width * 0.5f, height * y) }; if (abs(far() - p) > 1) slid = true }; assertTrue("the mark slides under the finger, from $p and $q", slid); snap() }
        filmed("hand-yard") { open(Mode.TEACH, "last-dry", depth = 1, seed = 4); tap("The middle of the yard", "Let the water in"); dragOn("yard", steps = 14, hold = true) { Offset(width * 0.5f, height * 0.9f) to Offset(width * 0.5f, height * 0.5f) }; snap() } }

    /** What the eye is taken to have said is sometimes too much and sometimes too little: it must not teach the phone that this learner always sees things too long. */
    @Test fun guessesLeanNeitherWay() { val h = open(Mode.TEACH, "whose-catch", depth = 1, seed = 6, still = true); for ((x, y) in listOf(0.1f to 0.5f, 0.9f to 0.5f, 0.5f to 0.15f, 0.5f to 0.85f, 0.15f to 0.2f, 0.85f to 0.8f)) touch("pitch", x, y); val by = h.estimates.map { it.second - it.third }; assertTrue("$by", by.any { it > 1 } && by.any { it < -1 }) }

    /** A finger that creeps about for ten seconds and gets nowhere is told which way to go, on the screen. */
    @Test fun aLostFingerIsHelped() { var now = 0L; val real = Pull.clock; Pull.clock = { now }
        fun creep(tag: String, x: Float, y: Float) { fun hand(what: TouchInjectionScope.() -> Unit) = rule.onNodeWithTag(tag).performTouchInput(what)
            hand { down(Offset(width * x, height * y)) }; for (i in 0..41) { now += 250; hand { moveTo(Offset(width * (x + 0.07f * (i / 14)) + (i % 2), height * y)) } }; hand { up() }; tick(200) }
        try { filmed("lost") { open(Mode.TEACH, "one-beat", depth = 1, seed = 5); touch("dark", 0.15f, 0.5f); assertFalse(sees("Move towards")); creep("dark", 0.15f, 0.5f); snap(); assertTrue(onScreen(), sees("Move towards the orange drum") || sees("Move towards the blue drum"))
            open(Mode.TEACH, "whose-catch", depth = 2, seed = 5); tap("Halfway, further out", ms = 1800); until("Meena comes too") { tap("Ten balls", ms = 350) }; until("Put the ball where") { tap("Ten balls", ms = 350) }; touch("pitch", 0.5f, 0.5f); assertFalse(sees("Move the ball")); creep("pitch", 0.5f, 0.5f); snap(); assertTrue(onScreen(), sees("Move the ball towards") || sees("Move the ball away from"))
            // A wrong drop says who was late, and the buttons go on from where it fell.
            tap("Ball up", ms = 80); tap("Drop it here", ms = 1800); snap(); assertTrue(onScreen(), sees("Move the ball towards") || sees("Move the ball away from")); assertTrue(sees("is last") || sees("comes late") || sees("before the others")); tap("Ball down", ms = 80); assertTrue(onScreen(), sees("Put the ball where")) } } finally { Pull.clock = real }; short() }

    // ---------------------------------------------------------------- every wrong idea

    private val mends: Map<String, () -> Unit> = mapOf(
        Bug.SPOT to { snap(); tap("Asha", ms = 1800); snap(); tap("Any more?"); repeat(2) { rideAlong(); if (it == 0) snap(); tap("Drop it here", ms = 1800); snap() }; snap(1100); assertTrue(onScreen(), sees("whole line")); tap("Now you") },
        Bug.SIDE to { snap(); tap("It stops"); snap(); until("It runs straight on") { tap("Ten balls", ms = 350) }; snap(); tap("The border on the other side", ms = 1900); snap(); tap("Now you") },
        Bug.SLANT to { snap(); repeat(3) { tap("Swing clockwise", ms = 80) }; snap(); var w = said(Regex("([\\d.]+) m")).groupValues[1].toDouble(); if (w > 7.5) { repeat(20) { if (!sees("This is the shortest.")) tap("Swing anticlockwise", ms = 60) } } else repeat(20) { if (!sees("This is the shortest.")) tap("Swing clockwise", ms = 60) }; w = said(Regex("([\\d.]+) m")).groupValues[1].toDouble(); assertEquals(6.0, w, 1e-9); snap(); tap("This is the shortest"); snap(); tap("Now you") },
        Bug.FAR to { snap(); tap("Yes, both the same"); repeat(2) { tap("2 m more") }; snap(); repeat(2) { tap("2 m more") }; snap(); repeat(4) { tap("Kitten left") }; snap(); tap("Here"); snap(1400); tap("Now you") },
        Bug.INSIDE to { snap(); repeat(4) { tap("Away from Meena", ms = 100) }; snap(); tap("Fair to all three"); snap(1000); tap("Now you") },
        Bug.CENTRE to { snap(); tap("Yes, all three"); tick(900); snap(900); tap("Find the fair place"); snap(); tap("Behind Asha and Dev"); snap(); tap("Here"); snap(); tap("Now you") },
        Bug.HALVES to { snap(); tap("Coin at mark 2", ms = 1200); snap(); tap("Coin at mark 5", ms = 1200); snap(); tap("Coin at mark 4", ms = 1500); snap(); tap("It is level"); snap(); tap("Now you") },
        Bug.LEAST to { snap(); tap("Flag up"); snap(); tap("Halfway from A to D"); snap(); tap("Nobody walks less"); snap(); tap("Now you") })
    /** Slides the ball along the border until it is far enough from every star. */
    private fun rideAlong() { for (way in listOf("Ball up", "Ball down")) repeat(18) { if (offersNow("Drop it here")) return; tap(way, ms = 80) }; assertTrue("no fresh place along the border", offersNow("Drop it here")) }
    private fun offersNow(name: String) = rule.onAllNodes(SemanticsMatcher("can press $name") { n -> n.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text } == name && n.config.getOrNull(SemanticsProperties.Disabled) == null && n.config.getOrNull(SemanticsActions.OnClick) != null }).fetchSemanticsNodes().isNotEmpty()
    @Test fun everyWrongIdeaIsMended() { assertEquals(Bug.ALL.toSet(), mends.keys); for ((bug, go) in mends) filmed("mend-$bug") { val h = open(Mode.REPAIR, bug, suspect = bug, seed = 7); go(); leave(h); assertTrue("the question at the end could show it", bug in h.answers.last().bugAnswers.keys) }; short() }
    @Test fun everyMendWorksWithLessMovement() { for ((bug, go) in mends) { val h = open(Mode.REPAIR, bug, suspect = bug, seed = 11, still = true); go(); leave(h) } }

    // ---------------------------------------------------------------- Ask

    /** Answers [q] as someone would who thinks [given]. */
    private fun say(q: Q, given: String) { when (val t = q.task) {
        is Task.Nearer -> tap(when (given) { "both" -> if (t.duo == Duo.FIELD) "Both at once" else "Both the same"; "D" -> t.duo.two; else -> t.duo.one })
        is Task.Tick -> { for (n in given.split(" ")) tap("Dot $n", ms = 80); snap(); tap("That is all") }
        is Task.Wall -> { val i = t.posts.indices.first { num(t.reach(t.posts[it])) == given }; tap("Post ${i + 1}"); snap(); tap("This far") }
        is Task.Room -> { tap(given); snap(); tap("Chalk it") }
        is Task.Halve -> { repeat(40) { val m = said(Regex("is (\\d+)° from one and (\\d+)°")).destructured; val x = m.component1().toInt(); val y = m.component2().toInt(); if (abs(x - y) > 4) tap(if (x < y) "Turn it anticlockwise" else "Turn it clockwise", ms = 40) }; snap(); tap("Chalk it") }
        is Task.Three -> if (given == "none") tap("No such place") else { val w = if (t.duo == Duo.FIELD) "Ball" else "Flag"; tap("$w up", ms = 60); val want = Regex("\\((−?\\d+), (−?\\d+)\\)").find(given)!!.destructured; fun now() = Regex("\\| \\((\\d+), (\\d+)\\)").find(words())!!.destructured.let { it.component1().toInt() to it.component2().toInt() }
        val x = want.component1().toInt(); val y = want.component2().toInt()
            repeat(45) { val (a, b) = now(); if (a < x) tap("$w right", ms = 30) else if (a > x) tap("$w left", ms = 30) else if (b < y) tap("$w up", ms = 30) else if (b > y) tap("$w down", ms = 30) }; snap(); tap("Here") }
        is Task.Round -> { repeat((given.toDouble() * 2).toInt() - 1) { tap("Tape longer", ms = 30) }; snap(); tap("This far") }
        is Task.Balance -> { val step = if (t.m > 24) 1.0 else 0.5; repeat(80) { val now = said(Regex("([\\d.]+) cm from the (corner|far side)")).groupValues[1].toDouble(); val d = given.toDouble() - now; if (abs(d) >= step * 0.75) tap(if (d > 0 == !t.fromCorner) "Towards the corner" else "Towards the far side", ms = 20) }; snap(); tap("Hold it here") }
        is Task.Pieces -> tap(when (given) { "the same" -> "The same"; "the wide piece" -> "The wide piece"; else -> "The corner piece" })
        is Task.Count -> { if (given == "0") tap("There is none") else { if (t.truth == 1) tap("Halfway between them") else { tap("Off to one side"); if (given == "2") tap("Off to the other side") }; snap(); tap("That is all") } }
        is Task.Which -> if (given == "none") tap("None of these") else { val n = "PQR"[t.order.indexOf(given)].toString(); tap(n, ms = 700); snap(); tap("Here, at $n") } } }
    private fun asked(q: Q, given: String, seed: Int, still: Boolean = false) { val h = open(Mode.ASK, problem = q, seed = seed, still = still); snap(); if (seed % 2 == 0) { tap("A hint"); snap() }; say(q, given); assertEquals("one answer", 1, h.answers.size); val e = h.answers[0]; assertEquals("${q.family} $given on ${onScreen()}", given, e.given); assertEquals(given == q.answer, e.correct); assertEquals(q.family, e.family); assertNotNull("${q.family}: how it was drawn", e.look); assertEquals(q.stage, e.stage); assertEquals(if (seed % 2 == 0) 1 else 0, e.hints); assertFalse(h.done); if (!still) { tick(500); snap(1300) }; tap("Go on"); assertTrue(h.done) }
    @Test fun askRight() { var n = 0; for (f in Make.ALL) filmed("ask-$f") { val r = Random(f.hashCode()); val seen = HashSet<String>(); repeat(12) { val q = Make.of(r, f, World()); val kind = "${q.task::class.simpleName} ${if (q.task is Task.Which) q.task.job else if (q.task is Task.Count) q.answer else if (q.task is Task.Three) q.answer == "none" else ""}"; if (seen.size < 5 && seen.add(kind)) asked(q, q.answer, n++) } }; short() }
    @Test fun askWithEveryWrongIdea() { var n = 0; for (bug in Bug.ALL) for (f in Make.ALL) { val r = Random(n + 40); val q = List(60) { Make.of(r, f, World()) }.firstOrNull { bug in it.bugAnswers && it.bugAnswers[bug] != "one first" } ?: continue; filmed("bug-$bug-$f") { asked(q, q.bugAnswers.getValue(bug), n++) } }; assertTrue(n >= 9); short() }
    @Test fun askWithLessMovement() { for (f in Make.ALL) asked(Make.of(Random(5), f, World()), Make.of(Random(5), f, World()).answer, 1, still = true) }
    /** Tapping one of two who are just as near is reported as that, and two flags on one side are not the pair. */
    @Test fun halfRightIsNotRight() { val r = Random(9); val tie = List(80) { Make.of(r, "nearer", World()) }.first { it.answer == "both" }; val t = tie.task as Task.Nearer; var h = open(Mode.ASK, problem = tie); tap(t.duo.two); assertEquals("one first", h.answers.single().given); assertFalse(h.answers.single().correct)
        // Two flags beside one place are one place found, and the other side is still missing.
        val two = List(80) { Make.of(r, "how-many", World()) }.first { it.answer == "2" }; val c = two.task as Task.Count; h = open(Mode.ASK, problem = two); val (a, b) = spots("Off to ").let { it["one side"]!! to it["the other side"]!! }; val o = rule.onNodeWithTag("ask").fetchSemanticsNode().positionInRoot; val px = (a - b).getDistance() / (2 * c.up).toFloat(); val along = (a - b).let { Offset(-it.y, it.x) } / (a - b).getDistance()
        for (x in listOf(0f, 0.15f)) { rule.onNodeWithTag("ask").performTouchInput { click(a - o + along * (px * x * c.d)) }; tick(300) }; tap("That is all"); tick(1700); val e = h.answers.single(); assertEquals("1", e.given); assertFalse(e.correct); assertEquals("1", e.bugAnswers[Bug.SIDE]); assertTrue(onScreen(), sees("There is a twin")) }
    /** A flag that is not on a fair place is never counted as one, and the scene says how far it is. */
    @Test fun aFlagMustStandOnThePlace() { val r = Random(4); fun q(n: String) = List(80) { Make.of(r, "how-many", World()) }.first { it.answer == n }
        filmed("stray") { for ((n, flags, want) in listOf(Triple("2", listOf("Off to one side", "Off to the other side", "Halfway between them"), "2, and 1 elsewhere"), Triple("2", listOf("Halfway between them"), "0, and 1 elsewhere"), Triple("1", listOf("Off to one side"), "0, and 1 elsewhere"), Triple("1", listOf("Halfway between them", "Off to one side"), "1, and 1 elsewhere"), Triple("0", listOf("Halfway between them"), "0, and 1 elsewhere"))) {
            val p = q(n); val h = open(Mode.ASK, problem = p); for (s in flags) tap(s); tap("That is all"); snap(1700); val e = h.answers.single(); assertEquals(want, e.given); assertFalse(e.correct); assertTrue(onScreen(), sees("One flag is not ${(p.task as Task.Count).r} m from both")); tap("Go on"); assertTrue(h.done) } }; short() }

    // ---------------------------------------------------------------- the big tent

    private val fieldSpan = Span(P(-1.3, -1.3), P(21.3, 21.3))
    private fun plot(): Pair<Plot, Offset> { val n = rule.onNodeWithTag("field").fetchSemanticsNode(); return Plot.fit(fieldSpan, androidx.compose.ui.geometry.Size(n.size.width.toFloat(), n.size.height.toFloat()), 4 * rule.density.density) to n.positionInRoot }
    private fun land(kind: String): List<P> { val (p, o) = plot(); return spots(kind).toSortedMap().values.map { p.back(it - o).let { q -> P(round(q.x), round(q.y)) } } }
    private fun tapField(q: P) { val (p, _) = plot(); rule.onNodeWithTag("field").performTouchInput { click(p.at(q)) }; tick(200) }
    /** Finds the widest tent from what is on the screen, and pitches it. */
    private fun win(level: Int) { if (level == 5) { val m = Meadow(emptyList(), land("Corner ")); val b = Fields.halvers(m).maxBy { it.r }; for (i in b.by) tap("Corner ${i + 1}"); snap(); tapField(b.pole) } else { val m = Meadow(land("Tree ")); val b = Fields.widestTree(m)!!; val (x, y, z) = b.by.map { "Tree ${TREES[it]}" }; if (level == 1) { listOf(x to y, y to z, x to z).forEach { (a, c) -> if (spots("Crossing ").isEmpty()) { tap(a, c); if (spots("Crossing ").isEmpty() && !sees("crosses it") && !sees("another line")) tap(a, c) } } } else tap(x, y, y, z); snap(); tapField(b.pole) }
        snap(); assertTrue(onScreen(), sees("Is this the widest")); tap(if (offers("Pitch the tent")) "Pitch the tent" else "Pitch again", ms = 600); snap(); tick(900); snap(); assertTrue(onScreen(), sees("wider")) }
    @Test fun playAndWinEveryLevel() { filmed("play") { val h = open(Mode.PLAY, level = 0.0, seed = 4); snap(); for (level in 1..5) { win(level); if (level <= 4) { val e = h.answers.last(); assertEquals(level, h.answers.size); assertTrue(e.correct); assertEquals("three-fair", e.family) } else assertEquals(4, h.answers.size); tap("Next field"); snap() }
        val m = Meadow(land("Tree ").ifEmpty { throw AssertionError(onScreen()) }); val best = Fields.widestTree(m)!!; val all = Fields.plants(m, best); val poor = all.maxBy { it.value }.key; tapField(poor); snap(); tap("Let them pitch", ms = 1700); snap(); assertTrue(onScreen(), sees("still fits")); tapField(all.minBy { it.value }.key); tap("Let them pitch", ms = 1700); snap(); assertTrue(onScreen(), sees("does much better")); assertEquals(4, h.answers.size); tap("Enough for now"); assertTrue(h.done); assertNotNull(h.keep) }; short() }
    @Test fun playAndMiss() { filmed("miss") { val h = open(Mode.PLAY, level = 0.6, seed = 6); snap(); val m = Meadow(land("Tree ")); tapField(P(10, 10).let { p -> if (m.trees.any { it far p < 2 }) P(13, 10) else p }); snap(); tap("Pitch the tent", ms = 1700); snap(); assertEquals(1, h.answers.size); assertFalse(h.answers[0].correct); val low = Fields.tempting(m, Fields.widestTree(m)!!).first(); val (x, y, z) = low.by.map { "Tree ${TREES[it]}" }; tap(x, y, y, z); tapField(low.pole); tap("Pitch again", ms = 1700); snap(); assertTrue(onScreen(), sees("nearer than your trees")); assertEquals("only first pitches count", 1, h.answers.size); tap("Rub out a line"); snap(); tapField(P(3, 3)); tapField(P(5, 16)); tap("Pitch again", ms = 1700); snap(); tap("Show me"); snap(); tap("Another field"); snap(); tapField(P(9, 9)); tap("Pitch the tent", ms = 1700); repeat(2) { i -> tapField(P(11 + i, 8)); tap("Pitch again", ms = 1700) }; tap("Enough for now"); assertTrue(h.done); assertNull("nothing was found, so nothing is claimed", h.keep) }; short() }

    // ---------------------------------------------------------------- Prove

    /** Opens Prove until [what] is on the screen. */
    private fun prove(what: String, knows: Set<String> = emptySet()): Heard { for (s in 1..40) { val h = open(Mode.PROVE, seed = s, depth = 3, knows = knows, ms = 400); if (sees(what)) return h }; throw AssertionError("never '$what'") }
    @Test fun proveTheRoads() { filmed("prove-roads") { var h = prove("endless roads"); snap(); for (n in listOf("Inside", "Beyond side 1", "Beyond side 2", "Beyond side 3")) tap(n); snap(); tap("That is all"); snap(1700); var e = h.answers.single(); assertEquals("4", e.given); assertTrue(e.correct); assertEquals("widest-round", e.family); tap("Go on"); assertTrue(h.done)
        h = prove("endless roads"); tap("Inside", "That is all"); snap(1700); e = h.answers.single(); assertEquals("1", e.given); assertFalse(e.correct); assertEquals("1", e.bugAnswers[Bug.SIDE]); tap("Go on"); assertTrue(h.done)
        h = prove("endless roads"); tap("Inside", "On road 1", "Beyond crossing 2", "That is all"); snap(1700); e = h.answers.single(); assertEquals("1, and 2 elsewhere", e.given); assertFalse(e.correct); tap("Go on"); assertTrue(h.done) }; short() }
    @Test fun proveTheFence() { filmed("prove-fence") { var h = prove("halfway along a fence"); snap(); tap("Corner C up", "Here"); snap(); tap("C up on the left", "Here"); snap(); tap("C up on the right", "Here"); snap(); repeat(7) { tap("Open the arms a little", ms = 60) }; snap(); tap("This wide"); snap(1300); var e = h.answers.single(); assertEquals("90°", e.given); assertTrue(e.correct); tap("Go on"); assertTrue(h.done)
        h = prove("halfway along a fence"); tap("C up on the left", "Here", "C up on the right", "Here", "Open the arms a little", "This wide"); snap(1300); e = h.answers.single(); assertFalse(e.correct); assertEquals("54°", e.given); tap("Go on"); assertTrue(h.done) }; short() }
    @Test fun proveTheDosas() { filmed("prove-dosas") { for (s in 1..12) assertFalse("not before Pythagoras", run { open(Mode.PROVE, seed = s, depth = 3, ms = 100); sees("batter") })
        for (right in listOf(true, false)) { val h = prove("drops of batter", setOf("g22")); snap(); val e1 = P(0.0, 2.5); val e2 = if (right) P(0.0, -2.5) else P(0.0, -6.5); lay("End 1", e1); lay("End 2", e2); snap(); tap("Lay it"); tick(1200); snap(1300); val e = h.answers.single(); assertEquals(right, e.correct); assertEquals("how-many", e.family); assertEquals(if (right) "straight, 5 cm" else "slanting, 9 cm", e.given); tap("One more thing"); snap(); repeat(2) { tap("Bend it round D") }; snap(); tap("Like this"); tick(1200); snap(1300); assertFalse(h.done); tap("Go on"); assertTrue(h.done) } }; short() }
    /** Lays one end of the edge at a place on the plate, counted in centimetres from halfway: the drops themselves show which way the plate is turned. */
    private fun lay(end: String, to: P) { tap(end); val m = spots("Drop "); val a = m.getValue("A"); val d = m.getValue("D"); val o = (a + d) / 2f; val u = (d - a) / 12f; val n = Offset(u.y, -u.x); val from = rule.onNodeWithTag("prove").fetchSemanticsNode().positionInRoot; rule.onNodeWithTag("prove").performTouchInput { click(o + u * to.x.toFloat() + n * to.y.toFloat() - from) }; tick(200) }

    @Config(qualifiers = SHORT) @Test fun shortPhonePlaysOn() { for (a in G31.info.approaches) { val h = open(Mode.TEACH, a.id, depth = a.depth.last, seed = 2); walks.getValue(a.id)(h) }; for ((bug, go) in mends) { val h = open(Mode.REPAIR, bug, suspect = bug, seed = 3); fits(bug); go(); fits("$bug, the question"); leave(h) } }
}
