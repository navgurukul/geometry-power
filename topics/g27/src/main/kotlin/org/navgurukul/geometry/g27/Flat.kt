package org.navgurukul.geometry.g27

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// Way 2. A museum's light table. Pieces of rim lie on glowing glass: where two rims do not bend alike, light comes through.

private enum class Lay { BET, TRY, CASES, ROLL, MORE, SORT }
/** A piece on the table: the radius of its plate in cm and how much of the rim is left, in degrees. */
private class Bit(val name: String, val r: Double, val by: Double, val seed: Int, val lean: Double, val deep: Double = 0.78) { val sherd = Sherd(90 - by / 2, by, seed, deep) }

@Composable
internal fun FlatWay(stage: Stage) { var ask by remember { mutableStateOf(false) }
    if (ask) { val q = remember { Make.of(stage.rng, Make.PLATE, stage.world, if (stage.depth <= 1) 0.2 else 0.35, if (stage.rng.nextBoolean()) Bug.FLAT else null) }
        AskView(stage, q) { stage.done(Keepsake("A short piece of rim looks flatter than it is. Lay the same stick across: the same gap means the same plate.", if (stage.depth <= 1) "" else "wider plate, smaller gap", if (stage.depth <= 1) "Over an 8 cm stick the big piece rose 6 mm, and so did its twin. The other rose 5." else "Over an 8 cm stick a 20 cm plate rises 8 mm, a 26 cm plate 6 mm, a 34 cm plate 5 mm.")) } }
    else Table(stage) { ask = true } }

