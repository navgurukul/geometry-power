package org.navgurukul.geometry.g16

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.rememberGeo
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.sin

// "Dance her part": the first dancer's path is drawn in powder. The learner draws the last one's, then all three dance it.

/** One dance: Asha's path, the ribbons, and the four paths someone might draw for the last dancer. */
internal class Dance(val crossed: Boolean, val turn: Double, val path: List<P>, val lines: List<Pair<P, P>>, val swapped: Boolean) {
    private val order = if (swapped) listOf(1, 0) else listOf(0, 1); val moves = order.map { i -> Move.flip(lines[i].first, lines[i].first + lines[i].second) }
    /** Every dancer's path, in the order the copies are made. */ val all = listOf(path, moves[0].apply(path), (moves[0] then moves[1]).apply(path)); val total = moves[0] then moves[1]
    private fun round(d: Double) = path.map { turnedBy(it, d) }
    /** What a finger could mean, in words that name the wrong idea, the truth first. */
    val options: List<Pair<String, List<P>>> = if (!crossed) listOf(SAME to path, MIRROR to all[1], "turned round" to round(180.0), "mirrored and turned round" to all[1].map { turnedBy(it, 180.0) })
        else listOf(TURNED to all[2], MIRROR to all[1], HALF to round(total.turn / 2), OTHER to round(-total.turn), "the same path" to path)
    companion object { const val SAME = "the same path"; const val MIRROR = "mirrored"; const val TURNED = "a quarter turned"; const val HALF = "half as far turned"; const val OTHER = "turned the other way"
        const val HALFWAY = 2.8; const val OUT = 3.9
        fun make(crossed: Boolean, turn: Double, step: Int, swapped: Boolean, first: Double = 112.0): Dance { val s = Way.soft(Way.STEPS[step % Way.STEPS.size]); fun g(p: P) = turnedBy(p, turn)
            return if (!crossed) Dance(false, turn, s.map { g(it + P(-2 * HALFWAY, 0)) }, listOf(-HALFWAY, HALFWAY).map { g(P(it, 0)) to g(P(0, 1)) }, swapped) else { val d = 180.0; Dance(true, turn, s.map { g(turnedBy(it * 0.72, 20.0) + P.polar(OUT, d)) }, listOf(first, first + 45).map { P.O to g(P.polar(1.0, it)) }, swapped) } } }
}
private enum class Part { DRAW, FOUR, DANCE, TOLD, FRIENDS }

