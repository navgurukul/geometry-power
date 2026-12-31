package org.navgurukul.geometry.g24

import org.navgurukul.geometry.core.geo.P
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan
import kotlin.random.Random

// Numbers, the learner's own sums, the lifts and the water boards. No Compose here.

/** The wrong rules this topic can find. Permanent ids. */
internal object Bug { const val BIGGER = "bigger-share"; const val HALF = "half-lift"; const val SHARE = "lean-is-share"; const val TIMES = "always-times"
    const val SWAP = "sides-swapped"; const val ADD = "add-same"; const val HIGHER = "higher-steeper"; const val EYE = "eye-forgotten"
    val ALL = listOf(BIGGER, HALF, SHARE, TIMES, SWAP, ADD, HIGHER, EYE) }

internal fun sinD(a: Double) = sin(a * PI / 180)
internal fun cosD(a: Double) = cos(a * PI / 180)
internal fun tanD(a: Double) = tan(a * PI / 180)
internal fun asinD(x: Double) = asin(x.coerceIn(-1.0, 1.0)) * 180 / PI
internal fun acosD(x: Double) = acos(x.coerceIn(-1.0, 1.0)) * 180 / PI
internal fun atanD(x: Double) = atan(x) * 180 / PI

/** At most [places] places, no empty ones: 12, 8.7, 0.57. */
internal fun dec(x: Double, places: Int): String { val m = 10.0.pow(places); val v = Math.round(abs(x) * m); val whole = v / m.toLong(); val rest = (v % m.toLong()).toString().padStart(places, '0').trimEnd('0')
    return (if (x < 0 && v > 0) "−" else "") + whole + if (places == 0 || rest.isEmpty()) "" else ".$rest" }
/** A length as we write it: two places when it is small, else one. */
internal fun len(x: Double) = dec(x, if (abs(x) < 3) 2 else 1)
/** A sine, cosine or tangent as we write it. */
internal fun share(x: Double) = dec(x, 2)
/** The number as [share] writes it. */
internal fun two(x: Double) = Math.round(x * 100) / 100.0

/** "a" or "an" before a number read aloud: an 8 m ladder, an 11 m pole, an 18.5 m palm. */
internal fun an(x: Double) = floor(x).toInt().let { if (it == 8 || it == 11 || it == 18 || it in 80..89) "an" else "a" }
internal fun an(n: Int) = an(n.toDouble())

/** The three sides, as someone standing at a corner calls them. */
internal enum class Role(val word: String) { OPP("opposite"), ADJ("adjacent"), HYP("hypotenuse")
    ;
    /** What the same side is called from the other sharp corner. */
    val other get() = when (this) { OPP -> ADJ; ADJ -> OPP; HYP -> HYP }
    /** Its length in a triangle whose longest side is [hyp]. */
    fun of(hyp: Double, a: Double) = when (this) { OPP -> hyp * sinD(a); ADJ -> hyp * cosD(a); HYP -> hyp } }
internal enum class Trig(val short: String, val word: String, val top: Role, val low: Role) {
    SIN("sin", "sine", Role.OPP, Role.HYP), COS("cos", "cosine", Role.ADJ, Role.HYP), TAN("tan", "tangent", Role.OPP, Role.ADJ);
    fun of(a: Double) = when (this) { SIN -> sinD(a); COS -> cosD(a); TAN -> tanD(a) }
    fun back(x: Double) = when (this) { SIN -> asinD(x); COS -> acosD(x); TAN -> atanD(x) }
    companion object { /** The name of [top] over [low], or null when none of the three is that. */ fun named(top: Role, low: Role) = entries.firstOrNull { it.top == top && it.low == low }
        /** The one that ties these two sides together, whichever is on top. */ fun joining(a: Role, b: Role) = entries.first { setOf(it.top, it.low) == setOf(a, b) } } }

// ------------------------------------------------------------------------------------------------ a sum, written by the learner

