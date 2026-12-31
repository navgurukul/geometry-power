package org.navgurukul.geometry.g26

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config
import org.navgurukul.geometry.bench.Heard
import org.navgurukul.geometry.bench.TopicBench
import org.navgurukul.geometry.bench.offers
import org.navgurukul.geometry.bench.sees
import androidx.compose.runtime.mutableStateOf
import org.navgurukul.geometry.kit.geo.Tilt
import org.navgurukul.geometry.bench.tapOn
import org.navgurukul.geometry.bench.type
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Mode
import kotlin.random.Random

class G26Test : TopicBench(G26) {
    private fun nodes(says: String) = rule.onAllNodes(hasContentDescription(says, substring = true)).fetchSemanticsNodes()
    /** The middle of the first thing described so, in pixels of the screen. */
    private fun at(says: String): Offset = nodes(says).let { assertTrue("no '$says'. On screen: ${onScreen()}", it.isNotEmpty()); it[0].boundsInRoot.center }
    private fun room(tag: String) = rule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().first().boundsInRoot
    private fun told(): String = rule.onAllNodes(SemanticsMatcher("described") { it.config.getOrNull(SemanticsProperties.ContentDescription) != null }).fetchSemanticsNodes().joinToString(" | ") { it.config[SemanticsProperties.ContentDescription].joinToString() }
    private fun seen() = onScreen().replace('\u00A0', ' ')
    private fun need(text: String) = assertTrue("'$text' is missing. On screen: ${seen()}", seen().contains(text))
    private fun lacks(text: String) = assertFalse("'$text' should not be there. On screen: ${seen()}", seen().contains(text))
    private fun stroke(ps: List<Offset>, steps: Int = 10, hold: Boolean = false) { val root = rule.onRoot(); root.performTouchInput { down(ps[0]) }; tick(16); for ((x, y) in ps.zipWithNext()) for (i in 1..steps) { root.performTouchInput { moveTo(x + (y - x) * (i / steps.toFloat())) }; tick(16) }; if (!hold) up() }
    private fun stroke(a: Offset, b: Offset, hold: Boolean = false) = stroke(listOf(a, b), hold = hold)
    private fun up(ms: Long = 300) { rule.onRoot().performTouchInput { up() }; tick(ms) }
    private fun number(n: String, ms: Long = 700) { type(n); tapOn("Done", ms = ms) }
    private fun waitFor(name: String, most: Int = 40) { var k = 0; while (!offers(name) && k++ < most) tick(200); assertTrue("'$name' never came. On screen: ${seen()}", offers(name)) }
    private fun next(name: String = "Go on", ms: Long = 500) { waitFor(name); tapOn(name, ms = ms) }
    private fun many(name: String, n: Int, ms: Long = 80) = repeat(n) { tapOn(name, ms = ms) }
    /** Answers whatever question is on the screen, and leaves it. */
    private fun answerAny() { tick(300); when { offers("rub out") -> number("7"); offers("The big one") -> tapOn("The big one", ms = 900); else -> throw AssertionError("No question. On screen: ${seen()}") }
        tick(700); if (offers("Show why")) tapOn("Show why", ms = 2800); next() }

    // ---------------------------------------------------------------- the ways in

