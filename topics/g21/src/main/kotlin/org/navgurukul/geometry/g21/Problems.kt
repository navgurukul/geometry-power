package org.navgurukul.geometry.g21

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.area
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.perimeter
import org.navgurukul.geometry.core.geo.signedArea
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Problem
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/** What a question shows. */
internal sealed interface Task {
    /** Lines from the tip to the base. Which one is the height? */
    class Height(val b: Double, val h: Double, val foot: Double, val lines: List<Line>) : Task
    class Line(val id: String, val to: P)
    class Push(val b: Double, val side: Slant, val back: Boolean) : Task
    class Tri(val b: Double, val h: Double, val foot: Double, val left: Double?, val right: Double?) : Task
    class Level(val hill: Hill, val ask: What) : Task
    enum class What { LEVEL, AREA, WALL }
    /** Two shapes between the same rails, or each with its numbers. */
    class Pair(val a: Lying, val b: Lying, val told: Boolean) : Task
    /** What it covers is known, and one length is not. */
    class Back(val ps: List<P>, val b: Double, val h: Double, val covers: Double?, val second: Slant?) : Task
    class Mixed(val out: List<P>, val hole: List<P>?, val whole: Double, val parts: List<Part>, val marks: List<Mark>) : Task
    /** A piece of a mixed shape, and what it covers; the last may be cut out. */
    class Part(val easy: Easy, val out: Boolean = false)
    /** A length written between two points; [square] marks it as measured square-on, with a dashed line. */
    class Mark(val a: P, val b: P, val text: String, val inner: Boolean = false)
    class Tie(val yard: Yard) : Task
}
/** A four- or three-cornered shape on its base: [c] is the side above (0 for a triangle), [off] how far it is pushed. */
internal data class Lying(val b: Double, val c: Double, val h: Double, val off: Double) { val ps get() = trap(b, c, h, off); val holds get() = (b + c) / 2 * h; val slant get() = max(ps[0] far ps.last(), ps[1] far ps[2]) }

internal class Q(override val family: String, override val difficulty: Double, override val answer: String, override val bugAnswers: Map<String, String>, val task: Task, val say: String, val unit: String, val hints: List<String>, val stage: Int,
                 /** A wrong rule that can give more than one number: the others. */ val also: Map<String, List<String>> = emptyMap()) : Problem {
    /** The same question, with the wrong rule named by the number it gave this time. */
    fun heard(given: String): Q = also.entries.firstOrNull { given in it.value }?.let { Q(family, difficulty, answer, bugAnswers + (it.key to given), task, say, unit, hints, stage, also) } ?: this
    /** The wrong rule behind this answer, if one fits. */
    fun bug(given: String): String? = if (given == answer) null else also.entries.firstOrNull { given in it.value }?.key ?: bugAnswers.entries.firstOrNull { it.value == given }?.key
}

/** What a shape is a picture of, in the learner's own world. */
private class Noun(val life: Life, val name: String, val unit: String, val it: String)

internal object Make {
    const val HEIGHT = "which-height"; const val PUSH = "push-area"; const val TRI = "tri-area"; const val LEVEL = "level-line"; const val SAME = "same-or-not"; const val BACK = "back-height"; const val MIXED = "mixed-shape"; const val TIE = "tie-cloth"
    /** How easy and how hard each family can be. */
    private val span = mapOf(HEIGHT to 0.10..0.35, PUSH to 0.12..0.44, TRI to 0.22..0.62, LEVEL to 0.18..0.50, SAME to 0.20..0.45, BACK to 0.35..0.70, MIXED to 0.35..0.70, TIE to 0.42..0.86)

