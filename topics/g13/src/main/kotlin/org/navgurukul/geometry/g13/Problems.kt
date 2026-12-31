package org.navgurukul.geometry.g13

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.regular
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Problem
import kotlin.math.abs
import kotlin.random.Random

// The questions. Each knows its figure, its answer and what every wrong rule would say, all worked out from the same numbers.

/** One question. [stage] is how deep it goes, [tilt] how far its figure is turned at least. */
internal sealed class Q(final override val family: String, d: Double, truth: Any, bugs: Map<String, Any?>) : Problem {
    final override val difficulty = d.coerceIn(0.0, 1.0); final override val answer = "$truth"
    final override val bugAnswers = bugs.filterValues { it != null }.mapValues { "${it.value}" }.filterValues { it != "$truth" }
    open val tilt: Double get() = 0.0
    abstract val stage: Int
    abstract fun say(depth: Int): String
    /** Answers to tap; empty when a number is typed. */
    open val choices: List<Pair<String, String>> get() = emptyList()
    /** What the typed number counts: degrees or sides. */
    open val unit: String get() = "°"
    /** One line of sums that shows the answer. */
    abstract val sum: String
    abstract val hints: List<String>
}
/** True for every shape, also where the shore runs in and no single corner sees all the others. */
private const val CUT = "Cut it from corner to corner: how many 'pieces' with three corners?"
private fun Boolean.x(d: Double) = if (this) d else 0.0
private fun above(n: Int) = n.takeIf { it > 0 }

/** What a figure is made of, so that a question is about something. */
internal enum class Skin(val what: String) { ISLAND("island"), SLAB("slab"), FIELD("field"), TILE("tile") }
private fun skinOf(w: World, rng: Random): Skin = when (w.pick(rng, listOf(Life.TRAVEL, Life.COOKING, Life.FARM, Life.BUILD))) { Life.COOKING -> Skin.SLAB; Life.FARM -> Skin.FIELD; Life.BUILD -> Skin.TILE; else -> Skin.ISLAND }

/** Everything the inside corners make together, or how many sides give that. [ps] is null when it is only told in words. */
internal class InsideTotal(val n: Int, val find: Boolean, val ps: List<P>?, val dent: Boolean, override val tilt: Double, val skin: Skin) : Q(Fam.INSIDE, cost(n, find, ps != null, dent, tilt), if (find) n else insideTotal(n),
    if (find) mapOf(Bug.MIDDLE to insideTotal(n) / 180, Bug.CUTS to insideTotal(n) / 180 + 3) else mapOf(Bug.MIDDLE to 180 * n, Bug.CUTS to above(180 * (n - 3)), Bug.ALWAYS to 360)) {
    val total = insideTotal(n); override val stage = if (find) 3 else 2; override val unit get() = if (find) "sides" else "°"
    override fun say(depth: Int) = if (find) "All the inside corners of one shape make '$total°'. How many sides has it?" else if (ps == null) "A shape has $n straight sides. What do 'all' its inside corners make together?"
        else if (dent) "One corner points 'in'. What do 'all' the inside corners make?" else "What do 'all' the inside corners of this ${skin.what} make together?"
    override val sum get() = if (find) "$total ÷ 180 = ${n - 2} pieces, so $n sides" else if (n == 3) "one piece = 180°" else "${n - 2} pieces × 180° = $total°"
    override val hints = if (find) listOf("Cut it from corner to corner: what does each 'piece' make?", "How many pieces make $total° together?", "Is the number of 'pieces' the same as the number of sides?") else listOf("Do you want the corners 'inside', or the turns outside?", CUT, "Each piece makes 180°.")
    companion object { fun cost(n: Int, find: Boolean, drawn: Boolean, dent: Boolean, tilt: Double) = 0.10 + 0.02 * (n - 4) + find.x(0.15) + (!drawn).x(0.10) + dent.x(0.10) + 0.05 * tilt } }

