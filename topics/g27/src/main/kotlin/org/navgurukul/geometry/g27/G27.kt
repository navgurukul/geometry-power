package org.navgurukul.geometry.g27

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

/** The middle of every thread across a circle lies straight out, square-on, from the centre. So two threads, or three places on the rim, give back the whole circle. */
object G27 : Topic {
    override val info = TopicInfo("g27", "Mend the broken plate", "Circles", listOf("g10", "g25"),
        listOf(Approach("knot-trail", "Follow the knot", setOf(Trait.HANDS, Trait.DISCOVER, Trait.PREDICT), 6, 1..3),
            Approach("flat-liar", "Your eyes will say no", setOf(Trait.SEE, Trait.COMPARE, Trait.PREDICT), 4, 1..2),
            Approach("empty-ring", "A hole nobody drew", setOf(Trait.MAKE, Trait.PLAY), 5, 1..2),
            Approach("phone-in-thali", "Your phone can find the middle", setOf(Trait.STORY, Trait.HANDS, Trait.EXPLAIN), 5, 1..3),
            Approach("any-dots", "One ring through them all?", setOf(Trait.MAKE, Trait.PLAY, Trait.DISCOVER), 5, 1..3),
            Approach("two-spokes", "What holds the knot there?", setOf(Trait.EXPLAIN, Trait.GUIDED), 5, 3..4)),
        Bug.ALL, prove = 2)
    override val hook = "You dig up a piece of an old plate, no bigger than your hand. How wide was the whole plate?"
    override val words = "chord, circle theorems, find centre of circle, center, perpendicular bisector, circumcentre, circumcircle, three points, equal chords, arc, jiva, vritt, kendra"
    override val can = "You can find the centre and full size of a circle from a small piece of its edge."

    @Composable override fun Poster(modifier: Modifier) = KnotPoster(modifier)
    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "flat-liar" -> FlatWay(stage); "empty-ring" -> HoleWay(stage); "phone-in-thali" -> ThaliWay(stage); "any-dots" -> DotsWay(stage); "two-spokes" -> SpokesWay(stage); else -> KnotWay(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = Mend(stage, bug)
    @Composable override fun Play(stage: Stage) = FireGame(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty, world)
    @Composable override fun Ask(stage: Stage, problem: Problem) = AskView(stage, problem as Q) { stage.done(Keep.ask(problem)) }
    @Composable override fun Prove(stage: Stage) = Proving(stage)
}
