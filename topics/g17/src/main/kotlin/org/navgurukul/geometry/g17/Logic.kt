package org.navgurukul.geometry.g17

import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.along
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.around
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.geo.signedArea
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.geo.Span
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// What settles a triangle, how a frame with loose parts moves, and roofs of triangles that share poles. No Compose here.

/** The wrong ideas this topic knows, by their permanent ids. */
internal object Bug {
    const val ANY = "any-three"; const val LOOSE = "loose-angle"; const val CORNERS = "three-angles"; const val SIX = "all-six"
    const val PLACE = "same-place"; const val COUNT = "count-matches"; const val MIRROR = "mirror-differs"; const val FOUR = "four-sides-too"
    val ALL = listOf(ANY, LOOSE, CORNERS, SIX, PLACE, COUNT, MIRROR, FOUR)
}

/** The six parts of a triangle ABC: three poles, then three corners. Pole BC faces corner A, and so on round. */
internal enum class Part { BC, CA, AB, A, B, C;
    val pole get() = ordinal < 3
    /** 0, 1 or 2: the corner it is, or the corner it faces. */
    val i get() = ordinal % 3
    val faces get() = entries[(ordinal + 3) % 6]
    /** With the letters of this triangle: "PQ" or "∠P". */
    fun say(names: String = "ABC") = if (pole) "${names[(i + 1) % 3]}${names[(i + 2) % 3]}" else "∠${names[i]}"
    companion object { fun poleOf(i: Int, j: Int) = entries[3 - i - j]; fun corner(i: Int) = entries[3 + i] }
}

/** 7, 7.5: whole numbers bare, others with one figure. */
internal fun num(v: Double): String { val t = round(v * 10) / 10; return if (abs(t - round(t)) < 1e-9) "${round(t).toLong()}" else "$t" }

/** A triangle by its three sides: a faces corner A. Its corners stand anticlockwise in [ps]. */
internal class Tri(val a: Double, val b: Double, val c: Double) {
    private val size = doubleArrayOf(a, b, c, face(a, b, c), face(b, c, a), face(c, a, b))
    operator fun get(p: Part) = size[p.ordinal]
    val ps by lazy { listOf(P.O, P(c, 0.0), P.polar(b, size[3])) }
    val real get() = a + b > c + 1e-9 && b + c > a + 1e-9 && c + a > b + 1e-9
    fun same(o: Tri, by: Double = 1e-6) = abs(a - o.a) <= by && abs(b - o.b) <= by && abs(c - o.c) <= by
    fun show(p: Part) = if (p.pole) num(this[p]) else "${round(this[p]).toInt()}°"
    /** The same triangle with its corners named in another order: corner i here is corner [o]\[i] there. */
    fun named(o: List<Int>) = Tri(size[o[0]], size[o[1]], size[o[2]])
    override fun toString() = "${num(a)}, ${num(b)}, ${num(c)}"
    companion object { private fun face(p: Double, q: Double, r: Double) = acos(((q * q + r * r - p * p) / (2 * q * r)).coerceIn(-1.0, 1.0)) * 180 / PI
        fun of(ps: List<P>) = Tri(ps[1] far ps[2], ps[2] far ps[0], ps[0] far ps[1]) }
}

internal enum class Count(val say: String) { ONE("one"), TWO("two"), ENDLESS("endless") }
internal fun sine(deg: Double) = sin(deg * PI / 180)
internal fun cosine(deg: Double) = cos(deg * PI / 180)

/** Whether so many parts leave only a few frames, one or two, and not endlessly many. Two corners already give the third. */
internal fun stiff(s: Collection<Part>): Boolean { val poles = s.count { it.pole }; return poles > 0 && poles + min(s.size - poles, 2) >= 3 }
/** How many different frames keep the tight parts of [t]. A frame turned over counts as the same one. */
internal fun builds(t: Tri, s: Collection<Part>): Count {
    if (!stiff(s)) return Count.ENDLESS
    val k = s.filter { !it.pole }.singleOrNull() ?: return Count.ONE; val poles = s.filter { it.pole }
    if (poles.size != 2 || poles.none { it.i == k.i }) return Count.ONE
    val p = t[k.faces]; val q = t[poles.first { it.i != k.i }]
    return if (p >= q - 1e-9 || abs(p - q * sine(t[k])) < 1e-9) Count.ONE else Count.TWO }

