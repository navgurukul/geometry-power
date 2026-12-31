package org.navgurukul.geometry.g14

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.arc
import org.navgurukul.geometry.kit.geo.arrow
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.round

// "One Move in the Dark": the lights go out, the crew makes one move of the whole floor, and every prop must stand in a light when they come back.

private val FLOOR = Span(P(-3.75, -3.75), P(3.75, 3.75)); private const val SCENES = 5
private val AMBER = Color(0xFFFFCF70)

@Composable
internal fun MoveInTheDark(stage: Stage) { var level by remember { mutableIntStateOf(Dark.levelFor(stage.level() * 0.95)) }; var scene by remember { mutableIntStateOf(0) }; var stars by remember { mutableStateOf(listOf<Boolean>()) }; var bow by remember { mutableStateOf(false) }; var lit by remember { mutableIntStateOf(0) }
    if (bow) Bow(stage, stars, { stars = emptyList(); scene++; bow = false }) { stage.done(Keepsake("One prop and one light leave many moves open. A second pair settles which way it turned, and so where the bolt is.", "", when { lit in 1..5 -> "Four props in four lights after one move in the dark."; lit == 6 -> "A light hung in the right place before its lamp got there."; lit == 7 -> "Four lights that two different moves can fill."; else -> "A whole floor that moved in the dark, all in one piece." })) }
    else key(scene) { val board = remember { Dark.make(level, stage.rng) }; OneScene(stage, board, stars) { won, tries -> if (won && lit !in 1..5) lit = level; stars = stars + (won && tries == 1); level = if (won && tries == 1) (level + 1).coerceAtMost(Dark.TOP) else if (tries > 2) (level - 1).coerceAtLeast(1) else level; if (stars.size >= SCENES) bow = true else scene++ } } }

/** The four props from above, about [r] across. */
internal fun DrawScope.prop(c: Offset, kind: Prop, r: Float, turn: Float = 0f, a: Float = 1f, shade: Boolean = false) = rotate(turn, c) { val w = r * 0.12f; 
    fun box(x: Float, y: Float, bw: Float, bh: Float, col: Color, k: Float = 0.18f) = drawRoundRect(col.dim(a), c + Offset(x * r, y * r), Size(bw * r, bh * r), CornerRadius(k * r))
    val dark = Color(0xFF2A1408)
    fun C(v: Long) = if (shade) Color(0xFF7A4B12) else Color(v)
    when (kind) { Prop.CHAIR -> { box(-0.72f, -0.6f, 1.44f, 1.4f, C(0xFFE36A4C)); box(-0.86f, -0.95f, 1.72f, 0.42f, C(0xFFB23C2A)); if (!shade) { box(-0.45f, -0.25f, 0.9f, 0.7f, Color(0xFFF59B7C)) } }
        Prop.DRUM -> { drawCircle(C(0xFF2F7DB8).dim(a), r * 0.95f, c); if (!shade) { drawCircle(Color(0xFFF7F0DD).dim(a), r * 0.72f, c); for (i in 0..5) { val d = P.polar(1.0, 60.0 * i); drawCircle(Color(0xFFFFD36B).dim(a), r * 0.1f, c + Offset(d.x.toFloat(), d.y.toFloat()) * r * 0.84f) }; drawCircle(Color(0xFFD9CBA8).dim(a), r * 0.26f, c) } }
        Prop.LAMP -> { val p = Path().apply { for (i in 0..7) { val d = P.polar(1.0, 45.0 * i + 22.5); val o = c + Offset(d.x.toFloat(), d.y.toFloat()) * r * 0.95f; if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }; close() }; drawPath(p, C(0xFFF2C230).dim(a)); if (!shade) { for (i in 0..7) { val d = P.polar(1.0, 45.0 * i + 22.5); drawLine(Color(0xFFB88312).dim(a), c, c + Offset(d.x.toFloat(), d.y.toFloat()) * r * 0.95f, w * 0.7f) }; drawCircle(Color(0xFFFFF3C4).dim(a), r * 0.34f, c) } }
        Prop.PLANT -> { for (i in 0..5) { val d = P.polar(1.0, 60.0 * i + 30); drawLine((if (shade) Color(0xFF7A4B12) else if (i % 2 == 0) Color(0xFF3FA35B) else Color(0xFF6CC477)).dim(a), c, c + Offset(d.x.toFloat(), d.y.toFloat()) * r * 0.78f, r * 0.44f, StrokeCap.Round) }; if (!shade) drawCircle(Color(0xFF8A4A2B).dim(a), r * 0.3f, c) } }; if (!shade && kind == Prop.CHAIR) drawRoundRect(dark.dim(a), c + Offset(-0.86f * r, -0.95f * r), Size(1.72f * r, 0.42f * r), CornerRadius(0.18f * r), style = Stroke(w * 0.6f)) }

