package org.navgurukul.geometry.kit.geo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.channels.Channel
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.holds
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.display
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** What has been drawn so far, as thick pieces of line in pixels. Words keep clear of it. */
class Ink {
    private var v = FloatArray(5 * 96); private var k = IntArray(96)
    var n = 0; private set
    fun clear() { n = 0 }
    fun line(a: Offset, b: Offset, half: Float, kind: Int = LINE) {
        if (n == MOST) { v.copyInto(v, 0, 5 * MOST / 4); k.copyInto(k, 0, MOST / 4); n -= MOST / 4 } // nobody is placing words here: forget the oldest
        if (n == k.size) { v = v.copyOf(v.size * 2); k = k.copyOf(k.size * 2) }
        val i = 5 * n; v[i] = a.x; v[i + 1] = a.y; v[i + 2] = b.x; v[i + 3] = b.y; v[i + 4] = half; k[n++] = kind }
    fun dot(c: Offset, r: Float) = line(c, c, r, DOT)
    /** Degrees as Canvas has them: clockwise from the right. */
    fun arc(c: Offset, r: Float, from: Float, by: Float, half: Float, kind: Int = ARC) { val m = max(1, (abs(by) / if (r > 200) 6f else 12f).toInt()); fun p(i: Int) = (from + by * i / m) * (PI / 180).toFloat()
        for (i in 0 until m) line(c + Offset(cos(p(i)), sin(p(i))) * r, c + Offset(cos(p(i + 1)), sin(p(i + 1))) * r, half, kind) }
    fun box(b: Rect, kind: Int = DOT) = line(Offset(b.left + b.height / 2, b.center.y), Offset(max(b.left + b.height / 2, b.right - b.height / 2), b.center.y), b.height / 2, kind)

    fun kind(i: Int) = k[i]
    fun a(i: Int) = Offset(v[5 * i], v[5 * i + 1])
    fun b(i: Int) = Offset(v[5 * i + 2], v[5 * i + 3])
    fun half(i: Int) = v[5 * i + 4]
    /** Clear space between piece [i] and a box; below 0 when they touch, by more the more of it lies inside. Gives [far] when it is at least that. */
    fun clear(i: Int, l: Float, t: Float, r: Float, b: Float, far: Float): Float { val j = 5 * i; val h = v[j + 4]; val ax = v[j]; val ay = v[j + 1]; val bx = v[j + 2]; val by = v[j + 3]; val f = far + h
        if (min(ax, bx) > r + f || max(ax, bx) < l - f || min(ay, by) > b + f || max(ay, by) < t - f) return far
        var s = 0f; var e = 1f; val dx = bx - ax; val dy = by - ay; var hit = true
        if (abs(dx) < 1e-6f) { if (ax < l || ax > r) hit = false } else { val p = (l - ax) / dx; val q = (r - ax) / dx; s = max(s, min(p, q)); e = min(e, max(p, q)) }
        if (abs(dy) < 1e-6f) { if (ay < t || ay > b) hit = false } else { val p = (t - ay) / dy; val q = (b - ay) / dy; s = max(s, min(p, q)); e = min(e, max(p, q)) }
        if (hit && s <= e) return -h - 1 - (e - s) * sqrt(dx * dx + dy * dy)
        fun corner(x: Float, y: Float): Float { val q = dx * dx + dy * dy; val m = if (q < 1e-9f) 0f else (((x - ax) * dx + (y - ay) * dy) / q).coerceIn(0f, 1f); val u = x - ax - dx * m; val w = y - ay - dy * m; return u * u + w * w }
        fun end(x: Float, y: Float): Float { val u = max(max(l - x, x - r), 0f); val w = max(max(t - y, y - b), 0f); return u * u + w * w }
        return min(far, sqrt(minOf(minOf(corner(l, t), corner(r, t), corner(l, b)), corner(r, b), minOf(end(ax, ay), end(bx, by)))) - h) }
    companion object { const val LINE = 0; const val DOT = 1; const val ARC = 2; /** Words may sit on it if they must: number lines, their numbers. */ const val FAINT = 3; private const val MOST = 1200 }
}

