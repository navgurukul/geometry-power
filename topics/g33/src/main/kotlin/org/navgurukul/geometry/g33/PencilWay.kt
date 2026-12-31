package org.navgurukul.geometry.g33

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.math.min

/** Rub a pencil, and the flag on it sweeps a solid. */
@Composable internal fun PencilWay(stage: Stage) { var part by remember { mutableIntStateOf(0) }; val made = remember { mutableStateListOf<String>() }; fun on() { part++; stage.asked() }
    when (stage.depth) { 1 -> when (part) { 0 -> Bet(stage, Flag.rect(3.0, 5.0), Task.What.WIDE, "The flag is 3 cm wide. Pull the tape: how wide a solid will it 'sweep'?") { on() }; else -> Hollow(stage) { stage.done(Keep.pencil(1)) } }
        2 -> when (part) { 0 -> Bet(stage, Flag.rect(3.0, 5.0, 1.0), Task.What.HOLE, "This flag stands '1 cm' off. Pull the tape: how wide will the 'hole' be?") { on() }; else -> WhichSide(stage) { stage.done(Keep.pencil(2)) } }
        else -> { val pots = remember { listOf(listOf(P(2, 0), P(4, 6)), listOf(P(3, 0), P(1, 3), P(3, 6))) }; if (part == 0) DrawPot(stage, remember { Flag.pot(pots[0]) }, 0) { on() } else DrawPot(stage, remember { Flag.pot(pots[1]) }, 1) { stage.done(Keep.pencil(3)) } } } }

/** Bet a width on the tape, then rub. */
@Composable private fun Bet(stage: Stage, flag: Flag, what: Task.What, ask: String, onDone: () -> Unit) { val light = Light.DESK; val p = remember { Pencil(flag, stage.still) }; var tape by remember { mutableIntStateOf(flag.wide.toInt()) }; var moved by remember { mutableStateOf(false) }; var bet by remember { mutableStateOf<Int?>(null) }; val sounds = LocalSounds.current; val q = remember { Make.spin(flag, what) }; val truth = q.answer.toInt(); val told = bet != null && p.whole && !p.moving
    LaunchedEffect(told) { if (told) { if (bet == truth) sounds.good() else sounds.thud() } }; LaunchedEffect(p.whole) { if (p.whole && what == Task.What.HOLE) p.fromTop(true) }
    val say = when { bet == null -> ask; !p.whole -> if (p.swept == 0.0) "Now 'rub' the pencil, left and right." else "Keep rubbing, once all the way round."; !told -> "Round it goes."
        what == Task.What.HOLE -> (if (bet == truth) "'$truth cm'. " else "The hole is '$truth cm', not $bet. ") + "1 cm stays empty on 'each' side of the pencil."
        else -> (if (bet == truth) "'$truth cm'. " else "It is '$truth cm', not $bet. ") + "The flag passes on 'both' sides of the pencil." }
    Place(say, light, high = 74, pad = { if (bet == null) Go("That wide", light, enabled = moved) { bet = tape; stage.answered(q, "$tape", look = Look.PLAIN, stage = 1) } else if (!p.whole) Pick("Rub it for me", light) { p.twirl() } else if (told) Go("Go on", light) { onDone() } }) {
        PencilDesk(p, tape, if (bet == null) ({ n -> tape = n; moved = true }) else null, rubs = bet != null, sizes = true) { l, v -> if (told) across(this, l, v, if (what == Task.What.HOLE) flag.hole else flag.across, flag, light) } } }
