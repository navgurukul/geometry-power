package org.navgurukul.geometry.g38

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import org.navgurukul.geometry.core.learn.Approach
import org.navgurukul.geometry.core.learn.TopicInfo
import org.navgurukul.geometry.core.learn.Trait
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.Topic
import kotlin.random.Random

/** Geometry on a ball and in a town of straight streets: a fact stands only while the rule under it stands. */
object G38 : Topic {
    override val info = TopicInfo("g38", "When the rules bend", "Reason", listOf("g05", "g08", "g25", "g36"), listOf(
        Approach("pull-ground", "Pull the ground under her", setOf(Trait.HANDS, Trait.PREDICT, Trait.DISCOVER), 5, 1..3),
        Approach("four-streets", "Everywhere four streets away", setOf(Trait.MAKE, Trait.DISCOVER), 5, 1..2),
        Approach("arm-swing", "You never twisted your wrist", setOf(Trait.HANDS, Trait.PREDICT, Trait.SEE), 4, 1..3),
        Approach("thread-map", "Why does the plane start north?", setOf(Trait.STORY, Trait.COMPARE), 4, 1..2),
        Approach("pack-rules", "Which pages can you take?", setOf(Trait.COMPARE, Trait.PLAY), 5, 2..3),
        Approach("one-brick", "One brick pulled out", setOf(Trait.EXPLAIN, Trait.GUIDED), 5, 3..4)), Bug.ALL, prove = 3)
    override val hook = "Two friends start side by side and walk straight ahead. Neither ever turns. How could they bump into each other?"
    override val words = "non-Euclidean, sphere, globe, great circle, spherical triangle, more than 180, shortest route, latitude, taxicab, city block, parallel postulate, gola, prithvi, akshansh"
    override val can = "You can say which facts still hold when the ground changes, and test one yourself."
    @Composable override fun Poster(modifier: Modifier) = Poster38(modifier)
    @Composable override fun Teach(stage: Stage, approach: String) = key(stage, approach) { when (approach) { "four-streets" -> FourStreets(stage); "arm-swing" -> ArmSwing(stage); "thread-map" -> ThreadMap(stage); "pack-rules" -> PackRules(stage); "one-brick" -> OneBrick(stage); else -> PullGround(stage) } }
    @Composable override fun Repair(stage: Stage, bug: String) = key(stage, bug) { Mend(stage, bug) }
    @Composable override fun Play(stage: Stage) = key(stage) { OneOrder(stage) }
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty, world)
    @Composable override fun Ask(stage: Stage, problem: Problem) = key(stage, problem) { Question(stage, problem as Q) { stage.done() } }
    @Composable override fun Prove(stage: Stage) = key(stage) { Proof(stage) }
}
