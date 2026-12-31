package org.navgurukul.geometry.g26

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberTilt
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// Turn the phone and it paints. A wet brush hangs from a nail in a sheet; the sheet turns with the phone, the brush does not. Two bars run: the bent edge, and the paint.
// Before each turn the learner sets a flag on both bars, and the turn itself shows whether the bars stop there.

private enum class Paint { TRY, BET1, GO1, BET2, GO2, TIN, EMPTY, RULE, ASK }
private val WALL = down(Color(0xFFF9DDCD), Color(0xFFF0BFA6), Color(0xFFD99A80))
private val WET = Color(0xFFE09A1F); private val DRY = Color(0xFFF0CB86); private const val SHORT = 6; private const val LONG = 12

/** What the brush has done: how far it has gone round since it was dipped, which never shrinks when it goes back over wet paint, and where it hangs now. */
internal class Sweep(var at: Float = 270f) { var lo by mutableFloatStateOf(at); var hi by mutableFloatStateOf(at); var now by mutableFloatStateOf(at); val turned get() = hi - lo
    /** Moves the brush by [by] degrees; it is dry, and stays where it is, once it has gone [most]. */
    fun move(by: Float, most: Float): Boolean { if (turned >= most - 0.01f) return false; val to = now + by; if (to > hi) { hi = min(to, lo + most); now = hi } else if (to < lo) { lo = max(to, hi - most); now = lo } else now = to; return true }
    fun dip(from: Float) { at = from; lo = from; hi = from; now = from } }
/** Two flags: [edge] in steps of π cm, [paint] in steps of 3π cm². The bars are as long as [EDGES] and [PAINTS] steps. */
internal data class Flags(val edge: Int, val paint: Int) { val said get() = "${piece(edge)}, ${piece(3 * paint)}"
    /** What the bars read after a brush of [reach] cm has turned [deg] degrees. */
    companion object { const val EDGES = 8; const val PAINTS = 12; fun after(reach: Int, deg: Int) = Flags(deg * 2 * reach / 360, deg * reach * reach / 360 / 3); fun piece(n: Int) = if (n == 1) "π" else "${n}π" } }

