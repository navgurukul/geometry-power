package org.navgurukul.geometry.g17

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.flip
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.geo.regular
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Problem
import kotlin.math.abs
import kotlin.math.min
import kotlin.random.Random

// The seven families of questions. Every answer, and what each wrong idea would say, is worked out here.

/** Something real with a triangle in it, whose sides are 4 to 12 of its unit. */
internal class Kit(val life: Life, val name: String, val unit: String, val who: String = "Asha") { val bare get() = name.substringAfter(' ')
    companion object { val ALL = listOf(Kit(Life.SHOP, "a stall roof", "ft"), Kit(Life.BUILD, "a shelf bracket", "cm"), Kit(Life.SCIENCE, "a survey triangle", "km"), Kit(Life.ART, "a patchwork piece", "cm"), Kit(Life.FARM, "a goat pen", "m"), Kit(Life.COOKING, "a pot stand", "cm"), Kit(Life.TRAVEL, "a tent end", "ft"), Kit(Life.PHONE, "a phone stand", "cm"), Kit(Life.GAMES, "a board tile", "cm"), Kit(Life.SPORT, "a climbing frame", "ft"))
        fun pick(rng: Random, world: World): Kit { val l = world.pick(rng, ALL.map { it.life }); val k = ALL.first { it.life == l }; return Kit(k.life, k.name, k.unit, World.NAMES.random(rng)) } }
}

/** How many frames a wrong idea thinks these parts allow. */
internal fun claim(bug: String, t: Tri, s: Set<Part>): Count { val poles = s.count { it.pole }; val corners = s.size - poles
    return when (bug) { Bug.ANY -> if (s.size >= 3) Count.ONE else Count.ENDLESS
        Bug.LOOSE -> if (poles == 2 && corners > 0) Count.ONE else builds(t, s)
        Bug.CORNERS -> if (poles == 0 && corners == 3) Count.ONE else builds(t, s)
        Bug.SIX -> if (s.size == 6) Count.ONE else Count.ENDLESS
        else -> builds(t, s) } }
private val COUNTERS = listOf(Bug.ANY, Bug.LOOSE, Bug.CORNERS, Bug.SIX)

internal sealed class Q(final override val family: String, hard: Double, final override val answer: String, bugs: Map<String, String>, /** How deep one must think, 1 to 4. */ val deep: Int, /** The chance of being right by luck. */ val luck: Double) : Problem {
    final override val difficulty = hard.coerceIn(0.0, 1.0)
    final override val bugAnswers = bugs.filterValues { it != answer }
    fun shows(bug: String) = bug in bugAnswers
}

/** How many different frames fit these parts: one, two or endless? */
internal class HowMany(val t: Tri, val tight: Set<Part>, val words: Boolean, val names: String, val kit: Kit) : Q("how-many", hard(t, tight, words), builds(t, tight).say, COUNTERS.associateWith { claim(it, t, tight).say }, if (tight.count { it.pole } == 2 && tight.size == 3 && nameOf(tight) == "SSA") 3 else 2, 1 / 3.0) {
    companion object { fun hard(t: Tri, s: Set<Part>, words: Boolean): Double { val poles = s.filter { it.pole }; val corners = s.filter { !it.pole }; val loose = poles.size == 2 && corners.size == 1 && poles.any { it.i == corners[0].i }
        return 0.15 + (if (loose) 0.2 else 0.0) + (if (loose && builds(t, s) == Count.ONE) 0.1 else 0.0) + (if (poles.isEmpty() && corners.size == 3) 0.1 else 0.0) + if (words) 0.15 else 0.0 } } }

/** Two parts are tight: which one more would leave a single frame? Every such part, by its name in ABC, or "none". */
internal class ThirdPart(val t: Tri, val tight: Set<Part>, val words: Boolean, val names: String, val kit: Kit) : Q("third-part", hard(tight, words), told(Part.entries.filter { it !in tight && builds(t, tight + it) == Count.ONE }), COUNTERS.associateWith { b -> told(Part.entries.filter { it !in tight && claim(b, t, tight + it) == Count.ONE }) }, 3, 1 / 15.0) {
    val loose get() = Part.entries.filter { it !in tight }
    companion object { fun told(ps: Collection<Part>) = Part.entries.filter { it in ps }.joinToString(" ") { it.name }.ifEmpty { "none" }
        fun hard(s: Set<Part>, words: Boolean): Double { val poles = s.filter { it.pole }; val corners = s - poles.toSet(); return 0.25 + (if (poles.size == 1 && corners.single().i == poles[0].i) 0.1 else 0.0) + (if (poles.size == 2) 0.15 else 0.0) + if (words) 0.15 else 0.0 } } }

