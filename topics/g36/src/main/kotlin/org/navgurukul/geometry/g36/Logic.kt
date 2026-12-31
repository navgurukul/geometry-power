package org.navgurukul.geometry.g36

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.area
import org.navgurukul.geometry.core.geo.corners
import org.navgurukul.geometry.core.geo.cut
import org.navgurukul.geometry.core.geo.simple
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// Pure rules: sorts of triangle, claims about them, the sheet that holds every triangle, nights of tales, readings of a word. No Compose.

enum class Sides { DIFF, TWO, THREE }
enum class Widest { SHARP, SQUARE, WIDE }

/** All that our claims can see in a triangle. [lanky]: one side is more than twice another. */
data class Sort(val sides: Sides, val widest: Widest, val lanky: Boolean) {
    val words get() = listOf(when (sides) { Sides.DIFF -> "sides all different"; Sides.TWO -> "two sides the same"; Sides.THREE -> "three sides the same" },
        when (widest) { Widest.SHARP -> "corners all sharp"; Widest.SQUARE -> "one square corner"; Widest.WIDE -> "one wide corner" }).joinToString(", ") + if (lanky) ", lanky" else ""
}

/** The eleven sorts there are. Two equal sides together beat the third, so 'same and lanky' is always all sharp. */
val SORTS: List<Sort> = buildList { for (s in Sides.entries) for (w in Widest.entries) for (l in listOf(false, true)) {
    if (s == Sides.THREE && (w != Widest.SHARP || l)) continue
    if (s == Sides.TWO && l && w != Widest.SHARP) continue
    add(Sort(s, w, l)) } }

/** What sort a triangle is. Works on squares of lengths, so it is exact for corners on a grid. */
fun sortOf(ps: List<P>, eps: Double = 1e-7): Sort {
    val (a, b, c) = List(3) { i -> (ps[(i + 1) % 3] - ps[i]).let { it dot it } }.sorted(); val e = eps * c
    val twins = (if (b - a <= e) 1 else 0) + (if (c - b <= e) 1 else 0); val over = c - a - b
    return Sort(if (twins == 0) Sides.DIFF else if (twins == 1) Sides.TWO else Sides.THREE, if (abs(over) <= e) Widest.SQUARE else if (over > 0) Widest.WIDE else Widest.SHARP, c > 4 * a + e)
}
fun flat(ps: List<P>) = abs((ps[1] - ps[0]) cross (ps[2] - ps[0])) < 1e-9

/** Something a figure has or has not, in the four ways we say it. */
interface Mark { val iff: String; val then: String; val every: String; val plain: String; val name: String; fun on(ps: List<P>): Boolean }

enum class Prop(override val iff: String, override val every: String, override val plain: String, override val then: String = iff, val test: (Sort) -> Boolean) : Mark {
    TWO("two sides are the same", "Every triangle has two sides the same.", "A triangle has two sides the same.", test = { it.sides != Sides.DIFF }),
    THREE("all three sides are the same", "Every triangle has three sides the same.", "A triangle has three sides the same.", test = { it.sides == Sides.THREE }),
    DIFF("all three sides are different", "Every triangle has three different sides.", "A triangle has three different sides.", test = { it.sides == Sides.DIFF }),
    SQUARE("one corner is square", "Every triangle has a square corner.", "A triangle has a square corner.", test = { it.widest == Widest.SQUARE }),
    WIDE("one corner is wide", "Every triangle has a wide corner.", "A triangle has a wide corner.", test = { it.widest == Widest.WIDE }),
    SHARP("all three corners are sharp", "Every triangle has three sharp corners.", "A triangle has three sharp corners.", test = { it.widest == Widest.SHARP }),
    NO_WIDE("no corner is wide", "No triangle has a wide corner.", "A triangle has no wide corner.", test = { it.widest != Widest.WIDE }),
    LANKY("it is lanky", "Every triangle is lanky.", "A triangle is lanky.", test = { it.lanky }),
    NOT_LANKY("it is not lanky", "No triangle is lanky.", "A triangle is not lanky.", test = { !it.lanky }),
    // Used only in tales and in what must be so.
    NO_SQUARE("no corner is square", "No triangle has a square corner.", "A triangle has no square corner.", test = { it.widest != Widest.SQUARE }),
    REST_SHARP("two corners are sharp", "Every triangle has two sharp corners.", "A triangle has two sharp corners.", "the other two are sharp", test = { true }),
    NO_TWO_SQUARE("two corners are not square", "No triangle has two square corners.", "A triangle does not have two square corners.", test = { true }),
    TWO_CORNERS("two corners are the same", "Every triangle has two corners the same.", "A triangle has two corners the same.", test = { it.sides != Sides.DIFF }),
    THREE_CORNERS("all three corners are the same", "Every triangle has three corners the same.", "A triangle has three corners the same.", test = { it.sides == Sides.THREE });
    override fun on(ps: List<P>) = test(sortOf(ps))
    val aboutLanky get() = this == LANKY || this == NOT_LANKY
}
/** The nine that plain claims are made of. */
val NINE = Prop.entries.take(9)

