package org.navgurukul.geometry.g08

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.inCorner
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.sans

// Proof of learning: a flight told only in words, and a star of five lines. No glass, no gap, no colours to lean on.

private val PLAIN = SolidColor(Color(0xFFF7F6F1)); private val INK = Color(0xFF23262B); private val PENCIL = Color(0xFF8A8F98)

@Composable
internal fun ProveIt(stage: Stage) { var star by remember { mutableStateOf(false) }; if (!star) Drone(stage) { star = true } else FiveTips(stage) { stage.done(it) } }

@Composable
private fun Drone(stage: Stage, next: () -> Unit) { val f = remember { Flight.make(stage.rng) }; var typed by remember { mutableStateOf("") }; var given by remember { mutableStateOf<Int?>(null) }; val sounds = LocalSounds.current; LaunchedEffect(Unit) { stage.asked() }; val n = given; val run by rememberRun(n, stage.still, 1600); val set = rememberGeo()
    val say = when { n == null -> "How big is the corner at 'home', between the first path and the last?"; n == f.home -> "Yes, '${f.home}°'. The turns lie 'outside': inside are ${f.inside1}° and ${f.inside2}°."; else -> "It is '${f.home}°'. The turns lie 'outside': inside are ${f.inside1}° and ${f.inside2}°." }
    Floor(say, PLAIN, high = TWO, pad = { if (n == null) Degrees(typed, { typed = it }, 179) { given = it; if (it == f.home) sounds.good() else sounds.thud(); stage.answered(f.q, "$it", look = Look.PLAIN, stage = 3, turned = 0.0) /* told in words: no figure to blame */ } else { Sum("180° − ${f.inside1}° − ${f.inside2}° = ${f.home}°"); Go("Go on", onClick = next) } }) {
        if (n == null) Say("A drone flies straight from home, turns left by '${f.first}°', flies straight, turns left by '${f.second}°', and flies straight home.", Modifier.align(Alignment.Center).padding(horizontal = 30.dp).widthIn(max = 420.dp), sans(21.sp, INK, FontWeight.Medium, TextAlign.Start), Hue.ruby)
        else Canvas(Modifier.fillMaxSize().semantics { contentDescription = "The flight: corners of ${f.home}, ${f.inside1} and ${f.inside2} degrees." }) { val u = density; val ps = remember2(f); val v = View.fit(ps + (ps[1] + P(60.0, 0.0)), Rect(0f, 0f, size.width, size.height), 44 * u, u * 1.6f); flight(ps, f, v, run, u, set) } } }
private fun remember2(f: Flight) = triangle(f.home, f.inside1, 200.0)
private fun DrawScope.flight(ps: List<P>, f: Flight, v: View, k: Float, u: Float, set: GeoSetter) { val at = ps.map(v::at); val s = k * 3; for (i in 0..2) { val t = (s - i).coerceIn(0f, 1f); if (t > 0) drawLine(INK, at[i], mix(at[i], at[(i + 1) % 3], t), 3 * u, StrokeCap.Round) }
    for ((i, d, turn) in listOf(Triple(1, 0.0, f.first), Triple(2, f.first.toDouble(), f.second))) if (s > i) { val c = at[i]; pencil(c, c + ray(d) * (56 * u), u, PENCIL); drawArc(PENCIL, -d.toFloat(), -turn.toFloat(), false, c - Offset(24 * u, 24 * u), androidx.compose.ui.geometry.Size(48 * u, 48 * u), style = androidx.compose.ui.graphics.drawscope.Stroke(2 * u)); stamp(set, deg(turn), c + ray(d + turn / 2.0) * (42 * u), u, PENCIL, size = 14f) }
    if (k > 0.95f) { stamp(set, deg(f.home), at[0] + ray(f.home / 2.0) * seat(f.home.toDouble(), 17 * u, 34 * u, 64 * u), u, Hue.ruby); stamp(set, deg(f.inside1), at[1] + ray(180 - f.inside1 / 2.0) * 38f * u, u, INK, size = 14f); stamp(set, deg(f.inside2), at[2] + ray(270.0 + (f.home - f.inside1) / 2.0) * 40f * u, u, INK, size = 14f) }; val p = (s.toInt()).coerceAtMost(2); val q = mix(at[p], at[(p + 1) % 3], (s - p).coerceIn(0f, 1f)); drawCircle(Hue.ruby, 7 * u, q); drawCircle(Color.White, 3 * u, q) }

@Composable
private fun FiveTips(stage: Stage, next: (org.navgurukul.geometry.kit.Keepsake) -> Unit) { val star = remember { Star.make(stage.rng) }; val ps = remember { val long = star.points.maxOf { a -> star.points.maxOf { a far it } }; val raw = star.points.map { it * (250 / long) }; raw.map(stage.pose().posing(raw, stage.rng, closed = false)) }; var typed by remember { mutableStateOf("") }; var given by remember { mutableStateOf<Int?>(null) }; val sounds = LocalSounds.current; val names = rememberNames(); LaunchedEffect(Unit) { stage.asked() }; val n = given
    val x = remember { meet(ps[2], ps[4], ps[3], ps[0])!! }; val y = remember { meet(ps[1], ps[4], ps[3], ps[0])!! }; val (fx, fy) = star.far.let { (a, b) -> b to a }
    val say = when { n == null -> "Five straight lines make this star. How big is the 'fifth' tip?"; n == star.last -> "Yes, '${star.last}°'. Its small triangle has two 'outside' corners."; else -> "It is '${star.last}°'. Its small triangle has two 'outside' corners." }
    Floor(say, PLAIN, more = if (n == null) "" else "${star.tips[0]}° + ${star.tips[2]}° = $fx°, ${star.tips[1]}° + ${star.tips[3]}° = $fy°", aside = true, high = TWO, pad = { if (n == null) Degrees(typed, { typed = it }, 179) { given = it; if (it == star.last) sounds.good() else sounds.thud(); stage.answered(star.q, "$it", stage = 3, look = Look.of(ps, closed = false), turned = 0.0) } else { Sum("180° − $fx° − $fy° = ${star.last}°"); Go("Go on") { next(Keep.filled("180° − $fx° − $fy° = ${star.last}°")) } } }) {
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = "A five-pointed star of straight lines. Going round, four tips are ${star.tips.take(4).joinToString(", ")} degrees. The fifth is unknown." }) { val u = density; val v = View.fit(ps, Rect(0f, 0f, size.width, size.height), 30 * u, u * 1.7f); val plot = plotOf(v); val order = listOf(0, 2, 4, 1, 3); if (n != null) drawPath(pathOf(listOf(ps[4], x, y).map(v::at)), Hue.sun.copy(alpha = 0.6f))
            for (i in 0..4) { val a = ps[order[i]]; val b = ps[order[(i + 1) % 5]]; drawLine(INK, v.at(a), v.at(b), 3 * u, StrokeCap.Round); plot.ink.line(v.at(a), v.at(b), 3 * u) }
            fun tipOf(i: Int) = inCorner(if (i < 4 || n != null) deg(star.tips[i]) else "?", ps[(i + 2) % 5], ps[i], ps[(i + 3) % 5], color = if (i == 4) Hue.ruby else INK, size = if (i == 4) 21f else 16f, key = "t$i")
            names(plot, names, List(5) { tipOf(it) } + if (n != null) listOf(inCorner(deg(fx), ps[4], x, y, color = INK, size = 15f, key = "x"), inCorner(deg(fy), ps[4], y, x, color = INK, size = 15f, key = "y")) else emptyList(), paper = Color(0xFFF7F6F1)) } } }
