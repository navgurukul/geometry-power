package org.navgurukul.geometry.g37

import org.navgurukul.geometry.core.geo.Congruent
import org.navgurukul.geometry.core.geo.Corner
import org.navgurukul.geometry.core.geo.Fact
import org.navgurukul.geometry.core.geo.Figure
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.Parallel
import org.navgurukul.geometry.core.geo.Reason
import org.navgurukul.geometry.core.geo.SameAngle
import org.navgurukul.geometry.core.geo.SameLength
import org.navgurukul.geometry.core.geo.Side
import org.navgurukul.geometry.core.geo.SquareOn
import org.navgurukul.geometry.core.geo.letters
import kotlin.math.abs
import kotlin.random.Random

// What stands on what. A few figures, everything that can be said of each, every way one saying carries another, and for whatever does NOT
// follow a picture that breaks it (Bends.kt). So each question has two honest answers: here is what it stands on, or here is where it falls.

/** What a socket takes. */
internal enum class Need(val word: String) { SIDE("side"), CORNER("corner"), SQUARE("90° corner"), TWINS("matching triangles"), LINES("parallel lines") }

/** A bracket: a reason that carries one claim on others. The last two look like brackets and carry nothing. */
internal enum class Br(val reason: Reason, val code: String, val plain: String, val needs: List<Need>, val holds: Boolean = true) {
    SSS(Reason.SSS, "SSS", "side, side, side", listOf(Need.SIDE, Need.SIDE, Need.SIDE)),
    SAS(Reason.SAS, "SAS", "side, corner, side", listOf(Need.SIDE, Need.CORNER, Need.SIDE)),
    ASA(Reason.ASA, "ASA", "corner, side, corner", listOf(Need.CORNER, Need.SIDE, Need.CORNER)),
    AAS(Reason.AAS, "AAS", "corner, corner, side", listOf(Need.CORNER, Need.CORNER, Need.SIDE)),
    RHS(Reason.RHS, "RHS", "90° corner, longest side, side", listOf(Need.SQUARE, Need.SIDE, Need.SIDE)),
    PARTS(Reason.MATCHING, "matching parts", "matching triangles have matching parts", listOf(Need.TWINS)),
    ALT(Reason.ALTERNATE, "∥ gives corners", "parallel lines make equal alternate corners", listOf(Need.LINES)),
    ALT_BACK(Reason.ALTERNATE_BACK, "corners give ∥", "equal alternate corners make parallel lines", listOf(Need.CORNER)),
    ISO(Reason.EQUAL_SIDES, "sides give corners", "in one triangle, equal sides make equal corners", listOf(Need.SIDE)),
    ISO_BACK(Reason.EQUAL_CORNERS, "corners give sides", "in one triangle, equal corners make equal sides", listOf(Need.CORNER)),
    SAME(Reason.SAME, "both the same", "both equal the same thing", listOf(Need.SIDE, Need.SIDE)),
    SAME_CORNER(Reason.SAME, "both the same", "both equal the same corner", listOf(Need.CORNER, Need.CORNER)),
    LESS(Reason.SUMS, "take away", "take equal lengths from equal lengths", listOf(Need.SIDE, Need.SIDE)),
    MORE(Reason.SUMS, "add", "add equal lengths to equal lengths", listOf(Need.SIDE, Need.SIDE)),
    HALVES(Reason.SUMS, "halves", "halves of equal lengths are equal", listOf(Need.SIDE, Need.SIDE, Need.SIDE)),
    SQUARE(Reason.SQUARE, "90° corners", "square-on lines make equal corners", listOf(Need.SQUARE)),
    STRAIGHT(Reason.SUMS, "straight line", "two equal corners on a straight line are 90° each", listOf(Need.CORNER)),
    THIRD(Reason.TRIANGLE, "third corner", "two corners match, so the third does", listOf(Need.CORNER, Need.CORNER)),
    TOPS(Reason.TRIANGLE, "equal tops", "two even triangles with equal tops have equal bottom corners", listOf(Need.SIDE, Need.SIDE)),
    AAA(Reason.AAA, "AAA", "corner, corner, corner", listOf(Need.CORNER, Need.CORNER, Need.CORNER), false),
    SSA(Reason.SSA, "SSA", "side, side, corner", listOf(Need.SIDE, Need.SIDE, Need.CORNER), false);
    val twins get() = this in TWINS
    companion object { val TWINS = setOf(SSS, SAS, ASA, AAS, RHS, AAA, SSA) }
}