/** All corners but one are marked. */
internal class Missing(val ps: List<P>, val ask: Int, override val tilt: Double, val skin: Skin, val words: String? = null) : Q(Fam.MISSING, cost(ps.size, wholeCorners(ps).any { it > 180 }, wholeCorners(ps)[ask] > 180, tilt), wholeCorners(ps)[ask], bugs(wholeCorners(ps), ask)) {
    val n = ps.size; val cs = wholeCorners(ps); val rest: Int = cs.sum() - cs[ask]; val truth: Int = cs[ask]; override val stage = 2; val dent: Boolean get() = truth > 180
    override fun say(depth: Int) = words ?: if (dent) "This corner points in. How big is it, measured 'inside' the ${skin.what}?" else "How big is the corner marked '?'"
    override val sum get() = "${insideTotal(n)}° − $rest° = $truth°"
    override val hints = listOf("What do all $n inside corners make together?", if (n == 4) "One cut makes two pieces: what does each 'piece' make?" else CUT, "Take away the corners you know.")
    companion object { fun cost(n: Int, dent: Boolean, asked: Boolean, tilt: Double) = 0.25 + 0.07 * (n - 4) + dent.x(0.10) + asked.x(0.10) + 0.05 * tilt
        fun bugs(cs: List<Int>, ask: Int): Map<String, Any?> { val n = cs.size; val rest = cs.sum() - cs[ask]; return mapOf(Bug.MIDDLE to above(180 * n - rest), Bug.CUTS to above(180 * (n - 3) - rest), Bug.ALWAYS to above(360 - rest), Bug.DENT to if (cs[ask] > 180) 360 - cs[ask] else null) } } }

/** How far someone turns, going once round. [times] above 1: round a copy that many times as big. [last]: all turns but one are told. */
internal class TurnTotal(val ps: List<P>, val times: Int, val last: Boolean, override val tilt: Double, val skin: Skin) : Q(Fam.TURN, cost(ps.size, times, last, wholeTurns(ps).any { it < 0 }, tilt), if (last) wholeTurns(ps)[0] else 360, bugs(ps.size, if (last) 360 - wholeTurns(ps)[0] else 0)) {
    val n = ps.size; val ts = wholeTurns(ps); val rest = 360 - ts[0]; override val stage = if (last) 2 else 1; private val who = if (skin == Skin.ISLAND) "boat" else "ant"
    override fun say(depth: Int) = if (last) "Home again, the $who faces as it 'began'. How big is the turn '?'" else if (times > 1) "Once round this one, '$times times' as big: how far does the $who 'turn'?"
        else if (depth <= 1) "Once round this ${skin.what}: how far does the $who 'turn' in all?" else "The $who goes once round and is home. How far has it 'turned'?"
    override val sum get() = if (last) "360° − ($restLine) = ${ts[0]}°" else added(ts) + " = 360°"
    private val restLine get() = added(ts.drop(1))
    override val hints = if (last) listOf("Which way does it face at the start, and which way at 'home'?", "How far has it turned in 'all'?", if (ts.any { it < 0 }) "One turn goes the 'other' way, so it gives some back." else "Take away the turns you know.") else listOf("Go round with your finger, always pointing the way it 'faces'.", "Where do you point when you are home?", if (times > 1) "Do longer sides change the 'turns'?" else "If the shape shrinks to a dot, what is left of the 'turning'?")
    companion object { fun cost(n: Int, times: Int, last: Boolean, dent: Boolean, tilt: Double) = if (last) 0.25 + 0.05 * (n - 3) + dent.x(0.15) + 0.05 * tilt else 0.10 + 0.02 * (n - 3) + (times > 1).x(0.05) + 0.05 * tilt
        fun bugs(n: Int, rest: Int) = mapOf(Bug.GROWS to above(insideTotal(n) - rest), Bug.MIDDLE to above(180 * n - rest)) } }

/** Something real with equal sides and equal corners. */
internal class Neat(val n: Int, val name: String, val life: Life?) { companion object {
    private val ALL = listOf(Neat(8, "a stop sign", Life.TRAVEL), Neat(12, "the edge of a ₹20 coin", Life.MONEY), Neat(6, "a Webb telescope mirror", Life.SCIENCE), Neat(6, "a cell in a honeycomb", Life.NATURE), Neat(6, "a steel nut", Life.BUILD), Neat(6, "a slab of chikki", Life.COOKING))
    /** A real thing with [n] equal sides from what they care about, or a plain one. */
    fun of(n: Int, w: World, rng: Random): Neat { val fit = ALL.filter { it.n == n }; if (fit.isEmpty()) return Neat(n, listOf("a tile", "a lamp shade", "a plate").random(rng), null); val l = w.pick(rng, fit.mapNotNull { it.life }); return fit.first { it.life == l } } } }
