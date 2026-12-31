package org.navgurukul.geometry.g36

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Problem
import kotlin.math.abs
import kotlin.random.Random

object Bug { const val FEW = "few-fit"; const val ONE_FIT = "one-fit-some"; const val NOT_ENOUGH = "one-not-enough"; const val IF_GONE = "if-ignored"; const val FIT = "fit-as-breaker"; const val REVERSE = "reverse-same"; const val NAMED = "named-only"; const val TRUE_ENOUGH = "true-is-enough"
    val ALL = listOf(FEW, ONE_FIT, NOT_ENOUGH, IF_GONE, FIT, REVERSE, NAMED, TRUE_ENOUGH) }

/** A rule about four cards that each show half of a story. [no] and [yes] are the two faces about the 'if', [good] and [bad] the two about the 'then'. */
data class Rule(val say: String, val yes: String, val no: String, val good: String, val bad: String, val claim: Claim? = null) {
    val faces get() = listOf(yes, no, good, bad)
    /** What may be on the other side of a card. */
    fun backs(face: String) = if (face == yes || face == no) listOf(good, bad) else listOf(yes, no)
    /** Whether a card with these two sides breaks the rule. */
    fun broken(a: String, b: String) = setOf(a, b) == setOf(yes, bad)
    /** The cards that could break it, whatever we cannot see. */
    val must get() = faces.filter { f -> backs(f).any { broken(f, it) } }
}
object Rules {
    val TRAIN = Rule("If someone has no ticket, they must be under 5.", "no ticket", "ticket", "age 4", "age 9")
    private val STORIES = mapOf(Life.TRAVEL to TRAIN,
        Life.COOKING to Rule("If a jar holds chilli, its lid must be red.", "chilli", "sugar", "red lid", "blue lid"),
        Life.SPORT to Rule("If someone bats, they must wear a helmet.", "batting", "watching", "helmet", "no helmet"),
        Life.BUILD to Rule("If a box holds glass, it must have a label.", "glass", "shoes", "label", "no label"),
        Life.SHOP to Rule("If a bill is over ₹500, it must be signed.", "₹800", "₹200", "signed", "not signed"),
        Life.SCIENCE to Rule("If a bottle holds acid, its cap must be yellow.", "acid", "water", "yellow cap", "white cap"),
        Life.PHONE to Rule("If an app is paid, it must ask first.", "paid app", "free app", "asks first", "never asks"))
    fun story(rng: Random, world: World) = STORIES.getValue(world.pick(rng, STORIES.keys))
    private val NOT = mapOf(Prop.WIDE to "no wide corner", Prop.SQUARE to "no square corner", Prop.TWO to "all sides different", Prop.DIFF to "two sides the same")
    private val IS = mapOf(Prop.WIDE to "a wide corner", Prop.SQUARE to "a square corner", Prop.TWO to "two sides the same", Prop.DIFF to "all sides different")
    fun of(c: Claim) = Rule(c.say(), IS.getValue(c.p!!), NOT.getValue(c.p), IS.getValue(c.q), NOT.getValue(c.q), c)
    val SHAPES = listOf(Prop.WIDE, Prop.SQUARE).flatMap { a -> listOf(Prop.TWO, Prop.DIFF).flatMap { b -> listOf(of(Claim(a, b)), of(Claim(b, a))) } }
}

sealed interface Task {
    data class Judge(val claim: Claim) : Task
    /** [tris] lie as they were made; the screen turns them. */
    data class Tap(val claim: Claim, val tris: List<List<P>>) : Task
    data class Draw(val claim: Claim) : Task
    data class Both(val claim: Claim, val pics: List<List<P>>) : Task
    data class Turn(val rule: Rule, val order: List<String>) : Task
    /** [all]: how many cases there are, or null when there is no end of them. */
    data class Now(val who: String, val says: String, val thing: String, val tried: Int, val failed: Int, val all: Int?) : Task
    data class Split(val word: Word, val start: List<P>) : Task
}

class Q(override val family: String, override val difficulty: Double, val task: Task, override val answer: String, override val bugAnswers: Map<String, String>, val stage: Int, val luck: Double) : Problem

val LETTERS = listOf("A", "B", "C", "D", "E", "F")
const val BROKEN = "broken"; const val CERTAIN = "certain"; const val OPEN = "not settled"

