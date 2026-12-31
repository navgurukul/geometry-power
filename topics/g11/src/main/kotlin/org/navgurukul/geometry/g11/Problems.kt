package org.navgurukul.geometry.g11

import org.navgurukul.geometry.core.geo.Kind
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.make
import org.navgurukul.geometry.kit.Problem
import kotlin.math.abs
import kotlin.random.Random

/** An answer given inside a way in, a repair or the game, where the question belongs to the scene. */
internal class Told(override val family: String, override val difficulty: Double, override val answer: String, override val bugAnswers: Map<String, String> = emptyMap()) : Problem

/** Hang every true name on a shape. [ps] is null when only its promises are told. */
internal class TrueNames(val kind: Kind, val ps: List<P>?, val offered: List<Kind>, val words: List<Vow>) : Problem {
    override val family = Fam.NAMES
    val right = offered.filter { it in kind.names }
    override val difficulty = (0.15 + 0.12 * (right.size - 1) + if (ps == null) 0.15 else 0.0).coerceIn(0.0, 1.0)
    override val answer = right.told()
    private val leans = ps != null && (0..3).none { i -> val d = (ps[(i + 1) % 4] - ps[i]).dir % 180; minOf(d, 180 - d) < 8 }
    private val square = Kind.RECTANGLE in kind.names
    override val bugAnswers = mapOf(
        Bug.EXCLUDE to setOf(kind), Bug.LEAN to if (square) kind.names - Kind.PARALLELOGRAM else kind.names, Bug.LONG to kind.names - (if (kind == Kind.SQUARE) setOf(Kind.RECTANGLE) else emptySet()),
        Bug.TILT to if (kind == Kind.SQUARE && leans) kind.names - Kind.SQUARE - Kind.RECTANGLE else kind.names, Bug.EVEN to kind.names + if (Kind.RHOMBUS in kind.names) setOf(Kind.SQUARE) else emptySet(),
    ).mapValues { (_, names) -> offered.filter { it in names }.told() }.filterValues { it != answer }
    /** The same question about the figure as it is really drawn. */
    fun drawn(as_: List<P>) = TrueNames(kind, as_, offered, words)
    companion object {
        fun any(rng: Random): TrueNames { val kind = listOf(Kind.SQUARE, Kind.SQUARE, Kind.RECTANGLE, Kind.RHOMBUS, Kind.PARALLELOGRAM, Kind.KITE, Kind.TRAPEZIUM).random(rng); val rest = NAMES.filter { it != kind && it != Kind.QUADRILATERAL }.shuffled(rng)
            val n = 4 + rng.nextInt(2); val words = when (kind) { Kind.SQUARE -> listOf(listOf(Vow.EVEN, Vow.BOX), listOf(Vow.HALVED, Vow.SAME, Vow.SQUARE_ON)).random(rng); Kind.RECTANGLE -> listOf(listOf(Vow.BOX), listOf(Vow.HALVED, Vow.SAME)).random(rng)
                Kind.RHOMBUS -> listOf(listOf(Vow.EVEN), listOf(Vow.HALVED, Vow.SQUARE_ON)).random(rng); Kind.PARALLELOGRAM -> listOf(listOf(Vow.BOTH_PARALLEL), listOf(Vow.HALVED), listOf(Vow.OPPOSITE)).random(rng); Kind.KITE -> listOf(Vow.SQUARE_ON, Vow.ONE_HALVED); else -> listOf(Vow.ONE_PARALLEL) }
            // With words only, a name is true when everything that fits has it.
            val told = rng.nextInt(4) == 0; return TrueNames(kind, if (told) null else make(kind, rng), (listOf(kind) + rest.take(n - 1)).sortedBy { NAMES.indexOf(it) }, words) } }
}

