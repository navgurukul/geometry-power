package org.navgurukul.geometry.g37

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.bench.*
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Mode
import org.robolectric.annotation.Config

class G37Test : TopicBench(G37) {
    /** What the scene shows now. */
    private fun seen(nth: Int = 0): Seen = rule.onAllNodes(SemanticsMatcher("shows") { it.config.getOrNull(Shown) != null }).fetchSemanticsNodes()[nth].config[Shown] as Seen
    private fun rig() = seen().what as Rig
    private fun pull(from: Any, to: Any) = seen().let { s -> dragOn("scene") { s.at(from) to s.at(to) } }

    private var snap = ""; private var count = 0
    /** A picture of this step, when a test wants them. */
    private fun shot(on: Heard) { if (snap.isNotEmpty() && !on.still) shoot("x-$snap-${++count}") }
    private fun film(way: String, depth: Int, still: Boolean = false, walk: (Heard) -> Unit) { snap = "$way-$depth"; count = 0; val h = open(Mode.TEACH, way, depth = depth, still = still); shot(h); walk(h); assertTrue("$way at $depth did not end: ${onScreen()}", h.done); snap = "" }
    /** What can be pressed that has words on it. */
    private fun offered(): List<String> = rule.onAllNodes(SemanticsMatcher("has words") { n -> n.config.getOrNull(SemanticsActions.OnClick) != null && !n.config.contains(SemanticsProperties.Disabled) && n.config.getOrNull(SemanticsProperties.Text) != null }).fetchSemanticsNodes().map { it.config[SemanticsProperties.Text].joinToString { t -> t.text } }

    private fun standFirst(h: Heard) { val m = Model.KITE; tapOn("It will hold"); assertEquals("the first guess is a real answer", listOf(false), h.answers.map { it.correct }); assertEquals(h.answers[0].bugAnswers[Bug.LOOKS], h.answers[0].given); tick(3500); shot(h); tapOn("Lay another stone"); shot(h); assertFalse(offers("Find out why"))
        repeat(3) { val s = seen(); val r = rig(); dragOn("scene") { s.at(r.ps[1]) to s.at(r.ps[1]) + Offset(if (it % 2 == 0) 120f else -140f, 60f) } }; shot(h); tapOn("Find out why"); shot(h)
        tapOn("Bracket side, corner, side"); pull(m.id("AB = AD"), "0"); shot(h); pull(m.id("∠BAC = ∠DAC"), "1"); tapOn("Side AC"); shot(h); pull(m.seen, "2"); pull(m.twins, "top"); shot(h)
        tapOn("Drop the sack"); tick(2500); shot(h); tapOn("Try other kites"); tick(5000); shot(h); tapOn("Go on") }
    private fun standFree(h: Heard) { val m = Model.BOW; tapOn("Bracket side, side, side"); shot(h); tapOn("Bracket side, corner, side"); tapOn("Stone ${rig().cast.said[m.id("AM = DM")]}"); tapOn("Socket 1"); pull(m.id("BM = CM"), "2"); tapOn("The crossing"); shot(h); pull(m.seen, "1"); tapOn("Stand "); shot(h); tapOn("Drop the sack"); tick(2500); shot(h); tapOn("Go on") }
    private fun standLoop(h: Heard) { assertFalse(offers("Drop the sack")); pull(rig().top, "2"); shot(h); pull(rig().cast.model.twins, "top"); shot(h); tapOn("Drop the sack"); tick(3500); shot(h); tapOn("Go on") }
    private fun standSpare(h: Heard) { val r = rig(); val st = r.stones; for (f in st) { tapOn("Stone ${r.cast.said[f]}"); tick(3500); shot(h); tapOn("Put it back") }; assertEquals(1, h.answers.size); shot(h); tapOn("Go on") }

