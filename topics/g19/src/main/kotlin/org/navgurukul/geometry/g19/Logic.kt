package org.navgurukul.geometry.g19

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.core.math.Rat
import org.navgurukul.geometry.core.math.r
import org.navgurukul.geometry.kit.Problem
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// Numbers, the web, triangles and the six families of questions. No screen in here.

internal object Bug {
    const val ADD = "add-same"; const val GAP = "gap-for-whole"; const val PAGE = "page-pairs"; const val ONE = "one-corner"
    const val BIG = "bigger-corners"; const val FACE = "must-face-same"; const val LINE = "line-is-enough"
    val ALL = listOf(ADD, GAP, PAGE, ONE, BIG, FACE, LINE)
}

// ------------------------------------------------------------------------------------------------ numbers

internal fun rat(n: Int, d: Int) = Rat.of(n, d)
private val PARTS = mapOf(rat(1, 2) to "½", rat(1, 3) to "⅓", rat(2, 3) to "⅔", rat(1, 4) to "¼", rat(3, 4) to "¾")
/** 21, 9⅓, 7.2, 4 5/7. One text for one number, and Exact.parse reads all of them. */
internal fun num(v: Rat): String { if (v.sign < 0) return "−" + num(-v)
    if (v.isInt) return "${v.n}"; val whole = v.n / v.d; val rest = v - Rat.of(whole)
    PARTS[rest]?.let { return (if (whole == 0L) "" else "$whole") + it }
    if (1000 % v.d == 0L) return "${Math.round(v.toDouble() * 1000) / 1000.0}"
    return (if (whole == 0L) "" else "$whole ") + "${rest.n}/${rest.d}" }
/** At most one decimal, for lengths read off a drawing. */
internal fun one(v: Double): String { val t = Math.round(v * 10); return (if (t < 0) "−" else "") + if (t % 10 == 0L) "${abs(t / 10)}" else "${abs(t) / 10}.${abs(t) % 10}" }
internal fun times(k: Rat) = "× ${num(k)}"
internal fun Rat.nice() = d in 1..5 || d == 10L || d == 8L

/** How many times as big. */
internal val HARD = listOf(rat(5, 4), rat(4, 3), rat(3, 2), rat(5, 3), rat(5, 2))
internal val EASY = listOf(2.r, 3.r)
internal val LESS = listOf(rat(2, 3), rat(3, 4))
private fun someK(rng: Random, less: Boolean = true): Rat = when (rng.nextInt(if (less) 10 else 8)) { in 0..2 -> EASY.random(rng); in 3..7 -> HARD.random(rng); else -> LESS.random(rng) }

// ------------------------------------------------------------------------------------------------ the web

/** Five spokes from a hub. The first ring is tied at [inner]; a spinner who keeps every thread facing the same way ties the next at [k] times as far out. */
internal class Web(val dirs: List<Double>, val inner: List<Int>, val k: Rat) {
    val n get() = dirs.size
    fun at(i: Int, r: Double): P = P.polar(r, dirs[i.mod(n)])
    fun inner(i: Int) = inner[i.mod(n)]
    fun outer(i: Int) = (inner(i).r * k)
    fun out(i: Int) = outer(i).toDouble()
    /** Where someone who adds the same everywhere would tie, going on from the true knot before. */
    fun adder(i: Int) = inner(i).r + outer(i - 1) - inner(i - 1).r
    /** How far a thread from [a] on spoke [i] to [b] on the next one turns away from the inner thread there, in degrees; above 0 when its far end is too far out. */
    fun turned(i: Int, a: Double, b: Double): Double { val u = at(i + 1, inner(i + 1).toDouble()) - at(i, inner(i).toDouble()); val v = at(i + 1, b) - at(i, a)
        val d = Math.toDegrees(kotlin.math.atan2(u cross v, u dot v)); return if (b >= a * inner(i + 1) / inner(i)) abs(d) else -abs(d) }
    /** Near enough to settle: within one step, and leaning less than half as far as the adder's thread would. */
    fun fits(i: Int, b: Double): Boolean { val off = abs(b - out(i + 1)); val bad = abs(turned(i, out(i), adder(i + 1).toDouble())); return off < 0.01 || off <= 1.01 && abs(turned(i, out(i), b)) < bad / 2 }
    val widest get() = (0 until n).maxOf { max(out(it), inner(it).toDouble()) }
    fun ring(rs: (Int) -> Double) = List(n) { at(it, rs(it)) }
    fun turnedBy(deg: Double, flip: Boolean = false) = Web(dirs.map { (if (flip) -it else it) + deg }, inner, k)

