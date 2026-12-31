package org.navgurukul.geometry.g15

import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.along
import org.navgurukul.geometry.core.geo.flip
import org.navgurukul.geometry.core.geo.foot
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.core.geo.meetPieces
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.simple
import org.navgurukul.geometry.core.learn.Look
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.random.Random

// Pure rules: mirrors, twins, the wrong rules people use, light, boats, walks, halls and clocks. No Compose here.

/** The wrong ideas. These ids are kept on phones for ever. */
internal object Bug { const val PAGE = "page-across"; const val SLID = "stays-parallel"; const val ONE = "one-side-only"; const val GLASS = "on-the-glass"
    const val NUMBER = "wrong-number"; const val HOME = "always-from-home"; const val MIDDLE = "middle-spot"; const val BACK = "step-back-more"
    val ALL = listOf(PAGE, SLID, ONE, GLASS, NUMBER, HOME, MIDDLE, BACK) }

/** 3, −2.5, 0.3: at most one decimal, with a proper minus. */
internal fun num(v: Double): String { val r = Math.round(abs(v) * 10); val s = if (r % 10 == 0L) "${r / 10}" else "${r / 10}.${r % 10}"; return if (v < 0 && r != 0L) "−$s" else s }
internal fun place(p: P) = "(${num(p.x)}, ${num(p.y)})"
internal fun places(ps: List<P>) = ps.joinToString(" ") { place(it) }
/** 4.999999999 is 5. */
internal fun neat(v: Double): Double { val r = round(v * 1e6) / 1e6; return if (r == 0.0) 0.0 else r }
internal fun neat(p: P) = P(neat(p.x), neat(p.y))
internal fun whole(p: P, step: Double = 1.0) = P(neat(round(p.x / step) * step), neat(round(p.y / step) * step))
internal fun isWhole(v: Double) = abs(v - round(v)) < 1e-6
internal fun isWhole(p: P) = isWhole(p.x) && isWhole(p.y)

/** A straight mirror through [at], going on for ever along [run]. */
internal data class Glass(val at: P, val run: P) {
    val to get() = at + run
    /** One step square to it, on the left going along [run]. */
    val n: P get() = run.unit.left
    fun twin(p: P) = neat(flip(p, at, to))
    fun twins(ps: List<P>) = ps.map { twin(it) }
    fun foot(p: P) = foot(p, at, to)
    /** Steps from the mirror, above 0 on the side of [n]. */
    fun off(p: P) = (p - at) dot n
    fun along(p: P) = (p - at) dot run.unit
    fun on(t: Double) = at + run.unit * t
    /** Its direction, from 0 (level) up to 180. */
    val lean: Double get() { val d = run.dir % 180; return if (d > 180 - 1e-7) 0.0 else d }
    val level get() = lean < 1e-6
    val upright get() = abs(lean - 90) < 1e-6
    val slant get() = !level && !upright
    /** Exactly halfway between level and upright. */
    val even get() = abs(abs(lean - 90) - 45) < 1e-6
    fun same(o: Glass, by: Double = 1e-6) = abs(o.off(at)) <= by && abs(o.off(on(1.0))) <= by
    fun moved(m: (P) -> P) = Glass(m(at), m(to) - m(at))
    /** "x = 3", "y = −x + 1", "y = 2x + 1", "y = x/2". */
    fun name(): String { if (upright) return "x = ${num(at.x)}"; if (level) return "y = ${num(at.y)}"
        val m = run.y / run.x; val r = Exact.rat(neat(m), 9); val c = neat(at.y - m * at.x)
        val x = when { r == null -> "${num(m)}x"; abs(r.n) == 1L && r.d == 1L -> if (r.n < 0) "−x" else "x"; r.d == 1L -> "${num(m)}x"; else -> (if (r.n < 0) "−" else "") + (if (abs(r.n) == 1L) "x" else "${abs(r.n)}x") + "/${r.d}" }
        return "y = $x" + if (num(c) == "0") "" else if (c > 0) " + ${num(c)}" else " − ${num(-c)}" }
    companion object {
        /** The only mirror that swaps these two. */
        fun between(p: P, q: P) = Glass(mid(p, q), (q - p).left)
        fun up(k: Number) = Glass(P(k, 0), P(0, 1))
        fun across(k: Number) = Glass(P(0, k), P(1, 0))
        /** y = x + k and y = −x + k. */
        fun rising(k: Number) = Glass(P(0, k), P(1, 1))
        fun falling(k: Number) = Glass(P(0, k), P(1, -1))
    }
}

