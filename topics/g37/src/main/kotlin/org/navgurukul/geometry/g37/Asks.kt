package org.navgurukul.geometry.g37

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Mode
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.sans
import kotlin.random.Random

// One question on the day's call sheet: no sack, no set. What stands, what is paint, what can go.

private val PAPER = Color(0xFFFFFDF6)
/** Words to think with, one at a time, about what this question asks. None of them holds an answer. */
internal fun nudges(q: Q) = when (q) { is Certain -> listOf("Take one at a time: 'who told you' that?", "Cover the picture. Which do you still know?", "Could it lean, and keep what is given?")
    is Legs -> if (q.rule.br.twins) listOf("Read the 'bracket': what goes in each socket?", "Go round 'both' triangles. Which pieces match?", "Is there a piece they 'share'?") else listOf("Read the 'bracket': what does it start from?", "What do you have, and what do you want to show?", "Which stone is about the same lines?")
    is Painted -> listOf("Take one line at a time: 'who says so'?", "Is all that it needs 'above' it?", "Cover the picture. Do you still know that line?"); is Build -> listOf("What would give you the 'last' line?", "Which line needs only what is 'given'?", "Is all that a line needs 'above' it?")
    is Spare, is Lend -> listOf("Pretend that one stone is 'gone'.", "What do the others still give you?", "Do they hold the plank a 'second' way?"); is Anew -> listOf("Look at the 'marks', not at the shape.", "Which marks did the proof need?", "Is each of them there?"); is Trick -> emptyList() }

/** What was said, and whether it was right, once it is. */
internal class Told(val right: Boolean, val why: String)

@Composable internal fun Question(stage: Stage, q: Q, hints: Boolean = stage.mode != Mode.PROVE, end: (Boolean) -> Unit) { var told by remember { mutableStateOf<Told?>(null) }; var open by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current; LaunchedEffect(q) { stage.asked() }; val nudge = remember { nudges(q) }
    val answer: (String, Boolean, String) -> Unit = { given, ok, why -> if (told == null) { stage.answered(q, given, ok, hints = open, guess = q.guess, look = q.look, stage = q.stage); if (ok) sounds.good() else sounds.note(260.0); told = Told(ok, why) } }
    val more: @Composable () -> Unit = { if (hints && open < nudge.size && told == null) Soft(if (open == 0) "Nudge" else "One more", Air.SHEET, says = if (open == 0) "Give me a nudge" else "One more nudge") { open++ } }
    val ask = AskState(stage, told, if (told == null && open > 0) nudge[open - 1] else null, answer, { end(told!!.right) }, more)
    Asked(q) { when (q) { is Certain -> AskCertain(q, ask); is Legs -> AskLegs(q, ask); is Painted -> AskPainted(q, ask); is Build -> AskBuild(q, ask); is Spare -> AskSpare(q, ask); is Anew -> AskAnew(q, ask); is Lend, is Trick -> {} } } }
/** Says what is being asked, for tests. */
@Composable internal fun Asked(what: Any, content: @Composable () -> Unit) = key(what) { Box(Modifier.fillMaxSize().semantics { shows(Seen("ask", what)) }) { content() } }
internal class AskState(val stage: Stage, val told: Told?, val nudge: String?, val answer: (String, Boolean, String) -> Unit, val end: () -> Unit, val more: @Composable () -> Unit) { /** The task, or a nudge with what it is about ([goal]) still in sight, or what came of the answer. */ fun say(task: String, goal: String = "") = told?.why ?: nudge?.let { "$it $goal".trim() } ?: task }
@Composable private fun Close(a: AskState, text: String, enabled: Boolean, onSay: () -> Unit) = if (a.told != null) Go("Go on") { a.end() } else Reach { a.more(); Go(text, enabled) { onSay() } }

