package org.navgurukul.geometry.g38

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.TouchInjectionScope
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
import org.navgurukul.geometry.bench.roundOn
import org.navgurukul.geometry.bench.sees
import org.navgurukul.geometry.bench.slide
import org.navgurukul.geometry.bench.tapOn
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Mode
import org.robolectric.annotation.Config
import kotlin.random.Random

class G38Test : TopicBench(G38) {
    private var snaps: (() -> Unit)? = null; private var film: String? = null; private var shot = 0; private val tooLong = LinkedHashSet<String>()
    private fun snap(ms: Long = 0) { if (ms > 0) tick(ms); snaps?.invoke(); film?.let { val n = "film-$it-${"%02d".format(shot++)}"; shoot(n); long(n) } }
    /** A caption has at most two lines, and what stands below it has one. A page out of the Rule Book may take two. */
    private fun long(where: String) { for (n in rule.onAllNodes(SemanticsMatcher("words") { it.config.getOrNull(SemanticsProperties.Text) != null && it.config.getOrNull(SemanticsActions.GetTextLayoutResult) != null }, useUnmergedTree = true).fetchSemanticsNodes()) { if (n.boundsInRoot.top > 210) continue
        val out = ArrayList<TextLayoutResult>(); rule.runOnUiThread { n.config[SemanticsActions.GetTextLayoutResult].action?.invoke(out) }; val t = out.firstOrNull() ?: continue; val big = t.layoutInput.style.fontSize.value > 17.5f; val text = t.layoutInput.text.text; if (t.lineCount <= 2 && Fact.entries.any { it.page == text }) continue
        if (t.lineCount > (if (!big) 1 else 2)) tooLong += "LONG $where: ${t.lineCount} lines: $text" } }
    private fun short() { tooLong.forEach { println(it) }; assertTrue(tooLong.joinToString("\n"), tooLong.isEmpty()) }
    private fun filmed(name: String, go: () -> Unit) { film = name; shot = 0; try { go() } finally { film = null } }
    private fun tap(vararg names: String, ms: Long = 250) { for (n in names) tapOn(n, ms = ms) }
    private fun times(n: Int, name: String, ms: Long = 60) = repeat(n) { tapOn(name, ms = ms) }
    /** Lets time pass until [name] can be pressed. */
    private fun wait(name: String, most: Int = 60) { repeat(most) { if (offers(name)) return; tick(200) }; throw AssertionError("'$name' never came. On screen: ${onScreen()}") }
    private fun go(name: String, ms: Long = 300) { wait(name); tapOn(name, ms = ms) }
    private fun until(what: String, most: Int = 40, go: () -> Unit) { repeat(most) { if (sees(what)) return; go() }; assertTrue("never saw '$what'. On screen: ${onScreen()}", sees(what)) }
    private fun touch(tag: String, x: Float, y: Float) { rule.onNodeWithTag(tag).performTouchInput { click(Offset(width * x, height * y)) }; tick(300) }

    /** Answers the question on screen with [given], with the hand it asks for. */
    private fun give(given: String) { when {
        offers("That's it") || offers("7") -> if (offers("7")) { for (c in given) tap("$c", ms = 40); snap(); tap("That's it") } else say(given)
        offers("Hint") && offers("Always true") -> tap(if (given == Make.STAND) "Always true" else "Not always"); offers("The gap: smaller") || offers("One row up") -> say(given)
        sees("lettered crossings") -> { for (c in given.split(' ').filter { it.isNotEmpty() }) tap("Crossing $c", ms = 60); snap(); tap("Send the walkers") }; offers("Always true") -> tap(if (given == Make.STAND) "Always true" else "Not always"); else -> throw AssertionError("No question here: ${onScreen()}") } }
    private fun say(given: String) { if (offers("The gap: smaller")) { val want = when (given) { "0" -> 0; Make.LESS -> 1; Make.MORE -> 3; else -> 2 }; slide("gap", want.toFloat()) } else { val n = if (given == "0") 0 else given.substringBefore(' ').toInt() * (if (given.endsWith("down")) -1 else 1) / 15; times(11, "One row down", 40); times(n + 5, "One row up", 40) }; snap(); tap("That's it") }
    /** Gives some honest answer to whatever question ends a way in, watches the truth, and leaves. */
    private fun leave(h: Heard) { tick(200); snap(); val n = h.answers.size; give(if (offers("7")) "120" else if (offers("The gap: smaller")) Make.LESS else if (offers("One row up")) "15 up" else if (sees("lettered crossings")) "P R" else Make.STAND); assertEquals("one answer at the end", n + 1, h.answers.size); assertFalse(h.done); wait("Go on"); snap(300); tap("Go on"); assertTrue(h.done); assertNotNull(h.keep) }
    private fun drive(n: Int, snaps: Boolean = true) { repeat(n) { tap("Forward 100", ms = 1300); if (snaps) snap() } }
    /** The bar for an estimate. */
    private fun mark(v: Int) = slide("strip", v.toFloat())
    private fun own(n: Int) { repeat(n) { i -> repeat(6 + i) { tap("Forward 10", ms = 40) }; tap("Turn here"); times(6 + i, "Turn 15°", 40); repeat(7) { tap("Forward 10", ms = 40) }; if (i == 0) snap(); tap("Turn here"); go("Straight home", 200); wait("Another one"); snap(900); if (i < n - 1) tap("Another one") }; go("Go on") }
    private fun arrows(way: String) { for (c in way) tap(when (c) { 'u' -> "Up"; 'd' -> "Down"; 'l' -> "Left"; else -> "Right" }, ms = 50) }

