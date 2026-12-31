package org.navgurukul.geometry.g38

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.core.geo.angle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// The three grounds (a ball, a town of straight streets, a flat yard), worked out by our own small geometry: the shared Figure and Reasoner know flat ground only.

/** The wrong rules. Their ids are saved on phones: never rename one. */
internal object Bug {
    const val TOTAL = "always-180"; const val APART = "stay-apart"; const val FLAT = "flat-walk"; const val ROW = "row-is-straight"
    const val SIZE = "size-free"; const val CROW = "crow-flies"; const val RING = "round-ring"; const val FALLS = "all-falls"
    val ALL = listOf(TOTAL, APART, FLAT, ROW, SIZE, CROW, RING, FALLS)
}

internal const val RAD = PI / 180
internal fun sind(d: Double) = sin(d * RAD)
internal fun cosd(d: Double) = cos(d * RAD)

/** A ball of radius 1. Lengths along it are in degrees; the small moon of this topic is 400 m round, so 100 m is a quarter. */
internal object Ball {
    const val ROUND = 400.0
    fun deg(metres: Double, round: Double = ROUND) = metres * 360 / round
    fun metres(deg: Double, round: Double = ROUND) = deg * round / 360
    /** How far apart two places are along the ground, in degrees. */
    fun gap(a: V3, b: V3) = atan2((a cross b).len, a dot b) / RAD
    /** The way to face at [from] to go straight to [to]. Null for the same place and for the one exactly opposite, where every way will do. */
    fun ahead(from: V3, to: V3): V3? { val t = to - from * (from dot to); return if (t.len < 1e-9) null else t.unit }
    /** Straight on from [from], facing [ahead]. */
    fun on(from: V3, ahead: V3, deg: Double) = from * cosd(deg) + ahead * sind(deg)
    /** The corner at [v] between the straight ways to [a] and [b]. */
    fun corner(a: V3, v: V3, b: V3): Double { val s = ahead(v, a) ?: return 0.0; val t = ahead(v, b) ?: return 0.0; return atan2((s cross t).len, s dot t) / RAD }
    fun corners(a: V3, b: V3, c: V3) = listOf(corner(b, a, c), corner(c, b, a), corner(a, c, b))
    /** Each corner of a triangle with three sides of [side] degrees. */
    fun equal(side: Double) = acos((cosd(side) / (1 + cosd(side))).coerceIn(-1.0, 1.0)) / RAD
    /** Two start [gap] metres apart on one road and go [on] metres square to it, on the same side. How far apart are they then, in metres? */
    fun apart(gap: Double, on: Double, round: Double = ROUND) = metres(2 * asin((abs(cosd(deg(on, round))) * sind(deg(gap, round) / 2)).coerceIn(-1.0, 1.0)) / RAD, round)
    /** How far up someone stands who faced along the row [row]° up and went [on]° straight on. */
    fun height(row: Double, on: Double) = asin((sind(row) * cosd(on)).coerceIn(-1.0, 1.0)) / RAD
    /** The total of the corners of a patch that covers this share of the ball. */
    fun total(share: Double) = 180 + 720 * share
}

/** Whole numbers for [parts] that add up to the whole number nearest to their true sum, so that a sum on the screen is never wrong by a rounding. */
internal fun fair(parts: List<Double>): List<Int> { val low = parts.map { floor(it + 1e-9).toInt() }; val more = parts.sum().roundToInt() - low.sum()
    val best = parts.indices.sortedByDescending { parts[it] - low[it] }.take(more).toSet(); return low.mapIndexed { i, n -> if (i in best) n + 1 else n } }
/** "1 block", "2.5 blocks". */
internal fun blocks(x: Double) = num(x).let { if (it == "1") "1 block" else "$it blocks" }
/** A number as the app writes it: whole when it is whole, else with [places] places at most. */
internal fun num(x: Double, places: Int = 1): String { var k = 1.0; repeat(places) { k *= 10 }; val r = Math.round(x * k) / k + 0.0; val s = if (r == floor(r)) abs(r).toLong().toString() else abs(r).toString()
    val whole = s.substringBefore('.'); val tail = if ('.' in s) "." + s.substringAfter('.') else ""; return (if (r < 0) "−" else "") + (if (whole.length > 3) whole.reversed().chunked(3).joinToString(",").reversed() else whole) + tail }