/** Something that lies somewhere: turned [deg] anticlockwise, and face down when [over]. */
internal data class Pose(val at: P, val deg: Double = 0.0, val over: Boolean = false) { fun twin(g: Glass) = Pose(g.twin(at), 2 * g.run.dir - deg, !over) }

/** What each wrong rule does. */
internal object Wrong {
    /** Along the page to the mirror, then the same again: sideways for a steep mirror, up or down for a flat one. At 45° it could be either, so both. */
    fun pages(g: Glass, p: P): List<P> { val steep = abs(g.lean - 90); val ways = if (steep < 45 - 1e-6) listOf(P(1, 0)) else if (steep > 45 + 1e-6) listOf(P(0, 1)) else listOf(P(1, 0), P(0, 1))
        return ways.mapNotNull { w -> meet(g.at, g.to, p, p + w)?.let { neat(it * 2.0 - p) } } }
    /** Slid over without turning it over, the gap to the mirror kept. */
    fun slid(g: Glass, ps: List<P>): List<P> { val d = ps.map { g.off(it) }; return ps.map { neat(it - g.n * (d.min() + d.max())) } }
    /** The corners on the smaller side stay where they are. Only for a figure that crosses the mirror. */
    fun oneSide(g: Glass, ps: List<P>): List<P>? { val d = ps.map { g.off(it) }; if (d.min() > -1e-6 || d.max() < 1e-6 || abs(d.max() + d.min()) < 1e-6) return null; val stay = if (d.max() < -d.min()) 1 else -1
        return ps.mapIndexed { i, p -> if (d[i] * stay > 0) p else g.twin(p) } }
    fun onGlass(g: Glass, p: P) = neat(g.foot(p))
}

/** What a place put by hand says: the true one when it is close enough, else the wrong rule whose place it is close to, else only itself. */
internal class Said(val text: String, val right: Boolean, val bug: String? = null)
internal fun read(put: P, truth: P, wrong: Map<String, P>, slack: Double): Said { if (put.near(truth, slack)) return Said(place(truth), true)
    val near = wrong.entries.filter { it.value far truth > 0.05 }.minByOrNull { it.value far put }
    return if (near != null && near.value.near(put, slack) && near.value far put < put far truth) Said(place(near.value), false, near.key) else Said(place(put).let { if (it == place(truth)) "beside $it" else it }, false) }

// ------------------------------------------------------------------------------------------------ light

/**
 * A room at night, seen from above, in its own steps: x runs along the mirror, y is how far out from it. The torch is over 0, the keys are [l] further along.
 * One step is 30 cm.
 */
