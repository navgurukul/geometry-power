package org.navgurukul.geometry.g13

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Problem
import kotlin.random.Random

// The game's rules: crates of regular tiles to share among posts, crooked stones to turn, heaps to judge, and labels to write for Ella.

/** Tiles by post, written one way whatever the order: "3 10 15 / 4 6 12". */
internal fun canon(posts: List<List<Int>>) = posts.map { it.sorted().joinToString(" ") }.sorted().joinToString(" / ")

internal object Share {
    /** Whether every tile of [b] is in [a]. */
    fun has(a: List<Int>, b: List<Int>) = b.groupingBy { it }.eachCount().all { (n, k) -> a.count { it == n } >= k }
    fun less(a: List<Int>, b: List<Int>): List<Int> { val l = a.toMutableList(); b.forEach { l.remove(it) }; return l }
    /** Every way to share all the tiles so that each post is filled, posts in no order. */
    fun ways(crate: List<Int>): List<List<List<Int>>> { val seen = HashSet<String>(); val out = ArrayList<List<List<Int>>>()
        fun go(left: List<Int>, sofar: List<List<Int>>) { if (left.isEmpty()) { if (seen.add(canon(sofar))) out += sofar; return }; val big = left.max(); for (s in EVERY) if (big in s && has(left, s)) go(less(left, s), sofar + listOf(s)) }
        if (crate.isNotEmpty()) go(crate, emptyList()); return out }
    /** Sets that fill a post but leave tiles nobody can use. */
    fun traps(crate: List<Int>): List<List<Int>> { val good = ways(crate).flatten().toSet(); return EVERY.filter { has(crate, it) && it !in good } }
    private fun crates(posts: Int): List<List<Int>> { val out = ArrayList<List<Int>>(); fun go(from: Int, got: List<List<Int>>) { if (got.size == posts) { out += got.flatten().sorted(); return }; for (i in from until SETS.size) go(i + 1, got + listOf(SETS[i])) }; go(0, emptyList()); return out }
    /** Two posts, one sharing: 95 crates. */
    val TWO: List<List<Int>> by lazy { crates(2).filter { ways(it).size == 1 } }
    /** Three posts, one sharing and at least one trap: 91 crates. */
    val THREE: List<List<Int>> by lazy { crates(3).filter { ways(it).size == 1 && traps(it).isNotEmpty() } }
}
/** Degrees left bare round a post (above 0), or that the tiles are too wide by (below 0). */
internal fun bare(set: List<Int>): Double = 360 - set.sumOf(::cornerOf)

/** One night's crate. */
internal class Crate(val tiles: List<Int>, val posts: Int) : Problem {
    override val family = Fam.POST; override val difficulty = (0.45 + 0.15 * (posts - 2) + 0.012 * tiles.size).coerceAtMost(0.85)
    val best = Share.ways(tiles).first(); override val answer = canon(best); override val bugAnswers = emptyMap<String, String>()
    fun right(laid: List<List<Int>>) = laid.size == posts && laid.all(::fills) && laid.flatten().sorted() == tiles.sorted()
    companion object { val BOARD = listOf(3, 3, 4, 4, 4, 6, 6, 10, 12, 15); val PAIR = listOf(3, 4, 6, 10, 12, 15)
        /** Different posts drawn by lot until all their tiles can be shared in one way only: quick, where listing every crate takes long on a phone. */
        fun make(rng: Random, posts: Int): Crate { repeat(60) { val tiles = SETS.shuffled(rng).take(posts).flatten().sorted(); if (Share.ways(tiles).size == 1 && (posts == 2 || Share.traps(tiles).isNotEmpty())) return Crate(tiles, posts) }; return Crate(if (posts == 2) PAIR else BOARD, posts) } }
}

/** Three crooked stones round one post. Each can be turned; one corner of each has lost its stamp. */
internal class Stones(val shapes: List<List<P>>, val blank: List<Int>) : Problem {
    val cs = shapes.map(::wholeCorners)
    val wins: List<List<Int>> = (0..63).map { listOf(it % 4, it / 4 % 4, it / 16) }.filter { w -> w.indices.sumOf { cs[it][w[it]] } == 360 }
    override val family = Fam.MISSING; override val difficulty = 0.55; override val answer = wins.firstOrNull().orEmpty().joinToString(" "); override val bugAnswers = emptyMap<String, String>()
    fun total(turned: List<Int>) = turned.indices.sumOf { cs[it][turned[it]] }
    companion object {
        /** One way to fill the post, or two; every one of them needs a corner without a stamp. */
        fun fair(s: Stones) = s.wins.size in 1..2 && s.wins.all { w -> w.indices.any { w[it] == s.blank[it] } }
        fun make(rng: Random): Stones { repeat(300) { val s = Stones(List(3) { Make.uneven4(rng) }, List(3) { rng.nextInt(4) }); if (fair(s)) return s }
            return Stones(listOf(listOf(75, 95, 85, 105), listOf(80, 120, 60, 100), listOf(70, 110, 65, 115)).map { crooked(it, rng) }, listOf(2, 1, 0)) } }
}

/** Five heaps of tiles. Which of them cover a floor? */
internal class Heaps(val tiles: List<Pave>) : Problem {
    override val family = Fam.PAVE; override val difficulty = 0.60
    override val answer = write(tiles.indices.filter { tiles[it].yes }); override val bugAnswers = mapOf(Bug.NEAT to write(tiles.indices.filter { tiles[it].kind == Kind13.REGULAR })).filterValues { it != answer }
    companion object { fun write(ids: Collection<Int>) = ids.sorted().joinToString(" ") { "${it + 1}" }.ifEmpty { "none" }
        fun make(rng: Random): Heaps { val no = listOf(5, 8, 9, 10, 12).shuffled(rng).take(2).map { Make.pave(Kind13.REGULAR, false, 0.0, rng, it) }; val yes = Make.pave(Kind13.REGULAR, false, 0.0, rng, listOf(3, 4, 6).random(rng))
            val odd = listOf(Kind13.THREE, Kind13.FOUR, Kind13.DENTED, Kind13.HOUSE).shuffled(rng).take(2).map { Make.pave(it, false, 0.0, rng) }; return Heaps((no + yes + odd).shuffled(rng)) } }
}

/** A label the learner writes for Ella: how many ways can she share it? */
internal object Label { const val MOST = 14
    fun posts(tiles: List<Int>): Int? { val half = tiles.sumOf { (it - 2.0) / it }; val k = Math.round(half / 2).toInt(); return if (tiles.isNotEmpty() && k in 1..4 && kotlin.math.abs(half - 2 * k) < 1e-9) k else null }
    fun ways(tiles: List<Int>) = if (posts(tiles) == null) 0 else Share.ways(tiles).size }

/** Which floor to lay for this learner: 1 is one post, 5 the heaps. */
internal fun nightFor(level: Double) = (1 + (level * 5.6).toInt()).coerceIn(1, 5)
