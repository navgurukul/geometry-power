package org.navgurukul.geometry.g34

import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Problem
import kotlin.math.abs
import kotlin.random.Random

/** What is asked, and how it is shown. */
internal sealed interface Task {
    /** How much fits inside [body]. [tag]: what sizes stand on it. */
    class Fill(val body: Body, val lying: Boolean = false, val down: Boolean = false, val width: Boolean = false, val heightHidden: Boolean = false, val thing: String, val unit: String) : Task
    /** How much covers [body], with [ends] of its flat ends (0 to 2). */
    class Wrap(val body: Body, val ends: Int, val slopeHidden: Boolean = false, val thing: String, val stuff: String, val unit: String) : Task
    /** Which holds more. [covered]: only the numbers can be seen. [sheet]: both rolled from one sheet, its short side first. */
    class Which(val left: Body, val right: Body, val covered: Boolean = false, val sheet: Pair<Int, Int>? = null) : Task { fun rolls(side: Int): Pair<Int, Int> = sheet!!.let { if ((side == 0) == tallLeft) it else it.second to it.first }
        var tallLeft = true }
    /** [from] is poured into, or sunk in, a straight pot of reach [reach] (or a box with a floor of [floorW] by [floorD]) that is [tall] high and holds [had] centimetres of water. */
    class Deep(val from: Body, val pot: Body, val sunk: Boolean, val had: Int) : Task
    enum class Mix { SILO, PILL, SCOOPED }
    /** SILO: a can under a cone roof. PILL: a can on half a ball. SCOOPED: a can with a cone taken out. */
    class Joined(val mix: Mix, val can: Body, val part: Body, val heightHidden: Boolean, val unit: String) : Task }

internal class Q(override val family: String, override val difficulty: Double, override val answer: String, override val bugAnswers: Map<String, String>, val task: Task, val stage: Int, /** The exact answer, where it is a number. */ val truth: Exact? = null, private val wrong: Map<String, Exact> = emptyMap(), /** The same question with nothing hidden, for someone who has not met the triangle rule yet. */ val kinder: Q? = null) : Problem {
    enum class Said { UNREAD, RIGHT, OFF }
    /** What [text] says beside the truth, and how to report it: as the truth, as the answer of a wrong rule, or as it is. */
    fun read(text: String): Pair<Said, String> { val t = truth ?: return (if (text == answer) Said.RIGHT else Said.OFF) to text
        val got = Exact.readings(text); if (got.isEmpty()) return Said.UNREAD to text
        if (near(text, got, t)) return Said.RIGHT to answer
        return Said.OFF to (wrong.entries.firstOrNull { near(text, got, it.value) }?.value?.show() ?: got.first().show()) }
    /** Which wrong rule gives [given]. */
    fun bug(given: String): String? = if (given == answer) null else bugAnswers.entries.firstOrNull { it.value == given }?.key
    /** 3.14 and 22/7 are both good enough, so anything within 1.5 in 100 is right when the truth has a π in it. */
    private fun near(text: String, got: List<Exact>, v: Exact) = v.judge(text).let { it == Exact.Typed.SAME || it == Exact.Typed.ROUNDED } || v.hasPi && got.any { abs(it.toDouble() - v.toDouble()) <= 0.015 * abs(v.toDouble()) } }

internal object Make {
    const val UP = "straight-up"; const val POINT = "to-a-point"; const val ROUND = "ball-bowl"; const val SKIN = "skin"; const val WHICH = "which-holds"; const val DEEP = "how-deep"; const val JOINED = "joined"
    val ALL = listOf(UP, POINT, ROUND, SKIN, WHICH, DEEP, JOINED)
    const val LEFT = "left"; const val RIGHT = "right"; const val SAME = "same"
    /** Half the width, the upright height and the slope up the middle of a side, all whole. */
    private val SLOPES = listOf(Triple(3, 4, 5), Triple(4, 3, 5), Triple(5, 12, 13), Triple(8, 15, 17), Triple(6, 8, 10), Triple(8, 6, 10))

