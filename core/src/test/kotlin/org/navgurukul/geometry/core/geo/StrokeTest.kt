package org.navgurukul.geometry.core.geo

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/** Fingers are simulated: they wobble, bow, cut corners, start anywhere, go either way, stop short or run on, lift between sides, and touch the glass unevenly. */
class StrokeTest {
    private val r = Random(41)
    private fun Random.of(a: Double, b: Double) = nextDouble(a, b)

    /** Ink along a clean path. [shake] is the wobble as a share of [size], [cut] how much of each corner is rounded off (share of the shorter side beside it). */
    private fun ink(path: List<P>, size: Double, shake: Double = 0.01, cut: Double = 0.0): List<P> {
        val round = ArrayList<P>(); path.forEachIndexed { i, p -> if (cut < 0.005 || i == 0 || i == path.size - 1) round += p else { val c = cut * minOf(p far path[i - 1], p far path[i + 1]); val a = p + (path[i - 1] - p).unit * c; val b = p + (path[i + 1] - p).unit * c; for (k in 0..6) { val t = k / 6.0; round += along(along(a, p, t), along(p, b, t), t) } } }
        val waves = List(3) { Triple(r.of(1.0, 5.0), r.of(0.0, 6.3), r.of(0.0, 360.0)) }; val all = (1 until round.size).sumOf { round[it - 1] far round[it] }; val out = ArrayList<P>(); var gone = 0.0; var next = 0.0
        for (i in 1 until round.size) { val d = round[i - 1] far round[i]; while (next <= gone + d) { val q = if (d == 0.0) round[i] else along(round[i - 1], round[i], (next - gone) / d); val t = next / all
                out += q + waves.map { (f, a, w) -> P.polar(shake * size * 0.8 * sin(2 * PI * f * t + a), w) }.reduce(P::plus) + P.polar(r.of(0.0, 0.003) * size, r.of(0.0, 360.0)); next += size * r.of(0.008, 0.05) }; gone += d }
        return out + round.last() }
    /** One stroke round a closed outline, from any place, either way, ending [over] sizes past the start (below 0: short of it). */
    private fun loop(ps: List<P>, size: Double, over: Double, shake: Double, cut: Double): List<P> { val q = if (r.nextBoolean()) ps else ps.reversed(); val s = r.nextInt(q.size); val t = if (r.nextInt(3) == 0) 0.0 else r.of(0.1, 0.9); val a = along(q[s], q[(s + 1) % q.size], t)
        val path = arrayListOf(a); for (i in 1..q.size) path += q[(s + i) % q.size]; if (t > 0) path += a
        if (over > 0) { val n = path[if (t > 0) path.size - 1 else 1].let { if (t > 0) q[(s + 1) % q.size] else it }; path += a + (n - a).unit * minOf(over * size, 0.8 * (n far a)) } else if (over < 0) { val b = path[path.size - 2]; path[path.size - 1] = a + (b - a).unit * minOf(-over * size, 0.8 * (a far b)) }
        return ink(path, size, shake, cut) }
    private fun big(ps: List<P>) = kotlin.math.hypot(ps.maxOf { it.x } - ps.minOf { it.x }, ps.maxOf { it.y } - ps.minOf { it.y })
    /** Each side its own stroke, any order, any direction, ends a little off. */
    private fun sides(ps: List<P>, size: Double, shake: Double) = ps.indices.map { i -> val a = ps[i]; val b = ps[(i + 1) % ps.size]; val u = (b - a).unit; val l = minOf(size * 0.06, (a far b) * 0.15); listOf(a - u * r.of(-l, l), b + u * r.of(-l, l)).let { if (r.nextBoolean()) it else it.reversed() } }.shuffled(r).map { ink(it, size, shake) }
    private fun placed(ps: List<P>) = Move.spin(P.O, r.of(0.0, 360.0)).let { m -> val k = Math.pow(10.0, r.of(-2.0, 3.0)); m.apply(ps).map { P(it.x * k + 50 * k, it.y * k - 20 * k) } }
    private fun round(c: P, a: Double, b: Double, tilt: Double, from: Double, sweep: Double, drift: Double) = List(120) { val t = it / 119.0; val q = P.polar(1.0, from + sweep * t); c + spin(P(q.x * a, q.y * b), P.O, tilt) * (1 + drift * t) }

