package org.navgurukul.geometry.g22

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Problem
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random

// The questions. Every number shown is worked out here. Quoted words take their colour from the side they speak of: 'a:', 'b:' and 'c:' (see tinted).

/** One question. [slips] is what each wrong rule would make of it. */
internal sealed class Q(final override val family: String, difficulty: Double, final override val answer: String, slips: Map<String, String>, /** How deep it goes. */ val stage: Int) : Problem {
    final override val difficulty = difficulty.coerceIn(0.0, 1.0)
    final override val bugAnswers = slips.filterValues { it != answer }
    /** For a choice: what is reported, and what the button says. Empty when the answer is typed or tapped on the figure. */
    open val choices: List<Pair<String, String>> get() = emptyList()
    abstract fun say(depth: Int): String
    /** What the figure shows after the answer, in words: what was said, and what is true. */
    abstract fun told(given: String): String
    /** The same in signs. */
    abstract val sum: String
    abstract val hints: List<String>
    open val drawn: Boolean get() = true
}
/** A question whose answer is a number, typed. [square] is the square of the true answer. */
internal sealed class NumberQ(family: String, difficulty: Double, val square: Double, private val slip: Map<String, Double>, stage: Int, /** False when only the very number will do. */ private val rounds: Boolean = true) :
    Q(family, difficulty, square.roundToInt().let { if (abs(square - it) < 1e-9) side(it) else num(sqrt(square)) }, slip.filterValues { abs(it - sqrt(square)) > 0.06 }.mapValues { num(it.value) }, stage) {
    open val unit: String get() = ""
    /** What was typed, in the form answers have; null when it cannot be read, which is never wrong. */
    fun hear(text: String): String? { val v = read(text) ?: return null; val t = sqrt(square)
        if (if (rounds && !isWhole) near(v, square) else abs(v - t) < 1e-6) return answer
        return bugAnswers.entries.firstOrNull { abs(slip.getValue(it.key) - v) <= if (slip.getValue(it.key) % 1.0 == 0.0) 1e-6 else 0.051 }?.value ?: num(v, 2) }
    /** What to say, instead of counting it wrong, when the idea was right and only the writing falls short: 12 or 11.6 for √136. Null for a real answer, right or wrong. */
    open fun again(text: String): String? { val v = read(text) ?: return null; if (!rounds || isWhole || mistaken(text)) return null; val t = sqrt(square)
        return if (v % 1.0 == 0.0 && abs(v - t) <= 0.5 || abs(v - t) <= 0.1 + 1e-9) "Very close! Give one 'decimal', or keep the √." else null }
    /** It is the answer, or just what a wrong rule gives. */
    protected fun mistaken(text: String) = hear(text).let { it == answer || it in bugAnswers.values }
    private val isWhole get() = abs(sqrt(square) - Math.rint(sqrt(square))) < 1e-9
    protected val shown get() = answer + if (isWhole) "" else if ('√' in answer) " ≈ ${num(sqrt(square))}" else ""
}

/** The side facing the square corner, on a figure that may be turned or lie inside a bigger one. The letters: the square corner, the end of the short side, the end of the longer one. */
internal class LongSide(val a: Int, val b: Int, val inside: Inside, val tilted: Boolean, val level: Boolean, val letters: String) : Q(Fam.SIDE, 0.05 + (if (tilted) 0.15 else 0.0) + (if (level) 0.15 else 0.0) + (if (inside != Inside.ALONE) 0.15 else 0.0),
    pair(letters[1], letters[2]), mapOf(Bug.WRONG to pair(letters[0], letters[2])), 2) {
    enum class Inside { ALONE, BOX, ROOF }
    val sides = listOf(pair(letters[0], letters[1]), pair(letters[0], letters[2]), pair(letters[1], letters[2]))
    override fun say(depth: Int) = (if (inside == Inside.ALONE) "" else "Look at the shaded triangle. ") + if (depth <= 1) "Which side 'faces' the square corner? Tap it." else if (inside == Inside.ALONE) "Tap the 'hypotenuse' of this triangle." else "Tap its 'hypotenuse'."
    override fun told(given: String) = if (given == answer) "Yes. '${letters[0]}' is the square corner, and '$answer' faces it." else "'$given' touches the square corner '${letters[0]}'. '$answer' faces it, and is the longest."
    override val sum get() = "'c:$answer' is the hypotenuse"
    override val hints get() = listOf("Find the little square mark. Which corner is square?", "Two sides touch that corner. Which one does not?")
    companion object { fun pair(x: Char, y: Char) = if (x < y) "$x$y" else "$y$x" }
}

