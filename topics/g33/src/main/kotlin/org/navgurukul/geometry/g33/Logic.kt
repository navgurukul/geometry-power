package org.navgurukul.geometry.g33

import org.navgurukul.geometry.core.geo.Blade
import org.navgurukul.geometry.core.geo.Drawn
import org.navgurukul.geometry.core.geo.Kind
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.Solid
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.core.geo.hull
import org.navgurukul.geometry.core.geo.kinds
import org.navgurukul.geometry.core.geo.reads
import org.navgurukul.geometry.core.geo.signedArea
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.geo.trueCorners
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** The wrong ideas, by their permanent ids. */
internal object Bug {
    const val KNOWN = "known-shape"; const val SEAT = "from-my-seat"; const val FRONT = "front-lines-only"; const val ROUND = "round-is-round"
    const val LEVEL = "no-slants"; const val SAME = "never-shrinks"; const val FLAG = "flag-is-all"; const val GAP = "gap-filled"
    val ALL = listOf(KNOWN, SEAT, FRONT, ROUND, LEVEL, SAME, FLAG, GAP)
}

/** What a cut face can be called here. Only one of these fits any cut. */
internal enum class Sort(val word: String, val a: String) {
    CIRCLE("circle", "a circle"), OVAL("oval", "an oval"), TRIANGLE("triangle", "a triangle"), SQUARE("square", "a square"), LONG("long rectangle", "a long rectangle"),
    FOUR("four sides, not square-cornered", "four sides without square corners"), FIVE("five sides", "five sides"), SIX("six sides", "six sides"),
    ARCH("one straight side, one curve", "one straight side and one curve"), TWO("two straight sides, two curves", "two straight sides and two curves"), NONE("no cut", "nothing")
}

internal enum class Form3(val word: String, val a: String, /** What people expect of it, whatever the cut. */ val usual: Sort) {
    BALL("ball", "a ball", Sort.CIRCLE), CAN("can", "a can", Sort.CIRCLE), CONE("cone", "a cone", Sort.TRIANGLE), CUBE("cube", "a cube", Sort.SQUARE), TENT("tent", "a tent", Sort.TRIANGLE), WEDGE("wedge", "a wedge", Sort.TRIANGLE),
    BOX("box", "a box", Sort.LONG), BAR("six-sided bar", "a six-sided bar", Sort.SIX);
    val round get() = this == BALL || this == CAN || this == CONE
}

/** A solid of ours, standing on the table: [w] wide, [h] high. A tent is a pyramid on a square, a wedge a prism on a triangle with sides [w]. */
internal data class Body(val form: Form3, val w: Double, val h: Double = w, val d: Double = w) {
    val solid: Solid by lazy { when (form) { Form3.BALL -> Solid.sphere(w / 2); Form3.CAN -> Solid.cylinder(w / 2, h); Form3.CONE -> Solid.cone(w / 2, h); Form3.CUBE -> Solid.cube(w); Form3.BOX -> Solid.box(w, d, h)
        Form3.TENT -> Solid.pyramidOn(w, w, h); Form3.WEDGE -> Solid.prism(3, w, h); Form3.BAR -> Solid.prism(6, w, h) } }
    val high get() = if (form == Form3.BALL) w else h
    companion object {
        /** The six that stand in the dark room and lie at the potato stall. */
        val SIX = listOf(Body(Form3.BALL, 6.0), Body(Form3.CAN, 5.0, 8.0), Body(Form3.CONE, 6.0, 8.0), Body(Form3.CUBE, 5.0), Body(Form3.TENT, 6.0, 6.0), Body(Form3.WEDGE, 5.0, 8.0)) }
}

/** One side of a cut face and the real face of the solid it lies on. */
internal class Side(val skin: Int, val ps: List<P>, val straight: Boolean) { val middle: P get() = if (straight) (ps.first() + ps.last()) / 2.0 else ps[ps.size / 2] }

