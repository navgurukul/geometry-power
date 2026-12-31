package org.navgurukul.geometry.g33

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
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
import androidx.compose.ui.graphics.drawscope.clipPath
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
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** One wrong idea, met where it breaks, and then one question on which it would show. */
@Composable internal fun Mend(stage: Stage, bug: String) = when (bug) { Bug.KNOWN -> OpenIt(stage); Bug.SEAT -> LookStraight(stage); Bug.FRONT -> GoRound(stage); Bug.ROUND -> LeanIt(stage); Bug.LEVEL -> ShaveIt(stage); Bug.SAME -> UpTheCone(stage); Bug.FLAG -> HalfTurn(stage); else -> SeedDrop(stage) }

private fun dyeOf(b: Body): (Int) -> Color = when (b.form) { Form3.CONE -> { i -> Dye.can(1 - i) }; Form3.CAN -> { i -> Dye.can(i) }; Form3.BALL -> { _ -> Dye.can(1) }; else -> { i -> Dye.of(i) } }

/** The last question of a repair about a shape: said first, then opened. */
@Composable private fun LastShape(stage: Stage, light: Light, bug: String, b: Body, blade: Blade, sorts: List<Sort>, ask: String) { val s = remember { Soap(b, 28.0, stage.still, fixed = blade, dye = dyeOf(b), numbered = !b.form.round) }; val tiles = remember { sorts.shuffled(stage.rng).map { Shown(it, Outlines.plain(it), Outlines.read(it)) } }; var said by remember { mutableStateOf<Shown?>(null) }; val c = s.cut!!; val sounds = LocalSounds.current; val q = remember { Make.shape(b, blade, View3(28.0, Soap.REST)) }
    LaunchedEffect(s.ready) { if (s.ready) { if (said?.sort == c.sort) sounds.good() else sounds.thud() } }
    Place(if (said == null) ask else if (!s.ready) "Up it comes." else (if (said!!.sort == c.sort) "Yes, '${c.sort.a}'. " else "'${c.sort.a.cap()}', not ${said!!.sort.a}. ") + short(b, c), light, high = 94, pad = { if (said == null) OutlineRow(tiles, light) { o -> said = o; stage.answered(q, o.sort.word, guess = 1.0 / tiles.size, look = lookOf(s), stage = 1); s.openUp() } else if (s.ready) Go("Keep it", light) { stage.done(Keep.mend(bug)) } }) { SoapBench(s, light, still = stage.still) } }
private fun short(b: Body, c: Cut) = if (c.curves > 0) "Only the round skin was cut." else "The wire touched ${c.straight} faces."
/** The last question of a repair with a few answers to tap. */
@Composable private fun LastPick(stage: Stage, light: Light, bug: String, q: Q, ask: String, picks: List<Pair<String, String>>, onSaid: () -> Unit, ready: Boolean, after: String, scene: @Composable BoxWithConstraintsScope.() -> Unit) { var said by remember { mutableStateOf<String?>(null) }; val sounds = LocalSounds.current; LaunchedEffect(ready) { if (ready && said != null) { if (said == q.answer) sounds.good() else sounds.thud() } }; val mixed = remember { picks.shuffled(stage.rng) }
    Place(if (said == null) ask else if (!ready) "Let's see." else (if (said == q.answer) "Yes. " else "") + after, light, high = 74, pad = { if (said == null) Reach { for ((t, g) in mixed) Pick(t, light) { said = g; stage.answered(q, g, guess = 1.0 / picks.size, stage = q.stage); onSaid() } } else if (ready) Go("Keep it", light) { stage.done(Keep.mend(bug)) } }, scene = scene) }

// ------------------------------------------------ known-shape: open it

/** The same cone, cut two ways by one's own hand. */
@Composable private fun OpenIt(stage: Stage) { val light = Light.SOAP; var part by remember { mutableIntStateOf(0) }; if (part == 2) { LastShape(stage, light, Bug.KNOWN, Body(Form3.TENT, 6.0, 6.0), Blade.level(3.0), listOf(Sort.TRIANGLE, Sort.SQUARE, Sort.CIRCLE), "This tent is cut 'level'. Which is the new face, looked at straight?"); return }
    val b = remember { Body(Form3.CONE, 6.0, 8.0) }; val s = remember { Soap(b, 28.0, stage.still, dye = dyeOf(b), numbered = false) }; val c = s.cut; var tries by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current; LaunchedEffect(c) { if (c != null) s.openUp() }; val hit = c != null && c.sort == (if (part == 0) Sort.CIRCLE else Sort.TRIANGLE); LaunchedEffect(s.ready) { if (s.ready) { if (hit) sounds.good() else sounds.thud() } }
    val glow = if (s.step != Soap.Step.CUT || s.moving || part == 0 && tries == 0) emptyList() else if (part == 0) listOf(P(-1.5, 0.0), P(1.5, 0.0)) else listOf(P(0.0, 4.0), P(0.0, -4.0))
    val say = when { s.ready && hit -> if (part == 0) "A 'circle' was in there, and nothing pointed." else "Through the tip: a 'triangle'. The cut decides, not the name of the solid."; s.ready -> "'${c!!.sort.a.cap()}'. ${if (part == 0) "Pull it level this time." else "Go right through the tip this time."}"; c != null -> "Up it comes."; s.missed -> s.miss("the cone")
        s.marks -> if (s.first == null) "Tap where the wire goes 'in'." else "Now tap where it comes 'out'."; part == 0 -> "Cut this cone 'level', straight across. What was inside?"; else -> "The same cone again. Now cut it from the 'tip' straight down." }
    Place(say, light, high = 74, pad = { if (s.ready) { if (hit) Go("Go on", light) { part++; tries = 0; if (part == 1) s.mend(); stage.asked() } else Go("Mend it", light) { tries++; s.mend() } } else if (s.step == Soap.Step.CUT) Pick(if (s.marks) "Pull by hand" else "Tap marks instead", light) { s.useMarks(!s.marks) } }) { SoapBench(s, light, demo = part == 0 && tries == 0, glow = if (s.marks) emptyList() else glow, still = stage.still) } }

