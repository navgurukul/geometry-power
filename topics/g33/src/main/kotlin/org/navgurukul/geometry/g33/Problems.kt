package org.navgurukul.geometry.g33

import org.navgurukul.geometry.core.geo.Blade
import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Problem
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** Where the picture of a solid is taken from. */
internal data class View3(val turn: Double, val lift: Double) { val seat get() = Seat(turn, lift) }

/** What the learner is asked to work on. */
internal sealed interface Task {
    /** Draw the face this cut opens. */
    class Shape(val body: Body, val blade: Blade, val view: View3) : Task { val cut by lazy { Cut(body, blade) } }
    class Count(val body: Body, val blade: Blade, val view: View3) : Task { val cut by lazy { Cut(body, blade) } }
    /** A level cut [z] above the flat end; [drawn] is false when only words are given. */
    class Width(val body: Body, val z: Double, val drawn: Boolean, val stuff: String) : Task { val half get() = abs(z * 2 - body.high) < 1e-9 }
    class CanIt(val body: Body, val sort: Sort) : Task
    /** Glowing cuts through something unseen, in the six solids' own sizes. */
    class Whose(val glow: Glow, val sort: Sort, val upright: Sort?, val hidden: Form3) : Task
    enum class Glow { LEVEL, UPRIGHT, BOTH, FIVE }
    class Spin(val flag: Flag, val ask: What, /** For a triangle: whether its long side is on the stick. */ val other: Boolean, val who: String) : Task
    enum class What { WIDE, HOLE, WHICH, DRAW }
}