/** A straight cut through a [solid]: its outline seen square-on, and which face gave which side. */
internal class Cut(val solid: Solid, val blade: Blade) {
    constructor(body: Body, blade: Blade) : this(body.solid, blade)
    /** Anticlockwise, in the blade's own plane. */
    val face: List<P> = if (solid.name != "sphere" && solid.corners.map { blade.side(it) }.let { d -> d.min() > -1e-6 * solid.reach || d.max() < 1e-6 * solid.reach }) emptyList() /* it only slides along the outside */ else solid.slice(blade).let { s -> if (s.size > 2 && signedArea(s) < 0) s.reversed() else s.toList() }
    val empty get() = face.size < 3
    val sides: List<Side> = if (face.size < 3) emptyList() else if (solid.name == "sphere") listOf(Side(solid.skins[0], face + face[0], false)) else read()
    private fun read(): List<Side> {
        // A round skin leaves straight sides only where the blade runs along it: down a can, or through the tip of a cone.
        val e = 1e-6 * solid.reach; val along = solid.round && (solid.name == "cylinder" && abs(blade.n.z) < 1e-6 || solid.name == "cone" && abs(blade.side(solid.corners.maxBy { it.z })) < e)
        val f = if (solid.round && !along) face else trueCorners(face, 1e-4)
        val on = f.indices.map { i -> skin(blade.lift((f[i] + f[(i + 1) % f.size]) / 2.0)) }; val wide = solid.skins.groupingBy { it }.eachCount()
        if (!solid.round || along) return f.indices.map { Side(on[it], listOf(f[it], f[(it + 1) % f.size]), true) }
        val start = f.indices.firstOrNull { on[it] != on[(it + f.size - 1) % f.size] } ?: return listOf(Side(on[0], f + f[0], false))
        val out = ArrayList<Side>(); var i = 0
        while (i < f.size) { val s = on[(start + i) % f.size]; val ps = arrayListOf(f[(start + i) % f.size]); while (i < f.size && on[(start + i) % f.size] == s) { i++; ps += f[(start + i) % f.size] }; out += Side(s, ps, (wide[s] ?: 1) == 1) }
        return out }
    /** The face a point of the surface lies on: the one whose plane it is furthest out of. */
    private fun skin(p: V3) = solid.skins[solid.faces.indices.maxBy { (p - solid.corners[solid.faces[it][0]]) dot normals[it] }]
    private val normals get() = Normals.of(solid)
    val straight get() = sides.count { it.straight }
    val curves get() = sides.count { !it.straight }
    /** The faces it touches, each once. */
    val skins: Set<Int> by lazy { sides.map { it.skin }.toSet() }
    val sort: Sort by lazy { when { empty -> Sort.NONE; curves > 0 -> when (straight) { 0 -> if (stretch(face) < ROUNDISH) Sort.CIRCLE else Sort.OVAL; 1 -> Sort.ARCH; else -> Sort.TWO }; else -> named(sides.map { it.ps[0] }) } }
    val sum: String get() = tally(straight, curves)
    companion object {
        /** Longer than this many times its width, and an outline is an oval to the eye as well. */ const val ROUNDISH = 1.04
        fun tally(straight: Int, curves: Int) = listOfNotNull(if (straight > 0) "$straight ${if (curves > 0) "straight " else ""}side${if (straight == 1) "" else "s"}" else null, if (curves > 0) "$curves curve${if (curves == 1) "" else "s"}" else null).joinToString(" and ")
        /** Length over width of an outline, turned every way. */
        fun stretch(ps: List<P>): Double { val w = (0 until 36).map { k -> val u = P.polar(1.0, k * 5.0); ps.maxOf { it dot u } - ps.minOf { it dot u } }; return w.max() / w.min().coerceAtLeast(1e-9) }
        fun named(ps: List<P>, slack: Double = 0.05): Sort = when (ps.size) { 3 -> Sort.TRIANGLE
            4 -> { val k = kinds(ps, slack); val a = ps[0] far ps[1]; val b = ps[1] far ps[2]; if (Kind.RECTANGLE !in k) Sort.FOUR else if (maxOf(a, b) / minOf(a, b) < 1.06) Sort.SQUARE else Sort.LONG }
            5 -> Sort.FIVE; 6 -> Sort.SIX; else -> Sort.NONE }
    }
}
private object Normals { private val kept = java.util.WeakHashMap<Solid, List<V3>>(); @Synchronized fun of(s: Solid) = kept.getOrPut(s) { s.faces.indices.map { s.normal(it) } } }
internal fun normalsOf(s: Solid): List<V3> = Normals.of(s)

/** Where someone stands: the way to their eye, with what is right and up for them. */
internal class Seat(val turn: Double, val lift: Double) { private val t = turn * PI / 180; private val l = lift * PI / 180
    val right = V3(cos(t), sin(t), 0.0); val toward = V3(sin(t) * cos(l), -cos(t) * cos(l), sin(l)); val up = toward cross right
    fun flat(p: V3) = P(p dot right, p dot up)
    /** Whether a real face is turned to this eye. */
    fun faces(s: Solid, skin: Int): Boolean { val n = normalsOf(s); return s.skins.indices.any { s.skins[it] == skin && (n[it] dot toward) > 1e-6 } } }

/** A move of a whole solid in space: turned, then shifted. */
internal class Rig(val x: V3, val y: V3, val z: V3, val o: V3) {
    fun way(v: V3) = x * v.x + y * v.y + z * v.z
    fun at(p: V3) = way(p) + o
    fun backWay(v: V3) = V3(v dot x, v dot y, v dot z)
    fun back(p: V3) = backWay(p - o)
    fun then(r: Rig) = Rig(r.way(x), r.way(y), r.way(z), r.at(o))
    fun back(b: Blade) = Blade(back(b.at), backWay(b.n))
    /** This turn as an axis and degrees. */
    private val round: Pair<V3, Double> get() { val c = ((x.x + y.y + z.z - 1) / 2).coerceIn(-1.0, 1.0); val deg = acos(c) * 180 / PI; val a = V3(y.z - z.y, z.x - x.z, x.y - y.x)
        if (a.len > 1e-6) return a.unit to deg
        if (c > 0) return V3.Z to 0.0
        // Half a turn: the axis is what stays put.
        return listOf(V3.X, V3.Y, V3.Z).map { it + way(it) }.maxBy { it.len }.unit to 180.0 }
    /** Part of the way there: 0 is not moved, 1 is all of it. */
    fun part(t: Double): Rig { val (a, d) = round; return turn(a, d * t).let { Rig(it.x, it.y, it.z, o * t) } }
    /** Part of this turn, with the place [p] staying where it is. */
    fun share(t: Double, p: V3): Rig { val (a, d) = round; return turn(a, d * t, p) }
    companion object { val STAY = Rig(V3.X, V3.Y, V3.Z, V3.O)
        fun turn(axis: V3, deg: Double, about: V3 = V3.O): Rig { fun w(v: V3) = spin(v, V3.O, axis, deg)
            return Rig(w(V3.X), w(V3.Y), w(V3.Z), about - w(about)) }
        fun shift(o: V3) = Rig(V3.X, V3.Y, V3.Z, o)
        /** Turns the three directions [a] into the three [b], and the place [from] into [to]. */
        fun carry(a: List<V3>, b: List<V3>, from: V3, to: V3): Rig { fun w(v: V3) = b[0] * (v dot a[0]) + b[1] * (v dot a[1]) + b[2] * (v dot a[2])
            return Rig(w(V3.X), w(V3.Y), w(V3.Z), to - w(from)) } }
}

