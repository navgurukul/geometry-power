package org.navgurukul.geometry.g06

import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.core.learn.Approach
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.Topic
import org.navgurukul.geometry.core.learn.TopicInfo
import org.navgurukul.geometry.core.learn.Trait
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.min
import kotlin.random.Random

/** What makes it a triangle: a shape gets its name from its edge, not its picture. */
object G06 : Topic {
    override val info = TopicInfo("g06", "What makes it a triangle", "Shapes", listOf("g01"), listOf(
        Approach("by-touch", "What is under the cloth?", setOf(Trait.HANDS, Trait.PREDICT, Trait.DISCOVER), 5, 1..2),
        Approach("where-stop", "Where does it stop?", setOf(Trait.SEE, Trait.PREDICT), 3, 1..1),
        Approach("draw-three", "Not that one again", setOf(Trait.MAKE, Trait.PLAY), 4, 1..2),
        Approach("one-thing-wrong", "Two that nearly match", setOf(Trait.COMPARE, Trait.GUIDED, Trait.EXPLAIN), 3, 2..2),
        Approach("go-closer", "The world is not so sharp", setOf(Trait.STORY, Trait.SEE, Trait.DISCOVER), 4, 2..2),
        Approach("fewest-words", "She does exactly what you say", setOf(Trait.PLAY, Trait.EXPLAIN), 5, 3..4)),
        BUGS, prove = 2, looks = mapOf("tilt" to NEEDS_LEVEL, "noBase" to NEEDS_LEVEL, "upsideDown" to NEEDS_LEVEL, "thin" to NEEDS_FAT))
    override val hook = "Could you name something by touching only its edge?"
    override val words = "triangle, 2d shapes, polygon, sides, corners, pentagon, hexagon, octagon, quadrilateral, closed figure, trikon, tribhuj, bahubhuj"
    override val can = "You can name a shape by its edge, however it is turned or stretched, and spot a clever fake."

    @Composable override fun Poster(modifier: Modifier) = HolePoster(modifier)
    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "where-stop" -> WhereStop(stage); "draw-three" -> if (stage.depth > 1) ProveWrong(stage) else DrawThree(stage); "one-thing-wrong" -> OneThingWrong(stage); "go-closer" -> GoCloser(stage); "fewest-words" -> FewestWords(stage); else -> ByTouch(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = Mend(stage, if (bug in BUGS) bug else NEEDS_LEVEL)
    @Composable override fun Play(stage: Stage) = Game(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Makes.any(rng, difficulty)
    @Composable override fun Ask(stage: Stage, problem: Problem) = Question(stage, problem) { stage.done(if (problem is LetterWalk) Keepsake("Name a shape in the order you would 'walk' its corners.", problem.letters.joinToString(" → ")) else Keepsake("Ask the edge: 'closed', 'straight', how many 'sides'?", "closed + straight + ${when (problem) { is CountName -> problem.n; is DrawToOrder -> problem.n; is ThreeLines -> problem.cloth.sides; else -> 3 }} sides")) }
    @Composable override fun Prove(stage: Stage) = Proof(stage)
}

/** A hole goes round something hidden, twice, and the tape prints what it finds. Then it rests. */
@Composable private fun HolePoster(modifier: Modifier) { val still = LocalStill.current; var on by remember { mutableStateOf(!still) }; val t = rememberFrames(on); if (t.value > 11.5f && on) on = false
    val cloth = rememberWeave(Shop.indigo, Shop.motif); val red = rememberWeave(Shop.madder); val e = remember { splinter(250.0).let { x -> val c = x.middle; x.map { spin(it, c, 24.0) - c } } }; val walk = remember { Walk(e).also { it.cling(e.rail.at(0.0), 1.0) } }
    val laid = remember { arrayOfNulls<Pair<Size, Path>>(1) }; val sheet = remember { Path() }; val open = remember { Path() }
    // Drawn as if the smaller side were 300dp, so a small tile shows the same picture, only smaller.
    Canvas(modifier) { val z = min(size.width, size.height) / 300.dp.toPx(); withTransform({ scale(z, z, Offset.Zero) }) { scoped(Size(size.width / z, size.height / z)) { val dp = density; val v = View(Offset(size.width / 2, size.height / 2 - 34 * dp), dp); val l = e.rail.length; val s = if (still) l * 0.72 else l * min(1.0, t.value / 10.5) * 0.999
        walk.go(s - kotlin.math.abs(walk.gone)); val c = v.at(e.rail.at(s)); val r = 50 * dp; val shape = laid[0]?.takeIf { it.first == size }?.second ?: e.path(v).also { laid[0] = size to it }
        wood(Rect(Offset.Zero, size)); patch(shape, red); sheet.rewind(); sheet.fillType = PathFillType.EvenOdd; sheet.addRect(Rect(Offset.Zero, size)); sheet.addOval(Rect(c, r)); drawPath(sheet, cloth)
        // Where it has been, stitched on the cloth.
        val been = e.rail.part(0.0, s).map { v.at(it) }; if (been.size > 1) drawPath(pathOf(been), Shop.chalk.copy(alpha = 0.9f), style = Stroke(3.6f * dp, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8 * dp, 6 * dp)), cap = StrokeCap.Butt, join = StrokeJoin.Miter))
        open.rewind(); open.addOval(Rect(c, r)); clip(open) { wood(Rect(Offset.Zero, size)); patch(shape, red) }
        drawCircle(Shop.brassDark, r + 2 * dp, c, style = Stroke(9 * dp)); drawCircle(Shop.brass, r + 2 * dp, c, style = Stroke(6 * dp)); drawRect(Shop.motif.copy(alpha = 0.7f), Offset(9 * dp, 9 * dp), Size(size.width - 18 * dp, size.height - 18 * dp), style = Stroke(1.6f * dp, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8 * dp, 6 * dp))))
        translate(size.width / 2 - 118 * dp, size.height / 2 + 88 * dp) { scoped(Size(236 * dp, 46 * dp)) { tape(walk.printed, 4) } } } } } }
private fun androidx.compose.ui.graphics.drawscope.DrawScope.clip(p: Path, block: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit) { drawContext.canvas.save(); drawContext.canvas.clipPath(p); block(); drawContext.canvas.restore() }
/** Draws as if the space were [s]. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.scoped(s: Size, block: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit) { val was = drawContext.size; drawContext.size = s; block(); drawContext.size = was }
