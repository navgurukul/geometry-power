package org.navgurukul.geometry.g24

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.core.learn.Drag
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// The hillside: a leaning pole of cane, a red loop that slides on it, and the thread that hangs from the loop.

/** The pole's lean and how far up it the loop sits. */
internal class Pole(lean: Double, loop: Double) { var lean by mutableDoubleStateOf(lean); var loop by mutableDoubleStateOf(loop); val up get() = loop * sinD(lean); val along get() = loop * cosD(lean) }
internal const val POLE = 15.0

/** Where the pole stands in a scene of size [area]: its foot low on the left, and room for all [long] metres of it, however it leans. */
internal fun hillField(area: Size, den: Float, long: Double = POLE, left: Float = 32f, base: Float = 34f): Field { val k = min((area.width - (left + 26) * den) / long, (area.height - (base + 24) * den) / long).toFloat(); return Field(Offset(left * den, area.height - base * den - rise(area.height, (long * k).toFloat() + (base + 24) * den)), k) }

/** What the drawing of one frame needs. */
internal class Brushes(val set: GeoSetter, val path: Path) { var pulse = 0f; var time = 0f; var swing = 0.0 }

/**
 * The scene. A finger on the loop slides it along the pole; a finger elsewhere swings the pole about its foot. Each is on only when its function is given.
 * [behind] is drawn under the pole and [over] on top of everything. [steps]: draw the small step of every metre. [hang]: draw the thread, down to the ground. [direct]: a swing follows the finger itself, not the pole it took hold of. [cane]: how much of the pole is really there, when it is not [long]. [calm]: nothing moves by itself, for a scene deep in cloud that costs much to draw.
 */
@Composable
internal fun Hillside(stage: Stage, pole: Pole, beat: String, area: Size, says: String, long: Double = POLE, most: Double = POLE, onLoop: ((Double) -> Unit)? = null, onLean: ((Double) -> Unit)? = null, steps: Boolean = true, hang: Boolean = true, bare: Boolean = false, what: Any? = null, direct: Boolean = false, cane: Double = long, calm: Boolean = false,
                      onLost: () -> Unit = {}, onTapLine: ((Role) -> Unit)? = null, behind: DrawScope.(Field, Brushes) -> Unit = { _, _ -> }, over: DrawScope.(Field, Brushes) -> Unit = { _, _ -> }) {
    val den = LocalDensity.current.density; val f = remember(area, long) { hillField(area, den, long) }; val hills = remember(area) { Hills(area, f.o.y, den) }; val b = Brushes(rememberGeo(), remember { Path() }); val awake = rememberAwake(); val swing = remember { Swing() }; val grown = remember { FloatArray(40) }
    val sounds = LocalSounds.current; val buzz = rememberBuzz(); val trail = remember { ArrayList<Triple<Number, Number, Number>>() }
    val time by rememberFrames(!stage.still && !calm, awake) { dt -> swing.step(dt, pole.along, pole.up); val n = floor(pole.loop + 1e-6).toInt(); for (i in grown.indices) grown[i] = if (i < n) (grown[i] + dt * 5.5f).coerceAtMost(1f) else 0f }
    var held by remember { mutableStateOf("") }; var off by remember { mutableDoubleStateOf(0.0) }
    fun dir(a: Double) = P.polar(1.0, a)
    fun slide(to: Double) { val was = floor(pole.loop + 1e-6).toInt(); val v = to.coerceIn(1.0, most); onLoop?.invoke(v); val now = floor(pole.loop + 1e-6).toInt(); if (now != was) { buzz(); sounds.note(290.0 + 24 * now, 90, 0.18f) }; awake.stir() }
    Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = says; shows(Seen(beat, f::at, pole, what)) }.wakes(awake).fingerFor(beat, { o ->
        val p = f.back(o); val at = dir(pole.lean) * pole.loop; val near = 34 * den / f.k; trail.clear()
        held = when { onTapLine != null && onLean == null && onLoop == null -> "TAP"; onLoop != null && (p far at) < near -> "LOOP"; onLean != null && (gapToPiece(p, P.O, dir(pole.lean) * long) < near || onLoop == null) -> "LEAN"; onLoop != null && gapToPiece(p, P.O, dir(pole.lean) * long) < near -> "POLE"; else -> "NONE" }
        if (held == "LOOP") off = pole.loop - (p dot dir(pole.lean)); if (held == "LEAN") off = if (!direct && gapToPiece(p, P.O, dir(pole.lean) * long) < near) pole.lean - angleOf(p) else 0.0; true
    }, { o, _ -> val p = f.back(o); if (trail.size < 400) trail += Triple(System.currentTimeMillis(), o.x / den, o.y / den); when (held) { "LOOP" -> slide(((p dot dir(pole.lean)) + off).let { v -> if (abs(v - v.roundToInt()) < 0.12) v.roundToInt().toDouble() else v }); "LEAN" -> onLean?.invoke((angleOf(p) + off).coerceIn(2.0, 90.0)) } },
        { o, tapped -> val p = f.back(o); if (tapped) { if (held == "POLE" || held == "LOOP") slide((p dot dir(pole.lean)).roundToInt().toDouble()) else if (onTapLine != null) lineAt(p, pole, 30.0 * den / f.k)?.let(onTapLine) else if (held == "NONE") onLost() }
            else if ((held == "NONE" || held == "POLE") && trail.size > 3 && stage.hand(trail, (area.width / den).toDouble()).most != Drag.STILL) onLost(); held = "" })) {
        b.time = time; b.pulse = if (stage.still || calm || awake.asleep) 0.5f else 0.5f + 0.5f * sin(time * 3.2f); b.swing = if (stage.still || calm) 0.0 else swing.turn
        hills.draw(this, if (stage.still) 0f else time); hills.grass(this); behind(f, b)
        val n = floor(pole.loop + 1e-6).toInt(); if (steps && !bare) for (i in 0 until n) step(b.path, f, pole.lean, i, if (stage.still) 1f else 0.35f + 0.65f * grown[i], if (stage.still) 1f else grown[i].coerceAtLeast(0.3f), i == n - 1)
        val top = f.at(dir(pole.lean) * pole.loop); val tip = f.at(dir(pole.lean) * cane)
        cane(f.o, tip, cane); if (hang && pole.up > 0.02) thread(top, (pole.up * f.k).toFloat(), b.swing)
        drawCircle(Hue.caneDark, dp(7f), f.o); drawCircle(Hue.cane, dp(4f), f.o); if (!bare) loop(top, tip - f.o, held == "LOOP", if (onLoop != null) b.pulse else 0f)
        if (onLean != null) { val end = f.at(dir(pole.lean) * min(long, pole.loop + (if (long - pole.loop > 2.5) 2.2 else -2.6))); val u = tip - f.o; if (!stage.still) grab(end, Offset(-u.y, u.x), Hue.cane, Hue.night, b.pulse) else grab(end, Offset(-u.y, u.x), Hue.cane, Hue.night) }
        over(f, b) }
    if (onLoop != null) QuietSpot("The red loop", f.at(dir(pole.lean) * pole.loop)) {}
    if (onTapLine != null) for ((r, o) in listOf(Role.HYP to f.at(dir(pole.lean) * (pole.loop * 0.5)), Role.OPP to f.at(pole.along, pole.up * 0.5), Role.ADJ to f.at(pole.along * 0.5, 0.0))) QuietSpot(when (r) { Role.HYP -> "The pole"; Role.OPP -> "The thread"; else -> "The ground" }, o) { onTapLine(r) } }
