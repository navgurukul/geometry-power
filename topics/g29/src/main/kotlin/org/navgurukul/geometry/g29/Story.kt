package org.navgurukul.geometry.g29

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

// Way 2. Three things that a circle lets go of: water, a ball, a train. Say what each will do, see it, and lay the three films on each other.

internal enum class Tale(val sky: Color, val film: Color) { HOSE(Color(0xFFA9D18E), Color(0xFF4E9B3F)), BALL(Color(0xFFEFD9A7), Color(0xFFD0862B)), TRAIN(Color(0xFFCDBFE6), Color(0xFF7A55B8)), SCOOTER(Color(0xFFB8C4CF), Color(0xFF45667F)) }
private enum class S { TALE, LAY, HELD }

@Composable
internal fun StoryWay(stage: Stage) { var ask by remember { mutableStateOf(false) }
    if (ask) { val q = remember { Make.fly(stage.rng, if (stage.rng.nextBoolean()) Task.Kind.BALL else Task.Kind.TRAIN, stage.depth >= 2) }; AskView(stage, q) { stage.done(Keep.story(stage.depth)) } } else Tales(stage) { ask = true } }

/** Where something is, and where it heads, [s] spokes of way after the place where the ring ends (before it when negative). */
internal fun going(t: Throw, s: Double, steers: Boolean = false): Pair<P, Double> = if (s <= 0 || steers) { val a = t.a + t.way * s * 180 / PI; P.polar(1.0, a) to norm(a + t.way * 90) } else t.at(s) to t.dir

