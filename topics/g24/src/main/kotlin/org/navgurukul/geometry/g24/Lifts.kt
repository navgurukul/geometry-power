package org.navgurukul.geometry.g24

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

// Way in 4, "Which lift gains most?": bet what each equal lift adds, add the gains up, and you own a table of sines, as Aryabhata did in 499.

@Composable
internal fun LiftsWay(stage: Stage) = if (stage.depth <= 2) NineLifts(stage) else OldLeaf(stage)

private val LEAF = listOf(Color(0xFF2F3C96), Color(0xFF7A1F5C))
/** A pole on its foot at the left, the arc its tip draws, and one block for each lift, all to the same scale. */
private class Yardstick(area: Size, den: Float) { val k = min((area.width - 146 * den) / 10, (area.height - 74 * den) / 10); val f = Field(Offset(22 * den, area.height - 28 * den - rise(area.height, 10 * k + 74 * den)), k); val x = f.o.x + 10 * k + 22 * den; val w = 34 * den; fun y(m: Double) = f.o.y - (m * k).toFloat() }
private fun DrawScope.arc(f: Field, long: Double, to: Double, color: Color) { val r = (long * f.k).toFloat(); drawArc(color, 0f, -to.toFloat(), false, f.o - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(dp(2f), cap = StrokeCap.Round, pathEffect = dashes(2f, 7f))) }
internal fun DrawScope.shelf(y: Float) { drawRect(SHELF, Offset(0f, y), Size(size.width, size.height - y + 1)); drawLine(Color(0xFF8A5A14), Offset(0f, y), Offset(size.width, y), dp(3f)); drawLine(Color(0x66FFF3D6), Offset(0f, y + dp(3f)), Offset(size.width, y + dp(3f)), dp(1.4f)) }
private val SHELF = Color(0x55C98F3C)
internal fun DrawScope.veins() { for (i in 1..9) { val y = size.height * i / 10; drawLine(Color(0x1F8A5A14), Offset(0f, y), Offset(size.width, y - dp(9f)), dp(1.6f)) } }

// ------------------------------------------------------------------------------------------------ depth 2: nine lifts of 10°

