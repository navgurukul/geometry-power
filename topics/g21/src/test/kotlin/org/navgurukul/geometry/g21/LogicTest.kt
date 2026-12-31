package org.navgurukul.geometry.g21

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.area
import org.navgurukul.geometry.core.geo.gap
import org.navgurukul.geometry.core.geo.holds
import org.navgurukul.geometry.core.geo.perimeter
import org.navgurukul.geometry.core.geo.simple
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.World
import kotlin.math.abs
import kotlin.random.Random

class LogicTest {
    private val rng = Random(21)
    private fun near(a: Double, b: Double, by: Double = 1e-6, what: String = "") = assertEquals(what, a, b, by)
    private fun r(lo: Double, hi: Double) = lo + rng.nextDouble() * (hi - lo)

    @Test fun numbersAreWrittenOneWay() { assertEquals("66", num(66.0)); assertEquals("4.5", num(4.5)); assertEquals("8,400", nice(8400.0)); assertEquals("5½", nice(5.5)); assertEquals("½", nice(0.5)); assertEquals("10,050", nice(10050.0)); assertEquals("10.8", tenth(10.77)); assertEquals("66", tidy("66.0")); assertNull(tidy("")); assertNull(tidy("."))
        assertTrue(right("66", "66")); assertTrue(right("7.50", "7.5")); assertTrue(!right("7", "7.5")); assertTrue(!right("8", "7.5")) }

    @Test fun theLevelIsHalfWay() { repeat(4000) { val h = Hill(r(0.0, 10.0), r(0.0, 10.0), r(2.0, 15.0)); if (abs(h.a - h.b) < 0.1) return@repeat; val l = r(minOf(h.a, h.b), maxOf(h.a, h.b)); val x = h.x(l); assertTrue(x in -1e-9..h.w + 1e-9)
        // The two parts, worked out from their corners.
        val high = if (h.b > h.a) listOf(P(x, l), P(h.w, l), P(h.w, h.b)) else listOf(P(x, l), P(0.0, l), P(0.0, h.a)); val low = if (h.b > h.a) listOf(P(x, l), P(0.0, l), P(0.0, h.a)) else listOf(P(x, l), P(h.w, l), P(h.w, h.b))
        near(area(high), h.cut(l), 1e-6, "cut"); near(area(low), h.hollow(l), 1e-6, "hollow"); near(h.cut(l) - h.hollow(l), h.left(l), 1e-6, "left over"); near(h.cut(h.mean), h.hollow(h.mean)); near(area(listOf(P(0, 0), P(h.w, 0.0), P(h.w, h.b), P(0.0, h.a))), h.holds)
        // Half a turn about the spade lays the cut earth along the hollow, and at the middle it fits it.
        val s = P(x, h.mean); val y = P(h.x(h.mean), h.mean); val piece = if (h.b > h.a) listOf(P(h.w, h.mean), P(h.w, h.b)) else listOf(P(0.0, h.mean), P(0.0, h.a)); val to = if (h.b > h.a) listOf(P(0.0, h.mean), P(0.0, h.a)) else listOf(P(h.w, h.mean), P(h.w, h.b)); piece.zip(to).forEach { (p, q) -> assertTrue(spin(p, y, 180.0).near(q, 1e-6)) }; assertNotNull(s) }
        near(10.0, Hill(3.0, 7.0, 10.0).left(4.0)); near(-10.0, Hill(3.0, 7.0, 10.0).left(6.0)); near(10.77, Hill(3.0, 7.0, 10.0).slope, 0.005) }

    @Test fun aTurnedCornerFitsOnlyFromTheMiddle() { var done = 0; repeat(9000) { val b = r(2.0, 14.0); val c = if (rng.nextInt(4) == 0) 0.0 else r(1.0, 14.0); val h = r(2.0, 10.0); val off = r(-8.0, 12.0); val ok = straightens(b, c, h, off); val es = edges(b, c, h, off); if (!ok) return@repeat; done++; val ps = trap(b, c, h, off)
        for (e in es) { if (e.straight) continue; for (t in listOf(0.2, 0.5, 0.8)) { val piece = e.piece(t); near(area(piece), area(e.turned(t, 1.0))); val gap = e.gap(t); if (t == 0.5) near(area(piece), area(gap), 1e-9) else assertTrue(abs(area(piece) - area(gap)) > 1e-9)
            val mid = piece.reduce(P::plus) / 3.0; assertTrue("the piece is cut from the sheet: $b $c $h $off", holds(ps, mid)); val swung = e.turned(t, 0.5).reduce(P::plus) / 3.0; assertTrue("it swings round the outside", (swung.x - e.pin(t).x) * e.inner < 1e-9) } }
        val x0 = es[0].pin(0.5).x; val x1 = es[1].pin(0.5).x; near((b + c) / 2, x1 - x0); near(area(ps), (x1 - x0) * h) }; assertTrue("$done", done > 2000)
        assertTrue(straightens(11.0, 5.0, 6.0, 2.0)); assertTrue(straightens(12.0, 0.0, 6.0, 4.0)); assertTrue("a tip past the base cannot be turned", !straightens(5.0, 0.0, 6.0, 14.0)) }

