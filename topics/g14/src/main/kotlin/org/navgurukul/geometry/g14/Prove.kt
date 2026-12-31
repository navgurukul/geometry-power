package org.navgurukul.geometry.g14

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.arc
import org.navgurukul.geometry.kit.geo.arrow
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.random.Random

// The proof: a big wheel, a crane, and one question in words. No film, no dots, no hints.

@Composable
internal fun ProveIt(stage: Stage) { val order = remember { val r = stage.rng; (if (r.nextBoolean()) listOf(0, 1) else listOf(1, 0)) + (2 + r.nextInt(2)) }; var n by remember { mutableIntStateOf(0) }
    key(n) { val next = { if (n < order.size - 1) n++ else stage.done(Keepsake("Slide: every point makes the same trip. Spin: only the centre stays still.", "A → A′, OA = OA′", "A cabin that slid while the wheel spun, and a crane whose mast could stand in two places.")) }; when (order[n]) { 0 -> BigWheel(stage) { next() }; 1 -> TheCrane(stage) { next() }; else -> InWords(stage, order[n] == 2) { next() } } } }

// ------------------------------------------------------------------------------------------------ the big wheel

@Composable
private fun BigWheel(stage: Stage, onNext: () -> Unit) { val t = Hue.fair; val w = remember { Wheel.make(stage.rng) }; var part by remember { mutableIntStateOf(0) }; var spins by remember { mutableStateOf(false) }; var kind by remember { mutableStateOf<Swing?>(null) }; var by by remember { mutableStateOf(P.O) }; var told by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val set = rememberGeo(); val k = rememberEase(1.0, stage.still)
    val way = if (w.way > 0) Swing.LEFT else Swing.RIGHT; val spin = "${way.words.lowercase()} round the hub"; val slide = "slide " + trip(w.slide); val truth = if (part == 0) slide else spin; val given = when (kind) { null -> ""; Swing.PUSH -> "slide " + trip(by); else -> "${kind!!.words.lowercase()} round the hub" }; val ok = given == truth
    remember(part) { stage.asked() }
    fun done() { told = true; stage.answered(Told("which-move", if (part == 0) 0.75 else 0.6, truth, if (part == 0) mapOf(Bug.ROUND to spin) else mapOf(Bug.WAY to "${(if (w.way > 0) Swing.RIGHT else Swing.LEFT).words.lowercase()} round the hub", Bug.STEERS to slide)), given, stage = 3, turned = 90.0); if (ok) sounds.good() else sounds.pop(); k.set(0.0); k.go(1.0, 1800) }
    Place(t, if (!told) (if (part == 0) "The red cabin hung 'upright' all the way: what 'one move' took it there?" else "A 'number 7' is painted on the wheel: what 'one move' took it there?") else if (part == 0) (if (ok) "Yes: the wheel spun, but the cabin only 'slid'." else "The cabin never leaned, so it only 'slid': ${trip(w.slide)}.") else if (ok) "Yes, the 7 leaned over with the wheel: a 'spin'." else "The 7 turned with the wheel: '$spin'.",
        if (told) "" else if (part == 0) "One square is 5 metres." else "Look at the white disc, before and now.", pad = {
        if (!told) { Line(7) { Card("Slide", picked = kind == Swing.PUSH) { kind = Swing.PUSH; spins = false }; Card("Spin", picked = spins) { if (!spins) { spins = true; kind = null } } }
            if (kind == Swing.PUSH) { Plate(t, if (by == P.O) "0 m right, 0 m up" else trip(by).replace(Regex("(\\d+) "), "$1 m ")); Nudges(t, "Trip") { d -> by = P((by.x + 5 * d.x).coerceIn(-60.0, 60.0), (by.y + 5 * d.y).coerceIn(-60.0, 60.0)) } } else if (spins) { Plate(t, "round the hub"); Line(7) { Way("Quarter turn anticlockwise", Icon.ANTI, kind == Swing.LEFT) { kind = Swing.LEFT }; Way("Quarter turn clockwise", Icon.CLOCK, kind == Swing.RIGHT) { kind = Swing.RIGHT }; Card("half turn", picked = kind == Swing.HALF) { kind = Swing.HALF } } }
            Go(t, "Done", kind != null && (kind != Swing.PUSH || by != P.O)) { done() } } else Go(t, "Next") { if (part == 0) { part = 1; kind = null; spins = false; by = P.O; told = false; k.set(1.0) } else onNext() } }, low = 221) { area -> val plot = remember(area) { Plot(Rect(Offset.Zero, area), Span(P(-1.42, -1.42) * w.r.toDouble(), P(1.42, 1.42) * w.r.toDouble())) }
        Backdrop { evening(plot) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A big wheel. The red cabin went from ${spot(w.start)} to ${spot(w.end)}" + if (part == 1) ", the number 7 beside it" else ""; shows(Seen(if (told) "TOLD$part" else "ASK$part", plot::at, w)) }) { val p = Plot(plot.rect, plot.bounds); val r = w.r.toDouble(); val u = p.px(r); val turn = 90.0 * w.way * k.v
            for (d in listOf(-0.62, 0.62)) drawLine(Color(0xFF2A2145), p.at(P.O), p.at(P(r * d, -r * 1.42)), 8.dp.toPx(), StrokeCap.Round)
            val c = p.at(P.O); drawCircle(Color(0xFFFFF4DC), u, c, style = Stroke(6.dp.toPx())); drawCircle(Color(0xFFFFF4DC).copy(alpha = 0.7f), u * 0.86f, c, style = Stroke(2.dp.toPx())); for (i in 0..7) drawLine(Color(0xFFFFF4DC).copy(alpha = 0.8f), c, p.at(P.polar(r, 45.0 * i + turn)), 2.5.dp.toPx()); for (i in 0..23) drawCircle(Color(0xFFFFD76E), 2.5.dp.toPx(), p.at(P.polar(r, 15.0 * i + turn)))
            // The place where the red cabin was stays empty, so that nothing hides it.
            for (i in 1..7) if (i != (if (w.way > 0) 6 else 2)) cabin(p, P.polar(r, w.start.dir + 45.0 * i + turn), u, listOf(Color(0xFF7FC4D9), Color(0xFFF3B95F), Color(0xFF9AD08C))[i % 3], 0.75f)
            fun seven(at: P, lean: Double, a: Float) { val q = p.at(at * 0.52); drawContext.canvas.save(); drawContext.transform.rotate(-lean.toFloat(), q); drawCircle(Color.White.copy(alpha = a), 13.dp.toPx(), q); geo(set, "7", q, display(20.sp, Color(0xFFB01457).copy(alpha = a), FontWeight.Bold)); drawContext.canvas.restore() }
            val here = P.polar(r, w.start.dir + turn); if (part == 1) { seven(w.start, 0.0, 0.5f); seven(here, turn, 1f) }
            cabin(p, w.start, u, Color(0xFFE5322D), 0.4f, dash = true); cabin(p, here, u, Color(0xFFE5322D), 1f)
            arc(p, Circle(P.O, r * 1.0), w.start.dir, turn, Color(0xFFFFD76E), 3.dp, dash = true); if (told && part == 0 && k.v > 0.05) { arrow(p, w.start, here, Color(0xFF2A2145), 8.dp); arrow(p, w.start, here, Color.White, 4.dp) }; drawCircle(Color(0xFF2A2145), 9.dp.toPx(), c); drawCircle(Color(0xFFFFD76E), 5.dp.toPx(), c)
            geo(set, "before", p.at(w.start) + Offset(0f, u * 0.36f), sans(14.sp, Color.White, FontWeight.Bold)) } } }
