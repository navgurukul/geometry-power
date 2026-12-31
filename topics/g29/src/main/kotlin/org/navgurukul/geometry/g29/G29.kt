package org.navgurukul.geometry.g29

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.core.learn.Approach
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.Topic
import org.navgurukul.geometry.core.learn.TopicInfo
import org.navgurukul.geometry.core.learn.Trait
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.min
import kotlin.random.Random

/** "Just touching": where a straight line only touches a circle, and which way things go when a circle lets go of them. Design and evidence: docs/topics/g29-touch.md. */
object G29 : Topic {
    override val info = TopicInfo("g29", "Just touching", "Circles", listOf("g27", "g28"), listOf(
        Approach("let-go", "Let go", setOf(Trait.HANDS, Trait.PREDICT, Trait.DISCOVER), 5, 1..3),
        Approach("same-story", "Same story?", setOf(Trait.COMPARE, Trait.PREDICT, Trait.EXPLAIN), 4, 1..2),
        Approach("lens", "Look closer", setOf(Trait.SEE, Trait.HANDS, Trait.EXPLAIN), 4, 1..4),
        Approach("pot-stand", "Where does the pot lean?", setOf(Trait.PLAY, Trait.HANDS, Trait.DISCOVER), 4, 2..3),
        Approach("tea-huts", "Fifteen degrees a hut", setOf(Trait.STORY, Trait.GUIDED, Trait.EXPLAIN), 5, 3..4),
        Approach("exactly-where", "Exactly where?", setOf(Trait.MAKE, Trait.DISCOVER), 5, 3..4)), Bug.ALL, looks = mapOf("small" to Bug.NEAR, "unmarked" to Bug.ANY))
    override val hook = "You spin a wet umbrella. One drop lets go at the edge. From above, does it fly straight out, go on round, or neither?"
    override val words = "tangent, point of contact, touching line, equal tangents, tangent and radius, chord, alternate segment, tangent chord angle, circle theorems, incircle, sparsh rekha"
    override val can = "You can tell where a straight line just touches a circle, and which way things go when a circle lets go."

    @Composable override fun Poster(modifier: Modifier) = Shower(modifier)
    @Composable override fun Teach(stage: Stage, approach: String) = when (approach) { "same-story" -> StoryWay(stage); "lens" -> LensWay(stage); "pot-stand" -> PotWay(stage); "tea-huts" -> HutsWay(stage); "exactly-where" -> WhereWay(stage); else -> LetGoWay(stage) }
    @Composable override fun Repair(stage: Stage, bug: String) = Mend(stage, bug)
    @Composable override fun Play(stage: Stage) = Game(stage)
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Make.near(rng, difficulty, world)
    @Composable override fun Ask(stage: Stage, problem: Problem) = AskView(stage, problem as Q) { stage.done(Keep.ask(problem)) }
    @Composable override fun Prove(stage: Stage) = Proving(stage)
}

/** An umbrella turns slowly in the rain. Its drops leave together, again and again, and make growing rings. */
@Composable
private fun Shower(modifier: Modifier) { val k = rememberKit(); val still = LocalStill.current; val awake = rememberAwake(); var clock by remember { mutableDoubleStateOf(2.2) }
    val t by rememberFrames(!still, awake) { dt -> clock += dt }
    Box(modifier.clipToBounds().wakes(awake)) { Stones(); Canvas(Modifier.matchParentSize()) { t; val c = Offset(size.width * 0.5f, size.height * 0.5f); val u = min(size.width, size.height) * 0.205f; val v = View(c, u); val each = 2.4; val spin = 30.0
        // Every ring left the rim when the ribs stood where they stood then.
        for (n in 0..2) { val age = clock % each + n * each; val s = age * 0.52; if (s > 3.4) continue; val a = (clock - age) * spin + 11; val fade = (1 - s / 3.4).toFloat(); drawCircle(Hue.path.copy(alpha = 0.30f * fade), v.px(Touch.ring(s)), c, style = k.flat(1.6f)); for (i in 0..7) { val f = Throw(a + 45 * i, 1); rod(k, v.at(f.tip), v.at(f.at(s)), Hue.path.copy(alpha = 0.34f * fade), 2f); val p = v.at(f.at(s)); drawCircle(Color.White.copy(alpha = 0.9f * fade), 5.2f * k.d, p); drawCircle(Hue.path.copy(alpha = 0.25f + 0.75f * fade), 4f * k.d, p) } }
        umbrella(k, c, u, clock * spin + 11 - 360 * (clock * spin / 360).toInt(), gold = false) } } }