internal class Q(override val family: String, difficulty: Double, override val answer: String, bugs: Map<String, String>, val task: Task, /** How deep it goes: 1 looks, 2 properties, 3 links. */ val stage: Int) : Problem {
    override val difficulty = difficulty.coerceIn(0.0, 1.0)
    override val bugAnswers = bugs.filterValues { it.isNotEmpty() && it != answer }
    val say: String get() = when (val t = task) {
        is Task.Shape -> "Draw the 'new face' this wire opens, looked at straight."
        is Task.Count -> "How many 'sides' will the new face have? The wire goes right through."
        is Task.Width -> { val b = t.body; val what = "${b.form.a.cap()} of ${t.stuff}: ${num(b.w)} cm wide" + if (b.form == Form3.BALL) "" else ", ${num(b.h)} tall"
            val where = if (t.half) (if (b.form == Form3.BALL) "through its middle" else "half-way up") else "${num(t.z)} cm from its ${if (b.form == Form3.BALL) "lowest point" else "flat end"}"
            if (t.drawn) "A 'level' cut${if (t.half) " " else ", "}$where. How wide is the new face?" else if (b.form == Form3.BALL) "A ball '${num(b.w)} cm' wide is cut ${if (t.half) "'$where'" else "'level' ${num(t.z)} cm up"}. How wide is the new face?" else "$what. Cut it 'level' $where: how wide is the new face?" }
        is Task.CanIt -> "One straight cut of this ${t.body.form.word}: ${t.sort.a}. Make it, or say 'never'."
        is Task.Whose -> when (t.glow) { Task.Glow.LEVEL -> "A 'level' cut of something unseen. Tap all it could be, any size."; Task.Glow.UPRIGHT -> "An 'upright' cut through its middle. Tap all it could be, any size."
            Task.Glow.BOTH -> "A 'level' and an 'upright' middle cut. Tap all it could be, any size."; Task.Glow.FIVE -> "Five 'level' cuts, one above the other. Tap all it could be." }
        is Task.Spin -> when (t.ask) { Task.What.WIDE -> "${t.who} spins this flag. How 'wide' is the solid it sweeps?"; Task.What.HOLE -> "${t.who} spins this flag. How wide a 'hole' is left? Write 0 for none."
            Task.What.WHICH -> "Rub the pencil. Which solid will this flag 'sweep'?"; Task.What.DRAW -> "Draw the 'flag' that sweeps this pot when the pencil spins." } }
    /** Nudges, the widest first. None holds the answer. */
    val nudges: List<String> get() = when (val t = task) {
        is Task.Shape -> listOf("Where does the wire go in, and where does it come out?", "Look straight at the new face, not from your seat.", if (t.body.form.round) "Does it cross a flat skin or a round one?" else "What does each flat face leave on the cut?")
        is Task.Count -> listOf("Which faces does the wire touch? Look behind too.", "Each flat face it touches leaves one straight side.", "Follow the line round. Are you home yet?")
        is Task.Width -> listOf("Is the solid as wide up there as at its flat end?", if (t.body.form == Form3.CAN) "Do its walls lean?" else if (t.body.form == Form3.BALL) "Where is a ball widest?" else "How much of the height is left above the cut?", if (t.body.form in listOf(Form3.CONE, Form3.TENT)) "The part above the cut is a small copy of the whole." else "Draw it from the side.")
        is Task.CanIt -> listOf("Which faces would the wire have to touch?", "Which face is the hardest to reach?", if (t.sort in listOf(Sort.CIRCLE, Sort.OVAL, Sort.ARCH, Sort.TWO)) "Which skins can leave a curve?" else "Try a slant, not only level and upright.")
        is Task.Whose -> listOf("Take one solid at a time. Cut it the same way in your mind.", "Could a pointed one give this too?", "Could a flat-topped one give this too?")
        is Task.Spin -> when (t.ask) { Task.What.DRAW -> listOf("The pencil runs up the middle of the pot.", "Draw only what is on one side of the pencil.", "How far out is the rim from the pencil?"); Task.What.WHICH -> listOf("Follow one corner of the flag round.", "Is any part of the flag touching the pencil?", "What does the slanting side sweep?")
            else -> listOf("Follow the flag's far corner half a turn.", "Where is the flag after half a turn?", "Count both sides of the pencil.") } }
    /** Why it is so, once it is answered. */
    val why: String get() = when (val t = task) {
        is Task.Shape -> { val c = t.cut; if (c.curves == 1 && c.straight == 0) "Only the round skin is cut: one 'curve', all the way round." else if (c.curves > 0) "The round skin leaves a 'curve', a flat face a 'straight' side." else if (t.body.form == Form3.CONE) "Through its tip, a cone has 'straight' sides." else if (t.body.form.round) "Along its length, a can has 'straight' sides." else if (c.sort == Sort.FOUR) "Four faces, four sides. On this slant the corners are 'not square'." else "It touches '${c.straight} flat faces', and each leaves one straight side." }
        is Task.Count -> "It touches '$answer faces', and each leaves one straight side."
        is Task.Width -> { val b = t.body; when (b.form) { Form3.CAN -> "Its walls stand upright, so every level cut is as wide: '$answer cm'."; Form3.BALL -> if (t.half) "Through the middle a ball is widest: '$answer cm'." else "Off the middle a ball is narrower: '$answer cm'."
            else -> if (t.half) "Half the height is left above, so half the width: '$answer cm'." else "${num(b.h - t.z)} of ${num(b.h)} cm are left above. Take the same share of ${num(b.w)}: '$answer cm'." } }
        is Task.CanIt -> if (answer == "yes") "It can be done${if (Gives.slanted(t.body, t.sort)) ", with a 'slanting' wire" else ""}." else "'Never'. ${Gives.whyNot(t.body, t.sort)}"
        is Task.Whose -> "Fits: ${answer.replace(",", ", ")}."
        is Task.Spin -> when (t.ask) { Task.What.WIDE -> "It reaches ${num(t.flag.across / 2)} cm out on 'both' sides of the pencil: '$answer cm'."; Task.What.HOLE -> "Nothing sweeps the ${num(t.flag.gap)} cm beside the pencil, on 'both' sides: '$answer cm'."
            Task.What.WHICH -> if (t.flag.gap > 0) "Nothing touches the pencil, so the middle stays 'empty'." else "Each point of the flag draws a 'circle' round the pencil."; Task.What.DRAW -> "The flag is 'half' of the pot's outline: the other half comes from spinning." } }
}

