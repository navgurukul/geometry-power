package org.navgurukul.geometry.g38

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.core.learn.World
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

class LogicTest {
    private val rng = Random(38)
    private fun any(r: Random = rng): V3 { while (true) { val v = V3(r.nextDouble(-1.0, 1.0), r.nextDouble(-1.0, 1.0), r.nextDouble(-1.0, 1.0)); if (v.len in 0.1..1.0) return v.unit } }
    /** The share of the ball inside a triangle, from its three sides alone (L'Huilier): a second road to the total of its corners. */
    private fun share(a: V3, b: V3, c: V3): Double { val (x, y, z) = listOf(b to c, a to c, a to b).map { (p, q) -> acos((p dot q).coerceIn(-1.0, 1.0)) }; val s = (x + y + z) / 2; val t = Math.tan(s / 2) * Math.tan((s - x) / 2) * Math.tan((s - y) / 2) * Math.tan((s - z) / 2); return 4 * Math.atan(Math.sqrt(t.coerceAtLeast(0.0))) / (4 * Math.PI) }

    // ---------------------------------------------------------------- the ball

    @Test fun totalsGoByTheShare() { repeat(20000) { val a = any(); val b = any(); val c = any(); if (listOf(a to b, b to c, a to c).any { (p, q) -> Ball.gap(p, q) !in 2.0..178.0 }) return@repeat; val sum = Ball.corners(a, b, c).sum(); assertTrue("$sum", sum > 180); assertEquals(Ball.total(share(a, b, c)), sum, 0.01) } }
    @Test fun theNumbersOnTheScreen() { fun total(m: Int) = num(Ball.equal(Ball.deg(m.toDouble())) * 3, if (m > 20) 0 else 1);
        assertEquals(listOf("270", "197", "184", "180.6"), listOf(100, 50, 25, 10).map(::total)); assertEquals(35.0, Ball.apart(50.0, 50.0), 0.5); assertEquals(0.0, Ball.apart(50.0, 100.0), 1e-6); assertEquals(50.0, Ball.apart(50.0, 200.0), 1e-6)
        assertEquals(0.0, Ball.height(60.0, 90.0), 1e-9); assertEquals(-60.0, Ball.height(60.0, 180.0), 1e-9); assertEquals(60.0, Ball.height(60.0, 360.0), 1e-9); assertEquals("12,400", num((Earth.long(Earth.straight(Earth.DELHI.at, Earth.FRISCO.at)) / 100).roundToInt() * 100.0))
        // Plain walking agrees: two rovers, step by step, with vectors.
        repeat(2000) { val gap = rng.nextDouble(5.0, 190.0); val on = rng.nextDouble(0.0, 400.0); val a = Ball.on(V3.Z, V3.X, -Ball.deg(gap) / 2); val b = Ball.on(V3.Z, V3.X, Ball.deg(gap) / 2); assertEquals(Ball.metres(Ball.gap(Ball.on(a, V3.Y, Ball.deg(on)), Ball.on(b, V3.Y, Ball.deg(on)))), Ball.apart(gap, on), 1e-6) } }
    @Test fun anEvenTriangleIsWhatItSays() { for (m in listOf(10, 25, 50, 75, 100)) { val h = OnMoon.even(m.toDouble()); for (i in 0..2) { assertEquals(m.toDouble(), Ball.metres(Ball.gap(h[i], h[(i + 1) % 3])), 1e-6); assertEquals(Ball.equal(Ball.deg(m.toDouble())), Ball.corners(h[0], h[1], h[2])[i], 1e-6) } } }
    @Test fun rollingKeepsHerStraight() { repeat(3000) { var a = Aim.random(rng); val w = rng.nextDouble(360.0); val from = a.out; val h = a.heading(w); val parts = List(rng.nextInt(1, 40)) { rng.nextDouble(0.1, 9.0) }; for (p in parts) a = a.go(w, p); assertTrue((a.out - Ball.on(from, h, parts.sum())).len < 1e-9); assertEquals(1.0, a.right.len, 1e-9); assertEquals(0.0, a.right dot a.up, 1e-9); assertTrue(((a.right cross a.up) - a.out).len < 1e-9)
        val p = any(); assertTrue((a.to(p).out - p).len < 1e-6); val x = rng.nextDouble(-0.7, 0.7); val y = rng.nextDouble(-0.7, 0.7); val u = a.under(x, y); assertEquals(x, u dot a.right, 1e-9); assertEquals(y, u dot a.up, 1e-9) } }
    @Test fun threeWalksAndHome() { val d = Drive(listOf(Tile.ON, Tile.RIGHT, Tile.RIGHT), 77.0, Aim.random(rng)); assertTrue((d.end - d.stop(0)).len < 1e-9); assertEquals(100.0, d.flat(3).len, 1e-9); for (i in 0..2) assertEquals(90.0, Ball.corner(d.stop((i + 1) % 3), d.stop(i), d.stop((i + 2) % 3)), 1e-6)
        // However the finger strays, the walk is the same.
        repeat(200) { val e = Drive(listOf(Tile.ON, Tile.RIGHT, Tile.RIGHT), 60.0, d.aim); var n = 0; while (!e.over && n++ < 9000) { val w = e.way() * RAD; val s = rng.nextDouble(2.0, 20.0); e.pull(androidx.compose.ui.geometry.Offset((-s * Math.cos(w) + rng.nextDouble(-3.0, 3.0)).toFloat(), (s * Math.sin(w) + rng.nextDouble(-3.0, 3.0)).toFloat()), 3f) }; assertTrue(e.over); assertTrue((e.end - e.stop(0)).len < 1e-9) } }
    @Test fun bothRoversAgreeWithTheirGrounds() { for (o in Orders.every(5)) { val d = Drive(o, 90.0, Aim.HOME); assertTrue((d.end - Orders.moon(o).last().at).len < 1e-6); assertTrue((d.flat(5) * 0.01).near(Orders.city(o).last())) } }

