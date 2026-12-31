package org.navgurukul.geometry.core.geo

import org.navgurukul.geometry.core.math.Rat
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.round
import kotlin.math.sqrt
import kotlin.random.Random

/** Why a step is true. [small] ones are seen at a glance and do not count as steps of a proof. The last three sound like reasons but prove nothing ([sound] is false). Ids are permanent. */
enum class Reason(val id: String, val plain: String, val small: Boolean = false, val sound: Boolean = true) {
    GIVEN("given", "it is given", true), SEEN("seen", "the figure shows it", true), SHARED("shared", "it is the same piece in both", true), SAME("same", "both equal the same thing", true),
    SQUARE("square", "square-on lines make corners of 90°", true), MIDDLE("middle", "the middle point cuts a side into two equal parts", true), SUMS("sums", "adding and taking away equals"),
    STRAIGHT("straight", "corners on a straight line add to 180°"), STRAIGHT_BACK("straight-back", "corners that add to 180° make a straight line"), ACROSS("across", "corners across a crossing are equal"), ROUND("round", "corners round a point add to 360°"),
    CORRESPONDING("corresponding", "corners in the same place on parallel lines are equal"), ALTERNATE("alternate", "corners on opposite sides of a line crossing parallel lines are equal"), COINTERIOR("cointerior", "inside corners on the same side, between parallel lines, add to 180°"),
    CORRESPONDING_BACK("corresponding-back", "equal corners in the same place mean the lines are parallel"), ALTERNATE_BACK("alternate-back", "equal corners on opposite sides mean the lines are parallel"), COINTERIOR_BACK("cointerior-back", "inside corners that add to 180° mean the lines are parallel"),
    BOTH_PARALLEL("both-parallel", "lines parallel to the same line are parallel"), BOTH_SQUARE("both-square", "lines square-on to the same line are parallel"), SQUARE_ACROSS("square-across", "a line square-on to one parallel line is square-on to the other"), ONE_PARALLEL("one-parallel", "only one line through a point is parallel to another line"),
    TRIANGLE("triangle", "the corners of a triangle add to 180°"), OUTSIDE("outside", "an outside corner of a triangle equals the two far inside corners together"), POLYGON("polygon", "the corners of a shape with n sides add to (n − 2) × 180°"),
    EQUAL_SIDES("equal-sides", "corners facing equal sides of a triangle are equal"), EQUAL_CORNERS("equal-corners", "sides facing equal corners of a triangle are equal"),
    SSS("sss", "three sides match, so the triangles are the same"), SAS("sas", "two sides and the corner between them match, so the triangles are the same"), ASA("asa", "two corners and the side between them match, so the triangles are the same"),
    AAS("aas", "two corners and another side match, so the triangles are the same"), RHS("rhs", "both have a 90° corner, and the longest side and one more side match, so the triangles are the same"), MATCHING("matching", "matching parts of figures that are the same are equal"),
    AA("aa", "two corners match, so the triangles have the same shape"), SAS_LIKE("sas-like", "two sides grow by the same factor and the corner between them matches, so the triangles have the same shape"), SSS_LIKE("sss-like", "all three sides grow by the same factor, so the triangles have the same shape"),
    LIKE_CORNERS("like-corners", "matching corners of figures with the same shape are equal"), LIKE_SIDES("like-sides", "matching sides of figures with the same shape grow by the same factor"),
    SPLIT("split", "a line parallel to one side of a triangle cuts the other two in the same ratio"), SPLIT_BACK("split-back", "a line that cuts two sides of a triangle in the same ratio is parallel to the third"), BISECTOR("bisector", "a line that halves a corner of a triangle cuts the far side in the ratio of the other two"),
    MIDLINE("midline", "the line joining the middles of two sides is parallel to the third side and half as long"), MIDLINE_BACK("midline-back", "a line through the middle of one side, parallel to another, cuts the third side in half"),
    PARALLELOGRAM("parallelogram", "opposite sides are parallel, so it is a parallelogram"), PARALLELOGRAM_SIDES("parallelogram-sides", "opposite sides are equal, so it is a parallelogram"), PARALLELOGRAM_PAIR("parallelogram-pair", "one pair of sides is equal and parallel, so it is a parallelogram"),
    PARALLELOGRAM_CORNERS("parallelogram-corners", "opposite corners are equal, so it is a parallelogram"), PARALLELOGRAM_HALVES("parallelogram-halves", "the diagonals cut each other in half, so it is a parallelogram"),
    OPPOSITE_PARALLEL("opposite-parallel", "opposite sides of a parallelogram are parallel"), OPPOSITE_SIDES("opposite-sides", "opposite sides of a parallelogram are equal"), OPPOSITE_CORNERS("opposite-corners", "opposite corners of a parallelogram are equal"), DIAGONALS("diagonals", "diagonals of a parallelogram cut each other in half"),
    HALVING_LINE("halving-line", "a point on the square-on line through the middle is as far from one end as from the other"), HALVING_LINE_BACK("halving-line-back", "points as far from one end as from the other lie on the square-on line through the middle"),
    PYTHAGORAS("pythagoras", "in a triangle with a 90° corner, the two smaller squares add to the big one"), PYTHAGORAS_BACK("pythagoras-back", "the two smaller squares add to the big one, so the corner facing the longest side is 90°"),
    RADII("radii", "all points of a circle are as far from its centre"), ONE_DISTANCE("one-distance", "points as far from one centre lie on one circle"), CENTRE("centre", "the corner at the centre is twice the corner at the edge on the same arc"), SAME_ARC("same-arc", "corners at the edge on the same arc are equal"),
    HALF_CIRCLE("half-circle", "a corner in a half circle is 90°"), HALF_CIRCLE_BACK("half-circle-back", "the middle of the longest side of a triangle with a 90° corner is as far from all three corners"), CYCLIC("cyclic", "opposite corners of a four-sided shape in a circle add to 180°"),
    SAME_ARC_BACK("same-arc-back", "equal corners on the same side of a line put all four points on one circle"), CYCLIC_BACK("cyclic-back", "opposite corners that add to 180° put all four points on one circle"),
    CHORD("chord", "the square-on line from the centre cuts a chord in half"), CHORD_BACK("chord-back", "the line from the centre to the middle of a chord is square-on to it"), EQUAL_CHORDS("equal-chords", "equal chords make equal corners at the centre"), EQUAL_CHORDS_BACK("equal-chords-back", "equal corners at the centre make equal chords"),
    TANGENT("tangent", "a line just touching a circle is square-on to the radius there"), TANGENT_BACK("tangent-back", "a line square-on to a radius at its end just touches the circle"), EQUAL_TANGENTS("equal-tangents", "the two touching lines from a point are equally long"), TANGENT_CHORD("tangent-chord", "the corner between a touching line and a chord equals the corner at the edge on the other side"),
    SAME_LIKE("same-like", "triangles that are the same also have the same shape", true), SAME_SIZE("same-size", "triangles that are the same have the same area"), SAME_BASE("same-base", "triangles with equal bases and the same height have the same area"),
    SSA("ssa", "two sides and a corner that is not between them match", sound = false), AAA("aaa", "all three corners match, so the triangles are the same size", sound = false), LOOKS("looks", "it looks so in the figure", sound = false);

    companion object { val all: Set<Reason> = values().filter { it.sound }.toSet(); fun of(id: String) = values().firstOrNull { it.id == id } }
}

/** One line of a proof. [seen] is what was read from the figure without being given, such as "C and D are on the same side of AB". */
class Step(val fact: Fact, val reason: Reason, val from: List<Fact>, val seen: String? = null) { override fun toString() = "$fact, because ${reason.plain}" + (if (from.isEmpty()) "" else " [${from.joinToString("; ")}]") + (seen?.let { " (seen: $it)" } ?: "") }
/** A whole proof: [steps] in order, the last one the goal. [uses] are the given facts it rests on. */
class Route(val steps: List<Step>, val uses: List<Fact>) { /** Steps that count: small ones left out. */ val size = steps.count { !it.reason.small }; override fun toString() = steps.joinToString("\n") }

/** What the reasoner says about one step of a learner's proof. */
sealed class Judged {
    /** True, and it follows from what is on the table. [step] is the step in full, with anything read from the figure. */
    class Right(val step: Step?) : Judged()
    /** True, but [missing] has to be shown first. */
    class TrueNotYet(val missing: List<Fact>) : Judged()
    /** True and within reach, but for one of these reasons. */
    class WrongReason(val right: List<Reason>) : Judged()
    /** It need not be so: here everything given holds and this does not. [instead]: the nearest thing that is true, when there is one (corners matched in another order). */
    class False(val counterexample: Figure, val instead: Fact?) : Judged()
    /** Neither shown nor broken. Never tell a learner that it is wrong. */
    data object Unknown : Judged()
}

/**
 * Works out everything that follows from [given] in a figure, and why. Incidence that the figure was built with (points on a line, points on a circle) is read from it, and so is
 * who lies on which side of what, as schoolbooks do; every step tells what it read. Equal lengths, right angles, parallels and middles must be given: use `Reasoner(fig.facts(), fig)` for all the recipe promises.
 * Only lines that are drawn (or named in a fact) are reasoned about.
 */
class Reasoner(given: List<Fact>, figure: Figure, private val rules: Set<Reason> = Reason.all) {
    val given = given.distinct()
    /** The figure, nudged where needed so that everything given really holds in it. */
    val figure: Figure = if (this.given.all { it.holds(figure, 1e-7) }) figure else requireNotNull(figure.loose().fit(this.given + figure.rows() + figure.rings(), 80)?.loose()) { "No figure can have all of ${this.given}" }
    private val engines = HashMap<Set<Side>, Engine>()
    private val engine get() = engines.getOrPut(emptySet()) { Engine(this.given, figure, rules, emptySet()) }
    private fun known(f: Fact) = f.points().all { it in figure }
    /** The engine that also knows the sides [f] talks about, drawn or not. */
    private fun reach(f: Fact, more: Set<Side> = emptySet()): Engine { val extra = (needs(f) + more).filter { !engine.has(it) }.toSet(); return if (extra.isEmpty()) engine else engines.getOrPut(extra) { Engine(given, figure, rules, extra) } }
    private fun node(f: Fact) = if (known(f)) reach(f).let { e -> e.find(f)?.let { e to it } } else null

    /** Whether it follows from what is given. False means only that no proof was found. */
    fun follows(fact: Fact) = node(fact) != null
    /** Everything found, simplest first, leaving out what is given or merely seen. Ratios and sums of corners are not listed, but [follows] and [routes] know them. */
    fun facts(): List<Fact> = engine.told().map { it.fact }
    /** Up to [most] really different proofs, shortest first. */
    fun routes(goal: Fact, most: Int = 5): List<Route> = node(goal)?.let { (e, n) -> e.routes(n, most) }?.map { r -> r.steps.lastOrNull()?.let { t -> if (t.fact == goal) Route(r.steps.dropLast(1) + Step(goal, t.reason, t.from, t.seen), r.uses) else r } ?: r } ?: emptyList()
    /** Steps in the shortest proof found (0 when it is given or seen at a glance), or null when it does not follow. */
    fun depth(goal: Fact): Int? = routes(goal, 1).firstOrNull()?.size
    /** The next step towards [goal] for someone who has already shown [known]. Null when there is nothing left to show or no way there. */
    fun next(goal: Fact, known: List<Fact> = emptyList()): Step? { if (known.any { it == goal }) return null; val r = Reasoner(given + true_(known), figure, rules).routes(goal, 1).firstOrNull() ?: return null; return r.steps.firstOrNull { !it.reason.small } ?: r.steps.lastOrNull() }
    private fun true_(fs: List<Fact>) = fs.filter { known(it) && it.holds(figure, 1e-6) }

