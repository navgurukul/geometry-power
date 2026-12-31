package org.navgurukul.geometry.g12

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Fact
import org.navgurukul.geometry.core.geo.Figure
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.MathKeys
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.sans
import kotlin.math.min
import kotlin.math.sin

// One question at a time. After an answer the figure itself shows what that answer would mean.

private val KEYS = listOf("1 2 3 4 5", "6 7 8 9 0 del")
/** Type a whole number of [unit]. */
@Composable internal fun ColumnScope.Number(typed: String, unit: String, onType: (String) -> Unit, extra: @Composable () -> Unit = {}, onDone: (Int) -> Unit) { val n = typed.toIntOrNull() ?: 0
    Bar { Box(Modifier.heightIn(min = 52.dp).widthIn(min = 78.dp).background(Color.White, RoundedCornerShape(16.dp)).border(2.dp, Ella.purple, RoundedCornerShape(16.dp)).semantics { contentDescription = if (typed.isEmpty()) "Nothing written yet" else "You wrote $typed$unit" }, Alignment.Center) { Geo("${typed.ifEmpty { "  " }}$unit", Modifier.padding(horizontal = 14.dp, vertical = 8.dp), display(24.sp, Hue.ink)) }
        Go("Done", n > 0, tight = true) { onDone(n) }; extra() }
    MathKeys(typed, { onType(it.filter(Char::isDigit).trimStart('0').take(4)) }, keys = KEYS, max = 4) }

/** A bare figure as it was laid for this learner: its corners, and the movement of the page that put them there. */
internal class Laid(val ps: List<P>, val move: (P) -> P)
internal fun Stage.lay(ps: List<P>): Laid { val move = pose().posing(ps, rng); return Laid(ps.map(move), move) }

@Composable
internal fun AskView(stage: Stage, q: Q, onDone: () -> Unit) { if (q is Sew) { SewOnce(stage, q, onDone); return }
    var typed by remember { mutableStateOf("") }; var given by remember { mutableStateOf<String?>(null) }; var hints by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current; var picks by remember { mutableStateOf(listOf<P>()) }
    val laid = remember { when (q) { is Other -> stage.lay(para(7.4, 5.0, q.a.toDouble())); is Halves -> stage.lay(q.shape()); is Part -> stage.lay(q.ps); is Must -> stage.lay(para(9.0, 6.4, 64.0)); else -> null } }; val broken = remember { if (q is Must && !q.sure) Tray.breaker(q.facts, stage.rng) else null }; LaunchedEffect(Unit) { stage.asked() }
    fun answer(text: String) { if (given != null) return; given = text; if (text == q.answer) sounds.good() else sounds.thud(); stage.answered(q, text, hints = hints, guess = if (q.choices.isEmpty()) 0.0 else 1.0 / q.choices.size, look = if (laid != null && (q !is Must || q.drawn)) Look.of(laid.ps, marked = if (q is Must) 0.5 else 1.0) else null, stage = q.stage, turned = 0.0) }
    val said = given; val unit = if (q is Lean || q is Other || q is Part) "°" else if (q is Half) " m" else ""; val words = q is Must && !q.drawn
    val say = if (said != null) told(q, said) else if (words) "No picture now: must ABCD be a 'parallelogram'?" else q.say(stage.depth)
    Floor(say, if (q is Half) Earth.grass else Hue.wall, more = if (said == null && hints > 0) q.hints[hints - 1] else "", pad = {
        val nudge = @Composable { if (hints < min(3, q.hints.size)) Pick(if (hints == 0) "Hint" else "More", tight = true, says = "Give me a hint") { hints++ } }
        when { said != null -> { signs(q).takeIf { it.isNotEmpty() }?.let { Bar { for (s in it) Slip(s) } }; Go("Go on", onClick = onDone) }
            q is Fourth -> Bar { Go("Done", picks.isNotEmpty()) { answer(Fourth.write(picks)) }; nudge() }
            q.choices.isNotEmpty() -> Bar { for ((id, t) in q.choices) Pick(t, tight = true, wide = 84.dp) { answer(id) }; nudge() }
            else -> Number(typed, unit, { typed = it }, { if (q is Halves || q is Half) Pick("Can't tell", tight = true) { answer(CANT) }; nudge() }) { answer("$it") } } }) {
        val k by rememberRun(said, stage.still, 1900); val set = rememberGeo()
        if (words && said == null) Column(Modifier.align(Alignment.Center).padding(horizontal = 24.dp).background(Color(0xFFFFFDF7), RoundedCornerShape(12.dp)).padding(22.dp), Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally) { Geo(if ((q as Must).facts.any { 'M' in it.sign }) "Four straight sides, and diagonals that cross at 'M'" else "Four straight sides", style = sans(18.sp, Hue.ink, FontWeight.Medium, TextAlign.Center), glow = Hue.word); for (f in q.facts.sorted()) Geo(f.sign, style = display(28.sp, Hue.two)) }
        else if (q is Fourth) DotCloth(q, picks, said != null, k, set) { s -> if (said == null) { picks = if (s in picks) picks - s else if (q.all) (if (picks.size < 5) picks + s else picks) else listOf(s); sounds.pop() } }
        else { val dp = LocalDensity.current.density; Backdrop(constraints.maxWidth, constraints.maxHeight) { ground(q, dp) }; Canvas(Modifier.fillMaxSize().testTag("ask").semantics { contentDescription = if (said == null) picture(q) else "" }) { val u = density; show(q, laid, broken, said, if (said == null) 0f else k, u, set) } } } }

