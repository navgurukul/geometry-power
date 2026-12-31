package org.navgurukul.geometry.core.geo

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/** A point (or a step) in the plane. y grows UP, as on paper; the kit's Plot turns it over for the screen. Angles are in degrees, anticlockwise. */
data class P(val x: Double, val y: Double) {
    constructor(x: Number, y: Number) : this(x.toDouble(), y.toDouble())
    operator fun plus(o: P) = P(x + o.x, y + o.y)
    operator fun minus(o: P) = P(x - o.x, y - o.y)
    operator fun times(k: Double) = P(x * k, y * k)
    operator fun div(k: Double) = P(x / k, y / k)
    operator fun unaryMinus() = P(-x, -y)
    infix fun dot(o: P) = x * o.x + y * o.y
    /** Above 0 when [o] is anticlockwise from this. */
    infix fun cross(o: P) = x * o.y - y * o.x
    val len get() = hypot(x, y)
    val unit: P get() { val l = len; return if (l < 1e-12) P(0.0, 0.0) else this / l }
    /** A quarter turn anticlockwise. */
    val left get() = P(-y, x)
    /** Direction from 0 up to 360. */
    val dir get() = norm(atan2(y, x) * 180 / PI)
    /** Distance. (Not called "to", which makes pairs in Kotlin.) */
    infix fun far(o: P) = (o - this).len
    fun near(o: P, by: Double = 1e-6) = this far o <= by
    companion object { fun polar(r: Double, deg: Double) = P(r * cos(deg * PI / 180), r * sin(deg * PI / 180)); val O = P(0.0, 0.0) }
}

data class Circle(val c: P, val r: Double) { fun at(deg: Double) = c + P.polar(r, deg); fun has(p: P, by: Double = 1e-6) = abs((p far c) - r) <= by }

/** Any angle brought into 0 (included) to 360 (left out). */
fun norm(deg: Double): Double { val d = deg % 360; return if (d < 0) d + 360 else d }
/** The corner at [v], 0 to 180. */
fun angle(a: P, v: P, b: P): Double { val s = a - v; val t = b - v; return acos(((s dot t) / (s.len * t.len)).coerceIn(-1.0, 1.0)) * 180 / PI }
/** Turning anticlockwise about [v] from [a] to [b], 0 to 360. */
fun turn(a: P, v: P, b: P) = norm((b - v).dir - (a - v).dir)
fun mid(a: P, b: P) = (a + b) / 2.0
/** [t] = 0 at a, 1 at b. */
fun along(a: P, b: P, t: Double) = a + (b - a) * t
/** Where the square-on line from [p] meets the line ab. */
fun foot(p: P, a: P, b: P): P { val d = b - a; return a + d * (((p - a) dot d) / (d dot d)) }
/** Distance from [p] to the whole line ab. */
fun gap(p: P, a: P, b: P) = abs((b - a) cross (p - a)) / (b - a).len
/** Distance from [p] to the piece ab. */
fun gapToPiece(p: P, a: P, b: P): Double { val d = b - a; val t = (((p - a) dot d) / (d dot d)).coerceIn(0.0, 1.0); return p far along(a, b, t) }
fun spin(p: P, about: P, deg: Double): P { val d = p - about; val c = cos(deg * PI / 180); val s = sin(deg * PI / 180); return about + P(d.x * c - d.y * s, d.x * s + d.y * c) }
fun flip(p: P, a: P, b: P): P = foot(p, a, b) * 2.0 - p
fun grow(p: P, from: P, k: Double) = from + (p - from) * k

/** Where the lines ab and cd cross; null when they are parallel. */
fun meet(a: P, b: P, c: P, d: P): P? { val u = b - a; val v = d - c; val k = u cross v; return if (abs(k) < 1e-9 * u.len * v.len) null else a + u * (((c - a) cross v) / k) }
/** Where the pieces ab and cd cross; null when they do not. */
fun meetPieces(a: P, b: P, c: P, d: P): P? { val u = b - a; val v = d - c; val k = u cross v; if (abs(k) < 1e-9 * u.len * v.len) return null
    val s = ((c - a) cross v) / k; val t = ((c - a) cross u) / k; return if (s in -1e-9..1 + 1e-9 && t in -1e-9..1 + 1e-9) a + u * s else null }
/** Where the line ab meets a circle: 0, 1 or 2 points, in the direction from a to b. */
fun meet(a: P, b: P, o: Circle): List<P> { val f = foot(o.c, a, b); val h = o.r * o.r - (f - o.c).let { it dot it }; val e = 1e-9 * o.r * o.r
    return if (h < -e) emptyList() else if (h < e) listOf(f) else { val s = (b - a).unit * sqrt(h); listOf(f - s, f + s) } }