/** Two of the three squares are known, by what they hold. */
internal class ThirdSquare(val p: Int, val q: Int, val small: Boolean, override val drawn: Boolean, plain: Boolean = false) : NumberQ(Fam.SQUARE, 0.15 + (if (small) 0.20 else 0.0) + if (drawn) 0.0 else 0.10,
    ((if (small) q - p else p + q).toDouble()).let { it * it }, if (plain) emptyMap() else if (small) mapOf(Bug.ALWAYS to (p + q).toDouble()) else mapOf(Bug.WRONG to abs(q - p).toDouble()), 2, rounds = false) {
    val missing = if (small) q - p else p + q
    /** What the squares on the two short sides hold, and the one on the long side. */
    val holds = if (small) Triple(p, missing, q) else Triple(p, q, missing)
    override fun say(depth: Int) = if (drawn) "The corner is square. How much does the 'empty' tray hold?" else if (small) "At a square corner the big tray holds 'c:$q', one holds 'a:$p'. The other?" else "Trays of 'a:$p' and 'b:$q' meet at a square corner. How much does the one across hold?"
    override fun told(given: String) = (if (given == answer) "Yes. " else "Not $given. ") + if (small) "The big one holds both, so take one away: '$missing'." else "The one facing the corner holds both: '$missing'."
    override val sum get() = if (small) "'c:$q' − 'a:$p' = 'b:$missing'" else "'a:$p' + 'b:$q' = 'c:$missing'"
    override val hints get() = listOf("Which tray faces the square corner?", "That one holds just what the other two hold together.")
}

/** Two sides meet at a square corner: how long is the third? */
internal class ThirdLong(val a: Int, val b: Int, val text: String?, override val unit: String, val tilted: Boolean, private val by: Int = 1) : NumberQ(Fam.LONG, 0.25 + (if (isSquare(a * a + b * b)) 0.0 else 0.15) + (if (tilted && text == null) 0.10 else 0.0) + if (text != null) 0.10 else 0.0,
    (a * a + b * b).toDouble(), Slip.long(a.toDouble(), b.toDouble()), 2) {
    override val drawn get() = text == null
    /** A story told in east and north: its figure must lie as a map does, the 'b' leg east and the 'a' leg north. */
    val map get() = text != null && "north" in text
    /** The turn of the road, the end of the 'a' leg, the end of the 'b' leg (where the ride began). */
    fun onMap() = listOf(P.O, P(0, a), P(-b, 0))
    private val n = a * a + b * b
    override fun say(depth: Int) = text ?: if (depth >= 3) "Two sides are 'a:$a' and 'b:$b', with a square corner between. The third?" else "How long is the side that 'faces' the square corner?"
    override fun told(given: String) = when { given == answer -> "Yes. Its square holds both: 'c:$n'. So it is '$shown'."
        given == bugAnswers[Bug.ADD] -> "$given is the way round, along both sides. Straight across is '$shown'."
        given == bugAnswers[Bug.STOP] -> "$given is what its 'square' holds. The side itself is '$shown'."
        given == bugAnswers[Bug.HALF] -> "Half of $n is not its side: $given × $given is far more. It is '$shown'."
        (read(given) ?: 0.0) <= b -> "It must be longer than $b, for it faces the square corner: '$shown'."
        else -> "The squares say 'c:$n'. So the side is '$shown'." }
    override val sum get() = "'a:${a * a}' + 'b:${b * b}' = 'c:$n'"
    override val hints get() = listOf("Which side faces the square corner: one you know, or the one you want?", "Of the three squares, which one is missing?")
}

