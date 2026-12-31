package org.navgurukul.geometry.g11

import org.navgurukul.geometry.core.geo.Kind
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.make
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** Wrong rules, by their permanent ids. */
internal object Bug {
    const val EXCLUDE = "names-exclude"; const val LEAN = "must-lean"; const val LONG = "long-and-short"; const val REVERSE = "reverse-too"
    const val TILT = "tilt-names"; const val EVEN = "equal-sides-square"; const val STICKS = "equal-sticks-box"; const val CROSS = "square-on-rhombus"
    val ALL = listOf(EXCLUDE, LEAN, LONG, REVERSE, TILT, EVEN, STICKS, CROSS)
}
/** Problem families, by their permanent ids. */
internal object Fam { const val NAMES = "true-names"; const val EVERY = "every-or-some"; const val STICKS = "read-sticks"; const val MUST = "must-it"; const val WORD = "one-more-word"; const val BOTH = "both-names"; const val MAKE = "make-one" }

/** The seven names, from the one that promises least to the one that promises most. */
internal val NAMES = listOf(Kind.QUADRILATERAL, Kind.TRAPEZIUM, Kind.PARALLELOGRAM, Kind.KITE, Kind.RHOMBUS, Kind.RECTANGLE, Kind.SQUARE)
/** "rhombuses", "rectangles". */
internal val Kind.many get() = if (this == Kind.RHOMBUS) "rhombuses" else if (this == Kind.TRAPEZIUM) "trapeziums" else say + "s"
/** The name that says most. */
internal fun top(names: Collection<Kind>): Kind = listOf(Kind.SQUARE, Kind.RECTANGLE, Kind.RHOMBUS, Kind.PARALLELOGRAM, Kind.KITE, Kind.TRAPEZIUM).firstOrNull { it in names } ?: Kind.QUADRILATERAL
internal fun Collection<Kind>.told() = NAMES.filter { it in this }.joinToString(", ") { it.say }.ifEmpty { "none" }
/** What a name promises. Books differ on two of them, so ours says "at least". */
internal val Kind.vow get() = when (this) { Kind.QUADRILATERAL -> "four straight sides"; Kind.TRAPEZIUM -> "at least one pair of parallel sides"; Kind.PARALLELOGRAM -> "both pairs of sides parallel"; Kind.KITE -> "two pairs of equal neighbours"
    Kind.RHOMBUS -> "four equal sides"; Kind.RECTANGLE -> "four square corners"; else -> "four equal sides and four square corners" }

/** A single thing that can be promised of a four-sided shape. The order is fixed: the number of each is its bit in [Sort.bits]. */
internal enum class Vow(val say: String) {
    HALVED("Both sticks cut in half"), SAME("Sticks of the same length"), SQUARE_ON("Sticks square-on"), EVEN("Four equal sides"), BOX("Four square corners"),
    ONE_HALVED("At least one stick cut in half"), ONE_PARALLEL("At least one pair of parallel sides"), BOTH_PARALLEL("Both pairs of sides parallel"), ONE_SQUARE("At least one square corner"),
    OPPOSITE("Opposite sides equal"), ONE_OPPOSITE("At least one pair of opposite sides equal"), NEIGHBOURS("At least two equal neighbours");
    val bit get() = 1 shl ordinal
    /** Only about the two sticks. */
    val sticks get() = this in setOf(HALVED, SAME, SQUARE_ON, ONE_HALVED)
    /** The same words after "with" or "It has". */
    val low get() = say.replaceFirstChar { it.lowercase() }
}
internal infix fun Int.keeps(v: Vow) = this and v.bit != 0

