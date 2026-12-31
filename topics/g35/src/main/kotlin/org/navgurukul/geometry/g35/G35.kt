package org.navgurukul.geometry.g35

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

/** When a thing grows and keeps its shape: a line feels one stretch, a cover two, the filling all three. */
object G35 : Topic {
    override val info = TopicInfo("g35", "Twice as tall, how much heavier?", "Solids", listOf("g18", "g34"),
        listOf(Approach("three-pulls", "It looks right. Walk round it.", setOf(Trait.HANDS, Trait.PREDICT, Trait.DISCOVER), 5, 1..3),
            Approach("eight-phones", "A phone twice as long", setOf(Trait.HANDS, Trait.SEE, Trait.PREDICT), 4, 1..2),
            Approach("own-shape", "Draw one that breaks the rule", setOf(Trait.MAKE, Trait.PLAY, Trait.DISCOVER), 4, 1..3),
            Approach("cooks-first", "Small pieces cook first", setOf(Trait.STORY, Trait.PREDICT, Trait.COMPARE), 5, 2..3),
            Approach("straw-inside", "What is inside the giant?", setOf(Trait.STORY, Trait.GUIDED, Trait.COMPARE), 5, 2..3),
            Approach("same-count", "Why even a fish?", setOf(Trait.EXPLAIN, Trait.GUIDED), 5, 3..4)),
        Bug.ALL, prove = 2)
    override val hook = "If a cat stood as tall as an elephant, which would weigh more?"
    override val words = "scale factor, area, volume, surface area, similar solids, enlarge, double, twice as big, cube, weight, giant, paint, square cube law, how much heavier, kitna bhaari, kshetrafal, aayatan"
    override val can = "You can tell how much length, cover and weight a thing gains when it grows."

    @Composable override fun Poster(modifier: Modifier) = Living(modifier)
    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "three-pulls" -> PullsWay(stage); "eight-phones" -> PhonesWay(stage); "own-shape" -> ShapeWay(stage); "cooks-first" -> CookWay(stage); "straw-inside" -> StrawWay(stage); else -> FishWay(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = Mend(stage, bug)
    @Composable override fun Play(stage: Stage) = HerdGame(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty, world)
    @Composable override fun Ask(stage: Stage, problem: Problem) = AskView(stage, problem as Quest) { stage.done() }
    @Composable override fun Prove(stage: Stage) = ProveView(stage)
}
