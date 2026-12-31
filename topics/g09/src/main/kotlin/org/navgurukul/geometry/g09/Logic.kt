package org.navgurukul.geometry.g09

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Problem
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

// Pure rules: when three sticks close, where a two-bar arm can reach, the wrong rules people use, and the problems with what each wrong rule makes of them.
// The goat's yards are in Yard.kt.

internal object Bug {
    const val ANY = "any-three"; const val FLAT = "flat-counts"; const val FIRST = "first-two"; const val MATCH = "must-match"
    const val STEP = "in-step"; const val NEAR = "no-near-end"; const val BETWEEN = "between-only"; const val NEXT = "next-to-it"
    val ALL = listOf(ANY, FLAT, FIRST, MATCH, STEP, NEAR, BETWEEN, NEXT)
}
internal object Fam {
    const val CLOSE = "will-it-close"; const val THIRD = "third-stick"; const val WIDEST = "widest-corner"; const val MEND = "mend-it"
    const val ROD = "one-rod"; const val DOORS = "two-doors"; const val CLAIM = "claim-check"
    val ALL = listOf(CLOSE, THIRD, WIDEST, MEND, ROD, DOORS, CLAIM)
}

// ---------------------------------------------------------------------------------------------------------------- three sticks

/** What the two shorter ones have left over when laid along the longest: above 0 they close, 0 they fall flat, below 0 they leave a gap. */
internal fun spare(p: Int, q: Int, r: Int) = p + q + r - 2 * maxOf(p, q, r)
internal fun spare(p: Double, q: Double, r: Double) = p + q + r - 2 * maxOf(p, q, r)
internal fun closes(p: Int, q: Int, r: Int) = spare(p, q, r) > 0
internal fun flat(p: Int, q: Int, r: Int) = spare(p, q, r) == 0
internal fun closes(t: List<Int>) = closes(t[0], t[1], t[2])

/** What someone with this wrong rule says about three sticks, in the order they are shown. */
internal fun closesBy(bug: String, p: Int, q: Int, r: Int): Boolean { val (s, m, l) = listOf(p, q, r).sorted(); return when (bug) {
    Bug.ANY -> true; Bug.FLAT -> s + m >= l; Bug.FIRST -> p + q > r; Bug.MATCH -> p == q || q == r || p == r; Bug.STEP -> m - s <= 2 && l - m <= 2; else -> closes(p, q, r) } }
/** The same for a third stick [x] beside [a] and [b]. */
internal fun fitsBy(bug: String, a: Int, b: Int, x: Int): Boolean = when (bug) { Bug.NEAR -> x > 0 && x < a + b; Bug.BETWEEN -> x in min(a, b)..max(a, b); Bug.FLAT -> x in abs(a - b)..a + b; Bug.ANY -> x > 0; else -> closes(a, b, x) }

/** The size of the corner that faces side [o], between the other two. */
internal fun facing(o: Double, p: Double, q: Double) = acos(((p * p + q * q - o * o) / (2 * p * q)).coerceIn(-1.0, 1.0)) * 180 / PI
/** Corners A, B, C, anticlockwise, each facing the side of its own length: A faces [a]. The sides must close. */
internal fun triangle(a: Double, b: Double, c: Double): List<P> = listOf(P.O, P(c, 0.0), P.polar(b, facing(a, b, c)))
internal fun triangle(s: List<Int>) = triangle(s[0].toDouble(), s[1].toDouble(), s[2].toDouble())
/** Corners of these sizes (degrees), its longest side [longest]. */
internal fun fromCorners(d: List<Int>, longest: Double = 10.0): List<P> { val s = d.map { kotlin.math.sin(it * PI / 180) }; val k = longest / s.max(); return triangle(s[0] * k, s[1] * k, s[2] * k) }

/** The two others pinned by eyelets to the ends of the longest, one at each end, swinging on their pins. Lifts are in degrees above it. */
internal class Lay(val l: Double, val left: Double, val right: Double) {
    val spare = left + right - l
    val closes = spare > 1e-9
    val flat = abs(spare) <= 1e-9
    /** How far each must be lifted for the tips to meet; 0 when they never do. */
    val upLeft = if (closes) facing(right, left, l) else 0.0
    val upRight = if (closes) facing(left, right, l) else 0.0
    fun tipLeft(lift: Double) = P.polar(left, lift)
    fun tipRight(lift: Double) = P(l, 0.0) + P.polar(right, 180 - lift)
    val top get() = tipLeft(upLeft)
    companion object {
        /** From three lengths as shown: which of them is the longest, which goes left and which right. */
        fun of(t: List<Double>): Pair<Lay, List<Int>> { val i = t.indices.maxBy { t[it] }; val (j, k) = t.indices.filter { it != i }; return Lay(t[i], t[j], t[k]) to listOf(i, j, k) }
        fun ofInts(t: List<Int>) = of(t.map { it.toDouble() })
    }
}