@Composable
internal fun DancePart(stage: Stage) { val deep = stage.depth >= 2; val sounds = LocalSounds.current; val turn = remember { if (deep) leaning(stage) else rowLeaning(stage) }; val steps = remember { Way.STEPS.indices.shuffled(stage.rng) }
    var round by remember { mutableIntStateOf(0) }; val d = remember(round) { Dance.make(deep, turn, steps[round], swapped = deep && round == 1, first = if (deep && round == 1) 25.0 else 112.0).also { stage.asked() } }
    var part by remember { mutableStateOf(Part.DRAW) }; val run = rememberRun(stage.still); var drawn by remember { mutableStateOf<List<P>>(emptyList()) }; var said by remember { mutableIntStateOf(-1) }; var fault by remember { mutableStateOf("") }; val right = said == 0
    val cards = remember(d) { d.options.indices.take(4).shuffled(stage.rng) }; val wear = Wear.row
    fun told(i: Int, line: List<P>) { said = i; drawn = line; fault = ""; val o = d.options; val bugs = if (deep) mapOf(Bug.FLIPS to Dance.MIRROR, Bug.GAP to Dance.HALF, Bug.ORDER to Dance.OTHER) else mapOf(Bug.FLIPS to Dance.MIRROR)
        stage.answered(Told("one-for-two", if (deep) 0.45 else 0.35, o[0].first, bugs), o[i].first, i == 0, look = d.lines[0].let { (a, u) -> org.navgurukul.geometry.core.learn.Look.of(listOf(a - u * 5.0, a + u * 5.0), others = 1, closed = false) }, stage = if (deep) 2 else 1, turned = if (deep) 90.0 else null)
        part = Part.DANCE; run.go(4.6) { if (right || said == 0) sounds.good() else sounds.pop(); part = Part.TOLD } }
    fun lifted(line: List<P>) { val start = d.all[2].first(); if (line.size > 1 && (line.first() far start) > 2.4) { fault = "Start from her 'ring'."; return }; val i = Way.read(line, d.options.map { it.second }); if (i == null) fault = "I could not follow that. One line, from her 'ring', like Asha's." else told(i, line) }
    val task = when (part) {
        Part.DRAW -> fault.ifEmpty { if (round == 0) "The green path is Asha's dance. Draw 'Chand's' path, from her ring." else if (deep) "The numbers have 'swapped'. Draw Chand's path now." else "A new dance. Draw 'Chand's' path, from her ring." }
        Part.FOUR -> "Which path is 'Chand's'?"
        Part.DANCE -> "Bina copies Asha over ribbon 1. Chand copies 'Bina' over ribbon 2."
        Part.TOLD -> if (deep) { val way = if (d.total.turn > 0) "left" else "right"; when (d.options[said].first) { Dance.TURNED -> "Yes. Her path is Asha's, a 'quarter' turned $way."; Dance.MIRROR -> "You drew it 'mirrored', like Bina's. After two flips it is only 'turned'."; Dance.HALF -> "You turned it by the angle between the ribbons. She turns by 'twice' that."; Dance.OTHER -> "You turned it the 'other' way. It turns from ribbon 1 towards ribbon 2."; else -> "Hers is Asha's path, a 'quarter' turned." } }
            else when (d.options[said].first) { Dance.SAME -> "Yes, the 'same' path as Asha's. Two flips only slid it."; Dance.MIRROR -> "You drew it 'mirrored', like Bina's. The second flip turns it back again."; else -> "Hers is Asha's own path. Two flips only 'slid' it." }
        Part.FRIENDS -> if (deep) "Try it with two friends: stand round a stone, and copy." else "Try it with two friends. Who moves like you: the next one, or the 'third'?" }
    Place(Hue.roof, task, low = 76, pad = {
        when (part) {
            Part.DRAW -> Chip("Show me four paths") { fault = ""; part = Part.FOUR }
            Part.FOUR -> Line { cards.forEachIndexed { k, i -> val p = d.options[i].second; Press({ told(i, p.map { it - p.first() + d.all[2].first() }) }, color = Color(0xFFFFFDF7), shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp), border = Color(0x33000000), borderWidth = 1.dp) { val says = "Path ${k + 1}: ${tellPath(p)}"; Canvas(Modifier.size(68.dp).semantics { contentDescription = says }) { little(p) } } } }
            Part.DANCE -> {}
            Part.TOLD -> Line { Go(Hue.roof, "Next") { if (round == 0) { drawn = emptyList(); said = -1; round = 1; part = Part.DRAW } else part = Part.FRIENDS } }
            Part.FRIENDS -> Go(Hue.roof, "Keep this") { stage.done(if (deep) Keepsake("Two flips over crossing lines turn a path, by twice the angle between the lines.", "45° → turn 90°", "Change the order, and it turns the other way.") else Keepsake("Flip a path twice, over lines side by side, and it is the same path again, slid along.", "flip, flip = slide", "The third dancer moves like the first.")) } }
    }) { size -> val set = rememberGeo(); val fig = remember { Figure16() }; val plot = remember(size) { middle(size, HALF_FLOOR, LONG_FLOOR) }; val live = remember(d, part == Part.DRAW) { Powder() }; var tick by remember { mutableIntStateOf(0) }; val (time, wake) = rememberIdle(stage.still)
        val trails = remember(d, size) { d.all.map { ps -> Powder().also { p -> ps.forEach { p.add(plot.at(it)) } } } }; val mine = remember(drawn, size) { Powder().also { p -> drawn.forEach { p.add(plot.at(it)) } } }; val points = remember { ArrayList<P>() }
        Ground(Turf.ROOF, HALF_FLOOR, LONG_FLOOR, turn, crosses = false)
        Canvas(Modifier.fillMaxSize().then(wake).testTag("scene").semantics { contentDescription = "Roof with two ribbons, ${if (deep) "crossing" else "side by side"}. Asha's path: ${tellPath(d.path)}. Chand's ring is empty."; shows(Seen(part.name, plot::at, d)) }.fingerFor(round to part, onDown = { if (part != Part.DRAW) false else { points.clear(); live.clear(); points += plot.back(it); live.add(it); fault = ""; tick++; true } },
            onMove = { at, _ -> if (part == Part.DRAW) { if (live.last?.let { (it - at).getDistance() > 3f } != false) { live.add(at); points += plot.back(at); tick++ } } }, onUp = { _, _ -> if (part == Part.DRAW) lifted(points.toList()) })) {
            tick; for (i in 0..1) { val n = if (d.swapped) 1 - i else i; ribbon(plot, d.lines[i].first, d.lines[i].second, n); grip(set, plot, plot.gripAt(d.lines[i].first, d.lines[i].second, size, 34.dp.toPx()), d.lines[i].second, n) }
            val k = run.ease; val dancing = part == Part.DANCE; val over = part == Part.TOLD || part == Part.FRIENDS
            trails[0].draw(this, wear[0].cloth, 1f, if (dancing || over) 0.45f else 0.85f); trails[0].arrow(this, wear[0].dark)
            if (part == Part.DRAW) live.draw(this, POWDER, 1f, 0.9f) else mine.draw(this, POWDER, 1f, if (dancing) 0.55f else 0.8f)
            if (dancing || over) for (i in 1..2) trails[i].draw(this, wear[i].cloth, if (over) 1f else k, 0.6f)
            val t = if (over) 1f else if (dancing) k else 0f
            for (i in 0..2) { val f = step(d, i, t); if (i == 0 || dancing || over) { fig.draw(this, plot, f, wear[i], sway = if (stage.still) 0f else sway(time.value, i) + (if (dancing) sin(k * 40) * 9 else 0f)); handTag(set, plot, f, i == 1) } else { val c = plot.at(d.all[i][0]); drawCircle(wear[i].cloth.copy(alpha = 0.22f), plot.px(0.95), c); drawCircle(wear[i].dark, plot.px(0.95), c, style = Stroke(3.dp.toPx())); if (i == 2) drawCircle(POWDER, 5.dp.toPx(), c) }
                // Side by side, a name stands clear of the dance: before its start, and after its end. Without room there, or with her scarf in the way, it stands at the outer end of the row.
                val to = if (deep) null else { val u = turnedBy(P(0, 1), turn).onScreen(); val e = turnedBy(P(i - 1, 0), turn).takeIf { i != 1 }?.onScreen(); fun side(at: Frame, v: Offset): Offset { val scarf = (at.on(Figure16.HAND, 1.0) - at.o).onScreen(); return listOfNotNull(v, e, -v).firstOrNull { w -> w.x * scarf.x + w.y * scarf.y < 0.5f && fits(set, plot, at.o, NAMES[i], w) } ?: v }; val a = side(step(d, i, 0f), -u); val b = side(step(d, i, 1f), u); if (t <= 0f) a else if (t >= 1f) b else { val x = atan2(a.y, a.x); val y = x + (short((atan2(b.y, b.x) - x) * 180.0 / PI) * PI / 180).toFloat() * t; Offset(kotlin.math.cos(y), sin(y)) } }
                label(set, plot, f.o, NAMES[i], Hue.roof.ink, below = plot.under(f), paper = Color.White.copy(alpha = 0.85f), to = to) } } } }
