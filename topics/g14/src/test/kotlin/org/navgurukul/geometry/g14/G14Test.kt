package org.navgurukul.geometry.g14

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.bench.Heard
import org.navgurukul.geometry.bench.TopicBench.Companion.SHORT
import org.robolectric.annotation.Config
import org.navgurukul.geometry.bench.TopicBench
import org.navgurukul.geometry.bench.dragOn
import org.navgurukul.geometry.bench.letGo
import org.navgurukul.geometry.bench.roundOn
import org.navgurukul.geometry.bench.offers
import org.navgurukul.geometry.bench.sees
import org.navgurukul.geometry.bench.tapOn
import org.navgurukul.geometry.bench.twistOn
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.geo.Tilt
import org.navgurukul.geometry.kit.Mode
import org.navgurukul.geometry.kit.Stage
import kotlin.random.Random

class G14Test : TopicBench(G14) {
    private fun seen(): Seen = rule.onAllNodes(SemanticsMatcher("shows") { it.config.getOrNull(Shown) != null }).fetchSemanticsNodes().let { assertTrue("no scene on screen: ${words()}", it.isNotEmpty()); it.first().config[Shown] as Seen }
    /** A picture, and a check that there are at most two sentences and that they keep to their place. */
    private fun look(name: String) { if (pics) shoot(name); tick(300); if (pics) shoot(name); if (font > 1f) return; val n = rule.onAllNodes(hasTestTag("words")).fetchSemanticsNodes().firstOrNull() ?: return; val high = n.size.height / 2
        val text = n.children.joinToString(" / ") { c -> c.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text } ?: c.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString() ?: "" }; if (high > 79) tall += "$name: $high dp for '$text'"
        val count = Regex("[.?!](?=\\s|$)").findAll(text.replace("...", "")).count(); if (count > 2) tall += "$name: $count sentences in '$text'" }
    private val tall = ArrayList<String>()
    @After fun wordsKeepTheirPlace() { assertTrue(tall.joinToString("\n"), tall.isEmpty()); assertTrue(slid.joinToString("\n"), slid.isEmpty()) }
    /** Where the picture of the scene stands on the screen, and how large it is drawn. */
    private fun stands(): Pair<Any?, List<Float>> { val s = seen(); val o = rule.onNodeWithTag("scene").fetchSemanticsNode().positionInRoot + s.at(P.O); return s.what to listOf(o.x, o.y, s.at(P(10, 0)).x - s.at(P.O).x) }
    /** One stroke, and a check before the finger lifts: what it aims at has not slid away under it, not even when the scene got lower and its picture moved with its middle. */
    private fun steady(stroke: () -> Unit) { val (what, was) = stands(); stroke(); val (now, new) = stands(); if (what == now && was.zip(new).any { (a, b) -> kotlin.math.abs(a - b) > 0.6f }) slid += "the picture moved from $was to $new under the finger: ${words().take(140)}"; letGo() }
    /** A slow finger, unless told otherwise: many small steps, so that nothing may snap back on every one of them. */
    private fun drag(from: Offset, to: Offset, steps: Int = 60) = steady { dragOn("scene", steps, hold = true) { from to to } }
    private fun touch(p: P) { val o = seen().at(p); steady { dragOn("scene", 1, hold = true) { o to o + Offset(1f, 0f) } } }
    /** Pulls the film round its pin. */
    private fun around(pin: P, by: Double, r: Float = 170f) { val s = seen(); val c = s.at(pin); val m = s.at(P.O); val from = if ((m - c).getDistance() < 60f) 200.0 else dirOf(m - c) - by / 2; steady { roundOn("scene", by, from, r, hold = true) { c } } }

    private fun pullTo(pin: P, to: Double, table: () -> Turntable = { seen().what as Turntable }) { repeat(4) { val gap = to - table().turn; if (kotlin.math.abs(gap) > 1) { around(pin, gap); tick(900) } } }

    // ------------------------------------------------------------------------------------------------ play-throughs: each reads what is on the screen and does what a learner would do there

    override val walks: Map<String, (Heard) -> Unit> = mapOf("two-sheets" to { h -> playSheets(h) }, "draw-trail" to { h -> playTrails(h) }, "last-ghost" to { h -> playGhosts(h) }, "glass-on-wall" to { h -> playGlass(h) }, "two-strings" to { h -> playStrings(h) })
    private var pics = true; private var goer = 0; private var pane: Pane? = null; private var tries = 0; private var missed = 0; private var hinted = false
    /** Goes on from scene to scene until the end. [go] gets the scene and how often this beat has come up, from 0. */
    private fun play(h: Heard, x: String?, go: (s: Seen, times: Int, snap: (String) -> Unit) -> Unit) { val seen = HashMap<String, Int>(); var i = 0; pics = x != null; goer = 0; pane = null; missed = 0; hinted = false
        while (!h.done) { assertTrue("no end in sight: ${onScreen()}", i++ < 90); val s = seen(); val n = seen.merge(s.beat, 1, Int::plus)!! - 1; go(s, n) { w -> look("$x-${"%02d".format(i)}$w") } }; pics = true }
    /** Turns a pinned film to [to], with the keys or with a finger. */
    private fun turnTo(t: Turntable, to: Double, keys: Boolean, anti: String = "Turn anticlockwise", clock: String = "Turn clockwise") { if (keys) repeat(kotlin.math.round(kotlin.math.abs(to - t.turn) / 15).toInt()) { tapOn(if (to > t.turn) anti else clock, ms = 60) } else pullTo(t.pin!!, to) { t }; tick(700) }
    private fun Seen.k() = (at(P(1, 0)) - at(P.O)).x / 2f
    private fun tap(p: P) = touch(p)
    /** Draws along these places with one finger. */
    private fun trace(ps: List<P>) { val s = seen(); val c = rule.onNodeWithTag("scene").fetchSemanticsNode().positionInRoot; rule.onRoot().performTouchInput { down(s.at(ps[0]) + c) }; tick(16); for (p in ps.drop(1)) { rule.onRoot().performTouchInput { moveTo(s.at(p) + c) }; tick(16) }; rule.onRoot().performTouchInput { up() }; tick(300) }

    /** [x] names the pictures; without it none are taken. */
    @Suppress("UNCHECKED_CAST") private fun playSheets(h: Heard, x: String? = null) = play(h, x) { s, n, snap -> val keys = h.still; snap("-${s.beat}"); when (s.beat) {
        "PUSH" -> { assertTrue("nothing to do yet", !offersNow("Next")); if (keys) { repeat(3) { tapOn("Film right", ms = 100) }; tapOn("Film up"); snap("b"); tapOn("A dot at the top left"); snap("c"); tapOn("A dot at the bottom right") } else { val a = s.at(P(-20, -20)); drag(a, a + Offset(125f, -80f), 60); snap("b"); touch(P(-90, 60)); snap("c"); touch(P(100, -70)) }; snap("d"); assertTrue(words(), sees("same")); tapOn("Next") }
        "PIN" -> { if (keys) tapOn("Pin at the left") else touch(P(-60, 30)); snap("b"); val t = seen().what as Turntable; turnTo(t, if (keys) -15.0 else -34.0, keys); if (keys) turnTo(t, -30.0, true); snap("c"); assertTrue(words(), sees("Rings")); turnTo(t, -90.0, keys); snap("d"); assertEquals(-90.0, t.turn, 1e-6); tapOn("Next") }
        "KEEP" -> { val spots = s.more as List<P>; val t = s.what as Turntable; val far = (1..4).maxBy { spots[it] far spots[0] }; assertEquals("every dot can be pinned without a finger", 5, listOf("the blue dot", "the orange square", "the green triangle", "the purple diamond", "the red dot").count { offers("Pin on $it") })
            if (keys) { tapOn("Pin on the green triangle"); turnTo(t, 60.0, true); snap("b"); assertTrue(sees("travels too")); tapOn("Pin on the red dot") } else { touch(spots[1]); around(spots[1], 60.0); snap("b"); assertTrue(sees("travels too")); val w = seen(); drag(w.at(spots[1]), w.at(spots[0]) + Offset(0f, 68f * w.k()), 60) }
            snap("c"); touch(spots[if (keys) far else far % 4 + 1]); snap("d"); turnTo(t, 90.0, keys); tick(400); snap("e"); assertEquals(words(), keys, sees("shorter its trail")); tapOn("Next") }
        "EVEN" -> { val (red, blue) = s.more as List<P>; val t = s.what as Turntable; if (keys) tapOn("Pin near the red dot") else touch(red + (red - blue).left.unit * 30.0); snap("b"); turnTo(t, if (keys) -90.0 else 90.0, keys); snap("c"); val a = h.answers.single(); assertEquals("find-pin", a.family); assertEquals(words(), "nearer to red", a.given); assertTrue(words(), sees("Blue") && sees("further")); assertTrue(!offersNow("Next"))
            if (keys) tapOn("Pin between the dots") else { val w = seen(); val c = t.pin!!; val m = mid(red, blue) + (blue - red).left.unit * 45.0; drag(w.at(c), w.at(m) + Offset(0f, 68f * w.k()), 60) }; snap("d"); assertEquals("the pin goes to a place as far from both", t.pin!! far red, t.pin!! far blue, 1e-6); turnTo(t, 90.0, keys); snap("e"); assertTrue(words(), sees("as far from red")); assertEquals(1, h.answers.size); tapOn("Next") }
        "TWICE0" -> { val w = s.more as There; assertTrue(w.whole.way == org.navgurukul.geometry.core.geo.Move.Way.SLIDE); tapOn(if (keys) "Only slid" else "Home again"); assertEquals(keys, h.answers.single().correct) }
        "TWICE1", "TWICE2" -> { val w = s.more as There; val t = s.what as Turntable; val to = if (s.beat == "TWICE1") w.deg else -w.deg; if (n == 0 && s.beat == "TWICE1" && !keys) { turnTo(t, -to * 0.5, false); snap("b"); assertTrue(words(), sees("other")); turnTo(t, to * 0.5, false); snap("c") }; turnTo(t, to, keys) }
        "TWICE3" -> { assertTrue(words(), sees("same trip")); tapOn("Next") }
        "READY" -> { if (n == 0 && !keys) twistOn("scene", 7.0, by = Offset(20f, 10f)) else { tapOn("Drop it", ms = 200); if (x != null) shoot("$x-fall$n"); tick(700) } }
        "ASK" -> { val d = s.what as Drop; val told = if (n % 2 == 0) keys else !keys; tapOn(if (d.slid == told) "No, none did" else "Yes, one did"); assertEquals("which-move", h.answers.last().family); assertEquals(told, h.answers.last().correct); assertTrue("no wrong idea says so: ${h.answers.last()}", h.answers.last().bugAnswers.isEmpty()); tick(1200) }
        "TAP" -> { val d = s.what as Drop; val c = d.c; if (c == null) { if (keys) tapOn("Dot A") else touch(P(30, 20)) } else if (n < 3) { touch(P(if (c.x > 0) c.x - 70 else c.x + 70, c.y)); tick(900); assertEquals(words(), "MISSED", seen().beat) } else if (keys) for (w in listOf("Dot A", "Dot B", "Dot C", "Dot D")) { if (seen().beat == "TAP" && offers(w)) { tapOn(w, ms = 1500); if (seen().beat == "MISSED") tapOn("Try another place", ms = 900) } } else { touch(c + P(9, 6)); tick(1300); assertEquals(words(), "HOME", seen().beat) }; tick(1300) }
        "MISSED" -> if ((s.what as Drop).slid) tapOn("Push it back", ms = 1400) else tapOn("Try another place", ms = 900)
        "HOME" -> if (s.what is Drop) tapOn(if (sees("Once more")) "Once more" else "Next") else { assertTrue(words(), sees("pin") || sees("centre")); tapOn("Next") }
        "PICK" -> { val f = s.what as Flags; if (n == 0) { assertTrue(!offersNow("Turn it back")); touch(mid(f.ps[0], f.image[0]) * 20.0); snap("b"); tapOn("Show dots"); snap("c") } else if (n == 1 && !keys) touch((f.pin + P(if (f.pin.x > 0) -3 else 3, 0)) * 20.0) else if (keys) { tapOn("Pin right", ms = 60); tapOn("Pin left", ms = 60); touch(f.pin * 20.0) } else { assertTrue("who keeps missing is helped: ${words()}", sees("middle of the rings")); touch(f.pin * 20.0 + P(8, -6)) }; tapOn("Turn it back", ms = 1600) }
        "MISS" -> tapOn("Move the pin", ms = 900)
        "STAYED" -> { assertTrue(!offersNow("Keep this")); tapOn("Side AB"); snap("b"); tapOn("Side BC"); tapOn("Corner C"); snap("c"); tapOn("Keep this") }
        else -> tick(500) } }
    @Test fun m_twoSheets() { for ((seed, still) in listOf(3 to false, 4 to true)) for (depth in 1..3) { val h = open(Mode.TEACH, "two-sheets", seed = seed + depth, still = still, depth = depth); val x = "sheets$depth${if (still) "s" else ""}"; playSheets(h, x)
        assertTrue(words(), h.done); assertTrue(h.answers.size >= 4); assertEquals("find-pin", h.answers[if (depth == 1) 1 else 2].family); println("SAY $x ${h.answers.map { it.family + ":" + it.given + "/" + it.rightAnswer }}") } }

    private fun playTrails(h: Heard, x: String? = null) = play(h, x) { s, n, snap -> val keys = h.still; val i = goer; if (s.beat != "DRAW1") snap("-${s.beat}"); when (s.beat) {
        "SPOT0" -> { val c = s.what as Pair2; val o = c.c!!; assertTrue(!offersNow("Check")); if (keys && o.len > 3) { tapOn("Middle of the floor"); tapOn("Spot up") } else tap(o + P(2, 2)); snap("b"); tapOn("Check", ms = 1300); assertEquals(words(), "SPOT1", seen().beat) }
        "SPOT1" -> { val c = s.what as Pair2; if (n >= 1) assertTrue("who keeps missing is helped: ${words()}", sees("ring")); if (n >= 2) { tap(c.c!! + P(0.4, 0.3)); tapOn("Check", ms = 1300) } else tap(c.c!! + listOf(P(-2.4, 1.4), P(1.6, -2.6))[n]).also { tapOn("Check", ms = 1300) } }
        "SPOT2" -> tapOn("Next")
        "DRAW0" -> { val g = s.what as Goer; assertTrue(!offersNow(g.go)); val pick = keys || i == 1; val e = if (g.name == "door") g.move.apply(g.marks[1]) - g.marks[1] else null; goer++
            if (pick) { tapOn(if (keys) "Mark 1" else "Show me three"); snap("b"); tapOn(if (keys) "B" else right(g, 0)); if (sees("Show me three")) tapOn("Show me three"); tapOn(if (keys) "A" else right(g, 1)) }
            // At the door the learner draws two straight trails that are the same: a slide.
            else if (e != null) { drag(s.at(g.marks[0]), s.at(g.marks[0] + e * 0.8), 60); snap("b"); drag(s.at(g.marks[1]), s.at(g.marks[1] + e * 0.8), 60) } else { trace(g.trail(0)); trace(g.trail(1)) }
            snap("c"); tapOn(g.go, ms = 700); if (x != null) shoot("$x-$i-go"); tick(1500)
            val a = h.answers.last(); assertEquals("which-move", a.family); if (!keys) { assertEquals(words(), e == null, a.correct); assertEquals(words(), e == null && !pick, sees("You drew it right")); assertEquals(words(), pick, sees("you chose")) }; if (e != null && !keys) { assertEquals("slide", a.given); assertTrue("a trail drawn straight is not that wrong idea", a.bugAnswers.isEmpty()) } }
        "SHOWN" -> { val g = s.what as Goer; if (!keys) { val w = seen(); assertEquals(1.0, w.more as Double, 0.0); drag(w.at(g.move.apply(g.marks[1])), w.at(g.trail(1)[12]), 60); snap("b"); assertEquals("a slow finger pulls it half way back", 0.5, seen().more as Double, 0.12) }; tapOn("Next") }
        "SORT" -> { val c = s.what as Pair2; if (n % 2 == 0) tapOn(if (c.twins) "Twin trails" else "Round one spot") else if (!keys) { val m = s.at(P.O); drag(m, m + Offset(if (c.twins) 260f else -260f, 0f)) } else tapOn(if (c.twins) "Round one spot" else "Twin trails"); tick(1300); snap("b"); assertEquals(n % 2 == 0, h.answers.last().correct); tapOn("Next") }
        else -> tick(500) } }
    /** The card with the true trail of this mark. */
    private fun right(g: Goer, i: Int): String { val t = g.trail(i); val c = rule.onAllNodes(SemanticsMatcher("cards") { n -> n.config.getOrNull(SemanticsProperties.ContentDescription)?.any { Regex("^[ABC]: ").containsMatchIn(it) } == true }).fetchSemanticsNodes().map { it.config[SemanticsProperties.ContentDescription].first() }; assertEquals(3, c.size); val all = g.three(i); assertTrue(all[0] == t); val say = sayTrail(t); return c.single { it.endsWith(": $say") } }
    @Test fun m_drawTrail() { for ((seed, still) in listOf(3 to false, 8 to false, 4 to true)) for (depth in 1..2) { val h = open(Mode.TEACH, "draw-trail", seed = seed + depth, still = still, depth = depth); val x = "trail$depth-$seed"; playTrails(h, x)
        assertEquals(if (depth == 1) 4 + 3 else 1 + 2 + 4, h.answers.size); assertEquals(if (depth == 1) "which-move" else "find-pin", h.answers.first().family); assertTrue("it tells what was done: ${h.keep}", h.keep!!.example.contains("door") == (depth == 1)); println("SAY $x ${h.answers.map { it.family + ":" + it.given + "/" + it.rightAnswer }}") } }

    private val things = listOf("the lamp", "the plant", "the stool")
    private fun playGhosts(h: Heard, x: String? = null) = play(h, x) { s, n, snap -> snap("-${s.beat}"); val deg = sees("90°"); when (s.beat) {
        "UNSAID0", "UNSAID1", "UNSAID2" -> { val q = s.what as Silent; val i = s.beat.last() - '0'; val ok = i != 1; tapOn(if (ok) q.gap.words else Gap.ALL.first { it != q.gap.words }); snap("b"); assertEquals(words(), ok, h.answers.last().correct); assertTrue(words(), sees(if (ok) "Yes" else "obody said")); tapOn("Next") }
        "SAY0" -> { val r = s.what as Room3; assertTrue(!offersNow("Do it")); tapOn("${r.goal.much} squares"); snap("b"); assertEquals(16, seen().more); tapOn("Do it", ms = 1500); snap("c"); assertTrue(words(), sees("which way")); tapOn(Order.WAYS[r.goal.way!!]); snap("d"); assertEquals(1, seen().more); tapOn("Do it", ms = 500); if (x != null) shoot("$x-go"); tick(1000); assertTrue(seen().beat.startsWith("HOME")) }
        "SAY1" -> { val r = s.what as Room3; val way = if (r.goal.way == 1) "Turn anticlockwise" else "Turn clockwise"; val f = things[r.pins.indexOf(r.goal.pin!!)]; tapOn(if (deg) "90°" else "quarter"); snap("b"); tapOn(way); snap("c"); tapOn(way); tapOn(f); snap("d"); assertEquals(2, seen().more); tapOn(if (way == "Turn clockwise") "Turn anticlockwise" else "Turn clockwise"); tapOn("Do it", ms = 1500); snap("e"); assertTrue(sees("not the")); tapOn(way); tapOn("Do it", ms = 1700); assertTrue(words(), seen().beat.startsWith("HOME")) }
        "SAY2" -> { val r = s.what as Room3; if (h.still) tapOn(things[r.pins.indexOf(r.goal.pin!!)]) else tap(r.goal.pin!!); snap("b"); tapOn(if (sees("180°")) "180°" else "half"); snap("c"); assertEquals(1, seen().more); tapOn("Do it", ms = 1700) }
        "HOME0", "HOME1", "HOME2" -> tapOn("Next")
        "BET" -> { val q = s.what as EnoughSaid; val ok = n != 1; tapOn(if (ok) mapOf("1" to "One", "2" to "Two", "many" to "Many").getValue(q.answer) else if (q.answer == "1") "Many" else "One"); snap("b"); assertEquals(ok, h.answers.last().correct); if (!q.order.spin) assertTrue("every ghost of a slide is in sight", (seen().more as List<*>).all { it as P; kotlin.math.abs(it.x) < 4.7 }); tapOn(if (sees("Next order")) "Next order" else "Keep this") }
        else -> tick(700) } }
    @Test fun m_lastGhost() { for ((seed, still) in listOf(3 to false, 8 to true)) for (depth in 2..3) { val h = open(Mode.TEACH, "last-ghost", seed = seed + depth, still = still, depth = depth); playGhosts(h, "ghost$depth-$seed"); assertEquals(if (depth == 3) 6 else 3, h.answers.size) } }

    private fun playGlass(h: Heard, x: String? = null) = play(h, x) { s, n, snap -> val keys = h.still; val anti = "Turn the glass anticlockwise"; val clock = "Turn the glass clockwise"; snap("-${s.beat}"); when (s.beat) {
        "WHICH" -> { val g = s.what as Trio; val i = if (keys) g.right else g.other; assertEquals("a nail in, and nothing to turn yet", false, offers(clock)); if (keys) tapOn("Outline ${'A' + i}") else touch(org.navgurukul.geometry.core.geo.centroid(g.outs[i].drop(1))); val a = h.answers.single(); assertEquals("spin-to", a.family); assertEquals(keys, a.correct); if (!keys) assertEquals(a.given, a.bugAnswers[Bug.WAY]) }
        "THERE" -> tapOn("Next")
        "TURN" -> { val g = s.what as Trio; val t = s.more as Turntable; if (!keys) { turnTo(t, -g.glass, false); snap("b"); assertTrue(words(), sees("other")) }; turnTo(t, g.glass, keys, anti, clock); assertEquals("THERE", seen().beat) }
        "PICK" -> { val g = s.what as Pane; val t = s.more as Turntable; val to = -g.deg; if (g === pane) tries++ else { pane = g; tries = 0 }; assertEquals("holes first, then any cross", h.answers.size == 2 && tries == 0 || h.answers.size == 3 && g.deg == 180.0 || h.depth == 2, g.whole); val few = sees("five"); val side = if (g.nail.x > 0) -2 else 2
            assertTrue("nothing to turn round yet", !offersNow(clock)); assertEquals("after two misses five places are left", g.whole && tries > 1, few); assertEquals(g.whole && !few, !sees("Hole 1"))
            val at = if (g.whole) listOf(g.nail + P(side, 1), g.nail + P(side, 0), g.nail)[tries] else if (tries == 0) g.holes.first { it != g.nail } else g.nail
            if (keys && g.whole && !few) { tapOn("A cross on the glass"); walkNail(t, at) } else tap(at); assertEquals("$at", at, t.pin); snap("b")
            fun quarter(to: Double) { if (keys) repeat(if (g.whole) 1 else 6) { tapOn(if (to > 0) anti else clock, ms = 100) } else pullTo(at, to) { t }; tick(700) }
            if (at == g.nail && !keys && !g.whole) { quarter(-to); snap("c"); assertEquals("OTHER", seen().beat) }; if (!keys) { around(at, to * 0.5, r = 200f); snap("d") }; quarter(to); assertEquals(words(), if (at == g.nail) "HOME" else "MISS", seen().beat); if (at != g.nail) assertTrue("the first nail missed, and that is what was heard", !h.answers.last().correct) }
        "MISS" -> tapOn("Pull the nail out"); "HOME" -> tapOn("Next"); else -> tick(500) } }
    /** Carries the nail with the arrows. */
    private fun walkNail(t: Turntable, to: P) { repeat(40) { val p = t.pin!!; if (p == to) return; tapOn(if (p.x < to.x) "Nail right" else if (p.x > to.x) "Nail left" else if (p.y < to.y) "Nail up" else "Nail down", ms = 40) } }
    @Test fun m_glass() { for ((seed, still) in listOf(3 to false, 8 to true)) for (depth in 1..2) { val h = open(Mode.TEACH, "glass-on-wall", seed = seed + depth, still = still, depth = depth); playGlass(h, "glass$depth-$seed"); assertEquals(3, h.answers.size) } }

    /** Three places well apart where the strings to a point and its twin match. */
    private fun fair(s: Spun, j: Int): List<P> { val (a, b) = listOf(s.a to s.a2, s.b to s.b2, s.c to s.c2)[j]; val d = (b - a).left.unit; val all = (-80..80).map { mid(a, b) + d * (it / 10.0) }.filter { kotlin.math.abs(it.x) < 6 && kotlin.math.abs(it.y) < 5.8 }; return listOf(all[all.size / 2], all.first(), all.last()) }
    /** Where the loose pin is, and which corner its strings are tied to: 0 A, 1 B, 2 C, −1 more than one. */
    private fun loose() = (seen().more as Pair<*, *>).let { it.first as P to it.second as Int }
    private fun plant(s: Spun, j: Int, n: Int, snap: (String) -> Unit) { for ((k, p) in fair(s, j).take(n).withIndex()) { tap(p + P(0.1, 0.1)); snap("p$k"); tapOn("Plant a flag") } }
    private fun playStrings(h: Heard, x: String? = null) = play(h, x) { s, n, snap -> val keys = h.still; val u = s.what as Spun; snap("-${s.beat}"); when (s.beat) {
        "THIRD0" -> { tapOn(if (keys) "Yes, always" else "No, not always"); assertEquals(keys, h.answers.single().correct) }
        "THIRD1" -> { assertTrue(!offersNow("Plant a flag")); val was = loose().first; tapOn("Pin up"); tapOn("Pin left"); assertTrue("the arrows carry the pin", loose().first far was > 0.4); if (keys) plant(u, 2, 2, snap) else { val w = seen(); val f = fair(u, 2); drag(w.at(P(0, 5)), w.at(f[0] - P(0, 1.5)), 60); snap("b"); assertTrue("dragging on to the row plants a flag: ${words()}", sees("One more")); tap(f[1]); tapOn("Plant a flag") }; assertEquals("THIRD2", seen().beat) }
        "THIRD2" -> { tapOn(if (keys) "O is halfway" else "A spin keeps"); assertEquals(!keys, h.answers.last().correct); if (keys) assertEquals("halfway", h.answers.last().bugAnswers[Bug.HALF]) }
        "THIRD3" -> tapOn("Next")
        "PIN" -> { val j = loose().second; if (j >= 0) { if (n == 0) assertTrue(!offersNow("Plant a flag")); if (j == 0 && !keys) { val m = fair(u, 0)[0]; val d = (u.a2 - u.a).unit; drag(s.at(m + d * 3.0), s.at(m - P(0, 1.5)), 60); snap("b"); assertTrue("dragging on to the row plants a flag", sees("somewhere else")); for (p in fair(u, 0).drop(1)) { tap(p); tapOn("Plant a flag") } } else { val was = loose().first; tapOn("Pin up"); tapOn("Pin left"); assertTrue("the arrows carry the pin", loose().first far was > 0.4); plant(u, j, if (j == 0) 3 else 2, snap) } }
            else { val own = sees("yours"); if (own && n % 2 == 0) assertTrue("nothing to turn before the pin has moved", !offersNow("Turn it")); if (own && keys && sees("Show A's row")) { tapOn("Show A's row"); snap("b"); hinted = true }; val miss = !own && missed++ % 2 == 0; val o = u.pin!!; val off = mid(u.a, u.a2) + P(0.9, 0.0); tap(if (miss) (if ((off far o) > 1.6) off else o + P(if (o.x > 0) -2.5 else 2.5, 0.0)) else u.pin!! + P(0.2, 0.1)); snap("c"); tapOn("Turn it", ms = 700); if (x != null) shoot("$x-turn$n"); tick(1200); if (own) assertEquals(if (hinted) 1 else 0, h.answers.last().hints); hinted = false; assertEquals(words(), if (miss) "MISS" else "HOME", seen().beat) } }
        "MISS" -> tapOn("Move the pin", ms = 900); "HOME" -> tapOn("Next")
        "NEVER" -> { tapOn(if (keys) "A slide" else "Not one move", ms = 1500); snap("b"); assertEquals(keys, h.answers.last().correct); tapOn("Keep this") }
        else -> tick(500) } }
    @Test fun m_strings() { for ((seed, still) in listOf(3 to false, 8 to true)) for (depth in 3..4) { val h = open(Mode.TEACH, "two-strings", seed = seed + depth, still = still, depth = depth); val x = "strings$depth-$seed"; playStrings(h, x); println("SAY $x ${h.answers.map { it.family + ":" + it.given + "/" + it.rightAnswer }}") } }

    /** Other rooms, dots and flags than the ones in the pictures, for every way in and every depth: no dead end, and the scene never moves under a finger, with plain letters or big ones. */
    @Test fun m_otherSeeds() { val real = org.navgurukul.geometry.kit.onSlip; val bad = ArrayList<String>(); try { for (seed in 11..16) { font = if (seed % 3 == 0) 1.3f else 1f; for (a in topic.info.approaches) for (d in a.depth) { val h = open(Mode.TEACH, a.id, seed = seed, depth = d, still = seed % 2 == 0); slid.clear(); watchSlips(); val where = "${a.id}, depth $d, seed $seed, letters $font"
        try { walks.getValue(a.id)(h); if (!h.done || h.keep == null) bad += "$where: never finished" } catch (e: Throwable) { bad += "$where: ${e.message?.take(500)} at ${e.stackTrace.filter { it.className.contains("G14Test") }.take(2).joinToString { "" + it.lineNumber }}" }; bad += slid.map { "$where: $it" }; slid.clear() } } } finally { font = 1f; org.navgurukul.geometry.kit.onSlip = real }; assertTrue(bad.joinToString("\n"), bad.isEmpty()) }
    /** The same on a small phone, where the scene is low and the words take more of it. */
    @Config(qualifiers = SHORT) @Test fun r_shortPhoneToTheEnd() { for (seed in 21..22) for (a in topic.info.approaches) for (d in a.depth) { val h = open(Mode.TEACH, a.id, seed = seed, depth = d, still = seed % 2 == 0); fits("${a.id} $d"); shoot("short-${a.id}-$d"); try { walks.getValue(a.id)(h) } catch (e: Throwable) { throw AssertionError("${a.id}, depth $d, seed $seed: ${e.message}", e) }; assertTrue(h.done) } }
    private val slid = ArrayList<String>()
    private fun watchSlips() { org.navgurukul.geometry.kit.onSlip = { px -> slid += "the scene moved ${px / 2} dp under the finger: ${words().take(120)}" } }
    /** Each way in asks something else at each depth. */
    @Test fun m_depthsOpenDifferently() { for (a in topic.info.approaches) { val first = a.depth.map { d -> open(Mode.TEACH, a.id, depth = d, seed = 9, still = true); shoot("depth-${a.id}-$d"); seen().beat + ": " + words() }; assertEquals("${a.id}: $first", first.size, first.map { it.substringBefore(":") }.toSet().size) }
        font = 1.3f; for (a in topic.info.approaches) for (d in a.depth) { open(Mode.TEACH, a.id, depth = d, seed = 9, still = true); fits("big ${a.id} $d"); shoot("bigdepth-${a.id}-$d") }; font = 1f }
    private fun offersNow(name: String) = rule.onAllNodes(SemanticsMatcher("can press $name") { n -> (n.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text } == name || n.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(name) == true) && n.config.getOrNull(SemanticsProperties.Disabled) == null && n.config.getOrNull(androidx.compose.ui.semantics.SemanticsActions.OnClick) != null }).fetchSemanticsNodes().isNotEmpty()

    /** Opens Ask on one given question. */
    private fun ask(q: Quest, still: Boolean = false, seed: Int = 5, depth: Int = 2): Heard { val h = Heard(); val st = Stage(Mode.ASK, World(), Random(seed), still, 0.6, report = { h.answers += it }, finish = { h.done = true }, topic = "g14", depth = depth, poser = { h.poses++; Look(tilt = 0.5) }); put { CompositionLocalProvider(LocalStill provides still) { AskView(st, q) { h.done = true } } }; return h }
    private fun places(s: String) = Regex("\\(([^,]+), ([^)]+)\\)").findAll(s.replace('−', '-')).map { P(it.groupValues[1].toDouble(), it.groupValues[2].toDouble()) }.toList()
    /** Gives this answer with the fingers. */
    private fun give(q: Quest, a: String) { when (q) { is SlideTo, is SpinTo, is FindPin -> for (p in places(a)) touch(p); is ReadSlide -> for ((n, w) in Regex("(\\d+) (\\w+)").findAll(a).map { it.groupValues[1].toInt() to it.groupValues[2] }) repeat(n) { tapOn("Trip $w", ms = 40) }
        is WhichMove -> tapOn(mapOf("slide" to if (sees("Translation")) "Translation" else "A slide", "spin" to if (sees("Rotation")) "Rotation" else "A spin", "neither" to "Neither").getValue(a)); is WhatStays -> tapOn(a.replaceFirstChar { it.uppercase() }); is EnoughSaid -> tapOn(mapOf("1" to "One", "2" to "Two", "many" to "Many").getValue(a)) }
        if (sees("Done") && (q is SlideTo || q is SpinTo || q is FindPin || q is ReadSlide)) tapOn("Done", ms = 300) }

    @Test fun n_askRightAndWrong() { val r = Random(21); val w = World(); val qs = listOf(Make.slideTo(r, true, true, false, true, "tile"), Make.slideTo(r, false, false, true, true, "raft"), Make.slideTo(r, true, false, false, false, "label"), Make.readSlide(r, false, true, false, "tray mat"), Make.readSlide(r, true, false, false, "stamp"), Make.readSlide(r, true, true, true, "tile"), Make.spinTo(r, true, 90), Make.spinTo(r, false, 180), Make.spinTo(r, true, 0), Make.findPin(r, true, false, true, false), Make.findPin(r, true, false, false, true), Make.findPin(r, false, true, true, false)) +
            WhichMove.How.entries.map { Make.whichMove(r, it, false, "poster") } + Make.whichMove(r, WhichMove.How.SPUN, true, "map piece") + Claim.entries.flatMap { listOf(WhatStays(true, it, true), WhatStays(false, it, false)) } + listOf(EnoughSaid(Order(true, 90, null), true, "Asha", "cupboard"), EnoughSaid(Order(true, 180, null), false, "Ravi", "piano"), EnoughSaid(Order(true, 90, 1, false), true, "Meera", "ticket desk"), EnoughSaid(Order(false, 3, null), true, "Sam", "lab bench"), EnoughSaid(Order(false, null, 2), true, "Sam", "desk"))
        for ((i, q) in qs.withIndex()) { val n = "ask-${q.family}-$i"; val h = ask(q, depth = 1 + i % 3); look(n); give(q, q.answer); shoot("$n-b"); tick(2200); look("$n-c"); assertEquals("$n $q", q.answer, h.answers.single().given); assertTrue(h.answers.single().correct); if (h.poses > 0) assertTrue(h.answers.single().look != null); tapOn("Done"); assertTrue(h.done)
            for ((b, a) in q.bugAnswers) { val g = ask(q, still = b == Bug.WAY, depth = 2); give(q, a); tick(2200); look("$n-$b"); assertEquals("$n $b", a, g.answers.single().given); assertTrue(!g.answers.single().correct); tapOn("Done"); assertTrue(g.done) } } }

    @Test fun o_repairs() { for (still in listOf(false, true)) for (b in Bug.ALL) { val h = open(Mode.REPAIR, b, suspect = b, still = still, seed = 3); val x = "mend-$b${if (still) "-s" else ""}"; look("$x-1")
        if (b == Bug.ROUND) { if (still) repeat(6) { tapOn("Round clockwise", ms = 60) } else { roundOn("scene", -100.0, 180.0, 250f) { seen().at(P.O) }; roundOn("scene", -90.0, 80.0, 250f) { seen().at(P.O) } }; look("$x-2"); tapOn(if (still) "Yes, it turned" else "No, it did not"); look("$x-3"); tapOn("And on a turning table?"); repeat(6) { tapOn("Round anticlockwise", ms = 60) }; tick(400); look("$x-4"); tapOn("One question") }
        else { var n = 0; while (seen().beat.startsWith("DO")) { n++; val table = seen().what as Turntable; val pin = seen().more as P?
            if (pin != null) { val to = when (b) { Bug.WAY, Bug.HALF -> if (n == 1) (if (b == Bug.HALF) 180.0 else 90.0) else if (b == Bug.HALF) 90.0 else -90.0; else -> -90.0 }; if (still) repeat((kotlin.math.abs(to) / 15).toInt()) { tapOn(if (to > 0) "Turn anticlockwise" else "Turn clockwise", ms = 60) } else { around(pin, to * 0.4); shoot("$x-$n-m"); pullTo(pin, to, { table }) } }
            else if (sees("Push it on")) { if (still) repeat(9) { if (sees("Push it on")) tapOn("Push it on", ms = 60) } else { val s = seen(); val d = when (b) { Bug.GAP -> P(6, 0); Bug.MIRROR -> P(6, -2); else -> P(5, 5) }; drag(s.at(P(-3, 0)), s.at(P(-3, 0) + d * 0.55)); shoot("$x-$n-m"); drag(s.at(P(-3, 0)), s.at(P(-3, 0) + d * 0.7)) } }
            else { tapOn(if (b == Bug.MIRROR) "Flip it over" else "Let it turn", ms = 700); shoot("$x-$n-m"); tick(900) }
            tick(700); look("$x-$n-z"); assertEquals("$x $n", "DID", seen().beat); if (sees("One question")) { tapOn("One question"); break }; tapOn("Next") } }
        val q = seen().what as Quest; assertTrue(q.shows(b)); look("$x-q"); give(q, if (still) q.bugAnswers.getValue(b) else q.answer); tick(2400); look("$x-r"); assertEquals(!still, h.answers.single().correct); if (still) assertEquals(h.answers.single().given, h.answers.single().bugAnswers[b]); tapOn("Done"); assertTrue(h.done) } }

    /** Sets the crew's move on the stage: by finger, or with the buttons alone. */
    private fun plan(b: Board, a: Act, still: Boolean) { if (b.level >= 3) tapOn(a.how.words); val s = seen()
        if (still) { val w = if (a.how == Swing.PUSH) "Push" else "Bolt"; val x = if (a.how == Swing.PUSH) a.at.x / 2 else a.at.x; tapOn("$w right"); tapOn("$w left"); val y = if (a.how == Swing.PUSH) a.at.y / 2 else a.at.y; repeat(kotlin.math.abs(x)) { tapOn(if (x > 0) "$w right" else "$w left", ms = 40) }; repeat(kotlin.math.abs(y)) { tapOn(if (y > 0) "$w up" else "$w down", ms = 40) } }
        else if (a.how == Swing.PUSH) { fun from(d: Int) = if (d > 0) -3.0 else if (d < 0) 3.0 else 0.0
            val f = P(from(a.at.x), from(a.at.y)); drag(s.at(f), s.at(f + a.at.p)) } else touch(a.at.p) }
    private fun place(b: Board, two: Boolean, still: Boolean) { val all = (-3..3).flatMap { x -> (-3..3).map { cross(x, it) } }.filter { it !in b.props && b.act.on(it).let { q -> q.cross && onStage(q) } }; val pair = all.flatMap { p -> all.map { p to it } }.first { (p, q) -> p != q && (Dark.second(b.props + p + q, b.act) != null) == two }
        for (h in listOf(pair.first, pair.second)) if (still) tapOn("Cross ${h.x / 2}, ${h.y / 2}") else touch(h.p) }
    private fun scene(x: String, win: Boolean, still: Boolean): Board { val b = seen().what as Board; look("$x-1")
        when (b.level) { 7 -> place(b, win, still); 6 -> { val t = b.act.on(b.props[2]); if (win) { if (still) tapOn("Cross ${t.x / 2}, ${t.y / 2}") else touch(t.p) } else touch(P(if (t.p.x > 0) t.p.x - 1 else t.p.x + 1, t.p.y)) }
            else -> plan(b, if (win) b.act else if (b.act.how == Swing.PUSH) Act(Swing.PUSH, b.act.at + cross(if (b.act.at.x > 0) -1 else 1, 0)) else if (b.level == 3) b.act.copy(how = if (b.act.how == Swing.LEFT) Swing.RIGHT else Swing.LEFT) else b.act.copy(at = b.act.at + Half(if (b.act.at.x > 0) -1 else 1, 0)), still) }
        look("$x-2"); tapOn("Lights out!".takeIf { sees(it) } ?: "Lights!", ms = 900); shoot("$x-3"); tick(1800); look("$x-4"); assertEquals("LIT", seen().beat); assertEquals(words(), win, sees("Next scene")); return b }

    @Test fun p_gameEveryLevelWonAndLost() { for (l in 1..7) for (win in listOf(true, false)) { val h = open(Mode.PLAY, level = Dark.hard(l) / 0.95, seed = 20 + l, still = !win || l == 6); val x = "game$l-${if (win) "won" else "lost"}"; assertEquals(l, (seen().what as Board).level); scene(x, win, !win || l == 6); val a = h.answers.single(); assertEquals("$x ${a.given} for ${a.rightAnswer}", win, a.correct); println("SAY $x ${a.family}: ${a.given} / ${a.rightAnswer} bugs ${a.bugAnswers}"); tapOn(if (win) "Next scene" else "Run it again"); assertEquals("PLAN", seen().beat); if (l == 3 && win) { tapOn("A clue"); look("$x-clue") } } }
    /** Every level has a clue that says something, and a scene lit with its help counts as helped. */
    @Test fun p_gameClues() { val said = HashSet<String>(); for (l in 1..7) { val h = open(Mode.PLAY, level = Dark.hard(l) / 0.95, seed = 40 + l); val b = seen().what as Board; val x = "clue$l"; val before = words(); tapOn("A clue"); look("$x-c"); assertTrue(words(), words() != before); said += words(); if (l == 7) { tapOn("More"); look("$x-more") }; assertTrue(!sees("A clue") && !sees("More")); scene(x, true, false); assertEquals(if (l == 7) 2 else 1, h.answers.single().hints); assertTrue(h.answers.single().correct); assertEquals(b, seen().what) }; assertEquals(7, said.size) }
    /** At the last level nothing is lost and nothing is refused in silence. */
    @Test fun p_gameLastLevelIsKind() { val all = (-3..3).flatMap { x -> (-3..3).map { cross(x, it) } }; for (seed in 20..60) { open(Mode.PLAY, level = Dark.hard(7) / 0.95, seed = seed); if ((seen().what as Board).let { b -> all.any { it !in b.props && !b.may(it) } }) break }; val b = seen().what as Board; val free = all.filter(b::may); @Suppress("UNCHECKED_CAST") fun mine() = seen().more as List<Half>
        for (h in free.take(3)) touch(h.p); assertEquals("a third prop takes the place of the first", free.subList(1, 3), mine()); val off = all.first { it !in b.props && !b.may(it) }; touch(off.p); look("game7-off"); assertTrue(words(), sees("off")); assertEquals(free.subList(1, 3), mine()); touch(free[1].p); assertEquals(listOf(free[2]), mine())
        touch(free[2].p); place(b, false, false); val two = mine(); tapOn("Lights!", ms = 2700); look("game7-one"); tapOn("Run it again"); assertEquals("what was placed is still there", two, mine()); assertEquals("PLAN", seen().beat) }
    /** The lamp hung as if the floor had been turned over is told so. */
    @Test fun p_gameLampOnTheWrongSide() { var found = false; for (seed in 1..40) { if (found) break; open(Mode.PLAY, level = Dark.hard(6) / 0.95, seed = seed); val b = seen().what as Board; val h = (-3..3).flatMap { x -> (-3..3).map { cross(x, it) } }.firstOrNull(b::flipped) ?: continue; found = true; touch(h.p); tapOn("Lights out!", ms = 2700); look("game6-flipped"); assertTrue(words(), sees("wrong side")) }; assertTrue(found) }
    /** With big letters the words change height while the finger is still down. The bolt must stay where it was tapped. */
    @Test fun p_gameTapStaysPut() { for (l in 2..5) for (seed in 1..3) { val h = Heard(); val stage = Stage(Mode.PLAY, World(emptyMap()), Random(60 + seed), level = { Dark.hard(l) / 0.95 }, report = { h.answers += it }, topic = "g14"); put { CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) { G14.Play(stage) } }
            val b = seen().what as Board; plan(b, b.act, false); shoot("big-game$l"); tapOn("Lights out!", ms = 2700); assertEquals(h.answers.single().rightAnswer, h.answers.single().given) } }
    @Test fun p_gameWholeShow() { val h = open(Mode.PLAY, level = 0.1, seed = 5); for (i in 0 until 5) { val b = scene("show$i", i != 2, false); if (i == 2) { tapOn("Run it again"); if (seen().what is Board) { scene("show$i-b", false, false); tapOn("Another scene") } } else tapOn("Next scene"); println("SAY scene $i level ${b.level}") }
        look("show-end"); assertEquals("BOW", seen().beat); assertEquals(5, h.answers.size); tapOn("Take a bow"); assertTrue(h.done); assertTrue(h.keep!!.example, h.keep!!.example.startsWith("Four props in four lights")) }
    /** Who never got the lights right is not told so at the end. */
    @Test fun p_gameNothingWon() { val h = open(Mode.PLAY, level = 0.1, seed = 6, still = true); var i = 0; while (seen().beat != "BOW") { assertTrue(words(), i++ < 12); scene("dark$i", false, true); tapOn(if (sees("Another scene")) "Another scene" else "Run it again") }; assertTrue(h.answers.none { it.correct }); tapOn("Take a bow"); assertTrue(h.done); assertTrue(h.keep!!.example, !h.keep!!.example.contains("light")) }

    @Test fun q_proveRightAndWrong() { val seenKinds = HashSet<String>(); for (seed in 1..6) for (right in listOf(true, false)) { val h = open(Mode.PROVE, seed = seed, still = seed % 3 == 0); val x = "prove$seed-${if (right) "y" else "n"}"; var i = 0; fun spin() { assertTrue("nothing said yet", !offersNow("Done")); tapOn("Spin"); assertTrue("a spin, but how far is not said yet", !offersNow("Done")) }
        while (!h.done && i++ < 6) { val s = seen(); seenKinds += s.beat; look("$x-$i-a")
            if (s.beat.startsWith("ASK") && s.what is Wheel) { val w = s.what as Wheel; if (s.beat == "ASK0") { if (right) { tapOn("Slide"); look("$x-$i-b"); repeat(kotlin.math.abs(w.slide.x / 5).toInt()) { tapOn(if (w.slide.x > 0) "Trip right" else "Trip left", ms = 40) }; repeat(kotlin.math.abs(w.slide.y / 5).toInt()) { tapOn(if (w.slide.y > 0) "Trip up" else "Trip down", ms = 40) } } else { spin(); tapOn(if (w.way > 0) "Quarter turn anticlockwise" else "Quarter turn clockwise") } } else { spin(); tapOn(if ((w.way > 0) == right) "Quarter turn anticlockwise" else "Quarter turn clockwise") }
                look("$x-$i-c"); tapOn("Done", ms = 700); shoot("$x-$i-d"); tick(1600); look("$x-$i-e"); assertEquals(right, h.answers.last().correct); if (!right) assertTrue("${h.answers.last()}", h.answers.last().given in h.answers.last().bugAnswers.values); tapOn("Next") }
            else if (s.what is Crane) { val c = s.what as Crane; val t = if (s.beat == "ASK0") c.quarter else c.half; if (right) t.forEach { touch(it) } else touch(if (s.beat == "ASK0") c.half.first() else c.quarter.first()); look("$x-$i-c"); tapOn("Done", ms = 700); shoot("$x-$i-d"); tick(1400); look("$x-$i-e"); assertEquals(right, h.answers.last().correct); tapOn("Next") }
            else { tapOn(if (s.what == "no") (if (right) "No, never" else "Yes, it could") else if (right) "Which way it faces" else "Where it stands"); tick(1600); look("$x-$i-e"); assertEquals(right, h.answers.last().correct); tapOn("Finish") } }
        assertTrue(words(), h.done); assertEquals(5, h.answers.size); assertEquals(0, h.answers.sumOf { it.hints }) } }

    @Config(qualifiers = SHORT) @Test fun r_shortPhone() { for (l in 1..7) { open(Mode.PLAY, level = Dark.hard(l) / 0.95, seed = 20 + l); val b = seen().what as Board; fits("game $l"); if (b.level < 6) { plan(b, b.act, false); fits("game $l planned") }; shoot("short-game$l") }
        for (b in Bug.ALL) { open(Mode.REPAIR, b, suspect = b); fits("repair $b"); shoot("short-$b") }
        for (seed in 1..3) { open(Mode.PROVE, seed = seed); fits("prove $seed"); if (sees("Slide")) { tapOn("Slide"); fits("prove slide"); shoot("short-prove$seed"); tapOn("Spin"); fits("prove spin") } else shoot("short-prove$seed") } }
    @Test fun s_posters() { for ((n, w, d) in listOf(Triple("small", 150, 110), Triple("wide", 320, 130))) { put(ms = 4000) { androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.size(w.dp, d.dp)) { G14.Poster(androidx.compose.ui.Modifier.fillMaxSize()) } }; shoot("poster-$n") } }

    @Test fun n_whatStaysCanBeTried() { for (spin in listOf(false, true)) for (c in listOf(Claim.PARALLEL, Claim.SAME_TRIP)) { val q = WhatStays(spin, c, true); val x = "try-${c.name}-$spin"; ask(q, seed = 5); look("$x-1"); val a = seen().more; val s = seen(); val m = Offset(360f, 560f); drag(m, m + Offset(90f, 160f)); look("$x-2"); assertTrue("$a", a != seen().more); if (spin) { val ps = Offset(400f, 560f); drag(ps, ps + Offset(-60f, -120f)); look("$x-2b") }; tapOn("Always"); tick(2400); look("$x-3") } }

    /** The learner turns the phone itself: the glass goes with it, the wall stays level. */
    @Test fun m_glassByTurningThePhone() { val ends = HashSet<String>(); for (way in listOf(1, -1)) { val t = androidx.compose.runtime.mutableStateOf<Tilt?>(Tilt(0.0, 60.0, 0.0)); open(Mode.TEACH, "glass-on-wall", seed = 4, depth = 1, tilting = t); val x = "phone$way"; look("$x-1"); val g = seen().what as Pane; tap(g.nail); look("$x-2")
        for (i in 1..18) { t.value = Tilt(0.0, 60.0, 5.0 * i * way); tick(64); if (i == 8) look("$x-3") }; tick(900); look("$x-4"); ends += seen().beat }; assertEquals(setOf("HOME", "OTHER"), ends) }

    @Test fun n_hints() { val rng = Random(12); val done = HashSet<String>(); var i = 0; while (done.size < 7 && i++ < 300) { val q = Make.near(rng, 0.2 + 0.1 * (i % 7), World()) as Quest; if (!done.add(q.family)) continue; val h = ask(q, seed = i); val x = "hint-${q.family}"; tapOn("Hint"); look("$x-1"); tapOn("More"); look("$x-2"); give(q, q.answer); assertEquals(2, h.answers.single().hints); assertTrue(h.answers.single().correct) }; assertEquals(7, done.size) }
}
