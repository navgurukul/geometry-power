package org.navgurukul.geometry.g07

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.foot
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.QuietButton
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.cos
import kotlin.math.sin

/** A red-earth floor with rice powder and three colours. */
private object Floor { val ground = Color(0xFFFFF4E6); val earth = Color(0xFF9C4A32); val deep = Color(0xFF7C3521); val white = Color(0xFFFFF8EC); val pink = Color(0xFFE8417F); val yellow = Color(0xFFFFC62E); val green = Color(0xFF3FA05A); val glow = Color(0xFFA23417) }

/** The rangoli without its extra dots: every stroke is laid eight times, by every fold and turn, so it is exact. */
private class Kolam { private val petal = petal(0.16, 0.60, 0.15); private val leaf = petal(0.20, 0.78, 0.115); private val paths = ArrayList<Pair<Path, Color>>(); private val lines = Path(); private var sized = Size.Zero
    private fun petal(from: Double, to: Double, w: Double) = List(25) { i -> val s = i / 24.0; P(from + (to - from) * s, w * sin(PI * s) * (1 - 0.35 * s)) }.let { it + it.reversed().map { p -> P(p.x, -p.y) } }
    fun DrawScope.draw(p: Plot) { if (sized != size) { sized = size; paths.clear(); lines.rewind(); val turns = Dotted.MOVES.take(4)
            fun Path.lay(ps: List<P>, f: (P) -> P, shut: Boolean = true) { ps.forEachIndexed { i, q -> val o = p.at(f(q)); if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }; if (shut) close() }
            for ((shape, turn, c) in listOf(Triple(leaf, 45.0, Floor.green), Triple(petal, 0.0, Floor.pink))) { val path = Path(); for (m in turns) path.lay(shape, { m.apply(spin(it, P.O, turn)) }); paths += path to c; lines.addPath(path) }
            for (m in turns) for (k in listOf(-1, 1)) { val arc = List(17) { i -> P.polar(0.30, -90 + 180.0 * i / 16).let { P(0.86 - it.x * 0.62, 0.30 * k + it.y) } }; lines.lay(arc, { m.apply(it) }, shut = false) } }
        for ((path, c) in paths) { drawPath(path, c.copy(alpha = 0.92f)) }
        drawPath(lines, Floor.white.copy(alpha = 0.28f), style = Stroke(6.5f * density, cap = StrokeCap.Round, join = StrokeJoin.Round)); drawPath(lines, Floor.white, style = Stroke(2.8f * density, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(Floor.yellow, p.px(0.125), p.at(P.O)); drawCircle(Floor.white, p.px(0.125), p.at(P.O), style = Stroke(2.6f * density)); for (i in 0..7) { val q = P.polar(if (i % 2 == 0) 0.70 else 0.90, 45.0 * i); drawCircle(Floor.white, 3.4f * density, p.at(q)) } } }

private val FLOOR = Span(P(-1.2, -1.2), P(1.2, 1.2))
private fun line(i: Int): Pair<P, P> { val d = P.polar(1.0, listOf(90.0, 135.0, 0.0, 45.0)[i]); val far = 1.0 / maxOf(abs(d.x), abs(d.y)) * 1.08; return -d * far to d * far }
/** The nearest place on a fold line when [q] is as good as on one. */
private fun snapped(q: P, by: Double = 0.055): P { val f = (0..3).map { val (a, b) = line(it); foot(q, a, b) }.minBy { it far q }; return if (f far q < by) f else q }

/**
 * The floor. Threads show the four fold lines: null when nothing is said about them, else taut or snapped. [ghosts] are the places the dots go to under one
 * fold: a hollow ring where a dot is missing. [chosen] threads are picked by the learner.
 */
@Composable private fun RangoliFloor(dots: List<P>, threads: List<Boolean?>, modifier: Modifier = Modifier, chosen: Collection<Int> = emptyList(), look: Int? = null, fresh: Int = -1, onFloor: ((P) -> Unit)? = null, onDrag: ((P) -> Unit)? = null, onThread: ((Int) -> Unit)? = null) { val kolam = remember { Kolam() }; var box by remember { mutableStateOf(IntSize.Zero) }; val dp = LocalDensity.current.density; val still = LocalStill.current; val t = remember { Animatable(0f) }; var held by remember { mutableStateOf(false) }
    LaunchedEffect(look) { t.snapTo(0f); if (look != null) { if (still) t.snapTo(1f) else t.animateTo(1f, tween(850)) } }
    fun plot(s: Size) = Plot.fit(FLOOR, s, 4 * dp)
     fun plot() = plot(Size(box.width.toFloat(), box.height.toFloat()))
     fun peg(p: Plot, i: Int, end: Int) = p.at(line(i).let { if (end == 0) it.first else it.second })
    Box(modifier) { Canvas(Modifier.matchParentSize().onSizeChanged { box = it }.testTag("floor").semantics { contentDescription = "A rangoli with ${dots.size} extra ${if (dots.size == 1) "dot" else "dots"}" + (if (dots.isEmpty()) "" else ", at " + dots.joinToString(", ") { "${norm(it.dir).roundToInt() % 360}°" }) }.finger(
            onDown = { at -> val p = plot(); held = onDrag != null && dots.isNotEmpty() && (p.at(dots.last()) - at).getDistance() < 34 * dp; held || onFloor != null || onThread != null },
            onMove = { at, _ -> if (held) onDrag?.invoke(plot().back(at).let { P(it.x.coerceIn(-0.98, 0.98), it.y.coerceIn(-0.98, 0.98)) }) },
            onUp = { at, tapped -> if (held && !tapped) { held = false; return@finger }; held = false; val p = plot(); val near = (0..3).minBy { i -> minOf((peg(p, i, 0) - at).getDistance(), (peg(p, i, 1) - at).getDistance()) }; val d = minOf((peg(p, near, 0) - at).getDistance(), (peg(p, near, 1) - at).getDistance()); if (onThread != null) { if (d < 40 * dp) onThread(near) } else p.back(at).let { if (abs(it.x) <= 1 && abs(it.y) <= 1) onFloor?.invoke(it) } })) {
            drawRoundRect(Floor.earth, cornerRadius = CornerRadius(18 * density)); for (i in 0..26) { val a = i * 2.399; drawCircle(Floor.deep.copy(alpha = 0.35f), (1.3f + i % 3) * density, center + Offset(cos(a).toFloat(), sin(a).toFloat()) * (size.minDimension * 0.09f * kotlin.math.sqrt(i + 1f))) }
            drawRoundRect(Floor.deep, Offset(3 * density, 3 * density), Size(size.width - 6 * density, size.height - 6 * density), CornerRadius(15 * density), style = Stroke(2.5f * density)); val p = plot(size); with(kolam) { draw(p) }
            for (i in 0..3) { val a = peg(p, i, 0); val b = peg(p, i, 1); val ok = threads[i]; val on = i in chosen; val m = (a + b) / 2f; val u = (b - a).unit(); val v = Offset(-u.y, u.x)
                if (ok == false && !on) { val gap = 26 * density; for ((s, e) in listOf(a to m - u * gap, b to m + u * gap)) { drawLine(Floor.white.copy(alpha = 0.5f), s, s + (e - s) * 0.18f, 2 * density, StrokeCap.Round) } }
                else { drawLine(Floor.deep.copy(alpha = 0.8f), a, b, (if (on || ok == true) 6.5f else 4f) * density, StrokeCap.Round); drawLine(if (on || ok == true) Color.White else Floor.white.copy(alpha = 0.75f), a, b, (if (on || ok == true) 3.4f else 1.6f) * density, StrokeCap.Round, if (ok == null && !on) null else PathEffect.dashPathEffect(floatArrayOf(10 * density, 6 * density))) }
                for (o in listOf(a, b)) { drawCircle(Floor.deep, 9.5f * density, o); drawCircle(if (on) Color.White else if (ok == false) Floor.earth else Floor.yellow, 7.5f * density, o); if (ok == false) crossMark(o, 5 * density, Floor.white) else if (ok == true) tickMark(o, 5.4f * density, Floor.deep) else if (on) drawCircle(Floor.deep, 3.4f * density, o) } }
            for ((i, d) in dots.withIndex()) { val o = p.at(d); if (held && i == dots.lastIndex) drawCircle(Color.White.copy(alpha = 0.3f), 24 * density, o); drawCircle(Floor.deep, 11 * density, o + Offset(0f, 1.5f * density)); drawCircle(Color.White, 10 * density, o); drawCircle(Color(0xFF2B6CC4), 6 * density, o) }
            if (look != null) { val (a, b) = line(look); for (d in dots) { val f = foot(d, a, b); val q = f + (d - f) * cos(PI * t.value); val o = p.at(q); if (t.value > 0.02f) drawLine(Color.White.copy(alpha = 0.6f), p.at(d), o, 1.5f * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4 * density, 4 * density))); drawCircle(Floor.deep, 13.5f * density, o, style = Stroke(5 * density)); drawCircle(Floor.yellow, 13.5f * density, o, style = Stroke(3 * density)); if (t.value > 0.99f && dots.none { it.near(q, 0.04) }) crossMark(o, 7 * density, Floor.yellow) } } }
        if (box != IntSize.Zero) { val p = plot(); if (onThread != null) for (i in 0..3) for (e in 0..1) QuietSpot("thread ${i + 1}" + (if (e == 0) "" else ", other end") + (if (threads[i] == true) ", works" else if (threads[i] == false) ", broken" else if (i in chosen) ", chosen" else ""), peg(p, i, e)) { onThread(i) }
            if (onFloor != null) for (d in listOf(0, 1, 2, 3, 4, 5, 6, 7).map { P.polar(0.7, 45.0 * it) } + (0..7).map { P.polar(0.7, 45.0 * it + 20) }) QuietSpot("floor ${Math.round(d.dir)}", p.at(d), 40.dp) { onFloor(d) } } } }