    override val walks: Map<String, (Heard) -> Unit> = mapOf(
        "pull-ground" to { h -> snap(); when (h.depth) {
            1 -> { tap("Ahead and to the right, in the yard"); snap(); tap("That is my bet"); snap(); drive(3); assertTrue(onScreen(), sees("100 m")); tap("On to the moon"); snap(); tap("On the far side"); snap(); tap("That is my bet"); tap("Forward 10"); snap(); drive(3); assertTrue(onScreen(), sees("Home")); repeat(2) { tap("Next corner", ms = 1000); snap() }; assertTrue(sees("= 270°")); tap("Go on"); snap(); if (!h.still) { tap("Pull my own triangle"); own(2) } else tap("Now you") }
            2 -> { mark(50); snap(); tap("Drive on"); snap(); times(5, "Forward 10"); snap(); assertTrue(onScreen(), sees("35 metres apart")); tap("Forward 100", ms = 1800); snap(); assertTrue(onScreen(), sees("bump")); tap("What became of the gap?"); snap(); tap("10 m closer"); snap(); tap("This one"); assertFalse("the same gap again", offers("This one")); snap(); val more = second - 1; times(more, "10 m wider", 40); assertFalse("the sum is hers to work out: ${onScreen()}", sees("° = ")); snap(); tap("This one"); snap(); assertTrue(onScreen(), sees("That makes")); assertFalse(offers("This one")); tap("10 m wider"); tap("This one"); snap(); assertTrue(onScreen(), sees("400 m round")); tap("Go on"); snap(); own(3) }
            else -> { mark(270); snap(); tap("Now pull it"); snap(); repeat(3) { tap("Shorter", ms = 900); snap() }; assertTrue(onScreen(), sees("180.6°")); tap("Why is there extra?"); snap(); repeat(7) { tap("Lay one more", ms = 900); if (it == 2) snap() }; snap(); assertTrue(onScreen(), sees("8 × 90° = 720°")); tap("Now you") } }; leave(h) },
        "four-streets" to { h -> snap(); if (h.depth == 1) { dragRound("sketch", 0.36f); snap(); tap("Like this"); snap(); arrows("uurr"); snap(); assertTrue(onScreen(), sees("Flag!")); arrows("uulr".take(3)); arrows("d"); snap(); arrows("rrdd"); arrows("lddl"); arrows("lluu"); snap(); arrows("uuuu"); snap(); tap("Send everyone", ms = 500); snap(); go("Go on"); snap(); tap("No, it has corners"); snap(); tap("Now you") }
            else { for (p in Town.ring(3).drop(3)) tap("Crossing ${name(p)}", ms = 30); tap("Crossing (2, 2)"); snap(); tap("Send the walkers", ms = 1600); snap(); tap("Crossing (2, 2)"); tap("Send the walkers", ms = 1600); snap(); assertTrue(onScreen(), sees("missing")); for (p in Town.ring(3).take(3)) tap("Crossing ${name(p)}", ms = 30); tap("Send the walkers", ms = 1600); snap(); go("Go on"); repeat(2) { tap("One block more") }; snap(); tap("Go on"); snap(); tap("Crossing (2, 1)"); snap(); for (p in listOf(P(0, 0), P(1, -1), P(-1, 1), P(-1, 2), P(-2, 3))) tap("Crossing ${name(p)}", ms = 60); snap(); tap("Now you") }; leave(h) },
        "arm-swing" to { h -> snap(); when (h.depth) {
            1 -> { times(2, "Turn the arrow anticlockwise"); snap(); tap("That is my bet"); if (h.still) { tap("With my own arm"); snap(); tap("I did it"); times(2, "Turn the arrow anticlockwise"); snap(); tap("There") } else go("Move ${if (offers("Move her arm")) "her" else "his"} arm"); for (s in listOf("Lift it", "Swing it", "Lower it")) { snap(); tap(s, ms = 1300) }; snap(); assertTrue(onScreen(), sees("own leg")); tap("How can that be?", ms = 1000); snap(); go("Now you") }
            2 -> { tap("Up, swing, down", ms = 3600); snap(); assertTrue(onScreen(), sees("not 45°")); tap("Try another swing"); mark(45); snap(); tap("Up, swing, down", ms = 1500); snap(); wait("Another turn"); snap(); tap("Another turn"); snap(); val g = Regex("turn it '?(\\d+)°").find(onScreen())!!.groupValues[1].toInt(); mark(minOf(g, 120)); tap("Up, swing, down"); wait("Try another swing"); snap(); assertTrue(onScreen(), sees("not $g°")); tap("Try another swing"); mark(g / 2); tap("Up, swing, down"); wait("Now you"); snap(); assertTrue(onScreen(), sees("Turned $g°") || sees("Turned '$g°'")); tap("Now you") }
            else -> { mark(90); snap(); for (b in listOf(90, 60, 30)) { mark(b); tap("Move the arm"); wait(if (b > 30) "A smaller loop" else "Now you"); snap(); if (b > 30) tap("A smaller loop") else tap("Now you") } } }; leave(h) },
        "thread-map" to { h -> snap(); if (h.depth == 1) { tap("Draw a straight line"); snap(); tap("Try it on the globe"); snap(); tap("Pull it tight", ms = 600); snap(); tick(1500); snap(); assertTrue(onScreen(), sees("12,400 km")); tap("Back to the map", ms = 1200); snap(); wait("Now you"); snap(); tap("Now you") }
            else { tap("Further south"); snap(); until("shorter, by the far") { tap("Further north", ms = 60) }; snap(); tap("Why is the row longer?"); snap(); times(4, "Forward 10"); snap(); tap("Forward 100", ms = 1800); snap(); tap("Now stay on the row"); times(4, "Forward 10"); snap(); tap("Forward 100", ms = 1800); snap(); tap("Go on") }; leave(h) },
        "pack-rules" to { h -> snap(); if (h.depth == 2) { repeat(4) { i -> tap("Another drawing", ms = 1000); if (i == 0) snap(); repeat(3) { if (offers("Another drawing")) tap("Another drawing", ms = 900) }; snap(); if (offers("Pack it")) tap("Pack it") else tap("Leave it here"); snap(500); go(if (i < 3) "Next page" else "Close the case") }; snap(); tap("how far"); snap(); tap("lines that never meet"); snap(); tap("Now you") }
            else { repeat(2) { r -> val ps = pages(); tap("Page: ${ps[0].page}"); snap(); tap("Try them"); snap(600); repeat(6) { if (!offers("Now for the moon") && !offers("Now you")) { repeat(5) { if (!offers("Go on")) tap("Another drawing", ms = 900) }; snap(); tap("Go on") } }; snap(); tap(if (r == 0) "Now for the moon" else "Now you"); if (r == 0) snap() } }; leave(h) },
        "one-brick" to { h -> snap(); if (h.depth == 4) { tap("Brick: Half a turn"); snap(); tap("Let me see it fail"); snap() }; times(2, "Turn it 15° left"); snap(); times(2, "Turn it 15° left"); snap(); tap("So one brick is missing"); snap(); tap("Brick: Alternate"); if (h.still) tap("Brick: Three corners") else tap("Brick: Opposite"); snap(); tap("These will drop"); snap(); tap("Pull it out", ms = 400); snap(); wait("Go on"); snap(); tap("Go on"); if (h.depth == 4) { snap(); until("Under 180°") { tap("Larger") }; snap(); tap("Go on") }; leave(h) })
    /** How many steps of 10 m the second goal of the sliding rovers is from the first, worked out from what the screen asks for. */
    private val second get() = ((Regex("total '?(\\d+)°").find(onScreen())!!.groupValues[1].toInt() - 216) / 9.0).toInt()
    private fun pages() = Fact.entries.filter { sees("Page: ${it.page}") }
    private fun dragRound(tag: String, r: Float) { val n = 40; rule.onNodeWithTag(tag).performTouchInput { val c = center; val q = minOf(width, height) * r; down(c + Offset(q, 0f)); for (i in 1..n) { val a = i * 2 * Math.PI / n; moveTo(c + Offset((q * Math.cos(a)).toFloat(), (q * Math.sin(a)).toFloat())) }; up() }; tick(400) }

