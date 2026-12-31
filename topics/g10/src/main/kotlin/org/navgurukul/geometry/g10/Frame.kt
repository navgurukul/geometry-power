package org.navgurukul.geometry.g10

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.MathKeys
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.sans

// What every screen here stands on: words at the top, the scene in all the room there is, and fair tickets to press below.

/** A number stays with its unit. */
internal fun kept(t: String) = t.replace(Regex("(\\d) (cm|km|m)(?![\\p{L}\\d])"), "$1\u00A0$2")
/**
 * [ground] fills the whole screen behind. [say] is the task, in at most two lines, [more] one quieter line. The place for words keeps its height, or the scene would slide away under a finger when a
 * sentence grows: large letters get a third line, and [room] keeps a place for [more] while it is empty.
 */
@Composable
internal fun Fair(say: String, more: String = "", light: Boolean = false, lines: Int = 2, room: Boolean = more.isNotEmpty(), ground: @Composable () -> Unit = { Dawn() }, pad: @Composable ColumnScope.() -> Unit = {}, scene: @Composable BoxWithConstraintsScope.() -> Unit) { val font = LocalDensity.current.fontScale; val ink = if (light) Color(0xFFFFF7EA) else Hue.ink; val glow = if (light) Color(0xFFFFD166) else Hue.glow
    Box(Modifier.fillMaxSize()) { ground()
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 4.dp).heightIn(min = (25 * (if (font > 1.15f) lines + 1 else lines) * font + if (room) 21 * font else 0f).dp).semantics { liveRegion = LiveRegionMode.Polite }) {
                Say(kept(say), style = sans(19.sp, ink, FontWeight.SemiBold), glow = glow); if (more.isNotEmpty()) Say(kept(more), style = sans(16.sp, ink.copy(alpha = 0.84f)), glow = glow) }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), content = scene)
            Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp), Arrangement.spacedBy(9.dp), Alignment.CenterHorizontally, pad) } } }

/** A fair ticket: a paper slip with a bite taken out of each short side. */
internal object TicketShape : Shape { override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline { val r = with(density) { 6.dp.toPx() }; val c = CornerRadius(with(density) { 9.dp.toPx() })
    val body = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), c)) }; val bites = Path().apply { addOval(Rect(Offset(0f, size.height / 2), r)); addOval(Rect(Offset(size.width, size.height / 2), r)) }; return Outline.Generic(Path().apply { op(body, bites, PathOperation.Difference) }) } }

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Tickets(gap: Dp = 6.dp, content: @Composable () -> Unit) = FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(gap, Alignment.CenterHorizontally), Arrangement.spacedBy(8.dp)) { content() }
/** A quieter choice. */
@Composable internal fun Ticket(text: String, on: Boolean = false, enabled: Boolean = true, says: String? = null, wide: Dp = 56.dp, onClick: () -> Unit) = Press(onClick, Modifier.heightIn(min = 50.dp).widthIn(min = wide).let { m -> if (says == null) m else m.semantics { contentDescription = says } }, color = if (on) Color(0xFFFFE08A) else if (enabled) Color(0xFFFFFDF6) else Color(0xFFF1E9DE), shape = TicketShape, border = if (on) Hue.barDark else Hue.ink.copy(alpha = 0.22f), borderWidth = if (on) 2.dp else 1.dp, enabled = enabled) {
    Geo(text, Modifier.padding(horizontal = 15.dp, vertical = 12.dp), sans(17.sp, if (enabled) Hue.ink else Hue.soft.copy(alpha = 0.7f), FontWeight.SemiBold, TextAlign.Center)) }