    private fun matWalk(h: Heard, show: Boolean = false) { fun pic(n: String) { if (show) shoot("mat-$n") }
        if (h.depth < 3) { many("Half a square more", 3); pic("1-bet"); tapOn("I say 2½"); assertEquals(1, h.estimates.size) } else { pic("1-which"); tapOn("Inner three"); assertEquals("inner", h.answers.last().given); next() }
        pic("2-cut"); tapOn("Cut it for me", ms = 900); pic("3-lay"); tapOn("Lay one for me", ms = 250); if (!h.still) pic("4-going"); tick(600); tapOn("Lay one for me", ms = 900); pic("5-stair"); next("Lay the rest", 1200); pic("6-fill")
        tapOn("Half-rope 5, 141 cm"); tapOn("Lane 2, 110 cm of rope in it", ms = 900); need("94"); pic("7-over"); tick(2200)
        tapOn("Half-rope 1, 16 cm"); pic("8-up"); tapOn("Lane 1, 141 cm of rope in it", ms = 900); need("Level"); pic("9-level"); if (h.depth <= 1) { tapOn("Half-rope 2, 47 cm"); tapOn("Lane 2, 110 cm of rope in it", ms = 900) }
        next("Fill the rest", 1600); tick(900); pic("a-box"); tapOn("The long side of the box"); tapOn("The wide end of the box"); pic("b-read"); next()
        if (h.depth == 2) { tapOn("Ten ropes", ms = 1300); if (!h.still) pic("c-thin"); tick(1500); tapOn("Twenty ropes", ms = 2700); pic("d-thin"); next() }
        if (h.depth >= 3) { tick(1600); pic("c-take"); next(); many("+ 15°", 2); pic("d-swing"); many("+ 15°", 2); tick(300); pic("e-swing"); next() }
        pic("z-ask"); answerAny() }
    private fun nightWalk(h: Heard, show: Boolean = false) { fun pic(n: String) { if (show) shoot("night-$n") }
        fun half() { pic("half"); many("Later", if (h.depth >= 3) 8 else 12); tapOn("Run the night", ms = 1500); if (!h.still) pic("half-runs"); waitFor("Go on"); tick(2500); pic("half-end"); next() }
        fun pull() { pic("pull"); many("Pull out an hour", 3, 300); pic("pull-3"); many("Pull out an hour", 5, 200); pic("pull-8"); next() }
        fun share() { pic("share"); number("1/3"); pic("share-end"); next() }
        if (h.depth < 3) { pic("spark"); many("Spark further in", 5); pic("spark-set"); tapOn("Run the night", ms = 1500); tick(3000); pic("spark-end"); assertEquals(1, h.estimates.size); next(); pull(); half(); if (h.depth == 2) share() } else { half(); pull(); share(); tick(700); pic("giant"); number("16"); pic("giant-end"); next() }
        answerAny() }