/** An arrow line all the way across what was swept, or across its hole. */
internal fun across(d: androidx.compose.ui.graphics.drawscope.DrawScope, l: DeskLay, v: org.navgurukul.geometry.kit.geo.Scene3, wide: Double, flag: Flag, light: Light) = with(d) { val px = l.px; val top = V3(0.0, 0.0, flag.tall); val a = v.at(top - v.right * (wide / 2)); val b = v.at(top + v.right * (wide / 2)); drawLine(Color.White, a, b, 7 * px, StrokeCap.Round); drawLine(light.hot, a, b, 3.6f * px, StrokeCap.Round); for (o in listOf(a, b)) drawLine(light.hot, o - Offset(0f, 9 * px), o + Offset(0f, 9 * px), 3.6f * px, StrokeCap.Round) }

/** A flag held off the pencil: a full can, or one with a hole? */
@Composable private fun Hollow(stage: Stage, onDone: () -> Unit) { val light = Light.DESK; val flag = remember { Flag.rect(3.0, 5.0, 1.0) }; val p = remember { Pencil(flag, stage.still) }; var bet by remember { mutableStateOf<Boolean?>(null) }; val sounds = LocalSounds.current; val q = remember { Make.spin(flag, Task.What.WHICH) }; var looked by remember { mutableStateOf(false) }; val told = p.whole && !p.moving && looked
    val say = when { bet == null -> "Threads hold this flag off the pencil. Will it sweep a 'full' can?"; !p.whole -> if (p.swept == 0.0) "Now 'rub' the pencil, left and right." else "Keep rubbing, once all the way round."; !looked -> "Hard to see from the side. Look from the 'top'."; !told -> "Up we go."; else -> (if (bet == true) "A 'hole', yes. " else "There is a 'hole'. ") + "No paper ever passes beside the pencil." }
    Place(say, light, high = 74, pad = { if (bet == null) Reach { Pick("A full can", light) { bet = false; stage.answered(q, "a full can", guess = 0.5, look = Look.PLAIN, stage = 1) }; Pick("One with a hole", light) { bet = true; stage.answered(q, "a can with a hole", guess = 0.5, look = Look.PLAIN, stage = 1) } } else if (!p.whole) Pick("Rub it for me", light) { p.twirl() } else if (!looked) Go("Look from the top", light) { looked = true; p.fromTop(true); if (bet == true) sounds.good() else sounds.thud() } else if (told) Go("Keep it", light) { onDone() } }) {
        PencilDesk(p, rubs = bet != null) } }

