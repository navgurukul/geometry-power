package org.navgurukul.geometry.g26

import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Problem
import kotlin.math.PI
import kotlin.math.abs
import kotlin.random.Random

/** What a question is about. Lengths are whole units, turns whole degrees. */
internal sealed interface Task {
    /** A whole round of reach [r]; [width]: told by how wide it is. */
    class Round(val r: Int, val width: Boolean) : Task
    /** Something grows [k] times: how far it opens when [turn], else its reach. Asked: its rim (or arc) when [rim], else what it covers. [r] and [a] are the one it is compared with. */
    class Times(val k: Double, val turn: Boolean, val rim: Boolean, val r: Int, val a: Int) : Task
    class Slice(val r: Int, val a: Int, val ask: Ask) : Task
    /** [off]: how far the middle of the hole sits from the middle, as a share of the room there is. */
    class Ring(val b: Int, val c: Int, val off: Double, val widths: Boolean) : Task
    /** What it covers is known. [a] null: a whole round, find its reach. Else find how far this slice opens. */
    class Back(val r: Int, val a: Int?) : Task
    /** [n] rounds [w] wide, or one [big] wide. [prices]: what each side costs. [told]: numbers only, nothing drawn. */
    class More(val n: Int, val w: Int, val big: Int, val prices: Pair<Int, Int>?, val told: Boolean) : Task
    /** One long floor of petals: see Floor. */
    class Petals(val floor: Floor) : Task
    enum class Ask { COVER, ARC, WHOLE }
}
/** How a round thing looks when it is drawn. */
internal enum class Skin { FOOD, WATER, GREEN, STEEL, CLOTH, WOOD, PAPER }
internal class Noun(val life: Life, val name: String, val unit: String, val r: IntRange, val skin: Skin) { val bare get() = name.substringAfter(' ') }

internal class Q(override val family: String, override val difficulty: Double, override val answer: String, override val bugAnswers: Map<String, String>, val task: Task, val say: String, val unit: String, val hints: List<String>,
                 val stage: Int = 2, val noun: Noun? = null, /** False when it is told in words alone. */ val drawn: Boolean = true) : Problem {
    val truth: Double get() = Exact.parse(answer)?.toDouble() ?: Double.NaN
    fun right(v: Double) = close(v, truth)
    /** What was typed, in the same writing as the answers: the true one when it is close enough, a wrong rule's when it is that. */
    fun heard(text: String): String { val v = read(text) ?: return text; if (right(v)) return answer
        return bugAnswers.values.firstOrNull { b -> Exact.parse(b)?.toDouble()?.let { close(v, it, 0.006) } == true } ?: Exact.parse(text)!!.show() }
    /** The wrong rule behind an answer, if one fits. */
    fun bug(given: String): String? = if (given == answer) null else bugAnswers.entries.firstOrNull { it.value == given }?.key
}

internal object Make {
    const val ROUND = "round-cover"; const val TIMES = "times-bigger"; const val SLICE = "slice-cover"; const val EDGE = "bent-edge"; const val RING = "ring-cover"; const val BACK = "work-back"; const val MORE = "which-more"
    val ALL = listOf(ROUND, TIMES, SLICE, EDGE, RING, BACK, MORE)

