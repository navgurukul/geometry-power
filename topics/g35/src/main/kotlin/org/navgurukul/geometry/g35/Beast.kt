package org.navgurukul.geometry.g35

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.hull
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

// Clay figures in space. Every corner is multiplied by how far the figure was pulled long, wide and up, so what is drawn is what was done.
// A figure is a handful of round pieces. Pieces are painted from the back to the front; of each, only the faces turned to us.

/** Colours a face can have: from a deep shadow through its own colour to a warm light, in [STEPS] steps. */
internal class Dye(base: Color, dark: Color = lerp(base, Color(0xFF2A0F1E), 0.52f), light: Color = lerp(base, Color(0xFFFFF0D2), 0.42f)) {
    val steps = Array(STEPS) { i -> val t = i / (STEPS - 1f); if (t < 0.6f) lerp(dark, base, t / 0.6f) else lerp(base, light, (t - 0.6f) / 0.4f) }
    companion object { const val STEPS = 13
        val CLAY = Dye(Color(0xFFD9733F)); val EAR = Dye(Color(0xFFC95F3A)); val GOLD = Dye(Color(0xFFF6BC3A), light = Color(0xFFFFF0B0)); val RED = Dye(Color(0xFFB3203F)); val TUSK = Dye(Color(0xFFFFF1D8), dark = Color(0xFFB99A86)); val INK = Dye(Color(0xFF2B1220)); val NAIL = Dye(Color(0xFFF0B083))
        val WET = Dye(Color(0xFFA9705A)); val STRAW = Dye(Color(0xFFE7B84F)); val BAG = Dye(Color(0xFFCDA673)); val STONE = Dye(Color(0xFF9AA4B2)); val GREEN = Dye(Color(0xFF3E9B57)); val LIME = Dye(Color(0xFFB9DB6A)); val PAPER = Dye(Color(0xFFF7EBD3)); val BUS = Dye(Color(0xFFE2483D)); val GLASS = Dye(Color(0xFFBFE6EE)); val BRASS = Dye(Color(0xFFE0A93A)); val WOOD = Dye(Color(0xFFBE8350)) } }

/** One round piece. [leg]: which leg it is, so that legs can be made thicker about their own middle. [tangled]: bent, so its faces must be sorted too. */
internal class Part(val v: FloatArray, val faces: Array<IntArray>, val dye: Array<Dye>, val leg: Boolean = false, val tangled: Boolean = false, val on: Boolean = false) { val n = v.size / 3
    val cx = (0 until n).sumOf { v[3 * it].toDouble() }.toFloat() / n; val cy = (0 until n).sumOf { v[3 * it + 1].toDouble() }.toFloat() / n; val cz = (0 until n).sumOf { v[3 * it + 2].toDouble() }.toFloat() / n }

/** A figure 1 high, looking along x. [long], [wide]: how far it reaches from the middle. [neck]: where a garland hangs. */
internal class Beast(val parts: List<Part>, val back: Float, val front: Float, val wide: Float, val neck: List<FloatArray> = emptyList(), val soles: List<Offset> = emptyList(), val sole: Float = 0f) { val length get() = front - back
    val corners = parts.maxOf { it.n } }

/** How far a figure is pulled each way, how much thicker its legs are, and how far it has sagged (0 stands, 1 lies on its knees). */
internal data class Pull(val up: Double = 1.0, val long: Double = 1.0, val wide: Double = 1.0, val legs: Double = 1.0, val sag: Double = 0.0) { val clay get() = up * long * wide; val tiles get() = long * wide; companion object { fun all(k: Double) = Pull(k, k, k) } }

