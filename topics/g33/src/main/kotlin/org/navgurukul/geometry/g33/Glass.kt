package org.navgurukul.geometry.g33

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Blade
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberTilt
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** A level cut glows green, an upright one pink. */
internal val GLOW = Color(0xFF6CF3E2); internal val EMBER = Color(0xFFFF8BD0)
private fun tint(lean: Double) = lerp(GLOW, EMBER, (lean / 90).toFloat())
/** Level cuts one above the other: deep blue low down, bright green at the top. */
internal fun height(up: Float) = lerp(Color(0xFF3F8CFF), GLOW, up)

/** Something unseen and a pane of glass that goes through it. Only the cut shows. [heading] is the way the glass leans. */
@Stable
internal class Dark(val body: Body, val heading: Double, start: Double = 0.0) { val model = Model(body.solid); val mid = body.solid.middle
    /** 0 is flat like a table top, 90 stands up. */ var lean by mutableDoubleStateOf(0.0)
    /** How far the glass has been pushed from the middle, along its own way. */ var push by mutableDoubleStateOf(start * body.high / 2)
    val n: V3 get() { val l = lean * PI / 180; val h = heading * PI / 180; return V3(sin(l) * cos(h), sin(l) * sin(h), cos(l)) }
    /** The furthest it need go. */ val reach get() = body.solid.corners.maxOf { abs((it - mid) dot n) }
    val blade get() = Blade(mid + n * push, n)
    val cut get() = Cut(body, blade)
    /** Slices left standing, a step apart. */ val pile = mutableStateListOf<List<V3>>(); private val had = HashSet<Int>()
    fun shove(by: Double) = to(push + by)
    fun to(v: Double) { val a = push; push = v.coerceIn(-reach * 1.08, reach * 1.08); if (lean < 0.5) { val step = body.high / STEPS; for (k in 0..STEPS) { val z = (k + 0.5) * step - body.high / 2; if ((a - z) * (push - z) <= 0 && k < STEPS && had.add(k)) { val b = Blade(mid + V3.Z * z, V3.Z); pile += Cut(body, b).face.map(b::lift) } } } }
    companion object { const val STEPS = 9 } }

/** A line of light: a wide faint one, a narrow bright one. */
private fun DrawScope.neon(p: Path, c: Color, px: Float, a: Float = 1f) { drawPath(p, c.copy(alpha = 0.10f * a), style = Stroke(16 * px, join = StrokeJoin.Round)); drawPath(p, c.copy(alpha = 0.22f * a), style = Stroke(8 * px, join = StrokeJoin.Round)); drawPath(p, lerp(c, Color.White, 0.35f).copy(alpha = a), style = Stroke(3 * px, join = StrokeJoin.Round)) }
/** A glowing slice in a pane. */
internal fun DrawScope.slice(ps: List<P>, r: Rect, reach: Double, path: Path, px: Float, c: Color = GLOW) { val k = min(r.width, r.height) * 0.44f / reach.toFloat(); val plot = Plot(Rect(r.center, 100f), Span(P(-100.0 / k, -100.0 / k), P(100.0 / k, 100.0 / k))); path.shape(ps.map(plot::at)); drawPath(path, c.copy(alpha = 0.13f)); neon(path, c, px) }
/** The glass itself. */
internal fun DrawScope.pane(r: Rect, px: Float) { val c = CornerRadius(26 * px); drawRoundRect(Color(0x142FE6D8), r.topLeft, r.size, c); drawRoundRect(Color(0x55BFFCF4), r.topLeft, r.size, c, style = Stroke(1.6f * px)); drawLine(Color(0x18FFFFFF), Offset(r.left + r.width * 0.10f, r.bottom - 18 * px), Offset(r.left + r.width * 0.34f, r.top + 18 * px), 22 * px, StrokeCap.Round); drawLine(Color(0x10FFFFFF), Offset(r.left + r.width * 0.24f, r.bottom - 18 * px), Offset(r.left + r.width * 0.46f, r.top + 18 * px), 8 * px, StrokeCap.Round) }
/** From the side: the floor, a cloud where the thing stands, and the glass on edge. */
private fun DrawScope.fromSide(r: Rect, glasses: List<Triple<Double, Double, Color>>, reach: Double, high: Double, px: Float) { val k = r.height * 0.30f / reach.toFloat(); val c = r.center; val floor = c.y + (high / 2 * k).toFloat(); drawLine(Color(0x66BFFCF4), Offset(r.left + 10 * px, floor), Offset(r.right - 10 * px, floor), 1.6f * px)
    for (i in 0..6) for (j in 0..6) { val x = (i - 3) * 9 * px; val y = (j - 3) * high * k / 7; if (abs(i - 3) + abs(j - 3) < 6) drawCircle(Color(0x40BFFCF4), 1.6f * px, c + Offset(x, y.toFloat())) }
    for ((lean, push, ink) in glasses) { val l = lean * PI / 180; val at = c + Offset((push * sin(l) * k).toFloat(), (-push * cos(l) * k).toFloat()); val d = Offset(cos(l).toFloat(), sin(l).toFloat()) * (r.height * 0.36f); drawLine(ink.copy(alpha = 0.25f), at - d, at + d, 9 * px, StrokeCap.Round); drawLine(ink, at - d, at + d, 3 * px, StrokeCap.Round) } }
