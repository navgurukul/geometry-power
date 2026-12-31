package org.navgurukul.geometry.g08

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.spin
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
import kotlin.math.sin
import kotlin.random.Random

/** The gap beside any corner of a triangle is exactly filled by the other two, so all three always share one half turn. */
object G08 : Topic {
    override val info = TopicInfo("g08", "Three corners of a triangle", "Shapes", listOf("g04", "g06"),
        listOf(
            Approach("fill-notch", "No gap left", setOf(Trait.HANDS, Trait.DISCOVER), 5, 1..3),
            Approach("phone-turns", "Three turns of the phone", setOf(Trait.PREDICT, Trait.SEE), 4, 1..3),
            Approach("lean-poles", "Two poles that never meet", setOf(Trait.PREDICT, Trait.EXPLAIN), 5, 2..4),
            Approach("one-cut", "Half the glass, half the total?", setOf(Trait.STORY, Trait.COMPARE, Trait.EXPLAIN), 5, 2..4),
            Approach("pick-two", "You pick two. Who picks the third?", setOf(Trait.MAKE, Trait.PLAY), 4, 1..3),
            Approach("trace-one", "One pane at a time", setOf(Trait.SEE, Trait.GUIDED), 5, 3..4)),
        Bug.ALL, hasGame = true, prove = 2, looks = mapOf("small" to Bug.BIGGER))
    override val hook = "Break two corners off a three-sided piece of glass. Will they fill the gap beside the third?"
    override val words = "triangle, angle sum, 180, missing angle, third angle, exterior, outside angle, interior opposite, find x, corners of a triangle, tribhuj, trikon"
    override val can = "You can find any corner of a triangle, inside or outside, from two others, and say why."

    /** A pane on a brass rule. Its top corner wanders, and copies of two corners keep the gap beside the third full. */
    @Composable override fun Poster(modifier: Modifier) { val still = LocalStill.current; val awake = rememberAwake(); val t by rememberFrames(!still, awake)
        Canvas(modifier.background(Hue.bench).wakes(awake)) { val u = min(size.width, size.height) / 330f; daylight(u); val s = t * 0.55; val ps = listOf(P(0.0, 0.0), P(150.0, 0.0), P(62 + 58 * sin(s), 128 + 40 * sin(s * 1.63 + 0.4))).map { spin(it, P.O, LEANS) }
            val v = View.fit(ROOM, Rect(Offset.Zero, size), 14 * u, u * 1.25f); bench(ps, 1, v, u); for ((i, q) in filled(ps, 1).withIndex()) glass(RIMS[i].shard(v.at(ps[1]), q.first, q.second, NOTCH.toFloat() * v.u), if (i == 0) Tint.AMBER else Tint.ROSE, u); tip(v.at(ps[1]), u) } }

    private const val LEANS = 24.0
    /** All that the poster's pane and rule ever cover. */
    private val ROOM = listOf(P(-16.0, -14.0), P(262.0, -14.0), P(120.0, 168.0), P(4.0, 168.0)).map { spin(it, P.O, LEANS) }

    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "phone-turns" -> PhoneWay(stage); "lean-poles" -> PolesWay(stage); "one-cut" -> HalvesWay(stage); "pick-two" -> PickWay(stage); "trace-one" -> TraceWay(stage); else -> NotchWay(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = Mend(stage, if (bug in Bug.ALL) bug else Bug.BIGGER)
    @Composable override fun Play(stage: Stage) = CutToOrder(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty, world)
    @Composable override fun Ask(stage: Stage, problem: Problem) = AskView(stage, problem as Q) { stage.done(Keep.of(problem)) }
    @Composable override fun Prove(stage: Stage) = ProveIt(stage)
}