/** Looking at things from [turn] degrees round and [lift] degrees up; [at] is where the middle of the floor lies on the screen, [u] the pixels in one height. */
internal class Look3(turn: Double, lift: Double, val at: Offset, val u: Float) { private val t = turn * PI / 180; private val l = lift * PI / 180
    val ct = cos(t).toFloat(); val st = sin(t).toFloat(); val cl = cos(l).toFloat(); val sl = sin(l).toFloat()
    fun x(x: Float, y: Float) = at.x + u * (x * ct + y * st)
    fun y(x: Float, y: Float, z: Float) = at.y - u * (-x * sl * st + y * sl * ct + z * cl)
    fun near(x: Float, y: Float, z: Float) = x * st * cl - y * ct * cl + z * sl
    fun at(x: Double, y: Double, z: Double) = Offset(x(x.toFloat(), y.toFloat()), y(x.toFloat(), y.toFloat(), z.toFloat()))
    /** How much light a face looking along (a, b, c) gets, 0 to 1. It comes from over the left shoulder. */
    fun light(a: Float, b: Float, c: Float): Float { val r = a * ct + b * st; val up = -a * sl * st + b * sl * ct + c * cl; val to = near(a, b, c); return (0.30f - 0.34f * r + 0.44f * up + 0.34f * to).coerceIn(0f, 1f) }
    fun moved(by: Offset) = Look3(t * 180 / PI, l * 180 / PI, at + by, u)
}

/** Paints figures. Keeps its paths and numbers, so that nothing is made anew while a finger pulls. One for each scene. */
internal class Brush35 { private var q = FloatArray(0); private var sx = FloatArray(0); private var sy = FloatArray(0); private val paths = HashMap<Dye, Array<Path>>(); private val under = Path(); private val used = ArrayList<Pair<Dye, Int>>()

    fun beast(d: DrawScope, b: Beast, see: Look3, p: Pull, dyes: (Dye) -> Dye = { it }, only: (Int) -> Boolean = { true }, alpha: Float = 1f) { if (q.size < 3 * b.corners) { q = FloatArray(3 * b.corners); sx = FloatArray(b.corners); sy = FloatArray(b.corners) }
        val ps = b.parts; val far = FloatArray(ps.size) { i -> val h = ps[i]; val s = spot(h, h.cx, h.cy, h.cz, p); see.near(s[0], s[1], s[2]) }
        // An eye or a nail lies on the piece before it and is painted right after it.
        val hosts = ps.indices.filter { !ps[it].on }.sortedBy { far[it] }
        for (i in hosts) { if (only(i)) part(d, ps[i], see, p, dyes, alpha); var j = i + 1; while (j < ps.size && ps[j].on) { if (only(j)) part(d, ps[j], see, p, dyes, alpha); j++ } } }

    private val out = FloatArray(3)
    private fun spot(h: Part, x: Float, y: Float, z: Float, p: Pull): FloatArray { val s = p.sag.toFloat(); var a = x; var b = y; var c = z
        if (h.leg) { val w = p.legs.toFloat() * (1 + 0.62f * s * sin(PI.toFloat() * (z / 0.62f).coerceIn(0f, 1f))); a = h.cx + (x - h.cx) * w + s * 0.05f * sign(h.cx); b = h.cy + (y - h.cy) * w + s * 0.05f * sign(h.cy); c = z * (1 - 0.40f * s) }
        else { c = z - s * 0.20f - s * 0.10f * max(0f, x - 0.2f); if (z < 0.62f && x < 0.42f) c -= s * 0.06f * (0.62f - z) / 0.27f }
        out[0] = a * p.long.toFloat(); out[1] = b * p.wide.toFloat(); out[2] = c * p.up.toFloat(); return out }

