package org.navgurukul.geometry.g04

import org.navgurukul.geometry.core.geo.AngleIs
import org.navgurukul.geometry.core.geo.Corner
import org.navgurukul.geometry.core.geo.Fact
import org.navgurukul.geometry.core.geo.Figure
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.Reason
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Problem
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min
import kotlin.random.Random

internal object Bug {
    const val NEIGHBOUR = "neighbour-equal"; const val ACROSS = "across-adds"; const val LINE = "line-anywhere"; const val BENT = "bent-is-straight"
    const val TOTAL = "total-swapped"; const val PICTURE = "reads-the-picture"; const val ARMS = "longer-arms"; const val EVEN = "shares-evenly"
    val ALL = listOf(NEIGHBOUR, ACROSS, LINE, BENT, TOTAL, PICTURE, ARMS, EVEN)
}
/** What someone answers when the corners they know do not settle it. */
internal const val OPEN = "not enough"

/** Why a corner has its size. [LOOKS] is the trap: it sounds like a reason and proves nothing. */
internal enum class Why(val id: String, val tile: String, val reason: Reason) {
    STRAIGHT("straight", "one side of a straight line", Reason.STRAIGHT), ACROSS("across", "across from its twin", Reason.ACROSS), ROUND("round", "all the way round", Reason.ROUND), LOOKS("looks", "it looks so", Reason.LOOKS)
}
/** A corner worked out: [at] is [size], because of [why], from the corners [from]. */
internal data class Found(val at: Int, val size: Int, val why: Why, val from: List<Int>)

/**
 * Ropes, roads or lines that meet at one point. Going round anticlockwise, corner i lies between ray i and ray i + 1; [sizes] are in degrees.
 * [pairs] are rays that are the two ends of one straight line; every other ray stops at the point.
 */
internal data class Meet(val sizes: List<Int>, val pairs: List<Pair<Int, Int>> = emptyList()) {
    val n get() = sizes.size
    val rays: List<Int> = sizes.runningFold(0, Int::plus).dropLast(1)
    private val mates = IntArray(sizes.size) { r -> pairs.firstOrNull { it.first == r }?.second ?: pairs.firstOrNull { it.second == r }?.first ?: -1 }
    /** The other end of the line that this ray is part of; null when it stops at the point. */
    fun mate(ray: Int): Int? = mates[ray.mod(n)].takeIf { it >= 0 }
    /** One number for both ends of a straight line. */
    fun line(ray: Int): Int = ray.mod(n).let { r -> min(r, mate(r) ?: r) }
    /** The corners met going round from ray [from] to ray [to]; all of them when these are the same. */
    fun span(from: Int, to: Int): List<Int> { val out = ArrayList<Int>(); var i = from.mod(n); do { out += i; i = (i + 1) % n } while (i != to.mod(n)); return out }
    fun sum(cs: Collection<Int>) = cs.sumOf { sizes[it] }
    /** The corners in [cs] as stretches that lie side by side, each in order going round. */
    fun runs(cs: Set<Int>): List<List<Int>> = if (cs.size >= n) listOf(sizes.indices.toList()) else cs.filter { (it + n - 1) % n !in cs }.map { s -> generateSequence(s) { (it + 1) % n }.takeWhile { it in cs }.toList() }
    /** The corner straight across, when both its lines run on through the point and nothing splits it. */
    fun across(c: Int): Int? { val a = mate(c) ?: return null; return a.takeIf { mate(c + 1) == (a + 1) % n } }
    /** Both sides of every straight line, each as the corners on it. */
    val sides: List<List<Int>> = pairs.flatMap { (a, b) -> listOf(span(a, b), span(b, a)) }
    val sound get() = sizes.all { it > 0 } && sizes.sum() == 360 && sides.all { sum(it) == 180 }

    /** Lines whose directions are tied together by the corners in [known] carry the same number. */
    fun tied(known: Collection<Int>): IntArray { val up = IntArray(n) { it }; fun top(i: Int): Int { var k = i; while (up[k] != k) k = up[k]; return k }
        for (c in known) up[top(line(c))] = top(line(c + 1)); return IntArray(n) { top(line(it)) } }
    /** Whether the corners in [known] leave only one size for corner [c]. A corner is known exactly when its two lines are tied together, because an untied line can still swing. */
    fun settles(known: Collection<Int>, c: Int): Boolean = tied(known).let { it[c] == it[(c + 1) % n] }
    fun settlesAll(known: Collection<Int>) = tied(known).let { t -> t.all { it == t[0] } }
    /** The same ropes with the ones tied to the far side of [c] swung by [by] degrees. */
    private fun swung(t: IntArray, c: Int, by: Int): Meet { val g = t[(c + 1) % n]; return copy(sizes = sizes.mapIndexed { i, s -> s + by * ((if (t[(i + 1) % n] == g) 1 else 0) - (if (t[i] == g) 1 else 0)) }) }
    /** Another meeting of the same ropes that agrees with every corner in [known] and differs at [c]; null when [c] is settled or nothing has room to move. */
    fun other(known: Collection<Int>, c: Int, step: Int = 10): Meet? { val t = tied(known); if (t[c] == t[(c + 1) % n]) return null
        for (least in listOf(20, 10, 5)) for (k in listOf(2, 3, 1, 4)) for (s in listOf(1, -1)) swung(t, c, k * step * s).let { if (it.sizes.all { v -> v >= least }) return it }
        return listOf(5, -5).firstNotNullOfOrNull { b -> swung(t, c, b).takeIf { it.sizes.all { v -> v >= 5 } } } }