    fun near(rng: Random, want: Double, world: World): Q { val some = List(9) { one(ALL.random(rng), rng, world, want) }; return some.minBy { abs(it.difficulty - want) + rng.nextDouble() * 0.06 } }
    fun one(family: String, rng: Random, world: World, want: Double = rng.nextDouble()): Q { repeat(400) { attempt(family, rng, world, want)?.let { return it } }; return sure(family) }
    /** One of each kind that is always fine, should chance fail for a very long time. */
    fun sure(family: String): Q = when (family) { UP -> fill(UP, 0.15, Task.Fill(Body(Sort.BOX, 5, 4, 3), thing = "box", unit = "cm³"))!!; POINT -> tent(3, 4, 5, false, "tent", "m³")!!; ROUND -> fill(ROUND, 0.35, Task.Fill(Body(Sort.BALL, 6), thing = "ball", unit = "cm³"))!!
        SKIN -> wrap(Task.Wrap(Body(Sort.CAN, 3, h = 7), 1, thing = "tin", stuff = "paper", unit = "cm²"), 0.45)!!; WHICH -> which(Task.Which(Body(Sort.CAN, 2, h = 9), Body(Sort.CAN, 3, h = 4)), 0.2); DEEP -> deep(Task.Deep(Body(Sort.CONE, 4, h = 6), Body(Sort.CAN, 4, h = 14), false, 0))!!; else -> joined(Task.Joined(Task.Mix.SILO, Body(Sort.CAN, 3, h = 7), Body(Sort.CONE, 3, h = 4, slope = 5), false, "m³"))!! }

