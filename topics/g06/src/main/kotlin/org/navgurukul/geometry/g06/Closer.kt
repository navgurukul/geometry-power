package org.navgurukul.geometry.g06

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.QuietButton
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.pow

/** Things people call triangles, 100 steps across, each with the edge it really has. */
internal enum class Real(val first: String, val then: String, val sky: Color) {
    SIGN("A road sign across the street: a triangle? Go 'close' and look.", "Its corners 'bend'. A triangle on the street, but not in geometry.", Color(0xFFBFE0EE)),
    PLAY("A play button on a phone: a triangle? Go 'close' and look.", "Its corners 'bend'. A triangle on the phone, but not in geometry.", Color(0xFFE9E0FA)),
    SAMOSA("A samosa on a plate: a triangle? Look from near and from far.", "Its sides 'bulge', so 'straight' fails. Close up, you could not tell!", Color(0xFFF7E3C2)),
    RINGING("The 'triangle' you strike in a band: is it one? Look all the way round.", "It is open at one corner, so that it can ring. It is not 'closed'.", Color(0xFFDCE7DD)),
    FLAG("A flag on a string: a triangle? Look from near and from far.", "However close you go, it stays sharp and 'straight'. A triangle!", Color(0xFFCDE6F5)),
    ROOF("The end of a roof: a triangle? Look from near and from far.", "However close you go, it stays sharp and 'straight'. A triangle!", Color(0xFFD3E7F2));
    val brief get() = when (this) { SIGN, PLAY -> "Its corners 'bend', so 'straight' fails."; SAMOSA -> "Its sides 'bulge', so 'straight' fails."; RINGING -> "It is open at one corner, so 'closed' fails."; FLAG, ROOF -> "All three words hold: a triangle." }
    /** What to remember of it, for the ones that only look so. */
    val fake get() = when (this) { SIGN -> "a road sign has soft corners"; PLAY -> "a play button has soft corners"; SAMOSA -> "a samosa has sides that bulge"; RINGING -> "the triangle in a band has a gap"; FLAG, ROOF -> null }
    val edge: Edge by lazy { when (this) {
        SIGN -> tri(60.0, 60.0).let { e -> val c = e.middle; Edge(e.ps.map { spin(it, c, 180.0) - c }, soft = mapOf(0 to 7.0, 1 to 7.0, 2 to 7.0)) }
        PLAY -> tri(60.0, 60.0).let { e -> val c = e.middle; Edge(e.ps.map { spin(it, c, -90.0) - c }, soft = mapOf(0 to 8.0, 1 to 8.0, 2 to 8.0)) }
        SAMOSA -> tri(52.0, 62.0).let { e -> val c = e.middle; Edge(e.ps.map { it - c }, bend = mapOf(0 to 0.07, 1 to 0.10, 2 to 0.08)) }
        RINGING -> tri(60.0, 60.0).let { e -> val c = e.middle; val (a, b, t) = e.ps.map { it - c }; Edge(listOf(a, t, b, b + (a - b) * 0.90), open = true) }
        FLAG -> tri(66.0, 58.0).let { e -> val c = e.middle; e.map { spin(it, c, 180.0) - c } }
        ROOF -> tri(27.0, 27.0).let { e -> val c = e.middle; e.map { it - c } } } }
}
/** Two that fool the eye, one soft and one of another kind, and one that is true. */
internal fun reals(stage: Stage): List<Real> { val w = stage.world; val soft = if (w.weight(Life.PHONE) > w.weight(Life.TRAVEL)) Real.PLAY else Real.SIGN; val other = if (w.weight(Life.MUSIC) > w.weight(Life.COOKING) || stage.suspects(GAP_FINE) > 0.5) Real.RINGING else Real.SAMOSA; val sound = if (w.weight(Life.BUILD) > w.weight(Life.SHOP)) Real.ROOF else Real.FLAG
    return listOf(soft) + listOf(other, sound).shuffled(stage.rng) }