/** "The other two" only makes sense after one corner has been named. */
private fun thenOf(p: Mark?, q: Mark) = if (q == Prop.REST_SHARP && p != Prop.WIDE && p != Prop.SQUARE) q.iff else q.then

enum class Verdict(val say: String) { ALWAYS("always"), SOMETIMES("sometimes"), NEVER("never") }
/** What one figure does to a claim. OUT: it has no 'if', so the claim never spoke about it. */
enum class Case { FITS, BREAKS, OUT }

/** "If [p], then [q]"; with no [p] it speaks about every triangle. */
data class Claim(val p: Prop?, val q: Prop, private val ifWords: String? = null, private val thenWords: String? = null) {
    val iff get() = ifWords ?: p?.iff ?: ""
    val then get() = thenWords ?: thenOf(p, q)
    fun say() = if (p == null) q.every else "If $iff, $then."
    /** As a question for a verdict: "A triangle has a wide corner." */
    fun plain() = if (p == null) q.plain else say()
    fun of(s: Sort) = if (p != null && !p.test(s)) Case.OUT else if (q.test(s)) Case.FITS else Case.BREAKS
    fun of(ps: List<P>) = of(sortOf(ps))
    fun verdict(among: List<Sort> = SORTS): Verdict { val c = among.map(::of); return if (Case.BREAKS !in c) Verdict.ALWAYS else if (Case.FITS !in c) Verdict.NEVER else Verdict.SOMETIMES }
    fun breakers(among: List<Sort> = SORTS) = among.filter { of(it) == Case.BREAKS }
    fun fits(among: List<Sort> = SORTS) = among.filter { of(it) == Case.FITS }
    val reverse get() = if (p == null) this else Claim(q, p, REVERSED[this]?.first, REVERSED[this]?.second)
    val lanky get() = p?.aboutLanky == true || q.aboutLanky
    companion object {
        private val REVERSED = mapOf(Claim(Prop.WIDE, Prop.REST_SHARP) to ("two corners are sharp" to "the third is wide"), Claim(Prop.SQUARE, Prop.REST_SHARP) to ("two corners are sharp" to "the third is square"))
        /** The rule whose breaker most people miss. */
        val K = Claim(Prop.TWO, Prop.NO_WIDE)
        val WIDE_SHARP = Claim(Prop.WIDE, Prop.REST_SHARP)
        /** The 81 plain ones. */
        val PLAIN: List<Claim> = NINE.map { Claim(null, it) } + NINE.flatMap { p -> NINE.filter { it != p }.map { Claim(p, it) } }
    }
}

/** Why an 'always' or a 'never' must be so, in one sentence. Null for a 'sometimes', which needs no reason but two pictures. */
fun why(c: Claim): String? { val p = c.p; val q = c.q; val both = setOf(p, q); return when (c.verdict()) {
    Verdict.SOMETIMES -> null
    Verdict.ALWAYS -> when {
        both == setOf(Prop.TWO, Prop.TWO_CORNERS) -> "Fold it down the middle: the two sides match just when the two corners match."
        both == setOf(Prop.THREE, Prop.THREE_CORNERS) -> "It folds onto itself three ways, so sides and corners all match together."
        q == Prop.NO_TWO_SQUARE -> "Two square corners use up all 180°, and nothing is left for a third."
        p == Prop.THREE && q in listOf(Prop.SHARP, Prop.NO_WIDE, Prop.NO_SQUARE, Prop.REST_SHARP) -> "Three equal sides make three equal corners, 60° each."
        p == Prop.THREE && q == Prop.TWO -> "All three sides are the same, so any two of them are."
        p == Prop.THREE -> "All three sides are the same, so none is longer than another."
        p == Prop.SQUARE -> "A square corner takes 90° of the 180°, and the others share what is left."
        p == Prop.WIDE -> "A wide corner takes over half of the 180°, and the others share what is left."
        p == null || q == Prop.REST_SHARP -> "Two corners of 90° or more would use up all 180°."
        else -> "A sharp corner is less than 90°, so it is not wide and not square." }
    Verdict.NEVER -> when {
        Prop.THREE in both && (Prop.SQUARE in both || Prop.WIDE in both) -> "Three equal sides make three corners of 60°, so none is square or wide."
        Prop.THREE in both && Prop.LANKY in both -> "All three sides are the same, so none is longer than another."
        Prop.SQUARE in both && Prop.WIDE in both -> "A square corner takes 90° of the 180°, and no wide one fits in the rest."
        else -> "One rules out the other, so no triangle has both." } } }

