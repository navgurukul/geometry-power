package org.navgurukul.geometry.g24

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// One question at a time, each family in its own place. What is answered is then drawn there, right or not.

private fun toneOf(q: Quest) = when (q) { is SameLean -> Hue.hill; is NameIt -> Hue.court; is FindSide -> when (q.story) { Story.POLE -> Hue.hill; Story.BARE -> Hue.court; else -> Hue.level }; is FindCorner -> if (q.story == Story.BARE) Hue.court else Hue.hill; is LiftMore -> Hue.hill; is Steeper -> Hue.level; is TallThing -> Hue.grove }

/** Asks [q], reports the answer once, shows what it means, and calls [onDone]. */
@Composable
internal fun AskView(stage: Stage, q: Quest, onDone: () -> Unit) { val t = toneOf(q); var hints by remember(q) { mutableIntStateOf(0) }; var over by remember(q) { mutableStateOf(false) }; LaunchedEffect(q) { stage.asked() }
    val hint = if (over || hints == 0) "" else q.hints[hints - 1]; @Composable fun more() { if (!over && hints < q.hints.size) Tag("Hint", size = 15) { hints++ } }
    when (q) { is NameIt -> AskName(stage, q, t, hint, hints, { over = true }, { more() }, onDone); is Steeper -> AskSteeper(stage, q, t, hint, hints, { over = true }, { more() }, onDone); is FindCorner -> AskCorner(stage, q, t, hint, hints, { over = true }, { more() }, onDone); is Count -> AskCount(stage, q, t, hint, hints, { over = true }, { more() }, onDone) } }

// ------------------------------------------------------------------------------------------------ a number, worked out

@Composable
private fun AskCount(stage: Stage, q: Count, t: Tone, hint: String, hints: Int, onOver: () -> Unit, more: @Composable () -> Unit, onDone: () -> Unit) { val sounds = LocalSounds.current; var text by remember { mutableStateOf("") }; var said by remember { mutableStateOf<Double?>(null) }; val bare = remember(q) { if (q is FindSide && q.story == Story.BARE) Bare.of(stage, if (q.upper) 90.0 - q.a else q.a.toDouble()).let { b -> if (q.upper) Bare(listOf(b.pts[2], b.pts[1], b.pts[0]), q.a.toDouble()) else b } else null }; val ok = said?.let(q::right) == true; val clear = rememberEase(if (q.seen) 0.0 else 1.0, stage.still); val swing = rememberEase(0.0, stage.still)
    val x = said; Place(t, if (x == null) q.ask else if (ok) "Yes. " + q.why else q.means(x), if (x == null) hint.ifEmpty { q.under } else if (ok) "" else q.why, least = 190, pads = 74, pad = { if (x == null) { SumKeys(t, text, q.unit, q.leans, q.trigs, keep = q is TallThing && q.askD, onText = { text = it }, side = { more() }) { v -> said = v; onOver(); stage.answered(q, q.heard(v), q.right(v), hints, look = bare?.look, stage = q.deep, turned = bare?.let(::turnOf)); if (q.right(v)) sounds.good() else sounds.thud(); clear.go(0.0, 900); swing.go(1.0, 1100) } } else Go(t, "Go on", !swing.busy) { onDone() } }) { area -> Picture(stage, q, area, bare, x, clear.v.toFloat(), swing.v); if (!q.seen && x == null) Sketch(Hue.night) } }
/** Room to draw with a finger while the picture is hidden. It only helps to think: nothing is judged or told to anyone. */
@Composable
private fun BoxScope.Sketch(ink: Color, down: Float = 0.5f) { val path = remember { Path() }; val set = rememberGeo(); var n by remember { mutableIntStateOf(0) }
    Canvas(Modifier.fillMaxSize().testTag("sketch").semantics { contentDescription = "Room to draw the picture yourself with a finger" }.finger({ o -> path.moveTo(o.x, o.y); path.lineTo(o.x + 0.5f, o.y); n++; true }, { o, _ -> path.lineTo(o.x, o.y); n++ })) { if (n == 0) write(set, "Draw it here, if that helps", Offset(size.width / 2, size.height * down), ink.copy(alpha = 0.8f), 16) else drawPath(path, ink, style = Stroke(dp(3f), cap = StrokeCap.Round, join = StrokeJoin.Round)) }
    if (n > 0) Tag("Wipe", size = 15, modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)) { path.rewind(); n = 0 } }
/** How far the square corner's level side has been turned from level, 0 to 90. */
private fun turnOf(b: Bare): Double { val u = b.pts[1] - b.pts[0]; val a = abs(Math.toDegrees(atan2(u.y, u.x))) % 180; return if (a > 90) 180 - a else a }

