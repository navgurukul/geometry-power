package org.navgurukul.geometry.g07

import org.navgurukul.geometry.core.geo.Kind
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.carries
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.flip
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.core.geo.holds
import org.navgurukul.geometry.core.geo.make
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.nearly
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.geo.regular
import org.navgurukul.geometry.core.geo.signedArea
import org.navgurukul.geometry.core.geo.simple
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.geo.traits
import org.navgurukul.geometry.core.geo.trueCorners
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Problem
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random

// ---- Ids: saved on phones, never to be renamed. ----

const val HALVES = "halves-fold"; const val UPRIGHT = "upright-only"; const val SIDES = "sides-are-lines"; const val TURNS = "turn-is-fold"
const val START = "start-twice"; const val LAST = "last-missed"; const val HALF_TURN = "half-turn-copy"; const val ADDS = "fold-adds-one"
val BUGS = listOf(HALVES, UPRIGHT, SIDES, TURNS, START, LAST, HALF_TURN, ADDS)

const val COUNT_FOLDS = "count-folds"; const val WAYS_ROUND = "ways-round"; const val OPEN_UP = "open-up"; const val OTHER_HALF = "other-half"
const val LANDS_ON = "lands-on"; const val FEWEST_MORE = "fewest-more"; const val WHAT_FOLLOWS = "what-follows"

private fun Boolean.of(v: Double) = if (this) v else 0.0
/** Only the wrong rules that give something else than the truth here. */
private fun traps(answer: String, vararg said: Pair<String, String?>) = buildMap { for ((b, s) in said) if (s != null && s != answer) put(b, s) }

// ---- Paper shapes ----

/** A straight line through the middle of a shape, met by the [spots] of its rim, and whether the paper matches when folded on it. */
class Rule(val a: P, val b: P, val spots: List<Int>, val folds: Boolean) { val deg get() = (b - a).dir % 180 }

/** A shape cut out of paper: where it folds onto itself, and how it drops back into its own hole. */
class Cutout(val ps: List<P>) {
    val n = ps.size; val middle = centroid(ps); val reach = ps.maxOf { it far middle }
    private val t = traits(ps)
    /** Ways to drop into its hole in one full turn, face up. The full turn counts, so never 0. */
    val up = t.turns
    val folds: List<Pair<P, P>> = t.folds
    /** Ways face down: each one is a fold line. */
    val down get() = folds.size
    /** Corners and the middles of sides, in turn. */
    val rim: List<P> = ps.indices.flatMap { listOf(ps[it], mid(ps[it], ps[(it + 1) % n])) }
    /** Every line from a place on the rim through the middle. All true fold lines are among them. */
    val lines: List<Rule> by lazy { val found = ArrayList<Pair<Double, ArrayList<Int>>>()
        rim.forEachIndexed { i, p -> if (p far middle > reach * 0.06) { val d = (p - middle).dir % 180; val same = found.firstOrNull { (abs(it.first - d) % 180).let { x -> min(x, 180 - x) } < 0.7 }; if (same != null) same.second += i else found += d to arrayListOf(i) } }
        found.map { (d, spots) -> val b = middle + P.polar(reach, d); Rule(middle, b, spots, matches(Move.flip(middle, b))) } }
    /** Whether [m] puts the shape exactly on itself. */
    fun matches(m: Move) = ps.all { p -> val q = m.apply(p); ps.any { it.near(q, 0.015 * reach) } }
    /** How far to turn it, 0 to 360, so that it drops into its hole; [over]: after it was turned over on an upright line through its middle. */
    fun fits(over: Boolean): List<Double> = carries(if (over) turnedOver() else ps, ps, mayFlip = false, slack = 0.01).map { norm(it.turn).let { d -> if (d > 359.99) 0.0 else d } }.distinctBy { it.roundToInt() }.sorted()
    fun turnedOver() = ps.map { P(2 * middle.x - it.x, it.y) }
    fun posed(look: Look, rng: Random) = Cutout(look.pose(ps, rng))
    /** Degrees the page must turn before its nearest fold line stands upright: what the mind has to do. */
    val offUpright get() = folds.minOfOrNull { (a, b) -> abs((b - a).dir % 180 - 90) } ?: 0.0
}

/** How a corner that lands on another corner carries the rest: corner i goes to corner [k] − i. */
class Landing(val ps: List<P>, val k: Int, pulled: Pair<Int, Int>? = null) {
    private val n = ps.size
    fun partner(i: Int) = (k - i).mod(n)
    /** The corner that was pulled and where to: corner 0, or its neighbour when 0 has to stay, unless a finger chose. */
    val pull: Pair<Int, Int> = pulled ?: if (partner(0) != 0) 0 to partner(0) else 1 to partner(1)
    val crease: Pair<P, P> get() = halfway(ps[pull.first], ps[pull.second])
    /** The corner that misses by most, and by how much: of two that miss alike, one that is seen where it ends up, on the folded part or on the crease itself. */
    val worst: Pair<Int, Double> get() { val (a, b) = crease; return ps.indices.map { it to (flip(ps[it], a, b) far ps[partner(it)]) }.maxBy { it.second + if (moves(it.first)) 2e-6 else if (abs((b - a).unit cross (ps[it.first] - a)) < 1e-6) 1e-6 else 0.0 } }
    val matches get() = worst.second < 0.02 * ps.maxOf { it far ps[0] }
    /** Whether corner [i] is on the part that is folded over. */
    fun moves(i: Int): Boolean { val (a, b) = crease; fun side(p: P) = (b - a) cross (p - a)
     return side(ps[i]) * side(ps[pull.first]) > 1e-9 }
}
/** Where can corner A of a paper land, so that all the rest fits too? Said before any fold. Places are named as in [Landing]: corner A goes to corner k, and 0 is "A stays". */
class Homes(val ps: List<P>) : Problem {
    val good = PLACES.filter { Landing(ps, it).matches }.toSet()
    override val family = COUNT_FOLDS; override val difficulty = if (good.isEmpty()) 0.45 else 0.55
    override val answer = write(good)
    /** All four lines cut a parallelogram into equal halves. */
    override val bugAnswers = traps(answer, HALVES to write(PLACES))
    fun write(said: Collection<Int>) = PLACES.filter { it in said }.joinToString(" ") { if (it == 0) "stays" else LandsOn.letter(it) }.ifEmpty { "nowhere" }
    fun say(ks: Collection<Int>) = PLACES.filter { it in ks }.joinToString(" and ") { if (it == 0) "A stays" else "A on ${LandsOn.letter(it)}" }
}
/** What a fold on the line ab leaves over when the side of [keep] stays where it is: paper that nothing covers, and folded paper that hangs out past the edge. */
class Over7(ps: List<P>, a: P, b: P, keep: P) {
    val bare: Boolean; val hangs: Boolean
    init { val reach = ps.maxOf { it far ps[0] }; val s = (b - a).unit cross (keep - a); val stays = if (s < 0) -1 else 1
        val out = ps.indices.flatMap { i -> (0..11).map { ps[i] + (ps[(i + 1) % ps.size] - ps[i]) * (it / 12.0) } }.filter { val q = flip(it, a, b); !holds(ps, q) && ps.indices.minOf { i -> gapToPiece(q, ps[i], ps[(i + 1) % ps.size]) } > 0.012 * reach }.map { ((b - a).unit cross (it - a)) * stays }
        bare = out.any { it > 1e-6 }; hangs = out.any { it < -1e-6 } }
    /** Said about the picture: only what can be seen in it. */
    val say get() = if (bare && hangs) "Bare blue here, hanging orange there." else if (hangs) "Orange hangs out past the edge." else if (bare) "Some blue is left bare." else "The halves match."
}
/** The crease made when [from] is folded onto [to]: halfway, square-on to the way between them. */
fun halfway(from: P, to: P): Pair<P, P> { val m = mid(from, to); return m to m + (to - from).unit.left }

