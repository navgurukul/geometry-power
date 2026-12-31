package org.navgurukul.geometry.g24

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Form
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Problem
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

// The seven families of problems. Every answer, and every answer a wrong rule would give, is worked out here.

internal sealed class Quest : Problem {
    /** How deep one must think, 1 to 4. */ abstract val deep: Int
    abstract val ask: String
    open val under: String = ""
    /** The way to it, said in one line once it has been answered. */ abstract val why: String
    /** From nearest to plainest; none holds the answer. */ abstract val hints: List<String>
    /** True when there is a picture with it. */ open val seen: Boolean = true
}
private const val NAMES = "sin is opposite ÷ hypotenuse, cos adjacent ÷ hypotenuse, tan opposite ÷ adjacent."
private fun An(x: Number) = an(x.toDouble()).replaceFirstChar { it.uppercase() }
/** A problem whose answer is a number the learner works out, judged with a little room for rounding. */
internal sealed class Count : Quest() {
    abstract val truth: Double
    open val unit: String = "m"
    /** The leans whose sine, cosine and tangent are at hand. */ open val leans: List<Int> = emptyList()
    open val trigs: List<Trig> = Trig.entries
    protected abstract val wrong: Map<String, Double>
    protected open fun write(x: Double) = len(x)
    /** How far off still counts: two-place numbers move an answer by up to 1.6%. */
    protected open fun room(x: Double) = maxOf(abs(x) * 0.03, 0.006)
    override val answer get() = write(truth)
    override val bugAnswers: Map<String, String> by lazy { wrong.filterValues { it.isFinite() && it > 0 && abs(it - truth) > 2 * room(truth) }.mapValues { write(it.value) } }
    fun right(x: Double) = abs(x - truth) <= room(truth) + 1e-9
    /** What was said, in the text all answers use: the true answer's, a wrong rule's, or its own. */
    fun heard(x: Double): String = if (right(x)) answer else wrong.filterKeys { it in bugAnswers }.minByOrNull { abs(it.value - x) }?.takeIf { abs(it.value - x) <= room(it.value) + 1e-9 }?.let { write(it.value) } ?: write(x).let { if (it == answer) dec(x, 3) else it }
    /** What a wrong number would mean in the scene. */
    abstract fun means(x: Double): String
}

/** A longer (or shorter) pole at the same lean. [k] times as long. [share]: how much for each metre? */
internal data class SameLean(val p: Int, val t: Int, val k: Double, val share: Boolean, override val seen: Boolean) : Count() {
    val p2 = p * k
    override val family = "same-lean"
    override val difficulty = 0.10 + (if (k % 1.0 != 0.0) 0.20 else 0.0) + (if (k < 1) 0.15 else 0.0) + (if (share) 0.15 else 0.0) + if (seen) 0.0 else 0.10
    override val deep = 2
    override val truth = if (share) t.toDouble() / p else t * k
    override val wrong = if (share) mapOf(Bug.BIGGER to t * k / p) else mapOf(Bug.ADD to t + p2 - p)
    override val unit = "m"
    override val ask = if (seen) "At $p m up the pole, the thread is $t m. " + (if (share) "At ${len(p2)} m, how much thread is that for 'each metre' of pole?" else "How long is it at '${len(p2)} m'?") else "${An(p)} $p m plank climbs $t m. " + if (share) "At the 'same lean', how much does ${an(p2)} ${len(p2)} m one climb for 'each metre'?" else "How high does ${an(p2)} ${len(p2)} m plank climb at the 'same lean'?"
    override val why get() = if (share) "The lean is the same, so each metre still gives $t ÷ $p = '$answer' m." else "$p m to ${len(p2)} m is × ${len(k)}, so $t × ${len(k)} = '$answer' m."
    override val hints = listOf("How far up does 'one metre' of the ${if (seen) "pole" else "plank"} go?", "Which one changed: the lean, or only the length?", "How many times as long is it now?")
    override fun means(x: Double) = if (share) (if (x > 1) "1 m of ${if (seen) "pole" else "plank"} can't climb ${len(x)} m: it is too short." else "The lean did not change, so neither did this number.") else (x / p2).let { r -> val was = t.toDouble() / p; val n = if (share(r) == share(was)) 3 else 2; if (r > 1) "${len(p2)} m of ${if (seen) "pole" else "plank"} can't climb ${len(x)} m: it is too short." else "That is ${dec(r, n)} m for each metre, but at $p m it was ${dec(was, n)}." }
}

