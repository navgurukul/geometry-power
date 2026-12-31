package org.navgurukul.geometry.g29

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.rememberBuzz

// One question, drawn on the thing it is about. What is typed stands in the figure itself, and the reason is drawn into it.

/** A question's figure in its place. One spoke is 1. */
internal class Fig(val q: Q, look: Look, rng: Random) {
    /** Where the figure's places are before it is turned. */
    val at: Map<String, P> = when (val t = q.task) {
        is Task.Meets -> mapOf("O" to P.O, "N" to P(t.d / t.r, 0.0), "L" to P(t.d / t.r, -1.25), "R" to P(t.d / t.r, 1.25)); is Task.Fly -> mapOf("O" to P.O, "T" to t.t.tip, "E" to t.t.at(Touch.FLIGHT)); is Task.Wet -> mapOf("O" to P.O) + t.yard.guests.associate { it.name to it.p }
        is Task.Square -> { val h = t.m / 2.0; when (t.part) { Task.Part.SPOKE -> mapOf("O" to P.O, "T" to P(1.0, 0.0), "X" to P(1.0, kotlin.math.tan(t.m * PI / 180))); Task.Part.PAIR -> mapOf("O" to P.O, "A" to P.polar(1.0, h), "B" to P.polar(1.0, -h), "X" to P(1 / cos(h * PI / 180), 0.0)); Task.Part.CHORD -> mapOf("O" to P.O, "T" to P.polar(1.0, h), "Q" to P.polar(1.0, -h)) } }
        is Task.Pot -> { val s = Stand(t.ab.toDouble(), t.bc.toDouble(), t.ca.toDouble()); val m = (s.a + s.b + s.c) / 3.0; val g = s.ps.maxOf { it far m } / 1.6; mapOf("A" to (s.a - m) / g, "B" to (s.b - m) / g, "C" to (s.c - m) / g, "O" to (s.o - m) / g) }
        is Task.Far -> mapOf("O" to P.O, "T" to P(1.0, 0.0), "X" to P(1.0, t.t / t.r)); is Task.Lean -> mapOf("O" to P.O, "T" to P(1.0, 0.0), "X" to P(1.0, 1.5), "Y" to P(1.0, -0.65), "Q" to P.polar(1.0, t.arc.toDouble())) + if (t.far) mapOf("C" to P.polar(1.0, t.arc + (360 - t.arc) * 0.56)) else emptyMap()
        is Task.Proof -> { val f = t.chase.figure; listOf("O", "A", "B", "C", "E", "P", "T").filter { it in f }.associateWith { f[it] / 3.0 } } }
    private val body = when (val t = q.task) { is Task.Pot -> listOf("A", "B", "C"); is Task.Wet -> listOf("O", t.yard.guests[0].name); is Task.Square, is Task.Far, is Task.Lean, is Task.Proof -> at.keys.filter { it != "Y" }; is Task.Fly -> listOf("O", "T", "E"); is Task.Meets -> listOf("O", "L", "R") }.map(at::getValue)
    /** Yards and throws say their directions in degrees, so they are never turned as a whole; their places are anywhere round the ring anyway. */
    val mirror = q.task !is Task.Fly && q.task !is Task.Wet && q.task !is Task.Meets && rng.nextBoolean(); private val seen = body.map(::side)
    val turn = if (q.task is Task.Fly || q.task is Task.Wet) 0.0 else look.lean(rng, seen); val shrink = if (q.typed) 1 - (if (q.task is Task.Lean || q.task is Task.Proof) 0.18 else 0.30) * look.small else 1.0
    private fun side(p: P) = if (mirror) P(-p.x, p.y) else p
    operator fun get(n: String) = side(at.getValue(n))
    /** How it was really drawn. */
    val look = Look.of(seen.map { spin(it, P.O, turn) * shrink }, room = 2.6)
    /** Everything that has to be on the sheet. */
    val room: List<P> = when (val t = q.task) { is Task.Wet -> List(24) { P.polar(2.24, it * 15.0) }; is Task.Fly -> List(24) { P.polar(if (t.back) 2.65 else 2.3, it * 15.0) }; is Task.Pot -> listOf("A", "B", "C").map(::get); else -> List(24) { P.polar(1.0, it * 15.0) } + at.keys.map(::get) }
    fun view(size: Size, pad: Float) = View.fit(room, size, pad + size.minDimension * (1 - shrink).toFloat() / 2, turn)
}