internal class DarkRoom(val p: Double, val q: Double, val l: Double) {
    val torch = P(0.0, p); val keys = P(l, q); val twin = P(l, -q)
    /** Where light has to touch the mirror. */
    val spot = l * p / (p + q)
    val middle = l / 2
    /** A light sent to the middle comes out as far from the mirror as it began. */
    val shoe = P(l, p)
    val steps = hypot(l, p + q)
    private val high = (p + q) / 2
    val low = P(middle - 0.9, high - 0.65); val top = P(middle + 0.9, high + 0.65)
    val cupboard = listOf(low, P(top.x, low.y), top, P(low.x, top.y))
    val roof = max(p, q) + 1.5; val left = -1.4; val right = l + 1.4
    enum class Lit(val say: String) { KEYS("the 'keys'"), SHOE("an old 'shoe'"), CUPBOARD("the 'cupboard'"), WALL("an empty 'wall'") }
    /** Where the light goes that is sent to place [m] of the mirror: its bends, its end, and what it lights there. */
    fun shine(m: Double): Pair<List<P>, Lit> { val a = P(m, 0.0); val d = P(m, p).unit; var best = 1e9; var lit = Lit.WALL
        fun hit(t: Double, w: Lit) { if (t > 1e-6 && t < best) { best = t; lit = w } }
        if (d.x > 1e-9) hit((right - m) / d.x, Lit.WALL); if (d.x < -1e-9) hit((left - m) / d.x, Lit.WALL); hit(roof / d.y, Lit.WALL)
        for (i in 0..3) meetPieces(a, a + d * 60.0, cupboard[i], cupboard[(i + 1) % 4])?.let { hit(a far it, Lit.CUPBOARD) }
        // Things are caught by the light when its edge touches them.
        fun ball(c: P, r: Double, w: Lit) { val t = (c - a) dot d; val off = abs(d cross (c - a)); if (t > 0 && off < r) hit(t - 0.15, w) }
        ball(keys, REACH, Lit.KEYS); if (shoe far keys > 0.9) ball(shoe, REACH, Lit.SHOE)
        return listOf(torch, a, a + d * best) to lit }
    /** True when nothing stands in the way of the right path, and the cupboard does block the straight one. */
    val fair get() = isWhole(spot) && abs(spot - middle) >= 1 - 1e-9 && spot in 1.0..l - 1.0 && shine(spot).second == Lit.KEYS && shine(middle).second.let { it != Lit.KEYS } && cupboard.indices.any { meetPieces(torch, keys, cupboard[it], cupboard[(it + 1) % 4]) != null } &&
        cupboard.indices.all { i -> val c = cupboard[i]; gapToPiece(c, torch, P(spot, 0.0)) > 0.35 && gapToPiece(c, P(spot, 0.0), keys) > 0.35 }
    companion object { const val REACH = 0.5
        val ALL: List<DarkRoom> by lazy { (1..6).flatMap { p -> (1..6).flatMap { q -> (6..12).map { l -> DarkRoom(p.toDouble(), q.toDouble(), l.toDouble()) } } }.filter { it.p != it.q && it.fair && it.p + it.q >= 4 } }
        val FIRST = DarkRoom(2.0, 3.0, 10.0)
        /** Long rooms, where a light sent to the middle finds the shoe: the first bet can be wrong in a way that says something. */
        val LONG: List<DarkRoom> by lazy { ALL.filter { it.l in 9.0..10.0 && max(it.p, it.q) <= 4 && it.shine(it.middle).second == Lit.SHOE } } } }

/** Two mirrors in a corner, on the two roads. The light goes from [torch] to the upright one, then to the level one, then to [lamp]. */
internal class Nook(val torch: P, val lamp: P) {
    /** The lamp's twin in the level mirror, and that twin's twin in the upright one. */
    val once = P(lamp.x, -lamp.y); val twice = P(-lamp.x, -lamp.y)
    val first = P(0.0, neat(torch.y - torch.x * (torch.y + lamp.y) / (torch.x + lamp.x)))
    val then = P(neat((lamp.x * torch.y - torch.x * lamp.y) / (torch.y + lamp.y)), 0.0)
    val fair get() = isWhole(first) && isWhole(then) && first.y >= 1 && then.x >= 1 && torch far lamp > 2.5 && first.y <= 6 && then.x <= 6 && abs(torch.x - lamp.x) > 0.5
    /** Light sent to height [y] of the upright mirror: it bounces there, then on the floor mirror, and flies on to the far edge. */
    fun shine(y: Double, far: Double = 7.4): List<P> { val a = P(0.0, y); val d = P(torch.x, y - torch.y).unit; val out = arrayListOf(torch, a)
        var at = a; var go = d; if (go.y < -1e-9) { val t = -at.y / go.y; val hit = at + go * t; if (hit.x < far) { out += hit; at = hit; go = P(go.x, -go.y) } }
        // It stops at the lamp when it passes over it.
        val t = (lamp - at) dot go; if (out.size == 3 && t > 0 && abs(go cross (lamp - at)) < 0.35) { out += lamp; return out }
        val ends = listOfNotNull(((far - at.x) / go.x).takeIf { go.x > 1e-9 }, ((far - at.y) / go.y).takeIf { go.y > 1e-9 }, (-at.y / go.y).takeIf { go.y < -1e-9 }); out += at + go * (ends.filter { it > 1e-6 }.minOrNull() ?: 1.0); return out }
    companion object { val ALL: List<Nook> by lazy { (2..7).flatMap { a -> (1..6).flatMap { b -> (1..7).flatMap { c -> (1..6).map { d -> Nook(P(a, b), P(c, d)) } } } }.filter { it.fair } } } }

