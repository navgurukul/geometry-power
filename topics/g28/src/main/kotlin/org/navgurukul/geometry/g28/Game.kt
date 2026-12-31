package org.navgurukul.geometry.g28

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.min
import kotlin.math.sin

// The game: Light It Once. A round hall at night, lamps that open by a known corner, and a wall that is measured from wherever a lamp hangs.

/** What the first plan for a hall says, for the app. */
internal class Night(val hall: Hall) : Problem {
    override val family = if (hall.level >= 5) Make.FOUR else Make.MARKS
    override val difficulty = doubleArrayOf(0.25, 0.35, 0.45, 0.60, 0.50)[(hall.level - 1).coerceIn(0, 4)]
    private fun write(plan: List<Hang>) = plan.joinToString(" and ") { "${hall.lamps[it.lamp]} from ${it.start}" }
    override val answer = if (hall.level >= 5) hall.made.map { hall.lamps[it.lamp] }.sorted().joinToString(" and ") else write(hall.made)
    /** Every lamp on the wall taken twice as strong, as if it hung in the middle. */
    private val doubled = hall.made.mapIndexed { i, h -> val t = if (hall.hooks[i] == Hall.MIDDLE) -1 else hall.lamps.indexOf(Hall.trap(hall.lamps[h.lamp])); if (t >= 0) h.copy(lamp = t) else h }
    override val bugAnswers = if (hall.level >= 5 || doubled == hall.made) emptyMap() else mapOf(Bug.SAME to write(doubled))
    fun heard(plan: List<Hang>): String = if (hall.won(plan)) answer else if (bugAnswers.isNotEmpty() && plan.indices.any { hall.hooks[it] != Hall.MIDDLE && hall.lamps[plan[it].lamp] == Hall.trap(hall.lamps[hall.made[it].lamp]) }) bugAnswers.getValue(Bug.SAME) else if (hall.level >= 5) plan.map { hall.lamps[it.lamp] }.sorted().joinToString(" and ").let { if (it == answer) "$it, crossing" else it } else write(plan) }

@Composable
internal fun Game(stage: Stage) { var level by remember { mutableIntStateOf(1 + (stage.level() * 4).toInt().coerceIn(0, 2)) }; var night by remember { mutableIntStateOf(0) }; var wins by remember { mutableIntStateOf(0) }
    key(night) { if (level > 5) HallForElla(stage) { stage.done(Keep.game(6)) } else { val hall = remember { Hall.make(level, stage.rng) }
        HallAtNight(stage, hall, onNext = { clean -> wins++; if (clean) level++; night++ }, onStop = { stage.done(Keep.game(hall.level, Hall.MIDDLE in hall.hooks)) }) } } }

private val NIGHT = Color(0xFF17121F); private val WALL = Color(0xFF372B45); private val LIGHT = Color(0xFFFFD98A)

