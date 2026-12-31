package org.navgurukul.geometry.g26

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

// Lay the mat straight: a round mat of ropes is cut, and every half-rope is pulled out on a bench as wide as the mat reaches.
// All places are in centimetres, y going down, so that nothing depends on the size of the screen.

private enum class Step { WHICH, BET, CUT, LAY, FILL, READ, THIN, TAKE, SWING, ASK }
private const val BX = 110f; private const val TOP = 9f; private const val WIDE = 164f; private const val APART = 1.5f
private val END = Mat.END.toFloat()

/** Half of rope [k] (1 in the middle, 5 at the rim), from half 0 or 1 of the mat. It glides from [a] to [b]. */
private class Loose(val k: Int, val half: Int) { val long = Mat.long(k).toFloat(); var a = Lie(Offset.Zero, 0f, 180f); var b by mutableStateOf(a); var s by mutableFloatStateOf(1f); var lane by mutableIntStateOf(-1); var fits by mutableStateOf(false)
    val lie get() = if (s >= 1f) b else mix(a, b, ease(s))
    fun go(to: Lie, still: Boolean) { a = lie; b = to; s = if (still) 1f else 0f }
    fun put(at: Lie) { a = at; b = at; s = 1f } }
private class Yard(val still: Boolean) { val ropes = List(10) { Loose(it % 5 + 1, it / 5) }; var mid = Offset(52f, 62f); var cut by mutableStateOf<Float?>(null); var first by mutableIntStateOf(-1); var held by mutableStateOf<Loose?>(null); var chosen by mutableStateOf<Loose?>(null); var odd by mutableStateOf<Loose?>(null)
    fun dir(half: Int) = (cut ?: 90f) + if (half == 0) -90f else 90f
    fun home(l: Loose) = Lie(mid + way(dir(l.half)) * ((l.k - 0.5f) * 10f + APART), dir(l.half), 180f)
    fun flatOut(dir: Float): Float { var t = dir % 180f; if (t > 90f) t -= 180f; if (t < -90f) t += 180f; return dir - t }
    fun inLane(l: Loose, lane: Int, from: Float) = Lie(Offset(BX + lane * 10f + 5f, TOP + from + l.long / 2), flatOut(dir(l.half)), 0f)
    fun split(deg: Float) { cut = deg; for (l in ropes) { l.put(Lie(mid + way(dir(l.half)) * ((l.k - 0.5f) * 10f), dir(l.half), 180f)); l.go(home(l), still) } }
    val laid get() = ropes.count { it.half == first && it.lane >= 0 }; val filled get() = ropes.count { it.fits }
    fun lay(l: Loose) { if (first < 0) first = l.half; l.lane = 5 - l.k; l.go(inLane(l, l.lane, 0f), still) }
    /** Puts a rope of the other half behind the one in [lane]. */
    fun fill(l: Loose, lane: Int): Float { val before = Mat.long(5 - lane).toFloat(); l.lane = lane; l.go(inLane(l, lane, before), still); val over = Mat.over(5 - lane, l.k).toFloat(); l.fits = abs(over) < 0.01f; if (!l.fits) odd = l; return over }
    fun back(l: Loose) { l.lane = -1; l.go(home(l), still) }
    fun loose(half: Int?) = ropes.filter { it.lane < 0 && (half == null || it.half == half) }
    val moving get() = ropes.any { it.s < 1f } }

