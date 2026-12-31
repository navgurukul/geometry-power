package org.navgurukul.geometry.g06

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.along
import org.navgurukul.geometry.core.geo.area
import org.navgurukul.geometry.core.geo.corners
import org.navgurukul.geometry.core.geo.meetPieces
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.geo.perimeter
import org.navgurukul.geometry.core.geo.signedArea
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Look
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tan
import kotlin.random.Random

// The one model everything here is drawn, felt and judged from: a shape as its edge. If the picture bends, the model bends.

const val CLOSED = "closed"
const val STRAIGHT = "straight"
const val THREE = "3 sides"
const val CORNERS3 = "3 corners"
const val MATCH = "sides match"
const val LEVEL = "level"
const val NONE = "none"

/** What the tape prints: a straight piece, a bent piece, a sharp corner, one that points inward, a soft one, and a loose end. */
enum class Mark(val say: String) { BAR("straight"), WAVE("bent"), NOTCH("corner"), INNER("corner pointing in"), SOFT("soft corner"), END("loose end") }

/**
 * A shape by its edge, y up. [ps] are its corners in walking order; when [open], the first and last are loose ends.
 * [bend]: side i bulges outward by this share of its length. [soft]: corner i is rounded off, starting this far along each side.
 */
data class Edge(val ps: List<P>, val open: Boolean = false, val bend: Map<Int, Double> = emptyMap(), val soft: Map<Int, Double> = emptyMap()) {
    val sides get() = if (open) ps.size - 1 else ps.size
    val corners get() = if (open) max(0, ps.size - 2) else ps.size
    val straight get() = bend.isEmpty() && soft.isEmpty()
    /** The words of the definition it breaks. */
    val fails: List<String> get() = listOfNotNull(CLOSED.takeIf { open }, STRAIGHT.takeIf { !straight }, THREE.takeIf { sides != 3 })
    val isTriangle: Boolean get() = fails.isEmpty() && !flat
    val flat: Boolean get() = !open && ps.size > 2 && area(ps) < 1e-4 * perimeter(ps).let { it * it }
    /** Moves every point. [k] is how much the movement grows lengths. */
    fun map(k: Double = 1.0, f: (P) -> P) = copy(ps = ps.map(f), soft = soft.mapValues { it.value * k })
    /** The same shape, its longest reach made [to]. */
    fun sized(to: Double): Edge { val k = to / reach; val c = middle; return map(k) { (it - c) * k } }
    val reach: Double get() = rail.pts.let { q -> q.maxOf { a -> q.maxOf { b -> a far b } } }
    /** The middle of the box around it. */
    val middle: P get() = rail.pts.let { q -> P((q.minOf { it.x } + q.maxOf { it.x }) / 2, (q.minOf { it.y } + q.maxOf { it.y }) / 2) }
    val rail: Rail by lazy { Rail.of(this) }
    val look get() = if (ps.size < 3) Look.PLAIN else Look.of(ps, closed = !open)
    /** Turned (and, when [stretch] and it is a true triangle, pulled long) to sit as [look] asks. */
    fun sit(look: Look, rng: Random, stretch: Boolean = false): Edge {
        val long = reach
        return if (stretch && isTriangle) copy(ps = look.pose(ps, rng, mayStretch = true) { q -> corners(q).min() >= 10.0 && short(q) >= 0.17 }).sized(long)
        else map(1.0, look.posing(ps, rng, closed = !open)).let { e -> val c = e.middle; e.map { it - c } }
    }
    /** The same, by trying a handful of turns: quick enough to do hundreds of times while a problem is being looked for. */
    fun toss(look: Look, rng: Random, stretch: Boolean = false): Edge { var e = this
        if (stretch && isTriangle) { val c = middle; val u = ps.indices.map { ps[(it + 1) % 3] - ps[it] }.maxBy { it.len }.unit
            for (k in listOf(1.0, 1.25, 1.6, 2.0, 2.6, 3.4, 4.5)) { val q = copy(ps = ps.map { p -> p + u * (((p - c) dot u) * (k - 1)) }); if (corners(q.ps).min() < 10 || short(q.ps) < 0.17) break; e = q; if (q.look.thin >= look.thin) break } }
        val c = e.middle; val best = (List(10) { rng.nextDouble(360.0) } + List(2) { i -> (e.ps[(i + 1) % e.ps.size] - e.ps[i]).let { -it.dir } }).map { t -> e.map { spin(it, c, t) } }.minBy { q -> val l = Look.of(q.ps, closed = !open); (l.tilt - look.tilt).let { it * it } + (l.upsideDown - look.upsideDown).let { it * it } + (l.noBase - look.noBase).let { it * it } }
        return best.sized(reach).let { x -> val m = x.middle; x.map { it - m } } }
    private fun short(q: List<P>): Double { val s = q.indices.map { q[it] far q[(it + 1) % q.size] }; return s.min() / s.max() }
}

