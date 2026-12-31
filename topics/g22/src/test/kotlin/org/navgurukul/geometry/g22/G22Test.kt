package org.navgurukul.geometry.g22

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onFirst
import org.navgurukul.geometry.bench.roundOn
import org.navgurukul.geometry.core.geo.P
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.bench.Heard
import org.navgurukul.geometry.bench.TopicBench
import org.navgurukul.geometry.bench.dragOn
import org.navgurukul.geometry.bench.offers
import org.navgurukul.geometry.bench.sees
import org.navgurukul.geometry.bench.tapOn
import org.navgurukul.geometry.bench.type
import org.navgurukul.geometry.kit.Mode
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import kotlin.math.abs
import kotlin.math.sqrt

class G22Test : TopicBench(G22) {
    private fun says(tag: String) = rule.onNodeWithTag(tag).fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString() ?: ""
    private fun must(text: String) = assertTrue("'$text' is not there. On screen: ${onScreen()}", sees(text))
    private fun press(name: String, n: Int) = repeat(n) { tapOn(name, ms = 20) }
    private fun until(name: String, text: String) { var n = 0; while (!sees(text) && n++ < 60) tapOn(name, ms = 20); must(text) }
    private fun number(t: String) { for (c in t) if (c == '√') tapOn("root", ms = 60) else type("$c"); tapOn("Done", ms = 2600) }
    /** Pours and looks at what came of it. */
    private fun pour(text: String) { tapOn("Pour", ms = 3200); must(text) }
    private fun block(text: String, next: String) { tapOn("Put the block in", ms = 1000); must(text); shot("block"); tapOn(next, ms = 900) }
    private var shots = 0; private var name = ""; private var on = false
    /** A picture of this step, only for the plain play-through. */
    private fun shot(what: String) { if (on) shoot("walk-$name-${"%02d".format(++shots)}-$what".replace(" ", "")) }
    private fun begin(h: Heard, way: String) { on = !h.still; name = "$way-d${h.depth}"; shots = 0 }