// ------------------------------------------------ a wire drawn across what the eye sees

/** A place on the outline that the wire likes to catch: corners, middles and quarter marks. */
internal class Mark(val at: P, val across: Int, val up: Int) { val says get() = "Mark $across across, $up up" }

/** What an eye at table height sees of a solid, and how a wire across it becomes a blade that goes straight away from us. Places are measured from the solid's [about], right and up. */
internal class Edge(points: List<V3>, turn: Double, val about: V3) {
    val seat = Seat(turn, 0.0)
    val outline: List<P> = hull(points.map { seat.flat(it - about) }, 1e-6)
    private val lo = P(outline.minOf { it.x }, outline.minOf { it.y }); private val hi = P(outline.maxOf { it.x }, outline.maxOf { it.y })
    private fun mark(p: P) = Mark(p, Math.round(100 * (p.x - lo.x) / (hi.x - lo.x)).toInt(), Math.round(100 * (p.y - lo.y) / (hi.y - lo.y)).toInt())
    val marks: List<Mark> = (if (outline.size > 12) List(16) { k -> val u = P.polar(1.0, k * 22.5); val c = (lo + hi) / 2.0; c + u * ((hi.x - lo.x) / 2) }
        else outline.indices.flatMap { i -> val a = outline[i]; val b = outline[(i + 1) % outline.size]; listOf(0.0, 0.25, 0.5, 0.75).map { a + (b - a) * it } }).map(::mark)
    /** Where the endless line through [a] and [b] goes into the outline and out of it, in the order drawn; null when it misses. */
    fun through(a: P, b: P): Pair<P, P>? { val d = b - a; if (d.len < 1e-9) return null; val hits = ArrayList<Double>()
        for (i in outline.indices) { val u = outline[i]; val v = outline[(i + 1) % outline.size]; val s = d cross (u - a); val t = d cross (v - a); if (s * t < 0 || s == 0.0) { val p = if (s == 0.0) u else u + (v - u) * (s / (s - t)); hits += ((p - a) dot d) / (d dot d) } }
        if (hits.size < 2 || hits.max() - hits.min() < 1e-6) return null; return a + d * hits.min() to a + d * hits.max() }
    private fun catch(p: P, by: Double) = marks.minBy { it.at far p }.at.takeIf { it far p <= by }
    /** The wire as it settles: ends within [by] of a mark go to it, and what is within 4° of level or upright becomes so. */
    fun settle(a: P, b: P, by: Double): Pair<P, P>? { val (p, q) = through(a, b) ?: return null; val s = catch(p, by); val t = catch(q, by); var u = s ?: p; var v = t ?: q; if (u far v < 1e-6) { u = p; v = q }
        val d = v - u; val level = abs(d.y) < abs(d.x) * 0.07; val upright = abs(d.x) < abs(d.y) * 0.07; if (!level && !upright || s != null && t != null) return keep(u, v)
        val on = if (s != null) u else if (t != null) v else (u + v) / 2.0; return through(on - (if (level) P(1, 0) else P(0, 1)) * if (if (level) d.x > 0 else d.y > 0) 1.0 else -1.0, on)?.let { keep(it.first, it.second) } }
    /** Null when the wire would only slide along the outside. */
    private fun keep(u: P, v: P): Pair<P, P>? { val d = v - u; val off = outline.map { (d cross (it - u)) / d.len }; return if (off.max() < 1e-6 || off.min() > -1e-6) null else u to v }
    fun place(p: P) = about + seat.right * p.x + V3.Z * p.y
    /** The blade along the wire from [a] to [b] and straight away from us. It points up, or to the right when it stands. */
    fun blade(a: P, b: P): Blade { val n = seat.toward cross (seat.right * (b.x - a.x) + V3.Z * (b.y - a.y)).unit; val up = if (abs(n.z) > 1e-9) n.z > 0 else (n dot seat.right) > 0; return Blade(place(a), if (up) n else -n) }
}

// ------------------------------------------------ what a finger drew

