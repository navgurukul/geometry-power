package org.navgurukul.geometry.g37

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Problem
import kotlin.math.abs
import kotlin.random.Random

// The six families of questions. Every answer, and what each wrong rule would say, is worked out by the model.

internal object Bug { const val LOOKS = "looks-so"; const val SEEN = "nothing-seen"; const val SELF = "holds-itself"; const val REASON = "right-so-proved"; const val REVERSE = "wrong-way-round"; const val EVERY = "every-stone"; const val AGAIN = "check-again"
    val ALL = listOf(LOOKS, SEEN, SELF, REASON, REVERSE, EVERY, AGAIN) }

/** How a line of a proof says it is known. The last two name the same reason aloud: only one of them may. */
internal enum class How { GIVEN, SEEN, LOOKS, STEP }
/** One line of a proof. */
internal data class Line(val fact: Int, val how: How, val br: Br? = null, val legs: List<Int> = emptyList()) {
    /** True when this line stands, given [given] and the lines [above] it. */
    fun good(m: Model, given: Collection<Int>, above: Collection<Int>) = when (how) { How.GIVEN -> fact in given; How.SEEN -> fact == m.seen; How.LOOKS -> false; How.STEP -> br!!.holds && legs.all { it in above } && m.rule(fact, br, legs) != null }
    /** The same for a line that names its bracket and not its legs: any legs above will do. */
    fun works(m: Model, given: Collection<Int>, above: Collection<Int>) = if (how != How.STEP) good(m, given, above) else br!!.holds && m.rules.any { it.out == fact && it.br == br && it.legs.all { l -> l in above } } }
/** The number of the first line that does not stand, from 1, or null. */
internal fun firstBad(m: Model, given: Collection<Int>, lines: List<Line>): Int? = lines.indices.firstOrNull { i -> !lines[i].good(m, given, lines.take(i).map { it.fact }) }?.plus(1)
/** Why a line says it is so. */
internal fun Line.why() = when (how) { How.GIVEN -> "given"; How.SEEN, How.LOOKS -> "from the picture"; How.STEP -> br!!.code }

internal sealed class Q(final override val family: String, level: Double, val stage: Int, val guess: Double) : Problem { final override val difficulty = level.coerceIn(0.0, 1.0); abstract val cast: Cast; abstract val words: Boolean; open val look: Look? get() = if (words) null else cast.look() }
/** Wrong rules that say the same as the truth here tell us nothing. */
private fun wrong(answer: String, vararg says: Pair<String, String?>): Map<String, String> = says.filter { it.second != null && it.second != answer }.associate { it.first to it.second!! }

/** Which of these are certain? */
/** [like]: for a yes or no about one claim, the wrong rule that a wrong yes comes from. */
internal class Certain(override val cast: Cast, val given: List<Int>, val facts: List<Int>, more: Double = 0.0, like: String? = null) : Q("what-stands", 0.15 + more, 2, 1 / 32.0) { private val m = cast.model; override val words get() = false
    val right = facts.filter { m.stands(maskOf(given), it) }; override val answer = say(right); fun say(xs: Collection<Int>) = xs.sorted().joinToString("; ") { cast.said[it] }.ifEmpty { "none" }
    override val bugAnswers = if (like != null) wrong(answer, like to say(facts)) else wrong(answer, Bug.LOOKS to say(facts), Bug.SEEN to say(facts.filter { it in given })) }