/** The slices left behind, one above the other. */
private fun DrawScope.standing(d: Dark, r: Rect, path: Path, px: Float) { val v = sight(24.0, 20.0, d.mid, r.center, min(r.width, r.height) * 0.44f / d.body.solid.reach.toFloat()); for ((i, s) in d.pile.withIndex()) { path.run3(v, s, closed = true); val c = height(((s[0].z) / d.body.high).toFloat().coerceIn(0f, 1f)); drawPath(path, c.copy(alpha = 0.10f)); drawPath(path, c.copy(alpha = 0.28f), style = Stroke(6 * px)); drawPath(path, lerp(c, Color.White, 0.3f), style = Stroke(2.2f * px, join = StrokeJoin.Round)) } }
/** The thing in the light, with each cut that was made through it in its own colour. */
private fun DrawScope.shown(d: Dark, r: Rect, path: Path, px: Float, light: Float, cuts: List<Pair<Cut, Color>>) { val v = sight(24.0, 20.0, d.mid, r.center, min(r.width, r.height) * 0.42f / d.body.solid.reach.toFloat()); body(v, d.model, ink = Color(0xFFE9FBFF).copy(alpha = light), see = 0.75f * light, hidden = true) { Color(0xFF2AA9B8) }; for ((c, ink) in cuts) if (!c.empty) { path.run3(v, c.face.map(c.blade::lift), closed = true); drawPath(path, ink.copy(alpha = 0.25f * light)); neon(path, ink, px, light) } }

/** The six solids, small. A tap marks one; [out] are crossed off. */
@Composable internal fun Solids(light: Light, on: Set<Form3> = emptySet(), out: Set<Form3> = emptySet(), face: Color = Color(0xFF2AA9B8), onTap: (Form3) -> Unit) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { for (b in Body.SIX) { val picked = b.form in on; val gone = b.form in out; val m = remember { Model(b.solid) }
    Press({ onTap(b.form) }, Modifier.weight(1f).height(60.dp).semantics { contentDescription = b.form.a.cap() + if (picked) ", marked" else if (gone) ", crossed off" else "" }, color = if (picked) lerp(light.go, Color.White, 0.15f) else light.quiet, shape = RoundedCornerShape(16.dp), border = if (picked) Color.White else null, borderWidth = 2.5.dp) {
        Canvas(Modifier.fillMaxSize()) { val px = 1.dp.toPx(); tiny(b, m, Rect(Offset(0f, 0f), size).deflate(6 * px), if (gone) face.copy(alpha = 0.35f) else face, if (picked) light.goInk else light.quietInk.copy(alpha = if (gone) 0.4f else 1f)); if (gone) for (s in listOf(0f, 1f)) drawLine(Color(0xFFFF5D7A), Offset(10 * px + s * (size.width - 20 * px), 12 * px), Offset(size.width - 10 * px - s * (size.width - 20 * px), size.height - 12 * px), 3.4f * px, StrokeCap.Round) } } } }

