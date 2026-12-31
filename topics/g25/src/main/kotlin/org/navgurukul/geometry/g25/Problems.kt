package org.navgurukul.geometry.g25

import org.navgurukul.geometry.core.learn.Form
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.Thing
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Problem
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

/** What a question is about. Lengths are in [unit]. */
internal sealed interface Task {
    /** Dots at some distance from the centre: which lie on the circle? [hidden]: the rim is not drawn, only the length of the spoke. [told]: no picture, only distances. */
    data class Dots(val r: Int, val unit: String, val dots: List<Dot>, val hidden: Boolean, val told: Boolean) : Task
    data class Dot(val name: String, val far: Double, val deg: Double)
    /** Outlines: which are circles? */
    data class Rings(val outlines: List<Outline>) : Task
    data class Outline(val name: String, val kind: Kind, val turn: Double, val squash: Double, val size: Double)
    /** A circle with its spoke (or its width) given, and a chord that is neither. */
    data class Wide(val r: Double, val unit: String, val askSpoke: Boolean, val chord: Double?, val drawn: Boolean) : Task
    data class Apart(val r: Int, val x: Int, val unit: String, val drawn: Boolean) : Task
    /** How far something rolls, or how long a ribbon goes round it. */
    data class Roll(val w: Double, val spoke: Boolean, val turns: Int, val unit: String, val thing: String, val rolls: Boolean, val drawn: Boolean) : Task
    data class Back(val rim: Double, val askSpoke: Boolean, val turns: Int, val unit: String, val thing: String, val drawn: Boolean, val rolls: Boolean = false) : Task
    /** Wider by [by]: how much more rim? [old] is the width before, when it is told. */
    data class Wider(val by: Int, val old: Int, val told: Boolean, val unit: String, val thing: String) : Task
    /** A rope made [by] metres longer: how many centimetres does it lift? */
    data class Rope(val by: Int, val thing: String) : Task
    /** [k] of [n] equal gaps along the rim. */
    data class Share(val w: Int, val spoke: Boolean, val n: Int, val k: Int, val unit: String) : Task
}

/** One question. [truth] is there when the answer is a number that is typed; [rule] is how it comes out, in signs. */
internal class Q(override val family: String, override val difficulty: Double, override val answer: String, override val bugAnswers: Map<String, String>, val task: Task, val say: String,
    val truth: Double? = null, val unit: String = "", val rule: String = "", val hints: List<String> = emptyList(), val stage: Int = 2, private val bugs: Map<String, Double> = emptyMap(), private val exact: Boolean = false) : Problem {
    /** How far off a typed number may be: half a unit (a tenth of that for small numbers), or 1.5 in a hundred, whichever is more. Where no π is needed the number itself is wanted. */
    val room get() = if (exact) 1e-6 else max(0.015 * (truth ?: 0.0), if ((truth ?: 0.0) < 12) 0.05 else 0.5)
    fun right(said: Double) = truth != null && abs(said - truth) <= room + 1e-9
    /** The answer in the one form that right and wrong answers are kept in. */
    fun given(said: Double): String = if (right(said)) answer else bugs.entries.filter { abs(said - it.value) <= max(0.012 * it.value, 0.051) }.minByOrNull { abs(said - it.value) }?.let { bugAnswers[it.key] } ?: nice(said)
    fun bug(given: String) = bugAnswers.entries.firstOrNull { it.value == given && given != answer }?.key
}

/** Makes questions. Every answer, and what each wrong rule would say, is worked out here. */
internal object Make {
    const val ON = "on-rim"; const val RING = "true-ring"; const val WIDE = "how-wide"; const val APART = "far-apart"; const val TURN = "one-turn"; const val BACK = "back-across"; const val GROWS = "rim-grows"; const val SHARE = "rim-share"
    val ALL = listOf(ON, RING, WIDE, APART, TURN, BACK, GROWS, SHARE)
    /** What can be typed for a wrong rule and would pass is no sign of that rule, so it is left out. */
    private fun num(family: String, d: Double, truth: Double, bugs: Map<String, Double>, task: Task, say: String, unit: String, rule: String, hints: List<String>, exact: Boolean = false, stage: Int = 2): Q {
        val bare = Q(family, d, nice(truth), emptyMap(), task, say, truth, unit, exact = exact); val keep = bugs.filterValues { !bare.right(it) }
        return Q(family, d.coerceIn(0.0, 1.0), nice(truth), keep.mapValues { nice(it.value) }, task, say, truth, unit, rule, hints, stage, keep, exact) }

