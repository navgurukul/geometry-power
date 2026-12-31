package org.navgurukul.geometry.g23

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.math.max
import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.geo.Kind
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Sounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberNames

/** One question being answered: what was given, how much help was opened, and [k], the time of the picture that shows why. */
@Stable internal class Asked(private val stage: Stage, val q: Quest, val k: Ease, private val sounds: Sounds) {
    var given by mutableStateOf<String?>(null); private set; var ok by mutableStateOf(false); private set; var helps by mutableIntStateOf(0); private set
    val bug get() = q.bugAnswers.entries.firstOrNull { it.value == given }?.key
    fun help() { helps++; sounds.pop() }
    fun say(text: String, right: Boolean = text == q.answer, guess: Double = 0.0, look: Look? = null, deep: Int = 2, turned: Double? = null, hints: Int = helps) { if (given != null) return; given = text; ok = right
        stage.answered(q, text, right, hints = hints, guess = guess, look = look, stage = deep, turned = turned); k.go(1.0, 1500) { if (right) sounds.good() else sounds.thud() } }
}
/** What was typed, in the words of the problem: the same number written in another way is the same answer. */
private fun Quest.heard(typed: String): String { fun same(a: String) = Exact.parse(a) == Exact.parse(typed)
    return if (same(answer)) answer else bugAnswers.values.firstOrNull(::same) ?: typed }

@Composable
internal fun AskView(stage: Stage, q: Quest, last: String = "Done", onDone: () -> Unit) { val k = rememberEase(0.0, q); val sounds = LocalSounds.current; val a = remember(q) { Asked(stage, q, k, sounds) }; LaunchedEffect(q) { stage.asked() }
    when (q) { is StepQ -> AskStep(a, q, last, onDone); is FarQ -> AskFar(a, q, last, onDone); is MiddleQ -> AskMiddle(a, q, last, onDone); is SteepQ -> AskSteep(a, q, last, onDone); is SameWayQ -> AskSameWay(a, q, last, onDone); is SquareOnQ -> AskSquareOn(a, q, last, onDone); is LastQ -> AskLast(a, q, last, onDone); is NameQ -> AskName(a, q, last, onDone); is RowQ -> AskRow(a, q, last, onDone); else -> Unit } }

// ------------------------------------------------------------------------------------------------ shared by the questions

private fun viewOf(ps: List<S>, least: Double): Span { val s = Span.of(ps.map { it.p } + P.O).wider(1.3); val m = s.mid; val r = P(max(least, s.w / 2), max(least, s.h / 2)); return Span(m - r, m + r) }
/** The part of the floor that holds [ps] and the lamp, with room round them. As [k] goes to 1 the view moves over to hold [then] as well. */
@Composable internal fun rememberView(area: Size, ps: List<S>, then: List<S> = emptyList(), k: Float = 0f, least: Double = 5.4): Plot { val a = remember(ps) { viewOf(ps, least) }; val b = remember(ps, then) { viewOf(ps + then, least) }; val u = (k * 3).coerceIn(0f, 1f).toDouble(); return remember(area, a, b, u) { Plot(Rect(Offset.Zero, area), Span(a.lo + (b.lo - a.lo) * u, a.hi + (b.hi - a.hi) * u)) } }

/** The ground of a question. With no dots there are only numbers, written large; the dots come with the answer. */
@Composable internal fun BoxScope.Ground(a: Asked, t: Tone, area: Size, ps: List<S>, says: String, written: List<String> = emptyList(), then: List<S> = emptyList(), more: Any? = null, hands: (Plot) -> Modifier = { Modifier }, tags: () -> List<Tag> = { emptyList() }, draw: DrawScope.(Plot) -> Unit) {
    val plot = rememberView(area, ps, then, a.k.f); val names = rememberNames(); val set = rememberGeo(); val q = a.q; val shown = if (q.dots) 1f else a.k.f
    Floor(t, plot, says, Seen(if (a.given == null) "ASK" else "TOLD", plot::at, q, more), dots = shown, ground = q.ground, axes = q.dots || a.given != null, lamp = shown > 0f, hands = hands(plot)) { p ->
        if (shown > 0f) { draw(p); names(p, names, tags(), t.paper()) }
        if (shown < 0.4f && written.isNotEmpty()) { val gap = 46.dp.toPx(); written.forEachIndexed { i, w -> geo(set, w, Offset(size.width / 2, size.height / 2 + (i - (written.size - 1) / 2f) * gap), display(30.sp, t.ink.copy(alpha = 1 - shown / 0.4f))) } } } }