// ------------------------------------------------ from-my-seat: look at it straight

/** The eye climbs until it looks straight at the new face. */
@Composable private fun LookStraight(stage: Stage) { val light = Light.MINT; var part by remember { mutableIntStateOf(0) }; if (part == 1) { LastShape(stage, light, Bug.SEAT, Body(Form3.CAN, 5.0, 7.0), Blade.level(3.5), listOf(Sort.OVAL, Sort.CIRCLE, Sort.LONG), "This can is cut 'level'. Which is the new face, looked at straight?"); return }
    val b = remember { Body(Form3.CUBE, 5.0) }; val low = remember { Model(b.solid.split(Blade.level(2.5)).second!!) }; val face = remember { Cut(b, Blade.level(2.5)) }; var lift by remember { mutableDoubleStateOf(24.0) }; val turn = 28.0; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val top = lift >= 89.5; LaunchedEffect(top) { if (top) sounds.good() }
    fun to(v: Double) { val n = v.coerceIn(12.0, 90.0).let { if (it > 86) 90.0 else it }; if (n == 90.0 && lift < 90) buzz(); lift = n }
    val seat = Seat(turn, lift); val seen = face.sides.map { seat.flat(face.blade.lift(it.ps[0])) }; val lean = (0..3).maxOf { abs(angle(seen[(it + 3) % 4], seen[it], seen[(it + 1) % 4]) - 90) }
    Place(if (top) "A 'square'. Only your seat made it lean." else if (lift < 30) "From this seat the cut face 'leans'. Slide up to lift your eye above it." else "Look at its corners now. Go right up, until you look 'straight' at it.", light, high = 74, pad = { if (top) Go("Go on", light) { part = 1; stage.asked() } else Pick("Lift the eye", light) { to(lift + 22) } }) { val px = dp(1.dp); val s = constraints.box(); val set = rememberGeo(); val path = remember { Path() }
        Canvas(Modifier.fillMaxSize().testTag("eye").semantics { contentDescription = "Half a cube. From here its widest corner looks like ${Math.round(90 + lean)} degrees."; progressBarRangeInfo = ProgressBarRangeInfo(lift.toFloat(), 12f..90f); setProgress { to(it.toDouble()); true } }.fingerFor(top, onDown = { !top }, onMove = { _, by -> to(lift - by.y / px * 0.38) })) {
            val k = min(size.width * 0.60f / 7.1f, size.height * 0.62f / 7.1f); val c = Offset(size.width * 0.44f, size.height * 0.56f); val v = sight(turn, lift, V3(0.0, 0.0, 1.6), c, k); val g = v.at(V3.O); val ry = 4.6f * k * sin(lift * PI / 180).toFloat(); drawOval(Color(0x260D3A30), Offset(g.x - 4.6f * k, g.y - ry + 4 * px), Size(9.2f * k, 2 * ry + 4 * px)); model(v, low) { if (it > 5) Dye.SOAP else Dye.of(it) }
            path.run3(v, face.sides.map { face.blade.lift(it.ps[0]) }, true); drawPath(path, Dye.INK, style = Stroke(8 * px, join = StrokeJoin.Round)); drawPath(path, Dye.LINE, style = Stroke(4.6f * px, join = StrokeJoin.Round))
            // One corner says how it looks from here.
            val a = seen.indices.minBy { i -> seen[i].y }; fun at(i: Int) = v.at(face.blade.lift(face.sides[(i + 4) % 4].ps[0]))
                val o = at(a); val u = (at(a - 1) - o).let { it / it.getDistance() }; val w = (at(a + 1) - o).let { it / it.getDistance() }; val r = 24 * px; path.shape(listOf(o, o + u * r, o + w * r)); drawPath(path, light.hot.copy(alpha = 0.55f)); val deg = Math.round(angle(seen[(a + 3) % 4], seen[a], seen[(a + 1) % 4])); val m = o + (u + w).let { it / max(0.01f, it.getDistance()) } * (46 * px); geo(set, "$deg°", if (top) m else o + Offset(0f, -40 * px * sin(lift * PI / 180).toFloat() - 6 * px), display(20.sp, Dye.INK))
            // Where the eye is: an arc beside the block.
            val q = Offset(size.width - 86 * px, size.height * 0.30f); val rr = 58 * px; for (d in 0..90 step 6) { val t = d * PI / 180; drawCircle(light.ink.copy(alpha = 0.35f), 1.8f * px, q + Offset((cos(t) * rr).toFloat(), (-sin(t) * rr).toFloat())) }; val t = lift * PI / 180; val e = q + Offset((cos(t) * rr).toFloat(), (-sin(t) * rr).toFloat()); drawRect(Dye.of(2), q - Offset(11 * px, 0f), Size(22 * px, 9 * px)); drawLine(light.hot, e, q, 2 * px, pathEffect = dash(px)); drawOval(Color.White, e - Offset(15 * px, 9 * px), Size(30 * px, 18 * px)); drawOval(light.ink, e - Offset(15 * px, 9 * px), Size(30 * px, 18 * px), style = Stroke(2.4f * px)); drawCircle(light.ink, 5 * px, e) } } }

