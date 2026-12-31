package org.navgurukul.geometry.g34

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.Solid
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.core.learn.World
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.random.Random

class LogicTest {
    private fun close(want: Double, got: Double, off: Double = 1e-6, say: String = "") = assertTrue("$say: wanted $want, got $got", abs(want - got) <= off * max(1.0, abs(want)))

    /** Six rooms of a box, for any bead: they fill it, and each colour is a third of it, wherever the bead is. */
    @Test fun everyColourIsAThirdOfTheBox() { val rng = Random(1)
        repeat(20_000) { val w = rng.nextInt(1, 13); val d = rng.nextInt(1, 13); val h = rng.nextInt(1, 13); val r = Rooms(w, d, h, rng.nextDouble() * w, rng.nextDouble() * d, rng.nextDouble() * h)
            for ((a, b) in r.each) close(r.all / 3.0, a + b); close(r.all.toDouble(), r.each.sumOf { it.first + it.second }) }
        // By another road: a room is a tent on its wall, six times the box of three edges is a leaning box.
        repeat(300) { val r = Rooms(6, 4, 3, rng.nextInt(1, 6).toDouble(), rng.nextInt(1, 4).toDouble(), rng.nextInt(1, 3).toDouble()); val c = corners(6.0, 4.0, 3.0); val t = V3(r.x, r.y, r.z)
            val sizes = WALLS.map { w -> val p = w.map { c[it] }; abs(((p[1] - p[0]) cross (p[3] - p[0])) dot (t - p[0])) / 3 }; val said = r.each.flatMap { listOf(it.first, it.second) }; for (i in 0..5) close(said[i], sizes[i], 1e-9, "room $i") } }

    /** Fillings and skins against the core's own solids. */
    @Test fun bodiesAgreeWithTheCore() { val rng = Random(2)
        repeat(300) { val a = rng.nextInt(2, 9); val b = rng.nextInt(2, 9); val h = rng.nextInt(2, 13)
            assertEquals(Solid.box(a, b, h).volume, Body(Sort.BOX, a, b, h).filling); assertEquals(Solid.box(a, b, h).surface, Body(Sort.BOX, a, b, h).skin)
            assertEquals(Solid.cylinder(a, h).volume, Body(Sort.CAN, a, h = h).filling); assertEquals(Solid.cylinder(a, h).surface, Body(Sort.CAN, a, h = h).skin)
            assertEquals(Solid.sphere(a).volume, Body(Sort.BALL, a).filling); assertEquals(Solid.sphere(a).surface, Body(Sort.BALL, a).skin); assertEquals(Body(Sort.BALL, a).filling, Body(Sort.BOWL, a).filling * 2) }
        for ((half, up, s) in listOf(Triple(3, 4, 5), Triple(5, 12, 13), Triple(8, 15, 17))) { assertEquals(Solid.cone(half, up).volume, Body(Sort.CONE, half, h = up, slope = s).filling); assertEquals(Solid.cone(half, up).surface, Body(Sort.CONE, half, h = up, slope = s).skin)
            val t = Body(Sort.TENT, 2 * half, h = up, slope = s); val c = corners(2.0 * half, 2.0 * half, 1.0).take(4).map { P(it.x, it.y) }; assertEquals(Solid.pyramid(c, V3(half.toDouble(), half.toDouble(), up.toDouble())).volume, t.filling); close(Solid.pyramid(c, V3(half.toDouble(), half.toDouble(), up.toDouble())).surface.toDouble(), t.skin.toDouble()) }
        for (o in Outline.ALL) assertEquals(0, twice(o) % 2) }