/** Something to write on a figure, and what it belongs to. Make them with [name], [onSide], [inCorner], [inside] and [near]. */
class Tag internal constructor(val text: String, internal val kind: Kind, internal val ps: List<P>, val color: Color, val size: Float, val key: String?, internal val toward: Double? = null, internal val reflex: Boolean = false) {
    internal enum class Kind { POINT, SIDE, CORNER, INSIDE }
}
/** A letter for a point: it takes the widest opening between the lines that meet there. */
fun name(text: String, p: P, color: Color = Ella.ink, size: Float = 19f, key: String? = null) = Tag(text, Tag.Kind.POINT, listOf(p), color, size, key)
/** A few words near a place. [toward] is the direction to try first, in degrees anticlockwise from the right. */
fun near(text: String, p: P, toward: Double = 90.0, color: Color = Ella.ink, size: Float = 16f, key: String? = null) = Tag(text, Tag.Kind.POINT, listOf(p), color, size, key, toward)
/** A length beside the middle of a side. Put [away], a point such as the figure's middle, to say which side of the line to keep off if both are free. */
fun onSide(text: String, a: P, b: P, away: P? = null, color: Color = Ella.ink, size: Float = 17f, key: String? = null) = Tag(text, Tag.Kind.SIDE, listOfNotNull(a, b, away), color, size, key)
/** A size in the corner at [v]. When the corner is too thin to hold it, it goes outside with a fine line leading in. */
fun inCorner(text: String, a: P, v: P, b: P, reflex: Boolean = false, color: Color = Ella.purpleDark, size: Float = 16f, key: String? = null) = Tag(text, Tag.Kind.CORNER, listOf(a, v, b), color, size, key, reflex = reflex)
/** Words inside a figure, such as its area. */
fun inside(text: String, ps: List<P>, color: Color = Ella.ink, size: Float = 17f, key: String? = null) = Tag(text, Tag.Kind.INSIDE, ps, color, size, key)

/** Where a tag could go: its middle, how much we would rather not (0 is ideal), and whether it needs a line leading to what it names. */
internal class Seat(val x: Float, val y: Float, val dislike: Float, val lead: Boolean = false)
internal class Want(val key: String, val w: Float, val h: Float, val home: Offset, val seats: List<Seat>, /** Where a leading line ends. */ val tip: Offset, /** Pieces that touch what this names, so crossing them is no crossing. */ val own: (Int) -> Boolean, /** For letters: how far the dot reaches. */ val dot: Float = 0f)
internal class Put(val at: Offset, val lead: Boolean, val touching: Boolean)

/**
 * Finds a place for every word at once. Each possible seat is scored against everything drawn, against the edges and against where that word sat last time
 * (moving costs something, so words don't jump about while a figure is dragged). Then the words settle among themselves: each takes its best
 * seat given the others, a few times round.
 */