    @Test fun filmEveryWay() { for (a in G38.info.approaches) for (d in a.depth) filmed("${a.id}-$d") { val h = open(Mode.TEACH, a.id, depth = d, seed = 3 + d); walks.getValue(a.id)(h) }; short() }

    // ---------------------------------------------------------------- the finger itself

    /** Pulls the ground of [tag] so that whoever stands in the middle goes [way], for [px] pixels. */
    private fun pull(tag: String, way: Double, px: Float, hold: Boolean = false) = dragOn(tag, steps = 14, hold = hold) { val u = Offset(cosd(way).toFloat(), -sind(way).toFloat()); center + u * (px / 2) to center - u * (px / 2) }
    @Test fun pullingWithAFinger() { filmed("hand-pull") { open(Mode.TEACH, "pull-ground", depth = 1, seed = 5, look = org.navgurukul.geometry.core.learn.Look()); touch("yard", 0.7f, 0.3f); snap(); tap("That is my bet"); for (w in listOf(90.0, 0.0, -90.0)) { pull("yard", w, 330f); snap() }; assertTrue(onScreen(), sees("On to the moon")); tap("On to the moon"); touch("moon", 0.4f, 0.4f); tap("That is my bet"); pull("moon", -90.0, 100f); assertTrue("pushing the wrong way: ${onScreen()}", sees("0 m")); for (w in listOf(90.0, 0.0, -90.0)) { pull("moon", w, 340f); snap(); pull("moon", w, 160f) }; assertTrue(onScreen(), sees("Home")) }
        filmed("hand-own") { open(Mode.TEACH, "pull-ground", depth = 2, seed = 5); mark(50); tap("Drive on"); dragOn("moon", steps = 10) { Offset(width * 0.5f, height * 0.2f) to Offset(width * 0.5f, height * 0.95f) }; repeat(3) { if (!offers("What became of the gap?")) dragOn("yard", steps = 10) { Offset(width * 0.5f, height * 0.05f) to Offset(width * 0.5f, height * 0.95f) } }; assertTrue(onScreen(), sees("bump")) } }
    @Test fun aCornerFollowsTheFinger() { open(Mode.TEACH, "pull-ground", depth = 3, seed = 5); mark(200); tap("Now pull it"); fun side() = Regex("sides of ([\\d.]+) metres").find(onScreen())!!.groupValues[1].toDouble()
        fun drag(from: Float, to: Float) = dragOn("moon", steps = 14) { val c = center; val u = Offset(0.6f, -0.8f) * width.toFloat(); c + u * from to c + u * to }
        assertEquals(100.0, side(), 0.0); drag(0.26f, 0.12f); val small = side(); assertTrue("pulled in: $small", small in 30.0..75.0); tick(1500); drag(0.12f, 0.30f); val wide = side(); assertTrue("pulled out: $small to $wide", wide > small + 8) }
    @Test fun fingersElsewhere() {
        filmed("hand-streets") { open(Mode.TEACH, "four-streets", depth = 1, seed = 4, look = org.navgurukul.geometry.core.learn.Look()); tap("I can't picture it"); val s = 720 / 10.2f; dragOn("town", steps = 30, hold = false) { center to center + Offset(s * 2, 0f) }; snap(); dragOn("town", steps = 20) { center + Offset(s * 2, 0f) to center + Offset(s * 2, -s * 2) }; snap(); assertTrue(onScreen(), sees("Flag!")) }
        filmed("hand-arm") { val h = open(Mode.TEACH, "arm-swing", depth = 1, seed = 4); roundOn("compass", by = 90.0, from = -90.0); snap(); tap("That is my bet"); go("Move ${if (offers("Move her arm")) "her" else "his"} arm"); dragOn("arm", steps = 16) { Offset(width * 0.5f, height * 0.6f) to Offset(width * 0.02f, height * 0.2f) }; snap(); assertTrue(onScreen(), sees("level")); dragOn("arm", steps = 16) { Offset(width * 0.1f, height * 0.3f) to Offset(width * 0.6f, height * 0.3f) }; assertTrue(onScreen(), sees("lower")); dragOn("arm", steps = 16) { Offset(width * 0.4f, height * 0.3f) to Offset(width * 0.5f, height * 0.8f) }; snap(); assertTrue(onScreen(), sees("own leg")); assertFalse(h.done) }
        filmed("hand-map") { open(Mode.TEACH, "thread-map", depth = 1, seed = 4); dragOn("map", steps = 24) { Offset(width * 0.11f, height * 0.43f) to Offset(width * 0.92f, height * 0.36f) }; snap(); assertTrue(onScreen(), sees("Your way is")); tap("Try it on the globe"); dragOn("globe", steps = 14) { Offset(width * 0.5f, height * 0.9f) to Offset(width * 0.5f, height * 0.1f) }; snap(); assertTrue(onScreen(), sees("12,400 km")) }
        filmed("hand-bricks") { open(Mode.TEACH, "one-brick", depth = 3, seed = 4); roundOn("moon", by = -90.0, from = -20.0) { Offset(width * 0.45f, height * 0.3f) }; snap(); assertTrue(onScreen(), sees("twice")); tap("So one brick is missing", "Brick: Alternate", "Brick: Three corners", "These will drop"); dragOn("loose brick", steps = 14) { center to center - Offset(width * 1.2f, 0f) }; snap(900); assertTrue(onScreen(), sees("Just those two")) }
        filmed("hand-row") { open(Mode.TEACH, "thread-map", depth = 2, seed = 4); dragOn("globe", steps = 20) { Offset(width * 0.5f, height * 0.44f) to Offset(width * 0.5f, height * 0.22f) }; snap(); assertFalse(onScreen(), sees("along the row")); assertTrue(onScreen(), sees("shorter")) } }
    @Test fun thePosterComesHomeAndRests() { filmed("poster") { put { androidx.compose.foundation.layout.Box { G38.Poster(Modifier.matchParentSize()); androidx.compose.foundation.layout.Spacer(Modifier.fillMaxSize()) } }; snap(5000); snap(7500) } }
    @Test fun pullingBeads() { for ((i, f) in Fact.entries.withIndex()) for (g in listOf(Ground.MOON, Ground.TOWN)) { filmed("page-${f.id}-$g") { put { androidx.compose.foundation.layout.Column { val tr = androidx.compose.runtime.remember { Trying(f, g, 12.0) }; val orb = androidx.compose.runtime.remember { Orb(3) }; Page(f, 0f); Window(androidx.compose.ui.Modifier) { Ground(tr, true, orb) }; Place(Airs.pack, "${tr.read.left} ${tr.read.right}") { Cap("Next") { tr.next(true) } } } }; snap(); dragOn("ground", steps = 12) { Offset(width * 0.55f, height * 0.35f) to Offset(width * 0.8f, height * (0.2f + 0.07f * i)) }; snap(); repeat(3) { tap("Next") }; snap() } } }

