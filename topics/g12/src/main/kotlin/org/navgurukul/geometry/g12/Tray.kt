package org.navgurukul.geometry.g12

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import kotlin.math.abs

/** Will the beads spill? A tray swings out of a trunk on two arms and never tilts; a neater one is level for one moment only. Someone who comes back is given a trunk without its second arm, and must say how long it is. Then: what made the difference, and one half turn that explains it all. */
@Composable
internal fun TrayWay(stage: Stage) { var step by remember { mutableIntStateOf(0) }; val new = remember { stage.novice > 0.7 }; val back = stage.depth >= 2; val order = remember { (if (back) listOf(BUILD, 1) else listOf(0, 1, 2)) + (if (new) emptyList() else listOf(3, 4)) + listOf(5, 6, 7) }; val leaning = remember { Rig().at(25.0)!! }; var made by remember { mutableStateOf<Order?>(null) }; fun on() { step++ }
    when (order[step]) { BUILD -> Build(stage) { made = it; on() }; 0 -> PullOut(stage, ::on); 1 -> Neat(stage, ::on); 2 -> Mend(stage, ::on); 3 -> Corners(stage, ::on); 4 -> Threads(stage, ::on)
        /* At first one tap shows where a part lands; later one must say so oneself. */ 5 -> SpinAndMatch(stage, leaning.all, Table.SHEET, pair = !new && back, need = 3, halves = back, open = "Why? Twist the paper copy 'half a turn' about the ring.", next = ::on); 6 -> NameIt(stage, leaning.all, ::on)
        else -> { val q = remember { if (new) Make.other(stage.rng, false) else if (!back) Make.lean(stage.rng, stage.level() > 0.35, false, stage.world) else Make.other(stage.rng, true) }
            AskView(stage, q) { stage.done(if (new && !back) Keep.first("A tray on two equal arms: right up, over and down, not one bead rolled.") else Keep.fits(made?.let { "Arms ${it.arm} and ${it.arm} cm, tray and base ${it.base} and ${it.base} cm: level all the way." } ?: "A tray on two equal arms: right up, over and down, not one bead rolled.")) } } } }
private const val BUILD = 8

private fun big(deg: Double) = "${Math.round(deg)}°"

/** A trunk with one arm and no tray yet. How long is the other arm, and how far apart are the tray's pins? What was chosen is built and pulled out, and the beads say whether it was so. */
@Composable
private fun Build(stage: Stage, next: (Order) -> Unit) { val o = remember { Order.ALL.random(stage.rng) }; var arm by remember { mutableStateOf<Int?>(null) }; var pins by remember { mutableStateOf<Int?>(null) }; val sounds = LocalSounds.current; val a = arm; val p = pins; var tries by remember { mutableIntStateOf(0) }
    if (a == null || p == null) { Floor(if (a == null) "Make a tray that never spills. How long must the 'right arm' be?" else "The base's pins are ${o.base} cm apart. How far apart are the 'tray's'?", Hue.wall, pad = { Bar { for (n in if (a == null) o.arms else o.pins) Pick("$n cm", tight = true, wide = 68.dp) { if (a == null) arm = n else pins = n; sounds.pop() } } }) { Unmade(o, a) }; return }
    val rig = remember(a, p) { o.rig(a, p) }; val (low, high) = remember(rig) { rig.reach() }; val swing = remember(rig) { Swing(0.0, low, high, stage.still) }; val spill = remember(rig) { Spill(LEFT_END.toDouble(), RIGHT_END.toDouble(), stage.rng.nextInt()) }; val tilt = abs(rig.at(swing.lean)!!.tilt); var worst by remember(rig) { mutableDoubleStateOf(0.0) }; var far by remember(rig) { mutableDoubleStateOf(0.0) }; LaunchedEffect(swing.lean) { worst = maxOf(worst, tilt); far = maxOf(far, abs(swing.lean)) }
    val wrong = o.wrong(a, p); val over = wrong != null && worst >= Order.TIPS && far >= 3; val good = wrong == null && far >= 40; LaunchedEffect(over, good) { if (over) sounds.thud() else if (good) sounds.good() }
    val say = when { good -> "Opposite sides 'equal', so they stay 'parallel'. It is always level."; over -> if (wrong == "arm") "It tips: one arm is ${o.arm} cm, and the other is '$a cm'." else "It tips: ${o.base} cm between the pins below, but '$p cm' up here."; far > 3 -> "Pull it further over. Do the beads stay?"; else -> "Now take hold of the 'tray' and pull it over." }
    Floor(say, Hue.wall, pad = { if (good) Go("Go on") { next(o) } else if (over) Go(if (wrong == "arm") "Change the arm" else "Change the pins") { if (wrong == "arm") arm = null else pins = null; tries++ } else Pick("Swing it 15°") { swing.to(if (swing.lean >= high - 0.5) low else (swing.goal ?: swing.lean) + 15) } }) {
        TrunkScene(rig, swing, spill, stage.still, "A trunk with arms of ${o.arm} and $a cm. Its pins are ${o.base} cm apart, and the tray's are $p cm apart. The tray ${if (tilt < 0.4) "lies level" else "tilts"}.") { plot, at, u, set -> val (pa, b, c, d) = at.all.map(plot::at); val k = plot.scale; widths(b, c, pa, d, k, u, set, "$p cm", "${o.base} cm"); arms(pa, b, d, c, k, u, set, "${o.arm} cm", "$a cm")
            if (tilt >= 1) stamp(set, "tilts ${big(tilt)}", (b + c) / 2f - Offset(0f, 3.6f * k), u, Hue.bad) else if (good) { heads(pa, b, 1, u, Hue.one, 0.22f); heads(d, c, 1, u, Hue.one, 0.22f); heads(pa, d, 2, u, Hue.two, 0.2f); heads(b, c, 2, u, Hue.two, 0.2f) } }
        if (good) Signs("AB = DC", "AD = BC") } }
