package org.navgurukul.geometry.g37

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

/** A claim is certain when everything it stands on is certain, all the way down to what was given. */
object G37 : Topic {
    override val info = TopicInfo("g37", "Make it certain", "Reason", listOf("g05", "g17", "g36"), listOf(
        Approach("stand-on", "What is it standing on?", setOf(Trait.HANDS, Trait.DISCOVER, Trait.GUIDED), 5, 2..4),
        Approach("painted-legs", "Which legs are paint?", setOf(Trait.SEE, Trait.PREDICT), 3, 1..3),
        Approach("who-says", "Says who?", setOf(Trait.STORY, Trait.EXPLAIN), 4, 1..3),
        Approach("from-the-top", "What would settle it?", setOf(Trait.GUIDED), 5, 3..4),
        Approach("open-floor", "Lay your own stones", setOf(Trait.MAKE, Trait.PLAY), 4, 3..4),
        Approach("eyes-shut", "Tell it to someone who can't see", setOf(Trait.EXPLAIN), 4, 3..4)), Bug.ALL, prove = 3)
    override val hook = "How can you be certain of a length nobody has measured?"
    override val words = "proof, prove that, given, theorem, statement and reason, two column proof, hence proved, QED, why is it true, sabit karo, siddh karo, upapatti, pramey"
    override val can = "You can build a reason from what you were given, spot a leg that is only paint, and find a second way."
    @Composable override fun Poster(modifier: Modifier) = Poster37(modifier)
    @Composable override fun Teach(stage: Stage, approach: String) = key(stage, approach) { when (approach) { "painted-legs" -> PaintedLegs(stage); "who-says" -> WhoSays(stage); "from-the-top" -> FromTheTop(stage); "open-floor" -> OpenFloor(stage); "eyes-shut" -> EyesShut(stage); else -> StandOn(stage) } }
    @Composable override fun Repair(stage: Stage, bug: String) = key(stage, bug) { Repair37(stage, bug) }
    @Composable override fun Play(stage: Stage) = key(stage) { OneGoes(stage) }
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty)
    @Composable override fun Ask(stage: Stage, problem: Problem) = key(stage, problem) { Question(stage, problem as Q) { stage.done() } }
    @Composable override fun Prove(stage: Stage) = key(stage) { Prove37(stage) }
}