@Composable
internal fun AskView(stage: Stage, q: Q, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val buzz = rememberBuzz(); val fig = remember(q) { Fig(q, stage.pose(), Random(q.key)) }; val scope = rememberCoroutineScope()
    var typed by remember(q) { mutableStateOf("") }; var given by remember(q) { mutableStateOf<String?>(null) }; var hints by remember(q) { mutableIntStateOf(0) }; var why by remember(q) { mutableStateOf(false) }; var note by remember(q) { mutableStateOf<String?>(null) }
    var idea by remember(q) { mutableStateOf<Touch.Idea?>(null) }; var line by remember(q) { mutableStateOf<List<P>>(emptyList()) }; var stroke by remember(q) { mutableStateOf<List<P>>(emptyList()) }; var drew by remember(q) { mutableStateOf(false) }; var slant by remember(q) { mutableDoubleStateOf(0.0) }; var mark by remember(q) { mutableIntStateOf(-1) }; val task = q.task; var way by remember(q) { mutableIntStateOf(if (task is Task.Wet && !task.free) task.yard.cards[0] else 0) }
    val chase = (task as? Task.Proof)?.chase; var spot by remember(q) { mutableStateOf(chase?.open?.first() ?: "") }; var known by remember(q) { mutableStateOf(mapOf<String, Int>()) }; var busy by remember(q) { mutableStateOf(false) }
    LaunchedEffect(q) { stage.asked(); if (chase != null) withContext(Dispatchers.Default) { chase.reasoner } }; val right = given == q.answer; val shown = right || why; val run by rememberRun(q.takeIf { shown }, stage.still, 1500); val miss by rememberRun(q.takeIf { given != null && !right }, stage.still, 900)
    fun say(s: String, guess: Double) { if (given != null) return; val g = q.heard(s) ?: run { note = "I can't read that number."; return }; given = g; note = null; val ok = g == q.answer; stage.answered(q, g, ok, hints, guess, look = fig.look, stage = q.stage, turned = abs(fig.turn).let { if (it > 180) 360 - it else it }); if (ok) sound.good() else sound.thud() }
    fun bet(i: Touch.Idea, ps: List<P>, hand: Boolean, to: Double) { if (given != null) return; idea = i; line = ps; drew = hand; slant = to; sound.pop() }
    fun sayPath() { val t = (task as Task.Fly).t; val i = idea ?: return; say(when (i) { Touch.Idea.ON -> q.answer; Touch.Idea.OUT -> q.bugAnswers.getValue(Bug.OUT); Touch.Idea.BACK -> q.bugAnswers.getValue(Bug.OTHER); Touch.Idea.BEND -> Make.BENDS; Touch.Idea.SLANT -> "${slant.roundToInt()}".let { if (it == q.answer) "${(slant.roundToInt() + 20) % 360}" else it } }, if (drew) 0.1 else 0.25).also { t.a } }
    fun sayMark() { if (mark < 0) return; if (task is Task.Fly) say("${mark * 15}", 1 / 24.0) else { val y = (task as Task.Wet).yard; if (way == 0) return; val plan = Yard(y.guests, listOf(way), y.marks); if (plan.wins(listOf(mark))) say(q.answer, 1.0 / y.marks) else say(plan.write(listOf(mark)), 1.0 / y.marks) } }
    fun write(s: String) { val c = chase; if (c == null) { say(s, 0.0); return }; val n = s.toIntOrNull(); if (n == null) { note = "Whole degrees will do."; return }; if (spot == c.goal) { say(s, 0.0); return }; if (busy) return; busy = true; val at = spot
        scope.launch { val ok = withContext(Dispatchers.Default) { c.holds(at, n) }; busy = false; if (given == null) { if (ok) { known = known + (at to n); typed = ""; note = null; sound.pop(); buzz(); spot = (c.open + c.goal).firstOrNull { it !in known } ?: c.goal } else { sound.thud(); typed = ""; note = "∠$at does not come to $n° here. What do you 'know' about its arms?" } } } }
    val marks = when (task) { is Task.Fly -> if (task.back) 24 else 0; is Task.Wet -> task.yard.marks; else -> 0 }; fun hold(m: Int) { if (given == null && m != mark) { mark = m; sound.pop() } }
    val g = given; val words = note ?: if (g == null) (if (hints > 0) q.hints[hints - 1] else q.ask(stage.depth)) else if (shown) q.why else q.means(g)
    val hint: @Composable () -> Unit = { if (hints < q.hints.size) Pick(if (hints == 0) "Hint" else "One more hint") { hints++; note = null } else Pick("The question") { hints = 0; note = null } }
    Place(words, { Ground(q) }, high = if (q.typed) 194 else 192, pad = {
        if (g == null) when (task) {
            is Task.Meets -> { hint(); Reach { for ((n, w) in listOf(0 to "Misses", 1 to "Touches", 2 to "Cuts")) Pick(w, icon = beadIcon(n)) { say("$n", 0.33) } } }
            is Task.Fly -> if (task.back) { Reach { Pick("", says = "One place back on the rim", icon = spinIcon(-1)) { hold(Math.floorMod(max(mark, 0) - 1, 24)) }; Pick("", says = "One place on along the rim", icon = spinIcon(1)) { hold(Math.floorMod(mark + 1, 24)) }; hint() }; Go("From here", mark >= 0) { sayMark() } }
                else { hint(); Reach { val order = remember(q) { PATHS.shuffled(Random(q.key)) }; for ((i, says) in order) Pick("", on = idea == i, says = says, icon = pathIcon(task.t, i), wide = 46) { bet(i, laid(drawnBy(i), task.t), false, 0.0) } }; Go("Let go", idea != null) { sayPath() } }
            is Task.Wet -> { Reach { if (task.free) for (w in listOf(1, -1)) Pick("", on = way == w, says = if (w > 0) "Spin it anticlockwise" else "Spin it clockwise", icon = spinIcon(w)) { way = w; sound.pop() }; if (marks > 12) { Pick("−5°", says = "5 degrees back on the rim") { hold(Math.floorMod(max(mark, 0) - 1, marks)) }; Pick("+5°", says = "5 degrees on along the rim") { hold(Math.floorMod(mark + 1, marks)) } }; hint() }; Go("Spin", mark >= 0 && way != 0) { sayMark() } }
            else -> Keys(typed, { typed = it; note = null }, q.unit, root = task is Task.Far, point = task is Task.Far || task is Task.Pot, done = if (chase != null && spot != chase.goal) "Write" else "Done", more = { if (chase != null) for (a in chase.open + chase.goal) if (a !in known) Pick("∠$a", on = spot == a, enabled = !busy, says = "Corner $a") { spot = a; typed = ""; note = null }; hint() }) { write(it) } }
        else if (shown) { Reach { Sum(q.sum, 18, true) }; Go("Go on", run >= 1f || !stage.still && run > 0.6f) { onDone() } }
        else Go("Show me why") { why = true } }) {
        val size = constraints.box(); val d = k.d; val v = remember(size, q) { fig.view(size, (if (task is Task.Pot || q.typed) 34 else 14) * d) }; val o = v.at(P.O)
        Canvas(Modifier.fillMaxSize().testTag("figure").semantics { contentDescription = says(q) + if (known.isEmpty()) "" else ". Found: " + known.entries.joinToString { "${it.key} ${it.value} degrees" } }
            .fingerFor(given == null, onDown = { p -> if (given != null) false else if (task is Task.Fly && !task.back) { stroke = listOf(v.back(p)); true } else marks > 0 && (p - o).getDistance().let { it > 0.35f * v.u && it < 1.5f * v.u } || chase != null }, onMove = { p, _ -> if (task is Task.Fly && !task.back) stroke = stroke + v.back(p) else if (marks > 0) hold(Math.floorMod((o.dirTo(p) * marks / 360).roundToInt(), marks)) },
                onUp = { p, tapped -> if (task is Task.Fly && !task.back) { val ps = stroke + v.back(p); if (!tapped) Touch.read(ps, task.t)?.let { bet(it, ps, true, (ps.last() - ps.first()).dir) }; stroke = emptyList() } else if (marks > 0) hold(Math.floorMod((o.dirTo(p) * marks / 360).roundToInt(), marks))
                    else if (chase != null) (chase.open + chase.goal).filter { it !in known }.minByOrNull { a -> (middle(fig, v, a, d) - p).getDistance() }?.takeIf { near(middle(fig, v, it, d), p, 46 * d) }?.let { spot = it; typed = ""; note = null } })) {
            sheet(k, fig, v, Shown(shown, run, if (g == null || shown) 0f else miss, typed, line, stroke, mark, way, idea, spot, known, g)) } } }

