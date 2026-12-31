package org.navgurukul.geometry.g03

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/** A click and a rising note for every slat that comes out, so a wider corner also sounds higher. */
@Composable internal fun rememberClick(): (Double, Double) -> Unit { val s = LocalSounds.current; val buzz = rememberBuzz(); return remember(s, buzz) { { a, b -> if ((a / 10).toInt() != (b / 10).toInt()) { buzz(); s.note(240.0 + 2.4 * b, 80, 0.16f) } } } }
/** 0..1, slowly up and down, for a bead that wants to be pulled. It rests after a while. */
@Composable internal fun rememberPulse(on: Boolean): Pair<() -> Float, Modifier> { val still = LocalStill.current; val awake = rememberAwake(); val t = rememberFrames(on && !still, awake); return { if (on && !still) (sin(t.value * 3.2f) + 1) / 2 else 0f } to Modifier.wakes(awake) }

/** A fan being opened towards [goal] degrees by a finger or by keys. */
internal class Pull(val open: Glide, val pleats: Glide, val goal: Int, val most: Double, private val click: (Double, Double) -> Unit, private val onFit: () -> Unit) {
    var fit by mutableStateOf(false); private set
    /** −1 when it was let go too early, 1 when it sticks out, 0 while nothing can be said. */
    var miss by mutableIntStateOf(0); private set
    private var raw = 0.0
    fun hold(): Boolean { if (fit) return false; open.hold(); raw = open.v; return true }
    fun by(d: Double) { if (fit) return; raw = (raw + d).coerceIn(0.0, most); val next = if (abs(raw - goal) < 2.2) goal.toDouble() else raw; click(open.v, next); open.set(next); miss = 0 }
    fun drop() { if (fit) return; if (abs(raw - goal) <= 4) { open.to(goal.toDouble(), 160) { land() } } else miss = if (raw < goal) -1 else 1 }
    fun step(n: Int) { if (fit) return; raw = (raw.roundToInt() + n).toDouble().coerceIn(0.0, most); click(open.v, raw); val aim = raw; open.to(aim, 180) { if (aim.roundToInt() == goal) land() else miss = if (aim > goal) 1 else 0 } }
    /** Opens by itself, for someone who only taps, and to show an answer. */
    fun run(ms: Int = 1100) { if (!fit) { raw = goal.toDouble(); open.to(raw, ms) { land() } } }
    private fun land() { if (fit) return; fit = true; miss = 0; onFit(); pleats.to(1.0, 600) }
}
@Composable internal fun rememberPull(goal: Int, most: Double = 180.0, vararg key: Any?, onFit: () -> Unit = {}): Pull { val o = rememberGlide(0.0, goal, *key); val p = rememberGlide(0.0, goal, *key); val c = rememberClick(); return remember(goal, *key) { Pull(o, p, goal, most, c, onFit) } }
/** The keys that open the fan without pulling it. */
@Composable internal fun androidx.compose.foundation.layout.RowScope.FanKeys(p: Pull) { Step("−1", "Close by 1 degree", !p.fit) { p.step(-1) }; Step("+1", "Open by 1 degree", !p.fit) { p.step(1) }; Step("+10", "Open by 10 degrees", !p.fit) { p.step(10) } }

/** The corner with the fan in it. [way] −1 pulls from the second arm back to the first one, or on through the empty side. */
@Composable
internal fun FanScene(c: Corner, p: Pull, from: Double = c.from, way: Int = 1, row: Color = Hue.first, tag: String = "scene", stop: Double = p.goal.toDouble(), fit: Fit = reach(from, way * p.goal.toDouble(), 152.0, 24f), under: DrawScope.(View, Pen) -> Unit = { _, _ -> }, front: DrawScope.(View, Pen) -> Unit = { v, _ -> longer(v, c, FAN + 14); corner(v, c) }) {
    val (pulse, rest) = rememberPulse(!p.fit)
    Scene("A corner and a paper fan. The fan is open ${p.open.v.roundToInt()} degrees.", rest, tag, fit = fit, onDown = { v, at -> v.far(at) > 22 && p.hold() }, onMove = { v, at, by -> p.by(stepFrom(v.deg(at - by), v.deg(at)) * way) }, onUp = { _, _, tap -> if (!tap) p.drop() }, over = { v -> if (!p.fit) Bead(v, from + way * p.open.v) { p.step(10) } }) { v, pen ->
        under(v, pen); fan(v, pen, from, p.open.v, way, row = row, pleats = p.pleats.f, stop = stop); front(v, pen); if (!p.fit) grip(v, from + way * p.open.v, pulse = pulse()) }
}