/** A paper triangle 3 by 4: which side belongs on the pencil? */
@Composable private fun WhichSide(stage: Stage, onDone: () -> Unit) { val light = Light.DESK; val flags = remember { listOf(Flag.tri(4.0, 3.0), Flag.tri(3.0, 4.0), Flag(listOf(P(0, 0), P(2.4, 1.8), P(0, 5)))) }; val names = listOf("3 cm", "4 cm", "5 cm"); var side by remember { mutableStateOf<Int?>(null) }; val p = remember(side) { side?.let { Pencil(flags[it], stage.still) } }; val sounds = LocalSounds.current; var tries by remember { mutableIntStateOf(0) }; val done = p != null && p.whole && !p.moving; val set = rememberGeo(); val path = remember { Path() }
    LaunchedEffect(done) { if (done) { if (side == 0) sounds.good() else sounds.thud() } }
    fun stick(i: Int) { side = i; tries++; if (tries == 1) stage.answered(Plain(Make.SPIN, 0.35, names[0]), names[i], guess = 1 / 3.0, look = Look.PLAIN, stage = 2) }
    val say = when { p == null -> "Make a cone '8 cm' wide. Tap the side to stick to the pencil."; !p.whole -> "The ${names[side!!]} side is on. Now 'rub'."; !done -> "Round it goes."; side == 0 -> "'8 cm' wide: the 4 cm side points out, on both sides."; side == 1 -> "'6 cm' wide. Only 3 cm point out now."; else -> "Two cones, tips apart, and only '4.8 cm' wide." }
    Place(say, light, high = 74, pad = { if (p != null) { if (!p.whole) Pick("Rub it for me", light) { p.twirl() } else if (done) { if (side == 0) Go("Keep it", light) { onDone() } else Pick("Another side", light) { side = null } } } }) {
        if (p != null) PencilDesk(p, sizes = false) { l, v -> if (done) { val f = p.flag; val z = f.ps.maxBy { it.x }.y; val a = v.at(V3(-f.across / 2, 0.0, z)); val b = v.at(V3(f.across / 2, 0.0, z)); val px = l.px; drawLine(Color.White, a, b, 7 * px, StrokeCap.Round); drawLine(light.hot, a, b, 3.6f * px, StrokeCap.Round); geo(set, "${num(f.across)} cm", Offset(size.width / 2, l.c.y + l.k * (f.tall / 2 + 1.9).toFloat()), display(21.sp, light.ink)) } }
        else { val px = dp(1.dp); val s = constraints.box(); val k = min(s.width * 0.62f / 4, s.height * 0.5f / 3); val o = Offset(s.width / 2 - 2 * k, s.height * 0.72f); val a = o; val b = o + Offset(4 * k, 0f); val c = o - Offset(0f, 3 * k); val mids = listOf((a + c) / 2f to "3 cm", (a + b) / 2f to "4 cm", (b + c) / 2f to "5 cm")
            Canvas(Modifier.fillMaxSize().testTag("triangle").semantics { contentDescription = "A paper triangle with sides of 3, 4 and 5 centimetres and one square corner." }.fingerFor(Unit, onDown = { true }, onUp = { at, tapped -> if (tapped) { val ends = listOf(a to c, a to b, b to c); fun far(e: Pair<Offset, Offset>): Float { val d = e.second - e.first; val t = (((at - e.first).x * d.x + (at - e.first).y * d.y) / d.getDistanceSquared()).coerceIn(0f, 1f); return (at - e.first - d * t).getDistance() }; val i = ends.indices.minBy { far(ends[it]) }; if (far(ends[i]) < 44 * px) stick(i) } })) {
                path.shape(listOf(a, b, c).map { it + Offset(3 * px, 6 * px) }); drawPath(path, Color(0x2A35090F)); path.shape(listOf(a, b, c)); drawPath(path, Color(0xFFFFFBF0)); for (i in 1..3) { drawLine(Color(0x553D7FD6), a + Offset(i * k, 0f), a + Offset(i * k, -3 * k * (4 - i) / 4f), px) }; for (i in 1..2) drawLine(Color(0x553D7FD6), a - Offset(0f, i * k), a + Offset(4 * k * (3 - i) / 3f, -i * k), px); drawPath(path, light.ink, style = Stroke(3 * px, join = StrokeJoin.Round)); val q = 15 * px; drawLine(light.ink, a + Offset(q, 0f), a + Offset(q, -q), 2 * px); drawLine(light.ink, a + Offset(0f, -q), a + Offset(q, -q), 2 * px)
                val outs = listOf(Offset(-34 * px, 0f), Offset(0f, 26 * px), Offset(26 * px, -20 * px)); for ((i, m) in mids.withIndex()) { val at = m.first + outs[i]; drawRoundRect(Color.White, at - Offset(30 * px, 16 * px), Size(60 * px, 32 * px), androidx.compose.ui.geometry.CornerRadius(14 * px)); geo(set, m.second, at, display(18.sp, light.ink)) }
                val y = s.height * 0.12f; drawRect(Color(0xFFFFC72E), Offset(s.width * 0.22f, y - 6 * px), Size(s.width * 0.5f, 12 * px)); drawRect(Color(0xFFFFDD75), Offset(s.width * 0.22f, y - 2 * px), Size(s.width * 0.5f, 4 * px)); path.rewind(); path.moveTo(s.width * 0.72f, y - 6 * px); path.lineTo(s.width * 0.79f, y); path.lineTo(s.width * 0.72f, y + 6 * px); path.close(); drawPath(path, Color(0xFFF2D2A2)); drawCircle(light.ink, 2 * px, Offset(s.width * 0.785f, y)) }
            for ((i, m) in mids.withIndex()) Spot("Stick the ${m.second} side to the pencil", m.first + listOf(Offset(-34 * px, 0f), Offset(0f, 26 * px), Offset(26 * px, -20 * px))[i], 52.dp) { stick(i) } } } }

