package org.navgurukul.geometry.g05

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.MathKeys
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.GeoSetter
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** How a picture is to lie: the way the crossing line runs, how much smaller it is drawn, and how many lines that have nothing to do with the question lie about. */
internal class Lie(val b: Double, val shrink: Float, val extras: Int) {
    fun look(t1: Double, t2: Double = t1, marked: Boolean = true, more: Int = 0) = lookOf(b, t1, t2, marked, extras + more).let { if (shrink < 1f) it.with("small", ((1 - shrink) / 0.3).toDouble()) else it }
}
internal fun Stage.lie(t1: Double, t2: Double = t1, most: Double = 60.0, room: Boolean = true): Lie { val k = pose(); val b = bearing(t1, t2, most); return Lie(b, if (room) (1 - 0.3 * k.small).toFloat() else 1f, if (room) min(2, k.extras) else 0) }

/** One line of a picture: it crosses the road [s] metres up from the middle and reads [t]. [left] and [right]: how many dp of it are drawn, or null when it runs out of sight. */
internal class Lane(val s: Double, val t: Double, val left: Float? = null, val right: Float? = null, val promised: Boolean = false, val lit: Float = 0f)
/** A corner with a number, or with a question mark. */
internal class Lamp(val lane: Int, val place: Place, val text: String, val ask: Boolean = false)

/** Lines over a crossing one, with their lit corners. [show] fades the corners and marks. */
internal fun DrawScope.land(skin: Skin, v: View, b: Double, lanes: List<Lane>, lamps: List<Lamp>, u: Float, set: GeoSetter, thin: Float = 1f, show: Float = 1f, others: List<Pair<P, Double>> = emptyList(), size: Float = 19f) { val plot = v.plot(this.size)
    fun at(l: Lane) = plot.at(P.polar(l.s, b))
    for (k in lamps) { val l = lanes[k.lane]; fan(at(l), b + k.place.from(l.t), k.place.by(l.t), arc(k.place.by(l.t), u), k.place.kind, u, if (k.ask) Dawn.gap else if (skin.dark) Color(0xFFFFE08A) else Dawn.kind(k.place.kind), show, k.place.kind == 1 && !k.ask) }
    for ((p, d) in others) lane(Skin.LANES, plot.at(p), d, u, thin = 0.8f, alpha = if (skin.dark) 0.35f else 0f).also { if (!skin.dark) within(plot.at(p), ray(d))?.let { (x, y) -> drawLine(Dawn.ink.copy(alpha = 0.28f * show), plot.at(p) + ray(d) * x, plot.at(p) + ray(d) * y, 2.4f * u) } }
    for (l in lanes) lane(skin, at(l), b + l.t, u, l.left?.times(u), l.right?.times(u), thin, lit = l.lit)
    crossing(skin, plot.at(P.O), b, u, thin)
    for (l in lanes) if (l.promised && show > 0f) { val s = lamps.filter { lanes[it.lane] === l }.map { it.place.left }.let { h -> if (h.any { !it }) 1f else -1f }; promise(perch(at(l), b + l.t, s * 66 * u, u), b + l.t, u, skin, show) }
    if (show > 0f) for (k in lamps) { val l = lanes[k.lane]; val deg = k.place.by(l.t); val far = seat(deg, u, 25f, 48f, 104f); val d = ray(b + k.place.middle(l.t)); val near = arc(deg, u) + 2 * u
        // A number that has to stand far out in a narrow corner is tied to it.
        if (far - 17 * u > near + 4 * u) drawLine((if (k.ask) Dawn.gap else if (skin.dark) Color(0xFFFFE08A) else Dawn.kind(k.place.kind)).copy(alpha = 0.8f * show), at(l) + d * near, at(l) + d * (far - 12 * u), 2f * u, StrokeCap.Round)
        plate(set, k.text, at(l) + d * far, size, if (k.ask) Color.White else if (k.place.kind == 0) Color(0xFFE4F6F4) else Color(0xFFFFE9DF), if (k.ask) Dawn.gap else Dawn.kind(k.place.kind), if (k.ask) Dawn.gap else Dawn.ink, show) } }