/** [out] stands on [legs] by this bracket. Facts are numbers in their model. */
internal class Rule(val out: Int, val br: Br, val legs: List<Int>) { val mask = maskOf(legs) }
internal fun bit(i: Int) = 1L shl i
internal fun maskOf(xs: Iterable<Int>) = xs.fold(0L) { m, i -> m or bit(i) }
internal operator fun Long.contains(i: Int) = this and bit(i) != 0L
internal infix fun Long.within(o: Long) = this and o == this

/** The same points somewhere else: everything in [holds] is true there, and the rest may not be. */
internal class Bend(val ps: List<P>, val holds: Long, val off: DoubleArray)

/**
 * One figure drawn even, where all its [facts] are true: the first [stones] are fit to be given or shown, then those anyone can see ([seen]:
 * a side or corner that both triangles share), then helpers. [rules] are all the ways they carry one another.
 */
internal class Model(val id: String, val points: String, val base: List<P>, val sides: List<String>, val rows: List<String>, lengths: String, corners: String, val tris: Pair<String, String>, stones: List<String>, seen: String, private val like: (Random) -> List<P>) {
    private val at = HashMap<Fact, Int>(); val facts = ArrayList<Fact>()
    private val even = figure(base)
    private fun add(f: Fact): Int = at.getOrPut(f) { facts += f; facts.size - 1 }
    fun id(f: Fact) = at[f] ?: -1
    fun id(text: String) = id(Fact.read(text)!!)
    val stones: List<Int> = stones.map { add(Fact.read(it)!!) }
    val seen: Int = add(Fact.read(seen)!!)
    /** The two triangles, matched. */ val twins: Int
    val rules = ArrayList<Rule>()

    fun figure(ps: List<P>): Figure = letters(points).zip(ps).fold(Figure()) { f, (n, p) -> f.free(n, p) }.join(*sides.toTypedArray())

