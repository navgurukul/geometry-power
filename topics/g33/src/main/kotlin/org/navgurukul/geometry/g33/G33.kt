package org.navgurukul.geometry.g33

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

/** What a straight cut opens in a solid, what its slices tell, and what a flat shape sweeps when it spins. */
object G33 : Topic {
    override val info = TopicInfo("g33", "Cut it open", "Solids", listOf("g32"),
        listOf(Approach("six-colours", "Six colours, one cut", setOf(Trait.HANDS, Trait.PREDICT, Trait.DISCOVER), 5, 1..3),
            Approach("glass-blade", "Your phone is the knife", setOf(Trait.SEE, Trait.PLAY, Trait.HANDS), 4, 1..3),
            Approach("knife-way", "Which way did the knife go?", setOf(Trait.STORY, Trait.COMPARE, Trait.PREDICT), 4, 1..2),
            Approach("rub-pencil", "Rub the pencil", setOf(Trait.MAKE, Trait.HANDS, Trait.PREDICT), 5, 1..3),
            Approach("once-round", "Go round till you are home", setOf(Trait.GUIDED, Trait.SEE), 4, 2..3),
            Approach("refuse-order", "The order she must refuse", setOf(Trait.EXPLAIN, Trait.COMPARE), 5, 3..4)),
        Bug.ALL, prove = 3, looks = mapOf("tilt" to Bug.SEAT))
    override val hook = "Every face of this block of soap is a square. You may cut it once, straight. Could the new face have six sides?"
    override val words = "cross section, cross-section, slice, slices, cut a cube, section of cone, section of cylinder, hexagon in cube, solid of revolution, spin a shape, CT scan, plane section, anuprasth kaat, parichhed, shanku, belan"
    override val can = "You can say what shape a straight cut will open, and tell a solid from its slices."

    @Composable override fun Poster(modifier: Modifier) = Living(modifier)
    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "six-colours" -> ColoursWay(stage); "glass-blade" -> GlassWay(stage); "knife-way" -> KnifeWay(stage); "rub-pencil" -> PencilWay(stage); "once-round" -> RoundWay(stage); else -> OrdersWay(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = Mend(stage, bug)
    @Composable override fun Play(stage: Stage) = PrintGame(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty, world)
    @Composable override fun Ask(stage: Stage, problem: Problem) = AskScreen(stage, problem as Q)
    @Composable override fun Prove(stage: Stage) = ProveScreen(stage)
}