    private fun part(d: DrawScope, h: Part, see: Look3, p: Pull, dyes: (Dye) -> Dye, alpha: Float) {
        for (i in 0 until h.n) { val s = spot(h, h.v[3 * i], h.v[3 * i + 1], h.v[3 * i + 2], p); q[3 * i] = s[0]; q[3 * i + 1] = s[1]; q[3 * i + 2] = s[2]; sx[i] = see.x(s[0], s[1]); sy[i] = see.y(s[0], s[1], s[2]) }
        val fs: Iterable<Int> = if (h.tangled) h.faces.indices.sortedBy { i -> h.faces[i].sumOf { v -> see.near(q[3 * v], q[3 * v + 1], q[3 * v + 2]).toDouble() } / h.faces[i].size } else h.faces.indices
        under.rewind(); used.clear(); var any = false
        for (i in fs) { val f = h.faces[i]; val a = f[0]; val b = f[1]; val c = f[f.size / 2]; val e = f[f.size - 1]
            // Its two diagonals, or two sides, give which way a face looks.
            val ux = q[3 * c] - q[3 * a]; val uy = q[3 * c + 1] - q[3 * a + 1]; val uz = q[3 * c + 2] - q[3 * a + 2]; val vx = q[3 * e] - q[3 * b]; val vy = q[3 * e + 1] - q[3 * b + 1]; val vz = q[3 * e + 2] - q[3 * b + 2]
            var nx = uy * vz - uz * vy; var ny = uz * vx - ux * vz; var nz = ux * vy - uy * vx; val len = sqrt(nx * nx + ny * ny + nz * nz); if (len < 1e-9f) continue; nx /= len; ny /= len; nz /= len
            if (see.near(nx, ny, nz) <= 0.002f) continue
            val dye = dyes(h.dye[i]); val step = (see.light(nx, ny, nz) * (Dye.STEPS - 1) + 0.5f).toInt(); val set = paths.getOrPut(dye) { Array(Dye.STEPS) { Path() } }; val path = set[step]
            if (h.tangled) { under.rewind(); trace(under, f); d.drawPath(under, dye.steps[step], alpha); continue }
            if (used.none { it.first === dye && it.second == step }) { path.rewind(); used += dye to step }; trace(path, f); trace(under, f); any = true }
        if (any) { // First the whole piece in one colour, or hairlines of the ground would show between its faces.
            val (dye, step) = used[used.size / 2]; d.drawPath(under, dye.steps[step], alpha); for ((c, s) in used) d.drawPath(paths.getValue(c)[s], c.steps[s], alpha) } }
    private fun trace(path: Path, f: IntArray) { path.moveTo(sx[f[0]], sy[f[0]]); for (k in 1 until f.size) path.lineTo(sx[f[k]], sy[f[k]]); path.close() }

    /** A garland of flowers of one size round the neck: the bigger the neck, the more flowers. [garlands] hangs that many small garlands end to end instead, and what is too much sinks. */
    fun garland(d: DrawScope, b: Beast, see: Look3, p: Pull, r: Float, one: Color = Color(0xFFFFA928), two: Color = Color(0xFFF2542D)) { val ring = b.neck; if (ring.isEmpty()) return; val s = p.sag.toFloat()
        fun at(i: Int): FloatArray { val v = ring[i % ring.size]; return floatArrayOf(v[0] * p.long.toFloat(), v[1] * p.wide.toFloat(), (v[2] - s * 0.22f) * p.up.toFloat()) }
        val gap = r * 1.75f / see.u; var left = 0f; var k = 0; for (i in ring.indices) { val a = at(i); val c = at(i + 1); val v = ring[i]; val len = sqrt((c[0] - a[0]) * (c[0] - a[0]) + (c[1] - a[1]) * (c[1] - a[1]) + (c[2] - a[2]) * (c[2] - a[2]))
            while (left < len) { val t = left / len; val x = a[0] + (c[0] - a[0]) * t; val y = a[1] + (c[1] - a[1]) * t; val z = a[2] + (c[2] - a[2]) * t
                if (see.near(v[3], v[4], v[5]) > -0.05f) { val o = Offset(see.x(x, y), see.y(x, y, z)); d.drawCircle(if (k % 2 == 0) one else two, r, o); d.drawCircle(Color(0x59FFFFFF), r * 0.38f, o - Offset(r * 0.25f, r * 0.3f)) }
                left += gap; k++ }; left -= len } }

