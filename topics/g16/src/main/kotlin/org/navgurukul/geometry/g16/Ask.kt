package org.navgurukul.geometry.g16

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.MathKeys
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.arc
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.abs

// Questions, each answered in its own place: chalk on the floor, cards on the field, a name built on paper, a photo, a cloth.

/** What the learner said, once they have said it. */
@Stable internal class Told16 { var hinted by mutableStateOf(false); var said by mutableStateOf<String?>(null); var ok by mutableStateOf(false); val open get() = said == null }
@Composable internal fun HintChip(v: Told16, text: String) { if (text.isNotEmpty() && !v.hinted) Chip("Hint", size = 16) { v.hinted = true } }

@Composable internal fun AskIt(stage: Stage, p: Problem, end: () -> Unit) { val v = remember(p) { stage.asked(); Told16() }; val sounds = LocalSounds.current; val q = p as? Quest ?: remember(p) { Make.near(stage.rng, p.difficulty, stage.world) }
    fun tell(given: String, ok: Boolean, look: Look?, turned: Double? = null) { if (!v.open) return; v.said = given; v.ok = ok; stage.answered(q, given, ok, hints = if (v.hinted) 1 else 0, look = look, stage = q.stage, turned = turned); if (ok) sounds.good() else sounds.thud() }
    when (q) { is LastSpot -> AskSpot(stage, q, v, ::tell, end); is OneForTwo -> AskOne(stage, q, v, ::tell, end); is Either -> AskEither(stage, q, v, ::tell, end); is AfterList -> AskAfter(stage, q, v, ::tell, end); is TakeBack -> AskBack(stage, q, v, ::tell, end); is FewestFlips -> AskFlips(stage, q, v, ::tell, end); is NameIt -> AskName(stage, q, v, ::tell, end); is RoundAgain -> AskRound(stage, q, v, ::tell, end); is MendIt -> AskMend(stage, q, v, ::tell, end) } }
private typealias Tell = (String, Boolean, Look?, Double?) -> Unit
private const val GO = "Go on"

// ------------------------------------------------------------------------------------------------ on the dance floor

@Composable private fun AskSpot(stage: Stage, q: LastSpot, v: Told16, tell: Tell, end: () -> Unit) { val n = q.lines.size; val who = NAMES[n]
    val f = remember(q) { Floor16(if (q.row) rowLeaning(stage) else leaning(stage), xs = if (q.row) q.lines else List(n) { 0.0 }, angs = if (q.row) List(n) { 90.0 } else q.lines, at = P(q.from, 0.0), dir = q.from, crossed = !q.row).also { it.shown = if (q.middle) n else 1; it.ruled = q.row } }
    fun put(x: Double) { f.chalk = if (q.row) Math.rint(x).coerceIn(-7.0, 7.0) else norm(Math.rint(x / 15) * 15) }
    val said = v.said; val a = f.chalk; val right = q.all.last()
    val why = if (said == null) "" else if (v.ok) (if (n == 2) "Yes. ${if (q.row) "Gap ${num(f.gap)}, so she is '${num(2 * f.gap)}' along" else "${num(f.gap)}° apart, so she turned '${num(2 * f.gap)}°'"}, and the hand is back." else "Yes. Three flips, so the 'left' hand.")
        else if (said == q.bugAnswers[Bug.FLIPS] || a != null && a.near(right) ) "The spot is right. ${number(n)} flips: right, left, 'right'${if (n > 2) ", 'left'" else ""}." else if (said == q.bugAnswers[Bug.GAP]) (if (q.row) "That is one gap. She goes 'twice' as far: a gap on each side." else "That is the angle once. She turns 'twice' as far.") else if (said == q.bugAnswers[Bug.ORDER]) "That is where she lands if ribbon $n is used 'first'." else "Follow the copies: each is as far behind the ribbon as the one 'before' is in front."
    Place(Hue.floor, if (v.open) "${if (v.hinted) "Follow 'one' dancer at a time" else if (n == 2) "Copy Asha over 1, and the copy over 2" else "Copy over 1, then 2, then 3"}. Where is '$who', and which hand?" else why, low = 118, pad = {
        if (v.open) { Line(6) { if (q.row) AlongKeys(f, "Chalk") { put((f.chalk ?: q.from) + it) } else { Key("Chalk clockwise", Icon.CLOCK) { put((f.chalk ?: q.from) - 15) }; Key("Chalk anticlockwise", Icon.ANTI) { put((f.chalk ?: q.from) + 15) } }; for (o in listOf(true, false)) Chip(if (o) "Left hand" else "Right hand", picked = f.chalkHand == o, size = 16) { f.chalkHand = o } }
            Line { HintChip(v, "one"); Go(Hue.floor, "Check", f.chalk != null && f.chalkHand != null) { val g = q.write(f.chalk!!, f.chalkHand!!); f.shown = n + 1; f.marks = n == 2; tell(g, g == q.answer, f.look, if (q.row) null else q.turned) } } } else Go(Hue.floor, GO) { end() }
    }) { size -> FloorScene(f, size, "spot${v.open}", tellSpot(q, f), stage.still, onChalk = if (v.open) ::put else null) { plot -> ruler(f, q, plot) } } }