@Composable
internal fun HallAtNight(stage: Stage, hall: Hall, onNext: (clean: Boolean) -> Unit, onStop: () -> Unit) { val sound = LocalSounds.current; val buzz = rememberBuzz(); val night = remember(hall) { Night(hall) }
    var lamps by remember { mutableStateOf<List<Int?>>(hall.hooks.map { null }) }; var starts by remember { mutableStateOf<List<Int?>>(hall.hooks.map { null }) }; var hand by remember { mutableStateOf<Int?>(null) }; var hook by remember { mutableStateOf(if (hall.hooks.size == 1) 0 else -1) }; var on by remember { mutableIntStateOf(0) }; var lit by remember { mutableStateOf(false) }; var tries by remember { mutableIntStateOf(0) }; var note by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { stage.asked() }
    val plan = hall.hooks.indices.map { i -> lamps[i]?.let { l -> starts[i]?.let { s -> Hang(l, s) } } }; val ready = plan.all { it != null }; val run by rememberRun(on.takeIf { lit }, stage.still, 1500); val shown = lit && run >= 1f; val won = lit && hall.won(plan)
    fun dark() { lit = false; note = null }
    fun hang(l: Int, h: Int) { dark(); lamps = lamps.mapIndexed { i, x -> if (i == h) l else if (x == l) null else x }; hand = null; hook = h; val s = starts[h]; if (s != null && !Hall.allowed(hall.lamps[l], hall.hooks[h], s)) starts = starts.mapIndexed { i, x -> if (i == h) null else x }
        if (hall.hooks[h] == Hall.MIDDLE && hall.lamps[l] % 20 != 0) { lamps = lamps.mapIndexed { i, x -> if (i == h) null else x }; note = "From the middle ${hall.lamps[l]}° would end s'inside' a panel. Take a lamp that fills whole ones."; sound.thud() } else { sound.pop(); buzz() } }
    fun take(l: Int) { if (won) return; note = null; if (hall.hooks.size == 1) hang(l, 0) else { dark(); hand = if (hand == l) null else l; sound.pop() } }
    fun press(h: Int) { if (won) return; val l = hand; if (l != null) hang(l, h) else { hook = h; sound.pop() } }
    fun start(p: Int, near: Boolean) { if (won) return; val h = hook; val l = lamps.getOrNull(h); if (h < 0 || l == null) { note = if (hand != null) "First hang the lamp on a s'brass hook'." else "First take a lamp."; return }
        val s = if (near) Hall.nearest(hall.lamps[l], hall.hooks[h], p) else p.takeIf { Hall.allowed(hall.lamps[l], hall.hooks[h], it) }
        if (s == null) { note = "From there it would light the wall it s'hangs on'. Start farther round."; sound.thud() } else if (starts[h] != s) { dark(); starts = starts.mapIndexed { i, x -> if (i == h) s else x }; sound.pop() } else note = null }
    fun switch() { lit = true; on++; tries++; note = null; val p = plan.map { it!! }; if (tries == 1) { val said = night.heard(p); stage.answered(night, said, said == night.answer, stage = if (hall.level >= 5) 3 else 2) }; if (hall.won(p)) sound.good() else sound.thud() }
    val count = hall.lit(plan); val wall = hall.hooks.indices.firstOrNull { hall.hooks[it] != Hall.MIDDLE && lamps[it] != null }; val middle = hall.hooks.indexOf(Hall.MIDDLE)
    fun degs(h: Int) = hall.lamps[lamps[h]!!]
    fun reach(h: Int) = Hall.panels(degs(h), hall.hooks[h])
    /** Of the lamps that light one of [ps], one on the wall if there is any. */
    fun fault(ps: List<Int>): Int = hall.hooks.indices.filter { h -> val s = starts[h]; s != null && lamps[h] != null && ps.any { Hall.wrap(it - s + 1) <= reach(h) } }.let { hs -> hs.firstOrNull { it != middle } ?: hs.firstOrNull() ?: wall ?: 0 }
    val words = note ?: when {
        shown && won -> if (hall.level >= 5) "Every picture once! From the wall, all of it takes r'180°' together." else { val h = wall!!; if (middle >= 0) "Every picture once! On the wall ${degs(h)}° lit r'${reach(h)}', in the middle ${degs(middle)}° lit h'${reach(middle)}'." else "Every picture once! From the wall, ${degs(h)}° lit r'${reach(h)} panels'." }
        shown -> { val faded = (1..Hall.N).any { it !in hall.pictures && count[it] > 0 }; val twice = (1..Hall.N).any { it in hall.pictures && count[it] > 1 }; val h = if (faded) fault((1..Hall.N).filter { it !in hall.pictures && count[it] > 0 }) else if (twice) fault((1..Hall.N).filter { count[it] > 1 }) else wall!!
            (if (faded) "A cloth fades. " else if (twice) "Two lights cross. " else "Some stay dark. ") + "From the ${if (h == middle) "middle" else "wall"}, ${degs(h)}° reaches ${if (h == middle) "h" else "r"}'${reach(h)} panels': change your plan." }
        lit -> "Lights on…"
        hand != null -> "Hang it on a s'brass hook'."
        lamps.all { it == null } -> if (hall.level >= 5) "Pictures all round! Light the s'whole wall' once. Take a lamp." else "Light every picture s'once', and never a striped cloth. Take a lamp."
        hook >= 0 && lamps[hook] != null && starts[hook] == null -> "Where does its light s'start'? Tap a panel; it runs clockwise."
        !ready -> if (lamps.any { it == null }) "Now a lamp for the other hook." else "Tap a lamp in the hall, then where its light starts."
        else -> "Will every picture be lit just once? s'Switch on' and see." }
    Place(words, { Plain(Color(0xFF2A2035), NIGHT) }, light = true, high = 142, pad = { if (won && shown) { Reach { Pick("That's enough") { onStop() }; Go("Next hall") { onNext(tries == 1) } } }
        else { Reach { for ((i, l) in hall.lamps.withIndex()) LampKey(l, held = hand == i, used = i in lamps) { take(i) } }; Go("Switch on", ready && !lit) { switch() } } }) {
        HallView(stage, hall.hooks, hall.lamps, { it in hall.pictures }, lamps, starts, hook, hand != null, if (lit) run else -1f, count, { if (!won) press(it) }, ::start) } }

