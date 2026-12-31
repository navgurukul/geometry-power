package org.navgurukul.geometry.g22

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.area
import org.navgurukul.geometry.core.geo.holds
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.World
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

class LogicTest {
    private val r = Random(22)
    private fun close(a: Double, b: Double, by: Double = 1e-6, say: String = "") = assertTrue("$say: $a, not $b", abs(a - b) <= by)

    @Test fun traysTouchAndAreSquare() { repeat(3000) { val a = r.nextDouble(1.0, 9.0); val b = r.nextDouble(1.0, 9.0); val c = r.nextDouble(abs(a - b) + 0.01, a + b); val t = Trio(a, b, c); close(t.l far t.k, a, 1e-5); close(t.k far t.r, b, 1e-5); close(t.l far t.r, c, 1e-5)
        for ((tray, w) in listOf(t.trayA to a, t.trayB to b, t.trayC to c)) { close(area(tray), w * w, 1e-3); close(tray[0] far tray[3], w, 1e-4); close(angle(tray[1], tray[0], tray[3]), 90.0, 1e-3) }
        close(t.deg, angle(t.l, t.k, t.r), 1e-3); close(Trio.across(a, b, t.deg), c, 1e-5)
        // The trays stand away from the gap: the middle of each lies on the other side from the third corner.
        if (t.deg in 5.0..170.0) for ((tray, off) in listOf(t.trayA to t.r, t.trayB to t.l, t.trayC to t.k)) assertFalse(holds(tray, (off + (tray[0] + tray[1]) / 2.0) / 2.0)) } }

    @Test fun pouringTellsTheTruth() { for ((a, b, c) in listOf(Triple(3.0, 4.0, 5.0), Triple(2.0, 3.0, 3.6), Triple(2.0, 4.0, 4.5), Triple(5.0, 12.0, 13.0))) { assertEquals(Pour.End.FULL, Pour(a, b, c).end); assertEquals(Pour.End.OVER, Pour(a, b, c - 0.2).end); assertEquals(Pour.End.BARE, Pour(a, b, c + 0.2).end) }
        close(Pour(3.0, 4.0, 4.0).spare, 9.0); close(Pour(3.0, 4.0, 6.0).strip, 11 / 6.0); close(Pour(3.0, 4.0, 7.0).spare, -24.0)
        // The puddle round three sides, two of its corners rounded, covers just what ran over.
        repeat(500) { val c = r.nextDouble(1.0, 9.0); val over = r.nextDouble(0.01, 40.0); val f = Pour(1.0, 1.0, c).puddle(over); close(3 * c * f + PI * f * f / 2, over, 1e-6) }
        // Every pair and width the scenes use: one tenth is full, and the block fits there, as the scene says.
        for ((a, b) in listOf(3 to 4, 2 to 3, 2 to 4)) { val full = (10..(a + b) * 10).map { it / 10.0 }.filter { it >= lowest(a.toDouble(), b.toDouble()) && Pour(a.toDouble(), b.toDouble(), it).end == Pour.End.FULL }; assertEquals("$a and $b", 1, full.size); if (a != 2 || b != 4) assertTrue("$a and $b at ${full[0]}: ${Trio(a.toDouble(), b.toDouble(), full[0]).deg}", Trio(a.toDouble(), b.toDouble(), full[0]).let { Block.into(it.r, it.k, it.l, 0.5).fits }) } }

    @Test fun blockStopsWhereItTouches() { repeat(2000) { val deg = r.nextDouble(20.0, 160.0); val p = P(5, 0); val q = P.polar(5.0, deg); val s = r.nextDouble(0.3, 1.0); val b = Block.into(p, P.O, q, s); assertEquals(abs(deg - 90) < Block.FITS, b.fits); close(area(b.corners), s * s, 1e-6)
        // Nothing of it reaches over the other arm, and in a narrow corner one corner of it lies on that arm.
        for (c in b.corners) assertTrue("$deg: over the arm", (P.polar(1.0, deg) cross c) <= 1e-9); if (deg < 89) close(abs(P.polar(1.0, deg) cross b.corners[3]), 0.0, 1e-9, "$deg") } }

