package org.navgurukul.geometry.g06

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.key
import androidx.compose.runtime.derivedStateOf
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.corners
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.QuietButton
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

// One Flag from the Cloth: choose chalk lines, then cut. The scissors go where the chalk goes, and stop where it stops.

/** Room round the cloth for the letter beads, in cloth steps. */
private const val ROUND = 1.42
internal fun clothView(s: Size): View { val k = min(s.width, s.height) / (10 + 2 * ROUND).toFloat(); return View(Offset(s.width / 2 - 5 * k, s.height / 2 + 5 * k), k) }

/** The cloth and its chalk lie on one canvas, drawn only when a choice changes; the scissors run on another above it, so sixty frames a second draw one short path. */
@Composable internal fun ClothBoard(cloth: Cloth, picked: List<Int>, cut: Cut?, went: () -> Float, modifier: Modifier = Modifier, lit: Collection<Int> = emptyList(), onCloth: ((P) -> Unit)? = null, onLine: (Int) -> Unit) { var size by remember { mutableStateOf(IntSize(1, 1)) }; val weave = rememberWeave(Shop.madder); val set = rememberGeo(); val beads = remember(cloth) { cloth.beads ?: cloth.lines.map { Cloth.bead(it.b) } }; val end by remember(cut) { derivedStateOf { went() >= 1f } }; val won = cut is Cut.Won && end; val rise = slowly(if (won) 1f else 0f, 800)
    fun view() = clothView(Size(size.width.toFloat(), size.height.toFloat()))
    val says = "A cloth with ${cloth.lines.size} chalk lines, ${cloth.stars.size} stars and ${cloth.stains.size} stains. " + if (picked.isEmpty()) "No line chosen" else "Chosen: " + picked.joinToString(", ") { cloth.name(it) }
    Box(modifier.square(430.dp, 1.25f).onSizeChanged { size = it }) {
        Canvas(Modifier.fillMaxSize().testTag("cloth").semantics { contentDescription = says }.finger({ cut == null || !won }, onUp = { at, tapped -> if (tapped) { val v = view(); val p = v.back(at); val near = beads.indices.minBy { beads[it] far p }
            if (onCloth != null && beads[near].far(p) > 0.9) { if (p.x in 0.4..9.6 && p.y in 0.4..9.6) onCloth(p) } else if ((beads[near] far p) < 1.1) onLine(near) else cloth.lines.indices.minBy { cloth.lines[it].far(p) }.let { if (cloth.lines[it].far(p) < 0.75) onLine(it) } } })) {
            val v = clothView(this.size); val dp = density; wood(Rect(Offset.Zero, this.size)); val box = Rect(v.at(P(0, 10)), v.at(P(10, 0)))
            drawRect(Color.Black.copy(alpha = 0.22f), box.topLeft + Offset(2 * dp, 4 * dp), box.size); drawRect(weave, box.topLeft, box.size); drawRect(Shop.chalk.copy(alpha = 0.35f), box.topLeft + Offset(5 * dp, 5 * dp), Size(box.width - 10 * dp, box.height - 10 * dp), style = Stroke(1.4f * dp, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6 * dp, 5 * dp))))
            cloth.stains.forEach { stain(v.at(it), v.k * 0.42f, it) }
            cloth.lines.forEachIndexed { i, l -> chalk(v, l, i in picked, i in lit, beads[i]) }
            cloth.stars.forEach { star(v.at(it), 11.5f * dp) }
            beads.forEachIndexed { i, b -> bead(v.at(b), set, cloth.name(i), i in picked, if (cloth.sides == 4 && i in picked) "${picked.indexOf(i) + 1}" else "") } }
        if (cut != null) Canvas(Modifier.fillMaxSize()) { val v = clothView(this.size); val dp = density
            // The cut: a dark slit that grows, with the scissors at its end.
            if (cut.path.isNotEmpty()) { val q = walked(cut.path, went()).map { v.at(it) }; if (q.size > 1) { drawPath(pathOf(q), Shop.indigoDeep, style = Stroke(5 * dp, join = StrokeJoin.Miter)); drawPath(pathOf(q), Shop.wood, style = Stroke(2.2f * dp, join = StrokeJoin.Miter)); if (!won) scissors(q.last(), q[q.size - 2]) }
                if (end) when (cut) { is Cut.Torn -> ring(q.last()); is Cut.Crossed -> ring(v.at(cut.at)); is Cut.Stained -> ring(v.at(cloth.stains[cut.stain])); is Cut.LeftBehind -> ring(v.at(cloth.stars[cut.star])); is Cut.Bent -> { val l = cloth.lines[cut.line]; val mid = cut.path.minBy { it far l.at(0.5) }; ring(v.at(mid)) }; else -> {} }
                if (won) { // The flag comes up off the cloth, stars and all, and leaves its hole behind.
                    val f = pathOf(cut.path.dropLast(1).map { v.at(it) }, true); drawPath(f, Shop.woodDark); drawPath(f, Color.Black.copy(alpha = 0.22f)); val m = v.at(centroid(cut.path.dropLast(1)))
                    translate(0f, -16 * dp * rise) { rotate(-5f * rise, m) { translate(5 * dp * rise, 9 * dp * rise) { drawPath(f, Color.Black.copy(alpha = 0.25f * rise)) }; patch(f, weave, lift = 0.dp, wide = 3.dp); clipPath(f) { cloth.stars.forEach { star(v.at(it), 11.5f * dp) } } } } } }
            // The ring goes round the two beads, and their numbers stay on top of it.
            if (cut is Cut.NeverMeet) for (i in listOf(cut.a, cut.b)) { ring(v.at(beads[i]), 20 * dp); if (cloth.sides == 4) badge(v.at(beads[i]), set, "${picked.indexOf(i) + 1}") } }
        val v = view(); beads.forEachIndexed { i, b -> Ear("line ${cloth.name(i)}" + (if (i in picked) ", chosen" else "") + (if (cloth.lines[i].bow != 0.0) ", it bends" else if (cloth.lines[i].gap != null) ", with a gap" else ""), v.at(b)) { onLine(i) } } } }
