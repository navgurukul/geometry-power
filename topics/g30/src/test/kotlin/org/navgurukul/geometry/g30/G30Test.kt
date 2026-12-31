package org.navgurukul.geometry.g30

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
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.bench.Heard
import org.navgurukul.geometry.bench.TopicBench
import org.navgurukul.geometry.bench.dragOn
import org.navgurukul.geometry.bench.offers
import org.navgurukul.geometry.bench.roundOn
import org.navgurukul.geometry.bench.sees
import org.navgurukul.geometry.bench.tapOn
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Mode
import kotlin.random.Random

class G30Test : TopicBench(G30) {
    private var film: String? = null; private var shot = 0
    private fun snap() { film?.let { val n = "film-$it-${"%02d".format(shot++)}"; shoot(n); long(n) } }
    private val tooLong = LinkedHashSet<String>()
    /** Words above the scene that take more lines than a caption may: two for what is said, one for what stands below it. */
    private fun long(where: String, below: Int = 1) { var said = ""; for (n in rule.onAllNodes(SemanticsMatcher("words") { it.config.getOrNull(SemanticsProperties.Text) != null && it.config.getOrNull(SemanticsActions.GetTextLayoutResult) != null }, useUnmergedTree = true).fetchSemanticsNodes()) { if (n.boundsInRoot.top > 260) continue
        val out = ArrayList<TextLayoutResult>(); rule.runOnUiThread { n.config[SemanticsActions.GetTextLayoutResult].action?.invoke(out) }; val t = out.firstOrNull() ?: continue; said += t.layoutInput.text.text + " "; val big = t.layoutInput.style.fontSize.value > 17.5f
        if (t.lineCount > (if (big) 2 else below)) tooLong += "LONG $where: ${t.lineCount} lines: ${t.layoutInput.text.text}" }
        if (Regex("[.?!](?= )").findAll(said).count() > 2 && Regex("Step [0-9]:|[0-9] of [0-9]:").find(said) == null) tooMany += said.trim() }
    /** What says more than two sentences at once. The name of a step in the picture is a label, not a sentence. */
    private val tooMany = LinkedHashSet<String>()
    private fun short() { tooMany.forEach { println("MANY $it") }; assertTrue(tooMany.joinToString("\n"), tooMany.isEmpty()); tooLong.forEach { println(it) }; assertTrue(tooLong.joinToString("\n"), tooLong.isEmpty()) }
    private fun filmed(name: String, go: () -> Unit) { film = name; shot = 0; try { go() } finally { film = null } }
    private fun tap(vararg names: String, ms: Long = 400) { for (n in names) tapOn(n, ms = ms) }
    private fun desk(x: Float, y: Float, tag: String = "desk") { rule.onNodeWithTag(tag).performTouchInput { click(Offset(width * x, height * y)) }; tick(300) }
    /** Marks that can be tapped now, by letter, with where they are on the screen. */
    private fun marks(kind: String = "Mark "): Map<String, Offset> = rule.onAllNodes(SemanticsMatcher("is a mark") { n -> n.config.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull()?.startsWith(kind) == true }).fetchSemanticsNodes().associate { it.config[SemanticsProperties.ContentDescription].first().removePrefix(kind) to it.boundsInRoot.center }
    /** The crossing as far from [a] as from [b] that lies farthest from [from]. */
    private fun fair(from: String, a: String, b: String): String { val m = marks(); val o = m.getValue(from); return m.filter { (n, p) -> n !in setOf(from, a, b) && kotlin.math.abs((p - m.getValue(a)).getDistance() - (p - m.getValue(b)).getDistance()) < 3 }.maxBy { (it.value - o).getDistance() }.key }
    /** Swing one opening from two marks, taken from one to the other. */
    private fun twoSwings(a: String, b: String) { tap("Mark $a", "Mark $b", "Swing", "Mark $b", "Swing") }
    /** Two crossings as far from [a] as from [b], the farthest apart. */
    private fun fairPair(a: String, b: String): Pair<String, String> { val m = marks(); val on = m.filter { (n, p) -> n != a && n != b && kotlin.math.abs((p - m.getValue(a)).getDistance() - (p - m.getValue(b)).getDistance()) < 3 }; val x = on.keys.maxBy { n -> on.values.maxOf { (it - on.getValue(n)).getDistance() } }; return x to on.maxBy { (it.value - on.getValue(x)).getDistance() }.key }
    private fun halve(a: String, b: String) { twoSwings(a, b); val (x, y) = fairPair(a, b); tap("Lath", "Mark $x", "Mark $y") }
    private fun halveCorner() { tap("Mark O", "Mark X", "Swing"); var s = "X"; if ("P" !in marks()) { tap("Take back", "New opening", "Mark O", "Mark Y", "Swing"); s = "Y" }; tap("New opening"); twoSwings("P", s); val r = fair("O", "P", s); tap("Lath", "Mark O", "Mark $r") }
    /** P on the line or off it: an opening that surely cuts the line twice, then two fair marks. */
    private fun squareOn() { var end = "A"; tap("Mark P", "Mark A", "Swing"); if ("C" !in marks()) { end = "B"; tap("Take back", "New opening", "Mark P", "Mark B", "Swing") }; assertTrue("cuts AB: ${marks().keys}", "C" in marks()); tap("New opening"); twoSwings("C", end); val far = fair("P", "C", end); tap("Lath", "Mark P", "Mark $far") }
    /** Answers whatever question stands at the end of a way in, honestly or not, and leaves. */
    private fun leave(h: Heard) { val n = h.answers.size; repeat(30) { if (h.done) { assertEquals("one answer at the end", n + 1, h.answers.size); return }; val b = listOf("Back to the wall", "Finish", "Swing it", "Swing both", "Not in every one", "These sides", "These corners", "Twice", "Next step", "Lath halfway", "No other dot").firstOrNull { offers(it) } ?: listOf("Side ", "Corner ").first { sees(it) }; tapOn(b, ms = 900); if (it < 2 || h.answers.size > n) snap() }; throw AssertionError("Never finished. On screen: ${onScreen()}") }