internal object Make {
    const val SHAPE = "cut-shape"; const val COUNT = "count-sides"; const val WIDTH = "cut-width"; const val CAN = "can-it"; const val WHOSE = "whose-slices"; const val SPIN = "spin-flag"
    val FAMILIES = listOf(SHAPE, COUNT, WIDTH, CAN, WHOSE, SPIN)
    /** The shortest a side may be, in centimetres on solids about 6 cm big: 3 mm on paper. */
    private const val LEAST = 0.6
    /** Whether a finger could draw this face so that anyone would read it right: no tiny side, no corner so blunt that it looks like a bend, no bend so slight that it looks straight. */
    fun drawable(c: Cut): Boolean { if (c.empty) return false; if (c.straight == 0) return true; val f = c.face; val size = kotlin.math.hypot(f.maxOf { it.x } - f.minOf { it.x }, f.maxOf { it.y } - f.minOf { it.y }); val n = c.sides.size
        return c.sides.all { s -> s.ps.zipWithNext { a, b -> a far b }.sum() > (if (c.curves > 0) 0.2 else 0.15) * size && (s.straight || s.ps.maxOf { org.navgurukul.geometry.core.geo.gapToPiece(it, s.ps.first(), s.ps.last()) } > 0.1 * (s.ps.first() far s.ps.last())) } && c.sides.indices.all { i -> val a = c.sides[i].ps; val b = c.sides[(i + 1) % n].ps; org.navgurukul.geometry.core.geo.angle(way(a, false), P.O, way(b, true)) > if (c.curves > 0) 38 else 22 } }
    /** Which way a side runs where it begins, or where it ends. */
    private fun way(s: List<P>, begins: Boolean): P { val k = if (s.size > 4) 2 else 1; return if (begins) s[k] - s[0] else s.last() - s[s.size - 1 - k] }

    /** A cut whose sides can all be seen, and which goes through a corner or stays well clear of it. */
    fun fair(c: Cut): Boolean = !c.empty && c.sides.all { s -> s.ps.zipWithNext { a, b -> a far b }.sum() >= LEAST } && Cut.stretch(c.face) < 4 && (c.curves == 0 || c.straight == 0 || c.sides.filter { it.straight }.minOf { it.ps.first() far it.ps.last() } > 0.4 * (c.face.maxOf { it.x } - c.face.minOf { it.x })) && c.solid.let { s -> s.corners.isEmpty() || s.round || s.corners.all { abs(c.blade.side(it)).let { d -> d < 1e-6 || d > 0.35 } } }

