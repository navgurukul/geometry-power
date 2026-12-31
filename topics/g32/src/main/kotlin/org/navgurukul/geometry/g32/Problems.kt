package org.navgurukul.geometry.g32

import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.geo.Solid
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.core.geo.regular
import org.navgurukul.geometry.core.learn.Form
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Problem
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** What a question counts. The first three are on the solid, the others on the way to its mat. */
internal enum class What(val word: String) { FACES("faces"), EDGES("edges"), CORNERS("corners"), CUTS("cuts"), FOLDS("folds"), SIDES("red sides") }

/** A prism or a pyramid with [n] sides round its base, standing, lying on a side, or (pyramids) balanced on its tip. */
internal data class Body(val prism: Boolean, val n: Int, val down: Boolean) {
    val solid: Solid by lazy { val base = regular(n, from = -90.0 - 180.0 / n); if (prism) Solid.prism(base, 1.7) else Solid.pyramid(base, V3(0.0, 0.0, 1.7)) }
    /** The corners as it stands here, on the floor z = 0. */
    val points: List<V3> by lazy { val c = solid.corners.map { if (!down) it else if (prism) V3(it.x, -it.z + 0.85, it.y) else V3(it.x, -it.y, -it.z) }; val low = c.minOf { it.z }; c.map { it - V3(0.0, 0.0, low) } }
    val name get() = if (prism) (if (n == 4) "box" else "prism") else "pyramid"
    /** How it stands there. */
    val pose get() = if (!down) "standing on the table" else if (prism) "lying on its side" else "standing on its tip"
    val base get() = when (n) { 3 -> "three"; 4 -> "four"; 5 -> "five"; 6 -> "six"; 7 -> "seven"; else -> "eight" }
    fun count(w: What) = when (w) { What.FACES -> solid.faces.size; What.EDGES -> solid.edges.size; What.CORNERS -> solid.corners.size; What.CUTS -> solid.corners.size - 1; What.FOLDS -> solid.faces.size - 1; What.SIDES -> 2 * (solid.corners.size - 1) }
    /** Which faces look at us from there. */
    fun front(turn: Double, lift: Double): List<Boolean> { val t = turn * PI / 180; val l = lift * PI / 180; val eye = V3(sin(t) * cos(l), -cos(t) * cos(l), sin(l)); return solid.faces.map { f -> val p = f.map { points[it] }; (((p[1] - p[0]) cross (p[2] - p[1])).unit dot eye) > 0.03 } }
    /** The same count from what the picture shows without its dashed lines. */
    fun seen(w: What, turn: Double, lift: Double): Int { val f = front(turn, lift); val faces = f.count { it }; val edges = solid.edges.count { f[it.left] || f[it.right] }; val corners = solid.faces.indices.filter { f[it] }.flatMap { solid.faces[it] }.toSet().size
        return when (w) { What.FACES -> faces; What.EDGES -> edges; What.CORNERS -> corners; What.CUTS -> corners - 1; What.FOLDS -> faces - 1; What.SIDES -> 2 * (corners - 1) } }
}

internal sealed interface Task {
    /** One card: does it close? Or four: which ones do? */
    class Cards(val cards: List<List<Cell>>) : Task
    class Meets(val cells: List<Cell>, val side: Int) : Task { val mat = Mat(cells); /** Sides are called by how many steps they are round the rim from the marked one, anticlockwise. */ fun name(s: Int) = mat.outer.let { "side ${(it.indexOf(s) - it.indexOf(side)).mod(it.size)}" }; fun side(name: String) = mat.outer.let { it[(it.indexOf(side) + name.removePrefix("side ").toInt()) % it.size] } }
    class Facing(val cells: List<Cell>, val panel: Int) : Task { val mat = Mat(cells); fun name(p: Int) = "panel ${"ABCDEF"[p]}" }
    class Count(val body: Body, val what: What, val drawn: Boolean, val turn: Double, val lift: Double) : Task
    enum class Shot { SIDE, FEWEST, MOST }
    class Photos(val pile: Pile, val ask: Shot) : Task
    class Walk(val brick: Brick, val drawn: Boolean, val thing: String) : Task
}

