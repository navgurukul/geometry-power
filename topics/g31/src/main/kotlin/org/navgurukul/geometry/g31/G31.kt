package org.navgurukul.geometry.g31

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

/** One rule gives a whole line of places; a second rule cuts it to a spot; and each centre of a triangle is such a crossing. */
object G31 : Topic {
    override val info = TopicInfo("g31", "All the places that fit", "Make", listOf("g10", "g30"), listOf(
        Approach("whose-catch", "Whose catch is it?", setOf(Trait.HANDS, Trait.PREDICT, Trait.DISCOVER), 5, 1..4),
        Approach("one-beat", "Two drums, one beat", setOf(Trait.HANDS, Trait.PLAY), 4, 1..2),
        Approach("last-dry", "The last dry spot", setOf(Trait.PREDICT, Trait.SEE), 5, 1..3),
        Approach("fingertip", "Carry it on one fingertip", setOf(Trait.HANDS, Trait.EXPLAIN), 5, 1..3),
        Approach("all-and-only", "Draw every place", setOf(Trait.MAKE, Trait.COMPARE), 5, 2..3),
        Approach("fair-how", "Fair in what way?", setOf(Trait.STORY, Trait.COMPARE), 5, 2..4)), Bug.ALL, hasGame = true, prove = 3, looks = mapOf("tilt" to Bug.SLANT))
    override val hook = "A ball is high in the air. You and a friend run for it, equally fast. Where will you bump? Is that the only place?"
    override val words = "locus, loci, equidistant, equally far, fair, perpendicular bisector, angle bisector, circumcentre, circumcenter, incentre, incenter, centroid, orthocentre, centre of gravity, balance point, middle of a triangle, bindupath, parikendra, antahkendra, kendrak"
    override val can = "You can find every place equally far from two things, pin one place by crossing two lines, and say which centre a job needs."

    @Composable override fun Poster(modifier: Modifier) = Border(modifier)
    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "whose-catch" -> WhoseCatch(stage); "one-beat" -> OneBeat(stage); "last-dry" -> LastDry(stage); "fingertip" -> Fingertip(stage); "all-and-only" -> AllAndOnly(stage); else -> FairHow(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = Mend(stage, bug)
    @Composable override fun Play(stage: Stage) = BigTent(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty, world)
    @Composable override fun Ask(stage: Stage, problem: Problem) = Question(stage, problem as Q) { stage.done() }
    @Composable override fun Prove(stage: Stage) = Proof(stage)
}