    // ---------------------------------------------------------------- every wrong idea

    private val mends: Map<String, () -> Unit> = mapOf(
        Bug.TOTAL to { snap(); times(5, "10 m closer"); snap(); times(5, "10 m closer"); snap(); assertTrue(onScreen(), sees("no triangle")); tap("Go on") }, Bug.APART to { mark(50); snap(); tap("Drive on"); snap(); tap("Forward 100", ms = 3000); snap(); tap("What became of the gap?") },
        Bug.FLAT to { mark(140); snap(); tap("Drive on"); snap(); drive(1); tap("Forward 100", ms = 2500); snap(); assertTrue(onScreen(), sees("141 m")); tap("Go on") }, Bug.ROW to { snap(); times(5, "Forward 10"); snap(); tap("Forward 100", ms = 1800); snap(); tap("Now stay on the row"); times(4, "Forward 10"); snap(); tap("Forward 100", ms = 1800); snap(); tap("Go on") },
        Bug.SIZE to { mark(270); snap(); tap("Now pull it"); repeat(3) { tap("Shorter", ms = 900); snap() }; tap("Why is there extra?") }, Bug.CROW to { snap(); arrows("rrruuuu"); snap(); assertTrue(onScreen(), sees("7 blocks")); arrows("uruururr"); snap(); tap("There is no 5"); snap(); tap("Go on") },
        Bug.RING to { snap(); tap("P"); snap(); tap("Walk there"); snap(); arrows("rrruuuu"); snap(); arrows("lluuu"); snap(); assertTrue(onScreen(), sees("2 + 3")); tap("Go on") }, Bug.FALLS to { snap(); repeat(2) { n -> tap("Another drawing", ms = 900); assertFalse("sure after one drawing", offers("It cannot be broken")); repeat(2) { tap("Another drawing", ms = 900) }; snap(); tap("It cannot be broken"); if (n == 0) snap() } })
    @Test fun everyRepairIsPlayed() { assertEquals(Bug.ALL.toSet(), mends.keys); for ((i, b) in Bug.ALL.withIndex()) for (still in listOf(false, true)) { val name = "mend-$b"; val run = { val h = open(Mode.REPAIR, b, suspect = b, seed = 4 + i, still = still); mends.getValue(b)(); assertEquals("nothing is marked before the question", 0, h.answers.size); leave(h); val a = h.answers.single(); assertTrue("$b can show itself again in ${a.family}: ${a.bugAnswers}", b in a.bugAnswers); assertTrue(h.keep!!.words.isNotBlank()) }; if (still) run() else filmed(name, run) }; short() }

