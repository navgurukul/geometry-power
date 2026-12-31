package org.navgurukul.geometry.g20

import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Problem
import kotlin.math.abs
import kotlin.random.Random

// The questions. Every answer, and what every wrong rule would say, is worked out here. No Compose.

internal object Bug {
    /** The edge does what the inside does. */ const val GROW = "grow-together"
    /** Equal edges, so equal insides. */ const val SAME = "same-same"
    /** l × w for the edge, 2(l + w) for the inside. */ const val SWAP = "swapped"
    /** Adds only the numbers that are shown. */ const val WRITTEN = "written-only"
    /** Counts the squares along the rim: a corner square counts once. */ const val CORNER = "corner-once"
    /** Missing side = edge ÷ side. */ const val SIDE = "side-into-edge"
    /** Joined edge = both edges added. */ const val JOIN = "join-adds"
    /** Tiles = area × how many fit along one metre. */ const val ONCE = "once-not-twice"
    val ALL = listOf(GROW, SAME, SWAP, WRITTEN, CORNER, SIDE, JOIN, ONCE)
}
internal object Fam { const val BITE = "bite"; const val ROWS = "rows"; const val WALK = "walk"; const val MORE = "holds-more"; const val SIDE = "missing-side"; const val BOTH = "both-numbers"; const val JOINED = "joined"; const val TILES = "tiles"
    val ALL = listOf(BITE, ROWS, WALK, MORE, SIDE, BOTH, JOINED, TILES) }

/** Something from the learner's world with an edge and an inside. [round] goes along the edge, [over] covers the inside. */
internal data class Place(val what: String, val round: String, val over: String) { val bare get() = what.substringAfter(' ')
    companion object {
        private val ALL = mapOf(Life.COOKING to Place("a kitchen floor", "tape", "tiles"), Life.SPORT to Place("a practice court", "tape", "mats"), Life.MONEY to Place("an office floor", "wire", "carpet"), Life.SHOP to Place("a shop floor", "lights", "tiles"),
            Life.MUSIC to Place("a stage", "lights", "carpet"), Life.FARM to Place("a seed bed", "fence", "straw"), Life.GAMES to Place("a games room", "lights", "mats"), Life.TRAVEL to Place("a camp ground", "rope", "canvas"), Life.BUILD to Place("a roof", "lights", "tiles"),
            Life.PHONE to Place("a photo wall", "lights", "paper"), Life.NATURE to Place("a duck pen", "net", "grass"), Life.SCIENCE to Place("a lab floor", "tape", "rubber"), Life.ART to Place("a painted wall", "lights", "paint"))
        /** Flat and hard enough for tiles: nobody tiles a duck pen. */
        private val HARD = listOf(Life.COOKING, Life.SPORT, Life.MONEY, Life.SHOP, Life.MUSIC, Life.GAMES, Life.BUILD, Life.SCIENCE)
        fun of(rng: Random, world: World) = ALL.getValue(world.pick(rng, ALL.keys))
        fun tiled(rng: Random, world: World) = ALL.getValue(world.pick(rng, HARD)) } }

internal fun num(half: Int) = if (half % 2 == 0) "${half / 2}" else "${half / 2}.5"
/** The same number written one way: 012.50 is 12.5. Null when it is not a number yet. */
internal fun tidy(text: String): String? = text.toBigDecimalOrNull()?.let { if (it.signum() == 0) "0" else it.stripTrailingZeros().toPlainString() }
/** Two sides in one text form, the longer first. */
internal fun pair(l: Int, w: Int) = "${maxOf(l, w)} x ${minOf(l, w)}"