    override val walks: Map<String, (Heard) -> Unit> = mapOf(
        "stand-on" to { h -> when (h.depth) { 2 -> standFirst(h); 3 -> { standFree(h); standLoop(h) }; else -> { standLoop(h); standSpare(h) } } },
        "painted-legs" to { h -> repeat(2) { k -> val q = seen().what as Certain; (q.facts - q.right.toSet()).forEach { tapOn("Plank ${q.cast.said[it]}") }; shot(h); tapOn("Look from the side"); if (k == 0) dragOn("scene") { Offset(200f, 500f) to Offset(320f, 500f) } else tapOn("Push the shelf"); tick(1500); shot(h); tapOn(if (k == 0) "Next wall" else "Go on") }; assertTrue(h.answers.all { it.correct } && h.answers.size == 2) },
        "who-says" to { h -> repeat(if (h.depth <= 1) 3 else 2) { val w = seen().what as Walkway
            if (w.stops.size == 3) { var n = 0; while (offers("Says who?") && n++ < 5) { tapOn("Says who?", ms = 1500); shot(h) }; tapOn("Go on") } else { tapOn("Says who?", ms = 1500); shot(h); val at = seen(); dragOn("scene", steps = 1) { at.at(2) to at.at(2) }; tick(1500); shot(h); tapOn("Back up"); tapOn("Door", nth = 2, ms = 1500); shot(h); tapOn("Says who?", ms = 1500); shot(h)
                if (h.depth >= 3) for (s in offered()) if (!offers("Go on")) { tapOn(s); shot(h) }; tapOn("Go on") } } },
        "from-the-top" to { h -> if (h.depth == 3) { repeat(3) { tapOn("What next?"); shot(h) }; tapOn("Cut that rope"); shot(h); tapOn("My turn") }; repeat(if (h.depth == 3) 2 else 3) { shot(h); var n = 0; while (!offers("Go on")) { check(n++ < 14); val mob = seen().what as Mobile; if (offers("Cut that rope")) { shot(h); tapOn("Cut that rope") } else { offered().firstOrNull { it.startsWith("a third") }?.let { tapOn(it); shot(h) }; val k = mob.open()!!; val ws = mob.ways(k); val best = mob.best(k)!!.br; tapOn((if (n == 2 && ws.size > 1) ws.first { it.br != best } else ws.first { it.br == best }).br.wish) } }; shot(h); tapOn("Go on") } },
        "open-floor" to { h -> val y = seen().what as Yard; for ((i, f) in y.floors.withIndex()) { for ((k, x) in f.withIndex()) { val s = seen(); if (i == 0) dragOn("scene") { s.at(x) to s.at("$k") } else tapOn("Stone ${y.cast.said[x]}") }; if (i < 3) shot(h); tapOn("It stands", ms = 2500); if (i < 3) shot(h); tapOn("Clear the floor") }; assertEquals(y.floors.map { it in y.good }, h.answers.map { it.correct }); shot(h); tapOn("Go on") },
        "eyes-shut" to { h -> var n = 0; val asks = Regex("told you|Why\\?|have told me|Not yet"); while (!offers("Go on")) { check(n++ < 12); val all = offered(); for (l in all) { tapOn(l); if (n < 4) shot(h); if (offers("Go on") || !asks.containsMatchIn(words())) break } }; shot(h); h.answers.single().let { assertEquals("the first sentence said too soon is told", !it.correct, it.given.orEmpty().startsWith("too soon: ")) }; tapOn("Go on") })

    @Test fun t_stand() { for (d in 2..4) film("stand-on", d, walk = walks.getValue("stand-on")) }
    @Test fun t_shelf() { for (d in 1..3) film("painted-legs", d, walk = walks.getValue("painted-legs")) }
    @Test fun t_says() { for (d in 1..3) film("who-says", d, walk = walks.getValue("who-says")) }
    @Test fun t_top() { for (d in 3..4) film("from-the-top", d, walk = walks.getValue("from-the-top")) }
    @Test fun t_floor() { for (d in 3..4) film("open-floor", d, walk = walks.getValue("open-floor")) }
    @Test fun t_eyes() { for (d in 3..4) film("eyes-shut", d, walk = walks.getValue("eyes-shut")) }