private fun number(n: Int) = if (n == 2) "Two" else "Three"
private fun tellSpot(q: LastSpot, f: Floor16) = (if (q.row) "A strip from −7 to 7. Asha stands at ${num(q.from)}. " else "A ring of 360°. Asha stands at ${num(q.from)}°. ") + q.lines.mapIndexed { i, l -> "Ribbon ${i + 1} ${if (q.row) "at ${num(l)}" else "lies along ${num(l)}°"}." }.joinToString(" ") + (f.chalk?.let { " Your chalk: ${num(it)}${if (q.row) "" else "°"}." } ?: "")
/** The strip with its numbers, or the ring with its marks. */
private fun DrawScope.ruler(f: Floor16, q: LastSpot, plot: Plot) { val c = Hue.chalk.copy(alpha = 0.8f); if (q.row) { val y = f.at.y + 2.2 * f.hand; fun g(x: Double, h: Double): Offset { return plot.at(turnedBy(P(x, h), f.turn)) }
        drawLine(c, g(-7.4, y), g(7.4, y), 2.dp.toPx()); for (i in -7..7) drawLine(c, g(i.toDouble(), y - 0.18), g(i.toDouble(), y + 0.18), 2.dp.toPx()) } else for (i in 0 until 24) { val u = P.polar(1.0, f.turn + 15.0 * i); drawLine(c, plot.at(u * (f.far - 0.12)), plot.at(u * (f.far + 0.12)), 2.dp.toPx()) } }

@Composable private fun AskMend(stage: Stage, q: MendIt, v: Told16, tell: Tell, end: () -> Unit) { val sounds = LocalSounds.current; val g = remember(q) { Gig(q.board) }; val run = remember(q) { Run(stage.still) }; rememberFrames(on = run.on) { run.step(it); if (g.phase == Phase.RUN) g.t = run.t }; var shown by remember(q) { mutableStateOf(false) }
    fun play(c: Change) { g.change = c; g.drums(run, sounds) { if (g.phase == Phase.HOME) sounds.good() } }
    val task = g.note.ifEmpty { when (g.phase) { Phase.PLAN -> if (v.hinted && g.change == null) hintFor(g, 1) else "Bring the 'last' dancer to the chalk mark, with one change."; Phase.RUN -> "The drums!"; Phase.MISS -> if (v.said == q.bugAnswers[Bug.GAP]) "${tellMiss(g.miss)} She goes 'twice' as far as the ribbon." else tellMiss(g.miss); Phase.HOME -> (if (shown) "" else "Home! ") + whyMend(q.board.mend, q.board) } }
    Place(Hue.night, task, low = if (g.names.size > 1) 176 else 122, pad = { when { g.phase == Phase.HOME -> Go(Hue.night, GO) { end() }; g.phase == Phase.MISS -> Go(Hue.night, "Show me") { shown = true; play(q.board.mend) }; g.phase == Phase.RUN -> {}
        else -> { GigPad(g); Line { HintChip(v, "half"); Go(Hue.night, "Drums!", g.change != null) { val c = g.change!!; tell(c.says, q.board.solves(c), floorLook(q.board), null); play(c) } } } } }) { size -> DrumFloor(g, size, stage.still) } }

// ------------------------------------------------------------------------------------------------ on the field

