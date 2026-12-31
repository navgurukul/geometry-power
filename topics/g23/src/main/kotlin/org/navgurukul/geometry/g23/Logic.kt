package org.navgurukul.geometry.g23

import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.geo.Kind
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.math.Rat
import org.navgurukul.geometry.core.math.gcd
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

// Whole-number geometry on dots. Nothing here is measured: a corner is square when a·c + b·d is 0, and never "nearly".

/** The wrong rules this topic looks for. The ids are saved on phones: never rename one. */
internal object Bug {
    const val SAME = "same-is-square"; const val MINUS = "minus-only"; const val SWAP = "swap-only"; const val LOST = "minus-lost"
    const val RUN = "run-first"; const val GAP = "half-gap"; const val COUNT = "count-dots"; const val EQUAL = "equal-sides-do"
    val ALL = listOf(SAME, MINUS, SWAP, LOST, RUN, GAP, COUNT, EQUAL)
}

/** The address of a dot, or the step from one dot to another: [x] across and [y] up. */
internal data class S(val x: Int, val y: Int) {
    operator fun plus(o: S) = S(x + o.x, y + o.y)
    operator fun minus(o: S) = S(x - o.x, y - o.y)
    operator fun unaryMinus() = S(-x, -y)
    operator fun times(k: Int) = S(x * k, y * k)
    /** 0 exactly when the two steps are square-on (or one of them is no step at all). */
    infix fun dot(o: S) = x * o.x + y * o.y
    /** 0 exactly when they run the same way or straight back. */
    infix fun cross(o: S) = x * o.y - y * o.x
    /** The side times itself. */
    val sq get() = x * x + y * y
    /** A quarter turn to the left, and to the right. */
    val left get() = S(-y, x)
    val right get() = S(y, -x)
    val swapped get() = S(y, x)
    val minused get() = S(x, -y)
    /** Along a row or a column. */
    val flat get() = x == 0 || y == 0
    val still get() = x == 0 && y == 0
    val p get() = P(x, y)
    val long get() = Exact.root(sq)
    override fun toString() = "(${n(x)}, ${n(y)})"
    companion object { val O = S(0, 0) }
}
/** A whole number with a true minus sign. */
internal fun n(k: Int) = if (k < 0) "−${-k}" else "$k"
/** In a sum: a minus number stands in brackets. */
internal fun b(k: Int) = if (k < 0) "(−${-k})" else "$k"
/** Half of [twice]: "1½", "−½", "4". */
internal fun half(twice: Int): String { val a = abs(twice); val s = if (twice < 0) "−" else ""; return if (a % 2 == 0) "$s${a / 2}" else "$s${if (a > 1) "${a / 2}" else ""}½" }
/** An address given by its doubles, so that halves stay exact. */
internal fun halves(d: S) = "(${half(d.x)}, ${half(d.y)})"
/** "3 across, 1 up", "2 back, 4 down". */
internal fun walk(s: S): String { fun one(k: Int, on: String, off: String) = "${abs(k)} ${if (k < 0) off else on}"
    return if (s.still) "no step" else if (s.y == 0) one(s.x, "across", "back") else if (s.x == 0) one(s.y, "up", "down") else one(s.x, "across", "back") + ", " + one(s.y, "up", "down") }
/** "−3 + 3" from two numbers: how the square-on test reads. */
internal fun sum(a: Int, b: Int) = "${n(a)} ${if (b < 0) "−" else "+"} ${abs(b)}"
/** The square-on test in full: "3 × (−1) + 1 × 3". */
internal fun test(u: S, v: S) = "${b(u.x).let { if (u.x < 0) n(u.x) else it }} × ${b(v.x)} + ${b(u.y)} × ${b(v.y)}"
/** Two slopes side by side: "'4 ÷ 5 = 0.8', but '5 ÷ 6 ≈ 0.83'". Steps of this topic are short, so two different slopes always differ in the first two places. */
internal fun slopes(u: S, v: S): String { fun one(s: S): String { val k = s.y * 100.0 / s.x; val r = Math.round(k).toInt(); val whole = abs(k - r) < 1e-9; val a = abs(r); val shown = "${if (r < 0) "−" else ""}${a / 100}" + (if (a % 100 == 0) "" else "." + "%02d".format(java.util.Locale.US, a % 100).trimEnd('0')); return "${n(s.y)} ÷ ${b(s.x)} ${if (whole) "=" else "≈"} $shown" }
    return "'${one(u)}'${if (u cross v == 0) " and" else ", but"} '${one(v)}'" }