@Composable
private fun Tales(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val still = stage.still; val deep = stage.depth >= 2; val scene = remember { stage.scene(Life.BUILD, Life.SPORT, Life.TRAVEL) }
    val tales = remember { if (deep) listOf(Tale.TRAIN, Tale.BALL, Tale.SCOOTER) else listOf(Tale.HOSE, Tale.BALL, Tale.TRAIN) }
    val look = remember { stage.pose() }; val throws = remember { val from = stage.rng.nextInt(24) * 15.0; val w = if (stage.rng.nextBoolean()) 1 else -1; List(3) { i -> Throw(norm(from + i * 105 + (look.tilt * 2).toInt() * 15), if (i == 1) -w else w) } }
    var nth by remember { mutableIntStateOf(0) }; val step = if (nth < 3) S.TALE else if (nth == 3) S.LAY else S.HELD
    var idea by remember(nth) { mutableStateOf<Touch.Idea?>(null) }; var line by remember(nth) { mutableStateOf<List<P>>(emptyList()) }; var stroke by remember(nth) { mutableStateOf<List<P>>(emptyList()) }; var seen by remember(nth) { mutableStateOf(false) }; var note by remember(nth) { mutableStateOf<String?>(null) }
    var laid by remember { mutableStateOf(listOf<Int>()) }; var odd by remember { mutableStateOf(false) }; var held by remember { mutableStateOf(setOf<Int>()) }; val moved = remember { List(3) { mutableStateOf(false) } }
    val come by rememberRun(nth.takeIf { it < 3 }, still, 1700); val gone by rememberRun(nth.takeIf { seen }, still, 1300)
    val tale = tales[min(nth, 2)]; val t = throws[min(nth, 2)]; val who = scene.who
    val truth = if (tale == Tale.SCOOTER) Touch.Idea.BEND else Touch.Idea.ON
    val done = when (step) { S.TALE -> seen && gone >= 1f; S.LAY -> if (deep) odd else laid.size == 3; S.HELD -> held.size == tales.size }
    fun next() { if (nth == 4) onDone() else nth++ }
    val spin = sign(t.way)
    val ask = when (tale) { Tale.HOSE -> "Water runs round a hose and comes out 'here'. 'Draw' its p'path'."; Tale.BALL -> "$who whirls a ball $spin. The string snaps 'here': 'draw' its p'path'."; Tale.TRAIN -> "A toy train goes round $spin. The rail ends 'here': 'draw' its p'path'."; Tale.SCOOTER -> "$who rides a ring and keeps the wheel 'turned'. The chalk ends 'here': 'draw' the p'path'." }
    val told = when (tale) { Tale.HOSE -> "'Dead straight'! The hose bent it. Now nothing does."; Tale.BALL -> "'Dead straight', the way it was going. It does not fly 'outwards'."; Tale.TRAIN -> "'Dead straight', across the rug. No rail, no bend."; Tale.SCOOTER -> "It goes on round! The chalk never held it. The 'turned wheel' does." }
    val words = note ?: when (step) { S.TALE -> if (idea == null) ask else if (!seen) "That is your guess. Now see it." else if (!done) "'Watch' where it goes." else told
        S.LAY -> if (deep) (if (odd) "Two let go, and went 'straight'. The scooter still 'steers', so it goes round." else if (laid.size < 3) "Three films, seen from above. Lay them 'on each other'." else "One path does 'not' fit the others. 'Tap' it.") else if (laid.size < 3) "Three films, seen from above. Lay them 'on each other'." else "All 'one' picture! Water, ball and train do the same thing."
        S.HELD -> if (!done) "What bent the way of the ${tales.indices.first { it !in held }.let { noun(tales[it]) }}? 'Tap' it in the picture." else if (deep) "While something 'steers', the path bends. Let go, it runs 'straight'." else "Each had something that held it. Let go, all run 'dead straight'." }
    fun bet(i: Touch.Idea, ps: List<P>) { idea = i; line = ps; sound.pop() }
    Place(words, { StoryGround(if (step == S.TALE) tale else null) }, high = 134, pad = { when (step) {
        S.TALE -> { if (!seen) Reach { for ((i, says) in PATHS) Pick("", on = idea == i, says = says, icon = pathIcon(t, i), wide = 46) { bet(i, laid(drawnBy(i), t)) } }; if (!seen) Go("See it", idea != null) { seen = true } else Go("Go on", done) { next() } }
        S.LAY -> { if (laid.size < 3) Pick("Lay the next film") { val i = (0..2).first { it !in laid }; laid = laid + i; sound.pop() }; Go("Go on", done) { next() } }
        S.HELD -> { if (done) Reach { Sum(if (deep) "held: it bends" else "let go: p'straight'", 18, true) }; Go("Go on", done) { next() } } } }) {
        val size = constraints.box(); val d = k.d; val c = Offset(size.width / 2, size.height / 2)
        if (step == S.TALE) { val u = min(size.width, size.height) / 2 / 2.5f; val v = View(c, u)
            Canvas(Modifier.fillMaxSize().testTag("tale").semantics { contentDescription = "Seen from above: ${noun(tale)} going round ${if (t.way > 0) "anticlockwise" else "clockwise"}. The mark is at ${t.a.roundToInt()} degrees" }
                .fingerFor(nth to seen, onDown = { q -> if (seen) false else { stroke = listOf(v.back(q)); true } }, onMove = { q, _ -> stroke = stroke + v.back(q) }, onUp = { q, tapped -> if (!tapped) { val ps = stroke + v.back(q); Touch.read(ps, t)?.let { bet(it, ps) } }; stroke = emptyList() })) {
                val way = -6.4 * (1 - come * (2 - come)); val s = if (seen) gone * 2.9 else way
                tale(k, v, tale, t, s, who(scene.who, scene.girl)); if (line.isNotEmpty()) pencil(k, line.map(v::at), if (seen) 0.8f else 1f); if (stroke.size > 1) pencil(k, stroke.map(v::at))
                if (!seen) { val at = v.at(t.tip); drawCircle(Color.White, 17 * d, at, style = k.flat(4f)); drawCircle(Hue.clothDark, 17 * d, at, style = k.flat(2.2f)); if (come >= 1f || still) around(k, c, u * 0.5f, t.a - t.way * 60, t.way, Hue.ink.copy(alpha = 0.7f)) } } }
        else if (step == S.LAY) { val side = min(size.width * 0.64f, size.height * 0.62f); val home = Offset(size.width / 2, side / 2 + 8 * d); val rest = { i: Int -> Offset(size.width * (0.20f + 0.30f * i), size.height - 0.185f * size.width - 2 * d) }; val small = size.width * 0.27f
            val runs = List(3) { i -> rememberRun(i.takeIf { it in laid }, still, 800) }; val off by rememberRun(true.takeIf { odd }, still, 700); var held2 by remember { mutableStateOf<Pair<Int, Offset>?>(null) }
            Canvas(Modifier.fillMaxSize().testTag("films").semantics { contentDescription = "Three films of the same size. ${laid.size} lie on each other" }.fingerFor(laid.size to odd, onDown = { q -> val i = (0..2).firstOrNull { it !in laid && near(rest(it), q, small * 0.6f) }; if (i != null) { held2 = i to q; true } else false }, onMove = { q, _ -> held2 = held2?.copy(second = q) }, onUp = { q, tapped -> val h = held2; held2 = null; if (h != null && (tapped || near(home, q, side * 0.6f))) { laid = laid + h.first; sound.pop() } })) {
                drawRoundRect(Color.White.copy(alpha = 0.45f), home - Offset(side / 2, side / 2), Size(side, side), CornerRadius(14 * d)); drawRoundRect(Hue.ink.copy(alpha = 0.35f), home - Offset(side / 2, side / 2), Size(side, side), CornerRadius(14 * d), style = k.dashed(1.8f))
                for (i in laid + (0..2).filter { it !in laid }) { val g = easy(runs[i].value); val at = held2?.takeIf { it.first == i }?.second ?: mix(rest(i), home, g); val out = if (odd && tales[i] == Tale.SCOOTER) off else 0f; film(k, at + Offset(out * side * 0.0f, out * size.height * 0.40f), (small + (side - small) * g) * (1 - 0.45f * out), throws[i], tales[i], g) } }
            if (deep && laid.size == 3 && !odd) for ((i, n) in tales.withIndex()) { val steers = n == Tale.SCOOTER; Spot("The film of the ${noun(n)}", endOf(home, side, steers), 64.dp) { if (steers) { odd = true; note = null; sound.good() } else { note = "Two films end 'there', so that one fits. Which path lies alone?"; sound.thud() } }; if (i == 0) Unit } }
        else { val h = size.height / 3
            Canvas(Modifier.fillMaxSize().testTag("held").semantics { contentDescription = "Three pictures: ${tales.joinToString { noun(it) }}" }) { for ((i, n) in tales.withIndex()) { val v = vignette(i, size, throws[i]); drawRoundRect(n.sky, Offset(10 * d, i * h + 5 * d), Size(size.width - 20 * d, h - 10 * d), CornerRadius(16 * d)); if (i in held) drawRoundRect(Hue.square, Offset(10 * d, i * h + 5 * d), Size(size.width - 20 * d, h - 10 * d), CornerRadius(16 * d), style = k.flat(3f))
                drawContext.canvas.save(); drawContext.canvas.clipRect(10 * d, i * h + 5 * d, size.width - 10 * d, (i + 1) * h - 5 * d); val flat = Throw(90.0, -1); tale(k, v, n, flat, if (n == Tale.HOSE) 1.5 else 1.0, who(scene.who, scene.girl)); drawContext.canvas.restore()
                if (i in held) { tag(k, holder(n), v.at(P.polar(1.0, 150.0)) + Offset(-46 * d, -14 * d), Hue.squareDark, 16f) } } }
            for ((i, n) in tales.withIndex()) { val v = vignette(i, size, throws[i]); val now = tales.indices.firstOrNull { it !in held } == i; if (now) for ((says, at, right) in parts(n)) Spot(says, v.at(at), 52.dp) { if (right) { held = held + i; note = null; if (held.size == 3) sound.good() else sound.pop() } else { sound.thud(); note = if (says.startsWith("The ${noun(n)}")) "That is what went round. What 'kept' it going round?" else "That was not touching it. What did it 'run along' or 'hang on'?" } } } } } }