/** The first part of a path, as far as the scissors have come. */
internal fun walked(path: List<P>, t: Float): List<P> { if (t >= 1f) return path; var left = path.zipWithNext { a, b -> a far b }.sum() * t; val out = arrayListOf(path[0]); for ((a, b) in path.zipWithNext()) { val l = a far b; if (left <= l) { if (l > 1e-9) out += a + (b - a) * (left / l); return out }; out += b; left -= l }; return out }

private fun DrawScope.ring(c: Offset, r: Float = 20 * density) { drawCircle(Shop.marigold, r, c, style = Stroke(4 * density)); drawCircle(Shop.ink, r + 2.6f * density, c, style = Stroke(1.4f * density)) }
private fun DrawScope.chalk(v: View, l: Chalk, on: Boolean, lit: Boolean, bead: P) { val bits = if (l.gap == null) listOf(l.part(0.0, 1.0)) else listOf(l.part(0.0, l.gap.start), l.part(l.gap.endInclusive, 1.0)); val dp = density
    if (on || lit) for (b in bits) drawPath(pathOf(b.map { v.at(it) }), Shop.marigold.copy(alpha = if (on) 0.95f else 0.6f), style = Stroke((if (on) 9f else 12f) * dp, cap = StrokeCap.Round, join = StrokeJoin.Round))
    for (b in bits) { val p = pathOf(b.map { v.at(it) }); drawPath(p, Shop.chalk, style = Stroke(3.4f * dp, cap = StrokeCap.Round, join = StrokeJoin.Round)); drawPath(p, Shop.madder.copy(alpha = 0.32f), style = Stroke(1.1f * dp, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.5f * dp, 6 * dp)))) }
    val end = if ((l.a far bead) < (l.b far bead)) l.a else l.b; drawLine(Shop.ink.copy(alpha = 0.35f), v.at(end), v.at(bead), 2 * dp) }
private fun DrawScope.bead(c: Offset, set: GeoSetter, name: String, on: Boolean, nth: String) { val r = 15.5f * density; drawCircle(Color.Black.copy(alpha = 0.25f), r, c + Offset(0f, 2.2f * density)); drawCircle(if (on) Shop.marigold else Shop.card, r, c); drawCircle(if (on) Shop.ink else Shop.muted, r, c, style = Stroke((if (on) 2.6f else 1.3f) * density)); val b = set.set(name, display(17.sp, Shop.ink)); b.draw(this, c - Offset(b.w / 2, b.h / 2))
    if (nth.isNotEmpty()) badge(c, set, nth) }
