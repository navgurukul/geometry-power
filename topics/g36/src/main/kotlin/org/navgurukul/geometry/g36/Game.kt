package org.navgurukul.geometry.g36

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.EllaMood
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.arrows
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.shape
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.geo.ticks
import org.navgurukul.geometry.kit.sans

// The game. People on a rooftop tell tales about triangles; one is honest. A tale falls silent when a drawing has its 'if' and not its 'then'.
// All drawings are made first and shown together, so a drawing has to be planned to silence several tales at once.

private val SKY = listOf(Color(0xFF2E1642), Color(0xFF6B2C5E), Color(0xFFC95A63))
private val DUSK = Brush.verticalGradient(SKY)
private val SHAWLS = listOf(Color(0xFFE8574A), Color(0xFF3FA7A0), Color(0xFFF0B13C), Color(0xFF7E8CF0), Color(0xFFE585B5), Color(0xFF8CC152))
private val YARN = Color(0xFFFFD071); private val CLOTH = Color(0xFF331A47)
private val STARS = List(46) { i -> Offset((i * 73 % 100) / 100f, (i * 41 % 60) / 100f) }
internal fun DrawScope.rooftop() { for ((i, s) in STARS.withIndex()) drawCircle(Color.White.copy(alpha = 0.25f + 0.1f * (i % 5)), (0.8f + 0.35f * (i % 3)).dp.toPx(), Offset(s.x * size.width, s.y * size.height)); val h = size.height
    for (i in 0..8) { val x = size.width * i / 8f - 10.dp.toPx(); val t = h - (26 + 17 * ((i * 5) % 4)).dp.toPx(); drawRect(Color(0xFF45173F), Offset(x, t), Size(size.width / 7f, h - t)); if (i % 2 == 0) drawRect(Color(0x99FFD071), Offset(x + 12.dp.toPx(), t + 8.dp.toPx()), Size(5.dp.toPx(), 7.dp.toPx())) } }

// ---- Small pictures of what a tale is about

