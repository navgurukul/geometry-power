package org.navgurukul.geometry.g27

import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.along
import org.navgurukul.geometry.core.geo.around
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.core.geo.meet
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// The rules of the game, with no screen in them. A field 20 metres square hides the wall of a round house. Its fire burned exactly in the middle.

/** A wall stone: where it was found, which may be [Dirt.SLIP] from where it once stood. [mine] is false when it comes from the other house. */
internal class Stone(val name: String, val at: P, val mine: Boolean = true)
internal class Trench(val a: P, val b: P)
internal object Dirt { const val WIDE = 20.0; const val SLIP = 0.15; const val PIT = 0.5; const val CLEAR = 1.0
    /** A stone nearer than this to where a trench starts is the one it starts from. */ const val NEAR = 0.5 }

/** A field. [metres] is how much trench may be dug. The dark [smudge] lies 1 to 2 metres off the fire. */
internal class Ground(val level: Int, val house: Circle, val other: Circle?, val smudge: P, val trees: List<P>, val metres: Double, val stones: List<Stone>, val trenches: List<Trench> = emptyList())

/** The square-on line of a set square that stands at [t] along the thread from [a] to [b]. The stones may have slipped, so it is a beam that grows wider the farther it goes. */
internal class Beam(val a: P, val b: P, val t: Double) { val at get() = along(a, b, t); val dir get() = (b - a).unit.left; val long get() = a far b; val parts get() = long * t to long * (1 - t)
    /** Both parts are the same, to a tenth of a metre. A step of the set square is a tenth, so no thread is so long that it can be stepped over. */
    val halved get() = abs(parts.first - parts.second) <= 0.11
    /** Half its width at [p]. */
    fun wide(p: P) = Dirt.SLIP * max(p far a, p far b) / (long / 2)
    companion object { fun halfway(a: P, b: P) = Beam(a, b, 0.5) } }

/** Where two beams cross: the fire may be anywhere in here. [reach] is from its middle to its farthest corner. */
internal class Patch(val at: P, val corners: List<P>, val i: Int, val j: Int) { val reach = corners.maxOf { it far at }
    fun fits(pit: P) = corners.all { it far pit <= Dirt.PIT + 1e-9 }
    companion object { fun of(f: Beam, g: Beam, i: Int = 0, j: Int = 1): Patch? { val o = meet(f.at, f.at + f.dir, g.at, g.at + g.dir) ?: return null; val s = abs(f.dir cross g.dir); if (s < 0.05) return null
        val u = g.dir * (f.wide(o) / s); val v = f.dir * (g.wide(o) / s); return Patch(o, listOf(o + u + v, o - u + v, o - u - v, o + u - v), i, j) } } }

internal enum class Found { FIRE, OFF_MIDDLE, OTHER, EARTH }
/** A trench that has been drawn but not dug. */
internal class Plan(val from: P, val to: P, val tree: P?, val outside: Boolean, val left: Double) { val long get() = from far to; val tooLong get() = long > left + 1e-6; val good get() = tree == null && !tooLong && !outside && long > 0.45 }

