package org.navgurukul.geometry.g34

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.math.Rat
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.core.learn.Sense
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** What someone answered, and how the figure looked. */
internal class Shot(val given: String, val right: Boolean, val hints: Int, val guess: Double, val look: Look?)

// ------------------------------------------------ words: each made from the numbers of the question

private fun Exact.near() = if (hasPi) "${show()} ≈ ${tidy(toDouble())}" else show()
private fun Body.floorSum() = when (sort) { Sort.BOX, Sort.TENT -> "$a × $b"; Sort.WEDGE -> "$a × $b ÷ 2"; Sort.SLAB -> floor.show(); else -> "π × $a × $a" }
/** The filling of [b] as one line of working. */
internal fun Body.sum(): String = when (sort) { Sort.BALL -> "4 × π × $a × $a × $a ÷ 3"; Sort.BOWL -> "2 × π × $a × $a × $a ÷ 3"; Sort.TENT, Sort.CONE -> "${floorSum()} × $h ÷ 3"; else -> "${floorSum()} × $h" }
internal fun Task.working(q: Q): String = when (this) { is Task.Fill -> "${body.sum()} = ${q.truth!!.near()} $unit"
    is Task.Wrap -> when (body.sort) { Sort.CAN -> "2 × π × ${body.a} × ${body.h}" + (if (ends > 0) " + ${if (ends == 2) "2 × " else ""}π × ${body.a * body.a}" else ""); Sort.TENT -> "4 × ${body.a} × ${body.slope} ÷ 2"; Sort.CONE -> "π × ${body.a} × ${body.slope}"; else -> "4 × π × ${body.a} × ${body.a}" } + " = ${q.truth!!.near()} $unit"
    is Task.Joined -> "${can.filling.show()} ${if (mix == Task.Mix.SCOOPED) "−" else "+"} ${part.filling.show()} = ${q.truth!!.near()} $unit"
    is Task.Deep -> "${from.filling.show()} ÷ ${pot.floor.show()} = ${tidy(q.truth!!.toDouble())} cm"
    is Task.Which -> if (sheet != null) "${ml(rolls(0).let { rolled(it.first.toDouble(), it.second.toDouble()) })} and ${ml(rolls(1).let { rolled(it.first.toDouble(), it.second.toDouble()) })}" else "${left.filling.show()} and ${right.filling.show()} ml" }
private val Task.words get() = when (this) { is Task.Fill -> body.sort.word; is Task.Wrap -> body.sort.word; else -> "solid" }
internal fun Task.ask(): String = when (this) {
    is Task.Fill -> (if (heightHidden) "Only the 'slope' is marked. " else if (body.sort == Sort.SLAB) "Each square is 1 cm². " else if (body.lean != 0) "The tip is not over the middle. " else "") + when { body.sort.pointed && unit == "m³" -> "How much air is inside this tent?"; body.sort == Sort.WEDGE || body.sort == Sort.SLAB || body.sort == Sort.BALL -> "How much is inside this $thing?"; else -> "How much does this $thing hold?" }
    is Task.Wrap -> when (body.sort) { Sort.CAN -> if (ends == 0) "How much paper goes round this $thing, without its two ends?" else if (ends == 1) "Paint the side and bottom of this $thing. How much gets paint?" else "Paint the side, bottom and lid of this $thing. How much gets paint?"
        Sort.TENT -> (if (slopeHidden) "Only the 'upright' is marked. How much cloth for the four sides?" else "How much cloth for the four sides, without a floor?"); Sort.CONE -> (if (slopeHidden) "Only the 'upright' is marked. " else "") + "How much paper makes this party hat?"; else -> "How much skin does this $thing have?" }
    is Task.Which -> if (sheet != null) "Two sheets of the same size, rolled up. Tap the roll that holds more." else if (covered) "Two parcels, with only their sizes. Tap the one that holds more." else "Which one holds more? Tap it."
    is Task.Deep -> if (sunk) "The ${from.sort.word} sinks in. Pull the line to where the water will stand." else "Pour the ${from.sort.word} into the pot. Pull the line to where it will stand."
    is Task.Joined -> if (heightHidden) "Only the 'slope' of the cone is marked. How much ${if (mix == Task.Mix.SCOOPED) "clay is left" else "fits inside"}?" else when (mix) { Task.Mix.SILO -> "A silo: a can with a cone for a roof. How much fits inside?"; Task.Mix.PILL -> "Half a ball with a can on top. How much fits inside?"; Task.Mix.SCOOPED -> "A block of clay with a cone scooped out. How much clay is left?" } }