    @Test fun cutsKeepEverything() { repeat(1500) { val b = r(6.0, 12.0); val c = r(1.0, 5.0); val h = r(3.0, 7.0); val off = r(0.0, b - c); val ps = trap(b, c, h, off); for (k in chords(b, c, h, off)) { val two = split(ps, k.a, k.b); assertNotNull("${k.says} $b $c $h $off", two); near(area(ps), area(two!!.first) + area(two.second)); val e = listOf(Easy.of(two.first)!!, Easy.of(two.second)!!); near(area(ps), e.sumOf { it.holds }); near(area(two.first), e[0].holds) } }
        for (w in Way.entries) near(42.0, w.worth(10.0, 4.0, 6.0)); assertEquals("4 × 6 + 6 × 6 ÷ 2", Way.ASHA.sum(10.0, 4.0, 6.0))
        val ps = trap(10.0, 4.0, 6.0, 2.0); val all = chords(10.0, 4.0, 6.0, 2.0); assertEquals(Way.DEV, nearest(P(1.5, 7.0), P(10.5, -0.4), all) { it.a to it.b }?.way); assertEquals(Way.ASHA, nearest(P(1.6, 7.0), P(6.4, -0.5), all) { it.a to it.b }?.way); assertNull(nearest(P(0.0, 3.0), P(10.0, 3.0), all) { it.a to it.b }); assertTrue(simple(ps)) }

    @Test fun theNotchedHouseComesApart() { val ps = HOUSE; var whole = 0; for ((a, b) in cuts(ps)) for (p in listOf(a, b)) { near(Math.rint(p.x * 2) / 2, p.x); near(Math.rint(p.y * 2) / 2, p.y) }; assertTrue(simple(ps)); near(HOUSE_HOLDS, area(ps)); repeat(300) { var bits = listOf(ps); var n = 0; while (n++ < 12) { val i = bits.indexOfFirst { Easy.of(it) == null }; if (i < 0) break; if (cuts(bits[i]).isEmpty()) break; val c = cuts(bits[i]).random(rng); val two = split(bits[i], c.first, c.second)!!; bits = bits - setOf(bits[i]) + listOf(two.first, two.second) }; near(HOUSE_HOLDS, bits.sumOf(::area), 1e-6); if (bits.all { Easy.of(it) != null }) { whole++; near(HOUSE_HOLDS, bits.sumOf { Easy.of(it)!!.holds }, 1e-6) } }; assertTrue("$whole of 300", whole > 60) }

    @Test fun aFenceForEqualWaysRoundIsNotAFairOne() { val (a, b, c) = FIELD; val f = b + (c - b) * EVEN; near((a far b) + (b far f), (a far c) + (c far f)); assertTrue("$EVEN", EVEN in 0.33..0.41); val m = (b + c) / 2.0; near(area(listOf(a, b, m)), area(listOf(a, m, c))); assertTrue(abs(area(listOf(a, b, f)) - area(listOf(a, f, c))) > 3)
        val s = Slab.ONE; assertEquals((0..2).maxByOrNull { s.sides[it] }, (0..2).minByOrNull { s.door(it) }); for (i in 0..2) near(8400.0, s.sides[i] * s.door(i), 1e-6) }

    @Test fun flagsShareTheStrip() { near(110.0, Flags.strip(10, 20.0)); for (n in 1..30) for (w in listOf(8.0, 20.0, 15.0)) { assertEquals(n, Flags.fit(Flags.strip(n, w), w)); assertEquals(n - 1, Flags.fit(Flags.strip(n, w) - 0.5, w)) }
        for (lean in listOf(0.0, 7.0, 25.0)) { val fs = (0 until 10).map { Flags.flag(it, 20.0, 30.0, lean) }; fs.forEach { near(300.0, area(it)) }; for (i in fs.indices) for (j in i + 1 until 10) assertTrue("$i over $j", !crosses(fs[i], fs[j])) } }

