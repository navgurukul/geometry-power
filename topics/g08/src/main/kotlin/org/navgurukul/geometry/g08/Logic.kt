package org.navgurukul.geometry.g08

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Problem
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

// Pure rules: triangles from their corners, the problems and what each wrong rule makes of them, and windows of several triangles.
// The game's own rules are in Cuts.kt.

internal object Bug {
    const val BIGGER = "bigger-more"; const val GROW = "all-grow"; const val ABOUT = "about-180"; const val EQUAL = "others-equal"
    const val NINETY = "two-make-90"; const val SUM = "stops-at-sum"; const val WRAPS = "wraps-round"; const val NEXT = "next-door"
    val ALL = listOf(BIGGER, GROW, ABOUT, EQUAL, NINETY, SUM, WRAPS, NEXT)
}
internal object Fam {
    const val THIRD = "third-corner"; const val OUTSIDE = "outside-corner"; const val TRADE = "trade"; const val SHARE = "share-rest"
    const val CAN = "can-it-be"; const val CUT = "cut-total"; const val LANDS = "cut-lands"; const val CHASE = "window-chase"
    val ALL = listOf(THIRD, OUTSIDE, TRADE, SHARE, CAN, CUT, LANDS, CHASE)
}

internal fun sinOf(deg: Double) = sin(deg * PI / 180)
internal fun cosOf(deg: Double) = cos(deg * PI / 180)
internal fun deg(n: Int) = "$n°"

/** A triangle with corners of [first] and [second] degrees at its first two points, going round anticlockwise, its longest side [longest]. */
internal fun triangle(first: Double, second: Double, longest: Double = 220.0): List<P> {
    val third = 180 - first - second; val k = longest / max(sinOf(first), max(sinOf(second), sinOf(third)))
    // Each side is as long as the sine of the corner facing it.
    return listOf(P.O, P(k * sinOf(third), 0.0), P.polar(k * sinOf(second), first))
}
internal fun triangle(first: Int, second: Int, longest: Double = 220.0) = triangle(first.toDouble(), second.toDouble(), longest)
/** The inside corner at point [i]. */
internal fun List<P>.inside(i: Int) = angle(this[(i + 2) % 3], this[i], this[(i + 1) % 3])
/** Whole degrees that always make 180: two are rounded, the third gets the rest. Rounding all three shows 179 or 181 a quarter of the time. */
internal fun whole(ps: List<P>): List<Int> { val a = ps.inside(0).roundToInt().coerceAtLeast(1); val b = ps.inside(1).roundToInt().coerceAtLeast(1); return listOf(a, b, 180 - a - b) }

/** Follows a dial that jumps from 180 to −180: gives the whole turn since the start. */
internal class Unwrap { var total = 0.0; private set; private var last = Double.NaN
    fun hear(turn: Double): Double { if (!last.isNaN()) { var d = norm(turn - last); if (d > 180) d -= 360; total += d } else total = if (turn > 180) turn - 360 else turn; last = turn; return total } }

// ---------------------------------------------------------------------------------------------------- problems

private fun texts(vararg bugs: Pair<String, Any?>) = bugs.filter { it.second != null }.associate { it.first to "${it.second}" }
private fun half(n: Int): Int? = if (n % 2 == 0) n / 2 else null
private fun fives(vararg n: Int) = n.all { it % 5 == 0 }
private fun Boolean.x(d: Double) = if (this) d else 0.0

/** One question, its answer, and what each wrong rule would say. [tilt] is how far, at least, its figure is turned. */
internal sealed class Q(final override val family: String, d: Double, truth: Any, val bugs: Map<String, String>) : Problem {
    final override val difficulty = d.coerceIn(0.0, 1.0); final override val answer = "$truth"; final override val bugAnswers = bugs.filterValues { it != "$truth" }
    open val tilt: Double get() = 0.0
    /** How deep one must think, 1 to 4. */
    abstract val stage: Int
    /** The question, in words for this depth. */
    abstract fun say(depth: Int): String
    /** Answers to tap; empty when a number is typed. */
    open val choices: List<Pair<String, String>> get() = emptyList()
    /** One line of sums that shows the answer. */
    abstract val sum: String
}

