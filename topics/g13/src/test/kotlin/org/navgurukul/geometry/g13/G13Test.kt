package org.navgurukul.geometry.g13

import org.robolectric.annotation.Config
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.P
import androidx.compose.ui.geometry.Rect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.bench.Heard
import org.navgurukul.geometry.bench.TopicBench
import org.navgurukul.geometry.bench.sees
import org.navgurukul.geometry.bench.slide
import org.navgurukul.geometry.bench.tapOn
import org.navgurukul.geometry.bench.twistOn
import org.navgurukul.geometry.bench.type
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.Mode
import org.navgurukul.geometry.kit.Stage
import kotlin.random.Random

class G13Test : TopicBench(G13) {
    override val walks: Map<String, (Heard) -> Unit> = mapOf("round-island" to { h -> walkIsland(h) }, "any-loop" to { h -> walkLoop(h) }, "two-cuts" to { h -> walkCuts(h) }, "one-more-peg" to { h -> walkPegs(h) }, "bend-path" to { h -> walkPath(h) }, "ugly-tile" to { h -> walkTile(h) })
    /** A picture, of a screen with short words and true sums. */
    private fun pic(name: String) { look(name); shoot(name) }
    /** The same walks for other islands, loops, slabs, pegs, pieces and tiles, at every depth. */
    private fun others(way: String) { for (seed in 2..6) for (d in G13.info.approaches.first { it.id == way }.depth) { val still = (seed + d) % 3 != 0; val h = open(Mode.TEACH, way, seed = seed, depth = d, still = still); try { walks.getValue(way)(h) } catch (e: AssertionError) { throw AssertionError("$way, seed $seed, depth $d, still $still: ${e.message}", e) }; assertTrue(h.done && h.keep != null); trueSums(h.keep.toString()) } }
    @Test fun p_otherIslands() = others("round-island")
    @Test fun p_otherLoops() = others("any-loop")
    @Test fun p_otherSlabs() = others("two-cuts")
    @Test fun p_otherPegs() = others("one-more-peg")
    @Test fun p_otherPaths() = others("bend-path")
    @Test fun p_otherTiles() = others("ugly-tile")
    /** What someone meets who comes back stronger, in pictures. */
    @Test fun p_deepOpenings() { open(Mode.TEACH, "round-island", depth = 3, seed = 2); throughTheFog(1, "p-deep-fog"); open(Mode.TEACH, "any-loop", depth = 4, seed = 2); foretell(true, "p-deep-loop"); open(Mode.TEACH, "any-loop", depth = 4, seed = 3, still = true); foretell(false, "p-deep-loop-b"); open(Mode.TEACH, "any-loop", depth = 4, seed = 5, still = true); foretell(false, "p-deep-loop-c"); open(Mode.TEACH, "two-cuts", depth = 4, seed = 2); underTheCloth(1, "p-deep-cloth")
        open(Mode.TEACH, "one-more-peg", depth = 3, seed = 2); bandFor(1, "p-deep-band"); open(Mode.TEACH, "bend-path", depth = 3, seed = 2); tenSlabs(2, "p-deep-ten"); open(Mode.TEACH, "ugly-tile", depth = 4, seed = 2); closeTheDent(1, "p-deep-dent") }

    // ---------------------------------------------------------------- slow fingers