    /** Judges one step: is [fact] true, does it follow from what is given and [from] (what has already been shown), and is [because] a reason for it? */
    fun check(fact: Fact, because: Reason? = null, from: List<Fact> = emptyList()): Judged {
        if (!known(fact)) return Judged.Unknown
        val on = (given + true_(from)).distinct(); val more = if (because == Reason.CENTRE) radii(fact) else emptySet()
        val table = Reasoner(on, figure, rules); val e = table.reach(fact, more); val goal = e.find(fact) ?: return broken(fact)
        fun narrow(vararg r: Reason) = Reasoner(on, figure, Reason.all.filter { it.small }.toSet() + r + Reason.SUMS).let { t -> val x = t.reach(fact, more); x.find(fact)?.let { x to it } }
        val why = because?.takeIf { it.sound }?.let { TWINS[it] ?: listOf(it) }
        if (why != null) { val adds = why.any { it in ADDING }; val got = narrow(*(why + if (adds) listOf(Reason.STRAIGHT) else emptyList()).toTypedArray())
            if (got != null && got.first.uses(got.second, why)) return Judged.Right(got.first.routes(got.second, 1).firstOrNull()?.steps?.lastOrNull())
            val step = e.whys(goal).filter { it.reason in why }.minByOrNull { w -> w.from.size }
            if (step != null) { val lack = lacking(step.from.map { it.fact }, on); if (lack.isNotEmpty()) return Judged.TrueNotYet(lack) } }
        val near = e.reasons(goal).filter { r -> narrow(r)?.let { it.first.uses(it.second, listOf(r)) } == true }
        if (near.isNotEmpty()) return if (because == null) Judged.Right(e.routes(goal, 1).firstOrNull()?.steps?.lastOrNull()) else Judged.WrongReason(near)
        val best = e.routes(goal, 1).firstOrNull(); if (best == null || best.steps.isEmpty()) return if (because == null || because == Reason.GIVEN) Judged.Right(null) else Judged.WrongReason(listOf(Reason.GIVEN))
        if (best.size == 0) return if (because == null) Judged.Right(best.steps.last()) else Judged.WrongReason(listOf(best.steps.last().reason))
        val lack = lacking(best.steps.last().from, on); return if (lack.isNotEmpty()) Judged.TrueNotYet(lack) else if (because == null) Judged.Right(best.steps.last()) else Judged.WrongReason(listOf(best.steps.last { !it.reason.small }.reason)) }
    private fun lacking(need: List<Fact>, on: List<Fact>): List<Fact> { val t = Reasoner(on, figure, Reason.all.filter { it.small }.toSet()); return need.filter { !t.follows(it) } }
    private fun radii(f: Fact) = figure.rings().filter { it.centre != null }.flatMap { r -> r.on.filter { it in f.points() }.map { Side(r.centre!!, it) } }.toSet()
    /** A picture where everything given holds, everybody stands on the same side of everything as here, and yet [fact] fails: the plainest of many. Null when none is found. Slow: keep it off the main thread. */
    fun counterexample(fact: Fact, rng: Random = Random(7), tries: Int = 60): Figure? { if (!known(fact)) return null; if (fact.off(figure).let { it > 0.05 && it.isFinite() } && figure.room() > 0.6) return figure
        val keep = given + figure.rows() + figure.rings(); val base = figure.loose(); var best: Figure? = if (fact.off(figure) in 1e-5..1e9) figure else null; var most = best?.shows(fact, 1e-5) ?: 0.0
        for (i in 0 until tries) { val f = base.shake(rng, keep, sameOrder = true); if (keep.any { !it.holds(f, 1e-6) } || !figure.sameLayout(f) || f.room() < 0.1) continue; /* a figure pressed flat breaks true things too */ val s = f.shows(fact, 1e-5); if (s > most) { most = s; best = f }; if (i > 20 && most > 3.8 || i > 5 && most > 3.2) break }
        return best }
    private fun broken(fact: Fact): Judged { val f = counterexample(fact) ?: return Judged.Unknown
        fun orders(y: List<String>) = if (y.size == 3) listOf(listOf(0, 1, 2), listOf(0, 2, 1), listOf(1, 0, 2), listOf(1, 2, 0), listOf(2, 0, 1), listOf(2, 1, 0)).map { o -> o.map { y[it] } } else emptyList()
        val instead = when (fact) { is Congruent -> orders(fact.y).map { Congruent(fact.x, it) }.firstOrNull { it.holds(figure) && follows(it) } ?: orders(fact.y).map { Similar(fact.x, it) }.firstOrNull { it.holds(figure) && follows(it) }
            is Similar -> orders(fact.y).map { Similar(fact.x, it) }.firstOrNull { it.holds(figure) && follows(it) }
            is AngleIs -> AngleIs(fact.x, tidy(fact.x.size(figure))).takeIf { follows(it) }; is LengthIs -> LengthIs(fact.x, tidy(fact.x.size(figure))).takeIf { follows(it) }; else -> null }
        return Judged.False(f, instead) }

    /** One more thing to be given that would finish the proof of [goal], true in this figure and not the goal in other words. Null when it already follows or nothing single would do. */
    fun missing(goal: Fact): Fact? = missings(goal, 1).firstOrNull()
    fun missings(goal: Fact, most: Int = 3): List<Fact> { if (!known(goal) || follows(goal) || !goal.holds(figure)) return emptyList(); val out = ArrayList<Pair<Fact, Int>>()
        for (f in reach(goal).hopes()) { if (f == goal) continue; val r = Reasoner(given + f, figure, rules); val d = r.depth(goal) ?: continue; if (d == 0 || Reasoner(given + goal, figure, rules).depth(f).let { it != null && it < 2 && d < 2 }) continue; out += f to d; if (out.size >= most * 4) break }
        return out.sortedBy { it.second }.map { it.first }.take(most) }
    /** A line to draw between two points that would let [goal] be shown, when it cannot be with the lines there are. */
    fun join(goal: Fact): Side? { if (!known(goal) || follows(goal)) return null; val ps = figure.points; for (i in ps.indices) for (j in 0 until i) { val s = Side(ps[j], ps[i]); val e = reach(goal); if (!e.has(s) && Engine(given, figure, rules, needs(goal) + s).find(goal) != null) return s }; return null }
    /** Facts whose shortest proof may well have this many steps, by quick bounds. */
    internal fun near(steps: Int): List<Fact> = engine.told().filter { it.low / 100 <= steps && it.sum / 100 >= steps }.map { it.fact }
    /** Every fact found, with the reasons that were found for it. For tests. */
    internal fun all(): List<Pair<Fact, List<Reason>>> = (engine.told() + engine.sums()).map { n -> n.fact to n.by.map { it.reason }.distinct() }
    /** Every single step found: a fact, one reason for it and what that rests on. For tests. */
    internal fun steps(): List<Step> = (engine.told() + engine.sums()).flatMap { n -> engine.whys(n).map { Step(n.fact, it.reason, it.from.map { f -> f.fact }) } }
    /** Things that look equal, parallel or square in the figure and are not shown to be. For tests. */
    internal fun missings0(): List<Fact> = engine.hopes()
    internal val faults get() = engines.values.sumOf { it.faults }

    private companion object {
        /** Reasons people name for one another. */
        val TWINS = mapOf(Reason.ASA to listOf(Reason.ASA, Reason.AAS), Reason.AAS to listOf(Reason.AAS, Reason.ASA), Reason.SAME to listOf(Reason.SAME, Reason.SUMS), Reason.SUMS to listOf(Reason.SUMS, Reason.SAME))
        val ADDING = setOf(Reason.TRIANGLE, Reason.POLYGON, Reason.ROUND, Reason.OUTSIDE, Reason.SUMS, Reason.STRAIGHT)
        fun needs(f: Fact): Set<Side> = when (f) { is OnCircle, is InRow, is Claim -> emptySet(); is Touches -> setOf(f.line, Side(f.centre, f.at)); is Midpoint -> setOf(f.of, Side(f.m, f.of.a), Side(f.m, f.of.b))
            else -> f.parts().flatMap { p -> when (p) { is Side -> listOf(p); is Corner -> listOf(Side(p.v, p.a), Side(p.v, p.b)); is Face -> p.points.indices.map { Side(p.points[it], p.points[(it + 1) % p.points.size]) }; else -> emptyList() } }.toSet() }
    }
}

/** A number as a person would write it, when it is within a hair of one. */
private fun tidy(v: Double): Double { for (d in intArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 100, 1000)) { val t = round(v * d) / d; if (abs(t - v) < 1e-7) return t }; val s = round(v * v); return if (s > 0 && abs(v * v - s) < 1e-6) sqrt(s) else v }
/** A known fact with every reason found for it. [home] and [ends]: the chain it ties and which two members. */
private class Node(val fact: Fact) { var home: Any? = null; var ends = 0L; val by = ArrayList<Why>(2); var low = 0; var sum = 0; var all: List<Why>? = null }
private class Why(val reason: Reason, val from: List<Node>, val seen: (() -> String)?) { val cost get() = if (reason == Reason.GIVEN || reason == Reason.SEEN) 0 else if (reason.small) 1 else 100 }
/** Σ c·v = k, over corners, lengths, or logarithms of lengths. It comes from the figure itself for [reason], or from a known fact, [node]. */
private class Eq(val v: IntArray, val c: DoubleArray, val k: Double, val reason: Reason, val from: List<Node>, val seen: (() -> String)?, val node: Node?) { var mark = 0L; var shown: Node? = null }
private class Rule(val reason: Reason, val seen: (() -> String)?, val need: () -> List<Node>?, val give: (List<Node>) -> Unit) { var done = false }
private class Round(val c: Int, val on: List<Int>, val node: Node)

/** Rows of numbers in tidy echelon form that remember how each was made, so that anything that follows can be traced back. The last column is the plain number. */
private class Basis(val w: Int) { val rows = ArrayList<DoubleArray>(); val lead = ArrayList<Int>(); private val made = ArrayList<DoubleArray>()
    private fun reduce(r: DoubleArray, by: DoubleArray) { for (i in rows.indices) { val k = r[lead[i]]; if (abs(k) > 1e-9) { val o = rows[i]; for (j in 0 until w) r[j] -= k * o[j]; val m = made[i]; for (j in m.indices) by[j] -= k * m[j] }; r[lead[i]] = 0.0 } }
    fun strip(r: DoubleArray) = reduce(r, DoubleArray(w))
    fun copy() = Basis(w).also { b -> rows.forEach { b.rows += it.copyOf() }; b.lead += lead; made.forEach { b.made += it.copyOf() } }
    /** False when it says nothing new. */
    fun add(row: DoubleArray): Boolean { val r = row.copyOf(); val by = DoubleArray(w); reduce(r, by); var p = 0; for (j in 1 until w - 1) if (abs(r[j]) > abs(r[p])) p = j; if (w < 2 || abs(r[p]) < 1e-7) return false
        by[rows.size] += 1.0; val k = r[p]; for (j in r.indices) r[j] /= k; for (j in by.indices) by[j] /= k
        for (i in rows.indices) { val o = rows[i]; val t = o[p]; if (abs(t) > 1e-9) { for (j in 0 until w) o[j] -= t * r[j]; val m = made[i]; for (j in m.indices) m[j] -= t * by[j] }; o[p] = 0.0 }
        rows += r; lead += p; made += by; return true }
    /** How much of each added row makes [row], or null when it does not follow. */
    fun how(row: DoubleArray): DoubleArray? { val r = row.copyOf(); val by = DoubleArray(w); reduce(r, by); return if (r.all { abs(it) < 1e-6 }) DoubleArray(rows.size) { -by[it] } else null } }

/** One run of the reasoner over a fixed set of drawn lines. Rules only ever look at pieces that match in the figure, but conclude nothing unless every premise has been shown. */
private class Engine(given: List<Fact>, val fig: Figure, private val rules: Set<Reason>, extra: Set<Side>) {
    val names = fig.points; val n = names.size; private val id = names.withIndex().associate { it.value to it.index }; private val at = names.map { fig[it] }; private val z = fig.size.coerceAtLeast(1e-9)
    private val takes = given.map { f -> Node(f).also { it.by += Why(Reason.GIVEN, emptyList(), null) } }
    private val drawn = Array(n) { BooleanArray(n) }
    private val rows = ArrayList<Pair<List<Int>, Node>>()
    private val firstRounds = ArrayList<Round>()
    var faults = 0; private set

    // Rebuilt whenever a new straight row is found.
    private var line = emptyArray<IntArray>(); private val onLine = ArrayList<List<Int>>(); private val lineNode = ArrayList<Node?>(); private var ray = emptyArray<IntArray>(); private var sideVar = emptyArray<IntArray>(); private val cornerVar = HashMap<Int, Int>()
    private var S = Chain(0); private var A = Chain(1); private var L = Chain(2); private var len = Sums(S, false); private var turn = Sums(A, false); private var grow = Sums(S, true)
    private val nodes = HashMap<String, Node>(); private val all = ArrayList<Rule>(); private val rounds = ArrayList<Round>(); private var changed = false; private var newRow: Pair<List<Int>, Node>? = null
    private val triangles = ArrayList<IntArray>(); private val late = ArrayList<Rule>(); private val grams = HashSet<String>()

    fun has(s: Side): Boolean { val a = id[s.a] ?: return false; val b = id[s.b] ?: return false; return a == b || line[a][b] >= 0 }

    init {
        for (s in fig.sides + extra + given.flatMap { f -> f.parts().flatMap { p -> when (p) { is Side -> if (f is InRow) emptyList() else listOf(p); is Corner -> listOf(Side(p.v, p.a), Side(p.v, p.b)); is Face -> p.points.indices.map { Side(p.points[it], p.points[(it + 1) % p.points.size]) }; else -> emptyList() } } + if (f is Touches) listOf(Side(f.centre, f.at)) else emptyList() }) draw(id.getValue(s.a), id.getValue(s.b))
        if (fig.sides.isEmpty() && fig.lines.isEmpty()) for (i in 0 until n) for (j in 0 until i) draw(i, j)
        for (l in fig.lines) fig.onLine(l).zipWithNext { a, b -> draw(id.getValue(a), id.getValue(b)) }
        for (t in takes) when (val f = t.fact) { is InRow -> addRow(f.row.map { id.getValue(it) }, t); is Midpoint -> addRow(listOf(f.of.a, f.m, f.of.b).map { id.getValue(it) }, Node(InRow(listOf(f.of.a, f.m, f.of.b))).also { it.by += Why(Reason.SEEN, listOf(t), null) })
            is AngleIs -> if (abs(f.deg.toDouble() - 180) < 1e-9) addRow(listOf(f.x.a, f.x.v, f.x.b).map { id.getValue(it) }, Node(InRow(listOf(f.x.a, f.x.v, f.x.b))).also { it.by += Why(Reason.STRAIGHT_BACK, listOf(t), null) }); is OnCircle -> addRound(f.centre?.let { id.getValue(it) } ?: -1, f.on.map { id.getValue(it) }, t, firstRounds); else -> {} }
        for (r in fig.rows()) addRow(r.row.map { id.getValue(it) }, Node(r).also { it.by += Why(Reason.SEEN, emptyList(), null) })
        for (r in fig.rings()) addRound(id.getValue(r.centre!!), r.on.map { id.getValue(it) }, Node(r).also { it.by += Why(Reason.SEEN, emptyList(), null) }, firstRounds)
        var again = 0; do { newRow = null; pass(); newRow?.let { addRow(it.first, it.second) } } while (newRow != null && again++ < 6)
    }
    private fun draw(a: Int, b: Int) { if (a != b) { drawn[a][b] = true; drawn[b][a] = true } }

