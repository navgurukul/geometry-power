package org.navgurukul.geometry.g33

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Blade
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.sans
import kotlin.math.max
import kotlin.math.min

/** One question, asked in the place it comes from. */
@Composable internal fun AskScreen(stage: Stage, q: Q) = when (val t = q.task) { is Task.Shape -> AskShape(stage, q, t); is Task.Count -> AskCount(stage, q, t); is Task.Width -> AskWidth(stage, q, t); is Task.CanIt -> AskCan(stage, q, t); is Task.Whose -> AskWhose(stage, q, t)
    is Task.Spin -> when (t.ask) { Task.What.DRAW -> DrawPot(stage, t.flag, 0, ask = true) { stage.done() }; Task.What.WHICH -> AskSweeps(stage, q, t); else -> AskSpin(stage, q, t) } }

/** The question, its nudges one after the other, and what was answered. */
@Stable internal class Asking(val stage: Stage, val q: Q) { var hints by mutableIntStateOf(0); private set; var hint by mutableStateOf(false); private set; var ok by mutableStateOf<Boolean?>(null); private set; var given = ""; private set
    val told get() = ok != null
    fun nudge() { if (hint) { hint = false; return }; hint = true; hints++ }
    fun say(before: String? = null, after: String) = if (told) after else if (hint) q.nudges[(hints - 1).coerceIn(0, q.nudges.size - 1)] else before ?: q.say
    fun tell(given: String, right: Boolean = given == q.answer, look: Look = Look.PLAIN, guess: Double = 0.0, p: Q = q) { if (told) return; this.given = given; ok = right; hint = false; stage.answered(p, given, right, hints = hints, guess = guess, look = look, stage = q.stage) } }
@Composable private fun rememberAsking(stage: Stage, q: Q) = remember { Asking(stage, q) }
@Composable private fun Nudge(a: Asking, light: Light) = Pick(if (a.hint) "The question" else "A nudge", light) { a.nudge() }
@Composable private fun Heard33(a: Asking) { val sounds = LocalSounds.current; LaunchedEffect(a.ok) { a.ok?.let { if (it) sounds.good() else sounds.thud() } } }

/** How a solid lies for a question: standing, on its tip, or on its side. */
internal fun lies(b: Body, look: Look): Rig { val m = b.solid.middle; val r = if (look.upsideDown > 0.5) Rig.turn(V3.X, 180.0, m) else if (look.tilt > 0.7 && b.form != Form3.BALL && b.form != Form3.CUBE) Rig.turn(V3.X, 90.0, m) else return Rig.STAY; return r.then(Rig.shift(V3.Z * -b.solid.corners.minOf { r.at(it).z })) }

@Composable private fun AskShape(stage: Stage, q: Q, t: Task.Shape) { val light = Light.SOAP; val rig = remember { lies(t.body, stage.pose()) }; val s = remember { Soap(t.body, t.view.turn, stage.still, fixed = t.blade, rig = rig, draws = true, dye = if (t.body.form.round) ({ Dye.can(if (t.body.form == Form3.CONE) 1 - it else 1) }) else ({ Dye.of(it) }), numbered = !t.body.form.round) }; val a = rememberAsking(stage, q); var picking by remember { mutableStateOf(false) }; var picked by remember { mutableStateOf(false) }; Heard33(a); val c = t.cut
    fun open() { val d = s.drawn ?: return; val ok = d.fits(c); a.tell(if (ok) q.answer else d.sort.word.let { if (it == q.answer) "another shape" else it }, ok, look = Look33.of(t.body.solid, View3(s.turn, s.lift), rig), guess = if (picked) 0.25 else 0.0); picking = false; s.openUp() }
    val name = if (c.sort == Sort.FOUR || c.curves > 0 && c.straight > 0 || c.straight > 4) "" else "'${c.sort.a.cap()}'. "
    Place(a.say(if (s.ink.isNotEmpty() && s.drawn == null) "Bring your line back to where it began." else null, if (s.ready) name + q.why else "Up it comes."), light, high = 74, pad = { if (a.told) { if (s.ready) Go("Go on", light) { stage.done() } } else Reach { Nudge(a, light); Pick(if (picking) "Draw it" else "Pick a shape", light) { picking = !picking; if (picking) s.wipe() }; Go("Open it", light, enabled = s.drawn != null) { open() } } }) {
        val four = remember(picking) { if (picking) Outlines.four(c, t.body.form, View3(s.turn, s.lift), stage.rng, rig) else null }; SoapBench(s, light, still = stage.still, choices = four, onChosen = { picking = false; picked = true }) } }

