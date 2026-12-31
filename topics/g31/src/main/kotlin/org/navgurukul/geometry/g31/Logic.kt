package org.navgurukul.geometry.g31

import org.navgurukul.geometry.core.geo.Figure
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.Reasoner
import org.navgurukul.geometry.core.geo.SameLength
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.around
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.convex
import org.navgurukul.geometry.core.geo.foot
import org.navgurukul.geometry.core.geo.gap
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.core.geo.holds
import org.navgurukul.geometry.core.geo.inside
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.signedArea
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.sqrt
import kotlin.random.Random

// What is fair to whom, and the big tent. Plain Kotlin, no Compose.

internal object Bug {
    const val SPOT = "one-spot"; const val SIDE = "one-side"; const val SLANT = "slant-to-wall"; const val FAR = "to-far-corner"
    const val INSIDE = "always-inside"; const val CENTRE = "one-centre"; const val HALVES = "balance-halves"; const val LEAST = "equal-is-least"
    val ALL = listOf(SPOT, SIDE, SLANT, FAR, INSIDE, CENTRE, HALVES, LEAST)
}

/** Do these facts, such as "PA = PD", force PA = PM, so that the third fair line goes through [p]? The geometry engine decides, on the figure as it stands. */
internal fun forces(a: P, d: P, m: P, p: P, facts: List<String>): Boolean { val f = Figure().free("A", a).free("D", d).free("M", m).free("P", p); val given = facts.filter { 'X' !in it }.map { it.split(" = ").let { (x, y) -> SameLength(x, y) } }.filter { it.holds(f) }
    return Reasoner(given, f).follows(SameLength("PA", "PM")) }
/** 25, 7.5 or 20.3: at most [places] decimals, and no empty ones. */
internal fun num(x: Double, places: Int = 1): String { var k = 1.0; repeat(places) { k *= 10 }; val v = round(x * k) / k; return if (abs(v - round(v)) < 1e-9) "${round(v).toLong()}" else "$v" }
internal fun said(p: P) = "(${num(p.x)}, ${num(p.y)})".replace("-", "−")

/** The whole line of places equally far from [a] and [d]: two points of it. */
internal fun fairLine(a: P, d: P): Pair<P, P> { val m = mid(a, d); return m to m + (d - a).left }
/** The nearest place that is fair to both. */
internal fun settle(p: P, a: P, d: P): P { val (m, n) = fairLine(a, d); return foot(p, m, n) }
/** The one place equally far from all three; null when they stand in a row. */
internal fun spot(a: P, d: P, m: P): P? = around(a, d, m)?.c?.takeIf { it.len < 1e6 }
/** Who is nearest: the place in [ps]. */
internal fun nearest(p: P, ps: List<P>): Int { var best = 0; var least = Double.MAX_VALUE; for (i in ps.indices) { val x = ps[i].x - p.x; val y = ps[i].y - p.y; val d = x * x + y * y; if (d < least) { least = d; best = i } }; return best }
/** Which of [far] are as small as any, and which as large, as far as the numbers on the screen can tell. */
internal fun ends(far: List<Double>, by: Double = 0.05): Pair<List<Int>, List<Int>> { val low = far.min(); val high = far.max(); return far.indices.filter { far[it] <= low + by } to far.indices.filter { far[it] >= high - by } }
/** Flags set for [places]: how many places were found, and how many flags stand anywhere else. "2", "1", "0", or "1, and 2 elsewhere"; two flags on one place are one place, and with every place found they are one flag too many. */
internal fun counted(flags: List<P>, places: List<P>, by: Double): String { val at = flags.map { f -> places.indices.filter { (places[it] far f) <= by }.minByOrNull { places[it] far f } ?: -1 }; val hit = at.filter { it >= 0 }.toSet().size; val off = at.count { it < 0 }
    return if (off > 0) "$hit, and $off elsewhere" else if (hit == places.size) "${flags.size}" else "$hit" }