@Composable
internal fun BrushWay(stage: Stage) { val deep = stage.depth >= 3; val order = remember { if (deep) listOf(Paint.TIN, Paint.EMPTY, Paint.BET2, Paint.GO2, Paint.BET1, Paint.GO1, Paint.RULE, Paint.ASK) else listOf(Paint.TRY, Paint.BET1, Paint.GO1, Paint.BET2, Paint.GO2, Paint.TIN, Paint.EMPTY, Paint.ASK) }
    var at by remember { mutableIntStateOf(0) }; val now = order[at]; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val brush = remember { Sweep() }; var mark by remember { mutableFloatStateOf(0f) }; var near by remember { mutableStateOf(false) }; var flags by remember { mutableStateOf(Flags(1, 1)) }; val tilt = rememberTilt(); val tilts = tilt.value?.turn != null && !stage.moving
    LaunchedEffect(now) { stage.asked() }
    if (now == Paint.ASK) { val q = remember { Make.showing(if (deep) Bug.SWAP else Bug.SQUARE, stage.rng, stage.world) }; AskView(stage, q) { stage.done(Keep.paint()) }; return }
    // How far the brush can go before it is dry.
    val most = when (now) { Paint.TRY, Paint.BET1 -> 30f; Paint.GO1, Paint.BET2, Paint.GO2 -> 60f; Paint.EMPTY -> 22.5f; else -> 0f }; val paints = now == Paint.TRY || now == Paint.GO1 || now == Paint.GO2 || now == Paint.EMPTY; val reach = if (now == Paint.GO2 || now == Paint.TIN || now == Paint.EMPTY) LONG else SHORT; val dry = paints && brush.turned >= most - 0.05f; val bets = now == Paint.BET1 || now == Paint.BET2
    // What the bars read before the bet, and where they will stop.
    val before = if (now == Paint.BET2 || now == Paint.GO2) Flags.after(SHORT, 60) else Flags.after(SHORT, 30); val truth = if (now == Paint.BET2 || now == Paint.GO2) Flags.after(LONG, 60) else Flags.after(SHORT, 60)
    fun hang() = if (tilts) 270f + (tilt.value?.turn ?: 0.0).toFloat() else 270f
    /** What lies on the sheet before a bet is always what the bars say: the short brush, turned 30° or 60°. */
    fun next() { at++; when (order[at]) { Paint.GO2, Paint.TIN, Paint.EMPTY -> brush.dip(hang()); Paint.BET1 -> { if (deep) { brush.dip(hang()); brush.move(30f, 30f) }; flags = Flags.after(SHORT, 30) }; Paint.BET2 -> { if (deep) { brush.dip(hang()); brush.move(60f, 60f) }; flags = Flags.after(SHORT, 60) }; else -> {} } }
    fun turn(by: Float) { if (!paints || dry) return; val was = (brush.turned / 7.5f).toInt(); brush.move(by, most); if ((brush.turned / 7.5f).toInt() != was) buzz(); if (brush.turned >= most - 0.05f) sounds.good() }
    // The brush hangs still while the phone turns, so on the glass it seems to go the other way.
    if (tilts) LaunchedEffect(now) { var last = tilt.value?.turn; snapshotFlow { tilt.value?.turn }.collect { t -> val was = last; if (t != null && was != null) { var by = t - was; if (by > 180) by -= 360; if (by < -180) by += 360; if (abs(by) < 60) turn(by.toFloat()) }; last = t } }
    fun flag(f: Flags) { val g = Flags(f.edge.coerceIn(1, Flags.EDGES), f.paint.coerceIn(1, Flags.PAINTS)); if (g != flags) { flags = g; buzz() } }
    fun choose() { val q = Q(Make.TIMES, 0.4, truth.said, mapOf((if (now == Paint.BET1) Bug.SQUARE else Bug.DOUBLE) to Flags(4, 4).said), Task.Times(2.0, now == Paint.BET1, false, SHORT, 60), "", "", emptyList(), 2); stage.answered(q, flags.said, guess = 0.06, stage = 2); next() }
    val told = when { flags == truth -> "As you said."; flags.edge == truth.edge -> "The edge as you said, but '${Flags.piece(3 * truth.paint)}' of paint."; flags.paint == truth.paint -> "The paint as you said, but '${Flags.piece(truth.edge)}' of edge."; else -> "'${Flags.piece(truth.edge)}' and '${Flags.piece(3 * truth.paint)}'." }
    val say = when (now) {
        Paint.TRY -> if (dry) "The bent 'edge' is thread, π cm of it. The 'paint' covers 3π cm²." else if (tilts) "Hold the phone upright and turn it like a 'wheel'. The wet brush hangs still, and paints." else "Push the wet brush 'round' its nail. It paints until it is dry."
        Paint.BET1 -> if (deep) "The short brush, turned 30°. Set both flags for 'twice' the turn." else "Next, 'twice' the turn: 60°. Set both flags where the bars will stop."
        Paint.GO1 -> if (!dry) "Turn on, to '60°'. Will the bars stop at your flags?" else "$told Twice the 'turn' is just two slices: both 'double'."
        Paint.BET2 -> (if (deep) "The short brush, turned 60°." else "Now a brush 'twice as long', and again 60°.") + if (deep) " Set both flags for one 'twice as long'." else " Where will the bars stop?"
        Paint.GO2 -> if (!dry) "Turn the long brush '60°'. Will the bars stop at your flags?" else "$told Twice as long: twice the 'edge', but 4 times the 'paint'."
        Paint.TIN -> "The short brush empties a tin of 'paint' in a quarter turn. Set the flag where the 'long brush' empties it."
        Paint.EMPTY -> if (!dry) "Your flag is at '${nice(mark.toDouble())}°'. Now turn the long brush." else (if (mark == 22.5f) "Empty at '22.5°', at your flag!" else if (near) "Empty at '22.5°', close to your flag." else if (mark > 22.5f) "Empty at '22.5°', long before your flag." else "Empty only at '22.5°', past your flag.") + " Each degree takes '4 times' the paint."
        Paint.RULE -> "The bent edge is an 'arc', the painted slice a 'sector'. Each has the same share of its whole."
        Paint.ASK -> "" }
    Place(say, WALL, high = if (now == Paint.RULE) 150 else 131, lines = 3, pad = { when {
        bets -> { FlagKeys { Pick("− 'edge'", enabled = flags.edge > 1, says = "Less edge") { flag(flags.copy(edge = flags.edge - 1)) }; Pick("+ 'edge'", enabled = flags.edge < Flags.EDGES, says = "More edge") { flag(flags.copy(edge = flags.edge + 1)) }; Pick("− 'paint'", enabled = flags.paint > 1, says = "Less paint") { flag(flags.copy(paint = flags.paint - 1)) }; Pick("+ 'paint'", enabled = flags.paint < Flags.PAINTS, says = "More paint") { flag(flags.copy(paint = flags.paint + 1)) } }; Go("Now turn it", flags != before) { choose() } }
        now == Paint.TIN -> Reach { Pick("− 7.5°", enabled = mark > 7.5f) { mark -= 7.5f }; Pick("+ 7.5°", enabled = mark < 120f) { mark += 7.5f }; Go("Flag it", mark > 0) { near = stage.estimated(Sense.ANGLE, mark.toDouble(), 22.5) || abs(mark - 22.5f) <= 4.6f; val q = Q(Make.TIMES, 0.5, "22.5", mapOf(Bug.DOUBLE to "45"), Task.Times(2.0, false, false, SHORT, 90), "", "°", emptyList(), 3); stage.answered(q, if (near) "22.5" else if (abs(mark - 45) <= 4) "45" else nice(mark.toDouble()), near, stage = 3); next() } }
        paints && !dry -> Pick(if (now == Paint.EMPTY) "Turn 7.5°" else "Turn 15°") { turn(if (now == Paint.EMPTY) 7.5f else 15f) }
        now == Paint.RULE -> { Sum("'arc' = 60/360 × 2πr"); Sum("'sector' = 60/360 × πr²"); Go("Go on") { next() } }
        else -> Go("Go on") { next() } } }) {
        SheetScene(stage.still, now, brush, reach, most, mark, dry, tilts, if (bets || now == Paint.GO1 || now == Paint.GO2) flags else null, onFlag = ::flag, onTurn = ::turn, onMark = { m -> val v = ((m / 2.5f).roundToInt() * 2.5f).coerceIn(2.5f, 120f); if (v != mark) { mark = v; if (v % 15f == 0f) buzz() } }) } }

