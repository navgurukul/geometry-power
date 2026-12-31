package org.navgurukul.geometry.g18

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.core.math.Rat
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.rememberGeo
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// "Four tailors, one quilt": four people make one block bigger, each cutting a piece alone. Only one rule lets the pieces be sewn together again.

private val CLOTHS = listOf(Color(0xFFC2185B), Color(0xFFF2A516), Color(0xFF128C86), Color(0xFF344BB0))
private val stitch = PathEffect.dashPathEffect(floatArrayOf(11f, 9f))

/** A piece of cloth with its own print and a line of stitches. [wave] ripples its left edge, where there is more cloth than room. */
private fun DrawScope.cloth(path: Path, plot: Plot, lo: P, w: Double, h: Double, kind: Int, wave: Float = 0f, alpha: Float = 1f) { val a = plot.at(lo + P(0.0, h)); val b = plot.at(lo + P(w, 0.0)); val c = CLOTHS[kind]; val n = 24
    path.rewind(); path.moveTo(b.x, a.y); path.lineTo(b.x, b.y); for (i in 0..n) { val y = b.y + (a.y - b.y) * i / n; path.lineTo(a.x + wave * (1 + sin(i * 2 * PI * 5 / n)).toFloat() / 2, y) }; path.close()
    drawPath(path, Color.Black.copy(alpha = 0.10f * alpha), style = Stroke(5.dp.toPx())); drawPath(path, c.copy(alpha = alpha))
    clipPath(path) { val g = 13.dp.toPx(); val soft = lerp(c, Color.White, 0.42f).copy(alpha = alpha)
        when (kind) { 0 -> { var y = a.y + g * 0.6f; var row = 0; while (y < b.y) { var x = a.x + g * (if (row % 2 == 0) 0.6f else 1.1f); while (x < b.x) { drawCircle(soft, 2.4f.dp.toPx(), Offset(x, y)); x += g }; y += g * 0.8f; row++ } }
            1 -> { var x = a.x + g * 0.5f; while (x < b.x) { drawLine(soft, Offset(x, a.y), Offset(x, b.y), 3.dp.toPx()); x += g } }
            2 -> { var x = a.x + g * 0.6f; while (x < b.x) { drawLine(soft, Offset(x, a.y), Offset(x, b.y), 1.6f.dp.toPx()); x += g }; var y = a.y + g * 0.6f; while (y < b.y) { drawLine(soft, Offset(a.x, y), Offset(b.x, y), 1.6f.dp.toPx()); y += g } }
            else -> { var x = a.x - (b.y - a.y); while (x < b.x) { drawLine(soft, Offset(x, b.y), Offset(x + (b.y - a.y), a.y), 2.6f.dp.toPx()); x += g * 1.2f } } } }
    drawPath(path, lerp(c, Color.Black, 0.35f).copy(alpha = alpha), style = Stroke(1.6.dp.toPx())); val m = 4.dp.toPx(); if (b.x - a.x > 3 * m && b.y - a.y > 3 * m) drawRect(Color.White.copy(alpha = 0.85f * alpha), Offset(a.x + m + wave, a.y + m), Size(b.x - a.x - 2 * m - wave, b.y - a.y - 2 * m), style = Stroke(1.6.dp.toPx(), pathEffect = stitch)) }

/** The whole block, all its pieces [k] times as big, its corner at [lo]. */
private fun DrawScope.block(path: Path, plot: Plot, q: Quilt, k: Double, lo: P, only: Int = -1) { var y = lo.y; q.pieces.forEachIndexed { i, (w, h) -> val a = if (only < 0 || only == i) 1f else 0.25f; val at = if (i == 0) lo else P(lo.x + q.left.toDouble() * k, y); cloth(path, plot, at, w.toDouble() * k, h.toDouble() * k, i, alpha = a); if (i > 0) y += h.toDouble() * k } }

