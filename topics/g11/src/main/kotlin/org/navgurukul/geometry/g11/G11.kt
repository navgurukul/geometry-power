package org.navgurukul.geometry.g11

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

/** The four-sided family: a name is a promise, so a shape that keeps one more gains a name and loses none. */
object G11 : Topic {
    override val info = TopicInfo("g11", "The four-sided family", "Shapes", listOf("g05", "g07"), listOf(
        Approach("crossed-sticks", "Two sticks and a thread", setOf(Trait.HANDS, Trait.SEE, Trait.DISCOVER), 5, 1..3),
        Approach("turn-phone", "You turned it. Did it change?", setOf(Trait.PREDICT, Trait.SEE), 3, 1..2),
        Approach("one-more", "One nobody else would draw", setOf(Trait.MAKE, Trait.PLAY), 4, 1..2),
        Approach("two-ropes", "Two ropes, eight tiles", setOf(Trait.COMPARE, Trait.EXPLAIN), 4, 2..3),
        Approach("exact-words", "She made what you wrote", setOf(Trait.STORY, Trait.GUIDED), 4, 2..3),
        Approach("why-square", "Nobody touched the corners", setOf(Trait.EXPLAIN), 5, 4..4)),
        Bug.ALL, prove = 3, looks = mapOf("tilt" to Bug.TILT, "noBase" to Bug.TILT))
    override val hook = "Two sticks cross, with a thread round their four tips. How would you cross them to make a perfect door?"
    override val words = "four sides, four-sided, quadrilateral, square, rectangle, rhombus, diamond, parallelogram, trapezium, trapezoid, kite, diagonal, diagonals, chaturbhuj, varg, aayat, samlamb"
    override val can = "You can give a four-sided shape every name it has earned, and name it from its diagonals alone."
    @Composable override fun Poster(modifier: Modifier) = TurningPoster(modifier)
    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "turn-phone" -> TurnPhone(stage); "one-more" -> OneMorePeg(stage); "two-ropes" -> TwoRopes(stage); "exact-words" -> ExactWords(stage); "why-square" -> WhySquare(stage); else -> CrossedSticks(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = Mend(stage, bug)
    @Composable override fun Play(stage: Stage) = MustFall(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Makes.any(rng, difficulty)
    @Composable override fun Ask(stage: Stage, problem: Problem) = Question(stage, problem) { stage.done() }
    @Composable override fun Prove(stage: Stage) = Proof(stage)
}