/** A drawn outline, by its sides and curves only: never by how neat it is. [also] is the same ink seen as one round line, when it can be. */
internal class Sketched(val straight: Int, val curves: Int, /** Longer than wide, for a drawing with no straight side. */ val long: Double = 1.0, /** How far its corners are from square, when it has four sides. */ val lean: Double = 0.0, val outline: List<P> = emptyList(), val also: Sketched? = null, /** The ink itself, all the way round. */ val line: List<P> = emptyList(), /** Set when an outline was chosen, not drawn: then there is nothing to be kind about. */ val chosen: Sort? = null) {
    val sum get() = Cut.tally(straight, curves)
    /** The same sort of face as [c], as far as a drawing can tell. */
    fun fits(c: Cut): Boolean { last?.let { (k, ok) -> if (k === c) return ok }; val ok = if (chosen != null) chosen == c.sort else !c.empty && (fits(c.sort, c.straight, c.curves, Cut.stretch(c.face)) || Follow.sides(line, c)); last = c to ok; return ok }
    private var last: Pair<Cut, Boolean>? = null
    fun fits(sort: Sort, straight: Int, curves: Int, stretch: Double): Boolean = this.straight == straight && this.curves == curves && when (sort) { Sort.SQUARE, Sort.LONG -> lean < 15; Sort.FOUR -> lean > SQUARISH; Sort.CIRCLE -> long < 1.33; Sort.OVAL -> long > minOf(1.12, stretch - 0.05); else -> true } || also?.fits(sort, straight, curves, stretch) == true
    /** The nearest name. */
    val sort get() = if (chosen != null) chosen else when { curves > 0 && straight == 0 -> if (long < 1.22) Sort.CIRCLE else Sort.OVAL; curves > 0 -> if (straight == 1) Sort.ARCH else Sort.TWO; straight == 4 -> if (lean >= 15) Sort.FOUR else if (oblong(outline) < 1.25) Sort.SQUARE else Sort.LONG; else -> when (straight) { 3 -> Sort.TRIANGLE; 5 -> Sort.FIVE; 6 -> Sort.SIX; else -> Sort.NONE } }
    companion object {
        /** Four corners drawn squarer than this do not lean. */ const val SQUARISH = 8.0
        /** Reads strokes. Null when they do not close round a shape. */
        fun of(strokes: List<List<P>>): Sketched? { val ink = strokes.filter { it.size > 1 }; if (ink.isEmpty()) return null; val all = reads(ink, shut = 0.2); val best = all.first(); val mine = Walk.of(joined(ink))
            val round = best as? Drawn.Round; val poly = all.firstOrNull { it is Drawn.Poly && it.closed && it.ps.size in 3..8 } as? Drawn.Poly
            val kit = if (round != null) Sketched(0, 1, 1 / round.oval.coerceAtLeast(0.1), outline = round.tidy()) else if (best === poly && poly != null) flat(poly.ps) else null
            // A line of my own reading that is all corners and straight sides: the kit places its corners better.
            val ps = joined(ink); fun Sketched.on() = Sketched(straight, curves, long, lean, outline, also, ps)
            return (if (mine == null) kit else if (kit == null) (if (mine.curves == 0 && poly != null && poly.ps.size == mine.straight) flat(poly.ps) else mine) else if (mine.curves == 0 && kit.straight == mine.straight) kit else Sketched(mine.straight, mine.curves, mine.long, mine.lean, mine.outline, kit.takeIf { it.curves == 1 && it.straight == 0 }))?.on() }
        /** One line from several strokes, each going on from the end nearest to where the last one stopped. */
        private fun joined(ink: List<List<P>>): List<P> { val left = ink.toMutableList(); val out = ArrayList(left.removeAt(0)); while (left.isNotEmpty()) { val e = out.last(); val n = left.minBy { minOf(it.first() far e, it.last() far e) }; left.remove(n); out += if ((n.first() far e) <= (n.last() far e)) n else n.reversed() }; return out }
        fun flat(ps: List<P>) = Sketched(ps.size, 0, lean = if (ps.size == 4) offSquare(ps) else 0.0, outline = ps)
        private fun offSquare(q: List<P>) = q.indices.maxOf { abs(angle(q[(it + 3) % 4], q[it], q[(it + 1) % 4]) - 90) }
        fun ofFace(c: Cut) = if (c.curves == 0 && !c.empty) flat(c.sides.map { it.ps[0] }) else Sketched(c.straight, c.curves, if (c.empty) 1.0 else Cut.stretch(c.face), outline = c.face)
        private fun oblong(ps: List<P>) = if (ps.size != 4) 1.0 else ((ps[0] far ps[1]) + (ps[2] far ps[3])).let { a -> val b = (ps[1] far ps[2]) + (ps[3] far ps[0]); maxOf(a, b) / minOf(a, b).coerceAtLeast(1e-9) }
    }
}