    private val lean = listOf(Noun(Life.FARM, "a field", "m", "field"), Noun(Life.COOKING, "a tray of barfi", "cm", "tray"), Noun(Life.SHOP, "a price board", "cm", "board"), Noun(Life.ART, "a poster", "cm", "poster"), Noun(Life.BUILD, "a sheet of glass", "cm", "sheet"), Noun(Life.TRAVEL, "a parking strip", "m", "strip"), Noun(Life.SPORT, "a team badge", "cm", "badge"), Noun(Life.SCIENCE, "a slice of crystal", "mm", "slice"))
    private val three = listOf(Noun(Life.FARM, "a corner field", "m", "field"), Noun(Life.SHOP, "a shade cloth", "m", "cloth"), Noun(Life.ART, "a piece of silk", "cm", "piece"), Noun(Life.BUILD, "a roof panel", "m", "panel"), Noun(Life.SPORT, "a pennant", "cm", "pennant"), Noun(Life.GAMES, "a board piece", "cm", "piece"), Noun(Life.TRAVEL, "a boat's sail", "m", "sail"), Noun(Life.MUSIC, "a stage corner", "m", "corner"))
    private fun List<Noun>.pick(rng: Random, world: World): Noun { val l = world.pick(rng, map { it.life }); return filter { it.life == l }.random(rng) }
    private fun String.cap() = replaceFirstChar { it.uppercase() }

    fun near(rng: Random, want: Double, world: World): Q {
        val fits = span.filter { want in it.value.start - 0.05..it.value.endInclusive + 0.05 }.keys.ifEmpty { if (want < 0.2) setOf(HEIGHT, PUSH) else setOf(TIE) }
        val family = (if (want > 0.62) fits + TIE else fits).toList().random(rng)
        return List(if (family == TIE) 1 else 40) { of(family, rng, world, want) }.minBy { abs(it.difficulty - want) + rng.nextDouble() * 0.05 } }
    fun of(family: String, rng: Random, world: World, want: Double = rng.nextDouble()): Q = when (family) { HEIGHT -> height(rng, world); PUSH -> push(rng, world); TRI -> tri(rng, world); LEVEL -> level(rng); SAME -> same(rng, world); BACK -> back(rng, world); MIXED -> mixed(rng, world); else -> tie(rng, want) }

    private fun bugs(truth: String, vararg all: Pair<String, Double?>) = all.mapNotNull { (k, v) -> v?.takeIf { it > 0 }?.let { k to num(it) } }.filter { it.second != truth }.toMap()
    private val early = listOf("Is anything 'added' or 'lost' when it leans?", "Is your line 'square-on' to the base?", "What straight 'box' would hold just as much?")
    private val half = listOf("If it stood on this side, how 'tall' would it be?", "Which line is 'square-on' to the base?", "What 'box' would hold two of these?")
    private val late = listOf("How 'wide' is it half-way up?", "Which piece could you 'cut', turn or borrow?", "Which length did nobody 'need'?")

    /** A triangle with every length exact. */
    private class Even3(val b: Double, val h: Double, val foot: Double, val left: Double, val right: Double)
    private val triangles: List<Even3> by lazy { val out = ArrayList<Even3>(); for ((_, ss) in Even.by) for (s in ss) {
        fun put(b: Double, foot: Double, l: Double, r: Double) { if (b == Math.rint(b) && b in 3.0..20.0 && fair(tri(b, s.h, foot), b, s.h)) out += Even3(b, s.h, foot, l, r) }
        put(s.run, s.run, s.s, s.h) // square at the right end: the tip is over it
        for (t in ss) { put(s.run + t.run, s.run, s.s, t.s); if (t.run > s.run) { put(t.run - s.run, t.run, t.s, s.s); put(t.run - s.run, -s.run, s.s, t.s) } } }; out }
    private val inside3 by lazy { triangles.filter { it.foot > 0 && it.foot < it.b } }; private val over3 by lazy { triangles.filter { it.foot == it.b } }; private val outside3 by lazy { triangles.filter { overhang(it.b, it.foot) > 0 && overhang(it.b, it.foot) <= 1.4 * it.b } }
    private fun three(rng: Random) = when (rng.nextInt(10)) { in 0..3 -> inside3; in 4..5 -> over3; else -> outside3 }.random(rng)