/** A corner met on the way round: how far along, and what the tape prints for it. */
class Stop(val at: Double, val mark: Mark, val corner: Int)

/** The edge as one path a finger can follow. A closed one starts at corner 0; an open one at its first loose end. */
class Rail(val pts: List<P>, val closed: Boolean, val stops: List<Stop>, /** Straight or bent, in order. In a closed edge piece i follows stop i; in an open one it comes before it. */ val pieces: List<Mark>) {
    private val cum = DoubleArray(pts.size).also { for (i in 1 until pts.size) it[i] = it[i - 1] + (pts[i - 1] far pts[i]) }
    val length = cum.last()
    private fun hop(s: Double): Int { var lo = 0; var hi = pts.size - 2; while (lo < hi) { val m = (lo + hi + 1) / 2; if (cum[m] <= s) lo = m else hi = m - 1 }; return lo }
    private fun fit(s: Double) = if (closed) s.mod(length) else s.coerceIn(0.0, length)
    fun at(s: Double): P { val t = fit(s); val i = hop(t); val l = cum[i + 1] - cum[i]; return if (l < 1e-9) pts[i] else along(pts[i], pts[i + 1], (t - cum[i]) / l) }
    /** The way the path runs there. */
    fun heading(s: Double): P { val i = hop(fit(s)); return (pts[i + 1] - pts[i]).unit }
    fun nearest(p: P): Double { var best = 0.0; var low = 1e99
        for (i in 0 until pts.size - 1) { val d = pts[i + 1] - pts[i]; val q = d dot d; if (q < 1e-18) continue; val t = (((p - pts[i]) dot d) / q).coerceIn(0.0, 1.0); val f = p far along(pts[i], pts[i + 1], t); if (f < low - 1e-9) { low = f; best = cum[i] + t * (cum[i + 1] - cum[i]) } }
        return best }
    /** The part from [a] to [b] along the path, for drawing something as it grows. */
    fun part(a: Double, b: Double): List<P> { val lo = min(a, b); val hi = max(a, b); return listOf(at(lo)) + pts.indices.filter { cum[it] > lo + 1e-9 && cum[it] < hi - 1e-9 }.map { pts[it] } + (if (closed && hi >= length - 1e-9) pts.last() else at(hi)) }