private fun noun(t: Tale) = when (t) { Tale.HOSE -> "water"; Tale.BALL -> "ball"; Tale.TRAIN -> "train"; Tale.SCOOTER -> "scooter" }
private fun holder(t: Tale) = when (t) { Tale.HOSE -> "the hose"; Tale.BALL -> "the string"; Tale.TRAIN -> "the rail"; Tale.SCOOTER -> "the turned wheel" }
/** What can be tapped in the small pictures, all of which let go at the top and go to the right. */
private fun parts(t: Tale): List<Triple<String, P, Boolean>> = when (t) { Tale.HOSE -> listOf(Triple("The hose, left of the opening", P.polar(1.0, 152.0), true), Triple("The water in the air", P(1.25, 1.0), false)); Tale.BALL -> listOf(Triple("The string", P(0.0, 0.52), true), Triple("The ball", P(1.0, 1.0), false)); Tale.TRAIN -> listOf(Triple("The rail", P.polar(1.0, 152.0), true), Triple("The train", P(0.8, 1.0), false)); Tale.SCOOTER -> listOf(Triple("The turned front wheel", going(Throw(90.0, -1), 1.0, true).first, true), Triple("The chalk on the ground", P.polar(1.0, 152.0), false)) }
private fun vignette(i: Int, size: Size, t: Throw): View { val h = size.height / 3; val u = h * 0.60f; return View(Offset(size.width * 0.42f, i * h + h * 0.92f), u, c = P.O) }
/** The far end of the path on a film that lies at [home]. */
private fun filmScale(side: Float) = side / 2 / 2.5f
private fun endOf(home: Offset, side: Float, steers: Boolean): Offset { val u = filmScale(side); val p = if (steers) going(Throw(0.0, 1), 1.9, true).first else P(1.0, 2.0); return Offset(home.x + (p.x * u).toFloat(), home.y - (p.y * u).toFloat()) }