/** How level slices change on the way up, in words. */
private fun climb(f: Form3) = when (f) { Form3.BALL -> "grow, then shrink"; Form3.CONE, Form3.TENT -> "shrink to a point"; else -> "stay the same size" }
private fun many(s: Sort) = if (s == Sort.CIRCLE) "circles" else if (s == Sort.TRIANGLE) "triangles" else "squares"
/** Why it is [truth] and not [said]. */
internal fun whyThis(truth: Form3, said: Form3): String { val a = Make.level(truth); val b = Make.level(said); return if (truth == said) "Yes, ${truth.a}. On the way up its ${many(a)} '${climb(truth)}'." else if (a != b) "It is ${truth.a}. Level cuts of ${said.a} are ${many(b)}, not '${many(a)}'." else "It is ${truth.a}: its ${many(a)} '${climb(truth)}'. ${said.a.cap()}'s ${climb(said)}." }
/** Why an upright cut through the middle of [f] is never [s]. */
internal fun notUpright(f: Form3, s: Sort) = if (f == Form3.CUBE && s == Sort.LONG) "Cut upright, a cube is never 'taller' than it is wide." else "Cut upright, ${f.a} never gives ${s.a} there."

@Composable internal fun GlassWay(stage: Stage) = when (stage.depth) { 1 -> Through(stage); 2 -> TwoLooks(stage); else -> OnlyOne(stage) }

/** Where things are in the dark room. */
private class Room3(s: Size, px: Float) { val glass = Rect(14 * px, 4 * px, s.width - 14 * px, s.height * 0.60f); private val low = s.height * 0.62f; val pile = Rect(14 * px, low, s.width * 0.54f, s.height - 2 * px); val side = Rect(s.width * 0.57f, low, s.width - 14 * px, s.height - 2 * px) }

/** The glass to push: a finger anywhere moves it, and arrows do too. */
@Composable private fun BoxWithConstraintsScope.Glass(d: Dark, stage: Stage, lit: Boolean, phone: Boolean, locked: Boolean = false, onMoved: () -> Unit = {}) { val px = dp(1.dp); val s = constraints.box(); val room = remember(s, px) { Room3(s, px) }; val path = remember { Path() }; val buzz = rememberBuzz(); val set = rememberGeo(); val tilt = rememberTilt(); val on = rememberRun(if (lit) d else null, stage.still, 900); val old = remember(d) { ArrayDeque<List<P>>() }
    if (phone) LaunchedEffect(d) { androidx.compose.runtime.snapshotFlow { tilt.value }.collect { t -> if (t != null) { val l = acos((cos(t.roll * PI / 180) * cos(t.pitch * PI / 180)).coerceIn(-1.0, 1.0)) * 180 / PI; val m = minOf(l, 180 - l); val snap = if (m < 7) 0.0 else if (m > 83) 90.0 else m; if (abs(snap - d.lean) > 0.4) { d.lean = snap; d.to(d.push) } } } }
    fun shove(by: Double) { val was = d.pile.size; d.shove(by); if (d.pile.size > was) buzz(); onMoved() }
    val c = d.cut
    Canvas(Modifier.fillMaxSize().testTag("glass").semantics { contentDescription = if (c.empty) "The glass is dark here." else "On the glass glows ${c.sort.a}, ${num(Page.wide(c))} centimetres across."; progressBarRangeInfo = ProgressBarRangeInfo((d.push / d.reach).toFloat(), -1f..1f); setProgress { d.to(it.toDouble() * d.reach); onMoved(); true } }
        .finger(onDown = { !locked && !lit }, onMove = { _, by -> shove(-by.y / (room.glass.height * 0.62) * 2 * d.reach) })) {
        pane(room.glass, px); val reach = d.body.solid.reach
        rotate(if (phone) -(tilt.value?.turn ?: 0.0).toFloat() else 0f, room.glass.center) {
            if (!lit) { if (!c.empty) { if (old.isEmpty() || old.last() !== c.face) { old.addLast(c.face); while (old.size > 7) old.removeFirst() }; val k = min(room.glass.width, room.glass.height) * 0.44f / reach.toFloat(); val plot = Plot(Rect(room.glass.center, 100f), Span(P(-100.0 / k, -100.0 / k), P(100.0 / k, 100.0 / k)))
                    if (!stage.still) for ((i, o) in old.withIndex()) if (o !== c.face) { path.shape(o.map(plot::at)); drawPath(path, GLOW.copy(alpha = 0.05f + 0.035f * i), style = Stroke(2 * px, join = StrokeJoin.Round)) }
                    slice(c.face, room.glass, reach, path, px, tint(d.lean)) }
                else { drawCircle(Color(0x30BFFCF4), 3 * px, room.glass.center) } } }
        if (lit) shown(d, room.glass, path, px, on.value, listOf(c to tint(d.lean)))
        // How far through, on a rail.
        val x = room.glass.right - 13 * px; val y0 = room.glass.top + 58 * px; val y1 = room.glass.bottom - 58 * px; drawLine(Color(0x44BFFCF4), Offset(x, y0), Offset(x, y1), 3 * px, StrokeCap.Round); drawCircle(GLOW, 7 * px, Offset(x, (y0 + y1) / 2 - ((y1 - y0) / 2 * d.push / (d.reach * 1.08)).toFloat()))
        standing(d, room.pile, path, px); fromSide(room.side, listOf(Triple(d.lean, d.push, tint(d.lean))), reach, d.body.high, px); geo(set, "from the side", Offset(room.side.center.x, room.side.bottom - 9 * px), org.navgurukul.geometry.kit.sans(13.sp, Color(0xB3E9FBFF))) }
    if (!locked && !lit) { val x = room.glass.right - 25 * px; Arrow2(Offset(x, room.glass.top + 28 * px), true) { shove(2 * d.reach / 9) }; Arrow2(Offset(x, room.glass.bottom - 28 * px), false) { shove(-2 * d.reach / 9) } } }