/** Every triangle with these sizes, for parts that are [stiff]. None when they cannot all be true together. */
internal fun solve(known: Map<Part, Double>): List<Tri> { val poles = known.keys.filter { it.pole }; val corners = known.keys.filter { !it.pole }
    fun of(m: Map<Int, Double>) = Tri(m.getValue(0), m.getValue(1), m.getValue(2))
    val out = when {
        poles.size == 3 -> listOf(of(poles.associate { it.i to known.getValue(it) }))
        poles.size == 2 && corners.isNotEmpty() -> { val rest = 3 - poles[0].i - poles[1].i; val between = corners.firstOrNull { it.i == rest }; val x = known.getValue(poles[0]); val y = known.getValue(poles[1])
            if (between != null) listOf(of(mapOf(poles[0].i to x, poles[1].i to y, rest to sqrt(max(0.0, x * x + y * y - 2 * x * y * cosine(known.getValue(between)))))))
            else { val k = corners[0]; val p = known.getValue(k.faces); val other = poles.first { it != k.faces }; val q = known.getValue(other); val m = q * cosine(known.getValue(k)); val h = p * p - q * q + m * m
                (if (h < -1e-9) emptyList() else if (h < 1e-9) listOf(m) else sqrt(h).let { listOf(m + it, m - it) }).filter { it > 1e-6 }.map { of(mapOf(k.i to p, other.i to q, rest to it)) } } }
        poles.size == 1 && corners.size >= 2 -> { val deg = DoubleArray(3) { i -> known[Part.corner(i)] ?: -1.0 }; val gap = deg.indexOfFirst { it < 0 }; if (gap >= 0) deg[gap] = 180 - deg.filter { it >= 0 }.sum()
            if (deg.any { it <= 1e-6 }) emptyList() else { val k = known.getValue(poles[0]) / sine(deg[poles[0].i]); listOf(Tri(k * sine(deg[0]), k * sine(deg[1]), k * sine(deg[2]))) } }
        else -> error("not enough parts: $known") }
    return out.filter { t -> t.real && known.all { (p, v) -> abs(t[p] - v) <= (if (p.pole) 1e-6 * max(1.0, v) else 1e-4) } } }

/** The other frame that keeps two poles and the corner facing one of them. */
internal fun twin(t: Tri, s: Collection<Part>): Tri = solve(s.associateWith { t[it] }).first { !it.same(t) }

/** A triangle with the sizes in [known], its other parts unlike those of [like] and easy to see as different; null when some tries find none. */
internal fun extend(known: Map<Part, Double>, like: Tri, rng: Random, tries: Int = 300, far: Double = 1.2): Tri? { repeat(tries) { n ->
        val k = LinkedHashMap(known); for (p in Part.entries.shuffled(rng)) { if (stiff(k.keys)) break; if (p in k || !p.pole && k.keys.count { !it.pole } >= 2) continue; k[p] = like[p] * (0.6 + 0.85 * rng.nextDouble()) }
        if (!stiff(k.keys)) return@repeat
        val easy = n < tries * 2 / 3
        solve(k).filter { t -> !t.same(like, if (easy) far else 0.7) && Part.entries.all { p -> if (p.pole) t[p] in 2.2..(if (easy) 10.5 else 12.5) else t[p] in (if (easy) 18.0 else 11.0)..(if (easy) 140.0 else 155.0) } }.randomOrNull(rng)?.let { return it } }
    return null }
/** What people far away might put up from the tight parts of [t]: another frame whenever there is one. */
internal fun returned(t: Tri, s: Set<Part>, rng: Random): Tri = when (builds(t, s)) { Count.ONE -> t; Count.TWO -> twin(t, s); Count.ENDLESS -> extend(s.associateWith { t[it] }, t, rng) ?: t.let { val k = if (it.c > 6) 0.7 else 1.3; Tri(it.a * k, it.b * k, it.c * k) } }

/** Every choice of [n] things from this list. */
internal fun <T> List<T>.choose(n: Int): List<List<T>> = if (n == 0) listOf(emptyList()) else if (size < n) emptyList() else drop(1).choose(n - 1).map { listOf(first()) + it } + drop(1).choose(n)
internal val THREES: List<Set<Part>> by lazy { Part.entries.choose(3).map { it.toSet() } }
/** The usual short name of three tight parts, with the side or corner between the others in the middle. "SSA" when the corner faces one of the two poles. */
internal fun nameOf(s: Set<Part>): String { val poles = s.filter { it.pole }; val corners = s.filter { !it.pole }
    return when (poles.size) { 3 -> "SSS"; 0 -> "AAA"; 2 -> if (poles.none { it.i == corners[0].i }) "SAS" else "SSA"; else -> if (corners.none { it.i == poles[0].i }) "ASA" else "AAS" } }

