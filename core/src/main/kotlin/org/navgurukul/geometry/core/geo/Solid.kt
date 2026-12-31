package org.navgurukul.geometry.core.geo

import org.navgurukul.geometry.core.math.Rat
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** A point or a step in space: x to the right, y away from you, z up. */
data class V3(val x: Double, val y: Double, val z: Double) {
    constructor(x: Number, y: Number, z: Number) : this(x.toDouble(), y.toDouble(), z.toDouble())
    operator fun plus(o: V3) = V3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: V3) = V3(x - o.x, y - o.y, z - o.z)
    operator fun times(k: Double) = V3(x * k, y * k, z * k)
    operator fun div(k: Double) = V3(x / k, y / k, z / k)
    operator fun unaryMinus() = V3(-x, -y, -z)
    infix fun dot(o: V3) = x * o.x + y * o.y + z * o.z
    infix fun cross(o: V3) = V3(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x)
    val len get() = sqrt(this dot this)
    val unit: V3 get() { val l = len; return if (l < 1e-300) this else this / l }
    infix fun far(o: V3) = (o - this).len
    fun near(o: V3, by: Double = 1e-6) = this far o <= by
    companion object { val O = V3(0.0, 0.0, 0.0); val X = V3(1.0, 0.0, 0.0); val Y = V3(0.0, 1.0, 0.0); val Z = V3(0.0, 0.0, 1.0) }
}
fun along(a: V3, b: V3, t: Double) = a + (b - a) * t
fun centroid3(ps: List<V3>) = ps.reduce(V3::plus) / ps.size.toDouble()
/** [p] turned [deg] about the line through [at] in direction [axis], anticlockwise when the axis points at you. */
fun spin(p: V3, at: V3, axis: V3, deg: Double): V3 { val k = axis.unit; val v = p - at; val c = cos(deg * PI / 180); val s = sin(deg * PI / 180); return at + v * c + (k cross v) * s + k * ((k dot v) * (1 - c)) }

/** A flat plane through [at], facing along [n]: a blade that cuts, or a sheet to look at. [flat] gives places on it as seen from the side n points to, with up as up as possible. */
class Blade(val at: V3, n: V3) {
    val n = n.unit
    val up: V3 = (V3.Z - this.n * this.n.z).let { if (it.len < 1e-9) V3.Y else it.unit }
    val right: V3 = up cross this.n
    fun flat(p: V3) = (p - at).let { P(it dot right, it dot up) }
    fun lift(p: P) = at + right * p.x + up * p.y
    /** Distance in front of the plane, below 0 behind it. */
    fun side(p: V3) = (p - at) dot n
    companion object { fun level(z: Double) = Blade(V3(0.0, 0.0, z), V3.Z); fun through(a: V3, b: V3, c: V3) = Blade(a, (b - a) cross (c - a)) }
}

/** A cut face: its corners on the blade, and what to call it. Empty when the blade misses or only touches. */
class Slice(val ps: List<P>, val name: String) : List<P> by ps { override fun toString() = "$name $ps" }
/** What you see looking straight at a solid: its outline, the edges seen inside it, and the ones behind. */
class View(val outline: List<P>, val lines: List<Pair<P, P>>, val hidden: List<Pair<P, P>>)
/** The shortest walk over a surface: where it turns, how long it is, the faces it crosses and those faces laid flat with the walk a straight line from [a] to [b]. */
class Walk(val path: List<V3>, val length: Double, val faces: List<Int>, val flat: List<List<P>>, val a: P, val b: P) {
    /** The length kept exactly, when its square is a simple fraction. */
    val exact: Exact? get() = Exact.rat(length * length)?.let { Exact.root(it) } }

/**
 * A solid standing on the table (z = 0) with its axis on the z axis. [faces] list [corners] anticlockwise as seen from outside. Round solids are fine meshes that know
 * their true measures: [skins] says which real face each mesh face belongs to, so a can has 50 mesh faces and 3 real ones. For prisms and pyramids face 0 is the base.
 */
class Solid private constructor(val name: String, val corners: List<V3>, val faces: List<List<Int>>, val skins: List<Int>, val round: Boolean, private val sureVolume: Exact?, private val sureSurface: Exact?, private val profile: List<P>? = null, private val labels: List<String> = emptyList()) {
    /** An edge of the mesh between two faces. */
    class Edge(val a: Int, val b: Int, val left: Int, val right: Int)

    /** False for the few (a regular five-sided prism, a finger-drawn vase) whose measures have no tidy form; then [volume] and [surface] are decimals to six places. */
    val exact get() = sureVolume != null && sureSurface != null
    val volume: Exact by lazy { sureVolume ?: Exact.of(Math.round(meshVolume * 1e6) / 1e6) }
    val surface: Exact by lazy { sureSurface ?: Exact.of(Math.round(faces.sumOf { faceArea(it) } * 1e6) / 1e6) }
    private val meshVolume get() = faces.sumOf { f -> (1 until f.size - 1).sumOf { corners[f[0]] dot (corners[f[it]] cross corners[f[it + 1]]) } } / 6
    private fun sweep(f: List<Int>) = f.indices.map { corners[f[it]] cross corners[f[(it + 1) % f.size]] }.reduce(V3::plus)
    private fun faceArea(f: List<Int>) = sweep(f).len / 2
    /** Points straight out of a face. */
    fun normal(face: Int) = sweep(faces[face]).unit
    fun middle(face: Int) = centroid3(faces[face].map { corners[it] })
    fun points(face: Int) = faces[face].map { corners[it] }
    /** "bottom", "top", "front"… */
    fun faceName(face: Int) = labels.getOrElse(skins[face]) { "side" }
    /** The middle of the box around it, to turn it about. */
    val middle: V3 by lazy { V3((corners.minOf { it.x } + corners.maxOf { it.x }) / 2, (corners.minOf { it.y } + corners.maxOf { it.y }) / 2, (corners.minOf { it.z } + corners.maxOf { it.z }) / 2) }
    /** Radius of a ball about [middle] that holds it. */
    val reach: Double by lazy { corners.maxOf { it far middle } }