    /** The answers of the wrong ideas for a cut face. */
    private fun wrong(b: Body, c: Cut): Map<String, String> = mapOf(Bug.KNOWN to b.form.usual.word,
        // From the side a circle looks like an oval, and square corners look slanted.
        Bug.SEAT to when (c.sort) { Sort.CIRCLE -> Sort.OVAL.word; Sort.SQUARE, Sort.LONG -> Sort.FOUR.word; else -> "" },
        Bug.ROUND to if (b.form.round) Sort.CIRCLE.word else "")
    fun shape(b: Body, blade: Blade, view: View3): Q { val c = Cut(b, blade); val slant = abs(blade.n.z).let { it > 0.02 && it < 0.999 }
        return Q(SHAPE, 0.10 + (if (c.sort != b.form.usual) 0.15 else 0.0) + if (slant) 0.25 else 0.0, c.sort.word, wrong(b, c), Task.Shape(b, blade, view), if (slant) 2 else 1) }
    fun count(b: Body, blade: Blade, view: View3): Q { val c = Cut(b, blade); return Q(COUNT, 0.25 + 0.08 * abs(c.straight - 4), "${c.straight}", mapOf(Bug.FRONT to "${front(c, view) + 1}"), Task.Count(b, blade, view), 2) }
    /** How many of its sides lie on faces turned to the eye. */
    fun front(c: Cut, view: View3) = c.sides.count { view.seat.faces(c.solid, it.skin) }
    fun width(b: Body, z: Double, drawn: Boolean, stuff: String = "soap"): Q { val v = exactWidth(b, z); val half = abs(z * 2 - b.high) < 1e-9
        return Q(WIDTH, 0.30 + (if (half) 0.0 else 0.15) + (if (b.form == Form3.BALL && !half) 0.15 else 0.0) + if (drawn) 0.0 else 0.10, v.show(), mapOf(Bug.SAME to num(b.w)), Task.Width(b, z, drawn, stuff), if (half) 2 else 3) }
    private fun exactWidth(b: Body, z: Double): Exact = when (b.form) { Form3.CONE, Form3.TENT -> Exact.of(b.w) * Exact.of(b.h - z) / Exact.of(b.h); Form3.BALL -> { val d = z - b.w / 2; Exact.root(b.w * b.w / 4 - d * d) * 2 }; else -> Exact.of(b.w) }
    fun canIt(b: Body, s: Sort): Q { val yes = s in Gives.of(b); val slant = yes && Gives.slanted(b, s)
        return Q(CAN, 0.35 + (if (slant) 0.15 else 0.0) + if (yes) 0.0 else 0.25, if (yes) "yes" else "never", mapOf(Bug.LEVEL to if (slant) "never" else "", Bug.KNOWN to if (yes && s != b.form.usual) "never" else ""), Task.CanIt(b, s), if (yes) 2 else 3) }

    /** A blade that opens [s] in [b], where one can: the first fair one between marks that a wire can catch. */
    fun way(b: Body, s: Sort): Blade? { var spare: Blade? = null; for (t in listOf(0.0, 45.0, 30.0, 15.0, 60.0, 90.0)) { val e = Edge(b.solid.corners, t, b.solid.middle); for (p in e.marks) for (q in e.marks) if (p !== q) { val (u, v) = e.settle(p.at, q.at, 0.01) ?: continue; val bl = e.blade(u, v); val c = Cut(b, bl); if (c.empty || c.sort != s) continue; if (fair(c)) return bl; if (spare == null) spare = bl } }; return spare }

    // ---- which solids fit what glows

    /** What a level cut half-way up opens in each solid, and what an upright cut through the middle can open. Sizes may differ, but a cube is always as high as it is wide. */
    fun level(f: Form3) = when (f) { Form3.BALL, Form3.CAN, Form3.CONE -> Sort.CIRCLE; Form3.WEDGE -> Sort.TRIANGLE; else -> Sort.SQUARE }
    fun upright(f: Form3, s: Sort) = when (f) { Form3.BALL -> s == Sort.CIRCLE; Form3.CONE, Form3.TENT -> s == Sort.TRIANGLE; Form3.CUBE -> s == Sort.SQUARE; else -> s == Sort.LONG || s == Sort.SQUARE }
    private val FORMS = Body.SIX.map { it.form }
    fun fits(t: Task.Whose): List<Form3> = FORMS.filter { f -> when (t.glow) { Task.Glow.LEVEL -> level(f) == t.sort; Task.Glow.UPRIGHT -> upright(f, t.sort); Task.Glow.BOTH -> level(f) == t.sort && upright(f, t.upright!!); Task.Glow.FIVE -> f == t.hidden } }
    fun list(fs: Collection<Form3>) = FORMS.filter { it in fs }.joinToString(",") { it.word }.ifEmpty { "none" }
    fun whose(hidden: Form3, glow: Task.Glow): Q { val b = Body.SIX.first { it.form == hidden }; val up = Cut(b, upright(b)).sort; val t = Task.Whose(glow, if (glow == Task.Glow.UPRIGHT) up else level(hidden), if (glow == Task.Glow.BOTH) up else null, hidden); val fit = fits(t); val one = glow == Task.Glow.LEVEL || glow == Task.Glow.UPRIGHT
        return Q(WHOSE, 0.25 + (if (one) 0.15 else 0.0) + if (fit.size > 1) 0.15 else 0.0, list(fit), mapOf(Bug.KNOWN to if (one) expected(t.sort) else ""), t, if (one) 2 else 1) }
    /** The solids whose usual shape is [s]; nothing when no solid is known for it. */
    fun expected(s: Sort) = FORMS.filter { it.usual == s }.let { if (it.isEmpty()) "" else list(it) }
    /** Every solid that can give this face to some straight cut when its sizes are free. A cube stays as high as it is wide. */
    fun anySize(s: Sort): List<Form3> = FORMS.filter { f -> s in Gives.of(Body(f, 5.0, if (f == Form3.CUBE || f == Form3.BALL) 5.0 else 8.0)) || f != Form3.CUBE && f != Form3.BALL && s in Gives.of(Body(f, 6.0, 5.0)) }
    /** The upright blade through the middle, facing us. */
    fun upright(b: Body) = Blade(V3.O, V3(0.0, -1.0, 0.0))

