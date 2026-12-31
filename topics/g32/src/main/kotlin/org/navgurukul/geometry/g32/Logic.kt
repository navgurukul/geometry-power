package org.navgurukul.geometry.g32

import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.geo.Net
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.Solid
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.centroid3
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.spin
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

// Boxes that are cut open, mats that fold up, lanterns, piles of crates and walks over a box. No Compose in here.

internal object Bug { const val ANY = "any-six"; const val FOUR = "needs-four-row"; const val NEAR = "nearest-side"; const val SEEN = "only-seen"; const val TWICE = "twice-counted"; const val FRONT = "front-is-all"; const val FACE = "face-then-edge"; const val ONE = "one-opening"
    val ALL = listOf(ANY, FOUR, NEAR, SEEN, TWICE, FRONT, FACE, ONE) }

/** One panel's place on squared paper: column, row (rows go up). */
internal typealias Cell = Pair<Int, Int>

// ------------------------------------------------ a box, taped along its edges

/** A solid made of card, taped along every edge. [gone]: faces it never had, such as the lid of a tray. Faces and edges keep the solid's own numbers. */
internal class Shell(val solid: Solid, val gone: Set<Int> = emptySet()) {
    val faces: List<Int> = solid.faces.indices.filter { it !in gone }
    /** The edges that hold two faces together. Only these can be cut, or folded. */
    val joints: List<Int> = solid.edges.indices.filter { solid.edges[it].left !in gone && solid.edges[it].right !in gone }
    /** Which edge lies along side k of a face, from its corner k to the next. */
    val along: List<IntArray> = solid.faces.map { c -> IntArray(c.size) { k -> val a = c[k]; val b = c[(k + 1) % c.size]; solid.edges.indexOfFirst { it.a == a && it.b == b || it.a == b && it.b == a } } }
    fun folds(cut: Set<Int>) = joints.filter { it !in cut }
    /** The faces that still hang together with [face]. */
    fun part(face: Int, cut: Set<Int>): Set<Int> { val seen = linkedSetOf(face); val todo = arrayListOf(face); while (todo.isNotEmpty()) { val f = todo.removeAt(todo.size - 1); for (e in along[f]) if (e in joints && e !in cut) { val g = across(e, f); if (seen.add(g)) todo += g } }; return seen }
    fun across(e: Int, f: Int) = solid.edges[e].let { if (it.left == f) it.right else it.left }
    fun pieces(cut: Set<Int>): List<Set<Int>> { val left = faces.toMutableSet(); val out = ArrayList<Set<Int>>(); while (left.isNotEmpty()) { val p = part(left.first(), cut); out += p; left -= p }; return out }
    /** The faces still joined in a ring, so that they cannot lie flat. */
    fun ring(cut: Set<Int>): Set<Int> = folds(cut).filter { e -> solid.edges[e].right in part(solid.edges[e].left, cut + e) }.flatMap { listOf(solid.edges[it].left, solid.edges[it].right) }.toSet()
    /** One piece, and nothing holds it in a ring. */
    fun liesFlat(cut: Set<Int>) = folds(cut).size == faces.size - 1 && pieces(cut).size == 1
    /** How many cuts every flat piece of this takes. */
    val needs get() = joints.size - faces.size + 1
    /** The folds a loose panel can swing on, when the box stands on [root]: beyond them nothing is held in a ring. */
    fun loose(cut: Set<Int>, root: Int): Set<Int> = folds(cut).filter { e -> val c = cut + e; val l = part(solid.edges[e].left, c); val r = part(solid.edges[e].right, c); if (solid.edges[e].right in l) false else { val far = if (root in l) r else l; folds(c).count { solid.edges[it].left in far } == far.size - 1 } }.toSet()
    /** Corners that a cut has reached. */
    fun reached(cut: Set<Int>): Set<Int> = cut.flatMap { listOf(solid.edges[it].a, solid.edges[it].b) }.toSet()
    /** The cuts, sorted into groups that touch each other. */
    fun cutGroups(cut: Set<Int>): Int { val left = cut.toMutableSet(); var n = 0; while (left.isNotEmpty()) { n++; val at = ArrayList(listOf(left.first())); left -= at[0]; while (at.isNotEmpty()) { val e = solid.edges[at.removeAt(at.size - 1)]; val near = left.filter { solid.edges[it].let { o -> o.a == e.a || o.a == e.b || o.b == e.a || o.b == e.b } }; left -= near.toSet(); at += near } }; return n }