    @Test fun shuttersKeepTheLight() { repeat(200) { val a = r.nextDouble(1.0, 5.0); val b = r.nextDouble(1.0, 6.0); val s = Shutters(a, b); close(s.light, a * a + b * b); close(area(s.tilted), s.light, 1e-6); close(area(s.small) + area(s.big), s.light, 1e-6)
        // At the start and at the end no two cover each other, and all stay inside; on the way the free ones never run into another.
        fun over(t: List<Double>, fine: Int = 20): Boolean { val ps = (0..3).map { s.at(it, t.getOrElse(it) { 0.0 }) }; for (k in 0 until fine * fine) { val x = P(((k % fine) + 0.513) / fine * s.w, ((k / fine) + 0.487) / fine * s.w); val n = ps.count { holds(it, x) }; if (n > 1) return true }; return false }
        for (i in 0..10) { val t = i / 10.0; assertFalse("across", over(listOf(t, 0.0, 0.0))); assertFalse("along", over(listOf(1.0, t, 0.0))); assertFalse("up", over(listOf(1.0, 1.0, t))); assertFalse("up first", over(listOf(1.0, 0.0, t))); assertFalse("then along", over(listOf(1.0, t, 1.0))) }
        assertTrue("the first lies in the way", over(listOf(0.0, 1.0, 0.0), 150)); for (i in 0..3) for (p in s.at(i, 1.0)) assertTrue(p.x > -1e-9 && p.y > -1e-9 && p.x < s.w + 1e-9 && p.y < s.w + 1e-9)
        for (p in s.small + s.big) for (i in 0..3) assertFalse("a shutter over the light", holds(s.at(i, 1.0), p + ((if (p in s.small) s.small else s.big).reduce(P::plus) / 4.0 - p) * 0.01)) } }

    @Test fun ropes() { assertEquals(listOf(Triple(2, 5, 5), Triple(3, 4, 5), Triple(4, 4, 4)), Rope.shares(12).filter { Rope.closes(it.first, it.second, it.third) }); assertEquals(listOf(12, 24, 30, 36, 40), Rope.works(40).keys.toList())
        for (n in 6..40) for ((a, b, c) in Rope.shares(n)) for (o in listOf(Triple(a, b, c), Triple(b, c, a), Triple(c, a, b))) { val s = Rope.stand(o.first, o.second, o.third); val gaps = listOf(s[0] far s[1], s[1] far s[2], s[2] far s[0]); for ((g, m) in gaps.zip(listOf(o.first, o.second, o.third))) assertTrue("$o: a rope of $m cannot span $g", g <= m + 1e-6)
            if (Rope.closes(a, b, c)) { for ((g, m) in gaps.zip(listOf(o.first, o.second, o.third))) close(g, m.toDouble(), 1e-6); val widest = (0..2).maxOf { angle(s[(it + 1) % 3], s[it], s[(it + 2) % 3]) }; assertEquals(Rope.square(a, b, c), abs(widest - 90) < Block.FITS); assertEquals(Corner.of(a.toDouble(), b.toDouble(), c.toDouble()), if (abs(widest - 90) < 1e-6) Corner.SQUARE else if (widest < 90) Corner.NARROW else Corner.WIDE) } else assertTrue(gaps.count { g -> abs(g - listOf(o.first, o.second, o.third)[gaps.indexOf(g)]) < 1e-6 } >= 2) }
        // A strand is as long as it should be, also when it hangs in a bow.
        repeat(300) { val a = P(r.nextDouble(-3.0, 3.0), r.nextDouble(-3.0, 3.0)); val b = P(r.nextDouble(-3.0, 3.0), r.nextDouble(-3.0, 3.0)); val c = a far b; val long = c * r.nextDouble(1.01, 2.5); if (c > 0.3) { val st = strand(a, b, long, 60); close(st.first() far a, 0.0, 1e-4); close(st.last() far b, 0.0, 1e-4); close(st.zipWithNext { x, y -> x far y }.sum(), long, 0.02 * long) } } }

