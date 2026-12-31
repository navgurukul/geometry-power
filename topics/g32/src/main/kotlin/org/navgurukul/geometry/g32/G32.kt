package org.navgurukul.geometry.g32

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.navgurukul.geometry.core.learn.Approach
import org.navgurukul.geometry.core.learn.TopicInfo
import org.navgurukul.geometry.core.learn.Trait
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.Topic
import kotlin.random.Random

/** A box is a flat sheet whose outer sides have met in pairs. So what is hard to see on the box is plain on the sheet. */
object G32 : Topic {
    override val info = TopicInfo("g32", "Fold it up", "Solids", listOf("g06"),
        listOf(Approach("cut-flat", "Make it lie flat", setOf(Trait.HANDS, Trait.DISCOVER, Trait.PREDICT), 5, 1..3),
            Approach("pinch-corner", "Three make a corner", setOf(Trait.GUIDED, Trait.SEE), 4, 2..3),
            Approach("new-mat", "One nobody has made", setOf(Trait.MAKE, Trait.PLAY, Trait.PREDICT), 4, 1..2),
            Approach("look-full", "Make it look full", setOf(Trait.HANDS, Trait.COMPARE, Trait.PLAY), 5, 1..3),
            Approach("ant-thread", "Pull it tight", setOf(Trait.STORY, Trait.PREDICT, Trait.COMPARE), 5, 2..3),
            Approach("every-corner", "Why never six?", setOf(Trait.EXPLAIN, Trait.DISCOVER), 5, 3..4)),
        Bug.ALL, prove = 3)
    override val hook = "An ant sits at the bottom corner of a brick. Sugar lies at the far top corner. Which way is shortest?"
    override val words = "net of cube, nets, cuboid, box, faces edges vertices, corners, 3D shapes, solids, prism, pyramid, front view, top view, side view, unfold, dice, ghan, ghanabh, shortest path on box"
    override val can = "You can say what a flat sheet folds into, and find the shortest way over a box."