/** The paper on which a flag is drawn beside the pencil, one square to a centimetre. */
internal class Sheet33(val r: Rect, val px: Float) { val k = min((r.width - 70 * px) / 8f, (r.height - 34 * px) / 7f); val o = Offset(r.left + (r.width - 7 * k) / 2 + 6 * px, r.center.y + 3 * k - 7 * px); fun at(p: P) = o + Offset((p.x * k).toFloat(), (-p.y * k).toFloat()); fun back(q: Offset) = P(((q.x - o.x) / k).toDouble().coerceIn(0.0, 8.2), ((o.y - q.y) / k).toDouble().coerceIn(-0.3, 6.6)) }
/** What was drawn for a pot, with a word on it. */
internal class PotTry(val line: List<P>, val fit: PotFit) { val flag = Flag.pot(line) }
/** Cleans what a finger drew into an outline that starts and ends at the pencil: bottom to top. Null when it does not reach from foot to rim. */
internal fun potLine(strokes: List<List<P>>, tall: Double): List<P>? { val all = strokes.filter { it.isNotEmpty() }; if (all.isEmpty()) return null; val left = all.toMutableList(); left.indices.minBy { left[it].minOf { p -> p.y } }.let { i -> val f = left.removeAt(i); left.add(0, if (f.first().y <= f.last().y) f else f.reversed()) }; val out = ArrayList(left.removeAt(0)); while (left.isNotEmpty()) { val e = out.last(); val n = left.minBy { minOf(it.first() far e, it.last() far e) }; left.remove(n); out += if ((n.first() far e) <= (n.last() far e)) n else n.reversed() }
    // The outline as heights: how far out it reaches at each.
    if (out.maxOf { it.y } < tall * 0.8 || out.minOf { it.y } > tall * 0.2) return null
    val hs = List(25) { tall * it / 24 }; val rs = hs.map { h -> reachAt(out, h.coerceIn(out.minOf { it.y } + 1e-6, out.maxOf { it.y } - 1e-6)) }; if (rs.count { it != null && it > 0.25 } < 18) return null
    return hs.indices.map { P(maxOf(rs[it] ?: 0.0, 0.05), hs[it]) } }
@Composable internal fun rememberPot(flag: Flag) = remember(flag) { Lathe(flag.ps) }

