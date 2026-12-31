package org.navgurukul.geometry.g26

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min

// One small bench of its own for every wrong rule, where the rule is tried out in earnest and does not work. Each ends with a question on which that rule would show.

private val BENCH = down(Color(0xFFF1F4E6), Color(0xFFDFE8CF), Color(0xFFC4D3AC))

@Composable
internal fun Mend(stage: Stage, bug: String) { var end by remember { mutableStateOf(false) }
    if (end) { val q = remember { Make.showing(bug.takeIf { it in Bug.ALL } ?: Bug.RIM, stage.rng, stage.world) }; AskView(stage, q) { stage.done(Keep.mend(bug)) }; return }
    val go = { end = true }
    when (bug) { Bug.WIDTH -> SquareFix(stage, go); Bug.DOUBLE -> ScaleFix(stage, go); Bug.SQUARE -> FanFix(stage, go); Bug.RING -> RingFix(stage, go); Bug.SWAP -> TagFix(stage, go); Bug.OTHER -> CutFix(stage, go); Bug.ARC -> WalkFix(stage, go); else -> WindFix(stage, go) } }

private fun turnOf(p: Offset, c: Offset) = (atan2(-(p - c).y.toDouble(), (p - c).x.toDouble()) * 180 / PI).toFloat()
private fun near(a: Float): Float { var x = a; while (x > 180) x -= 360; while (x < -180) x += 360; return x }

// ---------------------------------------------------------------- rim-for-inside: wind the rim inside

