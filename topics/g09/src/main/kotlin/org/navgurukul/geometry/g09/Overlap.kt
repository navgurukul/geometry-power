package org.navgurukul.geometry.g09

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.max
import kotlin.math.min

// "Lay two on the longest." The phone does one, you do two with your hands, then only the numbers are left.

/** Sticks being laid by hand: the longest goes down first, then one from each end. Afterwards the tips can be lifted. */
@Composable internal fun BoxWithConstraintsScope.LayBench(s: Swing, stage: Stage, state: Laid, light: Boolean = true, over: DrawScope.(Seat, Float) -> Unit = { _, _ -> }) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val seat = remember(s, w, h) { swingSeat(s.t, w, h, d) }
    if (state.both && state.move.all { it >= 1f }) { SwingBench(s, stage, light, over = over); return }
    val set = rememberGeo(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val long = s.t.map { it * seat.k }; val lies = remember(seat) { scattered(Rect(0f, 4 * d, w, max(h * 0.5f, seat.o.y - 66 * d)), long, d, kotlin.random.Random(s.t.hashCode())) }; val home = remember(seat) { seat.lies() }; val base = s.who[0]
    var held by remember { mutableIntStateOf(-1) }; var by by remember { mutableStateOf(Offset.Zero) }
    fun put(i: Int) { if (state.put[i]) return; if (!state.put[base] && i != base) { state.wrong = i; state.shake = 1f; sounds.thud(); buzz(); return }; state.wrong = -1; state.from[i] = if (held == i) by else Offset.Zero; state.put[i] = true; sounds.note(if (i == base) 196.0 else 262.0, 90, 0.18f); buzz() }
    rememberFrames(state.put.indices.any { state.put[it] && state.move[it] < 1f } || state.shake > 0f) { dt -> for (i in 0..2) if (state.put[i] && state.move[i] < 1f) state.move[i] = if (stage.still) 1f else min(1f, state.move[i] + dt / 0.5f); state.shake = if (stage.still) 0f else max(0f, state.shake - dt * 2.4f) }
    fun lie(i: Int): Lie { val from = Lie(lies[i].mid + (if (state.put[i]) state.from[i] else if (held == i) by else Offset.Zero), lies[i].deg); return if (state.put[i]) from.to(home[i], ease(state.move[i])) else from }
    fun at(p: Offset) = (0..2).filter { !state.put[it] }.map { it to gap(p, lie(it).a(long[it]), lie(it).b(long[it])) }.minByOrNull { it.second }?.takeIf { it.second < 30 * d }?.first ?: -1
    Canvas(Modifier.fillMaxSize().testTag("lay").semantics { contentDescription = "Loose sticks of ${s.t.joinToString(", ")}. " + if (state.put[base]) "The ${s.t[base]} lies ready below." else "" }.finger(onDown = { p -> held = at(p); by = Offset.Zero; held >= 0 }, onMove = { _, m -> by += m }, onUp = { p, tapped -> val i = held; if (i >= 0 && (tapped || p.y > seat.o.y - 70 * d)) put(i); held = -1; by = Offset.Zero })) { val u = density; val ink = if (light) Hue.chalk else Hue.pale
        if (!state.put[base]) { drawLine(ink.copy(alpha = 0.55f), seat.o, seat.end, 2.4f * u, StrokeCap.Round, dots(7 * u, 7 * u)); for (p in listOf(seat.o, seat.end)) drawLine(ink.copy(alpha = 0.7f), p - Offset(0f, 9 * u), p + Offset(0f, 9 * u), 2.4f * u, StrokeCap.Round) }
        for (i in s.who.filter { state.put[it] } + (0..2).filter { !state.put[it] && it != held } + listOf(held).filter { it >= 0 && !state.put[it] }) { val l = lie(i); val shake = if (state.wrong == i) kotlin.math.sin(state.shake * 26) * 6 * u * state.shake else 0f; val a = l.a(long[i]) + Offset(shake, 0f); val b = l.b(long[i]) + Offset(shake, 0f); val t = if (state.put[i]) ease(state.move[i]) else 0f; stick(a, b, Woods.three[i], mix(14f, if (i == base) 19f else 12f, t) * u, u); if (state.put[i] && t >= 1f) { val e = if (i == s.who[1]) seat.o else if (i == s.who[2]) seat.end else null; if (e != null) pin(e, u) }
            val m = (a + b) / 2f; val put = Offset(0f, if (i == base) 26 * u else -25 * u) * t.toDouble(); val out = if (long[i] < 58 * u) Offset(0f, -24 * u) * (1.0 - t) else Offset.Zero; stamp(set, "${s.t[i]}", m + put + out, u) } }
    for (i in 0..2) if (!state.put[i]) QuietSpot("Stick ${s.t[i]}", lie(i).mid) { put(i) } }
