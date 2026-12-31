package org.navgurukul.geometry.g21

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.area
import org.navgurukul.geometry.core.geo.gap
import org.navgurukul.geometry.core.geo.holds
import org.navgurukul.geometry.core.geo.meetPieces
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.simple
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.min
import kotlin.random.Random

/** A stall that wants shade: its cloth hangs from two hooks on the walls, and is tied to [tips] poles. */
internal data class Stall(val name: String, val a: P, val b: P, val wants: Double, val tips: Int = 1) {
    val slanted get() = a.x != b.x && a.y != b.y
    val wide get() = a far b
    /** The cloth when it is tied to these poles, going round without crossing itself. */
    fun cloth(ps: List<P>): List<P> = if (ps.size < 2) listOf(a, b) + ps else listOf(listOf(a, b, ps[0], ps[1]), listOf(a, b, ps[1], ps[0])).let { q -> q.firstOrNull { simple(it) } ?: q[0] }
    /** How far out a cloth with one loose corner must reach. */
    val out get() = 2 * wants / wide
}

/** A yard seen from above, 10 m across and 12 m deep: stalls, poles, and which poles give every stall its shade. */
internal class Yard(val stalls: List<Stall>, val poles: List<P>) {
    /** For each stall, every set of poles that gives just the shade it wants. */
    val fits: List<List<Set<Int>>> = stalls.map { s -> ties(s.tips).filter { t -> abs(area(s.cloth(t.map { poles[it] })) - s.wants) < 1e-6 } }
    private fun ties(tips: Int) = if (tips == 1) poles.indices.map { setOf(it) } else poles.indices.flatMap { i -> (i + 1 until poles.size).map { setOf(i, it) } }.filter { t -> t.map { poles[it] }.let { (p, q) -> (p far q) >= 2 } }
    fun cloth(s: Int, tie: Set<Int>) = stalls[s].cloth(tie.map { poles[it] })
    /** One pole for each corner, and no cloth over another. */
    fun goes(ties: List<Set<Int>>): Boolean { for (i in ties.indices) for (j in i + 1 until ties.size) if (clash(i, ties[i], j, ties[j])) return false; return true }
    fun clash(i: Int, t: Set<Int>, j: Int, u: Set<Int>) = t.any { it in u } || crosses(cloth(i, t), cloth(j, u))
    fun ways(from: List<List<Set<Int>>> = fits, most: Int = 3): List<List<Set<Int>>> { val out = ArrayList<List<Set<Int>>>(); fun go(at: List<Set<Int>>) { if (out.size >= most) return; if (at.size == stalls.size) { out += at; return }; for (t in from[at.size]) if (at.indices.none { clash(it, at[it], at.size, t) }) go(at + listOf(t)) }; go(emptyList()); return out }
    /** The way that is right; with one stall, the first pole that works. */
    val answer: List<Set<Int>> by lazy { ways(most = 1).firstOrNull() ?: stalls.map { emptySet() } }
    fun shade(s: Int, tie: Set<Int>) = area(cloth(s, tie))
    fun right(ties: List<Set<Int>>) = ties.size == stalls.size && ties.withIndex().all { (i, t) -> t in fits[i] } && goes(ties)
    fun write(ties: List<Set<Int>>) = ties.withIndex().joinToString(" ") { (i, t) -> stalls[i].name + " " + t.sorted().joinToString("+") { "${num(poles[it].x)},${num(poles[it].y)}" } }
    /** How far a pole is from a stall's string: square-on, and to the nearer hook. */
    fun off(s: Int, p: Int) = gap(poles[p], stalls[s].a, stalls[s].b)
    fun slant(s: Int, p: Int) = min(poles[p] far stalls[s].a, poles[p] far stalls[s].b)
    /** What someone with this wrong rule would tie, when their rule finds a way. */
    fun byRule(bug: String): List<Set<Int>>? { if (stalls.any { it.tips > 1 }) return null
        val from = stalls.indices.map { s -> poles.indices.filter { p -> if (bug == Bug.HALF) abs(off(s, p) - stalls[s].out / 2) < 0.05 else abs(slant(s, p) - stalls[s].out) < 0.35 && abs(off(s, p) - stalls[s].out) > 0.35 }.map { setOf(it) } }
        return ways(from, 1).firstOrNull() }
}
/** True when two cloths lie over each other: more than an edge or a corner in common. */
internal fun crosses(p: List<P>, q: List<P>): Boolean { fun pull(ps: List<P>): List<P> { val c = org.navgurukul.geometry.core.geo.centroid(ps); return ps.map { c + (it - c) * 0.999 } }
    val a = pull(p); val b = pull(q); for (i in a.indices) for (j in b.indices) if (meetPieces(a[i], a[(i + 1) % a.size], b[j], b[(j + 1) % b.size]) != null) return true
    return holds(a, org.navgurukul.geometry.core.geo.centroid(b)) || holds(b, org.navgurukul.geometry.core.geo.centroid(a)) || b.any { holds(a, it) } || a.any { holds(b, it) } }