/** What the figure teaches, in signs. */
private fun signs(q: Q): List<String> = when (q) { is Lean -> listOf(if (q.wide) "90° + ${q.x}° = ${q.broad}°" else "90° − ${q.x}° = ${q.narrow}°"); is Other -> listOf(if (q.next) "${q.a}° + ${180 - q.a}° = 180°" else "∠A = ∠C"); is Halves -> if (q.ask == "BD") listOf("AM = MC", "BM = MD") else listOf("AM = MC"); is Part -> if (q.find) listOf("∠ACB = ∠CAD") else listOf("${q.p}° + ${q.r}° = ${q.p + q.r}°"); is Must -> q.facts.sorted().map { it.sign }
    is Half -> if (q.ask == Half.Ask.UNEVEN) emptyList() else listOf("MN = ½AB", "${q.m} = ½ × ${q.b}"); else -> emptyList() }

/** What the picture shows, for someone who cannot see it. */
private fun picture(q: Q): String = when (q) { is Lean -> "Two arms lean ${q.x} degrees to the right from an upright line. The corner asked for is at the ${if (q.wide) "right" else "left"} end of the base."; is Other -> "A parallelogram ABCD with corner A ${q.a} degrees. Corner ${q.ask} is unknown."; is Halves -> "A parallelogram ABCD with both diagonals. They cross at M, and AM is ${q.p}."; is Part -> "A parallelogram ABCD with the diagonal AC."; is Must -> "Four sides ABCD, marked with: " + q.facts.sorted().joinToString(" and ") { it.words } + "."
    is Half -> "A map. A and B lie on two sides of a ${q.gone}, and C sees both. M and N are pegs on CA and CB."; else -> "" }