/** A figure on a card, which can lean over to [to]. */
@Composable internal fun FigureCard(cast: Cast, marks: Collection<Int>, modifier: Modifier, ps: List<P> = cast.even, to: List<P>? = null, bad: Collection<Int> = emptyList(), glow: Collection<Int> = emptyList(), still: Boolean, ground: Color = PAPER, fill: Color = Color(0x52B79CE8), letters: Float = 18f, says: String? = null) { val names = rememberNames(); val lean = rememberRun(still, to); LaunchedEffect(to) { if (to != null) lean.go(1000) }
    val now = if (to == null || lean.v == 0f) ps else if (lean.v == 1f) to else ps.zip(to) { a, b -> a + (b - a) * lean.v.toDouble() }; val f = remember(cast, now) { Drawn2(cast, now) }
    Canvas(modifier.background(ground, RoundedCornerShape(10.dp)).border(1.2.dp, Color(0x40503A20), RoundedCornerShape(10.dp)).semantics { contentDescription = says ?: ("Figure ${cast.names}. Marked as given: " + marks.joinToString(", ") { cast.facts[it].spoken() }.ifEmpty { "nothing" }) }) { val plot = Plot.fit(Span.of(ps + (to ?: emptyList())), size, (if (letters < 16f) 22 else 31).dp.toPx()); figureOn(plot, names, f, marks, glow.flatMap { cast.facts[it].parts() }, if (lean.v == 1f && to != null) bad.flatMap { cast.facts[it].parts() } else emptyList(), hidden = lean.busy, paper = ground, fill = fill, letters = letters) } }

internal enum class Look2 { PLANK, STONE }
/** A claim one can tap. [ok] tells afterwards whether it stands. */
@Composable internal fun Claim(text: String, on: Boolean, enabled: Boolean, kind: Look2 = Look2.PLANK, ok: Boolean? = null, modifier: Modifier = Modifier, tag: String? = null, mark: Boolean = true, size: Int = 17, onClick: () -> Unit) { val wood = kind == Look2.PLANK
    Press(onClick, modifier.semantics { contentDescription = text + (if (on) ", chosen" else "") + (when (ok) { true -> ", stands"; false -> ", does not stand"; null -> "" }) }, color = if (wood) (if (on) Hue.woodLit else Hue.wood) else (if (on) Hue.slateLit else Hue.slate), shape = RoundedCornerShape(if (wood) 5.dp else 9.dp), border = if (on) Color(0xFF7A3CC4) else if (wood) Hue.woodDark else Hue.slateDark, borderWidth = if (on) 3.dp else 1.5.dp, enabled = enabled) {
        Box(Modifier.heightIn(min = 48.dp).widthIn(min = 56.dp).drawBehind { if (wood) for (k in 1..2) drawLine(Hue.grain, Offset(12.dp.toPx(), this.size.height * k / 3f), Offset(this.size.width - 14.dp.toPx(), this.size.height * k / 3f), 1.2.dp.toPx()) }.padding(horizontal = 20.dp, vertical = 8.dp), Alignment.Center) { Geo(kept(text), style = display(size.sp, if (wood) Hue.woodInk else Hue.slateInk).copy(textAlign = TextAlign.Center)) }
        if (ok != null || on && mark) Canvas(Modifier.align(Alignment.TopEnd).size(24.dp)) { val c = Offset(this.size.width - 11.dp.toPx(), 11.dp.toPx()); if (ok != null) verdict(c, ok) else { drawCircle(Color(0xFF7A3CC4), 8.dp.toPx(), c); drawCircle(Color.White, 3.dp.toPx(), c) } } } }
