package org.navgurukul.geometry.g28

import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.around
import org.navgurukul.geometry.core.geo.convex
import org.navgurukul.geometry.core.geo.corners
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.norm
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.random.Random

// The mathematics of this topic, with nothing to draw. Degrees everywhere, anticlockwise, y up.

/** The wrong rules people hold about corners on a ring. Ids are permanent. */
internal object Bug {
    const val OTHER = "other-way-double"; const val SAME = "same-as-middle"; const val SUM = "makes-180"; const val SMALL = "small-middle"
    const val NEAR = "nearer-is-wider"; const val OPP = "opposite-same"; const val THROUGH = "looks-through-middle"; const val FOUR = "any-four"
    val ALL = listOf(OTHER, SAME, SUM, SMALL, NEAR, OPP, THROUGH, FOUR)
}

internal fun rad(deg: Double) = deg * PI / 180
/** A number as people write it: 40, 17.5. */
internal fun nice(x: Double): String { val r = (x * 10).roundToInt() / 10.0; return if (r == Math.floor(r)) "${r.toLong()}" else "$r" }
internal fun deg(x: Double) = nice(x) + "°"

/** What a corner at the middle ([c]) and one on the rim have to do with each other: the truth, and what each wrong rule says instead. */
internal object Rule {
    /** A corner on the rim is half the piece of rim it looks at. */
    fun rim(c: Double) = c / 2
    fun rimBy(bug: String, c: Double): Double? = when (bug) { Bug.OTHER -> (2 * c).takeIf { it <= 360 }; Bug.SAME -> c; Bug.SUM -> if (c < 90) 90 - c else if (c <= 180) 180 - c else 360 - c; Bug.SMALL -> min(c, 360 - c) / 2; else -> null }
    /** The other way: the rim corner [e] is told, the middle is asked. */
    fun middleBy(bug: String, e: Double): Double? = when (bug) { Bug.OTHER -> e / 2; Bug.SAME -> e; Bug.SUM -> (90 - e).takeIf { it > 0 }; else -> null }
    /** The part of a round cake that a straight cut takes away, when its ends lie [c] degrees apart. */
    fun share(c: Double) = (rad(c) - sin(rad(c))) / (2 * PI)
}

/** The ring on which two nails, 2·[half] apart and level, always stand [deg] apart as seen from the upper side. The middle of the nails is the origin. */
internal class Ring(val deg: Double, val half: Double = 80.0) {
    val r = half / sin(rad(deg)); val up = half / tan(rad(deg)); val o = P(0.0, up); val a = P(-half, 0.0); val b = P(half, 0.0); val circle = Circle(o, r)
    /** Where nail B and nail A lie, as directions from the middle. The tip is anywhere between, going anticlockwise. */
    val from = deg - 90; val to = 270 - deg
    fun tip(phi: Double) = o + P.polar(r, phi)
    /** The tip stops a little before each nail. */
    fun keep(phi: Double) = phi.coerceIn(from + SHY, to - SHY)
    /** The direction of [p] from the middle, as a place of the tip. */
    fun phi(p: P): Double { val d = norm((p - o).dir - 90.0); return keep(90 + if (d > 180) d - 360 else d) }
    companion object { const val SHY = 8.0 }
}

/** A corner standing on a ring of radius 1: it looks at the piece of rim [c] degrees long whose middle lies in direction 0, from the place [p]. */
internal class Seen(val c: Double, val p: Double) {
    val e get() = c / 2
    val a = P.polar(1.0, -c / 2); val b = P.polar(1.0, c / 2); val at = P.polar(1.0, p)
    /** Whether the middle of the ring lies inside the corner. */
    val holdsMiddle: Boolean get() { val back = norm(p + 180.0); return back <= c / 2 || back >= 360 - c / 2 }
    /** How near the corner stands to the nearer end of its piece of rim. */
    val shy: Double get() = min(apart(p, c / 2), apart(p, -c / 2))
}
/** The shorter way round between two directions. */
internal fun apart(a: Double, b: Double): Double { val d = norm(a - b); return min(d, 360 - d) }

/** A hoop held by two posts. The bigger [high], the further its middle lies on the side of the other posts, and the more it takes in there. */
internal class Hoop(val a: P, val b: P) {
    private val half = (b far a) / 2; private val m = mid(a, b); private val n = (b - a).left.unit
    fun at(high: Double) = Circle(m + n * high, sqrt(half * half + high * high))
    /** How high the middle lies when the hoop reaches [p]. */
    fun reaches(p: P): Double { val o = around(a, b, p) ?: return 1e6; return (o.c - m) dot n }
    /** Which posts it reaches first, and where; the last one is out of reach unless all fit. */
    fun first(others: List<P>): Double = others.minOf(::reaches)
}
/** Whether one ring takes all four. */
internal fun fits(ps: List<P>, slack: Double = 1e-6): Boolean { val o = around(ps[0], ps[1], ps[2]) ?: return false; return abs((o.c far ps[3]) - o.r) <= slack * o.r }

