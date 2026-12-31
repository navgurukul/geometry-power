package org.navgurukul.geometry.g01

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** One question, answered once: then the scene shows why, and a tap goes on. */
@Composable
internal fun AskOne(stage: Stage, p: Problem, button: String = "Next", onDone: () -> Unit) = when (p) {
    is Straight -> AskStraight(stage, p, button, onDone); is OnIt -> AskOnIt(stage, p, button, onDone = onDone); is WhoOut -> AskWhoOut(stage, p, button, onDone); is CutTape -> AskTape(stage, p, button, onDone)
    is Fence -> AskFence(stage, p, button, onDone); is SameRope -> AskSame(stage, p, button, onDone); is Detour -> AskDetour(stage, p, button, onDone); is HowMany -> AskLines(stage, p, button, onDone); else -> error("Not a question for this topic: ${p.family}") }

/** Thoughts to go on with, one at a time. None of them holds an answer. */
private fun hints(p: Problem, depth: Int): List<String> = when (p) {
    is Straight -> listOf("Think of a thread pulled from end to end.", "Turn the phone and look along each one.")
    is OnIt -> if (depth <= 2) listOf("Does the rope 'start' at its first letter?", "And at the other end: 'stop', or run past?") else listOf("How many 'ends' does it have?", "Try one post: do you pass it on the way?")
    is SameRope -> if (depth <= 2) listOf("Look at the sign: does it 'stop', or run on?", "Which posts does each name cover?") else listOf("Which posts does each name cover?", "Where does each 'ray' start?")
    is CutTape -> listOf("Count the steps from the first end."); is Fence -> listOf("How many steps from the first to the last?", "Try it with only two ${p.what.many}.")
    is Detour -> listOf("Walk it with a finger, stop and all.", "Is any piece of road walked 'twice'?"); is HowMany -> listOf("Start with all the lines through A.", "Do two of your lines lie in one place?"); else -> emptyList() }

/** The words above a question, with a nudge under them once it was asked for. */
private class Ask(val hints: List<String>) { var open by mutableIntStateOf(0); val more get() = hints.getOrNull(open - 1); val left get() = open < hints.size }
@Composable private fun rememberAsk(stage: Stage, p: Problem): Ask { LaunchedEffect(p) { stage.asked() }; return remember(p) { Ask(hints(p, stage.depth)) } }
@Composable private fun Thought(a: Ask) { if (a.left) Nudge { a.open++ } }
/** "K", "K and M", "K, M and P". */
internal fun list(cs: Collection<Char>) = cs.sorted().let { if (it.size < 2) it.joinToString("") else it.dropLast(1).joinToString(", ") + " and " + it.last() }

// ------------------------------------------------------------------------------------------------ straight

private const val RUT = 4f
/** One track as two wheel ruts, from [a] to [b], its middle [off] pixels to the left of the straight way. */
private fun DrawScope.track(a: Offset, b: Offset, off: Float) { val d = density; val n = (b - a).unit().left; for (s in listOf(-1f, 1f)) { val q = shape { val p = a + n * (s * RUT * d); val e = b + n * (s * RUT * d); val c = (p + e) / 2f + n * (off * 2); moveTo(p.x, p.y); quadraticTo(c.x, c.y, e.x, e.y) }
    drawPath(q, Color.White, style = Stroke(5f * d, cap = StrokeCap.Round)); drawPath(q, Color(0xFF8A7F6C), style = Stroke(3.2f * d, cap = StrokeCap.Round)) } }

@Composable
private fun AskStraight(stage: Stage, p: Straight, button: String, onDone: () -> Unit) { val set = rememberGeo(); val sounds = LocalSounds.current; val dp = LocalDensity.current.density; val ask = rememberAsk(stage, p); val picks = remember(p) { mutableStateListOf<Char>() }; var said by remember(p) { mutableStateOf<String?>(null) }; val pull = rememberGlide(p)
    fun choose() { val g = text(picks); said = g; val steep = p.tracks.filter { it.straight }.maxByOrNull { it.off } ?: p.tracks[0]; stage.answered(p, g, hints = ask.open, guess = 1.0 / (1 shl p.tracks.size), look = rowLook(steep.deg, p.tracks.size - 1), stage = 1); if (g == p.answer) sounds.good() else sounds.pop(); pull.to(1f, 1100) }
    val lost = p.tracks.filter { it.straight && it.name !in picks }; val bent = p.tracks.filter { !it.straight && it.name in picks }
    val say = when { said == null -> "Carts crossed the salt. Which tracks are 'straight'?"; said == p.answer -> "Yes. A tight thread lies right on ${list(picks)}."; lost.isNotEmpty() && bent.isEmpty() -> "The thread lies right on ${lost[0].name}. It is 'straight', however it lies."; else -> "Look at ${bent[0].name}: there is a 'gap' at the thread. It bends." }
    Place(say, ask.more?.takeIf { said == null } ?: if (said == null) "Tap each one." else null, pad = { if (said != null) Go(button, !pull.busy, onClick = onDone) else Bar { Go("These ones", picks.isNotEmpty()) { choose() }; Tag("None") { picks.clear(); choose() }; Thought(ask) } }) { size -> val rows = (p.tracks.size + 1) / 2; val cw = size.width / 2; val ch = min(size.height / rows, 200 * dp); val top = (size.height - ch * rows) / 2; val r = min(cw, ch) - 26 * dp
        fun mid(i: Int) = Offset(if (p.tracks.size % 2 == 1 && i == p.tracks.size - 1) size.width / 2 else cw * (i % 2 + 0.5f), top + ch * (i / 2 + 0.5f))
        fun flip(i: Int) { if (said != null) return; val c = p.tracks[i].name; if (c in picks) picks -= c else picks += c; sounds.pop() }
        Canvas(Modifier.fillMaxSize().testTag("tracks").semantics { shows(p) }.finger(onDown = { said == null }, onUp = { at, _ -> p.tracks.indices.minBy { (mid(it) - at).getDistance() }.let { if ((mid(it) - at).getDistance() < max(cw, ch) * 0.6f) flip(it) } })) {
            p.tracks.forEachIndexed { i, t -> val c = mid(i); val on = t.name in picks; val z = Size(cw - 10 * dp, ch - 8 * dp); drawRoundRect(Color.White.copy(alpha = if (on) 0.85f else 0.42f), c - Offset(z.width / 2, z.height / 2), z, CornerRadius(18 * dp)); drawRoundRect(if (on) Salt.sunDark else Color(0x26203040), c - Offset(z.width / 2, z.height / 2), z, CornerRadius(18 * dp), style = Stroke((if (on) 3f else 1.2f) * dp))
                val u = ray(t.deg); val half = r * t.len.toFloat() / 2; val a = c - u * half; val b = c + u * half; val off = (t.bulge * half * 2).toFloat(); track(a, b, off)
                val e = pull.at; if (e > 0) { val n = u.left; if (!t.straight && e > 0.9f) drawPath(shape { moveTo(a.x, a.y); val q = c + n * (off * 2); quadraticTo(q.x, q.y, b.x, b.y); close() }, Salt.red.copy(alpha = 0.25f)); val f = mix(a, b, e); drawLine(Salt.red, a, f, 3 * dp, StrokeCap.Round); drawCircle(Salt.red, 4.5f * dp, a); drawCircle(Salt.red, 4.5f * dp, f) }
                val corner = c + Offset(-z.width / 2 + 19 * dp, -z.height / 2 + 19 * dp); peg(set, corner, "${t.name}", 13 * dp, if (on) Salt.sun else Salt.post, if (on) Salt.ink else Color.White, tick = if (said == null) null else if (t.straight) true else if (on) false else null) } }
        Here { if (said == null) p.tracks.forEachIndexed { i, t -> Hush("Track ${t.name}" + if (t.name in picks) ", chosen" else "", mid(i), 72.dp) { flip(i) } } } } }

