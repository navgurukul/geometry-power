package org.navgurukul.geometry.g21

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

// Flags from one strip. Cloth hangs from its roll; every second flag is cut the other way up, so two flags use one box of cloth.

internal val MARKET = down(Color(0xFFFFD98A), Color(0xFFFFC05A), Color(0xFFF59A3B))
private val cloth = Color(0xFF1F6FA8); private val clothDark = Color(0xFF124A75)
private val dyes = listOf(Color(0xFFE23D5B), Color(0xFFFFF3D6), Color(0xFF2FA36B), Color(0xFFFFD23F), Color(0xFF8D4FC1), Color(0xFFFF7F50))

/** The strip: [wide] cm along it for each flag, [long] cm across. [end]: where the cloth is pulled to. */
internal class Roll(val n: Int, val wide: Double, val long: Double) {
    val need = Flags.strip(n, wide); val most = n * wide + wide
    var end by mutableDoubleStateOf(wide * 1.5); var lean by mutableDoubleStateOf(0.0)
    /** The loose flag: how far down the strip it starts, and whether it was turned over. */
    var loose by mutableDoubleStateOf(wide * 2.1); var over by mutableStateOf(false)
    /** How far up it can go before it meets the first flag. */
    val stop get() = if (over) wide / 2 else wide
    /** How many flags have been cut, with parts of a cut. */
    var cut by mutableFloatStateOf(0f)
    val fits get() = min(n, Flags.fit(end, wide))
}
internal enum class Do1 { LAY, PULL, LEAN, REST }

@Composable
internal fun FlagWay(stage: Stage) { var at by remember { mutableIntStateOf(0) }; val r = remember { if (stage.depth >= 2) Roll(8, 20.0, 40.0) else Roll(6, 20.0, 30.0) }; val last = remember { Make.of(Make.TRI, stage.rng, stage.world) }
    if (at == 0) Bunting(stage, r) { at = 1 } else AskView(stage, last) { stage.done(Keep.flag(r.wide, r.long)) } }

