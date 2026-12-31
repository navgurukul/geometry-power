package org.navgurukul.geometry.core.geo

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

/** What a finger drew. */
sealed interface Drawn {
    /** From 0 (a guess) to 1 (no doubt). */
    val sure: Double
    /** Whether the drawing comes back to where it began. A small gap or a small overshoot still counts as closed. */
    val closed: Boolean
    /** The clean outline to draw instead of the ink, in drawing order. When [closed], the first point is not repeated. */
    fun tidy(): List<P>

    data class Dot(val at: P, override val sure: Double = 1.0) : Drawn { override val closed get() = false; override fun tidy() = listOf(at) }
    /** A straight line from [a] to [b], in the direction drawn. */
    data class Line(val a: P, val b: P, override val sure: Double) : Drawn { override val closed get() = false; override fun tidy() = listOf(a, b); val len get() = a far b }
    /** Part of [circle], starting at angle [from] and turning by [sweep] degrees (anticlockwise above 0). */
    data class Arc(val circle: Circle, val from: Double, val sweep: Double, override val sure: Double) : Drawn {
        override val closed get() = false; override fun tidy() = (abs(sweep) / 5).toInt().coerceAtLeast(6).let { n -> List(n + 1) { circle.at(from + sweep * it / n) } } }
    /** A whole circle. [oval] is its short width over its long one: 1 for a perfect circle, about 0.9 for a good one by hand. */
    data class Round(val circle: Circle, val oval: Double, override val sure: Double) : Drawn { override val closed get() = true; override fun tidy() = List(72) { circle.at(it * 5.0) } }
    /** Straight sides with corners [ps]. When open, the first and last points are its two ends: an angle has three points. */
    data class Poly(val ps: List<P>, override val closed: Boolean, override val sure: Double) : Drawn { override fun tidy() = ps
        /** Corners where two sides meet: all of them when closed, without the ends when open. */
        val bends get() = if (closed) ps else ps.drop(1).dropLast(1) }
    /** Nothing we can name. */
    data class Scribble(val ink: List<P>, override val sure: Double) : Drawn { override val closed get() = false; override fun tidy() = ink }
}

/**
 * Reads one figure drawn with a finger, in one stroke or several, from any start and in any direction. Corners are where the straight sides would meet,
 * so rounded corners and overshoots are mended. [shut]: how big a gap still counts as closed, as a share of the figure's size. [tap]: ink smaller than this is a dot.
 */
fun read(strokes: List<List<P>>, shut: Double = 0.12, tap: Double = 0.0): Drawn = reads(strokes, shut, tap).first()

/** Every way to see the drawing, the likeliest first. Handy when a task expects one sort: `reads(ink).firstOrNull { it is Drawn.Poly }`. */
fun reads(strokes: List<List<P>>, shut: Double = 0.12, tap: Double = 0.0): List<Drawn> {
    val ink = Ink(strokes, tap); ink.dot?.let { return listOf(it) }
    val paths = ink.join(0.2, shut); val all = paths.sumOf { long(it) }
    return guesses(paths[0], ink.size, shut, (long(paths[0]) / all).pow(2)) }

/** Several separate figures on one sheet, such as two crossing lines, biggest first. Strokes are joined only where their ends meet. */
fun readEach(strokes: List<List<P>>, shut: Double = 0.12, tap: Double = 0.0): List<Drawn> { val ink = Ink(strokes, tap); ink.dot?.let { return listOf(it) }
    return ink.join(0.1, shut).map { p -> guesses(p, reach(p), shut, 1.0).first() } }

private fun long(ps: List<P>) = (1 until ps.size).sumOf { ps[it - 1] far ps[it] }
/** The slanted size of the box around the points. */
private fun reach(ps: List<P>) = if (ps.isEmpty()) 0.0 else hypot(ps.maxOf { it.x } - ps.minOf { it.x }, ps.maxOf { it.y } - ps.minOf { it.y })
/** [n] points spread evenly along the path. A [loop] is walked back to its start, which is not repeated. */
private fun even(ps: List<P>, n: Int, loop: Boolean = false): List<P> { val q = if (loop) ps + ps[0] else ps; val step = long(q) / (if (loop) n else n - 1); val out = ArrayList<P>(n); out += q[0]; var i = 1; var at = q[0]; var need = step
    while (out.size < n) { if (i >= q.size) { out += q.last(); continue }; val d = at far q[i]; if (d >= need && d > 0) { at = along(at, q[i], need / d); out += at; need = step } else { need -= d; at = q[i]; i++ } }
    return out }

