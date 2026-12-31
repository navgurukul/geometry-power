package org.navgurukul.geometry.g01

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.lineBar
import org.navgurukul.geometry.kit.geo.rememberGeo
import kotlin.math.abs
import kotlin.math.max
import kotlin.random.Random

/** Two tasks unlike the practice, without help: roads that leave a torn map, and a photo that hides two stumps. */
@Composable
internal fun Proof(stage: Stage) { var second by remember { mutableStateOf(false) }; val map = remember { TornMap.make(stage.rng) }; val cam = remember { Camera.make(stage.rng) }; var met by remember { mutableStateOf(false) }; var seen by remember { mutableStateOf(false) }
    // The Rule Book tells only what this learner really did.
    if (!second) Torn(stage, map) { met = it; second = true } else Photo(stage, cam, { seen = it }) { stage.done(Keepsake("Two points fix one 'line'. It runs on past both, even off the map.", lineBar("AB"), if (met) "You found where two roads meet beyond the paper." else if (seen) "You found where three stumps look like one." else "Two roads met beyond the torn edge of a map.")) } }

@Composable
private fun Torn(stage: Stage, m: TornMap, onNext: (met: Boolean) -> Unit) { val dp = LocalDensity.current.density; val sounds = LocalSounds.current; val deg = remember { slant(stage.pose(), stage.rng) }; var pin by remember { mutableStateOf<P?>(null) }; var said by remember { mutableStateOf<String?>(null) }; var good by remember { mutableStateOf(false) }; val run = rememberGlide(); LaunchedEffect(Unit) { stage.asked() }; val places = remember { listOf(m.meet, P(6.5, 4.0), P(m.meet.x, m.meet.y + if (m.meet.y > 4) -2.4 else 2.4), P(9.9, 4.0)).shuffled(stage.rng) }
    fun tell(p: P?, k: Float) { if (said != null) return; val g: String; if (p == null) { g = "never"; good = false } else { val d = p far m.meet; val along = m.past(p); val fair = stage.estimated(Sense.LENGTH, m.beyond + along, m.beyond) && m.beside(p) <= stage.slack(Sense.LENGTH, m.beyond); good = p.x > TornMap.W && (fair || d * k <= 24 * dp); g = if (good) m.answer else m.said(p) }; said = g; stage.answered(m, g, correct = good, look = rowLook(deg, 1), stage = 2); if (good) sounds.good() else sounds.pop(); run.to(1f, 1500) }
    var scale by remember { mutableStateOf(1f) }
    Place(when { said == null -> "Two straight roads run off this torn map. If they 'meet', put a pin there."; good -> "Yes. A straight road keeps its way, 'off the paper' too."; said == "never" -> "The paper ends. The roads 'run on', and they meet here."; else -> "Follow each road straight on: they meet 'here'." }, null, Land.TABLE, pad = { if (said != null) Go("Next", !run.busy) { onNext(good) } else Bar { Go("They meet here", pin != null) { tell(pin, scale) }; Tag("They never meet") { tell(null, scale) } } }) { size -> val f = remember(size) { Fit.of(listOf(P(0, 0), P(0, 8), P(10.2, 0.6), P(10.2, 7.4)), Rect(Offset.Zero, size), 8 * dp, deg) }; scale = f.k; val paper = remember(f) { Paper(f) }
        fun keep(o: Offset) = Offset(o.x.coerceIn(6 * dp, size.width - 6 * dp), o.y.coerceIn(6 * dp, size.height - 6 * dp))
        Canvas(Modifier.fillMaxSize().testTag("torn").semantics { shows(m to f); contentDescription = "A torn map, 6 steps wide. On its 6 steps, road one goes from ${one(m.a)} up to ${one(m.road(true, 6.0).y)} up, and road two from ${one(m.b)} up to ${one(m.road(false, 6.0).y)} up" + if (pin != null) ". Your pin is set" else "" }.finger(onDown = { said == null }, onMove = { o, _ -> pin = f.back(keep(o)) }, onUp = { o, _ -> pin = f.back(keep(o)) })) {
            drawContext.canvas.save(); drawContext.canvas.translate(2 * dp, 6 * dp); drawPath(paper.edge, Salt.shade.copy(alpha = 0.2f)); drawContext.canvas.restore(); drawPath(paper.edge, Color(0xFFF4F0DC)); drawPath(paper.edge, Color(0xFFD9CFAE), style = Stroke(1.6f * dp, join = StrokeJoin.Round))
            drawContext.canvas.save(); drawContext.canvas.clipPath(paper.edge); for ((p, c) in listOf(P(1.4, 4.2) to Color(0xFFCFE0B0), P(3.6, 7.9) to Color(0xFFCFE0B0), P(4.6, 0.3) to Color(0xFFB9DCE6))) drawCircle(c, 0.95f * f.k, f.at(p)); for (q in listOf(P(1.1, 4.4), P(1.6, 3.9), P(1.8, 4.5))) { drawCircle(Color(0xFF7E9E57), 0.2f * f.k, f.at(q)) }
            for (one in listOf(true, false)) { val a = f.at(m.road(one, 0.0)); val b = f.at(m.road(one, 6.4)); drawLine(Color(0xFF8D7650), a, b, 9 * dp, StrokeCap.Butt); drawLine(Color(0xFFF6D98F), a, b, 6 * dp, StrokeCap.Butt) }; drawContext.canvas.restore()
            if (run.at > 0) { for (one in listOf(true, false)) { val a = f.at(m.road(one, 5.8)); val b = f.at(m.road(one, 5.8 + (m.meet.x - 5.8) * run.at)); thin(a, b, Salt.redDark, 3.5f * dp, true) }; if (run.at > 0.95f) { drawCircle(Salt.sweet.copy(alpha = 0.25f), 22 * dp, f.at(m.meet)); drawCircle(Salt.sweet, 22 * dp, f.at(m.meet), style = Stroke(3 * dp)) } }
            pin?.let { val o = f.at(it); drawCircle(Salt.shade, 5 * dp, o + Offset(5 * dp, 3 * dp)); drawLine(Salt.stoneDark, o, o - Offset(0f, 20 * dp), 2.4f * dp, StrokeCap.Round); drawCircle(Salt.red, 8 * dp, o - Offset(0f, 25 * dp)); drawCircle(Color.White.copy(alpha = 0.6f), 2.4f * dp, o - Offset(2.4f * dp, 27.5f * dp)); drawCircle(Salt.ink, 2 * dp, o) } }
        // For whoever cannot point: places to put the pin, told by numbers, the true one among them.
        if (said == null) Here { for (p in places) Hush("Pin ${one(p.x)} across, ${one(p.y)} up", f.at(p)) { pin = p } } } }