/** The line that halves the corner at [v]: a point one step along it. */
internal fun halving(a: P, v: P, b: P): P = v + ((a - v).unit + (b - v).unit).unit

/** Where the dry patch of a three-walled yard stands once the water has come [w] in from every wall: the yard shrunk towards the last dry spot. */
internal fun dry(yard: List<P>, w: Double): List<P> { val c = inside(yard[0], yard[1], yard[2]); val k = (1 - w / c.r).coerceIn(0.0, 1.0); return yard.map { c.c + (it - c.c) * k } }
/** Distance to the nearest wall of a convex yard with its corners anticlockwise; below 0 outside. */
internal fun depth(p: P, yard: List<P>): Double { var least = Double.MAX_VALUE; for (i in yard.indices) { val a = yard[i]; val b = yard[(i + 1) % yard.size]; val g = ((b - a) cross (p - a)) / (b - a).len; if (g < least) least = g }; return least }
internal fun anti(ps: List<P>) = if (signedArea(ps) < 0) ps.reversed() else ps

/** The place from which the three walks together are shortest: by walking downhill, exact to a thousandth. */
internal fun leastTotal(ps: List<P>): P { fun f(p: P) = ps.sumOf { it far p }
        var p = (ps + centroid(ps)).minBy(::f); var s = ps[0] far ps[1]
    while (s > 1e-4) { val q = List(8) { p + P.polar(s, it * 45.0) }.minBy(::f); if (f(q) < f(p) - 1e-12) p = q else s /= 2 }; return p }
/** The place whose longest walk is shortest: the middle of the longest side when the corner facing it is square or wide, else the place fair to all three. */
internal fun leastLongest(ps: List<P>): P { val i = ps.indices.maxBy { angle(ps[(it + 1) % 3], ps[it], ps[(it + 2) % 3]) }; val a = ps[(i + 1) % 3]; val b = ps[(i + 2) % 3]; return if (angle(a, ps[i], b) >= 90 - 1e-9) mid(a, b) else spot(ps[0], ps[1], ps[2])!! }

// ---------------------------------------------------------------- places drawn by hand

/** A rule for places on a sheet 12 by 12 cm: how far any point is from obeying it, every place that does, and pieces to lay for those who cannot draw. */
internal class Rule(val truth: List<P>, val far: (P) -> Double, val pieces: List<Piece>)
internal class Piece(val name: String, val ps: List<P>, val right: Boolean)
/** Every place [d] from the stick ab: two straight lines and two round ends. */
internal fun aroundStick(a: P, b: P, d: Double): Rule { val u = (b - a).unit; val n = u.left; fun end(c: P, from: Double) = (0..20).map { c + P.polar(d, from + it * 9.0) }
        val one = listOf(a + n * d, b + n * d); val two = listOf(a - n * d, b - n * d); val r = end(b, u.dir - 90); val l = end(a, u.dir + 90)
    val box = { c: P, s: Double -> listOf(c + n * d, c + n * d + u * (d * s), c - n * d + u * (d * s), c - n * d) }
    return Rule(even(one, 0.2) + even(two, 0.2) + even(r, 0.2) + even(l, 0.2), { p -> abs(gapToPiece(p, a, b) - d) }, listOf(Piece("line 1", one, true), Piece("line 2", two, true), Piece("round end 1", l, true), Piece("round end 2", r, true), Piece("square end 1", box(a, -1.0), false), Piece("square end 2", box(b, 1.0), false))) }
/** Every place as far from the road through [c] along [u] as from the one along [v]: two lines, square to each other. */
internal fun betweenRoads(c: P, u: P, v: P, half: Double): Rule { val s = (u.unit + v.unit).unit; val t = s.left; fun across(w: P, k: Double = half) = listOf(c - w * k, c + w * k)
        val off = P.polar(1.0, u.dir + 90); val odd = P.polar(1.0, (u.dir + v.dir) / 2 + 58)
    return Rule(even(across(s), 0.25) + even(across(t), 0.25), { p -> minOf(gap(p, c, c + s), gap(p, c, c + t)) }, listOf(Piece("line 1", across(s), true), Piece("line 2", across(off), false), Piece("line 3", across(t), true), Piece("line 4", across(odd), false))) }