internal sealed class Q(override val family: String, difficulty: Double, val stage: Int) : Problem {
    override val difficulty = difficulty.coerceIn(0.0, 1.0)
    /** Answers to choose from, with what the button says; empty when a number is typed or a figure is pulled. */
    open val choices: List<Pair<String, String>> = emptyList()
    /** How much the figure should be turned at least, 0 to 1. */
    open val tilt = 0.0
    /** Said when the question appears. [depth] changes the words. */
    abstract fun say(depth: Int): String
    /** The working, shown after the answer. */
    abstract val sum: String
    /** What the given answer would mean in the scene. Two short sentences at most. */
    abstract fun told(given: String): String
    val typed get() = choices.isEmpty() && this !is Both
}
private fun edgeWord(depth: Int) = if (depth <= 1) "edge" else "perimeter"
private fun areaWord(depth: Int) = if (depth <= 1) "inside" else "area"
private fun wrongs(answer: String, vararg w: Pair<String, String?>): Map<String, String> = w.filter { it.second != null && it.second != answer }.associate { it.first to it.second!! }

/** A piece cut away from a mat of [l] by [w]. At a corner or a side the piece is [a] along the side and [b] deep; [END] takes a whole end, [a] wide; [HOLE] leaves the rim whole. */
internal class Bite(val l: Int, val w: Int, val a: Int, val b: Int, val cut: Cut, val spot: Int = 1, off: Int = 1, val much: Boolean = false, override val tilt: Double = 0.0) :
    Q(Fam.BITE, 0.15 + (if (cut == Cut.SIDE) 0.10 else if (cut == Cut.HOLE) 0.15 else 0.0) + (if (much) 0.15 else 0.0) + 0.05 * tilt, 2) {
    enum class Cut { CORNER, SIDE, HOLE, END }
    val whole = Loop.box(l, w)
    val piece: Set<At> = when (cut) {
        Cut.CORNER -> Loop.box(a, b, if (spot == 1 || spot == 2) l - a else 0, if (spot >= 2) w - b else 0)
        Cut.END -> Loop.box(a, w, if (spot % 2 == 1) l - a else 0, 0)
        Cut.HOLE -> Loop.box(a, b, off.coerceIn(1, l - a - 1), (w - b) / 2)
        Cut.SIDE -> if (spot % 2 == 0) Loop.box(a, b, off.coerceIn(1, l - a - 1), if (spot == 2) w - b else 0) else Loop.box(b, a, if (spot == 1) l - b else 0, off.coerceIn(1, w - a - 1)) }
    val left = whole - piece; val before = Loop.edge(whole); val after = Loop.edge(left)
    override val answer = if (much) "$after" else way(after - before)
    // The rule "less inside, so less edge": what was cut away takes its edge with it, and nothing new appears.
    override val bugAnswers = if (cut == Cut.END) emptyMap() else wrongs(answer, Bug.GROW to if (!much) "shorter" else when (cut) { Cut.CORNER -> "${before - a - b}"; Cut.SIDE -> "${before - a}"; else -> null })
    override val choices = if (much) emptyList() else listOf("shorter" to "Shorter", "same" to "The same", "longer" to "Longer")
    override fun say(depth: Int): String { val hole = cut == Cut.HOLE; return if (much) if (hole) "The 'edge' was $before m. How long is it now, with the hole's own edge?" else "The '${edgeWord(depth)}' was $before m before this cut. How long is it now?"
        else if (hole) "A hole is cut in the mat. Count the hole's edge too: the 'edge' is now…" else if (depth >= 2) "A piece is cut away, so the 'area' is smaller. The 'perimeter' is now…" else "A piece is cut away. The way round the 'edge' is now…" }
    override val sum = when (cut) { Cut.CORNER -> "$before − $a − $b + $a + $b = $after"; Cut.SIDE -> "$before − $a + $b + $a + $b = $after"; Cut.HOLE -> "$before + $a + $b + $a + $b = $after"; Cut.END -> "$before − $a − $a = $after" }
    override fun told(given: String) = (if (given == answer) "Yes. " else "") + when (cut) { Cut.CORNER -> "The cut took ${a + b} m of edge and made ${a + b} m of new edge."; Cut.SIDE -> "The cut took $a m of edge and made ${a + 2 * b} m of new edge."
        Cut.HOLE -> "The rim is untouched, and the hole adds ${2 * (a + b)} m of its own."; Cut.END -> "Two sides lost $a m each, and the new end is as long as the old." }
    companion object { fun way(change: Int) = if (change > 0) "longer" else if (change < 0) "shorter" else "same" }
}