/** The wooden sewing table, with a spool of thread and a pair of scissors. */
private fun DrawScope.table() { val m = 9.dp.toPx(); val w = size.width - 2 * m; val h = size.height - 2 * m; drawRoundRect(Color(0xFF8A5A2B), Offset(m, m + 4.dp.toPx()), Size(w, h), CornerRadius(16.dp.toPx())); drawRoundRect(Color(0xFFE3B67C), Offset(m, m), Size(w, h), CornerRadius(16.dp.toPx()))
    val n = 5; for (i in 1 until n) { val y = m + h * i / n; drawLine(Color(0xFFC08F54), Offset(m, y), Offset(m + w, y), 1.6f.dp.toPx()) }; for (i in 0 until 11) { val y = m + h * (i + 0.5f) / 11; val x = m + w * ((i * 37 % 60) / 100f); drawLine(Color(0xFFD5A568), Offset(x, y), Offset(x + w * 0.3f, y), 2.dp.toPx(), StrokeCap.Round) }
    val u = 1.dp.toPx(); val s = Offset(m + w - 34 * u, m + 32 * u); drawOval(Color(0x44000000), s + Offset(-17 * u, 14 * u), Size(38 * u, 13 * u)); drawRect(Hue.pink, s + Offset(-12 * u, -14 * u), Size(24 * u, 30 * u)); for (i in 0..5) drawLine(Color(0xFFB0125C), s + Offset(-12 * u, (-11 + 5 * i) * u), s + Offset(12 * u, (-13 + 5 * i) * u), 1.4f * u); for (y in listOf(-19f, 14f)) drawRoundRect(Color(0xFFFFF3D9), s + Offset(-16 * u, y * u), Size(32 * u, 7 * u), CornerRadius(3 * u))
    val c = Offset(m + 40 * u, m + 30 * u); for ((dx, col) in listOf(-1f to Color(0xFF3A4A66), 1f to Color(0xFF53678A))) { drawLine(col, c, c + Offset(40 * u, dx * 11 * u), 5 * u, StrokeCap.Round); drawCircle(Hue.red, 8 * u, c + Offset(-15 * u, dx * 9 * u), style = Stroke(4.5f * u)); drawLine(Hue.red, c, c + Offset(-9 * u, dx * 5 * u), 5 * u, StrokeCap.Round) }; drawCircle(Color.White, 2 * u, c) }

/** The cutting mat: one square is one centimetre. */
private fun DrawScope.mat(plot: Plot, wide: Int, high: Int) { val a = plot.at(P(0, high)); val b = plot.at(P(wide, 0)); drawRoundRect(Color(0xFF2F6B53), a - Offset(9.dp.toPx(), 9.dp.toPx()), Size(b.x - a.x + 18.dp.toPx(), b.y - a.y + 18.dp.toPx()), CornerRadius(9.dp.toPx())); squares(plot, P.O, P(wide, high), null, Color(0xFFBFE3CF).copy(alpha = 0.38f), Color.White) }

@Composable
internal fun FourTailors(stage: Stage) { val quilt = remember { Quilt.make(stage.rng) }; val names = remember { World.NAMES.shuffled(stage.rng).take(4) }; val cuts = remember { mutableStateListOf<Pair<Rat, Rat>>().also { it += quilt.pieces.mapIndexed { i, p -> if (i == 0) quilt.to to p.second else p } } }; var at by remember { mutableIntStateOf(0) }; var made by remember { mutableIntStateOf(0) }; var tries by remember { mutableIntStateOf(0) }; var beat by remember { mutableStateOf("CUT") }; val touched = remember { mutableStateListOf(false, false, false, false) }
    when (beat) {
        "CUT" -> CutOne(quilt, at, names[at], cuts[at], touched[at], tries, if (made < 4) 3 else 0, { touched[at] = true; cuts[at] = it }) { made = maxOf(made, at + 1); if (made < 4) at = made else beat = "SEW" }
        "SEW" -> SewThem(stage, quilt, remember(cuts.toList()) { Sewn(cuts.toList()) }, tries, { if (tries == 0) { val (a, a2, b) = Triple(quilt.left, quilt.to, quilt.high); stage.answered(Told("other-side", 0.40, num(Rule.side(a, a2, b)), mapOf(Bug.ADD to num(Rule.sideByAdding(a, a2, b)), Bug.BACK to num(Rule.sideBackwards(a, a2, b)), Bug.ONE to num(b))), num(cuts[0].second), stage = 2) }; tries++ }, { at = it.coerceAtLeast(0); if (it < 0) made = 0; beat = "CUT" }) { beat = "TELL" }
        else -> OneNumber(stage, quilt) { stage.done(Keepsake("To make a shape bigger, multiply every side by the same number. Then its parts still fit together.", "4 × 1½ = 6, 10 × 1½ = 15", "Four pieces, each cut alone, went together as one quilt.")) } } }

