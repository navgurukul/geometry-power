package org.navgurukul.geometry.g16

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

/** Moves done one after another add up to one move, set by their order and by the gap or the angle between them. */
object G16 : Topic {
    override val info = TopicInfo("g16", "One move after another", "Moves", listOf("g14", "g15"),
        listOf(
            Approach("still-last", "Make the last one move", setOf(Trait.HANDS, Trait.SEE, Trait.DISCOVER), 6, 1..3),
            Approach("be-third", "Dance her part", setOf(Trait.HANDS, Trait.PREDICT), 4, 1..2),
            Approach("meet-or-part", "Same two cards", setOf(Trait.STORY, Trait.COMPARE, Trait.PREDICT), 5, 1..3),
            Approach("fix-photo", "Who spoiled this photo?", setOf(Trait.PLAY, Trait.GUIDED), 5, 1..3),
            Approach("print-twice", "Print it twice", setOf(Trait.MAKE, Trait.PLAY, Trait.DISCOVER), 5, 1..2),
            Approach("always-three", "Is there always a way?", setOf(Trait.EXPLAIN, Trait.GUIDED), 6, 3..4)),
        Bug.ALL, hasGame = true, prove = 2)
    override val hook = "A dancer waves her right hand. Copy her in a mirror, then copy the copy. Which hand now?"
    override val words = "combine, combined, order, two reflections, double flip, reflection, transformation, transformations, composition, pattern, repeat, border, kaleidoscope, glide, footprints, undo, reverse, slide and turn, congruent"
    override val can = "You can say which one move a list of moves adds up to, and when their order matters."

    @Composable override fun Poster(modifier: Modifier) = DancePoster(modifier)
    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "be-third" -> DancePart(stage); "meet-or-part" -> MeetOrPart(stage); "fix-photo" -> FixPhoto(stage); "print-twice" -> PrintTwice(stage); "always-three" -> AlwaysThree(stage); else -> StillLast(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = Mending(stage, bug)
    @Composable override fun Play(stage: Stage) = BeforeTheDrums(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty, world)
    @Composable override fun Ask(stage: Stage, problem: Problem) = AskIt(stage, problem) { stage.done() }
    @Composable override fun Prove(stage: Stage) = FarAway(stage)
}