    private fun courtWalk(h: Heard, show: Boolean = false) { fun pic(n: String) { if (show) shoot("court${h.depth}-$n") }
        fun stack() { tick(1500); pic("2-stack"); tapOn("Upper slice 1", ms = 900); many("Turn one for me", 3, 900); pic("3-stacked"); next() }
        fun slices() { pic("5-doubt"); assertEquals(0, h.answers.count { it.given == "put them back" }); if (h.depth < 4) { tapOn("Shave the bumps flat", ms = 900); pic("5-shaved"); assertEquals("shave them", h.answers.last().given); assertFalse(h.answers.last().correct); tapOn("Put the slices back", ms = 700); if (!h.still) pic("5-flying"); waitFor("Go on"); need("783 cm²") } else { tapOn("Put the slices back", ms = 700); waitFor("Go on"); need("whole"); assertTrue(h.answers.last().correct) }; pic("5-end"); next() }
        fun ropes() { if (!h.still) { tick(700); pic("8-threads") }; tick(2600); pic("8-doubt"); tapOn("Lay one for me", ms = 900); need("other corner"); pic("8-one"); tapOn("Lay one for me", ms = 900); need("fills the box"); pic("8-end"); next() }
        fun bend() { pic("7-bend"); many("Straighter", 2, 300); pic("7-half"); many("Straighter", 2, 300); need("never changed"); pic("7-end"); next() }
        if (h.depth < 4) { pic("1-open"); tapOn("The slices"); stack(); pic("4-top"); tapOn("Half of it"); pic("4-end"); next(); slices(); pic("6-name"); tapOn("1\u00A0mm"); pic("6-dial"); many("Twice as many slices", 3, 300); need("inside your gap"); pic("6-beaten"); tapOn("A smaller gap"); many("Twice as many slices", 2, 300); need("inside your gap"); pic("6-hair"); next(); bend(); ropes(); need("believed the slices"); pic("9-end"); tapOn("Both"); need("one box"); tick(1000); pic("9-said"); next() }
        else { stack(); slices(); pic("6-name"); tapOn("1\u00A0cm²"); many("Twice as many slices", 5, 300); need("inside your gap"); pic("6-beaten"); next(); pic("6-off"); assertFalse(offers("Cut")); many("One more cut", 3); tapOn("Cut 3 times", ms = 1600); need("still more than her gap"); assertEquals("3", h.answers.last().given); pic("6-offback"); tapOn("One more cut"); tapOn("Cut once", ms = 1600); need("0.0031 cm²"); pic("6-offend"); assertEquals("only the first try counts", 1, h.answers.count { it.rightAnswer == "4" }); next(); bend(); ropes() }
        answerAny() }
    private fun doughWalk(h: Heard, show: Boolean = false) { fun pic(n: String) { if (show) shoot("dough${h.depth}-$n") }
        fun fill(n: Int, name: String) { pic("$name-draw"); many("Bigger round", n); pic("$name-drawn"); tapOn("Fill it", ms = 1200); tick(3500); pic("$name-fill"); next() }
        fun box(name: String) { pic("$name-box"); many("Lay one in", 2, 400); pic("$name-laid"); if (offers("Lay one in")) tapOn("Lay one in"); tapOn("Lay the rest"); pic("$name-full"); next() }
        if (h.depth < 2) { fill(4, "2"); fill(17, "4"); box("4") } else { fill(8, "4"); box("4"); fill(17, "9"); box("9"); pic("rule"); number("10"); pic("rule-end"); next() }
        answerAny() }
    private fun brushWalk(h: Heard, show: Boolean = false) { fun pic(n: String) { if (show) shoot("brush${h.depth}-$n") }
        fun turn(name: String) { pic("$name-0"); while (seen().contains("Turn 15°") || seen().contains("Turn 7.5°")) { tapOn(if (offers("Turn 15°")) "Turn 15°" else "Turn 7.5°", ms = 200) }; pic("$name-dry"); next() }
        fun tin() { pic("tin"); many("+ 7.5°", 6); pic("tin-flag"); tapOn("Flag it"); assertEquals("45", h.answers.last().given); turn("empty") }
        fun bet(edge: Int, paint: Int, name: String) { pic(name); assertFalse("a bet before a flag was moved", offers("Now turn it")); many("More edge", edge); many("More paint", paint); pic("$name-set"); tapOn("Now turn it", ms = 900) }
        if (h.depth < 3) { turn("try"); bet(1, 1, "bet1"); assertTrue(h.answers.last().correct); turn("go1"); bet(2, 2, "bet2"); assertEquals("4π, 12π", h.answers.last().given); assertEquals("4π, 12π", h.answers.last().bugAnswers[Bug.DOUBLE]); turn("go2"); tin() } else { tin(); need("It has painted 60 degrees. Edge 2π cm, paint 6π cm²"); bet(2, 6, "bet2"); assertEquals("4π, 24π", h.answers.last().given); assertTrue(h.answers.last().correct); turn("go2"); need("It has painted 30 degrees. Edge π cm, paint 3π cm²"); bet(3, 3, "bet1"); assertEquals("4π, 12π", h.answers.last().bugAnswers[Bug.SQUARE]); turn("go1"); pic("rule"); next() }
        answerAny() }
    private fun shareWalk(h: Heard, show: Boolean = false) { fun pic(n: String) { if (show) shoot("share${h.depth}-$n") }
        var sheet = 0
        fun fill(vararg a: String) { for ((i, t) in a.withIndex()) { if (i == 0) pic("${++sheet}-ask"); number(t); if (i == 0) pic("$sheet-told"); next() } }
        // The notes are dealt afresh each time, so the numbers are read off the cloth and worked out here.
        fun slice() = Regex("reaches (\\d+) cm. A rose slice opens (\\d+) degrees").find(seen())!!.destructured.let { (r, a) -> r.toInt() to a.toInt() }
        fun part(a: Int) = (2..12).first { a * it % 360 == 0 }.let { "${a * it / 360}/$it" }
        fun arc() = slice().let { (r, a) -> assertEquals(0, a * 2 * r % 360); (a * 2 * r / 360).let { if (it == 1) "π" else "${it}π" } }
        fun cloth() = slice().let { (r, a) -> assertEquals(0, a * r * r % 360); "${a * r * r / 360}π" }
        fun ring() = Regex("reaches (\\d+) cm, with a round of (\\d+) cm").find(seen())!!.destructured.let { (r, c) -> r.toInt() * r.toInt() to c.toInt() * c.toInt() }
        if (h.depth < 3) { pic("first"); for (s in listOf("share of a turn", "whole lace", "lace of the slice", "whole cloth", "cloth of the slice")) tapOn("$s, not known yet"); pic("first-end"); next(); fill(cloth()); fill(cloth(), cloth()); fill(part(slice().second), arc(), cloth()) }
        else { pic("two"); tapOn("Asha's note"); pic("two-end"); next(); fill(arc(), cloth()); fill(part(360 - slice().second), arc(), cloth()); val (b, c) = ring(); fill("${b}π", "${c}π", "${b - c}π") }
        pic("z"); answerAny() }

