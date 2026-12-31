package org.navgurukul.geometry.g03

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.math.roundToInt

// "Three people, one corner". One tool, three honest answers. The learner works out what each of them did, by making the tool say it too, and then helps.
// Whoever comes back finds a tool with its numbers worn off, and has to say which one belongs at the other arm.

private val SAGE = Brush.verticalGradient(listOf(Color(0xFFEFF3DC), Color(0xFFCBD9AE)))
internal enum class How(val help: String) { GAP("Nothing to mend. Both arms, 'one' row."), END("Read the 'other' arm too, and take it away."), ROWS("Read both arms on the 'same' row.") }
/** Someone and what they said about a corner whose arms cross [one] on the first row. */
internal data class Person(val name: String, val how: How) { fun says(s: Span3) = when (how) { How.GAP -> s.t; How.END -> s.r2; How.ROWS -> abs(180 - s.r1 - s.r2) } }
/** What two (or one) of the numbers at the crossings give, and whose way that is. A number is an arm (0 or 1) and a row (0 or 1). */
internal data class Mark3(val arm: Int, val row: Int) { fun on(s: Span3) = (if (arm == 0) s.r1 else s.r2).let { if (row == 0) it else 180 - it } }
/** Whose way it is to use these marks. The way counts, not the number that comes out. */
internal fun wayOf(picked: List<Mark3>): How? = when { picked.size == 1 && picked[0] == Mark3(1, 0) -> How.END; picked.size == 2 && picked[0].arm != picked[1].arm -> if (picked[0].row == picked[1].row) How.GAP else How.ROWS; else -> null }
internal fun workings(s: Span3, picked: List<Mark3>): Pair<String, Int>? = when (picked.size) { 1 -> picked[0].on(s).let { "$it°" to it }; 2 -> { val a = picked[0].on(s); val b = picked[1].on(s); takeAway(a, b) to abs(a - b) }; else -> null }

@Composable
internal fun ThreeWay(stage: Stage) { val rng = stage.rng; val span = remember { Make.three(rng) }; val deep = stage.depth >= 3
    val people = remember { World.NAMES.shuffled(rng).take(3).zip(How.entries.shuffled(rng)) { n, h -> Person(n, h) } }; val c = remember { Corner(span.t, 0.0, 158, 158).sat(stage.pose(), rng).copy(a = 158, b = 158) }; var at by remember { mutableIntStateOf(0) }; val check = remember { Make.gap(rng, fives = true, parts = 1) }
    key(at) { when (at) { 0 -> if (deep) WornOff(stage, c, span) { at = 1 } else MakeThem(c, span, people) { at = 1 }; 1 -> HelpThem(c, span, people, new = deep) { at = 2 }; 2 -> WhoMoves(c, span, people, ask = deep) { at = 3 }
        else -> AskOne(stage, check, "Keep this", ground = SAGE) { val right = people.first { it.how == How.GAP }; stage.done(Keepsake("Read 'both' arms on 'one' row, and take away. Turn the tool: only that answer stays.", takeAway(span.r1, span.r2), "${right.name}'s ${span.t}° was the corner. The others read one arm, or two rows.")) } } } }

/** A person's card: a name, what they said, and whether that has been worked out. */
@Composable
private fun RowScopeCard(p: Person, says: Int, lit: Boolean, modifier: Modifier, note: String? = null, tap: (() -> Unit)? = null) = Press({ tap?.invoke() }, modifier.heightIn(min = 62.dp).semantics { contentDescription = "${p.name} says $says degrees" }, color = if (lit) Color(0xFFFFE9B8) else Color.White, shape = RoundedCornerShape(16.dp), border = if (lit) Hue.gold else Color(0x331B2944), borderWidth = if (lit) 2.dp else 1.dp, enabled = tap != null) {
    Column(Modifier.padding(vertical = 5.dp, horizontal = 4.dp), Arrangement.Center, Alignment.CenterHorizontally) { T(p.name, sans(14.sp, Hue.soft, FontWeight.Bold, TextAlign.Center)); T("$says°", display(21.sp, Hue.ink)); if (note != null) T(note, sans(12.sp, Hue.first, FontWeight.Bold, TextAlign.Center)) } }
