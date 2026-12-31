package org.navgurukul.geometry.g01

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.gap
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.geo.bar
import org.navgurukul.geometry.kit.geo.lineBar
import org.navgurukul.geometry.kit.geo.rayBar
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

// Everything here is plain sums on places and names: no screen, so thousands of cases can be tried in a second.

internal object Family { const val STRAIGHT = "straight"; const val ON_IT = "on-it"; const val WHO_OUT = "who-is-out"; const val CUT_TAPE = "cut-tape"; const val FENCE = "fence"; const val SAME_ROPE = "same-rope"; const val DETOUR = "detour"; const val HOW_MANY = "how-many" }
internal object Bug { const val INK = "ends-at-ink"; const val EITHER = "start-either"; const val BOTH = "both-ways"; const val NEW_NAME = "new-name"; const val LEVEL = "level-only"; const val LOOKS = "looks-in-row"; const val END_MARK = "end-mark"; const val COUNTS = "counts-posts"
    val all = listOf(INK, EITHER, BOTH, NEW_NAME, LEVEL, LOOKS, END_MARK, COUNTS) }
/** What is written when nothing fits. */
internal const val NONE = "none"
private const val E = 1e-9

// ------------------------------------------------------------------------------------------------ names of ropes

internal enum class Sort(val word: String) { SEGMENT("segment"), RAY("ray"), LINE("line") }

/** The name of a rope, such as ray BA: it starts at [a] and runs through [b]. */
internal data class Name(val sort: Sort, val a: Char, val b: Char) {
    val letters get() = "$a$b"
    val said get() = "${sort.word} $a$b"
    /** The letters under their sign. */
    val sign get() = when (sort) { Sort.SEGMENT -> bar(letters); Sort.RAY -> rayBar(letters); Sort.LINE -> lineBar(letters) }
}

/** How someone may read a name: rightly, or by one of three wrong rules. */
internal enum class Rule(val bug: String?) { TRUE(null), INK(Bug.INK), EITHER(Bug.EITHER), BOTH(Bug.BOTH);
    /** Whether the place [u] of the way from the first letter (0) to the second (1) is on it. */
    fun on(s: Sort, u: Double) = when { s == Sort.SEGMENT || this == INK -> u >= -E && u <= 1 + E; s == Sort.LINE || this == BOTH -> true; this == EITHER -> u <= 1 + E; else -> u >= -E }
    fun speaks(s: Sort) = when (this) { TRUE -> true; INK -> s != Sort.SEGMENT; else -> s == Sort.RAY } }

/** What tells one rope from another when the posts stand in one row at [at]: two names with the same key are the same rope. */
internal fun Name.key(at: (Char) -> Double, rule: Rule = Rule.TRUE): String { val s = at(a); val e = at(b); return when {
    sort == Sort.SEGMENT -> "S" + letters.toList().sorted().joinToString(""); sort == Sort.LINE || rule == Rule.BOTH -> "L"
    rule == Rule.EITHER -> "R$b" + (if (s > e) "+" else "-"); else -> "R$a" + (if (e > s) "+" else "-") } }

// ------------------------------------------------------------------------------------------------ straight

/** One cart track: [deg] is how it lies, [bulge] how far its middle is off, as a share of its length (0 is straight; the sign says which side). */
internal data class Track(val name: Char, val deg: Double, val bulge: Double, val len: Double) { val straight get() = bulge == 0.0; val off get() = (((deg % 90) + 90) % 90).let { min(it, 90 - it) } }

internal class Straight(val tracks: List<Track>) : Problem {
    override val family = Family.STRAIGHT
    val slanted = tracks.any { it.straight && it.off > 10 }; private val least = tracks.filter { !it.straight }.minOf { abs(it.bulge) } * 100
    override val difficulty = (0.05 + (if (slanted) 0.2 else 0.0) + 0.02 * (12 - least)).coerceIn(0.0, 1.0)
    override val answer = text(tracks.filter { it.straight }.map { it.name })
    override val bugAnswers = mapOf(Bug.LEVEL to text(tracks.filter { it.straight && it.off <= 10 }.map { it.name }))
}
internal fun text(cs: Collection<Char>) = if (cs.isEmpty()) NONE else cs.sorted().joinToString("")

// ------------------------------------------------------------------------------------------------ on it

/** A post [t] steps along the row and [off] steps beside it. */
internal data class Post(val name: Char, val t: Double, val off: Double = 0.0) { val p get() = P(t, off) }