    val rounds = listOf(Noun(Life.COOKING, "a pizza", "cm", 10..18, Skin.FOOD), Noun(Life.COOKING, "a dosa", "cm", 10..20, Skin.FOOD), Noun(Life.SPORT, "a wrestling ring", "m", 4..5, Skin.CLOTH), Noun(Life.SPORT, "the centre circle", "m", 9..9, Skin.GREEN), Noun(Life.MONEY, "a coin", "mm", 10..13, Skin.STEEL), Noun(Life.SHOP, "a lid", "cm", 3..6, Skin.STEEL),
        Noun(Life.MUSIC, "a drum skin", "cm", 12..20, Skin.PAPER), Noun(Life.FARM, "a flower bed", "m", 3..6, Skin.GREEN), Noun(Life.FARM, "a round field", "m", 12..20, Skin.GREEN), Noun(Life.GAMES, "a round board", "cm", 9..20, Skin.WOOD), Noun(Life.TRAVEL, "a roundabout", "m", 5..15, Skin.GREEN), Noun(Life.BUILD, "a round window", "cm", 12..20, Skin.WATER),
        Noun(Life.PHONE, "a camera lens", "mm", 3..7, Skin.WATER), Noun(Life.NATURE, "a tree stump", "cm", 12..20, Skin.WOOD), Noun(Life.SCIENCE, "a glass dish", "cm", 3..6, Skin.WATER), Noun(Life.ART, "a round cushion", "cm", 14..20, Skin.CLOTH))
    val slices = listOf(Noun(Life.COOKING, "a slice of pizza", "cm", 10..18, Skin.FOOD), Noun(Life.SPORT, "a throwing field", "m", 12..24, Skin.GREEN), Noun(Life.FARM, "a sprinkler's wet patch", "m", 4..15, Skin.WATER), Noun(Life.FARM, "a flower bed", "m", 3..6, Skin.GREEN), Noun(Life.MUSIC, "a slice of the stage", "m", 4..9, Skin.WOOD), Noun(Life.ART, "a paper fan", "cm", 12..24, Skin.PAPER),
        Noun(Life.BUILD, "a corner shelf", "cm", 15..24, Skin.WOOD), Noun(Life.PHONE, "a slice of a chart", "cm", 3..9, Skin.PAPER), Noun(Life.SHOP, "a wedge of cheese", "cm", 6..12, Skin.FOOD), Noun(Life.TRAVEL, "a ship's light beam", "km", 5..24, Skin.PAPER), Noun(Life.GAMES, "a slice of a prize wheel", "cm", 12..24, Skin.CLOTH), Noun(Life.SCIENCE, "a camera's view", "m", 8..20, Skin.WATER))
    val rings = listOf(Noun(Life.BUILD, "a flat washer", "mm", 5..14, Skin.STEEL), Noun(Life.FARM, "a lawn round a pond", "m", 5..20, Skin.GREEN), Noun(Life.TRAVEL, "a path round a statue", "m", 5..12, Skin.PAPER), Noun(Life.COOKING, "a ring of cake", "cm", 9..14, Skin.FOOD), Noun(Life.SPORT, "a round running mat", "m", 6..12, Skin.CLOTH), Noun(Life.ART, "a paper wreath", "cm", 9..20, Skin.PAPER),
        Noun(Life.NATURE, "a hollow stump", "cm", 12..20, Skin.WOOD), Noun(Life.SCIENCE, "a ring of glass", "mm", 8..20, Skin.WATER), Noun(Life.MUSIC, "a tambourine's frame", "cm", 10..15, Skin.WOOD))
    /** Things that may have a hole anywhere. */
    val plates = listOf(Noun(Life.BUILD, "a steel plate with a round hole", "cm", 7..20, Skin.STEEL), Noun(Life.ART, "a paper round with a hole", "cm", 7..20, Skin.PAPER), Noun(Life.FARM, "a lawn with a round pond", "m", 7..20, Skin.GREEN), Noun(Life.COOKING, "dough with a round cut out", "cm", 9..15, Skin.FOOD))
    val foods = listOf("dosa" to "dosas", "pizza" to "pizzas", "cake" to "cakes", "roti" to "rotis")

    private fun List<Noun>.pick(rng: Random, world: World): Noun { val l = world.pick(rng, map { it.life }); return filter { it.life == l }.random(rng) }
    private fun String.cap() = replaceFirstChar { it.uppercase() }
    private fun bugs(truth: Exact, vararg all: Pair<String, Exact?>) = all.mapNotNull { (k, v) -> v?.takeIf { it.sign > 0 && !it.same(truth) }?.let { k to it.show() } }.toMap()

    val early = listOf("Is this asking for 'thread' or for 'rope'?", "Is that number from the 'middle', or right across?", "'Straighten' it. How long is the box? How 'wide'?")
    val share = listOf("Is this asking for 'thread' or for 'rope'?", "What 'share' of a full turn is it?", "Find the whole round first. Then take that 'share'.")
    val grew = listOf("What grew: the 'reach', the 'turn', or both?", "Try it with small numbers: 1, and then 2.")
    val away = listOf("Which 'round' shape could you take away?", "Is that number from the 'middle', or right across?", "What does the whole round 'cover'? And the hole?")

