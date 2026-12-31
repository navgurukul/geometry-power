package org.navgurukul.geometry.g27

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Form
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Problem
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt
import kotlin.random.Random

/** What a question is about. Lengths are in cm, directions in degrees round the centre. */
internal sealed interface Task {
    /** A thread [c] long, crossed by a line. [centre]: the line is marked as coming from the centre. [square]: it is marked square-on. [through]: the thread itself goes through the centre. [cut]: where it really crosses, as a share of the thread. */
    data class Halves(val c: Int, val r: Double, val centre: Boolean, val square: Boolean, val through: Boolean, val cut: Double) : Task
    /** Threads on one plate. Each lies with its knot in direction [degs]. */
    data class Nearer(val r: Int, val cs: List<Int>, val degs: List<Double>, val drawn: Boolean) : Task
    /** Two equal threads, on one plate or ([wide]) the second on a wider plate. [askLong]: the distance is told twice and a length is wanted. */
    data class Same(val c: Int, val d: Int, val apart: Double, val askLong: Boolean, val wide: Double?) : Task { val r get() = sqrt(d * d + c * c / 4.0) }
    /** Two pieces of rim: a short one A and a long one B. [stick]: an 8 cm stick lies across each. */
    data class Pieces(val ra: Double, val a: Double, val rb: Double, val b: Double, val stick: Boolean) : Task
    /** Where is the centre? A piece of rim, or three dots. [r] is in dp. */
    data class Pin(val r: Double, val from: Double, val by: Double, val dots: List<Double>?) : Task
    /** Dots, as points of a plane about 2 across. [told]: no picture, only words. */
    data class Many(val dots: List<P>, val told: Boolean) : Task
    enum class Ask { WIDTH, THREAD, OUT, GAP }
    /** Half a thread [a], its distance [d] from the centre and the radius [r], all whole. */
    data class Full(val a: Int, val d: Int, val r: Int, val ask: Ask, val thing: String, val drawn: Boolean) : Task
    /** Half a thread [a] and the gap [h] over its knot. */
    data class Gap(val a: Int, val h: Int, val ask: Ask, val thing: String, val drawn: Boolean) : Task { val w get() = a * a / h + h }
    /** Something asked inside a scene. */
    data object Scene : Task
}

/** One question. [truth] is there when the answer is a number that is typed; [rule] is how it comes out, in signs. */
internal class Q(override val family: String, override val difficulty: Double, override val answer: String, override val bugAnswers: Map<String, String>, val task: Task, val say: String,
    val truth: Double? = null, val unit: String = "", val rule: String = "", val hints: List<String> = emptyList(), val stage: Int = 2, private val bugs: Map<String, Double> = emptyMap(), private val loose: Boolean = false) : Problem {
    /** How far off a typed number may be: half a unit or 1.5 in a hundred where it had to be worked out, nothing where it only had to be seen. */
    val room get() = if (loose) max(0.015 * (truth ?: 0.0), 0.5) else 0.05
    fun right(said: Double) = truth != null && abs(said - truth) <= room + 1e-9
    /** The answer in the one form that right and wrong answers are kept in. */
    fun given(said: Double): String = if (right(said)) answer else bugs.entries.filter { abs(said - it.value) <= max(0.012 * it.value, 0.051) }.minByOrNull { abs(said - it.value) }?.let { bugAnswers[it.key] } ?: nice(said)
    fun bug(given: String) = bugAnswers.entries.firstOrNull { it.value == given && given != answer }?.key
}