    override val walks: Map<String, (Heard) -> Unit> = mapOf(
        "third-tray" to { h -> begin(h, "tray"); when (h.depth) {
            1 -> { pour("ran over"); shot("over"); press("Wider", 44); assertFalse("wider than both in a row", offers("Wider")); pour("flat"); shot("flat"); press("Narrower", 20); pour("block"); shot("full"); block("Click", "Was it luck?"); press("Wider", 16); pour("block"); block("again", "Use the block"); shot("tool"); press("Wider", 10); shot("snug"); pour("first try"); shot("tooldone"); tapOn("Go on", ms = 2000); bare(); }
            else -> if (h.depth == 2) Unit else { tick(2600); repeat(3) { must("hidden"); shot("cloth$it"); val end = if (sees("It ran over")) "Narrower" else if (sees("It is just full")) "Square" else { must("Part stays bare"); "Wider" }; tapOn(end, ms = 1800); must(if (end == "Square") "The block fits" else "The corner is".lowercase().drop(4)); shot("lifted$it"); tapOn(if (it < 2) "Next" else "Go on", ms = 2600) }; assertEquals(3, h.answers.count { it.correct }); ask("Square"); tapOn("Go on", ms = 2000); bare() } } },
        "same-light" to { h -> begin(h, "light"); if (h.depth == 2) { tapOn("Less"); shot("start"); tapOn("Shutter two"); must("in the way"); tapOn("Shutter one", ms = 900); shot("one"); tapOn("Shutter two", ms = 900); tapOn("Shutter three", ms = 900); must("the 'same' light".replace("'", "").replace("the ", "")); shot("two squares"); tapOn("Count it"); shot("count"); number("49"); must("3 rows of 3"); shot("counted"); tapOn("Slide them back"); tapOn("Shutter one"); must("in the way"); tapOn("Shutter three", ms = 900); tapOn("Shutter two", ms = 900); tapOn("Shutter one", ms = 900); shot("back"); tapOn("Done") }
            else { shot("start"); tapOn("Slide them", ms = 1800); shot("slid"); press("Hinge right", 2); shot("hinge"); tapOn("Slide back", ms = 1800); tapOn("For every one?"); shot("sharp"); tapOn("Left sharp corner", ms = 1000); tapOn("Right sharp corner", ms = 1000); shot("both"); number("90"); shot("ninety"); tapOn("Go on", ms = 900); shot("letters"); tapOn("2ab", ms = 2400); shot("letters done"); tapOn("Go on") } },
        "cut-corner" to { h -> begin(h, "across"); if (h.depth == 1) { tapOn("Run it for me", ms = 2600) }; must("straight across"); assertFalse("a guess before a mark", offers("Mark it")); mark(420); shot("mark"); tapOn("Mark it"); must("Now run it"); tapOn("Run it for me", ms = 2600); must("400"); shot("ran"); tapOn("Go on", ms = 900); if (h.depth == 1) { mark(360); tapOn("Mark it"); tapOn("Run it for me", ms = 2600); must("283"); shot("square"); tapOn("Go on", ms = 900) }
            shot("patches"); tapOn("The edge of 3 patches", ms = 1400); tapOn("The edge of 4 patches", ms = 2000); shot("laid"); number("25"); tick(1200); shot("five"); tapOn("Go on", ms = 900); if (h.depth == 2) { shot("ask"); number("7"); shot("asked"); tapOn("Go on") } },
        "move-block" to { h -> begin(h, "block"); fun one() { must("between"); tapOn("The far end of the 6"); must("another corner"); tapOn("The corner between the sticks"); shot("between"); if (h.depth == 2) tapOn("Longer") else number("16"); until("Open the hinge", "Add"); shot("between done"); tapOn("Go on", ms = 900) }
            fun two() { tapOn("The far end of the 6"); if (h.depth == 2) tapOn("Longer") else number("√136"); shot("end of 6"); until("Close the hinge", "Take away"); shot("end of 6 done"); tapOn("Go on", ms = 900) }
            if (h.depth == 2) { one(); two() } else { two(); one() }; tapOn("The far end of the 10"); tapOn("Yes"); press("Open the hinge", 8); until("Close the hinge", "Never"); shot("never"); tapOn("Go on", ms = 900); shot("ask"); number("3"); shot("asked"); tapOn("Go on") },
        "twelve-knots" to { h -> begin(h, "rope"); fun move(peg: Int, to: Int) { tapOn("Peg $peg, on"); tapOn("Knot ${to + 1}", ms = 60) }; fun pull() = tapOn("Pull tight", ms = 1600)
            if (h.depth == 2) { shot("loose"); pull(); must("flat"); shot("flat"); move(3, 7); pull(); must("stands open"); shot("345"); move(2, 2); shot("moved"); pull(); shot("255"); move(2, 4); move(3, 8); pull(); must("three"); shot("all"); tapOn("Go on", ms = 900); shot("which"); tapOn("The rope 4, 4, 4"); must("narrower"); shot("not"); tapOn("The rope 3, 4, 5"); shot("click"); tapOn("Go on", ms = 900) }
            else { shot("loose"); pull(); tapOn("Try the block"); must("stopped"); shot("stopped"); move(2, 3); move(3, 7); pull(); tapOn("Try the block"); must("Click"); shot("click"); tapOn("Go on", ms = 900); val n = Regex("This rope has (\\d+)").find(words())!!.groupValues[1].toInt(); val (a, b, _) = Rope.works(40).getValue(n)[0]; move(2, a); move(3, a + b); shot("long"); pull(); tapOn("Try the block"); must("Click"); shot("long click"); tapOn("Go on", ms = 900) }
            ask("They cannot close"); shot("asked"); tapOn("Go on") },
        "grow-shell" to { h -> begin(h, "shell"); if (h.depth == 2) { shot("start"); until("Open the edge", "Click"); tick(600); shot("three"); tapOn("Next edge", ms = 700); shot("next"); until("Close the edge", "Click"); tick(1000); must("whole"); shot("two"); tapOn("Grow the shell"); shot("bet"); assertTrue(h.answers.isEmpty()); tapOn("√6"); assertEquals("a bet on √6 is half of 6", "6", h.answers.single().bugAnswers[Bug.HALF]); assertFalse(h.answers[0].correct); press("Grow one triangle", 5); tick(600); shot("growing"); press("Grow one triangle", 8); tick(600); shot("grown"); tapOn("Measure a rib"); tapOn("Rib 6", ms = 900); must("about 2.4"); shot("six"); tapOn("Rib 9", ms = 900); shot("nine"); tapOn("Go on"); shot("ask"); number("3"); shot("asked"); tapOn("Go on") }
            else { shot("start"); tapOn("Rib 6", ms = 900); must("rib 6"); shot("six"); tapOn("Rib 9", ms = 900); assertEquals("only the first tap is an answer", listOf("6"), h.answers.map { it.given }); must("3 × 3"); shot("nine"); tapOn("Go on"); shot("tenth"); number("3.5"); shot("tenth done"); tapOn("Go on"); shot("last"); tapOn("Yes, there is", ms = 1500); must("on top of"); shot("last done"); tapOn("Done") } })
    private fun bare() { shot("bare"); tapOn("First side", ms = 900); must("small tray stood there"); shot("bare wrong"); tapOn("Third side", ms = 900); shot("bare right"); tapOn("Done") }
    private fun ask(choice: String) { shot("ask"); tapOn(choice, ms = 2400) }
    /** Puts the mark on the strip, by finger. */
    private fun mark(to: Int) { dragOn("glass") { val x0 = 22 * density; val per = (width - 44 * density) / 600f; val y = height - 94 * density; Offset(x0, y) to Offset(x0 + to * per, y) }; assertTrue("the mark went to ${says("glass")}", Regex("mark is at (\\d+)").find(says("glass"))!!.groupValues[1].toInt().let { abs(it - to) <= 5 }) }

