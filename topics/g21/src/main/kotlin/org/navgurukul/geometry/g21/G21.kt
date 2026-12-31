package org.navgurukul.geometry.g21

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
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
import kotlin.random.Random

/** Any leaning side can be straightened at its middle: a shape covers as much as a straight box, its width half-way up by its height. */
object G21 : Topic {
    override val info = TopicInfo("g21", "Cut, slide, compare", "Measure", listOf("g02", "g20"),
        listOf(Approach("level-ground", "No soil in, none out", setOf(Trait.HANDS, Trait.PREDICT, Trait.DISCOVER), 5, 1..3),
            Approach("stack-frame", "One of these shrinks", setOf(Trait.COMPARE, Trait.PREDICT, Trait.HANDS), 4, 1..3),
            Approach("flags", "Flags from one strip", setOf(Trait.STORY, Trait.MAKE, Trait.SEE), 4, 1..2),
            Approach("just-as-big", "Another, just as big", setOf(Trait.MAKE, Trait.DISCOVER), 4, 1..3),
            Approach("low-door", "How low a door?", setOf(Trait.SEE, Trait.PREDICT, Trait.HANDS), 4, 1..3),
            Approach("three-cuts", "Three people cut one shape", setOf(Trait.COMPARE, Trait.EXPLAIN, Trait.GUIDED), 5, 2..4)),
        Bug.ALL, prove = 3)
    override val hook = "This hill is 3 metres high at one end and 7 at the other. Make it level, with no soil in and none out. How high will it be?"
    override val words = "area, triangle, half base height, parallelogram, trapezium, trapezoid, slanted height, land, field, paint, composite, kshetrafal"
    override val can = "You can find how much any straight-sided shape covers, however it leans, and say why."

    @Composable override fun Poster(modifier: Modifier) = HillPoster(modifier)
    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "stack-frame" -> StackWay(stage); "flags" -> FlagWay(stage); "just-as-big" -> TipWay(stage); "low-door" -> DoorWay(stage); "three-cuts" -> CutWay(stage); else -> LevelWay(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = Mend(stage, bug)
    @Composable override fun Play(stage: Stage) = Bazaar(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty, world)
    @Composable override fun Ask(stage: Stage, problem: Problem) = AskView(stage, problem as Q) { stage.done(Keep.ask(problem)) }
    @Composable override fun Prove(stage: Stage) = Proving(stage)
}

/** A slope that keeps tilting this way and that; its top always turns over into its hollow, and the level never moves. */
@Composable
private fun HillPoster(modifier: Modifier) { val d = LocalDensity.current.density; val still = LocalStill.current; val awake = rememberAwake(); val t by rememberFrames(!still, awake); val hill = remember { Path() }; val wedge = remember { Path() }; val gap = remember { Path() }; val dashes = remember(d) { Dashes(d) }; val far = remember { Path() }
    val sky = remember { Brush.verticalGradient(listOf(Color(0xFFBFE2EE), Color(0xFFFFF0D2))) }; val earth = remember { Brush.verticalGradient(listOf(Color(0xFFA9683C), Color(0xFF6B3D26))) }
    Canvas(modifier.clipToBounds()) { val u = size.width / 10f; val base = size.height; val mid = size.height * 0.40f / u; drawRect(sky); drawCircle(Color(0xFFFFE9A8), 0.7f * u, Offset(size.width * 0.8f, size.height * 0.16f))
        far.rewind(); far.moveTo(0f, base); for (i in 0..20) far.lineTo(size.width * i / 20, size.height * (0.52f - 0.10f * kotlin.math.sin(i * 0.5f) - 0.04f * kotlin.math.sin(i * 1.3f))); far.lineTo(size.width, base); far.close(); drawPath(far, Color(0xFF9CC4A4))
        // One round of eight seconds: the slope tilts, the wedge turns over, it rests.
        val at = if (still) 0.42f else (t / 8f) % 1f; val round = if (still) 0 else (t / 8f).toInt(); val tilt = (if (round % 3 == 0) 0.22f else if (round % 3 == 1) 0.36f else 0.29f) * size.height / u * (if (round % 2 == 0) 1 else -1); val k = ease(part(at, 0.30f, 0.62f)); val away = ease(part(at, 0.90f, 1f)); val come = ease(part(at, 0f, 0.14f)); val h = (tilt * come * (1 - away)).toDouble(); val m = mid.toDouble()
        val v = V(Offset(0f, base), u); val spade = P(5.0, m); val hi = if (h > 0) listOf(spade, P(10.0, m), P(10.0, m + h)) else listOf(spade, P(0.0, m), P(0.0, m - h)); val lo = if (h > 0) listOf(P(0.0, 0.0), P(10.0, 0.0), P(10.0, m), spade, P(0.0, m - h)) else listOf(P(0.0, 0.0), P(10.0, 0.0), P(10.0, m + h), spade, P(0.0, m))
        hill.lay(v, lo); drawPath(hill, earth); for (i in 1..3) drawLine(Color(0xFFD49A62).copy(alpha = 0.4f), v.at(0.0, m * (i * 0.2)), v.at(10.0, m * (i * 0.2 + 0.03)), 3 * d)
        gap.lay(v, if (h > 0) listOf(spade, P(0.0, m), P(0.0, m - h)) else listOf(spade, P(10.0, m), P(10.0, m + h))); drawPath(gap, Color.White.copy(alpha = 0.35f)); wedge.lay(v, hi.map { spin(it, spade, (if (h > 0) 180.0 else -180.0) * k) }); sheet(wedge, d, Hue.clay, Hue.clayDark, kotlin.math.sin(Math.PI.toFloat() * k)); drawPath(wedge, Hue.clayLight.copy(alpha = 0.25f), style = Stroke(5 * d, join = StrokeJoin.Round))
        drawLine(Color.White, v.at(0.0, m), v.at(10.0, m), 4 * d); drawLine(Hue.up, v.at(0.0, m), v.at(10.0, m), 2.2f * d, pathEffect = dashes.long); drawCircle(Color.White, 5 * d, v.at(spade)); drawCircle(Hue.ink, 3 * d, v.at(spade))
        for (x in listOf(0f, size.width - 0.55f * u)) { drawRect(Hue.stoneDark, Offset(x, base - ((m + (if (x == 0f) -h else h)) * u).toFloat()), Size(0.55f * u, size.height)); drawLine(Hue.stoneLight, Offset(x, base - ((m + (if (x == 0f) -h else h)) * u).toFloat()), Offset(x + 0.55f * u, base - ((m + (if (x == 0f) -h else h)) * u).toFloat()), 4 * d, StrokeCap.Round) } } }
