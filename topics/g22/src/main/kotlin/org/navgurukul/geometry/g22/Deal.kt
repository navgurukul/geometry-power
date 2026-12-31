package org.navgurukul.geometry.g22

import kotlin.math.abs
import kotlin.random.Random

// The game's rules, with no Compose. Orders are squares; the sticks are sides. Two sticks at the block make a third side, and its square is what a tray holds.

/** What stands at one block: ids of sticks along the one side, along the other, and leaning across. −1 is nobody. Never more than two. */
internal data class Set2(val l: Int = -1, val u: Int = -1, val d: Int = -1) {
    val ids get() = listOf(l, u, d).filter { it >= 0 }
    val full get() = ids.size == 2
    fun without(id: Int) = Set2(if (l == id) -1 else l, if (u == id) -1 else u, if (d == id) -1 else d)
    /** [slot]: 0 along, 1 along the other side, 2 leaning. The one that has to go is the one that stood there, or else the last side across from it. */
    fun put(slot: Int, id: Int): Set2 { val s = without(id); return when (slot) { 0 -> if (s.u >= 0 && s.d >= 0) Set2(id, -1, s.d) else s.copy(l = id); 1 -> if (s.l >= 0 && s.d >= 0) Set2(-1, id, s.d) else s.copy(u = id); else -> if (s.l >= 0 && s.u >= 0) Set2(s.l, -1, id) else s.copy(d = id) } }
    val lean get() = d >= 0
    /** What the square on the third side holds, when [sq] says what the square on each stick holds. Null until two are set; 0 or less when the leaning one cannot reach across. */
    fun holds(sq: (Int) -> Int): Int? = if (!full) null else if (!lean) sq(l) + sq(u) else sq(d) - sq(if (l >= 0) l else u)
}

/** One game: [sticks] by length, [orders] in ladles. */
internal class Deal(val kind: Kind, val sticks: List<Int>, val orders: List<Int>) {
    enum class Kind { ORDERS, /** The new side goes back to the block as a stick. */ CHAIN, /** Can it be done at all? */ EVER, /** Write orders for a friend. */ WRITE }

