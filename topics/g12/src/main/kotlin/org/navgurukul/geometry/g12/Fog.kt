package org.navgurukul.geometry.g12

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Arrows
import org.navgurukul.geometry.kit.geo.rememberGeo
import kotlin.math.abs

/** The tunnel's far end is lost in fog, and so is the place from where both flags were seen. Two half-way pegs and the tape between them are left: B lies two tapes from A, the way the tape runs. */
@Composable
internal fun Fog(stage: Stage, metres: Int, next: () -> Unit) { val land = remember { Lost.make(stage.rng) }; var flag by remember { mutableStateOf<P?>(null) }; var said by remember { mutableStateOf<Lost.Miss?>(null) }; var clear by remember { mutableStateOf(false) }; var misses by remember { mutableIntStateOf(0) }; var arrows by remember { mutableStateOf(false) }; val lift by rememberRun(clear, stage.still, 1500); val sounds = LocalSounds.current; val set = rememberGeo(); val seen = clear && lift >= 1f
    fun put(p: P) { if (!clear) { flag = p; said = null } }
    fun judge(near: Double) { val at = flag ?: return; val long = land.b.len; if (abs(norm(at.dir - land.b.dir + 180) - 180) < 15) stage.estimated(Sense.LENGTH, at.len, long); if ((at far land.b) <= maxOf(near, minOf(stage.slack(Sense.LENGTH, long), 0.10 * long))) { clear = true; flag = land.b; sounds.good() } else { said = land.miss(at); misses++; sounds.thud() }; arrows = false }
    val near = remember { doubleArrayOf(4.0) } // 14 dp, in steps of the map
    val say = when { seen -> "'Two tapes' from A, the same way as the tape: there is B."; clear -> "The fog lifts…"; said == Lost.Miss.WAY -> "AB must run the 'same way' as the tape between the pegs."; said == Lost.Miss.SHORT -> "Too near. AB is as long as 'two tapes' from peg to peg."; said == Lost.Miss.LONG -> "Too far. AB is as long as 'two tapes' from peg to peg."; flag != null -> "Is flag B 'here'? Move it until you are sure."; else -> "M and N are the 'half-way' pegs. Fog hides C and B: where is 'B'?" }
    Floor(say, Earth.grass, room = 119.dp, pad = { if (clear) { if (seen) { Bar { Slip("MN ∥ AB"); Slip("${2 * metres} = 2 × $metres") }; Go("Go on", onClick = next) } } else Bar { Go("B is here", flag != null && said == null) { judge(near[0]) }; if (misses >= 3) Pick("Show me") { flag = land.b; said = null; clear = true; sounds.pop() } } }) {
        val u = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val plot = remember(w, h) { plotIn(Rect(0f, 20 * u, w, h), listOf(land.a, land.b, land.c), 40 * u) }; val grab = remember { arrayOf(Offset.Zero) }; near[0] = plot.back(Offset(14 * u, 0f)) far plot.back(Offset.Zero)
        /* Counted in tenths of the way, for someone who hears it. */ fun place(p: P) = "${tidy(abs(p.x) / 10)} to the ${if (p.x < 0) "left" else "right"} and ${tidy(abs(p.y) / 10)} ${if (p.y < 0) "down" else "up"}"
        val (a, b, c, m) = remember(plot) { listOf(land.a, land.b, land.c, land.m).map(plot::at) }; val n = plot.at(land.n)
        Backdrop(plot) { meadow(u) }
        // The fog lies everywhere but round A and the tape, so it does not say where B is. It fades as one layer.
        if (!seen) Canvas(Modifier.fillMaxSize().clipToBounds().graphicsLayer { alpha = 1 - ease(lift) }) { val g = 30 * u; var y = 0f; while (y < size.height + g) { var x = if ((y / g).toInt() % 2 == 0) 0f else g / 2; while (x < size.width + g) { val o = Offset(x, y); val far = minOf((o - a).getDistance() - 30 * u, gapTo(o, a, m) - 22 * u, gapTo(o, m, n) - 34 * u); if (far > 0) drawCircle(Color(0xFFF1F5F2).copy(alpha = 0.34f * (far / (40 * u)).coerceAtMost(1f)), 34 * u, o); x += g }; y += g } }
        Canvas(Modifier.fillMaxSize().testTag("fog").semantics { contentDescription = "A map in fog. Counting from flag A, peg M is ${place(land.m)}, and peg N is ${place(land.n)}. " + (flag?.let { "Flag B is ${place(it)}." } ?: "Flag B is not there yet.") }.finger(
            onDown = { at -> grab[0] = flag?.let { plot.at(it) }?.takeIf { near(it - Offset(0f, 12 * u), at, 42 * u) }?.let { it - at } ?: Offset.Zero; !clear }, onMove = { at, _ -> put(plot.back(at + grab[0])) },
            onUp = { at, tapped -> if (tapped && !clear) { if (flag?.let { near(plot.at(it) - Offset(0f, 12 * u), at, 28 * u) } == true) arrows = !arrows else { put(plot.back(at)); sounds.pop() } } })) {
            dashed(a, if (seen) c else m, u, Earth.sight, 2.4f); if (seen) dashed(b, c, u, Earth.sight, 2.4f); tunnelTo(a, b, u, lift)
            flag?.let { val o = plot.at(it); if (!clear) { dashed(a, o, u, if (said != null) Hue.bad else Hue.ink, 2.6f); if (said == Lost.Miss.SHORT || said == Lost.Miss.LONG) { val way = (o - a) / (o - a).getDistance(); val t = (n - m).getDistance(); tape(a, a + way * t, u, 0.85f); tape(a + way * t, a + way * (2 * t), u, 0.85f) } else if (said == Lost.Miss.WAY) { heads(a, o, 1, u, Hue.bad); heads(m, n, 1, u, Hue.leaf, 0.7f) } } }
            tape(m, n, u); if (clear) { val g = part(lift, 0.35f, 0.9f); if (g > 0f) { val half = (a + b) / 2f; tape(mix(m, a, g), mix(n, half, g), u); tape(mix(m, half, g), mix(n, b, g), u) } }; peg(m, u); peg(n, u); stamp(set, "$metres m", (m + n) / 2f + Offset(0f, 19 * u), u, Hue.word)
            stamp(set, "M", m + Offset(-19 * u, 2 * u), u, size = 13f); stamp(set, "N", n + Offset(19 * u, 2 * u), u, size = 13f); if (seen) { strokes(c, m, 1, u, Hue.one); strokes(m, a, 1, u, Hue.one); strokes(c, n, 2, u, Hue.two); strokes(n, b, 2, u, Hue.two); stamp(set, "${2 * metres} m", (a + b) / 2f - Offset(0f, 20 * u), u, Hue.two); walker(c, u); stamp(set, "C", c + Offset(0f, 23 * u), u, size = 14f) }
            flag(set, a, "A", u, Hue.bad); flag?.let { flag(set, plot.at(it), "B", u, Hue.cobalt, left = true) } }
        if (!clear) { val f = flag; QuietSpot(if (f == null) "Put flag B on the map" else "Flag B", if (f == null) Offset(w * 0.7f, h * 0.2f) else plot.at(f)) { if (f == null) put(plot.back(Offset(w * 0.7f, h * 0.2f))); arrows = !arrows }; if (f != null && arrows) Arrows("Flag B", Modifier.align(Alignment.BottomStart)) { x, y -> put(plot.back(plot.at(f) + Offset(x * 8f, y * -8f) * u)) } } } }
/** The line of the tunnel, as far as it has come out of the fog. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.tunnelTo(a: Offset, b: Offset, u: Float, t: Float) { if (t > 0f) tunnel(a, mix(a, b, part(t, 0.1f, 0.7f)), u, false) }
