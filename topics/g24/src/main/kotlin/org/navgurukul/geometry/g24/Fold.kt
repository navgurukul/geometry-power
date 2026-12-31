package org.navgurukul.geometry.g24

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Exact
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt

// Way in 6, "Three numbers nobody measured": one fold and one cut give the sines of 30°, 45° and 60° exactly.

@Composable
internal fun FoldWay(stage: Stage) = if (stage.depth <= 3) OneFold(stage) else NoSize(stage)

/** The folded half: hypotenuse 2, short side 1, fold √3. Worked out, not typed. */
internal object Half { val whole = Exact.of(2); val short = whole / 2; val fold = (whole.pow(2) - short.pow(2)).root()!!; val sin30 = short / whole; val cos30 = fold / whole; val sin60 = fold / whole; val tan45 = Exact.of(1) / 1 }

private val PINK = Color(0xFFE8609A); private val PINKBACK = Color(0xFFF7B9D3); private val INK = Color(0xFF1B2340); private val BLUE = Color(0xFF5F8FE0); private val BLUEBACK = Color(0xFFA9C6F5)
private fun DrawScope.sheet(path: Path, c: Color, p0: Offset, p1: Offset, p2: Offset, p3: Offset? = null) { val n = if (p3 == null) 3 else 4
    fun p(i: Int) = when (i) { 0 -> p0; 1 -> p1; 2 -> p2; else -> p3!! }
    path.again(n, true) { p(it) + Offset(dp(3f), dp(5f)) }; drawPath(path, Color(0x22101840)); path.again(n, true) { p(it) }; drawPath(path, c); drawPath(path, INK, style = Stroke(dp(2f), join = StrokeJoin.Round)) }

// ------------------------------------------------------------------------------------------------ depth 3: fold, then read the numbers off