private class Ink(strokes: List<List<P>>, tap: Double) {
    private val raw = strokes.map { s -> s.filter { it.x.isFinite() && it.y.isFinite() } }.filter { it.isNotEmpty() }
    val size = reach(raw.flatten())
    val dot: Drawn? = if (raw.isEmpty()) Drawn.Scribble(emptyList(), 1.0) else if (size <= tap || size == 0.0) Drawn.Dot(centroid(raw.flatten())) else if (raw.all { long(it) == 0.0 }) Drawn.Scribble(raw.flatten(), 1.0) else null
    /** Even points about 1/120 of the drawing apart, without stray touches. */
    private val lines = if (dot != null) emptyList() else raw.map { it to long(it) }.let { all -> val most = all.maxOf { it.second }; all.filter { it.second > 0.06 * size || it.second == most } }.sortedByDescending { it.second }.map { (s, l) -> even(s, (l / size * 120).toInt().coerceIn(8, 1200)) }

    /** Strokes joined end to end where their ends come within [near] of each other: the path with the most ink first. */
    fun join(near: Double, shut: Double): List<List<P>> { val left = lines.toMutableList(); val out = ArrayList<List<P>>()
        while (left.isNotEmpty()) { var path = left.removeAt(0)
            while (left.isNotEmpty()) { if (shutAt(path, size, shut) != null) break
                val (_, joined, used) = left.flatMap { t -> listOf(path, path.reversed()).flatMap { p -> listOf(t, t.reversed()).map { u -> val k = knot(p, u); Triple(if (p[k.i] far u[k.j] > near * size) 1e99 else k.cost, p.subList(0, k.i + 1) + u.subList(k.j, u.size), t) } } }.minBy { it.first }.takeIf { it.first < 1e99 } ?: break
                path = joined; left.remove(used) }
            out += path }
        return out.sortedByDescending { long(it) } }
}

/** Where the tail of one path best meets the head of the next: crossing tails are cut back to the crossing. */
private class Knot(val i: Int, val j: Int, val cost: Double)
private fun knot(a: List<P>, b: List<P>): Knot { val sa = long(a) / (a.size - 1); val sb = long(b) / (b.size - 1); var best = Knot(a.size - 1, 0, 1e99)
    for (i in (a.size * 4 / 5).coerceAtMost(a.size - 1) until a.size) for (j in 0..b.size / 5) { val c = (a[i] far b[j]) + 0.3 * ((a.size - 1 - i) * sa + j * sb); if (c < best.cost) best = Knot(i, j, c) }
    return best }
/** The path without its loose ends if it comes back to its start, else null. */
private fun shutAt(p: List<P>, size: Double, shut: Double): List<P>? { val k = knot(p, p); return if ((p[k.i] far p[k.j]) <= shut * size && long(p) > 1.2 * reach(p) && k.i - k.j > 8) p.subList(k.j, k.i + 1) else null }

private const val N = 72
/** A straight line through points: its middle, its direction, and the sum of squared distances from it. */
private class Fit(val c: P, val d: P, val off: Double)
/** Sums that give the best line through any run of points at once. */
private class Sums(ps: List<P>) { private val o = centroid(ps); private val s = Array(5) { DoubleArray(ps.size + 1) }
    init { ps.forEachIndexed { i, q -> val p = q - o; val v = doubleArrayOf(p.x, p.y, p.x * p.x, p.x * p.y, p.y * p.y); for (k in 0..4) s[k][i + 1] = s[k][i] + v[k] } }
    private fun mean(k: Int, i: Int, j: Int) = (s[k][j + 1] - s[k][i]) / (j - i + 1)
    /** Sum of squared distances of points i to j from their best line. */
    fun off(i: Int, j: Int): Double { val x = mean(0, i, j); val y = mean(1, i, j); val a = mean(2, i, j) - x * x; val b = mean(3, i, j) - x * y; val c = mean(4, i, j) - y * y; return (((a + c) - sqrt((a - c) * (a - c) + 4 * b * b)) / 2 * (j - i + 1)).coerceAtLeast(0.0) }
    fun fit(i: Int, j: Int): Fit { val x = mean(0, i, j); val y = mean(1, i, j); val a = mean(2, i, j) - x * x; val b = mean(3, i, j) - x * y; val c = mean(4, i, j) - y * y
        val big = (a + c + sqrt((a - c) * (a - c) + 4 * b * b)) / 2; val d = if (abs(b) < 1e-300) (if (a >= c) P(1, 0) else P(0, 1)) else if (a >= c) P(big - c, b).unit else P(b, big - a).unit
        return Fit(P(x, y) + o, d, off(i, j)) } }

