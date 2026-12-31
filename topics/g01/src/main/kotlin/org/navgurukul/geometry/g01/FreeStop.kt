package org.navgurukul.geometry.g01

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.foot
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.bar
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

internal const val APART = 900.0
private val VA = P(0, 0); private val VB = P(APART, 0.0)
/** Where the stall settles when let go or dragged close: right on the way between the villages, or (past B or A) in the same row. [by] in metres. */
internal fun drawnIn(s: P, by: Double, rowToo: Boolean): P = if (gapToPiece(s, VA, VB) <= by) P(s.x.coerceIn(0.0, APART), 0.0) else if (rowToo && abs(s.y) <= by) foot(s, VA, VB).let { P((it.x / 10).roundToInt() * 10, 0) } else s

/** Way 3: where would a tea stall cost nobody a step? Two threads are pulled flat below the map: the straight one, and the one by way of the stall. Whoever asks why gets one stall for two walks: see [Crossing]. */
@Composable
internal fun FreeStop(stage: Stage) { var beat by remember { mutableIntStateOf(0) }; val q = remember { Make.detour(stage.rng, listOf(1, 2, 3).random(stage.rng), Make.stall(stage.world, stage.rng)) }
    val two = stage.depth >= 3
    if (beat == 0) { if (two) Crossing(stage) { beat = 1 } else Stall(stage) { beat = 1 } } else AskDetour(stage, q, "Keep this") { stage.done(Keepsake("The shortest way from A to B is 'segment' AB. Only a stop on it adds nothing.", bar("AB"), if (two) "Two walks crossed once: one stall was free for both." else "A stall 100 m past B adds 200 m: there and back.")) } }

