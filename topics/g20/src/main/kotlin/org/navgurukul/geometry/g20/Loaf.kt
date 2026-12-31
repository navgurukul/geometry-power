package org.navgurukul.geometry.g20

import org.navgurukul.geometry.kit.Problem
import kotlin.math.abs
import kotlin.random.Random

// Crust and Crumb: the engine of the game. No Compose.

/** What someone wants on the plate. */
internal data class Want(val crust: Int, val squares: Int) { override fun toString() = "$crust & $squares" }

/** A flat loaf, whole or with a piece missing. Its crust is one ring. */
internal class Tin(val cells: Set<At>) {
    val wide = cells.maxOf { it.x } + 1; val high = cells.maxOf { it.y } + 1; val ring = Loop.rings(cells).single(); val crust = Loop.edge(cells); val squares = cells.size
    private val rim = ring.toSet()
    fun onRim(p: At) = p in rim
    /** Inside lines only: a square of the loaf on both sides. */
    fun cuttable(r: Rod) = r.sides.all { it in cells }
    /** The square behind each metre of crust, in order round the loaf. */
    val behind: List<At> = ring.indices.map { i -> Rod.between(ring[i], ring[(i + 1) % ring.size]).sides.single { it in cells } }
    val rimSquares = behind.toSet().size
    fun crustOf(piece: Set<At>) = piece.sumOf { c -> (0..3).count { c.to(it) !in cells } }
    fun want(piece: Set<At>) = Want(crustOf(piece), piece.size)
    /** The fewest squares a piece with this much crust can have: every crust needs its square, and only a corner square has two. */
    fun leastFor(crust: Int): Int = if (crust <= 0) 0 else if (crust >= this.crust) rimSquares else behind.indices.minOf { i -> (0 until crust).map { behind[(i + it) % behind.size] }.toSet().size }
    fun pieces(cuts: Collection<List<At>>): List<Set<At>> = pieces(cuts.flatMap { p -> p.zipWithNext { a, b -> Rod.between(a, b) } }.toSet())
    fun pieces(cut: Set<Rod>): List<Set<At>> { val left = cells.toMutableSet(); val out = ArrayList<Set<At>>()
        while (left.isNotEmpty()) { val from = left.minWith(compareBy({ it.y }, { it.x })); val seen = hashSetOf(from); val todo = arrayListOf(from)
            while (todo.isNotEmpty()) { val c = todo.removeAt(todo.size - 1); for (d in 0..3) { val n = c.to(d); if (n in cells && n !in seen && c.rod(d) !in cut) { seen += n; todo += n } } }; out += seen; left -= seen }
        return out }

    /** Everything that [n] − 1 cuts without a bend can put on the plates. */
    fun straight(n: Int): Set<List<Want>> { val out = HashSet<List<Want>>()
        fun go(cut: Set<Rod>, left: Int) { if (left == 0) { out += pieces(cut).map(::want).sortedWith(ORDER); return }
            for (r in cells.flatMap { listOf(it.rod(0), it.rod(1)) }) if (cuttable(r) && r !in cut) { val line = hashSetOf(r); for (way in listOf(1, -1)) { var q = r; while (true) { val end = if (way > 0) q.b else q.a; if (onRim(end) || cut.any { it.a == end || it.b == end }) break
                q = if (way > 0) Rod(q.b, q.up) else Rod(if (q.up) q.a.to(3) else q.a.to(2), q.up); line += q } }; val now = cut + line; if (pieces(now).size == pieces(cut).size + 1) go(now, left - 1) } }
        go(emptySet(), n - 1); return out }
    companion object { val ORDER = compareBy<Want>({ it.crust }, { it.squares })
        val small = Tin(Loop.box(5, 4)); val loaf = Tin(Loop.box(6, 5)); val fair = Tin(Loop.box(6, 6))
        /** A corner was eaten: as much crust as the whole loaf. */ val corner = Tin(Loop.box(6, 5) - At(5, 4))
        /** A bite from a side: two more crusts. */ val notch = Tin(Loop.box(6, 5) - At(2, 4)) }
}