@Composable
private fun NineLifts(stage: Stage) { val t = Hue.leaf; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val den = LocalDensity.current.density; var beat by remember { mutableStateOf("BET") }; var n by remember { mutableIntStateOf(0) }; var bet by remember { mutableDoubleStateOf(0.5) }; var moved by remember { mutableStateOf(false) }; var said by remember { mutableStateOf("") }; val tilt = rememberEase(0.0, stage.still); var pick by remember { mutableIntStateOf(-1) }; var text by remember { mutableStateOf("") }; var given by remember { mutableDoubleStateOf(0.0) }; var from by remember { mutableIntStateOf(0) }
    val more = remember { Told("lift-more", 0.45, "less", mapOf(Bug.HALF to "same")) }; val use = remember { FindSide(Job(Role.OPP, Role.HYP), 50, 6, Story.POLE) }
    fun lift(ms: Int, then: () -> Unit) { val to = n + 1; tilt.go(to * 10.0, ms) { n = to; buzz(); sounds.note(260.0 + 40 * to, 120, 0.2f); then() } }
    fun set(v: Double) { val b = ((v * 10).roundToInt() / 10.0).coerceIn(0.1, 4.0); if (b != bet) { bet = b; moved = true } }
    val got = Lifts.GAIN.getOrElse(n - 1) { 0.0 }
    Place(t, when (beat) { "BET" -> if (n == 0) "One lift turns this 10 m pole up by '10°': how high will its tip get?" else "The next lift is '10°' too: how much will it add?"; "UP" -> if (tilt.busy) "Up it goes ..." else if (n == 1) (if (abs(bet - got) < 0.25) "Well judged: '${len(got)} m' up." else "The tip is '${len(got)} m' up. You set ${len(bet)}.") else "This lift added '${len(got)} m' as well."
            "REST" -> "Seven lifts to go, all of 10°. What will each one add?"; "GO" -> if (n == 2) "Now lift it, step by step." else "This lift added '${len(got)} m'."; "TOP" -> "Every lift was 10°, yet they added 'less and less': the last only 0.2 m."
            "HALF" -> if (pick < 0) "Which lift brought the tip to '5 m', half way up? Tap its block." else if (pick == 2) "The 'third' lift: at 30° it is half way, with six lifts to go." else "After that lift the tip is '${len(Lifts.HIGH[pick + 1])} m' up. Look for 5 m."
            "TABLE" -> "Height ÷ 10 is the 'sine' of each lean. This table is yours now!"; "USE" -> "Use it: how high does a '6 m' pole reach at 50°?"; else -> if (use.right(given)) "Yes: 6 × 0.77 = '4.6 m'." else use.means(given) },
        when (beat) { "BET" -> "Pull the block to that height."; "TOP" -> if (said == "Less") "Just as you said." else "Up there it swings more sideways than up."; "USE" -> "Each metre of pole gives its share."; "END" -> if (use.right(given)) "Nobody has to climb." else "6 × 0.77 = 4.6 m"; else -> "" }, least = 220, pads = 74, pad = { when (beat) {
            "BET" -> { Line { Key("Block 0.1 m lower", Icon.DOWN, bet > 0.1) { set(bet - 0.1) }; Plate("${len(bet)} m"); Key("Block 0.1 m higher", Icon.UP, bet < 4) { set(bet + 0.1) }; Go(t, "Lift it", moved) { beat = "UP"; from = n; lift(1100) {} } } }
            "UP" -> Go(t, "Next", !tilt.busy) { if (n == 1) { beat = "BET"; moved = false; bet = 0.5 } else { beat = "REST"; stage.asked() } }
            "REST" -> Line { for (w in listOf("More", "The same", "Less")) Tag(w) { said = w; stage.answered(more, when (w) { "More" -> "more"; "Less" -> "less"; else -> "same" }, guess = 0.33, stage = 2); beat = "GO" } }
            "GO" -> Go(t, "Lift 10°", !tilt.busy) { lift(700) { if (n == 9) { beat = "TOP"; sounds.good() } } }
            "TOP" -> Go(t, "Next") { beat = "HALF" }; "HALF" -> Go(t, "Next", pick == 2) { beat = "TABLE" }; "TABLE" -> Go(t, "Use the table") { beat = "USE"; stage.asked() }
            "USE" -> SumKeys(t, text, "m", emptyList(), onText = { text = it }) { given = it; stage.answered(use, use.heard(it), use.right(it), stage = 2); if (use.right(it)) sounds.good() else sounds.thud(); beat = "END" }
            else -> Go(t, "Keep this") { stage.done(Keepsake("Equal lifts do not add equal heights. The low ones add most, so 30° is already half way.", "height = length × sin A", "Lifts of 10° add 1.7, 1.7, 1.6, 1.4, 1.3, 1, 0.7, 0.4 and 0.2 m to a 10 m pole.")) } } }) { area -> val s = remember(area) { Yardstick(area, den) }; val f = s.f; val named = beat == "TABLE" || beat == "USE" || beat == "END"
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A 10 metre pole leaning ${tilt.v.roundToInt()}°, its tip ${len(10 * sinD(tilt.v))} m up. Beside it, a block for each lift so far"; shows(Seen(beat, { p -> Offset(s.x + s.w / 2, s.y(p.y)) }, n, bet)) }
            .fingerFor(beat to n, { o -> if (beat == "BET") { if (o.x > s.x - 30 * den) set(((f.o.y - o.y) / s.k).toDouble() - Lifts.HIGH[n]); o.x > s.x - 30 * den } else beat == "HALF" }, { o, _ -> if (beat == "BET") set(((f.o.y - o.y) / s.k).toDouble() - Lifts.HIGH[n]) }, { o, _ -> if (beat == "HALF" && o.x > s.x - 24 * den) { val m = ((f.o.y - o.y) / s.k).toDouble(); val i = (0 until 9).firstOrNull { m <= Lifts.HIGH[it + 1] + 0.02 } ?: 8; pick = i; if (i == 2) sounds.good() else sounds.pop() } })) {
            veins(); shelf(f.o.y); arc(f, 10.0, 90.0, Color(0x885A3A10)); if (beat == "HALF" || beat == "TOP") { dashed(f.at(0.0, 5.0), Offset(s.x, s.y(5.0)), Hue.up, 2f); label(set, "5 m", f.at(0.0, 5.0) + Offset(dp(32f), 0f), Hue.up, Color.White, 14) }
            for (i in 1..n) { val e = f.at(P.polar(10.0, i * 10.0)); drawLine(Color(0x447A1F5C), e, Offset(s.x, s.y(Lifts.HIGH[i])), dp(1.4f)); drawCircle(LEAF[i % 2], dp(3.4f), e); drawLine(Color(0x557A5A2A), f.o, f.at(P.polar(2.6, i * 10.0)), dp(1.2f)) }
            cane(f.o, f.at(P.polar(10.0, tilt.v)), 10.0); drawCircle(Hue.caneDark, dp(7f), f.o); drawCircle(Hue.cane, dp(4f), f.o)
            blocks(set, s, n, pick, named); if (beat == "BET" || beat == "UP") { val base = Lifts.HIGH[if (beat == "BET") n else from]; val a = s.y(base); val b = s.y(base + bet); drawRoundRect(Color(0x55FFFFFF), Offset(s.x, b), Size(s.w, a - b), CornerRadius(dp(3f))); drawRoundRect(Hue.night, Offset(s.x, b), Size(s.w, a - b), CornerRadius(dp(3f)), style = Stroke(dp(2f))); if (beat == "BET") { dashed(Offset(f.o.x, b), Offset(s.x, b), Color(0x8814202B), 1.4f); grab(Offset(s.x + s.w / 2, b), Offset(0f, 1f), Hue.red) } }
            if (tilt.v > 4 && !named) label(set, "${tilt.v.roundToInt()}°", leanSpot(f.o, tilt.v), size = 15) }
        if (beat == "HALF") for (i in 0 until 9) QuietSpot("Block of lift ${i + 1}", Offset(s.x + s.w / 2, s.y((Lifts.HIGH[i] + Lifts.HIGH[i + 1]) / 2))) { pick = i; if (i == 2) sounds.good() else sounds.pop() }
        if (beat == "BET") QuietSpot("The block's top", Offset(s.x + s.w / 2, s.y(Lifts.HIGH[n] + bet))) {} } }