/** Triangles with whole sides, no two sides or corners easily confused, whose rounded corners make 180°. */
internal object Nice {
    private fun ok(a: Int, b: Int, c: Int): Boolean { val s = listOf(a, b, c).sorted(); if (s[0] + s[1] <= s[2] || s[1] < 1.12 * s[0] || s[2] < 1.12 * s[1]) return false; val t = Tri(a.toDouble(), b.toDouble(), c.toDouble()); val k = List(3) { t[Part.corner(it)] }
        return k.all { it in 25.0..125.0 && (abs(it - 90) < 1e-9 || abs(it - 90) > 6) } && k.sumOf { round(it).toInt() } == 180 && k.sorted().let { (x, y, z) -> y - x > 7 && z - y > 7 } }
    private fun all(r: IntRange) = r.flatMap { a -> r.flatMap { b -> r.filter { ok(a, b, it) }.map { Tri(a.toDouble(), b.toDouble(), it.toDouble()) } } }
    /** Sides 4 to 12: for problems. */ val wide by lazy { all(4..12) }
    /** Sides 4 to 9: for frames that must fit a small field, and for roofs. */ val small by lazy { all(4..9) }
    /** Whether the two frames of a "two" are both of a sensible size and look different. */
    fun fair(t: Tri, s: Set<Part>) = builds(t, s) != Count.TWO || twin(t, s).let { u -> Part.entries.filter { it.pole }.all { u[it] >= 1.9 && (abs(u[it] - t[it]) < 1e-6 || abs(u[it] - t[it]) >= max(1.0, 0.18 * t[it])) } }
    /** Frames for the fair: AB and BC with corner A fit twice, and both ways are easy to tell apart. */
    val frames by lazy { small.filter { t -> val s = setOf(Part.AB, Part.BC, Part.A); builds(t, s) == Count.TWO && THREES.all { fair(t, it) } && t.c in 6.0..9.0 } }
}

// ------------------------------------------------------------------------------------------------ a frame that can be pulled

/** Where a pulled corner may go while the tight parts keep their sizes. */
internal sealed class Road { data object Free : Road(); data object Stiff : Road(); class Ring(val c: P, val r: Double) : Road(); class Ray(val from: P, val dir: P) : Road(); class Arc(val on: Circle, val a: P, val b: P) : Road(); class Swell(val from: P) : Road() }
/** [stop]: something ran to its end, a pole as far as it goes or the edge of the field. */
internal class Pulled(val ps: List<P>, val road: Road, val stop: Boolean)

internal object Frame { const val LONG = 13.0; const val SHORT = 2.0
    private fun fits(ps: List<P>, room: Span) = ps.all { room.has(it) } && (0..2).all { (ps[it] far ps[(it + 1) % 3]) in SHORT..LONG } && (0..2).all { angle(ps[(it + 1) % 3], ps[it], ps[(it + 2) % 3]) in 9.0..165.0 }
    private fun short(d: Double) = norm(d).let { if (it > 180) it - 360 else it }