private fun num(s: String) = s
/** Someone took the pointed one of the two for the bigger. */
private fun Task.Which.misled(given: String): Boolean { val one = if (given == Make.LEFT) left else if (given == Make.RIGHT) right else return false; val other = if (one === left) right else left; return one.sort.pointed && !other.sort.pointed }
internal fun Task.why(q: Q, given: String, right: Boolean): String { val bug = if (right) null else q.bug(given); val got = num(given)
    return when (this) {
        is Task.Fill -> when (bug) { Bug.HALF -> "$got is 'half' of the straight one round it. A point leaves only a 'third'."; Bug.NO -> "$got fills the whole straight ${if (body.sort == Sort.CONE) "can" else "box"} round it. A point leaves only a 'third'."; Bug.SLANT -> "$got comes from the 'slope'. What fills it stands 'upright', ${body.h} tall."
            Bug.SKIN -> "$got is what 'covers' it. This asks what 'fills' it."; Bug.ADDS -> "$got is the lengths added up. What fills it comes in 'layers', not in lengths."; Bug.WIDTH -> "$got is for one twice as wide. ${2 * body.a} is all the way 'across', not the reach."
            else -> (if (right) "Yes. " else "It is ${q.answer}. ") + when { heightHidden -> "First the upright: √(${body.slope * body.slope} − ${body.a.let { if (body.sort == Sort.TENT) it / 2 else it }.let { it * it }}) = ${body.h}."; body.sort.pointed -> "A 'third' of the straight one with the same floor and height."; body.sort == Sort.BALL -> "'Two thirds' of the can it just fits into."; body.sort == Sort.BOWL -> "'Two thirds' of the can it just fits into."; lying -> "Its 'floor' stands at the side now: floor × length."; else -> "Floor ${body.floor.show()}, and ${body.h} layers of it." } }
        is Task.Wrap -> when (bug) { Bug.SKIN -> "$got is what 'fills' it. This asks what 'covers' it."; Bug.SLANT -> "$got comes from the upright. ${if (body.sort == Sort.TENT) "Cloth" else "Paper"} lies along the 'slope', ${body.slope}."
            else -> (if (right) "Yes. " else "It is ${q.answer}. ") + when (body.sort) { Sort.CAN -> if (ends == 0) "Unrolled, it is a sheet: once round × height." else "The side is once round × height. Then ${if (ends == 1) "one round end" else "two round ends"}."; Sort.TENT -> "Four triangles, each ${body.a} wide and ${body.slope} along the slope."; Sort.CONE -> "Opened out, it is a piece of a big circle: π × reach × slope."; else -> "As much as 'four' flat circles just as wide." } }
        is Task.Which -> if (sheet != null) (if (right) "Yes. " else if (bug == Bug.SHEET) "Same tin, not the same rice. " else "Taller, yet it holds less. ") + "The way round counts 'twice'."
            else if (right) (if (q.answer == Make.SAME) "Yes: brim to brim." else "Yes: look at them side by side.") else when { misled(given) -> "The pointed one holds only a 'third' of its straight one."; bug == Bug.TALL -> if (q.answer == Make.SAME) "The taller one has a smaller floor: they hold just as much." else "Taller, but on a smaller floor: it holds less."; else -> if (q.answer == Make.SAME) "They hold just as much." else "Here is what each one holds." }
        is Task.Deep -> when (bug) { Bug.HALF -> "That is for half of a straight one. A cone is worth only a 'third'."; Bug.NO -> "That is for a whole can round the cone. A cone is worth only a 'third'."; else -> (if (right) "Yes. " else "It goes up by ${tidy(q.truth!!.toDouble())} cm. ") + "What the ${from.sort.word} holds, spread over the floor of the pot." }
        is Task.Joined -> when (bug) { Bug.NO -> "$got takes the cone for a whole can. It is only a 'third' of one."; Bug.HALF -> "$got takes the cone for half a can. It is only a 'third' of one."; Bug.SLANT -> "$got takes the slope for the height. The cone is ${part.h} 'upright'."; Bug.SKIN -> "$got is what 'covers' it. This asks what 'fills' it."
            else -> (if (right) "Yes. " else "It is ${q.answer}. ") + if (mix == Task.Mix.SCOOPED) "The whole can, less a cone." else "Two pieces, added up." } } }
