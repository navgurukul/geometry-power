package org.navgurukul.geometry.core.geo

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.tan
import kotlin.random.Random

/** Every true name a figure can have. Names include each other as in mathematics: a square is a rectangle, a rhombus, a kite and a trapezium too. */
enum class Kind(val say: String) {
    TRIANGLE("triangle"), EQUILATERAL("equilateral triangle"), ISOSCELES("isosceles triangle"), SCALENE("scalene triangle"),
    ACUTE("acute-angled triangle"), RIGHT("right-angled triangle"), OBTUSE("obtuse-angled triangle"),
    QUADRILATERAL("quadrilateral"), KITE("kite"), TRAPEZIUM("trapezium"), PARALLELOGRAM("parallelogram"), RECTANGLE("rectangle"), RHOMBUS("rhombus"), SQUARE("square"),
    REGULAR("regular polygon"), CONVEX("convex polygon"), CONCAVE("concave polygon");

    /** "a kite", "an isosceles triangle". */
    val a get() = (if (say[0] in "aeio") "an " else "a ") + say
    /** This name and all that come with it, whatever the figure. */
    val names: Set<Kind> by lazy { setOf(this) + when (this) {
        EQUILATERAL -> ISOSCELES.names + ACUTE + REGULAR; ISOSCELES, SCALENE, ACUTE, RIGHT, OBTUSE -> TRIANGLE.names; TRIANGLE, REGULAR -> setOf(CONVEX)
        SQUARE -> RECTANGLE.names + RHOMBUS.names + REGULAR; RECTANGLE -> PARALLELOGRAM.names; RHOMBUS -> PARALLELOGRAM.names + KITE; PARALLELOGRAM -> TRAPEZIUM.names; TRAPEZIUM -> setOf(QUADRILATERAL, CONVEX); KITE -> setOf(QUADRILATERAL)
        else -> emptySet() } }
}

/** "pentagon" for 5. */
fun sidesName(n: Int) = listOf("triangle", "quadrilateral", "pentagon", "hexagon", "heptagon", "octagon", "nonagon", "decagon").getOrElse(n - 3) { "$n-sided shape" }

/** How equal is equal: [slack] is a share of the longer length, and for corners an angle in radians (0.01 is about half a degree). */
private class Eye(val ps: List<P>, val slack: Double) {
    val n = ps.size
    val side = List(n) { ps[it] far ps[(it + 1) % n] }
    val corner = corners(ps)
    fun alike(a: Double, b: Double) = abs(a - b) <= slack * max(a, b)
    fun sides(i: Int, j: Int) = alike(side[i.mod(n)], side[j.mod(n)])
    fun corners(i: Int, j: Int) = abs(corner[i.mod(n)] - corner[j.mod(n)]) <= 2 * slack * 180 / PI
    fun square(i: Int) = abs(corner[i] - 90) <= slack * 180 / PI
    fun parallel(i: Int, j: Int) = abs((ps[(i + 1) % n] - ps[i]).unit cross (ps[(j + 1) % n] - ps[j]).unit) <= slack
}

/** Leaves out corners that are no corners: repeated points and points in the middle of a straight side. */
fun trueCorners(ps: List<P>, slack: Double = 0.01): List<P> { var q = ps; val e = 1e-9 * (ps.maxOfOrNull { it far ps[0] } ?: 0.0)
    while (q.size > 2) { val i = q.indices.firstOrNull { val a = q[(it + q.size - 1) % q.size]; val b = q[(it + 1) % q.size]; q[it].near(b, e) || !a.near(b, e) && abs(angle(a, q[it], b) - 180) < slack * 15 } ?: break; q = q.filterIndexed { j, _ -> j != i } }
    return q }

