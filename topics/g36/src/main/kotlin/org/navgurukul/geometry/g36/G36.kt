package org.navgurukul.geometry.g36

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

/** Claims about every case. One breaker ends a claim, no number of fits can finish it, and turned round it is a new one. */
object G36 : Topic {
    override val info = TopicInfo("g36", "Always, sometimes, never", "Reason", listOf("g02", "g06"), listOf(
        Approach("rub-sheet", "One sheet holds every triangle", setOf(Trait.HANDS, Trait.SEE, Trait.DISCOVER), 5, 1..4),
        Approach("draw-breaker", "Draw the one that spoils it", setOf(Trait.MAKE, Trait.PLAY), 4, 1..2),
        Approach("must-turn", "Which must you turn over?", setOf(Trait.STORY, Trait.PREDICT), 4, 2..3),
        Approach("across-table", "Turn the phone round", setOf(Trait.COMPARE, Trait.SEE), 4, 2..3),
        Approach("worked-five", "It worked five times", setOf(Trait.PREDICT, Trait.DISCOVER), 4, 2..3),
        Approach("two-books", "Two books, one word", setOf(Trait.COMPARE, Trait.GUIDED, Trait.EXPLAIN), 5, 3..3)), Bug.ALL)
    override val hook = "A thousand triangles say you are right. Could you still be wrong?"
    override val words = "always sometimes never, true or false, if then, converse, counterexample, prove wrong, logic, reasoning, statement, definition, kathan, vilom, pratyudaharan"
    override val can = "You can break a false claim with one drawing, and tell 'if this, then that' from its reverse."
    @Composable override fun Poster(modifier: Modifier) = Poster36(modifier)
    @Composable override fun Teach(stage: Stage, approach: String) = key(stage, approach) { when (approach) { "draw-breaker" -> DrawBreaker(stage); "must-turn" -> MustTurn(stage); "across-table" -> AcrossTable(stage); "worked-five" -> WorkedFive(stage); "two-books" -> TwoBooks(stage); else -> RubSheet(stage) } }
    @Composable override fun Repair(stage: Stage, bug: String) = key(stage, bug) { Mend(stage, bug) }
    @Composable override fun Play(stage: Stage) = key(stage) { TaleNight(stage) }
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty, world)
    @Composable override fun Ask(stage: Stage, problem: Problem) = key(stage, problem) { Question(stage, problem as Q) { stage.done() } }
    @Composable override fun Prove(stage: Stage) = key(stage) { Proof(stage) }
}