/** The picture of a worked-out question, true to scale. [x] is what was answered; it is drawn in red where it is not the truth. */
@Composable
private fun Picture(stage: Stage, q: Count, area: Size, bare: Bare?, x: Double?, mist: Float, swing: Double) { val set = rememberGeo(); val path = remember { Path() }; val den = LocalDensity.current.density; val ok = x != null && q.right(x)
    if (q is TallThing) { val far = q.d * 1.1 + 3; Grove(stage, "ASK", area, if (q.askD) q.truth else q.d.toDouble(), q.truth.takeIf { !q.askD } ?: q.high, far, if (q.seen || x != null) "Someone sees the top of a ${q.thing} at ${q.a}°" else "Mist over a grove", told = if (q.askD) "${len(q.high)} m" else if (x == null) "?" else "${q.answer} m", dText = if (q.askD) (if (x == null) "?" else "${q.answer} m") else "${q.d} m", thing = q.thing, mist = mist, high = q.e, what = q) { f, s ->
            if (!q.askD || x != null) gauge(s, f.at(-(if (q.askD) q.truth else q.d.toDouble()), q.e) - Offset(dp(18f), 0f), f.at(-(if (q.askD) q.truth else q.d.toDouble()), 0.0) - Offset(dp(18f), 0f), "", Hue.up); if (!q.askD || x != null) { val b = f.at(-(if (q.askD) q.truth else q.d.toDouble()), q.e / 2) - Offset(dp(18f), 0f); if (b.x > dp(48f) && !(q.askD && !ok)) label(s, "${dec(q.e, 1)} m", b - Offset(dp(26f), 0f), Hue.up, Color.White, 13) }; if (x != null && !ok) { if (q.askD) { val room = (f.o.x - dp(14f)) / f.k; val e = f.at(-x.coerceAtMost(room.toDouble()), 0.0); drawLine(Hue.red, e, e - Offset(0f, dp(26f)), dp(4f), StrokeCap.Round); label(s, (if (x > room) "← " else "") + "${len(x)} m", e - Offset(0f, dp(38f)), Hue.red, Color.White, 14) } else { val y = f.at(0.0, x).y.coerceAtLeast(dp(12f)); dashed(Offset(f.o.x - dp(56f), y), Offset(size.width, y), Hue.red, 3f); label(s, "${len(x)} m", Offset(f.o.x - dp(70f), y), Hue.red, Color.White, 14) } } }; return }
    val says = if (!q.seen && x == null) "Cloud hides the picture" else when (q) { is SameLean -> "A pole with its thread at ${q.p} m and at ${len(q.p2)} m"; is LiftMore -> "A ${q.p} m pole at ${q.a}°, and a dashed line at ${2 * q.a}°"; is FindSide -> "A right triangle, drawn true. The marked corner is ${q.a}°"; else -> "" }
    val h = area.height; val w = area.width; val f = remember(q, area) { when (q) { is SameLean -> { val l = max(q.p.toDouble(), q.p2); val a = asinD(q.t.toDouble() / q.p); fieldFor(area, den, l * cosD(a), l * sinD(a)) }; is LiftMore -> fieldFor(area, den, q.p * cosD(q.a.toDouble()), q.p * sinD(2.0 * q.a)); is FindSide -> fieldFor(area, den, q.hyp * cosD(q.a.toDouble()), q.hyp * sinD(q.a.toDouble()), if (q.story == Story.POLE) 50f else 60f); else -> fieldFor(area, den, 10.0, 10.0) } }; val hills = remember(area) { Hills(area, f.o.y, den) }; val laid = remember(q, area) { bare?.let { Laid(it, area, 66 * den, 40 * den, 66 * den, 40 * den) } }
    Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = says; shows(Seen("ASK", f::at, q, x)) }) { when (q) {
        is SameLean -> { hills.draw(this); hills.grass(this); val a = asinD(q.t.toDouble() / q.p); val l = max(q.p.toDouble(), q.p2); val u = P.polar(1.0, a); val e1 = f.at(u * q.p.toDouble()); val e2 = f.at(u * q.p2); if (q.share) step(path, f, a, (q.p2 - 1).toInt().coerceAtLeast(0), lit = true); cane(f.o, f.at(u * l), l); thread(e1, (q.t * f.k)); loop(e1, u.let { Offset(it.x.toFloat(), -it.y.toFloat()) }); label(set, "${q.t} m", Offset(e1.x + dp(24f), e1.y + q.t * f.k * 0.55f), Hue.up, Color.White); label(set, "${q.p} m", e1 + Offset(-dp(22f), -dp(24f)), Hue.slope, Color.White)
            val truth = q.p2 * q.t / q.p; loop(e2, Offset(u.x.toFloat(), -u.y.toFloat())); label(set, "${len(q.p2)} m", e2 + Offset(-dp(22f), -dp(24f)), Hue.slope, Color.White); val foot = f.at(q.p2 * u.x, 0.0); if (x == null || q.share) { thread(e2, (truth * f.k).toFloat(), stone = x != null, dash = x == null); label(set, if (q.share) "${len(truth)} m" else "?", Offset(e2.x + dp(22f), (e2.y + foot.y) / 2), Hue.up, Color.White) } else hung(set, path, e2, foot, x, truth, f.k) }
        is LiftMore -> { hills.draw(this); hills.grass(this); val a = q.a + q.a * swing; val r = q.p * f.k; drawArc(Color(0xAA14202B), 0f, -(2f * q.a + 8), false, f.o - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(dp(2f), pathEffect = dashes(3f, 6f))); val e2 = f.at(P.polar(q.p.toDouble(), 2.0 * q.a)); dashed(f.o, e2, Hue.caneDark, 2.4f); val e = f.at(P.polar(q.p.toDouble(), a)); cane(f.o, e, q.p.toDouble(), body = if (q.seen) Hue.cane else Color(0xFFF2B632)); thread(e, (q.p * sinD(a) * f.k).toFloat()); lean(f.o, a, 34f, Hue.night)
            if (x == null) { label(set, "${len(q.before)} m", Offset(e.x + dp(26f), (e.y + f.o.y) / 2), Hue.up, Color.White); dashed(e2, Offset(e2.x, f.o.y), Hue.up); label(set, "?", Offset(e2.x, e2.y - dp(20f)), Hue.up, Color.White, 18); label(set, "${2 * q.a}°", e2 + Offset(dp(32f), -dp(4f)), size = 14) } else { label(set, "${q.answer} m", Offset(e.x + dp(26f), (e.y + f.o.y) / 2), Hue.up, Color.White); if (!ok) { val y = f.at(0.0, x).y.coerceAtLeast(dp(14f)); dashed(Offset(dp(8f), y), Offset(size.width - dp(8f), y), Hue.red, 3f); label(set, "${len(x)} m", Offset(size.width - dp(38f), y), Hue.red, Color.White, 14) } }; label(set, "${a.roundToInt()}°", leanSpot(f.o, a), size = 15) }
        is FindSide -> if (laid != null) { tiles(); bare(path, laid, Color(0x33FFF5E9), Color(0xFFFFF5E9), if (x != null) setOf(q.job.have, q.job.want) else emptySet(), true); corner(path, laid.pts[0], laid.pts[1], laid.pts[2], 32f, Color(0xFFFFE08A)); label(set, "${q.a}°", inside(laid.pts[0], laid.pts[1], laid.pts[2], 52f), size = 15); beside(set, laid, q.job.have, "${q.s} cm", Color(0xFF3A1206)); beside(set, laid, q.job.want, if (x == null) "?" else "${q.answer} cm", if (x == null) Hue.red else Color(0xFF3A1206), size = if (x == null) 19 else 16)
                if (x != null && !ok) { val (p0, p1) = laid.ends(q.job.want); val real = (p1 - p0).getDistance(); val e = p0 + (p1 - p0) * (x / q.truth).coerceIn(0.05, 1.6).toFloat(); val n = laid.out(q.job.want) * -dp(9f); if (real > 0) { drawLine(Hue.red, p0 + n, e + n, dp(4f), StrokeCap.Round); label(set, "${len(x)} cm", e + n * 2.6f, Hue.red, Color.White, 14) } } }
            else { val top = f.at(q.hyp * cosD(q.a.toDouble()), q.hyp * sinD(q.a.toDouble())); val foot = Offset(top.x, f.o.y); when (q.story) { Story.POLE -> { hills.draw(this); hills.grass(this) }; Story.LADDER -> wall(foot.x, f.o.y); else -> floor(f.o.y) }
                drawLine(Hue.of(Role.ADJ, q.story != Story.POLE), f.o, foot, dp(4f), StrokeCap.Round); if (q.story != Story.POLE) drawLine(Hue.upLit, foot, top, dp(4f), StrokeCap.Round); when (q.story) { Story.POLE -> { cane(f.o, top, q.hyp); if (x == null || q.job.want != Role.OPP) thread(top, foot.y - top.y); loop(top, top - f.o) }; Story.LADDER -> rungs(f.o, top); else -> stairs(path, f.o, top, q.a.toDouble()) }
                lean(f.o, q.a.toDouble(), 32f, if (q.story == Story.POLE) Hue.night else Hue.level.key); label(set, "${q.a}°", leanSpot(f.o, q.a.toDouble()), if (q.story == Story.POLE) Hue.night else Color(0xFF3D474D), size = 15)
                fun word(r: Role) = if (r == q.job.have) "${q.s} m" else if (r != q.job.want) "" else if (x == null) "?" else "${q.answer} m"
val u = (top - f.o) / (top - f.o).getDistance(); val n = Offset(u.y, -u.x); for ((r, o) in listOf(Role.HYP to f.o + (top - f.o) * (if (x != null && !ok && q.job.want == Role.HYP && x < q.truth * 0.9) 0.78f else 0.5f) + n * dp(27f), Role.OPP to Offset(foot.x + dp(30f), (top.y + foot.y) / 2), Role.ADJ to Offset((f.o.x + foot.x) / 2, foot.y + dp(20f)))) if (word(r).isNotEmpty()) label(set, word(r), o, if (r == q.job.want && x == null) Hue.red else Hue.of(r, false), Color.White, if (word(r) == "?") 19 else 16)
                if (x != null && q.story == Story.POLE && q.job.want == Role.OPP) hung(set, path, top, foot, x, q.truth, f.k, false) else if (x != null && !ok) { val k = (x / q.truth).coerceIn(0.05, 1.5).toFloat(); val (p0, p1) = when (q.job.want) { Role.HYP -> f.o to top; Role.ADJ -> f.o to foot; Role.OPP -> foot to top }; val off = when (q.job.want) { Role.HYP -> n * dp(11f); Role.ADJ -> Offset(0f, -dp(9f)); Role.OPP -> Offset(-dp(11f), 0f) }; val e = p0 + (p1 - p0) * k + off; drawLine(Hue.red, p0 + off, e, dp(4f), StrokeCap.Round); label(set, "${len(x)} m", if (q.job.want == Role.HYP) e + off * 0.6f + u * dp(26f) else e + off * 1.9f, Hue.red, Color.White, 14) } }
        else -> {} }
        cover(mist, f.o.y) } }