// ------------------------------------------------------------------------------------------------ on it

/** How a rope is told: by its name, as a line of sight from the eye, or as a line of which only a piece was drawn. */
internal enum class Told { NAME, EYE, DRAWN }

/** What went wrong, said with this rope and these posts. */
internal fun OnIt.why(given: Collection<Char>, told: Told = Told.NAME): String { val truth = on().toSet(); val g = given.toSet(); val (aside, extra) = (g - truth).sorted().partition { c -> posts.first { it.name == c }.off != 0.0 }; val beside = aside.firstOrNull(); val lost = (truth - g).sorted(); val n = name
    val past = lost.filter { c -> u(posts.first { it.name == c }) !in 0.0..1.0 }; fun between(c: Char) = "$c stands between ${n.a} and ${n.b}, so it is on the ${n.sort.word}."
    if (told == Told.EYE) return when { beside != null -> "From the eye, $beside stands 'beside' A. You would see it."; else -> "${lost[0]} is on the same line of sight. A hides it, however far it is." }
    if (g == truth) return when (n.sort) { Sort.SEGMENT -> "Yes. 'Segment' ${n.letters} stops at ${n.a} and at ${n.b}."; Sort.RAY -> "Yes. 'Ray' ${n.letters} starts at ${n.a} and runs on past ${n.b}."; Sort.LINE -> "Yes. 'Line' ${n.letters} runs on past ${n.a} and past ${n.b}." }
    return when { beside != null && lost.isEmpty() && extra.isEmpty() -> "$beside stands 'beside' the rope, not on it."; n.sort == Sort.SEGMENT -> if (extra.isNotEmpty()) "'Segment' ${n.letters} stops at ${n.a} and at ${n.b}. It does not get to ${extra[0]}." else between(lost[0])
        // Posts past the ends show that it runs on. One between the two letters is missed for another reason, and is told so.
        n.sort == Sort.LINE -> if (past.isEmpty()) between(lost[0]) else "'Line' ${n.letters} does not stop at a post. It runs on through ${list(past)}."
        extra.isNotEmpty() && lost.isNotEmpty() -> "Ray ${n.letters} starts at its 'first' letter, ${n.a}. From there it runs past ${n.b}."; extra.isNotEmpty() -> "Ray ${n.letters} 'starts' at ${n.a}. Nothing before ${n.a} is on it."; past.isEmpty() -> between(lost[0]); else -> "Ray ${n.letters} does not stop at ${n.b}. It runs on through ${list(past)}." } }

