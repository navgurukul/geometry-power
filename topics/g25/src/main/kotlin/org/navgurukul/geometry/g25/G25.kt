package org.navgurukul.geometry.g25

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Approach
import org.navgurukul.geometry.core.learn.TopicInfo
import org.navgurukul.geometry.core.learn.Trait
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.Topic
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.min
import kotlin.random.Random

/** A circle is every place at one distance from one spot. That one length settles its width and its rim, always a little over three widths. */
object G25 : Topic {
    override val info = TopicInfo("g25", "The same distance all round", "Circles", listOf("g01", "g20"),
        listOf(Approach("warm-ring", "Just warm enough", setOf(Trait.HANDS, Trait.DISCOVER, Trait.PREDICT), 6, 1..2),
            Approach("full-cup", "Don't spill the tea", setOf(Trait.PLAY, Trait.PREDICT, Trait.SEE), 4, 2..3),
            Approach("coin-roll", "Roll it on your phone", setOf(Trait.MAKE, Trait.HANDS, Trait.DISCOVER), 5, 1..3),
            Approach("bangle-call", "Six what?", setOf(Trait.STORY, Trait.GUIDED, Trait.COMPARE), 4, 2..2),
            Approach("six-steps", "Home in six steps", setOf(Trait.EXPLAIN, Trait.DISCOVER), 4, 3..4),
            Approach("one-metre-more", "One metre of extra rope", setOf(Trait.PREDICT, Trait.COMPARE, Trait.EXPLAIN), 4, 3..3)),
        Bug.ALL, prove = 2)
    override val hook = "Three balls just fill a tube, one on another. Which is longer: the tube, or a thread once round it?"
    override val words = "circle, radius, diameter, centre, center, circumference, pi, 22/7, 3.14, chord, bangle size, vritt, trijya, vyas, paridhi"
    override val can = "You can make a circle from one distance, and tell how far it is round from how wide it is."

    @Composable override fun Poster(modifier: Modifier) = FirePoster(modifier)
    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "full-cup" -> CupWay(stage); "coin-roll" -> CoinWay(stage); "bangle-call" -> BangleWay(stage); "six-steps" -> StepsWay(stage); "one-metre-more" -> RopeWay(stage); else -> WarmWay(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = Mend(stage, bug)
    @Composable override fun Play(stage: Stage) = Sowing(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty, world)
    @Composable override fun Ask(stage: Stage, problem: Problem) = AskView(stage, problem as Q) { stage.done(Keep.ask(problem)) }
    @Composable override fun Prove(stage: Stage) = Proving(stage)
}

/** What goes into the Rule Book. The example is always the thing that was just on screen. */
internal object Keep {
    fun ask(q: Q): Keepsake = when (val t = q.task) { is Task.Dots -> Keepsake("A place lies on a circle when it is exactly one radius from the centre. The centre itself does not.", "", "Radius ${t.r} ${t.unit}: only dots ${t.r} ${t.unit} from the centre lie on it.")
        is Task.Rings -> Keepsake("A circle has a centre: one spot that is as far from every place on it.", "", "An oval is smooth too, but parts of it lie nearer to its middle.")
        is Task.Wide -> Keepsake("The diameter goes through the centre. It is two radii long.", "d = 2r", "${nice(2 * t.r)} ${t.unit} right across, ${nice(t.r)} ${t.unit} from the centre.")
        is Task.Apart -> Keepsake("Two places on a circle can be a whole diameter apart, and no more.", "d = 2r", "With radius ${t.r} ${t.unit} the most is ${2 * t.r} ${t.unit}.")
        is Task.Share -> Keepsake("A part of the rim is that share of once round.", "C = πd", "${t.k} of ${t.n} gaps on a wheel ${t.w} cm across: ${q.answer} cm.")
        is Task.Wider, is Task.Rope -> Keepsake("Make a circle wider, and its rim grows by π times the extra, however big it was.", "ΔC = πΔd", "${q.rule} ${q.unit}")
        else -> Keepsake("Once round a circle is π of its diameters, a little over 3.", "C = πd = 2πr", "${q.rule} ${q.unit}") }
    /** After a repair: what gave the wrong rule away. */
    fun mend(bug: String): Keepsake = when (bug) { Bug.OVAL -> Keepsake("A smooth ring is a circle only if every place on it is as far from the centre.", "", "On the oval bench there was no good place for the fire.")
        Bug.INSIDE -> Keepsake("On a circle means on its line. The centre and the inside are not on it.", "", "Three people sat on the line, each 1.5 m from the fire.")
        Bug.SPOKE -> Keepsake("The radius goes from the centre to the rim. The diameter goes right across: two of them.", "C = πd = 2πr", "After radius × π the mark was only on top: half a turn.")
        Bug.ACROSS -> Keepsake("The diameter goes through the centre. Every other line across is shorter.", "d = 2r", "The line grew until it met the centre.")
        Bug.CHORD -> Keepsake("The diameter is a chord too, the longest one.", "d = 2r", "By the fire: 1.5 m from the centre each, and 3 m apart.")
        Bug.TWICE -> Keepsake("Across and back is 2 widths. Round the rim is more: π widths.", "C = πd", "A ribbon of 2 widths left the drum partly bare.")
        Bug.THREE -> Keepsake("Once round is a little more than 3 widths.", "π = 3.14159…", "With spots 3 widths apart, the seeds came later and later.")
        else -> Keepsake("Make a circle wider, and its rim grows by π times the extra width.", "ΔC = πΔd", "The wider cake needed more than 3 times the extra width in ribbon.") }
}

/** Night. People come in out of the dark, one after another, and sit where it is just warm. */
@Composable
private fun FirePoster(modifier: Modifier) { val k = rememberKit(); val still = LocalStill.current; val awake = rememberAwake(); val t by rememberFrames(!still, awake); val people = remember { People.some(Random(3), 14) }; val glow = remember { arrayOfNulls<Glow>(1) }
    Canvas(modifier.clipToBounds().wakes(awake)) { val c = Offset(size.width * 0.52f, size.height * 0.52f); val r = min(size.width, size.height) * 0.37f; val g = glow[0]?.takeIf { it.at == c } ?: Glow(c, r * 2.1f, size).also { glow[0] = it }; nightGround(k, g)
        // Twenty seconds: all have come after nine, they sit, and slip away again.
        val at = if (still) 12f else (t + 5f) % 22f; val n = 14; bow(c, r, 40.0, 360.0 * ease(part(at, 9.5f, 11.5f)) * (1 - part(at, 18f, 19f)), Hue.gold.copy(alpha = 0.55f * (1 - part(at, 18f, 19f))), k.pen(3f)); fire(k, c, r * 0.20f, if (still) 0f else t)
        for (i in 0 until n) { val j = (i * 5) % n; val come = ease(part(at, j * 0.55f, j * 0.55f + 2f)); val go = ease(part(at, 18.5f + (j % 4) * 0.3f, 20.5f + (j % 4) * 0.3f)); val far = 1.5 + 2.6 * (1 - come) + 2.6 * go; val a = i * 360.0 / n + 12; if (far < 4.05) sitter(k, c.toward(a, (far / 1.5 * r).toFloat()), r * 0.145f, P.polar(1.0, a + 180).dir, people[i], Fire.feel(far), if (still) 0f else t + i) } } }