    /** One swing on the way from a face to the face that stays still. */
    class Swing(val joint: Int, val at: V3, val axis: V3, val bend: Double)
    /** For every face, the swings that carry it, its own first. */
    fun hang(cut: Set<Int>, root: Int): List<List<Swing>> { val out = arrayOfNulls<List<Swing>>(solid.faces.size); out[root] = emptyList(); val todo = arrayListOf(root)
        while (todo.isNotEmpty()) { val p = todo.removeAt(0); for (e in along[p]) if (e in joints && e !in cut) { val f = across(e, p); if (out[f] != null) continue; val n = solid.normal(f); val m = solid.normal(p); out[f] = listOf(Swing(e, solid.corners[solid.edges[e].a], n cross m, acos((n dot m).coerceIn(-1.0, 1.0)) * 180 / PI)) + out[p]!!; todo += f } }
        return out.map { it ?: emptyList() } }
    /** Where the faces are when each joint is opened by [open]: 0 as in the box, 1 flat. */
    fun posed(hang: List<List<Swing>>, open: (Int) -> Double): List<List<V3>> = solid.faces.mapIndexed { f, c -> c.map { i -> hang[f].fold(solid.corners[i]) { p, s -> val t = open(s.joint); if (t == 0.0) p else spin(p, s.at, s.axis, s.bend * t) } } }

    /** The mat of a cube that lies flat, as squares: place i is where face i lies. */
    fun cells(cut: Set<Int>, root: Int = 0): List<Cell> { val flat = posed(hang(cut, root)) { 1.0 }.map { centroid3(it) }; val o = flat[root]; val side = solid.corners.maxOf { it.z }; return flat.map { ((it.x - o.x) / side).roundToInt() to ((it.y - o.y) / side).roundToInt() } }
    /** Cuts that leave every face as near to the first one as it can be, so that no two of them lie on each other. */
    fun star(): Set<Int> { val keep = ArrayList<Int>(); val seen = linkedSetOf(faces[0]); val todo = arrayListOf(faces[0]); while (todo.isNotEmpty()) { val f = todo.removeAt(0); for (e in along[f]) if (e in joints && seen.add(across(e, f))) { keep += e; todo += across(e, f) } }; return joints.toSet() - keep.toSet() }
    /** Cuts with one thing wrong and nothing else. */
    enum class Fault { CORNER, APART, LOOP }
    fun faults(cut: Set<Int>): Set<Fault> = setOfNotNull(Fault.CORNER.takeIf { reached(cut).size < solid.corners.size }, Fault.APART.takeIf { cutGroups(cut) > 1 }, Fault.LOOP.takeIf { pieces(cut).size > 1 })
    /** For a closed box: six cuts that miss a corner, six in two separate parts, or eight that drop a piece. */
    fun broken(f: Fault, rng: Random): Set<Int> { while (true) { val all = anyCuts(rng); val c = when (f) { Fault.LOOP -> all + joints.filter { it !in all }.random(rng); else -> all - all.random(rng) }; if (faults(c) == setOf(f)) return c } }
    /** Cuts that leave one flat piece, chosen by chance. */
    fun anyCuts(rng: Random): Set<Int> { val keep = ArrayList<Int>(); val at = IntArray(solid.faces.size) { it }; for (e in joints.shuffled(rng)) { val a = at[solid.edges[e].left]; val b = at[solid.edges[e].right]; if (a != b) { keep += e; for (i in at.indices) if (at[i] == b) at[i] = a } }; return joints.toSet() - keep.toSet() }
}

// ------------------------------------------------ shapes made of squares