/** What goes into the Rule Book. The example is always something that was just done. */
internal object Keep {
    private const val SQUARE = "A line that just touches a circle is square to the spoke at that place."
    private const val TANGENT = "A tangent meets a circle once and does not go in. It is square to the radius there."
    private const val TWO = "From a point outside, two lines just touch a circle. Both are equally long."
    private const val HALF = "Between a tangent and a chord, the corner is half of the arc."
    fun letGo(depth: Int) = when { depth <= 1 -> Keepsake("When a circle lets go, a thing flies on dead straight, square to the spoke that held it.", "path ⟂ spoke", "Eight drops left the umbrella at once and made a growing ring."); depth == 2 -> Keepsake(TWO, "XA = XB", "Two ribs could wet the same friend, one for ↺ and one for ↻. Folded over, the two paths were equal."); else -> Keepsake(HALF, "corner = arc ÷ 2", "I leaned a cane at T. The second bead ran round twice as far as the lean.") }
    fun story(depth: Int) = Keepsake("What a circle lets go of goes straight on, the way it was going.", "path ⟂ spoke", if (depth <= 1) "Water, a ball and a toy train all left the same picture." else "Train and ball went straight. The scooter still steered, so it went round.")
    fun lens(depth: Int) = when { depth <= 2 -> Keepsake("Compare the spoke with the way from the centre to the line. Shorter cuts, longer misses, equal touches.", "d = r", "Under the lens, the wire just touched only at exactly 5 mm."); else -> Keepsake(TANGENT, "OT ⟂ tangent", "At a slant the wire had a spot nearer than T, so it went in. Only square did it just touch.") }
    fun pot(depth: Int) = Keepsake("From each corner both ways to the touching places are equally long.", if (depth <= 2) "" else "x = (a + b − c) ÷ 2", if (depth <= 2) "The pot fitted only when the two pieces matched at all three corners." else "Out and back always made the same sum, so half of it closed the ring.")
    fun huts(depth: Int) = Keepsake(HALF, "corner = arc ÷ 2", if (depth <= 3) "Each hut round the lake was 30° of shore and 15° of turn." else "Hut 8 was 240° of shore away: a turn of 120°.")
    fun where(depth: Int) = Keepsake("To find where a line from X just touches, draw the circle on OX. It crosses at both places.", "OA ⟂ XA, XA = XB", if (depth <= 3) "By eye I only came near. The ring from O to X gave the exact places." else "A sliding square corner drew the ring from O to X.")
    /** [elder]: who was kept dry in a yard that was won, or null when none was. */
    fun game(level: Int, elder: String? = null) = when { level >= 7 -> Keepsake(TWO, "XA = XB", "I set up a yard of my own, and the phone counted its plans."); level == 6 -> Keepsake(TWO, "XA = XB", "One friend stood where two paths crossed, equally far along both."); else -> Keepsake("From a friend two lines just touch the umbrella: one for each way round.", "path ⟂ rib", if (elder != null) "When ${called(elder)} stood in one of them, I looked at the other." else "The rib that pointed at a friend never wetted that friend.") }
    fun table(t: Table, gap: Boolean) = if (gap) Keepsake("From a square corner to a round table: across the square, less one spoke.", "√2 r − r", "At ${t.d} cm from the corner on each wall, the edge was about ${nice(t.gap)} cm away.") else Keepsake("Two spokes and two touching walls make a square in a corner.", "", "So a round table that touches the walls ${t.d} cm from the corner is ${t.wide} cm wide.")
    fun frame(f: Frame) = Keepsake("When a circle touches all four bars of a frame, opposite bars have the same sum.", "a + c = b + d", "Bars of ${f.bars[0]}, ${f.bars[1]}, ${f.bars[2]} and ${f.bars[3]} cm: ${f.bars[0]} + ${f.bars[2]} = ${f.bars[1]} + ${f.bars[3]}.")
    fun wind(w: Whirl) = Keepsake("A ball on a string flies off the way it was going, square to the string.", "path ⟂ string", "Going ${sign(w.way)} and let go in the ${WINDS[w.at]}, it flew ${WINDS[w.to]}.")
    fun mend(bug: String) = when (bug) { Bug.OUT -> Keepsake("On the rim a thing moves along the rim, never outwards. Let go, it keeps that way.", "path ⟂ spoke", "The flashes showed the drop going on along its trail."); Bug.BEND -> Keepsake("Nothing remembers a bend. Let go, it goes dead straight.", "", "I cut a coiled hose in three places: three straight jets."); Bug.OTHER -> Keepsake("The two ribs that reach a friend are mirror pictures, one for each way round.", "", "The first rib was for the other spin. Its mirror picture hit.")
        Bug.ANY -> Keepsake("Only a line that just touches is square to the spoke. One that goes in is not.", "OT ⟂ tangent", "The ant got wet between T and Q, and the corner was only 50°."); Bug.NEAR -> Keepsake("Touching has no gap and no slice. Compare the numbers, not the look.", "d = r", "4.9 cm from the centre with a spoke of 5 cm: two beads, 2 cm apart."); Bug.LONG -> Keepsake("The way to the centre lies across from the square corner, so it is longest.", "XT² = OX² − OT²", "Swung down onto OX, the touching thread of 12 ended before the 13.")
        Bug.MIDDLE -> Keepsake("From a corner, both ways to the circle are equal. The middle of a bar has nothing to do with it.", "", "The balloon grew by equal pieces until the third bar stopped it."); else -> Keepsake(HALF, "corner = arc ÷ 2", "I pulled Q in: 80°, 60°, 40°, 20° of arc gave leans of 40°, 30°, 20°, 10°.") }
    fun ask(q: Q): Keepsake = when (val t = q.task) { is Task.Meets -> Keepsake("Compare the spoke with the way from the centre to the line. Shorter cuts, longer misses, equal touches.", "", q.sum); is Task.Fly -> Keepsake("What a circle lets go of flies straight on, square to the spoke that held it.", "path ⟂ spoke", if (t.back) "Running a path backwards showed where it left the rim." else "It kept the way it was going at that moment."); is Task.Wet -> Keepsake("From a point outside, two lines just touch a circle: one for each way round.", "path ⟂ rib", "${t.yard.friends[0].name} got wet from ${q.answer}.")
        is Task.Square -> if (t.part == Task.Part.CHORD) Keepsake("A chord goes in, so it is not square to the spoke. Two spokes and a chord make two equal corners.", "", q.sum) else Keepsake(SQUARE, "OT ⟂ tangent", q.sum); is Task.Pot -> Keepsake("From each corner both ways to the touching places are equally long.", "x = (a + b − c) ÷ 2", q.sum); is Task.Far -> Keepsake("Spoke, tangent and the way to the centre make a right triangle. The way to the centre is longest.", "XT² = OX² − OT²", q.sum)
        is Task.Lean -> if (t.far) Keepsake("The corner between tangent and chord is as big as the corner across the circle that looks at the same chord.", "∠XTQ = ∠TCQ", q.sum) else Keepsake(HALF, "corner = arc ÷ 2", q.sum); is Task.Proof -> Keepsake("Draw in the spokes: square corners at tangents, and equal corners between two spokes.", "", q.sum) }
}