    // ---- What the picture shows ----
    /** Which side of the line ab c is on: 1 left, −1 right, 0 too close to say. */
    private fun sd(a: Int, b: Int, c: Int): Int { val u = at[b] - at[a]; val v = at[c] - at[a]; val l = (u cross v) / max(u.len * v.len, 1e-18); return if (l > 1e-5) 1 else if (l < -1e-5) -1 else 0 }
    private fun between(a: Int, m: Int, b: Int) = ((at[a] - at[m]) dot (at[b] - at[m])) < 0
    private fun d(a: Int, b: Int) = at[a] far at[b]
    private fun eq(a: Double, b: Double) = abs(a - b) < 1e-6 * z
    private fun side(a: Int, b: Int) = Side(names[a], names[b])
    private fun corner(a: Int, v: Int, b: Int) = Corner(names[a], names[v], names[b])
    private fun whole(l: Int) = side(onLine[l].first(), onLine[l].last())
    private fun addRow(ps: List<Int>, node: Node) { var set = ps.toSet(); var nd = node
        while (true) { val o = rows.firstOrNull { r -> r.first.count { it in set } > 1 } ?: break; rows.remove(o); val u = set + o.first; if (u.size == o.first.size) nd = o.second else if (u.size > set.size) nd = Node(InRow(sorted(u).map { names[it] })).also { it.by += Why(Reason.SEEN, listOf(nd, o.second), null) }; set = u }
        rows += sorted(set) to nd }
    private fun sorted(s: Collection<Int>): List<Int> { val a = at[s.first()]; val far = s.maxBy { at[it] far a }; val u = at[far] - a; return s.sortedBy { (at[it] - a) dot u } }
    private fun addRound(c: Int, on: List<Int>, node: Node, to: ArrayList<Round>): Round? { var set = on.distinct(); var nd = node; var cen = c
        if (to.any { (it.c == c || c < 0) && it.on.containsAll(set) }) return null
        for (o in to.toList()) { val both = o.on.count { it in set }; if (if (o.c == cen && cen >= 0) both > 0 else (o.c < 0 || cen < 0) && both > 2) { val u = (set + o.on).distinct(); if (u.size > set.size || o.c != cen) { cen = max(cen, o.c); set = u; nd = Node(OnCircle(names.getOrNull(cen), u.map { names[it] })).let { x -> x.by += Why(Reason.SEEN, listOf(nd, o.node), null); x }; if (to === firstRounds) to.remove(o) } } }
        return Round(cen, set, nd).also { to += it } }

    // ---- What is known ----
    /** Things known to be equal, and the facts that say so. Numbers are in the chain too, so ∠ABC = 40° ties a corner to 40. Lines tied together are parallel. */
    private inner class Chain(val kind: Int) { private val up = ArrayList<Int>(); val size = ArrayList<Double>(); val part = ArrayList<Part?>(); private val links = ArrayList<ArrayList<Pair<Int, Node>>>(); private val num = HashMap<Long, Int>(); private val value = ArrayList<Int>(); private val pairs = HashMap<Long, Node>(); var version = 0
        fun add(p: Part?, v: Double): Int { up += up.size; size += v; part += p; links += ArrayList<Pair<Int, Node>>(2); value += if (p == null) up.size - 1 else -1; return up.size - 1 }
        fun number(v: Double) = num.getOrPut(round(v * 1e5).toLong()) { add(null, tidy(v)) }
        fun isNumber(x: Int) = part[x] == null
        fun root(x: Int): Int { var r = x; while (up[r] != r) { up[r] = up[up[r]]; r = up[r] }; return r }
        /** The number it is known to be, as a member of the chain, or −1. */
        fun value(x: Int) = value[root(x)]
        val count get() = up.size
        private fun key(a: Int, b: Int) = (minOf(a, b).toLong() shl 32) or max(a, b).toLong()
        private fun fact(a: Int, b: Int): Fact = if (isNumber(a)) fact(b, a) else if (kind == 2) Parallel(part[a] as Side, part[b] as Side) else if (isNumber(b)) (if (kind == 0) LengthIs(part[a] as Side, size[b]) else AngleIs(part[a] as Corner, size[b])) else if (kind == 0) SameLength(part[a] as Side, part[b] as Side) else SameAngle(part[a] as Corner, part[b] as Corner)
        /** The fact that a and b are equal, if that is known. */
        fun same(a: Int, b: Int): Node? { if (a < 0 || b < 0 || root(a) != root(b)) return null
            pairs[key(a, b)]?.let { return it }; if (kind == 2 && a != b && Reason.BOTH_PARALLEL !in rules) return null
            return home(a, b, Node(fact(a, b)).also { it.by += if (a == b) Why(Reason.SHARED, emptyList(), null) else Why(if (kind == 2) Reason.BOTH_PARALLEL else Reason.SAME, path(a, b), null) }) }
        private fun path(a: Int, b: Int): List<Node> { val from = HashMap<Int, Pair<Int, Node?>>(); val q = ArrayList<Int>(); q += a; from[a] = a to null; var i = 0
            while (b !in from) { val x = q[i++]; for ((y, nd) in links[x]) if (y !in from) { from[y] = x to nd; q += y } }
            val out = ArrayList<Node>(); var x = b; while (x != a) { val (y, nd) = from.getValue(x); out += nd!!; x = y }; return out.asReversed() }
        fun peek(a: Int, b: Int): Node? = pairs[key(a, b)]
        /** Ways of getting a = b through one thing both equal. */
        fun through(nd: Node): List<Why> { val e = nd.ends; if (nd.home !== this) return emptyList(); val a = (e shr 32).toInt(); val b = (e and 0xffffffffL).toInt(); if (a == b) return emptyList(); val to = links[b].toMap()
            return links[a].mapNotNull { (y, x) -> to[y]?.takeIf { it !== nd && x !== nd }?.let { Why(if (kind == 2) Reason.BOTH_PARALLEL else Reason.SAME, listOf(x, it), null) } }.take(6) }
        private fun home(a: Int, b: Int, nd: Node) = nd.also { it.home = this; it.ends = key(a, b); pairs[it.ends] = it }
        fun tie(a: Int, b: Int, reason: Reason, from: List<Node>, seen: (() -> String)?, as_: Node? = null) { if (a < 0 || b < 0 || a == b || isNumber(a) && isNumber(b)) return
            if (kind < 2 && abs(size[a] - size[b]) > (if (kind == 0) 1e-5 * z else 1e-4)) { faults++; return }
            val old = pairs[key(a, b)]; val nd = old ?: as_ ?: Node(fact(a, b)); if (old != null || as_ == null) tell(nd, reason, from, seen) else if (reason != Reason.GIVEN) tell(nd, reason, from, seen); if (old == null) home(a, b, nd)
            if (links[a].none { it.first == b }) { links[a] += b to nd; links[b] += a to nd }
            val r = root(a); val s = root(b); if (r != s) { up[r] = s; if (value[s] < 0) value[s] = value[r]; version++; changed = true } }
        fun nodes(): List<Node> = pairs.values.toList()
    }
    private fun tell(nd: Node, reason: Reason, from: List<Node>, seen: (() -> String)?) { if (nd !in from && nd.by.size < 12 && nd.by.none { it.reason == reason && it.from == from }) nd.by += Why(reason, from, seen) }
    private fun put(key: String, reason: Reason, from: List<Node>, seen: (() -> String)? = null, fact: () -> Fact): Node { val nd = nodes.getOrPut(key) { changed = true; Node(fact()) }; tell(nd, reason, from, seen); return nd }