/** Which one in the walk it is, on the shoulder of its bead. */
private fun DrawScope.badge(c: Offset, set: GeoSetter, nth: String) { val o = c + Offset(12 * density, -12 * density); drawCircle(Shop.ink, 8.5f * density, o); val n = set.set(nth, display(12.sp, Shop.chalk)); n.draw(this, o - Offset(n.w / 2, n.h / 2)) }
internal fun DrawScope.star(c: Offset, r: Float) { val p = Path(); for (i in 0..9) { val a = -PI / 2 + i * PI / 5; val q = if (i % 2 == 0) r else r * 0.46f; val o = c + Offset((cos(a) * q).toFloat(), (sin(a) * q).toFloat()); if (i == 0) p.moveTo(o.x, o.y) else p.lineTo(o.x, o.y) }; p.close(); drawPath(p, Shop.brassDark, style = Stroke(r * 0.34f, join = StrokeJoin.Round)); drawPath(p, Brush.linearGradient(listOf(Color(0xFFFFE9A6), Shop.marigold), c - Offset(r, r), c + Offset(r, r))) }
private fun DrawScope.stain(c: Offset, r: Float, seed: P) { val p = Path(); val n = 40; for (i in 0..n) { val a = 2 * PI * i / n; val k = 1 + 0.16 * sin(3 * a + seed.x * 7) + 0.10 * sin(5 * a + seed.y * 11); val o = c + Offset((cos(a) * r * k).toFloat(), (sin(a) * r * k).toFloat()); if (i == 0) p.moveTo(o.x, o.y) else p.lineTo(o.x, o.y) }; p.close(); drawPath(p, Shop.indigoDeep); drawPath(p, Shop.chalk.copy(alpha = 0.55f), style = Stroke(1.4f * density)); drawCircle(Shop.indigoDeep, r * 0.22f, c + Offset(r * 1.35f, r * 0.5f)); drawCircle(Shop.indigoDeep, r * 0.14f, c + Offset(-r * 1.25f, -r * 0.75f)) }
private fun DrawScope.scissors(at: Offset, from: Offset) { val d = (at - from); val deg = kotlin.math.atan2(d.y, d.x) * 180 / PI.toFloat(); val dp = density
    rotate(deg, at) { for (s in listOf(-1f, 1f)) rotate(13f * s, at - Offset(20 * dp, 0f)) { drawPath(Path().apply { moveTo(at.x + 6 * dp, at.y); lineTo(at.x - 24 * dp, at.y - 4.5f * dp * s); lineTo(at.x - 24 * dp, at.y + 2 * dp * s); close() }, Color(0xFFDDE3EA)); drawPath(Path().apply { moveTo(at.x + 6 * dp, at.y); lineTo(at.x - 24 * dp, at.y - 4.5f * dp * s); lineTo(at.x - 24 * dp, at.y + 2 * dp * s); close() }, Shop.ink, style = Stroke(1.2f * dp, join = StrokeJoin.Round)); drawCircle(Shop.indigo, 8.5f * dp, at - Offset(36 * dp, -8 * dp * s), style = Stroke(4 * dp)) }
        drawCircle(Shop.brass, 2.6f * dp, at - Offset(20 * dp, 0f)) } }

/** What the tape has printed by the time the scissors stop. */
internal fun tapeOf(c: Cloth, pick: List<Int>, cut: Cut): Printed { val all = pick.flatMap { l -> listOf(Mark.NOTCH, if (c.lines[l].bow != 0.0) Mark.WAVE else Mark.BAR) }
    return when (cut) { is Cut.NeverMeet, is Cut.Crossed -> Printed(emptyList()); is Cut.Torn -> Printed(all.take(2 * pick.indexOf(cut.line) + 2) + Mark.END, stuck = true); else -> Printed(all, home = true) } }
/** What came of a cut, and why. [again]: shorter, because it also says that the lines can be changed. */
internal fun wordsOf(c: Cloth, cut: Cut, again: Boolean = false): String = if (again && cut !is Cut.Won && cut !is Cut.Crossed) when (cut) {
    is Cut.Torn -> "Line ${c.name(cut.line)} stops, so the cut is not 'closed'."
    is Cut.Bent -> "Line ${c.name(cut.line)} bends, so one side is not 'straight'."
    is Cut.NeverMeet -> "${c.name(cut.a)} and ${c.name(cut.b)} never meet here: no corner to turn at."
    else -> wordsOf(c, cut) } + " Change a line." else when (cut) {
    is Cut.Won -> "Cut! 'Closed', 'straight', '${c.sides} sides', and every star is on it."
    is Cut.Torn -> "The chalk on ${c.name(cut.line)} stops, so the scissors stop. That edge is not 'closed'."
    is Cut.Bent -> "Line ${c.name(cut.line)} bends. This piece has a side that is not 'straight'."
    is Cut.Stained -> "A stain came along with the stars."
    is Cut.LeftBehind -> "A star would stay behind on the cloth."
    is Cut.NeverMeet -> "${c.name(cut.a)} and ${c.name(cut.b)} never meet here, so there is no corner to turn at."
    is Cut.Crossed -> "The path crosses itself here. Tap the lines in the order you would walk." }