@Composable private fun AskCount(stage: Stage, q: Q, t: Task.Count) { val light = Light.MINT; val s = remember { Soap(t.body, t.view.turn, stage.still, fixed = t.blade) }; val a = rememberAsking(stage, q); Heard33(a); var said by remember { mutableIntStateOf(0) }
    Place(a.say(null, if (s.ready) (if (a.ok == true) "" else "You said $said. ") + q.why else "Up it comes."), light, high = 128, pad = { if (a.told) { if (s.ready) Go("Go on", light) { stage.done() } } else { Counts(3..8, null, "sides", light) { n -> if (!a.told) { said = n; val v = View3(s.turn, s.lift); a.tell("$n", look = Look33.of(t.body.solid, v), p = Make.count(t.body, t.blade, v)); s.openUp() } }; Nudge(a, light) } }) { SoapBench(s, light, still = stage.still) } }

/** The solid from the side, with its sizes, and the level cut. [t] lifts the upper part off. */
internal fun DrawScope.sized(b: Body, m: Model, halves: Pair<Model, Model>?, rig: Rig, z: Double, set: GeoSetter, path: Path, light: Light, px: Float, t: Float, answer: String) { val r = b.solid; val h = b.high; val tip = rig.way(V3.Z).z < 0; val k = min(size.width * 0.52f / b.w.toFloat(), (size.height - (if (tip) 112 else 74) * px) / (h * 1.28).toFloat()); val mid = r.middle; val v = sight(0.0, 13.0, mid, Offset(size.width * 0.50f, size.height * (if (tip) 0.62f else 0.54f)), k); val dye = Color(0xFFE9A23B); val skin: (Int) -> Color = { if (it > r.skins.max()) Dye.SOAP else dye }; fun at(p: V3) = v.at(rig.at(p))
    val ink = light.ink
    val g = v.at(V3(mid.x, mid.y, 0.0)); drawOval(Color(0x223A2000), Offset(g.x - b.w.toFloat() * k * 0.62f, g.y - b.w.toFloat() * k * 0.16f), Size(b.w.toFloat() * k * 1.24f, b.w.toFloat() * k * 0.36f))
    val blade = Blade.level(z); val cut = Cut(b, blade); val lift = Rig.shift(V3.Z * (h * 0.24 * t)); val flip = rig.way(V3.Z).z < 0; val still = if (flip) halves?.first else halves?.second; val gone = if (flip) halves?.second else halves?.first; val up = if (flip) -1.0 else 1.0
    if (t <= 0f || halves == null) { body(v, m, rig, ink = ink, paint = skin); path.run3(v, cut.face.map { rig.at(blade.lift(it)) }, true); drawPath(path, Color.White.copy(alpha = 0.6f), style = Stroke(6 * px)); drawPath(path, Dye.LINE, style = Stroke(3.2f * px)) }
    else { val here = V3(0.0, 0.0, z); if (b.form == Form3.BALL) { capped(v, rig.at(mid), b.w / 2, rig.at(here), V3.Z, path, dye, Dye.SOAP, ink); capped(v, lift.at(rig.at(mid)), b.w / 2, lift.at(rig.at(here)), -V3.Z, path, dye, Dye.SOAP, ink) } else { model(v, still!!, rig, ink = ink, paint = skin); model(v, gone!!, rig.then(lift), ink = ink, paint = skin) } }
    fun arrow(p: Offset, q: Offset, c: Color) { drawLine(c, p, q, 2 * px, StrokeCap.Round); val u = (q - p) / max(1f, (q - p).getDistance()); val n = Offset(-u.y, u.x); for ((e, w) in listOf(p to u, q to -u)) for (d in listOf(-1f, 1f)) drawLine(c, e, e + w * (6 * px) + n * (4 * px * d), 2 * px, StrokeCap.Round) }
    val st = display(18.sp, ink); val right = v.right; val base = if (b.form == Form3.BALL) h / 2 else 0.0; val floorY = if (flip) at(V3(0.0, 0.0, h)).y else at(V3.O).y; val wide = 0.5 * b.w
    // Width at the flat end (for a ball, right across), height on the right, the cut's height on the left.
    run { val y = if (b.form == Form3.BALL) v.at(rig.at(mid)).y + (wide * k).toFloat() + 24 * px else if (flip) at(V3(0.0, 0.0, 0.0)).y - b.w.toFloat() * k * 0.13f - 14 * px - (h * 0.24 * t * k).toFloat() else floorY + b.w.toFloat() * k * 0.13f + 14 * px; val x = v.at(rig.at(V3(0.0, 0.0, base))).x; val e = (wide * k).toFloat(); arrow(Offset(x - e, y), Offset(x + e, y), ink); geo(set, "${num(b.w)} cm", Offset(x, y + (if (flip) -14 else 15) * px), st) }
    if (b.form != Form3.BALL) { val x = size.width * 0.5f + (wide * k).toFloat() + 20 * px; arrow(Offset(x, at(V3.O).y), Offset(x, at(V3(0.0, 0.0, h)).y), ink); geo(set, "${num(h)} cm", Offset(x + 30 * px, (at(V3.O).y + at(V3(0.0, 0.0, h)).y) / 2), st) }
    run { val x = size.width * 0.5f - (wide * k).toFloat() - 16 * px; val low = at(V3.O).y; val top = at(V3(0.0, 0.0, z)).y; arrow(Offset(x, low), Offset(x, top), Dye.LINE); drawLine(Dye.LINE.copy(alpha = 0.6f), Offset(x, top), Offset(size.width * 0.5f - (widthAt(b, z) / 2 * k).toFloat(), top), 1.6f * px, pathEffect = dash(px)); geo(set, "${num(z)} cm", Offset(x - 28 * px, (low + top) / 2), display(18.sp, Dye.LINE)) }
    if (t >= 1f) { val w = widthAt(b, z) / 2; val c = at(V3(0.0, 0.0, z)); val e = (w * k).toFloat(); drawLine(Color.White, c - Offset(e, 0f), c + Offset(e, 0f), 7 * px, StrokeCap.Round); drawLine(light.hot, c - Offset(e, 0f), c + Offset(e, 0f), 3.4f * px, StrokeCap.Round); val o = c + Offset(0f, -(0.12 * h * k).toFloat()); drawRoundRect(Color.White, o - Offset(42 * px, 15 * px), Size(84 * px, 30 * px), androidx.compose.ui.geometry.CornerRadius(13 * px)); geo(set, "$answer cm", o, display(20.sp, light.hot)) } }