object Shapes {
    /** A ring of 2k corners, short and long in turn, the long ones all pushed far to the same side, so that its blades plainly lean. It turns onto itself and never folds. */
    fun fan(k: Int): List<P> = List(2 * k) { i -> val step = 360.0 / k; if (i % 2 == 0) P.polar(if (k == 3) 0.78 else if (k == 4) 0.9 else 1.0, step * (i / 2)) else P.polar(2.2, step * (i / 2) + step * 0.9) }
    fun star(k: Int, inner: Double = 0.46): List<P> = List(2 * k) { i -> P.polar(if (i % 2 == 0) 1.0 else inner, 90 + 180.0 * i / k) }
    val dart = listOf(P(0, 3), P(-3, -3), P(0, -1), P(3, -3)); val house = listOf(P(-2, -2.5), P(2, -2.5), P(2, 1), P(0, 3), P(-2, 1))
    val arrow = listOf(P(-1, -3), P(1, -3), P(1, 0), P(2.7, 0), P(0, 3), P(-2.7, 0), P(-1, 0)); val step = listOf(P(-3, -2), P(1, -2), P(1, 0), P(3, 0), P(3, 2), P(-1, 2), P(-1, 0), P(-3, 0))
    val ell = listOf(P(0, 0), P(4, 0), P(4, 1.6), P(1.6, 1.6), P(1.6, 4), P(0, 4)); val plug = listOf(P(-4.15, -.7), P(-3.55, -1.3), P(3.55, -1.3), P(4.15, -.7), P(4.15, .7), P(3.55, 1.3), P(-3.55, 1.3), P(-4.15, .7))
    /** 8 cm by 5 cm with a corner of 60°: the shape that fools people. A is corner 0, D is corner 3. */
    val famous = leaning(5.0, 60.0)
    fun leaning(ad: Double, deg: Double): List<P> { val d = P.polar(ad, deg); return listOf(P.O, P(8, 0), P(8, 0) + d, d) }
    private fun tray(r: Random): List<P> { val a = r.nextDouble(3.4, 4.4); val b = a * r.nextDouble(0.4, 0.7); val h = r.nextDouble(1.3, 2.2); return listOf(P(-a, -h), P(a, -h), P(b, h), P(-b, h)) }
    /** Up to 8 corners, so that every place on the rim is wide enough for a finger. */
    private val makers: List<(Random) -> List<P>> = listOf(
        { make(Kind.PARALLELOGRAM, it) }, { make(Kind.PARALLELOGRAM, it) }, { fan(3) }, { fan(4) }, { step }, { make(Kind.ISOSCELES, it) }, { make(Kind.ISOSCELES, it) }, { make(Kind.EQUILATERAL, it) }, { make(Kind.SCALENE, it) },
        { make(Kind.RECTANGLE, it) }, { make(Kind.RHOMBUS, it) }, { make(Kind.SQUARE, it) }, { make(Kind.KITE, it) }, { dart }, { tray(it) }, { make(Kind.TRAPEZIUM, it) }, { house }, { arrow }, { ell },
        { make(Kind.REGULAR, it, n = 5) }, { make(Kind.REGULAR, it, n = 6) }, { make(Kind.REGULAR, it, n = 8) }, { star(3, 0.42) }, { star(4, 0.42) }, { nearly(Kind.RHOMBUS, it) }, { nearly(Kind.RECTANGLE, it) }, { nearly(Kind.KITE, it) })
    /** Any of them, as big as the others, now and then seen from the back. */
    fun any(r: Random): Cutout = tidy(makers.random(r)(r), r.nextBoolean())
    fun tidy(ps: List<P>, over: Boolean = false): Cutout { val c = centroid(ps); val k = 5 / ps.maxOf { it far c }; return Cutout(ps.map { ((it - c) * k).let { p -> if (over) P(-p.x, p.y) else p } }.let { if (over) it.reversed() else it }) }
}

/** Real things that go back into their place in more than one way. */
class Real(val life: Life, val say: String, val ps: List<P>)
val THINGS = listOf(
    Real(Life.COOKING, "It is the lid of a square tin.", regular(4)), Real(Life.COOKING, "It is the lid of a lunch box.", listOf(P(-8, -5.5), P(8, -5.5), P(8, 5.5), P(-8, 5.5))), Real(Life.BUILD, "It is a nut in a spanner.", regular(6)),
    Real(Life.PHONE, "It is the end of a charging plug.", Shapes.plug), Real(Life.TRAVEL, "It is a wheel cover with five points.", Shapes.star(5, 0.6)), Real(Life.ART, "It is a paper star for a window.", Shapes.star(8, 0.62)),
    Real(Life.SCIENCE, "It is a fan with three blades.", Shapes.fan(3)), Real(Life.FARM, "It is a wind wheel with five blades.", Shapes.fan(5)), Real(Life.GAMES, "It is a spinner with four arms.", Shapes.fan(4)),
    Real(Life.NATURE, "It is a cut-out of a seven-armed starfish.", Shapes.star(7, 0.5)), Real(Life.BUILD, "It is a leaning floor tile.", Shapes.famous), Real(Life.TRAVEL, "It is a road sign.", regular(3)))

// ---- Folded sheets ----

/** A square sheet from −1 to 1, folded over the upright middle, then the level middle, then the slant between them. */
object Sheet7 {
    val creases = listOf(P.O to P(0, 1), P.O to P(1, 0), P.O to P(1, 1))
    /** Directions through the middle in which creases run on the open sheet after [k] folds. The last fold, over a sheet folded twice, leaves two. */
    fun joints(k: Int): List<P> = listOf(P(0, 1), P(1, 0), P(1, 1).unit, P(1, -1).unit).take(if (k < 3) k else 4)
    /** What is left to see after [k] folds. */
    fun packet(k: Int): List<P> = when (k) { 0 -> listOf(P(-1, -1), P(1, -1), P(1, 1), P(-1, 1)); 1 -> listOf(P(0, -1), P(1, -1), P(1, 1), P(0, 1)); 2 -> listOf(P(0, 0), P(1, 0), P(1, 1), P(0, 1)); else -> listOf(P(0, 0), P(1, 0), P(1, 1)) }
    fun layers(k: Int) = 1 shl k
    /** The moves that carry a cut through all layers to its places on the open sheet, the cut itself first. After j openings the first 2ʲ of them can be seen. */
    fun copies(k: Int): List<Move> { var out = listOf(Move.STAY); for (i in k - 1 downTo 0) { val (a, b) = creases[i]; out = out + out.map { it then Move.flip(a, b) } }; return out }
    /** The creases that bound the packet: the folded edges, where no cut shows two sides. */
    private fun edges(k: Int) = when (k) { 0 -> emptyList(); 1 -> listOf(creases[0]); 2 -> listOf(creases[0], creases[1]); else -> listOf(creases[1], creases[2]) }
    /** The same edges, as long as they are: from the middle of the sheet to its rim. */
    fun folded(k: Int): List<Pair<P, P>> { val box = packet(k); return box.indices.map { box[it] to box[(it + 1) % box.size] }.filter { (a, b) -> edges(k).any { on(a, it) && on(b, it) } } }
    private fun on(p: P, c: Pair<P, P>) = abs((c.second - c.first).unit cross (p - c.first)) < 1e-6
    /** A snip drawn with a finger, trimmed to the packet. Empty when it misses. */
    fun trim(snip: List<P>, k: Int): List<P> { var out = snip; val box = packet(k)
        for (i in box.indices) { val a = box[i]; val b = box[(i + 1) % box.size]; val now = out; if (now.size < 3) return emptyList(); val next = ArrayList<P>()
            for (j in now.indices) { val p = now[j]; val q = now[(j + 1) % now.size]; val s = (b - a) cross (p - a); val t = (b - a) cross (q - a); if (s >= 0) next += p; if (s > 0 && t < 0 || s < 0 && t > 0) next += p + (q - p) * (s / (s - t)) }
            out = next }
        return if (out.size < 3 || abs(signedArea(out)) < 0.002) emptyList() else out }
    /** The holes on the open sheet: each is the list of cut pieces that run into one another over a folded edge. */
    fun holes(snip: List<P>, k: Int): List<List<List<P>>> { val all = copies(k); val gone = ArrayList<MutableList<Int>>(); all.indices.mapTo(gone) { mutableListOf(it) }
        for (c in edges(k)) { val touch = snip.indices.any { on(snip[it], c) && on(snip[(it + 1) % snip.size], c) && !snip[it].near(snip[(it + 1) % snip.size], 1e-4) }; if (!touch) continue
            for (i in all.indices) { val twin = Move.flip(c.first, c.second) then all[i]; val j = all.indices.first { all[it].same(twin) }; val a = gone.first { i in it }; val b = gone.first { j in it }; if (a !== b) { a += b; gone.remove(b) } } }
        return gone.map { g -> g.map { all[it].apply(snip) } } }
    /** Middle of a hole. */
    fun middle(hole: List<List<P>>): P = hole.map { q -> centroid(q) }.let { centroid(it) }
}

