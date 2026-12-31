package org.navgurukul.geometry.g38

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Problem
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random

// The eight families. Every answer, and what every wrong rule would answer, is worked out here.

/** Where someone walks to in a town, from the learner's own world. */
internal val GOALS: Map<Life, String> = mapOf(Life.COOKING to "the bakery", Life.SPORT to "the ground", Life.MONEY to "the bank", Life.SHOP to "the shop", Life.MUSIC to "the studio", Life.FARM to "the seed shop", Life.GAMES to "the game shop",
    Life.TRAVEL to "the bus stop", Life.BUILD to "the paint shop", Life.PHONE to "the repair shop", Life.NATURE to "the animal clinic", Life.SCIENCE to "the lab", Life.ART to "the cinema")

internal sealed interface Task {
    /** Walks of 100 m with square corners. How far from the start does she end? */
    class Walk(val ground: Ground, val order: List<Tile>) : Task { val end = Orders.city(order).last(); val post = Orders.moon(order).last()
        val metres = when (ground) { Ground.MOON -> Ball.metres(Ball.gap(Post.HOME.at, post.at)).roundToInt(); Ground.TOWN -> (Town.far(P.O, end) * 100).roundToInt(); Ground.YARD -> (end.len * 100).roundToInt() } }
    /** Two side by side go [on] metres square to their road. [ships]: on the Earth, in kilometres, up to the Pole. */
    class Apart(val gap: Int, val on: Int, val ships: Boolean = false) : Task { val then = if (ships) 0.0 else Ball.apart(gap.toDouble(), on.toDouble()) }
    enum class Want { TOTAL, TOP, GAP }
    /** Two square corners on a road, [gap] metres apart, on a ball [round] metres round. */
    class Peel(val round: Int, val gap: Int, val want: Want) : Task { val top = gap * 360 / round; val total = 180 + top }
    /** [n] equal patches with three corners each cover a ball. */
    class Cover(val n: Int, val count: Boolean) : Task { val total = 180 + 720 / n }
    /** She faces along the row [row]° up, and goes straight on. */
    class Row(val row: Int, val on: Int) : Task { val then = Ball.height(row.toDouble(), Ball.deg(on.toDouble())).roundToInt() }
    /** [a] blocks across and [b] up; a block is [w] by [h] metres, or just a block. [back]: the way is known, and [b] is asked. */
    class Far(val a: Int, val b: Int, val w: Int, val h: Int, val goal: String, val back: Boolean) : Task { val plain get() = w == 1 && h == 1; val far = a * w + b * h; val crow = hypot(a.toDouble() * w, b.toDouble() * h) }
    /** Which of [dots] are [r] blocks from the well? Or, without dots, how many crossings are? */
    class Ring(val r: Int, val dots: List<P>) : Task { fun name(i: Int) = "PQRSTU"[i].toString(); fun names(f: (P) -> Boolean) = dots.indices.filter { f(dots[it]) }.joinToString(" ") { name(it) } }
    class Stands(val fact: Fact, val ground: Ground, val bare: Boolean) : Task
}

internal class Q(override val family: String, override val difficulty: Double, override val answer: String, override val bugAnswers: Map<String, String>, val task: Task, /** How deep it goes, 1 to 4. */ val stage: Int, /** The chance of being right by luck. */ val luck: Double) : Problem

internal object Make {
    const val WALK = "walk-home"; const val APART = "apart-later"; const val PEEL = "peel-total"; const val COVER = "cover-ball"; const val ROW = "leave-row"; const val FAR = "street-far"; const val RING = "street-ring"; const val STANDS = "stands-or-falls"
    val ALL = listOf(WALK, APART, PEEL, COVER, ROW, FAR, RING, STANDS)
    const val LESS = "less"; const val MORE = "more"; const val STAND = "stands"; const val FALL = "falls"

    private fun q(family: String, hard: Double, answer: String, task: Task, stage: Int, luck: Double, vararg bugs: Pair<String, String>?) = Q(family, hard.coerceIn(0.0, 1.0), answer, bugs.filterNotNull().filter { it.second != answer }.toMap(), task, stage, luck)

