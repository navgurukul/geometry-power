package org.navgurukul.geometry.g38

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// Proof of learning: a ground nobody has shown, or a box blown up into a ball. No rolling, no trails, no hints. The truth is shown when all is said.

@Composable internal fun Proof(stage: Stage) = if (remember { stage.rng.nextBoolean() }) ThirdGround(stage) else BlownBox(stage)

/** The third ground: a step goes to any of the eight squares round you, so far is the larger of across and up. */
internal object Eight { fun far(a: P, b: P) = max(abs(a.x - b.x), abs(a.y - b.y)).roundToInt(); private val all = (-3..3).flatMap { x -> (-3..3).map { y -> P(x, y) } }
    fun ring(r: Int) = all.filter { far(P.O, it) == r }.toSet(); fun round(r: Int) = all.filter { it.len.roundToInt() == r }.toSet(); fun streets(r: Int) = all.filter { Town.far(P.O, it).roundToInt() == r }.toSet()
    const val RIGHT = "the 16"
    /** A set of squares in words that say which rule it came from. */
    fun name(s: Set<P>): String { val t = ring(2); return when (s) { t -> RIGHT; round(2) -> "a round ring"; streets(2) -> "2 by street"; else -> "${s.count { it in t }} of the 16" + s.count { it !in t }.let { if (it == 0) "" else " and $it others" } } }
    val STEPS = Q(Make.FAR, 0.5, "4", mapOf(Bug.CROW to "5"), Task.Far(3, 4, 1, 1, "", false), 3, 0.05)
    val RING = Q(Make.RING, 0.55, RIGHT, mapOf(Bug.RING to "a round ring"), Task.Ring(2, emptyList()), 3, 0.01)
    val DETOUR = Q(Make.STANDS, 0.5, Make.STAND, mapOf(Bug.FALLS to Make.FALL), Task.Stands(Fact.DETOUR, Ground.TOWN, true), 3, 0.5) }

@Composable private fun ThirdGround(stage: Stage) { var step by remember { stage.asked(); mutableIntStateOf(0) }; var steps by remember { mutableStateOf("") }; var picks by remember { mutableStateOf(setOf<P>()) }; var never by remember { mutableStateOf<Boolean?>(null) }; val sound = LocalSounds.current; val truth = step - 3; val run = rememberRun(if (step >= 3) step else null, stage.still, 1300)
    fun end(b: Boolean) { never = b; val s = if (b) Make.STAND else Make.FALL; stage.answered(Eight.DETOUR, s, b, guess = 0.5, stage = 3); step = 3; if (steps == "4" && picks == Eight.ring(2) && b) sound.good() else sound.thud() }
    Place(Airs.tiles, when (step) { 0 -> "One step goes to any of the '8 squares' round you. How few to the flag?"; 1 -> "Same ground. Mark 'every' square that is exactly '2 steps' away."; 2 -> "Can going round by some 'other' square ever 'save' you steps here?"
        3 -> "'4 steps': a slanting step goes across and up at once."; 4 -> "'16' squares: a ring here is a 'square' ring."; else -> "'Never'. A way round is still a way, and none beats the shortest." }, when (step) { 0 -> ""; 1 -> "${picks.size} marked."; 2 -> ""; 3 -> if (steps == "4") "As you said." else "You said $steps."; 4 -> if (picks == Eight.ring(2)) "As you marked." else Eight.name(picks).let { if (it.startsWith("a ")) "You marked $it." else if (it == "2 by street") "You marked those 2 blocks away by street." else "You marked $it." }; else -> if (never == true) "By this one it took 6, as you said." else "You said it can, but here it took '6'." }, high = if (step == 0) 188 else 86, pad = { when (step) {
            0 -> Digits(steps, "steps", "That's it", { steps = it }) { stage.answered(Eight.STEPS, "${steps.toInt()}", steps.toInt() == 4, guess = 0.05, stage = 3); steps = "${steps.toInt()}"; step = 1 }; 1 -> Go("Those are all", picks.isNotEmpty()) { val n = Eight.name(picks); stage.answered(Eight.RING, n, n == Eight.RIGHT, guess = 0.01, stage = 3); step = 2 }
            2 -> Keys { Go("It can save steps") { end(false) }; Go("It never can") { end(true) } }; 5 -> Go("Finish") { stage.done(Keepsake("On any ground, first find out what 'far' means there. Then a ring is all that is equally far.".replace("'", ""), "", "Where a step may slant, 3 across and 4 up is 4 steps, and a ring has 16 squares.")) }; else -> Go("Go on", run.value >= 1f) { step++ } } }) {
        Squares(if (step == 0 || step == 3 || step == 2 || step == 5) P(1.5, 2.0) else P.O, if (step == 0 || step == 3 || step == 2 || step == 5) P(3, 4) else null, if (step == 1 || step == 4) picks else emptySet(), if (step == 3) run.value else if (step == 5) 1f else 0f, if (step == 4) Eight.ring(2) else null, step == 1, round = if (step == 5) run.value else 0f, about = step < 2) { p -> picks = if (p in picks) picks - p else picks + p; sound.pop() } } }

