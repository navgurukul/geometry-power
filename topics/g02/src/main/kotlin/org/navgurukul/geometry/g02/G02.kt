package org.navgurukul.geometry.g02

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.learn.Approach
import org.navgurukul.geometry.core.learn.TopicInfo
import org.navgurukul.geometry.core.learn.Trait
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.Topic
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.min
import kotlin.random.Random

/** An angle is how far something has turned from one line to another, however long the lines are. */
object G02 : Topic {
    override val info = TopicInfo("g02", "An angle is a turn", "Look", emptyList(),
        listOf(
            Approach("two-riders", "Who turned more?", setOf(Trait.HANDS, Trait.DISCOVER, Trait.COMPARE), 5, 1..2),
            Approach("steer", "Turn it in the dark", setOf(Trait.HANDS, Trait.PREDICT), 3, 1..2),
            Approach("lens", "Does a lens open it wider?", setOf(Trait.PREDICT, Trait.SEE), 4, 1..3),
            Approach("lost-middle", "The film with no middle", setOf(Trait.STORY, Trait.MAKE, Trait.EXPLAIN), 5, 2..3),
            Approach("paint-names", "Paint where it is true", setOf(Trait.GUIDED, Trait.SEE), 4, 2..2)),
        Bug.ALL, hasGame = true, prove = 2, looks = mapOf("tilt" to Bug.SQUARE, "small" to Bug.ARM))
    override val hook = "Two children ride a merry-go-round, one at the edge, one near the middle. Who turns more?"
    override val words = "angle, corner, turn, rotate, spin, half turn, right angle, square corner, acute, obtuse, reflex, straight angle, sharp, wide, 90, 180, 360"
    override val can = "You can see how far something has turned, and name it, however long its lines are."

    /** A merry-go-round that opens a turn, slowly, and rests there. */
    @Composable
    override fun Poster(modifier: Modifier) { val still = LocalStill.current; val awake = rememberAwake(); val t by rememberFrames(!still, awake)
        Canvas(modifier.background(Hue.duskSky).wakes(awake)) { val u = min(size.width, size.height) / 320f; val c = Offset(size.width / 2, size.height / 2); val from = -28.0; val x = t % 24f; val k = if (still) 1f else if (x < 12f) ramp(x, 0.5f, 10.5f) else 1 - ramp(x, 12.5f, 22.5f); val a = 24 + 206.0 * k
            deck(c, u, from + a); wedge(c, 132 * u, from, a, Hue.turn.copy(alpha = 0.22f)); drawLine(Hue.chalk, c, c + ray(from) * 156f * u, 2.5f * u, StrokeCap.Round); drawCircle(Hue.chalk, 5 * u, c + ray(from) * 156f * u); drawLine(ON_DARK.end, c, c + ray(from + a) * 132f * u, 5 * u, StrokeCap.Round); turnArc(c, 30 * u, from, a, Hue.turn, (4 * u / density).dp)
            child(c + ray(from + a) * NEAR * u, from + a, 15 * u, Hue.rani, true); child(c + ray(from + a) * EDGE * u, from + a, 15 * u, Hue.teal, false); pole(c, u, from + a) } }

    @Composable
    override fun Teach(stage: Stage, approach: String) = when (approach) { "steer" -> Steer(stage); "lens" -> LensWay(stage); "lost-middle" -> LostMiddle(stage); "paint-names" -> PaintNames(stage); else -> TwoRiders(stage) }
    @Composable
    override fun Repair(stage: Stage, bug: String) = Mend(stage, bug)
    @Composable
    override fun Play(stage: Stage) = QuietOwl(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty)
    @Composable
    override fun Ask(stage: Stage, problem: Problem) = AskOne(stage, problem as Ask2, posed = true) { stage.done() }
    @Composable
    override fun Prove(stage: Stage) = ProveIt(stage)
}
