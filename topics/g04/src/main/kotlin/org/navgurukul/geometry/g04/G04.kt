package org.navgurukul.geometry.g04

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** A straight line gives every corner and its neighbour the same 180° to share, so where lines meet, a few corners decide all the rest. */
object G04 : Topic {
    override val info = TopicInfo("g04", "When lines cross", "Look", listOf("g01", "g03"),
        listOf(
            Approach("pond", "Two lamps jump", setOf(Trait.HANDS, Trait.SEE, Trait.DISCOVER), 5, 1..2),
            Approach("level-wings", "Bank the plane", setOf(Trait.PREDICT, Trait.HANDS), 4, 1..2),
            Approach("draw-to-order", "Just one square corner", setOf(Trait.MAKE, Trait.DISCOVER), 5, 1..3),
            Approach("finger-trail", "Follow the straight one", setOf(Trait.GUIDED), 4, 2..3),
            Approach("one-is-lying", "One of these is wrong", setOf(Trait.STORY, Trait.COMPARE), 4, 2..3),
            Approach("nobody-measured", "Noticed, then proved", setOf(Trait.EXPLAIN, Trait.STORY), 5, 3..4)),
        Bug.ALL, hasGame = true, prove = 2, looks = mapOf("crowded" to Bug.BENT, "small" to Bug.ARMS))
    override val hook = "Two tight ropes, one post, four corners. Measure one. How many do you know?"
    override val words = "crossing, cross, X, intersecting lines, vertically opposite, opposite angles, linear pair, adjacent, straight line, 180, 360, round a point, missing angle, supplementary, scissors"
    override val can = "You can find every corner where straight lines meet from just a few, say why, and tell when you don't know enough."

    /** Two ropes over a pond at dusk. One swings slowly, and lamps change sides at both its ends. */
    @Composable override fun Poster(modifier: Modifier) { val still = LocalStill.current; val awake = rememberAwake(); val t by rememberFrames(!still, awake)
        Canvas(modifier.background(Hue.dusk).wakes(awake)) { val u = min(size.width, size.height) / 330f; val c = Offset(size.width / 2, size.height / 2); val a = 12.0; val b = 62 + 34 * (1 - cos(t * 0.42)) ; water(c, 134 * u, u, 0f, t)
            for (k in 0 until 36) { val x = 5.0 + 10 * k + 10; val r = (x - a).mod(180.0); val edge = (b - a - r); val far = (x - a).mod(360.0) >= 180; val i = (if (edge > 0) 0 else 1) + if (far) 2 else 0; lamp(Lamp.entries[i], c + ray(x) * (120 * u), u, 1f, ((abs(edge) + 1) / 5).toFloat().coerceIn(0f, 1f).let { if (t == 0f) 1f else it }, sin(t * 3 + k)) }
            for (x in listOf(a, b)) rope(c - ray(x) * (148 * u), c + ray(x) * (148 * u), u); post(c, u); for (x in listOf(a, b, a + 180, b + 180)) { drawCircle(Hue.wood, 7 * u, c + ray(x) * (148 * u)); drawCircle(Hue.woodLight, 4.4f * u, c + ray(x) * (148 * u)) } } }

    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "level-wings" -> WingsWay(stage); "draw-to-order" -> OrderWay(stage); "finger-trail" -> TrailWay(stage); "one-is-lying" -> LyingWay(stage); "nobody-measured" -> ProvedWay(stage); else -> PondWay(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = Mend(stage, bug)
    @Composable override fun Play(stage: Stage) = CutBeforeYouSee(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty, world)
    @Composable override fun Ask(stage: Stage, problem: Problem) = AskView(stage, problem as Quest) { stage.done() }
    @Composable override fun Prove(stage: Stage) = ProveIt(stage)
}