/** Which promises these corners keep. [slack] is a share of the size: shapes here are exact, so it is tiny. */
internal fun vows(q: List<P>, slack: Double = 1e-6): Int {
    val e = List(4) { q[(it + 1) % 4] - q[it] }; val l = e.map { it.len }; val size = l.max(); fun same(a: Double, b: Double) = abs(a - b) <= slack * size
    val m = crossing(q); fun half(i: Int) = same(q[i] far m, q[i + 2] far m)
    val square = (0..3).map { abs(e[(it + 3) % 4].unit dot e[it].unit) <= slack }; val parallel = (0..1).map { abs(e[it].unit cross e[it + 2].unit) <= slack }; val opposite = (0..1).map { same(l[it], l[it + 2]) }; val next = (0..3).map { same(l[it], l[(it + 1) % 4]) }
    val yes = mapOf(Vow.HALVED to (half(0) && half(1)), Vow.SAME to same(q[0] far q[2], q[1] far q[3]), Vow.SQUARE_ON to (abs((q[2] - q[0]).unit dot (q[3] - q[1]).unit) <= slack), Vow.EVEN to next.all { it }, Vow.BOX to square.all { it }, Vow.ONE_HALVED to (half(0) || half(1)),
        Vow.ONE_PARALLEL to parallel.any { it }, Vow.BOTH_PARALLEL to parallel.all { it }, Vow.ONE_SQUARE to square.any { it }, Vow.OPPOSITE to opposite.all { it }, Vow.ONE_OPPOSITE to opposite.any { it }, Vow.NEIGHBOURS to next.any { it })
    return Vow.entries.sumOf { if (yes.getValue(it)) it.bit else 0 }
}
internal fun crossing(q: List<P>): P = org.navgurukul.geometry.core.geo.meet(q[0], q[2], q[1], q[3]) ?: P.O
/** The names these promises earn, for a shape with no dent. */
internal fun named(bits: Int): Set<Kind> = NAMES.filterTo(LinkedHashSet()) { when (it) { Kind.QUADRILATERAL -> true; Kind.TRAPEZIUM -> bits keeps Vow.ONE_PARALLEL; Kind.PARALLELOGRAM -> bits keeps Vow.BOTH_PARALLEL
    Kind.KITE -> bits keeps Vow.SQUARE_ON && bits keeps Vow.ONE_HALVED; Kind.RHOMBUS -> bits keeps Vow.EVEN; Kind.RECTANGLE -> bits keeps Vow.BOX; else -> bits keeps Vow.EVEN && bits keeps Vow.BOX } }

/** One sort of four-sided shape: all that keep and break the same of the twelve promises. [shapes] are up to three examples, in which nothing broken looks nearly kept. */
internal class Sort(val shapes: List<List<P>>) { val bits = vows(shapes[0]); val names = named(bits); infix fun keeps(v: Vow) = bits keeps v; infix fun keeps(vs: Collection<Vow>) = vs.all { bits keeps it }; override fun toString() = Vow.entries.filter { keeps(it) }.toString() }

/**
 * Every sort there is, 43 of them. Found by solving for every group of up to four of the sixteen separate equalities a four-sided shape can have, from 40 starts each,
 * so three sorts that no grid of dots shows are here too. LogicTest looks for a 44th at random and checks that every example really is of its sort.
 * An example is two crossing sticks: the first, 1 long, is cut into p and 1 − p, the second into r and s, and t is the angle between them in radians.
 */