/** From a house to a river and on to a garden: how far apart they are along the river, and how far each is from it. */
internal class Walk(val p: Double, val q: Double, val l: Double) { val best = l * p / (p + q); val least = hypot(l, p + q); val middle = l / 2; fun total(x: Double) = hypot(x, p) + hypot(l - x, q) }
/** The four reasons why nothing beats the straight way to the twin. Some lean on others; any order in which nothing comes before what it leans on is a good proof. */
internal object Chain { private val LEANS = listOf(emptySet(), setOf(0), emptySet(), setOf(1, 2)); val size get() = LEANS.size; fun may(next: Int, said: Collection<Int>) = next in LEANS.indices && next !in said && said.containsAll(LEANS[next]) }
internal fun two(v: Double) = String.format(java.util.Locale.ROOT, "%.2f", v).trimEnd('0').trimEnd('.')

/** A flat mirror and someone standing before it, in cm. The person's twin is as far behind as they are in front, so the glass stands halfway: it needs half their height. */
internal class Stand(val tall: Double, val eye: Double) { val need = tall / 2; val low = eye / 2; val high = (eye + tall) / 2
    /** The part of the person that this much glass shows, from whatever distance: feet are 0. */
    fun sees(bottom: Double, top: Double): Pair<Double, Double> { val lo = 2 * bottom - eye; val hi = 2 * top - eye; return lo.coerceIn(0.0, tall) to hi.coerceIn(0.0, tall) } }

/** The time a clock seems to say in a mirror, in minutes after 12:00. */
internal fun clockTwin(min: Int) = (720 - min).mod(720)
internal fun clock(min: Int): String { val h = min.mod(720) / 60; return "${if (h == 0) 12 else h}:${"${min.mod(60)}".padStart(2, '0')}" }

// ------------------------------------------------------------------------------------------------ boats

/**
 * A harbour cut in two by a line of buoys. The learner's boat has clear water; its twin is on the other side, in a channel between rocks.
 * [mine]: the way the learner's boat has to go, along the tiles. The channel is the twin of that way.
 */