/** How a drawing compares with every place asked for: [missed] places with no ink near, and [extra] ink with no place near. */
internal class Compared(val missed: List<Boolean>, val extra: List<Boolean>) { val lost = missed.count { it } / missed.size.coerceAtLeast(1).toDouble(); val over = if (extra.isEmpty()) 0.0 else extra.count { it } / extra.size.toDouble()
    val good get() = lost < 0.08 && over < 0.12 }
/** [far]: how far a point is from the nearest place asked for, wherever it lies, also off the paper. */
internal fun compared(truth: List<P>, ink: List<P>, by: Double, far: (P) -> Double) = Compared(truth.map { t -> ink.none { it far t <= by } }, ink.map { far(it) > by })
/** Points at even steps along a bent line. */
internal fun even(ps: List<P>, step: Double): List<P> { if (ps.size < 2) return ps; val out = arrayListOf(ps[0]); for (i in 1 until ps.size) { val a = ps[i - 1]; val b = ps[i]; val n = (a far b).div(step).toInt() + 1; for (k in 1..n) out += a + (b - a) * (k / n.toDouble()) }; return out }

// ---------------------------------------------------------------- the big tent

/** A fenced field, 20 by 20 steps of 2 m, or a yard with other straight walls, corners anticlockwise. */
internal class Meadow(val trees: List<P>, val walls: List<P> = FENCE, /** Pairs of trees whose fair line is drawn from the start. */ val given: List<Pair<Int, Int>> = emptyList()) {
    /** How far the canvas opens round a pole at [c] before it meets a tree or the fence. */
    fun room(c: P): Double { var least = depth(c, walls); for (t in trees) { val d = t far c; if (d < least) least = d }; return least }
    /** The trees that stop it there. */
    fun touching(c: P, by: Double = 1e-6): List<Int> { val r = room(c); return trees.indices.filter { abs((trees[it] far c) - r) <= by } }
    /** The walls that stop it there. */
    fun walled(c: P, by: Double = 1e-6): List<Int> { val r = room(c); return walls.indices.filter { abs(gapTo(c, it) - r) <= by } }
    private fun gapTo(c: P, i: Int): Double { val a = walls[i]; val b = walls[(i + 1) % walls.size]; return ((b - a) cross (c - a)) / (b - a).len }
    companion object { const val SIDE = 20; const val STEP = 2; val FENCE = listOf(P(0, 0), P(SIDE, 0), P(SIDE, SIDE), P(0, SIDE)) }
}
/** The widest tent of a field: its pole, its radius and the trees (or corners) whose lines cross there. */
internal class Tent(val pole: P, val r: Double, val by: List<Int>)
internal class Puzzle(val level: Int, val field: Meadow, val best: Tent, val tries: Int = 0)

internal object Fields {
    private val NAMED = listOf(P(0, 10), P(0, 14), P(4, 19), P(6, 14), P(10, 6), P(18, 6), P(18, 14))
    /** Checked by hand and by brute force: used if luck runs out. */
    val CHECKED = Meadow(NAMED).let { Puzzle(3, it, widestTree(it)!!) }