/** Help looks unlike an answer: no fill, and the colour of the lamp. */
@Composable internal fun Hint(a: Asked, t: Tone, hints: List<String>) { if (a.helps < hints.size) Press({ a.help() }, Modifier.heightIn(min = 48.dp), color = Color.Transparent, shape = RoundedCornerShape(24.dp), border = t.glow.copy(alpha = 0.7f), borderWidth = 1.5.dp) { Geo(if (a.helps == 0) "Hint" else "More", Modifier.padding(horizontal = 16.dp, vertical = 8.dp), sans(16.sp, t.glow, FontWeight.SemiBold)) } }
private fun Asked.line(hints: List<String>, quiet: String = "") = if (helps == 0) quiet else hints[helps - 1]
private fun addr(name: String, s: S, t: Tone, toward: Double = 90.0) = near("$name $s", s.p, toward, t.ink, 16f, key = name)
/** Two boxes, the keys under them, and the button. */
@Composable private fun ColumnScope.TypePair(a: Asked, t: Tone, keys: List<String>, hints: List<String>, typed: List<String>, onTyped: (List<String>) -> Unit, ready: (String) -> Boolean, onGo: () -> Unit) { var at by remember { mutableIntStateOf(0) }
    if (typed.size == 2) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Boxes(t, typed, at) { at = it }; Go(t, "Check", typed.all(ready), onTap = onGo) }
    else Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) { Boxes(t, typed.take(2), at, listOf("First across", "First up")) { at = it }; Boxes(t, typed.drop(2), at - 2, listOf("Second across", "Second up")) { at = it + 2 } }
    Keys(typed[at], keys) { v -> val was = typed[at]; onTyped(typed.toMutableList().also { it[at] = v }); if (typed.size == 2 && at == 0 && v.length > was.length && typed[1].isEmpty() && v != "−" && (v.length > (if (v[0] == '−') 1 else 0)) && a.q.answer.substringAfter('(').substringBefore(',').length <= v.length) at = 1 }
    if (typed.size > 2) Line { Hint(a, t, hints); Go(t, "Check", typed.all(ready), onTap = onGo) } else if (a.helps < hints.size) Hint(a, t, hints) }
private fun paired(typed: List<String>) = typed.map { twiceOf(it) ?: 0 }.let { halves(S(it[0], it[1])) }

// ------------------------------------------------------------------------------------------------ the step

@Composable private fun AskStep(a: Asked, q: StepQ, last: String, onDone: () -> Unit) { val t = Hue.of(q.ground); var typed by remember(q) { mutableStateOf(listOf("", "")) }; val g = a.given; val hints = listOf(if (q.start) "Walk the step 'backwards' from ${q.b}." else "Start at ${q.a}. How far across to ${q.b}?", if (q.start) "'${n(q.b.x)} take away ${n(q.step.x)}' gives the across." else "Now how far up, or down?"); val one = q.ground.one
    val said = remember(g) { typed.mapNotNull(::wholeOf).takeIf { it.size == 2 }?.let { S(it[0], it[1]) } }
    fun takes(x: Int, y: Int, z: Int) = "'${n(x)} − ${b(y)} = ${n(z)}'"
    val why = if (q.start) "Go back: ${takes(q.b.x, q.step.x, q.a.x)}, ${takes(q.b.y, q.step.y, q.a.y)}." else "${takes(q.b.x, q.a.x, q.step.x)} across, ${takes(q.b.y, q.a.y, q.step.y)} up."
    Yard(t, if (g == null) (if (q.start) "A step of '${q.step}' ends at '${q.b}'. Where did it 'start'?" else "What is the 'step' from ${q.a} to ${q.b}?") else if (a.ok) "Yes. $why" else if (a.bug == Bug.LOST) "The 'minus' got lost. $why" else why, if (g == null) a.line(hints, if (q.dots) "Across first, then up. Minus is back or down." else "Only the numbers this time.") else if (a.ok) "" else "You wrote $g.", pad = {
        if (g == null) TypePair(a, t, WHOLE_KEYS, hints, typed, { typed = it }, { wholeOf(it) != null }) { a.say(paired(typed), look = if (q.dots) Look.of(listOf(q.a.p, q.b.p), closed = false) else null) } else Go(t, last, onTap = onDone) }) { area ->
        Ground(a, t, area, listOf(q.a, q.b), "The $one ${if (q.start) "" else "${q.a} and the $one "}${q.b}", listOf(if (q.start) "?  +  ${q.step}  →  ${q.b}" else "${q.a}  →  ${q.b}"), tags = { listOfNotNull(if (q.start && g == null) null else addr("A", q.a, t, 200.0), addr("B", q.b, t, 60.0)) }) { p -> val k = a.k.f
            if (g != null) { val u = (k * 2).coerceIn(0f, 1f).toDouble(); val v = (k * 2 - 1).coerceIn(0f, 1f).toDouble(); rod(p, q.a.p, q.a.p + P(q.step.x * u, 0.0), false, t); if (v > 0) rod(p, q.a.p + P(q.step.x, 0), q.a.p + P(q.step.x.toDouble(), q.step.y * v), true, t); if (k > 0.95f) flour(p, q.a.p, q.b.p, t.line, wide = 3.dp)
                if (!a.ok && said != null && k > 0.6f) { val e = if (q.start) said else q.a + said; if (q.start) thread(p, e.p, (e + q.step).p, t.miss, 3.dp) else thread(p, q.a.p, e.p, t.miss, 3.dp); flower(p, e.p, small = true) } }
            if (g != null || !q.start) flower(p, q.a.p, color = Hue.turmeric); flower(p, q.b.p, color = if (g == null || k > 0.9f) Hue.kumkum else Hue.kumkum.copy(alpha = 0.6f)) } } }

// ------------------------------------------------------------------------------------------------ how far