    /** Someone who believes every leg can say so, and is heard. */
    @Test fun t_allReal() { val h = open(Mode.TEACH, "painted-legs", depth = 1); val q = seen().what as Certain; assertFalse(offers("Look from the side")); tapOn("All the legs are real"); tapOn("Plank ${q.cast.said[q.facts[0]]}"); tapOn("All the legs are real"); tapOn("Look from the side"); assertFalse(h.answers.single().correct); assertEquals(q.bugAnswers[Bug.LOOKS], h.answers[0].given); tapOn("Push the shelf"); tick(1500); shoot("x-all-real"); assertTrue(onScreen(), words().contains("only looked right")) }
    /** Opens this question. */
    private fun ask(q: Q, still: Boolean = false, depth: Int = 2) = open(Mode.ASK, problem = q, still = still, depth = depth)
    private fun made(seed: Int, make: (kotlin.random.Random) -> Q?): Q { val r = kotlin.random.Random(seed); while (true) make(r)?.let { return it } }
    private val look = org.navgurukul.geometry.core.learn.Look(tilt = 0.6, noBase = 0.6)
    /** Gives this answer by hand. [right]: the true one; otherwise something a person might say that is not so. */
    private fun reply(q: Q, right: Boolean) { val c = q.cast; when (q) {
        is Certain -> { (if (right) q.right else q.facts).forEach { tapOn(c.said[it]) }; tapOn("That is all") }
        is Legs -> { val br = if (right) q.rule.br else q.brackets.firstOrNull { it != q.rule.br } ?: q.rule.br; if (q.brackets.size > 1) tapOn("Bracket ${br.plain}"); assertFalse(offers("That holds it")); val legs = if (right) q.rule.legs.reversed() else (pick(q.facts, br.needs.size).first { !q.right(br, it) }); legs.forEach { f -> pressClaim(c.said[f]) }; tapOn("That holds it") }
        is Painted -> { if (right && q.bad == null || !right && q.bad != null) tapOn("All stand") else tapOn("Line ${if (right) q.bad else 1}."); tapOn("That is it") }
        is Build -> { fun lay(l: Line) { tapOn("Lay ${c.said[l.fact]}" + if (q.bare && l.how == How.STEP) "" else ", ${if (l.how == How.STEP) l.br!!.plain else l.why()}"); if (q.bare && l.how == How.STEP) tapOn(l.br!!.plain) }
            if (right) { val at = ArrayList(q.given); var n = 0; while (q.top !in at) { check(n++ < 9); val l = q.cards.first { it.fact !in at && it.works(c.model, q.given, at) }; lay(l); at += l.fact } } else { assertFalse(offers("That settles it")); lay(q.cards.first { it.fact == q.top }) }; tapOn("That settles it") }
        is Spare -> { if (right) q.spare.forEach { pressClaim(c.said[it]) } else pressClaim(c.said[q.stones.first { it !in q.spare }]); if (right && q.spare.isEmpty()) tapOn("None can go"); tapOn("That is all") }
        is Anew -> { if (right) q.right.forEach { tapOn("Figure ${it + 1}") } else tapOn("On none of them"); tapOn("That is all") }; is Lend, is Trick -> error("not asked so") }; tick(1500) }
    private fun pressClaim(t: String) { tapOn(t) }
    @Test fun u_asks() { val makes: List<Pair<String, (kotlin.random.Random) -> Q?>> = listOf("certain" to { r -> Make.certain(r, look) }, "legs" to { r -> Make.legs(r, look, words = false) }, "legsw" to { r -> Make.legs(r, look, words = true) }, "painted" to { r -> Make.painted(r, look) }, "build" to { r -> Make.build(r, look, 3, bare = false) }, "bare" to { r -> Make.build(r, look, 2, bare = true) }, "spare" to { r -> Make.spare(r, look, 4, words = false) }, "sparew" to { r -> Make.spare(r, look, 3, words = true) }, "anew" to { r -> Make.anew(r, { look }) })
        for ((name, m) in makes) for ((k, right) in listOf(true, false).withIndex()) for (seed in 1..3) { val q = made(seed * 7 + k, m); val h = ask(q); val pic = seed == 1; if (pic && right) shoot("y-$name-ask"); reply(q, right); if (pic) shoot("y-$name-$right"); assertEquals("$name: ${onScreen()}", 1, h.answers.size); assertEquals("$name ${h.answers[0].given} for ${q.answer}: ${onScreen()}", right, h.answers[0].correct); assertTrue(h.answers[0].stage != null); tapOn("Go on"); assertTrue(h.done) } }