@Composable
internal fun AskOnIt(stage: Stage, p: OnIt, button: String, told: Told = Told.NAME, onDone: () -> Unit) { val set = rememberGeo(); val sounds = LocalSounds.current; val dp = LocalDensity.current.density; val ask = rememberAsk(stage, p); val picks = remember(p) { mutableStateListOf<Char>() }; var said by remember(p) { mutableStateOf<String?>(null) }; val run = rememberGlide(p); val lay = rememberGlide(p)
    val deg = remember(p) { slant(stage.pose(), stage.rng, p.rowLeft) }; val truth = p.on().toSet()
    fun choose(g: String) { if (said != null) return; said = g; stage.answered(p, g, hints = if (told == Told.NAME) ask.open else 0, guess = 1.0 / (1 shl p.others.size), look = rowLook(deg, p.posts.count { it.off != 0.0 }), stage = 2); if (g == p.answer) sounds.good() else sounds.pop(); lay.to(1f, 500) { run.to(1f, 1000) } }
    val n = p.name; val start = when (told) { Told.EYE -> "From the 'eye', where would a pole hide behind A?"; Told.DRAWN -> "Ella's pen stopped at A and at B: which posts are on 'line' AB?"; Told.NAME -> "Which other posts are on '${n.sort.word}' ${n.letters}?" }
    val say = if (said == null) start else if (told == Told.EYE && said == p.answer) "Yes. All 'in a row' with A, so A hides them." else if (told == Told.DRAWN && said == p.answer) "Yes. The ink stops, but the 'line' runs on." else p.why(picks, told)
    Place(say, if (said != null) null else ask.more ?: if (told == Told.EYE) "Tap each place." else "Tap each one.", pad = { if (told == Told.NAME) Sign(n); if (said != null) Go(button, !run.busy && !lay.busy, onClick = onDone) else Bar { Go(if (told == Told.EYE) "Hidden here" else "These are on it", picks.isNotEmpty()) { choose(text(picks)) }; if (told != Told.EYE) Tag("None") { picks.clear(); choose(NONE) }; if (told == Told.NAME) Thought(ask) } }) { size -> val box = Rect(0f, 0f, size.width, size.height).deflate(6 * dp)
        val fit = remember(p, size) { Fit.of(p.posts.map { it.p } + if (told == Told.EYE) listOf(P(-0.2, 0.0)) else emptyList(), box, (if (p.name.sort == Sort.SEGMENT) 27 else 34) * dp, deg, 62 * dp) }; fun at(q: Post) = fit.at(q.p)
        fun flip(c: Char) { if (said != null) return; if (c in picks) picks -= c else picks += c; sounds.pop() }
        val a = fit.at(p.t(n.a), 0.0); val b = fit.at(p.t(n.b), 0.0)
        Canvas(Modifier.fillMaxSize().testTag("posts").semantics { shows(p) }.finger(onDown = { said == null }, onUp = { o, _ -> p.others.minByOrNull { (at(it) - o).getDistance() }?.let { if ((at(it) - o).getDistance() < 30 * dp) flip(it.name) } })) {
            val e = lay.at; val q = run.at
            if (told == Told.EYE) { val o = fit.at(-0.2, 0.0); val u = fit.along; if (e > 0) { val far = mix(a, a + u * toEdge(a, u, box), q); thin(o + u * (15 * dp), if (q > 0) far else mix(o, a, e), Salt.sunDark, 3 * dp); if (q > 0.5f) head(far, u, Salt.sunDark, 13 * dp) }; eye(o, u, 14 * dp) }
            else { if (told == Told.DRAWN) thin(a, b, Salt.ink, 4 * dp); if (e > 0) { val far = mix(a, b, e); val s = n.sort; if (told == Told.DRAWN) { if (q > 0) { val u = fit.along * (if (p.t(n.b) > p.t(n.a)) 1f else -1f); val l = a - u * (toEdge(a, -u, box) * q); val m = b + u * (toEdge(b, u, box) * q); thin(l, m, Salt.ink, 4 * dp); head(l, -u, Salt.ink, 14 * dp * q); head(m, u, Salt.ink, 14 * dp * q) } } else rope(a, far, if (s == Sort.LINE) q else 0f, if (s != Sort.SEGMENT) q else 0f, box, knots = e >= 1f) } }
            for (o in p.posts) { val c = o.name; val named = c in n.letters; val on = c in picks; val lit = told == Told.EYE && c == 'B'
                val tick = if (said == null || named || q < 0.7f) null else if (c in truth) true else if (on) false else null
                peg(set, at(o), "$c", 14 * dp, if (named && !lit) (if (c == n.a) Salt.red else Salt.blue) else if (lit) Salt.blue else if (on) Salt.sun else Salt.post, if (on) Salt.ink else Color.White, ring = if (on) Salt.sunDark else if (said != null && q > 0.7f && c in truth) Salt.sweet else null, tick = tick) } }
        Here { if (said == null) p.others.forEach { o -> Hush("Post ${o.name}" + if (o.name in picks) ", chosen" else "", at(o)) { flip(o.name) } } } } }

// ------------------------------------------------------------------------------------------------ who is out

@Composable
internal fun AskWhoOut(stage: Stage, p: WhoOut, button: String, onDone: () -> Unit) { val sounds = LocalSounds.current; val ask = rememberAsk(stage, p); var low by remember(p) { mutableFloatStateOf(0f) }; var pick by remember(p) { mutableIntStateOf(-2) }; val deg = remember(p) { slant(stage.pose(), stage.rng) }; val fall = rememberGlide(p); val eye = max(low, fall.at)
    fun choose(i: Int) { if (pick != -2) return; pick = i; val g = if (i < 0) NONE else "${p.letter(i)}"; stage.answered(p, g, guess = 1.0 / (p.at.size + 1), look = rowLook(deg, small = 0.0), stage = 2); if (g == p.answer) sounds.good() else sounds.pop(); fall.set(low); fall.to(1f, 900) }
    val say = when { pick == -2 -> "Is one bead 'out of the row'? Tap it."; p.who < 0 && pick < 0 -> "Yes. From low down, all of them stand behind one another."; p.who < 0 -> "From low down, ${p.letter(pick)} stands right behind the others. None is out."; pick == p.who -> "Yes. From low down, ${p.letter(pick)} sticks out."; pick < 0 -> "Look from low down: ${p.letter(p.who)} sticks out. 'Nearly' in a row is not in a row."; else -> "From low down, ${p.letter(pick)} is in the row. ${p.letter(p.who)} sticks out." }
    Place(say, if (pick == -2) (if (low > 0.85f) "You look 'along' the row now." else "Lower your eye to look along the row.") else null, Land.TABLE, pad = { if (pick == -2) { Slide("eye", "Lower your eye", low, thumb = { eye(it, Offset(0f, -1f), 11.dp.toPx()) }) { low = it }; Tag("None is out") { choose(-1) } } else Go(button, !fall.busy, onClick = onDone) }) { size ->
        Beads(p.at, p.at.indices.map { p.off(it) }, deg, eye, size, pick, if (pick == -2) null else p.who, letters = p::letter, thread = if (pick == -2) 0f else fall.at, onTap = if (pick == -2) ::choose else null) } }

// ------------------------------------------------------------------------------------------------ a tape that starts anywhere