    /** A slow finger: every stretch in 60 small steps. All the while the scene keeps its place and its size on the screen. */
    private fun slow(tag: String, ps: List<Offset>, steps: Int = 60, hold: Boolean = false) { val was = box(tag); stroke(ps, hold, steps) { assertEquals("$tag moved under the finger. On screen: ${onScreen()}", was, box(tag)) } }
    private fun up() { rule.onRoot().performTouchInput { up() }; tick(400) }
    private fun sea(): View { val b = box("sea"); return View(b.center, P.O, minOf(minOf(b.width, b.height) / SEA, 2.6f)) }
    /** A finger no faster than half a dp at a time swings the bow through the fog, back and forth, and stops where it wants to. */
    @Test fun p_slowBow() { for (seed in 1..4) { var kept = ""; val ps = fogShores(Stage(Mode.TEACH, World(), Random(seed), false, depth = 3, poser = { Look(tilt = 0.4) }, topic = "g13")); alone(depth = 3, seed = seed) { FogRound(it) { s -> kept = s } }; val b = box("fog"); val v = View(b.center, P.O, minOf(minOf(b.width, b.height) / SEA, 2.6f)); val came = (ps[0] - ps[4]).dir; val turn = wholeTurns(ps)[0]; fun bow(a: Double) = v.at(ps[0] + P.polar(60.0, came + a))
        waits("Sail on"); slow("fog", listOf(bow(3.0), bow(turn / 2.0), bow(turn + 20.0), bow(turn.toDouble()))); need("+ $turn°"); lacks("= 360°"); tapOn("Sail on", ms = 2400); need("Home, facing"); tapOn("Go on"); assertTrue(kept, kept.endsWith("+ $turn° = 360°")) } }
    /** An island with seven corners has a long sum. It may not push the island about when a number grows. */
    @Test fun p_slowCorners() { for (seed in 1..4) { alone(seed = seed) { PullShores(it, false) {} }; for (i in 1..5) if (sees("tap a shore") || sees("or more corners")) tapOn("Shore $i"); val n = said().count { it.startsWith("Corner ") && it.last().isDigit() }; val c = box("sea").center; for (i in 1..n) { val p = at("Corner $i"); slow("sea", listOf(p, p + (c - p) * 0.5f, p + (c - p) * -0.3f, p)) }; if (seed == 1) pic("p-slow-corners") } }
    @Test fun p_slowFloor() { for (seed in 1..3) { alone(depth = 3, seed = seed) { PullTheFloor(it) {} }; val c = box("floor").center; for (i in 1..4) { val p = at("Corner $i"); slow("floor", listOf(p, p + (c - p) * 0.6f, p + (c - p) * 0.25f)) }; lacks("Pull any corner") } }
    @Test fun p_slowHands() { alone(depth = 1, seed = 6) { SwingRound(it, "yes", {}) {} }; val b = box("shop"); val r = Random(6); val q = crooked(ODD.random(r), r).turnedBy(r.nextDouble() * 360).let { t -> t.map { (it - t[0]) * (118.0 / reach(t)) } }; val v = View.fit(roundPost(q).flatten(), Rect(0f, 0f, b.width, b.height), 36f, 3.2f); val pin = b.topLeft + v.at(mid(q[0], q[1])); need("half round about the pin"); slow("shop", List(20) { pin + ray(20.0 + 10 * it) * 140f }, steps = 12); tick(600); need("Another corner came"); lacks("One more")
        alone(depth = 1, seed = 6) { NeatFive(it) {} }; repeat(3) { tapOn("Lay one") }; waits("That wide"); val f = box("five"); val base = Offset(f.center.x - 124f, f.bottom - 28f); slow("five", listOf(base + ray(12.0) * 120f, base + ray(35.0) * 120f, base + ray(33.0) * 120f)); tapOn("That wide", ms = 1200); need("A good eye"); need("the gap is 36°")
        val h = open(Mode.TEACH, "two-cuts", depth = 3, seed = 6); for (x in listOf("Cut Asha", "Cut Dev")) tapOn(x, ms = 900); tapOn("Dev", ms = 900); for (i in 1..6) tapOn("Tip $i at the middle", ms = 120); tick(1000); tapOn("Go on"); val dot = box("slab").center; slow("slab", listOf(dot, at("Cut to corner 3"))); need("2 pieces"); assertEquals(0, h.answers.size)
        open(Mode.REPAIR, Bug.MIDDLE, suspect = Bug.MIDDLE, seed = 5, depth = 2); slow("tile", listOf(at("Dot to the middle"), at("Dot to side 2"))); need("five"); slow("tile", listOf(at("Dot to side 2"), at("Dot to corner 3"))); tick(900); need("4 × 180° = 720°")
        open(Mode.REPAIR, Bug.CUTS, suspect = Bug.CUTS, seed = 5, depth = 2); tapOn("4 pieces"); slow("slab", listOf(at("Cut to corner 4"), box("slab").center, at("Cut to corner 4"))); need("two")
        open(Mode.REPAIR, Bug.ALWAYS, suspect = Bug.ALWAYS, seed = 5, depth = 2); val fence = at("Pull out fence 1"); val m = box("field").center; slow("field", listOf(fence, fence + (fence - m) * 0.5f)); need("540°")
        open(Mode.REPAIR, Bug.EQUAL, suspect = Bug.EQUAL, seed = 5, depth = 2); val t = at("Hold the top pin"); slow("ring", listOf(t, t + Offset(70f, 20f), t + Offset(150f, 90f))); need("= 540°"); need("not")
        open(Mode.REPAIR, Bug.DENT, suspect = Bug.DENT, seed = 5, depth = 2); tapOn(Regex("(\\d+)°").findAll(onScreen()).first().value, ms = 900); val was = box("sea"); repeat(4) { tapOn("Pour 10 degrees", ms = 60); assertEquals(was, box("sea")) } }
    @Test fun p_slowLoop() { open(Mode.TEACH, "any-loop", depth = 1, seed = 4); val b = box("loop"); val c = Offset(b.center.x, b.center.y - 60); slow("loop", List(25) { c + ray(it * 15.0) * 170f }, steps = 12); tick(4600); need("It wound once") }

    /** A part of the topic on its own, with a learner who listens. */
    private fun alone(depth: Int = 2, seed: Int = 3, still: Boolean = false, look: Look = Look(tilt = 0.4), ms: Long = 900, content: @Composable (Stage) -> Unit): Heard { val h = Heard(); val s = Stage(Mode.TEACH, World(), Random(seed), still, depth = depth, report = { h.answers += it }, finish = { h.done = true; h.keep = it }, poser = { look }, topic = "g13"); put(ms) { CompositionLocalProvider(LocalStill provides still) { content(s) } }; return h }

    /** Every kind of question, asked, answered rightly and answered as someone with a wrong rule would. */
    @Test fun p_askEveryKind() { var i = 0; for (f in Fam.ALL) for (want in listOf(0.2, 0.55, 0.8)) { i++
        for (wrong in listOf(false, true)) { val r = Random(i); val q = if (wrong) Make.catching(G13.info.bugs.first { b -> Make.one(f, Random(i), want).bugAnswers.isEmpty() || b in Make.one(f, Random(i), want).bugAnswers }, f, r, want) else Make.one(f, r, want)
            val h = alone(seed = i) { AskView(it, q) { it.done() } }; if (!wrong) { pic("p-ask-$f-$want") }; tapOn("Give me a nudge"); tapOn("Give me a nudge"); val said = if (wrong) q.bugAnswers.values.firstOrNull() ?: "7" else q.answer
            if (q.choices.isEmpty()) { type(said); tapOn("Done", ms = 700); tick(2200) } else { val verdict = said.substringBefore(' '); tapOn(q.choices.first { it.first == verdict }.second); if (q is Pave && q.why && verdict == q.answer) tapOn(q.reasons.first { it.first == if (wrong) "neat" else "fits" }.second); tick(2600) }
            pic("p-ask-$f-$want-${if (wrong) "wrong" else "right"}"); assertEquals(1, h.answers.size); assertEquals(!wrong, h.answers[0].correct); assertEquals(f, h.answers[0].family); assertEquals(2, h.answers[0].hints); assertTrue(h.answers[0].stage != null); tapOn("Go on"); assertTrue(h.done) } } }