    // ---- flags

    fun spin(f: Flag, ask: Task.What, other: Boolean = false, who: String = "Asha"): Q { val gap = f.gap > 0; val hard = 0.20 + (if (ask == Task.What.WIDE || ask == Task.What.HOLE) 0.15 else 0.0) + (if (gap) 0.15 else 0.0) + (if (other) 0.15 else 0.0) + if (ask == Task.What.DRAW) 0.10 else 0.0
        return when (ask) { Task.What.WIDE -> Q(SPIN, hard, num(f.across), mapOf(Bug.FLAG to num(f.wide)), Task.Spin(f, ask, other, who), 2); Task.What.HOLE -> Q(SPIN, hard, num(f.hole), mapOf(Bug.GAP to "0"), Task.Spin(f, ask, other, who), 2)
            Task.What.WHICH -> Q(SPIN, hard, sweeps(f), mapOf(Bug.GAP to if (gap) "a full can" else ""), Task.Spin(f, ask, other, who), 1); Task.What.DRAW -> Q(SPIN, hard, "half the outline", mapOf(Bug.FLAG to "the whole outline"), Task.Spin(f, ask, other, who), 3) } }
    fun sweeps(f: Flag) = when { f.gap > 0 -> "a can with a hole"; f.ps.size == 3 -> if (f.across > f.tall) "a flat cone" else "a tall cone"; else -> "a full can" }

    // ---- one of a family, as it comes

    private val POTS = listOf(listOf(P(2, 0), P(4, 6)), listOf(P(4, 0), P(2, 6)), listOf(P(3, 0), P(3, 6)), listOf(P(2, 0), P(2, 3), P(4, 3), P(4, 6)), listOf(P(4, 0), P(4, 3), P(2, 3), P(2, 6)), listOf(P(3, 0), P(1, 3), P(3, 6)), listOf(P(1, 0), P(4, 3), P(2, 6)))
    fun pot(rng: Random) = Flag.pot(POTS.random(rng))
    fun flag(rng: Random, gap: Boolean, tri: Boolean): Flag = if (tri) { val a = 2 + rng.nextInt(4); var b = 3 + rng.nextInt(5); if (b == a) b++; Flag.tri(a.toDouble(), b.toDouble()) } else Flag.rect(2.0 + rng.nextInt(5), 3.0 + rng.nextInt(6), if (gap) 1.0 + rng.nextInt(3) else 0.0)
    /** A triangle whose cone is plainly tall or plainly flat, by its whole width. */
    fun plainCone(rng: Random): Flag = listOf(2 to 5, 2 to 6, 2 to 7, 3 to 7, 3 to 3, 4 to 3, 4 to 4, 4 to 5, 5 to 3, 5 to 4, 5 to 5, 5 to 6).let { l -> if (rng.nextBoolean()) l.take(4) else l.drop(4) }.random(rng).let { (a, b) -> Flag.tri(a.toDouble(), b.toDouble()) }
    private val STUFF = mapOf(Life.COOKING to "jaggery", Life.SCIENCE to "wax", Life.BUILD to "wood", Life.ART to "clay", Life.FARM to "cheese", Life.NATURE to "ice", Life.SPORT to "foam", Life.SHOP to "soap", Life.GAMES to "clay", Life.TRAVEL to "salt")
    private fun stuff(world: World, rng: Random) = STUFF.getValue(world.pick(rng, STUFF.keys))