/** Which of the other posts are on the rope with this name? [left]: the ray runs leftwards on the page. [tells]: the wrong rules this way of asking can really show. */
internal class OnIt(val posts: List<Post>, val name: Name, val left: Boolean, private val tells: Set<Rule> = Rule.entries.toSet()) : Problem {
    override val family = Family.ON_IT
    fun t(c: Char) = posts.first { it.name == c }.t
    fun u(p: Post) = (p.t - t(name.a)) / (t(name.b) - t(name.a))
    val others get() = posts.filter { it.name !in name.letters }
    /** Whether the row itself (from the least t to the greatest) runs leftwards on the page. */
    val rowLeft get() = left != (t(name.b) < t(name.a))
    fun on(rule: Rule = Rule.TRUE, n: Name = name) = posts.filter { it.off == 0.0 && it.name !in name.letters && rule.on(n.sort, (it.t - t(n.a)) / (t(n.b) - t(n.a))) }.map { it.name }
    override val difficulty = 0.15 + (if (name.sort != Sort.SEGMENT) 0.1 else 0.0) + (if (name.sort == Sort.RAY && left) 0.15 else 0.0) + (if (posts.any { it.off != 0.0 }) 0.15 else 0.0)
    override val answer = text(on())
    override val bugAnswers = Rule.entries.filter { it.bug != null && it in tells && it.speaks(name.sort) }.associate { it.bug!! to text(on(it)) }
}

/** The same question where the learner lays the rope: what counts is which rope lies there, whatever posts it was laid by. */
internal fun OnIt.same(n: Name) = n.key(::t) == name.key(::t)
/** The other posts that the rope [n] covers, its own two among them: what a rope laid by any two posts answers to this question. */
internal fun OnIt.under(n: Name) = others.filter { it.off == 0.0 && Rule.TRUE.on(n.sort, (it.t - t(n.a)) / (t(n.b) - t(n.a))) }.map { it.name }
/** What to say of the rope [n], laid where [name] was asked for. It is only said when they are not the same rope. */
internal fun OnIt.unlike(n: Name): String { val w = name; return when {
    n.sort != w.sort -> "That is ${n.said}: it " + when (n.sort) { Sort.SEGMENT -> "stops at both."; Sort.RAY -> "stops at ${n.a}, and runs past ${n.b}."; Sort.LINE -> "runs on both ways." } + when (w.sort) { Sort.SEGMENT -> " A segment 'stops' at both."; Sort.RAY -> " A ray has 'one' end."; Sort.LINE -> " A line has 'no' end." }
    n.sort == Sort.RAY && n.a == w.a -> "Ray ${n.letters} starts at ${n.a} too, but runs 'the other way'."
    n.sort == Sort.RAY -> "That is ray ${n.letters}: it starts at ${n.a}. Ray ${w.letters} starts at '${w.a}'."; else -> "That is ${n.said}. Look for ${w.a} and ${w.b}." } }

// ------------------------------------------------------------------------------------------------ who is out

/** Beads at [at] (0 to 1 along the row); the one at [who] stands out by [share] of the whole length, or none does when [who] is −1. */
internal class WhoOut(val at: List<Double>, val who: Int, val share: Double, val side: Int) : Problem {
    override val family = Family.WHO_OUT
    fun letter(i: Int) = 'A' + i
    fun off(i: Int) = if (i == who) share * side else 0.0
    override val difficulty = if (who < 0) 0.45 else 0.25 + 0.1 * (4 - share * 100) + (if (at.size == 6) 0.1 else 0.0)
    override val answer = if (who < 0) NONE else "${letter(who)}"
    override val bugAnswers = if (who < 0) emptyMap() else mapOf(Bug.LOOKS to NONE)
}

/** A row that goes on under a cloth: beads A and B before it, and three beads beyond, of which only [who] is in the row. */
internal class Covered(val at: List<Double>, val off: List<Double>) { val who = (2 until at.size).first { off[it] == 0.0 }; fun letter(i: Int) = NAMES[i]
    companion object { const val NAMES = "ABPQR"; const val FROM = 0.37; const val TO = 0.69
        /** How far apart, across the row, the three beads beyond stand, as a share of the whole length. */
        const val STEP = 0.055 } }

// ------------------------------------------------------------------------------------------------ lengths

/** Something real measured with a tape that does not start at 0. */
internal enum class Tape(val life: Life, val thing: String, val unit: String, val road: Boolean = false) { PIPE(Life.BUILD, "pipe", "cm"), CANE(Life.FARM, "sugar cane", "cm"), RIBBON(Life.SHOP, "ribbon", "cm"), BAT(Life.SPORT, "bat", "cm"), SPOON(Life.COOKING, "long spoon", "cm"), FLUTE(Life.MUSIC, "flute", "cm"), ROAD(Life.TRAVEL, "road", "km", true);
    companion object { fun of(w: World, r: Random) = w.pick(r, entries.map { it.life }).let { l -> entries.first { it.life == l } } } }

internal class CutTape(val from: Int, val len: Int, val step: Int, val what: Tape) : Problem {
    override val family = Family.CUT_TAPE; val to get() = from + len
    override val difficulty = 0.15 + (if (step != 1) 0.15 else 0.0) + (if (from > 20) 0.1 else 0.0)
    override val answer = "$len"
    override val bugAnswers = buildMap { put(Bug.END_MARK, "$to"); if (step == 1) put(Bug.COUNTS, "${len + 1}") }
}