// ------------------------------------------------ front-lines-only: go round and tap each side

/** The wire is followed right round, and every side is tapped. */
@Composable private fun GoRound(stage: Stage) { val light = Light.PLUM; var part by remember { mutableIntStateOf(0) }; if (part == 1) { LastCount(stage); return }
    val cut = FIVED; val b = Slip.FIVE.body; val m = remember { Model(b.solid) }; val got = remember { mutableStateListOf<Int>() }; var turn by remember { mutableDoubleStateOf(remember0(cut)) }; var below by remember { mutableStateOf(false) }; val all = got.size == cut.sides.size; val sounds = LocalSounds.current; val buzz = rememberBuzz(); LaunchedEffect(all) { if (all) sounds.good() }; val lift = if (below) -30.0 else 24.0; val seat = Seat(turn, lift); val seen = cut.sides.count { seat.faces(b.solid, it.skin) }
    fun take(i: Int) { if (i !in got) { got += i; sounds.note(300.0 + 50 * got.size); buzz() } }
    val say = if (all) "'Five sides'. From one seat you never see them all." else if (got.isEmpty()) "From here you see $seen sides of this cut. 'Turn' the block and tap every one." else "'${got.size}' so far. ${if (seen > 0 && cut.sides.withIndex().none { (i, x) -> i !in got && seat.faces(b.solid, x.skin) }) "Turn on, and look below, till you are home." else "Any more here?"}"
    Place(say, light, high = 74, pad = { if (all) Go("Go on", light) { part = 1; stage.asked() } else Pick(if (below) "Look from above" else "Look from below", light) { below = !below } }) { val px = dp(1.dp); val s = constraints.box(); val set = rememberGeo(); val path = remember { Path() }; val c = Offset(s.width / 2, s.height * 0.44f); val k = min(s.width * 0.42f, s.height * 0.36f) / b.solid.reach.toFloat(); fun view() = sight(turn, lift, b.solid.middle, c, k)
        fun mid(i: Int) = cut.blade.lift(cut.sides[i].middle)
        Canvas(Modifier.fillMaxSize().testTag("faces").semantics { contentDescription = "A cube with a wire line round it. ${got.size} sides are counted." }.fingerFor(Unit, onDown = { true }, onMove = { _, by -> turn -= by.x / px * 0.6 }, onUp = { at, tapped -> if (tapped) { val v = view(); cut.sides.indices.filter { Seat(turn, lift).faces(b.solid, cut.sides[it].skin) }.minByOrNull { i -> val p = v.at(cut.blade.lift(cut.sides[i].ps[0])); val q = v.at(cut.blade.lift(cut.sides[i].ps[1])); val d = q - p; val t = (((at - p).x * d.x + (at - p).y * d.y) / d.getDistanceSquared()).coerceIn(0f, 1f); (at - p - d * t).getDistance() }?.let { i -> if ((v.at(mid(i)) - at).getDistance() < 70 * px) take(i) } } })) { val v = view()
            val g = c + Offset(0f, k * b.solid.reach.toFloat() * 1.12f); drawOval(Color(0x44000000), Offset(g.x - 80 * px, g.y - 9 * px), Size(160 * px, 20 * px)); model(v, m) { androidx.compose.ui.graphics.lerp(Dye.of(it), Color.White, 0.30f) }
            for ((i, x) in cut.sides.withIndex()) if (seat.faces(b.solid, x.skin)) { val p = v.at(cut.blade.lift(x.ps[0])); val q = v.at(cut.blade.lift(x.ps[1])); drawLine(Color.White, p, q, 9 * px, StrokeCap.Round); drawLine(Dye.LINE, p, q, 5.4f * px, StrokeCap.Round); val n = got.indexOf(i); if (n >= 0) badge(set, (p + q) / 2f, "${n + 1}", Dye.INK, px) }
            val gap = 44 * px; for (i in 0 until maxOf(got.size, 1)) if (i < got.size) { val o = Offset(size.width / 2 + (i - (got.size - 1) / 2f) * gap, size.height - 30 * px); badge(set, o, "${i + 1}", Dye.of(cut.sides[got[i]].skin), px * 1.25f) } }
        val y = c.y + k * b.solid.reach.toFloat(); Arrow(Offset(34 * px, y), true, light) { turn += 60 }; Arrow(Offset(s.width - 34 * px, y), false, light) { turn -= 60 }
        val v = view(); for (i in cut.sides.indices) if (i !in got && seat.faces(b.solid, cut.sides[i].skin)) QuietSpot("Side on face ${cut.sides[i].skin + 1}", v.at(mid(i)), 40.dp) { take(i) } } }