    /** The second depth of the trays: a bet, the ruler that never lands, and the name of the width. */
    @Test fun n_trayBetAndRuler() { for (still in listOf(false, true)) { val h = open(Mode.TEACH, "third-tray", depth = 2, still = still); begin(h, "tray"); shot("bet"); number("5"); tick(2600); assertEquals(Bug.ADD, h.answers[0].let { a -> a.bugAnswers.entries.first { it.value == a.given }.key }); must("room for 12"); shot("bare"); press("Narrower", 14); pour("block"); block("Click", "How wide is it?")
        repeat(3) { near(); shot("ruler$it"); tapOn("Look closer", ms = 900) }; near(); must("never"); shot("ruler end"); tapOn("Go on", ms = 2000); bare(); assertTrue(h.done); assertTrue(h.keep!!.symbols.isNotEmpty()) } }
    private fun near() { var n = 0; while (!offers("Look closer") && !offers("Go on") && n++ < 14) { val at = Regex("pointer is at ([\\d.]+)").find(says("ruler"))!!.groupValues[1].toDouble(); tapOn(if (at > sqrt(13.0)) "One mark back" else "One mark on", ms = 60) }; assertTrue("never came near. ${says("ruler")}", n < 14) }

    /** The finger does it all: the rim is pulled, the block is carried, the shutters slide, the light runs. */
    @Test fun n_byFinger() { val h = open(Mode.TEACH, "third-tray", depth = 1); val was = says("counter"); dragOn("counter", hold = true) { Offset(width * 0.62f, height * 0.4f) to Offset(width * 0.72f, height * 0.4f) }; shoot("finger-pull"); assertTrue("the rim did not follow: $was", says("counter") != was); rule.onRoot().performTouchInput { up() }; tick(300)
        open(Mode.TEACH, "same-light", depth = 2); tapOn("More"); fun slide(x0: Float, y0: Float, x1: Float, y1: Float) = dragOn("skylight", steps = 20) { val s = minOf(width - 48 * density, height - 40 * density); val o = Offset((width - s) / 2, (height - s) / 2); o + Offset(x0 * s, y0 * s) to o + Offset(x1 * s, y1 * s) }
        slide(0.9f, 0.1f, 0.3f, 0.55f); tick(500); must("1 of 3"); slide(0.1f, 0.12f, 0.6f, 0.12f); tick(500); must("2 of 3"); slide(0.9f, 0.92f, 0.9f, 0.3f); tick(500); must("Count it")
        // The block is carried: let go near where it lay it stays loose, let go at the corner it stands there.
        open(Mode.TEACH, "move-block", depth = 2); dragOn("bench") { Offset(width - 56 * density, height - 40 * density) to Offset(width - 70 * density, height - 52 * density) }; must("Put the square block"); shoot("finger-block")
        val corner = spot("The corner between the sticks"); val at = place("bench"); dragOn { Offset(at.right - 56 * density, at.bottom - 40 * density) to corner }; must("longer than the 10") }
    private fun place(tag: String) = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
    /** Where a named thing is drawn, on the whole screen. */
    private fun spot(name: String) = rule.onAllNodes(hasContentDescription(name, substring = true)).onFirst().fetchSemanticsNode().boundsInRoot.center

