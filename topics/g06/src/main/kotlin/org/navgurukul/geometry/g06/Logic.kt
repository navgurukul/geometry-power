package org.navgurukul.geometry.g06

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.area
import org.navgurukul.geometry.core.geo.corners
import org.navgurukul.geometry.core.geo.cut
import org.navgurukul.geometry.core.geo.perimeter
import org.navgurukul.geometry.core.geo.sidesName
import org.navgurukul.geometry.core.geo.signedArea
import org.navgurukul.geometry.core.geo.simple
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.geo.trueCorners
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sight
import org.navgurukul.geometry.kit.Problem
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

const val NEEDS_LEVEL = "needs-level"
const val NEEDS_FAT = "needs-fat"
const val NEEDS_MATCH = "needs-match"
const val POINTS_DO = "three-points-do"
const val GAP_FINE = "gap-is-fine"
const val REGULAR_ONLY = "regular-only"
const val SKIPS_INNER = "skips-inner"
const val ANY_ORDER = "letters-any-order"
val BUGS = listOf(NEEDS_LEVEL, NEEDS_FAT, NEEDS_MATCH, POINTS_DO, GAP_FINE, REGULAR_ONLY, SKIPS_INNER, ANY_ORDER)

const val IS_IT = "is-it"
const val WHAT_BROKE = "what-broke"
const val COUNT_NAME = "count-name"
const val LETTER_WALK = "letter-walk"
const val DRAW_TO_ORDER = "draw-to-order"
const val THREE_LINES = "three-lines"
const val WORD_TEST = "word-test"

// ---- What each wrong rule would call a triangle ----

/** Degrees between a direction and level, 0 to 90. */
fun offLevel(d: P) = (d.dir % 180).let { min(it, 180 - it) }
/** How far from level the lowest side lies. */
fun lowestTilt(ps: List<P>): Double { val i = ps.indices.minBy { ps[it].y + ps[(it + 1) % ps.size].y }; return offLevel(ps[(i + 1) % ps.size] - ps[i]) }
fun alike(ps: List<P>, slack: Double = 0.03): Boolean { val s = ps.indices.map { ps[it] far ps[(it + 1) % ps.size] }; return s.max() - s.min() <= slack * s.max() }

/** Whether someone with this wrong rule says "triangle". */
fun calls(bug: String, e: Edge): Boolean = when (bug) {
    NEEDS_LEVEL -> e.isTriangle && lowestTilt(e.ps) <= 10
    NEEDS_FAT -> e.isTriangle && corners(e.ps).min() >= 20
    NEEDS_MATCH -> e.isTriangle && alike(e.ps)
    POINTS_DO -> !e.open && e.sides == 3 && !e.flat
    GAP_FINE -> e.straight && e.sides == 3 && !e.flat
    else -> e.isTriangle }
val LOOK_BUGS = listOf(NEEDS_LEVEL, NEEDS_FAT, NEEDS_MATCH, POINTS_DO, GAP_FINE)

// ---- The seven families ----

/** One shape: yes or no. Several: the letters of the true ones, "a c d". [posed] ones must stay as they sit, because the way they sit is the question. */
class IsIt(val shapes: List<Edge>, val posed: Boolean = false) : Problem {
    override val family = IS_IT
    override val difficulty = shapes.maxOf { hard(it) }.coerceIn(0.0, 1.0)
    override val answer = said { it.isTriangle }
    override val bugAnswers = LOOK_BUGS.associateWith { b -> said { calls(b, it) } }
    fun said(yes: (Edge) -> Boolean) = if (shapes.size == 1) (if (yes(shapes[0])) "yes" else "no") else write(shapes.indices.filter { yes(shapes[it]) }.toSet())
    fun write(on: Set<Int>) = if (on.isEmpty()) NONE else on.sorted().joinToString(" ") { "${'a' + it}" }
    /** The same shapes, each sitting its own way. True ones may be pulled long. */
    fun sitting(rng: Random, look: () -> Look) = IsIt(shapes.map { it.sit(look(), rng, stretch = true) })
    companion object {
        fun hard(e: Edge): Double { val l = e.look; return if (e.isTriangle) 0.05 + 0.1 * l.tilt + 0.25 * l.thin + 0.1 * l.upsideDown + 0.1 * l.noBase else faultOf(e).weight + 0.1 * l.tilt }
    }
}
/** Which single thing is wrong with a shape that is not a triangle. */
fun faultOf(e: Edge) = if (e.open) Fault.GAP else if (e.soft.isNotEmpty()) Fault.SOFT else if (e.bend.isNotEmpty()) Fault.BENT else Fault.EXTRA