internal fun Task.hints(): List<String> = when (this) { is Task.Fill -> if (body.sort.pointed && heightHidden) listOf("Which length stands 'square' on the floor? Find it first.", "Reach, upright and slope make a right triangle.", "Now: straight up, or to a point?") else if (body.sort.pointed) listOf("Which straight box or can just fits round it?", "How much of that is empty?", "Which length stands 'square' on the floor?") else if (body.sort.round && body.sort != Sort.CAN) listOf("Which can does it just fit into?", "Half a ball is worth two cones as wide and as tall.") else listOf("Does it stay just as wide all the way along?", "How much lies in 'one layer' on its floor?", "How many layers are there?")
    is Task.Wrap -> listOf("Paint it, or fill it?", if (body.sort == Sort.CAN) "Unroll the side. What shape is it?" else if (body.sort == Sort.BALL) "How many flat circles would cover it?" else "Which length does the ${if (body.sort == Sort.TENT) "cloth" else "paper"} lie along?")
    is Task.Which -> if (sheet != null) listOf("What if you stood one inside the other?", "Which length counts twice?") else listOf("How much lies in one layer of each?", "How many layers? And does one of them run to a point?")
    is Task.Deep -> listOf("How much does the ${from.sort.word} hold?", "How much makes the pot rise by 1 cm?"); is Task.Joined -> listOf("Could you cut it into two solids you know?", "Add the two, or take one away?", "How much of its can does a cone fill?") }

private fun air(t: Task) = when (t) { is Task.Fill -> if (t.body.sort == Sort.TENT) Air.CAMP else if (t.body.sort == Sort.BALL || t.body.sort == Sort.BOWL) Air.VELVET else if (t.body.sort == Sort.CONE) Air.COUNTER else Air.TABLE; is Task.Wrap -> if (t.body.sort == Sort.CAN) Air.BRICK else if (t.body.sort == Sort.BALL) Air.VELVET else Air.CAMP; is Task.Which -> if (t.sheet != null) Air.BRICK else Air.TOWER; is Task.Deep -> Air.COUNTER; is Task.Joined -> Air.TABLE }
private fun fill(a: Air) = when (a) { Air.CAMP -> Color(0xFF2F7FD6); Air.VELVET -> Glass.CORAL; Air.TABLE -> Color(0xFFF58A1F); Air.BRICK -> Color(0xFFE8C15A); else -> Glass.WATER }