    /** Does what a repair asks for, up to its question. */
    private fun mend(bug: String, h: Heard) { fun pic(n: String) { if (!h.still) shoot("r-$bug-$n") }
        assertFalse("$bug lets you go on before you did anything", offers("I see")); when (bug) {
            Bug.LOOKS -> { val s = seen(); @Suppress("UNCHECKED_CAST") val ps = s.what as List<P>; val out = ps[0] + (ps[3] - ps[0]) * 0.45; dragOn("scene") { s.at(ps[3]) to s.at(out) } }
            Bug.SEEN -> tapOn("Slide it off", ms = 1500); Bug.SELF -> { tapOn("Left thread"); pic("one"); assertFalse(offers("I see")); tapOn("Right thread", ms = 1500) }
            Bug.REASON -> { @Suppress("UNCHECKED_CAST") val q = seen().what as List<P>; val s = seen(); val o = org.navgurukul.geometry.core.geo.centroid(q); dragOn("scene") { s.at(q[2]) to s.at(o + (q[2] - o) * 1.7) }; tick(1200) }
            Bug.REVERSE -> { tapOn("Stone "); assertFalse(offers("I see")); pic("asks"); tapOn("Bracket, turn it round", ms = 1200); val s = seen(); dragOn("scene") { s.at("stone") to s.at("mid") }; tick(500) }
            Bug.EVERY -> { val r = rig(); for (f in r.stones) { tapOn("Stone ${r.cast.said[f]}"); tick(3500); pic("${f}"); tapOn("Put it back") } }
            else -> { val s = seen(); val long = s.what as Int; tapOn("Longer tape"); dragOn("scene") { s.at(4) to s.at(long) }; pic("tape"); tapOn("Cut the tape", ms = 2000) } }
        pic("done"); tapOn(if (bug == Bug.EVERY) "Go on" else "I see") }
    @Test fun v_repairs() { for (bug in Bug.ALL) for (still in listOf(false, true)) { val h = open(Mode.REPAIR, bug, suspect = bug, still = still, seed = if (still) 4 else 3); if (!still) shoot("r-$bug-0"); mend(bug, h); val before = h.answers.size
        val q = seen().what as Q; assertTrue("$bug asks what it does not get wrong: ${q.family}", bug in q.bugAnswers); if (!still) shoot("r-$bug-ask"); if (still) { reply(q, false); assertFalse(h.answers.last().correct); tapOn("Go on"); assertFalse(h.done); val again = seen().what as Q; reply(again, true) } else reply(q, true)
        assertTrue(h.answers.last().correct); assertEquals(before + (if (still) 2 else 1), h.answers.size); tapOn("Go on"); assertTrue("$bug: ${onScreen()}", h.done); assertTrue(h.keep != null) } }