    override val walks: Map<String, (Heard) -> Unit> = mapOf("rope-mat" to { h -> matWalk(h) }, "night-coil" to { h -> nightWalk(h) }, "two-witnesses" to { h -> courtWalk(h) }, "draw-double" to { h -> doughWalk(h) }, "turn-paint" to { h -> brushWalk(h) }, "what-share" to { h -> shareWalk(h) })

    @Test fun n_mat() { for (d in 1..3) { val h = open(Mode.TEACH, "rope-mat", depth = d); matWalk(h, true); assertTrue(h.done); assertNotNull(h.keep) } }
    @Test fun n_night() { for (d in 1..3) { val h = open(Mode.TEACH, "night-coil", depth = d); nightWalk(h, true); assertTrue(h.done) } }
    @Test fun o_court() { for (d in 3..4) { val h = open(Mode.TEACH, "two-witnesses", depth = d); courtWalk(h, true); assertTrue(h.done) } }
    @Test fun o_dough() { for (d in 1..2) { val h = open(Mode.TEACH, "draw-double", depth = d); doughWalk(h, true); assertTrue(h.done) } }
    @Test fun o_brush() { for (d in 2..3) { val h = open(Mode.TEACH, "turn-paint", depth = d); brushWalk(h, true); assertTrue(h.done) } }
    @Test fun o_share() { for (d in 2..3) { val h = open(Mode.TEACH, "what-share", depth = d); shareWalk(h, true); assertTrue(h.done) } }

    // ---------------------------------------------------------------- the repairs

    /** Plays the bench of one wrong rule, answers the question after it, and leaves. */
    private fun mend(bug: String, play: () -> Unit) { val h = open(Mode.REPAIR, bug, suspect = bug); play(); tick(600); assertTrue("$bug: no question. ${seen()}", offers("rub out")); assertEquals(0, h.answers.size); answerAny(); assertTrue(bug, h.done); assertEquals(1, h.answers.size); assertTrue("$bug: the question cannot show it", bug in h.answers[0].bugAnswers); assertNotNull(h.keep) }
    @Test fun p_wind() = mend(Bug.RIM) { need("Will it fill the mat"); many("Wind it in", 3, 300); shoot("mend-rim-out"); next("Bring more rope"); many("One more ring", 4, 350); shoot("mend-rim-full"); need("25π"); next() }
    @Test fun p_squares() = mend(Bug.WIDTH) { shoot("mend-width"); tapOn("10\u00A0cm wide"); tapOn("Pour it in", ms = 900); need("not even fill"); shoot("mend-width-10"); next("Smaller squares"); many("Pour one square", 4, 700); need("3 squares and a bit"); shoot("mend-width-5"); next() }
    @Test fun p_scales() = mend(Bug.DOUBLE) { shoot("mend-double"); many("Put one on", 2, 800); need("Two are not enough"); shoot("mend-double-2"); many("Put one on", 2, 800); need("Level with 4"); shoot("mend-double-4"); next(); many("Put one on", 2, 800); need("Here 2 is right"); shoot("mend-double-b"); next() }
    @Test fun p_fans() = mend(Bug.SQUARE) { shoot("mend-square"); many("Lay one in", 2, 700); need("Just 2"); shoot("mend-square-2"); next(); many("Lay one in", 2, 700); need("2 times"); shoot("mend-square-rim"); next() }
    @Test fun p_ring() = mend(Bug.RING) { shoot("mend-ring"); tapOn("5π rope", ms = 1000); need("That fits"); shoot("mend-ring-5"); tapOn("7π rope", ms = 1000); need("12π left over"); shoot("mend-ring-full"); next("Another way"); tapOn("Fill the hole", ms = 900); need("21π"); shoot("mend-ring-hole"); next() }
    @Test fun p_tags() = mend(Bug.SWAP) { tapOn("Lay thread", ms = 1000); tapOn("Paint it", ms = 1000); shoot("mend-swap"); next(); tapOn("Tag 3π"); shoot("mend-swap-tag"); tapOn("Inside"); need("That is thread, not paint"); tapOn("Tag 3π"); tapOn("On the edge"); tapOn("Tag 18π"); tapOn("Inside"); need("share of the rim"); shoot("mend-swap-end"); next() }
    @Test fun p_cut() = mend(Bug.OTHER) { tapOn("The big piece"); need("other"); shoot("mend-other-wrong"); tapOn("The small piece"); tapOn("Cut it out", ms = 900); need("1/6"); shoot("mend-other-cut"); next(); tapOn("The big piece"); tapOn("Cut it out", ms = 900); need("2/3"); shoot("mend-other-big"); next() }
    @Test fun p_walk() = mend(Bug.ARC) { many("Walk on", 2, 500); need("home"); shoot("mend-arc"); tapOn("Walk on", ms = 600); need("three parts"); shoot("mend-arc-end"); next() }