/** One question. Numbers are typed; a level is pulled; two vessels are tapped. Then the figure shows why. */
@Composable internal fun AskOne(stage: Stage, asked: Q, hints: Boolean, onAnswer: (Q, Shot) -> Unit, onEnd: () -> Unit) { val q = remember(asked) { if (asked.kinder != null && !stage.knows("g22")) asked.kinder else asked }; val t = q.task; val air = air(t); val sounds = LocalSounds.current; val look = remember(q) { stage.pose() }; var shot by remember(q) { mutableStateOf<Shot?>(null) }; var open by remember(q) { mutableIntStateOf(0) }; var typed by remember(q) { mutableStateOf("") }; var odd by remember(q) { mutableStateOf(false) }; var line by remember(q) { mutableDoubleStateOf(((t as? Task.Deep)?.had ?: 0).toDouble()) }; var drawn by remember(q) { mutableStateOf<Look?>(null) }
    val run = rememberRun(shot, stage.still, 1500); val all = remember(q) { t.hints() }
    fun answer(given: String, right: Boolean, guess: Double = 0.0) { if (shot != null) return; shot = Shot(given, right, open, guess, drawn); if (right) sounds.good() else sounds.thud(); onAnswer(q, shot!!) }
    val s = shot; val say = if (s != null) t.why(q, s.given, s.right) else if (odd) "I cannot read that number yet. Write it with digits, π, a point or /." else if (open > 0) all[open - 1] else t.ask()
    val more = if (hints && open < all.size) (if (open == 0) "Hint" else "Next hint") else null
    Place(say, air, high = if (t is Task.Which || t is Task.Deep) 134 else KEYS_HIGH, pad = {
        if (s != null) { Sum(t.working(q), air, size = 18); Go("Go on") { onEnd() } }
        else when (t) { is Task.Which -> { if (more != null) Soft(more, air) { open++ }; Reach { Soft("The same", air) { answer(Make.SAME, q.answer == Make.SAME, 1 / 3.0) } } }
            is Task.Deep -> Reach { if (more != null) Soft(more, air) { open++ }; Soft("−", air, enabled = line > t.had, says = "Half a cm lower") { line = max(t.had.toDouble(), line - 0.5) }; Soft("+", air, enabled = line < t.pot.h, says = "Half a cm higher") { line = min(t.pot.h.toDouble(), line + 0.5) }; Go("There", line > t.had) { val rise = Exact.of(Rat.of(((line - t.had) * 2).roundToInt(), 2)).show(); answer(rise, rise == q.answer, 1.0 / (2 * (t.pot.h - t.had))) } }
            else -> Keys(typed, air, when (t) { is Task.Fill -> t.unit; is Task.Wrap -> t.unit; is Task.Joined -> t.unit; else -> "" }, { typed = it; odd = false }, more, { open++ }) { val (said, given) = q.read(typed); if (said == Q.Said.UNREAD) odd = true else answer(given, said == Q.Said.RIGHT) } } }) {
        when (t) { is Task.Which -> Two(t, stage, look, air, s, run.value, { drawn = it }) { side -> answer(side, side == q.answer, 1 / 3.0) }; is Task.Deep -> Rise(t, q, air, s, run.value, line, { drawn = it }) { if (s == null) line = it }; else -> Figure(t, look, air, s != null, run.value) { drawn = it } } } }