/** Which of the four turns and four folds still leave the pattern the same: small signs, whole or struck out. Not [known]: the learner is to say it first. */
@Composable private fun Left8(alive: List<Boolean>, known: Boolean, modifier: Modifier = Modifier) { val set = rememberGeo()
    Canvas(modifier.semantics { contentDescription = if (known) "Turns left: ${alive.take(4).count { it }}. Folds left: ${alive.drop(4).count { it }}." else "Turns left and folds left: not known yet." }) { val w = size.width / 2
        for (k in 0..1) { val l = w * k + 3 * density; drawRoundRect(Color.White, Offset(l, 0f), Size(w - 6 * density, size.height), CornerRadius(14 * density)); drawRoundRect(Ella.edge, Offset(l, 0f), Size(w - 6 * density, size.height), CornerRadius(14 * density), style = Stroke(1.2f * density)); val n = alive.drop(4 * k).take(4).count { it }
            geo(set, if (!known) (if (k == 0) "? turns" else "? folds") else if (k == 0) "$n ${if (n == 1) "turn" else "turns"}" else "$n ${if (n == 1) "fold" else "folds"}", Offset(l + w / 2 - 3 * density, size.height * 0.27f), sans(17.sp, Ella.ink, androidx.compose.ui.text.font.FontWeight.Bold))
            for (i in 0..3) { val c = Offset(l + (w - 6 * density) * (i + 0.5f) / 4, size.height * 0.70f); val r = 10 * density; val ok = !known || alive[4 * k + i]; val tone = if (ok && known) Floor.glow else Color(0xFF9A8C86)
                if (k == 0) { drawCircle(tone.copy(alpha = 0.35f), r, c, style = Stroke(1.6f * density)); drawArc(tone, -90f, if (i == 0) 360f else 90f * i, false, c - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(3.4f * density, cap = StrokeCap.Round)) }
                else { drawRect(tone.copy(alpha = 0.5f), c - Offset(r, r) * 0.85f, Size(r * 1.7f, r * 1.7f), style = Stroke(1.6f * density)); val u = P.polar(1.0, listOf(90.0, 135.0, 0.0, 45.0)[i]).let { Offset(it.x.toFloat(), -it.y.toFloat()) } * (r * 1.15f); drawLine(tone, c - u, c + u, 3 * density, StrokeCap.Round) }
                if (!ok) crossMark(c, 9 * density, Ella.missText, 3 * density) } } } }