/** Pick a bracket and its legs for [plank]. */
internal class Legs(override val cast: Cast, val plank: Int, val brackets: List<Br>, val facts: List<Int>, override val words: Boolean, val rule: Rule) : Q("which-legs", 0.25 + 0.08 * (rule.legs.size - 1) + 0.05 * (facts.size - 4) + (if (words) 0.15 else 0.0), 3, if (brackets.size > 1) 0.08 else 0.12) { private val m = cast.model
    fun say(br: Br, legs: Collection<Int>) = br.code + ": " + legs.sorted().joinToString("; ") { cast.said[it] }
    override val answer = say(rule.br, rule.legs)
    /** Any set of legs that truly holds the plank with this bracket, in whatever order they were taken. "AD ⟂ BC" serves as the equal corner it makes. */
    fun found(br: Br, legs: List<Int>): Rule? { val l = legs.map { m.goes(it, Need.CORNER) ?: it }; return listOf(legs, l).firstNotNullOfOrNull { s -> m.rule(plank, br, s) ?: (if (br == Br.ASA) m.rule(plank, Br.AAS, s) else if (br == Br.AAS) m.rule(plank, Br.ASA, s) else null) } }
    fun right(br: Br, legs: List<Int>) = br.holds && found(br, legs) != null
    /** Which socket each leg stands in: one that takes it if there is one, and the rest where there is room. */
    fun seats(br: Br, legs: List<Int>): List<Int?> { val out = arrayOfNulls<Int>(br.needs.size); val rest = legs.filter { f -> val i = br.needs.indices.firstOrNull { out[it] == null && m.goes(f, br.needs[it]) != null }; if (i != null) out[i] = f; i == null }; for (f in rest) out.indexOfFirst { it == null }.let { if (it >= 0) out[it] = f }; return out.toList() }
    override val bugAnswers = wrong(answer, Bug.REASON to brackets.firstOrNull { !it.holds }?.let { b -> m.rules.singleOrNull { it.out == plank && it.br == b && it.legs.all { l -> l in facts } }?.let { say(b, it.legs) } }, Bug.REVERSE to TURNED[rule.br]?.takeIf { it in brackets }?.let { say(it, rule.legs) }) }
/** A bracket and the same one the wrong way round. */
internal val TURNED = mapOf(Br.ALT to Br.ALT_BACK, Br.ALT_BACK to Br.ALT, Br.ISO to Br.ISO_BACK, Br.ISO_BACK to Br.ISO)

internal enum class Spoil(val bug: String?) { NONE(null), LOOKS(Bug.LOOKS), LOOP(Bug.SELF), REASON(Bug.REASON), REVERSE(Bug.REVERSE) }
/** Which line of this proof is only paint? */
internal class Painted(override val cast: Cast, val given: List<Int>, val lines: List<Line>, val spoil: Spoil) : Q("find-paint", 0.35 + 0.05 * (lines.size - 3) + (if (spoil == Spoil.LOOP) 0.1 else 0.0) + (if (spoil == Spoil.NONE) 0.1 else 0.0), 3, 1.0 / (lines.size + 1)) { override val words get() = false; val top = lines.last().fact
    val bad = firstBad(cast.model, given, lines); fun say(i: Int?) = i?.let { "line $it" } ?: "none"; override val answer = say(bad)
    private val noSeen = lines.indexOfFirst { it.how == How.SEEN }.takeIf { it >= 0 }?.plus(1)
    override val bugAnswers = wrong(answer, *listOfNotNull(spoil.bug?.let { it to "none" }, noSeen?.let { Bug.SEEN to say(minOf(it, bad ?: 99)) }).toTypedArray())
    fun legs(i: Int) = lines[i].legs.map { l -> lines.indexOfFirst { it.fact == l } + 1 }.sorted() }