/** A box, can, tent, cone or ball in some pose, with its sizes. Once answered, it fills up or gets its coat, inside the straight one it is a third (or two thirds) of. */
@Composable internal fun Figure(t: Task, look: Look, air: Air, told: Boolean, p: Float, onLook: (Look) -> Unit) = BoxWithConstraints(Modifier.fillMaxSize()) { val box = constraints.box(); val u = px(); val pen = remember { Pen() }; val geo = rememberGeo()
    val turn = 14 + 46 * look.tilt; val lift = if (t is Task.Fill && t.down) 26.0 else if (t is Task.Fill && t.body.sort == Sort.WEDGE && !t.lying) 34.0 else 12 + 18 * (1 - look.thin).coerceIn(0.0, 1.0)
    val parts = remember(t) { parts(t, turn) }; val pts = remember(t) { parts.flatMap { (b, l) -> b.rim3().map(l::at) } }
    val see = remember(t, box) { val m = 46 * u; val room = Rect(m, 26 * u, box.width - m, box.height - 30 * u); val s = (1 - 0.38 * look.small).toFloat(); fitted(pts, Rect(room.center - Offset(room.width, room.height) * (s / 2), Size(room.width * s, room.height * s)), turn, lift) }
    remember(see) { onLook(sight(see, pts, box)); 0 }
    val says = when (t) { is Task.Fill -> "${t.thing}: ${t.body.told(t.width, t.heightHidden)}"; is Task.Wrap -> "${t.thing}: ${t.body.told(false, false, t.slopeHidden)}"; is Task.Joined -> "A can ${t.can.a} from the middle to the rim and ${t.can.h} tall, with ${if (t.part.sort == Sort.CONE) "a cone, ${if (t.heightHidden) "slope ${t.part.slope}" else "${t.part.h} upright"}" else "half a ball just as wide"}"; else -> "" }
    Canvas(Modifier.fillMaxSize().semantics { contentDescription = says }) { val f = fill(air); val ink = air.ink; shadow(see, V3(0.0, 0.0, pts.minOf { it.z }), parts.maxOf { (b, _) -> if (b.sort.round) b.a * 0.95 else maxOf(b.a, b.b) * 0.56 }, Color(0x33100408)); val notes = ArrayList<Note>(); val up = air.hot
        when (t) { is Task.Fill -> { val (b, l) = parts[0]; body(see, l, b, if (told) p.toDouble() else 0.0, f, ink, pen, fromTip = t.down)
                if (told && (b.sort.pointed || b.sort == Sort.BALL || b.sort == Sort.BOWL)) { val a = p * 0.75f; if (b.sort == Sort.TENT) { val g = b.ground(); for (i in 0..3) { edge(see, l.at(V3(g[i].x, g[i].y, 0.0)), l.at(V3(g[i].x, g[i].y, b.h.toDouble())), ink.copy(alpha = a), 1.6f, true); edge(see, l.at(V3(g[i].x, g[i].y, b.h.toDouble())), l.at(V3(g[(i + 1) % 4].x, g[(i + 1) % 4].y, b.h.toDouble())), ink.copy(alpha = a), 1.6f, true) } } else { pen.a.round(see, l, 0.0, b.a.toDouble(), b.tall.toDouble(), b.a.toDouble()); drawPath(pen.a, ink.copy(alpha = a), style = Stroke(1.6f * u, pathEffect = DASHED)) } }
                notes += sizes(see, l, b, ink, t.width, t.heightHidden && !told, upright = up) }
            is Task.Wrap -> { val (b, l) = parts[0]; val a = b.a.toDouble(); val h = b.h.toDouble(); if (told) { when (b.sort) { Sort.CAN -> { side(see, l, 0.0, a, h * p, a, f, pen); if (t.ends == 2 && p > 0.95f) { pen.a.disc(see, l, h, a); drawPath(pen.a, shaded(f, 0.95f)) } }; Sort.CONE -> side(see, l, 0.0, a, h * p, a * (1 - p), f, pen); Sort.BALL -> ball(see.at(l.at(0.0, 0.0, a)), b.a * see.k, f.copy(alpha = p)); else -> body(see, l, b, p.toDouble(), f, ink, pen, strong = 1f) } }; body(see, l, b, 0.0, f, ink, pen); notes += sizes(see, l, b, ink, false, false, upright = up).filter { !(t.slopeHidden && !told && it.text == "${b.slope}" && b.slope != b.a) } }
            is Task.Joined -> { val (b, l) = parts[0]; val (c, m) = parts[1]; if (told) { if (t.mix == Task.Mix.PILL) body(see, m, c, min(1.0, p * 2.0), f, ink, pen) ; body(see, l, b, if (t.mix == Task.Mix.PILL) max(0.0, p * 2.0 - 1) else min(1.0, p * 2.0), f, ink, pen); if (t.mix != Task.Mix.PILL) body(see, m, c, if (t.mix == Task.Mix.SILO) max(0.0, p * 2.0 - 1) else 0.0, f, ink, pen, glass = if (t.mix == Task.Mix.SCOOPED) air.low else Color.White) } else { body(see, m, c, 0.0, f, ink, pen, glass = if (t.mix == Task.Mix.SCOOPED) Color(0xFF402A10) else Color.White); body(see, l, b, 0.0, f, ink, pen, glass = if (t.mix == Task.Mix.SCOOPED) Color(0xFFE08A3C) else Color.White) }
                val top = t.mix != Task.Mix.PILL; notes += sizes(see, m, c, ink, false, t.heightHidden && !told, upright = up).let { n -> if (t.mix == Task.Mix.PILL) emptyList() else if (t.heightHidden) n else n.filter { it.text != "${c.slope}" || c.slope == c.h || c.slope == c.a } }; notes += sizes(see, l, b, ink, false, false, upright = up).let { n -> if (top) n.drop(1) else n } }
            else -> Unit }
        notes(notes, geo, if (air.dark) Color(0xE6202A5E).let { if (air === Air.BRICK) Color(0xE64A1714) else it } else Color(0xE6FFFFFF)) } }