    override val walks: Map<String, (Heard) -> Unit> = mapOf(
        "every-window" to { h -> snap(); when (h.depth) {
            1 -> { desk(0.45f, 0.3f); snap(); tap("Open the shutters", ms = 3200); snap(); tap("Take the compass"); snap(); tap("Mark A", "Mark B"); snap(); tap("Swing"); snap(); tap("Mark B", "Swing"); snap(); tap("Open the shutters", ms = 3200); snap(); assertTrue(sees("AB = BC = CA")); tap("Go on"); leave(h) }
            2 -> { tap("Path 1"); snap(); tap("Try it"); repeat(5) { if (!offers("Now closer")) tap("Wider") }; snap(); tap("Now closer"); repeat(8) { if (!offers("Lay the lath")) tap("Closer") }; snap(); tap("Lay the lath"); snap(); tap("Fold the paper", ms = 900); snap(); tick(1200); snap(); tap("Unfold it"); repeat(4) { if (!offers("My turn")) tap("Wider") }; snap(); tap("My turn"); snap(); halve("A", "B"); snap(); tap("Open the shutters", ms = 3000); snap(); tap("Go on"); leave(h) }
            else -> { halveCorner(); snap(); tap("Open the shutters", ms = 3000); snap(); tap("Fold it", ms = 1700); snap(); tap("One more job"); snap(); squareOn(); snap(); tap("Open the shutters", ms = 3000); snap(); tap("Go on"); leave(h) } } },
        "pinholes" to { h -> snap(); val pins = listOf("A", "B", "C", "D", "E", "F"); repeat(4) { i -> for (p in pins) { tap("Pinhole $p"); if (i == 0) snap(); tap("Swing", ms = 1200); if (i == 0) snap(); if (offers("Another hole")) tap("Another hole") else break }; if (offers("Next arc")) tap("Next arc") }; snap(); tap("Go on"); if (h.depth > 1) { snap(); for (a in 1..4) for (b in a + 1..4) if (sees("Which two")) { tap("Arc $a", "Arc $b", "Lay them together"); if (!offers("Go on")) tap("Pick others") else snap() }; tap("Go on") }; leave(h) },
        "dark-window" to { h -> tick(2500); snap(); val corner = h.depth > 2; tap("Step 1"); snap(); tap("Step 3", "This step"); snap(); tap(if (corner) "Step 1" else "Step 2"); snap(); tap("This step"); snap(); tap("Do it better"); snap(); if (corner) halveCorner() else { tap("Mark A", "Mark B", "Mark B", "Swing"); val (x, y) = fairPair("A", "B"); tap("Lath", "Mark $x", "Mark $y") }; snap(); tap("Open the shutters", ms = 3000); snap(); tap("Go on"); leave(h) },
        "light-table" to { h -> snap(); if (h.still) { tap("Not now"); snap(); repeat(2) { tap("A bit further") }; snap(); repeat(5) { if (!offers("Open it, and swing")) tap("A bit further") }; snap(); tap("Open it, and swing", ms = 2000); snap(); tap("Go on") }
            else { tap("Yes, here"); snap(); tap("Hold when copied"); snap(); repeat(3) { if (offers("Hold when done")) { tap("Hold when done"); snap() } }; tick(900); tap("Nearly"); snap(); tap("Place 2 on the line"); snap(); tap("Go on") }; leave(h) },
        "rusted" to { h -> snap(); tap("Mark A", "Swing", "Mark B", "Swing"); snap(); assertTrue(onScreen(), sees("never")); tap("Mark C", "Swing", "Mark D", "Swing"); snap(); val (x, y) = fairPair("C", "D"); tap("Lath", "Mark $x", "Mark $y"); snap(); tap("Fold it", ms = 2000); snap(); tap("A longer gap"); snap(); tap("1 step", "Walk in", ms = 2600); snap(); assertFalse(onScreen(), offers("Go on")); repeat(3) { if (offers("One more step")) { tap("One more step", ms = 3600); snap() } }; tap("Go on"); leave(h) },
        "arcs-pay" to { h -> snap(); if (h.depth > 3) { tap("The arc from P"); snap(); tap("OP = PR", "OP = OQ", "OR = OR", "These three"); snap(); tap("OP = PR", "PR = QR", "These three", ms = 1200) } else { tap("The arc from O"); snap(); tap("The arc from Q", "The arc from P"); snap(); tap("The side OR"); snap(); tap("Corner OPR"); snap(); tap("Corner QOR", ms = 1200) }; snap(); tap("Now invent"); snap(); squareOn(); snap(); tap("Open the shutters", ms = 3000); snap(); tap("Go on"); leave(h) })

