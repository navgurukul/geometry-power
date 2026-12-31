package org.navgurukul.geometry.core.geo

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign

/**
 * A move of the whole plane. Each one is kept as p → [m]·p + [s], or [m]·p̄ + [s] when the sheet is turned [over] (points as complex numbers),
 * so moves can be joined and undone, and two lists of moves that end up the same are the same.
 */
class Move private constructor(private val m: P, private val s: P, val over: Boolean) {
    /** In plain words: nothing, slide, spin, flip, flip and slide along the mirror, grow, spin and grow, flip and grow. */
    enum class Way { STAY, SLIDE, SPIN, FLIP, GLIDE, GROW, SPIN_GROW, FLIP_GROW }

    /** How many times as big things get: 1 when sizes stay. */
    val size get() = m.len
    /** Degrees turned, above −180 up to 180, anticlockwise above 0. For a flip use [mirror]. */
    val turn: Double get() = if (over) 0.0 else m.dir.let { if (it > 180) it - 360 else it }
    private val keeps get() = abs(size - 1) < TINY
    /** Along the mirror, pointing right or straight up. */
    private val rail: P get() { val d = P.polar(1.0, m.dir / 2); return if (d.x < -TINY || abs(d.x) <= TINY && d.y < 0) -d else d }
    val way: Way get() = when {
        over -> if (!keeps) Way.FLIP_GROW else if (abs(s dot rail) < TINY * (1 + s.len)) Way.FLIP else Way.GLIDE
        abs(turn) < TINY * 60 -> if (!keeps) Way.GROW else if (s.len < TINY) Way.STAY else Way.SLIDE
        else -> if (keeps) Way.SPIN else Way.SPIN_GROW }
    /** The point that stays put in a spin or a grow, else null. */
    val centre: P? get() = when (way) { Way.SPIN, Way.GROW, Way.SPIN_GROW -> s per P(1.0, 0.0) - m; Way.FLIP_GROW -> ((m mul s.bar) + s) / (1 - size * size); else -> null }
    /** Two points on the mirror line of a flip or glide, one apart. */
    val mirror: Pair<P, P>? get() = if (!over) null else (centre ?: (s / 2.0)).let { it to it + rail }
    /** The arrow of a slide, or of the slide along the mirror in a glide. */
    val step: P get() = when (way) { Way.SLIDE -> s; Way.GLIDE -> rail * (s dot rail); else -> P.O }
    /** How much: length of a slide or glide, degrees of a spin, times of a grow. */
    val by: Double get() = when (way) { Way.SLIDE, Way.GLIDE -> step.len; Way.SPIN -> turn; Way.GROW, Way.SPIN_GROW, Way.FLIP_GROW -> size; else -> 0.0 }

    fun apply(p: P) = (m mul (if (over) p.bar else p)) + s
    fun apply(ps: List<P>) = ps.map { apply(it) }
    /** This move first, then [n]. */
    infix fun then(n: Move) = if (n.over) Move(n.m mul m.bar, (n.m mul s.bar) + n.s, !over) else Move(n.m mul m, (n.m mul s) + n.s, over)
    fun undo(): Move { val k = P(1.0, 0.0) per (if (over) m.bar else m); return Move(k, -(k mul (if (over) s.bar else s)), over) }
    /** True when both put every point in the same place. */
    fun same(o: Move, slack: Double = 1e-6) = over == o.over && m.near(o.m, slack) && s.near(o.s, slack * (1 + s.len))
    /** Where [p] is when share [t] of the move is done, for animation. A flip lifts the sheet over its mirror. */
    fun part(p: P, t: Double): P = when (way) { Way.STAY -> p; Way.SLIDE -> p + s * t
        Way.SPIN, Way.GROW, Way.SPIN_GROW -> centre!!.let { it + ((p - it) mul P.polar(size.pow(t), turn * t)) }
        else -> { val (a, b) = mirror!!; val f = foot(p, a, b); val u = if (way == Way.GLIDE) (2 * t).coerceAtMost(1.0) else t; val q = f + (p - f) * cos(PI * u)
            when (way) { Way.GLIDE -> q + step * (2 * t - 1).coerceAtLeast(0.0); Way.FLIP_GROW -> grow(q, a, size.pow(t)); else -> q } } }

    /** "slide 3 right and 2 up", "quarter turn clockwise", "flip over an upright line", "grow to 2 times the size". */
    fun name(): String {
        fun n(v: Double) = Exact.of(Math.round(abs(v) * 10) / 10.0).about(1)
        val spin = turn.let { val way = if (it > 0) "anticlockwise" else "clockwise"; if (abs(abs(it) - 180) < 0.05) "half turn" else if (abs(abs(it) - 90) < 0.05) "quarter turn $way" else "turn ${n(it)}° $way" }
        val grow = if (size > 1) "grow to ${Exact.of(size).about()} times the size" else "shrink to ${Exact.rat(size, 12) ?: Exact.of(size).about()} of the size"
        val line = if (abs(rail.y) < 1e-6) "a level line" else if (abs(rail.x) < 1e-6) "an upright line" else "a slanted line"
        return when (way) { Way.STAY -> "stay in place"
            Way.SLIDE -> "slide " + listOfNotNull("${n(s.x)} ${if (s.x > 0) "right" else "left"}".takeIf { abs(s.x) >= 0.05 }, "${n(s.y)} ${if (s.y > 0) "up" else "down"}".takeIf { abs(s.y) >= 0.05 }).joinToString(" and ").ifEmpty { "a tiny bit" }
            Way.SPIN -> spin; Way.FLIP -> "flip over $line"; Way.GLIDE -> "flip over $line, then slide ${n(by)} along it"; Way.GROW -> grow; Way.SPIN_GROW -> "$spin, then $grow"; Way.FLIP_GROW -> "flip over $line, then $grow" } }
    override fun toString() = name()

