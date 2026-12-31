package org.navgurukul.geometry.g13

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Approach
import org.navgurukul.geometry.core.learn.TopicInfo
import org.navgurukul.geometry.core.learn.Trait
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.Topic
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.cos
import kotlin.math.min
import kotlin.random.Random

/** Once round any shape is exactly one full turn, so its n inside corners make n half turns less that one. */
object G13 : Topic {
    override val info = TopicInfo("g13", "Corners of any shape", "Shapes", listOf("g08"),
        listOf(
            Approach("round-island", "Once round the island", setOf(Trait.HANDS, Trait.SEE, Trait.DISCOVER), 5, 1..3),
            Approach("any-loop", "Draw any loop", setOf(Trait.MAKE, Trait.PLAY, Trait.PREDICT), 5, 2..4),
            Approach("two-cuts", "Two ways to cut a chikki", setOf(Trait.COMPARE, Trait.EXPLAIN), 5, 2..4),
            Approach("one-more-peg", "One peg more", setOf(Trait.GUIDED, Trait.SEE), 4, 1..3),
            Approach("bend-path", "One piece, again and again", setOf(Trait.MAKE, Trait.PREDICT), 5, 2..3),
            Approach("ugly-tile", "Nobody wants this tile", setOf(Trait.STORY, Trait.HANDS, Trait.PREDICT), 5, 2..4)),
        Bug.ALL, hasGame = true, prove = 2)
    override val hook = "You walk round a block with four corners, then one with nine. Which turns you more?"
    override val words = "polygon, angle sum, sum of angles, interior, exterior, inside, outside, regular, pentagon, hexagon, octagon, five sides, six sides, tiles, tessellation, floor, honeycomb, 540, 720, n-2, bahubhuj"
    override val can = "You can find any corner of any straight-sided shape, and say why some tiles cover a floor and others never will."

    /** An island breathes in to a dot and out again. Its foam stays as big as it was, and shuts into one disc. */
    @Composable override fun Poster(modifier: Modifier) { val still = LocalStill.current; val awake = rememberAwake(); val t by rememberFrames(!still, awake); val ps = remember { fitted(walked(listOf(75, 60, 80, 55, 90), closing(listOf(75.0, 135.0, 215.0, 270.0, 360.0), listOf(1.0, 0.8, 1.1, 0.9, 1.0), 0.1)!!).turnedBy(17.0), 185.0) }; val growth = remember { Growth(ps, 4) }; val shown = remember { wholeTurns(ps) }
        Canvas(modifier.background(Brush.verticalGradient(listOf(Ground.SEA.top, Ground.SEA.low))).wakes(awake)) { val u = min(size.width, size.height) / 300f; waves(t, u); val k = if (still) 0.72f else (0.5 + 0.56 * cos(t * 0.6)).toFloat().coerceIn(0f, 1f); squeezed(ps, shown, growth, k, View(Offset(size.width / 2, size.height / 2), P.O, u), u, null) } }

    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "any-loop" -> LoopWay(stage); "two-cuts" -> ChikkiWay(stage); "one-more-peg" -> PegWay(stage); "bend-path" -> PathWay(stage); "ugly-tile" -> TileWay(stage); else -> IslandWay(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = Mend(stage, if (bug in Bug.ALL) bug else Bug.MIDDLE)
    @Composable override fun Play(stage: Stage) = MasonsAtDawn(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty, world)
    @Composable override fun Ask(stage: Stage, problem: Problem) = AskView(stage, problem as Q) { stage.done(keepFor(problem)) }
    @Composable override fun Prove(stage: Stage) = ProveIt(stage)
    internal fun keepFor(q: Q) = when (q.family) { Fam.TURN, Fam.REGULAR -> Keep.home(q.sum); Fam.INSIDE, Fam.MISSING -> Keep.cuts(q.sum); Fam.SIDES -> Keep.sides((q as EqualSides).kept); else -> Keep.post(q.sum) }
}
