package org.navgurukul.geometry.g28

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

/** A corner on the rim is half the piece of rim it looks at. So from every place on one side of a ring the view is the same. */
object G28 : Topic {
    override val info = TopicInfo("g28", "The same view from everywhere", "Circles", listOf("g10", "g25"),
        listOf(Approach("two-nails", "What will the pencil draw?", setOf(Trait.HANDS, Trait.DISCOVER, Trait.PREDICT), 5, 1..3),
            Approach("turn-to-see", "How far must you turn?", setOf(Trait.HANDS, Trait.SEE, Trait.PREDICT), 4, 1..2),
            Approach("paint-the-rim", "What is it looking at?", setOf(Trait.GUIDED, Trait.SEE), 4, 2..3),
            Approach("fair-cut", "Exactly half, no measuring", setOf(Trait.MAKE, Trait.STORY, Trait.COMPARE), 4, 2..3),
            Approach("swell-hoop", "Can one hoop touch all four?", setOf(Trait.PLAY, Trait.COMPARE, Trait.PREDICT), 4, 2..3),
            Approach("why-two", "Why exactly twice?", setOf(Trait.EXPLAIN, Trait.GUIDED), 5, 3..4)),
        Bug.ALL, prove = 2)
    override val hook = "Can two straight sticks draw a perfectly round line?"
    override val words = "circle theorems, angle at the centre, central angle, inscribed angle, angle at the edge, circumference angle, semicircle, same segment, same arc, subtended, cyclic quadrilateral, concyclic, thales, chakriya chaturbhuj"
    override val can = "You can tell how wide something looks from anywhere on a ring, and halve a circle with a sheet of paper."