    init {
        twins = add(Congruent(tris.first, tris.second))
        val ls = lengths.split(" ").map { Side(it) }; val cs = corners.split(" ").map { Corner(it) }
        for (i in ls.indices) for (j in 0 until i) SameLength(ls[j], ls[i]).let { if (it.holds(even)) add(it) }
        for (i in cs.indices) for (j in 0 until i) SameAngle(cs[j], cs[i]).let { if (it.holds(even)) add(it) }
        val x = letters(tris.first); val y0 = letters(tris.second)
        for (o in ORDERS) Congruent(x, o.map { y0[it] }).let { if (it.holds(even)) add(it) }
        make(); check(facts.size < 63)
    }
    val seenMask = bit(this.seen)
    /** Everything true wherever the first [stones] of a model are not needed: seen at a glance. */
    private fun make() { val seenRules = HashSet<Pair<Int, Pair<Br, Set<Int>>>>()
        fun rule(out: Int?, br: Br, vararg legs: Int?) { if (out == null || out < 0 || out == seen || legs.any { it == null || it < 0 || it == out }) return; val l = legs.map { it!! }; if (l.toSet().size == l.size && seenRules.add(out to (br to l.toSet()))) rules += Rule(out, br, l) }
        fun s(a: String, b: String, c: String, d: String) = id(SameLength(Side(a, b), Side(c, d)))
        fun c(a: List<String>, b: List<String>) = id(SameAngle(Corner(a[0], a[1], a[2]), Corner(b[0], b[1], b[2])))
        val all = facts.toList(); val square = all.indexOfFirst { it is SquareOn }
        for (f in all) if (f is Congruent) { val o = id(f); val x = f.x; val y = f.y
            val side = List(3) { i -> val (j, k) = OTHERS[i]; s(x[j], x[k], y[j], y[k]) }; val corner = List(3) { i -> val (j, k) = OTHERS[i]; c(listOf(x[j], x[i], x[k]), listOf(y[j], y[i], y[k])) }
            rule(o, Br.SSS, side[0], side[1], side[2]); rule(o, Br.AAA, corner[0], corner[1], corner[2])
            for (k in 0..2) { val (i, j) = OTHERS[k]; rule(o, Br.SAS, side[i], corner[k], side[j]); rule(o, Br.ASA, corner[i], side[k], corner[j])
                for (e in listOf(i, j)) { rule(o, Br.AAS, corner[i], corner[j], side[e]); rule(o, Br.SSA, side[k], side[e], corner[k]) }
                if (square >= 0 && corner[k] >= 0) { val sq = all[square] as SquareOn; if (angle90(f.x, k) && corner[k] == id(SameAngle(Corner(x[OTHERS[k].first], x[k], x[OTHERS[k].second]), Corner(y[OTHERS[k].first], y[k], y[OTHERS[k].second]))) && sq.parts().all { p -> p.points.any { it in x } }) for (e in listOf(i, j)) rule(o, Br.RHS, square, side[k], side[e]) } }
            for (i in 0..2) { rule(side[i], Br.PARTS, o); rule(corner[i], Br.PARTS, o); if (corner.all { it >= 0 }) rule(corner[i], Br.THIRD, corner[OTHERS[i].first], corner[OTHERS[i].second]) } }
        for (a in all.indices) for (b in 0 until a) { val f = all[a]; val g = all[b]
            if (f is SameLength && g is SameLength) third(listOf(f.x, f.y), listOf(g.x, g.y))?.let { (p, q) -> rule(id(SameLength(p, q)), Br.SAME, a, b) }
            if (f is SameAngle && g is SameAngle) third(listOf(f.x, f.y), listOf(g.x, g.y))?.let { (p, q) -> rule(id(SameAngle(p, q)), Br.SAME_CORNER, a, b) } }
        for (t in listOf(tris.first, tris.second)) { val v = letters(t); for (i in 0..2) { val (j, k) = OTHERS[i]; val sides = s(v[i], v[j], v[i], v[k]); val ends = c(listOf(v[i], v[j], v[k]), listOf(v[i], v[k], v[j])); rule(ends, Br.ISO, sides); rule(sides, Br.ISO_BACK, ends) } }
        if (id == "tent") { val sides = id("AB = AC"); val ends = id("∠ABD = ∠ACD"); rule(ends, Br.ISO, sides); rule(sides, Br.ISO_BACK, ends); val both = id("∠ADB = ∠ADC"); rule(both, Br.SQUARE, square); rule(square, Br.STRAIGHT, both) }
        for (p in all) if (p is Parallel) for (f in all) if (f is SameAngle && alternate(p, f)) { rule(id(f), Br.ALT, id(p)); rule(id(p), Br.ALT_BACK, id(f)) }
        if (id == "even") for (c in listOf("∠BAM = ∠CDM", "∠ABM = ∠DCM")) rule(id(c), Br.TOPS, id("AM = BM"), id("DM = CM"))
        if (rows.size == 2) { val (r, q) = rows.map { letters(it) }; for (z in listOf(q, q.reversed())) { val whole = s(r[0], r[2], z[0], z[2]); val one = s(r[0], r[1], z[0], z[1]); val two = s(r[1], r[2], z[1], z[2]); rule(two, Br.LESS, whole, one); rule(one, Br.LESS, whole, two); rule(whole, Br.MORE, one, two)
            val h = s(r[0], r[1], r[1], r[2]); val g = s(z[0], z[1], z[1], z[2]); rule(one, Br.HALVES, whole, h, g); rule(two, Br.HALVES, whole, h, g) } } }
    private fun angle90(x: List<String>, k: Int) = abs(Corner(x[OTHERS[k].first], x[k], x[OTHERS[k].second]).size(even) - 90) < 1e-6
    private fun <T> third(a: List<T>, b: List<T>): Pair<T, T>? { val m = a.firstOrNull { it in b } ?: return null; val p = a.firstOrNull { it != m } ?: return null; val q = b.firstOrNull { it != m } ?: return null; return if (p == q) null else p to q }
    /** The two corners lie between the parallel lines, on opposite sides of the line through their tips. */
    private fun alternate(p: Parallel, f: SameAngle): Boolean { val v = f.x.v; val w = f.y.v; if (v == w) return false; val a = even[v]; val b = even[w]
        fun arms(c: Corner, on: Side): String? { val far = listOf(c.a, c.b).firstOrNull { abs((even[it] - a) cross (b - a)) < 1e-6 && it != c.v } ?: return null; val o = if (far == c.a) c.b else c.a; return o.takeIf { setOf(it, c.v) == setOf(on.a, on.b) } }
        for ((s, t) in listOf(p.x to p.y, p.y to p.x)) { val i = arms(f.x, s) ?: continue; val j = arms(f.y, t) ?: continue; if (((b - a) cross (even[i] - a)) * ((b - a) cross (even[j] - a)) < 0) return true }; return false }