private const val FAR = 0.62f
/** The thing through a round glass. [zoom] 1 to 20, looking at [focus]. */
private fun DrawScope.thing(r: Real, v: View, path: Path, weave: Brush) { val k = v.k; val dp = density
    fun at(x: Double, y: Double) = v.at(P(x, y))
    when (r) {
        Real.SIGN -> { drawRect(Color(0xFF9AA3AD), at(-2.5, -36.0), Size(5 * k, 400 * k)); drawPath(path, Color(0xFFC9302C)); val i = r.edge.map(0.62) { it * 0.62 + P(0.0, 5.2) }; drawPath(i.path(v), Color(0xFFFDFDFB)); drawPath(path, Color(0xFF7E1512), style = Stroke(1.2f * dp)) }
        Real.PLAY -> { drawCircle(Color(0xFF5E4A8E), 82 * k, at(-6.0, 0.0)); drawPath(path, Color.White) }
        Real.SAMOSA -> { drawOval(Color(0xFFE9EDF0), at(-92.0, 58.0), Size(184 * k, 128 * k)); drawOval(Color(0xFFC9D2D8), at(-92.0, 58.0), Size(184 * k, 128 * k), style = Stroke(1.5f * dp)); drawPath(path, Brush.radialGradient(listOf(Color(0xFFF2BE62), Color(0xFFD38A2E)), at(0.0, 0.0), 62 * k)); clipPath(path) { for (i in 0..26) drawCircle(Color(0xFFA8641B).copy(alpha = 0.4f), (0.8f + i % 4 * 0.5f) * k, at(-44.0 + (i * 37 % 90), -36.0 + (i * 53 % 74))); val (a, b) = r.edge.ps; for (i in 0..18) { val p = a + (b - a) * (i / 18.0); drawLine(Color(0xFF9B5A17).copy(alpha = 0.7f), v.at(p + P(0.0, -7.0)), v.at(p + P(1.6, 2.4)), 0.9f * k, StrokeCap.Round) } }; drawPath(path, Color(0xFF8E5216), style = Stroke(1.2f * dp)) }
        Real.RINGING -> { val top = r.edge.ps[1]; drawLine(Color(0xFF7A5A34), v.at(top + P(0.0, -3.0)), v.at(top + P(0.0, 90.0)), 1.3f * k); drawPath(path, Color(0xFF59636F), style = Stroke(6.2f * k, join = StrokeJoin.Miter, miter = 4f)); drawPath(path, Color(0xFFC6D0DA), style = Stroke(3.6f * k, join = StrokeJoin.Miter, miter = 4f)); drawPath(path, Color.White.copy(alpha = 0.7f), style = Stroke(1.1f * k, join = StrokeJoin.Miter, miter = 4f)) }
        Real.FLAG -> { val y = r.edge.ps.maxOf { it.y }; drawLine(Shop.brassDark, at(-400.0, y + 1.2), at(400.0, y + 1.2), maxOf(2.4f * k, 2 * dp)); drawPath(path, weave); clipPath(path) { drawPath(path, Color.White.copy(alpha = 0.4f), style = Stroke(6 * k, join = StrokeJoin.Miter, miter = 20f)); drawPath(r.edge.map { it * 0.9 }.path(v), Color.White, style = Stroke(0.7f * k, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3 * k, 2.4f * k)))) } }
        Real.ROOF -> { val lo = r.edge.ps.minOf { it.y }; drawRect(Color(0xFFF2D9B4), at(-42.0, lo), Size(84 * k, 60 * k)); drawRect(Color(0xFF7A5230), at(-9.0, lo - 14), Size(18 * k, 50 * k)); drawPath(path, Color(0xFFB5533C)); clipPath(path) { for (i in 0..9) drawLine(Color(0xFF7E3223).copy(alpha = 0.55f), at(-60.0, lo + 3 * i), at(60.0, lo + 3 * i), 0.5f * k) }; drawPath(path, Color(0xFF6C2A1C), style = Stroke(1.2f * dp)) } } }

@Composable internal fun Glass(r: Real, zoom: Float, focus: P, modifier: Modifier = Modifier, onPan: (P) -> Unit) { val set = rememberGeo(); val weave = rememberWeave(Shop.madder); val wide = androidx.compose.ui.platform.LocalDensity.current.density; val now = org.navgurukul.geometry.kit.latest(focus); val z = org.navgurukul.geometry.kit.latest(zoom); val big = remember(r) { HashMap<Long, Path>() }; val hole = remember { Path() }; val edge = remember { Path() }; val round = remember(r) { HashMap<Float, Pair<Brush, Brush>>() }
    Canvas(modifier.testTag("glass").semantics { contentDescription = "A round glass, ${Math.round(zoom)} times closer" }.finger({ true }, onMove = { _, by -> val k = FAR * z.f; val d = by / wide; onPan(P((now.f.x - d.x / k).coerceIn(-62.0, 62.0), (now.f.y + d.y / k).coerceIn(-62.0, 62.0))) })) { val dp = density; val rr = min(size.width, size.height) / 2 - 9 * dp; val c = center
        drawRect(Color(0xFF3A3128)); for (i in 0..12) drawLine(Color.White.copy(alpha = 0.03f), Offset(0f, i * 31 * dp), Offset(size.width, i * 31 * dp - 20 * dp), 9 * dp)
        hole.rewind(); hole.addOval(Rect(c, rr)); val (air, rim) = round.getOrPut(size.width * 10000 + size.height) { Brush.verticalGradient(listOf(r.sky, Color.White), c.y - rr, c.y + rr) to Brush.radialGradient(0.8f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.25f), center = c, radius = rr) }; val k = FAR * zoom * dp; val v = View(Offset(c.x - (focus.x * k).toFloat(), c.y + (focus.y * k).toFloat()), k)
        clipPath(hole) { drawRect(air); thing(r, v, r.edge.path(v, edge), weave); drawCircle(rim, rr, c); drawArc(Color.White.copy(alpha = 0.35f), 200f, 60f, false, c - Offset(rr * 0.9f, rr * 0.9f), Size(rr * 1.8f, rr * 1.8f), style = Stroke(5 * dp, cap = StrokeCap.Round)) }
        drawCircle(Shop.brassDark, rr, c, style = Stroke(13 * dp)); drawCircle(Shop.brass, rr, c, style = Stroke(9 * dp))
        // From afar, down in the corner: where the glass is looking.
        val m = Offset(38 * dp, size.height - 38 * dp); drawCircle(r.sky, 33 * dp, m); val mk = 0.5f * dp; val mv = View(m, mk); drawPath(big.getOrPut(size.height.toRawBits().toLong()) { r.edge.path(mv) }, Shop.ink, style = Stroke(2.2f * dp, join = StrokeJoin.Miter)); drawCircle(Shop.brass, 33 * dp, m, style = Stroke(3 * dp)); val see = (rr / k * mk).coerceIn(3.5f * dp, 30 * dp); drawCircle(Shop.madder, see, mv.at(focus), style = Stroke(2.4f * dp))
        val b = set.set("×${Math.round(zoom)}", display(24.sp, Shop.tape)); b.draw(this, Offset(size.width - b.w - 10 * dp, size.height - b.h - 6 * dp)) } }