/** The hall itself. [run]: -1 while it is dark, then how far the light has spread. */
@Composable
private fun androidx.compose.foundation.layout.BoxWithConstraintsScope.HallView(stage: Stage, hooks: List<Int>, degs: List<Int>, picture: (Int) -> Boolean, lamps: List<Int?>, starts: List<Int?>, hook: Int, offering: Boolean, run: Float, count: IntArray, onHook: (Int) -> Unit, onPanel: (Int, Boolean) -> Unit) {
    val k = rememberKit(); val awake = rememberAwake(); val t by rememberFrames(!stage.still, awake); val size = constraints.box(); val d = k.d; val o = Offset(size.width / 2, size.height / 2); val out = min(size.width, size.height) / 2 - 5 * d; val r = out - 43 * d; val spread = if (run < 0) 0f else easy(run)
    fun edge(i: Int) = 90.0 - 20.0 * i
    val show = remember(hooks) { (1..Hall.N).maxBy { i -> hooks.filter { it != Hall.MIDDLE }.minOf { h -> apart(edge(i) + 10, edge(h)) } } }
    fun seat(h: Int) = if (hooks[h] == Hall.MIDDLE) o else o.toward(edge(hooks[h]), r)
    fun hold(h: Int) = if (hooks[h] == Hall.MIDDLE) o else o.toward(edge(hooks[h]), r - 17 * d)
    fun panel(q: Offset) = Hall.wrap(((org.navgurukul.geometry.core.geo.norm(90 - o.dirTo(q))) / 20).toInt() + 1)
    Canvas(Modifier.fillMaxSize().testTag("hall").wakes(awake).semantics { contentDescription = "A round hall with 18 panels, each 20 degrees wide from the middle" + if (run >= 1f) ". Lit: " + (1..Hall.N).filter { count[it] > 0 }.joinToString() else "" }
        .fingerFor(Unit, onDown = { q -> val h = hooks.indices.minByOrNull { (hold(it) - q).getDistance() }; if (h != null && near(q, hold(h), 27 * d)) { onHook(h); false } else if ((q - o).getDistance() in r - 14 * d..out + 10 * d) { onPanel(panel(q), false); true } else false }, onMove = { q, _ -> if ((q - o).getDistance() > r * 0.6f) onPanel(panel(q), true) })) {
        drawCircle(Color.Black.copy(alpha = 0.5f), out + 3 * d, o); drawCircle(WALL, out, o); drawCircle(Color(0xFF2B2036), r, o); for (i in 1..3) drawCircle(Color.White.copy(alpha = 0.035f), r * i / 3.4f, o, style = k.flat(1.2f))
        // How wide a panel is, seen from the middle: the one thing to know about the hall. It stands where no hook is near.
        if (run < 0) { val g = 90.0 - 20 * show + 10; val c = Hue.homeLight; slice(o, r, g - 10, 20.0, c.copy(alpha = 0.10f)); for (e in listOf(g - 10, g + 10)) drawLine(c.copy(alpha = 0.55f), o, o.toward(e, r), 1.6f * d); bow(o, r * 0.42f, g - 10, 20.0, c, k.pen(2.4f)); drawCircle(c, 4 * d, o); tag(k, "20°", o.toward(g, r * 0.42f + 21 * d), c, 15f, Color(0xFF2B2036)) }
        // Light first: it falls on the floor, and then on what hangs on the wall.
        if (run >= 0) for (h in hooks.indices) { val l = lamps[h] ?: continue; val s = starts[h] ?: continue; val at = seat(h); val n = Hall.panels(degs[l], hooks[h]) * spread; val p = k.path; p.rewind(); p.moveTo(at.x, at.y); val a = o.toward(edge(s - 1), r); p.lineTo(a.x, a.y); p.arcTo(Rect(o.x - r, o.y - r, o.x + r, o.y + r), -(edge(s - 1)).toFloat(), 20f * n, false); p.close(); drawPath(p, LIGHT.copy(alpha = 0.34f)); drawPath(p, LIGHT.copy(alpha = 0.75f), style = k.pen(1.6f)) }
        for (i in 1..Hall.N) { val lit = if (run < 0) 0 else hooks.indices.count { h -> val l = lamps[h]; val s = starts[h]; l != null && s != null && Hall.wrap(i - s + 1) <= Hall.panels(degs[l], hooks[h]) * spread }; panelOf(k, o, r, i, picture(i), lit, run >= 1f) }
        drawCircle(Color(0xFFB58A42), r, o, style = k.flat(2f)); val beat = if (stage.still || awake.asleep) 0.5f else (0.5 + 0.5 * sin(t * 3.4)).toFloat()
        for (h in hooks.indices) { val at = seat(h); val b = hold(h); if (offering) drawCircle(Hue.goldLight.copy(alpha = 0.18f + 0.24f * beat), 25 * d, b); brass(k, at, b); val l = lamps[h]; if (l != null) { lamp(k, b, if (hooks[h] == Hall.MIDDLE) 90.0 else edge(hooks[h]), hook == h && run < 0, run >= 0); tag(k, "${degs[l]}°", if (hooks[h] == Hall.MIDDLE) b + Offset(0f, 27 * d) else o.toward(edge(hooks[h]), r - 47 * d), Hue.ink, 15f, LIGHT) } }
        for (h in hooks.indices) { val s = starts[h] ?: continue; if (lamps[h] == null) continue; begin(k, o, r, edge(s - 1), hook == h && run < 0) } }
    for (h in hooks.indices) QuietSpot(if (hooks[h] == Hall.MIDDLE) "The hook in the middle" else "The hook between ${hooks[h]} and ${Hall.wrap(hooks[h] + 1)}", hold(h)) { onHook(h) }
    for (i in 1..Hall.N) QuietSpot("Panel $i, a ${if (picture(i)) "picture" else "cloth"}", o.toward(edge(i) + 10, r + 24 * d), 40.dp) { onPanel(i, false) } }

