package org.navgurukul.geometry.g30

import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.Figure
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.foot
import org.navgurukul.geometry.core.geo.gap
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.geo.spin
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/** The wrong rules this topic knows. Ids are kept on phones: never change one. */
internal object Bug {
    const val EYE = "by-eye"; const val CROSS = "only-the-cross"; const val ENDS = "arm-ends"; const val FAR = "far-side-middle"; const val HALVERS = "two-halvers"; const val MEET = "always-meet"; const val CHANGE = "change-between"; const val GAP = "must-be-gap"
    val ALL = listOf(EYE, CROSS, ENDS, FAR, HALVERS, MEET, CHANGE, GAP)
}

// ------------------------------------------------------------------ what hands can do, without a number

/** How wide the compass stands. */
internal sealed interface Opening
/** Taken from one mark to another: it goes with the window. */
internal data class Taken(val a: String, val b: String) : Opening
internal fun taken(a: String, b: String) = if (a <= b) Taken(a, b) else Taken(b, a)
/** Opened on bare paper, as wide as it happened to be. The next window gets the very same width. */
internal data class Guess(val r: Double) : Opening

internal sealed interface Step
internal data class Swing(val pin: String, val by: Opening) : Step
internal data class Lath(val a: String, val b: String) : Step
/** A dot put by eye. In the next window it is put the same way from [from]. */
internal data class Dot(val name: String, val from: String, val by: P) : Step

internal enum class Run { PIECE, RAY, LINE }
/** A line that is there from the start: a gap, an arm of a corner, a wall. */
internal data class Rail(val a: String, val b: String, val run: Run = Run.PIECE)
/** One window: where its marks lie. No two windows are alike. */
internal class Window(val marks: Map<String, P>, val rails: List<Rail>) {
    operator fun get(n: String) = marks.getValue(n)
    fun map(f: (P) -> P) = Window(marks.mapValues { f(it.value) }, rails)
    val ps get() = marks.values.toList()
}

internal sealed interface Ink
internal class Ring(val o: Circle, val by: Opening) : Ink
internal class Rule(val a: P, val b: P, val run: Run) : Ink {
    fun has(p: P): Boolean { val d = b - a; val t = ((p - a) dot d) / (d dot d); return when (run) { Run.LINE -> true; Run.RAY -> t > -1e-6; Run.PIECE -> t > -1e-6 && t < 1 + 1e-6 } }
}

/** Steps carried out in one window, exactly as the hands did them. */
internal class Made(val window: Window, val steps: List<Step>, upTo: Int = steps.size) {
    /** Every mark by its name, crossings too. A crossing is called by the two strokes that make it, so it has the same name in every window. */
    val at = LinkedHashMap<String, P>(window.marks)
    val inks = ArrayList<Ink?>()
    /** Crossings that are marks of their own, not one that was there before. */
    val shown = ArrayList<String>()
    /** The first step that could not be done here: its marks never appeared. */
    var broke: Int? = null; private set
    init { for (r in window.rails) add(Rule(window[r.a], window[r.b], r.run))
        for (i in 0 until min(upTo, steps.size)) if (!go(steps[i])) { broke = i; break } }
    private fun go(s: Step): Boolean { when (s) {
        is Dot -> { val f = at[s.from] ?: return false; at[s.name] = f + s.by; inks += null }
        is Swing -> { val c = at[s.pin] ?: return false; val r = wide(s.by) ?: return false; if (r < 1e-6) return false; add(Ring(Circle(c, r), s.by)) }
        is Lath -> { val a = at[s.a] ?: return false; val b = at[s.b] ?: return false; if (a.near(b, 1e-6)) return false; add(Rule(a, b, Run.LINE)) } }
        return true }
    fun wide(o: Opening): Double? = when (o) { is Guess -> o.r; is Taken -> { val a = at[o.a]; val b = at[o.b]; if (a == null || b == null) null else a far b } }
    private fun add(k: Ink) { val j = inks.size; for (i in 0 until j) { val o = inks[i] ?: continue; crossings(o, k).forEachIndexed { w, p -> if (p != null) put("$i.$j.$w", p) } }; inks += k }
    private fun put(id: String, p: P) { val old = at.values.any { it.near(p, 1e-6) }; at[id] = p; if (!old) shown += id }
    /** Which bits of each ring are drawn, worked out once: see [bits]. */
    val bits = HashMap<Pair<Int, Double>, List<Pair<Double, Double>>>()
    fun ring(step: Int) = inks.getOrNull(window.rails.size + step) as? Ring
    fun rule(step: Int) = inks.getOrNull(window.rails.size + step) as? Rule
}
/** The same place in the list always means the same crossing: along the line, or left before right looking from the first pin to the second. */
internal fun crossings(m: Ink, n: Ink): List<P?> = when {
    m is Rule && n is Rule -> listOf(meet(m.a, m.b, n.a, n.b)?.takeIf { m.has(it) && n.has(it) })
    m is Rule && n is Ring -> meet(m.a, m.b, n.o).map { p -> p.takeIf(m::has) }
    m is Ring && n is Rule -> crossings(n, m)
    else -> meet((m as Ring).o, (n as Ring).o)
}

