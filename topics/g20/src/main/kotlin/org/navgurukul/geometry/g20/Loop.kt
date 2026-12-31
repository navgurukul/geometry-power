package org.navgurukul.geometry.g20

import org.navgurukul.geometry.core.geo.P

// Squares and rods. No Compose here.

/** A square by its lower left corner, or a crossing of the lines. y goes up. */
internal data class At(val x: Int, val y: Int) {
    /** The next one: 0 right, 1 up, 2 left, 3 down. */
    fun to(d: Int) = when (d.mod(4)) { 0 -> At(x + 1, y); 1 -> At(x, y + 1); 2 -> At(x - 1, y); else -> At(x, y - 1) }
    val p get() = P(x, y)
    val middle get() = P(x + 0.5, y + 0.5)
}

/** One metre of edge, from [a] to the crossing next to it: to the right, or [up]. */
internal data class Rod(val a: At, val up: Boolean) {
    val b get() = if (up) a.to(1) else a.to(0)
    /** The two squares it lies between. */
    val sides get() = if (up) listOf(a, a.to(2)) else listOf(a, a.to(3))
    companion object { fun between(p: At, q: At) = if (p.x == q.x) Rod(At(p.x, minOf(p.y, q.y)), true) else Rod(At(minOf(p.x, q.x), p.y), false) }
}
/** The rod on side [d] of a square. */
internal fun At.rod(d: Int) = when (d.mod(4)) { 0 -> Rod(to(0), true); 1 -> Rod(to(1), false); 2 -> Rod(this, true); else -> Rod(this, false) }

/** A corner square whose two rods can turn over to the other side of it: [corner] goes to [far]; [a] and [b] stay. */
internal data class Fold(val cell: At, val corner: At, val far: At, val a: At, val b: At)
/** A square whose one rod, on side [d], can be pushed across it: two new rods must fill the gaps. */
internal data class Push(val cell: At, val d: Int) { val rod get() = cell.rod(d); val inward get() = cell.to(d + 2).p - cell.p }

internal object Loop {
    fun box(l: Int, w: Int, x: Int = 0, y: Int = 0): Set<At> = buildSet { for (j in 0 until w) for (i in 0 until l) add(At(x + i, y + j)) }
    /** Every side where a square meets open water. */
    fun rods(cells: Set<At>): List<Rod> = cells.flatMap { c -> (0..3).filter { c.to(it) !in cells }.map { c.rod(it) } }
    fun edge(cells: Set<At>) = cells.sumOf { c -> (0..3).count { c.to(it) !in cells } }
    /** How many times two of these squares touch along a side. */
    fun touches(cells: Set<At>) = cells.sumOf { c -> (0..1).count { c.to(it) in cells } }

    /** Which corners can be folded in, so that one loop is left that touches itself nowhere: exactly two rods, side by side, and nothing but squares about the far corner. */
    fun folds(cells: Set<At>): List<Fold> = cells.mapNotNull { c ->
        val out = (0..3).filter { c.to(it) !in cells }; if (out.size != 2) return@mapNotNull null
        val d = out.firstOrNull { (it + 1) % 4 in out } ?: return@mapNotNull null
        if (c.to(d + 2).to(d + 3) !in cells) null else foldAt(c, d) }
    private fun foldAt(c: At, d: Int): Fold { val round = listOf(At(c.x + 1, c.y + 1), At(c.x, c.y + 1), c, At(c.x + 1, c.y)); return Fold(c, round[d], round[(d + 2) % 4], round[(d + 1) % 4], round[(d + 3) % 4]) }
    /** Which rods can be pushed in: the only rod of its square, and no other rod near the far side. */
    fun pushes(cells: Set<At>): List<Push> = cells.mapNotNull { c ->
        val d = (0..3).singleOrNull { c.to(it) !in cells } ?: return@mapNotNull null; val back = c.to(d + 2)
        if (back.to(d + 1) in cells && back.to(d + 3) in cells) Push(c, d) else null }