    @Test fun shell() { for (n in 1..17) { close(Shell.rib(n).len, sqrt(n.toDouble()), 1e-9); if (n < 17) { close(Shell.rib(n) far Shell.rib(n + 1), 1.0, 1e-9); close(angle(P.O, Shell.rib(n), Shell.rib(n + 1)), 90.0, 1e-6); close(Shell.edge(n, 90.0) far Shell.rib(n + 1), 0.0, 1e-9) } }
        assertEquals(351.0, Shell.turn(17), 0.5); assertTrue("an eighteenth fits after all", Shell.turn(18) > 360); assertEquals(listOf(4, 9, 16), (2..17).filter { isSquare(it) }); for (n in 2..17) assertEquals(sided(n), isSquare(n), !sided(n).contains('√')) }

    @Test fun hingesClickOnlyAtSquare() { repeat(1000) { val a = r.nextDouble(2.0, 9.0); val b = r.nextDouble(2.0, 12.0); val s = Hinged(a, b, r.nextDouble(-40.0, 200.0), 60.0); for (i in 0..2) { val c = s.clicks(i); if (c != null) { s.deg = c; close(s.corner(i), 90.0, 1e-6, "corner $i") } else for (d in 1..179) { s.deg = d.toDouble(); assertTrue("it does fit at the end of the longer one", s.corner(i) < 90) } } }
        val s = Hinged(6.0, 10.0, 0.0, 48.0); assertNull(s.clicks(2)); s.deg = s.clicks(1)!!; close(s.across, 8.0, 1e-9); s.deg = 90.0; close(s.across * s.across, 136.0, 1e-9); s.deg = 80.0; assertEquals(90.0, s.swing(97.0, 0), 0.0); assertEquals(60.0, s.swing(60.0, 0), 0.0) }