// ---------------------------------------------------------------------------------------------------------------- the arm

/** Where the elbow is when the hand is [r] from the shoulder in direction [th]. [side] 1 or −1 says which way it bends. */
internal fun elbowOf(r: Double, th: Double, a: Double, b: Double, side: Int): P { val x = if (r < 1e-9) 0.0 else (r * r + a * a - b * b) / (2 * r); return P.polar(a, th + side * acos((x / a).coerceIn(-1.0, 1.0)) * 180 / PI) }
/** The turn from one direction to another, the short way. */
internal fun shortWay(from: Double, to: Double): Double { val d = norm(to - from); return if (d > 180) d - 360 else d }

/** Marbles whose distance is within [slack] of an end of the reach: by eye, nobody can be sure of those. */
internal fun unsure(a: Int, b: Int, vs: List<Int>, slack: (Int) -> Double): List<Int> = vs.filter { v -> listOf(abs(a - b), a + b).any { abs(v - it) <= slack(it) } }
/** Whether saying the arm cannot get [cannot] is right wherever an eye can tell. */
internal fun honest(a: Int, b: Int, vs: List<Int>, cannot: Set<Int>, unsure: List<Int>) = vs.all { it in unsure || (it in cannot) != closes(a, b, it) }
/** Marbles for an arm with bars [a] and [b]: how far each lies from the shoulder. One is too near, one too far. */
internal fun marbles(a: Int, b: Int): List<Int> { val lo = abs(a - b); val hi = a + b; return listOf((lo + 1) / 2, lo + 2, (lo + hi) / 2 + 1, hi - 1, hi + 2) }

// ---------------------------------------------------------------------------------------------------------------- a rod bent twice

/** A rod of [l] marked at [p] and [q]: its three pieces, and how far each mark must bend for the ends to come as near as they can. 180 is straight, 0 is folded back. */
internal class Bent(val l: Int, val p: Int, val q: Int) { val t = listOf(p, q - p, l - q); val closes = closes(t); private val s = t.map { it.toDouble() }
    val atP = if (closes) facing(s[2], s[0], s[1]) else if (t[2] >= t[0] + t[1]) 180.0 else 0.0
    val atQ = if (closes) facing(s[0], s[1], s[2]) else if (t[0] >= t[1] + t[2]) 180.0 else 0.0
    /** The four points of the rod, [g] of the way from straight to fully bent. */
    fun at(g: Double): List<P> { val a = P(p.toDouble(), 0.0); val b = P(q.toDouble(), 0.0); val x = 180 - (180 - atP) * g; val y = 180 - (180 - atQ) * g; return listOf(a + P.polar(s[0], x), a, b, b + P.polar(s[2], 180 - y)) }
    /** How far apart the ends stay. */
    val gap get() = if (closes) 0 else -spare(t[0], t[1], t[2]) }
/** What someone might blame when a rod won't close. */
internal enum class Blame(val says: String, val spoils: (List<Int>, Int) -> Boolean) { HALF("A piece of half or more", { t, l -> 2 * t.max() >= l }), SHORT("A very short piece", { t, l -> t.min() * 8 <= l }), ALIKE("No two pieces alike", { t, _ -> t.toSet().size == 3 });
    /** Bends that show this blame is wrong: blamed, yet they close. */
    fun against(l: Int): List<Bent> = bends(l).filter { spoils(it.t, l) && it.closes } }
internal fun bends(l: Int): List<Bent> = (1 until l - 1).flatMap { p -> (p + 1 until l).map { Bent(l, p, it) } }

// ---------------------------------------------------------------------------------------------------------------- sketches that lie

/** Why a sketched triangle cannot exist. */
internal enum class Fault(val says: String) { SHORT("The sides can't reach"), FLAT("It would lie flat"), CROWN("Wide corner, short side") }
/** A sketch with numbers on it, not drawn to size. Side i faces corner i; a base may be written in two pieces, [cut]. */
internal class Sketched(val sides: List<Int>, val corners: List<Int>? = null, val cut: Pair<Int, Int>? = null) {
    val fault: Fault? = when { spare(sides[0], sides[1], sides[2]) < 0 -> Fault.SHORT; flat(sides[0], sides[1], sides[2]) -> Fault.FLAT; corners != null && (0..2).any { i -> (0..2).any { j -> sides[i] > sides[j] && corners[i] <= corners[j] } } -> Fault.CROWN; else -> null } }