/** Lay a proof from a tray of lines. [bare]: the lines do not say their reasons. */
internal class Build(override val cast: Cast, val given: List<Int>, val top: Int, val proof: List<Rule>, val cards: List<Line>, val bare: Boolean) : Q("build-up", 0.3 + 0.1 * (proof.size - 1) + (if (cards.any { it.how == How.SEEN }) 0.1 else 0.0) + (if (bare) 0.1 else 0.0), 4, 0.02) { private val m = cast.model; override val words get() = false
    fun say(ls: List<Line>) = ls.sortedBy { it.fact * 100 + (it.br?.ordinal ?: 0) }.joinToString("; ") { cast.said[it.fact] + " (${it.why()})" }.ifEmpty { "nothing" }
    /** The first laid line that nothing holds, from 0, or null. */
    fun firstLoose(laid: List<Line>): Int? = laid.indices.firstOrNull { i -> !laid[i].works(m, given, given + laid.take(i).map { it.fact }) }
    fun right(laid: List<Line>) = laid.any { it.fact == top } && firstLoose(laid) == null
    /** What is written down: the lines, and whether their order was the trouble. */
    fun given(laid: List<Line>): String { val s = say(laid); return if (!right(laid) && s == answer) "out of order: $s" else s }
    private val good = cards.filter { c -> c.how == How.SEEN && proof.any { c.fact in it.legs } || c.how == How.STEP && proof.any { it.out == c.fact && it.br == c.br } }
    override val answer = say(good)
    private fun with(bug: Line?, old: (Line) -> Boolean) = bug?.let { b -> say(good.map { if (old(it)) b else it }) }
    override val bugAnswers = if (bare) emptyMap() else wrong(answer, Bug.SELF to with(cards.firstOrNull { it.how == How.STEP && top in it.legs }) { it.fact == m.twins }, Bug.REVERSE to cards.firstOrNull { c -> c.br != null && good.any { it.fact == c.fact && TURNED[it.br] == c.br } }?.let { c -> with(c) { it.fact == c.fact } }) }

/** Which of these stones can be spared? */
internal class Spare(override val cast: Cast, val stones: List<Int>, val top: Int, override val words: Boolean) : Q("may-go", 0.4 + 0.1 * (stones.size - 3) + (if (cast.model.spares(stones, top).size != 1) 0.1 else 0.0) + (if (words) 0.1 else 0.0), 3, 1.0 / (1 shl stones.size)) {
    val spare = cast.model.spares(stones, top); fun say(xs: Collection<Int>) = xs.sorted().joinToString("; ") { cast.said[it] }.ifEmpty { "none" }; override val answer = say(spare); override val bugAnswers = wrong(answer, Bug.EVERY to "none") }
internal fun Model.spares(stones: List<Int>, top: Int) = stones.filter { stands(maskOf(stones - it), top) }

/** A new figure: how it lies, and what is marked as given on it. */
internal class Fresh(val ps: List<P>, val put: Cast, val marks: List<Int>)
/** The proof is done. On which of these new figures is its top certain too? */
internal class Anew(override val cast: Cast, val stones: List<Int>, val top: Int, val cards: List<Fresh>, val thin: Boolean) : Q("new-one", 0.25 + (if (cards.any { it.marks.size < stones.size && cast.model.measure(it.ps).off[top] < Model.NEAR }) 0.15 else 0.0) + (if (thin) 0.1 else 0.0), 2, 1.0 / 16) { private val m = cast.model; override val words get() = false; override val look get() = cards[0].put.look(cards[0].ps)
    val right = cards.indices.filter { m.stands(maskOf(cards[it].marks), top) }; fun say(xs: Collection<Int>) = xs.sorted().joinToString(", ") { "${it + 1}" }.ifEmpty { "none" }; override val answer = say(right)
    override val bugAnswers = wrong(answer, Bug.AGAIN to "none", Bug.LOOKS to say(cards.indices.filter { m.measure(cards[it].ps).off[top] < Model.NEAR })) }

internal object Make {
    /** Where the triangles of a figure are named without a picture. */
    fun told(c: Cast) = c.call(when (c.model.id) { "kite", "lean" -> "ABCD has four sides, and AC is drawn."; "tent" -> "Triangle ABC has D on BC, and AD is drawn."; "wings" -> "In triangle ABC, D is on AB and E is on AC, with BE and CD drawn."; "posts" -> "Triangles ABC and DCB share the side BC."; else -> "Straight lines AD and BC cross at M." })
    private inline fun <T> tries(n: Int = 200, f: () -> T?): T? { repeat(n) { f()?.let { return it } }; return null }