    /** The outlines, crossing by crossing, with the inside on the left. A shape with a hole has two. */
    fun rings(cells: Set<At>): List<List<At>> {
        val next = HashMap<At, MutableList<At>>(); fun go(a: At, b: At) { next.getOrPut(a) { ArrayList() } += b }
        for (c in cells) { val r = At(c.x + 1, c.y); val o = At(c.x + 1, c.y + 1); val t = At(c.x, c.y + 1); if (c.to(0) !in cells) go(r, o); if (c.to(1) !in cells) go(o, t); if (c.to(2) !in cells) go(t, c); if (c.to(3) !in cells) go(c, r) }
        val out = ArrayList<List<At>>()
        while (true) { val from = next.entries.firstOrNull { it.value.isNotEmpty() }?.key ?: break; val ring = ArrayList<At>(); var at = from
            do { ring += at; at = next.getValue(at).removeAt(0) } while (at != from); out += ring }
        return out.sortedByDescending { it.size }
    }
    /** One outline that touches itself nowhere: no hole, and no two squares that meet only at a corner. */
    fun plain(cells: Set<At>) = rings(cells).singleOrNull()?.let { it.size == it.toSet().size } == true
    /** Only the corners of an outline, for a figure of plain sides. */
    fun corners(ring: List<At>): List<At> = ring.filterIndexed { i, p -> val a = ring[(i + ring.size - 1) % ring.size]; val b = ring[(i + 1) % ring.size]; !(a.x == b.x || a.y == b.y) }
    fun joined(cells: Set<At>): Boolean = cells.isNotEmpty() && flood(cells.first()) { it in cells }.size == cells.size
    inline fun flood(from: At, may: (At) -> Boolean): Set<At> { val seen = hashSetOf(from); val todo = arrayListOf(from); while (todo.isNotEmpty()) { val c = todo.removeAt(todo.size - 1); for (d in 0..3) c.to(d).let { if (it !in seen && may(it)) { seen += it; todo += it } } }; return seen }
    /** The fewest squares one loop of this many rods can hold: a thin snake. */
    fun least(edge: Int) = edge / 2 - 1
    /** All whole rectangles with this edge, long side first, from the thinnest to the fattest. */
    fun byEdge(edge: Int): List<Pair<Int, Int>> = (1..edge / 4).map { edge / 2 - it to it }
    fun byInside(area: Int): List<Pair<Int, Int>> = (1..area).filter { area % it == 0 && it * it <= area }.map { area / it to it }
}

/** The bakery tray of the buns. */
internal object Tray { const val WIDE = 6; const val HIGH = 4; const val BUNS = 12
    /** 14 brown sides are the fewest for 12 buns, 26 the most when they are all in one slab: checked over every way to lay them. */
    const val FEWEST = 14; const val MOST = 26
    /** What one more bun does to the brown sides when it touches this many. */
    fun change(touching: Int) = 4 - 2 * touching
    fun touching(c: At, buns: Set<At>) = (0..3).count { c.to(it) in buns }
}

/** The clerks' bills: what each wrong rule writes for the lights round a roof and the mats on it. */
internal object Clerk { val SLIPS = listOf(Bug.SWAP, Bug.WRITTEN, Bug.CORNER)
    fun lights(bug: String?, l: Int, w: Int) = when (bug) { Bug.SWAP -> l * w; Bug.WRITTEN -> l + w; Bug.CORNER -> if (l == 1 || w == 1) l * w else 2 * (l + w) - 4; else -> 2 * (l + w) }
    fun mats(bug: String?, l: Int, w: Int) = if (bug == Bug.SWAP) 2 * (l + w) else l * w
    /** Roofs where the slip gives the right lights all the same. */
    fun lucky(bug: String, most: Int = 9) = (1..most).flatMap { l -> (1..l).map { l to it } }.filter { (l, w) -> lights(bug, l, w) == lights(null, l, w) }
}