/** A line such as 6÷sin30 or 12×tan40+1.5, kept as plain text and worked out with × and ÷ first. */
internal object Sum {
    private val PIECE = Regex("(sin|cos|tan)(\\d+)|\\d+\\.?\\d*|\\.\\d+|[×÷+−]")
    private const val OPS = "×÷+−"
    fun pieces(text: String): List<String> = PIECE.findAll(text).map { it.value }.toList()
    /** Its value, or null while it is not yet a whole sum. */
    fun value(text: String): Double? { val ps = pieces(text); if (ps.isEmpty() || ps.joinToString("") != text) return null
        val terms = ArrayList<Double>(); var sign = 1.0; var now: Double? = null; var op = ' '
        for (p in ps) { if (p in OPS) { if (now == null || op != ' ') return null; if (p == "+" || p == "−") { terms += sign * now; now = null; sign = if (p == "+") 1.0 else -1.0 } else op = p[0] }
            else { val v = number(p) ?: return null
                if (now == null) now = v else if (op == '×') now *= v else if (op == '÷') { if (abs(v) < 1e-12) return null; now /= v } else if (p[0].isLetter()) now *= v /* 6 sin 30° is 6 × sin 30° */ else return null
                op = ' ' } }
        if (now == null || op != ' ') return null; terms += sign * now; return terms.sum().takeIf { it.isFinite() } }
    private fun number(p: String): Double? = if (p[0].isLetter()) { val a = p.drop(3).toDouble(); when (p.take(3)) { "sin" -> sinD(a); "cos" -> cosD(a); else -> if (a == 90.0) null else tanD(a) } } else if (p == ".") null else p.toDoubleOrNull()
    /** The line after one more key; keys that make no sense there change nothing. */
    fun add(text: String, key: String, most: Int = 22): String { if (key == "del") return back(text); val last = pieces(text).lastOrNull(); val next = when {
            key in OPS -> if (last == null) text else if (last in OPS) text.dropLast(1) + key else text + key
            key == "." -> if (last == null || last in OPS) text + "0." else if (last[0].isLetter() || '.' in last) text else "$text."
            key[0].isLetter() -> if (last != null && last[0].isLetter()) text else text + key // 6 sin 30° needs no ×
            else -> if (last != null && last[0].isLetter()) text else if (last == "0") text.dropLast(1) + key else text + key }
        return if (pieces(next).sumOf { if (it[0].isLetter()) 4 else it.length } <= most) next else text }
    private fun back(text: String): String { val last = pieces(text).lastOrNull() ?: return ""; return if (last[0].isLetter()) text.dropLast(last.length) else text.dropLast(1) }
    /** As it is shown: 6 ÷ sin 30°. */
    fun show(text: String) = pieces(text).joinToString(" ") { if (it[0].isLetter()) "${it.take(3)} ${it.drop(3)}°" else it }
    /** What is worked out so far, as a number to go on from: 15.8−1.5 becomes 14.3. Null while there is nothing to work out. */
    fun kept(text: String): String? = if (!works(text)) null else value(text)?.takeIf { it >= 0.0005 && it < 1e6 }?.let { dec(it, 3) }
    /** True when there is something to work out, not just a number. */
    fun works(text: String) = pieces(text).let { it.size > 1 || it.firstOrNull()?.get(0)?.isLetter() == true }
}

// ------------------------------------------------------------------------------------------------ nine lifts, and Aryabhata's twenty-four