    /** How easy and how hard each family can be. */
    private val span = mapOf(ROUND to 0.15..0.45, TIMES to 0.25..0.55, SLICE to 0.30..0.60, EDGE to 0.30..0.70, RING to 0.35..0.65, BACK to 0.50..0.75, MORE to 0.20..0.50)
    fun near(rng: Random, want: Double, world: World): Q {
        val fits = span.filter { want in it.value.start - 0.04..it.value.endInclusive + 0.04 }.keys.ifEmpty { if (want < 0.3) setOf(ROUND, MORE) else setOf(BACK) }.toList(); val f = fits.random(rng)
        return List(30) { of(f, rng, world) }.minBy { abs(it.difficulty - want) + rng.nextDouble() * 0.04 } }
    fun of(family: String, rng: Random, world: World): Q = when (family) { ROUND -> round(rng, world); TIMES -> times(rng, world); SLICE -> slice(rng, world, Task.Ask.COVER); EDGE -> slice(rng, world, if (rng.nextBoolean()) Task.Ask.ARC else Task.Ask.WHOLE); RING -> ring(rng, world); BACK -> back(rng, world); else -> more(rng) }
    /** A question on which this wrong rule shows. */
    fun showing(bug: String, rng: Random, world: World, drawn: Boolean = true): Q { val f = when (bug) { Bug.RIM, Bug.WIDTH -> ROUND; Bug.DOUBLE, Bug.SQUARE -> TIMES; Bug.RING -> RING; Bug.ARC -> EDGE; Bug.SWAP -> if (rng.nextBoolean()) SLICE else EDGE; else -> SLICE }
        return generateSequence { of(f, rng, world) }.first { bug in it.bugAnswers && it.drawn == drawn && it.difficulty < 0.62 } }

    fun round(rng: Random, world: World, r0: Int? = null, wide: Boolean = rng.nextBoolean(), drawn: Boolean = rng.nextInt(10) < 7): Q { val n = rounds.pick(rng, world); val r = r0 ?: n.r.random(rng)
        val d = 0.15 + (if (wide) 0.15 else 0.0) + (if (drawn) 0.0 else 0.10) + if (r > 10) 0.05 else 0.0; val a = pi(r * r); val u = n.unit
        val say = if (wide) "${n.name.cap()} is '${2 * r} $u wide'. How much does it 'cover'?" else "${n.name.cap()} reaches '$r $u' from its middle. How much does it 'cover'?"
        return Q(ROUND, d, a.show(), bugs(a, Bug.RIM to pi(2 * r), Bug.WIDTH to if (wide) pi(4 * r * r) else null), Task.Round(r, wide), say, "$u²", early, 2, n, drawn) }

    fun times(rng: Random, world: World): Q { while (true) { val k = listOf(1.5, 2.0, 2.5, 3.0, 4.0, 5.0).random(rng); val turn = rng.nextBoolean(); val rim = rng.nextBoolean(); val drawn = rng.nextInt(10) < 6; val whole = k % 1.0 == 0.0; val r = if (whole) rng.nextInt(3, 7) else 2 * rng.nextInt(2, 5); val a = if (turn) listOf(20, 30, 40, 60).random(rng) else 360; if (turn && a * k > 330) continue
        val d = 0.25 + (if (whole) 0.0 else 0.10) + (if (turn || rim) 0.10 else 0.0) + if (drawn) 0.0 else 0.10; val n = (if (turn) slices else rounds).pick(rng, world); val t = Exact.of(if (!turn && !rim) k * k else k); val s = nice(k)
        val bug = if (!turn && !rim) bugs(t, Bug.DOUBLE to Exact.of(k)) else bugs(t, Bug.SQUARE to Exact.of(k * k))
        val say = if (turn) "Two slices of one round. B opens '$s times' as wide as A. How many times as much ${if (rim) "'crust'" else "does it 'cover'"}?" else "Round B 'reaches $s times' as far as round A. How many times ${if (rim) "as long is its 'rim'" else "as much does it 'cover'"}?"
        return Q(TIMES, d, t.show(), bug, Task.Times(k, turn, rim, r, a), say, "times", grew, if (turn || rim) 2 else 3, n, drawn) } }

