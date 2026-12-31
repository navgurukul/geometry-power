package org.navgurukul.geometry.core.geo

import org.navgurukul.geometry.core.math.Rat
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sqrt
import kotlin.random.Random

/** What shaking a figure says about a claim. [Sometimes.no] and [Never.no] are the plainest pictures of it failing. */
sealed class Verdict { data object Always : Verdict(); class Sometimes(val yes: Figure, val no: Figure) : Verdict(); class Never(val no: Figure) : Verdict() }

private class Ln(val a: P, val b: P)
/** Where a point lives: on the line through two points, or on a named line or circle. */
private class Path(text: String) { val two = letters(text).takeIf { it.size == 2 && text[0].isUpperCase() }; val name = text; override fun toString() = name }
/** How a named line was made, so that facts can be told once two named points lie on it. */
private class Way(val kind: Char, val of: List<String>, val path: Path? = null, val deg: Double = 0.0)
/** One step of the recipe. [spot] numbers are free to change: x and y of a free point, or the place of a point on its line or circle. */
private class Make(val name: String, val spot: Int = 0, val on: List<Path> = emptyList(), val base: List<String> = emptyList(), val way: Way? = null, val loose: Boolean = false,
    val says: (Figure) -> List<Fact> = { emptyList() }, val solve: (Figure, DoubleArray) -> Any?)

/**
 * A live figure: a recipe, step by step, and where everything is now. It never changes; every step or drag gives a new figure.
 *
 *     val fig = Figure().free("A", P(0, 0)).free("B", P(6, 0)).free("C", P(2, 5)).mid("M", "AB").face("ABC").join("CM")
 *     fig["M"]; fig.drag("C", P(4, 4)); fig.shake(rng); fig.verdict(Fact.read("CM ⟂ AB")!!, rng)
 *
 * Points have capital names (A, B′, P1). Lines and circles made by a step have small names (l, k). Where a line is asked for, "AB" also does.
 */