    /** A blade through [b]: 0 level, 1 upright, 2 on a slant. Always gives a fair cut, and one that can be drawn. */
    fun blade(b: Body, way: Int, rng: Random): Blade { repeat(600) { val mid = b.high * (0.28 + 0.44 * rng.nextDouble()); val turn = rng.nextDouble() * 360
            val blade = when (way) { 0 -> Blade.level(mid)
                1 -> { val a = if (b.form == Form3.CUBE || b.form == Form3.BOX || b.form == Form3.TENT) rng.nextInt(4) * 90.0 else if (b.form == Form3.WEDGE) -90.0 + rng.nextInt(3) * 120 else turn; val n = V3(cos(a * PI / 180), sin(a * PI / 180), 0.0); val off = when (b.form) { Form3.CONE, Form3.TENT, Form3.WEDGE -> 0.0; else -> (rng.nextDouble() - 0.5) * 0.4 * b.w }; Blade(n * off, n) }
                else -> { val lean = (25 + rng.nextDouble() * 45) * PI / 180; val t = if (b.form.round) turn else rng.nextInt(24) * 15.0; Blade(V3(0.0, 0.0, mid), V3(sin(lean) * cos(t * PI / 180), sin(lean) * sin(t * PI / 180), cos(lean))) } }
            val c = Cut(b, blade); if (fair(c) && drawable(c) && c.sort != Sort.NONE && (c.sort != Sort.OVAL || Cut.stretch(c.face) > 1.3) && (c.sort != Sort.FOUR || Sketched.ofFace(c).lean > 20)) return blade }
        return Blade.level(b.high / 2) }
    /** A place to stand from which the cut line can be followed: no face of the solid is seen edge on, and at least one side of the cut is hidden or it could simply be counted. */
    fun view(c: Cut, rng: Random): View3 { var best = View3(28.0, 24.0); var most = -1.0; repeat(24) { val v = View3(rng.nextDouble() * 360, 16 + rng.nextDouble() * 16); val s = v.seat; val n = normalsOf(c.solid); val open = if (c.solid.round) 0.4 else n.minOf { abs(it dot s.toward) }; val seen = front(c, v); val blade = abs(c.blade.n dot s.toward)
            val good = minOf(open, 0.4) + minOf(blade, 0.4) + if (seen in 1 until maxOf(2, c.sides.size)) 0.5 else 0.0; if (good > most) { most = good; best = v } }; return best }
    private val FLAT = listOf(Body(Form3.CUBE, 5.0), Body(Form3.BOX, 6.0, 4.0, 5.0), Body(Form3.TENT, 6.0, 6.0), Body(Form3.WEDGE, 6.0, 7.0), Body(Form3.BAR, 3.0, 5.0))