internal class Third(val a: Int, val b: Int, override val tilt: Double = 0.4, val story: String? = null) : Q(Fam.THIRD,
    0.10 + (!fives(a, b)).x(0.10) + (max(a, max(b, 180 - a - b)) > 90).x(0.10) + 0.10 * tilt + (story != null).x(0.15), 180 - a - b,
    texts(Bug.SUM to a + b, Bug.EQUAL to (half(180 - a) ?: half(180 - b)))) {
    val c = 180 - a - b; override val stage = 2
    override fun say(depth: Int) = story ?: if (depth <= 1) "Two corners of this pane are stamped. How big is the 'third'?" else "How many degrees is the corner marked '?'"
    override val sum get() = "180° − $a° − $b° = $c°"
}
/** The corner outside c. [back]: the outside one is told, and one far corner is asked. */
internal class Outside(val a: Int, val b: Int, val back: Boolean = false, val spare: Boolean = false, override val tilt: Double = 0.4) : Q(Fam.OUTSIDE,
    0.25 + back.x(0.15) + spare.x(0.10) + (!fives(a, b)).x(0.10) + 0.10 * tilt, if (back) b else a + b,
    if (back) texts(Bug.SUM to a + b + a) else texts(Bug.WRAPS to 180 + a + b, Bug.NEXT to if (spare) 180 - b else null)) {
    val c = 180 - a - b; val e = a + b; override val stage = 2
    override fun say(depth: Int) = if (back) "The gap beside the pane is $e°. How big is the corner marked '?'" else if (depth <= 1) "How wide is the gap between the pane and the 'rule'?" else "One side runs on along the rule. How wide is the 'outside' corner?"
    override val sum get() = if (back) "$e° − $a° = $b°" else "$a° + $b° = $e°"
}
/** Two corners change, or every side grows [times] as long. What does the third do? */
internal class Trade(val a: Int, val b: Int, val p: Int, val q: Int, val times: Int = 1, val number: Boolean = false) : Q(Fam.TRADE,
    0.20 + (p != 0 && q != 0).x(0.20) + number.x(0.10), if (number) 180 - a - b - p - q else word(-p - q),
    if (times > 1) texts(Bug.BIGGER to if (number) (180 - a - b) * times else "bigger") else if (q < 0) emptyMap() else texts(Bug.GROW to if (number) 180 - a - b + p else "bigger")) {
    val c = 180 - a - b; val now = c - p - q; override val stage = if (number) 2 else 1
    override fun say(depth: Int): String { val tail = if (number) "C was $c°: what is it now?" else "What will corner C do?"
        return if (times > 1) "Every side is made '${if (times == 2) "twice" else "three times"}' as long. $tail" else "Corner A opens by $p°, and B " + (if (q > 0) "by $q°" else if (q < 0) "closes by ${-q}°" else "stays") + ". $tail" }
    override val choices get() = if (number) emptyList() else listOf("smaller" to "Shrink", "same" to "Stay", "bigger" to "Grow")
    override val sum get() = if (times > 1) "$c° stays $c°" else "$c° " + (if (p != 0) "− $p° " else "") + (if (q > 0) "− $q° " else if (q < 0) "+ ${-q}° " else "") + "= $now°"
    companion object { fun word(d: Int) = if (d > 0) "bigger" else if (d < 0) "smaller" else "same" }
}
/** One corner is told, and how the other two share the rest: [apart] degrees between them, or one [times] the other. The smaller is asked. */
internal class Share(val a: Int, val apart: Int = 0, val times: Int = 1, val words: Boolean = false, override val tilt: Double = 0.4) : Q(Fam.SHARE,
    0.35 + (apart > 0).x(0.15) + (times > 1).x(0.20) + words.x(0.10), if (times > 1) (180 - a) / (times + 1) else (180 - a - apart) / 2,
    texts(Bug.NINETY to if (times > 1) (90 / (times + 1)).takeIf { 90 % (times + 1) == 0 } else half(90 - apart), Bug.EQUAL to if (apart == 0 && times == 1) null else half(180 - a))) {
    val small = answer.toInt(); val big = 180 - a - small; override val stage = 2; val equal get() = apart == 0 && times == 1
    private val rule get() = if (times > 1) "One of the others is '$times times' the other" else "One of the others is '$apart° more' than the other"
    override fun say(depth: Int) = if (words) "One corner of a triangle is $a°. " + (if (equal) "The other two are 'equal': how big is each?" else "$rule: how big is the 'smaller' of those two?") else if (equal) "The other two are 'equal'. How big is the one marked '?'" else "The third corner is ${if (times > 1) "'$times times' as big as" else "'$apart° more' than"} '?'. How big is '?'"
    override val sum get() = if (equal) "(180° − $a°) ÷ 2 = $small°" else "$a° + $small° + $big° = 180°"
}
/** Could these be corners of one triangle? With two, there must be something left for a third. */
internal class Can(val corners: List<Int>) : Q(Fam.CAN, 0.30 + (corners.size == 3 && abs(corners.sum() - 180) in 1..5).x(0.20) + (!corners.all { it % 5 == 0 }).x(0.10) + (corners.size == 2).x(0.10), if (if (corners.size == 3) corners.sum() == 180 else corners.sum() < 180) "yes" else "no",
    if (corners.size == 3 && abs(corners.sum() - 180) in 1..5) texts(Bug.ABOUT to "yes") else emptyMap()) {
    val off = corners.sum() - 180; val two = corners.size == 2; override val stage = 2
    override fun say(depth: Int) = if (two) "Can 'one' triangle have both of these corners?" else "Can these three be the corners of 'one' triangle?"
    override val choices get() = listOf("yes" to "Yes", "no" to "No")
    override val sum get() = corners.joinToString(" + ") { "$it°" } + " = ${corners.sum()}°"
}
/** A pane is cut from a corner: [share] parts make the whole, and the small piece is one of them. */
internal class CutTotal(val a: Int, val b: Int, val share: Int, val ask: Ask) : Q(Fam.CUT, 0.15 + (ask == Ask.BOTH).x(0.20) + (ask == Ask.NEW).x(0.15) + (share > 2).x(0.10), if (ask == Ask.BOTH) 360 else 180,
    when (ask) { Ask.SMALL -> texts(Bug.BIGGER to 180 / share); Ask.LARGE -> texts(Bug.BIGGER to 180 - 180 / share); Ask.BOTH -> texts(Bug.BIGGER to 180); Ask.NEW -> emptyMap() }) {
    enum class Ask { SMALL, LARGE, BOTH, NEW }
    override val stage = 2; private val part get() = listOf("half", "a third", "a quarter")[share - 2]
    override fun say(depth: Int) = when (ask) { Ask.SMALL -> "Amber is '$part' of the pane. What do 'its' three corners make?"; Ask.LARGE -> "Amber is '$part' of the pane. What do the three 'blue' corners make?"
        Ask.BOTH -> "The pane is cut in two. What do 'all six' corners make together?"; Ask.NEW -> "The cut made two new corners where it 'landed'. What do they make?" }
    override val sum get() = when (ask) { Ask.BOTH -> "180° + 180° = 360°"; Ask.NEW -> "one straight side = 180°"; else -> "three corners = 180°" }
}
/** A cut from corner C takes [x] degrees beside A, and lands on the side AB. */
internal class Lands(val a: Int, val c: Int, val x: Int, val wide: Boolean, val story: String? = null, override val tilt: Double = 0.4) : Q(Fam.LANDS,
    0.45 + wide.x(0.10) + (story != null).x(0.10) + 0.10 * tilt, if (wide) a + x else 180 - a - x, if (wide) emptyMap() else texts(Bug.SUM to a + x)) {
    val b = 180 - a - c; override val stage = 3; val land = answer.toInt()
    override fun say(depth: Int) = story ?: "The line takes $x° off one corner. At what angle will it 'land'?"
    override val sum get() = if (wide) "$a° + $x° = ${a + x}°" else "180° − $a° − $x° = ${180 - a - x}°"
}
internal class Chase(val win: Win, val why: Boolean) : Q(Fam.CHASE, 0.55 + 0.12 * (win.steps - 2) + why.x(0.10), win.size(win.goal), texts(Bug.EQUAL to win.halved)) {
    override val stage = 3
    override fun say(depth: Int) = "The lead lines are straight. How big is the corner marked '?'"
    /** Each short step written out, one line for each. */
    val lines: List<String> by lazy { val known = win.given.toMutableSet(); win.route.map { step -> sumOf(win, step, known).also { known += step.first } } }
    override val sum get() = lines.last()
}