    /** Every corner that follows in one step from [known], with each reason for it. [joined]: also when corners across match only as two or more together. */
    fun finds(known: Set<Int>, joined: Boolean = true): List<Found> { val out = ArrayList<Found>()
        for (s in sides) s.singleOrNull { it !in known }?.let { c -> out += Found(c, 180 - sum(s - c), Why.STRAIGHT, s - c) }
        for (p in pairs) for (q in pairs) if (p != q) for (a in p.toList()) for (b in q.toList()) { val one = span(a, b); if (sum(one) >= 180) continue; val two = span(mate(a)!!, mate(b)!!); if (!joined && (one.size > 1 || two.size > 1)) continue
            if (two.all { it in known }) one.singleOrNull { it !in known }?.let { c -> out += Found(c, sum(two) - sum(one - c), Why.ACROSS, two + (one - c)) } }
        sizes.indices.singleOrNull { it !in known }?.let { c -> out += Found(c, 360 - sum(sizes.indices - c), Why.ROUND, sizes.indices - c) }
        return out.distinctBy { it.at to it.why } }
    /** The shortest way from [known] to corner [goal], in the plainest steps that get there, or null when it cannot be told. */
    fun chain(known: Set<Int>, goal: Int): List<Found>? = chain(known, goal, false) ?: chain(known, goal, true)
    /** The way with the fewest steps, so that an explanation leans only on numbers that can be seen. */
    fun shortest(known: Set<Int>, goal: Int): List<Found>? = chain(known, goal, true)
    private fun chain(known: Set<Int>, goal: Int, joined: Boolean): List<Found>? { if (goal in known) return emptyList(); var now = listOf(known to emptyList<Found>()); val seen = hashSetOf(known)
        while (now.isNotEmpty()) { val next = ArrayList<Pair<Set<Int>, List<Found>>>()
            for ((k, way) in now) for (f in finds(k, joined)) { if (f.at == goal) return way + f; if (seen.add(k + f.at)) next += (k + f.at) to (way + f) }
            now = next }
        return null }
    /** Everything that can be worked out, in an order that works. */
    fun solve(known: Set<Int>): List<Found> { val out = ArrayList<Found>(); var k = known; while (true) { val f = (finds(k, false).minByOrNull { it.from.size } ?: finds(k).minByOrNull { it.from.size }) ?: return out; out += f; k = k + f.at } }

    /** The same ropes in the same order with other sizes: each corner in [differ] is at least [by] out. Straight lines stay straight. */
    fun redrawn(rng: Random, differ: Collection<Int>, by: Int = 15, least: Int = 20, ok: (Meet) -> Boolean = { true }): Meet? { val ls = List(n) { line(it) }; val each = ls.distinct()
        repeat(if (n > 7) 60 else 400) { val d = each.associateWith { rng.nextInt(-12, 13) * 5 }; val s = List(n) { sizes[it] + d.getValue(ls[(it + 1) % n]) - d.getValue(ls[it]) }
            if (s.all { it >= least } && differ.all { abs(s[it] - sizes[it]) >= by }) copy(sizes = s).let { if (ok(it)) return it } }
        return null }
    /** The same order with the lines spread evenly: a plan that gives nothing away. */
    fun plan(): Meet { val at = DoubleArray(n) { -1.0 }; val ends = pairs.flatMap { it.toList() }.sorted(); ends.forEachIndexed { k, r -> at[r] = 360.0 * k / ends.size }
        for ((k, r) in ends.withIndex()) { val next = ends[(k + 1) % ends.size]; val m = (next - r).mod(n); for (j in 1 until m) at[(r + j) % n] = at[r] + 360.0 / ends.size * j / m }
        val r = at.map { Math.round(it).toInt() }; return copy(sizes = List(n) { (r[(it + 1) % n] - r[it]).mod(360) }) }
    /** No two rays that are not one line look as if they were. */
    fun plainlyBent(by: Int = 15) = (0 until n).all { i -> (0 until n).all { j -> i == j || mate(i) == j || abs((rays[j] - rays[i]).mod(360) - 180) >= by } }

    // ---- the same thing for the shared reasoner: O in the middle, a letter at the end of each ray

    fun letter(ray: Int) = "ABCDEFGHIJKLMN"[ray.mod(n)].toString()
    fun corner(c: Int) = Corner(letter(c), "O", letter(c + 1))
    fun fact(c: Int): Fact = AngleIs(corner(c), sizes[c])
    fun figure(turn: Double = 0.0): Figure { var f = Figure().free("O", P.O); val done = HashSet<Int>()
        for (r in 0 until n) { if (r in done) continue; f = f.free(letter(r), P.polar(4.0 + r % 3, rays[r] + turn)).join(letter(r) + "O"); val m = mate(r)
            if (m != null) { f = f.on(letter(m), letter(r) + "O", 1.8 + 0.1 * (r % 3)).join("O" + letter(m)); done += m } }
        return f }
}

// ------------------------------------------------------------------------------------------------ questions

/** What the lines are made of, from the learner's own world. */
internal enum class Skin(val life: Life?, val line: String, val lines: String) { ROPE(null, "rope", "ropes"), ROAD(Life.TRAVEL, "road", "roads"), WOOD(Life.BUILD, "plank", "planks"), ROTI(Life.COOKING, "cut", "cuts"), LIGHT(Life.SCIENCE, "beam", "beams"), RANGOLI(Life.ART, "line", "lines") }
internal enum class Form { /** Type a size. */ SIZE, /** Same, bigger or smaller? */ SAME, /** Given only as "so many times its neighbour". */ TIMES, /** Two corners at two different points of one line. */ APART, /** Several steps, with reasons. */ CHAIN }

/**
 * One question. [meet] holds the true sizes, [drawn] what the picture shows: the same thing, unless the question is "not to size".
 * [given] are the corners whose size is told, [asked] the one wanted (or two side by side, wanted together).
 */