/** The cloth, the choosing, the cut. [onFirst] hears only the first cut; [onWon] the good one. */
@Composable private fun CutTable(stage: Stage, cloth: Cloth, first: String, onFirst: (List<Int>, Cut) -> Unit, button: String, onWon: (List<P>) -> Unit, retry: Boolean, string: (@Composable () -> Unit)? = null) { val picked = remember(cloth) { mutableStateListOf<Int>() }; var cut by remember(cloth) { mutableStateOf<Cut?>(null) }; var tries by remember(cloth) { mutableIntStateOf(0) }; val lit = remember(cloth) { mutableStateListOf<Int>() }
    val went = remember(cloth) { Animatable(0f) }; val still = LocalStill.current; val sound = LocalSounds.current; val buzz = rememberBuzz(); val c = cut
    LaunchedEffect(c) { if (c != null) { went.snapTo(0f); if (still || c.path.isEmpty()) went.snapTo(1f) else went.animateTo(1f, tween(1500, easing = LinearEasing)); if (c is Cut.Won) sound.good() else sound.thud(); buzz() } else went.snapTo(0f) }
    val end by remember(cloth) { derivedStateOf { went.value >= 1f } }; val over = c != null && end; val won = over && c is Cut.Won
    fun touch(i: Int) { if (c is Cut.Won || c != null && !over) return; if (c != null && !retry) return; if (c != null) cut = null; if (!picked.remove(i)) { if (picked.size == cloth.sides) picked.removeAt(picked.size - 1); picked += i }; buzz() }
    val left = cloth.sides - picked.size
    val say = when { over -> wordsOf(cloth, c!!, again = retry); c != null -> "Snip, snip…"; lit.any { it !in picked } && left > 0 -> if (lit.size == 1) "Line '${cloth.name(lit[0])}' is one side. Which others meet it?" else "${lit.joinToString(" and ") { "'${cloth.name(it)}'" }} are sides of it." + when (cloth.sides - lit.size) { 0 -> ""; 1 -> " Which other meets them?"; else -> " Which others meet them?" }; tries > 0 && left > 0 -> "Choose $left more. The scissors will follow the chalk."; picked.isEmpty() -> first; left > 0 -> "Now $left more ${if (left == 1) "side" else "sides"}."; else -> if (cloth.sides == 4) "Four lines, in walking order. Ready to cut?" else "Three lines. Ready to cut?" }
    // Two cuts that fail bring the offer of one side, and two more the next, so nobody is left with a cloth that will not open.
    Table(say, ground = Shop.cotton, pad = {
        if (won || over && !retry) MainButton(button, { onWon(if (c is Cut.Won) cloth.flag(picked.toList()) else cloth.flag()) })
        else Row(androidx.compose.ui.Modifier, Arrangement.spacedBy(10.dp), androidx.compose.ui.Alignment.CenterVertically) { if (tries >= 2 * (lit.size + 1) && lit.size < cloth.sides) QuietButton(if (lit.isEmpty()) "Show one side" else "Show another", { (cloth.answer.firstOrNull { it !in picked && it !in lit } ?: cloth.answer.firstOrNull { it !in lit })?.let { lit += it } }); MainButton("Cut", { val pick = picked.toList(); val x = cloth.cut(pick); if (tries == 0) onFirst(pick, x); tries++; cut = x }, enabled = left == 0 && c == null) } }) {
        val tape = @Composable { if (c != null || LocalRoomy.current > 0.95f) Tape(if (over) tapeOf(cloth, picked.toList(), c!!) else Printed(emptyList()), most = 4) }; val tight = string != null && LocalRoomy.current < 0.9f // on a short phone the tape takes the string's place
        if (tight && c != null) Box(Modifier.fillMaxWidth().height(62.dp), androidx.compose.ui.Alignment.Center) { tape() } else string?.invoke()
        ClothBoard(cloth, picked, c, { went.value }, lit = if (won) emptyList() else lit, onLine = ::touch)
        if (!tight) tape() } }