/** One corner of a neat shape, all sides and corners equal; or its number of sides, from one corner. */
internal class NeatCorner(val n: Int, val find: Boolean, val words: Boolean, val thing: Neat, override val tilt: Double) : Q(Fam.REGULAR, cost(n, find, words), if (find) n else 180 - 360 / n,
    if (find) mapOf(Bug.SWAP to (360 / (180 - 360 / n)).takeIf { 360 % (180 - 360 / n) == 0 && it >= 3 }) else mapOf(Bug.SWAP to 360 / n, Bug.MIDDLE to 180)) {
    val inside = 180 - 360 / n; val outside = 360 / n; override val stage = if (find) 3 else 2; override val unit get() = if (find) "sides" else "°"
    override fun say(depth: Int) = if (find) (if (words) "All its sides are equal, and all its inside corners are '$inside°'. How many sides has it?" else "Every corner is '$inside°', and every side is equal. How many sides?")
        else "${thing.name.replaceFirstChar { it.uppercase() }} has $n equal ${if (words) "sides and $n equal " else ""}corners. How big is one ${if (words) "corner " else ""}'inside'?"
    override val sum get() = if (find) "360 ÷ (180 − $inside) = $n" else "180° − 360° ÷ $n = $inside°"
    override val hints = if (find) listOf("How far do you 'turn' at each corner?", "How many of those turns make one full turn?") else listOf("Do you want the corner 'inside', or the turn outside?", "$n equal turns make one full turn: how big is each?", "What do inside and outside make 'together'?")
    companion object { fun cost(n: Int, find: Boolean, words: Boolean) = 0.25 + (n !in setOf(3, 4, 6)).x(0.10) + (n > 12).x(0.10) + find.x(0.20) + words.x(0.10); val SIZES = listOf(3, 4, 5, 6, 8, 9, 10, 12, 15, 18, 20, 24, 30, 36) } }

/** Regular tiles round one post, one of them not yet laid: how wide is the gap, or how many sides has the tile that fills it? */
internal class Post(val laid: List<Int>, val out: Int, val sides: Boolean, override val tilt: Double) : Q(Fam.POST, cost(laid, out, sides, tilt), if (sides) out else wholeCorner(out)!!, bugs(laid, sides)) {
    val gap = wholeCorner(out)!!; val cs = laid.map { wholeCorner(it)!! }; override val stage = if (sides) 3 else 2; override val unit get() = if (sides) "sides" else "°"
    override fun say(depth: Int) = if (sides) "Each tile has equal corners. How many sides has the 'missing' one?" else "Each tile has equal corners. How wide is the 'gap' at the post?"
    override val sum get() = "360° − " + (if (cs.toSet().size == 1 && cs.size > 1) "${cs.size} × ${cs[0]}°" else cs.joinToString(" − ") { "$it°" }) + " = $gap°" + if (sides) ": $out sides" else ""
    override val hints = listOf("What must all the corners at one post make?", "How big is one corner of each tile you see?", if (sides) "Which tile has a corner as wide as the gap?" else "Take them all away from a full turn.")
    companion object { fun cost(laid: List<Int>, out: Int, sides: Boolean, tilt: Double) = 0.35 + sides.x(0.10) + laid.any { it !in setOf(3, 4, 6) }.x(0.10) + (out !in setOf(3, 4, 6, 12)).x(0.10) + 0.05 * tilt
        /** Someone who takes 360 ÷ n for the inside corner. */
        fun bugs(laid: List<Int>, sides: Boolean): Map<String, Any?> { val g = 360 - laid.sumOf { 360 / it }; return mapOf(Bug.SWAP to if (g <= 0 || g >= 360) null else if (!sides) g else if (360 % g == 0 && 360 / g >= 3) 360 / g else null) } } }