    @Composable override fun Poster(modifier: Modifier) = Living(modifier)
    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "cut-flat" -> CutWay(stage); "pinch-corner" -> PinchWay(stage); "new-mat" -> GridWay(stage); "look-full" -> LookWay(stage); "ant-thread" -> AntWay(stage); else -> WhyWay(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = Mend(stage, bug)
    @Composable override fun Play(stage: Stage) = LanternGame(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty, world)
    @Composable override fun Ask(stage: Stage, problem: Problem) = AskScreen(stage, problem as Q)
    @Composable override fun Prove(stage: Stage) = ProveScreen(stage)
}

/** What goes into the Rule Book. The example is always something that was just on screen. */
internal object Keep {
    fun cut(depth: Int, found: Int = 0) = when (depth) { 1 -> Keepsake("Cut the right seven edges of a closed box, and it lies flat: a 'net'. Every net of it takes seven.", "7 cuts + 5 folds = 12 edges", "Two mats of the same carton, both from seven cuts.")
        2 -> Keepsake("Each cut edge becomes two outer sides, and they meet again when you fold.", "14 sides = 2 × 7 cuts", if (found == 2) "I said which red sides came from one cut, and the box closed that way." else if (found == 1) "I found one pair of red sides that came from one cut." else "I closed the box and saw which red sides came from one cut.")
        else -> Keepsake("The cuts are always one less than the corners, the folds one less than the faces.", "cuts = corners − 1", "A cube took 7 cuts, a box with three-sided ends took 5.") }
    fun pinch(deep: Boolean) = Keepsake("Where three square panels meet on a mat, the two free sides beside that corner are ready to meet.", "1 + 2 = 3 panels: ready", if (deep) "I said which sides meet on two mats, then pinched to see." else "I pinched one mat shut, then said which sides meet on another.")
    fun grid(second: Boolean, kept: List<List<Cell>>) = Keepsake(if (second && kept.any { Shapes.row(it) < 4 }) "A mat can close without four panels in a row. It stays open when two panels want the same place." else "Six joined squares close only when every panel finds a place of its own.", "35 shapes, 11 close", when (kept.size) { 0 -> "Every mat I drew had two panels in one place."; 1 -> "I drew one mat that closes."; else -> "I drew ${kept.size} different mats that close." })
    fun pile(depth: Int, most: Int, now: Int, least: Int = now) = Keepsake("Three photos do not fix the number of crates: one tall stack can show in the front photo and in the side photo.", if (depth == 3) "same photos: $least to $most crates" else "same photos: $most crates or $now", if (depth == 3) (if (now < most) "I built the same three photos with $now crates and with $most." else "I built these photos with $most crates, and $least would do.") else "I took ${most - now} of $most crates away, and no photo changed.")
    fun ant(deep: Boolean) = Keepsake("The shortest walk over a box is a straight line on a flat sheet. Compare the sheets: straight is not enough.", "brick: $NEAR cm, not $WALL cm", if (deep) "For a standing brick the best way goes over the two narrow walls." else "I pulled the thread tight, then laid two faces flat: it was straight.")
    fun why(top: Boolean) = Keepsake("Cuts must reach every corner, hang together, and make no loop. Folds must hold every face.", "edges = (corners − 1) + (faces − 1)", if (top) "A box with six-sided ends: 18 = 11 + 7." else "A square pyramid: 8 = 4 + 4.")
    fun lantern(lit: Int, panels: Int, folds: Int) = Keepsake("When a sheet folds up, its outer sides meet in pairs. Sides that lie far apart on paper can be the same edge of the box.", if (lit == 0) "12 edges = 5 folds + 7 pairs that meet" else "$panels panels, one closed line", if (lit == 0) "I folded $folds times and saw where the gold line broke." else if (lit == 1) "I lit one lantern with a single gold line." else "I lit $lit lanterns, each with a single gold line.")
    fun tray(n: Int) = Keepsake("One flat piece of k panels needs k − 1 folds. All other taped edges must be cut.", "${n + 1} panels, $n folds, $n cuts", "A box with $n walls and no lid took $n cuts.")
    fun ribbon(w: Int, h: Int, c: Int) = Keepsake("Lay the cover of a post flat, and the shortest ribbon round it is a straight line.", "$w across, $h up: $c", "A ribbon once round a $w cm post, climbing $h cm.")
    fun mend(bug: String) = when (bug) {
        Bug.ANY -> Keepsake("Six joined squares do not always close. Two panels may want the same place.", "35 shapes, 11 close", "I moved squares until every panel had its own place.")
        Bug.FOUR -> Keepsake("A mat can close with no four panels in a row.", "2 + 2 + 2 in steps: closes", "I folded the staircase into a box, step by step.")
        Bug.NEAR -> Keepsake("Sides that are near on paper need not meet. Start at a corner where three panels lie.", "pinch at 3 panels", "I pinched a mat and watched which side came to the gold one.")
        Bug.SEEN -> Keepsake("Count what is behind, too. The dashed lines belong to the solid.", "box: 8 corners, 12 edges", "I found the hidden parts of a box.")
        Bug.TWICE -> Keepsake("Two faces share each edge. Counting every face's sides counts each edge twice.", "6 × 4 ÷ 2 = 12", "I joined six loose panels, and 24 sides became 12 edges.")
        Bug.FRONT -> Keepsake("A photo from the front shows only the tallest stack of each column.", "squares in the photo ≤ crates", "I walked round a pile and found more crates behind.")
        Bug.FACE -> Keepsake("Walking along an edge is a detour. The shortest walk crosses the edge at a slant.", "19, 9, 9: $NEAR, not $EDGE", "I slid the bead off the corner until the thread was shortest.")
        else -> Keepsake("A box can be opened in more than one way. Draw the straight line on each sheet and compare.", "19, 9, 9: $NEAR, not $WALL", "I opened a brick in three ways.") }
}