/** Hills, and squares of 5 metres. */
private fun DrawScope.evening(p: Plot) { val hill = Path().apply { moveTo(0f, size.height); lineTo(0f, size.height * 0.86f); quadraticTo(size.width * 0.25f, size.height * 0.76f, size.width * 0.55f, size.height * 0.87f); quadraticTo(size.width * 0.8f, size.height * 0.95f, size.width, size.height * 0.82f); lineTo(size.width, size.height); close() }; drawPath(hill, Color(0xFF3B2B52).copy(alpha = 0.55f))
    val s = p.seen(Rect(Offset.Zero, size)); var x = Math.ceil(s.lo.x / 5) * 5; while (x <= s.hi.x) { val a = p.at(P(x, 0.0)).x; drawLine(Color(0x2EFFFFFF), Offset(a, 0f), Offset(a, size.height), 1.dp.toPx()); x += 5 }; var y = Math.ceil(s.lo.y / 5) * 5; while (y <= s.hi.y) { val a = p.at(P(0.0, y)).y; drawLine(Color(0x2EFFFFFF), Offset(0f, a), Offset(size.width, a), 1.dp.toPx()); y += 5 } }
private fun spot(p: P) = if (abs(p.x) > 1) (if (p.x > 0) "the right" else "the left") else if (p.y > 0) "the top" else "the bottom"
/** A cabin hanging from the rim at [at], always upright. */
private fun DrawScope.cabin(p: Plot, at: P, u: Float, color: Color, a: Float, dash: Boolean = false) { val o = p.at(at); val w = u * 0.27f; val h = u * 0.22f; val y = o.y + u * 0.03f; if (!dash) { drawRoundRect(color.dim(a), Offset(o.x - w / 2, y), Size(w, h), CornerRadius(w * 0.22f)); drawRoundRect(Color(0xFFFFF7E6).dim(a), Offset(o.x - w * 0.36f, y + h * 0.24f), Size(w * 0.72f, h * 0.36f), CornerRadius(w * 0.08f)); drawCircle(Color(0xFF4A2A20).dim(a), w * 0.1f, Offset(o.x, y + h * 0.44f)) }
    drawRoundRect((if (dash) Color.White else Color(0xFF3B1512)).dim(if (dash) 0.9f else a), Offset(o.x - w / 2, y), Size(w, h), CornerRadius(w * 0.22f), style = Stroke(1.8.dp.toPx(), pathEffect = if (dash) PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())) else null)); drawCircle(Color(0xFFFFF4DC).dim(a), 3.dp.toPx(), o) }