/** One go at a field. */
internal class Dig(val g: Ground, private val rng: Random) { val stones = ArrayList(g.stones); val trenches = ArrayList(g.trenches); val beams = ArrayList<Beam>(); var left = g.metres; private set; var pits = 0; private set
    private val houses = listOfNotNull(g.house, g.other)
    fun plan(from: P, to: P): Plan { val e = 0.25; val out = to.x < e || to.y < e || to.x > Dirt.WIDE - e || to.y > Dirt.WIDE - e; return Plan(from, to, g.trees.firstOrNull { gapToPiece(it, from, to) < Dirt.CLEAR - 1e-9 }, out, left) }
    /** Digs [p] until the wall stops it. Gives back the new stone, or null when there was only earth. */
    fun dig(p: Plan): Stone? { if (!p.good) return null; val u = (p.to - p.from).unit; val hit = houses.flatMap { h -> meet(p.from, p.to, h).map { q -> ((q - p.from) dot u) to h } }.filter { it.first > Dirt.NEAR && it.first <= p.long + 1e-9 }.minByOrNull { it.first }
        val end = hit?.let { p.from + u * it.first } ?: p.to; trenches += Trench(p.from, end); left = max(0.0, left - (p.from far end)); if (hit == null) return null
        return Stone(('A' + stones.size).toString(), slipped(end, rng), hit.second === g.house).also { stones += it } }
    fun tie(i: Int, j: Int): Boolean { val a = stones[i].at; val b = stones[j].at; if (i == j || beams.size >= 3 || beams.any { it.a == a && it.b == b || it.a == b && it.b == a }) return false
        // The set square is put down well away from the middle: setting it is the learner's work.
        beams += Beam(a, b, if ((i + j) % 2 == 0) 0.24 else 0.78); return true }
    fun set(i: Int, t: Double) { val b = beams[i]; val s = Beam(b.a, b.b, t.coerceIn(0.05, 0.95)); beams[i] = if (s.halved) Beam(b.a, b.b, 0.5) else s }
    /** One tap: half a metre while it is far from the middle, then a tenth, so that it never jumps over it. */
    fun step(i: Int, way: Int): Double = beams[i].let { b -> b.t + way * (if (abs(b.parts.first - b.long / 2) > 0.65) 0.5 else 0.1) / b.long }
    fun untie(i: Int) { beams.removeAt(i) }
    fun patches(): List<Patch> = beams.indices.flatMap { i -> (0 until i).mapNotNull { j -> Patch.of(beams[j], beams[i], j, i) } }.filter { it.at.x in 0.0..Dirt.WIDE && it.at.y in 0.0..Dirt.WIDE }
    /** The patch a pit at [at] covers from edge to edge. */
    fun covered(at: P) = patches().filter { it.fits(at) }.minByOrNull { it.reach }
    fun pit(at: P): Found? { val p = covered(at) ?: return null; pits++
        return if (g.house.c far at <= Dirt.PIT + 1e-9) Found.FIRE else { val bs = listOf(beams[p.i], beams[p.j]); if (bs.any { !it.halved }) Found.OFF_MIDDLE else if (bs.any { b -> stones.any { !it.mine && (it.at == b.a || it.at == b.b) } }) Found.OTHER else Found.EARTH } }
    /** How far each stone lies from the ring round [c] that goes through the stones of [p]. */
    fun ring(p: Patch): Circle = Circle(p.at, listOf(beams[p.i], beams[p.j]).flatMap { listOf(it.a far p.at, it.b far p.at) }.average())
}
internal fun slipped(p: P, rng: Random) = p + P.polar(Dirt.SLIP * sqrt(rng.nextDouble()), rng.nextDouble() * 360)