/** One tailor and one piece. The old piece lies on the mat; its top right corner is pulled to the new size. */
@Composable
private fun CutOne(q: Quilt, i: Int, who: String, cut: Pair<Rat, Rat>, touched: Boolean, tries: Int, last: Int, onCut: (Pair<Rat, Rat>) -> Unit, onDone: () -> Unit) { val t = Hue.cloth; val sounds = LocalSounds.current; val set = rememberGeo(); val path = remember { Path() }; val (w0, h0) = q.pieces[i]; val (w, h) = cut; var hold by remember(i) { mutableStateOf(P.O) }
    fun to(w2: Rat, h2: Rat) { val n = (if (i == 0) q.to else w2.coerceIn(1.r, 12.r)) to h2.coerceIn(1.r, 17.r); if (n != cut) { sounds.note(392.0 + 14 * (n.first + n.second).toDouble(), 70, 0.16f); onCut(n) } }
    Place(t, if (tries > 0) "$who's piece was ${num(w0)} by ${num(h0)}. For every side, '6 ÷ 4 = 1½'." else if (i == 0) "$who cuts the strip, 4 by 10. Its side of 4 is '6' now: pull the corner as high as it must go." else "$who cuts this piece, ${num(w0)} by ${num(h0)}. How wide and how tall, if '4 becomes 6'?", low = 170, pad = {
        if (i > 0) Stepper(t, "${num(w)} wide", "Narrower", "Wider", w > 1.r, w < 12.r) { to(w + rat(it, 2), h) }; Stepper(t, "${num(h)} tall", "Shorter", "Taller", h > 1.r, h < 17.r) { to(w, h + rat(it, 2)) }; Go(t, if (i >= last) "Cut and sew" else "Cut it", touched, onDone) }) { area ->
        val wide = 13; val high = 17; val plot = remember(area) { matPlot(area, wide, high) }; val d = LocalDensity.current
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A cutting mat with a piece ${num(w)} wide and ${num(h)} tall"; shows(Seen("CUT$i", plot::at, cut, q)) }.fingerFor(i, { o -> hold = P(w.toDouble(), h.toDouble()) - plot.back(o); true }, { o, _ -> val p = plot.back(o) + hold; to(rat((p.x * 2).roundToInt(), 2), rat((p.y * 2).roundToInt(), 2)) })) { val p = Plot(plot.rect, plot.bounds); mat(p, wide, high)
            cloth(path, p, P.O, w.toDouble(), h.toDouble(), i); val a = p.at(P(0.0, h0.toDouble())); val b = p.at(P(w0.toDouble(), 0.0)); drawRect(Color.White, a, Size(b.x - a.x, b.y - a.y), style = Stroke(2.4.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))))
            val c = p.at(P(w.toDouble(), h.toDouble())); ringOn(c, 15f, Hue.gold); drawCircle(Color.White, 6.dp.toPx(), c); drawCircle(Hue.pink, 4.dp.toPx(), c)
            pill(set, "${num(w0)}${if (w != w0) " → ${num(w)}" else ""}", p.at(P(w.toDouble() / 2, 0.0)), size = 15); pill(set, "${num(h0)}${if (h != h0) " → ${num(h)}" else ""}", p.at(P(w.toDouble(), h.toDouble() / 2)) + Offset(8.dp.toPx(), 0f), size = 15) }
        // The whole block, small, to see which piece this is.
        Box(Modifier.align(Alignment.TopEnd).size(with(d) { min(92.dp.toPx(), plot.px(5.4)).toDp() })) { Canvas(Modifier.fillMaxSize().semantics { contentDescription = "The whole block, with this piece shown bright" }) { drawRoundRect(Color(0xF2FFFDF6), Offset(4.dp.toPx(), 2.dp.toPx()), Size(size.width - 6.dp.toPx(), size.height - 6.dp.toPx()), CornerRadius(8.dp.toPx())); val m = Plot.fit(listOf(P(0, 0), P(10, 10)), size, 12.dp.toPx()); block(path, m, q, 1.0, P.O, i) } } } }