/** Squares in a rectangle [l] long and [half] half metres wide. */
internal class Rows(val l: Int, val half: Int, val form: Form, val place: Place? = null, override val tilt: Double = 0.0) :
    Q(Fam.ROWS, 0.10 + (if (form == Form.MARKS) 0.10 else if (form == Form.BARE) 0.20 else 0.0) + (if (half % 2 == 1) 0.20 else 0.0) + 0.05 * tilt, if (form == Form.BARE) 2 else 1) {
    enum class Form { FULL, MARKS, BARE }
    val wide get() = half / 2.0; val rows get() = half / 2
    override val answer = num(l * half); private val round = num(4 * l + 2 * half)
    override val bugAnswers = wrongs(answer, Bug.SWAP to round)
    override fun say(depth: Int) = when { place != null && form == Form.BARE -> "How many 'square metres' of ${place.over} cover this ${place.bare}?"
        form == Form.FULL -> "How many squares are 'inside'?"; form == Form.MARKS -> "How many 1 m squares would fill the 'inside'?"; depth <= 1 -> "How many 1 m squares would fill it?"; else -> "What is its 'area', in square metres?" }
    override val sum = "$l × ${num(half)} = $answer"
    private val told get() = if (half % 2 == 0) "$rows rows of $l" else "$rows rows of $l, and half a row"
    override fun told(given: String) = if (given == answer) "Yes. $told fill it." else if (given == round) "$given m is the way 'round'. $told fill it: $answer squares." else "$told fill it. That makes $answer, not $given."
}

/** All the way round. With [CUT] a corner of [a] by [b] is missing and those two sides carry no number; with [TWO], two sides carry none. */
internal class Walk(val l: Int, val w: Int, val form: Form, val a: Int = 0, val b: Int = 0, val place: Place? = null, override val tilt: Double = 0.0) :
    Q(Fam.WALK, 0.10 + (if (form == Form.SQUARES) 0.10 else if (form == Form.ALL) 0.0 else 0.25) + 0.05 * tilt, if (form == Form.TWO || form == Form.CUT) 2 else 1) {
    enum class Form { ALL, SQUARES, TWO, CUT }
    val cells = if (form == Form.CUT) Loop.box(l, w) - Loop.box(a, b, l - a, w - b) else Loop.box(l, w)
    val edge = Loop.edge(cells); val inside = cells.size
    /** What the numbers on the drawing add up to. */
    val shown = when (form) { Form.ALL -> edge; Form.SQUARES -> null; Form.TWO -> l + w; Form.CUT -> l + w + (l - a) + (w - b) }
    override val answer = "$edge"
    override val bugAnswers = wrongs(answer, Bug.SWAP to "$inside", Bug.WRITTEN to shown?.toString(), Bug.CORNER to if (form == Form.SQUARES && l > 1 && w > 1) "${2 * (l + w) - 4}" else null)
    override fun say(depth: Int) = when { place != null && form != Form.CUT && form != Form.SQUARES -> "How many metres of ${place.round} go 'all round' this ${place.bare}?"
        form == Form.SQUARES -> "Each square is 1 m wide. How many metres is it 'all round' the mat?"; depth <= 1 -> "How many metres is it 'all round', back to the start?"; else -> "What is its 'perimeter', in metres?" }
    override val sum = if (form == Form.CUT) "$l + ${w - b} + $a + $b + ${l - a} + $w = $edge" else "$l + $w + $l + $w = $edge"
    override fun told(given: String) = when (given) { answer -> "Yes. $edge m, and you are back where you began."
        bugAnswers[Bug.WRITTEN] -> "$given m is only the numbers you can see. ${if (form == Form.CUT) "The two sides of the cut" else "Two sides"} still have to be walked."
        bugAnswers[Bug.SWAP] -> "$given squares fill the 'inside'. The walk round it is $edge m."
        bugAnswers[Bug.CORNER] -> "$given 'squares' touch the edge. But each corner square has two sides on it, so it counts twice."
        else -> "Side by side, all the way home, it is $edge m, not $given." }
}

