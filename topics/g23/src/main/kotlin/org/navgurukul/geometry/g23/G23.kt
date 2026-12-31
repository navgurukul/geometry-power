package org.navgurukul.geometry.g23

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kotlin.random.Random
import org.navgurukul.geometry.core.learn.Approach
import org.navgurukul.geometry.core.learn.TopicInfo
import org.navgurukul.geometry.core.learn.Trait
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.Topic

/** Take one corner's address from the next and you get a step: it tells how long the side is, which way it runs and where its middle lies. */
object G23 : Topic {
    override val info = TopicInfo("g23", "Shapes on a grid", "Measure", listOf("g11", "g22"),
        listOf(
            Approach("stiff-elbow", "The stiff elbow", setOf(Trait.HANDS, Trait.DISCOVER, Trait.PREDICT), 6, 1..3),
            Approach("called-out", "Draw it in the dark", setOf(Trait.STORY, Trait.PREDICT, Trait.MAKE), 5, 1..2),
            Approach("five-string", "Which dots can it touch?", setOf(Trait.DISCOVER, Trait.HANDS, Trait.PLAY), 4, 2..2),
            Approach("nearly", "Would you bet on it?", setOf(Trait.SEE, Trait.COMPARE, Trait.PREDICT), 5, 2..3),
            Approach("smudged-page", "Rain on the notebook", setOf(Trait.GUIDED, Trait.EXPLAIN), 5, 2..3),
            Approach("any-elbow", "Will it always swap?", setOf(Trait.EXPLAIN, Trait.DISCOVER), 6, 3..4)),
        Bug.ALL, hasGame = true, prove = 2, looks = mapOf("tilt" to Bug.EQUAL))
    override val hook = "In the dark, someone joins four dots on the floor: (0, 0), (4, 1), (3, 5), (−1, 4). What will the light show?"
    override val words = "coordinate geometry, distance formula, midpoint, middle point, slope, gradient, graph paper, grid, x axis y axis, collinear, parallel, perpendicular, nirdeshank jyamiti, madhya bindu, kolam"
    override val can = "You can name a shape and measure its sides from its corner addresses alone."

    @Composable override fun Poster(modifier: Modifier) = TurningElbow(modifier)
    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "called-out" -> CalledOut(stage); "five-string" -> FiveString(stage); "nearly" -> Nearly(stage); "smudged-page" -> SmudgedPage(stage); "any-elbow" -> AnyElbow(stage); else -> StiffElbow(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = Mend(stage, bug)
    @Composable override fun Play(stage: Stage) = ThreeDoorsteps(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty, world)
    @Composable override fun Ask(stage: Stage, problem: Problem) { if (problem is Quest) AskView(stage, problem) { stage.done() } }
    @Composable override fun Prove(stage: Stage) = if (stage.depth >= 3) KnightHome(stage) else ScreenEyes(stage)
}
