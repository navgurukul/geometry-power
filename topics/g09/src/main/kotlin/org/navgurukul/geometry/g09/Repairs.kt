package org.navgurukul.geometry.g09

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

// One small scene for each wrong rule, made so that the rule fails under the finger. Then one fresh question that the rule would get wrong.

@Composable internal fun RepairView(stage: Stage, bug: String) { var asking by remember { mutableStateOf(false) }; val q = remember { Make.against(bug, stage.rng) }; val on = { asking = true }
    if (asking) AskView(stage, q, "Done") { stage.done(Keep.from(q)) }
    else when (bug) { Bug.FLAT -> NoInside(stage, on); Bug.FIRST -> SameSticks(stage, on); Bug.STEP -> StepsSay(stage, on); Bug.NEAR -> TooNear(stage, on); Bug.BETWEEN -> LowRoof(stage, on); Bug.NEXT -> WhichGrows(stage, on)
        Bug.MATCH -> Lifted(stage, listOf(6, 12, 9), "No two of these are 'alike'. Lift the two tips: can they close?", "They meet! Nothing has to 'match', only the longest must be beaten.", on)
        else -> Lifted(stage, listOf(4, 4, 11), "Will 'any' three sticks close? Try to bring these two tips together.", "At best, lying flat, 3 is still 'missing'. So not any three will close.", on) } }

/** Two tips to lift: they meet, or they never do. */
@Composable private fun Lifted(stage: Stage, t: List<Int>, ask: String, end: String, onDone: () -> Unit) { val s = remember { Swing(t) }; var tried by remember { mutableStateOf(false) }; val done = if (s.lay.closes) s.joined else tried && s.goal == null
    // Once both have been swung and let go, they fall back to where their tips are nearest, so the picture shows what is said.
    LaunchedEffect(s.tries) { if (!s.lay.closes && !tried && s.liftedL && s.liftedR) { tried = true; s.flat() } }
    Place(if (done) end else if (s.liftedL || s.liftedR) (if (s.lay.closes) "Keep going, until the tips 'touch'." else "They are ${num(s.apart)} apart. Can you get them any 'nearer'?") else ask, Hue.floor, light = true, high = pad(1), pad = { if (done) { Sum(check(t), true); Go("Try one", onClick = onDone) } else Tab(if (s.up) "Lay them flat" else "Lift both") { s.lift() } }) { SwingBench(s, stage) } }