    @Test fun filmWays() { for (a in G30.info.approaches) for (d in a.depth) { val h = open(Mode.TEACH, a.id, depth = d); filmed("${a.id}-$d") { walks.getValue(a.id)(h) }; assertTrue(h.done) }; filmed("light-table-strip") { walks.getValue("light-table")(open(Mode.TEACH, "light-table", depth = 1).also { it.still = true }) }; short() }
    /** With letters a third larger, what is said still takes two lines at the first look, and what stands below it two at most. */
    @Test fun largeLetters() { font = 1.3f; for (a in G30.info.approaches) for (d in a.depth) { open(Mode.TEACH, a.id, depth = d); long("${a.id} $d", 2) }; for (b in Bug.ALL) { open(Mode.REPAIR, b); long(b, 2) }; for (l in listOf(0.0, 0.2, 0.5, 0.9)) { open(Mode.PLAY, level = l); long("game $l", 2) }; for (d in listOf(2, 3)) for (s in 1..5) { open(Mode.PROVE, depth = d, seed = s); long("prove $d $s", 2) }
        for ((i, f) in Make.ALL.withIndex()) for (d in 1..3) { open(Mode.ASK, problem = Make.of(Random(i + 9 * d), f, World(), 0.3 * d), depth = d); long("$f $d", 2) }; short() }
    @Test fun lookAsk() { for ((i, f) in Make.ALL.withIndex()) for (s in 1..2) { val q = Make.of(Random(s * 10 + i), f, World(), 0.3 * s); open(Mode.ASK, problem = q, seed = s); shoot("x-$f-$s") } }