/** How a ball is looked at: which way in the ball's own space is right, up and towards the eye on the screen. */
internal class Aim(val right: V3, val up: V3, val out: V3) {
    /** The way the screen direction [way] (degrees anticlockwise from the right) points for someone in the middle. */
    fun heading(way: Double) = right * cosd(way) + up * sind(way)
    /** The ground pulled so that whoever stands in the middle goes [deg] in the screen direction [way]. The picture itself never twists. */
    fun go(way: Double, deg: Double): Aim { val c = cosd(way); val s = sind(way); val h = right * c + up * s; val n = up * c - right * s; val h2 = h * cosd(deg) - out * sind(deg)
        return Aim(h2 * c - n * s, h2 * s + n * c, out * cosd(deg) + h * sind(deg)) }
    /** The place [p] brought to the middle by the shortest roll; [part] of the way. */
    fun to(p: V3, part: Double = 1.0): Aim { val x = p dot right; val y = p dot up; val far = Ball.gap(out, p); return if (far < 1e-7) this else go(if (abs(x) + abs(y) < 1e-9) 90.0 else atan2(y, x) / RAD, far * part) }
    /** Rolled by a finger that moved ([x], [y]) pixels, y down, on a ball of [r] pixels: the ground goes with the finger. */
    fun rolled(x: Float, y: Float, r: Float): Aim { val l = hypot(x, y); return if (l < 0.01f) this else go(atan2(y.toDouble(), -x.toDouble()) / RAD, l / r / RAD) }
    /** The picture turned anticlockwise on the screen. */
    fun turned(deg: Double) = Aim(right * cosd(deg) - up * sind(deg), up * cosd(deg) + right * sind(deg), out)
    /** What lies under a place on the screen, given in radii from the middle. Beyond the edge it is the nearest place on the edge. */
    fun under(x: Double, y: Double): V3 { val r = hypot(x, y); val k = if (r > 1) 1 / r else 1.0; val u = x * k; val v = y * k; return (right * u + up * v + out * sqrt((1 - u * u - v * v).coerceAtLeast(0.0))).unit }
    companion object { val HOME = Aim(V3.X, V3.Y, V3.Z)
        fun random(rng: Random) = HOME.go(rng.nextDouble(360.0), rng.nextDouble(180.0)).turned(rng.nextDouble(360.0)) }
}
/** The place [deg] away from the middle of [Aim.HOME], in the screen direction [way]. */
internal fun spot(way: Double, deg: Double) = V3(sind(deg) * cosd(way), sind(deg) * sind(way), cosd(deg))

/** One straight walk that has been painted on a ball. */
internal class Leg(val from: V3, val ahead: V3, val deg: Double) { val end get() = Ball.on(from, ahead, deg) }

// ---------------------------------------------------------------- a town of straight streets: only 'how far' is different

internal object Town {
    fun far(a: P, b: P) = abs(a.x - b.x) + abs(a.y - b.y)
    /** Every crossing exactly [r] blocks from the well. */
    fun ring(r: Int): List<P> = (-r..r).flatMap { x -> (-r..r).map { y -> P(x, y) } }.filter { far(P.O, it).roundToInt() == r }
    /** The crossings that someone picks who measures as the crow flies: their straight distance comes to [r] when rounded. */
    fun round(r: Int): List<P> = (-r - 1..r + 1).flatMap { x -> (-r - 1..r + 1).map { y -> P(x, y) } }.filter { it.len.roundToInt() == r }
    /** How many different shortest ways there are. */
    fun ways(a: P, b: P): Int { val x = abs(a.x - b.x).roundToInt(); val y = abs(a.y - b.y).roundToInt(); var n = 1L; for (i in 1..x) n = n * (y + i) / i; return n.toInt() }
    /** One of them: [n] says which. It goes across at some streets and up at the others. */
    fun way(a: P, b: P, n: Int): List<P> { val x = (b.x - a.x).roundToInt(); val y = (b.y - a.y).roundToInt(); val at = if (x == 0) 0 else n * 5 % (abs(x) + 1); val high = if (y == 0) 0 else n * 3 % (abs(y) + 1); val sx = if (x < 0) -1 else 1; val sy = if (y < 0) -1 else 1
        val p = P(a.x + sx * at, a.y); val q = P(p.x, a.y + sy * high); val r = P(b.x, q.y); return listOf(a, p, q, r, b).fold(emptyList()) { l, s -> if (l.isNotEmpty() && l.last().near(s)) l else l + s } }
}