/** Put one dot down so that one fold is left; or, with [turns], four dots so that every turn is left and no fold. */
class SpareOne(val turns: Boolean = false) : Problem { override val family = COUNT_FOLDS; override val difficulty = if (turns) 0.55 else 0.35; override val answer = if (turns) left(4, 0) else "1"
    /** Four dots laid by folding instead of turning: the two folds and the half turn they make are back, and no quarter turn. */
    override val bugAnswers = if (turns) mapOf(TURNS to left(2, 2)) else emptyMap()
    companion object { fun left(up: Int, down: Int) = "$up ${if (up == 1) "turn" else "turns"}, $down ${if (down == 1) "fold" else "folds"}" } }

/** One dot is given, off every line. Put down one more, so that a fold works again: its twin across any of the four lines. */
class TwinDot : Problem { override val family = COUNT_FOLDS; override val difficulty = 0.55; override val answer = SpareOne.left(1, 1)
    /** The place opposite: a half turn away, and no fold. */
    override val bugAnswers = mapOf(HALF_TURN to SpareOne.left(2, 0)) }

private enum class Ra { SPOIL, SAVE, MEND, TWIN, SPIN, LAST }
@Composable private fun Sweep(stuck: Boolean, lend: () -> Unit, clear: () -> Unit) = Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { QuietButton("Sweep away", clear); if (stuck) QuietButton("Lay one for me", lend) }
/** "One dot too many": a dot spoils a rangoli. What is left depends on where it lies. Whoever comes back finds it spoiled, and has one dot to win a fold back. */
@Composable internal fun SpoilIt(stage: Stage) { val deep = stage.depth > 2; var at by remember { mutableStateOf(if (deep) Ra.TWIN else Ra.SPOIL) }
    /** A place off every line. */
    fun odd() = P.polar(0.72, 22.0 + 90 * stage.rng.nextInt(4))
    val dots = remember { mutableStateListOf<P>().also { if (deep) it += odd() } }; val d = Dotted(dots.toList()); val up = d.up; val down = d.down; val sound = LocalSounds.current; val buzz = rememberBuzz(); var told by remember { mutableStateOf(false) }; var spun by remember { mutableStateOf(false) }; var moved by remember { mutableStateOf(false) }; var look by remember { mutableStateOf<Int?>(null) }; var spare by remember { mutableIntStateOf(0) }; var laid by remember { mutableIntStateOf(0) }
    /** The floor shows what is left, except while the learner still has to say it. */
    val known = !((at == Ra.SAVE || at == Ra.TWIN) && !told || at == Ra.SPIN && !spun)
    /** Where a second dot comes to lie: on a twin of the first when it is near one, but never on the first. */
    fun second(q: P): P? { val twin = Dotted.orbit(dots[0]).minBy { it far q }; val go = if (twin far q < 0.13) twin else snapped(q); return go.takeIf { it.len > 0.16 && it far dots[0] > 0.2 } }
    fun put(q: P) { val s = snapped(q); val near = dots.firstOrNull { it far q < 0.1 }; when (at) {
        Ra.SPOIL -> if (s.len > 0.16) { dots.clear(); dots += s; sound.thud() }
        Ra.SAVE -> if (s.len > 0.16) { dots.clear(); dots += s; moved = true; sound.pop(); if (known && Dotted.lineOf(s) != null) buzz() }
        Ra.TWIN -> second(q)?.let { if (dots.size < 2) dots += it else dots[1] = it; sound.pop() }
        else -> if (near != null && dots.size > 1 && near != dots[0]) { laid++; dots.remove(near) } else if (known || dots.size < 4) { laid++; val twin = Dotted.orbit(dots[0]).minBy { it far q }; if (twin far q < 0.13) { if (dots.none { it.near(twin, 0.03) }) { dots += twin; buzz() } } else if (dots.size < 9) dots += s } } }
    fun drag(q: P) { if (at == Ra.TWIN) { if (dots.size == 2) { val was = dots[1]; second(q)?.let { dots[1] = it }; if (known && was != dots[1] && Dotted(dots.toList()).down > 0) buzz() } } else if (at == Ra.SPOIL || at == Ra.SAVE) { val s = snapped(q); if (s.len > 0.16 && dots.isNotEmpty()) { val was = Dotted.lineOf(dots[0]) != null; dots[0] = s; moved = true; if (known && !was && Dotted.lineOf(s) != null) buzz() } } }
    /** For whoever keeps missing: dots that no turn (or fold) brings are swept up, and the next one that is still missing is laid. */
    fun lend() { val all = if (at == Ra.SPIN) List(4) { spin(dots[0], P.O, 90.0 * it) } else Dotted.orbit(dots[0]); dots.removeAll { d -> all.none { it.near(d, 0.03) } }; all.firstOrNull { q -> dots.none { it.near(q, 0.03) } }?.let { dots += it; sound.pop() } }
    val stuck = at == Ra.SPIN && spun || at == Ra.MEND && laid > 5
    val goal = if (at == Ra.TWIN) TwinDot() else SpareOne(at == Ra.SPIN); LaunchedEffect(Unit) { if (deep) stage.asked() }
    when (at) {
        Ra.LAST -> { val p = remember { generateSequence { Dotted.any(stage.rng) }.first { it.down in (if (deep) 0..2 else 1..2) } }; Question(stage, p, "Keep this") { stage.done(Keepsake("A dot on a 'fold line' is its own twin. A dot anywhere else needs a twin across every line.", if (deep) "4 dots, all leaning one way ⇒ 4 turns, 0 folds" else "4 fold lines ⇒ 4 or 8 dots", if (deep) "Two dots that are twins across one line of a rangoli leave 1 turn and 1 fold." else "One dot on a line of a square rangoli leaves 1 turn and 1 fold.")) } }
        else -> { val won = when (at) { Ra.SPOIL -> dots.isNotEmpty(); Ra.SAVE, Ra.TWIN -> known && down == 1; Ra.MEND -> up == 4 && down == 4; else -> known && up == 4 && down == 0 }
            val say = when (at) { Ra.SPOIL -> if (dots.isEmpty()) "This rangoli has 4 turns and 4 'folds'." else if (down == 1) "Three turns and three folds are spoiled, but one 'fold' lives." else "One dot, and every fold is spoiled: only the full turn is left."
                Ra.SAVE -> if (won) "One 'fold' lives. The dot lies on that line, so it is its own twin." else if (told) "Drag the dot: the ring shows where a 'fold' puts it." else "Drag the dot to a place where one 'fold' still works."
                Ra.TWIN -> if (won) "One 'fold' works again: the dots are twins across it." else if (!known) "Add just one more dot, so that a 'fold' works again." else if (up == 2) "That is a half turn away: it turns, but no 'fold' works." else "No 'fold' works: these two are not twins."
                Ra.MEND -> if (won) (if (dots.size == 4) "Four dots, and all is well again." else "All is well again. Could fewer dots do it?") else "Now mend it: add dots until all 4 turns and 4 'folds' are back."
                else -> if (won) "All 4 turns, and not one 'fold'." else if (!known) "Harder: get back all 4 turns, but no 'fold' at all." else if (up == 4) "All 4 turns are back, but so are the 'folds'." else if (down > 0) (if (down == 1) "A 'fold' still works, and some turns are missing." else "$down 'folds' work, and some turns are missing.") else "Some turns are still missing." }
            val under = when (at) { Ra.SPOIL -> if (dots.isEmpty()) "Drop one dot off the middle, and see." else "Drag the dot about, if you like."; Ra.SAVE -> ""; Ra.TWIN -> if (won) "It had 4 such places, one for each line." else if (known) "Move it: a ring shows where a fold needs it." else if (dots.size < 2) "One dot has spoiled this rangoli." else "You can still move it."; Ra.MEND -> if (won) (if (dots.size == 4) "On a line it takes 4 dots, elsewhere 8." else "") else "Tap a dot to sweep it away."; else -> if (won) "A fold would make them lean the other way." else if (!known) "Lay 3 more dots, then turn it and see." else "Tap where the first dot goes after each turn." }
            Table(say, under, Floor.ground, glow = Floor.glow, hands = if (at == Ra.SPIN) bothHigh() else mainHigh(), pad = { when (at) {
                Ra.SPOIL -> MainButton("Save one fold", { at = Ra.SAVE; if (down > 0 || dots[0].len < 0.4) dots[0] = P.polar(0.72, 22.0); stage.asked() }, enabled = won)
                Ra.SAVE -> MainButton(if (won) "Mend the rest" else "Which folds work?", { if (won) at = Ra.MEND else { if (!told) { told = true; stage.answered(goal, "$down", guess = 0.15, stage = 2); if (down == 1) sound.good() }; spare++; look = (look ?: -1).plus(1) % 4 } }, enabled = moved)
                Ra.TWIN -> MainButton(if (won) "A harder one" else if (known) "Show me a fold" else "Fold it and see", { if (won) { at = Ra.SPIN; look = null; val q = odd(); dots.clear(); dots += q; stage.asked() } else { if (!told) { told = true; stage.answered(goal, SpareOne.left(up, down), guess = 0.1, stage = 2); if (down == 1) sound.good() else sound.thud() }; if (down != 1) { spare++; look = (look ?: -1).plus(1) % 4 } } }, enabled = dots.size == 2)
                Ra.MEND -> if (won) MainButton("One more rangoli", { at = Ra.LAST }) else Sweep(stuck, { lend() }) { val q = dots[0]; dots.clear(); dots += q }
                else -> if (won) MainButton("One more rangoli", { at = Ra.LAST }) else { if (dots.size > 1 || stuck) Sweep(stuck, { lend() }) { val q = dots[0]; dots.clear(); dots += q }; if (!known) MainButton("Turn it and see", { spun = true; stage.answered(goal, SpareOne.left(up, down), guess = 0.05, stage = 3); if (up == 4 && down == 0) sound.good() else sound.thud() }, enabled = dots.size == 4) } } }) {
                RangoliFloor(dots, if (known) d.alive.drop(4) else List(4) { null }, Modifier.square(), look = look.takeIf { (at == Ra.SAVE || at == Ra.TWIN) && !won && spare > 0 }, onFloor = { look = null; put(it) }, onDrag = { look = null; drag(it) })
                Left8(d.alive, known, Modifier.fillMaxWidth().tall(66, 1f)) } } } }