// ------------------------------------------------------------------------------------------------ the crane

@Composable
private fun TheCrane(stage: Stage, onNext: () -> Unit) { val t = Hue.site; val sounds = LocalSounds.current; val set = rememberNames(); val c = remember { Crane.make(stage.rng) }; var part by remember { mutableIntStateOf(0) }; var masts by remember { mutableStateOf(setOf<P>()) }; var told by remember { mutableStateOf(false) }; val k = rememberEase(0.0, stage.still); val truth = if (part == 0) c.quarter else c.half; val ok = masts == truth; remember(part) { stage.asked() }
    fun put(p: P) { val q = whole(p); if (told || abs(q.x) > 5 || abs(q.y) > 5 || q == c.p || q == c.q) return; masts = if (q in masts) masts - q else masts + q; sounds.pop() }
    fun done() { told = true; stage.answered(Told("find-pin", if (part == 0) 0.85 else 0.6, Crane.words(truth), if (part == 0) mapOf(Bug.HALF to Crane.words(c.half)) else emptyMap()), Crane.words(masts), stage = 3, turned = if (part == 0) 90.0 else 180.0); if (ok) sounds.good() else sounds.thud(); k.set(0.0); k.go(1.0, 1600) }
    Place(t, if (!told) (if (part == 0) "The hook made a 'quarter turn' from P to Q: tap 'every' place for the mast." else "Now a 'half turn' from P to Q: tap 'every' place for the mast.") else if (part == 0) (if (ok) "Yes, 'two': one on each side of PQ." else "There are 'two', one on each side of PQ.") else if (ok) "Yes, only 'one': halfway." else "Only 'one': halfway from P to Q.",
        if (told) "" else "A mast stands still, on a cross.", pad = { if (!told) { Plate(t, if (masts.isEmpty()) "no mast yet" else if (masts.size == 1) "one mast" else "${masts.size} masts"); Go(t, "Done", masts.isNotEmpty()) { done() } } else Go(t, "Next") { if (part == 0) { part = 1; masts = emptySet(); told = false; k.set(0.0) } else onNext() } }, low = 105) { area -> val plot = remember(area) { Plot(Rect(Offset.Zero, area), Span(P(-5.4, -5.4), P(5.4, 5.4))) }
        Backdrop { val r = Random(3); drawRect(Color(0xFFEFDDA6)); repeat(170) { val o = Offset(r.nextFloat() * size.width, r.nextFloat() * size.height); drawCircle(Color(0xFFD8BF7C), (1 + r.nextFloat() * 1.8f).dp.toPx(), o) }; crosses(plot, 1.0, Color(0xFFA68A45), 4.dp.toPx()) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A building site from above, with places P and Q"; shows(Seen(if (told) "TOLD$part" else "ASK$part", plot::at, c)) }.placing(plot, 0.0, { !told }, { put(it) }, {})) { val p = Plot(plot.rect, plot.bounds)
            for ((q, col) in listOf(c.p to Color(0xFF9A3B00), c.q to Color(0xFF9A3B00))) { val o = p.at(q); drawRoundRect(Color(0x33000000), o - Offset(p.scale * 0.42f, p.scale * 0.38f), Size(p.scale * 0.9f, p.scale * 0.9f), CornerRadius(4.dp.toPx())); drawRoundRect(if (q == c.p) Color(0xFFF0A24A) else Color(0xFFF7C988), o - Offset(p.scale * 0.45f, p.scale * 0.45f), Size(p.scale * 0.9f, p.scale * 0.9f), CornerRadius(4.dp.toPx())); drawRoundRect(col, o - Offset(p.scale * 0.45f, p.scale * 0.45f), Size(p.scale * 0.9f, p.scale * 0.9f), CornerRadius(4.dp.toPx()), style = Stroke(2.dp.toPx(), pathEffect = if (q == c.p) PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())) else null)); for (i in listOf(-1f, 1f)) drawLine(col, o - Offset(p.scale * 0.45f, p.scale * 0.45f * i), o + Offset(p.scale * 0.45f, p.scale * 0.45f * i), 1.5.dp.toPx()) }
            if (told) for ((i, m) in truth.sortedBy { it.x }.withIndex()) { val by = short((c.q - m).dir - (c.p - m).dir).let { if (abs(abs(it) - 180) < 1e-6) 180.0 else it }; val col = listOf(Color(0xFF14508F), Color(0xFF97104F))[i]; arc(p, Circle(m, m far c.p), (c.p - m).dir, by * k.v, col, 3.dp); side(p, m, m + P.polar(m far c.p, (c.p - m).dir + by * k.v), Color(0xFFD79A00), 6.dp); side(p, m, m + P.polar(m far c.p, (c.p - m).dir + by * k.v), Color(0xFF3A3010), 1.5.dp, dash = true); mast(p, m, col) }
            for (m in masts) { if (!told || m !in truth) mast(p, m, if (told) Color(0xFF9C9480) else Color(0xFF3A3010)); if (told && m !in truth) { val o = p.at(m); val e = 9.dp.toPx(); drawLine(Color(0xFFC0392B), o - Offset(e, e), o + Offset(e, e), 3.dp.toPx(), StrokeCap.Round); drawLine(Color(0xFFC0392B), o - Offset(e, -e), o + Offset(e, -e), 3.dp.toPx(), StrokeCap.Round) } }
            p.ink.dot(p.at(c.p), p.scale * 0.6f); p.ink.dot(p.at(c.q), p.scale * 0.6f); names(p, set, listOf(name("P", c.p, Hue.site.ink, 22f), name("Q", c.q, Hue.site.ink, 22f)), Color(0xFFEFDDA6)) }
        // Without a finger: the crosses round the middle, right ones and others alike.
        if (!told) for (m in remember { (c.quarter + c.half + (-2..2).flatMap { x -> listOf(P(2 * x, 3), P(2 * x, 0), P(2 * x, -3)) }).filter { it != c.p && it != c.q }.distinct().sortedWith(compareBy({ -it.y }, { it.x })) }) QuietSpot("Cross ${say(m)}", plot.at(m)) { put(m) } } }