@Composable
internal fun MatWay(stage: Stage) { val deep = stage.depth; val order = remember { when { deep <= 1 -> listOf(Step.BET, Step.CUT, Step.LAY, Step.FILL, Step.READ, Step.ASK); deep == 2 -> listOf(Step.BET, Step.CUT, Step.LAY, Step.FILL, Step.READ, Step.THIN, Step.ASK); else -> listOf(Step.WHICH, Step.CUT, Step.LAY, Step.FILL, Step.READ, Step.TAKE, Step.SWING, Step.ASK) } }
    var at by remember { mutableIntStateOf(0) }; val step = order[at]; val yard = remember { Yard(stage.still) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val lean = remember { 90f + stage.rng.nextInt(-32, 33) }
    var bet by remember { mutableFloatStateOf(1f) }; var moved by remember { mutableStateOf(false) }; var note by remember { mutableStateOf("") }; var long by remember { mutableStateOf(false) }; var short by remember { mutableStateOf(false) }; var ropes by remember { mutableIntStateOf(Mat.N) }; var chose by remember { mutableStateOf("") }; var open by remember { mutableIntStateOf(30) }; var swung by remember { mutableStateOf(false) }
    val near = remember { mutableStateOf(false) }
    fun next() { at++; note = "" }
    if (step == Step.ASK) { val q = remember { Make.showing(if (deep >= 3) Bug.RING else Bug.RIM, stage.rng, stage.world) }
        AskView(stage, q) { stage.done(Keep.mat(deep, if (moved) halves(bet.toDouble()) else null)) }; return }
    fun cutAt(deg: Float) { yard.split(deg); sounds.thud(); buzz(); next() }
    fun lay(l: Loose) { yard.lay(l); sounds.pop(); buzz(); if (yard.laid == 5) next() }
    fun fill(l: Loose, lane: Int) { yard.chosen = null; val over = yard.fill(l, lane); if (l.fits) { sounds.note(330.0 + 60 * yard.filled); buzz(); note = if (l.k == 1) "'Level'! The shortest rope fills up the longest." else if (l.k == 5) "'Level'! The longest rope fills up the shortest." else "'Level' again."; if (yard.filled == 5) next() }
        else { sounds.thud(); note = if (over > 0) "'${nice(over.toDouble(), 0)} cm' too long. Try another lane." else "'${nice(-over.toDouble(), 0)} cm' stays bare. Try another lane." } }
    LaunchedEffect(yard.odd) { yard.odd?.let { l -> delay(1500); yard.back(l); yard.odd = null } }
    fun choose(it: String) { chose = it; stage.answered(Q(Make.MORE, 0.4, "outer", mapOf(Bug.DOUBLE to "inner"), Task.More(3, 20, 100, null, true), "", "", emptyList(), 3), it, guess = 1 / 3.0, stage = 3); sounds.pop() }

    val said = when (step) {
        Step.BET -> if (deep <= 1) "Cut up and laid 'straight', how many 'squares' of bench will this mat fill?" else "Laid 'straight', how many 'squares' will it fill? Each is as wide as the mat 'reaches'."
        Step.WHICH -> if (chose.isEmpty()) "Which is more 'rope': the outer two rings, or the inner three?" else "You say ${if (chose == "same") "they are the same" else "the $chose ${if (chose == "outer") "two" else "three"}"}. The bench will show it."
        Step.CUT -> note.ifEmpty { "Cut it right through the 'middle'. Any slant will do." }
        Step.LAY -> if (yard.laid == 0) "Pull the 'longest' half-rope onto the bench." else if (yard.laid < 3) "It bends, but never stretches. Now the next 'rope'." else "Each is '31 cm' shorter: an even stair."
        Step.FILL -> note.ifEmpty { if (yard.filled == 0) "Half the 'red rim' reaches the chalk line. Fill every lane just that far." else "Carry another 'rope' to its lane." }
        Step.READ -> if (!long && !short) "It fills a straight 'box'. Tap its 'long side', then its 'wide' end." else if (!short) "Its long side is half the 'red rim'. Now tap its 'wide' end." else if (!long) "It is one 'radius' wide: middle to rim. Now tap its 'long side'." else "It fills '3 squares and a bit'." + if (moved) " You said ${halves(bet.toDouble())}." else ""
        Step.THIN -> if (ropes == Mat.N) "Would thinner 'rope' fill the 'same box'?" else if (ropes == 10) "Ten ropes, the 'same box' exactly. Thinner still?" else "Twenty, and still exact. The box is there from the 'start'."
        Step.TAKE -> "The inner three fill a small 'box'. The outer two are all the 'rest'."
        Step.SWING -> if (!swung) "Now a slice. Swing it 'open', and watch the bench." else if (open < 90) "Every rope gives the same 'share'. Go on to a quarter turn." else if (open == 90) "A quarter of the 'rim' is its 'arc'. A quarter of the 'cover' is its 'sector'." else "Past a quarter. Bring it back to '90°'."
        Step.ASK -> "" }
    Place(said, YARD, high = 76, pad = { Reach { when (step) {
        Step.BET -> { Pick("− ½", enabled = bet > 0.5f, says = "Half a square less") { bet -= 0.5f; moved = true }; Pick("+ ½", enabled = bet < 6f, says = "Half a square more") { bet += 0.5f; moved = true }; Go("I say ${halves(bet.toDouble())}", moved) { stage.estimated(Sense.AREA, bet.toDouble(), PI); next() } }
        Step.WHICH -> if (chose.isEmpty()) { Pick("Outer two") { choose("outer") }; Pick("Inner three") { choose("inner") }; Pick("The same") { choose("same") } } else Go("Go on") { next() }
        Step.CUT -> Pick("Cut it for me") { cutAt(lean) }
        Step.LAY -> { if (yard.laid >= 2) Pick("Lay the rest") { yard.loose(yard.first).sortedBy { -it.k }.forEach { yard.lay(it) }; sounds.pop(); next() } else Pick("Lay one for me") { lay(yard.loose(if (yard.first < 0) 0 else yard.first).maxBy { it.k }) } }
        Step.FILL -> if (yard.filled >= (if (deep <= 1) 2 else 1) && yard.odd == null) Pick("Fill the rest") { yard.chosen = null; yard.loose(1 - yard.first).forEach { yard.fill(it, it.k - 1) }; sounds.good(); next() }
        Step.READ -> if (long && short) Go("Go on") { next() }
        Step.THIN -> if (ropes < 20) Go(if (ropes == 5) "Ten ropes" else "Twenty ropes") { ropes *= 2 } else Go("Go on") { next() }
        Step.TAKE -> Go("Go on") { next() }
        Step.SWING -> { Pick("− 15°", enabled = open > 15) { open -= 15; swung = true }; Pick("+ 15°", enabled = open < 180) { open += 15; swung = true }; Go("Go on", open == 90 && swung) { next() } }
        Step.ASK -> {} } } }) {
        MatScene(stage.still, yard, step, bet, near.value, long, short, ropes, open, chose, deep, onBet = { b -> val n = ((b * 2).roundToInt() / 2f).coerceIn(0.5f, 6f); if (n != bet) { bet = n; moved = true; buzz() } }, onCut = { deg -> if (deg == null) note = "Go right through the 'middle', from edge to edge." else cutAt(deg) },
            onLay = ::lay, onFill = ::fill, onLong = { if (!long) { long = true; sounds.pop() } }, onShort = { if (!short) { short = true; sounds.pop() } }, onOpen = { a -> if (a != open) { open = a; swung = true; if (a % 45 == 0) buzz() } }) } }

@Composable
private fun BoxWithConstraintsScope.MatScene(still: Boolean, yard: Yard, step: Step, bet: Float, hot: Boolean, long: Boolean, short: Boolean, n: Int, open: Int, chose: String, deep: Int, onBet: (Float) -> Unit, onCut: (Float?) -> Unit, onLay: (Loose) -> Unit, onFill: (Loose, Int) -> Unit, onLong: () -> Unit, onShort: () -> Unit, onOpen: (Int) -> Unit) {
    val dens = LocalDensity.current; val d = dens.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val u = min(w / WIDE, h / (TOP + END + 9f)); val left = (w - WIDE * u) / 2; val tall = h / u
    yard.mid = Offset(52f, (53f + (tall - 180f) * 0.38f).coerceIn(53f, 88f)); val mid = yard.mid
    val pens = rememberPens(); val set = rememberGeo(); val leaves = remember(w, h) { palm(w, h, d) }; val moving by remember { derivedStateOf { yard.moving } }; rememberFrames(moving && !still) { dt -> for (l in yard.ropes) if (l.s < 1f) l.s = min(1f, l.s + dt / 0.6f) }
    fun px(o: Offset) = Offset(left + o.x * u, o.y * u)
    fun cm(o: Offset) = Offset((o.x - left) / u, o.y / u)
    val thread by rememberRun(if (step >= Step.FILL && step <= Step.TAKE) 1 else null, still, 900); val both by rememberRun(if (step >= Step.READ && step <= Step.TAKE) 1 else null, still, 900); val again by rememberRun(if (step == Step.THIN && n > Mat.N) n else null, still, 2400); val apart by rememberRun(if (step == Step.TAKE) 1 else null, still, 1400)
    val swing by rememberGlide(open.toFloat(), still, 260); val many = remember(n) { Unrolled(0.0, Mat.REACH, 0.0, 360.0, n) }; val inner = remember { Unrolled(0.0, 30.0, 0.0, 360.0, 3) }; val slice = remember(swing) { Unrolled(0.0, Mat.REACH, 90.0 - swing / 2, swing.toDouble(), Mat.N) }
    var from by remember { mutableStateOf(Offset.Zero) }; var to by remember { mutableStateOf<Offset?>(null) }; var grab by remember { mutableStateOf(Offset.Zero) }; var along by remember { mutableFloatStateOf(0f) }; var start by remember { mutableStateOf(Lie(Offset.Zero, 0f, 0f)) }; var over by remember { mutableIntStateOf(-1) }
    fun nearest(p: Offset): Pair<Loose, Float>? { val c = cm(p); val free = if (step == Step.LAY) yard.loose(if (yard.first < 0) null else yard.first) else yard.loose(1 - yard.first); var best: Pair<Loose, Float>? = null; var far = 5f + 24 * d / u
        for (l in free) { val x = l.lie; for (i in 0..12) { val s = (i / 12f - 0.5f) * l.long; val q = (x.at(s, l.long) - c).getDistance(); if (q < far) { far = q; best = l to s } } }; return best }
    fun hold(l: Loose, p: Offset) { val c = cm(p); val k = ((c.x - grab.x) / (BX + 12f - grab.x).coerceAtLeast(20f)).coerceIn(0f, 1f); val e = ease(k); val lie = Lie(Offset.Zero, mix(start.out, yard.flatOut(start.out), e), mix(start.bend, 0f, e)); l.put(lie.copy(m = c - lie.at(along, l.long))) }
    /** The nearest lane that still has room. */
    fun laneAt(c: Offset) = (0..4).filter { j -> yard.ropes.none { it.fits && it.lane == j } }.minByOrNull { abs(BX + it * 10f + 5f - c.x) } ?: 0
    val says = when (step) { Step.WHICH, Step.BET, Step.CUT -> "A round mat of five ropes, one round the other, with a red thread round its rim. Beside it a bench exactly as wide as the mat reaches, ruled into squares."; Step.LAY -> "The mat in two halves. ${yard.laid} half-ropes lie straight on the bench."; Step.FILL -> "On the bench ${yard.filled} of 5 lanes are full to the chalk line."; Step.SWING -> "A slice of the mat, open $open degrees, and the same rope straight on the bench."; Step.TAKE -> "A small box, 30 cm wide and 94 cm long, inside the place of the big one."; else -> "A straight box of rope on the bench, 157 cm long and 50 cm wide." }
    Canvas(Modifier.fillMaxSize().testTag("yard").semantics { contentDescription = says }.fingerFor(step, onDown = { p -> val c = cm(p); when (step) {
        Step.BET -> { val ok = c.x > BX - 12f; if (ok) onBet((c.y - TOP) / 50f); ok }
        Step.CUT -> { from = p; to = p; true }
        Step.LAY, Step.FILL -> { val hit = if (yard.odd != null) null else nearest(p); if (hit != null) { val l = hit.first; along = hit.second; grab = c; start = yard.home(l); yard.held = l; true } else step == Step.FILL && yard.chosen != null && c.x > BX - 4f }
        Step.SWING -> (c - mid).getDistance() < 64f; Step.READ -> true; else -> false } },
        onMove = { p, _ -> val c = cm(p); when (step) { Step.BET -> onBet((c.y - TOP) / 50f); Step.CUT -> to = p
            Step.LAY, Step.FILL -> yard.held?.let { hold(it, p); over = if (step == Step.FILL && c.x > BX - 6f) laneAt(c) else -1 }
            Step.SWING -> { val o = c - mid; val a = Math.toDegrees(kotlin.math.atan2(o.x.toDouble(), -o.y.toDouble())).let { abs(it) } * 2; onOpen(((a / 15).roundToInt() * 15).coerceIn(15, 180)) }; else -> {} } },
        onUp = { p, tapped -> val c = cm(p); when (step) {
            Step.CUT -> { val a = from; to = null; val m = px(mid); val v = p - a; val r = 50f * u
                if (!tapped && v.getDistance() > 0.5f * r) { val off = abs((m - a).x * v.y - (m - a).y * v.x) / v.getDistance(); val across = (a - m).let { q -> q.x * (p - m).x + q.y * (p - m).y } < 0; if (off < 20 * d && across && v.getDistance() > 1.1f * r) { var deg = Math.toDegrees(kotlin.math.atan2(-v.y.toDouble(), v.x.toDouble())).toFloat(); if (deg <= 0f) deg += 180f; onCut(deg) } else onCut(null) } }
            Step.LAY -> yard.held?.let { l -> yard.held = null; if (tapped || c.x > BX - 14f) onLay(l) else l.go(yard.home(l), still) }
            Step.FILL -> { val l = yard.held; yard.held = null; over = -1; if (l != null) { if (tapped) { l.put(yard.home(l)); yard.chosen = if (yard.chosen === l) null else l } else if (c.x > BX - 6f) onFill(l, laneAt(c)) else l.go(yard.home(l), still) } else if (tapped && c.x > BX - 4f) yard.chosen?.let { onFill(it, laneAt(c)) } }
            Step.READ -> if (tapped) { if (c.x > BX && c.x < BX + 50f && c.y < TOP + 12f) onShort() else if (c.x > BX - 14f && c.y < TOP + END + 4f) onLong() }
            else -> {} } })) {
        drawPath(leaves, SHADE)
        bench(pens, set, step, u, left, h, d, bet, hot)
        fun lie(l: Lie) = Lie(px(l.m), l.out, l.bend)
        // The mat, or the place where it lay.
        val c = px(mid)
        if (yard.cut == null) { drawCircle(Color(0x33402A10), 52f * u, c + Offset(3 * d, 5 * d)); rings(pens, c, u, 0.0, 50.0, 5); drawCircle(Hue.rim, 50f * u, c, style = Stroke(3.2f * d)); if (step == Step.WHICH) { drawCircle(Color.White, 30f * u, c, style = Stroke(2.5f * d)); if (chose.isEmpty() || chose == "outer") plate(set, "outer two", c + way(48f) * (40f * u), Hue.cover, d, 14f); if (chose.isEmpty() || chose == "inner") plate(set, "inner three", c, Hue.cover, d, 14f) }
            if (step != Step.WHICH) { drawCircle(Color.White, 5 * d, c); drawCircle(Hue.reach, 3.2f * d, c) }
            if (step == Step.BET) { drawLine(Hue.reach, c, c + way(200f) * (50f * u), 3 * d, StrokeCap.Round); if (deep > 1) plate(set, "50 cm", c + way(200f) * (27f * u), Hue.reach, d, 15f) }
            to?.let { e -> drawLine(Color.White, from, e, 6 * d, StrokeCap.Round); drawLine(Hue.deep, from, e, 2.5f * d, StrokeCap.Round, pens.long) } ?: if (step == Step.CUT) { val z = way(68f) * (62f * u); drawLine(Hue.deep.copy(alpha = 0.55f), c - z, c + z, 2 * d, pathEffect = pens.fine) } else Unit }
        else if (step != Step.SWING) { drawCircle(Hue.ink.copy(alpha = 0.16f), 50f * u, c, style = Stroke(1.5f * d, pathEffect = pens.fine))
            // The red thread: half of it follows each half of the mat, and in the end lies along each long side.
            for (half in 0..1) { val run = if (half == yard.first || yard.first < 0 && half == 0) thread else both; val dir = yard.dir(half); val a = Lie(mid + way(dir) * (50f + APART), dir, 180f); val x = if (half == yard.first) BX - 0.6f else BX + 50.6f; val k = mix(a, Lie(Offset(x, TOP + END / 2), yard.flatOut(dir), 0f), ease(run)); val z = lie(k); val r = Mat.END.toFloat() * u
                if (abs(z.bend) < 1f) drawLine(Hue.rim, z.m - Offset(0f, r / 2), z.m + Offset(0f, r / 2), 3.6f * d, StrokeCap.Round) else { val q = r / (z.bend * PI / 180).toFloat(); val o = z.m - way(z.out) * q; drawArc(Hue.rim, -z.out - z.bend / 2, z.bend, false, o - Offset(q, q), Size(2 * q, 2 * q), style = Stroke(3.6f * d, cap = StrokeCap.Round)) } }
            if (long && step == Step.READ) { val dir = yard.dir(yard.first); drawArc(Hue.rim, -dir - 90f, 180f, false, c - Offset(50f * u, 50f * u), Size(100f * u, 100f * u), style = Stroke(5 * d, cap = StrokeCap.Round)); plate(set, "half the rim", c + way(dir) * (22f * u), Hue.rim, d, 14f) }
            if (short && step == Step.READ) { val dir = yard.dir(1 - yard.first); drawLine(Hue.reach, c, c + way(dir) * (50f * u), 4 * d, StrokeCap.Round); drawCircle(Hue.reach, 4 * d, c); plate(set, "radius", c + way(dir) * (24f * u) + Offset(0f, 12 * d), Hue.reach, d, 14f) } }
        when (step) {
            Step.THIN -> { val run = if (n == Mat.N) 1f else again; if (run < 0.12f) rings(pens, c, u, 0.0, 50.0, n) else unroll(pens, many, c, Box2(px(Offset(BX, TOP)), false), u, part(run, 0.12f, 1f)) }
            Step.TAKE -> { unroll(pens, many, c, Box2(px(Offset(BX, TOP)), false), u, 1f, alpha = 1f - 0.88f * ease(apart)); if (apart > 0.05f) unroll(pens, inner, c, Box2(px(Offset(BX, TOP)), false), u, 1f, alpha = ease(apart)); val k = ease(apart); val a = px(Offset(BX, TOP)); val z = Offset(30f * u, 94.25f * u)
                pens.a.rewind(); pens.a.moveTo(a.x + z.x, a.y); pens.a.lineTo(a.x + 50 * u, a.y); pens.a.lineTo(a.x + 50 * u, a.y + END * u); pens.a.lineTo(a.x, a.y + END * u); pens.a.lineTo(a.x, a.y + z.y); pens.a.lineTo(a.x + z.x, a.y + z.y); pens.a.close(); drawPath(pens.a, Hue.coirEdge.copy(alpha = 0.75f * k)); drawPath(pens.a, Hue.coir.copy(alpha = k), style = Stroke(3 * d))
                drawRect(Color.White.copy(alpha = k), a, Size(z.x, z.y), style = Stroke(3 * d)); if (k > 0.6f) { plate(set, "inner 3", a + z / 2f, Hue.cover, d, 14f); plate(set, "outer 2", a + Offset(25 * u, 125 * u), Hue.cover, d, 14f) }
                rings(pens, c, u, 0.0, 50.0, 5, alpha = k); drawCircle(Color.White.copy(alpha = k), 30f * u, c, style = Stroke(3 * d)) }
            Step.SWING -> { rings(pens, c, u, 0.0, 50.0, 5, alpha = 0.32f); for (s in slice.strands) rope(pens, Lie(c + way(s.dir.toFloat()) * (s.rho * u).toFloat(), s.dir.toFloat(), s.turn.toFloat()), (s.long * u).toFloat(), (s.wide * u).toFloat(), toneOf((s.lo / 10).toInt()), 1f, (s.lo / 10).toInt() % 2 == 1)
                unroll(pens, slice, c, Box2(px(Offset(BX, TOP)), false), u, 1f); val r = 50f * u; drawArc(Hue.rim, -90f - swing / 2, swing, false, c - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(5 * d)); val e = px(Offset(BX - 0.6f, TOP)); drawLine(Hue.rim, e, e + Offset(0f, (slice.long * u).toFloat()), 4 * d); drawLine(Hue.rim, e + Offset(51.2f * u, 0f), e + Offset(51.2f * u, (slice.long * u).toFloat()), 4 * d)
                val a = way(90f - swing / 2); val b = way(90f + swing / 2); drawLine(Color.White, c, c + a * r, 3 * d); drawLine(Color.White, c, c + b * r, 3 * d); grip(c + a * r, d, Hue.deep); grip(c + b * r, d, Hue.deep); plate(set, "$open°", c + way(270f) * (16 * d), Hue.deep, d, 17f) }
            else -> if (yard.cut != null) for (l in yard.ropes.sortedBy { if (it === yard.held || it === yard.odd) 2 else if (it.s < 1f) 1 else 0 }) { val up = l === yard.chosen; val z = lie(l.lie); val m = if (up) z.copy(m = z.m + way(z.out) * (5 * d)) else z; if (up || l === yard.held) rope(pens, m.copy(m = m.m + Offset(4 * d, 6 * d)), l.long * u, 10f * u, Tone(Color(0x40301F0C), Color(0x40301F0C)), twist = false)
                rope(pens, m, l.long * u, 10f * u, toneOf(l.k - 1), 1f, l.k % 2 == 0)
                if (l === yard.odd && l.s > 0.8f) { val far = Mat.over(5 - l.lane, l.k).toFloat(); val x = px(Offset(BX + l.lane * 10f, TOP + END)); if (far > 0) { val bar = min(far * u, h - x.y); drawRect(Color(0xB3C3122E), x, Size(10f * u, bar)); drawRect(Color.White, x, Size(10f * u, bar), style = Stroke(1.6f * d)) } else drawRect(Color.White, Offset(x.x, x.y + far * u), Size(10f * u, -far * u), style = Stroke(2.4f * d, pathEffect = pens.fine)) } } }
        if (step == Step.LAY || step == Step.FILL) for (l in yard.ropes) if (l.half == yard.first && l.lane >= 0 && l.s >= 1f && yard.ropes.none { it.lane == l.lane && it !== l }) { val b = set.set(nice(l.long.toDouble(), 0), org.navgurukul.geometry.kit.display(12.5f.spx(), Hue.chalk)); val o = px(Offset(BX + l.lane * 10f + 5f, TOP + l.long)); b.draw(this, Offset(o.x - b.w / 2, o.y + 4 * d)) }
        if (over >= 0) drawRect(Color.White, px(Offset(BX + over * 10f, TOP)), Size(10f * u, END * u), style = Stroke(3 * d))
        if (step == Step.READ) { val a = px(Offset(BX, TOP)); val at = a + Offset(-2 * d, END * u * 0.5f); plate(set, if (long) (if (deep <= 1) "157 cm" else "πr") else "?", at, Hue.rim, d, 18f, side = -1); if (short) drawLine(Hue.reachLight, a, a + Offset(50 * u, 0f), 6 * d, StrokeCap.Round) else drawLine(Color.White, a, a + Offset(50 * u, 0f), 3 * d, pathEffect = pens.long); plate(set, if (short) (if (deep <= 1) "50 cm" else "r") else "?", a + Offset(25 * u, 0f), Hue.reach, d, 18f) }
        if (step == Step.THIN || step == Step.SWING) { val a = px(Offset(BX, TOP)); if (step == Step.THIN) plate(set, "πr", a + Offset(-2 * d, END * u * 0.5f), Hue.rim, d, 18f, side = -1); plate(set, "r", a + Offset(25 * u, 0f), Hue.reach, d, 18f) }
    }
    // Ways to reach everything without pulling.
    if (step == Step.LAY || step == Step.FILL) for (l in yard.ropes) if (l.lane < 0 && (yard.first < 0 || (l.half == yard.first) == (step == Step.LAY)) && yard.odd == null) QuietSpot("Half-rope ${l.k}, ${nice(l.long.toDouble(), 0)} cm" + if (yard.first < 0) (if (l.half == 0) ", first half" else ", second half") else "", px(yard.home(l).m)) { if (step == Step.LAY) onLay(l) else yard.chosen = if (yard.chosen === l) null else l }
    if (step == Step.FILL && yard.chosen != null) for (j in 0..4) if (yard.ropes.none { it.fits && it.lane == j }) QuietSpot("Lane ${j + 1}, ${nice(Mat.long(5 - j), 0)} cm of rope in it", px(Offset(BX + j * 10f + 5f, TOP + END * 0.9f)), 24.dp) { yard.chosen?.let { onFill(it, j) } }
    if (step == Step.READ) { QuietSpot("The long side of the box", px(Offset(BX - 5f, TOP + END / 2)), onTap = onLong); QuietSpot("The wide end of the box", px(Offset(BX + 25f, TOP)), onTap = onShort) }
    // The writing that the work has earned, in the free place under the mat.
    val sums = when (step) { Step.READ -> if (!long || !short) emptyList() else if (deep <= 1) listOf("half the 'rim' × 'radius'", "157 × 50 ≈ '7,850 cm²'") else listOf("'πr' × 'r' = 'πr²'", "50π × 50 = '2500π cm²'"); Step.THIN -> listOf("$n ropes", "'πr' × 'r' = 'πr²'"); Step.TAKE -> listOf("inner 3: π × 30² = '900π'", "outer 2: 2500π − 900π", "= '1600π'"); Step.SWING -> share(open).let { (a, b) -> val s = "$a/$b"; listOf("$open/360 = $s of a turn", "'arc': $s of 100π", "'sector': $s of 2500π") }; else -> emptyList() }
    if (sums.isNotEmpty()) Column(Modifier.offset(x = with(dens) { (left + 1.5f * u).toDp() }, y = with(dens) { min((mid.y + 54f) * u, h - (sums.size * 37 + 6) * d * dens.fontScale).toDp() }).width(with(dens) { (102f * u).toDp() }), Arrangement.spacedBy(5.dp), Alignment.CenterHorizontally) { for (s in sums) Sum(s, 15) } }

private fun Float.spx() = androidx.compose.ui.unit.TextUnit(this, androidx.compose.ui.unit.TextUnitType.Sp)
private fun DrawScope.bench(p: Pens, set: GeoSetter, step: Step, u: Float, left: Float, h: Float, d: Float, bet: Float, hot: Boolean) { val x = left + BX * u; val y = TOP * u; val w = 50f * u
    drawRect(Color(0x33402A10), Offset(x - 1 * u, 0f), Size(w + 6 * u, h)); drawRect(Hue.benchDark, Offset(x - 2.4f * u, 0f), Size(w + 4.8f * u, h)); drawRect(Hue.bench, Offset(x, 0f), Size(w, h))
    var k = 0; while (y + k * w <= h) { drawLine(Hue.chalk.copy(alpha = 0.85f), Offset(x, y + k * w), Offset(x + w, y + k * w), 1.8f * d); if (step <= Step.BET && y + (k + 0.5f) * w < h) { val b = set.set("${k + 1}", display(20f)); b.draw(this, Offset(x + w / 2 - b.w / 2, y + (k + 0.5f) * w - b.h / 2)) }; k++ }
    drawLine(Hue.chalk.copy(alpha = 0.85f), Offset(x, y), Offset(x, h), 1.8f * d); drawLine(Hue.chalk.copy(alpha = 0.85f), Offset(x + w, y), Offset(x + w, h), 1.8f * d)
    if (step >= Step.LAY && step != Step.SWING) for (i in 1..4) drawLine(Hue.chalk.copy(alpha = 0.28f), Offset(x + i * 10 * u, y), Offset(x + i * 10 * u, h), 1f * d)
    if (step == Step.BET) { val far = y + bet * w > h - 12 * d; val e = if (far) h else y + bet * w; drawRect(Hue.coir.copy(alpha = 0.42f), Offset(x, y), Size(w, e - y)); if (far) arrowTo(Offset(x + w / 2, h - 44 * d), Offset(x + w / 2, h - 8 * d), Color.White, d, 4f) else { drawLine(Color.White, Offset(x - 5 * d, e), Offset(x + w + 4 * d, e), 4 * d, StrokeCap.Round); grip(Offset(x + w / 2, e), d, Hue.deep) }; plate(set, halves(bet.toDouble()), Offset(x + w - 4 * d, min(e, h) - 20 * d), Hue.cover, d, 19f, side = -1) }
    if (step >= Step.FILL && step <= Step.TAKE) { val e = y + END * u; drawLine(Color.White, Offset(x - 6 * d, e), Offset(x + w + 5 * d, e), 3.4f * d, StrokeCap.Round) } }
private fun display(size: Float) = org.navgurukul.geometry.kit.display(size.spx(), Hue.chalk.copy(alpha = 0.7f))