    /** Small garlands end to end round a neck [k] times as big, as far as [part] of the way. Its flowers stay as small as they were. */
    fun chain(d: DrawScope, b: Beast, see: Look3, k: Double, part: Float, r: Float) { val ring = b.neck; if (ring.isEmpty()) return; val low = ring.indices.minBy { ring[it][2] }; var all = 0f; for (i in ring.indices) all += far(ring[i], ring[(i + 1) % ring.size]); val gap = r * 1.75f / (see.u * k.toFloat()); var gone = 0f; var left = 0f; var n = 0
        for (m in ring.indices) { val a = ring[(low + m) % ring.size]; val c = ring[(low + m + 1) % ring.size]; val len = far(a, c); while (left < len) { if (gone + left > all * part) return; val t = left / len; val x = (a[0] + (c[0] - a[0]) * t) * k.toFloat(); val y = (a[1] + (c[1] - a[1]) * t) * k.toFloat(); val z = (a[2] + (c[2] - a[2]) * t) * k.toFloat(); if (see.near(a[3], a[4], a[5]) > -0.05f) { val o = Offset(see.x(x, y), see.y(x, y, z)); d.drawCircle(if (n % 2 == 0) Color(0xFFFFA928) else Color(0xFFF2542D), r, o); d.drawCircle(Color(0x59FFFFFF), r * 0.38f, o - Offset(r * 0.25f, r * 0.3f)) }; left += gap; n++ }; left -= len; gone += len } }
    private fun far(a: FloatArray, b: FloatArray) = sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2]))

    /** A box standing at (x, y, z). [rim]: how much of each face is a darker edge. */
    fun box(d: DrawScope, see: Look3, x: Float, y: Float, z: Float, l: Float, w: Float, h: Float, dye: Dye, rim: Float = 0f, alpha: Float = 1f, faces: (Int) -> Dye? = { null }) {
        for (f in 0 until 6) { val nx = if (f == 0) 1f else if (f == 1) -1f else 0f; val ny = if (f == 2) 1f else if (f == 3) -1f else 0f; val nz = if (f == 4) 1f else if (f == 5) -1f else 0f; if (see.near(nx, ny, nz) <= 0.004f) continue
            val c = faces(f) ?: dye; val step = (see.light(nx, ny, nz) * (Dye.STEPS - 1) + 0.5f).toInt(); face(under, see, f, x, y, z, l, w, h, 0f); d.drawPath(under, c.steps[if (rim > 0) (step - 2).coerceAtLeast(0) else step], alpha); if (rim > 0) { face(under, see, f, x, y, z, l, w, h, rim); d.drawPath(under, c.steps[step], alpha) } } }
    private fun face(p: Path, see: Look3, f: Int, x: Float, y: Float, z: Float, l: Float, w: Float, h: Float, e: Float) { p.rewind(); val ea = e / (if (f < 2) w else l); val eb = e / (if (f < 4) h else w)
        for (k in 0..3) { val a = if (k == 1 || k == 2) 1 - ea else ea; val b = if (k > 1) 1 - eb else eb; val px = if (f == 0) x + l else if (f == 1) x else x + a * l; val py = if (f == 2) y + w else if (f == 3) y else if (f < 2) y + a * w else y + b * w; val pz = if (f == 4) z + h else if (f == 5) z else z + b * h
            val sx = see.x(px, py); val sy = see.y(px, py, pz); if (k == 0) p.moveTo(sx, sy) else p.lineTo(sx, sy) }; p.close() }

    /** A clay bag: a soft box with a tied neck line across. */
    fun bag(d: DrawScope, see: Look3, x: Float, y: Float, z: Float, l: Float = 1f, w: Float = 1f, h: Float = 1f, dye: Dye = Dye.BAG, alpha: Float = 1f) = box(d, see, x, y, z, l, w, h, dye, 0.07f * minOf(1f, l * 4, w * 4, h * 4), alpha)

    /** All the clay as bags: [p] of them each way, cut at whole bags. [open] draws the layers apart. */
    fun bags(d: DrawScope, see: Look3, p: Pull, open: Float = 0f, dye: (Int, Int, Int) -> Dye = { _, _, _ -> Dye.BAG }) { val l = p.long.toFloat(); val w = p.wide.toFloat(); val h = p.up.toFloat(); fun n(v: Float): Int { return kotlin.math.ceil(v - 0.02f).toInt().coerceAtLeast(1) }; val nx = n(l); val ny = n(w); val nz = n(h)
        for (k in 0 until nz) for (j in ny - 1 downTo 0) for (i in (if (see.st >= 0) 0 until nx else nx - 1 downTo 0)) if (open > 0 || k == nz - 1 || k == 0 && see.sl < 0 || j == (if (see.ct > 0) 0 else ny - 1) || i == (if (see.st >= 0) nx - 1 else 0)) bag(d, see, i - l / 2, j - w / 2, k * (1 + open), minOf(1f, l - i), minOf(1f, w - j), minOf(1f, h - k), dye(i, j, k)) }
}