    fun one(family: String, rng: Random, world: World): Q = when (family) {
        SHAPE -> { val b = Body.SIX.random(rng); val bl = blade(b, if (b.form == Form3.BALL) rng.nextInt(2) else rng.nextInt(3), rng); shape(b, bl, view(Cut(b, bl), rng)) }
        COUNT -> { val b = FLAT.random(rng); val want = 3 + rng.nextInt(minOf(6, b.solid.faceCount - 2)); var bl = blade(b, 2, rng); for (k in 0 until 40) { if (Cut(b, bl).straight == want) break; bl = steep(b, rng) ?: bl }; count(b, bl, view(Cut(b, bl), rng)) }
        WIDTH -> width(rng, world)
        CAN -> { val b = Body.SIX.random(rng); val all = Page.SORTS; val yes = rng.nextBoolean(); canIt(b, all.filter { (it in Gives.of(b)) == yes }.random(rng)) }
        WHOSE -> whose(Body.SIX.random(rng).form, Task.Glow.entries.random(rng))
        else -> { val who = world.scene(world.pick(rng), rng).who; when (rng.nextInt(5)) { 0 -> spin(flag(rng, false, false), Task.What.WIDE, who = who); 1 -> spin(flag(rng, true, false), if (rng.nextBoolean()) Task.What.WIDE else Task.What.HOLE, who = who); 2 -> flag(rng, false, true).let { spin(it, Task.What.WIDE, it.across / 2 > it.tall, who) }
            3 -> { val gap = rng.nextBoolean(); val tri = !gap && rng.nextBoolean(); spin(if (tri) plainCone(rng) else flag(rng, gap, false), Task.What.WHICH, who = who) }; else -> spin(pot(rng), Task.What.DRAW, who = who) } } }
    /** Any slanting blade, for the rarer numbers of sides. Null when the try was not fair. */
    private fun steep(b: Body, rng: Random): Blade? { val n = V3(rng.nextDouble() * 2 - 1, rng.nextDouble() * 2 - 1, rng.nextDouble() * 1.4 - 0.2); if (n.len < 0.2) return null; val bl = Blade(b.solid.middle + V3(rng.nextDouble() - 0.5, rng.nextDouble() - 0.5, rng.nextDouble() - 0.5) * (0.4 * b.w), n); val c = Cut(b, bl); return bl.takeIf { fair(c) && c.curves == 0 && c.straight in 3..8 } }
    private fun width(rng: Random, world: World): Q { while (true) { val form = listOf(Form3.CONE, Form3.CONE, Form3.TENT, Form3.CAN, Form3.BALL).random(rng); val w = 2.0 * (2 + rng.nextInt(11)); val h = 6.0 + rng.nextInt(25); if (h < w * 0.5 || h > w * 3) continue; val drawn = rng.nextInt(3) > 0; val b = if (form == Form3.BALL) Body(form, w) else Body(form, w, h)
            val z = if (rng.nextBoolean()) b.high / 2 else 1.0 + rng.nextInt(b.high.toInt() - 1); val v = widthAt(b, z); if (abs(v - Math.rint(v)) > 1e-9 || v < 1 || abs(z - Math.rint(z)) > 1e-9) continue; return width(b, z, drawn, stuff(world, rng)) } }

    private val SPAN = mapOf(SHAPE to 0.10..0.50, COUNT to 0.25..0.57, WIDTH to 0.30..0.65, CAN to 0.35..0.60, WHOSE to 0.25..0.55, SPIN to 0.20..0.50)
    /** A fresh problem as near to [want] as a few tries can bring it, every family having its turn. */
    fun near(rng: Random, want: Double, world: World): Q { val fit = FAMILIES.filter { want in (SPAN.getValue(it).start - 0.08)..(SPAN.getValue(it).endInclusive + 0.08) }.ifEmpty { if (want < 0.3) listOf(SHAPE, SPIN) else listOf(CAN, WIDTH, COUNT) }; val f = fit.random(rng)
        return List(9) { one(f, rng, world) }.minBy { abs(it.difficulty - want) } }

    /** What someone typed as a length: the answer's own text when it is that, the text of the wrong idea it equals, or as typed. Null when it can't be read. */
    fun read(q: Q, typed: String): Pair<String, Boolean>? { val truth = Exact.parse(q.answer) ?: return typed to (typed == q.answer); val j = truth.judge(typed); if (j == Exact.Typed.UNREAD) return null; if (j == Exact.Typed.SAME) return q.answer to true
        q.bugAnswers.values.firstOrNull { a -> Exact.parse(a)?.judge(typed) == Exact.Typed.SAME }?.let { return it to false }; return typed to false }
}
/** A diagonal, for cuts that lean. */
internal val ROOT2 = sqrt(2.0)