@Composable private fun Cards(people: List<Person>, s: Span3, lit: (Person) -> Boolean, note: (Person) -> String? = { null }, tap: ((Person) -> Unit)? = null) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { for (p in people) RowScopeCard(p, p.says(s), lit(p), Modifier.weight(1f), note(p), tap?.let { { it(p) } }) }

@Composable
private fun ToolOn(c: Corner, s: Span3, picked: List<Mark3>, on: Boolean, r1: Double = s.r1.toDouble(), onPick: (Mark3) -> Unit = {}) { val marks = listOf(0, 1).flatMap { a -> listOf(0, 1).map { Mark3(a, it) } }; fun View.spot(m: Mark3) = at(if (m.arm == 0) c.from else c.end, if (m.row == 0) 142.0 else 92.0)
    Scene("One tool on one corner. The arms cross ${s.r1} and ${s.r2} on the outer row, ${180 - s.r1} and ${180 - s.r2} on the inner row.", tag = "three", fit = half(c.from - s.r1).and(c.from, 150.0, 18f).and(c.end, 150.0, 18f), onDown = { _, _ -> on }, onUp = { v, at, tap -> if (tap) marks.minBy { (at - v.spot(it)).getDistance() }.let { if ((at - v.spot(it)).getDistance() < 30 * v.u) onPick(it) } },
        over = { v -> if (on) for (m in marks) QuietSpot("${m.on(s)} on the ${if (m.row == 0) "outer" else "inner"} row", v.spot(m)) { onPick(m) } }) { v, pen -> tool(v, pen, c.from - r1); slice(v, c.from, c.t.toDouble(), 50.0, Hue.slat.copy(alpha = 0.6f)); over(v, c)
        for (m in marks) { val sel = m in picked; val o = v.spot(m); val now = (if (m.arm == 0) r1.roundToInt() else r1.roundToInt() + s.t).let { if (m.row == 0) it else 180 - it }; val hue = if (m.row == 0) Hue.first else Hue.second; if (sel) drawCircle(Color(0xFFFFD25E), 25 * v.u, o); label(pen, "$now", o, 15 * v.u, hue, if (sel) Color(0xFFFFF4CF) else Color.White); if (on && !sel) drawCircle(hue.copy(alpha = 0.35f), 22 * v.u, o, style = Stroke(1.4f * v.u)) } } }

