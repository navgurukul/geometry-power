package org.navgurukul.geometry.g25

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.random.Random

// The game: a drip pipe has wet some spots of a long bed. One push of a wheel with pegs must drop a seed on every wet spot and none on dust.

/** A wheel on the rack: [width] cm across. [spoke]: its label tells the radius instead. */
internal data class Wheel(val width: Int, val spoke: Boolean) { val label get() = if (spoke) "radius ${nice(width / 2.0)}" else "across $width"; val rim get() = PI * width }
/** What is pushed: a width, and the holes (0 to 11) that hold a peg. */
internal data class Setup(val width: Double, val pegs: Set<Int>) { fun write() = "${nice(width)}: ${pegs.sorted().joinToString("+")}" }

/** [wet]: the middles of the wet spots, in whole centimetres. [free]: hole 0 has no peg of its own. An empty [rack] means that any width can be set. */
internal data class Bed(val long: Int, val wet: List<Int>, val truth: Setup, val rack: List<Wheel>, val free: Boolean) {
    val pegs get() = truth.pegs.size
    fun seeds(s: Setup): List<Double> { val rim = PI * s.width; val out = ArrayList<Double>(); var lap = 0; while (lap * rim <= long && lap < 60) { for (k in s.pegs.sorted()) { val x = (lap + k / HOLES.toDouble()) * rim; if (x <= long) out += x }; lap++ }; return out }
    fun spot(x: Double) = wet.indices.firstOrNull { abs(wet[it] - x) <= HALF + 1e-9 }
    /** Every wet spot has a seed and none lies on dust. */
    fun sown(s: Setup): Boolean { val xs = seeds(s); return xs.all { spot(it) != null } && wet.indices.all { w -> xs.any { spot(it) == w } } }
    /** How far each seed is from the nearest wet spot's middle: above 0 when it came late. */
    fun late(x: Double): Int { val w = wet.minBy { abs(it - x) }; return (x - w).roundToInt() }
    companion object { const val HOLES = 12; /** A wet spot is 10 cm wide. */ const val HALF = 5.0 }
}

internal object Beds {
    /** Worked out by hand, and the one to fall back on. */
    val sure = Bed(400, listOf(0, 31, 73, 126, 157, 199, 251, 283, 325, 377), Setup(40.0, setOf(0, 3, 7)), listOf(Wheel(20, false), Wheel(40, true), Wheel(42, false), Wheel(63, false), Wheel(80, true)), false)
    const val LAST = 6
    /** Beds that chance could not find since the start; tests watch it. */
    var fellBack = 0

    fun extras(n: Int, from: Int = 1): List<Set<Int>> = if (n == 0) listOf(emptySet()) else (from until Bed.HOLES).flatMap { a -> extras(n - 1, a + 1).map { it + a } }
    /** All that can be pushed on a bed with a rack. */
    fun choices(b: Bed): List<Setup> { val pegs = if (b.free) extras(b.pegs, 0) else extras(b.pegs - 1).map { it + 0 }; return b.rack.flatMap { w -> pegs.map { Setup(w.width.toDouble(), it) } } }
    /** After how many holes the pattern of the pegs starts again. When that is before the turn is over, a smaller wheel sows the same bed. */
    fun again(p: Set<Int>) = (1..12).first { t -> 12 % t == 0 && p.all { (it + t) % 12 in p } }
    private fun repeats(p: Set<Int>) = again(p) < 12
    /** The same gaps when read backwards. */
    private fun mirrored(p: Set<Int>): Boolean { val s = p.sorted(); val gaps = s.indices.map { i -> (s[(i + 1) % s.size] - s[i] + 12) % 12 }; return gaps.indices.any { r -> gaps.indices.all { gaps[it] == gaps.reversed()[(it + r) % gaps.size] } } }
    private fun near(p: Set<Int>) = p.any { a -> p.any { b -> a != b && minOf((a - b + 12) % 12, (b - a + 12) % 12) < 2 } }