    // ---- what follows
    private val sound by lazy { rules.filter { it.br.holds } }
    /** Everything that stands on [from] and on what anyone can see. */
    fun closure(from: Long): Long { var m = from or seenMask; do { val was = m; for (r in sound) if (r.mask within m) m = m or bit(r.out) } while (m != was); return m }
    fun stands(from: Long, goal: Int) = goal in closure(from)
    /** A picture that keeps all of [from] and breaks [goal], or null when none is known. */
    fun bend(from: Long, goal: Int): Bend? = bends.filter { (from or seenMask) within it.holds && it.off[goal] > CLEAR }.maxByOrNull { b -> minOf(b.off[goal], 0.6) - 0.02 * facts.indices.count { it !in b.holds } }
    /** True when it stands or a picture breaks it: only such questions are ever asked. */
    fun known(from: Long, goal: Int) = stands(from, goal) || bend(from, goal) != null
    /** The shortest way up from [from] to [goal]: each step after those it needs. Null when there is none. [only]: use these brackets. */
    fun prove(from: Long, goal: Int, only: Set<Br>? = null, but: Long = 0L): List<Rule>? { val start = from or seenMask; if (goal in start) return emptyList(); val cost = IntArray(facts.size) { if (it in start) 0 else BIG }; val by = arrayOfNulls<Rule>(facts.size)
        do { var better = false; for (r in sound) { if (only != null && r.br !in only || r.out in but) continue; var c = 1; for (l in r.legs) c += cost[l]; if (c < cost[r.out]) { cost[r.out] = c; by[r.out] = r; better = true } } } while (better)
        if (cost[goal] >= BIG) return null; val out = ArrayList<Rule>(); val done = HashSet<Int>()
        fun go(f: Int) { if (f in start || !done.add(f)) return; val r = by[f]!!; r.legs.forEach(::go); out += r }; go(goal); return out }
    fun rule(out: Int, br: Br, legs: Collection<Int>) = rules.firstOrNull { it.out == out && it.br == br && it.legs.toSet() == legs.toSet() }

    // ---- pictures
    fun measure(ps: List<P>): Bend { val f = figure(ps); val off = DoubleArray(facts.size) { facts[it].off(f) }; return Bend(ps, facts.indices.fold(0L) { m, i -> if (off[i] < NEAR) m or bit(i) else m }, off) }
    val bends: List<Bend> by lazy { (BENDS[id] ?: emptyList()).map(::measure) }
    /** Another figure in which all of this is true. */
    fun other(rng: Random) = like(rng)

