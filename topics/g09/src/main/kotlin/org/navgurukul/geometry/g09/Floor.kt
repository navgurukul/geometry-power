package org.navgurukul.geometry.g09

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.MathKeys
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.latest
import org.navgurukul.geometry.kit.sans

// What every scene here stands on: words at the top, the work edge to edge, and buttons in reach. And small shared controls.

/** [say] at the top (and [more], quieter), the [scene] in all the room there is, and [pad] below. [high]: how tall the pad grows here, so that the scene keeps its place and size while buttons come and go. */
@Composable
internal fun Place(say: String, ground: Brush, more: String = "", light: Boolean = false, lines: Int = 2, high: Int = 0, pad: @Composable ColumnScope.() -> Unit = {}, scene: @Composable BoxWithConstraintsScope.() -> Unit) { val font = LocalDensity.current.fontScale; val ink = if (light) Hue.chalk else Hue.ink; val glow = if (light) Color(0xFFFFCF5C) else Hue.tomatoDeep
    Column(Modifier.fillMaxSize().background(ground)) {
        // The words keep their height, so the work does not jump when a sentence grows.
        Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 14.dp).heightIn(min = (25 * lines * font).dp).semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.Center, Alignment.CenterHorizontally) {
            Say(say, style = sans(19.sp, ink, FontWeight.SemiBold, TextAlign.Center), glow = glow); if (more.isNotEmpty()) Say(more, Modifier.padding(top = 2.dp), sans(16.sp, ink.copy(alpha = 0.86f), align = TextAlign.Center), glow) }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), content = scene)
        Column(Modifier.fillMaxWidth().heightIn(min = (high * font).dp).padding(start = 12.dp, end = 12.dp, bottom = 12.dp), Arrangement.spacedBy(9.dp, Alignment.Bottom), Alignment.CenterHorizontally, pad) } }
/** The height of a pad with a row of buttons, and with [sums] rows of sums or [rows] more rows of buttons over it. */
internal fun pad(sums: Int = 0, rows: Int = 0) = 64 + 49 * sums + 61 * rows

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Bar(content: @Composable () -> Unit) = FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) { content() }
/** The one main action. */
@Composable internal fun Go(text: String, enabled: Boolean = true, onClick: () -> Unit) = Press(onClick, Modifier.heightIn(min = 52.dp), color = if (enabled) Ella.purple else Color(0xFFD6CDD9), shape = RoundedCornerShape(30.dp), border = null, enabled = enabled) { T(text, display(21.sp, if (enabled) Color.White else Color(0xFF625867)), Modifier.padding(horizontal = 26.dp, vertical = 11.dp)) }
/** A quieter choice. */
@Composable internal fun Tab(text: String, on: Boolean = false, enabled: Boolean = true, says: String? = null, wide: Dp = 0.dp, onClick: () -> Unit) = Press(onClick, Modifier.heightIn(min = 52.dp).widthIn(min = wide).let { m -> if (says == null) m else m.semantics { contentDescription = says } }, color = if (on) Ella.lilac else Color.White, shape = RoundedCornerShape(18.dp), border = if (on) Ella.purple else Hue.ink.copy(alpha = 0.16f), borderWidth = if (on) 2.5.dp else 1.dp, enabled = enabled) {
    Geo(text, Modifier.padding(horizontal = 15.dp, vertical = 12.dp), sans(17.sp, if (!enabled) Hue.pale.copy(alpha = 0.55f) else if (on) Ella.purpleDark else Hue.ink, FontWeight.SemiBold, TextAlign.Center)) }
/** A round button for one small step. */
@Composable internal fun Step(text: String, says: String, enabled: Boolean = true, onClick: () -> Unit) = Press(onClick, Modifier.size(52.dp).semantics { contentDescription = says }, color = Color.White, shape = CircleShape, border = Hue.ink.copy(alpha = 0.18f), enabled = enabled) { T(text, display(21.sp, if (enabled) Hue.ink else Hue.pale.copy(alpha = 0.5f))) }
/** Symbols that appear because of what was done. */
@Composable internal fun Sum(text: String, light: Boolean = false) = Box(Modifier.background(if (light) Color(0x33FFFFFF) else Color.White, RoundedCornerShape(16.dp)).border(1.dp, (if (light) Color.White else Hue.ink).copy(alpha = 0.14f), RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 7.dp), Alignment.Center) { Geo(text, style = display(20.sp, if (light) Hue.chalk else Hue.ink)) }