/** The floor of squares, from above. */
@Composable private fun BoxWithConstraintsScope.Squares(mid: P, goal: P?, picks: Set<P>, walk: Float, truth: Set<P>?, live: Boolean, round: Float = 0f, /** Shows the squares that one step reaches. */ about: Boolean = false, onTap: (P) -> Unit) { val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val wide = if (goal != null) 6 else 7; val tall = 7; val s = min(w * 0.94f / wide, h * 0.97f / tall); val plot = remember(mid, s, w, h) { flat(Size(w, h), mid, s) }; val set = rememberGeo()
    Canvas(Modifier.fillMaxSize().testTag("squares").semantics { contentDescription = "A floor of squares with a friend on one of them. ${picks.size} are marked." }.fingerFor(live, { live }, onUp = { o, tapped -> val p = whole(plot.back(o)); if (live && tapped && abs(p.x) <= 3 && abs(p.y) <= 3 && p.len > 0.5) onTap(p) })) { val g = 1.5.dp.toPx(); val xs = if (goal != null) -1..4 else -3..3; val ys = if (goal != null) -1..5 else -3..3
        for (x in xs) for (y in ys) { val p = P(x, y); val o = plot.at(p) - Offset(s / 2 - g, s / 2 - g); val yes = p in picks; val right = truth != null && p in truth; drawRoundRect(if (yes) Color(0xFFC257A0) else if ((x + y) % 2 == 0) Color(0xFFFFFFFF) else Color(0xFFFFEBCB), o, Size(s - 2 * g, s - 2 * g), CornerRadius(5.dp.toPx())); if (right) drawRoundRect(Color(0xFF8E2C6B), o, Size(s - 2 * g, s - 2 * g), CornerRadius(5.dp.toPx()), style = Stroke(4.dp.toPx())); if (yes) { val c = plot.at(p); val k = s * 0.16f; if (truth == null || right) { drawLine(Color.White, c + Offset(-k, 0f), c + Offset(-k * 0.2f, k * 0.8f), 3.dp.toPx(), StrokeCap.Round); drawLine(Color.White, c + Offset(-k * 0.2f, k * 0.8f), c + Offset(k, -k * 0.7f), 3.dp.toPx(), StrokeCap.Round) } else plate(set, "${Eight.far(P.O, p)}", c, 15f) } }
        if (about) for (x in -1..1) for (y in -1..1) if (x != 0 || y != 0) { val u = plot.at(P.O); val e = plot.at(P(x, y)); val d = (e - u) / (e - u).getDistance(); drawLine(PAINT2, u + d * (s * 0.42f), e, 2.5.dp.toPx(), StrokeCap.Round); drawCircle(PAINT2, 4.5.dp.toPx(), e) }
        if (goal != null) { val ps = listOf(P.O, P(1, 1), P(2, 2), P(3, 3), P(3, 4)); val m = walk * 4; for (i in 0 until 4) if (m > i) { val a = plot.at(ps[i]); val b = plot.at(ps[i + 1]); drawLine(PAINT, a, a + (b - a) * (m - i).coerceAtMost(1f), 5.dp.toPx(), StrokeCap.Round) }; if (walk > 0) for (i in 1..4) if (m >= i) drawCircle(PAINT, 6.dp.toPx(), plot.at(ps[i])); val far = listOf(P.O, P(0, 1), P(0, 2), P(0, 3), P(1, 4), P(2, 4), P(3, 4)); val z = round * 6; for (i in 0 until 6) if (z > i) { val a = plot.at(far[i]); val b = plot.at(far[i + 1]); drawLine(PAINT2, a, a + (b - a) * (z - i).coerceAtMost(1f), 5.dp.toPx(), StrokeCap.Round) }; for (i in 1..5) if (z >= i) drawCircle(PAINT2, 6.dp.toPx(), plot.at(far[i])); if (round >= 1f) { plate(set, "4", plot.at(P(2.6, 2.0)), 18f); plate(set, "6", plot.at(P(0.6, 3.6)) - Offset(0f, 14.dp.toPx()), 18f) }; post(plot.at(goal) + Offset(0f, 10.dp.toPx()), Color(0xFF8E2C6B), 1.1f) }; person(plot.at(P.O), Color(0xFF8E2C6B), 1.1f) }
    if (live) for (x in -3..3) for (y in -3..3) if (x != 0 || y != 0) QuietSpot("Square ${name(P(x, y))}${if (P(x, y) in picks) ", marked" else ""}", plot.at(P(x, y)), 40.dp) { onTap(P(x, y)) } }