    fun near(rng: Random, want: Double, world: World): Q { val some = List(24) { of(rng, ALL.random(rng), world) }; return some.filter { abs(it.difficulty - want) < 0.06 }.randomOrNull(rng) ?: some.minBy { abs(it.difficulty - want) } }
    /** One of [family] near [want], and if possible one that could show [bug]. */
    fun of(rng: Random, family: String, world: World, want: Double, bug: String? = null): Q { val some = List(40) { of(rng, family, world) }; val told = if (bug == null) emptyList() else some.filter { bug in it.bugAnswers }.ifEmpty { List(400) { of(rng, family, world) }.filter { bug in it.bugAnswers } }; return told.ifEmpty { some }.minBy { abs(it.difficulty - want) } }

    fun of(rng: Random, family: String, world: World = World()): Q = when (family) { WALK -> walk(rng); APART -> apart(rng); PEEL -> peel(rng); COVER -> cover(rng.nextBoolean(), listOf(4, 8, 12, 20, 24, 48, 120).random(rng)); ROW -> row(rng); FAR -> far(rng, world); RING -> ring(rng); else -> stands(rng) }

    private fun walk(rng: Random): Q { val g = listOf(Ground.MOON, Ground.MOON, Ground.MOON, Ground.TOWN, Ground.TOWN, Ground.YARD).random(rng)
        while (true) { val n = if (rng.nextInt(4) == 0) 2 else rng.nextInt(1, 5); val o = List(n) { i -> if (i == 0) Tile.ON else Tile.entries.random(rng) }; val t = Task.Walk(g, o)
            // In the yard only answers that are whole on paper; one straight walk alone asks nothing except in passing.
            if (g == Ground.YARD && abs(t.end.len - t.end.len.roundToInt()) > 1e-9 || g != Ground.MOON && n < 2) continue
            val paper = (t.end.len * 100).roundToInt()
            return walk(t, if (g == Ground.MOON) Bug.FLAT to "$paper" else if (g == Ground.TOWN) Bug.CROW to "$paper" else null) } }
    private fun walk(t: Task.Walk, bug: Pair<String, String>?) = q(WALK, 0.15 + 0.1 * (t.order.size - 1) + if (t.ground == Ground.MOON) 0.15 else 0.0, "${t.metres}", t, 2, 0.03, bug)
    fun walk(ground: Ground, order: List<Tile>): Q { val t = Task.Walk(ground, order); val paper = (t.end.len * 100).roundToInt(); return walk(t, if (ground == Ground.MOON) Bug.FLAT to "$paper" else if (ground == Ground.TOWN) Bug.CROW to "$paper" else null) }

    private fun apart(rng: Random): Q { if (rng.nextInt(6) == 0) return apart(1000, 10000, true); return apart(rng.nextInt(2, 16) * 10, listOf(100, 100, 200, 300, 25, 50, 75, 125, 150, 250).random(rng)) }
    fun apart(gap: Int, on: Int, ships: Boolean = false): Q { val said = if (ships || on == 100 || on == 300) "0" else if (on == 200) "$gap" else LESS
        return q(APART, 0.20 + (if (ships || on % 100 == 0) 0.0 else 0.15) + if (on > 100 && !ships) 0.1 else 0.0, said, Task.Apart(gap, on, ships), 2, 0.25, Bug.APART to "$gap") }

    private fun peel(rng: Random): Q { val round = if (rng.nextInt(3) == 0) 720 else 360; val top = rng.nextInt(2, 31) * 5; return peel(round, top * round / 360, Task.Want.entries.random(rng)) }
    fun peel(round: Int, gap: Int, want: Task.Want): Q { val t = Task.Peel(round, gap, want); return q(PEEL, 0.25 + (if (want == Task.Want.GAP) 0.15 else 0.0) + if (round != 360) 0.1 else 0.0, "${when (want) { Task.Want.TOTAL -> t.total; Task.Want.TOP -> t.top; else -> gap }}", t, if (want == Task.Want.GAP) 3 else 2, 0.02,
        // Paper says: the total is 180°, so two square corners leave nothing for the third.
        when (want) { Task.Want.TOTAL -> Bug.TOTAL to "180"; Task.Want.TOP -> Bug.TOTAL to "0"; else -> null }) }

    fun cover(count: Boolean, n: Int): Q { val t = Task.Cover(n, count); return if (count) q(COVER, 0.60, "$n", t, 3, 0.02) else q(COVER, 0.45, "${t.total}", t, 3, 0.02, Bug.TOTAL to "180", Bug.SIZE to "270") }