    /** Pulls corner [v] of the frame towards [to]. Every tight part keeps exactly its size; loose ones give. */
    fun pull(ps: List<P>, tight: Set<Part>, v: Int, to: P, room: Span): Pulled {
        if (stiff(tight)) return Pulled(within(tow(ps, v, room.keep(to)), room), Road.Stiff, false)
        val u = (v + 1) % 3; val w = (v + 2) % 3; val V = ps[v]
        fun has(i: Int, j: Int) = Part.poleOf(i, j) in tight
        fun bent(i: Int) = Part.corner(i) in tight
        fun put(vararg at: Pair<Int, P>) = ps.toMutableList().also { l -> for ((i, p) in at) l[i] = p }
        /** Walks a number from [now] to [goal] in small steps and stops where the frame no longer fits. */
        fun walk(now: Double, goal: Double, road: Road, at: (Double) -> List<P>?): Pulled { var best = ps; var stop = false; val n = 48
            for (i in 1..n) { val q = at(now + (goal - now) * i / n); if (q == null || !fits(q, room)) { stop = true; break }; best = q }
            return Pulled(best, road, stop) }
        fun ring(c: Int, road: Road = Road.Ring(ps[c], ps[c] far V), at: (P) -> List<P>?): Pulled { val r = ps[c] far V; val from = (V - ps[c]).dir; val by = short((to - ps[c]).dir - from); return walk(0.0, by, road) { at(ps[c] + P.polar(r, from + it)) } }
        fun ray(from: P): Pulled { val d = (V - from).unit; return walk((V - from).len, (to - from) dot d, Road.Ray(from, d)) { put(v to from + d * it) } }
        fun arc(): Pulled { val o = around(ps[u], V, ps[w])!!; val from = (V - o.c).dir; return walk(0.0, short((to - o.c).dir - from), Road.Arc(o, ps[u], ps[w])) { put(v to o.at(from + it)) } }
        /** V goes round [near]; the third corner slides along the line from [near], so that what else is tight stays true. */
        fun crank(near: Int, far: Int, along: (theta: Double, was: Double) -> Double?): Pulled { val d = (ps[far] - ps[near]).unit; var was = ps[near] far ps[far]
            return ring(near) { q -> val x = along(angle(q, ps[near], ps[near] + d), was); if (x == null) null else { was = x; put(v to q, far to ps[near] + d * x) } } }
        val corners = (0..2).filter(::bent); val poles = tight.count { it.pole }
        if (poles == 0) return when {
            corners.size >= 2 -> { val m = mid(ps[u], ps[w]); val d = V - m; walk(1.0, ((to - m) dot d) / (d dot d), Road.Swell(m)) { k -> ps.map { m + (it - m) * k } } }
            corners.isEmpty() -> free(ps, v, to, room)
            corners[0] == v -> arc()
            else -> ray(ps[corners[0]]) }
        if (poles == 1) {
            if (has(u, w)) return if (corners.isEmpty()) free(ps, v, to, room) else if (corners[0] == v) arc() else ray(ps[corners[0]])
            val near = if (has(u, v)) u else w; val far = if (near == u) w else u; val r = ps[near] far V
            return when { corners.isEmpty() -> ring(near) { put(v to it) }
                corners[0] == near -> { val from = (V - ps[near]).dir; ring(near) { q -> val by = (q - ps[near]).dir - from; ps.map { p -> spin(p, ps[near], by) } } }
                else -> { val fixed = angle(ps[(corners[0] + 1) % 3], ps[corners[0]], ps[(corners[0] + 2) % 3]); crank(near, far) { th, _ -> val other = 180 - th - fixed; if (other < 1) null else if (corners[0] == far) r * sine(other) / sine(fixed) else r * sine(fixed) / sine(other) } } } }
        if (has(u, w)) return if (has(u, v)) ring(u) { put(v to it) } else ring(w) { put(v to it) }
        val r1 = ps[u] far V; val r2 = ps[w] far V
        return crank(u, w) { th, was -> val m = r1 * cosine(th); val h = r2 * r2 - r1 * r1 + m * m; if (h < 0) null else listOf(m + sqrt(h), m - sqrt(h)).filter { it > 0 }.minByOrNull { abs(it - was) } } }

    /** Nothing holds this corner: it goes where the finger goes, and slides along whatever stops it. */
    private fun free(ps: List<P>, v: Int, to: P, room: Span): Pulled { var at = ps; var stop = false; val n = 24; val step = (to - ps[v]) / n.toDouble(); val turn = signedArea(ps) > 0
        fun go(d: P): Boolean { val q = at.toMutableList().also { it[v] = it[v] + d }; return if (fits(q, room) && signedArea(q) > 0 == turn) { at = q; true } else false }
        repeat(n) { if (!go(step)) { stop = true; if (!go(P(step.x, 0.0))) go(P(0.0, step.y)) } }
        return Pulled(at, Road.Free, stop) }
    /** A stiff frame comes along whole, trailing behind the corner that is pulled. */
    fun tow(ps: List<P>, v: Int, to: P): List<P> { val g = centroid(ps); val was = g - ps[v]; val now = g - to; if (now.len < 1e-6) return ps.map { it + (to - ps[v]) }
        val by = short(now.dir - was.dir); return ps.map { to + spin(it, ps[v], by) - ps[v] } }
    /** A whole frame slid back until all of it lies in the room; one too big for the room is put in the middle of it. */
    fun within(ps: List<P>, room: Span): List<P> { val s = Span.of(ps); fun by(lo: Double, hi: Double, a: Double, b: Double) = if (hi - lo > b - a) (a + b - lo - hi) / 2 else if (lo < a) a - lo else if (hi > b) b - hi else 0.0
        val d = P(by(s.lo.x, s.hi.x, room.lo.x, room.hi.x), by(s.lo.y, s.hi.y, room.lo.y, room.hi.y)); return if (d.len < 1e-9) ps else ps.map { it + d } }
    /** The corner that can move the most: the one to shake. */
    fun loosest(tight: Set<Part>): Int { fun score(v: Int): Int { var s = 0; for (p in tight) s += if (!p.pole) 1 else if (p.i == v) 0 else 2; return s }; return (0..2).minBy(::score) }
}