    companion object {
        private val GAPS = listOf(60.0, 75.0, 70.0, 85.0, 70.0)
        private fun dirs(gaps: List<Double> = GAPS) = gaps.dropLast(1).runningFold(0.0) { a, g -> a + g }
        /** The web of the first visit. */
        val FIRST = Web(dirs(), listOf(10, 16, 12, 8, 14), rat(3, 2))
        /** How much longer the longest spoke is than the shortest after [rings] rings of adding [by]. */
        fun lopsided(rs: List<Int>, by: Int, rings: Int) = (rs.max() + by * rings).toDouble() / (rs.min() + by * rings)

        fun make(rng: Random): Web { repeat(600) { val k = listOf(rat(5, 4), rat(4, 3), rat(3, 2), rat(7, 4), 2.r).random(rng); val pool = (8..16).filter { (it.r * k).isInt }; val rs = List(5) { pool.random(rng) }
            val w = Web(dirs(GAPS.shuffled(rng)), rs, k); if (w.good()) return w }
            return FIRST }
        /** Lopsided enough to see, and the adder's first thread leans by 5° or more. */
        internal fun Web.good() = inner.max() - inner.min() >= 5 && abs(inner[0] - inner[1]) >= 4 && (0 until n).all { inner(it) != inner(it + 1) && abs(turned(it, out(it), adder(it + 1).toDouble())) >= 2.0 } && abs(turned(0, out(0), adder(1).toDouble())) >= 5
    }
}

// ------------------------------------------------------------------------------------------------ triangles

/** A triangle with a corner of [a] degrees on the left and [b] on the right, [base] long at the bottom. */
internal fun triangle(a: Double, b: Double, base: Double = 10.0): List<P> { val q = P(base, 0.0); return listOf(P.O, q, meet(P.O, P.polar(1.0, a), q, q + P.polar(1.0, 180 - b))!!) }
/** A triangle whose sides facing corners 0, 1 and 2 are [a], [b] and [c]. */
internal fun sided(a: Double, b: Double, c: Double): List<P> { val x = (b * b + c * c - a * a) / (2 * c); return listOf(P.O, P(c, 0.0), P(x, sqrt(max(0.0, b * b - x * x)))) }
internal fun corners3(ps: List<P>) = List(3) { angle(ps[(it + 1) % 3], ps[it], ps[(it + 2) % 3]) }
/** The side facing corner [i], as its two ends. */
internal fun facing(ps: List<P>, i: Int) = ps[(i + 1) % 3] to ps[(i + 2) % 3]
/** The sides of a triangle by their place on the page, lowest first, each named by the corner it faces. */
internal fun byPage(ps: List<P>) = (0..2).sortedBy { i -> facing(ps, i).let { (a, b) -> (a.y + b.y) / 2 } }
/** Two triangles have the same shape when two corners match, in any order: then the third does too. */
internal fun sameShape(a: Pair<Int, Int>, b: Pair<Int, Int>) = three(a) == three(b)
internal fun three(a: Pair<Int, Int>) = listOf(a.first, a.second, 180 - a.first - a.second).sorted()