    private fun attempt(family: String, rng: Random, world: World, want: Double): Q? { val life = world.pick(rng, Life.entries); fun coin(p: Double = 0.5) = rng.nextDouble() < p
        val hard = 0.15 + 0.7 * want.coerceIn(0.0, 1.0)
        return when (family) {
            UP -> when (rng.nextInt(4)) {
                0 -> { val b = Body(Sort.BOX, rng.nextInt(2, 13), rng.nextInt(2, 13), rng.nextInt(2, 16)); fill(UP, 0.15, Task.Fill(b, thing = Things.box(life), unit = "cm³")) }
                1 -> { val (half, up, s) = SLOPES.random(rng); val lying = coin(hard); fill(UP, 0.25 + if (lying) 0.10 else 0.0, Task.Fill(Body(Sort.WEDGE, 2 * half, up, rng.nextInt(3, 13), slope = s), lying, thing = "prism", unit = "cm³")) }
                2 -> { val o = Outline.any(rng); fill(UP, 0.25, Task.Fill(Body(Sort.SLAB, 0, h = rng.nextInt(2, 13), outline = o), thing = "block", unit = "cm³")) }
                else -> { val lying = coin(hard); val wide = coin(hard); fill(UP, 0.25 + (if (lying) 0.10 else 0.0) + if (wide) 0.05 else 0.0, Task.Fill(Body(Sort.CAN, rng.nextInt(2, 11), h = rng.nextInt(2, 16)), lying, width = wide, thing = Things.can(life), unit = "cm³")) } }
            POINT -> { val (half, up, s) = SLOPES.random(rng); val hidden = coin(hard - 0.15)
                if (coin()) { if (coin(0.3)) fill(POINT, 0.40, Task.Fill(Body(Sort.TENT, 2 * half, h = rng.nextInt(3, 13), lean = half - rng.nextInt(0, 2)), thing = "tent", unit = if (half < 7) "m³" else "cm³")) else tent(half, up, s, hidden, "tent", if (half < 7) "m³" else "cm³") }
                else { val down = coin(hard); val wide = !hidden && coin(0.35); fun cone(hide: Boolean) = Task.Fill(Body(Sort.CONE, half, h = up, slope = s), down = down, width = wide, heightHidden = hide, thing = Things.cone(life, down), unit = "cm³")
                    val d = 0.40 + (if (down) 0.10 else 0.0) + if (wide) 0.05 else 0.0
                    val plain = fill(POINT, d, cone(false)); if (hidden) plain?.let { fill(POINT, d + 0.15, cone(true), kinder = it) } else plain } }
            ROUND -> { val bowl = coin(hard); val wide = coin(hard); fill(ROUND, 0.35 + (if (bowl) 0.10 else 0.0) + if (wide) 0.10 else 0.0, Task.Fill(Body(if (bowl) Sort.BOWL else Sort.BALL, if (coin(0.6)) listOf(3, 6, 9, 12).random(rng) else rng.nextInt(2, 13)), width = wide, thing = if (bowl) "bowl" else Things.ball(life), unit = "cm³")) }
            SKIN -> when (rng.nextInt(4)) {
                0, 1 -> { val ends = rng.nextInt(3); wrap(Task.Wrap(Body(Sort.CAN, rng.nextInt(2, 11), h = rng.nextInt(3, 16)), ends, thing = Things.can(life), stuff = if (ends == 0) "paper" else "paint", unit = "cm²"), 0.35 + if (ends < 2) 0.10 else 0.0) }
                2 -> { val (half, up, s) = SLOPES.random(rng); val hide = coin(hard); val sort = if (coin()) Sort.TENT else Sort.CONE; val b = if (sort == Sort.TENT) Body(Sort.TENT, 2 * half, h = up, slope = s) else Body(Sort.CONE, half, h = up, slope = s)
                    fun t(hidden: Boolean) = Task.Wrap(b, 0, hidden, if (sort == Sort.TENT) "tent" else "party hat", if (sort == Sort.TENT) "cloth" else "paper", if (sort == Sort.TENT && half < 7) "m²" else "cm²")
                    val plain = wrap(t(false), 0.45); if (hide) plain?.let { wrap(t(true), 0.60, it) } else plain }
                else -> wrap(Task.Wrap(Body(Sort.BALL, rng.nextInt(2, 13)), 2, thing = Things.ball(life), stuff = "leather", unit = "cm²"), 0.35) }
            WHICH -> pair(rng, hard)
            DEEP -> { val sunk = coin(); val had = if (sunk) rng.nextInt(4, 9) else 0
                if (coin(0.72)) deep(Task.Deep(Body(Sort.CONE, rng.nextInt(2, 9), h = rng.nextInt(3, 13)), Body(Sort.CAN, rng.nextInt(2, 9), h = 16), sunk, had)) else if (sunk && coin(0.3)) deep(Task.Deep(Body(Sort.BALL, listOf(3, 6).random(rng)), Body(Sort.CAN, rng.nextInt(4, 13), h = 16), true, 13).takeIf { it.pot.a > it.from.a } ?: return null)
                else deep(Task.Deep(Body(Sort.BOX, rng.nextInt(2, 9), rng.nextInt(2, 9), rng.nextInt(2, 9)), Body(Sort.BOX, rng.nextInt(4, 11), rng.nextInt(4, 11), 16), sunk, if (sunk) 8 else 0)) }
            else -> { val (r, up, s) = SLOPES.random(rng); val tall = rng.nextInt(3, 13); val mix = Task.Mix.entries.random(rng); val hide = coin(hard - 0.2)
                fun t(hidden: Boolean) = when (mix) { Task.Mix.SILO -> Task.Joined(mix, Body(Sort.CAN, r, h = tall), Body(Sort.CONE, r, h = up, slope = s), hidden, if (r < 7) "m³" else "cm³"); Task.Mix.PILL -> Task.Joined(mix, Body(Sort.CAN, r, h = tall), Body(Sort.BOWL, r), false, "cm³"); Task.Mix.SCOOPED -> Task.Joined(mix, Body(Sort.CAN, r, h = maxOf(tall, up)), Body(Sort.CONE, r, h = up, slope = s), hidden, "cm³") }
                val plain = joined(t(false)); if (hide && mix != Task.Mix.PILL) plain?.let { joined(t(true), it) } else plain } } }