/** Walks once round a closed line: a place where it turns sharply is a corner, and between corners it runs straight or bends. */
internal object Walk {
    const val N = 96
    fun even(ps: List<P>): List<P>? { val q = ps + ps[0]; val at = DoubleArray(q.size); for (i in 1 until q.size) at[i] = at[i - 1] + (q[i - 1] far q[i]); val all = at.last(); if (all < 1e-9) return null; var k = 0
        return List(N) { i -> val s = all * i / N; while (k < q.size - 2 && at[k + 1] < s) k++; val d = at[k + 1] - at[k]; if (d < 1e-12) q[k] else q[k] + (q[k + 1] - q[k]) * ((s - at[k]) / d) } }
    /** Null when it does not come back to where it began. */
    fun of(line: List<P>): Sketched? { if (line.size < 3) return null; val size = hypot(line.maxOf { it.x } - line.minOf { it.x }, line.maxOf { it.y } - line.minOf { it.y }); if (size < 1e-9 || (line.first() far line.last()) > 0.22 * size) return null
        val raw = even(line) ?: return null; val ps = List(N) { (raw[(it + N - 1) % N] + raw[it] + raw[(it + 1) % N]) / 3.0 }
        fun bend(i: Int, k: Int): Double { val a = ps[(i + N - k) % N]; val b = ps[i]; val c = ps[(i + k) % N]; return if (a.near(b, 1e-9) || b.near(c, 1e-9)) 0.0 else 180 - angle(a, b, c) }
        val near = DoubleArray(N) { bend(it, 5) }; val wide = DoubleArray(N) { i -> val u = ps[(i + N - 5) % N] - ps[(i + N - 10) % N]; val v = ps[(i + 10) % N] - ps[(i + 5) % N]; if (u.len < 1e-9 || v.len < 1e-9) 0.0 else angle(u, P.O, v) }
        // A corner turns at once; a curve turns twice as far over twice the way.
        val corners = (0 until N).filter { i -> near[i] > 26 && near[i] > 0.70 * wide[i] && (1..5).all { near[i] >= near[(i + it) % N] && near[i] >= near[(i + N - it) % N] } }.fold(ArrayList<Int>()) { l, i -> if (l.isEmpty() || i - l.last() > 5) l += i; l }
        if (corners.size > 1 && corners.first() + N - corners.last() <= 5) corners.removeAt(corners.size - 1)
        if (corners.size < 2) return Sketched(0, 1, Cut.stretch(ps), outline = ps)
        var straight = 0; var curves = 0
        for ((j, a) in corners.withIndex()) { val b = corners[(j + 1) % corners.size].let { if (it <= a) it + N else it }; val u = ps[a]; val v = ps[b % N]; val chord = u far v; val sag = (a..b).maxOf { if (chord < 1e-9) 1.0 else gapToPiece(ps[it % N], u, v) }; if (chord > 1e-9 && sag < 0.075 * chord) straight++ else curves++ }
        val at = corners.map { ps[it] }; return if (curves == 0 && at.size > 2) Sketched.flat(at) else Sketched(straight, curves, Cut.stretch(ps), outline = ps) }
}

/** Holds a drawn line against the face it should be: can it be split into just these straight sides and curves, with a real corner wherever two meet?
 *  Blunt corners and short sides fool a reading from nothing, and a true drawing must never be called something else. */
internal object Follow {
    private const val N = Walk.N
    fun sides(line: List<P>, c: Cut): Boolean { if (line.size < 3 || c.empty || c.straight == 0) return false; val size = hypot(line.maxOf { it.x } - line.minOf { it.x }, line.maxOf { it.y } - line.minOf { it.y }); if (size < 1e-9 || (line.first() far line.last()) > 0.22 * size) return false
        val raw = Walk.even(line) ?: return false; val ps = List(N) { (raw[(it + N - 1) % N] + raw[it] * 2.0 + raw[(it + 1) % N]) / 4.0 }
        return if (c.curves > 0) { val far = c.face.let { f -> hypot(f.maxOf { it.x } - f.minOf { it.x }, f.maxOf { it.y } - f.minOf { it.y }) }; curved(ps, size, c.sides.filter { it.straight }.map { (it.ps.first() far it.ps.last()) / far }.sortedDescending()) } else flat(ps, size, c.straight)?.let { q -> c.straight != 4 || Sketched.flat(q).lean.let { if (c.sort == Sort.FOUR) it > Sketched.SQUARISH else it < 15 } } == true }
    /** How far the line strays from the straight way between two of its places. */
    private fun stray(ps: List<P>, i: Int, j: Int): Double { val a = ps[i % N]; val b = ps[j % N]; var m = 0.0; for (k in i + 1 until j) m = maxOf(m, gapToPiece(ps[k % N], a, b)); return m }
    private fun turn(u: P, v: P) = if (u.len < 1e-9 || v.len < 1e-9) 0.0 else angle(u, P.O, v)
    /** The [n] corners between which the line runs straight, or null. A smaller [kind] asks for straighter sides. */
    private fun flat(ps: List<P>, size: Double, n: Int, kind: Double = 1.0): List<P>? {
        fun bend(i: Int) = turn(ps[i] - ps[(i + N - 5) % N], ps[(i + 5) % N] - ps[i])
        val s = (0 until N).maxBy { bend(it) }; val cost = Array(N) { i -> DoubleArray(N + 1) { j -> if (j <= i || j - i > N * 2 / 3) 1e9 else stray(ps, s + i, s + j).let { it * it } } }
        val best = Array(n + 1) { DoubleArray(N + 1) { 1e9 } }; val from = Array(n + 1) { IntArray(N + 1) }; best[0][0] = 0.0
        for (k in 1..n) for (j in 1..N) for (i in 0 until j) { val v = best[k - 1][i] + cost[i][j]; if (v < best[k][j]) { best[k][j] = v; from[k][j] = i } }
        val at = ArrayList<Int>(); var j = N; for (k in n downTo 1) { j = from[k][j]; at.add(0, j) }; val q = at.map { ps[(s + it) % N] }
        for (k in 0 until n) { val a = q[k]; val b = q[(k + 1) % n]; val c = q[(k + 2) % n]; val far = a far b; val off = stray(ps, s + at[k], s + if (k + 1 < n) at[k + 1] else N)
            if (far < 0.07 * size || off > kind * (if (n < 6) maxOf(0.07 * far, 0.022 * size) else maxOf(0.062 * far, 0.0195 * size)) || turn(b - a, c - b) < 20) return null }
        return q }
    /** Whether straight sides about as long as [shares] of the whole, the longest first and each with a corner at both ends, leave only smooth curves between them. */
    private fun curved(ps: List<P>, size: Double, shares: List<Double>): Boolean { val n = shares.size
        class Bit(val i: Int, val j: Int) { val far = ps[i] far ps[j % N] }
        fun run(i: Int, j: Int) = ps[(j + N) % N] - ps[(i + N) % N]
        val bits = ArrayList<Bit>(); for (i in 0 until N) for (len in 6..N * 6 / 10) { val b = Bit(i, i + len); if (b.far < 0.65 * shares.last() * size || stray(ps, i, i + len) > maxOf(0.045 * b.far, 0.014 * size)) continue
            val k = minOf(6, len / 2); if (turn(run(i - 6, i - 1), run(i + 1, i + k)) < 33 || turn(run(b.j - k, b.j - 1), run(b.j + 1, b.j + 6)) < 33) continue; bits += b }
        val used = ArrayList<Bit>(); for (b in bits.sortedByDescending { it.far }) { if (used.size == n) break; if (b.far >= 0.65 * shares[used.size] * size && used.none { u -> (1 until b.j - b.i).any { k -> (b.i + k - u.i + N) % N in 0 until u.j - u.i } || (1 until u.j - u.i).any { k -> (u.i + k - b.i + N) % N in 0 until b.j - b.i } }) used += b }
        if (used.size < n || (3..if (n == 1) 6 else 5).any { flat(ps, size, it, if (it < 6) 0.62 else 0.70) != null }) return false; val round = used.sortedBy { it.i }
        return round.indices.all { k -> val a = round[k].j; var b = round[(k + 1) % n].i; while (b <= a) b += N; val far = ps[a % N] far ps[b % N]; b - a > 5 && stray(ps, a, b) > 0.055 * maxOf(far, 0.1 * size) && !cornered(ps, a, b, size) } }
    /** A stretch made of two or three straight pieces is no curve. */
    private fun cornered(ps: List<P>, a: Int, b: Int, size: Double): Boolean { val sag = stray(ps, a, b); val two = minOf(0.018 * size, 0.15 * sag); val three = minOf(0.018 * size, 0.06 * sag)
        for (i in a + 4..b - 4) { val first = stray(ps, a, i); if (first <= two && stray(ps, i, b) <= two) return true; if (first <= three) for (j in i + 4..b - 4) { if (stray(ps, i, j) > three) break; if (stray(ps, j, b) <= three) return true } }; return false }
}