internal class Quest(override val family: String, override val difficulty: Double, override val answer: String, override val bugAnswers: Map<String, String>, val form: Form, val stage: Int,
    val meet: Meet, val drawn: Meet, val given: Set<Int>, val asked: List<Int>, val skin: Skin, val arms: List<Double>, val times: Int = 0, val figure: Boolean = true, val unnamed: Set<Int> = emptySet(), val everyStep: Boolean = false) : Problem {
    val toSize get() = meet == drawn
    val known get() = answer != OPEN
    /** The right number, when there is one. */
    val number: Int get() = meet.sum(asked)
    /** "It can't be told" is on offer wherever that could be the honest answer. */
    val mayBeOpen get() = stage >= 3 && form != Form.CHAIN && form != Form.TIMES
    /** The corners that the reason for the answer rests on, the asked one among them. */
    val grounds: Set<Int> by lazy { when { !known || form == Form.APART -> emptySet(); form == Form.SAME -> setOf(0, 2); form == Form.TIMES -> setOf(0, 1); asked.size > 1 -> given + asked; else -> meet.shortest(given, asked[0])?.lastOrNull()?.let { it.from.toSet() + it.at } ?: emptySet() } }
    /** For a chain: the shortest way there. */
    val chain: List<Found> get() = meet.chain(given, asked[0]) ?: emptyList()
    /** What to report for number [v] said to come from [why]. The right number for a sound reason counts as the answer, whichever sound reason it is. */
    fun said(v: Int, why: Why, known: Set<Int>): String = if (why == Why.LOOKS) "$v ${Why.LOOKS.id}" else if (v == number && meet.finds(known).any { it.at == asked[0] && it.why == why }) answer else "$v ${why.id}"
}

private val CROSS = listOf(0 to 2, 1 to 3)
internal fun crossing(a: Int) = Meet(listOf(a, 180 - a, a, 180 - a), CROSS)
internal fun three(p: Int, q: Int) = Meet(listOf(p, q, 180 - p - q).let { it + it }, listOf(0 to 3, 1 to 4, 2 to 5))

/** What each wrong rule would say about corner [c] when the corners in [known] are told. */
internal fun slips(m: Meet, known: Set<Int>, c: Int): Map<String, Int> { val out = LinkedHashMap<String, Int>(); val near = listOf((c + 1) % m.n, (c + m.n - 1) % m.n).firstOrNull { it in known }
    if (near != null) { out[Bug.NEIGHBOUR] = m.sizes[near]; if (m.sides.none { it.toSet() == setOf(c, near) }) out[Bug.LINE] = 180 - m.sizes[near] }
    m.across(c)?.let { if (it in known) out[Bug.ACROSS] = 180 - m.sizes[it] }
    val seen = HashSet<Int>(); return out.filter { (_, v) -> v > 0 && v != m.sizes[c] && seen.add(v) } }

internal object Make {
    private class Plan(val family: String, val difficulty: Double, val make: (Random, World) -> Quest?)
    private fun five(rng: Random, from: Int, to: Int) = from + 5 * rng.nextInt((to - from) / 5 + 1)
    private fun arms(n: Int, rng: Random) = List(n) { 0.66 + 0.34 * rng.nextDouble() }
    /** Real sizes: roads cross at 45° or more, a brace leans about half a square corner, a cut or a line can go anywhere. Roads and planks are broad, so what is [drawn] must leave room between them too. */
    private fun skin(m: Meet, drawn: Meet, rng: Random, world: World): Skin { if (rng.nextInt(3) == 0) return Skin.ROPE; val l = world.pick(rng, Skin.entries.mapNotNull { it.life }); val s = Skin.entries.first { it.life == l }; val whole = m.pairs.size * 2 == m.n; val least = min(m.sizes.min(), drawn.sizes.min())
        return if (when (s) { Skin.ROAD -> least >= if (m.n == 4) 45 else 40; Skin.WOOD -> m.n == 4 && whole && least in 40..70; Skin.ROTI -> whole; Skin.LIGHT -> m.n == 4 && whole && least in 30..75; else -> true }) s else Skin.ROPE }
    /** Null when a wrong rule would give the right answer, or two of them the same: such a question tells nothing. */
    private fun quest(family: String, difficulty: Double, bugs: Map<String, Int?>, stage: Int, meet: Meet, given: Set<Int>, asked: List<Int>, rng: Random, world: World, off: Boolean = false, open: Boolean = false, form: Form = Form.SIZE, times: Int = 0, figure: Boolean = true, unnamed: Set<Int> = emptySet(), look: Meet? = null): Quest? {
        if (!meet.sound) return null
        val drawn = look ?: if (off) meet.redrawn(rng, asked + listOfNotNull(given.firstOrNull())) { it.plainlyBent() && abs(it.sum(asked) - meet.sum(asked)) >= 15 } ?: return null else meet
        val right = meet.sum(asked); val b = (if (off && !open) bugs + (Bug.PICTURE to drawn.sum(asked)) else bugs).filterValues { it != null && it in 1..359 }.mapValues { it.value!! }
        if (b.values.toSet().size < b.size || !open && right in b.values) return null
        return Quest(family, difficulty, if (open) OPEN else "$right", b.mapValues { "${it.value}" }, form, stage, meet, drawn, given, asked, skin(meet, drawn, rng, world), arms(meet.n, rng), times, figure, unnamed) }