// ---------------------------------------------------------------- facts from the learner's own Rule Book, and which ground they stand on

internal enum class Ground { MOON, TOWN, YARD }

/** A fact that is true on paper. [moon] and [town]: whether it still stands there. LogicTest tries each of them on thousands of drawings. */
internal enum class Fact(val id: String, val page: String, val moon: Boolean, val town: Boolean) {
    TOTAL("three-corners", "The three corners of a triangle total 180°", false, true),
    NEVER("never-meet", "Two lines square to one road never meet", false, true),
    DETOUR("detour", "A detour is never shorter", true, true),
    EQUAL("equal-sides", "Two equal sides give two equal corners", true, false),
    CROSS("crossing", "Opposite corners at a crossing are equal", true, true),
    SQUARES("squares", "a² + b² = c² at a square corner", false, false),
    ONE("one-way", "There is only one shortest way", false, false),
    FAIR("fair-line", "Places equally far from two spots make one line", true, false),
    SIZE("any-size", "A triangle can grow and keep its corners", false, true);

    fun stands(g: Ground) = when (g) { Ground.MOON -> moon; Ground.TOWN -> town; Ground.YARD -> true }
    /** Why, in a few words. */
    fun why(g: Ground) = if (g == Ground.MOON) when (this) { TOTAL -> "On a ball the three corners always pass 180°."; NEVER -> "Nobody turned, and they 'meet' a quarter of the way round."; DETOUR -> "Going by C is never shorter, whatever the ground."
        EQUAL -> "Swap the two halves, and nothing changes."; CROSS -> "Each one makes half a turn with the same neighbour."; SQUARES -> "On a ball c comes out too 'short'."
        ONE -> "To the place exactly opposite, 'every' way is as short."; FAIR -> "The fair places still lie on one straight path."; SIZE -> "Grow it, and every corner 'opens'." }
        else when (this) { EQUAL -> "Both sides are 4 blocks, yet the corners 'differ'."; SQUARES -> "By street c is a + b, and that is too 'long'."; ONE -> "Many zigzags are equally short."; FAIR -> "The fair crossings fill whole 'patches'."; DETOUR -> "Going by C is never shorter, whatever the ground."
        NEVER -> "Lines are as on paper: the gap stays."; else -> "Corners are as on paper: only 'how far' changed." }
}

/** What a drawing shows about a page: two readings, and whether the page holds for this drawing. */
internal class Read(val left: String, val right: String, val holds: Boolean)
/** One drawing on some ground: its points, and for some pages one more number that the finger changes. */
internal class Sketched<T>(val ps: List<T>, val t: Double = 0.0)

/** Drawings that try to break a page. [steps] are ready ones for someone who would rather tap than drag; each goes a little further. */
internal interface Breaker<T> { val fact: Fact; val steps: List<Sketched<T>>; /** Points a finger can take; the others stand fast. */ val free: Set<Int>
    /** The finger brings point [i] to [to], and the rest obeys the page's conditions. */ fun pull(d: Sketched<T>, i: Int, to: T): Sketched<T>
    fun read(d: Sketched<T>): Read
    /** Not points but one number is changed by the finger: how far on, how wide or how big, from the first to the last. */ val dial: ClosedFloatingPointRange<Double>? }