    /** The light follows the thumb round the corner, stays where it is let go, and then runs straight across. */
    @Test fun n_lightByFinger() { for (seed in listOf(4, 5, 7)) { open(Mode.TEACH, "cut-corner", depth = 1, seed = seed); val all = listOf(P(0, 0), P(320, 0), P(320, 240), P(0, 240))
        fun run(from: P, to: P) = dragOn("glass", steps = 16) { val plot = Plot(Rect(26 * density, 24 * density, width - 26 * density, height - 128 * density), Span(P(0, 0), P(320, 240))); plot.at(from) to plot.at(to) }
        // Only at the corner where the light waits does a stroke do anything.
        var turn = -1; for (t in 0..3) if (turn < 0) { run(all[(t + 1) % 4], all[t]); if (sees("Mark it")) turn = (t + 1) % 4 else { run(all[t], all[(t + 3) % 4]); if (sees("Mark it")) turn = t } }; assertTrue("the light never came round. ${onScreen()}", turn >= 0); must("560"); if (seed == 4) shoot("finger-light")
        mark(400); tapOn("Mark it"); val a = all[(turn + 1) % 4]; val b = all[(turn + 3) % 4]; run(a, (a + b) / 2.0); must("Now run it"); run((a + b) / 2.0, b); must("400"); must("Your mark was close") } }

    /** The end of the long stick stays under the finger; the view comes nearer only when it is let go. */
    @Test fun n_stickByFinger() { open(Mode.REPAIR, Bug.STOP, suspect = Bug.STOP); tick(3600); val tip = P(0, 12); val way = (P(5, 0) - tip).unit; fun long() = Regex("stick ([\\d.]+) long").find(says("long"))!!.groupValues[1].toDouble()
        assertEquals(169.0, long(), 0.0); var n = 0
        while (!sees("It just reaches") && n++ < 8) { val was = long(); val to = maxOf(was * 0.3, 12.6); dragOn("long", hold = true) { val plot = Plot(Rect(40 * density, 26 * density, width - 40 * density, height - 30 * density), Span.of(listOf(P.O, P(5, 0), tip, tip + way * was))); plot.at(tip + way * was) to plot.at(tip + way * to) }; if (n == 1) shoot("finger-stick-end"); if (to > 14) assertEquals("the end left the finger", to, long(), 0.02 * was); rule.onRoot().performTouchInput { up() }; tick(700) }
        must("It just reaches"); assertTrue("$n pulls", n in 2..5); tick(1600); must("holds") }

    /** A peg is pulled along the rope, and the shell grows under a finger that goes round. */
    @Test fun n_pegAndShellByFinger() { open(Mode.TEACH, "twelve-knots", depth = 2); assertTrue(says("rope"), "3, 3 and 6 gaps" in says("rope")); val from = spot("Peg 3, on knot 7"); val to = spot("Knot 8"); dragOn { from to to }; assertTrue(says("rope"), "3, 4 and 5 gaps" in says("rope")); tapOn("Pull tight", ms = 1600); must("stands open")
        val h = open(Mode.TEACH, "grow-shell", depth = 2); until("Open the edge", "Click"); tick(600); tapOn("Next edge", ms = 700); until("Close the edge", "Click"); tick(1000); tapOn("Grow the shell"); tapOn("√9"); assertTrue(h.answers.single().correct); roundOn("shell", by = 800.0, r = 300f); must("Sixteen triangles") }