/** The signature: guess a corner, fill it with equal slats, see the fan become a protractor, and turn that until zero no longer matters. */
@Composable
internal fun FanWay(stage: Stage) {
    val rng = stage.rng; val near = remember { Corner(listOf(34, 37, 43, 46, 47, 53, 56, 58, 63, 64).random(rng), 0.0, 146, 120).sat(stage.pose(), rng).let { it.copy(a = maxOf(it.a, 100), b = maxOf(it.b, 90)) } }
    val wide = remember { Corner(listOf(104, 113, 116, 124, 127, 133, 136, 142).random(rng), 0.0, 112, 146).sat(stage.pose(), rng).let { it.copy(a = maxOf(it.a, 90), b = maxOf(it.b, 100)) } }
    val beats = remember { if (stage.depth <= 1) listOf("guess", "fill", "guess2", "fill2") else listOf("open", "rows", "pick", "turn", "join") }
    var at by remember { mutableIntStateOf(0) }; val said = remember { mutableStateListOf<Int>() }; val sums = remember { mutableStateListOf<String>() }
    fun next() { if (at < beats.size - 1) at++ else stage.done(Keepsake("The number of a corner is how many thin 'degrees' fill the gap. Zero is handy, but only the gap counts.", "∠AOB = " + (sums.lastOrNull() ?: "${wide.t}°"), if (stage.depth <= 1) "You filled ${near.t}° and ${wide.t}°." else "The tool lay crooked, and the corner was still ${near.t}°.")) }
    key(at) { when (beats[at]) {
        "open" -> OpenTo(stage, near) { next() }
        "guess", "guess2" -> { val c = if (beats[at] == "guess") near else wide; Guess(stage, c, if (beats[at] == "guess2") "This one is wide. How wide does it look?" else "How wide is this corner? Slide along the strip.") { said += it; next() } }
        "fill", "fill2" -> Fill(if (beats[at] == "fill") near else wide, said.last(), last = at == beats.size - 1) { next() }
        "rows" -> Rows(near) { next() }
        "pick" -> PickRow(near, rng.nextBoolean()) { next() }
        "turn" -> TurnTool(near) { sums += it; next() }
        else -> Join(near, listOf(20, 30, 40).random(rng)) { next() }
    } }
}

/** Beat 1: say it before measuring it. */
@Composable
internal fun Guess(stage: Stage, c: Corner, say: String, onSaid: (Int) -> Unit) { var n by remember { mutableStateOf<Int?>(null) }; LaunchedEffect(Unit) { stage.asked() }
    Page(say, Hue.ground, line = "", top = { Strip(n) { n = it } }, pad = { Keys { Go("This wide", (n ?: 0) > 0) { val p = SayIt(c); val s = n!!; stage.answered(p, "$s", stage.estimated(Sense.ANGLE, s.toDouble(), c.t.toDouble()), look = c.look(), stage = 1, turned = p.turned); onSaid(s) } } }) {
        Scene("A corner drawn with two lines", fit = reach(c.from, c.t.toDouble(), 152.0, 24f)) { v, _ -> slice(v, c.from, c.t.toDouble(), 46.0, Hue.slat.copy(alpha = 0.35f)); corner(v, c) } } }

