package org.navgurukul.geometry.g07

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.flip
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Trait
import org.navgurukul.geometry.core.learn.Approach
import org.navgurukul.geometry.core.learn.TopicInfo
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.Topic
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.cos
import kotlin.random.Random

/** Symmetry: which shapes fit their own hole again after a fold or a turn, and why a parallelogram will not fold in half. */
object G07 : Topic {
    override val info = TopicInfo("g07", "Fold it and see", "Shapes", listOf("g02", "g06"), listOf(
        Approach("corner-home", "Where can this corner land?", setOf(Trait.HANDS, Trait.DISCOVER), 5, 1..3),
        Approach("snip-first", "Snip before you open", setOf(Trait.PREDICT, Trait.MAKE), 4, 1..2),
        Approach("cut-on-fold", "Half a kurta", setOf(Trait.STORY, Trait.MAKE), 4, 1..2),
        Approach("upside-words", "Words that survive", setOf(Trait.PLAY, Trait.SEE), 3, 1..2),
        Approach("spoil-it", "One dot too many", setOf(Trait.COMPARE, Trait.DISCOVER), 4, 2..3),
        Approach("every-try", "Have we tried everything?", setOf(Trait.GUIDED, Trait.EXPLAIN), 5, 3..4)),
        BUGS, prove = 3, looks = mapOf("tilt" to UPRIGHT, "noBase" to UPRIGHT))
    override val hook = "This shape cuts into two equal halves. So why can't you fold it in half?"
    override val words = "symmetry, symmetric, mirror line, fold, matching halves, rotational symmetry, order, pattern, rangoli, butterfly, upside down, samamiti"
    override val can = "You can tell whether a shape folds or turns onto itself, count the ways, and finish one from half."
    @Composable override fun Poster(modifier: Modifier) = FoldingPoster(modifier)
    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "snip-first" -> SnipFirst(stage); "cut-on-fold" -> HalfKurta(stage); "upside-words" -> UpsideWords(stage); "spoil-it" -> SpoilIt(stage); "every-try" -> EveryTry(stage); else -> CornerHome(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = Mend(stage, bug)
    @Composable override fun Play(stage: Stage) = GateGame(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Makes.any(rng, difficulty, world)
    @Composable override fun Ask(stage: Stage, problem: Problem) = Question(stage, problem) { stage.done() }
    @Composable override fun Prove(stage: Stage) = Proof(stage)
}

/** The leaning shape in two poses, for wide and for tall frames: its corners, the crease that lays A on C, and all the room it needs folded and open. */
private class Folds(turn: Double) { val ps = Shapes.famous.map { spin(it, P.O, turn) }; val crease = halfway(ps[0], ps[2]); val room = ps + ps.filter { it far ps[0] < it far ps[2] }.map { flip(it, crease.first, crease.second) } }
private val WIDE = Folds(-9.0); private val TALL = Folds(48.0)
private fun ease(x: Float) = ((1 - cos(PI * x.coerceIn(0f, 1f))) / 2).toFloat()
/** A blue paper parallelogram folded in half, corner to corner: bare blue on one side, orange hanging out on the other. Now and then it opens and folds again; then it rests, folded. */
@Composable private fun FoldingPoster(modifier: Modifier) { val pens = rememberPens(); val still = LocalStill.current; val awake = rememberAwake(); val t by rememberFrames(!still, awake)
    Canvas(modifier.wakes(awake).semantics { contentDescription = "A paper shape folded in half. Its halves do not match." }) { mat(round = 0.dp); val f = if (size.height > size.width * 1.2f) TALL else WIDE; val p = Plot.fit(f.room, size, size.minDimension * 0.13f)
        // Folded for 3 seconds, opens, lies open for a moment, folds again.
        val s = t % 10f; val k = if (still) 1f else 1 - ease((s - 3f) / 1.4f) + ease((s - 6.2f) / 1.4f)
        with(pens) { drawPath(path(p, f.ps), Cut.sheet.copy(alpha = 0.92f)); folded(p, f.ps, f.crease.first, f.crease.second, f.ps[2], k) } } }