internal class Q(override val family: String, difficulty: Double, override val answer: String, bugs: Map<String, String>, val task: Task, /** How deep the question goes: 1 looks, 2 properties, 3 links. */ val stage: Int) : Problem {
    override val difficulty = difficulty.coerceIn(0.0, 1.0)
    override val bugAnswers = bugs.filterValues { it.isNotEmpty() && it != answer }
    /** The question in words. */
    val say: String get() = when (val t = task) {
        is Task.Cards -> if (t.cards.size == 1) "Will this mat of six panels 'close' into a box?" else "Tap every mat that 'closes' into a box."
        is Task.Meets -> "Which side will 'meet' the marked one when this mat folds up?"
        is Task.Facing -> "Which panel will lie 'opposite' the marked one when this mat folds up?"
        is Task.Count -> { val b = t.body; val thing = "${if (b.n == 4 && b.prism) "a closed" else "a"} ${b.name}${if (b.n == 4 && b.prism) "" else " with ${if (b.n == 8) "an" else "a"} ${b.base}-sided base"}"; val laid = "${thing.replaceFirstChar { it.uppercase() }} is laid flat in one piece"
            when (t.what) { What.CUTS -> "$laid: how many 'cuts' did it take?"; What.FOLDS -> "$laid: how many 'folds' hold it together?"
                What.SIDES -> "$laid: how many outer 'sides' has the mat?"; else -> "How many '${t.what.word}' has $thing?" } }
        is Task.Photos -> when (t.ask) { Task.Shot.SIDE -> "Paint the photo of this pile that is taken from the 'right'."; Task.Shot.FEWEST -> "What is the 'fewest' crates that a pile with these three photos can have?"; Task.Shot.MOST -> "What is the 'most' crates that a pile with these three photos can have?" }
        is Task.Walk -> "How long is the 'shortest' walk over ${t.thing} from A to B?" }
    /** Three nudges of one sentence each, the first the widest. None holds the answer. */
    val nudges: List<String> get() = when (val t = task) {
        is Task.Cards -> listOf("Choose one panel to stand it on, and fold up its neighbours.", "Which place of the box is still empty then?", "Do two panels want the same place?")
        is Task.Meets -> listOf("Find a corner where three panels already meet.", "The two free sides at that corner meet first.", "Once they have met, which sides come next to each other?")
        is Task.Facing -> listOf("If the box stands on the marked panel, which one is its lid?", "Its neighbours are walls, so they can't be opposite.", "In a straight row, the next but one is opposite.")
        is Task.Count -> when (t.what) { What.CUTS, What.SIDES -> listOf("The cuts must reach every corner of the solid.", "The first cut reaches two corners, and each later one reaches one more.", if (t.what == What.CUTS) "How many corners has the solid?" else "Each cut makes two outer sides."); What.FOLDS -> listOf("Every panel must hang on to another.", "Two panels need one fold, so how many do three panels need?", "How many faces has the solid?")
            else -> listOf("Count the ones behind, too.", when (t.what) { What.FACES -> if (t.body.prism) "Count the faces all round, then the two ends." else "Count the faces all round, then the base."; What.EDGES -> if (t.body.prism) "Count round one end, round the other, then between them." else "Count round the base, then the ones that run to the tip."; else -> if (t.body.prism) "Count round one end, then round the other." else "Count round the base, then the tip." }, if (t.what == What.EDGES) "Two faces share each edge, but it counts once." else "Turn it in your mind: is anything left out?") }
        is Task.Photos -> when (t.ask) { Task.Shot.SIDE -> listOf("Stand at the right-hand end of the pile: the front is now on your left.", "Each row from left to right becomes one column of the photo.", "In each row only the tallest stack shows."); Task.Shot.FEWEST -> listOf("Every place that shows from the top has at least one crate.", "One tall stack can fill a column of the front photo and one of the side photo.", "Where can one tall stack do both?"); Task.Shot.MOST -> listOf("Take one place on the floor: how high may it be?", "Not higher than the front photo says, nor than the side photo says.", "Take the smaller of the two for every place, then add.") }
        is Task.Walk -> listOf("Lay flat the two faces that the walk crosses.", "On the flat sheet the shortest way is a straight line.", "Is there another pair of faces to open?") }
    /** The same for someone who compares threads and has no formula for a slanting length. */
    val looks = listOf("Every thread runs from A to B, so only its length matters.", "A thread with a corner in it can still be pulled tighter.", "The straight threads all have the same across + up: the most even one is shortest.")
    /** Why it is so, once it has been answered. */
    val why: String get() = when (val t = task) {
        is Task.Cards -> if (t.cards.size == 1) (if (answer == "yes") "It closes: every panel finds a place of its own." else "Two panels want the same place, so the box stays open.") else "In the others, two panels want the same place."
        is Task.Meets -> t.mat.step[t.side].let { if (it == 1) "right at a corner where 'three' panels meet." else "$it pinches out from a corner of 'three' panels." }
        is Task.Facing -> "The other four go round between them."
        is Task.Count -> { val b = t.body; val n = b.n; when (t.what) { What.FACES -> if (b.prism) "2 ends + $n sides = ${n + 2}" else "1 base + $n sides = ${n + 1}"; What.EDGES -> if (b.prism) "$n at one end + $n at the other + $n between = ${3 * n}" else "$n round the base + $n to the tip = ${2 * n}"; What.CORNERS -> if (b.prism) "$n at one end + $n at the other = ${2 * n}" else "$n round the base + 1 tip = ${n + 1}"
            What.CUTS -> "${b.count(What.CORNERS)} corners, so ${b.count(What.CORNERS)} − 1 = $answer cuts"; What.FOLDS -> "${b.count(What.FACES)} faces, so ${b.count(What.FACES)} − 1 = $answer folds"; What.SIDES -> "${b.count(What.CUTS)} cuts, and each makes 2 sides: $answer" } }
        is Task.Photos -> when (t.ask) { Task.Shot.SIDE -> "each row shows only its tallest stack."; Task.Shot.FEWEST -> "The tallest stacks are shared: one stack serves two photos."; Task.Shot.MOST -> "Each place with crates takes the smaller of its two photos." }
        is Task.Walk -> t.brick.let { b -> val (x, y) = when (b.best) { Brick.Over.WALLS -> b.w + b.to to b.h; Brick.Over.FRONT_TOP -> b.w to b.h + b.to; Brick.Over.LEFT_TOP -> b.w + b.h to b.to }; "Straight on the best opening: $x across, $y up." } }
}