/** Up ÷ across as a tidy fraction; null when there is no across. */
internal fun slope(s: S): String? = if (s.x == 0) null else Rat.of(s.y, s.x).toString()
/** The size of the corner between two steps that start at one dot, 0 to 180. */
internal fun corner(u: S, v: S) = org.navgurukul.geometry.core.geo.angle(u.p, P.O, v.p)
/** Rounded for reading. A corner that is not square never reads 90°. */
internal fun degrees(u: S, v: S): String { val a = corner(u, v); val r = Math.round(a).toInt(); return if (r == 90 && u dot v != 0) "%.1f°".format(java.util.Locale.US, a).let { if (it == "90.0°") (if (a < 90) "just under 90°" else "just over 90°") else it } else "$r°" }

// ------------------------------------------------------------------------------------------------ the wrong rules, as rules

internal object Wrong {
    /** Leaves the minus of the starting address out: 3 − (−2) becomes 3 − 2. */
    fun lost(from: S, to: S) = S(to.x - abs(from.x), to.y - abs(from.y))
    /** Counts dots along the longer rod and calls that the length. */
    fun count(s: S) = max(abs(s.x), abs(s.y))
}

// ------------------------------------------------------------------------------------------------ naming shapes by their steps

/** Every true name of a parallelogram whose sides are the steps [u] and [v]; none when it is flat. */
internal fun made(u: S, v: S): Set<Kind> { if (u cross v == 0) return emptySet(); val out = HashSet(Kind.PARALLELOGRAM.names)
    if (u dot v == 0) out += Kind.RECTANGLE.names; if (u.sq == v.sq) out += Kind.RHOMBUS.names; if (u dot v == 0 && u.sq == v.sq) out += Kind.SQUARE.names; return out }
/** Every true name of the four-sided figure with these corners in order, by whole numbers alone. None when its sides cross or it is flat. */
internal fun names(q: List<S>): Set<Kind> { val s = q.indices.map { q[(it + 1) % 4] - q[it] }; val bends = s.indices.map { s[it] cross s[(it + 1) % 4] }
    if (bends.any { it == 0 } || !org.navgurukul.geometry.core.geo.simple(q.map { it.p })) return emptySet()
    val out = HashSet<Kind>(); val round = bends.all { it > 0 } || bends.all { it < 0 }; out += Kind.QUADRILATERAL.names; if (round) out += Kind.CONVEX.names else out += Kind.CONCAVE.names
    if (s[0].sq == s[1].sq && s[2].sq == s[3].sq || s[1].sq == s[2].sq && s[3].sq == s[0].sq) out += Kind.KITE.names
    if (round && (s[0] cross s[2] == 0 || s[1] cross s[3] == 0)) out += Kind.TRAPEZIUM.names
    if ((s[0] + s[2]).still) out += made(s[0], s[1]); return out }
/** The name that says most. */
internal fun closest(has: Set<Kind>): Kind? = listOf(Kind.SQUARE, Kind.RECTANGLE, Kind.RHOMBUS, Kind.PARALLELOGRAM, Kind.KITE, Kind.TRAPEZIUM, Kind.QUADRILATERAL).firstOrNull { it in has }
/** The corners drawn by [u] and [v], there and back, from [from]. */
internal fun ring(from: S, u: S, v: S) = listOf(from, from + u, from + u + v, from + v)
/** Four corners that are a square, in order round it, whatever order they came in; null when they are none. */
internal fun squareOf(q: Set<S>): List<S>? { if (q.size != 4) return null; val a = q.first(); val rest = q - a
    for (x in rest) for (y in rest) if (x != y) { val r = listOf(a, x, x + y - a, y); if (r.toSet() == q && Kind.SQUARE in names(r)) return r }; return null }