/** For someone who has filled corners before, the other way round: here is the number, open the fan that far. It has no numbers on it, so the slats and pleats have to be counted. */
@Composable
private fun OpenTo(stage: Stage, c: Corner, onNext: () -> Unit) { val t = c.t; val q = remember { DrawIt(c, fan = true) }; val open = rememberGlide(0.0); var raw by remember { mutableDoubleStateOf(0.0) }; var sent by remember { mutableStateOf<Int?>(null) }; val click = rememberClick(); val s = sent; val now = open.v.roundToInt(); val (pulse, rest) = rememberPulse(s == null); LaunchedEffect(Unit) { stage.asked() }
    fun to(x: Double) { if (sent != null) return; raw = x.coerceIn(0.0, 120.0); val next = raw.roundToInt().toDouble(); click(open.v, next); open.set(next) }
    val slats = "${t / 10} slats and ${t % 10} thin pleats"
    val say = if (s == null) "Open the fan to '$t°'. It has no numbers, but each slat is '10°'." else if (s == t) "Yes, $slats. Now the numbers show it too." else when (q.slip(s)) { null -> if (abs(s - t) <= q.within) "You opened $s°, one thin pleat away. Now the numbers show it." else "You opened $s°. The numbers say that $t° is $slats."
        Bug.TEN -> "You opened $s°. A shut fan is '0', so the first slat ends at 10."; else -> if (s < t) "$s° is only whole slats. $t° needs ${t - s} thin 'pleats' more." else "$s° is only whole slats. $t° stops ${s - t} thin 'pleats' before." }
    Page(say, Hue.ground, line = if (s == null) "" else inSlats(t), pad = {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { Slip("1 slat more", Modifier.weight(1f), on = s == null && now <= 110, size = 14f) { to(now + 10.0) }; Slip("1 pleat more", Modifier.weight(1f), on = s == null && now < 120, size = 14f) { to(now + 1.0) }; Slip("1 pleat less", Modifier.weight(1f), on = s == null && now > 0, size = 14f) { to(now - 1.0) } }
        Keys { Go(if (s == null) "Like this" else "Next", s != null || now >= 3) { if (s == null) { sent = now; stage.answered(q, q.told(now), abs(now - t) <= q.within, look = c.look(), stage = q.need, turned = q.turned); open.to(t.toDouble(), 900) } else onNext() } } }) {
        Scene("A paper fan without numbers. ${now / 10} slats and ${now % 10} thin pleats are open.", rest, fit = reach(c.from, 120.0, 152.0, 24f), onDown = { v, at -> s == null && v.far(at) > 22 && run { raw = open.v; true } }, onMove = { v, at, by -> to(raw + stepFrom(v.deg(at - by), v.deg(at))) }, over = { v -> if (s == null) Bead(v, c.from + open.v) { to(now + 10.0) } }) { v, pen ->
            arm(v, c.from, 146.0); fan(v, pen, c.from, open.v, numbers = s != null, pleats = 1f); if (s == null) grip(v, c.from + open.v, pulse = pulse()) else { arm(v, c.end, 146.0); if (s != t) guessArm(v, pen, c.from + s, 142.0, "you: $s°") } } } }

/** Beat 2: equal slats, then thin pleats. The guess lies across it as a dashed arm. */
@Composable
private fun Fill(c: Corner, said: Int, last: Boolean, onNext: () -> Unit) { val p = rememberPull(c.t); val full = (p.open.v / 10 + 1e-6).toInt() * 10
    val say = when { p.fit -> (if (abs(said - c.t) <= 1) "Just as you said: " else "") + "${c.t / 10} slats of 10° and ${c.t % 10} thin pleats fill it. One pleat is 1 'degree'."
        p.miss > 0 -> "The fan sticks out past the arm. Close it a little."; p.miss < 0 -> "There is still a gap. Pull it to the other arm."; else -> "Pull the bead until the fan fills the corner." }
    Page(say, Hue.ground, line = if (p.fit) inSlats(c.t) else if (full > 0) "$full°" else "", top = { Strip(said, if (p.fit) c.t else null) }, pad = { Keys { FanKeys(p); Go(if (last) "Keep this" else "Next", p.fit, onClick = onNext) } }) {
        FanScene(c, p, fit = reach(c.from, (if (p.fit) maxOf(c.t, said) else c.t + 14).toDouble(), 152.0, 24f), under = { v, pen -> if (p.fit && abs(said - c.t) > 1) guessArm(v, pen, c.from + said, 142.0, "you: $said°") }) } }