// ---- Wrong rules, worked out by code

/** The five neat triangles everyone draws first: all sides the same; half a square; 70°, 70°, 40°; sides 3, 4, 5; sides 5, 6, 7. */
val NEAT: List<List<P>> = listOf(tri(1.0, 1.0, 1.0), listOf(P.O, P(1, 0), P(0, 1)), tri(2 * sin(20 * PI / 180), 1.0, 1.0), tri(5.0, 4.0, 3.0), tri(7.0, 6.0, 5.0))
/** Corners from three side lengths, the first along the bottom. */
fun tri(a: Double, b: Double, c: Double): List<P> { val x = (a * a + c * c - b * b) / (2 * a); return listOf(P.O, P(a, 0.0), P(x, sqrt(c * c - x * x))) }

object Slip {
    /** A few neat ones settle it: "always" when all that have the 'if' fit, "never" when none does. Null when they say nothing: none has the 'if', or they do not agree. */
    fun fewFit(c: Claim): Verdict? { val k = NEAT.map(c::of).filter { it != Case.OUT }.toSet(); return if (k.size != 1) null else if (Case.FITS in k) Verdict.ALWAYS else Verdict.NEVER }
    fun oneFit(c: Claim): Verdict? = if (c.fits().isNotEmpty()) Verdict.SOMETIMES else null
    fun ifIgnored(c: Claim): Verdict? = if (c.p == null) null else Claim(null, c.q).verdict()
}

// ---- Triangles to look at: nothing in them almost fits

object Pool {
    /** Places of the third corner over a base from (0, 0) to (1, 0), the longest side, by sort. */
    private val tips: Map<Sort, List<P>> by lazy { val m = HashMap<Sort, MutableList<P>>(); fun put(c: P) { m.getOrPut(sortOf(listOf(P.O, P(1, 0), c))) { ArrayList() } += c }
        for (i in 1 until 80) for (j in 4 until 70) { val c = P(i / 80.0, j / 80.0); val s = listOf(1.0, c.len, c far P(1, 0)).sortedDescending(); if (s[0] > 1.0) continue; val w = angle(P.O, c, P(1, 0))
            if (s[0] / s[1] >= 1.15 && s[1] / s[2] >= 1.15 && (w <= 79 || w in 101.0..140.0) && (s[0] / s[2] <= 1.75 || s[0] / s[2] in 2.4..4.2)) put(c) }
        for (t in 72..78) put(P(0.5, 0.5 / kotlin.math.tan(t * PI / 360))); for (t in 102..118) put(P(0.5, 0.5 / kotlin.math.tan(t * PI / 360)))
        for (t in 17..24) put(P.polar(1.0, t.toDouble())); for (t in 36..50) put(P.polar(1.0, t.toDouble()))
        for (t in 28..49) put(P(0.5, 0.0) + P.polar(0.5, t.toDouble())); for (t in 70..82) put(P(0.5, 0.0) + P.polar(0.5, t.toDouble()))
        put(P(0.5, 0.5)); put(P(0.5, sqrt(0.75))); m }
    /** Sorts that can be drawn with nothing left in doubt. 'Different, sharp and lanky' cannot: it is always nearly something else. */
    val clear: List<Sort> by lazy { SORTS.filter { tips[it].orEmpty().isNotEmpty() } }
    fun make(s: Sort, rng: Random): List<P> { val c = tips.getValue(s).random(rng); val t = if (rng.nextBoolean()) c else P(1 - c.x, c.y); val k = rng.nextInt(3); val ps = listOf(P.O, P(10, 0), t * 10.0); return List(3) { ps[(it + k) % 3] } }
}

// ---- The sheet: lay any triangle on its longest side, and its third corner falls inside two crossing arcs