    @Composable override fun Poster(modifier: Modifier) = NailsPoster(modifier)
    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "turn-to-see" -> TurnWay(stage); "paint-the-rim" -> RimWay(stage); "fair-cut" -> CakeWay(stage); "swell-hoop" -> HoopWay(stage); "why-two" -> WhyWay(stage); else -> NailsWay(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = Mend(stage, bug)
    @Composable override fun Play(stage: Stage) = Game(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty, world)
    @Composable override fun Ask(stage: Stage, problem: Problem) = AskView(stage, problem as Q) { stage.done(Keep.ask(problem)) }
    @Composable override fun Prove(stage: Stage) = Proving(stage)
}

/** What goes into the Rule Book. The example is always something that was just on screen. */
internal object Keep {
    private const val HALF = "A corner on the rim is half the arc it looks at. The corner at the centre is all of it."
    private const val SAME = "Corners on the rim that look at the same arc are equal."
    private const val PAIR = "Four points on a circle: opposite corners make 180°. It works backwards, too."
    fun nails(depth: Int) = when { depth <= 1 -> Keepsake("From everywhere on one side of a ring, two points look equally far apart. From the middle, twice as far.", "∠AOB = 2∠APB", "Two sticks at 60°, two nails: a round line, and 120° at the middle.")
        depth == 2 -> Keepsake(HALF, "∠AOB = 2∠APB", "The sticks stayed at 60° close to a nail; the middle took two of them, 120°."); else -> Keepsake("A corner of 90° draws half a circle. Corners on the two sides of a chord make 180°.", "∠APB + ∠AQB = 180°", "The 60° frame left the ring open, and the 120° frame closed it.") }
    fun turn(depth: Int) = Keepsake(HALF, "∠AOB = 2∠APB", if (depth <= 1) "From three places on the rim I turned the same. In the middle, twice as far." else "On the short side of the rim I had to turn by 180° less the other corner.")
    fun rim(deep: Boolean) = Keepsake("Ask which arc a corner looks at. On the rim it is half of that arc.", "∠APB = ½ arc AB", if (deep) "230° of paint gave 115°, and the other 130° gave 65°." else "100° of paint gave 50°. Past the peg it was 260°, and 130°.")
    fun cake(deep: Boolean) = Keepsake("The arms of a 90° corner on the rim end on a diameter. So any sheet of paper halves a circle.", "∠APB = 90°", if (deep) "Of 60°, 90° and 120° only the square corner cut 50 to 50. Try it with a real plate." else "The paper cut 50 to 50; a 60° corner cut 20 to 80. Try it with a real plate.")
    /** [sets]: the corners that were told by number. */
    fun hoop(sets: List<Posts>) = Keepsake(PAIR, "∠A + ∠C = 180°", if (sets.isNotEmpty()) sets.sortedByDescending { it.fits }.map { it.sizes.joinToString { x -> deg(x) } }.let { (yes, no) -> "$yes fitted one hoop. $no did not." } else "A rectangle and a kite fitted. The leaning box, 70° and 70°, did not.")
    fun why(deep: Boolean) = Keepsake("The twice comes from two triangles of spokes: a, a and b, b. What the rim has once, the centre has twice.", if (deep) "2b − 2a = 2(b − a)" else "2a + 2b = 2(a + b)", "With 180° at the centre, the corner on the rim is 90°.")
    /** [middle]: a lamp hung in the middle, too. */
    fun game(level: Int, middle: Boolean = true) = if (!middle && level < 5) Keepsake("Equal pieces of rim look equally wide from everywhere on the rim, near or far.", "", "Seen from a hook on the wall, every panel was 10° wide.") else Keepsake("The same lamp lights twice as much wall from the rim as from the middle.", "∠AOB = 2∠APB", if (level >= 6) "I set a hall with two lamps for Ella." else if (level == 5) "Two lamps on the wall light all of it when they make 180°." else "One panel took 20° from the middle and 10° from the wall.")
    fun prove(star: Boolean) = if (star) Keepsake("Corners on a ring that look at the whole rim between them make 180°.", "", "The five tips of a star on a ring make 180°, however lopsided it is.") else Keepsake("Outside a ring two lights look closer together than from the ring, inside farther apart.", "", "So one number tells a boat whether it is clear of the rocks.")
    fun mend(bug: String) = when (bug) { Bug.OTHER -> Keepsake(HALF, "∠AOB = 2∠APB", "The corner from the rim fitted into the middle twice."); Bug.SAME -> Keepsake(HALF, "∠AOB = 2∠APB", "55° from the rim left half of the 110° at the middle empty."); Bug.SUM -> Keepsake("The rim corner and the centre corner grow and shrink together. One is always half of the other.", "∠APB = ½∠AOB", "Pulling A and B apart opened both corners.")
        Bug.SMALL -> Keepsake("Ask which arc a corner looks at. From the short side it looks the long way round.", "∠APB = ½ arc AB", "P looked at 260° of paint, so its corner was 130°."); Bug.NEAR -> Keepsake(SAME, "∠APB = ∠AQB", "Three copies, one from close to an end, lay exactly on each other."); Bug.OPP -> Keepsake(PAIR, "∠A + ∠C = 180°", "Laid side by side, the two opposite corners made a straight edge.")
        Bug.THROUGH -> Keepsake("The corner is 90° only when the string goes through the centre. A long string is not enough.", "", "Under the coin, the string missed the middle."); else -> Keepsake(PAIR, "∠B + ∠D = 180°", "The leaning box left one post out. D had to move until B + D was 180°.") }
    fun ask(q: Q): Keepsake = when (val t = q.task) { is Task.Half -> Keepsake(HALF, "∠AOB = 2∠APB", q.sum); is Task.Two -> if (t.across) Keepsake("Corners on the two sides of a chord make 180°.", "∠APB + ∠AQB = 180°", "${deg(t.e)} on one side, ${deg(180 - t.e)} on the other.") else Keepsake(SAME, "∠APB = ∠AQB", "P and Q both had ${deg(t.e)}.")
        is Task.Short -> Keepsake("From the short side a corner looks the long way round. It is half of that.", "∠APB = ½ arc AB", q.sum); is Task.Across -> if (t.hidden) Keepsake("Only a chord through the centre makes 90° on the rim. If nobody says so, you can't tell.", "", "AB was long, but it missed the centre.") else Keepsake("In half a circle the corner on the rim is 90°.", "∠APB = 90°", q.sum)
        is Task.Four -> Keepsake(PAIR, "∠A + ∠C = 180°", q.sum); is Task.Spoke -> Keepsake("Two spokes and a chord make a triangle with two equal corners.", "∠OAB = ∠OBA", q.sum); is Task.Marks -> Keepsake("With even marks, count the gaps a corner looks at. Each is worth half as much on the rim.", "∠P = ½ × gaps × one gap", q.sum) }
}