/** What has been done so far, for the picture. */
internal class Shown(val why: Boolean, val run: Float, val miss: Float, val typed: String, val line: List<P>, val stroke: List<P>, val mark: Int, val way: Int, val idea: Touch.Idea?, val spot: String, val known: Map<String, Int>, val given: String?)
/** A place inside a corner of the figure, where its size is written. */
private fun middle(f: Fig, v: View, corner: String, d: Float): Offset { val at = v.at(f["${corner[1]}"]); val a = at.dirTo(v.at(f["${corner[0]}"])); val b = at.dirTo(v.at(f["${corner[2]}"])); val by = swing(a, b); return at.toward(a + by / 2, 40 * d) }

/** The figure in words, with everything that is told and nothing that is asked. */
internal fun says(q: Q): String = when (val t = q.task) {
    is Task.Meets -> "A disc with a spoke of ${nice(t.r)} ${t.unit}. A straight thread passes ${nice(t.d)} ${t.unit} from its middle"
    is Task.Fly -> if (t.back) "A ring that goes round ${if (t.t.way > 0) "anticlockwise" else "clockwise"}. The end of a straight path lies outside it, going to ${nice(t.t.dir)} degrees" else "A ring that goes round ${if (t.t.way > 0) "anticlockwise" else "clockwise"}. The place where it lets go is at ${nice(t.t.a)} degrees"
    is Task.Wet -> "An umbrella from above. " + t.yard.guests.joinToString { "${it.name} at ${nice(it.f)} degrees, ${nice(it.d, 2)} spokes away" }
    is Task.Square -> when (t.part) { Task.Part.SPOKE -> "A ring with middle O. A line from X touches it at T. The corner at O is ${t.m} degrees"; Task.Part.PAIR -> "A ring with middle O. Lines from X touch it at A and at B. The corner at O is ${t.m} degrees"; Task.Part.CHORD -> "A ring with middle O. A line cuts it at T and at Q. The corner at O is ${t.m} degrees" }
    is Task.Pot -> "A stand with bars AB ${t.ab}, BC ${t.bc} and CA ${t.ca} centimetres. A pot touches all three" + if (t.told) ". From C it is ${t.z} centimetres to the pot" else ""
    is Task.Far -> "A ring with middle O. The line from X touches it at T. " + if (t.askR) "OX is ${t.d}, XT is ${nice(t.t)} centimetres" else if (t.gap) "The spoke is ${t.r} centimetres, and X is ${t.d - t.r} centimetres past the rim" else "The spoke is ${t.r}, and OX is ${t.d} centimetres"
    is Task.Lean -> if (t.far) "A ring with middle O. TX touches it at T. T, Q and C are on the rim. The corner between TQ and the spoke OT is ${nice(abs(90 - t.arc / 2.0))} degrees, and ${if (t.arc > 180) "O lies between TX and TQ" else "TQ lies between TX and O"}. C is on the other side of TQ from X" else "A ring with middle O. TX touches it at T. From T to Q it is ${t.arc} degrees of rim"
    is Task.Proof -> "A ring with middle O and lines. The corner ${t.chase.told} is ${t.chase.x} degrees" }