    // ------------------------------------------------------------------ what is left out above: repairs, questions, the game, proof, real fingers

    /** Pulls or taps through the scene that breaks one wrong rule, up to the question at its end. */
    private fun mend(bug: String) { when (bug) {
        Bug.EYE -> { assertFalse(offers("Go on") && sees("moved with")); tap("Move B"); snap(); repeat(3) { if (!sees("moved with")) tap("Move B") } }
        Bug.CROSS -> { repeat(7) { if (!sees("only one")) tap("Swing on"); if (it == 1) snap() } }
        Bug.ENDS -> repeat(9) { if (offers("Slide the pin in")) tap("Slide the pin in"); if (it == 0) snap() }
        Bug.FAR -> { repeat(8) { if (offers("Pull X out")) tap("Pull X out") }; snap(); tap("Yes"); assertTrue(sees("point")); snap() }
        Bug.HALVERS -> { tap("Swing from T", ms = 1900); snap(); tap("Move T"); snap(); repeat(9) { if (offers("Pull T in")) tap("Pull T in") } }
        Bug.MEET -> { repeat(9) { if (sees("Make them")) tap("Closer") }; snap(); repeat(9) { if (offers("Wider")) tap("Wider") } }
        Bug.CHANGE -> { repeat(9) { if (offers("Closer")) tap("Closer") } }
        else -> { tap("Closer"); assertFalse("too like the first", offers("Mark it")); tap("Closer"); tap("Mark it"); snap(); tap("Closer"); assertFalse(offers("Mark it")); tap("Closer"); tap("Mark it") } }
        snap(); tap("Go on") }
    @Test fun repairs() { for (bug in Bug.ALL) for (still in listOf(false, true)) { val h = open(Mode.REPAIR, bug, still = still); if (still) film = null; val go = { snap(); mend(bug); assertEquals(0, h.answers.size); leave(h) }; if (still) go() else filmed("mend-$bug", go); assertTrue(bug, h.done); assertNotNull(h.keep)
            val e = h.answers.single(); assertTrue("$bug shows itself in ${e.family}: ${e.bugAnswers}", bug in e.bugAnswers); assertTrue(e.bugAnswers.values.none { it == e.rightAnswer }) }; short() }