object Lens {
    val A = P(0, 0); val B = P(1, 0); val TOP = P(0.5, sqrt(0.75)); val HALF = P(0.5, 0.5); const val LOW = 0.035
    fun holds(c: P, by: Double = 1e-9) = c.y >= -by && c.len <= 1 + by && (c far B) <= 1 + by
    fun tri(c: P) = listOf(A, B, c)
    /** The nearest place that is a triangle. */
    fun keep(p: P): P { var c = if (p.y < LOW) P(p.x, LOW) else p
        repeat(6) { if (c.len > 1) c = c.unit; if ((c far B) > 1) c = B + (c - B).unit; if (c.y < LOW) c = P(c.x, LOW) }
        if (c.len > 1 + 1e-9 || (c far B) > 1 + 1e-9) c = if (c.y > 0.5) TOP else if (c.x > 0.5) B + P.polar(0.05, 105.0) else P.polar(0.05, 75.0)
        if (c.len < 0.05) c = P.polar(0.05, 60.0); if ((c far B) < 0.05) c = B + P.polar(0.05, 120.0); return c }
    /** Thin lines catch the tip, so that a triangle that is nearly special is truly special. */
    fun snap(c: P, by: Double): P { if (c far TOP <= 1.6 * by) return TOP; if (c far HALF <= 1.6 * by) return HALF
        if (abs(c.x - 0.5) <= by) return P(0.5, minOf(c.y, TOP.y)); if (1 - c.len <= by && c.x >= 0.5) return c.unit; if (1 - (c far B) <= by && c.x <= 0.5) return B + (c - B).unit
        val m = P(0.5, 0.0); if (abs((c far m) - 0.5) <= by) return m + (c - m).unit * 0.5; return c }
    fun sort(c: P) = sortOf(tri(c))
    private fun even(n: Int, f: (Double) -> P) = List(n + 1) { f(it / n.toDouble()) }
    /** The thin lines: the middle, the two arcs (two sides the same) and the half circle (a square corner). */
    val lines: List<List<P>> = listOf(even(166) { P(0.5, LOW + (TOP.y - LOW) * it) }, even(200) { P.polar(1.0, 2.2 + (60 - 2.2) * it) }, even(200) { B + P.polar(1.0, 177.8 - (60 - 2.2) * it) }, even(300) { P(0.5, 0.0) + P.polar(0.5, 5 + 170 * it) })
    class Thread(val a: P, val b: P, val case: Case)
    /** Pieces of thin line whose triangles do something else to the claim than all their neighbours. */
    fun threads(claim: Claim): List<Thread> = lines.flatMapIndexed { k, l -> l.zipWithNext().mapNotNull { (a, b) -> val m = onLine(k, (a + b) / 2.0); val n = (b - a).unit.left * 0.004; val c = claim.of(sort(m)); val near = listOf(a, m, b).flatMap { listOf(it + n, it - n) }.filter { holds(it, 0.0) }.map { claim.of(sort(it)) }; if (near.isNotEmpty() && near.none { it == c } && claim.of(sort(a)) == c) Thread(a, b, c) else null } }
    private fun onLine(k: Int, m: P) = when (k) { 0 -> m; 1 -> m.unit; 2 -> B + (m - B).unit; else -> P(0.5, 0.0) + (m - P(0.5, 0.0)).unit * 0.5 }
    /** The two single spots that may stand alone: all sides the same, and half a square. */
    fun knots(claim: Claim): List<Pair<P, Case>> = listOf(TOP, HALF).mapNotNull { o -> val c = claim.of(sort(o)); val near = (0 until 360 step 5).map { snap(o + P.polar(0.02, it.toDouble()), 0.004) }.filter { holds(it) && it far o > 0.01 }.map { claim.of(sort(it)) }; if (near.none { it == c }) o to c else null }
    /** From [from] along its row, and row by row upwards, to the next place where the claim fares differently. Null when there is none. */
    fun nextEdge(claim: Claim, from: P, by: Double = 0.011): P? { val was = claim.of(sort(snap(from, by))); var y = from.y
        for (row in 0..14) { var x = if (row == 0) from.x + 0.005 else 0.0
            while (x < 1) { val c = P(x, y); if (holds(c)) { val s = snap(c, by); if (claim.of(sort(s)) != was) return s }; x += 0.005 }
            y += 0.0617; if (y > TOP.y) y -= TOP.y - LOW }
        return null }
    /** Where the 'if' holds, for the tape: the hill of wide corners, or the whole sheet. */
    fun hill(p: Prop?): List<P> = if (p == Prop.WIDE) lines[3].let { listOf(P(0.0, LOW / 3)) + it.reversed() + P(1.0, LOW / 3) } else listOf(A) + lines[2] + lines[1].reversed() + B
}

/** Turns, slides and grows any triangle so that its longest side is the base and its third corner is above it. */
fun laid(ps: List<P>): P { val i = (0..2).maxBy { ps[it] far ps[(it + 1) % 3] }; var a = ps[i]; var b = ps[(i + 1) % 3]; val c = ps[(i + 2) % 3]; if (((b - a) cross (c - a)) < 0) { val t = a; a = b; b = t }
    val u = b - a; val l = u.len; val v = c - a; return P((v dot u) / (l * l), (u cross v) / (l * l)) }