    fun height(rng: Random, world: World): Q { val n = three.pick(rng, world)
        while (true) { val t = three(rng); val h = t.h; val b = t.b; val foot = t.foot; val out = overhang(b, foot) > 0; val tip = P(foot, h)
            // The feet of the lines on the base line. Every two must be told apart by eye: at least 13° between them at the tip.
            val lines = arrayListOf(Task.Line("square", P(foot, 0.0))); fun add(id: String, x: Double) { val p = P(x, 0.0); if (lines.none { angle(it.to, tip, p) < 13.0 }) lines += Task.Line(id, p) }
            add("middle", b / 2); val near = if (abs(foot) < abs(foot - b)) 0.0 else b; add("side", b - near); add("side", near); if (lines.count { it.id == "side" } < 2) add("other", if (foot < b / 2) b * 0.78 else b * 0.22)
            if (lines.size < 3 || lines.none { it.id == "middle" }) continue
            val d = 0.10 + (if (foot == 0.0 || foot == b) 0.05 else 0.0) + (if (out) 0.20 else 0.0)
            return Q(HEIGHT, d, "square", mapOf(Bug.MIDDLE to "middle", Bug.SLANT to "side"), Task.Height(b, h, foot, lines.sortedBy { it.to.x }), "The ${n.it} stands on its 'blue' side. Tap its 'height'.", n.unit, listOf("If it stood on the blue side, how 'tall' would it be?", "A height runs 'square-on' to the side it stands on."), 1) } }

    fun push(rng: Random, world: World): Q { val n = lean.pick(rng, world)
        while (true) { val s = Even.all.random(rng); val b = rng.nextInt(3, 21).toDouble(); val h = s.h; if (s.run < 1 || s.run > 1.2 * h || !fair(leaning(b, h, s.run), b, h)) continue
            val d = 0.12 + (if (s.s % 1.0 == 0.0) 0.12 else 0.0) + (if (b < h) 0.10 else 0.0) + if (s.run > b) 0.10 else 0.0; val a = num(b * h)
            return Q(PUSH, d, a, bugs(a, Bug.SLANT to b * s.s, Bug.EDGES to 2 * (b + s.s)), Task.Push(b, s, rng.nextBoolean()), "${n.name.cap()} that leans. How many ${n.unit}² does it 'cover'?", "${n.unit}²", early, 2) } }

    fun tri(rng: Random, world: World): Q { val n = three.pick(rng, world); val t = three(rng); val o = overhang(t.b, t.foot); val which = rng.nextInt(3); val r = t.right.takeIf { which != 1 && t.foot != t.b }; val l = t.left.takeIf { which != 0 || r == null }
        val full = t.b * t.h; val a = num(full / 2); val d = 0.22 + (if (t.foot == t.b) 0.08 else 0.0) + (if (o > 0) 0.22 else 0.0) + if (full % 2 != 0.0) 0.10 else 0.0
        val round = if (t.foot == t.b) t.b + t.h + t.left else if (l != null && r != null) t.b + l + r else null; val foot = if (o > 0) (t.b + o) * t.h / 2 else null
        // What the leaning sides on show would give, halved or not, unless another slip gives the same.
        val slant = listOfNotNull(l, r).flatMap { listOf(t.b * it / 2, t.b * it) }.filter { x -> listOfNotNull(full / 2, full, round, foot).none { same(it, x) } }.map(::num).distinct()
        return Q(TRI, d, a, bugs(a, Bug.HALF to full, Bug.FOOT to foot, Bug.EDGES to round) + (slant.firstOrNull()?.let { mapOf(Bug.SLANT to it) } ?: emptyMap()),
            Task.Tri(t.b, t.h, t.foot, l, r), "${n.name.cap()} with three sides. How many ${n.unit}² does it 'cover'?", "${n.unit}²", half, 2, if (slant.size > 1) mapOf(Bug.SLANT to slant) else emptyMap()) }