    /** The finger carries the boat all the way round in one movement, then the island is squeezed away. */
    @Test fun p_roundTheIsland() { val h = open(Mode.TEACH, "round-island", depth = 1, seed = 5); need("Push the boat"); pic("p-island-1")
        repeat(4) { i -> tapOn("Sail on", ms = 2500); need("swing the bow".takeIf { i == 0 } ?: "Swing the bow"); if (i < 3) repeat(3) { tapOn("Swing the bow 10", ms = 60) }; if (i == 1) pic("p-island-2"); repeat(16) { if (sees("Swing the bow 10")) tapOn("Swing the bow 10", ms = 60) } }
        tapOn("Sail on", ms = 2500); need("Home again"); need("= 360°"); pic("p-island-3"); tapOn("Go on"); need("Seven corners now"); pic("p-island-4"); tapOn("More", ms = 2500); pic("p-island-5"); tick(9000); need("Still"); pic("p-island-6")
        twistOn("sea", grow = 0.4); pic("p-island-7"); slide("squeeze", 1f); tick(900); need("one full disc"); pic("p-island-8"); tapOn("Go on", ms = 900); pic("p-island-9"); type("360"); tapOn("Done", ms = 2500); pic("p-island-10"); tapOn("Go on"); assertTrue(h.done); assertEquals(Fam.TURN, h.answers.single().family); assertTrue(h.answers.single().correct); assertTrue(h.keep!!.example.contains("= 360°")) }

    private fun end(h: Heard, family: String) { assertEquals(family, h.answers.single().family); assertTrue(h.done); assertTrue(h.keep != null) }
    /** Answers the question that closes a way or a repair, whatever it is, and goes on to the end: one answer is told, its verdict is honest, and something is kept that belongs to it. */
    private fun close(h: Heard, vararg families: String, keep: String = "") { assertEquals("told too early", 0, h.answers.size); assertTrue(!h.done)
        if (sees("Done") || sees("Nothing written yet")) { type("150"); tapOn("Done", ms = 2600) } else { need("It covers"); tapOn("It can't", ms = 900); if (h.answers.isEmpty()) tapOn("Its corner does not go into"); tick(2600) }
        val a = h.answers.single(); assertTrue(a.family, a.family in families); assertEquals(a.given == a.rightAnswer, a.correct); tapOn("Go on"); assertTrue(h.done); assertTrue("${h.keep}", h.keep.toString().contains(keep)); assertTrue(h.keep!!.example.isNotEmpty()) }

    @Test fun p_drawLoops() { val h = open(Mode.TEACH, "any-loop", depth = 3, seed = 4); pic("p-loop-1"); val b = box("loop"); val c = Offset(b.center.x, b.center.y - 60)
        fun ring(r: Float, n: Int = 24, by: Float = 360f, f: (Float) -> Float = { 1f }) = List(n + 1) { val a = Math.toRadians((by * it / n).toDouble()); c + Offset(Math.cos(a).toFloat(), Math.sin(a).toFloat()) * r * f(it / n.toFloat()) }
        stroke(ring(170f, by = 200f), steps = 2); need("Bring your line"); pic("p-loop-2"); stroke(ring(170f), steps = 2); tick(1500); pic("p-loop-3"); tick(3000); need("It wound once"); pic("p-loop-4"); tapOn("Go on")
        need("twice"); lacks("Try an oval"); tapOn("Show me some loops"); tapOn("Try an oval", ms = 4500); need("That wound it once"); tapOn("Try a curl", ms = 4500); need("Twice: two full turns"); pic("p-loop-5"); tapOn("Go on"); tapOn("Show me some loops"); tapOn("Try a figure of eight", ms = 2000); pic("p-loop-6"); tick(2500); need("Nothing left"); pic("p-loop-7"); tapOn("Go on")
        need("half"); tapOn("Try a bean", ms = 4500); need("no half"); tapOn("Nobody can"); need("Right."); pic("p-loop-8"); tapOn("Go on", ms = 7500); need("Five tips"); pic("p-loop-9"); type("72"); tapOn("Done"); need("only one full turn"); type("144"); tapOn("Done"); need("5 turns of 144° make 720°"); pic("p-loop-10"); tapOn("Go on"); close(h, Fam.TURN, keep = "One turn takes you home") }

    /** Deepest: two loops to foretell, one of three turns to draw, then a star with eight tips that winds the ribbon three times. */
    @Test fun p_starDeep() { val h = open(Mode.TEACH, "any-loop", depth = 4, seed = 4, still = true); foretell(); tapOn("Show me some loops"); lacks("Try a bean"); tapOn("Try a curl"); need("That wound it twice"); tapOn("Try two curls"); need("3 times: three full turns"); tapOn("Go on"); tapOn("Nobody can"); tapOn("Go on")
        // With motion turned off nothing winds by itself: the star must be there wound, or the learner waits for ever.
        need("Eight tips"); need("3 times"); pic("p-star-1"); type("90"); tapOn("Done"); need("The ribbon says 1080°"); type("45"); tapOn("Done"); need("1080°, shared by 8 equal turns"); type("135"); tapOn("Done"); need("8 turns of 135° make 1080°"); pic("p-star-2"); tapOn("Go on"); close(h, Fam.TURN, keep = "One turn takes you home") }
    /** Deeper, one shore of the first island runs in: the boat swings back there, and home it is one full turn all the same. */
    @Test fun p_bayDeep() { open(Mode.TEACH, "round-island", depth = 2, seed = 5); var back = 0
        repeat(80) { if (!sees("Home again")) { if (sees("Sail on")) tapOn("Sail on", ms = 2500) else tapOn("Swing the bow 10", ms = 60); if (sees("Here the shore runs in")) { if (back == 2) pic("p-bay-1"); back++ } } }
        assertTrue("$back", back > 3); need("Home again"); need("−"); need("= 360°"); pic("p-bay-2"); tapOn("Go on"); need("Seven corners now") }
    @Test fun p_neatDeep() { for (s in 1..3) { val h = open(Mode.TEACH, "ugly-tile", depth = 4, seed = s, still = true); closeTheDent(0); val n = listOf(8 to "Eight", 9 to "Nine", 10 to "Ten").first { sees("${it.second} equal sides") }.first; val c = wholeCorner(n)!!; repeat(2) { tapOn("Lay one") }; need("How wide is the gap"); pic("p-neat-$n-1"); repeat(20) { tapOn("Make the fan wider", ms = 40) }; tapOn("That wide", ms = 1200); need("the gap is ${360 - 2 * c}°"); assertEquals(1, h.estimates.size); tapOn("Try a third", ms = 900); need("Three are ${3 * c - 360}° too wide"); pic("p-neat-$n-2"); tapOn("Go on"); close(h, Fam.PAVE, keep = "= 360°") } }