// ------------------------------------------------------------------------------------------------ frames with more than three poles

/** A frame of poles joined end to end, every pole tight. A brace between two corners is a cross pole; a clamp on a corner fixes the gap between its neighbours, so it counts as a brace too. */
internal class Brace(val i: Int, val j: Int, val clamp: Int? = null) { val key get() = minOf(i, j) * 10 + maxOf(i, j) }
internal object Loop {
    /** How many ways are left in which it can still be bent, turning and sliding it whole left out. */
    fun give(ps: List<P>, braces: Collection<Brace>): Int { val n = ps.size; val rows = (0 until n).map { it to (it + 1) % n } + braces.map { it.i to it.j }; return 2 * n - 3 - rank(ps, rows.map { (i, j) -> { q: List<P> -> q[i] far q[j] } }) }
    /** Moves corner [v] towards [to]; corners [held] stay on the ground; every pole and brace keeps its length. Null when it cannot be done. */
    fun lean(ps: List<P>, braces: Collection<Brace>, v: Int, to: P, held: Set<Int>): List<P>? { val n = ps.size; val rows = (0 until n).map { it to (it + 1) % n } + braces.map { it.i to it.j }; val want = rows.map { (i, j) -> ps[i] far ps[j] }
        val q = Array(n) { ps[it] }; if (v in held) return ps
        for (round in 0 until 900) { if (round < 60) q[v] = q[v] + (to - q[v]) * 0.5; var worst = 0.0
            for ((k, r) in rows.withIndex()) { val (i, j) = r; val d = q[j] - q[i]; val off = d.len - want[k]; worst = max(worst, abs(off)); val a = if (i in held) 0.0 else 1.0; val b = if (j in held) 0.0 else 1.0; if (a + b == 0.0) continue; val e = d.unit * (off / (a + b)); q[i] = q[i] + e * a; q[j] = q[j] - e * b }
            if (round >= 60 && worst < 2e-4) return q.toList() }
        return null }
}
private fun List<P>.nudged(k: Int, d: Double) = toMutableList().also { val p = it[k / 2]; it[k / 2] = if (k % 2 == 0) P(p.x + d, p.y) else P(p.x, p.y + d) }
/** How many of these measures say something new about where the points are: the rank of their rates of change. */
internal fun rank(ps: List<P>, measures: List<(List<P>) -> Double>): Int { val h = 1e-5; val n = ps.size * 2
    val m = measures.map { f -> DoubleArray(n) { k -> (f(ps.nudged(k, h)) - f(ps.nudged(k, -h))) / (2 * h) } }.map { r -> val l = sqrt(r.sumOf { it * it }).coerceAtLeast(1e-9); DoubleArray(n) { r[it] / l } }.toMutableList()
    var got = 0; for (c in 0 until n) { val i = (got until m.size).maxByOrNull { abs(m[it][c]) } ?: break; if (abs(m[i][c]) < 1e-4) continue; val t = m[i]; m[i] = m[got]; m[got] = t
        for (j in got + 1 until m.size) { val k = m[j][c] / t[c]; if (k != 0.0) for (x in c until n) m[j][x] -= k * t[x] }; got++ }
    return got }

// ------------------------------------------------------------------------------------------------ roofs