/** Triangles that all have one corner of 50°. Their second corner [b] settles the shape; so does 130 − b, which is that same shape flipped, and not a new one. */
internal object Free50 { const val FROM = 60.0; const val LEAST = 25.0; const val MOST = 94.0
    fun far(b: Double, base: Double = 10.0): P { val q = P(base, 0.0); return meet(P.O, P.polar(1.0, 50.0), q, q + P.polar(1.0, 180 - b))!! }
    private fun shape(b: Double) = min(b, 130 - b)
    /** Far enough from every one made before to be seen as another shape. */
    fun isNew(b: Double, seen: List<Double>) = seen.none { abs(shape(it) - shape(b)) < 7 }
    /** One made before, lying on its other side. */
    fun isOldFlipped(b: Double, seen: List<Double>) = seen.any { abs(130 - it - b) < 2.6 && abs(it - b) > 5 } }
/** Two triangles of one shape whose lowest sides, 8 and 9, are not twins. [tilt] leans the page a little; the 8 and the 9 stay lowest. */
internal object Twins { const val LEAN = 14.0; val SMALL = listOf(4, 6, 8); val BIG = listOf(6, 9, 12)
    private fun spun(ps: List<P>, deg: Double) = ps.map { P.polar(it.len, it.dir + deg) }
    fun small(tilt: Double) = spun(sided(4.0, 6.0, 8.0), tilt)
    fun big(tilt: Double) = sided(6.0, 9.0, 12.0).let { x -> spun(x, 180 - (x[2] - x[0]).dir + tilt) } }

// ------------------------------------------------------------------------------------------------ questions

internal const val CANT = "can't tell"
internal const val YES = "yes"
internal const val NO = "no"

/** One question. [stage] says how deep it goes, [lean] how much its figure should be turned, 0 to 1. */
internal sealed class Quest(final override val family: String) : Problem {
    abstract val stage: Int; abstract val hints: List<String>; open val lean: Double get() = 0.0
    abstract val rules: Map<String, String>
    /** What each wrong rule says, where that is not the truth. */
    override val bugAnswers: Map<String, String> get() = rules.filterValues { it != answer }
}
private fun on(b: Boolean) = if (b) 1.0 else 0.0