// ------------------------------------------------------------------ what was wanted, and whether it is so in every window

internal enum class Goal { /** A dot as far from A and from B as they are from each other. */ SIDES, /** The line that halves the gap AB. */ HALF, /** The line from O that halves its corner. */ CORNER, /** The line through P, square-on to AB. */ SQUARE, /** The dot straight beyond B, as far as A is before it. */ BEYOND }

/** How far each mark or line is from what was wanted, as a share: 0 is right. Marks by name, laths as "s" and their step. */
internal fun Made.off(goal: Goal): Map<String, Double> { val out = LinkedHashMap<String, Double>(); val w = window
    fun laths(f: (P, P) -> Double?) = steps.forEachIndexed { i, s -> if (s is Lath) rule(i)?.let { r -> f(r.a, r.b)?.let { out["s$i"] = it } } }
    fun dots(f: (P) -> Double) = at.forEach { (n, p) -> if (n !in w.marks) out[n] = f(p) }
    when (goal) {
        Goal.SIDES -> { val a = w["A"]; val b = w["B"]; val d = a far b; dots { max(abs((it far a) - d), abs((it far b) - d)) / d } }
        Goal.BEYOND -> { val a = w["A"]; val b = w["B"]; dots { (it far (b * 2.0 - a)) / (a far b) } }
        Goal.HALF -> { val a = w["A"]; val b = w["B"]; val m = mid(a, b); laths { p, q -> meet(p, q, a, b)?.let { (it far m) / (a far b) } }; dots { (it far m) / (a far b) } }
        Goal.CORNER -> { val o = w["O"]; val u = (w["X"] - o).unit + (w["Y"] - o).unit; laths { p, q -> val c = (q - p).unit; if (gap(o, p, q) > 1e-6 * (w["X"] far o)) null else abs(c cross u.unit).coerceAtMost(1.0).let { s -> Math.toDegrees(kotlin.math.asin(s)) / 90 } } }
        Goal.SQUARE -> { val c = w["P"]; val u = (w["B"] - w["A"]).unit; laths { p, q -> if (gap(c, p, q) > 1e-6 * (w["A"] far w["B"])) null else Math.toDegrees(kotlin.math.asin(abs((q - p).unit dot u).coerceAtMost(1.0))) / 90 } } }
    return out }
/** Degrees by which the learner's line misses the true one, for corners. */
internal fun Made.lean(step: Int): Double { val o = window["O"]; val r = rule(step) ?: return 0.0; val d = (r.b - r.a).unit; val far = if (d dot (window["X"] - o) + (window["Y"] - o) >= 0) d else -d; return angle(window["X"], o, o + far) }