/** Two fields, sides written on them. [SAME]: equal edges. [LESS]: the longer edge holds less. [BOTH]: one has more of everything. */
internal class HoldsMore(val one: Pair<Int, Int>, val two: Pair<Int, Int>, val much: Boolean = false, val drawn: Boolean = true) :
    Q(Fam.MORE, 0.30 + (if (kind(one, two) != Kind.BOTH) 0.10 else 0.0) + (if (much) 0.10 else 0.0) + (if (drawn) 0.0 else 0.10), if (much) 2 else 3) {
    enum class Kind { SAME, LESS, BOTH }
    val kind = kind(one, two); val holds = listOf(one, two).map { it.first * it.second }; val round = listOf(one, two).map { 2 * (it.first + it.second) }
    val best = if (holds[0] > holds[1]) 0 else 1; private val more = abs(holds[0] - holds[1])
    override val answer = if (much) "$more" else NAMES[best]
    override val bugAnswers = when (kind) { Kind.SAME -> wrongs(answer, Bug.SAME to if (much) "0" else "same"); Kind.LESS -> if (much) emptyMap() else wrongs(answer, Bug.GROW to NAMES[1 - best]); Kind.BOTH -> emptyMap() }
    override val choices = if (much) emptyList() else listOf("A" to "Field A", "same" to "Both the same", "B" to "Field B")
    private fun size(i: Int) = listOf(one, two)[i].let { "${it.first} m by ${it.second} m" }
    override fun say(depth: Int) = (if (drawn) "" else "Field A is ${size(0)}. Field B is ${size(1)}. ") + if (much) "How many 'square metres' more does one hold than the other?" else if (drawn) (if (depth <= 1) "Tap the field that 'holds' more." else "Tap the field with more 'area'.") else "Which one 'holds' more?"
    override val sum = "A: ${one.first} × ${one.second} = ${holds[0]}     B: ${two.first} × ${two.second} = ${holds[1]}"
    override fun told(given: String) = when { given == answer -> if (kind == Kind.SAME) "Yes. The same ${round[0]} m round them, and not the same inside." else if (kind == Kind.LESS) "Yes. The longer edge holds 'less' here." else "Yes. Fill both, and count the rows."
        kind == Kind.SAME -> "Both are ${round[0]} m round. But fill them with rows: ${NAMES[best]} holds $more m² more."
        kind == Kind.LESS && !much -> "Field ${NAMES[1 - best]} has the longer 'edge': ${round[1 - best]} m. It holds only ${holds[1 - best]} m²."; else -> "Fill both with rows. Field ${NAMES[best]} holds $more m² more." }
    companion object { val NAMES = listOf("A", "B")
        fun kind(a: Pair<Int, Int>, b: Pair<Int, Int>): Kind { val e = (a.first + a.second).compareTo(b.first + b.second); val i = (a.first * a.second).compareTo(b.first * b.second); require(i != 0); return if (e == 0) Kind.SAME else if (e == i) Kind.BOTH else Kind.LESS } }
}