@Composable private fun AskWidth(stage: Stage, q: Q, t: Task.Width) { val light = Light.KITCHEN; val a = rememberAsking(stage, q); Heard33(a); var typed by remember { mutableStateOf("") }; var odd by remember { mutableStateOf(false) }; val look = remember { stage.pose() }; val rig = remember { if (look.upsideDown > 0.5 && t.body.form != Form3.BALL) lies(t.body, look) else Rig.STAY }; val m = remember { Model(t.body.solid) }; val halves = remember { t.body.solid.split(Blade.level(t.z)).let { (x, y) -> if (x == null || y == null) null else Model(x) to Model(y) } }; val run = rememberRun(a.ok, stage.still, 1000)
    Place(a.say(if (odd) "Please write the width as a number, like 3 or 4.5." else null, (if (a.ok == true) "Yes. " else "") + q.why), light, high = 196, pad = { if (a.told) Go("Go on", light) { stage.done() } else { Keys(typed, { typed = it; odd = false }, light) { v -> val r = Make.read(q, v); if (r == null) odd = true else a.tell(r.first, r.second, look = if (t.drawn) Look33.of(t.body.solid, View3(0.0, 13.0), rig) else Look.PLAIN) }; Nudge(a, light) } }) { val set = rememberGeo(); val path = remember { Path() }
        if (t.drawn || a.told) Canvas(Modifier.fillMaxSize().semantics { contentDescription = "${t.body.form.a.cap()}, ${num(t.body.w)} centimetres wide" + (if (t.body.form == Form3.BALL) "" else " and ${num(t.body.h)} tall") + ", cut level ${num(t.z)} centimetres from its ${if (t.body.form == Form3.BALL) "lowest point" else "flat end"}." }) { sized(t.body, m, halves, rig, t.z, set, path, light, 1.dp.toPx(), run.value, q.answer) } else Scribble(light, set, path) } }