@Composable private fun BoxWithConstraintsScope.Arrow2(at: Offset, up: Boolean, onTap: () -> Unit) { Spot(if (up) "Push the glass on" else "Pull the glass back", at, onTap = onTap); val p = remember { Path() }
    Canvas(Modifier.fillMaxSize()) { val r = 15.dp.toPx(); val d = if (up) 1f else -1f; drawCircle(Color(0xFF1C3040), r, at); p.rewind(); p.moveTo(at.x - r * 0.42f, at.y + d * r * 0.2f); p.lineTo(at.x, at.y - d * r * 0.28f); p.lineTo(at.x + r * 0.42f, at.y + d * r * 0.2f); drawPath(p, GLOW, style = Stroke(2.8f.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) } }

/** Push the glass through, and the slices stand in a pile until the thing is there. */
@Composable private fun Through(stage: Stage) { val light = Light.NIGHT; val bodies = remember { val round = Body.SIX.filter { it.form.round }.shuffled(stage.rng); val flat = Body.SIX.filter { !it.form.round }.shuffled(stage.rng); listOf(round[0], flat[0]).shuffled(stage.rng) }; var at by remember { mutableIntStateOf(0) }
    val d = remember(at) { Dark(bodies[at], -90.0, -1.06) }; var asks by remember(at) { mutableStateOf(false) }; var said by remember(at) { mutableStateOf<Form3?>(null) }; var phone by remember { mutableStateOf(false) }; var right by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current; val tilt = rememberTilt(); val canTilt by remember { androidx.compose.runtime.derivedStateOf { tilt.value != null } }
    val f = d.body.form; val seen = d.pile.size
    val say = when { said != null -> whyThis(f, said!!); asks -> "What is standing there? Tap it."; phone -> "Hold the phone 'flat', or stand it 'up'. Slide to push it through."
        d.lean > 89 -> "The glass stands 'upright' now. Slide to push it through."
        seen == 0 && d.push < -d.reach * 0.7 -> if (at == 0) "Something stands in the dark. Slide up to push the 'glass' through it." else "Something else stands there. Push the 'glass' through."; seen < 6 -> "Only the 'cut' glows. Keep pushing: the slices stay behind."; else -> "The slices are piling up. Do you know it yet?" }
    fun name(x: Form3) { said = x; if (x == f) { right++; sounds.good() } else sounds.thud(); val q = Make.whose(f, Task.Glow.FIVE); stage.answered(q, x.word, guess = 1 / 6.0, look = Look.PLAIN, stage = 1) }
    Place(say, light, high = 138, pad = { if (said != null) Go(if (at == 0) "Another one" else "Keep it", light) { if (at == 0) { at = 1; stage.asked() } else stage.done(Keep.glass(1, bodies.map { it.form })) } else if (asks) { Solids(light) { name(it) }; Pick("Look again", light) { asks = false } }
        else { Reach { Pick("Flat", light, on = d.lean < 1) { phone = false; d.lean = 0.0; d.to(d.push) }; Pick("Upright", light, on = d.lean > 89) { phone = false; d.lean = 90.0; d.to(0.0) }; if (canTilt && !stage.moving) Pick("Use the phone", light, on = phone) { phone = !phone } }; Go("I know it", light, enabled = seen >= 4) { asks = true; stage.asked() } } }) {
        Glass(d, stage, lit = said != null, phone = phone && said == null, locked = asks) } }

/** Flashes in the dark: cross off what it can't be after each. Whoever picks the right look first may need only one. */
@Composable private fun TwoLooks(stage: Stage) { val bodies = remember { Body.SIX.shuffled(stage.rng).take(2) }; var nth by remember { mutableIntStateOf(0) }
    androidx.compose.runtime.key(nth) { Looks(stage, bodies[nth], nth) { if (nth == 0) { nth = 1; stage.asked() } else stage.done(Keep.glass(2, bodies.map { it.form })) } } }
@Composable private fun Looks(stage: Stage, b: Body, nth: Int, onDone: () -> Unit) { val light = Light.NIGHT; var looks by remember { mutableStateOf(listOf<Boolean>()) }; val out = remember { mutableStateListOf<Form3>() }; var told by remember { mutableIntStateOf(0) }; var open by remember { mutableIntStateOf(6) }; var miss by remember { mutableStateOf<Form3?>(null) }; val sounds = LocalSounds.current; val upright = remember { Make.whose(b.form, Task.Glow.UPRIGHT) }; val level = remember { Make.whose(b.form, Task.Glow.LEVEL) }
    val fits = remember(looks) { Body.SIX.map { it.form }.filter { f -> looks.all { up -> f in Make.fits((if (up) upright else level).task as Task.Whose) } } }; val left = Body.SIX.map { it.form }.filter { it !in out }; val asked = looks.size > told; val found = !asked && looks.isNotEmpty() && fits.size == 1
    fun look(up: Boolean) { looks = looks + up; miss = null; sounds.note(if (up) 520.0 else 390.0); stage.asked() }
    fun check() { val ok = left.toSet() == fits.toSet(); val first = looks.size == 1; val q = if (first) (if (looks[0]) upright else level) else Make.whose(b.form, Task.Glow.BOTH); if (told < looks.size) stage.answered(q, Make.list(left), ok, look = Look.PLAIN, stage = 2); told = looks.size; miss = if (ok) null else (fits.firstOrNull { it in out } ?: left.first { it !in fits }); out.clear(); out += Body.SIX.map { it.form }.filter { it !in fits }; open = fits.size; if (ok) sounds.good() else sounds.thud() }
    val name = { up: Boolean -> if (up) Cut(b, Make.upright(b)).sort else Make.level(b.form) }
    val say = when { looks.isEmpty() -> if (nth == 0) "Something stands in the dark. You get only 'two looks': which first?" else "Another one. Which look tells you 'more'?"; asked -> if (looks.size == 1) "Cross off every solid it can 'not' be." else "Now cross off the rest."
        miss != null -> miss!!.let { m -> val up = looks.firstOrNull { u -> m !in Make.fits((if (u) upright else level).task as Task.Whose) }; if (m in fits) (if (name(true) == Sort.SQUARE && true in looks && m != Form3.CUBE) "${m.a.cap()} as tall as it is wide gives a square too. It stays." else "${m.a.cap()} can give ${if (looks.size == 1) name(looks[0]).a else "both"} too. It stays.") else if (up!!) notUpright(m, name(true)) else "Cut level, ${m.a} gives ${Make.level(m).a}, not ${name(false).a}." }
        found -> if (looks.size == 1) "Only '${fits[0].a}' gives ${name(looks[0]).a} there. 'One look' was enough." else "Only '${fits[0].a}' gives both. Two looks were enough."; else -> "'${fits.size} solids' could give ${name(looks[0]).a}. Look once more." }
    Place(say, light, high = 138, pad = { when { looks.isEmpty() || !asked && fits.size > 1 -> { if (looks.isNotEmpty()) Solids(light, out = out.toSet()) {}; Reach { if (false !in looks) Pick("Cut it level", light) { look(false) }; if (true !in looks) Pick("Cut it upright", light) { look(true) } } }
        asked -> { Solids(light, out = out.toSet()) { if (it in out) out -= it else if (left.size > 1) out += it }; Go("These are left", light, enabled = left.size < open) { check() } }
        else -> { Solids(light, out = out.toSet()) {}; Go(if (nth == 0) "Another one" else "Keep it", light) { onDone() } } } }) {
        val px = dp(1.dp); val path = remember { Path() }; val set = rememberGeo(); val run = rememberRun(if (found) 1 else null, stage.still, 1000, 200); val dark = remember { Dark(b, -90.0) }
        val cuts = remember(looks) { looks.map { up -> Cut(b, if (up) Make.upright(b) else Blade.level(b.high / 2)) } }
        Canvas(Modifier.fillMaxSize().testTag("glass").semantics { contentDescription = if (looks.isEmpty()) "Two dark panes of glass." else looks.joinToString(" ") { "The ${if (it) "upright" else "level"} cut through the middle glows: ${name(it).a}." } }) { val w = (size.width - 40 * px) / 2; val tall = min(size.height * (if (found) 0.44f else 0.56f), w * 1.35f); val top = 4 * px; val rest = Rect(14 * px, top + tall + 8 * px, size.width - 14 * px, size.height)
            for (i in 0..1) { val r = Rect(Offset(14 * px + i * (w + 12 * px), top), Size(w, tall)); pane(r, px); val up = looks.getOrNull(i); val m = Offset(r.center.x, r.bottom - 26 * px)
                if (up != null) { slice(cuts[i].face.let { f -> val y = (f.minOf { it.y } + f.maxOf { it.y }) / 2; val x = (f.minOf { it.x } + f.maxOf { it.x }) / 2; f.map { P(it.x - x, it.y - y) } }, Rect(r.left, r.top, r.right, r.bottom - 30 * px), 4.8, path, px, if (up) EMBER else GLOW); val d = if (up) Offset(0f, 9 * px) else Offset(15 * px, 0f); val h = m - Offset(38 * px, 0f); drawLine(if (up) EMBER else GLOW, h - d, h + d, 4 * px, StrokeCap.Round); geo(set, if (up) "upright" else "level", m + Offset(12 * px, 0f), org.navgurukul.geometry.kit.sans(15.sp, Color(0xDDE9FBFF))) } else if (!found) geo(set, "?", r.center, display(54.sp, Color(0x55BFFCF4))) }
            // Until it is known, only a cloud stands there, with the glass on edge wherever it went through.
            if (found) shown(dark, rest, path, px, run.value, cuts.mapIndexed { i, c -> c to if (looks[i]) EMBER else GLOW }) else fromSide(rest, looks.map { Triple(if (it) 90.0 else 0.0, 0.0, if (it) EMBER else GLOW) }, 4.8, 8.0, px) } } }

/** Lean the glass too, and hunt for the one slice that gives the thing away. A cube or a can hides there: only these have a slice that nothing else gives. */
@Composable private fun OnlyOne(stage: Stage) { val light = Light.NIGHT; val b = remember { val f = if (stage.rng.nextBoolean()) Form3.CUBE else Form3.CAN
        Body.SIX.first { it.form == f } }; val cube = b.form == Form3.CUBE; val d = remember { Dark(b, 45.0, -0.5) }; var asks by remember { mutableStateOf(false) }; val on = remember { mutableStateListOf<Form3>() }; val had = remember { HashSet<Sort>() }; var told by remember { mutableStateOf<String?>(null) }; var won by remember { mutableStateOf(false) }; var tries by remember { mutableIntStateOf(0) }; var phone by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val tilt = rememberTilt(); val canTilt by remember { androidx.compose.runtime.derivedStateOf { tilt.value != null } }
    val c = d.cut; val who = remember(c.sort) { Make.anySize(c.sort) }
    fun check() { val q = Plain(Make.WHOSE, 0.55, Make.list(who), mapOf(Bug.KNOWN to Make.expected(c.sort))); val ok = on.toSet() == who.toSet(); if (had.add(c.sort)) stage.answered(q, Make.list(on), ok, look = Look.PLAIN, stage = 3); tries++; won = who.size == 1
        told = if (won) (if (ok) "" else "Look at the faces. ") + if (cube) "'Only the cube' has six flat faces for six sides." else "'Only the can' has two flat lids and a round skin." else { val lost = on.firstOrNull { it !in who }; if (lost != null) "${lost.a.cap()} never gives ${c.sort.a}. The lit ones all can: hunt on." else "'${who.size} solids' can give ${c.sort.a}. Hunt on for one that gives it away." }; if (ok) sounds.good() else sounds.thud(); on.clear(); on += who }
    val say = told ?: if (asks) "Tap 'every' solid, of any size, that could give ${c.sort.a}." else if (tries == 0) "'Lean' the glass and push it. Find a slice that only one solid can give." else if (tries < 3) (if (cube) "Which slice needs the most faces? Lean, then push to the middle." else "Which slice needs flat ends 'and' a round skin? Lean, then push.") else if (cube) "Lean a little more than half-way, and stop in the middle." else "Lean it nearly upright, and stop in the middle."
    Place(say, light, high = 138, pad = { if (told != null) { Solids(light, on = on.toSet()) {}; if (won) Go("Keep it", light) { stage.done(Keep.glass(3, listOf(b.form))) } else Pick("Hunt on", light) { told = null; asks = false; on.clear() } }
        else if (asks) { Solids(light, on = on.toSet()) { if (it in on) on -= it else on += it }; Go("These could", light, enabled = on.isNotEmpty()) { check() } }
        else { Lean(d, light) { phone = false }; Reach { if (canTilt && !stage.moving) Pick("Use the phone", light, on = phone) { phone = !phone }; Go("This slice", light, enabled = !c.empty && c.sort != Sort.NONE) { asks = true; phone = false; stage.asked() } } } }) {
        Glass(d, stage, lit = won, phone = phone, locked = asks) } }
/** A bar to lean the glass with, from flat to upright. */
@Composable private fun Lean(d: Dark, light: Light, onTouch: () -> Unit) { val buzz = rememberBuzz(); fun to(v: Double) { val s = v.coerceIn(0.0, 90.0).let { if (it < 3) 0.0 else if (it > 87) 90.0 else it }; if (s != d.lean && (s == 0.0 || s == 90.0)) buzz(); d.lean = s; d.to(d.push); onTouch() }
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth().height(52.dp)) { val px = dp(1.dp); val w = constraints.maxWidth.toFloat(); val a = 70 * px; val b = w - 70 * px
        Canvas(Modifier.fillMaxSize().testTag("lean").semantics { contentDescription = "The glass leans ${Math.round(d.lean)} degrees from flat."; progressBarRangeInfo = ProgressBarRangeInfo(d.lean.toFloat(), 0f..90f); setProgress { to(it.toDouble()); true } }.finger(onDown = { at -> to((at.x - a) / (b - a) * 90.0); true }, onMove = { at, _ -> to((at.x - a) / (b - a) * 90.0) })) {
            val y = size.height / 2; drawLine(Color(0xFF1C3040), Offset(a, y), Offset(b, y), 12 * px, StrokeCap.Round); val x = a + (b - a) * (d.lean / 90).toFloat(); drawLine(GLOW.copy(alpha = 0.5f), Offset(a, y), Offset(x, y), 5 * px, StrokeCap.Round); drawCircle(light.quiet, 20 * px, Offset(x, y)); drawCircle(GLOW, 20 * px, Offset(x, y), style = Stroke(2 * px)); val l = d.lean * PI / 180; val v = Offset(cos(l).toFloat(), sin(l).toFloat()) * (11 * px); drawLine(GLOW, Offset(x, y) - v, Offset(x, y) + v, 4 * px, StrokeCap.Round)
            for ((q, up) in listOf(Offset(34 * px, y) to false, Offset(w - 34 * px, y) to true)) { val u = if (up) Offset(0f, 13 * px) else Offset(13 * px, 0f); drawLine(Color(0xAABFFCF4), q - u, q + u, 4 * px, StrokeCap.Round) } }
        Spot("Lean it less", Offset(28 * px, constraints.maxHeight / 2f)) { to(d.lean - 9) }; Spot("Lean it more", Offset(w - 28 * px, constraints.maxHeight / 2f)) { to(d.lean + 9) } } }