/** "Every [b] is [a]": or only some, or never. With [a] null: "has just one square corner". [seen]: some examples are shown. */
internal class EverySome(val b: Kind, val a: Kind?, val seen: Boolean) : Problem {
    override val family = Fam.EVERY
    override val answer = truth(b, a)
    override val difficulty = 0.30 + (if (answer == "some") 0.15 else 0.0) + (if (answer == "never") 0.15 else 0.0) + (if (setOf(a, b).any { it == Kind.KITE || it == Kind.TRAPEZIUM }) 0.10 else 0.0) + if (seen) 0.0 else 0.10
    override val bugAnswers = buildMap { if (a != null) { put(Bug.EXCLUDE, "never"); if (a in b.names) { if (a == Kind.PARALLELOGRAM && b in setOf(Kind.RECTANGLE, Kind.SQUARE)) put(Bug.LEAN, "never"); if (a == Kind.RECTANGLE && b == Kind.SQUARE) put(Bug.LONG, "never") } else { if (b in a.names) put(Bug.REVERSE, "every"); if (b == Kind.RHOMBUS && a in setOf(Kind.SQUARE, Kind.RECTANGLE)) put(Bug.EVEN, "every") } } }.filterValues { it != answer }
    /** Examples of [b], some that are [a] and some that are not, as far as there are both. */
    val yes = shapes(b).filter { a(it) }; val no = shapes(b).filter { !a(it) }
    private fun a(q: List<P>) = if (a == null) squares(q) == 1 else a in named(vows(q))
    companion object { private fun shapes(k: Kind) = SORTS.filter { k in it.names }.flatMap { it.shapes }
        fun truth(b: Kind, a: Kind?): String { if (a != null && a in b.names) return "every"; val s = shapes(b).map { if (a == null) squares(it) == 1 else a in named(vows(it)) }; return if (s.all { it }) "every" else if (s.any { it }) "some" else "never" }
        fun any(rng: Random): EverySome { val some = NAMES.drop(1); while (true) { val b = some.random(rng); val a = if (rng.nextInt(5) == 0) null else some.random(rng); if (a != b) return EverySome(b, a, rng.nextBoolean()) } } }
}

/** Two sticks, cut by the crossing into [p] and [q], and into [r] and [s], and the angle they cross at. Which name says most about the thread? */
internal class ReadSticks(val p: Int, val q: Int, val r: Int, val s: Int, val deg: Int, val drawn: Boolean) : Problem {
    override val family = Fam.STICKS
    val halved = p == q && r == s; val same = p + q == r + s; val square = deg == 90
    val kind = when { halved && same && square -> Kind.SQUARE; halved && same -> Kind.RECTANGLE; halved && square -> Kind.RHOMBUS; halved -> Kind.PARALLELOGRAM; square && (p == q || r == s) -> Kind.KITE; p * s == q * r || p * r == q * s -> Kind.TRAPEZIUM; else -> Kind.QUADRILATERAL }
    override val difficulty = 0.25 + (if (drawn) 0.0 else 0.15) + (if (same && !halved) 0.15 else 0.0) + if (square && !halved) 0.15 else 0.0
    override val answer = kind.say
    override val bugAnswers = buildMap { if (same && !halved) put(Bug.STICKS, if (square) "square" else "rectangle"); if (square && !halved) put(Bug.CROSS, if (same) "square" else "rhombus") }.filterValues { it != answer }
    /** The four tips, in the order the thread goes. */
    val tips: List<P> get() { val u = P.polar(1.0, deg.toDouble()); return listOf(P(-p, 0), u * -r.toDouble(), P(q, 0), u * s.toDouble()) }
    companion object {
        fun any(rng: Random): ReadSticks { val want = listOf(Kind.SQUARE, Kind.RECTANGLE, Kind.RHOMBUS, Kind.PARALLELOGRAM, Kind.KITE, Kind.KITE, Kind.TRAPEZIUM, Kind.TRAPEZIUM, Kind.QUADRILATERAL, Kind.QUADRILATERAL).random(rng); fun d() = rng.nextInt(2, 10)
            val even = rng.nextInt(3) > 0; val see = rng.nextInt(3) > 0; val lean = listOf(50, 60, 70).random(rng)
            while (true) { val a = d(); val b = d(); val x = when (want) {
                Kind.SQUARE -> ReadSticks(a, a, a, a, 90, see); Kind.RECTANGLE -> ReadSticks(a, a, a, a, lean, see); Kind.RHOMBUS -> ReadSticks(a, a, b, b, 90, see); Kind.PARALLELOGRAM -> ReadSticks(a, a, b, b, lean, see)
                Kind.KITE -> { val c = d(); if (rng.nextBoolean()) ReadSticks(a, a, b, c, 90, see) else ReadSticks(b, c, a, a, 90, see) }
                Kind.TRAPEZIUM -> { val k = rng.nextInt(1, 4); if (even) ReadSticks(a, b, a, b, if (rng.nextInt(3) == 0) 90 else lean, see) else ReadSticks(a, b, a * k, b * k, lean, see) }
                else -> { val c = d(); ReadSticks(a, b, c, if (even) a + b - c else d(), if (rng.nextInt(3) == 0) 90 else lean, see) } }
                // Pieces that differ must differ to the eye, and no stick may be a stub beside the other.
                fun far(u: Int, v: Int) = u == v || maxOf(u, v) >= 1.25 * minOf(u, v)
                val all = listOf(x.p, x.q, x.r, x.s); val (g, h) = (x.p + x.q) to (x.r + x.s)
                if (x.kind == want && all.all { it in 2..9 } && far(x.p, x.q) && far(x.r, x.s) && far(g, h) && maxOf(g, h) <= 2.6 * minOf(g, h) && clear(x)) return x } }
        /** A trapezium that is only just missed would look like one. */
        private fun clear(x: ReadSticks) = x.kind != Kind.QUADRILATERAL && x.kind != Kind.KITE || listOf(x.p * x.s to x.q * x.r, x.p * x.r to x.q * x.s).all { (u, v) -> maxOf(u, v) >= 1.3 * minOf(u, v) } }
}