    @Test fun waterInATippedVessel() { val can = Vessel(Sort.CAN, 5, 5); val cone = Vessel(Sort.CONE, 5, 5); val bowl = Vessel(Sort.BOWL, 5, 5)
        close(125 * PI, can.full); close(125 * PI / 3, cone.full); close(250 * PI / 3, bowl.full); close(can.full, 3 * cone.full); close(bowl.full, 2 * cone.full)
        assertTrue(can.dry in 70.0..90.0); close(45.0, cone.dry, 0.05); assertTrue(bowl.dry in 70.0..90.0)
        for (d in 1..89) { val z = 5 * (1 - kotlin.math.sin(d * PI / 180)); close(PI * z * z * (15 - z) / 3, bowl.keeps(d.toDouble()), 0.02, "bowl at $d") }
        // A can as wide as it is tall, tipped until the water just reaches the far edge of the floor, is half full.
        close(Vessel(Sort.CAN, 5, 10).full / 2, Vessel(Sort.CAN, 5, 10).keeps(45.0), 0.01)
        for (v in listOf(can, cone, bowl)) { var last = v.full; for (d in 0..90) { val k = v.keeps(d.toDouble()); assertTrue("${v.sort} fills while tipping at $d", k <= last + 0.02 * v.full); last = k }
            for (d in 0..40 step 5) for (part in listOf(0.2, 0.5, 0.9)) { val q = part * v.keeps(d.toDouble()); close(q, v.under(d.toDouble(), v.surface(d.toDouble(), q)), 0.03, "${v.sort} level at $d") }; for (part in 1..9) close(part * v.full / 10, v.upTo(v.level(part * v.full / 10)), 1e-3) } }

    @Test fun aSheetRolledTwoWays() { close(954.93, rolled(20.0, 30.0), 1e-4); close(1432.39, rolled(30.0, 20.0), 1e-4); val rng = Random(3)
        // One sheet: the wider roll always holds more, as many times more as its rim is longer.
        repeat(5000) { val a = 1 + rng.nextDouble() * 50; val b = a + 0.1 + rng.nextDouble() * 50; assertTrue(rolled(b, a) > rolled(a, b)); close(b / a, rolled(b, a) / rolled(a, b)); close(a * b * rollReach(b) / 2, rolled(b, a)) } }

    @Test fun halfABallIsACanLessACone() { for (r in 1..12) { for (z in 0..100) { val t = r * z / 100.0; val round = PI * domeReach(r.toDouble(), t).let { it * it }; val ring = PI * (r * r - t * t); close(ring, round) }
        assertEquals(Body(Sort.BOWL, r).filling, Body(Sort.CAN, r, h = r).filling - Body(Sort.CONE, r, h = r).filling); assertEquals(Body(Sort.BALL, r).skin * r / 3, Body(Sort.BALL, r).filling) } }

    @Test fun problemsAreFairAndWrongRulesTellApart() { val rng = Random(4); val seen = HashMap<String, Int>(); val bugs = HashSet<String>(); val kinds = HashSet<String>()
        repeat(6000) { n -> val f = Make.ALL[n % Make.ALL.size]; val q = Make.one(f, rng, World()); assertEquals(f, q.family); assertTrue("${q.difficulty}", q.difficulty in 0.1..0.85); seen.merge(f, 1, Int::plus); bugs += q.bugAnswers.keys; val t = q.task
            kinds += when (t) { is Task.Fill -> "${t.body.sort} lying ${t.lying} down ${t.down} width ${t.width} hidden ${t.heightHidden}"; is Task.Wrap -> "wrap ${t.body.sort} ${t.ends} ${t.slopeHidden}"; is Task.Which -> "which ${t.covered} ${t.sheet != null} ${q.answer}"; is Task.Deep -> "deep ${t.from.sort} ${t.sunk}"; is Task.Joined -> "joined ${t.mix} ${t.heightHidden}" }
            if (q.truth != null) { val truth = q.truth; assertEquals(truth.show(), q.answer); assertEquals(Q.Said.RIGHT, q.read(q.answer).first); assertTrue(truth.toDouble() > 0)
                for ((bug, wrong) in q.bugAnswers) { val v = Exact.parse(wrong)!!.toDouble(); assertTrue("$f $bug $wrong too near ${q.answer}", abs(v - truth.toDouble()) > 0.03 * max(v, truth.toDouble())); val (said, given) = q.read(wrong); assertEquals("$bug $wrong for ${q.answer}", Q.Said.OFF, said); assertEquals(bug, q.bug(given)) }
                // 3.14 and 22/7, and numbers rounded to one place, are never marked wrong.
                if (truth.hasPi) for (p in listOf(3.14, 22 / 7.0, 3.1416)) { val typed = tidy(truth.toDouble() / PI * p, 1); assertEquals("$typed for ${q.answer}", Q.Said.RIGHT, q.read(typed).first) }
                assertEquals(Q.Said.UNREAD, q.read("/").first); assertEquals(Q.Said.OFF, q.read("1").first.let { if (q.answer == "1") Q.Said.OFF else it }) }
            else { t as Task.Which; val l = if (t.sheet != null) t.rolls(0).let { (rim, tall) -> rolled(rim.toDouble(), tall.toDouble()) } else t.left.filling.toDouble(); val r = if (t.sheet != null) t.rolls(1).let { (rim, tall) -> rolled(rim.toDouble(), tall.toDouble()) } else t.right.filling.toDouble()
                assertEquals(if (abs(l - r) < 1e-6) Make.SAME else if (l > r) Make.LEFT else Make.RIGHT, q.answer); if (q.answer != Make.SAME) assertTrue(max(l, r) > 1.2 * minOf(l, r)) }
            if (t is Task.Deep) { val top = t.had + q.truth!!.toDouble(); assertTrue(top <= t.pot.h); if (t.sunk) assertTrue("sticks out", t.from.tall <= top + 1e-9) }
            q.kinder?.let { k -> assertEquals(k.answer, q.answer); assertTrue(k.difficulty < q.difficulty) } }
        assertEquals(Bug.ALL.toSet(), bugs); assertTrue("$kinds", kinds.size > 45)
        for (f in Make.ALL) assertEquals(f, Make.sure(f).family) }