@Composable
private fun Bunting(stage: Stage, r: Roll, onDone: () -> Unit) { var step by remember { mutableStateOf(if (stage.depth >= 2) "bet" else "lay") }; var note by remember { mutableStateOf("") }; var moved by remember { mutableStateOf(false) }; var typed by remember { mutableStateOf("") }; var said by remember { mutableStateOf<String?>(null) }; var bet by remember { mutableStateOf(0.0) }; val sounds = LocalSounds.current
    LaunchedEffect(step) { if (step == "bet" || step == "one") stage.asked() }
    val box = r.wide * r.long; val one = num(box / 2); val w = nice(r.wide); val l = nice(r.long)
    val betQ = remember { Q(Make.TRI, 0.34, num(r.need), mapOf(Bug.HALF to num(r.n * r.wide)), Task.Tri(r.wide, r.long, r.wide / 2, null, null), "", "cm", emptyList(), 2) }
    val oneQ = remember { Q(Make.TRI, 0.24, one, mapOf(Bug.HALF to num(box)), Task.Tri(r.wide, r.long, r.wide / 2, null, null), "", "cm²", emptyList(), 2) }
    fun lay() { if (r.over && same(r.loose, r.stop, 0.6)) { r.loose = r.stop; step = "laid"; sounds.good() } else if (!r.over && r.loose <= r.stop + 0.6) { note = "bump"; sounds.thud() } else { note = "gap"; sounds.thud() } }
    fun pulled() { bet = r.end; stage.answered(betQ, num(r.end), guess = 0.08, stage = 2, turned = 0.0, look = lookAt(tri(r.wide, r.long, r.wide / 2), 90.0)); step = "cutting"; r.cut = 0f; sounds.pop() }
    val say = when (step) {
        "lay" -> when (note) { "bump" -> "A whole piece is 'lost' between them. What if the next is turned over?"; "gap" -> "There is still 'bare' cloth above it. Slide it further up."; else -> "One flag is cut. Slide the next one up, and waste as 'little' as you can." }
        "laid" -> "Edge to edge: between the two, 'nothing' is lost."
        "bet" -> "Pull out just enough cloth for ${r.n} flags, '$w wide' and '$l long'."
        "cutting" -> "Snip, snip…"
        "short" -> "Only '${r.fits}' came out. ${r.n} flags need a 'longer' strip: pull again."
        "spare" -> "All ${r.n} came out, with '${nice(r.end - r.need)} cm' to spare. How little would do?"
        "again" -> "Pull the cloth to just the right length for ${r.n} flags."
        "enough" -> if (bet == r.need) "Just enough! Each flag needs only 'half' its width more, for they share." else "'${nice(r.need)} cm', not ${nice(r.n * r.wide)}. Turned over, each flag shares the 'box' of the next."
        "one" -> "So how much cloth is in 'one' flag, $w wide and $l long?"
        "told" -> if (right(said ?: "", one)) "Yes: the two end pieces make 'one' more flag. The box is $w × $l." else "The two end pieces make 'one' more flag. So one flag is 'half' of $w × $l."
        else -> if (moved) "The tips moved, and every flag still 'covers' ${nice(box / 2)}. No cloth came or went." else "Now slide the tips sideways. Will a flag take 'more' cloth?" }
    Place(say, MARKET, high = 130, pad = { when (step) {
        "lay" -> Reach { Pick("Turn it over", on = r.over) { r.over = !r.over; note = ""; moved = true; r.loose = max(r.loose, r.stop) }; Pick("Slide up") { r.loose = r.stop; moved = true; note = "" }; Go("Cut", moved) { lay() } }
        "laid" -> Go("Go on") { r.end = r.wide * 1.5; step = "bet"; moved = false }
        "bet", "short", "spare" -> { Reach { Pick("Up 10", enabled = r.end > r.wide) { r.end -= 10; r.cut = 0f; moved = true; if (step != "bet") step = "again" }; Sum("${nice(r.end)} cm"); Pick("Down 10", enabled = r.end < r.most) { r.end += 10; r.cut = 0f; moved = true; if (step != "bet") step = "again" } }; if (step == "bet") Go("Cut here", moved) { pulled() } }
        "again" -> { Reach { Pick("Up 10", enabled = r.end > r.wide) { r.end -= 10 }; Sum("${nice(r.end)} cm"); Pick("Down 10", enabled = r.end < r.most) { r.end += 10 } }; Go("Cut here") { r.cut = 0f; step = "cutting"; sounds.pop() } }
        "enough" -> { Sum("(${r.n} + 1) × ${nice(r.wide / 2)} = '${nice(r.need)} cm'"); Go("Go on") { step = "one" } }
        "one" -> Keys(typed, { typed = it }, "cm²") { t -> said = t; stage.answered(oneQ.heard(t), t, right(t, one), stage = 2, turned = 0.0, look = lookAt(tri(r.wide, r.long, r.wide / 2), 90.0)); if (right(t, one)) sounds.good(); step = "told" }
        "told" -> { Sum("$w × $l ÷ 2 = '${nice(box / 2)} cm²'"); Go("Go on") { step = "lean"; moved = false } }
        "lean" -> { Reach { Pick("Tips up") { r.lean = max(-1.5 * r.wide, r.lean - r.wide / 2); moved = true }; Pick("Tips down") { r.lean = min(1.5 * r.wide, r.lean + r.wide / 2); moved = true } }; Go("Go on", moved, onClick = onDone) } } }) {
        StripScene(stage.still, r, when (step) { "lay" -> Do1.LAY; "bet", "short", "spare", "again" -> Do1.PULL; "lean" -> Do1.LEAN; else -> Do1.REST }, step, cutting = step == "cutting", halves = step == "one" || step == "told", joined = step == "told", bought = step in setOf("enough", "short", "spare"),
            onMoved = { moved = true; if (step == "lay") note = "" else if (step == "short" || step == "spare") { step = "again"; r.cut = 0f } }, onCut = { step = if (r.fits < r.n) "short" else if (r.end > r.need + 0.1) "spare" else "enough"; if (step == "enough") sounds.good() else sounds.thud() }) } }

private val one = Path(); private val two = Path(); private val rope = Path()

