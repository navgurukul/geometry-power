package org.navgurukul.geometry.g34

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.bench.Heard
import org.navgurukul.geometry.bench.TopicBench
import org.navgurukul.geometry.bench.dragOn
import org.navgurukul.geometry.bench.offers
import org.navgurukul.geometry.bench.sees
import org.navgurukul.geometry.bench.slide
import org.navgurukul.geometry.bench.tapOn
import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Mode
import org.navgurukul.geometry.kit.geo.Tilt
import kotlin.random.Random

class G34Test : TopicBench(G34) {
    private var pics: String? = null; private var nth = 0
    private fun snap(name: String) { pics?.let { shoot("walk-$it-${"%02d".format(nth++)}-$name") } }
    private fun need(text: String) = assertTrue("'$text' is missing. On screen: ${onScreen()}", sees(text))
    private fun waitFor(name: String, most: Int = 50) { var k = 0; while (!offers(name) && k++ < most) tick(200); assertTrue("'$name' never came. On screen: ${onScreen()}", offers(name)) }
    private fun next(name: String, ms: Long = 900) { waitFor(name); tapOn(name, ms = ms) }

    /** What is on the screen, with plain spaces. */
    private fun screen() = onScreen().replace('\u00A0', ' ')

    // ------------------------------------------------ the ways in