    private val mesh: List<Edge> by lazy { val seen = HashMap<Pair<Int, Int>, Int>(); val out = ArrayList<Edge>()
        faces.forEachIndexed { i, f -> for (k in f.indices) { val a = f[k]; val b = f[(k + 1) % f.size]; val j = seen.remove(b to a); if (j == null) seen[a to b] = i else out += Edge(b, a, j, i) } }; out }
    /** Real edges only: seams inside a curved face are left out. */
    val edges: List<Edge> by lazy { mesh.filter { skins[it.left] != skins[it.right] } }
    val faceCount get() = skins.distinct().size
    val edgeCount get() = if (round) edges.map { setOf(skins[it.left], skins[it.right]) }.distinct().size else edges.size
    /** The tip of a cone counts as a corner; a can and a ball have none. */
    val cornerCount get() = if (!round) corners.size else profile.orEmpty().let { q -> q.indices.count { i -> q[i].x == 0.0 && listOf(q[(i + 1) % q.size], q[(i - 1).mod(q.size)]).any { it.x > 0 && abs(it.y - q[i].y) > 0.2 * it.x } } }
    val convex: Boolean by lazy { faces.indices.all { f -> val n = normal(f); val p = corners[faces[f][0]]; corners.all { (it - p) dot n <= 1e-7 * reach } } }

    /** The same solid [k] times as big, still standing on the table. */
    fun grown(k: Number): Solid { val e = Exact.of(k); val d = k.toDouble(); return Solid(name, corners.map { it * d }, faces, skins, round, sureVolume?.let { it * e.pow(3) }, sureSurface?.let { it * e.pow(2) }, profile?.map { it * d }, labels) }
    /** Stretched by a different amount each way: [x] times as wide, [y] times as deep, [z] times as high. A can, a cone or a ball stays round only when [x] and [y] are the same. */
    fun stretched(x: Number, y: Number, z: Number): Solid { val (a, b, c) = listOf(x, y, z).map { it.toDouble() }; require(a > 0 && b > 0 && c > 0); val v = sureVolume?.let { it * x * y * z }; val ps = corners.map { V3(it.x * a, it.y * b, it.z * c) }
        if (a == b && b == c) return grown(x)
        if (profile != null) { require(a == b) { "a round solid must stay round" }; return turned(if (name == "sphere") "spun shape" else name, profile.map { P(it.x * a, it.y * c) }, v, null) }
        if (round) return Solid(name, ps, faces, skins, true, v, null, null, labels)
        val base = if (name in setOf("cube", "box", "four-sided prism")) faces[1].map { P(ps[it].x, ps[it].y) } else null
        val now = when { base == null -> if (name == "square pyramid" && a != b) "pyramid" else name; called(base) == "square" && abs((base[0] far base[1]) - ps.maxOf { it.z }) < 1e-9 * reach -> "cube"; called(base) in setOf("square", "rectangle") -> "box"; else -> "four-sided prism" }
        return flat(now, ps, faces, v, null, labels) }

    // ---- Cutting ----