/** Some promises are kept, and perhaps one is broken. Must it be a [kind]? */
internal class MustIt(val yes: List<Vow>, val no: Vow?, val kind: Kind) : Problem {
    override val family = Fam.MUST
    override val answer = must(kind, yes, listOfNotNull(no))
    override val difficulty = (0.35 + 0.10 * (yes.size + (if (no == null) 0 else 1) - 1) + (if (answer == "might") 0.15 else 0.0) + if (no != null) 0.10 else 0.0).coerceAtMost(1.0)
    override val bugAnswers = BELIEFS.associateWith { must(kind, yes, listOfNotNull(no), believed(it)) }.filterValues { it != answer }
    val sorts get() = fits(yes, listOfNotNull(no))
    companion object {
        fun any(rng: Random): MustIt { val tricky = rng.nextInt(3) > 0; while (true) { val n = 1 + rng.nextInt(3); val vs = Vow.entries.shuffled(rng).take(n + 1); val no = if (rng.nextInt(3) == 0) vs[n] else null; val m = MustIt(vs.take(n).sorted(), no, NAMES.drop(2).random(rng))
            // Every promise must add something, or it is only noise.
            val spare = m.yes.any { v -> fits(m.yes - v, listOfNotNull(no)).size == m.sorts.size } || no != null && fits(m.yes).size == m.sorts.size
            if (m.sorts.isNotEmpty() && !spare && (!tricky || m.bugAnswers.isNotEmpty()) && (m.answer != "can't" || rng.nextInt(4) == 0) && m.yes.none { it == vowOf(m.kind) }) return m } }
        private fun vowOf(k: Kind) = when (k) { Kind.RHOMBUS -> Vow.EVEN; Kind.RECTANGLE -> Vow.BOX; Kind.PARALLELOGRAM -> Vow.BOTH_PARALLEL; else -> null } }
}

