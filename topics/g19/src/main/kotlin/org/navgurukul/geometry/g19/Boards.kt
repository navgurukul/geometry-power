package org.navgurukul.geometry.g19

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.core.math.Rat
import org.navgurukul.geometry.core.math.r
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

// The rules of the places where the learner works, without a screen: the steel press, the river, the cut sheet, the phone, the folding table.

// ------------------------------------------------------------------------------------------------ the game: steel triangles of one shape

/** Lay side [side] of the press [die] on beam [beam] (its place in the list of beams owned so far). */
internal data class Lay(val die: Int, val side: Int, val beam: Int)

/** One bridge. [dies] are the shapes in the presses, each a triangle by its three sides; every press may be used [uses] times. [key] is one way across. */
internal class Board(val level: Int, val start: Int, val dies: List<List<Int>>, val uses: Int, val gap: Rat, val key: List<Lay>) {
    val count get() = dies.size * uses
    /** The beams after [plan]: the first one, then two new ones for each triangle, in the order of the sides that were not laid. With [adds], what someone thinks who adds instead of multiplying. */
    fun beams(plan: List<Lay>, adds: Boolean = false): List<Rat> = beams(start, dies, plan, adds)
    /** The beam that comes nearest to the gap; the longest first one is not used when a new one comes as near. */
    fun nearest(beams: List<Rat>): Int = beams.indices.minWith(compareBy({ abs((beams[it] - gap).toDouble()) }, { -it }))
    fun crosses(plan: List<Lay>, adds: Boolean = false) = beams(plan, adds).any { it == gap }
    /** Every plan that uses [n] triangles. */
    fun plans(n: Int = count): List<List<Lay>> { var all = listOf(emptyList<Lay>()); repeat(n) { i -> all = all.flatMap { p -> dies.indices.filter { d -> p.count { it.die == d } < uses }.flatMap { d -> (0..2).flatMap { s -> (0..2 * i).map { b -> p + Lay(d, s, b) } } } } }; return all }
    val wins by lazy { plans().filter { crosses(it) } }
    /** How likely it is to cross by laying things anywhere. */
    val luck by lazy { wins.size.toDouble() / plans().size }
    /** Each board worth playing: whole steel all the way, no shorter way across, and no way for someone who adds. */
    fun fair(): Boolean { val bs = beams(key); val laid = key.map { bs[it.beam] }; if (bs.any { !it.isInt } || laid.any { it > 99.r || it < 6.r } || gap > 99.r || gap < 6.r) return false; val k = gap / start.r
        return bs.last2().any { it == gap } && (k >= rat(5, 4) || k <= rat(4, 5)) && (1 until count).none { n -> plans(n).any { crosses(it) } } && plans().none { crosses(it, adds = true) } }
    private fun List<Rat>.last2() = takeLast(2)