    private fun bead(h: Heard) { when (h.depth) {
        1 -> { snap("bet"); slide("bet", 2f); snap("said"); tapOn("Let the bead sink", ms = 300); snap("sinking"); tick(900); snap("rooms"); tapOn("Turn it", ms = 700); tapOn("Turn it", ms = 900); snap("six"); next("Now pull the bead"); snap("side"); tapOn("1 cm right"); tapOn("1 cm right"); snap("right"); dragOn("box") { Offset(width * 0.6f, height * 0.5f) to Offset(width * 0.3f, height * 0.42f) }; tick(500); snap("dragged"); next("Now up"); tapOn("1 cm up"); snap("up1"); tapOn("To the lid", ms = 900); snap("lid"); next("Why just three?"); snap("corner"); tapOn("To a corner", ms = 900); snap("cornered"); tapOn("Pull them apart", ms = 1200); snap("apart"); tapOn("Turn one onto the next", ms = 500); snap("turning"); tick(2600); snap("turned"); next("Keep this") }
        2 -> { snap("lean"); tapOn("Less"); snap("tip"); tapOn("1 cm left"); tapOn("1 cm left"); tapOn("1 cm left"); snap("slid"); next("Change the box"); snap("walls"); tapOn("1 cm more"); tapOn("4 deep"); tapOn("1 cm more", ms = 700); snap("wider"); next("Now make one"); snap("make"); make() ; snap("made"); next("Keep this") }
        3 -> { snap("pane"); dragOn("box") { Offset(width * 0.4f, height * 0.5f) to Offset(width * 0.6f, height * 0.4f) }; dragOn("box") { Offset(width * 0.6f, height * 0.4f) to Offset(width * 0.5f, height * 0.6f) }; snap("half"); next("Give it height", 200); snap("growing"); tick(900); snap("share"); tapOn("Half"); snap("any"); tapOn("Bead 1 cm up"); tapOn("Bead 1 cm left"); tick(500); snap("moved"); next("But why?"); snap("why"); tapOn("A box has three directions"); snap("told"); next("Keep this") }
        else -> { snap("hunt"); tapOn("Bead 1 cm left"); tapOn("Bead 1 cm up"); tapOn("To a corner", ms = 900); snap("tried"); next("There is none"); snap("slide"); tapOn("1 cm sideways", ms = 700); snap("slid"); next("And up?"); tapOn("1 cm down", ms = 700); snap("lift"); next("And the walls?"); tapOn("1 cm more"); tapOn("1 cm less", ms = 800); snap("walls"); next("One more question"); snap("four"); tapOn("A quarter"); snap("told"); next("Keep this") } } }
    /** Sets the walls to a box whose tent holds what is asked for. */
    private fun make() { val goal = Regex("holds '?(\\d+) ml").find(screen())!!.groupValues[1].toInt(); val all = (2..10).flatMap { a -> (2..10).flatMap { b -> (2..10).map { listOf(a, b, it) } } }; fun now() = Regex("(\\d+) wide").find(words().replace('\u00A0', ' '))!!.groupValues[1].toInt().let { w -> listOf(w, Regex("(\\d+) deep").find(words().replace('\u00A0', ' '))!!.groupValues[1].toInt(), Regex("(\\d+) tall").find(words().replace('\u00A0', ' '))!!.groupValues[1].toInt()) }
        tapOn("1 cm more", ms = 100); tapOn("Fill the tent", ms = 900); snap("wrong"); val at = now(); val to = all.filter { it[0] * it[1] * it[2] == 3 * goal }.minBy { c -> c.indices.sumOf { kotlin.math.abs(c[it] - at[it]) } }; for ((i, name) in listOf("wide", "deep", "tall").withIndex()) { tapOn("${now()[i]} $name", ms = 60); repeat(kotlin.math.abs(to[i] - at[i])) { tapOn(if (to[i] > at[i]) "1 cm more" else "1 cm less", ms = 60) } }; tick(600); tapOn("Fill the tent", ms = 900); need("just right") }
    private fun pourAll(n: Int) { repeat(n) { waitFor("Tip it"); tapOn("Tip it", ms = 900); if (it == 0) { snap("pouring"); tick(500); snap("pouring2") }; tick(2200); if (it < n - 1) snap("poured${it + 1}") } }
    private fun tilt(h: Heard) { if (h.depth < 2) { snap("bet"); slide("bet", 2f); next("Now pour"); snap("ready"); pourAll(3); waitFor("Next"); snap("three"); tapOn("Next"); snap("bowl"); slide("bet", 2f); next("Now pour"); pourAll(2); waitFor("Next"); snap("two"); tapOn("Next"); snap("line"); slide("pour", 3.3f); snap("guess"); next("Now pour"); pourAll(1); waitFor("Put them in a row"); snap("level"); tapOn("Put them in a row"); snap("row"); next("Keep this") }
        else { for (i in 0..2) { snap("line$i"); tapOn("Higher"); tapOn("Lower"); slide("pour", listOf(1.6f, 3f, 4f)[i]); next("Now pour"); snap("full$i"); pourAll(1); waitFor(if (i < 2) "Next" else "Put them in a row"); snap("told$i"); tapOn(if (i < 2) "Next" else "Put them in a row") }; next("Keep this") } }
    private fun goal() = Regex("hold '?([\\d]+) ml").find(screen())!!.groupValues[1].toInt() / Regex("(\\d+) in each layer").find(screen())!!.groupValues[1].toInt()
    private fun pull(h: Heard) { if (h.depth >= 2) { snap("twice"); tapOn("Both"); snap("up"); repeat(3) { tapOn("1 cm up") }; tick(500); snap("doubled"); next("Now my own") }
        snap("draw"); if (h.still) tapOn("Pick one for me") else { dragOn("sketch") { Offset(width * 0.2f, height * 0.4f) to Offset(width * 0.7f, height * 0.5f) }; snap("open"); loop() }; tick(700); if (h.depth < 2) { snap("floor"); dragOn("pull") { Offset(width * 0.5f, height * 0.6f) to Offset(width * 0.5f, height * 0.42f) }; repeat(3) { tapOn("1 cm up") }; tick(400); snap("layers"); next("Next") }
        snap("goal"); val g = goal(); if (g != 1) { fun tall() = Regex("block on your floor, (\\d+)").find(screen())!!.groupValues[1].toInt()
            if (tall() != g + 1) { while (tall() < g + 1 && tall() < 8) tapOn("1 cm up", ms = 60); while (tall() > g + 1) tapOn("1 cm down", ms = 60) }; tapOn("Fill it"); snap("notyet"); while (tall() > g) tapOn("1 cm down", ms = 60); tapOn("Fill it"); snap("right") }; next("Now pinch it"); snap("bet"); tapOn("Half"); snap("pinch"); tapOn("Pinch"); tapOn("Pinch"); snap("half"); tapOn("Pinch"); tapOn("Pinch", ms = 900); snap("point"); next("Keep this") }
    /** Draws a wavy closed line of its own. */
    private fun loop() { val s = rule.onNodeWithTag("sketch").fetchSemanticsNode(); val c = s.positionInRoot + Offset(s.size.width / 2f, s.size.height / 2f); val n = 60; val r = s.size.width * 0.32f
        fun at(i: Int): Offset { val a = i * 2 * Math.PI / n; return c + Offset(kotlin.math.cos(a).toFloat(), kotlin.math.sin(a).toFloat()) * (r * (1 + 0.2f * kotlin.math.sin(3 * a).toFloat())) }
        rule.onRoot().performTouchInput { down(at(0)) }; for (i in 1..n) { rule.onRoot().performTouchInput { moveTo(at(i)) }; tick(16) }; rule.onRoot().performTouchInput { up() }; tick(300) }
    private fun sheet(h: Heard) { if (h.depth < 2) { snap("sheet"); dragOn("roll", hold = false) { Offset(width * 0.2f, height * 0.5f) to Offset(width * 0.42f, height * 0.5f) }; tapOn("Roll it", ms = 700); snap("tall"); tapOn("Roll it", ms = 700); snap("both"); next("Now the rice") }
        if (h.depth < 3) { snap("bet"); tapOn("The same"); snap("inside"); tapOn("Lift it", ms = 250); snap("lifting"); tick(1500); snap("out"); next(if (h.depth < 2) "Why?" else "Now I roll one") }
        if (h.depth < 2) { snap("why"); tapOn("The height"); snap("told"); next("Keep this") } else if (h.depth == 2) { snap("find"); tapOn("5 cm more round", ms = 500); tapOn("Fill it"); snap("notyet"); repeat(3) { tapOn("5 cm more round") }; tick(500); tapOn("Fill it"); snap("found"); next("Keep this") }
        else { snap("free"); repeat(4) { tapOn("5 cm more round", ms = 500) }; snap("more"); repeat(3) { tapOn("5 cm more round") }; tick(500); snap("most"); next("How much more?"); snap("times"); tapOn("9 times"); tick(500); snap("told"); next("Keep this") } }
    private fun tent(h: Heard) { val n = 5; for (i in 0 until n) { snap("job$i"); val s = screen(); if (s.contains("Which line")) { val lines = Regex("(?<=\\| )[^|\\[]*×[^|]*").findAll(words().replace('\u00A0', ' ')).map { it.value.trim() }.toList(); val good = lines.first { l -> if (s.contains("Paper for a label")) l.startsWith("2 × π") else if (s.contains("Sand")) !l.startsWith("2 ×") else !l.endsWith("÷ 3") }; if (i == n - 1) { tapOn(lines.first { it != good }, ms = 1500); snap("wrongline") }; tapOn(good, ms = 1600) }
            else { val cloth = Regex("[Cc]loth|party hat").containsMatchIn(s); val slope = (1..30).first { offers("slope $it") }; val up = (1..30).first { offers("upright $it") }; val share = offers("÷ 2"); if (i < 2) { tapOn(if (cloth) "upright $up" else "slope $slope"); if (share) tapOn("÷ 2"); snap("put"); tapOn("Try it", ms = 1600); snap("short") }
                tapOn(if (cloth) "slope $slope" else "upright $up"); if (share && !(cloth && i < 2)) tapOn(if (cloth) "÷ 2" else "÷ 3"); tapOn("Try it", ms = 1600) }
            snap("done$i"); next(if (i == n - 1) "Keep this" else "Next") } }
    private fun ball(h: Heard) { if (h.depth > 3) { snap("bet"); tapOn("The scooped can"); tick(500) }; snap("cut5"); tapOn("Down", ms = 600); snap("cut4"); tapOn("Down", ms = 600); tapOn("Down", ms = 600); snap("cut2"); next("Next"); if (h.depth > 3) { snap("why"); tapOn("Up", ms = 600); snap("why4"); next("Next") }; snap("worth"); tapOn("1 cone"); snap("two"); next("And the whole ball?"); snap("needles"); tapOn("Pull apart", ms = 300); snap("pulling"); tick(900); snap("apart"); tapOn("Thinner needles"); snap("thin"); next("Next"); snap("skin"); slide("bet", 3f); next("Unwrap it"); snap("four"); next("Keep this") }
    override val walks: Map<String, (Heard) -> Unit> = mapOf("one-bead" to ::bead, "tilt-pour" to ::tilt, "pull-up" to ::pull, "one-sheet" to ::sheet, "cloth-or-air" to ::tent, "what-is-a-ball" to ::ball)
    private fun tour(way: String, vararg depths: Int) { for (d in depths) { pics = "$way-$d"; nth = 0; val h = open(Mode.TEACH, way, depth = d, seed = 5); walks.getValue(way)(h); assertTrue("not done. On screen: ${onScreen()}", h.done); println("KEEP $way $d: ${h.keep}") } }
    @Test fun z_t_tourBead() = tour("one-bead", 1, 2, 3, 4)
    @Test fun z_t_tourTilt() = tour("tilt-pour", 1, 2)
    @Test fun z_t_tourPull() = tour("pull-up", 1, 2)
    @Test fun z_t_tourSheet() = tour("one-sheet", 1, 2, 3)
    @Test fun z_t_tourTent() = tour("cloth-or-air", 2, 3)
    @Test fun z_t_tourBall() = tour("what-is-a-ball", 3, 4)