// ---- Cards that are read by their holes ----

/** The fewest holes to add, and every card that does it with so few (as bits). */
data class Fewest(val cost: Int, val cards: List<Int>)

/** A punched card and the ways to push it in: all turns face up first, then all face down. A set of holes is kept as bits. */
class Card(val id: String, val cells: List<List<P>>, val turns: Int, private val call: (Int) -> String) {
    val size = cells.size; val mids = cells.map { centroid(it) }
    val ways: List<Move> = List(turns) { Move.spin(P.O, 360.0 * it / turns) } + List(turns) { Move.flip(P.O, P.polar(1.0, 90 + 180.0 * it / turns)) }
    private val goes = ways.map { m -> IntArray(size) { i -> val q = m.apply(mids[i]); mids.indices.minBy { mids[it] far q } } }
    fun name(cell: Int) = call(cell)
    fun goes(cell: Int, way: Int) = goes[way][cell]
    fun moved(holes: Int, way: Int): Int { var out = 0; val g = goes[way]; for (i in 0 until size) if (holes shr i and 1 == 1) out = out or (1 shl g[i]); return out }
    fun works(holes: Int, way: Int) = moved(holes, way) == holes
    fun up(holes: Int) = (0 until turns).count { works(holes, it) }
    fun down(holes: Int) = (turns until 2 * turns).count { works(holes, it) }
    /** Every set of ways that can be the working ones: closed under doing one after another. */
    val groups: List<List<Int>> by lazy { fun joined(a: Int, b: Int) = goes.indexOfFirst { g -> (0 until size).all { g[it] == goes[b][goes[a][it]] } }
        val table = Array(2 * turns) { a -> IntArray(2 * turns) { b -> joined(a, b) } }; val out = LinkedHashSet<List<Int>>()
        for (a in ways.indices) for (b in a until ways.size) { val g = sortedSetOf(0, a, b); while (true) { val more = g.flatMap { x -> g.map { table[x][it] } }.filter { it !in g }; if (more.isEmpty()) break; g += more }; out += g.toList() }; out.toList() }
    private fun kind(g: List<Int>) = g.count { it < turns } to g.count { it >= turns }
    /** Whether any card at all works exactly so many ways. */
    fun can(up: Int, down: Int) = groups.any { kind(it) == up to down }
    private fun spread(holes: Int, g: List<Int>): Int { var m = 0; for (w in g) m = m or moved(holes, w); return m }
    fun fewest(holes: Int, up: Int, down: Int, most: Int = 9): Fewest? { var best = most + 1; val found = LinkedHashSet<Int>()
        for (g in groups) { if (kind(g) != up to down) continue; val base = spread(holes, g); val rest = (0 until size).filter { base shr it and 1 == 0 }.map { spread(1 shl it, g) }.distinct()
            fun look(m: Int, from: Int) { val cost = Integer.bitCount(m) - Integer.bitCount(holes); if (cost > best) return
                if (up(m) == up && down(m) == down) { if (cost < best) { best = cost; found.clear() }; found += m; return }
                for (j in from until rest.size) look(m or rest[j], j + 1) }
            look(base, 0) }
        return if (found.isEmpty()) null else Fewest(best, found.toList()) }
    /** A card some holes [short] of exactly [up] ways up and [down] ways down, with at most two ways to finish it. */
    fun deal(rng: Random, up: Int, down: Int, short: Int, centre: Boolean = false): Board { for (s in short downTo 1) repeat(300) {
            val g = groups.filter { kind(it) == up to down }.random(rng); var full = if (centre) 1 shl size / 2 else 0; repeat(rng.nextInt(1, 5)) { full = full or spread(1 shl rng.nextInt(size), g) }
            if (up(full) != up || down(full) != down) return@repeat; val holes = bits(full).let { b -> if (centre) b - size / 2 else b }; if (holes.size <= s || Integer.bitCount(full) > size * 0.7) return@repeat
            val left = holes.shuffled(rng).take(s).fold(full) { m, i -> m and (1 shl i).inv() }; val f = fewest(left, up, down) ?: return@repeat
            if (f.cost == s && f.cards.size <= 2) return Board(this, left, up, down, f) }
        return checked }
    /** A card with an order nobody can fill. */
    fun trick(rng: Random, up: Int, down: Int): Board { var m = 0; repeat(rng.nextInt(2, 5)) { m = m or (1 shl rng.nextInt(size)) }; return Board(this, m, up, down, null) }
    companion object {
        fun bits(m: Int) = (0 until 31).filter { m shr it and 1 == 1 }
        /** Squares n by n, counted from the top left. */
        private fun square(n: Int) = Card("$n", List(n * n) { i -> val x = i % n - n / 2.0; val y = n / 2.0 - i / n; listOf(P(x, y), P(x, y - 1), P(x + 1, y - 1), P(x + 1, y)) }, 4) { i -> "${'A' + i % n}${i / n + 1}" }
        private fun six(): Card { val u = P(1, 0); val v = P.polar(1.0, 60.0); val edge = regular(6, r = 2.0, from = 0.0); val out = ArrayList<List<P>>()
            for (j in 2 downTo -3) for (i in -4..4) { val p = u * i.toDouble() + v * j.toDouble(); for (t in listOf(listOf(p, p + u, p + v), listOf(p + u, p + u + v, p + v))) if (holds(edge, centroid(t))) out += t }
            return Card("6", out.sortedWith(compareBy({ -(centroid(it).y * 10).roundToInt() }, { centroid(it).x })), 6) { "cell ${it + 1}" } }
        val FOUR = square(4); val FIVE = square(5); val SIX = six()
        fun cell(c: Char, row: Int, n: Int = 4) = (row - 1) * n + (c - 'A')
        /** Checked by hand and by search: D1, B2 and C4 need A4, C3 and B1. */
        val checked = (1 shl cell('D', 1) or (1 shl cell('B', 2)) or (1 shl cell('C', 4))).let { Board(FOUR, it, 2, 0, FOUR.fewest(it, 2, 0)) }
    }
}
/** What the learner says about a card Ella punched for them. */
class CheckElla(val card: EllaCard) : Problem { override val family = WHAT_FOLLOWS; override val difficulty = 0.62; override val answer = if (card.fine) "let it through" else "stop it"; override val bugAnswers = emptyMap<String, String>() }
/** One order: the card as it lies there, how many ways must work, and the best that can be done; [best] is null when no such card exists. */
class Board(val card: Card, val holes: Int, val up: Int, val down: Int, val best: Fewest?) { val short get() = best?.cost ?: 0; val possible get() = best != null
    /** Punches handed out; an order nobody can fill gets some too, so that the number gives nothing away. */
    val punches get() = if (possible) short else 2 + holes % 3
    /** What a card with these holes does with the order. */
    fun meets(m: Int) = card.up(m) == up && card.down(m) == down
    /** Places a pushed-in card does not agree with the gate. */
    fun clash(m: Int, way: Int) = Card.bits(card.moved(m, way) xor m)
    override fun toString() = "${Card.bits(holes).joinToString(" ") { card.name(it) }}: $up up, $down down" }