    @Test fun patchesCoverTheBall() { for (n in listOf(4, 8, 12, 20, 24, 48, 120)) { val ps = Cover.patches(n); assertEquals(n, ps.size); for (p in ps) { assertEquals("one of $n", 1.0 / n, share(p[0], p[1], p[2]), 1e-6); assertEquals(180.0 + 720.0 / n, Ball.corners(p[0], p[1], p[2]).sum(), 1e-4) }
        repeat(400) { val v = any(); val inside = ps.count { (a, b, c) -> val s = listOf((a cross b) dot v, (b cross c) dot v, (c cross a) dot v); (s.all { it > 1e-9 } || s.all { it < -1e-9 }) && ((a + b + c) dot v) > 0 }; assertEquals(1, inside) } } }
    @Test fun aBlownBox() { val c = listOf(V3(-1, -1, 1), V3(1, -1, 1), V3(1, 1, 1), V3(-1, 1, 1)).map { it.unit }; assertEquals(120.0, Ball.corner(c[0], c[1], c[2]), 1e-6); assertEquals(240.0, Ball.corners(c[0], c[1], c[2]).sum(), 1e-6); assertEquals(listOf("120", "480", "240"), Box8.ALL.map { it.answer }) }

    // ---------------------------------------------------------------- the town

    @Test fun streetsByWalking() { // The shortest walk, found by trying every step.
        val far = HashMap<P, Int>(); far[P(0, 0)] = 0; var edge = listOf(P(0, 0)); for (n in 1..12) { edge = edge.flatMap { p -> WAYS.map { P(p.x + it.third.x + 0.0, p.y + it.third.y + 0.0) } }.distinct().filter { it !in far }; edge.forEach { far[it] = n } }
        for ((p, n) in far) assertEquals(n, Town.far(P.O, p).roundToInt()); for (r in 1..6) { assertEquals(4 * r, Town.ring(r).size); assertEquals(far.filter { it.value == r }.keys, Town.ring(r).map { P(it.x + 0.0, it.y + 0.0) }.toSet()) }
        for (p in Town.ring(5) + Town.ring(4)) { val all = HashSet<List<P>>(); for (i in 0..11) { val w = Town.way(P.O, p, i); assertTrue(w.first().near(P.O) && w.last().near(p)); assertEquals(Town.far(P.O, p), w.zipWithNext { a, b -> assertTrue(a.x == b.x || a.y == b.y); a far b }.sum(), 1e-9); all += w } } }
    @Test fun aTracedWalkCounts() { val t = Trace(4); assertTrue(t.go(P(1, 0))); assertTrue(t.go(P(1, 1))); assertTrue(t.go(P(1, 0))); assertEquals(1, t.long); t.go(P(2, 0)); t.go(P(3, 0)); t.go(P(4, 0)); assertFalse(t.go(P(5, 0))); assertEquals(4, t.long); val u = Trace(4); assertFalse(u.to(P(0.4, 0.3))); assertTrue(u.to(P(0.2, -0.8))); assertTrue(u.at.near(P(0, -1))) }