/** The one main action. */
@Composable internal fun Go(text: String, enabled: Boolean = true, onClick: () -> Unit) = Press(onClick, Modifier.heightIn(min = 52.dp), color = if (enabled) Ella.purple else Color(0xFFD8CFDF), shape = RoundedCornerShape(30.dp), border = null, enabled = enabled) { T(text, display(21.sp, if (enabled) Color.White else Color(0xFF675C72)), Modifier.padding(horizontal = 26.dp, vertical = 12.dp)) }
/** A line of symbols that stands there because of what was done. Not yet [shown], it only keeps its place, so that nothing moves when it comes. */
@Composable internal fun Line(text: String, light: Boolean = false, size: Int = 20, shown: Boolean = true) = Box(Modifier.let { m -> if (shown) m.background(if (light) Color(0x33FFFFFF) else Color(0xFFFFFDF6), RoundedCornerShape(12.dp)).border(1.dp, Hue.ink.copy(alpha = 0.14f), RoundedCornerShape(12.dp)) else m }.padding(horizontal = 16.dp, vertical = 8.dp), Alignment.Center) { Geo(if (shown) text else " ", style = display(size.sp, if (light) Color.White else Hue.ink)) }

/** What the finger can do now, where buttons come later: words to read, not a button that looks switched off. */
@Composable internal fun Cue(text: String, light: Boolean = false) = Box(Modifier.heightIn(min = 50.dp).background(if (light) Color(0x73101C2E) else Color(0x8CFFFDF6), RoundedCornerShape(14.dp)).padding(horizontal = 16.dp, vertical = 8.dp), Alignment.Center) { T(text, sans(17.sp, if (light) Color(0xFFFFF7EA) else Hue.ink, FontWeight.SemiBold, TextAlign.Center)) }
/** Pale words on empty paper, gone with the first stroke. */
@Composable internal fun BoxWithConstraintsScope.Hint(text: String) = T(text, sans(17.sp, Hue.soft, FontWeight.Medium, TextAlign.Center), Modifier.align(Alignment.Center).padding(horizontal = 40.dp))

internal val KEYS = listOf("1 2 3 4 5", "6 7 8 9 0 del")
/** Type one whole number. [unit] stands behind it, and [lead] over it when the number needs a name. */
@Composable internal fun Number(typed: String, onType: (String) -> Unit, unit: String = "°", most: Int = 400, lead: String = "", extra: @Composable () -> Unit = {}, onDone: (Int) -> Unit) { val n = typed.toIntOrNull() ?: 0; if (lead.isNotEmpty()) T(lead, sans(17.sp, Hue.ink, FontWeight.SemiBold, TextAlign.Center))
    Tickets { Slot(typed, unit, true); Go("Done", n in 1..most) { onDone(n) }; extra() }; MathKeys(typed, { onType(it.trimStart('0').take(3)) }, keys = KEYS, max = 3) }
@Composable internal fun Slot(typed: String, unit: String, on: Boolean, says: String = "", onTap: (() -> Unit)? = null) = Press(onTap ?: {}, Modifier.heightIn(min = 52.dp).widthIn(min = 84.dp).semantics { contentDescription = (if (says.isEmpty()) "" else "$says: ") + if (typed.isEmpty()) "nothing written yet" else "you wrote $typed" }, color = Color.White, shape = RoundedCornerShape(12.dp), border = if (on) Ella.purple else Hue.ink.copy(alpha = 0.22f), borderWidth = if (on) 2.5.dp else 1.dp, enabled = onTap != null) { Geo("${typed.ifEmpty { "  " }}$unit", Modifier.padding(horizontal = 12.dp, vertical = 9.dp), display(23.sp, Hue.ink)) }

/** Goes from 0 to 1 once, each time [on] changes; at the end at once when less movement is wanted. */
@Composable internal fun rememberRun(on: Any?, still: Boolean, ms: Int = 900, wait: Int = 0): State<Float> { val t = remember { mutableFloatStateOf(if (still) 1f else 0f) }; val last = remember { arrayOf(on) }
    // Back to the start in the very frame that something new begins, or the end would flash up first.
    if (last[0] != on) { last[0] = on; t.floatValue = if (still) 1f else 0f }
    LaunchedEffect(on) { if (still) { t.floatValue = 1f; return@LaunchedEffect }; t.floatValue = 0f; val s = withFrameNanos { it }; while (t.floatValue < 1f) withFrameNanos { n -> t.floatValue = (((n - s) / 1e6f - wait) / ms).coerceIn(0f, 1f) } }
    return t }