@Composable private fun AskEither(stage: Stage, q: Either, v: Told16, tell: Tell, end: () -> Unit) { val turn = remember(q) { 90.0 * stage.rng.nextInt(4) }; val y = remember(q) { Yard(turn, listOf(q.a, q.b), if (q.shown) listOf(q.from) else emptyList(), true) }; val run = rememberRun(stage.still, q); rememberFrames(on = run.on) { y.t = run.t * 2 }; val lit = if (run.on) y.t.toInt().coerceAtMost(1) else -1
    Place(Hue.field, if (v.open) (if (v.hinted) "Think of one start, and walk it 'both' ways. Do they meet?" else if (q.shown) "Same two cards, 'opposite' order. Do Red and Blue end in one place?" else "Same cards, 'opposite' order. Do they meet from 'any' start?") else (if (v.ok) "Yes, they " else "They ") + (if (q.same) "'meet'. ${whyMeet(q.a, q.b)}" else "'part'. ${whyPart(q.a, q.b)}"), low = 150, pad = { CardPair(q.a.text, q.b.text, red = lit, blue = if (lit < 0) -1 else 1 - lit)
        if (v.open) Line { HintChip(v, "both"); for (m in listOf(true, false)) Chip(if (m) "They meet" else "They part", size = 18) { val g = if (m) Either.MEET else Either.PART; tell(g, g == q.answer, y.look, null); y.froms = listOf(q.from); run.go(3.0) { y.t = 2f; y.gone = true } } } else Go(Hue.field, GO, !run.on) { end() }
    }) { size -> YardScene(y, size, "either${v.open}", stage.still, "Drill field with a gate and a tree. ${tellYard(y)}") } }

@Composable private fun AskAfter(stage: Stage, q: AfterList, v: Told16, tell: Tell, end: () -> Unit) { val turn = remember(q) { 90.0 * stage.rng.nextInt(4) }; val y = remember(q) { Yard(turn, q.cards, listOf(q.from), false) }; val run = rememberRun(stage.still, q); val n = q.cards.size; rememberFrames(on = run.on) { y.t = run.t * n }; val lit = if (run.on) y.t.toInt().coerceAtMost(n - 1) else -1; val said = v.said
    val why = if (v.ok) "Yes, exactly there." else if (said == q.bugAnswers[Bug.OWN]) stands(q.cards) else if (said == q.bugAnswers[Bug.ORDER]) "That is where the 'last' card first would lead. Red starts with card 1." else "Follow the path, one card at a time."
    Place(Hue.field, if (v.open) (if (v.hinted) "Find the place after 'each' card. Where does Red 'end'?" else "Red follows the cards from left to right. Tap where Red will 'end'.") else why, low = 150, pad = { if (n == 2) CardPair(q.cards[0].text, q.cards[1].text, red = lit, both = false) else CardRow(q.cards.map { it.text }, lit)
        if (v.open) Line(6) { Nudges("Mark") { d -> val g = turnedBy(d, -turn); val p = y.mark ?: q.from; y.mark = P(Math.rint(p.x + g.x).coerceIn(-6.0, 6.0) + 0.0, Math.rint(p.y + g.y).coerceIn(-6.0, 6.0) + 0.0) }; HintChip(v, "each"); Go(Hue.field, "Check", y.mark != null) { val m = y.mark!!; tell(say(m), (m far q.end) < 0.1, y.look, null); run.go(1.4 * n) { y.t = n.toFloat(); y.gone = true } } } else Go(Hue.field, GO, !run.on) { end() }
    }) { size -> YardScene(y, size, "after${v.open}", stage.still, "Drill field with a gate and a tree. ${tellYard(y)}", grid = q.grid || !v.open, onMark = if (v.open) ({ p -> y.mark = p }) else null) } }

// ------------------------------------------------------------------------------------------------ on paper

