package org.navgurukul.geometry.g11

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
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
import org.navgurukul.geometry.core.geo.Kind
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.QuietSpot

import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.square
import org.navgurukul.geometry.kit.tall
import kotlin.math.abs
import kotlin.math.roundToInt

/** Does it hold where there is no stick, no streamer and no mark? One of three places nobody has met before. */
@Composable internal fun Proof(stage: Stage) { val which = remember { place(stage.rng) }; when (which) { 0 -> Zub(stage); 1 -> Tape(stage); else -> BreakTheClaim(stage) } }
internal fun place(rng: kotlin.random.Random) = rng.nextInt(3)

// ---- a word from another town ----

private object Town { val ground = Color(0xFFFFE3D1); val ink = Color(0xFF26213F); val glow = Color(0xFFB02A4C); val sign = Color(0xFF1F6F8B); val signDark = Color(0xFF134A5E); val main = Color(0xFFB02A4C) }
/** Zubs on a board of 5 by 5 pegs that are no rectangle. */
internal const val ZUBS = 1080
/** A zub has at least two square corners: whole-number test for a loop on the pegs. */
internal fun zub(q: List<Pegs.Peg>) = Pegs.good(q) && Pegs.square(q).size >= 2
@Composable private fun Zub(stage: Stage) { var step by remember { mutableIntStateOf(0) }; val said = remember { mutableStateListOf<String>() }; var q by remember { mutableStateOf(ODD.random(stage.rng)) }; var moved by remember { mutableStateOf(false) }; val sound = LocalSounds.current; val board = step == 2 || step == 3; LaunchedEffect(step) { stage.asked() }
    fun tell(p: Told, given: String, guess: Double, look: Look? = null) { stage.answered(p, given, guess = guess, stage = 3, look = look); said += given; step++ }
    val ok = zub(q) && Kind.RECTANGLE !in Pegs.names(q)
    val task = when (step) { 0 -> "Is a 'square' a 'zub'?"; 1 -> "Is 'every' zub a 'rectangle'?"; 2 -> "Make a zub that is 'no' rectangle, or say there is none."; else -> if (said[2] == "fits") "Two square corners, and 'no rectangle': one of $ZUBS on this board." else "This one has two square corners, and is no rectangle." }
    Bay(if (step == 0) "In one town they have a word of their own. $task" else task, if (step == 3) "A square has four, so it is a zub too." else "", ground = if (board) Brass.ground else Town.ground, ink = if (board) Brass.ink else Town.ink, glow = if (board) Brass.glow else Town.glow, pad = { when (step) {
        0 -> { val p = Told(Fam.EVERY, 0.45, "yes", mapOf(Bug.EXCLUDE to "no")); Side { Pick("Yes") { tell(p, "yes", 0.5) }; Pick("No") { tell(p, "no", 0.5) } } }
        1 -> { val p = Told(Fam.EVERY, 0.5, "no", mapOf(Bug.REVERSE to "yes")); Side { Pick("Yes, every one") { tell(p, "yes", 0.5) }; Pick("No, not every one") { tell(p, "no", 0.5) } } }
        2 -> { val p = Told(Fam.MAKE, 0.55, "fits", mapOf(Bug.REVERSE to "none")); Side { Pick("There is none") { tell(p, "none", 0.3); q = "00011210".chunked(2).map { Pegs.Peg(it[0] - '0', it[1] - '0') } } }; MainButton("This one", { if (ok) sound.good(); val given = if (ok) "fits" else if (zub(q)) "rectangle" else "no zub"; val l = Look.of(q.map { it.p }); if (!ok) q = "00011210".chunked(2).map { Pegs.Peg(it[0] - '0', it[1] - '0') }; tell(p, given, 0.0, l) }, color = Brass.main, enabled = moved) }
        else -> MainButton("Done", { stage.done() }, color = Brass.main) } }) {
        if (board) PegBoard(q, Modifier.sheet(), live = step == 2, marks = step == 3) { q = it; moved = true }
        BoxWithConstraints(if (board) Modifier.tall(58, 1.1f) else Modifier.tall(230, 1.3f)) { Canvas(Modifier.fillMaxSize()) { if (!board) for (x in listOf(0.18f, 0.82f)) { drawLine(Town.signDark, Offset(size.width * x, size.height * 0.6f), Offset(size.width * x, size.height), 11.dp.toPx(), StrokeCap.Round) }; val h = if (board) size.height else size.height * 0.78f; drawRoundRect(Town.signDark, Offset(0f, 5.dp.toPx()), Size(size.width, h - 5.dp.toPx()), CornerRadius(18.dp.toPx())); drawRoundRect(Town.sign, Offset.Zero, Size(size.width, h - 5.dp.toPx()), CornerRadius(18.dp.toPx())); drawRoundRect(Color.White.copy(alpha = 0.8f), Offset(6.dp.toPx(), 6.dp.toPx()), Size(size.width - 12.dp.toPx(), h - 17.dp.toPx()), CornerRadius(13.dp.toPx()), style = Stroke(2.dp.toPx())) }
            val h = if (board) maxHeight else maxHeight * 0.78f; androidx.compose.foundation.layout.Column(Modifier.fillMaxWidth().height(h), androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp, androidx.compose.ui.Alignment.CenterVertically), androidx.compose.ui.Alignment.CenterHorizontally) { if (!board) Say("zub", style = sans(38.sp, Color.White, FontWeight.Bold, TextAlign.Center)); Say(if (board) "zub: at least two square corners" else "any four-sided shape with at least two square corners", Modifier.fillMaxWidth(0.88f), sans(if (board) 17.sp else 20.sp, Color.White, FontWeight.SemiBold, TextAlign.Center), Color(0xFFFFE08A)) } } } }