internal class Ruling(/** Right in every window it can be made in. */ val always: Boolean, /** What does the job, or comes nearest here. */ val what: String?, /** How far off that is in the learner's own window. */ val here: Double, /** A window where it goes wrong. */ val bad: Window?, /** Windows it could be made in. */ val tried: Int)
private const val TRUE = 1e-6

/** Tries [steps] in many windows. Judged only where the swings meet: "too short here" is no fault in the idea. */
internal fun judge(goal: Goal, window: Window, steps: List<Step>, rng: Random = Random(5), most: Int = 60): Ruling {
    val own = Made(window, steps).off(goal); val best = own.entries.minWithOrNull(compareBy({ it.value >= TRUE }, { !it.key.startsWith("s") }, { it.value })) ?: return Ruling(false, null, 1.0, null, 0)
    var left: Set<String> = own.filter { it.value < TRUE }.keys; var bad: Window? = null; var tried = 0
    if (left.isEmpty()) return Ruling(false, best.key, best.value, null, 0)
    val first = left.first()
    repeat(most) { val w = another(goal, window, rng); val m = Made(w, steps); if (m.broke != null) return@repeat; val off = m.off(goal); tried++
        val now = left.filter { (off[it] ?: 1.0) < TRUE }.toSet(); if (now.size < left.size && now.isEmpty() && bad == null) bad = w; left = now
        if (left.isEmpty()) return Ruling(false, first, 0.0, bad, tried) }
    return Ruling(tried > 0, left.first(), 0.0, null, tried) }

/** Another window of the same wall: the same marks, otherwise placed. It hangs nearly as straight, so a dot put "the same way" stays on the same side. */
internal fun another(goal: Goal, w: Window, rng: Random): Window { val turn = rng.nextDouble(4.0, 16.0) * if (rng.nextBoolean()) 1 else -1
    return when (goal) {
        Goal.SIDES, Goal.HALF, Goal.BEYOND -> { val a = w["A"]; val v = w["B"] - a; val k = stretch(rng); val g = P.polar(v.len * k, v.dir + turn); Window(w.marks.mapValues { (n, p) -> if (n == "B") a + g else p }, w.rails) }
        Goal.CORNER -> { val o = w["O"]; val x = w["X"] - o; val y = w["Y"] - o; val left = norm(y.dir - x.dir) < 180; val c = rng.nextDouble(34.0, 104.0); val long = max(x.len, y.len) * rng.nextDouble(0.75, 1.25); val s = max(long * rng.nextDouble(0.42, 0.85), min(x.len, y.len) * 0.92); val l = max(long, s * 1.18); val d = x.dir + turn
            Window(w.marks + ("X" to o + P.polar(if (x.len >= y.len) l else s, d)) + ("Y" to o + P.polar(if (x.len >= y.len) s else l, if (left) d + c else d - c)), w.rails) }
        Goal.SQUARE -> { val a = w["A"]; val b = w["B"]; val f = foot(w["P"], a, b); val h = (w["P"] - f).len; val u = (b - a).unit; val on = h < 1e-6 * (a far b); val t = rng.nextDouble(0.3, 0.7); val n = f + (P.polar((a far b) * (t - 0.5), u.dir))
            val far = if (on) 0.0 else (h * rng.nextDouble(0.55, 1.14)); val up = if (on) P.O else (w["P"] - f).unit; Window(w.marks + ("P" to n + up * far), w.rails).map { spin(it, mid(a, b), turn) } } } }
private fun stretch(rng: Random): Double { while (true) { val k = rng.nextDouble(0.62, 1.65); if (abs(k - 1) > 0.12) return k } }
/** Three windows of a wall whose marks lie nearer, farther and farthest, to show side by side. */
internal fun wall(goal: Goal, w: Window, rng: Random, /** The widest gap, as a share of the learner's own. */ most: Double = 1.53): List<Window> = when (goal) {
    Goal.SIDES, Goal.HALF, Goal.BEYOND -> { val a = w["A"]; val v = w["B"] - a; listOf(0.73, 0.73 + (most - 0.73) * 0.67, most).mapIndexed { i, g -> val b = a + P.polar(g * v.len, v.dir + listOf(-9, 5, 12)[i]); Window(w.marks + ("B" to b), w.rails) } }
    else -> List(3) { another(goal, w, rng) } }