    /** The cut face where [blade] goes through, in the blade's own plane. When the cut falls apart (a ring, a horseshoe) this is its biggest piece: see [slices]. */
    fun slice(blade: Blade): Slice = slices(blade).maxByOrNull { area(it) } ?: Slice(emptyList(), corners.count { abs(blade.side(it)) < 1e-9 * reach }.let { if (it == 0) "nothing" else if (it == 1) "just a point" else "just a line" })
    /** Every outline the blade makes, holes included. */
    fun slices(blade: Blade): List<Slice> {
        if (name == "sphere") { val r = profile!!.maxOf { it.y } / 2; val d = blade.side(V3(0.0, 0.0, r)); val s = r * r - d * d; return if (s <= 1e-9 * r * r) emptyList() else listOf(Slice(regular(72, blade.flat(V3(0.0, 0.0, r) - blade.n * d), sqrt(s)), "circle")) }
        // A dented solid cut level with one of its faces: take the side where the cut is bigger.
        return (if (convex || corners.none { abs(blade.side(it)) < 1e-7 * reach }) outlines(blade, 0) else listOf(1, -1).map { outlines(blade, it) }.maxBy { l -> l.sumOf { area(it) } }).map { Slice(it, sliceName(blade, it)) } }
    /** The outlines on the mesh itself. For dented solids, those a hair in front of the blade ([hair] = 1), behind it (−1) or on it. */
    private fun outlines(blade: Blade, hair: Int): List<List<P>> { val e = 1e-9 * reach; val least = e * reach
        if (!convex) { val touched = corners.filter { abs(blade.side(it)) < 1e-6 * reach }.map { blade.flat(it) }
            return loops(blade, hair * 3e-8 * reach).flatMap { l -> parted(l.map { p -> touched.firstOrNull { it.near(p, 1e-6 * reach) } ?: p }) }.map { trueCorners(unspiked(it), if (round) 1e-6 else 1e-4) }.filter { it.size > 2 && area(it) > least } }
        val side = corners.map { blade.side(it) }; val ps = corners.indices.filter { abs(side[it]) <= e }.map { corners[it] } + mesh.filter { side[it.a] > e && side[it.b] < -e || side[it.a] < -e && side[it.b] > e }.map { along(corners[it.a], corners[it.b], side[it.a] / (side[it.a] - side[it.b])) }
        return listOf(hull(ps.map { blade.flat(it) }, 1e-7 * reach)).filter { it.size > 2 && area(it) > least } }
    /** An outline that comes back to one of its own points is really two outlines that touch there. */
    private fun parted(l: List<P>): List<List<P>> { val last = HashMap<P, Int>(); for ((j, p) in l.withIndex()) { val i = last.put(p, j) ?: continue; return listOf(l.subList(i, j)) + parted(l.subList(0, i) + l.subList(j, l.size)) }; return listOf(l) }
    /** Without doubled points and without going out and back along the same line, as happens where the blade runs along an edge. */
    private fun unspiked(l: List<P>): List<P> { val q = l.toMutableList(); while (q.size > 2) { val i = q.indices.firstOrNull { val a = q[(it + q.size - 1) % q.size]; val b = q[(it + 1) % q.size]; q[it].near(b, 1e-5 * reach) || a.near(b, 1e-5 * reach) || angle(a, q[it], b) < 1e-3 } ?: break; q.removeAt(i) }; return q }
    /** Every mesh face as triangles, with the face each came from. */
    private val triangles: List<Pair<List<Int>, Int>> by lazy { faces.flatMapIndexed { i, f -> val n = normal(i); val b = Blade(corners[f[0]], n); ears(f.map { b.flat(corners[it]) }).map { t -> t.map { f[it] } to i } } }
    /** Walks from triangle to triangle along the cut, with the blade moved forward by [hair] so that it need not meet a corner exactly. */
    private fun loops(blade: Blade, hair: Double): List<List<P>> { val side = corners.map { val s = blade.side(it) - hair; if (s == 0.0) 1e-300 else s }; val next = HashMap<Pair<Int, Int>, Pair<Int, Int>>()
        fun key(a: Int, b: Int) = minOf(a, b) to maxOf(a, b)
        for ((t, _) in triangles) { var into: Pair<Int, Int>? = null; var out: Pair<Int, Int>? = null; for (k in 0..2) { val a = t[k]; val b = t[(k + 1) % 3]; if (side[a] > 0 && side[b] < 0) into = key(a, b) else if (side[a] < 0 && side[b] > 0) out = key(a, b) }; if (into != null && out != null) next[into] = out }
        val all = ArrayList<List<P>>(); while (next.isNotEmpty()) { val loop = ArrayList<P>(); var k: Pair<Int, Int>? = next.keys.first(); while (k != null) { val (a, b) = k; loop += blade.flat(along(corners[a], corners[b], side[a] / (side[a] - side[b]))); k = next.remove(k)?.takeIf { it in next } }; all += loop }
        return all }
    private fun sliceName(blade: Blade, ps: List<P>): String { if (!round) return called(ps, 1e-5); val c = abs(blade.n.z); if (c > 1 - 1e-9) return "circle"
        val flats = faces.indices.count { f -> faces[f].size > 4 && faces[f].map { blade.side(corners[it]) }.let { it.min() < -1e-7 * reach && it.max() > 1e-7 * reach } }
        val cut = when (flats) { 0 -> "oval"; 1 -> "oval with one straight side"; else -> "oval with two straight sides" }
        return when (name) { "cylinder" -> if (c < 1e-7) "rectangle" else cut
            "cone" -> { val tip = corners.maxBy { it.z }; val r = profile!!.maxOf { it.x }; val steep = acos(c) * 180 / PI - atan2(tip.z, r) * 180 / PI
                if (abs(blade.side(tip)) < 1e-7 * reach) "isosceles triangle" else if (abs(steep) < 0.3) "arch (a parabola)" else if (steep > 0) "arch (a hyperbola)" else cut }
            else -> if (ps.size <= 8) called(ps, 1e-4) else "curved shape" } }
    /** The two parts the blade leaves: in front of it (where it points) and behind it. Null where nothing is left. Measures of parts of round solids are close, not exact. */
    fun split(blade: Blade): Pair<Solid?, Solid?> { val e = 1e-9 * reach; val full = volume.toDouble() / meshVolume
        fun part(sign: Int): Solid? { val pts = ArrayList<V3>(); val index = HashMap<Triple<Long, Long, Long>, Int>(); val fs = ArrayList<List<Int>>(); val ss = ArrayList<Int>(); val u = 1e-6 * reach
            fun id(p: V3): Int { val k = Triple(Math.round(p.x / u), Math.round(p.y / u), Math.round(p.z / u)); for (dx in -1L..1L) for (dy in -1L..1L) for (dz in -1L..1L) index[Triple(k.first + dx, k.second + dy, k.third + dz)]?.let { return it }; index[k] = pts.size; pts += p; return pts.size - 1 }
            fun add(ps: List<V3>, skin: Int) { val f = ps.map { id(it) }.let { q -> q.filterIndexed { i, v -> v != q[(i + 1) % q.size] } }; if (f.distinct().size > 2) { fs += f; ss += skin } }
            for ((t, i) in if (convex) faces.mapIndexed { i, f -> f to i } else triangles) { val q = t.map { corners[it] }; val s = q.map { sign * blade.side(it) }; if (s.all { abs(it) <= e }) continue
                add(q.indices.flatMap { k -> val m = (k + 1) % q.size; listOfNotNull(q[k].takeIf { s[k] >= -e }, along(q[k], q[m], s[k] / (s[k] - s[m])).takeIf { s[k] > e && s[m] < -e || s[k] < -e && s[m] > e }) }, skins[i]) }
            if (fs.isEmpty() || fs.none { f -> f.any { sign * blade.side(pts[it]) > e } }) return null
            // The cut face looks back at the blade.
            for (c in outlines(blade, sign)) add((if ((signedArea(c) > 0) == (sign < 0)) c else c.reversed()).map { blade.lift(it) }, skins.max() + 1)
            val s = Solid("part of a $name", pts, fs, ss, round, null, null, null, labels)
            return if (round) Solid(s.name, pts, fs, ss, true, Exact.of(Math.round(s.meshVolume * full * 1e6) / 1e6), null, null, labels) else s }
        return part(1) to part(-1) }

    // ---- Looking ----