/** Turns of one-wide rope wound inside a round that reaches 5, from the rim inwards, to the length they take, in πs: 9, 7, 5, 3, 1. */
internal fun wound(turns: Double): Double { var left = turns; var sum = 0.0; for (l in listOf(9, 7, 5, 3, 1)) { sum += l * left.coerceIn(0.0, 1.0); left -= 1 }; return sum }
private const val SPENT = 1f + 1f / 7
@Composable private fun WindFix(stage: Stage, go: () -> Unit) { var turns by remember { mutableFloatStateOf(0f) }; var more by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val most = if (more) 5f else SPENT; val out = !more && turns >= SPENT - 0.001f; val full = turns >= 5f; var last by remember { mutableFloatStateOf(0f) }; val shown by rememberGlide(turns, stage.still, 260)
    fun wind(by: Float) { val was = (turns * 4).toInt(); turns = (turns + by).coerceIn(if (more) SPENT else 0f, most); if ((turns * 4).toInt() != was) buzz(); if (turns >= most && by > 0) sounds.pop() }
    val say = if (full) "Five rings fill it. The rim is only '10π'; the 'cover' is 25π." else if (more) "Bring more 'rope', ring after ring, until nothing is bare." else if (out) "The whole rim is used up, and the 'middle' is still bare. So 10π is no cover." else "The rim of this mat is '10π cm' of red thread. Say it is 1 cm thick: wind it 'inside'. Will it fill the mat?"
    Place(say, BENCH, high = 130, lines = 3, pad = { if (full) { Sum("9π + 7π + 5π + 3π + π = '25π'"); Go("Go on") { go() } } else if (out) Go("Bring more rope") { more = true } else Pick(if (more) "One more ring" else "Wind it in") { wind(if (more) (turns.toInt() + 1 - turns).coerceAtLeast(0.01f) else 0.5f) } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val pens = rememberPens(); val set = rememberGeo(); val u = min(w - 40 * d, h - 70 * d) / 10f; val c = Offset(w / 2, 12 * d + 5 * u)
        Canvas(Modifier.fillMaxSize().testTag("wind").semantics { contentDescription = "A bare round that reaches 5 cm. Rope is wound inside its rim: ${nice(wound(turns.toDouble()))}π cm of it." }.fingerFor(more, onDown = { p -> last = turnOf(p, c); (p - c).getDistance() < 6 * u }, onMove = { p, _ -> val a = turnOf(p, c); wind(-near(a - last) / 360f); last = a })) {
            drawCircle(Color.White, 5 * u, c); drawCircle(Hue.ink.copy(alpha = 0.4f), 5 * u, c, style = Stroke(2 * d, pathEffect = pens.fine)); val lengths = listOf(9, 7, 5, 3, 1)
            for (j in 0..4) { val k = (shown - j).coerceIn(0f, 1f); if (k <= 0.002f) continue; val r = (4.5f - j) * u; val a = 360f * k * 0.9999f; val red = if (j == 0) 1f else if (j == 1) 1f / 7 else 0f; val tone = if (j % 2 == 0) COIR else TAR
                if (k > red) { val from = 360f * red; rope(pens, Lie(c + way(90f - (from + a) / 2) * r, 90f - (from + a) / 2, a - from), (2 * PI * r * (a - from) / 360).toFloat(), u, tone) }; if (red > 0) { val b = min(a, 360f * red); rope(pens, Lie(c + way(90f - b / 2) * r, 90f - b / 2, b), (2 * PI * r * b / 360).toFloat(), u, ROSE) }
                if (more && k >= 1f) plate(set, if (lengths[j] == 1) "π" else "${lengths[j]}π", c + way(300f + 24 * j) * r, Hue.cover, d, 13f) }
            if (turns < 5f) grip(c + way(90f - shown % 1f * 360f) * ((4.5f - shown.toInt()).coerceAtLeast(0.5f) * u), d, Hue.deep)
            // What is left of the thread.
            if (!more) { val left = 1 - (wound(shown.toDouble()) / 10).toFloat().coerceIn(0f, 1f); val y = h - 26 * d; drawLine(Hue.rim.copy(alpha = 0.22f), Offset(24 * d, y), Offset(w - 24 * d, y), 10 * d, StrokeCap.Round); if (left > 0.004f) drawLine(Hue.rim, Offset(24 * d, y), Offset(24 * d + (w - 48 * d) * left, y), 10 * d, StrokeCap.Round); plate(set, if (left <= 0.004f) "all used" else "thread left: ${nice(10.0 * left)}π cm", Offset(w / 2, y - 20 * d), Hue.rim, d, 15f) } } } }

// ---------------------------------------------------------------- width-as-radius: pour it into squares

@Composable private fun SquareFix(stage: Stage, go: () -> Unit) { var side by remember { mutableIntStateOf(0) }; var poured by remember { mutableIntStateOf(0) }; var tried by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val need = if (side == 10) 1 else 4; val done = side > 0 && poured >= need; val run by rememberGlide(poured.toFloat(), stage.still, 600)
    val share = 25 * PI.toFloat() / (side * side).coerceAtLeast(1); val gone = min(run, share)
    fun pour() { if (side == 0 || done) return; poured++; sounds.pop(); buzz(); if (side == 10) tried = true }
    val say = if (side == 0) (if (tried) "Now squares as wide as its 'reach'." else "This round is '10 cm wide'. It takes π squares to make its 'cover'. Which squares?") else if (!done) "Pour the round into the 'squares'." else if (side == 10) "It does not even fill 'one'. But π is 3 and a bit. This square is too big." else "'3 squares and a bit': that is π. Each is '5' by 5, the reach, not the width."
    Place(say, BENCH, high = 130, lines = 3, pad = { if (side == 0) Reach { if (!tried) Pick("'10 cm' wide") { side = 10; poured = 0 }; Pick("'5 cm' wide") { side = 5; poured = 0 } } else if (!done) Pick(if (side == 10) "Pour it in" else "Pour one square") { pour() } else if (side == 10) Go("Smaller squares") { side = 5; poured = 0 } else { Sum("10 ÷ 2 = 5, then π × 5 × 5 = '25π'"); Go("Go on") { go() } } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val pens = rememberPens(); val set = rememberGeo(); val u = min((w - 44 * d) / 16.4f, (h - 44 * d) / 20f); val top = (h - 20 * u - 24 * d) / 2; val c = Offset(w / 2, top + 5 * u); val y = top + 10 * u + 24 * d
        Canvas(Modifier.fillMaxSize().testTag("squares").semantics { contentDescription = "A round of water, 10 cm wide." + if (side > 0) " Squares $side cm wide, ${nice(gone.toDouble())} of them full." else "" }.fingerFor(side, onDown = { true }, onUp = { _, tapped -> if (tapped) pour() })) { val left = 360f * (1 - gone / share)
            drawCircle(Color.White, 5 * u, c); if (left > 0.5f) { if (left >= 359.5f) drawCircle(Hue.coverLight, 5 * u, c) else { pens.a.wedge(c, 0f, 5 * u, 90f, left); drawPath(pens.a, Hue.coverLight) } }; drawCircle(Hue.ink, 5 * u, c, style = Stroke(3 * d)); drawLine(Hue.ink, c - Offset(5 * u, 0f), c + Offset(5 * u, 0f), 2 * d, pathEffect = pens.long); plate(set, "10 cm", c + Offset(-2.4f * u, 0f), Hue.ink, d, 15f); if (side != 10) { drawLine(Hue.reach, c, c + Offset(5 * u, 0f), 4 * d, StrokeCap.Round); if (tried || side == 5) plate(set, "5 cm", c + Offset(2.8f * u, 0f), Hue.reach, d, 15f) }; drawCircle(Hue.reach, 4 * d, c)
            if (side == 10) { val a = Offset(w / 2 - 5 * u, y); drawRect(Color.White, a, Size(10 * u, 10 * u)); val z = 10 * u * min(1f, gone); drawRect(Hue.coverLight, a + Offset(0f, 10 * u - z), Size(10 * u, z)); drawRect(Hue.ink, a, Size(10 * u, 10 * u), style = Stroke(3 * d)) }
            else if (side == 5) for (i in 0..3) { val a = Offset(w / 2 + (i % 2 - 1) * 5 * u, y + i / 2 * 5 * u); drawRect(Color.White, a, Size(5 * u, 5 * u)); val z = 5 * u * (gone - i).coerceIn(0f, 1f); drawRect(Hue.coverLight, a + Offset(0f, 5 * u - z), Size(5 * u, z)); drawRect(Hue.ink, a, Size(5 * u, 5 * u), style = Stroke(2.4f * d)); if (gone >= i + 1) plate(set, "${i + 1}", a + Offset(2.5f * u, 2.5f * u), Hue.cover, d, 18f, Color.Transparent) }
            else { drawRect(Hue.ink.copy(alpha = 0.35f), Offset(w / 2 - 8 * u, y), Size(10 * u, 10 * u), style = Stroke(2 * d, pathEffect = pens.long)); plate(set, "10 wide", Offset(w / 2 - 3 * u, y + 5 * u), Hue.ink, d, 15f); drawRect(Hue.reach, Offset(w / 2 + 3 * u, y + 5 * u), Size(5 * u, 5 * u), style = Stroke(2 * d, pathEffect = pens.long)); plate(set, "5 wide", Offset(w / 2 + 5.5f * u, y + 7.5f * u), Hue.reach, d, 15f) } } } }

// ---------------------------------------------------------------- double-double: weigh it

@Composable private fun ScaleFix(stage: Stage, go: () -> Unit) { var second by remember { mutableStateOf(false) }; var n by remember { mutableIntStateOf(0) }; val need = if (second) 2 else 4; val level = n == need; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val lean by rememberGlide(if (n == 0) 13f else (need - n) * (if (second) 6f else 3.4f), stage.still, 700)
    fun add() { if (!level) { n++; if (n == need) sounds.good() else sounds.pop(); buzz() } }
    val say = if (!second) (if (n == 0) "The left mat reaches 'twice' as far. How many small mats weigh the same? Put them on." else if (n == 2) "Two are not enough. It grew 'along', and it grew 'across' too." else if (level) "Level with '4'. Twice as far, and each rope twice as long: 2 × 2." else "Not level yet.") else if (level) "Here '2' is right. Only the 'turn' grew, not the reach." else if (n == 0) "Now the same 'reach', but the left slice opens 'twice' as wide. How many small ones?" else "Not level yet."
    Place(say, BENCH, high = 130, lines = 3, pad = { if (!level) Reach { if (n > 0) Pick("Take one off") { n--; sounds.pop() }; Pick("Put one on") { add() } } else { Sum(if (second) "turn × 2: '2 times' the rope" else "reach × 2: '4 times' the rope"); Go("Go on") { if (second) go() else { second = true; n = 0 } } } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val pens = rememberPens(); val top = Offset(w / 2, h * 0.16f); val arm = w * 0.25f; val u = min((w * 0.25f - 14 * d) / 8.6f, h * 0.025f); val hang = h * 0.34f
        Canvas(Modifier.fillMaxSize().testTag("scale").semantics { contentDescription = "A pair of scales. On the left one ${if (second) "slice that opens twice as wide" else "mat that reaches twice as far"}, on the right $n small. ${if (level) "They are level." else "The left side is lower."}" }.fingerFor(second, onDown = { true }, onUp = { _, tapped -> if (tapped) add() })) {
            drawLine(Color(0xFF6B4A2B), top, Offset(w / 2, h * 0.93f), 10 * d, StrokeCap.Round); drawRoundRect(Color(0xFF6B4A2B), Offset(w / 2 - 50 * d, h * 0.92f), Size(100 * d, 12 * d), CornerRadius(6 * d)); val z = way(lean) * arm; drawLine(Color(0xFF8E6A3F), top - z, top + z, 9 * d, StrokeCap.Round); drawCircle(Color(0xFFD9A441), 9 * d, top)
            for (side in listOf(-1f, 1f)) { val e = top + z * side; val p = e + Offset(0f, hang); val half = 8.6f * u; drawLine(Hue.ink.copy(alpha = 0.6f), e, p - Offset(half, 0f), 1.8f * d); drawLine(Hue.ink.copy(alpha = 0.6f), e, p + Offset(half, 0f), 1.8f * d); drawRoundRect(Color(0xFFB9803F), p - Offset(half + 4 * d, 0f), Size(2 * half + 8 * d, 8 * d), CornerRadius(4 * d))
                if (side < 0) { val c = p - Offset(0f, 8 * u + 1 * d); if (second) thing(pens, p - Offset(4 * u, 1 * d), 0f, 8 * u, 0f, 120f, Skin.WOOD) else rings(pens, c, u, 0.0, 8.0, 4) }
                else for (i in 0 until n) if (second) { val a = p + Offset((if (i == 0) -8f else 0f) * u, -1 * d); thing(pens, a, 0f, 8 * u, 0f, 60f, Skin.WOOD) } else rings(pens, p + Offset((if (i % 2 == 0) -4f else 4f) * u, (-4f - 8f * (i / 2)) * u - 1 * d), u, 0.0, 4.0, 2) } }
        QuietSpot("The right pan", top + way(lean) * arm + Offset(0f, hang)) { add() } } }

// ---------------------------------------------------------------- always-square: lay it in, turn by turn

@Composable private fun FanFix(stage: Stage, go: () -> Unit) { var rim by remember { mutableStateOf(false) }; var laid by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val run by rememberGlide(laid.toFloat(), stage.still, 500); val done = laid == 2
    fun lay() { if (!done) { laid++; if (laid == 2) sounds.good() else sounds.pop(); buzz() } }
    val say = if (!rim) (if (laid == 0) "This fan opens 'twice' as wide as the small one, and reaches just as far. How many small ones lie in it?" else if (!done) "One is in. How much is still free?" else "Just '2'. A slice only grows round, never outwards.") else if (laid == 0) "Now two rims, pulled straight: one round reaches 'twice' as far. How often does the small 'rim' go in?" else if (!done) "Once. And again?" else "'2 times'. Thread has length only. Squares are for what it 'covers'."
    Place(say, BENCH, high = 130, lines = 3, pad = { if (!done) Pick("Lay one in") { lay() } else { Sum(if (rim) "reach × 2: 'rim' × 2" else "turn × 2: slice × 2"); Go("Go on") { if (rim) go() else { rim = true; laid = 0 } } } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val pens = rememberPens(); val set = rememberGeo()
        Canvas(Modifier.fillMaxSize().testTag("fan").semantics { contentDescription = if (rim) "Two threads: the rim of a round, and the rim of one that reaches twice as far. $laid short ones lie along the long one." else "Two fans of one reach. One opens 35 degrees, the other 70. $laid small ones lie in the big one." }.fingerFor(rim, onDown = { true }, onUp = { _, _ -> lay() })) {
            if (!rim) { val r = min(h * 0.44f, w * 0.64f); val c = Offset(w * 0.47f, h * 0.07f + r); val home = Offset(w * 0.17f, h * 0.96f); pens.b.wedge(c, 0f, r, 48f, 70f); drawPath(pens.b, Color.White); drawPath(pens.b, Hue.ink, style = Stroke(3 * d, join = ROUND_PEN)); plate(set, "70°", c + way(83f) * (r + 14 * d), Hue.deep, d, 16f)
                for (i in 1 downTo 0) { val k = ease((run - i).coerceIn(0f, 1f)); if (i > laid) continue; val m = mix(home, c, k); val a = mix(8f, 48f + 35f * i, k); thing(pens, m, 0f, r, a, 35f, Skin.PAPER); if (k <= 0f && i == laid) plate(set, "35°", m + way(25.5f) * (r * 0.66f), Hue.deep, d, 16f) } }
            else { val long = w - 40 * d; val r1 = min(44 * d, h * 0.12f); val low = (h - 4 * r1 - 150 * d) / 2; for ((i, k) in listOf(1f, 2f).withIndex()) { val c = Offset(w * (0.24f + 0.40f * i), low + 2 * r1); drawCircle(Color.White, r1 * k, c); drawCircle(Hue.rim, r1 * k, c, style = Stroke(5 * d)); drawLine(Hue.reach, c, c + way(20f) * (r1 * k), 3 * d, StrokeCap.Round) }; val yy = low + 4 * r1 + 52 * d
                drawLine(Hue.rim, Offset(20 * d, yy), Offset(20 * d + long, yy), 10 * d, StrokeCap.Round); plate(set, "the long rim", Offset(w / 2, yy - 24 * d), Hue.rim, d, 15f); for (i in 0..1) { val k = ease((run - i).coerceIn(0f, 1f)); if (i > laid) continue; val a = mix(Offset(w * 0.26f, yy + 92 * d), Offset(20 * d + long / 2 * i, yy + 22 * d), k); drawLine(Color(0xFF7A0A1C), a, a + Offset(long / 2, 0f), 10 * d, StrokeCap.Round); drawLine(Color(0xFFF7A3AA), a, a + Offset(long / 2, 0f), 5 * d, StrokeCap.Round) } } } } }

// ---------------------------------------------------------------- width-squared: coil the ring up

@Composable private fun RingFix(stage: Stage, go: () -> Unit) { val gone = remember { mutableStateListOf<Int>() }; var hole by remember { mutableStateOf(false) }; var hot by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val sum = gone.sum(); val full = sum >= 9; val fill by rememberGlide(min(sum, 9).toFloat(), stage.still, 900); val lift by rememberGlide(if (hole) 1f else 0f, stage.still, 700)
    fun take(l: Int) { if (!full && l !in gone) { gone += l; sounds.pop(); buzz() } }
    val say = if (gone.isEmpty()) "This ring is '3 cm' wide. Is it as much as a small round that 'reaches 3'? Coil its ropes up in there." else if (!full) "That fits. And the next 'rope'?" else if (!hot) "The small round is 'full', and there is rope 'left over'. The outer ropes are long!" else if (!hole) "So take the ring as a big round with a 'hole' in it. Tap the hole." else "The big round less the 'hole': '21π', not 9π."
    val left = listOf(9, 7, 5).filter { it !in gone }.sum() + max(0, sum - 9)
    Place(say, BENCH, high = 130, lines = 3, pad = { if (!full) Reach { for (l in listOf(9, 7, 5)) if (l !in gone) Pick("${l}π rope") { take(l) } } else if (!hot) { Sum("full at 9π, '${left}π' left over"); Go("Another way") { hot = true } } else if (!hole) Pick("Fill the hole") { hole = true; sounds.pop() } else { Sum("25π − 4π = '21π'"); Go("Go on") { go() } } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val pens = rememberPens(); val set = rememberGeo(); val u = min((w - 40 * d) / 10f, (h - 44 * d) / 16.6f); val c = Offset(w / 2, 10 * d + 5 * u); val s = Offset(w / 2, c.y + 8.6f * u); val lengths = listOf(9 to 4.5f, 7 to 3.5f, 5 to 2.5f)
        Canvas(Modifier.fillMaxSize().testTag("ring").semantics { contentDescription = "A ring of three ropes. It reaches 5 cm, its hole 2. Below it a small round that reaches 3 cm, ${if (full) "full" else if (sum == 0) "empty" else "partly filled"}." }.fingerFor(full to hot, onDown = { true }, onUp = { p, tapped -> if (tapped) { val r = (p - c).getDistance() / u; if (hot && r < 2.2f) { if (!hole) { hole = true; sounds.pop() } } else if (!full) lengths.firstOrNull { abs(r - it.second) <= 0.5f }?.let { take(it.first) } } })) {
            if (!hot) { for ((l, r) in lengths) { val out = l in gone; if (out) drawCircle(Hue.ink.copy(alpha = 0.3f), r * u, c, style = Stroke(1.6f * d, pathEffect = pens.fine)) else rope(pens, Lie(c + Offset(r * u, 0f), 0f, 359.99f), (2 * PI * r * u).toFloat(), u, toneOf(l / 2)) ; if (!out) plate(set, "${l}π", c + way(55f) * (r * u), Hue.cover, d, 13f) }
                drawCircle(Hue.rim, 5 * u, c, style = Stroke(2 * d)); drawLine(Hue.reach, c + way(200f) * (2 * u), c + way(200f) * (5 * u), 4 * d, StrokeCap.Round); plate(set, "3 cm", c + way(200f) * (3.5f * u), Hue.reach, d, 14f); drawCircle(Color.White, 3 * u, s); drawCircle(Hue.ink, 3 * u, s, style = Stroke(2.4f * d)); var run = fill
                for ((l, r) in listOf(5 to 2.5f, 3 to 1.5f, 1 to 0.5f)) { val k = (run / l).coerceIn(0f, 1f); run -= l; if (k > 0.004f) { val a = 359.99f * k; rope(pens, Lie(s + way(90f - a / 2) * (r * u), 90f - a / 2, a), (2 * PI * r * u * a / 360).toFloat(), u, toneOf(l / 2)) } }; drawLine(Hue.reach, s, s + way(20f) * (3 * u), 3 * d, StrokeCap.Round); plate(set, "3 cm", s + way(20f) * (1.9f * u), Hue.reach, d, 14f) }
            else { for ((l, r) in lengths) rope(pens, Lie(c + Offset(r * u, 0f), 0f, 359.99f), (2 * PI * r * u).toFloat(), u, toneOf(l / 2)); drawCircle(Hue.rim, 5 * u, c, style = Stroke(2 * d)); drawCircle(Color.White, 2 * u, c, style = Stroke(3 * d, pathEffect = pens.long)); plate(set, "whole: 25π", c + way(90f) * (4.1f * u), Hue.cover, d, 15f)
                if (lift > 0) { val o = mix(c, s, ease(lift)); rings(pens, o, u, 0.0, 2.0, 2); drawCircle(Hue.ink, 2 * u, o, style = Stroke(2 * d)); plate(set, "− 4π", o, Hue.cover, d, 17f) } } }
        if (!full) for ((l, r) in lengths) if (l !in gone) QuietSpot("The ${l}π rope of the ring", c + way(90f) * (r * u)) { take(l) }; if (hot && !hole) QuietSpot("The hole", c) { hole = true } } }

// ---------------------------------------------------------------- arc-for-slice: thread and paint, then the tags

@Composable private fun TagFix(stage: Stage, go: () -> Unit) { var thread by remember { mutableStateOf(false) }; var paint by remember { mutableStateOf(false) }; var second by remember { mutableStateOf(false) }; var tag by remember { mutableStateOf("") }; var edge by remember { mutableStateOf("") }; var inside by remember { mutableStateOf("") }; var odd by remember { mutableStateOf("") }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val a by rememberRun(if (thread) 1 else null, stage.still, 900); val b by rememberRun(if (paint) 1 else null, stage.still, 900); val done = edge.isNotEmpty() && inside.isNotEmpty()
    fun put(on: String) { if (tag.isEmpty()) return; val right = (tag == "3π") == (on == "edge"); if (right) { if (on == "edge") edge = tag else inside = tag; odd = ""; sounds.pop(); if (edge.isNotEmpty() && inside.isNotEmpty()) sounds.good() } else { odd = tag; sounds.thud() }; buzz(); tag = "" }
    val say = if (!second) (if (!thread && !paint) "Reach 6, 60°. Lay 'thread' along the bent edge, then 'paint' the inside." else if (!thread || !paint) "And now the other." else "Edge: 1/6 of '12π', all the rim. Inside: 1/6 of '36π', all the 'cover'.") else if (done) "Yes. The 'arc' is a share of the rim, the 'sector' a share of the cover." else if (odd == "3π") "3π is 1/8 of 24π, the whole 'rim'. That is thread, not paint." else if (odd == "18π") "18π is 1/8 of 144π, the whole 'cover'. That is paint, not thread." else if (tag.isEmpty()) "Reach '12', 45°. One tag is for the bent 'edge', one for the 'inside'. Choose a tag." else "Now tap where '$tag' belongs."
    Place(say, BENCH, high = 130, lines = 3, pad = { if (!second) { if (thread && paint) Go("Go on") { second = true } else Reach { if (!thread) Pick("Lay 'thread'") { thread = true; sounds.pop() }; if (!paint) Pick("'Paint' it") { paint = true; sounds.pop() } } } else if (done) Go("Go on") { go() } else { Reach { for (t in listOf("18π", "3π")) if (edge != t && inside != t) Pick(t, on = tag == t, says = "Tag $t") { tag = t; odd = "" } }; if (tag.isNotEmpty()) Reach { Pick("On the edge") { put("edge") }; Pick("Inside") { put("inside") } } } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val pens = rememberPens(); val set = rememberGeo(); val turn = if (second) 45f else 60f; val start = if (second) 200f else 40f; val r = min(w * 0.72f, h * 0.70f); val mid = way(start + turn / 2); val c = Offset(w / 2, h / 2) - mid * (r * 0.56f)
        Canvas(Modifier.fillMaxSize().testTag("tags").semantics { contentDescription = if (second) "A slice that reaches 12 and opens 45 degrees." else "A slice that reaches 6 and opens 60 degrees. Thread: ${if (thread) "2π cm" else "none yet"}. Paint: ${if (paint) "6π cm²" else "none yet"}." }.fingerFor(second, onDown = { second }, onUp = { p, tapped -> if (tapped) { val q = (p - c).getDistance(); if (q in r * 0.88f..r * 1.2f) put("edge") else if (q < r * 0.88f) put("inside") } })) {
            pens.a.wedge(c, 0f, r, start, turn); drawPath(pens.a, Color.White); val wet = if (second) (if (inside.isNotEmpty()) 1f else 0f) else b; if (wet > 0) { pens.b.wedge(c, 0f, r, start, turn * wet); drawPath(pens.b, Hue.coverLight) }; drawPath(pens.a, Hue.ink, style = Stroke(3 * d, join = ROUND_PEN)); val on = if (second) (if (edge.isNotEmpty()) 1f else 0f) else a; if (on > 0) drawArc(Hue.rim, -start, -turn * on, false, c - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(8 * d, cap = StrokeCap.Round))
            plate(set, if (second) "12 cm" else "6 cm", c + way(start) * (r * 0.5f), Hue.reach, d, 15f); plate(set, "${turn.toInt()}°", c + mid * (r * 0.22f), Hue.deep, d, 15f); val e = if (second) edge else if (a >= 1f) "2π" else ""; val i = if (second) inside else if (b >= 1f) "6π" else ""; if (e.isNotEmpty()) plate(set, "$e cm", c + mid * r, Hue.rim, d, 18f) else if (second && tag.isNotEmpty()) plate(set, "?", c + mid * r, Hue.rim, d, 18f); if (i.isNotEmpty()) plate(set, "$i cm²", c + mid * (r * 0.60f), Hue.cover, d, 18f) else if (second && tag.isNotEmpty()) plate(set, "?", c + mid * (r * 0.60f), Hue.cover, d, 18f) } } }

// ---------------------------------------------------------------- other-slice: colour it, then cut

@Composable private fun CutFix(stage: Stage, go: () -> Unit) { val sizes = listOf(60, 240); var i by remember { mutableIntStateOf(0) }; var pick by remember { mutableIntStateOf(0) }; var cut by remember { mutableStateOf(false) }; val a = sizes[i]; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val away by rememberGlide(if (cut) 1f else 0f, stage.still, 700); val right = pick == 1; val (x, y) = share(a)
    fun paint(k: Int) { if (cut) return; pick = k; if (k == 1) sounds.pop() else sounds.thud(); buzz() }
    val say = if (pick == 0) (if (i == 0) "Which piece opens '60°'? Colour it with a tap, before any sums." else "And now the piece that opens '240°'.") else if (!right) "That piece opens ${360 - a}°. It is the 'other' one." else if (!cut) "That is the one. Now 'cut' it free." else "It is '$x/$y' of the turn, so it has $x/$y of the 'cover'. Forget the rest."
    Place(say, BENCH, high = 130, pad = { if (pick == 0 || !right) Reach { Pick("The small piece") { paint(if (a < 180) 1 else 2) }; Pick("The big piece") { paint(if (a < 180) 2 else 1) } } else if (!cut) Pick("Cut it out") { cut = true; sounds.thud(); buzz() } else { Sum("$x/$y of 36π = '${pi(a * 36, 360).show()}'"); Go("Go on") { if (i == 0) { i = 1; pick = 0; cut = false } else go() } } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val pens = rememberPens(); val set = rememberGeo(); val r = min(w, h) / 2 - 34 * d; val c = Offset(w / 2, h / 2); val start = if (i == 0) 160f else 75f; val mid = way(start + a / 2f)
        Canvas(Modifier.fillMaxSize().testTag("cut").semantics { contentDescription = "A round that reaches 6, cut into two pieces, a small and a big one." + if (cut) " The piece of $a degrees stands free." else "" }.fingerFor(i, onDown = { true }, onUp = { p, tapped -> if (tapped && (p - c).getDistance() < r + 10 * d) { val g = ((turnOf(p, c) - start) % 360 + 360) % 360; if (cut) Unit else if (pick == 1 && g < a) { cut = true; sounds.thud() } else paint(if (g < a) 1 else 2) } })) {
            pens.b.wedge(c, 0f, r, start + a, 360f - a); drawPath(pens.b, if (pick == 2) Hue.deepLight else Color.White.copy(alpha = 1f - 0.6f * away)); drawPath(pens.b, Hue.ink.copy(alpha = 1f - 0.65f * away), style = Stroke(3 * d, join = ROUND_PEN)); val o = c + mid * (26 * d * away); pens.a.wedge(o, 0f, r, start, a.toFloat()); drawPath(pens.a, if (right) Hue.coverLight else Color.White); drawPath(pens.a, Hue.ink, style = Stroke(3 * d, join = ROUND_PEN))
            if (right) plate(set, "$a°", o + mid * (r * 0.45f), Hue.deep, d, 18f); if (pick == 2) plate(set, "${360 - a}°", c - mid * (r * 0.45f), Hue.deep, d, 18f); drawLine(Hue.reach, o, o + way(start) * r, 3.4f * d, StrokeCap.Round); plate(set, "6 cm", o + way(start) * (r * 0.62f), Hue.reach, d, 14f); if (pick == 0) { drawCircle(Hue.deep, 4 * d, c) } } } }

// ---------------------------------------------------------------- arc-only: walk all the way round

@Composable private fun WalkFix(stage: Stage, go: () -> Unit) { var gone by remember { mutableFloatStateOf(0f) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val done = gone >= 3f; val shown by rememberGlide(gone, stage.still, 350); val parts = listOf("6", "2π", "6")
    fun walk(by: Float) { val was = gone.toInt(); gone = (gone + by).coerceIn(0f, 3f); if (gone.toInt() != was) { buzz(); if (gone >= 3f) sounds.good() else sounds.pop() } }
    val at = gone.toInt()
    val say = if (done) "Home again. The walk had 'three parts', and the 'arc' was only one." else if (at == 0) "An ant walks all the way 'round' this slice of cake, back to where it began. Lead it." else if (at == 1) "'6 cm' along one straight side. Now the bent 'edge'." else "The arc was '2π', 1/6 of 12π. Is the ant 'home' yet?"
    Place(say, BENCH, high = 130, lines = 3, pad = { if (!done) Pick("Walk on") { walk(at + 1 - gone) } else { Sum("6 + 2π + 6 = '2π + 12'"); Go("Go on") { go() } } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val pens = rememberPens(); val set = rememberGeo(); val r = min(w * 0.80f, h * 0.76f); val start = 63f; val c = Offset(w / 2 - 0.02f * r, h / 2 + r * 0.50f)
        fun spot(t: Float): Offset = if (t <= 1f) c + way(start) * (r * t) else if (t <= 2f) c + way(start + 60f * (t - 1)) * r else c + way(start + 60f) * (r * (3 - t))
        Canvas(Modifier.fillMaxSize().testTag("walk").semantics { contentDescription = "A slice of cake that reaches 6 cm and opens 60 degrees. The ant has walked ${at} of its 3 parts." }.fingerFor(Unit, onDown = { true }, onMove = { p, _ -> // The ant goes to the place just ahead of it that is nearest to the finger.
            var best = gone; var near = (spot(gone) - p).getDistance(); for (i in 1..20) { val t = min(3f, gone + i * 0.015f); val a = (spot(t) - p).getDistance(); if (a < near) { near = a; best = t } }; walk((if (best > 2.95f) 3f else best) - gone) })) {
            thing(pens, c, 0f, r, start, 60f, Skin.FOOD); for (i in 0..2) { val k = (shown - i).coerceIn(0f, 1f); if (k <= 0f) continue; if (i == 1) drawArc(Hue.rim, -start, -60f * k, false, c - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(8 * d, cap = StrokeCap.Round)) else drawLine(Hue.rim, spot(i.toFloat()), spot(i + k), 8 * d, StrokeCap.Round); if (k >= 1f) plate(set, "${parts[i]} cm", spot(i + 0.5f) + (if (i == 0) Offset(22 * d, 8 * d) else if (i == 2) Offset(-22 * d, 8 * d) else Offset(0f, -16 * d)), Hue.rim, d, 17f) }
            plate(set, "60°", c + way(start + 30) * (r * 0.26f), Hue.deep, d, 15f); plate(set, "reach 6 cm", c + Offset(0f, 32 * d), Hue.reach, d, 14f); ant(spot(shown), spot(min(3f, shown + 0.02f)) - spot(max(0f, shown - 0.02f)), d) } } }
private fun DrawScope.ant(o: Offset, go: Offset, d: Float) { val l = go.getDistance().coerceAtLeast(0.001f); val z = go / l; val n = Offset(-z.y, z.x); drawCircle(Color.White, 17 * d, o); drawCircle(Hue.deep, 17 * d, o, style = Stroke(2.4f * d)); for (i in -1..1) { val p = o + z * (i * 4f * d); for (s in listOf(-1f, 1f)) drawLine(Hue.ink, p, p + n * (s * 8 * d) + z * (i * 3f * d), 1.4f * d, StrokeCap.Round) }; drawCircle(Hue.ink, 5 * d, o - z * (7 * d)); drawCircle(Hue.ink, 3.4f * d, o); drawCircle(Hue.ink, 4 * d, o + z * (6.5f * d)) }