    // ------------------------------------------------ the repairs

    /** Reaches the one question after a repair by doing what each repair asks. */
    private fun mend(bug: String) { when (bug) {
        Bug.HALF -> { snap("start"); tapOn("Put one in", ms = 900); tapOn("One more", ms = 900); snap("two"); need("still a room left"); tapOn("One more", ms = 900); snap("three") }
        Bug.NO -> { snap("start"); repeat(4) { tapOn("Pour", ms = 700); if (it == 1) snap("some") }; need("96"); snap("full") }
        Bug.SLANT -> { snap("start"); tapOn("1 m right"); snap("one"); tapOn("1 m right"); tapOn("1 m right", ms = 700); need("always"); snap("end") }
        Bug.SKIN -> { snap("start"); tapOn("Paint a wall"); tapOn("Paint a wall"); tapOn("Add a layer"); snap("some"); repeat(4) { tapOn("Paint a wall") }; tapOn("Add a layer"); tapOn("Add a layer", ms = 700); need("108"); snap("end") }
        Bug.ADDS -> { snap("start"); repeat(3) { tapOn("1 cm taller", ms = 700); if (it == 0) snap("two") }; need("48"); snap("end") }
        Bug.WIDTH -> { snap("start"); pourAll(4); waitFor("One question"); need("four"); snap("end") }
        Bug.TALL -> { snap("start"); pourAll(1); waitFor("One question"); need("36"); snap("end") }
        Bug.SHEET -> { snap("start"); tapOn("Lift it", ms = 1500); need("two thirds"); snap("end") } }; next("One question"); snap("question") }
    /** Answers the question on screen with [given], as it would be typed, pulled or tapped. */
    private fun give(q: Q, given: String) { when (val t = q.task) { is Task.Which -> tapOn(if (given == Make.SAME) "The same" else "The $given ", ms = 1800); is Task.Deep -> { slide("line", (t.had + Exact.parse(given)!!.toDouble()).toFloat()); tapOn("There", ms = 1800) }; else -> { write(given); tapOn("Done", ms = 1800) } } }
    private fun write(text: String) { for (c in text) tapOn(when (c) { 'π' -> "pi"; '/' -> "over"; '.' -> "point"; else -> "$c" }, ms = 40) }
    @Test fun z_u_repairs() { for (bug in Bug.ALL) for (still in listOf(false, true)) { pics = if (still) null else "mend-$bug"; nth = 0; val h = open(Mode.REPAIR, bug, suspect = bug, still = still, seed = 3); mend(bug)
        // The question is made by the same dice, so what was asked is read back from what is reported.
        val s = screen(); if (sees("The same")) tapOn("The same", ms = 1800) else { write("7"); tapOn("Done", ms = 1800) }; snap("answered"); assertEquals(bug, 1, h.answers.size); val a = h.answers.single(); assertTrue("$bug: ${a.bugAnswers} for $s", bug in a.bugAnswers && a.bugAnswers[bug] != a.rightAnswer); assertFalse(h.done); tapOn("Go on"); assertTrue(bug, h.done); assertTrue(h.keep != null); if (!still) println("KEEP mend $bug: ${h.keep}") } }