/** Makes questions. Every answer, and what each wrong rule would say, is worked out here. */
internal object Make {
    const val HALVES = "halves"; const val NEARER = "nearer"; const val SAME = "same-thread"; const val PLATE = "same-plate"; const val PIN = "pin-it"; const val MANY = "how-many"; const val FULL = "full-size"; const val GAP = "from-gap"
    val ALL = listOf(HALVES, NEARER, SAME, PLATE, PIN, MANY, FULL, GAP)
    /** The one word for "that does not follow". */
    const val OPEN = "can't tell"
    const val ONE_PLATE = "one plate"; const val A_WIDER = "A wider"; const val B_WIDER = "B wider"; const val NONE = "none"; const val ONE = "one"; const val ENDLESS = "endless"
    const val STICK = 8.0
    /** Half thread, distance from the centre, radius. */
    val TRIPLES = listOf(Triple(3, 4, 5), Triple(4, 3, 5), Triple(6, 8, 10), Triple(8, 6, 10), Triple(5, 12, 13), Triple(12, 5, 13), Triple(8, 15, 17), Triple(15, 8, 17), Triple(12, 16, 20), Triple(16, 12, 20), Triple(7, 24, 25), Triple(24, 7, 25), Triple(9, 12, 15), Triple(12, 9, 15), Triple(10, 24, 26), Triple(24, 10, 26))
    /** Half a thread and the gap over its knot, with a whole width from 10 to 70 and a rim that rises enough to be seen. */
    val GAPS = (3..30).flatMap { a -> (1 until a).filter { h -> a * a % h == 0 && a * a / h + h in 10..70 && h >= 0.15 * a }.map { a to it } }

    /** What can be typed for a wrong rule and would pass is no sign of that rule, so it is left out. */
    private fun num(family: String, d: Double, truth: Double, bugs: Map<String, Double>, words: Map<String, String>, task: Task, say: String, rule: String, hints: List<String>, stage: Int, loose: Boolean): Q {
        val bare = Q(family, d, nice(truth), emptyMap(), task, say, truth, "cm", loose = loose); val keep = bugs.filterValues { !bare.right(it) && it > 0 }
        return Q(family, d.coerceIn(0.0, 1.0), nice(truth), keep.mapValues { nice(it.value) } + words, task, say, truth, "cm", rule, hints, stage, keep, loose) }

    fun near(rng: Random, want: Double, world: World): Q = ALL.flatMap { f -> List(4) { one(rng, f, world, want) } }.shuffled(rng).sortedBy { abs(it.difficulty - want) }.take(5).random(rng)
    /** A question of one family, as near to [want] as a few tries give. [bug]: one that this wrong rule would get wrong. */
    fun of(rng: Random, family: String, world: World, want: Double = 0.4, bug: String? = null): Q { val all = generateSequence { one(rng, family, world, want) }.take(60).filter { bug == null || it.bugAnswers[bug].let { b -> b != null && b != it.answer } }.take(4).toList(); return all.minByOrNull { abs(it.difficulty - want) } ?: one(rng, family, world, want) }

    private val LOOK = listOf("Find the 'middle' of the thread.", "'Push' it in your mind. Which way does its knot go?", "Now do the same from 'another side'.")
    private val MARKS = listOf("What do the 'marks' promise, and what do they not?", "Which places are 'equally far' from both ends of the thread?", "One line is not enough. Where could 'another' start?")
    private val SPOKES = listOf("Draw a 'spoke' from the centre to the thread's 'end'.", "Which side of that triangle is only 'half' of something?", "Which side faces the 'square' corner?")

    fun one(rng: Random, family: String, world: World, want: Double = 0.5): Q { fun coin(p: Double) = rng.nextDouble() < p
        val hard = want.coerceIn(0.1, 0.9)
        return when (family) { HALVES -> halves(rng); NEARER -> nearer(rng, coin(hard), hard); SAME -> same(rng, coin(hard), coin(hard * 0.6)); PLATE -> pieces(rng, coin(1.1 - hard)); PIN -> pin(rng, coin(hard), coin(hard)); MANY -> many(rng, coin(hard)); FULL -> full(rng, world, hard); else -> gap(rng, world, hard) } }