    /** Sums that hold among members of a chain, and everything that follows from them by adding and taking away. */
    private inner class Sums(val ch: Chain, val log: Boolean) { val eqs = ArrayList<Eq>(); private val keys = HashMap<String, Eq>(); private val spots = HashMap<Long, ArrayList<Pair<Eq, Int>>>(); private var basis: Basis? = null; private var used = ArrayList<Eq>(); private var low: Basis? = null; private var plain = 0; private val hard = ArrayList<Eq>(); private var col = HashMap<Int, Int>(); private var stamp = -1L; private var deepAt = -1L
        private fun amount(x: Int) = if (log) ln(ch.size[x]) else ch.size[x]
        private fun key(v: IntArray, c: DoubleArray, k: Double): String { val o = v.indices.sortedBy { v[it] }; val f = c[o[0]]; return o.joinToString(",") { "${v[it]}:${round(c[it] / f * 1e4).toLong()}" } + "=" + round(k / f * 1e5).toLong() }
        /** The same members gathered, those that cancel dropped. */
        private fun gather(t: List<Pair<Int, Double>>): Pair<IntArray, DoubleArray> { val m = LinkedHashMap<Int, Double>(); for ((x, c) in t) m[x] = (m[x] ?: 0.0) + c; val e = m.entries.filter { abs(it.value) > 1e-9 }; return IntArray(e.size) { e[it].key } to DoubleArray(e.size) { e[it].value } }
        fun add(t: List<Pair<Int, Double>>, k: Double, reason: Reason, from: List<Node> = emptyList(), seen: (() -> String)? = null, node: Node? = null) { if (t.any { it.first < 0 } || node == null && !reason.small && reason !in rules) return; val (v, c) = gather(t); if (v.isEmpty()) return
            if (abs(v.indices.sumOf { c[it] * amount(v[it]) } - k) > 1e-4 * (if (log || ch.kind == 1) 1.0 else z)) { faults++; return }
            val key = key(v, c, k); val old = keys[key]; if (old != null) { if (node == null || old.node != null) { if (old.reason != reason || node != null) shown(old).let { tell(it, reason, from, seen) }; return } }
            val e = Eq(v, c, k, reason, from, seen, node); eqs += e; keys[key] = e; changed = true }
        fun shown(e: Eq): Node = e.node ?: e.shown ?: Node(fact(e)).also { it.by += Why(e.reason, e.from, e.seen); e.shown = it }
        private fun fact(e: Eq): Fact { val up = e.v.indices.filter { e.c[it] > 0 }; val down = e.v.indices.filter { e.c[it] < 0 }; fun p(i: Int) = ch.part[e.v[i]] ?: if (ch.kind == 1) Corner("?", "?", "?") else Side("?", "?")
            if (log) { val k = exp(e.k); if (up.size == 2 && down.size == 2) return Ratio(p(up[0]), p(down[0]), p(down[1]), p(up[1])); return Ratio(p(up[0]), p(down[0]), rat(k) ?: Rat.ONE) }
            if (up.size == 1 && down.size == 1 && e.k == 0.0) return Ratio(p(up[0]), p(down[0]), Rat.of(round(-e.c[down[0]] * 60).toLong(), round(e.c[up[0]] * 60).toLong()))
            fun many(ix: List<Int>) = ix.flatMap { i -> List(round(abs(e.c[i])).toInt()) { p(i) } }
            return if (up.isEmpty() || e.k < 0) SumIs(many(down), many(up), -e.k) else SumIs(many(up), many(down), e.k) }

        /** Why Σ tc·tv = tk, using these sums this much each, and what is known to be equal. Null when that does not do it. */
        private fun explain(tv: IntArray, tc: DoubleArray, tk: Double, use: List<Eq>, by: DoubleArray, not: Node?): Why? { val net = LinkedHashMap<Int, Double>(); var k = -tk; for (i in tv.indices) net[tv[i]] = (net[tv[i]] ?: 0.0) - tc[i]
            for ((i, e) in use.withIndex()) { for (j in e.v.indices) net[e.v[j]] = (net[e.v[j]] ?: 0.0) + by[i] * e.c[j]; k += by[i] * e.k }
            val from = ArrayList<Node>(); for ((r, g) in net.entries.filter { abs(it.value) > 1e-8 }.groupBy { ch.root(it.key) }) { val num = ch.value(r)
                if (num >= 0) for ((x, c) in g) { k -= c * amount(num); if (!ch.isNumber(x)) from += ch.same(x, num)!! } else { if (abs(g.sumOf { it.value }) > 1e-6) return null; for (o in g.drop(1)) from += ch.same(g[0].key, o.key)!! } }
            if (abs(k) > 1e-5) return null
            val bare = use.filter { it.node == null }; val big = bare.filter { !it.reason.small }; val one = big.map { it.reason }.distinct(); val split = one.size > 1 || big.size > 2
            for (e in use) if (e.node != null) from += e.node else if (split && !e.reason.small) from += shown(e) else from += e.from
            val reason = if (use.isEmpty()) Reason.SAME else if (split || one.isEmpty()) Reason.SUMS else one[0]; if (!reason.small && reason !in rules) return null
            val f = from.distinct(); if (not != null && not in f) return null; val see = (if (split) bare.filter { it.reason.small } else bare).mapNotNull { it.seen }; return Why(reason, f, if (see.isEmpty()) null else ({ see.map { it() }.distinct().joinToString("; ") })) }

        /** Everything one or two sums give at once. */
        fun quick() { var i = 0; while (i < eqs.size) { val e = eqs[i++]; var m = 17L; for (x in e.v) { val r = ch.root(x); m = m * 1000003 + (if (ch.value(r) >= 0) -1L - ch.value(r) else r.toLong()) }; if (m == e.mark) continue; e.mark = m
            for (j in e.v.indices) { val x = e.v[j]; if (ch.isNumber(x)) continue; val r = ch.root(x); val fixed = ch.value(r) >= 0; var own = 0.0; var k = e.k; val rest = java.util.TreeMap<Int, Double>()
                for (q in e.v.indices) { val s = ch.root(e.v[q]); val num = ch.value(s); if (q == j || !fixed && s == r) own += e.c[q] else if (num >= 0) k -= e.c[q] * amount(num) else rest.merge(s, e.c[q], Double::plus) }
                if (abs(own) < 1e-9) continue; k /= own; val it = rest.entries.iterator(); while (it.hasNext()) if (abs(it.next().value) < 1e-9) it.remove()
                if (rest.isEmpty()) { val v = if (log) exp(k) else k; if (v > 0 && (ch.kind == 0 || v < 180)) { val y = ch.number(v); val old = ch.peek(x, y); if (old == null || old.by.size < 6) explain(intArrayOf(x), doubleArrayOf(1.0), amount(y), listOf(e), doubleArrayOf(1 / own), old)?.let { w -> ch.tie(x, y, w.reason, w.from, w.seen) } }; continue }
                if (rest.size == 1 && abs(k) < 1e-7 && abs(rest.firstEntry()!!.value / own + 1) < 1e-9) e.v.firstOrNull { y -> y != x && ch.root(y) == rest.firstKey() }?.let { y -> val old = ch.peek(x, y); explain(intArrayOf(x, y), doubleArrayOf(1.0, -1.0), 0.0, listOf(e), doubleArrayOf(1 / own), old)?.let { w -> ch.tie(x, y, w.reason, w.from, w.seen) } }
                var h = round(k * 1e4).toLong(); for ((s, c) in rest) h = (h * 6364136223846793005L + s) * 31 + round(c / own * 1e4).toLong()
                val at = spots.getOrPut(h) { ArrayList(2) }; for ((o, p) in at.toList()) { val y = o.v[p]; if (o === e || y == x) continue; val old = ch.peek(x, y); if (old != null && old.by.size > 5) continue; val rs = ch.root(y); var own2 = 0.0; for (q in o.v.indices) if (q == p || ch.root(o.v[q]) == rs && ch.value(rs) < 0) own2 += o.c[q]
                    if (abs(own2) > 1e-9) explain(intArrayOf(x, y), doubleArrayOf(1.0, -1.0), 0.0, listOf(e, o), doubleArrayOf(1 / own, -1 / own2), old)?.let { w -> ch.tie(x, y, w.reason, w.from, w.seen) } }
                if (at.size < 6 && at.none { it.first === e && it.second == j }) at += e to j } } }

        private fun row(v: IntArray, c: DoubleArray, k: Double, cols: Map<Int, Int>): DoubleArray? { val r = DoubleArray(cols.size + 1); r[cols.size] = k; for (i in v.indices) { val s = ch.root(v[i]); val num = ch.value(s); if (num >= 0) r[cols.size] -= c[i] * amount(num) else r[cols[s] ?: return null] += c[i] }; return r }
        private fun ready() { val now = ch.version * 100000L + eqs.size; if (now == stamp) return; stamp = now; val list = eqs.sortedBy { if (it.node != null) 0 else if (it.reason.small) 1 else 2 }; col = HashMap(); for (e in list) for (x in e.v) if (ch.value(x) < 0) col.getOrPut(ch.root(x)) { col.size }
            val b = Basis(col.size + 1); used = ArrayList(); low = null; hard.clear(); val hard0 = list.filterTo(HashSet()) { it.node == null && !it.reason.small }; val seen = HashSet<Long>(); for (e in list) { val r = row(e.v, e.c, e.k, col)!!; var h = 7L; val f = r.firstOrNull { abs(it) > 1e-9 } ?: continue; for (x in r) h = h * 1000003 + round(x / f * 1e4).toLong(); if (e in hard0) { if (low == null) { low = b.copy(); plain = used.size }; hard += e }; if (seen.add(h) && b.add(r)) used += e }; if (low == null) { low = b.copy(); plain = used.size }; basis = b }
        /** The fewest sums that still give the wanted one. */
        private fun fewest(v: IntArray, c: DoubleArray, k: Double): List<Pair<List<Eq>, DoubleArray>> { ready(); val by = basis!!.how(row(v, c, k, col) ?: return emptyList()) ?: return emptyList(); var use = used.filterIndexed { i, _ -> abs(by[i]) > 1e-7 }
            fun how(es: List<Eq>): DoubleArray? { val cs = HashMap<Int, Int>(); for (e in es) for (x in e.v) if (ch.value(x) < 0) cs.getOrPut(ch.root(x)) { cs.size }; val b = Basis(cs.size + 1); for (e in es) if (!b.add(row(e.v, e.c, e.k, cs)!!)) return null; return b.how(row(v, c, k, cs) ?: return null) }
            fun trim(es: List<Eq>): Pair<List<Eq>, DoubleArray>? { var u = es; if (u.size in 2..14) for (e in u.reversed()) { val less = u - e; if (less.isNotEmpty() && how(less) != null) u = less }; return how(u)?.let { u to it } }
            // First look for sums that need only one step from the figure itself, beside what is known and what is seen at a glance.
            val out = ArrayList<Pair<List<Eq>, DoubleArray>>(); val want = row(v, c, k, col)!!; val easy = used.filterIndexed { i, _ -> i < plain }; low!!.strip(want); val p = want.indices.maxBy { abs(want[it]) }
            if (abs(want[p]) > 1e-7) for (e in hard) { val r = row(e.v, e.c, e.k, col)!!; low!!.strip(r); if (abs(r[p]) < 1e-7) continue; val f = want[p] / r[p]; if (r.indices.all { abs(want[it] - f * r[it]) < 1e-6 }) { val b = low!!.copy(); if (!b.add(row(e.v, e.c, e.k, col)!!)) continue; val h = b.how(row(v, c, k, col)!!) ?: continue; trim(h.indices.filter { abs(h[it]) > 1e-7 }.map { if (it < plain) easy[it] else e })?.let { out += it }; if (out.size > 5) break } }
            if (out.isEmpty()) trim(use)?.let { out += it }; return out.sortedBy { (es, _) -> es.sumOf { if (it.node == null && !it.reason.small) 10L else 1L } }.take(3) }
        /** Everything that follows by any amount of adding and taking away. */
        fun deep() { ready(); if (deepAt == stamp) return; deepAt = stamp; val b = basis!!; val w = col.size; val root = IntArray(w); for ((r, c) in col) root[c] = r; val found = ArrayList<Pair<Int, Int>>(); val like = HashMap<Long, Int>()
            for ((i, r) in b.rows.withIndex()) { val x = root[b.lead[i]]; var many = 0; var last = -1; for (j in 0 until w) if (j != b.lead[i] && abs(r[j]) > 1e-7) { many++; last = j }
                if (many == 0) { val v = if (log) exp(r[w]) else r[w]; if (v > 0 && (ch.kind == 0 || v < 180)) found += x to ch.number(v) } else if (many == 1 && abs(r[last] + 1) < 1e-7 && abs(r[w]) < 1e-6) found += x to root[last]
                else { var h = round(r[w] * 1e4).toLong(); for (j in 0 until w) if (j != b.lead[i] && abs(r[j]) > 1e-7) h = (h * 6364136223846793005L + j) * 31 + round(r[j] * 1e4).toLong(); val o = like[h]; if (o == null) like[h] = x else found += x to o } }
            for ((x, y) in found.take(12)) { val num = ch.isNumber(y); val v = if (num) intArrayOf(x) else intArrayOf(x, y); val c = if (num) doubleArrayOf(1.0) else doubleArrayOf(1.0, -1.0); val k = if (num) amount(y) else 0.0; for ((use, by) in fewest(v, c, k)) {
                fun pick(r: Int) = use.flatMap { it.v.toList() }.firstOrNull { ch.root(it) == ch.root(r) } ?: r
                val p = pick(x); val q = if (num) y else pick(y); val tv = if (num) intArrayOf(p) else intArrayOf(p, q); val why = explain(tv, c, k, use, by, null) ?: continue; ch.tie(p, q, why.reason, why.from, why.seen) } } }
        /** The fact that Σ c·v = k, when it follows. */
        fun find(t: List<Pair<Int, Double>>, k: Double, fact: Fact): Node? { if (t.any { it.first < 0 }) return null; val (v, c) = gather(t); if (v.isEmpty()) return if (abs(k) < 1e-6) Node(fact).also { it.by += Why(Reason.SHARED, emptyList(), null) } else null
            if (abs(v.indices.sumOf { c[it] * amount(v[it]) } - k) > 1e-4 * (if (log || ch.kind == 1) 1.0 else z)) return null
            val key = (if (log) "g" else if (ch.kind == 0) "l" else "a") + key(v, c, k); nodes[key]?.let { return it }
            val known = keys[key(v, c, k)]; val why = explain(v, c, k, emptyList(), DoubleArray(0), null); val nd = Node(fact); if (why != null) nd.by += why
            if (known != null) nd.by += shown(known).by; if (nd.by.isEmpty()) { for ((use, by) in fewest(v, c, k)) explain(v, c, k, use, by, null)?.let { nd.by += it }; if (nd.by.isEmpty()) return null }
            nodes[key] = nd; return nd }
    }
    private fun rat(v: Double): Rat? { for (d in 1..60) { val t = round(v * d); if (t > 0 && abs(v * d - t) < 1e-7) return Rat.of(t.toLong(), d.toLong()) }; return null }

    private fun s(a: Int, b: Int) = if (a == b) -1 else sideVar[a][b]
    /** The corner at v, as a member of the chain: 180 itself on a known straight row, −1 when an arm is not drawn or both arms are one. */
    private fun a(x: Int, v: Int, y: Int): Int { if (x == v || y == v) return -1; val p = ray[v][x]; val q = ray[v][y]; if (p < 0 || q < 0 || p == q) return -1; if (line[v][x] == line[v][y]) return A.number(180.0); return cornerVar[(v * n + minOf(p, q)) * n + max(p, q)] ?: -1 }
    private fun all(vararg xs: Node?): List<Node>? { for (x in xs) if (x == null) return null; return xs.map { it!! }.distinct() }
    private fun rule(reason: Reason, need: () -> List<Node>?, seen: (() -> String)? = null, slow: Boolean = false, give: (List<Node>) -> Unit) { if (reason.small || reason in rules) (if (slow) late else all) += Rule(reason, seen, need, give) }
    private fun value(c: Chain, x: Int): Node? = if (x >= 0 && c.value(x) >= 0) c.same(x, c.value(x)) else null
    private fun near90(a: Int, v: Int, b: Int) = abs(angle(at[a], at[v], at[b]) - 90) < 1e-6
    private fun square(l: Int, m: Int) = "sq:${minOf(l, m)}:${max(l, m)}"
    private fun middle(m: Int, a: Int, b: Int) = "mid:$m:${minOf(a, b)}:${max(a, b)}"
    private fun touch(c: Int, p: Int, l: Int) = "touch:$c:$p:$l"
    private fun isMid(a: Int, m: Int, b: Int) = m != a && m != b && a != b && line[a][b] >= 0 && line[a][b] == line[a][m] && at[m].near(mid(at[a], at[b]), 1e-6 * z)
    private fun way(l: Int) = (at[onLine[l].last()] - at[onLine[l].first()]).unit
    private fun flat(l: Int, m: Int) = l != m && abs(way(l) cross way(m)) < 1e-7
    private fun upright(l: Int, m: Int) = abs(way(l) dot way(m)) < 1e-7
    private fun giveSquare(l: Int, m: Int, reason: Reason, from: List<Node>, seen: (() -> String)? = null) = put(square(l, m), reason, from, seen) { SquareOn(whole(l), whole(m)) }
    private fun giveMiddle(a: Int, m: Int, b: Int, reason: Reason, from: List<Node>, seen: (() -> String)? = null) = put(middle(m, a, b), reason, from, seen) { Midpoint(names[m], side(a, b)) }
    /** p/q = r/s, all of them sides. */
    private fun giveRatio(p: Int, q: Int, r: Int, t: Int, reason: Reason, from: List<Node>, seen: (() -> String)? = null) { if (minOf(minOf(p, q), minOf(r, t)) < 0 || p == q && r == t || p == r && q == t) return; val f = Ratio(S.part[p]!!, S.part[q]!!, S.part[r]!!, S.part[t]!!); grow.add(listOf(p to 1.0, q to -1.0, r to -1.0, t to 1.0), 0.0, reason, from, seen, Node(f).also { it.by += Why(reason, from, seen) }) }
    private fun ratio(p: Int, q: Int, r: Int, t: Int): Node? = if (minOf(minOf(p, q), minOf(r, t)) < 0) null else grow.find(listOf(p to 1.0, q to -1.0, r to -1.0, t to 1.0), 0.0, Ratio(S.part[p]!!, S.part[q]!!, S.part[r]!!, S.part[t]!!))
    private fun giveRow(ps: List<Int>, reason: Reason, from: List<Node>, seen: (() -> String)?) { if (newRow == null) { val o = sorted(ps.toSet()); newRow = o to Node(InRow(o.map { names[it] })).also { it.by += Why(reason, from, seen) } } }
    private fun giveRound(c: Int, on: List<Int>, reason: Reason, from: List<Node>, seen: (() -> String)? = null) { if (rounds.any { (it.c == c || c < 0) && it.on.containsAll(on) }) return; addRound(c, on, Node(OnCircle(names.getOrNull(c), on.map { names[it] })).also { it.by += Why(reason, from, seen) }, rounds)?.let { changed = true; circleRules(it) } }
    private fun sides(a: Int, b: Int, x: Int, y: Int): () -> String = { "${names[x]} and ${names[y]} are on " + (if (sd(a, b, x) == sd(a, b, y)) "the same side" else "opposite sides") + " of ${names[a]}${names[b]}" }