/** All dots [sq] = a² + b² away from the lamp, going round from the row to the right. */
internal fun touched(sq: Int): List<S> { val r = Math.sqrt(sq.toDouble()).toInt() + 1; return (-r..r).flatMap { x -> (-r..r).map { S(x, it) } }.filter { it.sq == sq }.sortedBy { it.p.dir } }
/** The sizes a square with its corners on dots can have. */
internal fun standing(most: Int) = (1..most).filter { touched(it).isNotEmpty() }

// ------------------------------------------------------------------------------------------------ where the elbow can start

/** A line to pour, and room for the three quarter turns that bring it home. */
internal data class Start(val at: S, val step: S) { val end get() = at + step
    val square get() = listOf(at, at + step, at + step + step.left, at + step.left)
    companion object {
        private val STEPS = listOf(S(3, 1), S(3, 2), S(4, 1), S(2, 1))
        /** Every start whose square stays on the floor and keeps clear of the lamp. */
        fun all(room: Int = 5) = STEPS.flatMap { s -> (-room..room).flatMap { x -> (-room..room).map { Start(S(x, it), s) } } }.filter { it.fair(room) }
        fun Start.fair(room: Int) = square.all { abs(it.x) <= room && abs(it.y) <= room } && square.indices.all { org.navgurukul.geometry.core.geo.gapToPiece(P.O, square[it].p, square[(it + 1) % 4].p) >= 0.9 } && at.x < 0 && at.y < 0
        val FIRST = Start(S(-4, -3), S(3, 1))
        /** With room to turn the line about its end, and to lay it end to end. */
        fun pick(rng: Random) = if (rng.nextInt(3) == 0) FIRST else ALL.random(rng)
        val ALL by lazy { all().filter { (it.end + it.step).let { e -> e.x <= 5 && e.y <= 5 } } }
    } }

/** Tilted squares to be called out in the dark: no level side, on the floor, and not only in one corner of it. */
internal fun called(rng: Random): List<S> { val steps = listOf(S(4, 1), S(3, 2), S(2, 3), S(3, 1), S(4, 2), S(1, 3))
    while (true) { val s = steps.random(rng); val a = S(rng.nextInt(-4, 3), rng.nextInt(-4, 2)); val q = ring(a, s, s.left)
        if (q.all { abs(it.x) <= 4 && abs(it.y) <= 5 && !it.still } && q.count { it.x < 0 || it.y < 0 } >= 2) return q } }

// ------------------------------------------------------------------------------------------------ nearly in a row, nearly square-on

/** Two steps an eye cannot judge. [row]: are they one slant (three dots in a row)? Else: are they square-on? */
internal data class Bet(val row: Boolean, val u: S, val v: S) {
    /** How far the numbers miss: 0 when it is true. */
    val miss get() = if (row) u cross v else u dot v
    val yes get() = miss == 0
    /** Three dots for a row, the two ends about a corner at the lamp otherwise. */
    val dots get() = if (row) listOf(S.O, u, u + v) else listOf(u, S.O, v)
    /** For a row, how far the middle dot lies off the string, in steps. For a corner, how far the end lies from its true place. */
    val off get() = if (row) abs(miss) / Math.sqrt((u + v).sq.toDouble()) else abs(miss) / Math.sqrt(u.sq.toDouble())
    companion object {
        val FIRST = Bet(true, S(5, 3), S(8, 5)); val SECOND = Bet(false, S(8, 5), S(-5, 9))
        fun row(rng: Random, yes: Boolean): Bet { while (true) { val u = S(rng.nextInt(2, 8), rng.nextInt(1, 6)); val b = if (yes) { val g = gcd(u.x.toLong(), u.y.toLong()).toInt(); val w = S(u.x / g, u.y / g); Bet(true, w * rng.nextInt(1, 4), w * rng.nextInt(1, 4)) } else Bet(true, u, S(rng.nextInt(2, 9), rng.nextInt(1, 7)))
            val all = b.u + b.v; if (all.x in 9..13 && all.y <= 9 && min(b.u.x, b.v.x) >= 3 && (if (yes) b.miss == 0 else abs(b.miss) in 1..2) && b.u.y != b.u.x) return if (rng.nextBoolean()) b else Bet(true, b.u.minused, b.v.minused) } }
        fun corner(rng: Random, yes: Boolean): Bet { while (true) { val u = S(rng.nextInt(3, 9), rng.nextInt(2, 7)); if (u.x == u.y) continue; val v = if (yes) u.left.let { l -> val g = gcd(abs(l.x).toLong(), l.y.toLong()).toInt(); S(l.x / g, l.y / g) * rng.nextInt(1, 4) } else u.left + S(rng.nextInt(-1, 2), rng.nextInt(-1, 2))
            val b = Bet(false, u, v); if (v.y !in 3..9 || v.x !in -8..-2 || v == u.left && !yes) continue; val a = corner(u, v); if (if (yes) v != u.left else !b.yes && abs(a - 90) in 1.5..8.0) return b } }
    } }

