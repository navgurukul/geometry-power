package org.navgurukul.geometry.g05

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import org.junit.After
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
import org.navgurukul.geometry.bench.type
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sight
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.Mode
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.onSlip
import org.navgurukul.geometry.kit.geo.Tilt
import org.robolectric.annotation.Config
import kotlin.math.abs
import kotlin.random.Random

class G05Test : TopicBench(G05) {
    private inline fun <reified T> seen(): T = rule.onAllNodes(SemanticsMatcher("shows ${T::class.simpleName}") { it.config.getOrNull(Shown) is T }).fetchSemanticsNodes().let { assertTrue("no ${T::class.simpleName} on screen: ${words()}", it.isNotEmpty()); it.first().config[Shown] as T }
    /** A picture, and a check that the words did not outgrow their place (if they do, the scene jumps under the finger) and that there are at most two sentences to read. */
    private fun look(name: String) { shoot(name); tick(300); shoot(name); wordsFit(name) }
    /** No word on the screen is cut off by the box it stands in: a ticket whose last word is missing says something else. */
    private fun wordsWhole(name: String) = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes().forEach { n -> val found = ArrayList<TextLayoutResult>(); n.config[SemanticsActions.GetTextLayoutResult].action?.invoke(found); found.firstOrNull()?.let { val wide = (0 until it.lineCount).maxOf { l -> it.getLineRight(l) - it.getLineLeft(l) }; if (it.multiParagraph.height > it.size.height + 2 || wide > it.size.width + 2) tall += "$name: cut off: '${it.layoutInput.text}'" } }
    private fun wordsFit(name: String) { wordsWhole(name); val n = rule.onAllNodes(hasTestTag("words")).fetchSemanticsNodes().firstOrNull() ?: return; val high = n.size.height / 2 // two pixels to a dp here
        val text = n.children.joinToString(" / ") { c -> c.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text } ?: c.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString() ?: "" }; if (high > if (font > 1) 144 else 80) tall += "$name: $high dp for '$text'"
        val count = Regex("[.?!](?=\\s|$)").findAll(text).count(); heard += count; if (count > 2) tall += "$name: $count sentences in '$text'" }
    private var heard = 0
    private val tall = ArrayList<String>()
    @After fun wordsKeepTheirPlace() { assertTrue(tall.joinToString("\n"), tall.isEmpty()); assertTrue("the scene moved under the finger: ${slips.joinToString("\n")}", slips.isEmpty()) }
    private val slips = ArrayList<String>()
    /** From now on a scene that moves on the screen while a finger is on it is a failure, not a hint. */
    private fun steady() { val tell = onSlip; onSlip = { px -> if (px > 1f) slips += "${px / 2} dp at ${words().take(90)}"; tell?.invoke(px) } }
    /** The sentences are really counted. */
    @Test fun l_twoSentencesAtMost() { open(Mode.TEACH, "carry-corner", seed = 3, depth = 1); look("carry-words"); assertEquals(2, heard) }
    /** The scene keeps its size while a finger is on it: what stands in its middle would jump by half of any change. The hint about slips sees only its upper corner. */
    private fun calm(tag: String = "scene", what: () -> Unit) {
        fun sceneHeight() = rule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().firstOrNull()?.size?.height
        val was = sceneHeight(); what(); val now = sceneHeight(); if (was != null && now != null && abs(now - was) > 1) slips += "the scene grew from ${was / 2} to ${now / 2} dp: ${words().take(120)}" }
    /** In how many small moves a finger goes: 60 are a slow and careful one, and it has to get as far as a quick one. */
    private var pace = 14
    private fun drag(from: Offset, to: Offset, tag: String = "scene", steps: Int = pace) = calm(tag) { dragOn(tag, steps) { from to to } }
    private fun round(by: Double, from: Double, r: Float, about: Offset) = calm { roundOn(tag = "scene", by, from, r) { about } }

    @Test fun m_carryByHand() { for ((seed, still) in listOf(3 to false, 4 to true)) { val h = open(Mode.TEACH, "carry-corner", seed = seed, still = still, depth = 1); val x = "carry$seed"
        fun s() = seen<CarrySeen>()
        look("$x-1"); tapOn("They never meet"); look("$x-2"); tapOn("Look closer"); look("$x-3")
        var c = s(); drag(c.knob, c.first + ray(c.bearing + c.t1) * 150f); look("$x-4"); assertEquals("CARRY", s().beat)
        c = s(); drag(c.first, c.first + (c.second - c.first) * 0.55f); look("$x-5"); drag(c.first + (c.second - c.first) * 0.55f, c.second + (c.second - c.first) * 0.1f); look("$x-6"); assertEquals("GAP", s().beat)
        val m = meeting(c.t1.toDouble(), c.t2)!!; tapOn(Bet.of(m).words); look("$x-7"); tapOn("Lift the mist", ms = 1100); shoot("$x-8a"); tick(3000); look("$x-8"); assertTrue(h.answers.single().correct)
        tapOn("Back to the road", ms = 2200); look("$x-9"); c = s(); val arm = c.knob - c.second
        fun pull(to: Double) { val k = s(); drag(k.knob, k.second - ray(k.bearing + to) * arm.getDistance()) }
        pull(c.t1 + (c.t2 - c.t1) * 0.4); look("$x-10"); pull(c.t1.toDouble()); look("$x-11"); assertEquals(s().t1.toDouble(), s().t2, 0.0); pull(c.t1 - (c.t2 - c.t1) * 0.5); look("$x-12"); pull(c.t1.toDouble()); tapOn("Go on", ms = 900); look("$x-13")
        tapOn("Push the keeper", ms = 250); shoot("$x-14a"); tick(700); look("$x-14"); tapOn("The corner beside", ms = 900); look("$x-15"); tapOn("Go on"); look("$x-16")
        tapOn("Corner above right, upper"); assertTrue("a tap before a size is chosen is not a slip", sees("first pick a size")); tapOn("plain"); val out = if (seed == 3) "above right" to Place.AR else "above left" to Place.AL; if (seed == 4) tapOn("striped"); tapOn("Corner ${out.first}, upper"); look("$x-17"); tick(2500); tapOn("striped"); if (seed == 3) { tapOn("Corner above left, upper"); tick(2500) }
        for (r in listOf("above right", "below left", "above left", "below right")) for (k in listOf("lower", "upper")) { if (r == "above left" && k == "lower") continue; val striped = r == "above right" || r == "below left"; tapOn(if (striped) "striped" else "plain"); tapOn("Corner $r, $k", ms = 200) }
        look("$x-18"); assertFalse(h.answers[1].correct); val (t1, rest) = c.t1 to 180 - c.t1; assertEquals("the first slip is the one that is told", if (seed == 3) "$t1" to "$rest" else "$rest" to "$t1", h.answers[1].given to h.answers[1].rightAnswer); assertEquals(if (seed == 3) Bug.EQUAL else Bug.ADD, h.answers[1].bugAnswers.entries.single { it.value == h.answers[1].given }.key); tapOn("Keep this"); assertTrue(h.done) } }

    /** One screen with a stage of its own, so that a test can choose what is asked. */
    private fun show(seed: Int = 1, depth: Int = 3, level: Double = 0.4, still: Boolean = false, look: Look? = null, content: @Composable (Stage, Heard) -> Unit): Heard { val h = Heard(); val r = Random(seed)
        val st = Stage(Mode.ASK, World(), r, still, 0.6, { level }, report = { h.answers += it }, finish = { h.done = true; h.keep = it }, topic = "g05", depth = depth, poser = { x -> h.poses++; look ?: Sight.fresh().next(r, x) }, estimate = { q, a, b -> h.estimates += Triple(q, a, b) })
        put(700) { CompositionLocalProvider(LocalStill provides still) { content(st, h) } }; return h }
    private fun answer(q: Quest, x: String) { when (q) { is OtherCorner -> { type(x); tapOn("Done", ms = 2600) }; is EverMeet -> tapOn(if (x == EverMeet.NEVER) "They never meet" else "They meet", ms = 3800)
        is TurnToFit -> { type(x.substringBefore(' ')); tapOn(if (!q.way) "Turn it" else if (x.endsWith("left")) "Left" else "Right", ms = 3600) }; is EnoughToKnow -> if (x == EnoughToKnow.CANT) tapOn("Can't tell", ms = 3000) else { type(x); tapOn("Done", ms = 3000) }
        is Bend -> { type(x); tapOn("Done", ms = 2000) }; is WhichFleet -> { for (c in x) tapOn("Track $c", ms = 100); if (q.notes) shoot("ask-picked"); tapOn("These never meet", ms = 3400) } } }

    /** Every kind of question, answered rightly and by each wrong rule that it can show. */
    @Test fun n_asks() { val r = Random(5); val all = HashMap<String, MutableList<Quest>>(); while (all.size < 6 || all.values.any { it.size < 3 }) { val l = all.values.sumOf { it.size }; val q = Make.near(r, r.nextDouble(), World(mapOf(Life.entries.random(r) to 9.0))); val here = all.getOrPut(q.family) { ArrayList() }; if (here.size < 3 && here.none { it.difficulty == q.difficulty }) here += q; if (l > 40) break }
        for ((family, qs) in all) for ((i, q) in qs.withIndex()) for ((why, x) in listOf("right" to q.answer) + q.bugAnswers.entries.take(1).map { it.key to it.value }) { var ended: Boolean? = null; val h = show(i + 3) { st, _ -> AskView(st, q) { ended = it; st.done() } }
            if (why == "right") look("ask-$family-$i"); answer(q, x); look("ask-$family-$i-$why"); val e = h.answers.single(); assertEquals("$q", x, e.given); assertEquals("$q", x == q.answer, e.correct); assertTrue(q is WhichFleet && q.notes || e.look != null); tapOn("Go on"); assertEquals(x == q.answer, ended); assertTrue(h.done) } }

    private fun send(names: String) { for (c in names) tapOn("Track $c", ms = 80) }
    @Test fun o_gameWon() { for (level in 1..7) { val h = show(level + 1, depth = 4, level = (level - 1) / 6.0) { st, _ -> FleetGame(st) }; val b = seen<BoardSeen>().board; assertEquals(level, b.level); look("game-$level-1")
        if (level == 5) { for (k in b.tracks) tapOn("Light ${k.name}", r5.nextInt(4), 80); look("game-5-lit") }
        if (level == 6) { val (g, f) = b.turnGoal!!; send(f.joinToString("")); tapOn("Track ${g.first}"); repeat(abs(g.second)) { tapOn(if (g.second > 0) "1 degree left" else "1 degree right", ms = 60) } } else send(b.fleets[0].joinToString(""))
        look("game-$level-2"); tapOn("Send them out", ms = 900); shoot("game-$level-3"); tick(3000); look("game-$level-4"); assertTrue(h.answers.single().correct); tapOn("New tracks", ms = 900); assertEquals(minOf(7, level + 1), seen<BoardSeen>().board.level); assertFalse(h.done) } }
    private val r5 = Random(2)
    @Test fun p_gameLost() { val h = show(9, depth = 4, level = 2 / 6.0) { st, _ -> FleetGame(st) }; val b = seen<BoardSeen>().board; val f = b.fleets[0]; val bad = b.tracks.first { it.name[0] !in f }.name
        send("${f.first()}$bad"); tapOn("Send them out", ms = 3600); look("lost-clash"); assertFalse(h.answers.single().correct); tapOn("Mend it", ms = 1200); look("lost-mend"); tapOn("Track $bad"); send("${f.toList()[1]}"); tapOn("Send them out", ms = 3600); look("lost-fewer"); tapOn("Mend it", ms = 1200); send(f.drop(2).joinToString("")); tapOn("Send them out", ms = 3600); look("lost-won")
        assertEquals("only a first launch counts", 1, h.answers.size); tapOn("New tracks", ms = 900); assertEquals("mended is not won", 3, seen<BoardSeen>().board.level); send("AB"); tapOn("Send them out", ms = 3600); assertEquals(2, h.answers.size); tapOn("Stop here"); assertTrue(h.done) }

    /** Level 6: the turn is right but a track was left at home. The question was the turn. Two boards missed in a row, and the next is easier. */
    @Test fun p_turnedButNotSent() { val h = show(7, depth = 4, level = 5 / 6.0) { st, _ -> FleetGame(st) }; var b = seen<BoardSeen>().board; assertEquals(6, b.level)
        for (k in 0..1) { b = seen<BoardSeen>().board; val (g, f) = b.turnGoal!!; send("${f.first()}"); tapOn("Track ${g.first}"); repeat(abs(g.second)) { tapOn(if (g.second > 0) "1 degree left" else "1 degree right", ms = 60) }; tapOn("Send them out", ms = 3900); if (k == 0) look("game-6-fewer"); assertTrue(sees("could go with them")); assertEquals("$g", h.answers.last().rightAnswer, h.answers.last().given); assertTrue(h.answers.last().correct); tapOn("New tracks", ms = 900); assertEquals(6 - k, seen<BoardSeen>().board.level) } }

    /** Two friends: a bet on every pair, the mist pushed by hand and by button, and the corner slid along the road. */
    @Test fun q_mistWalk() { for ((seed, still) in listOf(2 to false, 5 to true)) { val h = open(Mode.TEACH, "mist-walk", seed = seed, still = still, depth = 1); val x = "walk$seed"
        fun s() = seen<WalkSeen>()
        for (round in 0..3) { val w = s().walk; look("$x-$round-bet"); val bet = if (round == 1) (if (w.d == 0) Where.FAR else Where.NEVER) else w.truth; tapOn(bet.words); tapOn("That is my bet", ms = 500); assertEquals(round != 1, h.answers.last().correct); if (round != 1) assertEquals(if (w.d == 0) "never" else "meet", h.answers.last().given); assertEquals(round + 1, h.answers.size)
            if (round < 3) { assertEquals("WALK", s().beat); if (!still) { dragOn("scene", 20) { Offset(width * 0.5f, height * 0.8f) to Offset(width * 0.5f, height * 0.55f) }; tick(900); look("$x-$round-walk") }; var n = 0; while (s().beat == "WALK" && n++ < 9) { tapOn("Walk on", ms = 800); if (n == 3) look("$x-$round-on") }; assertEquals("the walk ends soon", "SEEN", s().beat); tick(2200); look("$x-$round-seen") }
            if (round == 2) { tapOn("How to be sure?", ms = 600) } else if (round < 2) { tapOn("Next pair", ms = 600); continue }
            look("$x-$round-slide"); assertEquals("SLIDE", s().beat); val c = s(); if (still) tapOn("Slide it", ms = 1200) else drag(c.b, c.a - (c.b - c.a) * 0.1f); assertEquals("SLID", s().beat); look("$x-$round-slid"); if (round == 2) tapOn("Next pair", ms = 600) }
        tapOn("Keep this"); assertTrue(h.done); assertEquals(4, h.answers.size) } }

    /** Drawing a twin: by stroke, by tap, with one line that is right and one that is not, then with the tool. */
    @Test fun r_drawTwin() { for ((seed, still) in listOf(3 to false, 6 to true)) { val h = open(Mode.TEACH, "draw-twin", seed = seed, still = still, depth = 1); val x = "twin$seed"
        fun s() = seen<TwinSeen>()
        fun stroke(off: Double) { val c = s(); val d = ray(c.slant + off) * (90f * c.u); drag(c.dot - d + Offset(6f, 4f), c.dot + d + Offset(6f, 4f)) }
        if (seed == 6) { stroke(24.0); tapOn("Let them run", ms = 2800); look("$x-0"); assertFalse("far off: drawn again first", sees("Next")); tapOn("Draw it again", ms = 1200); assertTrue(h.estimates.size == 1); h.estimates.clear() }
        look("$x-1"); stroke(9.0); look("$x-2"); tapOn("Let them run", ms = 1100); shoot("$x-3a"); tick(1700); look("$x-3"); assertEquals(9.0, abs(h.estimates.single().second - h.estimates.single().third), 0.6); assertTrue(sees("meet"))
        tapOn("Draw it again", ms = 900); stroke(-2.0); tapOn("Let them run", ms = 2800); look("$x-4"); tapOn("Next", ms = 600); look("$x-5"); stroke(0.0); tapOn("Let them run", ms = 2800); look("$x-6"); assertTrue(sees("never")); tapOn("Next", ms = 600); look("$x-7"); stroke(4.0); repeat(3) { tapOn("1 degree right", ms = 60) }; tapOn("Let them run", ms = 2800); look("$x-8")
        tapOn("Make it exact", ms = 600); look("$x-9"); val c = s(); assertEquals("TOOL", c.beat); if (still) tapOn("Slide it", ms = 1200) else drag(c.foot, c.dot + (c.dot - c.foot) * 0.9f); look("$x-10"); assertEquals("a slide that goes too far does not rule the line as well", "RULE", s().beat); if (still) tapOn("Rule the line") else drag(c.dot, c.dot + ray(c.slant) * (100f * c.u)); look("$x-11"); assertEquals("PRINT", s().beat)
        val along = (c.dot - c.foot); val one = along * (1 / along.getDistance()); if (still) repeat(3) { tapOn("Print one more", ms = 200) } else drag(c.dot, c.dot + one * (120f * c.u)); look("$x-12"); tapOn("Keep this"); assertTrue(h.done) } }

    private fun HalfSeen.off() = t2 - t1
    /** The film: turned by finger, by button and by the phone, made to fit, and why. Each depth starts with another first task. */
    @Test fun s_halfTurn() { val fitted = HashSet<Boolean>(); for (depth in 2..4) for ((seed, how) in listOf(2 to 0, 5 to 1, 7 to 2) + if (depth == 2) emptyList() else listOf(1 to 0, 3 to 1, 4 to 1, 6 to 1, 8 to 1)) { val tilt = mutableStateOf<Tilt?>(if (how == 2) Tilt(0.0, 80.0, 3.0) else null); val h = open(Mode.TEACH, "half-turn", seed = seed, still = how == 1, depth = depth, tilting = tilt); val x = "half$depth-$seed"
        fun s() = seen<HalfSeen>()
        fun upright() { if (how == 2) { tilt.value = Tilt(0.0, 80.0, 0.0); tick(300) } }
        fun turn() { val was = s().beat; when (how) { 0 -> { val c = s(); round(70.0, dirOf(c.knob - c.mid), 200f, c.mid); assertEquals("a part of a turn is not half a turn", was, s().beat); round(120.0, dirOf(s().knob - c.mid), 200f, c.mid); tick(600) }; 1 -> tapOn("Half turn", ms = 1700); else -> { tilt.value = Tilt(0.0, 80.0, 176.0); tick(900) } }; assertTrue(s().beat != was) }
        look("$x-1")
        fun bet(n: Int) { val fits = s().off() == 0.0; if (n == 1) fitted += fits; val yes = how == 1; tapOn(if (yes) "It will fit" else "It will not", ms = 400); assertEquals(yes == fits, h.answers.last().correct); turn(); look("$x-$n-turned"); upright(); assertEquals(if (fits) "MEND" else "MISS", s().beat); val last = n == 1
            if (fits) { assertTrue("the finger that turned the film goes no further", sees("It fits")); if (how != 0) { repeat(3) { tapOn("1 degree left", ms = 60) }; assertFalse(sees("t fits")); assertFalse(offers(if (last) "Keep this" else "Next print")) } } else if (depth == 2) { assertTrue(sees("meet somewhere")); tapOn("Keep this"); return } else tapOn("Make it fit")
            look("$x-$n-mend"); val c = s(); val d = c.off(); if (how == 0) { val pin = c.knob + ray(c.bearing + c.t2) * (92f * c.u); if (d != 0.0) drag(c.knob, pin - ray(c.bearing + c.t1) * (92f * c.u), steps = 60) } else repeat(abs(d).toInt()) { tapOn(if (d > 0) "1 degree right" else "1 degree left", ms = 60) }
            look("$x-$n-mended"); assertEquals(s().t1.toDouble(), s().t2, 0.0); tapOn(if (last) "Keep this" else "Next print", ms = 500) }
        when (depth) {
            2 -> { assertFalse(offers("Turn the film")); tapOn("Colour the corner above the lower line, left"); look("$x-2"); tapOn("Turn the film"); look("$x-3"); turn(); look("$x-4"); assertEquals("FIT", s().beat); upright(); tapOn("Next print", ms = 500) }
            3 -> bet(0)
            else -> { assertFalse(offers("Turn the film")); assertEquals("GUESS", s().beat); tapOn("The ring at the", nth = seed % 3); look("$x-2"); tapOn("Turn the film"); look("$x-3"); turn(); look("$x-4"); assertEquals("TWICE", s().beat); upright(); tapOn("Look at them"); look("$x-5"); if (how == 0) dragOn("scene", 60) { Offset(width / 2f, height * 0.2f) to Offset(width / 2f, height * 0.9f) } else tapOn("Pull them straight", ms = 1400); look("$x-6"); assertTrue(h.answers.isEmpty()); tapOn("Next print", ms = 500) } }
        look("$x-7"); assertEquals("BET", s().beat); val fits = s().off() == 0.0; bet(1); assertTrue(h.done); assertEquals(h.keep!!.example, fits, "never meet" in h.keep!!.example); assertEquals(if (depth == 3) 2 else 1, h.answers.size) }; assertEquals("the second print fits now and then, not always", setOf(true, false), fitted) }

    /** Four jobs at the counter, with wrong joins on the way. */
    @Test fun t_twoTickets() { for ((seed, still) in listOf(2 to false, 5 to true)) { val h = open(Mode.TEACH, "two-tickets", seed = seed, still = still, depth = 3); val x = "ticket$seed"; val know = listOf("I was promised", "I measured: the", "I measured only"); val so = listOf("so the corners", "so the lines", "so nothing")
        fun join(k: Int, s: Int) { tapOn(know[k], ms = 80); tapOn(so[s], ms = 80) }
        for (n in 0..3) { val j = seen<Job>(); look("$x-$n-1"); if (n == 0) { tapOn(know[(j.know + 1) % 3], ms = 80); tapOn(so[j.so], ms = 80); look("$x-$n-2"); tapOn("Punch it", ms = 400); look("$x-$n-3"); assertTrue(h.answers.isEmpty()); assertTrue(j.know == 0 || !sees("never meet")) }
            val wrong = seed == 2 && n < 3; if (wrong) { join(j.know, if (j.know == 2) 1 else 2); tapOn("Punch it", ms = 500); shoot("$x-$n-4a"); tick(2400); look("$x-$n-4"); assertFalse(h.answers.last().correct) }
            join(j.know, j.so); tapOn("Punch it", ms = 2800); look("$x-$n-5"); assertEquals(n + 1, h.answers.size); assertEquals(!wrong, h.answers.last().correct); tapOn(if (n < 3) "Next job" else "Keep this", ms = 600) }
        assertTrue(h.done) } }

    private fun ruleAt(off: Double, steps: Int = 60) { val c = seen<ChalkSeen>(); val at = c.route.points[c.next]; drag(at, at + ray(c.route.d + off) * (110f * c.u), steps = steps) }
    /** The borrowed line: watched, traced by finger, then drawn, once badly. */
    @Test fun u_borrowedLine() { for ((seed, still) in listOf(3 to false, 4 to true)) { val h = open(Mode.TEACH, "borrowed-line", seed = seed, still = still, depth = 3); val x = "chalk$seed"
        fun s() = seen<ChalkSeen>()
        look("$x-1"); tapOn("Borrow a line", ms = 1700); look("$x-2"); for (k in 0..3) { val p = s().trace!!; if (still || k == 3) tapOn("Trace it for me", ms = 1200) else { round(p.by * 1.02, p.from, 44f * s().u, p.at); if (k == 1) look("$x-3") } }; look("$x-4"); assertEquals("SUM", s().beat); tapOn("Now you", ms = 600); look("$x-5")
        ruleAt(17.0); look("$x-6"); assertEquals("OWN", s().beat); if (still) { tapOn("Rub it out"); tapOn("Start a line"); buttonsHome() } else ruleAt(2.0); look("$x-7"); assertEquals("TYPE", s().beat)
        val r = s().route; assertFalse(offers("Done")); type("${if (seed == 3) r.whole(1) else maxOf(r.parts[0], r.parts[1])}"); tapOn("Done"); look("$x-8"); assertEquals(seed == 3, h.answers.single().correct); if (seed == 4) assertEquals(Bug.EQUAL, h.answers.single().bugAnswers.entries.single { it.value == h.answers.single().given }.key); tapOn("Keep this"); assertTrue(h.done) } }
    private fun buttonsHome() { val on = seen<ChalkSeen>().next; var n = 0; val turn = if (seen<ChalkSeen>().lean!! > 0) "5 degrees right" else "5 degrees left"; while (seen<ChalkSeen>().let { it.beat == "OWN" && it.next == on } && n++ < 9) tapOn(turn, ms = 60); assertTrue("the buttons alone bring it home", seen<ChalkSeen>().let { it.beat != "OWN" || it.next > on }) }
    /** Who comes back is shown nothing: two bends in one path, then two lines that nobody promised to be parallel. */
    @Test fun u_borrowedLineAlone() { val tips = HashSet<Boolean>(); for ((seed, still) in listOf(3 to false, 4 to true, 7 to true, 10 to true, 1 to false, 6 to true)) { val h = open(Mode.TEACH, "borrowed-line", seed = seed, still = still, depth = 4); val x = "chalk4-$seed"
        fun s() = seen<ChalkSeen>()
        look("$x-1"); assertEquals("two bends", 3, s().route.parts.size); ruleAt(-1.0); look("$x-2"); assertEquals("one stroke, one line", 2, s().next); ruleAt(180.0); look("$x-3"); assertEquals("TYPE", s().beat); assertFalse(offers("Done")); val r = s().route; val right = seed % 2 == 1; type("${if (right) r.parts[2] else r.parts[1]}"); tapOn("Done"); look("$x-4"); assertEquals(right, h.answers.single().correct)
        tapOn("One more", ms = 600); look("$x-5"); assertFalse("nothing to say before a line is borrowed", sees("They never meet")); if (still) { tapOn("Start a line"); buttonsHome() } else ruleAt(1.0); look("$x-6"); assertEquals("JUDGE", s().beat); val tip = s().route.tip; tips += tip == 0; tapOn(if ((tip == 0) == right) "They never meet" else "They meet", ms = 600); look("$x-7"); assertEquals(right, h.answers.last().correct); assertEquals(right, h.answers.last().given == if (tip == 0) "never" else "meet"); tapOn("Keep this"); assertTrue(h.done); assertEquals(h.keep!!.example, tip == 0, "never" in h.keep!!.example) }; assertEquals("both kinds come up", setOf(true, false), tips) }

    private fun last(h: Heard, x: String) { tapOn("One question", ms = 600); look("$x-q"); val q = seen<Quest>(); answer(q, q.answer); look("$x-z"); assertTrue(h.answers.single().correct); tapOn("Go on"); assertTrue(h.done); assertTrue(h.keep != null) }
    @Test fun v_repairs() { for ((still, slow) in listOf(false to 14, true to 14, false to 60)) for (bug in Bug.ALL) { pace = slow; val h = open(Mode.REPAIR, bug, seed = if (still) 4 else if (slow > 14) 6 else 3, still = still); val x = "mend-$bug${if (still) "-still" else if (slow > 14) "-slow" else ""}"
        fun s() = seen<Mending>()
        look("$x-1")
        when (bug) {
            Bug.LENGTH -> { if (still) repeat(4) { if (s().step == 0) tapOn("Pull a little", ms = 500) } else { val c = s(); val d = (c.knob - c.at) * (1 / (c.knob - c.at).getDistance()); drag(c.knob, c.knob + d * 150f) }; look("$x-2"); assertEquals(1, s().step); tapOn("Now equal ones"); look("$x-3"); if (still) repeat(4) { if (s().step == 2) tapOn("Pull a little", ms = 500) } else { repeat(3) { if (s().step == 2) { val c = s(); val d = (c.knob - c.at) * (1 / (c.knob - c.at).getDistance()); drag(c.knob, c.knob + d * 120f); if (it == 0) look("$x-4") } } }; look("$x-5"); assertEquals(3, s().step) }
            Bug.TOUCH -> for (k in 0..1) { if (still) repeat(4) { tapOn("Go higher", ms = 800) } else { val c = s(); drag(c.knob, Offset(c.knob.x, c.knob.y - 200f)); look("$x-${k}2"); drag(s().knob, Offset(c.knob.x, 0f)) }; look("$x-${k}3"); assertEquals(2 * k + 1, s().step); if (k == 0) tapOn("Another pair") }
            Bug.LEVEL -> { val c = s(); if (still) repeat(8) { if (s().step == 0) tapOn("Turn it a little", ms = 500) } else round(-c.bearing, 90.0, 150f, c.at); look("$x-2"); assertEquals(1, s().step); tapOn("Turn it on"); if (still) repeat(4) { if (s().step == 2) tapOn("Turn it a little", ms = 500) } else round(70.0, 90.0, 150f, c.at); look("$x-3"); assertEquals(3, s().step) }
            Bug.EQUAL -> { val c = s(); if (still) tapOn("Slide it", ms = 1200) else drag(c.knob, c.at + (c.at - c.knob) * 0.6f); tick(700); look("$x-2"); assertEquals("a slide that goes too far does not open the arm as well", 1, s().step); assertEquals(c.t, s().t, 0.0); if (still) repeat(20) { if (s().step == 1) tapOn("Open 5", ms = 60) } else { val k = s(); val centre = c.at; drag(k.knob, k.at); assertTrue(centre != k.at) }; look("$x-3"); assertEquals(2, s().step) }
            Bug.ADD -> { val a = s().t.toInt(); if (!still) { tapOn("Use ${180 - a}°", ms = 500); look("$x-2"); tick(2300); val c = s(); drag(c.knob - Offset(0f, 40f), c.at - Offset(0f, 40f)) } else tapOn("Use $a°"); look("$x-3"); assertEquals(2, s().step) }
            Bug.PROVES -> { tapOn("Go up", ms = 2400); look("$x-2"); tapOn("Back down", ms = 1200); look("$x-3"); if (still) repeat(20) { if (s().step == 2) tapOn("4 degrees right", ms = 60) } else { val c = s(); val a = -c.t + 180; drag(c.knob, c.at - ray(c.bearing + a) * (c.knob - c.at).getDistance()) }; look("$x-4"); assertEquals(3, s().step) }
            else -> { if (still) repeat(5) { if (s().step == 0) tapOn("8 degrees left", ms = 60) } else { val c = s(); drag(c.knob, c.at - ray(c.bearing + c.t + 36) * (c.knob - c.at).getDistance()) }; look("$x-2"); assertEquals(1, s().step); tapOn("Promise parallel", ms = 1200); look("$x-3") }
        }
        last(h, x) } }

    /** The torn page: a line across by drag or by button, two corners, a verdict. */
    @Test fun w_tornPage() { for (seed in 1..5) { var ended = false; val h = show(seed, still = seed == 5) { st, _ -> TornPage(st) { ended = true } }; val c = seen<TornSeen>(); look("torn$seed-1"); if (seed % 2 == 1) { drag(c.from, c.to, steps = if (seed == 3) 60 else 14) } else tapOn("Draw a line for me"); look("torn$seed-2"); assertTrue(words(), seen<TornSeen>().drawn); tapOn("Measure a corner of the lower line, 1"); tapOn("Measure a corner of the upper line, 1"); look("torn$seed-3")
        val say = mapOf("left" to "They meet off the left", "right" to "They meet off the right", EverMeet.NEVER to "They never meet"); val x = if (seed == 4) say.keys.first { it != c.torn.answer } else c.torn.answer; tapOn(say.getValue(x), ms = 2700); look("torn$seed-4"); assertEquals(seed != 4, h.answers.single().correct); assertEquals(x, h.answers.single().given); tapOn("Go on"); assertTrue(ended) } }
    @Test fun x_twoBends() { for (seed in 1..4) { var ended = false; val h = show(seed) { st, _ -> BendTwice(st) { ended = true } }; val c = seen<TwoBends>(); fun name(p: Pair<Int, Boolean>) = "A piece with ${p.first} degrees on its ${if (p.second) "left" else "right"}"
        look("bends$seed-1"); tapOn(name(c.same)); look("bends$seed-2"); tapOn("Lay it", ms = 1600); look("bends$seed-3"); assertTrue(h.answers[0].correct); tapOn("Go on"); val no = seed % 2 == 0; tapOn(name(if (no) c.c to c.left else c.back)); tapOn("Lay it", ms = 1600); look("bends$seed-4"); assertEquals(!no, h.answers[1].correct); tapOn("Go on"); assertTrue(ended) } }
    /** The basket is hung by hand or by a tap, on the right place and on each kind of wrong one. */
    @Test fun y_shelves() { for (seed in 1..6) { var ended = false; val h = show(seed, still = seed == 6) { st, _ -> BallShelf(st) { ended = true } }
        fun s() = seen<ShelfSeen>()
        val c = s().task; look("shelf$seed-1"); assertTrue("not before the basket hangs", rule.onAllNodes(hasText("Lift the cloths") and hasClickAction() and isEnabled()).fetchSemanticsNodes().isEmpty())
        val side = if (c.rolls == "left") "right" else "left"; val x = when (seed) { 2 -> "${c.shelf} $side"; 4 -> "${5 - c.shelf} ${c.rolls}"; else -> c.answer }
        if (seed % 2 == 0) tapOn("Basket under the ${x.substringAfter(' ')} end of shelf ${x.substringBefore(' ')}") else { drag(s().basket, s().spots.values.first { it != s().spots[x] } + Offset(0f, 260f)); drag(s().basket, s().spots.getValue(x) + Offset(14f, 10f), steps = if (seed == 3) 60 else 14) }; assertEquals(s().spots.getValue(x), s().basket); look("shelf$seed-2")
        tapOn("Lift the cloths", ms = 700); shoot("shelf$seed-3a"); tick(1500); shoot("shelf$seed-3b"); tick(1800); look("shelf$seed-3"); assertEquals(x == c.answer, h.answers.single().correct); assertEquals(x, h.answers.single().given); tapOn("Go on"); assertTrue(ended) } }
    /** The two that the first pictures of every screen may miss: on a short phone, and with big letters. */
    @Config(qualifiers = SHORT) @Test fun y_proofFits() { for (font in listOf(1f, 1.3f)) for (what in 0..2) { val x = "fit-$what${if (font > 1) "-big" else ""}"; show(3) { st, _ -> CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, font)) { if (what == 0) TornPage(st) {} else if (what == 1) BendTwice(st) {} else BallShelf(st) {} } }
        shoot("$x-1"); fits(x); if (what == 0) { tapOn("Draw a line for me"); shoot("$x-2"); fits(x); tapOn("Measure a corner of the lower line, 1"); tapOn("Measure a corner of the upper line, 1"); shoot("$x-3"); fits(x); tapOn("They never meet", ms = 2700) } else if (what == 1) { tapOn("A piece with"); shoot("$x-2"); fits(x); tapOn("Lay it", ms = 1600) } else { tapOn("Basket under"); tapOn("Lift the cloths", ms = 3400) }; shoot("$x-4"); fits(x, "Go on") } }
    @Test fun z_proof() { for (seed in listOf(1, 2, 77, 1234, 98765)) { val h = open(Mode.PROVE, seed = seed); var n = 0; while (!h.done && n++ < 12) { if (sees("torn page")) { tapOn("They never meet", ms = 2700) } else if (sees("Shelf 1")) { tapOn("Basket under"); tapOn("Lift the cloths", ms = 3400) } else { tapOn("A piece with"); tapOn("Lay it", ms = 1600) }; tapOn("Go on", ms = 600) }; assertTrue(h.done); assertTrue(h.answers.size in 2..3); assertTrue(h.answers.all { it.probe }) } }

    // ------------------------------------------------ every way in, played to its end: with a finger when things move, with the buttons when they do not

    override val walks: Map<String, (Heard) -> Unit> = mapOf("carry-corner" to ::carry, "mist-walk" to ::mist, "draw-twin" to ::twin, "half-turn" to ::half, "two-tickets" to ::tickets, "borrowed-line" to ::chalk)
    /** What the pictures of a tour are called; null takes none. */
    private val wanted = java.io.File("build/want-pictures").exists() // hundreds of pictures: only while topics/g05/build/want-pictures is there
    private var pics: String? = null; private var nth = 0; private var strict = false; private var steadied = false
    /** Goes wrong wherever that is possible, before it goes right. */
    private var clumsy = false
    private fun snap(name: String) { wordsFit("${pics ?: ""} $name"); if (strict) fits("${pics ?: ""} $name"); pics?.let { shoot("tour-$it-${"%02d".format(nth++)}-$name") } }
    private fun waits(name: String) { assertTrue("no '$name' to wait for: ${onScreen()}", sees(name)); assertFalse("'$name' is live before anything was done", offers(name)) }
    private fun poke(at: Offset) = dragOn("scene", 1) { at to at }

    private fun carry(h: Heard) {
        fun s() = seen<CarrySeen>()
        val hand = !h.still; val sharp = h.depth >= 2; val go = if (sharp) "Carry it and see" else "Look closer"; snap("bet"); waits(go); var c = s(); val truth = Bet.of(meeting(c.t1.toDouble(), c.t2)); val lie = if (truth == Bet.LEFT) Bet.RIGHT else Bet.LEFT
        if (sharp) { val told = corner(c.spot!!, c.t2.toInt()); assertTrue("both corners are told: ${words()}", sees("${c.t1}°") && sees("$told°")); assertTrue(c.spot != Place.AL) }
        tapOn((if (clumsy) lie else truth).words); snap("flag"); tapOn(go); if (sharp) { assertEquals(!clumsy, h.answers.single().correct); assertEquals(!clumsy, h.answers.single().given == "meet"); assertTrue("this meets: ${h.answers.single().rightAnswer}", h.answers.single().rightAnswer == "meet") } else { assertTrue(h.answers.isEmpty()); assertEquals("FIT", s().beat); c = s(); if (hand) drag(c.knob, c.first + ray(c.bearing + c.t1) * (c.knob - c.first).getDistance(), steps = 60) else repeat(12) { if (s().beat == "FIT") tapOn(if (c.t1 < 90) "5 degrees right" else "5 degrees left", ms = 60) } }
        snap("carry"); assertEquals("CARRY", s().beat); c = s(); if (hand) drag(c.first, c.second + (c.second - c.first) * 0.1f, steps = 60) else repeat(8) { if (s().beat == "CARRY") tapOn("Carry on", ms = 500) }
        snap("gap"); assertEquals("GAP", s().beat); if (!sharp) { waits("Lift the mist"); tapOn((if (clumsy) lie else truth).words) }; tapOn("Lift the mist", ms = 3800); snap("lifted"); assertEquals(1, h.answers.size); assertEquals(!clumsy, h.answers.single().correct)
        tapOn("Back to the road", ms = 2200); snap("close"); waits("Go on"); c = s(); if (hand) drag(c.knob, c.second - ray(c.bearing + c.t1) * (c.knob - c.second).getDistance(), steps = 60) else repeat(9) { if (s().t2 != c.t1.toDouble()) tapOn(if (c.t2 > c.t1) "1 degree right" else "1 degree left", ms = 60) }
        assertEquals(c.t1.toDouble(), s().t2, 0.0); snap("shut"); tapOn("Go on", ms = 900); waits("Go on"); snap("spots"); tapOn("Push the keeper", ms = 700); snap("through"); tapOn("The corner beside", ms = 700); snap("beside"); tapOn("Go on"); snap("paint")
        if (clumsy) { tapOn("plain"); tapOn("Corner above right, upper", ms = 2500) }
        for (r in listOf("above right", "below left", "above left", "below right")) for (k in listOf("lower", "upper")) { if (r == "above left" && k == "lower") continue; tapOn(if (r == "above right" || r == "below left") "striped" else "plain", ms = 60); tapOn("Corner $r, $k", ms = 60) }
        snap("end"); assertEquals(!clumsy, h.answers[1].correct); tapOn("Keep this") }

    private fun mist(h: Heard) {
        fun s() = seen<WalkSeen>()
        val hand = !h.still
        fun walk() { snap("walk"); if (hand) dragOn("scene", 60) { Offset(width * 0.5f, height * 0.8f) to Offset(width * 0.5f, height * 0.55f) }; var n = 0; while (s().beat == "WALK" && n++ < 9) tapOn("Walk on", ms = 800); assertEquals("the walk ends soon", "SEEN", s().beat); tick(2200); snap("seen") }
        fun slide() { snap("slide"); val c = s(); if (hand) drag(c.b, c.a - (c.b - c.a) * 0.1f, steps = 60) else tapOn("Slide it", ms = 1200); assertEquals("SLID", s().beat); snap("slid") }
        fun turn(d: Int) { val c = s(); if (hand) drag(c.knob, c.b + ray(c.tilt + c.walk.t1 + d) * (c.knob - c.b).getDistance(), steps = 60) else repeat(30) { if (s().walk.d != d) tapOn(if (s().walk.d < d) "1 degree left" else "1 degree right", ms = 40) }; assertEquals("the track goes where it is sent", d, s().walk.d) }
        fun bet() { waits("That is my bet"); val w = s().walk; val truth = w.truth; tapOn((if (!clumsy) truth else if (truth == Where.NEVER) Where.FAR else if (truth == Where.BACK) Where.SOON else Where.NEVER).words); snap("bet"); tapOn("That is my bet", ms = 500); assertEquals(!clumsy, h.answers.last().correct) }
        snap("start"); if (h.depth >= 2) { assertEquals("SET", s().beat); waits("Let them walk"); val was = s().walk; assertTrue(was.d != 0)
            if (clumsy) for (d in listOf(if (was.d > 0) -3 else 3, if (was.d > 0) 2 else -2)) { turn(d); snap("set"); tapOn("Let them walk", ms = 500); assertEquals(1, h.answers.size); assertFalse(h.answers.single().correct); walk(); assertTrue(sees("${s().walk.c1}° + ${s().walk.c2}°")); tapOn("Turn it again", ms = 600); snap("again"); assertTrue(sees(if (d > 0) "make it more" else "make it less")); waits("Let them walk") }
            turn(0); snap("set"); tapOn("Let them walk", ms = 500); assertEquals(1, h.answers.size); assertEquals(!clumsy, h.answers.single().correct); walk(); tapOn("How to be sure?", ms = 600); slide(); tapOn("Next pair", ms = 600); bet(); walk(); tapOn("Next pair", ms = 600) }
        else for (n in 0..2) { bet(); walk(); if (s().walk.d == 0) { tapOn("How to be sure?", ms = 600); slide() }; tapOn("Next pair", ms = 600) }
        bet(); slide(); tapOn("Keep this") }

    private fun twin(h: Heard) {
        fun s() = seen<TwinSeen>()
        val hand = !h.still
        fun stroke(off: Double) { val c = s(); val d = ray(c.slant + off) * (90f * c.u); if (hand) drag(c.dot - d + Offset(6f, 4f), c.dot + d + Offset(6f, 4f), steps = 60) else poke(c.dot + d) }
        fun run() { tapOn("Let them run", ms = 2800); assertEquals("RAN", s().beat) }
        snap("start"); waits("Let them run"); if (h.depth >= 2) { val red = s().corner!!
            if (clumsy) { repeat(3) { k -> stroke(if (k == 0) (180 - 2 * red).toDouble().let { if (it > 90) it - 180 else if (it < -90) it + 180 else it } else 4.0 * k); snap("wrong$k"); run(); snap("ran$k"); assertTrue(sees("make") && sees("not 180°")); assertEquals("a way on, but not before three tries", k == 2, offers("Next")); if (k < 2) tapOn("Set it again", ms = 1200) }; val e = h.answers.single(); assertFalse(e.correct); assertEquals("the red number, copied", "$red", e.given); assertEquals(Bug.EQUAL, e.bugAnswers.entries.single { it.value == e.given }.key); tapOn("Set it again", ms = 1200); stroke(0.0) }
            else { stroke(3.0); snap("near"); repeat(3) { tapOn("1 degree right", ms = 60) } }
            snap("set"); run(); snap("never"); assertTrue(sees("together make 180°")); assertEquals(1, h.answers.size); assertEquals(!clumsy, h.answers.single().correct); assertEquals("${180 - red}", h.answers.single().rightAnswer) }
        else for (k in 0..1) { if (clumsy) { stroke(20.0); run(); snap("far$k"); assertFalse(offers("Next")); tapOn("Draw it again", ms = 1200); waits("Let them run") }; stroke(3.0); snap("drawn$k"); run(); snap("ran$k"); if (k == 0) tapOn("Next", ms = 600) }
        tapOn("Next", ms = 600); snap("strokes"); waits("Let them run"); stroke(5.0); run(); snap("ran"); tapOn("Make it exact", ms = 600); snap("tool"); val c = s(); if (hand) drag(c.foot, c.dot + (c.dot - c.foot) * 0.5f, steps = 60) else tapOn("Slide it", ms = 1200)
        assertEquals("RULE", s().beat); snap("rule"); if (hand) drag(c.dot, c.dot + ray(c.slant) * (100f * c.u), steps = 60) else tapOn("Rule the line"); assertEquals("dot ${c.dot}, foot ${c.foot}, slant ${c.slant}, u ${c.u}, now ${s().dot}: ${words()}", "PRINT", s().beat); waits("Keep this"); val along = c.dot - c.foot; if (hand) drag(c.dot, c.dot + along * (120f * c.u / along.getDistance()), steps = 60) else repeat(3) { tapOn("Print one more", ms = 200) }; snap("prints"); tapOn("Keep this") }

    private fun half(h: Heard) {
        fun s() = seen<HalfSeen>()
        val hand = !h.still; var n = 0
        fun turn() { val c = s(); if (hand) { round(190.0, dirOf(c.knob - c.mid), 200f, c.mid); tick(600) } else tapOn("Half turn", ms = 500) }
        while (!h.done && n++ < 30) { val c = s(); snap(c.beat.lowercase()); when (c.beat) {
            "COLOUR" -> { waits("Turn the film"); tapOn("Colour the corner below", nth = if (clumsy) 1 else 0); tapOn("Turn the film") }
            "GUESS" -> { waits("Turn the film"); val across = listOf(0, 180).map { norm(c.bearing + c.t1 + it) }.first { it > 90 && it <= 270 }; val name = listOf("right", "upper right", "top", "upper left", "left", "lower left", "bottom", "lower right")[((across + 22.5) / 45).toInt() % 8]; if (clumsy) tapOn("The ring at the", nth = 1) else tapOn("The ring at the $name"); snap("guess"); tapOn("Turn the film") }
            "TURN", "TURN2", "TURN3" -> turn(); "FIT" -> tapOn("Next print", ms = 500)
            "BET" -> { val fits = c.t2 == c.t1.toDouble(); tapOn(if (fits != clumsy) "It will fit" else "It will not"); assertEquals(!clumsy, h.answers.last().correct) }
            "MISS" -> tapOn(if (h.depth >= 3) "Make it fit" else "Keep this")
            "TWICE" -> { assertTrue(words(), sees(if (clumsy) "It lands here" else "There, and the film fits")); tapOn("Look at them") }
            "STRAIGHT" -> if (offers("Next print")) tapOn("Next print", ms = 500) else if (hand) dragOn("scene", 60) { Offset(width / 2f, height * 0.2f) to Offset(width / 2f, height * 0.9f) } else tapOn("Pull them straight", ms = 1400)
            "MEND" -> { val end = if (offers("Keep this")) "Keep this" else "Next print"; if (c.t2 == c.t1.toDouble()) tapOn(end, ms = 500) else if (hand) { val pin = c.knob + ray(c.bearing + c.t2) * (92f * c.u); drag(c.knob, pin - ray(c.bearing + c.t1) * (92f * c.u), steps = 60); assertEquals(c.t1.toDouble(), s().t2, 0.0) } else tapOn(if (c.t2 > c.t1) "1 degree right" else "1 degree left", ms = 60) }
            else -> error(c.beat) } } }

    private fun tickets(h: Heard) { val know = listOf("I was promised", "I measured: the", "I measured only"); val so = listOf("so the corners", "so the lines", "so nothing")
        for (n in 0..3) { val j = seen<Job>(); waits("Punch it"); fun join(k: Int, s: Int) { tapOn(know[k], ms = 80); tapOn(so[s], ms = 80); snap("joined"); tapOn("Punch it", ms = 2800) }
            // One wrong join after another, up to every one of the nine. Only a claim that means something else than the truth may be told.
            if (clumsy) for (k in 0..2) for (s in 0..2) { if (k == j.know && s == j.so) continue; val told = h.answers.size; join(k, s); snap("slip"); if (h.answers.size > told) { val e = h.answers.last(); assertFalse(e.correct); assertTrue("${e.given} was never claimed by '${so[s]}'", if (j.know == 2) s != 2 && e.bugAnswers[Bug.ANYWAY] == e.given else k == j.know) } }
            join(j.know, j.so); snap("holds"); assertEquals(n + 1, h.answers.size); assertEquals(!clumsy, h.answers.last().correct); tapOn(if (n < 3) "Next job" else "Keep this", ms = 600) } }

    private fun chalk(h: Heard) {
        fun s() = seen<ChalkSeen>()
        val hand = !h.still; var n = 0
        while (!h.done && n++ < 30) { val c = s(); snap(c.beat.lowercase()); when (c.beat) {
            "ASK" -> tapOn("Borrow a line", ms = 1700); "GROW" -> tick(600)
            "TRACE" -> { val p = c.trace!!; if (hand) round(p.by * 1.02, p.from, 44f * c.u, p.at) else tapOn("Trace it for me", ms = 1200); assertTrue("traced", s().trace !== p) }
            "SUM" -> tapOn("Now you", ms = 600)
            "OWN" -> { if (clumsy) { ruleAt(12.0); assertEquals(c.next, s().next); assertTrue(sees("12° off")); snap("off") }; if (hand) ruleAt(if (clumsy) 1.5 else 0.0) else { if (s().lean == null) tapOn("Start a line"); buttonsHome() } }
            "TYPE" -> { waits("Done"); val r = c.route; val truth = if (r.bends == 1) r.whole(1) else r.parts[2]; type("${if (clumsy) 180 - truth else truth}"); snap("typed"); tapOn("Done", ms = 600); assertEquals(!clumsy, h.answers.last().correct) }
            "JUDGE" -> { tapOn(if ((c.route.tip == 0) != clumsy) "They never meet" else "They meet", ms = 600); assertEquals(!clumsy, h.answers.last().correct) }
            "SHOWN" -> tapOn(if (sees("One more")) "One more" else "Keep this", ms = 600)
            else -> error(c.beat) } } }

    private fun tour(way: String, depth: Int, seed: Int, still: Boolean, bad: Boolean = false, shots: Boolean = false) { val where = "$way at depth $depth, seed $seed${if (still) ", still" else ""}${if (bad) ", clumsy" else ""}"; clumsy = bad; pics = if (shots && wanted) "$way-$depth${if (bad) "-bad" else ""}${if (font > 1) "-big" else ""}${if (strict) "-short" else ""}" else null; nth = 0
        val h = open(Mode.TEACH, way, depth = depth, seed = seed, still = still); if (!steadied) { steadied = true; steady() }; try { walks.getValue(way)(h) } catch (e: AssertionError) { throw AssertionError("$where: ${e.message}", e) }; assertTrue("$where never finished: ${onScreen()}", h.done); assertTrue(h.keep != null); clumsy = false; pics = null }
    private fun tours(way: String, vararg depths: Int) { for (d in depths) for (bad in listOf(false, true)) { tour(way, d, 5, false, bad, true); for (seed in listOf(2, 11, 23)) tour(way, d, seed, seed == 11, bad) } }
    @Test fun a1_toursCarry() = tours("carry-corner", 1, 2)
    @Test fun a2_toursMist() = tours("mist-walk", 1, 2)
    @Test fun a3_toursTwin() = tours("draw-twin", 1, 2)
    @Test fun a4_toursHalf() = tours("half-turn", 2, 3, 4)
    @Test fun a5_toursTickets() = tours("two-tickets", 3)
    @Test fun a6_toursChalk() = tours("borrowed-line", 3, 4)
    private val every get() = topic.info.approaches.flatMap { a -> a.depth.map { a.id to it } }
    @Config(qualifiers = SHORT) @Test fun b1_shortPhone() { strict = true; for ((w, d) in every) for (bad in listOf(false, true)) tour(w, d, 7, bad, bad, true) }
    /** The hardest place of all: a short phone with its letters set large. Everything can still be read and reached. */
    @Config(qualifiers = SHORT) @Test fun b3_shortPhoneBigLetters() { font = 1.3f; strict = true; for ((w, d) in every) tour(w, d, 7, false, true, true) }
    @Test fun b2_bigLetters() { font = 1.3f; for ((w, d) in every) tour(w, d, 9, false, true, true) }
}