    @Test fun rowsOfTheTableOfWrongIdeas() { val t = Make.sure(Make.POINT); assertEquals("48", t.answer); assertEquals(mapOf(Bug.HALF to "72", Bug.NO to "144", Bug.SLANT to "60", Bug.SKIN to "96", Bug.ADDS to "16"), t.bugAnswers)
        val can = Body(Sort.CAN, 3, h = 4); assertEquals("36π", can.filling.show()); assertEquals("144π", can.doubled().filling.show()) }

    @Test fun difficultyFollowsTheWish() { val rng = Random(5); var off = 0.0; val n = 1500; repeat(n) { val want = rng.nextDouble(); off += abs(Make.near(rng, want, World()).difficulty - want) }; assertTrue("${off / n}", off / n < 0.18) }
    @Test fun theTallerOneIsMostlyNotTheBigger() { val rng = Random(6); var tall = 0; var same = 0; val n = 900; repeat(n) { val q = Make.one(Make.WHICH, rng, World()); if (q.answer == q.bugAnswers[Bug.TALL]) tall++; if (q.answer == Make.SAME) same++ }; println("which-holds: taller wins $tall, same $same of $n"); assertTrue("$tall", tall < n * 0.42); assertTrue("$same", same in n / 12..n / 2) }

    @Test fun theCheckedClock() { val c = Clock.SURE; assertEquals(listOf(listOf(36, 12, 36, 72), listOf(24, 12, 36), listOf(36, 12, 36, 18), listOf(36, 36, 24)), c.rows.map { r -> r.map { it.holds } }); assertEquals(listOf(listOf(listOf(2, 2, 2, 1))), c.winners())
        assertTrue(listOf(listOf(1, 1, 1, 1)) in c.winners(Bug.NO)); assertTrue(listOf(listOf(0, 0, 0, 0)) in c.winners(Bug.HALF)); assertNotEquals(c.winners(), c.winners(Bug.NO))
        val p = c.pour(listOf(listOf(3, 2, 2, 1))); assertEquals(108, p.stuck!!.got); assertEquals(0, p.stuck!!.row); assertEquals(3, p.stuck!!.pot) }