fun meet(m: Circle, n: Circle): List<P> { val d = m.c far n.c; val e = 1e-9 * (m.r + n.r); if (d < e || d > m.r + n.r + e || d < abs(m.r - n.r) - e) return emptyList()
    val x = (d * d + m.r * m.r - n.r * n.r) / (2 * d); val h = m.r * m.r - x * x; val u = (n.c - m.c).unit; val f = m.c + u * x
    return if (h < 1e-9 * m.r * m.r) listOf(f) else { val s = u.left * sqrt(h); listOf(f + s, f - s) } }

/** The circle through three points; null when they are in a row. */
fun around(a: P, b: P, c: P): Circle? { val o = meet(mid(a, b), mid(a, b) + (b - a).left, mid(b, c), mid(b, c) + (c - b).left) ?: return null; return Circle(o, o far a) }
/** The biggest circle that fits inside a triangle. */
fun inside(a: P, b: P, c: P): Circle { val x = b far c; val y = c far a; val z = a far b; val o = (a * x + b * y + c * z) / (x + y + z); return Circle(o, gap(o, a, b)) }
fun centroid(ps: List<P>) = ps.reduce(P::plus) / ps.size.toDouble()

/** Area with a sign: above 0 when the corners go round anticlockwise. */
fun signedArea(ps: List<P>) = ps.indices.sumOf { ps[it] cross ps[(it + 1) % ps.size] } / 2
fun area(ps: List<P>) = abs(signedArea(ps))
fun perimeter(ps: List<P>) = ps.indices.sumOf { ps[it] far ps[(it + 1) % ps.size] }
/** True when no two sides cross or touch, except neighbours at their shared corner (and those may not fold back on each other). */
fun simple(ps: List<P>): Boolean { val n = ps.size; for (i in 0 until n) { val u = ps[(i + n - 1) % n] - ps[i]; val v = ps[(i + 1) % n] - ps[i]; if ((u dot v) >= 0 && abs(u cross v) <= 1e-9 * u.len * v.len) return false }
    for (i in 0 until n) for (j in i + 1 until n) { if (j == i + 1 || (i == 0 && j == n - 1)) continue; if (meetPieces(ps[i], ps[(i + 1) % n], ps[j], ps[(j + 1) % n]) != null) return false }; return true }
fun convex(ps: List<P>): Boolean { val s = ps.indices.map { (ps[(it + 1) % ps.size] - ps[it]) cross (ps[(it + 2) % ps.size] - ps[(it + 1) % ps.size]) }; return simple(ps) && (s.all { it > 0 } || s.all { it < 0 }) }
fun holds(ps: List<P>, p: P): Boolean { var c = false; var j = ps.size - 1; for (i in ps.indices) { val a = ps[i]; val b = ps[j]; if ((a.y > p.y) != (b.y > p.y) && p.x < (b.x - a.x) * (p.y - a.y) / (b.y - a.y) + a.x) c = !c; j = i }; return c }
/** Inside corner sizes, in order, for a simple polygon going either way round. */
fun corners(ps: List<P>): List<Double> { val n = ps.size; val anti = signedArea(ps) > 0; return ps.indices.map { val a = ps[(it + n - 1) % n]; val b = ps[(it + 1) % n]; if (anti) turn(b, ps[it], a) else turn(a, ps[it], b) } }
/** Cuts a convex polygon along the line ab: the part on the left of a→b, then the part on the right. Either may be empty. */
fun cut(ps: List<P>, a: P, b: P): Pair<List<P>, List<P>> { val l = ArrayList<P>(); val r = ArrayList<P>(); val e = 1e-9 * (b - a).len * perimeter(ps); val least = 1e-9 * area(ps)
    for (i in ps.indices) { val p = ps[i]; val q = ps[(i + 1) % ps.size]; val s = (b - a) cross (p - a); val t = (b - a) cross (q - a)
        if (s >= -e) l += p; if (s <= e) r += p; if (s > e && t < -e || s < -e && t > e) { val m = along(p, q, s / (s - t)); l += m; r += m } }
    return (if (l.size > 2 && area(l) > least) l else emptyList()) to (if (r.size > 2 && area(r) > least) r else emptyList()) }
/** Regular polygon with [n] corners. */
fun regular(n: Int, c: P = P.O, r: Double = 1.0, from: Double = 90.0) = List(n) { c + P.polar(r, from + 360.0 * it / n) }