    fun allFour(rng: Random, world: World, beside: Boolean, off: Boolean): Quest? { val a = five(rng, 15, 165); if (a in 80..100) return null
        return quest("all-four", 0.05 + (if (beside) 0.1 else 0.0) + if (off) 0.1 else 0.0, if (beside) mapOf(Bug.NEIGHBOUR to a, Bug.TOTAL to 360 - a) else mapOf(Bug.ACROSS to 180 - a), 2, crossing(a), setOf(0), listOf(if (!beside) 2 else if (rng.nextBoolean()) 1 else 3), rng, world, off) }
    /** Two corners across, one with longer arms. The arms are chosen so that each wrong rule says something different. */
    fun sameAcross(rng: Random, world: World): Quest? { val a = five(rng, 30, 150); if (a in 75..105) return null; val adds = if (180 - a > a) "bigger" else "smaller"; val long = adds == "smaller"; val m = crossing(a)
        val near = if (long) 0.6 else 1.0; val far = if (long) 1.0 else 0.6; return Quest("all-four", 0.05, "same", mapOf(Bug.ARMS to if (long) "bigger" else "smaller", Bug.ACROSS to adds), Form.SAME, 1, m, m, setOf(0), listOf(2), skin(m, m, rng, world).let { if (it == Skin.ROTI || it == Skin.WOOD) Skin.ROPE else it }, listOf(near, near, far, far)) }
    fun oneSide(rng: Random, world: World, m: Int, off: Boolean): Quest? { val s = split(180, m, 15, rng) ?: return null; val i = rng.nextInt(m); val near = s[if (i > 0) i - 1 else 1]
        return quest("one-side", 0.15 + 0.1 * (m - 2) + if (off) 0.1 else 0.0, mapOf(Bug.TOTAL to 180 + s[i], (if (m > 2) Bug.LINE to 180 - near else Bug.NEIGHBOUR to near)), 2, Meet(s + 180, listOf(0 to m)), (0 until m).toSet() - i, listOf(i), rng, world, off) }
    fun roundPost(rng: Random, world: World, n: Int, line: Boolean, wide: Boolean, off: Boolean = false): Quest? {
        val s = if (line) (split(180, 2, 20, rng) ?: return null) + (split(180, n - 2, 20, rng) ?: return null) else split(360, n, 20, rng) ?: return null
        val m = Meet(s, if (line) listOf(0 to 2) else emptyList()); if (!m.plainlyBent()) return null; val i = if (wide) s.indices.maxBy { s[it] } else rng.nextInt(n); if (wide != (s[i] > 180) || s.indices.any { it != i && s[it] > 180 }) return null
        val near = s[(i + 1) % n]; return quest("round-post", 0.25 + 0.1 * (n - 3) + (if (line) 0.0 else 0.1) + if (wide) 0.1 else 0.0, mapOf(Bug.TOTAL to s[i] - 180, Bug.LINE to (180 - near).takeIf { !line || m.sides.none { x -> x.toSet() == setOf(i, (i + 1) % n) } }, Bug.BENT to if (n == 4) s[(i + 2) % 4] else null), 2, m, s.indices.toSet() - i, listOf(i), rng, world, off) }
    /** [ask]: 0 one of the two told, 1 those two together, 2 the third. */
    fun threeThrough(rng: Random, world: World, ask: Int, off: Boolean): Quest? { val (p, q, r) = split(180, 3, 20, rng) ?: return null; if (setOf(p, q, r).size < 3) return null; val m = three(p, q); val far = rng.nextBoolean()
        val asked = when (ask) { 0 -> listOf(if (far) 3 else 4); 1 -> listOf(3, 4); else -> listOf(if (far) 5 else 2) }; val near = if (far) p else q
        return quest("three-through", 0.4 + (if (ask == 2) 0.15 else if (ask == 1) 0.1 else 0.0) + if (off) 0.1 else 0.0, when (ask) { 0 -> mapOf(Bug.ACROSS to 180 - (if (far) p else q)); 1 -> mapOf(Bug.ACROSS to r, Bug.TOTAL to 360 - p - q); else -> mapOf(Bug.LINE to 180 - near, Bug.TOTAL to 360 - p - q, Bug.NEIGHBOUR to near) }, 3, m, setOf(0, 1), asked, rng, world, off) }
    fun halfRope(rng: Random, world: World, beside: Boolean, off: Boolean): Quest? { val a = five(rng, 30, 150); if (a in 80..100) return null; val w = if (beside) 180 - a else a; if (w < 35) return null; val s = five(rng, 15, w - 15); val first = rng.nextBoolean(); val (x, y) = if (first) s to w - s else w - s to s
        val m = if (beside) Meet(listOf(a, x, y, a, 180 - a), listOf(0 to 3, 1 to 4)) else Meet(listOf(a, 180 - a, x, y, 180 - a), listOf(0 to 2, 1 to 4)); if (!m.plainlyBent()) return null; val k = if (beside) 1 else 2; val told = if (first) k else k + 1; val want = if (first) k + 1 else k
        return quest("half-rope", 0.55 + (if (beside) 0.1 else 0.0) + if (off) 0.1 else 0.0, mapOf(Bug.BENT to w, Bug.LINE to 180 - s, Bug.NEIGHBOUR to s), 3, m, setOf(0, told), listOf(want), rng, world, off) }
    val TIMES = listOf(2, 3, 4, 5, 8, 9, 11, 14)
    fun timesBigger(rng: Random, world: World, k: Int, figure: Boolean): Quest? { val b = 180 / (k + 1); val big = rng.nextBoolean(); val m = crossing(b)
        return quest("times-bigger", 0.4 + (if (k > 5) 0.1 else 0.0) + if (figure) 0.0 else 0.1, mapOf(Bug.TOTAL to if (big) 2 * k * b else 2 * b), if (k > 5) 3 else 2, m, emptySet(), listOf(if (big) 1 else 0), rng, world, form = Form.TIMES, times = k, figure = figure) }
    /** Half of these can be told and half cannot, and all of them say that they are not to size, or a ruler would answer. */
    fun canItBeKnown(rng: Random, world: World, open: Boolean): Quest? { val d = if (open) 0.75 else 0.6; val f = "can-it-be-known"
        if (!open) return when (rng.nextInt(3)) {
            0 -> { val s = split(180, 3, 20, rng) ?: return null; val i = rng.nextInt(3); quest(f, d, mapOf(Bug.LINE to 180 - s[if (i > 0) i - 1 else 1]), 3, Meet(s + 180, listOf(0 to 3)), setOf(0, 1, 2) - i, listOf(i), rng, world, true) }
            1 -> threeThrough(rng, world, 2, true)?.let { quest(f, d, mapOf(Bug.LINE to 180 - it.meet.sizes[if (it.asked[0] == 5) 0 else 1]), 3, it.meet, it.given, it.asked, rng, world, true) }
            else -> halfRope(rng, world, rng.nextBoolean(), true)?.let { q -> quest(f, d, mapOf(Bug.BENT to q.bugAnswers.getValue(Bug.BENT).toInt(), Bug.LINE to q.bugAnswers.getValue(Bug.LINE).toInt()), 3, q.meet, q.given, q.asked, rng, world, true) } }
        val p = five(rng, 30, 120)
        return when (rng.nextInt(4)) {
            // Two corners on one line, at two different points: the picture is two bends, not one meeting.
            0 -> { val x = five(rng, 30, 150); if (abs(x - (180 - p)) < 20 || abs(x - p) < 15) return null; val m = Meet(listOf(p, 180 - p, 180), listOf(0 to 2)); quest(f, d, mapOf(Bug.LINE to 180 - p), 3, m, setOf(0), listOf(1), rng, world, open = true, form = Form.APART, look = Meet(listOf(x, 180 - x, 180), listOf(0 to 2))) }
            1, 2 -> { val s = split(180 - p, 2, 20, rng) ?: return null; val named = rng.nextBoolean(); if ((180 - p) % 2 != 0 || (180 - p) / 2 % 5 != 0) return null
                quest(f, d, mapOf(Bug.LINE to 180 - p, Bug.EVEN to (180 - p) / 2), 3, Meet(listOf(p) + s + 180, listOf(0 to 3)), setOf(0), listOf(if (rng.nextBoolean()) 1 else 2), rng, world, off = true, open = true).let { q -> if (named || q == null) q else Quest(q.family, q.difficulty, q.answer, q.bugAnswers, q.form, q.stage, q.meet, q.drawn, q.given, q.asked, q.skin, q.arms, unnamed = setOf(1, 2) - q.asked.toSet()) } }
            else -> { if (p in 80..100) return null; val x = five(rng, 30, 150); val m = Meet(listOf(p, 180 - p, x, 180 - x), listOf(0 to 2)); if (!m.plainlyBent() || abs(x - p) < 15) return null; quest(f, d, mapOf(Bug.BENT to p, Bug.ACROSS to 180 - p), 3, m, setOf(0), listOf(2), rng, world, off = true, open = true) } } }
    fun reasonChain(rng: Random, world: World, steps: Int, every: Boolean, off: Boolean): Quest? { val (f, h) = (if (steps > 2) listOf(4 to 1) else listOf(3 to 0, 3 to 1, 4 to 0, 3 to 2, 2 to 2)).random(rng); val m = pond(f, h, rng, 5) ?: return null; val told = m.sizes.indices.shuffled(rng).take(f + h - 1).toSet(); if (!m.settlesAll(told)) return null
        val goal = (m.sizes.indices - told).shuffled(rng).firstOrNull { g -> m.chain(told, g)?.let { c -> c.size == steps && c.flatMap { it.from }.toSet().containsAll(told) } == true } ?: return null
        val drawn = if (off) m.redrawn(rng, listOf(goal), least = 15) { it.plainlyBent(12) } ?: m.plan().takeIf { abs(it.sizes[goal] - m.sizes[goal]) >= 15 } ?: return null else m; val n = m.sizes[goal]
        return Quest("reason-chain", 0.6 + 0.1 * (steps - 2) + (if (every) 0.1 else 0.0) + if (off) 0.1 else 0.0, "$n ${m.chain(told, goal)!!.last().why.id}", mapOf(Bug.PICTURE to "${drawn.sizes[goal]} ${Why.LOOKS.id}"), Form.CHAIN, 4, m, drawn, told, listOf(goal), skin(m, drawn, rng, world), arms(m.n, rng), everyStep = every) }