/** What someone's answer would mean in the scene. Two sentences at most. */
internal fun told(q: Q, given: String): String { val n = given.toIntOrNull(); val right = given == q.answer; return when (q) {
    is Lean -> when { right && q.wide -> "Yes. This arm leaned 'away', so its corner opened by ${q.x}°."; right -> "Yes. The arm leaned 'over' this corner, so it lost ${q.x}°."; n == 90 -> "At 90° the arm would still stand 'straight up'. But it leans."; q.wide && n == q.narrow -> "${q.narrow}° is the corner at the 'other' end. This one opened up."; n != null && n >= 180 -> "180° is already a 'straight line'. This corner is ${q.answer}°."; else -> "The red line shows $n°. The arm really stands at '${q.answer}°'." }
    is Other -> when { right && q.next -> "Yes. What one corner has, the next one lacks: together '180°'."; right -> "Yes. Half a turn lays corner A on corner C."; q.next && n == q.a -> "${q.a}° belongs 'opposite', at C. Next-door corners make 180°."; n != null && n >= 180 -> "180° is already a 'straight line'. This corner is ${q.answer}°."; else -> "With $n° the red side would not be 'parallel' to its partner." }
    is Halves -> when { q.ask == "BD" && right -> "Right, nobody can. BD may be long or short while AM stays '${q.p}'."; q.ask == "BD" -> "It 'could' be $n, but look: BD grows and shrinks while AM stays ${q.p}."; right -> "Yes. Half a turn lays AM on MC, so M is the 'middle' of AC."; given == CANT -> "Half a turn about M lays AM on MC. So M cuts AC 'in half', always."; else -> if (q.ask == "MC") "Half a turn lays AM on MC, so MC is '${q.p}' too." else "Half a turn lays AM on MC. Both are ${q.p}, so AC is '${q.answer}'." }
    is Part -> if (q.find) (when { right -> "Yes. Half a turn lays the part beside AD on this corner."; n == (q.p + q.r) / 2 -> "$n° would cut corner C 'in half'. That needs equal sides."; else -> "Half a turn lays the part beside AD on this corner, so it is '${q.r}°'." }) else (when { right -> "Yes. It leans to the long side: more room beside the 'short' one."; given == "same" -> "The red line cuts the corner in half, and it 'misses' C."; else -> "It lies close to the 'long' side, so there is more room beside ${q.answer}." })
    is Must -> if (q.sure) (if (right) "Yes. These leave 'no choice': half a turn lands it on itself." else "With ${if (q.facts.size > 1) "both" else "this"} true, half a turn 'always' lands it on itself.") else (if (right) "Yes. Here ${if (q.facts.size > 1) "both promises hold" else "the promise holds"}, and it is 'no' parallelogram." else "Look: ${if (q.facts.size > 1) "both promises still hold" else "the promise still holds"}, and it is 'no' parallelogram.")
    is Fourth -> if (q.all) (if (right) "Yes, 'three' places. Any two beads can be the opposite pair." else if (given.split(" ").all { it in q.answer.split(" ") }) "${if (" " in given) "Two" else "One"} of 'three' places. Any two beads can be the opposite pair." else "The red ${if (given.split(" ").count { it !in q.answer.split(" ") } == 1) "one does" else "ones do"} not fit. Spin each bead over the others' 'middle'.") else if (right) "Yes. From A to D is the same step as from B to 'C'." else "That is no parallelogram. From A, take the same step as from B to 'C'."
    is Half -> when (q.ask) { Half.Ask.UNEVEN -> if (right) "Right: slide N, and the tape changes. Only the 'middle' makes us sure." else "N slides, and the tape changes. We are sure only at the 'middle'."; Half.Ask.MOVED -> if (right) "Yes. A and B never moved, so half of AB is still '${q.m} m'." else "A and B 'never moved', so the tape is still half of AB: ${q.m} m."
        else -> if (right) "Yes. Two tapes reach 'exactly' from A to B." else if (given == CANT) "We can: two such tapes 'always' reach exactly from A to B." else if (q.ask == Half.Ask.TAPE) "Two tapes must reach from A to B. Two of $n m make ${2 * n!!} m, not ${q.b} m." else "Two tapes of ${q.m} m reach from A to B. That is '${q.b} m', not $n m." }
    else -> "" } }

// ---- Pictures ----