internal val SORTS: List<Sort> by lazy { """
        0.5 0.5 0.5 1.570796326795
        0.5 0.894831940076 0.894831940076 1.570796326795/0.5 0.748482960819 0.748482960819 1.570796326795/0.5 0.660570376956 0.660570376956 1.570796326795
        0.784401395144 0.97852135559 0.522558182466 1.865696187341
        0.707721478103 0.707721478103 0.292278521897 0.780307803815/0.348241814915 0.348241814915 0.651758185085 1.119887254947/0.685105507899 0.685105507899 0.314894492101 0.94241824968
        0.7587332819 0.739850481904 1.097567864854 1.332823274404/0.206362727634 0.739320317973 0.493986568976 2.207344999782/0.688237489631 0.671321495449 0.945392108406 1.370346170392
        0.360050060284 0.225603854471 0.400986387711 0.901626737908
        0.5 0.181174244928 1.379887081079 1.570796326795/0.3 0.3 0.3 1.570796326794897
        0.5 0.409892626556 0.88331395461 1.077625402627
        0.680345031812 0.179412063493 0.820587936507 1.349212103958
        0.62276459287 0.432578036885 0.993187624706 1.103921792089/0.240842290315 0.359204593267 0.219990112262 1.863994988686
        0.72142036985 0.982331749632 0.37933170026 0.947503769028/0.695465853111 0.959934018386 0.420340820547 1.087141906502/0.311818519083 0.165202199761 0.364600200196 2.113123974965
        0.866029798048 0.5 0.5 1.570796326795
        0.5 1.363081312038 0.369077730179 1.570796326795/0.5 0.665474706702 1.288386324832 1.570796326795
        0.5 0.169921759066 0.830078240934 2.291823397734
        0.5 0.878503660615 0.339163678313 1.001143201286/0.5 0.165058398678 0.587149441751 2.006546997202/0.5 1.098425052137 0.576811503436 1.022055253997
        0.607756099672 0.807699644198 0.192300355802 0.975984274885/0.397260926368 0.767436727843 0.232563272157 2.028365073759/0.408517956119 0.724174321108 0.275825678892 1.908865483907
        0.80699567575 0.291055528403 0.472174850364 2.059192900945/0.841294396885 0.487303781506 0.295326396914 0.921253583652
        0.5 0.5 0.5 0.765851423013/0.5 0.5 0.5 1.0471975511966/0.5 0.5 0.5 2.1816615649929
        0.5 0.790044785259 0.790044785259 1.066209829101/0.5 0.807537622911 0.807537622911 0.594069396627/0.5 0.700876025597 0.700876025597 1.06491972949
        0.744077722682 0.744077722682 0.744077722682 2.3076657956
        0.190970691617 0.393066007892 0.87895364117 1.570796326795/0.610618802223 0.487609967694 0.128553009104 1.570796326795/0.601194429629 0.489652619121 0.193315359334 1.570796326795
        0.366177431209 0.138076621687 0.604951057444 1.270585028406/0.749312518642 0.886260833881 0.427355100262 2.131021003087
        0.740776371322 0.740776371322 0.259223628678 1.570796326795
        0.69565150405 0.69565150405 0.30434849595 1.266104782732/0.271070434166 0.271070434166 0.728929565834 1.087756624429/0.667797752651 0.667797752651 0.332202247349 0.638618152649
        0.274194561516 0.87492932763 0.87492932763 0.962494502329
        0.173561890449 0.489452684145 0.944690504408 1.570796326795/0.75300136116 1.048925061344 0.770870327614 1.570796326795/0.777886975275 0.822235350814 0.346838610275 1.570796326795
        0.361227047101 0.170832907344 0.467897532191 2.393485890022/0.296291713882 0.548554453918 0.924862968775 2.286942294972
        0.666673209956 0.471402207338 0.942832175911 1.570796326795
        0.606366041912 0.561624935257 0.865144589366 2.268259971358
        0.5 0.207080012545 0.792919987455 1.273516968934/0.5 0.276552006218 0.723447993782 1.345445847286/0.5 0.857032414035 0.142967585965 1.93588530962
        0.5 0.5 1.180428433418 1.960684662608/0.5 1.077349179136 0.348837964775 1.218112596264
        0.857923830492 0.349128245156 0.650871754844 1.570796326795
        0.326845065781 0.128215226531 0.469060090773 1.570796326795/0.215283836944 1.040545427799 0.411019107213 1.570796326795/0.213356025906 0.740151590109 0.409676985094 1.570796326795
        0.607343910871 0.258461311376 0.741538688624 0.922296368524/0.415850357621 0.138846056184 0.861153943816 1.392189559014
        0.211234534019 0.508435045452 0.327700671201 1.25250602707/0.376129656912 0.351739765338 1.409282706942 1.408687641657
        0.740987427549 0.336687323887 0.963200634065 1.570796326795
        0.75961376228 1.008724672531 0.319219504656 1.182196880726/0.716652506869 0.994312735877 0.393127796803 1.333611206827/0.405165083964 0.650165416381 0.954527194394 0.878081744382
        0.721927413344 0.5 0.5 0.883913660049/0.236950692534 0.5 0.5 0.779194203019
        0.5 1.001502227783 0.26023235321 1.106574693322
        0.203196561337 0.678923149414 0.321076850586 1.570796326795/0.715333783627 0.375413523614 0.624586476386 1.570796326795
        0.16648952961 0.802069282159 0.508899092674 1.570796326795/0.320411610603 0.311723685265 0.917059233785 1.570796326795/0.73645709753 0.745560371876 0.532778799534 1.570796326795
        0.359902751446 0.84594514966 0.15405485034 1.958381906152
        0.812997108698 0.200206017494 0.44559340775 1.838806927204/0.826375126839 0.542529273033 0.250844836235 1.351450291276/0.302553829551 1.040203553438 0.22221622467 2.040345063806
""".trim().lines().map { row -> Sort(row.trim().split('/').map { x -> val (p, r, s, t) = x.split(' ').map { it.toDouble() }; val u = P(cos(t), -sin(t)); listOf(P(-p, 0.0), u * r, P(1 - p, 0.0), u * -s) }) } }