/** The keeper holding the corner [from] of a line that reads [t], at a point of the road; [k1] and [k2] below 0 push its arms through to the other side. */
internal fun DrawScope.carried(at: Offset, b: Double, from: Place, t: Double, u: Float, k1: Float = 1f, k2: Float = 1f, alpha: Float = 1f, long: Float = 62f) = keeper(at, b + if (from.ahead) 0.0 else 180.0, b + t + if (from.left) 0.0 else 180.0, u, long, k1, k2, alpha)

/** Near by, and from high up where one sees whether the lines meet. */
internal class Seeing(val near: View, val far: View, val meets: Meeting?, val real: P?) { fun at(z: Float) = View.fly(near, far, z) }
internal fun sight(b: Double, s1: Double, t1: Double, s2: Double, t2: Double, size: Size, u: Float, apart: Float = 172f): Seeing { val k = min(apart * u, size.height * 0.5f) / abs(s2 - s1).toFloat(); val near = View(P.polar((s1 + s2) / 2, b), k); val p = P.polar(s1, b); val q = P.polar(s2, b); val m = meeting(t1, t2, s2 - s1)
    val real = m?.let { p + P.polar(it.out * (if (it.left) 1 else -1), b + t1) }
    val far = if (real != null) View.of(listOf(p, q, real, real + (real - p) * 0.15), size, 48 * u).let { if (it.k > k * 0.8f) View((p + real) / 2.0, k * 0.8f) else it } else View(near.mid, k * 0.16f)
    return Seeing(near, far, m, real) }

/** The meeting place from high up: a ring, the corner there and how far away it is. Or, when they never meet, the same gap twice. */
internal fun DrawScope.verdict(skin: Skin, s: Seeing, v: View, b: Double, s1: Double, t1: Double, s2: Double, t2: Double, u: Float, set: GeoSetter, alpha: Float) { if (alpha <= 0f) return; val plot = v.plot(size); val p = plot.at(P.polar(s1, b)); val white = Color.White; val m = s.meets
    if (m != null && s.real != null) { val c = plot.at(s.real); val back = if (m.left) 180.0 else 0.0; bare(c, b + t1 + back, t2 - t1, min(110 * u, (c - p).getDistance() * 0.45f), u, alpha); drawCircle(Dawn.gap.copy(alpha = alpha), 22 * u, c, style = androidx.compose.ui.graphics.drawscope.Stroke(2.6f * u))
        val down = Offset(0f, 1f); plate(set, "${neat(m.deg)}°", c - down * (45 * u), 19f, Dawn.gap, Color.Transparent, white, alpha); plate(set, skin.away(m.out), mixAway(p, c, 0.5f) + down * (34 * u), 18f, alpha = alpha) }
    else { val n = ray(b + t1 + if (step(b + t1, b) > 0) 90.0 else -90.0); val gap = plot.px((s2 - s1) * kotlin.math.sin(t1 * RAD)); for (k in -1..1 step 2) { val a = p + ray(b + t1) * (k * 122 * u); val e = a + n * gap; drawLine(Dawn.gap.copy(alpha = alpha), a, e, 3f * u, StrokeCap.Round); plate(set, skin.away((s2 - s1) * kotlin.math.sin(t1 * RAD)), e + n * (24 * u), 17f, alpha = alpha) } } }
private fun mixAway(a: Offset, b: Offset, k: Float) = a + (b - a) * k

/** What has been typed, on a slip. */
@Composable internal fun Slip(value: String) = Box(Modifier.widthIn(min = 88.dp).heightIn(min = 52.dp).background(Color(0xFFFFFDF6), RoundedCornerShape(14.dp)).border(2.dp, Dawn.brass, RoundedCornerShape(14.dp)).semantics { contentDescription = if (value.isEmpty()) "Nothing written yet" else "You wrote $value degrees" }, Alignment.Center) { T(if (value.isEmpty()) "  °" else "$value°", display(25.sp, if (value.isEmpty()) Dawn.soft else Dawn.ink)) }
@Composable internal fun Digits(value: String, onValue: (String) -> Unit) = MathKeys(value, onValue, Modifier.widthIn(max = 420.dp), listOf("1 2 3 4 5", "6 7 8 9 0 del"), 3)
/** A size a corner can have, or null: then nothing is asked or marked yet. */
internal fun size(typed: String) = typed.toIntOrNull()?.takeIf { it in 1..179 }