// ---------------------------------------------------------------------------------------------------- windows

/** Why a corner must have its size. */
internal enum class Why(val id: String, val chip: String, val plain: String) {
    TRIANGLE("triangle", "triangle 180°", "the three corners make 180°"), OUTSIDE("outside", "outside corner", "it is the two far corners together"),
    STRAIGHT("straight", "straight line", "a straight line is 180°"), ACROSS("across", "across", "corners across are equal"),
    PARTS("parts", "two parts", "two parts make the whole"), LOOKS("looks", "it looks so", "it looks so") }

/**
 * A window of straight lead lines. [rows] lists every line by the points on it, in order. A corner is named by three letters, the middle one where it is;
 * [key] gives each corner one name, however far along its arms you point.
 */
internal class Win(val pts: Map<Char, P>, val rows: List<String>, given: List<String>, goal: String, val kind: String) {
    /** The nearest point to [v] on the way to [p]. */
    private fun next(v: Char, p: Char): Char? = rows.firstNotNullOfOrNull { r -> val i = r.indexOf(v); val j = r.indexOf(p); if (i < 0 || j < 0 || i == j) null else r[if (j > i) i + 1 else i - 1] }
    /** The nearest point to [v] on the other side from [p]. */
    private fun over(v: Char, p: Char): Char? = rows.firstNotNullOfOrNull { r -> val i = r.indexOf(v); val j = r.indexOf(p); if (i < 0 || j < 0 || i == j) null else r.getOrNull(if (j > i) i - 1 else i + 1) }
    fun key(c: String): String? { val p = next(c[1], c[0]) ?: return null; val q = next(c[1], c[2]) ?: return null; return if (p == q || over(c[1], p) == q) null else if (p < q) "$p${c[1]}$q" else "$q${c[1]}$p" }
    val given = given.map { key(it)!! }; val goal = key(goal)!!
    /** Whether another line runs through this corner. */
    fun split(k: String) = rays(k[1]).any { r -> r !in k && size("${k[0]}${k[1]}$r").let { a -> a < size(k) && size("$r${k[1]}${k[2]}") < size(k) && a + size("$r${k[1]}${k[2]}") == size(k) } }
    private fun rays(v: Char) = pts.keys.filter { it != v }.mapNotNull { next(v, it) }.distinct()
    fun size(k: String) = angle(pts.getValue(k[0]), pts.getValue(k[1]), pts.getValue(k[2])).roundToInt()
    /** Every triangle whose three sides all lie on lead lines. */
    val tris: List<String> = pts.keys.sorted().let { n -> n.indices.flatMap { i -> (i + 1 until n.size).flatMap { j -> (j + 1 until n.size).map { k -> "${n[i]}${n[j]}${n[k]}" } } } }.filter { t -> joined(t[0], t[1]) && joined(t[1], t[2]) && joined(t[0], t[2]) && rows.none { r -> t.all { it in r } } }
    private fun joined(a: Char, b: Char) = rows.any { a in it && b in it }
    fun cornersOf(t: String) = listOf(key("${t[1]}${t[0]}${t[2]}")!!, key("${t[0]}${t[1]}${t[2]}")!!, key("${t[0]}${t[2]}${t[1]}")!!)
    val keys: List<String> = pts.keys.sorted().flatMap { v -> val rays = pts.keys.filter { it != v }.mapNotNull { next(v, it) }.distinct(); rays.flatMap { p -> rays.mapNotNull { q -> if (p < q) key("$p$v$q") else null } } }.distinct()