/** A clear film: the ring, the place where it ended and the path. [g] runs to 1 while it turns (and is turned over, if need be) to lie as all others do. */
private fun DrawScope.film(k: Kit29, at: Offset, side: Float, t: Throw, tale: Tale, g: Float) { val u = filmScale(side); val turn = swing(0.0, t.a) * (1 - g); val my = if (t.way > 0) 1.0 else -1.0 + 2 * g; val r = CornerRadius(12 * k.d); val o = at - Offset(side / 2, side / 2)
    drawRoundRect(tale.sky.copy(alpha = 0.42f), o, Size(side, side), r); drawRoundRect(tale.film, o, Size(side, side), r, style = k.flat(1.8f))
    fun p(q: P): Offset { val w = P.polar(1.0, turn); val x = q.x; val y = q.y * my; return Offset(at.x + ((x * w.x - y * w.y) * u).toFloat(), at.y - ((x * w.y + y * w.x) * u).toFloat()) }
    val c = Throw(0.0, 1); val path = k.path; path.rewind(); for (i in 0..36) { val q = p(P.polar(1.0, i * 300 / 36.0 - 300)); if (i == 0) path.moveTo(q.x, q.y) else path.lineTo(q.x, q.y) }; drawPath(path, tale.film.copy(alpha = 0.85f), style = k.pen(3f)); rod(k, p(P.O), p(c.tip), Hue.rib, 2.6f); drawCircle(tale.film, 3 * k.d, p(P.O))
    path.rewind(); val steers = tale == Tale.SCOOTER; for (i in 0..12) { val q = p(going(c, i / 12.0 * 2.1, steers).first); if (i == 0) path.moveTo(q.x, q.y) else path.lineTo(q.x, q.y) }; drawPath(path, Hue.path, style = k.pen(4f)); val e = p(going(c, 2.1, steers).first); val b = p(going(c, 1.9, steers).first); arrowHead(k, e, b.dirTo(e), Hue.path, 10f, 4f); drawCircle(Color.White, 5.4f * k.d, p(c.tip)); drawCircle(Hue.clothDark, 4 * k.d, p(c.tip)) }