@Composable private fun AskFar(a: Asked, q: FarQ, last: String, onDone: () -> Unit) { val t = Hue.of(q.ground); var typed by remember(q) { mutableStateOf("") }; var odd by remember(q) { mutableStateOf(false) }; var steps by remember(q) { mutableStateOf(false) }; val g = a.given; val s = q.step; val hints = listOf("How far across is B from A, and how far up?", "Stand a 'tile square' on each rod."); val w = Wrong.count(s) * q.ground.apart; val far = s.long
    val sum = "'${s.x * s.x} + ${s.y * s.y} = ${s.sq}'"; val long = if (q.whole) (if (q.ground.apart > 1) "${far.show()} steps of ${q.ground.apart} m: '${q.truth.show()} m'" else "'${q.answer}${if (q.ground.unit.isEmpty()) "" else " " + q.ground.unit}'") else "'√${s.sq} ≈ ${far.about()}'"
    Yard(t, if (g == null) (if (q.ground == Ground.TREES) "Trees stand '10 m' apart, both ways. How far is it 'straight' from A to B?" else if (q.ground == Ground.SITE) "Pegs stand '1 m' apart. How long is a rope pulled straight from A to B?" else "How long is the 'straight' line from A to B?") else if (a.ok) "Yes. The tiles make $sum, so it is $long." else if (a.bug == Bug.COUNT) "$w is only the 'longer' rod. A slanting line is longer." else if (a.bug == Bug.LOST) "A 'minus' got lost. The step is '$s'." else "The tiles make $sum, so it is $long.",
        if (odd) "I could not read that. Write a number, or a root such as √8." else if (steps) "That is how many 'steps', each ${q.ground.apart} m long. How many 'metres'?" else if (g == null) a.line(hints, if (q.ground.apart > 1) "Answer in metres." else if (q.whole) "Count in steps from ${q.ground.one} to ${q.ground.one}." else "A root such as √8 is fine, or a decimal.") else if (a.ok) "" else if (a.bug == Bug.COUNT || a.bug == Bug.LOST) "The tiles make $sum: $long." else "You wrote $g.", pad = {
        if (g == null) { Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Blank(t, typed, q.ground.unit); Go(t, "Check", typed.isNotEmpty()) { when (q.judge(typed)) { Exact.Typed.UNREAD -> odd = true; Exact.Typed.OFF -> if (q.ground.apart > 1 && far.judge(typed) != Exact.Typed.OFF) steps = true else a.say(q.heard(typed), false, look = if (q.dots) Look.of(listOf(q.a.p, q.b.p), closed = false) else null); else -> a.say(q.answer, true, look = if (q.dots) Look.of(listOf(q.a.p, q.b.p), closed = false) else null) } } }
            Keys(typed, ROOT_KEYS, 6) { typed = it; odd = false; steps = false }; if (a.helps < hints.size) Hint(a, t, hints) } else Go(t, last, onTap = onDone) }) { area ->
        Ground(a, t, area, listOf(q.a, q.b), "Two ${q.ground.many}, A at ${q.a} and B at ${q.b}", listOf("A  ${q.a}", "B  ${q.b}"), then = listOf(q.a + S(0, if (s.y > 0) -abs(s.x) else abs(s.x)), q.b + S(if (s.x > 0) abs(s.y) else -abs(s.y), 0)), tags = { listOf(addr("A", q.a, t, if (s.y > 0) 230.0 else 130.0), addr("B", q.b, t, if (s.y > 0) 50.0 else -50.0)) }) { p -> val k = a.k.f; val c = q.a + S(s.x, 0)
            if (g != null) { fun tile(x: S, y: S, away: Boolean, color: Color, up: Boolean) = if (away) tiles(p, x.p, y.p, color, k * 1.6f, up) else tiles(p, y.p, x.p, color, k * 1.6f, up)
                tile(q.a, c, (s.x > 0) == (s.y > 0), t.across, false); tile(c, q.b, (s.x > 0) == (s.y > 0), t.up, true) }
            if (g != null || a.helps > 0) { rod(p, q.a.p, c.p, false, t); rod(p, c.p, q.b.p, true, t) }; flour(p, q.a.p, q.b.p, t.line); flower(p, q.a.p, color = Hue.turmeric); flower(p, q.b.p) } } }

// ------------------------------------------------------------------------------------------------ halfway