/** A thread of [x] metres let down from [top], where [truth] metres would just touch. */
private fun DrawScope.hung(set: GeoSetter, path: Path, top: Offset, foot: Offset, x: Double, truth: Double, k: Float, words: Boolean = true) { val ok = abs(x - truth) < 0.03 * truth + 0.01; val e = thread(top, (min(x, truth) * k).toFloat().let { if (ok) foot.y - top.y else it }, stone = x <= truth || ok, color = if (ok) Hue.up else Hue.red); if (!ok && x > truth) { heap(path, foot, min(x - truth, 9.0), Hue.red); stone(foot + Offset(dp(15f), dp(2f))) }; if (!ok) { dashed(e, foot, Hue.up); label(set, "${len(x)} m", Offset(top.x - dp(44f), top.y + (e.y - top.y) * 0.5f), Hue.red, Color.White, 14) }; if (words) label(set, "${len(truth)} m", Offset(top.x + dp(24f), (top.y + foot.y) / 2), Hue.up, Color.White) }
/** Metres on the screen for something [wide] by [high], standing in the middle. */
private fun fieldFor(area: Size, den: Float, wide: Double, high: Double, side: Float = 54f): Field { val k = min((area.width - 2 * side * den) / wide, (area.height - 84 * den) / high).toFloat(); return Field(Offset((area.width - wide.toFloat() * k) / 2, area.height - 40 * den - rise(area.height, high.toFloat() * k + 84 * den)), k) }
internal fun DrawScope.floor(y: Float) { drawRect(Color(0xFF353D42), Offset(0f, y), Size(size.width, size.height - y + 1)); drawLine(Color(0xFF6D777E), Offset(0f, y), Offset(size.width, y), dp(2.4f)) }
internal fun DrawScope.wall(x: Float, y: Float) { drawRect(Color(0xFF5B4A44), Offset(x, 0f), Size(size.width - x, y)); var r = 0; while (r * dp(18f) < y) { val yy = y - r * dp(18f); drawLine(Color(0x44000000), Offset(x, yy), Offset(size.width, yy), dp(1.3f)); var xx = x + (if (r % 2 == 0) dp(16f) else dp(32f)); while (xx < size.width) { drawLine(Color(0x44000000), Offset(xx, yy), Offset(xx, max(0f, yy - dp(18f))), dp(1.3f)); xx += dp(34f) }; r++ }; floor(y) }
internal fun DrawScope.rungs(a: Offset, b: Offset) { val u = b - a; val n = Offset(-u.y, u.x) / u.getDistance() * dp(6f); val c = (u.getDistance() / dp(17f)).toInt().coerceAtLeast(3); for (i in 1 until c) { val o = a + u * (i / c.toFloat()); drawLine(Color(0xFFE8BC62), o - n, o + n, dp(3f)) }; for (s in listOf(-1f, 1f)) drawLine(Color(0xFFD9A441), a + n * s, b + n * s, dp(4f), StrokeCap.Round) }
/** Moving stairs from [a] up to [b], with a hand rail and someone riding. */
private fun DrawScope.stairs(path: Path, a: Offset, b: Offset, deg: Double) { val n = ((b.x - a.x) / dp(15f)).toInt().coerceAtLeast(4); path.rewind(); path.moveTo(a.x, a.y); for (i in 0 until n) { val x = a.x + (b.x - a.x) * i / n; val y = a.y + (b.y - a.y) * (i + 1) / n; path.lineTo(x, y); path.lineTo(a.x + (b.x - a.x) * (i + 1) / n, y) }; path.lineTo(b.x, a.y); path.close(); drawPath(path, Color(0xFF56626A)); drawLine(Hue.slopeLit, a, b, dp(3.4f), StrokeCap.Round); val up = Offset(0f, -dp(25f)); drawLine(Color(0xFF9AA7AF), a + up, b + up, dp(4f), StrokeCap.Round); person(path, a + (b - a) * 0.72f, dp(34f), 1f, Color(0xFF4E7BD0), shield = false, up = deg) }