internal object Lifts {
    /** How high a 10 m pole reaches after each lift of 10°, to a tenth of a metre. */
    val HIGH = DoubleArray(10) { Math.round(100 * sinD(it * 10.0)) / 10.0 }
    /** What each lift adds. They add up to the whole pole. */
    val GAIN = DoubleArray(9) { Math.round((HIGH[it + 1] - HIGH[it]) * 10) / 10.0 }
    /** Aryabhata's own list from the year 499: what each 3¾° adds, for a line of 3438. */
    val OLD = intArrayOf(225, 224, 222, 219, 215, 210, 205, 199, 191, 183, 174, 164, 154, 143, 131, 119, 106, 93, 79, 65, 51, 37, 22, 7)
    const val LINE = 3438
    /** How many of his lifts bring the tip half way up. */
    val HALFWAY: Int get() { var sum = 0; for ((i, g) in OLD.withIndex()) { sum += g; if (sum * 2 >= LINE) return i + 1 }; return OLD.size }
}

// ------------------------------------------------------------------------------------------------ the game: bring the spring down

/** A rock between two distances along, its top [top] metres below the spring. */
internal data class Rock(val from: Double, val to: Double, val top: Double)
/** A pot [along] and [down] from the spring; [pipes] in their fixed order; [cards] to put on them. [plan] is a way that works. With [laid], the first pipe already lies at that lean and the last is the learner's to choose. */
internal data class Board(val level: Int, val pipes: List<Int>, val cards: List<Int>, val along: Double, val down: Double, val rock: Rock?, val plan: List<Int>, val length: Int = 0, val laid: Int = 0) {
    val pot get() = P(along, down)
    /** One pipe, and its length is the learner's to choose as well. */
    val single get() = level == 1
    val partners get() = plan.map { 90 - it }
}
internal object Water {
    const val NEAR = 0.4
    /** Every joint of the pipes from the spring at 0, 0: x is along, y is DOWN. */
    fun run(pipes: List<Int>, leans: List<Double>): List<P> { val out = ArrayList<P>(); var at = P.O; out += at; for (i in leans.indices) { at += P(pipes[i] * cosD(leans[i]), pipes[i] * sinD(leans[i])); out += at }; return out }
    /** Where the pipes first meet the rock, or null. The rock stands on the valley floor, so only its top can be cleared. */
    fun hits(run: List<P>, rock: Rock?): P? { if (rock == null) return null
        for (i in 0 until run.size - 1) { val a = run[i]; val b = run[i + 1]; if (b.x <= rock.from || a.x >= rock.to) continue
            fun at(x: Double) = P(x, a.y + (b.y - a.y) * (x - a.x) / (b.x - a.x).coerceAtLeast(1e-9))
            val x0 = maxOf(a.x, rock.from); val x1 = minOf(b.x, rock.to); if (at(x0).y >= rock.top) return at(x0); if (at(x1).y >= rock.top) return P(a.x + (b.x - a.x) * (rock.top - a.y) / (b.y - a.y), rock.top) }
        return null }
    fun lands(run: List<P>, b: Board) = run.last() far b.pot <= NEAR
    fun works(pipes: List<Int>, leans: List<Double>, b: Board): Boolean { val r = run(pipes, leans); return hits(r, b.rock) == null && lands(r, b) }
    /** Every way to put the cards on the pipes. For a single pipe, every length with every card. */
    fun plans(b: Board): List<Pair<List<Int>, List<Int>>> = if (b.single) b.pipes.flatMap { l -> b.cards.map { listOf(l) to listOf(it) } } else orders(b.cards, b.pipes.size).map { b.pipes to it }
    fun orders(cards: List<Int>, n: Int): List<List<Int>> = if (n == 0) listOf(emptyList()) else cards.flatMap { c -> orders(cards - c, n - 1).map { listOf(c) + it } }