/** The sizes that stand on it, in words. */
private fun Body.told(width: Boolean, noHeight: Boolean, noSlope: Boolean = false): String { val reach = if (width) "${2 * a} across" else "$a from the middle to the rim"; return when (sort) { Sort.BOX -> "$a by $b, $h tall"; Sort.WEDGE -> "a floor with three sides, $a wide and $b deep, and $h long"; Sort.SLAB -> "a floor of squares, and $h tall"; Sort.CAN -> "$reach, $h tall"; Sort.BALL, Sort.BOWL -> reach; Sort.TENT -> "floor $a by $b" + (if (noHeight) "" else ", $h upright") + if (slope > 0 && !noSlope) ", slope $slope" else ""; Sort.CONE -> reach + (if (noHeight) "" else ", $h upright") + if (slope > 0 && !noSlope) ", slope $slope" else "" } }
/** The pieces of a task and how each lies. */
private fun parts(t: Task, turn: Double): List<Pair<Body, Lay>> = when (t) { is Task.Fill -> listOf(t.body to if (t.lying) (if (t.body.sort == Sort.WEDGE) Lay.lying(V3(0.0, 0.0, t.body.b / 3.0), turn - 40) else Lay.lying(V3(0.0, 0.0, t.body.a.toDouble()), turn - 40)) else if (t.down) Lay.over(V3(0.0, 0.0, t.body.h.toDouble())) else Lay()); is Task.Wrap -> listOf(t.body to Lay())
    is Task.Joined -> when (t.mix) { Task.Mix.SILO -> listOf(t.can to Lay(), t.part to Lay(V3(0.0, 0.0, t.can.h.toDouble()))); Task.Mix.PILL -> listOf(t.can to Lay(V3(0.0, 0.0, t.part.a.toDouble())), t.part to Lay()); Task.Mix.SCOOPED -> listOf(t.can to Lay(), t.part to Lay.over(V3(0.0, 0.0, t.can.h.toDouble()))) }; else -> emptyList() }

