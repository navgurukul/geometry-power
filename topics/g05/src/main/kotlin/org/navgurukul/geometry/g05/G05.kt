package org.navgurukul.geometry.g05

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

/** Carry one corner along a line that crosses two others: if it fits again, the two never meet, however far they run. */
object G05 : Topic {
    override val info = TopicInfo("g05", "Lines that never meet", "Look", listOf("g04"),
        listOf(
            Approach("carry-corner", "Take the corner with you", setOf(Trait.HANDS, Trait.DISCOVER), 6, 1..2),
            Approach("mist-walk", "Two friends in the mist", setOf(Trait.STORY, Trait.PREDICT), 5, 1..2),
            Approach("draw-twin", "Draw its twin", setOf(Trait.MAKE, Trait.PLAY), 4, 1..2),
            Approach("half-turn", "Turn the phone upside down", setOf(Trait.SEE, Trait.COMPARE), 4, 2..4),
            Approach("two-tickets", "What do you know first?", setOf(Trait.COMPARE, Trait.EXPLAIN), 4, 3..3),
            Approach("borrowed-line", "Add one line", setOf(Trait.GUIDED, Trait.EXPLAIN), 5, 3..4)),
        Bug.ALL, hasGame = true, prove = 2, looks = mapOf("tilt" to Bug.LEVEL, "unmarked" to Bug.TOUCH))
    override val hook = "Two tracks vanish into the mist. Without following them, how could you know whether they ever meet?"
    override val words = "parallel, never meet, same direction, rails, stripes, transversal, corresponding, alternate, co-interior, allied, same-side interior, Z angles, F angles, samantar, straight lines, crossing line"
    override val can = "You can tell from two corners whether two lines will ever meet, and on which side."

    @Composable override fun Poster(modifier: Modifier) = Picture(modifier)
    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "mist-walk" -> MistWalk(stage); "draw-twin" -> DrawTwin(stage); "half-turn" -> HalfTurn(stage); "two-tickets" -> TwoTickets(stage); "borrowed-line" -> BorrowedLine(stage); else -> CarryWay(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = Mend(stage, bug)
    @Composable override fun Play(stage: Stage) = FleetGame(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty, world)
    @Composable override fun Ask(stage: Stage, problem: Problem) = AskView(stage, problem as Quest) { stage.done() }
    @Composable override fun Prove(stage: Stage) = Proof(stage)
}