class WhatBroke(val shape: Edge) : Problem {
    override val family = WHAT_BROKE
    override val difficulty = (0.25 + 0.5 * (if (shape.isTriangle) 0.0 else faultOf(shape).weight) + if (shape.isTriangle) 0.1 else 0.0)
    override val answer = shape.fails.firstOrNull() ?: NONE
    // Someone who takes three soft points, or three loose sides, for a triangle sees nothing broken here.
    override val bugAnswers = buildMap { if (answer == STRAIGHT) put(POINTS_DO, NONE); if (answer == CLOSED) put(GAP_FINE, NONE) }
    fun sitting(rng: Random, look: Look) = WhatBroke(shape.sit(look, rng, stretch = true))
}

/** How many corners, or which name. */
class CountName(val shape: Edge, val byName: Boolean, /** What it is a picture of, in words. */ val story: String = "") : Problem {
    val n = shape.corners; val inward = if (shape.ps.size > 3) inwards(shape) else 0
    val neat = inward == 0 && alike(shape.ps) && corners(shape.ps).let { it.max() - it.min() < 3 }
    override val family = COUNT_NAME
    override val difficulty = (0.1 + 0.05 * (n - 3) + (if (neat) 0.0 else 0.15) + 0.1 * inward + if (byName) 0.1 else 0.0).coerceIn(0.0, 1.0)
    override val answer = said(n)
    override val bugAnswers = buildMap { if (inward > 0) put(SKIPS_INNER, said(n - inward)); if (byName && n > 4 && !neat) put(REGULAR_ONLY, NO_NAME) }
    fun said(k: Int) = if (byName) sidesName(k) else "$k"
    fun sitting(rng: Random, look: Look) = CountName(shape.sit(look, rng), byName, story)
    /** Four names to choose from: the true one, the one for those who pass over a corner that points in, one more, and "no name". They stand in the order of their corners, so that nothing shows which is which. */
    fun choices() = listOf(n, n - inward, listOf(5, 6, 8).first { it != n && it != n - inward }).distinct().sorted().map { sidesName(it) } + NO_NAME
    companion object { const val NO_NAME = "no name"; val NAMES = listOf(3, 4, 5, 6, 8).map { sidesName(it) } + NO_NAME }
}
/** What lies under the cloth for someone who comes back: a shape nobody expects, with a corner or two pointing in. Counted with or without those, it has a common name. */
fun buried(rng: Random, look: Look): CountName { val e = when (rng.nextInt(6)) { 0 -> DART; 1 -> ELL; 2 -> TEE; 3 -> ring(5, 1, true, rng); 4 -> ring(6, 2, true, rng); else -> ring(8, 2, true, rng) }
    return CountName(e.sized(100.0).sit(look, rng).sized(210.0), true) }

/** Name a shape by walking its letters. [letters] stand at its corners, in corner order. */
class LetterWalk(val shape: Edge, val letters: List<Char>) : Problem {
    private val n = letters.size; private val inward = inwards(shape)
    override val family = LETTER_WALK
    override val difficulty = 0.35 + 0.1 * (n - 4) + 0.1 * inward
    override val answer = letters.joinToString("")
    override val bugAnswers = pageOrder(shape.ps, letters).let { if (walks(it)) emptyMap() else mapOf(ANY_ORDER to it) }
    /** Any start, either way round. */
    fun walks(name: String) = name.length == n && (0 until n).any { s -> (0 until n).all { name[it] == letters[(s + it) % n] } || (0 until n).all { name[it] == letters[(s - it).mod(n)] } }
}
/** Reads letters as lines of a page: top row first, each row from the left. */
fun pageOrder(ps: List<P>, letters: List<Char>): String { val tall = ps.maxOf { it.y } - ps.minOf { it.y }; val left = ps.indices.sortedByDescending { ps[it].y }.toMutableList(); val out = StringBuilder()
    while (left.isNotEmpty()) { val top = ps[left[0]].y; val row = left.filter { top - ps[it].y <= 0.25 * tall }.sortedBy { ps[it].x }; row.forEach { out.append(letters[it]) }; left.removeAll(row) }
    return out.toString() }

/** [say] and [not] are for the log; [order] and [miss] are what the learner reads. */
enum class Wish(val say: String, val not: String, val order: String, private val miss: String) { NO_LEVEL("no level side", "a level side", "and 'no level side'", "one side lies 'level', or nearly"), POINT_DOWN("point down", "not point down", "that points 'down'", "it does not point 'down'"), ONE_IN("one corner pointing in", "not one corner pointing in", "and 'one corner pointing in'", "");
    /** What is still missing in this drawing. */
    fun missing(ps: List<P>): String = if (this != ONE_IN) miss else corners(ps).count { it > 187 }.let { if (it == 0) "no corner points 'in'" else "'$it' corners point in" } }