    private fun set(steps: List<Step>, name: (String) -> String, fresh: Boolean = true) { for (s in steps) when (s) { is Swing -> { val o = s.by as Taken; if (!fresh && offers("New opening")) tap("New opening"); if (offers("New opening")) tap("New opening"); if (offers("Compass")) tap("Compass"); tap("Mark ${name(o.a)}", "Mark ${name(o.b)}"); if (o.a != s.pin) tap("Mark ${name(s.pin)}"); tap("Swing") }
        is Lath -> tap("Lath", "Mark ${name(s.a)}", "Mark ${name(s.b)}"); else -> error("$s") } }
    /** Answers [q] as somebody who knows, or as somebody who does not. */
    private fun answer(q: Q, right: Boolean) { when (val t = q.task) {
        is Task.Arc -> { if (right) for (n in q.answer.split(" ") - "C") tap("Dot $n") else tap("No other dot"); snap(); tap("Swing it", ms = 2400) }
        is Task.Walk -> { val x = q.answer.toInt(); tap("Tick ${if (right) x else x - 1}"); snap(); tap("Walk it", ms = 420L * (t.n + t.m) + 500) }
        is Task.Meet -> { val ways = listOf("Never", "Once", "Twice"); tap(ways[if (right) q.answer.toInt() else (q.answer.toInt() + 1) % 3], ms = 1700) }
        is Task.Cut -> { val x = mapOf(Q.MID to "Lath halfway", Q.NEAR_A to "Lath nearer A", Q.NEAR_B to "Lath nearer B"); tap(if (right) x.getValue(q.answer) else if (q.answer == Q.MID) "Lath nearer A" else "Lath halfway"); snap(); tap("Swing both", ms = 1700) }
        is Task.Holds -> { if (t.pages.size > 1) assertFalse("before every step was seen", offers("In every window")); repeat(8) { if (!offers("In every window")) tap("Next step") }; snap(); tap(if ((q.answer == Q.YES) == right) "In every window" else "Not in every one", ms = 2800) }
        is Task.Make -> { if (right) when (t.goal) { Goal.SIDES -> twoSwings("A", "B"); Goal.HALF -> halve("A", "B"); Goal.CORNER -> halveCorner(); else -> squareOn() } else when (t.goal) { Goal.SIDES -> { tap("Dot"); desk(0.5f, 0.3f) }; Goal.CORNER -> { twoSwings("X", "Y"); val r = fair("O", "X", "Y"); tap("Lath", "Mark O", "Mark $r") }; Goal.HALF -> { tap("Dot"); desk(0.42f, 0.4f); tap("Lath", "Mark A", "Mark ${(marks().keys - setOf("A", "B")).first()}") }; else -> { twoSwings("A", "P"); val m = marks(); val far = m.keys.filter { it !in setOf("A", "B", "P") }.maxBy { (m.getValue(it) - m.getValue("P")).getDistance() }; tap("Lath", "Mark P", "Mark $far") } }
            snap(); tap("Open the shutters", ms = 2900) }
        is Task.Miss -> { val names = Desk(t.window, t.letters, t.steps.take(t.hidden), only = used(t.steps)).called; val s = t.steps[t.hidden] as Swing; val o = s.by as Taken; if (right) set(listOf(s), { names[it] ?: it }) else { val m = t.window.marks.keys.toList(); val (a, b) = m.flatMap { x -> m.map { x to it } }.first { (x, y) -> x != y && setOf(x, y) != setOf(o.a, o.b) || m.size < 3 && x != y }; val pin = if (m.size < 3) m.first { it != s.pin } else m.first { it != s.pin }; set(listOf(Swing(pin, taken(a, b))), { it }) }; snap(); tap("Open the shutters", ms = 2900) }
        is Task.Facts -> { val kind = if (t.like.length == 2) "Side" else "Corner"; if (right) for (x in q.answer.split(" ")) tap("$kind $x") else tap("$kind ${(t.among - q.answer.split(" ").toSet()).firstOrNull() ?: q.answer.split(" ").first()}"); snap(); tap(if (kind == "Side") "These sides" else "These corners", ms = 1100) } }
        snap() }
    @Test fun asks() { for ((i, f) in Make.ALL.withIndex()) for ((k, right) in listOf(true, false, true, false).withIndex()) { val q = Make.of(Random(31 * i + k + 2), f, World(), if (k > 1) 0.8 else 0.2); val h = open(Mode.ASK, problem = q, depth = 1 + (k + i) % 4, seed = k + 1); filmed("ask-$f-$k") { snap(); answer(q, right) }
            val e = h.answers.single(); assertEquals("$f, ${q.answer}, said ${e.given}", right, e.correct); assertEquals(f, e.family); assertEquals(q.answer, e.rightAnswer); assertEquals(e.correct, e.given == e.rightAnswer); assertTrue("stage of $f", e.toString().contains("stage=${q.stage}"))
            if (offers("Show me one way")) { assertFalse(right); tap("Show me one way", ms = 2900); shoot("film-ask-$f-$k-way") }; assertFalse(h.done); tap("Finish".takeIf { offers(it) } ?: "Go on"); assertTrue(h.done); assertEquals(1, h.answers.size) }; short() }

