package org.navgurukul.geometry.g30

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.foot
import org.navgurukul.geometry.core.geo.gap
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.core.geo.mid
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/** A wall for the game: the same marks in every window, otherwise placed, and one speck of gold in each. [strokes] swings or laths must cross on it. */
internal class Board(val level: Int, val windows: List<Window>, val gold: List<P>, val strokes: Int, /** One recipe that works. */ val key: List<Step>)

internal object Boards {
    const val LEVELS = 5
    /** The sheet is this many steps wide and high. */
    const val W = 328.0
    private const val HIT = 0.6

    /** Every stroke that can be made with the marks there are: laths, and swings with an opening taken from two of them. */
    fun strokes(m: Made): List<Step> { val ns = m.window.marks.keys + m.shown; val l = ns.toList(); val out = ArrayList<Step>(); val twos = l.indices.flatMap { i -> (0 until i).map { l[it] to l[i] } }
        for ((a, b) in twos) { out += Lath(a, b); for (p in l) out += Swing(p, taken(a, b)) }; return out }
    /** A crossing of the first window that lies on the gold, when some crossing does in every one of the first [upTo] windows; else null. */
    fun hit(b: Board, steps: List<Step>, upTo: Int = b.windows.size): String? { var first: String? = null
        for (i in 0 until upTo) { val m = Made(b.windows[i], steps); if (m.broke != null) return null; val on = m.at.entries.firstOrNull { (n, p) -> n !in b.windows[i].marks && p.near(b.gold[i], HIT) }?.key ?: return null; if (i == 0) first = on }
        return first }
    /** How far the nearest crossing is from the gold, and which it is. Null when nothing crosses. */
    fun nearest(m: Made, gold: P): Pair<P, Double>? = m.at.filter { it.key !in m.window.marks }.values.minByOrNull { it far gold }?.let { it to (it far gold) }

    /** All recipes of exactly [n] strokes that hit in the first [upTo] windows, each once, whatever the order. */
    fun all(b: Board, n: Int, upTo: Int = b.windows.size, most: Int = 400, /** Asked now and then: false gives up at once. */ alive: () -> Boolean = { true }): List<List<Step>> { val out = LinkedHashMap<Set<String>, List<Step>>(); val w = b.windows[0]; val g = b.gold[0]; val tried = HashSet<Set<String>>()
        fun near(s: Step, m: Made): Boolean = when (s) { is Swing -> abs((m.at.getValue(s.pin) far g) - m.wide(s.by)!!) < HIT; is Lath -> gap(g, m.at.getValue(s.a), m.at.getValue(s.b)) < HIT; else -> false }
        fun go(steps: List<Step>) { if (out.size >= most || !alive()) return; val m = Made(w, steps); val left = n - steps.size; val on = steps.count { near(it, m) }
            if (left == 0) { if (on >= 2 && hit(b, steps, upTo) != null) out.putIfAbsent(key(b, steps), steps); return }
            if (steps.size > 1 && !tried.add(key(b, steps))) return
            for (s in strokes(m)) { if (s in steps) continue; val hits = near(s, m); if (on + (if (hits) 1 else 0) + left - 1 < 2) continue; if (left == 1 && !hits) continue; go(steps + s) } }
        go(emptyList()); return out.values.toList() }
    /** The strokes as they lie in every window, so that one set of drawings counts once, whatever the order. Two openings that are alike in the first window only are not the same. */
    private fun key(b: Board, steps: List<Step>): Set<String> { val ms = b.windows.map { Made(it, steps) }; return ms[0].inks.indices.map { i -> ms.joinToString("|") { m -> line(m.inks.getOrNull(i)) } }.toSet() }
    private fun line(k: Ink?): String = when (k) { is Ring -> "o${r(k.o.c.x)},${r(k.o.c.y)},${r(k.o.r)}"; is Rule -> { val u = (k.b - k.a).unit.let { if (it.x < -1e-9 || abs(it.x) < 1e-9 && it.y < 0) -it else it }; "l${r(u.x * 1000)},${r(u.y * 1000)},${r((k.a cross u))}" }; else -> "" }
    private fun r(v: Double) = Math.round(v * 20)
    /** How many recipes of [n] strokes there are to choose from, right or wrong, with two strokes. */
    fun pairs(b: Board): List<List<Step>> { val s = strokes(Made(b.windows[0], emptyList())); return s.indices.flatMap { i -> (0 until i).map { listOf(s[it], s[i]) } } }

