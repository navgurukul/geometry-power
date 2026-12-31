package org.navgurukul.geometry.g29

import org.navgurukul.geometry.core.geo.AngleIs
import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.geo.Fact
import org.navgurukul.geometry.core.geo.Figure
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.Reasoner
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Form
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Problem
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** What a question shows. */
internal sealed interface Task {
    /** A line passes [d] from the middle of something with spoke [r]. [drawn]: with a picture from the start. */
    data class Meets(val r: Double, val d: Double, val unit: String, val drawn: Boolean) : Task
    enum class Kind { DROP, BALL, TRAIN }
    /** Something let go. [back]: its path is shown, and the place where it left is asked. */
    data class Fly(val t: Throw, val kind: Kind, val back: Boolean) : Task { /** What held it on the ring. */ val hold get() = when (kind) { Kind.DROP -> "rib"; Kind.BALL -> "string"; Kind.TRAIN -> "spoke" } }
    /** One card, one friend. [free]: either way round may be used, and an elder stands in the way of one of them. */
    data class Wet(val yard: Yard, val free: Boolean) : Task
    enum class Part { SPOKE, PAIR, CHORD }
    /** [m] is the corner at the middle. [bare]: no colours to help. */
    data class Square(val part: Part, val m: Int, val bare: Boolean) : Task
    /** Pieces at the corners A, B, C. The piece at A is asked. [told]: the pieces at C are given, else only the three bars. */
    data class Pot(val x: Int, val y: Int, val z: Int, val told: Boolean, val drawn: Boolean) : Task { val ab get() = x + y; val bc get() = y + z; val ca get() = z + x
        /** What is left for C on CA and on BC when A takes [g]. */
        fun atC(g: Double): Pair<Double, Double> = ca - g to if (told) z.toDouble() else bc - (ab - g) }
    /** Spoke [r], outside point [d] from the middle, touching length [t] when it is a whole number. [gap]: d is told as the way past the edge. [askR]: the spoke is asked. */
    data class Far(val r: Int, val d: Int, val gap: Boolean, val askR: Boolean, val unit: String) : Task { val square get() = d * d - r * r; val t get() = sqrt(square.toDouble()) }
    /** A chord cuts off [arc] degrees of rim on one side of a touching line. [far]: the corner on the other side of the rim is asked instead of the lean. */
    data class Lean(val arc: Int, val far: Boolean, val bare: Boolean) : Task
    /** A figure with spokes missing; see [Chase]. */
    data class Proof(val chase: Chase) : Task
}

internal class Q(override val family: String, override val difficulty: Double, override val answer: String, override val bugAnswers: Map<String, String>, val task: Task, /** What is round here: "a plate". */ val thing: String, val stage: Int, val key: Int) : Problem {
    val typed get() = task is Task.Square || task is Task.Pot || task is Task.Far || task is Task.Lean
    val unit get() = when (val t = task) { is Task.Far -> t.unit; is Task.Meets -> t.unit; is Task.Pot -> "cm"; else -> "°" }
    val bare get() = thing.substringAfter(' ')
    /** What the ring is drawn as. */
    val stuff: Stuff get() = when (val t = task) { is Task.Meets, is Task.Far -> stuff(thing); is Task.Square -> if (t.bare) Stuff.PAGE else stuff(thing); is Task.Lean -> if (t.bare) Stuff.PAGE else stuff(thing); else -> Stuff.PAGE }
    fun bug(given: String) = bugAnswers.entries.firstOrNull { it.value == given }?.key
    /** A typed answer in the form the app keeps; null when it cannot be read. */
    fun heard(said: String): String? { if (!typed) return said; val truth = Exact.parse(answer.removeSuffix("°")) ?: return said
        fun fits(v: Exact) = when (v.judge(said)) { Exact.Typed.SAME, Exact.Typed.ROUNDED -> true; else -> false }
        if (truth.judge(said) == Exact.Typed.UNREAD) return null; if (fits(truth)) return answer
        return bugAnswers.values.firstOrNull { b -> Exact.parse(b)?.let(::fits) == true } ?: said }