    private fun what(d: Drawn) = when (d) { is Drawn.Dot -> "dot"; is Drawn.Line -> "line"; is Drawn.Arc -> "arc"; is Drawn.Round -> "circle"; is Drawn.Poly -> (if (d.closed) "closed " else "open ") + d.ps.size; is Drawn.Scribble -> "scribble" }
    /** How far the corners read are from the corners meant, as a share of the size, whatever corner comes first. */
    private fun miss(a: List<P>, b: List<P>, size: Double) = if (a.size != b.size) 1.0 else (a.indices.flatMap { s -> listOf(List(a.size) { a[(s + it) % a.size] }, List(a.size) { a[(s - it).mod(a.size)] }) }).minOf { o -> o.indices.maxOf { o[it] far b[it] } } / size
    private fun rate(name: String, want: String, n: Int, least: Double, draw: () -> List<List<P>>) { val got = HashMap<String, Int>(); repeat(n) { val d = read(draw()); got.merge(what(d), 1, Int::plus) }; val share = (got[want] ?: 0) / n.toDouble(); println("SAY $name: ${"%.3f".format(share)} $got"); if (share < least) bad += "$name $share $got" }
    private val bad = ArrayList<String>()
    private val shapes = listOf(Kind.TRIANGLE to 3, Kind.RIGHT to 3, Kind.ISOSCELES to 3, Kind.OBTUSE to 3, Kind.SQUARE to 4, Kind.RECTANGLE to 4, Kind.RHOMBUS to 4, Kind.PARALLELOGRAM to 4, Kind.TRAPEZIUM to 4, Kind.KITE to 4, Kind.QUADRILATERAL to 4)