@Composable
private fun OneFold(stage: Stage) { val t = Hue.fold; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val path = remember { Path() }; val den = LocalDensity.current.density; val sure = remember { stage.knows("g22") }; var beat by remember { mutableStateOf("FOLD") }; var fold by remember { mutableDoubleStateOf(0.0) }; val rest = rememberEase(0.0, stage.still); val picks = remember { mutableStateListOf<Role>() }; var note by remember { mutableStateOf("") }; val found = remember { mutableStateListOf<String>() }; var cut by remember { mutableDoubleStateOf(0.0) }
    val q = remember { Told("name-it", 0.5, NameIt.pair(Role.OPP, Role.HYP), mapOf(Bug.SWAP to NameIt.pair(Role.ADJ, Role.HYP))) }; val length = mapOf(Role.OPP to Half.short, Role.ADJ to Half.fold, Role.HYP to Half.whole)
    fun flat() { fold = 1.0; beat = "HALF"; sounds.good() }
    // Standing at the top, 30°: the short side is across. Standing at the foot, 60°: the fold is across.
    fun mine(r: Role) = if (beat == "SIN60" || beat == "SAME") r.other else r
    fun tap(r: Role) { if (picks.size == 2) picks.clear(); if (r in picks) { picks.clear(); return }; picks += r; buzz(); note = ""; if (picks.size < 2) return; val (a, c) = picks.map(::mine); val want = when (beat) { "SIN30" -> Role.OPP to Role.HYP; "COS30" -> Role.ADJ to Role.HYP; else -> Role.OPP to Role.HYP }; val text = "${length.getValue(picks[0])} ÷ ${length.getValue(picks[1])}"
        if (beat == "SIN60") { val ok = a == want.first && c == want.second; stage.answered(q, NameIt.pair(a, c), ok, stage = 3); if (ok) sounds.good() else sounds.thud(); note = if (ok) "" else "$text would be '${Trig.named(a, c)?.word ?: "upside down"}' from the 60° corner."; found += "sin 60° = ${Half.sin60}"; beat = "SAME"; return }
        if (a == want.first && c == want.second) { sounds.good(); found += if (beat == "SIN30") "sin 30° = ${Half.sin30}" else "cos 30° = ${Half.cos30}"; beat = if (beat == "SIN30") "GOT30" else "GOTCOS" } else { sounds.thud(); note = "$text is ${Trig.named(a, c)?.let { "'${it.word}'" } ?: "upside down"}. " + if (beat == "SIN30") "Sine is across ÷ longest." else "Cosine is next to you ÷ longest." } }
    Place(t, when (beat) { "FOLD" -> "Every side of this paper is '2'. Drag its right corner onto the left."; "HALF" -> "One fold, and everything is known. The short side is half of 2: '1'."; "ROOT" -> if (sure) "The fold line: 2² − 1² = 3, so it is '√3' long, about 1.73." else "The fold line is '√3' long, about 1.73. That is exact: √3 × √3 = 3."; "CORNERS" -> "Each corner was 60°. The top one was folded in half: '30°'."
            "SIN30" -> note.ifEmpty { "Stand at '30°'. Tap the two sides that make 'sin 30°', the top line first." }; "GOT30" -> "sin 30° = 1 ÷ 2, 'exactly' half. Nobody had to measure it."; "COS30" -> note.ifEmpty { "Still at 30°. Now tap the two sides of 'cos 30°'." }; "GOTCOS" -> "cos 30° = √3 ÷ 2, about 0.87."
            "SIN60" -> "Now stand at '60°', at the foot. Tap the two sides of 'sin 60°'."; "SAME" -> note.ifEmpty { "Yes, √3 ÷ 2 again:" } + (if (note.isEmpty()) " from" else " From") + " 60° the fold is 'across', so sin 60° = cos 30°."; "CUT" -> "Cut this '1 by 1' square from corner to corner."; else -> "Up 1, along 1, so 'tan 45° = 1'. The two halves lean exactly 45°." },
        when (beat) { "CUT" -> "Pull the blade along."; else -> "" }, pads = 74, pad = { when (beat) {
            "FOLD" -> Key("Fold it over", Icon.LEFT) { rest.set(fold); if (stage.still) flat() else rest.go(1.0, 900) { flat() } }; "HALF" -> Go(t, "And the fold?") { beat = "ROOT" }; "ROOT" -> Go(t, "And the corners?") { beat = "CORNERS" }; "CORNERS" -> Go(t, "Next") { beat = "SIN30" }
            "GOT30" -> Go(t, "Next") { picks.clear(); beat = "COS30" }; "GOTCOS" -> Go(t, "Next") { picks.clear(); beat = "SIN60"; stage.asked() }; "SAME" -> Go(t, "Next") { picks.clear(); beat = "CUT" }
            "SIN30", "COS30", "SIN60" -> Plate(if (picks.isEmpty()) "? ÷ ?" else "${length.getValue(picks[0])} ÷ ?"); "CUT" -> Key("Cut on", Icon.RIGHT) { cut = (cut + 0.25).coerceAtMost(1.0); if (cut >= 0.99) { beat = "TAN"; sounds.good() } }
            else -> Go(t, "Keep this") { stage.done(Keepsake("Folding and cutting give these numbers exactly. No ruler can do better.", "sin 30° = 1/2, cos 30° = √3/2, tan 45° = 1", "I folded an equal-sided triangle of side 2: its half has sides 1, √3 and 2.")) } } }) { area ->
        if (beat == "CUT" || beat == "TAN") { val s = min(area.width * 0.56f, area.height * 0.66f); val o = Offset((area.width - s) / 2, area.height / 2 + s / 2); val e = o + Offset(s, -s)
            fun along(p: Offset) = (((p - o).x * (e - o).x + (p - o).y * (e - o).y) / (2 * s * s)).toDouble().coerceIn(0.0, 1.0)
            Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A blue paper square with sides 1" + if (beat == "TAN") ", cut into two equal halves" else ""; shows(Seen(beat, { p -> o + (e - o) * p.x }, cut)) }.fingerFor(beat, { p -> beat == "CUT" && (p - (o + (e - o) * cut)).getDistance() < 60 * den }, { p, _ -> val v = along(p); if (v > cut) { cut = min(v, cut + 0.2); if (cut > 0.96) { cut = 1.0; beat = "TAN"; sounds.good() } } })) {
                if (beat == "TAN") { val d = Offset(-dp(13f), -dp(13f)); val tl = Offset(o.x, e.y); val br = Offset(e.x, o.y); sheet(path, BLUEBACK, o + d, e + d, tl + d); sheet(path, BLUE, o, e, br); drawLine(Hue.along, o, br, dp(6f), StrokeCap.Round); drawLine(Hue.up, br, e, dp(6f), StrokeCap.Round); squareMark(path, br, o, e, INK); lean(o, 45.0, 44f, INK); label(set, "45°", o + turned(Offset(dp(68f), 0f), -22.0)); label(set, "1", (o + br) / 2f + Offset(0f, dp(20f)), Hue.along, Color.White, 18); label(set, "1", (br + e) / 2f + Offset(dp(24f), 0f), Hue.up, Color.White, 18) }
                else { sheet(path, BLUE, o, Offset(e.x, o.y), e, Offset(o.x, e.y)); dashed(o, e, Color.White, 2.4f); val b = o + (e - o) * cut; drawLine(INK, o, b, dp(4f), StrokeCap.Round); label(set, "1", Offset((o.x + e.x) / 2, o.y + dp(20f)), Hue.along, Color.White, 18); label(set, "1", Offset(e.x + dp(24f), (o.y + e.y) / 2), Hue.up, Color.White, 18); grab(b, e - o) } }
            if (beat == "CUT") QuietSpot("The blade", o + (e - o) * cut) {} }
        else { val s = min((area.width - 70 * den) / 2f, (area.height - 62 * den) / 1.74f); val a = Offset(area.width / 2 - s, area.height / 2 + s * 0.866f); val c = a + Offset(2 * s, 0f); val top = Offset(area.width / 2, a.y - s * 1.7320508f); val foot = Offset(area.width / 2, a.y); val v = if (rest.busy) rest.v else fold; val open = cos(v * PI).toFloat(); val lift = kotlin.math.sin(v * PI).toFloat() * s * 0.22f; val flap = Offset(foot.x + s * open, foot.y - lift); val half = beat != "FOLD"
            // In the folded half: the top is 30°, the foot of the fold is square, the left corner is 60°.
            fun ends(r: Role) = when (r) { Role.OPP -> a to foot; Role.ADJ -> top to foot; Role.HYP -> top to a }
val touch = beat == "SIN30" || beat == "COS30" || beat == "SIN60"
            fun side(p: Offset) = Role.entries.minBy { r -> val (x, y) = ends(r); org.navgurukul.geometry.core.geo.gapToPiece(P(p.x, p.y), P(x.x, x.y), P(y.x, y.y)) }
            Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = if (half) "Half of the triangle: sides 1, root 3 and 2, with a square corner" else "A pink paper triangle, every side 2"; shows(Seen(beat, { p -> Offset(foot.x + (s * p.x).toFloat(), foot.y) }, fold)) }.fingerFor(beat, { p -> if (beat == "FOLD") (p - flap).getDistance() < 60 * den else touch }, { p, _ -> if (beat == "FOLD") { val x = ((p.x - foot.x) / s).coerceIn(-1f, 1f); fold = kotlin.math.acos(x) / PI; if (fold > 0.86) flat() } }, { p, tapped -> if (tapped && touch) tap(side(p)) else if (beat == "FOLD" && fold < 0.86) { rest.set(fold); rest.go(0.0, 300); fold = 0.0 } })) {
                if (half) { val g = c + Offset(0f, 0f); path.rewind(); path.moveTo(foot.x, foot.y); path.lineTo(g.x, g.y); path.lineTo(top.x, top.y); path.close(); drawPath(path, Color(0x22FFFFFF)); dashed(foot, g, Color(0x661B2340)); dashed(g, top, Color(0x661B2340)) }
                sheet(path, PINK, a, foot, top); if (half) { sheet(path, PINKBACK, a, foot, top) } else { sheet(path, if (open < 0) PINKBACK else PINK, foot, flap, top); if (v == 0.0) dashed(top, foot, Color(0x991B2340)) }
                if (half) { for (r in picks) { val (x, y) = ends(r); drawLine(Color(0xAAFFE45C), x, y, dp(18f), StrokeCap.Round); drawLine(Hue.of(mine(r), false), x, y, dp(5f), StrokeCap.Round) }; squareMark(path, foot, a, top, INK); label(set, "${Half.short}", (a + foot) / 2f + Offset(0f, dp(20f)), size = 18); label(set, "2", (a + top) / 2f + Offset(-dp(22f), -dp(8f)), size = 18); if (beat != "HALF") label(set, "${Half.fold}", (foot + top) / 2f + Offset(dp(26f), 0f), size = 18)
                    if (beat != "HALF" && beat != "ROOT") { val at60 = beat == "SIN60" || beat == "SAME"; corner(path, a, foot, top, 34f, if (at60) Hue.red else INK); corner(path, top, a, foot, 44f, if (at60) INK else Hue.red); label(set, "60°", inside(a, foot, top, 54f), if (at60) Hue.red else Hue.night, Color.White, 15); label(set, "30°", inside(top, a, foot, 70f), if (at60) Hue.night else Hue.red, Color.White, 15) } }
                else { label(set, "2", (a + top) / 2f + Offset(-dp(22f), -dp(8f)), size = 18); if (v < 0.02) { label(set, "2", (c + top) / 2f + Offset(dp(22f), -dp(8f)), size = 18); label(set, "2", foot + Offset(0f, dp(20f)), size = 18) }; grab(flap, Offset(1f, 0f)); drawCircle(Hue.red, dp(5f), a) }
                found.forEachIndexed { i, w -> label(set, w, Offset(size.width - dp(62f), dp(20f) + i * dp(34f)), Color(0xFF6A1140), Color.White, 15) } }
            if (beat == "FOLD") QuietSpot("The right corner", flap) {}; if (touch) for ((r, w) in listOf(Role.OPP to "The short side, 1", Role.ADJ to "The fold line, root 3", Role.HYP to "The long side, 2")) ends(r).let { (x, y) -> QuietSpot(w, (x + y) / 2f) { tap(r) } } } } }