/** Panel [i]: a small painting in its frame, or a striped cloth. [lit]: how many lamps reach it. */
private fun DrawScope.panelOf(k: Kit28, o: Offset, r: Float, i: Int, picture: Boolean, lit: Int, judged: Boolean) { val d = k.d; val g = 90.0 - 20.0 * i + 10; val c = o.toward(g, r + 21 * d); val e = o.toward(g + 10, r); val e2 = o.toward(g + 10, r + 42 * d); drawLine(Color(0xFF1C1526), e, e2, 1.6f * d); val w = min(38 * d, r * 0.27f); val h = 30 * d
    if (lit > 0) bow(o, r + 21 * d, g - 10, 20.0, LIGHT.copy(alpha = if (lit > 1) 0.75f else 0.42f), k.flat(42f))
    withTransform({ translate(c.x, c.y); rotate((90 - g).toFloat(), Offset.Zero) }) { val a = Offset(-w / 2, -h / 2); val s = Size(w, h)
        if (picture) { drawRect(if (lit > 0) Color(0xFFD9A441) else Color(0xFF8A6A3A), a, s); val m = 3.4f * d; val a2 = a + Offset(m, m); val s2 = Size(w - 2 * m, h - 2 * m); painting(k, i, a2, s2); if (lit == 0) drawRect(Color(0xFF1B1328).copy(alpha = 0.42f), a2, s2); if (lit > 1) drawRect(Color.White.copy(alpha = 0.72f), a2, s2) }
        else { val base = if (lit > 0) Color(0xFFE9E3E6) else Color(0xFF6E5A80); val dark = if (lit > 0) Color(0xFFCDBFC9) else Color(0xFF493A59); val n = 5; for (j in 0 until n) drawRect(if (j % 2 == 0) base else dark, a + Offset(w * j / n, 0f), Size(w / n + 0.6f, h - (if (j % 2 == 0) 0f else 3 * d))); drawRect(Color(0xFFB58A42), a + Offset(-1.5f * d, -1.5f * d), Size(w + 3 * d, 3 * d)) } }
    if (judged) { val m = o.toward(g, r + 35 * d); if (picture && lit == 0) { drawCircle(Color(0xFF1B1328), 8 * d, m); drawCircle(Color(0xFFBFC9FF), 6 * d, m); drawCircle(Color(0xFF1B1328), 5.4f * d, m + Offset(2.6f * d, -1.6f * d)) } else if (picture && lit > 1) tag(k, "×$lit", m, Hue.rim, 12f) else if (!picture && lit > 0) { drawCircle(Hue.rim, 8 * d, m); for (q in listOf(45.0, 135.0)) drawLine(Color.White, m.toward(q, 4 * d), m.toward(q + 180, 4 * d), 2.2f * d, StrokeCap.Round) } } }
