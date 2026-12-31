package org.navgurukul.geometry.g34

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.core.learn.Approach
import org.navgurukul.geometry.core.learn.TopicInfo
import org.navgurukul.geometry.core.learn.Trait
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.Topic
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** Straight up, a solid holds floor × height. Drawn to a point it holds a third of that, because space has three directions and each gets an equal share. */
object G34 : Topic {
    override val info = TopicInfo("g34", "How much fits inside", "Solids", listOf("g21", "g26", "g32"),
        listOf(Approach("one-bead", "One bead, six rooms", setOf(Trait.HANDS, Trait.DISCOVER, Trait.PREDICT), 5, 1..4),
            Approach("tilt-pour", "Tip it in", setOf(Trait.PREDICT, Trait.SEE, Trait.HANDS), 4, 1..2),
            Approach("pull-up", "Draw a floor, pull it up", setOf(Trait.MAKE, Trait.HANDS, Trait.SEE), 4, 1..2),
            Approach("one-sheet", "Tall roll or wide roll?", setOf(Trait.COMPARE, Trait.PREDICT), 4, 1..3),
            Approach("cloth-or-air", "Cloth or air?", setOf(Trait.GUIDED, Trait.STORY, Trait.COMPARE), 4, 2..3),
            Approach("what-is-a-ball", "What is a ball worth?", setOf(Trait.EXPLAIN, Trait.SEE, Trait.DISCOVER), 5, 3..4)),
        Bug.ALL, prove = 3)
    override val hook = "A paper cone is as wide and as tall as a can. How many conefuls of rice fill the can?"
    override val words = "volume, surface area, cylinder, cone, sphere, hemisphere, pyramid, prism, cuboid, capacity, litres, slant height, curved surface, ghanfal, aytan"
    override val can = "You can find how much any box, can, tent, cone or ball holds, and say why a point means a third."