@Composable
private fun Stall(stage: Stage, onNext: () -> Unit) { val dp = LocalDensity.current.density; val set = rememberGeo(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val who = remember { stage.scene().who }; val deg = remember { slant(stage.pose(), stage.rng) }
    var at by remember { mutableStateOf<P?>(null) }; val free = remember { mutableStateListOf<Double>() }; var past by remember { mutableStateOf(false) }; var far by remember { mutableStateOf(false) }; var holding by remember { mutableStateOf(false) }; val glow = rememberGlide(); var first by remember { mutableStateOf<Boolean?>(null) }; var stale by remember { mutableStateOf(false) }
    val need = 3; val grip = remember { doubleArrayOf(38.0) }; val s = at; val e = s?.let { extra(VA, VB, it) } ?: 0.0; val on = s != null && e == 0.0
    fun land(p: P) { val was = at?.let { extra(VA, VB, it) == 0.0 } == true; val n = drawnIn(p, grip[0], past); at = n; if (extra(VA, VB, n) == 0.0 && !was) { buzz(); sounds.pop() } }
    fun rest() { val p = at ?: return; if (first == null) first = extra(VA, VB, p) == 0.0; stale = false
        if (!past && extra(VA, VB, p) == 0.0) { if (free.none { abs(it - p.x) < 90 }) { free += p.x; sounds.good(); if (free.size == need) glow.to(1f, 900) } else if (free.size < need) stale = true }
        if (past && p.y == 0.0 && (p.x > APART + 35 || p.x < -35)) far = true }
    fun put(p: P) { land(p); rest() }
    val out = if (s == null) 0 else maxOf(s.x - APART, -s.x, 0.0).roundToInt(); val more = "${e.roundToInt()} m"
    val say = when { s == null -> "Tap a place for $who's tea stall that adds 'no' walking from A to B."; past && far && s.y == 0.0 && out > 0 -> "$out m past ${if (s.x > 0) "B" else "A"} adds ${2 * out} m: they go there 'and back'."; past -> "Now drag it 'past' B, but still in the row."; free.size >= need -> "All free places together: that is 'segment' AB, the shortest way."
        stale -> "Nothing added. You had that place: find one further off."; on && free.size == 1 -> if (first == true) "Yes, that adds 'nothing'! Find two more places like it." else "There: that adds 'nothing'. Find two more places like it."; on -> "Nothing added again. Find one more."; else -> "Going by the stall is $more longer. 'Drag' it until it adds nothing." }
    Place(say, null, Land.FIELDS, pad = { if (past) Go("Next", far && s?.y == 0.0 && out > 0) { onNext() } else Go("And past B?", free.size >= need && !glow.busy) { past = true } }) { size -> val low = 92 * dp; val map = Rect(0f, 0f, size.width, size.height - low); val fit = remember(size) { Fit.of(listOf(VA, VB, P(450, 260), P(450, -260)), map, 40 * dp, deg, 236 * dp / 900) }; val a = fit.at(VA); val b = fit.at(VB); grip[0] = 10.0 * dp / fit.k; val patches = remember(map) { Patches(map, dp) }; val roofs = remember(fit) { Roofs(a, 4, dp).all + Roofs(b, 9, dp).all }
        fun keep(o: Offset) = Offset(o.x.coerceIn(20 * dp, map.right - 20 * dp), o.y.coerceIn(16 * dp, map.bottom - 14 * dp))
        Canvas(Modifier.fillMaxSize().testTag("land").semantics { shows(fit); contentDescription = if (s == null) "Village A and village B, 900 metres apart" else "The way by the stall is ${if (on) "no" else more} longer" }.finger(onDown = { o -> map.contains(o).also { if (it) holding = true } }, onMove = { o, _ -> if (at != null || first != null) land(fit.back(keep(o))) }, onUp = { o, tapped -> holding = false; if (tapped || at == null) put(fit.back(keep(o))) else rest() })) {
            drawLand(patches); if (glow.at > 0) thin(a, mix(a, b, glow.at), Salt.sun, 17 * dp)
            thin(a, b, Salt.ink.copy(alpha = if (s == null) 0.28f else 0.55f), 2.4f * dp, s == null)
            if (s != null) { val c = fit.at(s); cord(a, c, 5 * dp, Salt.red, Salt.redDark, Color(0xFFF2A79C)); cord(c, b, 5 * dp, Salt.blue, Salt.blueDark, Color(0xFFA9C2EC)) }
            for (x in free) drawCircle(Salt.sun, 6 * dp, fit.at(x, 0.0)).also { drawCircle(Salt.sunDark, 6 * dp, fit.at(x, 0.0), style = Stroke(2 * dp)) }
            drawRoofs(roofs); peg(set, a, "A", 14 * dp, Salt.red); peg(set, b, "B", 14 * dp, Salt.blue); if (s != null) { val c = fit.at(s); if (holding) drawCircle(Salt.sun.copy(alpha = 0.4f), 30 * dp, c); stall(c, 14 * dp) }
            threads(set, Rect(16 * dp, size.height - low + 6 * dp, size.width - 16 * dp, size.height), s, e) }
        Here { for ((n, p) in listOf("A quarter of the way" to P(225, 0), "Halfway from A to B" to P(450, 0), "Three quarters of the way" to P(675, 0), "Beside the way" to P(450, 250), "100 metres past B" to P(1000, 0))) if (p.x <= APART || past) Hush(n, fit.at(p)) { put(p) } } } }

/** Patches of field with their furrows, worked out once and then only drawn. */
internal class Patches(r: Rect, d: Float) { val land = ArrayList<Pair<Path, Color>>(); val furrows = Path()
    init { val g = Random(12); val cols = listOf(Color(0xFFE6E2A9), Color(0xFFD5DFA2), Color(0xFFEBDCA0), Color(0xFFDCE5B4), Color(0xFFC9D79A)); val w = r.width / 4; val h = 78 * d; var y = -20 * d; var j = 0
    while (y < r.bottom + 60 * d) { for (i in -1..4) { val x = i * w + (j % 2) * w * 0.4f; val k = 6 * d; val p = Path().apply { moveTo(x + k, y + k + i * 7 * d); lineTo(x + w - k, y + k + (i + 1) * 7 * d); lineTo(x + w - k, y + h - k + (i + 1) * 7 * d); lineTo(x + k, y + h - k + i * 7 * d); close() }; land += p to cols[g.nextInt(cols.size)]; for (q in 1..4) { val f = q / 5f; if ((i + j) % 2 == 0) { furrows.moveTo(x + k, y + k + i * 7 * d + (h - 2 * k) * f); furrows.lineTo(x + w - k, y + k + (i + 1) * 7 * d + (h - 2 * k) * f) } } }; y += h; j++ } } }
internal fun DrawScope.drawLand(p: Patches) { for ((q, c) in p.land) drawPath(q, c); drawPath(p.furrows, Color(0x22806A20), style = Stroke(1.2f * density)) }
/** A few roofs round a village's post: where each stands, how it is turned, its colour. */
internal class Roofs(at: Offset, seed: Int, d: Float) { val all = Random(seed).let { g -> List(5) { i -> Triple(at + ray(72.0 * i + g.nextInt(30)) * ((27 + g.nextInt(7)) * d), g.nextInt(90).toFloat(), listOf(Color(0xFFC97B4A), Color(0xFFB5653A), Color(0xFFD9935E))[g.nextInt(3)]) } } }
internal fun DrawScope.drawRoofs(all: List<Triple<Offset, Float, Color>>) { val d = density; for ((o, turn, c) in all) { rotate(turn, o) { drawRect(Salt.shade, o - Offset(4.5f * d, 3 * d), Size(12 * d, 10 * d)); drawRect(c, o - Offset(6 * d, 5 * d), Size(12 * d, 10 * d)); drawLine(Color(0x66FFFFFF), o - Offset(6 * d, 0f), o + Offset(6 * d, 0f), 1.4f * d) } } }

/** Both ways pulled flat, one under the other, to one scale. */
private fun DrawScope.threads(set: org.navgurukul.geometry.kit.geo.GeoSetter, r: Rect, s: P?, e: Double) { val d = density; drawRoundRect(Color.White.copy(alpha = 0.86f), r.topLeft, r.size, androidx.compose.ui.geometry.CornerRadius(14 * d)); val x = r.left + 16 * d; val wide = r.width - 32 * d; val k = min(wide * 0.62f / APART.toFloat(), wide / (APART + e).toFloat()); val y1 = r.top + r.height * 0.3f; val y2 = r.top + r.height * 0.72f; val end = x + (APART * k).toFloat()
    drawLine(Salt.ink, Offset(x, y1), Offset(end, y1), 5 * d, StrokeCap.Butt); geo(set, "900 m", Offset(x + 34 * d, y1 - 12 * d), sans((14 / fontScale).sp, Salt.ink, FontWeight.Bold)); if (s == null) { drawLine(Salt.soft.copy(alpha = 0.5f), Offset(x, y2), Offset(end, y2), 3 * d, StrokeCap.Round, dash(6 * d, 7 * d)); plate(set, "by the stall: ?", Offset((x + end) / 2, y2), 14f, Salt.soft); return }
    val one = ((VA far s) * k).toFloat(); val two = ((s far VB) * k).toFloat(); drawLine(Salt.red, Offset(x, y2), Offset(x + one, y2), 5 * d, StrokeCap.Butt); drawLine(Salt.blue, Offset(x + one, y2), Offset(x + one + two, y2), 5 * d, StrokeCap.Butt)
    drawLine(Salt.soft, Offset(end, y1 - 7 * d), Offset(end, y2 + 9 * d), 1.6f * d, StrokeCap.Round, dash(4 * d, 4 * d)); if (e > 0) { drawLine(Salt.sun.copy(alpha = 0.75f), Offset(end, y2), Offset(x + one + two, y2), 15 * d, StrokeCap.Butt); drawLine(if (one * 1.0f > APART.toFloat() * k) Salt.red else Salt.blue, Offset(end, y2), Offset(x + one + two, y2), 5 * d, StrokeCap.Butt); if (one > (APART * k).toFloat()) drawLine(Salt.blue, Offset(x + one, y2), Offset(x + one + two, y2), 5 * d, StrokeCap.Butt) }
    val t = if (e == 0.0) "+ 0 m" else "+ ${e.roundToInt()} m"; plate(set, t, Offset(end + 40 * d, y1 - 2 * d), 17f, if (e == 0.0) Salt.yes else Salt.redDark, Color.White, Rect(r.left, r.top, r.right - 6 * d, r.bottom)) }