internal object Yards {
    const val W = 10; const val H = 12
    enum class Kind { PLAIN, FOUR, SLANTED }
    /** No two begin alike: the wall shows only the first letter. */
    val names = listOf("Sweets", "Tailor", "Books", "Flowers", "Pots", "Lamps", "Mangoes", "Grain")
    /** A yard worked out by hand and checked: it is used when chance finds nothing. */
    val sure get() = Yard(listOf(Stall("Sweets", P(2, 12), P(7, 12), 15.0), Stall("Tailor", P(0, 1), P(0, 4), 9.0), Stall("Books", P(10, 1), P(10, 9), 16.0)), listOf(P(6, 1), P(3, 3), P(5, 4), P(7, 5), P(3, 6), P(5, 7), P(7, 8), P(2, 9), P(6, 10)))

    /** A string between two hooks on one wall, or across a corner. */
    private fun hooks(rng: Random, slanted: Boolean, most: Int): Pair<P, P> { if (slanted) { val (u, v) = if (rng.nextBoolean()) 3 to 4 else 4 to 3; return when (rng.nextInt(4)) { 0 -> P(u, 0) to P(0, v); 1 -> P(W - u, 0) to P(W, v); 2 -> P(u, H) to P(0, H - v); else -> P(W - u, H) to P(W, H - v) } }
        val wall = rng.nextInt(4); val long = if (wall < 2) W else H; val w = rng.nextInt(3, most + 1); val at = rng.nextInt(0, long - w + 1); return when (wall) { 0 -> P(at, 0) to P(at + w, 0); 1 -> P(at, H) to P(at + w, H); 2 -> P(0, at) to P(0, at + w); else -> P(W, at) to P(W, at + w) } }
    private val inner = (1 until W).flatMap { x -> (1 until H).map { P(x, it) } }