    @Test fun clocksHaveExactlyOneWayAndNoWrongRuleFindsIt() { val rng = Random(7)
        for (level in 1..5) { val luck = ArrayList<Double>(); var spare = 0
            repeat(40) { val c = Clock.make(level, rng); if (c.level != level) { spare++; return@repeat }; val w = c.winners(); assertEquals(1, w.size); assertTrue(c.pour(w[0]).rings); luck += Clock.luck(c)
                // By hand: follow the water with fractions, not thirds.
                for (plan in c.plans.shuffled(rng).take(12)) if (plan.size == 1) { var q = c.amounts[0] / 3.0; val ok = plan[0].indices.all { r -> val cap = c.rows[r][plan[0][r]].thirds / 3.0; (q >= cap - 1e-9).also { if (it) q = cap } } && abs(q - c.amounts[0] / 3.0) < 1e-9; assertEquals(ok, c.pour(plan).rings) }
                if (level > 1) for (b in listOf(Bug.NO, Bug.HALF)) assertTrue(w[0] !in c.winners(b))
                for (r in c.rows) for (p in r) { assertTrue("$p", p.thirds % 3 == 0 && p.wide <= 12 && p.tall <= 12) }
                assertTrue("too many pots to read on a small phone", c.rows.sumOf { it.size } <= 14); if (level == 4) assertTrue("both wrong rules have a way of their own", listOf(Bug.NO, Bug.HALF).all { c.winners(it).isNotEmpty() }) }
            println("level $level: luck ${"%.3f".format(luck.average())}, spare clocks $spare"); assertTrue("spare $spare at $level", spare < 6); assertTrue(luck.average() < 0.10) } }

    /** On level 4 a cone may show only its slope, but never to someone who cannot find the upright from it. */
    @Test fun slopesOnlyForThoseWhoKnowTheTriangleRule() { val rng = Random(13); var some = 0; repeat(40) { if (Clock.make(4, rng).rows.flatten().any { it.slope > 0 }) some++; assertTrue(Clock.make(4, rng, slopes = false).rows.flatten().none { it.slope > 0 }) }; println("slopes on $some of 40 clocks"); assertTrue("$some", some > 12) }
    /** A new clock is there at once: few tries, each of them cheap. */
    @Test fun clocksAreMadeQuickly() { val rng = Random(14); for (level in 1..5) { var tries = 0; val n = 60; val from = System.nanoTime(); repeat(n) { do tries++ while (Clock.attempt(level, rng) == null) }; val ms = (System.nanoTime() - from) / 1e6 / n; println("level $level: ${tries / n} tries, ${"%.1f".format(ms)} ms a clock"); assertTrue("level $level: ${tries / n} tries", tries / n < 600) } }

    /** Every tent the maker asks for can be built with whole walls from 2 to 10. */
    @Test fun everyTentAskedForCanBeBuilt() { for (goal in listOf(20, 28, 32, 40, 50, 60)) assertTrue("$goal", (2..10).any { w -> (2..10).any { d -> (2..10).any { h -> w * d * h == 3 * goal } } })
        // The sheet of 600 square cm: only one whole rim gives twice the first roll.
        assertEquals(listOf(40), (20..60 step 5).filter { abs(rolled(it.toDouble(), 600.0 / it) - 2 * rolled(20.0, 30.0)) < 1e-6 }) }

    @Test fun drawnFloors() { val square = listOf(P(0.0, 0.0), P(4.0, 0.0), P(4.0, 3.0), P(0.0, 3.0)); assertTrue(!crosses(square)); assertTrue(crosses(listOf(P(0.0, 0.0), P(4.0, 3.0), P(4.0, 0.0), P(0.0, 3.0)))); middle(square).let { close(2.0, it.x); close(1.5, it.y) }; close(14.0, rim(square))
        // A straight solid, a point, and all that lies between: cut the pinched one into thin cards.
        val rng = Random(8); repeat(200) { val f = 5 + rng.nextDouble() * 40; val h = 1 + rng.nextDouble() * 7; val k = rng.nextDouble(); val cards = 2000; val sum = (0 until cards).sumOf { i -> val t = (i + 0.5) / cards; val e = 1 - (1 - k) * t; f * e * e * h / cards }; close(sum, pinched(f, h, k), 1e-5) }; close(12.0, pinched(12.0, 1.0, 1.0)); close(4.0, pinched(12.0, 1.0, 0.0))
        for (o in Outline.ALL) assertTrue(!crosses(o)) }