/** One loaf and who wants what. [rest]: the baker keeps a piece that nobody ordered. */
internal class Order(val tin: Tin, val wants: List<Want>, val names: List<String>, val level: Int, val answer: Map<At, Int>, val rest: Boolean = false) {
    val people get() = wants.size; val pieces get() = wants.size + if (rest) 1 else 0; val cuts get() = pieces - 1
    /** Which piece goes to whom: the way of sharing that misses least. With [rest], one piece is left over. */
    fun share(ps: List<Set<At>>): List<Int> { val has = ps.map(tin::want); fun miss(p: Int, i: Int) = abs(wants[p].crust - has[i].crust) + abs(wants[p].squares - has[i].squares)
        return ways(ps.indices.toList(), people).minBy { w -> w.withIndex().sumOf { (p, i) -> miss(p, i) } } }
    fun filled(ps: List<Set<At>>) = ps.size == pieces && share(ps).withIndex().all { (p, i) -> tin.want(ps[i]) == wants[p] }
    val asked get() = Asked(wants.joinToString(", "), 0.35 + 0.07 * level)
    /** What is on the plates, as an answer. Somebody who took a corner square for one crust is told by the plates: squares right, and as many squares on the rim as crusts were asked for. */
    fun given(ps: List<Set<At>>): String { if (filled(ps)) return asked.answer; val s = share(ps); var once = 0; var right = 0
        for ((p, i) in s.withIndex()) { val has = tin.want(ps[i]); if (has == wants[p]) right++ else if (has.squares == wants[p].squares && ps[i].count { c -> (0..3).any { c.to(it) !in tin.cells } } == wants[p].crust) once++ }
        return if (once > 0 && once + right >= maxOf(1, people - 1)) ONCE else s.joinToString(", ") { tin.want(ps[it]).toString() } }
    companion object { const val ONCE = "corners once"
        private fun ways(left: List<Int>, n: Int): List<List<Int>> = if (n == 0) listOf(emptyList()) else left.flatMap { x -> ways(left - x, n - 1).map { listOf(x) + it } } }
}
/** The first serving, reported as a question about both numbers at once. */
internal class Asked(override val answer: String, override val difficulty: Double) : Problem { override val family = Fam.BOTH; override val bugAnswers = mapOf(Bug.CORNER to Order.ONCE) }

internal object Baker { const val LAST = 5; private const val TRIES = 2000
    /** Drawn by hand and checked: straight cuts cannot do it. Top row first. */
    private fun drawn(tin: Tin, rows: String): Map<At, Int> = rows.split(' ').let { rs -> rs.flatMapIndexed { j, r -> r.mapIndexedNotNull { i, c -> "ABC".indexOf(c).takeIf { it >= 0 }?.let { At(i, rs.size - 1 - j) to it } } }.toMap().also { require(it.keys == tin.cells) } }
    private fun of(tin: Tin, own: Map<At, Int>, names: List<String>, level: Int, rest: Boolean = false): Order { val n = own.values.max() + 1; val w = (0 until n).map { k -> tin.want(own.filterValues { it == k }.keys) }; return Order(tin, if (rest) w.dropLast(1) else w, names, level, own, rest) }
    val classic get() = of(Tin.loaf, drawn(Tin.loaf, "AABBCC AABBCC ABBBBC ABBBBC AAACCC"), listOf("Kabir", "Nani", "Mina"), 3)
    val fair get() = of(Tin.fair, drawn(Tin.fair, "AAACCC AAACCC AAACCC AABBCC ABBBBC BBBBBB"), listOf("Kabir", "Nani", "Mina"), 5)

    /** Loaves are made backwards, so that every order can be filled: the crust is shared out in runs, never inside a corner square, and each run grows inwards until the loaf is full. */
    fun grow(r: Random, tin: Tin, n: Int): Map<At, Int>? { val m = tin.behind.size; val free = (0 until m).filter { tin.behind[it] != tin.behind[(it + 1) % m] }; val ends = free.shuffled(r).take(n).sorted(); val own = HashMap<At, Int>()
        for (k in 0 until n) { var i = (ends[k] + 1) % m; while (true) { if (own.getOrPut(tin.behind[i]) { k } != k) return null; if (i == ends[(k + 1) % n]) break; i = (i + 1) % m } }
        val pull = List(n) { 0.3 + r.nextDouble() }
        while (own.size < tin.cells.size) { val next = tin.cells.filter { it !in own }.flatMap { c -> (0..3).mapNotNull { d -> own[c.to(d)]?.let { c to it } } }; if (next.isEmpty()) return null; var x = r.nextDouble() * next.sumOf { pull[it.second] }; val (c, k) = next.firstOrNull { x -= pull[it.second]; x <= 0 } ?: next.last(); own[c] = k }
        return own.takeIf { (0 until n).all { k -> Loop.joined(own.filterValues { it == k }.keys) } } }