/** What stands in a row at equal gaps. */
internal enum class Lineup(val life: Life, val one: String, val many: String, val whole: String) { FENCE(Life.FARM, "post", "posts", "fence"), FLAGS(Life.SPORT, "flag", "flags", "row of flags"), PILLARS(Life.BUILD, "pillar", "pillars", "wall"), LAMPS(Life.TRAVEL, "lamp", "lamps", "row of lamps"), TREES(Life.NATURE, "tree", "trees", "row of trees");
    companion object { fun of(w: World, r: Random) = w.pick(r, entries.map { it.life }).let { l -> entries.first { it.life == l } } } }

internal class Fence(val n: Int, val gap: Int, val find: Boolean, val what: Lineup) : Problem {
    override val family = Family.FENCE; val length get() = (n - 1) * gap
    override val difficulty = 0.2 + (if (find) 0.2 else 0.0) + 0.01 * n
    override val answer = if (find) "${length / gap + 1}" else "${(n - 1) * gap}"
    override val bugAnswers = mapOf(Bug.COUNTS to if (find) "${length / gap}" else "${n * gap}")
}

// ------------------------------------------------------------------------------------------------ same rope

/** Names from one row of posts: which are the same rope? An answer lists them in groups: "ray AB = ray AC | ray CA". */
internal class SameRope(val posts: List<Post>, val names: List<Name>) : Problem {
    override val family = Family.SAME_ROPE
    fun t(c: Char) = posts.first { it.name == c }.t
    /** For each name, the group it is in. */
    fun groups(rule: Rule = Rule.TRUE): List<Int> { val ks = names.map { it.key(::t, rule) }; return ks.map { ks.indexOf(it) } }
    fun write(g: List<Int>) = names.indices.groupBy { g[it] }.values.sortedBy { it.min() }.joinToString(" | ") { ns -> ns.sorted().joinToString(" = ") { names[it].said } }
    val rays = names.any { it.sort == Sort.RAY }; private val mixed = names.map { it.sort }.toSet().size > 1
    override val difficulty = 0.3 + 0.05 * names.size + (if (rays) 0.15 else 0.0) + (if (mixed) 0.1 else 0.0)
    override val answer = write(groups())
    override val bugAnswers = buildMap { put(Bug.NEW_NAME, write(names.indices.toList())); if (rays) { put(Bug.EITHER, write(groups(Rule.EITHER))); put(Bug.BOTH, write(groups(Rule.BOTH))) } }
}

// ------------------------------------------------------------------------------------------------ detour

/** How much further is A to a stop to B than A to B? The stop is in the same row, at [c]; A is at 0 and B at [d]. */
internal class Detour(val d: Int, val c: Int, val stop: String = "the tea stall") : Problem {
    override val family = Family.DETOUR
    override val difficulty = 0.45 + (if (c < 0 || c > d) 0.2 else 0.0) + (if (c < 0) 0.1 else 0.0)
    override val answer = "${2 * maxOf(0, c - d, -c)}"
    override val bugAnswers = emptyMap<String, String>()
}
/** Metres more by way of [s] than straight from [a] to [b]. Exactly 0 when it lies between them. */
internal fun extra(a: P, b: P, s: P): Double = ((a far s) + (s far b) - (a far b)).let { if (it < 1e-6) 0.0 else it }

/** Two walks, in metres: A to B, and C to D. They cross at O, well inside both. Later the second one stops at E, [short] metres before it gets there, still in the same row. */
internal class TwoWalks(val a: P, val b: P, val c: P, val d: P, val e: P) { val short = (e far P.O).roundToInt(); fun ends(late: Boolean) = c to (if (late) e else d)
    /** What a stall at [s] adds to each walk. */
    fun adds(s: P, late: Boolean) = extra(a, b, s) to extra(c, if (late) e else d, s)
    /** Where a stall settles that is let go within [by] metres of a place that is free for a walk: at the crossing first, then on the nearer walk. */
    fun settle(s: P, by: Double, late: Boolean, beyond: Boolean = false): P { if ((!late || beyond) && (s far P.O) <= by * 1.3) return P.O; val (p, q) = ends(late)
        val one = gapToPiece(s, a, b); val two = gapToPiece(s, p, q); return if (min(one, two) > by) s else if (one <= two) onto(s, a, b) else onto(s, p, q) }
    private fun onto(s: P, p: P, q: P): P { val u = ((s - p) dot (q - p)) / ((q - p) dot (q - p)); return if (u <= 0) p else if (u >= 1) q else p + (q - p) * u } }

// ------------------------------------------------------------------------------------------------ how many lines

/** How many different lines go through two or more of these posts? The first [k] stand in one row (0: no three do). */
internal class HowMany(val ps: List<P>, val k: Int) : Problem {
    override val family = Family.HOW_MANY; val n get() = ps.size
    fun letter(i: Int) = 'A' + i
    override val difficulty = 0.5 + 0.05 * n + (if (k > 0) 0.1 else 0.0)
    override val answer = "${n * (n - 1) / 2 - if (k > 0) k * (k - 1) / 2 - 1 else 0}"
    override val bugAnswers = if (k > 0) mapOf(Bug.NEW_NAME to "${n * (n - 1) / 2}") else emptyMap()
    /** The lines themselves, each as the posts on it, counted by looking. */
    fun lines(): List<Set<Int>> { val out = LinkedHashSet<Set<Int>>(); for (i in ps.indices) for (j in 0 until i) out += ps.indices.filter { it == i || it == j || gap(ps[it], ps[i], ps[j]) < 1e-6 }.toSet(); return out.toList() }
}