@Composable
private fun AskTape(stage: Stage, p: CutTape, button: String, onDone: () -> Unit) { val set = rememberGeo(); val sounds = LocalSounds.current; val dp = LocalDensity.current.density; val ask = rememberAsk(stage, p); var typed by remember(p) { mutableStateOf("") }; var said by remember(p) { mutableStateOf<String?>(null) }; val hop = rememberGlide(p); val deg = remember(p) { slant(stage.pose(), stage.rng, false).let { ((it + 180) % 360 - 180).coerceIn(-62.0, 62.0) } }
    fun choose() { val g = typed; said = g; stage.answered(p, g, hints = ask.open, look = rowLook(deg), stage = 2); if (g == p.answer) sounds.good() else sounds.pop(); hop.to(1f, 500 + 170 * (p.len / p.step)) }
    val steps = p.len / p.step; val u = p.what.unit; val by = if (p.step == 1) "$steps steps" else "$steps steps of ${p.step}"
    val say = when { said == null -> if (p.what.road) "A cart goes from stone ${p.from} to stone ${p.to}. How many $u is that?" else "The start of the tape is torn off. How long is the ${p.what.thing}?"; said == p.answer -> "Yes: $by, from ${p.from} to ${p.to}. That is ${p.len} $u."; said == "${p.to}" -> "${p.to} is only where it 'ends'. It starts at ${p.from}: $by, ${p.len} $u."; p.step == 1 && said == "${p.len + 1}" -> "You counted ${p.len + 1} 'marks'. Between them are $by."; else -> "Count the steps from ${p.from} to ${p.to}: $by, so ${p.len} $u." }
    Place(say, ask.more?.takeIf { said == null }, pad = { if (said != null) Go(button, !hop.busy, onClick = onDone) else { if (ask.left) Bar { Tag("Give me a nudge", size = 15f) { ask.open++ } }; Digits(typed, u, if (p.what.road) "That far" else "That long", 3, { typed = it }) { choose() } } }) { size ->
        Canvas(Modifier.fillMaxSize().testTag("tape").semantics { shows(p); contentDescription = "It goes from ${p.from} to ${p.to} $u" }) { tape(set, p, Fit.of(tapeEnds(p), Rect(Offset.Zero, size), 34 * dp, deg, 52 * dp / p.step), hop.at) } } }

private fun tapeEnds(p: CutTape) = listOf(P(max(0, p.from - p.step).toDouble() - p.step * 0.4, 0), P(p.to + p.step * 1.6, 0))
/** A torn tape with a thing lying along it, or a road with its stones. [hops] of 1 counts the steps out as jumps. */
internal fun DrawScope.tape(set: org.navgurukul.geometry.kit.geo.GeoSetter, p: CutTape, fit: Fit, hops: Float, shift: Double = 0.0, whole: Boolean = false) { val d = density; val u = fit.along; val n = u.left; val s = p.step; val lo = if (whole) 0 else max(0, p.from - s); val hi = p.to + s; fun at(x: Double) = fit.at(x, 0.0)
    val road = p.what.road; val half = if (road) 9 * d else 15 * d
    val a = at(lo - s * 0.4); val b = at(hi + s * 0.6)
    if (road) { drawLine(Color(0xFFB9B2A6), a, b, half * 2, StrokeCap.Butt); drawLine(Color.White, a, b, 1.6f * d, StrokeCap.Butt, dash(9 * d, 8 * d)) }
    else { val q = shape { val e = b + n * half; moveTo(e.x, e.y); val f = b - n * half; lineTo(f.x, f.y); for (i in 0..6) { val o = a - n * (half * (1 - i / 3f)) + u * (if (whole || i % 2 == 0) 0f else 6 * d); lineTo(o.x, o.y) }; close() }; drawPath(q, Color(0xFFFFE08A)); drawPath(q, Salt.sunDark, style = Stroke(1.5f * d, join = StrokeJoin.Round)) }
    for (x in lo..hi step s) { val o = at(x.toDouble()); if (road) { drawLine(Salt.shade, o - n * (half + 7 * d) + Offset(1.5f * d, 3 * d), o - n * (half + 7 * d) + Offset(1.5f * d, 3 * d), 13 * d, StrokeCap.Round); drawCircle(Color.White, 7 * d, o - n * (half + 7 * d)); drawCircle(Salt.post, 7 * d, o - n * (half + 7 * d), style = Stroke(2 * d)) } else drawLine(Salt.ink, o + n * half, o + n * (half * 0.35f), 2 * d, StrokeCap.Round)
        val lab = if (road) o - n * (half + 27 * d) else o - n * (half * 0.42f); if (!road && fit.k * s < 19 * d && x % 5 != 0) continue; geo(set, "$x", lab, sans(((if (road) 15 else 13) / fontScale).sp, Salt.ink, androidx.compose.ui.text.font.FontWeight.Bold)) }
    val st = at(p.from + shift); val en = at(p.to + shift); val h = if (road) Offset.Zero else n * (half + 9 * d)
    if (road) { drawCircle(Salt.red, 6 * d, st); drawCircle(Salt.blue, 6 * d, en) } else { drawLine(Salt.shade, st + h + Offset(1.5f * d, 4 * d), en + h + Offset(1.5f * d, 4 * d), 13 * d, StrokeCap.Butt); drawLine(Color(0xFF2E8B57), st + h, en + h, 13 * d, StrokeCap.Butt); drawLine(Color(0xFF9BD8B0), st + h + n * (2.5f * d), en + h + n * (2.5f * d), 3 * d, StrokeCap.Butt); for (o in listOf(st, en)) drawLine(Salt.soft, o + n * (half * 0.2f), o + n * (half + 17 * d), 1.5f * d, StrokeCap.Round, dash(4 * d, 3 * d)) }
    val all = p.len / s; val done = hops * all; for (i in 0 until all) { val e = (done - i).coerceIn(0f, 1f); if (e <= 0f) break; val l = at(p.from + shift + i * s.toDouble()) + h + n * (8 * d); val r = at(p.from + shift + (i + 1) * s.toDouble()) + h + n * (8 * d); val up = n * min(30 * d, (r - l).getDistance() * 0.8f); val q = shape { moveTo(l.x, l.y); val c = mix(l, r, e / 2) + up * e; val t = mix(l, r, e); quadraticTo(c.x, c.y, t.x, t.y) }
        drawPath(q, Salt.red, style = Stroke(2.6f * d, cap = StrokeCap.Round)); if (e >= 1f && (all <= 12)) geo(set, "${(i + 1) * if (s == 1) 1 else s}", mix(l, r, 0.5f) + up * 0.5f + n * (11 * d), sans((13 / fontScale).sp, Salt.redDark, androidx.compose.ui.text.font.FontWeight.Bold)) } }

