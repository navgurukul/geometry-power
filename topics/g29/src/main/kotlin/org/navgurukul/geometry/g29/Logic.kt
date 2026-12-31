package org.navgurukul.geometry.g29

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// The mathematics of a circle that lets go. One spoke is 1. A way round is +1 for ↺ (anticlockwise, seen from above) and −1 for ↻.

internal object Bug {
    const val OUT = "flies-out"; const val BEND = "keeps-curving"; const val OTHER = "other-spin"; const val ANY = "any-line-square"
    const val NEAR = "near-enough"; const val LONG = "touch-is-long"; const val MIDDLE = "touch-at-middle"; const val LEFT = "leftover-90"
    val ALL = listOf(OUT, BEND, OTHER, ANY, NEAR, LONG, MIDDLE, LEFT)
}

internal fun sign(way: Int) = if (way > 0) "↺" else "↻"
/** The shortest signed turn from one direction to another, −180 (left out) to 180. */
internal fun swing(from: Double, to: Double): Double { val d = norm(to - from); return if (d > 180) d - 360 else d }

/** Something held on a circle, let go at rib [a] while it goes round the way [way]. */
internal data class Throw(val a: Double, val way: Int) {
    val tip get() = P.polar(1.0, a)
    /** The way it was going at that moment, and so the way it goes on. */
    val dir get() = norm(a + way * 90)
    /** Where it is after flying [s] spokes. */
    fun at(s: Double) = tip + P.polar(s, dir)
    /** Where someone would look for it who thinks the bending goes on, round a ring of two spokes. */
    fun bent(s: Double) = P.polar(1.0, a + 180) + P.polar(2.0, a + way * s / 2 * 180 / PI)
    /** Flying straight out along its rib. */
    fun out(s: Double) = P.polar(1 + s, a)
}

internal object Touch {
    /** How far a drop flies before it lands: 1.2 m from an umbrella of half a metre. */
    const val FLIGHT = 2.4
    /** How far from the middle everything is that has flown [s] spokes. */
    fun ring(s: Double) = sqrt(1 + s * s)
    /** From a place [d] spokes from the middle to where a line just touches the ring. */
    fun reach(d: Double) = sqrt(max(0.0, d * d - 1))
    fun half(d: Double) = acos(1 / d) * 180 / PI
    /** The rib that must let go to reach someone in direction [f], [d] spokes from the middle. */
    fun rib(f: Double, d: Double, way: Int) = norm(f - way * half(d))
    /** The rib that a wrong rule picks. */
    fun ribBy(bug: String, f: Double, d: Double, way: Int): Double? = when (bug) { Bug.OUT -> norm(f); Bug.OTHER -> rib(f, d, -way)
        Bug.BEND -> { val c = ((5 - d * d) / 4).coerceIn(-1.0, 1.0); val t = acos(c); norm(f - way * atan2(2 * sin(t), 2 * c - 1) * 180 / PI) }; else -> null }
    /** What a drawn or tapped path says about the rule behind it. */
    enum class Idea(val bug: String?) { ON(null), OUT(Bug.OUT), BEND(Bug.BEND), BACK(Bug.OTHER), SLANT(null) }
    /** Reads a finger's line, in spokes, for something let go at [t]. Null when it is too short to say anything. */
    fun read(line: List<P>, t: Throw): Idea? { if (line.size < 2) return null; val s = line.first(); val e = line.last(); val u = e - s; if (u.len < 0.45) return null
        val sag = line.maxOf { abs((u cross (it - s)) / u.len) } / u.len; val mid = line[line.size / 2]; val side = u cross (mid - s)
        // A bent line starts off along the ring and turns towards it all the way.
        if (sag > 0.085) { val first = line.firstOrNull { it far s > u.len * 0.3 } ?: mid; val off = abs(swing(t.dir, (first - s).dir)); if (side * t.way < 0 && off < 65) return Idea.BEND }
        val off = swing(t.a, u.dir) * t.way; return if (off in 63.0..117.0) Idea.ON else if (off in -35.0..35.0) Idea.OUT else if (off in -120.0..-60.0) Idea.BACK else Idea.SLANT }
}