/** The long side is known, and one of the others. */
internal class ThirdShort(val c: Int, val a: Int, val text: String?, override val unit: String, val tilted: Boolean) : NumberQ(Fam.SHORT, 0.35 + (if (isSquare(c * c - a * a)) 0.0 else 0.15) + (if (tilted && text == null) 0.10 else 0.0) + if (text != null) 0.10 else 0.0,
    (c * c - a * a).toDouble(), Slip.short(c.toDouble(), a.toDouble()), 2) {
    override val drawn get() = text == null
    /** A story told in north and east: its figure must lie as a map does, the 'a' leg north and the missing leg east. */
    val map get() = text != null && "north" in text
    /** The turn of the road, the end of the 'a' leg (where the road began), the end of the missing leg. */
    fun onMap() = listOf(P.O, P(0, -a), P(sqrt((c * c - a * a).toDouble()), 0.0))
    private val n = c * c - a * a
    override fun say(depth: Int) = text ?: if (depth >= 3) "The long side is 'c:$c', another is 'a:$a', and one corner is square. The third?" else "The corner is square. How long is the side with no number?"
    override fun told(given: String) = when { given == answer -> "Yes. 'c:$c' is the long one, so take away: '$n' is left. It is '$shown'."
        given == bugAnswers[Bug.ALWAYS] -> "$given is longer than the 'c:long side', $c. Take away instead: '$shown'."
        given == bugAnswers[Bug.ADD] -> "$given and $a would lie flat along the $c. With a corner it is '$shown'."
        given == bugAnswers[Bug.STOP] -> "$given is what its 'square' holds. The side itself is '$shown'."
        (read(given) ?: 0.0) == c.toDouble() -> "It must be shorter than 'c:$c', the side facing the corner. It is '$shown'."
        (read(given) ?: 0.0) > c -> "Nothing here is longer than 'c:$c', the side facing the corner. It is '$shown'."
        else -> "'c:${c * c}' less 'a:${a * a}' leaves '$n'. So the side is '$shown'." }
    override val sum get() = "'c:${c * c}' − 'a:${a * a}' = 'b:$n'"
    override val hints get() = listOf("Do you already know the side that faces the square corner?", "The biggest square holds the other two: which one is missing?")
}

/** How wide a square tray is, when all we know is what it holds. */
internal class NameRoot(val n: Int, val form: Form) : NumberQ(Fam.ROOT, 0.20 + (if (n > 50) 0.15 else 0.0) + (if (form == Form.TENTH) 0.10 else if (form == Form.WHOLE) -0.05 else 0.0),
    when (form) { Form.WHOLE -> n.toDouble(); Form.BETWEEN -> low(n).toDouble().let { it * it }; Form.TENTH -> (Math.round(sqrt(n.toDouble()) * 10) / 10.0).let { it * it } }, mapOf(Bug.HALF to n / 2.0), 2, rounds = false) {
    enum class Form { WHOLE, BETWEEN, TENTH }
    val low = low(n); val true_ = sqrt(n.toDouble())
    /** For a tenth, everything within half a tenth of the true width is right. */
    fun heard(text: String): String? { val v = read(text) ?: return null; return if (form == Form.TENTH && near(v, n.toDouble())) answer else hear(text) }
    /** The true width instead of the whole number under it, or a whole number where a tenth is asked: no mistake about the root. */
    override fun again(text: String): String? { val v = read(text) ?: return null; if (mistaken(text)) return null
        return when (form) { Form.WHOLE -> null; Form.BETWEEN -> if (near(v, n.toDouble()) && v % 1.0 != 0.0) "Yes, it is that wide. So how many 'whole' hands fit?" else null
            Form.TENTH -> if (v % 1.0 == 0.0 && abs(v - true_) <= 0.5) "Close! Now give it to one 'tenth'." else null } }
    override fun say(depth: Int) = when (form) { Form.WHOLE -> if (depth >= 3) "What is '√$n'?" else "A square tray holds '$n' ladles. How many hands wide is it?"
        Form.BETWEEN -> if (depth >= 3) "'√$n' lies between two whole numbers. Which is the 'smaller' one?" else "A square tray holds '$n' ladles. How many 'whole' hands fit across it?"
        Form.TENTH -> if (depth >= 3) "Write '√$n' to the nearest tenth." else "A square tray holds '$n' ladles. How wide is it, to the nearest tenth?" }
    override fun told(given: String): String { val g = read(given) ?: 0.0; val made = num(g * g, 1)
        return if (given == answer) when (form) { Form.WHOLE -> "Yes: $low × $low = '$n'."; Form.BETWEEN -> "Yes: $low hands hold ${low * low}, and ${low + 1} hold ${(low + 1) * (low + 1)}."; Form.TENTH -> "Yes: $answer × $answer is ${num(square, 2)}, close to '$n'." }
        else if (given == bugAnswers[Bug.HALF]) "Half is not the side: $given hands wide would hold '$made'." + (if (form == Form.BETWEEN) " '$low' hands hold ${low * low}." else " It is '$answer'.") else "$given hands wide would hold '$made', not $n. " + if (form == Form.BETWEEN) "'$low' hands hold ${low * low}: just under." else "It is '$answer'." }
    override val sum get() = when (form) { Form.WHOLE -> "'√$n' = $low"; Form.BETWEEN -> "$low < '√$n' < ${low + 1}"; Form.TENTH -> "'√$n' ≈ $answer" }
    override val hints get() = listOf("Try a width: 5 hands wide holds 5 × 5 ladles.", "Which number, times itself, comes near to $n?")
    companion object { fun low(n: Int) = sqrt(n + 1e-9).toInt() }
}

