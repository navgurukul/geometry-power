package org.navgurukul.geometry.g14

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

/** A slide sends every point on the same trip. A spin turns the whole page round one point that stays still. */
object G14 : Topic {
    override val info = TopicInfo("g14", "Slide it, spin it", "Moves", listOf("g02", "g06"),
        listOf(
            Approach("two-sheets", "Which dot stayed still?", setOf(Trait.HANDS, Trait.SEE, Trait.DISCOVER), 7, 1..3),
            Approach("draw-trail", "Draw where it will go", setOf(Trait.PREDICT, Trait.MAKE, Trait.COMPARE), 5, 1..2),
            Approach("last-ghost", "Say it until one ghost is left", setOf(Trait.EXPLAIN, Trait.COMPARE), 5, 2..3),
            Approach("glass-on-wall", "One nail through the glass", setOf(Trait.HANDS, Trait.PLAY, Trait.PREDICT), 4, 1..2),
            Approach("two-strings", "Where could the pin hide?", setOf(Trait.GUIDED, Trait.EXPLAIN), 5, 3..4)),
        Bug.ALL, hasGame = true, prove = 2, looks = mapOf("tilt" to Bug.STEERS))
    override val hook = "You drop a sheet crookedly on its copy. Is any spot still in its old place?"
    override val words = "slide, shift, translation, vector, turn, spin, rotate, rotation, centre, center, pivot, clockwise, anticlockwise, counterclockwise, quarter turn, half turn, tracing paper, transformation, pin"
    override val can = "You can say exactly how something slid or turned, and find the point it turned round."

    @Composable override fun Poster(modifier: Modifier) = CrookedSheet(modifier)
    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "draw-trail" -> DrawTrail(stage); "last-ghost" -> LastGhost(stage); "glass-on-wall" -> GlassOnWall(stage); "two-strings" -> TwoStrings(stage); else -> TwoSheets(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = Mend(stage, bug)
    @Composable override fun Play(stage: Stage) = MoveInTheDark(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty, world)
    @Composable override fun Ask(stage: Stage, problem: Problem) = AskView(stage, problem as Quest) { stage.done() }
    @Composable override fun Prove(stage: Stage) = ProveIt(stage)
}