    private val YES = listOf(false, true)
    private val PLANS: List<Plan> = buildList {
        add(Plan("all-four", 0.05) { r, w -> sameAcross(r, w) })
        for (b in YES) for (n in YES) add(Plan("all-four", 0.05 + (if (b) 0.1 else 0.0) + if (n) 0.1 else 0.0) { r, w -> allFour(r, w, b, n) })
        for (m in 2..4) for (n in YES) add(Plan("one-side", 0.15 + 0.1 * (m - 2) + if (n) 0.1 else 0.0) { r, w -> oneSide(r, w, m, n) })
        for (n in 3..5) for (l in YES) for (big in YES) if (!(l && (big || n == 3))) add(Plan("round-post", 0.25 + 0.1 * (n - 3) + (if (l) 0.0 else 0.1) + if (big) 0.1 else 0.0) { r, w -> roundPost(r, w, n, l, big) })
        for (a in 0..2) for (n in YES) add(Plan("three-through", 0.4 + (if (a == 2) 0.15 else if (a == 1) 0.1 else 0.0) + if (n) 0.1 else 0.0) { r, w -> threeThrough(r, w, a, n) })
        for (b in YES) for (n in YES) add(Plan("half-rope", 0.55 + (if (b) 0.1 else 0.0) + if (n) 0.1 else 0.0) { r, w -> halfRope(r, w, b, n) })
        for (far in YES) for (fig in YES) add(Plan("times-bigger", 0.4 + (if (far) 0.1 else 0.0) + if (fig) 0.0 else 0.1) { r, w -> timesBigger(r, w, TIMES.filter { (it > 5) == far }.random(r), fig) })
        for (o in YES) add(Plan("can-it-be-known", if (o) 0.75 else 0.6) { r, w -> canItBeKnown(r, w, o) })
        // Three steps already take five lines: no pond that can be read on a phone needs four.
        for (s in 2..3) for (e in YES) for (n in YES) add(Plan("reason-chain", 0.6 + 0.1 * (s - 2) + (if (e) 0.1 else 0.0) + if (n) 0.1 else 0.0) { r, w -> reasonChain(r, w, s, e, n) }) }
    val families = PLANS.map { it.family }.distinct()