    /** Numbers and sides never lie over each other, however the triangle is turned. */
    @Test fun q_labelsKeepClear() { val r = kotlin.random.Random(9); var behind = 0; val room = Size(720f, 900f); repeat(400) { val q = Make.off(r); val t = r.nextDouble(0.0, 360.0); val ps = listOf(P.O, P.polar(q.a.toDouble(), t), P.polar(q.b.toDouble(), t + q.deg), P.polar(q.a.toDouble(), t + q.deg - 90)); val plot = Plot(Rect(96f, 60f, 624f, 840f), Span.of(ps)); fun o(i: Int, j: Int) = plot.at(ps[i]) to plot.at(ps[j])
        val others = listOf(o(0, 1), o(0, 2), o(0, 3), o(3, 2)); val (a, b) = o(1, 2); val c = clearest(a, b, 112f, 50f, 12f, others, room); for (l in others) assertTrue("${q.a}, ${q.b} at ${q.deg}, turned $t", clear(c, 112f, 50f, l.first, l.second) > 0f); assertTrue(clear(c, 112f, 50f, a, b) > 0f); assertTrue("$c", c.x > 53 && c.x < 667 && c.y > 22 && c.y < 878)
            // The way from the number to its own side is free, but for a very few thin ones.
            val foot = (0..100).map { a + (b - a) * (it / 100f) }.minBy { (it - c).getDistance() }; if (others.any { crosses(foot, c, it.first, it.second) }) behind++ }; assertTrue("$behind of 400", behind <= 16) }
    /** Rounded a little too much is no mistake: it is asked again, and only then does it count. */
    @Test fun q_closeIsAskedAgain() { val h = open(Mode.ASK, problem = ThirdLong(6, 10, null, "", true)); number("12"); must("Very close"); shoot("close"); assertTrue(h.answers.isEmpty()); number("11.7"); assertTrue(h.answers.single().correct); assertEquals(1, h.answers[0].hints)
        val g = open(Mode.ASK, problem = NameRoot(30, NameRoot.Form.BETWEEN)); number("5.48"); must("whole"); assertTrue(g.answers.isEmpty()); number("5"); assertTrue(g.answers.single().correct); assertEquals(0, g.answers[0].hints)
        val b = open(Mode.TEACH, "third-tray", depth = 2); number("4"); tick(2600); assertTrue("a good bet was marked wrong", b.answers.isEmpty()); must("bare") }

    @Test fun o_repairs() { for (b in Bug.ALL) for (still in listOf(false, true)) { val h = open(Mode.REPAIR, b, suspect = b, still = still); begin(h, "mend-$b"); shot("start"); when (b) {
        Bug.ADD -> { tick(2600); must("flat"); shot("flat"); press("Narrower", 20); pour("block"); block("round", "Try one") }
        Bug.DOUBLE -> { tapOn("Pour a row"); tapOn("Pour a row", ms = 700); must("Is the tray full"); shot("ten"); repeat(3) { tapOn("Pour a row") }; tick(500); shot("full"); tapOn("Try one") }
        Bug.STOP -> { press("Make the stick shorter", 10); shot("shorter"); until("Make the stick shorter", "It just reaches"); tick(1600); must("holds"); shot("fits"); tapOn("Try one") }
        Bug.HALF -> { press("Make the tray narrower", 12); shot("narrower"); until("Make the tray narrower", "Full at"); shot("full"); tapOn("Try one") }
        Bug.WRONG -> { tapOn("The far end of the 5"); must("another corner"); tapOn("The corner between the sticks"); must("does not fit"); shot("no"); until("Open the hinge", "faces"); shot("yes"); tapOn("Try one") }
        Bug.ALWAYS -> { press("Pull the end nearer", 20); shot("nearer"); until("Pull the end nearer", "just to 8"); shot("there"); tapOn("Try one") }
        Bug.NOCORNER -> { press("Open the corner", 14); must("Now find"); shot("wide"); until("Close the corner", "Only here"); shot("square"); tapOn("Try one") }
        else -> { press("Lower the 12", 11); until("Raise the 18", "They meet"); shot("meet"); tapOn("And these?"); shot("never start"); press("Lower the 6", 24); until("Lower the 12", "never close"); shot("never"); tapOn("Try one") } }
        tick(600); shot("ask"); if (offers("Done") || sees("root") || sees("rub out")) { number("7"); } else tapOn(if (sees("Exactly")) "Exactly" else "They cannot close", ms = 2400); assertEquals("$b reports one answer", 1, h.answers.size); assertTrue("$b is not among ${h.answers[0].bugAnswers}", b in h.answers[0].bugAnswers); shot("told"); tapOn("Done"); assertTrue(b, h.done); assertTrue(h.keep != null) } }