    private fun halves(rng: Random): Q { val c = 2 * rng.nextInt(3, 13); val way = rng.nextInt(8); val through = way == 7; val centre = way >= 2; val square = way < 2 || way in 4..6; val both = centre && square // half of them can be told, so "can't tell" is no safe bet
        val r = if (through) c / 2.0 else c / 2.0 / rng.nextDouble(0.62, 0.93); val d = Rim.out(r, c.toDouble())
        // Where it crosses. A line from the centre that is not square-on, or a square-on one that is not from the centre, really misses the middle by a fifth of the half or more.
        val cut = if (both || through) 0.5 else { val most = if (centre) minOf(0.36, d * 1.6 / c) else 0.34; val off = rng.nextDouble(0.14, max(0.16, most)); if (rng.nextBoolean()) 0.5 + off else 0.5 - off }
        val told = both || through; val half = c / 2; val bugs = if (told) emptyMap() else if (centre) mapOf(Bug.ANY to "$half") else mapOf(Bug.SQUARE to "$half")
        val say = if (through) "This '$c cm' thread runs through the 'centre' O. How long must 'AO' be?" else if (both) "The line comes from the 'centre' O and is 'square-on' to a '$c cm' thread. How long must 'AP' be?" else if (centre) "The line comes from the 'centre' O and crosses a '$c cm' thread. How long must 'AP' be?" else "The line is 'square-on' to a '$c cm' thread. How long must 'AP' be?"
        val d0 = 0.10 + (if (centre != square && !through) 0.20 else 0.0) + (if (through) 0.10 else 0.0); val task = Task.Halves(c, r, centre, square && !through, through, cut)
        return if (told) Q(HALVES, d0, "$half", mapOf(), task, say, half.toDouble(), "cm", "$c ÷ 2 = $half", MARKS.take(2) + "Is anything here a 'radius'?") else Q(HALVES, d0, OPEN, bugs, task, say, null, "cm", "", MARKS.take(2) + "Could the line cross somewhere 'else' and still fit the marks?", bugs = bugs.mapValues { half.toDouble() }) }

    private fun nearer(rng: Random, told: Boolean, hard: Double): Q { val n = if (hard < 0.25) 2 else rng.nextInt(2, 5); val r = rng.nextInt(8, 21); val cs = ArrayList<Int>(); var tries = 0
        while (cs.size < n) { val c = rng.nextInt(4, 2 * r); if (cs.all { abs(it - c) >= max(3, r / 4) || tries > 60 && it != c }) cs += c; tries++ }
        // Knots all round, each thread at its own slant, none lying along another.
        val from = rng.nextDouble() * 360; val degs = List(n) { from + it * 360.0 / n + rng.nextDouble(-22.0, 22.0) }; val best = cs.max()
        return Q(NEARER, 0.10 + 0.10 * (n - 2) + (if (told) 0.15 else 0.0), "$best", mapOf(Bug.FAR to "${cs.min()}"), Task.Nearer(r, cs, degs, !told), if (told) "Threads of ${listed(cs.map { "'$it cm'" })} lie straight across one plate. Which passes 'nearest' the centre?" else "Which thread passes 'nearest' the centre of this plate? Tap it.",
            unit = "cm", rule = "$best cm: ${nice(Rim.out(r.toDouble(), best.toDouble()))} cm out", hints = listOf("What happens to a thread as you push it 'outwards'?", "Where does the 'longest' thread of all lie?")) }
    fun listed(ws: List<String>) = if (ws.size < 2) ws.joinToString() else ws.dropLast(1).joinToString(", ") + " and " + ws.last()

