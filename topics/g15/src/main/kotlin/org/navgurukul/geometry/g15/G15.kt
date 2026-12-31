package org.navgurukul.geometry.g15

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

/** A twin lies straight through the mirror, square to it, just as far behind. So a light aimed at the twin finds the thing. */
object G15 : Topic {
    override val info = TopicInfo("g15", "Flip it over", "Moves", listOf("g04", "g07", "g14"),
        listOf(
            Approach("aim-at-nobody", "Aim at what isn't there", setOf(Trait.HANDS, Trait.DISCOVER), 7, 1..3),
            Approach("stand-it-up", "Turn the phone, not your head", setOf(Trait.SEE, Trait.GUIDED), 5, 1..2),
            Approach("drive-twin", "Drive the other boat", setOf(Trait.PLAY, Trait.HANDS), 5, 1..2),
            Approach("secret-mirror", "One question is enough", setOf(Trait.COMPARE, Trait.EXPLAIN), 5, 2..3),
            Approach("black-glass", "How much mirror do you need?", setOf(Trait.STORY, Trait.PREDICT), 5, 1..3),
            Approach("one-bucket", "The shortest walk to water", setOf(Trait.EXPLAIN, Trait.GUIDED), 6, 3..4)),
        Bug.ALL, hasGame = true, prove = 2, looks = mapOf("tilt" to Bug.PAGE))
    override val hook = "A cupboard is in the way. How can light still reach the keys?"
    override val words = "reflection, mirror image, mirror line, flip, y = x, bounce, carrom, light ray, shortest path, pratibimb, paravartan"
    override val can = "You can find anything's twin in any mirror, find the mirror from one pair, and aim a bounce."

    @Composable override fun Poster(modifier: Modifier) = AcrossTheRoom(modifier)
    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "stand-it-up" -> StandItUp(stage); "drive-twin" -> DriveTwin(stage); "secret-mirror" -> SecretMirror(stage); "black-glass" -> BlackGlass(stage); "one-bucket" -> OneBucket(stage); else -> AimAtNobody(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = Mend(stage, bug)
    @Composable override fun Play(stage: Stage) = HallAtNight(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty)
    @Composable override fun Ask(stage: Stage, problem: Problem) = AskView(stage, problem as Quest) { stage.done() }
    @Composable override fun Prove(stage: Stage) = ProveIt(stage)
}