/** One tale, [s] spokes of way after the ring's end (before it when negative). */
internal fun DrawScope.tale(k: Kit29, v: View, tale: Tale, t: Throw, s: Double, who: Who) { val d = k.d; val c = v.at(P.O); val u = v.px(1.0); fun at(x: Double, steers: Boolean = false) = v.at(going(t, x, steers).first)
    when (tale) {
        Tale.HOSE -> { val path = k.path; path.rewind(); val first = 9.4; for (i in 0..64) { val back = first * (1 - i / 64.0); val r = if (back < 4.6) 1.0 else 1 - (back - 4.6) * 0.075; val p = v.at(P.polar(r, t.a - t.way * back * 180 / PI)); if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y) }
            drawPath(path, Color(0xFF2F4A1C).copy(alpha = 0.35f), style = k.pen(17f)); drawPath(path, Color(0xFFE9A21B), style = k.pen(13f)); drawPath(path, Color(0xFFFFD06A), style = k.pen(3.5f)); val e = v.at(t.tip); drawLine(Color(0xFF8C5A00), e.toward(t.a, 9 * d), e.toward(t.a + 180, 9 * d), 5 * d)
            // Water inside, as far as it has come, then in the air.
            val fill = (s + 6.4).coerceIn(0.0, 6.4); path.rewind(); for (i in 0..36) { val back = 6.4 - fill * i / 36; val r = if (back < 4.6) 1.0 else 1 - (back - 4.6) * 0.075; val p = v.at(P.polar(r, t.a - t.way * back * 180 / PI)); if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y) }; if (fill > 0.05) drawPath(path, Hue.path.copy(alpha = 0.85f), style = k.pen(5f))
            if (s > 0) { rod(k, e, at(s), Color.White.copy(alpha = 0.7f), 11f); rod(k, e, at(s), Hue.path, 7f); for (i in -1..1) drawCircle(Hue.path, 3 * d, at(s).toward(t.dir + i * 34, 11 * d)) } }
        Tale.BALL -> { bow(c, u, 0.0, 360.0, Color(0xFFA67E3C).copy(alpha = 0.5f), k.dashed(1.6f)); val b = at(s); if (s > 0.02) { rod(k, v.at(t.tip), b, Hue.path.copy(alpha = 0.7f), 3.4f, true); val e = c.toward(t.a, u * 0.55f); drawLine(Color(0xFF6B4B1E), c.toward(t.a, u * 0.2f), e, 2.6f * d, StrokeCap.Round); drawLine(Color(0xFF6B4B1E), b, b.toward(t.dir + 180 + 20, u * 0.3f), 2.6f * d, StrokeCap.Round); for (q in listOf(-28.0, 0.0, 28.0)) drawLine(Hue.clothDark, c.toward(t.a + q, u * 0.62f), c.toward(t.a + q, u * 0.74f), 2.4f * d, StrokeCap.Round) } else drawLine(Color(0xFF6B4B1E), c, b, 2.6f * d, StrokeCap.Round)
            person(k, c, u * 0.24f, who, if (s > 0) t.a else c.dirTo(b)); drawCircle(Color.Black.copy(alpha = 0.18f), 11 * d, b + Offset(2 * d, 4 * d)); drawCircle(Hue.cloth, 11 * d, b); drawArc(Color.White, -30f, 120f, false, b - Offset(6 * d, 6 * d), Size(12 * d, 12 * d), style = k.flat(2.4f)) }
        Tale.TRAIN -> { val from = t.a - t.way * 318; for (i in 0..40) { val a = from + t.way * 318 * i / 40.0; drawLine(Color(0xFF8A6238), c.toward(a, u - 9 * d), c.toward(a, u + 9 * d), 4.5f * d, StrokeCap.Butt) }; for (r in listOf(u - 5 * d, u + 5 * d)) bow(c, r, from, t.way * 318.0, Hue.iron, k.flat(2.4f))
            if (s > 0) rod(k, v.at(t.tip), at(s), Hue.path.copy(alpha = 0.6f), 3.4f, true); for (i in 2 downTo 0) { val (p, h) = going(t, s - i * 26 * d / u); car(k, v.at(p), h, if (i == 0) Hue.cloth else if (i == 1) Color(0xFF2E7FB8) else Color(0xFF2F9A6A), i == 0) } }
        Tale.SCOOTER -> { bow(c, u, t.a, -t.way * 318.0, Color.White.copy(alpha = 0.95f), k.pen(5f)); if (s > 0) { bow(c, u, t.a, t.way * s * 180 / PI, Hue.path.copy(alpha = 0.75f), k.dashed(3.6f)) }; val (p, h) = going(t, s, true); val q = v.at(p); val front = v.at(going(t, s + 0.24, true).first); val back = v.at(going(t, s - 0.22, true).first)
            drawLine(Color(0xFF26343E), back, front, 7 * d, StrokeCap.Round); drawLine(Color(0xFF101A20), back.toward(h - t.way * 13 + 180, 6 * d), back.toward(h - t.way * 13, 6 * d), 6 * d, StrokeCap.Round); val bend = h + t.way * 24; drawLine(Color(0xFF101A20), front.toward(bend + 180, 8 * d), front.toward(bend, 8 * d), 6.5f * d, StrokeCap.Round); drawLine(Hue.steel, front.toward(bend + 90, 13 * d), front.toward(bend - 90, 13 * d), 3.6f * d, StrokeCap.Round); person(k, q, 15 * d, who, h) } } }