    companion object {
        private const val BITS = 24
        fun of(e: Edge): Rail {
            val ps = e.ps; val n = ps.size; val out = if (n > 2 && signedArea(ps) > 0) -1.0 else 1.0
            if (n == 1) return loop(ps[0])
            // Each corner as the points that go round it, its middle one being the corner itself.
            fun round(i: Int): List<P> { val t = e.soft[i] ?: return listOf(ps[i]); val a = ps[(i + n - 1) % n]; val b = ps[(i + 1) % n]; val v = ps[i]
                val u = (a - v).unit; val w = (b - v).unit; val half = kotlin.math.acos((u dot w).coerceIn(-1.0, 1.0)) / 2; val r = t * tan(half); val c = v + (u + w).unit * (r / sin(half))
                val from = (v + u * t - c).dir; val by = norm((v + w * t - c).dir - from).let { if (it > 180) it - 360 else it }; return List(BITS + 1) { c + P.polar(r, from + by * it / BITS) } }
            val whole = if (e.open) 0.0 else signedArea(ps)
            fun mark(i: Int) = if (i in e.soft) Mark.SOFT else if (!e.open && n > 3) { val a = ps[(i + n - 1) % n]; val b = ps[(i + 1) % n]; if (((ps[i] - a) cross (b - ps[i])) * whole < 0) Mark.INNER else Mark.NOTCH } else Mark.NOTCH
            fun side(i: Int, a: P, b: P): List<P> { val h = e.bend[i] ?: return emptyList(); val l = a far b; val u = (b - a).unit.left * out; return (1 until 32).map { val t = it / 32.0; along(a, b, t) + u * (4 * h * l * t * (1 - t)) } }
            val pts = ArrayList<P>(); val at = ArrayList<Pair<Int, Int>>()
            if (e.open) { pts += ps[0]
                for (i in 0 until n - 1) { val end = if (i + 1 < n - 1) round(i + 1) else listOf(ps[n - 1]); pts += side(i, pts.last(), end[0]); if (i + 1 < n - 1) at += (pts.size + end.size / 2) to (i + 1); pts += end } }
            else { val first = round(0); pts += first.drop(first.size / 2); at += 0 to 0
                for (i in 0 until n) { val end = round((i + 1) % n); pts += side(i, pts.last(), end[0]); if (i + 1 < n) { at += (pts.size + end.size / 2) to (i + 1); pts += end } else pts += end.take(end.size / 2 + 1) } }
            val far = DoubleArray(pts.size).also { for (i in 1 until pts.size) it[i] = it[i - 1] + (pts[i - 1] far pts[i]) }
            return Rail(pts, !e.open, at.map { (k, c) -> Stop(far[k], mark(c), c) }, List(e.sides) { if (it in e.bend) Mark.WAVE else Mark.BAR })
        }
        /** One bent side that comes home to its own start: a drop. */
        private fun loop(c: P): Rail = Rail(List(61) { val t = it / 60.0; val a = 2 * PI * t; c + P(26 * sin(a) * sin(a / 2), 40 - 80 * (1 - kotlin.math.cos(a)) / 2) }, true, listOf(Stop(0.0, Mark.NOTCH, 0)), listOf(Mark.WAVE))
    }
}

/** What has been printed so far. [part] is how much of the last piece is done; [home] when the finger is back at its start; [stuck] at a loose end. */
data class Printed(val marks: List<Mark>, val part: Double = 1.0, val home: Boolean = false, val stuck: Boolean = false) {
    val bars get() = marks.count { it == Mark.BAR || it == Mark.WAVE }
    val done get() = bars - if (part < 0.999 && marks.lastOrNull().let { it == Mark.BAR || it == Mark.WAVE }) 1 else 0
    val bent get() = marks.any { it == Mark.WAVE || it == Mark.SOFT }
    fun say() = if (marks.isEmpty()) "The tape is empty" else "The tape says: " + marks.joinToString(", ") { it.say } + if (home) ", home" else ""
}

/** A finger going round an edge it cannot see. It holds on, never jumps across, and counts from the first corner it meets. Going back rubs the tape out. */
class Walk(val edge: Edge) {
    val rail = edge.rail
    /** How far along the path; null until it has hold of the edge. */
    var s: Double? = null; private set
    var start: Int? = null; private set
    /** Signed distance walked since the first corner. */
    var gone = 0.0; private set
    /** Which way round it is going. A shaking finger does not change that; coming back a good way does. */
    private var way = 0; private var back = 0.0
    /** Someone who starts beside a corner may shake to the wrong side of it first. Until the finger is well away, [sure] is false and either side is as good. */
    private var trail = 0.0; private var sure = false
    private fun heed(d: Double) { if (!sure) { trail += d; way = if (trail < 0) -1 else 1; sure = abs(trail) > 40; return }; val w = if (d > 0) 1 else -1; if (way == 0) way = w; if (w == way) back = 0.0 else { back += abs(d); if (back > 40) { way = w; back = 0.0 } } }
    val home get() = start != null && rail.closed && abs(gone) >= rail.length - 1e-6
    val at: P? get() = s?.let { rail.at(it) }
    private val lo get() = if (rail.closed) -rail.length else -rail.stops[start!!].at
    private val hi get() = if (rail.closed) rail.length else rail.length - rail.stops[start!!].at
    val stuck get() = start != null && !rail.closed && (gone <= lo + 1e-6 || gone >= hi - 1e-6)

