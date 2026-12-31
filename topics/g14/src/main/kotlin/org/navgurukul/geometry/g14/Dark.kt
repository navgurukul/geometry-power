package org.navgurukul.geometry.g14

import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random

// The engine of "One Move in the Dark". Places are counted in half steps, so that a bolt may stand halfway between two crosses and nothing is ever rounded.

/** A place on the stage in half steps: a cross has two even numbers. */
internal data class Half(val x: Int, val y: Int) { val cross get() = x % 2 == 0 && y % 2 == 0; val p get() = P(x / 2.0, y / 2.0); operator fun plus(o: Half) = Half(x + o.x, y + o.y); operator fun minus(o: Half) = Half(x - o.x, y - o.y)
    infix fun far(o: Half) = hypot((x - o.x) / 2.0, (y - o.y) / 2.0) }
internal fun cross(x: Int, y: Int) = Half(2 * x, 2 * y)

/** What the crew does to the whole floor: PUSH it by [at], or bolt it at [at] and swing it. */
internal enum class Swing(val words: String, val deg: Int) { PUSH("Push", 0), LEFT("Quarter turn anticlockwise", 90), RIGHT("Quarter turn clockwise", -90), HALF("Half turn", 180) }
internal data class Act(val how: Swing, val at: Half) {
    fun on(p: Half): Half { val d = p - at; return when (how) { Swing.PUSH -> p + at; Swing.LEFT -> Half(at.x - d.y, at.y + d.x); Swing.RIGHT -> Half(at.x + d.y, at.y - d.x); Swing.HALF -> at - d } }
    val move get() = if (how == Swing.PUSH) Move.slide(at.p) else Move.spin(at.p, how.deg.toDouble())
    val stays get() = how == Swing.PUSH && at == Half(0, 0)
    fun words() = if (how == Swing.PUSH) "push " + trip(at.p) else "${how.words.lowercase()} round ${say(at.p)}"
}
/** The stage is 7 by 7 crosses. */
internal const val REACH = 3
internal fun onStage(p: Half) = abs(p.x) <= 2 * REACH && abs(p.y) <= 2 * REACH

/** Chair, drum, lamp, plant: always in this order. */
internal enum class Prop(val word: String) { CHAIR("chair"), DRUM("drum"), LAMP("lamp"), PLANT("plant") }

/**
 * One scene change. The floor carries [props]; [lights] hang from the roof. When [shaped], each light is shaped like its prop: light number i is for prop number i.
 * [asked] is the prop whose light is still to be hung (level 6). At level 7 the last two props are the learner's to place.
 */
internal data class Board(val level: Int, val props: List<Half>, val act: Act, val lights: List<Half>, val shaped: Boolean, val asked: Int? = null) {
    fun lands(a: Act) = props.map(a::on)
    /** Which props stand in a light after [a]. */
    fun lit(a: Act): List<Boolean> = props.mapIndexed { i, p -> val q = a.on(p); if (shaped) q == lights.getOrNull(i) else q in lights }
    fun all(a: Act) = lit(a).all { it }
    /** The step by which everything misses, when the turn is right and only the place is wrong. */
    fun step(a: Act): Half? = if (a.how != act.how) null else (act.on(props[0]) - a.on(props[0])).takeIf { it != Half(0, 0) }
    /** Level 6: a cross as far from both other props as the lamp must be, but on the wrong side of them, as if the floor had been turned over. */
    fun flipped(h: Half): Boolean { val q = act.on(props[2]); return h != q && (0..1).all { abs((h far act.on(props[it])) - (q far act.on(props[it]))) < 1e-9 } }
    /** Whether a prop of the learner's may stand here: on a free cross from which the crew's move does not take it off the stage. */
    fun may(h: Half) = h.cross && onStage(h) && h !in props && act.on(h).let { it.cross && onStage(it) }
    /** Two props whose distance only one pair of lights has: the best place to start looking. */
    fun clue(): Pair<Int, Int>? { val far = lights.indices.flatMap { i -> (0 until i).map { lights[i] far lights[it] } }; return props.indices.flatMap { i -> (0 until i).map { it to i } }.minByOrNull { (i, j) -> far.count { abs(it - (props[i] far props[j])) < 1e-9 } } }
}

internal object Dark {
    const val TOP = 7
    /** All 675 moves a crew can make: 168 pushes, and three swings about each of 169 places. */
    val moves: List<Act> = buildList { for (x in -6..6) for (y in -6..6) if (x != 0 || y != 0) add(Act(Swing.PUSH, cross(x, y))); for (h in listOf(Swing.LEFT, Swing.RIGHT, Swing.HALF)) for (x in -6..6) for (y in -6..6) add(Act(h, Half(x, y))) }
    private val crosses = (-REACH..REACH).flatMap { x -> (-REACH..REACH).map { cross(x, it) } }
    /** Worked out by hand and checked: only the quarter turn clockwise round (−1, 1) lights all four. */
    val sample = Board(5, listOf(cross(3, -1), cross(1, -1), cross(1, 2), cross(0, 2)), Act(Swing.RIGHT, cross(-1, 1)), listOf(cross(-3, -3), cross(-3, -2), cross(-3, -1), cross(0, -1), cross(0, 0), cross(3, 2)), false)
    var picks = 0; private set