/** Shapes with equal sides whose corners are not all equal. */
internal enum class Frame { LEAN, HOUSE, BOWTIE }
internal class EqualSides(val frame: Frame, val a: Int, val top: Boolean, val ticks: Boolean, override val tilt: Double) : Q(Fam.SIDES, cost(frame, ticks, tilt), truth(frame, a, top), mapOf(Bug.EQUAL to wrong(frame))) {
    val n = when (frame) { Frame.LEAN -> 4; Frame.HOUSE -> 5; Frame.BOWTIE -> 6 }; val truth = truth(frame, a, top); override val stage = 2
    /** The outline, sides 1 long, and which corner is asked. */
    val ps: List<P>; val ask: Int
    init { val up = 0.8660254037844386
        when (frame) { Frame.LEAN -> { ps = P.polar(1.0, a.toDouble()).let { s -> listOf(P.O, P(1, 0), P(1, 0) + s, s) }; ask = 1 }
            Frame.HOUSE -> { ps = listOf(P(0, 0), P(1, 0), P(1, 1), P(0.5, 1 + up), P(0, 1)); ask = if (top) 3 else 2 }
            Frame.BOWTIE -> { ps = listOf(P(0, 0), P(0.5, -up), P(1, 0), P(1, 1), P(0.5, 1 + up), P(0, 1)); ask = if (top) 4 else 3 } } }
    override fun say(depth: Int) = when (frame) { Frame.LEAN -> "Four equal sticks lean over. How big is the corner marked '?'"; Frame.HOUSE -> "A triangle on a square, all 'five' sides equal. How big is '?'"; Frame.BOWTIE -> "A square and two triangles, all sides equal. How big is '?'" }
    override val sum get() = when (frame) { Frame.LEAN -> "180° − $a° = $truth°"; else -> if (top) "a corner of the triangle = 60°" else "90° + 60° = 150°" }
    /** What to keep: the sides were equal, the corners not. */
    val kept get() = when (frame) { Frame.LEAN -> "4 equal sides, but corners of $a° and ${180 - a}°"; Frame.HOUSE -> "5 equal sides, but corners of 90°, 150° and 60°"; Frame.BOWTIE -> "6 equal sides, but corners of 150° and 60°" }
    override val hints = if (frame == Frame.LEAN) listOf("The sides are equal, but must the 'corners' be?", "What do the two corners on one stick make together?") else listOf("The sides are equal, but must the 'corners' be?", if (top) "Which shape does this corner belong to?" else "Which 'two' shapes meet at this corner?")
    companion object { fun cost(f: Frame, ticks: Boolean, tilt: Double) = (when (f) { Frame.LEAN -> 0.30; Frame.HOUSE -> 0.45; Frame.BOWTIE -> 0.50 }) + (!ticks).x(0.10) + 0.05 * tilt
        fun truth(f: Frame, a: Int, top: Boolean) = if (f == Frame.LEAN) 180 - a else if (top) 60 else 150
        fun wrong(f: Frame) = when (f) { Frame.LEAN -> 90; Frame.HOUSE -> 108; Frame.BOWTIE -> 120 } } }

/** Which tiles cover a floor, all copies of one? Never asked about other uneven tiles of five sides or more: few of them work, and it is hard to tell. */
internal enum class Kind13 { REGULAR, THREE, FOUR, DENTED, HOUSE }
internal class Pave(val kind: Kind13, val n: Int, val ps: List<P>, val why: Boolean, override val tilt: Double) : Q(Fam.PAVE, cost(kind, why, tilt), if (covers(kind, n)) "yes" else "no", mapOf(Bug.NEAT to if (kind != Kind13.REGULAR) "no" else if (why && covers(kind, n)) "yes neat" else "yes")) {
    val yes = covers(kind, n); override val stage = if (why) 3 else 2
    override fun say(depth: Int) = when (kind) { Kind13.REGULAR -> "All $n sides and corners are equal. Can copies 'cover' a floor?"; Kind13.THREE -> "No two sides of this tile are equal. Can copies 'cover' a floor?"; Kind13.FOUR -> "Nobody wants this crooked tile. Can copies 'cover' a floor?"
        Kind13.DENTED -> "This tile has a dent. Can copies of it 'cover' a floor?"; Kind13.HOUSE -> "Two upright walls and a roof. Can copies of it 'cover' a floor?" }
    override val choices get() = listOf("yes" to "It covers", "no" to "It can't")
    /** Reasons to choose from once the answer is right: the first one is the true reason. */
    val reasons: List<Pair<String, String>> = when { kind == Kind13.REGULAR && yes -> listOf("fits" to "Its corner goes into 360° exactly", "neat" to "All its sides are equal", "few" to "It has only a few sides"); kind == Kind13.REGULAR -> listOf("fits" to "Its corner does not go into 360°", "neat" to "Its sides are all equal", "few" to "It has too many sides")
        kind == Kind13.THREE -> listOf("fits" to "Its corners, each used twice, make 360°", "neat" to "It has straight sides", "few" to "It has only a few sides"); else -> listOf("fits" to "Its four corners make 360°", "neat" to "It has straight sides", "few" to "It has only a few sides") }
    override val sum get() = when (kind) { Kind13.REGULAR -> { val c = cornerOf(n); val m = (360 / c + 1e-9).toInt(); val each = if (wholeCorner(n) != null) "${wholeCorner(n)}°" else "about ${Math.round(c)}°"; if (yes) "$m × $each = 360°" else "$m × $each leaves ${if (wholeCorner(n) != null) "" else "about "}${Math.round(360 - m * c)}° bare" }
        Kind13.THREE -> "2 × (" + wholeCorners(ps).joinToString(" + ") { "$it°" } + ") = 360°"; Kind13.HOUSE -> "4 feet × 90° = 360°"; else -> wholeCorners(ps).joinToString(" + ") { "$it°" } + " = 360°" }
    override val hints = listOf("What must all the corners at one post make?", if (kind == Kind13.REGULAR) "How big is one corner, and does it go into 360° 'exactly'?" else if (kind == Kind13.HOUSE) "What if two of them stand 'foot to foot'?" else "When a copy swings half round, which corner comes to the 'post'?")
    companion object { fun covers(k: Kind13, n: Int) = k != Kind13.REGULAR || n in setOf(3, 4, 6); fun cost(k: Kind13, why: Boolean, tilt: Double) = when (k) { Kind13.REGULAR -> 0.30; Kind13.THREE -> 0.40; Kind13.FOUR -> 0.45; Kind13.DENTED -> 0.60; Kind13.HOUSE -> 0.65 } + why.x(0.10) + 0.05 * tilt
        /** A tile with a roof: the left foot first, going round anticlockwise. Its roof may lean. */
        fun house(rng: Random): List<P> { val h = 0.5 + 0.4 * rng.nextDouble(); val r = 0.25 + 0.35 * rng.nextDouble(); return listOf(P(0, 0), P(1, 0), P(1.0, h), P(0.3 + 0.4 * rng.nextDouble(), h + r), P(0.0, h)) } } }