    /** Looking straight at it from the side [from] points to: [FRONT], [SIDE] (from the right), [TOP], or any direction. For solids with dents the outline is right only from those three. */
    fun view(from: V3): View { val b = Blade(middle, from); val flat = corners.map { b.flat(it) }; val e = 1e-7 * reach; val seen = faces.indices.map { normal(it) dot b.n }
        val outline = if (!convex && abs(b.n.z) > 1 - 1e-9 && !round) faces[1].map { flat[it] }.let { if (b.n.z > 0) it else it.reversed() } else if (!convex && round && abs(b.n.z) < 1e-9) spine().map { P(it.x, it.y - middle.z) }.let { s -> trueCorners(s + s.reversed().map { P(-it.x, it.y) }, 1e-6) } else hull(flat, e)
        fun on(p: P, lines: List<Pair<P, P>>) = lines.any { gapToPiece(p, it.first, it.second) < 10 * e }
        val rim = outline.indices.map { outline[it] to outline[(it + 1) % outline.size] }
        fun inner(which: (Edge) -> Boolean) = edges.filter(which).map { flat[it.a] to flat[it.b] }.filter { (p, q) -> p far q > e && !(on(p, rim) && on(q, rim) && on(mid(p, q), rim)) }
        val lines = inner { seen[it.left] > 1e-9 && seen[it.right] > 1e-9 || !convex && (seen[it.left] > 1e-9 || seen[it.right] > 1e-9) }; return View(outline, lines, inner { seen[it.left] <= 1e-9 && seen[it.right] <= 1e-9 }.filter { (p, q) -> !on(mid(p, q), lines) }) }
    /** The widest reach at every height of a spun solid, from bottom to top. */
    private fun spine(): List<P> { val q = profile!!; val zs = q.map { it.y }.sorted().fold(ArrayList<Double>()) { l, z -> if (l.isEmpty() || z - l.last() > 1e-9 * reach) l += z; l }
        return zs.zipWithNext().flatMap { (lo, hi) -> val m = (lo + hi) / 2; val (a, b) = q.indices.map { q[it] to q[(it + 1) % q.size] }.filter { (a, b) -> (a.y - m) * (b.y - m) < 0 }.maxBy { (a, b) -> a.x + (b.x - a.x) * (m - a.y) / (b.y - a.y) }; listOf(lo, hi).map { P(a.x + (b.x - a.x) * (it - a.y) / (b.y - a.y), it) } } }

    // ---- Nets ----

    private val byEdge: Map<Pair<Int, Int>, Int> by lazy { faces.flatMapIndexed { i, f -> f.indices.map { (f[it] to f[(it + 1) % f.size]) to i } }.toMap() }
    /** A face as seen from inside, on its own sheet. */
    private fun sheet(f: Int) = Blade(corners[faces[f][0]], -normal(f)).let { b -> faces[f].map { b.flat(corners[it]) } }
    /** Lays face [g] flat beside face [f], which already lies at [at], along the edge they share. */
    private fun beside(f: Int, at: List<P>, g: Int, a: Int, b: Int): List<P> { val s = sheet(g); val i = faces[f].indexOf(a); val j = faces[f].indexOf(b); return Move.fit(listOf(s[faces[g].indexOf(a)], s[faces[g].indexOf(b)]), listOf(at[i], at[j]), over = false, mayGrow = false, slack = 1e-6)!!.apply(s) }
    private fun hinge(f: Int, g: Int, at: List<P>, e: Edge): Net.Hinge { val bend = acos((normal(f) dot normal(g)).coerceIn(-1.0, 1.0)) * 180 / PI; val inward = ((middle(g) - corners[e.a]) dot normal(f)) < 0; return Net.Hinge(g, f, at[faces[f].indexOf(e.a)], at[faces[f].indexOf(e.b)], if (inward) bend else -bend) }
    /** The faces that still hang together when only [folds] (some of [edges]) are left uncut: one set for each piece. */
    fun pieces(folds: Collection<Edge>): List<Set<Int>> { val at = IntArray(faces.size) { it }; for (e in folds) { val from = at[e.right]; val to = at[e.left]; for (i in at.indices) if (at[i] == from) at[i] = to }; return at.indices.groupBy { at[it] }.values.map { it.toSet() } }
    /** The faces still joined in a ring by [folds], the edges left uncut, so that they cannot lie flat. Empty when there is no ring. */
    fun ring(folds: Collection<Edge>): Set<Int> { val all = folds.toSet(); return all.filter { e -> pieces(all - e).any { e.left in it && e.right in it } }.flatMap { listOf(it.left, it.right) }.toSet() }
    /** Laid flat along [folds], the edges left uncut, with the first face lying still: show it with [fold]. Null when it falls apart ([pieces]) or cannot lie flat ([ring]), and for round solids. Flat faces may still lie over each other in a solid with dents: see [Net.overlaps]. */
    fun opened(folds: Collection<Edge>): Net? { val all = folds.toSet(); return if (round || all.size != faces.size - 1 || pieces(all).size > 1) null else unfold(all.toList()) }
    /** Lays it flat, cutting all edges except [tree]. */
    private fun unfold(tree: List<Edge>): Net { val flat = arrayOfNulls<List<P>>(faces.size); flat[0] = sheet(0).let { s -> val b = Blade(corners[faces[0][0]], -normal(0)); s.map { p -> b.lift(p).let { if (abs(b.n.z) > 1 - 1e-9) P(it.x, it.y) else p } } }; val hinges = ArrayList<Net.Hinge>(); val left = tree.toMutableList()
        while (left.isNotEmpty()) { val e = left.first { (flat[it.left] == null) != (flat[it.right] == null) }; left.remove(e); val (f, g) = if (flat[e.left] != null) e.left to e.right else e.right to e.left; flat[g] = beside(f, flat[f]!!, g, e.a, e.b); hinges += hinge(f, g, flat[f]!!, e) }
        return Net(flat.map { it!! }, hinges) }
    /**
     * Every different way to cut it open and lay it flat in one piece without overlap: 11 for a cube. Nets that match when turned or flipped count once.
     * Solids with more than six faces have very many, so at most [most] are found, always the same ones for the same solid. Empty for round solids.
     */
    fun nets(most: Int = 60): List<Net> { if (round) return emptyList(); val out = LinkedHashMap<Long, Net>(); val n = faces.size
        fun joins(t: List<Edge>): Boolean { val up = IntArray(n) { it }
            fun top(i: Int): Int = if (up[i] == i) i else top(up[i])
            return t.all { val a = top(it.left); val b = top(it.right); up[a] = b; a != b } }
        fun take(t: List<Edge>) { val net = unfold(t); if (!net.overlaps()) out.putIfAbsent(net.key(), net) }
        fun pick(i: Int, t: List<Edge>) { if (t.size == n - 1) take(t) else if (edges.size - i >= n - 1 - t.size) { if (joins(t + edges[i])) pick(i + 1, t + edges[i]); pick(i + 1, t) } }
        if (n <= 6) pick(0, emptyList()) else { val r = Random(n); var tries = 0; while (out.size < most && tries++ < 20 * most) { val t = ArrayList<Edge>(); for (e in edges.shuffled(r)) if (joins(t + e)) t += e; take(t) } }
        return out.values.take(maxOf(most, if (n <= 6) out.size else 0)) }
    /** Whether these flat pieces, joined wherever two share a whole side, fold up into this solid. The pieces may be turned, flipped and in any order. */
    fun isNet(flat: List<List<P>>, slack: Double = 0.01): Boolean { if (round || flat.size != faces.size) return false
        for (seen in listOf(flat, flat.map { p -> p.map { P(-it.x, it.y) } })) { val ps = seen.map { if (signedArea(it) > 0) it else it.reversed() }; val e = slack * perimeter(ps[0]) / ps[0].size
            val inside = faces.map { it.reversed() }; val put = arrayOfNulls<Pair<Int, Int>>(faces.size) // piece → its face, and which corner of the face its first corner is
            fun fits(i: Int, f: Int, o: Int): Boolean { val p = ps[i]; val g = inside[f]; if (p.size != g.size || put.any { it?.first == f }) return false; val m = p.size; val q = List(m) { corners[g[(it + o) % m]] }; return p.indices.all { a -> (a + 1 until m).all { b -> abs((p[a] far p[b]) - (q[a] far q[b])) <= e } } }
            fun grow(): Boolean { if (put.all { it != null }) return true
                for (j in ps.indices) if (put[j] == null) { val ways = ps.indices.flatMap { i -> val (f, o) = put[i] ?: return@flatMap emptyList(); val p = ps[i]; p.indices.flatMap { k -> ps[j].indices.filter { l -> ps[j][l].near(p[(k + 1) % p.size], e) && ps[j][(l + 1) % ps[j].size].near(p[k], e) }.mapNotNull { l ->
                        val a = inside[f][(k + o) % p.size]; val b = inside[f][(k + 1 + o) % p.size]; val g = byEdge[a to b]!!; ((inside[g].indexOf(b) - l).mod(ps[j].size) to g).takeIf { fits(j, g, it.first) } } } }.distinct()
                    if (ways.isNotEmpty()) { for ((o, g) in ways) { put[j] = g to o; if (grow()) return true; put[j] = null }; return false } }
                return false }
            for (f in faces.indices) for (o in faces[f].indices) if (fits(0, f, o)) { put[0] = f to o; if (grow()) return true; put.fill(null) } }
        return false }