internal class Harbour(val glass: Glass, val mine: List<P>) {
    val channel = glass.twins(mine); val start get() = mine.first(); val goal get() = channel.last()
    fun off(q: P) = channel.zipWithNext().minOf { (a, b) -> gapToPiece(q, a, b) }
    fun free(q: P) = off(q) <= ROOM + 1e-6
    /** The learner's boat goes as far towards [to] as the rocks round its twin let it. */
    fun go(from: P, to: P): P { var q = glass.twin(from); val end = glass.twin(to); val n = (q far end).div(0.08).toInt() + 1; val step = (end - q) / n.toDouble()
        for (i in 1..n) { var r = q + step; if (!free(r)) { val c = channel.zipWithNext().map { (a, b) -> near(r, a, b) }.minBy { it far r }; r = c + (r - c).unit * ROOM; if (r far q > 0.12) r = q }; q = r }
        return glass.twin(q) }
    val home get() = { q: P -> q far goal < 0.55 }
    companion object { const val HALF = 0.82; const val ROOM = 0.46; const val W = 5.3; const val H = 6.2
        private fun near(p: P, a: P, b: P): P { val d = b - a; val t = (((p - a) dot d) / (d dot d)).coerceIn(0.0, 1.0); return along(a, b, t) }
        private fun inside(p: P, edge: Double = 0.5) = abs(p.x) <= W - edge && abs(p.y) <= H - edge
        /** [run] is the way the buoys go. [legs] of the channel turn by quarter turns, tile by tile. */
        fun make(run: P, legs: Int, rng: Random): Harbour { val g = Glass(P.O, run); val dirs = listOf(P(1, 0), P(0, 1), P(-1, 0), P(0, -1))
            val open = (-5..5).flatMap { x -> (-6..6).map { P(x, it) } }.filter { inside(it) && inside(g.twin(it), HALF + 0.05) && abs(g.off(it)) >= 1.35 }.toSet()
            repeat(4000) { val ps = arrayListOf(open.random(rng)); var d = rng.nextInt(4); val side = g.off(ps[0])
                repeat(legs) { val at = ps.last(); val to = (2..4).map { n -> neat(at + dirs[d] * n.toDouble()) }.filter { it in open && g.off(it) * side > 0 }; if (to.isEmpty()) return@repeat; ps += to.random(rng); d = (d + if (rng.nextBoolean()) 1 else 3) % 4 }
                if (ps.size != legs + 1) return@repeat; val h = Harbour(g, ps)
                if (ps.first() far ps.last() < 3) return@repeat
                // Parts of the channel that are not neighbours stay well apart, or a boat could slip across.
                val s = ps.zipWithNext(); if (s.indices.any { i -> (i + 2 until s.size).any { j -> meetPieces(s[i].first, s[i].second, s[j].first, s[j].second) != null || listOf(s[i].first, s[i].second).any { gapToPiece(it, s[j].first, s[j].second) < 2.4 } || listOf(s[j].first, s[j].second).any { gapToPiece(it, s[i].first, s[i].second) < 2.4 } } }) return@repeat
                return h }
            val r = g.run.unit; val far = g.n * -3.0; return Harbour(g, listOf(whole(far - r * 2.0), whole(far + r * 2.0))) } } }

// ------------------------------------------------------------------------------------------------ the hall