    @Test fun p_cutChikki() { val h = open(Mode.TEACH, "two-cuts", depth = 3, seed = 6); pic("p-cut-1"); tapOn("Cut Asha", ms = 900); pic("p-cut-2"); tapOn("Cut Dev", ms = 900); need("two totals"); pic("p-cut-3"); tapOn("Asha", ms = 900); need("tap those that do not"); tapOn("Tip at corner 2"); need("own"); pic("p-cut-4"); for (i in 1..6) { tapOn("Tip $i at the middle", ms = 120); if (i == 3) pic("p-cut-5") }; tick(1000); need("6 × 180° − 360° = 720°"); pic("p-cut-6"); tapOn("Go on")
        need("from the dot"); pic("p-cut-7"); tapOn("Cut to corner 1"); need("edge"); stroke(listOf(box("slab").center, at("Cut to corner 3"))); need("2 pieces"); pic("p-cut-8"); for (i in 2..7) if (i != 3) tapOn("Cut to corner $i"); tick(900); need("Seven pieces make 1260°"); pic("p-cut-9"); type("360"); tapOn("Done"); need("straight"); type("180"); tapOn("Done"); pic("p-cut-10"); tapOn("180°", nth = 0); tapOn("Nothing"); need("nothing to take off"); need("(8 − 2) × 180° = 1080°"); pic("p-cut-slide"); tick(900); need("cut from one corner into 6 pieces"); pic("p-cut-11"); tapOn("Go on"); pic("p-cut-12"); close(h, Fam.INSIDE, keep = "two pieces fewer") }

    @Test fun p_hookPegs() { val h = open(Mode.TEACH, "one-more-peg", depth = 2, seed = 6); pic("p-peg-1"); tapOn("Show me", ms = 700); pic("p-peg-2"); tick(1500); need("180° + 180°"); pic("p-peg-3"); tapOn("Go on"); need("shines"); pic("p-peg-4"); tapOn("Hook the band on peg", ms = 700); need("Five corners"); pic("p-peg-5"); type("360"); tapOn("Done"); need("Count the pieces"); type("540"); tapOn("Done"); need("3 pieces"); tapOn("Go on"); pic("p-peg-6")
        tapOn("Hook the band on peg", ms = 700); tapOn("Hook the band on peg", ms = 900); need("Seven corners"); pic("p-peg-7"); type("900"); tapOn("Done"); pic("p-peg-8"); tapOn("And 20 corners?"); need("20"); pic("p-peg-9"); type("3240"); tapOn("Done", ms = 2600); pic("p-peg-10"); tapOn("Go on"); end(h, Fam.INSIDE); assertTrue(h.answers[0].correct) }
    /** Deeper, the button names the very shape that is asked about. */
    @Test fun p_pegsDeep() { for (s in 1..3) { val h = open(Mode.TEACH, "one-more-peg", depth = 3, seed = s); bandFor(0); val n = Regex("And (\\d+) corners").find(words())!!.groupValues[1]; tapOn("And $n corners"); need("A shape has $n straight sides"); type("${180 * (n.toInt() - 2)}"); tapOn("Done", ms = 2600); assertTrue(h.answers.single().correct) } }

    @Test fun p_bendPath() { val h = open(Mode.TEACH, "bend-path", depth = 3, seed = 6); tenSlabs(0); pic("p-path-4"); for (i in 1..3) tapOn("Bend left"); tapOn("Bend right"); pic("p-path-5"); tapOn("5 copies", ms = 2000); pic("p-path-6"); tick(5000); need("5 × 72° = 360°"); pic("p-path-7"); tapOn("Go on")
        tapOn("Bend left"); tapOn("5 copies", ms = 5000); need("It took 10 copies of 36°"); lacks("only"); tapOn("Bend left"); tapOn("5 copies", ms = 5000); need("Just as you said"); tapOn("Go on"); tapOn("Bend left"); tapOn("Bend right"); pic("p-path-8"); tapOn("Never", ms = 5000); need("cancel"); pic("p-path-9"); tapOn("Go on"); need("two"); for (i in 1..6) tapOn("Bend left"); tapOn("Bend right"); tapOn("2 copies", ms = 5000); pic("p-path-10"); need("one full turn"); tapOn("Go on"); pic("p-path-11"); close(h, Fam.REGULAR, keep = "360°") }

    @Test fun p_ringPath() { open(Mode.TEACH, "bend-path", depth = 2, seed = 6); pic("p-path-1"); tapOn("8 copies", ms = 900); pic("p-path-2"); tick(2500); need("Ten slabs"); pic("p-path-3") }

    /** The four corners of the tile nobody wants, read from the sum under it when all are at the post. */
    private fun tile(): List<Int> = ODD.first { cs -> sees(cs.take(2).joinToString(" + ") { "$it°" }) }
    @Test fun p_uglyTile() { val h = open(Mode.TEACH, "ugly-tile", depth = 3, seed = 6); pic("p-tile-1"); tapOn("No", ms = 900); pic("p-tile-2"); tapOn("Half turn", ms = 250); pic("p-tile-3"); tick(600); val cs = tile(); need("${cs[0]}° + ${cs[1]}°"); pic("p-tile-4"); tapOn("Half turn", ms = 900); tapOn("Half turn", ms = 1300); pic("p-tile-5"); tick(2500); need("= 360°"); pic("p-tile-6"); tapOn("Go on"); pic("p-tile-7")
        val a = at("Corner 1"); val m = box("floor").center; stroke(listOf(a, a + (m - a) * 0.4f)); pic("p-tile-8"); need("Now push one"); for (i in 1..4) if (!sees("Even with a dent")) { val p = at("Corner $i"); stroke(listOf(p, m + (m - p) * 0.25f), steps = 30) }; pic("p-tile-9"); need("Even with a dent"); tapOn("Go on"); pic("p-tile-10"); repeat(3) { tapOn("Lay one") }; need("How wide is the gap"); pic("p-tile-11"); repeat(6) { tapOn("Make the fan wider") }; tapOn("That wide", ms = 1200); pic("p-tile-12"); assertEquals(1, h.estimates.size); tapOn("Try a fourth", ms = 1200); pic("p-tile-13"); tapOn("Go on"); pic("p-tile-14"); close(h, Fam.PAVE, keep = cs.joinToString(" + ") { "$it°" } + " = 360°") }