/** An evening at the gate: six cards, then the train goes. Orders get harder as they are met. */
class Shift(private val rng: Random, start: Int) {
    var step = start.coerceIn(1, 7); private set
    val filled = ArrayList<Boolean>(); val over get() = filled.size >= CARDS
    private var run = 0; private var bad = 0
    var board = next(); private set
    /** Set at step 7: Ella punched this for your order; null while you have not given one, or when she says there is no such card. */
    var ella: EllaCard? = null; private set
    fun judge(added: Int) = Integer.bitCount(added) == board.short && added and board.holes == 0 && board.possible && board.meets(board.holes or added)
    fun settle(won: Boolean) { filled += won
        if (won) { bad = 0; if (++run >= (if (step in 3..4) 2 else 1)) { step = min(step + 1, 7); run = 0 } } else { run = 0; if (++bad >= 2) { step = maxOf(1, step - 1); bad = 0 } }
        ella = null; if (!over) board = next() }
    /** A new train, at the step that was reached. */
    fun again() { filled.clear(); board = next() }
    fun order(up: Int, down: Int): EllaCard = EllaCard.make(rng, up, down).also { ella = it }
    private fun next(): Board { fun <T> one(vararg a: T) = a.random(rng)
        return when (step) {
            1 -> Card.FOUR.deal(rng, 1, 1, rng.nextInt(1, 3)); 2 -> Card.FOUR.deal(rng, 2, 2, rng.nextInt(2, 4)); 3 -> one(2 to 0, 2 to 0, 4 to 0).let { (u, d) -> Card.FOUR.deal(rng, u, d, rng.nextInt(2, 4)) }
            4 -> if (rng.nextInt(5) < 2) one(2 to 1, 3 to 0, 1 to 2, 4 to 2).let { (u, d) -> Card.FOUR.trick(rng, u, d) } else one(1 to 1, 2 to 2, 2 to 0, 4 to 0).let { (u, d) -> Card.FOUR.deal(rng, u, d, rng.nextInt(2, 5)) }
            5 -> if (rng.nextInt(5) == 0) one(2 to 1, 3 to 0, 4 to 1).let { (u, d) -> Card.FIVE.trick(rng, u, d) } else one(1 to 1, 2 to 2, 2 to 0, 4 to 0).let { (u, d) -> Card.FIVE.deal(rng, u, d, rng.nextInt(2, 5), centre = true) }
            else -> if (rng.nextInt(5) == 0) one(4 to 0, 3 to 1, 2 to 1, 5 to 5).let { (u, d) -> Card.SIX.trick(rng, u, d) } else one(1 to 1, 2 to 2, 3 to 3, 2 to 0, 3 to 0, 6 to 0).let { (u, d) -> Card.SIX.deal(rng, u, d, rng.nextInt(2, 5)) } } }
    companion object { const val CARDS = 6
        fun startAt(level: Double) = when { level < 0.2 -> 1; level < 0.35 -> 2; level < 0.55 -> 3; level < 0.7 -> 4; level < 0.85 -> 5; else -> 6 } }
}
/** What Ella hands over for an order of yours: a card, right or not, or "no such card" when [holes] is null. */
class EllaCard(val up: Int, val down: Int, val holes: Int?) { private val card = Card.FOUR
    /** Whether she did what was asked. */
    val fine get() = if (holes == null) !card.can(up, down) else card.up(holes) == up && card.down(holes) == down
    companion object { fun make(rng: Random, up: Int, down: Int): EllaCard { val c = Card.FOUR
        if (!c.can(up, down)) return if (rng.nextInt(3) == 0) EllaCard(up, down, null) else { val d = c.deal(rng, if (c.can(up, up)) up else 2, if (c.can(up, up)) up else 2, 2); EllaCard(up, down, d.best!!.cards[0]) }
        val good = (if (up == 1 && down == 0) null else c.deal(rng, up, down, if (up == 1) 1 else 2)).let { it?.best?.cards?.get(0) ?: (1 or (1 shl 6)) }
        if (rng.nextBoolean()) return EllaCard(up, down, good)
        repeat(60) { val out = Card.bits(good).random(rng); val into = (0 until c.size).filter { good shr it and 1 == 0 }.random(rng); val m = good and (1 shl out).inv() or (1 shl into); if (c.up(m) != up || c.down(m) != down) return EllaCard(up, down, m) }
        return EllaCard(up, down, good) } } }

// ---- Words in capitals, drawn by us so that they are exact ----