// ------------------------------------------------------------------------------------------------ making them

internal object Make {
    private const val LETTERS = "ABCDEKMNPQRSTX"
    private fun letters(r: Random, n: Int) = LETTERS.toList().shuffled(r).take(n)

    fun straight(r: Random, slanted: Boolean = r.nextDouble() < 0.7, least: Int = r.nextInt(4, 13), n: Int = r.nextInt(4, 7)): Straight { val good = r.nextInt(1, n - 1); val must = r.nextInt(good)
        fun side() = if (r.nextBoolean()) 1 else -1
        return Straight(List(n) { i -> val ok = i < good
            // A slanted sheet has at least one straight track well off level; a plain one has none.
            val deg = when { ok && (!slanted || i != must && r.nextDouble() < 0.4) -> r.nextInt(2) * 90 + side() * r.nextDouble(0.0, 8.0); ok -> r.nextInt(4) * 45 + side() * 24 + r.nextDouble(-7.0, 7.0); else -> r.nextDouble(0.0, 180.0) }
            Triple(deg, if (ok) 0.0 else side() * (if (i == good) least else r.nextInt(least, 13)) / 100.0, r.nextDouble(0.86, 1.0)) }.shuffled(r).mapIndexed { i, (d, b, l) -> Track('A' + i, d, b, l) }).let { if (it.slanted == slanted) it else straight(r, slanted, least, n) } }

    /** Posts on 7 places a step apart, so no two stand closer than a step. Every wrong reading of the name gives another answer than the right one. */
    fun onIt(r: Random, sort: Sort = Sort.entries.random(r), row: Int = r.nextInt(4, 6), off: Int = r.nextInt(0, 3), left: Boolean = r.nextBoolean(), places: Int = 7): OnIt { lateinit var out: OnIt
        repeat(80) { val slots = (0 until places).shuffled(r); val ls = letters(r, row + off)
            val posts = List(row + off) { i -> Post(ls[i], slots[i].toDouble(), if (i < row) 0.0 else (if (r.nextBoolean()) 1 else -1) * r.nextDouble(0.5, 1.2)) }
            out = OnIt(posts, Name(sort, ls[0], ls[1]), left)
            val us = out.others.filter { it.off == 0.0 }.map { out.u(it) }
            if (when (sort) { Sort.SEGMENT -> us.any { it in 0.0..1.0 } && us.any { it !in 0.0..1.0 }; Sort.RAY -> us.any { it > 1 } && us.any { it < 0 }; Sort.LINE -> us.any { it !in 0.0..1.0 } }) return out }
        return out }

    /** A drawing that stops at two posts next to each other, now called A and B, so that the line always has a post past an end of the ink. */
    fun drawn(r: Random): OnIt { val q = onIt(r, Sort.LINE, 4, 1); val row = q.posts.filter { it.off == 0.0 }.sortedBy { it.t }; val spare = "UVWY".iterator()
        val ps = q.posts.map { p -> when { p.name == row[1].name -> p.copy(name = 'A'); p.name == row[2].name -> p.copy(name = 'B'); p.name in "AB" -> p.copy(name = spare.next()); else -> p } }; return OnIt(ps, Name(Sort.LINE, 'A', 'B'), q.left) }

    /** From the eye at 0, which places hide behind A? Everything beyond A on that row, however far, and nothing beside it. Someone who ends the row at B says so here; which letter comes first plays no part. */
    fun fromEye(r: Random): OnIt { val ls = "KMPRT".toList().shuffled(r); val far = listOf(4, 5, 6).shuffled(r); val two = r.nextBoolean(); val s = if (r.nextBoolean()) 1 else -1
        val spots = listOf(Post(ls[0], 2.0), Post(ls[1], far[0].toDouble())) + (if (two) listOf(Post(ls[2], far[1].toDouble())) else emptyList()) + Post(ls[3], far[2].toDouble(), s * r.nextDouble(0.75, 1.2)) + Post(ls[4], 2.6, -s * r.nextDouble(1.05, 1.4))
        return OnIt(listOf(Post('A', 1.0), Post('B', 3.0)) + spots, Name(Sort.RAY, 'A', 'B'), r.nextBoolean(), setOf(Rule.INK)) }

    fun whoOut(r: Random, percent: Int = if (r.nextDouble() < 0.25) 0 else r.nextInt(1, 5), n: Int = r.nextInt(4, 7)): WhoOut { val step = 1.0 / (n - 1); val at = List(n) { if (it == 0) 0.0 else if (it == n - 1) 1.0 else (it + r.nextDouble(-0.09, 0.09)) * step }
        return WhoOut(at, if (percent == 0) -1 else r.nextInt(1, n - 1), percent / 100.0, if (r.nextBoolean()) 1 else -1) }