/** Draw a shape with so many corners, and one more thing. */
class DrawToOrder(val n: Int, val wish: Wish) : Problem {
    override val family = DRAW_TO_ORDER
    override val difficulty = 0.2 + 0.1 * (n - 3) + if (wish == Wish.ONE_IN) 0.2 else 0.0
    override val answer = "$n corners, ${wish.say}"
    // Someone who does not count the corner that points in draws one corner too many.
    override val bugAnswers = if (wish == Wish.ONE_IN) mapOf(SKIPS_INNER to "${n + 1} corners, ${wish.say}") else emptyMap()
    fun said(ps: List<P>) = "${ps.size} corners, ${if (keeps(ps)) wish.say else wish.not}"
    fun keeps(ps: List<P>) = keeps(wish, ps)
    fun right(ps: List<P>) = ps.size == n && keeps(ps)
    companion object {
        /** Fingers shake, so nearly level counts as either. */
        fun keeps(w: Wish, ps: List<P>): Boolean = when (w) {
            Wish.NO_LEVEL -> ps.indices.all { offLevel(ps[(it + 1) % ps.size] - ps[it]) > 5 }
            Wish.POINT_DOWN -> { val low = ps.minBy { it.y }; val tall = ps.maxOf { it.y } - low.y; ps.all { it === low || it.y > low.y + 0.07 * tall } }
            Wish.ONE_IN -> simple(ps) && corners(ps).count { it > 187 } == 1 } }
}

class ThreeLines(val cloth: Cloth) : Problem {
    override val family = THREE_LINES
    override val difficulty = (0.2 + 0.07 * (cloth.lines.size - 4) + (if (cloth.lines.any { it.bow != 0.0 }) 0.15 else 0.0) + (if (cloth.lines.any { it.gap != null }) 0.15 else 0.0) + 0.2 * Look.of(cloth.flag()).thin).coerceIn(0.0, 1.0)
    override val answer = cloth.write(cloth.answer)
    override val bugAnswers = buildMap { cloth.trap { it is Cut.Bent }?.let { put(POINTS_DO, cloth.write(it)) }; cloth.trap { it is Cut.Torn }?.let { put(GAP_FINE, cloth.write(it)) } }
}

/** Does this list of words let in triangles, all of them, and nothing else? */
class WordTest(val words: Set<String>) : Problem {
    override val family = WORD_TEST
    override val difficulty = 0.5 + (if (verdict(words) == LETS_IN) 0.1 else 0.0) + if (CORNERS3 in words) 0.15 else 0.0
    override val answer = verdict(words)!!
    override val bugAnswers = listOf(NEEDS_LEVEL, NEEDS_MATCH, GAP_FINE).mapNotNull { b -> verdict(words, b)?.let { b to it } }.toMap()
}

// ---- All the ways to go: one to six sides, each straight or bent, home or not ----

data class Way(val bent: List<Boolean>, val home: Boolean) { val n get() = bent.size; val corners get() = if (home) n else n - 1
    val triangle get() = home && n == 3 && bent.none { it }
    fun obeys(w: String) = when (w) { CLOSED -> home; STRAIGHT -> bent.none { it }; THREE -> n == 3; CORNERS3 -> corners == 3; else -> true } }
/** 250 of them. One or two straight sides cannot come home. */
val WAYS: List<Way> = (1..6).flatMap { n -> (0 until (1 shl n)).flatMap { m -> val b = List(n) { m shr it and 1 == 1 }; listOf(Way(b, true), Way(b, false)) } }.filterNot { it.home && it.n < 3 && it.bent.none { b -> b } }
val WORDS = listOf(CLOSED, STRAIGHT, THREE, CORNERS3, MATCH, LEVEL)
const val WORKS = "works"; const val LETS_IN = "lets others in"; const val KEEPS_OUT = "keeps some out"

/** Every way drawn four times: with or without matching sides, with or without a level one. Null when a list fails both ways at once. */
fun verdict(words: Set<String>, bug: String = ""): String? { var lets = false; var keeps = false
    for (w in WAYS) for (match in listOf(true, false)) for (level in listOf(true, false)) {
        val obeys = words.all { if (it == MATCH) match else if (it == LEVEL) level else w.obeys(it) }
        val wanted = when (bug) { NEEDS_LEVEL -> w.triangle && level; NEEDS_MATCH -> w.triangle && match; GAP_FINE -> w.n == 3 && w.bent.none { it }; else -> w.triangle }
        if (obeys && !wanted) lets = true; if (wanted && !obeys) keeps = true }
    return if (lets && keeps) null else if (lets) LETS_IN else if (keeps) KEEPS_OUT else WORKS }