/**
 * A wall that shows what [steps] are worth: windows in which the arcs do meet, and in which a miss of the mark or line [what] can be seen. An empty window proves nothing.
 * Where an opening is too small for every wall tried, the best of them is taken.
 */
internal fun telling(goal: Goal, w: Window, steps: List<Step>, what: String?, rng: Random, always: Boolean): List<Window> {
    fun tells(x: Window): Boolean { val m = Made(x, steps); return m.broke == null && (what == null || (m.off(goal)[what] ?: 0.0).let { if (always) it < TRUE else it > 0.04 }) }
    if (goal == Goal.CORNER || goal == Goal.SQUARE) return List(3) { var x = another(goal, w, rng); var i = 0; while (!tells(x) && i++ < 80) x = another(goal, w, rng); x }
    return List(10) { wall(goal, w, rng, 1.53 - 0.03 * it) }.maxBy { it.count(::tells) } }

/** Which wrong rule these steps follow, told from where the pins stood and what the lath was laid on. Null when none is clear. */
internal fun fault(goal: Goal, window: Window, steps: List<Step>, what: String?): String? { val g = window.rails.size; val m = Made(window, steps)
    fun stroke(i: Int) = steps.getOrNull(i - g)
    fun parents(id: String) = id.split(".").takeIf { it.size == 3 }?.let { listOf(it[0].toInt(), it[1].toInt()) } ?: emptyList()
    val seen = HashSet<String>()
    fun byEye(id: String): Boolean { if (!seen.add(id)) return false; return steps.any { it is Dot && it.name == id } || parents(id).any { i -> when (val s = stroke(i)) { is Lath -> byEye(s.a) || byEye(s.b); is Swing -> byEye(s.pin); else -> false } } }
    fun pins(id: String) = parents(id).mapNotNull { (stroke(it) as? Swing)?.pin }
    fun swings(id: String) = parents(id).mapNotNull { stroke(it) as? Swing }
    fun halver(l: Lath?, a: String, b: String) = l != null && listOf(l.a, l.b).all { pins(it).toSet() == setOf(a, b) }
    fun wide(o: Opening) = m.wide(o) ?: -1.0
    val lath = what?.takeIf { it.startsWith("s") }?.drop(1)?.toIntOrNull()?.let { steps.getOrNull(it) as? Lath } ?: steps.lastOrNull { it is Lath } as? Lath
    if (what != null && !what.startsWith("s") && byEye(what)) return Bug.EYE
    if (lath == null) return if (steps.any { it is Dot }) Bug.EYE else null
    if (goal == Goal.HALF) { val s = swings(lath.a) + swings(lath.b); val a = s.filter { it.pin == "A" }.map { wide(it.by) }; val b = s.filter { it.pin == "B" }.map { wide(it.by) }; if (a.isNotEmpty() && b.isNotEmpty() && a.zip(b).any { (x, y) -> abs(x - y) > 1e-6 }) return Bug.CHANGE }
    if (goal == Goal.CORNER) { val t = if (lath.a == "O") lath.b else lath.a
        if (pins(t).toSet() == setOf("X", "Y")) return Bug.ENDS
        val by = parents(t).map { stroke(it) as? Lath }
        if (by.any { halver(it, "X", "Y") } && (by.any { it != null && setOf(it.a, it.b) == setOf("X", "Y") })) return Bug.FAR
        if (by.size == 2 && by.any { halver(it, "O", "X") } && by.any { halver(it, "O", "Y") }) return Bug.HALVERS }
    seen.clear(); return if (byEye(lath.a) || byEye(lath.b)) Bug.EYE else null }