internal object Shapes {
    fun norm(s: Collection<Cell>): List<Cell> { val x = s.minOf { it.first }; val y = s.minOf { it.second }; return s.map { it.first - x to it.second - y }.sortedWith(compareBy({ it.second }, { it.first })) }
    /** Turned by [q] quarters anticlockwise, turned over first if [over]. The panels keep their order. */
    fun turned(s: List<Cell>, q: Int, over: Boolean): List<Cell> { var c = if (over) s.map { -it.first to it.second } else s; repeat(q) { c = c.map { -it.second to it.first } }; val x = c.minOf { it.first }; val y = c.minOf { it.second }; return c.map { it.first - x to it.second - y } }
    /** The same for a shape and all its turned and turned-over copies. */
    fun key(s: Collection<Cell>): String { val l = s.toList(); return (0 until 8).minOf { i -> norm(turned(l, i % 4, i > 3)).joinToString("") { "${it.first}${it.second}" } } }
    fun joined(s: Collection<Cell>): Boolean { if (s.isEmpty()) return true; val all = s.toMutableSet(); val at = arrayListOf(all.first()); all -= at[0]; while (at.isNotEmpty()) { val (x, y) = at.removeAt(at.size - 1); for (n in listOf(x + 1 to y, x - 1 to y, x to y + 1, x to y - 1)) if (all.remove(n)) at += n }; return all.isEmpty() }
    /** The longest straight row, across or up. */
    fun row(s: Collection<Cell>): Int { val all = s.toSet(); return all.maxOf { (x, y) -> max(generateSequence(0) { it + 1 }.takeWhile { x + it to y in all }.count(), generateSequence(0) { it + 1 }.takeWhile { x to y + it in all }.count()) } }
    fun block(s: Collection<Cell>): Boolean { val all = s.toSet(); return all.any { (x, y) -> x + 1 to y in all && x to y + 1 in all && x + 1 to y + 1 in all } }
    fun closes(s: Collection<Cell>) = Solid.isNet(s)
    /** All 35 ways to join six squares, and the 11 of them that close. */
    val all: List<List<Cell>> by lazy { Solid.squares(6).map { norm(it) } }
    val mats: List<List<Cell>> by lazy { all.filter(::closes) }
    fun any(from: List<List<Cell>>, rng: Random) = turned(from.random(rng), rng.nextInt(4), rng.nextBoolean())
    val CROSS: List<Cell> = listOf(1 to 1, 0 to 1, 2 to 1, 3 to 1, 1 to 2, 1 to 0)
    val STAIRS: List<Cell> = listOf(0 to 0, 1 to 0, 1 to 1, 2 to 1, 2 to 2, 3 to 2)
    val ONE_SIDED: List<Cell> = listOf(0 to 0, 1 to 0, 2 to 0, 3 to 0, 0 to 1, 2 to 1)
    val BRICK: List<Cell> = listOf(0 to 0, 1 to 0, 2 to 0, 0 to 1, 1 to 1, 2 to 1)
    /** The panels that would lie on each other when folded, in pairs or more. */
    fun clashes(s: List<Cell>): List<List<Int>> { val at = Solid.roll(s); return s.indices.groupBy { at[s[it]] }.values.filter { it.size > 1 } }
}

/** Panels on squared paper, joined wherever they share a side, the first one lying still while the others fold. A side is called panel × 4 + k, with k = 0 below, 1 right, 2 above, 3 left. */
internal class Mat(val cells: List<Cell>) {
    val net: Net = Net.of(cells)
    val closes = Shapes.closes(cells)
    private val hinge = net.hinges.associateBy { it.face }
    fun a(side: Int): P = net.flat[side / 4][side % 4]
    fun b(side: Int): P = net.flat[side / 4][(side % 4 + 1) % 4]
    fun mid(side: Int): P = mid(a(side), b(side))
    /** The panels in space when panel i's own hinge is folded [t](i) of the way. */
    fun bent(t: (Int) -> Double): List<List<V3>> = net.flat.mapIndexed { i, f -> var ps = f.map { V3(it.x, it.y, 0.0) }; var h = hinge[i]
        while (h != null) { val c = centroid(net.flat[h.face]); val left = ((h.b - h.a) cross (c - h.a)) > 0; val from = if (left) h.a else h.b; val to = if (left) h.b else h.a; val u = t(h.face); if (u != 0.0) { val o = V3(from.x, from.y, 0.0); val d = V3(to.x - from.x, to.y - from.y, 0.0); val deg = h.bend * u; ps = ps.map { spin(it, o, d, deg) } }; h = hinge[h.parent] }
        ps }
    private fun up(panel: Int): List<Int> = generateSequence(hinge[panel]) { hinge[it.parent] }.map { it.face }.toList()
    /** The hinges that must fold to bring two panels together, each named by the panel that swings on it. */
    fun between(p: Int, q: Int): Set<Int> { val a = up(p).toSet(); val b = up(q).toSet(); return (a - b) + (b - a) }