    fun ask(depth: Int): String { val deep = depth >= 3; return when (val t = task) {
        is Task.Meets -> "A straight thread passes $thing. Does it 'miss', 'touch' or 'cut' it?"
        is Task.Fly -> { val s = sign(t.t.way); if (t.back) when (t.kind) { Task.Kind.DROP -> "Spinning $s, one rib let this drop go. 'Tap' the place on the rim."; Task.Kind.BALL -> "A ball went round $s until its string snapped. 'Tap' where that was."; Task.Kind.TRAIN -> "A toy train ran round $s and left where the rail ended. 'Tap' that place." }
            else when (t.kind) { Task.Kind.DROP -> "The umbrella spins $s. This drop lets go: 'draw' its p'path'."; Task.Kind.BALL -> "A ball goes round $s on a string. The string snaps here: 'draw' its p'path'."; Task.Kind.TRAIN -> "The train goes round $s. Here the rail ends: 'draw' its p'path'." } }
        is Task.Wet -> { val g = t.yard.friends[0]; if (t.free) "Wet ${g.name}, not ${called(t.yard.guests.first { !it.friend }.name)}. Choose the way round and the r'rib'." else "The umbrella spins ${sign(t.yard.cards[0])}. Which r'rib' must let go to wet ${g.name}?" }
        is Task.Square -> when (t.part) { Task.Part.SPOKE -> if (deep) "XT is a 'tangent' at T. How big is ∠OXT?" else "XT just 'touches' $thing at T. How big is corner X?"
            Task.Part.PAIR -> if (deep) "XA and XB are 'tangents'. How big is ∠AXB?" else "Two lines from X just 'touch' $thing. How big is corner X?"
            Task.Part.CHORD -> if (deep) "TQ is a 'chord'. How big is ∠OTQ?" else "The line goes in at T and out at Q. How big is the corner at T?" }
        is Task.Pot -> if (t.told) "A pot touches three bars. How far from corner A does it touch?" else "Bars of ${t.ab}, ${t.bc} and ${t.ca} cm hold a pot. How far from A does it touch?"
        is Task.Far -> if (t.askR) (if (deep) "XT is a 'tangent'. How long is the r'spoke'?" else "XT just 'touches' at T. How long is the r'spoke'?") else if (deep) "XT is a 'tangent'. How long is it?" else "XT just 'touches' $thing at T. How long is p'XT'?"
        is Task.Lean -> if (t.far) "TX is a 'tangent'. How big is the corner at C?" else if (deep) "TX is a 'tangent', TQ a 'chord'. How big is the corner between them?" else "TX just 'touches' ${if (stuff == Stuff.LAKE) "the lake" else "the rim"}. By how much does TQ lean away from it?"
        is Task.Proof -> t.chase.ask } }

    val hints: List<String> get() = when (val t = task) {
        is Task.Meets -> listOf("How long is the 'spoke'?", "Compare it with the way from the middle to the thread's 'nearest' spot.")
        is Task.Fly -> if (t.back) listOf("Run the path 'backwards' until it meets the rim.", "At that place, the ${t.hold} is 'square' to the path. And which way was it going round?") else listOf("Where was it going just 'before'?", "Lay a 'square corner' on the ${t.hold}.")
        is Task.Wet -> if (t.free) listOf("From a friend, 'two' lines just touch the umbrella: one for each way round.", "Follow both. Who stands 'in the way'?") else listOf("Draw a line from ${t.yard.friends[0].name} that just 'touches' the umbrella.", "There are two. Which one goes ${sign(t.yard.cards[0])} at the rim?")
        is Task.Square -> when (t.part) { Task.Part.SPOKE -> listOf("Does the line touch, or go in?", "What do you know about the corner at 'T'? Now use the triangle."); Task.Part.PAIR -> listOf("What do you know about the corners at A and at B?", "Four corners of OAXB make 360° together."); Task.Part.CHORD -> listOf("Does the line just touch, or does it go 'in'?", "OT and OQ are both spokes. What kind of triangle do they make?") }
        is Task.Pot -> listOf("From one corner, both ways to the pot are 'equally long'.", if (t.told) "Take the piece at C away from its two bars." else "Add the two bars that meet at A. What is in there besides the two pieces you want?")
        is Task.Far -> listOf("Draw the spoke OT. What do you know about the corner at 'T'?", "Which side lies 'across' from the square corner? That one is the longest.")
        is Task.Lean -> if (t.far) listOf("How big is the lean between TQ and the 'touching' line?", "Both the lean and the corner at C are 'half' of the same piece of rim.") else listOf("Draw the spokes to T and Q. What kind of triangle do they make?", if (t.arc > 180) "The lean is the 'square' corner and the triangle's corner at T together." else "Take its corner at T from the 'square' one.")
        is Task.Proof -> t.chase.hints }