    companion object {
        val SHAPES = listOf(listOf(2, 3, 4), listOf(3, 4, 6), listOf(4, 5, 6), listOf(3, 4, 5), listOf(4, 6, 9), listOf(5, 6, 8), listOf(6, 9, 10), listOf(4, 5, 8))
        fun beams(start: Int, dies: List<List<Int>>, plan: List<Lay>, adds: Boolean = false): List<Rat> { val out = arrayListOf(start.r)
            for (l in plan) { val die = dies[l.die]; val b = out[l.beam]; for (s in 0..2) if (s != l.side) out += if (adds) b + (die[s] - die[l.side]).r else b * rat(die[s], die[l.side]) }; return out }
        /** The board checked by hand, and one like it for each level. */
        fun known(level: Int): Board = when (level) { 1 -> of(1, 16, listOf(listOf(4, 5, 6)), 1, listOf(Lay(0, 0, 0)), 0); 3 -> of(3, 12, listOf(listOf(2, 3, 4), listOf(4, 5, 6)), 1, listOf(Lay(0, 0, 0), Lay(1, 0, 2)), 0); 4 -> of(4, 32, listOf(listOf(3, 4, 6)), 3, listOf(Lay(0, 1, 0), Lay(0, 1, 2), Lay(0, 1, 4)), 0)
            else -> of(level, 16, listOf(listOf(4, 5, 6)), 2, listOf(Lay(0, 0, 0), Lay(0, 0, 1)), 0) }
        private fun of(level: Int, start: Int, dies: List<List<Int>>, uses: Int, key: List<Lay>, last: Int) = Board(level, start, dies, uses, beams(start, dies, key).takeLast(2)[last], key)
        /** Built from its answer, so it can always be crossed. */
        fun make(level: Int, rng: Random, most: Int = 2000): Board { val n = when (level) { 1 -> 1; 4 -> 3; else -> 2 }
            repeat(most) { val dies = if (level == 3) SHAPES.shuffled(rng).take(2) else listOf(SHAPES.random(rng)); if (level == 5 && corners3(sided(dies[0][0].toDouble(), dies[0][1].toDouble(), dies[0][2].toDouble())).sorted().zipWithNext { a, b -> b - a }.min() < 9) return@repeat
                val order = if (level == 3) listOf(0, 1).shuffled(rng) else List(n) { 0 }; val key = List(n) { i -> Lay(order[i], rng.nextInt(3), if (i == 0) 0 else 2 * i - rng.nextInt(2)) }
                val b = of(level, rng.nextInt(6, 61), dies, if (level == 3) 1 else n, key, rng.nextInt(2)); if (b.fair()) return b }
            return known(level) }
    }
}
/** What Ella tries when a learner has set the gap: plans laid anywhere, one after the other, until one crosses or she has had enough. So the last one crosses, or none does. */
internal fun Board.ella(rng: Random, most: Int = 40): List<List<Lay>> { val all = plans(); val out = ArrayList<List<Lay>>(); while (out.size < most) { out += all.random(rng); if (crosses(out.last())) break }; return out }
/** The first plan for a bridge, told to the app: [got] is the beam that came nearest. */
internal fun Board.asked() = Told("which-side", (0.30 + 0.10 * level).coerceAtMost(0.95), num(gap), emptyMap(), if (count > 1) 3 else 2)

// ------------------------------------------------------------------------------------------------ the river

/** Two pegs [wide] metres apart on the near bank see a tree across the river at [p] and [q] degrees. */
internal class River(val wide: Int, val p: Int, val q: Int) {
    val r get() = 180 - p - q
    /** The rope from the first peg to the tree, in base lines and in metres. */
    val bases get() = bases(p.toDouble(), q.toDouble()); val rope get() = wide * bases
    /** The number on the paper times the way between the pegs gives the rope, to the last decimal that is shown. */
    val agrees get() = one(one2(bases).toDouble() * wide) == one(rope)
    /** How far the rope may come out when each corner is drawn a degree off. */
    val least by lazy { SLIPS.minOf { (a, b) -> wide * bases(p + a, q + b) } }; val most by lazy { SLIPS.maxOf { (a, b) -> wide * bases(p + a, q + b) } }
    companion object { private val SLIPS = listOf(-1.0, 0.0, 1.0).flatMap { a -> listOf(-1.0, 0.0, 1.0).map { a to it } }
        fun bases(p: Double, q: Double) = sin(Math.toRadians(q)) / sin(Math.toRadians(180 - p - q))
        /** How far each line is swung up from the base when it is drawn. */
        const val START = 30.0
        val FIRST = River(40, 53, 70)
        fun make(rng: Random): River { repeat(400) { val r = River(listOf(30, 40, 50).random(rng), rng.nextInt(46, 66), rng.nextInt(52, 74)); if (r.r in 48..76 && r.bases in 0.85..1.35 && abs(r.bases - 1) > 0.05 && r.agrees) return r }; return FIRST }
        /** Where the lines from [a] and [b] cross, on the left of a→b or, [over], on its right. */
        fun tip(a: P, b: P, p: Double, q: Double, over: Boolean): P? { val d = (b - a).dir; val s = if (over) -1 else 1; val u = P.polar(1.0, d + s * p); val v = P.polar(1.0, d + 180 - s * q); val x = meet(a, a + u, b, b + v) ?: return null; return x.takeIf { ((it - a) dot u) > 0 && ((it - b) dot v) > 0 } } }
}

