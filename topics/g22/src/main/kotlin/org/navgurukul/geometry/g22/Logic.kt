package org.navgurukul.geometry.g22

import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// The mathematics of this topic, with no Compose in it. A tray's width is counted in hands; a ladle covers one hand by one hand.

internal object Bug {
    const val ADD = "add-sides"; const val DOUBLE = "double-it"; const val STOP = "stops-early"; const val HALF = "half-for-root"
    const val WRONG = "wrong-long-side"; const val ALWAYS = "always-add"; const val NOCORNER = "no-corner-needed"; const val NOFIT = "no-fit-no-triangle"
    val ALL = listOf(ADD, DOUBLE, STOP, HALF, WRONG, ALWAYS, NOCORNER, NOFIT)
}
internal object Fam {
    const val SIDE = "long-side"; const val SQUARE = "third-square"; const val LONG = "third-long"; const val SHORT = "third-short"
    const val ROOT = "name-root"; const val KIND = "corner-kind"; const val STEPS = "two-steps"; const val LIGHT = "light-left"
    val ALL = listOf(SIDE, SQUARE, LONG, SHORT, ROOT, KIND, STEPS, LIGHT)
}

/** What each wrong rule says the third side is, from the two sides that are known. */
internal object Slip {
    /** The two sides at the square corner are [a] and [b]. */
    fun long(a: Double, b: Double): Map<String, Double> = linkedMapOf(Bug.ADD to a + b, Bug.DOUBLE to sqrt(2 * a + 2 * b), Bug.STOP to a * a + b * b, Bug.HALF to (a * a + b * b) / 2)
        .also { if (abs(a - b) > 1e-9) it[Bug.WRONG] = sqrt(abs(b * b - a * a)) }
    /** The long side is [c], one short side [a]. */
    fun short(c: Double, a: Double): Map<String, Double> = linkedMapOf(Bug.ADD to c - a, Bug.DOUBLE to sqrt(2 * c - 2 * a), Bug.STOP to c * c - a * a, Bug.HALF to (c * c - a * a) / 2, Bug.ALWAYS to sqrt(c * c + a * a))
}

/** A number as people write it: 13, 11.7, 84.5. Never more than [places] places, and never a 0 at the end. */
internal fun num(v: Double, places: Int = 1): String {
    val m = if (places == 1) 10.0 else if (places == 0) 1.0 else 100.0
    val r = Math.round(abs(v) * m) / m
    return (if (v < 0 && r > 0) "−" else "") + if (r == Math.floor(r)) "${r.toLong()}" else "$r"
}
/** The side of the square that holds [n]: "13", or "√136". */
internal fun side(n: Int): String { val r = sqrt(n.toDouble()).roundToInt(); return if (r * r == n) "$r" else "√$n" }
internal fun isSquare(n: Int): Boolean { val r = sqrt(n.toDouble()).roundToInt(); return r * r == n }
/** The same with its size: "√136 ≈ 11.7". */
internal fun sided(n: Int): String = if (isSquare(n)) side(n) else "√$n ≈ ${num(sqrt(n.toDouble()))}"

/** The square that stands on the side from [p] to [q], away from [off]: p, q, and the two far corners. */
internal fun squareOn(p: P, q: P, off: P): List<P> {
    val n = (q - p).left.let { if ((it dot (off - p)) > 0) -it else it }
    return listOf(p, q, q + n, p + n)
}

/**
 * Three trays that touch corner to corner. The big one, [c] wide, stands on the level line from [l] to [r]; the small ones,
 * [a] and [b] wide, hang below and meet in [k]. What they leave open is a triangle, and its corner at [k] is what this topic is about.
 */