/** Four keys in one row; two and two when the letters are large. */
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun FlagKeys(keys: @Composable () -> Unit) = FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(8.dp), maxItemsInEachRow = if (LocalDensity.current.fontScale > 1.05f) 2 else 4) { keys() }

@Composable
private fun BoxWithConstraintsScope.SheetScene(still: Boolean, now: Paint, brush: Sweep, reach: Int, most: Float, mark: Float, dry: Boolean, tilts: Boolean, flags: Flags?, onFlag: (Flags) -> Unit, onTurn: (Float) -> Unit, onMark: (Float) -> Unit) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val pens = rememberPens(); val set = rememberGeo(); val foot = 118 * d; val room = h - foot - 20 * d
    // The eye stands close while only the short brush paints, and steps back for the long one. Turning the phone can take the brush anywhere, so then the nail stays in the middle.
    val close by rememberGlide(if (now == Paint.TRY || now == Paint.BET1 || now == Paint.GO1 || now == Paint.RULE) 1f else 0f, still, 700); val over = if (tilts) 7.2f else 1.5f; val u0 = min((w - 36 * d) / 25f, room / 25f); val c0 = Offset(w / 2, 12 * d + 12.4f * u0 + (room - 25 * u0).coerceAtLeast(0f) / 2); val u1 = min((w - 36 * d) / (if (tilts) 14.4f else 11.5f), room / (over + 7.2f)); val c1 = Offset(w / 2, 12 * d + over * u1 + (room - (over + 7.2f) * u1).coerceAtLeast(0f) / 2); val u = mix(u0, u1, close); val c = mix(c0, c1, close)
    val turned = brush.turned; val deg = if (now == Paint.RULE) 60f else turned; val wide = if (now == Paint.BET2) SHORT else reach; val edge = deg / 360f * 2 * wide; val paint = deg / 360f * wide * wide; val tin = now == Paint.TIN || now == Paint.EMPTY; val bets = now == Paint.BET1 || now == Paint.BET2
    // The tin holds what this brush can use: it sinks as the paint goes on the sheet.
    val left = if (now == Paint.TIN || bets) 1f else if (most > 0) (1 - turned / most).coerceIn(0f, 1f) else 0f; var last by remember { mutableFloatStateOf(0f) }; var held by remember { mutableIntStateOf(0) }
    val x0 = 104 * d; val long = w - x0 - 22 * d; val y1 = h - foot + 38 * d; val y2 = h - foot + 92 * d
    fun dir(p: Offset) = Math.toDegrees(kotlin.math.atan2(-(p - c).y.toDouble(), (p - c).x.toDouble())).toFloat()
    fun pull(p: Offset) { if (flags != null) { val k = (p.x - x0) / long; onFlag(if (held == 1) flags.copy(edge = (k * Flags.EDGES).roundToInt()) else flags.copy(paint = (k * Flags.PAINTS).roundToInt())) } }
    val says = if (now == Paint.TIN) "A nail in a sheet. The short brush has painted a quarter turn. A flag for the long brush, at ${nice(mark.toDouble())} degrees." else "A sheet with a brush $wide cm long. It has painted ${nice(deg.toDouble())} degrees. Edge ${times(edge)} cm, paint ${times(paint)} cm²." + if (flags != null) " Your flags: edge ${Flags.piece(flags.edge)}, paint ${Flags.piece(3 * flags.paint)}." else ""
    Canvas(Modifier.fillMaxSize().testTag("sheet").semantics { contentDescription = says }.fingerFor(now, onDown = { p -> last = dir(p); held = 0; if (p.y > h - foot) { if (bets && p.x > x0 - 20 * d) { held = if (p.y < (y1 + y2) / 2 - 6 * d) 1 else 2; pull(p); true } else false } else { val ok = (p - c).getDistance() < 13.5f * u && (p - c).getDistance() > 1.2f * u; if (ok && now == Paint.TIN) { var a = (dir(p) - brush.at) % 360f; if (a < 0) a += 360f; if (a < 135f) onMark(a) }; ok } },
        onMove = { p, _ -> if (held > 0) pull(p) else { val a = dir(p); var by = a - last; if (by > 180) by -= 360; if (by < -180) by += 360; last = a; if (now == Paint.TIN) { var z = (a - brush.at) % 360f; if (z < 0) z += 360f; if (z < 135f) onMark(z) } else onTurn(by) } })) {
        val s = 12.6f * u; drawRoundRect(Color(0x33502818), c - Offset(s - 3 * d, s - 6 * d), Size(2 * s, 2 * s), CornerRadius(4 * d)); drawRoundRect(Color(0xFFFFFDF8), c - Offset(s, s), Size(2 * s, 2 * s), CornerRadius(4 * d)); for (q in CORNERS) drawCircle(Color(0xFFB98A72), 3 * d, c + q * (s - 9 * d))
        val ticks = mix(12.2f, 6.4f, close) * u; for (i in 0 until 24) { val z = way(i * 15f); drawLine(Hue.ink.copy(alpha = if (i % 6 == 0) 0.35f else 0.16f), c + z * (ticks - (if (i % 6 == 0) 8 else 5) * (1 - 0.4f * close) * d), c + z * ticks, 1.4f * d) }
        fun slice(from: Float, turn: Float, r: Float, wet: Color, a: Float = 1f) { if (turn <= 0f) return; val z = r * u; pens.a.wedge(c, 0f, z, from, turn); drawPath(pens.a, wet.copy(alpha = a)); for (i in 1..3) { val q = z * i / 3.7f; drawArc(Color.White.copy(alpha = 0.22f * a), -from, -turn, false, c - Offset(q, q), Size(2 * q, 2 * q), style = Stroke(2.5f * d)) }; drawArc(Hue.rim.copy(alpha = a), -from, -turn, false, c - Offset(z, z), Size(2 * z, 2 * z), style = Stroke(5 * d)) }
        if (tin) { slice(brush.at - 90f, 90f, SHORT.toFloat(), DRY); plate(set, "90°", c + way(brush.at - 45f) * max(3.4f * u, 28 * d), Hue.deep, d, 15f) }
        if (now != Paint.TIN) slice(brush.lo, deg, wide.toFloat(), WET)
        if (now == Paint.GO1 && dry) { val z = way(brush.lo + 30f); drawLine(Color.White, c, c + z * (6 * u), 2.4f * d); for (i in 0..1) plate(set, "${i + 1}", c + way(brush.lo + 15f + 30 * i) * (4.2f * u), Hue.cover, d, 15f) }
        if (now == Paint.GO2) { drawArc(Hue.ink.copy(alpha = 0.5f), -brush.lo, -60f, true, c - Offset(6 * u, 6 * u), Size(12 * u, 12 * u), style = Stroke(2 * d, pathEffect = pens.long)); if (dry) { // Four pieces that cover alike: the short brush's slice, and three beyond it.
            for (i in 1..2) { val z = way(brush.lo + 20f * i); drawLine(Color.White, c + z * (6 * u), c + z * (12 * u), 2.4f * d) }; drawArc(Color.White, -brush.lo, -60f, false, c - Offset(6 * u, 6 * u), Size(12 * u, 12 * u), style = Stroke(2.4f * d)); for (i in 0..2) plate(set, "${i + 2}", c + way(brush.lo + 10f + 20 * i) * (10.2f * u), Hue.cover, d, 14f); plate(set, "1", c + way(brush.lo + 30f) * (3.6f * u), Hue.cover, d, 14f) } }
        if (tin && mark > 0) { val z = way(brush.at + mark); drawLine(Hue.deep, c, c + z * (12 * u), 2.4f * d, pathEffect = pens.long); val e = c + z * (12.2f * u); drawLine(Hue.deep, e, e - Offset(0f, 26 * d), 3 * d, StrokeCap.Round); pens.b.rewind(); pens.b.moveTo(e.x, e.y - 26 * d); pens.b.lineTo(e.x + 18 * d, e.y - 19 * d); pens.b.lineTo(e.x, e.y - 12 * d); pens.b.close(); drawPath(pens.b, Hue.deep); if (now == Paint.TIN) grip(c + z * (9 * u), d, Hue.deep) }
        if (!tin && deg > 8f && !(now == Paint.GO2 && dry) || now == Paint.EMPTY && dry) plate(set, "${nice(deg.toDouble())}°", c + way(brush.lo - mix(13f, 20f, close)) * (mix(if (wide == SHORT) 5.2f else 8.4f, 4.6f, close) * u), Hue.deep, d, 16f)
        if (now != Paint.RULE) bristles(c, way(if (now == Paint.TIN) brush.at else brush.now), (if (now == Paint.BET2) LONG else reach) * u, d, !dry); drawCircle(Color(0xFF4A4A52), 6 * d, c); drawCircle(Color(0xFFD8D8E0), 2.6f * d, c - Offset(1.5f * d, 1.5f * d))
        if (tin && mark > 0) plate(set, "${nice(mark.toDouble())}°", c + way(brush.at + mark) * (6.4f * u) + way(brush.at + mark + 90f) * (24 * d), Hue.deep, d, 15f)
        // The ledge under the sheet: the tin, and the two bars.
        drawRect(Color(0xFFF1C6AE), Offset(0f, h - foot), Size(w, foot)); drawRect(Color(0xFF9A5B42), Offset(0f, h - foot), Size(w, 3 * d)); drawRect(Color(0x26502818), Offset(0f, h - foot + 3 * d), Size(w, 4 * d)); val tw = 66 * d; val th = 74 * d; val tx = 18 * d; val ty = h - 18 * d - th
        drawRoundRect(Color(0xFFB7BEC8), Offset(tx, ty), Size(tw, th), CornerRadius(5 * d)); drawRoundRect(Color(0xFF6D7683), Offset(tx + 6 * d, ty + 8 * d), Size(tw - 12 * d, th - 16 * d), CornerRadius(3 * d)); val lh = (th - 16 * d) * left; drawRect(WET, Offset(tx + 6 * d, ty + 8 * d + th - 16 * d - lh), Size(tw - 12 * d, lh)); drawRoundRect(Color(0xFF7F8894), Offset(tx - 3 * d, ty - 4 * d), Size(tw + 6 * d, 8 * d), CornerRadius(4 * d))
        if (tin) plate(set, if (now == Paint.EMPTY && dry) "tin empty" else if (now == Paint.EMPTY) "the same tin" else "a full tin", Offset(tx + tw + 20 * d, ty + th / 2), Hue.cover, d, 17f, side = 1)
        else for (row in 1..2) { val y = if (row == 1) y1 else y2; val col = if (row == 1) Hue.rim else Hue.cover; val steps = if (row == 1) Flags.EDGES else Flags.PAINTS; val v = if (row == 1) edge / steps else paint / 3 / steps
            drawLine(Color.White, Offset(x0, y), Offset(x0 + long, y), 13 * d, StrokeCap.Round); if (v > 0) drawLine(col, Offset(x0, y), Offset(x0 + long * min(1f, v), y), 9 * d, StrokeCap.Round); for (i in 1 until steps) { val x = x0 + long * i / steps; drawLine(Hue.ink.copy(alpha = 0.35f), Offset(x, y - 3 * d), Offset(x, y + 3 * d), 1.2f * d) }
            plate(set, if (row == 1) "edge ${times(edge)} cm" else "paint ${times(paint)} cm²", Offset(x0 - 6 * d, y - 21 * d), col, d, 15f, side = 1)
            if (flags != null) { val f = if (row == 1) flags.edge else flags.paint; val x = x0 + long * f / steps; if (bets) drawCircle(Hue.deep.copy(alpha = 0.2f), 17 * d, Offset(x, y)); drawLine(Hue.deep, Offset(x, y - 11 * d), Offset(x, y + 11 * d), 4 * d, StrokeCap.Round); drawCircle(Hue.deep, 6 * d, Offset(x, y)); drawCircle(Color.White, 2.4f * d, Offset(x, y)); plate(set, "flag ${Flags.piece(if (row == 1) f else 3 * f)}", Offset(x0 + long + 8 * d, y - 21 * d), Hue.deep, d, 15f, side = -1) } } }
    if (now != Paint.TIN && !dry && most > 0 && !bets) QuietSpot("The brush", c + way(brush.now) * (reach * 0.7f * u)) { onTurn(7.5f) } }
private val CORNERS = listOf(Offset(-1f, -1f), Offset(1f, -1f), Offset(-1f, 1f), Offset(1f, 1f))
private fun times(v: Float) = nice(v.toDouble()).let { if (it == "0") "0" else if (it == "1") "π" else "${it}π" }

private fun DrawScope.bristles(c: Offset, z: Offset, r: Float, d: Float, wet: Boolean) { val n = Offset(-z.y, z.x); val hold = min(r * 0.3f, 34 * d); drawLine(Color(0x40301810), c + Offset(3 * d, 5 * d), c + z * r + Offset(3 * d, 5 * d), 11 * d, StrokeCap.Round); drawLine(if (wet) Color(0xFFB87A10) else Color(0xFFC9B38A), c + z * hold, c + z * r, 12 * d); for (i in -2..2) drawLine(Color.White.copy(alpha = 0.35f), c + z * hold + n * (i * 2.4f * d), c + z * (r - 1 * d) + n * (i * 2.4f * d), 0.8f * d); drawLine(Color(0xFF8D9AA8), c + z * (hold - 8 * d), c + z * (hold + 2 * d), 14 * d); drawLine(Color(0xFF7A3B22), c, c + z * (hold - 6 * d), 9 * d, StrokeCap.Round) }