// ------------------------------------------------ which solid can give which face

internal object Gives {
    /** Every sort of face one straight cut of this solid can open. Checked against thousands of random cuts in LogicTest. */
    fun of(b: Body): Set<Sort> = when (b.form) {
        Form3.BALL -> setOf(Sort.CIRCLE)
        Form3.CAN -> setOf(Sort.CIRCLE, Sort.OVAL, Sort.ARCH, Sort.TWO, Sort.LONG) + if (b.w >= b.h) setOf(Sort.SQUARE) else emptySet()
        Form3.CONE -> setOf(Sort.CIRCLE, Sort.OVAL, Sort.ARCH, Sort.TRIANGLE)
        Form3.CUBE, Form3.BOX -> setOf(Sort.TRIANGLE, Sort.SQUARE, Sort.LONG, Sort.FOUR, Sort.FIVE, Sort.SIX)
        Form3.TENT -> setOf(Sort.SQUARE, Sort.TRIANGLE, Sort.FOUR, Sort.FIVE)
        Form3.WEDGE -> setOf(Sort.TRIANGLE, Sort.LONG, Sort.FOUR, Sort.FIVE) + if (b.w >= b.h) setOf(Sort.SQUARE) else emptySet()
        Form3.BAR -> setOf(Sort.TRIANGLE, Sort.SQUARE, Sort.LONG, Sort.FOUR, Sort.FIVE, Sort.SIX) }
    /** True when only a slanting blade can do it. */
    fun slanted(b: Body, s: Sort) = when (b.form) { Form3.BALL -> false; Form3.CAN -> s in setOf(Sort.OVAL, Sort.ARCH, Sort.TWO); Form3.CONE -> s == Sort.OVAL; Form3.CUBE, Form3.BOX -> s in setOf(Sort.TRIANGLE, Sort.FOUR, Sort.FIVE, Sort.SIX); Form3.TENT -> s == Sort.FIVE; Form3.WEDGE -> s in setOf(Sort.FOUR, Sort.FIVE); Form3.BAR -> s in setOf(Sort.TRIANGLE, Sort.FOUR, Sort.FIVE) }
    /** Why not, in one short sentence. */
    fun whyNot(b: Body, s: Sort): String = when { b.form == Form3.BALL -> "Every cut of a ball is a circle."
        !b.form.round && s in listOf(Sort.CIRCLE, Sort.OVAL, Sort.ARCH, Sort.TWO) -> "Every face is flat, and a flat face leaves no curve."
        !b.form.round && s == Sort.SIX -> "It has ${b.solid.faceCount} faces, and each leaves one side at most."
        b.form == Form3.CAN && s == Sort.SQUARE -> "Cut upright it is ${num(b.h)} tall and at most ${num(b.w)} wide."
        b.form == Form3.CAN -> "Cut upright it gives four sides. Any other way the skin leaves a curve."
        b.form == Form3.CONE -> "A cut without a curve goes through the tip, and gives a triangle."
        b.form == Form3.TENT && s == Sort.LONG -> "Four square corners come only from a level cut, and that is a square."
        b.form == Form3.WEDGE && s == Sort.SQUARE -> "Four square corners need an upright cut: ${num(b.h)} tall, at most ${num(b.w)} wide."
        else -> "Its faces do not allow it." }
}
internal fun String.cap() = replaceFirstChar { it.uppercase() }
internal fun num(v: Double): String { val r = Math.round(v * 10) / 10.0; return if (r == Math.rint(r)) "${r.toLong()}" else "$r" }