class Figure private constructor(private val makes: List<Make>, private val spots: List<DoubleArray>, private val tilt: Double,
    /** What is drawn: sides between points, filled shapes, and lines that run on (as "AB" or a line's name). */
    val sides: List<Side>, val faces: List<List<String>>, val lines: List<String>,
    /** In a [loose] figure: points that stood in one row when it was let loose, so one of them on a side is no accident. */
    private val seats: List<Set<String>> = emptyList()) {
    constructor() : this(emptyList(), emptyList(), 0.0, emptyList(), emptyList(), emptyList())
    private val things = HashMap<String, Any>(makes.size * 2 + 2)
    private val ok = makes.indices.all { i -> val t = makes[i].solve(this, spots[i]); if (t is P && !(abs(t.x) < 1e9 && abs(t.y) < 1e9)) false else if (t == null) false else { things[makes[i].name] = t; true } }

    val points: List<String> by lazy(LazyThreadSafetyMode.NONE) { makes.map { it.name }.filter { things[it] is P } }
    /** Names of the circles made so far. */
    val circles: List<String> get() = makes.map { it.name }.filter { things[it] is Circle }
    operator fun get(point: String): P = things[point] as? P ?: error("No point $point in this figure")
    operator fun contains(name: String) = name in things
    fun ps(names: String) = letters(names).map { this[it] }
    /** Two places on a line: "AB", or a line's own name. */
    fun line(name: String): Pair<P, P> = ln(Path(name)).let { it.a to it.b }
    fun circle(name: String): Circle = things[name] as? Circle ?: error("No circle $name in this figure")
    private fun ln(p: Path): Ln = if (p.two != null) Ln(this[p.two[0]], this[p.two[1]]) else things[p.name] as? Ln ?: error("No line ${p.name} in this figure")
    private fun thing(p: Path): Any? = if (p.two != null) ln(p) else things[p.name]
    val size: Double by lazy(LazyThreadSafetyMode.NONE) { var m = 0.0; for (i in points.indices) for (j in 0 until i) m = max(m, this[points[i]] far this[points[j]]); m }

    private fun plus(m: Make, vararg s: Double): Figure { require(m.name !in things) { "${m.name} is already in the figure" }
        return Figure(makes + m, spots + s, tilt, sides, faces, lines, seats).also { require(it.ok) { "${m.name} cannot be made here" } } }
    private fun with(spots: List<DoubleArray>) = Figure(makes, spots, tilt, sides, faces, lines, seats)

    // ---- Steps of the recipe ----
    fun free(name: String, p: P) = plus(Make(name, 2) { _, s -> P(s[0], s[1]) }, p.x, p.y)
    fun free(name: String, x: Number, y: Number) = free(name, P(x, y))
    /** On a line at [t] (0 at its first point, 1 at its second), or on a circle at [t] degrees. Between 0 and 1 it stays between the two points, unless [loose]. */
    fun on(name: String, path: String, t: Double, loose: Boolean = t !in 0.0..1.0): Figure { val w = Path(path)
        return plus(Make(name, 1, listOf(w), loose = loose) { f, s -> when (val h = f.thing(w)) { is Ln -> along(h.a, h.b, s[0]); is Circle -> h.at(s[0] + f.tilt); else -> null } }, t) }
    /** A fixed [distance] from a point, in a fixed direction (0 is along the page, anticlockwise). */
    fun at(name: String, from: String, distance: Double, deg: Double) = plus(Make(name, says = { listOf(LengthIs(Side(from, name), distance)) }) { f, _ -> f[from] + P.polar(distance, deg + f.tilt) })
    /** A fixed [distance] from a point, turned [turn] degrees anticlockwise (or clockwise below 0) from the direction of [toward]: draws "AB = 5, ∠BAC = 40°". */
    fun at(name: String, from: String, toward: String, distance: Double, turn: Double) = plus(Make(name, says = { turned(from, toward, name, turn) + LengthIs(Side(from, name), distance) }) { f, _ -> f[from] + P.polar(distance, (f[toward] - f[from]).dir + turn) })
    /** As far from [from] as the length of [like], turned by [turn] from [toward]. */
    fun copy(name: String, from: String, toward: String, like: String, turn: Double): Figure { val l = Side(like)
        return plus(Make(name, says = { turned(from, toward, name, turn) + SameLength(Side(from, name), l) }) { f, _ -> f[from] + P.polar(l.size(f), (f[toward] - f[from]).dir + turn) }) }
    private fun turned(from: String, toward: String, name: String, turn: Double) = if (abs(turn) < 180) listOf(AngleIs(Corner(toward, from, name), abs(turn))) else emptyList()
    fun mid(name: String, of: String): Figure { val s = Side(of); return plus(Make(name, on = listOf(Path(of)), says = { listOf(Midpoint(name, s)) }) { f, _ -> mid(f[s.a], f[s.b]) }) }
    /** Where two lines or circles meet. With two crossings, [which] 0 is the first (along the line, or to the left looking from the first centre to the second). */
    fun meet(name: String, one: String, two: String, which: Int = 0): Figure { val a = Path(one); val b = Path(two)
        return plus(Make(name, on = listOf(a, b)) { f, _ -> val x = f.thing(a); val y = f.thing(b); when {
            x is Ln && y is Ln -> meet(x.a, x.b, y.a, y.b); x is Ln && y is Circle -> meet(x.a, x.b, y).getOrNull(which); x is Circle && y is Ln -> meet(y.a, y.b, x).getOrNull(which)
            x is Circle && y is Circle -> meet(x, y).getOrNull(which); else -> null } }) }
    /** The other place where the line from [from] through [through] meets the circle that [from] is on. */
    fun again(name: String, circle: String, from: String, through: String): Figure { val w = Path(from + through)
        return plus(Make(name, on = listOf(w, Path(circle))) { f, _ -> meet(f[from], f[through], f.circle(circle)).maxByOrNull { it far f[from] }?.takeIf { !it.near(f[from], 1e-9) } }) }
    fun foot(name: String, from: String, line: String): Figure { val w = Path(line)
        return plus(Make(name, on = listOf(w), says = { f -> f.pair(w, name)?.let { listOf(SquareOn(Side(from, name), it)) } ?: emptyList() }) { f, _ -> f.ln(w).let { foot(f[from], it.a, it.b) } }) }
    fun parallel(line: String, through: String, to: String): Figure { val w = Path(to); return plus(Make(line, base = listOf(through), way = Way('p', emptyList(), w)) { f, _ -> f.ln(w).let { Ln(f[through], f[through] + (it.b - it.a)) } }) }
    /** The line through a point that is square on to another line. */
    fun square(line: String, through: String, to: String): Figure { val w = Path(to); return plus(Make(line, base = listOf(through), way = Way('s', emptyList(), w)) { f, _ -> f.ln(w).let { Ln(f[through], f[through] + (it.b - it.a).left) } }) }
    /** The line that cuts the corner "ABC" into two equal corners. It starts at B and runs into the corner. */
    fun halve(line: String, corner: String): Figure { val (a, v, b) = letters(corner)
        return plus(Make(line, base = listOf(v), way = Way('h', listOf(a, v, b))) { f, _ -> val u = (f[a] - f[v]).unit + (f[b] - f[v]).unit; if (u.len < 1e-9) null else Ln(f[v], f[v] + u.unit * min(f[a] far f[v], f[b] far f[v])) }) }
    /** The line from [from] turned [deg] degrees from the direction of [toward]. */
    fun ray(line: String, from: String, toward: String, deg: Double) = plus(Make(line, base = listOf(from), way = Way('r', listOf(toward, from), deg = deg)) { f, _ -> Ln(f[from], spin(f[toward], f[from], deg)) })
    /** The line from [from] turned from [toward] by the size of the corner [like], anticlockwise unless [back]. */
    fun ray(line: String, from: String, toward: String, like: String, back: Boolean = false): Figure { val c = Corner(like)
        return plus(Make(line, base = listOf(from), way = Way('c', listOf(toward, from, c.a, c.v, c.b), deg = if (back) -1.0 else 1.0)) { f, _ -> Ln(f[from], spin(f[toward], f[from], if (back) -c.size(f) else c.size(f))) }) }
    fun circle(name: String, centre: String, through: String) = plus(Make(name, base = listOf(centre, through), way = Way('o', listOf(centre))) { f, _ -> Circle(f[centre], f[centre] far f[through]) })
    fun circle(name: String, centre: String, r: Double) = plus(Make(name, base = listOf(centre), way = Way('o', listOf(centre))) { f, _ -> Circle(f[centre], r) })
    /** A circle as wide as the length of [like]: a compass opened on one side and carried to [centre]. Points on it are that far from the centre, and nothing is said about corners, as [copy] would. */
    fun compass(name: String, centre: String, like: String): Figure { val l = Side(like)
        return plus(Make(name, base = listOf(centre), way = Way('o', listOf(centre)), says = { f -> f.members(Path(name)).filter { it != centre }.map { Side(centre, it) }.filter { it != l }.map { SameLength(it, l) } }) { f, _ -> l.size(f).let { r -> if (r < 1e-9) null else Circle(f[centre], r) } }) }
    /** The circle through three points, with its centre. */
    fun around(name: String, centre: String, abc: String): Figure { val (a, b, c) = letters(abc)
        return plus(Make(centre) { f, _ -> around(f[a], f[b], f[c])?.c }).plus(Make(name, base = listOf(centre, a, b, c), way = Way('o', listOf(centre))) { f, _ -> Circle(f[centre], f[centre] far f[a]) }) }
    /** The biggest circle inside a triangle, with its centre. */
    fun inside(name: String, centre: String, abc: String): Figure { val (a, b, c) = letters(abc)
        return plus(Make(centre, says = { listOf(SameAngle(Corner(b, a, centre), Corner(c, a, centre)), SameAngle(Corner(a, b, centre), Corner(c, b, centre)), SameAngle(Corner(a, c, centre), Corner(b, c, centre))) }) { f, _ -> inside(f[a], f[b], f[c]).c })
            .plus(Make(name, base = listOf(centre), way = Way('o', listOf(centre))) { f, _ -> inside(f[a], f[b], f[c]) }) }
    /** Where a line from an outside point just touches a circle. [which] 0 is on the left, looking from the point to the centre. */
    fun touch(name: String, from: String, circle: String, which: Int = 0): Figure { val k = Path(circle)
        return plus(Make(name, on = listOf(k), says = { f -> f.centre(circle)?.let { listOf(Touches(Side(from, name), it, name)) } ?: emptyList() }) { f, _ -> val o = f.circle(circle); val d = o.c far f[from]
            if (d <= o.r * (1 + 1e-9)) null else { val x = f[from] + (o.c - f[from]) * ((d * d - o.r * o.r) / (d * d)); val h = (o.c - f[from]).left * (o.r * sqrt(d * d - o.r * o.r) / (d * d)); if (which == 0) x + h else x - h } }) }
    fun spin(name: String, of: String, about: String, deg: Double) = plus(Make(name, on = if (norm(deg) == 180.0) listOf(Path(of + about)) else emptyList(), says = { if (norm(deg) == 180.0) listOf(Midpoint(about, Side(of, name))) else turned(about, of, name, deg) + SameLength(Side(about, of), Side(about, name)) }) { f, _ -> spin(f[of], f[about], deg) })
    fun flip(name: String, of: String, line: String): Figure { val w = Path(line)
        return plus(Make(name, says = { f -> f.members(w).filter { it != of && it != name }.map { SameLength(Side(it, of), Side(it, name)) } }) { f, _ -> f.ln(w).let { flip(f[of], it.a, it.b) } }) }
    fun grow(name: String, of: String, from: String, k: Double) = plus(Make(name, on = listOf(Path(from + of)), says = { if (k > 0) listOf(times(Side(from, name), Side(from, of), k)) else emptyList() }) { f, _ -> grow(f[of], f[from], k) })
    /** Slides a point by the step from one point to another, so [of], [name], [to], [from] make a parallelogram. */
    fun slide(name: String, of: String, from: String, to: String) = plus(Make(name, says = { f -> if (gap(f[of], f[from], f[to]) > 1e-6 * f.size) listOf(Parallelogram(listOf(of, name, to, from))) else emptyList() }) { f, _ -> f[of] + (f[to] - f[from]) })
    private fun times(a: Side, b: Side, k: Double) = (1..60).firstOrNull { abs(k * it - round(k * it)) < 1e-9 }?.let { Ratio(a, b, Rat.of(round(k * it).toLong(), it.toLong())) } ?: Claim("grown:$a$b$k", "$a is ${neat(k)} times $b", listOf(a, b)) { f -> a.size(f) / b.size(f) / k - 1 }

    // ---- What is drawn ----
    fun join(vararg ab: String) = Figure(makes, spots, tilt, (sides + ab.map { Side(it) }).distinct(), faces, lines, seats)
    /** A drawn shape and its sides. It keeps its corners bulging outward when shaken, if it does now. */
    fun face(vararg abc: String) = Figure(makes, spots, tilt, (sides + abc.flatMap { s -> letters(s).let { p -> p.indices.map { Side(p[it], p[(it + 1) % p.size]) } } }).distinct(), faces + abc.map { letters(it) }, lines, seats)
    fun through(vararg line: String) = Figure(makes, spots, tilt, sides, faces, lines + line, seats)

    // ---- What is true because of the recipe ----
    private fun centre(circle: String) = makes.first { it.name == circle }.way?.of?.get(0)
    /** Points known to be on this line or circle, and on it now. */
    private fun members(w: Path): List<String> = (w.two ?: makes.first { it.name == w.name }.let { if (it.way?.kind == 'o') it.base.drop(1) else it.base }) + makes.filter { m -> m.on.any { it.name == w.name } }.map { it.name }
    /** Two named points on a line, other than [but] where it can be helped. */
    private fun pair(w: Path, but: String? = null): Side? = w.two?.let { Side(it[0], it[1]) } ?: rowOf(w.name)?.let { r -> r.filter { it != but }.ifEmpty { r }.let { Side(it.first(), if (it.size > 1) it.last() else r.first { p -> p != it[0] }) } }
    private val rowSets: List<Pair<MutableSet<String>, MutableSet<String>>> by lazy(LazyThreadSafetyMode.NONE) { val sets = ArrayList<Pair<MutableSet<String>, MutableSet<String>>>()
        for (w in (makes.flatMap { it.on } + makes.filter { things[it.name] is Ln }.map { Path(it.name) }).distinctBy { it.name }) if (w.two != null || things[w.name] is Ln) sets += members(w).toMutableSet() to mutableSetOf(w.name)
        var again = true; while (again) { again = false; loop@ for (i in sets.indices) for (j in 0 until i) if (sets[i].first.count { it in sets[j].first } > 1) { sets[j].first += sets[i].first; sets[j].second += sets[i].second; sets.removeAt(i); again = true; break@loop } }
        sets }
    private fun rowOf(line: String): List<String>? = rowSets.firstOrNull { line in it.second }?.first?.takeIf { it.size > 1 }?.toList()
    /** The named points known to lie on a line, at least the two that name it. */
    fun onLine(line: String): List<String> = rowOf(line) ?: Path(line).two ?: emptyList()
    /** Points that lie on one straight line because of how they were made, in the order they stand now. */
    fun rows(): List<InRow> = rowSets.filter { it.first.size > 2 }.mapNotNull { (s, _) -> val l = s.toList(); val a = this[l[0]]; val d = (l.firstOrNull { !this[it].near(a, 1e-12) } ?: return@mapNotNull null).let { this[it] - a }; InRow(l.sortedBy { (this[it] - a) dot d }) }
    /** Points that lie on one circle because of how they were made. */
    fun rings(): List<OnCircle> = makes.filter { things[it.name] is Circle }.mapNotNull { m -> members(Path(m.name)).distinct().takeIf { it.isNotEmpty() }?.let { OnCircle(m.way!!.of[0], it) } }
    /** Everything a schoolbook would call 'given' here. True of the figure as it stands: ask again after a pull, as who lies between whom may have changed. */
    fun facts(): List<Fact> { val out = ArrayList<Fact>(rows()); out += rings(); for (m in makes) { out += m.says(this); out += told(m) }; return out.distinct() }
    private fun told(m: Make): List<Fact> { val w = m.way ?: return emptyList(); if (w.kind == 'o') return emptyList(); val on = rowOf(m.name) ?: return emptyList(); val side = Side(on[0], on[1])
        return when (w.kind) { 'p' -> pair(w.path!!)?.takeIf { it != side }?.let { listOf(Parallel(side, it)) }; 's' -> pair(w.path!!)?.let { listOf(SquareOn(side, it)) }
            else -> { val l = things[m.name] as Ln; val v = m.base[0]; val x = on.firstOrNull { it != v && ((this[it] - l.a) dot (l.b - l.a)) > 0 }
                if (x == null) null else when (w.kind) { 'h' -> listOf(SameAngle(Corner(w.of[0], v, x), Corner(x, v, w.of[2]))); 'r' -> turned(v, w.of[0], x, w.deg); else -> listOf(SameAngle(Corner(w.of[0], v, x), Corner(w.of[2], w.of[3], w.of[4]))) } } } ?: emptyList() }

    // ---- Pulling, turning, shaking ----
    fun canDrag(name: String) = makes.any { it.name == name && it.spot > 0 }
    /** Pulls a point. Everything resting on it follows, and a point on a line or circle slides along it. Stops where the figure cannot go further, and does nothing to a point that is worked out from others. */
    fun drag(name: String, to: P): Figure { val i = makes.indexOfFirst { it.name == name }; if (i < 0 || makes[i].spot == 0) return this; val m = makes[i]; val now = spots[i]
        val end = if (m.spot == 2) doubleArrayOf(to.x, to.y) else when (val h = thing(m.on[0])) {
            is Ln -> { val d = h.b - h.a; val t = ((to - h.a) dot d) / (d dot d); doubleArrayOf(if (m.loose) t else t.coerceIn(0.01, 0.99)) }
            is Circle -> { val d = norm((to - h.c).dir - tilt - now[0]); doubleArrayOf(now[0] + if (d > 180) d - 360 else d) }
            else -> return this }
        if (end.any { !it.isFinite() }) return this
        fun go(k: Double) = with(spots.toMutableList().also { it[i] = DoubleArray(now.size) { j -> now[j] + (end[j] - now[j]) * k } })
        go(1.0).let { if (it.ok) return it }
        var lo = 0.0; var hi = 1.0; repeat(12) { val k = (lo + hi) / 2; if (go(k).ok) lo = k else hi = k }; return go(lo).takeIf { it.ok } ?: this }
    /** The same figure turned about [about], so that no picture always stands upright. */
    fun turned(deg: Double, about: P = P.O) = Figure(makes, spots.mapIndexed { i, s -> if (makes[i].spot == 2) spin(P(s[0], s[1]), about, deg).let { doubleArrayOf(it.x, it.y) } else s }, tilt + deg, sides, faces, lines, seats)
    /** The same picture with every point free to move on its own. Only what [facts] are kept while shaking then holds it together. */
    fun loose(): Figure = points.fold(Figure()) { f, p -> f.free(p, this[p]) }.let { Figure(it.makes, it.spots, 0.0, sides, faces, lines.filter { l -> Path(l).two != null },
        (seats + rowSets.map { r -> r.first.toSet() } + sides.map { s -> points.filter { it == s.a || it == s.b || sits(it, s) }.toSet() } +
            faces.flatMap { f -> f.indices.map { i -> listOf(f[i], f[(i + 1) % f.size], f[(i + 2) % f.size]) }.filter { (a, v, b) -> a != b && sits(v, Side(a, b)) }.map { it.toSet() } }).filter { it.size > 2 }.distinct()) }
    private fun sits(p: String, s: Side) = gapToPiece(this[p], this[s.a], this[s.b]) < 1e-6 * size
    /** In one row on purpose: by the recipe, or since before the figure was let loose. */
    private fun inRow(a: String, b: String, c: String) = rowSets.any { (r, _) -> a in r && b in r && c in r } || seats.any { a in it && b in it && c in it } && abs(lean(a, b, c)) < 1e-6
    /** A shape without the points that merely stand along its sides. */
    private fun bends(f: List<String>) = f.filterIndexed { i, v -> val a = f[(i + f.size - 1) % f.size]; val b = f[(i + 1) % f.size]; !(inRow(a, v, b) && a != b && sits(v, Side(a, b))) }

    /** Clear to look at: nothing squashed, no two points nearly touching, no point sitting on a side by accident. 1 is as roomy as we ask, 2 the most it says; below about 0.5 it is hard to read. */
    fun room(): Double { val z = size; if (points.size < 2) return 2.0; if (z == 0.0) return 0.0; var m = 2.0; val ps = points
        for (i in ps.indices) for (j in 0 until i) m = min(m, (this[ps[i]] far this[ps[j]]) / z / 0.14)
        for (s in sides) { val a = this[s.a]; val b = this[s.b]; for (p in ps) if (p != s.a && p != s.b && !inRow(p, s.a, s.b)) m = min(m, gapToPiece(this[p], a, b) / z / 0.07) }
        for (f in faces.map(::bends)) if (f.size > 2) for (i in f.indices) { val c = angle(this[f[i]], this[f[(i + 1) % f.size]], this[f[(i + 2) % f.size]]); m = min(m, min(c, 180 - c) / 20) }
        return if (m.isNaN()) 0.0 else m }
    private val bulge: List<Int> by lazy(LazyThreadSafetyMode.NONE) { faces.map { f -> val p = bends(f).map { this[it] }; if (!simple(p)) 0 else if (convex(p)) 2 else 1 } }
    private fun alike(o: Figure) = faces.indices.all { bulge[it] <= o.bulge[it] }

    /** Another clean figure from the same recipe. [keep]: facts that must go on holding (within the free parts of the recipe). [sameOrder]: keep who is on which side of what. */
    fun shake(rng: Random, keep: List<Fact> = emptyList(), sameOrder: Boolean = false): Figure { val z = size.coerceAtLeast(1e-9); val free = makes.indices.filter { makes[it].spot == 2 }; if (makes.all { it.spot == 0 }) return this
        val mid = if (free.isEmpty()) P.O else centroid(free.map { P(spots[it][0], spots[it][1]) }); var best: Figure = this; var most = -1.0; var misses = 0; val ask = if (sameOrder) min(1.0, room() * 0.8) else 1.0; val last = if (keep.isEmpty()) 400 else 160
        for (n in 0 until last) { val wide = !sameOrder && n % 3 != 2 && n < last * 3 / 4; val by = if (sameOrder) 0.4 * 0.94.pow(n / 4) else 0.3 * 0.98.pow(n / 6)
            val s = spots.mapIndexed { i, s -> val m = makes[i]; when { m.spot == 0 -> s
                m.spot == 2 -> if (wide) (mid + P.polar(sqrt(rng.nextDouble()) * z * 0.75, rng.nextDouble() * 360)).let { doubleArrayOf(it.x, it.y) } else doubleArrayOf(s[0] + bell(rng) * z * by, s[1] + bell(rng) * z * by)
                thing(m.on[0]) is Circle -> doubleArrayOf(if (wide) rng.nextDouble() * 360 else s[0] + bell(rng) * 90 * by)
                m.loose -> doubleArrayOf(if (s[0] > 1) 1.15 + rng.nextDouble() else if (s[0] < 0) -0.15 - rng.nextDouble() else rng.nextDouble() * 2 - 0.5)
                else -> doubleArrayOf(if (wide) 0.15 + rng.nextDouble() * 0.7 else (s[0] + bell(rng) * by).coerceIn(0.1, 0.9)) } }
            var f = with(s); if (!f.ok) continue
            if (keep.isNotEmpty()) f = f.fit(keep, 25) ?: if (++misses > 30 && most < 0) return this else continue
            if (!alike(f) || squashed(f) || sameOrder && !sameLayout(f)) continue
            val r = f.room(); if (r > most) { most = r; best = f }; if (most >= ask * (if (n < last / 4) 1.0 else if (n < last / 2) 0.6 else 0.25)) return best }
        return best }
    private fun bell(rng: Random) = (rng.nextDouble() + rng.nextDouble() + rng.nextDouble() - 1.5) * 1.6

    /**
     * Three points that make a corner here lie in a row in [o]. A flat corner obeys almost anything ("both corners are equal": both are 0°), so such a picture shows nothing about this one.
     * Fitting facts about corners likes to end there, so [shake] never gives one.
     */
    fun squashed(o: Figure): Boolean { val ps = points
        for (i in ps.indices) for (j in 0 until i) for (k in 0 until j) if (abs(o.lean(ps[i], ps[j], ps[k])) < 1e-4 && abs(lean(ps[i], ps[j], ps[k])) > 1e-3) return true
        return false }

    /** The same order along every straight row and the same sides of every line: what a schoolbook proof reads from the picture without saying so. */
    fun sameLayout(o: Figure): Boolean { val ps = points; if (squashed(o)) return false
        for (r in rows()) if (InRow(r.row).off(o) >= 1) return false
        for (i in ps.indices) for (j in 0 until i) for (k in 0 until j) { val a = lean(ps[i], ps[j], ps[k]); val b = o.lean(ps[i], ps[j], ps[k]); if (a * b < 0 && abs(a) > 1e-6 && abs(b) > 1e-6) return false; if (abs(a) <= 1e-6) { // in a row now: the middle one must stay in the middle
            if (abs(b) <= 1e-6 && middle(ps[i], ps[j], ps[k]) != o.middle(ps[i], ps[j], ps[k])) return false } }
        return true }
    private fun lean(a: String, b: String, c: String): Double { val u = this[b] - this[a]; val v = this[c] - this[a]; val l = max(u.len * v.len, 1e-18); return (u cross v) / l }
    private fun middle(a: String, b: String, c: String) = if ((this[a] - this[b]) dot (this[c] - this[b]) < 0) b else if ((this[b] - this[a]) dot (this[c] - this[a]) < 0) a else c

    /** Nudges the free parts until every one of [facts] holds; null when it cannot get there from here. */
    fun fit(facts: List<Fact>, tries: Int = 40): Figure? { val z = size.coerceAtLeast(1e-9)
        val slots = makes.indices.flatMap { i -> (0 until makes[i].spot).map { i to it } }; if (slots.isEmpty()) return takeIf { facts.all { it.holds(this) } }
        val unit = slots.map { (i, _) -> if (makes[i].spot == 2) z else if (thing(makes[i].on[0]) is Circle) 57.3 else 1.0 }
        fun offs(f: Figure): DoubleArray? { if (!f.ok) return null; val all = facts.map { it.offs(f) }; val out = DoubleArray(all.sumOf { it.size }); var k = 0; for (a in all) for (v in a) { if (v.isNaN()) return null; out[k++] = v }; return out }
        fun moved(from: Figure, d: DoubleArray): Figure { val s = from.spots.map { it.copyOf() }; for (k in slots.indices) s[slots[k].first][slots[k].second] += d[k] * unit[k]; return with(s) }
        var now = this; var r = offs(now) ?: return null; fun far(a: DoubleArray) = a.sumOf { it * it }
        for (step in 0 until tries) { val worst = r.maxOfOrNull { abs(it) } ?: 0.0; if (worst < 1e-12 || step > 12 && worst > 0.02) break; val m = r.size; val n = slots.size
            val h = 1e-7; val j = Array(n) { k -> val d = DoubleArray(n); d[k] = h; val e = offs(moved(now, d)) ?: return null; DoubleArray(m) { (e[it] - r[it]) / h } }
            val a = Array(m) { p -> DoubleArray(m) { q -> var s = if (p == q) 1e-10 else 0.0; for (k in 0 until n) s += j[k][p] * j[k][q]; s } }
            val y = solve(a, r) ?: return null; val d = DoubleArray(n) { k -> var s = 0.0; for (p in 0 until m) s -= j[k][p] * y[p]; s }; val big = d.maxOf { abs(it) }; var by = if (big > 0.4) 0.4 / big else 1.0
            val was = far(r); var done = false
            for (half in 0 until 7) { val f = moved(now, DoubleArray(n) { d[it] * by }); val e = offs(f); if (e != null && far(e) < was) { now = f; r = e; done = true; break }; by /= 2 }
            if (!done || far(r) > was * 0.99 && far(r) > 1e-12) break }
        return now.takeIf { f -> facts.all { it.holds(f, 1e-8) } } }
    private fun solve(a: Array<DoubleArray>, r: DoubleArray): DoubleArray? { val n = r.size; val b = r.copyOf()
        for (c in 0 until n) { var p = c; for (i in c + 1 until n) if (abs(a[i][c]) > abs(a[p][c])) p = i; if (abs(a[p][c]) < 1e-14) return null
            val t = a[p]; a[p] = a[c]; a[c] = t; val u = b[p]; b[p] = b[c]; b[c] = u
            for (i in c + 1 until n) { val k = a[i][c] / a[c][c]; if (k != 0.0) { for (j in c until n) a[i][j] -= k * a[c][j]; b[i] -= k * b[c] } } }
        for (c in n - 1 downTo 0) { for (j in c + 1 until n) b[c] -= a[c][j] * b[j]; b[c] /= a[c][c] }; return b }

    // ---- Always, sometimes, never ----
    /** A figure from the same recipe with free points on round places, for pictures that are easy to read. Null when this throw is not clean. */
    private fun plain(rng: Random): Figure? { val z = size; val u = 10.0.pow(kotlin.math.floor(kotlin.math.log10(z / 6))).let { p -> listOf(1.0, 2.0, 5.0, 10.0).last { it * p <= z / 5 } * p }
        val f = with(spots.mapIndexed { i, s -> val m = makes[i]; when { m.spot == 0 -> s; m.spot == 2 -> doubleArrayOf(rng.nextInt(0, 9) * u, rng.nextInt(0, 9) * u); thing(m.on[0]) is Circle -> doubleArrayOf(rng.nextInt(0, 24) * 15.0)
            else -> doubleArrayOf((if (s[0] > 1) 1 + PLACES[rng.nextInt(PLACES.size)] else if (s[0] < 0) -PLACES[rng.nextInt(PLACES.size)] else PLACES[rng.nextInt(PLACES.size)])) } })
        return f.takeIf { it.ok && it.room() >= 0.8 && alike(it) } }
    /** How good a picture this is of [claim] being untrue: plain to see, roomy, standing on a level side. */
    internal fun shows(claim: Fact, slack: Double): Double { val o = claim.off(this); if (o <= slack) return -1.0; return min(o, 0.35) / 0.35 * 3 + min(room(), 1.6) + if (sides.any { abs(this[it.a].y - this[it.b].y) < 1e-9 }) 0.7 else 0.0 }
    /** Shakes the figure hundreds of times to see whether [claim] always, sometimes or never holds. It also looks for special positions where it holds by nudging the figure towards them.
     * Always and Sometimes come with pictures or hundreds of tries behind them; Never means no position was found in 150 searches. Slow: keep it off the main thread. */
    fun verdict(claim: Fact, rng: Random): Verdict { var yes: Figure? = null; var no: Figure? = null; var best = -1.0; var ideal = -1.0; var fails = 0; val slack = 1e-6
        fun see(f: Figure) { if (claim.holds(f, slack)) { val r = min(f.room(), 1.6) + if (f.sides.any { abs(f[it.a].y - f[it.b].y) < 1e-9 }) 0.7 else 0.0; if (r > ideal) { ideal = r; yes = f } } else if (claim.off(f).isFinite()) { fails++; val s = f.shows(claim, slack); if (s > best) { best = s; no = f } } }
        repeat(250) { plain(rng)?.let(::see) }
        repeat(if (fails == 0) 300 else 40) { shake(rng).let { f -> if (no == null || claim.holds(f, slack) && yes == null) see(f) } }
        if (no == null) see(this)
        val bad = no ?: return if (yes == null) Verdict.Never(this) else Verdict.Always // true in no picture, and not even a claim in some: "AA ∥ BC"
        if (yes == null) for (n in 0 until 150) { val f = (if (n == 0) this else shake(rng)).fit(listOf(claim)) ?: continue; if (f.ok && alike(f) && f.room() > 0.4 && claim.holds(f, slack)) { see(f); if (ideal > 1) break } }
        return yes?.let { Verdict.Sometimes(it, bad) } ?: Verdict.Never(bad) }

    override fun toString() = points.joinToString { "$it(${neat(this[it].x)}, ${neat(this[it].y)})" }
    companion object { private val PLACES = doubleArrayOf(0.25, 1 / 3.0, 0.4, 0.5, 0.6, 2 / 3.0, 0.75)
        /** Points standing free, joined up in the order given: Figure.of("ABC", P(0, 0), P(4, 0), P(1, 3)). */
        fun of(names: String, vararg ps: P) = letters(names).zip(ps.toList()).fold(Figure()) { f, (n, p) -> f.free(n, p) }.let { if (ps.size > 2) it.face(names) else if (ps.size == 2) it.join(names) else it } }
}