private fun matPlot(area: Size, wide: Int, high: Int): Plot { val pad = area.width * 0.045f; val s = min((area.width - 2 * pad) / wide, (area.height - 2 * pad) / high); val w = s * wide; val h = s * high; return Plot(Rect(Offset((area.width - w) / 2, (area.height - h) / 2), Size(w, h)), Span(P.O, P(wide, high))) }

@Composable
private fun BoxScope.SewScene(area: Size, says: String, seen: (Plot) -> Any, wide: Double, high: Double, draw: DrawScope.(Plot) -> Unit, over: @Composable BoxScope.(Plot) -> Unit = {}) { val plot = remember(area, wide, high) { Plot.fit(Span(P(-1.2, -1.0), P(wide + 1.2, high + 1.4)), area, area.width * 0.04f) }
    Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = says; shows(seen(plot)) }) { table(); draw(Plot(plot.rect, plot.bounds)) }; over(plot) }

/** The four pieces come together. Where one side has more cloth than the other, it puckers. */
@Composable
private fun SewThem(stage: Stage, q: Quilt, s: Sewn, tries: Int, onSewn: () -> Unit, onCut: (Int) -> Unit, onNext: () -> Unit) { val t = Hue.cloth; val sounds = LocalSounds.current; val set = rememberGeo(); val path = remember { Path() }; val go = rememberEase(0.0, stage.still, s); val wave = rememberEase(0.0, stage.still, s); var sewn by remember(s) { mutableStateOf(false) }; val good = s.same(q)
    val sum = s.cuts.drop(1).joinToString(" + ") { num(it.second) } + " = " + num(s.rightHigh); val left = s.cuts[0].first.toDouble(); val across = s.cuts.drop(1).map { it.first }
    Place(t, when { !sewn -> "Four pieces, cut apart. Will they go together?"; good -> "Flat, and just like the old block: every side is '1½ times' as long."; !s.level -> "The seam 'puckers': ${num(s.leftHigh)} on the left, but $sum on the right."; !s.even -> "The pieces on the right are not equally wide any more: ${across.joinToString(", ") { num(it) }}."; else -> "It lies flat, but the block was 10 by 10. Now it is ${num(s.cuts[0].first + across[0])} by ${num(s.leftHigh)}." },
        when { !sewn -> ""; good -> "4 → 6, 2 → 3, 3 → 4½, 5 → 7½, 10 → 15."; else -> "Tap one piece to change it, or cut them all again." }, low = 62, pad = {
        if (!sewn) Go(t, "Sew them", !go.busy) { go.go(1.0, 1100) { sewn = true; onSewn(); if (good) sounds.good() else { sounds.thud(); wave.go(1.0, 500) } } } else if (good) Go(t, "Next", onTap = onNext) else Go(t, "Cut them again") { onCut(-1) } }) { area ->
        val wide = left + across.maxOf { it.toDouble() } + 2.0; val high = maxOf(s.leftHigh, s.rightHigh).toDouble() + 2.4
        SewScene(area, if (sewn && good) "The sewn block, flat" else if (sewn) "The sewn block, puckered or out of shape" else "Four pieces of cloth", { Seen(if (!sewn) "SEW" else if (good) "FLAT" else "PUCKER", it::at, s, q) }, wide, high, draw = { plot -> val gap = (1 - go.v) * 1.5; val ripple = if (!s.level) wave.v.toFloat() * 9.dp.toPx() else 0f; val longRight = s.rightHigh > s.leftHigh
            cloth(path, plot, P(0.0, 0.0), left, s.leftHigh.toDouble(), 0, if (!longRight) 0f else 0f); var y = 0.0; for (i in 1..3) { val (w, h) = s.cuts[i]; cloth(path, plot, P(left + gap, y + (i - 1) * gap * 0.8), w.toDouble(), h.toDouble(), i, if (longRight) ripple else 0f); y += h.toDouble() }
            if (!longRight && ripple > 0) for (i in 0..18) { val u = s.leftHigh.toDouble() * i / 18; drawCircle(Color.White, 2.dp.toPx(), plot.at(P(left, u)) + Offset(-ripple * (i % 2), 0f)) }
            if (sewn && !s.level) { val lo = minOf(s.leftHigh, s.rightHigh).toDouble(); val hi = maxOf(s.leftHigh, s.rightHigh).toDouble(); val x0 = if (longRight) 0.0 else left; val x1 = if (longRight) left else left + across.maxOf { it.toDouble() }; val a = plot.at(P(x0, hi)); val b = plot.at(P(x1, lo)); drawRect(Hue.red.copy(alpha = 0.16f), a, Size(b.x - a.x, b.y - a.y)); drawRect(Hue.red, a, Size(b.x - a.x, b.y - a.y), style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 6.dp.toPx())), cap = StrokeCap.Round)) }
            if (sewn) { val dx = 15.dp.toPx(); pill(set, num(s.leftHigh), plot.at(P(0.0, s.leftHigh.toDouble() / 2)) - Offset(dx * 0.4f, 0f), size = 16); var v = 0.0; for (i in 1..3) { val (w, h) = s.cuts[i]; pill(set, num(h), plot.at(P(left + w.toDouble(), v + h.toDouble() / 2)) + Offset(dx * 0.4f, 0f), size = 16); v += h.toDouble() }; pill(set, num(s.cuts[0].first), plot.at(P(left / 2, 0.0)), size = 16); pill(set, num(across[0]), plot.at(P(left + across[0].toDouble() / 2, 0.0)), size = 16) } },
            over = { plot -> if (sewn && !good) { Spot("Cut the strip", plot.at(P(left / 2, s.leftHigh.toDouble() / 2)), 60.dp) { onCut(0) }; var y = 0.0; for (i in 1..3) { val (w, h) = s.cuts[i]; val m = P(left + w.toDouble() / 2, y + h.toDouble() / 2); Spot("Cut piece $i", plot.at(m)) { onCut(i) }; y += h.toDouble() } } }) } }