/** One side is hidden. [edge]: the whole edge is told, else the inside. [then]: use the side to find the other amount. */
internal class Missing(val a: Int, val other: Int, val edge: Boolean, val then: Boolean = false, val drawn: Boolean = true, val place: Place? = null, override val tilt: Double = 0.0) :
    Q(Fam.SIDE, 0.30 + (if (edge) 0.10 else 0.0) + (if (then) 0.15 else 0.0) + (if (drawn) 0.0 else 0.10), if (then) 3 else 2) {
    val round = 2 * (a + other); val inside = a * other
    override val answer = "${if (!then) other else if (edge) inside else round}"
    override val bugAnswers = if (edge) wrongs(answer, Bug.SIDE to if (round % a == 0) (if (then) "$round" else "${round / a}") else null, Bug.WRITTEN to if (then) "${(round - a) * a}" else "${round - a}")
        else wrongs(answer, Bug.SWAP to if (!then && inside % 2 == 0 && inside / 2 > a) "${inside / 2 - a}" else null)
    override fun say(depth: Int): String { val it = place?.what?.replaceFirstChar { c -> c.uppercase() } ?: "This field"; val known = if (edge) "is '$round m' round" else "holds '$inside' square metres"
        return (if (drawn) "$it $known. " else "$it $known, with one side of $a m. ") + if (!then) (if (drawn) "How long is the side marked '?'" else "How long is the side next to it?") else if (edge) "How many 'square metres' are inside?" else "How many metres is it 'all round'?" }
    override val sum = (if (edge) "$round ÷ 2 − $a = $other" else "$inside ÷ $a = $other") + if (then) (if (edge) ",   $a × $other = $inside" else ",   2 × ($a + $other) = $round") else ""
    override fun told(given: String) = when { given == answer && then -> if (edge) "Yes. The other side is $other m, so it holds $other rows of $a." else "Yes. The other side is $other m, and each side is there twice."
        given == answer -> if (edge) "Yes. Half the edge is one side and the side next to it." else "Yes. $a squares fill one row, and it takes $other rows."
        edge && !then && given == bugAnswers[Bug.SIDE] -> "Lay it: $a, $given, $a, $given. That uses ${2 * (a + given.toInt())} m, not $round."
        edge && given == bugAnswers[Bug.WRITTEN] -> "$round − $a is what is left for 'three' sides, not for one."
        edge && !then -> "Lay it: $a, $given, $a, $given. That does not make $round m."
        edge && given == bugAnswers[Bug.SIDE] -> "$round ÷ $a is not the other side. Two sides of $a leave ${round - 2 * a} m for the other two."
        edge -> "The other side is $other m, so there are $other rows of $a."
        given == bugAnswers[Bug.SWAP] -> "$inside counts 'squares', not metres round. Rows of $a: it takes $other of them."
        then -> "The other side is $other m. All round: $a + $other + $a + $other."; else -> "$a squares fill one row. It takes $other rows to hold $inside." }
}

/** Both amounts are told: one rectangle fits. It is made by pulling its corner. */
internal class Both(val l: Int, val w: Int) : Q(Fam.BOTH, 0.50 + (if (abs(l - w) <= 2) 0.10 else 0.0) + (if (maxOf(l, w) > 10) 0.10 else 0.0), 3) {
    val round = 2 * (l + w); val inside = l * w
    override val answer = pair(l, w); override val bugAnswers = emptyMap<String, String>()
    override fun say(depth: Int) = if (depth <= 1) "Pull the corner. Make a field '$round m' round that holds '$inside' squares." else "Pull the corner: perimeter '$round m', area '$inside m²'."
    override val sum = "2 × ($l + $w) = $round,   $l × $w = $inside"
    override fun told(given: String): String { if (given == answer) return "Yes. Only one 'rectangle' has both numbers."; val (x, y) = given.split(" x ").map { it.toInt() }; return "$x × $y is ${2 * (x + y)} m round and holds ${x * y}. This one is $l × $w." }
}

/** Two mats sewn together along a side of [s]; or square mats, sewn into one. What touches is no longer edge. */
internal class Joined(val a: Int, val b: Int, val s: Int, val squares: Set<At>? = null, val drawn: Boolean = true, override val tilt: Double = 0.0) :
    Q(Fam.JOINED, 0.35 + (if (squares != null) 0.15 else 0.0) + (if (drawn) 0.0 else 0.10) + 0.05 * tilt, 2) {
    val cells = squares ?: Loop.box(a + b, s); private val edge = Loop.edge(cells); private val n = cells.size; private val t = Loop.touches(cells)
    private val apart = if (squares != null) 4 * n else 2 * (a + s) + 2 * (b + s)
    override val answer = "$edge"; override val bugAnswers = wrongs(answer, Bug.JOIN to "$apart")
    override fun say(depth: Int) = if (squares != null) "$n mats of 1 m by 1 m are sewn into one. How many metres 'all round'?" else if (drawn) "Two mats are sewn into 'one'. How many metres is it all round now?"
        else "A mat $a m by $s m is sewn to one $b m by $s m, along the $s m side. How many metres is it 'all round'?"
    override val sum = if (squares != null) "4 × $n − 2 × $t = $edge" else "${2 * (a + s)} + ${2 * (b + s)} − 2 × $s = $edge"
    override fun told(given: String) = when (given) { answer -> "Yes. Where they touch, two sides went 'inside'."; "$apart" -> "$given counts them 'apart'. " + (if (squares != null) "Every touch hides two sides." else "The two sides that touch are inside now: $s m each."); else -> "Walk round the outside only: $edge m. The sides that touch are not on the way." }
}

