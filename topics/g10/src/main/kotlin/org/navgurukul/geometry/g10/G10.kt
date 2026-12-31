package org.navgurukul.geometry.g10

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Approach
import org.navgurukul.geometry.core.learn.TopicInfo
import org.navgurukul.geometry.core.learn.Trait
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.Topic
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** When two sides match, the triangle is the same picture from behind, so the corners facing them match; and matching corners bring back matching sides. */
object G10 : Topic {
    override val info = TopicInfo("g10", "Two sides the same", "Shapes", listOf("g07", "g08"),
        listOf(
            Approach("two-ropes", "Hang it level", setOf(Trait.HANDS, Trait.DISCOVER), 6, 1..3),
            Approach("behind", "Go round the back", setOf(Trait.SEE, Trait.EXPLAIN), 5, 3..4),
            Approach("farm-level", "Is this ground level?", setOf(Trait.STORY, Trait.PREDICT), 5, 2..3),
            Approach("across", "Throw it straight across", setOf(Trait.GUIDED), 4, 2..2),
            Approach("draw-odd", "Not that one again", setOf(Trait.MAKE), 4, 1..3),
            Approach("no-match", "Nobody makes a match", setOf(Trait.PLAY, Trait.COMPARE), 4, 1..2)),
        Bug.ALL, hasGame = true, prove = 2, looks = mapOf("tilt" to Bug.ROOF, "noBase" to Bug.BOTTOM, "upsideDown" to Bug.BOTTOM))
    override val hook = "A bar hangs crooked from one hook on two ropes. With no level and no tape, how do you put it right?"
    override val words = "isosceles, equilateral, equal sides, same sides, two sides the same, base angles, height, altitude, median, fold line, triangle, samdvibahu tribhuj, sambahu tribhuj"
    override val can = "You can tell which corners match when two sides do, and use matching corners to find a length you cannot reach."

    /** The bar on its two ropes. One rope slowly slips through the hook and back; the weighted string always crosses the white dot. */
    @Composable override fun Poster(modifier: Modifier) { val still = LocalStill.current; val awake = rememberAwake(); val t by rememberFrames(!still, awake)
        Box(modifier.clipToBounds()) { Dawn(); Canvas(Modifier.fillMaxSize().wakes(awake)) { val u = min(size.width, size.height) / 300f; val by = 22 * cos(t * 0.5) * (1 - 0.15 * sin(t * 0.21)); val h = Hung(174 + by, 174 - by, 200.0); val hook = Offset(size.width / 2, size.height * 0.5f - 74 * u); val plot = plotAt(hook, 0.92f * u, size.width, size.height); val ps = h.ps.map { spin(it, P.O, 1.6 * sin(t * 1.1)) }; val o = ps.map(plot::at)
            corner(plot, ps[0], ps[1], ps[2], Hue.left, 1); corner(plot, ps[0], ps[2], ps[1], Hue.right, 1); beam(hook, u); plumb(hook, Offset(hook.x, plot.at(h.m).y + 34 * u), u, Hue.soft); rope(o[1], hook, u, (by * u).toFloat()); rope(o[2], hook, u, (-by * u).toFloat()); signBar(o[1], o[2], u); wares(Wares.LANTERN, o[1], o[2], u, (0.05 * sin(t * 1.1)).toFloat()); clip(hook, u) } } }

    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "behind" -> BehindWay(stage); "farm-level" -> LevelWay(stage); "across" -> AcrossWay(stage); "draw-odd" -> DrawWay(stage); "no-match" -> PegWay(stage); else -> HangWay(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = RepairView(stage, bug)
    @Composable override fun Play(stage: Stage) = TrainGame(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty, world)
    @Composable override fun Ask(stage: Stage, problem: Problem) = AskView(stage, problem as Q) { stage.done(Keep.of(problem)) }
    @Composable override fun Prove(stage: Stage) = ProveView(stage)
}