/** Two vessels on a shelf, drawn to one scale, or two parcels that show only their sizes. Tap the one that holds more. */
@Composable private fun Two(t: Task.Which, stage: Stage, look: Look, air: Air, s: Shot?, p: Float, onLook: (Look) -> Unit, onPick: (String) -> Unit) = BoxWithConstraints(Modifier.fillMaxSize()) { val box = constraints.box(); val u = px(); val pen = remember { Pen() }; val geo = rememberGeo(); val bodies = listOf(t.left, t.right); val floor = box.height * 0.74f; val lift = 14.0
    fun half(i: Int) = if (t.sheet != null) rollReach(t.rolls(i).first.toDouble()) else bodies[i].let { if (it.sort.round) it.a.toDouble() else maxOf(it.a, it.b) * 0.66 }
        fun tall(i: Int) = if (t.sheet != null) t.rolls(i).second.toDouble() else bodies[i].tall.toDouble()
    val k = min(box.width * 0.86f / (2 * (half(0) + half(1)) + 1.2), (floor - 34 * u) / (max(tall(0), tall(1)) + 0.4 * max(half(0), half(1)))).toFloat() * (1 - 0.3f * look.small.toFloat()); val gap = (box.width - 2 * (half(0) + half(1)).toFloat() * k) / 3; val cx = listOf(gap + half(0).toFloat() * k, box.width - gap - half(1).toFloat() * k)
    val see = remember(t, box) { (0..1).map { See(Offset(cx[it], floor), k, if (t.sheet != null || bodies[it].sort.round) 0.0 else 20 + 24 * look.tilt, lift) } }; val shut = t.covered && s == null
    remember(see) { onLook(if (shut) Look() else sight(see[0], if (t.sheet != null) Body(Sort.CAN, max(1, half(0).roundToInt()), h = max(1, tall(0).roundToInt())).rim3() else bodies[0].rim3(), box)); 0 }
    fun size(i: Int): String = if (t.sheet != null) t.rolls(i).let { (r, h) -> "$r round, $h tall" } else bodies[i].let { b -> if (b.sort.round) "reach ${b.a}, ${b.h} tall" else "${b.a} by ${b.b}, ${b.h} tall" }
        val under = floor + max(34f * u, (max(half(0), half(1)) * sin(lift * PI / 180) * k).toFloat() + 16 * u)
    fun name(i: Int) = if (t.sheet != null) "roll" else bodies[i].sort.word
    Canvas(Modifier.fillMaxSize()) { val ink = air.ink; drawRect(if (air === Air.BRICK) Color(0xFF6E4024) else Color(0xFFB87B44), Offset(0f, floor + 10 * u), Size(size.width, size.height)); drawLine(Color(0x59FFF0D0), Offset(0f, floor + 10 * u), Offset(size.width, floor + 10 * u), 2 * u)
        val f = fill(air); val v = (0..1).map { if (t.sheet != null) rolled(t.rolls(it).first.toDouble(), t.rolls(it).second.toDouble()) else bodies[it].filling.toDouble() }
        for (i in 0..1) { val c = cx[i]; if (shut) { val w = min(130 * u, box.width * 0.38f); val h = 120 * u; val o = Offset(size.width * (0.27f + 0.46f * i) - w / 2, floor - h + 8 * u); drawRoundRect(Color(0xFFD9A866), o, Size(w, h), CornerRadius(8 * u)); drawRoundRect(ink, o, Size(w, h), CornerRadius(8 * u), style = Stroke(2 * u)); drawLine(Color(0xFFB0342A), Offset(o.x + w / 2, o.y), Offset(o.x + w / 2, o.y + h), 7 * u); drawLine(Color(0xFFB0342A), Offset(o.x, o.y + h * 0.32f), Offset(o.x + w, o.y + h * 0.32f), 7 * u); val z = Rect(o + Offset(8 * u, h * 0.44f), Size(w - 16 * u, h * 0.48f)); drawRoundRect(Color(0xFFFFFBEF), z.topLeft, z.size, CornerRadius(5 * u)); write(geo, name(i), z.center - Offset(0f, 13 * u), display(17.sp, Color(0xFF38200B))); write(geo, size(i), z.center + Offset(0f, 12 * u), display(15.sp, Color(0xFF38200B))) }
            else { val at = see[i]; shadow(at, V3.O, half(i)); if (t.sheet != null) { val (r, h) = t.rolls(i); roll(at, V3.O, r.toDouble(), h.toDouble(), 1.0, pen, if (s == null) 1f else 0f); if (s != null) { rice(at, V3.O, half(i) * 0.98, 0.0, h * p.toDouble(), pen); roll(at, V3.O, r.toDouble(), h.toDouble(), 1.0, pen, 0.28f, back = false) } } else body(at, Lay(), bodies[i], if (s != null) p.toDouble() else 0.0, f, ink, pen)
                write(geo, size(i), Offset(c.coerceIn(72 * u, size.width - 72 * u), under), display(16.sp, if (air === Air.BRICK) air.ink else Color(0xFF2B1503))) } }
        // What each holds, as two bars to one scale.
        if (s != null) for (i in 0..1) { val w = (size.width * 0.80f * (v[i] / max(v[0], v[1])) * p).toFloat(); val y = under + 18 * u + i * 16 * u; drawRoundRect(Color(0x40000000), Offset(size.width * 0.10f, y), Size(size.width * 0.80f, 11 * u), CornerRadius(5 * u)); drawRoundRect(if (t.sheet != null) RICE else Color(0xFF9FD6FF), Offset(size.width * 0.10f, y), Size(w, 11 * u), CornerRadius(5 * u)) } }
    if (s == null) for (i in 0..1) Spot("The ${if (i == 0) "left" else "right"} ${name(i)}: ${size(i)}", Offset(if (shut) box.width * (0.27f + 0.46f * i) else cx[i], floor - 56 * u), 120.dp) { onPick(if (i == 0) Make.LEFT else Make.RIGHT) } }