@Composable private fun AskMiddle(a: Asked, q: MiddleQ, last: String, onDone: () -> Unit) { val t = Hue.of(q.ground); var typed by remember(q) { mutableStateOf(listOf("", "")) }; val g = a.given; val m = P(q.twice.x / 2.0, q.twice.y / 2.0); val hints = if (q.other) listOf("Walk from A to the middle, then the 'same step' again.", "What is the step from A to the middle?") else listOf("Which number is halfway from ${n(q.a.x)} to ${n(q.b.x)}?", "Now halfway from ${n(q.a.y)} to ${n(q.b.y)}.")
    val said = remember(g) { typed.mapNotNull(::twiceOf).takeIf { it.size == 2 }?.let { P(it[0] / 2.0, it[1] / 2.0) } }
    val why = if (q.other) "From A to the middle is half the step. The same again ends at '${q.b}'." else "'Add, then halve': '${sum(q.a.x, q.b.x)} = ${n(q.twice.x)}', half is ${half(q.twice.x)}."
    Yard(t, if (g == null) (if (q.other) "A is ${q.a}, the 'middle' of AB is ${halves(q.twice)}. Where is B?" else "Where is the 'middle' of the line from A to B?") else if (a.ok) "Yes. $why" else if (a.bug == Bug.GAP && !q.other) "That is half the 'step': walk it from A, not from (0, 0)." else why, if (g == null) a.line(hints, if (q.dots) "Halves are fine." else "Only the numbers this time.") else if (a.ok) "" else if (q.other) "You wrote $g." else "You wrote $g. The middle is '${q.answer}'.", pad = {
        if (g == null) TypePair(a, t, HALF_KEYS, hints, typed, { typed = it }, { twiceOf(it) != null }) { a.say(paired(typed), look = if (q.dots) Look.of(listOf(q.a.p, q.b.p), closed = false) else null) } else Go(t, last, onTap = onDone) }) { area -> val asked = g == null
        Ground(a, t, area, listOf(q.a, q.b), if (q.other && asked) "A at ${q.a} and the middle at ${halves(q.twice)}" else "A at ${q.a} and B at ${q.b}", if (q.other) listOf("A  ${q.a}", "middle  ${halves(q.twice)}") else listOf("A  ${q.a}", "B  ${q.b}"), then = listOfNotNull(said?.takeIf { it.len <= 11 }?.let { S(kotlin.math.floor(it.x).toInt(), kotlin.math.ceil(it.y).toInt()) }), tags = { listOfNotNull(addr("A", q.a, t, 200.0), if (q.other && asked) null else addr("B", q.b, t, 60.0), if (asked && !q.other) null else near(halves(q.twice), m, free((q.b - q.a).p), t.glow, 16f, "M")) }) { p -> val k = a.k.f; val h = (q.b - q.a).p / 2.0
            if (!q.other || !asked) flour(p, q.a.p, q.b.p, t.line, if (q.other) k else 1f) else flour(p, q.a.p, m, t.line)
            if (!asked) { elbow(p, q.a.p, h, t, alpha = (k * 2).coerceAtMost(1f), wide = 6.dp); if (k > 0.5f) elbow(p, m, h, t, wide = 6.dp); if (!a.ok && said != null) { if (a.bug == Bug.GAP && !q.other) thread(p, P.O, said, t.miss, 3.dp); flower(p, said, small = true) } }
            if (!asked || q.other) { ring(p, m, t.glow, 9.dp, dash = false) }; flower(p, q.a.p, color = Hue.turmeric); if (!q.other || !asked) flower(p, q.b.p) } } }

// ------------------------------------------------------------------------------------------------ how steep

@Composable private fun AskSteep(a: Asked, q: SteepQ, last: String, onDone: () -> Unit) { val t = Hue.of(q.ground); var typed by remember(q) { mutableStateOf("") }; var odd by remember(q) { mutableStateOf(false) }; val g = a.given; val s = q.step; val r = if (s.x > 0) s else -s; val hints = listOf("How far across from A to B, and how far up?", "Slope is 'up ÷ across': the climb for one step across.")
    val why = "'${n(s.y)} ÷ ${b(s.x)} = ${q.answer}'"
    Yard(t, if (g == null) "What is the 'slope' of the line from A to B?" else if (a.ok) "Yes. Up ÷ across is $why." else if (a.bug == Bug.RUN) "That is 'across ÷ up': steeper lines would get smaller numbers." else if (a.bug == Bug.LOST) "A 'minus' got lost. The step is '$s', so $why." else "Up ÷ across: the step is $s, so $why.", if (odd) "I could not read that. Write it like 2, −3 or 1/2." else if (g == null) a.line(hints, "Write it like 2, −3 or 1/2.") else if (a.ok) (if (s.x.toDouble() * s.y < 0) "Minus, because it goes 'down' from left to right." else "It climbs that much for one step across.") else if (a.bug == Bug.RUN) "Up ÷ across is $why." else "You wrote $g.", pad = {
        if (g == null) { Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Blank(t, typed); Go(t, "Check", typed.isNotEmpty()) { val look = if (q.dots) Look.of(listOf(q.a.p, q.b.p), closed = false) else null; when (q.judge(typed)) { Exact.Typed.UNREAD -> odd = true; Exact.Typed.OFF -> a.say(q.heard(typed), false, look = look); else -> a.say(q.answer, true, look = look) } } }
            Keys(typed, PART_KEYS, 6) { typed = it; odd = false }; if (a.helps < hints.size) Hint(a, t, hints) } else Go(t, last, onTap = onDone) }) { area ->
        Ground(a, t, area, listOf(q.a, q.b), "A line from A at ${q.a} to B at ${q.b}", listOf("A  ${q.a}", "B  ${q.b}"), tags = { listOf(addr("A", q.a, t, if (s.y > 0) 230.0 else 130.0), addr("B", q.b, t, if (s.y > 0) 50.0 else -50.0)) }) { p -> val left = if (s.x > 0) q.a else q.b
            if (g != null) { elbow(p, left.p, r.p, t); val one = P(1.0, r.y.toDouble() / r.x) * (a.k.v * r.x); val e = left.p + one; val f = floor(a.k.v * r.x + 1e-6); if (a.k.v > 0.05) thread(p, left.p + P(f, 0.0), left.p + P(f, f * r.y / r.x), t.glow, 2.dp); ring(p, e, t.glow, 7.dp, dash = false) }
            else if (a.helps > 0) elbow(p, left.p, r.p, t); flour(p, q.a.p, q.b.p, t.line); flower(p, q.a.p, color = Hue.turmeric); flower(p, q.b.p) } } }
private fun floor(v: Double) = kotlin.math.floor(v)