    /** Every true reason that gives corner [k] in one step from the corners in [known], with the corners it uses. */
    fun ways(k: String, known: Set<String>): Map<Why, List<String>> { val out = LinkedHashMap<Why, List<String>>(); val v = k[1]; fun has(vararg c: String?) = c.all { it != null && it in known }
        for (t in tris) { val cs = cornersOf(t); val i = cs.indexOf(k)
            if (i >= 0) { val o = cs - k; if (has(o[0], o[1])) out.getOrPut(Why.TRIANGLE) { o } }
            for (j in 0..2) for (m in 0..2) if (j != m) { val far = cs.filterIndexed { n, _ -> n != j }; val side = t[m]; val third = t[3 - j - m]; val out1 = over(t[j], side)?.let { key("$it${t[j]}$third") } ?: continue // the side from t[m] runs on past t[j]
                if (out1 == k && has(far[0], far[1])) out.getOrPut(Why.OUTSIDE) { far }
                if (k in far) { val o = (far - k)[0]; if (has(out1, o)) out.getOrPut(Why.OUTSIDE) { listOf(out1, o) } } } }
        for ((p, q) in listOf(k[0] to k[2], k[2] to k[0])) { val o = over(v, p); val c = o?.let { key("$it$v$q") }; if (has(c)) out.getOrPut(Why.STRAIGHT) { listOf(c!!) } }
        val o0 = over(v, k[0]); val o2 = over(v, k[2]); if (o0 != null && o2 != null) { val c = key("$o0$v$o2"); if (has(c)) out.getOrPut(Why.ACROSS) { listOf(c!!) } }
        for (r in pts.keys) { if (r == v || r in k || next(v, r) != r) continue; val a = key("${k[0]}$v$r"); val b = key("$r$v${k[2]}"); if (a == null || b == null) continue; val x = size(a); val y = size(b); val z = size(k)
            if (x + y == z && has(a, b)) out.getOrPut(Why.PARTS) { listOf(a, b) }; if (x == y + z && has(a, b) && turnsInside(k, r)) out.getOrPut(Why.PARTS) { listOf(a, b) }; if (y == x + z && has(a, b) && turnsInside(k, r)) out.getOrPut(Why.PARTS) { listOf(a, b) } }
        return out }
    /** Whether corner [k] and the ray to [r] lie side by side, so that sizes really add. */
    private fun turnsInside(k: String, r: Char): Boolean { val v = pts.getValue(k[1]); fun d(c: Char) = (pts.getValue(c) - v).dir
    fun apart(a: Double, b: Double) = norm(b - a).let { min(it, 360 - it) }
    val x = apart(d(k[0]), d(r)); val y = apart(d(k[2]), d(r)); val z = apart(d(k[0]), d(k[2])); return abs(abs(x - y) - z) < 0.01 }