private val POWDER = Color(0xFFFF7A00)
/** Dancer [i] at share [t] of the dance, looking along her own path. */
private fun step(d: Dance, i: Int, t: Float): Frame { val n = d.path.size - 1; val s = (t * n).coerceIn(0f, n - 0.001f); val k = s.toInt(); val p = d.path[k] + (d.path[k + 1] - d.path[k]) * (s - k).toDouble(); val a = d.path[maxOf(k - 2, 0)]; val b = d.path[minOf(k + 3, n)]
    val m = Move.spin(P.O, (b - a).dir - 90) then Move.slide(p); return (when (i) { 0 -> m; 1 -> m then d.moves[0]; else -> m then d.total }).frame() }
/** The path in words, for ears: where it heads at first, in the middle and at its end. */
internal fun tellPath(ps: List<P>): String { val q = Way.resample(ps, 4); val names = listOf("right", "up and right", "up", "up and left", "left", "down and left", "down", "down and right"); return q.zipWithNext { a, b -> names[((((b - a).dir + 22.5) % 360) / 45).toInt() % 8] }.fold(emptyList<String>()) { l, s -> if (l.lastOrNull() == s) l else l + s }.joinToString(", then ") }
private fun DrawScope.little(ps: List<P>) { val x = ps.minOf { it.x } to ps.maxOf { it.x }; val y = ps.minOf { it.y } to ps.maxOf { it.y }; val k = (size.width * 0.66f / maxOf(x.second - x.first, y.second - y.first)).toFloat(); val c = P((x.first + x.second) / 2, (y.first + y.second) / 2); val p = Powder(); ps.forEach { val v = it - c; p.add(center + Offset(v.x.toFloat() * k, -v.y.toFloat() * k)) }; p.draw(this, POWDER, 1f, 1f, 5.dp.toPx()); drawCircle(Hue.dark, 5.dp.toPx(), p.first!!); p.arrow(this, Hue.dark) }