/** Two in a row, as wide as each other. */
@Composable internal fun <X> Pairs(xs: List<X>, gap: Int = 8, one: @Composable (X, Modifier) -> Unit) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(gap.dp)) { for (r in xs.chunked(2)) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) { for (x in r) one(x, Modifier.weight(1f, fill = r.size == 2)) } }
@Composable private fun Desk(content: @Composable ColumnScope.(Int) -> Unit): @Composable BoxWithConstraintsScope.() -> Unit = { val h = maxHeight.value.toInt(); Column(Modifier.fillMaxSize().padding(horizontal = 12.dp), Arrangement.spacedBy(9.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) { content(h) } }

@Composable private fun AskCertain(q: Certain, a: AskState) { val c = q.cast; val m = c.model; var on by remember { mutableStateOf(emptySet<Int>()) }; val done = a.told != null; val fake = q.facts.filter { it !in q.right }; val bend = remember { fake.map { m.bend(maskOf(q.given), it)!! }.maxBy { b -> fake.count { b.off[it] > Model.CLEAR } } }; val off = fake.filter { bend.off[it] > Model.CLEAR }
    Place(a.say("Only ${c.told(q.given)}. Tap all that is 'certain'."), Air.SHEET, high = 74, pad = { Close(a, "That is all", on.isNotEmpty()) { val over = on.filter { it !in q.right }; val missed = q.right.filter { it !in on }; a.answer(q.say(on), on == q.right.toSet(), if (over.isNotEmpty()) "'${c.said[over.firstOrNull { it in off } ?: over[0]]}' only looked right. Keep what is given, and the picture can still lean." else if (missed.isNotEmpty()) "'${c.said[missed[0]]}' is certain too: ${standing(q, missed[0])}." else "Yes, that is all. The rest only looks right: see how the picture can lean.") } }, scene = Desk { h ->
        FigureCard(c, q.given, Modifier.fillMaxWidth().weight(1f).heightIn(max = 300.dp), to = if (done) c.at(bend.ps) else null, bad = off.take(1), still = a.stage.still)
        Pairs(q.facts) { f, mod -> Claim(c.said[f], f in on, !done, ok = if (done) f in q.right else null, modifier = mod) { on = if (f in on) on - f else on + f } } }) }

/** The bracket in words, over its sockets. */
@Composable private fun AskLegs(q: Legs, a: AskState) { val c = q.cast; var br by remember { mutableStateOf(q.brackets.singleOrNull()) }; var legs by remember { mutableStateOf(emptyList<Int>()) }; val done = a.told != null; val b = br; val n = b?.needs?.size ?: 0; val top = c.said[q.plank]; val seats = remember(b, legs) { if (b == null) emptyList() else q.seats(b, legs) }
    fun why(ok: Boolean): String { val r = q.rule; return if (ok) "It holds. ${c.both(legs).let { "'$it'" }} carry '$top'.".replace("carry", if (legs.size == 1) "carries" else "carry") else if (b != null && !b.holds) (if (b == Br.AAA) "Equal corners fix the shape, not the size. '${r.br.plain}' holds: ${c.list(r.legs)}." else "With the corner not between, the triangle can swing. '${r.br.plain}' holds: ${c.list(r.legs)}.") else if (b != null && b != r.br) "That bracket starts from what you want to show. Turned round it holds: '${r.br.plain}'." else "This bracket needs ${b!!.plain}: ${c.list(r.legs)}." }
    Place(a.say(if (b == null) (if (q.words) "" else "These are all certain. ") + "Choose a 'bracket' for the plank, then its stones." else if (q.words) "Tap the certain stones that this 'bracket' needs." else "These are all certain. Tap the stones this 'bracket' needs."), Air.SHEET, high = 74, pad = { Close(a, "That holds it", b != null && legs.size == n) { val ok = q.right(b!!, legs); a.answer(if (ok) q.say(b, q.found(b, legs)!!.legs) else q.say(b, legs), ok, why(ok)) } }, scene = Desk { h ->
        if (q.words) Strip(Make.told(c), Air.SHEET) else FigureCard(c, emptyList(), Modifier.fillMaxWidth().weight(1f).heightIn(max = 240.dp), glow = c.model.let { listOf(q.plank) }, still = a.stage.still)
        Column(horizontalAlignment = Alignment.CenterHorizontally) { Claim(top, false, false, modifier = Modifier.widthIn(min = 230.dp)) {}
            if (b != null) Row(Modifier.background(Hue.iron, RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp)).padding(5.dp), Arrangement.spacedBy(5.dp)) { for ((i, need) in b.needs.withIndex()) { val f = seats.getOrNull(i); Press({ if (!done && f != null) legs = legs - f }, Modifier.semantics { contentDescription = "Socket ${i + 1}, ${need.word}" + if (f != null) ", holds ${c.said[f]}" else ", empty" }, color = if (f == null) Color(0xFF55606F) else Hue.slateLit, shape = RoundedCornerShape(7.dp), enabled = !done && f != null) { Box(Modifier.size(if (n == 3) 102.dp else 150.dp, 50.dp), Alignment.Center) { if (f != null) Geo(c.said[f], Modifier.padding(horizontal = 4.dp), display(15.sp, Hue.slateInk).copy(textAlign = TextAlign.Center)) else T(need.word, sans(14.sp, Color.White, FontWeight.SemiBold, TextAlign.Center)) } } } } }
        if (q.brackets.size > 1) Reach { for (x in q.brackets) Soft(x.plain, Air.SHEET, b == x, !done, says = "Bracket ${x.plain}", size = 15) { if (b != x) { br = x; legs = emptyList() } } }
        Pairs(q.facts) { f, mod -> Claim(c.said[f], f in legs, !done && b != null, Look2.STONE, if (done) (if (f in q.rule.legs || a.told!!.right && f in legs) true else null) else null, mod, mark = false) { legs = if (f in legs) legs - f else if (legs.size < n) legs + f else legs } } }) }