/** The gains, standing on each other. [named]: each with its lean and its sine. */
private fun DrawScope.blocks(set: GeoSetter, s: Yardstick, n: Int, pick: Int, named: Boolean) { var free = Float.MAX_VALUE; for (i in 0 until n) { val a = s.y(Lifts.HIGH[i]); val b = s.y(Lifts.HIGH[i + 1]); drawRect(if (i == pick) Hue.red else LEAF[i % 2], Offset(s.x, b), Size(s.w, a - b)); drawLine(Color(0xFFF8EBCD), Offset(s.x, b), Offset(s.x + s.w, b), dp(1.4f)); val at = if (named) b else (a + b) / 2; val y = min(at, free - dp(if (named) 17f else 16.5f)); free = y; drawLine(Color(0x887A5A2A), Offset(s.x + s.w, at), Offset(s.x + s.w + dp(8f), y), dp(1.2f)); val text = if (named) "${(i + 1) * 10}° ${share(Lifts.HIGH[i + 1] / 10)}" else len(Lifts.GAIN[i]); val b1 = set.set(text, org.navgurukul.geometry.kit.display(androidx.compose.ui.unit.TextUnit(if (named) 14f else 15f, androidx.compose.ui.unit.TextUnitType.Sp), Color(0xFF3A230C))); b1.draw(this, Offset(s.x + s.w + dp(10f), y - b1.h / 2)) } }

// ------------------------------------------------------------------------------------------------ depth 3: Aryabhata's own list, and why the gains shrink