    // ---------------------------------------------------------------- the game

    private fun floorNow(): Floor { val t = told(); val m = Regex("A round floor, (\\d+) steps").find(t)!!; val lamps = Regex("Lamps at step (\\d+)(?: and step (\\d+))?").find(t)!!.groupValues.drop(1).filter { it.isNotEmpty() }.map { it.toInt() }; val turn = Regex("outer ring, (\\d+) degrees").find(t)?.groupValues?.get(1)?.toInt(); val (need, all) = Regex("(\\d+) of (\\d+) baskets").find(t)!!.destructured
        val b = Regex("Basket of (\\d+)").findAll(t).map { it.groupValues[1].toInt() }.distinct().toList(); assertEquals(t, all.toInt(), b.size); return Floor(m.groupValues[1].toInt(), lamps, b, b.size - need.toInt(), turn) }
    private fun lay(order: List<Int>) { for (v in order) tapOn("Basket of $v", ms = 60) }
    private fun pour(ms: Long = 6000) { tapOn("Pour"); tick(ms) }
    @Test fun q_gameIsWonAndLost() { for ((k, level) in listOf(0.1, 0.45, 0.65, 0.95).withIndex()) { val h = open(Mode.PLAY, level = level, seed = 3 + k); assertFalse(offers("That is enough")); val f = floorNow(); val good = Floors.solve(f)!!; val bad = Floors.orders(f.baskets, f.need).first { !f.wins(it) }
            if (k == 1) shoot("game-start"); lay(bad); shoot("game-$k-laid"); tapOn("Pour"); if (!h.still) { tick(1600); shoot("game-$k-pours") }; tick(5000); shoot("game-$k-lost"); assertEquals(1, h.answers.size); assertFalse(h.answers[0].correct); next("Sweep and pour again"); for (v in bad) tapOn("Basket of $v, number 1", ms = 50); lay(good); pour(); assertEquals("only the first pour counts", 1, h.answers.size); shoot("game-$k-won"); need("Every lamp is free"); next("Next floor")
            for (z in 1..3) { val g = floorNow(); lay(Floors.solve(g)!!); pour(); need("Every lamp is free"); assertTrue(h.answers.last().correct); if (offers("That is enough")) { tapOn("That is enough"); break } else next("Next floor") }; assertTrue(h.done); assertNotNull(h.keep); assertTrue(h.keep!!.example, h.keep!!.example.contains("measures")) } }
    @Test fun q_gameTeachesWhoIsStuck() { val h = open(Mode.PLAY, level = 0.5, seed = 9); var f = floorNow(); val bad = Floors.orders(f.baskets, f.need).first { !f.wins(it) }; many("Hint", 3); need("One is there already"); shoot("game-hint"); lay(bad); pour(); next("Sweep and pour again"); pour(); next("Sweep and pour again"); tapOn("Show me"); tick(6000); shoot("game-shown"); assertEquals(1, h.answers.size); assertEquals(3, h.answers[0].hints); next("Next floor"); f = floorNow(); lay(Floors.solve(f)!!); pour(); need("Every lamp is free") }
    @Test fun q_basketsCanBeDragged() { open(Mode.PLAY, level = 0.1, seed = 4); val f = floorNow(); val v = f.baskets.first(); val a = at("Basket of $v"); val slot = Offset(a.x, room("floor").bottom - 104 * 2f); stroke(a, slot); tick(200); need("Basket of $v, number 1"); stroke(at("Basket of $v, number 1"), a + Offset(0f, 30f)); tick(200); lacks("number 1") }