private val INK = Color(0xFF243B53)
/** Draws the question, what was answered, and then the reason. */
private fun DrawScope.sheet(k: Kit29, f: Fig, v: View, s: Shown) { val q = f.q; val d = k.d; val o = v.at(P.O); val u = v.u; val run = s.run; fun at(n: String) = v.at(f[n])
    // A wrong size is drawn, dashed, so that it can be seen beside the corner that is there.
    val lie = if (s.given != null && !s.why && q.unit == "°") s.given.toDoubleOrNull()?.takeIf { it > 0 && it < 180 } else null
    fun ghost(c: String) { if (lie == null) return; val p = at("${c[1]}"); val a = p.dirTo(at("${c[0]}")); val by = swing(a, p.dirTo(at("${c[2]}"))); val e = p.toward(a + (if (by < 0) -1 else 1) * lie * easy(s.miss), u * 0.62f); rod(k, p, e, Color.White, 5f); rod(k, p, e, Hue.cut, 3f, true); if (s.miss > 0.5f) tag(k, "${s.given}°", e, Hue.cut, 17f) }
    val ask = if (lie != null) null else if (s.typed.isEmpty() || s.why) "?" else s.typed + if (q.unit == "°") "°" else ""; val hot = Hue.clothDark
    fun ring() = disc(k, o, u, q.stuff)
    fun ink(a: String, b: String, c: Color, w: Float = 3.4f, dash: Boolean = false) = if (c == Hue.rib && !dash) spoke(k, at(a), at(b), w) else rod(k, at(a), at(b), if (c == Hue.rib) Hue.ribDark else c, w, dash)
    /** The straight line of the question. It runs over the ground as well, so it has a pale edge. */
    fun way(a: Offset, b: Offset, c: Color, w: Float = 3.6f) { rod(k, a, b, Color.White.copy(alpha = 0.75f), w + 3f); rod(k, a, b, c, w) }
    fun mark(c: String, color: Color, r: Float = 28f, label: String? = null, wash: Float = 0.22f, size: Float = 17f) = between(k, at("${c[1]}"), at("${c[0]}"), at("${c[2]}"), color, r, label, wash, size)
    fun letter(n: String, from: Offset = o, far: Float = 20f) { val p = at(n); val g = p - from; val l = max(1f, g.getDistance()); tag(k, n, p + g * (far * d / l), INK, 16f) }
    /** The letter of the middle, away from the lines that leave it. */
    fun hub(vararg to: String) { var g = Offset.Zero; for (n in to) { val w = at(n) - o; g += w / max(1f, w.getDistance()) }; val l = g.getDistance(); drawCircle(INK, 3.4f * d, o); tag(k, "O", if (l < 0.15f) o + Offset(0f, 18 * d) else o - g * (18 * d / l), INK, 15f) }
    fun length(a: String, b: String, text: String?, color: Color, away: Offset) { if (text == null) return; val m = mix(at(a), at(b), 0.5f); val w = at(b) - at(a); val n = Offset(-w.y, w.x) / max(1f, w.getDistance()); val side = if ((m + n - away).getDistance() > (m - n - away).getDistance()) 1f else -1f; tag(k, text, m + n * (side * 20 * d), color, 17f) }
    when (val t = q.task) {
        is Task.Meets -> { ring(); val spoke = P.polar(1.0, 140.0); spoke(k, o, v.at(spoke), 4f); tag(k, "${nice(t.r)} ${t.unit}", v.at(spoke * 0.55), Hue.ribDark, 16f); drawCircle(INK, 3.4f * d, o)
            if (t.drawn || s.why) { way(at("L"), at("R"), Hue.path); rod(k, o, at("N"), Hue.pathDark, 2.4f, true); tag(k, "${nice(t.d)} ${t.unit}", mix(o, at("N"), 0.5f) + Offset(0f, 18 * d), Hue.pathDark, 16f) }
            else { val a = v.at(P(0.80, -1.22)); val b = v.at(P(1.22, -1.22)); val c = v.at(P(1.22, 1.22)); val e = v.at(P(0.80, 1.22)); val p = k.path; p.rewind(); p.moveTo(a.x, a.y); p.lineTo(b.x, b.y); p.lineTo(c.x, c.y); p.lineTo(e.x, e.y); p.close(); rod(k, o, v.at(P(0.8, 0.0)), Hue.pathDark, 2.4f, true); drawPath(p, Color(0xFFF7ECD2)); drawPath(p, Color(0xFF8A7748), style = k.dashed(1.8f)); way(v.at(P(t.d / t.r, -1.42)), v.at(P(t.d / t.r, -1.22)), Hue.path); way(v.at(P(t.d / t.r, 1.42)), v.at(P(t.d / t.r, 1.22)), Hue.path); tag(k, "${nice(t.d)} ${t.unit}", v.at(P(0.42, 0.0)) + Offset(0f, 18 * d), Hue.pathDark, 16f) }
            if (s.why && run > 0) { if (power(t.d / t.r, 1.0, v.u, size.minDimension * 0.27f) >= 2) glass(k, v, t, easy(run)) else { val off = t.d / t.r; val half = Wire.inside(off, 1.0) / 2 * easy(run); if (off < 1) for (y in listOf(-half, half)) { drawCircle(Color.White, 8.5f * d, v.at(P(off, y))); drawCircle(Hue.cut, 6.5f * d, v.at(P(off, y))) } else rod(k, v.at(P(1.0, 0.0)), v.at(P(off, 0.0)), Hue.cut, 5f) } } }
        is Task.Fly -> { val c = o; val turned = Throw(t.t.a, t.t.way); val end = v.at(turned.at(if (t.back) Touch.FLIGHT else 2.05)); val tip = v.at(turned.tip); val hide = t.back && !s.why; thing(k, c, u, t, hide)
            around(k, c, u * 0.60f, if (hide) t.t.a + 150 else t.t.a - t.t.way * 62, t.t.way, if (t.kind == Task.Kind.DROP) Color.White else Hue.clothDark)
            if (t.back) { val from = v.at(turned.at(1.25)); wet(k, from, end, 1f, if (t.kind == Task.Kind.DROP) 0.8f else 0f); arrowHead(k, mix(from, end, 0.55f), from.dirTo(end), Hue.pathDark, 10f, 3.4f); if (t.kind != Task.Kind.DROP) rider(k, end, from.dirTo(end), t.kind); if (s.given == null) for (m in 0 until 24) drawCircle(Color.White.copy(alpha = 0.9f), 2.4f * d, c.toward(m * 15.0, u)); if (s.mark >= 0) { val m = c.toward(s.mark * 15.0, u); if (s.given == null) { spoke(k, c, m, 4f); drawCircle(Color.White, 10 * d, m); drawCircle(hot, 7.5f * d, m) } else if (!s.why || s.given != q.answer) { val b = Throw(s.mark * 15.0, t.t.way); rod(k, c, m, Hue.rib.copy(alpha = 0.7f), 4f); drawCircle(hot, 6 * d, m); rod(k, m, v.at(b.at(Touch.FLIGHT * max(s.miss, if (s.why) 1f else 0f))), Hue.lead.copy(alpha = 0.7f), 3f, true) } }
                if (s.why) { rod(k, from, mix(from, tip, easy(run)), Hue.path, 3.6f, true); if (run > 0.6f) { spoke(k, c, tip, 4.4f); corner(k, tip, joint(turned), 90.0, Hue.square, 26f) } } }
            else { if (s.line.isNotEmpty()) pencil(k, s.line.map(v::at), if (s.why) 0.7f else 1f, if (s.given != null && s.given != q.answer) Hue.cut else Hue.lead); if (s.stroke.size > 1) pencil(k, s.stroke.map(v::at)); if (s.why) { val g = (run * 1.5f).coerceAtMost(1f); val now = mix(tip, end, g); wet(k, tip, now, 1f, if (g >= 1f && t.kind == Task.Kind.DROP) 0.8f else 0f); if (t.kind != Task.Kind.DROP) rider(k, now, tip.dirTo(end), t.kind); if (run > 0.7f) corner(k, tip, joint(turned), 90.0, Hue.square, 26f) }; if (!s.why) rider(k, tip, turned.dir, t.kind) } }
        is Task.Wet -> { val y = t.yard; val truth = Yard(y.guests, listOf(if (q.answer.startsWith("↺")) 1 else -1), y.marks); val right = truth.cards[0]; val way = if (s.way != 0) s.way else right
            if (s.given != null && s.mark >= 0 && s.given != q.answer) { val b = Throw(y.deg(s.mark), way); val g = Yard.first(b, y.guests); val far = g?.let { (it.p - b.tip) dot P.polar(1.0, b.dir) } ?: Touch.FLIGHT; wet(k, v.at(b.tip), v.at(b.at(far * max(s.miss, if (s.why) 1f else 0f))), if (s.why) 0.3f else 0.85f, if (s.miss >= 1f || s.why) 0.8f else 0f) }
            val m = q.answer.drop(1).removeSuffix("°").toDouble(); val good = Throw(m, right); val aim = y.friends[0]; val reach = (aim.p - good.tip) dot P.polar(1.0, good.dir); if (s.why) { val g = (run * 1.4f).coerceAtMost(1f); wet(k, v.at(good.tip), v.at(good.at(reach * g)), 1f, if (g >= 1f) 0.6f else 0f); if (t.free) { val other = Throw(Touch.rib(aim.f, aim.d, -right), -right); rod(k, v.at(other.tip), v.at(aim.p), Hue.lead.copy(alpha = 0.6f), 2.6f, true) } }
            for (g in y.guests) person(k, v.at(g.p), 14.5f / 72 * u, who(g.name), g.f + 180, if (s.why && run >= 0.7f && g.friend) 1f else 0f)
            umbrella(k, o, u, 0.0, if (y.marks == 12) 12 else 9, gold = false); if (y.marks > 12) for (i in 0 until y.marks) drawLine(Color.White, o.toward(y.deg(i), u * (if (i % 6 == 0) 0.88f else 0.94f)), o.toward(y.deg(i), u), 1.4f * d); if (s.way != 0 || !t.free) around(k, o, u * 0.52f, 20.0, way, Color.White, 60.0)
            if (s.mark >= 0 && !s.why) { val c = o.toward(y.deg(s.mark), u); rod(k, o, c, Hue.rib, 4.4f); drop(k, c, 9f) }; if (s.why) { val c = v.at(good.tip); rod(k, o, c, Hue.rib, 4.4f); if (run > 0.7f) corner(k, c, joint(good), 90.0, Hue.square, 22f) }
            for (g in y.guests) { val p = v.at(g.p); val w = (p - o) / (p - o).getDistance(); tag(k, g.name, p + Offset(w.x * 20 * d, (if (w.y >= -0.1f) 24 else -24) * d), if (g.friend) Hue.pathDark else Hue.clothDark, 14f) } }
        is Task.Square -> { ring(); val spoke = if (t.bare) INK else Hue.rib; val told = if (t.bare) INK else Hue.ribDark; val hue = if (t.bare) INK else Hue.path; when (t.part) {
            Task.Part.SPOKE -> { ink("O", "T", spoke); ink("O", "X", INK, 2.6f); val e = f["T"] + (f["T"] - f["X"]).unit * 0.7; way(at("X"), v.at(e), hue); mark("TOX", told, 28f, "${t.m}°"); if (s.why) mark("OTX", Hue.square, 24f); mark("OXT", Hue.pathDark, 28f, if (s.why) "${q.answer}°" else ask); ghost("TXO"); letter("T"); letter("X"); hub("T", "X") }
            Task.Part.PAIR -> { for (n in listOf("A", "B")) { ink("O", n, spoke); val e = f[n] + (f[n] - f["X"]).unit * 0.35; way(at("X"), v.at(e), hue) }; if (s.why) for (n in listOf("OAX", "OBX")) mark(n, Hue.square, 24f); mark("AOB", told, 26f, "${t.m}°"); mark("AXB", Hue.pathDark, 28f, if (s.why) "${q.answer}°" else ask); ghost("AXB"); letter("A"); letter("B"); letter("X"); hub("A", "B") }
            Task.Part.CHORD -> { val g = (f["Q"] - f["T"]).unit; way(v.at(f["T"] - g * 0.62), v.at(f["Q"] + g * (if (s.why) 0.62 else 0.3)), hue); ink("O", "T", spoke); ink("O", "Q", spoke); mark("TOQ", told, 26f, "${t.m}°"); mark("OTQ", Hue.pathDark, 30f, if (s.why) "${q.answer}°" else ask); if (s.why) { mark("OQT", Hue.pathDark, 30f, "${q.answer}°"); drawCircle(Hue.cut, 5 * d, at("T")); drawCircle(Hue.cut, 5 * d, at("Q")) }; ghost("OTQ"); letter("T"); letter("Q"); hub("T", "Q") } } }
        is Task.Pot -> { val c = at("O"); val a = f["A"]; val b = f["B"]; val e = f["C"]; val per = (a far b) / t.ab; val r = (t.x * per).let { x -> val g = f["O"] far a; sqrt(max(0.0, g * g - x * x)) }; val p = k.path; p.rewind(); for ((i, n) in listOf("A", "B", "C").withIndex()) { val w = at(n); if (i == 0) p.moveTo(w.x, w.y) else p.lineTo(w.x, w.y) }; p.close(); drawContext.canvas.save(); drawContext.canvas.translate(3 * d, 7 * d); drawPath(p, Color.Black.copy(alpha = 0.20f), style = k.pen(9f)); drawContext.canvas.restore(); drawPath(p, Hue.iron, style = k.pen(8.5f))
            if (t.drawn || s.why) pot(k, c, v.px(r), 1f) else tag(k, "pot", c, Color(0xFFA94A25), 15f)
            fun piece(from: P, to: P, n: Double, text: String?, color: Color) { val w = (to - from).unit; val m = from + w * (n * per / 2); rod(k, v.at(from), v.at(from + w * (n * per)), color, 5f); val g = v.at(m) - v.at(f["O"]); if (text != null) tag(k, text, v.at(m) + g * (20 * d / max(1f, g.getDistance())), color, 17f) }
            if (s.why) { for (z in listOf(b, e)) piece(a, z, t.x.toDouble(), "${t.x}", Hue.squareDark); for (z in listOf(a, e)) piece(b, z, t.y.toDouble(), "${t.y}", Hue.pathDark); for (z in listOf(a, b)) piece(e, z, t.z.toDouble(), "${t.z}", Hue.ribDark) }
            else if (s.given != null) { val g = org.navgurukul.geometry.core.geo.Exact.parse(s.given)?.toDouble() ?: 0.0; val fits = g > 0 && g < minOf(t.ab, t.ca); if (fits) { val (c1, c2) = t.atC(g); if (c2 > 0) { piece(e, a, c1, nice(c1), Hue.cut); piece(e, b, c2, nice(c2), if (t.told) Hue.ribDark else Hue.cut); if (!t.told) for (z in listOf(a, e)) piece(b, z, t.ab - g, nice(t.ab - g), Hue.pathDark) }; for (z in listOf(b, e)) piece(a, z, g, s.given, Hue.squareDark) } }
            else { piece(a, b, t.x.toDouble(), ask, Hue.squareDark); piece(a, e, t.x.toDouble(), ask, Hue.squareDark); if (t.told) for (z in listOf(a, b)) piece(e, z, t.z.toDouble(), "${t.z}", Hue.ribDark)
                if (!t.told) for ((x, y, n) in listOf(Triple(a, b, t.ab), Triple(b, e, t.bc), Triple(e, a, t.ca))) { val m = (x + y) / 2.0; val g = v.at(m) - c; val shift = if (x == b) m else m + (if (x == a) (b - a) else (e - a)).unit * 0.32; tag(k, "$n cm", v.at(shift) - g * (17 * d / max(1f, g.getDistance())), INK, 15f) } else tag(k, "CA = ${t.ca} cm", (v.at((a + e) / 2.0) - c).let { v.at((a + e) / 2.0) - it * (18 * d / max(1f, it.getDistance())) }, INK, 14f) }
            for (n in listOf("A", "B", "C")) letter(n, c, 18f) }
        is Task.Far -> { ring(); val e = f["T"] + (f["T"] - f["X"]).unit * 0.55; way(at("X"), v.at(e), Hue.path); ink("O", "T", Hue.rib, 4f); val rim = f["X"].unit; if (t.gap && !s.why) { rod(k, o, v.at(rim), INK.copy(alpha = 0.4f), 2.4f, true); rod(k, v.at(rim), at("X"), INK, 3f); val m = v.at((rim + f["X"]) / 2.0); val g = m - at("T"); tag(k, "${t.d - t.r}", m + g * (16 * d / max(1f, g.getDistance())), INK, 17f) } else { ink("O", "X", INK, 3f); length("O", "X", "${t.d}", INK, at("T")) }
            length("O", "T", if (t.askR) (if (s.why) q.answer else ask) else "${t.r}", Hue.ribDark, at("X")); length("T", "X", if (t.askR) nice(t.t) else if (s.why) q.answer else ask, Hue.pathDark, o); if (s.why) mark("OTX", Hue.square, 24f); letter("T"); letter("X"); hub("T", "X") }
        is Task.Lean -> { ring(); val told = if (t.bare) INK else Hue.ribDark; val c = if (t.bare) INK else Hue.cut; way(at("Y"), at("X"), if (t.bare) INK else Hue.path); val big = t.arc > 180; val dir = if (f.mirror) -1 else 1; val from = o.dirTo(at("T"))
            if (!t.far || s.why) bow(o, u, from, dir * t.arc.toDouble(), Hue.rib, k.pen(if (t.bare) 5f else 9f)); drawCircle(INK, u, o, style = k.flat(1.6f)); ink("T", "Q", c)
            fun lean(text: String?, r: Float) { val a = at("T").dirTo(at("X")); corner(k, at("T"), if (dir > 0) a else a - t.arc / 2.0, t.arc / 2.0, Hue.pathDark, r, text, size = 17f) }
            if (t.far) { ink("T", "C", INK, 2.8f); ink("Q", "C", INK, 2.8f); ink("O", "T", if (t.bare) INK else Hue.rib, 3.6f); mark("OTQ", told, 34f, "${nice(abs(90 - t.arc / 2.0))}°"); mark("TCQ", Hue.clothDark, 30f, if (s.why) "${q.answer}°" else ask); if (s.why) lean("${q.answer}°", 26f); letter("C"); hub("T") }
            else { ink("O", "T", if (t.bare) INK else Hue.rib, 2.6f, !s.why); ink("O", "Q", if (t.bare) INK else Hue.rib, 2.6f, !s.why); corner(k, o, if (dir > 0) from else from - t.arc, t.arc.toDouble(), told, 22f, "${t.arc}°"); lean(if (s.why) "${q.answer}°" else ask, 36f); if (s.why && !big) mark("OTQ", Hue.ribDark, 26f, null); drawCircle(INK, 3.4f * d, o); tag(k, "O", o.toward(from + dir * t.arc / 2.0 + 180, 18 * d), INK, 15f) }
            ghost(if (t.far) "TCQ" else "XTQ"); letter("T"); letter("X", at("Y"), 14f); if (t.far || t.arc > 75) letter("Q") else { val a = from + dir * t.arc; tag(k, "Q", at("Q").toward(a + dir * 65, 21 * d), INK, 16f) } }
        is Task.Proof -> { ring(); val c = t.chase; val spokes = when (c.kind) { Chase.Kind.LINE_BACK -> listOf("OA", "OE"); else -> listOf("OA", "OB") }; val ways = when (c.kind) { Chase.Kind.ARC_SPOKE -> listOf("AT"); Chase.Kind.LINE_BACK -> listOf("PA"); else -> listOf("PA", "PB") }; val rest = when (c.kind) { Chase.Kind.PAIR_CHORD -> listOf("AB"); Chase.Kind.LINE_BACK -> listOf("PO", "AE"); else -> listOf("AB", "AC", "BC") }
            for (e in rest) ink("${e[0]}", "${e[1]}", if (e == "AB") Hue.cut else INK, 2.8f); for (e in spokes) ink("${e[0]}", "${e[1]}", Hue.rib, 3.6f); for (e in ways) ink("${e[0]}", "${e[1]}", Hue.path, 3.6f)
            mark(c.told, INK, 24f, "${c.x}°", size = 15f); val seen = if (s.why) c.open.associateWith { c.size(it).roundToInt() } else s.known; for ((a, n) in seen) if (n == 90) mark(a, Hue.square, 20f) else if (!s.why || a in needed(c.kind)) mark(a, Hue.squareDark, 24f, "$n°", 0.16f, 14f)
            if (s.spot != c.goal && !s.why && s.spot !in s.known) mark(s.spot, Hue.cut, 26f, ask, size = 15f); mark(c.goal, Hue.clothDark, 28f, if (s.why) "${q.answer}°" else if (s.spot == c.goal) ask else if (s.spot[1] == c.goal[1]) null else "?", 0.28f, 16f); if (lie != null) ghost(c.goal); for (n in f.at.keys) if (n != "O") letter(n, far = 17f); hub(*spokes.map { "${it[1]}" }.toTypedArray()) } } }