    companion object { const val CLEAR = 0.13; const val NEAR = 2e-3; private const val BIG = 100_000
        private val ORDERS = listOf(listOf(0, 1, 2), listOf(0, 2, 1), listOf(1, 0, 2), listOf(1, 2, 0), listOf(2, 0, 1), listOf(2, 1, 0)); private val OTHERS = listOf(1 to 2, 0 to 2, 0 to 1)
        private fun Random.at(a: Double, b: Double) = a + nextDouble() * (b - a)
        private fun apart(rng: Random, make: (Random) -> Pair<Double, List<P>>): List<P> { while (true) { val (k, ps) = make(rng); if (k > 1.18 || k < 0.85) return ps } }

        /** Two equal pairs of sides, and the line down the middle. */
        val KITE = Model("kite", "ABCD", listOf(P(0, 0), P(3, 3.1), P(8, 0), P(3, -3.1)), listOf("AB", "BC", "CD", "DA", "AC"), emptyList(), "AB AD CB CD", "BAC DAC ACB ACD ABC ADC", "ABC" to "ADC",
            listOf("AB = AD", "CB = CD", "∠BAC = ∠DAC", "∠ACB = ∠ACD", "∠ABC = ∠ADC"), "AC = AC") { rng -> apart(rng) { val l = it.at(6.0, 9.0); val x = l * it.at(0.18, 0.8); val y = it.at(1.8, 4.0); (P(x, y).len / P(l - x, y).len) to listOf(P(0, 0), P(x, y), P(l, 0), P(x, -y)) } }
        private fun bow(r: Double, s: Double, a: Double, b: Double) = listOf(P.polar(r, a), P.polar(s, b), P.polar(s, b + 180), P.polar(r, a + 180), P.O)
        /** Two sticks that cross in the middle of both. */
        val BOW = Model("bow", "ABCDM", bow(4.6, 3.3, 152.0, 214.0), listOf("AM", "DM", "BM", "CM", "AB", "CD"), listOf("AMD", "BMC"), "AM DM BM CM AB CD", "BAM CDM ABM DCM", "ABM" to "DCM",
            listOf("AM = DM", "BM = CM", "AB ∥ CD", "AB = CD", "∠BAM = ∠CDM", "∠ABM = ∠DCM"), "∠AMB = ∠DMC") { rng -> apart(rng) { val r = it.at(3.0, 5.0); val s = it.at(3.0, 5.0); val m = it.at(27.0, 42.0); (r / s) to bow(r, s, 180 - m, 180 + m) } }
        /** The same, and all four halves are equal. */
        val EVEN = Model("even", "ABCDM", bow(4.2, 4.2, 146.0, 214.0), listOf("AM", "DM", "BM", "CM", "AB", "CD"), listOf("AMD", "BMC"), "AM DM BM CM AB CD AD BC", "BAM CDM ABM DCM", "ABM" to "DCM",
            listOf("AM = DM", "BM = CM", "AB ∥ CD", "AD = BC", "AM = BM", "AB = CD", "DM = CM", "∠BAM = ∠CDM", "∠ABM = ∠DCM"), "∠AMB = ∠DMC") { rng -> val r = rng.at(3.4, 5.0); val m = rng.at(27.0, 42.0); bow(r, r, 180 - m, 180 + m) }
        /** Two equal sides, and a post down the middle. */
        val TENT = Model("tent", "ABCD", listOf(P(0, 5.4), P(-3.2, 0), P(3.2, 0), P(0, 0)), listOf("AB", "AC", "BD", "CD", "AD"), listOf("BDC"), "AB AC BD CD", "BAD CAD ABD ACD ADB ADC", "ABD" to "ACD",
            listOf("AB = AC", "BD = CD", "∠BAD = ∠CAD", "∠ABD = ∠ACD", "AD ⟂ BC"), "AD = AD") { rng -> val h = rng.at(4.0, 6.4); val w = rng.at(2.2, 4.2); listOf(P(0.0, h), P(-w, 0.0), P(w, 0.0), P(0, 0)) }
        /** Both pairs of sides run side by side, and one corner-to-corner line. */
        val LEAN = Model("lean", "ABCD", listOf(P(0, 0), P(6.2, 0), P(8.0, 3.9), P(1.8, 3.9)), listOf("AB", "BC", "CD", "DA", "AC"), emptyList(), "AB CD AD BC", "ABC CDA BAC DCA BCA DAC", "ABC" to "CDA",
            listOf("AB ∥ CD", "AD ∥ BC", "AB = CD", "AD = BC", "∠ABC = ∠CDA", "∠BAC = ∠DCA", "∠BCA = ∠DAC"), "AC = AC") { rng -> apart(rng) { val w = it.at(5.0, 7.5); val x = it.at(1.0, 2.6); val h = it.at(3.0, 4.6); (w / P(x, h).len) to listOf(P(0, 0), P(w, 0.0), P(w + x, h), P(x, h)) } }
        /** Two sticks from the ends of a tent to the other side. */
        val WINGS = Model("wings", "ABCDE", wing(5.8, 3.9, 0.52), listOf("AB", "AC", "BE", "CD"), listOf("ADB", "AEC"), "AB AC AD AE BD CE BE CD", "ABE ACD AEB ADC", "ABE" to "ACD",
            listOf("AB = AC", "AD = AE", "BD = CE", "BE = CD", "∠ABE = ∠ACD", "∠AEB = ∠ADC"), "∠BAE = ∠CAD") { rng -> wing(rng.at(5.0, 6.4), rng.at(3.2, 4.6), listOf(0.42, 0.58, 0.62).random(rng)) }
        private fun wing(h: Double, w: Double, t: Double): List<P> { val a = P(0.0, h); val b = P(-w, 0.0); val c = P(w, 0.0); return listOf(a, b, c, a + (b - a) * t, a + (c - a) * t) }
        /** Two posts on one floor, with a rope from the top of each to the foot of the other. */
        val POSTS = Model("posts", "ABCD", post(3.2, 0.7, 4.5), listOf("AB", "CD", "BC", "AC", "BD"), emptyList(), "AB DC AC DB", "ABC DCB ACB DBC BAC CDB", "ABC" to "DCB",
            listOf("AB = DC", "AC = DB", "∠ABC = ∠DCB", "∠ACB = ∠DBC", "∠BAC = ∠CDB"), "BC = BC") { rng -> post(rng.at(2.6, 3.6), rng.at(0.3, 1.2), rng.at(3.8, 5.2)) }
        private fun post(w: Double, x: Double, h: Double) = listOf(P(-w - x, h), P(-w, 0.0), P(w, 0.0), P(w + x, h))
        val ALL = listOf(KITE, BOW, EVEN, TENT, LEAN, WINGS, POSTS)
    }
}