    @Test fun readsWobblyPolygons() { for ((k, n) in shapes) { rate("$k", "closed $n", 200, .98) { val q = placed(make(k, r)); val s = big(q); listOf(loop(q, s, r.of(-.07, .08), r.of(0.0, .012), r.of(0.0, .15))) }; rate("$k in $n strokes", "closed $n", 200, .97) { val q = placed(make(k, r)); val s = big(q); sides(q, s, r.of(0.0, .008)) } }
        for (n in 5..6) { rate("regular $n", "closed $n", 200, .95) { val q = placed(make(Kind.REGULAR, r, n = n)); val s = big(q); listOf(loop(q, s, r.of(-.06, .06), r.of(0.0, .009), r.of(0.0, .1))) }; rate("$n in strokes", "closed $n", 200, .93) { val q = placed(make(Kind.REGULAR, r, n = n)); sides(q, big(q), r.of(0.0, .006)) } }
        rate("dent", "closed 4", 400, .95) { val q = placed(make(Kind.CONCAVE, r, n = 4)); listOf(loop(q, big(q), r.of(-.06, .06), r.of(0.0, .009), r.of(0.0, .1))) }
        assertTrue(bad.joinToString("\n"), bad.isEmpty()) }
    @Test fun readsWobblyRoundThings() { rate("circle", "circle", 800, .98) { val q = placed(round(P(1, 2), 1.0, r.of(.8, 1.0), r.of(0.0, 360.0), r.of(0.0, 360.0), r.of(340.0, 395.0) * (if (r.nextBoolean()) 1 else -1), r.of(-.06, .06))); listOf(ink(q, big(q), r.of(0.0, .012))) }
        rate("circle in 2 strokes", "circle", 500, .96) { val q = placed(List(120) { P.polar(1.0, it * 3.0) } + P(1, 0)); val s = big(q); val a = r.nextInt(30, 90); listOf(ink(q.take(a + 3), s, r.of(0.0, .008)), ink(q.drop(a).let { if (r.nextBoolean()) it else it.reversed() }, s, r.of(0.0, .008))) }
        rate("twice round", "circle", 300, .95) { val q = placed(round(P.O, 1.0, r.of(.85, 1.0), 0.0, r.of(0.0, 360.0), r.of(690.0, 740.0), r.of(-.04, .04))); listOf(ink(q, big(q), r.of(0.0, .01))) }
        rate("arc", "arc", 1000, .95) { val q = placed(round(P.O, 1.0, 1.0, 0.0, r.of(0.0, 360.0), r.of(60.0, 280.0) * (if (r.nextBoolean()) 1 else -1), 0.0)); listOf(ink(q, big(q), r.of(0.0, .01))) }
        assertTrue(bad.joinToString("\n"), bad.isEmpty()) }
    @Test fun readsLinesAndBends() { rate("line", "line", 800, .985) { val q = placed(listOf(P(0, 0), P(r.of(.3, 3.0), 0.0) + P(0.0, r.of(-.03, .03)))); listOf(ink(q, big(q), r.of(0.0, .015))) }
        rate("line there and back", "line", 300, .95) { val q = placed(listOf(P(0, 0), P(4, 0), P(r.of(-.2, .4), .05))); listOf(ink(q, big(q), r.of(0.0, .01))) }
        rate("line in 2 strokes", "line", 300, .95) { val q = placed(listOf(P(0, 0), P(2, 0), P(2.1, 0.01), P(4, 0))); listOf(ink(q.take(2), big(q), r.of(0.0, .006)), ink(q.drop(2), big(q), r.of(0.0, .006))) }
        rate("angle", "open 3", 800, .97) { val d = r.of(20.0, 145.0); val q = placed(listOf(P.polar(r.of(.6, 1.0), 0.0), P.O, P.polar(r.of(.6, 1.0), d))); listOf(ink(q, big(q), r.of(0.0, .01), r.of(0.0, .1))) }
        rate("angle in 2 strokes", "open 3", 800, .95) { val d = r.of(25.0, 145.0); val q = placed(listOf(P.polar(r.of(.6, 1.0), 0.0), P.O, P.polar(r.of(.6, 1.0), d))); listOf(ink(listOf(q[0], q[1]), big(q), r.of(0.0, .006)), ink(listOf(q[1], q[2]), big(q), r.of(0.0, .006)).let { if (r.nextBoolean()) it else it.reversed() }) }
        rate("zigzag", "open 4", 600, .95) { val q = placed(listOf(P(0, 0), P(2, 3), P(4, 0), P(r.of(5.0, 7.0), r.of(2.0, 3.5)))); listOf(ink(q, big(q), r.of(0.0, .01), r.of(0.0, .1))) }
        rate("open box", "open 4", 600, .95) { val q = placed(listOf(P(0, 3), P(0, 0), P(r.of(3.0, 5.0), 0.0), P(r.of(3.0, 5.0), r.of(2.0, 3.0)))); listOf(ink(q, big(q), r.of(0.0, .01), r.of(0.0, .1))) }
        assertTrue(bad.joinToString("\n"), bad.isEmpty()) }
    /** Someone who leaves a clear gap on purpose is saying "this is not closed". */
    @Test fun aClearGapIsOpenASlipIsNot() { rate("clear gap", "open 4", 300, .95) { val q = placed(make(Kind.EQUILATERAL, r)); val s = big(q); listOf(ink(listOf(along(q[0], q[1], .28), q[1], q[2], q[0]), s, r.of(0.0, .008))) }; rate("slip", "closed 3", 300, .97) { val q = placed(make(Kind.EQUILATERAL, r)); val s = big(q); listOf(ink(listOf(along(q[0], q[1], .08), q[1], q[2], q[0]), s, r.of(0.0, .008))) }; assertTrue(bad.joinToString("\n"), bad.isEmpty()) }
    @Test fun cornersLandWhereTheyWereMeant() { val off = ArrayList<Double>(); repeat(1500) { val (k, _) = shapes.random(r); val q = placed(make(k, r)); val s = big(q); val d = read(listOf(loop(q, s, r.of(-.06, .06), r.of(0.0, .008), r.of(0.0, .15)))); if (d is Drawn.Poly && d.ps.size == q.size) off += miss(d.ps, q, s) }; off.sort(); println("SAY corners off: half ${"%.4f".format(off[off.size / 2])}, 95% ${"%.4f".format(off[off.size * 95 / 100])}"); assertTrue(off[off.size / 2] < .015); assertTrue(off[off.size * 95 / 100] < .04) }
    @Test fun aClearerDrawingIsSurer() { fun mean(shake: Double) = List(300) { val q = placed(make(Kind.TRIANGLE, r)); read(listOf(loop(q, big(q), 0.0, shake, .05))).sure }.average()
        val a = mean(.002); val b = mean(.012); val c = mean(.03); println("SAY sure $a $b $c"); assertTrue(a > .9 && a > b && b > c); for (x in listOf(a, b, c)) assertTrue(x in 0.0..1.0) }
    /** Worse than most real hands: heavy shaking, very round corners, thin figures, quick flicks with few touch points, hooks where the finger lands. */
    @Test fun readsPoorDrawingsToo() { fun one(k: Kind, shake: Double, cut: Double) = placed(make(k, r)).let { listOf(loop(it, big(it), r.of(-.08, .1), shake, cut)) }
        for ((k, n) in listOf(Kind.TRIANGLE to 3, Kind.SQUARE to 4, Kind.PARALLELOGRAM to 4)) { rate("shaky $k", "closed $n", 200, .8) { one(k, .02, .1) }; rate("round-cornered $k", "closed $n", 200, .85) { one(k, .006, .25) } }
        rate("cut corner", "closed 4", 300, .93) { val q = placed(nearly(Kind.TRIANGLE, r)); listOf(loop(q, big(q), r.of(-.05, .06), .005, .05)) }; rate("cut box", "closed 5", 300, .93) { val q = placed(nearly(Kind.QUADRILATERAL, r)); listOf(loop(q, big(q), r.of(-.05, .06), .005, .05)) }
        rate("thin box", "closed 4", 200, .9) { val q = placed(listOf(P(0, 0), P(7, 0), P(7, 1), P(0, 1))); listOf(loop(q, big(q), r.of(-.02, .03), .004, .1)) }; rate("thin triangle", "closed 3", 200, .9) { val q = placed(listOf(P(0, 0), P(7, 0), P(5, 1.6))); listOf(loop(q, big(q), r.of(-.02, .03), .004, .05)) }
        rate("quick flick", "closed 3", 200, .9) { val q = placed(make(Kind.TRIANGLE, r)); val s = big(q); listOf(ink(q + q[0], s, .004).let { l -> l.filterIndexed { i, p -> i % 3 == 0 || i == l.size - 1 || q.any { it far p < .03 * s } } }) }
        rate("hooks", "closed 3", 200, .9) { val q = placed(make(Kind.TRIANGLE, r)); val s = big(q); val l = ink(q + q[0], s, .005, .05); listOf(listOf(l[0] + P.polar(.04 * s, r.of(0.0, 360.0))) + l + (l.last() + P.polar(.04 * s, r.of(0.0, 360.0)))) }
        rate("squashed circle", "circle", 200, .9) { val q = placed(round(P.O, 1.0, .65, 0.0, r.of(0.0, 360.0), 362.0, .02)); listOf(ink(q, big(q), .008)) }; rate("octagon", "closed 8", 200, .8) { val q = placed(make(Kind.REGULAR, r, n = 8)); listOf(loop(q, big(q), .0, .004, .05)) }; rate("heptagon", "closed 7", 200, .8) { val q = placed(make(Kind.REGULAR, r, n = 7)); listOf(loop(q, big(q), .0, .005, .05)) }
        rate("shaky line", "line", 200, .9) { val q = placed(listOf(P(0, 0), P(3, 0))); listOf(ink(q, big(q), .018)) }; rate("shaky circle", "circle", 200, .85) { val q = placed(round(P.O, 1.0, .9, 0.0, r.of(0.0, 360.0), 365.0, .03)); listOf(ink(q, big(q), .02)) }
        assertTrue(bad.joinToString("\n"), bad.isEmpty()) }
    @Test fun scribblesAreNotShapes() { rate("scribble", "scribble", 600, .9) { var p = P.O; var d = r.of(0.0, 360.0); val q = placed(List(140) { d += r.of(-55.0, 55.0); p = p + P.polar(1.0, d) - p * 0.03; p }); listOf(q) }; assertTrue(bad.joinToString("\n"), bad.isEmpty()) }
    @Test fun oddInputNeverCrashes() { assertTrue(read(emptyList()) is Drawn.Scribble)
        assertTrue(read(listOf(emptyList())) is Drawn.Scribble)
        assertEquals(P(3, 4), (read(listOf(listOf(P(3, 4)))) as Drawn.Dot).at)
        assertTrue(read(listOf(listOf(P(3, 4), P(3, 4), P(3, 4)))) is Drawn.Dot)
        assertTrue(read(listOf(listOf(P(0, 0), P(1, 1), P(2, 0))), tap = 5.0) is Drawn.Dot)
        assertTrue(read(listOf(listOf(P(0, 0), P(100, 50)))) is Drawn.Line)
        assertTrue(read(listOf(listOf(P(0, 0), P(Double.NaN, 1.0), P(5, 0)))) is Drawn.Line)
        repeat(1200) { val s = List(r.nextInt(1, 5)) { List(r.nextInt(0, 9)) { P(r.nextInt(4), r.nextInt(4)) } }; for (d in reads(s)) { assertTrue(d.sure in 0.0..1.0); assertTrue(d.tidy().all { it.x.isFinite() && it.y.isFinite() }) }; readEach(s) } }
    @Test fun severalFiguresOnOneSheet() { var good = 0; repeat(400) { val d = r.of(25.0, 90.0); val q = placed(listOf(P(-1, 0), P(1, 0), P.polar(1.0, d + 180), P.polar(1.0, d))); val got = readEach(listOf(ink(q.take(2), big(q), .005), ink(q.drop(2), big(q), .005))); if (got.size == 2 && got.all { it is Drawn.Line }) good++ }; println("SAY cross $good"); assertTrue(good > 385)
        val two = readEach(listOf(ink(listOf(P(0, 0), P(9, 0)), 9.0), ink(listOf(P(0, 2), P(9, 2)), 9.0))); assertEquals(2, two.size); assertTrue(two.all { it is Drawn.Line }) }
    @Test fun keepsDirectionAndSweep() { repeat(300) { val a = r.of(0.0, 360.0); val w = r.of(70.0, 260.0) * (if (r.nextBoolean()) 1 else -1); val q = List(80) { P(5, 6) + P.polar(3.0, a + w * it / 79) }; val d = read(listOf(q)) as Drawn.Arc; assertEquals(w, d.sweep, 1.0); assertEquals(3.0, d.circle.r, .02); assertTrue(d.circle.c.near(P(5, 6), .02)); assertTrue(d.tidy().first().near(q[0], .05) && d.tidy().last().near(q.last(), .05)) }
        val l = read(listOf(ink(listOf(P(0, 0), P(100, 0)), 100.0, .004))) as Drawn.Line; assertTrue(l.a.x < 5 && l.b.x > 95); val c = read(listOf(List(100) { P(2, 3) + P.polar(4.0, it * 3.6) })) as Drawn.Round; assertEquals(4.0, c.circle.r, .03); assertEquals(1.0, c.oval, .01); assertTrue(c.sure > .95) }
}