// ------------------------------------------------------------------------------------------------ one cut

/** A sheet with a square corner C, and the cut from it straight to the long side AB, at D. Three triangles of one shape; each listed by its corners at A's, B's and the square corner. */
internal class Sheet3(val short: Int, val mid: Int, val long: Int) {
    val cut = rat(short * mid, long); val nearA = rat(mid * mid, long); val nearB = rat(short * short, long)
    val c = P.O; val a = P(mid.toDouble(), 0.0); val b = P(0.0, short.toDouble()); val d = b + (a - b) * (short.toDouble() * short / (long * long))
    /** Corners like A, like B, like C. */
    val small = listOf(c, b, d); val middle = listOf(a, c, d); val whole = listOf(a, b, c)
    /** Short, middle and long side of each. */
    val table = listOf(listOf(nearB, cut, short.r), listOf(cut, nearA, mid.r), listOf(short.r, mid.r, long.r))
    companion object { val FIRST = Sheet3(15, 20, 25) }
}

// ------------------------------------------------------------------------------------------------ the phone at arm's length

/** How much of a phone hides a thing [high] steps tall from [steps] away, the arm being [arm] phones long. */
internal fun share(high: Double, steps: Double, arm: Double) = high * arm / steps
/** The part of a leaning phone that the sight line to the top crosses, when the phone's foot stays on the line to the foot of the thing. [lean] is in degrees away from upright, away from the eye; [slope] is top height ÷ distance. */
internal fun shareLeaning(slope: Double, armPhones: Double, lean: Double): Double { val u = P.polar(1.0, 90 - lean); val x = meet(P.O, P(1.0, slope), P(armPhones, 0.0), P(armPhones, 0.0) + u) ?: return 9.0; return (x - P(armPhones, 0.0)) dot u }

// ------------------------------------------------------------------------------------------------ the folding table and the ruled page

/** Two straight legs [leg] cm long cross [cut] cm from their tops; the feet stand [feet] cm apart. */
internal class Folding(val leg: Int, val cut: Int, val feet: Int) { val k = rat(cut, leg - cut); val tops = feet.r * k
    fun told() = Told("which-side", 0.75, num(tops), mapOf(Bug.ADD to num((feet - (leg - 2 * cut)).r), Bug.GAP to num(feet.r * rat(cut, leg))).filterValues { !it.startsWith("−") && it != "0" }, 3)
    companion object { private val ALL = listOf(Folding(90, 36, 75), Folding(100, 40, 90), Folding(80, 32, 60), Folding(90, 40, 80), Folding(110, 44, 84)); fun make(rng: Random) = ALL.random(rng) } }
/** A strip [long] dp long on lines [apart] dp apart, to be cut into [n] equal parts: how far it must lean from the level, in degrees, for its ends to lie on lines [n] apart. */
internal class Ruled(val n: Int, val long: Double = 200.0, val apart: Double = 24.0) { val lean = Math.toDegrees(kotlin.math.asin(n * apart / long))
    /** How many line gaps it spans at [deg]. */
    fun spans(deg: Double) = long * sin(Math.toRadians(deg)) / apart
    fun told() = Told("true-line", 0.70, "$n lines", emptyMap(), 3) }

/** The corner at [v] between two points, as a whole number of degrees. */
internal fun deg(a: P, v: P, b: P) = Math.round(angle(a, v, b)).toInt()