internal class OnMoon(override val fact: Fact) : Breaker<V3> {
    override val dial = when (fact) { Fact.NEVER -> 0.0..100.0; Fact.CROSS -> 25.0..155.0; Fact.SIZE -> 15.0..110.0; else -> null }
    override val free = when (fact) { Fact.TOTAL -> setOf(0, 1, 2); Fact.DETOUR, Fact.FAIR -> setOf(2); Fact.EQUAL, Fact.SQUARES -> setOf(1, 2); Fact.ONE -> setOf(1); else -> emptySet() }
    override val steps: List<Sketched<V3>> = when (fact) {
        Fact.TOTAL -> listOf(16.0, 30.0, 45.0, 54.7356).map { r -> Sketched(listOf(spot(90.0, r), spot(210.0, r), spot(330.0, r))) }
        Fact.NEVER -> listOf(0.0, 50.0, 100.0).map { Sketched(road, it) }
        Fact.DETOUR -> listOf(spot(80.0, 42.0), spot(75.0, 20.0), spot(260.0, 50.0), spot(20.0, 60.0)).map { Sketched(listOf(spot(195.0, 48.0), spot(-5.0, 46.0), it)) }
        Fact.EQUAL -> listOf(Triple(40.0, 200.0, 250.0), Triple(70.0, 190.0, 260.0), Triple(62.0, 215.0, 330.0), Triple(30.0, 180.0, 300.0)).map { (r, a, b) -> Sketched(listOf(TOP, turnTo(a, r), turnTo(b, r))) }
        Fact.CROSS -> listOf(60.0, 100.0, 35.0, 140.0).map { Sketched(listOf(spot(20.0, 8.0)), it) }
        Fact.SQUARES -> listOf(22.0 to 22.0, 30.0 to 40.0, 60.0 to 50.0, 75.0 to 75.0).map { (a, b) -> legs(a, b) }
        Fact.ONE -> listOf(spot(0.0, 12.0), spot(20.0, 60.0), spot(0.0, 90.0)).map { Sketched(listOf(spot(180.0, 90.0), it)) }
        Fact.FAIR -> listOf(spot(60.0, 40.0), spot(90.0, 45.0), spot(90.0, 5.0), spot(270.0, 60.0)).map { Sketched(listOf(spot(180.0, 34.0), spot(0.0, 34.0), it)) }
        Fact.SIZE -> listOf(30.0, 50.0, 75.0, 100.0).map { Sketched(emptyList(), it) } }
    override fun pull(d: Sketched<V3>, i: Int, to: V3): Sketched<V3> = when (fact) {
        Fact.EQUAL -> { val far = Ball.gap(TOP, to).coerceIn(14.0, 95.0); val h = Ball.ahead(TOP, to) ?: V3.X; val j = 3 - i; val o = Ball.ahead(TOP, d.ps[j]) ?: V3.X; Sketched(List(3) { if (it == 0) TOP else if (it == i) Ball.on(TOP, h, far) else Ball.on(TOP, o, far) }) }
        Fact.SQUARES -> { val u = if (i == 1) V3.X else V3.Y; val r = (atan2(to dot tangent(u), to dot LOW) / RAD).coerceIn(9.0, 80.0); val a = Ball.metres(Ball.gap(LOW, d.ps[1])); val b = Ball.metres(Ball.gap(LOW, d.ps[2])); val m = Ball.metres(r).roundToInt().toDouble(); if (i == 1) legs(m, b) else legs(a, m) }
        Fact.ONE -> { val o = -d.ps[0]; Sketched(listOf(d.ps[0], if (Ball.gap(to, o) < 9) o else if (Ball.gap(to, d.ps[0]) < 15) d.ps[1] else to)) }
        Fact.FAIR -> { val a = Ball.gap(to, d.ps[0]); val b = Ball.gap(to, d.ps[1]); Sketched(listOf(d.ps[0], d.ps[1], if (abs(a - b) < 5) V3(0.0, to.y, to.z).unit else to)) }
        else -> Sketched(d.ps.mapIndexed { k, p -> if (k == i) to else p }, d.t) }
    override fun read(d: Sketched<V3>): Read = when (fact) {
        Fact.TOTAL -> { val c = Ball.corners(d.ps[0], d.ps[1], d.ps[2]); val f = fair(c); Read("${f[0]}° + ${f[1]}° + ${f[2]}°", "${f.sum()}°", c.sum() < 180.5) }
        Fact.NEVER -> { val g = Ball.apart(50.0, d.t); Read("${num(d.t, 0)} m on", if (g < 0.5) "they meet" else "${num(g, 0)} m apart", g > 0.5) }
        Fact.DETOUR -> { val s = Ball.gap(d.ps[0], d.ps[1]); val r = Ball.gap(d.ps[0], d.ps[2]) + Ball.gap(d.ps[2], d.ps[1]); Read("straight ${num(Ball.metres(s), 0)} m", "by C ${num(Ball.metres(r), 0)} m", r > s - 1e-6) }
        Fact.EQUAL -> { val b = Ball.corner(d.ps[0], d.ps[1], d.ps[2]); val c = Ball.corner(d.ps[0], d.ps[2], d.ps[1]); Read("corner B ${num(b, 0)}°", "corner C ${num(c, 0)}°", abs(b - c) < 1e-6) }
        Fact.CROSS -> Read("${num(d.t, 0)}°", "opposite ${num(d.t, 0)}°", true)
        Fact.SQUARES -> { val a = Ball.metres(Ball.gap(LOW, d.ps[1])).roundToInt(); val b = Ball.metres(Ball.gap(LOW, d.ps[2])).roundToInt(); val c = Ball.metres(Ball.gap(d.ps[1], d.ps[2])); Read("$a² + $b² = ${num((a * a + b * b).toDouble())}", "c² = ${num(c * c, 0)}", abs(a * a + b * b - c * c) < 0.03 * c * c) }
        Fact.ONE -> { val g = Ball.gap(d.ps[0], d.ps[1]); Read("${num(Ball.metres(g), 0)} m", if (g > 179.9) "every way" else "1 shortest way", g < 179.9) }
        Fact.FAIR -> Read("to A ${num(Ball.metres(Ball.gap(d.ps[2], d.ps[0])), 0)} m", "to B ${num(Ball.metres(Ball.gap(d.ps[2], d.ps[1])), 0)} m", true)
        Fact.SIZE -> { val c = Ball.equal(Ball.deg(d.t)); Read("sides ${num(d.t, 0)} m", "corners ${num(c, 0)}°", c < 62) } }
    companion object { /** The top corner of the equal-sided page, and the square corner of a² + b² = c². */ val TOP = spot(90.0, 38.0); val LOW = spot(225.0, 40.0)
        private val road = listOf(spot(180.0, 22.5), spot(0.0, 22.5))
        private fun tangent(u: V3): V3 { val o = Aim.HOME.to(LOW); return if (u == V3.X) o.right else o.up }
        private fun turnTo(way: Double, r: Double) = Ball.on(TOP, Aim.HOME.to(TOP).heading(way), r)
        private fun legs(a: Double, b: Double) = Sketched(listOf(LOW, Ball.on(LOW, tangent(V3.X), Ball.deg(a)), Ball.on(LOW, tangent(V3.Y), Ball.deg(b))))
        /** The equal-sided triangle with sides of [side] metres, round the middle. */
        fun even(side: Double): List<V3> { val r = asin((2 * sind(Ball.deg(side) / 2) / sqrt(3.0)).coerceIn(0.0, 1.0)) / RAD; return listOf(90.0, 210.0, 330.0).map { spot(it, r) } } }
}