/** Letters outside the corners of a figure. */
internal fun DrawScope.letter(set: GeoSetter, plot: Plot, ps: List<P>, u: Float, names: String = "ABCD", size: Float = 16f, out: Float = 19f) { val c = plot.at(centroid(ps)); ps.forEachIndexed { i, p -> val o = plot.at(p); val a = plot.at(ps[(i + ps.size - 1) % ps.size]) - o; val b = plot.at(ps[(i + 1) % ps.size]) - o; val m = a / a.getDistance() + b / b.getDistance(); val l = m.getDistance(); val d = if (l < 0.05f) (o - c) / (o - c).getDistance() else -m / l; stamp(set, names.substring(i, i + 1), o + d * (out * u), u, size = size) } }
/** How far one may go from [o] in the direction [d] before coming within [pad] pixels of the edge. */
internal fun DrawScope.room(o: Offset, d: Offset, pad: Float): Float { val x = if (d.x > 1e-4f) (size.width - pad - o.x) / d.x else if (d.x < -1e-4f) (pad - o.x) / d.x else Float.MAX_VALUE; val y = if (d.y > 1e-4f) (size.height - pad - o.y) / d.y else if (d.y < -1e-4f) (pad - o.y) / d.y else Float.MAX_VALUE; return minOf(x, y).coerceAtLeast(24f) }
/** A corner filled with [color], and its size. */
internal fun DrawScope.sized(set: GeoSetter, s: List<Offset>, text: String?, color: Color, u: Float, r: Float = 30f, alpha: Float = 1f, size: Float = 16f) { val (from, by) = opening(s); val arm = min((s[0] - s[1]).getDistance(), (s[2] - s[1]).getDistance()); val rr = min(r * u * (1 + 0.6f * (1 - by / 60).coerceIn(0.0, 1.0).toFloat()), arm * 0.7f); wedge(s[1], from, by, rr, color, u, 0.6f * alpha); if (text != null) stamp(set, text, s[1] + ray(from + by / 2) * maxOf(rr + 13 * u, min(74 * u, (17 * u / sin(rad(by / 2)).toFloat()))), u, color, size, alpha) }
/** Where [sized] writes its number. */
internal fun numberAt(s: List<Offset>, u: Float): Offset { val (from, by) = opening(s); val arm = min((s[0] - s[1]).getDistance(), (s[2] - s[1]).getDistance()); val rr = min(30 * u * (1 + 0.6f * (1 - by / 60).coerceIn(0.0, 1.0).toFloat()), arm * 0.7f); return s[1] + ray(from + by / 2) * maxOf(rr + 13 * u, min(74 * u, (17 * u / sin(rad(by / 2)).toFloat()))) }
internal fun DrawScope.thread(a: Offset, b: Offset, u: Float, color: Color, width: Float = 3.4f, alpha: Float = 1f) { drawLine(Color.White.copy(alpha = 0.9f * alpha), a, b, (width + 2.8f) * u, StrokeCap.Round); drawLine(color.copy(alpha = alpha), a, b, width * u, StrokeCap.Round) }
internal fun DrawScope.board(ps: List<Offset>, u: Float, fill: Color = Hue.sea.copy(alpha = 0.15f)) { shape(ps, fill); frame(ps, u, 8f) }