/** Name a fraction of two sides, or make the one with a given name. [upper]: the marked corner is the top one. */
internal data class NameIt(val trig: Trig, val upper: Boolean, val reverse: Boolean, val a: Int) : Quest() {
    override val family = "name-it"
    override val difficulty = 0.20 + 0.10 + (if (upper) 0.15 else 0.0) + if (reverse) 0.10 else 0.0
    override val deep = 2
    override val answer = if (reverse) pair(trig.top, trig.low) else trig.short
    override val bugAnswers = buildMap { if (reverse) put(Bug.SWAP, pair(trig.top.other, trig.low.other)) else Trig.named(trig.top.other, trig.low.other)?.let { put(Bug.SWAP, it.short) } }
    /** The sides carry letters: p, q, r, in an order that says nothing. */
    val letters: Map<Role, String> = Role.entries.zip(listOf("p", "q", "r").let { l -> l.drop((a + trig.ordinal) % 3) + l.take((a + trig.ordinal) % 3) }).toMap()
    override val ask = if (reverse) "Make '${trig.short}' for the marked corner: tap two sides, the 'top' one first." else "Seen from the marked corner, what is '${letters[trig.top]} ÷ ${letters[trig.low]}' called?"
    override val why = "'${trig.short}' is ${trig.top.word} ÷ ${trig.low.word}: here ${letters[trig.top]} ÷ ${letters[trig.low]}."
    override val hints = listOf("Which side does the marked corner 'not' touch?", "The side across from the 'square' corner is always the longest.", NAMES)
    companion object { fun pair(top: Role, low: Role) = "${top.word}/${low.word}" }
}

/** What a job wants, and what it has. */
internal data class Job(val want: Role, val have: Role) { val trig = Trig.joining(want, have); val divides = trig.low == want }
internal enum class Story(val hyp: String, val opp: String, val adj: String) { POLE("pole", "thread", "ground"), LADDER("ladder", "wall", "gap"), STAIR("ride", "rise", "floor"), BARE("", "", "") }
/** One side and one corner are known; find another side. */
internal data class FindSide(val job: Job, val a: Int, val s: Int, val story: Story, val upper: Boolean = false) : Count() {
    override val family = "find-side"
    override val difficulty = 0.30 + (if (job.divides) 0.20 else 0.0) + (if (job.trig == Trig.TAN) 0.10 else 0.0) + (if (story == Story.BARE) 0.08 else 0.0) + if (a % 10 != 0) 0.10 else 0.0
    override val deep = if (job.divides) 3 else 2
    private val r = job.trig.of(a.toDouble())
    override val truth = if (job.divides) s / r else s * r
    /** The longest side of the true figure. */
    val hyp = s / job.have.of(1.0, a.toDouble())
    override val leans = listOf(a)
    override val unit = if (story == Story.BARE) "cm" else "m"
    override val wrong = buildMap { if (job.divides) put(Bug.TIMES, s * r)
        put(Bug.SWAP, when (job.trig) { Trig.SIN -> if (job.divides) s / cosD(a.toDouble()) else s * cosD(a.toDouble()); Trig.COS -> if (job.divides) s / sinD(a.toDouble()) else s * sinD(a.toDouble()); Trig.TAN -> if (job.divides) s * r else s / r }) }
    fun named(role: Role) = when (role) { Role.HYP -> story.hyp; Role.OPP -> story.opp; Role.ADJ -> story.adj }.ifEmpty { "'${role.word}'" }
    override val ask = when (story) {
        Story.POLE -> when (job.have) { Role.HYP -> "The pole is $s m and leans $a°. "; Role.OPP -> "The pole leans $a° and its thread is $s m. "; Role.ADJ -> "The pole leans $a° and the stone lies $s m from its foot. " } + when (job.want) { Role.HYP -> "How long is the 'pole'?"; Role.OPP -> "How long is the 'thread'?"; Role.ADJ -> "How far from the foot does the 'stone' lie?" }
        Story.LADDER -> when (job.have) { Role.HYP -> "${An(s)} $s m ladder leans $a°. "; Role.OPP -> "A ladder leans $a° and must reach $s m up. "; Role.ADJ -> "A ladder leans $a°, its foot $s m from the wall. " } + when (job.want) { Role.HYP -> "How long is the 'ladder'?"; Role.OPP -> "How high does it 'reach'?"; Role.ADJ -> "How far from the 'wall' is its foot?" }
        Story.STAIR -> when (job.have) { Role.HYP -> "You ride $s m on moving stairs that lean $a°. "; Role.OPP -> "Moving stairs lean $a° and lift you $s m. "; Role.ADJ -> "Moving stairs lean $a° and take up $s m of floor. " } + when (job.want) { Role.HYP -> "How long is the 'ride'?"; Role.OPP -> "How high do they 'lift' you?"; Role.ADJ -> "How much 'floor' do they take up?" }
        Story.BARE -> "The marked corner is $a°. How long is the side with the '?'" }
    override val why = (if (job.divides) "$s ÷ ${job.trig.short} $a°" else "$s × ${job.trig.short} $a°") + " = '${len(truth)}' $unit: ${job.trig.short} is ${job.trig.top.word} ÷ ${job.trig.low.word}."
    override val hints = listOf("Name two sides: the one you 'have' and the one you 'want'.", "Should it come out 'longer' or 'shorter' than the $s you have?", "For each 1 of ${job.trig.low.word} there is ${share(r)} of ${job.trig.top.word}.")
    override fun means(x: Double): String { val would = len(s * x / truth); return if (story == Story.BARE) "If the '?' were ${len(x)} cm, the $s cm side would be $would cm." else "With ${len(x)} m of ${named(job.want)}, the ${named(job.have)} would be $would m, not $s." }
}