internal object Make {
    const val CLOSES = "closes-up"; const val MEETS = "who-meets"; const val COUNT = "count-parts"; const val CUTS = "cuts-folds"; const val PHOTOS = "pile-photos"; const val WALK = "tight-walk"
    val FAMILIES = listOf(CLOSES, MEETS, COUNT, CUTS, PHOTOS, WALK)

    private fun hard(c: List<Cell>) = 0.20 + (if (Shapes.closes(c)) (if (Shapes.row(c) < 4) 0.25 else 0.0) else if (!Shapes.block(c) && Shapes.row(c) < 5) 0.30 else 0.0)
    /** "It closes exactly when four stand in a row." Five or six in a row leave that rule with nothing to say. */
    private fun byFour(c: List<Cell>) = when (Shapes.row(c)) { 4 -> true; in 0..3 -> false; else -> null }
    fun closes(c: List<Cell>) = Q(CLOSES, hard(c), if (Shapes.closes(c)) "yes" else "no", mapOf(Bug.ANY to "yes", Bug.FOUR to (byFour(c)?.let { if (it) "yes" else "no" } ?: "")), Task.Cards(listOf(c)), 1)
    fun which(on: Collection<Int>) = if (on.isEmpty()) "none" else on.sorted().joinToString(",") { "${it + 1}" }
    fun cards(cs: List<List<Cell>>) = Q(CLOSES, cs.map(::hard).average() + 0.08, which(cs.indices.filter { Shapes.closes(cs[it]) }), mapOf(Bug.ANY to which(cs.indices.toList()), Bug.FOUR to (if (cs.any { byFour(it) == null }) "" else which(cs.indices.filter { byFour(cs[it]) == true }))), Task.Cards(cs), 1)
    fun meets(cells: List<Cell>, side: Int): Q { val t = Task.Meets(cells, side); val m = t.mat; return Q(MEETS, 0.20 + 0.15 * (m.step[side] - 1), t.name(m.meets[side]), mapOf(Bug.NEAR to (m.nearest(side)?.let(t::name) ?: "")), t, 2) }
    fun facing(cells: List<Cell>, panel: Int): Q { val t = Task.Facing(cells, panel); val o = t.mat.facing(panel); val a = cells[panel]; val b = cells[o]; val row = (a.first == b.first || a.second == b.second) && abs(a.first - b.first) + abs(a.second - b.second) == 2 && ((a.first + b.first) / 2 to (a.second + b.second) / 2) in cells
        return Q(MEETS, 0.15 + if (row) 0.0 else 0.25, t.name(o), emptyMap(), t, 2) }
    fun count(body: Body, what: What, drawn: Boolean, turn: Double, lift: Double): Q { val deep = what >= What.CUTS; val t = Task.Count(body, what, drawn, turn, lift)
        val far = 0.03 * (body.n - 3) + if (drawn) 0.0 else 0.10
        return Q(if (deep) CUTS else COUNT, far + if (deep) 0.40 + (if (what == What.SIDES) 0.10 else 0.0) else 0.10 + if (what == What.EDGES) 0.10 else 0.0, "${body.count(what)}",
            mapOf(Bug.SEEN to (if (drawn) "${body.seen(what, turn, lift)}" else ""), Bug.TWICE to (if (what == What.EDGES || what == What.CORNERS) "${body.solid.faces.sumOf { it.size }}" else "")), t, if (deep) 3 else 1) }
    fun photos(p: Pile, ask: Task.Shot): Q { val hole = if (p.top.any { !it }) 0.10 else 0.0; val all = "${p.front.sum()}"
        return when (ask) { Task.Shot.SIDE -> Q(PHOTOS, 0.25 + hole, p.side.joinToString(","), emptyMap(), Task.Photos(p, ask), 1); Task.Shot.FEWEST -> Q(PHOTOS, 0.45 + hole, "${p.leanest().total}", mapOf(Bug.FRONT to all), Task.Photos(p, ask), 3); Task.Shot.MOST -> Q(PHOTOS, 0.45 + hole, "${p.fullest().total}", mapOf(Bug.FRONT to all), Task.Photos(p, ask), 3) } }
    fun walk(b: Brick, drawn: Boolean, thing: String = "a box"): Q { val far = b.to == b.d
        return Q(WALK, 0.45 + (if (drawn) 0.0 else 0.10) + (if (far) 0.0 else 0.20), b.shortest.show(), mapOf(Bug.FACE to (if (far) b.faceThenEdge.show() else ""), Bug.ONE to (if (b.best == Brick.Over.WALLS || b.square(Brick.Over.WALLS) == b.square(b.best)) "" else b.line(Brick.Over.WALLS).show())), Task.Walk(b, drawn, thing), 3) }
    /** Whether the threads on the three sheets can be told apart by eye: each is as long as the best one, or clearly longer. */
    fun plain(b: Brick) = Brick.Over.entries.all { b.square(it) == b.square(b.best) || b.line(it).toDouble() >= 1.08 * b.shortest.toDouble() }
    /** Boxes whose lazy walk is clearly longer than the best one, in any order of their sides, and whose three sheets differ enough to be compared. */
    fun brick(rng: Random, middle: Boolean): Brick { while (true) { val s = List(3) { 2 + rng.nextInt(11) }; val d = if (middle) s[1] / 2 * 2 else s[1]; val b = Brick(s[0], d, s[2], if (middle) d / 2 else d); if (plain(b) && Brick(s[0], d, s[2]).let { it.faceThenEdge.toDouble() >= 1.08 * it.shortest.toDouble() }) return b } }