internal fun Modifier.heightOf(dp: Int) = this.height(dp.dp)
internal fun Modifier.markOn(on: Boolean) = this.background(if (on) Color(0xFFD3EFEA) else Color(0x66FFFFFF), RoundedCornerShape(14.dp)).padding(horizontal = 11.dp, vertical = 5.dp)
private val KEYS = listOf("1 2 3 4 5", "6 7 8 9 0 del")
/** One or two whole numbers. With two, tap a box to write in it. [zero]: nought is an answer someone may mean here. */
@Composable internal fun ColumnScope.Numbers(typed: List<String>, at: Int, onAt: (Int) -> Unit, onType: (String) -> Unit, labels: List<String> = emptyList(), zero: Boolean = false, extra: @Composable () -> Unit = {}, onDone: (List<Int>) -> Unit) { val ns = typed.map { it.toIntOrNull() ?: 0 }
    Bar { for (i in typed.indices) { val on = i == at && typed.size > 1; val name = labels.getOrNull(i); Press({ onAt(i) }, Modifier.heightIn(min = 54.dp).widthIn(min = if (name == null) 92.dp else 104.dp).semantics { contentDescription = (name?.let { "$it: " } ?: "") + if (typed[i].isEmpty()) "nothing written yet" else "you wrote ${typed[i]}" }, color = Color.White, shape = RoundedCornerShape(16.dp), border = if (on || typed.size == 1) Ella.purple else Hue.ink.copy(alpha = 0.2f), borderWidth = if (on || typed.size == 1) 2.5.dp else 1.dp) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) { if (name != null) T(name, sans(13.sp, Hue.ink.copy(alpha = 0.75f), FontWeight.SemiBold)); T(typed[i].ifEmpty { " " }, display(if (name == null) 25.sp else 21.sp, Hue.ink)) } } }
        Go(if (at < typed.size - 1 && typed[at].isNotEmpty() && typed.drop(at + 1).any { it.isEmpty() }) "Next" else "Done", if (at < typed.size - 1 && typed.drop(at + 1).any { it.isEmpty() }) typed[at].isNotEmpty() else typed.all { it.isNotEmpty() }) { val gap = typed.indexOfFirst { it.isEmpty() }; if (gap >= 0) onAt(gap) else onDone(ns) }; extra() }
    MathKeys(typed[at], { v -> val n = v.trimStart('0'); onType((if (zero && n.isEmpty() && v.isNotEmpty()) "0" else n).take(3)) }, keys = KEYS, max = 3) }

/** Goes from 0 to 1 once while [on], from the start again for a new [key]; at the end at once when less movement is wanted. */
@Composable internal fun rememberRun(key: Any?, still: Boolean, ms: Int = 900, on: Boolean = true): State<Float> { val t = remember(key, on) { mutableFloatStateOf(if (on && still) 1f else 0f) }
    LaunchedEffect(key, on) { if (!on || still) return@LaunchedEffect; val s = withFrameNanos { it }; while (t.floatValue < 1f) withFrameNanos { n -> t.floatValue = ((n - s) / 1e6f / ms).coerceIn(0f, 1f) } }
    return t }

/** Up to two fingers, each holding one thing from its first pixel. [grab] gets the place and what is already held, and says which thing it takes, or −1. */
internal fun Modifier.thumbs(grab: (Offset, Set<Int>) -> Int, move: (Int, Offset) -> Unit, lift: (Int) -> Unit = {}): Modifier = composed { val g = latest(grab); val m = latest(move); val l = latest(lift)
    pointerInput(Unit) { awaitPointerEventScope { val held = HashMap<PointerId, Int>()
        while (true) for (c in awaitPointerEvent().changes) { val i = held[c.id]
            if (c.changedToDown()) { val k = g.f(c.position, held.values.toSet()); if (k >= 0) { held[c.id] = k; c.consume() } } else if (i != null) { if (c.pressed) { if (c.position != c.previousPosition) { m.f(i, c.position); c.consume() } } else { held.remove(c.id); l.f(i) } } } } } }

internal object Keep {
    private const val RULE = "Three sticks 'close' only if the longest is shorter than the other two together."
    val reach = Keepsake("Not too long, not too short. With two sides fixed, the third lies 'between' their difference and their sum.", "a − b < x < a + b", "8 and 5: 3 < x < 13")
    val close = Keepsake(RULE, "longest < the other two together", "6 + 9 > 12, but 2 + 3 = 5")
    val ring = Keepsake("Bend a rod twice. It closes only if 'every' piece is shorter than half of it.", "each piece < half", "rod of 24: no piece of 12 or more")
    val crown = Keepsake("The widest corner is 'opposite' the longest side.", "longest side ↔ widest corner", "sides 5, 8, 10: widest facing 10")
    val drawn = Keepsake("Before you trust a sketch, ask: can this triangle 'exist'? $RULE", "longest < the other two together", "3 + 5 < 9: no triangle")
    /** Three real distances: people may stand in one line, so here the ends count too. */
    val people = Keepsake("Know two distances from one friend? The third lies between their 'difference' and their 'sum'. In one line, it is exactly one of them.")
    /** What to keep from a question: its idea, with the numbers this learner just worked with. */
    fun from(q: Q): Keepsake = when (q) {
        is Third -> reach.copy(example = "${q.a} and ${q.b}: ${q.lo} < x < ${q.hi}"); is Doors -> reach.copy(example = "x in both triangles: ${q.lo} < x < ${q.hi}")
        is Widest -> crown.copy(example = if (q.fromCorners) q.v.sorted().joinToString(", ") { "$it°" }.let { "corners $it: longest facing ${q.v.max()}°" } else "sides ${q.v.sorted().joinToString(", ")}: widest facing ${q.v.max()}")
        is Rod -> ring.copy(example = "rod of ${q.l}: no piece of ${(q.l + 1) / 2} or more"); is Mend -> close.copy(example = check(listOf(q.answer.toInt(), q.b, q.c)) + ", but " + check(listOf(q.answer.toInt() - 1, q.b, q.c)))
        is Close -> close.copy(example = check(q.t) + if (closes(q.t)) ": they close" else ": they don't"); is Claim -> close.copy(example = check(q.kind.to(if (q.kind.no.isNotEmpty()) q.kind.no else q.kind.yes))); else -> close }
    val why = Keepsake("Nothing beats a 'straight' line. So any two sides together are longer than the third.", "AC + CB > AB")
    val crownWhy = Keepsake("Fold the shorter side onto the longer one. The corner facing the longer side is an 'outside' corner, so it is wider.", "AB > AC, so ∠C > ∠B")
    val goat = Keepsake("Put lengths in order, then check only 'neighbours'. If no two reach past the next one, no three close.", "3 + 4 < 10, 4 + 10 = 14")
}