/** Flat has no inside: the long stick is shortened until a goat could stand in there. */
@Composable private fun NoInside(stage: Stage, onDone: () -> Unit) { var c by remember { mutableFloatStateOf(10f) }; val a = 4.0; val b = 6.0; val open = c < 9.25f; var been by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val set = rememberGeo(); LaunchedEffect(open) { if (open && !been) { been = true; sounds.good() } }
    Place(if (been) "Now there is an 'inside'. At 10 there was none: flat is no triangle." else if (c < 9.99f) "It lifts a little. Go on until the goat fits in." else "Is there room for the goat 'inside'? Make the long stick shorter.", Hue.kitchen, high = pad(1), pad = { Sum(if (c > 9.99f) "4 + 6 = 10" else "4 + 6 > ${num(c.toDouble())}"); Bar { Step("−", "Long stick shorter", c > 8.01f) { c = max(8f, c - 0.5f) }; if (been) Go("Try one", onClick = onDone); Step("+", "Long stick longer", c < 9.99f) { c = min(10f, c + 0.5f) } } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val k = min((w - 60 * d) / 10, (h - 90 * d) / 4); val o = Offset((w - 10 * k) / 2, h * 0.68f); val e = o + Offset(c * k, 0f)
        Canvas(Modifier.fillMaxSize().testTag("shorten").semantics { contentDescription = "Sticks of 4 and 6 on a long stick of ${num(c.toDouble())}." }.finger(onDown = { (it - e).getDistance() < 60 * d }, onMove = { p, _ -> val v = ((p.x - o.x) / k).coerceIn(8f, 10f); c = if (v > 9.94f) 10f else v })) { val u = density; val lay = Lay(c.toDouble(), a, b); val top = if (lay.closes) lay.top else P(a, 0.0); val t = o + Offset((top.x * k).toFloat(), -(top.y * k).toFloat()); drawLine(Color(0x55A08050), Offset(0f, o.y + 16 * u), Offset(w, o.y + 16 * u), 2 * u); if (c < 9.99f) drawPath(pathOf(listOf(o, e, t)), Hue.brass.copy(alpha = 0.3f))
            val room = Yards.room(4.0, 6.0, c.toDouble()) * k; val fits = room > 24 * u; if (fits) goat(o + Offset(((a + c - b) / 2 * k).toFloat(), -8 * u), min((room * 1.5).toFloat(), 90 * u), Mood.PENNED, 0f) else goat(Offset(w - 62 * u, o.y + 16 * u + min(84 * u, h - o.y - 22 * u)), min(76 * u, h - o.y - 30 * u), Mood.WAITING, 0f, -1f)
            stick(o, e, Woods.tomato, 19 * u, u); stick(o, t, Woods.teal, 12 * u, u); stick(e, t, Woods.brass, 12 * u, u); for (p in listOf(o, t)) pin(p, u); grip(e, u, Hue.tomatoDeep); stamp(set, "4", (o + t) / 2f + Offset(-6 * u, -25 * u), u); stamp(set, "6", (e + t) / 2f + Offset(6 * u, -25 * u), u); stamp(set, num(c.toDouble()), (o + e) / 2f + Offset(0f, 27 * u), u) }
        QuietSpot("End of the long stick", e) { c = max(8f, c - 0.5f) } } }

/** The same three sticks in another order: the first check changes its mind, the sticks don't. */
@Composable private fun SameSticks(stage: Stage, onDone: () -> Unit) { val t = listOf(9, 2, 4); val orders = listOf(listOf(0, 1, 2), listOf(1, 2, 0), listOf(2, 0, 1)); var at by remember { mutableIntStateOf(0) }; var seen by remember { mutableIntStateOf(1) }; var lay by remember { mutableStateOf(false) }; val g by rememberRun(at, stage.still, 700); val fall by rememberRun(lay, stage.still, 2200, lay); val set = rememberGeo(); val now = orders[at]; val was = orders[(at + 2) % 3]; val v = now.map { t[it] }; val ok = v[0] + v[1] > v[2]; val sounds = LocalSounds.current
    Place(if (lay) "One check is enough: do the two 'short' ones beat the 'longest'?" else if (seen >= 2) "Same sticks, another order, another answer! Which check 'counts'?" else "The first two beat the third. Put the 'same' sticks in another order.", Hue.kitchen, high = pad(1), pad = { if (lay) { Sum("2 + 4 < 9"); Go("Try one", onClick = onDone) } else { Sum("${v[0]} + ${v[1]} ${if (ok) ">" else "<"} ${v[2]}"); Bar { Tab("Another order") { at = (at + 1) % 3; seen++; sounds.pop() }; if (seen >= 2) Go("Lay them down") { lay = true } } } }) {
        Canvas(Modifier.fillMaxSize().testTag("order").semantics { contentDescription = if (lay) "2 and 4 laid along the 9 leave a gap of 3." else "Sticks in the order ${v.joinToString(", ")}." }) { val u = density; if (lay) laying(set, Seat(t.map { it.toDouble() }, Rect(Offset.Zero, size), u, 4.0, 30f), fall, u) else { val k = min((size.width - 60 * u) / 9, 30 * u); val row = min(72 * u, size.height / 3.6f); val y = size.height / 2 - row; val e = ease(g); for (i in 0..2) { val a = if (seen == 1) i.toFloat() else was.indexOf(i).toFloat(); val b = now.indexOf(i).toFloat(); val p = Offset(size.width / 2, y + row * mix(a, b, e)); val l = t[i] * k; stick(p - Offset(l / 2, 0f), p + Offset(l / 2, 0f), Woods.three[i], 16 * u, u); stamp(set, "${t[i]}", if (l > 70 * u) p else p + Offset(l / 2 + 24 * u, 0f), u) }; if (g >= 1f) for (i in 0..1) stamp(set, if (i == 0) "+" else if (ok) ">" else "<", Offset(26 * u, y + row * (i + 0.5f)), u, Hue.tomatoDeep, Color.Transparent, 26f) } } } }

/** Big steps that close beside small steps that don't. */
@Composable private fun StepsSay(stage: Stage, onDone: () -> Unit) { val sets = listOf(listOf(6, 9, 12), listOf(2, 3, 5)); val laid = remember { mutableStateListOf<Int>() }; val gs = List(2) { val g by rememberRun(it in laid, stage.still, 2300, it in laid); g }; val set = rememberGeo(); val done = laid.size == 2 && gs.all { it >= 1f }; val sounds = LocalSounds.current
    Place(if (done) "Big steps closed, small steps fell 'flat'. So steps tell you nothing." else if (laid.isEmpty()) "One set goes up in 'big' steps, one in small. Tap each to lay it down." else "Now the other set.", Hue.kitchen, high = pad(1), pad = { if (done) { Bar { for (t in sets) Sum(check(t)) }; Go("Try one", onClick = onDone) } }) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); fun tap(i: Int) { if (i !in laid) { laid += i; sounds.pop() } }
        // One scale for both sets, so big steps look big beside small ones.
        val one = Seat(sets[0].map { it.toDouble() }, Rect(0f, 0f, w, h * 0.56f), d, 0.0, 24f).k / d
        Canvas(Modifier.fillMaxSize().testTag("steps").semantics { contentDescription = "Two sets: 6, 9, 12 and 2, 3, 5." }.finger(onDown = { true }, onUp = { p, tapped -> if (tapped) tap(if (p.y < h * 0.56f) 0 else 1) })) { val u = density; drawLine(Hue.pale.copy(alpha = 0.4f), Offset(24 * u, h * 0.56f), Offset(w - 24 * u, h * 0.56f), 1.4f * u, pathEffect = dots(5 * u, 5 * u)); for (i in 0..1) { val r = if (i == 0) Rect(0f, 0f, w, h * 0.56f) else Rect(0f, h * 0.56f, w, h); val t = sets[i]; if (i in laid) laying(set, Seat(t.map { it.toDouble() }, r, u, 0.0, one), gs[i], u) else { val f = min((w - 110 * u) / 12, h * 0.44f / 5); val row = r.height / 3.6f; for (j in 0..2) { val a = Offset(30 * u, r.center.y + (j - 1) * row); val b = a + Offset(t[j] * f, 0f); stick(a, b, Woods.three[j], 13 * u, u); stamp(set, "${t[j]}", b + Offset(24 * u, 0f), u); if (j > 0) stamp(set, "+${t[j] - t[j - 1]}", Offset(w - 32 * u, r.center.y + (j - 1.5f) * row), u, Hue.tomatoDeep, Color.Transparent, 15f) } } } }
        for (i in 0..1) QuietSpot("Set ${sets[i].joinToString(", ")}", Offset(w / 2, h * (if (i == 0) 0.28f else 0.78f))) { tap(i) } } }