/** The shortest lists that let in every triangle and nothing else. */
val SHORTEST = listOf(setOf(CLOSED, STRAIGHT, THREE), setOf(CLOSED, STRAIGHT, CORNERS3), setOf(STRAIGHT, THREE, CORNERS3))
/** What still gets in and is no triangle. */
fun sneaks(words: Set<String>) = WAYS.filter { w -> !w.triangle && words.all { w.obeys(it) } }
/** For someone who is stuck: the one word to take away, or to give, on the way to a short list. */
fun nudge(words: Set<String>): Pair<String, Boolean>? = when { words in SHORTEST -> null; MATCH in words -> MATCH to false; LEVEL in words -> LEVEL to false; verdict(words) == WORKS -> words.first { verdict(words - it) == WORKS } to false; else -> listOf(STRAIGHT, CLOSED, THREE).first { it !in words } to true }
val WORD_TESTS: List<Set<String>> = (1 until (1 shl 6)).map { m -> WORDS.filterIndexed { i, _ -> m shr i and 1 == 1 }.toSet() }.filter { it.size in 2..4 && verdict(it) != null }

/** Draws a [way] as oddly as [words] allow, in one line that never crosses itself. About 200 across. */
fun Way.draw(words: Set<String>, rng: Random): Edge {
    val match = MATCH in words; val level = LEVEL in words
    if (n == 1 && home) return Edge(listOf(P.O), bend = mapOf(0 to 1.0))
    var out: Edge? = null
    for (k in 0 until 80) { val e = trial(match, k, rng); val turned = if (level) flatten(e) else { val c = e.middle; val t = rng.nextDouble(360.0); e.map { org.navgurukul.geometry.core.geo.spin(it, c, t) } }
        if (turned.clean()) { out = turned; break } }
    return (out ?: flatten(plain(match))).let { e -> val s = e.sized(200.0); val c = s.middle; s.map { it - c } } }
private fun Way.bends(size: Double) = bent.withIndex().filter { it.value }.associate { it.index to size }
private fun Way.trial(match: Boolean, k: Int, rng: Random): Edge { val b = bends(rng.nextDouble(0.16, 0.34)); val calm = k / 80.0
    if (triangle) return if (match) tri(60.0, 60.0) else { val a = rng.nextDouble(12.0, 60.0); tri(a, rng.nextDouble(12.0, 165.0 - a)) }
    if (home && n == 2) return Edge(listOf(P(-50, 0), P(50, 0)), bend = mapOf(0 to (if (bent[0]) 0.3 else 0.0), 1 to (if (bent[1]) 0.45 else 0.0)).filter { bent[it.key] })
    if (home) return Edge(if (match) (if (n == 4) listOf(P(0, 0), P(50, 0), P.polar(50.0, 62.0) + P(50, 0), P.polar(50.0, 62.0)) else List(n) { P.polar(50.0, 360.0 * it / n) }) else ring(n, if (n > 3 && k < 60) 1 else 0, true, rng).ps, bend = b)
    // An open path winds in, or goes up and down.
    val pts = arrayListOf(P.O); var dir = 0.0; val spiral = rng.nextBoolean(); var step = if (match) 60.0 else rng.nextDouble(60.0, 100.0)
    for (i in 0 until n) { pts += pts.last() + P.polar(step, dir); dir += (if (spiral) 1 else if (i % 2 == 0) 1 else -1) * (rng.nextDouble(70.0, 125.0) * (1 - 0.3 * calm)); if (!match) step *= if (spiral) 0.82 else rng.nextDouble(0.6, 1.4) }
    return Edge(pts, open = true, bend = b) }
private fun Way.plain(match: Boolean): Edge = if (home) Edge(List(n) { P.polar(50.0, 360.0 * it / n) }, bend = bends(0.12)) else Edge(List(n + 1) { P(30.0 * it, if (it % 2 == 0) 0.0 else 40.0) }, open = true, bend = bends(0.1))
/** Turned until a straight side lies level at the bottom, or as near the bottom as can be. */
private fun flatten(e: Edge): Edge { val n = e.ps.size; if (n < 2) return e; val c = e.middle
    return (0 until e.sides).flatMap { i -> val d = (e.ps[(i + 1) % n] - e.ps[i]).dir; listOf(-d, 180 - d).map { t -> val r = e.map { org.navgurukul.geometry.core.geo.spin(it, c, t) }; r to (r.ps[i].y - r.rail.pts.minOf { it.y }) + if (i in e.bend) 40 else 0 } }.minBy { it.second }.first }