    private fun same(rng: Random, askLong: Boolean, two: Boolean): Q { val d = rng.nextInt(2, 13); val c = 2 * rng.nextInt(3, 13); val apart = rng.nextDouble(20.0, 160.0); val hints = listOf("Turn the plate until one thread lies where the other was.", "What do the ends of both threads have in common?")
        if (two) { val t = Task.Same(c, d, apart, false, rng.nextDouble(1.3, 1.6)); return Q(SAME, 0.20 + 0.20, "wider", emptyMap(), t, "Equal threads of '$c cm' on two plates. On which plate is the thread 'farther' from the centre?", unit = "cm", rule = "${nice(t.r)}: $d cm out · ${nice(t.r * t.wide!!)}: ${nice(Rim.out(t.r * t.wide, c.toDouble()))} cm out", hints = listOf("On which plate is the rim nearly straight along this thread?", "Think of the same thread on a very small plate.")) }
        val truth = (if (askLong) c else d).toDouble(); val say = if (askLong) "Two threads pass '$d cm' from the centre, and one is '$c cm' long. How long is the 'other'?" else "Two threads are '$c cm' long, and one passes '$d cm' from the centre. How far from the centre is the 'other'?"
        return num(SAME, 0.20 + if (askLong) 0.15 else 0.0, truth, emptyMap(), mapOf(Bug.PARALLEL to OPEN), Task.Same(c, d, apart, askLong, null), say, if (askLong) "equally far, equally long: $c" else "equally long, equally far: $d", hints, 2, false) }

    private fun pieces(rng: Random, stick: Boolean): Q { val a = rng.nextDouble(50.0, 58.0); val b = rng.nextDouble(90.0, 160.0); val one = rng.nextInt(20, 35) / 2.0; val two = (if (one * 1.3 <= 17) one * 1.3 else one / 1.3).coerceIn(10.0, 17.0); val same = rng.nextDouble() < 0.55; val ra = one; val rb = if (same) one else two
        val answer = if (same) ONE_PLATE else if (ra > rb) A_WIDER else B_WIDER
        return Q(PLATE, 0.20 + if (stick) 0.0 else 0.15, answer, mapOf(Bug.FLAT to A_WIDER), Task.Pieces(ra, a, rb, b, stick), if (stick) "An '8 cm' stick lies across each piece. Are A and B from 'one' plate?" else "Two pieces of rim. Are A and B from 'one' plate?", hints = listOf("Look at only as 'much' of B as there is of A.", "A 'wider' plate rises 'less' over the same stick."), rule = if (stick) "A ${tenths(ra)} · B ${tenths(rb)}" else "A ${nice(2 * ra)} cm wide · B ${nice(2 * rb)} cm wide", stage = 1) }
    /** How far a rim rises over the 8 cm stick, in millimetres. */
    fun rise(r: Double) = Math.round(Rim.gap(r, STICK) * 10).toInt()
    private fun tenths(r: Double) = "${nice(2 * r)} cm: ${rise(r)} mm"

    private fun pin(rng: Random, dots: Boolean, short: Boolean): Q { val r = rng.nextDouble(80.0, 122.0); val from = rng.nextDouble() * 360; val by = if (short) rng.nextDouble(98.0, 111.0) else rng.nextDouble(114.0, 131.0) // any more, and the middle of its longest thread would lie too near the centre to tell them apart
        var ds: List<Double>? = null; if (dots) { val fair = { t: List<Double> -> fairDots(r, t) }; ds = generateSequence { List(3) { rng.nextDouble() * 360 } }.take(400).firstOrNull(fair) ?: listOf(10.0, 95.0, 215.0) }
        return Q(PIN, 0.30 + (if (dots) 0.15 else 0.0) + (if (!dots && short) 0.10 else 0.0), "centre", mapOf(Bug.ACROSS to "middle of the longest thread"), Task.Pin(r, from, by, ds), if (dots) "One circle passes through these 'three' dots. Tap the place of its 'centre'." else "This is a piece of a plate. Tap the place where its 'centre' was.", hints = MARKS.drop(1), rule = "halfway and square-on, twice") }
    /** Dots far enough apart to touch, and a centre far enough from the middle of the longest thread to be told from it. */
    fun fairDots(r: Double, t: List<Double>): Boolean { val ps = t.map { P.polar(r, it) }; val s = listOf(0 to 1, 1 to 2, 0 to 2).sortedBy { (i, j) -> ps[i] far ps[j] }; if ((ps[s[0].first] far ps[s[0].second]) < 56) return false; val m = (ps[s[2].first] + ps[s[2].second]) / 2.0; return m.len >= 0.42 * r }