    fun near(rng: Random, want: Double, world: World): Q { val all = ALL.flatMap { f -> List(4) { one(rng, f, world, want) } }.shuffled(rng)
        return all.sortedBy { abs(it.difficulty - want) }.take(5).random(rng) }
    /** A question of one family, as near to [want] as three tries give. */
    fun of(rng: Random, family: String, world: World, want: Double = 0.4) = List(4) { one(rng, family, world, want) }.minBy { abs(it.difficulty - want) }

    private val asks2 = listOf("Is that number from the middle, or right across?", "Which of the two do you need?", "Lay widths along the rim. What is still bare?")

    fun one(rng: Random, family: String, world: World, want: Double = 0.5): Q { fun coin(p: Double) = rng.nextDouble() < p
        val hard = want.coerceIn(0.1, 0.9)
        return when (family) {
            ON -> dots(rng, told = coin(hard * 0.8), hidden = coin(hard))
            RING -> rings(rng, nearMiss = coin(hard), soft = coin(hard))
            WIDE -> { val r = rng.nextInt(3, 21).toDouble(); val spoke = coin(0.4); val drawn = !coin(hard * 0.7); val u = "cm"; val c = generateSequence { rng.nextInt((0.6 * r).toInt() + 1, (1.8 * r).toInt() + 1).toDouble() }.first { it != r && it < 1.85 * r && it >= 0.55 * r }
                val truth = if (spoke) r else 2 * r; val bugs = HashMap<String, Double>(); bugs[Bug.SPOKE] = if (spoke) 2 * r else r; if (drawn) bugs[Bug.ACROSS] = if (spoke) c / 2 else c
                num(WIDE, 0.15 + (if (spoke) 0.10 else 0.0) + (if (drawn) 0.05 else 0.15), truth, bugs, Task.Wide(r, u, spoke, if (drawn) c else null, drawn),
                    if (drawn) (if (spoke) "How long is the 'radius' of this circle?" else "How long is the 'diameter' of this circle?") else if (spoke) "The 'diameter' of a circle is '${nice(2 * r)} $u'. How long is its 'radius'?" else "The 'radius' of a circle is '${nice(r)} $u'. How long is its 'diameter'?",
                    u, if (spoke) "${nice(2 * r)} ÷ 2 = ${nice(r)}" else "2 × ${nice(r)} = ${nice(2 * r)}", listOf("Is that number from the middle, or right across?", "Which line goes through the 'centre'?"), exact = true) }
            APART -> { val r = rng.nextInt(3, 13); val x = if (coin(0.45)) 2 * r else generateSequence { rng.nextInt(r + 1, 3 * r + 1) }.first { it != 2 * r }; val drawn = !coin(hard * 0.7); val yes = x <= 2 * r
                val bugs = HashMap<String, String>(); if (x == 2 * r) bugs[Bug.CHORD] = "no"; if (yes) bugs[Bug.SPOKE] = "no"
                Q(APART, 0.25 + (if (x == 2 * r) 0.15 else 0.0) + (if (drawn) 0.0 else 0.10), if (yes) "yes" else "no", bugs, Task.Apart(r, x, "cm", drawn), "The 'radius' is '$r cm'. Can two dots on the circle be '$x cm' apart?",
                    hints = listOf("Put one dot on the circle. Where is the place 'furthest' from it?", "Is that number from the middle, or right across?"), stage = 2) }
            TURN -> { val t = round(rng, world); val rolls = t.bare in ROLLS; val spoke = coin(hard); val w = whole(t, spoke); val n = if (rolls && coin(hard * 0.6)) listOf(2, 5, 10).random(rng) else 1; val drawn = rolls && !coin(hard * 0.4); val truth = PI * w * n
                val given = if (spoke) "has 'radius ${nice(w / 2)} ${t.unit}'" else "is '${nice(w)} ${t.unit}' wide"
                val say = if (rolls) "${cap(t.name)} $given. How far does it roll in ${if (n == 1) "one full turn" else "$n full turns"}?" else "${cap(t.name)} $given. How long is the 'rim', once round?"
                num(TURN, 0.25 + (if (spoke) 0.15 else 0.0) + (if (n > 1) 0.10 else 0.0) + (if (drawn) 0.0 else 0.10), truth, mapOf(Bug.SPOKE to if (spoke) truth / 2 else truth * 2, Bug.TWICE to 2 * w * n, Bug.THREE to 3 * w * n), Task.Roll(w, spoke, n, t.unit, t.name, rolls, drawn), say, t.unit,
                    (if (spoke) "2 × ${nice(w / 2)} × π" else "${nice(w)} × π") + (if (n > 1) " × $n" else "") + " ${gives(truth)}", asks2) }
            BACK -> { val t = round(rng, world, big = true); val spoke = coin(hard - 0.1); val n = if (coin((hard - 0.3).coerceAtLeast(0.0))) listOf(2, 5, 10).random(rng) else 1; val rolls = t.bare in ROLLS; val turns = if (rolls) n else 1; val w = t.w.first.toDouble(); val rim = (PI * w * turns).roundToInt().toDouble(); val drawn = rolls && !coin(hard * 0.5)
                val width = rim / PI / turns; val truth = if (spoke) width / 2 else width; val k = if (spoke) 0.5 else 1.0
                val say = (if (rolls) "${cap(t.name)} rolls '${nice(rim)} ${t.unit}' in ${if (turns == 1) "one full turn" else "$turns full turns"}." else "Once round ${t.name} is '${nice(rim)} ${t.unit}'.") + if (spoke) " How long is its 'radius'?" else " How 'wide' is it?"
                num(BACK, 0.40 + (if (spoke) 0.15 else 0.0) + (if (turns > 1) 0.10 else 0.0) + (if (drawn) 0.0 else 0.10), truth, mapOf(Bug.SPOKE to if (spoke) width else 2 * width, Bug.TWICE to rim / turns / 2 * k, Bug.THREE to rim / turns / 3 * k), Task.Back(rim, spoke, turns, t.unit, t.name, drawn, rolls), say, t.unit,
                    "${nice(rim)} ÷ ${if (turns > 1) "$turns ÷ " else ""}π" + (if (spoke) " ÷ 2" else "") + " ${gives(truth)}", listOf("How many widths go round a rim?", "Which one do you need: from the middle, or right across?")) }
            GROWS -> if (coin(hard - 0.15)) { val x = rng.nextInt(1, 11); val ball = listOf("a football", "a round lake", "the Moon", "a water tank", "the Earth").random(rng); val truth = Ring.lift(100.0 * x)
                num(GROWS, 0.65, truth, mapOf(Bug.ADDS to 50.0 * x, Bug.THREE to 100.0 * x / 6), Task.Rope(x, ball), "A tight rope round $ball. '$x m' is added. How high does it 'lift'?", "cm", "${100 * x} ÷ π ÷ 2 ${gives(truth)}", listOf("Work on the 'extra' alone: it has its own circle.", "How much 'wider' is the rope's circle now? Half of that is on each side."), stage = 3) }
            else { val t = round(rng, world, big = true); val e = rng.nextInt(8, min(60, t.w.first) + 1); val told = coin(0.6); val old = t.w.first; val truth = PI * e
                num(GROWS, if (told) 0.45 else 0.55, truth, mapOf(Bug.ADDS to e.toDouble(), Bug.THREE to 3.0 * e), Task.Wider(e, old, told, t.unit, t.name), "${cap(t.name)}${if (told) ", '$old ${t.unit}' wide," else ""} is made '$e ${t.unit}' wider. How much 'longer' is its rim?", t.unit, "$e × π ${gives(truth)}", listOf("Work on the 'extra' alone. How much did the width grow?", "How many widths go round a rim? The extra width goes round as often."), stage = 3) }
            else -> { val n = listOf(6, 8, 12).random(rng); var w: Int; var k: Int; do { w = rng.nextInt(12, 49) * 2; k = rng.nextInt(1, n) } while (PI * w * k / n < 25 || k * 2 == n); val spoke = coin(hard - 0.2); val truth = PI * w * k / n; val longer = 2 * k > n
                num(SHARE, 0.35 + (if (n == 12) 0.10 else 0.0) + (if (longer) 0.15 else 0.0) + (if (spoke) 0.15 else 0.0), truth, mapOf(Bug.SPOKE to if (spoke) truth / 2 else truth * 2, Bug.THREE to 3.0 * w * k / n), Task.Share(w, spoke, n, k, "cm"),
                    "$n pegs, evenly round a wheel. How long is the 'thick red' part of its rim?", "cm", (if (spoke) "2 × ${w / 2} × π" else "$w × π") + " × $k ÷ $n ${gives(truth)}", listOf("How far is it once 'all' the way round?", "How many gaps are there in all, and how many are red?"), stage = 3) }
        } }