    /** The side that each side meets in the closed box; for a mat that does not close, −1 where that is not one and only one. */
    val meets: IntArray by lazy { val shut = bent { 1.0 }; val at = HashMap<Triple<Int, Int, Int>, MutableList<Int>>()
        for (s in 0 until 4 * cells.size) { val m = (shut[s / 4][s % 4] + shut[s / 4][(s % 4 + 1) % 4]); at.getOrPut(Triple(m.x.roundToInt(), m.y.roundToInt(), m.z.roundToInt())) { ArrayList(2) } += s }
        IntArray(4 * cells.size) { -1 }.also { out -> for (l in at.values) if (l.size == 2) { out[l[0]] = l[1]; out[l[1]] = l[0] } } }
    /** The outer sides, going round the mat anticlockwise. */
    val outer: List<Int> by lazy { val all = cells.toSet(); fun free(s: Int): Boolean { val (x, y) = cells[s / 4]; return (when (s % 4) { 0 -> x to y - 1; 1 -> x + 1 to y; 2 -> x to y + 1; else -> x - 1 to y }) !in all }
        val from = (0 until 4 * cells.size).filter(::free).groupBy { a(it) }; val out = arrayListOf(from.values.first()[0]); while (true) { val here = b(out.last()); val next = from.getValue(here).let { l -> if (l.size == 1) l[0] else l.first { it / 4 == out.last() / 4 } }; if (next == out[0]) break; out += next }; out }
    /** The outline as points, one for each outer side. */
    val outline: List<P> by lazy { outer.map(::a) }
    /** Sides that touch on paper but tear apart in folding: where four panels lie round one point, the sheet can't hold. */
    val torn: Set<Int> by lazy { val held = net.hinges.map { setOf(it.face, it.parent) }.toSet(); (0 until 4 * cells.size).filter { s -> s !in outer && cells[s / 4].let { (x, y) -> when (s % 4) { 0 -> x to y - 1; 1 -> x + 1 to y; 2 -> x to y + 1; else -> x - 1 to y } }.let { setOf(s / 4, cells.indexOf(it)) } !in held }.toSet() }
    private fun around(p: P) = cells.count { (x, y) -> p.x.roundToInt() - x in 0..1 && p.y.roundToInt() - y in 0..1 }
    fun rim() = Rim(outer, outer.map { Knot(around(b(it)), 0) })
    /** How many pinches it takes, starting at an inner corner, until this side is joined. */
    val step: IntArray by lazy { val out = IntArray(4 * cells.size); var r = rim(); while (r.sides.isNotEmpty()) { val i = r.ready.minBy { r.knots[it].depth }; val n = r.knots[i].depth + 1; out[r.sides[i]] = n; out[r.sides[(i + 1) % r.sides.size]] = n; r = r.pinch(i) }; out }
    /** The nearest outer side of another panel, by eye; null when two are equally near. */
    fun nearest(side: Int): Int? { val m = mid(side); val by = outer.filter { it / 4 != side / 4 }.map { it to (mid(it) far m) }.sortedBy { it.second }; return if (by[1].second - by[0].second < 1e-6) null else by[0].first }
    /** The panel that lands facing this one. */
    fun facing(panel: Int): Int { val at = Solid.roll(cells); val want = at.getValue(cells[panel]) xor 1; return cells.indices.first { at[cells[it]] == want } }
}
/** A corner of the rim: how many panels meet there, and after how many pinches it came to be. */
internal class Knot(val panels: Int, val depth: Int)
/** The outer sides of a mat that are still open, in order. Knot i lies between side i and the next. */
internal class Rim(val sides: List<Int>, val knots: List<Knot>) {
    /** Where three panels meet: the two sides there are ready to be pinched together. */
    val ready get() = knots.indices.filter { knots[it].panels == 3 }
    /** The knot between two sides that lie next to each other on the rim. */
    fun between(s: Int, t: Int): Int? { val i = sides.indexOf(s); val j = sides.indexOf(t); val n = sides.size; if (i < 0 || j < 0 || i == j) return null; val both = listOf(i, j).filter { k -> sides[(k + 1) % n].let { it == s || it == t } }; return both.firstOrNull { knots[it].panels == 3 } ?: both.firstOrNull() }
    fun pinch(i: Int): Rim { val n = sides.size; if (n <= 2) return Rim(emptyList(), emptyList()); val j = (i + 1) % n; val h = (i - 1 + n) % n; val d = knots[i].depth + 1
        val new = Knot(knots[h].panels + knots[j].panels, maxOf(d, knots[h].depth, knots[j].depth)); val keep = (0 until n).filter { it != i && it != j }
        return Rim(keep.map { sides[it] }, keep.map { if (it == h) new else knots[it] }) }
}