/** One part of a roof. A pole that two triangles share belongs to the first of them. */
internal data class Bit(val tri: Int, val part: Part)
/** Triangles in a strip, each joined to the one before along a pole. [tris]: the places of its corners A, B, C in [pts]. */
internal class Strip(val pts: List<P>, val tris: List<List<Int>>) {
    val shape = tris.map { t -> Tri.of(t.map { pts[it] }) }
    private fun ends(b: Bit) = tris[b.tri].let { t -> val i = b.part.i; setOf(t[(i + 1) % 3], t[(i + 2) % 3]) }
    /** The one name of a pole that two triangles share. */
    fun own(b: Bit): Bit = if (!b.part.pole) b else { val e = ends(b); val k = tris.indexOfFirst { it.containsAll(e) }; Bit(k, Part.entries.first { it.pole && ends(Bit(k, it)) == e }) }
    val bits: List<Bit> = tris.indices.flatMap { t -> Part.entries.map { own(Bit(t, it)) } }.distinct()
    fun at(t: Int) = tris[t].map { pts[it] }
    fun size(b: Bit) = shape[b.tri][b.part]
    /** Both triangles a pole belongs to, or one. */
    fun homes(b: Bit) = if (!b.part.pole) listOf(b.tri) else tris.indices.filter { t -> tris[t].containsAll(ends(b)) }
    /** The part of triangle [t] that [b] is there. */
    fun inside(b: Bit, t: Int): Part? = if (!b.part.pole) b.part.takeIf { b.tri == t } else ends(b).let { e -> if (tris[t].containsAll(e)) Part.entries.first { it.pole && ends(Bit(t, it)) == e } else null }
    /** The letters of triangle [t]. */
    fun names(t: Int, all: String = LETTERS) = tris[t].map { all[it] }.joinToString("")
    fun say(b: Bit, all: String = LETTERS) = b.part.say(names(b.tri, all)).let { if (b.part.pole) it.toList().sorted().joinToString("") else it }

    /** Lays triangles of other sizes in the same strip: poles stay shared and every triangle keeps to its own side, as cloth does. */
    fun lay(ts: List<Tri>, from: Int = 0): List<P> { val out = arrayOfNulls<P>(pts.size); val done = HashSet<Int>()
        fun third(t: Int, i: Int, j: Int, away: P?) { val k = 3 - i - j; val a = out[tris[t][i]]!!; val b = out[tris[t][j]]!!; val was = tris[t].map { pts[it] }
            val left = if (away != null) (b - a) cross (away - a) < 0 else (was[j] - was[i]) cross (was[k] - was[i]) > 0
            val deg = ts[t][Part.corner(i)]; out[tris[t][k]] = a + P.polar(ts[t][Part.poleOf(i, k)], (b - a).dir + if (left) deg else -deg); done += t }
        val f = tris[from]; val (i, j) = listOf(0 to 1, 1 to 2, 2 to 0).minBy { (i, j) -> abs(ts[from][Part.poleOf(i, j)] - shape[from][Part.poleOf(i, j)]) }
        out[f[i]] = pts[f[i]]; out[f[j]] = pts[f[i]] + (pts[f[j]] - pts[f[i]]).unit * ts[from][Part.poleOf(i, j)]; third(from, i, j, null)
        while (done.size < tris.size) { val t = tris.indices.first { x -> x !in done && done.any { y -> tris[x].count { it in tris[y] } == 2 } }; val y = done.first { d -> tris[t].count { it in tris[d] } == 2 }; val shared = (0..2).filter { tris[t][it] in tris[y] }; third(t, shared[0], shared[1], out[tris[y].first { it !in tris[t] }]) }
        return out.map { it!! } }

    companion object { const val LETTERS = "ABCDEFGHK"
        /** "875|185|075": the first triangle by AB, BC, CA; then for each next one the end of the last triangle it shares (0 or 1, with that one's newest corner), and its two new poles from the newest corner and from that end. */
        private fun n(c: Char) = (c - '0').toDouble()
        fun read(code: String): Strip { val s = code.split('|'); val t = Tri(n(s[0][1]), n(s[0][2]), n(s[0][0])); val pts = ArrayList(t.ps); val tris = arrayListOf(listOf(0, 1, 2))
            for (x in s.drop(1)) { val last = tris.last(); val a = last[2]; val b = last[x[0] - '0']; val off = last[1 - (x[0] - '0')]; val l = pts[a] far pts[b]; val u = Tri(n(x[2]), n(x[1]), l); val d = (pts[b] - pts[a]).dir; val away = (pts[b] - pts[a]) cross (pts[off] - pts[a]) > 0
                pts += pts[a] + P.polar(n(x[1]), d + if (away) -u[Part.A] else u[Part.A]); tris += listOf(a, b, pts.size - 1) }
            return Strip(pts, tris) } }
}

/** What the tight parts of a roof leave open. [order]: the triangles that come out right whatever is put up, in the order they get settled. [rival]: another roof with every tight part right, or null when there is only one. */
internal class Answer(val order: List<Int>, val rival: List<Tri>?) { val home get() = rival == null }