    private fun mend(bug: String, seed: Int = 5) = open(Mode.REPAIR, bug, suspect = bug, seed = seed, depth = 2)
    /** After a repair one question comes that would catch the same wrong rule; then something is kept that speaks of it. */
    private fun last(h: Heard, bug: String, keep: String) { tapOn("Go on"); pic("p-mend-$bug-ask"); close(h, Make.familyFor(bug), keep = keep) }

    @Test fun p_mendGrows() { val b = Bug.GROWS; val h = mend(b); pic("p-mend-$b-1"); tapOn("8 corners", ms = 900); need("Squeeze"); slide("squeeze", 0.6f); pic("p-mend-$b-2"); slide("squeeze", 1f); tick(900); need("just the same"); pic("p-mend-$b-3"); last(h, b, "One turn takes you home") }
    @Test fun p_mendMiddle() { val b = Bug.MIDDLE; val h = mend(b); pic("p-mend-$b-1"); val c = at("Dot to the middle"); val s = at("Dot to side 2"); stroke(listOf(c, s)); need("five"); need("5 × 180° − 180° = 720°"); pic("p-mend-$b-2"); tapOn("Dot to corner 3", ms = 1500); need("4 × 180° = 720°"); pic("p-mend-$b-3"); last(h, b, "two pieces fewer") }
    @Test fun p_mendCuts() { val b = Bug.CUTS; val h = mend(b); tapOn("3 pieces"); pic("p-mend-$b-1"); tapOn("Cut to corner 4"); need("two"); pic("p-mend-$b-2"); tapOn("Cut to corner 3"); tapOn("Cut to corner 5", ms = 900); need("four"); pic("p-mend-$b-3"); last(h, b, "two pieces fewer") }
    @Test fun p_mendAlways() { val b = Bug.ALWAYS; val h = mend(b); pic("p-mend-$b-1"); tapOn("Pull out fence 1", ms = 900); need("540°"); pic("p-mend-$b-2"); val f = at("Pull out fence 4"); val m = box("field").center; stroke(listOf(f, f + (f - m) * 0.5f)); pic("p-mend-$b-3"); if (!sees("720°")) tapOn("Pull out fence 4", ms = 900); need("720°"); pic("p-mend-$b-4"); last(h, b, "two pieces fewer") }
    @Test fun p_mendSwap() { val b = Bug.SWAP; val h = mend(b); pic("p-mend-$b-1"); tapOn("Inside", ms = 900); need("third"); pic("p-mend-$b-2"); tapOn("Outside", ms = 900); need("It fits"); pic("p-mend-$b-3"); last(h, b, "One turn takes you home") }
    @Test fun p_mendEqual() { val b = Bug.EQUAL; val h = mend(b); pic("p-mend-$b-1"); val t = at("Hold the top pin"); stroke(listOf(t, t + Offset(70f, 20f), t + Offset(150f, 90f))); pic("p-mend-$b-2"); need("not"); need("= 540°"); last(h, b, "Equal sides do not make equal corners") }
    @Test fun p_mendDent() { val b = Bug.DENT; val h = mend(b); pic("p-mend-$b-1"); val land = Regex("(\\d+)°").findAll(words()).map { it.groupValues[1].toInt() }.first { it > 180 }; tapOn("${360 - land}°", ms = 900); need("sea"); pic("p-mend-$b-2"); repeat(12) { tapOn("Pour 10 degrees", ms = 60) }; pic("p-mend-$b-3"); repeat(14) { if (sees("Pour 10")) tapOn("Pour 10 degrees", ms = 60) }; need("$land° of land"); pic("p-mend-$b-4"); last(h, b, "two pieces fewer") }
    @Test fun p_mendNeat() { val b = Bug.NEAT; val h = mend(b); pic("p-mend-$b-1"); tapOn("The neat one"); repeat(3) { tapOn("Lay the next") }; pic("p-mend-$b-2"); repeat(4) { tapOn("Lay the next") }; need("Neat leaves"); pic("p-mend-$b-3"); last(h, b, "Tiles fill a point") }

    @Test fun p_onePost() { val h = open(Mode.PLAY, level = 0.05, seed = 3); pic("p-game-1"); type("7"); tapOn("Done", ms = 400); pic("p-game-1-dawn"); tick(2500); pic("p-game-1-lost"); assertEquals(false, h.answers.single().correct); assertEquals(Fam.POST, h.answers[0].family); tapOn("Choose another"); val want = h.answers[0].rightAnswer!!; type(want); tapOn("Done", ms = 2800); need("full"); pic("p-game-1-won"); assertEquals(1, h.answers.size); tapOn("Next floor", ms = 900); assertTrue(!h.done); tapOn("Give me a nudge".takeIf { sees("Nudge") } ?: "Pick a tile") }
    /** The numbers on the crate, read as a screen reader would say them. */
    private fun crate(): List<Int> = said().mapNotNull { Regex("Pick a tile with (\\d+) sides, (\\d+) left").find(it)?.destructured }.flatMap { (n, k) -> List(k.toInt()) { n.toInt() } }
    /** Puts every tile where [posts] has it, by taps. */
    private fun share(posts: List<List<Int>>) { for ((p, s) in posts.withIndex()) for (n in s) { if (said().none { it.contains("with $n sides") && it.endsWith("picked") }) tapOn("Pick a tile with $n sides", ms = 60); tapOn("Post ${p + 1}", ms = 60) } }

