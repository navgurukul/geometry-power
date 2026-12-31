package org.navgurukul.geometry.g35

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.area
import org.navgurukul.geometry.core.geo.perimeter
import org.navgurukul.geometry.core.geo.simple
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.World
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class LogicTest {
    @Test fun numbersAreWrittenOneWay() { assertEquals("7½", num(rat(15, 2))); assertEquals("3⅜", num(rat(27, 8))); assertEquals("⅛", num(rat(1, 8))); assertEquals("8,000", big(8000)); assertEquals("8000", num(8000.r)); assertEquals("2½", soft(2.5)); assertEquals("2.3", soft(2.3)); assertEquals("2", soft(2.0001)); assertEquals("1.8", soft(1.8))
        assertEquals("twice as tall", asMuch(2.r, "tall")); assertEquals("half as tall", asMuch(HALF, "tall")); assertEquals("1½ times as wide", asMuch(ONE_AND_HALF, "wide")) }

    /** The rule is not taken on trust: it is counted, bag by bag, and measured on real shapes. */
    @Test fun theThreeRulesAreTrue() { for (k in 1..10) { var clay = 0; for (x in 0 until k) for (y in 0 until k) for (z in 0 until k) clay++; assertEquals(clay.r, Grow.fill(k.r)); assertEquals((k * k).r, Grow.cover(k.r)); assertEquals(k.r, Grow.load(k.r)) }
        val r = Random(3); repeat(300) { val ps = List(7 + r.nextInt(20)) { i -> val a = 2 * PI * i / 26; P((1 + r.nextDouble()) * cos(a), (1 + r.nextDouble()) * sin(a)) }; val k = 0.5 + 4 * r.nextDouble(); val q = ps.map { it * k }; assertEquals(area(ps) * k * k, area(q), 1e-7); assertEquals(perimeter(ps) * k, perimeter(q), 1e-7) }
        // The figure we draw keeps the rule as well: what is under its feet, and its clay as pulled.
        for (p in listOf(Pull.all(2.0) to (8.0 to 4.0), Pull(3.0, 1.0, 2.0) to (6.0 to 2.0))) { assertEquals(p.second.first, p.first.clay, 1e-9); assertEquals(p.second.second, p.first.tiles, 1e-9) } }

    @Test fun thickLegs() { assertEquals(4.0, Grow.load(4.0, 1.0), 1e-9); assertEquals(2.848, Grow.load(4.0, 1.25), 1e-3); assertTrue(Grow.load(4.0, 1.2) > 3); assertEquals(num(Grow.load(5.r, 2.r)), "2"); assertEquals("4", num(Grow.load(10.r, 2.r)))
        // No legs save one 15 times as tall: the legs alone press 3 bags a tile, and there is a body on them.
        assertEquals("3", num(Grow.legsAlone(15.r))); for (w in 10..4000) assertTrue(Grow.load(15.0, w / 10.0) > 3); for (w in 10..200) assertEquals(Grow.load(rat(w, 10), rat(w, 20)).toDouble(), Grow.load(w / 10.0, w / 20.0), 1e-9) }

    @Test fun cuts() { val c = Cuts(8); assertEquals(384, c.outside); val e = c.and(0).and(1).and(2); assertEquals(8, e.pieces); assertEquals(768, e.outside); assertEquals(8 * 6 * 16, e.outside); val q = Cuts(8, 3, 3, 3); assertEquals(64, q.pieces); assertEquals(64 * 6 * 4, q.outside); assertEquals(4 * 384, q.outside)
        for (x in 0..4) for (y in 0..4) for (z in 0..4) { val a = 60; val l = a / (x + 1); val w = a / (y + 1); val h = a / (z + 1); assertEquals(2 * (l * w + w * h + l * h) * (x + 1) * (y + 1) * (z + 1), Cuts(a, x, y, z).outside) }
        assertEquals(1.0, Cuts.warm(2.0, 1.0), 1e-9); assertEquals(0.0, Cuts.warm(2.0, 0.0), 1e-9); assertTrue(Cuts.warm(4.0, 0.7) > Cuts.warm(8.0, 0.7)) }

    /** The last level: two herds share garlands and gold, no third one does, and their clay always differs. */
    /** What is written beside the two beds is nine times too, not only what is drawn. */
    @Test fun nineAsWritten() { assertEquals("16 and 144", Morph.says(16.0)); for (i in 0..100) { val (x, y) = Regex("([\\d.]+) and ([\\d.]+)").find(Morph.says(area(Morph.at(i / 100.0)) / Morph.WHOLE * 16))!!.destructured; assertEquals(java.math.BigDecimal(y).stripTrailingZeros(), (java.math.BigDecimal(x) * java.math.BigDecimal(9)).stripTrailingZeros()) } }
    @Test fun twins() { val rng = Random(5); val seen = HashSet<String>(); repeat(400) { val o = Herds.make(6, rng); val given = o.not!!; seen += given.text; val a = given.needs(false); val b = o.herd.needs(false); assertEquals(a.g2, b.g2); assertEquals(a.s4, b.s4); assertTrue(a.b8 != b.b8)
            val same = all(listOf(10, 8, 6, 4, 2), a.g2).filter { h -> h.sumOf { it * it } == a.s4 }.map { Herd(it).text }.toSet(); assertEquals(setOf(given.text, o.herd.text), same); assertFalse(o.wins(given)); assertTrue(o.wins(o.herd)); assertEquals(o.herd.text, o.fitting.single().text) }
        assertTrue("$seen", seen.size > 12); assertEquals("4, 1, 1", Herds.twinOf(Herd.of(3, 3))!!.herd.text) }
    /** From a square to a leaf there is always a real shape, and three times as wide is always nine times the ground. */
    @Test fun morphs() { for (i in 0..100) { val ps = Morph.at(i / 100.0); assertTrue(simple(ps)); assertEquals(9.0, area(ps.map { it * 3.0 }) / area(ps), 1e-9) }; assertEquals(1.0, area(Morph.at(0.0)), 0.02); assertEquals(area(Flat.LEAF), area(Morph.at(1.0)), area(Flat.LEAF) * 0.03) }
    /** What a miss says is short or left over is so, and only the herd that was ordered leaves nothing. */
    @Test fun makingAHerd() { val rng = Random(8); repeat(4000) { i -> val o = Herds.make(1 + i % 6, rng); val h = if (i % 7 == 0) o.herd else Herd(List(1 + rng.nextInt(6)) { o.sizes.random(rng) }.sortedDescending()); val m = Made(o, h); assertEquals(o.wins(h), m.wins); if (i % 7 == 0) assertTrue(m.wins)
            if (m.wins) assertEquals("only one herd fits", o.herd.text, h.text); val all = m.clay.zip(h.halves).sumOf { (f, x) -> f * Herd.clay(x, o.straw) }; if (o.clues.bags) assertEquals(minOf(o.needs.b8, h.needs(o.straw).b8).toDouble(), all, 1e-6)
            if (m.wins) assertTrue(m.clay.all { it == 1.0 } && m.sheet.all { it } && m.garland.all { it }); assertTrue(m.says, m.says.length < 90); if (!m.wins) { if (!o.clues.bags) assertFalse(m.says, "lay" in m.says); if (!o.clues.sheets) assertFalse(m.says, "old" in m.says) }; if (!m.wins) assertFalse(m.says, m.says.startsWith("Nothing")); assertFalse(m.says, Regex("'1 (bag|sheet|garland)s|\\D1 (bag|sheet|garland)' of (clay|gold) are").containsMatchIn(m.says)) }
        var f = 0.0; while (f < 1) { assertTrue(filled(f + 0.01) > filled(f)); f += 0.01 } }
    /** A blade goes straight in: a stroke along one side of a face parts the other side. */
    @Test fun knives() { val see = Look3(-32.0, 27.0, androidx.compose.ui.geometry.Offset(300f, 500f), 200f); fun go(ax: Double, ay: Double, az: Double, bx: Double, by: Double, bz: Double) = knife(see, (see.at(ax, ay, az) + see.at(bx, by, bz)) / 2f, see.at(bx, by, bz) - see.at(ax, ay, az), 1.0, 40f)
        assertEquals(0, go(0.0, -0.5, 0.9, 0.0, -0.5, 0.1)); assertEquals(2, go(-0.4, -0.5, 0.5, 0.4, -0.5, 0.5)); assertEquals(1, go(-0.5, 0.0, 0.9, -0.5, 0.0, 0.1)); assertEquals(2, go(-0.5, -0.4, 0.5, -0.5, 0.4, 0.5)); assertEquals(1, go(-0.4, 0.0, 1.0, 0.4, 0.0, 1.0)); assertEquals(0, go(0.0, -0.4, 1.0, 0.0, 0.4, 1.0)); assertNull(go(0.0, -0.5, 0.52, 0.0, -0.5, 0.5)) }
    @Test fun netsInAFish() { var before = 1.0; for (n in listOf(10, 20, 40, 80)) { val f = Netted(n); if (n == 10) assertFalse("${f.cells.size}", f.cells.size in listOf(3, 6, 9, 27)); assertTrue(f.cells.size > 8); assertTrue(f.bare in 0.0..before); assertTrue("$n: ${f.bare}", f.bare < before * 0.72); before = f.bare }; assertTrue(before < 0.1); assertTrue(org.navgurukul.geometry.core.geo.simple(Flat.FISH))
        for (i in 0..2) assertTrue("each stands on its own", Why.may(emptyList(), i)); assertFalse(Why.may(emptyList(), 3)); assertFalse(Why.may(listOf(0, 1), 3)); assertFalse(Why.may(listOf(0, 1), 1)); assertTrue(Why.may(listOf(0, 2, 1), 3)) }
    @Test fun drawnShapes() { fun ring(n: Int, r: (Double) -> Double) = List(n) { val a = 2 * PI * it / n; P(200 + r(a) * cos(a), 200 + r(a) * sin(a)) }
        val round = Plot35.of(ring(80) { 90.0 }, 400.0)!!; assertTrue(Plot35(round, 20.0).wild < 1.03); val star = Plot35.of(ring(120) { 90 + 45 * cos(5 * it) }, 400.0)!!; assertTrue(Plot35(star, 20.0).wild > Plot35(round, 20.0).wild + 0.1)
        assertNull("a scribble is no garden", Plot35.of(List(40) { P(200 + 60 * cos(it * 2.4), 200 + 60 * sin(it * 1.7)) }, 400.0)); assertNull(Plot35.of(ring(20) { 9.0 }, 400.0)); assertNull(Plot35.of(emptyList(), 400.0))
        val past = ring(80) { 90.0 } + ring(80) { 96.0 }.take(6); assertNotNull("running past its own start is no fault", Plot35.of(past, 400.0)); assertTrue(simple(Plot35.of(past, 400.0)!!))
        for (k in listOf(2.0, 3.0, 4.0, 2.5)) { val p = Plot35(star, 17.0); assertEquals(p.thread * k, p.grown(k).thread, 1e-6); assertEquals(p.ground * k * k, p.grown(k).ground, 1e-6) } }

    // ---- questions

    private val world = World()
    @Test fun everyAnswerIsRightAndEveryTrapIsATrap() { val r = Random(1); var n = 0; val seen = HashMap<String, HashSet<String>>()
        for (f in Make.FAMILIES) repeat(3000) { val q = Make.of(f, r, world); n++; assertEquals(f, q.family); assertTrue(q.difficulty in 0.0..1.0); assertTrue(q.answer.isNotBlank()); assertTrue(q.stage in 1..4); assertTrue(q.hints.size >= 2)
            assertTrue("${q.text}: ${q.bugAnswers}", q.bugAnswers.values.none { it == q.answer }); assertTrue(Bug.ALL.containsAll(q.bugAnswers.keys)); seen.getOrPut(f) { HashSet() } += q.bugAnswers.keys
            assertTrue("long: ${q.text}", q.text.length <= 190); assertFalse(q.text, ONE.containsMatchIn(q.text) || "#" in q.text); assertEquals(q.brief, 0, q.brief.count { it == '\'' } % 2)
            // With a hint open there are two sentences to read, and not a word more.
            for (h in q.hints) { assertTrue("${q.brief} $h", Regex("[.?!]( |$)").findAll("${q.brief} $h").count() <= 2 && (q.brief + h).length <= 150); assertEquals(h, 0, h.count { it == '\'' } % 2) }; assertFalse(q.text, "1 times" in q.text || "  " in q.text || "''" in q.text); assertEquals("quotes in ${q.text}", 0, q.text.count { it == '\'' } % 2)
            // No hint gives the answer away.
            for (h in q.hints) assertFalse("${q.text} / $h / ${q.answer}", Regex("(?<![\\d½⅛⅜¼¾])${Regex.escape(q.answer)}(?![\\d½⅛⅜¼¾,])").containsMatchIn(h) && q !is WillItStand)
            // It can be typed, and read back, by parts.
            if (q !is BetterBuy) for ((t, s) in truthsOf(q).zip(q.answer.split(", "))) { assertEquals(true, isRight(s, t)); assertEquals(s, asWritten(s)) }
            // The truth again, in another way.
            when (q) { is HowMuchClay -> { assertEquals(q.m * q.k.toDouble() * q.k.toDouble() * q.k.toDouble(), q.truth.toDouble(), 1e-9); q.bugAnswers[Bug.SQUARE]?.let { assertEquals(num(q.m.r * q.k * q.k), it) }; q.bugAnswers[Bug.DOUBLE]?.let { assertEquals(num(q.m.r * q.k), it) }; if (q.k == 3.r) assertFalse(Bug.COUNT in q.bugAnswers); if (q.thing.box) assertFalse(Bug.BOXES in q.bugAnswers) }
                is HowMuchCover -> { assertEquals(q.s * q.k.toDouble() * q.k.toDouble(), q.truth.toDouble(), 1e-9); if (q.k == 2.r) assertFalse("twice 2 is right for a cover", Bug.COUNT in q.bugAnswers) }
                is ThreeAtOnce -> if (Bug.COUNT in q.bugAnswers) assertEquals(q.by { q.k * (it + 1).r }, q.bugAnswers[Bug.COUNT])
                else -> Unit }
            when (q) { is HowMuchClay, is HowMuchCover -> Unit
                is ThreeAtOnce -> { val m = q.truths; val k = q.k; assertEquals(q.g.r * k, m[q.order.indexOf(0)]); assertEquals(q.s.r * k * k, m[q.order.indexOf(1)]); assertEquals(q.m.r * k * k * k, m[q.order.indexOf(2)]); assertEquals(q.answer, m.joinToString(", ") { num(it) }) }
                is HowMuchTaller -> assertEquals(q.n, if (q.clay) q.k * q.k * q.k else q.k * q.k)
                is WillItStand -> when (q.ask) { WillItStand.Ask35.LOAD -> assertEquals(q.p * q.k, q.truth); WillItStand.Ask35.TALLEST -> { assertEquals(q.h.r, q.p * q.truth); assertTrue(q.truth > 1.r) }; WillItStand.Ask35.LEGS -> assertEquals(q.p.toDouble() * Grow.load(q.k.toDouble(), 2.0), q.truth.toDouble(), 1e-9) }
                is WhichWays -> { assertTrue(q.up * q.long * q.wide > 1); assertFalse(q.up == q.long && q.long == q.wide); if (!q.item.up) assertEquals(1, q.up); if (!q.item.wide) assertEquals(1, q.wide) }
                is BetterBuy -> { val per = { w: Int, p: Int -> (if (q.flat) 1.0 else w.toDouble()) * w * w / p }; assertEquals(if (per(q.b, q.pb) > per(q.a, q.pa)) "${q.b} cm" else "${q.a} cm", q.answer); for ((b, n) in listOf(Bug.DOUBLE to 1, Bug.SQUARE to 2, Bug.CUBE to 3)) if (b in q.bugAnswers) { val e = Math.pow(q.b.toDouble() / q.a, n.toDouble()) - q.pb.toDouble() / q.pa; assertTrue("a tie is no reason to buy: ${q.text}", abs(e) > 1e-9); assertEquals(if (e > 0) "${q.b} cm" else "${q.a} cm", q.bugAnswers[b]) }
                    assertTrue("no near thing", abs(per(q.b, q.pb) / per(q.a, q.pa) - 1) > 0.12) } } }
        assertTrue(n > 20000); for ((f, b) in mapOf("how-much-clay" to setOf(Bug.DOUBLE, Bug.SQUARE, Bug.COUNT, Bug.BOXES), "how-much-cover" to setOf(Bug.DOUBLE, Bug.COUNT, Bug.BOXES), "three-at-once" to setOf(Bug.EDGE, Bug.SQUARE, Bug.DOUBLE, Bug.COUNT), "how-much-taller" to setOf(Bug.BACK), "will-it-stand" to setOf(Bug.STRONG), "which-ways" to setOf(Bug.CUBE), "better-buy" to setOf(Bug.DOUBLE, Bug.SQUARE, Bug.CUBE))) assertEquals(f, b, seen[f]) }

    private val ONE = Regex("(?<![\\d,/.])1 (sheets|tubes|spoons|tins|pots|boxes|rolls|drops|bags|cups|bowls|litres|drums|times|tiles)")
    @Test fun oneOfAThing() { assertEquals(listOf("box", "sheet", "kg", "g", "litre", "time"), listOf("boxes", "sheets", "kg", "g", "litres", "times").map { unitFor(it, 1.r) }); assertEquals("boxes", unitFor("boxes", 2.r)); for (s in Things.SOLID + Things.FLAT) { assertTrue(s.say, "'# ${s.unit}'" in s.say); assertFalse(ONE.containsMatchIn(s.sentence(1.r))) } }
    @Test fun whatWeSayAfterwardsFits() { val r = Random(5); for (f in Make.FAMILIES) repeat(1500) { val q = Make.of(f, r, world); for (g in q.bugAnswers.values + q.answer + "77") { val t = told(q, g, g == q.answer); assertTrue("$t (${t.length})", t.length <= 128); assertEquals(t, 0, t.count { it == '\'' } % 2); assertFalse(t, ONE.containsMatchIn(t))
            // The sums it shows are sums: so many bags on so many tiles.
            if (q is WillItStand && q.ask == WillItStand.Ask35.LEGS) { val (a, b) = Regex("([\\d,]+)(?: bags now stand)? on ([\\d,]+) tiles").find(t)!!.destructured; assertEquals(t, q.truth, rat(a.replace(",", "").toInt(), b.replace(",", "").toInt())) }
            if (q is WillItStand && q.ask == WillItStand.Ask35.LOAD && q.p != 1.r) assertTrue(t, "${num(q.p)} × ${num(q.k)} = " in t)
            // It says the truth in every case.
            when (q) { is HowMuchClay -> assertTrue(t, big(q.truth) in t); is HowMuchCover -> assertTrue(t, big(q.truth) in t); is HowMuchTaller, is WillItStand, is WhichWays -> assertTrue("$t / ${q.answer}", q.answer in t); else -> Unit } } } }

    @Test fun difficultyIsFound() { val r = Random(9); var off = 0.0; repeat(1200) { val want = it / 1199.0; off += abs(Make.near(r, want, world).difficulty - want) }; assertTrue("${off / 1200}", off / 1200 < 0.12)
        for (b in Bug.ALL) repeat(300) { val q = Make.without(b, r, world); assertTrue(b, b in q.bugAnswers) } }
    @Test fun everyLifeHasItsOwnThings() { for (l in Life.entries) { assertEquals("$l", 1, Things.SOLID.count { it.life == l }); assertEquals("$l", 1, Things.FLAT.count { it.life == l }) }; for (s in Things.SOLID + Things.FLAT) assertTrue(s.say, "'#" in s.say) }

    // ---- the herd

    /** Every herd there is, by brute force. */
    private fun all(sizes: List<Int>, garlands: Int): List<List<Int>> { val out = ArrayList<List<Int>>()
        fun go(i: Int, left: Int, now: List<Int>) { if (left == 0) out += now; for (j in i until sizes.size) if (sizes[j] <= left) go(j, left - sizes[j], now + sizes[j]) }
        go(0, garlands, emptyList()); return out }
    @Test fun theOrderInTheDesign() { val o = Herds.SURE; assertEquals("10", num(o.needs.garlands)); assertEquals("30", num(o.needs.sheets)); assertEquals("100", num(o.needs.bags)); val herds = all(listOf(10, 8, 6, 4, 2), 20); assertEquals(30, herds.size); assertEquals(1, herds.count { h -> h.sumOf { it * it } == 120 && h.sumOf { it * it * it } == 800 }); assertEquals("4, 3, 2, 1", o.fitting.single().text) }
    @Test fun ordersHaveOneHerdOnly() { val r = Random(2); var tried = 0
        for (level in 1..5) repeat(if (level < 4) 160 else 60) { val o = Herds.make(level, r); tried++; assertEquals(1, o.fitting.size); assertEquals(o.herd.text, o.fitting[0].text); assertTrue(o.wins(o.herd)); assertTrue(o.herd.halves.sum() <= 30); assertTrue(o.herd.halves.all { it in o.sizes })
            if (level >= 3) { val same = all(o.sizes.sortedDescending(), o.needs.g2).filter { h -> h.sumOf { it * it } == o.needs.s4 && h.sumOf { Herd.clay(it, o.straw) } == o.needs.b8 }; assertEquals(1, same.size); assertEquals(o.herd.halves, same[0]) }
            if (level == 1) { val same = o.sizes.flatMap { a -> o.sizes.filter { it <= a }.map { b -> listOf(a, b) } }.filter { h -> h.sumOf { it * it * it } == o.needs.b8 }; assertEquals(1, same.size) }
            for ((b, t) in o.bugs()) { assertFalse(b, t == o.herd.text); assertTrue(b in Bug.ALL) }
            for (n in Herds.nudges(o)) assertFalse(n, o.herd.text in n) }
        assertTrue(tried > 500) }
    /** "As many bags for each sheet as it is tall", and hollow ones take 1. */
    @Test fun bagsForEachSheet() { for (h in listOf(2, 3, 4, 5, 6, 8, 10)) { assertEquals(rat(h, 2), rat(Herd.clay(h, false), 8) / rat(h * h, 4)); if (h > 6) assertEquals(1.r, rat(Herd.clay(h, true), 8) / rat(h * h, 4)) } }
    @Test fun nudgesAreTrue() { val r = Random(8); repeat(400) { val o = Herds.make(1 + r.nextInt(6), r); for (n in Herds.nudges(o)) { Regex("The biggest in .* is '(.*)'").find(n)?.let { m -> assertEquals(n, num(rat(o.herd.halves.max(), 2)), m.groupValues[1]) }; if (o.not != null && "not" in n) assertTrue(o.herd.halves.max() != o.not!!.halves.max()); Regex("taller than (\\d)").find(n)?.let { m -> assertTrue("${o.herd.text}: $n", o.herd.halves.max() > 2 * m.groupValues[1].toInt()) }; Regex("One of size (\\S+) takes (\\S+) bags: too many").find(n)?.let { m -> assertTrue(isRight(m.groupValues[2], o.needs.bags) == false) } } } }
    @Test fun typedNumbers() { assertEquals(true, isRight("8,000", 8000.r)); assertEquals(true, isRight("7.5", rat(15, 2))); assertEquals(true, isRight("7½", rat(15, 2))); assertEquals(true, isRight("15/2", rat(15, 2))); assertNull(isRight("", 4.r)); assertNull(isRight(".", 4.r)); assertEquals(false, isRight("5", 4.r)); assertEquals("7½", asWritten("7.5")); assertEquals("8000", asWritten("8,000")) }
}