/** Two sides are known; find the lean. */
internal data class FindCorner(val trig: Trig, val top: Int, val low: Int, val story: Story, val upper: Boolean = false) : Count() {
    override val family = "find-corner"
    private val r = top.toDouble() / low
    override val truth = trig.back(r)
    val hyp = when (trig) { Trig.TAN -> kotlin.math.hypot(top.toDouble(), low.toDouble()); else -> low.toDouble() }
    override val difficulty = 0.40 + (if (trig == Trig.TAN) 0.10 else 0.0) + (if (story == Story.BARE) 0.08 else 0.0) + if (upper) 0.15 else 0.0
    override val deep = 3
    override val unit = "°"
    override fun write(x: Double) = "${x.roundToInt()}"
    override fun room(x: Double) = 2.0
    override val wrong = buildMap { if (trig == Trig.SIN) { put(Bug.HALF, 90 * r); put(Bug.SHARE, 100 * r) }; put(Bug.SWAP, 90 - truth) }.filterValues { it in 1.0..90.0 && abs(it - truth) >= 5 }.let { m -> val kept = LinkedHashMap<String, Double>(); for ((b, v) in m) if (kept.values.none { abs(it - v) < 4.5 }) kept[b] = v; kept }
    override val ask = when (story) { Story.BARE -> "Turn the dial to the size of the 'marked corner'."
        else -> when (trig) { Trig.SIN -> "The pole is $low m, its thread $top m."; Trig.COS -> "The pole is $low m, and its stone lies $top m from the foot."; Trig.TAN -> "The thread is $top m, and the stone lies $low m from the foot." } + " Turn the dial to the 'lean'." }
    override val why = "${trig.short} $answer° is about $top ÷ $low = ${share(r)}."
    override val hints = listOf("Name the two sides you have, as seen from the corner you want.", "Divide them: that is one of the three numbers on the dial.", NAMES)
    override fun means(x: Double) = trig.of(x).let { v -> val n = if (dec(v, 2) == dec(r, 2)) 3 else 2; "At ${x.roundToInt()}°, ${trig.short} is ${dec(v, n)}, not ${dec(r, n)}." }
}