/** The sorts that keep all of [yes] and break all of [no]. */
internal fun fits(yes: Collection<Vow>, no: Collection<Vow> = emptyList(), among: List<Sort> = SORTS) = among.filter { s -> s keeps yes && no.none { s keeps it } }
/** Whether what keeps these promises is sure to be a [kind]: "must", "might" or "can't". */
internal fun must(kind: Kind, yes: Collection<Vow>, no: Collection<Vow> = emptyList(), among: List<Sort> = SORTS): String { val f = fits(yes, no, among); return if (f.isEmpty()) "can't" else if (f.all { kind in it.names }) "must" else if (f.any { kind in it.names }) "might" else "can't" }
/** The sorts someone with this wrong rule thinks there are: to them, a shape that breaks their rule cannot be. */
internal fun believed(bug: String): List<Sort> = when (bug) { Bug.EVEN -> SORTS.filter { !(it keeps Vow.EVEN && !(it keeps Vow.BOX)) }; Bug.STICKS -> SORTS.filter { !(it keeps Vow.SAME && !(it keeps Vow.BOX)) }; Bug.CROSS -> SORTS.filter { !(it keeps Vow.SQUARE_ON && !(it keeps Vow.EVEN)) }; else -> SORTS }
internal val BELIEFS = listOf(Bug.EVEN, Bug.STICKS, Bug.CROSS)
/** A shape that keeps every one of these words and is still no [kind]: the likest one there is. Null when the words are enough. */
internal fun loophole(words: Collection<Vow>, kind: Kind, rng: Random, last: Sort? = null): Sort? = fits(words).filter { kind !in it.names }.let { all -> (all.filter { it !== last }.ifEmpty { all }) }.sortedByDescending { it.bits.countOneBits() }.take(3).ifEmpty { null }?.random(rng)
/** Orders that say too much: each promise in them is true of a door, some are already promised by the others. */
internal val WORDY = listOf(listOf(Vow.BOTH_PARALLEL, Vow.OPPOSITE, Vow.ONE_SQUARE, Vow.SAME), listOf(Vow.HALVED, Vow.ONE_PARALLEL, Vow.OPPOSITE, Vow.SAME), listOf(Vow.ONE_OPPOSITE, Vow.BOTH_PARALLEL, Vow.HALVED, Vow.ONE_SQUARE))
/** A word that the others in [words] promise already, for a [kind]: rubbed out, they still force it. */
internal fun spare(words: List<Vow>, kind: Kind): Vow? = words.firstOrNull { w -> must(kind, words - w) == "must" }
/** How many corners are square. */
internal fun squares(q: List<P>) = (0..3).count { abs(angle(q[(it + 3) % 4], q[it], q[(it + 1) % 4]) - 90) < 1e-4 }
/** The corners of an example, about [size] across, its middle at the origin. */
internal fun sized(q: List<P>, size: Double = 10.0): List<P> { val c = q.reduce(P::plus) / 4.0; val far = q.maxOf { a -> q.maxOf { it far a } }; return q.map { (it - c) * (size / far) } }