    @Test fun p_twoPosts() { val h = open(Mode.PLAY, level = 0.25, seed = 4); pic("p-game-2"); val best = Share.ways(crate()).single(); assertEquals(2, best.size); share(best); assertEquals(emptyList<Int>(), crate()); pic("p-game-2-full"); tapOn("Lay the floor", ms = 1200); pic("p-game-2-dawn"); tick(2500); need("Every post is"); pic("p-game-2-won"); assertTrue(h.answers.single().correct); assertEquals(Fam.POST, h.answers[0].family); tapOn("Stop here"); assertTrue(h.done); assertTrue(h.keep!!.example.contains("= 360°")) }
    /** Three posts: first shared badly, so that the masons are stuck; then a tile is moved and the floor closes. Only the first laying is reported. */
    @Test fun p_threePosts() { val h = open(Mode.PLAY, level = 0.45, seed = 6); pic("p-game-3"); val best = Share.ways(crate()).single(); assertEquals(3, best.size); val a = best[0].toMutableList(); val b = best[1].toMutableList(); val x = a.first { it !in b }; val y = b.first { it !in a }; a.remove(x); b.remove(y); a += y; b += x
        share(listOf(a, b, best[2])); tapOn("Lay the floor", ms = 3200); need("stuck"); pic("p-game-3-lost"); assertEquals(false, h.answers.single().correct); tapOn("Back to the crate"); tapOn("Lift the $y from post 1", ms = 60); tapOn("Post 2", ms = 60); tapOn("Lift the $x from post 2", ms = 60); pic("p-game-3-moving"); tapOn("Post 1", ms = 60); tapOn("Lay the floor", ms = 3200); need("nothing is left over"); pic("p-game-3-won"); assertEquals(1, h.answers.size)
        tapOn("Write one for Ella", ms = 900); pic("p-game-6"); for (n in listOf(3, 3, 6, 6, 4, 4, 4, 4)) tapOn("Add a tile with $n sides", ms = 40); tapOn("Give it to Ella", ms = 2600); pic("p-game-6-ways"); tapOn("Change the label"); repeat(4) { tapOn("Take one off", ms = 40) }; tapOn("Add a tile with 5 sides"); tapOn("Give it to Ella", ms = 1000); need("no whole"); pic("p-game-6-none"); tapOn("Stop here"); assertTrue(h.done) }
    /** A tile can be dragged from the crate to a post, and out again. */
    @Test fun p_dragTiles() { open(Mode.PLAY, level = 0.45, seed = 8); val n = crate(); val from = at("Pick a tile with ${n[0]} sides"); val to = at("Post 1"); stroke(listOf(from, to)); assertEquals(n.size - 1, crate().size); val chip = at("Lift the ${n[0]} from post 1"); stroke(listOf(chip, from)); assertEquals(n.size, crate().size); stroke(listOf(from, (from + to) / 2f), hold = true); pic("p-game-drag") }
    /** What the three corners at the post make; a lost number is worked out from the other three, as a learner would. */
    private fun atThePost(): Int = said().mapNotNull { Regex("Turn stone \\d. Corners (.*). At the post: (.*)").find(it)?.destructured }.sumOf { (all, here) -> here.toIntOrNull() ?: (360 - all.split(", ").mapNotNull { it.toIntOrNull() }.sum()) }
    @Test fun p_stones() { for (win in listOf(true, false)) { val h = open(Mode.PLAY, level = 0.62, seed = 9); if (win) pic("p-game-4"); tapOn("Turn stone 2", ms = 60); var n = 0; while ((atThePost() == 360) != win) { tapOn("Turn stone ${if (n % 16 == 15) 3 else if (n % 4 == 3) 2 else 1}", ms = 40); assertTrue(n++ < 70) }
        tick(400); pic("p-game-4-turned-$win"); tapOn("Lay the stones", ms = 2800); pic("p-game-4-${if (win) "won" else "lost"}"); assertEquals(win, h.answers.single().correct); assertEquals(Fam.MISSING, h.answers[0].family); if (win) need("360°") else { tapOn("Turn them again"); need("lost number") } } }
    @Test fun p_heaps() { val h = open(Mode.PLAY, level = 0.95, seed = 5); pic("p-game-5"); tapOn("Heap 1"); tapOn("Heap 4"); pic("p-game-5-some"); tapOn("Lay them all", ms = 3400); pic("p-game-5-dawn"); assertEquals(Fam.PAVE, h.answers.single().family); tapOn("Next floor", ms = 900); assertTrue(!h.done) }

    @Test fun p_prove() { for (right in listOf(true, false)) { val h = open(Mode.PROVE, seed = 4, depth = 2); if (right) pic("p-prove-1"); val log = words(); val turns = Regex("(left|right|Left|Right) (\\d+)°").findAll(log).map { m -> m.groupValues[2].toInt() * (if (m.groupValues[1].lowercase() == "right") -1 else 1) }.toList(); assertEquals(5, turns.size); val last = 360 - turns.sum(); type("${if (right) last else last + 20}"); tapOn("Done", ms = 2400); pic("p-prove-2-$right"); type("${if (right) 180 - last else last}"); tapOn("Done", ms = 900); pic("p-prove-3-$right"); tapOn("Go on", ms = 900)
        if (right) pic("p-prove-4"); val f = words(); type(if (right) flatAnswer(f) else "0"); tapOn("Done", ms = 1800); pic("p-prove-5-$right"); tapOn("What if all", ms = 1500); need("no ball"); pic("p-prove-6"); tapOn("Go on"); assertTrue(h.done); assertEquals(listOf(Fam.TURN, Fam.MISSING, Fam.POST), h.answers.map { it.family }); assertEquals(listOf(right, right, right), h.answers.map { it.correct }); assertTrue(h.answers.any { it.look != null }) } }
    /** The log is a sentence whichever way the first turn goes. */
    @Test fun p_guardStartsRight() { val firsts = (1..24).map { s -> open(Mode.PROVE, seed = s, depth = 2, ms = 100); val log = words(); Regex("(Left|Right) \\d+°").find(log)?.groupValues?.get(1) ?: throw AssertionError(log) }; assertTrue("$firsts", firsts.toSet().size == 2) }
    private fun flatAnswer(t: String) = Flat.ALL.map(::Flat).first { t.contains(it.said) }.answer