// ------------------------------------------------------------------------------------------------ posts and the gaps between them

@Composable
private fun AskFence(stage: Stage, p: Fence, button: String, onDone: () -> Unit) { val set = rememberGeo(); val sounds = LocalSounds.current; val dp = LocalDensity.current.density; val ask = rememberAsk(stage, p); var typed by remember(p) { mutableStateOf("") }; var said by remember(p) { mutableStateOf<String?>(null) }; val walk = rememberGlide(p); val deg = remember(p) { slant(stage.pose(), stage.rng) }; val w = p.what
    fun choose() { val g = typed; said = g; stage.answered(p, g, hints = ask.open, look = rowLook(deg), stage = 2); if (g == p.answer) sounds.good() else sounds.pop(); walk.to(1f, min(5200, 900 + 420 * (p.n - 1))) }
    val gaps = p.n - 1; val steps = "$gaps ${if (gaps == 1) "gap" else "gaps"}"; val truth = if (p.find) "$steps of ${p.gap} m, and one ${w.one} more than gaps: ${p.n} ${w.many}." else "$steps of ${p.gap} m: ${p.length} m."
    val say = when { said == null -> if (p.find) "How many ${w.many} are there, with one at 'both ends'?" else "How many metres is it from the 'first' ${w.one} to the 'last'?"; said == p.answer -> "Yes. " + truth.replaceFirstChar { it.uppercase() }; said == p.bugAnswers[Bug.COUNTS] && !p.find -> "You counted ${w.many}. Count 'gaps': $truth"; said == p.bugAnswers[Bug.COUNTS] -> "You counted the 'gaps'. The first ${w.one} stands before any gap: ${p.n} ${w.many}."; else -> "Walk it: $truth" }
    Place(say, if (said != null) null else ask.more ?: if (p.find) "${p.length} m in all, a ${w.one} every ${p.gap} m." else "${p.n} ${w.many} in a straight row, ${p.gap} m apart.", pad = { if (said != null) Go(button, !walk.busy, onClick = onDone) else { if (ask.left) Bar { Tag("Give me a nudge", size = 15f) { ask.open++ } }; Digits(typed, if (p.find) "" else "m", if (p.find) "That many" else "That far", 3, { typed = it }) { choose() } } }) { size ->
        Canvas(Modifier.fillMaxSize().testTag("fence").semantics { shows(p); contentDescription = if (p.find && said == null) "The first and the last ${w.one}, ${p.length} metres apart, with one every ${p.gap} metres" else "${p.n} ${w.many} in a straight row, ${p.gap} metres apart" }) { val fit = Fit.of(listOf(P(0, 0), P(gaps, 0)), Rect(Offset.Zero, size), 46 * dp, deg, 110 * dp); val u = fit.along; val n = u.left.let { if (it.y > 0) -it else it }; val r = min(11f, fit.k / dp * 0.3f).coerceAtLeast(4f) * dp; val on = walk.at * gaps
            fun at(i: Double) = fit.at(i, 0.0)
            thin(at(0.0), at(gaps.toDouble()), Salt.rope, 4 * dp)
            for (i in 0..gaps) { val shown = !p.find || i == 0 || i == gaps || said != null && on >= i - 0.02f; if (!shown) continue; val lit = said != null && on >= i - 0.02f; val o = at(i.toDouble()); standing(w, o, r, lit); if (lit && (gaps <= 10 || i % 5 == 0 || i == gaps)) geo(set, if (p.find) "${i + 1}" else "${i * p.gap}", o - n * (r + 14 * dp), sans((14 / fontScale).sp, Salt.ink, androidx.compose.ui.text.font.FontWeight.Bold)) }
            // One gap is marked, true to size.
            fun bracket(a: Offset, b: Offset, off: Float, t: String) { val p1 = a + n * off; val p2 = b + n * off; drawLine(Salt.soft, p1, p2, 2 * dp, StrokeCap.Round); for (e in listOf(p1, p2)) drawLine(Salt.soft, e - n * (5 * dp), e + n * (5 * dp), 2 * dp, StrokeCap.Round); plate(set, t, (p1 + p2) / 2f, 15f, within = Rect(4 * dp, 2 * dp, size.width - 4 * dp, size.height - 2 * dp), off = n * (8 * dp * sign(off))) }
            if (said == null || on < 0.02f) { bracket(at(0.0), at(1.0), r + 12 * dp, "${p.gap} m"); if (p.find) bracket(at(0.0), at(gaps.toDouble()), -(r + 14 * dp), "${p.length} m") }
            else if (walk.busy) walker(at(on.toDouble()) + n * (r + 14 * dp), u, on * 2) } } }

// ------------------------------------------------------------------------------------------------ one rope, many names