/** Which corner of the second figure stands in the same place on the page as each corner of the first, seen from the middle of its own figure. */
internal fun byPlace(a: List<P>, b: List<P>): List<Int> { val x = centroid(a); val y = centroid(b); fun off(i: Int, j: Int) = norm((a[i] - x).dir - (b[j] - y).dir).let { min(it, 360 - it) }
    return listOf(listOf(0, 1, 2), listOf(0, 2, 1), listOf(1, 0, 2), listOf(1, 2, 0), listOf(2, 0, 1), listOf(2, 1, 0)).minBy { o -> o.indices.sumOf { i -> off(i, o[i]).let { it * it } } } }
/** A triangle and its twin: the same one flipped if [over], then turned by [turn]. Both about their own middles; corner i of one is corner i of the other. */
internal class Twins(val t: Tri, val turn: Double, val over: Boolean) { val one: List<P>; val two: List<P>
    init { val c = centroid(t.ps); one = t.ps.map { it - c }; val f = if (over) one.map { P(-it.x, it.y) } else one; two = f.map { spin(it, P.O, turn) } }
    val place = byPlace(one, two)
    /** Degrees the mind has to turn it. */
    val turned get() = norm(turn).let { min(it, 360 - it) } }

/** Twin triangles, matched by the order of their letters: how long, or how wide, is this part of the second one? With no picture: which letters match? */
internal class WhatMatches(val tw: Twins, val names: String, val twin: String, val ask: Part, val crowded: Boolean, val words: Boolean, val kit: Kit) : Q("what-matches", 0.15 + 0.2 * (if (tw.turned > 90) 1 else 0) + (if (tw.over) 0.15 else 0.0) + (if (crowded) 0.1 else 0.0) + (if (words) 0.15 else 0.0),
    if (words) letters(ask, twin) else tw.t.show(ask), if (words) emptyMap() else mapOf(Bug.PLACE to tw.t.show(Part.entries[(if (ask.pole) 0 else 3) + tw.place.indexOf(ask.i)])), 2, 1 / 3.0) {
    companion object { /** AB and BA are one side. */ fun letters(p: Part, names: String) = p.say(names).removePrefix("∠").toList().sorted().joinToString("") } }

/** Two triangles with some of their sizes: would one cover the other? */
internal class SameOrNot(val how: How, val one: Tri, val two: Tri, val turn: Double, val over: Boolean, val shown: Set<Part>, /** Corner i of the first beside this corner of the second. */ val with: List<Int>) : Q("same-or-not", 0.25 + (if (over) 0.15 else 0.0) + (if (how == How.FIVE) 0.3 else if (how == How.TWOWAY) 0.2 else 0.0), if (how == How.TURNED || how == How.FLIPPED) "same" else "different",
    mapOf(Bug.COUNT to "same", Bug.MIRROR to if (how == How.FLIPPED) "different" else if (how == How.TURNED) "same" else "different", Bug.LOOSE to if (how == How.FIVE) "different" else "same"), if (how == How.TURNED || how == How.FLIPPED) 2 else 3, 0.5) {
    enum class How { TURNED, FLIPPED, FIVE, TWOWAY }
    val a: List<P> = centroid(one.ps).let { c -> one.ps.map { it - c } }
    val b: List<P> = centroid(two.ps).let { c -> two.ps.map { it - c }.map { if (over) P(-it.x, it.y) else it }.map { spin(it, P.O, turn) } } }