/** It is a [from] already. Which single promises would make it a [to]? */
internal class OneMore(val from: Kind, val to: Kind, val offered: List<Vow>) : Problem {
    override val family = Fam.WORD
    val right = offered.filter { works(from, to, it) }
    override val answer = right.joinToString("; ") { it.say }
    override val difficulty = (0.45 + 0.10 * (right.size - 1) + if (offered.all { it.sticks }) 0.15 else 0.0).coerceAtMost(1.0)
    override val bugAnswers = BELIEFS.associateWith { bug -> val w = believed(bug); offered.filter { works(from, to, it, w) }.joinToString("; ") { it.say }.ifEmpty { "none" } }.filterValues { it != answer }
    companion object {
        fun works(from: Kind, to: Kind, v: Vow, among: List<Sort> = SORTS): Boolean { val f = among.filter { from in it.names && it keeps v }; return f.isNotEmpty() && f.all { to in it.names } }
        private val pairs = NAMES.flatMap { a -> NAMES.filter { b -> a != b && a in b.names }.map { a to it } }
        fun any(rng: Random): OneMore { while (true) { val (a, b) = pairs.random(rng); val sticks = rng.nextInt(3) == 0; val pool = Vow.entries.filter { !sticks || it.sticks }; val (yes, no) = pool.partition { works(a, b, it) }; if (yes.isEmpty() || no.isEmpty()) continue
            val y = yes.shuffled(rng).take(1 + rng.nextInt(minOf(4, yes.size))); val n = no.sortedByDescending { v -> (if (BELIEFS.any { works(a, b, v, believed(it)) }) 1.0 else 0.0) + rng.nextDouble() }.take(if (sticks) 4 - y.size else maxOf(1, 5 - y.size)); if (n.isEmpty()) continue; return OneMore(a, b, (y + n).sorted()) } } }
}

/** It is an [a] and a [b] at once. The name that says most about everything that is both. */
internal class BothNames(val a: Kind, val b: Kind, val drawn: Boolean) : Problem {
    override val family = Fam.BOTH
    val kind = top(shared(a, b))
    override val answer = kind.say
    override val difficulty = 0.50 + (if (Kind.KITE == a || Kind.KITE == b) 0.15 else 0.0) + (if (drawn) 0.0 else 0.10) - if (a in b.names || b in a.names) 0.20 else 0.0
    override val bugAnswers = mapOf(Bug.EXCLUDE to "nothing").let { m -> if (kind == Kind.SQUARE && Kind.RHOMBUS in setOf(a, b)) m else if (kind == Kind.RHOMBUS && b !in a.names && a !in b.names) m + (Bug.EVEN to "square") else m }
    companion object { fun shared(a: Kind, b: Kind) = SORTS.filter { a in it.names && b in it.names }.map { it.names }.reduce { x, y -> x intersect y }
        val PAIRS = listOf(Kind.KITE to Kind.RECTANGLE, Kind.KITE to Kind.PARALLELOGRAM, Kind.RHOMBUS to Kind.RECTANGLE, Kind.KITE to Kind.TRAPEZIUM, Kind.PARALLELOGRAM to Kind.RHOMBUS, Kind.RECTANGLE to Kind.PARALLELOGRAM, Kind.TRAPEZIUM to Kind.RECTANGLE)
        fun any(rng: Random): BothNames { val (a, b) = PAIRS.random(rng); return if (rng.nextBoolean()) BothNames(a, b, rng.nextBoolean()) else BothNames(b, a, rng.nextBoolean()) } }
}

