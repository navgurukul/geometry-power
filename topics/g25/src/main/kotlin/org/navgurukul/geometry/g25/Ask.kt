package org.navgurukul.geometry.g25

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

// One question. What was answered is drawn as it would really be, to size; then the true thing.

/** How the figure of a question sits: turned by [turn], its size, and thin lines that only crowd it. */
internal class Seen(val turn: Double, val look: Look?, val size: Float = 1f, val lines: List<Pair<Double, Double>> = emptyList())
internal fun seen(task: Task, stage: Stage): Seen { val plain = Seen(stage.rng.nextDouble(15.0, 165.0), null)
    val ps: List<P> = when (task) { is Task.Dots -> if (task.told) return plain else task.dots.map { P.polar(it.far / task.r, it.deg) }
        is Task.Rings -> task.outlines.firstOrNull { it.kind == Kind.OVAL }?.let { o -> listOf(P(-1.0, -o.squash), P(1.0, -o.squash), P(1.0, o.squash), P(-1.0, o.squash)).map { spin(it, P.O, o.turn) } } ?: return plain
        is Task.Wide -> if (task.chord == null) return plain else { val (a, b) = chordAt(task); listOf(a, b, P(1.0, 0.0)) }
        is Task.Apart -> if (!task.drawn) return plain else listOf(P(-1.0, 0.0), P(1.0, 0.0), P(0.0, 1.0)); is Task.Share -> List(task.n) { P.polar(1.0, it * 360.0 / task.n) }; else -> return plain }
    val look = stage.pose(); val f = look.posing(ps, stage.rng); val turn = (f(P(1, 0)) - f(P.O)).dir; val size = if (task is Task.Rings) 1f else (1 - 0.24 * look.small).toFloat()
    val lines = if (task is Task.Wide || task is Task.Apart) List(look.extras) { val a = stage.rng.nextDouble() * 360; a to a + stage.rng.nextDouble(50.0, 150.0) } else emptyList()
    return Seen(turn, Look.of(ps.map { spin(it, P.O, turn) * (0.42 * size) }, room = 1.0, others = lines.size), size, lines) }
/** Where the chord that is not the width lies, on a circle of spoke 1. */
private fun chordAt(t: Task.Wide): Pair<P, P> { val a = Ring.apart(t.r, t.chord!!)!!; return P.polar(1.0, 105.0) to P.polar(1.0, 105.0 + a) }
private val Task.bare get() = when (this) { is Task.Roll -> !drawn; is Task.Back -> !drawn; is Task.Wide -> !drawn; is Task.Apart -> !drawn; is Task.Wider -> !told; else -> false }