/** One way to see the ink: how far off it is on average (as a share of the size), how many numbers it needs, how much of the turning sits in its corners, its length. */
private class Guess(val e: Double, val numbers: Double, val length: Double, val corners: Double?, val make: (Double) -> Drawn)

private fun guesses(path: List<P>, size: Double, shut: Double, share: Double): List<Drawn> {
    val loop = shutAt(path, size, shut); val ps = even(loop ?: path, N, loop != null); val length = long(loop ?: path) + if (loop != null) loop.last() far loop[0] else 0.0
    val list = ArrayList<Guess>(); val whole = Sums(ps).fit(0, N - 1)
    whole.let { f -> val t = path.map { (it - f.c) dot f.d }; val (lo, hi) = t.min() to t.max(); val ahead = t.indexOf(lo) < t.indexOf(hi); val a = f.c + f.d * lo; val b = f.c + f.d * hi
        list += Guess(sqrt(f.off / N) / size, 4.0, 0.0, null) { Drawn.Line(if (ahead) a else b, if (ahead) b else a, it) } }
    if (loop != null) oval(ps, size)?.let { list += it } else arc(ps, size)?.let { list += it }
    list += polygons(ps, size, loop != null)
    // Shorter descriptions win unless a longer one fits clearly better; sharp corners speak for sides, even bending for circles.
    val bent = list.filter { it.corners != null }.minByOrNull { score(it) }?.corners ?: 0.0
    val ranked = list.map { v -> v to score(v) + if (v.corners == null && v.length > 0) 40 * bent * bent else 0.0 }.sortedBy { it.second }
    val out = ranked.mapIndexed { i, (v, s) -> val other = if (i == 0) ranked.getOrNull(1)?.second else ranked[0].second
        val much = if (v.length == 0.0) 1.0 else (length / v.length).let { r -> if (v.corners == null && loop != null) r - Math.round(r).coerceAtLeast(1) + 1 else r }.let { r -> if (r in 0.75..1.35) 1.0 else 0.3 }
        v.make(share * much / (1 + (v.e / 0.035).pow(4)) * if (other == null) 1.0 else 1 / (1 + exp((s - other) / 8))) }.sortedByDescending { it.sure }
    return if (out[0].sure < 0.3) listOf<Drawn>(Drawn.Scribble(path, 1 - out[0].sure)) + out else out }
private fun score(v: Guess) = 30 * ln(v.e * v.e + 0.006 * 0.006) + 3.4 * v.numbers + if (v.corners == null) 0.0 else 40 * (1 - v.corners).pow(2)

/** A circle or oval round the area the ink closes in. */
private fun oval(ps: List<P>, size: Double): Guess? { val o = centroid(ps); val q = ps.map { it - o }; var a = 0.0; var c = P.O; var xx = 0.0; var xy = 0.0; var yy = 0.0
    for (i in q.indices) { val u = q[i]; val v = q[(i + 1) % q.size]; val k = u cross v; a += k / 2; c += (u + v) * (k / 6); xx += k * (u.x * u.x + u.x * v.x + v.x * v.x) / 12; yy += k * (u.y * u.y + u.y * v.y + v.y * v.y) / 12; xy += k * (2 * u.x * u.y + u.x * v.y + v.x * u.y + 2 * v.x * v.y) / 24 }
    if (abs(a) < 0.03 * size * size) return null; c /= a; xx = xx / a - c.x * c.x; yy = yy / a - c.y * c.y; xy = xy / a - c.x * c.y
    val h = hypot((xx - yy) / 2, xy); val big = (xx + yy) / 2 + h; val low = (xx + yy) / 2 - h; if (low <= 0) return null
    val det = xx * yy - xy * xy; val r = sqrt(sqrt(det)) * 2 // an oval's spread along each axis is a quarter of that half-width squared
    val e = sqrt(q.sumOf { p -> val d = p - c; (sqrt((yy * d.x * d.x - 2 * xy * d.x * d.y + xx * d.y * d.y) / det) / 2 - 1).let { it * it } } / q.size) * r / size
    val squash = sqrt(low / big); return Guess(e, 5.0, 2 * PI * r, null) { Drawn.Round(Circle(c + o, q.sumOf { (it - c).len } / q.size), squash, it * (squash / 0.75).coerceAtMost(1.0)) } }