private val TRI = listOf(P(-1.0, -0.8), P(1.0, -0.8))
/** A picture of one mark, about [r] pixels from its middle to its edge. A slash through it means 'not'. */
internal fun DrawScope.glyph(m: Mark, at: Offset, r: Float, ink: Color, tint: Color) { val plot = Plot(Rect(at - Offset(r, r), Size(2 * r, 2 * r)), Span(P(-1.1, -1.0), P(1.1, 1.2))); val thin = 2.2.dp; val low = TRI
    fun three(top: P, no: Boolean = false, more: (List<P>) -> Unit = {}) { val ps = low + top; shape(plot, ps, ink, null, thin); more(ps); if (no) slash(at, r) }
    fun tick(ps: List<P>, i: Int, n: Int = 1) { val a = plot.at(ps[i]); val b = plot.at(ps[(i + 1) % ps.size]); val d = (b - a) / (b - a).getDistance(); val u = Offset(d.y, -d.x); for (k in 0 until n) { val c = (a + b) / 2f + d * ((k - (n - 1) / 2f) * 4.dp.toPx()); drawLine(tint, c - u * 4.5.dp.toPx(), c + u * 4.5.dp.toPx(), 2.4.dp.toPx(), StrokeCap.Round) } }
    fun four(ps: List<P>, more: (List<P>) -> Unit) { shape(plot, ps, ink, null, thin); more(ps) }
    fun dots(ps: List<P>, vararg which: Int) { for (i in which) { val c = (ps[0] + ps[1] + ps[2]) / 3.0; drawCircle(tint, 3.2.dp.toPx(), plot.at(ps[i] + (c - ps[i]) * 0.36)) } }
    when (m) { Prop.TWO -> three(P(0.0, 1.1)) { tick(it, 1); tick(it, 2) }; Prop.THREE -> three(P(0.0, 0.93)) { tick(it, 0); tick(it, 1); tick(it, 2) }; Prop.DIFF -> three(P(0.55, 0.75)) { tick(it, 0, 1); tick(it, 1, 2); tick(it, 2, 3) }
        Prop.SQUARE, Prop.NO_SQUARE -> three(P(-1.0, 0.95), m == Prop.NO_SQUARE) { corner(plot, it[1], it[0], it[2], tint, size = 9.dp) }; Prop.WIDE, Prop.NO_WIDE -> three(P(-0.45, -0.12), m == Prop.NO_WIDE) { corner(plot, it[0], it[2], it[1], tint, size = 8.dp) }
        Prop.LANKY, Prop.NOT_LANKY -> { shape(plot, listOf(P(-1.0, -0.7), P(-0.62, -0.95), P(0.95, 1.0)), ink, tint.copy(alpha = 0.45f), thin); if (m == Prop.NOT_LANKY) slash(at, r) }; Prop.SHARP -> three(P(-0.15, 0.95)) { dots(it, 0, 1, 2) }; Prop.REST_SHARP -> three(P(-0.15, 0.95)) { dots(it, 0, 1) }
        Prop.NO_TWO_SQUARE -> { side(plot, P(-0.7, -0.7), P(0.7, -0.7), ink, thin); side(plot, P(-0.7, -0.7), P(-0.7, 1.0), ink, thin); side(plot, P(0.7, -0.7), P(0.7, 1.0), ink, thin); corner(plot, P(0.7, -0.7), P(-0.7, -0.7), P(-0.7, 1.0), tint, size = 8.dp); corner(plot, P(-0.7, -0.7), P(0.7, -0.7), P(0.7, 1.0), tint, size = 8.dp); slash(at, r) }
        Four.SIDES -> four(listOf(P(0.0, -0.95), P(1.05, 0.05), P(0.0, 1.05), P(-1.05, 0.05))) { for (i in 0..3) tick(it, i) }; Four.CORNERS -> four(listOf(P(-1.0, -0.65), P(1.0, -0.65), P(1.0, 0.75), P(-1.0, 0.75))) { for (i in 0..3) corner(plot, it[(i + 1) % 4], it[i], it[(i + 3) % 4], tint, size = 7.dp) }
        Four.PAIRS -> four(listOf(P(-1.1, -0.65), P(0.6, -0.65), P(1.1, 0.75), P(-0.6, 0.75))) { arrows(plot, it[0], it[1], 1, tint); arrows(plot, it[3], it[2], 1, tint); arrows(plot, it[0], it[3], 2, tint); arrows(plot, it[1], it[2], 2, tint) }; Four.PAIR -> four(listOf(P(-1.1, -0.65), P(1.1, -0.65), P(0.35, 0.75), P(-0.75, 0.75))) { arrows(plot, it[0], it[1], 1, tint); arrows(plot, it[3], it[2], 1, tint) }
        Four.ACROSS -> four(listOf(P(-1.0, -0.65), P(1.0, -0.65), P(0.6, 0.8), P(-0.6, 0.8))) { side(plot, it[0], it[2], tint, 2.dp); side(plot, it[1], it[3], tint, 2.dp) }; Four.ONE_SQUARE -> four(listOf(P(-1.0, -0.8), P(1.0, -0.8), P(0.5, 0.45), P(-1.0, 1.0))) { corner(plot, it[1], it[0], it[3], tint, size = 9.dp) }
        else -> three(P(0.1, 0.9)) } }
private fun DrawScope.slash(at: Offset, r: Float) { drawLine(Color(0xFF331A47), at + Offset(-r, r * 0.85f), at + Offset(r, -r * 0.85f), 6.dp.toPx(), StrokeCap.Round); drawLine(Color(0xFFFF7A7A), at + Offset(-r, r * 0.85f), at + Offset(r, -r * 0.85f), 3.dp.toPx(), StrokeCap.Round) }