// ---------------------------------------------------------------------------------------------------- making them

internal object Make {
    /** An idea for a question: how hard it would be, and how to build it. */
    private class Idea(val family: String, val d: Double, val build: () -> Q)
    fun near(rng: Random, want: Double, w: World, only: Collection<String> = Fam.ALL): Q { val fams = only.toList(); val ideas = List(maxOf(24, 6 * fams.size)) { idea(fams[it % fams.size], rng, w) }
        val best = ideas.minOf { abs(it.d - want) }; return ideas.filter { abs(it.d - want) <= best + 0.05 }.random(rng).build() }
    fun one(family: String, rng: Random, want: Double, w: World = World()) = near(rng, want, w, listOf(family))
    /** A question of [family] that would show up the wrong rule [bug]. */
    fun catching(bug: String, family: String, rng: Random, want: Double, w: World = World()): Q { var q = one(family, rng, want, w); repeat(80) { if (bug in q.bugAnswers) return q; q = one(family, rng, want + (0.4 - want) * it / 80 + (rng.nextDouble() - 0.5) * it / 80, w) }; return q }

    private fun idea(f: String, rng: Random, w: World): Idea { val tilt = rng.nextDouble(); return when (f) {
        Fam.INSIDE -> { val n = if (rng.nextInt(3) == 0) rng.nextInt(9, 21) else rng.nextInt(4, 10); val find = rng.nextInt(3) == 0; val drawn = !find && n <= 10 && rng.nextInt(4) != 0; val dent = drawn && n in 4..8 && rng.nextInt(3) == 0
            Idea(f, InsideTotal.cost(n, find, drawn, dent, if (drawn) tilt else 0.0)) { InsideTotal(n, find, if (drawn) isle(n, rng, dent) else null, dent, if (drawn) tilt else 0.0, if (drawn) skinOf(w, rng) else Skin.TILE) } }
        Fam.MISSING -> { val n = rng.nextInt(4, 8); val dent = rng.nextInt(3) == 0; val ask = dent && rng.nextBoolean(); Idea(f, Missing.cost(n, dent, ask, tilt)) { missing(n, dent, ask, tilt, skinOf(w, rng), rng) } }
        Fam.TURN -> { val last = rng.nextInt(3) == 0; val n = if (last) rng.nextInt(3, 7) else rng.nextInt(3, 13); val times = if (!last && rng.nextInt(3) == 0) rng.nextInt(2, 6) else 1; val dent = last && n >= 4 && rng.nextInt(3) == 0; Idea(f, TurnTotal.cost(n, times, last, dent, tilt)) { turning(n, times, last, dent, tilt, skinOf(w, rng), rng) } }
        Fam.REGULAR -> { val n = NeatCorner.SIZES.random(rng); val find = rng.nextInt(3) == 0; val words = n > 12 && !find || rng.nextInt(3) == 0; Idea(f, NeatCorner.cost(n, find, words)) { NeatCorner(n, find, words, Neat.of(n, w, rng), if (words) 0.0 else tilt) } }
        Fam.POST -> { val set = SETS.random(rng); val i = rng.nextInt(set.size); val laid = (set.take(i) + set.drop(i + 1)).shuffled(rng); val sides = rng.nextBoolean(); Idea(f, Post.cost(laid, set[i], sides, tilt)) { Post(laid, set[i], sides, tilt) } }
        Fam.SIDES -> { val fr = Frame.entries.random(rng); val ticks = rng.nextInt(3) != 0; Idea(f, EqualSides.cost(fr, ticks, tilt)) { EqualSides(fr, listOf(50, 55, 60, 65, 70, 75, 105, 110, 115, 120).random(rng), rng.nextBoolean(), ticks, tilt) } }
        else -> { val k = if (rng.nextInt(2) == 0) Kind13.REGULAR else Kind13.entries.random(rng); val why = k != Kind13.HOUSE && rng.nextInt(3) == 0; Idea(f, Pave.cost(k, why, tilt)) { pave(k, why, tilt, rng) } } } }