/** Every true name of the figure with these corners, whichever way it is turned and whatever its size. None when its sides cross or it is flat. */
fun kinds(ps: List<P>, slack: Double = 0.01): Set<Kind> {
    if (ps.any { !(it.x + it.y).isFinite() }) return emptySet()
    val q = trueCorners(ps, slack); val n = q.size; if (n < 3 || !simple(q)) return emptySet()
    val e = Eye(q, slack); if (e.corner.min() < 0.05) return emptySet()
    val out = HashSet<Kind>(); fun put(k: Kind) { out += k.names }
    val even = (0 until n).all { i -> (i + 1 until n).all { e.sides(i, it) } }; val level = (0 until n).all { i -> (i + 1 until n).all { e.corners(i, it) } }
    if (convex(q)) put(Kind.CONVEX) else put(Kind.CONCAVE)
    if (even && level) put(Kind.REGULAR)
    if (n == 3) {
        put(if (e.corner.indices.any { e.square(it) }) Kind.RIGHT else if (e.corner.max() > 90) Kind.OBTUSE else Kind.ACUTE)
        // side i and the side before it meet at corner i; the other two corners must agree as well
        val twins = (0..2).count { e.sides(it - 1, it) && e.corners(it - 1, it + 1) }
        put(if (even && level) Kind.EQUILATERAL else if (twins > 0) Kind.ISOSCELES else Kind.SCALENE)
    }
    if (n == 4) { put(Kind.QUADRILATERAL)
        if ((0..1).any { e.sides(it - 1, it) && e.sides(it + 1, it + 2) && e.corners(it - 1, it + 1) }) put(Kind.KITE)
        if (Kind.CONVEX in out) { val pairs = (0..1).count { e.parallel(it, it + 2) }; val box = (0..3).all { e.square(it) }; val rhombus = even && pairs == 2
            if (pairs > 0) put(Kind.TRAPEZIUM); if (pairs == 2) put(Kind.PARALLELOGRAM); if (box) put(Kind.RECTANGLE); if (rhombus) put(Kind.RHOMBUS); if (box && even) put(Kind.SQUARE) } }
    return out
}

/** The one name that says most: "square" for a square, "regular hexagon", "equilateral triangle", "trapezium", else by number of sides. */
fun called(ps: List<P>, slack: Double = 0.01): String { val has = kinds(ps, slack); val n = trueCorners(ps, slack).size
    return listOf(Kind.SQUARE, Kind.RECTANGLE, Kind.RHOMBUS, Kind.PARALLELOGRAM, Kind.KITE, Kind.TRAPEZIUM, Kind.EQUILATERAL, Kind.ISOSCELES).firstOrNull { it in has }?.say ?: if (has.isEmpty()) "no shape" else (if (Kind.REGULAR in has) "regular " else "") + sidesName(n) }

/** What can be seen in a figure. Side i runs from corner i to the next one. */
class Traits(
    /** Groups of two or more sides (or corners) of the same size. */
    val equalSides: List<List<Int>>, val equalCorners: List<List<Int>>,
    val parallel: List<Pair<Int, Int>>, val squareCorners: List<Int>,
    /** Lines it can be folded on, each as the two places where the fold meets the outline. */
    val folds: List<Pair<P, P>>,
    /** In how many ways it fits on itself in one full turn: 1 for most figures, 4 for a square. */
    val turns: Int,
    val equalDiagonals: Boolean, val diagonalsSquareOn: Boolean,
    /** Which diagonals of a four-sided figure are cut in half by the other: 0 starts at corner 0, 1 at corner 1. */
    val halved: List<Int>,
) { val diagonalsHalved get() = halved.size == 2 }

fun traits(ps: List<P>, slack: Double = 0.01): Traits {
    val e = Eye(ps, slack); val n = e.n; val all = 0 until n
    fun groups(same: (Int, Int) -> Boolean, size: List<Double>): List<List<Int>> { val out = ArrayList<MutableList<Int>>(); for (i in all.sortedBy { size[it] }) (out.lastOrNull()?.takeIf { same(it[0], i) } ?: ArrayList<Int>().also { out += it }) += i; return out.filter { it.size > 1 }.map { it.sorted() } }
    // Folding pairs corner i with corner k − i. The fold runs through the corners and side middles that pair with themselves.
    val folds = all.filter { k -> all.all { e.corners(it, k - it) && e.sides(it, k - it - 1) } }.map { k -> all.flatMap { i -> listOfNotNull(ps[i].takeIf { (2 * i - k).mod(n) == 0 }, mid(ps[i], ps[(i + 1) % n]).takeIf { (2 * i + 1 - k).mod(n) == 0 }) }.let { it[0] to it[1] } }
    val turns = all.count { s -> all.all { e.corners(it, it + s) && e.sides(it, it + s) } }
    val (d, f) = if (n == 4) (ps[2] - ps[0]) to (ps[3] - ps[1]) else P.O to P.O; val x = if (n == 4) meetPieces(ps[0], ps[2], ps[1], ps[3]) else null
    return Traits(groups(e::sides, e.side), groups(e::corners, e.corner), all.flatMap { i -> (i + 1 until n).filter { e.parallel(i, it) }.map { i to it } }, all.filter { e.square(it) }, folds, turns,
        n == 4 && e.alike(d.len, f.len), n == 4 && abs(d.unit dot f.unit) <= slack, if (x == null) emptyList() else (0..1).filter { abs((ps[it] far x) - (ps[it + 2] far x)) <= 2 * slack * (ps[it] far ps[it + 2]) }) }