@Composable internal fun CutOnce(stage: Stage, p: ThreeLines, button: String, after: () -> Unit) = CutTable(stage, p.cloth, "Tap '${if (p.cloth.sides == 4) "four" else "three"} lines' that cut out one flag: all the stars, no stain.", { pick, _ -> stage.answered(p, p.cloth.write(pick), guess = 1.0 / p.cloth.choices.size, look = Look.of(p.cloth.flag()), stage = 2) }, button, { after() }, retry = false)

/** The flags won so far, hanging as they were cut. */
@Composable internal fun Bunting(flags: List<List<P>>, modifier: Modifier = Modifier, slots: Int = 3, tall: Int = 74, most: Float = 1.15f, colors: List<Color> = DYES) { val brushes = colors.map { rememberWeave(it) }
    Canvas(modifier.fillMaxWidth().tall(tall, most).semantics { contentDescription = if (flags.isEmpty()) "An empty string for flags" else "${flags.size} ${if (flags.size == 1) "flag" else "flags"} on the string" }) { val n = maxOf(slots, flags.size); val w = size.width / n
        fun rope(x: Float): Float { val u = x / size.width; return 5.dp.toPx() + 4 * 10.dp.toPx() * u * (1 - u) }
        val p = Path().apply { moveTo(0f, rope(0f)); for (i in 1..40) lineTo(size.width * i / 40, rope(size.width * i / 40)) }; drawPath(p, Shop.brassDark, style = Stroke(2.6.dp.toPx())); drawPath(p, Color(0xFFF3E6C4), style = Stroke(1.2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))))
        for (i in 0 until n) { val x = w * (i + 0.5f); val y = rope(x); val f = flags.getOrNull(i); if (f == null) { drawCircle(Shop.muted.copy(alpha = 0.4f), 3.dp.toPx(), Offset(x, y)); continue }
            val e = Edge(f); val m = e.middle; val hi = f.maxOf { it.y }; val k = min((w - 12.dp.toPx()) / (f.maxOf { it.x } - f.minOf { it.x }).toFloat(), (size.height - y - 6.dp.toPx()) / (hi - f.minOf { it.y }).toFloat()); val top = f.maxBy { it.y }; val v = View(Offset(x - (m.x * k).toFloat(), y + 4.dp.toPx() + (hi * k).toFloat()), k)
            drawLine(Shop.brassDark, Offset(v.at(top).x, rope(v.at(top).x.coerceIn(0f, size.width))), v.at(top), 1.6.dp.toPx()); patch(pathOf(f.map { v.at(it) }, true), brushes[i % brushes.size], lift = 2.dp, wide = 2.5.dp) } } }

private val DYES = listOf(Shop.madder, Shop.marigold, Shop.teal, Shop.indigo)
/** Each flag with the tape that was laid round its own edge. */
@Composable internal fun Measured(flags: List<List<P>>) { flags.forEachIndexed { i, f -> val e = remember(f) { Edge(f) }; val weave = rememberWeave(DYES[i % DYES.size])
    Row(Modifier.fillMaxWidth().tall(if (flags.size > 3) 72 else 92, 1.4f), Arrangement.spacedBy(12.dp), androidx.compose.ui.Alignment.CenterVertically) {
        Canvas(Modifier.weight(0.32f).fillMaxHeight().semantics { contentDescription = "Flag ${i + 1}" }) { val m = f.minOf { it.x } to f.maxOf { it.x }; val n = f.minOf { it.y } to f.maxOf { it.y }; val k = min((size.width - 8.dp.toPx()) / (m.second - m.first).toFloat(), (size.height - 8.dp.toPx()) / (n.second - n.first).toFloat()); val v = View(Offset(center.x - ((m.first + m.second) / 2 * k).toFloat(), center.y + ((n.first + n.second) / 2 * k).toFloat()), k); patch(e.path(v), weave, lift = 2.dp, wide = 2.5.dp) }
        Tape(remember(e) { e.tape() }, Modifier.weight(0.68f)) } } }