// ---------------------------------------------------------------- the game

/** Somebody in the yard, in direction [f], [d] spokes from the middle. */
internal data class Guest(val name: String, val f: Double, val d: Double, val friend: Boolean) { val p get() = P.polar(d, f) }

/** A yard with people, a card for every drop (its way round), and [marks] places on the rim where a drop can let go. */
internal class Yard(val guests: List<Guest>, val cards: List<Int>, val marks: Int = 12) {
    val step = 360.0 / marks; val friends = guests.filter { it.friend }
    fun deg(mark: Int) = mark * step
    /** The first person a drop meets. */
    fun hit(mark: Int, way: Int): Guest? = first(Throw(deg(mark), way), guests)
    val hits: Map<Pair<Int, Int>, Guest?> by lazy { listOf(1, -1).flatMap { w -> (0 until marks).map { m -> (m to w) to hit(m, w) } }.toMap() }
    fun wins(plan: List<Int>): Boolean { if (plan.size != cards.size || plan.toSet().size != plan.size) return false; val wet = plan.indices.mapNotNull { hits[plan[it] to cards[it]] }; return wet.all { it.friend } && wet.toSet().size == friends.size }
    /** Every plan that works. Two cards of the same way are the same card, so swapping them is no new plan. */
    fun plans(most: Int = Int.MAX_VALUE): List<List<Int>> { val out = ArrayList<List<Int>>(); val plan = IntArray(cards.size); val order = cards.indices.sortedByDescending { cards[it] }; val n = friends.size
        fun go(k: Int, used: Long, wet: Int, got: Int) { if (out.size >= most || n - got > cards.size - k) return; if (k == order.size) { if (got == n) out += plan.toList(); return }; val c = order[k]; val from = if (k > 0 && cards[order[k - 1]] == cards[c]) plan[order[k - 1]] + 1 else 0
            for (m in from until marks) { if (marks <= 64 && used shr m and 1L == 1L || marks > 64 && (0 until k).any { plan[order[it]] == m }) continue; val g = hits[m to cards[c]]; if (g != null && !g.friend) continue; plan[c] = m; val i = if (g == null) -1 else friends.indexOf(g); val new = i >= 0 && wet shr i and 1 == 0
                go(k + 1, if (marks <= 64) used or (1L shl m) else 0L, if (i >= 0) wet or (1 shl i) else wet, got + if (new) 1 else 0) } }
        go(0, 0L, 0, 0); return out }
    /** How a plan is written down: the same for two plans that differ only by swapping like cards. */
    fun write(plan: List<Int>) = plan.indices.sortedWith(compareBy({ -cards[it] }, { plan[it] })).joinToString(" ") { sign(cards[it]) + (deg(plan[it])).roundToInt() + "°" }
    /** What someone with a wrong rule would do, who gives each card to the friend it is meant for in [best]. Null when it is no plan at all. */
    fun by(bug: String, best: List<Int>): List<Int>? { val p = best.indices.map { i -> val g = hits[best[i] to cards[i]] ?: return null; val a = Touch.ribBy(bug, g.f, g.d, cards[i]) ?: return null; Math.floorMod((a / step).roundToInt(), marks) }; return p.takeIf { it.toSet().size == it.size } }
    /** The one wrong rule that explains every card which went wrong, if there is one. */
    fun blame(plan: List<Int>, best: List<Int>): String? { val need = best.indices.associate { i -> i to hits[best[i] to cards[i]]!! }; val bad = plan.indices.filter { i -> hits[plan[i] to cards[i]]?.friend != true }; if (bad.isEmpty()) return null
        return listOf(Bug.OUT, Bug.OTHER, Bug.BEND).firstOrNull { b -> bad.all { i -> need.any { (k, g) -> cards[k] == cards[i] && Touch.ribBy(b, g.f, g.d, cards[i])!!.let { abs(swing(it, deg(plan[i]))) <= step / 2 + 1e-6 } } } } }

