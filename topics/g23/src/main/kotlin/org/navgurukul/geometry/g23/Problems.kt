package org.navgurukul.geometry.g23

import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.geo.Kind
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.core.math.Rat
import org.navgurukul.geometry.core.math.gcd
import org.navgurukul.geometry.kit.Problem
import kotlin.math.abs
import kotlin.random.Random

/** What the dots are in this learner's world, seen from above. They always stand equally far apart both ways. */
internal enum class Ground(val one: String, val many: String, /** How far apart the dots are, and in what. */ val apart: Int, val unit: String, val life: Life) {
    FLOOR("dot", "dots", 1, "", Life.ART), TREES("tree", "trees", 10, "m", Life.FARM), SITE("peg", "pegs", 1, "m", Life.BUILD);
    companion object { fun pick(w: World, rng: Random) = entries.associateBy { it.life }.getValue(w.pick(rng, entries.map { it.life })) } }

/** A question with its answer worked out. [dots]: the floor is drawn; else there are only numbers. [ground] is what it looks like. */
internal sealed class Quest : Problem { abstract val dots: Boolean; abstract val ground: Ground
    protected fun minuses(vararg k: Int) = k.count { it < 0 }.coerceAtMost(4)
    protected fun hard(v: Double) = Math.round(v * 100) / 100.0
    /** Leaves out what a wrong rule gives when it happens to be true, so no wrong idea is ever blamed for a right answer. */
    protected fun wrongs(vararg all: Pair<String, String?>) = all.mapNotNull { (k, v) -> if (v == null || v == answer) null else k to v }.toMap() }

/** The step from [a] to [b]; or, with [start] asked for, the dot it began at. */
internal data class StepQ(val a: S, val b: S, val start: Boolean, override val dots: Boolean, override val ground: Ground = Ground.FLOOR) : Quest() { override val family = "step"; val step = b - a
    override val difficulty = hard(.10 + .08 * (if (start) minuses(b.x, b.y, step.x, step.y) else minuses(a.x, a.y, b.x, b.y)) + if (start) .15 else .0)
    override val answer = if (start) "$a" else "$step"
    override val bugAnswers = wrongs(Bug.LOST to if (start) "${Wrong.lost(step, b)}" else "${Wrong.lost(a, b)}") }

/** How far from [a] to [b]. */
internal data class FarQ(val a: S, val b: S, override val dots: Boolean, override val ground: Ground = Ground.FLOOR) : Quest() { override val family = "far"; val step = b - a; val truth = step.long * ground.apart; val whole = step.long.rational != null
    override val difficulty = hard(.25 + (if (whole) .0 else .15) + .05 * minuses(a.x, a.y, b.x, b.y) + if (dots) .0 else .10)
    override val answer = truth.show()
    override val bugAnswers = wrongs(Bug.COUNT to "${Wrong.count(step) * ground.apart}", Bug.LOST to Wrong.lost(a, b).takeIf { !it.still }?.let { (it.long * ground.apart).show() }) }

/** Halfway between [a] and [b]; or, with [other] asked for, the end [b] from the end [a] and the middle. */
internal data class MiddleQ(val a: S, val b: S, val other: Boolean, override val dots: Boolean, override val ground: Ground = Ground.FLOOR) : Quest() { override val family = "middle"; /** The middle, doubled. */ val twice = a + b; val halved = twice.x % 2 != 0 || twice.y % 2 != 0
    override val difficulty = hard(.20 + (if (halved) .15 else .0) + (if (other) .20 else .0) + .05 * minuses(a.x, a.y, if (other) twice.x else b.x, if (other) twice.y else b.y) + if (dots) .0 else .10)
    override val answer = if (other) "$b" else halves(twice)
    // Someone who halves the gap believes middle = (end − start) ÷ 2, so end = 2 × middle + start.
    override val bugAnswers = wrongs(Bug.GAP to if (other) "${twice + a}" else halves(b - a)) }