/** A pot stands there: draw the flag that would sweep it. */
@Composable internal fun DrawPot(stage: Stage, pot: Flag, nth: Int, ask: Boolean = false, onAnswer: ((PotTry) -> Unit)? = null, onDone: () -> Unit) { val light = Light.DESK; val strokes = remember { mutableStateListOf<List<P>>() }; val dots = remember { mutableStateListOf<P>() }; val now = remember { ArrayList<P>() }; var tick by remember { mutableIntStateOf(0) }; var mine by remember { mutableStateOf<PotTry?>(null) }; var tries by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current; val set = rememberGeo(); val path = remember { Path() }; val real = rememberPot(pot); val p = remember(mine) { mine?.let { Pencil(it.flag, stage.still).also { q -> q.twirl() } } }; val run = rememberFrames(on = p != null && p.moving) { p?.pass(it) }
    val slack = remember { stage.slack(Sense.LENGTH, 4.0).coerceIn(0.40, 0.56) }; val line = potLine(if (dots.size > 1) listOf(dots.toList()) else strokes.toList(), pot.tall); val told = p != null && p.whole && !p.moving; val good = mine?.fit?.good(slack) == true
    fun spin() { val l = line ?: return; val t = PotTry(l, PotFit(pot, l)); mine = t; tries++; val ok = t.fit.good(slack); if (tries == 1) { val q = Make.spin(pot, Task.What.DRAW); stage.answered(q, if (ok) q.answer else if (t.fit.doubled) "the whole outline" else "another outline", ok, look = Look.PLAIN, stage = 3) }; onAnswer?.invoke(t) }
    fun off(): String { val f = mine!!.line; val top = (reachAt(f, pot.tall * 0.95) ?: 0.0) - (reachAt(pot.ps, pot.tall * 0.95) ?: 0.0); val low = (reachAt(f, pot.tall * 0.05) ?: 0.0) - (reachAt(pot.ps, pot.tall * 0.05) ?: 0.0); val mid = (reachAt(f, pot.tall * 0.5) ?: 0.0) - (reachAt(pot.ps, pot.tall * 0.5) ?: 0.0); val (d, where) = listOf(top to "at the rim", low to "at the foot", mid to "in the middle").maxBy { abs(it.first) }; return "Yours is too '${if (d > 0) "wide" else "narrow"}' $where. Each centimetre out counts 'twice'." }
    LaunchedEffect(told) { if (told) { if (good) sounds.good() else sounds.thud() } }
    val say = if (mine == null) { if (strokes.isEmpty() && dots.isEmpty()) (if (nth == 0) "Draw the 'flag' that sweeps this pot when the pencil spins." else "This one has a 'waist'. Draw its flag.") else if (line == null) "Go on from the foot, 0 up, to the rim, ${num(pot.tall)} up." else "Now spin it, and see your pot." } else if (!told) "Round it goes." else if (good) "Your flag is 'half' the outline. Spinning brings the other half." else if (mine!!.fit.doubled) "'Twice' too wide: you drew the whole pot. Spinning brings the other half." else off()
    Place(say, light, high = 74, pad = { if (mine == null) Reach { if (strokes.isNotEmpty() || dots.isNotEmpty()) Pick("Rub out", light) { strokes.clear(); dots.clear() }; Go("Spin it", light, enabled = line != null) { spin() } } else if (told) { if (good || ask) Go(if (nth == 1 && !ask) "Keep it" else "Go on", light) { onDone() } else Pick("Draw again", light) { mine = null; strokes.clear(); dots.clear() } } }) {
        val s = constraints.box(); val px = dp(1.dp); val sheet = remember(s, px) { Sheet33(Rect(12 * px, s.height * 0.43f, s.width - 12 * px, s.height - 2 * px), px) }; val up = s.height * 0.41f
        Canvas(Modifier.fillMaxSize().testTag("flag").semantics { contentDescription = "A pot ${num(pot.tall)} centimetres tall, ${pot.ps.filter { it.x > 0 }.joinToString { "${num(it.x * 2)} wide at ${num(it.y)} up" }}. Below it is squared paper with the pencil on its left edge." }.fingerFor(mine == null, onDown = { at -> val ok = mine == null && at.y > sheet.r.top - 6 * px; if (ok) { now.clear(); now += sheet.back(at); tick++ }; ok }, onMove = { at, _ -> now += sheet.back(at); tick++ },
            onUp = { at, tapped -> if (tapped) { val q = sheet.back(at); strokes.clear(); dots += P(Math.round(q.x).toDouble(), Math.round(q.y).toDouble().coerceIn(0.0, 6.0)) } else if (now.size > 2) { dots.clear(); strokes += now.toList() }; now.clear(); tick++ })) {
            tick; run.value; paper(sheet.r, px, Color(0xFFFFFDF4)); for (i in 0..7) drawLine(Color(0x553D7FD6), sheet.at(P(i, 0)), sheet.at(P(i, 6)), (if (i % 5 == 0) 1.6f else 1f) * px); for (i in 0..6) drawLine(Color(0x553D7FD6), sheet.at(P(0, i)), sheet.at(P(7, i)), px)
            for (i in 1..7) geo(set, "$i", sheet.at(P(i, 0)) + Offset(0f, 14 * px), sans(13.sp, light.ink)); val a = sheet.at(P(0.0, -0.35)); val b = sheet.at(P(0.0, 6.35)); drawRect(Color(0xFFFFC72E), Offset(a.x - 13 * px, b.y), Size(13 * px, a.y - b.y)); drawRect(Color(0xFFDE9A12), Offset(a.x - 4 * px, b.y), Size(4 * px, a.y - b.y)); drawLine(light.ink, a, b, 1.6f * px)
            val ink = light.hot; for (l in strokes) stroke(path, l.map(sheet::at), ink, 4 * px); if (now.size > 1) stroke(path, now.map(sheet::at), ink, 4 * px); if (dots.size > 1) stroke(path, dots.map(sheet::at), ink, 4 * px); for (d in dots) drawCircle(ink, 6 * px, sheet.at(d))
            val l = mine?.line ?: line; if (l != null) { path.shape((listOf(P(0.0, 0.0)) + l + P(0.0, pot.tall)).map(sheet::at)); drawPath(path, ink.copy(alpha = 0.14f)) }
            if (told && !good) stroke(path, pot.ps.map(sheet::at), light.ink, 2.4f * px, closed = true, dashed = true)
            // The pot, and beside it the one just swept.
            val other = p?.flag?.across ?: 0.0; val k = min(up * 0.76f / (pot.tall + 1).toFloat(), s.width * (if (p == null) 0.42f / 8.6f else 0.92f / (pot.across + other + 1).toFloat())); fun view(x: Float, of: Double) = sight(0.0, 14.0, V3(0.0, 0.0, of / 2), Offset(x, up * 0.50f), k)
            val xs = if (mine == null) listOf(s.width / 2) else run { val all = (pot.across + other + 1).toFloat() * k; val x0 = (s.width - all) / 2; listOf(x0 + (pot.across / 2).toFloat() * k, x0 + all - (other / 2).toFloat() * k) }; val v = view(xs[0], pot.tall); real.draw(this, v, Color(0xFFE4572E), light.ink, 1f, 2.4f)
            fun wide(y: Double, r: Double, below: Boolean) { val c = v.at(V3(0.0, 0.0, y)); val yy = c.y + (if (below) 25 else -23) * px; drawLine(light.ink, Offset(c.x - (r * k).toFloat(), yy - (if (below) 7 else -7) * px), Offset(c.x + (r * k).toFloat(), yy - (if (below) 7 else -7) * px), 1.8f * px, StrokeCap.Round); geo(set, "${num(2 * r)} cm", Offset(c.x, yy + (if (below) 6 else -4) * px), display(16.sp, light.ink)) }
            val line2 = pot.ps.filter { it.x > 0 }.sortedBy { it.y }; if (mine == null) { wide(0.0, line2.first().x, true); wide(pot.tall, line2.last().x, false); val inner = line2.drop(1).dropLast(1).distinctBy { it.y }; for (q in inner) { val c = v.at(V3(-q.x, 0.0, q.y)); geo(set, "${num(2 * q.x)} cm", Offset(s.width / 2 - 5.2f * k, c.y), display(16.sp, light.ink)); drawLine(light.ink, Offset(s.width / 2 - 5.2f * k + 25 * px, c.y), c - Offset(3 * px, 0f), 1.4f * px, pathEffect = dash(px)) }; geo(set, "${num(pot.tall)} cm tall", Offset(s.width / 2 + 6.1f * k, v.at(V3(0.0, 0.0, pot.tall / 2)).y), display(16.sp, light.ink)) }
            if (p != null) spinning(p, view(xs[1], pot.tall), path, px, set, sizes = false) }
        if (mine == null) for (x in 0..7) for (y in 0..6) QuietSpot("$x out, $y up", sheet.at(P(x, y)), 24.dp) { strokes.clear(); dots += P(x, y) } } }