/** Three lengths: is the corner facing the longest square, narrower, wider, or do they never close? */
internal class CornerKind(val x: Double, val y: Double, val z: Double, private val lone: Boolean = true) : Q(Fam.KIND, 0.40 + (if (Corner.of(x, y, z) == Corner.SQUARE) 0.0 else 0.10) + (if (Corner.of(x, y, z) == Corner.NEVER) 0.15 else 0.0), Corner.of(x, y, z), if (Corner.of(x, y, z).let { it == Corner.NARROW || it == Corner.WIDE }) mapOf(Bug.NOFIT to Corner.NEVER, Bug.NOCORNER to Corner.SQUARE) else emptyMap(), 3) {
    private val s = listOf(x, y, z).sorted(); val a = s[0]; val b = s[1]; val c = s[2]
    override val choices get() = listOf(Corner.NARROW to "Narrower than square", Corner.SQUARE to "Square", Corner.WIDE to "Wider than square", Corner.NEVER to "They cannot close")
    override fun say(depth: Int) = "Three sticks: ${num(x)}, ${num(y)}, ${num(z)}. Close them: the corner facing the 'c:${num(c)}' is…"
    override fun told(given: String) = (if (given == answer) "Yes. " else "") + when (answer) { Corner.NEVER -> "${num(a)} and ${num(b)} together ${if (a + b < c - 1e-9) "do not even reach" else "just lie along"} ${num(c)}."; Corner.SQUARE -> "The squares match, so the corner is 'square'."
        Corner.NARROW -> "They close. The two squares hold 'more', so the corner is 'narrower'."; else -> "They close. The two squares hold 'less', so the corner is 'wider'." }
    override val sum get() = if (answer == Corner.NEVER) "${num(a)} + ${num(b)} ${if (a + b < c - 1e-9) "<" else "="} ${num(c)}" else "'a:${num(a * a, 2)}' + 'b:${num(b * b, 2)}' ${if (answer == Corner.SQUARE) "=" else if (answer == Corner.NARROW) ">" else "<"} 'c:${num(c * c, 2)}'"
    override val hints get() = listOf("Do the two shorter ones reach across the longest?", "If the corner were square, what would the squares do?")
}