private enum class Act3 { PLAN, DARK, LIT }

@Composable
private fun OneScene(stage: Stage, b: Board, stars: List<Boolean>, onNext: (won: Boolean, tries: Int) -> Unit) { val t = Hue.stage; val sounds = LocalSounds.current; val buzz = rememberBuzz(); var how by remember { mutableStateOf(when (b.level) { 1 -> Swing.PUSH; 2 -> Swing.HALF; else -> null }) }; var at by remember { mutableStateOf<Half?>(null) }; var act3 by remember { mutableStateOf(Act3.PLAN) }; var tries by remember { mutableIntStateOf(0) }; var clue by remember { mutableIntStateOf(0) }; val k = rememberEase(0.0, stage.still)
    var hung by remember { mutableStateOf<Half?>(null) }; var mine by remember { mutableStateOf(listOf<Half>()) }; var leaves by remember { mutableStateOf(false) }; var helper by remember { mutableStateOf<Half?>(null) }; val setting = b.level == 7; val hanging = b.level == 6; remember { stage.asked() }
    val mineAct = if (how != null && at != null) Act(how!!, at!!) else null; val other = remember(mine) { if (setting && mine.size == 2) Dark.second(b.props + mine, b.act) else null }
    val props = b.props + if (setting) mine else emptyList(); val lights = if (setting) props.map(b.act::on) else if (hanging) b.lights + listOfNotNull(hung) else b.lights; val act = if (hanging || setting) b.act else mineAct
    val lit = if (act == null) emptyList() else props.mapIndexed { i, p -> val q = act.on(p); if (hanging && i == 2) q == hung else if (b.shaped && !setting) q == lights.getOrNull(i) else q in lights }; val won = if (setting) other != null else lit.isNotEmpty() && lit.all { it }
    val step = if (act3 == Act3.LIT && !won && act != null && !hanging && !setting) b.step(act) else null
    fun go() { val a = act ?: return; act3 = Act3.DARK; tries++; sounds.note(110.0, 400)
        if (tries == 1) { when { setting -> stage.answered(Told("find-pin", Dark.hard(7), "two moves"), if (other != null) "two moves" else "one move", hints = clue, stage = 4)
            hanging -> stage.answered(Told("spin-to", Dark.hard(6), say(b.act.on(b.props[2]).p)), say(hung!!.p), hints = clue, stage = 3, turned = abs(b.act.how.deg).toDouble())
            else -> { val g = b.act; val mid = P(b.props.sumOf { it.x } / 2.0 / b.props.size, b.props.sumOf { it.y } / 2.0 / b.props.size); val h = (b.props[0].p + g.on(b.props[0]).p) / 2.0; stage.answered(Told(if (g.how == Swing.PUSH) "read-slide" else "find-pin", Dark.hard(b.level), g.words(), if (g.how == Swing.PUSH) emptyMap() else buildMap { if (g.how != Swing.HALF) { put(Bug.WAY, g.copy(how = if (g.how == Swing.LEFT) Swing.RIGHT else Swing.LEFT).words()); put(Bug.HALF, "${g.how.words.lowercase()} round ${say(h)}") }; put(Bug.MIDDLE, "${g.how.words.lowercase()} round ${say(whole(mid))}") }.filterValues { it != g.words() }), a.words(), hints = clue, stage = if (b.level >= 4) 3 else 2, turned = abs(g.how.deg).toDouble()) } } }
        k.set(0.0); k.go(1.0, 2300) { act3 = Act3.LIT; if (won) sounds.good() else { sounds.thud(); buzz() } } }
    fun back() { act3 = Act3.PLAN; k.set(0.0) }
    /** At level 7 the second clue shows one place that works. */
    fun help() { clue++; if (setting && clue == 2) helper = Dark.helpers(b)?.first }
    fun put(p: P) { if (act3 != Act3.PLAN) return; if (setting) { val h = cross(round(p.x).toInt().coerceIn(-REACH, REACH), round(p.y).toInt().coerceIn(-REACH, REACH)); leaves = h !in b.props && !b.may(h); if (h in mine) mine = mine - h else if (b.may(h)) { mine = (mine + h).takeLast(2); buzz() }; return }
        if (hanging) { hung = cross(round(p.x).toInt().coerceIn(-REACH, REACH), round(p.y).toInt().coerceIn(-REACH, REACH)); buzz(); return }
        val s = how ?: return; val n = if (s == Swing.PUSH) cross(round(p.x).toInt().coerceIn(-6, 6), round(p.y).toInt().coerceIn(-6, 6)) else Half(round(p.x * 2).toInt().coerceIn(-6, 6), round(p.y * 2).toInt().coerceIn(-6, 6)); if (n != at) { at = n; buzz() } }
    val ready = if (setting) mine.size == 2 else if (hanging) hung != null else mineAct != null && !mineAct.stays
    val plan = when (b.level) { 1 -> "'Push' the whole floor, so that every prop stands in its own light."; 2 -> "Where must the 'bolt' go, so that a 'half turn' lights every prop?"; 3 -> "Which way must the 'quarter turn' go, and round which 'bolt'?"; 4 -> "Any prop, any light: find the 'one move' that lights them all."; 5 -> "Two lights are 'spare': find the 'one move' that lights all four props."; 6 -> "'Hang' the missing light where the 'lamp' will stand."; else -> "Add two props, so that 'another' move would fill the same lights too." }
    /** What to look at first. The first three levels have a light for each prop; later the props' own distances must say which light is whose. */
    val tip = when (b.level) { 1 -> "Follow the 'chair' to its own light: every prop makes that trip."; 2 -> "The bolt is 'halfway' from the chair to its own light."; 3 -> "The bolt is 'as far' from the chair as from the chair's light."; 6 -> "The lamp stays ${apart(b, 2, 0)} from the chair and ${apart(b, 2, 1)} from the drum."; 7 -> if (clue > 1) "One of them could stand in the 'ring'." else "Make a pattern that looks the 'same' upside down, like a box."; else -> b.clue()!!.let { (i, j) -> "Which two lights are ${apart(b, i, j)} apart, like the ${Prop.entries[i].word} and the ${Prop.entries[j].word}?" } }
    val task = when (act3) { Act3.PLAN -> if (clue > 0) tip else plan; Act3.DARK -> "Lights out: the crew moves the floor."
        else -> if (setting) (if (won) "'Two' moves do it! ${second(other!!)}" else "Only 'one' move does it. Try a pattern that looks the same turned round.") else if (won) (if (hanging) "Lit! Two props had already 'settled' the move." else "All lit! ${act!!.let { if (it.how == Swing.PUSH) "One push" else "One ${it.how.words.lowercase()}" }}, and 'everything' is right.") else if (hanging) (if (b.flipped(hung!!)) "Just as far, but on the 'wrong side' of them. A floor never turns over." else "The lamp is in the dark: it must stay 'as far' from the other two as before.") else if (step != null) "The turn is right! All miss by the 'same step'." .let { if (act!!.how == Swing.PUSH) "It faces the right way. All miss by the 'same step'." else it } else "${lit.count { it }.let { if (it == 0) "None" else "Only $it" }} in the light. ${missed(act!!.how, b.act.how)}" }
    val under = when { act3 != Act3.PLAN -> ""; setting && leaves -> "From there the crew takes it 'off' the stage."; setting -> if (b.act.how == Swing.PUSH) "Crew's move: push ${trip(b.act.at.p)}." else "Crew's move: ${b.act.how.words.lowercase()}."; hanging -> "Faded: where the other two will stand."; how == null -> if (b.level == 3) "First choose which way round." else "First choose a kind of move."; how == Swing.PUSH -> at?.takeIf { !mineAct!!.stays }?.let { "Push " + trip(it.p) } ?: "Drag on the floor, or use the arrows."; else -> at?.let { if (it.cross) "The bolt is on a cross." else "The bolt is halfway between crosses." } ?: "Tap for the bolt: on a cross, or halfway." }
    // What the line below may say while a finger is on the floor: room for the longest is kept.
    val lines = if (act3 != Act3.PLAN || hanging) emptyList() else if (setting) listOf("From there the crew takes it 'off' the stage.") else if (how == Swing.PUSH) listOf("Drag on the floor, or use the arrows.") else listOf("The bolt is halfway between crosses.", "Tap for the bolt: on a cross, or halfway.")
    Place(t, task, under, also = lines.map { task to it }, pad = {
        if (act3 == Act3.PLAN && !hanging && !setting) { if (b.level >= 3) Line(7) { for (s in Swing.entries) if (b.level > 3 || s == Swing.LEFT || s == Swing.RIGHT) SwingKey(s, how == s) { if ((how == Swing.PUSH) != (s == Swing.PUSH)) at = null; how = s } }; Nudges(t, if (how == Swing.PUSH) "Push" else "Bolt", how != null) { d -> put((at?.p ?: P.O) + if (how == Swing.PUSH) d else d * 0.5) } }
        Line { if (act3 == Act3.PLAN && clue < (if (setting) 2 else 1)) Card(if (clue == 0) "A clue" else "More", size = 16) { help() }; when (act3) { Act3.PLAN -> Go(t, if (setting) "Lights!" else "Lights out!", ready) { go() }; Act3.DARK -> {}; else -> { if (!won && tries >= 2) Card("Another scene", size = 16) { onNext(false, tries) }; if (won) Go(t, "Next scene") { onNext(true, if (clue > 0) max(tries, 2) else tries) } else Go(t, "Run it again") { back() } } } } }, low = 170) { area -> val plot = remember(area) { Plot(Rect(Offset(0f, 0.05f * area.height), area.let { Size(it.width, 0.95f * it.height) }), FLOOR) }; var start by remember { mutableStateOf(P.O) }
        Backdrop { boards(plot); for ((i, l) in lights.withIndex()) spotlight(plot, l.p, 1f, if (b.shaped && !setting) Prop.entries[i] else null, act3 == Act3.LIT && props.indices.any { j -> act!!.on(props[j]) == l && lit[j] }); marks7(plot) { x, y -> !setting || act3 != Act3.PLAN || b.may(cross(x, y)) } }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A stage from above with ${props.size} props and ${lights.size} lights"; shows(Seen(act3.name, plot::at, b, mine)) }.placing(plot, 0.0, { act3 == Act3.PLAN && (hanging || setting || how != null) }, { p -> start = whole(p); if (how != Swing.PUSH || hanging || setting) put(p) }, { p -> if (setting) Unit else if (how == Swing.PUSH && !hanging) put(p - start) else put(p + P(0, 0.9)) })) { val p = Plot(plot.rect, plot.bounds); val v = k.v
            val dark = when { act3 != Act3.DARK -> 0f; v < 0.18 -> (v / 0.18).toFloat(); v < 0.8 -> 1f; else -> ((1 - v) / 0.2).toFloat() }; val go = if (act3 == Act3.PLAN) 0.0 else smooth((v - 0.2) / 0.58)
            val a = act; val now = if (a == null) Move.STAY else if (a.how == Swing.PUSH) Move.slide(a.at.p * go) else Move.spin(a.at.p, a.how.deg * go)
            if (act3 == Act3.LIT) for ((i, q) in props.withIndex()) { trailTo(p, q.p, a!!, if (lit[i]) Color(0xFF8FE3A0) else Color(0xFFFF9A8A)) }
            if (act3 == Act3.LIT && step != null) for (q in props) { val c = a!!.on(q).p; arrow(p, c, c + step.p, Color(0xFF2A1408), 5.dp); arrow(p, c, c + step.p, Color.White, 3.dp) }
            if (act3 == Act3.LIT && setting && other != null) { for (q in props) trailTo(p, q.p, other, AMBER); if (other.how != Swing.PUSH && inSight(other)) bolt(p, other.at.p, other.how) }
            for ((i, q) in props.withIndex()) { val c = p.at(now.apply(q.p)); val r = p.scale * 0.35f; if (act3 == Act3.PLAN && setting && i >= 2) drawCircle(AMBER, r * 1.5f, c, style = Stroke(2.dp.toPx())); prop(c, Prop.entries[i], r, if (a != null) (-now.turn).toFloat() else 0f); if (act3 == Act3.LIT) drawCircle(if (lit[i]) Color(0xFF8FE3A0) else Color(0xFFFF7A66), r * 1.45f, c, style = Stroke(3.dp.toPx(), pathEffect = if (lit[i]) null else PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())))) }
            if (hanging && act3 == Act3.PLAN) for (i in 0..1) { val q = b.act.on(b.props[i]).p; prop(p.at(q), Prop.entries[i], p.scale * 0.35f, -b.act.how.deg.toFloat(), 0.4f) }
            if (clue > 0 && act3 == Act3.PLAN) { if (hanging) { for (i in 0..1) tie(p, b.props[2].p, b.props[i].p) } else if (setting) helper?.takeIf { it !in mine }?.let { drawCircle(Color.White, p.scale * 0.42f, p.at(it.p), style = Stroke(3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())))) } else if (b.shaped) tie(p, b.props[0].p, b.lights[0].p) else b.clue()?.let { (i, j) -> tie(p, b.props[i].p, b.props[j].p) } }
            // In the dark only a night light shows the floor on its way.
            if (dark > 0f) { drawRect(Color(0xFF05030A).copy(alpha = 0.93f * dark)); for ((i, q) in props.withIndex()) { val c = p.at(now.apply(q.p)); drawCircle(Color(0xFF8F9BFF).copy(alpha = 0.16f * dark), p.scale * 0.36f, c); drawCircle(Color(0xFF8F9BFF).copy(alpha = 0.9f * dark), p.scale * 0.36f, c, style = Stroke(2.dp.toPx())) }; if (a != null && a.how != Swing.PUSH) drawCircle(AMBER.copy(alpha = 0.9f * dark), 4.dp.toPx(), p.at(a.at.p)) }
            val w = if (hanging && act3 == Act3.PLAN) null else if (setting && act3 == Act3.PLAN) b.act else if (dark > 0.5f) null else a; if (w != null) { if (w.how == Swing.PUSH) { if (act3 == Act3.PLAN) { val s = if (setting) b.props[0].p else P(start.x.coerceIn(-3.0, 3.0), start.y.coerceIn(-3.0, 3.0)); arrow(p, s, s + w.at.p, AMBER, 5.dp); drawCircle(AMBER, 6.dp.toPx(), p.at(s)) } } else bolt(p, w.at.p, w.how) }
        }
        Backdrop { curtain(stars) }
        if (act3 == Act3.PLAN) { if (hanging || setting) { for (i in 0..48) { val c = cross(i % 7 - 3, i / 7 - 3); QuietSpot("Cross ${i % 7 - 3}, ${i / 7 - 3}", plot.at(c.p), 40.dp) { put(c.p) } } } } } }