@Composable
private fun BoxWithConstraintsScope.StripScene(still: Boolean, r: Roll, doing: Do1, step: Any?, cutting: Boolean, halves: Boolean, joined: Boolean, bought: Boolean, onMoved: () -> Unit, onCut: () -> Unit) {
    val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val dashes = remember(d) { Dashes(d) }; val sounds = LocalSounds.current; val buzz = rememberBuzz()
    // One flag close up, or the whole strip.
    val near = doing == Do1.LAY || halves || doing == Do1.LEAN || step == "laid"; val tall = if (near) r.wide * (if (doing == Do1.LEAN) 5.2 else 3.4) else r.most; val top = 40 * d; val u = min((h - top - 30 * d) / tall.toFloat(), (w - (if (near) 110 else 170) * d) / r.long.toFloat()); val x0 = if (near) (w - u * r.long.toFloat()) / 2 + 12 * d else 62 * d
    val awake = rememberAwake(); var join by remember(joined) { mutableFloatStateOf(0f) }; val t by rememberFrames(true, awake) { dt -> if (joined) join = if (still) 1f else min(1f, join + dt / 1.1f); if (cutting) { val was = r.cut.toInt(); r.cut = if (still) r.fits.toFloat() else min(r.fits.toFloat(), r.cut + dt * 5f); if (r.cut.toInt() != was) sounds.note(420.0 + 40 * r.cut, 60, 0.12f); if (r.cut >= r.fits) onCut() } }
    // Roofs and domes of the town, far down the street.
    val town = remember(w, h) { Path().apply { val g = Random(4); var x = -10 * d; moveTo(x, h); while (x < w) { val k = (26 + 40 * g.nextFloat()) * d; val up = h - (34 + 62 * g.nextFloat()) * d; lineTo(x, up); if (g.nextInt(3) == 0) { cubicTo(x, up - 0.7f * k, x + k, up - 0.7f * k, x + k, up) } else if (g.nextBoolean()) { lineTo(x + k / 2, up - 12 * d); lineTo(x + k, up) } else lineTo(x + k, up); x += k }; lineTo(x, h); close() } }
    fun at(p: P) = Offset(x0 + u * p.x.toFloat(), top + u * p.y.toFloat())
    val grab = remember { doubleArrayOf(0.0, 0.0) }
    val says = when (doing) { Do1.LAY -> "A strip of cloth hanging from its roll. One flag is cut at the top. The loose flag is ${tenth(r.loose)} centimetres down${if (r.over) ", turned over" else ""}."; Do1.PULL -> "The cloth is pulled out to ${nice(r.end)} centimetres."; Do1.LEAN -> "Flags side by side on the strip. Their tips can be slid."; else -> "A strip of cloth cut into flags." }
    Canvas(Modifier.fillMaxSize().testTag("strip").wakes(awake).semantics { contentDescription = says }.fingerFor(step, onDown = { p -> grab[0] = p.y.toDouble(); grab[1] = when (doing) { Do1.LAY -> r.loose; Do1.PULL -> r.end; else -> r.lean }; doing != Do1.REST },
        onMove = { p, _ -> val by = (p.y - grab[0]) / u; when (doing) { Do1.LAY -> { val was = r.loose; r.loose = (grab[1] + by).coerceIn(r.stop, r.wide * 2.4); if (r.loose == r.stop && was != r.stop) { sounds.thud(); buzz() }; onMoved() }
            Do1.PULL -> { val n = (Math.round((grab[1] + by) / 10) * 10.0).coerceIn(r.wide, r.most); if (n != r.end) { r.end = n; sounds.note(200 + n, 30, 0.06f); onMoved() } }; Do1.LEAN -> { r.lean = (grab[1] + by).coerceIn(-1.5 * r.wide, 1.5 * r.wide); onMoved() }; Do1.REST -> {} } })) {
        drawCircle(Color.White.copy(alpha = 0.22f), 120 * d, Offset(w * 0.85f, 30 * d)); drawPath(town, Color(0xFFC96A1E).copy(alpha = 0.35f))
        val end = if (near) tall else r.end; val x1 = x0 + u * r.long.toFloat(); val yEnd = top + u * end.toFloat()
        // The cloth, with its woven border lines.
        drawRect(Color.Black.copy(alpha = 0.18f), Offset(x0 + 4 * d, top), Size(x1 - x0, yEnd - top + 3 * d)); drawRect(cloth, Offset(x0, top), Size(x1 - x0, yEnd - top)); drawRect(Color(0xFFE9B949), Offset(x0, top), Size(2.5f * d, yEnd - top)); drawRect(Color(0xFFE9B949), Offset(x1 - 2.5f * d, top), Size(2.5f * d, yEnd - top))
        fun flag(ps: List<P>, c: Color, line: Color = Color.White, lift: Float = 0f, into: Path = one, alpha: Float = 1f) { into.trace(ps.map(::at)); if (lift > 0) { val cv = drawContext.canvas; cv.save(); cv.translate(3 * d * lift, 7 * d * lift); drawPath(into, Color.Black.copy(alpha = 0.18f)); cv.restore() }; drawPath(into, c.copy(alpha = alpha)); drawPath(into, line, style = Stroke(1.8f * d, join = StrokeJoin.Round)) }
        fun put(up: Boolean, y: Double, lean: Double = 0.0) = if (up) listOf(P(0.0, y), P(0.0, y + r.wide), P(r.long, y + r.wide / 2 + lean)) else listOf(P(r.long, y + lean), P(r.long, y + r.wide + lean), P(0.0, y + r.wide / 2))
        fun size(up: Boolean, y: Double) { val a = at(P(if (up) 0.0 else r.long, y)); val b = at(P(if (up) 0.0 else r.long, y + r.wide)); val k = if (up) -1 else 1; span(a, b, 11 * d * -k, d, Hue.along); label(set, "${nice(r.wide)}", mix(a, b, 0.5f) + Offset(k * 28 * d, 0f), d, Hue.along) }
        when {
            doing == Do1.LAY || step == "laid" -> { flag(put(true, 0.0), dyes[0]); size(true, 0.0); if (!r.over && r.loose <= r.stop + 0.6) { two.trace(listOf(P(0.0, r.wide), P(r.long, r.wide / 2), P(r.long, r.wide * 1.5)).map(::at)); strokes(two, d, Color.White.copy(alpha = 0.7f)) }
                val c = put(!r.over, r.loose); flag(c, dyes[1], Color(0xFF8A6D2B), if (doing == Do1.LAY) 1f else 0f); if (doing == Do1.LAY) grip(at(c.reduce(P::plus) / 3.0), Offset(0f, 1f), d, Hue.deep, 0.5f + 0.5f * sin(t * 3)) }
            halves -> { // one box of cloth: a flag in the middle and two half flags; joined, the halves make a second flag
                val y = r.wide; val lower = join.let(::ease); val b = listOf(P(0.0, y), P(r.long, y), P(r.long, y + r.wide), P(0.0, y + r.wide)); flag(put(true, y), dyes[0]); two.trace(b.map(::at)); val half1 = listOf(P(0.0, y), P(r.long, y), P(r.long, y + r.wide / 2)); val half2 = listOf(P(0.0, y + r.wide), P(r.long, y + r.wide), P(r.long, y + r.wide / 2)).map { it + P(0.0, r.wide * -0.0) }
                val slide = r.wide * lower; flag(half1.map { it + P(0.0, slide) }, dyes[1], Color(0xFF8A6D2B)); flag(half2, dyes[1], Color(0xFF8A6D2B)); drawPath(two, Color.White, style = Stroke(2.6f * d, pathEffect = dashes.long)); size(true, y); val m = at(P(0.0, y)); val e = at(P(r.long, y)); span(m, e, -10 * d, d, Hue.up); label(set, "${nice(r.long)} long", mix(m, e, 0.5f) + Offset(0f, -26 * d), d, Hue.up) }
            doing == Do1.LEAN -> { for (i in 0..5) { val y = i * r.wide / 2 + r.wide * 0.9; val ps = put(i % 2 == 0, y, r.lean); flag(ps, dyes[i % 6]); if (i == 2) { val c = at(ps.reduce(P::plus) / 3.0); label(set, "${nice(r.wide * r.long / 2)}", c, d, Hue.cover) } }; val g = at(P(r.long, 1.9 * r.wide + r.wide / 2 + r.lean)); grip(g + Offset(16 * d, 0f), Offset(0f, 1f), d, Hue.deep, 0.5f + 0.5f * sin(t * 3)) }
            else -> { // the whole strip: chalk marks for cloth not yet cut, and the flags as they come out
                val done = r.cut.toInt(); for (i in 0 until done) flag(Flags.flag(i, r.wide, r.long).map { P(it.x, it.y) }, dyes[i % 6]); if (done < r.fits && cutting) { val ps = Flags.flag(done, r.wide, r.long); one.trace(ps.map(::at)); drawPath(one, Color.White, style = Stroke(2 * d, pathEffect = dashes.fine)) }
                if (r.cut <= 0f && !cutting) { one.trace(Flags.flag(0, r.wide, r.long).map(::at)); drawPath(one, Color.White.copy(alpha = 0.8f), style = Stroke(1.8f * d, pathEffect = dashes.fine)); size(true, 0.0) }
                if (bought && done > 0) { val left = r.end - Flags.strip(done, r.wide); if (left > 0.5 && done == r.n) { val y = at(P(0.0, r.need)).y; drawLine(Color.White, Offset(x0, y), Offset(x1, y), 2 * d, pathEffect = dashes.fine) } }
                // A tailor's rule beside the strip.
                val ry0 = at(P(0.0, r.most)).y; val rx = x1 + 9 * d; drawRect(Color(0xFFFFF3CF), Offset(rx, top), Size(10 * d, ry0 - top)); drawRect(Color(0xFF8A5A12), Offset(rx, top), Size(10 * d, ry0 - top), style = Stroke(1.2f * d)); for (c in 1 until (r.most / 10).toInt()) { val y = at(P(0.0, c * 10.0)).y; drawLine(Color(0xFF8A5A12), Offset(rx, y), Offset(rx + (if (c % 5 == 0) 10 else 5) * d, y), 1.4f * d) }
                // The ones that are cut hang on a rope in the evening air.
                val rx0 = x1 + 34 * d; val rx1 = w - 8 * d; val sag = 26 * d; val ry = top + 26 * d; fun ropeAt(k: Float) = Offset(rx0 + (rx1 - rx0) * k, ry + sag * 4 * k * (1 - k))
                val rows = 2; val per = (r.n + 1) / rows
                for (row in 0 until rows) { val dy = row * (u * 0 + 96 * d); rope.rewind(); for (j in 0..14) ropeAt(j / 14f).let { p -> if (j == 0) rope.moveTo(p.x, p.y + dy) else rope.lineTo(p.x, p.y + dy) }; drawPath(rope, Color(0xFF7A4A10), style = Stroke(2.2f * d)); val fw = min((rx1 - rx0) / (per + 0.6f), 34 * d); val fl = fw * (r.long / r.wide).toFloat().coerceAtMost(1.6f)
                    for (j in 0 until per) { val i = row * per + j; if (i >= done) break; val c = ropeAt((j + 0.8f) / (per + 0.6f)) + Offset(0f, dy); rotate(5f * sin(t * 1.6f + i), c) { one.trace(listOf(c + Offset(-fw / 2, 0f), c + Offset(fw / 2, 0f), c + Offset(0f, fl))); drawPath(one, dyes[i % 6]); drawPath(one, Color.White, style = Stroke(1.5f * d, join = StrokeJoin.Round)) } } }
                drawLine(Color.White, Offset(x0 - 6 * d, yEnd), Offset(x1 + 6 * d, yEnd), 2.4f * d, pathEffect = dashes.fine); label(set, "${nice(r.end)} cm", Offset(x1 + 54 * d, yEnd - 2 * d), d, Hue.along, size = 16f); if (doing == Do1.PULL) grip(Offset((x0 + x1) / 2, yEnd), Offset(0f, 1f), d, Hue.deep, 0.5f + 0.5f * sin(t * 3))
                label(set, "${nice(r.long)}", Offset((x0 + x1) / 2, top + 12 * d), d, Hue.up, size = 14f) } }
        // The roll it hangs from.
        val ry = top - 14 * d; drawLine(Color(0xFF6B4423), Offset(x0 - 26 * d, ry), Offset(x1 + 26 * d, ry), 7 * d, StrokeCap.Round); drawRoundRect(clothDark, Offset(x0 - 3 * d, ry - 16 * d), Size(x1 - x0 + 6 * d, 32 * d), CornerRadius(14 * d)); drawRoundRect(cloth, Offset(x0 - 3 * d, ry - 16 * d), Size(x1 - x0 + 6 * d, 22 * d), CornerRadius(11 * d)); for (k in 0..2) drawLine(Color(0xFF7DB8E0).copy(alpha = 0.5f), Offset(x0 + 6 * d, ry + (k * 5 - 8) * d), Offset(x1 - 6 * d, ry + (k * 5 - 8) * d), 1.2f * d)
    }
}