/** What keeps a figure from being a [kind], in plain words. Empty when it is one. */
fun lacks(kind: Kind, ps: List<P>, slack: Double = 0.01): List<String> {
    val has = kinds(ps, slack); if (kind in has) return emptyList(); if (has.isEmpty()) return listOf(if (simple(ps)) "it is flat" else "its sides cross")
    val n = trueCorners(ps, slack).size; val three = Kind.TRIANGLE in kind.names; val four = Kind.QUADRILATERAL in kind.names
    if (three && n != 3) return listOf("it has $n sides, not 3"); if (four && n != 4) return listOf("it has $n sides, not 4")
    val t = traits(trueCorners(ps, slack), slack); val even = t.equalSides.any { it.size == n }; val pairs = if (n == 4) t.parallel.size else 0
    return when (kind) {
        Kind.EQUILATERAL -> listOf("its three sides are not all equal"); Kind.ISOSCELES -> listOf("no two sides are equal"); Kind.SCALENE -> listOf("two of its sides are equal")
        Kind.ACUTE -> listOf(if (Kind.RIGHT in has) "one corner is a right angle" else "one corner is more than 90°"); Kind.RIGHT -> listOf("no corner is 90°"); Kind.OBTUSE -> listOf("no corner is more than 90°")
        Kind.KITE -> listOf("it does not have two pairs of equal sides next to each other"); Kind.TRAPEZIUM -> listOf("no two sides are parallel")
        Kind.PARALLELOGRAM -> listOf(if (pairs == 1) "only one pair of sides is parallel" else "no two sides are parallel")
        Kind.RECTANGLE, Kind.RHOMBUS, Kind.SQUARE, Kind.REGULAR -> listOfNotNull("its corners are not all 90°".takeIf { (kind == Kind.RECTANGLE || kind == Kind.SQUARE) && t.squareCorners.size < 4 }, "its sides are not all equal".takeIf { kind != Kind.RECTANGLE && !even }, "its corners are not all equal".takeIf { kind == Kind.REGULAR && t.equalCorners.none { it.size == n } }).ifEmpty { listOf("its opposite sides are not parallel") }
        Kind.CONVEX -> listOf("one corner points inwards"); Kind.CONCAVE -> listOf("no corner points inwards"); else -> listOf("it is not ${kind.a}") }
}

// ---- Making figures. All come level, anticlockwise, about 3 to 15 across, with whole sides or whole coordinates where that is possible. Turn them with the learner's Look. ----

/** Triangles by corner sizes in steps of 5°, where corners are either the same or visibly different (10° or more), also from 90°. */
private val TRIPLES by lazy { (25..130 step 5).flatMap { a -> (25..150 - a step 5).map { b -> listOf(a, b, 180 - a - b) } }.filter { t -> t.all { it >= 25 && abs(it - 90) != 5 } && t.sorted().let { (a, b, c) -> b - a != 5 && c - b != 5 } } }
private fun triangle(rng: Random, fits: (List<Int>) -> Boolean): List<P> { val (a, b, c) = TRIPLES.filter(fits).random(rng); val base = rng.nextInt(5, 10).toDouble()
    return listOf(P.O, P(base, 0.0), P.polar(base * sin(b * PI / 180) / sin(c * PI / 180), a.toDouble())) }