    private fun many(rng: Random, told: Boolean): Q { val n = if (rng.nextDouble() < 0.4) 3 else listOf(1, 2, 3, 4, 4).random(rng); val turn = rng.nextDouble() * 180; var row = false; var on = true; val u = P.polar(1.0, turn)
        val dots: List<P> = when (n) { 1 -> listOf(P(0.1, -0.1)); 2 -> listOf(u * -rng.nextDouble(0.45, 0.7), u * rng.nextDouble(0.45, 0.7))
            3 -> { row = rng.nextDouble() < 0.6; if (row) listOf(u * -0.85, u * rng.nextDouble(-0.2, 0.25), u * 0.8).map { it + u.left * 0.1 } else turned(rng, 3).map { P.polar(0.85, it) } }
            else -> { on = rng.nextBoolean(); if (told) { if (on) listOf(P(-0.8, -0.45), P(0.8, -0.45), P(0.8, 0.45), P(-0.8, 0.45)) else listOf(P(-0.8, -0.3), P(0.0, -0.3), P(0.8, -0.3), P(0.2, 0.6)) } else { val ds = turned(rng, 4); val ps = ds.map { P.polar(0.85, it) }; if (on) ps else ps.dropLast(1) + ps.last() * (if (rng.nextBoolean()) 0.45 else 0.6) } } }
        val count = Rings.count(dots, 0.02); val answer = when (count) { null -> ENDLESS; 0 -> NONE; else -> ONE }; val d = 0.20 + (if (row) 0.15 else 0.0) + (if (n == 4) 0.20 else 0.0) + if (told) 0.10 else 0.0
        val say = if (!told) "How many circles pass through ${if (n == 1) "this dot" else if (n == 2) "'both' dots" else "'all' ${if (n == 3) "three" else "four"} dots"}?" else when { n == 1 -> "One lamp stands in a field. How many circular paths could pass 'exactly' by it?"; n == 2 -> "Two lamps stand in a field. How many circles pass through 'both'?"
            n == 3 -> if (row) "Three lamps stand in one 'straight row'. How many circles pass through 'all three'?" else "Three lamps stand in a field, 'not' in a row. How many circles pass through 'all three'?"; on -> "Lamps stand at the four corners of a 'rectangle'. How many circles pass through 'all four'?"; else -> "'Three' lamps stand in a straight row, and a fourth beside it. How many circles pass through 'all four'?" }
        return Q(MANY, d, answer, if (row && n == 3) mapOf(Bug.THREE to ONE) else emptyMap(), Task.Many(dots, told), say, hints = listOf("Where could the 'centre' be, for only 'two' of them?", if (n < 3) "Is that the only place for it?" else "Do the lines that lead to the centre ever 'meet'?"), stage = if (n < 3) 2 else 3) }
    /** Directions at least 50 degrees apart, and not all within half a turn of rim. */
    private fun turned(rng: Random, n: Int): List<Double> = generateSequence { List(n) { rng.nextDouble() * 360 }.sorted() }.take(500).firstOrNull { t -> t.indices.all { val gap = if (it == 0) t[0] + 360 - t.last() else t[it] - t[it - 1]; gap in 50.0..175.0 } } ?: List(n) { 20.0 + it * 360.0 / n }

