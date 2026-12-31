package org.navgurukul.geometry.g15

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.bench.Heard
import org.navgurukul.geometry.bench.TopicBench
import org.navgurukul.geometry.bench.dragOn
import org.navgurukul.geometry.bench.letGo
import org.navgurukul.geometry.bench.offers
import org.navgurukul.geometry.bench.sees
import org.navgurukul.geometry.bench.slide
import org.navgurukul.geometry.bench.tapOn
import org.navgurukul.geometry.bench.type
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Mode
import org.navgurukul.geometry.kit.geo.Tilt
import org.robolectric.annotation.Config
import kotlin.math.abs
import kotlin.math.sign
import kotlin.random.Random

class G15Test : TopicBench(G15) {
    private val seen: Seen get() = rule.onNodeWithTag("scene").fetchSemanticsNode().config[Shown] as Seen
    /** Shoots, and holds the words to the promise: at most two short sentences, in the room kept for them. */
    private fun look(name: String) { shoot(name); if (font != 1f) return; val n = rule.onNodeWithTag("words").fetchSemanticsNode(); val dp = n.layoutInfo.density.density; val h = n.size.height / dp; val lines = n.children.map { (it.size.height / dp / 21).toInt() }
        if (h > 95 || lines.isNotEmpty() && lines[0] > 2 || lines.size > 1 && lines[1] > 1) long += "$name: $lines, $h dp: ${words().substringBefore(" | [")}" }
    private val long = ArrayList<String>()
    @org.junit.After fun short() { assertTrue("Too many words:\n" + long.joinToString("\n"), long.isEmpty()) }
    /** From one place of the scene to another, with a finger. */
    private fun drag(a: P, b: P, steps: Int = 14, hold: Boolean = false) { val s = seen; dragOn("scene", steps, hold) { s.at(a) to s.at(b) } }
    private fun touch(p: P) { val s = seen; dragOn("scene", 1) { s.at(p) to s.at(p) + Offset(1f, 0f) } }
    private fun go(name: String, ms: Long = 900) = tapOn(name.replace("'", ""), ms = ms)
    private fun beat(b: String) = assertEquals("On screen: ${onScreen()}", b, seen.beat)
    private var pics: String? = null; private var n = 0
    /** Set for a play on a small phone or with big letters: then every step must fit, and no pictures are taken but the first of each scene. */
    private var tight = false
    private fun pic(s: String) { val name = pics ?: return; val it = "$name-${(++n).toString().padStart(2, '0')}-$s"; if (tight) { if (n % 4 == 1) shoot(it); fits(it) } else look(it) }
    private fun film(name: String, h: () -> Unit) { pics = name; n = 0; h(); pics = null }

    // ---------------------------------------------------------------- aim at what isn't there
    private fun dark(h: Heard, bad: Boolean = false) { val v = seen.what as Night; val r = v.room; beat("BET"); assertFalse(offers("Switch on")); fun m(x: Double) = v.at(P(x, 0.0))
        pic("open"); drag(m(if (r.spot < r.middle) r.l - 1.5 else 1.5), m(if (bad) r.middle else r.spot)); pic("mark"); go("Switch on", 300); pic("fly"); tick(1500); beat("LIT"); pic("lit"); assertEquals(1, h.answers.size); assertEquals(!bad, h.answers[0].correct); if (bad) assertEquals(h.answers[0].bugAnswers[Bug.MIDDLE], h.answers[0].given)
        go(if (bad) "A sure way" else "Go on"); beat("PULL"); pic("pull"); assertFalse(offers("Swing the room over"))
        drag(v.keys, if (bad) Wrong.pages(v.glass, v.keys).minBy { it far v.keys } else v.twin); pic("pulled"); go("Swing the room over", 500); pic("swing"); tick(3200); assertEquals(2, h.answers.size); assertEquals(!bad, h.answers[1].correct); if (bad) assertEquals(h.answers[1].bugAnswers[Bug.PAGE], h.answers[1].given)
        if (bad) { beat("MEND"); pic("mend"); drag(seen.more as P, v.twin) }
        tick(700); beat("SAME"); pic("same"); go("Next"); beat("AIM"); drag(v.torch, v.twin, hold = true); pic("aim"); letGo(); tick(1000); pic("fold"); tick(1800); beat("SHONE"); pic("shone")
        go("Next"); beat("SLIDE"); drag(m(r.spot), m(1.0)); drag(m(1.0), m(r.l - 1)); pic("slide"); go("Next") }
    private fun door(h: Heard) { beat("DOOR"); pic("door"); val key = seen.more as P; val e = (seen.what as Glass).on(5.2); drag(e, P.polar(5.2, e.dir + 30 * sign(e cross key))); assertTrue(onScreen(), sees("twice")); pic("doorturned"); go("Next"); beat("PULL"); val g = seen.what as Glass; val k = seen.more as P; pic("doorask"); drag(k, g.twin(k)); go("Look", 1200); pic("doortold"); assertTrue(h.answers.last().toString(), h.answers.last().correct); go("Next") }
    private fun tiles(h: Heard) { beat("TILES0"); pic("tiles0"); go("Key left"); go("Key up"); go("Key up"); pic("tiles0b"); go("Next"); beat("TILES1"); go("Second number"); assertTrue(sees("stayed")); pic("tiles1"); go("First number"); beat("TILES2"); go("Key left"); go("Key up"); go("Key up"); pic("tiles2"); go("Next"); beat("TILES3"); val q = seen.more as Address; touch(q.truth); pic("tiles3"); go("Here"); pic("tiles3b"); assertTrue(h.answers.last().correct); go("Next"); pic("words"); go("Keep this") }

    // ---------------------------------------------------------------- the other ways in
    private fun stand(h: Heard, bad: Boolean = false) { beat("EYE"); pic("eye"); fun mark(far: Boolean) { val g = seen.what as Glass; @Suppress("UNCHECKED_CAST") val ps = seen.more as List<P>; val s = seen; for (p in ps) { val q = if (far) Wrong.pages(g, p)[0] else g.twin(p); dragOn("scene", 1) { s.at(q) to s.at(q) + Offset(1f, 0f) } } }
        assertFalse(offers("Here")); mark(bad); pic("marked"); go("Here"); beat("TURN"); pic("turn"); var i = 0; while (!offers("It stands")) { tapOn("Turn it clockwise", ms = 60); assertTrue("never stands", i++ < 70) }; pic("stands"); go("It stands"); beat("AGAIN"); pic("again"); mark(false); go("Here", 500); pic("fold"); tick(1800); beat("GAPS"); pic("gaps"); go("Another one"); beat("HEAD"); pic("head"); mark(bad); go("Here", 1500); tick(2200); beat("SEEN"); pic("seen"); go("Next"); beat("PAPER"); pic("paper"); assertEquals(3, h.answers.size); go("Done") }
    private fun boats(h: Heard) { var k = 0; while (!h.done) { assertTrue("round and round: ${onScreen()}", k++ < 30); val b = seen.beat; when (b) {
        "FIRST", "SECOND" -> { pic(b); val p = seen.what as Harbour; for ((i, e) in p.mine.zipWithNext().withIndex()) { drag(e.first, e.second, 18, hold = i == 0); if (i == 0) { pic("$b-drive"); letGo() } }; assertTrue("not home: ${seen.beat} ${onScreen()}", seen.beat == "$b!"); pic("$b-home"); go("Next") }
        "WHICH" -> { pic(b); go("up", 1500); pic("$b-told"); go("Next") }
        "MEET" -> { pic(b); val p = seen.what as Harbour; val at = seen.more as P; drag(at, p.glass.foot(at)); beat("MEET!"); pic("met"); go("Next") }
        "CROSS" -> { val p = seen.what as Harbour; val at = seen.more as P; val n = p.glass.n; drag(at, at + n * 2.2); beat("CROSS!"); pic("crossed"); go("Keep this") }
        else -> throw AssertionError("$b: ${onScreen()}") } } }
    private fun wheel(name: String, v: Double) = slide(name, v.toFloat())
    private val kinds = mapOf(Address.Way.UP to "x = …", Address.Way.ACROSS to "y = …", Address.Way.RISING to "y = x …", Address.Way.FALLING to "y = −x …")
    private fun wayOf(g: Glass) = Address.Way.entries.flatMap { w -> (-6..6).map { w to it } }.first { (w, k) -> w.glass(k).same(g) }
    private fun secret(h: Heard, bad: Boolean = false) { for (r in 0..1) { beat("ASK"); pic("ask$r"); val g = seen.what as Glass; val p = listOf(P(3, 1), P(3, 2), P(4, 1)).first { abs(g.off(it)) > 0.1 }; assertFalse(offers("I know her mirror")); wheel("First number", p.x); wheel("Second number", p.y); go("Send", 1500); pic("sent$r"); go("I know her mirror"); beat("NAME"); val (w, k) = wayOf(g)
            if (bad && r == 0) { go("Let me see the pair"); beat("PEEK"); pic("peek"); go(kinds.getValue(if (w == Address.Way.UP) Address.Way.ACROSS else Address.Way.UP)); wheel("Mirror number", 4.0); go("This one"); beat("FIX"); pic("fix"); assertFalse(h.answers.last().correct); assertEquals(1, h.answers.last().hints) }
            go(kinds.getValue(w)); wheel("Mirror number", k.toDouble()); pic("name$r"); go(if (bad && r == 0) "There" else "This one"); beat("FOUND"); pic("found$r"); assertEquals(r + 1, h.answers.size); assertEquals(!(bad && r == 0), h.answers.last().correct); go("Next") }
        beat("RULE"); pic("rule"); val bits = (seen.what as List<*>).map { it!!.javaClass.getDeclaredMethod("getSay").apply { isAccessible = true }.invoke(it) as String }; if (bad) { go(bits[1]); go(bits[0]); go("Try the rule"); beat("RULE"); pic("rulebad"); assertFalse(h.answers.last().correct) }; go(bits[0]); go(bits[1]); go("Try the rule"); beat("KEPT"); pic("kept"); go("Keep it") }
    private fun black(h: Heard, bad: Boolean = false) { var k = 0; while (!h.done) { assertTrue(k++ < 30); val b = seen.beat; when (b) {
        "NEAR" -> { pic(b); go("eyes") }; "FAR" -> { pic(b); go("eyes"); pic("$b-told"); go("Why?") }; "GUESS" -> { pic(b); go(if (bad) "More" else "The same"); assertEquals(!bad, h.answers.last().correct); if (bad) assertEquals(h.answers.last().bugAnswers[Bug.BACK], h.answers.last().given); go("Look") }
        "SLIDE" -> { pic(b); assertFalse(offers("Next")); val s = seen; dragOn("scene", 12) { s.at(P(-80, 80)) to s.at(P(-140, 80)) }; pic("$b-far"); go("Next") }
        "SHOP" -> { pic(b); assertFalse(offers("Next")); val (lo, hi) = seen.more as Pair<*, *>; drag(P(0.0, hi as Double), P(0.0, 170.0)); drag(P(0.0, lo as Double), P(0.0, 75.0)); pic("$b-wide"); assertFalse(offers("Next")); drag(P(0.0, 170.0), P(0.0, 155.0)); pic("$b-cut"); go("Next") }
        "NUMBER" -> { pic(b); val w = seen.what as Stand; val x = if (sees("lower edge")) w.low else w.need; type(num(if (bad) x - 20 else x)); go("Hang it") }
        "TOLD" -> { pic(b); go("Keep this") }
        else -> throw AssertionError(b) }; if (b == "SHOP" && !h.done && seen.beat == "SHOP") throw AssertionError("stuck in the shop: ${onScreen()}") } }
    private fun bucket(h: Heard, bad: Boolean = false) { val f = seen.what as Fields; val w = f.walk; beat("WALK"); pic("walk"); assertFalse(offers("This is the shortest")); drag(f.at(P(seen.more as Double, 0.0)), f.at(P(if (bad) w.middle else w.best, 0.0))); pic("walked"); go("This is the shortest"); assertEquals(!bad, h.answers.last().correct); pic("found"); go(if (bad) "Show me the flip" else "Find out why"); beat("FLIP"); pic("flip"); if (bad) { val off = f.at(P(w.l - 2.4, -w.q)); drag(f.garden, off); pic("flip-askew"); drag(off, f.twin) } else drag(f.garden, f.twin)
        tick(1200); beat("SWAP"); pic("swap"); assertFalse(offers("Next")); drag(f.at(P(seen.more as Double, 0.0)), f.at(P(w.best, 0.0)), 30); pic("straight"); go("Next"); beat("ORDER"); pic("order"); go(REASONS[3]); assertTrue(onScreen(), sees("must be said before")); pic("order-odd"); for (r in if (bad) listOf(2, 0, 1, 3) else listOf(0, 2, 1, 3)) go(REASONS[r]); pic("ordered"); go("Next"); beat("NEW"); pic("new"); val q = seen.what as Fields
        if (sees("Put it there")) { type(num(q.walk.best * 100)); go("Put it there", 1500) } else { drag(q.at(P(seen.more as Double, 0.0)), q.at(P(q.walk.best, 0.0))); go("Here", 1500) }; assertTrue(h.answers.last().correct); pic("told"); go("Keep this") }

    override val walks: Map<String, (Heard) -> Unit> = mapOf(
        "aim-at-nobody" to { h -> dark(h); if (!h.done) door(h); if (!h.done) tiles(h) }, "stand-it-up" to { h -> stand(h) }, "drive-twin" to { h -> boats(h) }, "secret-mirror" to { h -> secret(h) }, "black-glass" to { h -> black(h) }, "one-bucket" to { h -> bucket(h) })

    @Test fun p_aim() { film("aim1") { val h = open(Mode.TEACH, "aim-at-nobody", depth = 1); dark(h, true); assertTrue(h.done); assertNotNull(h.keep) }; film("aim3") { val h = open(Mode.TEACH, "aim-at-nobody", depth = 3, seed = 4); dark(h); door(h); tiles(h); assertTrue(h.done) } }
    @Test fun p_stand() { film("stand1") { val h = open(Mode.TEACH, "stand-it-up", depth = 1); stand(h, true); assertTrue(h.done); assertEquals(listOf(false, true, false), h.answers.map { it.correct }) }; film("stand2") { val h = open(Mode.TEACH, "stand-it-up", depth = 2, seed = 3); stand(h); assertTrue(h.answers.all { it.correct }) } }
    @Test fun p_boats() { film("boats1") { val h = open(Mode.TEACH, "drive-twin", depth = 1); boats(h) }; film("boats2") { val h = open(Mode.TEACH, "drive-twin", depth = 2, seed = 5); boats(h) } }
    @Test fun p_secret() { film("secret2") { val h = open(Mode.TEACH, "secret-mirror", depth = 2); secret(h, true); assertTrue(h.done) }; film("secret3") { val h = open(Mode.TEACH, "secret-mirror", depth = 3, seed = 6); secret(h) } }
    @Test fun p_black() { film("black1") { val h = open(Mode.TEACH, "black-glass", depth = 1); black(h, true) }; film("black2") { val h = open(Mode.TEACH, "black-glass", depth = 2); black(h, true) }; film("black3") { val h = open(Mode.TEACH, "black-glass", depth = 3); black(h) } }
    @Test fun p_bucket() { film("bucket3") { val h = open(Mode.TEACH, "one-bucket", depth = 3); bucket(h, true); assertTrue(h.done) }; film("bucket4") { val h = open(Mode.TEACH, "one-bucket", depth = 4, seed = 3); bucket(h) } }

    // ---------------------------------------------------------------- questions, repairs, game, proofs
    /** Answers the question on screen, truly or as a wrong idea would. */
    private fun reply(h: Heard, bug: String? = null) { val was = h.answers.size; val q = seen.what; pic("ask"); fun ends(g: Glass, p: P, q: P) = g.along(mid(p, q)).let { listOf(g.on(it - 3), g.on(it + 3)) }
        when (q) {
            is FindTwin -> { touch(if (bug == null) q.truth else q.others.getValue(bug)); pic("put"); go("Here", 1500) }
            is HangMirror -> { assertFalse(offers("It hangs")); val g = if (bug == null) q.truth else q.page; val (a, b) = seen.more as Pair<*, *>; val to = (if (q.tiles) Hall.hooks(g)!!.toList() else ends(g, q.p, q.q)).sortedBy { it far a as P }; drag(a as P, to[0]); drag(b as P, to[1]); pic("put"); go("It hangs") }
            is FlipStick -> { val ps = when (bug) { null -> q.truth; Bug.SLID -> q.slid; Bug.ONE -> q.stay!!; else -> q.page }; for (p in ps) touch(p); pic("put"); go("Here", 1500) }
            is Address -> if (q.name) { assertFalse(offers("This one")); val say = if (bug == null) q.answer else q.bugAnswers.getValue(bug); val (w, k) = Address.Way.entries.flatMap { w -> (-12..12).map { w to it } }.first { (w, k) -> w.glass(k).name() == say }; go(kinds.getValue(w)); wheel("Mirror number", k.toDouble()); pic("put"); go("This one") }
                else { assertFalse(offers("There")); val p = if (bug == null) q.truth else q.others.getValue(bug); wheel("First number", p.x + if (p.x == 0.0) 1 else 0); wheel("First number", p.x); wheel("Second number", p.y); pic("put"); go("There") }
            is Night -> { assertFalse(offers("Strike")); val r = q.room; val x = when (bug) { null -> r.spot; Bug.MIDDLE -> r.middle; else -> r.l - 0.2 }; drag(q.at(P(seen.more as Double, 0.0)), q.at(P(x, 0.0))); pic("put"); go("Strike", 2200) }
            is Stand -> error("told by the family")
            is Stick -> { val t = seen.more as TwinTruth; assertFalse(offers("Always")); go("Turn the mirror clockwise"); drag(q.a, q.a * 0.8); pic("put"); go((if (bug == null) t.answer else t.bugAnswers.getValue(bug)).replaceFirstChar { it.uppercase() }) }
            else -> error("$q") }
        assertEquals(onScreen(), was + 1, h.answers.size); val e = h.answers.last(); assertEquals("$e", bug == null, e.correct); if (bug != null) assertEquals("$e", e.bugAnswers.getValue(bug), e.given); assertNotNull(e.stage); pic(if (bug == null) "right" else "wrong") }
    private fun number(h: Heard, q: HowMuch, bug: String?) { pic("ask"); assertFalse(offers("That is it")); type(if (bug == null) q.answer else q.bugAnswers.getValue(bug)); go("That is it", 1500); assertEquals(bug == null, h.answers.last().correct); pic(if (bug == null) "right" else "wrong") }
    private fun ask(q: Quest, bug: String?, seed: Int, depth: Int = 2): Heard { val h = open(Mode.ASK, seed = seed, depth = depth, problem = q); if (q is HowMuch) number(h, q, bug) else reply(h, bug); go("Next"); assertTrue(onScreen(), h.done); val e = h.answers.single(); assertEquals(q.family, e.family); if (q !is Address && q !is HowMuch) assertNotNull("${q.family} tells how it looked", e.look); return h }
    /** Questions of every family, where every wrong idea can show. */
    private fun questions(rng: Random): List<Pair<Quest, String?>> { fun pick(bug: String?, make: () -> Quest): Pair<Quest, String?> { return generateSequence { make() }.first { bug == null || it.shows(bug) } to bug }; val slant = Make.WAYS.drop(4)
        return listOf(pick(null) { Make.findTwin(rng, slant.random(rng), false, 1.8) }, pick(Bug.PAGE) { Make.findTwin(rng, slant.random(rng), true, 1.8) }, pick(Bug.GLASS) { Make.findTwin(rng, slant.random(rng), false, 1.8) }, pick(null) { Make.hangMirror(rng, slant.random(rng), true) }, pick(Bug.PAGE) { Make.hangMirror(rng, slant.random(rng), false) },
            pick(null) { Make.flipStick(rng, slant.random(rng), 3, false) }, pick(Bug.SLID) { Make.flipStick(rng, slant.random(rng), 2, false) }, pick(Bug.ONE) { Make.flipStick(rng, Make.WAYS[2], 2, true) }, pick(Bug.PAGE) { Make.flipStick(rng, slant.random(rng), 3, false) },
            pick(null) { Address(Address.Way.UP, 2, P(5, -3), false) }, pick(Bug.HOME) { Address(Address.Way.UP, 2, P(5, -3), false) }, pick(Bug.NUMBER) { Address(Address.Way.ACROSS, 0, P(3, 2), false) }, pick(Bug.PAGE) { Address(Address.Way.RISING, 2, P(3, 1), false) }, pick(null) { Address(Address.Way.FALLING, 1, P(3, 2), true) }, pick(Bug.NUMBER) { Address(Address.Way.UP, -3, P(1, 2), true) },
            Bounce(DarkRoom.FIRST, true, true) to null, Bounce(DarkRoom.FIRST, true, false) to Bug.MIDDLE, Bounce(DarkRoom.FIRST, false, true) to Bug.GLASS, HowMuch(HowMuch.What.GLASS, 150) to null, HowMuch(HowMuch.What.SEEN, 45) to null, HowMuch(HowMuch.What.BACK, 40, 50, 100) to Bug.BACK, HowMuch(HowMuch.What.LOW, 140) to null) + TwinTruth.Kind.entries.map { k -> TwinTruth(k).let { q -> q to q.bugAnswers.keys.firstOrNull() } } + (TwinTruth(TwinTruth.Kind.SAME_LONG) to null) }
    @Test fun q_ask() { film("ask") { for ((i, q) in questions(Random(11)).withIndex()) { pics = "ask${(i + 1).toString().padStart(2, '0')}"; n = 0; ask(q.first, q.second, i + 1, if (i % 3 == 2) 3 else 2) } } }

    private fun mend(h: Heard, bug: String) { val b = seen; pic("mend"); when (bug) {
        Bug.PAGE -> { val q = b.what as FindTwin; assertFalse(offers("Fold the paper")); val c = mid(q.p, q.truth); val r = q.p far c; drag(c + P(r, 0.0), c + P(0.0, r) * 1.0, 20); repeat(8) { go("Turn it clockwise", 60) }; pic("turned"); go("Fold the paper", 500); pic("fold"); tick(1800); pic("folded") }
        Bug.SLID -> { drag(b.more as P, b.what as P); pic("covers"); go("Turn it clockwise"); go("Turn it clockwise"); pic("turned"); go("Turn it over", 300); pic("rolling"); tick(900); beat("FITS"); pic("fits") }
        Bug.ONE -> { drag(b.more as P, b.what as P); pic("both") }
        Bug.GLASS -> { val v = b.what as Night; beat("GLASS0"); go("Switch on", 1700); beat("GLASS1"); pic("missed"); go("So where is it?"); assertFalse(offers("Next")); drag(v.keys, v.keys + v.glass.n * (v.front * 1.8)); pic("pulled") }
        Bug.NUMBER -> { val q = b.what as Address; val m = mid(q.p, q.truth); drag(q.p, m); pic("half"); drag(m, q.truth); pic("through") }
        Bug.HOME -> { val to = b.what as Int; repeat(to) { go(if (offers("Mirror right")) "Mirror right" else "Mirror up", 300); if (it == 0) pic("one") }; pic("there") }
        Bug.MIDDLE -> { val v = b.what as Night; repeat(((v.room.q - 1.0) * 2).toInt()) { go("Striker away from the rim", 200) }; pic("even"); assertFalse(offers("Next")); repeat(3) { if (offers("Striker away from the rim")) go("Striker away from the rim", 200) }; pic("lean") }
        else -> { repeat(6) { go("Away from the glass", 150) }; pic("far") } }
        assertTrue("$bug: ${onScreen()}", offers("Next")); go("Next") }
    /** Things said and marked in cases that the plays above do not meet. */
    @Test fun x_fairInOddCases() {
        // 075 is 75, and a lone point is no answer.
        val h = open(Mode.ASK, problem = HowMuch(HowMuch.What.GLASS, 150)); type("075"); go("That is it"); assertTrue(h.answers.single().correct); assertEquals("75", h.answers.single().given)
        fun first(b: String): Heard { for (seed in 1..40) { val p = open(Mode.PROVE, seed = seed); if (seen.beat == b) return p }; error("$b never comes first") }
        first("WORDS0"); type("."); assertFalse("a lone point", offers("That is it"))
        // The first mark right and the second wrong: the light does reach the lamp, and the words say so.
        val c = first("CORNER"); val n = seen.what as Nook; val p = seen.more as P; drag(P(0.0, p.y), n.first); drag(P(p.x, 0.0), n.then + P(if (n.then.x > 3) -1.5 else 1.5, 0.0)); go("Switch on", 2600); beat("TOLD"); assertFalse(c.answers.single().correct); assertTrue(onScreen(), sees("Mark 1 was right")); shoot("corner-one-right")
        // Going up the page at a slope of 45° is the same wrong idea as going sideways.
        val q = Address(Address.Way.RISING, 2, P(3, 1), false); val a = open(Mode.ASK, problem = q); wheel("First number", 3.0); wheel("Second number", 9.0); go("There"); assertEquals(q.bugAnswers[Bug.PAGE], a.answers.single().given)
        // A key left on the mirror walks off it, so that the card can ask which number changes.
        open(Mode.TEACH, "aim-at-nobody", depth = 3, seed = 4).let { t -> dark(t); door(t) }; repeat(4) { go("Key left") }; assertTrue(onScreen(), sees("its own twin")); go("Next"); beat("TILES1"); assertTrue(offers("First number −4"))
        // The keys bring the bucket to the best place, wherever a finger left it.
        open(Mode.TEACH, "one-bucket", depth = 3).let { b -> val f = seen.what as Fields; drag(f.at(P(seen.more as Double, 0.0)), f.at(P(f.walk.best - 0.8, 0.0))); val far = listOf("right", "left", "up", "down").map { "Bucket $it" }.filter { offers(it) }; val was = seen.more as Double; go(far[0]); val on = if ((seen.more as Double) > was) far[0] else far[1]; repeat(3) { if (abs((seen.more as Double) - f.walk.best) > 1e-6) go(on) }; assertEquals(f.walk.best, seen.more as Double, 1e-6); go("This is the shortest"); assertTrue(b.answers.single().correct) } }

    /** The question at the end of a repair, where the same wrong idea would show again. */
    private fun last(h: Heard, wrong: String?) { if (seen.what is Stand) { val a = Regex("""is (\d+).cm high""").find(words())!!.groupValues[1].toInt(); number(h, HowMuch(HowMuch.What.BACK, a, 50, 100), null) } else reply(h, wrong); go("Next"); assertTrue(onScreen(), h.done); assertNotNull(h.keep) }
    private fun repair(bug: String, seed: Int, depth: Int, wrong: Boolean, still: Boolean = false) { val h = open(Mode.REPAIR, bug, suspect = bug, seed = seed, depth = depth, still = still); mend(h, bug); last(h, bug.takeIf { wrong }); assertEquals(1, h.answers.size) }
    @Test fun r_repairs() { film("mend") { for ((i, b) in Bug.ALL.withIndex()) { pics = "mend${i + 1}-$b"; n = 0; repair(b, i + 1, 2, false); pics = null; for (seed in 10..13) repair(b, seed + i, 1 + seed % 4, seed % 2 == 0, seed == 12) } } }

    /** What a screen reader finds is where the eye finds it, and works. */
    @Test fun w_withoutSeeing() { val h = open(Mode.PLAY, level = 0.4, seed = 8); val s = seen; val p = s.what as Plan; val from = rule.onNodeWithTag("scene").fetchSemanticsNode().positionInRoot
        fun centre(name: String) = rule.onNodeWithContentDescription(name).fetchSemanticsNode().let { it.positionInRoot + Offset(it.size.width / 2f, it.size.height / 2f) - from }
        for (q in p.hall.people) assertTrue("the spot of ${place(q)}", (centre("Figure at ${place(q)}") - s.at(q)).getDistance() < 3f); assertTrue((centre("First ring of the glass, at ${place(p.a)}") - s.at(p.a)).getDistance() < 3f)
        val (i, j) = p.hall.couples[0]; go("Figure at ${place(p.hall.people[i])}"); go("Figure at ${place(p.hall.people[j])}"); assertEquals(1, p.threads.size); val was = p.a; go("First ring of the glass, at ${place(was)}"); go(if (was.y > 0) "Ring down" else "Ring up"); assertTrue(p.a.near(was + P(0.0, if (was.y > 0) -0.5 else 0.5))); assertTrue(h.answers.isEmpty())
        open(Mode.ASK, problem = HangMirror(P(2, 3), P(-2, 1), true)); val t = seen; val (a, _) = t.more as Pair<*, *>; val base = rule.onNodeWithTag("scene").fetchSemanticsNode().positionInRoot
        assertTrue((centre("First ring, at ${place(a as P)}") - t.at(a) + from - base).getDistance() < 3f) }

    private fun hang(g: Glass) { val p = seen.what as Plan; val to = Hall.hooks(g)!!.toList().let { if ((it[0] far p.a) + (it[1] far p.b) <= (it[1] far p.a) + (it[0] far p.b)) it else it.reversed() }; drag(p.a, to[0]); drag(p.b, to[1]) }
    private fun hall(right: Boolean, clue: Boolean = false) { beat("DARK"); val p = seen.what as Plan; val h = p.hall; pic("dark"); if (clue) { go("A clue", 500); pic("clue"); tick(2600) }; val (i, j) = h.couples.first(); drag(h.people[i], h.people[j]); assertEquals(1, p.threads.size); val (k, l) = h.couples[1]; touch(h.people[k]); touch(h.people[l]); assertEquals(2, p.threads.size); pic("threads")
        if (right) hang(h.glass) else drag(p.b, P(3, 5)); pic("hung"); assertEquals("${p.a} ${p.b} for ${h.glass.name()} by ${Hall.hooks(h.glass)}", right, p.rightGlass)
        for (g in if (right) h.ghosts else setOf(h.couples.first().first)) { touch(h.people[g]); go("This is the ghost") }; if (right && h.ghosts.isEmpty()) go("No ghost here"); pic("marked"); assertEquals(right, p.right) }
    private fun game(h: Heard, wins: List<Boolean>, more: String) { for ((i, w) in wins.withIndex()) { hall(w, clue = i == 1); go(if (i < 2) "Next hall" else "Lights!", 1800) }; assertEquals(wins, h.answers.map { it.correct }); assertEquals(1, h.answers[1].hints)
        for ((i, w) in wins.withIndex()) { beat("LIGHT"); pic("light"); if (!w) { go("Mend it"); beat("LIGHT!"); if (i == 0) { hang((seen.what as Plan).hall.glass); pic("mending"); for (g in (seen.what as Plan).hall.ghosts) { touch((seen.what as Plan).hall.people[g]); go("This is the ghost") } } else go("Show me"); pic("mended") }; go("Next") }
        if (seen.beat == "SIDE") { pic("side"); val real = (seen.what as Plan).hall.real; go(if ((real == 1) == wins[2]) "The gold side" else "The blue side"); pic("sidetold"); go("Next") }; beat("END"); pic("end"); go(more) }
    @Test fun s_game() { film("won") { val h = open(Mode.PLAY, level = 0.5, seed = 3); game(h, listOf(true, true, true), "Another night"); beat("DARK"); assertFalse(h.done); pic("again") }
        film("lost") { val h = open(Mode.PLAY, level = 0.1, seed = 2); game(h, listOf(false, true, false), "Stop here"); assertTrue(h.done); assertNotNull(h.keep) }
        film("hard") { val h = open(Mode.PLAY, level = 1.0, seed = 5); game(h, listOf(true, false, true), "Set a hall for Ella"); ella(h) }
        for (l in 0..6) { val h = open(Mode.PLAY, level = l / 6.0, seed = 20 + l, still = l % 2 == 0); game(h, listOf(true, true, true), "Stop here"); assertTrue(h.done) } }
    private fun ella(h: Heard) { beat("ELLA"); pic("ella"); assertFalse(offers("Let Ella look")); val g = seen.what as Glass; for (x in -4..4) for (y in listOf(-3, 0, 2, 4)) if ((seen.more as List<*>).size < 4 && g.off(P(x, y)) > 1) touch(P(x, y)); assertTrue("${seen.more}", (seen.more as List<*>).size >= 3); pic("ellaset"); go("Let Ella look"); pic("ellalooks"); go("Done"); assertTrue(h.done) }

    /** Plays the new tasks through, all right or all wrong. */
    private fun prove(h: Heard, right: Boolean): Set<String> { val met = HashSet<String>(); var k = 0; while (!h.done) { assertTrue(onScreen(), k++ < 20); val b = seen; met += b.beat.take(5); pic(b.beat); when (b.beat) {
        "CORNER" -> { val n = b.what as Nook; assertFalse(offers("Switch on")); val p = b.more as P; drag(P(0.0, p.y), if (right) n.first else P(0.0, n.first.y + 1.5)); drag(P(p.x, 0.0), n.then); pic("marks"); go("Switch on", 700); pic("fly"); tick(1800); beat("TOLD"); pic("told"); assertNotNull(h.answers.last().look); go("Next") }
        "CLOCK0" -> { val real = b.what as Int; assertFalse(offers("That is it")); set(if (right) real else clockTwin(real)); pic("set"); go("That is it"); beat("CLOCK1"); pic("told"); go("Next") }
        "CLOCK2" -> { if (right) set(0) else go("One hour on"); go("That is it"); beat("CLOCK3"); pic("told"); go("Next") }
        "WORDS0" -> { type(if (right) b.what as String else if (b.what == "7") "8" else "7"); go("That is it"); beat("ABOVE"); pic("told"); go("Next") }
        "WORDS2" -> { go(if (right) b.what as String else if (b.what == "Yes") "No" else "Yes"); beat("PLACE"); pic("told"); go("Next") }
        else -> error(b.beat) } }
        assertTrue(h.answers.toString(), h.answers.size >= 3 && h.answers.all { it.correct == right }); assertNotNull(h.keep); return met }
    private fun set(to: Int) { val by = (to - seen.more as Int).mod(720); repeat(by / 60) { tapOn("One hour on", ms = 30) }; repeat(by % 60 / 5) { tapOn("Five minutes on", ms = 30) }; assertEquals(to, seen.more) }
    @Test fun t_prove() { val met = HashSet<String>(); film("prove") { for (seed in 1..6) { pics = "prove$seed"; n = 0; met += prove(open(Mode.PROVE, seed = seed, still = seed == 5), seed % 2 == 1) } }; assertEquals(setOf("CORNE", "CLOCK", "WORDS"), met) }

    // ---------------------------------------------------------------- small phones and big letters
    private fun everything(name: String) { tight = true; for (a in G15.info.approaches) film("$name-${a.id}") { val h = open(Mode.TEACH, a.id, depth = a.depth.last, seed = 2); walks.getValue(a.id)(h) }
        for (b in Bug.ALL) film("$name-$b") { repair(b, 3, 2, true) }
        for ((i, q) in questions(Random(5)).withIndex()) film("$name-ask$i") { ask(q.first, q.second, i, 3) }
        film("$name-play") { game(open(Mode.PLAY, level = 0.6, seed = 6), listOf(true, false, false), "Set a hall for Ella") }; for (seed in 1..3) film("$name-prove$seed") { prove(open(Mode.PROVE, seed = seed), seed == 2) } }
    @Config(qualifiers = SHORT) @Test fun u_smallPhone() = everything("small")
    @Test fun v_bigLetters() { font = 1.3f; everything("large") }
}