/** Five small motifs, so that the wall is a gallery and not a scale. */
private fun DrawScope.painting(k: Kit28, i: Int, a: Offset, s: Size) { val d = k.d; val c = a + Offset(s.width / 2, s.height / 2); when (i % 5) {
    0 -> { drawRect(Color(0xFF8FD0E8), a, s); drawCircle(Color(0xFFFFC73D), 4.4f * d, c - Offset(4 * d, 4 * d)); drawRect(Color(0xFF4E9F5B), a + Offset(0f, s.height * 0.62f), Size(s.width, s.height * 0.38f)) }
    1 -> { drawRect(Color(0xFFFFE0B0), a, s); val p = k.other; p.rewind(); p.moveTo(a.x, a.y + s.height); p.lineTo(a.x + s.width * 0.36f, a.y + s.height * 0.25f); p.lineTo(a.x + s.width * 0.6f, a.y + s.height * 0.7f); p.lineTo(a.x + s.width * 0.76f, a.y + s.height * 0.45f); p.lineTo(a.x + s.width, a.y + s.height); p.close(); drawPath(p, Color(0xFFC4552E)) }
    2 -> { drawRect(Color(0xFF2E7F9E), a, s); drawOval(Color(0xFFFFA24D), c - Offset(8 * d, 4 * d), Size(14 * d, 8 * d)); val p = k.other; p.rewind(); p.moveTo(c.x + 4 * d, c.y); p.lineTo(c.x + 11 * d, c.y - 5 * d); p.lineTo(c.x + 11 * d, c.y + 5 * d); p.close(); drawPath(p, Color(0xFFFFA24D)); drawCircle(Hue.ink, 1.2f * d, c - Offset(4.6f * d, 0.8f * d)) }
    3 -> { drawRect(Color(0xFFF7E9D0), a, s); for (q in 0..4) drawCircle(Color(0xFFD6456A), 3.4f * d, c.toward(q * 72.0 + 18, 4.6f * d)); drawCircle(Color(0xFFFFC73D), 2.8f * d, c) }
    else -> { drawRect(Color(0xFFBCE3C2), a, s); val p = k.other; p.rewind(); p.moveTo(c.x, c.y - 9 * d); p.lineTo(c.x + 7 * d, c.y - 1 * d); p.lineTo(c.x, c.y + 9 * d); p.lineTo(c.x - 7 * d, c.y - 1 * d); p.close(); drawPath(p, Color(0xFF6B4FB5)); drawLine(Color.White, c - Offset(0f, 9 * d), c + Offset(0f, 9 * d), 1.2f * d) } } }