    private fun stick(n: String, where: Int) { if (!offers("Stick $n")) tapOn("Take away the $n", ms = 60); tapOn("Stick $n", ms = 60); tapOn(listOf("Along the block, one side", "Along the block, the other side", "Leaning across")[where], ms = 200) }
    /** Fills the orders by the plan the rules find. */
    private fun solve(wrongWay: Boolean = false) {
        val orders = Regex("Order \\d+: (\\d+) ladles").findAll(onScreen()).map { it.groupValues[1].toInt() }.toList(); val sticks = Regex("(?:Stick|Take away the) (\\d+)").findAll(onScreen()).map { it.groupValues[1].toInt() }.toList().sorted(); val plan = Deal.plans(sticks, orders).first(); for ((i, p) in plan.withIndex()) { tapOn("Order ${i + 1}"); stick("${sticks[p.first]}", 0); stick("${sticks[p.second]}", if (p.third != wrongWay) 2 else 1) } }
    @Test fun p_gameWon() { for ((n, l) in listOf(0.05, 0.2, 0.4, 0.5).withIndex()) { val h = open(Mode.PLAY, level = l, seed = 3 + n); begin(h, "game${n + 1}"); shot("start"); assertFalse(offers("Pour")); solve(); shot("set"); tapOn("Pour", ms = 1800); must("rim"); shot("won"); assertEquals(1, h.answers.size); assertTrue(h.answers[0].correct); assertEquals("third-square", h.answers[0].family); tapOn("Another", ms = 900); shot("next"); assertFalse(h.done); assertEquals("won at once, so the next is harder", listOf(1, 2, 3, 1)[n], Regex("Order \\d+:").findAll(onScreen()).count()) } }
    @Test fun p_gameLostAndMended() { val h = open(Mode.PLAY, level = 0.2, seed = 5); begin(h, "lost"); solve(wrongWay = true); shot("set"); tapOn("Pour", ms = 1800); must("and the order is"); shot("lost"); assertEquals(1, h.answers.size); assertFalse(h.answers[0].correct); assertEquals(h.answers[0].given, h.answers[0].bugAnswers[Bug.ALWAYS]); assertFalse("poured again with nothing changed", offers("Pour")); solve(); tapOn("Pour", ms = 1800); must("rim"); assertEquals("only the first pour counts", 1, h.answers.size); tapOn("Done"); assertTrue(h.done); assertTrue(h.keep!!.example.contains("−")); assertFalse("claims what was not done", "Along" in h.keep!!.words)
        open(Mode.PLAY, level = 0.2, seed = 5); solve(wrongWay = true); tapOn("Pour", ms = 1800); solve(); tapOn("Pour", ms = 1800); tapOn("Another", ms = 900); assertFalse("harder after a miss", sees("Order 2")) }
    @Test fun p_gameChainNeverAndWrite() { val c = open(Mode.PLAY, level = 0.62, seed = 2); begin(c, "chain"); shot("start"); val n = Regex("Order 1: (\\d+)").find(onScreen())!!.groupValues[1].toInt(); val s = Regex("Stick (\\d+)").findAll(onScreen()).map { it.groupValues[1].toInt() }.toList(); var won = false
        for (a in s) for (b in s) for (x in 1..2) for (y in 1..2) for (turn in 0..1) if (!won && a != b) { val one = if (x == 1) a * a + b * b else b * b - a * a; val t = s.first { it != a && it != b }.let { it * it }; val (p, q) = if (turn == 0) one to t else t to one; if (one > 0 && (if (y == 1) p + q else q - p) == n) { won = true; stick("$a", 0); stick("$b", x); shot("side"); must("can be a stick too"); tapOn("Cut this side"); must("new stick"); shot("cut"); val made = side(one); stick(if (turn == 0) made else "${s.first { it != a && it != b }}", 0); stick(if (turn == 0) "${s.first { it != a && it != b }}" else made, y); tapOn("Pour", ms = 1800); must("rim"); shot("won") } }; assertTrue(won)
        for (seed in 1..6) { val e = open(Mode.PLAY, level = 0.8, seed = seed); begin(e, "ever$seed"); val o = Regex("Order 1: (\\d+)").find(onScreen())!!.groupValues[1].toInt(); tapOn("It can't be done", ms = 600); if (o in Deal.NEVER) { assertTrue(e.answers.isEmpty()); must("True."); if (seed < 4) shot("true"); tapOn("Done"); assertTrue(e.done) } else { must("It can be done"); solve(); tapOn("Pour", ms = 1800); must("rim"); if (seed < 4) shot("done") } }
        val w = open(Mode.PLAY, level = 1.0, seed = 3); begin(w, "write"); shot("start"); val k = Regex("Stick (\\d+)").findAll(onScreen()).map { it.groupValues[1].toInt() }.toList(); stick("${k[0]}", 0); stick("${k[1]}", 1); shot("set"); number("${k[0] * k[0] + k[1] * k[1]}"); stick("${k[2]}", 0); stick("${k[3]}", 2); number("${k[3] * k[3] + k[2] * k[2]}"); shot("written"); tapOn("Pour", ms = 1800); must("What will you write"); shot("wrong"); assertEquals(1, w.answers.size); assertEquals(w.answers[0].given, w.answers[0].bugAnswers[Bug.ALWAYS]); number("${k[3] * k[3] - k[2] * k[2]}"); tapOn("Pour", ms = 1800); must("Both are true"); shot("won"); tapOn("Done"); assertTrue(w.done) }
    @Test fun p_gameByFinger() { val h = open(Mode.PLAY, level = 0.05, seed = 3); dragOn("stall", hold = true) { Offset(width / 8f, height - 60 * density) to Offset(width / 2f, height * 0.45f) }; shoot("finger-stick"); rule.onRoot().performTouchInput { up() }; tick(300); assertTrue("the stick was not laid: ${says("stall")}", "lies along" in says("stall") || "leans" in says("stall")); assertTrue(h.answers.isEmpty()) }