/** Four corners, by their sizes: a convex figure that really has them. Its sides are chosen by [rng]; null when none was found. */
internal fun boxOf(cs: List<Double>, rng: Random): List<P>? {
    var best: List<P>? = null; var most = 0.0
    repeat(60) { val w = 1.0; val h = 0.45 + rng.nextDouble() * 1.1; val a = P.O; val b = P(w, 0.0); val d = P.polar(h, cs[0]); val to = d + P.polar(1.0, 180 + cs[0] + cs[3]); val c = meet(d, to, b, b + P.polar(1.0, 180 - cs[1])) ?: return@repeat
        val ps = listOf(a, b, c, d); if (!convex(ps)) return@repeat; val got = corners(ps); if (got.indices.any { abs(got[it] - cs[it]) > 1e-6 }) return@repeat
        val sides = ps.indices.map { ps[it] far ps[(it + 1) % 4] }; val even = sides.min() / sides.max(); if (even > most) { most = even; best = ps } }
    return best?.takeIf { most > 0.12 } }
/** The same for four corners of which opposite ones add to 180: they stand on one ring. */
internal fun onRing(cs: List<Double>, rng: Random): List<P>? {
    // The pieces of rim AB, BC, CD, DA: the corner at A looks at BC + CD, the one at B at CD + DA.
    var best: List<P>? = null; var most = 0.0
    repeat(40) { val cd = 25 + rng.nextDouble() * 200; val bc = 2 * cs[0] - cd; val da = 2 * cs[1] - cd; val ab = 360 - bc - cd - da; val least = minOf(ab, bc, cd, da); if (least > most) { most = least; val t = listOf(0.0, ab, ab + bc, ab + bc + cd); best = t.map { P.polar(1.0, it) } } }
    return best?.takeIf { most > 20 } }

// ---------------------------------------------------------------- the reasons, taken from the reasoner

internal fun seen(a: P, v: P, b: P) = angle(a, v, b)

// ---------------------------------------------------------------- the game: Light It Once

/** Where a lamp hangs and the panel at which its light begins; from there it runs clockwise. */
internal data class Hang(val lamp: Int, val start: Int)

/**
 * A round hall. Its wall has 18 panels, 1 to 18 clockwise, each 20° wide from the middle. A hook is [MIDDLE], or k: on the wall between panel k and the next.
 * Every panel holds a picture or an old cloth. Light each picture exactly once and no cloth at all.
 */
internal class Hall(val level: Int, val hooks: List<Int>, val lamps: List<Int>, val pictures: Set<Int>, /** The plan it was made from: one hang for each hook. */ val made: List<Hang>) {
    private val want = mask(pictures)
    fun lit(plan: List<Hang?>): IntArray { val n = IntArray(N + 1); plan.forEachIndexed { h, g -> if (g != null) for (i in 0 until panels(lamps[g.lamp], hooks[h])) n[wrap(g.start + i)]++ }; return n }
    fun won(plan: List<Hang?>): Boolean { if (plan.any { it == null }) return false; val n = lit(plan); return (1..N).all { n[it] == if (it in pictures) 1 else 0 } }
    /** Every plan that wins, up to [most]. */
    fun answers(most: Int = Int.MAX_VALUE): List<List<Hang>> { val out = ArrayList<List<Hang>>()
        val may = hooks.map { h -> lamps.indices.flatMap { l -> (1..N).filter { allowed(lamps[l], h, it) }.map { Hang(l, it) to beam(lamps[l], h, it) } }.filter { (_, m) -> m and want.inv() == 0 } }
        fun go(i: Int, used: Int, sum: Int, plan: List<Hang>) { if (out.size >= most) return; if (i == hooks.size) { if (sum == want) out += plan; return }
            for ((g, m) in may[i]) if (used and (1 shl g.lamp) == 0 && sum and m == 0) go(i + 1, used or (1 shl g.lamp), sum or m, plan + g) }
        go(0, 0, 0, emptyList()); return out }
    /** How many plans there are at all. */
    fun plans(): Int { fun go(i: Int, used: Int): Int = if (i == hooks.size) 1 else lamps.indices.filter { used and (1 shl it) == 0 }.sumOf { l -> (1..N).count { allowed(lamps[l], hooks[i], it) } * go(i + 1, used or (1 shl l)) }
        return go(0, 0) }
    /** Runs of pictures next to each other: where they start and how long they are. */
    val runs: List<Pair<Int, Int>> get() = if (pictures.size == N) listOf(1 to N) else (1..N).filter { it in pictures && wrap(it - 1) !in pictures }.map { s -> s to generateSequence(0) { it + 1 }.takeWhile { wrap(s + it) in pictures }.count() }

