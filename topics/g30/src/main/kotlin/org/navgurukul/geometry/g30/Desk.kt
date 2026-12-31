package org.navgurukul.geometry.g30

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.ring
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

internal enum class Tool(val say: String) { COMPASS("Compass"), LATH("Lath"), DOT("Dot") }
/** The part of a ring that the pencil has really been over: [by] degrees anticlockwise from [from]. */
internal class Sweep(val from: Double, val by: Double) { fun has(deg: Double) = by >= 359 || norm(deg - from + 1.5) <= by + 3 }

/**
 * A sheet of paper, a compass and a lath. The compass keeps what it has taken: pull it from one mark to another and it locks, stand its pin on a mark and swing.
 * All of it also works by tapping: two marks to take a gap, one mark to stand on, and a button to swing.
 */
@Stable internal class Desk(window: Window, val letters: List<String>, start: List<Step> = emptyList(), val most: Int = 12, /** Openings are only ever taken from marks. */ val strict: Boolean = false, /** Only these crossings get a letter. */ val only: Set<String>? = null, val dots: List<String> = listOf("M", "N", "S", "T"), /** The hinge has rusted at this width. */ val stuck: Double? = null, /** Here openings may be tried, but no stroke stays. */ val trial: Boolean = false, /** Something else the resting compass must not cover. */ clear: List<P> = emptyList()) {
    val fixed = start.size
    var window by mutableStateOf(window); private set
    var steps by mutableStateOf(start); private set
    /** What was drawn of each swing. A swing that is not here counts as whole. */
    var sweeps by mutableStateOf<Map<Int, Sweep>>(emptyMap()); private set
    var tool by mutableStateOf(Tool.COMPASS); private set
    var held by mutableStateOf<Opening?>(null); private set
    /** At first it lies where it covers nothing. */
    var pin by mutableStateOf(listOf(P(112, 26), P(8, 30), P(246, 26), P(12, 190), P(246, 190), P(8, 120), P(246, 110), P(130, 20), P(200, 26), P(130, 180)).maxBy { c -> (window.ps + clear).minOf { p -> listOf(P(24, 10), P(26, 74), P(26, 120)).minOf { p far (c + it) }.coerceAtMost(78.0) } }); internal set
    var pinOn by mutableStateOf<String?>(null); private set
    var r by mutableStateOf(52.0); internal set
    var deg by mutableStateOf(0.0); internal set
    /** The first mark of a pair, when the second is still to be tapped. */
    var first by mutableStateOf<String?>(null); internal set
    var live by mutableStateOf<Sweep?>(null); internal set
    /** The free end of the lath while it is in the hand. */
    var end by mutableStateOf<P?>(null); internal set
    /** Something the hand should know: why nothing happened. */
    var note by mutableStateOf("")
    var clicks by mutableIntStateOf(0); private set
    val made by derivedStateOf { Made(this.window, steps) }
    /** Marks that can be used: given ones, dots, and crossings the pencil has really made. */
    val marks: List<String> by derivedStateOf { val m = made; m.window.marks.keys.toList() + steps.mapNotNull { (it as? Dot)?.name } + m.shown.filter { drawn(it) && m.at.getValue(it).let { p -> p.x in 3.0..Boards.W - 3 && p.y in 3.0..Boards.W - 3 } } }
    /** The mark that turned out to be the one asked for: it takes the letter of the question. */
    var star by mutableStateOf<String?>(null)
    val called: Map<String, String> by derivedStateOf { val out = LinkedHashMap<String, String>(); var k = 0; for (n in if (only != null) marks else inOrder()) out[n] = if (n == star) "C" else if (n == "C" && star != null) "" else if ('.' !in n) n else if (only != null && n !in only) "" else (letters + more).getOrElse(k++) { i -> "K${i - letters.size - more.size + 1}" }; out }
    /** Marks as they get their letters: crossings that were stood on come first, so that the letters to be seen follow one another. */
    private fun inOrder(): List<String> { val all = marks; val cross = used.filter { it in all }; return all.filter { '.' !in it } + cross + all.filter { '.' in it && it !in cross } }
    /** Letters for crossings beyond the first few, never one that is taken. */
    private val more = ('C'..'Z').map { it.toString() } - letters.toSet() - window.marks.keys - dots.toSet() - setOf("I", "O")
    private fun drawn(id: String): Boolean { val g = window.rails.size; val p = made.at.getValue(id); return id.split(".").take(2).all { val s = it.toInt() - g; val k = made.ring(s); s < 0 || k == null || sweeps[s]?.has((p - k.o.c).dir) != false } }
    fun at(id: String) = made.at.getValue(id)
    /** Crossings that a later stroke stands on, and those that the last stroke made. All others stay small and pale, so that a full paper can still be read. */
    val used by derivedStateOf { used(steps) }
    private val latest by derivedStateOf { (this.window.rails.size + steps.size - 1).toString() }
    fun old(id: String) = '.' in id && id !in used && id != star && id != first && id != pinOn && id.split(".")[1] != latest
    val tip get() = pin + P.polar(r, deg)
    val full get() = steps.size >= most

