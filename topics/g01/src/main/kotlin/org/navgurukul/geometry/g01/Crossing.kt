package org.navgurukul.geometry.g01

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Way 3 for someone who already knows that a stall on the way is free: one stall for two walks. Every place that adds as much to a walk lies on
 * a ring round it; when both rings lie flat, the stall is on both segments, and there is one such place. Then one walk ends sooner, and no place is left:
 * the line through its ends still gets to the other walk, the segment does not.
 */
@Composable
internal fun Crossing(stage: Stage, onNext: () -> Unit) { val dp = LocalDensity.current.density; val set = rememberGeo(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val w = remember { Make.twoWalks(stage.rng) }; val deg = remember { slant(stage.pose(), stage.rng) }
    // 0: a stall for both. 1: the second walk ends at E; is there a place? 2: there is none. 3: the stall in the row beyond E.
    var step by remember { mutableIntStateOf(0) }; var at by remember { mutableStateOf<P?>(null) }; var holding by remember { mutableStateOf(false) }; var tries by remember { mutableIntStateOf(0) }; var said by remember { mutableStateOf(false) }; val run = rememberGlide(); val grip = remember { doubleArrayOf(38.0) }
    val late = step > 0; val (c, d) = w.ends(late); val e = if (late) "E" else "D"; val s = at; val sum = s?.let { w.adds(it, late) }; val one = sum?.first ?: 0.0; val two = sum?.second ?: 0.0; val both = sum != null && one == 0.0 && two == 0.0; val met = step == 3 && s == P.O
    val live = step == 0 && !both || step == 1 || step == 3 && !met
    fun land(p: P) { val was = at?.let { w.adds(it, late) }; val n = w.settle(p, grip[0], late, step == 3); at = n; val now = w.adds(n, late); if (now.first == 0.0 && was?.first != 0.0 || now.second == 0.0 && was?.second != 0.0) { buzz(); sounds.pop() } }
    fun rest() { val p = at ?: return; tries++; val now = w.adds(p, late); if (step == 0 && now.first == 0.0 && now.second == 0.0 || step == 3 && p == P.O) sounds.good() }
    val m1 = "${one.roundToInt()} m"; val m2 = "${two.roundToInt()} m"
    val say = when {
        step == 2 -> "No place can: 'segment' CE stops too soon. 'Line' CE runs on to walk AB."
        met -> "It is ${w.short} m past E, and adds ${2 * w.short} m: they go there 'and back'."
        step == 3 -> "Now put the stall where 'line' CE meets walk AB."
        s == null -> "Place one tea stall that adds 'nothing' to both walks: A to B, and C to D."
        both -> "Free for both, and only 'here': the two segments cross just once."
        one == 0.0 -> "'Nothing' added to walk AB, but walk C$e is $m2 longer."
        two == 0.0 -> "'Nothing' added to walk C$e, but walk AB is $m1 longer."
        step == 1 -> "Walk AB is $m1 longer, and walk CE is $m2 longer."
        else -> "Any place on a ring adds the 'same'. Drag until both rings lie 'flat'." }
    Place(if (step == 1 && tries == 0) (if (said) "Then put the stall there, so that both rings lie 'flat'." else "Now that walk ends at E. Can one stall still add 'nothing' to both?") else say, if (step == 1 && tries > 0) "Is there a place that is free for both?" else null, Land.FIELDS, pad = { when (step) {
        0 -> Go("End one walk sooner", both && !holding) { step = 1; tries = 0; sounds.thud() }
        // Both answers are there: whoever says yes is asked to show it, and finds that no ring will lie down for both.
        1 -> Bar { Tag("One place can", said && tries == 0) { said = true; tries = 0; sounds.pop() }; Tag("No place can") { step = 2; sounds.good(); run.to(1f, 1100) } }
        2 -> Go("Go past E", !run.busy) { at = null; step = 3 }
        else -> Go("Next", met && !holding) { onNext() } } }) { size -> val low = 84 * dp; val map = Rect(0f, 0f, size.width, size.height - low); val fit = remember(size) { Fit.of(listOf(w.a, w.b, w.c, w.d), map, 38 * dp, deg, 236 * dp / 900) }; grip[0] = 11.0 * dp / fit.k; val patches = remember(map) { Patches(map, dp) }
        val roofs = remember(fit) { listOf(w.a, w.b, w.c, w.d, w.e).mapIndexed { i, p -> Roofs(fit.at(p), 4 + 5 * i, dp).all } }
        fun keep(o: Offset) = Offset(o.x.coerceIn(20 * dp, map.right - 20 * dp), o.y.coerceIn(16 * dp, map.bottom - 14 * dp))
        Canvas(Modifier.fillMaxSize().testTag("walks").semantics { shows(w to fit); contentDescription = "Two walks: A to B, and C to $e." + if (s == null) "" else " By the stall, A to B is ${if (one == 0.0) "no" else m1} longer and C to $e is ${if (two == 0.0) "no" else m2} longer." }.fingerFor(step, onDown = { o -> (live && map.contains(o)).also { if (it) holding = true } }, onMove = { o, _ -> if (at != null) land(fit.back(keep(o))) }, onUp = { o, tapped -> holding = false; if (live && (tapped || at == null)) land(fit.back(keep(o))); rest() })) {
            drawLand(patches); val pa = fit.at(w.a); val pb = fit.at(w.b); val pc = fit.at(c); val pd = fit.at(d); val x = fit.at(P.O)
            if (s != null && step < 2) clipRect(map.left, map.top, map.right, map.bottom) { if (one > 0) ring(fit, w.a, w.b, one, Salt.redDark); if (two > 0) ring(fit, c, d, two, Salt.blueDark) }
            // The straight ways show themselves when a walk is free, or after a few tries, or when they are what is talked about.
            if (s != null && (one == 0.0 || tries > 3) || step >= 2) thin(pa, pb, Salt.redDark, 2.4f * dp); if (s != null && (two == 0.0 || tries > 3) || step >= 2) thin(pc, pd, Salt.blueDark, 2.4f * dp)
            if (step >= 2) { val u = (pd - pc).unit(); val f = mix(pd, x + u * (46 * dp), if (step == 2) run.at else 1f); thin(pd, f, Salt.blueDark, 2.4f * dp, true); head(f, u, Salt.blueDark, 12 * dp); if (run.at > 0.9f && !met) drawCircle(Salt.sunDark, 12 * dp, x, style = Stroke(2.5f * dp)) }
            if (s != null && step != 2) { val q = fit.at(s); for ((a, b, blue) in listOf(Triple(pa, pb, false), Triple(pc, pd, true))) for (z in listOf(a, b)) if (blue) cord(z, q, 5 * dp, Salt.blue, Salt.blueDark, Color(0xFFA9C2EC)) else cord(z, q, 5 * dp, Salt.red, Salt.redDark, Color(0xFFF2A79C)) }
            for (i in 0..4) if (i != (if (late) 3 else 4)) drawRoofs(roofs[i])
            peg(set, pa, "A", 14 * dp, Salt.red); peg(set, pb, "B", 14 * dp, Salt.red); peg(set, pc, "C", 14 * dp, Salt.blue); peg(set, pd, e, 14 * dp, Salt.blue)
            if (s != null && step != 2) { val q = fit.at(s); if (holding) drawCircle(Salt.sun.copy(alpha = 0.4f), 30 * dp, q); if (both || met) drawCircle(Salt.sun, 22 * dp, q, style = Stroke(4 * dp)); stall(q, 14 * dp) }
            sums(set, Rect(14 * dp, size.height - low + 4 * dp, size.width - 14 * dp, size.height), listOf("A to B", "C to $e"), listOf(w.a far w.b, c far d), if (s == null || step == 2) null else listOf(one, two)) }
        // For whoever cannot point: places by number, so that no name tells which is the free one.
        if (live) Here { val u = (w.d - w.c).unit; val aside = (P(if (u.x > 0) -1.0 else 1.0, 0.0) + u).unit * 190.0; for ((i, p) in listOf(P(w.b.x * 0.5, 0.0), aside, P.O, u * -330.0, -aside).withIndex()) Hush("Place ${i + 1}", fit.at(p)) { land(p); rest() } } } }

/** Every place that adds [e] metres to the walk from [p] to [q]: a ring that lies down on the segment as [e] goes to nothing. */
private fun DrawScope.ring(fit: Fit, p: P, q: P, e: Double, color: Color) { val a = ((p far q) + e) / 2; val c = (p far q) / 2; val b = sqrt(a * a - c * c); val o = fit.at(mid(p, q)); val z = Size((2 * a * fit.k).toFloat(), (2 * b * fit.k).toFloat())
    rotate(-(fit.deg + (q - p).dir).toFloat(), o) { drawOval(color.copy(alpha = 0.07f), o - Offset(z.width / 2, z.height / 2), z); drawOval(color.copy(alpha = 0.6f), o - Offset(z.width / 2, z.height / 2), z, style = Stroke(1.8f * density, pathEffect = dash(7 * density, 6 * density))) } }

/** Both walks pulled flat, to one scale: how long each is, and what the stall adds. */
private fun DrawScope.sums(set: GeoSetter, r: Rect, names: List<String>, long: List<Double>, more: List<Double>?) { val d = density; drawRoundRect(Color.White.copy(alpha = 0.88f), r.topLeft, r.size, CornerRadius(14 * d)); val st = sans((15 / fontScale).sp, Salt.ink, FontWeight.Bold); val x = r.left + 74 * d; val wide = r.right - 88 * d - x; val k = min(wide * 0.7f / long.max().toFloat(), wide / (0..1).maxOf { long[it] + (more?.get(it) ?: 0.0) }.toFloat())
    for (i in 0..1) { val y = r.top + r.height * (0.28f + 0.44f * i); val c = if (i == 0) Salt.red else Salt.blue; val end = x + (long[i] * k).toFloat(); geo(set, names[i], Offset(r.left + 38 * d, y), st); drawLine(c, Offset(x, y), Offset(end, y), 6 * d, StrokeCap.Butt); drawLine(Salt.soft, Offset(end, y - 8 * d), Offset(end, y + 8 * d), 1.6f * d)
        if (more != null) { val e = more[i]; if (e > 0) { val f = end + max((e * k).toFloat(), 2 * d); drawLine(Salt.sun, Offset(end, y), Offset(f, y), 14 * d, StrokeCap.Butt); drawLine(c, Offset(end, y), Offset(f, y), 6 * d, StrokeCap.Butt) }; geo(set, if (e == 0.0) "+ 0 m" else "+ ${e.roundToInt()} m", Offset(r.right - 42 * d, y), sans((16 / fontScale).sp, if (e == 0.0) Salt.yes else Salt.redDark, FontWeight.Bold)) } else geo(set, "+ ?", Offset(r.right - 42 * d, y), sans((16 / fontScale).sp, Salt.soft, FontWeight.Bold)) } }