    fun certain(rng: Random, look: Look, models: List<Model> = Model.ALL, bug: String? = null): Certain? = tries { val m = models.random(rng); val given = m.stones.shuffled(rng).take(1 + rng.nextInt(2)); val from = maskOf(given); val pool = (m.stones - given.toSet()).filter { m.known(from, it) }.shuffled(rng); if (pool.size < 5 - given.size - 1) return@tries null
        val seen = rng.nextInt(3) > 0; val facts = (given + (if (seen) listOf(m.seen) else emptyList()) + pool).take(5); val two = facts.count { !m.stands(from, it) }; if (facts.size < 5 || two == 0) return@tries null
        Certain(Cast.of(m, look, rng), given, facts.shuffled(rng), (if (two >= 2) 0.1 else 0.0) + (if (seen) 0.1 else 0.0) + (if (m.points.length > 4) 0.15 else 0.0)).takeIf { bug == null || bug in it.bugAnswers } }

    fun legs(rng: Random, look: Look, bug: String? = null, words: Boolean = rng.nextInt(3) == 0): Legs? = tries { val m = Model.ALL.random(rng); val r = m.rules.filter { it.br.holds && it.br != Br.PARTS && it.br != Br.THIRD && it.br != Br.TOPS && it.br != Br.HALVES && it.out in m.stones + m.twins && it.legs.all { l -> l in m.stones || l == m.seen } }.randomOrNull(rng) ?: return@tries null
        val back = TURNED[r.br]; val fake = (listOf(Br.AAA, Br.SSA)).filter { b -> r.br.twins && m.rules.count { it.out == r.out && it.br == b && it.legs.all { l -> l in m.stones || l == m.seen } } > 0 }.randomOrNull(rng)
        if (bug == Bug.REASON && fake == null || bug == Bug.REVERSE && back == null) return@tries null
        val decoy = if (r.br.twins && (bug == Bug.REASON || rng.nextBoolean())) fake else back; val brs = listOfNotNull(r.br, decoy).sortedBy { it.ordinal }
        val more = if (decoy != null && !decoy.holds) m.rules.filter { it.out == r.out && it.br == decoy && it.legs.all { l -> l in m.stones || l == m.seen } }.minByOrNull { (it.legs - r.legs.toSet()).size }!!.legs else emptyList()
        val need = (r.legs + more).distinct(); val n = maxOf(need.size, 4 + rng.nextInt(3)).coerceAtMost(6); val rest = (m.stones + m.seen - need.toSet() - r.out).shuffled(rng); val facts = (need + rest).take(n); if (facts.size < 4) return@tries null
        Legs(Cast.of(m, look, rng), r.out, brs, facts.sorted(), words, r).takeIf { bug == null || bug in it.bugAnswers } }