/** A pole of length p swings from the end of q; the corner between q and the rail is 60°. It meets the rail x from the corner. Where else? */
internal class OtherOne(val q: Int, val p: Int, val x: Int, val words: Boolean, val kit: Kit) : Q("other-one", 0.55 + if (words) 0.15 else 0.0, "${q - x}", mapOf(Bug.ANY to "none"), 3, 0.05) {
    val t get() = Tri(p.toDouble(), x.toDouble(), q.toDouble())
    companion object { val ALL = listOf(8 to 7, 15 to 13, 16 to 14, 21 to 19).flatMap { (q, p) -> (1 until q).filter { it * it - q * it + q * q == p * p }.map { Triple(q, p, it) } } } }

/** How many more clamps until nothing can move: for [k] joined triangles, or a frame of [n] poles with nothing across it. */
internal class Fewest(val strip: Strip?, val loop: List<P>?, val tight: Set<Bit>, val polesTight: Boolean) : Q("fewest", 0.3 + 0.05 * (strip?.tris?.size ?: 0) + (if (loop != null) 0.15 + 0.05 * (loop.size - 4) else 0.0) + (if (tight.isNotEmpty() || polesTight) 0.1 else 0.0), "${need(strip, loop, tight, polesTight)}",
    if (loop != null) mapOf(Bug.FOUR to "${loop.size - if (polesTight) loop.size else 0}", Bug.SIX to "${2 * loop.size - if (polesTight) loop.size else 0}") else mapOf(Bug.SIX to six(strip!!, tight)), 3, 0.1) {
    val k get() = strip?.tris?.size ?: 0; val n get() = loop?.size ?: 0
    companion object { /** As many clamps as there are to take. */ const val TRAY = 14
        /** One clamp for every part. A big roof has more parts than there are clamps: then it shows as a tray taken to the last one, unless that is nearly right. */
        fun six(s: Strip, tight: Set<Bit>): String { val all = s.bits.size - tight.size; val right = need(s, null, tight, false); return "${if (all <= TRAY) all else if (right < TRAY - 2) TRAY else right}" }
        fun need(s: Strip?, loop: List<P>?, tight: Set<Bit>, all: Boolean) = if (loop != null) 2 * loop.size - 3 - (if (all) loop.size else 0) else 2 * s!!.tris.size + 1 - tight.size
        /** What can be measured in a roof: every pole, every corner. */
        fun measure(s: Strip, b: Bit): (List<P>) -> Double { val c = s.tris[b.tri]; val i = b.part.i; val u = c[(i + 1) % 3]; val w = c[(i + 2) % 3]; return if (b.part.pole) { q -> q[u] far q[w] } else { q -> org.navgurukul.geometry.core.geo.angle(q[u], q[c[i]], q[w]) / 20 } } } }

/** Two triangles that share something, one or two more things given, and four facts on offer: which of them, alone, would finish it? */
internal class WhatFinishes(val plan: Plan) : Q("what-finishes", 0.5 + (if (plan.goal != null) 0.1 else 0.0) + (if (plan.over) 0.1 else 0.0), plan.told { plan.joins(it) }, bugs(plan), if (plan.goal != null) 4 else 3, 1 / 15.0) {
    companion object { fun bugs(plan: Plan): Map<String, String> { val out = HashMap<String, String>(); out[Bug.LOOSE] = plan.told { plan.joins(it, loose = true) }; val pl = plan.byPlace ?: return out
        // Someone who matches by place takes a fact as good when it pairs parts that stand alike on the page.
        val said = plan.told { it.other.i == pl[it.part.i] && settles(plan.known + it.part) }; if (said.isNotEmpty()) out[Bug.PLACE] = said; return out } } }
/** "∠B = ∠D". [part] of the first triangle and [other] of the second are the same part only when the fact truly matches them. */
internal class Offer(val part: Part, val other: Part, val right: Boolean = false) { val matches get() = part == other
    fun say(p: Plan) = "${p.say(part, p.one)} = ${p.say(other, p.two)}" + if (right) " = 90°" else "" }
/** Whether these matching parts make two triangles the same: SSS, SAS, ASA, AAS, or a square corner with the side facing it and one more. */
internal fun settles(s: Set<Part>, square: Part? = null): Boolean { val poles = s.filter { it.pole }; val corners = s.filter { !it.pole }
    return poles.size == 3 || poles.isNotEmpty() && corners.size >= 2 || poles.size == 2 && corners.any { k -> poles.none { it.i == k.i } || k == square } }