    /** The sum behind the answer, as it can be written. */
    val sum: String get() = when (val t = task) {
        is Task.Meets -> "${nice(t.d)} ${if (t.d < t.r) "<" else if (t.d > t.r) ">" else "="} ${nice(t.r)}"
        is Task.Fly -> "${t.hold} ⟂ path"; is Task.Wet -> "rib ⟂ path"
        is Task.Square -> when (t.part) { Task.Part.SPOKE -> "90° − ${t.m}° = ${90 - t.m}°"; Task.Part.PAIR -> "360° − 90° − 90° − ${t.m}° = ${180 - t.m}°"; Task.Part.CHORD -> "(180° − ${t.m}°) ÷ 2 = $answer°" }
        is Task.Pot -> if (t.told) "${t.ca} − ${t.z} = ${t.x}" else "(${t.ab} + ${t.ca} − ${t.bc}) ÷ 2 = ${t.x}"
        is Task.Far -> if (t.askR) "√(${t.d}² − ${nice(t.t)}²) = ${t.r}" else "√(${t.d}² − ${t.r}²) = $answer"
        is Task.Lean -> if (t.far) "90° ${if (t.arc > 180) "+" else "−"} ${nice(abs(90 - t.arc / 2.0))}° = ${nice(t.arc / 2.0)}°" else "${t.arc}° ÷ 2 = ${nice(t.arc / 2.0)}°"
        is Task.Proof -> t.chase.sum }

    val why: String get() = when (val t = task) {
        is Task.Meets -> if (t.d < t.r) "${nice(t.d)} ${t.unit} is 'less' than a spoke. So the thread goes in." else if (t.d > t.r) "${nice(t.d)} ${t.unit} is 'more' than a spoke. So there is a gap." else "The nearest spot is exactly 'one spoke' away. So it just touches."
        is Task.Fly -> if (t.back) "There the r'${t.hold}' is q'square' to the path, and it was going that way." else "It goes on the way it was going: p'dead straight', q'square' to the r'${t.hold}'."
        is Task.Wet -> if (t.free) "The other line just touches as well, but someone stands in it." else "From there the p'path' just touches the rim, and it runs to ${t.yard.friends[0].name}."
        is Task.Square -> when (t.part) { Task.Part.SPOKE -> "It just touches, so T is q'90°'. O and X share the other 90°."; Task.Part.PAIR -> "Both touching places have q'90°'. O and X share the other 180°."; Task.Part.CHORD -> "The line goes in, so it is 'not' square. Two spokes make two equal corners." }
        is Task.Pot -> if (t.told) "C has two pieces of ${t.z}. What is left of CA belongs to A." else "The bars at A hold A's piece twice, and a whole ${t.bc} besides."
        is Task.Far -> "The corner at T is q'square', so OX is the 'longest'. Take the squares away."
        is Task.Lean -> if (t.far) "TQ leans ${nice(t.arc / 2.0)}° from the tangent. C looks at the same piece of rim, so it is 'as big'." else "The lean is always 'half' of the piece of rim that is cut off."
        is Task.Proof -> t.chase.why }

    /** What the answer they gave would mean in this picture. */
    fun means(given: String): String = if (task is Task.Wet) runs(given, task) else when (bug(given)) {
        Bug.OUT -> if ((task as? Task.Fly)?.back == true) "That r'${(task as Task.Fly).hold}' points 'along' the path. On the rim it was going q'sideways'." else "Then it would shoot 'outwards'. But at the rim it was going q'sideways'."
        Bug.BEND -> "What would 'bend' it now? Nothing holds it any more."; Bug.OTHER -> "That is square to the ${(task as? Task.Fly)?.hold ?: "rib"}, too. But it is for the 'other' way round."
        Bug.NEAR -> { val t = task as Task.Meets; "It is close, by ${nice(abs(t.d - t.r))} ${t.unit}. But touching has 'no' gap and 'no' slice: look closer." }
        Bug.ANY -> "90° is for a line that just touches. This one goes 'in' and comes out at ${if (task is Task.Proof) "B" else "Q"}."
        Bug.LONG -> "Longer than OX? OX faces the q'square' corner, so it is the 'longest'."
        Bug.MIDDLE -> middle("CA")
        Bug.LEFT -> if ((task as? Task.Lean)?.far == true) "That is the corner by the r'spoke'. C is as big as the 'lean', which is what is left of 90°." else "That is the corner by the r'spoke'. The lean is what is left of 90°."
        else -> when (task) { is Task.Meets -> "Compare two lengths: the 'spoke', and the way to the thread."; is Task.Fly -> if (task.back) "From there it would have gone p'another way'." else "Not quite: at that moment it was going q'square' to the ${task.hold}."; is Task.Wet -> runs(given, task)
            is Task.Square, is Task.Lean, is Task.Proof -> dashed(given); is Task.Pot -> round(given, task)
            is Task.Far -> "Try it with squares: the two shorter sides must make the square on OX." } }
    private fun middle(bar: String) = "That is the 'middle' of bar $bar. Then the two pieces at C do 'not' match."
    /** Where a drop runs from the rib they chose. */
    private fun runs(given: String, t: Task.Wet): String { val her = t.yard.friends[0].name; val way = if (given.startsWith(sign(1))) 1 else -1; val met = given.drop(1).removeSuffix("°").toDoubleOrNull()?.let { Yard.first(Throw(it, way), t.yard.guests) }; val elder = t.yard.guests.firstOrNull { !it.friend }?.name?.let(::called)
        return when (bug(given)) { Bug.OUT -> "That r'rib' points at $her. But at the rim the drop was going q'sideways'."; Bug.OTHER -> if (t.free) "That rib fits the 'other' way round. But there $elder is in the way." else "That rib would wet $her if it spun the 'other' way round."
            Bug.BEND -> "That fits a drop that goes on 'bending'. But nothing holds it now."; else -> if (met != null && !met.friend) "From there the drop runs into ${called(met.name)}, 'not' $her." else "From there the drop runs p'past' $her." } }
    /** Their corner is drawn, dashed, beside the true one. */
    private fun dashed(given: String): String { val g = given.toDoubleOrNull(); val by = answer.toDouble() - (g ?: 0.0); return if (g == null || g <= 0 || g >= 180) "No corner here can be $given°. Start with the q'square' one." else if (abs(by) <= 4) "Very close! The dashed corner is a little too '${if (by > 0) "thin" else "wide"}'." else "The dashed corner is $given°. The one we want is '${if (by > 0) "wider" else "thinner"}'." }
    /** Going round the stand with their piece: what C gets on its two bars. */
    private fun round(given: String, t: Task.Pot): String { val g = Exact.parse(given)?.toDouble() ?: return "The pieces at a corner must be 'equal'."; val (c1, c2) = t.atC(g); return if (!t.told && g == t.ab / 2.0) middle("AB") else if (g <= 0 || g >= minOf(t.ab, t.ca)) "$given cm does 'not' fit on both bars at A." else if (c2 <= 0) "Then B takes ${nice(t.ab - g)} cm, and bar BC is only ${t.bc}." else "With $given at A, corner C gets ${nice(c1)} on one bar and ${nice(c2)} on the other." }
}