// ------------------------------------------------------------------------------------------------ the size of a corner

/** A quarter fan with a needle; sin, cos and tan stand beside it and roll as it turns. */
@Composable
internal fun Dial(a: Double, says: String, onA: (Double) -> Unit) { val buzz = rememberBuzz(); val set = rememberGeo(); val den = LocalDensity.current.density
    Row(Modifier.widthIn(max = 440.dp).fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Canvas(Modifier.weight(1.25f).height(132.dp).background(Color(0xFFF7E7BE), RoundedCornerShape(10.dp)).testTag("dial").semantics { contentDescription = says; shows(Seen("DIAL", { p -> val o = Offset(18 * den, 116 * den); o + Offset((p.x * 88 * den).toFloat(), -(p.y * 88 * den).toFloat()) }, a)) }.finger({ o -> val v = angleOf(P((o.x - 18 * den).toDouble(), (116 * den - o.y).toDouble())).roundToInt().toDouble().coerceIn(1.0, 89.0); onA(v); true }, { o, _ -> val v = angleOf(P((o.x - 18 * den).toDouble(), (116 * den - o.y).toDouble())).roundToInt().toDouble().coerceIn(1.0, 89.0); if (v != a) { if (v.toInt() % 5 == 0) buzz(); onA(v) } })) { val o = Offset(dp(18f), dp(116f)); val r = dp(96f); drawArc(Color(0x33B4452C), 0f, -90f, true, o - Offset(r, r), Size(2 * r, 2 * r)); for (i in 0..18) { val u = turned(Offset(1f, 0f), -i * 5.0); drawLine(Hue.caneDark, o + u * (r - dp(if (i % 2 == 0) 10f else 6f)), o + u * r, dp(if (i % 6 == 0) 2.6f else 1.4f)) }; for (i in listOf(30, 60)) write(set, "$i", o + turned(Offset(r - dp(20f), 0f), -i.toDouble()), Hue.caneDark, 13); val u = turned(Offset(1f, 0f), -a); drawLine(Hue.caneDark, o, o + Offset(r, 0f), dp(2.6f)); lean(o, a, 30f, Hue.red); drawLine(Hue.red, o, o + u * r, dp(4f), StrokeCap.Round); drawCircle(Hue.caneDark, dp(6f), o); grab(o + u * (r * 0.92f), Offset(-u.y, u.x)); write(set, "${a.roundToInt()}°", Offset(size.width - dp(28f), dp(18f)), Hue.night, 20) }
        Column(Modifier.weight(1f), Arrangement.spacedBy(5.dp)) { for (g in Trig.entries) Row(Modifier.fillMaxWidth().background(Hue.night, RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 6.dp).semantics(mergeDescendants = true) {}, Arrangement.SpaceBetween, Alignment.CenterVertically) { Geo(g.short, style = sans(16.sp, Color(0xFFD5DEE4), FontWeight.SemiBold)); Geo(if (g.of(a) >= 10) dec(g.of(a), 1) else share(g.of(a)), style = display(19.sp, Color(0xFFFFF7E2), FontWeight.Bold)) } } } }

