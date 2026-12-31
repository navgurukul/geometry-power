package org.navgurukul.geometry.g17

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.core.learn.Approach
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.Topic
import org.navgurukul.geometry.core.learn.TopicInfo
import org.navgurukul.geometry.core.learn.Trait.COMPARE
import org.navgurukul.geometry.core.learn.Trait.DISCOVER
import org.navgurukul.geometry.core.learn.Trait.EXPLAIN
import org.navgurukul.geometry.core.learn.Trait.GUIDED
import org.navgurukul.geometry.core.learn.Trait.HANDS
import org.navgurukul.geometry.core.learn.Trait.MAKE
import org.navgurukul.geometry.core.learn.Trait.PREDICT
import org.navgurukul.geometry.core.learn.Trait.SEE
import org.navgurukul.geometry.core.learn.Trait.STORY
import kotlin.random.Random

/** g17: a triangle has six parts, but three well-placed ones settle the other three. */
object G17 : Topic {
    override val info = TopicInfo("g17", "How little do you need?", "Moves", listOf("g08", "g09", "g15"),
        approaches = listOf(
            Approach("by-bus", "Will it come back the same?", setOf(HANDS, DISCOVER, PREDICT), 4, 1..3),
            Approach("two-clicks", "The pole that fits twice", setOf(HANDS, SEE, PREDICT), 3, 2..3),
            Approach("land-it", "The letters say how to land", setOf(GUIDED, COMPARE), 4, 2..3),
            Approach("brim", "Measure it without crossing", setOf(STORY, HANDS, EXPLAIN), 3, 1..3),
            Approach("five-same", "Five the same. Still different.", setOf(COMPARE, DISCOVER, MAKE), 4, 2..4),
            Approach("why-lands", "Where does it break?", setOf(GUIDED, EXPLAIN), 4, 3..4)),
        bugs = Bug.ALL, looks = mapOf("upsideDown" to Bug.PLACE, "tilt" to Bug.PLACE))
    override val hook = "This frame has six screws. Which three will stop it coming back wrong?"
    override val words = "congruent, congruence, same triangle, identical, equal triangles, SSS, SAS, ASA, AAS, RHS, SSA, corresponding parts, matching parts, CPCT, sarvangsam, roof frame"
    override val can = "You can tell which few measurements settle a triangle, and what follows without measuring."

    @Composable override fun Poster(modifier: Modifier) = FairPoster(modifier)
    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "two-clicks" -> TwoClicks(stage); "land-it" -> LandIt(stage); "brim" -> Brim(stage); "five-same" -> FiveSame(stage); "why-lands" -> WhyLands(stage); else -> ByBus(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = Mend(stage, bug)
    @Composable override fun Play(stage: Stage) = LongRoof(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty, world)
    @Composable override fun Ask(stage: Stage, problem: Problem) = Asking(stage, problem as Q)
    @Composable override fun Prove(stage: Stage) = Proof(stage)
}
