package org.navgurukul.geometry.g22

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

/** The square on the long side: at a square corner, one tray holds what two hold. */
object G22 : Topic {
    override val info = TopicInfo("g22", "The square on the long side", "Measure", listOf("g08", "g21"),
        listOf(Approach("third-tray", "One tray for both", setOf(Trait.HANDS, Trait.DISCOVER, Trait.PREDICT), 5, 1..3),
            Approach("same-light", "Move the shutters, keep the light", setOf(Trait.SEE, Trait.HANDS, Trait.EXPLAIN), 5, 2..4),
            Approach("cut-corner", "Straight across your screen", setOf(Trait.PREDICT, Trait.HANDS, Trait.COMPARE), 4, 1..2),
            Approach("move-block", "Same two sticks, three corners", setOf(Trait.COMPARE, Trait.DISCOVER, Trait.EXPLAIN), 4, 2..3),
            Approach("twelve-knots", "A corner from a rope", setOf(Trait.MAKE, Trait.STORY, Trait.PREDICT), 5, 2..3),
            Approach("grow-shell", "Grow a shell", setOf(Trait.MAKE, Trait.SEE, Trait.PREDICT), 4, 2..3)),
        Bug.ALL, prove = 3)
    override val hook = "Two square trays of sweets are 3 and 4 hands wide. You pour both into one square tray, just as deep. Is 7 hands wide too big, too small, or just right?"
    override val words = "pythagoras, pithagoras, baudhayana, hypotenuse, a2+b2=c2, square root, diagonal, screen size, 3 4 5, triplets, karna, vargmool, samkon tribhuj"
    override val can = "You can find the third side of a triangle with a square corner, tell from three lengths whether a corner is square, and say why."

    @Composable override fun Poster(modifier: Modifier) = TrayPoster(modifier)
    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "same-light" -> LightWay(stage); "cut-corner" -> AcrossWay(stage); "move-block" -> MoveWay(stage); "twelve-knots" -> KnotWay(stage); "grow-shell" -> ShellWay(stage); else -> TrayWay(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = Mend(stage, bug)
    @Composable override fun Play(stage: Stage) = Sweets(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty, world)
    @Composable override fun Ask(stage: Stage, problem: Problem) = AskView(stage, problem as Q, "Done") { stage.done() }
    @Composable override fun Prove(stage: Stage) = Proving(stage)
}