internal class InTown(override val fact: Fact) : Breaker<P> {
    override val dial = when (fact) { Fact.NEVER -> 0.0..6.0; Fact.CROSS -> 25.0..155.0; Fact.SIZE -> 1.0..3.0; else -> null }
    override val free = when (fact) { Fact.TOTAL -> setOf(0, 1, 2); Fact.DETOUR, Fact.FAIR -> setOf(2); Fact.EQUAL, Fact.SQUARES -> setOf(1, 2); Fact.ONE -> setOf(1); else -> emptySet() }
    override val steps: List<Sketched<P>> = when (fact) {
        Fact.TOTAL -> listOf(listOf(P(-1, -1), P(1, -1), P(0, 1)), listOf(P(-3, -2), P(3, -1), P(1, 3)), listOf(P(-3, 3), P(-2, -3), P(3, 0)), listOf(P(0, -3), P(3, 3), P(-3, 2))).map { Sketched(it) }
        Fact.NEVER -> listOf(0.0, 3.0, 6.0).map { Sketched(listOf(P(-2, -3), P(1, -3)), it) }
        Fact.DETOUR -> listOf(P(0, 3), P(1, 0), P(-1, -3), P(3, 3)).map { Sketched(listOf(P(-3, -1), P(2, 1), it)) }
        Fact.EQUAL -> listOf(P(-2, 0) to P(2, 0), P(-1, 1) to P(1, 1), P(-2, 0) to P(3, -1), P(-3, -1) to P(0, 2)).map { (b, c) -> Sketched(listOf(P(0, -2), b, c)) }
        Fact.CROSS -> listOf(60.0, 100.0, 35.0, 140.0).map { Sketched(listOf(P(0, 0)), it) }
        Fact.SQUARES -> listOf(1 to 1, 3 to 1, 3 to 4, 5 to 5).map { (a, b) -> Sketched(listOf(P(-2, -2), P(-2 + a, -2), P(-2, -2 + b))) }
        Fact.ONE -> listOf(P(2, -2), P(2, -1), P(2, 2)).map { Sketched(listOf(P(-2, -2), it)) }
        Fact.FAIR -> listOf(P(0, 0), P(1, -1), P(-1, 1), P(-1, 3), P(-3, 2)).map { Sketched(listOf(P(-1, -1), P(1, 1), it)) }
        Fact.SIZE -> listOf(1.0, 2.0, 3.0).map { Sketched(listOf(P(-1, -1), P(1, -1), P(0, 1)), it) } }
    override fun pull(d: Sketched<P>, i: Int, to: P): Sketched<P> { val p = P(to.x.roundToInt().coerceIn(-3, 3), to.y.roundToInt().coerceIn(-3, 3)); return when (fact) {
        Fact.TOTAL -> { val n = d.ps.mapIndexed { k, q -> if (k == i) p else q }; if (abs((n[1] - n[0]) cross (n[2] - n[0])) < 0.5) d else Sketched(n) }
        Fact.EQUAL -> { val o = d.ps[3 - i]; val q = Town.ring(4).map { it + d.ps[0] }.filter { abs(it.x) <= 4 && it.y <= 3 && abs((it - d.ps[0]) cross (o - d.ps[0])) > 0.5 }.minBy { it far to }; Sketched(d.ps.mapIndexed { k, r -> if (k == i) q else r }) }
        Fact.SQUARES -> { val c = d.ps[0]; Sketched(d.ps.mapIndexed { k, r -> if (k != i) r else if (i == 1) P((to.x.roundToInt()).coerceIn(-1, 3).toDouble(), c.y) else P(c.x, (to.y.roundToInt()).coerceIn(-1, 3).toDouble()) }) }
        else -> if (d.ps.indices.any { it != i && d.ps[it].near(p) } && fact != Fact.DETOUR) d else Sketched(d.ps.mapIndexed { k, q -> if (k == i) p else q }, d.t) } }
    override fun read(d: Sketched<P>): Read = when (fact) {
        Fact.TOTAL -> { val (a, b, c) = d.ps; val f = fair(listOf(angle(b, a, c), angle(c, b, a), angle(a, c, b))); Read("${f[0]}° + ${f[1]}° + ${f[2]}°", "${f.sum()}°", f.sum() == 180) }
        Fact.NEVER -> Read("${num(d.t, 0)} ${if (num(d.t, 0) == "1") "block" else "blocks"} on", "3 apart", true)
        Fact.DETOUR -> { val s = Town.far(d.ps[0], d.ps[1]); val r = Town.far(d.ps[0], d.ps[2]) + Town.far(d.ps[2], d.ps[1]); Read("A to B ${blocks(s)}", "by C ${blocks(r)}", r >= s) }
        Fact.EQUAL -> { val b = angle(d.ps[0], d.ps[1], d.ps[2]); val c = angle(d.ps[0], d.ps[2], d.ps[1]); Read("corner B ${num(b, 0)}°", "corner C ${num(c, 0)}°", abs(b - c) < 1e-6) }
        Fact.CROSS -> Read("${num(d.t, 0)}°", "opposite ${num(d.t, 0)}°", true)
        Fact.SQUARES -> { val a = Town.far(d.ps[0], d.ps[1]).roundToInt(); val b = Town.far(d.ps[0], d.ps[2]).roundToInt(); val c = Town.far(d.ps[1], d.ps[2]).roundToInt(); Read("$a² + $b² = ${a * a + b * b}", "$c² = ${c * c}", a * a + b * b == c * c) }
        Fact.ONE -> { val n = Town.ways(d.ps[0], d.ps[1]); Read(blocks(Town.far(d.ps[0], d.ps[1])), if (n == 1) "1 shortest way" else "$n shortest ways", n == 1) }
        Fact.FAIR -> Read("to A ${num(Town.far(d.ps[2], d.ps[0]))}", "to B ${num(Town.far(d.ps[2], d.ps[1]))}", true)
        Fact.SIZE -> { val a = d.ps.map { it * d.t }; val f = fair(listOf(angle(a[1], a[0], a[2]), angle(a[2], a[1], a[0]), angle(a[0], a[2], a[1]))); Read("${num(d.t)} times", "${f[0]}°, ${f[1]}°, ${f[2]}°", true) } }
    companion object { /** Whether a crossing is fair to both spots of the page about fair places. */ fun even(d: Sketched<P>) = Town.far(d.ps[2], d.ps[0]) == Town.far(d.ps[2], d.ps[1])
        fun inRow(ps: List<P>) = ps.size < 3 || ps.drop(2).all { abs((ps[1] - ps[0]) cross (it - ps[0])) < 1e-6 } }
}
internal fun breaker(f: Fact, g: Ground): Breaker<*> = if (g == Ground.MOON) OnMoon(f) else InTown(f)
/** The town page about fair places is broken by three fair crossings that are not in a row, so its verdict needs them all. */
internal fun broken(f: Fact, g: Ground, r: Read, fair: List<P>) = if (f == Fact.FAIR) g == Ground.TOWN && !InTown.inRow(fair) else !r.holds