internal class Trio(val a: Double, val b: Double, c: Double) {
    val c = c.coerceIn(abs(a - b) + 1e-6, a + b)
    val l = P(-this.c / 2, 0.0); val r = P(this.c / 2, 0.0)
    val k: P = run { val x = (a * a - b * b + this.c * this.c) / (2 * this.c); P(x - this.c / 2, -sqrt(max(0.0, a * a - x * x))) }
    val deg get() = corner(a, b, c)
    val trayC get() = listOf(l, r, r + P(0.0, c), l + P(0.0, c))
    val trayA get() = squareOn(l, k, if (flat) P(0.0, 1.0) else r)
    val trayB get() = squareOn(k, r, if (flat) P(0.0, 1.0) else l)
    /** Nothing is left open: the trays lie in a row. */
    val flat get() = -k.y < 1e-6
    val all get() = trayA + trayB + trayC
    companion object {
        /** The corner between [a] and [b] when the third side is [c]. */
        fun corner(a: Double, b: Double, c: Double) = acos(((a * a + b * b - c * c) / (2 * a * b)).coerceIn(-1.0, 1.0)) * 180 / PI
        /** The third side when the corner is [deg]. */
        fun across(a: Double, b: Double, deg: Double) = sqrt(a * a + b * b - 2 * a * b * cos(deg * PI / 180))
    }
}

/** What happens when the small trays are emptied into the big one. All are equally deep, so only the squares count. */
internal class Pour(val a: Double, val b: Double, val c: Double) {
    val both = a * a + b * b; val room = c * c
    /** Ladles that run over; below 0, ladles that are missing. */
    val spare = both - room
    enum class End { OVER, FULL, BARE }
    /** Full means: no tenth of a hand would do better. */
    val end get() = if (abs(c - sqrt(both)) <= 0.05 + 1e-9) End.FULL else if (spare > 0) End.OVER else End.BARE
    /** How wide the strip is that stays bare. */
    val strip get() = if (spare >= 0) 0.0 else c - both / c
    /** How far from the rim the puddle reaches on three sides of the tray, so that it covers just what ran over. */
    fun puddle(ladles: Double = max(0.0, spare)) = if (ladles <= 0) 0.0 else (-3 * c + sqrt(9 * c * c + 2 * PI * ladles)) / PI
}

/** A wooden block with square corners, pushed as deep into a corner as it will go, flat against the first arm. */
internal class Block(val corners: List<P>, val deg: Double) {
    /** It touches both arms, and nothing is left open: the click. The same line that the kit draws for a square corner. */
    val fits get() = abs(deg - 90) < FITS
    companion object { const val FITS = 0.2
        /** [size] wide, into the corner at [v] between the arms to [p] and [q], lying along the arm to [p]. */
        fun into(p: P, v: P, q: P, size: Double): Block {
            val deg = angle(p, v, q); val u = (p - v).unit; val n = u.left.let { if ((it dot (q - v)) < 0) -it else it }
            // In a corner narrower than its own the block sticks where its far edge meets the other arm.
            val back = if (deg >= 90 || deg < 1) 0.0 else size * cos(deg * PI / 180) / sin(deg * PI / 180)
            val o = v + u * back
            return Block(listOf(o, o + u * size, o + u * size + n * size, o + n * size), deg)
        }
    }
}

/** Narrower than square, square, or wider; or the three lengths never close. */
internal object Corner { const val NARROW = "narrower"; const val SQUARE = "square"; const val WIDE = "wider"; const val NEVER = "cannot close"
    /** The corner facing the longest of three lengths. */
    fun of(x: Double, y: Double, z: Double): String { val (a, b, c) = listOf(x, y, z).sorted()
        return if (a + b <= c + 1e-9) NEVER else of(a * a + b * b - c * c) }
    fun of(spare: Double) = if (abs(spare) < 1e-9) SQUARE else if (spare > 0) NARROW else WIDE
}