/** Paper to think on. Nothing on it is judged. */
@Composable internal fun Scribble(light: Light, set: GeoSetter, path: Path) { val ink = remember { mutableStateListOf<List<Offset>>() }; val now = remember { ArrayList<Offset>() }; var tick by remember { mutableIntStateOf(0) }
    Canvas(Modifier.fillMaxSize().testTag("scribble").semantics { contentDescription = "Paper to sketch on. Nothing here is judged." }.finger(onDown = { now.clear(); now += it; tick++; true }, onMove = { at, _ -> now += at; tick++ }, onUp = { _, _ -> if (now.size > 1) ink += now.toList(); now.clear(); tick++ })) { tick; val px = 1.dp.toPx(); val r = Rect(14 * px, 4 * px, size.width - 14 * px, size.height - 4 * px); paper(r, px, lines = Color(0x223D7FD6)); if (ink.isEmpty() && now.isEmpty()) geo(set, "Sketch here, if it helps.", r.center, sans(17.sp, light.ink.copy(alpha = 0.65f))); for (l in ink) stroke(path, l, light.ink, 3.2f * px); if (now.size > 1) stroke(path, now, light.ink, 3.2f * px) } }

@Composable private fun AskCan(stage: Stage, q: Q, t: Task.CanIt) { val light = Light.PLUM; val a = rememberAsking(stage, q); Heard33(a); val dye: (Int) -> Color = if (t.body.form.round) ({ Dye.can(if (t.body.form == Form3.CONE) 1 - it else 1) }) else ({ Dye.of(it) }); val own = remember { Soap(t.body, 30.0, stage.still, dye = dye, numbered = !t.body.form.round) }; var shown by remember { mutableStateOf<Soap?>(null) }; val s = shown ?: own; var tries by remember { mutableIntStateOf(0) }; val c = s.cut; val hit = c != null && c.sort == t.sort; val set = rememberGeo(); val wish = remember { Path() }
    LaunchedEffect(s.ready) { if (s === own && s.ready) { if (hit) a.tell("yes", look = Look33.of(t.body.solid, View3(30.0, 22.0))) else tries++ } }
    fun say(yes: Boolean) { a.tell(if (yes) "yes" else "never", guess = 0.5, look = Look33.of(t.body.solid, View3(s.turn, s.lift))); if (q.answer == "yes") Make.way(t.body, t.sort)?.let { shown = Soap(t.body, 30.0, stage.still, fixed = it, dye = dye, numbered = !t.body.form.round).also { x -> x.openUp() } } else if (own.cut != null) own.mend() }
    val last = when { c != null && s.ready && !hit -> "That gave '${c.sort.a}'. Not this one: mend it and try on."; s.step == Soap.Step.OPEN -> "One cut."; c != null -> "The wire lies there. 'Cut', or lift it off."; s.missed -> s.miss("it"); s.marks -> if (s.first == null) "Tap where the wire goes 'in'." else "Now tap where it comes 'out'."; else -> null }
    Place(a.say(last, if (a.ok == true && q.answer == "yes") "Yes. ${q.why}" else q.why), light, high = 128, pad = { when { a.told -> if (shown == null || s.ready) Go("Go on", light) { stage.done() }; s.ready -> Go("Mend it", light) { s.mend() }; s.step == Soap.Step.OPEN -> {}; c != null -> Reach { Pick("Lift the wire", light) { s.mend() }; Go("Cut", light) { s.openUp() } }
        else -> { Reach { Pick("Never", light) { say(false) }; if (tries >= 2) Pick("It can be done", light) { say(true) }; Nudge(a, light) }; Pick(if (s.marks) "Pull by hand" else "Tap marks instead", light) { s.useMarks(!s.marks) } } } }) {
        SoapBench(s, light, locked = a.told, still = stage.still, set = set) { l, _ -> val px = l.px; val r = Rect(size.width - 90 * px, 2 * px, size.width - 14 * px, 74 * px); drawRoundRect(Color(0xFFFFF6E4), r.topLeft, r.size, androidx.compose.ui.geometry.CornerRadius(14 * px)); val ps = Outlines.plain(t.sort); val plot = plotIn(ps, r, 0.66f); wish.shape(ps.map(plot::at)); drawPath(wish, Color(0xFFFFC861)); drawPath(wish, Color(0xFF3A1A08), style = Stroke(2.6f * px, join = StrokeJoin.Round)) } } }