/** Lines of a proof, each with the reason it names. */
@Composable private fun AskPainted(q: Painted, a: AskState) { val c = q.cast; val m = c.model; var on by remember { mutableStateOf<Int?>(null) }; val done = a.told != null; val top = c.said[q.top]
    fun why(ok: Boolean): String { val bad = q.bad ?: return if (ok) "Yes, every line stands on what is above it. '$top' is certain." else "Line $on stands. Here every line rests on what is above it."; val l = q.lines[bad - 1]; val f = c.said[l.fact]; val head = if (ok) "Yes. " else "It is line $bad. "
        return head + when (q.spoil) { Spoil.LOOKS -> "'$f' was not given. It only looks so in the picture."; Spoil.LOOP -> "It uses '$top', and that is what we want to show."; Spoil.REVERSE -> "'${l.br!!.plain.replaceFirstChar { it.uppercase() }}' starts from the wrong end."; else -> if (l.br == Br.AAA) "Three equal corners fix the shape, not the size." else "The corner is not 'between' the two sides, so the triangle can swing." } }
    val to = remember(done) { if (done && q.bad != null) (if (q.spoil == Spoil.REVERSE) null else m.bend(maskOf(q.given), q.top)?.let { c.at(it.ps) }) else null }
    Place(a.say("${c.told(q.given)}. Tap the first line that does not 'stand', if there is one."), Air.SHEET, high = 74, pad = { if (done) Go("Go on") { a.end() } else Reach { a.more(); Soft("All stand", Air.SHEET, on == 0) { on = if (on == 0) null else 0 }; Go("That is it", on != null) { val said = on!!.takeIf { it > 0 }; a.answer(q.say(said), said == q.bad, why(said == q.bad)) } } }, scene = Desk { h ->
        FigureCard(c, q.given, Modifier.fillMaxWidth().weight(1f).heightIn(max = 260.dp), to = to, bad = listOf(q.top), still = a.stage.still, letters = 17f)
        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) { for ((i, l) in q.lines.withIndex()) { val no = i + 1; val from = q.legs(i); Written37(no, c.said[l.fact], if (l.how == How.STEP) l.br!!.let { if (it.twins) it.code + " from " else it.plain + ", from " } + (if (from.size == 1) "line " else "lines ") + from.joinToString(", ") else l.why(), on == no, !done, if (done && q.bad == no) false else null) { on = if (on == no) null else no } } } }) }
/** A line on the call sheet: its number, what it says and why. */
@Composable internal fun Written37(no: Int, says: String, why: String, on: Boolean, enabled: Boolean, ok: Boolean?, onClick: () -> Unit) = Press(onClick, Modifier.fillMaxWidth().semantics { contentDescription = "Line $no. $says. $why" + if (on) ", chosen" else "" }, color = if (on) Color(0xFFFFD9D2) else PAPER, shape = RoundedCornerShape(7.dp), border = if (on) Color(0xFFB01E48) else Color(0x33503A20), borderWidth = if (on) 2.5.dp else 1.dp, enabled = enabled) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 10.dp, vertical = 4.dp), Arrangement.spacedBy(9.dp), Alignment.CenterVertically) { T("$no", display(17.sp, Color(0xFFB01E48))); Geo(kept(says), style = display(16.sp, Air.SHEET.ink)); Geo(why, Modifier.weight(1f), sans(14.sp, Color(0xFF5B4E45), FontWeight.SemiBold, TextAlign.End)); if (ok == false) Canvas(Modifier.size(22.dp)) { verdict(Offset(size.width / 2, size.height / 2), false) } } }