/** Somebody on the roof, telling ([hush] 0) or silenced ([hush] 1). */
private fun DrawScope.teller(at: Offset, who: Int, hush: Float) { val u = density; val shawl = androidx.compose.ui.graphics.lerp(SHAWLS[who % 6], Color(0xFF6A5570), hush * 0.8f); val skin = listOf(Color(0xFF9B6A45), Color(0xFFB98058), Color(0xFF7D5136))[who % 3]; body.rewind(); body.moveTo(at.x - 14 * u, at.y + 21 * u); body.cubicTo(at.x - 14 * u, at.y + 3 * u, at.x + 14 * u, at.y + 3 * u, at.x + 14 * u, at.y + 21 * u); body.close(); drawPath(body, shawl)
    drawCircle(shawl, 11 * u, at - Offset(0f, 4 * u)); drawCircle(skin, 8.2f * u, at - Offset(0f, 3 * u)); for (s in listOf(-1, 1)) drawCircle(Color(0xFF20121F), 1.2f * u, at + Offset(s * 3 * u, -4 * u)); if (hush < 0.5f) drawOval(Color(0xFF7A1F2B), at + Offset(-2.6f * u, 0f), Size(5.2f * u, 3.6f * u)) else drawLine(Color(0xFF5A2A2A), at + Offset(-2.6f * u, 1.6f * u), at + Offset(2.6f * u, 1.6f * u), 1.5f * u, StrokeCap.Round) }
private val body = Path()

/** One tale as a strip of pictures. [hush] from 0 to 1 puts it out. [guess]: named by the learner as the honest one. */
@Composable private fun Strip(t: Tale, who: Int, hush: Float, open: Boolean, guess: Boolean, honest: Boolean, modifier: Modifier, onTap: () -> Unit) = Press(onTap, modifier.height(52.dp).semantics { contentDescription = "Tale ${who + 1}: ${t.say()}" + (if (hush > 0.5f) " Silenced." else "") + if (honest) " Honest." else "" }, color = if (honest) Color(0xFF7A5A1E) else if (open) Color(0xFF7A3B78) else Color(0xFF4A2358).copy(alpha = 1f - 0.45f * hush), shape = RoundedCornerShape(12.dp), border = if (open || guess || honest) YARN else Color(0xFF8A5A90), borderWidth = if (open || guess || honest) 2.5.dp else 1.dp) {
    Canvas(Modifier.fillMaxSize()) { teller(Offset(20.dp.toPx(), 25.dp.toPx()), who, hush); val ink = Color(0xFFFFF0E2).copy(alpha = 1f - 0.6f * hush); val tint = YARN.copy(alpha = 1f - 0.6f * hush); val y = size.height / 2; val r = 17.dp.toPx(); val left = 58.dp.toPx(); val right = size.width - 26.dp.toPx(); val m = (left + right) / 2
        if (t.p != null) glyph(t.p, Offset(left, y), r, ink, tint) else for (i in 0..2) shape(Plot(Rect(Offset(left - 15.dp.toPx() + i * 10.dp.toPx(), y - (8 - i * 2).dp.toPx()), Size(11.dp.toPx(), 14.dp.toPx())), Span(P(0, 0), P(1, 1))), listOf(P(0.0, 0.0), P(1.0, 0.1 * i), P(0.2 + 0.3 * i, 1.0)), ink, null, 1.8.dp)
        drawLine(tint, Offset(m - 8.dp.toPx(), y), Offset(m + 7.dp.toPx(), y), 2.5.dp.toPx(), StrokeCap.Round); for (s in listOf(-1, 1)) drawLine(tint, Offset(m + 8.dp.toPx(), y), Offset(m + 3.dp.toPx(), y + s * 5.dp.toPx()), 2.5.dp.toPx(), StrokeCap.Round)
        glyph(t.q, Offset(right, y), r, ink, tint); if (hush > 0f) { val x = 42.dp.toPx(); drawLine(Color(0xFFFF9A8A), Offset(x, y), Offset(x + (size.width - x - 8.dp.toPx()) * hush, y), 3.dp.toPx(), StrokeCap.Round) } } }