    /** The shortest way over the surface from [a] to [b], both on it: open the faces out flat in every order and draw a straight line. For boxes and other solids with flat faces and no dents. */
    fun shortestWalk(a: V3, b: V3): Walk { require(!round && convex); val e = 1e-7 * reach; var best: Walk? = null
        fun on(p: V3, f: Int) = abs((p - corners[faces[f][0]]) dot normal(f)) < e && faces[f].indices.all { i -> val u = corners[faces[f][i]]; val v = corners[faces[f][(i + 1) % faces[f].size]]; (((v - u).unit cross (p - u)) dot normal(f)) > -e }
        /** Where a point of face f lies when the face is laid at [at]. */
        fun place(p: V3, f: Int, at: List<P>): P { val s = Blade(corners[faces[f][0]], -normal(f)); return Move.fit(sheet(f), at, over = false, mayGrow = false, slack = 1e-6)!!.apply(s.flat(p)) }
        fun go(seq: List<Int>, flat: List<List<P>>, doors: List<Pair<Int, Int>>, from: P) { val f = seq.last(); val at = flat.last()
            if (on(b, f)) { val to = place(b, f, at); val d = from far to; if (d < (best?.length ?: 1e300) - e) { var t = 0.0; val path = arrayListOf(a); var ok = true
                    for ((i, door) in doors.withIndex()) { val u = flat[i][faces[seq[i]].indexOf(door.first)]; val v = flat[i][faces[seq[i]].indexOf(door.second)]; val x = (to - from) cross (v - u); if (abs(x) < 1e-12 * reach * reach) { ok = false; break }
                        val s = ((u - from) cross (v - u)) / x; val w = ((u - from) cross (to - from)) / x; if (s < t - 1e-9 || s > 1 + 1e-9 || w < -1e-9 || w > 1 + 1e-9) { ok = false; break }; t = s; path += along(corners[door.first], corners[door.second], w) }
                    if (ok) { path += b; best = Walk(path.fold(ArrayList()) { l, p -> if (l.isEmpty() || !l.last().near(p, e)) l += p; l }, d, seq, flat, from, to) } } }
            for (i in faces[f].indices) { val u = faces[f][i]; val v = faces[f][(i + 1) % faces[f].size]; val g = byEdge[v to u]!!; if (g !in seq) go(seq + g, flat + listOf(beside(f, at, g, u, v)), doors + (u to v), from) } }
        for (f in faces.indices) if (on(a, f)) { val at = sheet(f); go(listOf(f), listOf(at), emptyList(), place(a, f, at)) }
        return best ?: throw IllegalArgumentException("both points must be on the surface") }