@Composable
private fun OldLeaf(stage: Stage) { val t = Hue.leaf; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val den = LocalDensity.current.density; var beat by remember { mutableStateOf("BET") }; var bet by remember { mutableIntStateOf(3) }; var moved by remember { mutableStateOf(false) }; var n by remember { mutableIntStateOf(0) }; var a by remember { mutableDoubleStateOf(12.0) }; val q = remember { Told("find-corner", 0.5, "8", mapOf(Bug.HALF to "12")) }; val last = remember { Make.only("lift-more", stage.rng, stage.world, LiftMore(8, 35, true)) { it is LiftMore && it.seen } }
    if (beat == "ASK") { AskView(stage, last) { stage.done(Keepsake("The tip always moves sideways to its pole, so a lift near the ground goes up most.", "sin 30° = 0.5, sin 60° = 0.87", "Aryabhata's first 8 lifts of 24 add up to 1719, exactly half of 3438.")) }; return }
    val sum = Lifts.OLD.take(n).sum()
    fun count(v: Int) { if (v != n) { n = v; buzz(); sounds.note(250.0 + 16 * v, 70, 0.16f); if (Lifts.OLD.take(v).sum() == Lifts.LINE / 2) { beat = "FOUND"; sounds.good() } } }
    fun swing(v: Double) { a = v; moved = true; if (abs(v - 60) < 0.8) { a = 60.0; beat = "WHY"; sounds.good() } }
    Place(t, when (beat) { "BET" -> "24 small lifts bring the pole upright: how many bring its tip 'half way' up?"; "SUM" -> "Slide over his numbers until they make '1719', half of 3438."; "FOUND" -> if (bet == 8) "'8' lifts, just as you said: exactly half." else "Only '8' lifts, not $bet: they make exactly half."; "STEP" -> "Why? Swing the pole until only 'half' of its tip's step goes up."; else -> "At '60°' only half of the step goes up: that share is the 'cosine'." },
        when (beat) { "BET" -> "'Aryabhata' listed what each one adds, in the year 499."; "FOUND" -> "8 of his lifts, 3¾° each, are 30°."; "WHY" -> "cos 60° = 0.5, and near the ground it is almost 1."; else -> "" }, pads = 74, pad = { when (beat) {
            "BET" -> Line { Key("One lift less", Icon.LESS, bet > 1) { bet--; moved = true }; Plate("$bet lift${if (bet == 1) "" else "s"}"); Key("One lift more", Icon.MORE, bet < 24) { bet++; moved = true }; Go(t, "Count them", moved) { stage.answered(q, "$bet", stage = 3); beat = "SUM" } }
            "SUM" -> Stepper("$sum", "One number back", "One number on", n > 0, n < 24) { count(n + it) }
            "FOUND" -> Go(t, "But why?") { beat = "STEP"; moved = false }
            "STEP" -> Stepper("${(100 * cosD(a)).roundToInt() / 100.0} up", "Let it down 1°", "Lift it 1°", a > 5, a < 88, Icon.FALL to Icon.RISE) { swing((a.roundToInt() + it).toDouble()) }
            else -> Go(t, "Try one") { beat = "ASK"; stage.asked() } } }) { area ->
        if (beat == "STEP" || beat == "WHY") Tip(stage, beat, area, a, set) { swing(it) } else { val cols = 6; val cw = (area.width - 28 * den) / cols; val leafH = min(area.height * 0.52f, 4 * 44 * den); val ch = leafH / 4; val top = area.height - leafH - 12 * den; val r = min(top - 34 * den, area.width * 0.52f); val f = Field(Offset(area.width * 0.24f, top - 16 * den), r / 10)
            fun cell(i: Int) = Offset(14 * den + (i % cols + 0.5f) * cw, top + (i / cols + 0.5f) * ch)
fun hit(o: Offset): Int { val c = ((o.x - 14 * den) / cw).toInt().coerceIn(0, cols - 1); val row = ((o.y - top) / ch).toInt(); return if (o.y < top - 8 * den || row > 3) -1 else row.coerceAtLeast(0) * cols + c }
            val lean = n * 3.75; val page = remember(area) { Brush.verticalGradient(listOf(Color(0xFFE9C88A), Color(0xFFD9AE66)), top, top + leafH) }
            Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A palm leaf with Aryabhata's 24 numbers: ${Lifts.OLD.joinToString(", ")}. $n of them counted"; shows(Seen(beat, { p -> cell(p.x.toInt()) }, n, sum)) }.fingerFor(beat, { o -> if (beat == "SUM" && hit(o) >= 0) { count(hit(o) + 1); true } else false }, { o, _ -> val i = hit(o); if (i >= 0) count(i + 1) })) {
                veins(); shelf(f.o.y); arc(f, 10.0, 90.0, Color(0x885A3A10)); val e = f.at(P.polar(10.0, lean)); if (beat != "BET") { dashed(f.at(0.0, 5.0), f.at(11.5, 5.0), Hue.up, 2f); label(set, "1719", f.at(12.4, 5.0) + Offset(dp(14f), 0f), Hue.up, Color.White, 14); for (i in 1..n) { val u = turned(Offset(1f, 0f), -i * 3.75); drawLine(LEAF[i % 2], f.o + u * (r - dp(6f)), f.o + u * (r + dp(4f)), dp(2f), StrokeCap.Round) } }; label(set, "3438", f.at(0.0, 10.0) + Offset(-dp(28f), 0f), Hue.slope, Color.White, 14)
                cane(f.o, e, 10.0, 7f, rings = false); drawCircle(Hue.caneDark, dp(6f), f.o); if (n > 0) { drawLine(Hue.up, e, Offset(e.x, f.o.y), dp(3f), StrokeCap.Round); label(set, "$sum", Offset(e.x + dp(30f), (e.y + f.o.y) / 2), Hue.up, Color.White, 15) }
                drawRoundRect(page, Offset(dp(8f), top - dp(4f)), Size(size.width - dp(16f), leafH + dp(8f)), CornerRadius(dp(12f))); drawRoundRect(Color(0xFF8A5A14), Offset(dp(8f), top - dp(4f)), Size(size.width - dp(16f), leafH + dp(8f)), CornerRadius(dp(12f)), style = Stroke(dp(2f))); for (i in 1..3) drawLine(Color(0x558A5A14), Offset(dp(16f), top + i * ch), Offset(size.width - dp(16f), top + i * ch), dp(1.4f))
                for (i in 0 until 24) { val c = cell(i); if (i < n) drawRoundRect(LEAF[0], c - Offset(cw / 2 - dp(2f), ch / 2 - dp(2f)), Size(cw - dp(4f), ch - dp(4f)), CornerRadius(dp(7f))); write(set, "${Lifts.OLD[i]}", c, if (i < n) Color(0xFFFFF3D6) else Color(0xFF4A2B08), 18) } } } } }

