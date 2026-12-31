package org.navgurukul.geometry.g02

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlinx.coroutines.delay
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz

/** A swept courtyard with a rangoli ring. */
internal object Yard { val ground = Brush.verticalGradient(listOf(Color(0xFF8E3F2B), Color(0xFF6E2C1D))); val bed = Color(0xFF7D3524); val edge = Color(0xFFB9694F); val chalk = Color(0xFFFFF6E6)
    val powder = mapOf(Name.ACUTE to Color(0xFFFFD23F), Name.OBTUSE to Color(0xFFFF8FB8), Name.REFLEX to Color(0xFF8FD3FF)) }
private const val CELLS = 72
/** The name of every place in cell [i], which lies between 5i and 5i + 5 degrees and never holds a square or a straight line. */
internal fun nameOfCell(i: Int) = nameOf(5 * i + 2.5)!!
/** Grains of powder, the same every time. */
private val GRAINS = Random(5).let { r -> List(CELLS) { List(7) { Triple(r.nextFloat(), r.nextFloat(), r.nextFloat()) } } }

/** The ring as it lies on the ground: [painted] cells, [fade] strong, single [dots] and the names. Turns go round in direction [way] from [s]. Hundreds of grains, so it has a layer of its own and is drawn again only when paint is added. */
private fun DrawScope.bed(c: Offset, u: Float, s: Double, way: Int, painted: Set<Int>, fade: Float, dots: Set<Name>, says: (Name) -> Boolean, /** The name whose usual place the line crosses: it moves aside. */ crossed: Name?, set: org.navgurukul.geometry.kit.geo.GeoSetter, spent: Boolean) {
    val mid = 118 * u; val wide = 40 * u; fun dir(x: Double) = s + way * x
    drawCircle(Yard.bed, mid, c, style = Stroke(wide + 6 * u)); for (r in listOf(95f, 141f)) drawCircle(Yard.edge, r * u, c, style = Stroke(1.5.dp.toPx()))
    val box = Size(mid * 2, mid * 2)
    val a = fade; for (i in painted) { val col = Yard.powder.getValue(nameOfCell(i)); drawArc(col.copy(alpha = 0.88f * a), -dir(i * 5.0).toFloat(), -5.4f * way, false, c - Offset(mid, mid), box, style = Stroke(wide))
        for ((x, y, z) in GRAINS[i]) drawCircle(if (z > 0.5f) Color.White.copy(alpha = 0.55f * a) else Color(0x33501A10), (0.8f + 1.3f * z) * u, c + ray(dir(i * 5.0 + 5 * x)) * (mid + (y - 0.5f) * wide * 0.96f)) }
    for (n in dots) { val p = c + ray(dir(MIDDLE.getValue(n))) * mid; drawCircle(Yard.bed, 15 * u, p); drawCircle(Color.White, 10 * u, p); drawCircle(Hue.deep, 10 * u, p, style = Stroke(2 * u)) }
    for (n in Name.entries) if (says(n)) roundWord(set, n.word, c, if (n == Name.RIGHT || n == Name.STRAIGHT) 157 * u else mid, dir(MIDDLE.getValue(n) + if (n == crossed) 24 else 0), if (n == Name.RIGHT || n == Name.STRAIGHT) Yard.chalk else Hue.ink, 15f)
    if (spent) for (i in 0 until 24) drawCircle(Yard.powder.values.elementAt(i % 3), 2.6f * u, c + ray(s + 7.5 + i * 15) * 84f * u) }
/** The two lines on the ring, with the turn [t] between them. */
private fun DrawScope.lines(c: Offset, u: Float, s: Double, way: Int, t: Double?) { fun dir(x: Double) = s + way * x
    val long = 140 * u; if (t != null) { wedge(c, 44 * u, s, way * t, Hue.turn.copy(alpha = 0.4f)); if (abs(t - 90) < 0.6) squareMark(c, s, way, 26 * u, Hue.turn) else turnArc(c, 44 * u, s, way * t, Hue.turn, 4.dp) }
    drawLine(Yard.chalk, c, c + ray(s) * long, 3.dp.toPx(), StrokeCap.Round); drawCircle(Yard.chalk, 5.dp.toPx(), c + ray(s) * long)
    if (t != null) { val e = c + ray(dir(t)) * long; drawLine(Color(0xFFFFE9B8), c, e, 5.dp.toPx(), StrokeCap.Round) }
    drawCircle(Color(0xFFFFE9B8), 5.dp.toPx(), c) }