/** A line of coloured powder: a soft band with grains beside it, built once and drawn many times. */
internal class Powder { private val path = Path(); private val cut = Path(); private val head = Path(); private var tip = -1; private val grains = ArrayList<Offset>(); private val pts = ArrayList<Offset>(); val last get() = pts.lastOrNull(); val first get() = pts.firstOrNull()
    fun clear() { path.reset(); grains.clear(); pts.clear() }
    fun add(o: Offset) { val l = last; if (l == null) path.moveTo(o.x, o.y) else { path.lineTo(o.x, o.y); val n = pts.size; val d = (o - l).let { it / it.getDistance().coerceAtLeast(0.1f) }; val s = Offset(-d.y, d.x); for (j in 0..1) { val h = sin(n * 12.9898f + j * 78.233f) * 43758.547f; val u = h - kotlin.math.floor(h); grains += o + s * ((u - 0.5f) * 30f) + d * (u * 9f) } }; pts += o }
    fun draw(d: DrawScope, c: Color, share: Float, alpha: Float, wide: Float = 0f) = with(d) { val w = if (wide > 0) wide else 9.dp.toPx(); if (pts.size < 2) return@with
        val p = if (share >= 1f) path else cut.apply { rewind(); val n = (share * pts.size).toInt().coerceAtLeast(1); moveTo(pts[0].x, pts[0].y); for (i in 1 until n) lineTo(pts[i].x, pts[i].y) }
        drawPath(p, c.copy(alpha = 0.28f * alpha), style = Stroke(w * 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)); drawPath(p, c.copy(alpha = alpha), style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round)); val g = (grains.size * share).toInt(); if (g > 0 && wide == 0f) drawPoints(grains.subList(0, g), androidx.compose.ui.graphics.PointMode.Points, c.copy(alpha = 0.75f * alpha), 2.4.dp.toPx(), StrokeCap.Round) }
    fun arrow(d: DrawScope, c: Color) = with(d) { if (pts.size < 6) return@with; val e = pts.last(); val b = pts[pts.size - 5]; val u = (e - b).let { it / it.getDistance().coerceAtLeast(0.1f) }; val n = Offset(-u.y, u.x); val r = 9.dp.toPx(); if (tip != pts.size) head.apply { tip = pts.size; rewind(); val t = e + u * (r * 0.8f); moveTo(t.x, t.y); lineTo(e.x - u.x * r * 0.5f + n.x * r * 0.9f, e.y - u.y * r * 0.5f + n.y * r * 0.9f); lineTo(e.x - u.x * r * 0.5f - n.x * r * 0.9f, e.y - u.y * r * 0.5f - n.y * r * 0.9f); close() }; drawPath(head, c) }
}