// ---------------------------------------------------------------- a rubber box blown up into a ball

internal object Box8 { val CORNER = Q(Make.COVER, 0.55, "120", emptyMap(), Task.Cover(6, false), 3, 0.05); val FOUR = Q(Make.COVER, 0.6, "480", mapOf(Bug.TOTAL to "360"), Task.Cover(6, false), 3, 0.03); val HALF = Q(Make.COVER, 0.6, "240", mapOf(Bug.TOTAL to "180"), Task.Cover(12, false), 3, 0.03); val ALL = listOf(CORNER, FOUR, HALF)
    val ps = listOf(-1, 1).flatMap { x -> listOf(-1, 1).flatMap { y -> listOf(-1, 1).map { z -> V3(x, y, z) } } }; val edges = ps.indices.flatMap { i -> ps.indices.filter { it > i && (ps[i] - ps[it]).len < 2.1 }.map { i to it } } }

@Composable private fun BlownBox(stage: Stage) { var step by remember { mutableIntStateOf(-1) }; val said = remember { mutableStateOf(listOf<String>()) }; var v by remember { mutableStateOf("") }; val sound = LocalSounds.current; var air by remember { mutableFloatStateOf(0f) }; var auto by remember { mutableStateOf(false) }; rememberFrames(auto) { dt -> if (auto) { air = if (stage.still) 1f else (air + dt / 1.6f).coerceAtMost(1f); if (air >= 1f) auto = false } }
    fun say() { val s = "${v.toInt()}"; val q = Box8.ALL[step]; stage.answered(q, s, s == q.answer, guess = q.luck, stage = 3); said.value += s; v = ""; step++; if (step == 3) if (said.value == Box8.ALL.map { it.answer }) sound.good() else sound.thud() }; val t = step - 3
    Place(Airs.tiles, when (step) { -1 -> if (air < 1f) "A cube of rubber, with six square faces. Blow it up into a 'ball'." else "Now its faces are six equal 'patches' on a ball."; 0 -> "Three equal patches meet at each point. How big is 'one' corner?"; 1 -> "And the 'four' corners of one patch together?"; 2 -> "Now cut a patch across. What do the 'three' corners of a half total?"
        3 -> "Three alike fill 360° round a point: '120°' each."; 4 -> "4 × 120° = '480°'. On a flat floor it would be 360°."; else -> "The cut halves two of them: 60° + 60° + 120° = '240°'." }, if (t >= 0) said.value[t].let { if (it == Box8.ALL[t].answer) "As you said." else "You said $it°." } else "", high = if (step in 0..2) 188 else 86, pad = { when (step) { -1 -> if (air < 1f) Go("Blow it up", !auto) { auto = true } else Go("Go on") { step = 0; stage.asked() }; 0, 1, 2 -> Digits(v, "°", "That's it", { v = it }) { say() }; 5 -> Go("Finish") { stage.done(Keepsake("Squares on a ball are not flat squares: their corners open.", "3 corners fill 360° → 120° each", "Six patches from a cube: 4 × 120° = 480°, and half a patch has 240°.")) }; else -> Go("Go on") { step++ } } }) { Blown(air, step, t >= 0) } }