internal fun angleOf(p: P): Double { val d = Math.toDegrees(kotlin.math.atan2(p.y, p.x)); return if (d < -90) 90.0 else d }
/** Which of the three lines a tap at [p] means. */
private fun lineAt(p: P, pole: Pole, near: Double): Role? { val top = P.polar(pole.loop, pole.lean); val foot = P(pole.along, 0.0); return listOf(Role.HYP to gapToPiece(p, P.O, top), Role.OPP to gapToPiece(p, top, foot), Role.ADJ to gapToPiece(p, P.O, foot)).minBy { it.second }.takeIf { it.second <= near }?.first }

/** The lean at the pole's foot, with its size. */
internal fun DrawScope.leanMark(f: Field, b: Brushes, a: Double, text: String = "${a.roundToInt()}°", r: Float = 40f, color: Color = Hue.night) { lean(f.o, a, r, color); label(b.set, text, leanSpot(f.o, a, r + 24f), size = 16) }
/** Ground, thread and pole lit up. */
internal fun DrawScope.lightUp(f: Field, pole: Pole, r: Role) { val top = f.at(P.polar(pole.loop, pole.lean)); val foot = f.at(pole.along, 0.0); val (a, b) = when (r) { Role.HYP -> f.o to top; Role.OPP -> top to foot; Role.ADJ -> f.o to foot }; drawLine(Color(0xAAFFE45C), a, b, dp(19f), StrokeCap.Round); drawLine(Hue.of(r, false), a, b, dp(4.5f), StrokeCap.Round) }
/** A slate hung in the sky, one line for each thing found. */
internal fun DrawScope.slate(set: GeoSetter, lines: List<String>, at: Offset, size: Int = 18) { if (lines.isEmpty()) return; val bs = lines.map { set.set(it, display(size.sp, Color(0xFFFFF7E2))) }; val w = bs.maxOf { it.w } + dp(26f); val row = dp(size * 1.72f) * (sp1()); val h = row * lines.size + dp(12f)
    drawLine(Hue.caneDark, at + Offset(w * 0.5f, -dp(26f)), at + Offset(dp(14f), 0f), dp(1.6f)); drawLine(Hue.caneDark, at + Offset(w * 0.5f, -dp(26f)), at + Offset(w - dp(14f), 0f), dp(1.6f)); drawRoundRect(Hue.caneDark, at - Offset(dp(3f), dp(3f)), Size(w + dp(6f), h + dp(6f)), CornerRadius(dp(8f))); drawRoundRect(Hue.night, at, Size(w, h), CornerRadius(dp(5f)))
    bs.forEachIndexed { i, b -> b.draw(this, at + Offset(dp(13f), dp(6f) + row * i + (row - b.h) / 2)) } }