/** A small copy of a drawing, kept for the showing. */
@Composable private fun Slot(ps: List<P>, corners: Int, n: Int, on: Boolean, enabled: Boolean, onTap: () -> Unit) = Press(onTap, Modifier.size(52.dp).semantics { contentDescription = "Drawing $n" + if (proper(ps, corners)) ", made" else ", empty" }, color = if (on) Color(0xFF7A3B78) else CLOTH, shape = RoundedCornerShape(9.dp), border = if (on) YARN else Color(0xFF9C6A97), borderWidth = if (on) 2.5.dp else 1.dp, enabled = enabled) {
    Canvas(Modifier.fillMaxSize()) { if (proper(ps, corners)) shape(Plot.fit(ps, size, 10.dp.toPx()), ps, YARN, YARN.copy(alpha = 0.25f), 2.4.dp) else for (i in 0..2) drawCircle(Color(0xFF9C6A97), 2.dp.toPx(), center + Offset((i - 1) * 9.dp.toPx(), 0f)) } }

@Composable internal fun TaleNight(stage: Stage) { var level by remember { mutableIntStateOf(Nights.levelFor(stage.level())) }; var night by remember { mutableIntStateOf(0) }; val again = { l: Int -> level = l; night++; Unit }
    key(night) { if (level >= 6) TellOne(stage) { again(it) } else OneNight(stage, level) { again(it) } } }