/** A finger-drawn triangle made clean: what is nearly equal becomes equal, nearly square becomes square. The place and turn stay. */
fun tidied(ps: List<P>, sides: Double = 0.10, deg: Double = 6.0): List<P> { val i = (0..2).maxBy { ps[it] far ps[(it + 1) % 3] }; val a = ps[i]; val b = ps[(i + 1) % 3]; val c = ps[(i + 2) % 3]
    val up = ((b - a) cross (c - a)) > 0; val base = b - a; val v = c - a; val t = P((v dot base) / (base dot base), abs(base cross v) / (base dot base)); val x = t.len; val y = t far P(1, 0)
    val wide = angle(P.O, t, P(1, 0)); val legs = abs(x - y) <= sides * maxOf(x, y); val one = 1 - x <= sides; val two = 1 - y <= sides
    // A long thin one may be nearly square and nearly 'two the same' at once: its widest corner tells which it is nearer to.
    val even = 90 - minOf(angle(t, P.O, P(1, 0)), angle(P.O, P(1, 0), t)) / 2; val square = abs(wide - 90) < deg && !((one || two) && abs(wide - even) < abs(wide - 90))
    val m = P(0.5, 0.0); val s = when { one && two -> Lens.TOP; square && legs -> Lens.HALF; square -> m + (t - m).unit * 0.5; legs -> P(0.5, t.y); one && x >= y -> t.unit; two -> P(1, 0) + (t - P(1, 0)).unit; else -> t }
    val top = a + base * s.x + (if (up) base.left else -base.left) * s.y; return List(3) { when (it) { i -> a; (i + 1) % 3 -> b; else -> top } } }

// ---- Dots on a cloth, seven across and six up

const val ACROSS = 7; const val UPWARDS = 6
val DOTS: List<P> = (0 until UPWARDS).flatMap { y -> (0 until ACROSS).map { x -> P(x, y) } }
/** One triangle on the dots for each sort that dots can make: not too small, not the first one found. */
val ON_DOTS: Map<Sort, List<List<P>>> by lazy { val m = HashMap<Sort, MutableList<List<P>>>()
    for (i in DOTS.indices) for (j in i + 1 until DOTS.size) for (k in j + 1 until DOTS.size) { val t = listOf(DOTS[i], DOTS[j], DOTS[k]); if (!flat(t)) m.getOrPut(sortOf(t)) { ArrayList() } += t }; m }

// ---- Tale Night

/** Marks a four-sided shape may have. Exact for corners on dots. */
enum class Four(override val iff: String, override val every: String, override val then: String = iff, val test: (List<P>) -> Boolean) : Mark {
    SIDES("all four sides are the same", "Every four-sided shape has four sides the same.", test = { ps -> sq(ps).let { s -> s.all { near(it, s[0]) } } }),
    CORNERS("all four corners are square", "Every four-sided shape has four square corners.", test = { ps -> squares(ps) == 4 }),
    PAIRS("both pairs of sides are parallel", "Every four-sided shape has two pairs of parallel sides.", test = { ps -> side(ps, 0, 2) && side(ps, 1, 3) }),
    PAIR("two sides are parallel", "Every four-sided shape has two parallel sides.", test = { ps -> side(ps, 0, 2) || side(ps, 1, 3) }),
    ACROSS("the two corner-to-corner lines are the same", "Every four-sided shape has two corner-to-corner lines the same.", test = { ps -> near((ps[2] - ps[0]).let { it dot it }, (ps[3] - ps[1]).let { it dot it }) }),
    ONE_SQUARE("one corner is square", "Every four-sided shape has a square corner.", test = { ps -> squares(ps) > 0 });
    override val plain get() = every
    override fun on(ps: List<P>) = test(ps)
}
private fun near(a: Double, b: Double) = abs(a - b) < 1e-7 * maxOf(1.0, a, b)
private fun sq(ps: List<P>) = ps.indices.map { (ps[(it + 1) % ps.size] - ps[it]).let { d -> d dot d } }
/** What is wrong with a drawing whose corners are all there, or null. */
fun amiss(ps: List<P>, n: Int): String? = if (ps.size < n || (if (n == 3) !flat(ps) else sound(ps))) null else if (n == 3) "Three dots in one line make no triangle." else if (!simple(ps)) "Two sides cross or touch: pull a corner away." else "One corner lies flat, so only ${n - 1} sides are left."
/** Really has as many sides as corners: no two sides cross, and no corner lies flat. */
fun sound(ps: List<P>) = ps.toSet().size == ps.size && simple(ps) && corners(ps).none { abs(it - 180) < 1e-6 }
/** Square corners, measured inside the shape: at a dent of 270° the sides also meet squarely, but the corner is not a square one. */
internal fun squares(ps: List<P>) = corners(ps).count { abs(it - 90) < 1e-6 }
private fun side(ps: List<P>, i: Int, j: Int) = abs((ps[(i + 1) % 4] - ps[i]) cross (ps[(j + 1) % 4] - ps[j])) < 1e-7