/** The way of going that looks least like a triangle, among those a list of words lets in. */
fun oddest(words: Set<String>, rng: Random, but: Way? = null): Way { val s = sneaks(words); if (s.isEmpty()) return WAYS.first { it.triangle }
    fun odd(w: Way) = (if (w.home) 0 else 2) + (if (w.bent.any { it }) 2 else 0) + min(2, abs(w.n - 3)) + (if (w.bent.count { it } in 1 until w.n) 1 else 0)
    val pool = s.filter { it != but }.ifEmpty { s }; val top = pool.maxOf { odd(it) }; return pool.filter { odd(it) >= top - 1 }.random(rng) }

// ---- Making problems ----

object Makes {
    /** The first probe: six shapes, one for each way of being fooled. */
    fun probe() = listOf(tri(60.0, 60.0), tri(60.0, 60.0).let { e -> e.map { org.navgurukul.geometry.core.geo.spin(it, P.O, 37.0) } }, thinOnBase(), tri(45.0, 60.0), Edge(tri(60.0, 60.0).ps, soft = mapOf(0 to 22.0, 1 to 22.0, 2 to 22.0)), tri(60.0, 60.0).let { val (a, b, c) = it.ps; Edge(listOf(a, b, c, a + (c - a).unit * 28.0), open = true) })
    private fun thinOnBase() = tri(85.0, 85.0)

    private fun eye(rng: Random, want: Double) = Sight.fresh().next(rng, (want * 1.4).coerceIn(0.0, 1.0))
    private fun sound(rng: Random): Edge { val a = rng.nextDouble(36.0, 80.0); return tri(a, rng.nextDouble(max(36.0, 70 - a), min(84.0, 144 - a))) }

    fun isIt(rng: Random, want: Double): IsIt = nearest(want, 14) { val real = rng.nextInt(2, 5)
        IsIt((List(real) { i -> (if (i == 0 && rng.nextBoolean()) tri(60.0, 60.0) else sound(rng)).toss(eye(rng, want), rng, stretch = want > 0.25) } +
            List(6 - real) { sound(rng).spoil(Fault.entries.filter { it.weight <= want + 0.15 }.ifEmpty { listOf(Fault.EXTRA, Fault.GAP) }.random(rng), rng).toss(eye(rng, want), rng) }).shuffled(rng)) }
    /** One shape alone: true or not as asked. */
    fun one(rng: Random, fault: Fault?, look: Look) = (if (fault == null) sound(rng) else sound(rng).spoil(fault, rng)).toss(look, rng, stretch = fault == null)
    fun whatBroke(rng: Random, want: Double) = nearest(want, 6) { val f = (Fault.entries + null).random(rng); WhatBroke(one(rng, f, eye(rng, want))) }

    fun countName(rng: Random, want: Double): CountName = nearest(want, 16) { val byName = rng.nextInt(3) == 0
        when (rng.nextInt(6)) {
            0 -> CountName(ELL.sized(100.0).toss(eye(rng, want), rng), byName, "The floor of a room, from above.")
            1 -> CountName(ARROW.sized(100.0).toss(eye(rng, want), rng), false, "An arrow cut from card.")
            2 -> CountName(TEE.sized(100.0).toss(eye(rng, want), rng), byName, "The top of a T-shaped table, from above.")
            3 -> CountName(DART.sized(100.0).toss(eye(rng, want), rng), byName, "A paper plane, from above.")
            else -> { val n = if (byName) listOf(4, 5, 6, 8).random(rng) else rng.nextInt(3, 11); CountName(ring(n, if (n < 4) 0 else if (n < 6) rng.nextInt(2) else rng.nextInt(3), rng.nextInt(4) > 0, rng).toss(eye(rng, want), rng), byName) } } }

    private val LETTERS = listOf("PQRSTU", "ABCDEF", "KLMNOP", "DEFGHI")
    fun letterWalk(rng: Random, want: Double, look: Look? = null): LetterWalk = nearest(want, 6) { lettered(rng, if (want < 0.4) 4 else rng.nextInt(4, 7), rng.nextInt(2), look ?: eye(rng, want)) }
    /** Reading them like a page must not give a walk, and nor may the alphabet, or the task would test nothing. */
    fun lettered(rng: Random, n: Int, inward: Int, look: Look): LetterWalk { val abc = LETTERS.random(rng).take(n).toList()
        repeat(60) { val e = ring(n, inward, true, rng).toss(look, rng); repeat(12) { val p = LetterWalk(e, abc.shuffled(rng)); if (p.bugAnswers.isNotEmpty() && !p.walks(abc.joinToString(""))) return p } }
        val sq = Edge(listOf(P(0, 60), P(70, 64), P(80, 0), P(6, -4)).let { q -> if (n == 4) q else q.take(2) + List(n - 4) { P(96.0 + 6 * it, 40.0 - 14 * it) } + q.drop(2) }).sized(100.0); return LetterWalk(sq, abc.take(1) + abc.drop(2) + abc[1]) }