/** Four equal shutters, [a] by [b], in a square opening [a] + [b] wide. They slide, and never turn. Every place is a point of the opening. */
internal class Shutters(val a: Double, val b: Double) {
    val w = a + b
    /** The two that go together with one slide across; then the other two, along the top and up the side. In order: across, along, up, stays. */
    val home: List<List<P>> = listOf(
        listOf(P(w, w), P(b, w), P(w, a)),
        listOf(P(0.0, w), P(b, w), P(0.0, b)),
        listOf(P(w, 0.0), P(a, 0.0), P(w, a)),
        listOf(P(0.0, 0.0), P(a, 0.0), P(0.0, b)))
    val slide = listOf(P(-b, -a), P(a, 0.0), P(0.0, b), P.O)
    fun at(i: Int, t: Double) = home[i].map { it + slide[i] * t }
    /** The light before: one tilted square. */
    val tilted = listOf(P(a, 0.0), P(w, a), P(b, w), P(0.0, b))
    /** The light after: two upright ones, [a] and [b] wide. */
    val small = listOf(P(0.0, b), P(a, b), P(a, w), P(0.0, w)); val big = listOf(P(a, 0.0), P(w, 0.0), P(w, b), P(a, b))
    /** The first shutter lies in the way of the other two until it has gone all the way across. */
    fun free(i: Int, t: List<Double>) = i == 0 && t[1] < 1e-6 && t[2] < 1e-6 || i in 1..2 && t[0] > 1 - 1e-6
    val light get() = w * w - 2 * a * b
}

/** A closed rope with equal gaps between its knots, and three pegs on three of the knots. */
internal object Rope {
    /** Every way to share [n] gaps among three sides, the shortest first. */
    fun shares(n: Int): List<Triple<Int, Int, Int>> = (1..n / 3).flatMap { a -> (a..(n - a) / 2).map { b -> Triple(a, b, n - a - b) } }
    fun closes(a: Int, b: Int, c: Int): Boolean { val s = listOf(a, b, c).sorted(); return s[0] + s[1] > s[2] }
    fun square(a: Int, b: Int, c: Int): Boolean { val s = listOf(a, b, c).sorted(); return s[0] * s[0] + s[1] * s[1] == s[2] * s[2] }
    /** Ropes that can lay out a square corner, and how. */
    fun works(most: Int): Map<Int, List<Triple<Int, Int, Int>>> = (3..most).associateWith { n -> shares(n).filter { square(it.first, it.second, it.third) } }.filterValues { it.isNotEmpty() }
    /** The pegs, with the longest side level, as far as the rope lets them stand. A rope that cannot close lies flat. [p], [q], [r]: gaps from peg to peg. */
    fun stand(p: Int, q: Int, r: Int): List<P> {
        // Peg 0 at the left end of side p, peg 1 at its right end, peg 2 above. When one side is too long for the other two, those two lie tight in a row and it hangs loose.
        if (!closes(p, q, r)) return when (maxOf(p, q, r)) { p -> listOf(P(0, 0), P(q + r, 0), P(r, 0)); q -> listOf(P(0, 0), P(p, 0), P(-r, 0)); else -> listOf(P(0, 0), P(p, 0), P(p + q, 0)) }
        val x = (r * r - q * q + p * p) / (2.0 * p); val far = r.toDouble()
        return listOf(P(0, 0), P(p, 0), P(x, sqrt(max(0.0, far * far - x * x))))
    }
}

/** Triangles round one point, each standing on the last one's long side with a new edge of 1. */
internal object Shell { const val LAST = 17
    /** The rib that ends triangle [n] − 1 is √n long: rib 1 is the first edge. */
    fun turn(n: Int): Double = TURNS[n]
    /** Worked out once: a frame of the shell asks for it many times. */
    private val TURNS = DoubleArray(LAST + 2).also { t -> for (n in 2 until t.size) t[n] = t[n - 1] + acos(sqrt((n - 1) / n.toDouble())) * 180 / PI }
    fun rib(n: Int) = P.polar(sqrt(n.toDouble()), turn(n))
    /** Where the new edge of 1 ends when it makes the corner [deg] with rib [n]. */
    fun edge(n: Int, deg: Double): P { val o = rib(n); val inward = o.dir + 180; return o + P.polar(1.0, inward - deg) }
    /** The next rib when the edge stands so. */
    fun across(n: Int, deg: Double) = edge(n, deg).len
}

/** A width typed or pulled: right when it is the exact value, or no more than half a tenth off. */
internal fun near(said: Double, square: Double) = abs(said - sqrt(square)) <= 0.05 + 1e-9
/** Reads what was typed as a length; null when it cannot be read. */
internal fun read(text: String): Double? = Exact.parse(text)?.toDouble()?.takeIf { it.isFinite() }
internal fun closest(v: Double, a: Int, b: Int) = min(b, max(a, v.roundToInt()))