    // ---------------------------------------------------------------- which facts stand

    /** A page that stands is never broken by thousands of random drawings; one that falls is broken by a ready one. */
    @Test fun everyVerdictHolds() { assertEquals(9, Fact.entries.count { it.moon } + Fact.entries.count { it.town })
        for (f in Fact.entries) for (g in listOf(Ground.MOON, Ground.TOWN)) { var broke = false; var tame = 0
            if (g == Ground.MOON) { val b = OnMoon(f); val fair = emptyList<P>(); for (s in b.steps) { val r = b.read(s); if (broken(f, g, r, fair)) broke = true }; repeat(3000) { var d = b.steps.random(rng); val dial = b.dial; d = if (dial != null) Sketched(d.ps, rng.nextDouble(dial.start, dial.endInclusive)) else b.pull(d, b.free.random(rng), any()); if (d.ps.size > 1 && d.ps.indices.any { i -> d.ps.indices.any { it > i && Ball.gap(d.ps[i], d.ps[it]) < 6 } }) return@repeat; if (f == Fact.TOTAL && d.ps.indices.any { Ball.gap(d.ps[it], d.ps[(it + 1) % 3]) > 174 }) return@repeat; tame++; if (f.moon) assertFalse("$f on the moon", broken(f, g, b.read(d), fair)) }; assertEquals("$f on the moon", !f.moon, broke) }
            else { val b = InTown(f); for (s in b.steps) if (broken(f, g, b.read(s), emptyList())) broke = true; if (f == Fact.FAIR) { val ps = b.steps.map { it.ps[2] }; assertTrue(b.steps.all { InTown.even(it) }); broke = broken(f, g, b.read(b.steps[0]), ps); assertFalse(broken(f, g, b.read(b.steps[0]), ps.take(2))) }; repeat(3000) { var d = b.steps.random(rng); val dial = b.dial; d = if (dial != null) Sketched(d.ps, rng.nextDouble(dial.start, dial.endInclusive)) else b.pull(d, b.free.random(rng), P(rng.nextDouble(-4.0, 4.0), rng.nextDouble(-4.0, 4.0))); tame++; if (f.town) assertFalse("$f in the town: ${d.ps}", broken(f, g, b.read(d), emptyList())) }; assertEquals("$f in the town", !f.town, broke) }
            assertTrue("$f $g: $tame", tame > 900) }
        // The brief's own breaker for equal sides in a town.
        val b = InTown(Fact.EQUAL); assertTrue(b.steps.all { Town.far(it.ps[0], it.ps[1]) == 4.0 && Town.far(it.ps[0], it.ps[2]) == 4.0 }); repeat(500) { val d = b.pull(b.steps.random(rng), listOf(1, 2).random(rng), P(rng.nextDouble(-4.0, 4.0), rng.nextDouble(-4.0, 4.0))); assertEquals(4.0, Town.far(d.ps[0], d.ps[1]), 0.0); assertEquals(4.0, Town.far(d.ps[0], d.ps[2]), 0.0) }
        val e = OnMoon(Fact.EQUAL); repeat(500) { val d = e.pull(e.steps.random(rng), listOf(1, 2).random(rng), any()); assertEquals(Ball.gap(d.ps[0], d.ps[1]), Ball.gap(d.ps[0], d.ps[2]), 1e-6) } }
    /** All fair places on a ball lie on one straight way. */
    @Test fun fairPlacesOnTheMoon() { val a = OnMoon(Fact.FAIR).steps[0].ps; assertEquals(Ball.gap(V3.X, a[0]), 180 - Ball.gap(V3.X, a[1]), 1e-9); repeat(5000) { val v = any(); fun off(p: V3) = Ball.gap(p, a[0]) - Ball.gap(p, a[1])
        val on = V3(0.0, v.y, v.z).unit; assertEquals("on the line", 0.0, off(on), 1e-7); if (abs(v.x) > 0.01) assertTrue("off the line: $v", abs(off(v)) > 0.05 && (off(v) > 0) == (v.x > 0)) } }
    /** Whoever pulls a triangle of her own never reads 180° on it: the shortest walk that counts keeps the rounded total above it. */
    @Test fun ownTrianglesNeverSay180() { var low = 999; for (x in 20..130 step 5) for (y in 20..130 step 5) for (w in 15..165 step 15) { val a = V3.Z; val b = Ball.on(a, V3.X, Ball.deg(x.toDouble())); val back = Ball.ahead(b, a)!!; val c = Ball.on(b, back * cosd(w.toDouble()) + (b cross back) * sind(w.toDouble()), Ball.deg(y.toDouble())); if (Ball.gap(c, a) < 1) continue; low = minOf(low, fair(Ball.corners(a, b, c)).sum()) }; assertTrue("$low", low > 180); assertEquals(20.0, LEAST, 0.0) }
    @Test fun linesThroughTheTop() { // On the ball two straight ways always cross, at two opposite places; on the other ground many miss.
        repeat(5000) { val p = any(); val q = any(); val x = (p cross q); if (x.len > 1e-6) { assertEquals(0.0, x.unit dot p, 1e-9); assertEquals(0.0, x.unit dot q, 1e-9) } }
        for (r in listOf(0.15, 0.3, 0.5, 0.7, 0.88)) { val t = Many.three(r); assertTrue(Many.total(r) < 180); val (e, f) = Many.ends(t[1], t[2]); val base = Many.between(e, f); for (w in Many.missing(t[0], t[1], t[2])) { val l = Many.line(t[0], w); assertTrue(l.all { it.len <= 1.0 }); for (i in 1 until l.size) for (k in 1 until base.size) { val s = (l[i] - l[i - 1]) cross (base[k - 1] - l[i - 1]); val u = (l[i] - l[i - 1]) cross (base[k] - l[i - 1]); val v = (base[k] - base[k - 1]) cross (l[i - 1] - base[k - 1]); val z = (base[k] - base[k - 1]) cross (l[i] - base[k - 1]); assertFalse("r $r way $w", s * u < -1e-12 && v * z < -1e-12) } } }; assertTrue(Many.total(0.12) > 170 && Many.total(0.9) < 30) }
    @Test fun theWall() { assertEquals(setOf(Brick.APART, Brick.ALTERNATE, Brick.TOTAL), Brick.falls(Brick.APART)); assertTrue(Brick.OPPOSITE in Brick.falls(Brick.HALF)); for (b in Brick.entries) for (u in b.on) { val low = Brick.entries[u]; assertEquals("${b.says} rests on ${low.says}", b.y0, low.y1); assertTrue(minOf(b.x1, low.x1) > maxOf(b.x0, low.x0)) } }