@Composable
private fun AskCorner(stage: Stage, q: FindCorner, t: Tone, hint: String, hints: Int, onOver: () -> Unit, more: @Composable () -> Unit, onDone: () -> Unit) { val sounds = LocalSounds.current; var a by remember { mutableDoubleStateOf(10.0) }; var moved by remember { mutableStateOf(false) }; var said by remember { mutableStateOf<Double?>(null) }; val bare = remember(q) { if (q.story == Story.BARE) Bare.of(stage, if (q.upper) 90 - q.truth else q.truth).let { b -> if (q.upper) Bare(listOf(b.pts[2], b.pts[1], b.pts[0]), q.truth) else b } else null }; val x = said; val ok = x != null && q.right(x); val clear = rememberEase(1.0, stage.still)
    Place(t, if (x == null) q.ask else if (ok) "Yes. " + q.why else q.means(x), if (x == null) hint else if (ok) "" else q.why, least = 200, pads = 74, pad = { if (x == null) { Dial(a, "A dial from 0 to 90 degrees, now at ${a.roundToInt()}") { a = it; moved = true }; Line { more(); Key("Dial back 1°", Icon.FALL, a > 1) { a--; moved = true }; Key("Dial on 1°", Icon.RISE, a < 89) { a++; moved = true }; Go(t, "Check", moved) { said = a; onOver(); stage.answered(q, q.heard(a), q.right(a), hints, look = bare?.look, stage = q.deep, turned = bare?.let(::turnOf)); if (q.right(a)) sounds.good() else sounds.thud(); clear.go(0.0, 900) } } } else Go(t, "Go on", !clear.busy) { onDone() } }) { area -> val set = rememberGeo(); val path = remember { Path() }; val den = LocalDensity.current.density
        fun words(r: Role) = when (r) { q.trig.top -> "${q.top} ${if (bare == null) "m" else "cm"}"; q.trig.low -> "${q.low} ${if (bare == null) "m" else "cm"}"; else -> "" }
        if (bare != null) { val l = remember(area) { Laid(bare, area, 66 * den, 38 * den, 66 * den, 38 * den) }; Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A right triangle, drawn true, with two sides measured and one corner marked"; shows(Seen("ASK", { l.pts[0] }, q, x)) }) { tiles(); bare(path, l, Color(0x33FFF5E9), Color(0xFFFFF5E9), if (x != null) setOf(q.trig.top, q.trig.low) else emptySet(), true); corner(path, l.pts[0], l.pts[1], l.pts[2], 32f, Color(0xFFFFE08A)); fun sides() { for (r in Role.entries) if (words(r).isNotEmpty()) beside(set, l, r, words(r), Color(0xFF3A1206)) }; fun size() = label(set, if (x == null) "?" else "${q.answer}°", inside(l.pts[0], l.pts[1], l.pts[2], 52f), if (x == null) Hue.red else Hue.night, Color.White, if (x == null) 18 else 15)
                if (x != null && !ok) { val u = (l.pts[1] - l.pts[0]); val v = l.pts[2] - l.pts[0]; val s = if (u.x * v.y - u.y * v.x > 0) 1 else -1; val e = l.pts[0] + turned(u / u.getDistance() * (v.getDistance() * 0.9f), s * x); dashed(l.pts[0], e, Hue.red, 3.4f); sides(); label(set, "${x.roundToInt()}°", e, Hue.red, Color.White, 14) } else sides(); size() } }
        else { val f = remember(area) { fieldFor(area, den, q.hyp * cosD(q.truth), q.hyp * sinD(q.truth)) }; val hills = remember(area) { Hills(area, f.o.y, den) }; Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = if (x == null) "Cloud hides the pole" else "The pole, drawn true"; shows(Seen("ASK", f::at, q, x)) }) { hills.draw(this); hills.grass(this); val top = f.at(q.hyp * cosD(q.truth), q.hyp * sinD(q.truth)); if (x != null) { drawLine(Hue.along, f.o, Offset(top.x, f.o.y), dp(4f), StrokeCap.Round); cane(f.o, top, q.hyp); thread(top, f.o.y - top.y); loop(top, top - f.o); lean(f.o, q.truth, 32f, Hue.night); label(set, "${q.answer}°", leanSpot(f.o, q.truth), size = 15); if (!ok) { val e = f.at(P.polar(q.hyp, x)); dashed(f.o, e, Hue.red, 3.4f); label(set, "${x.roundToInt()}°", e, Hue.red, Color.White, 14) } }; cover(clear.v.toFloat(), f.o.y)
                for ((i, r) in listOf(q.trig.top, q.trig.low).withIndex()) label(set, when (r) { Role.HYP -> "pole ${words(r)}"; Role.OPP -> "thread ${words(r)}"; else -> if (x == null) "stone ${words(r)} from the foot" else words(r) }, if (x == null) Offset(size.width / 2, size.height * (0.36f + 0.20f * i)) else when (r) { Role.HYP -> (f.o + top) / 2f + turned(Offset(0f, -dp(54f)), -q.truth); Role.OPP -> Offset(top.x + dp(12f), (top.y + f.o.y) / 2); else -> Offset((f.o.x + top.x) / 2, f.o.y + dp(20f)) }, Hue.of(r, false), Color.White, if (x == null) 17 else 15) }; if (x == null) Sketch(Hue.night, 0.16f) } } }