/** The outline of the map with its torn right side, worked out once. */
private class Paper(f: Fit) { val edge = Path().apply { val r = Random(4); val torn = List(15) { i -> P(6 - r.nextDouble(0.0, 0.34), 8.0 * i / 14) }.toMutableList().also { it[0] = P(5.9, 0.0); it[14] = P(5.8, 8.0) }; (listOf(P(0, 8), P(0, 0)) + torn).forEachIndexed { i, p -> val o = f.at(p); if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }; close() } }
private fun one(x: Double) = "${kotlin.math.round(x * 10) / 10}"

@Composable
private fun Photo(stage: Stage, q: Camera, onSaid: (right: Boolean) -> Unit, onNext: () -> Unit) { val dp = LocalDensity.current.density; val sounds = LocalSounds.current; val set = rememberGeo(); val deg = remember { slant(stage.pose(), stage.rng) }; val picks = remember { mutableStateListOf<Char>() }; var said by remember { mutableStateOf<String?>(null) }; val look = rememberGlide(); LaunchedEffect(Unit) { stage.asked() }; val truth = remember { q.answer.toSet() }
    fun flip(c: Char) { if (said != null) return; if (c in picks) picks -= c else picks += c; sounds.pop() }; fun choose() { val g = text(picks); said = g; onSaid(g == q.answer); stage.answered(q, g, guess = 1.0 / 16, look = rowLook(deg, 2), stage = 2); if (g == q.answer) sounds.good() else sounds.pop(); look.to(1f, 1200) }
    val good = said == q.answer; val extra = picks.firstOrNull { it !in truth }; val lost = truth.firstOrNull { it !in picks }
    Place(when { said == null -> "Here the three stumps look like 'one'. Where could the camera be?"; good -> "Yes. One stump hides the rest only from the row, on 'either' side."; extra != null -> "From $extra the camera sees more than one. It must stand 'in' the row."; else -> "$lost is in the row too. One stump hides the rest from there 'as well'." }, if (said == null) "Tap every such place." else null, Land.NOON, pad = { if (said != null) Go("Keep this", !look.busy) { onNext() } else Go("From there", picks.isNotEmpty()) { choose() } }) { size -> val ph = min(size.height * 0.3f, 122 * dp); val low = Rect(0f, ph + 8 * dp, size.width, size.height); val f = remember(size) { Fit.of(q.stumps + q.spots.map { it.p }, low, 28 * dp, deg, 62 * dp) }
        Canvas(Modifier.fillMaxSize()) { picture(Rect(Offset(size.width / 2 - ph * 0.72f, 0f), Size(ph * 1.44f, ph))) }
        Canvas(Modifier.fillMaxSize().testTag("photo").semantics { shows(q); contentDescription = "A photo with one stump. Below it a map: three stumps in a row, and four places K, T, V, X" }.finger(onDown = { said == null }, onUp = { o, _ -> q.spots.minBy { (f.at(it.p) - o).getDistance() }.let { if ((f.at(it.p) - o).getDistance() < 34 * dp) flip(it.name) } })) {
            if (look.at > 0) for (s in q.spots) { val a = f.at(s.p); val see = q.sees(s); val ends = if (see) listOf(if (s.t < 0) q.stumps[2] else q.stumps[0]) else q.stumps; for (e in ends) thin(a, mix(a, f.at(e), look.at), if (see) Salt.sweet else Salt.no.copy(alpha = 0.7f), (if (see) 4 else 2) * dp, !see) }
            for (s in q.stumps) { val o = f.at(s); drawCircle(Salt.shade, 11 * dp, o + Offset(2 * dp, 4 * dp)); drawCircle(Color(0xFF7A4E2A), 11 * dp, o); drawCircle(Color(0xFFE3BE86), 8.4f * dp, o); drawCircle(Color(0xFFB98A52), 4.6f * dp, o, style = Stroke(1.4f * dp)); drawCircle(Color(0xFFB98A52), 1.4f * dp, o) }
            for (s in q.spots) { val on = s.name in picks; peg(set, f.at(s.p), "${s.name}", 15 * dp, if (on) Salt.sun else Salt.post, if (on) Salt.ink else Color.White, ring = if (on) Salt.sunDark else null, tick = if (said == null || look.at < 0.8f) null else if (s.name in truth) true else if (on) false else null) } }
        Here { if (said == null) for (s in q.spots) Hush("Place ${s.name}" + if (s.name in picks) ", chosen" else "", f.at(s.p)) { flip(s.name) } } } }