/** A place to begin from which some sides are hidden. */
private fun remember0(c: Cut): Double = (0 until 24).map { it * 15.0 + 8 }.maxBy { t -> val s = Seat(t, 24.0); val v = c.sides.filter { s.faces(c.solid, it.skin) }.map { s.flat(c.blade.lift(it.ps[0])) far s.flat(c.blade.lift(it.ps[1])) }
    // Two or three of the five in sight, and none of them only a sliver.
    if (v.size !in 2..3) -1.0 else v.min() + 0.2 * v.size }
@Composable private fun LastCount(stage: Stage) { val light = Light.PLUM; val b = remember { Body(Form3.BOX, 6.0, 4.5, 5.0) }; val bl = remember { Make.way(b, Sort.SIX)!! }; val c = remember { Cut(b, bl) }; val from = remember { (0 until 24).map { it * 15.0 + 10 }.minBy { t -> abs(Make.front(c, View3(t, Soap.REST)) - 3) } }; val s = remember { Soap(b, from, stage.still, fixed = bl) }; var said by remember { mutableStateOf<Int?>(null) }; val sounds = LocalSounds.current; val n = c.straight; LaunchedEffect(s.ready) { if (s.ready) { if (said == n) sounds.good() else sounds.thud() } }
    Place(if (said == null) "Now this box. How many 'sides' will the cut have? You may turn it." else if (!s.ready) "Up it comes." else (if (said == n) "Yes, '$n sides'. " else "'$n sides', not $said. ") + "The hidden ones count too.", light, high = 74, pad = { if (said == null) Counts(3..8, null, "sides", light) { k -> if (said == null) { said = k; val v = View3(s.turn, s.lift); stage.answered(Make.count(b, bl, v), "$k", look = lookOf(s), stage = 2); s.openUp() } } else if (s.ready) Go("Keep it", light) { stage.done(Keep.mend(Bug.FRONT)) } }) { SoapBench(s, light, still = stage.still) } }

// ------------------------------------------------ round-is-round: lean the blade