    fun level(rng: Random): Q { while (true) { val a = rng.nextInt(0, 13); val b = rng.nextInt(0, 13); val w = rng.nextInt(2, 16); if (abs(a - b) < 2 || max(a, b) < 3 || max(a, b) > 1.6 * w || w > 4 * max(a, b)) continue
        val hill = Hill(a.toDouble(), b.toDouble(), w.toDouble()); val m = hill.mean; val odd = if (m % 1.0 != 0.0) 0.07 else 0.0; val top = max(hill.a, hill.b)
        return when (rng.nextInt(3)) {
            0 -> { val t = num(m); Q(LEVEL, 0.18 + odd, t, levelBugs(hill), Task.Level(hill, Task.What.LEVEL), "Made 'level' with its own soil, how many m 'high' will this ground be?", "m", late, 2) }
            1 -> { val t = num(hill.holds); val flat = min(a, b) == 0 // a three-cornered hill: the whole box is the forgotten half
                Q(LEVEL, 0.28 + odd, t, if (flat) bugs(t, Bug.HALF to top * hill.w) else bugs(t, Bug.WALL to top * hill.w, Bug.HALF to (hill.a + hill.b) * hill.w), Task.Level(hill, Task.What.AREA), "The cut face of this hill. How many m² does it 'cover'?", "m²", late, 3) }
            else -> { val t = num(hill.b); Q(LEVEL, 0.43 + odd, t, bugs(t, Bug.HALF to m - hill.a), Task.Level(hill, Task.What.WALL), "This ground came level at '${nice(m)} m'. How 'high' was the 'other' wall?", "m", listOf("What was 'cut' from one side fills the other.", "The level lies 'half-way' between the two walls.", "How far is it from the known wall to the level?"), 3) } } } }

    fun same(rng: Random, world: World): Q { while (true) { val told = rng.nextInt(10) < 6; val want = rng.nextInt(10) < 6; val h = rng.nextInt(4, 9).toDouble()
        fun some(b: Double, c: Double, h: Double) = Lying(b, c, h, (rng.nextInt(-2, 9)).toDouble())
        val x: Lying; val y: Lying
        if (!told) { val b = rng.nextInt(4, 8).toDouble(); val u = if (rng.nextBoolean()) b else 0.0; x = some(b, u, h); y = if (want) (if (u == 0.0 && rng.nextBoolean() && b % 2 == 0.0) some(b / 2, b / 2, h) else some(b, u, h)) else some(b + 3, if (u == 0.0) 0.0 else b + 3, h) }
        else { val s = Even.all.filter { it.run in 1.0..7.0 && it.h in 4.0..9.0 }; val p = s.random(rng); val b = rng.nextInt(4, 10).toDouble(); x = Lying(b, b, p.h, p.run); y = if (want) Lying(b, b, p.h, 0.0) else { val g = s.random(rng); val c = rng.nextInt(4, 10).toDouble(); if (same(p.s, g.s) && c == b && rng.nextBoolean()) Lying(c, c, g.s, 0.0) else Lying(c, c, g.h, g.run) } }
        if (x == y || abs(x.off - y.off) < 2 && !told) continue; if (want != same(x.holds, y.holds)) continue; if (!want && max(x.holds, y.holds) < 1.3 * min(x.holds, y.holds)) continue
        if (!fair(x.ps, x.b, x.h) || !fair(y.ps, y.b, y.h)) continue; if (told && listOf(x, y).any { Math.abs(it.slant * 2 - Math.rint(it.slant * 2)) > 1e-6 }) continue
        val (a, b) = if (rng.nextBoolean()) x to y else y to x; fun more(p: Double, q: Double, by: Double = 1.02) = if (p > by * q) "A" else if (q > by * p) "B" else "same"
        val truth = more(a.holds, b.holds); val longer = more(perimeter(a.ps), perimeter(b.ps)); val slant = more(a.b * (a.ps[0] far a.ps.last()), b.b * (b.ps[0] far b.ps.last()), 1.0000001); val n = lean.pick(rng, world)
        val d = 0.20 + (if (truth == "same") 0.15 else 0.0) + if (!told) 0.10 else 0.0
        return Q(SAME, d, truth, mapOf(Bug.LONGER to longer).filterValues { it != truth && it != "same" } + mapOf(Bug.SLANT to slant).filterValues { it != truth && told }, Task.Pair(a, b, told), if (told) "Two ${if (n.it == "sheet") "sheets of glass" else "cloths"}, A and B. Which 'covers' more?" else "Both reach from rail to rail. Which 'covers' more?", n.unit, listOf("Is anything 'added' or 'lost' when a shape leans?", "Look 'square-on': how tall is each? How wide?"), 2) } }