/** The lean is doubled. How high now? */
internal data class LiftMore(val p: Int, val a: Int, override val seen: Boolean) : Count() {
    override val family = "lift-more"
    override val difficulty = 0.45 + (if (a % 10 != 0) 0.15 else 0.0) + if (seen) 0.0 else 0.10
    override val deep = 3
    val before = p * sinD(a.toDouble())
    override val truth = p * sinD(2.0 * a)
    override val wrong = mapOf(Bug.HALF to 2 * before)
    override val leans = listOf(a, 2 * a)
    override val trigs = listOf(Trig.SIN, Trig.COS)
    override val ask = "${An(p)} $p m ${if (seen) "pole" else "crane arm"} at $a° reaches ${len(before)} m up. How high does it reach at '${2 * a}°'?"
    override val why = "$p × sin ${2 * a}° = '$answer' m: twice the lean, but not twice the height."
    override val hints = listOf("Each degree near the top lifts it less than one near the ground.", "Which number is the height for 'each metre' at ${2 * a}°?", "Could it ever reach higher than its own length?")
    override fun means(x: Double) = if (x > p) "${An(p)} $p m ${if (seen) "pole" else "arm"} can't reach ${len(x)} m: it is too short." else "To reach ${len(x)} m it would lean ${asinD(x / p).roundToInt()}°, not ${2 * a}°."
}

/** One leaning thing. */
internal data class Slope(val name: String, val up: Int, val along: Int) { val rate get() = up.toDouble() / along; val lean get() = atanD(rate) }
/** Which of two climbs more steeply? [unit] is what both are measured in. */
internal data class Steeper(val one: Slope, val two: Slope, val unit: String, override val seen: Boolean) : Quest() {
    override val family = "which-steeper"
    private val ratio = maxOf(one.rate / two.rate, two.rate / one.rate)
    val equal = one.up * two.along == two.up * one.along
    override val difficulty = 0.15 + (if (equal) 0.20 else if (ratio < 1.3) 0.15 else 0.0) + if (seen) 0.0 else 0.10
    override val deep = if (seen) 1 else 2
    override val answer = if (equal) "same" else if (one.rate > two.rate) "A" else "B"
    override val bugAnswers = mapOf(Bug.HIGHER to if (one.up > two.up) "A" else "B").filterValues { it != answer }
    override val ask = "Which is 'steeper', or do they climb the same?"
    override val why get() = "Up ÷ along is " + if (equal) "${share(one.rate)} for both." else "'${share(one.rate)}' for A and '${share(two.rate)}' for B."
    override val hints = listOf("How far up does each go for the 'same' step along?", "A high end is not enough: how far 'along' does it take to get there?", "Divide: up ÷ along, for each one.")
}

/** Sighting something tall from [d] metres with the eye [e] metres up. [askD]: the height is known, the distance is not. */
internal data class TallThing(val d: Int, val a: Int, val e: Double, val thing: String, val askD: Boolean, override val seen: Boolean) : Count() {
    override val family = "tall-thing"
    override val difficulty = 0.50 + (if (a % 10 != 0) 0.10 else 0.0) + (if (seen) 0.0 else 0.15) + if (askD) 0.15 else 0.0
    override val deep = 3
    private val r = tanD(a.toDouble())
    /** The height, as the question gives it when it asks for the distance. */
    val high = Math.round((d * r + e) * 10) / 10.0
    override val truth = if (askD) (high - e) / r else d * r + e
    override val wrong = if (askD) mapOf(Bug.EYE to high / r, Bug.SWAP to (high - e) * r) else mapOf(Bug.EYE to d * r, Bug.SWAP to d / r + e)
    override val leans = listOf(a)
    override val ask = if (askD) "Your eye, ${dec(e, 1)} m up, sees the top of ${an(high)} ${len(high)} m $thing at '$a°'. How far away is it?" else "From $d m away, your eye ${dec(e, 1)} m up sees the top of a $thing at '$a°'. How tall is it?"
    override val why = if (askD) "(${len(high)} − ${dec(e, 1)}) ÷ tan $a° = '${len(truth)}' m: take off your eye's height first." else "$d × tan $a° + ${dec(e, 1)} = '${len(truth)}' m: the last part is your eye's height."
    override val hints = listOf("Your sight starts at your 'eye': think of one level line from there.", "Which side do you know, and which do you want: opposite, adjacent, hypotenuse?", "tan $a° is how far up for 'each metre' along.")
    override fun means(x: Double) = if (askD) "From ${len(x)} m away, $a° from your eye points ${len(x * r + e)} m up, not ${len(high)}." else if (abs(x - d * r) <= 0.03 * d * r) "${len(x)} m is only the part 'above your eye'." else if (x <= e) "${len(x)} m is no higher than your eye, but you looked 'up'." else "A top ${len(x)} m up would be at ${sight(d.toDouble(), x, e).roundToInt()}° from there, not $a°."
}

