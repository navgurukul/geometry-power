package org.navgurukul.geometry.g19

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.abs
import kotlin.math.roundToInt

// Two things nobody practised: a folding table whose legs cross, and cutting a strip into equal parts with nothing but a ruled page.

@Composable
internal fun ProveWay(stage: Stage) { if (remember { stage.rng.nextBoolean() }) FoldingTable(stage) else RuledPage(stage) }

@Composable
private fun FoldingTable(stage: Stage) { val t = Hue.yard; val sounds = LocalSounds.current; val f = remember { Folding.make(stage.rng) }; val turn = remember { stage.asked(); Turn(stage, f.told()) }; var text by remember { mutableStateOf("") }; val names = rememberNames(); val path = remember { Path() }; val act = rememberEase(0.0, stage.still); val lo = f.leg - f.cut
    Place(t, if (turn.told) "Level top, level floor: two triangles of 'one shape'. ${f.cut} ÷ $lo = ${num(f.k)}, and ${num(f.k)} of ${f.feet} is '${num(f.tops)} cm'." else "The legs are straight and cross, and the top is 'level'. How far apart are the upper ends of the legs?", if (turn.unread) "Write a number of centimetres." else "", low = 165, pad = { if (turn.told) Go(t, "Next", !act.busy) { stage.done(Keepsake("Two crossing lines between two level ones make two triangles of the 'same shape', one of them upside down.", "", "Legs of ${f.leg} cm that cross ${f.cut} cm down: feet ${f.feet} cm apart, tops ${num(f.tops)} cm.")) } else { Digits(text, "", "cm") { text = it; turn.unread = false }; Go(t, "Check", text.isNotEmpty()) { turn.type(text, f.tops); if (turn.told) { if (turn.right) sounds.good() else sounds.thud(); act.go(1.0, 1600) } } } }) { area ->
        val dens = LocalDensity.current; val feet = f.feet.toDouble(); val tops = f.tops.toDouble(); val h = kotlin.math.sqrt(f.leg.toDouble() * f.leg - ((feet + tops) / 2).let { it * it }); val a = P(-feet / 2, 0.0); val b = P(feet / 2, 0.0); val c = P(tops / 2, h); val d = P(-tops / 2, h); val x = mix(a, c, lo.toDouble() / f.leg); val plot = remember(area) { fitIn(listOf(P(-feet * 0.72, -6.0), P(feet * 0.72, h + 8)), Rect(Offset.Zero, area), 26 * dens.density) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A folding table from the side. Its two straight legs cross, nearer to the top"; shows(Seen("TABLE", plot::at, f)) }) { plot.ink.clear(); val g = plot.at(P.O).y; drawRect(Color(0xFFC79AB0), Offset(0f, g), Size(size.width, size.height - g)); drawLine(Color(0xFF9C6A84), Offset(0f, g), Offset(size.width, g), 2.dp.toPx())
            val top = plot.at(P(-feet * 0.66, h)); val e = plot.at(P(feet * 0.66, h)); drawRoundRect(Color(0xFF8A5A2B), Offset(top.x, top.y - 13.dp.toPx()), Size(e.x - top.x, 13.dp.toPx()), CornerRadius(4.dp.toPx())); drawRoundRect(Color(0xFFB27B42), Offset(top.x, top.y - 13.dp.toPx()), Size(e.x - top.x, 5.dp.toPx()), CornerRadius(3.dp.toPx())); val cup = plot.at(P(feet * 0.3, h)); drawRoundRect(Color(0xFF2F7F86), Offset(cup.x, cup.y - 33.dp.toPx()), Size(18.dp.toPx(), 20.dp.toPx()), CornerRadius(4.dp.toPx()))
            if (act.v > 0) { val k = f.k.toDouble(); val s = 1 + (k - 1) * within(act.v, 0.45, 1.0); val r = 180 * within(act.v, 0.0, 0.5); val ps = listOf(a, b).map { p -> val q = p - x; x + P.polar(q.len * s, q.dir + r) } + x; path.again(3, true) { plot.at(ps[it]) }; drawPath(path, Hue.sun.copy(alpha = 0.65f)) }
            for ((p, q) in listOf(a to c, b to d)) { drawLine(Color(0xFF3A1630), plot.at(p), plot.at(q), 9.dp.toPx(), StrokeCap.Round); drawLine(Color(0xFFD9A7C4), plot.at(p), plot.at(q), 3.dp.toPx(), StrokeCap.Round); plot.ink.line(plot.at(p), plot.at(q), 9.dp.toPx()) }; drawCircle(Hue.gold, 5.dp.toPx(), plot.at(x)); plot.ink.line(plot.at(d), plot.at(c), 4f); plot.ink.line(Offset(0f, g), Offset(size.width, g), 3f)
            names(plot, names, onSide("${f.cut}", x, c, x + P(0.0, 20.0), Hue.card), onSide("$lo", a, x, x - P(0.0, 20.0), Hue.card), onSide("${f.feet}", a, b, x, Hue.card), onSide(if (turn.told) num(f.tops) else "?", d, c, P(0.0, h * 2), t.glow, 23f, "top"), paper = t.mid) } } }