internal class Plan(val how: How, val first: List<P>, val second: List<P>, /** Letters in matching order. */ val one: String, val two: String, /** Equal without being told, with the reason. */ val free: Part?, val given: Set<Part>, val offers: List<Offer>, val goal: Part?, val over: Boolean) {
    enum class How { KITE, BOW, APART, SHED }
    val known get() = given + setOfNotNull(free)
    val byPlace = if (how == How.APART) byPlace(first, second).takeIf { it != listOf(0, 1, 2) } else null
    fun say(p: Part, names: String): String { if (p.pole) return p.say(names).toList().sorted().joinToString(""); val n = names[p.i]; val twice = one.count { it == n } + two.count { it == n } > 1; return if (twice) "∠${names[(p.i + 1) % 3]}$n${names[(p.i + 2) % 3]}" else "∠$n" }
    fun joins(o: Offer, loose: Boolean = false): Boolean { if (!o.matches) return false; val s = known + o.part; return settles(s, if (o.right) o.part else null) || loose && s.count { it.pole } == 2 && s.size == 3 }
    /** The numbers of the offers that pass, "1 3". */
    fun told(ok: (Offer) -> Boolean) = offers.indices.filter { ok(offers[it]) }.joinToString(" ") { "${it + 1}" }
}

internal object Make {
    val NAMES = listOf("ABC", "PQR", "KLM", "DEF", "XYZ", "STU", "GHJ")
    private fun names(rng: Random) = NAMES.random(rng)
    /** Another triangle's letters, not in their usual order. */
    private fun mixed(rng: Random, not: String): String { val n = NAMES.filter { it != not }.random(rng); return listOf("120", "201", "021", "102", "210").random(rng).map { n[it - '0'] }.joinToString("") }

    private fun pair(rng: Random, kind: String): Pair<Tri, Set<Part>> { while (true) { val t = Nice.wide.random(rng); val s = when (kind) {
            "two parts" -> Part.entries.shuffled(rng).take(2).toSet()
            "ANGLES" -> setOf(Part.A, Part.B, Part.C) + (if (rng.nextInt(5) == 0) setOf(Part.entries[rng.nextInt(3)]) else emptySet())
            "four" -> Part.entries.filter { it.pole }.shuffled(rng).take(2).toSet() + Part.entries.filter { !it.pole }.shuffled(rng).take(2)
            else -> THREES.filter { nameOf(it) == kind.take(3) && (kind.length == 3 || (builds(t, it) == Count.TWO) == kind.endsWith("2")) }.randomOrNull(rng) ?: continue }
        if (Nice.fair(t, s)) return t to s } }
    private val SORTS = listOf("two parts", "SSS", "SAS", "ASA", "AAS", "ANGLES", "ANGLES", "four", "SSA1", "SSA2", "SSA2", "SSA2")
    fun howMany(rng: Random, world: World = World(), sort: String = SORTS.random(rng), words: Boolean = rng.nextInt(3) == 0): HowMany { val (t, s) = pair(rng, sort); return HowMany(t, s, words, names(rng), Kit.pick(rng, world)) }
    fun thirdPart(rng: Random, world: World = World(), words: Boolean = rng.nextInt(3) == 0, tight: Set<Part> = Part.entries.shuffled(rng).take(2).toSet()): ThirdPart { while (true) { val t = Nice.wide.random(rng); if (Part.entries.all { Nice.fair(t, tight + it) }) return ThirdPart(t, tight, words, names(rng), Kit.pick(rng, world)) } }

    /** Turned or flipped at least three times in four. */
    fun twins(rng: Random, over: Boolean? = null): Twins { val f = over ?: (rng.nextInt(5) < 2); val turn = if (rng.nextInt(8) == 0) 0.0 else (rng.nextInt(3, 21) * 15.0 + rng.nextInt(-4, 5)); return Twins(Nice.wide.random(rng), turn, f) }
    fun whatMatches(rng: Random, world: World = World(), words: Boolean = rng.nextInt(5) == 0, over: Boolean? = null, trap: Boolean = false, /** Only a side will do, because the answer is a side to be tapped. */ side: Boolean = false): WhatMatches { while (true) { val tw = twins(rng, over); val n = names(rng); val crowded = rng.nextInt(3) == 0
            val q = WhatMatches(tw, n, mixed(rng, n), if (crowded || words) Part.entries.random(rng) else Part.entries[rng.nextInt(3)], crowded, words, Kit.pick(rng, world)); if ((!trap || q.shows(Bug.PLACE)) && (!side || q.ask.pole)) return q } }