    companion object {
        /** Half as wide as a person: 14dp where a spoke is 72dp. */
        const val BODY = 14.0 / 72
        fun first(t: Throw, all: List<Guest>): Guest? { val u = P.polar(1.0, t.dir); return all.mapNotNull { g -> val v = g.p - t.tip; val along = v dot u; val off = abs(u cross v); if (off > BODY || along <= 0 || along > Touch.FLIGHT) null else g to along - sqrt(BODY * BODY - off * off) }.minByOrNull { it.second }?.first }
        private val FRIENDS = listOf("Meena", "Dev", "Asha", "Ravi"); private val ELDERS = listOf("Nani", "Postman")
        /** The yard of the design, worked out by hand and checked: only ↺ on ribs 0 and 3 and ↻ on rib 9 will do. */
        val CHECKED = Yard(listOf(Guest("Meena", 45.0, sqrt(2.0), true), Guest("Dev", 150.0, 2.0, true), Guest("Asha", 210.0, 2.0, true), Guest("Postman", 165.0, sqrt(2.0), false), Guest("Nani", 195.0, sqrt(2.0), false)), listOf(1, 1, -1))
        /** The 24 places to stand: near ones halfway between two ribs, far ones in line with a rib. */
        val SPOTS = (0 until 24).map { k -> k * 15.0 to if (k % 2 == 1) sqrt(2.0) else 2.0 }
        fun people(level: Int) = when (level) { 1 -> 1 to 0; 2 -> 2 to 1; 3 -> 3 to 2; else -> 4 to 2 }

        /** A yard with exactly one plan, in which every elder stands in some friend's way and no wrong rule wins. */
        fun make(rng: Random, level: Int, most: Int = 20000): Yard { if (level >= 5) return open(rng); val (f, e) = people(level)
            repeat(most) { val at = SPOTS.shuffled(rng).take(f + e); val gs = at.mapIndexed { i, (d, r) -> if (i < f) Guest(FRIENDS[i], d, r, true) else Guest(ELDERS[i - f], d, r, false) }; if (crowded(gs)) return@repeat
                val y = Yard(gs, List(f) { if (rng.nextBoolean()) 1 else -1 }); val ps = y.plans(2); if (ps.size == 1 && fair(y, ps[0])) return y }
            return if (level == 1) Yard(listOf(Guest("Dev", 150.0, 2.0, true)), listOf(1)) else CHECKED }
        internal fun crowded(gs: List<Guest>) = gs.indices.any { i -> (0 until i).any { gs[i].p far gs[it].p < 0.72 } }
        internal fun fair(y: Yard, best: List<Int>): Boolean = y.guests.filter { !it.friend }.all { x -> val rest = y.guests - x; y.friends.any { g -> listOf(1, -1).any { w -> val t = Throw(Touch.rib(g.f, g.d, w), w); first(t, y.guests) == x && first(t, rest) == g } } } &&
            listOf(Bug.OUT, Bug.OTHER, Bug.BEND).none { b -> y.by(b, best)?.let(y::wins) == true }
        /** No ribs: a mark every 5°, and friends anywhere from 1.35 to 2 spokes out. */
        fun open(rng: Random): Yard { while (true) { val n = 2; val gs = List(n) { Guest(FRIENDS[it], rng.nextInt(72) * 5.0 + rng.nextInt(5), 1.35 + rng.nextInt(14) * 0.05, true) } + Guest(ELDERS[rng.nextInt(2)], rng.nextInt(72) * 5.0, 1.35 + rng.nextInt(14) * 0.05, false); if (crowded(gs)) continue
            val y = Yard(gs, List(n) { if (rng.nextBoolean()) 1 else -1 }, 72); val aim = y.aimed() ?: continue; val elder = gs.last()
            val inWay = y.friends.any { g -> y.cards.any { w -> first(Throw(Touch.rib(g.f, g.d, w), w), gs) == elder } }
            if (inWay && listOf(Bug.OUT, Bug.OTHER, Bug.BEND).none { b -> y.by(b, aim)?.let(y::wins) == true }) return y } }
        /** Two drops already sit on ribs, one for each way round: where must a friend stand to get both? */
        fun meeting(rng: Random): Meeting { val a = rng.nextInt(12); val wide = if (rng.nextBoolean()) 3 else 4; return Meeting(a * 30.0, (a + wide) * 30.0) }
    }
    /** A plan in which every drop is aimed at the middle of a friend, as nearly as the marks allow. */
    fun aimed(): List<Int>? { fun go(i: Int, left: List<Guest>, sofar: List<Int>): List<Int>? { if (i == cards.size) return sofar; for (g in left) { val m = Math.floorMod((Touch.rib(g.f, g.d, cards[i]) / step).roundToInt(), marks); if (m !in sofar && hits[m to cards[i]] == g) go(i + 1, left - g, sofar + m)?.let { return it } }; return null }; return go(0, friends, emptyList()) }
}
/** Two drops, ↺ from [a] and ↻ from [b]: their lines cross halfway between the ribs, equally far along both. */
internal data class Meeting(val a: Double, val b: Double) { private val half = norm(b - a) / 2; val f = norm(a + half); val d = 1 / cos(half * PI / 180); val p = P.polar(d, f); val throws = listOf(Throw(a, 1), Throw(b, -1))
    fun wet(q: P) = throws.count { t -> Yard.first(t, listOf(Guest("", q.dir, q.len, true))) != null } }