@Composable private fun AskWhose(stage: Stage, q: Q, t: Task.Whose) { val light = Light.NIGHT; val a = rememberAsking(stage, q); Heard33(a); val on = remember { mutableStateListOf<Form3>() }; val b = remember { Body.SIX.first { it.form == t.hidden } }; val fits = remember { Make.fits(t) }
    fun check() { a.tell(Make.list(on)) }
    val why = if (!a.told) "" else run { val lost = on.firstOrNull { it !in fits }; val short = fits.firstOrNull { it !in on }; val names = fits.joinToString(" and ") { it.a }.let { if (fits.size > 2) fits.dropLast(1).joinToString(", ") { f -> f.a } + " and " + fits.last().a else it }
        if (a.ok == true) (if (fits.size == 1) "Yes, only '${fits[0].a}'." else "Yes: $names.") else if (lost != null) (when (t.glow) { Task.Glow.FIVE -> whyThis(t.hidden, lost); Task.Glow.UPRIGHT -> "${notUpright(lost, t.sort)} The lit ones fit."; else -> if (Make.level(lost) != t.sort) "Cut level, ${lost.a} gives ${Make.level(lost).a}. The lit ones fit." else "${notUpright(lost, t.upright!!)} The lit ones fit." }) else "${short!!.a.cap()} can give this too. All the lit ones fit." }
    Place(a.say(null, why), light, high = 138, pad = { Solids(light, on = if (a.told) fits.toSet() else on.toSet()) { if (!a.told) { if (it in on) on -= it else on += it } }; if (a.told) Go("Go on", light) { stage.done() } else Reach { Nudge(a, light); Go("These could", light, enabled = on.isNotEmpty()) { check() } } }) { val px = dp(1.dp); val path = remember { Path() }; val set = rememberGeo()
        Canvas(Modifier.fillMaxSize().testTag("glow").semantics { contentDescription = when (t.glow) { Task.Glow.FIVE -> "Five level slices glow, one above the other."; Task.Glow.BOTH -> "The level cut is ${t.sort.a}. The upright cut is ${t.upright!!.a}."; else -> "The ${if (t.glow == Task.Glow.LEVEL) "level" else "upright"} cut is ${t.sort.a}." } }) {
            val ups = when (t.glow) { Task.Glow.LEVEL -> listOf(false); Task.Glow.UPRIGHT -> listOf(true); Task.Glow.BOTH -> listOf(false, true); else -> emptyList() }
            if (ups.isEmpty()) { val r = Rect(24 * px, 6 * px, size.width - 24 * px, size.height - 6 * px); pane(r, px); val k = min(r.width, r.height) * 0.54f / b.solid.reach.toFloat(); val v = sight(24.0, 20.0, b.solid.middle, r.center, k); for (i in 0 until 5) { val bl = Blade.level(b.high * (i + 0.5) / 5); path.run3(v, Cut(b, bl).face.map(bl::lift), true); val c = height(i / 4f); drawPath(path, c.copy(alpha = 0.14f)); drawPath(path, c.copy(alpha = 0.3f), style = Stroke(8 * px)); drawPath(path, androidx.compose.ui.graphics.lerp(c, Color.White, 0.35f), style = Stroke(2.8f * px, join = StrokeJoin.Round)) } }
            else { val n = ups.size; val w = min((size.width - 28 * px - 12 * px * (n - 1)) / n, size.height * 0.95f); val h = min(size.height - 12 * px, w * 1.35f); val x0 = (size.width - n * w - (n - 1) * 12 * px) / 2; for ((i, up) in ups.withIndex()) { val r = Rect(Offset(x0 + i * (w + 12 * px), (size.height - h) * 0.45f), Size(w, h)); pane(r, px); val f = Cut(b, if (up) Make.upright(b) else Blade.level(b.high / 2)).face; val y = (f.minOf { it.y } + f.maxOf { it.y }) / 2; val x = (f.minOf { it.x } + f.maxOf { it.x }) / 2; val glow = if (up) Color(0xFFFF8BD0) else Color(0xFF6CF3E2)
                slice(f.map { P(it.x - x, it.y - y) }, Rect(r.left, r.top, r.right, r.bottom - 30 * px), if (n == 1) 4.0 else 4.8, path, px, glow); val m = Offset(r.center.x, r.bottom - 26 * px); val d = if (up) Offset(0f, 9 * px) else Offset(15 * px, 0f); val e = m - Offset(38 * px, 0f); drawLine(glow, e - d, e + d, 4 * px, StrokeCap.Round); geo(set, if (up) "upright" else "level", m + Offset(12 * px, 0f), sans(15.sp, Color(0xDDE9FBFF))) } } } } }

