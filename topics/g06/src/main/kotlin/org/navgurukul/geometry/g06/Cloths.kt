package org.navgurukul.geometry.g06

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.along
import org.navgurukul.geometry.core.geo.area
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.corners
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.core.geo.holds
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.core.geo.meetPieces
import org.navgurukul.geometry.core.geo.simple
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Look
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

// The game's cloth: ten steps across and up, with chalk lines from edge to edge.

/** A chalk line. [bow] is how far its middle swings to the left of straight; [gap] is the part, from 0 to 1, where the chalk is missing. */
class Chalk(val a: P, val b: P, val bow: Double = 0.0, val gap: ClosedFloatingPointRange<Double>? = null) {
    val pts: List<P> = if (bow == 0.0) listOf(a, b) else { val u = (b - a).unit.left; List(25) { val t = it / 24.0; along(a, b, t) + u * (4 * bow * t * (1 - t)) } }
    fun at(t: Double): P { val x = t.coerceIn(0.0, 1.0) * (pts.size - 1); val i = min(x.toInt(), pts.size - 2); return along(pts[i], pts[i + 1], x - i) }
    /** Where along this line, and along the other, they first cross; null when they do not cross on the cloth. */
    fun crosses(o: Chalk): Pair<Double, Double>? { for (i in 0 until pts.size - 1) for (j in 0 until o.pts.size - 1) { val p = meetPieces(pts[i], pts[i + 1], o.pts[j], o.pts[j + 1]) ?: continue
        return (i + (pts[i] far p) / (pts[i] far pts[i + 1])) / (pts.size - 1) to (j + (o.pts[j] far p) / (o.pts[j] far o.pts[j + 1])) / (o.pts.size - 1) }; return null }
    fun times(o: Chalk): Int { var n = 0; for (i in 0 until pts.size - 1) for (j in 0 until o.pts.size - 1) if (meetPieces(pts[i], pts[i + 1], o.pts[j], o.pts[j + 1]) != null) n++; return n }
    fun part(from: Double, to: Double): List<P> { val lo = min(from, to); val hi = max(from, to); val m = pts.size - 1; val mid = (1 until m).filter { it / m.toDouble() > lo + 1e-9 && it / m.toDouble() < hi - 1e-9 }.map { pts[it] }; val q = listOf(at(lo)) + mid + at(hi); return if (from <= to) q else q.reversed() }
    fun far(p: P) = (0 until pts.size - 1).minOf { gapToPiece(p, pts[it], pts[it + 1]) }
}

/** What the scissors do. [path] is where they went. */
sealed class Cut(val path: List<P>) {
    class Won(path: List<P>) : Cut(path)
    /** The chalk ran out. */ class Torn(path: List<P>, val line: Int) : Cut(path)
    class Bent(path: List<P>, val line: Int) : Cut(path)
    class Stained(path: List<P>, val stain: Int) : Cut(path)
    class LeftBehind(path: List<P>, val star: Int) : Cut(path)
    /** Two lines that never cross on the cloth. */ class NeverMeet(val a: Int, val b: Int) : Cut(emptyList())
    /** The path runs over itself. */ class Crossed(path: List<P>, val at: P) : Cut(path)
}

/** Where every line crosses every other, worked out once. */
class Web(lines: List<Chalk>) { private val n = lines.size; private val at = arrayOfNulls<Pair<Double, Double>>(n * n)
    init { for (i in 0 until n) for (j in i + 1 until n) lines[i].crosses(lines[j])?.let { at[i * n + j] = it; at[j * n + i] = it.second to it.first } }
    operator fun get(i: Int, j: Int) = at[i * n + j] }

class Cloth(val lines: List<Chalk>, val stars: List<P>, val stains: List<P>, val sides: Int = 3, private val web: Web = Web(lines)) {
    fun name(i: Int) = "${'A' + i}"
    /** Order matters only when there are four sides: then it is the walk. */
    fun write(pick: List<Int>) = if (sides == 3) pick.sorted().joinToString("") { name(it) } else tidyWalk(pick).joinToString("") { name(it) }
    /** Each walk written from its smallest letter, towards the smaller neighbour. */
    private fun tidyWalk(p: List<Int>): List<Int> { val i = p.indices.minBy { p[it] }; val n = p.size; return if (p[(i + 1) % n] < p[(i - 1).mod(n)]) List(n) { p[(i + it) % n] } else List(n) { p[(i - it).mod(n)] } }