object Letters {
    private fun arc(c: P, rx: Double, ry: Double, from: Double, to: Double, n: Int = 18) = List(n + 1) { P.polar(1.0, from + (to - from) * it / n).let { p -> c + P(p.x * rx, p.y * ry) } }
    private fun l(vararg v: Double) = v.toList().chunked(2).map { P(it[0], it[1]) }
    private val s = arc(P(0, 0.375), 0.42, 0.375, 25.0, 270.0)
    /** Each letter as pen strokes about its own middle, 1.5 tall. */
    val pens: Map<Char, List<List<P>>> = mapOf(
        'H' to listOf(l(-.42, .75, -.42, -.75), l(.42, .75, .42, -.75), l(-.42, 0.0, .42, 0.0)), 'I' to listOf(l(0.0, .75, 0.0, -.75)), 'N' to listOf(l(-.42, -.75, -.42, .75, .42, -.75, .42, .75)),
        'O' to listOf(arc(P.O, 0.48, 0.75, 0.0, 360.0, 40)), 'S' to listOf(s + s.reversed().drop(1).map { -it }), 'X' to listOf(l(-.45, .75, .45, -.75), l(.45, .75, -.45, -.75)), 'Z' to listOf(l(-.42, .75, .42, .75, -.42, -.75, .42, -.75)),
        'M' to listOf(l(-.58, -.75, -.42, .75, 0.0, -.35, .42, .75, .58, -.75)), 'W' to listOf(l(.58, .75, .42, -.75, 0.0, .35, -.42, -.75, -.58, .75)),
        'D' to listOf(l(-.4, -.75, -.4, .75) + arc(P(-.05, 0), 0.47, 0.75, 90.0, -90.0) + l(-.4, -.75)), 'C' to listOf(arc(P(.05, 0), 0.5, 0.75, 48.0, 312.0, 28)), 'E' to listOf(l(.4, .75, -.4, .75, -.4, -.75, .4, -.75), l(-.4, 0.0, .28, 0.0)),
        'B' to listOf(l(-.4, 0.0, -.4, .75) + arc(P(0, .375), 0.42, 0.375, 90.0, -90.0, 12) + l(-.4, 0.0), l(-.4, 0.0, -.4, -.75) + arc(P(0, -.375), 0.42, 0.375, -90.0, 90.0, 12) + l(-.4, 0.0)),
        'K' to listOf(l(-.4, .75, -.4, -.75), l(.42, .75, -.4, 0.0, .42, -.75)), 'A' to listOf(l(-.5, -.75, 0.0, .75, .5, -.75), l(-.3, -.2, .3, -.2)), 'T' to listOf(l(-.45, .75, .45, .75), l(0.0, .75, 0.0, -.75)),
        'U' to listOf(l(-.42, .75, -.42, -.2) + arc(P(0, -.27), 0.42, 0.48, 180.0, 360.0) + l(.42, .75)), 'V' to listOf(l(-.48, .75, 0.0, -.75, .48, .75)), 'Y' to listOf(l(-.45, .75, 0.0, .05, .45, .75), l(0.0, .05, 0.0, -.75)), 'L' to listOf(l(-.38, .75, -.38, -.75, .4, -.75)))
    fun wide(c: Char) = pens.getValue(c).flatten().let { it.maxOf { p -> p.x } - it.minOf { p -> p.x } }
    /** The strokes of a whole word, in the middle of its board. */
    fun word(w: String, gap: Double = 0.42): List<List<P>> { val all = w.sumOf { wide(it) } + gap * (w.length - 1); var x = -all / 2; return w.flatMap { c -> val k = wide(c); val at = x + k / 2; x += k + gap; pens.getValue(c).map { st -> st.map { it + P(at, 0) } } } }
    private fun same(a: List<List<P>>, b: List<List<P>>): Boolean { fun near(p: P) = b.any { st -> st.zipWithNext().any { (s, t) -> org.navgurukul.geometry.core.geo.gapToPiece(p, s, t) < 0.03 } }
     return a.all { st -> st.all(::near) && st.zipWithNext().all { (s, t) -> (1..3).all { near(s + (t - s) * (it / 4.0)) } } } }
    private fun both(a: List<List<P>>, b: List<List<P>>) = same(a, b) && same(b, a)
    val HALF = Move.spin(P.O, 180.0); val LEVEL = Move.flip(P.O, P(1, 0)); val UP = Move.flip(P.O, P(0, 1))
    /** Whether the word looks just the same after [m]. */
    fun survives(w: String, m: Move) = word(w).let { a -> both(a, a.map { m.apply(it) }) }
    /** What a letter turned upside down reads as, or null when it is no letter. */
    private val over: Map<Char, Char?> by lazy { pens.mapValues { (_, st) -> val t = st.map { HALF.apply(it) }; pens.entries.firstOrNull { both(it.value, t) }?.key } }
    fun turned(w: String): String? = w.reversed().map { over[it] ?: return null }.joinToString("")
    val TURNERS = listOf("NOON", "SIS", "SWIMS", "SOS", "MOW", "NOSON"); val LEVELS = listOf("DICE", "CODE", "BOX", "HIKE", "KID", "COOKED", "HOOD", "DECIDE"); val BOTH = listOf("HOH", "OXO", "OHO"); val OTHERS = listOf("MOM", "TOOT", "WOW", "MAMA", "SUN", "TEAM", "HAT", "NOD", "DUST", "WISH", "ZOO", "TOMATO")
}
/** Which of these words read the same after a half turn; or, with [level], after a flip over their level line. */
class WordBet(val words: List<String>, val level: Boolean = false) : Problem {
    private val turn = words.filter { Letters.survives(it, Letters.HALF) }; private val flips = words.filter { Letters.survives(it, Letters.LEVEL) || !level && Letters.survives(it, Letters.UP) }
    val stay = if (level) flips else turn; override val family = if (level) COUNT_FOLDS else WAYS_ROUND
    override val difficulty = (0.24 + 0.08 * words.count { it in flips != it in turn }).coerceAtMost(0.6)
    override val answer = write(stay); override val bugAnswers = traps(answer, TURNS to write(if (level) turn else flips))
    fun write(ws: Collection<String>) = words.filter { it in ws }.joinToString(" ").ifEmpty { "none" }
    companion object { fun deal(r: Random, not: Set<String> = emptySet(), level: Boolean = false): WordBet { fun List<String>.one() = filter { it !in not }.ifEmpty { this }.random(r)
     val a = Letters.TURNERS.dropLast(1).filter { it !in not }.shuffled(r)
        return WordBet((if (level) listOf(Letters.BOTH.one(), Letters.LEVELS.one(), a[0], listOf("MOM", "TOOT", "WOW", "MAMA").one()) else a.take(2) + Letters.LEVELS.one() + listOf("MOM", "TOOT", "WOW", "MAMA").one()).shuffled(r), level) } }
}

/** The first half of a word is painted. Which letters finish it, so that a half turn leaves it the same? Mirrored, as a fold would do it, it does not. */
class HalfWord(val given: String) : Problem { val size = 2 * given.length - 1; override val family = WAYS_ROUND; override val difficulty = 0.55
    override val answer = given + Letters.turned(given.dropLast(1)); override val bugAnswers = traps(answer, TURNS to given + given.dropLast(1).reversed())
    /** The first letter from the end that does not match its partner: the partner, and what it becomes. */
    fun hint(w: String): Pair<Char, String>? = if (w.length != size) null else given.indices.firstOrNull { it < given.length - 1 && w[size - 1 - it] != answer[size - 1 - it] }?.let { given[it] to Letters.turned("${given[it]}")!! }
    companion object { val ALL = listOf("SWI", "MOS", "WIN", "MIX", "WOX") } }

// ---- Dots on a square pattern ----

/** A square pattern with four fold lines and four turns, and extra [dots]. */
class Dotted(val dots: List<P>) : Problem {
    val alive = MOVES.map { m -> dots.all { d -> val q = m.apply(d); dots.any { it.near(q, 0.04) } } }
    val up = alive.take(4).count { it }; val down = alive.drop(4).count { it }
    override val family = COUNT_FOLDS
    override val difficulty = 0.10 + (down == 0 && up > 1).of(0.20) + (down < 4).of(0.15) + (down > 0 && !alive[4] && !alive[6]).of(0.15) + 0.05
    override val answer = "$down"; override val bugAnswers = traps(answer, TURNS to "$up".takeIf { up > 1 && down == 0 }, HALVES to "4".takeIf { up % 2 == 0 }, UPRIGHT to (if (alive[4]) "1" else "0"), SIDES to "4")
    /** Which line of the four holds [d], or null. */
    companion object {
        /** Stay and three turns, then folds on the lines at 90°, 135°, 0° and 45°. */
        val MOVES = List(4) { Move.spin(P.O, 90.0 * it) } + listOf(90.0, 135.0, 0.0, 45.0).map { Move.flip(P.O, P.polar(1.0, it)) }
        fun lineOf(d: P, near: Double = 0.02): Int? = (0..3).firstOrNull { d far MOVES[4 + it].apply(d) < 2 * near }
        fun orbit(d: P) = MOVES.map { it.apply(d) }.fold(emptyList<P>()) { a, p -> if (a.any { it.near(p, 0.03) }) a else a + p }
        /** 1, 2 or 4 dots placed so that some folds live and some do not. */
        fun any(r: Random): Dotted { val on = P.polar(r.nextDouble(0.45, 0.85), listOf(0.0, 45.0, 90.0, 135.0, 180.0, 225.0, 270.0, 315.0).random(r)); val off = P.polar(r.nextDouble(0.5, 0.85), 90.0 * r.nextInt(4) + listOf(20.0, 25.0, 65.0, 70.0).random(r))
            return Dotted(when (r.nextInt(6)) { 0 -> listOf(on); 1 -> listOf(off); 2 -> listOf(on, -on); 3 -> listOf(off, -off); 4 -> List(4) { spin(off, P.O, 90.0 * it) }; else -> listOf(off, MOVES[4 + r.nextInt(4)].apply(off)) }) }
    }
}

// ---- Problems ----

/** A problem about a drawn shape, which can be asked in any pose. */
interface Posed : Problem { fun posed(look: Look, rng: Random): Problem }