/** Two sides and a corner that is not square: is the third side under, exactly or over what the squares say? */
internal class OffSquare(val a: Int, val b: Int, val deg: Int, val unit: String, val tilted: Boolean) : Q(Fam.KIND, 0.50, if (deg < 90) UNDER else OVER, mapOf(Bug.NOCORNER to EXACT), 3) {
    val root = sqrt((a * a + b * b).toDouble()).roundToInt()
    val across get() = Trio.across(a.toDouble(), b.toDouble(), deg.toDouble())
    override val choices get() = listOf(UNDER to "Under $root", EXACT to "Exactly $root", OVER to "Over $root")
    override fun say(depth: Int) = "The corner is $deg°, not square. The side that faces it is…"
    override fun told(given: String) = (if (given == answer) "Yes. " else "") + "A 'square' corner gives $root. This one is ${if (deg < 90) "'narrower'" else "'wider'"}, so it is about ${num(across)}."
    override val sum get() = "'a:${a * a}' + 'b:${b * b}' ${if (deg < 90) ">" else "<"} 'c:${num(across * across, 0)}'"
    override val hints get() = listOf("For which corner would it be exactly $root?", "Push that corner ${if (deg < 90) "in" else "open"}. What does the far side do?")
    companion object { const val UNDER = "under"; const val EXACT = "exactly"; const val OVER = "over" }
}

/** The height of a roof with two equal sides: one new line makes a square corner. */
internal class Roof(val s: Int, val base: Int) : NumberQ(Fam.STEPS, 0.60 + if (isSquare(s * s - base * base / 4)) 0.0 else 0.10, (s * s - base * base / 4).toDouble(),
    mapOf(Bug.ADD to s - base / 2.0, Bug.ALWAYS to sqrt(s * s + base * base / 4.0)), 3) {
    private val h = base / 2; private val n = s * s - h * h
    override fun say(depth: Int) = "Both slopes are 'c:$s'. How high is the top above the base?"
    override fun told(given: String) = when (given) { answer -> "Yes. The height cuts the base in two: 'a:$h' each. So it is '$shown'."; bugAnswers[Bug.ALWAYS] -> "$given is longer than the slope 'c:$s', and the height cannot be. It is '$shown'."; else -> "The height lands in the middle, 'a:$h' from each end. So it is '$shown'." }
    override val sum get() = "'c:${s * s}' − 'a:${h * h}' = 'b:$n'"
    override val hints get() = listOf("Is there a square corner? Can one new line make one?", "The new line falls in the middle of the base.")
}
/** From corner to far corner, right through a box: twice across. */
internal class BoxThrough(val l: Int, val w: Int, val h: Int) : NumberQ(Fam.STEPS, 0.60 + if (isSquare(l * l + w * w + h * h)) 0.0 else 0.10, (l * l + w * w + h * h).toDouble(), mapOf(Bug.ADD to (l + w + h).toDouble(), Bug.DOUBLE to sqrt(2.0 * (l + w + h)), Bug.STOP to (l * l + w * w + h * h).toDouble()), 3) {
    private val n = l * l + w * w + h * h; val floor = l * l + w * w
    override fun say(depth: Int) = "How long a stick just fits in this box, from corner to 'far' corner?"
    override fun told(given: String) = (if (given == answer) "Yes. " else if (given == bugAnswers[Bug.ADD]) "$given would go along the edges. " else "") + "Across the floor '√$floor', then up: '$shown'."
    override val sum get() = "'a:${l * l}' + 'a:${w * w}' + 'b:${h * h}' = 'c:$n'"
    override val hints get() = listOf("First go across the floor of the box.", "That line and the edge going up meet at a square corner.")
}

