package org.navgurukul.geometry.g20

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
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

/** The edge is a length you walk, the inside is rows you fill, and knowing one does not tell you the other. */
object G20 : Topic {
    override val info = TopicInfo("g20", "Around and inside", "Measure", listOf("g06"),
        listOf(
            Approach("fold-corner", "Fold a corner in", setOf(Trait.HANDS, Trait.DISCOVER, Trait.PREDICT), 5, 1..4),
            Approach("rake-rows", "Five at a pull", setOf(Trait.GUIDED, Trait.SEE, Trait.HANDS), 4, 1..2),
            Approach("soft-sides", "Twelve buns", setOf(Trait.PLAY, Trait.COMPARE, Trait.PREDICT), 4, 2..3),
            Approach("one-line", "All the ink you have", setOf(Trait.MAKE, Trait.HANDS, Trait.PREDICT), 5, 1..3),
            Approach("one-question", "Ask her one thing", setOf(Trait.EXPLAIN, Trait.DISCOVER, Trait.COMPARE), 5, 3..4),
            Approach("wrong-bill", "Who wrote this bill?", setOf(Trait.STORY, Trait.EXPLAIN, Trait.COMPARE), 5, 2..3)),
        Bug.ALL, hasGame = true, prove = 2)
    override val hook = "You bite a biscuit. Now there is less of it. Is its edge shorter?"
    override val words = "perimeter, area, boundary, border, fence, square metre, square feet, sq ft, length into breadth, flooring, tiles, all round, how much covers it, parimaap, kshetrafal"
    override val can = "You can tell how far it is round a shape from how much it holds, and find both."

    /** A loop of rods on a canal. Its corners fold in one by one and its sides push in, slowly, and then all goes back. */
    @Composable override fun Poster(modifier: Modifier) { val still = LocalStill.current; val awake = rememberAwake(); val t by rememberFrames(!still, awake); val shape = remember { Path() }; val made = remember { arrayOfNulls<Bank>(1) }
        Canvas(modifier.wakes(awake)) { val u = min(size.width, size.height) / 300f; val s = if (still) 1.6f else t * 0.42f; val i = s.toInt().let { val n = 2 * Tale.moves.size; val k = it % n; if (k < Tale.moves.size) k else n - 1 - k }; val back = (s.toInt() / Tale.moves.size) % 2 == 1; val k = ease(((s % 1f) - 0.35f) / 0.65f).let { if (back) 1 - ease((s % 1f) / 0.65f) else it }
            tale(Tale.moves[i], k, u, t, shape, made.let { m -> if (m[0]?.size == size) m[0]!! else Bank(size, u).also { m[0] = it } }) } }

    /** What the poster shows: where the loop is, and what moves. */
    private object Tale { class Move(cells: Set<At>, val fold: Fold?, val push: Push?) { val ring = Loop.rings(cells).first() }
        val moves: List<Move> = buildList { var c = Loop.box(5, 4); fun fold(x: Int, y: Int) { val f = Loop.folds(c).first { it.cell == At(x, y) }; add(Move(c, f, null)); c = c - f.cell }; fun push(x: Int, y: Int, d: Int) { val p = Loop.pushes(c).first { it.cell == At(x, y) && it.d == d }; add(Move(c, null, p)); c = c - p.cell }; fold(4, 3); push(2, 0, 3); fold(0, 3); fold(4, 0) } }
    /** Water, weed and place, made once for the size of the poster. */
    private class Bank(val size: Size, u: Float) { val canal = Canal(Size(size.width, size.height + 60 * u), size.height + 30 * u, u); val v = V.fit(V.box(5, 4), Rect(Offset.Zero, size).deflate(34 * u), 14.0); val weed = Weed(v, 5, 4) }
    private fun DrawScope.tale(m: Tale.Move, k: Float, u: Float, t: Float, shape: Path, bank: Bank) { canal(bank.canal, u, t); val v = bank.v; val thick = v.u * 0.18f; translate(2 * u * sin(t * 0.6f), 2 * u * sin(t * 0.8f + 1)) { val out = bent(m.ring, m.fold, m.push, k)
        weed(shape.trace(out.map { v.at(it) }), bank.weed, u, squares = false); val n = out.size; for (i in 0 until n) { val a = out[i]; val b = out[(i + 1) % n]; val moving = m.fold != null && (a == mix(m.fold.corner.p, m.fold.far.p, k.toDouble()) || b == mix(m.fold.corner.p, m.fold.far.p, k.toDouble())); if ((a far b) > 0.02) rod(v.at(a), v.at(b), thick, body = if (moving || (a far b) < 0.98) Hue.fresh else Hue.bamboo) }; for (p in out) knot(v.at(p), thick) } }

    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "rake-rows" -> RakeWay(stage); "soft-sides" -> BunWay(stage); "one-line" -> InkWay(stage); "one-question" -> OneWay(stage); "wrong-bill" -> BillWay(stage); else -> FoldWay(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = Mending(stage, if (bug in Bug.ALL) bug else Bug.GROW)
    @Composable override fun Play(stage: Stage) = Crumbs(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty, world)
    @Composable override fun Ask(stage: Stage, problem: Problem) = AskView(stage, problem as Q) { stage.done(Keep.ask(problem)) }
    @Composable override fun Prove(stage: Stage) = Proving(stage)
}