    /** What the hand can do next with the tool in it. */
    val help: String get() = when (tool) { Tool.LATH -> if (first == null) "Pull the 'lath' from one mark to another." else "Now tap the 'other' mark."; Tool.DOT -> "Tap where the dot goes."
        Tool.COMPASS -> if (held == null) (if (first == null) "Open the 'compass', mark to mark." else "Now tap where the 'pencil' goes.") else if (pinOn == null) "Stand the pin on a 'mark'." else "Pull the 'pencil' round, or carry the hinge." }
    fun pick(t: Tool) { tool = t; first = null; end = null; note = "" }
    fun click() { clicks++ }
    /** The gap between two marks goes into the compass, and the legs lock. */
    fun take(a: String, b: String) { val p = at(a); val q = at(b); held = taken(a, b); r = p far q; pin = p; pinOn = a; deg = (q - p).dir; first = null; note = ""; click() }
    fun guess(wide: Double) { held = Guess(wide); r = wide; first = null }
    fun stand(id: String?, p: P = at(id!!)) { if (pinOn != id && id != null) click(); pin = p; pinOn = id; if (id != null && (tip.x !in 6.0..Boards.W - 6 || tip.y !in 6.0..Boards.W - 6)) deg = (MIDDLE - p).dir }
    fun loosen() { if (stuck != null) { first = null; return }; held = null; pinOn = null; first = null; note = "" }
    init { stuck?.let { held = Guess(it); r = it } }
    /** Another window: the compass goes along, to the same mark, open by the same rule. */
    fun move(w: Window) { window = w; val m = made; held?.let { o -> r = m.wide(o) ?: r }; pinOn?.let { id -> m.at[id]?.let { pin = it } ?: run { pinOn = null } } }
    fun tap(id: String) { note = ""; when (tool) {
        Tool.COMPASS -> if (held != null) stand(id) else if (first == null || first == id || first !in marks) { first = id; pin = at(id); pinOn = id; r = 40.0; deg = -50.0; click() } else take(first!!, id)
        Tool.LATH -> if (first == null) { first = id; click() } else if (first != id) lay(first!!, id) else first = null
        Tool.DOT -> note = "There is a mark here already." } }
    fun lay(a: String, b: String) { first = null; end = null; if (trial) { note = TRIAL; return }; if (full) { note = "No strokes left: take one back."; return }; if (steps.any { it is Lath && setOf(it.a, it.b) == setOf(a, b) }) return; steps = steps + Lath(a, b); click() }
    fun dot(p: P) { if (dots.size == 1 && steps.lastOrNull() is Dot) remove(steps.size - 1); val n = dots.firstOrNull { x -> steps.none { it is Dot && it.name == x } && x !in window.marks } ?: return; val f = window.marks.keys.first(); steps = steps + Dot(n, f, p - at(f)); click() }
    /** The pencil has been over [by] degrees from [from]. The same swing again only makes its arc longer. */
    fun swing(from: Double, by: Double) { val o = held ?: return; val on = pinOn ?: return; val s = Swing(on, o); val was = steps.indexOf(s); val now = if (by >= 359) Sweep(0.0, 360.0) else Sweep(norm(from), by); live = null; if (trial) { note = TRIAL; return }
        if (was >= 0) { if (was in sweeps) sweeps = sweeps + (was to join(sweeps.getValue(was), now)); return }
        if (full) { note = "No strokes left: take one back."; return }
        sweeps = sweeps + (steps.size to now); steps = steps + s; click() }
    private fun join(a: Sweep, b: Sweep): Sweep { if (a.by >= 359 || b.by >= 359) return Sweep(0.0, 360.0); val d = norm(b.from - a.from); if (d <= a.by + 1) return Sweep(a.from, min(360.0, max(a.by, d + b.by))); val e = norm(a.from - b.from); if (e <= b.by + 1) return Sweep(b.from, min(360.0, max(b.by, e + a.by))); return Sweep(0.0, 360.0) }
    /** The same opening, by the same rule, brought from another window. */
    fun bring(d: Desk) { val o = d.held as? Taken; loosen(); note = ""; if (o != null && o.a in window.marks && o.b in window.marks) { take(o.a, o.b); pinOn = null; d.pinOn?.takeIf { it in window.marks }?.let { stand(it); val g = window.ps.first { p -> !p.near(pin, 1e-6) }; deg = (g - pin).dir } ?: run { stand(o.a) } } }
    val canUndo get() = steps.size > fixed
    fun undo() { if (canUndo) remove(steps.size - 1) }
    /** Takes away a step and everything that stood on it. */
    fun remove(i: Int) { steps = steps.take(i); sweeps = sweeps.filterKeys { it < i }; note = ""; first = null; val m = made; if (pinOn != null && pinOn !in m.at) pinOn = null; held?.let { if (m.wide(it) == null) { held = null; pinOn = null } } }
    fun replace(all: List<Step>) { steps = all; sweeps = emptyMap() }
    fun clear() { remove(fixed); loosen() }
}