// ------------------------------------------------------------------------------------------------ the game: three doorsteps

internal enum class Want(val kind: Kind) { SQUARE(Kind.SQUARE), RECTANGLE(Kind.RECTANGLE), RHOMBUS(Kind.RHOMBUS); val a get() = kind.a }
/** A stencil draws one step, there and back. It may show the step itself or two addresses; [across] when it is a line from corner to corner, given by its ends. */
internal data class Stencil(val from: S, val to: S, val shows: Shows = Shows.STEP) { enum class Shows { STEP, ENDS, ACROSS }
    val step get() = to - from; val mid2 get() = from + to
    val text get() = if (shows == Shows.STEP) "$step" else "$from to $to"
    companion object { fun of(s: S) = Stencil(S.O, s) } }

/** Every true name of what two stencils draw together. */
internal fun drawn(a: Stencil, b: Stencil): Set<Kind> = if (a.shows != Stencil.Shows.ACROSS) made(a.step, b.step) else names(listOf(a.from, b.from, a.to, b.to))
/** The corners they draw. */
internal fun outline(a: Stencil, b: Stencil): List<S> = if (a.shows != Stencil.Shows.ACROSS) ring(S.O, a.step, b.step) else listOf(a.from, b.from, a.to, b.to)

/** A street: what each door wants, and the stencils that must serve them all. A plan gives each door two stencils. */
internal data class Street(val level: Int, val wants: List<Want>, val stencils: List<Stencil>) {
    /** Every way to share the stencils out that [suits] every door. Two doors with the same wish count as one way. */
    fun ways(suits: (Want, Stencil, Stencil) -> Boolean = { w, a, b -> w.kind in drawn(a, b) }): List<List<Set<Int>>> { val out = ArrayList<List<Set<Int>>>()
        fun go(door: Int, left: List<Int>, plan: List<Set<Int>>) { if (door == wants.size) { out += plan; return }
            for (i in left.indices) for (j in i + 1 until left.size) { val a = left[i]; val b = left[j]; val twin = (0 until door).lastOrNull { wants[it] == wants[door] }; if (twin != null && plan[twin].min() > a) continue
                if (suits(wants[door], stencils[a], stencils[b])) go(door + 1, left - a - b, plan + listOf(setOf(a, b))) } }
        go(0, stencils.indices.toList(), emptyList()); return out }
    /** The chance to serve the street by luck: one plan among all there are. Two doors with the same wish may be swapped. */
    val luck: Double get() { var all = 1.0; var left = stencils.size; repeat(wants.size) { all *= left * (left - 1) / 2; left -= 2 }; return (if (wants.toSet().size < wants.size) 2 else 1) / all }
    fun works(plan: List<Set<Int>>) = wants.indices.all { d -> plan[d].toList().let { (a, b) -> wants[d].kind in drawn(stencils[a], stencils[b]) } }
    /** One text for each way, however twin doors were served. */
    fun say(plan: List<Set<Int>>): String { val by = wants.indices.groupBy { wants[it] }; val tidy = arrayOfNulls<Set<Int>>(wants.size); for ((_, ds) in by) ds.zip(ds.map { plan[it] }.sortedBy { it.min() }).forEach { (d, s) -> tidy[d] = s }
        return wants.indices.joinToString("|") { d -> tidy[d]!!.sorted().joinToString("+") { "${'A' + it}" } } }
    /** How each wrong rule would share them, where it leaves only one way. */
    val byBug: Map<String, String> by lazy { if (stencils.any { it.shows == Stencil.Shows.ACROSS }) return@lazy emptyMap() // the rules speak of sides, and these lines are no sides
        val truth = ways().map(::say).toSet(); RULES.mapNotNull { (bug, rule) -> ways(rule).map(::say).distinct().singleOrNull()?.takeIf { it !in truth }?.let { bug to it } }.toMap() }

