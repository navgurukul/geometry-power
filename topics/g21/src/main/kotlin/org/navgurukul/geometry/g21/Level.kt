package org.navgurukul.geometry.g21

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage

// No soil in, none out. Bet how high level ground will be, dig there, and see the cut earth turn over into the hollow.

/** The sky above the scene and the rock below it run on behind the words and the buttons. */
private val SKY = androidx.compose.ui.graphics.Brush.verticalGradient(0f to Land.HIGH, 0.5f to Land.HIGH, 0.501f to Land.ROCK, 1f to androidx.compose.ui.graphics.Color(0xFF35200F))
internal val HILLSIDE = SKY

/** A question about a hill, for the app's ear. */
internal fun levelOf(h: Hill): Q { val t = num(h.mean); return Q(Make.LEVEL, 0.18 + if (h.mean % 1.0 != 0.0) 0.07 else 0.0, t, levelBugs(h), Task.Level(h, Task.What.LEVEL), "", "m", emptyList(), 2) }
/** The two sheets of depth 3. */
private val LEANS = listOf(Lying(8.0, 8.0, 6.0, 4.5), Lying(4.0, 11.0, 6.0, -3.0))
private fun corners(h: Hill) = listOf(P(0.0, 0.0), P(h.w, 0.0), P(h.w, h.b), P(0.0, h.a))

@Composable
internal fun LevelWay(stage: Stage) { var at by remember { mutableIntStateOf(0) }; val left = remember { stage.rng.nextBoolean() }; val last = remember { Make.of(Make.LEVEL, stage.rng, stage.world) }
    when (stage.depth) {
        1 -> when (at) { 0 -> Digging(stage, listOf(3 to 7, 1 to 9, 0 to 10), left) { at = 1 }; else -> AskView(stage, last) { stage.done(Keep.hill(3, 7, 10)) } }
        2 -> when (at) { 0 -> Digging(stage, listOf(2 to 6, 0 to 8), left) { at = 1 }; 1 -> Straighten(stage, listOf(Lying(11.0, 5.0, 6.0, 2.0), Lying(12.0, 0.0, 6.0, 5.0)), lift = true) { at = 2 }; else -> AskView(stage, last) { stage.done(Keep.hill(2, 6, 10)) } }
        else -> when (at) { 0 -> FarWall(stage) { at = 1 }; 1 -> Straighten(stage, LEANS, lift = true, first = true, letters = true) { at = 2 }; else -> AskView(stage, last) { stage.done(Keep.straight(LEANS[1])) } } } }