// ------------------------------------------------------------------------------------------------ the figures

private const val TAU = 2 * PI
/** Rings of corners joined into a skin. [ring] gives corner [k] of ring [i]; with [shut] both ends come to a point or are closed flat. */
private fun skin(rings: Int, round: Int, dye: (Int, Int) -> Dye, leg: Boolean = false, tangled: Boolean = false, inside: Boolean = false, ring: (Int, Double) -> FloatArray): Part { val v = FloatArray(3 * rings * round); for (i in 0 until rings) for (k in 0 until round) { val p = ring(i, TAU * k / round); val j = 3 * (i * round + k); v[j] = p[0]; v[j + 1] = p[1]; v[j + 2] = p[2] }
    val f = ArrayList<IntArray>(); val c = ArrayList<Dye>(); for (i in 0 until rings - 1) for (k in 0 until round) { val a = i * round + k; val b = i * round + (k + 1) % round; f += if (inside) intArrayOf(a, a + round, b + round, b) else intArrayOf(a, b, b + round, a + round); c += dye(i, k) }
    val low = IntArray(round) { round - 1 - it }; val top = IntArray(round) { (rings - 1) * round + it }; f += if (inside) low.reversedArray() else low; c += dye(0, 0); f += if (inside) top.reversedArray() else top; c += dye(rings - 2, 0); return Part(v, f.toTypedArray(), c.toTypedArray(), leg, tangled) }