/** The corners of a real triangle in whole degrees that add up to 180, each facing its side. */
internal fun wholeCorners(s: List<Int>): List<Int> { val d = s.map { it.toDouble() }; val r = listOf(facing(d[0], d[1], d[2]), facing(d[1], d[0], d[2]), facing(d[2], d[0], d[1])); val n = r.map { Math.round(it).toInt() }.toMutableList(); val i = s.indices.maxBy { s[it] }; n[i] += 180 - n.sum(); return n }
/** Four sketches, just one of them impossible. */
internal class Wall(val cards: List<Sketched>) : Q(Fam.CLOSE, 0.45 + (if (cards.any { it.corners != null }) 0.1 else 0.0) + if (cards.any { it.cut != null }) 0.15 else 0.0, "${cards.indexOfFirst { it.fault != null } + 1}",
    // Someone with a wrong rule about lengths throws out other cards, or none.
    listOf(Bug.MATCH, Bug.STEP, Bug.FLAT, Bug.ANY).associateWith { b -> cards.indices.filter { !closesBy(b, cards[it].sides[0], cards[it].sides[1], cards[it].sides[2]) }.let { if (it.size == 1) "${it[0] + 1}" else if (it.isEmpty()) "none" else "" } }.filterValues { it.isNotEmpty() }, 3) { val odd = cards.indexOfFirst { it.fault != null } }
internal fun wall(rng: Random, fault: Fault, hidden: Boolean): Wall { fun real(): List<Int> { repeat(200) { val v = List(3) { rng.nextInt(3, 13) }; if (spare(v[0], v[1], v[2]) in 1..5 && v.toSet().size == 3) return v }; return listOf(5, 8, 10) }
    fun cut(s: List<Int>): Sketched { val i = s.indices.maxBy { s[it] }; val t = listOf(s[(i + 1) % 3], s[(i + 2) % 3], s[i]); val k = rng.nextInt(2, t[2] - 1); return Sketched(t, null, k to t[2] - k) }
    fun marked(): Sketched { repeat(200) { val s = real(); val c = wholeCorners(s); if (c.sorted().zipWithNext().all { (x, y) -> y - x >= 8 }) return Sketched(s, c) }; return Sketched(listOf(5, 8, 10), wholeCorners(listOf(5, 8, 10))) }
    val bad = when (fault) { Fault.CROWN -> { val m = marked(); val o = m.sides.indices.sortedBy { m.sides[it] }; val c = m.corners!!.toMutableList(); val x = c[o[0]]; c[o[0]] = c[o[2]]; c[o[2]] = x; Sketched(m.sides, c) }; else -> { val s = Make.close(rng, over = if (fault == Fault.FLAT) 0 else -rng.nextInt(1, 3)).t; if (hidden && s.max() >= 4) cut(s) else Sketched(s) } }
    val good = List(3) { i -> if (fault == Fault.CROWN) (if (i < 2) marked() else Sketched(real())) else if (hidden && i < 2) cut(real().let { if (it.max() < 4) listOf(5, 8, 10) else it }) else Sketched(real()) }; return Wall((good + bad).shuffled(rng)) }

/** Side AC laid along the longer side AB by folding: A at the start, B along the line, D where the crease meets BC. C lands on [c2]. */
internal class Folding(val ab: Double, val ac: Double, val wide: Double) { val a = P.O; val b = P(ab, 0.0); val c = P.polar(ac, wide); val c2 = P(ac, 0.0); val d: P = b + (c - b) * (ab / (ab + ac))
    /** C on its way over the crease: 0 not yet, 1 landed. */
    fun on(t: Double): P { val m = (c + c2) / 2.0; return m + (c - m) * kotlin.math.cos(PI * t) } }

// ---------------------------------------------------------------------------------------------------------------- problems

/** A problem of this topic. [stage]: how deep the question goes. */
internal sealed class Q(override val family: String, override val difficulty: Double, override val answer: String, override val bugAnswers: Map<String, String>, val stage: Int) : Problem

/** Will p, q and r, shown in this order, close? */
internal class Close(val t: List<Int>, val life: Life? = null) : Q(Fam.CLOSE, 0.1 + 0.3 / (1 + abs(spare(t[0], t[1], t[2]))) + if (t[2] != t.max()) 0.1 else 0.0, if (closes(t)) "yes" else "no",
    listOf(Bug.ANY, Bug.FLAT, Bug.FIRST, Bug.MATCH, Bug.STEP).associateWith { if (closesBy(it, t[0], t[1], t[2])) "yes" else "no" }, 2) { val over get() = spare(t[0], t[1], t[2]) }

/** Four sets at once: tap those that will close. Answers are their places, 1 to 4. */
internal class Sets(val sets: List<List<Int>>) : Q(Fam.CLOSE, 0.35, picks(sets) { closes(it) }, listOf(Bug.ANY, Bug.FLAT, Bug.FIRST, Bug.MATCH, Bug.STEP).associateWith { b -> picks(sets) { closesBy(b, it[0], it[1], it[2]) } }, 2) {
    companion object { fun picks(sets: List<List<Int>>, on: (List<Int>) -> Boolean) = sets.indices.filter { on(sets[it]) }.joinToString(" ") { "${it + 1}" }.ifEmpty { "none" }
        val FIRST = listOf(listOf(9, 2, 4), listOf(3, 2, 5), listOf(4, 4, 11), listOf(6, 12, 9)) } }