@Composable private fun AskSameWay(a: Asked, q: SameWayQ, last: String, onDone: () -> Unit) { val t = Hue.of(q.ground); val g = a.given; val s = q.step; val truth = q.choices.single { it cross s == 0 }; val pick = q.choices.firstOrNull { "$it" == g } ?: truth; val hints = listOf("Same 'slope', same way: compare up ÷ across.", "One of them is this step made some 'whole times' longer.")
    val k = truth.x / s.x; val names = rememberNames(); fun sl(x: S) = slope(x)!!
    Yard(t, if (g == null) "A line steps '$s'. Which of these steps runs 'parallel' to it?" else if (a.ok) "Yes. $truth is $s taken '${n(k)} times'${if (k < 0) ", so it runs back" else ""}." else "$pick has slope ${sl(pick)}, but $s has '${sl(s)}'. They meet.", if (g == null) a.line(hints) else if (a.ok) "Both have slope '${sl(s)}'." else "Parallel is $truth: '${n(k)} times' the step.", pad = {
        if (g == null) { Line { for (c in q.choices) Card(t, "$c", size = 17) { a.say("$c", guess = 0.25, deep = 2) } }; Hint(a, t, hints) } else Go(t, last, onTap = onDone) }) { area -> val at = remember(q) { S(if (s.x > 0) -3 else 3, if (s.y > 0) -3 else 2) }
        val plot = rememberFloor(area); Floor(t, plot, "A line with step $s", Seen(if (g == null) "ASK" else "TOLD", plot::at, q), lamp = false) { p -> val run = s.p * 5.0; val o = at.p
            if (g != null) { val u = a.k.v; thread(p, o - run * u, o + run * u, t.line.copy(alpha = 0.6f)); val o2 = o + (if (s.y > 0) P(2, -1) else P(-2, -1)); val w = pick.p / kotlin.math.max(1.0, pick.p.len / s.p.len); val c = if (a.ok) t.good else t.miss; thread(p, o2 - w * (5 * u), o2 + w * (5 * u), c); flour(p, o2, o2 + w, c) }
            elbow(p, o, s.p, t); flour(p, o, o + s.p, t.line); names(p, names, listOf(stepBy(s, o, t)), t.paper()) } } }

// ------------------------------------------------------------------------------------------------ square-on

/** What a finger does with marks on the dots: a tap puts one down, a drag carries the nearest along. */
/** Puts flowers on the dots. A flower holds its dot until the finger is well away from it, so words that push the scene along cannot move it. */
internal fun Modifier.planting(plot: Plot, on: Boolean, marks: List<S>, most: Int, onMarks: (List<S>) -> Unit): Modifier = this.then(Modifier.finger(onDown = { o -> if (!on) false else { val p = plot.near(o); val near = marks.indices.minByOrNull { (marks[it].p far p.p) }; if (marks.size < most && (near == null || marks[near].p far p.p > 1.1)) onMarks(marks + p) else if (near != null) onMarks(marks.filterIndexed { i, _ -> i != near } + p); true } },
    onMove = { o, _ -> if (on && marks.isNotEmpty()) { val p = plot.near(o); if (p !in marks && (plot.back(o) far marks.last().p) > 0.75) onMarks(marks.dropLast(1) + p) } }))