    /** Every kind of question, answered right, wrong and by each wrong idea. */
    @Test fun q_everyQuestion() { val r = kotlin.random.Random(5); val w = org.navgurukul.geometry.core.learn.World(); val qs = listOf(LongSide(5, 9, LongSide.Inside.ALONE, true, false, "KBR"), LongSide(4, 7, LongSide.Inside.BOX, true, false, "DAC"), LongSide(6, 8, LongSide.Inside.ROOF, false, true, "MPT"), ThirdSquare(20, 45, false, true), ThirdSquare(15, 60, true, true), ThirdSquare(15, 60, true, false), ThirdLong(5, 12, null, "", true), ThirdLong(4, 7, null, "", false), generateSequence { Make.long(r, w) }.first { !it.drawn }, ThirdShort(10, 6, null, "", true), generateSequence { Make.short(r, w) }.first { !it.drawn }, NameRoot(36, NameRoot.Form.WHOLE), NameRoot(30, NameRoot.Form.BETWEEN), NameRoot(77, NameRoot.Form.TENTH), CornerKind(18.0, 12.0, 20.0), CornerKind(20.0, 6.0, 12.0), CornerKind(5.0, 13.0, 12.0), OffSquare(6, 8, 60, "", true), OffSquare(9, 12, 120, "", false), Roof(13, 10), Roof(9, 8), BoxThrough(6, 3, 2), BoxThrough(9, 5, 7), LightLeft(3, 7), LightLetters(listOf(2, 0, 3, 1)))
        for ((i, q) in qs.withIndex()) for ((j, g) in (listOf(q.answer) + q.bugAnswers.values.distinct() + listOfNotNull(if (q is NumberQ) "1" else null)).withIndex()) { val h = open(Mode.ASK, problem = q, seed = i + 1, depth = 1 + (i + j) % 3); on = j < 2; name = "q%02d-%s".format(i, q.family); shots = 0; if (j == 0) shot("asked"); when { q is LongSide -> tapOn("Side $g", ms = 1500); q.choices.isNotEmpty() -> tapOn(q.choices.first { it.first == g }.second, ms = 2400); else -> number(g.replace(Regex(" .*"), "")) }
            shot(if (j == 0) "right" else "wrong"); assertEquals(1, h.answers.size); assertEquals("${q.say(2)}: $g", j == 0, h.answers[0].correct); assertEquals(if (g == "1" && q is NumberQ) "1" else g, h.answers[0].given); tapOn("Done"); assertTrue(h.done); assertEquals(1, h.answers.size) } }
    /** Triangles in every odd pose, before and after the answer. The bench's own odd looks happen to draw questions without a posed triangle. */
    @Test fun q_oddPoses() { fun look(tilt: Double = 0.0, upside: Double = 0.0, small: Double = 0.0) = org.navgurukul.geometry.core.learn.Look(tilt = tilt, upsideDown = upside, small = small, noBase = 1.0)
        val poses = listOf("steep" to look(tilt = 1.0), "upside" to look(upside = 1.0), "tiny" to look(tilt = 0.5, small = 1.0)); val qs = listOf(LongSide(5, 9, LongSide.Inside.ALONE, true, false, "KBR"), LongSide(4, 7, LongSide.Inside.BOX, true, false, "DAC"), ThirdSquare(20, 45, false, true), ThirdLong(5, 12, null, "", true), ThirdShort(10, 6, null, "", true), OffSquare(6, 8, 60, "", true), OffSquare(5, 12, 130, "", true), OffSquare(8, 15, 125, "", true), OffSquare(12, 16, 50, "", true))
        for ((n, k) in poses) for ((i, q) in qs.withIndex()) { val h = open(Mode.ASK, problem = q, seed = 20 + i, look = k); shoot("odd-$n-$i-asked"); when { q is LongSide -> tapOn("Side ${q.answer}", ms = 1500); q.choices.isNotEmpty() -> tapOn(q.choices.first { it.first == q.answer }.second, ms = 2400); else -> number(q.answer) }; shoot("odd-$n-$i-told"); assertTrue("$n: ${q.say(2)}", h.answers.single().correct); assertTrue("$n: the pose was not reported", h.answers[0].look != null) } }
    @Test fun q_nudgesAndUnreadable() { val h = open(Mode.ASK, problem = ThirdShort(10, 6, null, "", true)); assertFalse(offers("Done")); tapOn("root"); assertFalse("a root of nothing", offers("Done")); tapOn("rub out"); tapOn("Give me a nudge"); must("faces the square corner"); tapOn("Give me a nudge"); shoot("nudge"); assertFalse(offers("Give me a nudge")); number("√64"); assertTrue(h.answers[0].correct); assertEquals(2, h.answers[0].hints); assertTrue(h.answers[0].look != null) }

    @Test fun r_proving() { val seen = HashSet<String>(); for (seed in 1..14) { val h = open(Mode.PROVE, seed = seed, depth = 3); val kind = if (sees("bread")) "breads" else "table"; begin(h, "prove-$kind$seed"); if (seed < 9) shot("asked"); val pick = if (kind == "breads") listOf("The two", "Just the same", "The one")[seed % 3] else listOf("Under", "Exactly", "Over")[seed % 3]; tapOn(pick); assertTrue("reported before it was sure", h.answers.isEmpty()); tapOn("Maybe", ms = 1500); if (seed < 9) shot("told"); assertEquals(1, h.answers.size); seen += "$kind ${h.answers[0].rightAnswer}"; assertEquals(0.65, h.answers[0].sure!!, 1e-9); tapOn("Done"); assertTrue(h.done) }; assertTrue("$seen", seen.size >= 4) }
    @Test fun s_posterLives() { for (ms in listOf(400L, 3000L, 8600L)) { put(ms) { Box(Modifier.fillMaxSize()) { topic.Poster(Modifier.fillMaxSize()) } }; shoot("poster-at-$ms") } }
}