    // ---------------------------------------------------------------- ask and prove

    @Test fun r_askRightAndWrong() { val w = World(emptyMap()); for ((i, fam) in Make.ALL.withIndex()) for (right in listOf(true, false)) { val q = generateSequence(1) { it + 1 }.map { Make.of(fam, Random(it * 7 + i), w) }.first { right || it.bugAnswers.isNotEmpty() && it.drawn }; val h = open(Mode.ASK, problem = q, seed = i + 1); if (right) shoot("ask-$fam"); val say = if (right) q.answer else q.bugAnswers.values.first()
            if (fam == Make.MORE) tapOn(if (say == "B") "The big one" else if ((q.task as Task.More).prices != null) "The small one" else "The ${q.task.n} small", ms = 1200) else { number(say); tick(900); if (!right) { shoot("ask-$fam-off"); tapOn("Show why", ms = 2800) } else tick(2400) }; shoot("ask-$fam-${if (right) "yes" else "why"}"); assertEquals(1, h.answers.size); assertEquals(right, h.answers[0].correct); assertEquals(say, h.answers[0].given); if (!right) assertTrue(h.answers[0].bugAnswers.containsValue(h.answers[0].given)); next(); assertTrue(h.done) } }
    @Test fun r_nearlyRightIsRight() { val w = World(emptyMap()); val q = Make.round(Random(3), w, 10, false, true); for (t in listOf("314", "314.2", "100π", "2200/7", "314.159")) { val h = open(Mode.ASK, problem = q); number(t); assertTrue(t, h.answers[0].correct); assertEquals("100π", h.answers[0].given) }; val h = open(Mode.ASK, problem = q); number("300"); assertFalse(h.answers[0].correct); need("takes π as 3") }
    @Test fun s_proves() { val seen = HashSet<String>(); for (seed in 1..40) { val which = Random(seed).also { r -> org.navgurukul.geometry.core.learn.Life.entries.random(r) }.nextInt(4); if (seen.size == 4) break; val h = open(Mode.PROVE, seed = seed, depth = 3); val t = seen(); val name = when { "ribbon" in t -> "roll"; "square of dough" in t -> "tray"; "Dosas" in t -> "buy"; else -> "slice" }; if (!seen.add(name)) continue; shoot("prove-$name")
            when (name) { "roll" -> { number("5.7", 900); assertEquals(Bug.RING, h.answers[0].bugAnswers.entries.first { it.value == h.answers[0].given }.key); tick(2600); shoot("prove-$name-why") }; "tray" -> { tapOn("All the same"); shoot("prove-$name-1"); next(); tapOn("The nine"); shoot("prove-$name-why") }; "buy" -> { number("4", 2400); shoot("prove-$name-1"); tapOn("The big one"); shoot("prove-$name-why") }; else -> { number("2", 2200); shoot("prove-$name-1"); next(); tapOn("Just as long"); shoot("prove-$name-why") } }; next(); assertTrue(name, h.done); assertNotNull(h.keep) }; assertEquals(4, seen.size) }

    // ---------------------------------------------------------------- with a finger, not the buttons