@Composable
private fun Table(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val awake = rememberAwake(); val deep = stage.depth >= 2
    val glass = remember { Brush.verticalGradient(listOf(Color(0xFF14233D), Color(0xFF0B1528))) }; val lamp = remember { Brush.verticalGradient(listOf(Color(0xFFFDFBEF), Color(0xFFE9F6F2), Color(0xFFD5ECEB))) }
    var step by remember { mutableStateOf(if (deep) Lay.ROLL else Lay.BET) }
    val first = remember { stage.rng.nextBoolean() }; val tip = remember { stage.rng.nextDouble(-9.0, 9.0) }
    // Two small pieces: one of the big one's plate, one of a plate only 20 cm wide. Which stands left is chance.
    val main = remember { Bit("", 13.0, 118.0, 11, tip, 0.76) }; val broad = remember { Bit("", 17.0, 82.0, 12, tip, 0.82) }
    val small = remember { listOf(Bit("A", if (first) 13.0 else 10.0, 50.0, 7, stage.rng.nextDouble(-24.0, 24.0)), Bit("B", if (first) 10.0 else 13.0, 50.0, 3, stage.rng.nextDouble(-24.0, 24.0))) }; val same = if (first) "A" else "B"
    val cased = remember { val w = stage.rng.nextBoolean(); listOf(Bit("A", if (w) 17.0 else 13.0, if (w) 35.0 else 45.0, 5, stage.rng.nextDouble(-30.0, 30.0)), Bit("B", if (w) 13.0 else 17.0, if (w) 45.0 else 35.0, 9, stage.rng.nextDouble(-30.0, 30.0))) }; val casedSame = if (cased[0].r == 13.0) "A" else "B"
    val heap = remember { listOf(Triple(13.0, 44.0, 5), Triple(13.0, 70.0, 8), Triple(17.0, 60.0, 6), Triple(10.0, 56.0, 4)).shuffled(stage.rng).mapIndexed { i, (r, by, s) -> Bit("${'A' + i}", r, by, s, stage.rng.nextDouble(-12.0, 12.0)) } }
    var bet by remember { mutableStateOf<String?>(null) }; var on by remember { mutableIntStateOf(-1) }; var phi by remember { mutableDoubleStateOf(118.0) }; var held by remember { mutableIntStateOf(-1) }; var float by remember { mutableStateOf(Offset.Zero) }; var tried by remember { mutableStateOf(setOf<Int>()) }
    var laid by remember { mutableStateOf(setOf<Int>()) }; var now by remember { mutableIntStateOf(-1) }; var picked by remember { mutableStateOf(setOf<Int>()) }; var over by remember { mutableStateOf<Boolean?>(null) }; var shown by remember { mutableStateOf(false) }
    var low by remember { mutableDoubleStateOf(0.0) }; var high by remember { mutableDoubleStateOf(0.0) }; var roll by remember { mutableDoubleStateOf(-26.0) }; var guess by remember { mutableDoubleStateOf(6.0) }; var moved by remember { mutableStateOf(false) }
    val t by rememberFrames(!stage.still, awake); val slip by rememberRun(if (shown) step else null, stage.still, 1100)
    val look = remember { stage.pose(); Look.of(listOf(P.polar(1.0, 60.0 + tip), P.polar(1.0, 90.0 + tip), P.polar(1.0, 120.0 + tip))) }

    fun lay(i: Int, at: Double) { on = i; phi = at.coerceIn(main.lean + 90 + main.by / 2 - (main.by - 52), main.lean + 90 + main.by / 2 - 1); if (i !in tried) sound.pop(); tried = tried + i }
    fun stick(i: Int) { now = i; if (i !in laid) sound.pop(); laid = laid + i }
    fun slide(to: Double) { val m = main.by / 2 - Rim.half(13.0, Make.STICK) - 2; roll = to.coerceIn(-m, m); low = min(low, roll); high = max(high, roll) }
    fun choose(i: Int) { if (over == true) return; val g = cased[i].name; val first1 = over == null; over = g == casedSame; bet = g; if (first1) stage.answered(Make.scene(Make.PLATE, 0.25, casedSame, stage = 1), g, guess = 0.5, stage = 1); if (over == true) sound.good() else sound.thud() }
    fun pair(i: Int) { if (over == true) return; picked = if (i in picked) picked - i else (picked + i).let { if (it.size > 2) setOf(i) else it }; over = null }
    fun together() { val g = picked.map { heap[it].name }.sorted().joinToString(" and "); val truth = heap.filter { it.r == 13.0 }.joinToString(" and ") { it.name }; if (!shown) stage.answered(Make.scene(Make.PLATE, 0.35, truth, stage = 2), g, guess = 0.17, stage = 2); shown = true; over = g == truth; if (over == true) sound.good() else sound.thud() }
    /** What the dashed line says of the wider plate, beside the 6 mm of the last one. */
    fun rises() = if (guess < 5.75) "less" else if (guess > 6.25) "more" else "the same"
    val words = when (step) {
        Lay.BET -> "The big piece is from an old plate. Which small one is from the 'same' plate: A, B or neither?"
        Lay.TRY -> if (on < 0) (if (bet == "neither") "Your eye says no. " else "Your eye says $bet. ") + "Lay each small one 'along the big rim'." else if (small[on].r == 13.0) (if (bet == same) "Your eye was right: ${small[on].name} fits 'all along'." else "${small[on].name} fits 'all along'! A short piece only 'looks' flatter.") else "${small[on].name} starts well, then light comes through. It bends 'more': a smaller plate."
        Lay.CASES -> when { laid.size < 3 -> "These two are behind 'glass'. Lay the '8 cm' stick across all three pieces."; over == true -> "The 'same' stick, the 'same' gap: the same plate."; over == false -> "$bet rises 5 mm over the stick, the big one 6."; else -> "Which one is from the big one's 'plate'? Tap it." }
        Lay.ROLL -> if (high - low < 30) "'Slide' the 8 cm stick along the rim. Does the 'gap' under the rim change?" else "'6 mm' all the way. A round plate bends the 'same' everywhere."
        Lay.MORE -> if (!shown) "This plate was 'wider': 34 cm. Move the 'dashed' line to where its rim will be over the stick." else if (rises() == "less") "Less, yes: '5 mm'. The 'wider' the plate, the flatter its rim." else "${if (rises() == "more") "Not more, but less" else "Not the same, but less"}: '5 mm'. The 'wider' the plate, the flatter its rim."
        Lay.SORT -> when { laid.size < 4 -> "Four pieces from three plates. Lay the 'stick' on each: tap it."; over == true -> "6 mm and 6 mm: 'one plate', however long the piece is."; over == false -> "Look at the 'gaps'. One plate rises the same everywhere."; else -> "'Two' of them are from one plate. Tap those two." } }
    Place(words, { Plain(glass) }, light = true, high = 126, pad = { when (step) {
        Lay.BET -> { Reach { for (n in listOf("A", "B")) Pick(n) { bet = n; stage.answered(Make.scene(Make.PLATE, 0.30, same, mapOf(Bug.FLAT to "neither"), 1), n, guess = 0.33, look = look, stage = 1); step = Lay.TRY }; Pick("Neither") { bet = "neither"; stage.answered(Make.scene(Make.PLATE, 0.30, same, mapOf(Bug.FLAT to "neither"), 1), "neither", guess = 0.33, look = look, stage = 1); step = Lay.TRY } } }
        Lay.TRY -> { Reach { Pick("Lay A on", on = on == 0) { lay(0, 118.0) }; Pick("Lay B on", on = on == 1) { lay(1, 118.0) } }; Go("Go on", tried.size == 2) { step = Lay.CASES } }
        Lay.CASES -> { if (laid.size < 3) Reach { Pick("Stick on A", on = 0 in laid) { stick(0) }; Pick("On B", on = 1 in laid, says = "Stick on B") { stick(1) }; Pick("On the big one", on = 2 in laid, says = "Stick on the big one") { stick(2) } }; if (over == true) Go("Go on", onClick = onDone) }
        Lay.ROLL -> { Reach { Pick("↺", says = "Slide the stick left") { slide(roll + 13) }; Pick("↻", says = "Slide the stick right") { slide(roll - 13) } }; Go("Go on", high - low >= 30) { step = Lay.MORE } }
        Lay.MORE -> if (!shown) { Reach { Pick("Lower") { moved = true; guess = max(1.0, guess - 0.5) }; Pick("Higher") { moved = true; guess = min(11.0, guess + 0.5) } }; Go("There", moved) { val g = rises(); stage.answered(Make.scene(Make.PLATE, 0.35, "less", stage = 2), g, guess = 0.5, stage = 2); shown = true; if (g == "less") sound.good() else sound.thud() } }
            else { Reach { Sum("20 cm: 8 mm", 16); Sum("26 cm: 6 mm", 16); Sum("34 cm: 5 mm", 16) }; Go("Go on", slip >= 1f) { shown = false; over = null; step = Lay.SORT } }
        Lay.SORT -> if (over == true) Go("Go on", onClick = onDone) else Go("These two", laid.size == 4 && picked.size == 2 && over == null) { together() } } }) {
        val size = constraints.box(); val d = k.d; val u = min(14.2f * d, (size.width - 34 * d) / 22.6f).let { min(it, (size.height - 24 * d) / 20f) }
        // Where the middle of each rim hangs, and the middle of its plate.
        // Four pieces to sort lie on four shelves, so that each can be drawn as large as the table is wide.
        val shelf = (size.height - 18 * d) / 4; val zoom = if (step == Lay.SORT) minOf(14.2f * d, (size.width - 134 * d) / 17f, (shelf - 26 * d) / 4.6f) else u
        fun top(i: Int): Offset = when (step) { Lay.SORT -> Offset(size.width / 2, 9 * d + shelf * (i + 0.5f) - 1.9f * zoom); else -> Offset(size.width * (if (i == 0) 0.26f else 0.75f), size.height * 0.15f) }
        val hang = Offset(size.width / 2, size.height * (if (step == Lay.ROLL || step == Lay.MORE) 0.56f else 0.60f)); val mainV = V(hang - Offset.Zero.toward(90 + main.lean, 13 * u), 13 * u)
        fun view(b: Bit, at: Offset, z: Float) = V(at - Offset.Zero.toward(90 + b.lean, (b.r * z).toFloat()), (b.r * z).toFloat())
        val tray = when (step) { Lay.SORT -> heap; Lay.CASES -> cased; else -> small }
        Canvas(Modifier.fillMaxSize().testTag("table").wakes(awake).semantics { contentDescription = "Pieces of rim on a light table" }.fingerFor(step, onDown = { q -> when (step) {
                Lay.TRY -> { held = (0..1).filter { it != on }.minByOrNull { (top(it) + Offset(0f, 18 * d) - q).getDistance() }?.takeIf { near(top(it) + Offset(0f, 18 * d), q, 78 * d) } ?: if (on >= 0 && abs((q - mainV.o).getDistance() - mainV.u) < 60 * d) on else -1; float = q; held >= 0 }
                Lay.ROLL, Lay.MORE -> { float = q; true }; else -> true } },
            onMove = { q, by -> when (step) { Lay.TRY -> { float = q; if (held >= 0) { val p = mainV.back(q); if (abs((q - mainV.o).getDistance() - mainV.u) < 46 * d && p.y > 0) lay(held, p.dir + 25) else if (on == held) on = -1 } }; Lay.ROLL -> { val a = mainV.back(q).dir - 90 - main.lean; slide(if (abs(a) < 120) a else roll) }; Lay.MORE -> if (!shown) { moved = true; guess = (guess - by.y / (5.4f * d)).coerceIn(1.0, 11.0) }; else -> Unit } },
            onUp = { q, tapped -> if (step == Lay.TRY) held = -1; if (tapped) when (step) { Lay.CASES -> { val i = if (q.y > hang.y - 34 * d) 2 else if (q.x < size.width / 2) 0 else 1; if (laid.size < 3) stick(i) else if (i < 2) choose(i) }; Lay.SORT -> { val i = ((q.y - 9 * d) / shelf).toInt().coerceIn(0, 3); if (i !in laid) stick(i) else if (laid.size == 4) pair(i) }; else -> Unit } })) {
            val m = 8 * d; drawRoundRect(Color(0xFF9FD8DC).copy(alpha = 0.18f), Offset(m - 5 * d, 0f), Size(this.size.width - 2 * m + 10 * d, this.size.height), CornerRadius(22 * d)); drawRoundRect(lamp, Offset(m, 5 * d), Size(this.size.width - 2 * m, this.size.height - 10 * d), CornerRadius(17 * d))
            if (step == Lay.MORE) sherd(k, view(broad, hang, u), broad.sherd, broad.lean, plain = true) else if (step != Lay.SORT) sherd(k, mainV, main.sherd, main.lean, plain = true); if (step != Lay.SORT) scale(k, u)
            when (step) {
                Lay.BET, Lay.TRY -> for (i in 0..1) { val b = small[i]; if (on == i) { val c = mainV.o + Offset.Zero.toward(phi, ((13 - b.r) * u).toFloat()); val v = V(c, (b.r * u).toFloat()); sherd(k, v, b.sherd, phi - 90 - b.by / 2, lift = 0.3f, plain = true); sliver(k, mainV, v, phi, b.by, t); tag(k, b.name, v.o.toward(phi - b.by / 2 + 5, v.u + 15 * d), card = Color.Transparent, size = 17f) }
                    else { val at = if (held == i) float - Offset(0f, 14 * d) else top(i); val v = view(b, at, u); sherd(k, v, b.sherd, b.lean, lift = if (held == i) 0.8f else 0f, plain = true); tag(k, b.name, at.toward(90 + b.lean, 15 * d), card = Color.Transparent, size = 17f) } }
                Lay.CASES -> { for (i in 0..1) { val b = cased[i]; val v = view(b, top(i), u); sherd(k, v, b.sherd, b.lean, plain = true); if (i in laid) laidStick(k, v, b.r, b.lean, u) else tag(k, b.name, top(i).toward(90 + b.lean, 15 * d), card = Color.Transparent, size = 17f); pane(k, Offset(size.width * (if (i == 0) 0.045f else 0.53f), top(i).y - 30 * d), Size(size.width * 0.43f, 106 * d), on = over != null && bet == b.name); if (i in laid) tag(k, b.name, Offset(size.width * (if (i == 0) 0.10f else 0.585f), top(i).y - 12 * d), size = 15f) }; if (2 in laid) laidStick(k, mainV, 13.0, main.lean, u) }
                Lay.ROLL -> { laidStick(k, mainV, 13.0, main.lean + roll, u, told = false); val a = mainV.o.toward(90 + main.lean + roll, mainV.u - 3 * d); lens(k, Offset(size.width / 2, size.height * 0.21f), a, 6.31, 13.0, null) }
                Lay.MORE -> { laidStick(k, view(broad, hang, u), 17.0, broad.lean, u, told = false); val g = 6.36; if (!shown) tag(k, "26 cm plate: 6 mm", Offset(size.width / 2, size.height * 0.21f + 78 * d), Hue.rim, 13f); lens(k, Offset(size.width / 2, size.height * 0.21f), null, if (shown) g + (Rim.gap(17.0, Make.STICK) * 10 - g) * easy(slip) else g, if (shown) 17.0 else 13.0, guess, shown && slip >= 1f) }
                Lay.SORT -> for (i in heap.indices) { val b = heap[i]; val v = view(b, top(i), zoom); val c = Offset(15 * d, 9 * d + shelf * i + 3 * d); pane(k, c, Size(size.width - 30 * d, shelf - 6 * d), i in picked); sherd(k, v, b.sherd, b.lean, plain = true); if (i in laid) { laidStick(k, v, b.r, b.lean, zoom, told = false); tag(k, "${Make.rise(b.r)} mm", c + Offset(size.width - 61 * d, shelf / 2 - 3 * d), Hue.thread, 16f) }; tag(k, b.name, c + Offset(20 * d, shelf / 2 - 3 * d), size = 17f) } } }
        if (step == Lay.CASES) { for (i in 0..1) QuietSpot("Piece ${cased[i].name}", top(i) + Offset(0f, 16 * d)) { if (laid.size < 3) stick(i) else choose(i) }; QuietSpot("The big piece", hang + Offset(0f, 24 * d)) { stick(2) } }
        if (step == Lay.SORT) for (i in heap.indices) QuietSpot("Piece ${heap[i].name}", Offset(size.width / 2, 9 * d + shelf * (i + 0.5f))) { if (i !in laid) stick(i) else if (laid.size == 4) pair(i) } } }