    /** A question near [want]. Families take turns fairly: one with many variants is not asked more often for that. */
    fun near(rng: Random, want: Double, world: World = World(), family: String? = null): Quest { val w = want.coerceIn(0.05, 0.95)
        repeat(40) { val fit = PLANS.filter { family == null || it.family == family }.map { p -> val d = (p.difficulty - w) / 0.07; p to (exp(-d * d) + 1e-9) / PLANS.count { it.family == p.family } }; var r = rng.nextDouble() * fit.sumOf { it.second }
            val plan = (fit.firstOrNull { r -= it.second; r <= 0 } ?: fit.last()).first; repeat(400) { plan.make(rng, world)?.let { return it } } }
        return Quest("all-four", 0.15, "130", mapOf(Bug.NEIGHBOUR to "50", Bug.TOTAL to "310"), Form.SIZE, 2, crossing(50), crossing(50), setOf(0), listOf(1), Skin.ROPE, List(4) { 1.0 }) }
    /** The question that shows whether [bug] still has its hold: a fresh one in which that wrong rule gives an answer of its own. */
    fun after(bug: String, rng: Random, world: World = World()): Quest { repeat(400) { val q = when (bug) {
            Bug.NEIGHBOUR -> allFour(rng, world, true, false); Bug.ACROSS -> allFour(rng, world, false, false); Bug.LINE -> oneSide(rng, world, 3, false); Bug.BENT -> halfRope(rng, world, rng.nextBoolean(), false)
            Bug.TOTAL -> if (rng.nextBoolean()) roundPost(rng, world, 3, false, false) else oneSide(rng, world, 3, false); Bug.PICTURE -> allFour(rng, world, true, true); Bug.ARMS -> sameAcross(rng, world); else -> canItBeKnown(rng, world, true) }
            if (q != null && bug in q.bugAnswers) return q }
        return near(rng, 0.2, world) }
}

/** Asks a maker that may say no until it says yes. (A sequence would end at the first null.) */
internal fun <T : Any> made(ok: (T) -> Boolean = { true }, make: () -> T?): T { repeat(20_000) { make()?.let { if (ok(it)) return it } }; error("This maker never makes one") }
internal fun lampWord(n: Int) = if (n == 1) "1 lamp" else "$n lamps"
/** [total] cut into [n] corners of at least [least], in fives; null when this draw does not fit. */
internal fun split(total: Int, n: Int, least: Int, rng: Random, step: Int = 5): List<Int>? { val cuts = List(n - 1) { step * rng.nextInt(1, total / step) }.sorted(); val s = (listOf(0) + cuts + total).zipWithNext { a, b -> b - a }; return s.takeIf { it.all { v -> v >= least } } }

// ------------------------------------------------------------------------------------------------ the game: Cut Before You See

/** [full] ropes that run through and [half] ropes that stop at the post, in steps of [step], with no corner under 20, over 150 or square. [square] asks for exactly one square corner. */
internal fun pond(full: Int, half: Int, rng: Random, step: Int = 10, square: Boolean = false): Meet? { val turns = 180 / step; val ds = (0 until turns).shuffled(rng).take(full + half).map { it * step }
    val dirs = ds.take(full).flatMap { listOf(it, it + 180) } + ds.drop(full).map { it + if (rng.nextBoolean()) 180 else 0 }; val r = dirs.sorted(); val first = r[0]; val n = r.size; val s = List(n) { (r[(it + 1) % n] - r[it]).mod(360) }
    val pairs = ds.take(full).map { r.indexOf(it) to r.indexOf(it + 180) }; val squares = s.count { it == 90 }
    return if (s.any { it < 20 || it > 150 } || squares != (if (square) 1 else 0)) null else Meet(s, pairs).also { check(first >= 0) } }

/** A pond to cover. [hooks]: corners where a lantern can hang. [square]: a corner whose square mark is on the plan. */
internal class Board(val level: Int, val pond: Meet, val hooks: List<Int>, val lanterns: Int, val square: Int? = null) {
    val plan = pond.plan(); val n get() = pond.n
    /** Told before any lantern hangs. */
    val told: Set<Int> = setOfNotNull(square)
    fun settled(hung: Collection<Int>) = pond.settlesAll(told + hung)
    /** Every way to hang all the lanterns. */
    val choices: List<Set<Int>> by lazy { pick(hooks, lanterns) }
    private fun pick(from: List<Int>, k: Int): List<Set<Int>> = if (k == 0) listOf(emptySet()) else from.indices.flatMap { i -> pick(from.drop(i + 1), k - 1).map { it + from[i] } }
    /** Another pond that shows the same numbers, and the corner where it differs most. Null when the lanterns settle everything. */
    fun other(hung: Collection<Int>): Pair<Meet, Int>? { val k = told + hung; return pond.sizes.indices.filter { it !in k && !pond.settles(k, it) }.mapNotNull { c -> pond.other(k, c)?.let { it to c } }.maxByOrNull { (m, c) -> abs(m.sizes[c] - pond.sizes[c]) } }
}

internal object Boards {
    /** The board worked out by hand in the design. */
    val CHECKED = Board(3, Meet(listOf(50, 60, 70, 50, 20, 40, 70), listOf(0 to 3, 1 to 4, 2 to 6)), listOf(0, 2, 3, 4, 6), 3)
    const val TOP = 5
    fun make(level: Int, rng: Random): Board { val l = level.coerceIn(1, TOP)
        repeat(if (l == TOP) 1600 else 200) { val (f, h) = when (l) { 1 -> 2 to 0; 2 -> 3 to 0; 3 -> 3 to 1; else -> if (rng.nextBoolean()) 4 to 0 else 3 to if (l == 4) 2 else 1 }
            val m = pond(f, h, rng, square = l == 5) ?: return@repeat; val sq = if (l == 5) m.sizes.indexOf(90) else null; val lamps = f + h - 1 - if (l == 5) 1 else 0; if (lamps < 1) return@repeat
            val hooks = (m.sizes.indices - setOfNotNull(sq)).shuffled(rng).take(when (l) { 1 -> 2; 2 -> 4; else -> lamps + 2 }).sorted(); val b = Board(l, m, hooks, lamps, sq); val good = b.choices.count { b.settled(it) }
            // What the lanterns settle must also be reachable one corner at a time, or nobody could say why.
            if (good < 1 || l >= 3 && good * 2 > b.choices.size || b.choices.any { c -> b.settled(c) && b.told.plus(c).let { k -> m.solve(k).size + k.size < m.n } }) return@repeat
            return b }
        return CHECKED }
    /** From the level the app asks for. */
    fun level(want: Double) = (1 + (want * 5).toInt()).coerceIn(1, TOP)
}