/** How many lines fold this shape onto itself? */
class CountFolds(val cut: Cutout) : Posed {
    private val f = cut.down; private val t = cut.up; private val even = t % 2 == 0 && cut.n % 2 == 0
    override val family = COUNT_FOLDS
    override val difficulty = 0.10 + (f == 0 && t > 1).of(0.20) + (f < cut.n).of(0.15) + (f > 0 && cut.folds.none { (a, b) -> ((b - a).dir % 90).let { min(it, 90 - it) } < 3 }).of(0.15) + 0.15 * Look.of(cut.ps).tilt
    override val answer = "$f"
    override val bugAnswers = traps(answer, HALVES to "${cut.lines.size}".takeIf { even }, UPRIGHT to "${cut.folds.count { (a, b) -> abs((b - a).dir % 180 - 90) <= 10 }}", SIDES to "${cut.n}".takeIf { cut.n <= cut.lines.size }, TURNS to "$t".takeIf { t > 1 && f == 0 })
    override fun posed(look: Look, rng: Random) = CountFolds(cut.posed(look, rng))
}

/** In how many ways does it drop into its hole in one full turn, face up? */
class WaysRound(val cut: Cutout, val story: String = "") : Posed {
    private val t = cut.up; private val f = cut.down
    override val family = WAYS_ROUND
    override val difficulty = 0.15 + (f == 0).of(0.15) + 0.04 * (t - 1) + 0.15 * Look.of(cut.ps).tilt
    override val answer = "$t"
    override val bugAnswers = traps(answer, START to "${t + 1}", LAST to "${t - 1}".takeIf { t > 1 }, TURNS to "$f".takeIf { t > 1 })
    /** Nothing but the full turn: "none" is how many people say it, and they are not wrong. */
    fun right(said: Int) = said == t || t == 1 && said == 0
    override fun posed(look: Look, rng: Random) = WaysRound(cut.posed(look, rng), story)
}

/** A sheet folded [k] times and snipped once at [at], a place in the packet. [told]: only in words. */
class OpenUp(val k: Int, val at: P, val told: Boolean = false) : Problem {
    val holes: List<P> = Sheet7.copies(k).map { it.apply(at) }.fold(emptyList()) { a, p -> if (a.any { it.near(p, 0.01) }) a else a + p }
    val loose get() = holes.size == Sheet7.layers(k)
    override val family = OPEN_UP
    override val difficulty = 0.10 + 0.20 * (k - 1) + (!loose).of(0.15) + (k == 3).of(0.10) + told.of(0.10)
    override val answer = "${holes.size}"
    override val bugAnswers = traps(answer, ADDS to "${k + 1}".takeIf { loose && k > 1 })
    fun right(dots: List<P>) = dots.size == holes.size && holes.all { h -> dots.any { it.near(h, 0.13) } }
}

/** Half of a figure beside a fold from [a] to [b], with [loose] corners off the fold. */
class HalfFig(val a: P, val b: P, val loose: List<P>) {
    val outline get() = listOf(a) + loose + b
    val twin = loose.map { flip(it, a, b) }
    /** The other half made by a half turn about the middle of the fold. */
    val spun = loose.map { a + b - it }
    val whole get() = outline + twin.reversed()
    fun map(f: (P) -> P) = HalfFig(f(a), f(b), loose.map(f))
    /** Degrees between the fold and an upright line. */
    val slant get() = abs((b - a).dir % 180 - 90)
}
fun write(ps: List<P>) = ps.map { it.x.roundToInt() to it.y.roundToInt() }.sortedWith(compareBy({ it.first }, { it.second })).joinToString(" ") { "(${it.first},${it.second})" }

/** Finish the figure on the other side of the fold. [grid]: on dots; [hand]: drawn in one go with the finger. */
class OtherHalf(val fig: HalfFig, val grid: Boolean = true, val hand: Boolean = false) : Problem {
    private val slanted = fig.slant.let { it > 5 && it < 85 }
    override val family = OTHER_HALF
    override val difficulty = 0.10 + 0.05 * fig.loose.size + slanted.of(0.25) + (!grid).of(0.15) + hand.of(0.10)
    override val answer = write(fig.twin); override val bugAnswers = traps(answer, HALF_TURN to write(fig.spun))
    /** Whether the places [said] match the true ones one to one, each within [slack]. */
    fun right(said: List<P>, slack: Double) = near(said, fig.twin, slack)
    fun halfTurned(said: List<P>, slack: Double) = near(said, fig.spun, slack)
    private fun near(said: List<P>, ps: List<P>, slack: Double): Boolean { if (said.size != ps.size) return false; val left = said.toMutableList(); return ps.all { p -> left.minByOrNull { it far p }?.takeIf { it far p <= slack }?.also { left.remove(it) } != null } }
    companion object {
        /** On a grid from −4 to 4. The fold goes through the middle, upright, level or slanted. */
        fun deal(r: Random, corners: Int, deg: Int, grid: Boolean = true, hand: Boolean = false): OtherHalf { while (true) {
            val u = when (deg) { 0 -> P(1, 0); 45 -> P(1, 1); 90 -> P(0, 1); else -> P(-1, 1) }; val v = u.left * (if (r.nextBoolean()) 1.0 else -1.0); val lo = if (deg % 90 == 0) -4 else -3
            val a = u * r.nextInt(lo, 0).toDouble(); val b = u * r.nextInt(1, 1 - lo).toDouble(); val all = (-4..4).flatMap { x -> (-4..4).map { P(x, it) } }.filter { (v dot it) > 0.5 && gapTo(it, v) >= 0.9 }
            val some = all.shuffled(r).take(corners).sortedBy { it dot u }; val f = HalfFig(a, b, some); if (some.zipWithNext().any { (p, q) -> p far q < 1.4 } || some.first() far a < 1.0 || some.last() far b < 1.0) continue
            val w = f.whole; if (!simple(w) || trueCorners(w).size < w.size - 1 || w.indices.any { angle(w[(it + w.size - 1) % w.size], w[it], w[(it + 1) % w.size]) < 24 }) continue
            if (write(f.twin) == write(f.spun) || org.navgurukul.geometry.core.geo.area(w) < 8) continue
            return OtherHalf(f, grid, hand) } }
        private fun gapTo(p: P, v: P) = (p dot v.unit)
    }
}

/** One corner of a cloth and the place where it printed: where was the fold? Found when the [fold] line lies halfway, square-on to the way across. */
class FindFold(val from: P, val to: P) : Problem { val middle = mid(from, to)
    override val family = LANDS_ON; override val difficulty = 0.55; override val answer = "halfway, square-on"
    override val bugAnswers = traps(answer, UPRIGHT to "upright")
    fun halfway(a: P, b: P) = abs((b - a).unit cross (middle - a)) < 0.05
    fun square(a: P, b: P) = abs((b - a).unit dot (to - from).unit) < 0.02
    fun right(a: P, b: P) = !a.near(b, 0.1) && halfway(a, b) && square(a, b)
    fun write(a: P, b: P) = if (right(a, b)) answer else if (halfway(a, b)) (if (abs(a.x - b.x) < 0.01) "upright" else "halfway, not square-on") else if (square(a, b)) "square-on, not halfway" else "elsewhere"
    companion object {
        /** The flap of a bag, folded on a line that goes 1 along for 2 up, so that no square of the grid helps; every twin still falls on a dot, and none where a half turn would put it. */
        private val FLAP = HalfFig(P(2, 3), P(-1, -3), listOf(P(4, 2), P(3, 0), P(4, -3)))
        fun flap(r: Random): HalfFig { val over = r.nextBoolean(); val deg = 90.0 * r.nextInt(4); return FLAP.map { p -> spin(if (over) P(-p.x, p.y) else p, P.O, deg).let { P(it.x.roundToInt().toDouble(), it.y.roundToInt().toDouble()) } } }
    }
}