/** Two sticks are known. What can the third be? */
internal class Third(val a: Int, val b: Int, val ask: Ask, val list: List<Int> = emptyList(), val words: Boolean = false, val life: Life? = null) : Q(Fam.THIRD,
    0.25 + (when (ask) { Ask.TAP -> 0.0; Ask.ENDS -> 0.1; Ask.COUNT -> 0.2 }) + (if (max(a, b) > 20) 0.1 else 0.0) + if (words) 0.1 else 0.0, said(a, b, ask, list, null), listOf(Bug.NEAR, Bug.FLAT, Bug.BETWEEN).associateWith { said(a, b, ask, list, it) }, if (ask == Ask.COUNT) 3 else 2) {
    enum class Ask { TAP, ENDS, COUNT }
    /** The third side must stay between these two, never on them. */
    val lo = abs(a - b); val hi = a + b
    companion object {
        /** The answer by the true rule, or by a wrong one. */
        fun said(a: Int, b: Int, ask: Ask, list: List<Int>, bug: String?): String { val fit = { x: Int -> if (bug == null) closes(a, b, x) else fitsBy(bug, a, b, x) }
            return when (ask) { Ask.TAP -> text(list.filter(fit)); Ask.ENDS -> { val all = (1..a + b + 2).filter(fit); "${all.first()} ${all.last()}" }; Ask.COUNT -> "${(1..a + b + 2).count(fit)}" } }
        fun text(xs: Collection<Int>) = xs.sorted().joinToString(" ").ifEmpty { "none" }
    } }

/** The widest corner from the sides, or the longest side from the corners. [n] are the letters of the three points; the side facing n[i] measures v[i], or the corner at n[i] does. */
internal class Widest(val n: String, val v: List<Int>, val fromCorners: Boolean, val order: Boolean, val words: Boolean) : Q(Fam.WIDEST, 0.15 + (if (fromCorners) 0.15 else 0.0) + (if (order) 0.15 else 0.0) + if (words) 0.15 else 0.0,
    ranked(n, v, fromCorners).let { if (order) it.joinToString(" ") else it[0] }, if (order) emptyMap() else mapOf(Bug.NEXT to ranked(n, v, fromCorners)[1]), if (order) 3 else 2) {
    /** What the learner taps for place [i]: a corner, or the side facing it. */
    fun called(i: Int) = if (fromCorners) side(n, i) else "${n[i]}"
    val best get() = v.indices.maxBy { v[it] }
    val ps: List<P> get() = if (fromCorners) fromCorners(v) else triangle(v)
    companion object {
        fun side(n: String, i: Int) = "${n[(i + 1) % 3]}${n[(i + 2) % 3]}"
        /** Biggest first. A corner and the side it faces always hold the same place. Someone who picks 'the one beside it' picks the second. */
        fun ranked(n: String, v: List<Int>, sides: Boolean) = v.indices.sortedByDescending { v[it] }.map { if (sides) side(n, it) else "${n[it]}" }
    } }

/** a, b and c do not close. What is the shortest whole stick to put in the place of [a]? */
internal class Mend(val a: Int, val b: Int, val c: Int, val words: Boolean, val life: Life? = null) : Q(Fam.MEND, 0.45 + (if (c > a + b) 0.1 else 0.0) + if (words) 0.1 else 0.0, "${(1..c + b).first { closes(it, b, c) }}",
    mapOf(Bug.FLAT to "${(1..c + b).first { closesBy(Bug.FLAT, it, b, c) }}", Bug.ANY to "1"), 3)

/** A rod [l] long, bent twice into a triangle. How long can a whole-number piece be at most? */
internal class Rod(val l: Int, val words: Boolean) : Q(Fam.ROD, 0.5 + (if (l % 2 == 1) 0.1 else 0.0) + if (words) 0.1 else 0.0, "${longest(l) { p, q, r -> closes(p, q, r) }}",
    (if (l % 2 == 0) mapOf(Bug.FLAT to "${longest(l) { p, q, r -> closesBy(Bug.FLAT, p, q, r) }}") else emptyMap()) + (Bug.ANY to "${l - 2}"), 3) {
    companion object { fun longest(l: Int, ok: (Int, Int, Int) -> Boolean) = (l - 2 downTo 1).first { p -> (1 until l - p).any { ok(p, it, l - p - it) } } } }