    /** The shortest way to the goal from what is given: each corner found and why. */
    val route: List<Pair<String, Why>> by lazy { shortest(this.given.toSet(), 4) ?: emptyList() }
    /** Every corner that can be worked out without using the goal. */
    val found: Set<String> by lazy { val s = this.given.toMutableSet(); while (true) { val more = keys.filter { it !in s && it != this.goal && ways(it, s).isNotEmpty() }; if (more.isEmpty()) break; s += more }; s }
    /** Every reason that is a true last step to the goal, whichever way someone came, not only the shortest. */
    val reasons: Set<Why> by lazy { ways(this.goal, found).keys }
    val steps get() = route.size
    /** The corner beside the goal, in its own triangle, that is not told: painted over, someone has to know another corner that tells it. */
    val veiled: String get() = tris.firstNotNullOf { t -> val o = cornersOf(t) - goal; if (o.size == 2) o.firstOrNull { it !in given } else null }
    /** Whether corners [picked] alone settle the goal. */
    fun enough(picked: Collection<String>): Boolean = shortest(picked.toSet(), 4) != null
    fun shortest(known: Set<String>, most: Int): List<Pair<String, Why>>? { if (goal in known) return emptyList(); for (n in 1..most) dig(known, n)?.let { return it }; return null }
    private fun dig(known: Set<String>, left: Int): List<Pair<String, Why>>? { ways(goal, known).keys.firstOrNull()?.let { return listOf(goal to it) }; if (left <= 1) return null
        for (k in keys) if (k !in known && k != goal) { val w = ways(k, known).keys.firstOrNull() ?: continue; dig(known + k, left - 1)?.let { return listOf(k to w) + it } }; return null }
    /** What 'the others are equal' says about the last triangle: half of what one known corner leaves. */
    val halved: Int? get() = halves?.first
    /** The same, with the size that the corner taken for its twin really has. */
    val halves: Pair<Int, Int>? by lazy { val known = this.given.toSet() + route.map { it.first } - this.goal; tris.firstOrNull { this.goal in cornersOf(it) && (cornersOf(it) - this.goal).all { c -> c in known } }?.let { t -> val o = cornersOf(t) - this.goal; (0..1).firstNotNullOfOrNull { i -> half(180 - size(o[i]))?.let { it to size(o[1 - i]) } } } }
    /** Whether a number of 18sp has room in corner [k] before the next lead line, when the longest line is [long] dp. */
    fun roomy(k: String, long: Double): Boolean { val ps = pts.values; val u = long / ps.maxOf { a -> ps.maxOf { a far it } }; val v = pts.getValue(k[1]); val a = (pts.getValue(k[0]) far v) * u; val b = (pts.getValue(k[2]) far v) * u; val h = size(k) / 2.0
        return 2 * a * b * cosOf(h) / (a + b) >= 15 / sinOf(h) + 12 }
    /** Whether the numbers of two corners at different points would come to lie on each other. */
    fun crowded(ks: Collection<String>, long: Double): Boolean { val ps = pts.values; val u = long / ps.maxOf { a -> ps.maxOf { a far it } }
        val at = ks.filter { !split(it) }.map { k -> val v = pts.getValue(k[1]); k[1] to v * u + ((pts.getValue(k[0]) - v).unit + (pts.getValue(k[2]) - v).unit).unit * (15 / sinOf(size(k) / 2.0) + 4) }; return at.any { (a, p) -> at.any { (b, q) -> a != b && p far q < 36 } } }

    companion object {
        private fun ray(v: P, d: Double) = v to v + P.polar(1.0, d)
        private fun hit(v: P, d: Double, w: P, e: Double): P { val (a, b) = ray(v, d); val (c, f) = ray(w, e); return meet(a, b, c, f)!! }
        /** How long a window's longest line comes out on a small phone, in dp. */
        const val ROOM = 280.0
        val KINDS = listOf("leaning", "bow", "two-cuts", "ladder", "bow-cut")
        fun make(rng: Random, kind: String = KINDS.random(rng), five: Boolean = rng.nextBoolean()): Win { while (true) tryMake(rng, kind, five)?.let { return it } }
        private fun tryMake(rng: Random, kind: String, five: Boolean): Win? {
            fun n(lo: Int, hi: Int) = if (five) rng.nextInt((lo + 4) / 5, hi / 5 + 1) * 5 else rng.nextInt(lo, hi + 1)
            fun d(i: Int) = i.toDouble()
            val w = when (kind) {
                "leaning", "ladder" -> { val b = n(30, 80); val x = n(20, 60); val y = n(20, 60); val c = 180 - b - x - y; if (c !in 25..85) return null
                    val B = P.O; val C = P(10.0, 0.0); val A = hit(B, d(b), C, d(180 - c)); val D = hit(A, d(180 + b + x), B, 0.0)
                    if (kind == "leaning") Win(mapOf('A' to A, 'B' to B, 'C' to C, 'D' to D), listOf("AB", "AC", "AD", "BDC"), listOf("ABD", "BAD", "ACD"), "DAC", kind)
                    else { val z = n(15, 45); if (c - z < 15) return null; val E = hit(C, d(180 - z), A, d(180 + b + x)); Win(mapOf('A' to A, 'B' to B, 'C' to C, 'D' to D, 'E' to E), listOf("AB", "AC", "AED", "BDC", "CE"), listOf("ABD", "BAD", "DCE", "CAE"), "ACE", kind) } }
                "bow", "bow-cut" -> { val t = n(40, 130); val a = n(25, 100); val c = 180 - t - a; val b = n(25, 100); val e = 180 - t - b; if (c !in 20..110 || e !in 20..110) return null; val s = 0.8 + rng.nextDouble() * 0.4
                    val O = P.O; val A = P.polar(5.0, 180.0); val C = P.polar(5 * sinOf(d(a)) / sinOf(d(c)), 180.0 + t); val B = P.polar(5 * s, 0.0); val D = P.polar(5 * s * sinOf(d(b)) / sinOf(d(e)), d(t))
                    if (kind == "bow") Win(mapOf('O' to O, 'A' to A, 'B' to B, 'C' to C, 'D' to D), listOf("AOB", "COD", "AC", "BD"), listOf("OAC", "OCA", "OBD"), "ODB", kind)
                    else { val z = n(20, 60); if (t - z < 20) return null; val F = hit(O, d(t - z), B, d(180 - b)); Win(mapOf('O' to O, 'A' to A, 'B' to B, 'C' to C, 'D' to D, 'F' to F), listOf("AOB", "COD", "AC", "BFD", "OF"), listOf("OAC", "OCA", "OBD", "DOF"), "OFB", kind) } }
                else -> { val a = n(30, 80); val b = n(45, 80); val c = 180 - a - b; if (c !in 45..85) return null; val x = n(15, b - 20); val y = n(15, c - 20)
                    val B = P.O; val C = P(10.0, 0.0); val A = hit(B, d(b), C, d(180 - c)); val E = hit(B, d(b - x), A, d(180 + b + a)); val D = hit(C, d(180 - c + y), A, d(180 + b)); val O = meet(B, E, C, D) ?: return null
                    val more = rng.nextBoolean(); Win(mapOf('A' to A, 'B' to B, 'C' to C, 'D' to D, 'E' to E, 'O' to O), listOf("ADB", "AEC", "BC", "BOE", "COD"), listOf("DAE", "DBO", "ECO") + if (more) listOf("OBC") else emptyList(), if (more) "OCB" else "BOC", kind) } }
            val ps = w.pts.values.toList(); val long = ps.maxOf { p -> ps.maxOf { it far p } }; val near = ps.indices.minOf { i -> (0 until ps.size).minOf { j -> if (i == j) 99.0 else ps[i] far ps[j] } }
            // Big enough to touch and read, and a wrong rule that lands on the truth teaches nothing.
            return w.takeIf { near > 0.2 * long && it.size(it.goal) in 18..150 && it.keys.all { k -> it.size(k) >= 14 } && (it.given + it.goal).all { k -> it.split(k) || it.roomy(k, ROOM) } && it.steps in 2..4 && it.route.all { (k, _) -> it.split(k) || it.roomy(k, ROOM) } && !it.crowded(it.given + it.route.map { x -> x.first }, ROOM) && it.halved.let { h -> h == null || abs(h - it.size(it.goal)) > 4 } }
        }
    }
}