// ------------------------------------------------ lanterns: one gold line

/** A lantern on a flat sheet. [line] gives, for a panel with gold on it, the two sides its line runs between when all is right. [spun]: how many quarters each panel is turned at the start. */
internal class Sheet(val mat: Mat, val line: Map<Int, Pair<Int, Int>>, val spun: List<Int>) {
    fun ends(panel: Int, turn: Int): Pair<Int, Int>? = line[panel]?.let { (it.first + turn).mod(4) to (it.second + turn).mod(4) }
    private fun has(side: Int, turns: List<Int>) = ends(side / 4, turns[side / 4])?.let { it.first == side % 4 || it.second == side % 4 } == true
    /** Where the light goes: the panels in order with the sides it comes in and goes out by. [stop]: the side where it can go no further, and the side it should have found gold on. */
    class Run(val steps: List<Triple<Int, Int, Int>>, val stop: Pair<Int, Int>?) { val closed get() = stop == null }
    fun run(turns: List<Int>): Run { val start = line.keys.min(); val (into, out) = ends(start, turns[start])!!; val steps = arrayListOf(Triple(start, into, out))
        while (true) { val last = steps.last(); val side = last.first * 4 + last.third; val to = mat.meets[side]; if (!has(to, turns)) return Run(steps, side to to); val q = to / 4; if (q == start) return Run(steps, null); val (a, b) = ends(q, turns[q])!!; steps += Triple(q, to % 4, if (a == to % 4) b else a) } }
    fun wins(turns: List<Int>) = run(turns).let { it.closed && it.steps.size == line.size }
    /** Every way to turn the panels that carry gold; the plain ones stay. */
    fun ways(): Sequence<List<Int>> { val ps = line.keys.sorted(); val n = 1 shl (2 * ps.size); return (0 until n).asSequence().map { w -> List(mat.cells.size) { p -> val i = ps.indexOf(p); if (i < 0) 0 else w shr (2 * i) and 3 } } }
    /** Of all turnings that match on every side in [pairs], how many there are and how many of them win. */
    fun guess(pairs: List<Pair<Int, Int>>): Pair<Int, Int> { var fit = 0; var win = 0; for (w in ways()) if (pairs.all { (s, t) -> has(s, w) == has(t, w) }) { fit++; if (wins(w)) win++ }; return fit to win }
    /** Sides that touch on paper. */
    val touching: List<Pair<Int, Int>> get() = (0 until 4 * mat.cells.size).filter { it !in mat.outer && mat.meets[it] > it }.map { it to mat.meets[it] }
    /** Outer sides that meet at the first pinch. */
    val first: List<Pair<Int, Int>> get() = mat.outer.filter { mat.step[it] == 1 && mat.meets[it] > it }.map { it to mat.meets[it] }
    val gold get() = line.keys.sorted()
}