    /** Pairs with five equal sizes that are not the same: sides k, kr, krr beside kr, krr, krrr. */
    val FIVES = listOf(Triple(54.0, 72.0, 96.0), Triple(64.0, 80.0, 100.0), Triple(108.0, 144.0, 192.0), Triple(128.0, 160.0, 200.0))
    fun sameOrNot(rng: Random, how: SameOrNot.How = SameOrNot.How.entries.random(rng)): SameOrNot { while (true) { val turn = rng.nextInt(2, 22) * 15.0 + rng.nextInt(-4, 5); val same = listOf(0, 1, 2)
            when (how) {
                SameOrNot.How.TURNED, SameOrNot.How.FLIPPED -> { val t = Nice.wide.random(rng); return SameOrNot(how, t, t, turn, how == SameOrNot.How.FLIPPED, THREES.filter { builds(t, it) == Count.ONE && nameOf(it) != "SSA" }.random(rng), same) }
                SameOrNot.How.TWOWAY -> { val t = Nice.wide.random(rng); val s = THREES.filter { builds(t, it) == Count.TWO && Nice.fair(t, it) }.randomOrNull(rng) ?: continue; return SameOrNot(how, t, twin(t, s), turn, rng.nextBoolean(), s, same) }
                SameOrNot.How.FIVE -> { val (x, y, z) = FIVES.random(rng); val k = y / x; val one = Tri(x, y, z); val two = Tri(x * k, y * k, z * k); return if (rng.nextBoolean()) SameOrNot(how, one, two, turn, rng.nextBoolean(), Part.entries.toSet(), same) else SameOrNot(how, two, one, turn, rng.nextBoolean(), Part.entries.toSet(), same) } } } }
    fun otherOne(rng: Random, world: World = World(), words: Boolean = rng.nextInt(2) == 0): OtherOne { val (q, p, x) = OtherOne.ALL.random(rng); return OtherOne(q, p, x, words, Kit.pick(rng, world)) }

    /** A frame of n poles, a little uneven. */
    fun loop(rng: Random, n: Int): List<P> { while (true) { val ps = regular(n, P.O, 5.0, rng.nextDouble() * 360).map { it + P(rng.nextDouble(-1.0, 1.0), rng.nextDouble(-1.0, 1.0)) }; if (org.navgurukul.geometry.core.geo.convex(ps) && org.navgurukul.geometry.core.geo.corners(ps).all { it in 55.0..155.0 }) return ps } }
    /** Tight parts of a roof that all say something new. */
    fun apart(rng: Random, s: Strip, n: Int): Set<Bit> { val out = LinkedHashSet<Bit>(); for (b in s.bits.shuffled(rng)) { if (out.size == n) break; val more = out.toList() + b; if (rank(s.pts, more.map { Fewest.measure(s, it) }) == more.size) out += b }; return out }
    fun fewest(rng: Random, bare: Boolean = rng.nextInt(2) == 0): Fewest = if (bare) Fewest(null, loop(rng, rng.nextInt(4, 7)), emptySet(), rng.nextInt(4) > 0) else { val k = rng.nextInt(1, 7); val s = Strip.read(STRIPS.getValue(k).random(rng)); Fewest(s, null, if (rng.nextBoolean()) emptySet() else apart(rng, s, rng.nextInt(1, min(2 * k + 1, 6))), false) }