private fun f(x: Double, y: Double, z: Double) = floatArrayOf(x.toFloat(), y.toFloat(), z.toFloat())
private fun pw(v: Double, e: Double) = sign(v) * abs(v).pow(e)
/** A round lump about a middle; [e] below 1 makes it fuller. */
private fun lump(x: Double, y: Double, z: Double, rx: Double, ry: Double, rz: Double, rings: Int, round: Int, e: Double = 1.0, dye: (Int, Int) -> Dye) = skin(rings, round, dye) { i, a -> val t = PI * (0.03 + 0.94 * i / (rings - 1)); val r = pw(sin(t), e); f(x + rx * r * cos(a), y + ry * r * sin(a), z - rz * pw(cos(t), e)) }
/** The same with its rings standing upright along x, from the tail to the head: a body that can wear a cloth. */
private fun barrel(x: Double, y: Double, z: Double, rx: Double, ry: Double, rz: Double, at: DoubleArray, round: Int, e: Double, dye: (Int, Int) -> Dye) = skin(at.size, round, dye) { i, a -> val c = at[i]; val r = (1 - abs(c).pow(2 / e)).coerceAtLeast(0.0004).pow(e / 2); f(x + rx * c, y + ry * r * cos(a), z + rz * r * sin(a)) }
/** A bent tube along a line in the upright plane at [y], for trunks and tails. */
private fun tube(ps: List<Triple<Double, Double, Double>>, y: (Int) -> Double, round: Int, dye: Dye) = skin(ps.size, round, { _, _ -> dye }, tangled = true) { i, a -> val (x, z, r) = ps[i]; val b = ps[minOf(i + 1, ps.size - 1)]; val o = ps[maxOf(i - 1, 0)]; val dx = b.first - o.first; val dz = b.second - o.second; val l = sqrt(dx * dx + dz * dz); f(x - dz / l * r * sin(a), y(i) + r * cos(a), z + dx / l * r * sin(a)) }
/** An upright leg, square with round corners at the foot and round above. */
private fun leg(x: Double, y: Double, high: Double, r: Double, dye: Dye, foot: Dye) = run { val zs = doubleArrayOf(0.0, 0.05, 0.16, 0.32, 0.46, 0.56, 0.62); val rs = doubleArrayOf(1.02, 1.04, 0.93, 0.94, 1.10, 1.02, 0.55); skin(zs.size, 12, { i, _ -> if (i == 0) foot else dye }, leg = true) { i, a -> val sq = if (i < 2) 0.62 else 0.85; f(x + r * rs[i] * pw(cos(a), sq), y + r * rs[i] * pw(sin(a), sq), zs[i] * high / 0.62) } }
/** A small round mark lying on a piece, looking along (a, b, c). */
private fun mark(x: Double, y: Double, z: Double, r: Double, a: Double, b: Double, c: Double, dye: Dye): Part { val l = sqrt(a * a + b * b + c * c); val n = f(a / l, b / l, c / l); val h = sqrt(n[0] * n[0] + n[1] * n[1]); val ux = -n[1] / h; val uy = n[0] / h; val wx = -n[2] * uy; val wy = n[2] * ux; val wz = n[0] * uy - n[1] * ux; val v = FloatArray(30)
    for (k in 0..9) { val t = TAU * k / 10; val p = (r * cos(t)).toFloat(); val q = (r * sin(t)).toFloat(); v[3 * k] = x.toFloat() + ux * p + wx * q; v[3 * k + 1] = y.toFloat() + uy * p + wy * q; v[3 * k + 2] = z.toFloat() + wz * q }; return Part(v, arrayOf(IntArray(10) { it }), arrayOf(dye), on = true) }