private fun DrawScope.mast(p: Plot, at: P, color: Color) { val o = p.at(at); val r = p.scale * 0.34f; drawRect(Color(0x33000000), o - Offset(r * 0.85f, r * 0.8f), Size(2 * r, 2 * r)); drawRect(Color(0xFFFFC928), o - Offset(r, r), Size(2 * r, 2 * r)); drawRect(color, o - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(2.5.dp.toPx())); drawLine(color, o - Offset(r, r), o + Offset(r, r), 2.dp.toPx()); drawLine(color, o - Offset(r, -r), o + Offset(r, -r), 2.dp.toPx()); p.ink.dot(o, r * 1.3f) }

// ------------------------------------------------------------------------------------------------ in words

@Composable
private fun InWords(stage: Stage, table: Boolean, onNext: () -> Unit) { val t = Hue.sheet; val sounds = LocalSounds.current; val who = remember { stage.scene().who }; var said by remember { mutableStateOf<String?>(null) }; val k = rememberEase(0.0, stage.still); remember { stage.asked() }
    val faces = "Which way it faces"; val stands = "Where it stands"; val truth = if (table) faces else "no"
    fun say(x: String) { said = x; stage.answered(if (table) Told("enough-said", 0.7, faces) else Told("what-stays", 0.75, "no"), x, guess = if (table) 0.33 else 0.5, stage = 4); if (x == truth) sounds.good() else sounds.pop(); k.go(1.0, 1500) }
    Place(t, if (said == null) (if (table) "$who gave a table a quarter turn clockwise. What can you be 'sure' of now?" else "A map drops on its twin, same side up. Could just 'two' places land on their own twins?") else if (table) (if (said == truth) "Yes. Nobody said round 'which point', so it could stand anywhere." else "Only the way it 'faces'. Nobody said round which point.") else (if (said == truth) "Right: 'one' place can, or 'none', or all of them." else "No: 'one' place can, or 'none', or all of them."),
        if (said == null) "" else if (table) "" else "Two still points would hold it all still.", pad = {
        if (said == null) { if (table) { Line { Card(faces, size = 16) { say(faces) }; Card(stands, size = 16) { say(stands) } }; Card("Both", size = 16) { say("both") } } else Line { Card("Yes, it could", size = 18) { say("yes") }; Card("No, never", size = 18) { say("no") } } } else Go(t, "Finish", onTap = onNext) }, low = 113) { area -> val plot = remember(area) { Plot(Rect(Offset.Zero, area), Span(P(-5.6, -5.6), P(5.6, 5.6))) }
        Backdrop { squared(plot, null, numbers = false); if (!table) { land(plot, Move.STAY, Color(0xFF14508F), 1f); land(plot, Move.spin(P(1.2, 0.6), 24.0), Color(0xFFB01457), 0.8f) } }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = if (table) "A table on squared paper" else "Two maps"; shows(Seen(if (said == null) "WORDS" else "TOLD", plot::at, truth)) }) { val p = Plot(plot.rect, plot.bounds)
            if (table) { if (said != null) for (e in Said(true, 90, -1, null).ends(List(10) { P.polar(1.4 + (it * 3 % 10) * 0.32, 137.5 * it) })) furniture(p, P.O, e, Color(0xFFF2A9C6), Color.White, Color(0xFFB01457), 0.75f * k.f); furniture(p, P.O, Move.STAY, Color(0xFF5C97CC), Color(0xFFBBDDF5), Color(0xFF14508F)) }
            else if (said != null) pushPin(p.at(P(1.2, 0.6)), lift = 1 - k.f) } } }