    private val turns = (listOf(1, 2, 3, 4, 5, 7, 8, 9, 10, 11).map { it * 30 } + (1..8).map { it * 40 } + listOf(1, 2, 3, 5, 6, 7).map { it * 45 }).distinct().filter { it != 180 && it < 340 }
    /** Turns and reaches whose answers are tidy. */
    private fun tidy(r: Int, a: Int, ask: Task.Ask) = if (ask == Task.Ask.COVER) a * r * r % 360 == 0 else a * 2 * r % 360 == 0
    fun slice(rng: Random, world: World, ask: Task.Ask, r0: Int? = null, a0: Int? = null, drawn: Boolean = rng.nextInt(10) < 7): Q { while (true) { val n = slices.pick(rng, world); val r = r0 ?: n.r.random(rng); val a = a0 ?: turns.random(rng); if (!tidy(r, a, ask) && a0 == null || r < 3) continue
        val one = 360 % a == 0; val cover = pi(a * r * r, 360); val arc = pi(a * 2 * r, 360);
            // A few whole edges come out almost like the cover (reach 3, 240°): nobody could tell a wrong rule there.
            if (a0 == null && ask == Task.Ask.WHOLE && close((arc + 2 * r).toDouble(), cover.toDouble(), 0.05)) continue; val rest = 360 - a; val u = n.unit; val whole = ask == Task.Ask.WHOLE; val what = "${n.name.cap()} reaches '$r $u' and opens '$a°'."
        val base = 0.30 + (if (a > 180) 0.10 else 0.0) + (if (drawn) 0.0 else 0.10)
        return when (ask) {
            Task.Ask.COVER -> Q(SLICE, base + if (one) 0.0 else 0.10, cover.show(), bugs(cover, Bug.SWAP to arc, Bug.OTHER to pi(rest * r * r, 360)), Task.Slice(r, a, ask), "$what How much does it 'cover'?", "$u²", share, if (one) 2 else 3, n, drawn)
            else -> { val t = if (whole) arc + 2 * r else arc
                Q(EDGE, base + if (whole) 0.15 else 0.0, t.show(), if (whole) bugs(t, Bug.ARC to arc, Bug.OTHER to pi(rest * 2 * r, 360) + 2 * r, Bug.SWAP to cover) else bugs(t, Bug.SWAP to cover, Bug.OTHER to pi(rest * 2 * r, 360)), Task.Slice(r, a, ask), "$what " + if (whole) "How long is its 'whole edge'?" else "How long is its 'arc', the bent part?", u, if (whole) share.dropLast(1) + "Walk all the way round it. How many 'parts' has the walk?" else share, if (one && !whole) 2 else 3, n, drawn) } } } }

    fun ring(rng: Random, world: World, drawn: Boolean = rng.nextInt(10) < 7): Q { while (true) { val off = rng.nextInt(10) < 4; val n = (if (off) plates else rings).pick(rng, world); val b = n.r.random(rng); if (b - 3 < 1) continue; val c = rng.nextInt(1, b - 2); if (off && c > b - 4) continue; val widths = rng.nextBoolean()
        val t = pi(b * b - c * c); val d = 0.35 + (if (off) 0.10 else 0.0) + (if (widths) 0.10 else 0.0) + if (drawn) 0.0 else 0.10; val u = n.unit
        val say = if (widths) "${n.name.cap()}: '${2 * b} $u' across, the hole '${2 * c} $u' across. How much does it 'cover'?" else "${n.name.cap()}. It reaches '$b $u', and the hole '$c $u'. How much does it 'cover'?"
        return Q(RING, d, t.show(), bugs(t, Bug.RING to pi((b - c) * (b - c)), Bug.DOUBLE to pi(b * (b - c)), Bug.RIM to pi(2 * (b - c)), Bug.WIDTH to if (widths) pi(4 * (b * b - c * c)) else null), Task.Ring(b, c, if (off) 0.35 + 0.6 * rng.nextDouble() else 0.0, widths), say, "$u²", away, if (off) 3 else 2, n, drawn) } }