/** Whether the odd side of an isosceles figure, facing its first point, lies level below: the one look everybody knows. */
internal fun isRoof(ps: List<P>) = roof(ps, 0)
/** A figure sat the way this learner's eye needs. At most one in four stands like a roof, because roofs teach that roofs are all there is. Leaned by at least [tilt]. */
internal fun Stage.sit(ps: List<P>, tilt: Double = 0.0): List<P> { val l = pose(); val sat = l.copy(small = 0.0, tilt = maxOf(l.tilt, tilt)).pose(ps, rng); if (ps.size != 3 || !isRoof(sat) || rng.nextInt(4) == 0) return sat; val c = centroid(sat); val by = listOf(68.0, -74.0, 118.0, -127.0, 164.0).random(rng); return sat.map { spin(it, c, by) } }
/** What is told about how it was drawn. */
internal fun looks(ps: List<P>, marked: Double = 1.0, others: Int = 0) = Look.of(ps, marked = marked, others = others)

/** What is kept of a visit. The example is always one the learner has just worked on, with its own numbers. */
internal object Keep {
    const val WORDS = "'Two sides the same': the corners facing them are the same. It works backwards too. From the odd corner, height, middle line and fold line are one."
    private const val RULE = "AB = AC, so ∠B = ∠C"
    /** With the numbers of the bar the learner hung. */
    fun bar(rope: Int, corner: Int) = Keepsake(WORDS, RULE, "ropes $rope and $rope: corners $corner° and $corner°")
    val behind = Keepsake("From behind, a triangle with 'two sides the same' is the same picture. So the corners at its two ends match.", RULE, "left from the front is right from the back")
    /** With the two places where the learner marked the string. */
    fun farm(one: Int, two: Int) = Keepsake("Turn a level round: if the string moves, true level is 'half way' between the two marks. With equal legs that is the middle.", "level = half way between the marks", "marks at $one and $two: level at ${(one + two) / 2}")
    fun across(q: Q) = Keepsake("Each matching corner lies straight 'across' from a matching side. The third corner is the odd one.", RULE, q.sum)
    val drawn = Keepsake("Two sides the same can stand 'any way up'. The odd side need not be at the bottom.", "AB = AC", "a roof, turned, is still two sides the same")
    val pegs = Keepsake("A thread shows it: when it 'swings' from one peg to another, those two sides are the same.", "AB = AC", "of 148 such peg triangles, 24 have a level odd side")
    /** With the learner's own mark. */
    fun train(m: Int, waiting: Boolean = false) = if (waiting) Keepsake("The drone waits at the mark, so there the two matching sides meet. The two far corners 'share' what is left.", "radio at 180° − (180° − mark) ÷ 2", "$m° → ${MarkLaunch(m, true).answer}°") else Keepsake("'Double the angle': run from the mark to the launch, and the run is as long as the way to the lamp.", "launch = 2 × mark", "$m° → ${2 * m}°")
    fun zigzag(z: Zigzag) = Keepsake("In a zigzag of equal sticks each one lands 'wider' than the last, by as much as the corner between the wires.", "stick n lands at n × ${z.wedge}°", (1..z.most).joinToString(", ") { "${z.lands(it)}°" })
    private fun line(example: String) = Keepsake("From the corner where two matching sides meet, the middle line, the square-on line and the halving line are 'one'. With other sides they are three.", "AB = AC: one line", example)
    /** For a question, a proof or a repair: the rule that question stood on. */
    fun of(q: Q): Keepsake = when (q) { is MarkLaunch -> train(q.m, q.waiting); is FromTop -> line(q.sum)
        is Both -> Keepsake("When one part is told, but not which, look at 'both' ways: it may be the odd one or one of the pair.", "AB = AC, or AB = BC, or AC = BC", q.sum)
        is Often -> when (q.says) { Says.THREE_TWO -> Keepsake("Three sides the same is 'also' two sides the same: cover one, and two are left.", "AB = BC = AC, so AB = AC", "60°, 60°, 60°"); Says.MIDDLE -> line(q.sum)
            Says.FOUR -> Keepsake("Three equal sides hold three equal corners. Four equal sides do 'not': the frame can lean.", "AB = BC = CD = DA", "60°, 120°, 60°, 120°"); else -> Keepsake(WORDS, RULE, q.sum) }
        else -> Keepsake(WORDS, RULE, q.sum) }
}