    // ---------------------------------------------------------------- arm and thread

    @Test fun theWristNeverTwists() { for (s in listOf(15, 30, 45, 60, 75, 90, 105, 120)) { var h = Held(); for (k in 0..2) for (i in 1..10) { val m = h.move(k, i / 10.0, s.toDouble()); assertEquals(1.0, m.arm.len, 1e-9); assertEquals(0.0, m.arm dot m.face, 1e-9); if (i == 10) h = m }; assertTrue((h.arm - V3(0, -1, 0)).len < 1e-9); assertEquals(s.toDouble(), h.turn, 1e-6)
        // No twist, checked by small steps: the screen only ever tips along with the arm.
        var a = Held(); for (k in 0..2) { val b = a; for (i in 0 until 200) { val p = b.move(k, i / 200.0, s.toDouble()); val q = b.move(k, (i + 1) / 200.0, s.toDouble()); val d = q.face - p.face; val side = p.arm cross p.face; assertTrue(abs(d dot side) < 1e-4) }; a = b.move(k, 1.0, s.toDouble()) } }
        assertEquals(180.0, Held().round().let { h -> h.move(0, 1.0).move(1, 1.0).move(2, 1.0) }.turn, 1e-6) }
    @Test fun theThread() { val a = Earth.DELHI; val b = Earth.FRISCO; val s = Earth.straight(a.at, b.at); val km = Earth.long(s); assertEquals(12350.0, km, 60.0); assertEquals(76.0, s.maxOf { Earth.lat(it) }, 1.5); val h = Ball.ahead(a.at, b.at)!!; val east = Earth.over(a.lat, a.lon); assertEquals(16.0, Math.toDegrees(Math.atan2(h dot east.right, h dot east.up)), 1.0)
        val line = (0..60).map { Earth.spot(a.lat + (b.lat - a.lat) * it / 60, 77.2 + 160.4 * it / 60) }; assertEquals(15000.0, Earth.long(line), 400.0); val m = Earth.MADRID; val c = Earth.BEIJING; val mid = (m.lon + c.lon) / 2; val best = Earth.long(Earth.straight(m.at, c.at)); assertEquals(9200.0, best, 100.0); assertEquals(10200.0, Earth.long(Earth.by(m.at, Earth.spot(40.0, mid), c.at)), 120.0)
        for (t in 20..84 step 2) { val w = Earth.by(m.at, Earth.spot(t.toDouble(), mid), c.at); assertTrue((w.first() - m.at).len < 1e-6 && (w.last() - c.at).len < 1e-6); assertTrue(w.any { (it - Earth.spot(t.toDouble(), mid)).len < 0.05 }); assertTrue(Earth.long(w) >= best - 1) } }