    /** One problem of a family, as it comes. */
    fun one(family: String, rng: Random, world: World): Q = when (family) {
        CLOSES -> if (rng.nextInt(3) == 0) closes(Shapes.any(Shapes.all, rng)) else { val yes = 1 + rng.nextInt(3); cards((Shapes.mats.shuffled(rng).take(yes) + Shapes.all.filter { !Shapes.closes(it) }.shuffled(rng).take(4 - yes)).map { Shapes.turned(it, rng.nextInt(4), rng.nextBoolean()) }.shuffled(rng)) }
        MEETS -> { val c = Lanterns.settled(Shapes.any(Shapes.mats, rng)); if (rng.nextInt(3) == 0) facing(c, rng.nextInt(6)) else meets(c, Mat(c).outer.random(rng)) }
        COUNT, CUTS -> { val prism = rng.nextBoolean(); val body = Body(prism, 3 + rng.nextInt(6), rng.nextInt(3) > 0); val what = (if (family == COUNT) What.entries.take(3) else What.entries.drop(3)).random(rng); val (t, l) = eye(body, rng); count(body, what, rng.nextInt(3) > 0, t, l) }
        PHOTOS -> photos(Pile.any(2 + rng.nextInt(2), 2 + rng.nextInt(2), rng, rng.nextInt(3) == 0), Task.Shot.entries.random(rng))
        else -> walk(brick(rng, rng.nextInt(3) == 0), rng.nextInt(3) > 0, if (rng.nextBoolean()) "a box" else world.thing(Form.BOX, rng).name.let { if (it.length > 14) "a box" else it }) }
    /** A place to stand from which no two corners fall on each other, and nothing is seen edge on. */
    fun eye(b: Body, rng: Random): Pair<Double, Double> { var best = 25.0 to 20.0; var most = -1.0; repeat(14) { val t = rng.nextDouble() * 360; val l = 14 + rng.nextDouble() * 18; val r = t * PI / 180; val k = l * PI / 180; val x = V3(cos(r), sin(r), 0.0); val to = V3(sin(r) * cos(k), -cos(r) * cos(k), sin(k)); val y = to cross x
            val f = b.points.map { (it dot x) to (it dot y) }; val gap = f.indices.minOf { i -> (0 until i).minOfOrNull { j -> kotlin.math.hypot(f[i].first - f[j].first, f[i].second - f[j].second) } ?: 9.0 }; val edge = b.solid.faces.minOf { q -> val p = q.map { b.points[it] }; abs(((p[1] - p[0]) cross (p[2] - p[1])).unit dot to) }; val s = minOf(gap, edge * 2.5); if (s > most) { most = s; best = t to l } }; return best }
    /** A fresh problem as near to [want] as a few tries can bring it, every family having its turn. */
    fun near(rng: Random, want: Double, world: World): Q { val span = mapOf(CLOSES to 0.20..0.55, MEETS to 0.15..0.65, COUNT to 0.10..0.45, CUTS to 0.40..0.75, PHOTOS to 0.25..0.55, WALK to 0.45..0.75)
        val fit = FAMILIES.filter { want in (span.getValue(it).start - 0.08)..(span.getValue(it).endInclusive + 0.08) }.ifEmpty { if (want < 0.3) listOf(COUNT, MEETS) else listOf(CUTS, WALK) }; val f = fit.random(rng)
        return List(9) { one(f, rng, world) }.minBy { abs(it.difficulty - want) } }
    /** Whether [typed] is this length: exactly, or as a decimal that is rounded or cut off. A whole number must be the nearest one. */
    fun hits(length: Exact, typed: String): Exact.Typed = length.judge(typed).let { j -> if (j == Exact.Typed.ROUNDED && Exact.readings(typed).none { abs(it.toDouble() - length.toDouble()) <= if ('.' in typed) 0.1 else 0.5 }) Exact.Typed.OFF else j }
    /** What someone typed, in the words of the answer it equals; else as they typed it. Null when it can't be read. */
    fun read(q: Q, typed: String): Pair<String, Boolean>? { val truth = Exact.parse(q.answer) ?: return typed to (typed == q.answer); val wrong = q.bugAnswers.values.filter { it != q.answer }.mapNotNull { a -> Exact.parse(a)?.let { a to it } }
        val j = hits(truth, typed); if (j == Exact.Typed.UNREAD) return null; if (j == Exact.Typed.SAME) return q.answer to true
        wrong.firstOrNull { hits(it.second, typed) == Exact.Typed.SAME }?.let { return it.first to false }; if (j == Exact.Typed.ROUNDED) return q.answer to true
        return (wrong.firstOrNull { hits(it.second, typed) == Exact.Typed.ROUNDED }?.first ?: typed) to false }
}
