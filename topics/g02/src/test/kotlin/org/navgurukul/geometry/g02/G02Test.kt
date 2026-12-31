package org.navgurukul.geometry.g02

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config
import org.navgurukul.geometry.bench.Heard
import org.navgurukul.geometry.bench.TopicBench
import org.navgurukul.geometry.bench.sees
import org.navgurukul.geometry.bench.tapOn
import org.navgurukul.geometry.bench.words
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Mode
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.LocalTilt
import org.navgurukul.geometry.kit.geo.Tilt
import kotlin.math.abs
import kotlin.math.absoluteValue
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random

class G02Test : TopicBench(G02) {
    // ---- captions: two lines at normal letters, and one or two for the quieter words below

    private val tooLong = LinkedHashSet<String>(); private var captions = 0
    private fun long(where: String) { if (font > 1.01f) return
        for (n in rule.onAllNodes(SemanticsMatcher("words") { it.config.getOrNull(SemanticsProperties.Text) != null && it.config.getOrNull(SemanticsActions.GetTextLayoutResult) != null }, useUnmergedTree = true).fetchSemanticsNodes()) { if (n.boundsInRoot.top > 180) continue
            val out = ArrayList<TextLayoutResult>(); rule.runOnUiThread { n.config[SemanticsActions.GetTextLayoutResult].action?.invoke(out) }; val t = out.firstOrNull() ?: continue; captions++
            if (t.lineCount > 2) tooLong += "LONG $where: ${t.lineCount} lines: ${t.layoutInput.text.text}" } }
    @After fun captionsAreShort() { tooLong.forEach { println(it) }; assertTrue(tooLong.joinToString("\n"), tooLong.isEmpty()) }
    private fun snap(name: String): java.io.File { long(name); return shoot(name) }

    // ---- hands