    private fun lines(m: Model, given: List<Int>, proof: List<Rule>): List<Line> { val used = proof.flatMap { it.legs }.toSet(); return given.filter { it in used }.map { Line(it, How.GIVEN) } + (if (m.seen in used) listOf(Line(m.seen, How.SEEN)) else emptyList()) + proof.map { Line(it.out, How.STEP, it.br, it.legs) } }
    /** Three to six lines, with what went wrong in them. */
    fun painted(rng: Random, look: Look, spoil: Spoil = Spoil.entries.random(rng)): Painted? = tries(400) { val m = Model.ALL.random(rng); val open = m.stones + m.seen
        val (given, ls) = when (spoil) {
            Spoil.LOOP -> { val r = m.rules.filter { it.out == m.twins && it.br.holds && it.legs.any { l -> l in m.stones && m.rules.any { p -> p.out == l && p.br == Br.PARTS && p.legs == listOf(m.twins) } } && it.legs.all { l -> l in open } }.randomOrNull(rng) ?: return@tries null; val top = r.legs.filter { l -> l in m.stones && m.rules.any { it.out == l && it.br == Br.PARTS && it.legs == listOf(m.twins) } }.random(rng); val given = r.legs.filter { it != top && it in m.stones }; if (given.isEmpty() || !m.known(maskOf(given), top)) return@tries null
                given to given.map { Line(it, How.GIVEN) } + (if (m.seen in r.legs) listOf(Line(m.seen, How.SEEN)) else emptyList()) + Line(m.twins, How.STEP, r.br, r.legs) + Line(top, How.STEP, Br.PARTS, listOf(m.twins)) }
            Spoil.REASON -> { val r = m.rules.filter { it.out == m.twins && !it.br.holds && it.legs.all { l -> l in open } }.randomOrNull(rng) ?: return@tries null; val given = r.legs.filter { it in m.stones }; val top = m.rules.filter { it.br == Br.PARTS && it.legs == listOf(m.twins) && it.out in m.stones && it.out !in given }.randomOrNull(rng)?.out ?: return@tries null; if (m.stands(maskOf(given), top) || !m.known(maskOf(given), top)) return@tries null
                given to given.map { Line(it, How.GIVEN) } + (if (m.seen in r.legs) listOf(Line(m.seen, How.SEEN)) else emptyList()) + Line(m.twins, How.STEP, r.br, r.legs) + Line(top, How.STEP, Br.PARTS, listOf(m.twins)) }
            else -> { val top = m.stones.random(rng); val given = (m.stones - top).shuffled(rng).take(2 + rng.nextInt(2)); val proof = m.prove(maskOf(given), top) ?: return@tries null; if (proof.isEmpty()) return@tries null; val used = given.filter { g -> proof.any { g in it.legs } }; val ls = lines(m, used, proof)
                when (spoil) { Spoil.NONE -> used to ls
                    Spoil.REVERSE -> { val i = ls.indices.filter { TURNED[ls[it].br] != null }.randomOrNull(rng) ?: return@tries null; used to ls.mapIndexed { k, l -> if (k == i) l.copy(br = TURNED[l.br]) else l } }
                    else -> { val g = used.shuffled(rng).firstOrNull { g -> val left = maskOf(used - g); used.size > 1 && !m.stands(left, g) && m.known(left, g) && !m.stands(left, top) } ?: return@tries null; (used - g) to ls.map { if (it.fact == g) Line(g, How.LOOKS) else it }.let { x -> x.filter { it.how == How.GIVEN } + x.filter { it.how == How.LOOKS || it.how == How.SEEN }.shuffled(rng) + x.filter { it.how == How.STEP } } } } } }
        if (ls.size !in 3..6 || ls.map { it.fact }.toSet().size != ls.size) return@tries null; Painted(Cast.of(m, look, rng), given, ls, spoil) }

    fun build(rng: Random, look: Look, steps: Int = 1 + rng.nextInt(4), bug: String? = null, bare: Boolean = rng.nextInt(3) == 0): Build? = tries(400) { val m = Model.ALL.random(rng); val top = m.stones.random(rng); val some = (m.stones - top).shuffled(rng).take(2 + rng.nextInt(2)); val proof = m.prove(maskOf(some), top) ?: return@tries null; if (proof.size != steps || proof.any { it.out in some }) return@tries null; val given = some.filter { g -> proof.any { g in it.legs } }; val from = maskOf(given)
        val good = lines(m, given, proof).filter { it.how != How.GIVEN }; val decoys = ArrayList<Line>()
        if (proof.any { it.out == m.twins }) m.rules.filter { it.out == m.twins && it.br.holds && it.br != proof.first { p -> p.out == m.twins }.br && top in it.legs && it.legs.all { l -> l == top || l in given || l == m.seen } }.randomOrNull(rng)?.let { decoys += Line(it.out, How.STEP, it.br, it.legs) }
        good.filter { TURNED[it.br] != null }.randomOrNull(rng)?.let { decoys += it.copy(br = TURNED[it.br]) }
        (m.stones - given.toSet() - top).filter { !m.stands(from, it) && m.known(from, it) }.randomOrNull(rng)?.let { decoys += Line(it, How.LOOKS) }
        if (decoys.isEmpty()) return@tries null; val cards = (good + decoys.shuffled(rng).take(if (bare) 1 else 2)).let { c -> if (bare) c.distinctBy { it.fact } else c }; if (cards.size > 6 || cards.size == good.size) return@tries null
        Build(Cast.of(m, look, rng), given, top, proof, cards.shuffled(rng), bare).takeIf { bug == null || bug in it.bugAnswers } }
    /** Reasons to choose from for a bare line: the true one and two more, of which at least one does not hold here. */
    fun reasons(q: Build, l: Line, rng: Random): List<Br> { val m = q.cast.model; val all = m.rules.filter { it.out == l.fact }.map { it.br }.distinct(); val more = (all + Br.entries.filter { it.twins == (l.fact == m.twins) && it != Br.THIRD && it != Br.TOPS && it != Br.HALVES }).filter { it != l.br }.distinct().shuffled(rng)
        val up = m.facts.indices.filter { m.stands(maskOf(q.given), it) }; val some = (listOfNotNull(l.br, TURNED[l.br]) + more).distinct(); val three = some.take(3); fun holds(b: Br) = Line(l.fact, How.STEP, b).works(m, q.given, up)
        return (if (three.all(::holds)) three.take(2) + some.first { !holds(it) } else three).shuffled(rng) }

