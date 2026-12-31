package org.navgurukul.geometry.g12

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Problem
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/** One question. [stage] is how deep it goes. Its numbers come from the figure, and so does every wrong answer it can catch. */
internal sealed class Q(override val family: String, val stage: Int, override val difficulty: Double) : Problem {
    /** Things to tap, by id; when there are none the answer is a number, or a place on the picture. */
    open val choices: List<Pair<String, String>> get() = emptyList()
    abstract fun say(depth: Int): String
    open val hints: List<String> get() = emptyList()
}
internal const val CANT = "can't tell"
/** What rides on the two arms. */
internal enum class Load(val whose: String) { BEADS("This tray's arms"), LAMP("This lamp's arms"), MIC("This microphone's arms"), WIPER("This wiper's arms"), SHELF("This shelf's legs") }

/** Arms that stood straight up now lean [x]°. How big is a corner at the base? */
internal class Lean(val x: Int, val wide: Boolean, val load: Load = Load.BEADS) : Q(Fam.LEAN, if (wide) 2 else 1, 0.10 + (if (wide) 0.10 else 0.0) + if (x % 5 != 0) 0.10 else 0.0) {
    val narrow = 90 - x; val broad = 90 + x
    override val answer = "${if (wide) broad else narrow}"
    override val bugAnswers = if (wide) mapOf(Bug.LEANS to "90", Bug.NEXT to "$narrow") else mapOf(Bug.LEANS to "90")
    override fun say(depth: Int) = "${load.whose} lean '$x°'. How big is the corner marked '?'"
    override val hints = listOf("Did the base move at all?", if (wide) "Does the arm lean over this corner, or 'away' from it?" else "Does the arm lean 'over' this corner, or away from it?", "Straight up was 90°, and the arm turned $x° from there.")
}
/** One corner of a parallelogram is [a]°. How big is the opposite one, or the next? */
internal class Other(val a: Int, val ask: Char, val slant: Double = 0.0) : Q(Fam.OTHER, 2, 0.15 + (if (ask != 'C') 0.10 else 0.0) + 0.15 * slant) {
    val next = ask != 'C'
    override val answer = "${if (next) 180 - a else a}"
    override val bugAnswers = if (next) mapOf(Bug.NEXT to "$a") else emptyMap()
    override fun say(depth: Int) = if (depth <= 1) "Opposite sides are 'parallel', one corner is $a°. How big is '?'" else if (depth == 2) "In this 'parallelogram', corner A is $a°. How big is corner '$ask'?" else "ABCD is a 'parallelogram' with ∠A = $a°. How big is '∠$ask'?"
    override val hints = listOf("What lands on this corner after 'half a turn'?", "Is the one you want 'opposite', or next door?", if (next) "When it stands square, what do next-door corners make 'together'?" else "Half a turn puts A on C.")
}
/** The threads cross at M and AM is [p]. [q] is half the other thread: nobody has said how long that is. */
internal class Halves(val p: Int, val q: Int, val ask: String, val slant: Double = 0.0) : Q(Fam.HALVES, 2, 0.20 + (if (ask == "AC") 0.10 else 0.0) + (if (ask == "BD") 0.20 else 0.0) + 0.10 * slant) {
    override val answer = when (ask) { "AC" -> "${2 * p}"; "MC" -> "$p"; else -> CANT }
    override val bugAnswers = if (ask == "BD") mapOf(Bug.THREADS to "${2 * p}") else emptyMap()
    override fun say(depth: Int) = if (depth <= 2) "This is a 'parallelogram', and AM is $p. How long is '$ask'?" else "ABCD is a parallelogram with 'AM = $p'. How long is '$ask'?"
    override val hints = listOf("Where does AM land after half a turn about M?", "Does 'M' cut each diagonal in half?", "When it is pushed over, do both diagonals stay as they were?")
    /** With AM just as long, the other thread swung to another length. */
    fun shape(q: Double = this.q.toDouble(), turn: Double = 58.0): List<P> { val a = P.polar(p.toDouble(), 200.0); val b = P.polar(q, 200 + turn); return listOf(a, b, -a, -b) }
}
/** The diagonal AC cuts corner A in two: ∠BAC = [p]° beside AB and ∠CAD = [r]° beside AD. */
internal class Part(val p: Int, val r: Int, val find: Boolean, val slant: Double = 0.0) : Q(Fam.CORNER, if (find) 3 else 2, 0.30 + (if (find) 0.15 else 0.0) + 0.10 * slant) {
    /** AC is 10 steps long. */
    val ab = 10 * sin(rad(r.toDouble())) / sin(rad(p + r.toDouble())); val ad = 10 * sin(rad(p.toDouble())) / sin(rad(p + r.toDouble()))
    val ps = para(ab, ad, (p + r).toDouble())
    override val answer = if (find) "$r" else if (p > r) "AB" else "AD"
    override val bugAnswers = if (!find) mapOf(Bug.HALVED to "same") else if ((p + r) % 2 == 0) mapOf(Bug.HALVED to "${(p + r) / 2}") else emptyMap()
    override val choices = if (find) emptyList() else listOf("AB" to "Beside AB", "same" to "Same size", "AD" to "Beside AD")
    override fun say(depth: Int) = if (find) "In this 'parallelogram', the parts at A are $p° and $r°. How big is '?'" else "This parallelogram's corner A is cut in two. Which part is 'bigger'?"
    override val hints = if (find) listOf("What lands on this corner after 'half a turn'?", "BC runs the same way as AD.", "AC crosses two 'parallel' lines, so the corners it makes match.") else listOf("If the long side grew, which way would the diagonal lean?", "Does the diagonal lie closer to the 'long' side, or to the short one?")
}
/** Is a figure with these matches certain to be a parallelogram? */
internal class Must(val facts: Set<Promise>, val drawn: Boolean) : Q(Fam.MUST, 3, 0.40 + (if (facts.size > 1) 0.10 else 0.0) + (if (Tray.must(facts)) 0.0 else 0.15) + if (drawn) 0.0 else 0.10) {
    val sure = Tray.must(facts)
    override val answer = if (sure) "must" else "might"
    override val bugAnswers = if (!sure && facts.size > 1) mapOf(Bug.TWO to "must") else emptyMap()
    override val choices = listOf("must" to "It must be", "might" to "Only maybe")
    private val told = facts.sorted().joinToString(" and ") { it.sign }
    override fun say(depth: Int) = "We know only '$told'. Must it be a 'parallelogram'?"
    override val hints = listOf("Can you keep ${if (facts.size > 1) "those promises" else "that promise"} and still 'spoil' it?", "Must one diagonal cut it into two 'equal' triangles?", when { ARMS.any { Tray.kept(it, facts) } -> "Think of two arms that lean 'towards' each other."; KITES.any { Tray.kept(it, facts) } -> "Could a 'kite' keep these signs too?"; sure -> "After half a turn, must it land on 'itself'?"; else -> "Can one side swing round while the signs 'stay' true?" })
    private companion object { /** Two arms leaning together, and a kite, each both ways round: known shapes that keep many a promise. */ val ARMS = listOf(listOf(P(0, 0), P(10, 0), P(7, 5), P(3, 5)), listOf(P(0, 0), P(3, 5), P(7, 5), P(10, 0))); val KITES = listOf(listOf(P(4, -5), P(0, 0), P(4, 5), P(10, 0)), listOf(P(0, 0), P(4, 5), P(10, 0), P(4, -5))) }
}
/** Three dots of a parallelogram: where is the fourth? [all]: every place it could be. */
internal class Fourth(val a: P, val b: P, val c: P, val all: Boolean) : Q(Fam.FOURTH, if (all) 3 else 2, 0.30 + (if (listOf(a to b, b to c, a to c).none { (s, e) -> s.x == e.x || s.y == e.y }) 0.15 else 0.0) + if (all) 0.20 else 0.0) {
    val places = listOf(a + c - b, a + b - c, b + c - a)
    override val answer = if (all) write(places) else write(places.take(1))
    override val bugAnswers = if (all) mapOf(Bug.ONE to write(places.take(1))) else emptyMap()
    override fun say(depth: Int) = if (all) "A fourth bead makes a 'parallelogram'. Tap 'every' place it could go." else "ABCD must be a 'parallelogram', in that order. Tap the place for 'D'."
    override val hints = if (all) listOf("Any two of the beads could be 'opposite' corners.", "Spin one bead over the 'middle' of the other two.") else listOf("D is opposite 'B'.", "From A, take the same steps as from B to 'C'.")
    companion object { /** Seven spots a side: on a phone 360 dp wide each has its own 50 dp to be tapped. */ const val SIZE = 7; fun write(ps: Collection<P>) = ps.map { it.x.toInt() to it.y.toInt() }.sortedWith(compareBy({ it.first }, { it.second })).joinToString(" ") { "${it.first},${it.second}" } }
}
/** A line across a triangle standing on AB. [b] is AB; M is the middle of CA. */
internal class Half(val b: Int, val ask: Ask, val marsh: Boolean = false) : Q(Fam.HALF, 3, 0.30 + when (ask) { Ask.TAPE -> 0.0; Ask.BASE -> 0.10; Ask.MOVED -> 0.10; Ask.UNEVEN -> 0.20 }) {
    enum class Ask { TAPE, BASE, MOVED, UNEVEN }
    val m = b / 2; val gone = if (marsh) "marsh" else "hill"
    override val answer = when (ask) { Ask.TAPE, Ask.MOVED -> "$m"; Ask.BASE -> "$b"; Ask.UNEVEN -> CANT }
    override val bugAnswers = when (ask) { Ask.MOVED -> mapOf(Bug.TALLER to "$b"); Ask.UNEVEN -> mapOf(Bug.ANY to "$m"); else -> emptyMap() }
    override fun say(depth: Int) = when (ask) { Ask.TAPE -> if (depth <= 2) "A to B is $b m. How long is the tape between the 'half-way' pegs?" else "M and N are 'middles' of CA and CB. AB is $b m: how long is 'MN'?"; Ask.BASE -> if (depth <= 2) "The tape between the 'half-way' pegs is $m m. How far is A from 'B'?" else "M and N are 'middles' of CA and CB. MN is $m m: how long is 'AB'?"
        Ask.MOVED -> "Go 'twice as far' back and peg half-way again. How long is the tape?"; Ask.UNEVEN -> "M is 'half-way' to A, but N is only 'somewhere'. How long is MN?" }
    override val hints = when (ask) { Ask.UNEVEN -> listOf("If N slides along its line, does the tape change?", "Has anyone said that N is 'half-way'?"); Ask.MOVED -> listOf("The pegs are half-way again, but half-way to 'what'?", "Did A or B move?"); else -> listOf("How 'many' such tapes would reach from A to B?", "Spin the triangle at C half a turn about N: what shape is it now?") }
}
/** A cloth of the game. With [k] = 1: find every spot for one more bead. */
internal class Sew(val cloth: Cloth, val k: Int, val doubt: Boolean = false) : Q(Fam.SEW, 3, 0.25 + 0.12 * k + if (doubt) 0.10 else 0.0) {
    val can = k == 1 || Sewing.fewest(cloth) != null
    /** For one bead there is one right answer: all its spots. For more, any beads that work are right, and this is one such set. */
    override val answer: String = if (k == 1) write(Sewing.open(cloth.beads, bits(cloth.knots)).spots()) else if (can) write(Sewing.answers(cloth, Sewing.fewest(cloth)!!).first()) else "can't"
    override val bugAnswers = if (k == 1) mapOf(Bug.ONE to write(cloth.beads.let { (a, b, c) -> listOfNotNull(Sewing.spun(b, a, c)) })) else emptyMap()
    override fun say(depth: Int) = if (k == 1) "Tap 'every' spot where one more bead makes a 'parallelogram'." else "Fill the ${if (cloth.marks.size > 1) "'${cloth.marks.size}' flowers" else "'flower'"}. Each new bead must finish a 'parallelogram'."
    fun right(laid: List<Int>) = if (k == 1) laid.toSet() == Sewing.open(cloth.beads, bits(cloth.knots)).spots().toSet() else Sewing.fills(cloth, laid)
    override val hints = listOf("Spin one bead over the 'middle' of two others.", "Beads that stand 'far apart' throw a bead a long way.")
    companion object { fun write(ss: Collection<Int>) = ss.sorted().joinToString(" ") { "${across(it)},${up(it)}" } }
}
/** Transfer: the lap round the middles of a field's four sides, from its two crossing paths. */
internal class Lap(val p: Int, val r: Int) : Q(Fam.HALF, 3, 0.6) {
    override val answer = "${p + r}"; override val bugAnswers = emptyMap<String, String>()
    override fun say(depth: Int) = "How long is the red lap, round the 'middles' of the four sides?"
}
/** Transfer: the place where a field's two cross paths meet, when its fourth corner is under water. */
internal class Flood : Q(Fam.HALVES, 2, 0.45) {
    override val answer = "middle"; override val bugAnswers = emptyMap<String, String>()
    override fun say(depth: Int) = "D of this parallelogram is under water. Where do its diagonals 'cross'?"
}

