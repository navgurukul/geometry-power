package org.navgurukul.geometry.g16

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.arrow
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.abs

// For each wrong idea: something to do with your hands in which it breaks, then one fresh question that would show it.

private typealias On = (String) -> Unit

@Composable internal fun Mending(stage: Stage, bug: String) { var kept by remember(bug) { mutableStateOf<String?>(null) }; val q = remember(bug) { Make.showing(stage.rng, bug, stage.world) }; val on: On = { kept = it }
    if (kept != null) AskIt(stage, q) { val (w, s) = RULES[bug] ?: RULES.getValue(Bug.GAP); stage.done(Keepsake(w, s, kept!!)) }
    else when (bug) { Bug.ORDER -> SameStart(stage, on); Bug.FLIPS -> HandByHand(stage, on); Bug.UNDO -> OnTop(stage, on); Bug.CANCEL -> TwoPins(stage, on); Bug.OWN -> GateStands(stage, on); Bug.CORNER -> ThreeCorners(stage, on); else -> TwiceAsFar(stage, on) } }
private val RULES = mapOf(
    Bug.ORDER to ("Steps and a turn in another order end in another place, wherever you start." to "1 then 2 ≠ 2 then 1"),
    Bug.FLIPS to ("One flip turns it over. The next flip turns it back." to "2 flips → same side up"),
    Bug.GAP to ("Move the ribbon, and the copy goes twice as far." to "ribbon g → copy 2g"),
    Bug.UNDO to ("What was done last lies on top: undo it first." to "1, 2 → undo 2, 1"),
    Bug.CANCEL to ("Turns that add up to nothing bring back the facing, not always the place." to "two pins → a slide"),
    Bug.OWN to ("'Towards the gate' is the same way for everyone, however you have turned." to "turn, then slide"),
    Bug.CORNER to ("One corner at home is not enough. Check three." to "A → A′, B → B′, C → C′"))

// ------------------------------------------------------------------------------------------------ order-free: drag the start, and they never meet

@Composable private fun SameStart(stage: Stage, next: On) { val sounds = LocalSounds.current; val y = remember { stage.asked(); val n = 2 + stage.rng.nextInt(2); Yard(90.0 * stage.rng.nextInt(4), listOf(Deck.slide(n, 0), Deck.turn(if (stage.rng.nextBoolean()) 90 else -90)), listOf(P(-3, 1)), true) }; val run = rememberRun(stage.still); rememberFrames(on = run.on) { y.t = run.t * 2 }; var beat by remember { mutableIntStateOf(0) }; val places = remember { mutableStateListOf<P>() }; var gap by remember { mutableStateOf("") }
    fun apart(): Double { val p = y.froms[0]; return y.spot(p, false, 2f) far y.spot(p, true, 2f) }
    fun start(p: P) { if (beat != 1 && beat != 2 || run.on) return; if (p == y.froms[0]) return; if ((Deck.walk(y.cards, p) + Deck.walk(y.cards.reversed(), p)).any { abs(it.x) > 6.6 || abs(it.y) > 6.6 }) return; y.froms = listOf(p); y.t = 2f; if (p !in places) places += p }
    fun swap() { beat = 2; places.clear(); y.cards = listOf(y.cards[0], Deck.slide(0, 3)); y.froms = listOf(P(-3, 1)); y.gone = false; run.go(2.6) { y.t = 2f; y.gone = true; sounds.good() } }
    val much = num(apart()); val enough = places.size >= if (beat == 1) 4 else 2; if (beat == 1 && gap.isEmpty()) gap = much
    val task = when (beat) { 0 -> "Same two cards, read from 'opposite' ends. Send Red and Blue off."; 1 -> if (!enough) "They part. Drag their 'start': can you make them meet?" else "Always '$much' steps apart. The 'order' does it, not the start."; else -> if (run.on) "Now both cards are steps." else if (!enough) "Two cards of steps, and they meet. 'Drag' their start again." else "They meet from 'anywhere'. Steps can swap; a step and a turn cannot." }
    Place(Hue.field, task, low = 190, pad = { val lit = if (run.on) y.t.toInt().coerceAtMost(1) else -1; CardPair(y.cards[0].text, y.cards[1].text, red = lit, blue = if (lit < 0) -1 else 1 - lit)
        if (beat == 0) Go(Hue.field, "Send them", !run.on) { run.go(2.8) { y.t = 2f; y.gone = true; beat = 1; sounds.thud() } } else { if (!run.on) Tape("$much steps apart"); Line { Nudges("Start", !run.on) { d -> start(y.froms[0] + turnedBy(d, -y.q).let { P(Math.rint(it.x), Math.rint(it.y)) }) } }; if (enough) if (beat == 1) Go(Hue.field, "Change a card") { swap() } else Go(Hue.field, "Next") { next("With steps and a turn they ended $gap steps apart. With two cards of steps they met.") } }
    }) { size -> YardScene(y, size, "start$beat", stage.still, "Drill field with a gate and a tree. ${tellYard(y)}", onMark = if (beat > 0) ::start else null) } }