/** One number, told to all four at once. */
@Composable
private fun OneNumber(stage: Stage, q: Quilt, onNext: () -> Unit) { val t = Hue.cloth; val sounds = LocalSounds.current; val set = rememberGeo(); val path = remember { Path() }; val to = remember { listOf(3, 5, 10).random(stage.rng) }; val says = remember { (2..12).map { rat(it, 4) } }; var i by remember { mutableIntStateOf(2) }; var told by remember { mutableIntStateOf(0) }; var touched by remember { mutableStateOf(false) }; val k = rememberEase(1.0, stage.still); val truth = to.r / q.left; var beat by remember { mutableStateOf("SAY") }; val got = says[i] * q.left
    Place(t, when (beat) { "SAY" -> "A new order: the side of 4 must become '$to'. One number for all four tailors: which?"; "OFF" -> "With ${times(says[i])} the side of 4 became ${num(got)}, not $to."; else -> "Yes: 4 × ${num(truth)} = $to. They all used it, so the block fits." }, if (beat == "OFF") "4 times what number is $to?" else "", low = 122, pad = {
        if (beat != "HOME") Stepper(t, times(says[i]), "A smaller number", "A bigger number", i > 0, i < says.size - 1) { i += it; touched = true; if (beat == "OFF") { beat = "SAY"; k.go(1.0, 300) } }
        Go(t, if (beat == "HOME") "Keep this" else "Tell them", beat == "HOME" || beat == "SAY" && touched && !k.busy) { if (beat == "HOME") onNext() else { val b = says[i]; if (told++ == 0) stage.answered(Told("name-number", 0.15 + 0.20 + (if (truth < 1.r) 0.25 else 0.0), num(truth), listOf(Bug.ADD to to.r - q.left, Bug.BACK to 1.r / truth, Bug.SHAPE to truth - 1.r).filter { (_, v) -> v in says && v != truth }.associate { (n, v) -> n to num(v) }), num(b), stage = 2); k.go(b.toDouble(), 900) { beat = if (b == truth) "HOME" else "OFF"; if (b == truth) sounds.good() else sounds.thud() } } } }) { area ->
        val far = if (to == 10) 30.0 else 14.0
        SewScene(area, "The whole block, ${times(says[i])} asked for", { Seen(beat, it::at, truth, says) }, far, far, draw = { plot -> val a = plot.at(P(0, 10)); val b = plot.at(P(10, 0)); block(path, plot, q, k.v, P.O); if (k.v != 1.0) drawRect(Hue.night, a, Size(b.x - a.x, b.y - a.y), style = Stroke(2.2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 6.dp.toPx()))))
            pill(set, if (beat == "SAY") "4 → ?" else "4 → ${num(got)}", plot.at(P(2 * k.v, 0.0)), size = 16) }) } }