    @Test fun questionsAreRight() { val seen = HashMap<String, Int>(); val bugs = HashSet<String>(); repeat(12000) { i -> val w = World(mapOf(Life.entries.random(r) to 6.0)); val q = Make.one(r, w, Fam.ALL[i % Fam.ALL.size]); seen.merge(q.family, 1, Int::plus); bugs += q.bugAnswers.keys; assertTrue(q.difficulty in 0.0..1.0); assertTrue(q.answer !in q.bugAnswers.values)
            for (d in 1..4) assertTrue(q.say(d).isNotBlank()); for (g in q.bugAnswers.values + q.answer + q.choices.map { it.first }) { val t = q.told(g); assertFalse("$t", "NaN" in t || "null" in t) }; assertEquals(2, q.hints.size); assertTrue(q.hints.all { it.isNotBlank() })
            if (q.choices.isNotEmpty()) { assertTrue(q.choices.any { it.first == q.answer }); assertTrue(q.choices.map { it.first }.containsAll(q.bugAnswers.values)); assertEquals(q.choices.size, q.choices.map { it.first }.toSet().size) }
            when (q) { is ThirdLong -> { close(q.square, (q.a * q.a + q.b * q.b).toDouble()); assertEquals(q.answer, q.hear("${sqrt(q.square)}".take(7))); assertEquals(q.answer, q.hear("√${q.a * q.a + q.b * q.b}")) }
                is ThirdShort -> { close(q.square, (q.c * q.c - q.a * q.a).toDouble()); assertTrue(q.a < q.c); assertEquals(q.answer, q.hear("√${q.c * q.c - q.a * q.a}")) }
                is ThirdSquare -> { assertEquals("${q.missing}", q.answer); assertEquals(q.holds.first + q.holds.second, q.holds.third); assertEquals(q.answer, q.hear(q.answer)) }
                is NameRoot -> { assertEquals(q.answer, q.heard(q.answer)); if (q.form == NameRoot.Form.BETWEEN) { val n = q.answer.toInt(); assertTrue(n * n < q.n && (n + 1) * (n + 1) > q.n) }; if (q.form == NameRoot.Form.TENTH) { val v = q.answer.toDouble(); for (o in listOf(v - 0.1, v + 0.1)) assertTrue(abs(o - sqrt(q.n.toDouble())) >= abs(v - sqrt(q.n.toDouble()))) } }
                is CornerKind -> { val t = Trio.corner(q.a, q.b, q.c); when (q.answer) { Corner.NEVER -> assertTrue(q.a + q.b <= q.c); Corner.SQUARE -> close(t, 90.0, 1e-9); Corner.NARROW -> assertTrue(t < 86.5); else -> assertTrue(t > 93.5) } }
                is OffSquare -> { assertEquals(if (q.across < q.root) OffSquare.UNDER else OffSquare.OVER, q.answer); assertEquals(q.root * q.root, q.a * q.a + q.b * q.b); assertTrue(abs(q.across - q.root) > 0.03 * q.root) }
                is Roof -> close(q.square, (q.s * q.s - q.base * q.base / 4).toDouble()); is BoxThrough -> close(q.square, (q.l * q.l + q.w * q.w + q.h * q.h).toDouble()); is LightLeft -> { assertEquals(q.answer, "${q.light}"); close(Shutters(q.a.toDouble(), q.b.toDouble()).light, q.light.toDouble()) }; else -> Unit }
            // A wrong idea is only credited with what it really gives, and what cannot be read is never an answer.
            if (q is NumberQ) { for ((b, v) in q.bugAnswers) { assertEquals("$b in ${q.say(2)}", v, q.hear(v)); assertTrue("$b lands on the truth", abs(read(v)!! - sqrt(q.square)) > 0.05) }; assertNull(q.hear("")); assertNull(q.hear("√")); assertNotEquals(q.answer, q.hear("${sqrt(q.square) + 0.2}".take(7))) } }
        assertEquals(Fam.ALL.toSet(), seen.keys); assertEquals(Bug.ALL.toSet(), bugs) }
    /** 12 for √136 is a rounded truth, 16 is a wrong idea: the first is asked again, the second is an answer. */
    @Test fun closeIsAskedAgainAndWrongIsNot() { val q = ThirdLong(6, 10, null, "", false); for (t in listOf("12", "11.6")) { assertNotNull(t, q.again(t)); assertNotEquals(q.answer, q.hear(t)) }; for (t in listOf("√136", "11.66", "11.7", "16", "136", "68", "11", "13", "", "√")) assertNull(t, q.again(t))
        assertNull("the true number is whole, so only it will do", ThirdLong(5, 12, null, "", false).again("12.9")); assertNull(ThirdSquare(20, 45, false, true).again("66"))
        val b = NameRoot(30, NameRoot.Form.BETWEEN); for (t in listOf("5.48", "5.5", "5.477")) assertNotNull(t, b.again(t)); for (t in listOf("5", "6", "15", "4", "5.9")) assertNull(t, b.again(t)); assertEquals("6", b.heard("6")); assertEquals("5", b.heard("5"))
        val t = NameRoot(77, NameRoot.Form.TENTH); assertNotNull(t.again("9")); for (x in listOf("8.8", "8.77", "8.7", "38.5", "8", "10")) assertNull(x, t.again(x))
        repeat(8000) { i -> val n = Make.one(r, World(), Fam.ALL[i % 8]); if (n is NumberQ) { assertNull(n.again(n.answer)); for (v in n.bugAnswers.values) assertNull("${n.say(2)}: $v", n.again(v)); for (k in 1..40) if (n.again("$k") != null) assertTrue("${n.say(2)}: $k", abs(k - (if (n is NameRoot) sqrt(n.n.toDouble()) else sqrt(n.square))) <= 0.5) } } }
    /** What goes into the Rule Book is true, and no more than was done. */
    @Test fun keepsakesAreTrue() { val open = Rope.shares(12).filter { Rope.closes(it.first, it.second, it.third) }; assertEquals(listOf(Triple(3, 4, 5)), open.filter { Rope.square(it.first, it.second, it.third) }); for (o in open - Triple(3, 4, 5)) { assertEquals(Corner.NARROW, Corner.of(o.first.toDouble(), o.second.toDouble(), o.third.toDouble())); assertTrue("${o.first}, ${o.second}, ${o.third}" in Keep.rope().example) }
        for ((n, w) in Rope.works(40)) for (s in w) { val k = Keep.ropes(s.toList()); assertTrue(k.example, "rope of $n" in k.example); val (a, b, c) = Regex("(\\d+) \\+ (\\d+) = (\\d+)").find(k.example)!!.destructured; assertEquals(c.toInt(), a.toInt() + b.toInt()) }
        assertFalse("−" in Keep.game("", along = true, lean = false).symbols); assertTrue("−" in Keep.game("", along = false, lean = true).symbols); assertFalse("Along" in Keep.game("", along = false, lean = true).words) }
    @Test fun ribThree() { assertEquals("9", RibThree.answer); assertEquals(3.0, Shell.rib(9).len, 1e-9); assertEquals("6", RibThree.bugAnswers[Bug.HALF]); assertEquals(6 / 2.0, 3.0, 0.0); for (n in 1..18) close(Shell.turn(n), (1 until n).sumOf { kotlin.math.acos(sqrt(it / (it + 1.0))) * 180 / PI }, 1e-9) }
    @Test fun noWrongRuleLandsNearTheTruth() { for (b in 3..25) for (a in 1..b) { if (a >= 0.4 * b) { val t = sqrt((a * a + b * b).toDouble()); for ((bug, v) in Slip.long(a.toDouble(), b.toDouble())) assertTrue("$bug for $a, $b: $v, $t", abs(v - t) > 0.05 * t) }; if (a < b && a in (0.3 * b)..(0.95 * b)) { val t = sqrt((b * b - a * a).toDouble()); for ((bug, v) in Slip.short(b.toDouble(), a.toDouble())) assertTrue("$bug for $b, $a: $v, $t", abs(v - t) > 0.05 * t) } } }
    private operator fun ClosedFloatingPointRange<Double>.contains(i: Int) = i.toDouble() in this
    /** A story told in north and east is drawn as a map: east to the right, north up, and each leg as long as the words say. */
    @Test fun mapsLieAsTheStorySays() { val w = World(mapOf(Life.TRAVEL to 30.0)); var long = 0; var short = 0; repeat(3000) { val l = Make.long(r, w); if (l.map) { long++; val (turn, end, start) = l.onMap(); val say = l.text!!; assertTrue(say, "'b:${l.b} km' east, then 'a:${l.a} km' north" in say); val one = turn - start; val two = end - turn; close(one.x, l.b.toDouble()); close(one.y, 0.0); close(two.x, 0.0); close(two.y, l.a.toDouble()); close(start far end, sqrt(l.square)) }
        val s = Make.short(r, w); if (s.map) { short++; val (turn, start, end) = s.onMap(); assertTrue(s.text!!, "'a:${s.a} km' north, then east" in s.text!!); val one = turn - start; val two = end - turn; close(one.x, 0.0); close(one.y, s.a.toDouble()); assertTrue(two.x > 0); close(two.y, 0.0); close(two.len, sqrt(s.square)); close(start far end, s.c.toDouble()) } }; assertTrue("$long and $short", long > 100 && short > 100) }
    @Test fun repairsAskForTheirOwnWrongIdea() { for (b in Bug.ALL) repeat(300) { val q = Make.showing(r, World(), b); assertTrue("$b is not in ${q.bugAnswers} of ${q.say(2)}", b in q.bugAnswers) } }
    @Test fun wordsAreShort() { var most = ""; repeat(6000) { i -> val q = Make.one(r, World(mapOf(Life.entries.random(r) to 6.0)), Fam.ALL[i % 8]); for (s in listOf(q.say(1), q.say(3), q.told(q.answer)) + q.bugAnswers.values.map { q.told(it) }) if (bare(s) > bare(most)) most = s; for (d in 1..4) assertTrue(q.say(d), bare(q.say(d)) <= 80) }; println("LONGEST ${bare(most)}: $most"); assertTrue(most, bare(most) <= 100) }
    /** Letters that are really read: no quotes and no colour marks. */
    private fun bare(s: String) = s.replace(Regex("(?<![\\p{L}\\d])'(?:[abc]:)?"), "").replace("'", "").length