/** An arm of 9 and 6 cannot fold its hand nearer than 3. */
@Composable private fun TooNear(stage: Stage, onDone: () -> Unit) { val arm = remember { Arm(9, 6, 9.5, 60.0) }; val ball = remember { listOf(Ball(2, P.polar(2.0, 200.0), MARBLES[0])) }; val hit = ball[0].missed
    Place(if (hit) "Even folded 'shut', the hand is 3 away. So the third side must beat 3." else "Can the third side be very 'short'? Pull the hand in to the marble.", Hue.kitchen, high = pad(1), pad = { if (hit) { Sum("9 − 6 = 3"); Go("Try one", onClick = onDone) } }) { Table(arm, stage, ball, Show(tape = true, fill = true), 17, seat = Offset(0.5f, 0.56f), zoom = 1.5f) } }

/** Two poles as a roof. Its feet may stand further apart than either pole is long. */
@Composable private fun LowRoof(stage: Stage, onDone: () -> Unit) { var x by remember { mutableFloatStateOf(8f) }; val low = x > 9.4f; var been by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; LaunchedEffect(x >= 12.4f) { if (x >= 12.4f && !been) { been = true; sounds.good() } }; val set = rememberGeo(); val sky = remember { Brush.verticalGradient(listOf(Color(0xFFCDE6F2), Color(0xFFF4E9CF))) }
    Place(if (been) "A 'low' roof is still a roof, with feet wider apart than either pole." else if (low) "Wider than the longest pole, and it still 'stands'. Open it more!" else "Can the feet of this roof stand 'more' than 9 apart? Pull the right one.", sky, high = pad(1), pad = { if (been) Sum("6 + 9 > ${num(x.toDouble())}"); Bar { Step("−1", "Feet one nearer", x > 4f) { x = max(3.6f, kotlin.math.ceil(x - 1.001f)) }; if (been) Go("Try one", onClick = onDone); Step("+1", "Feet one further apart", x < 14f) { x = min(14.4f, kotlin.math.floor(x + 1.001f)) } } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val s = Strip(Rect(8 * d, h - 46 * d, w - 8 * d, h - 10 * d), 16, d); val k = min(s.step, (h - 110 * d) / 9); val y = h - 62 * d; val x0 = s.x(0.0); val foot = Offset(x0 + x * k, y)
        Canvas(Modifier.fillMaxSize().testTag("roof").semantics { contentDescription = "Two poles of 9 and 6 joined at the top. Their feet are ${num(x.toDouble())} apart." }.finger(onDown = { (it - foot).getDistance() < 70 * d }, onMove = { p, _ -> x = ((p.x - x0) / k).coerceIn(3.4f, 14.6f).let { v -> if (abs(v - Math.round(v)) < 0.12f) Math.round(v).toFloat() else v } })) { val u = density; drawRect(Color(0xFFD9B77E), Offset(0f, y + 7 * u), Size(w, h - y)); val t = triangle(6.0, 9.0, x.toDouble())[2]; val a = Offset(x0, y); val top = a + Offset((t.x * k).toFloat(), -(t.y * k).toFloat()); drawPath(pathOf(listOf(a, foot, top)), Color(0x66FFF3D0)); stick(a, top, Woods.teal, 14 * u, u); stick(foot, top, Woods.brass, 14 * u, u); pin(top, u, 8f); drawCircle(Hue.ink, 5 * u, a); grip(foot, u, Hue.tomatoDeep); val m = (a + foot + top) / 3f; length(set, "9", a, top, u, (a + top) / 2f - m); length(set, "6", foot, top, u, (foot + top) / 2f - m); strip(s, set, u); if (k == s.step) band(s, 0.0, x.toDouble(), u, ends = false); if (k != s.step) stamp(set, num(x.toDouble()), (a + foot) / 2f + Offset(0f, 22 * u), u) }
        QuietSpot("Right foot", foot) { x = min(14f, x + 1) } } }

/** As the elbow opens, only the side it faces grows. */
@Composable private fun WhichGrows(stage: Stage, onDone: () -> Unit) { val arm = remember { Arm(8, 5, 4.4, 300.0) }; var open by remember { mutableStateOf(false) }; val wide = arm.r > 11.4; LaunchedEffect(wide) { if (wide) open = true }
    Place(if (open) "Only the side it 'faces' grew. The two beside it are still 8 and 5." else "'Open' the elbow: pull the hand out. Which side grows?", Hue.kitchen, high = pad(1), pad = { if (open) Sum("widest corner ↔ longest side"); Bar { Step("−1", "Tape one shorter", arm.r > arm.lo + 0.01) { arm.long(kotlin.math.ceil(arm.r - 1 - 1e-6)) }; if (open) Go("Try one", onClick = onDone); Step("+1", "Tape one longer", arm.r < arm.hi - 0.01) { arm.long(kotlin.math.floor(arm.r + 1 + 1e-6)) } } }) { Table(arm, stage, emptyList(), Show(tape = true, fill = true, crown = open, snap = true), 15, seat = Offset(0.27f, 0.2f), zoom = 1.7f) } }