@Composable
private fun AskSame(stage: Stage, p: SameRope, button: String, onDone: () -> Unit) { val set = rememberGeo(); val sounds = LocalSounds.current; val dp = LocalDensity.current.density; val ask = rememberAsk(stage, p); val m = p.names.size; val hook = remember(p) { mutableStateListOf<Int>().apply { addAll(0 until m) } }; var sel by remember(p) { mutableIntStateOf(-1) }; var said by remember(p) { mutableStateOf<String?>(null) }; var held by remember(p) { mutableStateOf<Offset?>(null) }; val lay = rememberGlide(p); val deg = remember(p) { slant(stage.pose(), stage.rng, false).let { ((it + 180) % 360 - 180) * 0.16 } }
    val truth = p.groups(); val right = said == p.answer; var moved by remember(p) { mutableStateOf(false) }
    fun choose() { val g = p.write(hook.toList().let { h -> h.map { h.indexOf(it) } }); said = g; sel = -1; stage.answered(p, g, hints = ask.open, guess = 0.1, look = rowLook(deg), stage = 3); if (g == p.answer) sounds.good() else sounds.pop(); lay.to(1f, 900 + 350 * truth.toSet().size) }
    val count = truth.toSet().size; val wrong = if (said == null || right) null else { val g = hook.toList(); val i = (0 until m).flatMap { a -> (0 until a).map { it to a } }; i.firstOrNull { (a, b) -> truth[a] == truth[b] && g[a] != g[b] } ?: i.firstOrNull { (a, b) -> truth[a] != truth[b] && g[a] == g[b] } }
    val say = when { said == null -> "Hang names that mean the 'same' rope on one hook."; right -> "Yes: $m names, and ${if (count == 1) "only one rope" else "$count ropes"}."; wrong != null && truth[wrong.first] == truth[wrong.second] -> "${p.names[wrong.first].said.replaceFirstChar { it.uppercase() }} and ${p.names[wrong.second].said} cover the 'same' places: one rope."; wrong != null -> "${p.names[wrong.first].said.replaceFirstChar { it.uppercase() }} and ${p.names[wrong.second].said} are not the same: look where each one lies."; else -> "" }
    Place(say, if (said != null) null else ask.more ?: if (sel >= 0) "Now tap a hook." else "Drag a name, or tap it.", pad = { if (said != null) Go(button, !lay.busy, onClick = onDone) else Bar { Go("Done", moved, 110.dp) { choose() }; if (!moved) Tag("All different") { choose() }; Thought(ask) } }) { size -> val cw = size.width / m; val top = min(size.height * 0.4f, 210 * dp); val th = min(82 * dp, (size.height - top - 34 * dp) / m); val tw = min(cw - 6 * dp, 106 * dp); val two = th > 56 * dp
        // Once answered the names go to where they belong: one hook for each rope.
        val place = if (said == null) hook.toList() else truth.map { t -> truth.distinct().indexOf(t) }; val cols = if (said == null) m else count; val cx = size.width / cols
        fun x(c: Int) = cx * (c + 0.5f)
        fun tag(i: Int): Offset { val before = (0 until i).count { place[it] == place[i] }; return Offset(x(place[i]), top + 34 * dp + th * (before + 0.5f)) }
        fun take(i: Int) { sel = if (sel == i) -1 else i; sounds.pop() }; fun put(c: Int) { if (sel < 0) return; if (hook[sel] != c) moved = true; hook[sel] = c; sel = -1; sounds.thud() }
        Canvas(Modifier.fillMaxSize().testTag("hooks").semantics { shows(p) }.finger(onDown = { o -> held = null; said == null && o.y > top }, onMove = { at, by -> if (held == null) { val i = (0 until m).firstOrNull { val q = tag(it) - (at - by); abs(q.x) < tw / 2 + 4 * dp && abs(q.y) < th / 2 + 2 * dp }; if (i != null) { sel = i; held = at } } else held = at },
            onUp = { at, tapped -> val h = held; held = null; if (h != null && !tapped) put((at.x / cw).toInt().coerceIn(0, m - 1)) else { val i = (0 until m).firstOrNull { val q = tag(it) - at; abs(q.x) < tw / 2 + 4 * dp && abs(q.y) < th / 2 }; if (sel >= 0 && (i == null || hook[i] != hook[sel])) put((at.x / cw).toInt().coerceIn(0, m - 1)) else if (i != null) take(i) } })) {
            val board = Rect(0f, 0f, size.width, top - 8 * dp).deflate(8 * dp); val lanes = if (said == null) 0 else count; val lane = min(25 * dp, (board.height - 34 * dp) / max(1, count)); val fit = Fit.of(p.posts.map { it.p }, board, 56 * dp, deg); val dn = -fit.along.left.let { if (it.y > 0) -it else it }; val up = Offset(0f, -lane * lanes / 2f)
            if (lay.at > 0) truth.distinct().forEachIndexed { j, g -> val e = (lay.at * (count + 0.6f) - j).coerceIn(0f, 1f); if (e <= 0) return@forEachIndexed; val nm = p.names[g]; val o = dn * (lane * (j + 1) + 6 * dp) + up; val a = fit.at(p.t(nm.a), 0.0) + o; val b = fit.at(p.t(nm.b), 0.0) + o; val c = INKS[j]; val q = ramp(e, 0.4f, 1f); rope(a, mix(a, b, ramp(e, 0f, 0.4f)), if (nm.sort == Sort.LINE) q else 0f, if (nm.sort != Sort.SEGMENT) q else 0f, board, 0f, 6 * dp, c, c, Color.White, knots = false); if (nm.sort != Sort.LINE) drawCircle(c, 5 * dp, a); if (nm.sort == Sort.SEGMENT) drawCircle(c, 5 * dp, b); if (e >= 1f) number(set, j + 1, mix(a, b, 0.5f), c) }
            for (o in p.posts) peg(set, fit.at(o.p) + up, "${o.name}", 14 * dp)
            for (c in 0 until cols) { val full = place.any { it == c }; val y = top + 14 * dp; if (said != null) number(set, c + 1, Offset(x(c) + 22 * dp, y - 2 * dp), INKS[c]); drawArc(if (full) Salt.ink else Salt.ink.copy(alpha = 0.3f), -200f, 260f, false, Offset(x(c) - 7 * dp, y - 8 * dp), Size(14 * dp, 14 * dp), style = Stroke(3 * dp, cap = StrokeCap.Round)); if (sel >= 0 && hook[sel] != c) drawRoundRect(Salt.sun, Offset(x(c) - cx / 2 + 3 * dp, top - 2 * dp), Size(cx - 6 * dp, size.height - top), CornerRadius(14 * dp), style = Stroke(2 * dp, pathEffect = dash(7 * dp, 6 * dp))) }
            for (i in (0 until m).sortedBy { it == sel }) { val h = held; val c = if (i == sel && h != null) h else tag(i); val on = i == sel; val z = Size(tw, th - 5 * dp); val o = c - Offset(z.width / 2, z.height / 2); drawRoundRect(Salt.shade.copy(alpha = if (on) 0.35f else 0.18f), o + Offset(1 * dp, (if (on) 6 else 3) * dp), z, CornerRadius(9 * dp)); drawRoundRect(if (on) Color(0xFFFFE3A6) else Color.White, o, z, CornerRadius(9 * dp)); drawRoundRect(if (said != null) INKS[place[i]] else if (on) Salt.sunDark else Color(0x55203040), o, z, CornerRadius(9 * dp), style = Stroke((if (said != null || on) 2.6f else 1.2f) * dp))
                val b = set.set(p.names[i].sign, display((26 / fontScale).sp, Salt.ink)); b.draw(this, c - Offset(b.w / 2, b.h / 2 + if (two) 10 * dp else 0f)); if (two) geo(set, p.names[i].sort.word, c + Offset(0f, 20 * dp), sans((14.5f / fontScale).sp, Salt.soft, androidx.compose.ui.text.font.FontWeight.SemiBold)) } }
        Here { if (said == null) { for (i in 0 until m) Hush(p.names[i].said + if (i == sel) ", taken" else "", tag(i)) { take(i) }; if (sel >= 0) for (c in 0 until m) Hush("Hook ${c + 1}", Offset(x(c), top + 14 * dp)) { put(c) } } } } }