/** Beat 3: a fan pulled from one wall to the other, from both sides, is a protractor. */
@Composable
private fun Rows(near: Corner, onNext: () -> Unit) { val base = remember { (near.t % 5 - 2) * 4.0 }; val right = rememberGlide(0.0, "r"); val left = rememberGlide(0.0, "l"); val firm = rememberGlide(0.0, "f"); val click = rememberClick(); var raw by remember { mutableDoubleStateOf(0.0) }
    val turn = if (right.v < 180) 1 else if (left.v < 180) -1 else 0; val (pulse, rest) = rememberPulse(turn != 0); var stopped by remember { mutableStateOf(false) }
    var began by remember { mutableIntStateOf(0) }
    fun side() = if (turn == 1) right else left
    fun finish(g: Glide) { g.to(180.0, 200) { raw = 0.0; stopped = false; if (left.v >= 180) firm.to(1.0, 900) } }
    fun tapOn() { val g = side(); val to = ((g.v / 10).roundToInt() * 10 + 10.0).coerceAtMost(180.0); click(g.v, to); if (to >= 180) finish(g) else g.set(to) }
    val say = when { turn == 1 -> if (stopped) "Go on, right over to the other wall." else "Now pull the fan 'all the way' over."; turn == -1 -> if (stopped) "Go on, right back to the other wall." else "18 slats make half a turn. Pull one from the 'left' too."; else -> "A fan with two rows of numbers. That is a 'protractor'." }
    Page(say, Hue.ground, line = if (right.v >= 180) "18 × 10° = 180°" else (side().v / 10).toInt().let { if (it > 0) "$it × 10° = ${it * 10}°" else "" }, pad = { Keys { if (turn != 0) Step("+10", "Open by 10 degrees") { tapOn() }; Go("Next", turn == 0, onClick = onNext) } }) {
        Scene("A paper fan on a wall. Open ${side().v.roundToInt()} degrees from the ${if (turn == 1) "right" else "left"}.", rest, cy = 0.62f, tall = 300f, step = turn, onDown = { v, at -> if (turn == 0 || v.far(at) < 22) false else { side().hold(); raw = side().v; began = turn; true } },
            onMove = { v, at, by -> if (turn != 0) { val g = side(); raw = (raw + turn * stepFrom(v.deg(at - by), v.deg(at))).coerceIn(0.0, 180.0); val to = if (raw > 177) 180.0 else raw; if (to >= 180) { click(g.v, 179.9); finish(g) } else { click(g.v, to); g.set(to) } } },
            onUp = { _, _, tap -> if (turn != 0 && turn == began && !tap) { if (raw > 165) finish(side()) else stopped = true } }, over = { v -> if (turn != 0) Bead(v, if (turn == 1) base + right.v else base + 180 - left.v) { tapOn() } }) { v, pen ->
            val f = firm.f; arm(v, base, 156.0, w = 3f); arm(v, base + 180, 156.0, w = 3f)
            if (f < 1) { fan(v, pen, base, right.v, 1, numbers = right.v < 180 || left.v < 1, alpha = 1 - f)
                if (left.v > 0.05) fan(v, pen, base + 180, left.v, -1, row = Hue.second, r = 112.0, alpha = 1 - f) }
            if (f > 0) tool(v, pen, base, skin = Skin.PAPER, alpha = f)
            if (turn == 1) grip(v, base + right.v, pulse = pulse()) else if (turn == -1) grip(v, base + 180 - left.v, color = Hue.second, pulse = pulse()) } } }