    private fun pass() {
        line = Array(n) { IntArray(n) { -1 } }; onLine.clear(); lineNode.clear(); cornerVar.clear(); S = Chain(0); A = Chain(1); L = Chain(2); len = Sums(S, false); turn = Sums(A, false); grow = Sums(S, true); nodes.clear(); all.clear(); late.clear(); rounds.clear(); triangles.clear(); grams.clear()
        fun straight(ps: List<Int>, nd: Node?) { val l = onLine.size; onLine += ps; lineNode += nd; for (i in ps) for (j in ps) if (i != j) line[i][j] = l; L.add(whole(l), 0.0) }
        for ((ps, nd) in rows) straight(ps, nd)
        for (i in 0 until n) for (j in 0 until i) if (drawn[i][j] && line[i][j] < 0) straight(listOf(j, i), null)
        ray = Array(n) { v -> IntArray(n) { x -> if (x == v || line[v][x] < 0) -1 else onLine[line[v][x]].first { it != v && !between(it, v, x) } } }
        sideVar = Array(n) { IntArray(n) { -1 } }; for (i in 0 until n) for (j in 0 until i) if (line[i][j] >= 0) S.add(side(j, i), d(i, j)).let { sideVar[i][j] = it; sideVar[j][i] = it }
        val said = HashMap<Int, Corner>(); for (t in takes) for (p in t.fact.parts()) if (p is Corner) { val v = id.getValue(p.v); val x = ray[v][id.getValue(p.a)]; val y = ray[v][id.getValue(p.b)]; if (x >= 0 && y >= 0) said.getOrPut((v * n + minOf(x, y)) * n + max(x, y)) { p } }
        for (v in 0 until n) { val rs = ray[v].filter { it >= 0 }.distinct(); fun far(r: Int) = onLine[line[v][r]].let { if (between(it.first(), v, r) || it.first() == v) it.last() else it.first() }
            for (i in rs) for (j in rs) if (i < j && line[v][i] != line[v][j]) { val k = (v * n + i) * n + j; cornerVar[k] = A.add(said[k] ?: corner(far(i), v, far(j)), angle(at[i], at[v], at[j])) }
            pointRules(v, rs) }
        for (i in 0 until n) for (j in i + 1 until n) if (line[i][j] >= 0) for (k in j + 1 until n) if (line[i][k] >= 0 && line[j][k] >= 0 && sd(i, j, k) != 0) triangles += intArrayOf(i, j, k)
        lineRules(); for (t in triangles) for (k in 0..2) cornerRules(t[k], t[(k + 1) % 3], t[(k + 2) % 3]); for (t in triangles) turn.add(listOf(a(t[1], t[0], t[2]) to 1.0, a(t[0], t[1], t[2]) to 1.0, a(t[0], t[2], t[1]) to 1.0), 180.0, Reason.TRIANGLE)
        pairRules(); shapeRules(); for (r in firstRounds) rounds += r; for (r in firstRounds) circleRules(r); concyclicRules()
        for (t in takes) take(t)
        var turns = 0; do { changed = false; fire(all); len.quick(); turn.quick(); grow.quick(); if (!changed) { turn.deep(); len.deep(); grow.deep() }; if (!changed) { fire(late); distances() } } while (changed && newRow == null && turns++ < 60)
    }
    private fun fire(rs: ArrayList<Rule>) { var i = 0; while (i < rs.size) { val r = rs[i++]; if (r.done) continue; val from = r.need() ?: continue; r.done = true; r.give(from) } }

    /** What is given, put where the rules look. */
    private fun take(t: Node) { fun i(s: String) = id.getValue(s)
        fun v(x: Side) = s(i(x.a), i(x.b))
        fun v(x: Corner) = a(i(x.a), i(x.v), i(x.b))
        fun l(x: Side) = line[i(x.a)][i(x.b)]
        fun v(p: Part) = if (p is Side) v(p) else v(p as Corner)
        val g = Reason.GIVEN; val none = emptyList<Node>()
        fun keep(key: String) { val o = nodes[key]; if (o == null) { nodes[key] = t; changed = true } else o.by.addAll(0, t.by) }
        when (val f = t.fact) { is SameLength -> S.tie(v(f.x), v(f.y), g, none, null, t); is SameAngle -> A.tie(v(f.x), v(f.y), g, none, null, t); is AngleIs -> A.tie(v(f.x), A.number(f.deg.toDouble()), g, none, null, t); is LengthIs -> S.tie(v(f.x), S.number(f.len.toDouble()), g, none, null, t)
            is Parallel -> L.tie(l(f.x), l(f.y), g, none, null, t); is SquareOn -> keep(square(l(f.x), l(f.y))); is Midpoint -> keep(middle(i(f.m), i(f.of.a), i(f.of.b))); is Touches -> keep(touch(i(f.centre), i(f.at), l(f.line)))
            is SumIs -> { val on = if (f.left[0] is Side) len else turn; on.add(f.left.map { v(it) to 1.0 } + f.right.map { v(it) to -1.0 }, f.plus.toDouble(), g, none, null, t) }
            is Ratio -> { val c = f.c; val d = f.d; if (f.a is Corner) { if (c == null) turn.add(listOf(v(f.a) to 1.0, v(f.b) to -f.k.toDouble()), 0.0, g, none, null, t) } else { grow.add(listOf(v(f.a) to 1.0, v(f.b) to -1.0) + if (c != null && d != null) listOf(v(c) to -1.0, v(d) to 1.0) else emptyList(), ln(f.k.toDouble()), g, none, null, t)
                if (c == null) len.add(listOf(v(f.a) to 1.0, v(f.b) to -f.k.toDouble()), 0.0, g, none, null, t) } }
            is Congruent -> { find(f, t); matchAll(t, f.x.map(::i), f.y.map(::i), Reason.MATCHING) }; is Similar -> { find(f, t); alikeAll(t, f.x.map(::i), f.y.map(::i)) }
            is Parallelogram -> { val p = f.ps.map(::i); shapes(p[0], p[1], p[2], p[3])?.let { keep(it) }; }
            else -> {} } }

    private fun pointRules(v: Int, rs: List<Int>) { val byTurn = rs.sortedBy { (at[it] - at[v]).dir }; fun opp(i: Int, j: Int) = line[v][i] == line[v][j]
        for (x in rs.indices) for (y in 0 until x) { val i = rs[x]; val j = rs[y]
            if (opp(i, j)) { val row = listOfNotNull(lineNode[line[v][i]]); for (m in rs) if (m != i && m != j) { turn.add(listOf(a(i, v, m) to 1.0, a(m, v, j) to 1.0), 180.0, Reason.STRAIGHT, row)
                for (k in rs) if (k != i && k != j && k != m) { if (sd(v, i, m) != 0 && sd(v, i, m) == sd(v, i, k) && sd(v, m, k) == sd(v, i, m)) turn.add(listOf(a(i, v, m) to 1.0, a(m, v, k) to 1.0, a(k, v, j) to 1.0), 180.0, Reason.STRAIGHT, row)
                    if (m < k && opp(m, k) && j < m && Reason.ACROSS in rules) { val two = row + listOfNotNull(lineNode[line[v][m]]); A.tie(a(i, v, m), a(j, v, k), Reason.ACROSS, two, null); A.tie(a(i, v, k), a(j, v, m), Reason.ACROSS, two, null) } } } }
            else { val o = sd(v, i, j); if (o != 0) { for (m in rs) if (m != i && m != j && sd(v, i, m) == o && sd(v, m, j) == o) turn.add(listOf(a(i, v, m) to 1.0, a(m, v, j) to 1.0, a(i, v, j) to -1.0), 0.0, Reason.SEEN, seen = { "${names[m]} is inside ${corner(i, v, j)}" }) }
                else if (between(i, v, j)) for (m in rs) if (sd(v, i, m) != 0 && sd(v, j, m) != 0) rule(Reason.STRAIGHT_BACK, { turn.find(listOf(a(i, v, m) to 1.0, a(m, v, j) to 1.0), 180.0, SumIs(listOf(corner(i, v, m), corner(m, v, j)), emptyList(), 180))?.let { listOf(it) } }, sides(v, m, i, j), slow = true) { giveRow(listOf(i, v, j), Reason.STRAIGHT_BACK, it, sides(v, m, i, j)) } } }
        val k = byTurn.size; if (k in 3..6) for (bits in 7 until (1 shl k)) { val sub = byTurn.filterIndexed { i, _ -> bits shr i and 1 == 1 }; if (sub.size < 3 || sub.size < k && sub.any { i -> sub.any { j -> i != j && opp(i, j) } }) continue
            if (sub.indices.all { val i = sub[it]; val j = sub[(it + 1) % sub.size]; !opp(i, j) && sd(v, i, j) > 0 }) turn.add(sub.indices.map { a(sub[it], v, sub[(it + 1) % sub.size]) to 1.0 }, 360.0, Reason.ROUND, seen = { "the corners go all the way round ${names[v]}" }) } }

    private fun lineRules() { val ls = onLine.indices
        for (l in ls) for (m in l + 1 until onLine.size) if (flat(l, m)) { val common = onLine[l].firstOrNull { it in onLine[m] }
            if (common != null) { rule(Reason.ONE_PARALLEL, { ls.firstOrNull { k -> k != l && k != m && onLine[k].none { it in onLine[l] || it in onLine[m] } && L.root(k) == L.root(l) && L.root(k) == L.root(m) }?.let { k -> all(L.same(l, k), L.same(m, k)) } }) { giveRow(onLine[l] + onLine[m], Reason.ONE_PARALLEL, it, null) }; continue }
            if (abs(way(l) cross (at[onLine[m][0]] - at[onLine[l][0]])) < 1e-5 * z) continue
            for (p in onLine[l]) for (q in onLine[m]) { val t = line[p][q]; if (t < 0) continue; val row = listOfNotNull(lineNode[t]); val beyondP = onLine[t].firstOrNull { between(it, p, q) && it != p && it != q }; val beyondQ = onLine[t].firstOrNull { between(it, q, p) && it != p && it != q }
                for (x in onLine[l].filter { it != p }.distinctBy { ray[p][it] }) for (y in onLine[m].filter { it != q }.distinctBy { ray[q][it] }) { val same = sd(p, q, x) == sd(p, q, y); val see = sides(p, q, x, y)
                    fun both(there: Reason, back: Reason, one: Int, two: Int, by: List<Node>) { rule(there, { L.same(l, m)?.let { listOf(it) + by } }) { A.tie(one, two, there, it, see) }; rule(back, { A.same(one, two)?.let { listOf(it) + by } }) { L.tie(l, m, back, it, see) } }
                    if (same) { val one = a(x, p, q); val two = a(y, q, p); val f = { SumIs(listOf(corner(x, p, q), corner(y, q, p)), emptyList(), 180) }
                        rule(Reason.COINTERIOR, { L.same(l, m)?.let { listOf(it) } }) { turn.add(listOf(one to 1.0, two to 1.0), 180.0, Reason.COINTERIOR, it, see, Node(f()).also { nd -> nd.by += Why(Reason.COINTERIOR, it, see) }) }
                        rule(Reason.COINTERIOR_BACK, { turn.find(listOf(one to 1.0, two to 1.0), 180.0, f())?.let { listOf(it) } }, slow = true) { L.tie(l, m, Reason.COINTERIOR_BACK, it, see) }
                        if (beyondP != null) both(Reason.CORRESPONDING, Reason.CORRESPONDING_BACK, a(beyondP, p, x), a(p, q, y), row); if (beyondQ != null) both(Reason.CORRESPONDING, Reason.CORRESPONDING_BACK, a(beyondQ, q, y), a(q, p, x), row) }
                    else { both(Reason.ALTERNATE, Reason.ALTERNATE_BACK, a(x, p, q), a(y, q, p), emptyList()); if (beyondP != null && beyondQ != null) both(Reason.ALTERNATE, Reason.ALTERNATE_BACK, a(beyondP, p, x), a(beyondQ, q, y), row) } } } }
        for (l in ls) for (m in ls) if (l != m && upright(l, m)) { val key = square(l, m); if (l < m) onLine[l].firstOrNull { it in onLine[m] }?.let { v -> for (x in onLine[l].filter { it != v }.distinctBy { ray[v][it] }) for (y in onLine[m].filter { it != v }.distinctBy { ray[v][it] }) { val c = a(x, v, y); val r = A.number(90.0)
                rule(Reason.SQUARE, { nodes[key]?.let { listOf(it) } }) { A.tie(c, r, Reason.SQUARE, it, null) }; rule(Reason.SQUARE, { A.same(c, r)?.let { listOf(it) } }) { giveSquare(l, m, Reason.SQUARE, it) } } }
            for (k in ls) if (k != l && flat(m, k)) { rule(Reason.SQUARE_ACROSS, { nodes[key]?.let { q -> L.same(m, k)?.let { listOf(q, it) } } }) { giveSquare(l, k, Reason.SQUARE_ACROSS, it) }; if (m < k) rule(Reason.BOTH_SQUARE, { nodes[key]?.let { q -> nodes[square(l, k)]?.let { listOf(q, it) } } }) { L.tie(m, k, Reason.BOTH_SQUARE, it, null) } } }
        for ((ps, nd) in rows) for (i in ps.indices) for (j in i + 1 until ps.size) for (k in j + 1 until ps.size) { val x = ps[i]; val m = ps[j]; val y = ps[k]; len.add(listOf(s(x, m) to 1.0, s(m, y) to 1.0, s(x, y) to -1.0), 0.0, Reason.SEEN, listOf(nd)); if (!isMid(x, m, y)) continue; val key = middle(m, x, y)
            rule(Reason.MIDDLE, { nodes[key]?.let { listOf(it) } }) { S.tie(s(x, m), s(m, y), Reason.MIDDLE, it, null); for (e in intArrayOf(x, y)) grow.add(listOf(s(e, m) to 1.0, s(x, y) to -1.0), -ln(2.0), Reason.MIDDLE, it) }; rule(Reason.MIDDLE, { S.same(s(x, m), s(m, y))?.let { listOf(it, nd) } }) { giveMiddle(x, m, y, Reason.MIDDLE, it) }
            for ((e, o) in listOf(x to y, y to x)) rule(Reason.MIDDLE, { if (S.same(s(x, m), s(m, y)) != null) null else grow.find(listOf(s(e, m) to 1.0, s(x, y) to -1.0), -ln(2.0), Ratio(side(e, m), side(x, y), Rat.of(1, 2)))?.let { listOf(it, nd) } }, slow = true) { giveMiddle(e, m, o, Reason.MIDDLE, it) }
            for (p in 0 until n) if (line[p][m] >= 0 && line[p][x] >= 0 && line[p][y] >= 0 && sd(x, y, p) != 0 && eq(d(p, x), d(p, y))) { val h = line[p][m]; val b = line[x][y]
                rule(Reason.HALVING_LINE, { nodes[key]?.let { q -> nodes[square(h, b)]?.let { listOf(q, it) } } }) { S.tie(s(p, x), s(p, y), Reason.HALVING_LINE, it, null) }; rule(Reason.HALVING_LINE_BACK, { nodes[key]?.let { q -> S.same(s(p, x), s(p, y))?.let { listOf(q, it) } } }) { giveSquare(h, b, Reason.HALVING_LINE_BACK, it) } } }
        for (x in 0 until n) for (y in x + 1 until n) { val b = line[x][y]; if (b < 0) continue; val far = (0 until n).filter { it != x && it != y && line[it][x] >= 0 && line[it][y] >= 0 && line[it][x] != b && eq(d(it, x), d(it, y)) }
            for (p in far) for (q in far) if (p < q && line[p][q] >= 0) rule(Reason.HALVING_LINE_BACK, { S.same(s(p, x), s(p, y))?.let { u -> S.same(s(q, x), s(q, y))?.let { listOf(u, it) } } }) { giveSquare(line[p][q], b, Reason.HALVING_LINE_BACK, it); onLine[b].firstOrNull { it in onLine[line[p][q]] && isMid(x, it, y) }?.let { m -> giveMiddle(x, m, y, Reason.HALVING_LINE_BACK, it + listOfNotNull(lineNode[b], lineNode[line[p][q]])) } } } }