    /** False when two rules land so near each other that an answer would not say which one was used. */
    fun apart(truth: Exact, wrong: Map<String, Exact>): Boolean { val v = (listOf(truth) + wrong.values).map { it.toDouble() }; return v.indices.all { i -> (0 until i).all { j -> abs(v[i] - v[j]) > 0.035 * maxOf(v[i], v[j]) } } }
    private fun asked(family: String, d: Double, truth: Exact, wrong: Map<String, Exact>, task: Task, stage: Int, kinder: Q? = null) = if (!apart(truth, wrong)) null else Q(family, d.coerceIn(0.0, 1.0), truth.show(), wrong.mapValues { it.value.show() }, task, stage, truth, wrong, kinder)
    private fun tent(half: Int, up: Int, s: Int, hidden: Boolean, thing: String, unit: String): Q? { fun t(hide: Boolean) = Task.Fill(Body(Sort.TENT, 2 * half, h = up, slope = s), heightHidden = hide, thing = thing, unit = unit)
        val plain = fill(POINT, 0.30, t(false)); return if (hidden) plain?.let { fill(POINT, 0.45, t(true), kinder = it) } else plain }

    fun fill(family: String, d: Double, t: Task.Fill, kinder: Q? = null): Q? { val b = t.body; val wrong = LinkedHashMap<String, Exact>(); if (b.filling.toDouble() > 9999) return null
        if (b.sort.pointed) { wrong[Bug.HALF] = b.straight / 2; wrong[Bug.NO] = b.straight; if (b.slope > 0) { wrong[Bug.SLANT] = b.floor * b.slope / 3; wrong[Bug.SKIN] = b.skin }; if (!t.heightHidden) wrong[Bug.ADDS] = b.added(t.width) }
        else { if (b.sort != Sort.SLAB) wrong[Bug.SKIN] = b.skin; if (b.sort != Sort.BALL && b.sort != Sort.BOWL) wrong[Bug.ADDS] = b.added(t.width) }
        if (t.width) wrong[Bug.WIDTH] = b.doubled().filling
        return asked(family, d, b.filling, wrong, t, if (b.sort.pointed && (t.heightHidden || b.lean != 0)) 3 else 2, kinder) }
    fun wrap(t: Task.Wrap, d: Double, kinder: Q? = null): Q? { val b = t.body; val truth = b.coat + if (b.sort == Sort.CAN || b.sort.pointed) b.floor * t.ends else Exact.ZERO; val wrong = LinkedHashMap<String, Exact>(); wrong[Bug.SKIN] = b.filling
        if (b.sort.pointed) wrong[Bug.SLANT] = b.coat * b.h / b.slope
        return asked(SKIN, d, truth, wrong, t, if (t.slopeHidden) 3 else 2, kinder) }
    fun deep(t: Task.Deep): Q? { val rise = t.from.filling / t.pot.floor; val wrong = LinkedHashMap<String, Exact>(); if (t.from.sort.pointed) { wrong[Bug.HALF] = t.from.straight / 2 / t.pot.floor; wrong[Bug.NO] = t.from.straight / t.pot.floor }
        // Every one of these can be marked on the pot: half centimetres, and no higher than its brim.
        if ((wrong.values + rise).any { v -> v.rational.let { it == null || (it.d != 1L && it.d != 2L) || it.toDouble() < 1 || it.toDouble() + t.had > t.pot.h } }) return null
        if (t.sunk && (if (t.pot.sort == Sort.CAN) t.from.a >= t.pot.a else !(t.from.a < t.pot.a && t.from.b < t.pot.b))) return null
        if (t.sunk && t.from.tall > t.had + rise.toDouble() - 0.01) return null
        return asked(DEEP, 0.50 + (if (t.sunk) 0.10 else 0.0) + if (t.from.sort.pointed) 0.10 else 0.0, rise, wrong, t, 3) }
    fun joined(t: Task.Joined, kinder: Q? = null): Q? { val sign = if (t.mix == Task.Mix.SCOOPED) -1 else 1; val truth = t.can.filling + t.part.filling * sign; val wrong = LinkedHashMap<String, Exact>()
        if (t.part.sort.pointed) { wrong[Bug.NO] = t.can.filling + t.part.straight * sign; wrong[Bug.HALF] = t.can.filling + t.part.straight / 2 * sign; wrong[Bug.SLANT] = t.can.filling + t.part.floor * t.part.slope / 3 * sign }
        if (t.mix == Task.Mix.SILO) wrong[Bug.SKIN] = t.can.coat + t.can.floor + t.part.coat; if (t.mix == Task.Mix.PILL) wrong[Bug.SKIN] = t.can.coat + t.can.floor + t.part.coat
        if (truth.toDouble() < 1 || wrong.values.any { it.toDouble() < 0.5 } || truth.toDouble() > 9999) return null
        return asked(JOINED, 0.50 + (if (t.mix == Task.Mix.SCOOPED) 0.10 else 0.0) + if (t.heightHidden) 0.10 else 0.0, truth, wrong, t, 3, kinder) }