// ------------------------------------------------------------------------------------------------ flips-stay-flip: lay ribbons and read the hands

@Composable private fun HandByHand(stage: Stage, next: On) { val sounds = LocalSounds.current; val f = remember { stage.asked(); Floor16(rowLeaning(stage), xs = listOf(-5.0), at = P(-6.5, 0.0)).also { it.shown = 2 } }; val run = rememberRun(stage.still); rememberFrames(on = run.on) { f.newest = run.ease }; var said by remember { mutableStateOf<Boolean?>(null) }; val n = f.xs.size; val rib = remember { listOf(-1.0, 3.5) }
    fun lay() { if (run.on || n > 2) return; f.xs += rib[n - 1]; f.newest = 0f; run.go(0.8) { f.newest = 1f; f.shown = f.xs.size + 1; if (f.xs.size == 2) sounds.good() else sounds.pop() } }
    val task = if (said != null) "${if (said == false) "Yes. " else ""}Each 'two' flips cancel, and ten is five twos: the 'right' hand." else when { run.on -> "A copy of the copy."; n == 1 -> "One flip: the scarf goes to the 'left' hand. Lay another ribbon."; n == 2 -> "The second flip brought it 'back' to the right hand. Lay one more."; else -> "R, L, R, L. After 'ten' ribbons, which hand would hold the scarf?" }
    Place(Hue.floor, task, low = 124, pad = { Tape(f.chain().take(f.shown).joinToString(" → ") { if (it.over) "L" else "R" })
        if (n < 3 || run.on) Go(Hue.floor, "Lay a ribbon", !run.on) { lay() } else if (said == null) Line { for (o in listOf(true, false)) Chip(if (o) "Left hand" else "Right hand") { said = o; stage.answered(Told("last-spot", 0.35, hand(false), mapOf(Bug.FLIPS to hand(true))), hand(o), !o, guess = 0.5, look = f.look, stage = 2); if (!o) sounds.good() else sounds.thud() } } else Go(Hue.floor, "Next") { next("R → L → R → L: three ribbons, and the scarf changed hands three times.") }
    }) { size -> FloorScene(f, size, "hands", "Dance floor. ${f.chain().take(f.shown).withIndex().joinToString(" ") { (i, m) -> "${NAMES[i]}'s scarf is in her ${hand(m.over)}." }}", stage.still) } }

// ------------------------------------------------------------------------------------------------ gap-once: bring Chand to the ring

@Composable private fun TwiceAsFar(stage: Stage, next: On) { val sounds = LocalSounds.current; val f = remember { stage.asked(); Floor16(rowLeaning(stage), xs = listOf(-5.5, -2.0), at = P(-7, 0.0)).also { it.loose = setOf(1); it.chalk = 4.0; it.reach = { -3.0..1.5 } } }; val run = rememberRun(stage.still); var beat by remember { mutableIntStateOf(0) }; var plan by remember { mutableDoubleStateOf(0.0) }; var from by remember { mutableDoubleStateOf(0.0) }; var to by remember { mutableDoubleStateOf(0.0) }; rememberFrames(on = run.on) { f.xs[1] = mix(from, to, run.ease) }; var most by remember { mutableDoubleStateOf(0.0) }; var missed by remember { mutableStateOf<Double?>(null) }
    val rib = f.xs[1] + 2; val chand = f.last
    fun settle() { most = maxOf(most, f.last); if (beat == 0 && f.last.near(4.0)) { sounds.good(); f.loose = emptySet(); f.chalk = null; beat = 1 } }
    fun pull() { from = 0.0; to = plan; missed = null; f.aim = null; run.go(1.0) { f.xs[1] = to; if (f.last.near(1.0)) { sounds.good(); f.chalk = null; beat = 3 } else { sounds.thud(); missed = plan } } }
    fun set(by: Double) { if (run.on) return; missed = null; f.xs[1] = 0.0; plan = (plan + by).coerceIn(-3.5, 1.5); f.aim = if (plan == 0.0) null else plan }
    val task = when (beat) { 0 -> if (most > 4.1) "Too far! Bring 'Chand' back to the chalk ring." else "Chand must go '4' steps, to the ring. 'Pull' ribbon 2 to bring her there."; 1 -> "The ribbon went '2' and she went '4': half before it, half behind it."; 2 -> missed?.let { "The ribbon went ${num(abs(it))} ${if (it < 0) "back" else "on"}, so she went '${num(2 * abs(it))}'. She needed 3 back." } ?: "Now she must come '3' back. How far should the 'ribbon' go?"; else -> "Yes: '1.5' for the ribbon makes '3' for her." }
    Place(Hue.floor, task, low = 124, pad = { when (beat) { 0 -> { Tape("ribbon ${num(rib)} → Chand ${num(chand)}"); Line { AlongKeys(f, "Pull") { f.pull(1, 0.5 * it); settle() } } }
        1 -> { Tape("ribbon 2 → Chand 4"); Go(Hue.floor, "Next") { beat = 2; f.chalk = 1.0 } }
        2 -> { Line { AlongKeys(f, "Ribbon", !run.on) { set(0.5 * it) }; Tape("ribbon ${num(plan)}") }; Go(Hue.floor, "Pull it", plan != 0.0 && !run.on && missed == null) { pull() } }
        else -> { Tape("ribbon −1.5 → Chand −3"); Go(Hue.floor, "Next") { next("Ribbon 2 on, Chand 4 on. Ribbon 1.5 back, Chand 3 back.") } } }
    }) { size -> FloorScene(f, size, "twice$beat", "Dance floor. Ribbon 2 has moved ${num(rib)}. Chand has moved ${num(chand)}.", stage.still, onPulled = { most = maxOf(most, f.last) }, onLift = { settle() }) } }

// ------------------------------------------------------------------------------------------------ undo-same-order: what lies on top comes off first

@Composable private fun OnTop(stage: Stage, next: On) { val sounds = LocalSounds.current; val word = remember { stage.asked(); sign(stage) }; val a = rememberAlbum(stage.still) { Move.STAY }; val done = remember { listOf(Act.FLIP, if (stage.rng.nextBoolean()) Act.RIGHT else Act.LEFT) }; val turn = done[1]; var made by remember { mutableIntStateOf(0) }; val back = remember { mutableStateListOf<Act>() }; var won by remember { mutableStateOf(false) }; var lost by remember { mutableStateOf(false) }; var check by remember { mutableIntStateOf(0) }
    val spoiled = remember { Act.after(done) }
    fun undo(t: Act) { back += t; a.play(listOf(t), end = { if (back.size == 2) { if (a.state.same(Move.STAY)) { won = true; sounds.good() } else { lost = true; sounds.thud() } } else sounds.pop() }) }
    val task = if (made < 2) (if (made == 0) "This photo reads well. Spoil it: first '${Act.FLIP.says}'." else "Then '${turn.says}'.") else if (won) (if (lost) "It reads! The turn came last, so it had to go 'first'." else if (check == 2) "Upside down! Only 'last first' brings it home." else if (check == 1) "The flip first, then the turn." else "It reads! Would the 'other' order work too?") else if (back.size == 2 && !a.busy) "Upside down! You undid the 'flip' while the turn still lay on top." else if (back.isEmpty()) "Now bring it back. What do you undo 'first'?" else "And then?"
    Place(Hue.app, task, low = 124, pad = { if (made < 2) Tool(done[made], on = !a.busy) { a.play(listOf(done[made]), end = { made++; sounds.pop() }) }
        else if (won) { if (lost || check == 2) Go(Hue.app, "Next") { next("${done.says()}. It came home with ${listOf(turn.undo, Act.FLIP).says().replaceFirstChar { it.lowercase() }}.") } else Go(Hue.app, "Try it", check == 0) { check = 1; a.state = spoiled; a.play(listOf(Act.FLIP, turn.undo), end = { check = 2; sounds.thud() }) } }
        else if (back.size == 2) Go(Hue.app, "Put it back", !a.busy) { a.state = spoiled; back.clear() }
        else Line { for (t in listOf(Act.FLIP, turn.undo)) Tool(t, on = !a.busy && t !in back) { undo(t) } }
    }) { size -> PhotoScene(a, word, size, "top$made", "A photo of a shop. ${tellPhoto(a.state)}"); if (made > 0) Log(done.take(made), if (won && check == 0) 0 else made, Modifier.align(Alignment.TopCenter)) } }

// ------------------------------------------------------------------------------------------------ turns-cancel: one letter, two pins

internal class Pins(val q: Double, val from: P)
@Composable private fun TwoPins(stage: Stage, next: On) { val sounds = LocalSounds.current; val pins = remember { stage.asked(); val q = 90.0 * stage.rng.nextInt(4); Pins(q, turnedBy(P(-2, 2.2), q)) }; var beat by remember { mutableIntStateOf(0) }; var one by remember { mutableDoubleStateOf(0.0) }; var two by remember { mutableDoubleStateOf(0.0) }; var far by remember { mutableDoubleStateOf(4.0) }; val run = rememberRun(stage.still); var a0 by remember { mutableDoubleStateOf(0.0) }; var a1 by remember { mutableDoubleStateOf(0.0) }; rememberFrames(on = run.on) { if (run.on) { val v = mix(a0, a1, run.ease); if (beat == 0) one = v else two = v } }
    fun pin(x: Double) = turnedBy(P(x, 0), pins.q)
    fun all(): Move = Move.spin(P.O, one) then Move.spin(pin(far), two)
    fun swing(by: Double) { if (run.on) return; if (beat == 0) { one = (one + by).coerceIn(-90.0, 0.0); if (one < -89.5) { one = -90.0; beat = 1; sounds.pop() } } else if (beat == 1) { two = (two + by).coerceIn(0.0, 90.0); if (two > 89.5) { two = 90.0; beat = 2; sounds.thud() } } }
    fun step(to: Double) { a0 = if (beat == 0) one else two; a1 = to; run.go(0.25) { if (beat == 0) one = to else two = to; swing(0.0) } }
    fun move(x: Double) { far = x.coerceIn(0.0, 4.0); if (far < 0.2 && beat == 3) { far = 0.0; beat = 4; sounds.good() } }
    val what = one(all()); val task = when (beat) { 0 -> "Lead the F a 'quarter turn clockwise' round pin 1."; 1 -> "Now a 'quarter turn anticlockwise', but round pin 2."; 2 -> "The turns add up to nothing, but the F is not home. It has 'moved'."; 3 -> if (far == 4.0) "Drag 'pin 2' towards pin 1. When does the F come home?" else "Nearer pins, a shorter slide. Go on."; else -> "Home! Only round the 'same' pin do the two turns cancel." }
    Place(Hue.desk, task, low = 124, pad = { if (beat > 1) Tape(what); when (beat) { 0 -> Line { Key("Turn clockwise", Icon.CLOCK) { step((Math.rint(one / 15) * 15 - 15).coerceAtLeast(-90.0)) } }; 1 -> Line { Key("Turn anticlockwise", Icon.ANTI) { step((Math.rint(two / 15) * 15 + 15).coerceAtMost(90.0)) } }; 2 -> Go(Hue.desk, "Next") { beat = 3 }
        3 -> { val (away, near) = listOf(Icon.RIGHT to Icon.LEFT, Icon.UP to Icon.DOWN, Icon.LEFT to Icon.RIGHT, Icon.DOWN to Icon.UP)[(pins.q / 90).toInt()]; Line { Key("Pin 2 nearer", near) { move(Math.rint(far) - 1) }; Key("Pin 2 away", away, far < 4) { move(Math.rint(far) + 1) } } }; else -> Go(Hue.desk, "Next") { next("Round two pins 4 apart, a turn there and back was: ${one(Move.spin(P.O, -90.0) then Move.spin(pin(4.0), 90.0))}.") } }
    }) { size -> val set = rememberGeo(); val card = remember { Eff() }; val plot = remember(size) { middle(size, 6.5) }; val here = Move.slide(pins.from); var held by remember { mutableStateOf(false) }; Squares(6.5, 6)
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Squared paper with a letter F and two pins, ${num(far)} apart. The F: ${if (what == "stay in place") "in its first place" else what}."; shows(Seen("pins$beat", plot::at, pins, far)) }.fingerFor(if (beat == 3) "pin" else "turn$beat", onDown = { o -> val p = plot.back(o); held = if (beat == 3) (p far pin(far)) < 1.8 else beat < 2; held }, onMove = { o, by -> val p = plot.back(o); val b = plot.back(o - by); if (beat == 3) { if (held) { far = (far + ((p - b) dot pin(1.0))).coerceIn(0.0, 4.0) } } else if (beat < 2) { val c = if (beat == 0) P.O else pin(far); swing(short((p - c).dir - (b - c).dir)) } }, onUp = { _, _ -> held = false; if (beat == 3) move(Math.rint(far)) })) {
            val end = (here then all()).frame(); card.draw(this, plot, here.frame(), if (beat == 4) 1f else 0.30f); val mid = beat == 1; if (mid) card.draw(this, plot, (here then Move.spin(P.O, one)).frame(), 0.30f); if (beat < 4) card.draw(this, plot, end); if (beat in 2..3) arrow(plot, here.apply(P.O), end.o, Color(0xFF0B7C8A), 4.dp)
            for (k in 1 downTo 0) { val at = plot.at(if (k == 0) P.O else pin(far)); val c = if (k == 0) Color(0xFF0B7C8A) else Color(0xFF7A3EC2); if (k == beat || k == 1 && beat == 3) drawCircle(c.copy(alpha = 0.22f), 22.dp.toPx(), at); badge(set, "${k + 1}", at + if (far < 0.8) androidx.compose.ui.geometry.Offset((k * 2 - 1) * 9.dp.toPx(), 0f) else androidx.compose.ui.geometry.Offset.Zero, c, Color.White, 12.dp.toPx()) } } } }

// ------------------------------------------------------------------------------------------------ own-right: the gate stands still

@Composable private fun GateStands(stage: Stage, next: On) { val sounds = LocalSounds.current; val from = P(2, -1); val y = remember { stage.asked(); Yard(90.0 * stage.rng.nextInt(4), listOf(Deck.turn(90), Deck.slide(3, 0)), listOf(from), false) }; val run = rememberRun(stage.still); var goal by remember { mutableFloatStateOf(1f) }; var since by remember { mutableFloatStateOf(0f) }; rememberFrames(on = run.on) { y.t = since + (goal - since) * run.t }; var beat by remember { mutableIntStateOf(0) }; var note by remember { mutableStateOf("") }; val tried = remember { mutableStateListOf<Int>() }
    fun walk(a: Float, b: Float, end: () -> Unit) { since = a; goal = b; y.t = a; run.go(1.4f.times(b - a).toDouble()) { y.t = b; end() } }
    fun check() { val m = y.mark!!; val right = Deck.end(y.cards, from); val own = Deck.ownRight(y.cards, from); if ((m far right) < 0.1) { note = ""; walk(1f, 2f) { beat = 2; y.mark = null; sounds.good() } } else { sounds.thud(); note = if ((m far own) < 0.1) "That is where Red 'faces'. The card says 'gate', and gates stand still." else "Count '3' crosses from Red, straight towards the gate."; y.mark = null } }
    val task = when (beat) { 0 -> "First card: 'a quarter turn left' round the pole."; 1 -> if (run.on) "And he goes towards the gate." else note.ifEmpty { "Next: '3 steps towards the gate'. Tap where Red will stand." }; else -> if (tried.size < 2) "Now give Red 'another' turn first. Do his 3 steps change?" else "However he turns, 'towards the gate' is the same way on the field." }
    Place(Hue.field, task, low = 190, pad = { CardPair(y.cards[0].text, y.cards[1].text, red = if (run.on) y.t.toInt().coerceAtMost(1) else -1, both = false)
        when (beat) { 0 -> Go(Hue.field, "Turn", !run.on) { walk(0f, 1f) { beat = 1; sounds.pop() } }; 1 -> Line { Nudges("Mark", !run.on) { d -> val p = y.mark ?: y.spot(from, false, 1f); y.mark = (p + turnedBy(d, -y.q)).let { P(Math.rint(it.x).coerceIn(-6.0, 6.0) + 0.0, Math.rint(it.y).coerceIn(-6.0, 6.0) + 0.0) } }; Go(Hue.field, "Check", y.mark != null && !run.on) { check() } }
            else -> { Line(6) { for ((d, s) in listOf(90 to "Quarter left", 180 to "Half turn", -90 to "Quarter right")) Chip(s, picked = y.cards[0].anti == d.toDouble(), on = !run.on, size = 16) { y.cards = listOf(Deck.turn(d), Deck.slide(3, 0)); walk(0f, 2f) { if (d != 90 && d !in tried) tried += d; sounds.pop() } } }; if (tried.size >= 2) Go(Hue.field, "Next", !run.on) { next("After three different turns, 3 steps towards the gate went the same way.") } } }
    }) { size -> YardScene(y, size, "gate$beat", stage.still, "Drill field with a gate and a tree. ${tellYard(y)}", onMark = if (beat == 1 && !run.on) ({ p -> note = ""; y.mark = p }) else null) } }

// ------------------------------------------------------------------------------------------------ one-corner-enough: slide, then see B and C

@Composable private fun ThreeCorners(stage: Stage, next: On) { val sounds = LocalSounds.current; val q = remember { stage.asked(); Make.name(stage.rng, Move.Way.SPIN, 0.0, "cloth") }; var by by remember { mutableStateOf(P.O) }; var deg by remember { mutableDoubleStateOf(0.0) }; var beat by remember { mutableIntStateOf(0) }; val run = rememberRun(stage.still); val home = q.to[0] - q.shape[0]; val need = short(q.move.turn); val truth = one(q.move)
    fun slide(d: P, drop: Boolean) { by += d; if (drop) { by = P(Math.rint(by.x), Math.rint(by.y)); if ((by far home) < 0.1) { by = home; beat = 1; sounds.pop() } } }
    fun swing(d: Double, drop: Boolean) { deg = short(deg + d); if (drop && abs(short(deg - need)) < 5) { deg = need; beat = 2; sounds.good() } }
    fun now(): List<P> { val s = q.shape.map { it + by }; return s.map { turnedBy(it - s[0], deg) + s[0] } }
    val task = when (beat) { 0 -> "Slide the cloth until corner 'A' lies on A′."; 1 -> if (abs(deg) < 1) "A is home, but 'B' and 'C' are not. Turn the cloth round A." else "Turn it until 'B' is home too."; else -> if (run.on) "Here is one move for all of it." else "All 'three' are home. One move does it: ${aMove(truth)}." }
    Place(Hue.desk, task, low = 124, pad = { when (beat) { 0 -> Nudges("Slide") { slide(it, true) }; 1 -> Line { Key("Turn anticlockwise", Icon.ANTI) { swing(Math.rint(deg / 15) * 15 - deg + 15, true) }; Key("Turn clockwise", Icon.CLOCK) { swing(Math.rint(deg / 15) * 15 - deg - 15, true) } }; else -> Line { Chip("Show the one move", on = !run.on) { run.go(1.5) { sounds.good() } }; Go(Hue.desk, "Next", !run.on) { next("A slide brought A home. B and C came home only with a turn: ${aMove(truth).replace("'", "")}.") } } }
    }) { size -> val set = rememberGeo(); val art = remember { Kerchief() }; val plot = remember(size) { middle(size, 6.7) }; Squares(6.7, 6)
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Squared paper. A, B, C at ${now().joinToString { say(it) }}. A′, B′, C′ at ${q.to.joinToString { say(it) }}."; shows(Seen("corners$beat", plot::at, q, now())) }.fingerFor("c$beat", onDown = { beat < 2 }, onMove = { o, d -> val p = plot.back(o); val b = plot.back(o - d); if (beat == 0) slide(p - b, false) else if (beat == 1) { val c = q.to[0]; swing(short((p - c).dir - (b - c).dir), false) } }, onUp = { _, _ -> if (beat == 0) slide(P.O, true) else if (beat == 1) swing(0.0, true) })) {
            art.outline(this, plot, q.to); val t = if (beat == 2 && run.on) q.shape.map { q.move.part(it, run.ease.toDouble()) } else now(); if (beat == 2 && run.on) art.cloth(this, plot, q.shape, false, 0.25f); if (beat == 1) for (i in 1..2) if ((t[i] far q.to[i]) > 0.2) side(plot, t[i], q.to[i], Color(0xFFD02B2B), 2.5.dp, dash = true); art.cloth(this, plot, t, false, 0.9f)
            val done = t.indices.filter { (t[it] far q.to[it]) < 1e-3 }; art.names(this, plot, set, q.to, listOf("A′", "B′", "C′"), Color(0xFF2448B0), Color.White, done); art.names(this, plot, set, t, listOf("A", "B", "C"), Color(0xFFFFB45E), Hue.dark, emptyList(), skip = done) } } }