    private val seconds: List<Pair<Double, Slant>> by lazy { Even.all.flatMap { s -> (3..20).map { it.toDouble() to s } }.filter { (b, s) -> val h2 = b * s.h / s.s; abs(h2 * 2 - Math.rint(h2 * 2)) < 1e-9 && h2 >= 2 && s.s != b } }
    fun back(rng: Random, world: World): Q { while (true) { val flat = rng.nextBoolean(); val second = rng.nextInt(10) < 4
        if (second) { val (b, s) = seconds.random(rng); val ps = if (flat) tri(b, s.h, s.run) else leaning(b, s.h, s.run); if (!fair(ps, b, s.h) || same(b, s.s)) continue; val h2 = b * s.h / s.s; val t = num(h2); val n = (if (flat) three else lean).pick(rng, world)
            return Q(BACK, 0.35 + (if (flat) 0.10 else 0.0) + 0.20 + (if (h2 % 1.0 != 0.0) 0.05 else 0.0), t, bugs(t, Bug.SLANT to b), Task.Back(ps, b, s.h, null, s), "Now it stands on its '${nice(s.s)} ${n.unit}' side. How many ${n.unit} 'high' is it?", n.unit, listOf("It is the same ${n.it}. How much does it 'cover'?", "Turned round, it covers the 'same'.", "Side × height comes out the 'same' both times."), 3) }
        val b = rng.nextInt(3, 17).toDouble(); val h = rng.nextInt(4, 31) / 2.0; val run = rng.nextInt(-3, 8).toDouble(); val ps = if (flat) tri(b, h, run) else leaning(b, h, run); if (!fair(ps, b, h)) continue; val holds = if (flat) b * h / 2 else b * h; val t = num(h); val n = (if (flat) three else lean).pick(rng, world)
        return Q(BACK, 0.35 + (if (flat) 0.10 else 0.0) + (if (h % 1.0 != 0.0) 0.05 else 0.0), t, if (flat) bugs(t, Bug.HALF to holds / b) else emptyMap(), Task.Back(ps, b, h, holds, null), "This ${n.it} 'covers' ${nice(holds)} ${n.unit}². How many ${n.unit} 'high' is it?", n.unit, listOf("Think of the straight 'box' that holds as much.", if (flat) "Two of these fill one 'box'." else "Its 'box' is as wide as the base.", "What times the base gives that box?"), 3) } }