/** A blade through a can, and beside it the face it would open, changing as it leans. */
@Composable private fun LeanIt(stage: Stage) { val light = Light.KITCHEN; val b = remember { Body(Form3.CAN, 5.0, 9.0) }; var part by remember { mutableIntStateOf(0) }; if (part == 1) { val l = 38 * PI / 180; LastShape(stage, light, Bug.ROUND, Body(Form3.CAN, 5.0, 8.0), remember { Blade(V3(0.0, 0.0, 4.0), V3(-sin(l), 0.0, cos(l))) }, listOf(Sort.CIRCLE, Sort.OVAL, Sort.LONG), "The wire goes through on a 'slant'. Which is the new face?"); return }
    var lean by remember { mutableDoubleStateOf(0.0) }; var most by remember { mutableDoubleStateOf(0.0) }; val m = remember { Model(b.solid) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val far = most >= 40; LaunchedEffect(far) { if (far) sounds.good() }
    // What the finger has done is kept apart from where the blade settles, or a slow finger would be pulled back to level for ever.
    var raw by remember { mutableDoubleStateOf(0.0) }; fun to(v: Double) { raw = v.coerceIn(0.0, 50.0); val n = if (raw < 2.5) 0.0 else raw; if (n == 0.0 && lean != 0.0) buzz(); lean = n; most = max(most, n) }
    val r = lean * PI / 180; val blade = Blade(V3(0.0, 0.0, 4.5), V3(-sin(r), 0.0, cos(r))); val long = 5 / cos(r)
    Place(if (far) "An 'oval': still 5 cm one way, but longer the other way." else if (lean < 4) "A level blade opens a 'circle'. Now slide up and down to 'lean' it." else "See the new face grow 'longer'? Lean it more.", light, high = 74, pad = { if (far) Go("Go on", light) { part = 1; stage.asked() } else Pick("Lean it more", light) { to(lean + 14) } }) { val px = dp(1.dp); val set = rememberGeo(); val path = remember { Path() }
        Canvas(Modifier.fillMaxSize().testTag("blade").semantics { contentDescription = "A can and a blade that leans ${Math.round(lean)} degrees. The new face is 5 centimetres wide and ${num(long)} long."; progressBarRangeInfo = ProgressBarRangeInfo(lean.toFloat(), 0f..50f); setProgress { to(it.toDouble()); true } }.fingerFor(Unit, onDown = { true }, onMove = { _, by -> to(raw - by.y / px * 0.35) })) {
            val k = min(size.width * 0.44f / 7.6f, size.height * 0.56f / 11f); val c = Offset(size.width * 0.5f, size.height * 0.33f); val v = sight(0.0, 12.0, V3(0.0, 0.0, 4.5), c, k); val g = v.at(V3.O); drawOval(Color(0x303A2000), Offset(g.x - 3.4f * k, g.y - 0.8f * k), Size(6.8f * k, 1.9f * k)); model(v, m, ink = light.ink) { if (it == 1) Color(0xFFE9A23B) else Color(0xFFF6C877) }
            val cut = Cut(b, blade); path.run3(v, cut.face.map(blade::lift), true); drawPath(path, Dye.SOAP.copy(alpha = 0.65f)); drawPath(path, Color.White, style = Stroke(6 * px)); drawPath(path, Dye.LINE, style = Stroke(3.4f * px))
            // The knife itself, thin, seen along its edge.
            val d = V3(cos(r), 0.0, sin(r)); val mid = V3(0.0, 0.0, 4.5); val e = v.at(mid + d * (long / 2 + 1.7)); val f = v.at(mid - d * (long / 2 + 0.6)); drawLine(Color(0xFF6B7682), v.at(mid + d * (long / 2)), e, 5 * px, StrokeCap.Round); drawLine(Color(0xFF6B7682), v.at(mid - d * (long / 2)), f, 5 * px, StrokeCap.Round); val h = (e - f) / (e - f).getDistance(); drawLine(Color(0xFF4A2413), e, e + h * (26 * px), 13 * px, StrokeCap.Round)
            // What it would open, looked at straight.
            val box = Rect(14 * px, size.height * 0.64f, size.width - 14 * px, size.height - 4 * px); paper(box, px, Color(0xFFFFFBEF)); val kk = min(box.width * 0.62f / 7.9f, box.height * 0.62f / 5f); val o = box.center - Offset(0f, 8 * px); val w = (long / 2 * kk).toFloat(); val t = 2.5f * kk; drawOval(Color(0xFFFFE6B0), o - Offset(w, t), Size(2 * w, 2 * t)); drawOval(Dye.LINE, o - Offset(w, t), Size(2 * w, 2 * t), style = Stroke(3.6f * px)); // Each measure beside the way it runs: along below, across at the side.
            val u = Offset(0f, 4 * px); val q = Offset(4 * px, 0f); val y = o.y + t + 9 * px; val x = o.x + w + 11 * px
            drawLine(light.ink, Offset(o.x - w, y), Offset(o.x + w, y), 2 * px); for (e in listOf(Offset(o.x - w, y), Offset(o.x + w, y))) drawLine(light.ink, e - u, e + u, 2 * px); drawLine(light.ink, Offset(x, o.y - t), Offset(x, o.y + t), 2 * px); for (e in listOf(Offset(x, o.y - t), Offset(x, o.y + t))) drawLine(light.ink, e - q, e + q, 2 * px)
            geo(set, "${num(long)} cm", Offset(o.x, box.bottom - 12 * px), display(19.sp, light.ink)); geo(set, "5 cm", Offset(x + 31 * px, o.y), display(19.sp, light.ink)) } } }

// ------------------------------------------------ no-slants: a corner comes off

@Composable private fun ShaveIt(stage: Stage) { val light = Light.SOAP; val s = remember { Soap(Body(Form3.CUBE, 5.0), 30.0, stage.still) }; var tries by remember { mutableIntStateOf(0) }; val c = s.cut; val met = c != null && Aim.THREE.met(c); val sounds = LocalSounds.current; LaunchedEffect(c) { if (c != null) s.openUp() }; LaunchedEffect(s.ready) { if (s.ready) { if (met) sounds.good() else sounds.thud() } }; var part by remember { mutableIntStateOf(0) }
    if (part == 1) { val b = Body(Form3.CUBE, 5.0); val q = remember { Make.canIt(b, Sort.FIVE) }; val w = remember { Soap(b, 30.0, stage.still, fixed = Make.way(b, Sort.FIVE)!!) }; val plain = remember { Soap(b, 30.0, stage.still) }; var said by remember { mutableStateOf(false) }
        LastPick(stage, light, Bug.LEVEL, q, "Could one straight cut of this cube open 'five' sides?", listOf("It can be done" to "yes", "Never" to "never"), { said = true; w.openUp() }, w.ready, "On a 'slant' it can: '5 faces, 5 sides'.") { SoapBench(if (said) w else plain, light, locked = true, still = stage.still) }; return }
    val help = remember(s.turn, s.step, s.moving, tries) { if (s.step != Soap.Step.CUT || s.moving) emptyList() else Aim.marks(s, Aim.THREE).orEmpty() }
    val say = when { s.ready && met -> "A corner is off: 'three' sides. A wire may go on any slant."; s.ready -> "'${c!!.sum}'. For a corner, begin on top and leave by the side."; c != null -> "Up it comes."; s.missed -> s.miss("the soap"); s.marks -> if (s.first == null) "Tap where the wire goes 'in'." else "Now tap where it comes 'out'."; help.isEmpty() -> "Turn the block a little."; else -> "Pull the wire through the two marks, on a 'slant'." }
    Place(say, light, high = 74, pad = { if (s.ready) { if (met) Go("Go on", light) { part = 1; stage.asked() } else Go("Mend it", light) { tries++; s.mend() } } else if (s.step == Soap.Step.CUT) Pick(if (s.marks) "Pull by hand" else "Tap marks instead", light) { s.useMarks(!s.marks) } }) { SoapBench(s, light, glow = help, still = stage.still) } }

// ------------------------------------------------ never-shrinks: up the cone

/** A wire goes up a cone and leaves a slice at every centimetre. */
@Composable private fun UpTheCone(stage: Stage) { val light = Light.KITCHEN; var part by remember { mutableIntStateOf(0) }; val b = remember { Body(Form3.CONE, 8.0, 8.0) }; val m = remember { Model(b.solid) }; var z by remember { mutableDoubleStateOf(0.0) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); var most by remember { mutableDoubleStateOf(0.0) }; val top = most >= 6; LaunchedEffect(top) { if (top) sounds.good() }
    if (part == 1) { val b2 = remember { Body(Form3.CONE, 12.0, 14.0) }; val q = remember { Make.width(b2, 7.0, true) }; var said by remember { mutableStateOf(false) }; val run = rememberRun(if (said) 1 else null, stage.still, 1000); val m2 = remember { Model(b2.solid) }; val halves = remember { b2.solid.split(Blade.level(7.0)).let { (x, y) -> Model(x!!) to Model(y!!) } }
        LastPick(stage, light, Bug.SAME, q, "Cut 'half-way up'. How wide is the new face?", listOf("12 cm" to "12", "6 cm" to "6", "3 cm" to "3"), { said = true }, run.value >= 1f, "Half the height is left, so half the width: '6 cm'.") { val set = rememberGeo(); val path = remember { Path() }; Canvas(Modifier.fillMaxSize().semantics { contentDescription = "A cone, 12 centimetres wide and 14 tall, cut level 7 centimetres up." }) { sized(b2, m2, halves, Rig.STAY, 7.0, set, path, light, 1.dp.toPx(), run.value, "6") } }; return }
    fun to(v: Double) { val n = Math.round(v.coerceIn(0.0, 7.0) * 2) / 2.0; if (n != z) { z = n; most = max(most, n); buzz() } }; val w = widthAt(b, z)
    Place(if (top) "Every centimetre up, the cut is '1 cm' narrower, right up to the tip." else if (z == 0.0) "Down here a cut is '8 cm' wide. Slide the wire 'up' the cone." else "'${num(z)} cm' up, the cut is '${num(w)} cm' wide. Go on up.", light, high = 74, pad = { if (top) Go("Go on", light) { part = 1; stage.asked() } else Pick("Up 1 cm", light) { to(z + 1) } }) { val px = dp(1.dp); val s = constraints.box(); val set = rememberGeo(); val path = remember { Path() }; val k = min(s.width * 0.54f / 8.4f, s.height * 0.74f / 9.4f)
        Canvas(Modifier.fillMaxSize().testTag("cone").semantics { contentDescription = "A cone, 8 centimetres wide and 8 tall. The wire is ${num(z)} up, and the cut there is ${num(w)} wide."; progressBarRangeInfo = ProgressBarRangeInfo(z.toFloat(), 0f..7f); setProgress { to(it.toDouble()); true } }.fingerFor(Unit, onDown = { true }, onMove = { at, _ -> val base = s.height * 0.52f + 4 * k * 0.97f; to((base - at.y) / (k * 0.97)) })) {
            val v = sight(0.0, 14.0, V3(0.0, 0.0, 4.0), Offset(size.width * 0.40f, size.height * 0.52f), k); val g = v.at(V3.O); drawOval(Color(0x303A2000), Offset(g.x - 4.6f * k, g.y - 1.1f * k), Size(9.2f * k, 2.5f * k)); model(v, m, see = 0.35f, ink = light.ink.copy(alpha = 0.6f)) { Color(0xFFE9A23B) }
            for (i in 0..most.toInt()) { val bl = Blade.level(i.toDouble()); val f = (if (i == 0) org.navgurukul.geometry.core.geo.regular(72, P.O, 4.0).map { V3(it.x, it.y, 0.0) } else Cut(b, bl).face.map(bl::lift)); path.run3(v, f, true); drawPath(path, Color(0xFFFFF3D6)); drawPath(path, Color(0xFF9A4A12), style = Stroke(2.4f * px)) }
            // The wire, with its width carried down to a ruler at the foot.
            val here = V3(0.0, 0.0, z); val a = v.at(here - V3.X * (w / 2)); val e = v.at(here + V3.X * (w / 2)); path.run3(v, List(72) { V3(cos(it * PI / 36) * w / 2, sin(it * PI / 36) * w / 2, z) }, true); drawPath(path, Dye.LINE.copy(alpha = 0.18f)); drawPath(path, Dye.LINE, style = Stroke(4 * px)); wire(a - Offset(30 * px, 0f), e + Offset(30 * px, 0f), px); drawLine(Dye.LINE, a, e, 3.4f * px, StrokeCap.Round); val o = Offset(min(e.x + 86 * px, size.width - 44 * px), a.y); drawRoundRect(Color.White, o - Offset(40 * px, 16 * px), Size(80 * px, 32 * px), androidx.compose.ui.geometry.CornerRadius(14 * px)); geo(set, "${num(w)} cm", o, display(20.sp, light.hot)) } } }

// ------------------------------------------------ flag-is-all: half a turn

/** Half a turn, and the flag stands on the other side of its pencil. */
@Composable private fun HalfTurn(stage: Stage) { val light = Light.DESK; var part by remember { mutableIntStateOf(0) }; if (part == 1) { LastSpin(stage, Bug.FLAG, Flag.rect(5.0, 4.0), Task.What.WIDE, "This flag is 5 cm wide. How wide is the solid it 'sweeps'?", listOf("5 cm" to "5", "10 cm" to "10", "15 cm" to "15"), "5 cm on 'each' side of the pencil: '10 cm'."); return }
    var turned by remember { mutableDoubleStateOf(0.0) }; val flag = remember { Flag.rect(4.0, 5.0) }; val sounds = LocalSounds.current; val half = turned >= 180; LaunchedEffect(half) { if (half) sounds.good() }; val lathe = remember { Lathe(flag.ps) }; val full = rememberRun(if (half) 1 else null, stage.still, 900, 700)
    var goal by remember { mutableDoubleStateOf(0.0) }; val stir = goal > turned; rememberFrames(on = stir) { dt -> turned = min(goal, turned + dt * 200) }; fun by(d: Double) { if (stage.still) turned = min(180.0, turned + d) else goal = min(180.0, max(goal, turned) + d) }
    Place(if (half) "Now it stands on the 'other' side. 4 cm here and 4 cm there: '8 cm'." else if (turned == 0.0) "The flag reaches '4 cm' out. Rub it just 'half a turn'." else "Go on, until it points the other way.", light, high = 74, pad = { if (half) Go("Go on", light) { part = 1; stage.asked() } else Pick("Turn it a little", light) { by(60.0) } }) { val px = dp(1.dp); val set = rememberGeo(); val path = remember { Path() }
        Canvas(Modifier.fillMaxSize().testTag("half").semantics { contentDescription = "A flag on a pencil, turned ${Math.round(turned)} degrees. It reaches 4 centimetres out." }.fingerFor(Unit, onDown = { !half }, onMove = { _, by -> turned = min(180.0, turned + abs(by.x) / px * 0.7); goal = turned })) { val k = min(size.width * 0.82f / 9f, size.height * 0.66f / 8.5f); val v = sight(0.0, 16.0, V3(0.0, 0.0, 2.6), Offset(size.width / 2, size.height * 0.46f), k); val g = v.at(V3(0.0, 0.0, -0.9)); drawOval(Color(0x2235090F), Offset(g.x - 4 * k, g.y - 1.1f * k), Size(8 * k, 2.2f * k))
            fun f(d: Double) = listOf(P(0, 0), P(4, 0), P(4, 5), P(0, 5)).map { p -> v.at(V3(p.x * cos(d * PI / 180), -p.x * sin(d * PI / 180), p.y)) }
            if (full.value > 0f) lathe.draw(this, v, Color(0xFF6A5AE0), DESKINK, 0.30f * full.value, 1.8f)
            path.shape(f(0.0)); drawPath(path, Color.White.copy(alpha = 0.4f)); drawPath(path, DESKINK.copy(alpha = 0.55f), style = Stroke(2 * px, pathEffect = dash(px))); var d = 8.0; while (d < turned) { path.shape(f(d)); drawPath(path, Color(0xFF6A5AE0).copy(alpha = 0.10f)); d += 8 }
            val a = v.at(V3(0.0, 0.0, -0.9)); val b = v.at(V3(0.0, 0.0, 6.4)); drawRect(Color(0xFFFFC72E), Offset(a.x - 6 * px, b.y + 14 * px), Size(12 * px, a.y - b.y - 14 * px)); drawRect(Color(0xFFDE9A12), Offset(a.x + 2 * px, b.y + 14 * px), Size(4 * px, a.y - b.y - 14 * px)); path.rewind(); path.moveTo(a.x - 6 * px, b.y + 14 * px); path.lineTo(a.x, b.y); path.lineTo(a.x + 6 * px, b.y + 14 * px); path.close(); drawPath(path, Color(0xFFF2D2A2)); drawCircle(DESKINK, 2 * px, b + Offset(0f, 2 * px))
            path.shape(f(turned)); drawPath(path, Color(0xFFFFFBF0)); drawPath(path, DESKINK, style = Stroke(2.8f * px, join = StrokeJoin.Round))
            val y = a.y + 30 * px; fun ruler(x0: Float, x1: Float, t: String) { drawLine(light.hot, Offset(x0, y), Offset(x1, y), 3.4f * px, StrokeCap.Round); for (x in listOf(x0, x1)) drawLine(light.hot, Offset(x, y - 8 * px), Offset(x, y + 8 * px), 3 * px, StrokeCap.Round); geo(set, t, Offset((x0 + x1) / 2, y + 18 * px), display(20.sp, light.ink)) }; ruler(a.x, a.x + 4 * k, "4 cm"); if (half) ruler(a.x - 4 * k, a.x, "4 cm") } } }
/** The last question about a flag. */
@Composable private fun LastSpin(stage: Stage, bug: String, flag: Flag, what: Task.What, ask: String, picks: List<Pair<String, String>>, after: String) { val light = Light.DESK; val p = remember { Pencil(flag, stage.still) }; val q = remember { Make.spin(flag, what) }; LaunchedEffect(p.whole) { if (p.whole && flag.gap > 0) p.fromTop(true) }; val ready = p.whole && !p.moving
    LastPick(stage, light, bug, q, ask, picks, { p.twirl() }, ready, after) { PencilDesk(p, rubs = false) { l, v -> if (ready && what == Task.What.WIDE) across(this, l, v, flag.across, flag, light) } } }

// ------------------------------------------------ gap-filled: a seed falls through

@Composable private fun SeedDrop(stage: Stage) { val light = Light.DESK; var part by remember { mutableIntStateOf(0) }; if (part == 1) { LastSpin(stage, Bug.GAP, Flag.rect(2.0, 4.0, 2.0), Task.What.WHICH, "Now this flag, '2 cm' off the pencil. What will it sweep?", listOf("A full can" to "a full can", "A can with a hole" to "a can with a hole"), "A 'hole' again: 2 cm on each side of the pencil."); return }
    val flag = remember { Flag.rect(2.6, 4.5, 1.4) }; val p = remember { Pencil(flag, stage.still) }; var drop by remember { mutableIntStateOf(0) }; val fall = rememberRun(if (drop > 0) drop else null, stage.still, 900); val fell = drop > 0 && fall.value >= 1f; val sounds = LocalSounds.current; LaunchedEffect(fell) { if (fell) sounds.good() }; val made = p.whole && !p.moving; val hole = remember { Path() }
    Place(if (fell) "It fell right through. Where no paper passes, the solid is 'empty'." else if (drop > 0) "There it goes." else if (!p.whole) (if (p.swept == 0.0) "Threads hold this flag off the pencil. 'Rub' the pencil once round." else "Keep rubbing, once all the way round.") else if (!made) "Round it goes." else if (!p.top) "Is the middle full? Look from the 'top'." else "Now drop a 'seed' in beside the pencil.", light, high = 74, pad = { if (fell) Go("Go on", light) { part = 1; stage.asked() } else if (!p.whole) Pick("Rub it for me", light) { p.twirl() } else if (made && !p.top) Go("Look from the top", light) { p.fromTop(true) } else if (made && drop == 0) Go("Drop a seed", light) { drop++ } }) {
        PencilDesk(p, rubs = drop == 0, sizes = false) { l, v -> if (drop > 0) { val t = fall.value; val away = V3(v.toward.x, v.toward.y, 0.0).unit * -1.0; val r = away * 0.62 + V3(-away.y, away.x, 0.0) * -0.62; val z = mix(8.0, -0.9, (t * t).toDouble())
            fun seed() { val o = v.at(r + V3.Z * z); drawOval(Color(0xFF2B5C12), o - Offset(7.5f * l.px, 9.5f * l.px), Size(15 * l.px, 19 * l.px)); drawOval(Color(0xFF7CC043), o - Offset(5.5f * l.px, 7.5f * l.px), Size(11 * l.px, 15 * l.px)); drawOval(Color(0xFFE4FBC4), o - Offset(3 * l.px, 5 * l.px), Size(4 * l.px, 6 * l.px)) }
            // Below the rim it is seen only through the hole, so the ring hides the rest of it.
            if (z > flag.tall) seed() else { hole.run3(v, List(60) { V3(cos(it * PI / 30) * flag.gap, sin(it * PI / 30) * flag.gap, flag.tall) }, true); clipPath(hole) { drawOval(Color(0x5535090F), v.at(r + V3.Z * -0.9) - Offset(9 * l.px, 5 * l.px), Size(18 * l.px, 12 * l.px)); seed() } } } } } }
