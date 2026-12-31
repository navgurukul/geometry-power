package org.navgurukul.geometry.g19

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

/** Same shape, different size: two equal corners settle a triangle's shape, and one number, how many times, does every side. */
object G19 : Topic {
    override val info = TopicInfo("g19", "Same shape, different size", "Moves", listOf("g05", "g08", "g18"),
        listOf(
            Approach("spin-ring", "Will the ring close?", setOf(Trait.HANDS, Trait.DISCOVER, Trait.PREDICT), 7, 1..3),
            Approach("phone-hides", "Your phone can hide a house", setOf(Trait.HANDS, Trait.STORY, Trait.MAKE), 6, 1..3),
            Approach("paper-knows", "The paper that knows the river", setOf(Trait.MAKE, Trait.PREDICT), 7, 2..3),
            Approach("one-cut", "One cut, three alike", setOf(Trait.SEE, Trait.COMPARE, Trait.GUIDED), 6, 2..3),
            Approach("no-choice", "It had no choice", setOf(Trait.EXPLAIN, Trait.GUIDED), 6, 3..4)),
        Bug.ALL, hasGame = true, prove = 3, looks = mapOf("tilt" to Bug.FACE))
    override val hook = "Your phone just hides a house. Can that tell you how tall the house is?"
    override val words = "similar triangles, similarity, similar, same shape, AA, AAA, ratio, proportion, scale factor, how many times, BPT, basic proportionality theorem, Thales, height of a tree, height of a building, shadow, width of a river, enlarge, samroop tribhuj, anupat"
    override val can = "You can tell when two triangles are the same shape, and measure what you can't reach."

    @Composable override fun Poster(modifier: Modifier) = WebPoster(modifier)
    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "phone-hides" -> PhoneWay(stage); "paper-knows" -> PaperKnows(stage); "one-cut" -> OneCut(stage); "no-choice" -> NoChoiceWay(stage); else -> WillItClose(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = RepairWay(stage, bug)
    @Composable override fun Play(stage: Stage) = Steel(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty, world)
    @Composable override fun Ask(stage: Stage, problem: Problem) = AskView(stage, problem as Quest) { stage.done() }
    @Composable override fun Prove(stage: Stage) = ProveWay(stage)
}