/** Two spokes, two rings: the next knot. */
internal class TieNext(val p: Int, val q: Int, val k: Rat, val seen: Boolean, override val lean: Double, val gap: Double = 65.0) : Quest("tie-next") {
    val p2 = p.r * k; val truth = q.r * k; val add = q.r + p2 - p.r
    override val answer = num(truth); override val stage = 2; override val difficulty = 0.10 + 0.20 * on(!k.isInt) + 0.15 * on(k < 1.r) + 0.15 * on(!seen) + 0.15 * lean
    override val rules = if (add.sign > 0) mapOf(Bug.ADD to num(add)) else emptyMap()
    override val hints = listOf("Does your thread lean more than the first one?", "How many times as far out is ${num(p2)} as $p?")
}
/** A thread across two spokes, and one further out. [told]: whether the two are said to face the same way. */
internal class LongThread(val a: Int, val b: Int, val t: Rat, val told: Boolean, val inward: Boolean, override val lean: Double) : Quest("long-thread") {
    val k = (a + b).r / a.r; val far = t * k; val truth = if (inward) t else far
    override val answer = if (told) num(truth) else CANT; override val stage = 3
    override val difficulty = 0.25 + 0.20 * on(!k.isInt) + 0.15 * on(inward) + 0.15 * on(!told) + 0.10 * lean
    override val rules = if (!told) mapOf(Bug.LINE to num(truth)) else if (!inward) mapOf(Bug.GAP to num(t * b.r / a.r), Bug.ADD to num(t + b.r)) else listOfNotNull(Bug.GAP to num(far * a.r / b.r), (Bug.ADD to num(far - b.r)).takeIf { (far - b.r).sign > 0 }).toMap()
    override val hints = if (told) listOf("Which corner is the same in both triangles?", "Measure from the shared corner, not from the first knot.") else listOf("What are you told about the two threads?", "Could the outer end slide without changing the numbers?")
    /** Hub, the two inner knots, the two outer ones. When nobody said that the threads face the same way, they do not quite. */
    val figure: List<P> by lazy { val td = t.toDouble(); val open = min(Math.toDegrees(kotlin.math.asin(min(1.0, td / a * 0.93))), 62.0); val c = a * cos(open * PI / 180) + sqrt(max(0.0, td * td - (a * sin(open * PI / 180)).let { it * it })); val kd = k.toDouble()
        listOf(P.O, P(a.toDouble(), 0.0), P.polar(c, open), P(a * kd, 0.0), P.polar(c * kd * if (told) 1.0 else 1.09, open)) }
}
/** Two corners of each of two triangles: the same shape? */
internal class SameShape(val a: Pair<Int, Int>, val b: Pair<Int, Int>, val flip: Boolean, override val lean: Double) : Quest("same-shape") {
    val same = sameShape(a, b); private val left = listOf(a.first, a.second); private val right = listOf(b.first, b.second)
    /** Is one seen corner not matched by a seen one, so that a third must be worked out? */
    val third = left.sorted() != right.sorted(); val near = !same && three(a).zip(three(b)).all { (x, y) -> abs(x - y) <= 14 }
    override val answer = if (same) YES else NO; override val stage = 2; override val difficulty = 0.20 + 0.25 * on(third) + 0.15 * on(flip) + 0.15 * on(near) + 0.10 * lean
    override val rules = buildMap { if (left.any { it in right }) put(Bug.ONE, YES); if (flip || lean > 0.3) put(Bug.FACE, NO) }
    override val hints = listOf("Three corners make 180°. What is the third one here?", "Do two corners of one match two of the other?")
}
/** A corner of a triangle that grows. */
internal class GrownCorner(val a: Int, val b: Int, val k: Rat, override val lean: Double) : Quest("same-shape") {
    override val answer = "$a°"; override val stage = 2; override val difficulty = 0.20 + 0.10 * on(!k.isInt) + 0.10 * lean
    override val rules = if ((a.r * k) < 180.r) mapOf(Bug.BIG to num(a.r * k) + "°") else emptyMap()
    override val hints = listOf("Which grow: the sides, the corners, or both?", "Would the small corner still fit inside the big one?")
}
/** Two triangles of one shape. The sides facing corners 0, 1, 2 are [s]; in the big one side [given] is known and side [asked] wanted. [page] is what someone pairing sides by their place on the page says. */
internal class WhichSide(val s: List<Int>, val k: Rat, val given: Int, val asked: Int, val flip: Boolean, val marked: Boolean, override val lean: Double, val page: Rat? = null) : Quest("which-side") {
    val truth = s[asked].r * k; val know = s[given].r * k; val add = s[asked].r + know - s[given].r
    override val answer = num(truth); override val stage = 2; override val difficulty = 0.30 + 0.15 * on(!k.isInt) + 0.15 * on(flip) + 0.15 * on(!marked) + 0.15 * lean
    override val rules = buildMap { if (add.sign > 0) put(Bug.ADD, num(add)); page?.let { put(Bug.PAGE, num(it)) } }
    override val hints = listOf("What does this side face? Find its twin.", "The twin of ${num(know)} is ${s[given]}. How many times as long?")
    /** The same question, knowing how both triangles really lie. */
    fun posed(small: List<P>, big: List<P>): WhichSide { val low = byPage(small); val b = byPage(big); val g = s[low[b.indexOf(given)]]; val q = s[low[b.indexOf(asked)]]; return WhichSide(s, k, given, asked, flip, marked, lean, q.r * know / g.r) }
}
/** Heights that cannot be reached, from shadows. Lengths in centimetres. [mixed]: metres and centimetres together. */
internal class Shadow(val stick: Int, val shade: Int, val far: Int, val thing: String, val seen: Boolean, val backwards: Boolean, val mixed: Boolean) : Quest("far-thing") {
    val high = stick.r * far.r / shade.r; private val m = 100.r
    override val answer = num((if (backwards) far.r else high) / m); override val stage = 2
    override val difficulty = 0.20 + 0.15 * on(!(far.r / shade.r).isInt) + 0.20 * on(!seen) + 0.15 * on(backwards) + 0.10 * on(mixed)
    override val rules = if (backwards) mapOf(Bug.ADD to num((shade.r + high - stick.r) / m)) else mapOf(Bug.ADD to num((stick.r + far.r - shade.r) / m))
    override val hints = listOf("One sun, so both sunbeams come down the same way.", "How many times as ${if (backwards) "tall is the $thing as the stick" else "long is the big shadow as the small one"}?")
    fun said(cm: Rat, small: Boolean) = if (mixed && small) num(cm) + " cm" else num(cm / m) + " m"
}
/** One phone, held [arm] phones away, just hides something [steps] steps off. */
internal class PhoneHides(val arm: Int, val steps: Int, val thing: String, val seen: Boolean) : Quest("far-thing") {
    val high = steps.r / arm.r
    override val answer = num(high); override val stage = 2; override val difficulty = 0.20 + 0.15 * on(!high.isInt) + 0.20 * on(!seen); override val rules = emptyMap<String, String>()
    override val hints = listOf("Your eye is the corner that both triangles share.", "Your arm is $arm phones long. What part of that is one phone?")
}
/** Two rings on two spokes: do both threads face the same way? */
internal class TrueLine(val p: Int, val p2: Int, val q: Int, val q2: Int, override val lean: Double, val gap: Double = 65.0) : Quest("true-line") {
    val same = p2 * q == p * q2; val equal = p2 - p == q2 - q
    override val answer = if (same) YES else NO; override val stage = 3; override val difficulty = 0.35 + 0.20 * on(equal) + 0.20 * on(max(p2, p) % min(p2, p) != 0) + 0.10 * lean
    override val rules = mapOf(Bug.ADD to if (equal) YES else NO)
    override val hints = listOf("How many times as far out is $p2 as $p?", "And $q2 as $q: is it the same number of times?")
}
/** A question asked inside an experience, told to the app under the nearest family. */
internal class Told(family: String, override val difficulty: Double, override val answer: String, override val rules: Map<String, String> = emptyMap(), override val stage: Int = 2) : Quest(family) { override val hints = emptyList<String>() }