/** Four shutters in a square opening: how much light is left? */
internal class LightLeft(val a: Int, val b: Int) : NumberQ(Fam.LIGHT, 0.55, (a * a + b * b).toDouble().let { it * it }, emptyMap(), 3, rounds = false) {
    val light = a * a + b * b
    override fun say(depth: Int) = "Each shutter is $a by $b. How many squares of 'light' do the four leave?"
    override fun told(given: String) = (if (given == answer) "Yes. " else "") + "Slide them together: two squares of light are left, 'a:${a * a}' and 'b:${b * b}'."
    override val sum get() = "${(a + b) * (a + b)} − ${2 * a * b} = 'c:$light'"
    override val hints get() = listOf("How big is the whole opening? How much do four shutters cover?", "Two shutters together make one $a by $b rectangle.")
}
/** The same with letters. */
internal class LightLetters(private val order: List<Int>) : Q(Fam.LIGHT, 0.70, "a² + b²", emptyMap(), 4) {
    override val choices get() = listOf("a² + b²", "2ab", "(a + b)²", "(a + b)² − ab").let { c -> order.map { c[it] to c[it] } }
    override fun say(depth: Int) = "How much 'light' do four 'a:a' by 'b:b' shutters leave, for any a and b?"
    override fun told(given: String) = (if (given == answer) "Yes. " else "") + "Slide them together: a square 'a:a' wide and a square 'b:b' wide are left."
    override val sum get() = "(a + b)² − 2ab = 'a:a²' + 'b:b²'"
    override val hints get() = listOf("Two shutters together make one a by b rectangle.", "Slide them. What shapes does the light take?")
}

internal object Make {
    fun one(r: Random, world: World, family: String): Q = when (family) {
        Fam.SIDE -> longSide(r); Fam.SQUARE -> square(r); Fam.LONG -> long(r, world); Fam.SHORT -> short(r, world); Fam.ROOT -> root(r); Fam.KIND -> if (r.nextInt(3) == 0) off(r) else kind(r)
        Fam.STEPS -> if (r.nextBoolean()) roof(r) else box(r); else -> if (r.nextInt(4) == 0) LightLetters((0..3).shuffled(r)) else light(r) }
    fun near(r: Random, want: Double, world: World): Q { val some = List(3) { Fam.ALL.map { f -> one(r, world, f) } }.flatten().shuffled(r); return some.sortedBy { abs(it.difficulty - want) }.take(5).random(r) }
    /** One in which [bug] would show. */
    fun showing(r: Random, world: World, bug: String): Q { val f = when (bug) { Bug.ALWAYS -> listOf(Fam.SHORT); Bug.NOCORNER -> listOf(Fam.KIND); Bug.NOFIT -> listOf(Fam.KIND); Bug.WRONG -> listOf(Fam.LONG); Bug.HALF -> listOf(Fam.ROOT); else -> listOf(Fam.LONG) }
        repeat(400) { val q = if (bug == Bug.NOCORNER) off(r) else if (bug == Bug.NOFIT) kind(r) else if (bug == Bug.HALF) root(r) else if (f[0] == Fam.SHORT) short(r, world, plain = true) else long(r, world, plain = true); if (bug in q.bugAnswers) return q }
        return when (bug) { Bug.ALWAYS -> ThirdShort(10, 6, null, "", true); Bug.NOCORNER -> OffSquare(6, 8, 60, "", true); Bug.NOFIT -> CornerKind(12.0, 18.0, 20.0); Bug.HALF -> NameRoot(30, NameRoot.Form.BETWEEN); else -> ThirdLong(5, 12, null, "", true) } }

    fun longSide(r: Random): LongSide { val b = r.nextInt(3, 13); val a = r.nextInt((0.4 * b + 0.999).toInt(), b + 1); val l = ("ABCDEFGHKLMNPQRST".toList().shuffled(r).take(3)).joinToString("")
        return LongSide(a, b, if (r.nextInt(5) < 2) LongSide.Inside.entries.drop(1).random(r) else LongSide.Inside.ALONE, r.nextInt(3) > 0, r.nextInt(3) == 0, l) }
    fun square(r: Random): ThirdSquare { while (true) { val p = r.nextInt(4, 80); val q = r.nextInt(4, 101); val small = r.nextBoolean(); val lo = minOf(p, q); val hi = maxOf(p, q); val legs = if (small) lo to hi - lo else lo to hi
        // The trays are drawn to size, so none may be too thin to see, and no two so alike that it looks like a mistake.
        if (hi - lo < 3 || legs.second < 4 || minOf(legs.first, legs.second) < 0.12 * maxOf(legs.first, legs.second)) continue; return if (small) ThirdSquare(lo, hi, true, r.nextInt(4) > 0) else if (r.nextBoolean()) ThirdSquare(lo, hi, false, r.nextInt(4) > 0) else ThirdSquare(hi, lo, false, r.nextInt(4) > 0) } }

