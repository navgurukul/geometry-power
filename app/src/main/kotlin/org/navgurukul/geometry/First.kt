package org.navgurukul.geometry

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.area
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.corners
import org.navgurukul.geometry.core.geo.cut
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.geo.traits
import org.navgurukul.geometry.core.learn.Depth
import org.navgurukul.geometry.core.learn.Evidence
import org.navgurukul.geometry.core.learn.Learner
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sense
import kotlin.math.abs
import kotlin.random.Random

// The play of the first five minutes, with no screens in it: what is laid out, and what each thing a person does says about them.
// Every reading here is soft. It moves a starting guess a little, and the person's own answers soon outweigh it.

/** Keys to be turned into their holes. */
object Keys {
    /** Where each key starts, in degrees away from its hole, anticlockwise above 0: each further round than the last. */
    fun turns(rng: Random) = listOf(rng.nextInt(38, 56), rng.nextInt(92, 118), rng.nextInt(148, 170)).map { if (rng.nextBoolean()) it.toDouble() else -it.toDouble() }
    /** How the holes themselves lie, so that no key ends upright and none like another. */
    fun holes(rng: Random) = listOf(rng.nextInt(20, 60), rng.nextInt(110, 160), rng.nextInt(-75, -30)).map { it.toDouble() }
    /** This near, in degrees, the key drops in. */
    const val CATCH = 6.0
    /** Degrees still to go, −180 to 180. */
    fun off(deg: Double) = norm(deg).let { if (it > 180) it - 360 else it }

    /** Follows one key home: how long the person thought, apart from the turning itself, and whether they set off the short way round. */
    class Path(private val from: Double, private val began: Long) {
        private var at = from; private var last = began; private var moving = 0L; private var way = 0.0
        var shortWay: Boolean? = null; private set
        fun turned(by: Double, now: Long) { if (now - last < 150 && abs(by) > 0.2) moving += now - last; last = now; at += by; way += by; if (shortWay == null && abs(way) > 12) shortWay = way * from < 0 }
        fun thought(now: Long) = (now - began - moving).coerceAtLeast(0)
    }
    /**
     * [thought] is in milliseconds, one for each key. A finger finds the way partly by trying, so the first key only sets this person's own pace:
     * what counts is how much longer the further turns made them think.
     */
    fun learn(l: Learner, turns: List<Double>, thought: List<Long>, short: List<Boolean>): Learner { var t = l.turning; if (turns.isEmpty()) return l
        val pace = t.base * 1000 + t.cost(turns[0]) - thought[0]
        for (i in 1 until minOf(turns.size, thought.size, short.size)) t = t.after(turns[i], (pace + thought[i]).toLong().coerceAtLeast(500), short[i], guess = 0.5)
        return l.copy(turning = t) }
}

/** Six loose shapes, and every rule the phone knows by which someone might put them in two groups. */
object Groups {
    /** Two are three-sided, thin, turned or square-cornered in every mix, so that no two rules make the same groups. Sizes are in dp. */
    val shapes: List<List<P>> = listOf(
        posed(listOf(P(0, 0), P(44, 0), P(0, 33)), 24.0),                       // a small square-cornered triangle, turned
        posed(listOf(P(0, 0), P(52, 0), P(26, 45.0333)), 0.0),                   // a small triangle with three equal sides
        posed(listOf(P(0, 0), P(94, 0), P(33, 25)), 0.0),                        // a long thin triangle, no two sides equal
        posed(listOf(P(0, 0), P(92, 0), P(92, 27), P(0, 27)), 0.0),              // a long rectangle
        posed(listOf(P(0, 0), P(18, 17), P(0, 48), P(-18, 17)), 33.0),           // a small kite, turned
        posed(listOf(P.O, P.polar(51.0, 0.0), P.polar(51.0, 0.0) + P.polar(51.0, 48.0), P.polar(51.0, 48.0)), 66.0)) // a big diamond on its corner, four equal sides
    private fun posed(ps: List<P>, deg: Double) = ps.map { spin(it, P.O, deg) }.let { qs -> val lo = P(qs.minOf { it.x }, qs.minOf { it.y }); val hi = P(qs.maxOf { it.x }, qs.maxOf { it.y }); qs.map { it - (lo + hi) / 2.0 } }