/** Part of a circle, by Taubin's method, which does not shrink short arcs. */
private fun arc(ps: List<P>, size: Double): Guess? { val o = centroid(ps); val q = ps.map { (it - o) / size }; val n = q.size; fun mean(f: (P) -> Double) = q.sumOf(f) / n
    val xx = mean { it.x * it.x }; val yy = mean { it.y * it.y }; val xy = mean { it.x * it.y }; val xz = mean { it.x * (it dot it) }; val yz = mean { it.y * (it dot it) }; val zz = mean { (it dot it).pow(2) }
    val z = xx + yy; val cov = xx * yy - xy * xy; val a3 = 4 * z; val a2 = -3 * z * z - zz; val a1 = zz * z + 4 * cov * z - xz * xz - yz * yz - z * z * z; val a0 = xz * xz * yy + yz * yz * xx - zz * cov - 2 * xz * yz * xy + z * z * cov
    var x = 0.0; var y = 1e20; for (i in 0 until 30) { val was = y; y = a0 + x * (a1 + x * (a2 + x * a3)); if (abs(y) > abs(was)) { x = 0.0; break }; val next = x - y / (a1 + x * (2 * a2 + x * 3 * a3)); if (!next.isFinite()) break; if (abs(next - x) < 1e-14) { x = next; break }; x = next }
    val det = x * x - x * z + cov; if (abs(det) < 1e-12) return null
    val c = P((xz * (yy - x) - yz * xy) / det / 2, (yz * (xx - x) - xz * xy) / det / 2); val r = sqrt((c dot c) + z); if (!r.isFinite() || r > 5) return null
    val sweep = (1 until n).sumOf { i -> ((q[i] - c).dir - (q[i - 1] - c).dir).let { if (it > 180) it - 360 else if (it < -180) it + 360 else it } }; if (abs(sweep) < 30) return null; val whole = Circle(c * size + o, r * size)
    return Guess(sqrt(mean { ((it far c) - r).pow(2) }), 5.0, r * size * abs(sweep) * PI / 180, null) { if (abs(sweep) > 350) Drawn.Round(whole, 1.0, it) else Drawn.Arc(whole, (q[0] - c).dir, sweep, it) } }

private fun uncrossed(q: List<P>) = (1 until q.size).none { i -> (i + 2 until q.size).any { j -> meetPieces(q[i - 1], q[i], q[j - 1], q[j]) != null } }