/** Small tiles on a floor of [l] by [w] metres; or, with [cm], how many square centimetres are in [l] square metres. */
internal class Tiles(val l: Int, val w: Int, val tile: Int, val cm: Boolean = false, val place: Place? = null) : Q(Fam.TILES, 0.40 + (if (tile != 50) 0.10 else 0.0) + (if (cm) 0.15 else 0.0), 2) {
    val along = 100 / tile; private val each = along * along; private val area = l * w
    override val answer = "${area * each}"; override val bugAnswers = wrongs(answer, Bug.ONCE to "${area * along}")
    override fun say(depth: Int) = if (cm) "How many 'square centimetres' are there in $area square ${if (area == 1) "metre" else "metres"}?" else "How many square tiles, $tile cm wide, 'cover' this ${place?.bare ?: "floor"}?"
    override val sum = "$area × $along × $along = $answer"
    override fun told(given: String) = when (given) { answer -> "Yes. One square metre takes $along rows of $along."; "${area * along}" -> "$along ${if (cm) "centimetres" else "tiles"} fill one 'row' of a square metre. It takes $along rows: $each."
        else -> "One square metre takes $along rows of $along, so $each. There are $area of them." }
}

internal object Make {
    private fun lean(r: Random) = if (r.nextInt(3) == 0) 0.0 else 0.4 + 0.6 * r.nextDouble()
    private fun chance(r: Random, p: Double) = r.nextDouble() < p
    /** 4 × 4 and 6 × 3 have as many metres round as squares inside: they hide the slip. */
    private fun twin(l: Int, w: Int) = l * w == 2 * (l + w)