/** Beat 3, second half: an arm crosses two numbers, and where the fan starts says which one counts. */
@Composable
private fun PickRow(near: Corner, leftZero: Boolean, onNext: () -> Unit) { val c = remember { near.copy(a = 156, b = 156) }; val ask = remember { ReadTool(c, leftZero) }; val tool = ask.tool; val zero = if (leftZero) c.end else c.from; val other = if (leftZero) c.from else c.end; val way = if (leftZero) -1 else 1
    val good = rememberPull(c.t, 180.0, "good"); val bad = rememberPull(180 - c.t, 180.0, "bad"); var held by remember { mutableIntStateOf(0) }; val far = zero + 180; val done = good.fit; val (pulse, rest) = rememberPulse(!done)
    val say = when { done -> "The fan starts at the arm on 'zero', so ${c.t}° counts."; bad.fit -> "${180 - c.t}° fills the 'empty' side. Now pull from the arm on zero."; good.miss != 0 || bad.miss != 0 -> "Pull until you reach the arm that crosses the numbers."; else -> "Is it ${c.t} or ${180 - c.t}? Pull a fan to see which one is this corner." }
    Page(say, Hue.ground, line = if (done) "∠AOB = ${c.t}°" else if (bad.fit) "${c.t}° + ${180 - c.t}° = 180°" else "", pad = { Keys { Go("Next", done, onClick = onNext) } }) {
        Scene("A protractor on a corner. One arm is on zero, the other crosses ${c.t} and ${180 - c.t}.", rest, fit = half(tool.turn).and(zero, 158.0, 18f).and(far, 158.0, 18f).and(other, 156.0, 22f), onDown = { v, at -> val g = apart(v.deg(at), zero + way * good.open.v); val b = apart(v.deg(at), far - way * bad.open.v); held = if (v.far(at) < 60 || minOf(g, b) > 24) 0 else if (g <= b) 1 else 2; when (held) { 1 -> good.hold(); 2 -> bad.hold(); else -> false } },
            onMove = { v, at, by -> val d = stepFrom(v.deg(at - by), v.deg(at)); if (held == 1) good.by(way * d) else if (held == 2) bad.by(-way * d) }, // A bead that is only tapped opens its fan by itself.
            onUp = { _, _, tap -> val f = if (held == 1) good else bad; if (tap) f.run() else f.drop() },
            over = { v -> if (!done) { QuietSpot("Pull the fan from the arm on zero", v.at(zero, FAN + 20)) { good.run() }; if (!bad.fit) QuietSpot("Pull the fan from the other side", v.at(far, FAN + 20)) { bad.run() } } }) { v, pen ->
            arm(v, far, 150.0, Hue.soft, 2f, dash = true); tool(v, pen, tool.turn, skin = Skin.PAPER)
            fan(v, pen, far, bad.open.v, -way, r = 82.0, numbers = false, row = if (leftZero) Hue.first else Hue.second, alpha = if (done) 0.35f else 0.85f); fan(v, pen, zero, good.open.v, way, r = 82.0, numbers = false, alpha = 0.92f); over(v, c)
            label(pen, "${c.t}", v.at(other, if (leftZero) RIM - 37 else 150.0), 14 * v.u, if (leftZero) Hue.second else Hue.first); label(pen, "${180 - c.t}", v.at(other, if (leftZero) 150.0 else RIM - 37), 14 * v.u, (if (leftZero) Hue.first else Hue.second).copy(alpha = if (done) 0.35f else 1f))
            if (done) letters(v, pen, c, beside = 26.0) else { grip(v, zero + way * good.open.v, pulse = pulse()); if (!bad.fit) grip(v, far - way * bad.open.v, color = Hue.soft, pulse = 0f) } } } }