    /** A board for [level] 1 to 5. Tries at most 500, then takes a checked one. */
    fun board(level: Int, rng: Random): Board { repeat(500) { attempt(level, rng)?.let { return it } }; return SPARE.getValue(level) }
    private val TENS = (1..8).map { it * 10 }
    private fun attempt(level: Int, rng: Random): Board? {
        if (level == 5) { val first = listOf(5, 10, 20).random(rng); val laid = (2..6).random(rng) * 10; val a = listOf(20, 25, 30, 35, 40, 50, 55, 60, 65).random(rng); val l = (6..16).random(rng); if (abs(a - laid) < 10) return null
            val end = run(listOf(first, l), listOf(laid.toDouble(), a.toDouble())).last(); if (end.y > 24 || end.x > 24) return null; return Board(5, listOf(first), emptyList(), tenth(end.x), tenth(end.y), null, listOf(a), l, laid) }
        val pipes = when (level) { 1 -> listOf(5, 10, 20); 2 -> listOf(listOf(10, 20), listOf(20, 10), listOf(5, 10), listOf(10, 5), listOf(20, 5)).random(rng); 3 -> listOf(10, 10); else -> listOf(listOf(10, 10, 5), listOf(10, 5, 10), listOf(5, 10, 10), listOf(10, 10, 10), listOf(20, 10, 5)).random(rng) }
        val n = if (level == 1) 1 else pipes.size; val plan = TENS.shuffled(rng).take(n); val want = if (level <= 3) 4 else 6
        val cards = LinkedHashSet(plan); for (c in plan) if (cards.size < want) cards += 90 - c; for (c in TENS.shuffled(rng)) if (cards.size < want) cards += c
        val length = if (level == 1) pipes.random(rng) else 0; val laid = if (level == 1) listOf(length) else pipes; val r = run(laid, plan.map { it.toDouble() }); val end = r.last()
        if (abs(end.x - end.y) < 2 || end.x > 27 || end.y > 27 || end.x < 1.5 || end.y < 1.5) return null
        val rock = if (level < 3) null else { val edge = floor(r[1].x * 2) / 2; if (edge < 3 || edge > end.x - 0.5) return null; val y = r[1].y * edge / r[1].x; val top = kotlin.math.ceil((y + 0.35) * 2) / 2; if (top > end.y + 2) return null; Rock(edge - listOf(2.0, 3.0).random(rng), edge, top) }
        val b = Board(level, pipes, cards.sorted(), tidy(end.x), tidy(end.y), rock, plan, length); if (!works(laid, plan.map { it.toDouble() }, b)) return null
        // No other plan may come within a metre and clear the rock, or a true answer would be called wrong, or a guess would do.
        if (plans(b).any { (l, a) -> (l != laid || a != plan) && run(l, a.map { it.toDouble() }).let { x -> hits(x, rock) == null && x.last() far b.pot <= 1.0 } }) return null
        // On level 3 the order must matter: the same two leans the other way round hit the rock.
        if (level == 3 && hits(run(pipes, plan.reversed().map { it.toDouble() }), rock) == null) return null
        return b }
    private fun tenth(x: Double) = Math.round(x * 10) / 10.0
    /** A whole number of metres when that is near enough, else to a tenth. */
    private fun tidy(x: Double) = x.roundToInt().toDouble().let { if (abs(it - x) <= 0.12) it else tenth(x) }
    val SPARE = mapOf(
        1 to Board(1, listOf(5, 10, 20), listOf(20, 30, 60, 70), 8.7, 5.0, null, listOf(30), 10),
        2 to Board(2, listOf(10, 20), listOf(20, 30, 60, 70), 26.7, 13.4, null, listOf(20, 30)),
        3 to Board(3, listOf(10, 10), listOf(30, 40, 60, 70), 12.1, 14.4, Rock(5.5, 8.5, 5.5), listOf(30, 70)),
        4 to Board(4, listOf(10, 10, 5), listOf(10, 20, 30, 40, 50, 80), 15.0, 19.0, Rock(3.0, 6.0, 6.0), listOf(40, 50, 80)),
        5 to Board(5, listOf(10), emptyList(), 16.3, 11.4, null, listOf(30), 10, 40))
    /** How far the end is from the pot: metres too low (above 0) and too far along (above 0). */
    fun miss(run: List<P>, b: Board) = run.last() - b.pot
}
internal fun far(a: P, b: P) = hypot(a.x - b.x, a.y - b.y)