    fun back(rng: Random, world: World): Q { val drawn = rng.nextInt(10) < 6; val find = rng.nextBoolean()
        if (!find) { val n = rounds.pick(rng, world); val r = n.r.random(rng); val t = Exact.of(r)
            return Q(BACK, 0.50 + if (drawn) 0.0 else 0.10, t.show(), bugs(t, Bug.RIM to Exact.of(r * r / 2.0)), Task.Back(r, null), "${n.name.cap()} 'covers' ${pi(r * r).show()} ${n.unit}². How far does it 'reach' from its middle?", n.unit, listOf("What is 'reach × reach' here?", "Take the π away first. What is left?"), 3, n, drawn) }
        while (true) { val n = slices.pick(rng, world); val r = n.r.random(rng); val a = turns.random(rng); if (!tidy(r, a, Task.Ask.COVER)) continue; val t = Exact.of(a)
            return Q(BACK, 0.65 + if (drawn) 0.0 else 0.10, t.show(), bugs(t, Bug.OTHER to Exact.of(360 - a)), Task.Back(r, a), "${n.name.cap()} 'reaches' $r ${n.unit} and 'covers' ${pi(a * r * r, 360).show()} ${n.unit}². How many degrees does it 'open'?", "°", listOf("What would the 'whole' round cover?", "What 'share' of the whole is this?"), 3, n, drawn) } }

    fun more(rng: Random): Q { while (true) { val n = rng.nextInt(2, 6); val w = 2 * rng.nextInt(5, 16); val big = 2 * rng.nextInt(6, 31); if (big <= w) continue; val told = rng.nextInt(10) < 4; val price = rng.nextInt(10) < 4; val (one, all) = foods.random(rng)
        // What each side gives, by cover and by width; with prices, for each rupee.
        val pa: Int; val pb: Int; if (price) { pa = 10 * rng.nextInt(2, 9); pb = 10 * rng.nextInt(4, 31); if (pb <= pa) continue } else { pa = 1; pb = 1 }
        val m = if (price) 1 else n; val a = m * w * w / pa.toDouble(); val b = big * big / pb.toDouble(); val la = m * w / pa.toDouble(); val lb = big / pb.toDouble()
        if (maxOf(a, b) / minOf(a, b) < 1.12 || (a > b) == (la > lb) || maxOf(la, lb) / minOf(la, lb) < 1.05 || n * w > 170) continue
        val t = if (a > b) "A" else "B"; val d = 0.20 + (if (told) 0.15 else 0.0) + if (price) 0.15 else 0.0
        val say = if (price) "A '$w cm' $one costs ₹$pa. A '$big cm' one, just as thick, costs ₹$pb. Which gives more for your 'money'?" else "Same price: $n $all, each '$w cm' wide, or one '$big cm' wide, just as thick. Which is 'more' to eat?"
        return Q(MORE, d, t, mapOf(Bug.DOUBLE to if (t == "A") "B" else "A"), Task.More(m, w, big, if (price) pa to pb else null, told), say, "cm", listOf("Does twice as 'wide' mean twice as much?", "Think of a tight 'square' round each one."), if (price) 3 else 2, null, !told) } }

    /** What the first pour of a floor answers. */
    fun petals(f: Floor, level: Int): Q { val best = Floors.solve(f)!!; val wrong = Floors.byReach(f)
        return Q(if (f.turn != null) SLICE else RING, 0.35 + 0.08 * (level - 1), f.write(best), if (wrong != null) mapOf(Bug.DOUBLE to f.write(wrong)) else emptyMap(), Task.Petals(f), "", "", emptyList(), 3) }
    /** The spark of the coil: how far in, or at what hour. */
    fun spark(say: String, answer: String, wrong: String, unit: String) = Q(TIMES, 0.45, answer, mapOf(Bug.DOUBLE to wrong), Task.Times(2.0, false, false, 6, 360), say, unit, grew, 3)
}

/** The share of its round that a slice is, in lowest terms: 60° is 1/6. */
internal fun share(a: Int): Pair<Int, Int> { val g = gcd(a, 360); return a / g to 360 / g }
internal fun arcOf(r: Double, a: Double) = a / 360 * 2 * PI * r
internal fun coverOf(r: Double, a: Double) = a / 360 * PI * r * r