internal object Make {
    private class Way(val family: String, val difficulty: Double, val make: (Random, World) -> Q)
    private fun load(r: Random, w: World) = when (w.pick(r, listOf(Life.SHOP, Life.PHONE, Life.MUSIC, Life.TRAVEL, Life.BUILD, Life.ART))) { Life.PHONE -> Load.LAMP; Life.MUSIC -> Load.MIC; Life.TRAVEL -> Load.WIPER; Life.BUILD -> Load.SHELF; else -> Load.BEADS }
    fun lean(r: Random, wide: Boolean, odd: Boolean, w: World = World()): Lean { val x = if (odd) generateSequence { r.nextInt(6, 65) }.first { it % 5 != 0 } else 5 * r.nextInt(2, 13); return Lean(x, wide, load(r, w)) }
    fun other(r: Random, next: Boolean, slant: Double = 0.5): Other { val a = generateSequence { r.nextInt(25, 156) }.first { it !in 80..100 }; return Other(a, if (next) (if (r.nextBoolean()) 'B' else 'D') else 'C', slant) }
    fun halves(r: Random, ask: String, slant: Double = 0.5): Halves { val p = r.nextInt(3, 41); val q = generateSequence { p * (0.45 + 1.5 * r.nextDouble()) }.first { abs(it / p - 1) > 0.22 && it >= 2 }; return Halves(p, Math.round(q).toInt().let { if (it == p) p + 1 + p / 3 else it }, ask, slant) }
    fun part(r: Random, find: Boolean, slant: Double = 0.5): Part { while (true) { val p = r.nextInt(16, 90); val s = r.nextInt(16, 90); if (p + s !in 40..140 || p + s in 86..94 || abs(p - s) < 8) continue; val q = Part(p, s, find, slant); if (maxOf(q.ab, q.ad) / minOf(q.ab, q.ad) !in 1.25..2.8) continue; if (find && (p + s) % 2 != 0) continue; return q } }
    fun must(r: Random, n: Int, sure: Boolean, drawn: Boolean): Must = /* A parallelogram whose threads are equal is a rectangle, and drawing one would tell too much. */
        (if (n == 1) Promise.entries.map { setOf(it) } else Tray.PAIRS.filter { Tray.must(it) == sure }).filter { !drawn || Promise.THREADS !in it }.random(r).let { Must(it, drawn) }
    fun fourth(r: Random, all: Boolean, slant: Boolean): Fourth { while (true) { val (a, b, c) = List(3) { P(r.nextInt(Fourth.SIZE), r.nextInt(Fourth.SIZE)) }; if (abs((b - a) cross (c - a)) < 4 || listOf(a far b, b far c, a far c).any { it < 1.9 || it > 6 }) continue; val level = listOf(a to b, b to c, a to c).any { (s, e) -> s.x == e.x || s.y == e.y }; if (level == slant) continue
        val q = Fourth(a, b, c, all); if ((if (all) q.places else q.places.take(1)).all { it.x in 0.0..Fourth.SIZE - 1.0 && it.y in 0.0..Fourth.SIZE - 1.0 }) return q } }
    fun half(r: Random, ask: Half.Ask, w: World = World()): Half = Half((if (r.nextInt(3) == 0) 2 * r.nextInt(20, 40) else 20 * r.nextInt(4, 21)), ask, w.pick(r, listOf(Life.BUILD, Life.FARM, Life.NATURE)) != Life.BUILD)
    fun sew(r: Random, k: Int, doubt: Boolean = false): Sew = Sew(if (doubt && r.nextInt(2) == 0) Sewing.never(r) else Sewing.make(k, r), k, doubt)