    // ---------------------------------------------------------------- by finger, deeper, with less movement, on a short phone

    private fun learner(seed: Int, look: Look = Look(tilt = 0.4)) = Stage(Mode.TEACH, World(), Random(seed), false, depth = 2, poser = { look }, topic = "g13")
    /** One long stroke carries the boat along every shore and round every corner. */
    @Test fun p_boatByFinger() { var went = ""; val ps = fourShores(learner(8)); alone(seed = 8, depth = 1) { SailRound(it) { s -> went = s } }; val b = box("sea"); val v = View(b.center, P.O, minOf(minOf(b.width, b.height) / SEA, 2.6f)); val way = ArrayList<P>(); way += mid(ps[0], ps[1])
        for (i in 1..4) { val c = ps[i % 4]; val on = ps[(i + 1) % 4] - c; val back = c - ps[i - 1]; way += c; for (t in 0..6) way += c + P.polar(48.0, back.dir + half(on.dir - back.dir) * t / 6); if (i < 4) way += c + on.unit * 49.0 }; way += mid(ps[0], ps[1])
        slow("sea", way.map(v::at), steps = 40, hold = true); pic("p-finger-boat"); need("Home again"); rule.onRoot().performTouchInput { up() }; tapOn("Go on"); assertTrue(went, went.endsWith("= 360°")) }
    @Test fun p_bandByFinger() { val pegs = Pegs.make(Random(6)); alone(seed = 6) { PegWay(it) }; tapOn("Show me", ms = 2500); tapOn("Go on"); val b = box("pegs"); val v = View(b.center, P.O, minOf(minOf(b.width, b.height) / 292f, 2.9f)); val to = at("Hook the band on peg"); val shine = pegs.indices.minBy { (v.at(pegs[it]) - to).getDistance() }; assertTrue((v.at(pegs[shine]) - to).getDistance() < 3f)
        val band = said().first { "rubber band" in it }; assertTrue(band, "4 pegs" in band); var now = listOf(0, 3, 6); now = Pegs.hook(pegs, now, Pegs.sideFor(pegs, now, 1)!!, 1)!!; val side = Pegs.sideFor(pegs, now, shine)!!; val from = v.at(mid(pegs[now[side]], pegs[now[(side + 1) % 4]])); stroke(listOf(from, (from + to) / 2f), hold = true); pic("p-finger-band"); rule.onRoot().performTouchInput { moveTo(to) }; rule.onRoot().performTouchInput { up() }; tick(900); need("Five corners") }
    @Test fun p_halfTurnByFinger() { alone(seed = 6) { TileWay(it) }; tapOn("Yes, it will", ms = 1200); val b = box("shop"); val r = Random(6); val cs = ODD.random(r); val q = crooked(cs, r).turnedBy(r.nextDouble() * 360).let { t -> t.map { (it - t[0]) * (118.0 / reach(t)) } }; val v = View.fit(roundPost(q).flatten(), Rect(0f, 0f, b.width, b.height), 36f, 3.2f); val pin = b.topLeft + v.at(mid(q[0], q[1]))
        fun round(by: Double) = List(13) { pin + ray(20.0 + by * it / 12) * 140f }
        stroke(round(100.0), steps = 3, hold = true); pic("p-finger-swing"); rule.onRoot().performTouchInput { up() }; tick(1200); need("${cs[0]}°"); lacks("${cs[0]}° + ${cs[1]}°"); stroke(round(80.0), steps = 3); tick(900); need("${cs[0]}° + ${cs[1]}°") }

    /** Pulling corners about never makes the turns more; a dent takes some off; pinched, one disc is left. */
    @Test fun p_pullShores() { val h = open(Mode.TEACH, "round-island", depth = 2, seed = 5); sail(); tapOn("The same", ms = 12000); slide("squeeze", 1f); tick(900); tapOn("Go on"); need("Can it turn more than 360°"); pic("p-pull-1"); val c = box("sea").center; val a = at("Corner 2")
        // A finger that comes back to where it began has tried nothing.
        repeat(4) { stroke(listOf(at("Corner 1"), at("Corner 1") + Offset(30f, 0f), at("Corner 1"))) }; need("Can it turn more than 360°"); stroke(listOf(a, a + (c - a) * -0.12f)); need("Still 360°"); tapOn("Shore 1"); tapOn("Shore 3"); need("Nobody can"); pic("p-pull-2"); tapOn("Go on"); need("Now push a corner")
        for (i in 1..7) if (!sees("swings back")) { val p = at("Corner $i"); stroke(listOf(p, c + (p - c) * 0.3f), steps = 30) }; need("so that turn is taken off"); pic("p-pull-3"); slide("squeeze", 1f); tick(900); need("The stripes take off what lies double"); pic("p-pull-4"); tapOn("Go on", ms = 900); pic("p-pull-5"); assertEquals(0, h.answers.size); type("360"); tapOn("Done", ms = 2600); tapOn("Go on"); end(h, Fam.TURN) }
    private fun sail(still: Boolean = false) { repeat(30) { if (sees("Home again")) Unit else if (sees("Sail on")) tapOn("Sail on", ms = if (still) 60 else 2500) else if (sees("Swing the bow 10")) repeat(14) { if (sees("Swing the bow 10")) tapOn("Swing the bow 10", ms = 60) } }; need("Home again"); tapOn("Go on"); need("Seven corners now") }
    @Test fun p_fillWithSand() { val h = open(Mode.TEACH, "round-island", depth = 3, seed = 5, still = true); throughTheFog(0); val c = box("sea").center; for (i in 1..5) if (!sees("swings back")) { val p = at("Corner $i"); stroke(listOf(p, c + (p - c) * 0.3f), steps = 30) }; need("taken off"); tapOn("Go on"); need("Tap a corner"); pic("p-sand-1"); tapOn("Fill corner 1"); tapOn("Fill corner 2"); need("2 × 180°"); pic("p-sand-2"); for (i in 3..5) tapOn("Fill corner $i"); need("5 × 180° = 900°"); pic("p-sand-3"); slide("squeeze", 1f); tick(300); need("5 × 180° − 360° = 540°"); pic("p-sand-4"); tapOn("Go on"); need("two half turns"); need("5 × 180° − 360° = (5 − 2) × 180°"); pic("p-sand-5"); tapOn("Go on"); close(h, Fam.INSIDE, keep = "5 × 180° − 360° = 540°") }