/** A rangoli with some extra dots: pick the fold lines that still work. */
@Composable internal fun ThreadAsk(stage: Stage, p: Dotted, button: String, after: () -> Unit) { val on = remember(p) { mutableStateListOf<Int>() }; var done by remember(p) { mutableStateOf(false) }; var look by remember(p) { mutableStateOf<Int?>(null) }; val sound = LocalSounds.current; val live = (0..3).filter { p.alive[4 + it] }; val ok = on.toSet() == live.toSet()
    fun hand() { done = true; if (ok) sound.good(); stage.answered(p, if (ok) p.answer else if (on.size == p.down) "${on.size}, but not these" else "${on.size}", correct = ok, guess = 1.0 / 16, stage = 2); look = on.firstOrNull { it !in live } ?: live.firstOrNull { it !in on } ?: live.firstOrNull() ?: 0 }
    val bad = on.firstOrNull { it !in live }; val more = live.count { it !in on }
    Table(if (!done) "The dots were added later: which 'fold lines' still work?" else if (bad != null) "Fold it there: a dot lands where there is none." else if (more > 0) "This 'fold line' works too: every dot lands on a dot." else if (live.isEmpty()) "None: no fold lays every dot on a dot." else "Yes: every dot lands on a dot.", if (!done) "Tap the ends of the threads." else if (live.isEmpty() && p.up > 1) "But it still turns onto itself ${p.up} ways." else "Tap a thread to see its fold.", Floor.ground, glow = Floor.glow, hands = bothHigh(),
        pad = { if (done) MainButton(button, after) else { if (on.isEmpty()) QuietButton("Not one works", { hand() }); MainButton(if (on.size == 1) "Only this one" else if (on.isEmpty()) "These" else "These ${on.size}", { hand() }, enabled = on.isNotEmpty()) } }) {
        RangoliFloor(p.dots, if (done) p.alive.drop(4) else List(4) { null }, Modifier.square(), chosen = if (done) emptyList() else on, look = look, onThread = { i -> if (done) look = i else if (!on.remove(i)) on += i }) } }