    // ---------------------------------------------------------------- questions

    @Test fun everyFamilyIsAskedRightAndWrong() { val r = Random(8); val done = HashSet<String>(); for (f in Make.ALL) repeat(3) { n -> val p = Make.of(r, f, World(), listOf(0.2, 0.4, 0.7)[n]); val short = f.replace(' ', '-')
        filmed("ask-$short-$n-right") { val h = open(Mode.ASK, problem = p, seed = n + 2, still = n == 1); snap(); repeat(if (n == 2) 1 else 0) { tap("Hint"); snap() }; give(p.answer); wait("Go on"); snap(300); val a = h.answers.single(); assertTrue("$f: ${a.given} for ${p.answer}", a.correct); assertEquals(p.answer, a.given); assertEquals(if (n == 2) 1 else 0, a.hints); tap("Go on"); assertTrue(h.done) }
        for ((b, wrong) in p.bugAnswers) { if (n > 0 && !done.add("$f $b")) continue; filmed("ask-$short-$n-$b") { val h = open(Mode.ASK, problem = p, seed = n + 2); give(wrong); wait("Go on"); snap(300); val a = h.answers.single(); assertFalse(a.correct); assertEquals("$b in $f", wrong, a.given); assertEquals(wrong, a.bugAnswers[b]); tap("Go on"); assertTrue(h.done) } } }; short() }
    /** No question gives its answer away, in words or to a screen reader. */
    @Test fun nothingIsToldBeforeItIsAsked() { val r = Random(21); for (f in Make.ALL) repeat(4) { n -> val p = Make.of(r, f, World(), 0.25 * n); open(Mode.ASK, problem = p, seed = n + 1, still = true); val t = onScreen(); val shown = Regex("\\d+").findAll(t.replace(",", "")).map { it.value }.toList(); val said = when (val q = p.task) { is Task.Walk -> null; is Task.Far -> if (p.answer.length > 1) p.answer else null; is Task.Peel -> if (q.want == Task.Want.GAP) p.answer else p.answer.takeIf { it != "${q.gap}" }; is Task.Cover -> p.answer; is Task.Ring -> if (q.dots.isEmpty()) p.answer.takeIf { it.length > 1 } else null; else -> null }; if (said != null) assertFalse("$f says ${p.answer} in: $t", said in shown.filterNot { it in listOf("10") }) } }
    @Test fun hintsRunOut() { val h = open(Mode.ASK, problem = Make.walk(Ground.MOON, listOf(Tile.ON, Tile.RIGHT)), still = true); repeat(3) { tap("Hint") }; assertFalse(offers("Hint")); give("141"); val a = h.answers.single(); assertEquals(3, a.hints); assertEquals("141", a.bugAnswers[Bug.FLAT]); assertFalse(a.correct) }