    @Test fun provingTasks() { repeat(500) { val q = Tasks.breads(r); val two = PI * (q.a * q.a + q.b * q.b) / 4; val one = PI * q.c * q.c / 4; assertEquals(if (abs(two - one) < 1e-9) "the same" else if (two > one) "the two" else "the one", q.answer); assertTrue(q.answer !in q.bugAnswers.values)
        val t = Tasks.table(r); val a = P.O; val b = P(t.a, 0); val d = P.polar(t.b.toDouble(), t.deg); val c = b + d; close(b far d, t.one.toDouble(), 1e-6); close(a far c, t.other, 1e-6); assertEquals(if (abs(t.other - t.root) < 1e-6) "exactly" else if (t.other > t.root) "over" else "under", t.answer); assertEquals(t.root * t.root, t.a * t.a + t.b * t.b); assertTrue("too near square to say so", t.one == t.root || abs(num(t.other, 0).toInt() - t.root) >= 1) }
        assertEquals(152, Math.round(Tabletop(120, 90, 148).other)) }

    @Test fun gameHasAPlan() { assertEquals(1, Deal.plans(Deal.FALLBACK.sticks, Deal.FALLBACK.orders).size); assertEquals(listOf(2, 2, 2), Deal.FALLBACK.orders.map { Deal.ways(Deal.FALLBACK.sticks, it).size }.toList())
        var fall = 0; for (level in 1..6) repeat(if (level == 4) 250 else 400) { val d = Deal.make(r, level); assertEquals(d.sticks.sorted(), d.sticks); assertEquals(d.sticks.size, d.sticks.toSet().size); assertTrue(d.orders.all { it in 3..150 && !isSquare(it) })
            when (level) { 1 -> assertTrue(Deal.plans(d.sticks, d.orders).let { p -> p.isNotEmpty() && p.all { !it[0].third } }); 2 -> assertTrue(Deal.plans(d.sticks, d.orders).let { p -> p.isNotEmpty() && p.all { it[0].third } }); 3 -> { assertEquals(2, d.orders.size); assertTrue(Deal.plans(d.sticks, d.orders).isNotEmpty()); assertTrue(d.orders.any { Deal.ways(d.sticks, it).size > 1 }) }
                4 -> { val p = Deal.plans(d.sticks, d.orders); assertEquals(1, p.size); assertTrue(p[0].any { it.third } && p[0].any { !it.third }); assertTrue(d.orders.count { Deal.ways(d.sticks, it).size > 1 } >= 2); if (d === Deal.FALLBACK) fall++ }
                5 -> { assertTrue(Deal.ways(d.sticks, d.orders[0]).isEmpty()); assertTrue("no chain makes ${d.orders} from ${d.sticks}", chains(d)) }; else -> assertEquals(d.orders[0] in Deal.NEVER, Deal.ways(d.sticks, d.orders[0]).isEmpty()) } }
        println("FALLBACK used $fall times in 250"); assertTrue(fall < 25) }
    private fun chains(d: Deal): Boolean { val s = Till(d); val n = d.orders[0]; for (a in 0..2) for (b in 0..2) for (slot in 1..2) if (a != b) { val one = s.put(0, 0, a).put(0, slot, b); if ((one.holds(0) ?: 0) <= 0) continue; val cut = one.cut(0); val c = 3 - a - b; for (x in 1..2) { if (cut.put(0, 0, c).put(0, x, 3).holds(0) == n || cut.put(0, 0, 3).put(0, x, c).holds(0) == n) return true } }; return false }
    /** No two whole lengths make 6, 14, 22 or 30, along or leaning. Beyond 40 two neighbouring squares are more than 80 apart, so that is all there is to try. */
    @Test fun neverMeansNever() { for (n in Deal.NEVER) for (a in 1..60) for (b in a..60) { assertNotEquals(n, a * a + b * b); assertNotEquals(n, b * b - a * a) }; assertTrue(41 * 41 - 40 * 40 > 30) }