    /** Every place that is fair to three of the trees and inside the fence. */
    fun crossings(m: Meadow): List<Tent> { val out = ArrayList<Tent>(); val t = m.trees
        for (i in t.indices) for (j in i + 1 until t.size) for (k in j + 1 until t.size) { val c = around(t[i], t[j], t[k]) ?: continue; if (depth(c.c, m.walls) <= 0) continue; out += Tent(c.c, c.r, listOf(i, j, k)) }; return out }
    fun widestTree(m: Meadow): Tent? = crossings(m).filter { m.room(it.pole) >= it.r - 1e-9 }.maxByOrNull { it.r }
    /** Rings through three trees that look wider than the best but have another tree inside. */
    fun tempting(m: Meadow, best: Tent) = crossings(m).filter { it.r > best.r + 0.3 && depth(it.pole, m.walls) >= it.r * 0.8 && m.room(it.pole) < it.r - 0.8 }.distinctBy { said(it.pole) }

    /** Whether [best] is the widest of all, wherever the pole stands, and by a clear step. */
    private fun clear(m: Meadow, best: Tent, crossings: List<Tent>): Boolean { if (crossings.any { (it.pole far best.pole) > 1e-6 && m.room(it.pole) > best.r - 0.5 }) return false
        // The room changes by no more than the pole moves, so this grid leaves nowhere for a wider tent to hide.
        for (i in 1 until 2 * Meadow.SIDE) for (j in 1 until 2 * Meadow.SIDE) { val q = P(i / 2.0, j / 2.0); if ((q far best.pole) > 1.0 && m.room(q) > best.r - 0.36) return false }
        return true }

    private fun scatter(rng: Random, n: Int): List<P> { val out = ArrayList<P>(); var tries = 0; while (out.size < n && tries++ < 400) { val p = P(rng.nextInt(0, 21), rng.nextInt(0, 21)); if (out.none { it far p < 3 }) out += p }; return out }

    /** Levels 1 to 4: trees. 5: straight walls and no trees. 6: plant a tree. */
    fun make(rng: Random, level: Int): Puzzle { if (level == 5) return yard(rng); if (level == 6) return plant(rng); val n = when (level) { 1 -> 4; 2 -> 5; 3 -> 7; else -> 8 }
        for (k in 1..20_000) { val m = Meadow(scatter(rng, n)); val best = widestTree(m) ?: continue; if (best.r < 4 || best.r > 8.5) continue; val three = best.by.map { m.trees[it] }; if (!holds(three, best.pole)) continue
            val low = (0..2).minOf { angle(three[(it + 1) % 3], three[it], three[(it + 2) % 3]) }; if (low < 30) continue // two of its lines must cross clearly
            if (level >= 3 && tempting(m, best).size < level - 2) continue
            if (!clear(m, best, crossings(m))) continue
            val g = if (level == 1) listOf(best.by.shuffled(rng).take(2).sorted().let { it[0] to it[1] }) else emptyList()
            return Puzzle(level, Meadow(m.trees, given = g), best, k) }
        return CHECKED }

    /** Every crossing of two halving lines inside a yard. */
    fun halvers(m: Meadow): List<Tent> { val w = m.walls; val n = w.size; fun h(i: Int) = w[i] to halving(w[(i + n - 1) % n], w[i], w[(i + 1) % n])
        val out = ArrayList<Tent>()
        for (i in 0 until n) for (j in i + 1 until n) { val (a, b) = h(i); val (c, d) = h(j); val p = meet(a, b, c, d) ?: continue; if (depth(p, w) > 1e-6 && ((p - a) dot (b - a)) > 0 && ((p - c) dot (d - c)) > 0) out += Tent(p, m.room(p), listOf(i, j)) }; return out }
    private fun yard(rng: Random): Puzzle { for (k in 1..20_000) { val ps = anti(List(5) { P(rng.nextInt(0, 21), rng.nextInt(0, 21)) }.let { q -> val c = centroid(q); q.sortedBy { (it - c).dir } }); if (!convex(ps) || ps.indices.any { ps[it] far ps[(it + 1) % 5] < 5 } || (0..4).any { angle(ps[(it + 4) % 5], ps[it], ps[(it + 1) % 5]) !in 55.0..150.0 }) continue
            val m = Meadow(emptyList(), ps); val all = halvers(m); val best = all.maxByOrNull { it.r } ?: continue; if (best.r < 4 || m.walled(best.pole).size < 3) continue
            if (all.any { (it.pole far best.pole) > 1e-6 && it.r > best.r - 0.5 }) continue
            if ((1 until 40).any { i -> (1 until 40).any { j -> val q = P(i / 2.0, j / 2.0); (q far best.pole) > 1.0 && m.room(q) > best.r - 0.2 } }) continue
            return Puzzle(5, m, best, k) }
        return CHECKED }