    // ------------------------------------------------ the game

    private class Seen(val out: Int, val rest: List<Int>, val kind: String) { val holds: Double get() = when (kind) { "can" -> out * out * rest[0].toDouble(); "cone" -> out * out * rest[0] / 3.0; "slope" -> out * out * Math.sqrt((rest[0] * rest[0] - out * out).toDouble()) / 3; "ball" -> 4.0 * out * out * out / 3; "half" -> 2.0 * out * out * out / 3; "box" -> out * rest[0] * rest[1].toDouble(); else -> out * rest[0] * rest[1] / 3.0 } }
    /** Every pot, worked out from its sizes on the screen alone. */
    private fun pots(): List<List<Seen>> { val all = Regex("Row (\\d), pot (\\d): ([^\\]]*)").findAll(screen()).map { m -> val t = m.groupValues[3]; val n = Regex("\\d+").findAll(t).map { it.value.toInt() }.toList(); m.groupValues[1].toInt() to Seen(n[0], n.drop(1), if (t.startsWith("half")) "half" else if ("slope" in t) "slope" else t.substringBefore(",")) }.toList(); return all.groupBy({ it.first }, { it.second }).toSortedMap().values.toList() }
    private fun ways(rows: List<List<Seen>>): List<List<Int>> { fun go(w: List<Int>): List<List<Int>> = if (w.size == rows.size) listOf(w) else { val r = w.size; (if (rows[r - 1].size > rows[r].size) listOf(w.last() - 1, w.last()) else listOf(w.last(), w.last() + 1)).filter { it in rows[r].indices }.flatMap { go(w + it) } }
        return rows[0].indices.flatMap { go(listOf(it)) } }
    private fun buckets() = Regex("Buckets? of ([^\\]]*?) above|bucket of (\\d+)").find(screen())!!.value.let { Regex("\\d+").findAll(it).map { d -> d.value.toInt() }.toList() }
    /** The plan where every pot holds just what comes to it. */
    private fun plan(rows: List<List<Seen>>, b: List<Int>): List<List<Int>> { fun like(a: Double, q: Int) = Math.abs(a - q) < 1e-6
        val w = ways(rows); if (b.size == 1) return listOf(w.single { it.withIndex().all { (r, i) -> like(rows[r][i].holds, b[0]) } })
        return w.flatMap { u -> w.map { v -> listOf(u, v) } }.single { (u, v) -> val m = u.indices.firstOrNull { u[it] == v[it] } ?: return@single false; m > 0 && (m until u.size).all { u[it] == v[it] } && u.indices.all { r -> like(rows[r][u[r]].holds, if (r < m) b[0] else b.sum()) && like(rows[r][v[r]].holds, if (r < m) b[1] else b.sum()) } } }
    private fun trace(p: List<List<Int>>) { for ((k, w) in p.withIndex()) for ((r, i) in w.withIndex()) { tapOn("Row ${r + 1}, pot ${i + 1}:", ms = 80); if (k == 1 && p[0][r] == i) break } }
    @Test fun z_v_gameWon() { for (still in listOf(false, true)) { pics = if (still) "game-slopes" else "game"; nth = 0; val h = open(Mode.PLAY, level = 1.0, seed = 4, still = still, knows = if (still) setOf("g22") else emptySet()); if (!still) assertFalse("a slope before the triangle rule is known", "slope" in screen()); assertFalse(offers("Pour")); snap("open"); trace(plan(pots(), buckets())); snap("planned"); tapOn("Pour", ms = 1500); snap("pouring"); waitFor("Another clock"); snap("rung"); assertEquals(1, h.answers.size); assertTrue(h.answers[0].correct); assertEquals(Make.WHICH, h.answers[0].family)
        tapOn("Another clock", ms = 900); need("each bucket"); snap("two"); trace(plan(pots(), buckets())); snap("two-planned"); tapOn("Pour", ms = 900); waitFor("Hang my own"); snap("two-rung"); assertEquals(2, h.answers.size); assertTrue(h.answers[1].correct); tapOn("Hang my own", ms = 900); snap("hang")
        val q = buckets()[0]; tapOn("One way rings"); assertTrue(screen(), sees("No way rings yet") || sees("too easy")); assertFalse(h.done); fun fits(p: Seen) = Math.abs(p.holds - q) < 1e-6
            val way = ways(pots()).first(); for (r in pots().indices) for (i in pots()[r].indices) if (fits(pots()[r][i]) != (way[r] == i)) tapOn("Row ${r + 1}, pot ${i + 1}:", ms = 80); snap("hung"); tapOn("One way rings"); need("Trace it"); assertFalse("the way must be found, too", h.done || offers("Pour")); snap("mine"); trace(plan(pots(), buckets())); tapOn("Pour", ms = 900); waitFor("Keep this"); snap("mine-rung"); tapOn("Keep this"); assertTrue(h.done); assertTrue(h.keep!!.example.contains("hung")); println("KEEP game ${h.keep}") } }
    @Test fun z_v_gameLost() { var short = false; var stuck = false; for (seed in 1..12) { pics = if (seed < 3) "lost$seed" else null; nth = 0; val h = open(Mode.PLAY, level = 0.4, seed = seed, still = seed > 2); val rows = pots(); val b = buckets()[0]; val bad = ways(rows).filter { w -> w.withIndex().any { (r, i) -> Math.abs(rows[r][i].holds - b) > 1e-6 } }.random(Random(seed)); trace(listOf(bad)); tapOn("Pour", ms = 900); waitFor("Another way"); snap("lost"); if (sees("never tips")) stuck = true else { need("reached the bell"); short = true }; assertEquals(1, h.answers.size); assertFalse("${bad.mapIndexed { r, i -> rows[r][i].holds }} for $b", h.answers[0].correct); assertTrue(h.answers[0].given in setOf(Make.SAME))
            tapOn("Another way"); val good = plan(rows, listOf(b)); trace(good); tapOn("Pour", ms = 900); waitFor("Another clock"); assertEquals("only the first pour is an answer", 1, h.answers.size); tapOn("Stop here"); assertTrue(h.done); assertTrue(h.keep!!.example.contains("once")) }; assertTrue(short); assertTrue(stuck) }
    @Test fun z_v_gameHelpsAndStops() { val h = open(Mode.PLAY, level = 0.1, seed = 9, still = true); val rows = pots(); val b = buckets()[0]; tapOn("Row 2, pot 1:"); need("starts at the top"); val bad = ways(rows).first { w -> Math.abs(rows[0][w[0]].holds - b) > 1e-6 }; repeat(3) { trace(listOf(bad)); tapOn("Pour", ms = 900); tapOn("Another way") }; tapOn("Show the first pot"); trace(plan(rows, listOf(b)).map { it }); tapOn("Pour", ms = 900); need("Another clock"); tapOn("Stop here"); assertTrue(h.done)
        val l = open(Mode.PLAY, level = 0.1, seed = 9, still = true); trace(listOf(bad)); tapOn("Pour", ms = 900); tapOn("Stop here"); assertTrue(l.done); assertTrue(l.keep!!.example.contains("saw where it stopped")) }
    /** The finger can trace the whole way in one go. */
    @Test fun z_v_gameTraced() { val h = open(Mode.PLAY, level = 0.0, seed = 21); val rows = pots(); val w = plan(rows, buckets())[0]; for ((r, i) in w.withIndex()) { val n = rule.onAllNodes(androidx.compose.ui.test.hasContentDescription("Row ${r + 1}, pot ${i + 1}:", substring = true))[0].fetchSemanticsNode(); val c = n.positionInRoot + Offset(n.size.width / 2f, n.size.height / 2f); rule.onRoot().performTouchInput { if (r == 0) down(c) else moveTo(c) }; tick(40) }; rule.onRoot().performTouchInput { up() }; tick(300); tapOn("Pour", ms = 900); waitFor("Another clock"); assertTrue(h.answers.single().correct) }