/** The stall, the map or the sheet of paper, on which nothing moves. */
private fun DrawScope.ground(q: Q, u: Float) = when (q) { is Half -> { meadow(u); rise(q.map(size, u), Hill(P(50.0, 2.0), 33.0, 20.0), u, q.marsh) }; is Lean -> { val plot = rigPlot(size.width, size.height, u); stall(u, plot.at(P(0.0, -Spill.FLOOR)).y); base(plot, 12.0, q.load, u) }; else -> sheet(u) }
private fun DrawScope.show(q: Q, laid: Laid?, broken: List<P>?, said: String?, k: Float, u: Float, set: GeoSetter) { val done = said != null; val n = said?.toIntOrNull(); val right = said == q.answer; val whole = Rect(0f, 0f, size.width, size.height)
    fun fit(ps: List<P>): Plot { return plotIn(whole, ps, 46 * u, 40 * u) }
    when (q) {
        is Lean -> { val plot = rigPlot(size.width, size.height, u); val c = plot.scale; val pins = RIG.at(q.x.toDouble())!!; val (a, b, cc, d) = pins.all.map(plot::at); trunkAndTray(plot, RIG, pins, QUIET, null, emptyList(), false, u, q.load, stands = true); val v = if (q.wide) d else a; val up = v - Offset(0f, 11 * c)
            dashed(v, up, u, Hue.ink.copy(alpha = 0.7f)); wedge(v, 90.0 - q.x, q.x.toDouble(), 5.6f * c, Hue.marigold, u, 0.55f); /* Far over, the tray comes down to the arm's label: then the label moves in. */ val free = if (q.wide) ((10 * kotlin.math.cos(rad(q.x.toDouble())) - 1.7) / sin(rad(90 - q.x / 2.0))).toFloat().coerceIn(3.7f, 7.2f) else 7.2f; val from = if (q.wide) 90.0 - q.x else 0.0; val by = if (q.wide) q.broad.toDouble() else q.narrow.toDouble(); wedge(v, from, by, 2.9f * c, Hue.one, u, if (done) 0.7f else 0.5f); pin(v, 0.4f * c)
            /* The wrong line goes under every number. */ val wrong = if (done && !right && n != null && n in 1..179) ray(if (q.wide) 180.0 - n else n.toDouble()) else null; if (wrong != null) dashed(v, v + wrong * (9.6f * c * part(k, 0f, 0.4f)), u, Hue.bad, 4f); stamp(set, "${q.x}°", v + ray(90 - q.x / 2.0) * (free * c), u, size = 15f)
            stamp(set, if (done) "${q.answer}°" else "?", v + ray(from + by * (if (q.wide) 0.64 else 0.5)) * (4.3f * c), u, Hue.one, if (done) 16f else 22f); if (wrong != null) stamp(set, "$n°", v + wrong * (10.8f * c), u, Hue.bad, 15f, part(k, 0.3f, 0.5f)) }
        is Other -> { val ps = laid!!.ps; val plot = plotIn(whole, ps, 58 * u, 40 * u); val o = ps.map(plot::at); val i = "ABCD".indexOf(q.ask); fun at(j: Int): List<Offset> { return listOf(o[(j + 1) % 4], o[j], o[(j + 3) % 4]) }; board(o, u); val m = middle(ps)
            /* The wrong line goes under every number, and its own number stays clear of corner A's. */ if (done && !right && n != null && n in 1..179) { val base = if (i % 2 == 1) o[0] else o[1]; val v = o[i]; val real = (if (i % 2 == 1) o[2] else o[3]) - v; val s = opening(listOf(base, v, v + real)); val dir = deg(kotlin.math.atan2(-(base - v).y.toDouble(), (base - v).x.toDouble())); val sign = if (kotlin.math.abs(org.navgurukul.geometry.core.geo.norm(s.first - dir + 1) - 1) < 1e-3) 1 else -1; val way = ray(dir + sign * n); val far = minOf(real.getDistance(), room(v, way, 16 * u)); val a = numberAt(at(0), u); val clear = listOf(1f, 0.8f, 0.62f).firstOrNull { g -> val l = v + way * (far * g + 15 * u) - a; kotlin.math.abs(l.x) > 46 * u || kotlin.math.abs(l.y) > 26 * u }; val long = far * (clear ?: 0.8f); dashed(v, v + way * (long * part(k, 0f, 0.4f)), u, Hue.bad, 4f)
                /* No room at its end: beside it then, on the side away from that number. */ val beside = v + way * (far * 0.5f); val out = Offset(-way.y, way.x).let { p -> if ((beside + p - a).getDistance() > (beside - p - a).getDistance()) p else p * -1f }; stamp(set, "$n°", if (clear != null) v + way * (long + 15 * u) else beside + out * (32 * u), u, Hue.bad, 15f, part(k, 0.3f, 0.5f)) }
            sized(set, at(0), "${q.a}°", Hue.one, u); if (!done) sized(set, at(i), "?", Hue.two, u, size = 22f) else { if (!q.next) { val s = at(0).map { p -> plot.at(spin(plot.back(p), m, 180.0 * ease(k * 1.4f))) }; sized(set, s, null, Hue.one, u); shape(ps.map { plot.at(spin(it, m, 180.0 * ease(k * 1.4f))) }, Hue.marigold.copy(alpha = 0.30f)) }; sized(set, at(i), if (k > 0.6f) "${q.answer}°" else null, if (q.next) Hue.two else Hue.one, u) }; letter(set, plot, ps, u) }
        is Halves -> { val swing = if (done && q.ask == "BD") 0.5 * sin(k * 2 * Math.PI) else 0.0; val live = q.shape(q.q * (1 + swing), 58.0).map(laid!!.move); val most = q.shape(q.q * 1.5, 58.0).map(laid.move); val plot = fit(if (q.ask == "BD") most + laid.ps else laid.ps); val o = live.map(plot::at); val m = plot.at(middle(live)); board(o, u); thread(o[0], o[2], u, Hue.one); thread(o[1], o[3], u, Hue.two)
            if (done && q.ask != "BD") { val g = ease(k * 1.5f); val a = plot.at(spin(live[0], middle(live), 180.0 * g)); thread(m, a, u, Hue.marigold, 7f) }; ringAt(m, u); stamp(set, "${q.p}", mix(o[0], m, 0.5f), u, Hue.one); val at = when (q.ask) { "MC" -> mix(m, o[2], 0.5f); "AC" -> mix(m, o[2], 0.62f); else -> mix(m, o[1], 0.55f) }
            if (!done) stamp(set, if (q.ask == "MC") "?" else "${q.ask} = ?", at, u, if (q.ask == "BD") Hue.two else Hue.one, 18f) else if (q.ask == "BD") stamp(set, "BD = ${tidy(2 * q.q * (1 + swing))}", at, u, Hue.two) else if (k > 0.6f) stamp(set, "${q.p}", mix(m, o[2], 0.5f), u, Hue.one); letter(set, plot, live, u); val side = (o[1] - m).let { it / it.getDistance() }; stamp(set, "M", m + side * (if (q.ask == "BD") -23f else 23f) * u, u, size = 13f) }
        is Part -> { val ps = laid!!.ps; val plot = fit(ps); val o = ps.map(plot::at); board(o, u); if (done && said == q.bugAnswers[Bug.HALVED]) { val v = o[if (q.find) 2 else 0]; val (f, by) = opening(listOf(o[1], v, o[3])); val reach = min((o[2] - o[0]).getDistance() * 1.1f, 260 * u); dashed(v, v + ray(f + by / 2) * (minOf(reach, room(v, ray(f + by / 2), 20 * u)) * part(k, 0f, 0.4f)), u, Hue.bad, 4f) }; thread(o[0], o[2], u, Hue.pale); val ab = listOf(o[1], o[0], o[2]); val ad = listOf(o[2], o[0], o[3]); val shown = q.find || done; sized(set, ab, if (shown) "${q.p}°" else null, Hue.one, u, 40f); sized(set, ad, if (shown) "${q.r}°" else null, Hue.two, u, 40f)
            if (q.find) { val c = listOf(o[0], o[2], o[1]); if (!done) sized(set, c, "?", Hue.word, u, 34f, size = 22f) else { val m = middle(ps); sized(set, ad.map { plot.at(spin(plot.back(it), m, 180.0 * ease(k * 1.5f))) }, if (k > 0.66f) "${q.r}°" else null, Hue.two, u, 40f) } }
            letter(set, plot, ps, u) }
        is Must -> { val g = if (done) part(k, 0.05f, 0.55f).toDouble() else 0.0; val from = laid!!.ps; val size0 = org.navgurukul.geometry.core.geo.perimeter(from); val to = broken?.let { b -> val s = size0 / org.navgurukul.geometry.core.geo.perimeter(b); val t = b.map { it * s }; val turn = (from[1] - from[0]).dir - (t[1] - t[0]).dir; val c = centroid(from); val w = t.map { spin(it, P.O, turn) }; val e = centroid(w); w.map { it - e + c } }
            val ps = if (to == null) from else mix(from, to, g); val plot = fit(from + (to ?: from)); val o = ps.map(plot::at); board(o, u); val marks = g < 0.01 || g > 0.99; val crossed = q.facts.any { 'M' in it.sign || it == Promise.THREADS }; if (crossed) { thread(o[0], o[2], u, Hue.pale, 2.4f); thread(o[1], o[3], u, Hue.pale, 2.4f) }
            if (marks) { val fig = Figure.of("ABCD", *ps.toTypedArray()).face("ABCD").join("AC", "BD").meet("M", "AC", "BD"); promised(o, q.facts, u); if (crossed) stamp(set, "M", plot.at(fig["M"]) + Offset(0f, 21 * u), u, size = 13f) }
            if (done && q.sure) { val m = middle(ps); shape(ps.map { plot.at(spin(it, m, 180.0 * ease(k * 1.4f))) }, Hue.marigold.copy(alpha = 0.42f)); ringAt(plot.at(m), u) }; letter(set, plot, ps, u) }
        is Half -> survey(q, done, right, n, k, u, set)
        else -> {} } }