/** The base and what is there of the arms: a dashed line where the right one is missing. */
@Composable
private fun BoxWithConstraintsScope.Unmade(o: Order, arm: Int?) { val u = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val plot = remember(w, h) { rigPlot(w, h, u) }; val set = rememberGeo(); Backdrop(w, h) { stall(u, plot.at(P(0.0, -Spill.FLOOR)).y); base(plot, o.base.toDouble(), Load.BEADS, u) }
    Canvas(Modifier.fillMaxSize().testTag("unmade").semantics { contentDescription = "A trunk with a left arm of ${o.arm} cm. The pins of its base are ${o.base} cm apart. " + if (arm == null) "The right arm is missing." else "The right arm is $arm cm. The tray is missing." }) { val k = plot.scale; val a = plot.at(P.O); val d = plot.at(P(o.base, 0)); val b = plot.at(P(0, o.arm)); bar(a, b, 0.86f * k); stamp(set, "${o.base} cm", (a + d) / 2f - Offset(0f, 1.5f * k), u, Hue.two, 14f); stamp(set, "${o.arm} cm", (a + b) / 2f + Offset(3.2f * k, 0f), u, Hue.one, 14f)
        if (arm == null) { val e = d - Offset(0f, 9f * k); dashed(d, e, u, Hue.bad, 3f); pin(d, 0.4f * k); stamp(set, "? cm", (d + e) / 2f - Offset(3.2f * k, 0f), u, Hue.bad, 17f) }
        else { val c = plot.at(P(o.base, arm)); bar(d, c, 0.86f * k); stamp(set, "$arm cm", (d + c) / 2f - Offset(3.2f * k, 0f), u, Hue.one, 14f); dashed(b, c, u, Hue.bad, 3f); stamp(set, "? cm", (b + c) / 2f - Offset(0f, 1.8f * k), u, Hue.bad, 17f) } } }
private fun DrawScope.arms(a: Offset, b: Offset, d: Offset, c: Offset, k: Float, u: Float, set: GeoSetter, left: String, right: String) { stamp(set, left, (a + b) / 2f + Offset(3.0f * k, 0f), u, Hue.one, 14f); stamp(set, right, (d + c) / 2f - Offset(3.0f * k, 0f), u, Hue.one, 14f) }