internal object Lanterns {
    /** Every closed walk over [n] different panels of a closed mat, each once. */
    fun loops(mat: Mat, n: Int): List<List<Int>> { val near = List(6) { p -> (0..3).map { mat.meets[p * 4 + it] / 4 } }; val out = ArrayList<List<Int>>()
        fun go(w: List<Int>) { if (w.size == n) { if (w[0] in near[w.last()] && w[1] < w.last()) out += w; return }; for (q in near[w.last()]) if (q > w[0] && q !in w) go(w + q) }
        for (s in 0..5) go(listOf(s)); return out }
    fun line(mat: Mat, loop: List<Int>): Map<Int, Pair<Int, Int>> = loop.indices.associate { i -> val p = loop[i]; val side = { q: Int -> (0..3).first { mat.meets[p * 4 + it] / 4 == q } }; p to (side(loop[(i + loop.size - 1) % loop.size]) to side(loop[(i + 1) % loop.size])) }
    /** Turns every panel by chance, but not onto a win, and with something to mend on at least two panels. */
    fun mixed(mat: Mat, line: Map<Int, Pair<Int, Int>>, rng: Random): Sheet { repeat(60) { val s = Sheet(mat, line, List(6) { if (it in line) rng.nextInt(4) else 0 }); if (!s.wins(s.spun) && s.line.keys.count { p -> s.ends(p, s.spun[p])!!.toList().toSet() != line.getValue(p).toList().toSet() } >= 2) return s }
        return Sheet(mat, line, List(6) { if (it == line.keys.min()) 1 else 0 }) }
    /** Matching what touches on paper and what the first pinch joins is not enough here: it wins at most half the time. */
    fun deep(s: Sheet): Boolean { val (fit, win) = s.guess(s.touching + s.first); return 2 * win <= fit }
    /** The panel with most neighbours lies still while the others fold. */
    fun settled(cells: List<Cell>): List<Cell> { val all = cells.toSet(); val c = cells.maxBy { (x, y) -> listOf(x + 1 to y, x - 1 to y, x to y + 1, x to y - 1).count { it in all } }; return listOf(c) + (cells - c) }
    /** [level] 1 to 4. The mat is turned and turned over by chance. */
    fun make(level: Int, rng: Random): Sheet { repeat(200) { val from = if (level <= 3) Shapes.mats.filter { Shapes.row(it) == 4 } else Shapes.mats; val mat = Mat(settled(Shapes.any(from, rng))); val n = when (level) { 1 -> 3 + rng.nextInt(2); 2 -> 5; else -> 6 }
            val s = mixed(mat, line(mat, loops(mat, n).random(rng)), rng); if (level < 4 || deep(s)) return s }
        return make(3, rng) }
    /** Panels that may be torn off so that the other six close. */
    fun tears(cells: List<Cell>) = cells.indices.filter { i -> val left = cells - cells[i]; Shapes.joined(left) && Shapes.closes(left) }
    /** Seven squares of which exactly one has to go; that one is last. */
    fun seven(rng: Random): List<Cell> { while (true) { val six = Shapes.any(Shapes.mats, rng); val all = six.toSet(); val c = six.flatMap { (x, y) -> listOf(x + 1 to y, x - 1 to y, x to y + 1, x to y - 1) }.filter { it !in all }.random(rng); val seven = six + c; if (tears(seven) == listOf(6)) return seven } }
    /** Every end is matched where panels touch on paper and at the inner corners, and nothing else is looked at: how a friend in a hurry would turn them. */
    fun hurried(s: Sheet, rng: Random): List<Int> { val pairs = s.touching + s.first; val ok = s.ways().filter { w -> pairs.all { (a, b) -> val x = s.ends(a / 4, w[a / 4])?.toList().orEmpty(); val y = s.ends(b / 4, w[b / 4])?.toList().orEmpty(); (a % 4 in x) == (b % 4 in y) } }.toList(); return ok.random(rng) }
}

// ------------------------------------------------ piles of crates

/** Stacks of crates on a floor [w] wide and [d] deep. Stack (x, y): x from the left, y from the front. */
internal data class Pile(val w: Int, val d: Int, val h: List<Int>) {
    fun at(x: Int, y: Int) = h[x + y * w]
    val total get() = h.sum()
    /** What a photo from the front shows: how high each column is. */
    val front get() = List(w) { x -> (0 until d).maxOf { at(x, it) } }
    /** From the right: the front of the pile is on the left of this photo. */
    val side get() = List(d) { y -> (0 until w).maxOf { at(it, y) } }
    val top get() = h.map { it > 0 }
    fun with(x: Int, y: Int, by: Int) = copy(h = h.toMutableList().also { it[x + y * w] += by })
    fun looksLike(o: Pile) = w == o.w && d == o.d && front == o.front && side == o.side && top == o.top
    /** Stacks whose top crate could go without any photo noticing. */
    fun spare() = h.indices.filter { h[it] > 1 && with(it % w, it / w, -1).looksLike(this) }
    /** As many crates as these three photos allow. */
    fun fullest() = copy(h = h.indices.map { if (h[it] > 0) min(front[it % w], side[it / w]) else 0 })
    /** As few as they allow: every way is tried. */
    fun leanest(): Pile { val most = fullest().h; val f = front; val s = side; var best = most; var least = most.sum(); val now = IntArray(h.size)
        fun go(i: Int, sum: Int) { if (sum + (i until h.size).count { most[it] > 0 } >= least) return
            if (i == h.size) { if ((0 until w).all { x -> (0 until d).maxOf { now[x + it * w] } == f[x] } && (0 until d).all { y -> (0 until w).maxOf { now[it + y * w] } == s[y] }) { best = now.toList(); least = sum }; return }
            for (v in (if (most[i] == 0) 0..0 else 1..most[i])) { now[i] = v; go(i + 1, sum + v) } }
        go(0, 0); return copy(h = best) }
    companion object { fun full(n: Int) = Pile(n, n, List(n * n) { n })
        fun any(w: Int, d: Int, rng: Random, hole: Boolean): Pile { while (true) { val p = Pile(w, d, List(w * d) { 1 + rng.nextInt(3) }.toMutableList().also { if (hole) it[rng.nextInt(it.size)] = 0 }); if (p.front.min() > 0 && p.side.min() > 0 && p.h.max() > 1) return p } } }
}