// ---------------------------------------------------------------- lines near a wheel

/** A straight line [d] from the middle of a circle with spoke [r]. */
internal object Wire {
    fun meets(d: Double, r: Double, by: Double = 1e-9) = if (abs(d - r) <= by) 1 else if (d < r) 2 else 0
    /** How long the piece inside is. */
    fun inside(d: Double, r: Double) = if (d >= r) 0.0 else 2 * sqrt(r * r - d * d)
    /** A line through a spot on the rim that leans [lean] degrees away from just touching cuts off twice as many degrees of rim. */
    fun arc(lean: Double) = 2 * lean
    /** How far along that line its nearest spot to the middle lies, counted from the spot on the rim, on the side to which the lean opens. Twice as far it leaves the ring. */
    fun foot(lean: Double, r: Double) = r * sin(lean * PI / 180)
}

/** A stand of three bars, named by its corners: [ab], [bc] and [ca] long. */
internal data class Stand(val ab: Double, val bc: Double, val ca: Double) {
    private val s = (ab + bc + ca) / 2
    /** From each corner to where the pot touches, both ways alike. */
    val pa get() = s - bc; val pb get() = s - ca; val pc get() = s - ab
    val r get() = sqrt((s - ab) * (s - bc) * (s - ca) / s)
    val a = P(0.0, 0.0); val b = P(ab, 0.0); val c = ((ca * ca + ab * ab - bc * bc) / (2 * ab)).let { x -> P(x, sqrt(max(0.0, ca * ca - x * x))) }
    val o get() = P(pa, r); val ps get() = listOf(a, b, c)
    /** Starts with [x] at A and makes B and C match: what then comes back at A along the last bar. */
    fun back(x: Double) = ca - (bc - (ab - x))
}
/** "12", "9.8" or "2.5": no more digits than it needs. */
internal fun nice(v: Double, most: Int = 1): String { val m = if (most == 1) 10.0 else 100.0; val n = Math.round(abs(v) * m) / m; return (if (v < 0 && n > 0) "−" else "") + if (n == Math.rint(n)) "${n.toLong()}" else "$n" }
internal fun deg(v: Double) = nice(v) + "°"