@Composable private fun AskOne(stage: Stage, q: OneForTwo, v: Told16, tell: Tell, end: () -> Unit) { val n = remember(q) { Namer() }; val run = rememberRun(stage.still, q); var t by remember(q) { mutableFloatStateOf(if (q.shown) 0f else -1f) }; rememberFrames(on = run.on) { t = run.t * 2 }; val said = v.said; val truth = q.answer
    val why = if (v.ok) "Yes: '$truth'." else when (said) { q.bugAnswers[Bug.CANCEL] -> "The turns cancel, but the two pins do not: '$truth'."; q.bugAnswers[Bug.FLIPS] -> "The second flip turns it back over. In all: '$truth'."; q.bugAnswers[Bug.GAP] -> if (q.how == OneForTwo.Kind.SIDE) "Twice the gap: '$truth'." else "Twice the angle: '$truth'."; else -> "Watch the F. In all: '$truth'." }
    Place(Hue.desk, if (v.open) (if (v.hinted) (if (q.how == OneForTwo.Kind.SIDE || q.how == OneForTwo.Kind.CROSS) "Count the flips: is it 'turned over' in the end? Which one move is it?" else "Add the turns: what is left over? Which 'one' move is it?") else if (q.shown) "${q.first.text.replaceFirstChar { it.uppercase() }}, then ${q.second.text.removePrefix("turn ")}. Make it 'one' move." else "Which 'one' move does the same as these two?") else why, low = 176, pad = {
        if (v.open) { NamePad(n, { HintChip(v, "count") }) { s -> tell(s, s == truth, Look.of(Eff.BOX.take(3)), abs(q.truth.turn).takeIf { it > 1 }); run.go(2.6) { t = 2f } } } else Go(Hue.desk, GO, !run.on) { end() }
    }) { size -> StepsScene(q, size, if (stage.still && !v.open) 2f else t, "Squared paper. ${if (t < 0) "Two steps in words." else "A letter F. " + q.told()}"); if (t < 0 && v.open) StepsNote(q, size) } }

@Composable private fun AskName(stage: Stage, q: NameIt, v: Told16, tell: Tell, end: () -> Unit) { val n = remember(q) { Namer() }; val run = rememberRun(stage.still, q); val truth = q.answer; val said = v.said; val corner = said != null && !v.ok && said == q.bugAnswers[Bug.CORNER]
    val why = if (v.ok) "Yes: '$truth'. A, B and C all land." else if (corner) "A lands, but B or C misses. It is ${aMove(truth)}." else "All three must land: '$truth'."
    Place(Hue.desk, if (v.open) (if (v.hinted) "Check it with 'B' and 'C' too, not only with A. Which 'one' move is it?" else "Which 'one' move takes the ${q.what} ABC on to A′B′C′?") else why, low = 176, pad = {
        if (v.open) { NamePad(n, { HintChip(v, "b") }) { s -> tell(s, s == truth, Look.of(q.shape), abs(q.move.turn).takeIf { it > 1 }); run.go(1.4) } } else Go(Hue.desk, GO, !run.on) { end() }
    }) { size -> val set = rememberGeo(); val art = remember { Kerchief() }; val plot = remember(size) { middle(size, 6.7) }; Squares(6.7, 6)
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Squared paper. A, B, C at ${q.shape.joinToString { say(it) }}. A′, B′, C′ at ${q.to.joinToString { say(it) }}."; shows(Seen("name", plot::at, q)) }) { art.outline(this, plot, q.to); val m = if (corner) q.lure else q.move; val k = if (v.open) 0f else run.ease; val now = if (v.open) q.shape else q.shape.map { m.part(it, k.toDouble()) }
            if (!v.open) art.cloth(this, plot, q.shape, false, 0.25f); art.cloth(this, plot, now, m.over && k > 0.5f, 0.9f); val home = now.indices.filter { !v.open && (now[it] far q.to[it]) < 1e-3 }; art.names(this, plot, set, q.to, listOf("A′", "B′", "C′"), Color(0xFF2448B0), Color.White, home); art.names(this, plot, set, now, listOf("A", "B", "C"), Color(0xFFFFB45E), Hue.dark, emptyList(), skip = home) } } }

// ------------------------------------------------------------------------------------------------ the photo, the kerchief, the cloth