    /** More, less or as much: the left one said first. */
    fun more(l: Exact, r: Exact) = if (l == r) SAME else if (l > r) LEFT else RIGHT
    fun which(t: Task.Which, d: Double): Q { val truth = if (t.sheet != null) (if (t.tallLeft) RIGHT else LEFT) else more(t.left.filling, t.right.filling); val wrong = LinkedHashMap<String, String>()
        val taller = if (t.sheet != null) (if (t.tallLeft) LEFT else RIGHT) else if (t.left.tall == t.right.tall) null else if (t.left.tall > t.right.tall) LEFT else RIGHT; if (taller != null) wrong[Bug.TALL] = taller
        if (t.sheet != null) wrong[Bug.SHEET] = SAME; if (t.left.sort.pointed != t.right.sort.pointed) { wrong[Bug.NO] = more(t.left.straight, t.right.straight); fun half(b: Body) = if (b.sort.pointed) b.straight / 2 else b.filling
            wrong[Bug.HALF] = more(half(t.left), half(t.right)) }
        return Q(WHICH, d, truth, wrong, t, 2) }
    /** Every pair that holds just as much, in two different shapes: they are too rare to wait for. */
    private val LEVEL: List<Pair<Body, Body>> by lazy { val cans = (2..8).flatMap { r -> (2..12).map { Body(Sort.CAN, r, h = it) } }; val cones = (2..8).flatMap { r -> (3..12).map { Body(Sort.CONE, r, h = it) } }; val boxes = (2..10 step 2).flatMap { a -> (a..10 step 2).flatMap { b -> (2..12).map { Body(Sort.BOX, a, b, it) } } }; val tents = (2..10 step 2).flatMap { a -> (a..10 step 2).flatMap { b -> (3..12).map { Body(Sort.TENT, a, b, it) } } }
        fun level(l: List<Body>, r: List<Body>) = l.flatMap { a -> r.filter { b -> b.filling == a.filling && b.h != a.h && a.h <= 5 * a.a && b.h <= 5 * b.a }.map { a to it } }
        level(cans, cans) + level(cones, cans) + level(tents, boxes) }
    /** Two to compare: as much in both, or clearly more in one, and mostly the taller does not hold more. */
    private fun pair(rng: Random, hard: Double): Q? { val covered = rng.nextDouble() < hard - 0.1; val swap = rng.nextBoolean(); val base = 0.20 + if (covered) 0.15 else 0.0
        fun of(a: Body, b: Body) = which(if (swap) Task.Which(b, a, covered) else Task.Which(a, b, covered), base + if (a.sort != b.sort) 0.15 else 0.0)
        val kind = rng.nextInt(8); if (kind < 2) { val p = rng.nextInt(2, 6) * 5; val q = p + rng.nextInt(2, 5) * 5; val none = Body(Sort.CAN, 1, h = 1); return which(Task.Which(none, none, covered, p to q).also { it.tallLeft = !swap }, base) }
        if (kind < 4) return LEVEL.random(rng).let { (a, b) -> of(a, b) }
        val tallWins = rng.nextInt(2) == 0; val two = rng.nextBoolean(); val flat = rng.nextBoolean()
        repeat(200) { val a = if (!two) Body(Sort.CAN, rng.nextInt(2, 9), h = rng.nextInt(2, 13)) else if (flat) Body(Sort.TENT, rng.nextInt(2, 11), rng.nextInt(2, 11), rng.nextInt(3, 13)) else Body(Sort.CONE, rng.nextInt(2, 9), h = rng.nextInt(3, 13)); val b = if (two && flat) Body(Sort.BOX, rng.nextInt(2, 11), rng.nextInt(2, 11), rng.nextInt(2, 13)) else Body(Sort.CAN, rng.nextInt(2, 9), h = rng.nextInt(2, 13))
            val x = a.filling.toDouble(); val y = b.filling.toDouble(); if (a.h != b.h && a.h <= 5 * a.a && b.h <= 5 * b.a && maxOf(x, y) in minOf(x, y) * 1.25..minOf(x, y) * 5 && ((a.h > b.h) == (x > y)) == tallWins) return of(a, b) }
        return null }
}