// ---------------------------------------------------------------------------------------------------- making problems

internal object Make {
    private fun num(rng: Random, r: IntRange, five: Boolean) = if (five) rng.nextInt((r.first + 4) / 5, r.last / 5 + 1) * 5 else rng.nextInt(r.first, r.last + 1)
    /** A wrong rule within 5 of the truth would fool nobody, and reveal nothing. */
    private fun fair(q: Q) = q.bugs.values.all { b -> val x = b.toIntOrNull(); val t = q.answer.toIntOrNull(); if (x == null || t == null) b != q.answer else abs(x - t) >= 5 }
    private inline fun <T : Q> until(ok: (T) -> Boolean = { true }, make: () -> T?): T { while (true) { val q = make() ?: continue; if (fair(q) && ok(q)) return q } }

    fun third(rng: Random, five: Boolean = rng.nextBoolean(), story: Boolean = false, world: World = World()): Third = until { val a = num(rng, 20..120, five); val b = num(rng, 20..120, five); val c = 180 - a - b
        if (a == b || c !in 20..130 || c == a || c == b || abs(c - 90) < 1 || story && (max(a, b) > 80 || min(a, b) < 25)) null else Third(a, b, rng.nextDouble(), if (story) tale(a, b, rng, world) else null) }
    /** Corners A and B of a pane whose top is covered: [not] is a size that was just cut, so that it cannot be cut again from memory. */
    fun cover(rng: Random, not: Int = 0): Pair<Int, Int> { while (true) { val a = num(rng, 30..70, true); val b = num(rng, 40..100, true); if (a != b && b != not && a + b + b != 180 && 180 - a - b in 35..95 && a + b != 90) return a to b } }
    fun outside(rng: Random, five: Boolean = rng.nextBoolean(), back: Boolean = rng.nextInt(3) == 0, spare: Boolean = !back && rng.nextBoolean()): Outside = until { val a = num(rng, 20..110, five); val b = num(rng, 20..110, five); if (a == b || 180 - a - b < 15 || a + b == 90) null else Outside(a, b, back, spare, rng.nextDouble()) }
    fun trade(rng: Random, number: Boolean = rng.nextBoolean(), big: Boolean = rng.nextInt(3) == 0, both: Boolean = !big && rng.nextBoolean()): Trade = until {
        val a = num(rng, 30..90, true); val b = num(rng, 30..90, true); val c = 180 - a - b; if (big) { if (c < 25 || c > 85) null else Trade(a, b, 0, 0, rng.nextInt(2, 4), number) }
        else { val p = rng.nextInt(1, 6) * 5; val q = if (both) listOf(-20, -15, -10, -5, 5, 10, 15, 20).random(rng) else 0; val t = Trade(a, b, p, q, 1, number); if (t.now < 15 || c < 25 || b + q < 15 || a == b || t.now > 130) null else t } }
    /** How far each of two poles leans in from upright. */
    fun leans(rng: Random): Pair<Int, Int> { while (true) { val a = rng.nextInt(1, 6) * 10; val b = rng.nextInt(1, 6) * 10; if (a != b && a + b in 30..80) return a to b } }
    /** Both feet change, in whole slices of ten: the top may shrink, grow, or stay. */
    fun slices(rng: Random): Trade { while (true) { val a = rng.nextInt(4, 9) * 10; val b = rng.nextInt(5, 9) * 10; val p = rng.nextInt(1, 4) * 10; val q = listOf(-30, -20, -10, 10, 20).random(rng); if (180 - a - b >= 20 && 180 - a - b - p - q in 20..90 && b + q in 30..90 && a + p <= 90) return Trade(a, b, p, q) } }
    fun share(rng: Random, kind: Int = rng.nextInt(3), words: Boolean = rng.nextInt(3) == 0): Share = until { val a = num(rng, 20..140, rng.nextBoolean())
        when (kind) { 0 -> if ((180 - a) % 2 != 0 || a == 90) null else Share(a, words = words, tilt = rng.nextDouble()); 1 -> { val d = rng.nextInt(1, 5) * 10; if ((180 - a - d) % 2 != 0 || 180 - a - d < 30) null else Share(a, apart = d, words = words, tilt = rng.nextDouble()) }
            else -> { val m = rng.nextInt(2, 5); if ((180 - a) % (m + 1) != 0 || (180 - a) / (m + 1) < 12) null else Share(a, times = m, words = words, tilt = rng.nextDouble()) } } }
    fun can(rng: Random, near: Boolean = rng.nextBoolean(), two: Boolean = !near && rng.nextInt(3) == 0): Can = until { val five = !near && rng.nextBoolean(); val a = num(rng, 30..110, five); val b = num(rng, 30..110, five)
        if (two) { if (abs(a + b - 180) > 25 && rng.nextInt(4) > 0) null else Can(listOf(a, b)) } else { val off = if (near) listOf(-4, -3, -2, 0, 0, 2, 3, 4).random(rng) else listOf(-30, -25, -20, 0, 0, 0, 20, 25, 30).random(rng); val c = 180 - a - b + off; if (c !in 20..125) null else Can(listOf(a, b, c).shuffled(rng)) } }
    fun cut(rng: Random, ask: CutTotal.Ask = CutTotal.Ask.entries.random(rng), share: Int = rng.nextInt(if (ask == CutTotal.Ask.LARGE) 3 else 2, 5)): CutTotal = until { val a = num(rng, 40..80, true); val b = num(rng, 40..80, true); if (a == b || 180 - a - b < 35) null else CutTotal(a, b, share, ask) }
    fun lands(rng: Random, wide: Boolean = rng.nextBoolean(), story: Boolean = rng.nextInt(3) == 0): Lands = until { val a = num(rng, 35..100, true); val c = num(rng, 35..100, true); val x = num(rng, 15..c - 15, true); val land = 180 - a - x
        if (180 - a - c < 25 || land !in 25..150 || land == 90) null else Lands(a, c, x, wide, if (story) "A path leaves a corner of a three-sided field, $x° from one fence. That fence ends in a corner of $a°. At what angle does the path meet the far fence, on ${if (wide) "the 'other' side from" else "the side of"} the $a°?" else null, rng.nextDouble()) }
    fun chase(rng: Random, why: Boolean = rng.nextInt(3) == 0, kind: String = Win.KINDS.random(rng)): Chase = until { Chase(Win.make(rng, kind), why) }