    /** A drawn floor is made neat only when it was meant to be a neat figure; else it stays as it was drawn. */
    @Test fun floorsStayAsDrawn() { fun ring(n: Int, r: (Double) -> Double) = List(n + 1) { val a = it * 2 * PI / n; P(5 + r(a) * kotlin.math.cos(a), 5 + r(a) * kotlin.math.sin(a)) }
        fun path(vararg c: P, n: Int = 30) = c.toList().zipWithNext().flatMap { (a, b) -> List(n) { P(a.x + (b.x - a.x) * it / n, a.y + (b.y - a.y) * it / n) } } + c.last()
        fun read(ink: List<P>) = floorOf(org.navgurukul.geometry.core.geo.read(listOf(ink)), ink)
        val wavy = ring(80) { 3 * (1 + 0.2 * kotlin.math.sin(3 * it)) }; val g = read(wavy); assertEquals(null, g.flaw); val reach = g.outline.map { kotlin.math.hypot(it.x, it.y) }; assertTrue("the three bumps are gone: ${reach.max() / reach.min()}", reach.max() / reach.min() > 1.35)
        val area = abs(twiceSigned(g.outline)) / 2; close(Math.rint(area), area, 1e-9); assertTrue("$area", abs(area - 28.8) < 1.5)
        val box = read(path(P(2.0, 2.0), P(7.0, 2.05), P(7.1, 6.0), P(2.0, 5.95), P(2.02, 2.1))); assertEquals(4, box.outline.size); close(20.0, abs(twiceSigned(box.outline)) / 2)
        val round = read(ring(80) { 3.0 }); assertEquals(null, round.flaw); assertTrue(round.outline.map { kotlin.math.hypot(it.x, it.y) }.let { it.max() / it.min() < 1.03 })
        assertEquals(Flaw.OPEN, read(path(P(1.0, 1.0), P(6.0, 1.0), P(6.0, 6.0))).flaw); assertEquals(Flaw.SMALL, read(ring(40) { 0.6 }).flaw); assertEquals(Flaw.CROSSED, read(path(P(2.0, 2.0), P(8.0, 7.0), P(8.0, 2.0), P(2.0, 7.0), P(2.0, 2.1))).flaw)
        // An end that runs on past the beginning is cut off.
        assertEquals(null, read(wavy + wavy.drop(1).take(6)).flaw) }

    /** The water in the tipped box, counted from its flat pieces, is a sixth of the box, and never more than before while it tips. */
    @Test fun aTippedBoxKeepsASixth() { val rng = Random(9)
        fun size(b: Tipped, t: Double): Double { val faces = b.water(t).let { if (t == 0.0) it.dropLast(1) else it }; val m = faces.flatten().reduce(V3::plus) / faces.sumOf { it.size }.toDouble(); return faces.sumOf { f -> (1 until f.size - 1).sumOf { i -> abs(((f[i] - f[0]) cross (f[i + 1] - f[0])) dot (m - f[0])) / 6 } } }
        repeat(60) { val b = Tipped.any(rng); val all = (b.a * b.b * b.c).toDouble(); close(all, size(b, 0.0), 1e-6, "full"); close(all / 6, size(b, 1.0), 1e-6, "tipped"); close(all / 6, b.left.toDouble()); assertEquals(b.left.show(), Exact.of((all / 6).toInt()).show()); var last = all + 1e-6; for (i in 0..20) { val now = size(b, i / 20.0); assertTrue("$i", now <= last + 1e-6); last = now }
            assertEquals(Q.Said.RIGHT, b.q.read(b.q.answer).first); for ((bug, w) in b.q.bugAnswers) { assertEquals(Q.Said.OFF, b.q.read(w).first); assertEquals(bug, b.q.bug(w)) } } }

    /** The two sentences about a ball in its tin, for every ball. */
    @Test fun aBallInItsTin() { for (r in 1..40) { val t = Snug(r); assertEquals(t.label, t.skin); assertEquals(t.round * 3, Body(Sort.CAN, r, h = 2 * r).filling); assertEquals(Q.Said.RIGHT, t.second.read(t.round.show()).first) }
        // The ball's skin and the whole tin are other numbers than the water round it, and nobody is blamed for a wrong idea that does not give them.
        for (r in listOf(3, 4, 5, 9)) { val t = Snug(r); for (w in listOf(t.skin, Body(Sort.CAN, r, h = 2 * r).filling, Body(Sort.BALL, r).filling)) { val (said, given) = t.second.read(w.show()); assertEquals("$r", Q.Said.OFF, said); assertEquals(null, t.second.bug(given)) } } }