    /** Rules that look at a triangle from its corner p. */
    private fun cornerRules(p: Int, b: Int, c: Int) { val sb = s(p, b); val sc = s(p, c); val sa = s(b, c)
        if (eq(d(p, b), d(p, c))) { rule(Reason.EQUAL_SIDES, { S.same(sb, sc)?.let { listOf(it) } }) { A.tie(a(p, b, c), a(p, c, b), Reason.EQUAL_SIDES, it, null) }; rule(Reason.EQUAL_CORNERS, { A.same(a(p, b, c), a(p, c, b))?.let { listOf(it) } }) { S.tie(sb, sc, Reason.EQUAL_CORNERS, it, null) } }
        for ((u, v) in listOf(b to c, c to b)) onLine[line[u][v]].firstOrNull { it != u && it != v && between(u, v, it) }?.let { x -> turn.add(listOf(a(p, v, x) to 1.0, a(v, p, u) to -1.0, a(p, u, v) to -1.0), 0.0, Reason.OUTSIDE, listOfNotNull(lineNode[line[u][v]])) }
        if (near90(b, p, c)) { val r = a(b, p, c); val q = A.number(90.0); for ((x, y, w) in listOf(Triple(sb, sc, sa), Triple(sa, sb, sc), Triple(sa, sc, sb))) rule(Reason.PYTHAGORAS, { A.same(r, q)?.let { k -> value(S, x)?.let { i -> value(S, y)?.let { listOf(k, i, it) } } } }) { S.tie(w, S.number(S.size[w]), Reason.PYTHAGORAS, it, null) }
            rule(Reason.PYTHAGORAS_BACK, { all(value(S, sb), value(S, sc), value(S, sa)) }) { A.tie(r, q, Reason.PYTHAGORAS_BACK, it, null) }
            onLine[line[b][c]].firstOrNull { isMid(b, it, c) && line[p][it] >= 0 }?.let { o -> rule(Reason.HALF_CIRCLE_BACK, { A.same(r, q)?.let { k -> nodes[middle(o, b, c)]?.let { listOf(k, it) } } }) { S.tie(s(o, p), s(o, b), Reason.HALF_CIRCLE_BACK, it, null) } } }
        for (x in onLine[line[b][c]]) if (x != b && x != c && between(b, x, c) && line[p][x] >= 0 && abs(angle(at[b], at[p], at[x]) - angle(at[x], at[p], at[c])) < 1e-6) rule(Reason.BISECTOR, { A.same(a(b, p, x), a(x, p, c))?.let { listOf(it) + listOfNotNull(lineNode[line[b][c]]) } }) { giveRatio(s(b, x), s(x, c), sb, sc, Reason.BISECTOR, it) }
        for (m in onLine[line[p][b]]) if (m != p && m != b && between(p, m, b)) for (k in onLine[line[p][c]]) if (k != p && k != c && between(p, k, c) && line[m][k] >= 0 && flat(line[m][k], line[b][c])) { val l = line[m][k]; val g = line[b][c]; val row = listOfNotNull(lineNode[line[p][b]], lineNode[line[p][c]])
            rule(Reason.SPLIT, { L.same(l, g)?.let { listOf(it) + row } }) { giveRatio(s(p, m), s(p, b), s(p, k), s(p, c), Reason.SPLIT, it); giveRatio(s(p, m), s(m, b), s(p, k), s(k, c), Reason.SPLIT, it) }
            rule(Reason.SPLIT_BACK, { (ratio(s(p, m), s(m, b), s(p, k), s(k, c)) ?: ratio(s(p, m), s(p, b), s(p, k), s(p, c)))?.let { listOf(it) + row } }, slow = true) { L.tie(l, g, Reason.SPLIT_BACK, it, null) }
            if (isMid(p, m, b)) { val one = middle(m, p, b); val two = middle(k, p, c); rule(Reason.MIDLINE, { nodes[one]?.let { q -> nodes[two]?.let { listOf(q, it) } } }) { L.tie(l, g, Reason.MIDLINE, it, null); val t = listOf(s(m, k) to 1.0, s(b, c) to -1.0); fun nd() = Node(Ratio(side(m, k), side(b, c), Rat.of(1, 2))).also { x -> x.by += Why(Reason.MIDLINE, it, null) }
                    val half = nd(); len.add(listOf(s(m, k) to 2.0, s(b, c) to -1.0), 0.0, Reason.MIDLINE, it, null, half); grow.add(t, -ln(2.0), Reason.MIDLINE, it, null, half) }
                for ((o, t, e) in listOf(Triple(one, k, c), Triple(two, m, b))) rule(Reason.MIDLINE_BACK, { nodes[o]?.let { q -> L.same(l, g)?.let { listOf(q, it) + row } } }) { giveMiddle(p, t, e, Reason.MIDLINE_BACK, it) } } } }

    private fun orders(u: IntArray) = arrayOf(intArrayOf(u[0], u[1], u[2]), intArrayOf(u[0], u[2], u[1]), intArrayOf(u[1], u[0], u[2]), intArrayOf(u[1], u[2], u[0]), intArrayOf(u[2], u[0], u[1]), intArrayOf(u[2], u[1], u[0]))
    private fun pairKey(kind: String, t: List<Int>, u: List<Int>): String { val a = t.zip(u).sortedBy { it.first }; val b = u.zip(t).sortedBy { it.first }; val f = a.zip(b).firstOrNull { (x, y) -> x != y }; val o = if (f == null || f.first.first < f.second.first || f.first.first == f.second.first && f.first.second < f.second.second) a else b; return kind + o.joinToString(",") { "${it.first}-${it.second}" } }
    /** Every way two triangles are known to match, corner by corner as given: a reason and what it rests on. */
    private fun tests(t: IntArray, u: IntArray): List<Triple<Reason, Boolean, () -> List<Node>?>> { fun sd(k: Int) = S.same(s(t[(k + 1) % 3], t[(k + 2) % 3]), s(u[(k + 1) % 3], u[(k + 2) % 3]))
        fun an(k: Int) = A.same(a(t[(k + 1) % 3], t[k], t[(k + 2) % 3]), a(u[(k + 1) % 3], u[k], u[(k + 2) % 3]))
        fun right(p: IntArray, k: Int) = A.same(a(p[(k + 1) % 3], p[k], p[(k + 2) % 3]), A.number(90.0))
        val out = ArrayList<Triple<Reason, Boolean, () -> List<Node>?>>(); out += Triple(Reason.SSS, false) { sd(0)?.let { x -> sd(1)?.let { y -> sd(2)?.let { listOf(x, y, it) } } } }
        for (k in 0..2) { val i = (k + 1) % 3; val j = (k + 2) % 3; out += Triple(Reason.SAS, false) { an(k)?.let { x -> sd(i)?.let { y -> sd(j)?.let { listOf(y, x, it) } } } }; out += Triple(Reason.ASA, false) { sd(k)?.let { x -> an(i)?.let { y -> an(j)?.let { listOf(y, x, it) } } } }
            for (q in intArrayOf(i, j)) { out += Triple(Reason.AAS, false) { sd(k)?.let { x -> an(k)?.let { y -> an(q)?.let { listOf(y, it, x) } } } }; if (near90(t[i], t[k], t[j])) out += Triple(Reason.RHS, false) { right(t, k)?.let { x -> right(u, k)?.let { y -> sd(k)?.let { h -> sd(q)?.let { listOf(x, y, h, it) } } } } } } }
        return out }
    private fun likes(t: IntArray, u: IntArray): List<Triple<Reason, Boolean, () -> List<Node>?>> { fun ts(k: Int) = s(t[(k + 1) % 3], t[(k + 2) % 3])
        fun us(k: Int) = s(u[(k + 1) % 3], u[(k + 2) % 3])
        fun an(k: Int) = A.same(a(t[(k + 1) % 3], t[k], t[(k + 2) % 3]), a(u[(k + 1) % 3], u[k], u[(k + 2) % 3]))
        val out = ArrayList<Triple<Reason, Boolean, () -> List<Node>?>>(); for (k in 0..2) { val i = (k + 1) % 3; val j = (k + 2) % 3; out += Triple(Reason.AA, false) { an(i)?.let { x -> an(j)?.let { listOf(x, it) } } }; out += Triple(Reason.SAS_LIKE, true) { an(k)?.let { x -> ratio(ts(i), us(i), ts(j), us(j))?.let { listOf(x, it) } } } }
        out += Triple(Reason.SSS_LIKE, true) { ratio(ts(0), us(0), ts(1), us(1))?.let { x -> ratio(ts(1), us(1), ts(2), us(2))?.let { listOf(x, it) } } }; return out }
    private fun matchAll(nd: Node, x: List<Int>, y: List<Int>, why: Reason) { for (i in x.indices) for (j in 0 until i) { if (s(x[i], x[j]) >= 0 && s(y[i], y[j]) >= 0) S.tie(s(x[i], x[j]), s(y[i], y[j]), why, listOf(nd), null); for (k in x.indices) if (k != i && k != j) A.tie(a(x[i], x[k], x[j]), a(y[i], y[k], y[j]), why, listOf(nd), null) } }
    private fun alikeAll(nd: Node, x: List<Int>, y: List<Int>) { val m = x.size; for (i in 0 until m) for (j in 0 until i) for (k in 0 until m) if (k != i && k != j) A.tie(a(x[i], x[k], x[j]), a(y[i], y[k], y[j]), Reason.LIKE_CORNERS, listOf(nd), null)
        val e = (0 until m).flatMap { i -> (0 until i).map { j -> s(x[i], x[j]) to s(y[i], y[j]) } }.filter { it.first >= 0 && it.second >= 0 }; if (Reason.LIKE_SIDES in rules) for (i in e.indices) for (j in 0 until i) giveRatio(e[j].first, e[j].second, e[i].first, e[i].second, Reason.LIKE_SIDES, listOf(nd)) }
    private fun pairRules() { class T(val t: IntArray, val e: DoubleArray); val ts = triangles.map { t -> T(t, doubleArrayOf(d(t[1], t[2]), d(t[2], t[0]), d(t[0], t[1])).also { it.sort() }) }
        for (i in ts.indices) for (j in i + 1 until ts.size) { val x = ts[i]; val y = ts[j]; val k = y.e[2] / x.e[2]; if (abs(x.e[0] * k - y.e[0]) > 1e-6 * z || abs(x.e[1] * k - y.e[1]) > 1e-6 * z) continue; val same = abs(k - 1) < 1e-6; val t = x.t
            for (u in orders(y.t)) { if ((0..2).any { abs(d(t[it], t[(it + 1) % 3]) * k - d(u[it], u[(it + 1) % 3])) > 1e-6 * z }) continue; fun names(p: IntArray) = p.map { names[it] }
                if (same) { val key = pairKey("same", t.toList(), u.toList()); for ((why, _, need) in tests(t, u)) rule(why, need) { put(key, why, it) { Congruent(names(t), names(u)) } }; rule(Reason.MATCHING, { nodes[key]?.let { listOf(it) } }) { matchAll(it[0], t.toList(), u.toList(), Reason.MATCHING) }
                    val too = pairKey("like", t.toList(), u.toList()); rule(Reason.SAME_LIKE, { nodes[key]?.let { listOf(it) } }) { put(too, Reason.SAME_LIKE, it) { Similar(names(t), names(u)) } } }
                val key = pairKey("like", t.toList(), u.toList()); for ((why, slow, need) in likes(t, u)) if (!same || why == Reason.AA) rule(why, need, slow = slow) { put(key, why, it) { Similar(names(t), names(u)) } }; rule(Reason.LIKE_CORNERS, { nodes[key]?.let { listOf(it) } }) { alikeAll(it[0], t.toList(), u.toList()) } } } }