internal object Fields {
    private val SIZES = listOf(4.0, 4.5, 5.0, 5.5, 6.0, 6.5)
    /** The best that three stones can do: the smallest patch two of their threads leave. */
    fun best(ps: List<P>): Patch? { val ts = ps.indices.flatMap { i -> (0 until i).map { Beam.halfway(ps[it], ps[i]) } }.filter { it.long > 1 }; return ts.indices.flatMap { i -> (0 until i).mapNotNull { Patch.of(ts[it], ts[i]) } }.minByOrNull { it.reach } }
    private fun free(a: P, b: P, trees: List<P>) = trees.none { gapToPiece(it, a, b) < Dirt.CLEAR + 0.2 }
    /** Two trenches from the first stone that are enough, for at most [most] metres; the cheapest of those looked at. */
    fun solve(o: Circle, first: Double, trees: List<P>, most: Double): Pair<P, P>? { val a = o.at(first); var best: Pair<P, P>? = null; var low = most
        for (b in 40..320 step 10) for (c in 30 until b step 10) { val p = o.at(first + b); val q = o.at(first + c); val cost = (a far p) + (a far q); if (cost > low || (p far q) < 2.5 || (a far p) < 2.5 || (a far q) < 2.5 || !free(a, p, trees) || !free(a, q, trees)) continue
            if ((best(listOf(a, p, q))?.reach ?: 9.0) <= Dirt.PIT * 0.86) { best = p to q; low = cost } }
        return best }
    fun make(level: Int, rng: Random): Ground = if (level == 5) two(rng) else one(level, rng)
    private fun one(level: Int, rng: Random): Ground { repeat(50) { val r = SIZES.random(rng); val o = P(rng.nextDouble(r + 1, 19 - r), rng.nextDouble(r + 1, 19 - r)); val house = Circle(o, r); val first = rng.nextDouble() * 360; val a = house.at(first)
            val metres = half(if (level == 3 || level == 4) 2.8 * r + rng.nextDouble(1.0, 2.0) else 4.2 * r); val smudge = o + P.polar(rng.nextDouble(1.0, 2.0), rng.nextDouble() * 360)
            val trees = if (level < 4) emptyList() else List(4) { P(rng.nextDouble(1.0, 19.0), rng.nextDouble(1.0, 19.0)) }.filter { it far a > 2.2 && abs((it far o) - r) > 0.9 && it far smudge > 2.6 && it far o > 1.8 }
            if (level >= 4 && (trees.size < 3 || trees.indices.any { i -> (0 until i).any { j -> trees[i] far trees[j] < 2.0 } } || trees.none { it far o < r })) return@repeat
            val way = solve(house, first, trees, metres - 0.5) ?: return@repeat
            if (level == 1) { val g = dug(house, first, way, smudge, rng); if (best(g.stones.map { it.at })!!.reach > Dirt.PIT * 0.97) return@repeat; return g }
            return Ground(level, house, null, smudge, trees, metres, listOf(Stone("A", slipped(a, rng)))) }
        return known(level, rng) }
    private fun half(v: Double) = (v * 2).roundToInt() / 2.0
    private fun dug(o: Circle, first: Double, way: Pair<P, P>, smudge: P, rng: Random): Ground { val a = slipped(o.at(first), rng); val b = slipped(way.first, rng); val c = slipped(way.second, rng)
        return Ground(1, o, null, smudge, emptyList(), 0.0, listOf(Stone("A", a), Stone("B", b), Stone("C", c)), listOf(Trench(a, b), Trench(a, c))) }
    /** The field that was worked through by hand: stone A at (4, 11½), the fire at (10, 9). */
    fun known(level: Int, rng: Random): Ground { val o = Circle(P(10.0, 9.0), 6.5); val smudge = P(11.0, 7.8); val a = P(4.0, 11.5); return if (level == 1) Ground(1, o, null, smudge, emptyList(), 0.0, listOf(Stone("A", a), Stone("B", P(16.0, 11.5)), Stone("C", P(10.0, 15.5))), listOf(Trench(a, P(16.0, 11.5)), Trench(P(10.0, 11.5), P(10.0, 15.5))))
        else Ground(level, o, null, smudge, if (level >= 4) listOf(P(2.0, 4.0), P(18.0, 17.5), P(17.8, 3.0)) else emptyList(), if (level == 2) 27.5 else 20.0, listOf(Stone("A", slipped(a, rng)))) }
    /** Two houses, one built over the other. Four stones are from the one whose fire is wanted, one is not. */
    private fun two(rng: Random): Ground { repeat(400) { val r = rng.nextDouble(4.5, 6.0); val o = Circle(P(rng.nextDouble(r + 1, 19 - r), rng.nextDouble(r + 1, 19 - r)), r); val s = rng.nextDouble(3.5, 5.0); val d = rng.nextDouble(abs(r - s) + 2, r + s - 1.5); val n = Circle(o.c + P.polar(d, rng.nextDouble() * 360), s)
            if (n.c.x !in s + 0.7..19.3 - s || n.c.y !in s + 0.7..19.3 - s) return@repeat; val from = rng.nextDouble() * 360; val mine = List(4) { slipped(o.at(from + it * 90 + rng.nextDouble(-28.0, 28.0)), rng) }; val odd = slipped(n.at(rng.nextDouble() * 360), rng)
            val all = (mine.map { it to true } + (odd to false)).shuffled(rng); val ps = all.map { it.first }; if (ps.indices.any { i -> (0 until i).any { ps[i] far ps[it] < 2.6 } }) return@repeat
            if (abs((odd far o.c) - r) < 1.0 || !alone(ps, all.map { it.second })) return@repeat; if (triples(4).none { t -> (best(t.map { mine[it] })?.reach ?: 9.0) <= Dirt.PIT * 0.9 }) return@repeat
            return Ground(5, o, n, o.c + P.polar(rng.nextDouble(1.0, 1.8), rng.nextDouble() * 360), emptyList(), 0.0, all.mapIndexed { i, (p, m) -> Stone(('A' + i).toString(), p, m) }) }
        val o = Circle(P(9.0, 10.0), 5.5); val n = Circle(P(14.5, 13.0), 4.0); return Ground(5, o, n, P(10.0, 8.8), emptyList(), 0.0, listOf(Stone("A", o.at(20.0)), Stone("B", n.at(80.0), false), Stone("C", o.at(115.0)), Stone("D", o.at(200.0)), Stone("E", o.at(290.0)))) }
    fun triples(n: Int) = (0 until n).flatMap { i -> (0 until i).flatMap { j -> (0 until j).map { listOf(it, j, i) } } }
    /** Only the true four lie on one ring: every ring with the odd stone in it misses at least two others. */
    private fun alone(ps: List<P>, mine: List<Boolean>) = triples(ps.size).filter { t -> t.any { !mine[it] } }.all { t -> val o = around(ps[t[0]], ps[t[1]], ps[t[2]]); o == null || ps.indices.filter { it !in t }.all { abs((ps[it] far o.c) - o.r) > 0.8 } }
}

/** How Ella finds a house that a learner has buried: two trenches from the first stone, then two halfway lines. */
internal class Hunt(val house: Circle, rng: Random) { val a: P; val b: P; val c: P; val patch: Patch
    init { val first = rng.nextDouble() * 360; val w = Fields.solve(house, first, emptyList(), 99.0) ?: (house.at(first + 80) to house.at(first + 280)); a = house.at(first); b = w.first; c = w.second; patch = Patch.of(Beam.halfway(a, b), Beam.halfway(a, c))!! }
    val metres get() = (a far b) + (a far c) }