@Composable private fun AskBack(stage: Stage, q: TakeBack, v: Told16, tell: Tell, end: () -> Unit) { val word = remember { sign(stage) }; val a = rememberAlbum(stage.still, q) { Act.after(q.done) }; val picks = remember(q) { mutableStateListOf<Act>() }; var mended by remember(q) { mutableStateOf(false) }; val rack = remember(q) { cards(q.done) }
    val why = if (a.busy) "Running your list." else if (v.ok) "It reads! ${if (q.bugAnswers.isEmpty()) "Here 'any' order works." else "The 'last' tap was undone first."}" else if (mended) "Last tap first: '${q.back.reversed().says()}'." else picks.firstOrNull { p -> q.back.none { it == p } }?.let { strange(it, q.done, q.done.size) } ?: (lies(a.state) + " Start from the 'last' tap.")
    Place(Hue.app, if (v.open) (if (v.hinted) "Undo the 'last' tap first, and then go back one." else if (q.shown) "These taps spoiled the photo. Undo them, 'in order'." else "The photo is 'covered'. Undo these taps, in the right 'order'.") else why, low = 132, pad = {
        if (v.open) { Line(6) { for (c in rack) { val at = picks.indexOf(c) + 1; Tool(c, on = at > 0 || picks.size < q.done.size, picked = at) { if (at > 0) picks.remove(c) else picks += c } } }; Line { HintChip(v, "last"); Go(Hue.app, "Run", picks.size == q.done.size) { val ok = Act.mends(q.done, picks); tell(if (ok) q.answer else picks.says(), ok, photoLook(a.state), null); a.play(picks.toList()) } } }
        else if (!v.ok && !mended) Go(Hue.app, "Show me", !a.busy) { a.state = Act.after(q.done); a.play(q.back.reversed(), end = { mended = true }) } else Go(Hue.app, GO, !a.busy) { end() }
    }) { size -> PhotoScene(a, word, size, "back${v.open}", if (!q.shown && v.open) "The photo is covered by a card." else "A photo of a shop. ${tellPhoto(a.state)}", dim = !q.shown && v.open); Log(q.done, if (v.ok && !a.busy || mended) 0 else q.done.size, Modifier.align(androidx.compose.ui.Alignment.TopCenter)) } }

@Composable private fun AskFlips(stage: Stage, q: FewestFlips, v: Told16, tell: Tell, end: () -> Unit) { val sounds = LocalSounds.current; val d = remember(q) { Drop(q.shape, q.to) }; val run = rememberRun(stage.still, q); rememberFrames(on = run.on) { d.fade = run.ease }; val all = remember(q) { Three.lay(q.shape, q.to) }; val said = v.said?.toIntOrNull() ?: 0
    fun lay() { val k = d.laid.size; if (k < all.size) { d.laid += all[k].let { (a, b) -> a to b - a }; d.fade = 0f; run.go(0.9) { d.fade = 1f; sounds.pop(); lay() } } }
    val why = if (v.ok) "Yes, '${q.count}'." + if (q.count % 2 == 0) " Same side up, so an 'even' number." else " Turned over, so an 'odd' number." else if (said % 2 != q.count % 2) "${if (q.count % 2 == 0) "The 'same' side is up, so the number is even" else "It is 'turned over', so the number is odd"}: ${q.count}." else if (said > q.count) "It can be done with '${q.count}'." else "'${q.count}'. One flip takes A home, but not B and C."
    Place(Hue.dawn, if (v.open) (if (v.hinted) "First: must it be 'turned over', or not? Then count the flips." else "How many flips, at least, bring the kerchief on to the blue outline?") else why, low = 76, pad = {
        if (v.open) Line { HintChip(v, "over"); for (n in 1..4) Chip("$n", size = 21, says = "$n flip${if (n == 1) "" else "s"}") { tell("$n", n == q.count, Look.of(q.to, others = 1), abs(q.move.turn).takeIf { it > 1 }); lay() } } else Go(Hue.dawn, GO, !run.on) { end() }
    }) { size -> val plot = remember(size) { middle(size, 6.6) }; Kerchiefs(d, plot, "flips${v.open}") } }