    /** [say] finishes "I think you went by …". [look] is the look someone minds who sorts this way; null for a property that stays when the shape is turned, stretched or grown. */
    enum class Rule(val say: String, val looks: Boolean, val look: String? = null, val has: (List<P>) -> Boolean) {
        SIDES("how many sides", false, has = { it.size == 3 }),
        SQUARE("square corners", false, has = { traits(it).squareCorners.isNotEmpty() }),
        ALL_EQUAL("all sides the same length", false, has = { ps -> traits(ps).equalSides.any { it.size == ps.size } }),
        SOME_EQUAL("sides that match", false, has = { traits(it).equalSides.isNotEmpty() }),
        PARALLEL("sides that run the same way", false, has = { traits(it).parallel.isNotEmpty() }),
        TURNED("how they are turned", true, "tilt", { Look.of(it).tilt > 0.2 }),
        THIN("long and thin", true, "thin", { across(it).let { (w, l) -> w < 0.34 * l } }),
        SIZE("big and small", true, "small", { across(it).second > 70 }),
        POINTED("sharp points", true, null, { corners(it).min() < 55 });
        /** For each shape, whether it falls on the "yes" side. */
        val splits: List<Boolean> by lazy { shapes.map(has) }
    }
    /** Narrowest and longest way across. */
    private fun across(ps: List<P>): Pair<Double, Double> { val long = ps.maxOf { a -> ps.maxOf { it far a } }
        return ps.indices.minOf { i -> val u = (ps[(i + 1) % ps.size] - ps[i]).left.unit; ps.maxOf { it dot u } - ps.minOf { it dot u } } to long }

    /** What the phone makes of a grouping: each rule with its chance, best first, and the chance that it was a rule of their own. */
    class Reading(val rules: List<Pair<Rule, Double>>, val own: Double, val exact: Boolean) {
        val rule get() = rules[0].takeIf { it.second > 0.5 }?.first
        /** One line about what was seen. Never whether it was right: any grouping is. */
        fun says(before: Rule? = null): String { val r = rule; return when {
            r != null && r == before -> "'${cap(r.say)}' again. You really see that."
            r != null -> "I think you went by '${r.say}'."
            rules[0].second + rules[1].second > 0.55 -> "Is it '${rules[0].first.say}', or '${rules[1].first.say}'? Only you know."
            else -> "I can't tell what your rule was. It is all your own."
        } }
        private fun cap(s: String) = s.replaceFirstChar { it.uppercase() }
    }
    /** Weighs every rule against a grouping ([top] says which shapes lie together), allowing for a slip or two. */
    fun read(top: List<Boolean>): Reading {
        val w = Rule.entries.map { r -> val same = r.splits.indices.count { r.splits[it] == top[it] }; r to 0.85 / Rule.entries.size * 0.5 * (slips(6 - same) + slips(same)) }
        val own = 0.15 / 62; val sum = w.sumOf { it.second } + own
        return Reading(w.map { it.first to it.second / sum }.sortedByDescending { it.second }, own / sum, Rule.entries.any { r -> r.splits == top || r.splits.map { !it } == top })
    }
    private fun slips(n: Int) = Math.pow(0.12, n.toDouble()) * Math.pow(0.88, 6.0 - n)

    /**
     * Seeing a property is a sign of thinking past looks. Going by looks once says little, since anyone may; going by looks both times says a little more,
     * and tells which look this eye minds.
     */
    fun learn(l: Learner, seen: List<Rule>): Learner {
        if (seen.isEmpty()) return l; val deep = seen.any { !it.looks }; var out = l
        if (deep || seen.size > 1) { val e = Evidence(TOPIC, "sort", 0.4, deep, 0, stage = Depth.PROPERTIES, guess = 0.3); out = out.copy(depths = out.depths + (TOPIC to (out.depths[TOPIC] ?: Depth()).after(e))) }
        // Sight learns from contrast, so the plain figures they were not drawn to count as well.
        for (r in seen) r.look?.let { for (much in listOf(0.0, 0.8)) out = out.copy(sight = out.sight.after(Evidence(TOPIC, "sort", 0.4, much == 0.0, 0, look = Look.only(it, much), guess = 0.5))) }
        return out
    }
    /** "What makes it a triangle": the topic where looks and properties first part. */
    private const val TOPIC = "g06"
}