internal class Placer(private val dp: Float) {
    private val last = HashMap<String, Offset>()
    fun forget() = last.clear()
    fun place(wants: List<Want>, ink: Ink, area: Rect): List<Put> {
        val near = 5 * dp; val apart = 9 * dp; val stick = 5f; val em = 16 * dp; val n = wants.size
        // What a seat costs before looking at the ink. Ink can only add to it, so most seats never have to be measured.
        val cheap = Array(n) { i -> val w = wants[i]; val old = last[w.key]; FloatArray(w.seats.size) { val s = w.seats[it]; val l = s.x - w.w / 2; val t = s.y - w.h / 2; val r = l + w.w; val b = t + w.h
            var c = s.dislike + (if (s.lead) 9f else 0f); val out = max(max(area.left - l, r - area.right), 0f) + max(max(area.top - t, b - area.bottom), 0f); if (out > 0) c += 45 + 20 * out / em
            if (w.dot > 0) { val mine = gap(l, t, r, b, w.home); for (o in wants) if (o !== w && o.dot > 0 && o.home != w.home && gap(l, t, r, b, o.home) < mine + 2 * dp) c += 5f }
            if (old != null) c += stick * min(1f, (Offset(s.x, s.y) - w.home - old).getDistance() / (0.9f * em)); c } }
        val full = Array(n) { FloatArray(cheap[it].size) { -1f } }
        fun alone(i: Int, k: Int): Float { if (full[i][k] >= 0) return full[i][k]; val w = wants[i]; val s = w.seats[k]; val l = s.x - w.w / 2; val t = s.y - w.h / 2; val r = l + w.w; val b = t + w.h; var c = cheap[i][k]
            for (j in 0 until ink.n) { val d = ink.clear(j, l, t, r, b, near); if (d >= near) continue; val soft = ink.kind(j) == Ink.FAINT
                c += if (d < 0) (if (soft) 1.5f - d / em * 0.5f else 26f - d / em * 8) else (if (soft) 0.6f else 7f) * (1 - d / near) * (1 - d / near) }
            // A word with something in between reads as belonging to something else.
            if (!s.lead) { val e = edge(s.x, s.y, w.w, w.h, w.home); for (j in 0 until ink.n) if (ink.kind(j) == Ink.LINE && !w.own(j) && cross(w.home, e, ink.a(j), ink.b(j))) c += 14f }
            full[i][k] = c; return c }
        val wish = IntArray(n) { i -> var best = 0; var low = 1e9f; for (k in cheap[i].indices) if (cheap[i][k] < low) { val c = alone(i, k); if (c < low) { low = c; best = k } }; best }
        val pick = wish.copyOf()
        fun clash(i: Int, si: Int, j: Int, sj: Int): Float { val a = wants[i]; val b = wants[j]; val s = a.seats[si]; val t = b.seats[sj]; val gx = abs(s.x - t.x) - (a.w + b.w) / 2; val gy = abs(s.y - t.y) - (a.h + b.h) / 2; val g = max(gx, gy)
            return if (g < 0) 24f + min(-gx, -gy) / dp else if (g < apart) 6f * (1 - g / apart) else 0f }
        fun cost(i: Int, s: Int): Float { var c = alone(i, s); for (j in wants.indices) if (j != i) c += clash(i, s, j, pick[j]); return c }
        fun settle(held: Int, rounds: Int) { for (round in 0 until rounds) { var moved = false
            for (i in wants.indices) { if (i == held) continue; var best = pick[i]; var low = cost(i, best) - 0.01f; for (s in cheap[i].indices) if (cheap[i][s] < low && alone(i, s) < low) { val c = cost(i, s); if (c < low) { low = c; best = s } }; if (best != pick[i]) { pick[i] = best; moved = true } }
            if (!moved) return } }
        fun total(): Float { var c = 0f; for (i in 0 until n) { c += alone(i, pick[i]); for (j in 0 until i) c += clash(i, pick[i], j, pick[j]) }; return c }
        settle(-1, 5)
        // Someone still badly off? Give them the seat they want and see whether the others can manage: often a neighbour only has to shift a little.
        for (i in 0 until n) { if (cost(i, pick[i]) < alone(i, wish[i]) + 3) continue
            val before = pick.copyOf(); val was = total(); pick[i] = wish[i]; settle(i, 2); settle(-1, 2); if (total() > was - 0.01f) before.copyInto(pick) }
        if (last.size > 400) last.clear()
        return wants.mapIndexed { i, w -> val s = w.seats[pick[i]]; last[w.key] = Offset(s.x, s.y) - w.home; Put(Offset(s.x, s.y), s.lead, cost(i, pick[i]) > 22) }
    }
    private fun gap(l: Float, t: Float, r: Float, b: Float, p: Offset): Float { val u = max(max(l - p.x, p.x - r), 0f); val v = max(max(t - p.y, p.y - b), 0f); return sqrt(u * u + v * v) }
    private fun cross(a: Offset, b: Offset, c: Offset, d: Offset): Boolean { val r = b - a; val s = d - c; val k = r.x * s.y - r.y * s.x; if (abs(k) < 1e-3f) return false; val q = c - a; val t = (q.x * s.y - q.y * s.x) / k; val u = (q.x * r.y - q.y * r.x) / k; return t in 0f..1f && u in 0f..1f }