    @Test fun tillFollowsTheHand() { val s = Set2().put(0, 5).put(1, 6); assertEquals(Set2(5, 6, -1), s); assertEquals(Set2(5, -1, 7), s.put(2, 7)); assertEquals(Set2(5, 6, -1).put(2, 6), Set2(5, -1, 6)); assertEquals(Set2(8, 6, -1), s.put(0, 8)); assertEquals(Set2(8, -1, 7), Set2(-1, 6, 7).put(0, 8)); assertEquals(Set2(6, -1, -1), Set2(5, 6, -1).put(0, 6))
        var t = Till(Deal.FALLBACK); assertFalse(t.ready); t = t.put(0, 0, 0).put(0, 1, 1); assertEquals(5, t.holds(0)); t = t.put(1, 0, 2).put(1, 2, 5); assertEquals(40, t.holds(1)); assertTrue(t.right(1)); t = t.put(2, 1, 3).put(2, 2, 4); assertEquals(20, t.holds(2)); assertTrue(t.ready)
        // A stick is only ever in one place.
        val u = t.put(0, 0, 5); assertEquals(1, u.sets.count { 5 in it.ids }); assertNull(u.holds(1)); repeat(3000) { var x = Till(Deal.FALLBACK); repeat(12) { x = if (r.nextInt(5) == 0) x.back(r.nextInt(6)) else x.put(r.nextInt(3), r.nextInt(3), r.nextInt(6)); val all = x.sets.flatMap { it.ids }; assertEquals(all.size, all.toSet().size); assertTrue(x.sets.all { it.ids.size <= 2 }) } }
        // What is reported: only the right pair set the other way shows a wrong rule.
        val along = Till(Deal.FALLBACK).put(1, 0, 2).put(1, 1, 5).evidence(1)!!; assertEquals("58", along.second); assertEquals("40", along.first.answer); assertEquals("58", along.first.bugAnswers[Bug.ALWAYS]); val lean = Till(Deal.FALLBACK).put(0, 0, 0).put(0, 2, 1).evidence(0)!!; assertEquals("3", lean.second); assertEquals("5", lean.first.answer); assertEquals("3", lean.first.bugAnswers[Bug.WRONG])
        repeat(4000) { val d = Deal.three(r); val i = r.nextInt(6); val j = r.nextInt(6); val k = r.nextInt(3); if (i != j) { val e = Till(d).put(k, 0, i).put(k, 1 + r.nextInt(2), j); val v = e.evidence(k); if (v != null) { assertEquals("${d.orders[k]}", v.first.answer); assertEquals("${e.holds(k)}", v.second); if (v.second in v.first.bugAnswers.values) { val (x, y) = e.sets[k].ids.map(e::sq).sorted(); assertTrue(d.orders[k] == if (e.sets[k].lean) x + y else y - x) } } } } }

    @Test fun typing() { fun all(s: String) = s.fold("") { v, c -> typed(v, "$c") }
        assertEquals("√13", all("√13")); assertEquals("3.61", all("3.61")); assertEquals("0.5", all(".5")); assertEquals("5", all("05")); assertEquals("√13", all("√1√3")); assertEquals("1.23", all("1.2.3")); assertEquals("1", typed("12", "del")); assertEquals("", typed("", "del")); close(read("2√5")!!, sqrt(20.0)); assertNull(read("√")); assertTrue("0. is half written", read("0.").let { it == null || it == 0.0 })
        assertEquals("13", side(169)); assertEquals("√136 ≈ 11.7", sided(136)); assertEquals("−2.5", num(-2.5)); assertEquals("11.7", num(sqrt(136.0))); assertEquals("0", num(-0.01)) }
}