    @Test fun theDoorsAreTrue() { val s = Slab.ONE; assertEquals(listOf(120.0, 56.0, 42.0), (0..2).map { Math.round(s.door(it) * 1e9) / 1e9 }); for (i in 0..2) { val ps = s.on(i); near(8400.0, s.sides[i] * s.door(i)); near(s.sides[(i + 1) % 3], ps[1] far ps[2]); near(s.sides[(i + 2) % 3], ps[2] far ps[0]); near(4200.0, area(ps)); assertTrue(s.middle(i) >= s.door(i)) }; near(90.0, overhang(70.0, s.on(0)[2].x)); near(173.3, s.middle(0), 0.1) }

    /** Every answer worked out again from the figure, and every wrong rule from its own words. */
    @Test fun problemsAreTrue() { val seen = HashMap<String, Int>(); val bugs = HashSet<String>()
        for (f in listOf(Make.HEIGHT, Make.PUSH, Make.TRI, Make.LEVEL, Make.SAME, Make.BACK, Make.MIXED)) repeat(900) { val q = Make.of(f, rng, World()); assertEquals(f, q.family); assertTrue(q.difficulty in 0.05..0.9); assertTrue(q.bugAnswers.none { it.value == q.answer }); bugs += q.bugAnswers.keys; seen.merge(f, 1, Int::plus); val at = q.answer
            assertTrue("${q.say} is too long", q.say.split(' ').size <= 22); assertTrue(q.also.values.flatten().none { it == at })
            when (val t = q.task) {
                is Task.Height -> { val tip = P(t.foot, t.h); val base = t.lines.single { it.id == "square" }.to; near(90.0, if (same(base.x, 0.0) || true) angle(tip, base, base + P(1, 0)) else 90.0, 1e-6); for (i in t.lines.indices) for (j in 0 until i) assertTrue(angle(t.lines[i].to, tip, t.lines[j].to) > 12.9); assertTrue(t.lines.size in 3..5); fair(t.b, t.h, t.foot) }
                is Task.Push -> { val ps = leaning(t.b, t.side.h, t.side.run); near(area(ps), at.toDouble()); near(t.side.s, ps[1] far ps[2]); assertEquals(num(t.b * t.side.s), q.bugAnswers[Bug.SLANT]); assertTrue(sharpest(ps) >= 15) }
                is Task.Tri -> { val ps = tri(t.b, t.h, t.foot); near(area(ps), at.toDouble()); t.left?.let { near(it, ps[0] far ps[2]) }; t.right?.let { near(it, ps[1] far ps[2]) }; assertEquals(num(t.b * t.h), q.bugAnswers[Bug.HALF]); fair(t.b, t.h, t.foot); if (overhang(t.b, t.foot) > 0) assertTrue(Bug.FOOT in q.bugAnswers); assertTrue(t.left != null || t.right != null) }
                is Task.Level -> { val h = t.hill; val v = at.toDouble(); when (t.ask) { Task.What.LEVEL -> near(0.0, h.left(v)); Task.What.AREA -> near(area(listOf(P(0, 0), P(h.w, 0.0), P(h.w, h.b), P(0.0, h.a))), v); Task.What.WALL -> near(h.mean, (h.a + v) / 2) }
                    // One number never stands for two wrong ideas.
                    assertEquals(q.bugAnswers.values.size, q.bugAnswers.values.toSet().size); if (t.ask == Task.What.LEVEL) { assertEquals(num(h.a + h.b), q.bugAnswers[Bug.HALF]); assertEquals(if (minOf(h.a, h.b) > 0) num(maxOf(h.a, h.b)) else null, q.bugAnswers[Bug.WALL]) } }
                is Task.Pair -> { val a = area(t.a.ps); val b = area(t.b.ps); if (at == "same") near(a, b) else assertTrue((at == "A") == (a > b) && maxOf(a, b) >= 1.29 * minOf(a, b)); q.bugAnswers[Bug.LONGER]?.let { assertTrue((it == "A") == (perimeter(t.a.ps) > perimeter(t.b.ps))) }; if (!t.told) assertTrue(same(t.a.h, t.b.h)) }
                is Task.Back -> { val v = at.toDouble(); if (t.second == null) { near(t.covers!!, area(t.ps)); near(v, gap(t.ps[2], t.ps[0], t.ps[1])) } else { val far = if (t.ps.size == 3) t.ps[1] else t.ps[1]; near(v, gap(far, t.ps[0], t.ps.last())); near(t.second.s, t.ps[0] far t.ps.last()) }
                    // The wrong rules in their own words: a triangle that fills its whole box; a leaning side taken for the height.
                    val half = if (t.ps.size == 3) 2.0 else 1.0
                    if (t.second == null) { assertEquals(if (half == 2.0) num(t.covers!! / t.b) else null, q.bugAnswers[Bug.HALF]); assertNull(q.bugAnswers[Bug.SLANT]) }
                    else { val wrong = t.b * t.second.s / half; assertEquals(num(wrong * half / t.second.s), q.bugAnswers[Bug.SLANT]); near(t.b, t.ps[0] far t.ps[1]); assertNull(q.bugAnswers[Bug.HALF]) } }
                is Task.Mixed -> { near(area(t.out) - (t.hole?.let(::area) ?: 0.0), at.toDouble()); near(t.whole, area(t.out)); assertTrue(simple(t.out)); t.hole?.let { hp -> hp.forEach { p -> assertTrue("the hole lies inside", holds(t.out, P(p.x, p.y + 1e-6))) }; assertEquals(num(area(t.out) + area(hp)), q.bugAnswers[Bug.HOLE]) } }
                is Task.Tie -> Unit } }
        assertEquals(7, seen.size); assertTrue("$bugs", bugs.containsAll(Bug.ALL - Bug.MIDDLE) && Bug.MIDDLE in bugs); val f = Make.first; assertEquals("66", f.answer); assertEquals(mapOf(Bug.HALF to "132", Bug.SLANT to "71.5", Bug.FOOT to "96", Bug.EDGES to "44"), f.bugAnswers); assertEquals(Bug.SLANT, f.bug("110")); assertEquals("110", f.heard("110").bugAnswers[Bug.SLANT]); assertEquals("71.5", f.bugAnswers[Bug.SLANT]) }
    private fun fair(b: Double, h: Double, foot: Double) { assertTrue(sharpest(tri(b, h, foot)) >= 14.999); assertTrue(h >= b / 5 - 1e-9) }