    @Composable override fun Poster(modifier: Modifier) = Living(modifier)
    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "one-bead" -> BeadWay(stage); "tilt-pour" -> TiltWay(stage); "pull-up" -> PullWay(stage); "one-sheet" -> RollWay(stage); "cloth-or-air" -> TentWay(stage); else -> BallWay(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = Mend(stage, bug)
    @Composable override fun Play(stage: Stage) = TowerGame(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty, world)
    @Composable override fun Ask(stage: Stage, problem: Problem) = AskScreen(stage, problem as Q)
    @Composable override fun Prove(stage: Stage) = ProveScreen(stage)
}

/** The lamp on its bench: the bead wanders, the rooms trade with each other, and no colour ever wins. */
@Composable private fun Living(modifier: Modifier) { val still = LocalStill.current; val awake = rememberAwake(); val time = rememberFrames(on = !still, awake = awake); val pen = remember { Pen() }
    BoxWithConstraints(modifier.clearAndSetSemantics {}) { val box = constraints.box(); val size = V3(6.0, 6.0, 6.0); val see = remember(box) { val c = corners(6.0, 6.0, 6.0); val m = min(box.width, box.height) * 0.10f; fitted(c, Rect(m, m, box.width - m, box.height - m), 32.0, 24.0) }; val ground = remember(box) { Brush.verticalGradient(listOf(Air.BENCH.high, Air.BENCH.low)) }; val glow = remember(box) { Brush.radialGradient(listOf(androidx.compose.ui.graphics.Color(0x66FFB65C), androidx.compose.ui.graphics.Color(0x00FFB65C)), Offset(box.width / 2, box.height / 2), box.maxDimension * 0.6f) }
        Canvas(Modifier.matchParentSize()) { val t = time.value * 0.35f; drawRect(ground); drawRect(glow); val bead = V3(3 + 1.9 * sin(t + 0.6), 3 + 1.7 * cos(t * 0.8), 3 + 1.6 * sin(t * 1.3 + 1.0)); rooms(see, size, bead, pen, 3); ball(see.at(bead), min(box.width, box.height) * 0.035f + 2.dp.toPx(), Glass.BRASS) } } }

/** What goes into the Rule Book. The example is always something that was just on screen. */
internal object Keep { private const val RULE = "Straight up: floor × height. To a point: a third of that."
    fun bead(depth: Int, c: Cage, goal: Int) = when (depth) { 1 -> Keepsake("A tent holds a third of its box. Space has three directions, and each gets an equal share.", "V = Fh/3", "My bead at the lid: 36 × 6 ÷ 3 = 72 of 216 ml.")
        2 -> Keepsake("Push the tip of a tent sideways: its cards only slide, so it still holds a third of its box.", "V = Fh/3", "I made a box ${c.w} × ${c.d} × ${c.h} whose tent holds $goal ml.")
        3 -> Keepsake("Flat things have two directions, so a triangle is half of its box. Space has three, so a tent is a third.", "A = bh/2, V = Fh/3", "I pulled the bead about, and each colour kept its share: a half, then a third.")
        else -> Keepsake("When the bead moves, one room gains just what the room across from it loses. So each direction keeps a third.", "V = Fh/3", "I looked for a spot where red is not a third. There is none.") }
    fun tilt(deep: Boolean) = Keepsake("A cone holds a third of its can, and half a ball two thirds, when all are as wide and as tall.", "cone : half ball : can = 1 : 2 : 3", if (deep) "One coneful stood a third of the way up the can, one bowlful two thirds." else "I tipped 3 conefuls into the can, and 2 into the bowl.")
    fun pull(own: Boolean, floor: Int, h: Int) = Keepsake("$RULE Any floor will do.", "V = Fh, V = Fh/3", "${if (own) "The floor I drew" else "My floor"}: $floor × $h = ${floor * h} ml, and a third of it after the pinch.")
    fun roll(depth: Int) = Keepsake("One sheet, two rolls: the wide one holds more. The way round counts twice, the height once.", "V = πr²h", when (depth) { 1 -> "20 × 30 cm: 955 ml rolled tall, 1,432 ml rolled wide."; 2 -> "From 600 cm² of tin, 40 cm round holds twice as much as 20 cm round."; else -> "From 600 cm² of tin, 60 cm round holds three times as much as 20 cm round." })
    fun tent(slips: Int, crossed: Boolean) = Keepsake("What covers it lies along the slope. What fills it stands upright.", "tent: 4 × 6 × 5 ÷ 2 = 60 m², 36 × 4 ÷ 3 = 48 m³", if (slips == 0) "I put every length in its right place." else if (crossed) "I saw what happens when a slope and an upright change places." else "I found the right line for each of five jobs.")
    fun ball(deep: Boolean, cuts: Int) = Keepsake("Half a ball holds as much as its can less a cone: two thirds. A ball holds a third of its skin × its reach.", "V = 4πr³/3, skin = 4πr²", if (deep) "The cuts matched at every height: √(25 − z²) squared is 25 − z²." else "I cut both solids at $cuts heights, and the cuts were the same size each time.")
    fun clock(wins: Int, need: Int, hung: Boolean = false) = Keepsake("$RULE So a pointed pot must be three times as tall to hold as much.", "3 × 3 × 4 = 3 × 3 × 12 ÷ 3", if (hung) "I hung a clock that rings in just one way." else if (wins == 0) "I poured $need down the clock and saw where it stopped." else if (wins == 1) "I rang the noon bell once." else "I rang $wins noon bells.")
    fun prove(b: Tipped, s: Snug) = Keepsake("A corner cut off a box is a tent on half its floor: one sixth of the box. A ball fills two thirds of its tin.", "V = lwh/6", "A box ${b.a} × ${b.b} × ${b.c}, tipped, kept ${b.left.show()} ml.")
    fun mend(bug: String) = when (bug) {
        Bug.HALF -> Keepsake("A tent is a third of its box, not half: three of them close it.", "V = Fh/3", "I put three tents into one box, 6 × 6 × 4.")
        Bug.NO -> Keepsake("Floor × height is the whole box. A tent leaves two thirds of it empty.", "144 − 96 = 48", "I poured 96 round a tent in its box of 144.")
        Bug.SLANT -> Keepsake("The slope leans, and may be any length. What is inside depends on the upright height.", "V = Fh/3", "I pushed the tip of a tent aside: the slopes changed, and 48 stayed.")
        Bug.SKIN -> Keepsake("Skin counts squares, filling counts cubes. They are two jobs.", "6 × 4 × 3: 108 cm² and 72 cm³", "I painted a box and filled it, and got two numbers.")
        Bug.ADDS -> Keepsake("One centimetre more brings a whole layer more.", "V = Fh", "On a floor of 4 × 3, each centimetre brought 12 cubes.")
        Bug.WIDTH -> Keepsake("The width goes all the way across. The reach is half of it.", "V = πr²h", "A tin 6 across went four times into a tin with a reach of 6.")
        Bug.SHEET -> Keepsake("The same sheet can hold different amounts. Rolled wide, it holds more.", "955 ml and 1,432 ml", "I lifted the tall roll out of the wide one, and its rice filled two thirds.")
        else -> Keepsake("Taller is not always more. Wide counts in two directions, tall in one.", "2 × 2 × 9 = 3 × 3 × 4", "The tall can filled the short one just to the brim.") }
}