// ---------------------------------------------------------------- one order, two rovers

/** One move of an order: turn or not, then forward one block of 100 m. */
internal enum class Tile(val word: String, val says: String) { ON("on", "Forward"), RIGHT("right", "Right, then forward"), LEFT("left", "Left, then forward") }
/** One of the six posts of the small moon, a quarter apart. Home faces us. */
internal data class Post(val x: Int, val y: Int, val z: Int) { val at get() = V3(x, y, z); operator fun unaryMinus() = Post(-x, -y, -z)
    /** Below 0 it is out of sight, behind. */ val name get() = when (this) { HOME -> "its start"; BACK -> "the back"; TOP -> "the top"; LOW -> "the bottom"; RIGHT -> "the right"; else -> "the left" }
    companion object { val HOME = Post(0, 0, 1); val BACK = Post(0, 0, -1); val TOP = Post(0, 1, 0); val LOW = Post(0, -1, 0); val RIGHT = Post(1, 0, 0); val LEFT = Post(-1, 0, 0); val ALL = listOf(HOME, TOP, RIGHT, LOW, LEFT, BACK) } }

internal object Orders {
    private fun right(at: Post, a: Post) = Post(a.y * at.z - a.z * at.y, a.z * at.x - a.x * at.z, a.x * at.y - a.y * at.x)
    /** Every place of the city rover, from her start at (0, 0), facing up. */
    fun city(o: List<Tile>): List<P> { var at = P.O; var h = P(0, 1); return listOf(at) + o.map { t -> h = when (t) { Tile.ON -> h; Tile.RIGHT -> P(h.y, -h.x); Tile.LEFT -> P(-h.y, h.x) }; at += h; P(at.x + 0.0, at.y + 0.0) } }
    /** Every post of the moon rover, from home, facing the top. */
    fun moon(o: List<Tile>): List<Post> { var at = Post.HOME; var h = Post.TOP; return listOf(at) + o.map { t -> h = when (t) { Tile.ON -> h; Tile.RIGHT -> right(at, h); Tile.LEFT -> -right(at, h) }; val was = at; at = h; h = -was; at } }
    private fun of(n: Int, code: Int): List<Tile> { var c = code; return List(n) { Tile.entries[c % 3].also { c /= 3 } } }
    private fun all(n: Int): Int { var k = 1; repeat(n) { k *= 3 }; return k }
    /** Every order of exactly [n] moves. */
    fun every(n: Int) = (0 until all(n)).map { of(n, it) }
    /** For each number of moves up to seven, which orders end where. */
    private val ends: List<Map<Pair<P, Post>, List<Int>>> by lazy { (0..7).map { n -> (0 until all(n)).groupBy { val o = of(n, it); city(o).last() to moon(o).last() } } }
    /** The orders of [n] moves that serve these crates; null for a ground without one. */
    fun serving(n: Int, city: P?, moon: Post?): List<List<Tile>> = if (city != null && moon != null) (ends[n][city to moon] ?: emptyList()).map { of(n, it) } else ends[n].entries.filter { (k, _) -> (city == null || k.first == city) && (moon == null || k.second == moon) }.flatMap { e -> e.value.map { of(n, it) } }
    /** A shortest order that serves both, or null when none of seven moves or fewer does. */
    fun shortest(city: P?, moon: Post?): List<Tile>? = (0..7).firstNotNullOfOrNull { serving(it, city, moon).firstOrNull() }
}