    private val wide = listOf(Life.FARM, Life.TRAVEL, Life.BUILD, Life.SPORT, Life.PHONE, Life.ART)
    /** Sides that people meet: about half of them close to whole numbers. */
    private fun legs(r: Random, from: Int, to: Int, least: Double = 0.4): Pair<Int, Int> { if (r.nextInt(3) == 0) TRIPLES.flatMap { t -> (1..6).map { k -> t.first * k to t.second * k } }.filter { it.second in from..to && it.first >= least * it.second }.randomOrNull(r)?.let { return it }
        val b = r.nextInt(from, to + 1); return r.nextInt((least * b + 0.999).toInt().coerceAtMost(b), b + 1) to b }
    fun long(r: Random, world: World, plain: Boolean = false): ThirdLong { if (plain || r.nextInt(3) > 0) { val (a, b) = legs(r, 3, 20); return if (a == b) ThirdLong(a, b + 1, null, "", r.nextInt(3) > 0) else ThirdLong(a, b, null, "", r.nextInt(3) > 0) }
        val s = world.scene(world.pick(r, wide), r); val who = s.who
        fun q(a: Int, b: Int, unit: String, t: String) = ThirdLong(a, b, t, unit, false)
        return when (s.life) { Life.FARM -> legs(r, 6, 20).let { (a, b) -> q(10 * a, 10 * b, "m", "A rectangular field is 'b:${10 * b} m' by 'a:${10 * a} m'. How far is it corner to corner?") }
            Life.TRAVEL -> legs(r, 3, 20).let { (a, b) -> q(a, b, "km", "$who rides 'b:$b km' east, then 'a:$a km' north. How far is home, straight back?") }
            Life.BUILD -> legs(r, 3, 9).let { (a, b) -> q(a, b, "m", "$who's room is a rectangle, 'b:$b m' by 'a:$a m'. How far is it corner to corner?") }
            Life.PHONE -> legs(r, 14, 28, 0.55).let { (a, b) -> q(a, b, "cm", "A screen is 'b:$b cm' by 'a:$a cm'. What is its size, corner to corner?") }
            Life.SPORT -> legs(r, 9, 20, 0.45).let { (a, b) -> q(a, b, "m", "$who crosses a rectangular court, 'b:$b m' by 'a:$a m', corner to corner. How far?") }
            else -> legs(r, 12, 40).let { (a, b) -> q(a, b, "cm", "A rectangular cloth is 'b:$b cm' by 'a:$a cm'. How long is it corner to corner?") } } }
    fun short(r: Random, world: World, plain: Boolean = false): ThirdShort { fun pick(from: Int, to: Int): Pair<Int, Int> { if (r.nextInt(3) == 0) TRIPLES.flatMap { t -> (1..5).flatMap { k -> listOf(t.third * k to t.first * k, t.third * k to t.second * k) } }.filter { (c, a) -> c in from..to && a >= 0.3 * c && a <= 0.95 * c }.randomOrNull(r)?.let { return it }
            val c = r.nextInt(from, to + 1); return c to r.nextInt((0.3 * c + 0.999).toInt(), (0.95 * c).toInt() + 1) }
        if (plain || r.nextInt(3) > 0) { val (c, a) = pick(4, 25); return ThirdShort(c, a, null, "", r.nextInt(3) > 0) }
        val s = world.scene(world.pick(r, listOf(Life.FARM, Life.TRAVEL, Life.BUILD, Life.PHONE)), r); val who = s.who
        return when (s.life) { Life.FARM -> pick(6, 25).let { (c, a) -> ThirdShort(10 * c, 10 * a, "A rectangular field: one side 'a:${10 * a} m', corner to corner 'c:${10 * c} m'. The other side?", "m", false) }
            Life.TRAVEL -> pick(5, 25).let { (c, a) -> ThirdShort(c, a, "Home is 'c:$c km' in a straight line. By road 'a:$a km' north, then east: how far east?", "km", false) }
            Life.BUILD -> pick(4, 12).let { (c, a) -> ThirdShort(c, a, "A rectangular room: one side 'a:$a m', corner to corner 'c:$c m'. The other side?", "m", false) }
            else -> pick(10, 32).let { (c, a) -> ThirdShort(c, a, "A screen: one side 'a:$a cm', corner to corner 'c:$c cm'. How long is the other side?", "cm", false) } } }