    /** Beads A and B, a cloth, and three beads beyond it. The one in the row may be the middle one or not, so that the place among them tells nothing. */
    fun covered(r: Random): Covered { val s = Covered.STEP; val offs = listOf(listOf(-s, 0.0, s), listOf(0.0, s, 2 * s), listOf(-2 * s, -s, 0.0)).random(r); return Covered(listOf(0.0, 0.25, 0.8, 0.9, 1.0), listOf(0.0, 0.0) + offs.shuffled(r)) }

    /** A ray to lay when the post its second letter stands for has fallen. Others stand on both sides, so that both the same ray and its opposite can be laid. */
    fun fallen(r: Random): OnIt { val ls = "DEKMPRTX".toList().shuffled(r).take(3); val names = (listOf('A', 'B') + ls).shuffled(r); val a = r.nextInt(1, 4); val up = a == 1 || a == 2 && r.nextBoolean(); val b = (if (up) a + 1..4 else 0 until a).toList().random(r)
        val rest = names.filter { it !in "AB" }.iterator(); val ps = List(5) { i -> Post(if (i == a) 'A' else if (i == b) 'B' else rest.next(), i.toDouble()) }; return OnIt(ps, Name(Sort.RAY, 'A', 'B'), r.nextBoolean()) }

    fun twoWalks(r: Random): TwoWalks { val way = P.polar(1.0, r.nextInt(55, 126).toDouble() * if (r.nextBoolean()) 1 else -1); val c = r.nextInt(7, 10) * 50.0; val short = r.nextInt(3, 5) * 50.0; val a = r.nextInt(7, 12) * 50.0
        return TwoWalks(P(-a, 0.0), P(900 - a, 0.0), way * -c, way * (r.nextInt(6, 9) * 50.0), way * -short) }

    fun cutTape(r: Random, w: World, step: Int = listOf(1, 1, 5, 10).random(r), far: Boolean = r.nextBoolean()): CutTape { val what = Tape.of(w, r); val from = if (far) r.nextInt(21, 61) else r.nextInt(1, 21); val a = if (step == 1) from else max(step, from / step * step).let { if (far && it <= 20) it + step else it }
        return CutTape(a, when (step) { 1 -> r.nextInt(2, 13); 5 -> 5 * r.nextInt(2, 9); else -> 10 * r.nextInt(2, 5) }, step, what) }

    fun fence(r: Random, w: World, find: Boolean = r.nextBoolean(), n: Int = r.nextInt(2, 21)) = Fence(if (find) max(3, n) else n, r.nextInt(if (find) 2 else 1, 11), find, Lineup.of(w, r))

    fun sameRope(r: Random, m: Int = r.nextInt(3, 6), rays: Boolean = r.nextBoolean(), mixed: Boolean = r.nextBoolean()): SameRope { lateinit var out: SameRope
        repeat(200) { val n = r.nextInt(3, 5); val ls = letters(r, n).sorted().let { if (r.nextBoolean()) it else it.shuffled(r) }; val posts = ls.mapIndexed { i, c -> Post(c, i.toDouble()) }
            val sorts = when { mixed && rays -> if (m > 3 && r.nextBoolean()) listOf(Sort.RAY, Sort.SEGMENT) else listOf(Sort.RAY, Sort.LINE); mixed -> listOf(Sort.SEGMENT, Sort.LINE); rays -> listOf(Sort.RAY); else -> listOf(if (r.nextInt(3) == 0) Sort.SEGMENT else Sort.LINE) }
            val all = sorts.flatMap { s -> ls.flatMap { a -> ls.filter { it != a }.map { Name(s, a, it) } } }; out = SameRope(posts, all.shuffled(r).take(m))
            // Something must be the same under two names, and something must not.
            val g = out.groups().toSet().size; if (out.names.size == m && out.names.map { it.sort }.toSet().size == sorts.size && g < m && (g > 1 || sorts == listOf(Sort.LINE)) && out.bugAnswers.values.all { it != out.answer }) return out }
        return out }

    fun detour(r: Random, where: Int = r.nextInt(4), stop: String = "the tea stall"): Detour { val d = r.nextInt(3, 21); return Detour(d, when (where) { 0 -> r.nextInt(1, d); 1 -> -r.nextInt(1, 11); else -> r.nextInt(d + 1, min(31, d + 11)) }, stop) }