    /** Takes hold when [to] comes within [near] of the edge. */
    fun cling(to: P, near: Double): Boolean { if (s != null) return true; val t = rail.nearest(to); if ((rail.at(t) far to) > near) return false
        s = t; rail.stops.withIndex().minByOrNull { apart(it.value.at, t) }?.takeIf { apart(it.value.at, t) < near * 0.6 }?.let { start = it.index; s = it.value.at }; return true }
    private fun apart(a: Double, b: Double) = abs(a - b).let { if (rail.closed) min(it, rail.length - it) else it }

    /** Slides along the edge towards [to], as far as the edge itself allows. [grip] is how far it looks ahead at a time. */
    fun reach(to: P, grip: Double = 30.0) {
        if (s == null || home) return
        repeat(8) { val now = s!!; val step = grip / 30; var best = 0.0; var low = (rail.at(now) far to)
            // Coming to a sharp point, it looks round the point too: a finger that turns back there is most likely going on.
            fun look(way: Int): Double { val tip = rail.stops.map { val d = (it.at - now) * way; if (rail.closed) d.mod(rail.length) else d }.filter { it in 0.0..(if (sure) grip else 45.0) }.minOrNull(); return if (tip == null) grip else grip + 2 * tip }
            val just = sure && rail.stops.any { apart(it.at, now) < grip }; val from = if (!sure || way < 0) -look(-1) else -grip; val until = if (!sure || way > 0) look(1) else grip
            var d = from; while (d <= until + 1e-9) { if (rail.closed || now + d in 0.0..rail.length) { val c = (rail.at(now + d) far to) + 0.02 * abs(d) + if (just && d * way < 0) grip / 2 else 0.0; if (c < low - 1e-9) { low = c; best = d } }; d += step }
            if (best == 0.0) return; go(best); if (home || abs(best) < grip - 1e-6) return } }

    /** Moves [d] along the edge. */
    fun go(d: Double) { val now = s ?: return; if (home || d == 0.0) return; heed(d)
        if (start == null) { val hit = rail.stops.withIndex().map { (i, st) -> i to (if (rail.closed) (if (d > 0) (st.at - now).mod(rail.length) else -((now - st.at).mod(rail.length))) else st.at - now) }.filter { (_, g) -> g * d > 0 && abs(g) <= abs(d) }.minByOrNull { abs(it.second) }
            if (hit == null) { s = if (rail.closed) (now + d).mod(rail.length) else (now + d).coerceIn(0.0, rail.length); return }
            start = hit.first; gone = 0.0; val rest = d - hit.second; s = rail.stops[hit.first].at; if (abs(rest) > 1e-9) go(rest); return }
        gone = (gone + d).coerceIn(lo, hi); s = rail.stops[start!!].at + gone; if (rail.closed) s = s!!.mod(rail.length) }

    /** How far to the next corner or end, keeping the same way round. */
    fun toNext(): Double { if (s == null) return 0.0; val w = if (way < 0) -1 else 1
        val st = start ?: return rail.stops.map { if (rail.closed) (it.at - s!!).mod(rail.length) else it.at - s!! }.filter { it > 1e-6 }.minOrNull() ?: 0.0
        val lens = steps(st, if (gone == 0.0) w else if (gone > 0) 1 else -1); var sum = 0.0; val mine = abs(gone); val dir = if (gone == 0.0) w else if (gone > 0) 1 else -1
        for (l in lens) { sum += l; if (sum > mine + 1e-6) return dir * (sum - mine) }; return 0.0 }