internal object Figures {
    /** The small clay elephant: 1 high, with its gold paper on. */
    val ELEPHANT: Beast by lazy { val c = Dye.CLAY; val rings = doubleArrayOf(-1.0, -0.94, -0.80, -0.60, -0.50, -0.42, -0.14, 0.14, 0.42, 0.50, 0.62, 0.80, 0.94, 1.0); val ps = ArrayList<Part>()
        ps += barrel(-0.09, 0.0, 0.625, 0.43, 0.265, 0.275, rings, 16, 0.86) { i, k -> val top = k in 0..7; val at = (rings[i] + rings[i + 1]) / 2; when { !top || abs(at) > 0.5 -> c; abs(at) > 0.42 || k == 0 || k == 7 -> Dye.RED; else -> Dye.GOLD } }
        for (x in listOf(-0.32, 0.17)) for (y in listOf(-0.135, 0.135)) ps += leg(x, y, 0.62, 0.105, c, Dye.NAIL)
        ps += lump(0.40, 0.0, 0.745, 0.19, 0.165, 0.20, 9, 14, 0.92) { _, _ -> c }
        for (s in listOf(-1.0, 1.0)) ps += mark(0.515, s * 0.128, 0.775, 0.021, 0.55, s * 0.9, 0.1, Dye.INK)
        ps += lump(0.355, 0.0, 0.88, 0.135, 0.125, 0.12, 7, 12) { _, _ -> c }
        for (s in listOf(-1.0, 1.0)) ps += ear(s)
        ps += tube(listOf(Triple(0.50, 0.72, 0.098), Triple(0.575, 0.625, 0.088), Triple(0.625, 0.50, 0.074), Triple(0.64, 0.37, 0.062), Triple(0.645, 0.25, 0.052), Triple(0.675, 0.155, 0.045), Triple(0.735, 0.115, 0.038), Triple(0.79, 0.135, 0.031)), { 0.0 }, 9, c)
        for (s in listOf(-1.0, 1.0)) ps += tube(listOf(Triple(0.50, 0.645, 0.030), Triple(0.60, 0.565, 0.027), Triple(0.70, 0.535, 0.020), Triple(0.78, 0.56, 0.007)), { s * (0.095 + 0.012 * it) }, 7, Dye.TUSK)
        ps += tube(listOf(Triple(-0.49, 0.70, 0.024), Triple(-0.55, 0.60, 0.019), Triple(-0.565, 0.47, 0.016), Triple(-0.555, 0.38, 0.030), Triple(-0.55, 0.32, 0.008)), { 0.0 }, 6, Dye.EAR)
        val neck = List(40) { k -> val a = TAU * k / 40; floatArrayOf((0.245 - 0.05 * sin(a) + 0.02).toFloat(), (0.218 * cos(a)).toFloat(), (0.665 + 0.255 * sin(a) - (if (sin(a) < 0) 0.06 * -sin(a) else 0.0)).toFloat(), 0.12f, cos(a).toFloat(), sin(a).toFloat()) }
        Beast(ps, -0.58f, 0.82f, 0.27f, neck, listOf(Offset(-0.32f, -0.135f), Offset(-0.32f, 0.135f), Offset(0.17f, -0.135f), Offset(0.17f, 0.135f)), 0.107f) }
    private fun ear(s: Double): Part { // a fan that opens backwards from the side of the head
        val rim = listOf(0.0 to 0.13, -0.09 to 0.16, -0.19 to 0.11, -0.235 to 0.0, -0.20 to -0.13, -0.12 to -0.215, -0.045 to -0.17, 0.0 to -0.07); val n = rim.size; val v = FloatArray(6 * n + 6); fun put(i: Int, a: Double, z: Double, out: Double) { v[3 * i] = (0.40 + a * 0.90).toFloat(); v[3 * i + 1] = (s * (0.150 - a * 0.46 + out)).toFloat(); v[3 * i + 2] = (0.765 + z).toFloat() }
        rim.forEachIndexed { i, (a, z) -> put(i, a, z, 0.012); put(n + i, a, z, -0.006) }; put(2 * n, -0.11, -0.02, 0.035); put(2 * n + 1, -0.11, -0.02, -0.022); val fs = ArrayList<IntArray>()
        for (i in 0 until n) { val j = (i + 1) % n; fs += if (s > 0) intArrayOf(i, 2 * n, j) else intArrayOf(i, j, 2 * n); fs += if (s > 0) intArrayOf(n + i, n + j, 2 * n + 1) else intArrayOf(n + i, 2 * n + 1, n + j) }
        return Part(v, fs.toTypedArray(), Array(fs.size) { Dye.EAR }) }