    /** Posts on a 9 by 9 board, built one at a time so that no post is nearly in a row with two others. Null when it got stuck. */
    fun howMany(r: Random, n: Int = r.nextInt(3, 7), k: Int = if (n == 3 || r.nextBoolean()) 0 else r.nextInt(3, n)): HowMany? { repeat(40) { val ps = ArrayList<P>()
            if (k > 0) { val (dx, dy) = listOf(1 to 0, 0 to 1, 1 to 1, 1 to -1, 1 to 2, 2 to 1, 2 to -1, 1 to -2).random(r); val least = if (abs(dx) + abs(dy) < 3) 2 else 1; val room = (8 / max(abs(dx), abs(dy)))
                val spots = (0..room).shuffled(r).fold(listOf<Int>()) { a, s -> if (a.size < k && a.all { abs(it - s) >= least }) a + s else a }; if (spots.size < k) return@repeat
                val far = spots.max(); val x0 = r.nextInt(0, 9 - dx * far); val y0 = if (dy >= 0) r.nextInt(0, 9 - dy * far) else r.nextInt(-dy * far, 9); spots.sorted().forEach { ps += P(x0 + dx * it, y0 + dy * it) } }
            var tries = 0; while (ps.size < n && tries++ < 60) { val p = P(r.nextInt(9), r.nextInt(9)); if (ps.any { it far p < 2.0 }) continue
                if (ps.indices.all { i -> (0 until i).all { j -> val a = ps[i]; val b = ps[j]; gap(p, a, b) >= 0.9 && gap(a, p, b) >= 0.9 && gap(b, p, a) >= 0.9 } }) ps += p }
            if (ps.size == n) return HowMany(ps, k) }
        return null }

    /** A fresh problem as near [want] as the families allow, any of them having its chance. */
    fun any(r: Random, want: Double, w: World): Problem { val pool = ArrayList<Problem>()
        repeat(6) { pool += straight(r); pool += onIt(r); pool += whoOut(r); pool += cutTape(r, w); pool += fence(r, w); pool += sameRope(r); pool += detour(r, stop = stall(w, r)); howMany(r)?.let { pool += it } }
        return pool.minBy { abs(it.difficulty - want) + r.nextDouble() * 0.09 } }

    fun stall(w: World, r: Random) = when (w.pick(r, listOf(Life.TRAVEL, Life.COOKING, Life.SHOP, Life.FARM, Life.SCIENCE, Life.PHONE))) { Life.SHOP -> "the shop"; Life.FARM -> "the well"; Life.SCIENCE -> "the clinic"; Life.PHONE -> "the repair shop"; else -> "the tea stall" }
}

// ------------------------------------------------------------------------------------------------ one stroke of rope

/** A rope as laid: held at posts [a] and [b]; it stops there, or runs on past them when open. */
internal data class Laid(val a: Int, val b: Int, val openA: Boolean = false, val openB: Boolean = false) {
    fun name(l: (Int) -> Char) = if (openA == openB) Name(if (openA) Sort.LINE else Sort.SEGMENT, l(a), l(b)) else if (openB) Name(Sort.RAY, l(a), l(b)) else Name(Sort.RAY, l(b), l(a))
    /** Whether [p] is on it, by looking at the places themselves. */
    fun has(p: P, posts: List<P>, by: Double = 1e-6): Boolean { val s = posts[a]; val d = posts[b] - s; val u = ((p - s) dot d) / (d dot d); return gap(p, s, posts[b]) <= by && (openA || u >= -E) && (openB || u <= 1 + E) }
    /** The end at [a] or [b] switched between stopping and going on. */
    fun flipped(atA: Boolean) = if (atA) copy(openA = !openA) else copy(openB = !openB)
}

/**
 * Reads one stroke over [posts] while it is being made, in dp. A post catches the finger within [NEAR]; the rope runs on once the finger is
 * [PAST] beyond the last post, and stops there again when the finger comes back. It depends on where the stroke began and where the finger is now, not on the way between.
 */
internal class Sweep(private val posts: List<P>, private val start: P) {
    var first = -1; private set
    private var free = false; private var was = start
    init { posts.indices.minByOrNull { posts[it] far start }?.let { if (posts[it] far start <= NEAR) first = it }; free = first < 0 }
    fun to(p: P): Laid? {
        if (first < 0) posts.indices.filter { near(posts[it], was, p) <= NEAR }.minByOrNull { posts[it] far was }?.let { first = it }
        was = p; if (first < 0) return null
        val a = posts[first]; var got = -1; var past = false; var far = 0.0
        for (i in posts.indices) if (i != first) { val d = posts[i] - a; val u = d.unit; val on = (p - a) dot u; val side = abs(u cross (p - a))
            if (posts[i] far p <= NEAR) { if (d.len > far) { got = i; past = false; far = d.len } }
            else if (on >= d.len + PAST && side <= max(NEAR, on * 0.16) && d.len > far) { got = i; past = true; far = d.len } }
        if (got < 0) return null
        val u = (posts[got] - a).unit; val back = (a - start) dot u
        return Laid(first, got, free && back >= PAST && abs(u cross (start - a)) <= NEAR + back * 0.6, past)
    }
    private fun near(p: P, a: P, b: P) = if (a far b < 1e-6) p far b else gapToPiece(p, a, b)
    companion object { const val NEAR = 24.0; const val PAST = 20.0 }
}

// ------------------------------------------------------------------------------------------------ the wells