/** Hills one after another, each steeper than the last, all of one width: bet, dig, see. */
@Composable
internal fun Digging(stage: Stage, hills: List<Pair<Int, Int>>, left: Boolean, asks: Boolean = true, onDone: () -> Unit) {
    fun at(i: Int) = hills[i].let { (a, b) -> if (left) b.toDouble() to a.toDouble() else a.toDouble() to b.toDouble() }
    val s = remember { Slope(at(0).first, at(0).second, 10.0) }; var i by remember { mutableIntStateOf(0) }; var step by remember { mutableStateOf("bet") }; var chalk by remember { mutableStateOf(s.low) }; var moved by remember { mutableStateOf(false) }; var tries by remember { mutableIntStateOf(0) }; var pick by remember { mutableStateOf("") }; val sounds = LocalSounds.current
    LaunchedEffect(i, step) { if (step == "bet") stage.asked() }
    val goal = if (step == "pull") at(i) else null; val more = s.hill.left(s.level); val one = hills[i].first == 0
    fun bet() { val q = levelOf(s.hill); val near = stage.estimated(Sense.LENGTH, chalk, s.hill.mean); stage.answered(q, num(chalk), correct = near, guess = 0.3, stage = 2, turned = 0.0, look = lookAt(corners(s.hill))); s.level = chalk; step = "dig"; tries = 0; s.dig(); sounds.pop() }
    val fit = step == "dig" && s.done && s.fits
    val say = when (step) {
        "bet" -> if (i == 0) "Make this ground 'level': no soil in or out. How 'high' will it be?" else if (one) "Only the ${nice(s.high)} m wall is left. How 'high' will level ground be now?" else "Much steeper, and just as wide. How 'high' will level ground be now?"
        "pull" -> if (one) "Steeper still. Pull the walls to the marks: one goes down to 'nothing'." else "Now a steeper hill. Pull both 'walls' to the red marks."
        "dig" -> if (fit) (if (i == 0) "It fits: what was 'cut' has 'filled' the hollow. All of it is '${nice(s.level)} m' high." else if (one) "Still '${nice(s.level)} m', and that is 'half' of ${nice(s.high)}." else "Still '${nice(s.level)} m'! The slope got longer, and nothing else changed.") else if (!s.done) "The cut soil swings round the spade…" else if (more > 0) "At ${nice(s.level)} m, '${nice(more)} m²' is 'left over'. Slide the spade and dig again." else "At ${nice(s.level)} m, '${nice(-more)} m²' lies 'bare'. Slide the spade and dig again."
        else -> if (pick == "slope") "Right. Only the 'walls' and the 'width' counted, and never the slope." else if (pick == "walls") "Their middle gave the 'level' every time. Which one did we never use?" else if (pick == "wide") "'10 wide' gave how much it covers. Which one did we never use?" else "Which number did you 'never' need?" }
    Place(say, SKY, high = 130, pad = { when (step) {
        "bet" -> { Reach { Pick("Down ½", enabled = chalk > s.low) { chalk -= 0.5; moved = true }; Pick("Up ½", enabled = chalk < s.high) { chalk += 0.5; moved = true } }; Go("Dig here", moved) { bet() } }
        "pull" -> Walls(s, 10.0) { if (goal != null && s.a == goal.first && s.b == goal.second) { step = "bet"; chalk = s.low; moved = false } }
        "dig" -> if (fit) { Reach { Sum("${nice(s.hill.cut(s.level))} cut = ${nice(s.hill.hollow(s.level))} 'filled'"); Sum("10 × ${nice(s.level)} = '${nice(s.hill.holds)} m²'") }; Go("Go on") { s.undig(); if (i + 1 < hills.size) { i++; step = "pull" } else step = "which" } }
            else { Reach { Pick("Down ½", enabled = !s.digging && s.level > s.low) { s.undig(); s.level = s.keep(s.level - 0.5) }; Pick("Up ½", enabled = !s.digging && s.level < s.high) { s.undig(); s.level = s.keep(s.level + 0.5) }; Go("Dig", !s.digging && !s.done) { s.dig(); sounds.pop() } } }
        else -> { Sum(hills.joinToString("  =  ") { (a, b) -> "($a + $b) ÷ 2" } + "  =  '${nice(s.hill.mean)} m'", size = if (hills.size > 2) 14 else 17)
            if (pick == "slope") Go("Go on", onClick = onDone) else Reach { Pick("The slope", on = pick == "slope") { pick = "slope"; sounds.good() }; Pick("The walls", on = pick == "walls") { pick = "walls"; sounds.thud() }; Pick("The width", on = pick == "wide") { pick = "wide"; sounds.thud() } } } } }) {
        HillScene(stage.still, s, when (step) { "bet" -> Task1.CHALK; "pull" -> Task1.WALLS; "dig" -> if (fit) Task1.REST else Task1.SPADE; else -> Task1.REST }, "$step$i$fit", chalk = chalk, onChalk = { chalk = it; moved = true }, goal = goal, spade = step == "dig",
            onWalls = { if (goal != null && s.a == goal.first && s.b == goal.second) { step = "bet"; chalk = s.low; moved = false } }, onDug = { tries++ }) } }