    // ---------------------------------------------------------------- the game

    /** What the city and the moon show now, read from the screen. */
    private fun load(o: List<Tile>) { for (t in o) tap(t.says, ms = 60) }
    private fun board(): Board { val t = onScreen(); val c = Regex("The crate is ([^\\]]*?) from the start\\.").find(t)?.groupValues?.get(1); val m = Regex("The crate is at ([^.]*)\\.").find(t)!!.groupValues[1]; val post = Post.ALL.first { it.name == m }; val city = c?.let { s -> fun n(w: String) = Regex("(\\d+) (?:to the )?$w").find(s)?.groupValues?.get(1)?.toInt() ?: 0;
        P(n("right") - n("left"), n("up") - n("down")) }; val slots = Regex("Slot (\\d+), empty").findAll(t).count(); return Board(if (sees("smallest")) Orders.shortest(city, post)!!.size else slots, city, post) }
    @Test fun theGameIsWon() { filmed("play-won") { val h = open(Mode.PLAY, level = 0.3, seed = 3); snap(); val b = board(); load(b.answer); snap(); tap("Send", ms = 1000); snap(); wait("Another order"); snap(); assertEquals(true, h.answers.single().correct); assertEquals("both", h.answers.single().given); tap("Another order"); val c = board(); snap(); load(c.answer); tap("Send"); wait("Another order"); assertEquals(2, h.answers.size); tap("Stop here"); assertTrue(h.done); assertTrue(h.keep!!.example, h.keep!!.example.contains(c.answer.words())) }; short() }
    @Test fun theGameIsLost() { filmed("play-lost") { val h = open(Mode.PLAY, level = 0.55, seed = 3); snap(); val b = board(); val bad = Orders.every(b.slots).filter { val (c, m) = b.hits(it); c && !m }.ifEmpty { Orders.every(b.slots).filter { outcome(b, it) == "neither" } }; load(bad[0]); tap("Send"); wait("Slot 1: ${bad[0][0].says}. Tap to take it out"); snap(); assertEquals(outcome(b, bad[0]), h.answers.single().given); assertFalse(h.answers.single().correct); val next = Orders.every(b.slots).filter { outcome(b, it) != "both" && it != bad[0] }.take(2)
        for ((k, o) in next.withIndex()) { times(b.slots, "Slot 1", 40); load(o); tap("Send"); if (k == 0) { wait("Slot 1: ${o[0].says}. Tap to take it out"); snap() } }; until("goes quiet") { tick(300) }; snap(900); wait("Stop here"); snap(); assertTrue(onScreen(), sees(b.answer.words()) || Orders.serving(b.slots, b.city, b.moon).any { sees(it.words()) }); assertEquals("only the first send counts", 1, h.answers.size); tap("Stop here"); assertTrue(h.done); assertNotNull(h.keep) }; short() }
    @Test fun theOtherLevels() { filmed("play-one") { val h = open(Mode.PLAY, level = 0.1, seed = 5); snap(); val b = board(); assertEquals(null, b.city); load(b.answer); tap("Send"); wait("Another order"); snap(); assertTrue(h.answers.single().correct) }
        filmed("play-blank") { val h = open(Mode.PLAY, level = 0.75, seed = 5); snap(); assertTrue(sees("smallest")); val b = board(); load(b.answer); tap("Send"); wait("Another order"); snap(); assertTrue(h.answers.single().correct) }
        filmed("play-ella") { val h = open(Mode.PLAY, level = 0.95, seed = 5); snap(); tap("Crossing (2, −1)", "Post at the back"); snap(); tap("Hand it to Ella", ms = 900); snap(); wait("Stop here"); snap(); assertTrue(onScreen(), sees("Ella needs")); tap("Another order"); val none = (-3..3).flatMap { x -> (-3..3).flatMap { y -> Post.ALL.map { Triple(x, y, it) } } }.first { (x, y, p) -> Orders.shortest(P(x, y), p) == null }; tap("Crossing ${name(P(none.first, none.second))}", "Post at ${none.third.name}", "Hand it to Ella"); snap(); assertTrue(onScreen(), sees("None serves both")); tap("Stop here"); assertTrue(h.done); assertEquals(0, h.answers.size) }; short() }