/** How far the laying has got. */
internal class Laid { val put = androidx.compose.runtime.mutableStateListOf(false, false, false); val move = androidx.compose.runtime.mutableStateListOf(0f, 0f, 0f); val from = arrayOf(Offset.Zero, Offset.Zero, Offset.Zero); var wrong by mutableIntStateOf(-1); var shake by mutableStateOf(0f); val both get() = put.all { it } }
private fun gap(p: Offset, a: Offset, b: Offset): Float { val l = b - a; val t = (((p - a).x * l.x + (p - a).y * l.y) / max(1f, l.getDistanceSquared())).coerceIn(0f, 1f); return (p - a - l * t).getDistance() }

/** Four sets of three to choose from, each drawn to one scale. */
@Composable internal fun FourSets(stage: Stage, q: Sets, ground: androidx.compose.ui.graphics.Brush, light: Boolean, onDone: () -> Unit) { var on by remember { mutableStateOf(emptySet<Int>()) }; var said by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; LaunchedEffect(Unit) { stage.asked() }
    fun send(text: String) { if (said) return; said = true; stage.answered(q, text, guess = 1 / 16.0, stage = 2); onDone() }
    Place(if (stage.depth == 1) "Three sticks, joined end to end. Tap 'every' set that will close." else "Which of these sets will 'close' into a triangle? Tap every one that will.", ground, light = light, pad = { if (on.isEmpty()) Tab("None will") { send("none") } else Go("These will close") { send(on.sorted().joinToString(" ") { "${it + 1}" }) } }) {
        val tall = ((maxHeight.value - 34) / 2 - 14).coerceIn(84f, 158f).toInt()
        Column(Modifier.fillMaxSize().padding(12.dp), Arrangement.spacedBy(10.dp, Alignment.CenterVertically)) { for (r in 0..1) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) { for (c in 0..1) { val i = 2 * r + c; val t = q.sets[i]; val here = i in on
            Press({ on = if (here) on - i else on + i; sounds.note(330.0 + 40 * i, 60, 0.12f) }, Modifier.weight(1f).semantics { contentDescription = "Sticks of ${t.joinToString(", ")}" + if (here) ", you say they close" else "" }, color = if (here) Color(0xFFFFF1C9) else Color(0xFFFBF3E6), shape = RoundedCornerShape(20.dp), border = if (here) Ella.purple else Color(0x33000000), borderWidth = if (here) 3.dp else 1.dp) { SetPicture(t, q.sets.maxOf { it.max() }, tall) } } } } } }
@Composable private fun SetPicture(t: List<Int>, top: Int, tall: Int) { val set = rememberGeo(); Canvas(Modifier.fillMaxWidth().padding(6.dp).then(Modifier.heightOf(tall))) { val u = density; val k = (size.width - 46 * u) / top; for (i in 0..2) { val y = size.height * (0.19f + 0.31f * i); val a = Offset(10 * u, y + 5 * u); val b = Offset(10 * u + t[i] * k, y - 5f * u + 4 * u * i); val e = a + unit(b - a) * (t[i] * k); stick(a, e, Woods.three[i], 12 * u, u); stamp(set, "${t[i]}", e + Offset(19 * u, 0f), u, ground = Color.Transparent, size = 17f) } } }