/** x is a side of two triangles: with [a] and [b], and with [c] and [d]. Its shortest and longest whole length. */
internal class Doors(val a: Int, val b: Int, val c: Int, val d: Int, val figure: Boolean) : Q(Fam.DOORS, 0.6 + if (figure) 0.0 else 0.1, ends(a, b, c, d, null), mapOf(Bug.FLAT to ends(a, b, c, d, Bug.FLAT), Bug.NEAR to ends(a, b, c, d, Bug.NEAR)), 3) {
    val lo = max(abs(a - b), abs(c - d)); val hi = min(a + b, c + d)
    companion object { fun ends(a: Int, b: Int, c: Int, d: Int, bug: String?): String { val all = (1..a + b + c + d).filter { x -> if (bug == null) closes(a, b, x) && closes(c, d, x) else fitsBy(bug, a, b, x) && fitsBy(bug, c, d, x) }; return "${all.first()} ${all.last()}" } } }

/** Something said about every three sticks of a kind. Is it always so, sometimes, or never? [show]: a "sometimes" must come with three sticks that break it. */
/** [start]: the three sticks to change when a failure must be shown; they are not a failure yet. */
internal class Claim(val kind: Kind, val show: Boolean) : Q(Fam.CLAIM, 0.6 + if (show) 0.15 else 0.0, kind.truth, (if (kind.truth == "always") emptyMap() else mapOf(Bug.ANY to "always")) + (kind.bug?.let { mapOf(it) } ?: emptyMap()), if (show) 4 else 3) {
    /** [from]: which threes it speaks of. [to]: what is done to them. The claim is that they then close. */
    val start = if (kind == Kind.SQUARED) listOf(5, 6, 7) else listOf(4, 5, 7)
    enum class Kind(val truth: String, val from: (List<Int>) -> Boolean, val to: (List<Int>) -> List<Int>, val bug: Pair<String, String>? = null, /** An example for the picture: one that obeys, and one that breaks it. */ val yes: List<Int>, val no: List<Int>) {
        LONGER("always", ::closes, { t -> t.map { it + 1 } }, null, listOf(2, 3, 4), emptyList()),
        SHORTER("sometimes", { closes(it) && it.min() > 1 }, { t -> t.map { it - 1 } }, null, listOf(4, 5, 6), listOf(3, 4, 6)),
        DOUBLED("always", ::closes, { t -> t.map { it * 2 } }, null, listOf(3, 4, 5), emptyList()),
        SQUARED("sometimes", ::closes, { t -> t.map { it * it } }, null, listOf(4, 5, 6), listOf(3, 4, 5)),
        TWO_EQUAL("sometimes", { it.toSet().size < 3 }, { it }, Bug.MATCH to "always", listOf(4, 4, 6), listOf(3, 3, 8)),
        SUM_IS_LONGEST("never", { flat(it[0], it[1], it[2]) }, { it }, Bug.FLAT to "always", emptyList(), listOf(3, 4, 7)) }
    /** Whether these three are of the kind the claim speaks of, and whether they break it. */
    fun speaksOf(t: List<Int>) = t.all { it > 0 } && kind.from(t)
    fun breaks(t: List<Int>) = speaksOf(t) && !closes(kind.to(t))
}

/** Rani is [r] metres from one friend, who stands [d] metres from the other. How near to the other can she be, and how far? People may stand in line, so here the ends count. */
internal class Lost(val d: Int, val r: Int) : Q(Fam.THIRD, 0.5, "${d - r} ${d + r}", mapOf(Bug.NEAR to "0 ${d + r}", Bug.BETWEEN to "$r $d"), 3)
/** Three sticks and a fourth, longer one close into a four-sided shape. The fourth one's greatest whole length. */
internal class Four(val a: Int, val b: Int, val c: Int) : Q(Fam.THIRD, 0.65, "${a + b + c - 1}", mapOf(Bug.FLAT to "${a + b + c}"), 3) { val most get() = a + b + c - 1
    /** The four-sided shape with a last side of [l], its corners on one circle: the start and end of the last side, and the two joints between. */
    fun shape(l: Double): List<P> { val s = listOf(a, b, c).map { it.toDouble() }; fun f(r: Double) = s.sumOf { kotlin.math.asin((it / 2 / r).coerceAtMost(1.0)) } - kotlin.math.asin((l / 2 / r).coerceAtMost(1.0))
        var lo = l / 2; var hi = l * 4000; repeat(200) { val m = (lo + hi) / 2; if (f(m) < 0) lo = m else hi = m }
        val r = (lo + hi) / 2; var at = P.O; var turn = kotlin.math.asin((l / 2 / r).coerceAtMost(1.0)); val out = arrayListOf(at); for (x in s) { val h = kotlin.math.asin((x / 2 / r).coerceAtMost(1.0)); turn -= h; at += P.polar(x, turn * 180 / PI); turn -= h; out += at }; return out } }

