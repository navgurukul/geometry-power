package org.navgurukul.geometry.g30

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

/** Only a compass and a straight edge: constructions without a number, judged by whether they still hold in the next window. */
object G30 : Topic {
    override val info = TopicInfo("g30", "Only a compass and a straight edge", "Make", listOf("g09", "g10", "g25"), listOf(
        Approach("every-window", "No two windows match", setOf(Trait.HANDS, Trait.PREDICT, Trait.DISCOVER), 6, 1..3),
        Approach("pinholes", "Whose arc is this?", setOf(Trait.SEE, Trait.COMPARE, Trait.PREDICT), 4, 1..2),
        Approach("dark-window", "Which step broke it?", setOf(Trait.COMPARE, Trait.EXPLAIN), 5, 2..3),
        Approach("light-table", "Put paper on your phone", setOf(Trait.MAKE, Trait.HANDS), 6, 1..3),
        Approach("rusted", "The compass that won't open", setOf(Trait.STORY, Trait.DISCOVER, Trait.PLAY), 5, 3..3),
        Approach("arcs-pay", "Every arc is a promise", setOf(Trait.GUIDED, Trait.EXPLAIN), 6, 3..4)), Bug.ALL, hasGame = true, prove = 2)
    override val hook = "Every window in this wall is a slightly different size. How can one set of instructions, with no numbers, fit them all?"
    override val words = "construction, practical geometry, compass, rounder, straightedge, straight edge, ruler and compass, perpendicular bisector, angle bisector, bisect, equilateral triangle, 60 degree angle, midpoint, perpendicular, arc, prakar, rachna"
    override val can = "You can halve any gap or corner and make a square-on line with no numbers, and say why it works."

    @Composable override fun Poster(modifier: Modifier) = Flower(modifier)
    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "every-window" -> EveryWindow(stage); "pinholes" -> Pinholes(stage); "dark-window" -> DarkWindow(stage); "light-table" -> LightTable(stage); "rusted" -> Rusted(stage); else -> ArcsPay(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = Mend(stage, bug)
    @Composable override fun Play(stage: Stage) = Game(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty, world)
    @Composable override fun Ask(stage: Stage, problem: Problem) = Question(stage, problem as Q, help = true) { _, _ -> stage.done() }
    @Composable override fun Prove(stage: Stage) = Proof(stage)
}