private val NUMBER = listOf("no", "one", "two", "three")
@Composable private fun OneNight(stage: Stage, level: Int, again: (Int) -> Unit) { val n = remember { Nights.make(level, stage.rng) }; var step by remember { mutableIntStateOf(if (level == 4) 0 else 1) } // name the honest one, draw, show, told
    var draws by remember { mutableStateOf(List(n.draws) { emptyList<P>() }) }; var at by remember { mutableIntStateOf(0) }; var open by remember { mutableIntStateOf(-1) }; var guess by remember { mutableIntStateOf(-1) }; var shows by remember { mutableIntStateOf(0) }; var before by remember { mutableStateOf(setOf<Int>()) }; var helped by remember { mutableStateOf(false) }; val sound = LocalSounds.current
    val run by rememberRun(if (step == 2) shows else null, stage.still, 1300 * n.draws); val fell = remember(draws, step) { if (step < 2) before else n.fallen(draws) }; val won = fell.size == n.tales.size - 1; val shape = if (n.corners == 3) "triangle" else "shape"
    LaunchedEffect(run >= 1f, step) { if (step == 2 && run >= 1f) { if (shows == 1) { val tale = n.tales.filterIndexed { i, _ -> i != n.honest }; val first = tale.map { it.p to it.q }.firstNotNullOfOrNull { (p, q) -> if (q is Prop) Claim(p as Prop?, q) else null } ?: Claim.K; val q = Make.draw(first)
        stage.answered(Q(q.family, (0.3 + 0.12 * level).coerceAtMost(0.9), q.task, "breaks", mapOf(Bug.IF_GONE to FORGOT_IF, Bug.FIT to DREW_FITS), 2, 0.02), if (won) "breaks" else n.reads(draws), won, stage = 2) }; before = fell; step = 3; if (won) sound.good() else sound.thud() } }
    fun hush(i: Int): Float { if (i !in fell) return 0f; if (step >= 3 || i in before && step < 2) return 1f; if (step < 2) return 0f; val k = draws.indexOfFirst { n.tales[i].of(it) == Case.BREAKS }; return part(run * n.draws, k + 0.45f, k + 0.95f) }
    val now = if (step == 2) (run * n.draws).toInt().coerceAtMost(n.draws - 1) else at; val ready = draws.all { proper(it, n.corners) }; val lanky = open >= 0 && n.tales[open].let { t -> listOf(t.p, t.q).any { it is Prop && it.aboutLanky } }
    val tale = n.tales.getOrNull(open)
    Place(Rooms.roof, when { step == 2 -> "Drawing ${now + 1} is held up …"; step == 3 && won && open < 0 -> "All silent but one: no drawing can break it, so it is 'honest'."; tale != null -> "“${tale.say()}”"; step == 0 -> "One of these ${n.tales.size} tales is 'honest': which one will still stand?"; step == 3 -> if (n.tales.size - 1 - fell.size == 1) "One false tale still stands: tap it to see why." else "${n.tales.size - 1 - fell.size} false tales still stand: tap one to see why."; else -> "'Break' every tale but the 'honest' one, with ${NUMBER[n.draws]} drawing${if (n.draws == 1) "" else "s"}." },
        when { step == 2 -> ""; step == 3 && tale != null -> if (open in fell) (if (tale.p == null) "Silenced: one drawing does not fit it." else "Silenced: a drawing has its 'if' and not its 'then'.") else if (open == n.honest) (if (won) (tale.q as? Prop)?.let { why(Claim(tale.p as Prop?, it)) } ?: "The honest one: no drawing can break it." else "This is the honest one, so look at the others.") else if (tale.p == null) "Every drawing fits it, so it still stands." else if (draws.all { tale.of(it) == Case.OUT }) "The 'if' is dark each time, and then nothing is broken." else "Where both are lit it 'fits', and a fit breaks nothing."; step == 3 && !won -> ""; step == 3 -> if (helped) "Now try a night of your own." else if (guess >= 0) (if (guess == n.honest) "You named it at the start." else "You had named another one.") else "Tap it to see why."; step == 1 && amiss(draws[at], n.corners) != null && draws[at].size == n.corners -> amiss(draws[at], n.corners)!!; lanky -> LANKY_IS; step == 0 -> "Tap a tale to hear it."; tale != null -> ""; else -> "Tap a tale to hear it, or ${if (n.corners == 3) "three" else "four"} dots to draw." }, high = 74, back = { drawRect(DUSK); rooftop() },
        pad = { if (step == 0) Go(if (open < 0) "Choose a tale" else "This one will stand", open >= 0) { guess = open; open = -1; step = 1 } else if (step == 3 && won) Reach { Pick("That is enough") { stage.done(Keepsake("One breaker silences a tale. The honest one falls to none.", "A → B breaks at: A, not B", "Honest: “${n.tales[n.honest].say()}”")) }; Go(if (helped) "Another night" else "A harder night") { again(if (helped) level else level + 1) } }
            else Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) { if (step == 3 && shows >= 2) Pick("Show me a way") { helped = true; open = -1; at = 0; draws = n.winning(); before = emptySet(); step = 2; shows++ }; Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { for (i in draws.indices) Slot(draws[i], n.corners, i + 1, i == now, step != 2) { at = i; if (step == 3) step = 1; open = -1 }; Go(if (step == 3) "Change one" else if (n.draws == 1) "Show it" else "Show them", step == 1 && ready || step == 3) { if (step == 3) { step = 1; open = -1 } else { step = 2; shows++; open = -1 } } } } }) {
        Column(Modifier.fillMaxSize().padding(horizontal = 10.dp), Arrangement.spacedBy(8.dp)) { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { for (two in n.tales.indices.chunked(2)) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { for (i in two) Strip(n.tales[i], i, hush(i), open == i, guess == i, step == 3 && won && i == n.honest, Modifier.weight(1f)) { open = if (open == i) -1 else i }; if (two.size == 1) Box(Modifier.weight(1f)) } }
            if (step == 3 && tale != null && open !in fell) Evidence(tale, draws, Modifier.weight(1f).fillMaxWidth()) else DotCloth(draws[now], n.corners, Modifier.weight(1f).fillMaxWidth(), step to now, step == 1, ink = Color(0xFFFFF0E2), thread = YARN, paper = CLOTH, lift = true, ground = { cloth(step == 2) }) { ps -> draws = draws.mapIndexed { i, d -> if (i == at) ps else d } } } } }
private fun DrawScope.cloth(shown: Boolean) { val r = CornerRadius(10.dp.toPx()); drawRoundRect(if (shown) Color(0xFF5A2E70) else CLOTH, Offset.Zero, size, r); drawRoundRect(if (shown) YARN else Color(0xFF7A4A80), Offset.Zero, size, r, androidx.compose.ui.graphics.drawscope.Stroke((if (shown) 3.dp else 1.dp).toPx())) }