    fun plan(rng: Random, how: Plan.How = Plan.How.entries.random(rng), deep: Boolean = rng.nextInt(3) == 0): Plan { while (true) { val t = Nice.wide.filter { (abs(it[Part.B] - 90) < 1e-9) == (how == Plan.How.SHED) }.random(rng); val l = listOf("ABCDEF", "PQRSTU", "KLMNPQ", "DEFGHK").random(rng); val given = LinkedHashSet<Part>(); val free: Part?
            val first: List<P>; val second: List<P>; val one: String; val two: String; var over = true
            when (how) {
                Plan.How.KITE, Plan.How.SHED -> { free = Part.CA; first = t.ps; second = listOf(t.ps[0], flip(t.ps[1], t.ps[0], t.ps[2]), t.ps[2]); one = l.take(3); two = "${l[0]}${l[3]}${l[2]}"; given += if (how == Plan.How.SHED) listOf(Part.AB, Part.BC).random(rng) else listOf(Part.AB, Part.BC, Part.A, Part.C, Part.B).random(rng) }
                Plan.How.BOW -> { free = Part.A; first = t.ps; second = t.ps.map { spin(it, t.ps[0], 180.0) }; one = "${l[4]}${l[0]}${l[1]}"; two = "${l[4]}${l[2]}${l[3]}"; over = false; given += listOf(Part.AB, Part.CA, Part.BC, Part.B, Part.C).random(rng) }
                Plan.How.APART -> { free = null; val tw = Twins(t, rng.nextInt(2, 22) * 15.0 + rng.nextInt(-4, 5), rng.nextBoolean()); val w = 12.0; first = tw.one; second = tw.two.map { it + P(w, 0.0) }; one = l.take(3); two = mixedOf(rng, l.substring(3)); over = tw.over; given += Part.entries.shuffled(rng).take(2) } }
            val known = given + setOfNotNull(free); if (known.size != 2 || settles(known)) continue
            // A corner that faces the longer of two sides does settle it, and the eye can see which is longer. So such a fact is not offered as one that would not do.
            // In the shed the corner that looks square is the trap: nothing says that it is.
            var offers = Part.entries.filter { it !in known && (how == Plan.How.SHED || settles(known + it) || builds(t, known + it) != Count.ONE) }.map { Offer(it, it, how == Plan.How.SHED && it == Part.B) }
            if (how == Plan.How.APART && rng.nextBoolean()) { val out = offers.random(rng); val p = out.part; val wrong = Part.entries.filter { it.pole == p.pole && it != p }.random(rng); val sizes = known.associateWith { t[it] } + (p to t[wrong]); if (wrong in known && (stiff(sizes.keys) && solve(sizes).isEmpty() || sizes.keys.none { it.pole })) continue; offers = offers.filter { it != out } + Offer(p, wrong) }
            val goal = if (deep) offers.filter { it.matches && !it.right }.randomOrNull(rng)?.part else null
            // A goal must not be on offer itself: it goes, and three facts are left.
            if (goal != null) offers = offers.filter { it.part != goal && it.other != goal }
            val p = Plan(how, first, second, one, two, free, given, offers.shuffled(rng), goal, over)
            if (p.offers.size < 3 || p.offers.none { p.joins(it) } || p.offers.all { p.joins(it) }) continue
            return p } }
    private fun mixedOf(rng: Random, n: String) = listOf("012", "120", "201", "021", "102", "210").random(rng).map { n[it - '0'] }.joinToString("")
    fun whatFinishes(rng: Random) = WhatFinishes(plan(rng))

    private fun any(rng: Random, world: World): Q = when (rng.nextInt(8)) { 0 -> howMany(rng, world); 1 -> thirdPart(rng, world); 2, 3 -> whatMatches(rng, world); 4 -> sameOrNot(rng); 5 -> otherOne(rng, world); 6 -> fewest(rng); else -> whatFinishes(rng) }
    fun near(rng: Random, difficulty: Double, world: World): Q = List(12) { any(rng, world) }.sortedBy { abs(it.difficulty - difficulty) }.take(3).random(rng)
    /** A question that this wrong idea gets wrong. */
    fun showing(bug: String, rng: Random, world: World = World()): Q { while (true) { val q: Q = when (bug) { Bug.ANY -> howMany(rng, world, listOf("ANGLES", "SSA2").random(rng), false); Bug.LOOSE -> howMany(rng, world, "SSA2", false); Bug.CORNERS -> howMany(rng, world, "ANGLES", false); Bug.SIX -> thirdPart(rng, world, false); Bug.PLACE -> whatMatches(rng, world, false, trap = true); Bug.COUNT -> sameOrNot(rng, SameOrNot.How.FIVE); Bug.MIRROR -> sameOrNot(rng, SameOrNot.How.FLIPPED); else -> fewest(rng, true) }; if (q.shows(bug)) return q } }
}