    private fun row(rng: Random): Q = row(listOf(30, 45, 60).random(rng), listOf(100, 100, 200, 200, 400).random(rng))
    fun row(row: Int, on: Int): Q { val t = Task.Row(row, on); return q(ROW, 0.35 + if (on == 200) 0.15 else 0.0, up(t.then), t, if (on == 100) 2 else 3, 0.08, Bug.ROW to up(row)) }
    /** "30 up", "30 down" or "0". */
    fun up(h: Int) = if (h == 0) "0" else if (h > 0) "$h up" else "${-h} down"

    private fun far(rng: Random, world: World): Q { val goal = GOALS.getValue(world.pick(rng)); val a = rng.nextInt(1, 10); val b = rng.nextInt(1, 10); return when (rng.nextInt(5)) {
        0, 1 -> far(a, b, 1, 1, goal, false); 2 -> far(a, b, 1, 1, goal, true); 3 -> { val w = rng.nextInt(1, 5) * 50; far(minOf(a, 6), minOf(b, 6), w, w, goal, false) }
        else -> { val w = rng.nextInt(1, 5) * 50; var h = rng.nextInt(1, 5) * 50; if (h == w) h = if (w == 200) 100 else w + 50; far(minOf(a, 6), minOf(b, 6), w, h, goal, false) } } }
    fun far(a: Int, b: Int, w: Int, h: Int, goal: String, back: Boolean): Q { val t = Task.Far(a, b, w, h, goal, back); val hyp = if (back) sqrt((t.far * t.far - a * a).toDouble()) else t.crow
        return q(FAR, 0.10 + (if (w != h) 0.15 else 0.0) + (if (back) 0.15 else 0.0), if (back) "$b" else "${t.far}", t, if (back || w != h) 2 else 1, 0.03, Bug.CROW to "${hyp.roundToInt()}") }

    private fun ring(rng: Random): Q { if (rng.nextInt(3) == 0) return count(rng.nextInt(2, 7)); while (true) { val r = rng.nextInt(2, 7); val on = Town.ring(r); val fake = Town.round(r).filter { it !in on }; val missed = on.filter { it !in Town.round(r) }; if (missed.isEmpty() || fake.isEmpty()) continue
        // One that lies on both, one that only looks near enough, one that only looks too near.
        val dots = LinkedHashSet<P>(); dots += fake.random(rng); dots += missed.random(rng); dots += on.random(rng); val near = (Town.ring(r - 1) + Town.ring(r + 1) + on + fake).filter { it.len > 0.5 }; while (dots.size < 5) dots += near.random(rng)
        val ds = dots.toList(); if (ds.any { a -> ds.any { it !== a && it far a < 1.4 } }) continue
        return ring(r, ds.shuffled(rng)) } }
    fun ring(r: Int, dots: List<P>): Q { val t = Task.Ring(r, dots); val by = Town.round(r); return q(RING, 0.20 + 0.05 * (r - 2), t.names { Town.far(P.O, it).roundToInt() == r }, t, 2, 0.04, Bug.RING to t.names { p -> by.any { it.near(p) } }) }
    fun count(r: Int) = q(RING, 0.20 + 0.05 * (r - 2) + 0.15, "${Town.ring(r).size}", Task.Ring(r, emptyList()), 3, 0.03, Bug.RING to "${Town.round(r).size}")

    private fun stands(rng: Random): Q = stands(Fact.entries.random(rng), if (rng.nextBoolean()) Ground.MOON else Ground.TOWN, rng.nextInt(3) == 0)
    fun stands(f: Fact, g: Ground, bare: Boolean) = q(STANDS, 0.40 + (if (g == Ground.TOWN) 0.1 else 0.0) + if (bare) 0.1 else 0.0, if (f.stands(g)) STAND else FALL, Task.Stands(f, g, bare), 3, 0.5, Bug.FALLS to FALL, seems(f, g)?.let { it to STAND })
    /** The wrong rule that would keep this page on this ground, if one of ours does. */
    private fun seems(f: Fact, g: Ground) = if (f.stands(g)) null else if (g == Ground.TOWN) Bug.CROW else when (f) { Fact.TOTAL -> Bug.TOTAL; Fact.NEVER -> Bug.APART; Fact.SIZE -> Bug.SIZE; Fact.SQUARES -> Bug.FLAT; else -> null }
}