private val RIG = Rig()
private val QUIET = Spill(LEFT_END.toDouble(), RIGHT_END.toDouble(), 9)

/** Where C stands goes with the length asked about, so that the triangle is not always the same; [far] is twice as far back. AB is 100 long. */
private val Half.x get() = listOf(38.0, 62.0, 30.0, 54.0)[(b / 2) % 4]
private val Half.near get() = P(x, if (ask == Half.Ask.MOVED) -44.0 else -58.0)
private val Half.far get() = P(2 * x - 50, -88.0)
private fun Half.map(size: androidx.compose.ui.geometry.Size, u: Float) = plotIn(Rect(0f, 26 * u, size.width, size.height), listOf(P.O, P(100, 0), P(0.0, 22.0), if (ask == Half.Ask.MOVED) far else near), 34 * u)
/** The map: A and B with something between them, the walker at C, the pegs and the tape. */
private fun DrawScope.survey(q: Half, done: Boolean, right: Boolean, n: Int?, k: Float, u: Float, set: GeoSetter) { val b = 100.0; val back = q.ask == Half.Ask.MOVED; val go = if (back && done) part(k, 0f, 0.45f).toDouble() else 0.0; val c = mix(q.near, q.far, go); val a = P.O; val e = P(b, 0.0); val slide = if (q.ask == Half.Ask.UNEVEN) (if (done) 0.5 + 0.24 * sin(k * 2 * Math.PI + 0.9) else 0.69) else 0.5; val m = mid(c, a); val nn = mix(c, e, slide)
    val plot = q.map(size, u); val (oa, oe, oc, om, on) = listOf(a, e, c, m, nn).map(plot::at); tunnel(oa, oe, u, false); for (o in listOf(oa, oe)) dashed(oc, o, u, Earth.sight, 2.4f)
    val lay = if (done && q.ask != Half.Ask.UNEVEN) part(k, 0.5f, 0.95f) else 0f; tape(om, on, u, 1f); if (lay > 0) { val half = plot.at(P(b / 2, 0.0)); tape(mix(om, oa, lay), mix(on, half, lay), u); tape(mix(om, half, lay), mix(on, oe, lay), u) }; peg(om, u); peg(on, u); flag(set, oa, "A", u, Hue.bad); flag(set, oe, "B", u, Hue.cobalt, left = true); walker(oc, u); stamp(set, "C", oc + Offset(0f, 23 * u), u, size = 14f)
    val length = (m far nn) / b * q.b; val tapeSays = when { q.ask == Half.Ask.TAPE && !done -> "?"; q.ask == Half.Ask.TAPE -> "${q.m} m"; q.ask == Half.Ask.BASE -> "${q.m} m"; back && !done -> "${q.m} m"; back -> if (go < 0.98) "${tidy(length)} m" else "${q.m} m"; !done -> "?"; else -> "${Math.round(length)} m" }; // On a short phone the triangle is too small to hold the words, so they stand beside the tape.
    val beside = back && oe.x - oa.x < 190 * u; stamp(set, tapeSays, if (beside) on + Offset(62 * u, 3 * u) else (om + on) / 2f + Offset(0f, 17 * u), u, Hue.word, if (tapeSays == "?") 22f else 16f)
    val baseSays = if (q.ask == Half.Ask.BASE && !done) "?" else if (back) "" else "${q.b} m"; if (baseSays.isNotEmpty()) stamp(set, baseSays, plot.at(P(b / 2, 0.0)) - Offset(0f, 17 * u), u, Hue.two, if (baseSays == "?") 22f else 16f)
    stamp(set, "M", om + Offset(-17 * u, 8 * u), u, size = 13f); stamp(set, "N", on + Offset(17 * u, 8 * u), u, size = 13f); if (q.ask != Half.Ask.UNEVEN) { strokes(oc, om, 1, u, Hue.one); strokes(om, oa, 1, u, Hue.one); strokes(oc, on, 2, u, Hue.two); strokes(on, oe, 2, u, Hue.two) } else { strokes(oc, om, 1, u, Hue.one); strokes(om, oa, 1, u, Hue.one) } }