    /** Follows the chosen lines from crossing to crossing. */
    fun cut(pick: List<Int>): Cut { val n = pick.size; val ls = pick.map { lines[it] }
        val at = Array(n) { DoubleArray(2) } // on line k: where it is joined from the line before, and where it leaves for the next
        for (k in 0 until n) { val m = (k + 1) % n; val x = web[pick[k], pick[m]] ?: return Cut.NeverMeet(pick[k], pick[m]); at[k][1] = x.first; at[m][0] = x.second }
        val legs = List(n) { ls[it].part(at[it][0], at[it][1]) }
        if (n == 4) for ((i, j) in listOf(0 to 2, 1 to 3)) for (u in legs[i].zipWithNext()) for (v in legs[j].zipWithNext()) meetPieces(u.first, u.second, v.first, v.second)?.let { return Cut.Crossed(legs.flatten(), it) }
        val path = ArrayList<P>()
        for (k in 0 until n) { val g = ls[k].gap; val lo = min(at[k][0], at[k][1]); val hi = max(at[k][0], at[k][1])
            if (g != null && g.start < hi - 1e-6 && g.endInclusive > lo + 1e-6) return Cut.Torn(path + ls[k].part(at[k][0], if (at[k][0] < at[k][1]) max(g.start, lo) else min(g.endInclusive, hi)), pick[k])
            path += legs[k] }
        val ring = path.dropLast(1)
        ls.indices.firstOrNull { ls[it].bow != 0.0 }?.let { return Cut.Bent(path, pick[it]) }
        stains.indices.firstOrNull { holds(ring, stains[it]) }?.let { return Cut.Stained(path, it) }
        stars.indices.firstOrNull { !holds(ring, stars[it]) }?.let { return Cut.LeftBehind(path, it) }
        return Cut.Won(path) }

    /** Every choice there is: sets of three, or walks of four. */
    val choices: List<List<Int>> by lazy { val n = lines.size; val out = ArrayList<List<Int>>()
        if (sides == 3) for (i in 0 until n) for (j in i + 1 until n) for (k in j + 1 until n) out += listOf(i, j, k)
        else for (i in 0 until n) for (j in i + 1 until n) for (k in j + 1 until n) for (l in k + 1 until n) { out += listOf(i, j, k, l); out += listOf(i, k, j, l); out += listOf(i, j, l, k) }
        out }
    /** The quick way to see that a choice fails, without following the scissors. */
    private fun hopeless(pick: List<Int>): Boolean { if (pick.any { lines[it].bow != 0.0 }) return true; val n = pick.size; val q = List(n) { k -> val x = web[pick[k], pick[(k + 1) % n]] ?: return true; lines[pick[k]].at(x.first) }; return stars.any { !holds(q, it) } || stains.any { holds(q, it) } }
    val wins by lazy { choices.filter { !hopeless(it) && cut(it) is Cut.Won } }
    val answer get() = wins.first()
    fun flag(pick: List<Int> = answer): List<P> { val n = pick.size; return List(n) { k -> val x = web[pick[k], pick[(k + 1) % n]]!!; lines[pick[k]].at(x.first) } }
    /** A choice that wins for someone who does not mind one kind of fault. */
    fun trap(fault: (Cut) -> Boolean): List<Int>? { return choices.filter { sound.hopeless(it).not() && fault(cut(it)) && sound.cut(it) is Cut.Won }.minByOrNull { write(it) } }
    private val sound by lazy { Cloth(lines.map { Chalk(it.a, it.b) }, stars, stains, sides) }
    /** Which flags can be cut that hold every star and no stain. */
    fun fits(stars: List<P>) = Cloth(lines, stars, stains, sides, web).wins

    /** A star may lie here: on the cloth, clear of every line and of the other stars. [more] asks for that much room to spare. */
    fun takes(p: P, stars: List<P>, more: Double = 0.0) = p.x in 0.4..9.6 && p.y in 0.4..9.6 && lines.all { it.far(p) > 0.25 + more } && stars.none { it far p < 0.8 + more }