private const val TRIAL = "Here you only try: strokes stay in window '1'."
private enum class Grip { NONE, MARK, SWING, OPEN, CARRY, LATH, PAPER }
private class Hand { var grip = Grip.NONE; var off = Offset.Zero; var start = 0.0; var sum = 0.0; var lo = 0.0; var hi = 0.0; var down = Offset.Zero; var mark: String? = null; var over: Set<String> = emptySet() }

/**
 * The sheet with the tools on it. [tools]: whether the hand may work here at all. [ghost]: the ring the compass would draw is to be seen before it is drawn. [fold] from 0 to 1 folds the sheet along [crease], bringing [flap] over.
 * [under] draws on the paper before the strokes, [over] after them; [tags] are words to place.
 */
@Composable
internal fun DeskView(desk: Desk, modifier: Modifier = Modifier, tools: Boolean = true, compass: Boolean = true, ghost: Boolean = false, says: String = "", fold: () -> Float = { 0f }, crease: Pair<P, P>? = null, flap: P? = null, stroke: Boolean = true, plan: Made? = null, /** Crossings that show their letter although nothing stands on them. */ named: List<String> = emptyList(), onDraw: () -> Unit = {},
                      tags: List<Tag> = emptyList(), under: DrawScope.(Plot) -> Unit = {}, over: DrawScope.(Plot) -> Unit = {}) {
    val names = rememberNames(); val buzz = rememberBuzz(); val sounds = LocalSounds.current; val hand = remember(desk) { Hand() }
    BoxWithConstraints(modifier.fillMaxSize()) { val dp = LocalDensity.current.density; val size = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); val plot = remember(size, dp) { sheetPlot(size, dp) }
        fun at(p: P) = plot.at(p)
        // Where marks lie close together, one that matters is taken a little sooner than an old crossing nobody used.
        fun nearest(o: Offset, reach: Float = 30f) = desk.marks.minByOrNull { (at(desk.at(it)) - o).getDistance() + if (desk.old(it)) 5 * dp else 0f }?.takeIf { (at(desk.at(it)) - o).getDistance() < reach * dp }
        fun click() { buzz(); sounds.pop() }
        fun down(o: Offset): Boolean { if (!tools) return false; hand.down = o; hand.mark = nearest(o); hand.grip = if (hand.mark != null) Grip.MARK else Grip.PAPER; desk.note = ""
            if (desk.tool == Tool.COMPASS && compass) { val pin = at(desk.pin); val tip = at(desk.tip); val top = hinge(pin, tip, dp); fun leg(f: Offset, from: Float) = (0..6).minOf { ((top + (f - top) * (from + (1 - from) * it / 6f)) - o).getDistance() }
                val byTip = min(leg(tip, 0.55f), (tip - o).getDistance() - 6 * dp); val byPin = min(leg(pin, 0.55f), (pin - o).getDistance()); val byTop = (top - o).getDistance() - 8 * dp
                if (desk.held != null) { val b = minOf(byTip, byPin, byTop); if (b < 26 * dp) { if (b == byTip) { if (desk.pinOn != null) { hand.grip = Grip.SWING; hand.off = tip - o; hand.start = desk.deg; hand.sum = 0.0; hand.lo = 0.0; hand.hi = 0.0; hand.over = emptySet() } else hand.grip = Grip.CARRY } else hand.grip = Grip.CARRY; if (hand.grip == Grip.CARRY) hand.off = pin - o } } }
            return true }
        fun move(o: Offset) { val far = (o - hand.down).getDistance() > 9 * dp; when (hand.grip) {
            Grip.MARK -> if (far) { val m = hand.mark!!; if (desk.stuck != null && desk.tool == Tool.COMPASS) return; if (desk.tool == Tool.LATH) { desk.first = m; hand.grip = Grip.LATH; move2(desk, plot, nearest(o, 24f), o) } else if (desk.tool == Tool.COMPASS && compass) { desk.loosen(); desk.first = null; desk.stand(m); hand.grip = Grip.OPEN; open(desk, plot, nearest(o, 22f)?.takeIf { it != m }, o) } }
            Grip.LATH -> move2(desk, plot, nearest(o, 24f), o)
            Grip.OPEN -> { val was = hand.mark; val m = nearest(o, 22f)?.takeIf { it != desk.pinOn }; if (m != null && m != was) click(); hand.mark = m; open(desk, plot, m, o) }
            Grip.SWING -> { val v = plot.back(o + hand.off) - desk.pin; if (v.len > desk.r * 0.2) { val by = short(v.dir - desk.deg); desk.deg = norm(desk.deg + by); hand.sum += by; hand.lo = min(hand.lo, hand.sum); hand.hi = max(hand.hi, hand.sum); if (hand.hi - hand.lo > 3) desk.live = Sweep(norm(hand.start + hand.lo), min(360.0, hand.hi - hand.lo)) } }
            Grip.CARRY -> { val p = o + hand.off; val m = nearest(p, 17f); if (m != null) { if (desk.pinOn != m) click(); desk.stand(m) } else desk.stand(null, SHEET.keep(plot.back(p))) }
            else -> {} } }
        fun up(o: Offset, tapped: Boolean) { val g = hand.grip; hand.grip = Grip.NONE; val live = desk.live; desk.live = null
            if (tapped) { val m = nearest(o); if (m != null && !(desk.tool == Tool.DOT && desk.dots.size == 1 && m in desk.dots)) { desk.tap(m); click(); if (desk.steps.isNotEmpty()) onDraw() } else if (desk.tool == Tool.DOT) { desk.dot(plot.back(o)); click(); onDraw() }; return }
            when (g) { Grip.SWING -> if (live != null && live.by > 9) { desk.swing(live.from, live.by); click(); onDraw() }
                Grip.OPEN -> { val a = desk.pinOn; val m = nearest(o, 22f); if (a != null && m != null && m != a) { desk.take(a, m); click() } else if (a != null && desk.r > 24 && !desk.strict) { desk.guess(desk.r); click() } else { desk.loosen(); if (desk.strict) desk.note = "Pull from one 'mark' to another." } }
                Grip.LATH -> { val a = desk.first; val m = nearest(o, 26f); desk.end = null; if (a != null && m != null && m != a) { desk.lay(a, m); click(); onDraw() } else { desk.first = null; desk.note = "The 'lath' must lie on two marks." } }
                Grip.CARRY -> if (desk.pinOn == null) desk.note = "Stand the pin on a 'mark'."
                else -> {} } }
        Box(Modifier.fillMaxSize().testTag("desk").finger(::down, { o, _ -> move(o) }, ::up)) {
            Canvas(Modifier.fillMaxSize().semantics { contentDescription = (says.ifEmpty { "Paper with marks" }) + ". " + told(desk) }) { val t = fold(); val m = desk.made; plot.ink.clear(); val sheet = paperRect(); paper(sheet); under(plot)
                clipRect(sheet.left + 8 * density, sheet.top + 8 * density, sheet.right - 8 * density, sheet.bottom - 8 * density) {
                rails(plot, m.window)
                if (stroke) strokes(plot, m, solid = desk.stuck != null) { i -> desk.sweeps[i]?.let { listOf(it.from to it.by) } ?: bits(plan ?: m, i) }
                desk.live?.let { s -> val o = org.navgurukul.geometry.core.geo.Circle(desk.pin, desk.r); swung(plot, o, s.from, s.by, if (desk.pinOn == "A" || desk.steps.none { it is Swing }) Hue.one else Hue.two, desk.held is Guess, 3.2.dp) }
                if (ghost && desk.live == null && desk.held != null && desk.pinOn != null) ring(plot, org.navgurukul.geometry.core.geo.Circle(desk.pin, desk.r), Hue.guess.copy(alpha = 0.75f), 1.8.dp, dash = true) }
                clipRect(sheet.left + 8 * density, sheet.top + 8 * density, sheet.right - 8 * density, sheet.bottom - 8 * density) { over(plot) }
                val used = desk.used; for (id in desk.marks) { val p = m.at.getValue(id); if (id in m.window.marks || '.' !in id) mark(plot, p) else if (!tools && desk.only != null && id !in desk.only && id != desk.star) continue else if (desk.old(id) && id !in named) { drawCircle(Hue.paper, 3.6f * density, plot.at(p)); drawCircle(Hue.soft, 2.4f * density, plot.at(p)); plot.ink.dot(plot.at(p), 3.6f * density) } else found(plot, p, r = if (id in used) 5f else 3.8f) }
                if (tools && desk.tool != Tool.DOT) desk.first?.let { f -> m.at[f]?.let { drawCircle(Hue.brassDark, 17 * density, plot.at(it), style = Stroke(2.5f * density, pathEffect = dashed(density))) } }
                if (t > 0.001f && crease != null && flap != null) { val (a, b) = crease; val from = (b - a) cross (flap - a); clipRect { folded(plot, sheet, a, b, flap, t) { turn -> val w = Window(m.window.marks.mapValues { (_, p) -> if (((b - a) cross (p - a)) * from > 1e-6) turn(p) else p }, m.window.rails); for (rail in w.rails) if (rail.run == Run.PIECE) rails(plot, Window(w.marks, listOf(rail)), Hue.ink.copy(alpha = 0.8f)); run(plot, a, b, sheet, Hue.lath, 3.dp); for ((n, p) in w.marks) if (!samePlace(p, m.window[n])) mark(plot, p, Hue.one, ground = Hue.paperBack) } } }
                val shownLetters = if (desk.only != null || desk.letters.size <= 2) desk.marks.toSet() else m.window.marks.keys + used + desk.steps.mapNotNull { (it as? Dot)?.name } + setOfNotNull(desk.first, desk.star) + named
                // While the sheet is folded, only marks on the side that lies still keep their letters: one on the crease could fall on the dark table.
                names(plot, names, desk.marks.mapNotNull { id -> val p = m.at.getValue(id); val over = if (t > 0.001f && crease != null && flap != null) ((crease.second - crease.first) cross (p - crease.first)) * ((crease.second - crease.first) cross (flap - crease.first)) > -1.0 else false
                    desk.called[id]?.takeIf { it.isNotEmpty() && (id in shownLetters) && (t <= 0.001f || !over && '.' !in id) }?.let { near(it, p, 270.0, if (id in m.window.marks) Hue.ink else Hue.lath, 19f, id) } } + tags, paper = Hue.paper)
                desk.end?.let { e -> desk.first?.let { teak(plot.at(desk.at(it)), plot.at(e)) } }
                if (compass && t <= 0.001f && desk.tool == Tool.COMPASS) compass(plot.at(desk.pin), plot.at(desk.tip), desk.held != null, grip = tools) }
            if (tools) for (id in desk.marks) desk.called[id]?.takeIf { it.isNotEmpty() }?.let { n -> QuietSpot("Mark $n", at(desk.at(id)), 40.dp) { desk.tap(id); onDraw() } } } } }