    fun drawToOrder(rng: Random, want: Double) = nearest(want, 8) { val w = Wish.entries.random(rng); DrawToOrder(rng.nextInt(if (w == Wish.ONE_IN) 4 else 3, 7), w) }
    fun threeLines(rng: Random, want: Double) = nearest(want, 2) { ThreeLines(Tailor.cloth(when { want < 0.3 -> 1; want < 0.42 -> 2; want < 0.72 -> 3; else -> 4 }, rng, eye(rng, want))) }
    fun wordTest(rng: Random, want: Double) = nearest(want, 3) { WordTest(WORD_TESTS.random(rng)) }

    private inline fun <T : Problem> nearest(want: Double, tries: Int, make: () -> T): T { var best = make(); repeat(tries - 1) { if (abs(best.difficulty - want) < 0.03) return best; val p = make(); if (abs(p.difficulty - want) < abs(best.difficulty - want)) best = p }; return best }

    /** Which families can be this hard. */
    private val SPAN = mapOf(IS_IT to 0.05..0.65, WHAT_BROKE to 0.35..0.5, COUNT_NAME to 0.1..0.85, LETTER_WALK to 0.35..0.65, DRAW_TO_ORDER to 0.2..0.7, THREE_LINES to 0.2..0.95, WORD_TEST to 0.5..0.75)
    fun any(rng: Random, difficulty: Double): Problem { val want = difficulty.coerceIn(0.0, 1.0); val near = SPAN.filter { (_, r) -> want in r.start - 0.07..r.endInclusive + 0.07 }.keys.ifEmpty { setOf(if (want < 0.5) IS_IT else THREE_LINES, COUNT_NAME) }
        return of(near.random(rng), rng, want) }
    fun of(family: String, rng: Random, want: Double): Problem = when (family) { IS_IT -> isIt(rng, want); WHAT_BROKE -> whatBroke(rng, want); COUNT_NAME -> countName(rng, want); LETTER_WALK -> letterWalk(rng, want); DRAW_TO_ORDER -> drawToOrder(rng, want); THREE_LINES -> threeLines(rng, want); else -> wordTest(rng, want) }
    /** Four shapes to sort: the [odd] ones, one that anybody would take, and a fake that sits just as neatly. They stay as they sit. */
    fun handful(rng: Random, odd: List<Edge>) = IsIt((odd + tri(rng.nextDouble(56.0, 64.0), rng.nextDouble(56.0, 64.0)) + tri(rng.nextDouble(50.0, 60.0), rng.nextDouble(64.0, 70.0)).spoil(if (rng.nextBoolean()) Fault.EXTRA else Fault.BENT, rng)).map { it.sized(100.0) }.shuffled(rng), posed = true)
    /** One no-nonsense triangle turned until its lowest side is far from level. */
    fun turned(rng: Random): Edge { val e = tri(rng.nextDouble(50.0, 70.0), rng.nextDouble(50.0, 64.0)); repeat(40) { val q = e.sit(Look(tilt = 1.0, noBase = 1.0, upsideDown = rng.nextDouble()), rng); if (lowestTilt(q.ps) > 14) return q }; return e.map { org.navgurukul.geometry.core.geo.spin(it, P.O, 20.0) } }
    fun thin(rng: Random, look: Look) = tri(rng.nextDouble(11.0, 16.0), rng.nextDouble(60.0, 150.0)).sit(look, rng)
    /** A problem that shows whether a wrong rule is still there. */
    fun revealing(bug: String, rng: Random, look: Look): Problem = when (bug) {
        NEEDS_LEVEL -> handful(rng, List(2) { turned(rng) })
        NEEDS_FAT -> handful(rng, List(2) { thin(rng, look) })
        NEEDS_MATCH -> handful(rng, List(2) { tri(rng.nextDouble(38.0, 52.0), rng.nextDouble(62.0, 78.0)).sit(look, rng) })
        POINTS_DO -> WhatBroke(sound(rng).spoil(if (rng.nextBoolean()) Fault.SOFT else Fault.BENT, rng).sit(look, rng))
        GAP_FINE -> WhatBroke(sound(rng).spoil(Fault.GAP, rng).sit(look, rng))
        REGULAR_ONLY -> CountName(ring(listOf(5, 6, 8).random(rng), 1, true, rng).sit(look, rng), true)
        SKIPS_INNER -> CountName(ring(rng.nextInt(5, 8), rng.nextInt(1, 3), true, rng).sit(look, rng), false)
        else -> lettered(rng, 5, 0, look) }
}