/** How steep: up ÷ across. */
internal data class SteepQ(val a: S, val b: S, override val dots: Boolean, override val ground: Ground = Ground.FLOOR) : Quest() { override val family = "steep"; val step = b - a
    override val difficulty = hard(.30 + (if (step.y % step.x != 0) .10 else .0) + (if (step.x * step.y < 0) .10 else .0) + .05 * minuses(a.x, a.y, b.x, b.y))
    override val answer = slope(step)!!
    override val bugAnswers = wrongs(Bug.RUN to slope(step.swapped), Bug.LOST to slope(Wrong.lost(a, b))) }

/** Which of four steps runs parallel to [step]? */
internal data class SameWayQ(val step: S, val choices: List<S>, override val ground: Ground = Ground.FLOOR) : Quest() { override val family = "steep"; override val dots = false
    override val difficulty = hard(.30 + (if (step.x * step.y < 0) .10 else .0) + .10 + .05 * minuses(step.x, step.y))
    override val answer = "${choices.single { it cross step == 0 }}"
    override val bugAnswers = emptyMap<String, String>() }

/** A step square-on to [step]. [twice]: and twice as long. The line starts at [at]. */
internal data class SquareOnQ(val at: S, val step: S, val twice: Boolean, override val dots: Boolean, override val ground: Ground = Ground.FLOOR, /** Asked for "just as long" as well. */ val same: Boolean = false) : Quest() { override val family = "square-on"; private val k = if (twice) 2 else 1
    override val difficulty = hard(.40 + (if (twice) .15 else .0) + (if (dots) .0 else .10) + .05 * minuses(step.x, step.y))
    override val answer = "${step.left * k}"
    override val bugAnswers = wrongs(Bug.SAME to "${step * k}", Bug.MINUS to "${step.minused * k}", Bug.SWAP to "${step.swapped * k}")
    /** Any square-on step is right; with [twice] or [same] its length must be as asked too. */
    fun right(g: S) = !g.still && g dot step == 0 && (!twice || g.sq == 4 * step.sq) && (!same || g.sq == step.sq) }

/** Two corners of a square, [a] and [b]: next to each other, or [opposite]. Where are the last two? */
internal data class LastQ(val a: S, val b: S, val opposite: Boolean, override val dots: Boolean, override val ground: Ground = Ground.FLOOR) : Quest() { override val family = "last-corners"; val step = b - a
    override val difficulty = hard((.50 + (if (opposite) .20 else .0) + (if (dots) .0 else .10) + .05 * minuses(a.x, a.y, b.x, b.y)).coerceAtMost(.90))
    /** The last two corners when the next side is made from this one by [rule]. */
    private fun by(rule: (S) -> S) = if (!opposite) listOf(a + rule(step), b + rule(step)) else { val m = a + b; val r = rule(step); listOf(S((m.x + r.x) / 2, (m.y + r.y) / 2), S((m.x - r.x) / 2, (m.y - r.y) / 2)) }
    val truth = if (opposite) listOf(by(S::left)) else listOf(by(S::left), by(S::right))
    override val answer = say(truth[0])
    override val bugAnswers = wrongs(Bug.SWAP to say(by(S::swapped)), Bug.MINUS to say(by(S::minused)))
    fun right(g: List<S>) = truth.any { it.toSet() == g.toSet() }
    companion object { fun say(g: List<S>) = g.sortedWith(compareBy({ it.x }, { it.y })).joinToString(" & ") } }

/** An eye takes this corner for a square one. Beside a level side the closest that dots allow is 9.5 degrees off. */
internal fun nearSquare(u: S, v: S) = u dot v != 0 && abs(corner(u, v) - 90) < 10
/** Four corners in order: what is it? */
internal data class NameQ(val at: S, val u: S, val v: S, override val dots: Boolean, override val ground: Ground = Ground.FLOOR) : Quest() { override val family = "name-it"; val corners = ring(at, u, v); val has = made(u, v); val best = closest(has)!!
    val nearly = nearSquare(u, v)
    override val difficulty = hard(.45 + (if (nearly) .15 else .0) + (if (dots) .0 else .10) + if (u.flat || v.flat) .0 else .10)
    override val answer = best.say
    override val bugAnswers = wrongs(Bug.EQUAL to if (u.sq == v.sq) Kind.SQUARE.say else null)
    companion object { val CHOICES = listOf(Kind.SQUARE, Kind.RECTANGLE, Kind.RHOMBUS, Kind.PARALLELOGRAM) } }