    /** Two corners of a real three-sided thing. Only things with straight sides: no pizza, no samosa. */
    fun tale(a: Int, b: Int, rng: Random, world: World): String = when (world.pick(rng, listOf(Life.BUILD, Life.FARM, Life.SPORT, Life.SCIENCE, Life.SHOP))) {
        Life.BUILD -> "The end of a roof rises at $a° on one side and at $b° on the other. How wide is the corner at the 'top'?"
        Life.FARM -> "A three-sided plot has straight fences. Two of its corners are $a° and $b°. How big is the 'third'?"
        Life.SPORT -> "A pennant is a triangle of cloth. Two of its corners are $a° and $b°. How big is the 'third'?"
        Life.SHOP -> "A bunting flag is a cloth triangle. Two of its corners are $a° and $b°. How big is the 'third'?"
        else -> "The end of a glass prism is a triangle. Two of its corners are $a° and $b°. How big is the 'third'?" }

    fun any(rng: Random, family: String, world: World = World()): Q = when (family) { Fam.THIRD -> third(rng, story = rng.nextInt(3) == 0, world = world); Fam.OUTSIDE -> outside(rng); Fam.TRADE -> trade(rng); Fam.SHARE -> share(rng); Fam.CAN -> can(rng); Fam.CUT -> cut(rng); Fam.LANDS -> lands(rng); else -> chase(rng) }
    /** A problem near [want], from any family that has one there. */
    fun near(rng: Random, want: Double, world: World = World()): Q { val pool = ArrayList<Q>()
        for (f in Fam.ALL) { if (f == Fam.CHASE && want < 0.45) continue; repeat(if (f == Fam.CHASE) 5 else 9) { pool += any(rng, f, world) } }
        val best = pool.minOf { abs(it.difficulty - want) }; val close = pool.filter { abs(it.difficulty - want) <= max(best + 0.01, 0.05) }; val fam = close.map { it.family }.distinct().random(rng); return close.filter { it.family == fam }.random(rng) }
    /** After a repair: a question on which that wrong rule would slip. */
    fun check(bug: String, rng: Random): Q = when (bug) { Bug.BIGGER -> if (rng.nextBoolean()) cut(rng, CutTotal.Ask.SMALL, rng.nextInt(3, 5)) else trade(rng, number = true, big = true); Bug.GROW -> trade(rng, number = true, big = false, both = false)
        Bug.ABOUT -> until<Can>({ it.off != 0 }) { can(rng, near = true) }; Bug.EQUAL -> until<Third>({ Bug.EQUAL in it.bugAnswers }) { third(rng) }; Bug.NINETY -> share(rng, 0, false); Bug.SUM -> third(rng); Bug.WRAPS -> outside(rng, back = false, spare = false); else -> outside(rng, back = false, spare = true) }