    @Config(qualifiers = SHORT) @Test fun p_shortQuestions() { var i = 20; for (f in Fam.ALL) for (l in listOf(0.2, 0.8)) { i++; val q = Make.one(f, Random(i), l); val h = alone(seed = i) { AskView(it, q) { it.done() } }; fits("$f $l"); shoot("shortq-$f-$l"); if (q.choices.isEmpty()) { type(q.answer); tapOn("Done", ms = 2600) } else { tapOn(q.choices.first { it.first == q.answer.substringBefore(' ') }.second); if (q is Pave && q.why) { fits("$f why"); shoot("shortq-$f-$l-why"); tapOn(q.reasons[0].second) }; tick(2600) }; fits("$f $l answered", "Go on"); shoot("shortq-$f-$l-right"); assertEquals(1, h.answers.size) } }
    @Config(qualifiers = SHORT) @Test fun p_shortGame() { for (l in listOf(0.05, 0.25, 0.45, 0.62, 0.95)) { open(Mode.PLAY, level = l, seed = 7); fits("game $l"); shoot("shortg-$l"); when { l < 0.1 -> { type("9"); tapOn("Done", ms = 3000) }; l < 0.5 -> { val best = Share.ways(crate()).single(); share(best); fits("full $l"); shoot("shortg-$l-full"); tapOn("Lay the floor", ms = 3200) }; l < 0.7 -> { tapOn("Turn stone 1"); tapOn("Lay the stones", ms = 3000) }; else -> { tapOn("Heap 2"); tapOn("Lay them all", ms = 3600) } }; fits("dawn $l", "Stop here"); shoot("shortg-$l-dawn") } }
    @Config(qualifiers = SHORT) @Test fun p_shortProve() { open(Mode.PROVE, seed = 4, depth = 2); fits("log"); type("20"); tapOn("Done", ms = 2400); fits("corner"); shoot("shortp-1"); type("20"); tapOn("Done", ms = 900); fits("half", "Go on"); tapOn("Go on"); fits("ball"); shoot("shortp-2"); type("20"); tapOn("Done", ms = 1800); fits("flat", "What if all"); shoot("shortp-3"); tapOn("What if all", ms = 1500); fits("six", "Go on") }
    /** The first tasks of someone who comes back, and what they turn into, on the shortest phone and with big letters. */
    private fun deep(where: String) { fun whole(name: String, vararg t: String) { fits("$where $name", *t); shoot("$where-$name") }
        open(Mode.TEACH, "round-island", depth = 3, seed = 3); whole("fog", "Sail on", "Swing 5°"); throughTheFog(1); whole("pushed")
        open(Mode.TEACH, "any-loop", depth = 4, seed = 3); whole("loop"); tapOn("Twice", ms = 4600); whole("loop-told", "Go on"); tapOn("Go on"); tapOn("Once", ms = 4600); tapOn("Go on"); tapOn("Show me some loops"); whole("loops")
        open(Mode.TEACH, "two-cuts", depth = 4, seed = 3); whole("cloth"); underTheCloth(1); whole("nine")
        open(Mode.TEACH, "one-more-peg", depth = 3, seed = 3); whole("band", "Take one off"); bandFor(1); whole("band-made")
        open(Mode.TEACH, "bend-path", depth = 3, seed = 3); whole("ten"); type("30"); hand(1700); whole("ten-no"); type("36"); hand(1700); whole("ten-yes", "Go on")
        open(Mode.TEACH, "ugly-tile", depth = 4, seed = 3); whole("dent", "Half turn"); repeat(2) { tapOn("Half turn", ms = 900) }; whole("dent-asked"); closing(); whole("dent-shut", "Go on") }
    private fun closing() { val three = worth(Regex("([^|]*) \\+ \\?").find(words())!!.groupValues[1]).toInt(); type("${360 - three}"); hand(3600) }
    @Config(qualifiers = SHORT) @Test fun p_shortDeep() = deep("shortd")
    @Test fun p_bigDeep() { font = 1.3f; deep("bigd") }
    @Config(qualifiers = SHORT) @Test fun p_shortWays() { open(Mode.TEACH, "two-cuts", depth = 3, seed = 6); tapOn("Cut Asha", ms = 900); tapOn("Cut Dev", ms = 900); fits("totals"); shoot("shortw-cut"); tapOn("Dev", ms = 900); for (i in 1..6) tapOn("Tip $i at the middle", ms = 120); tick(1000); fits("disc", "Go on"); shoot("shortw-disc"); tapOn("Go on"); for (i in 2..7) if (sees("Cut to corner $i")) tapOn("Cut to corner $i"); tick(900); fits("seven"); shoot("shortw-seven")
        open(Mode.TEACH, "ugly-tile", depth = 3, seed = 6); tapOn("No", ms = 900); fits("swing"); repeat(3) { tapOn("Half turn", ms = 900) }; tick(3000); fits("floor", "Go on"); shoot("shortw-floor"); tapOn("Go on"); tapOn("Corner 1"); fits("grip"); shoot("shortw-grip")
        open(Mode.TEACH, "bend-path", depth = 2, seed = 6); tapOn("10 copies", ms = 5000); fits("ring", "Go on"); tapOn("Go on"); tapOn("Bend left"); fits("bend"); shoot("shortw-bend"); open(Mode.TEACH, "any-loop", depth = 3, seed = 4); tapOn("Try a curl", ms = 5000); fits("loop", "Go on"); shoot("shortw-loop") }
}