// ---- Two sticks and a thread ----

/** One of the three free things about two crossed sticks that a finger can change. */
internal enum class Pull { TURN, STRETCH, GOLD, RED }
/** Two crossed sticks. The gold one is [long]; the red one is [reach] long and lies [turn] degrees round from it. [gold] and [red] say how far along each stick the other crosses, 0 to 1. */
internal data class Sticks(val long: Double = 240.0, val reach: Double = 160.0, val turn: Double = 50.0, val gold: Double = 0.5, val red: Double = 0.5) {
    val halved get() = gold == 0.5 && red == 0.5
    val same get() = reach == long
    val squareOn get() = turn == 90.0
    /** One pair of the thread's sides is parallel: both sticks are cut in the same share. */
    val parallel get() = abs(gold - red) < 1e-9 || abs(gold - (1 - red)) < 1e-9
    /** Where the sticks cross, when the gold one has its middle at the origin and lies level. */
    val bead get() = P((gold - 0.5) * long, 0.0)
    /** The four tips in the order the thread goes: gold, red, gold, red. The second is the red tip that points up. */
    val tips: List<P> get() { val m = bead; val u = P.polar(1.0, turn); return listOf(P(-long / 2, 0.0), m - u * (red * reach), P(long / 2, 0.0), m + u * ((1 - red) * reach)) }
    /** Names come from the promises that have clicked into place, never from how it looks. */
    val names: Set<Kind> get() = (when { halved && same && squareOn -> Kind.SQUARE; halved && same -> Kind.RECTANGLE; halved && squareOn -> Kind.RHOMBUS; halved -> Kind.PARALLELOGRAM
        squareOn && (gold == 0.5 || red == 0.5) -> Kind.KITE; parallel -> Kind.TRAPEZIUM; else -> Kind.QUADRILATERAL }).names.let { all -> NAMES.filterTo(LinkedHashSet()) { it in all } }
    /** What is nearly so becomes so: within [deg] degrees or [by] steps. Then nothing on the bench only almost looks right. */
    fun caught(deg: Double = 8.0, by: Double = 16.0): Sticks { var s = this
        if (abs(s.turn - 90) <= deg) s = s.copy(turn = 90.0); if (abs(s.reach - s.long) <= by) s = s.copy(reach = s.long)
        if (abs(s.gold - 0.5) * s.long <= by) s = s.copy(gold = 0.5); if (abs(s.red - 0.5) * s.reach <= by) s = s.copy(red = 0.5)
        if (s.gold != 0.5 && s.red != 0.5) { val like = abs(s.gold - s.red) * s.reach <= by; val twin = !like && abs(1 - s.gold - s.red) * s.reach <= by
            // Whichever crossing is further from its middle comes in, so that nothing is pushed off the paper.
            if (like || twin) s = if (abs(s.red - 0.5) > abs(s.gold - 0.5)) s.copy(red = if (like) s.gold else 1 - s.gold) else s.copy(gold = if (like) s.red else 1 - s.red) }
        return s }
    /** Where the sticks come to rest when a finger lets go. */
    fun settled(): Sticks { var s = held(); repeat(80) { val c = s.caught(); val h = c.held(); if (h == c) return h
        // Two sticks cut in the same share stay so while they come in.
        s = if (c.parallel) c.copy(gold = 0.5 + (c.gold - 0.5) * 0.95, red = 0.5 + (c.red - 0.5) * 0.95) else h }; return s }
    /** Keeps the bead off the tips, the red stick off the gold one, and all the tips within [room] of the middle of the paper, however the paper is turned. */
    fun held(room: Double = 140.0): Sticks { val len = reach.coerceIn(80.0, 280.0); val t = turn.coerceIn(LEAST, 180 - LEAST); val u = P.polar(1.0, t); var g = gold.coerceIn(END / long, 1 - END / long)
        while (true) { val m = P((g - 0.5) * long, 0.0); val b = m dot u; val half = sqrt((room * room - (m dot m) + b * b).coerceAtLeast(0.0))
            // From the knot the red stick may reach half − b forwards and half + b backwards. When it is too long for both, the knot cannot go so far out.
            val lo = max(END / len, 1 - (half - b) / len); val hi = minOf(1 - END / len, (half + b) / len)
            if (lo <= hi + 1e-12) return copy(gold = g, reach = len, turn = t, red = if (red == 0.5 && 0.5 in lo - 1e-9..hi + 1e-9) 0.5 else red.coerceIn(lo, max(lo, hi))); g = if (abs(g - 0.5) < 0.02) 0.5 else g + (0.5 - g) * 0.05 } }
    companion object { const val END = 24.0; const val LEAST = 24.0 }
}