/** The rows backwards: the corner is known and one arm's number, and the tool is bare. What does the other arm cross? The answer brings all the numbers back. */
@Composable
private fun WornOff(stage: Stage, c: Corner, s: Span3, onNext: () -> Unit) { val q = remember { ShareCorner(listOf(s.r1, s.t), missing = 0, drawn = false) }; var typed by remember { mutableStateOf("") }; var said by remember { mutableStateOf<Int?>(null) }; val back = rememberGlide(0.0); val snd = LocalSounds.current; val n = said; val turn = c.from - s.r1; LaunchedEffect(Unit) { stage.asked() }
    val say = when (n) { null -> "Only 0 and ${s.r2} are left. The corner is '${s.t}°': what does the 'other' arm cross?"; s.r1 -> "Yes, ${s.r1}. The two numbers are as far apart as the corner is wide."; s.t -> "${s.t}° is the corner itself. Its other arm crosses ${s.r1}."; s.r2 + s.t -> "$n lies past ${s.r2}. The other arm is nearer to 0, at ${s.r1}."; else -> "The other arm crosses ${s.r1}. From there to ${s.r2} is ${s.t}°." }
    Page(say, SAGE, line = if (n == null) null else takeAway(s.r2, s.t), pad = { if (n == null) NumberPad(typed, { typed = it }, go = "It crosses") { a -> said = a; stage.answered(q, q.told(a), a == s.r1, look = c.look(), stage = 3, turned = offLevel(c.from)); back.to(1.0, 900) { snd.pop() } } else Keys { Go("See three people read it", onClick = onNext) } }) {
        Scene(if (n == null) "A tool with only 0 and ${s.r2} left on it. The corner is ${s.t} degrees. One arm crosses ${s.r2}, the other a mark without a number." else "All the numbers are back. The arms cross ${s.r1} and ${s.r2}.", tag = "three", fit = half(turn).and(c.from, 150.0, 18f).and(c.end, 150.0, 18f)) { v, pen -> val k = back.f
            tool(v, pen, turn, step = 180); if (k > 0) tool(v, pen, turn, alpha = k); if (k < 1) write(pen, "0", v.at(turn, RIM - 21), 13 * v.u, Hue.first.copy(alpha = 1 - k), (90 - turn).toFloat())
            slice(v, c.from, c.t.toDouble(), 62.0, Hue.slat.copy(alpha = 0.7f)); if (n != null && n != s.r1 && n <= 180) guessArm(v, pen, turn + n, 104.0, "you: $n"); over(v, c); label(pen, "${s.t}°", v.at(c.from + c.t / 2.0, 46.0), 15 * v.u, Hue.ink)
            label(pen, "${s.r2}", v.at(c.end, 142.0), 15 * v.u, Hue.first); label(pen, if (n == null) "?" else "${s.r1}", v.at(c.from, 142.0), 15 * v.u, if (n == null) Hue.you else Hue.first) } } }

/** Tap the numbers at the crossings until the tool gives each person's answer. */
@Composable
private fun MakeThem(c: Corner, s: Span3, people: List<Person>, onNext: () -> Unit) { val picked = remember { mutableStateListOf<Mark3>() }; val found = remember { mutableStateListOf<Person>() }; val buzz = rememberBuzz(); val snd = LocalSounds.current; val w = workings(s, picked); var fresh by remember { mutableStateOf<Person?>(null) }
    fun pick(m: Mark3) { if (m in picked) picked.remove(m) else { if (picked.size == 2) picked.clear(); picked += m }; buzz(); val way = wayOf(picked); fresh = people.firstOrNull { it.how == way }; fresh?.let { if (it !in found) { found += it; snd.good() } } }
    val done = found.size == 3; val f = fresh
    val say = when { done && f != null -> "All three used the same tool. That is how ${f.name} got ${f.says(s)}°."; f != null -> if (f.how == How.END) "That is how ${f.name} got it: 'one' arm only." else if (f.how == How.ROWS) "That is how ${f.name} got it: one number from 'each' row." else "That is how ${f.name} got it: both arms, 'one' row."
        picked.size == 2 -> "Both of those lie at 'one' arm. Tap a number at the other arm."; w != null -> "One number so far. Tap another to take it away."; else -> "Three people, 'one' tool. Tap its numbers to make each answer." }
    Page(say, SAGE, line = w?.first ?: "", pad = { Cards(people, s, { it in found }); Keys { Go("Now help them", done, onClick = onNext) } }) { ToolOn(c, s, picked, true) { pick(it) } } }

