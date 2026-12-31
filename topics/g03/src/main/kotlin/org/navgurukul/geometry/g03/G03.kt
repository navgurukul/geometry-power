package org.navgurukul.geometry.g03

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

/** An angle's number is how many equal thin slices fill the corner, so it belongs to the gap between two readings, never to one line. */
object G03 : Topic {
    override val info = TopicInfo("g03", "Read any angle", "Look", listOf("g02"), listOf(
        Approach("paper-fan", "Fill the corner", setOf(Trait.HANDS, Trait.DISCOVER), 5, 1..2),
        Approach("own-eye", "How good is your eye?", setOf(Trait.PREDICT, Trait.PLAY), 4, 1..2),
        Approach("paper-corner", "A tool from any scrap", setOf(Trait.MAKE, Trait.COMPARE), 5, 1..2),
        Approach("two-leans", "Your phone is the tool", setOf(Trait.HANDS, Trait.DISCOVER, Trait.SEE), 4, 2..3),
        Approach("three-answers", "Three people, one corner", setOf(Trait.COMPARE, Trait.EXPLAIN), 4, 2..3),
        Approach("snapped-tool", "It lost its zero", setOf(Trait.STORY, Trait.GUIDED), 4, 2..3)),
        Bug.ALL, prove = 2)
    override val hook = "This tool snapped and lost its zero. Can it still tell the truth?"
    override val words = "angle, degrees, protractor, D, measure angle, draw angle, geometry box, set square, how wide, 45, 90, two scales, kon, chanda"
    override val can = "You can size up any corner by eye, check it with any protractor, even a broken one, and draw one to order."

    @Composable override fun Poster(modifier: Modifier) = FanPoster(modifier)
    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "own-eye" -> EyeWay(stage); "paper-corner" -> FoldWay(stage); "two-leans" -> LeanWay(stage); "three-answers" -> ThreeWay(stage); "snapped-tool" -> SnapWay(stage); else -> FanWay(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = Mend(stage, bug)
    @Composable override fun Play(stage: Stage) = KeepDry(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty)
    @Composable override fun Ask(stage: Stage, problem: Problem) = AskOne(stage, problem as Ask3, "Go on") { stage.done() }
    @Composable override fun Prove(stage: Stage) = ProveIt(stage)
}