/** The dots a square-on question needs on the floor: the line, and wherever a right or a mistaken answer would lie. */
private fun floorOf(q: SquareOnQ) = listOf(q.at, q.at + q.step) + if (q.dots) listOf(q.step.left, q.step.right, q.step, q.step.minused, q.step.swapped).map { q.at + it * (if (q.twice) 2 else 1) } else emptyList()
@Composable private fun AskSquareOn(a: Asked, q: SquareOnQ, last: String, onDone: () -> Unit) { val t = Hue.of(q.ground); var marks by remember(q) { mutableStateOf(listOf<S>()) }; var typed by remember(q) { mutableStateOf(listOf("", "")) }; val g = a.given; val s = q.step; val at = q.at; val long = if (q.twice) " and 'twice as long'" else ""; val hints = listOf("Turn the elbow in your mind. Which rod 'stands up'?", "The two numbers 'swap', and one of them changes its 'sign'.")
    val said = if (q.dots) marks.lastOrNull()?.let { it - at } else typed.map { wholeOf(it) }.let { (x, y) -> if (x == null || y == null) null else S(x, y) }; val turn = if (said != null && (s cross said) < 0) -90.0 else 90.0; val times = if (q.twice) 2 else 1; val true1 = (if (turn > 0) s.left else s.right) * times
    val zero = if (said == null) "" else "'${test(s, said)} = ${n(s dot said)}'"; val quarter = if (turn > 0) s.left else s.right; val span = remember(q) { viewOf(floorOf(q), 5.4) }
    Yard(t, if (g == null) (if (q.dots) "A line from A steps '$s'. Mark where a line 'square-on' to it$long could end." else "A line steps '$s'. Write a step 'square-on' to it$long.") else if (a.ok) (if (q.twice) "Yes. Turned a quarter it is '$quarter', and twice that is $true1." else "Yes. Turned a quarter, $s is '$quarter'.${if (said == true1) "" else " Yours lies along it."}") else if (said == null) "" else if (said.still) "That is no step at all: it never leaves A." else if (said dot s == 0) "'Square-on', yes, but not twice as long." else if (said cross s == 0) "That step runs the 'same way': the two lines lie together." else "That corner is '${degrees(s, said)}', not square.",
        if (g == null) a.line(hints, if (q.dots) "Your line starts at A too." else "Only the numbers this time.") else if (a.ok) "$zero: square." else "Turned a quarter, $s becomes '${if (turn > 0) s.left else s.right}'${if (q.twice) ", and twice that is $true1" else ""}.", pad = {
        fun check() = a.say("${said!!}", q.right(said), look = if (q.dots) Look.of(listOf((at + s).p, at.p), closed = false) else null, deep = 2, turned = 90.0)
        if (g != null) Go(t, last, onTap = onDone) else if (q.dots) { Arrows(t, "Mark") { d -> marks = listOf(span.hold((marks.lastOrNull() ?: at) + d)) }; Line { Hint(a, t, hints); Go(t, "Check", said != null && !said.still) { check() } } } else TypePair(a, t, WHOLE_KEYS, hints, typed, { typed = it }, { wholeOf(it) != null }) { check() } }) { area ->
        val all = remember(q) { floorOf(q) }
        Ground(a, t, area, all, "A line from A at $at to ${at + s}", listOf("$s", "square-on to it:  ?"), then = listOf(at + true1) + listOfNotNull(said?.let { at + it }), more = marks, hands = { pl -> if (q.dots) Modifier.planting(pl, g == null, marks, 1) { marks = it } else Modifier }, tags = { listOfNotNull(near("A", at.p, -100.0, t.ink, 18f), if (g != null && said != null && a.k.f > 0.8f && !a.ok && s cross said != 0) null else stepBy(s, at.p, t, toward = if (g == null) free(s.p) else if (turn > 0) s.p.dir - 90 else s.p.dir + 90)) }) { p -> val k = a.k.v
            if (g != null) { val f = 1 + (times - 1) * k; if (!a.ok && said != null && !said.still) { flour(p, at.p, (at + said).p, t.miss, wide = 3.dp, grains = false); if (s cross said != 0 && s dot said != 0) arcMark(p, at.p, s.p, said.p, t.miss, 0.9) }; elbow(p, at.p, s.p * f, t, turn * k, at.p); flour(p, at.p, at.p + org.navgurukul.geometry.core.geo.spin(s.p * f, P.O, turn * k), t.line); if (k > 0.98) squareMark(p, at.p, s.p, true1.p, t.good) }
            else elbow(p, at.p, s.p, t, wide = 6.dp)
            flour(p, at.p, (at + s).p, t.line); flower(p, at.p, color = Hue.turmeric); if (q.dots) for (m in marks) { if (g == null) thread(p, at.p, m.p, t.glow); flower(p, m.p, g == null) } } } }

// ------------------------------------------------------------------------------------------------ the last corners

/** The four corners in an order that goes round, when there is one. */
private fun LastQ.round(m: List<S>): List<S> = if (opposite) listOf(a, m[0], b, m[1]) else listOf(listOf(a, b, m[0], m[1]), listOf(a, b, m[1], m[0])).let { o -> o.firstOrNull { names(it).isNotEmpty() } ?: o[0] }
@Composable private fun AskLast(a: Asked, q: LastQ, last: String, onDone: () -> Unit) { val t = Hue.of(q.ground); var marks by remember(q) { mutableStateOf(listOf<S>()) }; var typed by remember(q) { mutableStateOf(List(4) { "" }) }; val g = a.given; val s = q.step; val post = if (q.ground == Ground.FLOOR) "corners" else q.ground.many
    val hints = if (q.opposite) listOf("Find the 'middle' of A and B first.", "Turn the half from the middle to B a 'quarter'.") else listOf("What is the step from A to B? 'Turn' it a quarter.", "Take the turned step from A, and again from B.")
    val said = if (q.dots) marks else typed.mapNotNull(::wholeOf).let { if (it.size == 4) listOf(S(it[0], it[1]), S(it[2], it[3])) else emptyList() }; val mine = if (said.size == 2 && said[0] != said[1]) q.round(said) else null; val kind = mine?.let { closest(names(it)) }; val truth = (if (said.isNotEmpty()) q.truth.minByOrNull { tr -> said.sumOf { m -> tr.minOf { it.p far m.p } } } else null) ?: q.truth[0]
    val m2 = q.a + q.b; val span = remember(q) { viewOf(listOf(q.a, q.b) + q.truth.flatten(), 5.4) }
    Yard(t, if (g == null) (if (q.opposite) "A and B are 'opposite' $post of a square. ${if (q.dots) "Mark" else "Write"} the other two." else "A and B are 'neighbour' $post of a square. ${if (q.dots) "Mark" else "Write"} the other two.") else if (a.ok) (if (q.opposite) "Yes. The lines that cross are 'square-on' and share the middle ${halves(m2)}." else "Yes. The step $s turned is '${truth[0] - q.a}', from A and from B.") else if (kind == null || kind == Kind.QUADRILATERAL) "With those two it is no square." else "With those two it is a '${kind.say}', not a square.",
        if (g == null) a.line(hints, if (q.dots) "" else "Only the numbers this time.") else if (a.ok) "" else if (q.opposite) "Turn AB a quarter about its middle: ${truth[0]} and ${truth[1]}." else "Turned a quarter, $s is ${truth[0] - q.a}: it ends at ${truth[0]} and ${truth[1]}.", pad = {
        fun check() = a.say(LastQ.say(said), q.right(said), look = if (q.dots) Look.of(q.round(truth).map { it.p }) else null, deep = 3, turned = 90.0)
        if (g != null) Go(t, last, onTap = onDone) else if (q.dots) { Arrows(t, "Mark") { d -> marks = if (marks.isEmpty()) listOf(span.hold(q.a + d)) else marks.dropLast(1) + span.hold(marks.last() + d) }; Line { Hint(a, t, hints); if (marks.size == 1) Card(t, "Next mark", size = 16) { marks = marks + q.b }; Go(t, "Check", marks.toSet().size == 2 && q.a !in marks && q.b !in marks) { check() } } }
        else TypePair(a, t, WHOLE_KEYS, hints, typed, { typed = it }, { wholeOf(it) != null }) { if (said.size == 2) check() } }) { area ->
        Ground(a, t, area, listOf(q.a, q.b) + q.truth.flatten(), "Two corners of a square, A at ${q.a} and B at ${q.b}", listOf("A  ${q.a}", "B  ${q.b}"), then = said, more = marks, hands = { pl -> if (q.dots) Modifier.planting(pl, g == null, marks, 2) { marks = it } else Modifier }, tags = { listOf(addr("A", q.a, t, 200.0), addr("B", q.b, t, 20.0)) }) { p -> val k = a.k.v
            if (g != null) { if (!a.ok && mine != null) for (i in 0..3) thread(p, mine[i].p, mine[(i + 1) % 4].p, t.miss, 2.5.dp); val r = q.round(truth).map { it.p }; val c = m2.p / 2.0
                if (q.opposite) { flour(p, q.a.p, q.b.p, t.line, wide = 3.dp, alpha = 0.7f); fun w(x: P) = org.navgurukul.geometry.core.geo.spin(x, c, 90 * k)
                    flour(p, w(q.a.p), w(q.b.p), t.line, wide = 3.dp, alpha = 0.7f) } else { val left = (truth[0] - q.a) == s.left; for (o in listOf(q.a, q.b)) elbow(p, o.p, s.p, t, (if (left) 90 else -90) * k, o.p, wide = 6.dp) }
                if (k > 0.6) for (i in 0..3) flour(p, r[i], r[(i + 1) % 4], t.line, ((k - 0.6) / 0.4).toFloat()) }
            else if (!q.opposite) flour(p, q.a.p, q.b.p, t.line)
            flower(p, q.a.p, color = Hue.turmeric); flower(p, q.b.p, color = Hue.turmeric); for (m in marks) flower(p, m.p, g == null) } } }