private enum class Yell { ELLA, OBTUSE, REFLEX, DOTS, CALLS, END }

/** Every place on the ring where a name is true gets its colour. Ella paints the first, half of the second, none of the third. */
@Composable
internal fun PaintNames(stage: Stage) {
    val still = stage.still; val set = rememberGeo(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val dens = LocalDensity.current
    val way = remember { if (stage.rng.nextBoolean()) 1 else -1 }; var s by remember { mutableDoubleStateOf(Corner(70, 100, 26, way = way).sat(stage.pose(), stage.rng).s) }
    var beat by remember { mutableStateOf(Yell.ELLA) }; val painted = remember { mutableStateSetOf<Int>() }; val dots = remember { mutableStateSetOf<Name>() }
    // Where the turning line is now: 0 to 360 round from the start line.
    var t by remember { mutableDoubleStateOf(0.0) }; val brush = rememberSpin(0.0, still); var ella by remember { mutableStateOf(false) }; var stray by remember { mutableStateOf<Name?>(null) }; val puff = rememberGlide(still, start = 1.0); var puffAt by remember { mutableDoubleStateOf(0.0) }; var first by remember { mutableStateOf<Double?>(null) }
    val calls = remember { listOf(Name.OBTUSE, Name.REFLEX, Name.ACUTE).shuffled(stage.rng) }; var call by remember { mutableIntStateOf(0) }; var said by remember { mutableStateOf<Called?>(null) }; val show = rememberGlide(still); val results = remember { mutableStateListOf<Called>() }
    val want = when (beat) { Yell.ELLA -> Name.ACUTE; Yell.OBTUSE -> Name.OBTUSE; else -> Name.REFLEX }
    val here = if (ella) brush.at else t
    fun whole(n: Name) = (0 until CELLS).all { nameOfCell(it) != n || it in painted }
    val all = beat < Yell.DOTS && whole(want) || beat == Yell.DOTS && dots.size == 2

    fun lay(i: Int) { if (nameOfCell(i) == want) { if (painted.add(i)) { if (whole(want)) sounds.good() } } else { if (stray == null || nameOfCell(i) != stray) { stray = nameOfCell(i); puffAt = i * 5.0 + 2.5; puff.set(0.0); puff.run(600) } } }
    /** Paints every cell that the line crosses going from [a] to [b], a short way. */
    fun sweep(a: Double, b: Double) { val lo = floor(min(a, b) / 5).toInt(); val hi = floor((maxOf(a, b) - 0.01) / 5).toInt(); for (i in lo..hi) lay(i.mod(CELLS)) }
    fun ellaPaints(from: Double, to: Double) { ella = true; brush.set(from); if (still) { sweep(from, to); t = to; ella = false } else brush.walk(to, 6500) { sweep(from, to); t = to; ella = false } }
    LaunchedEffect(beat) { stray = null; first = null; if (beat == Yell.ELLA) { if (!still) delay(500); ellaPaints(0.0, 90.0) } else if (beat == Yell.OBTUSE) ellaPaints(90.0, 135.0) }
    LaunchedEffect(ella) { if (ella) while (true) { val top = brush.at; val from = if (beat == Yell.ELLA) 0.0 else 90.0; if (top > from + 1) sweep(from, top); delay(60) } }
    /** The paint runs into a gap as wide as a finger at the edge of its place, so that nobody hunts for the last sliver. */
    fun runs() { if (beat != Yell.OBTUSE && beat != Yell.REFLEX) return; val mine = (0 until CELLS).filter { nameOfCell(it) == want }; val left = mine.filter { it !in painted }; if (left.isNotEmpty() && left.all { it < mine.first() + 2 || it > mine.last() - 2 }) { painted += left; stray = null; sounds.good() } }
    fun turnTo(x: Double) { val old = t; t = norm(x); if (beat == Yell.OBTUSE || beat == Yell.REFLEX) { val by = stepFrom(old, t); stray = null; sweep(old, old + by) } }
    fun snapped(x: Double) = restAt(x, calls[call])
    /** Tap where the paint should start, then where it should end. */
    fun tap(x: Double) { if (beat == Yell.CALLS) { t = snapped(x); return }
        if (beat == Yell.DOTS) { t = x; val n = listOf(Name.RIGHT, Name.STRAIGHT).firstOrNull { abs(x - MIDDLE.getValue(it)) < 8 }; if (n != null) { t = MIDDLE.getValue(n); dots += n; stray = null; buzz(); sounds.pop() } else { stray = nameOf(x); sounds.thud() }; return }
        // Where Ella stopped, the paint goes on from her line. On an empty ring one tap says where it starts and the next where it ends.
        // The start line is also where a full turn ends: a tap just beside it, while 'reflex' is painted, means the end.
        val at = if (beat == Yell.REFLEX && x < 12) 360.0 else x; val a = first ?: if (beat == Yell.OBTUSE) t else null; if (a == null) { first = at; t = at; stray = null } else { stray = null; sweep(minOf(a, at), maxOf(a, at)); t = at; first = null; runs() } }
    fun stop() { val p = Called(calls[call], s, t, way); said = p; stage.tell(p, p.given, look = Corner(t.toInt().coerceIn(1, 360), 100, 26, s, way).look()); results += p; painted.clear(); (0 until CELLS).filter { nameOfCell(it) == p.want }.forEach { painted += it }; show.set(0.0); show.run(500); if (p.given == p.want.word) sounds.good() else sounds.thud() }
    fun nextCall() { if (call == calls.size - 1) { beat = Yell.END; (0 until CELLS).forEach { painted += it }; dots += listOf(Name.RIGHT, Name.STRAIGHT); show.set(1.0); return }; call++; said = null; painted.clear(); t = 0.0; s = Corner(70, 100, 26, way = way).sat(stage.pose(), stage.rng).s; stage.asked() }

    val w0 = want.word
    val say = when (beat) {
        Yell.ELLA -> if (!all) "Ella paints every place where the turn is '$w0'." else "The paint stops just before the square corner."
        Yell.OBTUSE -> if (ella) "Next is '$w0'. Ella starts." else if (all) "'Obtuse' goes from a square corner to a straight line." else if (stray == Name.REFLEX) "Past the straight line it is 'reflex'. The powder blows away." else if (stray != null) "Here the turn is '${stray!!.word}'. The powder blows away." else "Your turn. Pull the line on, and finish '$w0'."
        Yell.REFLEX -> if (all) "'Reflex' takes half the ring. The other two take a quarter each." else if (stray != null) "Here the turn is '${stray!!.word}'. The powder blows away." else if (first != null) "Now tap where '$w0' ends." else "Now paint all of '$w0' alone."
        Yell.DOTS -> if (all) "'Right' and 'straight' are only 'one' place each." else if (stray != null) "A turn to there is '${stray!!.word}'." else if (Name.RIGHT !in dots) "Tap the one place where the turn is 'right'." else "Now the one place where it is 'straight'."
        Yell.CALLS -> said.let { p -> if (p == null) "Stop the line where the turn is '${calls[call].word}'." else if (p.given == p.want.word) "Yes, '${p.want.word}'. So are all the coloured places." else if (p.given == NO_ANGLE) "The line has not turned yet." else "That turn is '${p.given}'. The coloured places are '${p.want.word}'." }
        Yell.END -> "Every turn has its name, wherever the first line points." }
    val crossed by remember { derivedStateOf { val x = if (ella) brush.at else t; Yard.powder.keys.firstOrNull { abs(x - MIDDLE.getValue(it)) < 14 } } }
    val drives = beat == Yell.OBTUSE || beat == Yell.REFLEX || beat == Yell.CALLS && said == null || beat == Yell.DOTS && !all
    Place(say, Yard.ground, light = true, pad = {
        Bar { val on = drives && !ella
            if (beat != Yell.ELLA && beat != Yell.END) TurnButton(true, on, true) { first = null; val x = ((t / 5).roundToInt() + way) * 5.0; if (beat == Yell.DOTS) { t = norm(x); stray = null } else turnTo(x) }
            when (beat) { Yell.CALLS -> if (said == null) Go("Stop here", t > 1, true) { stop() } else Go("Next", light = true) { nextCall() }
                Yell.DOTS -> if (all) Go("Next", light = true) { beat = Yell.CALLS; painted.clear(); dots.clear(); t = 0.0; stage.asked() } else Go("Dot here", t > 1, true) { tap(t) }
                Yell.END -> Go("Keep this", light = true) { stage.done(Keepsake("'Acute': before a square corner. 'Obtuse': between square and straight. 'Reflex': past straight.", example = "On a ring they take a quarter, a quarter and half. 'Right' and 'straight' are one place each.")) }
                else -> Go("Next", all && !ella, true) { beat = Yell.entries[beat.ordinal + 1]; if (beat == Yell.DOTS) t = 0.0 } }
            if (beat != Yell.ELLA && beat != Yell.END) TurnButton(false, on, true) { first = null; val x = ((t / 5).roundToInt() - way) * 5.0; if (beat == Yell.DOTS) { t = norm(x); stray = null } else turnTo(x) } }
    }) { w, h ->
        val u = with(dens) { min((w - 6.dp).toPx(), (h - 8.dp).toPx()) / 344f }; val side = with(dens) { (344 * u).toDp() }
        Canvas(Modifier.size(side).graphicsLayer()) { bed(Offset(size.width / 2, size.height / 2), u, s, way, painted, if (beat == Yell.CALLS) show.at else 1f, dots, { n -> when (beat) { Yell.CALLS -> said?.want == n; Yell.END -> n != Name.FULL; else -> n in dots || n in Yard.powder && whole(n) } }, crossed, set, beat == Yell.END) }
        Canvas(Modifier.size(side).testTag("ring").semantics { contentDescription = "A ring to paint. The line is ${whereOf(here)}." }.finger(
            onDown = { p -> val m = Offset(172 * u, 172 * u); val ok = drives && !ella && (p - m).getDistance() in 24 * u..176 * u; ok },
            onMove = { p, by -> val m = Offset(172 * u, 172 * u); if (beat != Yell.DOTS) { val x = norm(way * (dirOf(p - m) - s)); if (abs(stepFrom(t, x)) < 40) turnTo(x) else { val old = norm(way * (dirOf(p - by - m) - s)); t = old; turnTo(x) }; first = null } },
            onUp = { p, tapped -> val x = norm(way * (dirOf(p - Offset(172 * u, 172 * u)) - s)); if (tapped || beat == Yell.DOTS) tap(x) else if (beat == Yell.CALLS) t = snapped(t) else runs() })) {
            val c = Offset(size.width / 2, size.height / 2); lines(c, u, s, way, if (beat == Yell.END) null else here)
            first?.let { drawCircle(Color.White, 6 * u, c + ray(s + way * it) * 118f * u) }
            // Powder that will not stay.
            if (puff.at < 1f && stray != null) for (k in 0 until 14) { val g = GRAINS[k][0]; val e = puff.at; drawCircle(Yard.powder.getValue(want).copy(alpha = 0.8f * (1 - e)), (2f + 2 * g.third) * u, c + ray(s + way * puffAt + (g.first - 0.5) * (10 + 40 * e)) * ((118 + (g.second - 0.3f) * 90 * e) * u)) }
            if (ella || drives && !all) { val e = c + ray(s + way * here) * 118f * u; drawCircle(Color(0x55000000), 13 * u, e + Offset(0f, 2 * u)); drawCircle(Color(0xFFFFE9B8), 11 * u, e); drawCircle(if (beat < Yell.DOTS) Yard.powder.getValue(want) else Color.White, 7 * u, e) } }
        Here { if (drives && !ella) for ((n, d) in listOf("a quarter" to 90.0, "half" to 180.0, "three quarters" to 270.0)) Hush("The place $n of the way round", Offset(with(dens) { w.toPx() } / 2, with(dens) { h.toPx() } / 2) + ray(s + way * d) * 118f * u) { tap(d) } }
    }
}