    /** Hints for a question: they point, and never hold the answer. */
    fun hints(q: Q): List<String> = when (q) {
        is Third -> listOf("What do 'all three' make together?", "How much do these two use up?")
        is Outside -> listOf("Is it 'inside' the pane, or beside it?", "Which two corners would fill the gap?")
        is Trade -> if (q.times > 1) listOf("Do longer sides open a corner more?") else listOf("What do 'all three' always make?", "Who gives what the others take?")
        is Share -> listOf("What is left for the other two together?", "Now share it out as the words say.")
        is Can -> listOf("Side by side, what must they fill?")
        is CutTotal -> if (q.ask == CutTotal.Ask.NEW) listOf("What kind of line did the cut land on?") else listOf("How many corners has each piece?", "Does size change what corners make?")
        is Lands -> listOf("'Trace' the triangle that the cut made.", "Two of its corners are known.")
        is Chase -> listOf("Find a triangle with 'two' known corners.", "Does a side run straight on?", "Which corner is in two triangles?") }
}

// ---------------------------------------------------------------------------------------------------- proof of learning

/** A drone turns twice and flies home. How sharp is the corner between its first path and its last? */
internal class Flight(val first: Int, val second: Int) { val inside1 = 180 - first; val inside2 = 180 - second; val home = first + second - 180
    val q = object : Problem { override val family = Fam.OUTSIDE; override val difficulty = 0.6; override val answer = "$home"; override val bugAnswers = mapOf(Bug.SUM to "${inside1 + inside2}").filterValues { it != answer } }
    companion object { fun make(rng: Random): Flight { while (true) { val f = Flight(rng.nextInt(19, 31) * 5, rng.nextInt(19, 31) * 5); if (f.first != f.second && f.home in 25..95 && f.home != 90 && abs(f.home - f.inside1 - f.inside2) > 5 && f.home != f.inside1 && f.home != f.inside2) return f } } } }

/** A five-pointed star made of five straight lines. Its [tips] go round in order and always make 180. */
internal class Star(val tips: List<Int>, val points: List<P>) { val last get() = tips[4]
    /** The two inner corners of the last tip's own small triangle are outside corners: each is as big as two far tips. */
    val far get() = tips[1] + tips[3] to tips[0] + tips[2]
    val q = object : Problem { override val family = Fam.CHASE; override val difficulty = 0.85; override val answer = "$last"; override val bugAnswers = emptyMap<String, String>() }
    companion object {
        fun make(rng: Random): Star { while (true) { val t = List(4) { rng.nextInt(5, 11) * 5 }; val e = 180 - t.sum(); if (e in 20..55 && t.distinct().size == 4 && e !in t) return of(t + e) } }
        /** Five lines that all touch one circle, turning by 180° − tip each time. The path visits every second tip. */
        fun of(tips: List<Int>): Star { val order = listOf(0, 2, 4, 1, 3); val dirs = ArrayList<Double>(); var d = 0.0; for (k in order) { dirs += d; d += 180 - tips[order[(order.indexOf(k) + 1) % 5]] }
            fun line(i: Int): Pair<P, P> { val n = P.polar(1.0, dirs[i % 5] - 90); return n to n + P.polar(1.0, dirs[i % 5]) }
            val at = HashMap<Int, P>(); for (i in 0..4) { val (a, b) = line(i); val (c, e) = line(i + 1); at[order[(i + 1) % 5]] = meet(a, b, c, e)!! }; return Star(tips, List(5) { at.getValue(it) }) } } }