/** How wide a level cut is, [z] above the floor. */
internal fun widthAt(b: Body, z: Double): Double = when (b.form) { Form3.CONE, Form3.TENT -> b.w * (b.h - z) / b.h; Form3.BALL -> 2 * sqrt((b.w * b.w / 4 - (z - b.w / 2) * (z - b.w / 2)).coerceAtLeast(0.0)); else -> b.w }

// ------------------------------------------------ once round a box

/** A box cut by a wire that meets its upright edges [a] (front left), [b] (front right) and [c] (back right) that high up. */
internal class Lap(val a: Double, val b: Double, val c: Double, val w: Double = 6.0, val deep: Double = 5.0, val h: Double = 8.0) {
    /** Facing sides run the same way, so what the front climbs, the back climbs too. */
    val d = a + c - b
    val solid: Solid by lazy { Solid.box(w, deep, h) }
    val blade: Blade by lazy { val x = w / 2; val y = deep / 2; val p = V3(-x, -y, a); val q = V3(x, -y, b); val r = V3(x, y, c); Blade.through(p, q, r).let { if (it.n.z < 0) Blade(it.at, -it.n) else it } }
    val cut: Cut by lazy { Cut(solid, blade) }
    val heights get() = listOf(a, b, c, d)
}

// ------------------------------------------------ a flag on a pencil

/** A flat paper flag beside a stick at x = 0. [ps] is its outline. */
internal class Flag(ps: List<P>) { val ps: List<P> = if (signedArea(ps) < 0) ps.reversed() else ps
    val wide = ps.maxOf { it.x } - ps.minOf { it.x }; val gap = ps.minOf { it.x }; val tall = ps.maxOf { it.y } - ps.minOf { it.y }
    /** The widest it sweeps, all the way across. */ val across = 2 * ps.maxOf { it.x }
    val hole = 2 * gap
    val solid: Solid by lazy { Solid.spun(ps) }
    companion object { fun rect(w: Double, h: Double, gap: Double = 0.0) = Flag(listOf(P(gap, 0.0), P(gap + w, 0.0), P(gap + w, h), P(gap, h)))
        /** A right triangle: [out] along the floor, [up] along the stick. */ fun tri(out: Double, up: Double) = Flag(listOf(P(0, 0), P(out, 0.0), P(0.0, up)))
        /** A pot from its widths at heights, bottom to top. */ fun pot(line: List<P>) = Flag(listOf(P(0.0, line.first().y)) + line + P(0.0, line.last().y)) }
}
/** How far out from the stick a drawn line goes at height [y]; null where it was not drawn. */
internal fun reachAt(line: List<P>, y: Double): Double? = line.zipWithNext().mapNotNull { (p, q) -> if ((p.y - y) * (q.y - y) > 0) null else if (p.y == q.y) maxOf(p.x, q.x) else p.x + (q.x - p.x) * (y - p.y) / (q.y - p.y) }.maxOrNull()
/** How a drawn half-outline compares with a pot: its mean error in centimetres, and the same against a line twice as far out. */
internal class PotFit(val pot: Flag, line: List<P>) { private val top = pot.tall; private val hs = List(12) { top * (it + 0.5) / 12 }; private fun want(y: Double) = reachAt(pot.ps, y) ?: 0.0
    val covered = hs.count { reachAt(line, it) != null } / 12.0
    val off = hs.sumOf { y -> abs((reachAt(line, y) ?: 0.0) - want(y)) } / 12
    val offTwice = hs.sumOf { y -> abs((reachAt(line, y) ?: 0.0) - 2 * want(y)) } / 12
    val worst = hs.maxOf { y -> abs((reachAt(line, y) ?: 0.0) - want(y)) }
    fun good(slack: Double) = covered > 0.8 && off <= slack && worst <= 1.6 * slack
    val doubled get() = covered > 0.8 && offTwice < off * 0.6 }

// ------------------------------------------------ the corner cut of a cube

/** A corner sliced off a cube [a], [b] and [c] along its three edges. The corner on edge a is the one with the biggest angle when a is shortest. */
internal class Shave(val a: Double, val b: Double, val c: Double) { val ab2 = a * a + b * b; val bc2 = b * b + c * c; val ca2 = c * c + a * a
    private fun corner(near1: Double, near2: Double, far: Double) = acos(((near1 + near2 - far) / (2 * sqrt(near1 * near2))).coerceIn(-1.0, 1.0)) * 180 / PI
    val atA = corner(ab2, ca2, bc2); val atB = corner(ab2, bc2, ca2); val atC = corner(bc2, ca2, ab2); val biggest = maxOf(atA, atB, atC) }