internal object Make {
    val FAMILIES = listOf("tie-next", "long-thread", "same-shape", "which-side", "far-thing", "true-line")
    fun near(rng: Random, want: Double, world: World): Quest = List(22) { of(FAMILIES.random(rng), rng, world) }.minBy { abs(it.difficulty - want) + rng.nextDouble() * 0.05 }

    fun of(family: String, rng: Random, world: World = World()): Quest { repeat(500) { val q = when (family) { "tie-next" -> tie(rng); "long-thread" -> long(rng); "same-shape" -> if (rng.nextInt(4) == 0) grown(rng) else same(rng); "which-side" -> side(rng); "far-thing" -> if (rng.nextInt(3) == 0) phone(rng, world) else shadow(rng, world); else -> line(rng) }; if (q != null) return q }
        return when (family) { "tie-next" -> TieNext(10, 16, rat(3, 2), true, 0.3); "long-thread" -> LongThread(10, 5, 14.r, true, false, 0.3); "same-shape" -> SameShape(50 to 60, 60 to 70, false, 0.5); "which-side" -> WhichSide(listOf(4, 6, 8), rat(3, 2), 2, 1, false, true, 0.3); "far-thing" -> Shadow(150, 200, 1200, "tree", true, false, false); else -> TrueLine(10, 15, 16, 24, 0.3) } }
    /** One that gives [bug] away: its wrong rule says something here, and it is not the truth. */
    fun showing(bug: String, rng: Random, world: World = World(), from: String = HOME.getValue(bug)): Quest { repeat(400) { val q = of(from, rng, world); if (bug in q.bugAnswers || bug == Bug.PAGE && q is WhichSide) return q }
        return when (bug) { Bug.BIG -> GrownCorner(38, 60, 2.r, 0.5); Bug.LINE -> LongThread(10, 5, 14.r, false, false, 0.3); Bug.ONE -> SameShape(50 to 60, 60 to 80, false, 0.5); Bug.FACE -> SameShape(50 to 60, 60 to 70, true, 1.0); Bug.PAGE -> WhichSide(listOf(4, 6, 8), rat(3, 2), 2, 1, true, false, 1.0); Bug.GAP -> LongThread(10, 5, 14.r, true, false, 0.3); else -> TieNext(10, 16, rat(3, 2), true, 0.3) } }
    /** The first of [n] tries that is a [Q] and [ok], or [orElse]. */
    inline fun <reified Q : Quest> only(family: String, rng: Random, world: World, orElse: Q, n: Int = 60, ok: (Q) -> Boolean = { true }): Q { repeat(n) { val q = of(family, rng, world); if (q is Q && ok(q)) return q }; return orElse }
    private val HOME = mapOf(Bug.ADD to "tie-next", Bug.GAP to "long-thread", Bug.PAGE to "which-side", Bug.ONE to "same-shape", Bug.BIG to "same-shape", Bug.FACE to "same-shape", Bug.LINE to "long-thread")