/** The learner writes the proof, line by line. */
@Composable internal fun AskBuild(q: Build, a: AskState, task: String? = null, picture: (@Composable (Modifier) -> Unit)? = null) { val c = q.cast; val m = c.model; var laid by remember { mutableStateOf(emptyList<Line>()) }; var picking by remember { mutableStateOf<Line?>(null) }; val done = a.told != null; val top = c.said[q.top]; val rng = remember { Random(q.answer.hashCode()) }; val reasons = remember { q.cards.associateWith { Make.reasons(q, it, rng) } }
    fun why(ok: Boolean): String { if (ok) return "It stands: line by line, from what is given up to '$top'."; val i = q.firstLoose(laid) ?: return "'$top' is not reached yet."; val l = laid[i]; val f = c.said[l.fact]; return when { l.how == How.LOOKS -> "Nobody gave '$f'. It only looks so in the picture."; l.br!!.holds && q.proof.any { it.out == l.fact } && TURNED[l.br] == q.proof.first { it.out == l.fact }.br -> "Line ${i + 1} starts from the wrong end. Turned round it holds: '${TURNED[l.br]!!.plain}'."; !q.bare && q.top in l.legs -> "Line ${i + 1} uses '$top' before it is shown."; !l.br.holds -> "Line ${i + 1}: '${l.br.plain}' does not fix a triangle."; else -> "Line ${i + 1} stands on something that is not shown above it." } }
    val left = q.cards.filter { x -> laid.none { it.fact == x.fact && (q.bare || it == x) } }
    Place(a.say(task ?: if (picking != null) "Why is '${c.said[picking!!.fact]}' so?" else "${c.told(q.given)}. Tap lines, in order, that show '$top'.", goal = "You want '$top'."), Air.SHEET, high = 74, pad = { if (picking != null) Reach { for (b in reasons.getValue(picking!!)) Soft(b.plain, Air.SHEET, size = 14) { val l = picking!!; picking = null; laid = laid + (if (l.how == How.STEP) l.copy(br = b, legs = emptyList()) else l) } } else Close(a, "That settles it", laid.any { it.fact == q.top }) { val ok = q.right(laid); a.answer(q.given(laid), ok, why(ok)) } }, scene = Desk { h ->
        if (picture != null) picture(Modifier.fillMaxWidth().weight(1f).heightIn(max = 270.dp)) else FigureCard(c, q.given, Modifier.fillMaxWidth().weight(1f).heightIn(max = 270.dp), still = a.stage.still, letters = 17f)
        if (laid.isNotEmpty()) Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(3.dp)) { val bad = if (done) q.firstLoose(laid) else null; for ((i, l) in laid.withIndex()) Written37(i + 1, c.said[l.fact], if (l.how == How.STEP) (if (l.br!!.twins) l.br.code else l.br.plain) else l.why(), false, !done, if (bad == i) false else null) { laid = laid.take(i) } }
        if (!done && left.isNotEmpty()) Pairs(left, 6) { l, mod -> Press({ if (q.bare && l.how == How.STEP) picking = l else { picking = null; laid = laid + l } }, mod.semantics { contentDescription = "Lay ${c.said[l.fact]}" + if (q.bare && l.how == How.STEP) "" else ", ${if (l.how == How.STEP) l.br!!.plain else l.why()}" }, color = if (picking == l) Hue.woodLit else Hue.wood, shape = RoundedCornerShape(5.dp), border = Hue.woodDark, borderWidth = 1.2.dp) {
            Column(Modifier.widthIn(min = 164.dp).heightIn(min = 62.dp).padding(horizontal = 8.dp, vertical = 5.dp).align(Alignment.Center), Arrangement.spacedBy(1.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) { Geo(kept(c.said[l.fact]), style = display(16.sp, Hue.woodInk)); Geo(if (q.bare && l.how == How.STEP) "why?" else if (l.how == How.STEP) (if (l.br!!.twins) "${l.br.code}: ${l.legs.joinToString(", ") { kept(c.said[it]) }}" else l.br.plain) else l.why(), style = sans(13.sp, Hue.woodInk, FontWeight.SemiBold, TextAlign.Center)) } } } }) }