    @Test fun game() { val b = Boards.FIRST; val h = open(Mode.PLAY, level = 0.2); val lure = Boards.all(b, 2, 1).first { Boards.hit(b, it) == null && it.all { s -> s is Swing } }; filmed("game") { snap(); assertFalse(offers("Next wall")); set(lure, { it }); snap(); tap("Try every window", ms = 3300); snap(); assertTrue(onScreen(), sees("window 1 only"))
            val e = h.answers.single(); assertFalse(e.correct); assertEquals(Make.MISS, e.family); assertEquals(e.given, e.bugAnswers[Bug.EYE]); tap("Change it"); tap("Take back", "Take back"); if (offers("Compass")) tap("Compass"); tap("Window 2"); snap(); tap("Back to window 1"); set(b.key, { it }); snap(); tap("Try every window", ms = 3300); snap(); assertTrue(onScreen(), sees("every")); assertEquals("only the first try is told", 1, h.answers.size)
            tap("Enough for now"); assertTrue(h.done); assertEquals(Boards.code(b.key), h.keep!!.symbols) }
        val g = open(Mode.PLAY, level = 0.2, seed = 3); set(b.key, { it }); tap("Try every window", ms = 3300); assertTrue(g.answers.single().correct); filmed("game-on") { tap("Next wall"); snap(); assertTrue(sees("cross on the")) }
        for (l in listOf(0.0, 0.45, 0.65, 0.9)) { open(Mode.PLAY, level = l); shoot("film-game-level-$l"); long("game $l") }; short() }

    @Test fun proofs() { val seen = HashSet<String>(); for (d in listOf(2, 3)) for (s in 1..40) { if (seen.containsAll(listOf("lath-true", "lath-false", "pond-true", "pond-false", "words-true"))) break; val h = open(Mode.PROVE, depth = d, seed = s); val kind = if (sees("The lath is lost")) "lath" else if (sees("Swing the ropes")) "pond" else "words"; val right = "$kind-true" !in seen; if (!seen.add("$kind-$right")) continue
            filmed("prove-$kind-$right") { snap(); assertFalse("no hint here", offers("A hint")); when (kind) {
                "lath" -> { if (right) { tap("Mark A", "Mark B", "Mark B", "Swing"); tap("Mark A", "Swing"); walkRound() } else { tap("Mark A", "Mark B", "Mark B", "Swing", "Mark A", "Swing") }; snap(); val m = marks(); val goal = m.getValue("B") * 2f - m.getValue("A"); tap("I have it"); snap(); val near = (m.keys - setOf("A", "B")).minBy { (m.getValue(it) - goal).getDistance() }; val far = (m.keys - setOf("A", "B")).maxBy { (m.getValue(it) - goal).getDistance() }; tap("Mark ${if (right) near else far}", ms = 900); if (!right) { snap(); tap("Show me one way") } }
                "pond" -> { val p = PONDS.first { sees("${it.d} metres apart") }; tap(if (right) "${p.right}\u00A0m" else "None of them"); snap(); tap("Swing the ropes", ms = 2600) }
                else -> { assertTrue(onScreen(), sees("cm long")); tap("Lath halfway"); tap("Swing both", ms = 1700) } }
                snap() }
            val e = h.answers.single(); if (kind != "words") assertEquals("$kind: ${e.given}", right, e.correct); tap("Finish"); assertTrue(h.done) }; assertTrue("$seen", seen.containsAll(listOf("lath-true", "lath-false", "pond-true", "pond-false", "words-true"))); short() }
    /** From two rings with one opening round A and B, on round B until the mark straight beyond it. */
    private fun walkRound() { repeat(4) { val m = marks(); val a = m.getValue("A"); val b = m.getValue("B"); val r = (a - b).getDistance(); val goal = b * 2f - a; val on = m.filter { (n, p) -> n != "A" && n != "B" && kotlin.math.abs((p - b).getDistance() - r) < 3 }; val best = on.minBy { (it.value - goal).getDistance() }; if ((best.value - goal).getDistance() < 3) return; tap("Mark ${best.key}", "Swing") } }

