package org.navgurukul.geometry.g01

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.learn.Approach
import org.navgurukul.geometry.core.learn.TopicInfo
import org.navgurukul.geometry.core.learn.Trait
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.Topic
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.random.Random

/** Two posts are enough: through two points goes one line, it runs on past both, and segments and rays are pieces of it. */
object G01 : Topic {
    override val info = TopicInfo("g01", "Points and straight lines", "Look", emptyList(), listOf(
        Approach("vanish", "Make it disappear", setOf(Trait.DISCOVER, Trait.HANDS, Trait.SEE), 5, 1..2),
        Approach("stop-or-run", "Stop, or run past?", setOf(Trait.GUIDED, Trait.MAKE), 5, 2..3),
        Approach("free-stop", "The tea stall that costs nothing", setOf(Trait.PREDICT, Trait.COMPARE, Trait.STORY), 4, 2..3),
        Approach("edge-eye", "Put your eye to the glass", setOf(Trait.SEE, Trait.PLAY, Trait.PREDICT), 4, 1..2),
        Approach("only-a-picture", "Where is the line, really?", setOf(Trait.EXPLAIN, Trait.COMPARE), 4, 3..3)),
        Bug.all, prove = 2, looks = mapOf("tilt" to Bug.LEVEL))
    override val hook = "How can three poles look like one?"
    override val words = "point, line, segment, ray, straight, in a row, collinear, endpoints, arrow over letters, never ends, shortest way, ruler, fence, bindu, rekha, rekhakhand, kiran"
    override val can = "You can tell a segment, a ray and a line apart, name each one, and check whether points are in a row."

    @Composable override fun Poster(modifier: Modifier) = PlainPoster(modifier)
    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "stop-or-run" -> StopOrRun(stage); "free-stop" -> FreeStop(stage); "edge-eye" -> EdgeEye(stage); "only-a-picture" -> OnlyPicture(stage); else -> Vanish(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = Mend(stage, if (bug in Bug.all) bug else Bug.INK)
    @Composable override fun Play(stage: Stage) = SweetWater(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.any(rng, difficulty, world)
    @Composable override fun Ask(stage: Stage, problem: Problem) = AskOne(stage, problem, "Next") { stage.done() }
    @Composable override fun Prove(stage: Stage) = Proof(stage)
}

/** She walks to and fro on the plain; each time she passes behind the red pole, hers is gone. Then she rests there. */
@Composable private fun PlainPoster(modifier: Modifier) { val still = LocalStill.current; var on by remember { mutableStateOf(!still) }; val t = rememberFrames(on); if (t.value > END && on) on = false; val kept = remember { arrayOfNulls<Vista>(1) }
    Canvas(modifier.clipToBounds()) { val k = min(size.width / 11f, size.height / 13f); val h = size.height * 0.42f; val v = kept[0]?.takeIf { it.w == size.width && it.h == size.height } ?: Vista(size.width, size.height, h, k).also { kept[0] = it }
        val s = if (still || !on) 0.0 else 1.05 * cos(min(t.value, END) / END * 2.5 * PI); val x = if (abs(s) < 0.02) 0.0 else s; sky(v); pole(v, 0.0, Sees.B, Salt.blue, Salt.blueDark); friend(v, x, Sees.C, if (x == 0.0) 0f else t.value * 0.9f); pole(v, x, Sees.C, Salt.sun, Salt.sunDark, 2); pole(v, 0.0, Sees.A, Salt.red, Salt.redDark) } }
private const val END = 11.5f