    @Test fun everyDifficultyIsServed() { for (i in 0..200) { val w = i / 200.0; val q = Make.near(rng, w, World()); assertTrue("$w got ${q.difficulty}", abs(q.difficulty - w) < 0.32) } }

    @Test fun yardsHaveOneAnswer() { val s = Yards.sure; assertEquals(listOf(setOf(4), setOf(0), setOf(8)), s.answer); assertEquals(1, s.ways().size); assertEquals(listOf(1, 2, 2), s.fits.map { it.size }); near(7.5, s.shade(0, setOf(7))); near(12.5, s.shade(0, setOf(5))); near(5.8, s.slant(0, 5).let { P(5, 7) far P(2, 12) }, 0.05)
        Yards.fellBack = 0; val t0 = System.nanoTime(); var n = 0
        for ((k, kind) in listOf(1 to Yards.Kind.PLAIN, 2 to Yards.Kind.PLAIN, 3 to Yards.Kind.PLAIN, 3 to Yards.Kind.FOUR, 3 to Yards.Kind.SLANTED, 2 to Yards.Kind.SLANTED, 4 to Yards.Kind.PLAIN, 4 to Yards.Kind.FOUR, 4 to Yards.Kind.SLANTED)) { val t = System.nanoTime(); repeat(30) { val y = Yards.make(rng, k, kind); n++; assertEquals(1, y.ways().size); assertTrue(y.right(y.answer)); for (i in y.poles.indices) for (j in 0 until i) assertTrue(y.poles[i] far y.poles[j] >= 1.99); assertTrue(y.byRule(Bug.HALF) != y.answer && y.byRule(Bug.SLANT) != y.answer); if (Yards.fellBack == 0) assertEquals(k, y.stalls.size) }; println("yard $k $kind: ${(System.nanoTime() - t) / 30_000_000.0} ms each, fell back ${Yards.fellBack}") }
        repeat(30) { val y = Yards.make(rng, 1, one = false); assertTrue(y.fits[0].size in 3..4); val ps = y.fits[0].map { y.poles[it.single()] }; ps.forEach { near(0.0, abs(gap(it, y.stalls[0].a, y.stalls[0].b) - y.stalls[0].out), 1e-6) } }
        assertTrue("fell back ${Yards.fellBack} of $n", Yards.fellBack <= n / 20); println("yards took ${(System.nanoTime() - t0) / 1e6} ms") }
    @Test fun theEyeAloneRarelyWins() { var sum = 0.0; repeat(40) { sum += Yards.byEye(Yards.make(rng, 3), rng, 30) }; println("by eye: ${sum / 40}"); assertTrue("${sum / 40}", sum / 40 < 0.25) }

