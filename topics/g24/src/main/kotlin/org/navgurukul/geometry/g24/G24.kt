package org.navgurukul.geometry.g24

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.navgurukul.geometry.core.learn.Approach
import org.navgurukul.geometry.core.learn.TopicInfo
import org.navgurukul.geometry.core.learn.Trait
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.Topic
import kotlin.random.Random

/** Steepness has a name: the lean alone fixes how far you go up, and along, for each metre of slope. */
object G24 : Topic {
    override val info = TopicInfo("g24", "Steepness has a name", "Measure", listOf("g19"),
        listOf(
            Approach("hang-thread", "Let the thread decide", setOf(Trait.HANDS, Trait.PREDICT, Trait.DISCOVER), 6, 1..3),
            Approach("lay-phone", "Everything that leans has a number", setOf(Trait.MAKE, Trait.HANDS, Trait.COMPARE), 5, 1..2),
            Approach("stand-back", "Stand where far equals tall", setOf(Trait.STORY, Trait.HANDS, Trait.DISCOVER), 6, 1..3),
            Approach("nine-lifts", "Which lift gains most?", setOf(Trait.PREDICT, Trait.STORY, Trait.SEE), 6, 2..3),
            Approach("other-end", "Same pole, other end", setOf(Trait.SEE, Trait.GUIDED, Trait.COMPARE), 7, 2..3),
            Approach("never-measured", "Three numbers nobody measured", setOf(Trait.EXPLAIN, Trait.MAKE), 7, 3..4)),
        Bug.ALL, hasGame = true, prove = 3, looks = mapOf("tilt" to Bug.SWAP))
    override val hook = "Straight up, a pole reaches 10 m. To reach only 5 m, do you lift it halfway?"
    override val words = "trigonometry, trig, trikonmiti, sin, cos, tan, sine, cosine, tangent, SOHCAHTOA, hypotenuse, opposite, adjacent, right triangle, heights and distances, angle of elevation, steep, steepness, slope, ramp, ladder, height of a tree"
    override val can = "You can turn a lean into a height, and back, without climbing."

    @Composable override fun Poster(modifier: Modifier) = HillPoster(modifier)
    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "lay-phone" -> LevelWay(stage); "stand-back" -> GroveWay(stage); "nine-lifts" -> LiftsWay(stage); "other-end" -> EndsWay(stage); "never-measured" -> FoldWay(stage); else -> HangWay(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = RepairWay(stage, bug)
    @Composable override fun Play(stage: Stage) = SpringGame(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty, world)
    @Composable override fun Ask(stage: Stage, problem: Problem) = AskView(stage, problem as Quest) { stage.done() }
    @Composable override fun Prove(stage: Stage) = ProveWay(stage)
}