    private fun full(rng: Random, world: World, hard: Double): Q { val (a, d, r) = TRIPLES.random(rng); val c = 2 * a; val w = 2 * r; val ask = if (rng.nextDouble() < 1 - hard * 0.7) Task.Ask.WIDTH else if (rng.nextBoolean()) Task.Ask.THREAD else Task.Ask.OUT; val drawn = rng.nextDouble() > hard * 0.6; val t = thing(rng, world, w); val bare = t.substringAfter(' ')
        val diff = 0.50 + (if (ask != Task.Ask.WIDTH) 0.15 else 0.0) + (if (r > 15) 0.10 else 0.0) + if (drawn) 0.0 else 0.10; val task = Task.Full(a, d, r, ask, t, drawn)
        return when (ask) { Task.Ask.WIDTH -> num(FULL, diff, w.toDouble(), mapOf(Bug.ACROSS to c.toDouble(), Bug.WHOLE to 2 * sqrt((c * c + d * d).toDouble())), emptyMap(), task, "A '$c cm' thread lies across $t, '$d cm' from the centre. How 'wide' is the $bare?", "√($a² + $d²) = $r, and 2 × $r = $w", SPOKES, 3, true)
            Task.Ask.THREAD -> num(FULL, diff, c.toDouble(), mapOf(Bug.WHOLE to a.toDouble(), Bug.ACROSS to w.toDouble()), emptyMap(), task, "${cap(t)} is '$w cm' wide. How long is a thread that crosses it '$d cm' from the centre?", "√($r² − $d²) = $a, and 2 × $a = $c", SPOKES, 3, true)
            else -> num(FULL, diff, d.toDouble(), if (c < r) mapOf(Bug.WHOLE to sqrt((r * r - c * c).toDouble())) else emptyMap(), emptyMap(), task, "A '$c cm' thread lies across $t '$w cm' wide. How 'far' from the centre is it?", "√($r² − $a²) = $d", SPOKES, 3, true) } }

    private fun gap(rng: Random, world: World, hard: Double): Q { val (a, h) = GAPS.random(rng); val w = a * a / h + h; val c = 2 * a; val back = rng.nextDouble() < hard - 0.35; val drawn = rng.nextDouble() > hard * 0.6; val t = thing(rng, world, w); val diff = 0.60 + (if (back) 0.15 else 0.0) + if (drawn) 0.0 else 0.10
        return if (!back) num(GAP, diff, w.toDouble(), mapOf(Bug.ACROSS to c.toDouble()), emptyMap(), Task.Gap(a, h, Task.Ask.WIDTH, t, drawn), "A piece cut from $t rises '$h cm' over the middle of a '$c cm' stick. How 'wide' was the whole?", "$a² + ${nice(w / 2.0 - h)}² = ${nice(w / 2.0)}², and 2 × ${nice(w / 2.0)} = $w", SPOKES.take(2).map { it.replace("thread", "stick") } + "The spoke is '$h cm' longer than the way from the centre to the stick.", 3, true)
        else num(GAP, diff, h.toDouble(), emptyMap(), emptyMap(), Task.Gap(a, h, Task.Ask.GAP, t, drawn), "A '$c cm' stick lies across $t '$w cm' wide. How tall is the 'smaller' part, over the middle of the stick?", "${nice(w / 2.0)} − √(${nice(w / 2.0)}² − $a²) = $h", SPOKES.take(2).map { it.replace("thread", "stick") } + "How far is the stick from the 'centre'? What is left of the spoke?", 3, true) }

    /** Something truly round and about [w] cm across, from the learner's world when it has one. */
    fun thing(rng: Random, world: World, w: Int): String { val fit = World.SHAPES.mapValues { (_, ts) -> ts.filter { it.form == Form.CIRCLE && !it.rough && it.unit == "cm" && w in it.w } }.filterValues { it.isNotEmpty() }
        return if (fit.isEmpty()) "a round tray" else fit.getValue(world.pick(rng, fit.keys)).random(rng).name }
    fun cap(s: String) = s.replaceFirstChar { it.uppercase() }
    /** What a scene asks inside a way in, reported under the nearest family. */
    fun scene(family: String, difficulty: Double, answer: String, bugs: Map<String, String> = emptyMap(), stage: Int = 2) = Q(family, difficulty, answer, bugs, Task.Scene, "", stage = stage)
    /** The family that shows whether a wrong rule is still there. */
    fun home(bug: String) = when (bug) { Bug.ANY, Bug.SQUARE -> HALVES; Bug.FAR -> NEARER; Bug.FLAT -> PLATE; Bug.ACROSS -> GAP; Bug.WHOLE -> FULL; Bug.PARALLEL -> SAME; else -> MANY }
}