    private fun spot(r: Random) = P(r.nextDouble(44.0, W - 44), r.nextDouble(44.0, W - 44))
    /** [n] marks, no two too close or too far apart, and never in a row. [equal]: B is as far from A as from C. */
    private fun scatter(r: Random, n: Int, equal: Boolean): Window? { repeat(200) { val a = spot(r); val b = spot(r); if ((a far b) !in 64.0..230.0) return@repeat; if (n == 2) return Window(mapOf("A" to a, "B" to b), emptyList())
            val c = if (equal) b + P.polar(a far b, r.nextDouble() * 360) else spot(r); if (c.x !in 40.0..W - 40 || c.y !in 40.0..W - 40) return@repeat
            if ((a far c) !in 64.0..230.0 || (b far c) !in 64.0..230.0 || gap(c, a, b) < 34 || gap(a, b, c) < 34 || !equal && abs((a far b) - (b far c)) < 14) return@repeat; return Window(mapOf("A" to a, "B" to b, "C" to c), emptyList()) }; return null }
    private fun onSheet(p: P, by: Double = 22.0) = p.x in by..W - by && p.y in by..W - by

    /** Whether every crossing that a later stroke stands on lies on the sheet. */
    private fun reachable(w: Window, steps: List<Step>): Boolean { val m = Made(w, steps); return steps.flatMap { s -> when (s) { is Swing -> listOf(s.pin) + ((s.by as? Taken)?.let { listOf(it.a, it.b) } ?: emptyList()); is Lath -> listOf(s.a, s.b); else -> emptyList() } }.all { onSheet(m.at.getValue(it), 14.0) } }