    /** How far from a place a w × h box must be centred, going in direction [u], for clear space [g] between them. */
    fun reach(w: Float, h: Float, u: Offset, g: Float): Float { val hw = w / 2; val hh = h / 2; val x = abs(u.x); val y = abs(u.y)
        if (x > 1e-6f) { val t = (hw + g) / x; if (t * y <= hh) return t }; if (y > 1e-6f) { val t = (hh + g) / y; if (t * x <= hw) return t }
        val k = x * hw + y * hh; return k + sqrt(max(0f, k * k - (hw * hw + hh * hh - g * g))) }
    private fun touches(ink: Ink, p: Offset, i: Int) = distance(p, ink.a(i), ink.b(i)) <= ink.half(i) + 1.5f * dp

    fun point(key: String, w: Float, h: Float, p: Offset, ink: Ink, toward: Double?): Want {
        val own = BooleanArray(ink.n) { touches(ink, p, it) }; var r = 0f; val ways = ArrayList<Float>()
        for (i in 0 until ink.n) if (own[i]) { if (ink.kind(i) == Ink.DOT) { r = max(r, ink.half(i)); continue }; if (ink.kind(i) == Ink.FAINT) continue; r = max(r, ink.half(i))
            for (e in listOf(ink.a(i), ink.b(i))) if ((e - p).getDistance() > 4 * dp) ways += deg(e - p) }
        ways.sort(); val g = r + 4.5f * dp; val seats = ArrayList<Seat>()
        fun seat(d: Float, more: Float, dislike: Float) { val u = Offset(cos(d * RAD), sin(d * RAD)); val c = p + u * (reach(w, h, u, g + more)); seats += Seat(c.x, c.y, dislike) }
        // Up and a little to the right is where a lone letter looks at home.
        fun taste(d: Float) = if (toward != null) apart(d, -toward.toFloat()) / 45f else 0.5f * apart(d, -62f) / 180f
        val gaps = if (ways.isEmpty()) listOf(-62f to 360f) else ways.indices.map { i -> val a = ways[i]; val b = if (i + 1 < ways.size) ways[i + 1] else ways[0] + 360; a + (b - a) / 2 to b - a }
        val wide = gaps.maxOf { it.second }
        if (toward == null) for ((m, open) in gaps) if (open > 24) seat(m, 0f, 1.7f * (1 - open / wide) + taste(m))
        for (i in 0 until 24) { val d = (if (toward != null) -toward.toFloat() else 0f) + i * 15f; val (m, open) = gaps.minBy { apart(d, it.first) / it.second }
            val off = if (toward != null) 0f else 0.5f + 1.2f * apart(d, m) / max(open / 2, 1f) + 1.7f * (1 - open / wide)
            seat(d, 0f, off + taste(d)); seat(d, 6 * dp, off + 1.3f + taste(d)); seat(d, 14 * dp, off + 3f + taste(d)); seat(d, 24 * dp, off + 5f + taste(d)) }
        return Want(key, w, h, p, seats, p, { own[it] }, r.coerceAtLeast(1f)) }

    fun side(key: String, w: Float, h: Float, a: Offset, b: Offset, away: Offset?, ink: Ink): Want {
        val d = (b - a).let { val l = it.getDistance(); if (l < 1e-3f) Offset(1f, 0f) else it / l }; val n = Offset(d.y, -d.x); val m = (a + b) / 2f; val long = (b - a).getDistance(); var half = 1.5f * dp
        val own = BooleanArray(ink.n) { i -> val on = distance(m, ink.a(i), ink.b(i)) <= ink.half(i) + 1.5f * dp; if (on && ink.kind(i) == Ink.LINE && abs((ink.b(i) - ink.a(i)).let { it.x * n.x + it.y * n.y }) < 0.1f * (ink.b(i) - ink.a(i)).getDistance()) half = max(half, ink.half(i)); on }
        // With nothing said, keep off the side where most of the drawing is.
        var busy = 0f; if (away == null) { var sx = 0f; var sy = 0f; var sum = 0f; for (i in 0 until ink.n) if (ink.kind(i) != Ink.FAINT) { val e = ink.a(i); val f = ink.b(i); val l = (f - e).getDistance() + 1; sx += (e.x + f.x) / 2 * l; sy += (e.y + f.y) / 2 * l; sum += l }
            if (sum > 0) busy = ((sx / sum - m.x) * n.x + (sy / sum - m.y) * n.y) / (long + 1) }
        val need = half + 5.5f * dp + (w * abs(n.x) + h * abs(n.y)) / 2; val seats = ArrayList<Seat>()
        for (s in SIDES) { val u = n * s; val bad = if (away != null && (away - m).let { it.x * u.x + it.y * u.y } > 0) 1.5f else if (away == null) (busy * s * 12).coerceIn(-0.8f, 0.8f) + 0.8f + 0.15f * u.y else 0f
            for (t in ALONG) for ((o, extra) in OFFS) { val c = m + d * (long * t) + u * (need + extra * dp); seats += Seat(c.x, c.y, bad + abs(t) * 5f + o, extra > 25) } }
        return Want(key, w, h, m, seats, m, { own[it] }) }