/** Three dots: are they in one row? */
internal data class RowQ(val a: S, val b: S, val c: S, override val dots: Boolean, override val ground: Ground = Ground.FLOOR) : Quest() { override val family = "in-row"; val u = b - a; val v = c - b; val yes = u cross v == 0
    override val difficulty = hard(.35 + (if (!yes) .20 else .0) + (if (dots) .0 else .10) + .05 * minuses(a.x, a.y, b.x, b.y, c.x, c.y))
    override val answer = if (yes) YES else NO; override val bugAnswers = emptyMap<String, String>()
    companion object { const val YES = "in one row"; const val NO = "not in one row" } }

/** A whole street of the game: which stencils go to which door. */
internal class StreetQ(val street: Street) : Problem { override val family = if (street.level == 5) "middle" else "name-it"; override val difficulty = listOf(.45, .55, .65, .75, .85)[street.level - 1]
    override val answer = street.say(street.ways()[0]); override val bugAnswers = street.byBug }

internal object Make {
    private fun in5(rng: Random, m: Int = 5) = S(rng.nextInt(-m, m + 1), rng.nextInt(-m, m + 1))
    private fun S.on(m: Int) = abs(x) <= m && abs(y) <= m
    private fun sized(rng: Random, m: Int, signs: Boolean = true): S { while (true) { val s = S(rng.nextInt(1, m + 1), rng.nextInt(1, m + 1)); if (s.x != s.y) return if (signs) S(if (rng.nextBoolean()) s.x else -s.x, if (rng.nextBoolean()) s.y else -s.y) else s } }