private fun twins(t: List<Int>) = 3 - t.distinct().size // 0 all different, 1 two the same, 2 all the same
/** Two whole lengths you can see are different. */
private fun lengths(rng: Random, least: Double = 1.25, most: Double = 2.2): Pair<Double, Double> { val all = (3..9).flatMap { a -> (3..9).map { a.toDouble() to it.toDouble() } }.filter { (a, b) -> max(a / b, b / a) in least..most }; return all.random(rng) }
private fun leaning(a: Double, b: Double, deg: Double) = P.polar(b, deg).let { listOf(P.O, P(a, 0.0), P(a, 0.0) + it, it) }
private fun lean(rng: Random) = listOf(50.0, 55.0, 60.0, 65.0, 70.0, 110.0, 115.0, 120.0, 125.0, 130.0).random(rng)
/** The same figure seen in a mirror, still anticlockwise with its first side at the bottom. */
private fun mirrored(ps: List<P>) = List(ps.size) { ps[(1 - it).mod(ps.size)].let { p -> P(ps[1].x - p.x, p.y) } }
private fun halfTurn(ps: List<P>, sum: P) = List(4) { sum - ps[(it + 2) % 4] }
private inline fun until(make: () -> List<P>?): List<P> { while (true) make()?.let { return it } }
/** A convex ring of [n] corners at uneven steps, or one with a corner of [dent] degrees pushed into its longest side. */
private fun ring(n: Int, rng: Random, dent: ClosedFloatingPointRange<Double>? = null, widest: Double = 155.0) = until {
    val m = if (dent == null) n else n - 1; val uneven = if (m < 6) 2.0 else 1.2
    var ps = List(m) { P.polar(4 + uneven * rng.nextDouble(), 360.0 * (it + 0.55 * rng.nextDouble()) / m) }.map { P(Math.round(it.x * 2) / 2.0, Math.round(it.y * 2) / 2.0) }
    if (!convex(ps)) return@until null
    if (dent != null) { val i = ps.indices.maxBy { ps[it] far ps[(it + 1) % m] }; val a = ps[i]; val b = ps[(i + 1) % m]; val deep = (a far b) / 2 / tan((360 - rng.nextDouble(dent.start, dent.endInclusive)) * PI / 360)
        ps = listOf(along(a, b, rng.nextDouble(0.42, 0.58)) + (b - a).unit.left * deep) + List(m) { ps[(i + 1 + it) % m] }; if (!simple(ps)) return@until null }
    val c = corners(ps); val level = ps.indices.minBy { ps[it].y + ps[(it + 1) % n].y }; val d = -(ps[(level + 1) % n] - ps[level]).dir
    if (c.all { it >= (if (dent == null) 45 else 28) && (it <= widest || dent != null && it > 190) } && ps.indices.all { (ps[it] far ps[(it + 1) % n]) > 1.8 }) List(n) { spin(ps[(level + it) % n], ps[level], d) - ps[level] } else null }

/** Names that would make a plain example more than it was asked to be. */
private val SPECIAL = setOf(Kind.EQUILATERAL, Kind.ISOSCELES, Kind.RIGHT, Kind.KITE, Kind.TRAPEZIUM, Kind.PARALLELOGRAM, Kind.RECTANGLE, Kind.RHOMBUS, Kind.SQUARE, Kind.REGULAR)
private fun ordinary(kind: Kind, ps: List<P>) = kinds(ps, 0.05).let { has -> kind in has && has.none { it in SPECIAL && it !in kind.names } } && traits(ps, 0.05).let { t -> Kind.PARALLELOGRAM in kind.names || kind == Kind.REGULAR || (t.squareCorners.isEmpty() && !t.equalDiagonals && t.folds.size == (if (kind == Kind.KITE) 1 else 0)) }

/**
 * A random clean example of [kind], its first side at the bottom. When [plain], it is visibly nothing more special than asked (a plain rectangle is far from a square,
 * a plain isosceles triangle has no right angle). When not, special members come about half the time: a square for a rectangle, a dart for a kite. [n] fixes the number of sides where the kind leaves it open.
 */