@Composable
private fun PullOut(stage: Stage, next: () -> Unit) { val rig = remember { Rig() }; val swing = remember { Swing(-50.0, -50.0, 50.0, stage.still) }; val spill = remember { Spill(LEFT_END.toDouble(), RIGHT_END.toDouble(), stage.rng.nextInt()) }; var bet by remember { mutableStateOf<String?>(null) }; val ghosts = remember { mutableStateListOf<Double>() }; val done = swing.lean > 48
    var out by remember { mutableStateOf(false) }; LaunchedEffect(done) { if (done) out = true }; LaunchedEffect(swing.lean) { for (g in listOf(-50.0, -25.0, 0.0, 25.0, 50.0)) if (swing.lean >= g - 1 && g !in ghosts && (g == -50.0 || swing.lean > -49)) ghosts += g }
    val say = when { out -> if (bet == "No") "As you said, not one bead rolled. It always faces the 'same way'." else "Not one bead rolled. The tray always faces the 'same way'."; bet == null -> "Pull the tray out of its trunk. Will the beads 'spill'?"; swing.lean < -49 -> "Take hold of the 'tray' and pull it over to the right."; else -> "All the way over. Watch the 'beads'." }
    Floor(say, Hue.wall, pad = { if (out) Go("Try another trunk", onClick = next) else if (bet == null) Bar { for (b in listOf("Yes", "No")) Pick(b, wide = 84.dp) { bet = b } } else Pick("Swing it over 20°") { swing.by(20.0) } }) {
        TrunkScene(rig, swing, spill, stage.still, "A trunk with a tray of beads on two brass arms. The tray lies level.", ghosts = ghosts, faces = out) } }

/** Two equal arms again, but the tray's holes are 8 cm apart and the base's 12. */
@Composable
private fun Neat(stage: Stage, next: () -> Unit) { val rig = remember { Rig(hole = 8.0) }; val swing = remember { Swing(rig.levelAt, -5.0, 40.0, stage.still) }; val spill = remember { Spill(LEFT_END.toDouble(), RIGHT_END.toDouble(), stage.rng.nextInt()) }; var bet by remember { mutableStateOf<String?>(null) }; val tilt = abs(rig.at(swing.lean)!!.tilt); var worst by remember { mutableDoubleStateOf(0.0) }; LaunchedEffect(tilt) { if (tilt > worst) worst = tilt }; val spilled by remember { derivedStateOf { spill.moves > 0 && spill.gone > 0 } }; val over = worst > 9 || worst > 5 && spilled
    val say = when { over -> "Level for 'one moment' only. A little push, and it tips."; bet == null -> "Now the tray's pins are 'closer', and it stands level. Is it safe?"; worst < 0.3 -> "Then pull the tray, or push it back."; else -> "A little further. Watch the 'beads'." }
    Floor(say, Hue.wall, pad = { if (over) Go(if (stage.depth >= 2) "Go on" else "Mend it", onClick = next) else if (bet == null) Bar { for (b in listOf("Safe", "Not safe")) Pick(b, wide = 84.dp) { bet = b } } else Pick("Swing it 10°") { swing.by(10.0) } }) {
        TrunkScene(rig, swing, spill, stage.still, "A trunk with a tray whose pins are 8 cm apart, while the base's pins are 12 cm apart. The tray ${if (tilt < 0.3) "lies level" else "tilts"}.") { plot, pins, u, set -> if (stage.depth >= 2) widths(plot.at(pins.b), plot.at(pins.c), plot.at(pins.a), plot.at(pins.d), plot.scale, u, set, "8 cm", "12 cm"); if (tilt >= 0.5 && stage.depth >= 2) stamp(set, "tilts ${tidy(tilt)}°", plot.at((pins.b + pins.c) / 2.0) - Offset(0f, 3.4f * plot.scale), u, Hue.bad) } } }
private fun DrawScope.widths(b: Offset, c: Offset, a: Offset, d: Offset, k: Float, u: Float, set: GeoSetter, top: String, low: String) { stamp(set, top, (b + c) / 2f + Offset(0f, 1.6f * k), u, Hue.two, 14f); stamp(set, low, (a + d) / 2f - Offset(0f, 1.5f * k), u, Hue.two, 14f) }