// ---------------------------------------------------------------------------------------------------------------- first tasks for someone who comes back stronger

/** A two-bar arm wiped a ring from [lo] to [hi] steps out, and is gone. Which bars had it? Someone who thinks the third side lies between the other two takes the two ends for the bars. */
internal class Bars(val lo: Int, val hi: Int) : Q(Fam.THIRD, 0.55, both((hi + lo) / 2, (hi - lo) / 2), mapOf(Bug.BETWEEN to both(lo, hi)), 3) { val a = (hi + lo) / 2; val b = (hi - lo) / 2
    companion object { /** Two bars, the longer first: which was named first does not matter. */ fun both(x: Int, y: Int) = "${max(x, y)} ${min(x, y)}" } }
/** Two triangles that share a side x, which has no number: one with sides [a] and [b], one with [c] and [d]. */
internal class Kite(val a: Int, val b: Int, val c: Int, val d: Int) { val one = abs(a - b) to a + b; val two = abs(c - d) to c + d; /** x must stay between these. If they have crossed or met, no x will do. */ val lo = max(one.first, two.first); val hi = min(one.second, two.second); val real = lo < hi }
/** Sketches with a side that has no number. For just one of them no length will do. */
internal class Kites(val cards: List<Kite>) : Q(Fam.DOORS, 0.65, "${cards.indexOfFirst { !it.real } + 1}", emptyMap(), 3)
/** [a] and [b] cannot meet over a stick of [from]. It is cut as little as can be: how long is it then? */
internal class Cut(val a: Int, val b: Int, val from: Int) : Q(Fam.MEND, 0.5, "${(1..from).last { closes(a, b, it) }}", mapOf(Bug.FLAT to "${(1..from).last { closesBy(Bug.FLAT, a, b, it) }}"), 3) { val best = answer.toInt() }
/** A rod of [l] with one bend stuck at [p]: the last place for the other bend, going right ([far]) or left, where it still closes. */
internal class Edge(val l: Int, val p: Int, val far: Boolean) : Q(Fam.ROD, 0.55, "${edge(l, p, far, null)}", mapOf(Bug.FLAT to "${edge(l, p, far, Bug.FLAT)}", Bug.ANY to "${edge(l, p, far, Bug.ANY)}"), 3) { val at = answer.toInt()
    companion object { fun edge(l: Int, p: Int, far: Boolean, bug: String?): Int { val ok = (p + 1 until l).filter { q -> if (bug == null) closes(p, q - p, l - q) else closesBy(bug, p, q - p, l - q) }; return if (far) ok.last() else ok.first() } } }
/** Side CB of a triangle swung round C until it runs straight on from AC, to D. Then AD is AC and CB in one line, and it faces a wider corner than AB does. */
internal class Unrolled(val ab: Double, val ac: Double, val at: Double) { val a = P.O; val b = P(ab, 0.0); val c = P.polar(ac, at); val cb = c far b; val d = P.polar(ac + cb, at); private val from = Math.toDegrees(kotlin.math.atan2(b.y - c.y, b.x - c.x)); private val turn = shortWay(norm(from), at)
    /** The free end of the swinging side: 0 still at B, 1 at D. */
    fun on(t: Double) = c + P.polar(cb, from + turn * t)
    /** How far round someone has swung who holds it at [p]. */
    fun back(p: P): Double { val w = p - c; return shortWay(norm(from), norm(Math.toDegrees(kotlin.math.atan2(w.y, w.x)))) / turn } }

/** Works problems out. Every loop has an end: after enough tries a checked example is used. */
internal object Make {
    private val STORIES = listOf(Life.BUILD, Life.FARM, Life.SCIENCE, Life.TRAVEL, Life.MUSIC)
    /** A problem near the difficulty asked for. */
    fun near(rng: Random, want: Double, world: World): Q { var best = of(Fam.ALL.random(rng), rng, world); var low = 9.0
        repeat(36) { val q = of(Fam.ALL.random(rng), rng, world); val off = abs(q.difficulty - want) + rng.nextDouble() * 0.08; if (off < low) { low = off; best = q } }; return best }
    fun of(family: String, rng: Random, world: World = World()): Q = when (family) { Fam.CLOSE -> close(rng, world); Fam.THIRD -> third(rng, world = world); Fam.WIDEST -> widest(rng); Fam.MEND -> mend(rng, world); Fam.ROD -> rod(rng); Fam.DOORS -> doors(rng); else -> claim(rng) }