    /** One end of each line to hold its letter, as far from the others as can be. Null when two would sit on each other. */
    val beads: List<P>? by lazy { val out = ArrayList<P>(); fun go(i: Int): Boolean { if (i == lines.size) return true
        for (p in listOf(lines[i].b, lines[i].a).map { bead(it) }.sortedByDescending { p -> out.minOfOrNull { it far p } ?: 9.0 }) if (out.all { it far p >= APART }) { out += p; if (go(i + 1)) return true; out.removeAt(out.size - 1) }
        return false }
        if (go(0)) out.toList() else null }
    companion object { /** Beads stand this far outside the cloth. */ const val OUT = 0.62; /** Far enough for a finger to choose between two. */ const val APART = 1.499
        fun bead(p: P) = P(if (p.x < 1e-6) -OUT else if (p.x > 10 - 1e-6) 10 + OUT else p.x, if (p.y < 1e-6) -OUT else if (p.y > 10 - 1e-6) 10 + OUT else p.y) }
}

/** A puzzle for the learner to finish: lay stars on [cloth] until only [flag] holds them all. These [stars] are one way to do it. */
class Goal(val cloth: Cloth, val flag: List<Int>, val stars: List<P>, /** How often two stars laid blindly on the flag would do. */ val luck: Double = 0.0) { /** No fewer will do. */ val few get() = stars.size }

/** Makes cloths. It starts from the flag, so each can be solved, and keeps only those with exactly one answer. */
object Tailor {
    private val BOX = listOf(P(0, 0), P(10, 0), P(10, 10), P(0, 10))
    /** The line through two points, out to the sides of the cloth. */
    fun across(p: P, q: P): Pair<P, P>? { val hits = ArrayList<P>(); for (i in 0..3) meet(p, q, BOX[i], BOX[(i + 1) % 4])?.let { x -> if (x.x in -1e-7..10 + 1e-7 && x.y in -1e-7..10 + 1e-7 && hits.none { it far x < 1e-3 }) hits += P(x.x.coerceIn(0.0, 10.0), x.y.coerceIn(0.0, 10.0)) }
        return if (hits.size == 2) hits[0] to hits[1] else null }

    /** The cloth worked out by hand and checked by a script: B, D, F. */
    val FIRST = Cloth(listOf(Chalk(P(0, 8), P(6, 0), bow = 0.9), Chalk(P(0, 9), P(7.5, 0)), Chalk(P(10, 4), P(0, 8.5), gap = 0.53..0.63), Chalk(P(5, 0), P(10, 9)), Chalk(P(6.5, 0), P(10, 5.5)), Chalk(P(10, 3.5), P(0, 7.5)), Chalk(P(10, 0.5), P(3, 10))),
        listOf(P(4.5, 4.5), P(6, 4), P(6, 3)), listOf(P(7.5, 2.5), P(6, 1)))

    fun cloth(level: Int, rng: Random, look: Look = Look(tilt = 0.5)): Cloth {
        // Turning a flag to sit as asked is the slow part, so each turned flag gets many chances.
        repeat(40) { k -> val f = flag(level, rng, if (k > 24) Look(tilt = rng.nextDouble()) else look) ?: return@repeat; repeat(12) { make(level, rng, f)?.let { return it } } }
        return if (level == 5) FOUR else FIRST }
    /** A four-sided cloth to fall back on. */
    val FOUR = Cloth(listOf(Chalk(P(1, 0), P(3, 10)), Chalk(P(0, 2), P(10, 1)), Chalk(P(8, 0), P(7, 10)), Chalk(P(0, 8), P(10, 7)), Chalk(P(10, 3), P(4, 10))), listOf(P(3, 3), P(6, 6.6), P(6.5, 2.4)), listOf(P(9, 9)), 4)