/** How far apart two props stand, in crosses. */
private fun apart(b: Board, i: Int, j: Int) = num(round((b.props[i] far b.props[j]) * 10) / 10)
/** The turn itself was wrong: what the lights say about it. */
private fun missed(mine: Swing, crew: Swing) = when { mine == Swing.PUSH -> "The lights stand in a 'turned' pattern, so a push won't do."; crew == Swing.PUSH -> "The lights stand just as the props do, so a 'push' will do."; crew == Swing.HALF -> "It must turn 'further'."; mine == Swing.HALF -> "It must not turn 'so far'."; else -> "It must turn the 'other' way round." }
/** The other move that also works, in words. */
private fun second(a: Act) = if (a.how == Swing.PUSH) "Also: push " + trip(a.at.p) + "." else "Also a ${a.how.words.lowercase()}, ${if (inSight(a)) "with another bolt" else "its bolt off the stage"}."
private fun inSight(a: Act) = abs(a.at.p.x) < 3.5 && abs(a.at.p.y) < 3.5

@Composable private fun SwingKey(s: Swing, on: Boolean, onTap: () -> Unit) = Press(onTap, Modifier.semantics { contentDescription = s.words }, color = if (on) AMBER else Color(0xFF3A2B22), shape = RoundedCornerShape(16.dp), border = if (on) Color.White else Color(0x44FFFFFF), borderWidth = if (on) 2.dp else 1.dp) {
    val c = if (on) Color(0xFF2C1D05) else Color(0xFFFFF4DF); Column(Modifier.widthIn(min = 74.dp).padding(vertical = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) { Canvas(Modifier.size(62.dp, 28.dp)) { if (s == Swing.PUSH) { val r = 7.5.dp.toPx(); for ((x, y) in listOf(1f to 0f, 0f to 1f, -1f to 0f, 0f to -1f)) { val d = Offset(x, y); val n = Offset(-y, x); val e = center + d * r * 1.5f; drawLine(c, center, e, 2.6.dp.toPx(), StrokeCap.Round); drawPath(Path().apply { val a = e - d * r * 0.5f + n * r * 0.45f; val b = e - d * r * 0.5f - n * r * 0.45f; moveTo(a.x, a.y); lineTo(e.x, e.y); lineTo(b.x, b.y) }, c, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) } }
        else icon(when (s) { Swing.LEFT -> Icon.ANTI; Swing.RIGHT -> Icon.CLOCK; else -> Icon.HALF }, c, 9.dp.toPx()) }; Geo(when (s) { Swing.PUSH -> "push"; Swing.HALF -> "half"; else -> "quarter" }, Modifier.clearAndSetSemantics { }, sans(14.sp, c, FontWeight.SemiBold)) } }

// ------------------------------------------------------------------------------------------------ the look of the stage

private fun DrawScope.boards(p: Plot) { drawRect(Brush.verticalGradient(listOf(Color(0xFF4A3022), Color(0xFF3A2419)))); val u = p.scale; var x = p.at(P(0.5, 0.0)).x % u; var i = 0; while (x < size.width) { drawLine(Color(0xFF2B1A11), Offset(x, 0f), Offset(x, size.height), 1.5.dp.toPx()); drawLine(Color(0x14FFFFFF), Offset(x + 1.5.dp.toPx(), 0f), Offset(x + 1.5.dp.toPx(), size.height), 1.dp.toPx()); val y = ((i * 37) % 100) / 100f * size.height; drawLine(Color(0xFF2B1A11), Offset(x, y), Offset(x + u, y), 1.5.dp.toPx()); x += u; i++ } }
/** The 49 crosses. Where nothing may be put, only a speck is left. */
private fun DrawScope.marks7(p: Plot, may: (Int, Int) -> Boolean) { for (x in -REACH..REACH) for (y in -REACH..REACH) { val c = p.at(P(x, y)); if (!may(x, y)) { drawCircle(Color(0x55FFE9C2), 1.5.dp.toPx(), c); continue }; val a = 4.dp.toPx(); drawLine(Color(0x99FFE9C2), c - Offset(a, 0f), c + Offset(a, 0f), 1.5.dp.toPx()); drawLine(Color(0x99FFE9C2), c - Offset(0f, a), c + Offset(0f, a), 1.5.dp.toPx()) } }
private fun DrawScope.spotlight(p: Plot, at: P, a: Float, shape: Prop?, full: Boolean) { val c = p.at(at); val r = p.scale * 0.47f; drawCircle(Brush.radialGradient(listOf(Color(0x88FFE9A8), Color(0x00FFE9A8)), c, r * 1.7f), r * 1.7f, c, blendMode = BlendMode.Screen); drawCircle(Color(0xFFFFE6A0).dim(a), r, c); drawCircle(Color(0xFFFFF7DC).dim(a), r * 0.72f, c); if (shape != null && !full) prop(c, shape, r * 0.62f, 0f, 0.55f, shade = true) }
private fun DrawScope.trailTo(p: Plot, q: P, a: Act, color: Color) { if (a.how == Swing.PUSH) { val s = p.at(q); val e = p.at(q + a.at.p); drawLine(color.copy(alpha = 0.55f), s, e, 3.dp.toPx(), StrokeCap.Round) } else arc(p, Circle(a.at.p, q far a.at.p), (q - a.at.p).dir, a.how.deg.toDouble(), color.copy(alpha = 0.55f), 3.dp); drawCircle(color.copy(alpha = 0.8f), 4.dp.toPx(), p.at(q), style = Stroke(2.dp.toPx())) }
private fun DrawScope.tie(p: Plot, a: P, b: P) { drawLine(Color.White, p.at(a), p.at(b), 3.dp.toPx(), StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 6.dp.toPx()))) }
private fun DrawScope.bolt(p: Plot, at: P, how: Swing) { val c = p.at(at); val r = 13.dp.toPx(); drawCircle(Color(0x66000000), r * 1.15f, c + Offset(0f, 2.dp.toPx())); val hex = Path().apply { for (i in 0..5) { val d = P.polar(1.0, 60.0 * i); val o = c + Offset(d.x.toFloat(), d.y.toFloat()) * r; if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }; close() }; drawPath(hex, AMBER); drawPath(hex, Color(0xFF6B4708), style = Stroke(2.dp.toPx())); drawCircle(Color(0xFF6B4708), r * 0.34f, c); icon(when (how) { Swing.LEFT -> Icon.ANTI; Swing.RIGHT -> Icon.CLOCK; else -> Icon.HALF }, AMBER, 21.dp.toPx(), c) }
/** Red velvet along the top, with a bulb for every scene played. */
private fun DrawScope.curtain(stars: List<Boolean>) { val h = 24.dp.toPx(); val n = 14; val w = size.width / n; for (i in 0 until n) { drawRect(Brush.horizontalGradient(listOf(Color(0xFF7D1422), Color(0xFFC92A3C), Color(0xFF7D1422)), i * w, (i + 1) * w), Offset(i * w, 0f), Size(w, h * 0.72f)); drawArc(Color(0xFFA81F30), 0f, 180f, true, Offset(i * w, h * 0.32f), Size(w, h * 0.8f)) }
    for (i in 0 until SCENES) { val c = Offset(size.width / 2 + (i - 2) * 26.dp.toPx(), h * 0.42f); val on = stars.getOrNull(i); if (on == true) drawCircle(Color(0x77FFE28A), 11.dp.toPx(), c); drawCircle(if (on == true) Color(0xFFFFE28A) else Color(0xFF5A0E18), 6.dp.toPx(), c); drawCircle(if (on == null) Color(0xFFE79AA3) else Color(0xFFFFE28A), 6.dp.toPx(), c, style = Stroke(1.5.dp.toPx())) } }

