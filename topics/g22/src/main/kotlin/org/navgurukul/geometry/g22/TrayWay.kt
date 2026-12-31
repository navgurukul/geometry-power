package org.navgurukul.geometry.g22

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sqrt

// "One tray for both". You only try to stop the spilling, and you have made a square corner.

@Composable
internal fun TrayWay(stage: Stage) { var at by remember { mutableIntStateOf(0) }; var bet by remember { mutableDoubleStateOf(3.0) }
    key(at) { when {
        stage.depth <= 1 -> when (at) {
            0 -> Round(stage, 3.0, 4.0, 2.6, Lines("Pull the big tray until it is just wide enough for 'both'. Then pour.", set = "Full to the 'rim'! Now slide the wooden 'block' into the gap.", fits = "Click. You only stopped the spilling, and made a 'square corner'!", next = "Was it luck?")) { at = 1 }
            1 -> Round(stage, 2.0, 3.0, 2.0, Lines("Two other trays. Pull, pour, and find the width that is just right.", set = "Full again. Will the 'block' fit the gap this time?", fits = "It fits again. So the corner was no luck.", next = "Use the block")) { at = 2 }
            2 -> Round(stage, 2.0, 4.0, 3.4, Lines("Now the 'block' stands first. Make the big tray reach 'just' across, then pour.", full = "With a 'square corner' the trays match."), tool = true) { at = 3 }
            else -> Bare(stage, 2.0, 4.0) { stage.done(Keep.trays(3, 4)) } }
        stage.depth == 2 -> when (at) {
            0 -> Bet(stage, 2, 3) { bet = it; at = 1 }
            1 -> Round(stage, 2.0, 3.0, bet, Lines("Change the width until nothing runs over, and nothing stays bare.", set = "'9' and '4' ladles just fill it. Does the 'block' fit the gap?", fits = "Click. The big tray holds both when the corner is 'square'.", next = "How wide is it?"), poured = true) { at = 2 }
            2 -> Finer(stage, 13) { at = 3 }
            else -> Bare(stage, 2.0, 3.0) { stage.done(Keep.name(2, 3)) } }
        else -> when (at) {
            0 -> Hidden(stage) { at = 1 }
            1 -> { val q = remember { Make.kind(stage.rng) }; AskView(stage, q) { at = 2 } }
            else -> Bare(stage, 3.0, 4.0) { stage.done(Keep.reverse()) } } } } }

/** A guess, before anything is poured. */
@Composable
private fun Bet(stage: Stage, a: Int, b: Int, onDone: (Double) -> Unit) { var typed by remember { mutableStateOf("") }; val t = remember { Table(a.toDouble(), b.toDouble(), 3.0) }; val q = remember { ThirdLong(a, b, null, "", false) }; LaunchedEffect(Unit) { stage.asked() }
    Hall("Pour both into 'one' square tray, just as deep. How many hands 'wide'?", SHED, light = true, pad = { Keys(typed, { typed = it }, "hands") { val g = q.hear(it) ?: return@Keys
        // A bet of 4 for 3.6 is a good bet, not a mistake: the pouring will tell.
        if (q.again(it) == null) stage.answered(q, g, stage = 2, turned = 0.0, look = org.navgurukul.geometry.core.learn.Look.of(t.trio.let { x -> listOf(x.l, x.k, x.r) })); onDone(read(it)!!) } }) {
        Pair2(t.a, t.b) } }