@Composable private fun BoxWithConstraintsScope.Blown(air: Float, step: Int, told: Boolean) { val aim = remember { Aim.HOME.go(38.0, 0.0).go(0.0, 28.0).go(90.0, 24.0) }; val set = rememberGeo(); val front = listOf(V3(-1, -1, 1), V3(1, -1, 1), V3(1, 1, 1), V3(-1, 1, 1))
    val orb = remember { Orb(1, Skins.rubber).also { it.aim = Aim(aim.right, aim.up, aim.out) } }; val near = remember { listOf(-1, 1).flatMap { x -> listOf(-1, 1).flatMap { y -> listOf(-1, 1).map { z -> V3(x, y, z).unit } } }.maxBy { it dot aim.out } }
    /** The six faces, those that look away first: colour, middle, and the four corners in turn. */
    val faces = remember { val cols = listOf(Color(0xFFF0805A), Color(0xFFFFC765), Color(0xFFE86FA6)); listOf(Triple(V3.X, V3.Y, V3.Z), Triple(V3.Y, V3.Z, V3.X), Triple(V3.Z, V3.X, V3.Y)).flatMapIndexed { k, (n, u, w) -> listOf(-1.0, 1.0).map { s -> Triple(cols[k], n * s, listOf(-1 to -1, 1 to -1, 1 to 1, -1 to 1).map { (i, j) -> n * s + u * (i * s) + w * j.toDouble() }) } }.sortedBy { it.second dot aim.out } }
    val skin = remember { Path() }; val rims = remember { Path() }; val edge = remember { Color(0xFF3D2410) }
    Canvas(Modifier.fillMaxSize().testTag("box").semantics { contentDescription = if (air < 0.5f) "A cube of rubber" else "A ball covered by six equal patches with four corners each" }) { val r = min(size.width, size.height) * 0.42f; val c = center; orb.c = c; orb.r = r; val blow = part(air, 0f, 1f).toDouble(); fun at(p: V3): Offset { val q = p * 0.62 + (p.unit - p * 0.62) * blow; return Offset(c.x + (q dot aim.right).toFloat() * r, c.y - (q dot aim.up).toFloat() * r) }
        drawOval(Color(0x26402000), Offset(c.x - r * 0.8f, c.y + r * 0.92f), Size(r * 1.6f, r * 0.26f))
        if (air < 1f) { rims.rewind(); val n = 12; for ((col, _, q) in faces) { skin.rewind(); fun p(i: Int, j: Int) = at(q[0] + (q[1] - q[0]) * (i / n.toDouble()) + (q[3] - q[0]) * (j / n.toDouble()))
                for (i in 0 until n) for (j in 0 until n) { val a = p(i, j); val b = p(i + 1, j); val d = p(i + 1, j + 1); val e = p(i, j + 1); if ((d.x - a.x) * (e.y - b.y) - (d.y - a.y) * (e.x - b.x) >= 0) continue; skin.moveTo(a.x, a.y); skin.lineTo(b.x, b.y); skin.lineTo(d.x, d.y); skin.lineTo(e.x, e.y); skin.close()
                    fun rim(x: Offset, y: Offset) { rims.moveTo(x.x, x.y); rims.lineTo(y.x, y.y) }; if (j == 0) rim(a, b); if (i == n - 1) rim(b, d); if (j == n - 1) rim(d, e); if (i == 0) rim(e, a) }; drawPath(skin, col); drawPath(skin, col, style = Stroke(1.5f)) }; drawPath(rims, edge, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round)) }
        // As a ball: each patch as far as it can be seen. The one round the very back is laid under all the others.
        else with(orb) { drawCircle(faces[0].first, r, c); for ((col, _, q) in faces.drop(1)) fill(q.map { it.unit }, col); for ((i, j) in Box8.edges) between(Box8.ps[i].unit, Box8.ps[j].unit, edge, 3f, behind = 0f); drawCircle(Color.White.copy(alpha = 0.2f), r * 0.3f, c - Offset(r * 0.42f, r * 0.46f)); drawCircle(edge, r, c, style = Stroke(3.dp.toPx()))
            val us = front.map { it.unit }; val m = (us[0] + us[1] + us[2] + us[3]).unit; if (step == 2 || step == 5) between(us[0], us[2], INK, 4f, behind = 0f); fun size(v: V3, to: V3, text: String, by: Double) = plate(set, text, at(Ball.on(v, Ball.ahead(v, to)!!, by)), 16f)
            if (told) when (step) { 3 -> for ((_, n, q) in faces) if (q.any { (it.unit - near).len < 0.01 }) size(near, n, "120°", 21.0); 4 -> for (u in us) size(u, m, "120°", 17.0); else -> { size(us[1], m, "120°", 17.0); for ((i, j) in listOf(0 to 2, 2 to 0)) { val a = Ball.ahead(us[i], us[j])!!; val b = Ball.ahead(us[i], us[1])!!; plate(set, "60°", at(Ball.on(us[i], (a + b).unit, 24.0)), 15f) } } }
            else if (step in 0..2) for (v in if (step == 0) listOf(near) else if (step == 1) us else us.take(3)) { drawCircle(INK, 7.dp.toPx(), at(v)); drawCircle(GOLD, 4.5.dp.toPx(), at(v)) } } } }