    fun make(r: Random, level: Int, names: List<String> = listOf("Kabir", "Nani", "Mina")): Order {
        if (level >= 5 && r.nextBoolean()) return of(Tin.fair, fair.answer, names, 5)
        val tin = when (level) { 1, 2 -> Tin.small; 3 -> Tin.loaf; 5 -> Tin.fair; else -> if (r.nextBoolean()) Tin.corner else Tin.notch }; val n = if (level <= 2) 2 else 3
        repeat(TRIES) { val own = grow(r, tin, n) ?: return@repeat; val w = (0 until n).map { k -> tin.want(own.filterValues { it == k }.keys) }; if (w.any { it.crust < 2 || it.squares < 4 }) return@repeat
            // Bite against softness: whoever wants the most squares wants the least crust, and no straight cuts will do.
            val soft = w.indices.maxBy { w[it].squares }; if (level > 1 && w.indices.any { it != soft && (w[it].crust <= w[soft].crust || w[it].squares == w[soft].squares) }) return@repeat
            if (level > 1 && w.sortedWith(Tin.ORDER) in straights(tin, n)) return@repeat
            // The one who likes it soft is always the grandmother.
            val turn = if (n == 3) own.mapValues { (_, k) -> if (k == soft) 1 else if (k == 1) soft else k } else own.mapValues { (_, k) -> if (k == soft) 1 else 0 }
            return of(tin, turn, names.take(if (level == 1) 1 else n), level, rest = level == 1) }
        return classic }
    private val known = HashMap<Pair<Tin, Int>, Set<List<Want>>>()
    private fun straights(tin: Tin, n: Int) = synchronized(known) { known.getOrPut(tin to n) { tin.straight(n) } }

    /** What the third person gets, when two orders are written by hand; null when that is no order at all. */
    fun third(tin: Tin, a: Want, b: Want) = Want(tin.crust - a.crust - b.crust, tin.squares - a.squares - b.squares).takeIf { it.crust >= 0 && it.squares >= 1 }
    /** The first order that no piece of this loaf can fill, whatever its shape. */
    fun impossible(tin: Tin, wants: List<Want>): Int? = wants.indexOfFirst { it.squares < tin.leastFor(it.crust) }.takeIf { it >= 0 }
}

/** The cuts on a loaf while they are drawn: lines along the squares, from the rim to the rim or to another cut. */
internal data class Cuts(val tin: Tin, val most: Int, val done: List<List<At>> = emptyList(), val now: List<At> = emptyList()) {
    private val used: Set<Rod> get() = (done + listOf(now)).flatMap { p -> p.zipWithNext { a, b -> Rod.between(a, b) } }.toSet()
    val full get() = done.size == most && now.isEmpty(); val pieces get() = tin.pieces(done)
    private fun met(p: At) = tin.onRim(p) || done.any { p in it }
    private fun open(p: At, q: At, used: Set<Rod>) = Rod.between(p, q).let { tin.cuttable(it) && it !in used }
    /** Where a new cut may begin. */
    fun starts(): List<At> = if (done.size == most || now.isNotEmpty()) emptyList() else { val u = used; (tin.ring + done.flatten()).distinct().filter { p -> (0..3).any { open(p, p.to(it), u) } } }
    fun start(p: At) = if (p in starts()) copy(now = listOf(p)) else this
    /** Where the line can go next. One step back is always allowed. */
    fun next(): List<At> = now.lastOrNull()?.let { e -> val u = used; (0..3).map { e.to(it) }.filter { q -> now.size > 1 && q == now[now.size - 2] || q !in now && open(e, q, u) } } ?: emptyList()
    /** One step further, or back. The cut is done when it meets the rim or another cut. */
    fun step(q: At): Cuts = if (q !in next()) this else if (now.size > 1 && q == now[now.size - 2]) copy(now = now.dropLast(1)) else (now + q).let { if (met(q)) copy(done = done + listOf(it), now = emptyList()) else copy(now = it) }
    fun rub() = if (now.isNotEmpty()) copy(now = emptyList()) else copy(done = done.dropLast(1))
    /** Bends that can be folded over their square, with where each would go. */
    fun bends(): Map<At, At> = if (now.isNotEmpty()) emptyMap() else buildMap { for ((i, p) in done.withIndex()) for (k in 1 until p.size - 1) { val a = p[k - 1]; val v = p[k]; val b = p[k + 1]; if (a.x == b.x || a.y == b.y) continue
        val w = At(a.x + b.x - v.x, a.y + b.y - v.y); if (done.withIndex().any { (j, o) -> j != i && v in o } || done.any { w in it } || tin.onRim(w) || !tin.cuttable(Rod.between(a, w)) || !tin.cuttable(Rod.between(w, b))) continue; put(v, w) } }
    fun fold(v: At): Cuts { val w = bends()[v] ?: return this; return copy(done = done.map { p -> p.map { if (it == v) w else it } }) }
}