@Composable private fun AskRound(stage: Stage, q: RoundAgain, v: Told16, tell: Tell, end: () -> Unit) { var typed by remember(q) { mutableStateOf("") }; val n = q.answer.toInt(); val run = rememberRun(stage.still, q); var shown by remember(q) { mutableIntStateOf(2) }; rememberFrames(on = run.on) { shown = 2 + ((n - 2) * run.t).toInt() }; val lean = remember(q) { Math.rint(leaning(stage) / 15) * 15 }
    val r = if (n > 16) 4.0 else 3.3; val first = remember(q) { Move.spin(P.O, 90.0) then Move.slide(P(r, 0)) then Move.spin(P.O, lean + if (q.lines) 0.0 else 40.0) }; val a = lean - q.deg * 0.32; val l1 = remember(q) { Move.flip(P.O, P.polar(1.0, a)) }; val l2 = remember(q) { Move.flip(P.O, P.polar(1.0, a + q.deg)) }
    fun nth(k: Int): Move { if (!q.lines) return first then Move.spin(P.O, q.deg.toDouble() * k); var m = first; for (i in 0 until k) m = m then (if (i % 2 == 0) l1 else l2); return m }
    val laps = q.deg * n / 360; val why = if (q.lines) (if (v.ok) "Yes, '$n'. " else if (v.said == q.bugAnswers[Bug.GAP]) "Each pair of flips turns it ${2 * q.deg}°, not ${q.deg}°. So '$n'. " else "'$n'. ") + (if (v.said == q.bugAnswers[Bug.GAP]) "" else "Every second leaf is turned ${2 * q.deg}°.") else (if (v.ok) "Yes. " else "") + "'$n × ${q.deg}° = ${if (laps == 1) "" else "$laps × "}360°'."
    Place(Hue.table, if (v.open) (if (v.hinted) (if (q.lines) "Two flips make one turn. How 'big' is it, and how many leaves in all?" else "The turns must add up to 'whole' turns. How many prints is that?") else if (q.lines) "Copy it over line 1, then 2, then 1, and on. How many leaves close the 'ring'?" else "Each print turns ${q.deg}° more. How many prints until the ring 'closes'?") else why, low = 176, pad = {
        if (v.open) { MathKeys(typed, { typed = it }, Modifier.padding(horizontal = 4.dp), keys = listOf("1 2 3 4 5", "6 7 8 9 0 del"), max = 3); Line { HintChip(v, "sum"); Tape(typed.ifEmpty { "?" }); Go(Hue.table, "Check", typed.toIntOrNull() != null) { val s = typed.toInt(); tell("$s", s == n, Look.of(listOf(P(0, -1), P(0, 1), P(0.6, 0.8)).map { first.apply(it) }), null); run.go((0.12 * n).coerceIn(1.0, 3.6)) { shown = n } } } } else Go(Hue.table, GO, !run.on) { end() }
    }) { size -> val set = rememberGeo(); val tags = rememberNames(); val art = remember { Leaf() }; val plot = remember(size) { middle(size, r + 1.3) }; val leaves = remember(q) { List(n) { nth(it).frame() } }; Cotton()
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Cotton cloth with ${if (v.open) 2 else n} leaves in a ring${if (q.lines) ", and two lines that cross at ${q.deg}°" else ", the second turned ${q.deg}° from the first"}."; shows(Seen("round", plot::at, q)) }) { val small = if (n > 10) 0.62 else if (n > 7) 0.8 else 1.0
            if (q.lines) for ((i, d) in listOf(a, a + q.deg).withIndex()) { val u = P.polar(1.0, d); val c = if (i == 0) Color(0xFF0B7C8A) else Color(0xFF7A3EC2); drawLine(c, plot.at(u * -30.0), plot.at(u * 30.0), 3.5.dp.toPx(), pathEffect = if (i == 0) null else androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(12.dp.toPx(), 7.dp.toPx()))); badge(set, "${i + 1}", plot.at(plot.gripAt(P.O, u, size, 20.dp.toPx())), c, Color.White, 11.dp.toPx()) }
            if (q.lines) { val d = 1.5; arc(plot, Circle(P.O, d), a, q.deg.toDouble(), Hue.dark, 3.dp); names(plot, tags, listOf(near("${q.deg}°", P.polar(d, a + q.deg / 2.0), a + q.deg / 2.0, Hue.dark, 19f)), paper = Color(0xFFF9EFD8)) }
            for (i in 0 until if (v.open) 2 else shown) art.print(this, plot, leaves[i], 1f, small); for (i in 0..1) badge(set, "${i + 1}", plot.at(leaves[i].o), Color.White, Hue.dark, 9.dp.toPx()); if (!v.open && !run.on) badge(set, "$n", plot.at(leaves[n - 1].o), Hue.gold, Hue.dark, 9.dp.toPx()); drawCircle(Hue.dark, 3.dp.toPx(), plot.at(P.O)) } } }