    fun bite(r: Random, cut: Bite.Cut = Bite.Cut.entries.random(r), much: Boolean = chance(r, 0.4)): Bite { val end = cut == Bite.Cut.END; val w = r.nextInt(4, 9); val l = r.nextInt(maxOf(5, w), 11); val a = 1 + r.nextInt(2)
        return Bite(l, w, a, if (end) w else 1 + r.nextInt(2), cut, r.nextInt(4), 1 + r.nextInt(3), much, lean(r)) }
    fun rows(r: Random, world: World, form: Rows.Form = Rows.Form.entries.random(r), halves: Boolean = form == Rows.Form.BARE && chance(r, 0.4)): Rows { while (true) { val w = r.nextInt(2, 9); val l = r.nextInt(3, 13); if (twin(l, w)) continue
        val odd = if (halves) 1 else 0; val long = maxOf(l, w); val half = 2 * minOf(l, w) + odd; if (form == Rows.Form.FULL && l * w > 48 || long * half == 4 * long + 2 * half) continue; return Rows(long, half, form, if (form == Rows.Form.BARE && chance(r, 0.6)) Place.of(r, world) else null, lean(r)) } }
    fun walk(r: Random, world: World, form: Walk.Form = Walk.Form.entries.random(r)): Walk { while (true) { val w = r.nextInt(2, 9); val l = r.nextInt(maxOf(3, w), 12); if (twin(l, w) || form == Walk.Form.SQUARES && l * w > 48 || form == Walk.Form.CUT && w < 4) continue
        val cut = form == Walk.Form.CUT; val q = Walk(l, w, form, if (cut) r.nextInt(1, l - 1) else 0, if (cut) r.nextInt(1, w - 1) else 0, if (form == Walk.Form.TWO && chance(r, 0.5)) Place.of(r, world) else null, lean(r)); if (q.edge != q.inside) return q } }
    fun more(r: Random, kind: HoldsMore.Kind = HoldsMore.Kind.entries.random(r), much: Boolean = chance(r, 0.3), drawn: Boolean = chance(r, 0.7)): HoldsMore { while (true) { fun one() = r.nextInt(2, 14).let { l -> l to r.nextInt(1, minOf(l, 9) + 1) }
        val a = one(); val b = if (kind == HoldsMore.Kind.SAME) (a.first + a.second).let { s -> val w = r.nextInt(1, s / 2 + 1); s - w to w } else one(); val p = a.first * a.second; val q = b.first * b.second
        // Insides and edges that nearly tie would ask for sums, not for the idea.
        if (maxOf(a.first, b.first) > 14 || maxOf(p, q) < 1.2 * minOf(p, q) || minOf(p, q) < 4 || HoldsMore.kind(a, b) != kind || kind != HoldsMore.Kind.SAME && abs(a.first + a.second - b.first - b.second) < 2) continue
        return HoldsMore(a, b, much, drawn) } }
    fun missing(r: Random, world: World, edge: Boolean = chance(r, 0.65), then: Boolean = chance(r, 0.3)): Missing { while (true) { val a = r.nextInt(2, 10); val o = r.nextInt(2, 13); if (a == o || twin(a, o)) continue
        // Half the time the slip "edge ÷ side" gives a whole number too, so it can show itself.
        if (edge && r.nextBoolean() && 2 * o % a != 0) continue; val drawn = chance(r, 0.6); return Missing(a, o, edge, then, drawn, if (drawn) null else Place.of(r, world), lean(r)) } }
    fun both(r: Random): Both { while (true) { val w = r.nextInt(2, 11); val l = r.nextInt(w, 14); if (!twin(l, w) && l + w > 5) return Both(l, w) } }
    fun joined(r: Random, squares: Boolean = chance(r, 0.45), drawn: Boolean = chance(r, 0.7)): Joined { if (!squares) { while (true) { val a = r.nextInt(2, 8); val b = r.nextInt(2, 8); if (a != b) return Joined(a, b, r.nextInt(2, 7), null, drawn, if (drawn) lean(r) else 0.0) } }
        val n = r.nextInt(4, 8); var s: Set<At>; do { s = hashSetOf(At(0, 0)).apply { while (size < n) add(random(r).to(r.nextInt(4))) } } while (!Loop.plain(s)); val x = s.minOf { it.x }; val y = s.minOf { it.y }; return Joined(0, 0, 0, s.map { At(it.x - x, it.y - y) }.toSet(), true, lean(r)) }
    fun tiles(r: Random, world: World, cm: Boolean = chance(r, 0.35)): Tiles = if (cm) Tiles(r.nextInt(2, 9), 1, 1, true) else Tiles(r.nextInt(2, 7), r.nextInt(1, 5), listOf(10, 20, 25, 50).random(r), false, Place.tiled(r, world))
    fun one(r: Random, world: World, family: String = Fam.ALL.random(r)): Q = when (family) { Fam.BITE -> bite(r); Fam.ROWS -> rows(r, world); Fam.WALK -> walk(r, world); Fam.MORE -> more(r); Fam.SIDE -> missing(r, world); Fam.BOTH -> both(r); Fam.JOINED -> joined(r); else -> tiles(r, world) }

    /** A question about as hard as [want], from any family that has one. */
    fun near(r: Random, want: Double, world: World, families: List<String> = Fam.ALL): Q { val all = families.flatMap { f -> List(14) { one(r, world, f) } }; val best = all.minOf { abs(it.difficulty - want) }
        val fit = all.filter { abs(it.difficulty - want) <= best + 0.07 }; val f = fit.map { it.family }.distinct().random(r); return fit.filter { it.family == f }.random(r) }
    /** A question that this wrong idea would answer wrongly, not far from [want]. */
    fun catching(r: Random, bug: String, want: Double, world: World): Q { val fam = when (bug) { Bug.GROW -> listOf(Fam.BITE, Fam.MORE); Bug.SAME -> listOf(Fam.MORE); Bug.SWAP -> listOf(Fam.ROWS, Fam.WALK); Bug.WRITTEN, Bug.CORNER -> listOf(Fam.WALK); Bug.SIDE -> listOf(Fam.SIDE); Bug.JOIN -> listOf(Fam.JOINED); else -> listOf(Fam.TILES) }
        val all = fam.flatMap { f -> List(60) { one(r, world, f) } }.filter { bug in it.bugAnswers }; val best = all.minOf { abs(it.difficulty - want) }; return all.filter { abs(it.difficulty - want) <= best + 0.06 }.random(r) }