// ---- a frame and a tape ----

/** A door frame as it was nailed together: sides 200 and 90, leaning by [lean] degrees. */
internal class Frame(val lean: Double) { val q = leaning(90 - lean); private val m = (0..3).map { mid(q[it], q[(it + 1) % 4]) }
    /** The nails a tape can hang on: four corners, then the middles of the four sides. */
    val nails = q + m
    fun cm(a: Int, b: Int) = (nails[a] far nails[b]).roundToInt()
    val diagonals get() = cm(0, 2) to cm(1, 3)
    val box get() = diagonals.first == diagonals.second
    /** What two lengths can tell whoever compares them. TELLS: they match when the frame stands straight, and only then. ALWAYS: they match however it leans. FIXED: neither changes with the lean. LONE: one of them does, but has nothing here to be matched with. */
    enum class Pair2 { TELLS, ALWAYS, FIXED, LONE }
    companion object { val LEANS = listOf(1.0, -1.0, 1.5); private val straight by lazy { Frame(0.0) }; private val leant by lazy { LEANS.map { Frame(it) } }
        private fun moves(p: Pair<Int, Int>) = leant.any { abs((it.nails[p.first] far it.nails[p.second]) - (straight.nails[p.first] far straight.nails[p.second])) > 1e-6 }
        fun tells(p: Pair<Int, Int>, q: Pair<Int, Int>): Pair2 { fun like(f: Frame) = abs((f.nails[p.first] far f.nails[p.second]) - (f.nails[q.first] far f.nails[q.second])) < 1e-6
            return if (!moves(p) && !moves(q)) Pair2.FIXED else if (!like(straight)) Pair2.LONE else if (leant.all(::like)) Pair2.ALWAYS else Pair2.TELLS } } }