/** How somebody in the yard is spoken of. */
internal fun called(name: String) = if (name == "Postman") "the postman" else name

internal object Make {
    const val MEETS = "touch-cut-miss"; const val FLY = "which-way"; const val WET = "find-rib"; const val SQUARE = "square-fact"; const val POT = "pot-stand"; const val FAR = "how-far"; const val LEAN = "lean-and-arc"; const val PROOF = "touch-proof"
    val ALL = listOf(MEETS, FLY, WET, SQUARE, POT, FAR, LEAN, PROOF)
    private fun q(family: String, difficulty: Double, answer: String, bugs: Map<String, String?>, task: Task, stage: Int, rng: Random, thing: String = "a wheel") =
        Q(family, difficulty.coerceIn(0.0, 1.0), answer, bugs.mapNotNull { (k, v) -> v?.takeIf { it != answer }?.let { k to it } }.toMap(), task, thing, stage, rng.nextInt(1 shl 20))

    /** Something round of the learner's own, with its true spoke, when that is a handy whole number. */
    private fun round(rng: Random, world: World, spokes: IntRange = 3..20): Triple<String, Int, String> { repeat(6) { val t = world.thing(Form.CIRCLE, rng); val r = t.w.first / 2; if (r in spokes) return Triple(if (t.name == "a counter") "a game piece" else t.name, r, t.unit) }; return Triple("a wheel", spokes.random(rng), "cm") }

    fun meets(rng: Random, world: World, drawn: Boolean, near: Boolean, off: Boolean = false): Q { val (thing, r, unit) = round(rng, world); val exact = !off && rng.nextInt(if (near) 5 else 3) == 0
        // Tenths off, as a share of the spoke: under 5% is what an eye calls touching.
        val tenths = (1..r * 10).filter { val s = it / 10.0 / r; if (near) s >= 0.02 && s < 0.0499 else s >= 0.06 && s <= 0.10 }; val by = if (exact) 0.0 else tenths.random(rng) / 10.0 * if (rng.nextInt(3) == 0) 1 else -1; val d = Math.round((r + by) * 10) / 10.0
        val n = Wire.meets(d, r.toDouble()); val close = !exact && abs(by) / r < 0.05
        return q(MEETS, 0.10 + (if (drawn) 0.0 else 0.15) + if (close) 0.20 else 0.0, "$n", mapOf(Bug.NEAR to if (close) "1" else null), Task.Meets(r.toDouble(), d, unit, drawn), 2, rng, thing) }