    /** Nudges, opened one at a time. They point at the way, never at the number. */
    fun nudges(q: Q, depth: Int): List<String> = when (q) {
        is Bite -> listOf(if (depth <= 1) "Put a finger on the edge. Go all the way 'home'." else "Which pieces of edge did the cut take? Which are 'new'?", if (q.cut == Bite.Cut.END) "Which sides got shorter? Did any grow?" else if (q.cut == Bite.Cut.HOLE) "Walk the rim: did the cut 'touch' it?" else "Is each new piece as long as an old one, 'across' from it?")
        is Rows -> listOf("How many fill 'one' row?", "How many rows like that one?")
        is Walk -> listOf("Put a finger on the edge. Go all the way 'home'.", if (q.form == Walk.Form.SQUARES) "How many 'sides' of a corner square lie on the edge?" else "Which sides have no number yet?")
        is HoldsMore -> listOf("Is this asking you to walk, or to 'fill'?", "How many squares in one row, and how many rows?")
        is Missing -> if (q.edge) listOf("How many sides does the edge have, and how long are the ones you 'know'?", "Take away 'both' sides of ${q.a} m.") else listOf("How many squares fill 'one' row of ${q.a}?", "How many rows like that make ${q.inside}?")
        is Both -> listOf("Two sides that meet make half: '${q.round / 2} m'.", "Try a long thin one, then a fat one. Which way does the 'inside' go?")
        is Joined -> listOf("What went 'inside' when they joined?", "Each touch hides 'two' sides.")
        is Tiles -> listOf("Think of 'one' square metre: how many fit along its side?", "And how many 'rows' like that does one square metre take?")
    }
}

/** The transfer tasks, each a question of one of the families above. */
internal class Proof(override val family: String, override val difficulty: Double, override val answer: String, override val bugAnswers: Map<String, String>) : Problem {
    companion object {
        /** A sheet of [l] by [w], folded once across its long side: how long is its edge now? */
        fun sheet(l: Int, w: Int) = Proof(Fam.WALK, 0.40, "${l + 2 * w}", wrongs("${l + 2 * w}", Bug.GROW to "${l + w}", Bug.SWAP to "${l * w / 2}", Bug.WRITTEN to "${l / 2 + w}"))
        /** A square field of [s] is swapped for one of the same edge, [by] metres longer and [by] narrower. */
        fun swap(s: Int, by: Int) = Proof(Fam.MORE, 0.60, "${by * by}", wrongs("${by * by}", Bug.SAME to "0"))
        /** Knowing only how long the walk round each takes. */
        val forests = Proof(Fam.MORE, 0.50, "cannot tell", mapOf(Bug.GROW to "Teak"))
        /** Two forests drawn to show that the shorter walk can hold more. */
        val drawn = Proof(Fam.MORE, 0.55, "Sal holds more", emptyMap())
        /** Two of four sides carry a number, and both have been walked: is that all the way round? */
        val halfway = Proof(Fam.WALK, 0.25, "no", mapOf(Bug.WRITTEN to "yes"))
        /** A dent in a loop is turned outwards: how long is the line then? */
        val dent = Proof(Fam.BITE, 0.30, "same", mapOf(Bug.GROW to "longer"))
        /** The first bun that is set beside another: how many more brown sides? */
        val bun = Proof(Fam.JOINED, 0.25, "2 more", mapOf(Bug.JOIN to "4 more"))
        /** Two bills for the lights round one roof, one of them with a slip in it. */
        fun bills(l: Int, w: Int, bug: String) = Proof(Fam.WALK, 0.25, "${Clerk.lights(null, l, w)}", mapOf(bug to "${Clerk.lights(bug, l, w)}"))
        /** Two rafts tied into one: is it as far round as both apart? */
        val docked = Proof(Fam.JOINED, 0.35, "less", mapOf(Bug.JOIN to "same"))
    }
}