/** What a laid cloth shows. */
internal enum class Lie { FITS, GAP, RUFFLE }
internal fun lie(cloth: Int, true_: Int) = if (cloth == true_) Lie.FITS else if (cloth < true_) Lie.GAP else Lie.RUFFLE

// ------------------------------------------------------------------------------------------------ proof of learning, with no crossing drawn

/** A pillar nobody can get into: a string along one wall runs on past the corner, [out] degrees from the other wall. */
internal class Pillar(val out: Int) { val corner = 180 - out; val loose = 180 - out }
/** Paths that leave one place. [gaps] are the corners between them, going round. */
internal class Paths(val gaps: List<Int>) { val n get() = gaps.size
    /** Pairs of paths that are one straight path, counted from 0. */
    val straight: List<Pair<Int, Int>> = (0 until n).flatMap { i -> (i + 1 until n).filter { j -> gaps.subList(i, j).sum() == 180 }.map { i to it } } }
internal object Prove4 {
    fun pillar(rng: Random) = Pillar((48..84).filter { it % 5 != 0 && it % 2 == 0 }.random(rng))
    /** Four paths: exactly one pair straight on, or none, and then one pair that nearly is. */
    fun paths(rng: Random, some: Boolean): Paths { while (true) { val a = rng.nextInt(20, 70) * 2; val b = 180 - a + if (some) 0 else listOf(-8, -6, 6, 8).random(rng); val c = rng.nextInt(20, 70) * 2; val g = listOf(a, b, c, 360 - a - b - c); if (g.any { it < 40 } || g.toSet().size < 4) continue
        val at = rng.nextInt(4); val p = Paths(g.drop(at) + g.take(at)); if (p.straight.size == if (some) 1 else 0) { // no pair may be nearly straight by accident when one really is
            val near = (0..1).count { i -> abs(p.gaps[i] + p.gaps[i + 1] - 180) in 1..4 }; if (near == 0) return p } } }
    /** Three straight sticks tied at one point: two corners side by side are told. */
    fun sticks(rng: Random): Meet { val p = 5 * rng.nextInt(7, 13); return three(p, p).takeIf { it.sizes[2] != p } ?: three(50, 50) }
}

// ------------------------------------------------------------------------------------------------ saying why

internal fun deg(v: Int) = "$v°"
/** One step in symbols: `180° − 50° − 70° = 60°`. */
internal fun sumLine(whole: Int, off: List<Int>, left: Int) = (listOf(whole) + off).joinToString(" − ") { deg(it) } + " = " + deg(left)
/** Words above the scene, more of them in smaller type, and a line of symbols. */
internal class Told(val say: String, val more: String? = null, val sum: String? = null)
/** One step as a sentence and in symbols. [line] is what the lines are made of. */
internal fun because(m: Meet, f: Found, line: String): Told = when (f.why) {
    Why.STRAIGHT -> Told("One side of a straight $line is always 180°.", sum = sumLine(180, f.from.map { m.sizes[it] }, f.size))
    Why.ROUND -> Told("All the way round is always 360°.", sum = sumLine(360, f.from.map { m.sizes[it] }, f.size))
    else -> { val near = m.runs(f.from.toSet() + f.at).first { f.at in it } - f.at; val far = f.from - near.toSet(); val whole = deg(m.sum(far)); val parts = far.joinToString(" + ") { deg(m.sizes[it]) }
        if (near.isEmpty()) Told(if (far.size == 1) "Straight across a crossing, corners match." else "The ${COUNT[far.size]} corners straight across make $whole, so this one is $whole.", sum = "$parts = $whole")
        else Told("Straight across is $whole, so these ${COUNT[near.size + 1]} make $whole together.", sum = parts + near.joinToString("") { " − " + deg(m.sizes[it]) } + " = " + deg(f.size)) } }