private fun needed(k: Chase.Kind) = when (k) { Chase.Kind.PAIR_CHORD -> listOf("PAB"); Chase.Kind.PAIR_FAR, Chase.Kind.FAR_PAIR -> listOf("AOB"); Chase.Kind.ARC_SPOKE -> listOf("TAB"); Chase.Kind.LINE_BACK -> listOf("AOP") }

/** What holds something on a ring. [plain]: nothing that shows where it left. */
private fun DrawScope.thing(k: Kit29, c: Offset, u: Float, t: Task.Fly, plain: Boolean) { val d = k.d; val a = t.t.a; when (t.kind) { Task.Kind.DROP -> { umbrella(k, c, u, if (plain) 0.0 else a, 8, gold = !plain) }
    Task.Kind.BALL -> { bow(c, u, 0.0, 360.0, INK.copy(alpha = 0.55f), k.dashed(2f)); if (!plain) drawLine(Color(0xFF6B4B1E), c, c.toward(a, u), 3f * d, StrokeCap.Round); person(k, c, u * 0.22f, Who.DEV, if (plain) 90.0 else a) }
    Task.Kind.TRAIN -> { val by = if (plain) 360.0 else 318.0; val from = a - t.t.way * by; val n = 40; for (i in 0..n) { val b = from + t.t.way * by * i / n; drawLine(Color(0xFFB08A60), c.toward(b, u - 8 * d), c.toward(b, u + 8 * d), 4f * d) }; for (r in listOf(u - 4.5f * d, u + 4.5f * d)) bow(c, r, from, t.t.way * by, Hue.iron, k.flat(2.2f)); drawCircle(INK, 3 * d, c) } } }