    private fun shapes(a: Int, b: Int, c: Int, d: Int): String? { val p = listOf(a, b, c, d); val i = p.indexOf(p.min()); val r = p.drop(i) + p.take(i); return "pgram:" + if (r[1] < r[3]) r.joinToString(",") else listOf(r[0], r[3], r[2], r[1]).joinToString(",") }
    private fun shapeRules() {
        for (p in 0 until n) for (q in p + 1 until n) for (t in q + 1 until n) { if (sd(p, q, t) == 0) continue; val o = (0 until n).firstOrNull { it != p && it != q && it != t && at[it].near(at[q] + at[t] - at[p], 1e-6 * z) }; if (o != null && o > p) gram(p, q, o, t)
            val o2 = (0 until n).firstOrNull { it > p && it != q && it != t && at[it].near(at[p] + at[t] - at[q], 1e-6 * z) }; if (o2 != null && o2 > t) gram(p, q, t, o2) }
        fun turns(ps: List<Int>) { val m = ps.size; if (ps.indices.all { line[ps[it]][ps[(it + 1) % m]] >= 0 } && ps.indices.map { sd(ps[it], ps[(it + 1) % m], ps[(it + 2) % m]) }.distinct().singleOrNull().let { it != null && it != 0 } && convex(ps.map { at[it] })) turn.add(ps.indices.map { a(ps[it], ps[(it + 1) % m], ps[(it + 2) % m]) to 1.0 }, (m - 2) * 180.0, Reason.POLYGON) }
        if (n < 10) for (i in 0 until n) for (j in i + 1 until n) for (k in j + 1 until n) for (l in k + 1 until n) { turns(listOf(i, j, k, l)); turns(listOf(i, k, j, l)); turns(listOf(i, j, l, k)) }
        for (f in fig.faces) if (f.size > 4 || n >= 10 && f.size == 4) turns(f.map { id.getValue(it) }) }
    private fun gram(p: Int, q: Int, r: Int, t: Int) { val lines = intArrayOf(line[p][q], line[q][r], line[r][t], line[t][p]); if (lines.any { it < 0 }) return; val key = shapes(p, q, r, t)!!; if (!grams.add(key)) return; val fact = { Parallelogram(listOf(p, q, r, t).map { names[it] }) }; val (pq, qr, rt, tp) = lines
        val m = (0 until n).firstOrNull { isMid(p, it, r) && isMid(q, it, t) }
        fun test(why: Reason, need: () -> List<Node>?) = rule(why, need) { put(key, why, it, null, fact) }
        fun par(l: Int, k: Int) = L.same(l, k)
        test(Reason.PARALLELOGRAM) { par(pq, rt)?.let { x -> par(qr, tp)?.let { listOf(x, it) } } }; test(Reason.PARALLELOGRAM_SIDES) { S.same(s(p, q), s(r, t))?.let { x -> S.same(s(q, r), s(t, p))?.let { listOf(x, it) } } }
        test(Reason.PARALLELOGRAM_PAIR) { S.same(s(p, q), s(r, t))?.let { x -> par(pq, rt)?.let { listOf(x, it) } } }; test(Reason.PARALLELOGRAM_PAIR) { S.same(s(q, r), s(t, p))?.let { x -> par(qr, tp)?.let { listOf(x, it) } } }
        test(Reason.PARALLELOGRAM_CORNERS) { A.same(a(p, q, r), a(r, t, p))?.let { x -> A.same(a(q, r, t), a(t, p, q))?.let { listOf(x, it) } } }; if (m != null) test(Reason.PARALLELOGRAM_HALVES) { nodes[middle(m, p, r)]?.let { x -> nodes[middle(m, q, t)]?.let { listOf(x, it) } } }
        fun give(why: Reason, then: (List<Node>) -> Unit) = rule(why, { nodes[key]?.let { listOf(it) } }, give = then)
        give(Reason.OPPOSITE_PARALLEL) { L.tie(pq, rt, Reason.OPPOSITE_PARALLEL, it, null); L.tie(qr, tp, Reason.OPPOSITE_PARALLEL, it, null) }; give(Reason.OPPOSITE_SIDES) { S.tie(s(p, q), s(r, t), Reason.OPPOSITE_SIDES, it, null); S.tie(s(q, r), s(t, p), Reason.OPPOSITE_SIDES, it, null) }
        give(Reason.OPPOSITE_CORNERS) { A.tie(a(p, q, r), a(r, t, p), Reason.OPPOSITE_CORNERS, it, null); A.tie(a(q, r, t), a(t, p, q), Reason.OPPOSITE_CORNERS, it, null) }
        if (m != null) give(Reason.DIAGONALS) { val row = listOfNotNull(lineNode[line[p][r]], lineNode[line[q][t]]); giveMiddle(p, m, r, Reason.DIAGONALS, it + row); giveMiddle(q, m, t, Reason.DIAGONALS, it + row) } }

    private fun circleRules(r: Round) { val o = r.c; val on = r.on; val by = listOf(r.node); val right = A.number(90.0)
        for (i in on.indices) for (j in 0 until i) { val x = on[i]; val y = on[j]; val rest = on.filter { it != x && it != y }
            if (o >= 0 && Reason.RADII in rules) S.tie(s(o, x), s(o, y), Reason.RADII, by, null)
            for (c in rest) for (e in rest) if (c < e) { val u = a(x, c, y); val w = a(x, e, y); if (u < 0 || w < 0) continue; if (sd(x, y, c) == sd(x, y, e)) { if (Reason.SAME_ARC in rules) A.tie(u, w, Reason.SAME_ARC, by, sides(x, y, c, e)) } else turn.add(listOf(u to 1.0, w to 1.0), 180.0, Reason.CYCLIC, by, sides(x, y, c, e)) }
            if (o < 0) continue; val across = line[x][o] >= 0 && line[x][o] == line[y][o] && between(x, o, y); val so = sd(x, y, o); val mid = a(x, o, y)
            for (c in rest) { val u = a(x, c, y); if (u < 0) continue; if (across) { val f = by + listOfNotNull(lineNode[line[x][o]]); for (why in listOf(Reason.HALF_CIRCLE, Reason.CENTRE)) if (why in rules) A.tie(u, right, why, f, null) }
                else if (so != 0 && mid >= 0) { if (sd(x, y, c) == so) turn.add(listOf(mid to 1.0, u to -2.0), 0.0, Reason.CENTRE, by, sides(x, y, c, o)) else turn.add(listOf(mid to 1.0, u to 2.0), 360.0, Reason.CENTRE, by, sides(x, y, c, o)) } }
            val l = line[x][y]; if (l >= 0 && so != 0) for (m in onLine[l]) if (isMid(x, m, y) && line[o][m] >= 0) { val key = square(line[o][m], l); rule(Reason.CHORD, { nodes[key]?.let { listOf(it) + by } }) { giveMiddle(x, m, y, Reason.CHORD, it) }; rule(Reason.CHORD_BACK, { nodes[middle(m, x, y)]?.let { listOf(it) + by } }) { giveSquare(line[o][m], l, Reason.CHORD_BACK, it) } }
            if (l >= 0 && mid >= 0 && !across) for (p in on.indices) for (q in 0 until p) if (p * 99 + q < i * 99 + j && line[on[p]][on[q]] >= 0 && eq(d(on[p], on[q]), d(x, y))) { val w = a(on[p], o, on[q]); if (w < 0 || A.isNumber(w)) continue; val e = s(on[p], on[q]); rule(Reason.EQUAL_CHORDS, { S.same(s(x, y), e)?.let { listOf(it) + by } }) { A.tie(mid, w, Reason.EQUAL_CHORDS, it, null) }; rule(Reason.EQUAL_CHORDS_BACK, { A.same(mid, w)?.let { listOf(it) + by } }) { S.tie(s(x, y), e, Reason.EQUAL_CHORDS_BACK, it, null) } } }
        if (o >= 0) for (p in on) { val k = line[o][p]; if (k < 0) continue
            for (l in onLine.indices) if (l != k && p in onLine[l] && upright(l, k)) { val key = touch(o, p, l); rule(Reason.TANGENT, { nodes[key]?.let { listOf(it) } }) { giveSquare(l, k, Reason.TANGENT, it) }; val out = onLine[l].first { it != p }; rule(Reason.TANGENT_BACK, { nodes[square(l, k)]?.let { listOf(it) + by } }) { put(key, Reason.TANGENT_BACK, it) { Touches(side(out, p), names[o], names[p]) } }
                for (x in onLine[l]) if (x != p) { for (q in on) if (q < p && line[x][q] >= 0) { val other = touch(o, q, line[x][q]); rule(Reason.EQUAL_TANGENTS, { nodes[key]?.let { u -> nodes[other]?.let { listOf(u, it) + by } } }) { S.tie(s(x, p), s(x, q), Reason.EQUAL_TANGENTS, it, null) } }
                    for (b in on) if (b != p && line[p][b] >= 0) for (c in on) if (c != p && c != b && a(p, c, b) >= 0) rule(Reason.TANGENT_CHORD, { nodes[key]?.let { listOf(it) + by } }) { val see = sides(p, b, x, c); if (sd(p, b, x) != sd(p, b, c)) A.tie(a(x, p, b), a(p, c, b), Reason.TANGENT_CHORD, it, see) else turn.add(listOf(a(x, p, b) to 1.0, a(p, c, b) to 1.0), 180.0, Reason.TANGENT_CHORD, it, see) } } } } }
    private fun concyclicRules() { for (x in 0 until n) for (y in x + 1 until n) for (c in 0 until n) if (c != x && c != y && sd(x, y, c) != 0) { val o = around(at[x], at[y], at[c]) ?: continue
        for (e in c + 1 until n) if (e != x && e != y && o.has(at[e], 1e-6 * z) && sd(x, y, e) != 0) { val u = a(x, c, y); val w = a(x, e, y); if (u < 0 || w < 0) continue; val four = listOf(x, y, c, e); val see = sides(x, y, c, e); fun new() = rounds.none { it.on.containsAll(four) }
            if (sd(x, y, c) == sd(x, y, e)) rule(Reason.SAME_ARC_BACK, { if (new()) A.same(u, w)?.let { listOf(it) } else null }, slow = true) { giveRound(-1, four, Reason.SAME_ARC_BACK, it, see) }
            else rule(Reason.CYCLIC_BACK, { if (new()) turn.find(listOf(u to 1.0, w to 1.0), 180.0, SumIs(listOf(corner(x, c, y), corner(x, e, y)), emptyList(), 180))?.let { listOf(it) } else null }, slow = true) { giveRound(-1, four, Reason.CYCLIC_BACK, it, see) } } } }
    /** Points found to be equally far from one point lie on a circle round it. */
    private fun distances() { if (Reason.ONE_DISTANCE !in rules) return; for (o in 0 until n) for (g in (0 until n).filter { it != o && line[o][it] >= 0 }.groupBy { S.root(s(o, it)) }.values) if (g.size > 2) giveRound(o, g, Reason.ONE_DISTANCE, g.drop(1).map { S.same(s(o, g[0]), s(o, it))!! }) }