    private fun kinds(level: Int) = when (level) { 1 -> listOf(Swing.PUSH); 2 -> listOf(Swing.HALF); 3 -> listOf(Swing.LEFT, Swing.RIGHT); 6 -> listOf(Swing.LEFT, Swing.RIGHT, Swing.LEFT, Swing.RIGHT, Swing.HALF); 7 -> listOf(Swing.LEFT, Swing.RIGHT, Swing.PUSH); else -> Swing.entries }
    /** A move that keeps every prop on the stage, goes somewhere, and whose bolt is neither on a prop nor in the middle of them. */
    private fun pick(ps: List<Half>, level: Int, rng: Random): Act? { val how = kinds(level).random(rng); val a = moves.filter { it.how == how }.random(rng); if (ps.any { val q = a.on(it); !q.cross || !onStage(q) || q == it }) return null
        if (how == Swing.PUSH) return a.takeIf { abs(it.at.x) + abs(it.at.y) >= 4 }
        val g = P(ps.sumOf { it.x } / 2.0 / ps.size, ps.sumOf { it.y } / 2.0 / ps.size); return a.takeIf { ps.all { p -> (p far a.at) >= 1.0 } && (g far a.at.p) >= 1.5 } }

    fun make(level: Int, rng: Random): Board { picks = 0
        while (picks++ < 3000) { val n = if (level == 6) 3 else 4; val ps = crosses.shuffled(rng).take(n); val a = pick(ps, level, rng) ?: continue; val on = ps.map(a::on); if ((on + ps).toSet().size < 2 * n - 1) continue
            if (level == 6) { if ((ps[0] far ps[1]) < 1.9) continue; return Board(6, ps, a, on.take(2), true, asked = 2) }
            if (level == 7) { return Board(7, ps.take(2), a, on.take(2), false).takeIf { (ps[0] far ps[1]) in 1.4..3.7 } ?: continue }
            if (level <= 3) return Board(level, ps, a, on, true)
            val lights = on.toMutableSet()
            if (level == 5) { val near = HashSet<Half>(); for (m in moves) { if (m == a) continue; val qs = ps.map(m::on); val miss = qs.filter { it !in lights }; if (miss.size == 2 && miss.all { it.cross && onStage(it) }) near += miss }; if (near.size < 2) continue; lights += near.sortedWith(compareBy({ it.x }, { it.y })).shuffled(rng).take(2) }
            val b = Board(level, ps, a, lights.sortedWith(compareBy({ it.x }, { it.y })), false); var three = 0; var four = 0; for (m in moves) { val k = ps.count { m.on(it) in lights }; if (k == 4) four++; if (k == 3) three++ }
            if (four != 1 || level == 5 && three < 2) continue
            return b }
        return if (level == 5) sample else fallback(level) }
    private fun fallback(level: Int) = sample.let { s -> val how = kinds(level)[0]; val a = when (how) { Swing.PUSH -> Act(how, cross(-3, 0)); Swing.HALF -> Act(how, Half(1, 1)); else -> s.act }; Board(level, s.props, a, s.lands(a), level <= 3) }

    /** Level 7: some other move that puts these props on the same lights, or null. It may bolt the floor anywhere, even off the stage. */
    fun second(props: List<Half>, act: Act): Act? { val lights = props.map(act::on).toSet(); if (props.size < 2) return null
        for (how in Swing.entries) for (q in lights) { val p = props[0] // the first prop goes to some light: that settles the bolt
            val a = settle(how, p, q) ?: continue; if (a.move.same(act.move)) continue; if (props.map(a::on).toSet() == lights) return a }
        return null }
    /** Two places for the last two props at level 7 that make a second move possible, or null. */
    fun helpers(b: Board): Pair<Half, Half>? { val free = crosses.filter(b::may); for (i in free.indices) for (j in 0 until i) if (second(b.props + free[j] + free[i], b.act) != null) return free[j] to free[i]; return null }
    /** The move of this kind that takes p to q. The bolt is null when it would not lie on a cross or halfway. */
    fun settle(how: Swing, p: Half, q: Half): Act? { val d = q - p; return when (how) { Swing.PUSH -> Act(how, d).takeIf { !it.stays }; Swing.HALF -> if ((p.x + q.x) % 2 != 0 || (p.y + q.y) % 2 != 0) null else Act(how, Half((p.x + q.x) / 2, (p.y + q.y) / 2))
        else -> { val s = if (how == Swing.LEFT) 1 else -1; val x = p.x + q.x - s * d.y; val y = p.y + q.y + s * d.x; if (x % 2 != 0 || y % 2 != 0) null else Act(how, Half(x / 2, y / 2)) } } }

    /** How hard a level is, on the app's scale. */
    fun hard(level: Int) = listOf(0.15, 0.3, 0.4, 0.55, 0.7, 0.8, 0.9)[level - 1]
    fun levelFor(want: Double) = (1..TOP).minBy { abs(hard(it) - want) }
}