    @Test fun fingers() { var h = open(Mode.ASK, problem = Q(Make.MAKE, 0.4, Q.EVERY, mapOf(Bug.EYE to Q.say(Bug.EYE)), Task.Make(Goal.SIDES, Make.gap(130.0)), 3, 5)); val origin = rule.onNodeWithTag("desk").fetchSemanticsNode().positionInRoot; val m = marks(); val a = m.getValue("A") - origin; val b = m.getValue("B") - origin
        dragOn("desk") { a to b }; assertTrue(onScreen(), sees("The compass holds AB")); val deg = -Math.toDegrees(kotlin.math.atan2((b - a).y.toDouble(), (b - a).x.toDouble())); roundOn("desk", by = 120.0, from = deg, r = (b - a).getDistance()) { a }; assertTrue(onScreen(), sees("1 stroke")); assertEquals(0, h.answers.size)
        h = open(Mode.REPAIR, Bug.CROSS); val t = rule.onNodeWithTag("hands").fetchSemanticsNode().positionInRoot; val pencil = marks("The pencil").values.single() - t; assertTrue(sees("Swing on")); dragOn("hands") { pencil to pencil + Offset(0f, 90f) }; shoot("film-finger-round")
        h = open(Mode.REPAIR, Bug.EYE); val hand = rule.onNodeWithTag("hands").fetchSemanticsNode().positionInRoot; val mb = marks("Mark B").values.single() - hand; dragOn("hands") { mb to mb + Offset(-20f, 110f) }; assertTrue(onScreen(), offers("Go on")); shoot("film-finger-eye")
        h = open(Mode.TEACH, "every-window", depth = 2); tap("Path 1", "Try it"); shoot("film-finger-twins"); val tw = rule.onNodeWithTag("twins").fetchSemanticsNode().positionInRoot; val pen = marks("The pencils").values.single() - tw; val before = onScreen(); dragOn("twins") { pen to pen + Offset(0f, -120f) }; assertTrue(before != onScreen() || offers("Now closer")) }
    @Test fun lookWalk() { for ((i, life) in listOf(Life.TRAVEL, Life.FARM, Life.BUILD, Life.SCIENCE, Life.SPORT).withIndex()) { val q = Make.walk(Random(i + 2), 3, i % 2, World(mapOf(life to 60.0))); open(Mode.ASK, problem = q); assertFalse(offers("Walk it")); tap("Tick ${q.answer.toInt() + (if (i == 3) 1 else 0)}"); shoot("film-walk-$i"); tap("Walk it", ms = 3000); shoot("film-walk-$i-over") }; open(Mode.PLAY, level = 0.4); shoot("film-game-tall") }
    /** Two walls won, and the learner may hide the gold: the phone then finds the shorter way that is there. */
    @Test fun myOwnGold() { val h = open(Mode.PLAY, level = 0.2, seed = 5); set(Boards.FIRST.key, { it }); tap("Try every window", ms = 3300); assertFalse(offers("Hide my own gold")); tap("Next wall"); twoSwings("A", "B"); val (x, y) = fairPair("A", "B"); tap("Lath", "Mark $x", "Mark $y", "Mark A", "Mark B"); assertTrue(onScreen(), offers("Try every window")); tap("Try every window", ms = 3300); assertTrue(onScreen(), offers("Hide my own gold")); assertEquals(2, h.answers.size)
        filmed("hide") { tap("Hide my own gold"); snap(); tap("Lath", "Mark A", "Mark C", "Compass"); twoSwings("A", "B"); val on = fairPair("A", "B").first; snap(); assertFalse(offers("Hide it")); assertEquals("every letter to choose is on the paper", marks("Hide it on ").keys, marks().keys - setOf("A", "B", "C") intersect marks("Hide it on ").keys); tap(if (offers("Hide it on $on")) "Hide it on $on" else marks("Hide it on ").keys.first().let { "Hide it on $it" }); tap("Hide it"); repeat(60) { if (!offers("Back to the walls")) { Thread.sleep(100); tick(100) } }; snap(); assertTrue(onScreen(), sees("The phone")) }
        tap("Back to the walls"); assertTrue(sees("cross on the")); assertFalse(h.done); assertEquals(2, h.answers.size); short() }
}