// ------------------------------------------------ One Cut Each

internal data class Order(val sort: Sort, /** Across, in centimetres, when the order says so. */ val wide: Double? = null) { val say get() = if (wide == null) sort.word else "${sort.word}, ${num(wide)} cm wide" }

internal class Page(val potatoes: List<Body>, val orders: List<Order>) {
    /** Which order each potato serves, for every sharing that works. Two orders alike count as one. */
    val ways: List<List<Int>> by lazy { val out = LinkedHashMap<List<Order>, List<Int>>(); val can = potatoes.map { p -> orders.map { can(p, it) } }
        fun go(i: Int, used: Int, l: List<Int>) { if (i == potatoes.size) { out.putIfAbsent(l.map { orders[it] }, l); return }; for (o in orders.indices) if (used shr o and 1 == 0 && can[i][o]) go(i + 1, used or (1 shl o), l + o) }
        go(0, 0, emptyList()); out.values.toList() }
    /** Whether the orders [open] can still be served by the potatoes [left]. */
    fun hope(left: List<Int>, open: List<Int>): Boolean { if (open.isEmpty()) return true; val o = open.first(); return left.any { p -> can(potatoes[p], orders[o]) && hope(left - p, open - o) } }
    companion object {
        fun can(b: Body, o: Order): Boolean { if (o.sort !in Gives.of(b)) return false; val w = o.wide ?: return true
            return when (b.form) { Form3.BALL -> w <= b.w + 1e-9; Form3.CONE, Form3.TENT -> w < b.w - 1e-9; else -> abs(w - b.w) < 1e-9 } }
        /** Whether a finished cut is what the order asked for. */
        fun meets(c: Cut, o: Order) = c.sort == o.sort && (o.wide == null || abs(wide(c) - o.wide) <= 0.35)
        fun wide(c: Cut) = c.face.maxOf { it.x } - c.face.minOf { it.x }
        val SORTS = listOf(Sort.CIRCLE, Sort.OVAL, Sort.TRIANGLE, Sort.SQUARE, Sort.SIX, Sort.LONG, Sort.FIVE, Sort.ARCH)
        private fun <T> picks(l: List<T>, k: Int): List<List<T>> = if (k == 0) listOf(emptyList()) else if (l.size < k) emptyList() else picks(l.drop(1), k - 1).map { listOf(l[0]) + it } + picks(l.drop(1), k)
        /** Every page of [n] different potatoes and [n] different orders with exactly one sharing. */
        fun all(n: Int): List<Page> = kept.getOrPut(n) { picks(Body.SIX, n).flatMap { ps -> picks(SORTS.map { Order(it) }, n).map { Page(ps, it) } }.filter { it.ways.size == 1 } }
        private val kept = java.util.concurrent.ConcurrentHashMap<Int, List<Page>>()
        /** Pages with widths: circles and squares say how wide, only as wide as a cut in the middle or half-way up gives. */
        fun sized(n: Int): List<Page> = all(n).ifEmpty { emptyList() }.let { wides.getOrPut(n) { val o = SORTS.map { Order(it) } + listOf(3.0, 5.0, 6.0).map { Order(Sort.CIRCLE, it) } + listOf(3.0, 5.0).map { Order(Sort.SQUARE, it) } - setOf(Order(Sort.CIRCLE), Order(Sort.SQUARE))
            picks(Body.SIX, n).flatMap { ps -> picks(o, n).filter { l -> l.any { it.wide != null } }.map { Page(ps, it) } }.filter { it.ways.size == 1 && it.easy } } }
        private val wides = java.util.concurrent.ConcurrentHashMap<Int, List<Page>>()
        /** Pages where two orders are the same. */
        fun alike(n: Int): List<Page> = twins.getOrPut(n) { picks(Body.SIX, n).flatMap { ps -> picks(SORTS.map { Order(it) }, n - 1).flatMap { l -> l.map { l + it } }.map { Page(ps, it) } }.filter { it.ways.size == 1 } }
        private val twins = java.util.concurrent.ConcurrentHashMap<Int, List<Page>>()
        /** A page for how the learner is doing: more potatoes, then widths, then two orders alike. [round] is how many pages came before. */
        fun make(rng: Random, step: Int): Page { val l = when (step) { 0 -> all(3); 1 -> all(4); 2 -> all(5); 3 -> sized(4); 4 -> alike(5); else -> if (rng.nextBoolean()) all(6) else sized(5) }
            val hard = l.filter { it.greedy() > 0 }.ifEmpty { l }; val p = hard.random(rng); return Page(p.potatoes.shuffled(rng), p.orders.shuffled(rng)) }
    }
    /** How many potatoes would be spent badly by giving each its usual shape. */
    fun greedy(): Int { val w = ways.firstOrNull() ?: return 0; return potatoes.indices.count { i -> val u = potatoes[i].form.usual; orders.any { it.sort == u && it.wide == null } && orders[w[i]].sort != u } }
    /** Only cuts in the middle or half-way up are needed. */
    val easy: Boolean get() { val w = ways.firstOrNull() ?: return false; return potatoes.indices.all { i -> val o = orders[w[i]]; val b = potatoes[i]; o.wide == null || when (b.form) { Form3.BALL -> o.wide == b.w; Form3.CONE, Form3.TENT -> o.wide == b.w / 2; else -> true } } }
}