/** An island on a map sheet. */
private fun DrawScope.land(p: Plot, m: Move, color: Color, a: Float) = moved(p, m) { val o = p.at(P(-3.8, 3.2)); val s = Size(p.px(7.6), p.px(6.4)); drawRoundRect(color.copy(alpha = 0.10f), o, s, CornerRadius(8.dp.toPx())); drawRoundRect(color.copy(alpha = a), o, s, CornerRadius(8.dp.toPx()), style = Stroke(2.dp.toPx())); val c = List(14) { val d = 360.0 / 14 * it; P(0.2, -0.1) + P.polar(1.7 + 0.5 * kotlin.math.sin(it * 2.3) + 0.35 * kotlin.math.cos(it * 1.1), d) }.map(p::at); drawPath(Path().apply { val s0 = (c.last() + c[0]) / 2f; moveTo(s0.x, s0.y); for (i in c.indices) { val e = (c[i] + c[(i + 1) % c.size]) / 2f; quadraticTo(c[i].x, c[i].y, e.x, e.y) }; close() }, color.copy(alpha = a), style = Stroke(2.5.dp.toPx())); for (q in listOf(P(0.9, 0.8), P(-0.7, 0.3), P(0.3, -1.0))) drawCircle(color.copy(alpha = a), 3.5.dp.toPx(), p.at(q)); drawLine(color.copy(alpha = a), p.at(P(-0.7, 0.3)), p.at(P(0.3, -1.0)), 1.5.dp.toPx()); drawLine(color.copy(alpha = a), p.at(P(0.9, 0.8)), p.at(P(0.3, -1.0)), 1.5.dp.toPx()) }