/** Why a tale still stands: each drawing, and beside it the tale's lamps. */
@Composable private fun Evidence(t: Tale, draws: List<List<P>>, modifier: Modifier) = Column(modifier, Arrangement.spacedBy(8.dp)) { for ((i, ps) in draws.withIndex()) { val c = t.of(ps); val then = t.q.on(ps); val lamps = if (t.p == null) listOf("fits" to then) else listOf("if" to (c != Case.OUT), "then" to then)
    Row(Modifier.weight(1f).fillMaxWidth().background(CLOTH, RoundedCornerShape(10.dp)).semantics(mergeDescendants = true) { contentDescription = "Drawing ${i + 1}: " + lamps.joinToString(", ") { (w, on) -> "$w ${if (on) "lit" else "dark"}" } }, verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.weight(1f).fillMaxSize()) { val p = Plot.fit(ps, size, 13.dp.toPx()); if (ps.size == 3) sorted(p, ps, YARN, YARN.copy(alpha = 0.2f), 2.6.dp, tick = Color(0xFF8FD3FF)) else shape(p, ps, YARN, YARN.copy(alpha = 0.2f), 2.6.dp) }
        for ((w, on) in lamps) Column(Modifier.width(62.dp), Arrangement.spacedBy(2.dp), Alignment.CenterHorizontally) { Canvas(Modifier.size(46.dp, 48.dp)) { bulb(center + Offset(0f, -2.dp.toPx()), if (on) 1f else 0f, 0.85f) }; T(w, sans(15.sp, if (on) YARN else Color(0xFFC9B4CC), FontWeight.Bold)) }
        Spacer(Modifier.width(8.dp)) } } }