/** A rope and its hook carry the same number, so that colour is not the only link between them. */
private fun DrawScope.number(set: org.navgurukul.geometry.kit.geo.GeoSetter, no: Int, at: Offset, color: Color) { val d = density; drawCircle(Color.White, 9.5f * d, at); drawCircle(color, 8.5f * d, at); geo(set, "$no", at, sans((12.5f / fontScale).sp, Color.White, androidx.compose.ui.text.font.FontWeight.Bold)) }
internal val INKS = listOf(Color(0xFFD63E2A), Color(0xFF2B5FB4), Color(0xFF0F8F94), Color(0xFF9A3B8E), Color(0xFFA36300))

// ------------------------------------------------------------------------------------------------ a stop on the way

@Composable
internal fun AskDetour(stage: Stage, p: Detour, button: String, onDone: () -> Unit) { val set = rememberGeo(); val sounds = LocalSounds.current; val dp = LocalDensity.current.density; val ask = rememberAsk(stage, p); var typed by remember(p) { mutableStateOf("") }; var said by remember(p) { mutableStateOf<String?>(null) }; val walk = rememberGlide(p); val deg = remember(p) { slant(stage.pose(), stage.rng) }; val stop = p.stop; val out = max(0, max(p.c - p.d, -p.c))
    fun choose() { val g = typed; said = g; stage.answered(p, g, hints = ask.open, look = rowLook(deg), stage = 3); if (g == p.answer) sounds.good() else sounds.pop(); walk.to(1f, 3200) }
    val where = if (p.c < 0) "$out km before A" else if (p.c > p.d) "$out km past B" else "${p.c} km past A"
    val say = when { said == null -> "How many km 'more' is it from A to B by way of $stop?"; out == 0 -> (if (said == p.answer) "Yes. " else "") + "It lies 'between' A and B, on the shortest way. Nothing is added."; said == p.answer -> "Yes. $out km there and $out km back: ${2 * out} km more."; said == "$out" -> "$out km there, and $out km 'back' again: ${2 * out} km more."; else -> "Only the piece beyond is walked 'twice': $out km there, $out km back." }
    Place(say, if (said != null) null else ask.more, pad = { if (said != null) Go(button, !walk.busy, onClick = onDone) else { if (ask.left) Bar { Tag("Give me a nudge", size = 15f) { ask.open++ } }; Digits(typed, "km", "That many", 3, { typed = it }) { choose() } } }) { size ->
        Canvas(Modifier.fillMaxSize().testTag("road").semantics { shows(p); contentDescription = "A straight road. B is ${p.d} km from A, and $stop is $where." }) { val lo = min(0, p.c); val hi = max(p.d, p.c); val fit = Fit.of(listOf(P(lo, 0), P(hi, 0)), Rect(Offset.Zero, size), 48 * dp, deg); val u = fit.along; val n = u.left.let { if (it.y > 0) -it else it }; fun at(x: Double) = fit.at(x, 0.0)
        val c = p.c.toDouble(); val d = p.d.toDouble()
            drawLine(Color.White, at(lo.toDouble()) - u * (30 * dp), at(hi.toDouble()) + u * (30 * dp), 19 * dp, StrokeCap.Round); drawLine(Color(0xFFCDBF9F), at(lo.toDouble()) - u * (30 * dp), at(hi.toDouble()) + u * (30 * dp), 14 * dp, StrokeCap.Round)
            val all = abs(c) + abs(d - c); val gone = walk.at * all; val x = if (gone <= abs(c)) (if (c < 0) -gone else gone).toDouble() else c + (if (d > c) 1 else -1) * (gone - abs(c)); fun lane(a: Double, b: Double, side: Float, col: Color) = drawLine(col, at(a) + n * side, at(b) + n * side, 4 * dp, StrokeCap.Round)
            if (said != null) { val first = min(gone, abs(c)) * (if (c < 0) -1 else 1); lane(0.0, first, -3 * dp, Salt.red); if (gone > abs(c)) lane(c, x, 3 * dp, Salt.blue)
                if (out > 0 && !walk.busy) { val e = if (c < 0) 0.0 else d; drawLine(Salt.sun.copy(alpha = 0.4f), at(e), at(c), 30 * dp, StrokeCap.Butt); lane(e, c, -3 * dp, Salt.red); lane(c, e, 3 * dp, Salt.blue); plate(set, "$out + $out km", (at(e) + at(c)) / 2f, 16f, ground = Color(0xFFFFE9B8), within = Rect(4 * dp, 2 * dp, size.width - 4 * dp, size.height - 2 * dp), off = -n * (19 * dp)) } }
            fun span(a: Double, b: Double, off: Float, t: String) { val s = at(a) + n * off; val e = at(b) + n * off; drawLine(Salt.soft, s, e, 2 * dp, StrokeCap.Round); for (q in listOf(s, e)) drawLine(Salt.soft, q - n * (5 * dp), q + n * (5 * dp), 2 * dp, StrokeCap.Round); plate(set, t, (s + e) / 2f, 15f, within = Rect(4 * dp, 2 * dp, size.width - 4 * dp, size.height - 2 * dp), off = n * (7 * dp) * sign(off)) }
            span(0.0, d, 27 * dp, "${p.d} km"); if (said == null || walk.busy) { if (out > 0) span(if (c < 0) 0.0 else d, c, -27 * dp, "$out km") else span(0.0, c, -27 * dp, "${p.c} km") }
            val h = at(c); stall(h, 17 * dp); peg(set, at(0.0), "A", 14 * dp, Salt.red); peg(set, at(d), "B", 14 * dp, Salt.blue); if (walk.busy) walker(at(x), u * (if (gone <= abs(c)) (if (c < 0) -1f else 1f) else if (d > c) 1f else -1f), walk.at * 14, k = 8 * dp) } } }