fun make(kind: Kind, rng: Random, plain: Boolean = true, n: Int = 0): List<P> {
    if (!plain && rng.nextBoolean()) return special(kind, rng, n)
    return when (kind) {
        Kind.TRIANGLE, Kind.SCALENE -> triangle(rng) { twins(it) == 0 && 90 !in it }
        Kind.ACUTE -> triangle(rng) { twins(it) == 0 && it.max() < 90 }
        Kind.OBTUSE -> triangle(rng) { twins(it) == 0 && it.max() > 90 }
        Kind.ISOSCELES -> triangle(rng) { twins(it) == 1 && 90 !in it }
        Kind.EQUILATERAL -> triangle(rng) { twins(it) == 2 }
        Kind.RIGHT -> { val (a, b) = lengths(rng); right(a, b, rng) }
        Kind.SQUARE -> { val s = rng.nextInt(3, 10).toDouble(); leaning(s, s, 90.0) }
        Kind.RECTANGLE -> { val (a, b) = lengths(rng); leaning(a, b, 90.0) }
        Kind.RHOMBUS -> { val s = rng.nextInt(4, 9).toDouble(); leaning(s, s, lean(rng)) }
        Kind.PARALLELOGRAM -> until { val (a, b) = lengths(rng); leaning(a, b, lean(rng)).takeIf { ordinary(kind, it) } }
        Kind.TRAPEZIUM -> until { val h = rng.nextInt(3, 7); val a = rng.nextInt(6, 12); val x = rng.nextInt(-2, 6); val b = rng.nextInt(3, 9)
            listOf(P.O, P(a, 0), P(x + b, h), P(x, h)).takeIf { b * 5 <= a * 4 && ordinary(kind, it) && corners(it).min() >= 35 }?.let { if (rng.nextBoolean()) it else halfTurn(it, P(a, h)) } }
        Kind.KITE -> until { val w = rng.nextInt(2, 5); val a = rng.nextInt(1, 5); val b = rng.nextInt(3, 9); listOf(P(0, 0), P(w, b), P(0, a + b), P(-w, b)).takeIf { b >= 1.6 * a && ordinary(kind, it) && corners(it).min() >= 30 }?.let { if (rng.nextInt(3) > 0) it else halfTurn(it, P(0, a + b)) } }
        Kind.QUADRILATERAL -> until { ring(4, rng).takeIf { ordinary(kind, it) } }
        Kind.CONVEX -> until { ring(if (n > 0) n else rng.nextInt(5, 8), rng).takeIf { it.size == 3 || ordinary(kind, it) } }
        Kind.CONCAVE -> until { ring(if (n > 0) n else rng.nextInt(4, 8), rng, 208.0..285.0).takeIf { ordinary(kind, it) } }
        Kind.REGULAR -> { val m = if (n > 0) n else rng.nextInt(5, 9); val s = rng.nextInt(3, 6); regular(m, r = s / (2 * sin(PI / m)), from = -90.0 - 180.0 / m) }
    }
}
/** Legs [a] and [b], standing on a leg or on the long side. */
private fun right(a: Double, b: Double, rng: Random): List<P> { val h = P(a, b).len; return when (rng.nextInt(3)) { 0 -> listOf(P.O, P(a, 0.0), P(0.0, b)); 1 -> listOf(P.O, P(a, 0.0), P(a, b)); else -> listOf(P.O, P(h, 0.0), P(a * a / h, a * b / h)) } }

private fun special(kind: Kind, rng: Random, n: Int): List<P> {
    val more = Kind.entries.filter { it != kind && kind in it.names && !(n > 0 && kind in setOf(Kind.CONVEX, Kind.REGULAR)) && !(kind == Kind.CONVEX && it == Kind.TRIANGLE) }
    val s = rng.nextInt(4, 9).toDouble(); val h = rng.nextInt(3, 6); val x = rng.nextInt(1, 4); val b = rng.nextInt(3, 7)
    return when {
        kind == Kind.OBTUSE || kind == Kind.ACUTE && rng.nextBoolean() -> triangle(rng) { twins(it) == 1 && 90 !in it && (it.max() > 90) == (kind == Kind.OBTUSE) }
        kind == Kind.RIGHT || kind == Kind.ISOSCELES && rng.nextInt(3) == 0 -> right(s, s, rng)
        kind == Kind.TRAPEZIUM && rng.nextInt(3) == 0 -> listOf(P.O, P(b + 2 * x, 0), P(b + x, h), P(x, h))
        kind == Kind.TRAPEZIUM && rng.nextInt(2) == 0 -> listOf(P.O, P(b + x, 0), P(b, h), P(0, h)).let { if (rng.nextBoolean()) it else mirrored(it) }
        kind == Kind.KITE && rng.nextInt(2) == 0 -> listOf(P.O, P(b, -h), P(0, x + h), P(-b, -h))
        more.isEmpty() -> make(kind, rng, true, n)
        else -> make(more.random(rng), rng) } }