/** For a first visit, without numbers: the loose pin goes from hole to hole until the tray lies level even far out. */
@Composable
private fun Mend(stage: Stage, next: () -> Unit) { var hole by remember { mutableIntStateOf(8) }; val rig = remember(hole) { Rig(hole = hole.toDouble()) }; val swing = remember { Swing(40.0, 40.0, 40.0, stage.still) }; val free = remember { Swing(40.0, -50.0, 50.0, stage.still) }; var set12 by remember { mutableStateOf(false) }; val good = hole == 12; val tilt = rig.at(40.0)!!.tilt; val sounds = LocalSounds.current; var seen by remember { mutableStateOf(setOf<Int>()) }
    val beads = remember(set12) { if (set12) Spill(LEFT_END.toDouble(), RIGHT_END.toDouble(), 7) else null }; val zone = Math.round(free.lean / 25).toInt(); LaunchedEffect(zone, set12) { if (set12) seen = seen + zone }; val sure = set12 && seen.size >= 4
    val say = when { sure -> "Tray like the base, arms like each other: so it 'stays' level."; set12 -> "Beads back in. Swing it: does it 'stay' level now?"; good -> "Level, even out here! Compare its pins with the pins of the 'base'."; hole == 13 -> "Too far: now it tips the 'other' way."; hole > 8 -> "Still tipping. Slide the loose pin 'on', hole by hole."; else -> "Held out here, it tips. Slide the 'loose pin' along the tray's holes." }
    Floor(say, Hue.wall, pad = { if (sure) Go("Go on", onClick = next) else if (set12) Pick("Swing it 25°") { free.to(if (free.lean <= -49) 50.0 else free.lean - 25) } else if (good) Go("Pin it there") { set12 = true; sounds.good() } else Pick("Next hole") { hole = if (hole == 13) 8 else hole + 1 } }) {
        TrunkScene(rig, if (set12) free else swing, beads, stage.still, "The tray hangs out to the right. Its loose pin is in the hole at $hole cm, and it ${if (abs(tilt) < 0.1) "lies level" else "tilts"}.", holes = 8..13, onHole = if (set12) null else { h -> if (h != hole) { hole = h; sounds.pop() } }) { plot, pins, u, set -> val (a, b, c, d) = pins.all.map(plot::at); val k = plot.scale
            if (!set12) { drawCircle(Hue.word, 0.95f * k, c, style = androidx.compose.ui.graphics.drawscope.Stroke(3 * u)) }
            else { strokes(a, b, 1, u, Hue.one, 0.34f); strokes(d, c, 1, u, Hue.one, 0.34f); strokes(a, d, 2, u, Hue.two, 0.36f); strokes(b, c, 2, u, Hue.two, 0.36f); if (sure) { heads(a, b, 1, u, Hue.one, 0.58f); heads(d, c, 1, u, Hue.one, 0.58f); heads(a, d, 2, u, Hue.two, 0.6f); heads(b, c, 2, u, Hue.two, 0.6f) }; letters(a, b, c, d, k, u, set) } }
        if (sure) Signs("AB = DC", "AD = BC") } }
private fun DrawScope.letters(a: Offset, b: Offset, c: Offset, d: Offset, k: Float, u: Float, set: GeoSetter) { stamp(set, "A", a + Offset(-1.5f * k, 0f), u, size = 14f); stamp(set, "D", d + Offset(1.5f * k, 0f), u, size = 14f); stamp(set, "B", b + Offset(-1.6f * k, 1.1f * k), u, size = 14f); stamp(set, "C", c + Offset(1.4f * k, 1.4f * k), u, size = 14f) }