    companion object {
        private const val TINY = 1e-9
        val STAY = Move(P(1.0, 0.0), P.O, false)
        fun slide(v: P) = Move(P(1.0, 0.0), v, false)
        fun slide(right: Number, up: Number) = slide(P(right, up))
        /** Anticlockwise for [deg] above 0. */
        fun spin(about: P, deg: Double) = grown(about, tidy(P.polar(1.0, deg)))
        /** Over the line ab. */
        fun flip(a: P, b: P): Move { val d = (b - a).unit; val m = d mul d; return Move(m, a - (m mul a.bar), true) }
        /** Over the line ab, then [along] it in the direction from a to b. */
        fun glide(a: P, b: P, along: Double) = flip(a, b) then slide((b - a).unit * along)
        /** Everything [k] times as far from [from]. Below 0 it comes out on the other side. */
        fun grow(from: P, k: Double) = grown(from, P(k, 0.0))
        private fun grown(c: P, m: P) = Move(m, c - (m mul c), false)
        /** cos 90° should be 0, not almost 0. */
        private fun tidy(p: P) = P(if (abs(p.x) < 1e-15) 0.0 else p.x, if (abs(p.y) < 1e-15) 0.0 else p.y)

        /** The simplest move that takes each point of [a] to the point of [b] in the same place in the list. */
        internal fun fit(a: List<P>, b: List<P>, over: Boolean, mayGrow: Boolean, slack: Double): Move? {
            if (a.size != b.size || a.isEmpty()) return null
            val ca = centroid(a); val cb = centroid(b); val big = b.maxOf { it far cb }; val e = slack * maxOf(big, a.maxOf { it far ca }) + 1e-12 * (1 + cb.len)
            fun ok(v: Move) = v.takeIf { a.indices.all { i -> v.apply(a[i]).near(b[i], e) } }
            fun from(m: P) = Move(m, cb - (m mul (if (over) ca.bar else ca)), over)
            if (!over) { ok(STAY)?.let { return it }; ok(from(P(1.0, 0.0)))?.let { return it } }
            val low = a.sumOf { (it - ca).let { d -> d dot d } }; if (low < 1e-300) return null
            val m = a.indices.map { i -> (b[i] - cb) mul (a[i] - ca).let { if (over) it else it.bar } }.reduce(P::plus) / low; if (m.len < 1e-9) return null
            if (over) { val g = from(m.unit); ok(Move(g.m, g.s - g.step, true))?.let { return it } } else if (mayGrow) ok(from(P(m.len, 0.0)))?.let { return it }
            return ok(from(m.unit)) ?: if (mayGrow) ok(from(m)) else null }
    }
}
private infix fun P.mul(o: P) = P(x * o.x - y * o.y, x * o.y + y * o.x)
private val P.bar get() = P(x, -y)
private infix fun P.per(o: P) = (this mul o.bar) / (o dot o)

/**
 * The one move that takes [from] onto [to], or null when there is none. Corners are matched in the order given; with [anyOrder] both are taken as outlines, and any
 * corner may land on any other as long as the outline fits (the simplest move wins: slide, spin, flip, glide). [slack] is a share of the figure's size: raise it for figures placed by hand.
 */
fun carry(from: List<P>, to: List<P>, mayFlip: Boolean = true, mayGrow: Boolean = false, anyOrder: Boolean = false, slack: Double = 1e-6): Move? = carries(from, to, mayFlip, mayGrow, anyOrder, slack).firstOrNull()
/** Every different move that does it, simplest first. A square fits on a square in 8 ways. */
fun carries(from: List<P>, to: List<P>, mayFlip: Boolean = true, mayGrow: Boolean = false, anyOrder: Boolean = true, slack: Double = 1e-6): List<Move> {
    val out = ArrayList<Move>()
    for (o in if (anyOrder) orders(to.size) else listOf(to.indices.toList())) for (over in listOf(false, true)) if (from.size == to.size && (mayFlip || !over)) Move.fit(from, o.map { to[it] }, over, mayGrow, slack)?.let { v -> if (out.none { it.same(v, 4 * slack) }) out += v }
    return out.sortedWith(compareBy({ it.way.ordinal }, { Math.round(abs(it.turn) * 1e6) }, { -it.turn.sign })) }
/** Every way to walk round n corners: forwards from each corner, then backwards. */
private fun orders(n: Int) = List(n) { s -> List(n) { (s + it) % n } } + List(n) { s -> List(n) { (s - it).mod(n) } }

/** Which corner of [b] matches each corner of [a], for two polygons of the same shape (any size, turned or flipped); null when they are not the same shape. */
fun lineUp(a: List<P>, b: List<P>, slack: Double = 0.01): List<Int>? { if (a.size != b.size || a.size < 3) return null
    val n = a.size; val k = perimeter(b) / perimeter(a); val p = corners(a); val q = corners(b)
    return orders(n).firstOrNull { o -> a.indices.all { i -> val s = k * (a[i] far a[(i + 1) % n]); val t = b[o[i]] far b[o[(i + 1) % n]]; abs(s - t) <= slack * maxOf(s, t) && abs(p[i] - q[o[i]]) <= 2 * slack * 180 / PI } } }