    fun mixed(rng: Random, world: World): Q { while (true) { val w = 2.0 * rng.nextInt(3, 8); val h = rng.nextInt(3, 9).toDouble(); val r = rng.nextInt(2, 7).toDouble(); val find = rng.nextInt(10) < 4; val hole = rng.nextInt(10) < 6; val real = rng.nextBoolean(); val kind = rng.nextInt(3)
        // What it is called fits its outline: a wall under a roof, a leaning board, an arrow.
        val n = if (!real) Noun(Life.ART, if (kind == 2) "a paper arrow" else "a paper shape", "cm", "shape") else when (kind) { 0 -> Noun(Life.BUILD, "the end wall of a house", "m", "wall"); 1 -> Noun(Life.BUILD, "a leaning board", "cm", "board"); else -> Noun(Life.TRAVEL, "an arrow sign", "cm", "sign") }
        val out: List<P>; val parts = ArrayList<Task.Part>(); val marks = ArrayList<Task.Mark>(); val cut: List<P>?
        when (kind) {
            0 -> { // a wall under a roof, perhaps with a door
                val tip = rng.nextInt(1, w.toInt()).toDouble(); if (r < w / 4 || r > w) continue; out = listOf(P(0.0, 0.0), P(w, 0.0), P(w, h), P(tip, h + r), P(0.0, h)); parts += Task.Part(Easy(w, w, h)); parts += Task.Part(Easy(w, 0.0, r))
                marks += Task.Mark(P(0.0, 0.0), P(w, 0.0), nice(w)); marks += Task.Mark(P(w, 0.0), P(w, h), nice(h)); marks += if (find) Task.Mark(P(tip, 0.0), P(tip, h + r), nice(h + r), true) else Task.Mark(P(tip, h), P(tip, h + r), nice(r), true)
                val dw = rng.nextInt(1, 4).toDouble(); val dh = rng.nextInt(2, 5).toDouble(); if (hole && (dh > h - 1 || dw > w - 3)) continue; val at = if (tip < w / 2) w - dw - 1 else 1.0; if (hole && tip in at - 0.6..at + dw + 0.6) continue
                cut = if (hole) box(dw, dh).map { it + P(at, 0.0) } else null; if (hole) { parts += Task.Part(Easy(dw, dw, dh), true); marks += Task.Mark(P(at, 0.0), P(at, dh), nice(dh)); marks += Task.Mark(P(at, dh), P(at + dw, dh), nice(dw)) } }
            1 -> { // a leaning sheet with a square or three-cornered window
                val off = rng.nextInt(1, 6).toDouble(); val tall = h + 2; out = leaning(w, tall, off); parts += Task.Part(Easy(w, w, tall)); marks += Task.Mark(P(0.0, 0.0), P(w, 0.0), nice(w)); marks += Task.Mark(P(off, tall), P(off, 0.0), nice(tall), true)
                val a = 2.0 * rng.nextInt(1, 3); val e = rng.nextInt(2, 4).toDouble(); val square = rng.nextBoolean(); val c = P(w / 2 + off / 2, tall / 2); val s = if (square) box(a, e) else tri(a, e, a / 2); if (w < off + a + 3 || tall < e + 2.5) continue
                cut = s.map { it + c - P(a / 2 - 0.6, e / 2) }; if (cut[0].x < off + 0.8) continue; parts += Task.Part(Easy(a, if (square) a else 0.0, e), true); marks += Task.Mark(cut[0], cut[1], nice(a)); marks += if (square) Task.Mark(cut[1], cut[2], nice(e)) else Task.Mark(P(cut[2].x, cut[0].y), cut[2], nice(e), true) }
            else -> { // an arrow: a box with a three-cornered head
                val head = h + 2.0 * rng.nextInt(1, 3); if (r < head / 3) continue; val y = (head - h) / 2; out = listOf(P(0.0, y), P(w, y), P(w, 0.0), P(w + r, head / 2), P(w, head), P(w, y + h), P(0.0, y + h)); parts += Task.Part(Easy(w, w, h)); parts += Task.Part(Easy(head, 0.0, r)); cut = null
                marks += Task.Mark(P(0.0, y), P(w, y), nice(w)); marks += Task.Mark(P(0.0, y + h), P(0.0, y), nice(h)); marks += if (find) Task.Mark(P(0.0, head), P(w + r, head), nice(w + r), false) else Task.Mark(P(w, head / 2), P(w + r, head / 2), nice(r), true); marks += Task.Mark(P(w + r, 0.0), P(w + r, head), nice(head)) } }
        val plus = parts.filter { !it.out }.sumOf { it.easy.holds }; val minus = parts.filter { it.out }.sumOf { it.easy.holds }; val a = plus - minus; if (a < 4 || minus > plus / 3) continue; val t = num(a)
        // One slip only: a three-cornered piece counted as a whole box, all else right.
        val full = parts.sumOf { p -> p.easy.let { if (it.c == 0.0) it.b * it.h else it.holds } * if (p.out) -1 else 1 }
        val d = 0.35 + (if (parts.size > 2) 0.10 else 0.0) + (if (minus > 0) 0.15 else 0.0) + if (find && kind != 1) 0.10 else 0.0
        return Q(MIXED, d, t, bugs(t, Bug.HOLE to if (minus > 0) plus + minus else null, Bug.HALF to if (full > 0 && full != a) full else null), Task.Mixed(out, cut, plus, parts, marks), "${n.name.cap()}${if (minus > 0) ", with a piece 'cut out'" else ""}. How many ${n.unit}² does it 'cover'?", "${n.unit}²", listOf("Which 'pieces' can you see in it?", "Is every piece there, or is one 'cut out'?", "Work out one piece at a 'time'."), 2) } }