/** The walls in whole metres, for those who would rather tap. */
@Composable
private fun Walls(s: Slope, tall: Double, onSet: () -> Unit) { fun go(left: Boolean, by: Int) { if (left) s.a = (s.a + by).coerceIn(0.0, tall) else s.b = (s.b + by).coerceIn(0.0, tall); onSet() }
    for (left in listOf(true, false)) { val n = if (left) "Left" else "Right"; val at = if (left) s.a else s.b; Reach { Pick("−1", says = "$n wall 1 metre lower", enabled = at > 0) { go(left, -1) }; Sum("$n wall '${nice(at)} m'", size = 16); Pick("+1", says = "$n wall 1 metre higher", enabled = at < tall) { go(left, 1) } } } }

/** The other way about: the level is known and one wall is not. */
@Composable
private fun FarWall(stage: Stage, onDone: () -> Unit) { val s = remember { Slope(2.0, 5.0, 10.0, 5.0) }; val hill = Hill(2.0, 8.0, 10.0); var tried by remember { mutableIntStateOf(0) }; var moved by remember { mutableStateOf(false) }; var told by remember { mutableStateOf(false) }; val sounds = LocalSounds.current
    LaunchedEffect(Unit) { stage.asked() }; val fit = s.done && s.b == 8.0
    fun dig() { if (!told) { told = true; val t = "8"; stage.answered(Q(Make.LEVEL, 0.43, t, mapOf(Bug.HALF to "3"), Task.Level(hill, Task.What.WALL), "", "m", emptyList(), 3), num(s.b), guess = 0.15, stage = 3, turned = 0.0, look = lookAt(corners(hill))) }; s.level = 5.0; s.dig(); sounds.pop(); tried++ }
    val more = s.hill.left(5.0)
    val say = when { fit -> "It fits at '8 m': as far 'above' the level as the other wall is below it."; s.done -> if (more < 0) "'${nice(-more)} m²' lies 'bare'. The far wall must have been 'higher'." else "'${nice(more)} m²' is 'left over'. The far wall must have been 'lower'."; s.digging -> "The cut soil swings round the spade…"; else -> "Dug level, this ground came to '5 m'. How 'high' was the wall on the right?" }
    Place(say, SKY, high = 130, pad = { if (fit) { Reach { Sum("(2 + 8) ÷ 2 = '5 m' high"); Sum("10 × 5 = '50 m²'") }; Go("Go on", onClick = onDone) } else { Reach { Pick("Lower", enabled = !s.digging && s.b > 5) { s.undig(); s.b -= 1; moved = true }; Pick("Higher", enabled = !s.digging && s.b < 10) { s.undig(); s.b += 1; moved = true } }; Go("Dig at 5 m", moved && !s.digging && !s.done) { dig() } } }) {
        // The level is known: its line is drawn from the start, and the wall is pulled to suit it.
        HillScene(stage.still, s, if (fit) Task1.REST else Task1.FAR, fit, onWalls = { if (s.b < 5) s.b = 5.0; s.undig(); moved = true }, spade = s.digging || s.done, slopeTold = false, known = 5.0) } }