/** Give each person the sentence that would help. A sentence that does not fit shows what it would change. */
@Composable
private fun HelpThem(c: Corner, s: Span3, people: List<Person>, new: Boolean, onNext: () -> Unit) { val given = remember { mutableStateMapOf<String, How>() }; var note by remember { mutableStateOf<String?>(null) }; val left = people.filter { it.name !in given }; val p = left.firstOrNull(); val snd = LocalSounds.current; val order = remember { How.entries.shuffled(kotlin.random.Random(s.r1 * 7 + s.r2)) }
    val marks = p?.let { when (it.how) { How.GAP -> listOf(Mark3(0, 0), Mark3(1, 0)); How.END -> listOf(Mark3(1, 0)); How.ROWS -> listOf(Mark3(0, 1), Mark3(1, 0)) } }.orEmpty()
    fun hand(h: How) { val q = p ?: return; if (h == q.how) { given[q.name] = h; note = null; snd.pop() } else note = when { h == How.GAP -> "Then ${q.name} would still say ${q.says(s)}°. That is not this corner."; q.how == How.GAP -> "${q.name} already did that, and got ${s.t}°."; q.how == How.END -> "${q.name} used only 'one' number, so there are no two rows to mix."; else -> "${q.name} did take away. Look at the 'rows' of those two numbers." } }
    Page(if (p == null) "Now all three of them say '${s.t}°'." else note ?: if (new && given.isEmpty()) "${p.name} got ${p.says(s)}° like this. Which note would help ${p.name}?" else "This is what ${p.name} did. Which note would help ${p.name}?", SAGE, line = p?.let { workings(s, marks)?.first } ?: takeAway(s.r1, s.r2), pad = {
        if (p == null) { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { for (x in people) RowScopeCard(x, s.t, true, Modifier.weight(1f)) }; Keys { Go("Next", onClick = onNext) } }
        else Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { for (h in order) Slip(h.help, Modifier.fillMaxWidth(), size = 15f) { hand(h) } } }) { ToolOn(c, s, if (p == null) listOf(Mark3(0, 0), Mark3(1, 0)) else marks, false) } }

/** Turn the tool: the answers of two of them change, one stays. At depth 3 that is asked first. */
@Composable
private fun WhoMoves(c: Corner, s: Span3, people: List<Person>, ask: Boolean, onNext: () -> Unit) { var pick by remember { mutableStateOf<Person?>(null) }; val r1 = rememberGlide(s.r1.toDouble()); var raw by remember { mutableDoubleStateOf(s.r1.toDouble()) }; val now = Span3(r1.v.roundToInt(), r1.v.roundToInt() + s.t); var far by remember { mutableIntStateOf(0) }; val waits = ask && pick == null; val done = far >= 20 && !waits; val stay = people.first { it.how == How.GAP }
    /** Never quite to the end: with an arm on 0, one arm alone would give the corner too. */
    fun to(x: Double) { val y = x.coerceIn(5.0, 175.0 - s.t); far = maxOf(far, abs(y - s.r1).roundToInt()); raw = y; r1.set(y) }
    val say = when { waits -> "The tool will turn now. Tap the answer that will 'stay'."; done -> if (pick == null || pick == stay) "Only ${stay.name}'s way stays at ${s.t}°. The corner never moved." else "${pick!!.name}'s number moved with the tool. Only ${stay.name}'s stays."; else -> "Turn the tool. Watch the three answers." }
    Page(say, SAGE, line = takeAway(now.r1, now.r2), pad = { Cards(people, now, { it == pick || done && it == stay }, { if (it.how == How.GAP) "one row" else if (it.how == How.END) "one arm" else "two rows" }, if (waits) ({ pick = it }) else null)
        Keys { TurnKey(1, on = !waits && now.r1 > 5) { to(r1.v - 5) }; TurnKey(-1, on = !waits && now.r1 < 175 - s.t) { to(r1.v + 5) }; Go("Next", done, onClick = onNext) } }) {
        Scene("A tool that turns about the corner's point. The arms cross ${now.r1} and ${now.r2}.", tag = "three", onDown = { v, at -> !waits && v.far(at) in 24f..165f && run { r1.hold(); raw = r1.v; true } }, onMove = { v, at, by -> to(raw - stepFrom(v.deg(at - by), v.deg(at))) }) { v, pen -> tool(v, pen, c.from - r1.v, alpha = 0.95f); slice(v, c.from, s.t.toDouble(), 62.0, Hue.slat.copy(alpha = 0.7f)); over(v, c)
            for ((d, x) in listOf(c.from to now.r1, c.end to now.r2)) { label(pen, "$x", v.at(d, 146.0), 15 * v.u, Hue.first); label(pen, "${180 - x}", v.at(d, 92.0), 13 * v.u, Hue.second) } } } }