object Make {
    val FAMILIES = listOf("verdict", "tap-breakers", "draw-breaker", "both-ways", "must-turn", "what-now", "same-word")

    /** Whether 'two the same' lets in 'all three the same' would change the answer: such a claim is never asked, because people read it both ways. */
    fun fair(c: Claim) = setOf(c.p, c.q) != setOf(Prop.TWO, Prop.THREE)
    private val fair = Claim.PLAIN.filter(::fair)
    private val byVerdict: Map<Verdict, List<Claim>> by lazy { (fair + listOf(Claim.WIDE_SHARP, Claim(Prop.SQUARE, Prop.REST_SHARP), Claim(null, Prop.NO_TWO_SQUARE), Claim.WIDE_SHARP.reverse)).groupBy { it.verdict() } }
    /** Claims that some triangles fit and some break, and whose breakers can be drawn with nothing left in doubt. */
    val breakable: List<Claim> by lazy { fair.filter { c -> c.verdict() == Verdict.SOMETIMES && c.breakers(Pool.clear).isNotEmpty() && c.fits(Pool.clear).isNotEmpty() } }

    fun judge(c: Claim): Q { val v = c.verdict(); val bugs = LinkedHashMap<String, String>()
        Slip.fewFit(c)?.let { bugs[Bug.FEW] = it.say }; if (v == Verdict.ALWAYS) Slip.oneFit(c)?.let { bugs[Bug.ONE_FIT] = it.say }; Slip.ifIgnored(c)?.let { bugs[Bug.IF_GONE] = it.say }
        val d = 0.25 + (if (c.p != null) 0.15 else 0.0) + (if (v == Verdict.ALWAYS) 0.2 else 0.0) + (if (c.breakers().size == 1) 0.15 else 0.0) + 0.1
        return Q("verdict", d.coerceAtMost(1.0), Task.Judge(c), v.say, bugs, if (v == Verdict.ALWAYS) 3 else 2, 1 / 3.0) }

    fun tap(c: Claim, rng: Random, n: Int): Q { val sorts = Pool.clear; val bad = c.breakers(sorts); val fit = c.fits(sorts); val out = sorts.filter { c.of(it) == Case.OUT }; val two = if (n > 4 && rng.nextBoolean()) 2 else 1
        // One that has neither 'if' nor 'then' must be there: someone who forgets the 'if' would tap it.
        val tricky = out.filter { !c.q.test(it) }.ifEmpty { out }
        val pick = ArrayList<Sort>(); repeat(two) { pick += bad.filter { it !in pick }.ifEmpty { bad }.random(rng) }; pick += fit.random(rng); if (tricky.isNotEmpty()) pick += tricky.random(rng)
        while (pick.size < n) { val rest = (fit + out).filter { it !in pick }.ifEmpty { fit + out }; pick += rest.random(rng) }
        val order = pick.shuffled(rng); fun which(f: (Sort) -> Boolean) = order.indices.filter { f(order[it]) }.joinToString(", ") { LETTERS[it] }
        val bugs = LinkedHashMap<String, String>(); if (c.p != null) bugs[Bug.IF_GONE] = which { !c.q.test(it) }; bugs[Bug.FIT] = which { c.of(it) == Case.FITS }
        return Q("tap-breakers", 0.2 + 0.05 * (n - 4) + (if (c.p != null) 0.15 else 0.0) + (if (two == 2) 0.1 else 0.0), Task.Tap(c, order.map { Pool.make(it, rng) }), which { c.of(it) == Case.BREAKS }, bugs, 2, 1.0 / ((1 shl n) - 1)) }

    fun draw(c: Claim): Q { val s = c.breakers().size; return Q("draw-breaker", 0.25 + 0.4 * (1 - s / 11.0), Task.Draw(c), "breaks", if (c.p == null) mapOf(Bug.FIT to DREW_FITS) else mapOf(Bug.IF_GONE to FORGOT_IF, Bug.FIT to DREW_FITS), 2, (s / 11.0).coerceAtMost(0.5)) }
    /** Drawings on dots can break it. */
    fun drawable(c: Claim) = c.breakers(ON_DOTS.keys.toList()).isNotEmpty()