    /** Climbs from [q] to the widest tent near by. */
    private fun climb(q0: P, room: (P) -> Double): Tent { var q = q0; var at = room(q); var s = 0.5; while (s > 0.002) { var moved = false; for (d in 0 until 16) { val n = q + WAYS16[d] * s; val v = room(n); if (v > at + 1e-9) { q = n; at = v; moved = true; break } }; if (!moved) s /= 2 }; return Tent(q, at, emptyList()) }
    private val WAYS16 = List(16) { P.polar(1.0, it * 22.5) }
    /** The widest tent anywhere, by looking everywhere. */
    fun widest(m: Meadow, grid: List<Pair<P, Double>> = look(m), tree: P? = null, starts: Int = 24): Tent { val room: (P) -> Double = if (tree == null) m::room else { p -> minOf(m.room(p), p far tree) }; val top = ArrayList<P>()
        for ((q, _) in grid.map { (q, r) -> q to if (tree == null) r else minOf(r, q far tree) }.sortedByDescending { it.second }) { if (top.size == starts) break; if (top.none { it far q < 1.2 }) top += q }
        val best = top.map { climb(it, room) }.maxBy { it.r }; return Tent(best.pole, best.r, m.touching(best.pole, 0.02)) }
    /** The room at every half step inside the fence. */
    fun look(m: Meadow): List<Pair<P, Double>> = (1 until 2 * Meadow.SIDE).flatMap { i -> (1 until 2 * Meadow.SIDE).map { j -> P(i / 2.0, j / 2.0).let { it to m.room(it) } } }.filter { it.second > 1 }
    /** How wide a tent still fits once a tree is planted at each whole step where one may stand. Only places under the widest tent change anything. */
    fun plants(m: Meadow, best: Tent): Map<P, Double> { val grid = look(m); val out = LinkedHashMap<P, Double>(); for (x in 1 until 20) for (y in 1 until 20) { val p = P(x, y); if ((p far best.pole) < best.r - 1e-6 && m.trees.none { it far p < 1.5 }) out[p] = widest(m, grid, p, 5).r }; return out }
    private fun plant(rng: Random): Puzzle { val p = make(rng, 2); return Puzzle(6, Meadow(p.field.trees), p.best, p.tries) }
}

/** What a pitched canvas says about itself. */
internal enum class Stop { WIDEST, HIDDEN, ONE, TWO, SMALLER, WALL }
internal fun stopped(p: Puzzle, pole: P, wanted: List<Int>): Stop { val r = p.field.room(pole); val t = p.field.touching(pole, 1e-4); val walls = p.field.walled(pole, 1e-4)
    return when { r >= p.best.r - 0.02 -> Stop.WIDEST; p.level == 5 -> if (walls.size >= 3) Stop.SMALLER else Stop.WALL; t.isEmpty() -> Stop.WALL; wanted.isNotEmpty() && t.any { it !in wanted } && t.none { it in wanted } -> Stop.HIDDEN; t.size >= 3 -> Stop.SMALLER; t.size == 2 -> Stop.TWO; else -> Stop.ONE } }

/** Sides of a triangle set down with the first side level, corners anticlockwise: a facing side a, and so on. */
internal fun triangle(a: Double, b: Double, c: Double): List<P> { val x = (b * b + c * c - a * a) / (2 * c); return listOf(P(0.0, 0.0), P(c, 0.0), P(x, sqrt(maxOf(0.0, b * b - x * x)))) }