    /** The earth that is left over lies in a heap: as much as it says, between the walls, and not above the sky. */
    @Test fun theHeapIsAsBigAsItSays() { repeat(3000) { val h = Hill(rng.nextInt(0, 13).toDouble(), rng.nextInt(0, 13).toDouble(), rng.nextInt(2, 16).toDouble()); if (abs(h.a - h.b) < 2) return@repeat; val low = minOf(h.a, h.b); val l = r(low, h.mean - 0.2); val more = h.left(l); assertTrue(more > 0)
        val t = heapOf(more, h.w, l, maxOf(h.a, h.b)); near(more, area(t), 1e-9); assertTrue(t.all { it.x in 0.0..h.w && it.y >= l - 1e-9 }); assertTrue("$h at $l: ${t[2].y}", t[2].y <= maxOf(h.a, h.b) * 1.12 + 0.6) } }

    /** What goes into the Rule Book is what was on the screen. */
    @Test fun keepsakesTellOnlyWhatWasSeen() { for (f in listOf(Make.HEIGHT, Make.PUSH, Make.TRI, Make.LEVEL, Make.SAME, Make.BACK, Make.MIXED, Make.TIE)) repeat(if (f == Make.TIE) 20 else 200) { val q = Make.of(f, rng, World()); val k = Keep.ask(q); assertTrue("'" !in k.example && k.words.split(' ').size <= 34)
            when (val t = q.task) { is Task.Height -> { assertEquals("", k.example); assertEquals(overhang(t.b, t.foot) > 0, "outside" in k.words) }
                is Task.Pair -> { assertTrue(k.example, "= ${nice(area(t.a.ps))}." in k.example && "= ${nice(area(t.b.ps))}." in k.example) }
                is Task.Level -> assertTrue(k.example, "Walls of ${nice(t.hill.a)} m and ${nice(t.hill.b)} m" in k.example && nice(t.hill.holds) in k.example)
                is Task.Back -> { assertTrue(k.example, nice(q.answer.toDouble()) in k.example); t.second?.let { near(t.b * t.h, it.s * q.answer.toDouble()) } }
                is Task.Tie -> t.yard.stalls.firstOrNull { it.tips == 1 }.let { s -> if (s == null) assertEquals("", k.example) else { assertTrue(k.example, s.name in k.example && nice(s.wants) in k.example); near(s.wants, s.wide * s.out / 2) } }
                else -> assertTrue(k.example, "= ${nice(q.answer.toDouble())}" in k.example) } }
        assertEquals("every repair has its own", Bug.ALL.size, Bug.ALL.map { Keep.of(it) }.toSet().size)
        near(173.0, Slab.ONE.middle(0), 0.5); near(12.0, P(0, 0) far P(8, 9), 0.05) }

    /** A loose corner never hangs over a pole, another corner, or the number on its string. */
    @Test fun looseCornersHangClear() { var worst = 9.0; for ((k, kind) in listOf(1 to Yards.Kind.PLAIN, 2 to Yards.Kind.FOUR, 3 to Yards.Kind.SLANTED, 3 to Yards.Kind.FOUR, 4 to Yards.Kind.PLAIN)) repeat(25) { val y = Yards.make(rng, k, kind); val h = hanging(y); assertEquals(y.stalls.map { it.tips }, h.map { it.size }); val all = h.flatten()
            for (i in all.indices) { worst = minOf(worst, y.poles.minOf { it far all[i] }); for (j in 0 until i) worst = minOf(worst, all[i] far all[j]) } }; println("hangs clear by $worst"); assertTrue("$worst", worst >= 0.8) }

    /** What the screens say in so many words. */
    @Test fun sentencesHold() { // Two of any triangle fill the box, wherever its tip hangs; and a longer edge never tells.
        repeat(3000) { val b = r(2.0, 12.0); val h = r(1.0, 9.0); val foot = r(-20.0, 30.0); near(b * h / 2, area(tri(b, h, foot)), 1e-6) }
        // A nail anywhere on a cloth: the top and bottom pieces are always half of it.
        repeat(3000) { val p = P(r(0.0, 90.0), r(0.0, 60.0)); near(2700.0, area(listOf(P(0, 0), P(90, 0), p)) + area(listOf(P(0, 60), P(90, 60), p)), 1e-6) }
        // The slanting path: 2 m along each long side, whatever its slant.
        near(24.0, area(leaning(2.0, 12.0, 5.0))); near(13.0, P(0, 0) far P(5, 12)) }
}