@Composable private fun AskSpin(stage: Stage, q: Q, t: Task.Spin) { val light = Light.DESK; val a = rememberAsking(stage, q); Heard33(a); val p = remember { Pencil(t.flag, stage.still) }; var typed by remember { mutableStateOf("") }; var odd by remember { mutableStateOf(false) }; val end = a.told && p.whole && !p.moving; LaunchedEffect(a.told) { if (a.told) p.twirl() }; LaunchedEffect(p.whole) { if (p.whole && t.flag.gap > 0) p.fromTop(true) }
    Place(a.say(if (odd) "Please write the width as a number, like 3 or 4.5." else null, if (end) (if (a.ok == true) "Yes. " else "") + q.why else "Round it goes."), light, high = 196, pad = { if (end) Go("Go on", light) { stage.done() } else if (!a.told) { Keys(typed, { typed = it; odd = false }, light) { v -> val r = Make.read(q, v); if (r == null) odd = true else a.tell(r.first, r.second) }; Nudge(a, light) } }) {
        PencilDesk(p, rubs = a.told) { l, v -> if (end) across(this, l, v, if (t.ask == Task.What.HOLE) t.flag.hole else t.flag.across, t.flag, light) } } }

/** What a flag sweeps, chosen from four that stand there. */
@Composable private fun AskSweeps(stage: Stage, q: Q, t: Task.Spin) { val light = Light.DESK; val a = rememberAsking(stage, q); Heard33(a); val p = remember { Pencil(t.flag, stage.still) }; val end = a.told && p.whole && !p.moving; LaunchedEffect(a.told) { if (a.told) p.twirl() }; LaunchedEffect(p.whole) { if (p.whole && t.flag.gap > 0) p.fromTop(true) }
    val all = remember { listOf("a full can" to Flag.rect(3.0, 5.0), "a can with a hole" to Flag.rect(2.0, 5.0, 1.4), "a tall cone" to Flag.tri(2.4, 6.0), "a flat cone" to Flag.tri(3.6, 2.6)).shuffled(stage.rng).map { (n, f) -> Triple(n, f, Lathe(f.ps)) } }
    Place(a.say(null, if (end) (if (a.ok == true) "Yes, '${q.answer}'. " else "It is '${q.answer}'. ") + (if (t.flag.gap > 0) "Nothing sweeps the middle." else "Each point draws a circle.") else "Round it goes."), light, high = 140, pad = { if (end) Go("Go on", light) { stage.done() } else if (!a.told) { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { for ((n, f, l) in all) org.navgurukul.geometry.kit.Press({ a.tell(n, guess = 0.25) }, Modifier.weight(1f).height(74.dp).semantics { contentDescription = n.cap() }, color = light.quiet, shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)) { Canvas(Modifier.fillMaxSize()) { val k = min(size.width / 9.2f, size.height / 7.2f); l.draw(this, sight(0.0, if (f.gap > 0) 38.0 else 20.0, V3(0.0, 0.0, f.tall / 2), center, k), Color(0xFF6A5AE0), DESKINK, 1f, 1.7f) } } }; Nudge(a, light) } }) {
        PencilDesk(p, rubs = a.told, sizes = true) } }
