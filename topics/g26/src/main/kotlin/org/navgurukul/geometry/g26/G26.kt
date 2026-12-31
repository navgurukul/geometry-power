package org.navgurukul.geometry.g26

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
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
import kotlin.math.PI
import kotlin.math.min
import kotlin.random.Random

/** Straighten a round thing and it fills a box, half its rim long and one radius wide; every slice and ring is part of that box. */
object G26 : Topic {
    override val info = TopicInfo("g26", "Unroll a circle", "Circles", listOf("g03", "g21", "g25"),
        listOf(Approach("rope-mat", "Lay the mat straight", setOf(Trait.HANDS, Trait.DISCOVER, Trait.PREDICT), 6, 1..3),
            Approach("night-coil", "Where is the spark at 2 o'clock?", setOf(Trait.STORY, Trait.PREDICT, Trait.SEE), 4, 1..3),
            Approach("two-witnesses", "Which box do you believe?", setOf(Trait.COMPARE, Trait.EXPLAIN, Trait.HANDS), 5, 3..4),
            Approach("draw-double", "Twice as much, by eye", setOf(Trait.MAKE, Trait.PREDICT), 4, 1..2),
            Approach("turn-paint", "Turn the phone and it paints", setOf(Trait.HANDS, Trait.DISCOVER, Trait.PLAY), 5, 2..3),
            Approach("what-share", "What share is it?", setOf(Trait.GUIDED, Trait.COMPARE), 5, 2..3)),
        Bug.ALL, prove = 3)
    override val hook = "A mosquito coil burns evenly from 10 at night to 6 in the morning, from the outside in. When is the spark half-way to the middle?"
    override val words = "area of circle, pi r squared, pi, circle, round, radius, sector, arc, arc length, semicircle, half circle, quarter circle, ring, annulus, pizza slice, washer, circle area, vritt ka kshetrafal"
    override val can = "You can find how much any circle, slice or ring covers, and say why."

    @Composable override fun Poster(modifier: Modifier) = MatPoster(modifier)
    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "night-coil" -> NightWay(stage); "two-witnesses" -> WitnessWay(stage); "draw-double" -> DoughWay(stage); "turn-paint" -> BrushWay(stage); "what-share" -> ShareWay(stage); else -> MatWay(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = Mend(stage, bug)
    @Composable override fun Play(stage: Stage) = Pookalam(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty, world)
    @Composable override fun Ask(stage: Stage, problem: Problem) = AskView(stage, problem as Q) { stage.done(Keep.ask(problem)) }
    @Composable override fun Prove(stage: Stage) = Proving(stage)
}

/** A mat of ropes that lays itself out in a box, and rolls itself up again, turned a little further each time. */
@Composable
private fun MatPoster(modifier: Modifier) { val still = LocalStill.current; val awake = rememberAwake(); val t by rememberFrames(!still, awake); val p = rememberPens(); val mats = remember { List(3) { Unrolled(0.0, 1.0, 20.0 + 65 * it, 360.0, 5) } }
    Canvas(modifier.clipToBounds()) { drawRect(YARD); val d = p.d; val u = min(size.width / 3.55f, size.height / 3.75f); val c = Offset(size.width / 2, size.height / 2 - 0.62f * u); val box = Box2(Offset(size.width / 2 - PI.toFloat() * u / 2, c.y + 1.26f * u), true)
        // Eight seconds a round: a mat, it opens, rests as a box, closes. After twelve quiet seconds time stops, and that is while it lies there as a box.
        val at = if (still) 4f else t % 8f; val run = if (at < 5f) part(at, 0.4f, 3.7f) else 1 - part(at, 5.4f, 7.8f); val un = mats[if (still) 0 else (t / 8f).toInt() % 3]
        drawRect(Hue.benchDark, box.corner - Offset(0.05f * u, 0.05f * u), Size((PI.toFloat() + 0.1f) * u, 1.1f * u)); drawRect(Hue.bench, box.corner, Size(PI.toFloat() * u, u)); for (i in 1..3) drawLine(Hue.chalk.copy(alpha = 0.5f), box.corner + Offset(i * u, 0f), box.corner + Offset(i * u, u), 1.5f * d)
        drawCircle(Color(0x26402A10), u, c); drawCircle(Hue.rim.copy(alpha = 0.55f), u, c, style = Stroke(2 * d, pathEffect = p.long)); unroll(p, un, c, box, u, run, calm = true)
        val e = part(run, 0.9f, 1f); if (e > 0) for (y in listOf(0f, u)) drawLine(Hue.rim.copy(alpha = e), box.corner + Offset(0f, y), box.corner + Offset(PI.toFloat() * u, y), 3 * d); if (run <= 0f) drawCircle(Hue.rim, u, c, style = Stroke(3 * d)) } }