    /** A wall from a number. Null when this throw is no good; the numbers in [GOOD] always are. [sure] leaves out the slow search for other recipes. */
    fun make(level: Int, seed: Int, sure: Boolean = false): Board? { val r = Random(seed * 7919L + level); val n = if (level == 1 || level == 3) 2 else 3; val many = when (level) { 1, 2 -> 2; 4 -> 3; else -> 4 }
        val ws = List(3) { scatter(r, n, n == 3 && level != 5 && it == 0) ?: return null }
        if (level == 3 || level == 5) { val plan = Plan(ws[0]).apply { if (level == 3) { val i = swing("A", taken("A", "B")); val j = swing("B", taken("A", "B")); val c = cross(i, j); lath(c[0], c[1]); lath("A", "B") }
                else { swing("A", taken("A", "C")); val j = swing("B", taken("B", "C")); val c = cross(0, j); lath("C", c[0]); lath("A", "B") } }.steps
            val gold = ws.map { w -> if (level == 3) mid(w["A"], w["B"]) else foot(w["C"], w["A"], w["B"]) }; if (level == 5 && ws.indices.any { i -> val w = ws[i]; val t = ((gold[i] - w["A"]) dot (w["B"] - w["A"])) / (w["A"] far w["B"]).let { it * it }; t !in 0.2..0.8 || (gold[i] far w["C"]) < 60 }) return null
            return Board(level, ws, gold, 4, plan).takeIf { hit(it, plan) != null && reachable(ws[0], plan) } }
        // A recipe thrown together from what there is. Its last crossing is where the gold lies.
        val steps = ArrayList<Step>(); repeat(many) { val m = Made(ws[0], steps); val all = strokes(m).filter { it !in steps }; steps += all[r.nextInt(all.size)] }
        val made = ws.map { Made(it, steps) }; if (made.any { it.broke != null }) return null
        val id = made[0].shown.lastOrNull { it.split(".")[1].toInt() == many - 1 } ?: return null; val gold = made.map { it.at[id] ?: return null }
        if (gold.indices.any { i -> !onSheet(gold[i]) || ws[i].ps.any { (it far gold[i]) < 30 } || made[i].at.filter { it.key != id && it.key in made[i].shown }.values.any { it.near(gold[i], 14.0) } }) return null
        if (!reachable(ws[0], steps)) return null; val b = Board(level, ws, gold, many, steps.toList()); if (sure) return b
        if ((1 until many).any { all(b, it, most = 1).isNotEmpty() }) return null
        val wins = all(b, many, most = 3); if (wins.isEmpty() || wins.size > 2) return null
        val here = all(b, many, 1); val only = here.filter { hit(b, it) == null }; if (n == 3 && only.isEmpty()) return null
        // Whatever fits the first window but not the wall must miss plainly somewhere.
        if (only.any { s -> (1 until ws.size).all { i -> val m = Made(ws[i], s); m.broke == null && nearest(m, gold[i]).let { it != null && it.second < 10 } } }) return null
        return b }
    /** Numbers found by searching beforehand: LogicTest checks each again. */
    val GOOD: Map<Int, IntArray> = mapOf(1 to intArrayOf(27, 28, 43, 47, 48, 53, 57, 66, 68, 85, 96, 98, 107, 122, 123, 129, 143, 146, 162, 163, 167, 177, 180, 189, 192, 212, 217, 226, 239, 254, 257, 265, 269, 272, 279, 280, 288, 303, 306, 312),
        2 to intArrayOf(59, 83, 84, 90, 93, 120, 169, 205, 209, 231, 234, 244, 250, 279, 288, 316, 323, 331, 358, 399, 402, 419, 421, 440, 444, 462, 464, 484, 490, 508, 535, 543, 576, 586, 619, 627, 647, 677, 689, 704),
        3 to intArrayOf(3, 5, 7, 8, 10, 11, 17, 21, 23, 24, 26, 27, 29, 30, 31, 32, 35, 36, 38, 40, 42, 43, 47, 52, 53, 54, 56, 58, 61, 62, 63, 64, 67, 68, 70, 71, 72, 74, 79, 80),
        4 to intArrayOf(79, 133, 281, 404, 448, 690, 890, 918, 1442, 1689, 1733, 1757, 1864, 1881, 2029, 2048, 2083, 2218, 2291, 2461, 2685, 2882, 3006, 3054),
        5 to intArrayOf(316, 339, 672, 686, 765, 1040, 1069, 1089, 1152, 1218, 1366, 1521, 1946, 2276, 2825, 2915, 3201, 3465, 3592, 3694, 3932, 3975, 4105, 4312, 4486, 4550, 4831, 4833, 4940, 5240, 5364, 5764, 6341, 6377, 6589, 6836, 6876, 6900, 7374, 7716))
    /** The wall worked out by hand in the design: pin A, opening BC; pin C, opening AB. */
    val FIRST: Board by lazy { fun w(a: P, b: P, c: P) = Window(mapOf("A" to P(a.x, W - a.y), "B" to P(b.x, W - b.y), "C" to P(c.x, W - c.y)), emptyList())
        val ws = listOf(w(P(140, 120), P(90, 240), P(220, 240)), w(P(90, 210), P(60, 125), P(210, 50)), w(P(250, 60), P(130, 150), P(172, 212))); val key = listOf(Swing("A", taken("B", "C")), Swing("C", taken("A", "B")))
        Board(2, ws, ws.map { it["A"] + (it["C"] - it["B"]) }, 2, key) }
    fun pick(level: Int, r: Random): Board { val g = GOOD[level.coerceIn(1, LEVELS)]!!; return (if (g.isEmpty()) null else make(level.coerceIn(1, LEVELS), g[r.nextInt(g.size)], sure = true)) ?: FIRST }

    /** For a gold the learner hid in one window, reached in [n] strokes: a shorter way there that holds in every window, if there is one. */
    fun shorter(b: Board, n: Int, alive: () -> Boolean = { true }): List<Step>? { for (k in 2 until n) all(b, k, most = 1, alive = alive).firstOrNull()?.let { return it }; return null }
    /** Said as a recipe: "pin A, opening BC". [name] gives the letter of a mark. */
    fun say(s: Step, name: (String) -> String): String = when (s) { is Swing -> "pin ${name(s.pin)}, opening ${(s.by as? Taken)?.let { listOf(name(it.a), name(it.b)).sorted().joinToString("") } ?: "by hand"}"; is Lath -> "lath ${listOf(name(s.a), name(s.b)).sorted().joinToString("")}"; is Dot -> "a dot by eye" }
    /** One text for a recipe, whatever the order of its strokes, to compare answers with. */
    fun code(steps: List<Step>, name: (String) -> String = { it }) = steps.map { say(it, name) }.sorted().joinToString("; ")
}