    fun close(rng: Random, world: World = World(), over: Int? = null): Close { repeat(200) { val k = over ?: rng.nextInt(4).let { if (it < 2) 1 + rng.nextInt(4) else if (it == 2) 0 else -1 - rng.nextInt(4) }; val a = rng.nextInt(2, 13); val b = rng.nextInt(2, 13); val c = a + b - k
        if (c < max(a, b) || c > 20) return@repeat; val t = listOf(a, b, c).shuffled(rng); return Close(t, if (rng.nextInt(3) == 0) world.pick(rng, listOf(Life.BUILD, Life.FARM, Life.SCIENCE)) else null) }
        return Close(listOf(9, 2, 4)) }

    fun third(rng: Random, ask: Third.Ask = Third.Ask.entries.random(rng), words: Boolean = ask != Third.Ask.TAP && rng.nextInt(3) == 0, world: World = World()): Third { repeat(200) { val top = if (ask == Third.Ask.TAP) 13 else if (rng.nextInt(3) == 0) 41 else 16; val a = rng.nextInt(3, top); val b = rng.nextInt(3, top); if (abs(a - b) < 2 || a + b > 60 || max(a, b) > 4 * min(a, b)) return@repeat
        val q = Third(a, b, ask, if (ask == Third.Ask.TAP) tray(a, b, rng) else emptyList(), words, if (words) world.pick(rng, STORIES - Life.MUSIC) else null); if (q.bugAnswers.values.none { it == q.answer }) return q }
        return Third(9, 6, ask, if (ask == Third.Ask.TAP) tray(9, 6, rng) else emptyList(), words) }
    /** Seven lengths that tell the rules apart: on and inside both ends, past them, and either side of the two given. */
    fun tray(a: Int, b: Int, rng: Random): List<Int> { val lo = abs(a - b); val hi = a + b; val s = min(a, b); val l = max(a, b); val must = listOfNotNull(lo, hi, (lo + 1..hi - 1).filter { it < s }.randomOrNull(rng), (s + 1 until l).filter { it in lo + 1 until hi }.randomOrNull(rng), (l + 1 until hi).randomOrNull(rng), if (lo > 1) rng.nextInt(1, lo) else null, hi + rng.nextInt(1, 4)).toMutableSet()
        val rest = (1..hi + 3).filter { it !in must }.shuffled(rng); for (x in rest) { if (must.size >= 7) break; must += x }; return must.sorted() }

    fun widest(rng: Random, fromCorners: Boolean = rng.nextBoolean(), order: Boolean = rng.nextInt(3) == 0, words: Boolean = rng.nextInt(3) == 0): Widest { val n = listOf("ABC", "PQR", "KLM", "XYZ", "DEF").random(rng); repeat(400) {
        if (fromCorners) { val a = rng.nextInt(25, 116); val b = rng.nextInt(25, 116); val v = listOf(a, b, 180 - a - b); if (v[2] >= 22 && apart(v) { x, y -> y - x >= 11 }) return Widest(n, v, true, order, words) }
        else { val v = List(3) { rng.nextInt(4, 16) }; if (closes(v) && spare(v[0], v[1], v[2]) >= 2 && apart(v) { x, y -> y >= 1.15 * x }) return Widest(n, v, false, order, words) } }
        return Widest(n, if (fromCorners) listOf(40, 65, 75) else listOf(5, 8, 10), fromCorners, order, words) }
    private fun apart(v: List<Int>, ok: (Int, Int) -> Boolean) = v.sorted().zipWithNext().all { (x, y) -> ok(x, y) }

    fun mend(rng: Random, world: World = World()): Mend { repeat(100) { val a = rng.nextInt(2, 10); val b = rng.nextInt(a, 15); val c = a + b + if (rng.nextBoolean()) 0 else rng.nextInt(1, 7); if (c <= 30) { val w = rng.nextInt(3) == 0; return Mend(a, b, c, w, if (w) world.pick(rng, listOf(Life.BUILD, Life.FARM, Life.SCIENCE)) else null) } }; return Mend(5, 6, 12, false) }
    /** Three sketches of two triangles sharing a side: for one of them no length of that side will do. */
    fun kites(rng: Random): Kites { fun any() = List(4) { rng.nextInt(2, 13) }.let { (a, b, c, d) -> Kite(a, b, c, d) }
        fun neat(k: Kite) = k.a != k.b && k.c != k.d && k.one != k.two
        fun find(ok: (Kite) -> Boolean, spare: Kite): Kite { repeat(400) { val k = any(); if (neat(k) && ok(k)) return k }; return spare }
        val bad = find({ it.hi - it.lo in -3..0 }, Kite(3, 4, 11, 3)); return Kites((listOf(bad) + List(2) { find({ it.hi - it.lo >= 3 }, Kite(6, 9, 5, 10)) }).shuffled(rng)) }
    /** Two sticks, and a third far too long for them. */
    fun cut(rng: Random): Cut { val a = rng.nextInt(4, 10); val b = (4..9).filter { it != a }.random(rng); return Cut(a, b, a + b + rng.nextInt(3, 6)) }
    fun rod(rng: Random) = Rod(rng.nextInt(9, 41), rng.nextInt(3) == 0)
    fun doors(rng: Random): Doors { repeat(400) { val (a, b, c, d) = List(4) { rng.nextInt(3, 13) }; if (a == b || c == d || a + b == c + d || abs(a - b) == abs(c - d) || (abs(a - b) < abs(c - d)) != (a + b < c + d) || min(a + b, c + d) - max(abs(a - b), abs(c - d)) < 3) return@repeat; return Doors(a, b, c, d, rng.nextInt(3) > 0) }; return Doors(9, 6, 7, 3, true) }
    fun claim(rng: Random): Claim { val k = Claim.Kind.entries.random(rng); return Claim(k, k.truth == "sometimes" && rng.nextBoolean()) }