@Composable
private fun Bow(stage: Stage, stars: List<Boolean>, onMore: () -> Unit, onDone: () -> Unit) { val t = Hue.stage; val n = stars.count { it }
    Place(t, if (n == stars.size) "Every scene lit at the first try: what a crew!" else if (n > 0) "'$n' of ${stars.size} scenes were lit at the first try." else "The show went on, and the next one will be 'brighter'.", "Look for two props that settle the turn.", pad = { Line { Card("Another show", size = 18) { onMore() }; Go(t, "Take a bow") { onDone() } } }, low = 60) { area -> val plot = remember(area) { Plot(Rect(Offset.Zero, area), FLOOR) }
        Backdrop { boards(plot) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "The four props in the lights"; shows(Seen("BOW", plot::at, stars)) }) { val p = Plot(plot.rect, plot.bounds); for (i in 0..3) { val c = P(-2.25 + 1.5 * i, if (i % 2 == 0) 0.4 else -0.4); val o = p.at(c); drawPath(Path().apply { moveTo(size.width / 2 + (i - 1.5f) * 30.dp.toPx(), 0f); lineTo(o.x - p.scale * 0.62f, o.y); lineTo(o.x + p.scale * 0.62f, o.y); close() }, Brush.verticalGradient(listOf(Color(0x55FFE9A8), Color(0x18FFE9A8)))); spotlight(p, c, 1f, null, false); prop(o, Prop.entries[i], p.scale * 0.42f) }; curtain(stars) } } }