private fun min(a: Float, b: Float) = if (a < b) a else b

/** The photo itself: one stump, full in the middle, because the other two stand exactly behind it. */
private fun DrawScope.picture(r: Rect) { val d = density; drawRect(Salt.shade, r.topLeft + Offset(2 * d, 5 * d), r.size); drawRect(Color.White, r.topLeft, r.size); val i = r.deflate(6 * d); drawRect(Brush.verticalGradient(listOf(Color(0xFFA9D4E3), Color(0xFFEAF3EC)), i.top, i.top + i.height * 0.5f), i.topLeft, Size(i.width, i.height * 0.5f)); drawRect(Brush.verticalGradient(listOf(Color(0xFFB9C98A), Color(0xFF97AC64)), i.top + i.height * 0.5f, i.bottom), Offset(i.left, i.top + i.height * 0.5f), Size(i.width, i.height * 0.5f))
    val c = Offset(i.center.x, i.top + i.height * 0.42f); val w = i.height * 0.22f; val b = i.top + i.height * 0.82f; drawOval(Salt.shade, Offset(c.x - w * 1.2f, b - w * 0.3f), Size(w * 2.4f, w * 0.6f)); drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFF8C5B33), Color(0xFFA9703F), Color(0xFF6B4322)), c.x - w, c.x + w), Offset(c.x - w, c.y), Size(2 * w, b - c.y), CornerRadius(w * 0.25f)); drawOval(Color(0xFFE3BE86), Offset(c.x - w, c.y - w * 0.28f), Size(2 * w, w * 0.56f)); drawOval(Color(0xFFB98A52), Offset(c.x - w * 0.5f, c.y - w * 0.14f), Size(w, w * 0.28f), style = Stroke(1.4f * d)) }