    fun step(rng: Random, start: Boolean, dots: Boolean, g: Ground = Ground.FLOOR): StepQ { while (true) { val a = in5(rng); val b = in5(rng); if (a.x != b.x && a.y != b.y && !a.still && !b.still) return StepQ(a, b, start, dots, g) } }
    /** [whole]: the length is a whole number. Else it is a root. */
    fun far(rng: Random, whole: Boolean, dots: Boolean, g: Ground = Ground.FLOOR): FarQ { val wide = if (dots) 5 else 9
        while (true) { val s = if (whole) listOf(S(3, 4), S(4, 3), S(6, 8), S(8, 6)).random(rng).let { S(if (rng.nextBoolean()) it.x else -it.x, if (rng.nextBoolean()) it.y else -it.y) } else sized(rng, 9); val a = in5(rng, wide); val b = a + s
            if (b.on(wide) && (s.long.rational != null) == whole && !a.still && !b.still && s.sq > 4) return FarQ(a, b, dots, g) } }
    fun middle(rng: Random, half: Boolean, other: Boolean, dots: Boolean, g: Ground = Ground.FLOOR): MiddleQ { val wide = if (dots) 5 else 8; while (true) { val a = in5(rng, wide); val b = in5(rng, wide); val q = MiddleQ(a, b, other, dots, g); if (q.halved == half && abs(a.x - b.x) > 1 && abs(a.y - b.y) > 1 && !a.still) return q } }
    fun steep(rng: Random, dots: Boolean, g: Ground = Ground.FLOOR): SteepQ { while (true) { val s = sized(rng, 8); val a = in5(rng); val b = a + s; if (b.on(5)) return SteepQ(a, b, dots, g) } }
    fun sameWay(rng: Random): SameWayQ { while (true) { val s = sized(rng, 4); if (gcd(abs(s.x).toLong(), abs(s.y).toLong()) != 1L) continue; val k = listOf(-3, -2, 2, 3).random(rng); val all = listOf(s * k, S(s.x + (if (s.x > 0) 3 else -3), s.y + (if (s.y > 0) 3 else -3)), s.swapped * kotlin.math.abs(k), s.minused * 2); if (all.toSet().size == 4 && all.drop(1).none { it cross s == 0 }) return SameWayQ(s, all.shuffled(rng)) } }
    fun squareOn(rng: Random, twice: Boolean, dots: Boolean, g: Ground = Ground.FLOOR): SquareOnQ { while (true) { val s = sized(rng, if (dots) (if (twice) 3 else 4) else 6); val at = if (dots) in5(rng, 3) else S.O; val k = if (twice) 2 else 1
        // On a drawn floor every answer, true or mistaken, must have its dot.
        if (!dots || (at + s).on(5) && listOf(s.left, s.right, s, s.minused, s.swapped).all { (at + it * k).on(5) }) return SquareOnQ(at, s, twice, dots, g) } }
    fun last(rng: Random, opposite: Boolean, dots: Boolean, g: Ground = Ground.FLOOR): LastQ { while (true) { val s = sized(rng, if (opposite) 6 else 4); if (opposite && (s.x + s.y) % 2 != 0) continue; val a = in5(rng); val b = a + s; if (!b.on(5) || a.still || b.still) continue; val q = LastQ(a, b, opposite, dots, g)
        if (q.truth.all { t -> t.all { it.on(5) } } && q.bugAnswers.size == 2) return q } }
    fun name(rng: Random, kind: Kind, nearly: Boolean, dots: Boolean, level: Boolean, g: Ground = Ground.FLOOR): NameQ { while (true) { val m = if (nearly) 6 else 5; val u = in5(rng, m); if (u.still || u.sq < 4 || (u.flat) != level) continue
        val v = when (kind) { Kind.SQUARE -> if (rng.nextBoolean()) u.left else u.right; else -> in5(rng, m) }; if (v.still || v.sq < 4 || !level && v.flat || u cross v == 0) continue
        if (closest(made(u, v)) != kind) continue; val c = corner(u, v); val near = nearSquare(u, v); if (near != nearly || c !in 25.0..155.0) continue; if (kind == Kind.PARALLELOGRAM && !nearly && abs(c - 90) < 14) continue
        val at = in5(rng, 5); val q = ring(at, u, v); if (q.all { it.on(if (dots) 6 else 7) } && q.none { it.still }) return NameQ(at, u, v, dots, g) } }
    fun row(rng: Random, yes: Boolean, dots: Boolean, g: Ground = Ground.FLOOR): RowQ { val b = Bet.row(rng, yes); val at = if (rng.nextBoolean()) S.O else S(rng.nextInt(-6, 1), rng.nextInt(-3, 2)); return RowQ(at, at + b.u, at + b.u + b.v, dots, g) }

    /** One question of any family. */
    fun any(rng: Random, w: World): Quest { val g = Ground.pick(w, rng); fun coin() = rng.nextBoolean()
        return when (rng.nextInt(9)) { 0 -> step(rng, coin(), coin(), g); 1 -> coin().let { whole -> far(rng, whole, coin(), if (g == Ground.TREES && !whole) Ground.FLOOR else g) }; 2 -> middle(rng, coin(), coin(), coin(), g); 3 -> steep(rng, coin(), g); 4 -> if (coin()) sameWay(rng) else steep(rng, coin(), g)
            5 -> squareOn(rng, coin(), coin(), g); 6 -> last(rng, coin(), coin(), g); 7 -> { val k = NameQ.CHOICES.random(rng); name(rng, k, k == Kind.PARALLELOGRAM && coin(), coin(), coin(), g) }; else -> row(rng, coin(), coin(), g) } }
    /** A question about as hard as [want]: the best of a few drawn at random, so that families keep changing. */
    fun near(rng: Random, want: Double, w: World): Quest { val some = List(14) { any(rng, w) }; val off = some.minOf { abs(it.difficulty - want) }; return some.filter { abs(it.difficulty - want) <= off + 0.04 }.random(rng) }
}
/** What was typed for a length, beside the truth. */
internal fun FarQ.judge(text: String): Exact.Typed = truth.judge(text)
/** A slope typed as a fraction or a decimal. */
internal fun SteepQ.judge(text: String): Exact.Typed = Exact.of(Rat.of(step.y, step.x)).judge(text)