/** Cloth with [Fourth.SIZE] spots each way, three glass beads on it, and places to tap. */
@Composable
private fun BoxWithConstraintsScope.DotCloth(q: Fourth, picks: List<P>, done: Boolean, k: Float, set: GeoSetter, onTap: (P) -> Unit) { val u = androidx.compose.ui.platform.LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val top = (Fourth.SIZE - 1).toDouble(); val plot = remember(w, h) { plotIn(Rect(0f, 0f, w, h), listOf(P.O, P(top, top)), 30 * u, 54 * u) }; val on = listOf(q.a, q.b, q.c); Backdrop(plot) { cloth(plot, Fourth.SIZE, u) }
    Canvas(Modifier.fillMaxSize().testTag("dots").semantics { contentDescription = "A cloth with ${Fourth.SIZE} by ${Fourth.SIZE} spots. Beads at " + on.joinToString(", ") { "${it.x.toInt()} across ${it.y.toInt()} up" } + "." }) { val at = on.map(plot::at)
        val places = if (q.all) q.places else q.places.take(1)
        if (done) { val wrong = picks.filter { it !in places }; if (!q.all && wrong.isNotEmpty()) drawPath(pathOf(at + plot.at(wrong[0])), Hue.bad, style = Stroke(3 * u, join = StrokeJoin.Round, pathEffect = dashes(u))); for ((i, d) in places.withIndex()) { val g = part(k, 0.25f * i, 0.25f * i + 0.4f); if (g <= 0f) continue; val order = listOf(listOf(q.a, q.b, q.c, d), listOf(q.a, q.c, q.b, d), listOf(q.b, q.a, q.c, d))[i]; val o = order.map(plot::at); shape(o, SHADE[i].copy(alpha = 0.20f * g)); shape(o, SHADE[i].copy(alpha = g), Stroke(3 * u, join = StrokeJoin.Round)) } }
        for ((i, p) in on.withIndex()) { bead(at[i], 11 * u, Hue.BEADS[i]); if (!q.all) stamp(set, "ABC".substring(i, i + 1), at[i] - Offset(0f, (if (p.y > Fourth.SIZE - 1.5) -21 else 21) * u), u, size = 14f) }
        for (p in picks) { val o = plot.at(p); if (done && p !in places) { drawCircle(Hue.bad, 11 * u, o, style = Stroke(3 * u)); drawLine(Hue.bad, o - Offset(6 * u, 6 * u), o + Offset(6 * u, 6 * u), 3 * u) } else bead(o, 11 * u, Hue.BEADS[4], if (done) 1f else 0.62f) }
        if (done) for (d in places) if (d !in picks) { val o = plot.at(d); bead(o, 10 * u, Hue.BEADS[3], part(k, 0.3f, 0.8f)) }; if (!q.all) (if (done) places.firstOrNull() else picks.firstOrNull())?.let { stamp(set, "D", plot.at(it) - Offset(0f, (if (it.y > Fourth.SIZE - 1.5) -21 else 21) * u), u, Hue.word, 14f) } }
    if (!done) for (x in 0 until Fourth.SIZE) for (y in 0 until Fourth.SIZE) { val p = P(x, y); if (p !in on) Spot("Spot $x across, $y up", plot.at(p), min(52f, plot.scale / u).dp) { onTap(p) } } }