    /** A cloth of straight lines and one good-sized flag that blind stars seldom single out. */
    fun goal(rng: Random, look: Look = Look(tilt = 0.5)): Goal { var best: Goal? = null
        repeat(12) { k -> val c = plain(cloth(3, rng, if (k < 8) look else Look(tilt = rng.nextDouble()))); val all = c.fits(emptyList())
            for (g in all.filter { area(c.flag(it)) > 7 }.shuffled(rng)) { val x = single(c, g, all) ?: continue; if (x.few > 1 && x.luck < LUCK) return x; if (best.let { it == null || it.luck > x.luck }) best = x } }
        return best ?: plain(FIRST).let { c -> val all = c.fits(emptyList()); all.firstNotNullOf { single(c, it, all) } } }
    const val LUCK = 0.12
    private fun plain(c: Cloth) = Cloth(c.lines.map { Chalk(it.a, it.b) }, emptyList(), emptyList())
    /**
     * The fewest stars that shut out every rival of [mine], among [all] the flags of the cloth. Null when no stars can.
     * Lines cut the flag into patches, and all of one patch lies inside the same rivals, so it is enough to try patch by patch.
     */
    private fun single(c: Cloth, mine: List<Int>, all: List<List<Int>>): Goal? { val f = c.flag(mine); val rivals = all.filter { it != mine }.map { c.flag(it) }; if (rivals.isEmpty() || rivals.size > 62) return null
        val patches = (1..24).flatMap { x -> (1..24).map { P(x / 2.5, it / 2.5) } }.filter { holds(f, it) && c.takes(it, emptyList(), 0.1) }.groupBy { s -> rivals.foldIndexed(0L) { i, m, r -> if (holds(r, s)) m or (1L shl i) else m } }
        fun lay(from: List<Long>, left: Int, rest: Long, stars: List<P>): List<P>? { if (rest == 0L) return stars; if (left == 0) return null
            for ((i, m) in from.withIndex()) { if (rest and m == rest) continue; val s = patches.getValue(m).firstOrNull { c.takes(it, stars, 0.1) } ?: continue; lay(from.drop(i + 1), left - 1, rest and m, stars + s)?.let { return it } }
            return null }
        val order = patches.keys.sortedBy { it.countOneBits() }; val n = patches.values.sumOf { it.size }.toDouble(); val luck = patches.entries.sumOf { (a, p) -> patches.entries.sumOf { (b, q) -> if (a and b == 0L) p.size * q.size else 0 } } / (n * n)
        for (k in 1..5) lay(order, k, (1L shl rivals.size) - 1, emptyList())?.let { return Goal(c, mine, it, luck) }
        return null }

    private fun flag(level: Int, rng: Random, look: Look): List<P>? {
        val base = if (level == 5) ring(4, rng.nextInt(2), true, rng).ps else { val a = rng.nextDouble(if (level == 4) 24.0 else 38.0, 80.0); val b = rng.nextDouble(if (level == 4) 24.0 else 38.0, 84.0); if (180 - a - b < (if (level == 4) 22 else 34)) return null; tri(a, b).ps }
        return look.pose(base, rng) }
    /** The flag laid somewhere near the middle, 5 to 6.6 steps across. */
    private fun lay(q: List<P>, rng: Random): List<P> { val w = q.maxOf { it.x } - q.minOf { it.x }; val h = q.maxOf { it.y } - q.minOf { it.y }; val k = rng.nextDouble(5.0, 6.6) / max(w, h)
        val c = P((q.minOf { it.x } + q.maxOf { it.x }) / 2, (q.minOf { it.y } + q.maxOf { it.y }) / 2); val to = P(rng.nextDouble(4.4, 5.6), rng.nextDouble(4.4, 5.6)); return q.map { to + (it - c) * k } }