// ------------------------------------------------------------------------------------------------ names

@Composable
private fun AskName(stage: Stage, q: NameIt, t: Tone, hint: String, hints: Int, onOver: () -> Unit, more: @Composable () -> Unit, onDone: () -> Unit) { val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val path = remember { Path() }; val den = LocalDensity.current.density; val b = remember(q) { Bare.of(stage, if (q.upper) 90.0 - q.a else q.a.toDouble()).let { b -> if (q.upper) Bare(listOf(b.pts[2], b.pts[1], b.pts[0]), q.a.toDouble()) else b } }; val picks = remember { mutableStateListOf<Role>() }; var said by remember { mutableStateOf<String?>(null) }; val x = said; val ok = x == q.answer
    fun say(given: String, guess: Double) { said = given; onOver(); stage.answered(q, given, given == q.answer, hints, guess, look = b.look, stage = q.deep, turned = turnOf(b)); if (given == q.answer) sounds.good() else sounds.thud() }
    fun tap(r: Role) { if (r in picks) picks.remove(r) else { if (picks.size == 2) picks.removeAt(1); picks += r }; buzz() }
    val made = if (picks.size == 2) Trig.named(picks[0], picks[1]) else null
    Place(t, if (x == null) q.ask else if (ok) "Yes. " + q.why else if (q.reverse) "${q.letters[picks[0]]} ÷ ${q.letters[picks[1]]} is ${made?.let { "'${it.word}'" } ?: "upside down: none of the three"} from this corner." else "From this corner, $x is ${q.letters[Trig.valueOf(x.uppercase()).top]} ÷ ${q.letters[Trig.valueOf(x.uppercase()).low]}.", if (x == null) hint else if (ok) "" else q.why, pads = 74, pad = { if (x != null) Go(t, "Go on") { onDone() } else if (q.reverse) Line { more(); Plate("${q.letters[picks.getOrNull(0)] ?: "?"} ÷ ${q.letters[picks.getOrNull(1)] ?: "?"}"); Go(t, "This one", picks.size == 2) { say(NameIt.pair(picks[0], picks[1]), 0.17) } } else Line { for (g in Trig.entries) Tag(g.short, size = 20) { say(g.short, 0.33) }; more() } }) { area -> val l = remember(area) { Laid(b, area, 48 * den, 36 * den, 48 * den, 36 * den) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A triangle with a square corner and one marked corner. Across from the marked corner is side ${q.letters[Role.OPP]}, across from the square corner side ${q.letters[Role.HYP]}, and side ${q.letters[Role.ADJ]} joins them"; shows(Seen("ASK", { l.pts[0] }, q, l)) }.fingerFor(x == null, { x == null && q.reverse }, { _, _ -> }, { o, tapped -> if (tapped) l.side(o, 40 * den)?.let { tap(it) } })) {
            tiles(); for (r in picks) { val (p0, p1) = l.ends(r); drawLine(Color(0x88FFE08A), p0, p1, dp(20f), StrokeCap.Round) }; bare(path, l, Color(0x33FFF5E9), Color(0xFFFFF5E9), if (x != null) Role.entries.toSet() else emptySet(), true, 4.6f); corner(path, l.pts[0], l.pts[1], l.pts[2], 36f, Color(0xFFFFE08A)); hat(l.pts[0], l.middle, 0f, 14f)
            for (r in Role.entries) { val i = picks.indexOf(r); if (x != null) alongside(set, l, r, "${q.letters[r]}: ${r.word}", Hue.of(r, false)) else beside(set, l, r, "${q.letters[r]}", if (i >= 0) Hue.night else Color(0xFF3A1206), size = 20) } }
        if (x == null && q.reverse) for (r in Role.entries) QuietSpot("Side ${q.letters[r]}", l.mid(r)) { tap(r) } } }

