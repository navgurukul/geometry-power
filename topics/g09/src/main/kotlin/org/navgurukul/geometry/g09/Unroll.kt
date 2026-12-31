package org.navgurukul.geometry.g09

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.min

/** Why two sides beat the third, without measuring: CB swings round C until it runs straight on from AC, and then two corners decide it. The first task for someone who comes back to "Nobody beats a straight line". */
@Composable internal fun UnrollProof(stage: Stage, onDone: () -> Unit) { val f = remember { Unrolled(9.0, 6.0 + stage.rng.nextInt(0, 5) / 5.0, 58.0 + stage.rng.nextInt(0, 14)) }; val lean = remember { stage.rng.nextInt(-14, 15).toDouble() }; var t by remember { mutableFloatStateOf(0f) }; var go by remember { mutableStateOf(false) }; var part by remember { mutableIntStateOf(0) }; var note by remember { mutableStateOf("") }; val sounds = LocalSounds.current; val set = rememberGeo()
    rememberFrames(go && t < 1f) { t = if (stage.still) 1f else min(1f, t + it / 0.8f); if (t >= 1f) { go = false; if (part == 0) part = 1; sounds.pop() } }
    val say = when (part) { 0 -> "Is AC + CB longer than AB? Swing CB round C, 'straight' on from AC."; 1 -> note.ifEmpty { "CD is the same stick as CB. Which corner is 'equal' to corner D?" }; 2 -> note.ifEmpty { "In triangle ABD, the corner at B is 'wider' than D. Which is longer?" }; else -> "AD faces the wider corner, so it 'beats' AB. And AD is AC + CB." }
    fun side(ad: Boolean) { if (ad) { part = 3; note = ""; sounds.good() } else { note = "AB faces D, the 'smaller' corner. Which side faces B?"; sounds.thud() } }
    Place(say, Hue.sheet, high = pad(1), pad = { when (part) { 0 -> Go("Swing it", !go) { go = true }; 1 -> Sum("∠D = ?"); 2 -> { Sum("∠ABD > ∠D"); Bar { Tab("AB", wide = 74.dp) { side(false) }; Tab("AD", wide = 74.dp) { side(true) } } }; else -> { Bar { Sum("AD > AB"); Sum("AC + CB > AB") }; Go("Go on", onClick = onDone) } } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val turn = { p: P -> spin(p, P.O, lean) }; val plot = remember(w, h) { plotIn(listOf(f.a, f.b, f.c, f.d).map(turn), Rect(0f, 0f, w, h), 40 * d) }; fun px(p: P) = plot.at(turn(p))
        val a = px(f.a); val b = px(f.b); val c = px(f.c); val dd = px(f.d); val tip = px(f.on(t.toDouble()))
        fun wedge(v: Offset, p: Offset, q: Offset) = v + unit(unit(p - v) + unit(q - v)) * (38 * d)
        val spots = listOf("The corner C B D" to wedge(b, c, dd), "The corner A B C" to wedge(b, a, c), "The corner at A" to wedge(a, b, c))
        fun pick(i: Int) { if (part != 1) return; if (i == 0) { part = 2; note = ""; sounds.good() } else { note = if (i == 1) "That corner was there before. Look 'inside' triangle CBD." else "A is not in triangle CBD. Look where the stick 'swung'."; sounds.thud() } }
        /** Finger to figure: undo the plot, then the lean. */
        fun back(o: Offset): P = spin(plot.back(o), P.O, -lean)
        Canvas(Modifier.fillMaxSize().testTag("unroll").semantics { contentDescription = "Triangle ABC." + if (part > 0) " CB has swung round C to CD, so A, C and D lie in one straight line." else "" }.finger(onDown = { p -> part == 1 || part == 0 && !go && (p - tip).getDistance() < 46 * d }, onMove = { p, _ -> if (part == 0) t = f.back(back(p)).toFloat().let { if (it > 1.5f || it < 0f) (if (t > 0.5f) 1f else 0f) else it.coerceAtMost(1f) } }, onUp = { p, tapped -> if (part == 0) { if (tapped || t > 0.45f) go = true else t = 0f } else if (tapped) spots.indices.minBy { (spots[it].second - p).getDistance() }.takeIf { (spots[it].second - p).getDistance() < 34 * d }?.let { pick(it) } })) { val u = density
            drawPath(pathOf(listOf(a, b, c)), Color.White.copy(alpha = 0.75f)); if (part >= 1) drawPath(pathOf(listOf(c, b, dd)), Hue.brass.copy(alpha = 0.18f)); if (part == 0 && t > 0.02f) { val r = (b - c).getDistance(); chalkArc(c, r, dir(c, b), dir(c, b) + shortWay(dir(c, b), dir(c, tip)), u, Hue.pale) }
            if (part >= 2) arcAt(listOf(b, a, dd), 0, u, Hue.tomato.copy(alpha = 0.22f), 44f); if (part >= 1) arcAt(listOf(dd, c, b), 0, u, Hue.brass.copy(alpha = 0.65f), 30f); if (part >= 2) arcAt(listOf(b, c, dd), 0, u, Hue.brass.copy(alpha = 0.65f), 30f)
            drawLine(if (part >= 3) Hue.tealDeep else Hue.ink, a, b, (if (part >= 3) 6 else 4) * u, StrokeCap.Round); if (part >= 1) drawLine(Hue.pale, b, dd, 2.4f * u, StrokeCap.Round, dots(6 * u, 6 * u)); drawLine(Hue.brassDeep.copy(alpha = if (part == 0 && t > 0.02f) 0.25f else 1f), c, b, 4 * u, StrokeCap.Round); drawLine(Hue.tomatoDeep, a, c, 5 * u, StrokeCap.Round); if (t > 0.02f) drawLine(Hue.brassDeep, c, tip, 5 * u, StrokeCap.Round)
            // One stroke across each of the two sides that are one stick.
            if (part >= 1) for (e in arrayOf(b, dd)) { val m = (c + e) / 2f; val n = upper(c, e) * (7 * u); drawLine(Hue.ink, m - n, m + n, 2.6f * u, StrokeCap.Round) }
            drawCircle(Hue.ink, 5 * u, a); drawCircle(Hue.ink, 5 * u, c); drawCircle(Hue.ink, 5 * u, b); if (part == 0 && !go) grip(tip, u, Hue.brassDeep)
            if (part == 1) for (s in spots) { drawCircle(Color.White.copy(alpha = 0.9f), 9 * u, s.second); drawCircle(Ella.purple, 9 * u, s.second, style = Stroke(2.4f * u)) }
            val mid = (a + b + c) / 3f; stamp(set, "A", a + unit(a - mid) * (21 * u), u, ground = Color.Transparent, size = 20f); stamp(set, "B", b + unit(b - mid) * ((if (part == 0 && t < 0.05f) 32 else 21) * u), u, ground = Color.Transparent, size = 20f); stamp(set, "C", c + unit(c - b) * (22 * u), u, ground = Color.Transparent, size = 20f); if (part > 0) stamp(set, "D", dd + unit(dd - a) * (20 * u), u, ground = Color.Transparent, size = 20f) }
        if (part == 0 && !go) QuietSpot("The end of side C B, swing it", tip) { go = true }
        if (part == 1) for (s in spots.indices) QuietSpot(spots[s].first, spots[s].second) { pick(s) } } }
/** Which way [b] lies from [a], in degrees anticlockwise from the right. */
private fun dir(a: Offset, b: Offset) = Math.toDegrees(kotlin.math.atan2(a.y - b.y, b.x - a.x).toDouble())