/** Every way a learner may begin a tale of their own, and go on with it. */
internal object Telling { val ifs = listOf(null, Prop.TWO, Prop.DIFF, Prop.SQUARE, Prop.WIDE, Prop.LANKY); fun thens(p: Prop?) = listOf(Prop.TWO, Prop.DIFF, Prop.NO_WIDE, Prop.NO_SQUARE, Prop.NOT_LANKY, Prop.REST_SHARP).filter { it != p && !(p == Prop.LANKY && it == Prop.NOT_LANKY) } }
/** Level six: the learner tells, and Ella has three drawings to break it. If she fails: is it true, or was she unlucky? */
@Composable private fun TellOne(stage: Stage, again: (Int) -> Unit) { var p by remember { mutableStateOf<Prop?>(null) }; var q by remember { mutableStateOf<Prop?>(null) }; var step by remember { mutableIntStateOf(0) }; val sound = LocalSounds.current // if, then, Ella draws, she failed, prove she was unlucky, told
    val hers = remember { List(3) { ON_DOTS.getValue(ON_DOTS.keys.sortedBy { it.words }.random(stage.rng)).random(stage.rng) } }; val claim = q?.let { Claim(p, it) }; val run by rememberRun(if (step == 2) "x" else null, stage.still, 3300); var mine by remember { mutableStateOf(listOf<P>()) }; var said by remember { mutableStateOf<Boolean?>(null) }; var found by remember { mutableStateOf(false) }; var miss by remember { mutableStateOf<Case?>(null) }; val hit = claim?.let { c -> hers.indexOfFirst { c.of(it) == Case.BREAKS } } ?: -1; val k = (run * 3).toInt().coerceAtMost(2); val truth = claim?.verdict()
    LaunchedEffect(run >= 1f, step) { if (step == 2 && run >= 1f) { step = if (hit >= 0) 5 else 3; if (hit >= 0) sound.thud() else sound.good() } }
    // "Unlucky" is one of two, so on its own it counts for little; with a breaker drawn it is no guess at all.
    fun close(quit: Boolean = false) { val pr = Make.judge(claim!!); val ok = said == (truth == Verdict.ALWAYS); found = ok && said == false && !quit; stage.answered(pr, if (ok) pr.answer else if (said == true) "always" else "sometimes", ok, hints = if (quit) 1 else 0, guess = if (found) 0.02 else 0.5, stage = 3); if (ok) sound.good() else sound.thud(); step = 5 }
    Place(Rooms.roof, when (step) { 0 -> "Tonight 'you' tell a tale, and Ella tries to break it: who is it about?"; 1 -> "Say something about them that Ella 'cannot' break."; 2 -> "Ella holds up drawing ${k + 1} …"; 3 -> "Three drawings, and it still stands: is it 'true', or was she 'unlucky'?"; 4 -> when (miss) { null -> "Then show the breaker that Ella missed."; Case.FITS -> "That one 'fits' your tale, so it breaks nothing."; else -> "That one does not have the 'if', so it breaks nothing." }
            else -> if (hit >= 0) "Her drawing ${hit + 1} breaks it, and 'one' is enough." else if (truth == Verdict.ALWAYS) (if (said == true) "Yes, it is true: it is 'always' so." else "She was not unlucky: it is 'always' so.") else if (found) "There it is: her three fits proved 'nothing'." else "It is not true: here is a breaker she did not find." },
        if (step == 5 && truth == Verdict.ALWAYS) why(claim!!)!! else if (step == 4 && mine.size == 3 && amiss(mine, 3) != null) amiss(mine, 3)!! else if (step >= 2 && claim != null) "“${claim.say()}”" else if (step == 1 && p?.aboutLanky == true || q?.aboutLanky == true) LANKY_IS else "", high = 74, back = { drawRect(DUSK); rooftop() },
        pad = { when (step) { 1 -> Go("Tell it", q != null) { step = 2 }; 3 -> Reach { Pick("It is true") { said = true; close() }; Pick("She was unlucky") { said = false; if (truth == Verdict.ALWAYS) close() else step = 4 } }; 4 -> Reach { Pick("I cannot find one") { close(quit = true) }; Go("Show it", proper(mine, 3)) { val c = claim!!.of(mine); if (c == Case.BREAKS) close() else { miss = c; sound.thud() } } }
            5 -> Reach { Pick("That is enough") { stage.done(Keepsake(if (hit >= 0) "One breaker is enough to end a tale." else "Three fits do not prove a tale. Look for a breaker, or give a reason.", "A → B breaks at: A, not B", "My tale: “${claim!!.say()}” ${truth!!.say.replaceFirstChar { it.uppercase() }}.")) }; Go("Tell another") { again(6) } } } }) {
        Column(Modifier.fillMaxSize().padding(horizontal = 10.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Ella(Modifier.size(76.dp, 42.dp), if (step == 3) EllaMood.CURIOUS else if (step == 5 && hit >= 0) EllaMood.PROUD else EllaMood.HAPPY); if (claim != null) Strip(Tale(claim.p, claim.q), 2, if (step == 5 && truth != Verdict.ALWAYS) 1f else 0f, false, false, step == 5 && truth == Verdict.ALWAYS, Modifier.weight(1f)) {} }
            if (step < 2) Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) { for (x in if (step == 0) Telling.ifs else Telling.thens(p)) Pick(if (step == 0) (if (x == null) "Every triangle …" else "If ${x.iff} …") else "… ${Claim(p, x!!).then}", on = step == 1 && x == q, modifier = Modifier.fillMaxWidth()) { if (step == 0) { p = x; step = 1 } else q = x } }
            else if (step == 3 || step == 5 && truth == Verdict.ALWAYS) Evidence(Tale(claim!!.p, claim.q), hers, Modifier.weight(1f).fillMaxWidth())
            else { val shown = if (step == 2) hers[k] else if (step == 5) (if (hit >= 0) hers[hit] else if (found) mine else ON_DOTS.getValue(claim!!.breakers(ON_DOTS.keys.toList()).first()).first()) else mine; DotCloth(shown, 3, Modifier.weight(1f).fillMaxWidth(), step, step == 4, ink = Color(0xFFFFF0E2), thread = YARN, paper = CLOTH, ground = { cloth(step == 2) }) { mine = it; miss = null } } } } }