    /** Of a few outlines the one whose corners stand furthest apart, so that every number has room. */
    private fun airy(n: Int, dent: Boolean, rng: Random) = List(12) { isle(n, rng, dent) }.maxBy { p -> p.indices.minOf { i -> (0 until i).minOfOrNull { j -> p[i] far p[j] } ?: 1e9 } / reach(p) }
    fun missing(n: Int, dent: Boolean, askDent: Boolean, tilt: Double, skin: Skin, rng: Random): Missing { val ps = airy(n, dent, rng); val cs = wholeCorners(ps); val fit = cs.indices.filter { (cs[it] > 180) == askDent }; return Missing(ps, fit.random(rng), tilt, skin) }
    fun turning(n: Int, times: Int, last: Boolean, dent: Boolean, tilt: Double, skin: Skin, rng: Random): TurnTotal { val ps = airy(n, dent, rng); val ts = wholeTurns(ps)
        // The boat starts just after the corner that is asked, so that one comes last. A turn back is always told.
        val fit = ps.indices.filter { ts[it] > 0 }; fun side(i: Int) = ps[i] far ps[(i + 1) % n]
        val long = fit.maxOf(::side); val at = fit.filter { side(it) > 0.55 * long }.random(rng); return TurnTotal(ps.indices.map { ps[(it + at) % n] }, times, last, tilt, skin) }
    fun pave(k: Kind13, why: Boolean, tilt: Double, rng: Random, n: Int = rng.nextInt(3, 13)): Pave = when (k) { Kind13.REGULAR -> Pave(k, n, regular(n), why, tilt); Kind13.THREE -> Pave(k, 3, uneven(rng), why, tilt); Kind13.FOUR -> Pave(k, 4, uneven4(rng), why, tilt); Kind13.DENTED -> Pave(k, 4, isle(4, rng, dent = true), why, tilt); Kind13.HOUSE -> Pave(k, 5, Pave.house(rng), why, tilt) }
    private fun uneven(rng: Random): List<P> { repeat(40) { val ps = isle(3, rng); val cs = wholeCorners(ps); if (cs.toSet().size == 3 && cs.min() >= 30) return ps }; return listOf(P(0, 0), P(4, 0), P(1, 3)) }
    /** No two corners the same, so it is no neat shape in disguise. */
    fun uneven4(rng: Random): List<P> { repeat(40) { val ps = isle(4, rng); val cs = wholeCorners(ps); if (cs.toSet().size == 4 && cs.min() >= 55 && (0..1).all { abs(cs[it] + cs[it + 1] - 180) > 8 }) return ps }; return crooked(listOf(75, 95, 85, 105), rng) }
    /** Someone holding [bug] would be caught by a question about this. */
    fun familyFor(bug: String) = when (bug) { Bug.GROWS -> Fam.TURN; Bug.MIDDLE, Bug.CUTS, Bug.ALWAYS -> Fam.INSIDE; Bug.SWAP -> Fam.REGULAR; Bug.EQUAL -> Fam.SIDES; Bug.DENT -> Fam.MISSING; else -> Fam.PAVE }
}
/** Turned, so that which way is up says nothing. */
internal fun List<P>.turnedBy(d: Double) = map { spin(it, P.O, d) }