private fun open(desk: Desk, plot: Plot, m: String?, o: Offset) { val q = if (m != null) desk.at(m) else plot.back(o); desk.r = max(8.0, desk.pin far q); desk.deg = (q - desk.pin).dir }
private fun move2(desk: Desk, plot: Plot, m: String?, o: Offset) { desk.end = if (m != null && m != desk.first) desk.at(m) else plot.back(o) }
private fun told(d: Desk): String { val n = d.called; val held = when (val h = d.held) { is Taken -> "The compass holds ${n[h.a]}${n[h.b]}"; is Guess -> "The compass is open by hand"; else -> "The compass is loose" }; return "Marks ${d.marks.mapNotNull { n[it]?.ifEmpty { null } }.joinToString(", ")}. $held${d.pinOn?.let { ", its pin on ${n[it]}" } ?: ""}. ${d.steps.size} strokes drawn." }

/** The tools within reach of the thumb. */
@Composable internal fun Tools(desk: Desk, kinds: List<Tool> = listOf(Tool.COMPASS, Tool.LATH), hand: Boolean = true, onDraw: () -> Unit = {}, more: @Composable () -> Unit = {}) {
    if (kinds.size > 1) Reach { for (t in kinds) Pick(t.say, on = desk.tool == t, tight = true) { desk.pick(t) }; Pick("Take back", enabled = desk.canUndo, tight = true) { desk.undo() } }
    Reach { if (desk.tool == Tool.COMPASS) { val ready = desk.held != null && desk.pinOn != null
            Pick("Swing", enabled = ready, tight = true) { desk.swing(0.0, 360.0); onDraw() }
            if (desk.held != null && desk.stuck == null) Pick("New opening", tight = true) { desk.loosen() }
            if (hand && desk.stuck == null && !desk.strict && (desk.held is Guess || desk.held == null && desk.first != null)) { Pick("−", says = "Close the legs a little") { desk.guess(max(24.0, desk.r - 12)) }; Pick("+", says = "Open the legs a little") { desk.guess(min(250.0, desk.r + 12)) } }
            if (kinds.size == 1 && desk.canUndo) Pick("Take back", tight = true) { desk.undo() } }
        more() } }
internal fun samePlace(a: P, b: P) = abs(a.x - b.x) + abs(a.y - b.y) < 1e-6