    private fun one(rng: Random, n: Int, kind: Kind, many: Boolean): Yard? { val stalls = ArrayList<Stall>(); val poles = ArrayList<P>(); val tag = names.shuffled(rng); val special = rng.nextInt(n)
        fun free(p: P) = poles.none { (it far p) < 2 - 1e-9 }
        val laid = ArrayList<List<P>>(); fun clear(c: List<P>) = laid.none { crosses(it, c) }
        for (i in 0 until n) { val (a, b) = hooks(rng, kind == Kind.SLANTED && i == special, if (n > 3) 5 else 8); if (stalls.any { s -> meetPieces(s.a, s.b, a, b) != null || gapBetween(s, a, b) < 0.9 }) return null
            val d = a far b; val four = kind == Kind.FOUR && i == special
            if (four) { val out = (3..7).shuffled(rng).first().toDouble(); val row = inner.filter { free(it) && abs(gap(it, a, b) - out) < 1e-6 }.shuffled(rng); val p = row.firstOrNull() ?: return null; val q = row.firstOrNull { it far p in 2.0..6.0 } ?: return null; val s = Stall(tag[i], a, b, 0.0, 2); val holds = area(s.cloth(listOf(p, q))); if (!simple(s.cloth(listOf(p, q))) || !clear(s.cloth(listOf(p, q)))) return null; laid += s.cloth(listOf(p, q)); stalls += s.copy(wants = holds); poles += p; poles += q }
            else { val able = inner.filter { free(it) && gap(it, a, b) in 3.0..(if (n > 3) 6.0 else 8.0) && (d * gap(it, a, b)).let { x -> abs(x - Math.rint(x)) < 1e-6 } }; val s = Stall(tag[i], a, b, 0.0); val p = able.filter { clear(s.cloth(listOf(it))) }.randomOrNull(rng) ?: return null; laid += s.cloth(listOf(p)); stalls += s.copy(wants = Math.rint(area(s.cloth(listOf(p))) * 2) / 2); poles += p
                if (many) repeat(2) { able.filter { free(it) && same(gap(it, a, b), gap(p, a, b)) }.randomOrNull(rng)?.let { poles += it } } } }
        // Poles for those who measure on the slant, forget the half, or are a metre out.
        for (s in stalls.shuffled(rng)) { val out = s.out; fun trap(ok: (P) -> Boolean) { if (poles.size < 10) inner.filter { free(it) && ok(it) }.randomOrNull(rng)?.let { poles += it } }
            trap { p -> abs(min(p far s.a, p far s.b) - out) < 0.35 && abs(gap(p, s.a, s.b) - out) > 0.6 }; trap { p -> abs(gap(p, s.a, s.b) - out / 2) < 0.05 }; trap { p -> abs(abs(gap(p, s.a, s.b) - out) - 1) < 0.05 } }
        while (poles.size < min(10, 5 + 2 * n)) poles += inner.filter { free(it) }.randomOrNull(rng) ?: break
        return if (poles.size < 5 + n) null else Yard(stalls, poles.shuffled(rng)) }
    private fun gapBetween(s: Stall, a: P, b: P) = minOf(org.navgurukul.geometry.core.geo.gapToPiece(s.a, a, b), org.navgurukul.geometry.core.geo.gapToPiece(s.b, a, b), org.navgurukul.geometry.core.geo.gapToPiece(a, s.a, s.b), org.navgurukul.geometry.core.geo.gapToPiece(b, s.a, s.b))

    /** How often someone who only looks, and misjudges each cloth by about a fifth, would tie them all right. */
    fun byEye(y: Yard, rng: Random, tries: Int = 40): Double { val all = y.stalls.map { s -> if (s.tips == 1) y.poles.indices.map { setOf(it) } else y.poles.indices.flatMap { i -> (i + 1 until y.poles.size).map { setOf(i, it) } } }
        // The best few by eye for each stall are enough to look through.
        var won = 0; repeat(tries) { val near = all.mapIndexed { s, ts -> ts.map { it to abs(ln(y.shade(s, it).coerceAtLeast(1e-3) * exp(0.2 * gauss(rng)) / y.stalls[s].wants)) }.sortedBy { it.second }.take(6) }
            var best: List<Set<Int>>? = null; var low = 1e9; fun go(at: List<Set<Int>>, sum: Double) { if (sum >= low) return; if (at.size == near.size) { best = at; low = sum; return }; for ((t, off) in near[at.size]) if (at.indices.none { y.clash(it, at[it], at.size, t) }) go(at + listOf(t), sum + off) }; go(emptyList(), 0.0)
            if (best != null && y.right(best!!)) won++ }; return won / tries.toDouble() }
    private fun gauss(rng: Random): Double { var s = -6.0; repeat(12) { s += rng.nextDouble() }; return s }

    /** Yards made since the start that chance could not find: they fall back on [sure]. Tests watch it. */
    var fellBack = 0
    /** A yard of [n] stalls with just one answer, which neither a wrong rule nor a good eye finds. [one] false: a single stall that several poles suit. */
    fun make(rng: Random, n: Int, kind: Kind = Kind.PLAIN, one: Boolean = true): Yard { repeat(900) { val y = one(rng, n, kind, !one) ?: return@repeat
            if (one) { if (y.ways(most = 2).size != 1) return@repeat } else if (y.fits[0].size !in 3..4) return@repeat
            // Somebody who measures on the slant must go wrong at one stall at least.
            if (one && y.answer.withIndex().filter { (s, _) -> y.stalls[s].tips == 1 }.all { (s, t) -> t.any { p -> abs(y.slant(s, p) - y.stalls[s].out) < 0.35 } }) return@repeat
            if (one && byEye(y, rng, if (n > 3) 16 else 30) > 0.30) return@repeat; return y }
        fellBack++; return sure }
}