    private fun ringOf(c: Offset, r: Float, from: Double = 0.0, by: Double = 360.0) = (0..36).map { val a = (from + by * it / 36) * Math.PI / 180; c + Offset((Math.cos(a) * r).toFloat(), (-Math.sin(a) * r).toFloat()) }
    @Test fun t_matByHand() { val h = open(Mode.TEACH, "rope-mat", depth = 1); val y = room("yard"); val u = minOf(y.width / 164f, y.height / (18f + 157.08f)); val left = y.left + (y.width - 164f * u) / 2; fun cm(a: Float, b: Float) = Offset(left + a * u, y.top + b * u)
        val mid = cm(52f, (53f + (y.height / u - 180f) * 0.38f).coerceIn(53f, 88f))
        stroke(cm(135f, 60f), cm(135f, 9f + 3 * 50f)); need("I say 3"); tapOn("I say 3"); assertEquals(3.0, h.estimates.single().second, 0.01)
        val o = Offset(20 * u, 62 * u); stroke(mid - o + Offset(30 * u, 0f), mid + o + Offset(30 * u, 0f)); need("right through the middle"); stroke(mid - o, mid + o); tick(700); need("Pull the longest")
        val rope = at("Half-rope 5, 141 cm"); stroke(rope, cm(112f, 80f)); tick(700); need("never stretches"); tapOn("Lay one for me", ms = 900); next("Lay the rest", 1500); val second = at("Half-rope 1, 16 cm"); stroke(second, cm(115f, 60f)); tick(900); need("Level") }
    @Test fun t_nightByHand() { val h = open(Mode.TEACH, "night-coil", depth = 1); val c = at("A round coil"); stroke(c + Offset(0f, 250f), c + Offset(0f, 190f)); assertTrue(offers("Run the night")); tapOn("Run the night", ms = 1500); assertEquals(1, h.estimates.size) }
    @Test fun t_doughByHand() { open(Mode.TEACH, "draw-double", depth = 1); val y = room("counter"); val c = Offset(y.center.x, y.top + (y.height - 112f) / 2); stroke(ringOf(c, 160f)); tick(500); need("just fill it"); shoot("hand-dough"); stroke(ringOf(c, 150f, 90.0, -350.0)); tick(500); need("just fill it"); tapOn("Fill it", ms = 3500); need("2") }
    @Test fun t_brushByHand() { open(Mode.TEACH, "turn-paint", depth = 2); val y = room("sheet"); val u = minOf((y.width - 72f) / 11.5f, (y.height - 276f) / 8.7f); val c = at("The brush") - Offset(0f, 0.7f * 6 * u); stroke(ringOf(c, 6 * u, -90.0, 20.0), 2); need("painted 20 degrees"); stroke(ringOf(c, 6 * u, -70.0, 40.0), 2); assertTrue("dry at 30°: ${seen()}", offers("Go on")); need("painted 30 degrees"); next()
        // The flags are pulled along their bars: 8 steps of edge, 12 of paint.
        val x = y.left + 208f; val long = y.width - 252f; stroke(Offset(x + long / 8, y.bottom - 160f), Offset(x + long * 2 / 8, y.bottom - 160f)); need("Your flags: edge 2π, paint 3π"); stroke(Offset(x + long / 12, y.bottom - 52f), Offset(x + long * 2 / 12, y.bottom - 52f)); need("Your flags: edge 2π, paint 6π"); tapOn("Now turn it"); need("Your flags: edge 2π, paint 6π") }
    @Test fun t_brushHangsWhenThePhoneTurns() { val how = mutableStateOf<Tilt?>(Tilt(0.0, 80.0, 0.0)); open(Mode.TEACH, "turn-paint", depth = 2, tilting = how); need("like a wheel"); for (i in 1..12) { how.value = Tilt(0.0, 80.0, i * 3.0); tick(60) }; shoot("tilt-brush"); assertTrue("painted by turning: ${seen()}", offers("Go on")); how.value = null; tick(100); need("π cm") }
    @Test fun t_witnessByHand() { open(Mode.TEACH, "two-witnesses", depth = 3); tapOn("Neither yet"); val y = room("court"); for (k in 1..4) { val c = at("Upper slice $k"); stroke(c, c + Offset(0f, 0.35f * y.height)); tick(900) }; need("fill each other"); next(); tapOn("Half of it"); next()
        // The slices go back by one pull upwards; a short one does not count.
        val m = room("court").center; stroke(m, m - Offset(0f, 60f)); tick(900); need("bumpy on top and below"); assertTrue(offers("Put the slices back")); stroke(Offset(m.x, y.top + 0.8f * y.height), Offset(m.x, y.top + 0.2f * y.height)); waitFor("Go on"); need("whole again"); next() }
    @Test fun t_cornersByHand() { for (across in listOf(false, true)) { val h = open(Mode.TEACH, "two-witnesses", depth = 4); fun skip(n: String, most: Int = 12) { var k = 0; while (offers(n) && k++ < most) tapOn(n, ms = 900) }
        skip("Turn one for me"); next(); tapOn("Put the slices back"); next(); tapOn("1\u00A0cm²"); skip("Twice as many slices"); next(); many("One more cut", 6); tapOn("Cut 6 times", ms = 2600); need("4 cuts would do"); assertEquals("6", h.answers.last().given); next(); skip("Straighter"); next(); tick(3000)
        val y = room("court"); val u = (y.width - 128f) / (20 * Math.PI.toFloat()); val strip = Offset(y.center.x, y.top + 0.70f * y.height); val a = at("Loose corner 2"); fun gap(g: Int) = strip + Offset(g * (7.5f * Math.PI.toFloat() - 2.5f * Math.PI.toFloat() / 3) * u, 10 * u / 3)
        // Dropped on the rope itself it does not stay; either empty place takes it, turned round or turned over.
        stroke(a, strip); tick(900); need("on top of rope"); need("Loose corners: 2"); stroke(at("Loose corner 2"), gap(if (across) -1 else 1)); tick(900); need("Loose corners: 1"); shoot(if (across) "court-hand-across" else "court-hand"); stroke(at("Loose corner 1"), gap(if (across) 1 else -1)); tick(900); need("It fills the box"); assertTrue(offers("Go on")) } }
    /** The fullest screens, on the shortest phone, in plain letters and in large ones: every button stays on the screen. */
    @Config(qualifiers = TopicBench.SHORT) @Test fun v_fullScreensFitAShortPhone() { for (big in listOf(1f, 1.3f)) { font = big; val x = if (big > 1) "tight-big" else "tight"; fun ok(n: String) { shoot("$x-$n"); fits(n) }
        open(Mode.TEACH, "turn-paint", depth = 2); tapOn("Turn 15°"); tapOn("Turn 15°"); next(); many("More paint", 3); ok("bet1"); tapOn("Now turn it", ms = 900); tapOn("Turn 15°"); tapOn("Turn 15°"); ok("go1"); next(); tick(800); many("More edge", 2); ok("bet2"); tapOn("Now turn it", ms = 900); many("Turn 15°", 4); ok("go2"); next(); many("+ 7.5°", 3); ok("tin")
        open(Mode.TEACH, "two-witnesses", depth = 3); tapOn("Neither yet"); tick(1500); many("Turn one for me", 4, 900); next(); tapOn("All of it"); ok("top"); next(); ok("doubt"); tapOn("Shave the bumps flat", ms = 900); ok("shaved"); tapOn("Put the slices back"); waitFor("Go on"); ok("whole"); next(); tapOn("0.1\u00A0mm"); ok("dial"); many("Twice as many slices", 5); next(); ok("bend"); many("Straighter", 4); next(); tick(3200); ok("corners"); many("Lay one for me", 2, 900); ok("filled"); next(); ok("end"); tapOn("The ropes", ms = 1200); ok("one")
        open(Mode.TEACH, "two-witnesses", depth = 4); tick(1500); many("Turn one for me", 4, 900); next(); tapOn("Put the slices back"); next(); tapOn("1\u00A0cm²"); ok("lens"); many("Twice as many slices", 5); next(); many("One more cut", 6); ok("off"); assertFalse("six at most", offers("One more cut")); tapOn("Cut 6 times", ms = 3600); ok("off-end") } }
    @Test fun t_windAndWalkByHand() { open(Mode.REPAIR, Bug.RIM); val y = room("wind"); val r = minOf(y.width - 80f, y.height - 140f) / 2; val c = Offset(y.center.x, y.top + 24f + r); stroke(ringOf(c, r * 0.9f, 90.0, -355.0), 2); stroke(ringOf(c, r * 0.9f, 95.0, -90.0), 2); need("still bare"); assertTrue(offers("Bring more rope"))
        open(Mode.REPAIR, Bug.ARC); val z = room("walk"); val q = minOf(z.width * 0.8f, z.height * 0.76f); val a = Offset(z.center.x - 0.02f * q, z.center.y + 0.5f * q); val rad = Math.PI / 180; fun at(deg: Double) = a + Offset((Math.cos(deg * rad) * q).toFloat(), (-Math.sin(deg * rad) * q).toFloat())
        stroke(listOf(a) + (0..12).map { at(63.0 + 5 * it) } + a, 6); tick(500); need("three parts") }
    @Test fun t_whatIsReported() { val h = open(Mode.PLAY, level = 0.5, seed = 5); val f = floorNow(); lay(Floors.solve(f)!!); pour(); val a = h.answers.single(); assertEquals(Make.RING, a.family); assertTrue(a.correct); assertEquals(a.rightAnswer, a.given)
        val g = open(Mode.PLAY, level = 0.5, seed = 5); val k = floorNow(); val bad = Floors.orders(k.baskets, k.need).first { !k.wins(it) }; lay(bad); pour(); assertEquals(k.write(bad), g.answers.single().given) }
}