    fun corner(key: String, w: Float, h: Float, a: Offset, v: Offset, b: Offset, reflex: Boolean, r: Float, ink: Ink): Want {
        val from = deg(a - v); val by = swing(from, deg(b - v), reflex); val open = abs(by); val m = from + by / 2
        val own = BooleanArray(ink.n) { touches(ink, v, it) }; val seats = ArrayList<Seat>(); val clear = 1.5f * dp + 3.5f * dp
        val ua = Offset(cos(from * RAD), sin(from * RAD)); val ub = Offset(cos((from + by) * RAD), sin((from + by) * RAD))
        // Both arms must stay clear, so a thin corner pushes the number further out along its middle.
        fun room(u: Offset): Float { var t = reach(w, h, u, r + 4.5f * dp); if (open < 180) for (e in listOf(ua, ub)) { val s = abs(u.x * e.y - u.y * e.x); if (s < 0.02f) return 1e5f; t = max(t, (clear + (w * abs(e.y) + h * abs(e.x)) / 2) / s) }; return t }
        val arm = min((a - v).getDistance(), (b - v).getDistance()); val close = room(Offset(cos(m * RAD), sin(m * RAD)))
        // Where another line meets the end of an arm there is another corner. A size standing nearer to that one seems to belong to it.
        val others = listOf(a, b).filter { e -> (0 until ink.n).any { !own[it] && ink.kind(it) == Ink.LINE && touches(ink, e, it) } }
        fun astray(c: Offset): Float { val mine = (c - v).getDistance(); val o = others.minOfOrNull { (c - it).getDistance() } ?: return 0f; return 16f * ((mine / o.coerceAtLeast(1f) - 0.85f) / 0.15f).coerceIn(0f, 1f) }
        for (k in -3..3) { val d = m + by * k / 9f; val u = Offset(cos(d * RAD), sin(d * RAD)); val t = room(u); if (t > max(arm * 0.96f, r + 60 * dp)) continue
            for (more in FURTHER) { val c = v + u * (t + more * dp); seats += Seat(c.x, c.y, abs(k) * 0.55f + more * 0.09f + max(0f, t - 70 * dp) / (14 * dp) + astray(c)) } }
        // No room between the arms: stand outside, near, with a fine line leading in.
        for (i in 0 until 24) { val d = m + i * 15f; val out = apart(d, m); if (out < open / 2 + 8) continue; val u = Offset(cos(d * RAD), sin(d * RAD))
            for (more in FURTHER) { val c = v + u * (reach(w, h, u, r * 0.5f + (12 + more) * dp)); seats += Seat(c.x, c.y, 1.5f + out / 90f + more * 0.05f, true) } }
        if (seats.isEmpty()) (v + Offset(cos(m * RAD), sin(m * RAD)) * min(close, r + 40 * dp)).let { seats += Seat(it.x, it.y, 0f) }
        val u = Offset(cos(m * RAD), sin(m * RAD)); return Want(key, w, h, v, seats, v + u * (r * 0.68f), { own[it] }) }