    // ------------------------------------------------ questions

    /** One question of every kind, from many throws. */
    private fun kinds(): List<Q> { val got = LinkedHashMap<String, Q>(); val r = Random(12); repeat(4000) { val q = Make.one(Make.ALL.random(r), r, World(), r.nextDouble()); val t = q.task; val k = when (t) { is Task.Fill -> "fill ${t.body.sort} ${t.lying} ${t.down} ${t.heightHidden} ${t.width}"; is Task.Wrap -> "wrap ${t.body.sort} ${t.ends} ${t.slopeHidden}"; is Task.Which -> "which ${t.covered} ${t.sheet != null} ${q.answer}"; is Task.Deep -> "deep ${t.from.sort} ${t.sunk}"; is Task.Joined -> "joined ${t.mix} ${t.heightHidden}" }; got.putIfAbsent(k, q) }; return got.values.toList() }
    @Test fun z_w_asksEveryKind() { val all = kinds(); println("KINDS ${all.size}"); for ((n, q) in all.withIndex()) { pics = "ask-${"%02d".format(n)}"; nth = 0; val h = open(Mode.ASK, problem = q, seed = n + 1, knows = setOf("g22"), still = n % 3 == 1); snap("asked"); give(q, q.answer); snap("right"); assertEquals("$n ${q.answer} ${screen()}", true, h.answers.single().correct); assertEquals(q.answer, h.answers[0].given); assertEquals(q.answer, h.answers[0].rightAnswer); tapOn("Go on"); assertTrue(h.done) } }
    @Test fun z_w_asksWithEveryWrongIdea() { val seen = HashSet<String>(); for (q in kinds()) for ((bug, given) in q.bugAnswers) { if (given == q.answer || !seen.add("$bug ${q.family} ${(q.task as? Task.Joined)?.mix}")) continue; if (q.task is Task.Deep && Exact.parse(given)!!.toDouble().let { it <= 0 || it * 2 % 1.0 != 0.0 || it + (q.task as Task.Deep).had > (q.task as Task.Deep).pot.h }) continue; pics = "wrong-$bug-${q.family}-${(q.task as? Task.Joined)?.mix}"; nth = 0; val h = open(Mode.ASK, problem = q, seed = seen.size, knows = setOf("g22"), still = true); give(q, given); snap("told"); val a = h.answers.single(); assertFalse("$bug ${screen()}", a.correct); assertEquals(given, a.given); assertFalse(screen(), sees("Yes")); tapOn("Go on"); assertTrue(h.done) }; assertTrue("$seen", Bug.ALL.filter { b -> seen.none { it.startsWith(b) } }.let { println("NOT PLAYED $it"); it.isEmpty() }) }
    @Test fun z_w_asksHintsAndOddWriting() { val r = Random(2); val can = generateSequence { Make.one(Make.UP, r, World(), 0.5) }.first { val t = it.task as Task.Fill; t.body.sort == Sort.CAN && it.truth!!.hasPi }; val v = can.truth!!.toDouble()
        for ((text, ok) in listOf("%.1f".format(v / Math.PI * 3.14) to true, can.answer to true, "1" to false)) { val h = open(Mode.ASK, problem = can, knows = setOf("g22"), still = true); assertFalse(offers("Done")); write("//"); tapOn("Done"); need("cannot read"); assertTrue(h.answers.isEmpty()); tapOn("rub out"); tapOn("rub out"); tapOn("Hint"); tapOn("Next hint"); write(text); tapOn("Done", ms = 900); assertEquals("$text for ${can.answer}", ok, h.answers.single().correct); assertEquals(2, h.answers[0].hints); tapOn("Go on"); assertTrue(h.done) } }
    /** A question whose height must first be found from the slope is swapped for its easier twin when that rule is not known yet. */
    @Test fun z_w_kinderTwin() { val r = Random(5); val q = generateSequence { Make.one(Make.POINT, r, World(), 0.8) }.first { it.kinder != null }; val h = open(Mode.ASK, problem = q, still = true); give(q.kinder!!, q.kinder!!.answer); assertTrue(h.answers.single().correct); assertEquals(q.kinder!!.difficulty, h.answers[0].difficulty, 1e-9) }