    companion object {
        val FALLBACK = Deal(Kind.ORDERS, listOf(1, 2, 3, 4, 6, 7), listOf(5, 40, 20))
        /** Every pair of [sticks] (by place in the list) that makes [n], and whether one leans. */
        fun ways(sticks: List<Int>, n: Int): List<Triple<Int, Int, Boolean>> = sticks.indices.flatMap { i -> (i + 1 until sticks.size).flatMap { j -> val a = sticks[i] * sticks[i]; val b = sticks[j] * sticks[j]; listOfNotNull(if (a + b == n) Triple(i, j, false) else null, if (abs(a - b) == n) Triple(i, j, true) else null) } }
        /** How many ways fill all the orders with no stick used twice. */
        fun plans(sticks: List<Int>, orders: List<Int>): List<List<Triple<Int, Int, Boolean>>> { val out = ArrayList<List<Triple<Int, Int, Boolean>>>(); val each = orders.map { ways(sticks, it) }
            fun go(i: Int, used: Set<Int>, plan: List<Triple<Int, Int, Boolean>>) { if (i == orders.size) { out += plan; return }; for (w in each[i]) if (w.first !in used && w.second !in used) go(i + 1, used + w.first + w.second, plan + w) }
            go(0, emptySet(), emptyList()); return out }
        fun level(l: Double) = (1 + (l * 6.99).toInt()).coerceIn(1, 7)

        fun make(r: Random, level: Int): Deal = when (level) {
            1 -> few(r, 4, 1, lean = 0); 2 -> few(r, 4, 1, lean = 1); 3 -> few(r, 6, 2, lean = 1, twice = 1); 4 -> three(r)
            5 -> chain(r); 6 -> ever(r); else -> Deal(Kind.WRITE, (2..9).shuffled(r).take(5).sorted(), listOf(0, 0)) }
        /** [n] orders from [size] sticks, just [lean] of them with a leaning stick, and at least [twice] that look as if they could be made in two ways. */
        private fun few(r: Random, size: Int, n: Int, lean: Int, twice: Int = 0): Deal { repeat(3000) { val s = (1..if (n == 1) 8 else 12).shuffled(r).take(size); val orders = (0 until n).map { i -> val a = s[2 * i] * s[2 * i]; val b = s[2 * i + 1] * s[2 * i + 1]; if (i < lean) abs(a - b) else a + b }; val st = s.sorted(); val p = plans(st, orders)
                if (sound(orders) && p.isNotEmpty() && p.all { x -> x.count { it.third } == lean } && orders.count { ways(st, it).size > 1 } >= twice) return Deal(Kind.ORDERS, st, orders.shuffled(r)) }
            return if (n == 1) Deal(Kind.ORDERS, listOf(2, 3, 4, 6), listOf(if (lean == 0) 13 else 7)) else Deal(Kind.ORDERS, FALLBACK.sticks, listOf(5, 40)) }
        private fun sound(o: List<Int>) = o.all { it in 3..150 && !isSquare(it) } && o.toSet().size == o.size
        fun three(r: Random): Deal { repeat(3000) { val s = (1..12).shuffled(r).take(6); val lean = 1 + r.nextInt(2); val orders = (0..2).map { i -> val a = s[2 * i] * s[2 * i]; val b = s[2 * i + 1] * s[2 * i + 1]; if (i < lean) abs(a - b) else a + b }; val st = s.sorted()
                if (sound(orders) && orders.count { ways(st, it).size > 1 } >= 2 && plans(st, orders).size == 1) return Deal(Kind.ORDERS, st, orders.shuffled(r)) }
            return FALLBACK }
        /** An order that needs three sticks, two of them making a side for the third. */
        fun chain(r: Random): Deal { repeat(2000) { val s = (1..7).shuffled(r).take(3); val (a, b, c) = s.map { it * it }; val n = if (r.nextInt(3) > 0) a + b + c else c - a - b; val st = s.sorted(); if (sound(listOf(n)) && ways(st, n).isEmpty()) return Deal(Kind.CHAIN, st, listOf(n)) }; return Deal(Kind.CHAIN, listOf(1, 2, 3), listOf(14)) }
        /** Numbers that no two whole lengths make, long or short, and as many that some pair here does. */
        val NEVER = listOf(6, 14, 22, 30)
        fun ever(r: Random): Deal { val s = (1..7).toList(); return if (r.nextBoolean()) Deal(Kind.EVER, s, listOf(NEVER.random(r))) else Deal(Kind.EVER, s, listOf((5..60).filter { !isSquare(it) && ways(s, it).isNotEmpty() }.random(r))) }
    } }

/** The table while it is played. Sticks are named by their place; those made on the way come after the others. */
internal class Till(val deal: Deal, val squares: List<Int> = deal.sticks.map { it * it }, val sets: List<Set2> = deal.orders.map { Set2() }, val spent: Set<Int> = emptySet()) {
    fun sq(i: Int) = squares[i]
    val used get() = sets.flatMap { it.ids }.toSet()
    fun put(order: Int, slot: Int, id: Int): Till = if (id in spent) this else Till(deal, squares, sets.mapIndexed { i, s -> if (i == order) s.put(slot, id) else s.without(id) }, spent)
    fun back(id: Int) = Till(deal, squares, sets.map { it.without(id) }, spent)
    fun holds(order: Int) = sets[order].holds(::sq)
    val ready get() = sets.indices.all { (holds(it) ?: 0) > 0 }
    fun right(order: Int, orders: List<Int> = deal.orders) = holds(order) == orders[order]
    /** The third side of [order] is cut as a stick of its own, and the two that made it are gone. */
    fun cut(order: Int): Till { val n = holds(order) ?: return this; if (n <= 0) return this; return Till(deal, squares + n, sets.mapIndexed { i, s -> if (i == order) Set2() else s }, spent + sets[order].ids) }
    /** What a pour of [order] tells the app. Only a pair that would fill the order the other way shows a wrong rule. */
    fun evidence(order: Int): Pair<ThirdSquare, String>? { val n = deal.orders[order]; val h = holds(order) ?: return null; if (h <= 0 || n <= 0) return null; val s = sets[order]; val (x, y) = s.ids.map(::sq).sorted()
        return if (h == n) (if (s.lean) ThirdSquare(x, y, true, true) else ThirdSquare(x, y, false, true)) to "$n"
        else if (y - x == n) ThirdSquare(x, y, true, true) to "$h" else if (x + y == n) ThirdSquare(x, y, false, true) to "$h" else (if (n >= 5) ThirdSquare(1, n - 1, false, true, plain = true) else ThirdSquare(1, n + 1, true, true, plain = true)) to "$h" }
}