/** The shape folds on the drawn line. Which corner lands on corner [x]? */
class LandsOn(val cut: Cutout, val line: Int, val x: Int) : Posed {
    private fun at(p: P) = cut.ps.indices.minBy { cut.ps[it] far p }
    val fold get() = cut.folds[line]; val lands = at(flip(cut.ps[x], fold.first, fold.second)); private val opposite = at(cut.middle * 2.0 - cut.ps[x]).takeIf { cut.up % 2 == 0 }
    val slant = (fold.second - fold.first).dir % 180
    override val family = LANDS_ON
    override val difficulty = 0.15 + ((slant % 90).let { min(it, 90 - it) } > 3).of(0.15) + 0.03 * cut.n + 0.15 * Look.of(cut.ps).tilt
    override val answer = letter(lands); override val bugAnswers = traps(answer, HALF_TURN to opposite?.let { letter(it) }?.takeIf { opposite != x })
    override fun posed(look: Look, rng: Random) = LandsOn(cut.posed(look, rng), line, x)
    companion object { fun letter(i: Int) = "${'A' + i}"
        fun of(cut: Cutout, r: Random): LandsOn? { if (cut.down == 0 || cut.n > 8) return null; val k = r.nextInt(cut.down); val (a, b) = cut.folds[k]; val off = cut.ps.indices.filter { !flip(cut.ps[it], a, b).near(cut.ps[it], 0.05 * cut.reach) }; return LandsOn(cut, k, off.random(r)) } }
}

/** Punch the fewest holes that make a card work exactly as ordered. */
class FewestMore(val board: Board) : Problem {
    override val family = FEWEST_MORE
    override val difficulty = (0.30 + 0.08 * board.short + (board.down == 0).of(0.10) + (board.card === Card.FIVE).of(0.10) + (board.card === Card.SIX).of(0.12)).coerceAtMost(0.95)
    override val answer = "${board.short}"
    override val bugAnswers = traps(answer, TURNS to (if (board.down == 0) board.card.fewest(board.holes, board.up, board.up, 12)?.cost?.toString() else null))
    /** What a card with [added] holes is worth in words that can be compared: the number of holes when it works as ordered. */
    fun said(added: Int) = Integer.bitCount(added).let { n -> if (board.meets(board.holes or added)) "$n" else if ("$n" == answer) "$n, but not these" else "$n" }
}
/** An order that may be impossible: "2 up, 1 down". */
class CanItBe(val board: Board) : Problem { override val family = WHAT_FOLLOWS; override val difficulty = 0.6; override val answer = if (board.possible) "can be" else "no such card"; override val bugAnswers = emptyMap<String, String>() }

/** A clue about a hidden shape. What could the other number be? */
class WhatFollows(val clue: Clue, val m: Int) : Problem {
    enum class Clue { /** m fold lines: how many ways up? */ FOLDS, /** m ways up: how many fold lines? */ TURNS, /** m sides: how many fold lines? */ SIDES }
    override val family = WHAT_FOLLOWS
    override val difficulty = 0.45 + (clue == Clue.SIDES).of(0.15) + 0.03 * m
    val could: Set<Int> = when (clue) { Clue.FOLDS -> setOf(m); Clue.TURNS -> setOf(0, m); Clue.SIDES -> (listOf(0) + (1..m).filter { m % it == 0 }).toSet() }
    override val answer = if (clue == Clue.SIDES) CAN_NOT else could.sorted().joinToString(" ")
    override val bugAnswers = traps(answer, org.navgurukul.geometry.g07.TURNS to "$m".takeIf { clue == Clue.TURNS }, SIDES to "$m".takeIf { clue == Clue.SIDES })
    fun write(said: Set<Int>?) = if (said == null) CAN_NOT else said.sorted().joinToString(" ")
    /** All possible numbers named one by one say the same as "can't tell". */
    fun right(said: Set<Int>?) = if (clue == Clue.SIDES) said == null || said == could else said == could
    companion object { const val CAN_NOT = "can't tell" }
}

/** Two equal paper triangles, 3, 4 and 5 long, joined along one side. */
data class Join(val side: Int, val over: Boolean) {
    /** The second triangle, its corners in the order: the two ends of the shared side, then the third. */
    val second: List<P> get() { val a = TRI[side]; val b = TRI[(side + 1) % 3]; val c = TRI[(side + 2) % 3]; return if (over) listOf(a, b, flip(c, a, b)) else listOf(b, a, a + b - c) }
    val shape by lazy { val a = TRI[side]; val b = TRI[(side + 1) % 3]; Cutout(trueCorners(listOf(a, second[2], b, TRI[(side + 2) % 3]))) }
    val long get() = listOf(4, 5, 3)[side]
    override fun toString() = "${if (over) "over" else "turned"}, on the $long"
    companion object { /** Right corner first. */ val TRI = listOf(P(0, 0), P(4, 0), P(0, 3)); val ALL = (0..2).flatMap { listOf(Join(it, false), Join(it, true)) } }
}
/** Make a shape that a half turn leaves the same, [folds] or no fold. */
class TwinShape(val folds: Boolean) : Problem {
    override val family = COUNT_FOLDS; override val difficulty = if (folds) 0.62 else 0.55
    fun right(j: Join) = j.shape.up == 2 && (j.shape.down > 0) == folds
    override val answer = if (folds) "turned, on the 5" else SLANTS
    private companion object { const val SLANTS = "turned, on the 3 or 4" }
    /** The 3 and the 4 both give a parallelogram: one answer. */
    fun write(j: Join) = if (!j.over && j.long != 5) SLANTS else j.toString()
    override val bugAnswers = if (folds) mapOf(HALVES to SLANTS) else emptyMap()
}

/** A pattern cut into wedges round its middle. An app copies what is painted by every flip and turn of the pattern. */
class Tile(val name: String, val cut: Cutout) {
    val wedges: List<List<P>> = cut.rim.indices.map { listOf(cut.middle, cut.rim[it], cut.rim[(it + 1) % cut.rim.size]) }; private val mids = wedges.map { centroid(it) }
    val moves: List<Move> = carries(cut.ps, cut.ps, slack = 0.01)
    private val goes = moves.map { m -> wedges.indices.map { i -> val q = m.apply(mids[i]); mids.indices.minBy { mids[it] far q } } }
    fun copied(painted: Set<Int>, by: Int) = painted.map { goes[by][it] }.toSet()
    fun covered(painted: Set<Int>) = moves.indices.flatMap { copied(painted, it) }.toSet()
    fun covers(painted: Set<Int>) = covered(painted).size == wedges.size
    /** One wedge of each sort is enough. */
    val fewest = wedges.indices.map { covered(setOf(it)) }.distinct().size
    companion object { fun all() = listOf(Tile("square", Shapes.tidy(regular(4, from = 45.0))), Tile("fan", Shapes.tidy(Shapes.fan(3))), Tile("leaning", Shapes.tidy(Shapes.famous))) }
}
class Painter(val tile: Tile) : Problem {
    override val family = WHAT_FOLLOWS; override val difficulty = if (tile.cut.down == 0) 0.68 else 0.6
    override val answer = "1/${tile.moves.size}"
    override val bugAnswers = traps(answer, TURNS to "1/${2 * tile.cut.up}, with gaps".takeIf { tile.cut.down == 0 })
    /** The share painted, in lowest terms, and a note when the copies leave gaps. */
    fun write(painted: Set<Int>): String { fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)
     val n = tile.wedges.size; val g = gcd(painted.size, n); val s = "${painted.size / g}/${n / g}"; return if (tile.covers(painted)) s else "$s, with gaps" }
    fun right(painted: Set<Int>) = tile.covers(painted) && painted.size == tile.fewest
}