    private val pairs: Map<String, List<Claim>> by lazy { (fair.filter { it.p != null } + listOf(Claim.WIDE_SHARP, Claim(Prop.SQUARE, Prop.REST_SHARP), Claim(Prop.TWO, Prop.TWO_CORNERS), Claim(Prop.TWO_CORNERS, Prop.TWO), Claim(Prop.THREE, Prop.THREE_CORNERS), Claim(Prop.THREE_CORNERS, Prop.THREE)))
        .groupBy { c -> val a = c.verdict(); val b = c.reverse.verdict(); if (a != b) "differ" else a.say } }
    fun both(c: Claim, rng: Random, pics: Boolean): Q { val a = c.verdict(); val b = c.reverse.verdict(); val shown = if (!pics) emptyList() else telling(c, rng)
        return Q("both-ways", 0.4 + (if (a == Verdict.ALWAYS && b == a) 0.15 else 0.0) + (if (pics) 0.0 else 0.1), Task.Both(c, shown), "${a.say}, ${b.say}", if (a != b) mapOf(Bug.REVERSE to "${a.say}, ${a.say}") else emptyMap(), 3, 1 / 9.0) }
    /** A few triangles that settle a claim and its reverse: one of each kind that matters. */
    private fun telling(c: Claim, rng: Random): List<List<P>> { val r = c.reverse; val out = LinkedHashSet<Sort>(); val s = Pool.clear.shuffled(rng); for (want in listOf(c to Case.FITS, c to Case.BREAKS, r to Case.BREAKS, c to Case.OUT)) s.firstOrNull { want.first.of(it) == want.second && it !in out }?.let { out += it }
        return out.shuffled(rng).map { Pool.make(it, rng) } }

    fun turn(r: Rule, rng: Random) = Q("must-turn", if (r.claim == null) 0.45 else 0.65, Task.Turn(r, r.faces.shuffled(rng)), r.must.joinToString(", "), mapOf(Bug.NAMED to "${r.yes}, ${r.good}"), 3, 1 / 15.0)

    fun now(rng: Random, world: World, kind: Int): Q { val who = World.NAMES.random(rng); val life = world.pick(rng, CASES.keys); val (says, thing, most) = CASES.getValue(life); val all = rng.nextInt(most / 2, most + 1).coerceAtLeast(6)
        val t = when (kind) { 0 -> Task.Now(who, "", "triangles", listOf(20, 50, 100, 200, 500).random(rng), rng.nextInt(1, 3), null); 1 -> Task.Now(who, says, thing, rng.nextInt(all / 2, all).coerceAtLeast(3), rng.nextInt(1, 3), all)
            2 -> Task.Now(who, says, thing, all, 0, all); 3 -> Task.Now(who, says, thing, rng.nextInt(all / 2, all).coerceAtLeast(5), 0, all); 4 -> Task.Now(who, "", "triangles", rng.nextInt(1, 10) * 5, 0, null); else -> Task.Now(who, "", "triangles", listOf(100, 200, 300, 500).random(rng), 0, null) }
        return now(t) }
    fun now(t: Task.Now): Q { val a = if (t.failed > 0) BROKEN else if (t.tried == t.all) CERTAIN else OPEN; val bugs = LinkedHashMap<String, String>(); if (t.failed == 0 && t.tried >= 5) bugs[Bug.FEW] = CERTAIN; if (t.failed > 0) bugs[Bug.NOT_ENOUGH] = OPEN
        return Q("what-now", 0.2 + (if (t.failed == 0) 0.15 else 0.0) + (if (t.all != null) 0.15 else 0.0) + (if (t.tried > 50 && t.all == null) 0.15 else 0.0), t, a, bugs, 2, 1 / 3.0) }
    /** A claim that can be checked to its end: what it says, what is counted, the most there are. */
    private val CASES = mapOf(Life.COOKING to Triple("Every egg in this tray is fresh.", "eggs", 30), Life.SPORT to Triple("Every ball in this bag bounces well.", "balls", 24), Life.MONEY to Triple("Every note in this bundle is real.", "notes", 50),
        Life.SHOP to Triple("Every pen in this box writes.", "pens", 40), Life.MUSIC to Triple("Every song on this list has a drum.", "songs", 36), Life.FARM to Triple("Every mango in this basket is ripe.", "mangoes", 40), Life.GAMES to Triple("Every marble in this jar is glass.", "marbles", 50),
        Life.TRAVEL to Triple("Every seat on this bus is taken.", "seats", 42), Life.BUILD to Triple("Every bulb in this box lights up.", "bulbs", 24), Life.PHONE to Triple("Every photo in this album is sharp.", "photos", 48), Life.NATURE to Triple("Every nest in this tree has an egg.", "nests", 18),
        Life.SCIENCE to Triple("Every seed in this tray has sprouted.", "seeds", 48), Life.ART to Triple("Every pencil in this tin is sharp.", "pencils", 24))