    companion object {
        const val N = 18; const val MIDDLE = 0
        fun wrap(i: Int) = ((i - 1) % N + N) % N + 1
        /** How many panels a lamp of [deg] degrees lights: a panel is 20° from the middle, and half of that from anywhere on the wall. */
        fun panels(deg: Int, hook: Int) = if (hook == MIDDLE) deg / 20 else deg / 10
        /** Whether this lamp may shine so. From the middle it must fill whole panels. On the wall it cannot light the two panels it hangs between. */
        fun allowed(deg: Int, hook: Int, start: Int): Boolean { if (hook == MIDDLE) return deg % 20 == 0; val n = panels(deg, hook); return n <= 16 && (0 until n).none { wrap(start + it).let { p -> p == wrap(hook) || p == wrap(hook + 1) } } }
        /** A start as near to [start] as can be from which this lamp may shine. */
        fun nearest(deg: Int, hook: Int, start: Int): Int? = (0..9).firstNotNullOfOrNull { k -> listOf(start + k, start - k).map(::wrap).firstOrNull { allowed(deg, hook, it) } }
        fun beam(deg: Int, hook: Int, start: Int): Int { var m = 0; for (i in 0 until panels(deg, hook)) m = m or (1 shl wrap(start + i)); return m }
        private fun mask(s: Set<Int>) = s.fold(0) { m, i -> m or (1 shl i) }
        /** Someone who thinks a lamp lights the same from everywhere would take this one instead. */
        fun trap(deg: Int) = 2 * deg

        /** The board checked by hand in the design. */
        fun first(level: Int = 3) = Hall(level, listOf(MIDDLE, 15), listOf(40, 60, 80, 120), ((1..6) + (14..17)).toSet(), listOf(Hang(2, 14), Hang(1, 1)))
        /** One hook on the wall and one plan, for when no fresh board turns up. */
        private fun spare(level: Int) = when (level) { 1 -> Hall(1, listOf(15), listOf(40, 60, 80, 120), (1..6).toSet(), listOf(Hang(1, 1))); 4 -> Hall(4, listOf(MIDDLE, 2, 6), listOf(30, 40, 60, 70, 140), setOf(1, 3, 4, 5, 10, 11, 12, 13, 14, 15, 16, 18), listOf(Hang(1, 18), Hang(3, 10), Hang(0, 3))); 5 -> whole(listOf(50, 70, 90, 120, 130), 0, 4, 3, 9); else -> first(level) }
        private fun whole(lamps: List<Int>, one: Int, two: Int, start: Int, turn: Int): Hall { val n = lamps[one] / 10; val s = wrap(start + turn); val t = wrap(s + n); return Hall(5, listOf(wrap(t + (18 - n) / 2 - 1), wrap(s + n / 2 - 1)), lamps, (1..N).toSet(), listOf(Hang(one, s), Hang(two, t))) }

        /** Hangs lamps at random and calls what they light the pictures. Keeps a board only if exactly one plan wins (any way to light the whole wall, at level 5), and if the lamp a wrong rule would choose is there too. */
        fun make(level: Int, rng: Random): Hall {
            if (level == 5) { val a = listOf(40, 50, 60, 70, 80).random(rng); val others = (30..140 step 10).filter { it != a && it != 180 - a }.shuffled(rng); val more = ArrayList<Int>(); for (x in others) if (more.size < 3 && more.none { it + x == 180 } && x != 90) more += x; if (more.isEmpty()) return spare(5)
                val lamps = (more + a + (180 - a)).sorted(); return whole(lamps, lamps.indexOf(a), lamps.indexOf(180 - a), rng.nextInt(N), 0).takeIf { it.won(it.made) } ?: spare(5) }
            val walls = when (level) { 1, 3 -> 1; else -> 2 }; val middle = level >= 3; val spares = when (level) { 1 -> 3; 2 -> 1; else -> 2 }
            repeat(if (level == 4) 1500 else 600) { val hooks = ArrayList<Int>(); if (middle) hooks += MIDDLE; while (hooks.size < walls + if (middle) 1 else 0) { val h = 1 + rng.nextInt(N); if (hooks.all { it == MIDDLE || min(abs(it - h), N - abs(it - h)) > 2 }) hooks += h }
                val degs = hooks.map { if (it == MIDDLE) (2 + rng.nextInt(5)) * 20 else (3 + rng.nextInt(if (level == 1) 6 else 5)) * 10 }; if (degs.toSet().size < degs.size) return@repeat
                val all = degs.toMutableList(); degs.forEachIndexed { i, d -> if (hooks[i] != MIDDLE && all.size < degs.size + spares && trap(d) <= 160 && trap(d) !in all) all += trap(d) }; if (all.size == degs.size) return@repeat
                while (all.size < degs.size + spares) { val x = (2 + rng.nextInt(11)) * 10; if (x !in all) all += x }; all.sort()
                val starts = hooks.indices.map { i -> (1..N).filter { allowed(degs[i], hooks[i], it) }.randomOrNull(rng) ?: return@repeat }; val made = hooks.indices.map { Hang(all.indexOf(degs[it]), starts[it]) }
                var sum = 0; for (i in hooks.indices) { val b = beam(degs[i], hooks[i], starts[i]); if (sum and b != 0) return@repeat; sum = sum or b }
                val hall = Hall(level, hooks, all, (1..N).filter { sum and (1 shl it) != 0 }.toSet(), made); if (hall.answers(2).size == 1) return hall }
            return spare(level) }
    }
}