/** A question asked while teaching, playing or proving, told under the nearest family. */
internal data class Told(override val family: String, override val difficulty: Double, override val answer: String, override val bugAnswers: Map<String, String> = emptyMap()) : Problem

// ------------------------------------------------------------------------------------------------ making them

internal object Make {
    val FAMILIES = listOf("same-lean", "name-it", "find-side", "find-corner", "lift-more", "which-steeper", "tall-thing")
    fun near(rng: Random, want: Double, world: World): Quest { val pool = List(48) { one(FAMILIES[it % FAMILIES.size], rng, world) }; val best = pool.minOf { abs(it.difficulty - want) }; return pool.filter { abs(it.difficulty - want) <= best + 0.07 }.random(rng) }
    /** One of [family] that also satisfies [fit]; [spare] when none turns up. */
    fun only(family: String, rng: Random, world: World, spare: Quest, fit: (Quest) -> Boolean = { true }): Quest { repeat(400) { val q = one(family, rng, world); if (fit(q)) return q }; return spare }
    private fun lean(rng: Random): Int { while (true) { val a = if (rng.nextDouble() < 0.5) rng.nextInt(2, 8) * 10 else rng.nextInt(15, 76); if (a !in 41..49) return a } }

    fun one(family: String, rng: Random, world: World): Quest { repeat(300) { attempt(family, rng, world)?.let { return it } }; return SPARE.getValue(family) }
    val SPARE = mapOf("same-lean" to SameLean(5, 3, 2.0, false, true), "name-it" to NameIt(Trig.SIN, false, false, 35), "find-side" to FindSide(Job(Role.OPP, Role.HYP), 30, 10, Story.POLE), "find-corner" to FindCorner(Trig.SIN, 5, 10, Story.POLE),
        "lift-more" to LiftMore(10, 30, true), "which-steeper" to Steeper(Slope("A", 1, 2), Slope("B", 2, 10), "m", true), "tall-thing" to TallThing(12, 50, 1.5, "palm", false, true))
    private fun attempt(family: String, rng: Random, world: World): Quest? = when (family) {
        "same-lean" -> { val p = rng.nextInt(2, 11); val t = rng.nextInt(1, p); val k = listOf(0.5, 1.5, 2.0, 2.5, 3.0).random(rng); val q = SameLean(p, t, k, rng.nextDouble() < 0.35, rng.nextDouble() < 0.7)
            if (t.toDouble() / p !in 0.2..0.94 || !q.share && abs(t + q.p2 - p - q.truth) < 0.08 * q.truth) null else q }
        "name-it" -> { var a = rng.nextInt(24, 67); if (a in 41..49) a = 36; NameIt(Trig.entries.random(rng), rng.nextBoolean(), rng.nextDouble() < 0.5, a) }
        "find-side" -> { val job = Role.entries.flatMap { w -> Role.entries.filter { it != w }.map { Job(w, it) } }.random(rng); val story = listOf(Story.POLE, Story.LADDER, Story.STAIR, Story.BARE, Story.BARE).random(rng)
            val a = when (story) { Story.LADDER -> rng.nextInt(60, 76); Story.STAIR -> listOf(30, 35).random(rng); else -> lean(rng) }; val q = FindSide(job, a, rng.nextInt(3, 41), story, story == Story.BARE && rng.nextBoolean())
            val hyp = when (story) { Story.POLE -> 5.0..20.0; Story.LADDER -> 3.0..9.0; Story.STAIR -> 6.0..34.0; Story.BARE -> 5.0..45.0 }; if (q.hyp !in hyp || q.truth < 1.0 || q.answer == share(q.job.trig.of(a.toDouble()))) null else q }
        "find-corner" -> { val trig = Trig.entries.random(rng); val top = rng.nextInt(2, 25); val low = rng.nextInt(3, 25); val story = if (rng.nextDouble() < 0.4) Story.POLE else Story.BARE; val r = top.toDouble() / low; if (trig != Trig.TAN && top >= low || top == low) null else { val a = trig.back(r); if (a !in 15.0..75.0 || a in 40.5..49.5 || story == Story.POLE && FindCorner(trig, top, low, story).hyp !in 5.0..20.0) null else FindCorner(trig, top, low, story, story == Story.BARE && rng.nextBoolean()) } }
        "lift-more" -> LiftMore(rng.nextInt(4, 21), if (rng.nextBoolean()) listOf(30, 40).random(rng) else rng.nextInt(25, 41), rng.nextDouble() < 0.7)
        "which-steeper" -> steeper(rng, world)
        else -> { val d = rng.nextInt(5, 41); val a = lean(rng); if (a !in 20..70) return null; val e = rng.nextInt(10, 17) / 10.0; val high = d * tanD(a.toDouble()) + e; val thing = TALL.filter { high in it.second }.randomOrNull(rng)?.first ?: return null; val q = TallThing(d, a, e, thing, rng.nextDouble() < 0.35, rng.nextDouble() < 0.6); if (e / high < 0.08 || q.askD && abs(q.truth - d) > 0.3) null else q } }
    private val TALL = listOf("lamp post" to 5.0..10.0, "palm" to 6.0..20.0, "house" to 5.0..12.0, "phone tower" to 15.0..20.0, "water tower" to 9.0..20.0)
    private fun steeper(rng: Random, world: World): Quest? {
        // Two real things: the bigger one is often the gentler one.
        if (rng.nextDouble() < 0.4) { val x = world.thing(Form.RAMP, rng); val y = PROPPED.random(rng); if (x.unit != "cm" || x.name.endsWith("wedge")) return null; val a = Slope(x.bare, x.h.first, x.w.first); val b = Slope(y.name, y.up, y.along); val r = maxOf(a.rate / b.rate, b.rate / a.rate); if (a.up == b.up || r < 1.15) return null; return if (rng.nextBoolean()) Steeper(a, b, "cm", rng.nextDouble() < 0.6) else Steeper(b, a, "cm", rng.nextDouble() < 0.6) }
        val a = Slope("A", rng.nextInt(1, 13), rng.nextInt(1, 41)); val b = if (rng.nextDouble() < 0.3) { val k = listOf(2, 3).random(rng); Slope("B", a.up * k, a.along * k) } else Slope("B", rng.nextInt(1, 13), rng.nextInt(1, 41))
        if (a.up == b.up || a.up > 12 || b.up > 12 || a.along > 40 || b.along > 40 || a.rate !in 0.12..3.0 || b.rate !in 0.12..3.0) return null; val q = Steeper(a, b, "m", rng.nextDouble() < 0.7); val ratio = maxOf(a.rate / b.rate, b.rate / a.rate); if (!q.equal && ratio < 1.12) return null
        // Mostly the higher one is the gentler one, or a wrong rule would go unseen.
        if (!q.equal && q.bugAnswers.isEmpty() && rng.nextDouble() < 0.6) return null
        return if (rng.nextBoolean()) q else Steeper(b.copy(name = "A"), a.copy(name = "B"), "m", q.seen) }
    private val PROPPED = listOf(Slope("propped book", 9, 20), Slope("phone stand", 9, 6), Slope("folding chair", 40, 30), Slope("tin roof", 60, 150), Slope("ladder", 300, 80))
}

/** The corners of a right triangle: the marked corner, the square corner, the far end. Its longest side is [hyp] and the marked corner is [a]°. */
internal fun rightAngled(hyp: Double, a: Double): List<P> = listOf(P.O, P(hyp * cosD(a), 0.0), P(hyp * cosD(a), hyp * sinD(a)))