private fun DrawScope.brass(k: Kit28, at: Offset, hold: Offset) { drawLine(Color(0xFF7A5A20), at, hold, 5 * k.d, StrokeCap.Round); drawLine(Color(0xFFE2B24C), at, hold, 2.8f * k.d, StrokeCap.Round); drawCircle(Color(0xFF7A5A20), 12 * k.d, hold); drawCircle(Color(0xFFE2B24C), 10 * k.d, hold, style = k.pen(3f)) }
private fun DrawScope.lamp(k: Kit28, at: Offset, away: Double, picked: Boolean, lit: Boolean) { if (picked) drawCircle(Hue.homeLight, 20 * k.d, at, style = k.pen(2.6f)); if (lit) drawCircle(LIGHT.copy(alpha = 0.45f), 22 * k.d, at); drawCircle(Color(0xFF3C2C14), 14.5f * k.d, at); drawCircle(if (lit) Color(0xFFFFF3CF) else Color(0xFFD9A441), 12.5f * k.d, at); drawCircle(if (lit) Color.White else Color(0xFFF2CE7F), 6.5f * k.d, at); drawCircle(Color(0xFF7A5A20), 3 * k.d, at.toward(away, 12.5f * k.d)) }
/** Where a light starts: a bar across the wall and an arrow clockwise. It says nothing about how far. */
private fun DrawScope.begin(k: Kit28, o: Offset, r: Float, g: Double, on: Boolean) { val c = if (on) Hue.homeLight else LIGHT; drawLine(NIGHT, o.toward(g, r - 4 * k.d), o.toward(g, r + 44 * k.d), 7 * k.d, StrokeCap.Round); drawLine(c, o.toward(g, r - 4 * k.d), o.toward(g, r + 44 * k.d), 4 * k.d, StrokeCap.Round); val m = r + 3 * k.d; val e = o.toward(g - 7.5, m); val s = o.toward(g - 1, m); drawLine(NIGHT, s, e, 8 * k.d, StrokeCap.Round); drawLine(c, s, e, 3.6f * k.d, StrokeCap.Round); val w = s.dirTo(e); for (q in listOf(140, -140)) { val f = e.toward(w + q, 9 * k.d); drawLine(NIGHT, e, f, 7 * k.d, StrokeCap.Round) }; for (q in listOf(140, -140)) drawLine(c, e, e.toward(w + q, 9 * k.d), 3.6f * k.d, StrokeCap.Round) }

/** A lamp in the box: stamped with its corner, and showing it. */
@Composable private fun LampKey(deg: Int, held: Boolean, used: Boolean, onClick: () -> Unit) = Press(onClick, Modifier.semantics { contentDescription = "The lamp of $deg degrees" + if (held) ", in your hand" else if (used) ", hanging" else "" }, color = Color.Transparent, shape = RoundedCornerShape(12.dp), border = null) {
    Box(Modifier.widthIn(min = 58.dp).heightIn(min = 58.dp).drawBehind { val q = CornerRadius(12.dp.toPx()); drawRoundRect(if (held) Color(0xFFB47A14) else Color(0xFF150F1D), Offset.Zero, size, q); drawRoundRect(if (held) LIGHT else if (used) Color(0xFF4A3D5A) else Color(0xFFF0DDB4), Offset.Zero, Size(size.width, size.height - 3.5.dp.toPx()), q)
        val c = Offset(size.width / 2, 17.dp.toPx()); val r = 13.dp.toPx(); val ink = if (used && !held) LIGHT else Hue.goldDark; slice(c - Offset(0f, 7.dp.toPx() - r * 0.2f), r, 270.0 - deg / 2.0, deg.toDouble(), ink.copy(alpha = if (used && !held) 0.6f else 0.85f)) }.padding(start = 9.dp, end = 9.dp, top = 28.dp, bottom = 6.dp), Alignment.Center) { T("$deg°", display(17.sp, if (used && !held) LIGHT else Hue.ink)) } }