    private fun named(name: String) = SemanticsMatcher("says '$name'") { n -> (n.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text } ?: "").contains(name) || (n.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString() ?: "").contains(name) }
    private val live = SemanticsMatcher("can be tapped") { it.config.getOrNull(SemanticsActions.OnClick) != null && !it.config.contains(SemanticsProperties.Disabled) }
    private fun ready(name: String) = rule.onAllNodes(live).fetchSemanticsNodes().any { named(name).matches(it) }
    private fun waits(name: String) { assertTrue("'$name' is not on screen: ${words()}", sees(name)); assertFalse("'$name' works before anything was done", ready(name)) }
    /** Quotes only colour words, so they are not on screen. */
    private fun plain(text: String) = text.replace(Regex("(?<![A-Za-z])'|'(?![A-Za-z])"), "")
    private fun see(text: String) = assertTrue("'$text' is not on screen: ${words()}", sees(plain(text)))
    /** Turns a finger round the middle of [tag] (its middle is [x], [y] of its size), [by] degrees anticlockwise from direction [from]. */
    private fun turn(tag: String, from: Double, by: Double, r: Float, x: Float = 0.5f, y: Float = 0.5f, lift: Boolean = true, steps: Int = (abs(by) / 6).toInt() + 1) { val b = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot; round(Offset(b.left + b.width * x, b.top + b.height * y), from, by, r, lift, steps) }
    private fun round(c: Offset, from: Double, by: Double, r: Float, lift: Boolean = true, n: Int = (abs(by) / 6).toInt() + 1) { fun at(i: Int) = ((from + by * i / n) * Math.PI / 180).let { Offset(c.x + r * cos(it).toFloat(), c.y - r * sin(it).toFloat()) }
        rule.onRoot().performTouchInput { down(at(0)) }; for (i in 1..n) { rule.onRoot().performTouchInput { moveTo(at(i)) }; tick(16) }; tick(150); rule.onRoot().performTouchInput { moveTo(at(n) + Offset(0.4f, 0f)) }; tick(16); if (lift) { rule.onRoot().performTouchInput { up() }; tick(700) } }
    /** The middle of whatever is called [name]. */
    private fun spot(name: String) = rule.onAllNodes(hasContentDescription(name, substring = true))[0].fetchSemanticsNode().boundsInRoot.center
    private fun drag(a: Offset, b: Offset, steps: Int = 14) { rule.onRoot().performTouchInput { down(a) }; for (i in 1..steps) { rule.onRoot().performTouchInput { moveTo(a + (b - a) * (i / steps.toFloat())) }; tick(16) }; rule.onRoot().performTouchInput { up() }; tick(500) }
    private fun touch(at: Offset) { rule.onRoot().performTouchInput { down(at) }; tick(30); rule.onRoot().performTouchInput { up() }; tick(500) }
    private fun finished(h: Heard) { assertTrue("not finished: ${words()}", h.done); val k = h.keep; assertNotNull(k); assertTrue(k!!.words.isNotBlank()); assertTrue("answers are taken at their word: ${h.answers.map { it.given to it.rightAnswer }}", h.answers.isNotEmpty() && h.answers.all { it.correct == (it.given == it.rightAnswer) }) }

    // ---- a play-through for every way in, at any depth, with movement and without

    private fun till(name: String, ms: Long = 15000) { var left = ms; while (!ready(name) && left > 0) { tick(300); left -= 300 }; assertTrue("'$name' never came: ${onScreen()}", ready(name)) }
    private var strict = ""
    /** One step: press it as soon as it can be pressed. On a small phone everything must still be on screen. */
    private fun go(name: String, ms: Long = 400) { till(name); if (strict.isNotEmpty()) fits("$strict, before '$name'") else long("before '$name'"); tapOn(name, ms = ms) }
    private fun times(n: Int, name: String) = repeat(n) { tapOn(name, ms = 40) }

    private fun walkRiders(h: Heard) { go("The same"); if (h.depth < 2) { times(6, "Turn clockwise"); go("Next"); go("along the line"); go("Next", 1500) }
        times(15, "Turn anticlockwise"); go("Next", 5000); times(24, "Turn clockwise"); go("Once more", 5000); times(3, "Turn anticlockwise"); times(5, "Turn anticlockwise"); go("Next", 3000); go("Next", 1200); go("C"); var n = 0
        while (!ready("Keep this")) { if (ready("over A")) go("over A") else if (ready("Try the other")) go("Try the other") else { tapOn("Turn clockwise", ms = 40); tapOn("It fits", ms = 300) }; assertTrue("nothing ever fits", n++ < 80) }; go("Keep this") }
    private fun walkSteer(h: Heard) { for (deg in if (h.depth < 2) listOf(90, 180, 270) else listOf(135, 270, 225)) { times((deg / 10.0).roundToInt(), "Turn clockwise"); go("There"); go("Next", 900) }; assertTrue(h.answers.all { it.correct }); go("Keep this") }
    private fun walkLens(h: Heard) { if (h.depth < 2) { go("The lines"); go("Now look"); go("Move the lens", 900); go("Next") } else { go("Corner ${last.answer}"); go("This one"); go("Next") }
        if (h.depth < 3) { go("Move the lens", 900); go("Next") } else { go("Bead 1"); go("Bead 2"); go("So…"); go("On the same line"); go("Next") }
        go((if (h.depth < 3) "View " else "Corner ") + last.answer); go("This one"); assertTrue(h.answers.all { it.correct }); go("Keep this") }
    /** The turn that the notes ask for. */
    private fun dance(n: Notes) = (if (n.left) 1 else -1) * (n.rounds * 360 + when (n.name) { Name.ACUTE -> 45; Name.RIGHT -> 90; Name.OBTUSE -> 135; else -> 270 })
    private fun wind(t: Int) { times(t.absoluteValue / 15, if (t > 0) "Turn anticlockwise" else "Turn clockwise"); go("Stop here") }
    private fun write(t: Int) { val p = Film(t); go(if (p.left) "to her left" else "to her right"); if (p.rounds > 0) go("a full turn and"); go(tile(nameOf(p.rest)!!)); go("Write it") }
    /** All the films that are still to be made, when [made] are there. */
    private fun rest(h: Heard, made: ArrayList<Int>) { val d = if (made.isEmpty()) (if (sees("to the left of")) 90 else -90) else stepFrom(0.0, norm(made[0].toDouble())).roundToInt()
        for (t in listOf(d - 360 * d.sign, d, d + 360 * d.sign).filter { it !in made }.take((if (h.depth >= 3) 3 else 2) - made.size)) { wind(t); write(t); assertTrue("$t: ${h.answers.last()}", h.answers.last().correct); go("Next", 6500) }
        if (h.depth >= 3) { go("Only these"); go("Next") }; go("Keep this") }
    private fun walkFilm(h: Heard) { val made = ArrayList<Int>(); if (h.depth >= 3) { made += dance(last as Notes); wind(made[0]); assertTrue(h.answers.single().correct); go("Next", 6500) }; rest(h, made) }
    private fun walkPaint(h: Heard) { go("Next", 5000); times(9, "Turn anticlockwise"); val on = if (ready("Next")) "Turn anticlockwise" else "Turn clockwise"; if (!ready("Next")) times(18, on); go("Next"); go("half"); go("three quarters"); times(18, on); go("Next"); go("a quarter"); go("half"); go("Next")
        repeat(3) { val want = Name.entries.first { sees("turn is ${it.word}") }; go(if (want == Name.REFLEX) "three quarters" else "a quarter"); if (want == Name.OBTUSE) times(2, on) else if (want == Name.ACUTE) times(2, if (on == "Turn clockwise") "Turn anticlockwise" else "Turn clockwise"); go("Stop here") ; assertTrue(h.answers.last().correct); go("Next") }; go("Keep this") }
    override val walks: Map<String, (Heard) -> Unit> = mapOf("two-riders" to ::walkRiders, "steer" to ::walkSteer, "lens" to ::walkLens, "lost-middle" to ::walkFilm, "paint-names" to ::walkPaint)

    /** Other names, other corners, other ways round: every way in, at every depth it has. */
    private fun tour(seeds: IntRange) { for (a in G02.info.approaches) for (d in a.depth) for (seed in seeds) { val h = open(Mode.TEACH, a.id, depth = d, seed = seed, still = (seed + d) % 2 == 0); try { walks.getValue(a.id)(h) } catch (e: Throwable) { throw AssertionError("${a.id}, depth $d, seed $seed: ${e.message}", e) }; finished(h) } }
    @Test fun walksWithOtherSeeds() = tour(2..4)
    @Test fun walksWithMoreSeeds() = tour(11..13)
    @Test fun walksWithBigLetters() { font = 1.3f; strict = "big"; for (a in G02.info.approaches) for (d in a.depth) { strict = "big ${a.id} $d"; val h = open(Mode.TEACH, a.id, depth = d, seed = 7, still = true); shoot("large-${a.id}-$d"); walks.getValue(a.id)(h); assertTrue(h.done) } }
    @Test @Config(qualifiers = SHORT) fun walksOnAShortPhone() { for (a in G02.info.approaches) for (d in a.depth) { strict = "short ${a.id} $d"; val h = open(Mode.TEACH, a.id, depth = d, seed = 8, still = true); shoot("small-${a.id}-$d"); walks.getValue(a.id)(h); assertTrue(h.done) } }

    // ---- ways in

    private fun riders(h: Heard, twin: Boolean) { see("Who will"); tapOn("The same"); assertTrue(h.answers.single().correct); waits("Next"); snap("way-riders-1")
        turn("deck", 10.0, 92.0, 230f); tick(1500); see("same turn"); snap("way-riders-2"); tapOn("Next"); waits("Next"); val kid = spot("along the line"); val pole = rule.onNodeWithTag("deck").fetchSemanticsNode().boundsInRoot.center; drag(kid, kid + (pole - kid) * 0.55f); see("did 'not'"); snap("way-riders-3"); tapOn("Next", ms = 900)
        waits("Next"); repeat(15) { tapOn("Turn anticlockwise", ms = 120) }; snap("way-riders-4"); see("much more"); tapOn("Next", ms = 900); waits("Once more"); turn("deck", 0.0, 372.0, 220f); snap("way-riders-5"); see("full turn"); tapOn("Once more", ms = 3500)
        waits("Next"); turn("deck", 0.0, 47.0, 220f); turn("deck", 0.0, 88.0, 220f); snap("way-riders-6"); see("every turn"); tapOn("Next", ms = 3500); snap("way-riders-7"); tapOn("Next", ms = 1000); snap("way-riders-8"); see("same turn as A")
        // More of them over; when it is the other turn, take the one that is left.
        tapOn(if (twin) "B" else "C", ms = 900); assertEquals(2, h.answers.size); var tries = 0
        while (!sees("the turn is the same")) { if (ready("over A")) { tapOn("over A", ms = 700); waits("It fits"); tapOn("Turn anticlockwise", ms = 200); snap("way-riders-9") }; if (ready("Try the other")) { snap("way-riders-other"); tapOn("Try the other", ms = 700); continue }; tapOn("It fits", ms = 600); if (ready("Turn anticlockwise")) tapOn("Turn anticlockwise", ms = 200); assertTrue("nothing ever fits", tries++ < 60) }
        tick(1200); snap("way-riders-10"); tapOn("Keep this"); finished(h); assertTrue(h.keep!!.symbols.contains("∠")); assertTrue(h.answers.all { it.family in setOf("most-turn", "same-turn") }) }
    @Test fun wayTwoRiders() { riders(open(Mode.TEACH, "two-riders", depth = 1, seed = 3), true) }
    /** Someone who comes back meets two rides with equal paths, and has to say that the turns are not equal. */
    private fun equalPaths(guess: String, bug: String?) { val h = open(Mode.TEACH, "two-riders", depth = 2, seed = 4); see("equally long"); assertFalse(sees("the same turn")); val near = onScreen().substringAfter("from above. ").substringBefore(" is near"); val far = onScreen().substringAfter("the pole, ").substringBefore(" is at"); snap("way-paths-$guess-1")
        tapOn(when (guess) { "near" -> near; "far" -> far; else -> "The same" }, ms = 700); val e = h.answers.single(); assertEquals(bug == null, e.correct); assertEquals(near, e.rightAnswer); if (bug != null) assertEquals(e.given, e.bugAnswers[bug]); see("until the paths are equal"); waits("Next")
        repeat(6) { tapOn("Turn clockwise", ms = 60) }; see("still too short"); snap("way-paths-$guess-2"); turn("deck", 200.0, -165.0, 200f); see("too long"); var back = 0; while (sees("too long")) { tapOn("Turn anticlockwise", ms = 60); assertTrue("taps step over the place", back++ < 8) }; see(if (bug == null) "needs more" else "needed much more"); if (bug == null) see("Yes, $near") else assertFalse(sees("Yes,")); snap("way-paths-$guess-3"); tapOn("Next", ms = 900); waits("Once more") }
    @Test fun wayTwoRidersEqualPaths() { equalPaths("near", null) }
    @Test fun wayTwoRidersEqualPathsWrongRules() { equalPaths("far", Bug.ARM); equalPaths("same", Bug.ARC) }
    @Test fun wayTwoRidersOtherCorner() { riders(open(Mode.TEACH, "two-riders", depth = 1, seed = 4, still = true), false) }

    @Test fun waySteerWithADial() { val h = open(Mode.TEACH, "steer", depth = 1, seed = 2); see("quarter"); waits("There"); snap("way-steer-1"); turn("dial", 0.0, 94.0, 200f); snap("way-steer-2"); see("Stop at"); tapOn("There", ms = 1000); snap("way-steer-3"); assertEquals(1, h.estimates.size); assertTrue(h.answers.single().correct); tapOn("Next", ms = 600)
        // Far too little for half a turn: it is told, and may be done once more without a second answer.
        repeat(9) { tapOn("Turn clockwise", ms = 60) }; tapOn("There", ms = 1000); see("stopped before"); snap("way-steer-4"); assertFalse(h.answers.last().correct); tapOn("Once more", ms = 700); repeat(18) { tapOn("Turn clockwise", ms = 60) }; tapOn("There", ms = 1000); see("Just right"); assertEquals(2, h.answers.size); assertEquals(3, h.estimates.size); tapOn("Next", ms = 600)
        repeat(27) { tapOn("Turn anticlockwise", ms = 60) }; tapOn("There", ms = 1000); tapOn("Next", ms = 1500); snap("way-steer-5"); tick(1500); snap("way-steer-6"); tapOn("Keep this"); finished(h); assertTrue(h.answers.all { it.family == "stop-there" && it.look != null }) }
    /** The words say how near it was, and the keepsake names only the turns that came out. */
    @Test fun onlyWhatWasMadeIsKept() { val h = open(Mode.TEACH, "steer", depth = 2, seed = 2, slack = 12.0, still = true); fun make(n: Int) { times(n, "Turn clockwise"); tapOn("There") }
        make(13); see("Very close"); long("steer"); tapOn("Next"); make(26); see("A bit short of"); assertFalse("ten degrees out is not close", sees("lose")); long("steer"); tapOn("Next"); make(12); see("You stopped before"); assertFalse(h.answers.last().correct); long("steer"); tapOn("Next"); see("right angles"); tapOn("Keep this")
        val kept = h.keep!!.example!!; assertTrue(kept, "Made in the dark: one and a half right angles, three right angles." == kept) }
    /** The phone itself turns: the sensor jumps from 180 to −180 on the way, and says nothing when the phone lies flat. */
    @Test fun waySteerWithThePhone() { val h = Heard(); var held by mutableStateOf<Tilt?>(Tilt(0.0, 85.0, 0.0)); val s = Stage(Mode.TEACH, World(), Random(3), report = { h.answers += it }, finish = { h.done = true; h.keep = it }, topic = "g02", depth = 2, estimate = { q, a, b -> h.estimates += Triple(q, a, b) })
        put(2200) { CompositionLocalProvider(LocalTilt provides held) { G02.Teach(s, "steer") } }; var at = 0.0
        fun by(d: Double) { repeat(20) { at += d / 20; held = Tilt(0.0, 85.0, ((at + 180).mod(360.0)) - 180); tick(32) } }
        snap("way-tilt-1"); see("right angle"); held = Tilt(0.0, 0.0, null); tick(300); see("Hold the phone up"); held = Tilt(0.0, 85.0, 0.0); tick(1500)
        for ((i, d) in listOf(131.0, 268.0, 226.0).withIndex()) { by(d); tick(1700); snap("way-tilt-${i + 2}"); assertEquals("after ${i + 1}: ${words()}", i + 1, h.answers.size); assertTrue("made $d, heard ${h.estimates.last()}", h.answers.last().correct); assertEquals(d, h.estimates.last().second, 3.0); tapOn("Next", ms = 1800); if (i < 2) tick(400) }
        tapOn("Keep this"); finished(h) }

    /** Half way through a turn of the phone someone asks for the dial. It starts afresh, and lit. */
    @Test fun fromPhoneToDialInTheMiddle() { val h = Heard(); var held by mutableStateOf<Tilt?>(Tilt(0.0, 85.0, 0.0)); val s = Stage(Mode.TEACH, World(), Random(3), report = { h.answers += it }, finish = { h.done = true }, topic = "g02", depth = 1); put(2200) { CompositionLocalProvider(LocalTilt provides held) { G02.Teach(s, "steer") } }
        for (i in 1..10) { held = Tilt(0.0, 85.0, i * 5.0); tick(32) }; tapOn("Use a dial instead"); see("Turn the wheel"); assertTrue(h.answers.isEmpty()); waits("There") }

    @Test fun wayLens() { val h = open(Mode.TEACH, "lens", depth = 1, seed = 5); waits("Now look"); tapOn("The lines"); tapOn("The turn"); snap("way-lens-1-1"); tapOn("Now look"); assertFalse(h.answers.single().correct); waits("Next"); see("Lay the lens")
        val c = spot("Put the lens on the corner"); val b = rule.onNodeWithTag("cloth").fetchSemanticsNode().boundsInRoot; drag(spot("The glass"), c + Offset(3f, 4f)); assertTrue(b.contains(c)); tick(700); snap("way-lens-1-2"); see("You said the turn would grow"); see("did 'not' turn"); tapOn("Next"); waits("Next"); tapOn("Move the lens", ms = 900); snap("way-lens-1-3"); see("direction"); tapOn("Next", ms = 900)
        waits("This one"); snap("way-lens-1-6"); tapOn("View ${last.answer}"); tapOn("This one", ms = 1100); snap("way-lens-1-7"); assertTrue(h.answers.last().correct); tapOn("Keep this"); finished(h); assertEquals(setOf("same-turn"), h.answers.map { it.family }.toSet()) }
    /** Seen through the lens, and said from memory of nothing: which corner lies under it? The half of it is what someone says who thinks a lens doubles turns. */
    @Test fun wayLensHidden() { val h = open(Mode.TEACH, "lens", depth = 2, seed = 5); waits("This one"); see("twice as big"); snap("way-lens-2-1"); val p = last as SameTurn; val fool = p.bugAnswers.getValue(Bug.ARM); assertEquals(p.model.t / 2, p.options[p.fooled].t); tapOn("Corner $fool"); tapOn("This one", ms = 1500); assertEquals(Bug.ARM, h.answers.single().let { e -> e.bugAnswers.entries.first { it.value == e.given }.key }); snap("way-lens-2-2"); see("So they did 'not' turn")
        tapOn("Next"); waits("Next"); tapOn("Move the lens", ms = 900); snap("way-lens-2-3"); tapOn("Next", ms = 900); val q = last as SameTurn; assertTrue("another corner", q.model.t != p.model.t); tapOn("View ${q.answer}"); tapOn("This one", ms = 1100); tapOn("Keep this"); finished(h) }
    @Test fun wayLensAsksWhy() { val h = open(Mode.TEACH, "lens", depth = 3, seed = 5); waits("This one"); see("beside"); snap("way-lens-3-1"); tapOn("Corner ${last.answer}"); tapOn("This one", ms = 1500); assertTrue(h.answers.single().correct); see("Yes."); snap("way-lens-3-2"); tapOn("Next", ms = 700)
        waits("So…"); tapOn("Bead 1", ms = 700); tapOn("Bead 2", ms = 700); snap("way-lens-3-4"); tapOn("So…"); tapOn("Off to one side", ms = 1000); snap("way-lens-3-5"); see("Then the thread"); tapOn("On the same line", ms = 700); tapOn("Next", ms = 700)
        waits("This one"); snap("way-lens-3-6"); touchCard(); tapOn("Corner ${last.answer}"); tapOn("This one", ms = 1500); snap("way-lens-3-7"); see("Bigger lines"); tapOn("Keep this"); finished(h); assertEquals(listOf("same-turn", "same-turn"), h.answers.map { it.family }) }
    /** A finger on a card marks it, too. */
    private fun touchCard() { touch(spot("Corner A")); assertTrue(ready("This one")) }

    private fun tile(n: Name) = if (n == Name.RIGHT) "right angle" else n.word
    @Test fun wayLostMiddle() { val h = open(Mode.TEACH, "lost-middle", depth = 2, seed = 6); waits("Stop here"); snap("way-film-2-1"); val left = sees("to the left of"); val turns = ArrayList<Int>()
        // Three different films with the same two ends: the short way, once more round, and the other way.
        fun wind(go: Boolean, atLeast: Int) { var n = 0; while (n < atLeast || !ready("Stop here")) { tapOn(if (go) "Turn anticlockwise" else "Turn clockwise", ms = 80); assertTrue("never fits", n++ < 50) }; turns += if (go) n * 15 else -n * 15; snap("way-film-2-w${turns.size}"); tapOn("Stop here", ms = 5000) }
        fun write(t: Int) { waits("Write it"); val p = Film(t); tapOn(if (p.left) "to her left" else "to her right"); if (p.rounds > 0) tapOn("a full turn and"); tapOn(tile(nameOf(p.rest)!!)); snap("way-film-2-c${turns.size}"); tapOn("Write it", ms = 700) }
        wind(left, 1); write(turns.last()); assertTrue(h.answers.last().correct); snap("way-film-2-2"); tapOn("Next", ms = 1500)
        // The same film again is not a new one.
        wind(left, 1); see("already"); turns.removeAt(1); repeat(3) { tapOn(if (left) "Turn anticlockwise" else "Turn clockwise", ms = 60) }; val base = turns[0] + if (left) 45 else -45; var n = 0; while (!ready("Stop here")) { tapOn(if (left) "Turn anticlockwise" else "Turn clockwise", ms = 60); n++; assertTrue(n < 40) }; turns += base + if (left) n * 15 else -n * 15; assertTrue("past a full turn: $turns", abs(turns.last()) > 360); snap("way-film-2-3"); tapOn("Stop here", ms = 5000)
        // First the wrong caption, as if the lap were lost: another dancer shows what it would be.
        val p = Film(turns.last()); tapOn(if (p.left) "to her left" else "to her right"); tapOn(tile(nameOf(p.rest)!!)); tapOn("Write it", ms = 2500); snap("way-film-2-4"); see("pale dancer"); assertFalse(h.answers.last().correct); assertEquals(Bug.WRAPS, h.answers.last().let { e -> e.bugAnswers.entries.first { it.value == e.given }.key }); waits("Write it"); tapOn("a full turn and"); tapOn("Write it", ms = 700); assertEquals("only the first try is an answer", 2, h.answers.size); tapOn("Next", ms = 1500)
        snap("way-film-2-6"); see("Only the 'arc'"); tapOn("Keep this"); finished(h) }
    /** From the notes to the dance: the learner makes the film first, and only then asks what else has the same ends. */
    @Test fun wayLostMiddleFromTheNotes() { val h = open(Mode.TEACH, "lost-middle", depth = 3, seed = 6); val n = last as Notes; waits("Stop here"); see(n.name.one); snap("way-film-3-1"); val t = dance(n)
        // First the other way round, then as the notes say.
        repeat(t.absoluteValue / 15) { tapOn(if (t > 0) "Turn clockwise" else "Turn anticlockwise", ms = 40) }; tapOn("Stop here", ms = 700); assertFalse(h.answers.single().correct); see("The notes say to her '${if (n.left) "left" else "right"}'"); snap("way-film-3-2"); tapOn("Once more", ms = 6500)
        wind(t); assertEquals("only the first try is an answer", 1, h.answers.size); see("Just as the notes say"); tick(1500); snap("way-film-3-3"); tapOn("Next", ms = 6500); rest(h, arrayListOf(t)); finished(h) }
    /** Each way of missing the notes is told as what it was. */
    @Test fun theNotesSayWhatWasMissed() { for (seed in 1..12) { val h = open(Mode.TEACH, "lost-middle", depth = 3, seed = seed, still = true); val n = last as Notes; val t = dance(n); val w = if (t > 0) 1 else -1
        if (n.rounds == 0) { wind(w * 375); assertFalse(h.answers.single().correct); see("no 'full turn'"); tapOn("Once more"); wind(w * 90); see("She made 'a right angle'"); long("notes") } else { wind(t - w * 360); assertEquals(Bug.WRAPS, h.answers.single().let { e -> e.bugAnswers.entries.first { it.value == e.given }.key }); see("a 'full turn' first"); long("notes"); tapOn("Once more"); wind(w * if (n.name == Name.OBTUSE) 645 else 510); see("Then she made"); long("notes"); tapOn("Once more"); wind(w * 360); see("no more") }
        // Nobody is held here: the dance can be shown.
        tapOn("Show me", ms = 600); see("Just as the notes say"); tapOn("Next", ms = 300); see("different"); assertEquals(1, h.answers.size) } }
    /** Wrong words more than once: then the screen says what to look at. */
    @Test fun aSecondWrongCaptionGetsAPointer() { open(Mode.TEACH, "lost-middle", depth = 2, seed = 6, still = true); val left = sees("to the left of"); wind(if (left) 90 else -90); tapOn(if (left) "to her right" else "to her left"); tapOn("right angle"); tapOn("Write it"); assertFalse(sees("arrow")); tapOn("a full turn and"); tapOn("Write it"); see("Which way does her 'arrow' go?"); tapOn(if (left) "to her left" else "to her right"); tapOn("Write it"); see("How often"); tapOn("a full turn and"); tapOn("obtuse"); tapOn("Write it"); see("'shorter'"); tapOn("acute"); tapOn("Write it"); see("'longer'") }

    @Test fun wayPaintNames() { val h = open(Mode.TEACH, "paint-names", seed = 8); waits("Next"); tick(3000); snap("way-paint-1"); tick(1500); see("just before"); tapOn("Next", ms = 1800); snap("way-paint-2"); waits("Next")
        // Which way do turns run here? The button that takes the line on tells.
        tick(4000); repeat(9) { if (!ready("Next")) tapOn("Turn anticlockwise", ms = 80) }; if (!ready("Next")) { repeat(18) { if (!ready("Next")) tapOn("Turn clockwise", ms = 60) } }; see("to a straight line"); snap("way-paint-3"); tapOn("Next", ms = 600); waits("Next"); tapOn("The place half of"); tapOn("three quarters"); tick(300); snap("way-paint-4"); val up = "Turn anticlockwise"
        // All the rest of reflex, by hand, going round.
        turnRing(400.0); if (!ready("Next")) turnRing(-760.0); see("half the ring"); snap("way-paint-5"); tapOn("Next", ms = 600); waits("Dot here"); tapOn("The place three quarters"); see("'reflex'"); tapOn("The place a quarter"); snap("way-paint-6"); see("straight"); tapOn("The place half"); see("one place each"); tapOn("Next", ms = 500)
        repeat(3) { i -> waits("Stop here"); val want = Name.entries.first { sees("turn is ${it.word}") }; tapOn(if (i == 1) "a quarter" else when (want) { Name.REFLEX -> "three quarters"; else -> "a quarter" }); if (want == Name.OBTUSE || want == Name.ACUTE) { tapOn(up, ms = 200) }; tapOn("Stop here", ms = 900); snap("way-paint-call-$i"); tapOn("Next", ms = 500) }
        assertEquals(3, h.answers.size); assertTrue(h.answers.all { it.family == "name-it" && it.look != null }); snap("way-paint-7"); tapOn("Keep this"); finished(h) }
    private fun turnRing(by: Double) = turn("ring", 0.0, by, 230f)

    // ---- a slow finger: sixty small steps, and it still gets there

    @Test fun slowFingers() {
        open(Mode.TEACH, "two-riders", depth = 1, seed = 3); tapOn("The same"); turn("deck", 10.0, 90.0, 230f, steps = 60); tick(1500); see("same turn")
        val h = open(Mode.TEACH, "steer", depth = 1, seed = 2); turn("dial", 0.0, 90.0, 200f, steps = 60); tapOn("There", ms = 1000); see("Just right"); assertEquals(90.0, h.estimates.single().second, 2.0)
        open(Mode.TEACH, "lost-middle", depth = 2, seed = 6); val left = sees("to the left of"); val f = rule.onNodeWithTag("floor").fetchSemanticsNode().boundsInRoot; val film = (f.width - 72) / 8 * 1.34f + 16 // the strip of film lies over the floor
        turn("floor", 0.0, if (left) 90.0 else -90.0, 200f, y = (film + f.height) / 2 / f.height, steps = 60); assertTrue("she does not get there", ready("Stop here"))
        open(Mode.TEACH, "lens", depth = 1, seed = 5); tapOn("The lines"); tapOn("Now look"); drag(spot("The glass"), spot("Put the lens on the corner"), steps = 60); tick(800); assertTrue("the lens does not get there", ready("Next"))
        open(Mode.REPAIR, Bug.WRAPS, seed = 9); turn("jar", 0.0, 100.0, 200f, steps = 60); see("still shut"); open(Mode.REPAIR, Bug.LEVEL, seed = 5); turn("page", 0.0, 90.0, 200f, y = 0.40f, steps = 60); see("Watch the two names")
        val o = open(Mode.PLAY, level = 0.4, seed = 3); val n = night; turn("pond", 90.0, -n.best[0].toDouble(), 220f, steps = 60); tapOn("Look here", ms = 500); assertTrue("the owl looked elsewhere", o.answers.single().correct) }
    /** The roundabout's car and the fan are led by hand, slowly, all the way. */
    @Test fun slowFingersOnTheRoad() { val h = open(Mode.REPAIR, Bug.SHORT, seed = 7); val b = rule.onNodeWithTag("roads").fetchSemanticsNode().boundsInRoot; assertFalse(h.done); val u = minOf(b.width, b.height) / 350f
        // Try from every side: where the car stands is not told.
        for (from in 0 until 360 step 30) { if (sees("Past")) break; val by = -100.0; round(b.center, from.toDouble(), by, 80 * u, n = 60) }; see("Past a 'right angle'")
        open(Mode.REPAIR, Bug.NONE, seed = 8); turn("fan", 0.0, 165.0, 220f, steps = 60); see("Where did the turn go?") }

    // ---- repairs

    private fun mended(bug: String, seed: Int, play: () -> Unit) { val h = open(Mode.REPAIR, bug, suspect = bug, seed = seed); play(); tick(300); snap("mend-$bug-9"); val p = asked(); snap("mend-$bug-q"); answer(p, right = seed % 2 == 0); snap("mend-$bug-a"); var n = 0; while (!ready("Keep this") && n++ < 12) tick(700); tapOn("Keep this"); finished(h); assertEquals(1, h.answers.size); assertEquals("a question on which the rule would slip", true, h.answers[0].bugAnswers[bug] != null && h.answers[0].bugAnswers[bug] != h.answers[0].rightAnswer); assertEquals(seed % 2 == 0, h.answers[0].correct) }
    /** Which question is on screen. */
    private fun asked() = when { sees("the most?") -> "most"; sees("turned the same?") -> "same"; sees("Is this a right angle") -> "square"; sees("turn called?") -> "name"; sees("Go with the arrow") -> "stop"; sees("one after another") -> "turns"; else -> throw AssertionError("No question: ${words()}") }
    private fun answer(kind: String, right: Boolean) { val p = last; val a = if (right) p.answer else p.bugAnswers.values.firstOrNull { it != p.answer } ?: other(p)
        when (kind) { "most", "same" -> { waits("This one"); tapOn("Corner $a", ms = 500); tapOn("This one", ms = 500) }; "square" -> tapOn(if (a == "right") "Yes, right" else "No, not right", ms = 500); "name" -> tapOn(a, ms = 500)
            "turns" -> { p as TurnsAdd; if (p.total) repeat(a.toInt()) { tapOn("Turn clockwise", ms = 40) } else tapOn("Mark " + a.removePrefix("post "), ms = 1100); if (p.total) snap("ribbon"); tapOn(if (p.total) "This much" else "Stops here", ms = 500) }
            else -> { p as StopThere; val step = if (p.posts) 45 else 5; repeat((((a.toInt() - p.s) * p.way).mod(360).let { if (it == 0) 360 else it }) / step) { tapOn(if (p.way > 0) "Turn anticlockwise" else "Turn clockwise", ms = 40) }; tapOn("Stop here", ms = 500) } } }
    private fun other(p: Ask2) = when (p) { is MostTurn -> letter((p.best + 1) % p.corners.size); is SameTurn -> letter((p.best + 1) % 4); is NameIt -> if (p.square) (if (p.answer == "right") NOT_RIGHT else "right") else if (p.answer == "acute") "obtuse" else "acute"; is TurnsAdd -> if (p.total) "${p.sum + 1}" else "post ${(p.end + 1) % 12}"; else -> "${((p as StopThere).end + 90) % 360}" }
    private val last get() = rule.onNode(SemanticsMatcher.keyIsDefined(Shown)).fetchSemanticsNode().config[Shown] as Ask2
    private val night get() = rule.onNode(SemanticsMatcher.keyIsDefined(Shown)).fetchSemanticsNode().config[Shown] as Night

    @Test fun repairArmLength() = mended(Bug.ARM, 2) { see("Pull B's"); repeat(4) { if (ready("Pull B longer")) tapOn("Pull B longer") }; snap("mend-arm-2"); tapOn("A"); see("opens less"); tapOn("Corner B"); see("Yes, B"); tapOn("Next") }
    @Test fun repairArmLengthByHand() { open(Mode.REPAIR, Bug.ARM, seed = 3); snap("mend-arm-1"); val end = "The end of one of B's lines"; val a = spot(end); tapOn(end); val b = spot(end); val step = b - a; see("stays as it is"); drag(b, b + step * 0.8f); see("stays as it is"); val c = spot(end); assertTrue("it follows the finger", (c - b - step * 0.8f).getDistance() < 6f); drag(c, c + step * 1.6f); see("The lines grew") }
    @Test fun repairArcSize() = mended(Bug.ARC, 3) { waits("Next"); tapOn("Out"); tapOn("Out"); tapOn("In"); see("turned the 'same'"); snap("mend-arc-1"); tapOn("Next"); see("same distance"); repeat(3) { if (ready("Move B's out")) tapOn("Move B's out") }; snap("mend-arc-2"); tapOn("Gate A"); see("near the posts"); tapOn("Gate B"); see("Yes, gate B"); tapOn("Next") }
    @Test fun repairGapAtEnds() = mended(Bug.GAP, 4) { waits("Next"); repeat(6) { tapOn("One step out", ms = 200) }; snap("mend-gap-1"); see("not turned"); tapOn("Next"); snap("mend-gap-2"); tapOn("Make it fair"); snap("mend-gap-3"); tapOn("Corner A"); tapOn("Corner B"); see("Yes, B"); tapOn("Next") }
    @Test fun repairFromLevel() = mended(Bug.LEVEL, 5) { turn("page", 0.0, 150.0, 200f, y = 0.40f); snap("mend-level-1"); turn("page", 0.0, 80.0, 200f, y = 0.40f); see("One name never changed"); tapOn("The level line"); see("kept changing"); tapOn("Its own first line"); snap("mend-level-2"); see("own' first line"); tapOn("Next") }
    @Test fun repairTurnedSquare() = mended(Bug.SQUARE, 6) { waits("Turn anticlockwise"); for (i in 1..3) { tapOn("corner $i", ms = 400); snap("mend-square-$i"); var n = 0; while (ready("Turn anticlockwise")) { tapOn("Turn anticlockwise", ms = 260); assertTrue("the tile never fits", n++ < 26) } }; snap("mend-square-4"); see("stay 'right angles'"); tapOn("Next") }
    @Test fun repairShortWay() = mended(Bug.SHORT, 7) { repeat(18) { if (ready("Drive on")) tapOn("Drive on", ms = 90) }; snap("mend-short-1"); see("More than half a turn"); tapOn("Send a walker", ms = 2500); snap("mend-short-2"); see("two turns"); tapOn("Next") }
    @Test fun repairNoCorner() = mended(Bug.NONE, 8) { snap("mend-none-1"); repeat(8) { if (!sees("Where did the turn go?")) tapOn("Open the fan", ms = 120) }; snap("mend-none-2"); tapOn("It is gone"); see("straight angle"); repeat(9) { tapOn("Open the fan", ms = 120) }; snap("mend-none-3"); see("full turn"); tapOn("Next") }
    @Test fun repairWholeTurnsLost() = mended(Bug.WRAPS, 9) { snap("mend-wraps-1"); turn("jar", 0.0, 130.0, 200f); see("still shut"); turn("jar", 0.0, 340.0, 200f); tick(1200); snap("mend-wraps-2"); see("one full turn more"); tapOn("Next") }

    /** The button is still held when the tile fits and the button is switched off: the tile must not go on turning by itself. */
    @Test fun aHeldButtonStopsWithTheTile() { open(Mode.REPAIR, Bug.SQUARE, seed = 6); tapOn("corner 1", ms = 400); assertTrue(ready("Turn anticlockwise")); val b = spot("Turn anticlockwise"); rule.onRoot().performTouchInput { down(b) }; var n = 0; while (ready("Turn anticlockwise")) { tick(100); assertTrue("holding never turns it", n++ < 60) }; tick(400); see("1 tried"); rule.onRoot().performTouchInput { up() }
        tapOn("corner 2", ms = 100); if (sees("2 tried")) tapOn("corner 3", ms = 100); val tried = if (sees("2 tried")) 2 else 1; tick(4000); assertTrue("it turned by itself", sees("$tried tried")) }
    @Test fun repairFromLevelByTappingLines() { open(Mode.REPAIR, Bug.LEVEL, seed = 5); turn("page", 0.0, 150.0, 200f, y = 0.40f); turn("page", 0.0, 81.0, 200f, y = 0.40f); see("One name never changed"); val b = rule.onNodeWithTag("page").fetchSemanticsNode().boundsInRoot; val c = Offset(b.center.x, b.top + b.height * 0.40f); touch(c + Offset(-250f, 0f)); see("kept changing"); touch(c + Offset(cos(230 * Math.PI / 180).toFloat(), -sin(230 * Math.PI / 180).toFloat()) * 150f); see("own' first line") }

    // ---- the game

    /** Taps the way through a night: [necks] in degrees clockwise. */
    private fun owl(necks: List<Int>) { var at = 0; for (n in necks) { val k = (n - at) / 30; repeat(abs(k)) { tapOn(if (k > 0) "Turn clockwise" else "Turn anticlockwise", ms = 50) }; at = n; tapOn("Look here", ms = 500) } }
    @Test fun owlWon() { val h = open(Mode.PLAY, level = 0.4, seed = 3); val n = night; assertEquals(4, n.calls.size); waits("Look here"); snap("owl-1"); owl(n.best.take(2)); snap("owl-2"); turnOwl(n.best[1], n.best[2]); tapOn("Look here", ms = 500); owlFrom(n.best[2], n.best[3]); snap("owl-won"); see("nobody heard"); assertEquals(4, h.answers.size); assertTrue(h.answers.all { it.correct && it.family == "stop-there" && it.look != null })
        tapOn("Next night", ms = 900); val m = night; assertTrue(m !== n); assertEquals("a quiet night brings a longer one", 5, m.calls.size); snap("owl-next"); owl(m.best); see("nobody heard"); tapOn("Stop for now"); finished(h) }
    private fun turnOwl(a: Int, b: Int) = turn("pond", 90.0 - a, (a - b).toDouble(), 220f)
    private fun owlFrom(a: Int, b: Int) { val k = (b - a) / 30; repeat(abs(k)) { tapOn(if (k > 0) "Turn clockwise" else "Turn anticlockwise", ms = 50) }; tapOn("Look here", ms = 500) }
    @Test fun owlTooLoud() { val h = open(Mode.PLAY, level = 0.4, seed = 5); val n = night; // The loudest plan runs out of ribbon.
        val loud = Night.plans(n.places).maxBy { Night.cost(it) }; var at = 0; for (x in loud) { if (sees("ribbon ran out")) break; owlFrom(at, x); at = x }; snap("owl-loud"); see("ribbon ran out"); assertTrue(h.answers.all { it.correct }); assertFalse(h.done); tapOn("Change the plan", ms = 900); snap("owl-plan"); see("Tap a turn to change it"); see("too long for the ribbon")
        // Only the turns that were read can be planned: no card is given away.
        val read = h.answers.size; assertTrue("the ribbon ran out before the last frog", read < n.places.size); assertTrue(ready("Turn $read goes")); assertFalse(ready("Turn ${read + 1} goes"))
        // Flip turns until the quietest beginning stands, then try it.
        for (i in 0 until read) if (loud[i] != n.best[i]) tapOn("Turn ${i + 1} goes"); see("fits the ribbon"); snap("owl-plan-2"); tapOn("Try this plan", ms = 9000); tick(3000); snap("owl-plan-3"); assertFalse("nobody has won before every card is read", sees("nobody heard")); see("Frog ${read + 1}")
        at = n.best[read - 1]; for (x in n.best.drop(read)) { owlFrom(at, x); at = x }; see("nobody heard"); assertEquals("a plan is no answer", n.places.size, h.answers.size); tapOn("Stop for now"); finished(h) }
    @Test fun owlMisreadsACard() { val h = open(Mode.PLAY, level = 0.4, seed = 6); val n = night; val wrong = if (n.places[0] == 30) 60 else 30; owlFrom(0, wrong); snap("owl-miss"); see("Nobody there"); assertFalse(h.answers.single().correct); owl(n.best.take(1)); assertEquals("the second look is no new answer", 1, h.answers.size); see("Frog 2") }
    @Test fun owlNeckStops() { open(Mode.PLAY, level = 0.4, seed = 6); repeat(11) { tapOn("Turn clockwise", ms = 50) }; see("neck stops"); snap("owl-neck") }
    @Test fun owlWithNoLeaves() { val h = open(Mode.PLAY, level = 1.0, seed = 4, slack = 6.0); val n = night; assertFalse(n.posts); snap("owl-open-1"); var at = 0; for (x in n.best) { val k = (x - at) / 5; repeat(abs(k)) { tapOn(if (k > 0) "Turn clockwise" else "Turn anticlockwise", ms = 20) }; at = x; tapOn("Look here", ms = 500) }; snap("owl-open-2"); see("nobody heard"); assertEquals(4, h.estimates.size); tapOn("Stop for now"); finished(h) }
    @Test fun owlFirstNight() { val h = open(Mode.PLAY, level = 0.0, seed = 7); snap("owl-first"); owl(night.best); snap("owl-first-won"); see("Both frogs"); tapOn("Stop for now"); finished(h) }

    // ---- one question, and proof

    private fun pose(p: Ask2, slack: Double = 6.0, clock: () -> Long = { 0L }): Heard { val h = Heard(); val s = Stage(Mode.ASK, World(), Random(2), report = { h.answers += it }, finish = { h.done = true }, topic = "g02", clock = clock, room = { _, _ -> slack }); put(600) { AskOne(s, p) { s.done() } }; return h }
    /** Near the start line there are two answers, and only one of them has gone round. */
    @Test fun aFullTurnMustBeTurned() { val p = StopThere(30, 8, 1, false); var h = pose(p); assertFalse("the arrow goes the other way", ready("Turn clockwise")); tapOn("Turn anticlockwise"); tapOn("Stop here"); assertFalse("5 degrees are no full turn", h.answers.single().correct)
        h = pose(p); val b = rule.onNodeWithTag("ring").fetchSemanticsNode().boundsInRoot; touch(b.center + Offset(cos(30 * Math.PI / 180).toFloat(), -sin(30 * Math.PI / 180).toFloat()) * 200f); tick(2500); snap("asked-full-turn"); tapOn("Stop here"); assertTrue(h.answers.single().correct) }
    /** An estimate that is let pass, but is ten degrees out, is not called right on the spot. */
    @Test fun nearEnoughIsSaidAsNearEnough() { val h = pose(StopThere(30, 3, 1, false), slack = 12.0); repeat(29) { tapOn("Turn anticlockwise", ms = 30) }; tapOn("Stop here"); assertTrue(h.answers.single().correct); see("Near enough, a bit past"); long("near enough"); assertFalse(sees("from where it started"))
        // Every size, stopped short, in words that fit.
        for (k in 1..8) { val q = pose(StopThere(20, k, 1, true)); tapOn("Turn anticlockwise", ms = 30); if (k == 1) tapOn("Turn anticlockwise", ms = 30); long("stop $k"); tapOn("Stop here", ms = 3000); assertFalse(q.answers.single().correct); long("stopped $k") } }
    /** Someone who turned the picture first does not read it from level as it lay before. */
    @Test fun aTurnedPictureIsJudgedAsItLies() { val p = NameIt(Corner(70, 90, 26, 60.0)); var h = pose(p); tapOn("obtuse"); assertEquals("obtuse", h.answers.single().bugAnswers[Bug.LEVEL]); h = pose(p); turn("picture", 0.0, -60.0, 150f); tapOn("obtuse"); assertEquals("acute", h.answers.single().bugAnswers[Bug.LEVEL]); assertFalse(sees("not from level")) }
    /** Every opening comes to rest: nothing is drawn again when nobody does anything. */
    @Test fun everyOpeningRests() { fun rests(what: String) { tick(9000); val a = shoot("rest").readBytes(); tick(3000); assertTrue("$what never rests", a.contentEquals(shoot("rest").readBytes())) }
        for (a in G02.info.approaches) for (d in a.depth) { open(Mode.TEACH, a.id, depth = d, seed = 4); rests("${a.id} $d") }; for (b in Bug.ALL) { open(Mode.REPAIR, b, seed = 4); rests(b) }; open(Mode.PLAY, seed = 4); rests("the owl") }
    /** The turns end where they began. That place can be said too. */
    @Test fun aHandMayEndWhereItBegan() { val h = pose(TurnsAdd(3, listOf(6, 6), false)); waits("Stops here"); tapOn("Mark 3"); tapOn("Stops here"); assertTrue(h.answers.single().correct) }
    @Test fun aPictureTurnsAndKeepsItsTurn() { val p = MostTurn(Make.PROBE); val h = pose(p); waits("This one"); snap("most-1"); val c = spot("Corner A"); round(c, 0.0, 160.0, 90f); see("A is marked"); assertTrue("turning is no answer", h.answers.isEmpty()); snap("most-2"); tapOn("Corner B"); repeat(4) { tapOn("Turn clockwise", ms = 50) }; tapOn("Corner A"); tapOn("This one", ms = 2500); snap("most-3"); assertTrue(h.answers.single().correct); assertEquals(0, h.answers.single().hints) }
    /** Thinking starts when the question appears, not when the repair or the story before it began. */
    @Test fun thinkingTimeStartsWithTheQuestion() { var now = 0L; val h = Heard(); val s = Stage(Mode.REPAIR, World(), Random(4), report = { h.answers += it }, finish = { h.done = true }, topic = "g02", clock = { now }); put { G02.Repair(s, Bug.WRAPS) }; now = 90_000; turn("jar", 0.0, 230.0, 200f); turn("jar", 0.0, 235.0, 200f); tick(1200); tapOn("Next"); now = 97_000; tapOn("Turn clockwise"); tapOn("This much"); assertEquals(7_000, h.answers.single().ms) }

    @Test fun askEveryFamily() { val met = HashMap<String, Int>(); var seed = 0
        while (met.size < 14 && seed < 90) { seed++; val right = seed % 2 == 0; val h = open(Mode.ASK, level = listOf(0.2, 0.5, 0.8)[seed % 3], seed = seed, ms = 500, look = if (seed % 5 == 0) Look(tilt = 0.9) else null); val kind = asked(); val p = last; val key = kind + (if (p is TurnsAdd) p.total else if (p is StopThere) p.posts else "") + right; if (met.merge(key, 1, Int::plus)!! > 1) continue
            snap("asked-$key"); answer(kind, right); var n = 0; while (!ready("Next") && n++ < 25) tick(600); snap("asked-$key-told"); assertEquals("$key: ${p.answer}", 1, h.answers.size); assertEquals("$key ${h.answers[0].given} for ${h.answers[0].rightAnswer}", right, h.answers[0].correct); assertFalse(h.done); tapOn("Next"); assertTrue(h.done) }
        assertTrue("only met ${met.keys}", met.size >= 13) }
    @Test fun askWithTracingPaper() { for (seed in 1..60) { val h = open(Mode.ASK, level = 0.6, seed = seed, ms = 300, tracing = true); if (asked() != "same") continue; val p = last as SameTurn; tapOn("Use tracing paper"); waits("This one"); tapOn("Corner ${p.answer}", ms = 900); snap("trace-1"); repeat(6) { tapOn("Turn anticlockwise", ms = 50) }; snap("trace-2"); tapOn("This one", ms = 4000); assertTrue(h.answers.single().correct); assertEquals(1, h.answers.single().hints); snap("trace-3"); return }; throw AssertionError("no such question") }

    private fun proof(sees: String): Heard { for (seed in 1..40) { val h = open(Mode.PROVE, seed = seed, ms = 500, depth = 2); if (sees(sees)) return h }; throw AssertionError("never asked") }
    @Test fun proveWallAndWrist() { val h = proof("minute hands"); snap("prove-clock-1"); val said = words(); tapOn("Both the same"); val (a, b) = Regex("from (\\d+) to (\\d+)").find(said)!!.destructured; snap("prove-clock-2"); tapOn(nameOf((b.toInt() - a.toInt()).mod(12) * 30)!!.word); snap("prove-clock-3"); tapOn("The wall clock", ms = 6000); snap("prove-clock-4"); assertEquals(3, h.answers.size); assertTrue(h.answers.all { it.correct }); tapOn("Keep this"); finished(h) }
    @Test fun proveBolt() { val h = proof("turns this bolt"); waits("It points here"); snap("prove-bolt-1"); val told = words(); val ks = told.substringAfter("It makes ").substringBefore(".").split(", ").map { it.removePrefix("then ") }.map { when (it) { "a right angle" -> 1; "half a turn" -> 2; "three right angles" -> 3; else -> 4 } }; val sum = ks.sum()
        tapOn("points ${Bolt.SIDES[sum % 4]}"); tapOn("It points here"); snap("prove-bolt-2"); val back = sees("One right angle, anticlockwise"); tapOn(if ((sum % 4 == 3) == back) "Yes, it fits" else "No, it does not"); see("It was"); waits("That many"); repeat(sum) { tapOn("More", ms = 80) }; snap("prove-bolt-3"); tapOn("That many", ms = 7000); snap("prove-bolt-4"); assertEquals(3, h.answers.size); assertTrue(h.answers.map { it.given to it.rightAnswer }.toString(), h.answers.all { it.correct && it.family == "turns-add" }); tapOn("Keep this"); finished(h) }
    private fun stroke(ps: List<Offset>) { rule.onRoot().performTouchInput { down(ps[0]) }; for (i in 1 until ps.size) for (k in 1..12) { rule.onRoot().performTouchInput { moveTo(ps[i - 1] + (ps[i] - ps[i - 1]) * (k / 12f)) }; tick(16) }; rule.onRoot().performTouchInput { up() }; tick(300) }
    @Test fun proveByDrawing() { val h = proof("Draw a corner"); waits("Next"); snap("prove-draw-1"); val a = spot("first corner"); stroke(listOf(a + Offset(250f, -120f), a + Offset(-230f, 60f), a + Offset(240f, 110f))); snap("prove-draw-2"); tapOn("Next"); waits("Next"); val b = spot("second corner"); stroke(listOf(b + Offset(-90f, 0f), b)); stroke(listOf(b, b + Offset(40f, -90f))); snap("prove-draw-3"); tapOn("Next"); waits("This side"); touch(b + Offset(60f, 70f)); snap("prove-draw-4"); tapOn("This side"); snap("prove-draw-5"); see("Long lines, small turn"); assertEquals(2, h.answers.size); assertTrue(h.answers.map { it.given to it.rightAnswer }.toString(), h.answers.all { it.correct }); tapOn("Keep this"); finished(h) }
    @Test fun proveByTappingPlaces() { val h = proof("Draw a corner"); val a = spot("first corner"); for (o in listOf(Offset(200f, -100f), Offset(-200f, 0f), Offset(200f, 100f))) touch(a + o); snap("prove-dots-1"); tapOn("Next"); val b = spot("second corner"); for (o in listOf(Offset(-80f, 40f), Offset(0f, 0f), Offset(80f, 40f))) touch(b + o); tapOn("Next"); tapOn("Inside"); snap("prove-dots-2"); tapOn("This side"); snap("prove-dots-3"); assertFalse(h.answers.last().correct); assertEquals(Bug.SHORT, h.answers.last().let { e -> e.bugAnswers.entries.first().key }); tapOn("Keep this"); finished(h) }

    /** After its first moments the poster rests: nothing on the table moves for ever. */
    @Test fun posterRests() { put(500) { G02.Poster(androidx.compose.ui.Modifier.fillMaxSize()) }; val a = snap("poster-0").readBytes(); tick(6000); val b = snap("poster-1").readBytes(); assertFalse("it opens", a.contentEquals(b)); tick(9000); val c = snap("poster-2").readBytes(); tick(3000); assertTrue("it rests", c.contentEquals(snap("poster-3").readBytes())) }
}