private enum class Turn { CUT, ASK, PHONE, TOUCH, OVER, NUMBERS, LAST }
@Composable internal fun OverlapWay(stage: Stage) { val rng = stage.rng; val deep = stage.depth >= 2; var turn by remember { mutableStateOf(if (deep) Turn.CUT else Turn.ASK) }; val saw = remember { Make.cut(rng) }; val first = remember { Sets(if (stage.novice >= 0.5) Sets.FIRST else fourOf(rng)) }; val short = remember { first.sets.first { spare(it[0], it[1], it[2]) < 0 } }; val touch = remember { first.sets.first { flat(it[0], it[1], it[2]) } }; val over = remember { first.sets.first { closes(it) } }; val bare = remember { Close(first.sets.last { spare(it[0], it[1], it[2]) < 0 }) }; val last = remember { if (stage.depth >= 2) Make.mend(rng).let { Mend(it.a, it.b, it.c, false) } else Make.close(rng, stage.world, over = rng.nextInt(1, 3)) }
    when (turn) { Turn.CUT -> CutIt(stage, saw) { turn = Turn.TOUCH }; Turn.ASK -> FourSets(stage, first, Hue.floor, true) { turn = Turn.PHONE }; Turn.PHONE -> { val g by rememberRun(0, stage.still, 3600); val s = short.sorted(); val gap = s[2] - s[0] - s[1]; val set = rememberGeo()
            Place(if (g < 0.35f) "Lay the longest down. The other two lie 'on' it, one from each end." else "$gap short. Swing them how you like, the tips 'never' meet.", Hue.floor, light = true, high = pad(1), pad = { Sum(if (g < 0.22f) "${s[0]} + ${s[1]} ? ${s[2]}" else check(short), true); Go("Let me do one", g >= 0.99f) { turn = Turn.TOUCH } }) { Canvas(Modifier.fillMaxSize().testTag("shown").semantics { contentDescription = "Sticks of ${short.joinToString(", ")}. The two short ones leave a gap of $gap." }) { val r = Rect(Offset.Zero, size); val seat = Seat(short.map { it.toDouble() }, r, density, 4.0, 30f); val long = short.map { it * seat.k }; val lies = scattered(r, long, density, kotlin.random.Random(3)); if (g < 0.2f) { val to = seat.lies(); for (i in seat.who) { val l = lies[i].to(to[i], part(g, 0.06f, 0.19f)); val t = part(g, 0.06f, 0.19f); stick(l.a(long[i]), l.b(long[i]), Woods.three[i], mix(14f, if (i == seat.who[0]) 19f else 12f, t) * density, density); if (t < 0.5f) stamp(set, "${short[i]}", if (long[i] < 58 * density) l.b(long[i]) + Offset(24 * density, 0f) else l.mid, density) } } else laying(set, seat, (g - 0.2f) / 0.8f, density, light = true) } } }
        Turn.TOUCH, Turn.OVER -> key(turn) { val t = if (turn == Turn.TOUCH) touch else over; val s = remember { Swing(t) }; val state = remember { Laid() }; val tried = s.liftedL && s.liftedR; val end = if (s.lay.closes) s.joined else tried && s.goal == null
            val say = if (!state.put[s.who[0]]) (if (state.wrong >= 0) "The ${t[state.wrong]} is not the longest. Lay the 'longest' down first." else "Your turn. Lay the 'longest' stick on the dotted line.") else if (!state.both) "Now push the other two along it, one from 'each end'." else if (s.lay.flat) (if (end) "Lift them, and they come apart. They only 'touch': there is no inside." else "They 'just' touch, with nothing to spare. Lift the two tips.") else if (end) "They had '${s.lay.spare.toInt()}' to spare, and that let them rise and meet." else "They run past each other by '${s.lay.spare.toInt()}'. Lift the tips until they meet."
            Place(say, Hue.floor, light = true, high = pad(1), pad = { if (state.both) Sum(check(t), true); Bar { if (state.both && !end) { Tab(if (s.up) "Lay them flat" else "Lift both") { s.lift() } } else if (end) Go(if (turn == Turn.TOUCH && !deep) "One more" else "Now without sticks") { turn = if (turn == Turn.TOUCH && !deep) Turn.OVER else Turn.NUMBERS } } }) { LayBench(s, stage, state) } }
        Turn.NUMBERS -> Bare(stage, bare) { turn = Turn.LAST }
        Turn.LAST -> AskView(stage, last, "Done") { stage.done(Keep.close.copy(example = check(if (deep) listOf(saw.best, saw.a, saw.b) else over) + ", but " + check(touch))) } } }
/** Only the numbers. After the answer the sticks come back to show it. */
@Composable private fun Bare(stage: Stage, q: Close, onDone: () -> Unit) { var said by remember { mutableStateOf<String?>(null) }; val g by rememberRun(said, stage.still, 2400, said != null); val set = rememberGeo(); val sounds = LocalSounds.current; LaunchedEffect(Unit) { stage.asked() }
    fun say(x: String) { said = x; if (x == q.answer) sounds.good() else sounds.thud(); stage.answered(q, x, guess = 0.5, stage = 2) }; val s = said
    Place(if (s == null) "No sticks now. Lay them in your 'head': will these three close?" else told(q, s), Hue.floor, light = true, high = pad(1), pad = { if (s == null) Bar { Tab("They close") { say("yes") }; Tab("They don't") { say("no") } } else { Sum(check(q.t), true); Go("Last one", onClick = onDone) } }) { Canvas(Modifier.fillMaxSize().semantics { contentDescription = "The numbers ${q.t.joinToString(", ")}." }) { val u = density; if (s == null) for (i in 0..2) stamp(set, "${q.t[i]}", Offset(size.width * (0.22f + 0.28f * i), size.height * (0.44f + 0.05f * (i % 2))), u, Hue.chalk, Color(0x33FFFFFF), 46f) else laying(set, Seat(q.t.map { it.toDouble() }, Rect(Offset.Zero, size), u, -4.0, 30f), g, u, light = true) } } }
/** Four sets that tell the wrong rules apart: one short, one flat, one short with two alike, one that closes unevenly. */
internal fun fourOf(rng: kotlin.random.Random): List<List<Int>> { repeat(300) { val a = Make.close(rng, over = -rng.nextInt(1, 4)).t; val b = Make.close(rng, over = 0).t; val e = rng.nextInt(3, 7); val c = listOf(e, e, 2 * e + rng.nextInt(1, 4)); val d = Make.close(rng, over = rng.nextInt(1, 4)).t; val q = Sets(listOf(a, b, c, d)); if (a.toSet().size == 3 && b.toSet().size == 3 && d.toSet().size == 3 && (a + b + d).all { it <= 14 } && q.bugAnswers.values.none { it == q.answer }) return q.sets.shuffled(rng) }; return Sets.FIRST }