/** Three flags fill a string. Then there is a rest, with the way out in sight, before the next string: as often as someone likes. */
@Composable internal fun Game(stage: Stage) { val flags = remember { mutableStateListOf<List<P>>() }; var hung by remember { mutableIntStateOf(0) }; var round by remember { mutableIntStateOf(0) }; var own by remember { mutableStateOf(false) }; var puzzles by remember { mutableIntStateOf(0) }; val string = flags.takeLast(hung)
    val cloth = remember(round) { Tailor.cloth(levelFor(stage.level(), round, stage.novice), stage.rng, stage.pose()) }; val p = remember(cloth) { ThreeLines(cloth) }
    fun leave() = stage.done(Keepsake("Three lines cut a flag only if they 'meet', run 'straight' and never 'stop' on the way.", "closed + straight + 3 sides", flags.minByOrNull { corners(it).min() }?.let { f -> "Your thinnest flag had corners of " + degrees(f) + "." } ?: ""))
    fun next() { hung = 0; round++ }
    LaunchedEffect(cloth) { stage.asked() }
    if (own) { val goal = remember(puzzles) { Tailor.goal(stage.rng, stage.pose()) }; key(puzzles) { OwnStars(goal, { puzzles++ }, { own = false; next() }) { leave() } }; return }
    if (hung == 3) { val all3 = string.all { it.size == 3 }
        Table(if (all3) "Three flags, three tapes: all the 'same'." else "Three flags. Every edge is 'closed', and every side is 'straight'.", pad = { MainButton("Another cloth", { next() }); Row(androidx.compose.ui.Modifier, Arrangement.spacedBy(10.dp)) { QuietButton("Lay my own stars", { own = true }); QuietButton("Stop here", { leave() }) } }) {
            Measured(string); if (all3) WordsOf(Edge(string.last()).tape(), "triangle") }; return }
    CutTable(stage, cloth, if (cloth.sides == 4) "A 'four-sided' flag. Tap its lines in the order you would walk them." else if (round == 0) "Cut one flag: tap 'three lines'. Keep every star, and no stain." else "A new cloth. Which 'three lines' this time?",
        { pick, _ -> stage.answered(p, cloth.write(pick), guess = 1.0 / cloth.choices.size, look = Look.of(cloth.flag()), stage = 2) }, "Hang it up", { flags += it; hung++; if (hung < 3) round++ }, retry = true) { Bunting(string, tall = 62) } }
internal fun levelFor(want: Double, round: Int, novice: Double): Int { val base = when { want < 0.25 -> 1; want < 0.4 -> 2; want < 0.65 -> 3; want < 0.8 -> 4; else -> 5 }; return if (round == 0 && novice > 0.5) (base - 1).coerceAtLeast(1) else base }

/** Level six: the learner sets the puzzle. One flag is theirs, and they lay stars until no other flag holds them all. */
@Composable internal fun OwnStars(goal: Goal, onMore: () -> Unit, onBack: () -> Unit, onEnd: () -> Unit) { val base = goal.cloth; val stars = remember { mutableStateListOf<P>() }; val laid = stars.toList(); val fits = remember(laid) { base.fits(laid) }; val shown = remember(laid) { Cloth(base.lines, laid, emptyList()) }; val sound = LocalSounds.current; val lost = goal.flag !in fits; val n = fits.size; val won = n == 1 && !lost; val name = base.write(goal.flag)
    LaunchedEffect(won, lost) { if (won) sound.good() else if (lost) sound.thud() }
    var tight by remember(laid) { mutableStateOf(false) }
    Table(when { tight -> "A star needs room there: off the lines, and off the other stars."; lost -> "That star is off your flag, so '$name' would lose it. Take it back."; stars.isEmpty() -> "Now you set it: only '$name' may win. Lay stars that 'no other' flag can hold."; won && stars.size > goal.few -> "Only '$name' holds them all. Could 'fewer' stars do it?"; won -> "Only '$name' holds them all: your puzzle has 'one' answer."; stars.size == 6 -> "'$n' flags still hold all six. Take one back, and lay it nearer a corner."; else -> "'$n' flags still hold every star. Lay one where the others miss it." },
        pad = { MainButton("Set another", onMore, enabled = won); Row(androidx.compose.ui.Modifier, Arrangement.spacedBy(10.dp)) { if (stars.isNotEmpty() && (!won || stars.size > goal.few)) QuietButton("Take one back", { stars.removeAt(stars.size - 1) }) else QuietButton("Cut flags", onBack); QuietButton("Stop here", onEnd) } }) {
        ClothBoard(shown, goal.flag, null, { 0f }, onCloth = { p -> if (!lost && stars.size < 6) { if (base.takes(p, stars)) { stars += p; sound.pop() } else tight = true } }) {} } }