/** A field: posts and wells on crossings of a 6 by 6 step board, and how many ropes may be laid. */
internal class Field(val posts: List<P>, val wells: List<P>, val ropes: Int) {
    fun letter(i: Int) = 'A' + i
    fun on(l: Laid) = wells.indices.filter { l.has(wells[it], posts) }.toSet()
    /** Every rope that could be laid, each once, as what it says about the wells (a bit for each well on it). */
    fun asks(sorts: Set<Sort> = Sort.entries.toSet()): Set<Int> { val out = HashSet<Int>()
        for (a in posts.indices) for (b in posts.indices) if (a != b) { if (Sort.SEGMENT in sorts && a < b) out += bits(Laid(a, b)); if (Sort.LINE in sorts && a < b) out += bits(Laid(a, b, true, true)); if (Sort.RAY in sorts) out += bits(Laid(a, b, false, true)) }; return out }
    fun bits(l: Laid) = on(l).fold(0) { m, i -> m or (1 shl i) }
    /** How many ropes a perfect player needs, whichever well is sweet. [NEVER] when some wells cannot be told apart. */
    fun need(sorts: Set<Sort> = Sort.entries.toSet(), left: Int = (1 shl wells.size) - 1): Int = Plans(asks(sorts).toIntArray()).need(left)
    /** Wells that every rope treats alike. */
    fun twins(): List<Set<Int>> { val all = asks(); return wells.indices.groupBy { w -> all.map { it shr w and 1 } }.values.filter { it.size > 1 }.map { it.toSet() } }
    companion object { const val NEVER = 99 }
}

/** Finds the best plan of questions: each splits the wells that are still possible into two heaps. */
internal class Plans(private val asks: IntArray) { private val known = HashMap<Int, Int>()
    fun need(left: Int): Int { if (left and (left - 1) == 0) return 0
        return known.getOrPut(left) { var best = Field.NEVER; for (m in asks) { val yes = left and m; if (yes == 0 || yes == left) continue; best = min(best, 1 + max(need(yes), need(left xor yes))) }; best } }
    /** The question to ask first in a best plan, or null when none helps. */
    fun first(left: Int) = asks.filter { val y = left and it; y != 0 && y != left }.minByOrNull { max(need(left and it), need(left and it.inv())) }
}

internal object Wells {
    /** Posts, wells and ropes at each level. */
    val LEVELS = listOf(Triple(2, 3, 2), Triple(2, 4, 2), Triple(3, 5, 3), Triple(3, 6, 3), Triple(4, 7, 4), Triple(4, 7, 3))
    /** One checked field for each level, should chance be unkind. */
    private val KEPT = listOf(
        Field(listOf(P(2, 2), P(4, 3)), listOf(P(0, 1), P(6, 4), P(5, 1)), 2), Field(listOf(P(1, 4), P(4, 1)), listOf(P(2, 3), P(5, 0), P(0, 5), P(5, 4)), 2),
        Field(listOf(P(4, 1), P(1, 4), P(2, 5)), listOf(P(0, 3), P(3, 6), P(5, 0), P(6, 3), P(3, 3)), 3), Field(listOf(P(4, 1), P(1, 4), P(2, 5)), listOf(P(0, 3), P(3, 6), P(5, 0), P(6, 3), P(2, 3), P(3, 3)), 3))
    private val board = (0..6).flatMap { x -> (0..6).map { y -> P(x, y) } }; private val inner = board.filter { it.x in 1.0..5.0 && it.y in 1.0..5.0 }

    /** A field that needs exactly its ropes, and that neither segments alone nor whole lines alone can settle. [tries] counts how many were thrown away. */
    fun field(r: Random, level: Int, tries: (Int) -> Unit = {}): Field { val (np, nw, ropes) = LEVELS[level.coerceIn(LEVELS.indices)]
        repeat(4000) { n -> val ps = ArrayList<P>(); for (p in inner.shuffled(r)) if (ps.size < np && ps.all { it far p >= 1.4 }) ps += p
            val pairs = ps.indices.flatMap { i -> (0 until i).map { ps[it] to ps[i] } }
            fun gaps(w: P) = pairs.map { gap(w, it.first, it.second) }
            val free = board.filter { w -> w !in ps && gaps(w).none { it > 1e-6 && it < 0.3 } }; val (on, off) = free.partition { w -> gaps(w).any { it < 1e-6 } }
            if (on.size >= nw - 1 && off.isNotEmpty()) { val f = Field(ps, (on.shuffled(r).take(nw - 1) + off.random(r)).shuffled(r), ropes); if (ok(f)) { tries(n + 1); return f } } }
        tries(-1); return KEPT[level.coerceIn(KEPT.indices)] }
    internal fun kept(level: Int) = KEPT[level]
    fun ok(f: Field) = f.need() == f.ropes && f.need(setOf(Sort.SEGMENT)) > f.ropes && f.need(setOf(Sort.LINE)) > f.ropes
}