    /** A problem that shows up this wrong rule: there it gives another answer than the truth. */
    fun against(bug: String, rng: Random): Q { repeat(500) { val q = when (bug) { Bug.NEAR, Bug.BETWEEN -> third(rng, Third.Ask.TAP, false); Bug.NEXT -> widest(rng, false, false, false); Bug.FLAT -> close(rng, over = 0); Bug.ANY -> close(rng, over = -rng.nextInt(1, 4)); Bug.MATCH, Bug.STEP -> close(rng, over = rng.nextInt(1, 4)); else -> close(rng, over = -rng.nextInt(0, 4)) }; if (q.bugAnswers[bug] != null && q.bugAnswers[bug] != q.answer) return q }
        return when (bug) { Bug.NEAR, Bug.BETWEEN -> Third(9, 6, Third.Ask.TAP, listOf(2, 3, 5, 7, 12, 15, 17)); Bug.NEXT -> Widest("PQR", listOf(5, 8, 10), false, false, false); Bug.FLAT -> Close(listOf(3, 2, 5)); Bug.ANY -> Close(listOf(4, 4, 11)); Bug.MATCH, Bug.STEP -> Close(listOf(6, 12, 9)); else -> Close(listOf(9, 2, 4)) } }
    fun lost(rng: Random): Lost { val d = rng.nextInt(8, 13) * 50; return Lost(d, (d * (0.28 + 0.16 * rng.nextDouble()) / 10).toInt() * 10) }
    fun four(rng: Random): Four { val s = listOf(listOf(3, 4, 5), listOf(2, 5, 6), listOf(4, 5, 6), listOf(3, 5, 7), listOf(4, 4, 7)).random(rng).shuffled(rng); return Four(s[0], s[1], s[2]) }

    /** Little helps, never the answer: one short sentence each, about the thing that was asked, and for three sticks in the words of this depth. */
    fun hints(q: Q, depth: Int): List<String> = when (q) {
        is Widest -> if (q.fromCorners) listOf("Which corner is open the 'widest'?", "From that corner, which side can you not 'touch'?") else listOf("Which side is the 'longest'?", "Which corner does not 'touch' that side?")
        is Claim -> when (q.kind) { Claim.Kind.TWO_EQUAL -> listOf("Try 4, 4 and a 'short' one.", "Now make that third one very 'long'."); Claim.Kind.SUM_IS_LONGEST -> listOf("Take 3, 4 and 7, and lay the 3 and the 4 along the 7.", "Is anything left over to 'lift'?"); else -> listOf("Try three small sticks, such as 2, 3 and 4.", "Now try three that only 'just' close.", "Could any three break it?") }
        is Third -> if (depth <= 2) listOf("Fold the two 'shut': how far apart are their tips?", "Pull them 'straight': how far apart now?", "At those two lengths, is there an 'inside'?") else listOf("The longest could be one of these two, or the 'third'.", "So what does each of those 'two' checks say?", "Do the two ends themselves 'count'?")
        is Mend -> listOf("Which stick must the other two 'beat'?", "How much of the ${q.c} does the ${q.b} leave 'open'?", "If that gap is filled exactly, is there an 'inside'?")
        is Rod -> listOf("The other two pieces together must 'beat' the longest.", "If the longest took 'half' the rod, what would the other two get?", "Then must the longest be over half, or 'under'?")
        is Doors -> listOf("What can x be in just 'one' of the triangles?", "And what can it be in the 'other' one?", "x must fit 'both' at once.")
        else -> when (depth) { 1 -> listOf("Which stick is 'longest'?", "Lay the other two along it.", "Is anything left over to lift?"); 2 -> listOf("Which side has the 'hardest' job?", "Lay the other two along it, end to end.", "At that exact length, is there an 'inside'?")
            else -> listOf("Which 'one' check covers the other two?", "What must the two shorter ones 'beat' together?", "And if they are exactly 'equal' to it?") } }
}