    companion object {
        val FRONT = V3(0.0, -1.0, 0.0); val SIDE = V3(1.0, 0.0, 0.0); val TOP = V3(0.0, 0.0, 1.0)
        private const val AROUND = 48

        /** [w] wide (x), [d] deep (y), [h] high (z). Faces: bottom, top, front, right, back, left. */
        fun box(w: Number, d: Number, h: Number): Solid { val (a, b, c) = listOf(w, d, h).map { Exact.of(it) }; val x = w.toDouble() / 2; val y = d.toDouble() / 2
            return standing(if (a == b && b == c) "cube" else "box", listOf(P(-x, -y), P(x, -y), P(x, y), P(-x, y)), h.toDouble(), a * b * c, (a * b + b * c + a * c) * 2, listOf("bottom", "top", "front", "right", "back", "left")) }
        fun cube(a: Number) = box(a, a, a)
        /** A prism on a regular base with [n] sides of length [side]. */
        fun prism(n: Int, side: Number, h: Number): Solid { val s = Exact.of(side); val b = regularArea(n, s); return standing(prismName(n), ringBase(n, side), h.toDouble(), b?.let { it * h }, b?.let { it * 2 + s * n * h }) }
        /** A prism on any base, such as `make(Kind.TRAPEZIUM, rng)`. */
        fun prism(base: List<P>, h: Number): Solid = anti(base).let { b -> standing(if (called(b) == "rectangle" || called(b) == "square") "box" else prismName(b.size), b, h.toDouble(), null, null) }
        /** A pyramid on a regular base with [n] sides of length [side], its tip above the middle. */
        fun pyramid(n: Int, side: Number, h: Number): Solid { val s = Exact.of(side); val b = regularArea(n, s); val slant = b?.let { val low = it * 2 / (s * n); (low * low + Exact.of(h).pow(2)).root() }; return tipped(pyramidName(n), ringBase(n, side), V3(0.0, 0.0, h.toDouble()), b?.let { it * h / 3 }, slant?.let { b + s * n * it / 2 }) }
        /** A pyramid on a [w] by [d] rectangle. */
        fun pyramidOn(w: Number, d: Number, h: Number): Solid { val x = w.toDouble() / 2; val y = d.toDouble() / 2; return tipped("pyramid", listOf(P(-x, -y), P(x, -y), P(x, y), P(-x, y)), V3(0.0, 0.0, h.toDouble()), Exact.of(w) * d * h / 3, null) }
        /** A pyramid on any base; the tip may lean. */
        fun pyramid(base: List<P>, tip: V3): Solid = tipped(pyramidName(base.size), anti(base), tip, null, null)
        fun cylinder(r: Number, h: Number): Solid { val a = Exact.of(r); return turned("cylinder", listOf(P(0, 0), P(r, 0), P(r, h), P(0, h)), Exact.PI * a * a * h, Exact.PI * a * (a + h) * 2) }
        fun cone(r: Number, h: Number): Solid { val a = Exact.of(r); return turned("cone", listOf(P(0, 0), P(r, 0), P(0, h)), Exact.PI * a * a * h / 3, (a * a + Exact.of(h).pow(2)).root()?.let { Exact.PI * a * (a + it) }) }
        fun sphere(r: Number): Solid { val a = Exact.of(r); return turned("sphere", List(25) { P(if (it % 24 == 0) 0.0 else r.toDouble() * sin(PI * it / 24), r.toDouble() * (1 - cos(PI * it / 24))) }, Exact.PI * a.pow(3) * 4 / 3, Exact.PI * a * a * 4) }
        /** The solid made by spinning a flat shape about the upright line x = 0. The shape is a closed outline with x ≥ 0: a rectangle on the line gives a cylinder, one away from it a pipe. */
        fun spun(profile: List<P>): Solid { val q = anti(profile.map { if (abs(it.x) < 1e-9 * profile.maxOf { p -> p.len }) P(0.0, it.y) else it }); require(q.all { it.x >= 0 }); val low = q.minOf { it.y }; val high = q.maxOf { it.y }; val t = trueCorners(q); val on = t.filter { it.x == 0.0 }; val box = Kind.RECTANGLE in kinds(t)
            val ball = q.size > 8 && on.size == 2 && P(0.0, (low + high) / 2).let { c -> q.all { abs((it far c) - (high - low) / 2) < 1e-6 * high } }; if (ball) return sphere(Exact.of((high - low) / 2))
            val upright = t.indices.filter { t[it].y == t[(it + 1) % t.size].y }.size
            return turned(when { box && on.size == 2 && upright == 2 -> "cylinder"; box && on.isEmpty() && upright == 2 -> "pipe"; t.size == 3 && on.size == 2 -> if (upright == 1) "cone" else "double cone"; t.size == 4 && on.size == 2 && upright == 2 -> "cone with its top cut off"; else -> "spun shape" }, q, null, null) }

        private fun anti(ps: List<P>) = if (signedArea(ps) > 0) ps else ps.reversed()
        private fun ringBase(n: Int, side: Number) = regular(n, r = side.toDouble() / (2 * sin(PI / n)), from = -90.0 - 180.0 / n)
        /** Area of a regular shape: tidy for 3, 4, 6, 8 and 12 sides. */
        private fun regularArea(n: Int, s: Exact): Exact? { val tan = if (n == 8) Exact.root(2) - 1 else if (180 % n == 0) Exact.tan(180 / n) else null; return tan?.let { s * s * n / (it * 4) } }
        private fun prismName(n: Int) = when (n) { 3 -> "triangular prism"; 4 -> "four-sided prism"; 5 -> "pentagonal prism"; 6 -> "hexagonal prism"; 8 -> "octagonal prism"; else -> "$n-sided prism" }
        private fun pyramidName(n: Int) = when (n) { 3 -> "triangular pyramid"; 4 -> "square pyramid"; 5 -> "pentagonal pyramid"; 6 -> "hexagonal pyramid"; else -> "$n-sided pyramid" }
        private fun standing(name: String, base: List<P>, h: Double, v: Exact?, s: Exact?, labels: List<String> = listOf("bottom", "top")): Solid { val n = base.size; val ps = base.map { V3(it.x, it.y, 0.0) } + base.map { V3(it.x, it.y, h) }
            return flat(name, ps, listOf((n - 1 downTo 0).toList(), (n until 2 * n).toList()) + List(n) { listOf(it, (it + 1) % n, n + (it + 1) % n, n + it) }, v, s, labels) }
        private fun tipped(name: String, base: List<P>, tip: V3, v: Exact?, s: Exact?): Solid { val n = base.size; return flat(name, base.map { V3(it.x, it.y, 0.0) } + tip, listOf((n - 1 downTo 0).toList()) + List(n) { listOf(it, (it + 1) % n, n) }, v, s, listOf("bottom")) }
        /** Works the measures out exactly from the corners when they were not given and all corners are simple fractions. */
        private fun flat(name: String, ps: List<V3>, faces: List<List<Int>>, v: Exact?, s: Exact?, labels: List<String>): Solid { var vol = v; var sur = s
            if (v == null || s == null) try { val q = ps.map { p -> listOf(p.x, p.y, p.z).map { Exact.rat(it) } }; if (q.all { null !in it }) { val r = q.map { it.map { x -> x!! } }
                fun cross(a: List<Rat>, b: List<Rat>) = List(3) { a[(it + 1) % 3] * b[(it + 2) % 3] - a[(it + 2) % 3] * b[(it + 1) % 3] }
                fun sum(l: List<Rat>) = l.fold(Rat.ZERO) { a, b -> a + b }
                val sweeps = faces.map { f -> f.indices.map { cross(r[f[it]], r[f[(it + 1) % f.size]]) }.let { c -> List(3) { k -> sum(c.map { it[k] }) } } }
                vol = v ?: Exact.of(sum(faces.indices.map { i -> sum(List(3) { r[faces[i][0]][it] * sweeps[i][it] }) }) / Rat.of(6)); sur = s ?: sweeps.fold(Exact.ZERO) { a, c -> a + Exact.root(sum(c.map { it * it })) / 2 } } } catch (_: ArithmeticException) { }
            return Solid(name, ps, faces, faces.indices.toList(), false, vol, sur, null, labels) }

        /** Spins the outline [q] (anticlockwise, x ≥ 0) about the z axis. */
        private fun turned(name: String, q: List<P>, v: Exact?, s: Exact?): Solid { val low = q.minOf { it.y }; val m = q.size; val ps = ArrayList<V3>(); val faces = ArrayList<List<Int>>(); val skins = ArrayList<Int>()
            val ring = q.map { p -> if (p.x == 0.0) IntArray(AROUND) { ps.size }.also { ps += V3(0.0, 0.0, p.y - low) } else IntArray(AROUND) { ps += V3(P.polar(p.x, 360.0 * it / AROUND).x, P.polar(p.x, 360.0 * it / AROUND).y, p.y - low); ps.size - 1 } }
            val step = List(m) { q[(it + 1) % m] - q[it] }; val real = step.indices.filter { q[it].x > 0 || q[(it + 1) % m].x > 0 }; var skin = -1; val skinOf = HashMap<Int, Int>()
            // Neighbouring steps that turn only a little are one curved face.
            for (i in real) { val before = (i + m - 1) % m; if (!(before in skinOf && abs(norm(step[i].dir - step[before].dir + 180) - 180) < 25)) skin++; skinOf[i] = skin }
            for (i in real) { val a = ring[i]; val b = ring[(i + 1) % m]; val p = q[i]; val r = q[(i + 1) % m]
                if (p.y == r.y && p.x == 0.0) { faces += b.reversed(); skins += skinOf[i]!! } else if (p.y == r.y && r.x == 0.0) { faces += a.toList(); skins += skinOf[i]!! }
                else for (j in 0 until AROUND) { val k = (j + 1) % AROUND; faces += listOf(a[j], a[k], b[k], b[j]).distinct(); skins += skinOf[i]!! } }
            var vol = v; var sur = s
            if (v == null || s == null) try { val e = q.map { p -> Exact.rat(p.x)?.let { x -> Exact.rat(p.y)?.let { y -> Exact.of(x) to Exact.of(y) } } }; if (null !in e) { val z = e.map { it!! }; val pairs = z.indices.map { z[it] to z[(it + 1) % m] }
                vol = v ?: (Exact.PI * pairs.fold(Exact.ZERO) { t, (a, b) -> t + (b.second - a.second) * (a.first * a.first + a.first * b.first + b.first * b.first) } / 3)
                sur = s ?: (Exact.PI * pairs.fold(Exact.ZERO) { t, (a, b) -> t + (a.first + b.first) * Exact.root((b.first - a.first).pow(2) + (b.second - a.second).pow(2)) }) } } catch (_: ArithmeticException) { }
            val about = q.indices.map { q[it] to q[(it + 1) % m] }
            return Solid(name, ps, faces, skins, true, vol ?: Exact.of(Math.round(PI / 3 * about.sumOf { (a, b) -> (b.y - a.y) * (a.x * a.x + a.x * b.x + b.x * b.x) } * 1e6) / 1e6), sur ?: Exact.of(Math.round(PI * about.sumOf { (a, b) -> (a.x + b.x) * (a far b) } * 1e6) / 1e6), q.map { P(it.x, it.y - low) }) }

        /** Whether six squares on a grid, given as (column, row), fold up into a cube. */
        fun isNet(cells: Collection<Pair<Int, Int>>): Boolean = roll(cells).let { it.size == 6 && it.size == cells.size && it.values.distinct().size == 6 }
        /** Rolls a cube over the squares: which face (0 to 5) lands on each. Two squares with the same number would end up on top of each other. Squares it cannot reach are left out. */
        fun roll(cells: Collection<Pair<Int, Int>>): Map<Pair<Int, Int>, Int> { val all = cells.toSet(); val out = LinkedHashMap<Pair<Int, Int>, Int>(); if (all.isEmpty()) return out
            // A die as [down, up, north, south, east, west]
            fun go(c: Pair<Int, Int>, d: List<Int>) { if (c !in all || c in out) return; out[c] = d[0]; val (dn, up, n, s, e, w) = d
                go(c.first + 1 to c.second, listOf(e, w, n, s, up, dn)); go(c.first - 1 to c.second, listOf(w, e, n, s, dn, up)); go(c.first to c.second + 1, listOf(n, s, up, dn, e, w)); go(c.first to c.second - 1, listOf(s, n, dn, up, e, w)) }
            go(all.first(), listOf(0, 1, 2, 3, 4, 5)); return out }
        /** All different shapes made of [n] squares joined by whole sides (35 for six), each as (column, row). */
        fun squares(n: Int): List<Set<Pair<Int, Int>>> { fun norm(s: Collection<Pair<Int, Int>>) = s.minOf { it.first }.let { x -> val y = s.minOf { it.second }; s.map { it.first - x to it.second - y }.sortedWith(compareBy({ it.second }, { it.first })) }
            fun key(s: Collection<Pair<Int, Int>>) = generateSequence(s) { t -> t.map { -it.second to it.first } }.take(4).flatMap { t -> sequenceOf(t, t.map { -it.first to it.second }) }.map { norm(it) }.minBy { it.toString() }
            var all = setOf(listOf(0 to 0)); repeat(n - 1) { all = all.flatMap { s -> s.flatMap { (x, y) -> listOf(x + 1 to y, x - 1 to y, x to y + 1, x to y - 1) }.filter { it !in s }.distinct().map { key(s + it) } }.toSet() }
            return all.map { it.toSet() } }
    }
}
private operator fun <T> List<T>.component6() = this[5]