/** Two crates to reach with one order. [slots]: how many moves the battery holds; [blank] when the smallest that serves is for the player to find. */
internal class Board(val slots: Int, val city: P?, val moon: Post?, val blank: Boolean = false) { val answer get() = Orders.serving(slots, city, moon).first()
    fun hits(o: List<Tile>) = (city == null || Orders.city(o).last() == city) to (moon == null || Orders.moon(o).last() == moon) }

internal object Boards {
    /** 1 the moon alone, 2 to 4 both with three, four and five moves, 5 the battery is for the player to choose, 6 the player hides the crates. */
    const val TOP = 6
    fun level(want: Double) = when { want < 0.2 -> 1; want < 0.35 -> 2; want < 0.5 -> 3; want < 0.65 -> 4; want < 0.82 -> 5; else -> 6 }
    fun of(rng: Random, level: Int, not: Board? = null): Board { repeat(200) { val b = one(rng, level); if (b != null && (not == null || b.city != not.city || b.moon != not.moon)) return b }; return SPARE }
    private fun one(rng: Random, level: Int): Board? { val n = when (level) { 1 -> if (rng.nextInt(3) == 0) 2 else 3; 2 -> 3; 3 -> 4; 4 -> 5; else -> rng.nextInt(3, 6) }
        repeat(60) { val o = List(n) { Tile.entries.random(rng) }; val m = Orders.moon(o).last(); val c = if (level == 1) null else Orders.city(o).last()
            // Every board can be won, no shorter order does it, and at most two of this length do (nine on the moon alone).
            // Alone on the moon she may also be asked to come home: then "no move at all" is not an order.
            if (((if (level == 1) 1 else 0) until n).any { Orders.serving(it, c, m).isNotEmpty() } || Orders.serving(n, c, m).size > if (level == 1) 9 else 2) return@repeat
            if (level == 1 && n == 3 && m != Post.HOME) return@repeat
            return Board(n, c, m, level == 5) }
        return null }
    /** Five moves, checked by hand: three streets to the right, and home. */
    val SPARE = Board(5, P(3, 0), Post.HOME)
}