/** The two small trays, full, side by side. */
@Composable
private fun androidx.compose.foundation.layout.BoxWithConstraintsScope.Pair2(a: Double, b: Double) { val d = LocalDensity.current.density; val set = rememberGeo(); val path = remember { Path() }; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val s = 0.8
    val plot = remember(w, h) { Plot(Rect(24 * d, 30 * d, w - 24 * d, h - 40 * d), Span(P(0.0, 0.0), P(a + b + s, b))) }; val one = listOf(P(0, 0), P(a, 0), P(a, a), P(0.0, a)); val two = listOf(P(a + s, 0.0), P(a + b + s, 0.0), P(a + b + s, b), P(a + s, b))
    Canvas(Modifier.fillMaxSize().semantics { contentDescription = "Two full trays, ${num(a)} and ${num(b)} hands wide." }) { boards(d); tray(plot, one, Side.A, path, d, 1f, a); tray(plot, two, Side.B, path, d, 1f, b); label(set, num(a), plot.at(P(a / 2, 0.0)) + Offset(0f, 22 * d), d, Hue.a); label(set, num(b), plot.at(P(a + s + b / 2, 0.0)) + Offset(0f, 22 * d), d, Hue.b) } }

/** The ruler under a glass that goes in and in: no mark on it ever holds exactly [n], so that width gets a name. */
@Composable
internal fun Finer(stage: Stage, n: Int, onDone: () -> Unit) { val truth = sqrt(n.toDouble()); var zoom by remember { mutableIntStateOf(1) }; var at by remember { mutableDoubleStateOf(floor(truth * 10) / 10 + if (stage.rng.nextBoolean()) 0.3 else -0.2) }; val step = 10.0.pow(-zoom); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val low = floor(truth / step + 1e-9) * step
    var base by remember { mutableDoubleStateOf(floor(truth)) }; val glide = remember { Animatable(0f) }; val still = stage.still; val close = abs(at - low) < step * 0.4 || abs(at - low - step) < step * 0.4; val last = zoom >= 4; fun show(v: Double) = "%.${zoom}f".format(java.util.Locale.ROOT, v)
    fun go(v: Double) { val r = Math.round(v / step) * step; val k = r.coerceIn(base, base + 10 * step); if (abs(k - at) > step * 0.1) { at = k; sounds.note(300.0 + 200 * (k - base) / (10 * step), 40, 0.10f); if ((k * k > n) != ((k - step) * (k - step) > n)) buzz() } }
    LaunchedEffect(zoom) { if (zoom > 1) { if (!still) { glide.snapTo(0f); glide.animateTo(1f, tween(520)) } else glide.snapTo(1f) } else glide.snapTo(1f) }
    val hold = at * at; val places = minOf(6, 2 * zoom); val held = "%.${places}f".format(java.util.Locale.ROOT, hold)
    val say = when { last && close -> "It 'never' lands on $n. But the width is there, so it gets a name: '√$n'."; close && at > low + step * 0.5 -> "One mark back holds too little, this one too much. Look 'between' them."; close -> "This mark holds too little, the next one too much. Look 'between' them."; zoom == 1 -> "Which mark on the ruler holds exactly '$n' ladles? Pull the pointer."; else -> "Ten finer marks. Does one of them hold exactly '$n'?" }
    Hall(say, SHED, light = true, high = 138, pad = { Sum("${show(at)} × ${show(at)} = '${held}'", light = true); if (last && close) Go("Go on", onClick = onDone) else Reach { Hold("−", "One mark back", at > base + step * 0.1) { go(at - step) }; Hold("+", "One mark on", at < base + 9.9 * step) { go(at + step) }; Go("Look closer", close) { base = low; at = low + if (stage.rng.nextBoolean()) step * 0.2 else step * 0.8; zoom++; sounds.pop() } } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val path = remember { Path() }; val x0 = 34 * d; val x1 = w - 34 * d; fun x(v: Double) = (x0 + (x1 - x0) * ((v - base) / (10 * step))).toFloat()
            val s = minOf(h - 190 * d, w - 110 * d, 270 * d).coerceAtLeast(70 * d); val y = (h - s - 128 * d) / 2 + s + 66 * d
        Canvas(Modifier.fillMaxSize().testTag("ruler").semantics { contentDescription = "A ruler from ${show(base)} to ${show(base + 10 * step)}. The pointer is at ${show(at)}, which holds $held." }.stroke(zoom, onDown = { p -> go(base + (p.x - x0) / (x1 - x0) * 10 * step); true }, onMove = { p, _ -> go(base + (p.x - x0) / (x1 - x0) * 10 * step) })) { val u = d; boards(u)
            // The tray whose width is being read, filled as far as n ladles go.
            val c = Offset(w / 2, y - 58 * u - s / 2); val plot = Plot(Rect(c, s / 2), Span(P(0, 0), P(1, 1))); tray(plot, listOf(P(0, 0), P(1, 0), P(1, 1), P(0, 1)), Side.C, path, u, minOf(1.0, n / hold).toFloat(), at)
            val k = ease(glide.value); val open = (x1 - x0) * k; val mid = x(at)
            drawRoundRect(Color.Black.copy(alpha = 0.3f), Offset(12 * u, y - 24 * u), Size(w - 24 * u, 66 * u), androidx.compose.ui.geometry.CornerRadius(10 * u)); drawRoundRect(Color(0xFFF0C979), Offset(12 * u, y - 28 * u), Size(w - 24 * u, 66 * u), androidx.compose.ui.geometry.CornerRadius(10 * u))
            for (i in 0..10) { val px = mix(mid, x0 + (x1 - x0) * i / 10f, (open / (x1 - x0))); val tall = if (i % 5 == 0) 26 else 17; drawLine(Hue.ink, Offset(px, y - 28 * u), Offset(px, y - (28 - tall) * u), 2.2f * u); if (i % 5 == 0) { val st = display(15.sp, Hue.ink); val text = show(base + i * step); val half = set.set(text, st).w / 2 + 20 * u; geo(set, text, Offset(px.coerceIn(half, w - half), y + 14 * u), st) } }
            // Where too little turns into too much.
            for (i in 0..10) { val v = base + i * step; val px = x(v); val much = v * v > n + 1e-12; drawCircle(if (much) Hue.b else Hue.a, (if (abs(v - at) < step * 0.4) 5.5f else 3f) * u, Offset(px, y - 38 * u), alpha = if (abs(v - at) < step * 1.4) 1f else 0.45f) }
            drawLine(Color(0xFF9347DD), Offset(mid, y - 52 * u), Offset(mid, y + 30 * u), 3 * u, StrokeCap.Round); handle(Offset(mid, y + 44 * u), Offset(1f, 0f), u) } } }

/** The corner lies under a cloth. What the pouring did says what sort of corner it is. */
@Composable
private fun Hidden(stage: Stage, onDone: () -> Unit) { val cases = remember { listOf(Triple(3.0, 3.0, 3.6), Triple(2.0, 4.0, 5.2), Triple(3.0, 4.0, 5.0)).shuffled(stage.rng) }; var i by remember { mutableIntStateOf(0) }; val scope = rememberCoroutineScope(); val sounds = LocalSounds.current; val still = stage.still
    key(i) { val (a, b, c) = cases[i]; val t = remember { Table(a, b, c).also { it.cloth = 1f } }; val q = remember { CornerKind(a, b, c) }; var given by remember { mutableStateOf<String?>(null) }; var ready by remember { mutableStateOf(false) }; val over = t.pour.end
        LaunchedEffect(Unit) { if (!still) Animatable(0f).animateTo(1f, tween(1900)) { t.run = value }; t.run = 1f; ready = true; stage.asked() }
        fun say(g: String) { if (given != null || !ready) return; given = g; if (g == q.answer) sounds.good() else sounds.thud(); stage.answered(q, g, stage = 3, turned = 0.0, guess = 1 / 3.0, look = org.navgurukul.geometry.core.learn.Look.of(t.trio.let { x -> listOf(x.l, x.k, x.r) })); scope.launch { if (!still) { Animatable(1f).animateTo(0f, tween(700)) { t.cloth = value }; Animatable(0f).animateTo(1f, tween(500)) { t.set = value } }; t.cloth = 0f; t.set = 1f; sounds.strikes(18.0, 420.0, 520.0) } }
        val seen = when (over) { Pour.End.OVER -> "It ran over"; Pour.End.FULL -> "It is just full"; else -> "Part stays bare" }
        Hall(if (!ready) "A cloth hides the corner. Watch what the pouring does." else if (given == null) "$seen. Is the 'hidden' corner square, narrower or wider?" else when (over) { Pour.End.OVER -> "The block is stopped: the corner is 'narrower' than square."; Pour.End.FULL -> "The block fits. The trays match, so the corner is 'square'."; else -> "The block leaves a gap: the corner is 'wider' than square." }, SHED, light = true, high = 138, pad = {
            if (ready) Sum(q.sum, light = true); if (given == null) Reach { for ((id, name) in listOf(Corner.NARROW to "Narrower", Corner.SQUARE to "Square", Corner.WIDE to "Wider")) Pick(name, enabled = ready) { say(id) } } else Go(if (i < 2) "Next" else "Go on", t.set >= 1f) { if (i < 2) i++ else onDone() } }) {
            Counter(t, i, still, c, c, block = if (given != null) 1 else 0, pouring = !ready, width = false) } } }

/** The trays are lifted away and the triangle turns. Where did the big one stand? */
@Composable
internal fun Bare(stage: Stage, a: Double, b: Double, onDone: () -> Unit) { val still = stage.still; val c = sqrt(a * a + b * b); val home = remember { Trio(a, b, c).let { listOf(it.k, it.l, it.r) } }
    val sat = remember { stage.sit(home) }; val turn = remember { val was = (home[1] - home[0]).dir; val now = (sat.ps[1] - sat.ps[0]).dir; ((now - was + 540).mod(360.0)) - 180 }; val go by rememberRun(true, still, 1300); var tapped by remember { mutableIntStateOf(-1) }; val zoom = remember { Animatable(0f) }; val sounds = LocalSounds.current; val scope = rememberCoroutineScope()
    val right = tapped == 2; val q = remember { LongSide(if (a < b) a.toInt() else b.toInt(), maxOf(a, b).toInt(), LongSide.Inside.ALONE, true, false, "KLR") }; var told by remember { mutableStateOf(false) }
    fun tap(i: Int) { if (right || go < 1f) return; tapped = i; if (i == 2) sounds.good() else sounds.thud(); if (!told) { told = true; stage.answered(q, listOf("KL", "KR", "LR")[i], guess = 1 / 3.0, look = sat.look, stage = 2, turned = abs(turn)) }; scope.launch { if (still) zoom.snapTo(1f) else { zoom.snapTo(0f); zoom.animateTo(1f, tween(500)) } } }
    LaunchedEffect(go >= 1f) { if (go >= 1f) stage.asked() }
    val say = when { go < 1f -> "The trays are lifted away…"; right -> if (stage.depth <= 1) "Yes! The side 'c:facing' the square corner. Its name is the 'c:hypotenuse'." else "Yes: the side 'c:facing' the square corner, the 'c:hypotenuse'."; tapped >= 0 -> "A small tray stood there: ${num(if (tapped == 0) a * a else b * b)} ladles. The big one held 'c:${num(c * c)}'."; else -> "The trays are gone. On which side did the 'big' one stand? Tap it." }
    Hall(say, SHED, light = true, high = 138, pad = { if (right) { Sum(if (stage.depth <= 1) "'a:${num(a * a)}' + 'b:${num(b * b)}' = 'c:${num(c * c)}'" else "'a:a²' + 'b:b²' = 'c:c²'", light = true); Go("Done", onClick = onDone) } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val path = remember { Path() }; val set = rememberGeo(); val mid = centroid(home); val now = home.map { spin(it, mid, turn * ease(go)) }; val end = remember { home.map { spin(it, mid, turn) } }
        fun trays(ps: List<P>) = listOf(squareOn(ps[0], ps[1], ps[2]), squareOn(ps[0], ps[2], ps[1]), squareOn(ps[1], ps[2], ps[0]))
            val near = remember { Span.of(end) }; val whole = remember { Span.of(trays(end).flatten()) }; val views = remember { arrayOf(near, near) }
        remember(tapped) { views[0] = views[1]; if (tapped >= 0) views[1] = if (tapped == 2) whole else Span.of(end + trays(end)[tapped]); 0 }
        val plot = Plot(Rect(26 * d, 18 * d, w - 26 * d, h - 18 * d), if (tapped < 0) mix(near, whole, 1 - ease(go).toDouble()) else mix(views[0], views[1], zoom.value.toDouble())); val ends = listOf(1, 2); val lines = listOf(now[0] to now[1], now[0] to now[2], now[1] to now[2])
        Canvas(Modifier.fillMaxSize().testTag("bare").semantics { contentDescription = "A triangle with the wooden block in its square corner." }.stroke(tapped, onDown = { true }, onUp = { p, t -> if (t) { val q2 = plot.back(p); lines.indices.minByOrNull { gapToPiece(q2, lines[it].first, lines[it].second) }?.let { if (gapToPiece(q2, lines[it].first, lines[it].second) < plot.steps(40 * d)) tap(it) } } })) { val u = d; boards(u); val ts = trays(now); val off = 1 - ease(go)
            for ((i, s) in Side.entries.withIndex()) { val hands = listOf(a, b, c)[i]; if (off > 0.01f) tray(plot, ts[i], s, path, u, 0f, hands, faint = off); if (tapped == i || right) tray(plot, ts[i], s, path, u, 1f, hands, faint = zoom.value) }
            path.trace(plot, now); drawPath(path, Color(0xFFFFE9BF).copy(alpha = 0.16f)); block(Block.into(now[ends[1]], now[0], now[ends[0]], minOf(a * b / (a + b) * 0.88, 36 * d / plot.scale.toDouble())).corners.map(plot::at), path, u, true)
            for ((i, l) in lines.withIndex()) stick(plot.at(l.first), plot.at(l.second), if (right || tapped == i) Side.entries[i].rim else Hue.cream, u, 8f)
            if (tapped >= 0) for (i in 0..2) if (right || tapped == i) label(set, num(listOf(a * a, b * b, c * c)[i]), plot.at(centroid(ts[i])), u, Side.entries[i].ink) }
        if (go >= 1f && !right) for ((i, l) in lines.withIndex()) QuietSpot(listOf("First side", "Second side", "Third side")[i], plot.at(mid(l.first, l.second))) { tap(i) } } }

/** What a learner takes away: only what they have done themselves. */
internal object Keep {
    private const val RULE = "a² + b² = c²"
    fun trays(a: Int, b: Int) = Keepsake("The side facing a square corner is the 'hypotenuse'. Its square holds exactly what the other two squares hold.", RULE, "Your trays: ${a * a} + ${b * b} = ${a * a + b * b}")
    fun name(a: Int, b: Int) = Keepsake("A square that holds ${a * a + b * b} has a side with a name: '√${a * a + b * b}'. It faces the square corner, and it is called the 'hypotenuse'.", RULE, "${a * a} + ${b * b} = ${a * a + b * b}, so the side is ${sided(a * a + b * b)}")
    fun reverse() = Keepsake("It works backwards too. If the two small squares match the big one, the corner is 'square'. If they hold more, it is narrower; if less, wider.", RULE, "9 + 16 = 25: square. 9 + 9 is more than 12.96: narrower")
    fun light(a: Int, b: Int) = Keepsake("Four equal shutters slide, and the light stays the same: one tilted square, or two upright ones.", RULE, "${(a + b) * (a + b)} − ${2 * a * b} = ${a * a + b * b} = ${a * a} + ${b * b}")
    fun letters() = Keepsake("For any two sides at a square corner, the same four shutters leave c², or a² and b². So they are equal.", RULE, "(a + b)² − 2ab = a² + b²")
    fun across() = Keepsake("Straight across is shorter than round the corner, and the squares say how long: 3 and 4 patches make 5.", RULE, "240 and 320 round the corner is 560. Straight across is 400")
    fun moved() = Keepsake("First find the square corner. The side that faces it is the long one: add to find it, take away to find another.", "c² − a² = b²", "6 and 10 with the corner between: √136. Corner at the end of the 6: 8")
    /** All three ropes of 12 gaps were found and tried. */
    fun rope() = Keepsake("A rope pulled to 3, 4 and 5 lays out a square corner, because 9 + 16 = 25. No other rope of 12 gaps does.", RULE, "2, 5, 5 and 4, 4, 4 stand open too, but narrower")
    /** Two ropes were laid out by hand: 3, 4, 5 and [s]. */
    fun ropes(s: List<Int>) = Keepsake("A rope pulled to 3, 4 and 5 lays out a square corner, because 9 + 16 = 25. A longer rope can do it too, when its squares match.", RULE, "Your rope of ${s.sum()}: ${s[0] * s[0]} + ${s[1] * s[1]} = ${s[2] * s[2]}")
    fun shell() = Keepsake("Each new triangle adds 1 to the square on its long side. So the ribs are √2, √3, √4…, and √4 is just 2.", "√n × √n = n", "√9 is 3, not 4½. √10 is a little more than 3")
    /** Only what was really set: sticks along both sides, one leaning, or both kinds. */
    fun game(asked: String, along: Boolean, lean: Boolean) = when { along && lean -> Keepsake("Along both sides of a square corner, the squares add up. Leaning across, the leaning one is the biggest, so take away.", "c² − a² = b²", asked)
        lean -> Keepsake("The leaning stick faces the square corner, so its square is the biggest. Take one away to find the other.", "c² − a² = b²", asked)
        else -> Keepsake("Along both sides of a square corner, the squares add up: the side across holds both.", RULE, asked) }
    fun never(n: Int) = Keepsake("Some numbers are out of reach: no two squares of whole numbers add up to $n, and no two are $n apart.", "a² + b² ≠ $n", "For $n, no two whole sticks will do")
    fun mended(bug: String) = when (bug) {
        Bug.ADD -> Keepsake("Adding the two sides gives the way round. Straight across is always shorter.", RULE, "3 and 4: round is 7, across is 5")
        Bug.DOUBLE -> Keepsake("5² is a square 5 wide, 5 rows of 5. It is not 5 × 2.", "5² = 25", "5 and 12: 25 + 144 = 169, so 13")
        Bug.STOP -> Keepsake("a² + b² is what the big square holds. Its side is the root of that.", "√169 = 13", "5 and 12 make 13, not 169")
        Bug.HALF -> Keepsake("The root of a number is the side of its square, not half of it.", "√36 = 6", "A tray for 36 is 6 wide. One 18 wide holds 324")
        Bug.WRONG -> Keepsake("The side facing the square corner is longer than both others.", RULE, "5 and 12 at the corner: 13 faces it")
        Bug.ALWAYS -> Keepsake("Know the long side already? Then take away.", "c² − a² = b²", "Long side 10, another 6: 100 − 36 = 64, so 8")
        Bug.NOCORNER -> Keepsake("a² + b² = c² is true for a 'square' corner only.", RULE, "3 and 4 at 60° give √13, not 5")
        else -> Keepsake("When the squares don't match there is still a triangle, if the short sides reach. Its corner is just not square.", "a + b > c", "12, 18 and 20 close, with a corner of ${num(Trio.corner(12.0, 18.0, 20.0), 0)}°") } }