    // ---- Asking ----
    /** The place where [f] is known, or null. [as_] puts a given fact there. */
    fun find(f: Fact, as_: Node? = null): Node? { fun i(s: String) = id.getValue(s)
        fun v(x: Side) = s(i(x.a), i(x.b))
        fun v(x: Corner) = a(i(x.a), i(x.v), i(x.b))
        fun v(p: Part) = if (p is Side) v(p) else v(p as Corner)
        fun l(x: Side) = line[i(x.a)][i(x.b)]
        fun wise(nd: Node?, reason: Reason) = nd?.let { x -> Node(f).also { it.by += Why(reason, listOf(x), null) } }
        return when (f) { is SameLength -> S.same(v(f.x), v(f.y)); is SameAngle -> A.same(v(f.x), v(f.y))
            is AngleIs -> { val x = v(f.x); val k = f.deg.toDouble(); if (x < 0) null else if (A.isNumber(x)) (if (abs(k - 180) < 1e-6) wise(lineNode[line[i(f.x.v)][i(f.x.a)]], Reason.STRAIGHT) else null) else value(A, x)?.takeIf { abs(A.size[A.value(x)] - k) < 1e-5 } ?: turn.find(listOf(x to 1.0), k, f) }
            is LengthIs -> { val x = v(f.x); val k = f.len.toDouble(); if (x < 0) null else value(S, x)?.takeIf { abs(S.size[S.value(x)] - k) < 1e-5 * z } }
            is Parallel -> { val x = l(f.x); val y = l(f.y); if (x < 0 || y < 0 || x == y) null else L.same(x, y) }
            is SquareOn -> { val x = l(f.x); val y = l(f.y); if (x < 0 || y < 0) null else nodes[square(x, y)] }
            is InRow -> { val p = f.row.map(::i); val r = line[p[0]][p[1]]; if (r >= 0 && lineNode[r] != null && p.all { it in onLine[r] } && f.off(fig) < 1e-4) (if (onLine[r].size == p.size) lineNode[r] else wise(lineNode[r], Reason.SEEN)) else null }
            is Midpoint -> nodes[middle(i(f.m), i(f.of.a), i(f.of.b))]
            is OnCircle -> rounds.firstOrNull { r -> (f.centre == null || r.c == i(f.centre)) && f.on.all { i(it) in r.on } }?.let { r -> if (r.on.size == f.on.size && (f.centre == null) == (r.c < 0)) r.node else wise(r.node, Reason.SEEN) }
            is Touches -> nodes[touch(i(f.centre), i(f.at), l(f.line))]; is Parallelogram -> f.ps.map(::i).let { nodes[shapes(it[0], it[1], it[2], it[3])!!] }
            is SumIs -> (if (f.left[0] is Side) len else turn).find(f.left.map { v(it) to 1.0 } + f.right.map { v(it) to -1.0 }, f.plus.toDouble(), f)
            is Ratio -> { val c = f.c; val d = f.d; if (f.a is Corner) (if (c != null) null else turn.find(listOf(v(f.a) to 1.0, v(f.b) to -f.k.toDouble()), 0.0, f))
                else grow.find(listOf(v(f.a) to 1.0, v(f.b) to -1.0) + (if (c != null && d != null) listOf(v(c) to -1.0, v(d) to 1.0) else emptyList()), ln(f.k.toDouble()), f) ?: if (c == null) len.find(listOf(v(f.a) to 1.0, v(f.b) to -f.k.toDouble()), 0.0, f) else null }
            is Congruent, is Similar -> { val same = f is Congruent; val x = (if (f is Congruent) f.x else (f as Similar).x).map(::i); val y = (if (f is Congruent) f.y else (f as Similar).y).map(::i); val key = pairKey(if (same) "same" else "like", x, y)
                if (as_ != null) { val o = nodes[key]; if (o == null) { nodes[key] = as_; changed = true } else o.by.addAll(0, as_.by); return as_ }
                nodes[key] ?: if (x.size != 3 || !f.holds(fig, 1e-5)) null else if (x.toSet() == y.toSet()) { val t = x.toIntArray(); val u = y.toIntArray(); (if (same) tests(t, u) else likes(t, u)).mapNotNull { (why, _, need) -> if (why in rules) need()?.let { Why(why, it, null) } else null }.takeIf { it.isNotEmpty() }?.let { w -> Node(f).also { it.by += w } } }
                else null }
            is SameArea -> { val x = f.x.map(::i); val y = f.y.map(::i); if (x.size != 3 || y.size != 3 || !f.holds(fig, 1e-5)) null else orders(y.toIntArray()).firstNotNullOfOrNull { u -> nodes[pairKey("same", x, u.toList())] }?.takeIf { Reason.SAME_SIZE in rules }?.let { wise(it, Reason.SAME_SIZE) } ?: base(f, x, y) }
            is Claim -> null } }
    /** Equal bases on one line, and tops at one point or on a line parallel to it. */
    private fun base(f: Fact, x: List<Int>, y: List<Int>): Node? { if (Reason.SAME_BASE !in rules) return null; for (t in orders(x.toIntArray())) for (u in orders(y.toIntArray())) { val l = line[t[1]][t[2]]; if (t[1] > t[2] || l < 0 || line[u[1]][u[2]] != l) continue; val len = S.same(s(t[1], t[2]), s(u[1], u[2])) ?: continue
        val top = if (t[0] == u[0]) emptyList() else if (line[t[0]][u[0]] >= 0) L.same(line[t[0]][u[0]], l)?.let { listOf(it) } ?: continue else continue; return Node(f).also { it.by += Why(Reason.SAME_BASE, listOf(len) + top, null) } }; return null }

    fun whys(nd: Node): List<Why> = nd.all ?: (nd.by + (S.through(nd) + A.through(nd) + L.through(nd)).filter { w -> nd.by.none { it.reason == w.reason && it.from.toSet() == w.from.toSet() } }).also { nd.all = it }
    /** Reasons that end a proof of [goal], looking past the small ones. */
    fun reasons(goal: Node): List<Reason> { val out = LinkedHashSet<Reason>(); val been = HashSet<Node>(); fun look(x: Node, deep: Int) { if (!been.add(x)) return; for (w in whys(x)) if (!w.reason.small && w.reason != Reason.SUMS) out += w.reason else if (deep > 0) for (y in w.from) look(y, deep - 1) else if (w.reason == Reason.SUMS) out += w.reason }
        look(goal, 3); if (whys(goal).any { it.reason == Reason.SUMS }) out += Reason.SUMS; return out.toList() }
    fun uses(goal: Node, rs: List<Reason>): Boolean { val been = HashSet<Node>(); val q = ArrayList<Node>(); q += goal; var i = 0; while (i < q.size) { val x = q[i++]; if (!been.add(x)) continue; for (w in whys(x)) { if (w.reason in rs) return true; q += w.from } }; return false }
    /** Says nothing: a ratio of equal lengths. */
    private fun idle(f: Fact) = f is Ratio && f.c != null && (f.a == f.b || f.a == f.c || abs(f.a.size(fig) - f.b.size(fig)) < 1e-6 * z || abs(f.a.size(fig) - f.c.size(fig)) < 1e-6 * z)
    /** Every fact found that is not simply given, the easiest to reach first. */
    fun told(): List<Node> { val xs = (S.nodes() + A.nodes() + L.nodes() + nodes.values + rounds.map { it.node } + rows.map { it.second }).filter { x -> !idle(x.fact) && x.by.none { it.reason == Reason.GIVEN || it.reason == Reason.SEEN || it.reason == Reason.SHARED } }.distinctBy { it.fact }; weigh(xs); return xs.filter { it.low < FAR }.sortedBy { it.low } }

    /** Ratios and sums that a rule gave in one go. They are left out of [told], where they would crowd out the rest. */
    fun sums(): List<Node> = (len.eqs + turn.eqs + grow.eqs).mapNotNull { it.node }.filter { x -> !idle(x.fact) && x.by.none { it.reason == Reason.GIVEN } }.distinctBy { it.fact }

    // ---- Finding short proofs ----
    /** For everything [goals] rest on: low, the longest chain that cannot be avoided, and sum, the cost of the cheapest tree. */
    private fun weigh(goals: List<Node>): List<Node> { val been = LinkedHashSet<Node>(); val q = ArrayList(goals); var i = 0; while (i < q.size) { val x = q[i++]; if (been.add(x)) for (w in whys(x)) q += w.from }
        for (x in been) { x.low = FAR; x.sum = FAR }; val order = been.toList().asReversed(); var again = true
        while (again) { again = false; for (x in order) for (w in whys(x)) { var lo = 0; var su = 0; for (y in w.from) { lo = max(lo, y.low); su = minOf(FAR, su + y.sum) }; if (lo >= FAR) continue; if (lo + w.cost < x.low) { x.low = lo + w.cost; again = true }; if (su + w.cost < x.sum) { x.sum = su + w.cost; again = true } } }
        return order }
    fun routes(goal: Node, most: Int): List<Route> { weigh(listOf(goal)); if (goal.low >= FAR) return emptyList()
        class Found(val cost: Int, val why: Map<Node, Why>, val mark: Set<String>); val found = ArrayList<Found>(); var left = if (most == 1) 1500 else 6000
        fun runs(why: Map<Node, Why>): Boolean { val state = HashMap<Node, Int>(); fun go(x: Node): Boolean { val s = state[x]; if (s == 2) return true; if (s == 1) return false; state[x] = 1; for (y in why.getValue(x).from) if (!go(y)) return false; state[x] = 2; return true }; return go(goal) }
        fun keep(cost: Int, why: Map<Node, Why>) { if (!runs(why)) return; val mark = why.entries.filter { !it.value.reason.small }.map { "${it.value.reason}${it.key.fact.key}" }.toSet(); val twin = found.firstOrNull { it.mark == mark || most > 1 && (it.mark.containsAll(mark) || mark.containsAll(it.mark)) }; if (twin != null) { if (twin.cost <= cost) return; found.remove(twin) }; found += Found(cost, HashMap(why), mark); found.sortBy { it.cost }; while (found.size > most) found.removeAt(found.size - 1) }
        // First a good proof for each way the goal can end: the cheapest tree, then one swap after another while it gets shorter, since steps can be shared.
        fun open(x: Node) = whys(x).filter { w -> w.from.none { it.sum >= FAR } }
        val cheap = HashMap<Node, Why>()
        fun cheapest(x: Node) = cheap.getOrPut(x) { open(x).minBy { w -> w.cost + w.from.sumOf { it.sum.toLong() } } }
        fun close(base: Map<Node, Why>): LinkedHashMap<Node, Why> { val why = LinkedHashMap<Node, Why>(); val q = ArrayList<Node>(); q += goal; var i = 0; while (i < q.size) { val x = q[i++]; if (x in why) continue; val w = base[x] ?: cheapest(x); why[x] = w; q += w.from }; return why }
        fun price(why: Map<Node, Why>) = why.values.sumOf { it.cost }
        for (last in open(goal).sortedBy { w -> w.cost + w.from.sumOf { it.sum.toLong() } }.take(8)) { var now = close(mapOf(goal to last)); var cost = price(now) + if (runs(now)) 0 else FAR; var again = true; var turns = 0
            while (again && turns++ < 12) { again = false; for (x in now.keys.toList()) { if (x === goal || x !in now) continue; for (w in open(x)) { if (w === now[x]) continue; val t = close(now + (x to w)); val c = price(t); if (c < cost && runs(t)) { now = t; cost = c; again = true } } } }
            keep(cost, now) }
        fun limit() = if (found.isEmpty()) FAR else if (most == 1) found[0].cost else if (found.size < most) found[0].cost + 350 else minOf(found[0].cost + 350, found.last().cost)
        val chosen = LinkedHashMap<Node, Why>(); fun least(x: Node) = whys(x).minOf { it.cost }
        fun go(todo: Set<Node>, cost: Int) { if (left-- < 0) return; if (todo.isEmpty()) { keep(cost, chosen); return }; if (cost + max(todo.maxOf { it.low }, todo.sumOf { least(it) }) >= limit()) return
            val x = todo.maxBy { it.low }; for (w in whys(x).filter { w -> w.from.none { it.low >= FAR } }.sortedBy { w -> w.cost + w.from.sumOf { if (it in chosen || it in todo) 0L else it.sum.toLong() } }) { if (w.from.any { it === goal }) continue; chosen[x] = w; val next = LinkedHashSet(todo); next.remove(x); for (y in w.from) if (y !in chosen) next += y; go(next, cost + w.cost); chosen.remove(x); if (left < 0) return } }
        go(setOf(goal), 0)
        return found.map { f -> val steps = ArrayList<Step>(); val uses = LinkedHashSet<Fact>(); val been = HashSet<Node>(); val said = HashSet<Fact>()
            fun tell(x: Node) { if (!been.add(x)) return; val w = f.why.getValue(x); for (y in w.from) tell(y); if (w.reason == Reason.GIVEN) uses += x.fact else if (w.reason != Reason.SEEN && w.reason != Reason.SHARED && said.add(x.fact)) steps += Step(x.fact, w.reason, w.from.map { it.fact }, w.seen?.invoke()) }
            tell(goal); Route(steps, uses.toList()) } }

    /** Facts that are true in the figure but not shown, one for each way two unlinked things look equal. */
    fun hopes(): List<Fact> { val out = ArrayList<Fact>(); for ((c, by) in listOf(S to 1e-6 * z, A to 1e-6)) { val seen = HashSet<Pair<Int, Int>>(); val xs = (0 until c.count).filter { !c.isNumber(it) }; for (x in xs) for (y in xs) if (x < y && abs(c.size[x] - c.size[y]) < by && c.root(x) != c.root(y) && seen.add(minOf(c.root(x), c.root(y)) to max(c.root(x), c.root(y)))) out += if (c === S) SameLength(c.part[x] as Side, c.part[y] as Side) else SameAngle(c.part[x] as Corner, c.part[y] as Corner) }
        for (l in onLine.indices) for (m in 0 until l) if (flat(l, m) && onLine[l].none { it in onLine[m] } && L.root(l) != L.root(m)) out += Parallel(whole(m), whole(l)) else if (upright(l, m) && nodes[square(l, m)] == null) out += SquareOn(whole(m), whole(l)); return out }
    private companion object { const val FAR = 1_000_000 }
}