    /** One night: [win] or not at the first try. */
    private fun evening(h: Heard, win: Boolean, pic: String = "") { val q = seen().what as Lend; val n = q.night; val before = h.answers.size; assertFalse(offers("Goodnight")); if (pic.isNotEmpty()) shoot("g-$pic-0")
        fun put(xs: Collection<Int>) { if (q.one) tapOn("Stone ${q.cast.said[xs.first()]}") else xs.forEachIndexed { i, s -> if (i == 0) { val at = seen(); dragOn("scene") { at.at(s) to at.at("0") }; tick(300) } else tapOn("Stone ${q.cast.said[s]}", ms = 300) } }
        val good: Collection<Int> = if (q.one) listOf(n.spare.first()) else n.wins.first(); if (!win) { val bad = if (q.one) listOf(n.stones.first { it !in n.spare }) else n.choices.filter { it.toSet() !in n.wins }.let { c -> c.firstOrNull { q.cast.model.stands(maskOf(it), n.top) } ?: c.first() }; put(bad); if (pic.isNotEmpty()) shoot("g-$pic-set"); tapOn("Goodnight", ms = 10_000); if (pic.isNotEmpty()) shoot("g-$pic-fell"); assertTrue(onScreen(), offers("Clear up")); assertFalse(h.answers.last().correct); tapOn("Clear up", ms = 300); if (pic.isNotEmpty()) shoot("g-$pic-again"); if (!q.one) for (s in bad) tapOn("Stone ${q.cast.said[s]}", ms = 300) }
        put(good); if (pic.isNotEmpty()) shoot("g-$pic-good"); tapOn("Goodnight", ms = 2600); if (pic.isNotEmpty()) shoot("g-$pic-night"); tick(9_000); if (pic.isNotEmpty()) shoot("g-$pic-morning"); assertEquals("only first tries count", before + 1, h.answers.size); assertEquals(win, h.answers.last().correct) }
    private fun leave() { if (offers("Next night")) tapOn("Next night") else tapOn("Go home") }
    @Test fun w_gameWon() { for (level in listOf(0.0, 0.5, 0.95)) { val h = open(Mode.PLAY, level = level, seed = 5); var n = 0; while (!h.done) { check(n < 5); evening(h, true, if (n == 0 || level == 0.95) "$level-$n" else ""); if (level == 0.95 && offers("Make a night")) { tapOn("Make a night"); val open = offered().filter { "=" in it || "∥" in it }; open.take(5).forEach { tapOn(it) }; shoot("g-make"); tapOn("Let the phone try", ms = 3000); shoot("g-made"); tapOn("Change it"); tapOn(open[0]); tapOn(open[5]); tapOn("Let the phone try", ms = 3000); tapOn("Go home") } else leave(); n++ }; assertEquals(4, h.answers.size); assertTrue(h.answers.all { it.correct && it.family == "may-go" }); assertTrue(h.keep != null) } }
    @Test fun w_gameLost() { for (level in listOf(0.0, 0.4, 0.8)) { val h = open(Mode.PLAY, level = level, seed = 8); evening(h, false, "lost-$level"); leave(); while (!h.done) { evening(h, false); leave() }; assertTrue(h.answers.none { it.correct }) } }
    /** The night can be cut short, and nothing is lost by it. */
    @Test fun w_gameSkipped() { val h = open(Mode.PLAY, level = 0.5, seed = 6); val q = seen().what as Lend; q.night.wins.first().forEach { tapOn("Stone ${q.cast.said[it]}") }; tapOn("Goodnight", ms = 900); var n = 0; while (offers("Skip ahead")) { check(n++ < 5); tapOn("Skip ahead", ms = 100) }; assertEquals(q.night.places, n); assertTrue(onScreen(), offers("Next night")); assertTrue(h.answers.single().correct) }
    @Test fun w_gameShown() { val h = open(Mode.PLAY, level = 0.5, seed = 9); val q = seen().what as Lend; val bad = q.night.choices.first { it.toSet() !in q.night.wins }; repeat(2) { k -> if (k == 0) bad.forEach { tapOn("Stone ${q.cast.said[it]}") }; assertFalse(offers("Show me one")); tapOn("Goodnight", ms = 10_000); tapOn("Clear up") }; tapOn("Show me one", ms = 11_000); assertTrue(onScreen(), offers("Next night")); assertEquals(1, h.answers.size) }

    @Test fun x_proves() { val met = HashSet<String>(); for (depth in 3..4) for (seed in 1..9) for (right in listOf(true, false)) { val h = open(Mode.PROVE, depth = depth, seed = seed); val what = seen().what!!; val kind = what::class.simpleName!!; val pic = met.add("$kind$right"); val name = "z-$kind-$right"; if (pic) shoot("$name-0")
        when (what) { is Build -> { val at = ArrayList(what.given); if (right) while (what.top !in at) { val l = what.cards.first { it.fact !in at && it.works(what.cast.model, what.given, at) }; tapOn("Lay ${what.cast.said[l.fact]}, ${if (l.how == How.STEP) l.br!!.plain else l.why()}"); at += l.fact } else tapOn("Lay ${what.cast.said[what.top]}"); if (pic) shoot("$name-1"); tapOn("That settles it"); assertEquals(0, h.answers.size); tapOn("Not any more"); if (pic) shoot("$name-2"); tapOn("That is my answer") }
            is Loop -> { tapOn("The ending is certain"); tapOn(if (right) "His reason does not" else "His reason shows it"); if (pic) shoot("$name-1"); tapOn("That is what I say"); if (right) { what.mend!!.legs.forEach { tapOn(what.cast.said[it]) }; if (pic) shoot("$name-2"); tapOn("Now it holds") } }
            is Trick -> { tapOn(if (right) "Line 5" else "Line ${1 + seed % 4}."); if (pic) shoot("$name-1"); tapOn("That is it", ms = 2500) }; else -> error(kind) }
        if (pic) shoot("$name-3"); assertEquals("$kind ${onScreen()}", 1, h.answers.size); assertEquals("$kind $right ${h.answers[0].given}", right, h.answers[0].correct); tapOn("Go on"); assertTrue(h.done) }; assertEquals(6, met.size) }
}