// ------------------------------------------------------------------------------------------------ naming a shape

/** What settles the name, in one line: the sides and the square-on test. */
internal fun settled(u: S, v: S): String { val test = "'${sum(u.x * v.x, u.y * v.y)}'"; return when (closest(made(u, v))) { Kind.SQUARE -> "$test is 0: square corners. All sides are ${u.long}."; Kind.RECTANGLE -> "$test is 0: square corners. Sides ${u.long} and ${v.long}."; Kind.RHOMBUS -> "All sides are ${u.long}, but $test is not 0: it 'leans'."; else -> "$test is not 0, and the sides are ${u.long} and ${v.long}." } }
@Composable private fun AskName(a: Asked, q: NameQ, last: String, onDone: () -> Unit) { val t = Hue.of(q.ground); var loose by remember(q) { mutableStateOf(setOf<Kind>()) }; val g = a.given; val c = q.corners; val hints = listOf("Take one address from the next: 'two steps' settle it.", "First test the name that asks for 'most'."); val deg = degrees(-q.u, q.v)
    fun pick(x: Kind) { if (x != q.best && x in q.has) { loose = loose + x; return }; a.say(x.say, guess = 1.0 / (4 - loose.size), look = if (q.dots) Look.of(c.map { it.p }) else null, deep = 3, hints = a.helps + if (loose.isEmpty()) 0 else 1) }
    Yard(t, if (g == null) (if (loose.isNotEmpty()) "True, it is ${loose.last().a} as well. Which name says 'more'?" else if (q.dots) "What is the 'closest' name for this shape?" else "Four corners, in order. What is the 'closest' name for the shape?") else if (a.ok) "Yes, ${q.best.a}. ${settled(q.u, q.v)}" else if (a.bug == Bug.EQUAL) "Four equal sides, but this corner is '$deg'. It is a 'rhombus'." else if (q.u dot q.v != 0 && (g == Kind.RECTANGLE.say || g == Kind.SQUARE.say)) "This corner is '$deg', not square. It is ${q.best.a}." else "It is ${q.best.a}. ${settled(q.u, q.v)}",
        if (g == null) a.line(hints, if (q.dots) "The eye can be fooled. The steps cannot." else "") else if (a.ok) "" else if (a.bug == Bug.EQUAL || q.u dot q.v != 0) "The test: '${sum(q.u.x * q.v.x, q.u.y * q.v.y)}' is not 0." else "", pad = {
        if (g == null) { Line { for (x in NameQ.CHOICES) Card(t, x.say.replaceFirstChar { it.uppercase() }, on = x !in loose, size = 17) { pick(x) }; Hint(a, t, hints) } } else Go(t, last, onTap = onDone) }) { area ->
        Ground(a, t, area, c, "Four corners in order: ${c.joinToString(", ")}", c.mapIndexed { i, x -> "${'A' + i}  $x" }, tags = { c.mapIndexed { i, x -> val o = (x.p - org.navgurukul.geometry.core.geo.centroid(c.map { it.p })); addr("${'A' + i}", x, t, o.dir) } + if (g != null && a.k.f > 0.7f && q.u dot q.v != 0) listOf(near(deg, c[1].p + ((c[0].p - c[1].p).unit + (c[2].p - c[1].p).unit) * 0.95, (q.v.p - q.u.p).dir, t.miss, 17f, "deg")) else emptyList() }) { p -> val k = a.k.f; val ps = c.map { it.p }
            if (g != null && k > 0.5f) { if (q.u dot q.v == 0) squareMark(p, ps[1], ps[0] - ps[1], ps[2] - ps[1], t.good) else arcMark(p, ps[1], ps[0] - ps[1], ps[2] - ps[1], t.miss, 0.7) }
            if (g != null || a.helps > 0) { elbow(p, ps[0], q.u.p, t, wide = 5.dp, alpha = if (g == null) 0.8f else k); elbow(p, ps[1], q.v.p, t, wide = 5.dp, alpha = if (g == null) 0.8f else k) }
            for (i in 0..3) flour(p, ps[i], ps[(i + 1) % 4], t.line); for (x in ps) flower(p, x, false, Hue.turmeric, small = true) } } }