internal object Roof {
    private class End(val done: Array<Tri?>, val order: List<Int>, val known: Map<Set<Int>, Double>)
    private fun edge(s: Strip, t: Int, p: Part) = setOf(s.tris[t][(p.i + 1) % 3], s.tris[t][(p.i + 2) % 3])

    /** Tries every roof the crew could build. A triangle with enough known parts is built (one or two ways) and hands its poles on; when none is left with enough, the rest can be made in endless ways. */
    fun judge(s: Strip, tight: Set<Bit>, rng: Random = Random(5)): Answer { val whole = ArrayList<End>(); val open = ArrayList<End>()
        fun parts(t: Int, known: Map<Set<Int>, Double>): Map<Part, Double> { val m = LinkedHashMap<Part, Double>(); for (p in Part.entries) if (p.pole) known[edge(s, t, p)]?.let { m[p] = it } else if (Bit(t, p) in tight) m[p] = s.shape[t][p]; return m }
        fun go(done: Array<Tri?>, order: List<Int>, known: Map<Set<Int>, Double>) { val t = s.tris.indices.firstOrNull { done[it] == null && stiff(parts(it, known).keys) }
            if (t == null) { (if (done.all { it != null }) whole else open) += End(done, order, known); return }
            for (x in solve(parts(t, known))) go(done.copyOf().also { it[t] = x }, order + t, known + Part.entries.filter { it.pole }.associate { edge(s, t, it) to x[it] }) }
        go(arrayOfNulls(s.tris.size), emptyList(), tight.filter { it.part.pole }.associate { edge(s, it.tri, it.part) to s.size(it) })
        val ends = whole + open; val sure = s.tris.indices.filter { t -> ends.all { e -> e.done[t]?.same(s.shape[t]) == true } }; val order = ends.first { e -> e.done.indices.all { e.done[it]?.same(s.shape[it]) != false } }.order.filter { it in sure }
        whole.firstOrNull { e -> e.done.indices.any { !e.done[it]!!.same(s.shape[it]) } }?.let { e -> return Answer(order, e.done.map { it!! }) }
        if (open.isEmpty()) return Answer(order, null)
        // Something is loose: make up the missing sizes until a whole roof stands that is not the right one.
        for (e in open.shuffled(rng)) repeat(60) { val d = e.done.copyOf(); var known = e.known; var ok = true
            while (ok && d.any { it == null }) { val t = d.indices.filter { d[it] == null }.maxBy { parts(it, known).size }; val have = parts(t, known); val x = if (stiff(have.keys)) solve(have).firstOrNull() else extend(have, s.shape[t], rng, 80); if (x == null) ok = false else { d[t] = x; known = known + Part.entries.filter { it.pole }.associate { edge(s, t, it) to x[it] } } }
            if (ok && d.indices.any { !d[it]!!.same(s.shape[it], 0.4) }) return Answer(order, d.map { it!! }) }
        // Hard to find a pretty one: the roof is still not settled, so say so with the true sizes grown a little.
        return Answer(order, s.shape.map { Tri(it.a * 1.12, it.b * 1.12, it.c * 1.12) }) }

    /** What is known about triangle [t] once the triangles in [done] stand right: its own tight parts, and every pole that is tight or belongs to one of them. */
    fun known(s: Strip, tight: Set<Bit>, done: Collection<Int>, t: Int): Set<Part> = Part.entries.filter { p -> val b = s.own(Bit(t, p)); b in tight || p.pole && s.homes(b).any { it in done && it != t } }.toSet()
    /** The first triangle that is not settled, with what is known about it. */
    fun stuck(s: Strip, tight: Set<Bit>, order: List<Int>): Pair<Int, Set<Part>>? = s.tris.indices.filter { it !in order }.map { it to known(s, tight, order, it) }.maxByOrNull { (_, k) -> if (stiff(k)) 9 else k.size }

    /** Settles a roof by the wrong rule "any three parts of a triangle are enough". */
    fun byAnyThree(s: Strip, tight: Set<Bit>): Boolean { val known = tight.toHashSet(); val done = HashSet<Int>()
        while (true) { val t = s.tris.indices.firstOrNull { t -> t !in done && known.count { s.inside(it, t) != null } >= 3 } ?: return done.size == s.tris.size; done += t; for (p in Part.entries) if (p.pole) known += s.own(Bit(t, p)) } }
}