data class Tale(val p: Mark?, val q: Mark) {
    fun say() = if (p == null) q.every else "If ${p.iff}, ${thenOf(p, q)}."
    fun of(ps: List<P>) = if (p != null && !p.on(ps)) Case.OUT else if (q.on(ps)) Case.FITS else Case.BREAKS
}
/** [draws] drawings can silence every false tale, and one fewer cannot. [honest] is the place of the one no drawing can break. */
class Night(val level: Int, val corners: Int, val tales: List<Tale>, val honest: Int, val draws: Int)

object Nights {
    /** One shape on the dots for each kind that the tales can tell apart. */
    val threes: List<List<P>> by lazy { SORTS.mapNotNull { s -> ON_DOTS[s]?.let { l -> l.sortedBy { t -> abs(area(t) - 7) }.first() } } }
    val fours: List<List<P>> by lazy { val m = LinkedHashMap<List<Boolean>, List<P>>(); val some = listOf(0, 1, 2, 3, 4, 5); val r = Random(36)
        fun put(ps: List<P>) { if (ps.all { it in DOTS } && sound(ps)) m.getOrPut(Four.entries.map { it.on(ps) }) { ps } }
        for (a in 1..4) for (b in 1..4) { put(listOf(P(0, 0), P(a, 0), P(a, b), P(0, b))); for (c in 1..3) { put(listOf(P(0, 0), P(a, 0), P(a + c, b), P(c, b))); put(listOf(P(0, 0), P(a, b), P(a + b, b + a), P(b, a))); put(listOf(P(0, 0), P(a + 2 * c, 0), P(a + c, b), P(c, b))); put(listOf(P(0, 0), P(a + c, 0), P(a, b), P(0, b))); put(listOf(P(1, 0), P(1 + a, b), P(1, b + c), P(0, b))) } }
        repeat(900) { put(List(4) { P(some.random(r), some.random(r)) }) }; m.values.toList() }
    private val falseThrees: List<Tale> by lazy { val ms = NINE - Prop.THREE + Prop.NO_SQUARE; (ms.map { Tale(null, it) } + ms.flatMap { p -> ms.filter { it != p }.map { Tale(p, it) } }).filter { t -> threes.count { t.of(it) == Case.BREAKS } in 1..8 && threes.any { t.of(it) == Case.FITS } } }
    private val trueThrees = listOf(Tale(null, Prop.REST_SHARP), Tale(Prop.WIDE, Prop.REST_SHARP), Tale(Prop.SQUARE, Prop.REST_SHARP), Tale(null, Prop.NO_TWO_SQUARE))
    private val falseFours: List<Tale> by lazy { val ms = Four.entries; (listOf(Tale(null, Four.PAIR), Tale(null, Four.ONE_SQUARE)) + ms.flatMap { p -> ms.filter { it != p }.map { Tale(p, it) } }).filter { t -> fours.any { t.of(it) == Case.BREAKS } && fours.any { t.of(it) == Case.FITS } } }
    private val trueFours = listOf(Tale(Four.SIDES, Four.PAIRS), Tale(Four.CORNERS, Four.PAIRS), Tale(Four.CORNERS, Four.ACROSS))

    /** The fewest shapes that break all of [tales], and in how many ways that few can. */
    fun fewest(tales: List<Tale>, among: List<List<P>>): Pair<Int, Int> { val all = (1 shl tales.size) - 1; val m = among.map { ps -> tales.foldIndexed(0) { i, s, t -> if (t.of(ps) == Case.BREAKS) s or (1 shl i) else s } }
        val one = m.count { it == all }; if (one > 0) return 1 to one
        var two = 0; for (i in m.indices) for (j in i + 1 until m.size) if (m[i] or m[j] == all) two++; if (two > 0) return 2 to two
        var three = 0; for (i in m.indices) for (j in i + 1 until m.size) for (k in j + 1 until m.size) if (m[i] or m[j] or m[k] == all) three++
        return if (three > 0) 3 to three else 4 to 0 }