// ------------------------------------------------------------------------------------------------ three in a row?

/** A glass that shows the place of [b] [times] bigger: the string from [a] to [c] passes it by exactly what it misses. */
internal fun DrawScope.lens(plot: Plot, a: P, b: P, c: P, at: Offset, t: Tone, times: Float, open: Float) { if (open <= 0f) return; val r = 50.dp.toPx() * open; val o = plot.at(b); val d = (plot.at(c) - plot.at(a)).let { it / it.getDistance() }; val m = Offset(-d.y, d.x); val foot = plot.at(org.navgurukul.geometry.core.geo.foot(b, a, c)); val off = (foot - o); val by = (off.x * m.x + off.y * m.y) * times
    drawLine(t.ink.copy(alpha = 0.5f), o, at, 1.5.dp.toPx()); drawCircle(t.ink.copy(alpha = 0.5f), 9.dp.toPx(), o, style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx())); drawCircle(if (t.dark) t.low else Color.White, r, at)
    if (abs(by) < r) { val h = kotlin.math.sqrt(r * r - by * by); val q = at + m * by; drawLine(t.miss.takeIf { abs(by) > 1f } ?: t.good, q - d * h, q + d * h, 3.dp.toPx()) }; drawCircle(t.line, 7.dp.toPx() * open, at); drawCircle(t.ink, r, at, style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx())); plot.ink.dot(at, r) }
@Composable private fun AskRow(a: Asked, q: RowQ, last: String, onDone: () -> Unit) { val t = Hue.of(q.ground); val g = a.given; val hints = listOf("Find the step from A to B, and from B to C.", "Is 'up ÷ across' the same for both steps?")
    Yard(t, if (g == null) "Are these three ${q.ground.many} in 'one row'?" else (if (a.ok) "Yes: " else "") + (if (q.yes) "they are 'in one row'. " else "they are 'not' in one row. ").let { if (a.ok) it else it.replaceFirstChar { c -> c.uppercase() } } + "The steps are ${q.u} and ${q.v}.", if (g == null) a.line(hints, if (q.dots) "An eye may not be enough here." else "Only the numbers this time.") else "Up ÷ across: ${slopes(q.u, q.v)}.", pad = {
        if (g == null) { Line { Card(t, "In one row") { a.say(RowQ.YES, guess = 0.5, look = if (q.dots) Look.of(listOf(q.a.p, q.b.p, q.c.p), closed = false) else null, deep = 3) }; Card(t, "Not in one row") { a.say(RowQ.NO, guess = 0.5, look = if (q.dots) Look.of(listOf(q.a.p, q.b.p, q.c.p), closed = false) else null, deep = 3) } }; Hint(a, t, hints) } else Go(t, last, onTap = onDone) }) { area -> val ps = listOf(q.a, q.b, q.c)
        Ground(a, t, area, ps, "Three ${q.ground.many}: A at ${q.a}, B at ${q.b}, C at ${q.c}", listOf("A  ${q.a}", "B  ${q.b}", "C  ${q.c}"), tags = { val up = q.u.y > 0; listOf(addr("A", q.a, t, if (up) 250.0 else 100.0), addr("B", q.b, t, if (up) -60.0 else 60.0), addr("C", q.c, t, if (up) 100.0 else -100.0)) }) { p -> val k = a.k.f
            if (g != null || a.helps > 0) { elbow(p, q.a.p, q.u.p, t, wide = 5.dp); elbow(p, q.b.p, q.v.p, t, wide = 5.dp) }
            if (g != null) { thread(p, q.a.p, q.a.p + (q.c.p - q.a.p) * (k * 1.0), t.line, 1.6.dp, dash = false); val high = if (q.u.y > 0) 1 else -1; lens(p, q.a.p, q.b.p, q.c.p, Offset(62.dp.toPx(), if (high > 0) 62.dp.toPx() else size.height - 62.dp.toPx()), t, 9f, ((k - 0.6f) / 0.4f).coerceIn(0f, 1f)) }
            for (x in ps) flower(p, x.p, color = Hue.kumkum, small = true) } } }
