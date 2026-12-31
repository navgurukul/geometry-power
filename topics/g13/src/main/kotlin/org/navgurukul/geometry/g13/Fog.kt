package org.navgurukul.geometry.g13

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// The trip for someone who has been round before: fog lies on the last corner. No shore shows how far to swing the bow there, only the turns the boat has made already.

/** An island for the fog: one bay, and long shores on both sides of the last corner, which is corner 0. */
internal fun fogShores(stage: Stage): List<P> { val all = List(14) { bayShores(stage) }; return all.maxBy { p -> min(p[0] far p[1], 0.8 * (p[4] far p[0])) } }
/** The bow goes round in steps of this many degrees, and every turn of the island is a whole number of them. */
internal const val NOTCH = 5
/** Where the bow points for a finger in direction [dir] from the corner, when the boat came in direction [from]: 0 to 175, in whole notches. The finger's own place counts, so a slow one gets there too. */
internal fun notched(dir: Double, from: Double): Int { var a = half(dir - from); if (a < -100) a += 360; return ((a.coerceIn(0.0, 175.0) / NOTCH).roundToInt() * NOTCH) }

@Composable
internal fun FogRound(stage: Stage, next: (String) -> Unit) { val ps = remember { fogShores(stage) }; val shown = remember { wholeTurns(ps) }; val growth = remember { Growth(ps, 4) }; val told = remember { listOf(1, 2, 3, 4).map { shown[it] } }; val truth = shown[0]
    var swing by remember { mutableIntStateOf(0) }; var sent by remember { mutableStateOf<Int?>(null) }; var misses by remember { mutableIntStateOf(0) }; var run by remember { mutableDoubleStateOf(0.0) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake()
    val right = sent == truth; val gone = sent != null && run >= 1; val came = remember { (ps[0] - ps[4]).dir }; val home = right && gone
    val time = rememberFrames(!stage.still, awake) { dt -> if (sent != null && run < 1) { awake.stir(); run = min(1.0, run + dt / 1.6); if (run >= 1) { if (sent == truth) sounds.good() else sounds.thud() } } }
    /** The bow at [a] degrees. A boat that lost its way is back at the corner. */
    fun to(a: Int) { if (sent != null && (right || !gone)) return; val b = a.coerceIn(0, 175); if (sent != null) { sent = null; run = 0.0 }; if (b != swing) { swing = b; buzz(); awake.stir() } }
    fun sail() { if (swing == 0 || sent != null) return; sent = swing; awake.stir(); if (swing != truth) misses++; if (stage.still) { run = 1.0; if (swing == truth) sounds.good() else sounds.thud() } else run = 0.0 }
    val say = when { home -> "Home, facing as it 'began'. All its turns make one full turn."; sent != null && !gone -> "It sails on into the fog."; misses >= 2 -> "Once round is '360°' in all. It had turned ${told.sum()}° before the fog."; gone -> "It lost its way. Home again, it must face as it 'began'."; misses == 1 -> "All its turns must make one 'full' turn."; swing == 0 -> "Fog hides the last corner. How far must the boat 'turn' there?"; else -> "Swing on, then sail. Home again, it must face as it 'began'." }
    Deck(say, Ground.SEA, backdrop = { waves(time.value, density) }, pad = { Sum(added(told) + (if (swing == 0) " + ?" else " + $swing°") + if (home) " = 360°" else ""); if (home) Go("Go on") { next(added(told + truth) + " = 360°") } else Bar { Hold("Back 5°", "Swing the bow 5 degrees back") { to(swing - NOTCH) }; Hold("Swing 5°", "Swing the bow 5 degrees") { to(swing + NOTCH) }; Go("Sail on", swing > 0 && sent == null) { sail() } } }) {
        Sea { v -> val set = rememberGeo()
            val bank = remember(v.c, v.u) { bankOf(v.at(ps[0]), v.at(ps[1]), v.at(ps[4]), v.u) }
            // The land and the foam that is laid stay as they are: they have a layer of their own.
            Canvas(Modifier.fillMaxSize().graphicsLayer { }) { val u = v.u; island(ps, growth, u, at = v::at); fans(ps, shown, FOAM.toFloat() * u, u, set, only = { it > 0 }, at = v::at) }
            Canvas(Modifier.fillMaxSize().graphicsLayer { }.testTag("fog").wakes(awake).semantics { contentDescription = if (home) "The fog is gone. The boat is home" else "An island with 5 corners, seen from above. Fog lies over the last corner. The bow is swung $swing degrees" }
                .finger(onDown = { o -> val on = (sent == null || gone && !right) && near(o, v.at(ps[0]), 105 * v.u); if (on) { val p = v.back(o) - ps[0]; if (p.len > 30) to(notched(p.dir, came)) }; on }, onMove = { o, _ -> val p = v.back(o) - ps[0]; if (p.len > 9) to(notched(p.dir, came)) })) { val u = v.u; val t = time.value; val g = ease(run.toFloat()); val clear = if (right) part(run.toFloat(), 0f, 0.6f) else 0f; val out = (ps[1] - ps[0]); val ts = came + swing
                mist(bank, u, 1 - clear, t)
                val c = v.at(ps[0]); if (g < 0.05f || right) { drawLine(Hue.ink, c, c + ray(came) * (58 * u), 2 * u, StrokeCap.Round, dashes(u)); foam(c, came, swing.toDouble(), FOAM.toFloat() * u, u); if (swing >= 10) stamp(set, "$swing°", c + ray(came + swing / 2.0) * ((FOAM.toFloat() + 14) * u), u, size = 15f) else if (swing == 0) stamp(set, "?", c + ray(came + 45) * (60 * u), u, Hue.coral, size = 21f, ring = Hue.coral) }
                val far = if (right) out.len / 2 else 92.0; val at = ps[0] + P.polar(far * g, ts) + P.polar(12.0, ts - 90); boat(v.at(at), ts, u, wake = if (g > 0.05f && g < 0.95f) 0.8f else 0f, halo = if (home) 0f else 0.7f)
                if (swing == 0 && sent == null) { val r = 58 * u; val p = 0.5f + 0.5f * kotlin.math.sin(t * 4); val e = c + ray(came - 60 + 24 * p) * r; arrowTo(e - ray(came + 30) * (18 * u), e + ray(came + 30) * (10 * u), u, Hue.coral) } } } } }

/** Where the fog lies: from a little before the corner [c] to near the end of the next shore [b]; [a] is where the last shore begins. */
private fun bankOf(c: Offset, b: Offset, a: Offset, u: Float): List<Offset> { val on = (b - c); val l = max(1f, on.getDistance()); val d = on / l; val back = (a - c).let { it / max(1f, it.getDistance()) }; val end = l - 34 * u; val spots = ArrayList<Offset>(); var x = 0f; while (x < end) { spots += c + d * x; x += 22 * u }; spots += c + d * max(0f, end); spots += c + back * (24 * u)
    // Wide out to sea as well, so that the bank does not point along the shore it hides.
    val sea = Offset(-d.y, d.x) * (30 * u); spots += c + sea * 1.1f + back * (6 * u); spots += c + d * (l * 0.22f) + sea * 1.5f; spots += c + d * (l * 0.5f) + sea * 1.15f; return spots }
/** The bank of fog; [k] is how thick it still lies. */
private fun DrawScope.mist(spots: List<Offset>, u: Float, k: Float, t: Float) { if (k <= 0.01f) return
    for (pass in 0..1) for ((i, p) in spots.withIndex()) { val sway = Offset(3 * u * kotlin.math.sin(t * 0.7f + i * 1.7f), 2 * u * kotlin.math.sin(t * 0.5f + i)); if (pass == 0) drawCircle(Color(0xFFCFE3E8).copy(alpha = 0.55f * k), 41 * u, p + sway) else { drawCircle(Color(0xFFEAF4F6).copy(alpha = k), 32 * u, p + sway * 0.5f); drawCircle(Color.White.copy(alpha = 0.6f * k), 13 * u, p + sway + Offset(-8 * u, -9 * u)) } } }