private fun DrawScope.sp1() = fontScale.coerceAtLeast(1f)

/** A thread pulled out along a rule, from 0 to [most] metres. The finger sets its length to half a metre. */
@Composable
internal fun ThreadRule(length: Double, most: Double, says: String, onLength: (Double) -> Unit) { val set = rememberGeo(); val buzz = rememberBuzz(); val den = LocalDensity.current.density; var wide by remember { mutableStateOf(1f) }; val side = 18 * den
    fun at(x: Float) = (((x - side) / (wide - 2 * side) * most) * 2).roundToInt() / 2.0
    fun go(x: Float) { val v = at(x).coerceIn(0.5, most); if (v != length) { onLength(v); if (v % 1.0 == 0.0) buzz() } }
    Box(Modifier.widthIn(max = 460.dp).fillMaxWidth().height(66.dp).background(Color(0xFFF7E7BE), RoundedCornerShape(8.dp))) { Canvas(Modifier.fillMaxSize().testTag("rule").semantics { contentDescription = says; shows(Seen("RULE", { p -> Offset(side + (p.x / most).toFloat() * (wide - 2 * side), 24 * den) }, length)) }
        .fingerFor(Unit, { o -> go(o.x); true }, { o, _ -> go(o.x) })) { wide = size.width; val k = (size.width - 2 * side) / most.toFloat(); val y = dp(24f)
        for (i in 0..most.toInt()) { val x = side + i * k; val five = i % 5 == 0; drawLine(Hue.caneDark, Offset(x, size.height), Offset(x, size.height - dp(if (five) 13f else 7f)), dp(if (five) 2f else 1.2f)); if (five) write(set, "$i", Offset(x, size.height - dp(21f)), Hue.caneDark, 13) }
        drawLine(Hue.up, Offset(side, y), Offset(side + (length * k).toFloat(), y), dp(3.4f), StrokeCap.Round); drawCircle(Hue.caneDark, dp(8f), Offset(side, y)); drawCircle(Hue.up, dp(5.4f), Offset(side, y)); grab(Offset(side + (length * k).toFloat(), y), Offset(1f, 0f)) } } }

/** sin, cos and tan of one corner, side by side, rolling as it opens. A name that has not been found yet is left out. */
@Composable
internal fun Three(a: Double, known: List<Trig> = Trig.entries, lit: Trig? = null) = Row(Modifier.widthIn(max = 420.dp).fillMaxWidth(), Arrangement.spacedBy(8.dp)) { for (t in known) { val gone = t == Trig.TAN && a >= 89.95; val v = if (gone) "none" else if (t == Trig.TAN && t.of(a) >= 10) dec(t.of(a), 0) else share(t.of(a))
    Column(Modifier.weight(1f).background(if (lit == t) Color(0xFF3A2C08) else Hue.night, RoundedCornerShape(8.dp)).padding(vertical = 5.dp).semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) { Geo("${t.short} ${a.roundToInt()}°", style = sans(14.sp, Color(0xFFD5DEE4), FontWeight.SemiBold)); Geo(v, style = display(22.sp, if (lit == t) Hue.slopeLit else Color(0xFFFFF7E2), FontWeight.Bold)) } } }

/** One of the three numbers for a few leans, side by side. */
@Composable
internal fun Several(t: Trig, leans: List<Int>) = Row(Modifier.widthIn(max = 420.dp).fillMaxWidth(), Arrangement.spacedBy(8.dp)) { for (a in leans) Column(Modifier.weight(1f).background(Hue.night, RoundedCornerShape(8.dp)).padding(vertical = 5.dp).semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) { Geo("${t.short} $a°", style = sans(14.sp, Color(0xFFD5DEE4), FontWeight.SemiBold)); Geo(share(t.of(a.toDouble())), style = display(22.sp, Color(0xFFFFF7E2), FontWeight.Bold)) } }

/** The buttons that swing the pole without a drag. */
@Composable internal fun LeanKeys(pole: Pole, least: Double = 2.0, most: Double = 90.0, text: String = "${pole.lean.roundToInt()}°", onLean: (Double) -> Unit) = Stepper(text, "Let it down 1°", "Lift it 1°", pole.lean > least + 0.01, pole.lean < most - 0.01, Icon.FALL to Icon.RISE) { onLean((pole.lean.roundToInt() + it).toDouble().coerceIn(least, most)) }
@Composable internal fun LoopKeys(pole: Pole, most: Double, onLoop: (Double) -> Unit) = Stepper("${len(pole.loop)} m", "Loop down 1 m", "Loop up 1 m", pole.loop > 1, pole.loop < most) { onLoop((if (it > 0) floor(pole.loop + 1e-6) + 1 else kotlin.math.ceil(pole.loop - 1e-6) - 1).coerceIn(1.0, most)) }