    private val WAYS: List<Way> = buildList { val on = listOf(0.0, 0.5, 1.0)
        for (wide in listOf(false, true)) for (odd in listOf(false, true)) add(Way(Fam.LEAN, 0.10 + (if (wide) 0.1 else 0.0) + if (odd) 0.1 else 0.0) { r, w -> lean(r, wide, odd, w) })
        for (next in listOf(false, true)) for (s in on) add(Way(Fam.OTHER, 0.15 + (if (next) 0.1 else 0.0) + 0.15 * s) { r, _ -> other(r, next, s) })
        for ((ask, d) in listOf("MC" to 0.2, "AC" to 0.3, "BD" to 0.4)) for (s in on) add(Way(Fam.HALVES, d + 0.1 * s) { r, _ -> halves(r, ask, s) })
        for (find in listOf(false, true)) for (s in on) add(Way(Fam.CORNER, 0.3 + (if (find) 0.15 else 0.0) + 0.1 * s) { r, _ -> part(r, find, s) })
        for (n in 1..2) for (sure in listOf(false, true)) for (drawn in listOf(false, true)) if (n == 2 || !sure) add(Way(Fam.MUST, 0.4 + 0.1 * (n - 1) + (if (sure) 0.0 else 0.15) + if (drawn) 0.0 else 0.1) { r, _ -> must(r, n, sure, drawn) })
        for (all in listOf(false, true)) for (slant in listOf(false, true)) add(Way(Fam.FOURTH, 0.3 + (if (slant) 0.15 else 0.0) + if (all) 0.2 else 0.0) { r, _ -> fourth(r, all, slant) })
        for (a in Half.Ask.entries) add(Way(Fam.HALF, when (a) { Half.Ask.TAPE -> 0.3; Half.Ask.UNEVEN -> 0.5; else -> 0.4 }) { r, w -> half(r, a, w) })
        for (k in 1..4) add(Way(Fam.SEW, 0.25 + 0.12 * k) { r, _ -> sew(r, k) }); add(Way(Fam.SEW, 0.83) { r, _ -> sew(r, 4, true) }) }
    /** A question near [want]: first a family that has one about so hard, then one of its ways. */
    fun near(r: Random, want: Double, w: World = World()): Q { val low = WAYS.minOf { abs(it.difficulty - want) }; val fit = WAYS.filter { abs(it.difficulty - want) <= maxOf(0.075, low + 0.06) }; val fam = fit.map { it.family }.distinct().random(r)
        val of = fit.filter { it.family == fam }; val ws = of.map { exp(-abs(it.difficulty - want) / 0.05) }; var x = r.nextDouble() * ws.sum(); for ((i, v) in ws.withIndex()) { x -= v; if (x <= 0) return of[i].make(r, w) }; return of.last().make(r, w) }
    fun of(family: String, r: Random, w: World = World()): Q = WAYS.filter { it.family == family }.random(r).make(r, w)
    /** A question on which the wrong idea [bug] gives a wrong answer. */
    fun check(bug: String, r: Random, w: World = World()): Q = when (bug) { Bug.LEANS -> lean(r, r.nextBoolean(), false, w); Bug.NEXT -> other(r, true); Bug.HALVED -> part(r, false); Bug.THREADS -> halves(r, "BD"); Bug.TWO -> must(r, 2, false, true); Bug.ONE -> fourth(r, true, false); Bug.TALLER -> half(r, Half.Ask.MOVED, w); else -> half(r, Half.Ask.UNEVEN, w) }
}

/** The corner D that some answer of someone's would need, and so on, drawn only to show that it does not fit. */
internal fun crossing(ps: List<P>) = meet(ps[0], ps[2], ps[1], ps[3]) ?: middle(ps)