    fun tie(rng: Random, want: Double): Q { val n = if (want < 0.5) 1 else if (want < 0.62) 2 else if (want < 0.80) 3 else 4; val y = Yards.make(rng, n, if (n >= 3 && (n == 4 || rng.nextBoolean())) (if (rng.nextInt(3) > 0) Yards.Kind.FOUR else Yards.Kind.SLANTED) else if (n == 2 && rng.nextBoolean()) Yards.Kind.SLANTED else Yards.Kind.PLAIN, one = true); return tie(y) }
    fun tie(y: Yard): Q { val n = y.stalls.size; val a = y.write(y.answer); val wrong = LinkedHashMap<String, String>(); y.byRule(Bug.HALF)?.let { wrong[Bug.HALF] = y.write(it) }; y.byRule(Bug.SLANT)?.let { wrong[Bug.SLANT] = y.write(it) }
        val d = 0.30 + 0.12 * (n - 1) + (if (y.stalls.any { it.tips == 2 }) 0.10 else 0.0) + if (y.stalls.any { it.slanted }) 0.10 else 0.0
        return Q(TIE, d, a, wrong.filterValues { it != a }, Task.Tie(y), if (n == 1) "Tie the cloth to the pole that gives this 'shade'." else "Tie each cloth to the pole that gives the 'shade' ordered.", "m²", listOf("How far 'out' from its wall must the cloth reach?", "Pull the tape 'square-on' to the wall."), 3) }

    /** The very first question: base 11, sides 13 and 20, and the height outside. */
    val first by lazy { val a = num(66.0); Q(TRI, 0.44, a, bugs(a, Bug.HALF to 132.0, Bug.SLANT to 71.5, Bug.FOOT to 96.0, Bug.EDGES to 44.0), Task.Tri(11.0, 12.0, -5.0, 13.0, 20.0), "How many cm² does this piece of cloth 'cover'?", "cm²", half, 2, mapOf(Bug.SLANT to listOf("71.5", "110", "143", "220"))) }
}
/** What the wrong rules make of the level of [h]. With no wall on one side, adding both walls and taking the taller one give the same number: then it counts as the forgotten half. */
internal fun levelBugs(h: Hill): Map<String, String> { val t = num(h.mean); return (if (min(h.a, h.b) <= 0.0) mapOf(Bug.HALF to num(h.a + h.b)) else mapOf(Bug.HALF to num(h.a + h.b), Bug.WALL to num(max(h.a, h.b)))).filterValues { it != t } }
/** True when the corners go round anticlockwise, as the generators promise. */
internal fun anti(ps: List<P>) = signedArea(ps) > 0
internal fun holdsOf(t: Task): Double? = when (t) { is Task.Push -> t.b * t.side.h; is Task.Tri -> area(tri(t.b, t.h, t.foot)); is Task.Mixed -> area(t.out) - (t.hole?.let(::area) ?: 0.0); is Task.Level -> t.hill.holds; is Task.Back -> area(t.ps); else -> null }
internal fun middleOf(t: Task.Height) = P(t.foot, t.h) far mid(P(0.0, 0.0), P(t.b, 0.0))