private val SHADE = listOf(Hue.two, Hue.one, Hue.leaf)

/** Hand-woven cloth with a stitched border and [n] by [n] pin-prick spots. */
internal fun DrawScope.cloth(plot: Plot, n: Int, u: Float) { val m = 24 * u; val a = plot.at(P(0.0, n - 1.0)) - Offset(m, m); val z = plot.at(P(n - 1.0, 0.0)) + Offset(m, m); val s = androidx.compose.ui.geometry.Size(z.x - a.x, z.y - a.y); drawRoundRect(Color(0xFF4A1D12).copy(alpha = 0.22f), a + Offset(2 * u, 4 * u), s, androidx.compose.ui.geometry.CornerRadius(5 * u)); drawRect(Color(0xFFFFF7E6), a, s)
    var y = a.y; while (y < z.y) { drawLine(Color(0xFFB08B52).copy(alpha = 0.10f), Offset(a.x, y), Offset(z.x, y), u); y += 3.2f * u }; var x = a.x; while (x < z.x) { drawLine(Color(0xFFB08B52).copy(alpha = 0.07f), Offset(x, a.y), Offset(x, z.y), u); x += 3.2f * u }
    drawRect(Hue.cobalt, a + Offset(5 * u, 5 * u), androidx.compose.ui.geometry.Size(s.width - 10 * u, s.height - 10 * u), style = Stroke(2.2f * u, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(6 * u, 4 * u)))); drawRect(Hue.bad, a + Offset(9 * u, 9 * u), androidx.compose.ui.geometry.Size(s.width - 18 * u, s.height - 18 * u), style = Stroke(1.6f * u, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(2 * u, 5 * u))))
    for (i in 0 until n) for (j in 0 until n) { val o = plot.at(P(i, j)); drawCircle(Color(0xFF7A5A33).copy(alpha = 0.55f), 2.3f * u, o) } }