@Composable internal fun GoCloser(stage: Stage) { val things = remember { reals(stage) }; var i by remember { mutableIntStateOf(0) }
    if (i == things.size) { val p = remember { WhatBroke(Makes.one(stage.rng, listOf(Fault.SOFT, Fault.BENT, null).random(stage.rng), stage.pose())) }; Question(stage, p, "Keep this") { stage.done(Keepsake("Corners: go close. Sides: stand back. Geometry's word is 'stricter' than the street's.", "closed + straight + 3 sides", cap(things.mapNotNull { it.fake }.joinToString("; ")) + ".")) }; return }
    val r = things[i]; val p = remember(r) { WhatBroke(r.edge) }; var t by remember(r) { mutableFloatStateOf(0f) }; var most by remember(r) { mutableFloatStateOf(0f) }; var focus by remember(r) { mutableStateOf(P.O) }; var goal by remember(r) { mutableStateOf<P?>(null) }; var stop by remember(r) { mutableIntStateOf(-1) }; var said by remember(r) { mutableStateOf<String?>(null) }; val sound = LocalSounds.current; val still = LocalStill.current
    val spots = remember(r) { val e = r.edge; e.rail.stops.map { e.rail.at(it.at) } + (if (e.open) listOf((e.ps.last() + e.ps[0]) / 2.0) else emptyList()) + (0 until e.sides).map { middle(e, it) } }
    LaunchedEffect(r) { stage.asked() }; rememberFrames(goal != null) { dt -> val g = goal ?: return@rememberFrames; val d = g - focus; if (still || d.len < 0.2) { focus = g; goal = null } else focus += d * (1 - exp(-dt * 9.0)) }
    val say = when { said == null && most < 0.55f -> r.first; said == null -> "Does one of these words fail? Tap it, or tap 'None fails'."; said == p.answer -> r.then; else -> (if (said == NONE) "Look again. " else "'${cap(said!!)}' holds here. ") + r.brief }
    // The lever keeps its place, and so does the glass, when the three words come.
    Table(say, foot = { if (said != null) 0.dp else LEVER + quietHigh() + 10.dp + wordHigh() }, lead = true, pad = {
        Slide(t, "zoom", "How close") { t = it; most = maxOf(most, it) }
        if (said != null) MainButton(if (i < 2) "Another thing" else "One last", { i++ }) else {
            Row(Modifier, Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { QuietButton("Next spot", { stop = (stop + 1) % spots.size; goal = spots[stop]; if (t < 0.6f) { t = 0.7f; most = 0.7f } }); if (most >= 0.55f) QuietButton("None fails", { said = NONE; if (NONE == p.answer) sound.good(); stage.answered(p, NONE, guess = 0.25, look = r.edge.look, stage = 2) }) }
            // The words lie there from the start, flat. Once the thing has been seen close, they can be tapped.
            fun tell(w: String) { said = w; if (w == p.answer) sound.good(); stage.answered(p, w, guess = 0.25, look = r.edge.look, stage = 2) }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { for (w in listOf(CLOSED, STRAIGHT, THREE)) Word(w, Lit.OFF, Modifier.weight(1f), onTap = if (most >= 0.55f) ({ tell(w) }) else null) } } }) {
        Glass(r, exp(ln(20f) * t), if (t < 0.02f) P.O else focus * (min(1f, t * 3f).toDouble().pow(1.0)), Modifier.fillMaxWidth().tall(318)) { goal = null; focus = it }
        if (said != null) { val e = r.edge; Words(if (e.open) Lit.OUT else Lit.ON, if (e.straight) Lit.ON else Lit.OUT, Lit.ON, joined = if (e.isTriangle) "triangle" else null) } } }