    /** A bed for [level] 1 to 5 that can be sown in one way only. */
    fun make(rng: Random, level: Int): Bed { val n = level.coerceAtMost(3); repeat(2000) { val b = one(rng, n, level) ?: return@repeat; if (level < 4) { if (choices(b).count { b.sown(it) } == 1) return b } else if (widths(b).let { it.isNotEmpty() && it.last() - it.first() < 3 }) return b }; fellBack++; return sure }
    /** Whole widths that work with the true pegs when any width can be set. */
    fun widths(b: Bed) = (15..100).filter { b.sown(Setup(it.toDouble(), b.truth.pegs)) }

    private fun one(rng: Random, n: Int, level: Int): Bed? { val w = rng.nextInt(15, 31) * 2; val free = level >= 5
        val pegs = if (free) generateSequence { List(n) { rng.nextInt(1, 12) }.toSet() }.first { it.size == n } else setOf(0) + generateSequence { List(n - 1) { rng.nextInt(1, 12) }.toSet() }.first { it.size == n - 1 }
        if (n > 1 && (near(pegs) || repeats(pegs)) || n > 2 && mirrored(pegs)) return null
        return lay(w, pegs, rack(rng, w, level), free) }
    /** The bed that this wheel wets: 3¼ turns long, and a little more when a seed would fall too near its end. Null when wet spots run together. */
    fun lay(w: Int, pegs: Set<Int>, rack: List<Wheel>, free: Boolean): Bed? { val truth = Setup(w.toDouble(), pegs); var bed = Bed((ceil(3.25 * PI * w / 10) * 10).toInt(), emptyList(), truth, rack, free); while (bed.seeds(truth).let { xs -> xs.any { it > bed.long - 8 } && xs.zipWithNext().all { (a, b) -> b - a >= 14 } }) bed = bed.copy(long = bed.long + 10)
        val xs = bed.seeds(truth); if (xs.zipWithNext().any { (a, b) -> b - a < 14 }) return null; val b = bed.copy(wet = xs.map { it.roundToInt() }); return if (b.sown(truth)) b else null }
    private fun rack(rng: Random, w: Int, level: Int): List<Wheel> = if (level >= 4) emptyList() else { val rim = PI * w; val all = ArrayList<Wheel>()
        if (level == 3) { all += Wheel(w, true); all += Wheel(w / 2, false); all += Wheel(2 * w, true) } else { all += Wheel(w, false); all += Wheel(w + rng.nextInt(5, 9), false); all += Wheel(w - rng.nextInt(5, 9), false) }
        all += Wheel((rim / 3).roundToInt(), false); all += Wheel((rim / 2).roundToInt(), false); all.shuffled(rng) }

    /** The wheel that someone with a wrong rule takes from the rack, with the right pegs. */
    fun byRule(b: Bed, bug: String): Setup? { val rim = b.truth.width * PI
        val w = when (bug) { Bug.THREE -> b.rack.firstOrNull { !it.spoke && it.width == (rim / 3).roundToInt() && it.width.toDouble() != b.truth.width }?.width?.toDouble() ?: if (b.rack.isEmpty()) nice(rim / 3, 0).toDouble() else null
            Bug.TWICE -> b.rack.firstOrNull { !it.spoke && it.width == (rim / 2).roundToInt() }?.width?.toDouble() ?: if (b.rack.isEmpty()) nice(rim / 2, 0).toDouble() else null
            Bug.SPOKE -> b.rack.firstOrNull { it.spoke && it.width.toDouble() == 2 * b.truth.width }?.width?.toDouble(); else -> null } ?: return null
        return if (w == b.truth.width) null else b.truth.copy(width = w) }
    /** The question that a first push answers. */
    fun problem(b: Bed, level: Int): Q { val bugs = listOf(Bug.THREE, Bug.TWICE, Bug.SPOKE).mapNotNull { r -> byRule(b, r)?.let { r to it.write() } }.toMap()
        return Q(Make.SHARE, 0.35 + 0.08 * (level - 1), b.truth.write(), bugs, Task.Share(b.truth.width.toInt(), level == 3, 12, 1, "cm"), "", stage = 3) }
}