// ------------------------------------------------------------------ recipes, true and false

/** Steps written one after another, with an easy way to name a crossing. */
internal class Plan(val window: Window) { val steps = ArrayList<Step>(); private val g = window.rails.size
    fun swing(pin: String, by: Opening): Int { steps += Swing(pin, by); return steps.size - 1 }
    fun lath(a: String, b: String): Int { steps += Lath(a, b); return steps.size - 1 }
    fun dot(name: String, from: String, by: P): String { steps += Dot(name, from, by); return name }
    /** Crossings of two steps that are marks of their own. A step below 0 is a rail: −1 the first, −2 the second. */
    fun cross(i: Int, j: Int): List<String> { val a = if (i < 0) -i - 1 else g + i; val b = if (j < 0) -j - 1 else g + j; val head = "${min(a, b)}.${max(a, b)}."; return Made(window, steps).let { m -> m.shown.filter { it.startsWith(head) } } }
    /** The same with crossings that fall on a mark that was there before. */
    fun pair(i: Int, j: Int): List<String> { val head = "${g + min(i, j)}.${g + max(i, j)}."; return Made(window, steps).at.keys.filter { it.startsWith(head) } }
    fun farthest(ids: List<String>, from: String): String { val m = Made(window, steps); return ids.maxBy { m.at.getValue(it) far m.at.getValue(from) } }
}
internal object Recipe {
    fun sides(w: Window) = Plan(w).apply { swing("A", taken("A", "B")); swing("B", taken("A", "B")) }.steps
    fun sidesByEye(w: Window, off: P) = listOf(Dot("C", "A", off)).also { require(w.marks.isNotEmpty()) }
    /** Halves the gap ab with two swings and the lath. */
    private fun Plan.halve(a: String, b: String, by: Opening, then: Opening = by): Int { val i = swing(a, by); val j = swing(b, then); val c = pair(i, j); return lath(c[0], c[1]) }
    fun half(w: Window, by: Opening, then: Opening = by) = Plan(w).apply { halve("A", "B", by, then) }.steps
    /** A middle dot and another above it, both put by eye. */
    fun halfByEye(w: Window): List<Step> { val v = w["B"] - w["A"]; return Plan(w).apply { lath(dot("M", "A", v / 2.0), dot("N", "A", v / 2.0 + v.left * 0.6)) }.steps }
    fun corner(w: Window, r: Double, then: Double = r) = Plan(w).apply { val i = swing("O", Guess(r)); val p = cross(-1, i).last(); val q = cross(-2, i).last(); val a = swing(p, Guess(then)); val b = swing(q, Guess(then)); lath("O", farthest(pair(a, b), "O")) }.steps
    fun cornerEnds(w: Window) = Plan(w).apply { val a = swing("X", taken("X", "Y")); val b = swing("Y", taken("X", "Y")); lath("O", farthest(pair(a, b), "O")) }.steps
    fun cornerFar(w: Window) = Plan(w).apply { val h = halve("X", "Y", Guess(0.7 * (w["X"] far w["Y"]))); val l = lath("X", "Y"); lath("O", pair(h, l).last()) }.steps
    fun cornerHalvers(w: Window) = Plan(w).apply { val h = halve("O", "X", Guess(0.66 * (w["O"] far w["X"]))); val k = halve("O", "Y", Guess(0.7 * (w["O"] far w["Y"]))); lath("O", pair(h, k).last()) }.steps
    fun cornerByEye(w: Window): List<Step> { val o = w["O"]; val u = ((w["X"] - o).unit + (w["Y"] - o).unit).unit; return Plan(w).apply { lath("O", dot("D", "O", u * (0.7 * max(w["X"] far o, w["Y"] far o)))) }.steps }
    /** P off the line, or on it: two fair marks, then a place fair to both. */
    fun square(w: Window, r: Double, then: Double = r) = Plan(w).apply { val i = swing("P", Guess(r)); val c = cross(-1, i); val a = swing(c[0], Guess(then)); val b = swing(c[1], Guess(then)); lath("P", farthest(pair(a, b), "P")) }.steps
    /** Swings from the two ends of the line, which are no fair marks for P. */
    fun squareEnds(w: Window, by: Opening) = Plan(w).apply { val a = swing("A", by); val b = swing("B", by); lath("P", farthest(pair(a, b), "P")) }.steps
    fun squareByEye(w: Window): List<Step> { val f = foot(w["P"], w["A"], w["B"]); val u = if (f.near(w["P"], 1e-6)) (w["B"] - w["A"]).unit.left * 90.0 else f - w["P"]; return Plan(w).apply { lath("P", dot("D", "P", u)) }.steps }
    /** Swings only: along the ring round B in three steps. */
    fun beyond(w: Window) = Plan(w).apply { val o = taken("A", "B"); val b = swing("B", o); val a = swing("A", o); val c = pair(a, b).first(); val k = swing(c, o); val d = farthest(pair(k, b), "A"); val l = swing(d, o); farthest(pair(l, b), "A") }.steps
}