/** Guests and twins on the tiles of a hall, 11 by 11, with (0, 0) in the middle. [ghosts] have no twin. */
internal class Hall(val level: Int, val people: List<P>, val glass: Glass, val ghosts: Set<Int>) {
    val couples = couples(people, glass)
    /** The side where the real guests stand: the ghost's. 0 when nobody can tell. */
    val real = ghosts.firstOrNull()?.let { if (glass.off(people[it]) > 0) 1 else -1 } ?: 0
    val tiles get() = level != 5
    companion object { const val EDGE = 5.5
        fun couples(ps: List<P>, g: Glass): List<Pair<Int, Int>> = ps.indices.flatMap { i -> (i + 1 until ps.size).filter { j -> g.twin(ps[i]).near(ps[j], 1e-6) }.map { i to it } }
        fun alone(ps: List<P>, g: Glass): List<Int> { val c = couples(ps, g).flatMap { listOf(it.first, it.second) }.toSet(); return ps.indices.filter { it !in c && abs(g.off(ps[it])) > 1e-6 } }
        /** Every mirror that swaps at least one couple, with how many it swaps, best first. */
        fun glasses(ps: List<P>): List<Pair<Glass, Int>> { val out = ArrayList<Pair<Glass, Int>>(); for (i in ps.indices) for (j in i + 1 until ps.size) { val g = Glass.between(ps[i], ps[j]); if (out.none { it.first.same(g) }) out += g to couples(ps, g).size }; return out.sortedByDescending { it.second } }
        private val SLANTS = listOf(P(1, 1), P(1, -1), P(1, 2), P(1, -2), P(2, 1), P(2, -1))
        fun couplesAt(level: Int) = when (level) { 1 -> 2; 2 -> 3; 3 -> 4; 4 -> 5; else -> 4 }
        fun runs(level: Int) = when (level) { 1 -> listOf(P(1, 0), P(0, 1)); 2 -> listOf(P(1, 1), P(1, -1)); else -> SLANTS }
        /** Checked by hand, for the day when chance finds nothing. */
        val KNOWN = Hall(3, listOf(P(3, -3), P(-5, 1), P(2, 0), P(-2, 2), P(0, -4), P(-4, -2), P(4, -1), P(-4, 3), P(3, 4)), Glass(P(0, 1), P(1, 2)), setOf(8))
        /** Two places on half tiles, well apart, through which this mirror can be hung. */
        fun hooks(g: Glass): Pair<P, P>? { val all = (-10..10).flatMap { x -> (-10..10).map { P(x / 2.0, it / 2.0) } }.filter { abs(g.off(it)) < 1e-6 }; val a = all.minByOrNull { g.along(it) } ?: return null; val b = all.maxBy { g.along(it) }; return if (a far b < 3.9) null else a to b }
        fun make(level: Int, rng: Random): Hall { val n = couplesAt(level); val spare = when (level) { 6 -> if (rng.nextBoolean()) 0 else 2; else -> 1 }
            repeat(300) { val g = Glass(P(rng.nextInt(-3, 4) / if (level > 2) 1.0 else 2.0, rng.nextInt(-3, 4) / if (level > 2) 1.0 else 2.0), runs(level).random(rng)); if (hooks(g) == null) return@repeat
                fun ok(p: P) = abs(p.x) <= 5 && abs(p.y) <= 5
                val open = (-5..5).flatMap { x -> (-5..5).map { P(x, it) } }.filter { g.off(it) > 0.7 && isWhole(g.twin(it)) && ok(g.twin(it)) }.shuffled(rng); val ps = ArrayList<P>()
                for (p in open) { if (ps.size == 2 * n) break; val q = g.twin(p); if (p far q >= 2 && ps.all { it far p >= 2 && it far q >= 2 }) { if (rng.nextBoolean()) { ps += p; ps += q } else { ps += q; ps += p } } }
                if (ps.size < 2 * n) return@repeat; val side = if (rng.nextBoolean()) 1 else -1
                for (p in (-5..5).flatMap { x -> (-5..5).map { P(x, it) } }.shuffled(rng)) { if (ps.size == 2 * n + spare) break; val q = g.twin(p); if (g.off(p) * side > 0.7 && abs(q.x) <= 5.3 && abs(q.y) <= 5.3 && ps.all { it far p >= 2 && it far q > 0.9 }) ps += p }
                if (ps.size < 2 * n + spare) return@repeat
                val order = ps.indices.shuffled(rng); val people = order.map { ps[it] }; val all = glasses(people); if (all[0].second != n || !all[0].first.same(g) || all.size > 1 && all[1].second >= n) return@repeat
                if (level >= 3 && all.none { (o, k) -> !o.slant && k >= 2 }) return@repeat
                return Hall(level, people, g, order.indices.filter { order[it] >= 2 * n }.toSet()) }
            return if (level == 1) Hall(1, listOf(P(-3, 2), P(3, 2), P(-1, -3), P(1, -3), P(-4, -1)), Glass(P.O, P(0, 1)), setOf(4)) else if (level == 2) Hall(2, listOf(P(-3, 1), P(1, -3), P(0, 4), P(4, 0), P(-4, -2), P(-2, -4), P(2, 5)), Glass(P.O, P(1, 1)), setOf(6)) else if (level == 6) Hall(6, KNOWN.people.dropLast(1), KNOWN.glass, emptySet()) else Hall(level, KNOWN.people, KNOWN.glass, KNOWN.ghosts) }
    } }

// ------------------------------------------------------------------------------------------------ places for figures

/** Turns a level layout as [look] asks, but never leaves its mirror so close to level or upright that going along the page would look right. */
internal fun lean(ps: List<P>, run: P, look: Look, rng: Random, least: Double = 17.0): (P) -> P { val m = look.posing(ps, rng, closed = false); val d = (m(run) - m(P.O)).dir.mod(90.0)
    if (d in least..90 - least) return m; val by = (if (d < 45) least + rng.nextDouble() * 14 - d else 90 - least - rng.nextDouble() * 14 - d); val c = m(P.O); return { p -> org.navgurukul.geometry.core.geo.spin(m(p), c, by) } }