    // ---------------------------------------------------------------- the problems

    @Test fun answersAreRight() { val w = World(); val seen = HashMap<String, HashSet<String>>(); repeat(20000) { val q = Make.of(rng, Make.ALL.random(rng), w); seen.getOrPut(q.family) { HashSet() } += q.answer; for ((b, s) in q.bugAnswers) { assertTrue(b in Bug.ALL); assertNotEquals("${q.family} $b", q.answer, s) }; assertTrue(q.difficulty in 0.0..1.0 && q.luck in 0.0..0.5 && q.stage in 1..4)
        when (val t = q.task) {
            is Task.Walk -> { val d = Drive(t.order, rng.nextDouble(360.0), Aim.random(rng)); val far = when (t.ground) { Ground.MOON -> Ball.metres(Ball.gap(d.stop(0), d.end)); Ground.YARD -> d.flat(t.order.size).len; Ground.TOWN -> { val e = Orders.city(t.order).last(); Town.far(P.O, e) * 100 } }; assertEquals(far, q.answer.toDouble(), 1e-6); val paper = d.flat(t.order.size).len.roundToInt().toString(); if (t.ground == Ground.MOON && paper != q.answer) assertEquals(paper, q.bugAnswers[Bug.FLAT]) }
            is Task.Apart -> { val g = if (t.ships) 0.0 else Ball.apart(t.gap.toDouble(), t.on.toDouble()); assertEquals(if (g < 1e-6) "0" else if (abs(g - t.gap) < 1e-6) "${t.gap}" else "less", q.answer); assertTrue(g <= t.gap + 1e-6) }
            is Task.Peel -> { assertEquals(t.gap * 360.0 / t.round, t.top.toDouble(), 0.0); assertEquals(180 + t.top, t.total); val a = V3.Y; val p = Earth.spot(0.0, 0.0); val r = Earth.spot(0.0, t.top.toDouble()); assertEquals(t.total.toDouble(), Ball.corners(a, p, r).sum(), 1e-6) }
            is Task.Cover -> assertEquals(if (t.count) t.n else 180 + 720 / t.n, q.answer.toInt()); is Task.Row -> assertEquals(when (t.on) { 100 -> "0"; 200 -> "${t.row} down"; else -> "${t.row} up" }, q.answer)
            is Task.Far -> { assertEquals(if (t.back) t.far - t.a else t.a * t.w + t.b * t.h, q.answer.toInt()); assertTrue(t.a in 1..9 && t.b in 1..9) }
            is Task.Ring -> if (t.dots.isEmpty()) assertEquals(4 * t.r, q.answer.toInt()) else { val on = q.answer.split(' '); t.dots.forEachIndexed { i, d -> assertEquals(abs(d.x) + abs(d.y) == t.r.toDouble(), t.name(i) in on) }; assertEquals(5, t.dots.size); assertTrue(on.isNotEmpty()); val by = q.bugAnswers.getValue(Bug.RING).split(' '); t.dots.forEachIndexed { i, d -> assertEquals(hypot(d.x, d.y).roundToInt() == t.r, t.name(i) in by) } }
            is Task.Stands -> { assertEquals(if (t.fact.stands(t.ground)) Make.STAND else Make.FALL, q.answer); if (t.fact.stands(t.ground)) assertEquals(mapOf(Bug.FALLS to Make.FALL), q.bugAnswers) else { assertFalse(Bug.FALLS in q.bugAnswers); assertTrue(q.bugAnswers.values.all { it == Make.STAND }) } } } }; assertEquals(Make.ALL.toSet(), seen.keys); assertTrue(seen.values.all { it.size >= 2 }) }
    @Test fun everyWrongRuleShowsItself() { for (b in Bug.ALL) assertTrue(b, (0..400).any { b in Make.of(rng, Make.ALL.random(rng)).bugAnswers }); for ((f, b) in listOf(Make.WALK to Bug.FLAT, Make.PEEL to Bug.TOTAL, Make.ROW to Bug.ROW, Make.APART to Bug.APART, Make.FAR to Bug.CROW, Make.RING to Bug.RING, Make.STANDS to Bug.FALLS, Make.STANDS to Bug.TOTAL)) for (want in listOf(0.1, 0.5, 0.9)) repeat(20) { assertTrue("$f $b", b in Make.of(rng, f, World(), want, b).bugAnswers) } }
    /** A wrong "always true" is told by the rule that keeps that page, and by no other. */
    @Test fun whyAPageSeemsToStand() { fun by(f: Fact, g: Ground) = Make.stands(f, g, false).bugAnswers.keys.singleOrNull()
        assertEquals(Bug.TOTAL, by(Fact.TOTAL, Ground.MOON)); assertEquals(Bug.APART, by(Fact.NEVER, Ground.MOON)); assertEquals(Bug.SIZE, by(Fact.SIZE, Ground.MOON)); assertEquals(Bug.FLAT, by(Fact.SQUARES, Ground.MOON)); assertNull(by(Fact.ONE, Ground.MOON)); for (f in Fact.entries.filter { !it.town }) assertEquals(Bug.CROW, by(f, Ground.TOWN)) }
    @Test fun nearWhatIsAsked() { for (i in 0..10) { val want = i / 10.0; val off = List(300) { abs(Make.near(rng, want, World()).difficulty - want) }.average(); assertTrue("$want: $off", off < if (want in 0.2..0.6) 0.08 else 0.45) } }
    @Test fun theThirdGround() { val far = HashMap<P, Int>(); far[P(0, 0)] = 0; var edge = listOf(P(0, 0)); for (n in 1..5) { edge = edge.flatMap { p -> (-1..1).flatMap { x -> (-1..1).map { y -> P(p.x + x + 0.0, p.y + y + 0.0) } } }.distinct().filter { it !in far }; edge.forEach { far[it] = n } }; assertEquals(4, far[P(3, 4)]); assertEquals(far.filter { it.value == 2 }.keys, Eight.ring(2).map { P(it.x + 0.0, it.y + 0.0) }.toSet()); assertEquals(16, Eight.ring(2).size); assertEquals(Eight.RIGHT, Eight.name(Eight.ring(2))); assertEquals("a round ring", Eight.name(Eight.round(2))); assertEquals("2 by street", Eight.name(Eight.streets(2))); assertNotEquals(Eight.ring(2), Eight.round(2)); assertTrue(Eight.name(setOf(P(2, 2), P(1, 1))) == "1 of the 16 and 1 others") }
    @Test fun roundingAddsUp() { repeat(5000) { val a = any(); val b = any(); val c = any(); val ps = Ball.corners(a, b, c); assertEquals(ps.sum().roundToInt(), fair(ps).sum()); assertTrue(fair(ps).zip(ps).all { (n, x) -> abs(n - x) <= 1 }) }; assertEquals("−1,234.5", num(-1234.5)); assertEquals("0", num(-0.01)); assertEquals("12,400", num(12400.0)) }