    /** One turn of something that rolls, its width told: the plainest question about a rim. */
    fun plain(rng: Random, world: World) = generateSequence { one(rng, TURN, world, 0.1) }.first { q -> (q.task as Task.Roll).let { it.rolls && !it.spoke && it.turns == 1 } }

    private fun dots(rng: Random, told: Boolean, hidden: Boolean): Q { val r = rng.nextInt(2, 13); val on = rng.nextInt(1, 3); val turn = rng.nextDouble() * 360
        // The centre itself is always there. Dots off the line are off by a half at least, more than a new learner's eye needs.
        val near = if (told) max(1, r / 2).toDouble().let { listOf(max(1.0, r - it), r - 1.0).filter { x -> x > 0 }.random(rng) } else r * 0.5; val out = if (told) listOf(r + 1.0, 2.0 * r).random(rng) else r * 1.5
        val far = (listOf(0.0, near, out) + List(on) { r.toDouble() }).shuffled(rng); val step = 360.0 / far.size
        val ds = far.mapIndexed { i, d -> Task.Dot("${'A' + i}", d, turn + i * step + rng.nextDouble(-12.0, 12.0)) }; val yes = ds.filter { it.far == r.toDouble() }.joinToString(" ") { it.name }; val mid = ds.first { it.far == 0.0 }.name; val inside = ds.filter { it.far <= r }.joinToString(" ") { it.name }
        return Q(ON, 0.05 + (if (hidden && !told) 0.10 else 0.0) + (if (told) 0.15 else 0.0), yes, mapOf(Bug.INSIDE to inside), Task.Dots(r, "cm", ds, hidden && !told, told),
            if (told) "A circle has 'radius $r cm'. Tap each dot that lies 'on' it." else if (hidden) "A circle round $mid has this 'radius'. Tap each dot that lies 'on' it." else "Tap each dot that lies 'on' this circle.", hints = listOf("Pick one place on the circle. How far is it from the middle?", "Is any place on it nearer than the rest?"), stage = if (told) 2 else 1) }