    fun inside(key: String, w: Float, h: Float, ps: List<P>, at: (P) -> Offset): Want {
        val c = centroid(ps); val o = ps.map(at); val lo = Offset(o.minOf { it.x }, o.minOf { it.y }); val hi = Offset(o.maxOf { it.x }, o.maxOf { it.y }); val m = at(c); val far = (hi - lo).getDistance().coerceAtLeast(1f); val seats = arrayListOf(Seat(m.x, m.y, if (holds(ps, c)) 0f else 8f)); val poly = o.map { P(it.x, it.y) }
        for (i in 1..11) for (j in 1..11) { val x = lo.x + (hi.x - lo.x) * i / 12; val y = lo.y + (hi.y - lo.y) * j / 12; if (holds(poly, P(x, y))) seats += Seat(x, y, 0.3f + 6 * (Offset(x, y) - m).getDistance() / far) }
        return Want(key, w, h, m, seats, m, { true }) }

    companion object { private const val RAD = (PI / 180).toFloat(); private val SIDES = floatArrayOf(1f, -1f); private val ALONG = floatArrayOf(0f, -0.1f, 0.1f, -0.2f, 0.2f, -0.3f, 0.3f); private val OFFS = listOf(0f to 0f, 0.8f to 5f, 2f to 11f, 3f to 28f, 4f to 44f); private val FURTHER = floatArrayOf(0f, 7f, 16f, 28f)
        fun deg(o: Offset) = heading(o)
        fun apart(a: Float, b: Float): Float { val d = abs(a - b) % 360; return min(d, 360 - d) }
        fun distance(p: Offset, a: Offset, b: Offset): Float { val d = b - a; val q = d.getDistanceSquared(); val t = if (q < 1e-9f) 0f else (((p - a).x * d.x + (p - a).y * d.y) / q).coerceIn(0f, 1f); return (p - a - d * t).getDistance() }
        /** The nearest place on a box to [p]. */
        fun edge(x: Float, y: Float, w: Float, h: Float, p: Offset) = Offset(p.x.coerceIn(x - w / 2, x + w / 2), p.y.coerceIn(y - h / 2, y + h / 2)) }
}

/** Remembers where each word of a drawing sits, so it stays put, and moves softly when it has to. One for each drawing: [rememberNames]. */
class Names(val set: GeoSetter, density: Float, private val glides: Boolean = false) {
    internal val placer = Placer(density); private val goal = HashMap<String, Offset>(); private val late = HashMap<String, Offset>(); private val faint = HashMap<String, Float>(); private val leap = 8 * density
    internal val wake = Channel<Unit>(Channel.CONFLATED); internal val frame = mutableIntStateOf(0)
    /** Forget where words were: for a new figure in the same place. */
    fun fresh() { placer.forget(); goal.clear(); late.clear(); faint.clear() }
    /** Small shifts are followed at once, so words never trail behind a pulled figure. After a leap the word glides over, [late] being how far it still has to go;
     * if anything is in its way ([free] says no) it appears at the new place instead, [faint] at first, so it never crosses a line. */
    internal fun glide(key: String, to: Offset, free: (Offset) -> Boolean): Offset { val was = goal.put(key, to); if (!glides || was == null) return to
        if ((to - was).getDistance() > leap) { late[key] = (late[key] ?: Offset.Zero) + was - to; wake.trySend(Unit) }; val far = late[key] ?: return to
        val steps = (far.getDistance() / leap).toInt() + 1; if ((1..steps).all { free(to + far * (it / steps.toFloat())) }) return to + far
        late.remove(key); faint[key] = 1f; wake.trySend(Unit); return to }
    internal fun shown(key: String) = 1f - (faint[key] ?: 0f)
    /** One frame of gliding; false when all are home. */
    internal fun step(dt: Float): Boolean { val k = exp(-dt * 18); late.entries.removeAll { e -> e.setValue(e.value * k); e.value.getDistance() < 0.5f }; faint.entries.removeAll { e -> e.setValue(e.value * k); e.value < 0.03f }; frame.intValue++; return late.isNotEmpty() || faint.isNotEmpty() }
}
/** False in the test bench, where a word caught half way between two places would look like a missing one. */
val LocalGlide = staticCompositionLocalOf { true }
@Composable fun rememberNames(): Names { val set = rememberGeo(); val d = androidx.compose.ui.platform.LocalDensity.current.density; val still = LocalStill.current || !LocalGlide.current; val names = remember(set, d, still) { Names(set, d, !still) }
    LaunchedEffect(names) { for (u in names.wake) { var t = withFrameNanos { it }; do { val n = withFrameNanos { it }; val more = names.step(((n - t) / 1e9f).coerceIn(0f, 0.05f)); t = n } while (more) } }
    return names }