/** The last hall: the learner sets it. The lamps shine from the start, and what they light becomes the riddle. */
@Composable
internal fun HallForElla(stage: Stage, onDone: () -> Unit) { val sound = LocalSounds.current; val buzz = rememberBuzz(); val hooks = remember { listOf(Hall.MIDDLE, 5 + stage.rng.nextInt(8)) }; val degs = listOf(40, 60, 80, 100, 120)
    var lamps by remember { mutableStateOf<List<Int?>>(listOf(null, null)) }; var starts by remember { mutableStateOf<List<Int?>>(listOf(null, null)) }; var hand by remember { mutableStateOf<Int?>(null) }; var hook by remember { mutableIntStateOf(-1) }; var found by remember { mutableIntStateOf(0) }; var note by remember { mutableStateOf<String?>(null) }
    val plan = hooks.indices.map { i -> lamps[i]?.let { l -> starts[i]?.let { s -> Hang(l, s) } } }; val made = plan.filterNotNull(); val count = Hall(6, hooks, degs, emptySet(), emptyList()).lit(plan); val crossing = count.any { it > 1 }; val full = made.size == 2; val set = (1..Hall.N).filter { count[it] > 0 }.toSet()
    fun hang(l: Int, h: Int) { found = 0; note = null; lamps = lamps.mapIndexed { i, x -> if (i == h) l else if (x == l) null else x }; hand = null; hook = h; starts = starts.mapIndexed { i, x -> if (i == h) Hall.nearest(degs[l], hooks[h], x ?: (hooks[1] + 5)) else x }; sound.pop(); buzz() }
    fun start(p: Int, near: Boolean) { val h = hook; val l = lamps.getOrNull(h) ?: return; val s = if (near) Hall.nearest(degs[l], hooks[h], p) else p.takeIf { Hall.allowed(degs[l], hooks[h], it) }; if (s == null) note = "From there it would light the wall it s'hangs on'." else { note = null; if (starts[h] != s) { found = 0; starts = starts.mapIndexed { i, x -> if (i == h) s else x }; sound.pop() } } }
    fun ask() { found = Hall(6, hooks, degs, set, made).answers(3).size; if (found == 1) sound.good() else sound.pop() }
    val words = note ?: when { found == 1 -> "Ella finds only s'one way'. That is a real riddle!"; found > 1 -> "Ella finds s'another way', too. Move a light, so that only yours fits."; hand != null -> "Hang it on a s'brass hook'."; !full -> "Now you set a hall for Ella. Hang s'two lamps': what they light gets a picture."; crossing -> "Two lights cross. Move one: tap where it should s'start'."; else -> "Pictures hang where there is light. Can Ella find your lamps from them?" }
    Place(words, { Plain(Color(0xFF2A2035), NIGHT) }, light = true, high = 142, pad = { Reach { for ((i, l) in degs.withIndex()) LampKey(l, held = hand == i, used = i in lamps) { hand = if (hand == i) null else i; sound.pop() } }; if (found == 0) Go("Let Ella try", full && !crossing) { ask() } else Go("Go on", onClick = onDone) }) {
        HallView(stage, hooks, degs, { it in set }, lamps, starts, hook, hand != null, if (made.isEmpty()) -1f else 1f, count, { h -> hand?.let { hang(it, h) } ?: run { hook = h } }, ::start) } }