    /** How high the water is drawn in a pot is how high that much water stands. */
    @Test fun waterInAPot() { for (part in 0..20) { val q = part / 20.0
            for (p in listOf(Pot(Sort.CAN, 3, 4), Pot(Sort.BOX, 2, 4, 3))) close(q, p.stand(q)); close(q, Pot(Sort.CONE, 3, 4, down = true).stand(q).let { it * it * it }); close(q, 1 - (1 - Pot(Sort.TENT, 3, 4).stand(q)).let { it * it * it })
            close(q, Vessel(Sort.BOWL, 3, 3).let { it.upTo(3 * Pot(Sort.BOWL, 3, 3).stand(q)) / it.full }, 1e-5); val z = 6 * Pot(Sort.BALL, 3, 6).stand(q); close(q, PI * z * z * (9 - z) / 3 / (36 * PI), 1e-5) } }

    /** Hanging a clock by hand: a tap always turns a pot that does not fit into one that does, or the other way. */
    @Test fun clocksHungByHand() { val rng = Random(10)
        repeat(200) { var c = Clock.draft(rng); val q = c.amounts.sum(); assertTrue(c.rows.map { it.size } == listOf(4, 3, 4)); for (r in c.rows.indices) { val i = c.rows[r].indices.random(rng); val was = c.rows[r][i].thirds == q; val next = c.swapped(r, i, rng); assertNotEquals(was, next.rows[r][i].thirds == q); for (s in c.rows.indices) for (j in c.rows[s].indices) if (s != r || j != i) assertEquals(c.rows[s][j], next.rows[s][j]); c = next }
            // One way rings exactly when one way goes through pots that all fit.
            assertEquals(c.ways.count { w -> w.indices.all { c.rows[it][w[it]].thirds == q } }, c.winners().size) } }

    /** What a pour reports is true: which held more, and what the wrong ideas would have said. */
    @Test fun whatAPourTells() { val rng = Random(11)
        repeat(60) { val c = Clock.make(1 + it % 5, rng); for (plan in c.plans.shuffled(rng).take(10)) { val w = Weigh(c, plan); val right = c.pour(plan).rings; if (right) assertEquals(Make.SAME, w.q.answer) else assertNotEquals(w.given, w.q.answer); assertEquals(if (w.water == w.pot.thirds) Make.SAME else if (w.water > w.pot.thirds) Make.LEFT else Make.RIGHT, w.q.answer)
            for ((bug, says) in w.q.bugAnswers) { assertTrue(w.pot.sort.pointed); assertEquals(if (w.water == w.pot.by(bug)) Make.SAME else if (w.water > w.pot.by(bug)) Make.LEFT else Make.RIGHT, says) } } } }

    /** Every reason given after a wrong tap is true of the two vessels, and every reason is at most two lines long. */
    @Test fun reasonsAreTrue() { val rng = Random(12); val heard = HashSet<String>()
        repeat(3000) { val q = Make.one(Make.ALL[it % Make.ALL.size], rng, World()); val t = q.task
            val given = if (t is Task.Which) listOf(Make.LEFT, Make.RIGHT, Make.SAME).filter { g -> g != q.answer } else q.bugAnswers.values.toList()
            for (g in given + q.answer) { val say = t.why(q, g, g == q.answer); assertTrue("${say.length}: $say", say.replace("'", "").length <= 82)
                if (t is Task.Which && t.sheet == null) { val tall = if (t.left.h > t.right.h) t.left else t.right; val low = if (tall === t.left) t.right else t.left; val one = if (g == Make.LEFT) t.left else t.right
                    if ("smaller floor" in say) { heard += "floor"; assertTrue(tall.h > low.h && tall.floor.toDouble() < low.floor.toDouble()); if ("less" in say) assertTrue(one === tall) }
                    if ("third" in say) { heard += "third"; assertTrue(one.sort.pointed) }; if ("just as much" in say) assertEquals(Make.SAME, q.answer) } } }
        assertEquals(setOf("floor", "third"), heard) }
}