    fun fly(rng: Random, kind: Task.Kind, back: Boolean): Q { val t = Throw(rng.nextInt(24) * 15.0, if (rng.nextBoolean()) 1 else -1); val a = t.a.roundToInt()
        fun d(v: Double) = "${norm(v).roundToInt() % 360}"
        return q(FLY, 0.10 + (if (kind == Task.Kind.BALL) 0.15 else if (kind == Task.Kind.TRAIN) 0.10 else 0.0) + if (back) 0.10 else 0.0, if (back) "$a" else d(t.dir),
            if (back) mapOf(Bug.OUT to d(t.dir), Bug.OTHER to d(t.a + 180)) else mapOf(Bug.OUT to d(t.a), Bug.OTHER to d(t.dir + 180), Bug.BEND to BENDS), Task.Fly(t, kind, back), 1, rng) }
    const val BENDS = "bends on"

    /** Nobody can stand between the rim and a [near] friend, so only a far one can be [blocked]. */
    fun wet(rng: Random, near: Boolean, marks: Int, blocked: Boolean): Q { require(!(near && blocked)); val names = listOf("Meena", "Dev", "Asha", "Ravi"); while (true) { val g = if (marks == 12) Yard.SPOTS.filter { (it.second < 1.5) == near }.random(rng) else rng.nextInt(120) * 3.0 to (if (near) 1.35 + rng.nextInt(5) * 0.05 else 1.7 + rng.nextInt(7) * 0.05)
        val f = Guest(names.random(rng), g.first, g.second, true); val way = if (rng.nextBoolean()) 1 else -1
        if (!blocked) { val y = Yard(listOf(f), listOf(way), marks); val m = y.aimed()?.get(0) ?: continue
            return q(WET, 0.30 + (if (near) 0.10 else 0.0) + if (marks > 12) 0.10 else 0.0, y.write(listOf(m)), mapOf(Bug.OUT to y.by(Bug.OUT, listOf(m)), Bug.OTHER to y.by(Bug.OTHER, listOf(m)), Bug.BEND to y.by(Bug.BEND, listOf(m))).mapValues { (_, v) -> v?.takeIf { !y.wins(it) }?.let(y::write) }, Task.Wet(y, false), 2, rng) }
        val e = Yard.SPOTS.random(rng).let { Guest(listOf("Nani", "Postman").random(rng), it.first, it.second, false) }; if (Yard.crowded(listOf(f, e))) continue; val y = Yard(listOf(f, e), listOf(way), marks); val other = Yard(listOf(f, e), listOf(-way), marks)
        val m = y.aimed()?.get(0) ?: continue; if (other.plans(1).isNotEmpty()) continue
        return q(WET, 0.45 + if (marks > 12) 0.10 else 0.0, y.write(listOf(m)), mapOf(Bug.OUT to y.by(Bug.OUT, listOf(m))?.takeIf { !y.wins(it) }?.let(y::write), Bug.OTHER to y.by(Bug.OTHER, listOf(m))?.takeIf { !y.wins(it) }?.let(y::write)), Task.Wet(y, true), 2, rng) } }

    fun square(rng: Random, part: Task.Part, bare: Boolean, world: World): Q { val m = when (part) { Task.Part.SPOKE -> (20..70).filter { it != 45 }; Task.Part.PAIR -> (60..160 step 2).filter { it != 90 }; Task.Part.CHORD -> (40..140 step 2).filter { it != 90 } }.random(rng)
        val a = when (part) { Task.Part.SPOKE -> 90 - m; Task.Part.PAIR -> 180 - m; Task.Part.CHORD -> 90 - m / 2 }
        return q(SQUARE, 0.25 + (if (part == Task.Part.PAIR) 0.15 else if (part == Task.Part.CHORD) 0.20 else 0.0) + if (bare) 0.10 else 0.0, "$a", mapOf(Bug.ANY to if (part == Task.Part.CHORD) "90" else null), Task.Square(part, m, bare), if (part == Task.Part.CHORD) 3 else 2, rng, round(rng, world).first) }

    fun pot(rng: Random, told: Boolean, drawn: Boolean): Q { while (true) { val (x, y, z) = List(3) { 4 + rng.nextInt(17) }; if (setOf(x, y, z).size < 3) continue; val t = Task.Pot(x, y, z, told, drawn); if (told && t.ca == 2 * x || abs(x - y) < 2 || abs(x - z) < 2) continue
        return q(POT, 0.35 + (if (told) 0.0 else 0.20) + if (drawn) 0.0 else 0.10, "$x", mapOf(Bug.MIDDLE to nice(t.ca / 2.0)), t, 3, rng) } }

