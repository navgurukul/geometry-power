package org.navgurukul.geometry.g12

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Approach
import org.navgurukul.geometry.core.learn.TopicInfo
import org.navgurukul.geometry.core.learn.Trait
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.Topic
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** Opposite sides match, so half a turn lands the shape on itself; every other match comes from that. */
object G12 : Topic {
    override val info = TopicInfo("g12", "Push a rectangle over", "Shapes", listOf("g08", "g11"),
        listOf(
            Approach("tray-out", "Will the beads spill?", setOf(Trait.HANDS, Trait.DISCOVER), 5, 1..2),
            Approach("bad-drawing", "Draw it as badly as you like", setOf(Trait.MAKE, Trait.DISCOVER), 5, 1..3),
            Approach("one-spin", "Two pieces, one spin", setOf(Trait.SEE, Trait.GUIDED, Trait.EXPLAIN), 5, 2..4),
            Approach("round-hill", "How far through the hill?", setOf(Trait.STORY, Trait.PREDICT), 5, 2..3),
            Approach("spoil-it", "Can you make her tray tilt?", setOf(Trait.PLAY, Trait.COMPARE, Trait.EXPLAIN), 5, 3..3)),
        Bug.ALL, hasGame = true, prove = 2)
    override val hook = "A tray swings up, over and down on two arms, and not one bead rolls. What must be true of the arms and the tray?"
    override val words = "parallelogram, leaning rectangle, slanted box, opposite sides, opposite angles, diagonals bisect, mid point theorem, midsegment, midline, Varignon, samantar chaturbhuj"
    override val can = "You can say what stays true when a rectangle is pushed over, and what it takes to be sure."

    /** The tray rides slowly from side to side on its two arms and never tilts. */
    @Composable override fun Poster(modifier: Modifier) { val still = LocalStill.current; val awake = rememberAwake(); val t by rememberFrames(!still, awake); val rig = remember { Rig() }; val beads = remember { Spill(LEFT_END.toDouble(), RIGHT_END.toDouble(), 4) }
        Canvas(modifier.background(Hue.wall).wakes(awake)) { val lean = 28 * sin(t * 0.7 + 0.75); val k = min(size.width / 29f, size.height / 19.5f); val u = k / 10.5f; val x = size.width / 2 - 6 * k; val y = size.height / 2 + 3.9f * k; val s = 1000 / k.toDouble(); val plot = Plot(Rect(x - 1000, y - 1000, x + 1000, y + 1000), Span(P(-s, -s), P(s, s)))
            stall(u, plot.at(P(0.0, -Spill.FLOOR)).y); trunkAndTray(plot, rig, rig.at(lean)!!, beads, null, listOf(-28.0, 28.0), false, u); drawCircle(androidx.compose.ui.graphics.Color.Transparent, 1f, Offset.Zero) } }

    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "bad-drawing" -> BadWay(stage); "one-spin" -> OneSpinWay(stage); "round-hill" -> RoundHillWay(stage); "spoil-it" -> SpoilWay(stage); else -> TrayWay(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = Repairing(stage, if (bug in Bug.ALL) bug else Bug.LEANS)
    @Composable override fun Play(stage: Stage) = FourCorners(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty, world)
    @Composable override fun Ask(stage: Stage, problem: Problem) = AskView(stage, problem as Q) { stage.done(if (problem.family == Fam.HALF) Keep.middles() else Keep.fits()) }
    @Composable override fun Prove(stage: Stage) = ProveIt(stage)
}