/** `one-wall`: the box as high as the tall wall, and the soil it would need from outside. */
@Composable
internal fun TallBox(stage: Stage, onDone: () -> Unit) { val s = remember { Slope(4.0, 10.0, 6.0, 10.0) }; var step by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current; val fit = step == 1 && s.done && s.fits; val more = s.hill.left(s.level)
    LaunchedEffect(Unit) { s.dig() }
    val say = when { step == 0 -> "A box 10 m high holds 60. But '18 m²' of it lies 'bare'."; fit -> "At '7 m' its own soil fits. That is half-way between 4 and 10, so '42 m²'."; s.done && more > 0 -> "Now '${nice(more)} m²' is 'left over'. Slide the spade a little higher."; s.done -> "At ${nice(s.level)} m, '${nice(-more)} m²' still lies 'bare'. Slide the spade lower."; else -> "Slide the spade until the 'cut' soil just fills the hollow." }
    Place(say, SKY, high = 130, pad = { if (step == 0) Go("Bring it down") { step = 1; s.undig(); s.level = 9.0 } else if (fit) { Reach { Sum("(4 + 10) ÷ 2 = '7 m' high"); Sum("6 × 7 = '42 m²'") }; Go("Go on", onClick = onDone) }
        else Reach { Pick("Down ½", enabled = !s.digging && s.level > s.low) { s.undig(); s.level = s.keep(s.level - 0.5) }; Pick("Up ½", enabled = !s.digging && s.level < s.high) { s.undig(); s.level = s.keep(s.level + 0.5) }; Go("Dig", !s.digging && !s.done) { s.dig(); sounds.pop() } } }) {
        HillScene(stage.still, s, if (step == 0 || fit) Task1.REST else Task1.SPADE, "$step$fit", spade = true) } }