    private val NEAT = (3..20).flatMap { r -> (r + 1..41).filter { d -> val s = d * d - r * r; val k = sqrt(s.toDouble()).roundToInt(); k * k == s }.map { r to it } }
    fun far(rng: Random, world: World, gap: Boolean, root: Boolean, askR: Boolean): Q { val (r, d) = if (!root) NEAT.random(rng) else generateSequence { val r = 3 + rng.nextInt(8); r to r + 2 + rng.nextInt(8) }.first { it !in NEAT }; return far(rng, r, d, gap, askR) }
    fun far(rng: Random, r: Int, d: Int, gap: Boolean, askR: Boolean): Q { val t = Task.Far(r, d, gap, askR, "cm"); val root = (r to d) !in NEAT
        return q(FAR, 0.45 + (if (gap) 0.10 else 0.0) + (if (root) 0.10 else 0.0) + if (askR) 0.10 else 0.0, if (askR) "$r" else Exact.root(t.square).show(), mapOf(Bug.LONG to if (askR) Exact.root(d * d + t.square).show() else Exact.root(d * d + r * r).show()), t, 3, rng, sized(rng, r)) }
    /** Something round that can really have this spoke, in centimetres. */
    private fun sized(rng: Random, r: Int) = listOf("a lid" to 3..6, "a roti" to 7..11, "a plate" to 9..15, "a drum skin" to 13..28).filter { r in it.second }.random(rng).first

    fun lean(rng: Random, wide: Boolean, far: Boolean, bare: Boolean): Q { val c = (if (wide) (190..(if (far) 250 else 300) step 10) else (30..170 step 10)).filter { it != 90 && it != 180 }.random(rng); val a = nice(c / 2.0)
        return q(LEAN, 0.50 + (if (wide) 0.10 else 0.0) + (if (far) 0.15 else 0.0) + if (bare) 0.10 else 0.0, a, mapOf(Bug.LEFT to (90 - c / 2.0).takeIf { it > 0 }?.let { nice(it) }), Task.Lean(c, far, bare), 3, rng, listOf("a lake", "a wheel", "a plate", "a drum skin").random(rng)) }

    fun proof(rng: Random, kind: Chase.Kind = Chase.Kind.entries.random(rng)): Q { val c = Chase.make(rng, kind); return q(PROOF, 0.60 + 0.08 * (kind.steps - 2), "${c.size(c.goal).roundToInt()}", mapOf(Bug.ANY to if (kind.chord) "90" else null), Task.Proof(c), 4, rng) }

    private class Recipe(val at: Double, val family: String, val make: (Random, World) -> Q)
    private val BOOK: List<Recipe> = listOf(
        Recipe(0.10, MEETS) { r, w -> meets(r, w, true, false) }, Recipe(0.25, MEETS) { r, w -> meets(r, w, false, false) }, Recipe(0.30, MEETS) { r, w -> meets(r, w, true, true, true) }, Recipe(0.45, MEETS) { r, w -> meets(r, w, false, true, true) },
        Recipe(0.10, FLY) { r, _ -> fly(r, Task.Kind.DROP, false) }, Recipe(0.20, FLY) { r, _ -> fly(r, Task.Kind.TRAIN, false) }, Recipe(0.25, FLY) { r, _ -> fly(r, Task.Kind.BALL, false) }, Recipe(0.20, FLY) { r, _ -> fly(r, Task.Kind.DROP, true) }, Recipe(0.35, FLY) { r, _ -> fly(r, Task.Kind.BALL, true) }, Recipe(0.30, FLY) { r, _ -> fly(r, Task.Kind.TRAIN, true) },
        Recipe(0.30, WET) { r, _ -> wet(r, false, 12, false) }, Recipe(0.40, WET) { r, _ -> wet(r, true, 12, false) }, Recipe(0.40, WET) { r, _ -> wet(r, false, 72, false) }, Recipe(0.50, WET) { r, _ -> wet(r, true, 72, false) }, Recipe(0.45, WET) { r, _ -> wet(r, false, 12, true) }, Recipe(0.55, WET) { r, _ -> wet(r, false, 72, true) },
        Recipe(0.25, SQUARE) { r, w -> square(r, Task.Part.SPOKE, false, w) }, Recipe(0.40, SQUARE) { r, w -> square(r, Task.Part.PAIR, false, w) }, Recipe(0.45, SQUARE) { r, w -> square(r, Task.Part.CHORD, false, w) }, Recipe(0.55, SQUARE) { r, w -> square(r, Task.Part.CHORD, true, w) },
        Recipe(0.35, POT) { r, _ -> pot(r, true, true) }, Recipe(0.55, POT) { r, _ -> pot(r, false, true) }, Recipe(0.65, POT) { r, _ -> pot(r, false, false) },
        Recipe(0.45, FAR) { r, w -> far(r, w, false, false, false) }, Recipe(0.55, FAR) { r, w -> far(r, w, r.nextBoolean(), false, false).let { q -> if ((q.task as Task.Far).gap) q else far(r, w, false, false, true) } }, Recipe(0.65, FAR) { r, w -> far(r, w, true, true, false) },
        Recipe(0.50, LEAN) { r, _ -> lean(r, false, false, false) }, Recipe(0.60, LEAN) { r, _ -> lean(r, true, false, false) }, Recipe(0.65, LEAN) { r, _ -> lean(r, false, true, false) }, Recipe(0.75, LEAN) { r, _ -> lean(r, true, true, false) }, Recipe(0.85, LEAN) { r, _ -> lean(r, true, true, true) }) +
        Chase.Kind.entries.map { k -> Recipe(0.60 + 0.08 * (k.steps - 2), PROOF) { r, _ -> proof(r, k) } }
    /** A problem near this difficulty, from any family that has one there. */
    fun near(rng: Random, want: Double, world: World): Q { val w = want.coerceIn(0.1, 0.85); val ws = BOOK.map { x -> exp(-((x.at - w) / 0.07).let { it * it }) / BOOK.count { it.family == x.family && abs(it.at - x.at) < 0.03 } }; var at = rng.nextDouble() * ws.sum(); for (i in BOOK.indices) { at -= ws[i]; if (at <= 0) return BOOK[i].make(rng, world) }; return BOOK.minBy { abs(it.at - w) }.make(rng, world) }
    fun of(rng: Random, family: String, world: World): Q = BOOK.filter { it.family == family }.random(rng).make(rng, world)
    /** A question in which this wrong rule would show itself. */
    fun forBug(rng: Random, bug: String, world: World): Q { while (true) { val q = when (bug) { Bug.OUT, Bug.BEND -> fly(rng, if (rng.nextBoolean()) Task.Kind.BALL else Task.Kind.DROP, false); Bug.OTHER -> wet(rng, false, 12, false); Bug.NEAR -> meets(rng, world, false, true, true); Bug.ANY -> square(rng, Task.Part.CHORD, false, world); Bug.LONG -> far(rng, world, false, false, false); Bug.MIDDLE -> pot(rng, true, true); else -> lean(rng, false, false, false) }; if (bug in q.bugAnswers) return q } }
}