/** Floors of no usual kind, on squared paper, each with a whole number of squares inside. */
internal object Outline {
    val ELL = listOf(P(0, 0), P(6, 0), P(6, 2), P(3, 2), P(3, 5), P(0, 5)); val TEE = listOf(P(2, 0), P(4, 0), P(4, 3), P(6, 3), P(6, 5), P(0, 5), P(0, 3), P(2, 3)); val ARROW = listOf(P(0, 1), P(3, 1), P(3, 0), P(6, 3), P(3, 6), P(3, 5), P(0, 5)); val HOUSE = listOf(P(0, 0), P(6, 0), P(6, 3), P(3, 5), P(0, 3)); val LEAF = listOf(P(0, 0), P(4, 0), P(6, 2), P(6, 6), P(2, 6), P(0, 4)); val STEP = listOf(P(0, 0), P(6, 0), P(6, 2), P(4, 2), P(4, 4), P(2, 4), P(2, 6), P(0, 6))
    val ALL = listOf(ELL, TEE, ARROW, HOUSE, LEAF, STEP)
    fun any(rng: Random): List<P> { val o = ALL.random(rng); return if (twice(o) % 2 == 0) o else ELL } }

/** Everyday names that fit the sizes asked about: a few centimetres. */
internal object Things {
    fun box(l: Life) = when (l) { Life.COOKING -> "spice box"; Life.SHOP -> "gift box"; Life.BUILD -> "nail box"; Life.ART -> "paint box"; Life.MUSIC -> "music box"; Life.GAMES -> "dice box"; Life.FARM -> "seed box"; else -> "box" }
    fun can(l: Life) = when (l) { Life.COOKING -> "tea tin"; Life.BUILD -> "glue tin"; Life.FARM -> "seed tin"; Life.ART -> "paint tin"; Life.SCIENCE -> "beaker"; else -> "tin" }
    fun cone(l: Life, down: Boolean) = if (!down) "party hat" else when (l) { Life.SHOP -> "paper cone"; Life.SCIENCE -> "funnel with its tip shut"; Life.COOKING -> "ice cream cone"; else -> "paper cone" }
    fun ball(l: Life) = when (l) { Life.SPORT, Life.GAMES -> "rubber ball"; Life.SCIENCE -> "planet model"; Life.NATURE, Life.FARM -> "round melon"; else -> "ball" } }