    fun make(level: Int, rng: Random): Night { val quad = level == 5; val pool = if (quad) falseFours else falseThrees; val among = if (quad) fours else threes; val every = pool.filter { it.p == null }; val iffs = pool.filter { it.p != null }
        repeat(6000) { val tales = when (level) { 1 -> every.shuffled(rng).take(3); 2 -> (every.shuffled(rng).take(1) + iffs.shuffled(rng).take(2)); 5 -> iffs.shuffled(rng).take(3); else -> { val a = iffs.random(rng); val back = Tale(a.q, a.p!!); if (back !in iffs) return@repeat; (listOf(a, back, every.random(rng)) + iffs.shuffled(rng).take(2)).distinct().also { if (it.size < 5) return@repeat } } }
            val (n, ways) = fewest(tales, among); val good = when (level) { 1 -> n == 1 && ways <= 4; 2 -> n == 2 && ways <= 8; 5 -> n == 2 && ways <= among.size * 2; else -> n == 3 && ways <= 2 }
            if (good) return seat(level, tales, (if (quad) trueFours else trueThrees).random(rng), n, rng) }
        return seat(level, CHECKED, Tale(Prop.WIDE, Prop.REST_SHARP), 3, rng) }
    private fun seat(level: Int, bad: List<Tale>, good: Tale, draws: Int, rng: Random): Night { val all = (bad + good).shuffled(rng); return Night(level, if (level == 5) 4 else 3, all, all.indexOf(good), draws) }
    /** The night worked out by hand in the design. */
    val CHECKED = listOf(Tale(Prop.TWO, Prop.NOT_LANKY), Tale(Prop.NOT_LANKY, Prop.TWO), Tale(Prop.WIDE, Prop.TWO), Tale(Prop.TWO, Prop.NO_SQUARE), Tale(null, Prop.TWO))
    fun levelFor(want: Double) = when { want < 0.22 -> 1; want < 0.42 -> 2; want < 0.62 -> 3; want < 0.76 -> 4; want < 0.88 -> 5; else -> 6 }
}
/** Which tales these drawings silence. */
fun Night.fallen(shapes: List<List<P>>) = tales.indices.filter { i -> shapes.any { tales[i].of(it) == Case.BREAKS } }.toSet()

/** Drawings that silence every false tale: for somebody who asks to see it done. */
fun Night.winning(): List<List<P>> { val among = if (corners == 4) Nights.fours else Nights.threes; fun go(k: Int, got: List<List<P>>): List<List<P>>? = if (k == 0) got.takeIf { fallen(it).size == tales.size - 1 } else among.firstNotNullOfOrNull { go(k - 1, got.plusElement(it)) }
    return go(draws, emptyList())!! }
const val FORGOT_IF = "no 'if'"; const val DREW_FITS = "fits"; const val STANDING = "still standing"
/** What a losing set of drawings tells about its maker. A wrong rule is named only when, by that rule alone, every false tale would have been silenced. */
fun Night.reads(shapes: List<List<P>>): String { val bad = tales.filterIndexed { i, _ -> i != honest }; val noIf = bad.all { t -> shapes.any { !t.q.on(it) } }; val fit = bad.all { t -> shapes.any { t.of(it) == Case.FITS } }
    return if (noIf && !fit) FORGOT_IF else if (fit && !noIf) DREW_FITS else STANDING }

// ---- Threads across a round window

object Glass {
    /** The pieces a round window (radius 1) is cut into when every two of the dots at these [angles] are joined. */
    fun pieces(angles: List<Double>): List<List<P>> { val rim = ((0 until 120).map { it * 3.0 } + angles).distinct().sorted().map { P.polar(1.0, it) }; var out = listOf(rim)
        for (i in angles.indices) for (j in i + 1 until angles.size) { val a = P.polar(1.0, angles[i]); val b = P.polar(1.0, angles[j]); out = out.flatMap { ps -> val (l, r) = cut(ps, a, b); listOf(l, r).filter { it.size > 2 && area(it) > 1e-7 } } }
        return out }
    private fun clear(t: Double, others: List<Double>) = others.minOfOrNull { abs(((t - it) + 540).mod(360.0) - 180) } ?: 180.0
    /** The dot goes where the finger put it, moved on a little when it is too near another or when three threads would nearly meet: every piece must be big enough to see. The fourth and fifth keep room for the sixth. */
    fun place(t: Double, others: List<Double>): Double { val need = when (others.size) { 3 -> 0.08; 4 -> 0.035; else -> 0.012 }; var best = t; var most = -1.0
        for (k in 0..120) { val at = (t + (if (k % 2 == 0) 1 else -1) * ((k + 1) / 2) * 3.0).mod(360.0); if (clear(at, others) < 30) continue
            val least = if (others.size < 3) 1.0 else pieces(others + at).minOf(::area); if (least > need) return at; if (least > most) { most = least; best = at } }
        return best }
    /** Threads from the newest dot: one to every older dot. */
    fun threads(n: Int) = n * (n - 1) / 2
}