/** A straight pot with a scale, and what is poured or sunk into it. The finger pulls the water line to where it will stand. */
@Composable private fun Rise(t: Task.Deep, q: Q, air: Air, s: Shot?, p: Float, line: Double, onLook: (Look) -> Unit, onLine: (Double) -> Unit) = BoxWithConstraints(Modifier.fillMaxSize()) { val box = constraints.box(); val u = px(); val pen = remember { Pen() }; val geo = rememberGeo(); val buzz = rememberBuzz(); val pot = t.pot; val b = t.from; val lift = 13.0; fun half(x: Body) = if (x.sort.round) x.a.toDouble() else maxOf(x.a, x.b) * 0.62
    val hp = half(pot); val hb = half(b)
    val scale = 40 * u; val k = min((box.width * 0.96f - scale) / (2 * hp + 2 * hb + 2.4), (box.height - 40 * u) / (pot.h * cos(lift * PI / 180) + 2 * hp * sin(lift * PI / 180))).toFloat(); val ground = box.height - 14 * u - (hp * sin(lift * PI / 180) * k).toFloat(); val total = (2 * hp + 2 * hb + 2.4).toFloat() * k; val left = (box.width - scale - total) / 2; val turn = if (pot.sort.round) 0.0 else 24.0; val see = See(Offset(left + (2 * hb + 2.4 + hp).toFloat() * k, ground), k, turn, lift); val own = See(Offset(left + hb.toFloat() * k + 6 * u, ground), k, if (b.sort.round) 0.0 else 24.0, lift)
    remember(t) { onLook(sight(own, b.rim3(), box)); 0 }; val cosL = cos(lift * PI / 180); val rise = q.truth!!.toDouble(); val water = t.had + if (s == null) 0.0 else rise * p
    fun toLine(y: Float) = (((ground - y) / (k * cosL)) * 2).roundToInt().coerceIn(2 * t.had, 2 * pot.h) / 2.0
    Canvas(Modifier.fillMaxSize().testTag("line").semantics { contentDescription = "A pot ${if (pot.sort.round) "${pot.a} from the middle to the rim" else "with a floor ${pot.a} by ${pot.b}"}. ${if (t.sunk) "Water stands at ${t.had}." else "It is empty."} Your line is at ${tidy(line)}."; progressBarRangeInfo = ProgressBarRangeInfo(line.toFloat(), t.had.toFloat()..pot.h.toFloat()); setProgress { onLine((it * 2).roundToInt() / 2.0); true } }
        .finger({ if (s == null) { onLine(toLine(it.y)); true } else false }, { at, _ -> val was = line; val now = toLine(at.y); if (now != was) { onLine(now); buzz() } })) { val ink = air.ink; drawRect(Color(0xFFFFF4EC), Offset(0f, ground - 16 * u), Size(size.width, size.height)); shadow(see, V3.O, hp); val f = fill(air)
        val down = b.sort == Sort.CONE && !t.sunk; val lay = if (down) Lay.over(V3(0.0, 0.0, b.h.toDouble())) else Lay(); val away = if (s == null) 0f else p
        if (!t.sunk || s == null) { shadow(own, V3.O, hb * 0.8); body(own, lay, b, if (t.sunk) 0.0 else (1.0 - away).coerceAtLeast(0.0), if (t.sunk) Color(0xFF8A8F98) else f, ink, pen, glass = if (t.sunk) Color(0xFF6D7480) else Color.White, fromTip = down) }
        if (t.sunk && s != null) body(see, Lay(), b, 0.0, f, ink, pen, glass = Color(0xFF4B515B))
        body(see, Lay(), pot, water / pot.h, f, ink, pen, strong = if (t.sunk && s != null) 0.55f else 0.82f)
        // The scale stands on the right side of the pot.
        val x = see.c.x + (hp * k).toFloat(); for (i in 0..pot.h step 1) { val y = ground - i * k * cosL.toFloat(); val long = i % 5 == 0; drawLine(ink.copy(alpha = if (long) 0.95f else 0.5f), Offset(x + 4 * u, y), Offset(x + (if (long) 13 else 9) * u, y), 1.6f * u); if (long) write(geo, "$i", Offset(x + 24 * u, y), display(15.sp, ink)) }
        val y = ground - (line * k * cosL).toFloat(); if (line > t.had || s == null) { drawLine(air.hot, Offset(see.c.x - (hp * k).toFloat() - 8 * u, y), Offset(x + 3 * u, y), 3 * u); ball(Offset(see.c.x - (hp * k).toFloat() - 8 * u, y), 10 * u, Glass.BRASS)
            // What the line says, so that nobody has to count the small marks.
            if (line > t.had) notes(listOf(Note(tidy(line), Offset(see.c.x - (hp * k * 0.5).toFloat(), y), Offset(0f, -1f), air.hot, 18, 5f)), geo, Color(0xF2FFFFFF)) }
        val notes = ArrayList<Note>(); if (!t.sunk || s == null) notes += sizes(own, lay, b, ink, false, false, upright = air.hot); notes += sizes(see, Lay(), pot, ink, false, false, height = false).let { n -> if (pot.sort == Sort.BOX) n.dropLast(1) else n }; notes(notes, geo, Color(0xE6FFFFFF)) } }

@Composable internal fun AskScreen(stage: Stage, q: Q) = AskOne(stage, q, true, { p, s -> stage.answered(p, s.given, s.right, s.hints, s.guess, look = s.look, stage = p.stage) }) { stage.done() }