    private fun steps(st: Int, dir: Int): List<Double> { val m = rail.stops.size
        if (rail.closed) return List(m) { k -> val a = rail.stops[(st + dir * k).mod(m)].at; val b = rail.stops[(st + dir * (k + 1)).mod(m)].at; (if (dir > 0) (b - a) else (a - b)).mod(rail.length).let { if (it < 1e-9) rail.length else it } }
        val marks = if (dir > 0) rail.stops.drop(st).map { it.at } + rail.length else rail.stops.take(st + 1).reversed().map { it.at } + 0.0; return marks.zipWithNext { a, b -> abs(b - a) } }

    val printed: Printed get() { val st = start ?: return Printed(emptyList()); val m = rail.stops.size; val dir = if (gone < 0) -1 else 1; val out = arrayListOf(rail.stops[st].mark); var left = abs(gone); if (left < 1e-6) return Printed(out)
        for ((k, l) in steps(st, dir).withIndex()) { val piece = if (rail.closed) rail.pieces[(if (dir > 0) st + k else st - k - 1).mod(m)] else rail.pieces[if (dir > 0) st + 1 + k else st - k]; out += piece
            if (left < l - 1e-6) return Printed(out, left / l)
            left -= l; val next = st + dir * (k + 1)
            if (rail.closed) { if (k == steps(st, dir).size - 1) return Printed(out, 1.0, home = true); out += rail.stops[next.mod(m)].mark } else if (next in 0 until m) out += rail.stops[next].mark else { out += Mark.END; return Printed(out, 1.0, stuck = true) }
            if (left < 1e-6) return Printed(out) }
        return Printed(out) }
}

/** Whether a finger at [p] is on a place where two shapes laid on each other do not agree: some line within [reach] of it runs more than [off] away from the other shape. */
fun disagree(a: Edge, b: Edge, p: P, reach: Double, off: Double = 3.0): Boolean { fun alone(x: Rail, y: Rail): Boolean { val n = max(60, (x.length / 1.5).toInt()); return (0..n).any { i -> val q = x.at(min(x.length * i / n, x.length - 1e-6)); (q far p) <= reach && (y.at(y.nearest(q)) far q) > off } }; return alone(a.rail, b.rail) || alone(b.rail, a.rail) }

/** The tape of a whole edge, walked from its first corner. */
fun Edge.tape(): Printed = Walk(this).let { w -> if (rail.stops.isEmpty()) Printed(rail.pieces + Mark.END, stuck = true) else { w.cling(rail.at(rail.stops[0].at), 1e-3); w.go(rail.length * 2); w.printed } }

/** True when no two far-apart parts of the drawn path touch: the pen never crosses its own line. */
fun Edge.clean(): Boolean { val q = rail.pts; val m = q.size - 1
    for (i in 0 until m) for (j in i + 2 until m) { if (!open && i == 0 && j == m - 1) continue; if ((q[i] far q[i + 1]) < 1e-9 || (q[j] far q[j + 1]) < 1e-9) continue; if (meetPieces(q[i], q[i + 1], q[j], q[j + 1]) != null) return false }
    return true }

// ---- Making shapes. Lengths are about dp: the longest reach is 100 unless said. ----

/** A triangle on a level base with corners [a] at its left and [b] at its right. */
fun tri(a: Double, b: Double, long: Double = 100.0): Edge { val c = 180 - a - b; val s = { d: Double -> sin(d * PI / 180) }; val base = s(c); return Edge(listOf(P.O, P(base, 0.0), P.polar(s(b), a))).sized(long) }
/** The thin one of the signature: 14°, 22°, 144°, point down. */
fun splinter(long: Double = 240.0): Edge = tri(14.0, 22.0, long).let { e -> val c = e.middle; e.map { spin(it, c, 180.0) } }

/** One thing wrong, and nothing else. [weight] is how hard it is to notice. */
enum class Fault(val word: String, val weight: Double) { EXTRA(THREE, 0.2), GAP(CLOSED, 0.25), BENT(STRAIGHT, 0.35), SOFT(STRAIGHT, 0.5) }