    // ---------------------------------------------------------------- the game

    @Test fun theCheckedBoard() { val nine = Orders.every(5).filter { Orders.city(it).last() == P(3, 0) }; assertEquals(9, nine.size); assertEquals(6, nine.map { Orders.moon(it).last() }.toSet().size); val home = nine.filter { Orders.moon(it).last() == Post.HOME }; assertEquals(listOf(listOf(Tile.ON, Tile.RIGHT, Tile.ON, Tile.ON, Tile.RIGHT)), home)
        assertEquals(listOf(P(0, 0), P(0, 1), P(1, 1), P(2, 1), P(3, 1), P(3, 0)), Orders.city(home[0])); assertEquals(listOf(Post.HOME, Post.TOP, Post.RIGHT, Post.LOW, Post.LEFT, Post.HOME), Orders.moon(home[0])); assertEquals(5, Orders.shortest(P(3, 0), Post.HOME)!!.size); assertEquals("both", outcome(Boards.SPARE, home[0])); assertEquals("moon only", outcome(Boards.SPARE, listOf(Tile.ON, Tile.RIGHT, Tile.RIGHT))) }
    @Test fun everyBoardCanBeWon() { for (level in 1..5) { var spare = 0; val sizes = HashSet<Int>(); repeat(300) { val b = Boards.of(rng, level); if (b === Boards.SPARE) spare++; val a = b.answer; sizes += a.size; assertEquals(b.slots, a.size); assertEquals(true to true, b.hits(a)); assertEquals(level == 1, b.city == null); assertEquals(level == 5, b.blank && b !== Boards.SPARE || level == 5 && b === Boards.SPARE); assertEquals(b.slots, (1..7).first { Orders.serving(it, b.city, b.moon).isNotEmpty() }); if (level > 1) assertEquals(b.slots, Orders.shortest(b.city, b.moon)!!.size) else assertTrue("${b.moon}", b.moon == Post.HOME && b.slots == 3 || b.moon != Post.HOME && b.slots == 2); val q = evidence(b); assertEquals(outcome(b, a), q.answer); assertTrue(q.luck < 0.4); if (b.city != null) assertEquals("city only", q.bugAnswers[Bug.FLAT]) }; assertTrue("level $level fell back $spare times", spare < 10); assertEquals(listOf(setOf(2, 3), setOf(3), setOf(4), setOf(5), setOf(3, 4, 5))[level - 1], sizes) }; assertEquals(1, Boards.level(0.0)); assertEquals(6, Boards.level(1.0)); var no = 0; for (x in -3..3) for (y in -3..3) for (p in Post.ALL) if (Orders.shortest(P(x, y), p) == null) no++; assertTrue("$no places beat Ella", no in 1..200); assertNull(Orders.shortest(P(9, 9), Post.HOME)) }
    @Test fun guessingRarelyWins() { val r = Random(5); var won = 0; var city = 0; repeat(4000) { val b = Boards.of(r, 4); val o = List(b.slots) { Tile.entries.random(r) }; if (outcome(b, o) == "both") won++; if (outcome(b, o) == "city only") city++ }; assertTrue("$won", won < 80); assertTrue(max(city, 0) < 600) }
}