    fun spare(rng: Random, look: Look, n: Int = 3 + rng.nextInt(2), bug: String? = null, words: Boolean = rng.nextInt(3) == 0): Spare? = tries(400) { val m = Model.ALL.random(rng); val top = m.stones.random(rng); val s = (m.stones - top).shuffled(rng).take(n); if (s.size < n || !m.stands(maskOf(s), top) || s.any { !m.known(maskOf(s - it), top) } || s.any { m.stands(maskOf(s - it), it) && m.stands(maskOf(listOf(it)), top) }) return@tries null; val c = m.spares(s, top).size; if (c == n || c == 0 && rng.nextInt(3) > 0) return@tries null
        Spare(Cast.of(m, look, rng), s.sorted(), top, words).takeIf { bug == null || bug in it.bugAnswers } }

    fun anew(rng: Random, look: () -> Look, bug: String? = null): Anew? = tries { val m = Model.ALL.random(rng); val top = m.stones.random(rng); val proof = (m.stones - top).shuffled(rng).take(2); val from = maskOf(proof); if (!m.stands(from, top) || proof.any { m.stands(bit(it), top) }) return@tries null; val hard = rng.nextBoolean(); val thin = rng.nextInt(3) == 0
        val names = Cast.of(m, look(), rng); if (names.marks(proof).size < 2) return@tries null
        fun posed(ps: List<P>) = Cast.like(names, ps, if (thin) look().copy(upsideDown = 1.0, tilt = 1.0) else look(), rng)
        val cards = List(4) { i -> val marks = if (i < 1 + rng.nextInt(1, 3) && i < 2 || i == 0) proof else proof - proof.random(rng); val full = marks.size == 2; val ps = if (full || hard && i == 3) m.other(rng) else m.bend(maskOf(marks), top)?.ps ?: return@tries null; Fresh(ps, posed(ps), marks) }
        if (cards.any { !m.known(maskOf(it.marks), top) } || cards.all { it.marks.size == 2 }) return@tries null; Anew(names, proof.sorted(), top, cards.shuffled(rng), thin).takeIf { bug == null || bug in it.bugAnswers } }

    /** A fresh question that this wrong rule gets wrong. */
    fun forBug(rng: Random, look: () -> Look, bug: String): Q { fun one(): Q? = when (bug) { Bug.LOOKS, Bug.SEEN -> certain(rng, look(), bug = bug); Bug.SELF -> painted(rng, look(), Spoil.LOOP); Bug.REASON -> painted(rng, look(), Spoil.REASON); Bug.REVERSE -> legs(rng, look(), bug, false); Bug.EVERY -> spare(rng, look(), 3, bug, false); else -> anew(rng, look, bug) }
        while (true) one()?.let { return it } }
    /** One of several fresh ones, as near as can be to [want]. */
    fun near(rng: Random, want: Double, look: () -> Look = { org.navgurukul.geometry.core.learn.Sight.fresh().next(rng, 0.55) }): Q { val all = ArrayList<Q>(); val l = look(); repeat(2) { all += listOfNotNull(certain(rng, l), legs(rng, l), painted(rng, l), build(rng, l), spare(rng, l), anew(rng, { l })) }; if (want > 0.62) repeat(3) { build(rng, l, 3 + rng.nextInt(2))?.let { all += it } }
        val best = all.minOf { abs(it.difficulty - want) }; return all.filter { abs(it.difficulty - want) <= best + 0.06 }.random(rng) }
}