private object Yard { val ground = Color(0xFFD5E3EA); val ink = Color(0xFF1C2B36); val glow = Color(0xFFB23A12); val wood = Color(0xFFB9854E); val woodDark = Color(0xFF6E4520); val woodLight = Color(0xFFDDB27C); val tape = Color(0xFFFFD21F); val tapeDark = Color(0xFF7A5B00); val main = Color(0xFFB23A12) }
@Composable private fun Tape(stage: Stage) { val f = remember { Frame(listOf(0.0, 1.0, -1.0, 1.5).random(stage.rng)) }; var got by remember { mutableStateOf(listOf<Pair<Int, Int>>()) }; var from by remember { mutableIntStateOf(-1) }; var finger by remember { mutableStateOf<Offset?>(null) }; var said by remember { mutableStateOf("") }; val set = rememberGeo(); val buzz = rememberBuzz(); val sound = LocalSounds.current; LaunchedEffect(got.size >= 2) { stage.asked() }
    fun cross(p: Pair<Int, Int>) = setOf(p.first, p.second).let { it == setOf(0, 2) || it == setOf(1, 3) }
    val truth = if (f.box) "rectangle" else "parallelogram"; val settled = got.size >= 2
    fun lay(a: Int, b: Int) { if (a == b || settled || got.any { setOf(it.first, it.second) == setOf(a, b) }) return; got = got + (a to b); buzz(); sound.pop(); if (got.size == 2) { val t = Frame.tells(got[0], got[1])
        // Two that match only when it stands straight settle it, be they the diagonals or not. One slanting length alone would do too for whoever can work it out, so that is not told as wrong.
        if (t == Frame.Pair2.TELLS || t == Frame.Pair2.FIXED) stage.answered(Told(Fam.MUST, 0.6, "two that tell"), if (t == Frame.Pair2.TELLS) "two that tell" else "two that never change", guess = 0.1, stage = 3); stage.asked() } }
    val tells = if (settled) Frame.tells(got[0], got[1]) else null; val own = tells == Frame.Pair2.TELLS; val both = got.all(::cross); val shown = if (settled && !own) listOf(0 to 2, 1 to 3) else got; val (d1, d2) = shown.map { f.cm(it.first, it.second) }.let { (it.getOrNull(0) ?: 0) to (it.getOrNull(1) ?: 0) }
    val task = if (said.isNotEmpty()) (if (f.box) "Opposite sides equal, 'and' ${if (both || !own) "equal diagonals" else "these two equal"}: it must be a 'rectangle'." else "${if (both || !own) "The diagonals" else "These two"} differ, so it is a 'parallelogram' and no 'rectangle'.") else if (!settled) "Its sides are 200, 90, 200 and 90 cm. Is this frame a 'rectangle'?" else if (own) "$d1 and $d2 cm. So what is this frame?" else "The 'diagonals' are $d1 and $d2 cm. So what is this frame?"
    Bay(task, if (said.isNotEmpty()) (if (f.box) "" else "It leans by ${"${abs(f.lean)}".removeSuffix(".0")}°, too little for any eye.") else if (settled) when (tells) { Frame.Pair2.FIXED -> "Yours stay the same, however it leans."; Frame.Pair2.ALWAYS -> "Yours match, however it leans."; Frame.Pair2.LONE -> "Yours have nothing to be matched with."; else -> "" } else if (got.isEmpty()) "Stretch the tape twice, nail to nail." else "Stretch it once more.", ground = Yard.ground, ink = Yard.ink, glow = Yard.glow, low = 160, pad = { if (said.isNotEmpty()) MainButton("Done", { stage.done() }, color = Yard.main) else if (settled) { val p = Told(Fam.MUST, 0.55, truth); fun say(x: String) { said = x; if (x == truth) sound.good(); stage.answered(p, x, guess = 0.33, stage = 3) }; Side { Pick("A 'rectangle'") { say("rectangle") }; Pick("A 'parallelogram', but no rectangle") { say("parallelogram") }; Pick("Nobody can tell") { say("nobody") } } } }) {
        BoxWithConstraints(Modifier.tall(330, 1.25f)) { val box = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); val d = LocalDensity.current; val plot = remember(box) { Plot.fit(Span(P(-85, -112), P(85, 112)), box, 0f) }; val at = f.nails.map(plot::at)
            fun nail(o: Offset): Int = at.indices.minBy { (at[it] - o).getDistance() }.takeIf { (at[it] - o).getDistance() < 30 * d.density } ?: -1
            Canvas(Modifier.fillMaxSize().testTag("frame").semantics { contentDescription = "A door frame with nails at its corners and in the middle of each side" }.finger(
                onDown = { o -> val n = nail(o); if (settled || n < 0) false else { if (from >= 0 && from != n) { lay(from, n); from = -1; false } else { from = n; finger = o; true } } }, onMove = { o, _ -> finger = o }, onUp = { o, tapped -> finger = null; if (!tapped) { val n = nail(o); if (n >= 0 && from >= 0 && n != from) lay(from, n); from = -1 } })) {
                val o = f.q.map(plot::at); val w = 15.dp.toPx(); drawPath(outline(o.map { it + Offset(3f, 9f) }), Color.Black.copy(alpha = 0.12f), style = Stroke(w, join = StrokeJoin.Miter)); drawPath(outline(o), Yard.woodDark, style = Stroke(w, join = StrokeJoin.Miter)); drawPath(outline(o), Yard.wood, style = Stroke(w * 0.8f, join = StrokeJoin.Miter)); drawPath(outline(o), Yard.woodLight, style = Stroke(w * 0.14f, join = StrokeJoin.Miter))
                for ((a, b) in shown) (if (at[a].y > at[b].y) at[a] to at[b] else at[b] to at[a]).let { (p, q) -> tape(set, p, q, "${f.cm(a, b)}", if (a to b == shown[0]) 0.3f else 0.7f) }; val g = finger; if (from >= 0 && g != null) { val n = nail(g); tape(set, at[from], if (n >= 0 && n != from) at[n] else g, if (n >= 0 && n != from) "${f.cm(from, n)}" else "", 0.5f) }
                for ((i, n) in at.withIndex()) { drawCircle(Color.White.copy(alpha = if (i == from) 0.95f else 0.6f), (if (i == from) 13 else 9).dp.toPx(), n); drawCircle(Color(0xFF3C4A55), 5.5.dp.toPx(), n); drawCircle(Color.White, 1.8.dp.toPx(), n - Offset(1.5.dp.toPx(), 1.5.dp.toPx())) } }
            if (!settled) for ((i, n) in at.withIndex()) QuietSpot("nail ${i + 1}" + (if (i < 4) ", a corner" else ", the middle of a side") + if (i == from) ", the tape hangs here" else "", n) { if (from >= 0 && from != i) { lay(from, i); from = -1 } else from = i } } } }
private fun DrawScope.tape(set: GeoSetter, a: Offset, b: Offset, cm: String, where: Float) { drawLine(Color.Black.copy(alpha = 0.18f), a + Offset(1f, 6f), b + Offset(1f, 6f), 8.dp.toPx()); drawLine(Yard.tapeDark, a, b, 8.dp.toPx()); drawLine(Yard.tape, a, b, 6.dp.toPx()); val l = (b - a).getDistance(); if (l < 1) return; val u = (b - a) / l; val n = Offset(-u.y, u.x); var x = 0f; var i = 0; while (x < l) { val p = a + u * x; drawLine(Yard.tapeDark, p - n * 3.dp.toPx(), p - n * (if (i % 5 == 0) -2f else 0.5f).dp.toPx(), 1.2.dp.toPx()); x += 7.dp.toPx(); i++ }
    if (cm.isNotEmpty()) { val c = a + (b - a) * where; val s = Size(74.dp.toPx(), 30.dp.toPx()); drawRoundRect(Yard.ink, c - Offset(s.width / 2, s.height / 2), s, CornerRadius(15.dp.toPx())); geo(set, "$cm cm", c, sans(16.sp, Color.White, FontWeight.Bold)) } }