// ------------------------------------------------------------------------------------------------ depth 4: why size can't matter, and a pole of 1

/** The links of the chain, in order. Each needs the ones before it. */
internal val CHAIN = listOf("Both have a 'square' corner and lean A.", "So all corners match: the 'same shape'.", "So every side grows by the 'same number' k.", "up ÷ slope becomes (k × up) ÷ (k × slope).", "k 'cancels'. The number stays the same.")
private val NEEDS = listOf("", "Which two corners are equal? Say that 'first'.", "Why should all sides grow alike? They must have the 'same shape' first.", "Where does k come from? Something must 'grow' first.", "Nothing to cancel yet. Write the 'fraction' first.")

@Composable
private fun NoSize(stage: Stage) { val t = Hue.fold; val sounds = LocalSounds.current; val set = rememberGeo(); val path = remember { Path() }; val den = LocalDensity.current.density; val order = remember { CHAIN.indices.shuffled(stage.rng).let { if (it.first() == 0) it.reversed() else it } }; val placed = remember { mutableStateListOf<Int>() }; var note by remember { mutableStateOf("") }; var beat by remember { mutableStateOf("CHAIN") }; var a by remember { mutableDoubleStateOf(25.0) }; var swung by remember { mutableDoubleStateOf(0.0) }; var text by remember { mutableStateOf("") }; var said by remember { mutableDoubleStateOf(0.0) }; val q = remember { Told("find-side", 0.7, "0.8", mapOf(Bug.SWAP to "0.6")) }; val ok = abs(said - 0.8) < 0.025
    fun swing(v: Double) { swung += abs(v - a); a = v }
    Place(t, when (beat) { "CHAIN" -> note.ifEmpty { "'Why' does size not matter? Tap the reasons in order." }; "PROVED" -> "That is a 'proof': true for every lean and every size, with nothing to test."; "ONE" -> if (swung < 25) "A pole 'one' long. Swing it, and watch the squares on its thread and its ground." else "One grows as the other shrinks. Together they always make 'exactly 1'."; "ASK" -> "On a pole of 1, 'sin A = 0.6': how big is cos A?"; else -> if (ok) "Yes: 1 − 0.36 = 0.64, and 0.8 × 0.8 = 0.64." else "${share(said)} × ${share(said)} + 0.36 makes ${share(said * said + 0.36)}, not 1." },
        when (beat) { "ONE" -> if (swung < 25) "" else "sin A × sin A + cos A × cos A = 1"; "ASK" -> "The two squares together make 1."; "END" -> if (ok) "So cos A = 0.8." else "1 − 0.36 = 0.64, so cos A = 0.8."; else -> "" }, pads = 74, pad = { when (beat) {
            "CHAIN" -> Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { for (i in order) if (i !in placed) Press({ if (i == placed.size) { placed += i; note = ""; sounds.note(330.0 + 60 * placed.size, 160, 0.2f); if (placed.size == CHAIN.size) { beat = "PROVED"; sounds.good() } } else { note = NEEDS[i]; sounds.thud() } }, Modifier.fillMaxWidth().heightIn(min = 48.dp), Hue.card, RoundedCornerShape(10.dp), Color(0x33000000)) { Say(CHAIN[i], Modifier.padding(horizontal = 12.dp, vertical = 8.dp), sans(16.sp, INK, FontWeight.SemiBold, TextAlign.Center), Color(0xFFB3165F)) } }
            "PROVED" -> Go(t, "One more secret") { beat = "ONE" }
            "ONE" -> Line { Key("Let it down 1°", Icon.FALL, a > 3) { swing(a.roundToInt() - 1.0) }; Plate("${a.roundToInt()}°"); Key("Lift it 1°", Icon.RISE, a < 87) { swing(a.roundToInt() + 1.0) }; Go(t, "Next", swung >= 25) { a = asinD(0.6); beat = "ASK"; stage.asked() } }
            "ASK" -> SumKeys(t, text, "", emptyList(), onText = { text = it }) { said = it; stage.answered(q, if (abs(it - 0.8) < 0.025) "0.8" else dec(it, 2), abs(it - 0.8) < 0.025, stage = 4); if (abs(it - 0.8) < 0.025) sounds.good() else sounds.thud(); beat = "END" }
            else -> Go(t, "Keep this") { stage.done(Keepsake("One equal corner and a square one make the same shape, so the size cancels.", "sin²A + cos²A = 1", "If sin A = 0.6, then cos A = 0.8, because 0.36 + 0.64 = 1.")) } } }) { area ->
        if (beat == "CHAIN" || beat == "PROVED") Two(area, placed.size) else { val g = 30 * den; val k = min(area.height - 78 * den, area.width * 0.56f); val o = Offset(24 * den, area.height - g - rise(area.height, k + 78 * den)); val e = o + turned(Offset(k, 0f), -a); val bar = Offset(area.width - 84 * den, o.y); val s2 = (sinD(a) * sinD(a)).toFloat()
            fun at(p: Offset) = angleOf(P((p.x - o.x).toDouble(), (o.y - p.y).toDouble())).coerceIn(3.0, 87.0)
            Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A pole of length 1 leaning ${a.roundToInt()}°. Beside it a column one high, filled by the two squares"; shows(Seen(beat, { p -> o + Offset((p.x * k).toFloat(), -(p.y * k).toFloat()) }, a)) }.fingerFor(beat, { p -> if (beat == "ONE" && p.x < bar.x - 20 * den) { swing(at(p)); true } else false }, { p, _ -> swing(at(p)) })) {
                drawLine(INK, Offset(0f, o.y), Offset(size.width, o.y), dp(2.4f)); val foot = Offset(e.x, o.y); path.rewind(); path.moveTo(o.x, o.y); path.lineTo(foot.x, foot.y); path.lineTo(e.x, e.y); path.close(); drawPath(path, Color(0x66FFFFFF)); drawArc(Color(0x551B2340), 0f, -90f, false, o - Offset(k, k), Size(2 * k, 2 * k), style = Stroke(dp(1.6f))); drawLine(Hue.along, o, foot, dp(5f), StrokeCap.Round); drawLine(Hue.up, foot, e, dp(5f), StrokeCap.Round); cane(o, e, 1.0, rings = false); if (beat == "ONE") grab(o + (e - o) * 0.72f, turned(Offset(0f, 1f), -a), Hue.cane, Hue.night)
                val hide = beat == "ASK"; label(set, "sin A = ${share(sinD(a))}", (foot + e) / 2f + Offset(dp(6f), -dp(4f)), Hue.up, Color.White, 15); label(set, if (hide) "cos A = ?" else "cos A = ${share(cosD(a))}", (o + foot) / 2f + Offset(dp(12f), dp(18f)), Hue.along, Color.White, 15)
                val w = 52 * den; drawRect(Color(0x55FFFFFF), bar - Offset(0f, k), Size(w, k)); drawRect(Hue.up, bar - Offset(0f, k * s2), Size(w, k * s2)); if (!hide) drawRect(Hue.along, bar - Offset(0f, k), Size(w, k * (1 - s2))); drawRect(INK, bar - Offset(0f, k), Size(w, k), style = Stroke(dp(2.4f))); val y1 = bar.y - k * s2 / 2; val y2 = bar.y - k * (1 + s2) / 2; write(set, share(s2.toDouble()), Offset(bar.x + w / 2, y1), Color.White, 16); write(set, if (hide) "?" else share(1 - two(s2.toDouble())), Offset(bar.x + w / 2, y2), if (hide) INK else Color.White, 16); label(set, "1", bar + Offset(w / 2, -k - dp(17f)), size = 16) }
            if (beat == "ONE") QuietSpot("The pole", o + (e - o) * 0.72f) {} } } }