    fun split(w: Word, rng: Random): Q = Q("same-word", if (w.same) 0.6 else 0.45, Task.Split(w, START.random(rng)), if (w.same) "same" else "split", if (w.same) emptyMap() else mapOf(Bug.TRUE_ENOUGH to "same"), 3, 0.4)
    /** Plain four-cornered shapes that no word fits: something to pull about. */
    val START = listOf(listOf(P(1, 1), P(5, 0), P(6, 3), P(3, 5)), listOf(P(0, 2), P(4, 0), P(6, 3), P(1, 5)), listOf(P(1, 0), P(6, 1), P(4, 4), P(0, 3)))

    fun of(family: String, rng: Random, world: World): Q = when (family) {
        "verdict" -> judge(byVerdict.getValue(Verdict.entries.random(rng)).random(rng))
        "tap-breakers" -> tap((if (rng.nextInt(3) == 0) breakable.filter { it.p == null } else breakable.filter { it.p != null }).random(rng), rng, rng.nextInt(4, 7))
        "draw-breaker" -> draw(breakable.filter(::drawable).random(rng))
        "both-ways" -> both(pairs.getValue(listOf("differ", "differ", "always", "sometimes", "never").random(rng)).random(rng), rng, rng.nextBoolean())
        "must-turn" -> turn(if (rng.nextBoolean()) Rules.story(rng, world) else Rules.SHAPES.random(rng), rng)
        "what-now" -> now(rng, world, rng.nextInt(6))
        else -> split(Words.ALL.random(rng), rng) }

    /** Something near [want], from any family that has it. */
    fun near(rng: Random, want: Double, world: World): Q { val got = List(3) { FAMILIES.map { f -> of(f, rng, world) } }.flatten(); val best = got.minOf { abs(it.difficulty - want) }; return got.filter { abs(it.difficulty - want) <= best + 0.07 }.random(rng) }
    /** A question whose answer can show one wrong rule. */
    fun showing(bug: String, rng: Random, world: World): Q { val fams = when (bug) { Bug.FEW -> listOf("verdict", "what-now"); Bug.ONE_FIT -> listOf("verdict"); Bug.NOT_ENOUGH -> listOf("what-now"); Bug.IF_GONE, Bug.FIT -> listOf("tap-breakers"); Bug.REVERSE -> listOf("both-ways"); Bug.NAMED -> listOf("must-turn"); else -> listOf("same-word") }
        var q = of(fams.random(rng), rng, world); repeat(400) { if (q.bugAnswers[bug].let { it != null && it != q.answer }) return q; q = of(fams.random(rng), rng, world) }; return q }
}

/** Hints say where to look, never the answer. */
fun hints(q: Q): List<String> = when (val t = q.task) {
    is Task.Judge -> if (t.claim.p == null) listOf("Think of a strange one: very flat, or very thin.", "One that fits and one that breaks make it 'sometimes'.") else listOf("Which triangles is it talking about?", "Try to keep the 'if' and spoil the 'then'.")
    is Task.Tap -> if (t.claim.p == null) listOf("A breaker is one the words do not fit.", "More than one may break it.") else listOf("First ask: does it have the 'if'?", "A breaker has the 'if' and not the 'then'.")
    is Task.Draw -> if (t.claim.p == null) listOf("Which triangle do the words not fit?", "Be strange: very thin, or very flat.") else listOf("A breaker needs two things: the 'if', and not the 'then'.", "Keep the first, and spoil the second.")
    is Task.Both -> listOf("Turned round, it speaks about other triangles: take one at a time.", "For each, look for one that has the 'if' and not the 'then'.")
    is Task.Turn -> listOf("Think what could be on the other side of each card.", "Turn only a card that could break the rule.")
    is Task.Now -> listOf("Is there a case left that nobody has looked at?", "How many breakers does it take to end 'every'?")
    is Task.Split -> listOf("Look for a shape that fits one book's words and not the other's.", "Start with a shape both books take, and change it a little.")
}