    val CAT: Beast by lazy { val c = Dye.STONE; val ps = ArrayList<Part>(); ps += lump(-0.06, 0.0, 0.30, 0.21, 0.17, 0.30, 9, 14, 0.9) { _, _ -> c }; ps += lump(0.04, 0.0, 0.45, 0.13, 0.12, 0.24, 8, 12) { _, _ -> c }
        for (y in listOf(-0.07, 0.07)) ps += leg(0.13, y, 0.42, 0.045, c, Dye.STONE); ps += lump(0.09, 0.0, 0.76, 0.155, 0.145, 0.135, 8, 14) { _, _ -> c }; for (s in listOf(-1.0, 1.0)) ps += mark(0.222, s * 0.055, 0.785, 0.022, 0.9, s * 0.45, 0.15, Dye.INK)
        ps += mark(0.247, 0.0, 0.735, 0.014, 1.0, 0.001, 0.05, Dye.RED); for (s in listOf(-1.0, 1.0)) ps += skin(3, 4, { _, _ -> c }) { i, a -> val r = 0.062 * (1 - i / 2.0) + 0.002; f(0.07 + r * 0.8 * cos(a), s * (0.075 + 0.008 * i) + r * sin(a), 0.84 + 0.08 * i) }
        ps += tube(listOf(Triple(-0.22, 0.06, 0.045), Triple(-0.33, 0.09, 0.042), Triple(-0.40, 0.20, 0.038), Triple(-0.38, 0.32, 0.034), Triple(-0.33, 0.38, 0.020)), { 0.0 }, 8, c); Beast(ps, -0.44f, 0.26f, 0.19f) }
    val BUS: Beast by lazy { val ps = ArrayList<Part>(); fun slab(x: Double, z: Double, l: Double, h: Double, w: Double, dye: Dye, roof: Dye = dye, e: Double = 0.3) = skin(4, 12, { i, _ -> if (i == 2) roof else dye }) { i, a -> val r = if (i == 0 || i == 3) 0.94 else 1.0; f(x + l * r * pw(cos(a), e), w * r * pw(sin(a), e), z + h * doubleArrayOf(-1.0, -0.86, 0.86, 1.0)[i]) }
        for (x in listOf(-0.55, 0.55)) for (y in listOf(-0.32, 0.32)) ps += skin(2, 14, { _, _ -> Dye.INK }, inside = true) { i, a -> f(x + 0.17 * cos(a), y + (i - 0.5) * 0.12, 0.17 + 0.17 * sin(a)) }
        ps += slab(0.0, 0.39, 0.95, 0.27, 0.36, Dye.BUS); ps += slab(-0.03, 0.80, 0.86, 0.20, 0.33, Dye.GLASS, Dye.BUS); Beast(ps, -0.96f, 0.96f, 0.36f) }
    val BALL: Beast by lazy { Beast(listOf(lump(0.0, 0.0, 0.5, 0.5, 0.5, 0.5, 13, 20) { _, k -> if (k % 4 < 2) Dye.GREEN else Dye.LIME }), -0.5f, 0.5f, 0.5f) }
    val BLOCK: Beast by lazy { Beast(listOf(skin(2, 4, { _, _ -> Dye.PAPER }) { i, a -> f(0.5 * sign(cos(a + PI / 4)), 0.5 * sign(sin(a + PI / 4)), i.toDouble()) }), -0.5f, 0.5f, 0.5f) }
    fun of(form: Form35): Beast? = when (form) { Form35.ELEPHANT -> ELEPHANT; Form35.CAT -> CAT; Form35.BUS -> BUS; Form35.BALL -> BALL; Form35.BLOCK -> BLOCK; else -> null }

    /** The outline of a figure seen from its side, 1 high, y up: what chalk on a wall would show. */
    fun outline(b: Beast, u: Float, front: Boolean = false): Path { var all = Path(); fun add(ps: List<P>) { if (ps.size < 3) return; val h = Path(); ps.forEachIndexed { i, p -> if (i == 0) h.moveTo((p.x * u).toFloat(), (-p.y * u).toFloat()) else h.lineTo((p.x * u).toFloat(), (-p.y * u).toFloat()) }; h.close(); all = Path.combine(PathOperation.Union, all, h) }
        for (p in b.parts) { if (p.on) continue; val c = List(p.n) { P(if (front) p.v[3 * it + 1] else p.v[3 * it], p.v[3 * it + 2]) }; if (!p.tangled) add(hull(c)) else { val round = p.faces.last().size; for (i in 0 until p.n / round - 1) add(hull(c.subList(i * round, (i + 2) * round))) } }; return all }
}