// ------------------------------------------------ the shortest way over a box

/** A box with a corner A (front, left, at the bottom) and a goal B on the top edge at the right, [to] deep: the far corner unless something else is said. */
internal data class Brick(val w: Int, val d: Int, val h: Int, val to: Int = d) {
    /** Which two faces the walk crosses, and so which edge it goes over. */
    enum class Over { WALLS, FRONT_TOP, LEFT_TOP }
    /** The square of the straight line when the two faces lie flat side by side. */
    fun square(o: Over) = when (o) { Over.WALLS -> (w + to) * (w + to) + h * h; Over.FRONT_TOP -> w * w + (to + h) * (to + h); Over.LEFT_TOP -> (w + h) * (w + h) + to * to }
    fun line(o: Over): Exact = Exact.root(square(o))
    val best get() = Over.entries.minBy { square(it) }
    val shortest get() = line(best)
    /** The best walk made of one face's diagonal and then an edge, to the far corner. */
    val faceThenEdge: Exact get() = listOf(Triple(w, h, d), Triple(d, h, w), Triple(w, d, h)).map { (a, b, c) -> Exact.root(a * a + b * b) + c }.min()
    /** On which sheet that walk lies, and where on it the corner is, counted from A across and up. */
    val lazy: Pair<Over, Pair<Int, Int>> get() = listOf(Triple(w, h, d) to (Over.FRONT_TOP to (w to h)), Triple(d, h, w) to (Over.LEFT_TOP to (d to h)), Triple(w, d, h) to (Over.FRONT_TOP to (0 to h))).minBy { (s, _) -> Exact.root(s.first * s.first + s.second * s.second) + s.third }.second
    val solid: Solid by lazy { Solid.box(w, d, h) }
    val a get() = V3(-w / 2.0, -d / 2.0, 0.0)
    val b get() = V3(w / 2.0, -d / 2.0 + to, h.toDouble())
    /** The two ends of the edge the walk goes over. */
    fun edge(o: Over): Pair<V3, V3> = when (o) { Over.WALLS -> V3(w / 2.0, -d / 2.0, 0.0) to V3(w / 2.0, -d / 2.0, h.toDouble()); Over.FRONT_TOP -> V3(-w / 2.0, -d / 2.0, h.toDouble()) to V3(w / 2.0, -d / 2.0, h.toDouble()); Over.LEFT_TOP -> V3(-w / 2.0, -d / 2.0, h.toDouble()) to V3(-w / 2.0, d / 2.0, h.toDouble()) }
    /** The face the walk starts on, and the one it ends on, as [Solid.box] numbers them: bottom, top, front, right, back, left. */
    fun faces(o: Over): Pair<Int, Int> = when (o) { Over.WALLS -> 2 to 3; Over.FRONT_TOP -> 2 to 1; Over.LEFT_TOP -> 5 to 1 }
    /** The walk's length when it crosses that edge [t] of the way along. */
    fun via(o: Over, t: Double): Double { val (p, q) = edge(o); val m = p + (q - p) * t; return (a far m) + (m far b) }
    /** Where along the edge the shortest one crosses. */
    fun tight(o: Over): Double = when (o) { Over.WALLS -> w.toDouble() / (w + to); Over.FRONT_TOP -> h.toDouble() / (to + h); Over.LEFT_TOP -> to.toDouble() * h / (w + h) / d }
}

/** Reads a length the way it is printed on screen: 26.2 */
internal fun cm(v: Double): String { val t = Math.round(v * 10); return if (t % 10 == 0L) "${t / 10}" else "${t / 10}.${abs(t % 10)}" }
/** The same with its first decimal always there, so that a changing number keeps its shape: 30.0 */
internal fun tenth(v: Double): String { val t = Math.round(v * 10); return "${t / 10}.${abs(t % 10)}" }