/** The same triangle with one [fault], big enough to see on a shape 100 across. [most] pushes the fault up to twice its least size. */
fun Edge.spoil(fault: Fault, rng: Random, most: Double = rng.nextDouble()): Edge { val q = ps; val c = corners(q); val s = List(3) { q[it] far q[(it + 1) % 3] }
    return when (fault) {
        Fault.EXTRA -> { val i = s.indices.maxBy { s[it] }; val a = q[i]; val b = q[(i + 1) % 3]; val out = if (signedArea(q) > 0) -1.0 else 1.0; val p = along(a, b, rng.nextDouble(0.4, 0.6)) + (b - a).unit.left * (out * max(10.0, s[i] * (0.14 + 0.06 * most))); Edge(q.take(i + 1) + p + q.drop(i + 1)) }
        // The last side stops short of the squarest corner, so the opening is as wide as it says.
        Fault.GAP -> { val i = c.indices.maxBy { sin(c[it] * PI / 180) * min(1.0, s[(it + 2) % 3] / 60) }; val a = q[i]; val z = q[(i + 2) % 3]; val g = min(14 + 14 * most, 0.4 * (z far a)); Edge(listOf(a, q[(i + 1) % 3], z, a + (z - a).unit * g), open = true) }
        Fault.BENT -> { val i = s.indices.sortedByDescending { s[it] }[if (most > 0.7) 1 else 0]; Edge(q, bend = mapOf(i to 0.1 + 0.06 * most)) }
        Fault.SOFT -> { val t = min(18 + 10 * most, 0.34 * s.min()); Edge(q, soft = mapOf(0 to t, 1 to t, 2 to t)) }
    } }

/** A closed ring of [n] corners, [inward] of them pointing in. Even and equal when not [uneven]. Never loops for ever. */
fun ring(n: Int, inward: Int, uneven: Boolean, rng: Random): Edge {
    if (!uneven && inward == 0) return Edge(List(n) { P.polar(50.0, 90.0 + 360.0 * it / n) }).sized(100.0)
    val m = n - inward
    /** A ring that bulges everywhere, then some of its sides pushed in. */
    fun make(wild: Double): List<P> { val base = List(m) { i -> P.polar(50 - 20 * wild * rng.nextDouble(), 360.0 * (i + 0.34 * wild * rng.nextDouble(-1.0, 1.0)) / m) }; val dents = (0 until m).shuffled(rng).take(inward)
        return base.flatMapIndexed { i, a -> val b = base[(i + 1) % m]; if (i in dents) listOf(a, along(a, b, 0.5 + 0.12 * wild * rng.nextDouble(-1.0, 1.0)) + (b - a).left * (0.3 + 0.1 * wild * rng.nextDouble(-1.0, 1.0))) else listOf(a) } }
    repeat(160) { k -> val q = make(1 - k / 170.0); if (fair(q, inward)) return Edge(q).sized(100.0) }
    return Edge(make(0.0)).sized(100.0)
}
/** Every corner easy to see: no nearly straight ones, no tiny sides, none too thin. */
private fun fair(q: List<P>, inward: Int): Boolean { if (!org.navgurukul.geometry.core.geo.simple(q)) return false; val c = corners(q); val s = q.indices.map { q[it] far q[(it + 1) % q.size] }; val wide = if (q.size > 8) 164.0 else 155.0
    return c.count { it > 180 } == inward && c.all { it in 28.0..wide || it in 200.0..300.0 } && s.min() > 0.17 * q.maxOf { a -> q.maxOf { a far it } } }

/** Shapes people know, that no book calls neat. */
val ELL = Edge(listOf(P(0, 0), P(6, 0), P(6, 3), P(3, 3), P(3, 5), P(0, 5)))
val ARROW = Edge(listOf(P(0, 1), P(5, 1), P(5, -0.6), P(8.5, 2), P(5, 4.6), P(5, 3), P(0, 3)))
val TEE = Edge(listOf(P(2.2, 0), P(4.4, 0), P(4.4, 4), P(6.6, 4), P(6.6, 6), P(0, 6), P(0, 4), P(2.2, 4)))
val DART = Edge(listOf(P(0, 0), P(4, 2), P(8, 0), P(4, 8)))
val inwards: (Edge) -> Int = { e -> corners(e.ps).count { it > 180 } }