/** One game on a field: ropes asked about, answers heard, and what they leave possible. */
internal class Dig(val field: Field, val sweet: Int) {
    val asked = ArrayList<Pair<Laid, Boolean>>()
    val left get() = field.ropes - asked.size
    /** Lays a rope and asks: is the sweet well on it? */
    fun ask(l: Laid): Boolean { require(left > 0); val yes = sweet in field.on(l); asked += l to yes; return yes }
    /** The wells that fit every answer, by the right rule or by a wrong one. */
    fun fits(rule: Rule = Rule.TRUE): List<Int> = field.wells.indices.filter { w -> asked.all { (l, yes) -> on(l, w, rule) == yes } }
    private fun on(l: Laid, w: Int, rule: Rule): Boolean { val s = if (l.openA && !l.openB) l.b else l.a; val e = if (s == l.a) l.b else l.a; val a = field.posts[s]; val d = field.posts[e] - a; if (gap(field.wells[w], a, field.posts[e]) > 1e-6) return false
        return rule.on(l.name { 'A' + it }.sort, ((field.wells[w] - a) dot d) / (d dot d)) }
    /** The first answer that rules this well out, if one does. */
    fun against(w: Int) = asked.firstOrNull { (l, yes) -> (w in field.on(l)) != yes }
}

/** What a dig says about ropes: which well do the answers leave? Only asked when they leave one. */
internal class LeftOver(d: Dig, level: Int) : Problem { override val family = Family.ON_IT; override val difficulty = 0.35 + 0.07 * level
    private fun say(ws: List<Int>) = if (ws.isEmpty()) NONE else ws.joinToString(" or ") { "well ${it + 1}" }
    override val answer = say(d.fits()); override val bugAnswers = Rule.entries.filter { it.bug != null }.associate { it.bug!! to say(d.fits(it)) } }

// ------------------------------------------------------------------------------------------------ proof of learning

/** Two straight roads run off the torn edge of a map. The paper is [W] by [H]; road one goes from (0, a) and road two from (0, b), and they meet at [meet], beyond the paper. */
internal class TornMap(val a: Double, val b: Double, val meet: P) : Problem {
    override val family = Family.ON_IT; override val difficulty = 0.55
    fun road(first: Boolean, x: Double): P { val y0 = if (first) a else b; return P(x, y0 + (meet.y - y0) * x / meet.x) }
    override val answer = "they meet"; override val bugAnswers = mapOf(Bug.INK to "never")
    /** How far beyond the torn edge the roads still run, the longer of the two. */
    val beyond get() = max(road(true, W) far meet, road(false, W) far meet)
    /** The middle way between the two roads where they meet. */
    private val out = ((meet - P(0.0, a)).unit + (meet - P(0.0, b)).unit).unit
    /** How much further out than the meeting place [p] is (below 0 when it is nearer), and how far to the side of the way there. */
    fun past(p: P) = (p - meet) dot out; fun beside(p: P) = abs((p - meet) cross out)
    fun said(p: P) = if (p.x <= W) "on the paper" else "${(p.x * 10).roundToInt() / 10.0}, ${(p.y * 10).roundToInt() / 10.0}"
    companion object { const val W = 6.0; const val H = 8.0
        fun make(r: Random) = TornMap(r.nextDouble(0.7, 2.2), r.nextDouble(5.8, 7.3), P(r.nextDouble(7.7, 8.9), r.nextDouble(3.0, 5.0))) }
}

/** A photo shows three stumps as one. Where could the camera have been? Places are in steps along the row and beside it. */
internal class Camera(val spots: List<Post>) : Problem {
    val stumps = listOf(P(0, 0), P(1, 0), P(2, 0))
    override val family = Family.ON_IT; override val difficulty = 0.6
    /** From here all three stumps stand exactly behind one another. */
    fun sees(p: Post): Boolean = stumps.all { abs((stumps[2] - p.p) cross (it - p.p)) < 1e-9 }
    override val answer = text(spots.filter(::sees).map { it.name })
    override val bugAnswers = mapOf(Bug.LOOKS to text(spots.filter { abs(it.off) < 0.6 }.map { it.name }))
    companion object { fun make(r: Random): Camera { val s = if (r.nextBoolean()) 1 else -1; val v = if (r.nextBoolean()) 1 else -1; val ls = "KTVX".toList().shuffled(r); return Camera(listOf(Post(ls[0], -1.25), Post(ls[1], 3.35), Post(ls[2], 1.0, 1.25 * v), Post(ls[3], -2.35, 0.5 * s)).shuffled(r)) } }
}

// ------------------------------------------------------------------------------------------------ what the eye sees

/** The view of someone whose eye is [EYE] metres above a flat plain. A pole at (x, z) is x metres to the right and z metres ahead. All in degrees from straight ahead. */
internal object Sees { const val EYE = 0.6; const val TALL = 1.4; const val THICK = 0.10; const val A = 10.0; const val C = 20.0; const val B = 40.0
    private const val DEG = 180 / Math.PI
    fun across(x: Double, z: Double) = kotlin.math.atan2(x, z) * DEG
    fun up(h: Double, z: Double) = kotlin.math.atan2(h - EYE, z) * DEG
    /** Whether a pole [x] metres beside the row and [z] ahead is quite hidden by the red one, which is [near] ahead. */
    fun hidden(x: Double, z: Double, near: Double = A) = across(abs(x) + THICK / 2, z) <= across(THICK / 2, near) + 1e-9
}