internal fun DrawScope.car(k: Kit29, at: Offset, h: Double, color: Color, engine: Boolean) { val d = k.d; rotateBy(-h, at) { drawRoundRect(Color.Black.copy(alpha = 0.2f), at + Offset(-11 * d, -5 * d), Size(23 * d, 15 * d), CornerRadius(4 * d)); drawRoundRect(color, at + Offset(-11.5f * d, -7.5f * d), Size(23 * d, 15 * d), CornerRadius(4 * d)); if (engine) { drawCircle(Color(0xFF1E2A33), 3.4f * d, at + Offset(6 * d, 0f)); drawRect(Color.White.copy(alpha = 0.85f), at + Offset(-8 * d, -5 * d), Size(5 * d, 10 * d)) } else drawRoundRect(Color.White.copy(alpha = 0.55f), at + Offset(-7 * d, -4 * d), Size(14 * d, 8 * d), CornerRadius(2 * d)) } }
internal inline fun DrawScope.rotateBy(deg: Double, at: Offset, block: DrawScope.() -> Unit) { drawContext.canvas.save(); drawContext.transform.rotate(deg.toFloat(), at); block(); drawContext.canvas.restore() }

@Composable internal fun StoryGround(tale: Tale?) = androidx.compose.foundation.layout.Spacer(Modifier.fillMaxSize().drawWithCache { val r = Random(7); val d = density; val n = 130; val xs = FloatArray(n) { r.nextFloat() * size.width }; val ys = FloatArray(n) { r.nextFloat() * size.height }; val ts = FloatArray(n) { r.nextFloat() }
    onDrawBehind { drawRect(tale?.sky ?: Color(0xFFEFF1F4)); when (tale) { Tale.HOSE -> for (i in 0 until n) { val o = Offset(xs[i], ys[i]); for (q in -1..1) drawLine(Color(0xFF7DB05F), o, o + Offset(q * 4 * d, (-8 - 5 * ts[i]) * d), 1.6f * d, StrokeCap.Round) }; Tale.BALL -> for (i in 0 until n) drawCircle(if (i % 3 == 0) Color(0xFFFBEBC6) else Color(0xFFD9BE82), (1.2f + 1.4f * ts[i]) * d, Offset(xs[i], ys[i]))
        Tale.TRAIN -> { var y = 0f; val h = 26 * d; var i = 0; while (y < size.height) { if (i % 2 == 0) drawRect(Color(0xFFC4B4E0), Offset(0f, y), Size(size.width, h)); y += h; i++ } }; Tale.SCOOTER -> for (i in 0 until n) drawCircle(Color.White.copy(alpha = 0.25f), (0.8f + 1.2f * ts[i]) * d, Offset(xs[i], ys[i])); null -> { val g = 26 * d; var x = g; while (x < size.width) { drawLine(Color(0xFFE0E4EA), Offset(x, 0f), Offset(x, size.height), 1f); x += g }; var y = g; while (y < size.height) { drawLine(Color(0xFFE0E4EA), Offset(0f, y), Offset(size.width, y), 1f); y += g } } } } })