    fun root(r: Random): NameRoot { val f = r.nextInt(8); if (f == 0) return NameRoot(r.nextInt(2, 13).let { it * it }, NameRoot.Form.WHOLE)
        while (true) { val n = r.nextInt(2, 151); if (!isSquare(n)) return NameRoot(n, if (f < 5) NameRoot.Form.BETWEEN else NameRoot.Form.TENTH) } }

    val TRIPLES = listOf(Triple(3, 4, 5), Triple(5, 12, 13), Triple(8, 15, 17), Triple(7, 24, 25), Triple(20, 21, 29))
    fun kind(r: Random): CornerKind { val form = r.nextInt(6); while (true) {
        val s = if (form == 0) TRIPLES.flatMap { t -> (1..6).map { k -> listOf(k * t.first, k * t.second, k * t.third) } }.filter { it[2] <= 30 }.random(r) else List(3) { r.nextInt(3, 31) }.sorted()
        val (a, b, c) = s; if (a < 0.3 * b) continue; val kind = Corner.of(a.toDouble(), b.toDouble(), c.toDouble()); val off = abs(a * a + b * b - c * c).toDouble() / (c * c)
        if (form == 0 && kind != Corner.SQUARE || form == 1 && kind != Corner.NEVER || form == 2 && kind != Corner.WIDE || form > 2 && kind != Corner.NARROW && kind != Corner.WIDE) continue
        if (kind != Corner.SQUARE && off < 0.08 || a == b && b == c || kind == Corner.NEVER && c > 1.6 * (a + b)) continue
        val m = s.shuffled(r); return CornerKind(m[0].toDouble(), m[1].toDouble(), m[2].toDouble()) } }
    fun off(r: Random): OffSquare { val t = TRIPLES.take(3).random(r); val k = when (t.first) { 3 -> r.nextInt(1, 6); 5 -> r.nextInt(1, 3); else -> 1 }; val d = listOf(50, 55, 60, 65, 70, 75, 105, 110, 115, 120, 125).random(r); return OffSquare(k * t.first, k * t.second, d, "", r.nextInt(3) > 0) }
    fun roof(r: Random): Roof { if (r.nextInt(2) == 0) TRIPLES.take(3).flatMap { t -> (1..2).flatMap { k -> listOf(Roof(k * t.third, 2 * k * t.first), Roof(k * t.third, 2 * k * t.second)) } }.filter { it.s <= 20 }.random(r).let { return it }
        while (true) { val s = r.nextInt(4, 16); val h = r.nextInt(2, s); if (h >= 0.3 * s && h <= 0.9 * s) return Roof(s, 2 * h) } }
    fun box(r: Random): BoxThrough { if (r.nextInt(2) == 0) return listOf(Triple(2, 1, 2), Triple(6, 3, 2), Triple(4, 4, 7), Triple(6, 2, 9), Triple(8, 4, 1), Triple(6, 6, 7), Triple(4, 3, 12), Triple(8, 9, 12), Triple(2, 3, 6), Triple(7, 4, 4)).filter { minOf(it.first, it.second, it.third) >= 2 }.random(r).let { (l, w, h) -> BoxThrough(maxOf(l, w), minOf(l, w), h) }
        val l = r.nextInt(4, 13); return BoxThrough(l, r.nextInt(maxOf(2, l / 3), l + 1), r.nextInt(maxOf(2, l / 3), l + 1)) }
    fun light(r: Random): LightLeft { while (true) { val a = r.nextInt(1, 13); val b = r.nextInt(1, 13); if (a < b && a >= 0.25 * b) return LightLeft(a, b) } }
}
