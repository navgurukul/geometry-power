package org.navgurukul.geometry.g17

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasTestTag
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.bench.Heard
import org.navgurukul.geometry.bench.TopicBench
import org.navgurukul.geometry.bench.dragOn
import org.navgurukul.geometry.bench.letGo
import org.navgurukul.geometry.bench.offers
import org.navgurukul.geometry.bench.sees
import org.navgurukul.geometry.bench.tapOn
import org.navgurukul.geometry.bench.type
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Mode
import org.navgurukul.geometry.kit.geo.Tilt
import kotlin.random.Random

class G17Test : TopicBench(G17) {
    private fun seen(): Seen = rule.onAllNodes(SemanticsMatcher("shows") { it.config.getOrNull(Shown) != null }).fetchSemanticsNodes().let { assertTrue("no scene on screen: ${words()}", it.isNotEmpty()); it.first().config[Shown] as Seen }
    private fun scene() = rule.onAllNodes(SemanticsMatcher("shows") { it.config.getOrNull(Shown) != null }).fetchSemanticsNodes().isNotEmpty()
    private val tall = ArrayList<String>()
    /** A picture, and a check that there are at most two sentences in a place that stays put. */
    private fun look(name: String?) { if (name == null) return; shoot(name); val n = rule.onAllNodes(hasTestTag("words")).fetchSemanticsNodes().firstOrNull() ?: return; val high = n.size.height / 2
        val text = n.children.joinToString(" / ") { c -> c.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text } ?: c.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString() ?: "" }; if (high > 102) tall += "$name: $high dp for '$text'"; val count = Regex("[.?!](?=\\s|$)").findAll(text).count(); if (count > 2) tall += "$name: $count sentences in '$text'" }
    @After fun wordsKeepTheirPlace() { assertTrue(tall.joinToString("\n"), tall.isEmpty()) }
    private fun drag(from: Offset, to: Offset, steps: Int = 14, hold: Boolean = false) = dragOn("scene", steps, hold) { from to to }
    private fun drag(from: P, to: P, hold: Boolean = false) = seen().let { s -> drag(s.at(from), s.at(to), hold = hold) }

    // ------------------------------------------------------------------------------------------------ play-throughs
    private var shot = 0
    private fun step(name: String?) { if (name != null) look("$name-${"%02d".format(++shot)}") }
    private fun rig() = seen().what as Rig
    private fun clamps(s: Set<Part>) { val r = rig(); for (p in Part.entries) if ((p in r.tight) != (p in s)) tapOn(if (p in s) "Tighten ${r.name(p)}" else "Loosen ${r.name(p)}, ${r.t.show(p)}", ms = 200) }
    /** Pulls the corner that gives most, and lets go. */
    private fun pull(name: String? = null, v: Int = Frame.loosest(rig().tight)) { val r = rig(); val m = r.home.middle; val from = r.ps[v]; drag(from, from + (from - m).unit * 1.4 + (from - m).left.unit * 1.3, hold = true); if (name != null) shoot("$name-${"%02d".format(++shot)}"); letGo(); tick(200) }
    private val sss = setOf(Part.AB, Part.BC, Part.CA); private val sas = setOf(Part.AB, Part.CA, Part.A); private val ssa = setOf(Part.AB, Part.BC, Part.A); private val aaa = setOf(Part.A, Part.B, Part.C)

    private fun bus(h: Heard, n: String? = null, wrongFirst: Boolean = false) { var turns = 0; var missed = !wrongFirst
        while (!h.done) { assertTrue("stuck at ${seen().beat}: ${onScreen()}", turns++ < 90); val b = seen().beat; step(n)
            when { b == "PULL" -> pull(n, 2); b == "BET" -> tapOn("4"); b == "GONE" -> tick(2300)
                b == "CALL" -> { val r = seen().what as? Rig ?: seen().more as Rig; if (sees("It will fit")) tapOn("It will fit") else tapOn(builds(r.t, r.tight).say); tick(900) }
                b == "BACK" -> { if (sees("Lay it on the cloth") && turns % 2 == 0) { val ps = @Suppress("UNCHECKED_CAST") (seen().what as List<P>); val r = seen().more as Rig; drag(ps.middle, r.home.middle + P(0.4, 0.3)) } else tapOn("Lay it on the cloth"); tick(1100) }
                b == "LAID" -> { step(n); tapOn(listOf("Keep this", "Try with fewer", "Can another three do it?", "Change the clamps", "How can that be?", "Next hunt", "Name them", "Hunt on", "Next").first { offers(it) }) }
                b == "SWING" -> { val w = seen().what as Swing; if (seen().beat == "SWING" && !sees("Find another three")) { val s = seen(); val a = w.meets[0]; val c = w.meets[1]; val out = (a - w.pivot).dir; val end = (c - w.pivot).dir; var gap = end - out; while (gap > 180) gap -= 360; while (gap < -180) gap += 360; for (k in 0..6) { val d1 = out + gap * (k - 1) / 5; val d2 = out + gap * k / 5; drag(s.at(w.pivot + P.polar(w.r, d1)), s.at(w.pivot + P.polar(w.r, d2)), 10) }; step(n) }; tapOn("Find another three") }
                b.startsWith("NAME") -> { tapOn(nameOf(rig().tight)); step(n); tapOn(if (offers("Keep this")) "Keep this" else "Next") }
                b.startsWith("SET") -> { val r = rig(); val deep = h.depthOf; val want = when (b) { "SET0" -> if (deep == 3) ssa else if (deep == 1 && !missed) setOf(Part.AB, Part.A).also { missed = true } else sss; "SET1" -> if (deep == 3) aaa else if (deep == 2) ssa else sas; else -> sas }
                    if (r.tight != want && b != "SET1" || r.tight != want && deep != 2) { clamps(want.take(2).toSet()); pull(n); step(n); clamps(want) } ; if (turns % 3 == 0) { tapOn("Shake it", ms = 1700) } else pull(n); step(n); tapOn("Send it") } } } }
    private val Heard.depthOf get() = depths[this] ?: 2
    private val depths = HashMap<Heard, Int>()
    private fun play(way: String, depth: Int, still: Boolean, seed: Int, n: String? = null, go: (Heard) -> Unit): Heard { shot = 0; val h = open(Mode.TEACH, way, seed = seed, still = still, depth = depth); depths[h] = depth; go(h); assertTrue(h.done); assertTrue("$way $depth", h.keep != null); return h }

    @Test fun n_byBusStory() { for (d in 1..3) { val h = play("by-bus", d, false, 20 + d) { bus(it, "bus$d", wrongFirst = true) }; assertTrue("depth $d: ${h.answers.size}", h.answers.isNotEmpty()); assertTrue(h.answers.all { it.correct && it.look != null }) } }

    /** Three clamps that were sent once are not sent again, and the screen says so. */
    @Test fun t_sentAlready() { open(Mode.TEACH, "by-bus", seed = 23, depth = 3); clamps(ssa); pull(); tapOn("Send it"); tapOn("endless"); tick(4000); tapOn("Lay it on the cloth"); tick(900); assertTrue(words(), sees("You said endless, but two frames")); look("bus-sent-1"); tapOn("Next hunt"); clamps(ssa); assertTrue(words(), sees("You sent these three already")); assertFalse(offers("Send it")); look("bus-sent-2"); clamps(aaa); assertTrue(offers("Send it"))
        open(Mode.TEACH, "by-bus", seed = 21, depth = 1); pull(null, 2); tapOn("4"); clamps(setOf(Part.AB)); tapOn("Send it"); tick(4000); tapOn("Lay it on the cloth"); tick(900); tapOn("Change the clamps"); assertTrue(words(), sees("Another frame came back with these")); assertFalse(offers("Send it")); clamps(sss + Part.A); assertTrue(offers("Send it")); tapOn("Send it"); tick(4000); tapOn("Lay it on the cloth"); tick(900); tapOn("Try with fewer"); assertTrue(words(), sees("Loosen one clamp")) }

    // ---- the swinging pole
    private fun clicks(h: Heard, n: String? = null, tapOnly: Boolean = false) { var turns = 0
        while (!h.done) { assertTrue("stuck at ${seen().beat}: ${onScreen()}", turns++ < 60); val b = seen().beat; val rail = seen().what as Rail; val p = seen().more as Double; step(n)
            when { b.startsWith("BET") -> tapOn(listOf("Never", "Once", "Twice")[rail.meets(p).size]); b == "SQBET" -> tapOn("Yes, some pole will")
                b.startsWith("SWING") -> { sweep(rail, p, tapOnly); step(n); tapOn(listOf("Another pole", "Choose my own pole", "Make corner A square").first { offers(it) }) }
                else -> { val plan = if (b == "FREE") listOf(12.0, 13.0, 11.0) else listOf(13.0, 14.0, 15.0); for (x in plan) { repeat(12) { val now = seen().more as Double; if (now < x - 0.01) tapOn("Longer", ms = 60) else if (now > x + 0.01) tapOn("Shorter", ms = 60) }; assertEquals(x, seen().more as Double, 1e-9); sweep(rail, x, tapOnly); tick(300) }; step(n); tapOn(if (offers("Keep this")) "Keep this" else "Guess for a new frame") } } } }
    /** From one side to the other, through every place where the tip can meet the rail. */
    private fun sweep(rail: Rail, p: Double, tapOnly: Boolean) { if (tapOnly) { tapOn("Let the pole swing", ms = 2500); for (i in rail.meets(p).indices) tapOn("Swing the pole to click ${i + 1}"); return }; val s = seen(); var d = -68.0; var last = s.at(rail.tip(p * 0.8, d)); dragOn("scene", 40) { last to last + Offset(1f, 1f) }
        for (k in 1..12) { d = -68 + k * 11.5; val to = s.at(rail.tip(p * 0.8, d)); val from = last; dragOn("scene", 6, hold = true) { from to to }; if (k == 5 || k == 12) letGo() else { letGo() }; last = to } }
    @Test fun n_clicksStory() { for (d in 2..3) { val h = play("two-clicks", d, false, 30 + d, "clicks$d") { clicks(it, "clicks$d") }; assertTrue(h.answers.size >= 2 && h.answers.all { it.correct }) } }
    /** A guess is answered: the learner hears what was said and what happened. A scene at rest wakes when the phone is turned. */
    @Test fun t_clicksAnswerTheGuess() { val held = mutableStateOf<Tilt?>(Tilt(0.0, 85.0, 0.0)); open(Mode.TEACH, "two-clicks", seed = 3, tilting = held); val rail = seen().what as Rail; assertEquals(2, rail.meets(seen().more as Double).size); tapOn("Once"); assertTrue(words(), sees("turn the phone")); tick(16000); assertFalse(words(), sees("Click")); for (d in listOf(75.0, -75.0, 75.0)) { held.value = Tilt(0.0, 85.0, d); tick(2500) }; assertTrue(words(), sees("You said once, but it clicked at"))
        open(Mode.TEACH, "two-clicks", seed = 3); tapOn("Twice"); assertFalse("no sensor, no talk of turning", sees("turn the phone")); sweep(rail, seen().more as Double, true); assertTrue(words(), sees("Twice, as you said")) }

    // ---- the landing pad
    private fun land(h: Heard, n: String? = null, slip: Boolean = false) { var turns = 0; var slips = if (slip) 1 else 0
        while (!h.done) { assertTrue("stuck: ${onScreen()}", turns++ < 60); if (!scene()) { step(n); val said = words(); val ask = NAMED.find(said) ?: error(said); val part = ask.groupValues[1]; val l = letters(); val w = part.filter { it.isLetter() }.map { l.second[l.first.indexOf(it)] }; for (c in w) tapOn("Letter $c"); step(n); tapOn(if (offers("Keep this")) "Keep this" else "One more"); continue }
            val b = seen().beat; val l = seen().what as Landing; step(n)
            when { b.startsWith("WATCH") -> { repeat(3) { i -> val go = listOf("Fly ${l.twin[0]} to ${l.letters[0]}", "Turn ${l.twin[1]} to ${l.letters[1]}", "Press it down")[i]; tapOn(go, ms = 900); step(n) }; tapOn("Now I fly one") }
                b.startsWith("SIDE") -> { val a = PICK.find(words())!!.groupValues[1]; val p = Part.entries.first { it.pole && it.say(l.twin) == a }; tapOn("Side ${p.say(l.letters)}, ${l.tw.t.show(p)}", ms = 500); step(n); tick(1500); step(n); tapOn("Next") }
                else -> { val first = if (b.startsWith("FILL")) 1 else 0; if (slips > 0) { slips--; tapOn("Corner ${l.twin[2]} of the plate", ms = 800); if (first == 0) tapOn("Corner ${l.twin[0]} of the plate", ms = 800); tapOn("Corner ${l.twin[1]} of the plate", ms = 900); step(n); tapOn("Lift it off") }; for (i in first..2) { tapOn("Corner ${l.twin[i]} of the plate", ms = 800); if (i == 1) step(n) }; step(n); tapOn(if (offers("Next")) "Next" else "Do a whole one") } } } }
    /** The two names on the tiles, top and bottom. */
    private fun letters(): Pair<String, String> { val t = words().split(" | ").filter { it.length == 1 && it[0] in 'A'..'Z' }; return t.take(3).joinToString("") to t.drop(3).take(3).joinToString("") }
    @Test fun n_landStory() { for (d in 2..3) { val h = play("land-it", d, false, 40 + d, "land$d") { land(it, "land$d", slip = true) }; assertTrue("${h.answers.size}", h.answers.size >= 2); assertTrue(h.answers.map { it.given to it.rightAnswer }.toString(), h.answers.all { it.correct }) } }

    // ---- the cap
    private fun brim(h: Heard, n: String? = null, tapOnly: Boolean = false) { var turns = 0
        while (!h.done) { assertTrue("stuck: ${onScreen()}", turns++ < 40); val s = seen(); val w = s.what as Double; val e = s.more as Double; step(n)
            when (s.beat) { "AIM" -> { assertFalse(offers("Turn round")); if (tapOnly) tapOn("Point the cap at the far side of the paint") else { drag(s.at(P(0.5, 0.4)), s.at(P(w * 0.42, e * 0.4))); step(n); drag(s.at(P(w * 0.42, e * 0.4)), s.at(P(w, 0.0))) }; step(n); tapOn("Turn round", ms = 1000) }
                "GUESS" -> { if (tapOnly) tapOn("Put the flag on the dry floor") else { drag(s.at(P(-1.0, 0.0)), s.at(P(-w + 0.1, 0.0))) }; step(n); tapOn("Look down again", ms = 1100) }
                "BENT" -> tapOn("Put it right")
                "FIX" -> { assertFalse(offers("Measure the dry floor")); if (tapOnly) tapOn("Stand as tall as before") else drag(s.at(P(0.0, e * 0.75)), s.at(P(0.05, e))); step(n); if (!offers("Measure the dry floor")) { if (tapOnly) tapOn("Tilt the cap as before") else drag(s.at(P(-w * 0.5, 0.0)), s.at(P(-w, 0.0))); step(n) }; tapOn("Measure the dry floor") }
                "SEEN" -> tapOn(if (offers("Keep this")) "Keep this" else "Why is that?")
                "WHY" -> { tapOn("Distance on the floor"); step(n); tapOn("Height of the eye"); tapOn("Corner at the feet"); step(n); assertFalse(offers("Keep this")); tapOn("Tilt of the cap"); step(n); tapOn("Keep this") }
                else -> error(s.beat) } } }
    @Test fun n_brimStory() { for (d in 1..3) play("brim", d, false, 50 + d, "brim$d") { brim(it, "brim$d"); assertEquals("depth $d", if (d == 2) 0 else 1, it.estimates.size); if (d == 3) assertEquals("the lower eye sees three quarters as far", 0.75, it.estimates[0].third / (it.keep!!.example.let { l -> Regex("[0-9.]+(?= m)").find(l)!!.value.toDouble() }), 1e-9) } }
    /** Pointing just as far from a lower eye is not the same triangle, and is not let through. */
    @Test fun t_brimJustAsFarIsNotEnough() { open(Mode.TEACH, "brim", seed = 4, depth = 2); val s = seen(); val w = s.what as Double; val e = s.more as Double; drag(s.at(P(-w * 0.45, 0.0)), s.at(P(-w, 0.0))); assertTrue(words(), sees("two different triangles")); assertFalse(offers("Measure the dry floor")); look("brim-just-as-far"); drag(s.at(P(0.0, e * 0.75)), s.at(P(0.0, e))); assertTrue(words(), sees("the tilt is not")); assertFalse(offers("Measure the dry floor")); drag(s.at(P(-w / 0.75 + 0.05, 0.0)), s.at(P(-w, 0.0))); assertTrue(words(), sees("all match")); assertTrue(offers("Measure the dry floor")) }

    // ---- two steel plates
    private fun five(h: Heard, n: String? = null, tapOnly: Boolean = false) { var turns = 0
        while (!h.done) { assertTrue("stuck: ${onScreen()}", turns++ < 40); val s = seen(); step(n)
            when (s.beat) { "COUNT" -> tapOn("4"); "HUNT" -> { val f = s.what as Five; fun name(plate: Int, p: Part) = (if (plate == 0) "Small plate: " else "Big plate: ") + (if (p.pole) "side " else "corner ") + (if (plate == 0) f.one else f.two).show(p)
                tapOn(name(0, Part.BC)); tapOn(name(1, Part.AB)); step(n); for ((a, b) in f.pairs) { tapOn(name(0, a)); if (a == Part.CA) step(n); tapOn(name(1, b)) }; step(n); assertEquals(5, f.pairs.size); if (h.depth == 3) assertTrue(words(), sees("You said four, but five parts")); tapOn("So are they the same?") }
                "BET" -> tapOn("No, they differ")
                "COVER" -> { val f = s.what as Five; if (tapOnly) tapOn("Lay it on") else drag(s.at(f.a.middle), s.at(f.laid.middle + P(4, 3))); tick(900); step(n); assertTrue(words(), sees("They differ, as you said")); tapOn(if (offers("How can that be?")) "How can that be?" else "Make my own pair") }
                "FACE" -> { val f = s.what as Five; tapOn("Small plate: corner ${f.one.show(Part.C)}"); step(n); tapOn("Small plate: corner ${f.one.show(f.inOne)}"); tapOn("Big plate: corner ${f.two.show(f.inTwo)}"); step(n); tapOn(if (offers("Keep this")) "Keep this" else "Make my own pair") }
                "MAKE" -> { if (tapOnly) repeat(6) { tapOn("More", ms = 60) } else dragOn("knob", 10) { Offset(width * 0.1f, height / 2f) to Offset(width * 0.55f, height / 2f) }; step(n); tapOn(if (offers("Keep this")) "Keep this" else "This is my pair") }
                else -> { if (tapOnly) repeat(12) { if (offers("More")) tapOn("More", ms = 60) } else dragOn("knob", 10) { Offset(width * 0.5f, height / 2f) to Offset(width * 0.95f, height / 2f) }; step(n); tapOn("Back to my pair") } } } }
    @Test fun n_fiveStory() { for (d in 2..4) { val h = play("five-same", d, false, 60 + d, "five$d") { five(it, "five$d") }; assertEquals(1, h.answers.size); assertTrue(h.answers[0].correct); assertEquals("depth $d", d > 2, "My own pair" in h.keep!!.example) } }
    /** Stretched too far there are no plates, so nothing is claimed about them and nothing is kept. Someone who cannot find the pairs is shown one. */
    @Test fun t_fiveTooFar() { open(Mode.TEACH, "five-same", seed = 5, depth = 4); tapOn("Yes, they match"); tapOn("Lay it on", ms = 1000); assertTrue(words(), sees("You said they match")); tapOn("Make my own pair"); assertFalse(offers("This is my pair")); repeat(8) { tapOn("More", ms = 60) }; assertTrue(words(), sees("Yours share five parts")); assertTrue(offers("This is my pair")); repeat(6) { tapOn("More", ms = 60) }; look("five-too-far"); assertTrue(words(), sees("no such plate")); assertFalse(words(), sees("share five")); assertFalse(offers("This is my pair"))
        open(Mode.TEACH, "five-same", seed = 5); val f = seen().what as Five; repeat(3) { tapOn("Small plate: side ${f.one.show(Part.BC)}", ms = 100); tapOn("Big plate: side ${f.two.show(Part.AB)}", ms = 100) }; assertTrue(words(), sees("Five more pairs to find")); tapOn("Show me a pair"); assertTrue(words(), sees("Both plates have")) }

    // ---- laying one triangle on another
    private fun why(h: Heard, n: String? = null) { var turns = 0
        while (!h.done) { assertTrue("stuck: ${onScreen()}", turns++ < 60); step(n); if (sees("With which three")) { tapOn("AB, BC and ∠A"); step(n) }; if (h.depth == 4 && seen().beat == "RUN1 STEP0") assertTrue(words(), sees("Now your three")); val s = seen().more as Step?
            if (s == null || offers("Other tight parts") || offers("Keep this")) tapOn(if (offers("Keep this")) "Keep this" else "Other tight parts") else if (offers("Next step")) tapOn("Next step") else if (s.does != null) tapOn(s.does!!, ms = 900) else { if (s.stage == "C" && s.because == null && h.answers.isEmpty()) { tapOn("Because BC is tight"); step(n) }; if (s.because != null) tapOn("Because ${s.because!!.say()} is tight") else tapOn("Nothing does") } } }
    @Test fun n_whyStory() { for (d in 3..4) { val h = play("why-lands", d, false, 70 + d, "why$d") { why(it, "why$d") }; assertEquals(1, h.answers.size); assertEquals("one", h.answers[0].given); assertFalse(h.answers[0].correct) } }

    // ------------------------------------------------------------------------------------------------ questions
    /** Answers the question on screen with [say], the answer in the form the problem has. */
    private fun answer(q: Q, say: String) { when (q) { is HowMany -> tapOn(say); is ThirdPart -> if (say == "none") tapOn("None of these would") else { for (p in say.split(' ').filter { it != "none" }) tapOn("Choose ${Part.valueOf(p).say(q.names)}", ms = 200); tapOn("That is all of them") }
            is WhatMatches -> if (q.words) for (c in say) tapOn("Letter $c") else { val p = Part.entries.first { it.pole == q.ask.pole && q.tw.t.show(it) == say }; tapOn(if (p.pole) "Side ${p.say(q.names)}, $say" else "Corner ${q.names[p.i]}, $say") }
            is SameOrNot -> tapOn(if (say == "same") "It would cover" else "They differ"); is OtherOne -> if (say == "none") tapOn("No other one") else { type(say); tapOn("Check") }
            is Fewest -> if (say == "0") tapOn("None are needed") else { repeat(say.toInt()) { tapOn("Take one", ms = 60) }; tapOn(if (say == "1") "This one" else "These $say") }
            is WhatFinishes -> { for (n in say.split(' ')) tapOn(q.plan.offers[n.toInt() - 1].say(q.plan), ms = 200); tapOn("Check these") }; else -> error("not a question for Ask") } }
    /** A wrong answer that some wrong idea gives, or any other where no idea is wrong. */
    private fun slip(q: Q): String? = q.bugAnswers.values.firstOrNull { it != q.answer } ?: when { q is SameOrNot -> if (q.answer == "same") "different" else "same"; q is WhatMatches && q.words -> Part.entries.filter { it.pole == q.ask.pole }.map { it.say(q.twin).filter { c -> c.isLetter() }.toList().sorted().joinToString("") }.first { it != q.answer }; else -> null }
    @Test fun t_asksRightAndWrong() { val r = Random(5); val kinds = listOf<Triple<String, Double, (Q) -> Boolean>>(Triple("many", 0.3) { it is HowMany && !it.words }, Triple("manywords", 0.6) { it is HowMany && it.words }, Triple("third", 0.6) { it is ThirdPart && !it.words }, Triple("thirdwords", 0.7) { it is ThirdPart && it.words }, Triple("match", 0.3) { it is WhatMatches && !it.words && !it.crowded }, Triple("matchall", 0.5) { it is WhatMatches && it.crowded }, Triple("matchwords", 0.4) { it is WhatMatches && it.words },
            Triple("turned", 0.3) { it is SameOrNot && it.how == SameOrNot.How.TURNED }, Triple("flipped", 0.4) { it is SameOrNot && it.how == SameOrNot.How.FLIPPED }, Triple("fivesame", 0.6) { it is SameOrNot && it.how == SameOrNot.How.FIVE }, Triple("twoway", 0.6) { it is SameOrNot && it.how == SameOrNot.How.TWOWAY }, Triple("other", 0.7) { it is OtherOne && !it.words }, Triple("otherwords", 0.8) { it is OtherOne && it.words },
            Triple("roof", 0.5) { it is Fewest && it.strip != null }, Triple("ring", 0.5) { it is Fewest && it.loop != null }) + Plan.How.entries.map { h -> Triple("finish$h", 0.8) { q: Q -> q is WhatFinishes && q.plan.how == h } }
        for ((name, level, fits) in kinds) for (right in listOf(true, false)) { val q = generateSequence { Make.near(r, (level + r.nextDouble(-0.2, 0.2)).coerceIn(0.0, 1.0), World(mapOf(org.navgurukul.geometry.core.learn.Life.entries.random(r) to 9.0))) as Q }.take(9000).firstOrNull { fits(it) && (right || slip(it) != null) } ?: error("no $name, $right")
            val h = open(Mode.ASK, problem = q, seed = r.nextInt(1000)); if (right) look("ask-$name-1"); val given = if (right) q.answer else slip(q)!!; answer(q, given); tick(1900); look("ask-$name-${if (right) 2 else 3}"); assertEquals("$name: ${words()}", listOf(given), h.answers.map { it.given }); assertEquals(right, h.answers[0].correct); tapOn("Done"); assertTrue(h.done) } }

    /** Plates and bare frames stand every way round, and what is reported is what was drawn. */
    @Test fun t_figuresTurn() { val same = Make.sameOrNot(Random(4), SameOrNot.How.TURNED); val ring = generateSequence(1) { it + 1 }.map { Make.near(Random(it), 0.5, World()) as Q }.first { it is Fewest && it.loop != null }
        for (q in listOf<Q>(same, ring)) { val looks = listOf(Look(), Look(tilt = 0.9, noBase = 1.0), Look(upsideDown = 1.0, noBase = 1.0)).map { l -> val h = open(Mode.ASK, problem = q, seed = 2, look = l); answer(q, q.answer); tick(1500); h.answers.single().look!! }; assertEquals("${q.family}: $looks", 3, looks.toSet().size); assertTrue("${q.family}: $looks", looks[1].tilt > looks[0].tilt + 0.3) } }

    // ------------------------------------------------------------------------------------------------ repairs
    private fun lastQuestion(h: Heard, bug: String) { look("fix-$bug-q1"); val s = seen(); val w = words(); assertTrue(w, h.answers.isEmpty())
        when { offers("endless") -> tapOn(builds(s.what as Tri, rightOf(s)).say); offers("None of these would") -> { val t = s.what as Tri; val tight = rightOf(s); val names = Regex("Triangle ([A-Z]{3})").find(onScreen())!!.groupValues[1]; for (p in Part.entries) if (p !in tight && builds(t, tight + p) == Count.ONE) tapOn("Choose ${p.say(names)}", ms = 200); tapOn("That is all of them") }
            offers("It would cover") -> tapOn((s.what as SameOrNot).answer.let { if (it == "same") "It would cover" else "They differ" }); offers("Take one") -> answer(s.what as Q, (s.what as Fewest).answer)
            else -> { val l = s.what as Landing; val twin = ASKED.find(w)!!.groupValues[1]; val p = Part.entries.first { it.pole && it.say(l.twin) == twin }; tapOn("Side ${p.say(l.letters)}, ${l.tw.t.show(p)}") } }
        tick(1900); look("fix-$bug-q2"); assertEquals(1, h.answers.size); assertTrue("${h.answers[0]}", h.answers[0].correct); assertTrue("the idea would have been right too: ${h.answers[0]}", h.answers[0].bugAnswers[bug].let { it != null && it != h.answers[0].rightAnswer }); tapOn("Done"); assertTrue(h.done && h.keep != null) }
    /** The tight parts, as the scene tells them to someone who cannot see it. */
    private fun rightOf(s: Seen): Set<Part> { val t = s.what as Tri; val said = rule.onAllNodes(hasTestTag("scene")).fetchSemanticsNodes().first().config[SemanticsProperties.ContentDescription].joinToString().substringAfter("Tight: ").substringBefore("."); val names = Regex("Triangle ([A-Z]{3})").find(onScreen())!!.groupValues[1]; return Part.entries.filter { "${it.say(names)} ${t.show(it)}" in said }.toSet() }
    private fun fix(bug: String, still: Boolean, go: (Heard, String?) -> Unit) { shot = 0; val h = open(Mode.REPAIR, bug, seed = 8, suspect = bug, still = still); val n = if (still) null else "fix-$bug"; go(h, n); step(n); tapOn("One question", ms = 1000); lastQuestion(h, bug) }
    @Test fun t_repairAnyThree() = both { still -> fix(Bug.ANY, still) { _, n -> step(n); if (still) tapOn("Shake it", ms = 1700) else pull(n, 1); step(n); tapOn("Hold its size"); step(n); tapOn("Tighten AB", ms = 300); pull(null, 1); step(n) } }
    @Test fun t_repairThreeAngles() = both { still -> fix(Bug.CORNERS, still) { _, n -> step(n); for (i in 0..2) { val s = seen(); @Suppress("UNCHECKED_CAST") val big = s.what as List<P>; @Suppress("UNCHECKED_CAST") val small = s.more as List<P>; if (still) tapOn("Corner ${"ABC"[i]} of the big one") else { val c = small.middle; drag(s.at(c), s.at(c + big[i] - small[i] + P(0.6, 0.5))) }; tick(700); step(n) } } }
    @Test fun t_repairLooseAngle() = both { still -> fix(Bug.LOOSE, still) { _, n -> step(n); if (still) tapOn("Swing it for me") else { val w = seen().what as Swing; swing(w); step(n) } } }
    private fun swing(w: Swing) { val s = seen(); val a = (w.meets[0] - w.pivot).dir; var gap = (w.meets[1] - w.pivot).dir - a; while (gap > 180) gap -= 360; while (gap < -180) gap += 360; for (k in 0..6) drag(s.at(w.pivot + P.polar(w.r, a + gap * (k - 1) / 5)), s.at(w.pivot + P.polar(w.r, a + gap * k / 5)), 10) }
    @Test fun t_repairAllSix() = both { still -> fix(Bug.SIX, still) { _, n -> step(n); val r = rig(); fun loosen(p: Part) { tapOn("Loosen ${r.name(p)}, ${r.t.show(p)}", ms = 1700); step(n) }
            for (p in listOf(Part.AB, Part.BC, Part.CA)) loosen(p); assertTrue(words(), sees("Put that clamp back")); assertFalse(offers("One question")); tapOn("Tighten AC", ms = 1700); loosen(Part.C) } }
    @Test fun t_repairSamePlace() = both { still -> fix(Bug.PLACE, still) { _, n -> step(n); val l = seen().what as Landing; for (i in listOf(1, 0, 2)) tapOn("Corner ${l.twin[i]} of the plate", ms = 800); tick(300); step(n); tapOn("Lift it off"); for (i in 0..2) { tapOn("Corner ${l.twin[i]} of the plate", ms = 800); step(n) } } }
    @Test fun t_repairCountMatches() = both { still -> fix(Bug.COUNT, still) { _, n -> step(n); val f = seen().what as Five; tapOn("Pole ${num(f.one.a)} of the first frame"); step(n); for ((a, b) in listOf(f.one.c to f.two.c, f.one.b to f.two.b, f.one.a to f.two.a)) { tapOn("Pole ${num(a)} of the first frame"); tapOn("Pole ${num(b)} of the second frame", ms = 900); step(n) } } }
    @Test fun t_repairMirror() = both { still -> fix(Bug.MIRROR, still) { _, n -> step(n); if (still) tapOn("Turn it over") else { @Suppress("UNCHECKED_CAST") val c = seen().at((seen().more as List<P>).middle); dragOn("scene", 8, hold = true) { c to c + Offset(-130f, 0f) }; step(n); letGo(); tick(300); dragOn("scene", 14) { c to c + Offset(-330f, 0f) } }; tick(900); step(n); tapOn("Lay it on", ms = 1000) } }
    @Test fun t_repairFourSides() = both { still -> fix(Bug.FOUR, still) { _, n -> bare(n, if (still) "Pole AC" else "Clamp corner A") } }
    private fun bare(n: String?, with: String) { step(n); assertEquals("PUSH", seen().beat); @Suppress("UNCHECKED_CAST") val ps = seen().what as List<P>; if (n == null) tapOn("Push it") else drag(ps[2], ps[2] + P(2.0, -0.4)); if (seen().beat == "PUSH") drag(ps[2], ps[2] + P(-2.2, -0.4)); step(n); assertEquals("ADD", seen().beat); tapOn(with); step(n); tapOn("Push it", ms = 700) }
    private fun both(run: (Boolean) -> Unit) { run(false); run(true) }

    // ------------------------------------------------------------------------------------------------ the game
    private fun clampBit(b: Board, bit: Bit, touch: Boolean) { val s = b.strip; val name = s.names(bit.tri); if (offers("Triangle $name")) tapOn("Triangle $name", ms = 200); val p = s.say(bit); val chip = "Clamp $p, ${s.shape[bit.tri].show(bit.part)}"; assertTrue("$chip in ${onScreen()}", offers(chip))
        if (touch) { val v = s.tris[bit.tri].map { s.pts[it] }; val at = seen().at(if (bit.part.pole) (v[(bit.part.i + 1) % 3] + v[(bit.part.i + 2) % 3]) / 2.0 else v[bit.part.i]); dragOn("scene", 1) { at to at + Offset(1f, 0f) } } else tapOn(chip, ms = 200)
        assertTrue("$chip did not take", offers("Take the clamp off $p, ${s.shape[bit.tri].show(bit.part)}")) }
    private fun choose(b: Board, home: Boolean): List<Bit>? { val open = b.strip.bits.filter { it !in b.tight }; val r = Random(3); repeat(4000) { val pick = open.shuffled(r).take(b.spare); if (Roof.judge(b.strip, b.tight + pick, r).home == home) return pick }; return null }
    private fun roofs(name: String?, still: Boolean, level: Double, seed: Int, loseFirst: Boolean): Heard { shot = 0; val h = open(Mode.PLAY, level = level, seed = seed, still = still); var turns = 0; var lose = loseFirst
        while (!h.done) { assertTrue("stuck: ${onScreen()}", turns++ < 20); if (seen().what !is Board) { bare(name, "Pole BD"); step(name); tapOn(if (offers("Keep this")) "Keep this" else "Next roof"); continue }
            val b = seen().what as Board; step(name); if (lose) { choose(b, false)?.let { bad -> bad.forEach { clampBit(b, it, false) }; step(name); tapOn("Send it", ms = 1900); step(name); tick(3000); step(name); assertTrue(words(), sees("Another roof came back")); tapOn("Move a clamp"); step(name); bad.forEach { val s = b.strip; if (offers("Triangle ${s.names(it.tri)}")) tapOn("Triangle ${s.names(it.tri)}", ms = 200); tapOn("Take the clamp off ${s.say(it)}, ${s.shape[it.tri].show(it.part)}", ms = 200) } }; lose = false }
            choose(b, true)!!.forEachIndexed { i, bit -> clampBit(b, bit, i % 2 == 0) }; step(name); tapOn("Send it", ms = 1900); tick(3400); step(name); assertTrue(words(), sees("fits")); tapOn(if (offers("Keep this")) "Keep this" else "Next roof") }
        assertTrue(h.keep != null); return h }
    @Test fun t_gameFromTheStart() { val h = roofs("game1", false, 0.05, 4, true); assertTrue("${h.answers.size}", h.answers.isNotEmpty()); assertTrue(h.answers.any { !it.correct } && h.answers.any { it.correct }) }
    @Test fun t_gameHard() { roofs("game5", false, 0.95, 6, true) }
    @Test fun t_gameStill() { roofs(null, true, 0.5, 9, false) }

    // ------------------------------------------------------------------------------------------------ proof
    private fun proof(name: String, depth: Int, still: Boolean, which: Class<*>, go: (Heard) -> Unit): Heard { shot = 0; val seed = (1..40).first { s -> open(Mode.PROVE, seed = s, depth = depth, still = still, ms = 300); which.isInstance(seen().what) }; val h = open(Mode.PROVE, seed = seed, depth = depth, still = still); go(h); assertTrue(h.done && h.keep != null); assertEquals(name, 1, h.answers.size); val a = h.answers[0]; assertTrue("$name is a proof", a.probe); assertEquals("$name: the learner had to choose", 3, a.stage); assertEquals("$name: ${a.given} against ${a.rightAnswer}", a.given == a.rightAnswer, a.correct); return h }
    private fun glass(h: Heard, name: String?, pick: (Pane) -> Set<Int>) { var n = 0; while (!h.done) { assertTrue("stuck: ${onScreen()}", n++ < 8); step(name); val p = seen().what as Pane; for (i in pick(p)) tapOn("Say the ${p.told[i].name}, ${num(p.told[i].len)}", ms = 200); step(name); tapOn(listOf("Say one length", "Say two lengths", "Say three lengths", "Say four lengths")[pick(p).size - 1], ms = 1200); step(name); tapOn(if (offers("Next window")) "Next window" else "Done") } }
    @Test fun t_proveGlassRight() { for (d in 2..3) { val h = proof("glass", d, d == 3, Pane::class.java) { h -> glass(h, "prove-glass$d") { p -> when (p.name) { "rectangle" -> setOf(0, 2); "rhombus" -> setOf(1, 2); else -> setOf(1) } } }; assertTrue("${h.answers}", h.answers[0].correct); assertEquals("fewest", h.answers[0].family) } }
    @Test fun t_proveGlassWrong() { val h = proof("glass", 3, false, Pane::class.java) { h -> glass(h, "prove-short") { p -> when (p.name) { "rectangle" -> setOf(2, 3); "round" -> setOf(0, 1); "rhombus" -> setOf(0); else -> setOf(0) } } }; assertFalse(h.answers[0].correct) }
    @Test fun t_proveOneSide() { for (right in listOf(true, false)) { val h = proof("side", 2, !right, OneSide::class.java) { h -> val n = if (right) "prove-side" else null; step(n); val q = seen().what as OneSide; tapOn(if (right) "three" else "one", ms = 500); step(n); for (d in q.deg) { tapOn("The side facing $d°", ms = 900); step(n) }; tapOn("Done") }; assertEquals(right, h.answers[0].correct); assertEquals("same-or-not", h.answers[0].family) } }

    /** Where a named place really is, in pixels of the scene. */
    private fun placeOf(name: String): Offset { val all = rule.onAllNodes(SemanticsMatcher("called $name") { name in (it.config.getOrNull(SemanticsProperties.ContentDescription) ?: emptyList()) }).fetchSemanticsNodes(); assertTrue("no $name in ${onScreen()}", all.isNotEmpty()); val o = rule.onAllNodes(hasTestTag("scene")).fetchSemanticsNodes().first().positionInRoot; return all.first().let { it.positionInRoot + Offset(it.size.width / 2f, it.size.height / 2f) } - o }
    private fun stands(name: String, p: P) { val a = placeOf(name); val b = seen().at(p); assertTrue("$name stands at $a, but is drawn at $b", (a - b).getDistance() < 3f) }
    /** Places to touch lie over what is drawn, and a real finger there does the same as a name tapped. */
    @Test fun t_placesLieOnTheFigure() { fun finger(name: String) { val o = placeOf(name); dragOn("scene", 1) { o to o + Offset(1f, 0f) }; tick(700) }
        open(Mode.TEACH, "land-it", seed = 3, depth = 3).let { val l = seen().what as Landing; for (i in 0..2) stands("Corner ${l.twin[i]} of the plate", l.plate[i]); finger("Corner ${l.twin[0]} of the plate"); assertTrue(words(), sees("on its way")) }
        open(Mode.TEACH, "five-same", seed = 3).let { val f = seen().what as Five; stands("Big plate: side ${f.two.show(Part.AB)}", spotOf(f.b, Part.AB)); finger("Small plate: side ${f.one.show(Part.CA)}"); assertTrue(words(), sees("Now find ${f.one.show(Part.CA)}")) }
        open(Mode.PLAY, level = 0.6, seed = 3).let { val b = seen().what as Board; val s = b.strip; for (t in s.tris.indices) stands("Triangle ${s.names(t)}", s.at(t).middle); finger("Triangle ${s.names(0)}"); assertTrue(onScreen(), offers("Triangle ${s.names(0)}, open")) }
        open(Mode.TEACH, "by-bus", seed = 3, depth = 1).let { val r = rig(); for (i in 0..2) stands("Corner ${r.letters[i]}", r.home[i]) }
        open(Mode.TEACH, "two-clicks", seed = 3).let { val r = seen().what as Rail; tapOn("Twice"); r.meets(seen().more as Double).forEachIndexed { i, x -> stands("Swing the pole to click ${i + 1}", r.on(x)) } }
        open(Mode.TEACH, "brim", seed = 3, depth = 1).let { stands("Point the cap at the far side of the paint", P(seen().what as Double, 0.0)) }
        open(Mode.TEACH, "brim", seed = 3, depth = 2).let { stands("Stand as tall as before", P(0.0, seen().more as Double)) }
        open(Mode.REPAIR, Bug.COUNT, seed = 3, suspect = Bug.COUNT).let { val f = seen().what as Five; finger("Pole ${num(f.one.c)} of the first frame"); finger("Pole ${num(f.two.c)} of the second frame"); tick(400); assertTrue(words(), sees("not equal")) } }

    override val walks: Map<String, (Heard) -> Unit> = mapOf("by-bus" to { h -> depths[h] = if (sees("six clamps") || sees("Pull a corner.")) 1 else 3; bus(h) }, "two-clicks" to { h -> clicks(h, tapOnly = true) }, "land-it" to { h -> land(h) }, "brim" to { h -> brim(h, tapOnly = true) }, "five-same" to { h -> five(h, tapOnly = true) }, "why-lands" to { h -> why(h) })
    private companion object { val NAMED = Regex("equals ([^?]+)[?]"); val PICK = Regex("How long is ([A-Z]+)[?]"); val ASKED = PICK }
}