/** Two triangles with the same lean, one k times the other; what is proved so far lights up on them, and the reasons already given stand in a line. */
@Composable
private fun Two(area: Size, n: Int) { val set = rememberGeo(); val path = remember { Path() }; val den = LocalDensity.current.density; Canvas(Modifier.fillMaxSize().semantics { contentDescription = "A small and a large triangle, each with a square corner and the lean A. $n of 5 reasons are in place" }) { val h = area.height - 74 * den; val k = min(h / 1.02f, (area.width - 92 * den) / 1.95f); val o1 = Offset(26 * den, area.height - 42 * den - rise(area.height, k + 74 * den)); val lean = 38.0
        fun one(o: Offset, l: Float, big: Boolean) { val f = o + Offset((l * cosD(lean)).toFloat(), 0f); val e = f - Offset(0f, (l * sinD(lean)).toFloat()); sheet(path, if (big) BLUEBACK else PINKBACK, o, f, e); if (n >= 1) { squareMark(path, f, o, e, Hue.red); lean(o, lean, 28f, Hue.red); write(set, "A", o + turned(Offset(dp(41f), 0f), -lean / 2), Hue.red, 17) }; if (n >= 2) corner(path, e, o, f, 22f, Hue.red); if (n >= 3) { val u = if (big) "k × up" else "up"; val s = if (big) "k × slope" else "slope"; label(set, u, (f + e) / 2f + Offset(dp(if (big) 8f else 20f), 0f), Hue.up, Color.White, 14); label(set, s, (o + e) / 2f - Offset(dp(if (big) 34f else 20f), dp(16f)), Hue.slope, Color.White, 14) } }
        one(o1, k * 0.72f, false); one(Offset(o1.x + (k * 0.72f * cosD(lean)).toFloat() + 48 * den, o1.y), k * 1.24f, true)
        if (n >= 4) label(set, if (n >= 5) "up ÷ slope is the same in both" else "k × up ÷ (k × slope) = up ÷ slope", Offset(size.width / 2, o1.y + dp(25f)), Color(0xFF6A1140), Color.White, 15) } }