/** One swipe, two parts, a pair of scales. */
object Halves {
    /** The last one is the surprise: every line through its middle halves it. */
    val shapes: List<List<P>> = listOf(listOf(P(0, 0), P(10, 1.5), P(3, 9)), listOf(P(0, 0), P(10, 0), P(10, 3), P(0, 8.5)), listOf(P(0, 0), P(8, 0), P(11.5, 6.5), P(3.5, 6.5)))
    /** Laid at a slant, about its own balance point. */
    fun posed(i: Int, rng: Random): List<P> { val turn = rng.nextInt(12, 40) * (if (rng.nextBoolean()) 1.0 else -1.0); val m = middle(shapes[i]); return shapes[i].map { spin(it - m, P.O, turn) } }
    /** The balance point. */
    fun middle(ps: List<P>): P { var a = 0.0; var c = P.O; for (i in ps.indices) { val p = ps[i]; val q = ps[(i + 1) % ps.size]; val k = p cross q; a += k; c += (p + q) * k }; return c / (3 * a) }

    /** Two parts of one shape. [high] is the one that lay higher up (or further left, when neither did). */
    class Parts(val high: List<P>, val low: List<P>) {
        val a = area(high); val b = area(low)
        /** The bigger part measured by the smaller one: 1 is a perfect half. */
        val times = maxOf(a, b) / minOf(a, b)
        /** −1 when the high part is far heavier, 1 when the low one is, 0 when level. */
        val lean = (b - a) / (a + b)
    }
    /** Null when the swipe missed, or only grazed a corner. */
    fun cut(ps: List<P>, from: P, to: P): Parts? { if (from far to < 1e-6) return null; val (l, r) = cut(ps = ps, a = from, b = to); if (l.isEmpty() || r.isEmpty() || minOf(area(l), area(r)) < 0.004 * area(ps)) return null
        val p = centroid(l); val q = centroid(r); val first = if (abs(p.y - q.y) > 0.25 * abs(p.x - q.x)) p.y > q.y else p.x < q.x; return if (first) Parts(l, r) else Parts(r, l) }
    /** What the scales show, in words. [near] says whether it is within what this eye can be asked for, which only softens a small difference: what anyone can see is said as it is. */
    fun says(parts: Parts, near: Boolean): String { val more = if (parts.a > parts.b) "plain" else "striped"; return when {
        parts.times < 1.02 -> "Level. That is 'half', as near as anyone can see."
        parts.times < 1.12 || near && parts.times < 1.2 -> "Very close. The '$more' side is a little bigger."
        parts.times < 1.35 -> "Not far off. The '$more' side is a bit bigger."
        parts.times < 1.75 -> "The '$more' side is about one and a half times as big."
        parts.times < 2.5 -> "The '$more' side is about twice as big."
        else -> "The '$more' side is much bigger."
    } }
    /** They took the high part for half. */
    fun learn(l: Learner, parts: Parts, log: (org.navgurukul.geometry.core.fleet.Event) -> Unit = {}) = l.estimated("start", Sense.AREA, (parts.a + parts.b) / 2, parts.a, log)
    fun near(l: Learner, parts: Parts) = abs(parts.a - (parts.a + parts.b) / 2) <= l.gauge(Sense.AREA).slack((parts.a + parts.b) / 2)
}

/** Why someone came. Kept as [name] in the learner's own world, on the phone. [then] is said on the next screen, so the question is never asked for nothing. */
enum class Why(val label: String, val then: String) {
    SEE("To understand it at last", "Good, then we ask 'why' a lot."),
    SCHOOL("For school or an exam", "Then we go for what stays in your head."),
    CHILD("To help a child", "Then you'll want things to show, not only answers."),
    PUZZLE("I like puzzles", "Good, because everything here is one."),
    WORK("For my work, or to make things", "Then we use real things with real sizes."),
}