/** Almost a [kind]: one property is missing, by enough to see (about 15% of a length or 10° of a corner). */
fun nearly(kind: Kind, rng: Random): List<P> {
    val s = rng.nextInt(4, 8).toDouble(); val off = s + maxOf(1.0, Math.round(s * 0.25).toDouble()); val bent = listOf(75.0, 78.0, 102.0, 105.0).random(rng); val coin = rng.nextBoolean()
    return when (kind) {
        Kind.TRIANGLE -> until { val t = make(Kind.TRIANGLE, rng); listOf(t[0], t[1], along(t[1], t[2], 0.7), along(t[0], t[2], 0.82)).takeIf { Kind.TRAPEZIUM !in kinds(it, 0.05) && convex(it) && corners(it).max() < 148 } }
        Kind.QUADRILATERAL -> until { val q = make(Kind.QUADRILATERAL, rng); listOf(q[0], q[1], along(q[1], q[2], 0.72), along(q[3], q[2], 0.72), q[3]).takeIf { convex(it) && corners(it).max() < 150 } }
        Kind.EQUILATERAL -> triangle(rng) { twins(it) == 1 && it.min() in 45..55 && it.max() in 65..80 }
        Kind.ISOSCELES -> triangle(rng) { t -> twins(t) == 0 && 90 !in t && t.sorted().let { (a, b, c) -> minOf(b - a, c - b) in 10..15 && b < 90 && max(sin(a * PI / 180) / sin(b * PI / 180), sin(b * PI / 180) / sin(c * PI / 180)) < 0.88 } }
        Kind.SCALENE -> make(Kind.ISOSCELES, rng)
        Kind.RIGHT -> triangle(rng) { twins(it) == 0 && (it.max() == 80 || it.max() == 100) }
        Kind.ACUTE -> triangle(rng) { twins(it) == 0 && it.max() == 100 }
        Kind.OBTUSE -> triangle(rng) { twins(it) == 0 && it.max() == 80 }
        Kind.SQUARE -> if (coin) leaning(s, off, 90.0) else leaning(s, s, bent)
        Kind.RECTANGLE -> if (coin) lengths(rng).let { (a, b) -> leaning(a, b, bent) } else { val h = rng.nextInt(3, 6).toDouble(); val a = s + 3; val b = a - rng.nextInt(1, 3) - 1; listOf(P.O, P(a, 0.0), P(b, h), P(0.0, h)).let { if (rng.nextBoolean()) it else mirrored(it) } }
        Kind.RHOMBUS -> if (coin) leaning(s, off, lean(rng)) else until { val w = rng.nextInt(2, 5); val a = rng.nextInt(2, 5); val b = Math.round(a * 1.6).toInt(); listOf(P(0, 0), P(w, b), P(0, a + b), P(-w, b)).takeIf { Kind.RHOMBUS !in kinds(it, 0.08) } }
        Kind.PARALLELOGRAM -> { val h = rng.nextInt(3, 6).toDouble(); val x = rng.nextInt(1, 4).toDouble(); val a = s + 3; listOf(P.O, P(a, 0.0), P(a + x - 2, h), P(x, h)).let { if (coin) it else mirrored(it) } }
        Kind.TRAPEZIUM -> until { val q = make(Kind.TRAPEZIUM, rng); val c = spin(q[2], q[3], if (coin) 12.0 else -12.0); listOf(q[0], q[1], c, q[3]).takeIf { Kind.TRAPEZIUM !in kinds(it, 0.12) && convex(it) } }
        Kind.KITE -> until { val q = make(Kind.KITE, rng); val top = q[2] + P((if (coin) 1 else -1) * abs(q[1].x) * 0.6, 0.0); val r = listOf(q[0], q[1], top, q[3]); r.takeIf { convex(it) && Kind.TRAPEZIUM !in kinds(it, 0.05) && ((top far q[1]) / (top far q[3])).let { k -> k > 1.2 || k < 0.83 } } }
        // Equal corners with unequal sides, or equal sides with unequal corners.
        Kind.REGULAR -> if (coin) { val n = rng.nextInt(5, 7); val q = make(Kind.REGULAR, rng, n = n); val by = (q[0] far q[1]) * 0.28; val t = by / sin(2 * PI / n); listOf(q[0] + (q[n - 1] - q[0]).unit * t, q[1] + (q[2] - q[1]).unit * t) + q.drop(2) }
            else { val a = listOf(40.0, 45.0, 75.0).random(rng) * PI / 180; listOf(P(-0.5, -sin(a)), P(0.5, -sin(a)), P(0.5 + cos(a), 0.0), P(0.5, sin(a)), P(-0.5, sin(a)), P(-0.5 - cos(a), 0.0)).map { it * s } }
        Kind.CONVEX -> until { ring(rng.nextInt(4, 7), rng, 195.0..212.0).takeIf { ordinary(Kind.CONCAVE, it) } }
        Kind.CONCAVE -> until { ring(rng.nextInt(4, 7), rng, widest = 168.0).takeIf { corners(it).max() > 152 && ordinary(Kind.CONVEX, it) } }
    }
}