    /** Two crates at the start need no order at all: Ella is not asked, and does not say that none will do. */
    @Test fun ellaIsNotAskedForNothing() { open(Mode.PLAY, level = 0.95, seed = 5); tap("Crossing (0, 0)", "Post at its start"); assertTrue(onScreen(), sees("already")); assertFalse(offers("Hand it to Ella")); tap("Crossing (0, 1)"); assertTrue(offers("Hand it to Ella"))
        // The crossings are closer together than a fingertip, so the crate goes with the finger until it lifts.
        dragOn("city", steps = 12) { center to center + Offset(height * 0.28f, 0f) }; assertTrue(onScreen(), sees("The crate is 2 to the right from the start")) }
    /** With one rover on the board nothing may speak of two, not even what is kept after a loss. */
    @Test fun oneRoverIsNotTwo() { val h = open(Mode.PLAY, level = 0.1, seed = 5); snap(); val b = board(); assertFalse(onScreen(), sees("both")); val bad = Orders.every(b.slots).filter { outcome(b, it) == "neither" }; for (k in 0 until SENDS) { if (k > 0) times(b.slots, "Slot 1", 40); load(bad[k]); tap("Send"); if (k < SENDS - 1) wait("Slot 1: ${bad[k][0].says}. Tap to take it out") }; until("goes quiet") { tick(300) }; wait("Stop here"); assertFalse(onScreen(), sees("both")); tap("Stop here"); assertTrue(h.done); assertFalse(h.keep!!.words + h.keep!!.example, "both" in h.keep!!.words + h.keep!!.example); assertTrue(h.keep!!.example, b.answer.words() in h.keep!!.example) }