/** The nearest place of thread and rim, enlarged until it can be seen what they do. */
private fun DrawScope.glass(k: Kit29, v: View, t: Task.Meets, z: Float) { val d = k.d; val r = size.minDimension * 0.27f * z; if (r < 6 * d) return; val near = v.at(P(1.0, 0.0)); val at = Offset((near.x).coerceIn(r + 10 * d, size.width - r - 10 * d), (near.y).coerceIn(r + 10 * d, size.height - r - 10 * d)); val pow = power(t.d / t.r, 1.0, v.u, size.minDimension * 0.27f); val q = View(at, (v.u * pow).toFloat(), v.turn, P(1.0, 0.0)); val off = t.d / t.r; val p = k.path; p.rewind(); p.addOval(androidx.compose.ui.geometry.Rect(at - Offset(r, r), Size(2 * r, 2 * r)))
    drawCircle(Color.Black.copy(alpha = 0.22f), r + 7 * d, at + Offset(2 * d, 6 * d)); drawContext.canvas.save(); drawContext.canvas.clipPath(p); drawCircle(Color.White, r, at); val e = k.other; e.rewind(); val span = (r / q.u * 1.2).coerceAtMost(1.5); for (i in 0..36) { val s = q.at(P.polar(1.0, span * 180 / PI * (i - 18) / 18)); if (i == 0) e.moveTo(s.x, s.y) else e.lineTo(s.x, s.y) }; drawPath(e, INK, style = k.pen(3.4f)); val h = r / q.u * 1.3; drawLine(Hue.path, q.at(P(off, -h)), q.at(P(off, h)), 4 * d); val half = Wire.inside(off, 1.0) / 2
    for (y in if (off < 1) listOf(-half, half) else if (off == 1.0) listOf(0.0) else emptyList()) { drawCircle(Color.White, 8.5f * d, q.at(P(off, y))); drawCircle(Hue.cut, 6.5f * d, q.at(P(off, y))) }; if (off > 1) drawLine(Hue.cut, q.at(P(1.0, 0.0)), q.at(P(off, 0.0)), 4 * d); drawContext.canvas.restore(); drawCircle(Hue.iron, r + 3 * d, at, style = k.flat(6f)); if (z >= 1f) tag(k, "× ${pow.toInt()}", at.toward(90.0, r + 2 * d), INK, 14f) }