/** The best outline with each number of straight sides, found by trying every place for the corners (dynamic programming). */
private fun polygons(ps: List<P>, size: Double, loop: Boolean): List<Guess> {
    val two = if (loop) ps + ps else ps; val sums = Sums(two); val out = ArrayList<Guess>()
    fun dir(i: Int, j: Int) = if (loop) two[j.mod(N)] - two[i.mod(N)] else two[j.coerceIn(0, N - 1)] - two[i.coerceIn(0, N - 1)]
    fun bend(a: P, b: P) = abs(((b.dir - a.dir) + 540).mod(360.0) - 180)
    // A closed outline may start anywhere: begin at its sharpest places.
    val starts = if (!loop) listOf(0) else { val sharp = List(N) { bend(dir(it - 5, it - 1), dir(it + 1, it + 5)) }; val s = ArrayList<Int>(); for (i in (0 until N).sortedByDescending { sharp[it] }) if (s.size < 4 && s.all { minOf((it - i).mod(N), (i - it).mod(N)) > 5 }) s += i; s }
    val last = if (loop) N else N - 1; val best = HashMap<Int, Pair<Double, List<Int>>>()
    for (s in starts) { val cost = Array(last + 1) { i -> DoubleArray(last + 1) { j -> if (j - i < 4) 1e99 else sums.off(s + i, s + j) } }
        var f = DoubleArray(last + 1) { cost[0][it] }; val from = ArrayList<IntArray>()
        for (k in 1..(if (loop) 8 else 6)) { if (k > 1) { val g = DoubleArray(last + 1) { 1e99 }; val w = IntArray(last + 1); for (t in 4..last) for (u in 4..t - 4) { val c = f[u] + cost[u][t]; if (c < g[t]) { g[t] = c; w[t] = u } }; from += w; f = g }
            if (f[last] < (best[k]?.first ?: 1e90)) { val b = ArrayList<Int>(); var t = last; for (w in from.reversed()) { t = w[t]; b += s + t }; best[k] = f[last] to (listOf(s) + b.reversed()) } } }
    for ((k, found) in best) { if (k < (if (loop) 3 else 2)) continue
        val b = found.second; fun end(i: Int) = if (i + 1 < k) b[i + 1] else b[0] + last
        // Straight lines through the middle of each side; where neighbours meet is the corner the hand meant.
        fun run(i: Int): IntRange { val m = maxOf(1, (end(i) - b[i]) / 5); return (b[i] + m).coerceAtMost(end(i) - 2)..maxOf(end(i) - m, b[i] + 2) }
        val sides = List(k) { sums.fit(run(it).first, run(it).last) }
        fun corner(i: Int) = two[b[i].mod(two.size)].let { p -> val u = sides[(i + k - 1) % k]; val v = sides[i]; meet(u.c, u.c + u.d, v.c, v.c + v.d)?.takeIf { it far p < 0.12 * size } ?: p }
        val q = if (loop) List(k) { corner(it) } else listOf(foot(ps[0], sides[0].c, sides[0].c + sides[0].d)) + List(k - 1) { corner(it + 1) } + foot(ps.last(), sides[k - 1].c, sides[k - 1].c + sides[k - 1].d)
        val c = if (loop) (q.takeIf { simple(it) } ?: continue).let { corners(it) } else (1 until k).map { angle(q[it - 1], q[it], q[it + 1]) }
        if (c.any { abs(180 - it) < 20 || it < 7 || it > 353 } || (1 until q.size).any { (q[it - 1] far q[it]) < 0.06 * size } || loop && (q.last() far q[0]) < 0.06 * size) continue
        val w = List(k) { minOf(5, (end(it) - b[it]) / 2) }
        val sharp = (if (loop) 0 until k else 1 until k).sumOf { val before = w[(it + k - 1) % k]; bend(dir(b[it] - before, b[it] - 1), dir(b[it] + 1, b[it] + w[it])) }
        val soft = (0 until k).sumOf { bend(dir(b[it] + 1, b[it] + w[it]), dir(end(it) - w[it], end(it) - 1)) }
        val even = k * 6.0 / N // the share that corners would hold on a circle
        val shallow = c.sumOf { ((abs(180 - it) - 20) / 20).coerceIn(0.0, 1.0).let { t -> 1 - t } } // corners that hardly turn need a better reason
        val held = ((sharp / (sharp + soft + 1e-9) - even) / (1 - even)).coerceIn(0.0, 1.0)
        // Fingers round their corners off. Where every corner is passed close by, ink near corners counts for less than ink along the sides.
        val cut = q.indices.filter { loop || it in 1 until k }.maxOfOrNull { i -> ps.minOf { it far q[i] } / minOf(q[i] far q[(i + 1) % q.size], q[i] far q[(i + q.size - 1) % q.size]) } ?: 0.0
        val whole = ps.sumOf { p -> (0 until k).minOf { gapToPiece(p, q[it], q[(it + 1) % q.size]) }.pow(2) } / N; val along = sides.sumOf { it.off } / (0 until k).sumOf { run(it).last - run(it).first - 1 }
        val full = maxOf(0.2, (cut - 0.135) / 0.025, (0.6 - held) / 0.3).coerceAtMost(1.0)
        out += Guess(sqrt(full * whole + (1 - full) * along) / size, 2.0 * (if (loop) k else k + 1) + 4 * shallow + maxOf(0, k - 4), if (loop) perimeter(q) else long(q), held) { Drawn.Poly(q, loop, if (loop || uncrossed(q)) it else it * 0.4) } }
    return out }