// ---- Pegs ----

/** What a loop round four pegs of a board is, worked out in whole numbers: a grid has corners that miss a right angle by half a degree. Empty when it crosses itself or a corner is no corner. */
internal object Pegs {
    const val N = 5
    data class Peg(val x: Int, val y: Int) { val p get() = P(x, y) }
    private fun cross(a: Peg, b: Peg, c: Peg) = (b.x - a.x) * (c.y - b.y) - (b.y - a.y) * (c.x - b.x)
    private fun dot(a: Peg, b: Peg, c: Peg) = (a.x - b.x) * (c.x - b.x) + (a.y - b.y) * (c.y - b.y)
    private fun long(a: Peg, b: Peg) = (a.x - b.x).let { it * it } + (a.y - b.y).let { it * it }
    private fun side(a: Peg, b: Peg, c: Peg) = Integer.signum(cross(a, b, c))
    fun good(q: List<Peg>): Boolean { if (q.size != 4 || q.toSet().size != 4) return false; if ((0..3).any { cross(q[it], q[(it + 1) % 4], q[(it + 2) % 4]) == 0 }) return false
        fun apart(a: Peg, b: Peg, c: Peg, d: Peg) = side(a, b, c) * side(a, b, d) > 0 || side(c, d, a) * side(c, d, b) > 0
        return apart(q[0], q[1], q[2], q[3]) && apart(q[1], q[2], q[3], q[0]) }
    fun convex(q: List<Peg>) = (0..3).map { side(q[it], q[(it + 1) % 4], q[(it + 2) % 4]) }.toSet().size == 1
    /** Corners of exactly a quarter turn, measured inside the shape: a dent of three quarters is none. */
    fun square(q: List<Peg>): List<Int> { val way = Integer.signum((0..3).sumOf { q[it].x * q[(it + 1) % 4].y - q[it].y * q[(it + 1) % 4].x }); return (0..3).filter { i -> val a = q[(i + 3) % 4]; val b = q[(i + 1) % 4]; dot(a, q[i], b) == 0 && side(a, q[i], b) == way } }
    fun names(q: List<Peg>): Set<Kind> { if (!good(q)) return emptySet(); val l = (0..3).map { long(q[it], q[(it + 1) % 4]) }; val out = linkedSetOf(Kind.QUADRILATERAL)
        if (l[0] == l[1] && l[2] == l[3] || l[1] == l[2] && l[3] == l[0]) out += Kind.KITE; if (!convex(q)) return out
        val par = (0..1).count { i -> val a = q[i]; val b = q[i + 1]; val c = q[i + 2]; val d = q[(i + 3) % 4]; (b.x - a.x) * (d.y - c.y) == (b.y - a.y) * (d.x - c.x) }
        if (par > 0) out += Kind.TRAPEZIUM; if (par == 2) out += Kind.PARALLELOGRAM; if (l.toSet().size == 1) out += Kind.RHOMBUS; if (square(q).size == 4) out += Kind.RECTANGLE; if (Kind.RHOMBUS in out && Kind.RECTANGLE in out) out += Kind.SQUARE; return out }
    /** At least one side runs along a row or a column. */
    fun level(q: List<Peg>) = (0..3).any { q[it].x == q[(it + 1) % 4].x || q[it].y == q[(it + 1) % 4].y }
    /** Loops round four pegs, each once, that [keep] lets through. It is given the eight whole numbers, so that nothing is made for the many thousands that are left out. */
    fun loops(keep: (Int, Int, Int, Int, Int, Int, Int, Int) -> Boolean): List<List<Peg>> { val n = N * N; val out = ArrayList<List<Peg>>()
        fun put(a: Int, b: Int, c: Int, d: Int) { if (keep(a % N, a / N, b % N, b / N, c % N, c / N, d % N, d / N)) listOf(a, b, c, d).map { Peg(it % N, it / N) }.let { if (good(it)) out += it } }
        for (a in 0 until n) for (b in a + 1 until n) for (c in b + 1 until n) for (d in c + 1 until n) { put(a, b, c, d); put(a, c, b, d); put(a, b, d, c) }
        return out }
    /** All loops with a name of their own: two parallel sides, or two pairs of equal neighbours. */
    private val named by lazy { loops { ax, ay, bx, by, cx, cy, dx, dy -> (bx - ax) * (dy - cy) == (by - ay) * (dx - cx) || (cx - bx) * (ay - dy) == (cy - by) * (ax - dx) || run {
        val k = (bx - ax) * (bx - ax) + (by - ay) * (by - ay); val l = (cx - bx) * (cx - bx) + (cy - by) * (cy - by); val m = (dx - cx) * (dx - cx) + (dy - cy) * (dy - cy); val o = (ax - dx) * (ax - dx) + (ay - dy) * (ay - dy); k == l && m == o || l == m && o == k } }.map { it to names(it) } }
    /** Every loop with this name. Not for [Kind.QUADRILATERAL], which all of them have. */
    fun every(kind: Kind) = named.filter { kind in it.second }.map { it.first }
    /** Every rectangle that stands on the side from [a] to [b], each written so that it begins with those two. */
    fun on(a: Peg, b: Peg): List<List<Peg>> = every(Kind.RECTANGLE).mapNotNull { q -> val i = q.indexOf(a); if (i < 0) null else if (q[(i + 1) % 4] == b) List(4) { q[(i + it) % 4] } else if (q[(i + 3) % 4] == b) List(4) { q[(i + 4 - it) % 4] } else null }
    /** Slanting sides on which rectangles stand, with those rectangles. */
    private val slants by lazy { every(Kind.RECTANGLE).flatMap { q -> (0..3).map { setOf(q[it], q[(it + 1) % 4]) } }.toSet().map { it.toList() }.filter { (a, b) -> a.x != b.x && a.y != b.y }.map { (a, b) -> (a to b) to on(a, b) } }
    /** Sides on which just three stand, one of them a square. */
    val three by lazy { slants.filter { (_, q) -> q.size == 3 && q.count { Kind.SQUARE in names(it) } == 1 } }
    /** Sides, longer than from one peg to the next across, on which only one stands: a square. */
    val lone by lazy { slants.filter { (s, q) -> q.size == 1 && Kind.SQUARE in names(q[0]) && long(s.first, s.second) > 2 } }
    /** Loops that begin with this side and have no name and no square corner yet. */
    fun odd(a: Peg, b: Peg): List<List<Peg>> { val all = List(N * N) { Peg(it % N, it / N) } - a - b; return all.flatMap { c -> all.filter { it != c }.map { listOf(a, b, c, it) } }.filter { good(it) && convex(it) && names(it).size == 1 && square(it).isEmpty() } }
    /** The same shape and size, however it lies. */
    fun twins(a: List<Peg>, b: List<Peg>): Boolean { fun sig(q: List<Peg>, s: Int, f: Int) = (0..3).map { i -> val u = q[(s + f * i).mod(4)]; val v = q[(s + f * (i + 1)).mod(4)]; long(u, v) } + long(q[s.mod(4)], q[(s + 2).mod(4)]) + long(q[(s + f).mod(4)], q[(s + 3 * f).mod(4)])
        val want = sig(a, 0, 1); return (0..3).any { s -> sig(b, s, 1) == want || sig(b, s, -1) == want } }
    /** The four looks a rectangle can have on the board: square or not, with a level side or none. */
    fun look(q: List<Peg>) = (if (Kind.SQUARE in names(q)) 0 else 2) + if (level(q)) 0 else 1
}