/** A figure to chase corners through: what is given, what is asked, and which corners may be worked out on the way. Any true corner counts, whichever way it was found. */
internal class Chase(val kind: Kind, val x: Int, val turn: Double) {
    /** [steps]: what the shortest way takes, as the reasoner counts (see LogicTest). */
    enum class Kind(val steps: Int, val chord: Boolean) { PAIR_CHORD(5, true), ARC_SPOKE(3, true), PAIR_FAR(3, false), FAR_PAIR(3, false), LINE_BACK(5, false) }
    private val half get() = x / 2.0
    val figure: Figure = when (kind) {
        Kind.PAIR_CHORD -> pair(180.0 - x, false).join("PA", "PB", "OA", "OB", "AB")
        Kind.PAIR_FAR -> pair(180.0 - x, true).join("PA", "PB", "OA", "OB", "AB", "AC", "BC")
        Kind.FAR_PAIR -> pair(2.0 * x, true).join("PA", "PB", "OA", "OB", "AB", "AC", "BC")
        Kind.ARC_SPOKE -> Figure().free("O", 0, 0).free("A", P.polar(3.0, turn)).free("B", P.polar(3.0, turn + 2 * x)).free("C", P.polar(3.0, turn + 2 * x + (360 - 2 * x) * 0.56)).free("T", P.polar(3.0, turn) + P.polar(3.4, turn + 90)).join("AT", "OA", "OB", "AB", "AC", "BC")
        // P, D, O and E in one row, and A where the line from P touches.
        Kind.LINE_BACK -> { val d = 3 / sin(x * PI / 180); Figure().free("O", 0, 0).free("P", P.polar(d, turn)).free("E", P.polar(3.0, turn + 180)).free("A", P.polar(3.0, turn + 90 - x)).join("PA", "OA", "AE", "PO", "OE") } }
    /** O, A, B on the ring [m] degrees apart, P where the touching lines meet, and C on the long side if wanted. */
    private fun pair(m: Double, far: Boolean): Figure { val d = 3 / kotlin.math.cos(m / 2 * PI / 180); var f = Figure().free("O", 0, 0).free("P", P.polar(d, turn)).free("A", P.polar(3.0, turn + m / 2)).free("B", P.polar(3.0, turn - m / 2)); if (far) f = f.free("C", P.polar(3.0, turn + 180 + 24)); return f }
    val given: List<Fact> = facts(when (kind) { Kind.PAIR_CHORD -> listOf("PA touches O", "PB touches O", "O: A B", "∠APB = $x"); Kind.PAIR_FAR -> listOf("PA touches O", "PB touches O", "O: A B C", "∠APB = $x"); Kind.FAR_PAIR -> listOf("PA touches O", "PB touches O", "O: A B C", "∠ACB = $x")
        Kind.ARC_SPOKE -> listOf("TA touches O", "O: A B C", "∠ACB = $x"); Kind.LINE_BACK -> listOf("PA touches O", "O: A E", "P-O-E", "∠APO = $x") })
    private fun facts(all: List<String>) = all.map { requireNotNull(Fact.read(it)) { it } }
    /** The corner that is given and the one that is asked. */
    val told: String = when (kind) { Kind.PAIR_CHORD, Kind.PAIR_FAR -> "APB"; Kind.FAR_PAIR, Kind.ARC_SPOKE -> "ACB"; Kind.LINE_BACK -> "APO" }
    val goal: String = when (kind) { Kind.PAIR_CHORD, Kind.ARC_SPOKE -> "OAB"; Kind.PAIR_FAR -> "ACB"; Kind.FAR_PAIR -> "APB"; Kind.LINE_BACK -> "OEA" }
    /** Corners that may be written in on the way. */
    val open: List<String> = when (kind) { Kind.PAIR_CHORD -> listOf("OAP", "OBP", "PAB", "AOB"); Kind.PAIR_FAR -> listOf("OAP", "OBP", "PAB", "AOB"); Kind.FAR_PAIR -> listOf("OAP", "OBP", "PAB", "AOB"); Kind.ARC_SPOKE -> listOf("OAT", "TAB", "AOB"); Kind.LINE_BACK -> listOf("OAP", "AOP", "AOE") }
    fun size(corner: String) = org.navgurukul.geometry.core.geo.angle(figure["${corner[0]}"], figure["${corner[1]}"], figure["${corner[2]}"])
    fun claim(corner: String, deg: Int) = AngleIs(corner, deg)
    /** What the reasoner says of a corner somebody wrote in: true and to be shown, or not. Slow: keep it off the main thread. */
    fun holds(corner: String, deg: Int): Boolean = abs(size(corner) - deg) < 1e-6 && reasoner.follows(claim(corner, deg))
    val reasoner by lazy { Reasoner(given, figure) }
    val ask get() = when (kind) { Kind.PAIR_CHORD -> "PA and PB are 'tangents'. How big is ∠OAB?"; Kind.PAIR_FAR -> "PA and PB are 'tangents'. How big is ∠ACB?"; Kind.FAR_PAIR -> "PA and PB are 'tangents'. How big is ∠APB?"; Kind.ARC_SPOKE -> "AT is a 'tangent'. How big is ∠OAB?"; Kind.LINE_BACK -> "PA is a 'tangent'. How big is ∠OEA?" }
    val hints get() = when (kind) { Kind.PAIR_CHORD -> listOf("Which corners are 'square'?", "PA = PB. So which two corners are equal?"); Kind.PAIR_FAR, Kind.FAR_PAIR -> listOf("Which corners are 'square'?", "The corner at O looks at the same piece of rim as the one at C, but from the 'middle'."); Kind.ARC_SPOKE -> listOf("Is there a 'square' corner?", "The corner at C and the lean at A look at the same piece of rim."); Kind.LINE_BACK -> listOf("Is there a 'square' corner?", "OA and OE are both 'spokes'.") }
    val sum get() = when (kind) { Kind.PAIR_CHORD -> "90° − (180° − $x°) ÷ 2 = ${nice(half)}°"; Kind.PAIR_FAR -> "(180° − $x°) ÷ 2 = ${nice(90 - half)}°"; Kind.FAR_PAIR -> "180° − 2 × $x° = ${180 - 2 * x}°"; Kind.ARC_SPOKE -> "90° − $x° = ${90 - x}°"; Kind.LINE_BACK -> "(90° − $x°) ÷ 2 = ${nice((90 - x) / 2.0)}°" }
    val why get() = when (kind) { Kind.PAIR_CHORD -> "PA = PB, so ∠PAB is ${nice(90 - half)}°. The spoke is q'square' to PA: take that from 90°."; Kind.PAIR_FAR -> "Two q'square' corners leave ${180 - x}° for O. The rim gets half of that."; Kind.FAR_PAIR -> "O gets twice ∠ACB, ${2 * x}°. With two q'square' corners, that leaves ∠APB."
        Kind.ARC_SPOKE -> "∠TAB looks at the same piece of rim as C: $x°. The spoke is q'square' to AT."; Kind.LINE_BACK -> "∠OAP is q'square', so ∠AOP is ${90 - x}°. The rim at E gets half of that." }
    companion object { fun make(rng: Random, kind: Kind): Chase { val x = when (kind) { Kind.PAIR_CHORD -> (30..80 step 2).toList(); Kind.PAIR_FAR -> (30..80 step 2).toList(); Kind.FAR_PAIR -> (50..75).toList(); Kind.ARC_SPOKE -> (30..75).filter { it != 45 }; Kind.LINE_BACK -> (20..50 step 2).toList() }.random(rng); return Chase(kind, x, 0.0) } }
}