/** A solid laid flat in one piece. [flat] lists the faces (face i of the solid is flat[i]), [hinges] say how they hang together, the first face lying still. */
class Net(val flat: List<List<P>>, val hinges: List<Hinge>) {
    /** [face] swings about the side from [a] to [b] that it shares with [parent], by [bend] degrees until closed. */
    class Hinge(val face: Int, val parent: Int, val a: P, val b: P, val bend: Double)
    /** A number that is the same for nets that match when turned or flipped. */
    internal fun key(): Long { val all = flat.flatten(); val small = flat.minOf { area(it) } * 1.0001
        return flat.filter { area(it) <= small }.flatMap { f -> f.indices.flatMap { i -> val a = f[i]; val b = f[(i + 1) % f.size]; listOf(a to b, b to a).flatMap { (o, x) -> val u = (x - o).unit; listOf(1, -1).map { s -> all.sumOf { p -> val d = p - o; mix(Math.round((d dot u) * 1e4) * 1_000_003 + Math.round(s * (u cross d) * 1e4)) } } } } }.min() }
    private fun mix(v: Long): Long { var h = v * -7046029254386353131L; h = h xor (h ushr 32); h *= -4417276706812531889L; return h xor (h ushr 29) }
    /** Whether two of the flat faces lie over each other, so that it could not be cut from one sheet. */
    fun overlaps() = flat.indices.any { i -> (0 until i).any { j -> var q = if (signedArea(flat[i]) > 0) flat[i] else flat[i].reversed(); val c = if (signedArea(flat[j]) > 0) flat[j] else flat[j].reversed(); for (k in c.indices) if (q.isNotEmpty()) q = cut(q, c[k], c[(k + 1) % c.size]).first; q.isNotEmpty() && area(q) > 1e-6 * area(c) } }
    companion object {
        /** Any squares on a grid with hinges between them, to show what a wrong net does when it folds. */
        fun of(cells: Collection<Pair<Int, Int>>): Net { val all = cells.distinct(); val seen = arrayListOf(all[0]); val hinges = ArrayList<Hinge>(); fun sq(c: Pair<Int, Int>) = P(c.first, c.second).let { listOf(it, it + P(1, 0), it + P(1, 1), it + P(0, 1)) }
            var i = 0; while (i < seen.size) { val c = seen[i++]; for ((k, d) in listOf(0 to -1, 1 to 0, 0 to 1, -1 to 0).withIndex()) { val n = c.first + d.first to c.second + d.second; if (n in all && n !in seen) { seen += n; hinges += Hinge(all.indexOf(n), all.indexOf(c), sq(c)[k], sq(c)[(k + 1) % 4], 90.0) } } }
            return Net(all.map { sq(it) }, hinges) } }
}
/** The faces in space when the net is folded share [t] of the way: 0 flat on the table, 1 closed. Face i stays in place i. */
fun fold(net: Net, t: Double): List<List<V3>> { val by = net.hinges.associateBy { it.face }
    return net.flat.mapIndexed { i, f -> var ps = f.map { V3(it.x, it.y, 0.0) }; var h = by[i]
        while (h != null) { val left = ((h.b - h.a) cross (centroid(net.flat[h.face]) - h.a)) > 0; val (a, b) = if (left) h.a to h.b else h.b to h.a; val o = V3(a.x, a.y, 0.0); val d = V3(b.x - a.x, b.y - a.y, 0.0); val deg = h.bend * t; ps = ps.map { spin(it, o, d, deg) }; h = by[h.parent] }
        ps } }