@Composable
private fun RuledPage(stage: Stage) { val t = Hue.yard; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val rule = remember { Ruled(listOf(3, 5, 7).random(stage.rng)) }; var lean by remember { mutableDoubleStateOf(8.0) }; var beat by remember { mutableStateOf("LEAN") }; var said by remember { mutableStateOf("") }; var first by remember { mutableStateOf(true) }; var moved by remember { mutableStateOf(false) }; val snip = rememberEase(0.0, stage.still); val spans = rule.spans(lean); val q = remember { rule.told() }
    fun put(v: Double) { val was = lean.roundToInt(); lean = v.coerceIn(0.0, 72.0); said = ""; moved = true; if (lean.roundToInt() != was) buzz() }
    fun check() { val near = abs(spans - rule.n) < 0.16; if (first) { stage.answered(q, "${one(spans).let { if (near) "${rule.n}" else it }} lines", near, stage = 3); first = false }; if (near) { lean = rule.lean; beat = "CUT"; sounds.good(); snip.go(1.0, 1200) } else { sounds.thud(); val n = spans.roundToInt(); said = if (abs(spans - n) < 0.16 && n > 0) "Now $n equal parts. You need '${rule.n}'." else "Both ends must touch a line. Then the lines between them cut 'equal' parts." } }
    Place(t, if (beat == "CUT") "The lines are equally far apart and 'face the same way'. So they cut the strip into '${rule.n} equal parts'." else said.ifEmpty { "Cut the strip into '${rule.n} equal parts', with no ruler, only this ruled page." }, if (beat == "CUT" || said.isNotEmpty()) "" else "Lean the strip: drag its upper end.", low = 250, pad = { if (beat == "CUT") Go(t, "Next", !snip.busy) { stage.done(Keepsake("Lines that face the same way, equally far apart, cut 'any' line across them into equal parts.", "PQ ∥ BC, so AP/AB = AQ/AC", "A strip over ${rule.n} line gaps falls into ${rule.n} equal parts.")) } else Line { Key("Lower the end", Icon.CLOCK, lean > 0) { put(lean - 1) }; Go(t, "Cut here", moved) { check() }; Key("Raise the end", Icon.ANTI, lean < 72) { put(lean + 1) } } }) { area ->
        val dens = LocalDensity.current; val d = dens.density; val gap = rule.apart.toFloat() * d; val x0 = (area.width - 200 * d) / 2 + 6 * d; val high = area.height.coerceAtMost(320 * d); val base = (area.height + high) / 2 - 1.6f * gap; val a = Offset(x0, base); val th = Math.toRadians(lean); val b = a + Offset(kotlin.math.cos(th).toFloat(), -kotlin.math.sin(th).toFloat()) * (rule.long.toFloat() * d)
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A ruled page with a paper strip on it, leaning ${lean.roundToInt()}°"; shows(Seen(beat, { b }, rule, lean)) }.fingerFor(beat, { beat == "LEAN" }, { o, _ -> val v = o - a; if (v.getDistance() > 20 * d) put(-heading(v).toDouble()) })) { val page = Rect(16 * d, 4 * d, size.width - 16 * d, size.height - 6 * d); drawRect(Color(0x33000000), page.topLeft + Offset(3 * d, 4 * d), page.size); drawRect(Color(0xFFFFFDF8), page.topLeft, page.size); var y = base; while (y > page.top + 6 * d) { drawLine(Color(0xFF7FA6D8), Offset(page.left, y), Offset(page.right, y), 1.6f * d); y -= gap }; y = base + gap; while (y < page.bottom - 4 * d) { drawLine(Color(0xFF7FA6D8), Offset(page.left, y), Offset(page.right, y), 1.6f * d); y += gap }; drawLine(Color(0x88E0708A), Offset(page.left + 22 * d, page.top), Offset(page.left + 22 * d, page.bottom), 1.5f * d)
            rotate(-lean.toFloat(), a) { val long = rule.long.toFloat() * d; val n = if (beat == "CUT") rule.n else 1; for (i in 0 until n) { val shift = if (beat == "CUT") (i - (n - 1) / 2f) * 5 * d * snip.v.toFloat() else 0f; drawRect(if (n > 1 && i % 2 == 1) Color(0xE6F7B04A) else Color(0xE6F2894A), Offset(a.x + long * i / n + shift, a.y - 11 * d), Size(long / n, 22 * d)); drawRect(Color(0xFF7A2F12), Offset(a.x + long * i / n + shift, a.y - 11 * d), Size(long / n, 22 * d), style = Stroke(1.6f * d, join = StrokeJoin.Round)) } }
            // The page's lines show through the strip.
            if (beat == "LEAN") { var i = 0; while (i <= spans + 0.02) { val k = if (spans < 0.05) 0.0 else i / spans; if (k <= 1.001) drawCircle(Color(0xFF3A1630), 3.2f * d, a + (b - a) * k); i++ }; ringOn(a, 7f, Color(0xFF7B1E63), 2.5f); grab(b + (b - a) / (b - a).getDistance() * (16 * d), (b - a).let { Offset(-it.y, it.x) }) } else if (!snip.busy) for (i in 0 until rule.n) pill(set, "${i + 1}", a + (b - a) * ((i + 0.5f) / rule.n) + Offset(0f, 0f), Color.Transparent, Color(0xFF2A1006), 15) }
        if (beat == "LEAN") QuietSpot("The upper end of the strip", b) {} } }