// ------------------------------------------------------------------------------------------------ which is steeper

@Composable
private fun AskSteeper(stage: Stage, q: Steeper, t: Tone, hint: String, hints: Int, onOver: () -> Unit, more: @Composable () -> Unit, onDone: () -> Unit) { val sounds = LocalSounds.current; val set = rememberGeo(); val path = remember { Path() }; val den = LocalDensity.current.density; var said by remember { mutableStateOf<String?>(null) }; val x = said; val ok = x == q.answer; val slopes = listOf(q.one, q.two); val apart = slopes.maxOf { max(it.up, it.along) } > 4 * slopes.minOf { max(it.up, it.along) }; fun name(i: Int) = slopes[i].name.let { if (it.length > 1) "the $it" else it }
fun head(i: Int) = if (slopes[i].name.length > 1) "${"AB"[i]}: ${slopes[i].name}" else "${"AB"[i]}"
    fun say(v: String) { said = v; onOver(); stage.answered(q, v, v == q.answer, hints, 0.33, stage = q.deep); if (v == q.answer) sounds.good() else sounds.thud() }
    Place(t, if (x == null) q.ask else if (ok) "Yes. " + q.why else if (x == "same") "After the same step along, one of them is higher." else if (q.equal) "Look at the same step along: both climb the 'same'." else "For the 'same' step along, $x climbs less.", if (x == null) hint.ifEmpty { if (!q.seen) "" else "Tap one of them." } else if (ok) "" else q.why, pads = 74, pad = { if (x == null) Line { if (!q.seen) for (i in 0..1) Tag("AB"[i].toString(), size = 20) { say("AB"[i].toString()) }; Tag("The same") { say("same") }; more() } else Go(t, "Go on") { onDone() } }) { area ->
        val row = area.height / 2; val edge = (if (apart) 84 else 70) * den; val ms = if (apart) slopes.map { min((area.width - 92 * den) / it.along, (row - edge) / it.up) } else List(2) { min((area.width - 92 * den) / slopes.maxOf { it.along }, (row - edge) / slopes.maxOf { it.up }) }
        // Each figure stands in the middle of its half, with its name right above it.
        fun foot(i: Int) = Offset(20 * den, row * (i + 1) - 31 * den - (row - 70 * den - slopes[i].up * ms[i]) / 2)
val drawn = q.seen || x != null; val same = slopes.minOf { it.along }.toDouble()
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = slopes.indices.joinToString(". ") { "${head(it)}: ${slopes[it].up} ${q.unit} up in ${slopes[it].along} ${q.unit} along" }; shows(Seen("ASK", { p -> foot(p.x.toInt()) }, q, x)) }.fingerFor(x == null, { x == null && q.seen }, { _, _ -> }, { o, tapped -> if (tapped) say(if (o.y < row) "A" else "B") })) {
            drawLine(Color(0xFF3D474D), Offset(dp(12f), row), Offset(size.width - dp(12f), row), dp(1.4f)); for ((i, s) in slopes.withIndex()) { val m = ms[i]; val a = foot(i); val b = a + Offset(s.along * m, 0f); val c = b - Offset(0f, s.up * m); if (drawn) { path.rewind(); path.moveTo(a.x, a.y); path.lineTo(b.x, b.y); path.lineTo(c.x, c.y); path.close(); drawPath(path, if (x == "AB"[i].toString()) Color(0x88CDF24E) else Color(0x55CDF24E)); drawLine(Hue.level.key, a, c, dp(4.4f), StrokeCap.Round); drawLine(Hue.alongLit, a, b, dp(3f), StrokeCap.Round); drawLine(Hue.upLit, b, c, dp(3f), StrokeCap.Round); label(set, "${s.up} ${q.unit}", Offset(b.x + dp(32f), (b.y + c.y) / 2), Hue.up, Color.White, 15); label(set, "${s.along} ${q.unit}", Offset((a.x + b.x) / 2, a.y + dp(15f)), Hue.along, Color.White, 15)
                    if (x != null && !apart) { val e = a + Offset((same * m).toFloat(), 0f); val y = (s.up * same / s.along * m).toFloat(); drawLine(Hue.red, e, e - Offset(0f, y), dp(4f), StrokeCap.Round); if (same < s.along) label(set, "${len(s.up * same / s.along)}", e - Offset(0f, y + dp(16f)), Hue.red, Color.White, 14) } }
                else label(set, "${s.up} ${q.unit} up in ${s.along} ${q.unit} along", Offset(size.width / 2, row * (i + 0.5f) + dp(6f)), Color(0xFF3D474D), size = 19); label(set, head(i), Offset(dp(14f) + dp(head(i).length * 4.5f), if (drawn) c.y - dp(22f) else row * i + dp(24f)), Hue.level.key, Hue.level.keyInk, 17) }
            if (drawn && apart) label(set, "Each drawn to its own size", Offset(size.width, row), Color(0xFF3D474D), size = 14) }
        if (!drawn) Sketch(Color(0xFFCDF24E), 0.9f)
        if (x == null && q.seen) for (i in 0..1) QuietSpot("Slope ${"AB"[i]}", foot(i) + Offset(slopes[i].along * ms[i] / 2, -slopes[i].up * ms[i] / 2)) { say("AB"[i].toString()) } } }