/** How far a figure must be turned, in the mind, before some side lies level under it. */
fun turnToLevel(ps: List<P>): Double { val anti = signedArea(ps) > 0; return ps.indices.minOf { i -> val a = ps[i]; val b = ps[(i + 1) % ps.size]; val d = (if (anti) b - a else a - b).dir; min(d, 360 - d) } }

// ---- Two paper triangles, one on the other ----

/** How long the shortest side of [ps] is. A side shorter than [SEEN] is hard to see on the sheet, so the words must point to it. */
fun shortest(ps: List<P>): Double = ps.indices.minOf { ps[it] far ps[(it + 1) % ps.size] }
const val SEEN = 13.0
/** Where the blue paper [b] lies at first, and how far it is turned: the part it shares with [a] is a triangle anybody can see. */
fun laidOn(a: List<P>, b: List<P>, rng: Random): Pair<P, Double> { repeat(300) { val turn = rng.nextDouble(-20.0, 20.0); val at = onSheet(b, P(rng.nextDouble(8.0, 44.0), rng.nextDouble(20.0, 60.0)), turn); val s = overlap(a, b.map { spin(it, P.O, turn) + at }); if (s.size == 3 && shortest(s) > 34) return at to turn }; return P(24, 40) to 0.0 }
/** Wherever it is pushed or turned, all of the blue paper [b] stays on the sheet. */
fun onSheet(b: List<P>, c: P, deg: Double): P { val t = b.map { spin(it, P.O, deg) }; return P(c.x.coerceIn(-146 - t.minOf { it.x }, 146 - t.maxOf { it.x }), c.y.coerceIn(-134 - t.minOf { it.y }, 158 - t.maxOf { it.y })) }
/** What the sheet says of the shared part. */
fun countOf(share: List<P>): String = if (share.isEmpty()) "They share nothing yet" else "The shared part has ${share.size} sides" + if (shortest(share) < SEEN) ", one very short" else ""

/** The part both cover. */
fun overlap(a: List<P>, b: List<P>): List<P> { var q = a; val c = if (signedArea(b) > 0) b else b.reversed(); for (i in c.indices) { q = cut(q, c[i], c[(i + 1) % c.size]).first; if (q.size < 3) return emptyList() }; return trueCorners(q, 0.004).let { if (it.size < 3 || area(it) < 1e-4 * perimeter(it).let { p -> p * p }) emptyList() else it } }

// ---- What someone's own triangles have in common ----

enum class Habit(val say: String, val wish: String) { LEVEL("Each one sits on a level side.", "Draw one with 'no level side'."), UP("Each one points up.", "Draw one that points 'down'."), EVEN("In each one, the sides are nearly the same length.", "Draw one with one 'very short' side."), FAT("Each one is broad. None is thin.", "Draw a 'thin' one."), OPEN("Only the edge: 'closed', 'straight', '3 sides'.", "Draw the 'thinnest' one you can.") }
fun has(h: Habit, ps: List<P>): Boolean { val s = ps.indices.map { ps[it] far ps[(it + 1) % ps.size] }; val c = corners(ps); return when (h) {
    Habit.LEVEL -> ps.indices.any { offLevel(ps[(it + 1) % ps.size] - ps[it]) <= 9 }
    Habit.UP -> { val hi = ps.maxOf { it.y }; val lo = ps.minOf { it.y }; val mid = ps.sortedBy { it.y }[1].y; mid < (hi + lo) / 2 }
    Habit.EVEN -> s.min() > 0.72 * s.max()
    Habit.FAT -> c.min() > 24
    Habit.OPEN -> c.min() > 14 } }
/** The first thing all of them share. */
fun habit(all: List<List<P>>) = listOf(Habit.LEVEL, Habit.FAT, Habit.EVEN, Habit.UP).firstOrNull { h -> all.all { has(h, it) } } ?: Habit.OPEN

// ---- "Every triangle…": one drawing is enough to prove that wrong ----

/**
 * What Ella says of every triangle, after looking at her own three. One drawing proves each of them wrong, but not [EDGE]: that is what the word means.
 * [broken]: said of a drawing that did it. [kept]: of one that did not. [shown]: of one that is laid down for somebody who thinks nobody can. [mine]: to remember the learner's own by.
 */