object Makes {
    private val range = mapOf(COUNT_FOLDS to 0.10..0.75, WAYS_ROUND to 0.15..0.72, OPEN_UP to 0.10..0.85, OTHER_HALF to 0.20..0.85, LANDS_ON to 0.24..0.66, FEWEST_MORE to 0.38..0.82, WHAT_FOLLOWS to 0.51..0.84)
    /** A problem near [want], from any family that reaches so far. */
    fun any(rng: Random, want: Double, world: World = World()): Problem { val off = range.mapValues { (_, r) -> maxOf(r.start - want, want - r.endInclusive, 0.0) }; val least = off.values.min(); return of(off.filter { it.value <= least + 0.04 }.keys.random(rng), rng, want, world) }
    fun of(family: String, rng: Random, want: Double, world: World = World()): Problem { fun tilt() = Look(tilt = rng.nextDouble(), noBase = rng.nextDouble())
        fun best(tries: Int, make: () -> Problem?): Problem = List(tries) { make() }.filterNotNull().ifEmpty { generateSequence { make() }.take(1).toList() }.minBy { abs(it.difficulty - want) + 0.05 * rng.nextDouble() }
        return when (family) {
            COUNT_FOLDS -> best(9) { CountFolds(Shapes.any(rng).posed(tilt(), rng)) }
            WAYS_ROUND -> best(9) { if (rng.nextInt(3) > 0) { val life = world.pick(rng, THINGS.map { it.life }.toSet()); THINGS.filter { it.life == life }.random(rng).let { WaysRound(Shapes.tidy(it.ps).posed(tilt(), rng), it.say) } } else WaysRound(Shapes.any(rng).posed(tilt(), rng)) }
            LANDS_ON -> best(9) { var l: LandsOn? = null; while (l == null) l = LandsOn.of(Shapes.any(rng), rng); l.posed(tilt(), rng) }
            OPEN_UP -> { val all = ArrayList<OpenUp>(); val g = listOf(0.25, 0.5, 0.75)
                for (k in 1..3) for (told in listOf(false, true)) { val in1 = when (k) { 1 -> g.flatMap { x -> listOf(-0.75, -0.5, -0.25, 0.25, 0.5, 0.75).map { P(x, it) } } + g.map { P(0.0, it) } + g.map { P(0.0, -it) }; 2 -> g.flatMap { x -> g.map { P(x, it) } } + g.map { P(0.0, it) } + g.map { P(it, 0.0) } + P.O; else -> listOf(P(0.5, 0.25), P(0.75, 0.25), P(0.75, 0.5)) + g.map { P(it, 0.0) } + g.map { P(it, it) } + P.O }
                    if (told) { if (k == 2) { all += OpenUp(2, P.O, true); all += OpenUp(2, P(0.5, 0.5), true) } else if (k == 3) all += OpenUp(3, P.O, true) } else in1.mapTo(all) { OpenUp(k, it) } }
                val near = all.minOf { abs(it.difficulty - want) }; all.filter { abs(it.difficulty - want) <= near + 0.03 }.random(rng) }
            OTHER_HALF -> { val slant = want > 0.5 || want > 0.35 && rng.nextBoolean(); val grid = want < 0.62; val hand = !grid && want > 0.76; val left = want - 0.10 - slant.of(0.25) - (!grid).of(0.15) - hand.of(0.10)
                OtherHalf.deal(rng, (left / 0.05).roundToInt().coerceIn(2, 5), if (slant) listOf(45, 135).random(rng) else listOf(90, 90, 0).random(rng), grid, hand) }
            FEWEST_MORE -> { val five = want > 0.72 || want > 0.55 && rng.nextInt(3) == 0; val turns = want > 0.62 || want > 0.48 && rng.nextBoolean(); val short = ((want - 0.30 - five.of(0.10) - turns.of(0.10)) / 0.08).roundToInt().coerceIn(1, 4)
                val (u, d) = if (turns) (if (short == 1 || rng.nextInt(3) > 0) 2 to 0 else 4 to 0) else if (short == 1 || rng.nextInt(3) == 0) 1 to 1 else 2 to 2; FewestMore((if (five) Card.FIVE else Card.FOUR).deal(rng, u, d, short, centre = five)) }
            else -> best(8) { WhatFollows(WhatFollows.Clue.entries.random(rng), rng.nextInt(2, 9)).let { if (it.clue == WhatFollows.Clue.SIDES && it.m < 3) null else it } } } }
}

/** A new question that the wrong rule [bug] would answer wrongly. */
fun trapFor(bug: String, rng: Random): Problem = generateSequence { when (bug) {
    HALVES -> CountFolds(Shapes.tidy(listOf(Shapes.leaning(rng.nextDouble(5.0, 6.6), rng.nextDouble(55.0, 68.0)), Shapes.step, listOf(P(-5, -2.6), P(5, -2.6), P(5, 2.6), P(-5, 2.6))).random(rng)))
    UPRIGHT -> CountFolds(Shapes.tidy(listOf(regular(4), Shapes.house, listOf(P(-5, -3), P(5, -3), P(5, 3), P(-5, 3))).random(rng)).posed(Look(tilt = 0.5), rng))
    SIDES -> CountFolds(Shapes.tidy(listOf(listOf(P(-3, -4), P(3, -4), P(0, 4.5)), Shapes.house, listOf(P(0, 3), P(-3, 0), P(0, -5.4), P(3, 0))).random(rng)))
    TURNS -> CountFolds(Shapes.tidy(Shapes.fan(listOf(3, 4).random(rng)), rng.nextBoolean()))
    START, LAST -> THINGS.filter { it.ps.size > 4 }.random(rng).let { WaysRound(Shapes.tidy(it.ps), it.say) }
    HALF_TURN -> OtherHalf.deal(rng, rng.nextInt(2, 4), listOf(90, 45, 135).random(rng))
    else -> OpenUp(3, listOf(P(0.5, 0.25), P(0.75, 0.25), P(0.75, 0.5)).random(rng)) } }.first { bug in it.bugAnswers }

/** The length of a side or a miss in words: "5.0 cm". */
fun cm(v: Double) = "${(v * 10).roundToInt() / 10.0} cm"

/** An order: cut a sheet that is folded [k] times, once, so that it opens with just [want] holes. What counts is which folds the cut touches. */
class AimCut(val k: Int, val want: Int) : Problem { override val family = OPEN_UP; override val difficulty = 0.5 + 0.1 * (k - 2); override val answer = "$want"; override val bugAnswers = emptyMap<String, String>()
    /** Why a cut opened as it did: said only about what [c] touches. */
    fun say(c: FreeCut): String { val n = c.holes.size; val head = if (n == 1) "1 hole" else "$n holes"; return if (c.loose) "$head: it touches no fold, so each layer has its own." else if (n == 1) "$head: it touches both folds, so all the pieces join up." else "$head: it touches one fold, so two pieces join up." } }
/** A round hole punched through a packet at [at]. */
fun punch(at: P, r: Double = 0.13) = List(12) { at + P.polar(r, 30.0 * it + 15) }
/** Whether a cut in the packet reaches the open rim of the sheet: that is a bite, not a hole. */
fun bites(snip: List<P>) = snip.any { abs(it.x) > 0.995 || abs(it.y) > 0.995 }

/** A sheet folded [k] times and cut once with the finger. How many holes when it is open? */
class FreeCut(val k: Int, val snip: List<P>) : Problem { val holes = Sheet7.holes(snip, k); val middles = holes.map { Sheet7.middle(it) }; val loose = holes.size == Sheet7.layers(k)
    override val family = OPEN_UP; override val difficulty = 0.10 + 0.20 * (k - 1) + (!loose).of(0.15) + (k == 3).of(0.10); override val answer = "${holes.size}"; override val bugAnswers = traps(answer, ADDS to "${k + 1}".takeIf { loose && k > 1 })
    /** The hole that is cut already, as it lies in the packet. */
    val own = holes.indexOfFirst { h -> h.any { it.indices.all { i -> it[i].near(snip[i]) } } }
    /** Whether the [dots] name every other hole, one each. */
    fun right(dots: List<P>): Boolean { if (dots.size != holes.size - 1) return false; val left = dots.toMutableList(); return middles.indices.filter { it != own }.all { i -> left.minByOrNull { d -> off(d, i) }?.takeIf { off(it, i) < 0.2 }?.also { left.remove(it) } != null } }
    fun off(d: P, i: Int) = if (holes[i].any { holds(it, d) }) 0.0 else d far middles[i] }