private enum class Tell25 { ASK, OFF, WHY }
@Composable
internal fun AskView(stage: Stage, q: Q, onDone: () -> Unit) = key(q) { val k = rememberKit(); val sound = LocalSounds.current; val task = q.task; val see = remember { seen(task, stage) }
    var phase by remember { mutableStateOf(Tell25.ASK) }; var typed by remember { mutableStateOf("") }; var given by remember { mutableStateOf("") }; var said by remember { mutableStateOf(0.0) }; val on = remember { mutableStateListOf<String>() }; var hint by remember { mutableIntStateOf(0) }
    val ink = remember { mutableStateListOf<List<Offset>>() }; val now = remember { mutableStateListOf<Offset>() }; val run by rememberRun(phase.takeIf { it != Tell25.ASK }, stage.still, 1500); val right = given == q.answer; val many = task is Task.Dots || task is Task.Rings
    LaunchedEffect(Unit) { stage.asked() }
    fun answer(g: String) { given = g; val ok = g == q.answer; stage.answered(q, g, hints = hint, guess = if (task is Task.Apart) 0.5 else if (many) 0.05 else 0.0, look = see.look, stage = q.stage); if (ok) sound.good() else sound.thud(); phase = if (ok) Tell25.WHY else Tell25.OFF }
    fun flip(name: String) { if (phase == Tell25.ASK) { if (name in on) on -= name else on += name } }
    val words = when (phase) { Tell25.ASK -> q.say; Tell25.OFF -> off(q, given, said); Tell25.WHY -> (if (right) "Yes. " else "") + why(q) }
    val keys = phase == Tell25.ASK && q.truth != null
    Place(words, Grounds.dawn, under = if (phase == Tell25.ASK && hint > 0) q.hints[(hint - 1) % q.hints.size] else "", high = if (keys) 230 else 72, pad = { when (phase) {
        Tell25.ASK -> { val help: @Composable () -> Unit = { if (q.hints.isNotEmpty()) Pick("Hint") { hint++ } }
            if (keys) Keys(typed, { typed = it }, q.unit, signs = task !is Task.Wide, more = help) { said = read(it) ?: 0.0; answer(q.given(said)) }
            else if (many) Reach { help(); Go("That's all", on.isNotEmpty()) { answer(on.sorted().joinToString(" ")) } } else Reach { Pick("Yes, they can") { answer("yes") }; Pick("No, never") { answer("no") }; help() } }
        Tell25.OFF -> Go("Show why", run >= 1f) { phase = Tell25.WHY }
        Tell25.WHY -> { if (q.rule.isNotEmpty() && run >= 0.9f) Sum(q.rule); Go("Go on", run >= 1f, onDone) } } }) {
        val size = constraints.box(); val sketch = phase == Tell25.ASK && task.bare
        if (task is Task.Dots && task.told && phase == Tell25.ASK) { Column(Modifier.fillMaxSize().padding(horizontal = 26.dp), Arrangement.spacedBy(9.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) { for (d in task.dots) Pick(if (d.far == 0.0) "${d.name} is the centre itself" else "${d.name} is ${nice(d.far)} ${task.unit} from the centre", on = d.name in on) { flip(d.name) } }; return@Place }
        val path = remember { Path() }; val field = Field(task, see, size, k.d)
        Canvas(Modifier.fillMaxSize().testTag("figure").semantics { contentDescription = if (sketch) "A sheet to sketch on" else spoken(task, phase != Tell25.ASK) }.fingerFor(phase, onDown = { if (sketch) { now.clear(); now += it }; sketch || many && phase == Tell25.ASK }, onMove = { at, _ -> if (sketch) now += at },
            onUp = { at, tapped -> if (sketch) { if (now.size > 1) ink += now.toList(); now.clear() } else if (tapped && many) field.spots().minByOrNull { (it.second - at).getDistance() }?.takeIf { (it.second - at).getDistance() < field.reach }?.let { flip(it.first) } })) {
            if (sketch) sheet(k, path, ink, now) else when (task) {
                is Task.Dots -> dots(k, task, field, on, phase != Tell25.ASK, run); is Task.Rings -> rings(k, path, task, field, on, phase, run)
                is Task.Wide -> wide(k, task, field, phase, said, ease(run)); is Task.Apart -> apart(k, task, field, phase, ease(run))
                is Task.Roll -> if (!task.rolls) wrapped(k, task, field, phase, said, ease(run)) else { val per = if (phase == Tell25.OFF) said / task.turns else PI * task.w; roll(k, task.w, if (phase == Tell25.ASK) 0.0 else per, max(per, PI * task.w), ease(run), task.unit, rolls = task.rolls, label = if (task.spoke) task.w / 2 else task.w, spoke = task.spoke, flag = if (phase == Tell25.ASK) "?" else "${nice(per)} ${task.unit}", asks = phase == Tell25.ASK, widths = phase == Tell25.WHY, turns = task.turns, spoked = "wheel" in task.thing) }
                is Task.Back -> { val per = task.rim / task.turns; val w = if (phase == Tell25.OFF) said * (if (task.askSpoke) 2 else 1) else per / PI; roll(k, w, PI * w, max(per, PI * w), if (phase == Tell25.ASK) 0f else ease(run), task.unit, rolls = task.rolls, label = if (phase == Tell25.ASK) null else if (task.askSpoke) w / 2 else w, spoke = task.askSpoke, flag = null, asks = phase == Tell25.ASK, widths = phase == Tell25.WHY, turns = task.turns, goal = per, spoked = "wheel" in task.thing) }
                is Task.Wider -> wider(k, task, phase, said, ease(run)); is Task.Rope -> rope(k, task, phase, said, ease(run)); is Task.Share -> share(k, task, field, phase, said, ease(run)) } }
        if (many && phase == Tell25.ASK) for ((name, at) in field.spots()) QuietSpot((if (task is Task.Dots) "Dot " else "Shape ") + name + if (name in on) ", tapped" else "", at) { flip(name) } } }

/** Where the parts of a question lie on the screen. */
internal class Field(val task: Task, val see: Seen, val size: Size, d: Float) { val c = Offset(size.width / 2, size.height / 2); private val room = min(size.width, size.height) / 2 - 22 * d
    val r = when (task) { is Task.Dots -> room / max(1.0, task.dots.maxOf { it.far } / task.r).toFloat() * see.size; is Task.Rings -> min(size.width * 0.205f, size.height * 0.148f); else -> room * 0.92f * see.size }
    private fun open(used: List<Double>) = (0 until 72).map { it * 5.0 }.maxBy { x -> used.minOf { abs(swing(it, x)) } }
    private val lines = (task as? Task.Dots)?.dots?.filter { it.far > 0 }?.map { it.deg } ?: listOf(0.0)
    /** The widest gap between the dots, seen from the centre, where the length of the spoke is shown; and the next one, for the centre's name. */
    val free = open(lines) + see.turn; val gap = if ((task as? Task.Dots)?.hidden == true) open(lines + open(lines)) + see.turn else free
    val reach = if (task is Task.Rings) r * 1.25f else max(30 * d, min(r * 0.45f, 40 * d))
    fun dot(i: Int) = (task as Task.Dots).dots[i].let { c.toward(it.deg + see.turn, (r * it.far / task.r).toFloat()) }
    fun ring(i: Int) = Offset(size.width * RX[i], size.height * RY[i])
    fun spots(): List<Pair<String, Offset>> = when (task) { is Task.Dots -> task.dots.indices.map { task.dots[it].name to dot(it) }; is Task.Rings -> task.outlines.indices.map { task.outlines[it].name to ring(it) }; else -> emptyList() } }
private val RX = floatArrayOf(0.25f, 0.75f, 0.5f, 0.25f, 0.75f); private val RY = floatArrayOf(0.18f, 0.18f, 0.5f, 0.82f, 0.82f)
private fun spoken(t: Task, after: Boolean) = when (t) { is Task.Dots -> "A circle and dots" ; is Task.Rings -> "Five shapes with smooth edges"; is Task.Wide -> "A circle with two lines in it" ; is Task.Apart -> "A circle, ${t.r} ${t.unit} from its centre to its rim"
    is Task.Roll -> "${Make.cap(t.thing)} on the ground"; is Task.Back -> "${Make.cap(t.thing)} on the ground"; is Task.Wider -> "Two circles, one wider than the other"; is Task.Rope -> "A rope round ${t.thing}"; is Task.Share -> "${t.n} pegs round a wheel, ${t.k} of the gaps in red" } + if (after) ", with what was answered" else ""

// ---------------------------------------------------------------- in words

/** What the learner's own answer would mean. */
internal fun off(q: Q, given: String, said: Double): String = when (val t = q.task) {
    is Task.Dots -> { val mine = given.split(" "); val bad = t.dots.firstOrNull { it.name in mine && it.far != t.r.toDouble() }; val miss = t.dots.firstOrNull { it.name !in mine && it.far == t.r.toDouble() }
        if (bad == null) "${miss?.name} is just as 'far' from the centre as the circle is. It lies on it too." else if (bad.far == 0.0) "${bad.name} is the 'centre'. The circle runs ${t.r} ${t.unit} away from it." else "${bad.name} is '${nice(bad.far)} ${t.unit}' from the centre. The circle is ${t.r} ${t.unit} from it, all round." }
    is Task.Rings -> { val mine = given.split(" "); val bad = t.outlines.firstOrNull { it.name in mine && it.kind != Kind.CIRCLE }; val miss = t.outlines.firstOrNull { it.name !in mine && it.kind == Kind.CIRCLE }
        if (bad != null) "Even from the best middle of ${bad.name}, some of its edge lies 'nearer'." else "${miss?.name} is one too: all of its edge is as 'far' from its middle." }
    is Task.Wide -> { val w = if (t.askSpoke) t.r else 2 * t.r; if (t.askSpoke) (if (said < w) "'${nice(said)} ${t.unit}' from the centre does not reach the rim." else "'${nice(said)} ${t.unit}' from the centre goes out past the rim.") else if (said < w) "'${nice(said)} ${t.unit}' through the centre does not reach right across." else "'${nice(said)} ${t.unit}' through the centre sticks out of the circle." }
    is Task.Apart -> if (given == "yes") "A stick '${t.x} ${t.unit}' long sticks out, even 'through the centre'." else "Look: these two dots are '${t.x} ${t.unit}' apart, and both lie on the circle."
    is Task.Roll -> { val g = said / t.turns; val one = PI * t.w; val lead = if (t.turns > 1) "That is ${nice(g)} ${t.unit} for each turn. " else ""; if (!t.rolls) (if (g < one) "'${nice(said)} ${t.unit}' does not reach all the way 'round'." else "'${nice(said)} ${t.unit}' goes 'round' and on past the start.") else lead + if (g < one) "The mark is not down again yet." else "The mark came down before that." }
    is Task.Back -> { val w = if (t.askSpoke) 2 * said else said; val lead = if (t.askSpoke) "'Radius' ${nice(said)} ${t.unit}" else "'${nice(said)} ${t.unit}' wide"; "$lead gives '${nice(PI * w)} ${t.unit}' once round, not ${nice(t.rim / t.turns)}." }
    is Task.Wider -> if (said < PI * t.by) "With '${nice(said)} ${t.unit}' more, the ribbon does not close." else "With '${nice(said)} ${t.unit}' more, the ribbon is too long."
    is Task.Rope -> "To lift '${nice(said)} cm' all round, a rope needs '${nice(2 * PI * said / 100, 2)} m' more, not ${t.by} m."
    is Task.Share -> if (said < q.truth!!) "'${nice(said)} cm' along the rim ends here, before the last peg." else "'${nice(said)} cm' along the rim runs on past the last peg." }
/** Why the true answer is true. */
internal fun why(q: Q): String = when (val t = q.task) { is Task.Dots -> if (q.answer.length == 1) "Only ${q.answer} is exactly '${t.r} ${t.unit}' from the centre." else "${q.answer.replace(" ", " and ")} are exactly '${t.r} ${t.unit}' from the centre."
    is Task.Rings -> if (q.answer.length == 1) "Only ${q.answer} has a 'centre': a place as far from all of its edge." else "Only ${q.answer.replace(" ", " and ")} have a 'centre': a place as far from all the edge."
    is Task.Wide -> "Through the centre, the 'diameter' is two 'radii', end to end."; is Task.Apart -> if (t.x == 2 * t.r) "Just so: straight through the centre, two radii make '${t.x} ${t.unit}'." else if (t.x < 2 * t.r) "The most is 2 × ${t.r} = ${2 * t.r}, through the centre. '${t.x} ${t.unit}' is less." else "The most is '${2 * t.r} ${t.unit}', straight through the centre."
    is Task.Roll -> if (t.rolls) "One turn lays the rim out: 'three widths' and a bit more, 'π' widths." else "Three 'widths' and a bit, 'π' widths in all, go 'round'."; is Task.Back -> "The rim is 'π' widths long, so it is a bit over 3 times as long as it is 'wide'."
    is Task.Wider -> "The extra width goes 'round' π times too, however big it was before."; is Task.Rope -> "The extra rope is π 'extra' widths, and half of that is on each side."; is Task.Share -> "'${t.k} of ${t.n}' gaps: that share of once round, ${nice(PI * t.w)} cm." }

// ---------------------------------------------------------------- in pictures

/** A sheet for a sketch, when a question has no picture of its own. */
private fun DrawScope.sheet(k: Kit25, path: Path, ink: List<List<Offset>>, now: List<Offset>) { val m = 16 * k.d; drawRoundRect(Color.White.copy(alpha = 0.75f), Offset(m, m / 2), Size(size.width - 2 * m, size.height - m), CornerRadius(18 * k.d)); drawRoundRect(Hue.ink.copy(alpha = 0.18f), Offset(m, m / 2), Size(size.width - 2 * m, size.height - m), CornerRadius(18 * k.d), style = k.dashed)
    if (ink.isEmpty() && now.isEmpty()) tag(k, "Sketch it here, if you like", Offset(size.width / 2, size.height / 2), Hue.ink.copy(alpha = 0.62f), 15f, Color.Transparent)
    for (s in ink) { trace(path, s); drawPath(path, Hue.deep, style = k.pen(3.5f)) }; if (now.size > 1) { trace(path, now); drawPath(path, Hue.deep, style = k.pen(3.5f)) } }
private fun trace(p: Path, s: List<Offset>) { p.rewind(); s.forEachIndexed { i, q -> if (i == 0) p.moveTo(q.x, q.y) else p.lineTo(q.x, q.y) } }
private val FACE = Color(0xFFFFFBF2)
private fun DrawScope.knob(k: Kit25, at: Offset, name: String, on: Boolean, side: Double) { if (on) { drawCircle(Hue.go.copy(alpha = 0.20f), 20 * k.d, at); drawCircle(Hue.go, 15 * k.d, at, style = k.pen(3f)) }; drawCircle(Color.White, 8.5f * k.d, at); drawCircle(Hue.ink, 6.5f * k.d, at); tag(k, name, at.toward(side, 29 * k.d) + Offset(if (name.length < 2) 0f else kotlin.math.cos(side * PI / 180).toFloat() * (wide(k, name, 16f) / 2 - 11 * k.d), 0f), if (on) Hue.go else Hue.ink, 16f, if (on) Color(0xFFFFE0B8) else Hue.cream) }

private fun DrawScope.dots(k: Kit25, t: Task.Dots, f: Field, on: List<String>, told: Boolean, run: Float) { val shown = !t.told && !t.hidden
    if (shown) disc(k, f.c, f.r, FACE, Hue.rim) else if (told) { drawCircle(FACE, f.r, f.c); bow(f.c, f.r, 90.0, 360.0 * ease(run), Hue.rim, k.pen(3.5f)) }
    if (t.hidden) { val a = f.free; span(k, f.c, f.c.toward(a, f.r), Hue.spoke, 4f); if (!told) tag(k, "radius", f.c.toward(a, f.r * 0.55f), Hue.spoke, 14f) }
    if (told) t.dots.forEachIndexed { i, d -> if (d.far > 0) { val true25 = d.far == t.r.toDouble(); val e = f.dot(i); drawLine(if (true25) Hue.spoke else Hue.ink.copy(alpha = 0.45f), f.c, mix(f.c, e, ease(run)), (if (true25) 3.4f else 2f) * k.d, StrokeCap.Round); if (run > 0.6f && d.far >= t.r) tag(k, "${nice(d.far)} ${t.unit}", mix(f.c, e, 0.62f), if (true25) Hue.spoke else Hue.ink, 13f) } }
    // Names stand on the far side of each dot; the centre's name stands where no line runs.
    t.dots.forEachIndexed { i, d -> knob(k, f.dot(i), if (told && run > 0.6f && d.far > 0 && d.far < t.r) "${d.name}: ${nice(d.far)} ${t.unit}" else d.name, d.name in on, if (d.far > 0) d.deg + f.see.turn else f.gap) } }

private fun DrawScope.rings(k: Kit25, path: Path, t: Task.Rings, f: Field, on: List<String>, phase: Tell25, run: Float) = t.outlines.forEachIndexed { i, o -> val c = f.ring(i); val u = f.r * o.size.toFloat(); val picked = o.name in on; val turn = o.turn + f.see.turn; val shape = SHAPES.getOrPut(o.kind to o.squash) { Loops.of(o.kind, o.squash) }; val round = o.kind == Kind.CIRCLE
    path.lay(V(c, u), shape.map { spin(it, P.O, turn) }); drawPath(path, if (picked) Color(0xFFFFE3BD) else FACE); drawPath(path, if (picked) Hue.go else Hue.ink, style = k.pen(if (picked) 4.5f else 3f))
    if (phase == Tell25.ASK) { tag(k, o.name, c, if (picked) Hue.go else Hue.ink, 17f, Color.Transparent); if (picked) tick(k, c.toward(45.0, u * 0.95f)) }
    else { val best = BESTS.getOrPut(o.kind to o.squash) { Loops.best(shape).first }; val m = V(c, u).at(spin(best, P.O, turn)); val far = shape.maxBy { it far best }; val near = shape.minBy { it far best }; val e = ease(run)
        if (round) for (j in 0 until 8) drawLine(Hue.spoke, m, mix(m, V(c, u).at(P.polar(1.0, j * 45.0 + 11)), e), 2.4f * k.d, StrokeCap.Round) else { drawLine(Hue.spoke, m, mix(m, V(c, u).at(spin(far, P.O, turn)), e), 3 * k.d, StrokeCap.Round); drawLine(Hue.across, m, mix(m, V(c, u).at(spin(near, P.O, turn)), e), 3 * k.d, StrokeCap.Round) }
        drawCircle(Hue.ink, 3.5f * k.d, m); tag(k, o.name, c.toward(135.0, u * 1.05f), if (round) Hue.spoke else Hue.ink, 14f); if (round && run >= 1f) tick(k, c.toward(45.0, u * 0.98f)) } }
private val SHAPES = HashMap<Pair<Kind, Double>, List<P>>(); private val BESTS = HashMap<Pair<Kind, Double>, P>()
internal fun DrawScope.tick(k: Kit25, at: Offset) { drawCircle(Color.White, 12 * k.d, at); drawCircle(Hue.go, 10 * k.d, at); drawLine(Color.White, at + Offset(-4.5f * k.d, 0f), at + Offset(-1f * k.d, 4f * k.d), 2.6f * k.d, StrokeCap.Round); drawLine(Color.White, at + Offset(-1f * k.d, 4f * k.d), at + Offset(5f * k.d, -4f * k.d), 2.6f * k.d, StrokeCap.Round) }

private fun DrawScope.crowd(k: Kit25, f: Field) { for ((a, b) in f.see.lines) drawLine(Hue.ink.copy(alpha = 0.26f), f.c.toward(a, f.r), f.c.toward(b, f.r), 1.6f * k.d) }
private fun DrawScope.wide(k: Kit25, t: Task.Wide, f: Field, phase: Tell25, said: Double, e: Float) { val a = f.see.turn; disc(k, f.c, f.r, FACE, Hue.rim); crowd(k, f); val per = f.r / t.r.toFloat()
    if (t.chord != null) { val (p, q) = chordAt(t); val x = f.c.toward(p.dir + a, f.r); val y = f.c.toward(q.dir + a, f.r); drawLine(Hue.across, x, y, 3.4f * k.d, StrokeCap.Round); tag(k, "${nice(t.chord)} ${t.unit}", mix(x, y, 0.5f), Hue.across, 15f) }
    if (phase == Tell25.ASK || t.chord != null) { if (t.askSpoke) { drawLine(Hue.deep, f.c.toward(a, f.r), f.c.toward(a + 180, f.r), 3.4f * k.d, StrokeCap.Round); if (phase == Tell25.ASK) tag(k, "${nice(2 * t.r)} ${t.unit}", f.c.toward(a, f.r * 0.5f), Hue.deep) } else { drawLine(Hue.spoke, f.c, f.c.toward(a, f.r), 3.4f * k.d, StrokeCap.Round); if (phase == Tell25.ASK) tag(k, "${nice(t.r)} ${t.unit}", f.c.toward(a, f.r * 0.55f), Hue.spoke) } }
    if (phase == Tell25.OFF) { val l = (said * per).toFloat().coerceAtMost(size.width * 1.2f); val from = if (t.askSpoke) f.c else f.c.toward(a + 180, f.r); span(k, from, from.toward(a, l * e), Hue.go, 5f); if (e >= 1f) tag(k, "${nice(said)} ${t.unit}", from.toward(a, l * 0.5f), Hue.go) }
    if (phase == Tell25.WHY) { for (s in listOf(0, 180)) { drawLine(Hue.spoke, f.c, f.c.toward(a + s, f.r * e), 5 * k.d, StrokeCap.Round); if (e >= 1f) tag(k, "${nice(t.r)} ${t.unit}", f.c.toward(a + s, f.r * 0.55f), Hue.spoke) } }
    drawCircle(Color.White, 6 * k.d, f.c); drawCircle(Hue.ink, 4 * k.d, f.c) }
private fun DrawScope.apart(k: Kit25, t: Task.Apart, f: Field, phase: Tell25, e: Float) { val a = f.see.turn; val per = f.r / t.r; disc(k, f.c, f.r, FACE, Hue.rim); crowd(k, f); drawLine(Hue.spoke, f.c, f.c.toward(a, f.r), 3.4f * k.d, StrokeCap.Round); if (phase == Tell25.ASK || t.x > 2 * t.r) tag(k, "${t.r} ${t.unit}", f.c.toward(a, f.r * 0.55f), Hue.spoke)
    if (phase != Tell25.ASK) { val deg = Ring.apart(t.r.toDouble(), t.x.toDouble()); val b = a + 70
        if (deg == null) { val from = f.c.toward(b + 180, f.r); span(k, from, from.toward(b, t.x * per * e), Hue.across, 5f); if (e >= 1f) tag(k, "${t.x} ${t.unit}", from.toward(b, f.r * 0.62f), Hue.across) }
        else { val x = f.c.toward(b + 180, f.r); val y = f.c.toward(b + 180 + deg, f.r); drawLine(Hue.across, x, mix(x, y, e), 5 * k.d, StrokeCap.Round); for (p in listOf(x, y)) { drawCircle(Color.White, 8 * k.d, p); drawCircle(Hue.ink, 6 * k.d, p) }; if (e >= 1f) tag(k, "${t.x} ${t.unit}", mix(x, y, 0.32f), Hue.across) } }
    drawCircle(Color.White, 6 * k.d, f.c); drawCircle(Hue.ink, 4 * k.d, f.c) }

/** A plate, a lid or a coin on its edge: beaten metal, with one mark on the rim. */
private fun DrawScope.platter(k: Kit25, c: Offset, r: Float, deg: Double) { val w = (r * 0.10f).coerceIn(2.5f * k.d, 9 * k.d); drawCircle(Color(0xFFA9772C), r, c); drawCircle(Color(0xFFE9C46F), r - w * 0.5f, c); drawCircle(Color(0xFFD5A648), r * 0.72f, c); drawCircle(Color(0xFFEFD089), r * 0.68f, c); for (i in 0 until 12) drawCircle(Color(0xFFB9862F), r * 0.035f, c.toward(i * 30.0 - deg, r * 0.83f)); drawCircle(Color(0xFFA9772C), r * 0.06f, c); val m = c.toward(-90 - deg, r - w * 0.6f); drawCircle(Color.White, max(w * 0.9f, 4 * k.d), m); drawCircle(Hue.rim, max(w * 0.7f, 3 * k.d), m) }

/** A round thing [w] wide that lays its rim out along the ground, as far as [far]; [most]: what has to fit. [goal]: a flag that stands there. Things that do not roll lie beside their own unrolled rim. */
internal fun DrawScope.roll(k: Kit25, w: Double, far: Double, most: Double, run: Float, unit: String, rolls: Boolean, label: Double?, spoke: Boolean, flag: String?, asks: Boolean, widths: Boolean, turns: Int = 1, goal: Double? = null, spoked: Boolean = true) {
    val ground = size.height * 0.70f; val ahead = goal != null && (turns == 1 || !asks); val fit = if (asks && !ahead) 0.75 * w else most
    val z = min((size.width - 36 * k.d) / (fit + max(w, 1.0)).toFloat(), (ground - 40 * k.d) / max(w, most / PI).toFloat()); val x0 = max(18 * k.d + (w / 2 * z).toFloat(), 18 * k.d); val at = far * run; val end = x0 + (far * z).toFloat()
    hills(k, ground); drawRect(Color(0xFFE3C79C), Offset(0f, ground), Size(size.width, size.height - ground)); drawRect(Color(0xFFB98F5C), Offset(0f, ground), Size(size.width, 3 * k.d))
    val r = max((w / 2 * z).toFloat(), 4 * k.d); val c = Offset(if (rolls) x0 + (at * z).toFloat() else x0, ground - r); val deg = if (w > 0) at / (PI * w) * 360 else 0.0
    if (asks && !ahead) { drawLine(Hue.rim, Offset(x0, ground + 14 * k.d), Offset(size.width, ground + 14 * k.d), 4 * k.d, StrokeCap.Round, k.dash); tag(k, (if (turns > 1) "$turns turns: " else if (rolls) "one turn: " else "once round: ") + if (goal != null) "${nice(goal * turns)} $unit" else "?", Offset(size.width * 0.70f, ground + 38 * k.d), Hue.rim) }
    if (run > 0f) drawLine(Hue.rim, Offset(x0, ground + 1 * k.d), Offset(x0 + (at * z).toFloat(), ground + 1 * k.d), 6 * k.d, StrokeCap.Round)
    if (ahead) { val g = x0 + (goal!! * z).toFloat(); flag(k, Offset(g, ground), 40 * k.d, Hue.deep); drawLine(Hue.deep, Offset(x0, ground + 14 * k.d), Offset(g, ground + 14 * k.d), 3 * k.d); tag(k, "${nice(goal)} $unit", Offset((x0 + g) / 2, ground + 38 * k.d), Hue.deep) }
    if (widths && run >= 1f && w > 0) for (i in 0 until 3) { val a = x0 + (i * w * z).toFloat(); val b = x0 + ((i + 1) * w * z).toFloat(); val y = ground + (if (goal != null) 62 else 20) * k.d; if (y < size.height - 8 * k.d) span(k, Offset(a + k.d, y), Offset(b - k.d, y), Hue.across, 3f) }
    if (rolls && spoked) wheel(k, c, r, deg) else if (rolls) platter(k, c, r, deg) else { disc(k, c, r, Color(0xFFF7E7C6), Hue.rim, 5f); drawCircle(Hue.ink, 4 * k.d, c) }
    // On a small wheel the number stands above it, so the line stays in sight.
    if (label != null && r > 12 * k.d) { val high = Offset(c.x, c.y - r - 18 * k.d); val ink = if (spoke) Hue.spoke else Hue.across; if (spoke) drawLine(ink, c, c.toward(58.0, r), 4.5f * k.d, StrokeCap.Round) else drawLine(ink, c.toward(28.0, r), c.toward(208.0, r), 4.5f * k.d, StrokeCap.Round)
        tag(k, "${nice(label)} $unit", if (r < 62 * k.d) high else if (spoke) c.toward(58.0, r * 0.55f) else c + Offset(0f, -0.28f * r), ink) }
    if (run >= 1f && flag != null) { drawLine(Hue.rim, Offset(end, ground - 7 * k.d), Offset(end, ground + 13 * k.d), 3 * k.d, StrokeCap.Round); tag(k, flag + if (turns > 1) " a turn" else "", Offset((x0 + end) / 2, ground + (if (widths) 46 else 34) * k.d), Hue.rim) }
    if (run >= 1f && flag == null && !widths && goal != null) flag(k, Offset(end, ground), 28 * k.d, Hue.rim) }

/** What was answered, laid round the rim of a thing that lies still. */
private fun DrawScope.wrapped(k: Kit25, t: Task.Roll, f: Field, phase: Tell25, said: Double, e: Float) { val a = f.see.turn; val r = f.r * 0.90f; val o = r + 7 * k.d; val one = PI * t.w; val per = 360 / PI; disc(k, f.c, r, Color(0xFFF7E7C6), Hue.ink.copy(alpha = 0.5f), 2.5f)
    if (t.spoke) drawLine(Hue.spoke, f.c, f.c.toward(a + 200, r), 4 * k.d, StrokeCap.Round) else drawLine(Hue.across, f.c.toward(a + 20, r), f.c.toward(a + 200, r), 4 * k.d, StrokeCap.Round)
    if (phase == Tell25.WHY) { for (i in 0..3) { val l = part(e, i / PI.toFloat(), min((i + 1) / PI.toFloat(), 1f)); val wide = if (i < 3) per else 360 - 3 * per; if (l > 0f) { bow(f.c, o, a + i * per, wide * l, if (i % 2 == 0) Hue.across else Hue.rim, k.flat(11f)); if (l >= 1f) tag(k, if (i < 3) "1 width" else "a bit", f.c.toward(a + i * per + wide / 2, r * 0.74f), if (i % 2 == 0) Hue.across else Hue.rim, 13f) } } }
    else { val g = (said / one * 360).coerceAtMost(700.0); bow(f.c, o, a, min(g, 360.0) * e, Hue.rim, k.flat(11f)); if (g > 360 && e >= 1f) bow(f.c, o + 13 * k.d, a, min(g - 360, 340.0), Hue.go, k.flat(9f)) else if (g < 360 && e >= 1f) bow(f.c, o, a + g, 360 - g, Hue.hot, k.dashed); if (phase == Tell25.OFF) drawLine(Hue.ink, f.c.toward(a, r - 7 * k.d), f.c.toward(a, o + 9 * k.d), 3 * k.d, StrokeCap.Round); if (e >= 1f && phase == Tell25.OFF) { val mid = min(g, 360.0) / 2; tag(k, "${nice(said)} ${t.unit}", f.c.toward(a + if (t.spoke && abs(mid - 200) < 45) mid - 50 else mid, r * 0.70f), Hue.rim) } }
    tag(k, "${nice(if (t.spoke) t.w / 2 else t.w)} ${t.unit}", if (t.spoke) f.c.toward(a + 200, r * 0.36f) else f.c, if (t.spoke) Hue.spoke else Hue.across, 14f); if (t.spoke) drawCircle(Hue.ink, 4 * k.d, f.c) }

private fun DrawScope.wider(k: Kit25, t: Task.Wider, phase: Tell25, said: Double, e: Float) { val big = t.old + t.by; val r = min(size.width, size.height) * 0.40f; val z = r * 2 / big; val c = Offset(size.width / 2, size.height / 2); val small = t.old * z / 2; val s = c - Offset(r - small, 0f); val l = c.x - r
    if (phase == Tell25.ASK) { disc(k, c, r, Color(0xFFFFEFD2), Hue.rim); disc(k, s, small, FACE, Hue.ink.copy(alpha = 0.7f), 2.5f); span(k, Offset(l, c.y), Offset(l + 2 * small, c.y), Hue.across, 3.4f); span(k, Offset(l + 2 * small, c.y), Offset(l + 2 * r, c.y), Hue.go, 3.4f); tag(k, "${t.old} ${t.unit}", Offset(l + small, c.y - 18 * k.d), Hue.across); tag(k, "+${t.by}", Offset(l + small + r, c.y - 18 * k.d), Hue.go) }
    else { disc(k, c, r, Color(0xFFFFEFD2), Hue.ink.copy(alpha = 0.35f), 2f); val had = 360.0 * t.old / big; val more = 360.0 * (if (phase == Tell25.OFF) said / (PI * big) else t.by.toDouble() / big)
        bow(c, r + 5 * k.d, 90.0, -had * e, Hue.rim, k.flat(8f)); bow(c, r + 5 * k.d, 90.0 - had, -min(more, 420.0) * e, Hue.go, k.flat(8f)); if (e >= 1f) { tag(k, "the old rim", c.toward(90 - had / 2, r * 0.72f), Hue.rim, 14f); tag(k, "+${nice(if (phase == Tell25.OFF) said else PI * t.by)} ${t.unit}", c.toward(90 - had - more.coerceAtMost(360.0) / 2, r * 0.66f), Hue.go) } } }

private fun DrawScope.rope(k: Kit25, t: Task.Rope, phase: Tell25, said: Double, e: Float) { val rr = size.width * 0.95f; val c = Offset(size.width / 2, size.height * 0.52f + rr); val lift = if (phase == Tell25.ASK) 0f else 62 * k.d * e; val (face, edge) = when { "Moon" in t.thing -> Color(0xFFD9D4C8) to Color(0xFF9C9588); "ball" in t.thing -> Color(0xFFF7F1E6) to Color(0xFF6B5B57); "tank" in t.thing -> Color(0xFF9FA9C4) to Color(0xFF66718F); else -> Color(0xFF7FB7C9) to Color(0xFF5E9BB0) }; drawCircle(face, rr, c); drawCircle(edge, rr, c, style = k.pen(3f)); bow(c, rr + 4 * k.d + lift, 0.0, 180.0, Hue.rim, k.pen(6f))
    tag(k, t.thing, Offset(size.width / 2, size.height * 0.80f), Hue.ink, 16f)
    if (phase == Tell25.ASK) { val a = Offset(size.width / 2, size.height * 0.24f); for (i in 0..3) drawOval(Hue.rim, a - Offset((44 - i * 5) * k.d, (15 - i * 3) * k.d), Size((88 - i * 10) * k.d, (30 - i * 6) * k.d), style = k.pen(4f)); tag(k, "+${t.by} m", a - Offset(0f, 34 * k.d), Hue.rim) }
    else { val top = size.height * 0.52f; span(k, Offset(size.width / 2, top), Offset(size.width / 2, top - lift), Hue.deep, 3.4f); if (e >= 1f) tag(k, (if (phase == Tell25.OFF) nice(said) else nice(Ring.lift(100.0 * t.by))) + " cm", Offset(size.width / 2 + 58 * k.d, top - lift / 2), Hue.deep) }
    tag(k, "Not to size", Offset(56 * k.d, size.height - 18 * k.d), Hue.ink, 12f, Color.Transparent) }

private fun DrawScope.share(k: Kit25, t: Task.Share, f: Field, phase: Tell25, said: Double, e: Float) { val a = f.see.turn; val each = 360.0 / t.n; val r = f.r * 0.94f; drawCircle(Color(0xFFF7E7C6), r, f.c); drawCircle(Color(0xFF5B4A44), r, f.c, style = k.pen(4f)); bow(f.c, r, a, each * t.k, Hue.rim, k.pen(11f))
    if (phase == Tell25.OFF) { val g = (said / (PI * t.w) * 360).coerceAtMost(700.0); bow(f.c, r - 17 * k.d, a, g * e, Hue.go, k.pen(5f)); if (e >= 1f) { val q = f.c.toward(a + g, r - 17 * k.d); drawCircle(Hue.go, 6 * k.d, q); tag(k, "${nice(said)} cm", mix(q, f.c, 0.32f), Hue.go) } }
    if (phase == Tell25.WHY) for (i in 0 until t.n) { val part = part(e, i.toFloat() / t.n, (i + 1f) / t.n); if (part > 0) { drawLine(Hue.ink.copy(alpha = 0.3f), f.c, f.c.toward(a + i * each, r), 1.6f * k.d); if (part >= 1f && i < t.k) tag(k, "${i + 1}", f.c.toward(a + (i + 0.5) * each, r * 0.78f), Hue.rim, 14f, Color.Transparent) } }
    for (i in 0 until t.n) { val p = f.c.toward(a + i * each, r); drawCircle(Color.White, 8 * k.d, p); drawCircle(Color(0xFF5B4A44), 6 * k.d, p) }
    // The size is written on a line that no peg and no red part touches.
    val b = a + each * t.k + (360 - each * t.k) / 2; if (phase != Tell25.WHY) { if (t.spoke) { drawLine(Hue.spoke, f.c, f.c.toward(b, r - 7 * k.d), 3.4f * k.d, StrokeCap.Round); if (phase == Tell25.ASK) tag(k, "${t.w / 2} cm", f.c.toward(b, r * 0.5f), Hue.spoke) } else { drawLine(Hue.across, f.c.toward(b, r - 7 * k.d), f.c.toward(b + 180, r - 7 * k.d), 3.4f * k.d, StrokeCap.Round); if (phase == Tell25.ASK) tag(k, "${t.w} cm", f.c, Hue.across) } }
    if (t.spoke || phase == Tell25.WHY) { drawCircle(Color.White, 6 * k.d, f.c); drawCircle(Hue.ink, 4 * k.d, f.c) } }