    private fun lean(rng: Random) = listOf(0.0, 0.5, 1.0).random(rng)
    private fun tie(rng: Random): Quest? { val k = someK(rng); val p = rng.nextInt(4, 25); val q = rng.nextInt(4, 25); if (abs(p - q) < 3 || !(p.r * k).isInt || !(q.r * k).isInt || max(p, q) * max(1.0, k.toDouble()) > 48) return null
        return TieNext(p, q, k, rng.nextInt(3) > 0, lean(rng), rng.nextInt(50, 81).toDouble()) }
    private fun long(rng: Random): Quest? { val a = rng.nextInt(3, 21); val k = someK(rng, less = false); val b = a.r * k - a.r; if (!b.isInt || b.n !in 2..30) return null; val t = rng.nextInt(3, 25); if (abs(t - a) < 2 || t < 0.5 * a || t > 2.0 * a) return null
        val told = rng.nextInt(5) > 0; val inward = told && rng.nextInt(4) == 0; val q = LongThread(a, b.n.toInt(), t.r, told, inward, lean(rng)); if (!q.far.nice() || q.rules.values.any { it == q.answer }) return null; return q }
    /** Corners in fives, none too thin, no two alike. */
    private fun threeCorners(rng: Random): List<Int>? { val a = rng.nextInt(6, 21) * 5; val b = rng.nextInt(6, 21) * 5; val c = 180 - a - b; return listOf(a, b, c).takeIf { t -> c in 30..110 && abs(a - b) >= 10 && abs(b - c) >= 10 && abs(a - c) >= 10 } }
    private fun same(rng: Random): Quest? { val t = (threeCorners(rng) ?: return null).shuffled(rng); val flip = rng.nextBoolean(); val lean = lean(rng)
        if (rng.nextBoolean()) return SameShape(t[0] to t[1], if (rng.nextInt(3) == 0) t[1] to t[0] else t[1] to t[2], flip, lean)
        val off = t[2] + (if (rng.nextBoolean()) 1 else -1) * (if (rng.nextBoolean()) 10 else rng.nextInt(4, 7) * 5); val rest = 180 - t[1] - off; if (off !in 25..115 || rest !in 25..115 || off in t || rest in t || abs(off - rest) < 10 || abs(off - t[1]) < 10 || abs(rest - t[1]) < 10) return null
        return SameShape(t[0] to t[1], t[1] to off, flip, lean) }
    private fun grown(rng: Random): Quest? { val t = threeCorners(rng) ?: return null; val a = t[0] + rng.nextInt(-3, 4); val k = (EASY + HARD).random(rng); if (!(a.r * k).nice() || a.r * k >= 180.r) return null; return GrownCorner(a, t[1], k, lean(rng)) }
    fun okSides(s: List<Int>): Boolean { val (a, b, c) = s.sorted(); return b - a >= 2 && c - b >= 2 && a + b > c + 1 && corners3(sided(a.toDouble(), b.toDouble(), c.toDouble())).min() > 21 }
    private fun side(rng: Random): Quest? { val s = List(3) { rng.nextInt(4, 16) }; if (!okSides(s)) return null; val k = someK(rng); val (g, q) = listOf(0, 1, 2).shuffled(rng); if (!s.all { (it.r * k).let { v -> v.isInt || v.d == 2L } } || !(s[g].r * k).isInt) return null; val out = WhichSide(s, k, g, q, rng.nextBoolean(), rng.nextBoolean(), lean(rng)); return if (out.add == out.truth) null else out }
    private val TALL = mapOf(Life.NATURE to listOf("tree"), Life.FARM to listOf("tree", "windmill"), Life.SPORT to listOf("floodlight"), Life.BUILD to listOf("water tower"), Life.TRAVEL to listOf("lighthouse"), Life.PHONE to listOf("phone tower"), Life.SCIENCE to listOf("rocket"), Life.ART to listOf("statue"))
    fun tall(rng: Random, world: World) = TALL.getValue(world.pick(rng, TALL.keys)).random(rng)
    private fun shadow(rng: Random, world: World): Quest? { val stick = listOf(100, 120, 150, 160, 180, 200).random(rng); val shade = rng.nextInt(4, 31) * 10; val far = rng.nextInt(4, 41) * 50; val high = stick.r * far.r / shade.r; if (!high.isInt || high.n % 50 != 0L || high.n !in 300..3000 || shade == stick || far < 2 * shade) return null
        val mixed = rng.nextBoolean(); val q = Shadow(stick, shade, far, tall(rng, world), rng.nextBoolean() && far <= 6 * shade, rng.nextInt(3) == 0, mixed); return q.takeIf { it.rules.values.none { r -> r == it.answer || r.startsWith("−") } } }
    private fun phone(rng: Random, world: World): Quest? { val n = rng.nextInt(3, 6); val d = rng.nextInt(9, 49); val h = d.r / n.r; if (h.d > 2 || h < 3.r || h > 12.r) return null; return PhoneHides(n, d, tall(rng, world), rng.nextBoolean()) }
    private fun line(rng: Random): Quest? { val k = someK(rng, less = false); val p = rng.nextInt(4, 17); val q = rng.nextInt(4, 17); if (abs(p - q) < 3 || !(p.r * k).isInt) return null; val p2 = (p.r * k).n.toInt(); val gap = rng.nextInt(50, 81).toDouble(); if (max(p2, 0) > 34) return null
        val q2 = if (rng.nextBoolean()) (q.r * k).takeIf { it.isInt }?.n?.toInt() ?: return null else if (rng.nextInt(3) > 0) q + p2 - p else (q * k.toDouble()).toInt() + listOf(-3, -2, 2, 3).random(rng); if (q2 <= q + 1 || q2 > 40) return null
        val out = TrueLine(p, p2, q, q2, lean(rng), gap); val w = Web(listOf(0.0, gap, 180.0), listOf(p, q, 8), 1.r); return out.takeIf { it.same || abs(w.turned(0, p2.toDouble(), q2.toDouble())) >= 4 } }
}