    /** On the moon three walks with two square corners between them come home: the triangle of 270° as an order. */
    @Test fun threeWalksComeHome() { filmed("play-home") { var h = open(Mode.PLAY, level = 0.1, seed = 0); var seed = 0; while (board().moon != Post.HOME) { assertTrue("no such board", ++seed < 40); h = open(Mode.PLAY, level = 0.1, seed = seed) }
        snap(); val b = board(); assertEquals(3, b.slots); assertTrue(onScreen(), sees("back")); load(b.answer); tap("Send"); wait("Another order"); snap(); assertTrue(onScreen(), sees("Home")); assertTrue(h.answers.single().correct); tap("Stop here"); assertTrue(h.done); assertFalse(h.keep!!.words, "two grounds" in h.keep!!.words) } }

    // ---------------------------------------------------------------- the proof

    private fun prove(want: String, name: String, go: (Heard) -> Unit) = filmed(name) { for (s in 1..40) { val h = open(Mode.PROVE, seed = s, depth = 3); if (sees(want)) { snap(); go(h); return@filmed } }; throw AssertionError("never saw $want") }
    @Test fun thirdGroundRightAndWrong() { prove("8 squares", "prove-ground") { h -> give("4"); snap(); for (p in Eight.ring(2)) tap("Square ${name(p)}", ms = 30); snap(); tap("Those are all"); snap(); tap("It never can"); snap(1500); go("Go on"); snap(1500); go("Go on"); snap(1800); go("Finish"); assertTrue(h.done); assertEquals(3, h.answers.size); assertTrue(h.answers.all { it.correct }) }
        prove("8 squares", "prove-ground-no") { h -> give("5"); for (p in Eight.round(2)) tap("Square ${name(p)}", ms = 30); tap("Those are all", "It can save steps"); snap(1500); go("Go on"); snap(1500); go("Go on"); snap(1800); go("Finish"); assertEquals(listOf(Bug.CROW, Bug.RING, Bug.FALLS), h.answers.map { a -> assertFalse(a.correct); a.bugAnswers.entries.first { it.value == a.given }.key }) }; short() }
    @Test fun blownBoxRightAndWrong() { prove("cube of rubber", "prove-box") { h -> tap("Blow it up", ms = 700); snap(); go("Go on"); snap(); for (a in listOf("120", "480", "240")) { give(a); snap() }; repeat(2) { go("Go on"); snap() }; go("Finish"); assertTrue(h.done); assertEquals(listOf(true, true, true), h.answers.map { it.correct }) }
        prove("cube of rubber", "prove-box-no") { h -> tap("Blow it up"); go("Go on"); for (a in listOf("90", "360", "180")) give(a); snap(); repeat(2) { go("Go on"); snap() }; go("Finish"); assertEquals(listOf(null, Bug.TOTAL, Bug.TOTAL), h.answers.map { a -> assertFalse(a.correct); a.bugAnswers.entries.firstOrNull { it.value == a.given }?.key }) }; short() }

    /** Played on where the short phone's openings stop. */
    @Config(qualifiers = SHORT) @Test fun shortPhonePlaysOn() { for (a in G38.info.approaches) for (d in setOf(a.depth.first, a.depth.last)) { film = null; val h = open(Mode.TEACH, a.id, depth = d, still = true); snaps = { fits("${a.id} $d") }; try { walks.getValue(a.id)(h) } finally { snaps = null } } }
}