/** The same construction as a live figure of the app, for a second opinion. Only for steps that name marks. Crossing names get capital letters. The figure counts crossings along the line, as we do. */
internal class Twin(val figure: Figure, val names: Map<String, String>)
internal fun figure(window: Window, steps: List<Step>): Twin? { var f = Figure(); val names = HashMap<String, String>(); val lines = ArrayList<String>(); val g = window.rails.size
    for ((n, p) in window.marks) { f = f.free(n, p); names[n] = n }
    for (r in window.rails) { f = f.join(r.a + r.b); lines += r.a + r.b }
    var k = 0
    fun name(id: String): String? = names.getOrPut(id) { val q = id.split("."); if (q.size != 3) return null; val n = "K${++k}"; f = f.meet(n, lines[q[0].toInt()], lines[q[1].toInt()], q[2].toInt()); n }
    for ((i, s) in steps.withIndex()) { when (s) { is Dot -> return null
        is Swing -> { val c = name(s.pin) ?: return null; val by = s.by; val nm = "c$i"; f = when (by) { is Guess -> f.circle(nm, c, by.r)
            is Taken -> { val a = name(by.a) ?: return null; val b = name(by.b) ?: return null; if (a == c) f.circle(nm, c, b) else if (b == c) f.circle(nm, c, a) else f.compass(nm, c, a + b) } }; lines += nm }
        is Lath -> { val a = name(s.a) ?: return null; val b = name(s.b) ?: return null; lines += a + b } }; check(lines.size == g + i + 1) }
    return Twin(f, names) }

// ------------------------------------------------------------------ two equal swings

/** How many places two swings cross, for a gap [d]. Exact numbers: bars are whole. */
internal fun meetings(r1: Int, r2: Int, d: Int): Int { val far = r1 + r2; val near = abs(r1 - r2); return if (d > far || d < near) 0 else if (d == far || d == near) 1 else 2 }
/** Where the line through the crossings cuts the gap, from A. */
internal fun cutAt(r1: Double, r2: Double, d: Double) = d / 2 + (r1 * r1 - r2 * r2) / (2 * d)
/** Steps inward from each end for a compass stuck at [r]: what is left has the same middle, and two swings must cross in it. Null when no count does it. */
internal fun stepsIn(d: Double, r: Double): Int? = (0..40).firstOrNull { val left = d - 2 * it * r; left > 1e-9 && left < 2 * r - 1e-9 }

internal fun nice(v: Double, places: Int = 1): String { val k = Math.pow(10.0, places.toDouble()); val n = Math.round(v * k) / k; return (if (n < 0) "−" else "") + abs(n).let { if (it == Math.floor(it)) "${it.toLong()}" else "$it" } }
/** Any direction as the short way round, −180 to 180. */
internal fun short(deg: Double): Double { val d = norm(deg); return if (d > 180) d - 360 else d }