    private fun rings(rng: Random, nearMiss: Boolean, soft: Boolean): Q { val kinds = ArrayList<Kind>(); kinds += Kind.CIRCLE; kinds += Kind.OVAL; if (rng.nextBoolean()) kinds += Kind.CIRCLE; if (nearMiss) kinds += Kind.SOFT4; if (soft) kinds += Kind.SOFT3; while (kinds.size < 5) kinds += listOf(Kind.OVAL, Kind.EGG).random(rng); kinds.shuffle(rng)
        val outs = kinds.mapIndexed { i, k -> Task.Outline("${'A' + i}", k, rng.nextDouble() * 360, listOf(0.60, 0.72).random(rng), listOf(1.0, 0.85, 0.7).random(rng)) }
        return Q(RING, 0.10 + (if (nearMiss) 0.15 else 0.0) + (if (soft) 0.15 else 0.0) + 0.05, outs.filter { it.kind == Kind.CIRCLE }.joinToString(" ") { it.name }, mapOf(Bug.OVAL to outs.filter { it.kind.smooth }.joinToString(" ") { it.name }), Task.Rings(outs), "Tap each 'circle'.",
            hints = listOf("Find its middle. Is every place on the edge as 'far' away?", "Is any place on the edge nearer than the rest?"), stage = if (soft) 2 else 1) }

    /** Round things that can roll away; the others lie or stand still. */
    val ROLLS = setOf("bike wheel", "bus wheel", "coin", "lid", "plate", "counter", "cymbal", "roti")
    private val OTHERS = setOf("table top", "drum skin", "rangoli", "centre circle", "glass dish")
    /** Something truly round from the learner's world, 8 to 120 of its unit across; [big]: 24 or more. */
    private fun round(rng: Random, world: World, big: Boolean = false): Thing { repeat(30) { val t = world.thing(Form.CIRCLE, rng); if ((t.bare in ROLLS || t.bare in OTHERS) && t.w.first in (if (big) 24 else 8)..120) return t }
        return World.SHAPES.getValue(Life.TRAVEL).filter { it.form == Form.CIRCLE }.random(rng).sized(rng) }
    /** A width that halves to a whole number when the spoke is told. */
    private fun whole(t: Thing, spoke: Boolean) = t.w.first.let { if (spoke && it % 2 == 1) min(it + 1, 120) else it }.toDouble()
    fun cap(s: String) = s.replaceFirstChar { it.uppercase() }

    /** What a scene asks inside a way in, reported under the nearest family. */
    fun scene(family: String, difficulty: Double, answer: String, bugs: Map<String, String> = emptyMap(), stage: Int = 2) = Q(family, difficulty, answer, bugs, Task.Rings(emptyList()), "", stage = stage)
}