private val COUNT = listOf("no", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine")
/** `twice`, `3 times`. */
internal fun times(k: Int) = if (k == 2) "twice" else "$k times"
/** What cutting [said]° for a corner of [open]° would do. */
internal fun meant(said: Int, open: Int) = when { said < open -> "${deg(said)} leaves ${deg(open - said)} of this corner bare."; said > open -> "${deg(said)} runs ${deg(said - open)} past the edge."; else -> "${deg(said)} lies flat." }
/** The question, and what else must be known about the picture. */
internal fun Quest.words(depth: Int): Told { val a = skin.line; val b = skin.lines; val ask = "How wide is the corner marked '?'"; val off = if (toSize) null else if (meet.pairs.size * 2 < meet.n) "Not to size, and some $b stop in the middle." else "Not to size, but every $a is straight."
    return when { form == Form.SAME -> Told("Is '?' smaller than the corner across, the same or bigger?", "Two straight $b cross.")
        form == Form.TIMES -> { val which = if (asked[0] == 1) "wider" else "smaller"; if (figure) Told("One corner is ${times(times)} as wide as its neighbour.", "How wide is the $which one?") else Told("Two corners fill one side of a line, one ${times(times)} as wide as the other.", "How wide is the $which one?") }
        form == Form.APART -> Told(ask, "Two $b meet a straight one at two points.")
        form == Form.CHAIN -> if (everyStep) Told("Find '?', and say why at each step.", off) else Told("How wide is the corner marked '?', and why?", off)
        asked.size > 1 -> Told("How wide are the two marked corners together?", off ?: "Three straight $b cross at one point.")
        meet.pairs.isEmpty() -> Told(ask, "Every $a here stops in the middle.")
        meet.pairs.size * 2 < meet.n -> Told(ask, "Not every $a goes right through.")
        else -> Told(ask, off ?: if (depth <= 1) null else "Both $b are straight.".takeIf { meet.n == 4 }) } }

/** A question that a scene asks in its own way: only what the app needs to know of it. */
internal class Small(override val family: String, override val difficulty: Double, override val answer: String, override val bugAnswers: Map<String, String> = emptyMap()) : Problem
internal fun signed(v: Int) = if (v < 0) "−${-v}" else "$v"

// ------------------------------------------------------------------------------------------------ one is lying

/** A surveyor's note on straight roads that cross: every corner is written down right but the one at [at], which says [wrong]. */
internal class Note(val truth: Meet, val at: Int, val wrong: Int) { val n get() = truth.n; val half = n / 2; val says = truth.sizes.mapIndexed { i, s -> if (i == at) wrong else s }
    /** The corners on one side of a line, starting with corner [i]. */
    fun side(i: Int) = List(half) { (i + it).mod(n) }
    fun total(cs: Collection<Int>) = cs.sumOf { says[it] }
    /** Who may be the liar when the sides that start at the keys of [tried] have been tested: in every one that did not fit, and in none that did. */
    fun suspects(tried: Map<Int, Boolean>): List<Int> = (0 until n).filter { i -> tried.all { (s, fits) -> (i in side(s)) != fits } }
    /** The corner from which these run on without a gap, or null when they do not lie side by side. */
    fun start(cs: Collection<Int>): Int? = cs.firstOrNull { s -> List(cs.size) { (s + it).mod(n) }.toSet() == cs.toSet() } }
internal object Notes { val FIRST = Note(crossing(65), 3, 125); val SECOND = Note(three(40, 75), 4, 70)
    fun make(roads: Int, rng: Random): Note { while (true) { val m = if (roads == 2) crossing(5 * rng.nextInt(9, 28)).takeIf { it.sizes[0] !in 80..100 } else split(180, 3, 30, rng)?.takeIf { it.toSet().size == 3 }?.let { three(it[0], it[1]) }; if (m == null) continue; val at = rng.nextInt(m.n); val w = m.sizes[at] + listOf(-15, -10, 10, 15).random(rng); if (w !in m.sizes && w >= 20) return Note(m, at, w) } } }

// ------------------------------------------------------------------------------------------------ drawn to order

/** Two strokes of a finger, read as straight lines that cross. */
internal class Cross(val at: P, val one: Double, val two: Double, val arms: List<Double>) { /** The turn from the first line on to the second, 1 to 179. */ val open get() = (two - one).mod(180.0) }
internal enum class Ink { STRAIGHT, BENT, SHORT }
/** Whether a stroke is a straight line, judged kindly: it may stray from its own chord by an eighth. */
internal fun ink(s: List<P>, least: Double = 60.0): Ink { val a = s.first(); val b = s.last(); val l = a far b; if (l < least) return if (s.zipWithNext { p, q -> p far q }.sum() < least) Ink.SHORT else Ink.BENT; val d = b - a; return if (s.all { abs(d cross (it - a)) / l <= l / 8 }) Ink.STRAIGHT else Ink.BENT }
/** Null when the two do not run right across each other. */
internal fun cross(s: List<P>, t: List<P>): Cross? { val a = s.first(); val b = s.last(); val c = t.first(); val d = t.last(); val u = b - a; val v = d - c; val k = u cross v; if (abs(k) < 1e-6) return null; val x = ((c - a) cross v) / k; val y = ((c - a) cross u) / k; if (x !in 0.1..0.9 || y !in 0.1..0.9) return null; val o = a + u * x; if (abs(k) / (u.len * v.len) < 0.12) return null
    return Cross(o, u.dir, v.dir, listOf(o far b, o far d, o far a, o far c)) }
/** An order for the four corners of a crossing. The four numbers go round; null is for the learner to write. */
internal class Slip4(val asks: List<Int?>) { /** Straight lines allow it only when each corner and the next share 180°. */ val makeable get() = asks.all { it != null } && (0..3).all { asks[it]!! + asks[(it + 1) % 4]!! == 180 } }
/** An order that two lines can fill one time in three. Otherwise its corners across make 180° and its neighbours do not: just what someone who mixes the two would call right. */
internal fun order4(rng: Random): Slip4 { val a = 5 * rng.nextInt(8, 15); val b = 180 - a; val l = if (rng.nextInt(3) == 0) listOf(a, b, a, b) else listOf(a, a, b, b); val r = rng.nextInt(4); return Slip4(l.drop(r) + l.take(r)) }
internal fun ask(o: Slip4): Small = Small("all-four", 0.15, if (o.makeable) "yes" else "no", mapOf(Bug.ACROSS to if (o.makeable) "no" else "yes"))
/** Four corners as they were written, read from the smallest on, so that the same crossing reads the same from any corner. */
internal fun roundFrom(v: List<Int>): String { val i = v.indexOf(v.min()); return (v.drop(i) + v.take(i)).joinToString(", ") }
/** Writing all four corners when one is [k] times its neighbour. */
internal fun askTimes(k: Int): Small { val lo = 180 / (k + 1); fun all(x: Int) = roundFrom(listOf(x, k * x, x, k * x))
    return Small("times-bigger", 0.4 + if (k > 5) 0.1 else 0.0, all(lo), mapOf(Bug.TOTAL to all(2 * lo))) }
/** Finding corner [c] of the crossing [m] from corner [told]: right across, or beside it. */
internal fun ask4(m: Meet, c: Int, told: Int = 0): Problem = (c - told).mod(2).let { side -> Small("all-four", if (side == 0) 0.05 else 0.15, "${m.sizes[c]}", if (side == 0) mapOf(Bug.ACROSS to "${180 - m.sizes[told]}") else mapOf(Bug.NEIGHBOUR to "${m.sizes[told]}", Bug.TOTAL to "${360 - m.sizes[told]}")) }