/** Four square corners, pushed over: what one gains, the next one loses. */
@Composable
private fun Corners(stage: Stage, next: () -> Unit) { val rig = remember { Rig() }; val swing = remember { Swing(0.0, -50.0, 50.0, stage.still) }; var far by remember { mutableDoubleStateOf(0.0) }; val x = Math.round(swing.lean).toDouble(); LaunchedEffect(x) { far = maxOf(far, abs(x)) }; val done = far >= 20
    val say = when { done -> "What one corner loses, the 'next' one gains. Together: 180°."; far > 0 -> "Which corners stay 'alike'? Lean it over a little more."; else -> "Square, with four corners of '90°'. Push it: what happens to them?" }
    Floor(say, Hue.wall, pad = { if (done) Go("Go on", onClick = next) else Pick("Swing it 5°") { swing.by(5.0) } }) {
        TrunkScene(rig, swing, null, stage.still, "The arms lean ${Math.abs(x.toInt())} degrees. Corners A and C are ${big(90 - x)}, corners B and D are ${big(90 + x)}.", whole = 1.0) { plot, pins, u, set -> val (a, b, c, d) = pins.all.map(plot::at); val k = plot.scale; corners(a, b, c, d, swing.lean, k, u, set, listOf(big(90 - x), big(90 + x), big(90 - x), big(90 + x))); letters(a, b, c, d, k, u, set) }
        if (done) Signs("${big(90 - x)} + ${big(90 + x)} = 180°", "∠A = ∠C") } }
/** The four corners of the leaning arms, the matching ones in one colour. */
internal fun DrawScope.corners(a: Offset, b: Offset, c: Offset, d: Offset, lean: Double, k: Float, u: Float, set: GeoSetter, says: List<String?>) { val r = 2.5f * k; val f = 90 - lean
    wedge(a, 0.0, f, r, Hue.one, u, 0.62f); wedge(c, 180.0, f, r, Hue.one, u, 0.62f); wedge(d, f, 180 - f, r, Hue.two, u, 0.5f); wedge(b, f + 180, 180 - f, r, Hue.two, u, 0.5f); for (o in listOf(a, b, c, d)) pin(o, 0.4f * k)
    says[0]?.let { stamp(set, it, a + ray(f / 2) * (3.7f * k), u, Hue.one, 15f) }; says[2]?.let { stamp(set, it, c + ray(180 + f / 2) * (3.7f * k), u, Hue.one, 15f) }; says[3]?.let { stamp(set, it, d + ray(f + (180 - f) / 2) * (3.5f * k), u, Hue.two, 15f) }; says[1]?.let { stamp(set, it, b + ray(f + 180 + (180 - f) / 2) * (3.5f * k), u, Hue.two, 15f) } }

/** Two elastic threads from corner to corner, with a ring where they cross. */
@Composable
private fun Threads(stage: Stage, next: () -> Unit) { val rig = remember { Rig() }; val swing = remember { Swing(0.0, -45.0, 45.0, stage.still) }; var far by remember { mutableDoubleStateOf(0.0) }; LaunchedEffect(swing.lean) { far = maxOf(far, abs(swing.lean)) }; val done = far >= 20; val p = rig.at(swing.lean)!!; val ac = p.a far p.c; val bd = p.b far p.d
    val say = when { done -> "One grew and one shrank. But the ring still cuts 'both' in half."; else -> "These threads are the 'diagonals'. Push: what stays equal?" }
    Floor(say, Hue.wall, pad = { if (done) Go("Go on", onClick = next) else Pick("Swing it 10°") { swing.by(10.0) } }) {
        TrunkScene(rig, swing, null, stage.still, "Threads AC and BD, ${tidy(ac)} and ${tidy(bd)} cm long, cross at a ring that halves both.") { plot, pins, u, set -> val (a, b, c, d) = pins.all.map(plot::at); val m = (a + c) / 2f; val k = plot.scale
            for ((s, e, col) in listOf(Triple(a, c, Hue.one), Triple(b, d, Hue.two))) { drawLine(androidx.compose.ui.graphics.Color.White, s, e, 6 * u, StrokeCap.Round); drawLine(col, s, e, 3.4f * u, StrokeCap.Round) }; for (o in listOf(a, b, c, d)) pin(o, 0.4f * k); ringAt(m, u)
            stamp(set, tidy(ac / 2), mix(a, c, 0.24f), u, Hue.one, 14f); stamp(set, tidy(ac / 2), mix(a, c, 0.76f), u, Hue.one, 14f); stamp(set, tidy(bd / 2), mix(b, d, 0.24f), u, Hue.two, 14f); stamp(set, tidy(bd / 2), mix(b, d, 0.76f), u, Hue.two, 14f); letters(a, b, c, d, k, u, set) }
        if (done) Signs("AM = MC", "BM = MD") } }