    companion object {
        /** The design's own street, checked by hand. */
        val KNOWN = Street(2, listOf(Want.SQUARE, Want.RECTANGLE, Want.RHOMBUS), listOf(S(2, 3), S(-6, -3), S(2, -4), S(4, 2), S(-4, 2), S(-3, 2)).map(Stencil::of))
        private fun rule(square: (S, S) -> Boolean, same: (S, S) -> Boolean) = { w: Want, a: Stencil, b: Stencil -> val u = a.step; val v = b.step; u cross v != 0 && when (w) { Want.SQUARE -> square(u, v) && same(u, v); Want.RECTANGLE -> square(u, v); Want.RHOMBUS -> same(u, v) } }
        private val even = { u: S, v: S -> u.sq == v.sq }; private val right = { u: S, v: S -> u dot v == 0 }
        /** The same street seen through a wrong rule. */
        val RULES = mapOf(Bug.SWAP to rule({ u, v -> v cross u.swapped == 0 }, even), Bug.MINUS to rule({ u, v -> v cross u.minused == 0 }, even), Bug.COUNT to rule(right) { u, v -> Wrong.count(u) == Wrong.count(v) },
            Bug.EQUAL to { w, a, b -> a.step cross b.step != 0 && when (w) { Want.RECTANGLE -> a.step dot b.step == 0; else -> a.step.sq == b.step.sq } })

        private fun fits(u: S, v: S) = abs(u.x) + abs(v.x) <= 10 && abs(u.y) + abs(v.y) <= 10
        private fun any(rng: Random, most: Int = 6) = S(rng.nextInt(-most, most + 1), rng.nextInt(-most, most + 1))
        /** A true pair of steps for a door. */
        private fun pair(w: Want, flat: Boolean, rng: Random): Pair<S, S> { while (true) { val u = any(rng); if (u.still || u.sq < 5 || !flat && u.flat) continue
            when (w) { Want.SQUARE -> { if (abs(u.x) == abs(u.y)) continue; val v = if (rng.nextBoolean()) u.left else u.right; if (fits(u, v)) return u to v }
                Want.RECTANGLE -> { val v = any(rng); if (v.still || u dot v != 0 || u.sq == v.sq || v.sq < 5 || abs(v.x) == abs(v.y) || v.flat || !fits(u, v)) continue; return u to v }
                Want.RHOMBUS -> { val v = any(rng); if (u.sq != v.sq || u cross v == 0 || !fits(u, v)) continue; val a = corner(u, v).let { min(it, 180 - it) }; if (a !in 32.0..81.0) continue; if (if (flat) u.flat == v.flat else v.flat) continue; return u to v } } } }
        /** A street of its own at [level], 1 to 4, that can be served in exactly one way. */
        fun make(level: Int, rng: Random): Street { if (level >= 5) return across(rng); val wants = when (level) { 1 -> listOf(Want.SQUARE, Want.RECTANGLE); 4 -> listOf(Want.RHOMBUS, Want.RECTANGLE, Want.RHOMBUS); else -> Want.entries }.shuffled(rng)
            repeat(1000) { val ps = wants.mapIndexed { i, w -> pair(w, level == 4 && i == wants.indexOf(Want.RHOMBUS), rng) }; val steps = ps.flatMap { it.toList() }.map { if (rng.nextBoolean()) it else -it }; if (steps.indices.any { i -> (0 until i).any { steps[it] == steps[i] || steps[it] == -steps[i] } }) return@repeat
                val order = steps.indices.shuffled(rng); val st = order.map { i -> if (level != 3) Stencil.of(steps[i]) else apart(steps[i], rng) }; val s = Street(level, wants, st)
                val ways = s.ways(); if (ways.size != 1) return@repeat; val own = ways[0].toSet(); val pairs = st.indices.flatMap { i -> (0 until i).map { setOf(it, i) } }
                fun two(p: Set<Int>) = p.toList().let { (a, b) -> st[a].step to st[b].step }
                // Something must tempt: a square-on pair that belongs to no door, and equal lengths that lean.
                val lure = pairs.any { it !in own && two(it).let { (u, v) -> u dot v == 0 } }; val lean = pairs.any { two(it).let { (u, v) -> u.sq == v.sq && u dot v != 0 && u cross v != 0 } }
                if (level == 1 || level == 4 || lure && lean) return s }
            return KEPT[level] ?: KNOWN }
        private fun apart(s: S, rng: Random): Stencil { while (true) { val a = any(rng, 5); val b = a + s; if (abs(b.x) <= 6 && abs(b.y) <= 6 && (a.x < 0 || a.y < 0) && !a.still && !b.still) return Stencil(a, b, Stencil.Shows.ENDS) } }
        /** Lines from corner to corner, given by their ends. Four of the six share one middle. */
        private fun across(rng: Random): Street { val wants = Want.entries.shuffled(rng)
            repeat(1000) { val m = listOf(any(rng, 2), any(rng, 2)); if (m[0] == m[1]) return@repeat; val lone = rng.nextInt(3)
                val ps = wants.mapIndexed { i, w -> var u: S; var v: S; var k = 0; do { u = any(rng, 4); v = any(rng, 4); if (k++ > 4000) return@repeat } while (u.sq < 4 || v.sq < 4 || u cross v == 0 || w.kind != closest(names(listOf(u, v, -u, -v))) || corner(u, v).let { it < 30 || it > 150 }); val c = m[if (i == lone) 1 else 0]; listOf(Stencil(c - u, c + u, Stencil.Shows.ACROSS), Stencil(c - v, c + v, Stencil.Shows.ACROSS)) }
                val st = ps.flatten().map { if (rng.nextBoolean()) it else it.copy(from = it.to, to = it.from) }; if (st.any { abs(it.from.x) > 6 || abs(it.to.x) > 6 || abs(it.from.y) > 6 || abs(it.to.y) > 6 }) return@repeat; if (st.map { setOf(it.from, it.to) }.toSet().size < 6) return@repeat
                val s = Street(5, wants, st.shuffled(rng)); if (s.ways().size == 1) return s }
            return KEPT.getValue(5) }
        /** The known street with one stencil pushed out of place by a dot or two: nobody can win it, until that step is mended. */
        fun broken(rng: Random): Street { while (true) { val i = rng.nextInt(6); val d = S(rng.nextInt(-1, 2), rng.nextInt(-1, 2)); val s = KNOWN.copy(stencils = KNOWN.stencils.mapIndexed { k, x -> if (k == i) Stencil.of(x.step + d) else x }); if (!d.still && !s.stencils[i].step.still && s.ways().isEmpty()) return s } }
        /** One checked street for each level, should luck run out. */
        val KEPT = mapOf(1 to Street(1, listOf(Want.SQUARE, Want.RECTANGLE), listOf(S(3, 1), S(-2, 4), S(1, -3), S(2, 1)).map(Stencil::of)), 2 to KNOWN,
            3 to Street(3, KNOWN.wants, KNOWN.stencils.zip(listOf(S(-1, 1), S(4, 2), S(-3, 5), S(-2, -1), S(1, -4), S(2, -3))).map { (s, a) -> Stencil(a, a + s.step, Stencil.Shows.ENDS) }),
            4 to Street(4, listOf(Want.RHOMBUS, Want.RECTANGLE, Want.RHOMBUS), listOf(S(5, 0), S(2, 3), S(4, 2), S(-3, -4), S(1, -2), S(-2, 3)).map(Stencil::of)),
            5 to Street(5, listOf(Want.SQUARE, Want.RECTANGLE, Want.RHOMBUS), listOf(S(0, 0) to S(1, 3), S(0, 0) to S(-3, 1), S(0, 0) to S(4, 2), S(0, 0) to S(2, 4), S(1, -1) to S(2, 1), S(1, -1) to S(-2, 4)).map { (c, h) -> Stencil(c - h, c + h, Stencil.Shows.ACROSS) }))
    } }