/** The pole's tip takes one small step, always square to the pole: how much of it is up? */
@Composable
private fun Tip(stage: Stage, beat: String, area: Size, a: Double, set: GeoSetter, onSwing: (Double) -> Unit) { val den = LocalDensity.current.density; val f = remember(area) { val k = min((area.width - 70 * den) / 13.5f, (area.height - 50 * den) / 13.5f); Field(Offset(area.width / 2 - 5f * k, area.height - 28 * den - rise(area.height, 13.5f * k + 50 * den)), k) }
    fun at(o: Offset) = angleOf(f.back(o)).coerceIn(3.0, 88.0)
    Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A pole leaning ${a.roundToInt()}°. Its tip's next step goes ${share(cosD(a))} up"; shows(Seen(beat, f::at, a)) }.fingerFor(beat, { o -> if (beat == "STEP") onSwing(at(o)); beat == "STEP" }, { o, _ -> onSwing(at(o)) })) {
        veins(); shelf(f.o.y); arc(f, 10.0, 90.0, Color(0x885A3A10)); val e = f.at(P.polar(10.0, a)); cane(f.o, e, 10.0); drawCircle(Hue.caneDark, dp(7f), f.o); drawCircle(Hue.cane, dp(4f), f.o); val s = 3.4 * f.k; val step = turned(Offset(0f, -s.toFloat()), -a); val up = Offset(0f, step.y); val side = Offset(step.x, 0f)
        drawLine(Hue.up, e, e + up, dp(5f), StrokeCap.Round); if (side.getDistance() > 2f) drawLine(Hue.along, e + up, e + up + side, dp(5f), StrokeCap.Round); drawLine(Hue.night, e, e + step, dp(4f), StrokeCap.Round); val u = step / step.getDistance(); val n = Offset(-u.y, u.x); for (w in listOf(-1f, 1f)) drawLine(Hue.night, e + step, e + step - u * dp(12f) + n * dp(7f * w), dp(4f), StrokeCap.Round)
        label(set, "${share(cosD(a))} up", e + up / 2f + Offset(dp(46f), 0f), Hue.up, Color.White, 16); label(set, "step 1", e + step * 1.1f + Offset(-dp(30f), -dp(12f)), size = 14); label(set, "${a.roundToInt()}°", leanSpot(f.o, a), size = 16); grab(f.at(P.polar(6.2, a)), turned(Offset(0f, 1f), -a), Hue.cane, Hue.night) }
    QuietSpot("The pole", f.at(P.polar(6.2, a))) {} }