/** Beat 4: the discovery. Both numbers change, and the gap between them never moves. [onNext] gets the last line. */
@Composable
internal fun TurnTool(corner: Corner, skin: Skin = Skin.PAPER, onNext: (String) -> Unit) { val c = remember { corner.copy(a = 158, b = 158) }; val t = c.t; var picked by remember { mutableStateOf<String?>(null) }; val r1 = rememberGlide(0.0); var raw by remember { mutableDoubleStateOf(0.0) }; val rests = remember { mutableStateListOf(0) }; val buzz = rememberBuzz()
    val now = r1.v.roundToInt(); val done = rests.size >= 4
    fun rest(x: Int) { r1.to(x.toDouble(), 160) { if (rests.size < 4 && rests.all { abs(it - x) >= 8 }) { rests += x; buzz() } } }
    fun by(d: Double) { raw = (raw + d).coerceIn(0.0, 180.0 - t); r1.set(raw) }
    val say = when { picked == null -> "The tool will turn about the point. Touch what will 'not' change."; done -> if (picked == "gap") "Both numbers changed. The 'gap' stayed $t°, as you said." else "Both numbers changed. Only the 'gap' between them stayed: $t°."; rests.size == 1 -> "Turn the tool and watch the two numbers."; else -> "Again: stop somewhere new." }
    Page(say, Hue.ground, line = if (picked == null) "$t° − 0° = $t°" else takeAway(now, now + t), pad = {
        Row(Modifier.fillMaxWidth().heightIn(min = 30.dp), Arrangement.spacedBy(6.dp)) { for (i in 1..3) { val x = rests.getOrNull(i); Box(Modifier.weight(1f).heightIn(min = 30.dp).background(if (x == null) Color(0x12000000) else Color.White, RoundedCornerShape(9.dp)), Alignment.Center) { T(if (x == null) "" else "${x + t} − $x = $t", sans(13.sp, Hue.ink, FontWeight.Bold, TextAlign.Center), Modifier.padding(vertical = 5.dp)) } } }
        Keys { TurnKey(1, on = picked != null && now > 0) { raw = r1.v; rest((now - 5).coerceAtLeast(0)) }; TurnKey(-1, on = picked != null && now < 180 - t) { raw = r1.v; rest((now + 5).coerceAtMost(180 - t)) }; Go("Next", done) { onNext(takeAway(now, now + t)) } } }) {
        // The tool turns with the finger. Its first row starts lower as the reading on the first arm grows.
        Scene("A protractor on a corner. The arms cross $now and ${now + t}.", onDown = { v, at -> if (picked == null || v.far(at) < 24 || v.far(at) > 160) false else { r1.hold(); raw = r1.v; true } }, onMove = { v, at, by -> by(-stepFrom(v.deg(at - by), v.deg(at))) }, onUp = { _, _, tap -> if (!tap) rest(r1.v.roundToInt()) },
            over = { v -> if (picked == null) { Spot("The first number, 0", v.at(c.from, 150.0), 56.dp) { picked = "one" }; Spot("The second number, $t", v.at(c.end, 150.0), 56.dp) { picked = "two" }; Spot("The gap between the arms", v.at(c.from + t / 2.0, 62.0), 64.dp) { picked = "gap" } } }) { v, pen ->
            slice(v, c.from, t.toDouble(), RIM, Hue.slat.copy(alpha = 0.5f)); tool(v, pen, c.from - r1.v, skin = skin, alpha = 0.92f, two = 0.35f); slice(v, c.from, t.toDouble(), 66.0, Hue.slat); bow(v, c.from, t.toDouble(), 66.0, Hue.slatDeep, 2.4f); over(v, c)
            write(pen, "$t°", v.at(c.from + t / 2.0, 46.0), 17 * v.u, Hue.ink)
            val a = v.at(c.from, 150.0); val b = v.at(c.end, 150.0); label(pen, "$now", a, 16 * v.u, Hue.first); label(pen, "${now + t}", b, 16 * v.u, Hue.first)
            if (picked == null) for (o in listOf(a, b, v.at(c.from + t / 2.0, 62.0))) drawCircle(Hue.you, 24 * v.u, o, style = androidx.compose.ui.graphics.drawscope.Stroke(2 * v.u, pathEffect = dashed(5 * v.u, 5 * v.u))) } } }

/** Beat 5: the fan passes the shared arm without stopping, so corners side by side add up. */
@Composable
private fun Join(c1: Corner, more: Int, onNext: () -> Unit) { val whole = c1.t + more; val c = remember { Corner(whole, c1.from, 140, 140) }; val p = rememberPull(whole, 180.0, "join"); val past = p.open.v >= c1.t - 0.5
    val say = when { p.fit -> "The fan never stopped, so corners side by side 'add up'."; p.miss > 0 -> "It sticks out now. Close it a little."; past -> "${c1.t}° so far. Go on past the middle arm."; else -> "A $more° corner opens beside yours. Fan them 'both'." }
    Page(say, Hue.ground, line = if (p.fit) "${c1.t}° + $more° = $whole°" else if (past) "${c1.t}° + …" else "", pad = { Keys { FanKeys(p); Go("Keep this", p.fit, onClick = onNext) } }) {
        FanScene(c, p, under = { v, pen -> slice(v, c.from + c1.t, more.toDouble(), 112.0, Color(0x552E9E8F)); if (!p.fit) write(pen, "$more°", v.at(c.from + c1.t + more / 2.0, 84.0), 17 * v.u, Hue.ink) }) { v, pen -> corner(v, c); arm(v, c.from + c1.t, 140.0); if (p.fit) { label(pen, "${c1.t}°", v.at(c.from + c1.t / 2.0, 72.0), 14 * v.u, Hue.ink); label(pen, "$more°", v.at(c.from + c1.t + more / 2.0, 72.0), 14 * v.u, Hue.ink) } } } }