// ---- The game: Something Must Fall ----

/** Lanterns across a lane, one of each sort that these [words] can tell apart. Two take turns to say a word; what breaks it comes down. Who says one that moves nothing has lost; when none moves anything, the last speaker has won. */
internal class Lane(val words: List<Vow>, among: List<Sort> = SORTS) {
    /** By what they keep of [words]: all the sorts that hang as one lantern here. */
    val groups: List<List<Sort>> = among.groupBy { s -> words.map { s keeps it } }.values.toList()
    val size get() = groups.size
    val full = (1 shl size) - 1
    private val keep = words.map { w -> groups.foldIndexed(0) { i, m, g -> if (g[0] keeps w) m or (1 shl i) else m } }
    fun after(left: Int, word: Int) = left and keep[word]
    fun falls(left: Int, word: Int) = left and keep[word].inv()
    /** Words that still bring something down. */
    fun useful(left: Int) = words.indices.filter { falls(left, it) != 0 }
    private val known = HashMap<Int, Boolean>(); private val rows = HashMap<Int, Int>()
    /** Whether the one about to speak can be the last speaker, however the other plays. */
    fun wins(left: Int): Boolean = known.getOrPut(left) { useful(left).any { !wins(after(left, it)) } }
    /** The words that keep a win in hand. */
    fun best(left: Int) = useful(left).filter { !wins(after(left, it)) }
    /** The longest row of useful words from here. */
    fun row(left: Int): Int = rows.getOrPut(left) { useful(left).maxOfOrNull { 1 + row(after(left, it)) } ?: 0 }
    /** Good to play: one opening alone wins, there are not too many lanterns, and it does not end at once. */
    val fair get() = size <= 12 && row(full) >= 3 && best(full).size == 1
    /** What someone with a wrong rule would open with: the one word that wins in the lane they believe they see. Null when their rule makes no difference. */
    fun fooled(bug: String): Vow? { val seen = Lane(words, believed(bug)); return seen.best(seen.full).singleOrNull()?.let { words[it] }?.takeIf { it != words[best(full).singleOrNull() ?: return null] } }
    /** Ella's word: a perfect one with the given [skill], else any useful one. Null when she has none left. */
    fun ella(left: Int, rng: Random, skill: Double = 1.0): Int? { val u = useful(left); if (u.isEmpty()) return null; val b = best(left); return if (b.isNotEmpty() && rng.nextDouble() < skill) b.random(rng) else u.random(rng) }
    companion object {
        /** A fair lane of [n] words, in which no first word ends it. [open]: the first speaker need not be the winner (for the round where you choose who starts). */
        fun deal(n: Int, rng: Random, open: Boolean = false): Lane { repeat(4000) { val l = Lane(Vow.entries.shuffled(rng).take(n)); if (l.words.indices.any { l.useful(l.after(l.full, it)).isEmpty() }) return@repeat; if (if (open) l.size <= 12 && l.row(l.full) >= 3 else l.fair) return l }; return Lane(listOf(Vow.HALVED, Vow.SAME, Vow.SQUARE_ON, Vow.EVEN, Vow.BOX)) }
    }
}

/** Plain examples of a kind, level: a rectangle that is no square, and so on. */
internal fun plain(kind: Kind, rng: Random): List<P> = make(kind, rng)