private fun sign(x: Float) = if (x < 0) -1f else 1f
/** A small stall from above: a striped awning. */
internal fun DrawScope.stall(at: Offset, k: Float) { val z = Size(k * 2, k * 1.7f); val o = at - Offset(k, k * 0.85f); val d = density; drawRoundRect(Salt.shade, o + Offset(2 * d, 4 * d), z, CornerRadius(3 * d)); val w = z.width / 5; for (i in 0 until 5) drawRect(if (i % 2 == 0) Salt.sweet else Color.White, o + Offset(w * i, 0f), Size(w, z.height)); drawRoundRect(Salt.deep, o, z, CornerRadius(3 * d), style = Stroke(1.6f * d)) }

// ------------------------------------------------------------------------------------------------ how many lines

@Composable
private fun AskLines(stage: Stage, p: HowMany, button: String, onDone: () -> Unit) { val set = rememberGeo(); val sounds = LocalSounds.current; val dp = LocalDensity.current.density; val ask = rememberAsk(stage, p); var typed by remember(p) { mutableStateOf("") }; var said by remember(p) { mutableStateOf<String?>(null) }; val draw = rememberGlide(p); val ps = remember(p) { stage.pose().pose(p.ps, stage.rng, closed = false) }; val lines = remember(p) { p.lines().sortedByDescending { it.size } }; val row = list((0 until p.k).map { p.letter(it) })
    fun choose() { val g = typed; said = g; stage.answered(p, g, hints = ask.open, look = Look.of(ps, closed = false), stage = 3); if (g == p.answer) sounds.good() else sounds.pop(); draw.to(1f, 700 + 330 * lines.size) }
    val say = when { said == null -> "How many different 'lines' go through 'two or more' of these posts?"; p.k == 0 -> (if (said == p.answer) "Yes. " else "") + "Every two posts have a line of their own: ${lines.size} lines."; said == p.answer -> "Yes, ${lines.size}. $row share 'one' line."; said == p.bugAnswers[Bug.NEW_NAME] -> "$row are in a row, so all their names mean 'one' line. That leaves ${lines.size}."; else -> "$row share one line. Every other two posts have their own: ${lines.size} lines." }
    Place(say, if (said != null) null else ask.more ?: if (p.k > 0) "$row stand in one row." else "No three of them stand in one row.", pad = { if (said != null) Go(button, !draw.busy, onClick = onDone) else { if (ask.left) Bar { Tag("Give me a nudge", size = 15f) { ask.open++ } }; Digits(typed, if (typed == "1") "line" else "lines", "That many", 2, { typed = it }) { choose() } } }) { size ->
        Canvas(Modifier.fillMaxSize().testTag("lines").semantics { shows(p); contentDescription = "${p.n} posts" }) { val box = Rect(Offset.Zero, size).deflate(5 * dp); val fit = Fit.of(ps, box, 26 * dp, most = 60 * dp); val far = size.maxDimension * 1.5f
            for ((i, l) in lines.withIndex()) { val e = (draw.at * lines.size - i).coerceIn(0f, 1f); if (e <= 0) break; val t = l.sorted(); val a = fit.at(ps[t.first()]); val b = fit.at(ps[t.last()]); val u = (b - a).unit(); val m = (a + b) / 2f; val c = if (l.size > 2) Salt.red else INKS[1 + i % 4]
                val from = m - u * (toEdge(m, -u, box) * e); val to = m + u * (toEdge(m, u, box) * e); drawLine(c, from, to, (if (l.size > 2) 6 else 3) * dp, StrokeCap.Round) }
            if (far > 0) ps.forEachIndexed { i, q -> peg(set, fit.at(q), "${p.letter(i)}", 14 * dp, if (said != null && i < p.k) Salt.red else Salt.post) }; if (said != null) plate(set, "${(draw.at * lines.size).roundToInt()}", Offset(size.width - 24 * dp, 18 * dp), 20f) } } }
