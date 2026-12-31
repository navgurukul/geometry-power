package org.navgurukul.geometry.g18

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

/** One spot stays still; every other spot goes the same number of times as far from it. */
object G18 : Topic {
    override val info = TopicInfo("g18", "Bigger, same shape", "Moves", listOf("g14"),
        listOf(
            Approach("still-spot", "Which spot never moved?", setOf(Trait.HANDS, Trait.PREDICT, Trait.DISCOVER), 6, 1..3),
            Approach("four-tailors", "Four tailors, one quilt", setOf(Trait.MAKE, Trait.COMPARE), 5, 2..2),
            Approach("thread-road", "The road didn't grow", setOf(Trait.STORY, Trait.HANDS, Trait.GUIDED), 6, 2..3),
            Approach("lean-back", "Make her face look right", setOf(Trait.SEE, Trait.PLAY), 4, 1..2),
            Approach("nine-tiles", "Why don't the sides bend?", setOf(Trait.EXPLAIN, Trait.GUIDED), 5, 3..4)),
        Bug.ALL, hasGame = true, prove = 3)
    override val hook = "You open a photo with two fingers. Which spot in it hasn't moved?"
    override val words = "zoom, enlarge, enlargement, bigger, smaller, shrink, resize, stretch, scale factor, dilation, ratio, proportion, map scale, plan, blueprint, model, photocopy"
    override val can = "You can make any drawing bigger or smaller without spoiling its shape, and read true distances from a map."

    @Composable override fun Poster(modifier: Modifier) = PhotoInPhoto(modifier)
    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "four-tailors" -> FourTailors(stage); "thread-road" -> ThreadRoad(stage); "lean-back" -> LeanBack(stage); "nine-tiles" -> NineTiles(stage); else -> StillSpot(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = Mend(stage, if (bug in Bug.ALL) bug else Bug.ADD)
    @Composable override fun Play(stage: Stage) = OnlyUs(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty, world)
    @Composable override fun Ask(stage: Stage, problem: Problem) = AskView(stage, problem as Quest) { stage.done() }
    @Composable override fun Prove(stage: Stage) = ProveIt(stage)
}