    private fun make(level: Int, rng: Random, turned: List<P>): Cloth? {
        val f = lay(turned, rng); val n = f.size; if (area(f) < 5) return null; val c = centroid(f); val sound = ArrayList<Chalk>(); val sides = List(n) { across(f[it], f[(it + 1) % n]) ?: return null }
        sides.forEach { (a, b) -> sound += Chalk(a, b) }
        val lines = ArrayList(sound)
        /** A side moved out from the flag and turned a little. */
        fun beside(i: Int, bow: Boolean = false, gap: Boolean = false): Chalk? { val a = f[i]; val b = f[(i + 1) % n]; val m = (a + b) / 2.0; val u = (b - a).unit.left.let { if ((it dot (m - c)) < 0) -it else it }; val o = u * rng.nextDouble(0.9, 1.7); val t = rng.nextDouble(-9.0, 9.0)
            val (p, q) = across(spin(a, m, t) + o, spin(b, m, t) + o) ?: return null
            if (bow) return Chalk(p, q, (if (rng.nextBoolean()) 1 else -1) * (p far q) * rng.nextDouble(0.09, 0.13))
            if (gap) { val at = ((foot(m, p, q) - p).len / (p far q) + rng.nextDouble(-0.06, 0.06)); return Chalk(p, q, gap = at - 0.05..at + 0.05) }
            return Chalk(p, q) }
        fun loose(): Chalk? { val p = P(rng.nextDouble(1.0, 9.0), rng.nextDouble(1.0, 9.0)); val (a, b) = across(p, p + P.polar(1.0, rng.nextDouble(180.0))) ?: return null; return Chalk(a, b) }
        val order = (0 until n).shuffled(rng)
        /** Lines must be easy to tell apart, and to cross cleanly. */
        fun clear(u: Chalk, m: Int): Boolean { if ((u.a far u.b) < 5) return false
            for (j in 0 until m) { val v = lines[j]; if (min(min(u.a far v.a, u.a far v.b), min(u.b far v.a, u.b far v.b)) < 0.55 || u.times(v) > 1) return false
                val x = u.crosses(v)?.let { u.at(it.first) } ?: continue; val lean = org.navgurukul.geometry.core.geo.angle(u.a, u.b, u.b + (v.b - v.a)); if (min(lean, 180 - lean) < 9) return false
                if ((0 until m).any { it != j && lines[it].far(x) < 0.3 }) return false }
            for (i in 0 until m) for (j in 0 until i) lines[i].crosses(lines[j])?.let { (t, _) -> if (u.far(lines[i].at(t)) < 0.3) return false }
            return true }
        /** Tries a line until it fits in with the others. */
        fun add(make: () -> Chalk?): Boolean { repeat(24) { val u = make(); if (u != null && clear(u, lines.size)) { lines += u; return true } }; return false }
        for (i in lines.indices) if (!clear(lines[i], i)) return null
        val all = when (level) { 1 -> add { loose() }
            2 -> add { beside(order[0]) } && add { loose() }
            3, 4 -> add { beside(order[0], bow = true) } && add { beside(order[1], gap = true) } && add { beside(order[2]) } && add { loose() }
            else -> add { beside(order[0]) } && add { loose() } }
        if (!all) return null
        if (Cloth(lines, emptyList(), emptyList(), n, Web(lines)).beads == null) return null
        // Stars well inside, spread out, off every line.
        val stars = ArrayList<P>(); val want = if (level == 1) 2 else 3
        for (t in 0 until 160) { if (stars.size == want) break; val w = List(n) { rng.nextDouble() }; val s = f.indices.fold(P.O) { q, i -> q + f[i] * w[i] } / w.sum(); if (holds(f, s) && f.indices.all { gapToPiece(s, f[it], f[(it + 1) % n]) > 0.5 } && lines.all { it.far(s) > 0.42 } && stars.all { it far s > 1.25 }) stars += s }
        if (stars.size < want) return null
        // A stain in every other flag that would do as well.
        val stains = ArrayList<P>(); val names = lines.indices.shuffled(rng); val mixed = names.map { lines[it] }; val web = Web(mixed)
        for (round in 0 until 4) { val cl = Cloth(mixed, stars, stains.toList(), n, web); val rivals = cl.wins.filter { w -> w.map { names[it] }.toSet() != (0 until n).toSet() || n == 4 && (cl.flag(w).any { p -> f.none { it far p < 1e-4 } }) }; if (rivals.isEmpty()) break
            if (stains.size > 2) return null; val r = cl.flag(rivals.random(rng)); var put: P? = null
            for (t in 0 until 120) { val w = List(n) { rng.nextDouble() }; val s = r.indices.fold(P.O) { q, i -> q + r[i] * w[i] } / w.sum(); if (!holds(f, s) && holds(r, s) && f.indices.all { gapToPiece(s, f[it], f[(it + 1) % n]) > 0.62 } && lines.all { it.far(s) > 0.5 } && s.x in 0.7..9.3 && s.y in 0.7..9.3 && stains.all { it far s > 1.4 }) { put = s; break } }
            stains += put ?: return null }
        val out = Cloth(mixed, stars, stains, n, web)
        if (out.beads == null || out.wins.size != 1 || out.flag().any { p -> f.none { it far p < 1e-4 } }) return null
        if (n == 4 && !simple(f)) return null
        if (level in 3..4 && (out.trap { it is Cut.Bent } == null || out.trap { it is Cut.Torn } == null)) return null
        if (n == 3 && corners(f).min() < 18) return null
        return out }
    private fun foot(p: P, a: P, b: P) = org.navgurukul.geometry.core.geo.foot(p, a, b)
}