enum class Claim(val say: String, val broken: String, private val miss: String, val shown: String, val mine: String, val bug: String?) {
    UP("Every triangle points up.", "Yours points 'down'. So 'every' was wrong!", "Yours points up too. Put one corner alone at the 'bottom'.", "Look: this one points 'down', and it is a triangle.", "Your triangle pointed down.", NEEDS_LEVEL),
    LEVEL("Every triangle has a level side.", "Yours has 'no' level side. So 'every' was wrong!", "One side of yours lies 'level', or nearly. Tilt them all.", "Look: 'no' side of this one is level, and it is a triangle.", "Your triangle had no level side.", NEEDS_LEVEL),
    EVEN("In every triangle the sides are nearly the same length.", "Yours has one 'short' side. So 'every' was wrong!", "Its sides are still nearly alike. Make one 'very short'.", "Look: one side here is 'short', and it is a triangle.", "Your triangle had one short side.", NEEDS_MATCH),
    FAT("No triangle is thin.", "Yours is 'thin'. So she was wrong!", "", "Look: this one is 'thin', and it is a triangle.", "Your triangle was thin.", NEEDS_FAT),
    EDGE("Every triangle is closed, with 3 straight sides.", "", "Yours is closed too, with 3 straight sides. Can 'anyone' break this?", "", "", null);
    /** True of this triangle, so it proves nothing. Fingers shake, so a side is level only within 5 degrees. */
    fun holds(ps: List<P>) = when (this) { UP -> !DrawToOrder.keeps(Wish.POINT_DOWN, ps); LEVEL -> !DrawToOrder.keeps(Wish.NO_LEVEL, ps); FAT -> has(Habit.FAT, ps); EVEN -> has(Habit.EVEN, ps); EDGE -> true }
    fun kept(ps: List<P>) = if (this == FAT) "Its sharpest corner is ${whole(corners(ps)).min()}°. Go much 'thinner'." else miss
    companion object {
        /** The next thing she can say: true of every flag on the string, so that she never says what is already proved wrong. */
        fun next(flags: List<List<P>>) = entries.first { c -> flags.all { c.holds(it) } }
        /** Three flags as a book would draw them. Everything she is going to say is true of these. */
        fun hers(rng: Random) = List(3) { tri(rng.nextDouble(52.0, 64.0), rng.nextDouble(52.0, 64.0)).ps }
        /** One that proves [c] wrong. */
        fun breaker(c: Claim, rng: Random): Edge = when (c) { UP -> tri(rng.nextDouble(54.0, 62.0), rng.nextDouble(56.0, 64.0)).let { e -> e.map { org.navgurukul.geometry.core.geo.spin(it, P.O, 180.0) } }
            LEVEL -> tri(rng.nextDouble(54.0, 62.0), rng.nextDouble(56.0, 64.0)).let { e -> e.map { org.navgurukul.geometry.core.geo.spin(it, P.O, 26.0) } }; FAT -> tri(14.0, rng.nextDouble(60.0, 90.0)); EVEN -> tri(78.0, 76.0); EDGE -> tri(60.0, 60.0) }
    }
}
/** Can one triangle prove her wrong, or can nobody? */
class Break(val claim: Claim) : Problem {
    override val family = if (claim == Claim.EDGE) WORD_TEST else DRAW_TO_ORDER
    override val difficulty = if (claim == Claim.EDGE) 0.5 else 0.35
    override val answer = if (claim == Claim.EDGE) NOBODY else BREAKS
    override val bugAnswers = claim.bug?.let { mapOf(it to NOBODY) } ?: emptyMap()
    fun said(ps: List<P>) = if (claim.holds(ps)) KEEPS else BREAKS
    companion object { const val NOBODY = "nobody can"; const val BREAKS = "a triangle that breaks it"; const val KEEPS = "a triangle that keeps it" }
}

/** Four words that let in every triangle and nothing else, though one of them is spare. Which can never be the spare one? */
class MustStay : Problem { override val family = WORD_TEST; override val difficulty = 0.65; override val answer = FULL.single { verdict(FULL - it) != WORKS }; override val bugAnswers = emptyMap<String, String>()
    companion object { val FULL = setOf(CLOSED, STRAIGHT, THREE, CORNERS3) } }

/** The word as it begins a sentence. */
internal fun cap(w: String) = w.replaceFirstChar { it.uppercase() }

/** Corner sizes in whole degrees that still add up as the true ones do: those with the most left over are rounded up. So sticks of 2, 90 and 91 close at 1, 60 and 119, never at 1, 59 and 119. */
fun whole(corners: List<Double>): List<Int> { val low = corners.map { kotlin.math.floor(it + 1e-9).toInt() }; val short = Math.round(corners.sum()).toInt() - low.sum(); val up = corners.indices.sortedByDescending { corners[it] - low[it] }.take(short).toSet(); return low.mapIndexed { i, v -> if (i in up) v + 1 else v } }
/** The same, from the smallest up, ready to read. */
internal fun degrees(ps: List<P>) = whole(corners(ps)).sorted().joinToString(", ") { "$it°" }