/** The light between two rims that share one place and one direction at [phi]: none when they are of one plate. */
private fun DrawScope.sliver(k: Kit27, big: V, small: V, phi: Double, by: Double, t: Float) { val r = big.u - small.u; if (r < 1) { bow(big.o, big.u, phi - by, by, Hue.glaze, k.pen(3.4f)); return }; val p = k.path; p.rewind(); val n = 16
    for (i in 0..n) { val a = small.o.toward(phi - by * i / n, small.u); if (i == 0) p.moveTo(a.x, a.y) else p.lineTo(a.x, a.y) }; val far = small.o.toward(phi - by, small.u); val end = Math.toDegrees(kotlin.math.atan2((big.o.y - far.y).toDouble(), (far.x - big.o.x).toDouble()))
    for (i in n downTo 0) { val a = big.o.toward(phi + swing(phi, end) * i / n, big.u); p.lineTo(a.x, a.y) }; p.close(); drawPath(p, Color(0xFFFFE33D)); drawPath(p, Hue.threadLit.copy(alpha = 0.65f + 0.35f * sin(t * 4)), style = k.pen(1.8f)) }
/** A strip of centimetres along the foot of the table, at the size of the pieces, as in every photograph of a dig. */
private fun DrawScope.scale(k: Kit27, u: Float) { val d = k.d; val w = 20 * u; val x = (size.width - w) / 2; val y = size.height - 34 * d; drawRect(Color.Black.copy(alpha = 0.16f), Offset(x, y + 2 * d), Size(w, 9 * d)); for (i in 0 until 20) drawRect(if (i % 2 == 0) Hue.ink else Color.White, Offset(x + i * u, y), Size(u, 9 * d)); drawRect(Hue.ink, Offset(x, y), Size(w, 9 * d), style = k.flat(1.2f)); for (i in listOf(0, 5, 10, 15, 20)) tag(k, if (i == 20) "20 cm" else "$i", Offset(x + i * u, y - 9 * d), Hue.ink, 11f, card = Color.Transparent) }
private fun DrawScope.pane(k: Kit27, at: Offset, s: Size, on: Boolean) { val r = CornerRadius(12 * k.d); drawRoundRect(Color(0x1E2A6F8F), at, s, r); drawRoundRect(if (on) Hue.goldDark else Color(0x663F7F96), at, s, r, style = k.flat(if (on) 3f else 1.4f)); drawLine(Color.White.copy(alpha = 0.75f), at + Offset(s.width * 0.86f, 7 * k.d), at + Offset(s.width * 0.72f, s.height - 7 * k.d), 5 * k.d, StrokeCap.Round) }
/** A magnifying glass over the middle of the stick: 1 mm is 5.4 dp in it. [mm]: how far the rim rises. [guess]: a dashed rim where the learner thinks it will be. */
private fun DrawScope.lens(k: Kit27, at: Offset, over: Offset?, mm: Double, r: Double, guess: Double?, told: Boolean = true) { val d = k.d; val rad = min(62 * d, at.y - 6 * d); val z = 5.4f * d; if (over != null) { drawLine(Color(0x66345B70), at, over, 1.6f * d); drawCircle(Color(0xFF345B70), 15 * d, over, style = k.flat(2f)) }
    drawCircle(Color.Black.copy(alpha = 0.22f), rad + 3 * d, at + Offset(0f, 4 * d)); drawCircle(Color.White, rad, at); val p = k.third; p.rewind(); p.addOval(androidx.compose.ui.geometry.Rect(at, rad)); val base = at + Offset(0f, 27 * d)
    clipPath(p) { val c = base + Offset(0f, (-mm * z + r * 10 * z).toFloat()); drawCircle(Hue.body, (r * 10 * z).toFloat(), c); drawCircle(Hue.rim, (r * 10 * z).toFloat(), c, style = k.flat(6f)); drawRect(Color(0xFFD9A05C), base - Offset(rad, 0f), Size(rad * 2, 60 * d)); drawRect(Color(0xFF8A5A2C), base - Offset(rad, 0f), Size(rad * 2, 3 * d)); if (guess != null) { val y = base.y - (guess * z).toFloat(); drawLine(Hue.thread, Offset(at.x - rad, y), Offset(at.x + rad, y), 3 * d, pathEffect = k.dash) } }
    val m = base - Offset(0f, (mm * z).toFloat()); drawLine(Hue.thread, base, m, 2.6f * d); drawCircle(Hue.brassDark, rad, at, style = k.flat(6f)); drawCircle(Hue.brass, rad, at, style = k.flat(3f)); if (told) tag(k, "${Math.round(mm)} mm", at + Offset(rad + 26 * d, 14 * d), Hue.thread, 16f); if (guess != null && !told) handle(k, Offset(at.x + rad, base.y - (guess * z).toFloat()), 90.0, 0.5f) }