@Composable private fun AskSpare(q: Spare, a: AskState) { val c = q.cast; val m = c.model; var on by remember { mutableStateOf(emptySet<Int>()) }; var none by remember { mutableStateOf(false) }; val done = a.told != null; val top = c.said[q.top]
    fun by(f: Int) = m.prove(maskOf(q.stones - f), q.top)!!.let { p -> (p.lastOrNull { it.br.twins } ?: p.last()).br.plain }
    fun why(ok: Boolean): String { val over = on.filter { it !in q.spare }; val missed = q.spare.filter { it !in on }; return when { over.isNotEmpty() -> "Without '${c.said[over[0]]}' the rest can all be true, and '$top' false: see the picture."; missed.isNotEmpty() -> "'${c.said[missed[0]]}' could go. The others still carry it: ${by(missed[0])}."; q.spare.isEmpty() -> "Yes. Here every stone is needed."; else -> "Yes. Without '${c.said[q.spare[0]]}' it still stands: ${by(q.spare[0])}." } }
    val over = on.firstOrNull { it !in q.spare }; val to = remember(done) { if (done && over != null) c.at(m.bend(maskOf(q.stones - over), q.top)!!.ps) else null }
    Place(a.say(if (q.words) "Tap every stone that 'could go' alone, with the plank still up." else "One stone will be taken. Tap every one that 'could go' with the plank still up."), Air.SHEET, high = 74, pad = { if (done) Go("Go on") { a.end() } else Reach { a.more(); Soft("None", Air.SHEET, none, says = "None can go") { none = !none; on = emptySet() }; Go("That is all", none || on.isNotEmpty()) { val ok = on == q.spare.toSet(); a.answer(q.say(on), ok, why(ok)) } } }, scene = Desk { h ->
        if (q.words && to == null) Strip(Make.told(c), Air.SHEET) else FigureCard(c, if (over != null && done) q.stones - over else q.stones, Modifier.fillMaxWidth().weight(1f).heightIn(max = 300.dp), to = to, bad = listOf(q.top), still = a.stage.still)
        Claim(top, false, false, modifier = Modifier.widthIn(min = 250.dp)) {}
        Pairs(q.stones) { f, mod -> Claim(c.said[f], f in on, !done, Look2.STONE, null, mod) { none = false; on = if (f in on) on - f else on + f } } }) }

@Composable private fun AskAnew(q: Anew, a: AskState) { val c = q.cast; val m = c.model; var on by remember { mutableStateOf(emptySet<Int>()) }; var none by remember { mutableStateOf(false) }; val done = a.told != null; val top = c.said[q.top]
    fun why(ok: Boolean): String { val over = on.filter { it !in q.right }; val missed = q.right.filter { it !in on }; return when { over.isNotEmpty() -> { val lack = q.stones.first { it !in q.cards[over[0]].marks }; "Figure ${over[0] + 1} is not marked '${c.said[lack]}'. " + if (m.measure(q.cards[over[0]].ps).off[q.top] < Model.NEAR) "It may look right, but nothing makes it so." else "The proof cannot start there." }; missed.isNotEmpty() -> "Figure ${missed[0] + 1} has both marks, so the proof holds there too. Nothing needs measuring."; else -> "Yes. Where both marks are, the proof holds, and nothing needs measuring." } }
    Place(a.say("Shown once: '${c.both(q.stones)}' give '$top'. On which figures is it 'certain'?", goal = "'${c.both(q.stones)}' gave '$top'."), Air.SHEET, high = 74, pad = { if (done) Go("Go on") { a.end() } else Reach { a.more(); Soft("None", Air.SHEET, none, says = "On none of them") { none = !none; on = emptySet() }; Go("That is all", none || on.isNotEmpty()) { val ok = on == q.right.toSet(); a.answer(q.say(on), ok, why(ok)) } } }, scene = Desk { h ->
        for (r in q.cards.indices.chunked(2)) Row(Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = 190.dp), Arrangement.spacedBy(9.dp)) { for (i in r) { val f = q.cards[i]; Press({ none = false; on = if (i in on) on - i else on + i }, Modifier.weight(1f).semantics { contentDescription = "Figure ${i + 1}, marked ${f.marks.joinToString(", ") { c.facts[it].spoken() }}" + if (i in on) ", chosen" else "" }, color = PAPER, shape = RoundedCornerShape(12.dp), border = if (i in on) Color(0xFF7A3CC4) else Color(0x40503A20), borderWidth = if (i in on) 3.5.dp else 1.dp, enabled = !done) {
            FigureCard(f.put, f.marks, Modifier.fillMaxSize().padding(start = 4.dp, top = 26.dp, end = 4.dp, bottom = 4.dp), ps = remember(f) { f.put.at(f.ps) }, still = true, letters = 15f, says = ""); T("${i + 1}", display(16.sp, Color(0xFFB01E48)), Modifier.align(Alignment.TopStart).padding(start = 10.dp, top = 3.dp)); if (done) Canvas(Modifier.align(Alignment.TopEnd).size(30.dp)) { verdict(Offset(size.width - 15.dp.toPx(), 15.dp.toPx()), i in q.right) } else if (i in on) Canvas(Modifier.align(Alignment.TopEnd).size(30.dp)) { drawCircle(Color(0xFF7A3CC4), 8.dp.toPx(), Offset(size.width - 15.dp.toPx(), 15.dp.toPx())) } } } } }) }