/** A roof to send: some clamps are tight already, [spare] more may be placed. */
internal class Board(val strip: Strip, val tight: Set<Bit>, val spare: Int, val level: Int) { val open get() = strip.bits.filter { it !in tight }
    override fun toString() = "tight ${tight.joinToString { strip.say(it) }}, $spare left" }
internal object Boards {
    fun read(line: String, level: Int): Board { val (code, bits, n) = line.split('#'); val s = Strip.read(code); return Board(s, bits.split(' ').filter { it.isNotEmpty() }.map { Bit(it[0] - '0', Part.valueOf(it.drop(1))) }.map(s::own).toSet(), n.trim().toInt(), level) }
    fun write(code: String, tight: Set<Bit>, spare: Int) = "$code#${tight.joinToString(" ") { "${it.tri}${it.part}" }}#$spare"
    /** The board of the design: the middle triangle needs no clamp of its own. */
    const val FIRST = "875|185|075#0CA 0B 1BC 2BC 2A#2"
    fun wins(b: Board) = b.open.choose(b.spare).filter { Roof.judge(b.strip, b.tight + it).home }
    /** Grows a strip from triangles with whole sides. */
    fun grow(rng: Random, k: Int): Pair<String, Strip>? { val f = Nice.small.random(rng); var code = "${f.c.toInt()}${f.a.toInt()}${f.b.toInt()}"; var s = Strip.read(code)
        repeat(k - 1) { var got: Pair<String, Strip>? = null; for (n in 0 until 40) { val end = rng.nextInt(2); val last = s.tris.last(); val l = round(s.pts[last[2]] far s.pts[last[end]]); val t = Nice.small.filter { it.c == l }.randomOrNull(rng) ?: continue
                val c = "$code|$end${t.b.toInt()}${t.a.toInt()}"; val x = Strip.read(c); if (flat(x)) { got = c to x; break } }; if (got == null) return null; code = got.first; s = got.second }
        return code to s }
    /** No panel lies over another. */
    fun flat(s: Strip): Boolean = s.tris.indices.all { i -> (0 until i).all { j -> val a = s.at(i); val b = s.at(j); val c = centroid(a); val e = centroid(b); a.none { org.navgurukul.geometry.core.geo.holds(b, along(it, c, 0.04)) } && b.none { org.navgurukul.geometry.core.geo.holds(a, along(it, e, 0.04)) } && !org.navgurukul.geometry.core.geo.holds(b, c) &&
        (0..2).none { x -> (0..2).any { y -> org.navgurukul.geometry.core.geo.meetPieces(along(a[x], c, 0.04), along(a[(x + 1) % 3], c, 0.04), along(b[y], e, 0.04), along(b[(y + 1) % 3], e, 0.04)) != null } } } }
    /** One try at a board: settle the triangles in some order, always with parts that leave one, then loosen [spare] of the parts used. */
    fun make(rng: Random, k: Int, spare: Int, level: Int, most: Double): String? { val (code, s) = grow(rng, k) ?: return null; val used = LinkedHashSet<Bit>(); val known = HashSet<Bit>(); val todo = s.tris.indices.toMutableList()
        while (todo.isNotEmpty()) { val t = todo.random(rng); val have = known.mapNotNull { s.inside(it, t) }.toSet(); val need = 3 - have.size; if (need < 0) return null; val more = Part.entries.filter { it !in have }.choose(need).filter { builds(s.shape[t], have + it) == Count.ONE && Nice.fair(s.shape[t], have + it) }.randomOrNull(rng) ?: return null
            for (p in more) used += s.own(Bit(t, p)); todo -= t; for (p in Part.entries) if (p.pole) known += s.own(Bit(t, p)) }
        if (used.size != 2 * k + 1) return null; val tight = used.shuffled(rng).drop(spare).toSet(); val b = Board(s, tight, spare, level); if (Roof.judge(s, tight).home) return null
        // Rivals must look different, not nearly right.
        if (s.tris.indices.any { t -> THREES.any { !Nice.fair(s.shape[t], it) } }) return null
        val all = b.open.choose(spare); val wins = all.filter { Roof.judge(s, tight + it).home }; val likes = all.filter { Roof.byAnyThree(s, tight + it) }; if (wins.isEmpty()) return null
        val by = likes.count { it in wins }.toDouble() / likes.size.coerceAtLeast(1); return if (by <= most && wins.size.toDouble() / all.size <= maxOf(most, 0.2)) Boards.write(code, tight, spare) else null }
}