/** The smallest outline round points, anticlockwise, without corners closer than [e] or lying within [e] of a straight side. */
fun hull(ps: List<P>, e: Double = 0.0): List<P> { val s = ps.sortedWith(compareBy({ it.x }, { it.y })).fold(ArrayList<P>()) { l, p -> if (l.takeLast(8).none { it.near(p, e) }) l += p; l }; if (s.size < 3) return s
    fun half(q: List<P>): List<P> { val h = ArrayList<P>(); for (p in q) { while (h.size > 1 && ((h.last() - h[h.size - 2]) cross (p - h.last())) <= e * (p far h[h.size - 2])) h.removeAt(h.size - 1); h += p }; return h.dropLast(1) }
    return half(s) + half(s.reversed()) }

/** Cuts any simple polygon into triangles, given as places in the list, each going round the same way as the polygon. */
fun ears(ps: List<P>): List<List<Int>> { val left = ps.indices.toMutableList(); val out = ArrayList<List<Int>>(); val s = if (signedArea(ps) > 0) 1 else -1
    while (left.size > 3) { val k = left.indices.firstOrNull { i -> val a = ps[left[(i + left.size - 1) % left.size]]; val b = ps[left[i]]; val c = ps[left[(i + 1) % left.size]]
            s * ((b - a) cross (c - b)) > 0 && left.none { j -> ps[j].let { p -> p != a && p != b && p != c && s * ((b - a) cross (p - a)) >= 0 && s * ((c - b) cross (p - b)) >= 0 && s * ((a - c) cross (p - c)) >= 0 } } } ?: 0
        out += listOf(left[(k + left.size - 1) % left.size], left[k], left[(k + 1) % left.size]); left.removeAt(k) }
    return out + listOf(left.toList()) }
