package org.navgurukul.geometry.g09

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipPath
import org.navgurukul.geometry.core.geo.P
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

/** Two joined sides open only from folded shut to pulled straight, so the third side lies between their difference and their sum, and grows as the corner opens. */
object G09 : Topic {
    override val info = TopicInfo("g09", "Can three sticks close?", "Shapes", listOf("g02", "g06"),
        listOf(
            Approach("reach", "Why can't it reach?", setOf(Trait.HANDS, Trait.DISCOVER, Trait.SEE), 5, 1..3),
            Approach("overlap", "Lay two on the longest", setOf(Trait.GUIDED, Trait.SEE), 5, 1..2),
            Approach("ring", "Two bends, one ring", setOf(Trait.PREDICT, Trait.DISCOVER, Trait.PLAY), 5, 2..3),
            Approach("trick", "Draw it. I won't look.", setOf(Trait.MAKE, Trait.PLAY, Trait.PREDICT), 4, 1..3),
            Approach("never-drawn", "One of these was never drawn", setOf(Trait.COMPARE, Trait.STORY, Trait.EXPLAIN), 4, 2..3),
            Approach("why-so", "Nobody beats a straight line", setOf(Trait.EXPLAIN), 5, 3..4)),
        Bug.ALL, hasGame = true, prove = 2, looks = mapOf("thin" to Bug.BETWEEN, "tilt" to Bug.NEXT))
    override val hook = "This robot can grab a cup 13 cm away. Why can't it grab one right beside it?"
    override val words = "triangle inequality, three sides, sticks, third side, possible triangle, sum of two sides, longest side, biggest angle, opposite, range, tribhuj, trikon"
    override val can = "You can tell if three lengths will close, how long a missing side could be, and which corner is widest."

    /** The arm goes round over a clean ring in the flour, and the marble beside its shoulder stays where it is. */
    @Composable override fun Poster(modifier: Modifier) { val still = LocalStill.current; val awake = rememberAwake(); val clock = rememberFrames(!still, awake)
        Spacer(modifier.wakes(awake).drawWithCache { val u = min(size.width, size.height) / 360f; val o = Offset(size.width / 2, size.height / 2); val k = 12.6f * u; val all = Rect(Offset.Zero, size); val r = Random(4); val specks = List(90) { (0.8f + 1.4f * r.nextFloat()) * u to Offset(r.nextFloat() * size.width, r.nextFloat() * size.height) }; val ring = ringPath(o, 5 * k, 13 * k)
            onDrawBehind { drawRect(Color(0xFFF7F0E2)); for ((big, at) in specks) drawCircle(Color(0x99DCCBB0), big, at)
            clipPath(ring) { planks(all, u) }; val t = clock.value; val s = t * 0.42; val far = 9.2 + 3.5 * sin(s * 1.7 + 0.5); val th = 38 + s * 57
            fun px(p: P) = o + Offset((p.x * k).toFloat(), -(p.y * k).toFloat())
            marble(px(P.polar(2.9, 235.0)), 9 * u, MARBLES[0], u); marble(px(P.polar(15.2, 128.0)), 9 * u, MARBLES[1], u); arm(o, px(elbowOf(far, th, 9.0, 4.0, 1)), px(P.polar(far, th)), u * 1.12f) } }) }

    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "overlap" -> OverlapWay(stage); "ring" -> RingWay(stage); "trick" -> TrickWay(stage); "never-drawn" -> NeverWay(stage); "why-so" -> WhyWay(stage); else -> ReachWay(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = RepairView(stage, if (bug in Bug.ALL) bug else Bug.ANY)
    @Composable override fun Play(stage: Stage) = GoatGame(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty, world)
    @Composable override fun Ask(stage: Stage, problem: Problem) { val q = problem as Q; AskView(stage, q) { stage.done(Keep.from(q)) } }
    @Composable override fun Prove(stage: Stage) = ProveIt(stage)
}