/**
 * Writes letters, lengths and sizes where they touch no line, point or each other. Call it LAST: it keeps clear of everything drawn through [plot] so far.
 * [paper] is the colour behind the drawing, laid under a word only when there was no clear place at all.
 */
fun DrawScope.names(plot: Plot, names: Names, tags: List<Tag>, paper: Color = Ella.bg) {
    names.frame.intValue; val ink = plot.ink; val p = names.placer; val counts = IntArray(Tag.Kind.entries.size)
    val boxes = tags.map { names.set.set(it.text, display((it.size).sp, it.color)) }
    val wants = tags.mapIndexed { i, t -> val b = boxes[i]; val key = t.key ?: if (t.kind == Tag.Kind.POINT && t.text.length < 3) t.text else "${t.kind}${counts[t.kind.ordinal]++}"; val o = t.ps
        when (t.kind) { Tag.Kind.POINT -> p.point(key, b.w, b.h, plot.at(o[0]), ink, t.toward); Tag.Kind.SIDE -> p.side(key, b.w, b.h, plot.at(o[0]), plot.at(o[1]), o.getOrNull(2)?.let(plot::at), ink)
            Tag.Kind.CORNER -> { val v = plot.at(o[1]); val a = plot.at(o[0]); val c = plot.at(o[2]); val dg = angle(o[0], o[1], o[2]).let { if (it.isNaN()) 0.0 else it }; p.corner(key, b.w, b.h, a, v, c, t.reflex, cornerSize(plot, o[1], if (t.reflex) 360 - dg else dg, min((a - v).getDistance(), (c - v).getDistance())), ink) }
            Tag.Kind.INSIDE -> p.inside(key, b.w, b.h, o, plot::at) } }
    val put = p.place(wants, ink, Rect(2.dp.toPx(), 2.dp.toPx(), size.width - 2.dp.toPx(), size.height - 2.dp.toPx()))
    put.forEachIndexed { i, s -> val w = wants[i]; val b = boxes[i]; val c = w.home + names.glide(w.key, s.at - w.home) { o -> val m = w.home + o; val l = m.x - b.w / 2; val t = m.y - b.h / 2
            (0 until ink.n).none { ink.kind(it) != Ink.FAINT && ink.clear(it, l, t, l + b.w, t + b.h, 1f) < 0 } && put.indices.none { j -> j != i && abs(put[j].at.x - m.x) < (boxes[j].w + b.w) / 2 && abs(put[j].at.y - m.y) < (boxes[j].h + b.h) / 2 } }
        val at = c - Offset(b.w / 2, b.h / 2); val shown = names.shown(w.key); if (shown < 1) drawIntoCanvas { it.saveLayer(Rect(Offset.Zero, size), Paint().apply { alpha = shown }) }
        if (s.lead) { val e = Placer.edge(c.x, c.y, b.w + 6.dp.toPx(), b.h + 6.dp.toPx(), w.tip); drawLine(tags[i].color.copy(alpha = 0.55f), e, w.tip, 1.5.dp.toPx()); drawCircle(tags[i].color, 2.25.dp.toPx(), w.tip) }
        if (s.touching) { val g = 3.dp.toPx(); drawRoundRect(paper.copy(alpha = 0.86f * paper.alpha), at - Offset(g, g), Size(b.w + 2 * g, b.h + 2 * g), androidx.compose.ui.geometry.CornerRadius(6.dp.toPx())) }
        b.draw(this, at); if (shown < 1) drawIntoCanvas { it.restore() } }
    ink.clear()
}
fun DrawScope.names(plot: Plot, names: Names, vararg tags: Tag, paper: Color = Ella.bg) = names(plot, names, tags.asList(), paper)