// ---- Two readings of one word

/** One way to say what a word means, and whether a four-cornered shape passes. */
class Reading(val says: String, val takes: (List<P>) -> Boolean)
class Word(val name: String, val old: Reading, val new: Reading, val same: Boolean, /** Why they say the same, or what the splitting shape looks like. */ val because: String)
object Words {
    private val four = Reading("four square corners") { squares(it) == 4 }
    private val sides = Reading("four sides the same") { Four.SIDES.on(it) }
    private val both = Reading("both pairs of sides parallel") { Four.PAIRS.on(it) }
    val ALL = listOf(
        Word("rectangle", four, Reading("three square corners") { squares(it) >= 3 }, true, "Three square corners use 270° of the 360°, so the last must be 90° too."),
        Word("rectangle", four, Reading("two square corners") { squares(it) >= 2 }, false, "Two square corners can stand on one side, with a slanting top."),
        Word("square", sides, Reading("four sides the same, and one square corner") { Four.SIDES.on(it) && squares(it) >= 1 }, false, "Four equal sides can lean."),
        Word("square", four, Reading("four square corners, and four sides the same") { squares(it) == 4 && Four.SIDES.on(it) }, false, "Four square corners can stand on a long shape."),
        Word("square", Reading("four sides the same, and four square corners") { Four.SIDES.on(it) && squares(it) == 4 }, Reading("four sides the same, and one square corner") { Four.SIDES.on(it) && squares(it) >= 1 }, true, "With four equal sides, one square corner makes all the others square."),
        Word("parallelogram", both, Reading("two sides parallel") { Four.PAIR.on(it) }, false, "The other two sides can lean in."),
        Word("parallelogram", both, Reading("opposite sides as long as each other") { ps -> sq(ps).let { near(it[0], it[2]) && near(it[1], it[3]) } }, true, "Opposite sides that match must run parallel, and parallel pairs must match."),
        Word("rhombus", sides, Reading("two pairs of sides the same") { ps -> sq(ps).let { near(it[0], it[1]) && near(it[2], it[3]) || near(it[1], it[2]) && near(it[3], it[0]) || near(it[0], it[2]) && near(it[1], it[3]) } }, false, "Two long sides and two short ones also make two pairs."),
        Word("rectangle", Reading("both pairs of sides parallel, and one square corner") { Four.PAIRS.on(it) && squares(it) >= 1 }, four, true, "Parallel sides carry the square corner round to all four."))
    fun takes(r: Reading, ps: List<P>) = ps.size == 4 && sound(ps) && r.takes(ps)
    fun splits(w: Word, ps: List<P>) = takes(w.old, ps) != takes(w.new, ps)
}

// ---- One straight cut

/** The pieces when a level knife at height [y] goes through a simple shape. No corner may lie at that height. */
fun sliced(ps: List<P>, y: Double): List<List<P>> { class N(val p: P, var mate: Int = -1)
    val ns = ArrayList<N>(); for (i in ps.indices) { val a = ps[i]; val b = ps[(i + 1) % ps.size]; ns += N(a); if ((a.y - y) * (b.y - y) < 0) ns += N(P(a.x + (b.x - a.x) * (y - a.y) / (b.y - a.y), y), -2) }
    val hits = ns.indices.filter { ns[it].mate == -2 }.sortedBy { ns[it].p.x }; for (k in 0 until hits.size / 2) { ns[hits[2 * k]].mate = hits[2 * k + 1]; ns[hits[2 * k + 1]].mate = hits[2 * k] }
    val gone = BooleanArray(ns.size); val out = ArrayList<List<P>>()
    for (s in ns.indices) { if (gone[s]) continue; val loop = ArrayList<P>(); var i = s; var turns = 0
        do { gone[i] = true; loop += ns[i].p; i = (i + 1) % ns.size; if (ns[i].mate >= 0) { loop += ns[i].p; i = ns[i].mate } } while (i != s && turns++ < 200)
        out += loop }
    return out }
fun dented(ps: List<P>) = simple(ps) && corners(ps).any { it > 180 + 1e-6 }

/** Nice words for a list: "A", "A and C", "A, B and D". */
fun listed(xs: List<String>) = if (xs.size < 2) xs.joinToString() else xs.dropLast(1).joinToString(", ") + " and " + xs.last()