/** What goes into the Rule Book. Every example is one that the learner has just had on the screen. */
internal object Keep {
    private const val WORDS = "Cut a leaning side at its 'middle', turn the corner, and you have a straight box."
    fun hill(h: Hill) = Keepsake("$WORDS Its height is half-way between the two walls.", "(a + b) ÷ 2 × width", "Walls of ${nice(h.a)} m and ${nice(h.b)} m, ${nice(h.w)} m apart: level at ${nice(h.mean)} m, ${nice(h.holds)} m²")
    fun hill(a: Int, b: Int, w: Int) = hill(Hill(a.toDouble(), b.toDouble(), w.toDouble()))
    /** A sheet whose leaning sides were cut and turned. */
    fun straight(l: Lying) = Keepsake("$WORDS Leave the leaning side out.", "(a + b) ÷ 2 × h", "Sides ${nice(l.b)} and ${nice(l.c)}, ${nice(l.h)} apart: ${nice((l.b + l.c) / 2)} × ${nice(l.h)} = ${nice(l.holds)}")
    /** A stack of cards, [b] wide and [h] tall, that was pushed over. */
    fun stack(b: Double, h: Double) = Keepsake("Push a stack over and it covers the 'same'. 'Height' is always square-on to the base.", "b × h", "${nice(b)} wide and ${nice(h)} tall covers ${nice(b * h)}, however far it leans")
    val frame = Keepsake("The same sides can cover less. It is the 'height' that counts, not the leaning side.", "b × h", "Sides 8 and 10, but only 8 tall: 64, not 80")
    private const val TWO = "Two of the same triangle cover as much as one straight 'box'. So a triangle is 'half' of it."
    fun flag(b: Double, h: Double) = Keepsake(TWO, "b × h ÷ 2", "A flag ${nice(b)} wide and ${nice(h)} long: ${nice(b * h / 2)} cm², half of ${nice(b * h)}")
    fun tips(b: Double, h: Double) = Keepsake("Slide the tip along a line level with the base. The triangle covers the 'same'.", "b × h ÷ 2", "Base ${nice(b)}, tip ${nice(h)} away: ${nice(b * h / 2)}, wherever the tip is")
    val door = Keepsake("The 'height' of a triangle depends on the side it stands on. It runs square-on, even outside.", "b₁ × h₁ = b₂ × h₂", "70 × 120 = 150 × 56 = 200 × 42")
    val cuts = Keepsake("However you 'cut' a shape, its pieces add up to the same. Choose the cut that is easy.", "(a + b) × h ÷ 2", "Parallel sides 4 and 10, height 6: 42, three ways")
    /** What each repair showed. */
    fun of(bug: String) = when (bug) {
        Bug.SLANT -> Keepsake("The same sides can cover less, even nothing. It is the 'height' that counts, not the leaning side.", "b × h", "Sides 8 and 10: upright it covers 80, pushed flat it covers 0")
        Bug.HALF -> Keepsake("Turn in the spare corners of its 'box', and they just cover the triangle. So it is 'half' of the box.", "b × h ÷ 2", "10 wide and 8 tall: 40, half of 80")
        Bug.WALL -> Keepsake("With two parallel sides, use the width 'half-way' between them.", "(a + b) ÷ 2 × h", "Sides 4 and 10, 6 apart: 7 × 6 = 42")
        Bug.EDGES -> Keepsake("The edges tell how far it is 'round'. How much it covers comes from base and 'height'.", "b × h ÷ 2", "Base 8, height 6: it covers 24, however long the string round it")
        Bug.FOOT -> Keepsake("Use the 'base' of the shape itself, not the ground under its tip.", "b × h ÷ 2", "Base 11, tip 12 up and 5 outside: 11 × 12 ÷ 2 = 66")
        Bug.MIDDLE -> Keepsake("The 'height' runs from the tip 'square-on' to the base. A line that leans is always longer.", "b × h ÷ 2", "On its 70 cm edge the slab is 120 cm high. The stick to the middle is 173 cm.")
        Bug.LONGER -> Keepsake("A longer 'edge' does not mean that a shape covers more. Look at its base and its 'height'.", "b × h", "12 cards, 8 wide and 9 tall in all: still 12 cards when the edge has grown to 12")
        else -> Keepsake("A piece that was cut out is 'taken away', never added.", "whole − hole", "100 with 12 cut out leaves 88") }
    /** What one question showed, with its own numbers. */
    fun ask(q: Q): Keepsake { val sum = sumOf(q).replace("'", ""); return when (val t = q.task) {
        is Task.Height -> Keepsake("The 'height' runs from the tip 'square-on' to the side it stands on" + (if (overhang(t.b, t.foot) > 0) ", even outside the shape." else ". It is the shortest way there."))
        is Task.Push -> Keepsake("Slide a leaning shape 'upright': it covers the same. Leave its leaning side out.", "b × h", sum)
        is Task.Tri -> Keepsake(TWO, "b × h ÷ 2", sum)
        is Task.Level -> hill(t.hill)
        is Task.Pair -> Keepsake("Stand shapes 'upright' to compare them. What counts is how 'wide' and how 'tall', not how far they lean.", if (t.a.c == 0.0 && t.b.c == 0.0) "b × h ÷ 2" else if (t.a.c > 0 && t.b.c > 0) "b × h" else "", "A: ${pairSum(t.a)} = ${nice(t.a.holds)}. B: ${pairSum(t.b)} = ${nice(t.b.holds)}.")
        is Task.Back -> if (t.second != null) Keepsake("Turn a shape onto another side: it covers the 'same'. So a longer side means less 'height'.", "b₁ × h₁ = b₂ × h₂", "${nice(t.b)} × ${nice(t.h)} = ${nice(t.second.s)} × ${nice(q.answer.toDouble())}")
            else if (t.ps.size == 3) Keepsake("Double what a triangle covers and divide by its 'base': that gives its 'height'.", "h = 2 × A ÷ b", sum) else Keepsake("Divide what a box covers by its 'base', leaning or not: that gives its 'height'.", "h = A ÷ b", sum)
        is Task.Mixed -> if (t.hole != null) Keepsake("Work out each piece. One that was cut out is 'taken away', never added.", "whole − hole", sum) else Keepsake("'Cut' a shape into pieces you can work out, and add them up.", "", sum)
        is Task.Tie -> shade(t.yard) } }
    /** One cloth of the yard that was tied. */
    fun shade(y: Yard) = Keepsake("Shade is half of the string × how far 'out', measured square-on.", "b × h ÷ 2", y.stalls.firstOrNull { it.tips == 1 }?.let { "${it.name}: hooks ${tenth(it.wide)} m apart, pole ${tenth(it.out)} m out, ${nice(it.wants)} m² of shade" } ?: "")
}