    @Test fun z_x_prove() { for ((right, still) in listOf(true to false, false to true)) { pics = if (right) "prove" else "prove-off"; nth = 0; val h = open(Mode.PROVE, depth = 3, seed = if (right) 3 else 8, still = still); snap("full"); assertFalse(offers("How much is left?")); val (a, b, c) = Regex("box, (\\d+) by (\\d+) by (\\d+)").find(screen())!!.destructured; val whole = a.toInt() * b.toInt() * c.toInt()
        if (still) repeat(3) { tapOn("Tip it more") } else { tapOn("Tip it more", ms = 700); snap("tipping"); dragOn("tip") { Offset(width * 0.85f, height * 0.3f) to Offset(width * 0.85f, height * 0.75f) }; assertFalse("pushing it down again must not tip it", sees("three corners")); dragOn("tip") { Offset(width * 0.85f, height * 0.7f) to Offset(width * 0.85f, height * 0.3f) }; tick(700) }; need("three corners"); snap("tipped"); tapOn("How much is left?"); snap("keys"); write("${whole / if (right) 6 else 4}".let { if (!right && whole % 4 != 0) "${whole / 4.0}" else it }); tapOn("Done"); snap("why"); assertEquals(right, h.answers.single().correct); if (!right) assertEquals(Bug.HALF, h.answers[0].bugAnswers.entries.first { it.value == h.answers[0].given }.key)
        tapOn("Next"); snap("label"); tapOn(if (right) "The same" else "The label"); snap("told"); assertEquals(right, h.answers[1].correct); assertEquals(Make.SKIN, h.answers[1].family); tapOn("Now the water"); snap("round"); val d = Regex("both (\\d+) cm across").find(screen())!!.groupValues[1].toInt(); val r = d / 2; if (right) { write("${2 * r * r * r}π/3") } else write("${4 * r * r}π"); tapOn("Done", ms = 1600); snap("seen"); assertEquals(right, h.answers[2].correct); assertFalse(h.done); tapOn("Go on"); assertTrue(h.done); assertEquals(3, h.answers.size); println("KEEP prove ${h.keep}") } }
    /** A finger lifts the cone itself, and the phone can be tilted instead. */
    @Test fun z_y_pourByHandAndByTilt() { open(Mode.TEACH, "tilt-pour", depth = 1, seed = 2); slide("bet", 3f); tapOn("Now pour"); fun poured() = Regex("(\\d) poured in").find(screen())?.groupValues?.get(1)?.toInt() ?: 0
        for (i in 1..6) { if (poured() > 0) break; dragOn("pour") { Offset(width * 0.10f, height * 0.42f) to Offset(width * 0.42f, height * 0.22f) } ; tick(500) }; tick(1500); assertTrue("Nothing ran out: ${screen()}", poured() >= 1)
        val hold = mutableStateOf<Tilt?>(Tilt(0.0, 60.0)); open(Mode.TEACH, "tilt-pour", depth = 1, seed = 2, tilting = hold); slide("bet", 3f); tapOn("Now pour"); need("or tilt the phone"); for (k in 1..12) { hold.value = Tilt(k * 5.0, 60.0); tick(250) }; tick(1500); assertTrue("Tilting did nothing: ${screen()}", poured() >= 1) }
    /** What is said about a drawn line is what can be seen of it. */
    @Test fun z_y_theLineIsWhereItIsSaidToBe() { for ((at, want) in listOf(2.4f to "Higher than your line", 4.9f to "Close to your line")) { open(Mode.TEACH, "tilt-pour", depth = 2, seed = 2, still = true); slide("pour", 3f); tapOn("Now pour"); pourAll(1); waitFor("Next"); need("Lower than your line"); tapOn("Next"); slide("pour", at); tapOn("Now pour"); pourAll(1); waitFor("Next"); need(want) } }
    /** A scene that has gone to sleep still hears the phone move. */
    @Test fun z_y_tiltAfterARest() { val hold = mutableStateOf<Tilt?>(Tilt(0.0, 60.0)); open(Mode.TEACH, "tilt-pour", depth = 1, seed = 2, tilting = hold); slide("bet", 3f); tapOn("Now pour"); tick(15_000); for (k in 1..12) { hold.value = Tilt(k * 5.0, 60.0); tick(250) }; tick(1500); assertTrue("Asleep for good: ${screen()}", sees("poured in")) }
    /** Nothing goes on for ever: with nobody touching, every scene comes to rest. */
    @Test fun z_y_restsWhenLeftAlone() { fun calm(): Boolean { val a = shoot("rest"); val was = a.readBytes(); tick(350); val now = shoot("rest").readBytes(); a.delete(); return was.contentEquals(now) }
        open(Mode.TEACH, "one-bead", depth = 4, seed = 2); assertFalse("the arrows round the bead sway at first", calm())
        for (a in G34.info.approaches) for (d in setOf(a.depth.first, a.depth.last)) { open(Mode.TEACH, a.id, depth = d, seed = 2); tick(14_000); assertTrue("${a.id} at $d never rests", calm()) }
        for (b in Bug.ALL) { open(Mode.REPAIR, b, suspect = b, seed = 2); tick(14_000); assertTrue("mending $b never rests", calm()) }; open(Mode.PLAY, seed = 2); tick(14_000); assertTrue("the game never rests", calm()); open(Mode.PROVE, depth = 3, seed = 2); tick(14_000); assertTrue("the proof never rests", calm()) }
    /** The first line made for each of the five jobs is an answer, and only that one. */
    @Test fun z_y_tentTellsWhatWasThought() { for (d in listOf(2, 3)) { val h = open(Mode.TEACH, "cloth-or-air", depth = d, seed = 5); tent(h); assertTrue(h.done); assertEquals(5, h.answers.size); assertEquals("the first two and the last were wrong", listOf(false, false, true, true, false), h.answers.map { it.correct }); for (a in h.answers) assertEquals("${a.given} for ${a.rightAnswer}", a.correct, a.given == a.rightAnswer)
            if (d == 2) { assertEquals(listOf("60", "48"), h.answers.take(2).map { it.rightAnswer }); for (a in h.answers.take(2)) assertEquals(a.given, a.bugAnswers[Bug.SLANT]) }; assertEquals(h.answers[4].given, h.answers[4].bugAnswers[Bug.SKIN]) } }
    /** What the repair says about the slopes is what was seen, also when the tip was pushed all the way. */
    @Test fun z_y_slopesThatWereSeen() { open(Mode.REPAIR, Bug.SLANT, suspect = Bug.SLANT, still = true); repeat(3) { tapOn("1 m right") }; need("Slopes from 4 to 7.2"); tapOn("1 m right"); need("slopes 8.1 and 4.1"); need("Slopes from 4 to 8.1") }
    /** Every number key is big enough for a thumb, also on a narrow phone. */
    @Test fun z_y_keysForAThumb() { val r = Random(2); val can = generateSequence { Make.one(Make.UP, r, World(), 0.5) }.first { it.truth!!.hasPi }; open(Mode.ASK, problem = can, still = true); val one = rule.density.density
        for (k in listOf("1", "5", "6", "0", "pi", "over", "point", "rub out")) { val n = rule.onNode(androidx.compose.ui.test.hasContentDescription(k) and androidx.compose.ui.test.hasClickAction()).fetchSemanticsNode(); assertTrue("'$k' is ${n.size.width / one} by ${n.size.height / one}", n.size.width >= 48 * one - 1 && n.size.height >= 48 * one - 1) } }
    /** A floor that was drawn with a wavy line stays wavy, and each thing that can be wrong with a line is said. */
    @Test fun z_y_floorsThatFail() { open(Mode.TEACH, "pull-up", depth = 1, seed = 2); dragOn("sketch") { Offset(width * 0.2f, height * 0.4f) to Offset(width * 0.7f, height * 0.5f) }; need("still open"); dragOn("sketch") { center to center + Offset(50f, 0f) }; need("very small"); loop(); need("Pull it up") }
    /** The bead that is pulled comes to stand on a whole centimetre when it is let go. */
    @Test fun z_y_bead() { open(Mode.TEACH, "one-bead", depth = 4, seed = 2); dragOn("box") { Offset(width * 0.5f, height * 0.5f) to Offset(width * 0.5f, height * 0.5f + 150f) }; tick(400); assertTrue(screen(), Regex("bead is \\d+ from the left, \\d+ from the front, \\d+ up").containsMatchIn(screen())) }
}