/** Loop the thread round four pegs: a [kind], perhaps [also] another kind, perhaps [not] one, perhaps with no level side. Some orders cannot be filled. */
internal class MakeOne(val kind: Kind, val also: Kind? = null, val not: Kind? = null, val leans: Boolean = false) : Problem {
    override val family = Fam.MAKE
    fun ok(q: List<Pegs.Peg>): Boolean { val n = Pegs.names(q); return kind in n && (also == null || also in n) && (not == null || not !in n) && (!leans || !Pegs.level(q)) }
    val ways by lazy { Pegs.every(kind).filter { ok(it) } }
    override val answer = if (ways.isEmpty()) "none" else "fits"
    override val difficulty = (0.20 + (if (not != null || also != null) 0.15 else 0.0) + (if (leans) 0.20 else 0.0) + if (ways.size < 20) 0.15 else 0.0).coerceAtMost(1.0)
    override val bugAnswers = buildMap { if (leans && kind in setOf(Kind.SQUARE, Kind.RECTANGLE)) put(Bug.TILT, "none"); if (also != null) put(Bug.EXCLUDE, "none"); if (kind == Kind.RECTANGLE && also == Kind.RHOMBUS) put(Bug.LONG, "none"); if (not == Kind.SQUARE && kind == Kind.RHOMBUS) put(Bug.EVEN, "none")
        // An order that cannot be filled: to someone who thinks one name shuts out the other, any [kind] fills it.
        if (not != null && not in kind.names) { put(Bug.EXCLUDE, kind.say); if (not == Kind.PARALLELOGRAM) put(Bug.LEAN, kind.say) } }.filterValues { it != answer }
    /** What was handed over, in words: a [kind] is told as one, whatever more it is. */
    fun said(q: List<Pegs.Peg>) = if (ok(q)) "fits" else Pegs.names(q).let { if (kind in it) kind.say else top(it).say }
    val say get() = "'${kind.say}'" + (if (also != null) " that is also a '${also.say}'" else "") + (if (not != null) " that is 'no ${not.say}'" else "") + if (leans) " with 'no level side'" else ""
    companion object {
        val ORDERS by lazy { listOf(MakeOne(Kind.RECTANGLE), MakeOne(Kind.PARALLELOGRAM), MakeOne(Kind.RHOMBUS), MakeOne(Kind.KITE), MakeOne(Kind.SQUARE), MakeOne(Kind.PARALLELOGRAM, not = Kind.RECTANGLE), MakeOne(Kind.TRAPEZIUM, not = Kind.PARALLELOGRAM), MakeOne(Kind.RECTANGLE, also = Kind.RHOMBUS), MakeOne(Kind.KITE, also = Kind.RECTANGLE), MakeOne(Kind.KITE, not = Kind.RHOMBUS),
            MakeOne(Kind.RHOMBUS, not = Kind.SQUARE), MakeOne(Kind.RECTANGLE, not = Kind.SQUARE), MakeOne(Kind.SQUARE, leans = true), MakeOne(Kind.RHOMBUS, leans = true), MakeOne(Kind.RECTANGLE, leans = true), MakeOne(Kind.RECTANGLE, not = Kind.SQUARE, leans = true), MakeOne(Kind.PARALLELOGRAM, not = Kind.RHOMBUS, leans = true),
            MakeOne(Kind.RECTANGLE, also = Kind.KITE, leans = true), MakeOne(Kind.RECTANGLE, not = Kind.PARALLELOGRAM), MakeOne(Kind.SQUARE, not = Kind.RHOMBUS)) } }
}

/** Problems near a difficulty, from all the families. */
internal object Makes {
    fun any(rng: Random, difficulty: Double): Problem { val all = List(28) { one(rng, it % 7) }; val near = all.filter { abs(it.difficulty - difficulty) < 0.08 }; return near.ifEmpty { listOf(all.minBy { abs(it.difficulty - difficulty) }) }.random(rng) }
    fun one(rng: Random, family: Int): Problem = when (family) { 0 -> TrueNames.any(rng); 1 -> EverySome.any(rng); 2 -> ReadSticks.any(rng); 3 -> MustIt.any(rng); 4 -> OneMore.any(rng); 5 -> BothNames.any(rng); else -> MakeOne.ORDERS.random(rng) }
    /** A problem in which this wrong rule gives another answer than the truth. */
    fun reveals(bug: String, rng: Random, families: List<Int> = (0..6).toList(), fits: (Problem) -> Boolean = { true }): Problem { repeat(6000) { val p = one(rng, families.random(rng)); if (bug in p.bugAnswers && fits(p)) return p }; return one(rng, families[0]) }
}
