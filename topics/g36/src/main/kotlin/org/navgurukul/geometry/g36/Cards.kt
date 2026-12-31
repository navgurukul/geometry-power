package org.navgurukul.geometry.g36

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.sans
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Way in 3. A guard with a rule and four tickets, each showing one of its two sides. Turn only what could break the rule.

private val CARD = RoundedCornerShape(14.dp)
/** What is written at the foot of a card. [bad] prints it as a warning, with a cross; [good] with a tick; neither says it plainly. */
internal class Foot36(val say: String, val good: Boolean? = null)
/** What the two sides of a turned card come to under [rule]. */
internal fun whole(rule: Rule, front: String, back: String) = if (rule.broken(front, back)) Foot36("breaks the rule", false) else Foot36("rule kept", true)
/**
 * One card, as high as its place. [flip] from 0 to 1 turns it over about its upright middle. Turned, it says both halves, because only together can they keep or break a rule.
 */
@Composable internal fun FlipCard(front: String, back: String, flip: Float, on: Boolean, enabled: Boolean, foot: Foot36?, modifier: Modifier, onTap: () -> Unit) { val g = LocalGround.current; val over = flip > 0.5f; val ink = Color(0xFF14304A)
    Press(onTap, modifier.graphicsLayer { rotationY = if (over) 180f * flip - 180f else 180f * flip; cameraDistance = 14f * density; translationY = if (on && flip <= 0f) -5.dp.toPx() else 0f }.semantics { contentDescription = (if (over) "Card $front, turned: $back" else "Card $front${if (on && enabled) ", chosen" else ""}") + (foot?.let { ". ${it.say}" } ?: "") }, color = if (over) Color(0xFFFFE9B8) else g.card, shape = CARD, border = if (over && foot?.good == false) Color(0xFFB3202C) else if (on) g.glow else g.edge, borderWidth = if (on || over && foot?.good == false) 3.5.dp else 1.5.dp, enabled = enabled) {
        Column(Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 7.dp), Arrangement.spacedBy(3.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) { val word = display(17.sp, ink).copy(textAlign = TextAlign.Center, lineHeight = 20.sp)
            if (over) { T(front, word); Canvas(Modifier.fillMaxWidth(0.8f).height(1.5.dp)) { drawLine(ink.copy(alpha = 0.35f), Offset.Zero, Offset(size.width, 0f), size.height) } }
            val face = if (over) back else front; Canvas(Modifier.weight(1f, false).fillMaxWidth().heightIn(max = 130.dp).fillMaxHeight()) { val k = minOf(size.height / 42.dp.toPx(), size.width / 62.dp.toPx()).coerceIn(0.4f, 2.5f); scale(k) { badge(face) } }; T(face, word)
            if (foot != null) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) { if (foot.good != null) Canvas(Modifier.size(15.dp)) { yesNo(foot.good) }; T(foot.say, sans(15.sp, if (foot.good == false) Color(0xFFA3182E) else if (foot.good == true) Color(0xFF2E6B1F) else Color(0xFF8A1547), FontWeight.Bold, TextAlign.Center)) } } } }

private val bit = Path()
/** A small picture for each face, so a card is never only words. */
internal fun DrawScope.badge(face: String) { val c = center; val u = density; val ink = Color(0xFF14304A); val w = Stroke(2.6f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun arms(deg: Double, square: Boolean = false, cross: Boolean = false) { val o = c + Offset(-6 * u, 13 * u); val r = 30 * u; val e = o + Offset(r, 0f); val f = o + Offset((r * cos(deg * PI / 180)).toFloat(), -(r * sin(deg * PI / 180)).toFloat()); drawLine(ink, o, e, 3 * u, StrokeCap.Round); drawLine(ink, o, f, 3 * u, StrokeCap.Round); if (square) { val k = 9 * u; drawLine(WIDE_INK, o + Offset(k, 0f), o + Offset(k, -k), 2.2f * u); drawLine(WIDE_INK, o + Offset(k, -k), o + Offset(0f, -k), 2.2f * u) } else drawArc(WIDE_INK, -deg.toFloat(), deg.toFloat(), false, o - Offset(11 * u, 11 * u), Size(22 * u, 22 * u), style = Stroke(2.2f * u)); if (cross) no(c) }
    fun bars(a: Float, b: Float, n: Int, m: Int) { for ((k, l, t) in listOf(Triple(0, a, n), Triple(1, b, m))) { val y = c.y + (k * 18 - 9) * u; drawLine(ink, Offset(c.x - l / 2 * u, y), Offset(c.x + l / 2 * u, y), 4 * u, StrokeCap.Round); for (i in 0 until t) { val x = c.x + (i - (t - 1) / 2f) * 6 * u; drawLine(TICK, Offset(x, y - 6 * u), Offset(x, y + 6 * u), 2.4f * u, StrokeCap.Round) } } }
    fun person(big: Float) { val b = c + Offset(0f, 16 * u); drawCircle(Color(0xFF9B6A45), 6.5f * u * (0.75f + big * 0.25f), b - Offset(0f, 30 * u * big)); bit.rewind(); bit.moveTo(b.x - 9 * u * big, b.y); bit.lineTo(b.x - 6 * u * big, b.y - 20 * u * big); bit.lineTo(b.x + 6 * u * big, b.y - 20 * u * big); bit.lineTo(b.x + 9 * u * big, b.y); bit.close(); drawPath(bit, Color(0xFFC2486F)) }
    fun ticket() { drawRoundRect(Color(0xFFF2C14E), c - Offset(24 * u, 13 * u), Size(48 * u, 26 * u), CornerRadius(3 * u)); drawRoundRect(ink, c - Offset(24 * u, 13 * u), Size(48 * u, 26 * u), CornerRadius(3 * u), w); for (i in 0..2) drawLine(ink, c + Offset(-15 * u, (-5 + 5 * i) * u), c + Offset((6 + 3 * i) * u, (-5 + 5 * i) * u), 1.8f * u) }
    fun jar(fill: Color, lid: Color) { drawRoundRect(fill, c + Offset(-12 * u, -9 * u), Size(24 * u, 28 * u), CornerRadius(5 * u)); drawRoundRect(ink, c + Offset(-12 * u, -9 * u), Size(24 * u, 28 * u), CornerRadius(5 * u), w); drawRoundRect(lid, c + Offset(-13 * u, -18 * u), Size(26 * u, 9 * u), CornerRadius(3 * u)); drawRoundRect(ink, c + Offset(-13 * u, -18 * u), Size(26 * u, 9 * u), CornerRadius(3 * u), Stroke(2 * u)) }
    fun box(mark: Color?, none: Boolean = false) { drawRect(Color(0xFFD9B27C), c + Offset(-20 * u, -13 * u), Size(40 * u, 28 * u)); drawRect(ink, c + Offset(-20 * u, -13 * u), Size(40 * u, 28 * u), style = w); if (mark != null) drawRect(mark, c + Offset(-9 * u, -5 * u), Size(18 * u, 12 * u)); if (none) no(c) }
    when (face) {
        "no ticket" -> { ticket(); no(c) }; "ticket" -> ticket(); "age 4" -> person(0.64f); "age 9" -> person(0.96f)
        "a wide corner" -> arms(125.0); "no wide corner" -> arms(125.0, cross = true); "a square corner" -> arms(90.0, square = true); "no square corner" -> arms(90.0, square = true, cross = true)
        "two sides the same" -> bars(40f, 40f, 1, 1); "all sides different" -> bars(44f, 26f, 1, 2)
        "chilli" -> jar(Color(0xFFE05A3A), Color(0xFFB9C2C6)); "sugar" -> jar(Color.White, Color(0xFFB9C2C6)); "red lid" -> jar(Color(0xFFE6E2D8), Color(0xFFD8342B)); "blue lid" -> jar(Color(0xFFE6E2D8), Color(0xFF2F6FC0))
        "batting" -> { drawLine(Color(0xFFD9A860), c + Offset(-8 * u, 14 * u), c + Offset(4 * u, -4 * u), 10 * u, StrokeCap.Round); drawLine(ink, c + Offset(5 * u, -6 * u), c + Offset(12 * u, -16 * u), 4 * u, StrokeCap.Round) }; "watching" -> { drawOval(Color.White, c - Offset(20 * u, 10 * u), Size(40 * u, 20 * u)); drawOval(ink, c - Offset(20 * u, 10 * u), Size(40 * u, 20 * u), style = w); drawCircle(ink, 6 * u, c) }
        "helmet", "no helmet" -> { drawArc(Color(0xFF2F6FC0), 180f, 180f, true, c - Offset(17 * u, 13 * u), Size(34 * u, 36 * u)); drawLine(ink, c + Offset(-17 * u, 5 * u), c + Offset(24 * u, 5 * u), 4 * u, StrokeCap.Round); if (face == "no helmet") no(c) }
        "glass" -> { box(null); drawLine(Color(0xFF2F8FC0), c + Offset(-5 * u, -7 * u), c + Offset(-3 * u, 9 * u), 3 * u); drawLine(Color(0xFF2F8FC0), c + Offset(6 * u, -7 * u), c + Offset(4 * u, 9 * u), 3 * u); drawLine(Color(0xFF2F8FC0), c + Offset(-3 * u, 9 * u), c + Offset(4 * u, 9 * u), 3 * u) }; "shoes" -> { box(null); drawRoundRect(Color(0xFF6B3F2A), c + Offset(-11 * u, 0f), Size(22 * u, 8 * u), CornerRadius(4 * u)); drawRoundRect(Color(0xFF6B3F2A), c + Offset(-11 * u, -6 * u), Size(9 * u, 12 * u), CornerRadius(2 * u)) }
        "label" -> box(Color(0xFFD8342B)); "no label" -> box(Color(0xFFD8342B), true)
        "₹800", "₹200" -> { drawRoundRect(if (face == "₹800") Color(0xFF8BC7A0) else Color(0xFFF2D58A), c - Offset(22 * u, 12 * u), Size(44 * u, 24 * u), CornerRadius(2 * u)); drawRoundRect(ink, c - Offset(22 * u, 12 * u), Size(44 * u, 24 * u), CornerRadius(2 * u), w); if (face == "₹800") for (i in 0..2) drawCircle(ink, 3 * u, c + Offset((i - 1) * 11 * u, 0f)) else drawCircle(ink, 3 * u, c) }
        "signed", "not signed" -> { bit.rewind(); bit.moveTo(c.x - 20 * u, c.y + 4 * u); bit.cubicTo(c.x - 10 * u, c.y - 22 * u, c.x - 8 * u, c.y + 16 * u, c.x + 2 * u, c.y - 4 * u); bit.cubicTo(c.x + 8 * u, c.y - 12 * u, c.x + 8 * u, c.y + 8 * u, c.x + 20 * u, c.y - 4 * u); drawPath(bit, TICK, style = w); drawLine(ink, c + Offset(-22 * u, 12 * u), c + Offset(22 * u, 12 * u), 1.6f * u); if (face == "not signed") no(c) }
        "acid" -> jar(Color(0xFFB9E34A), Color(0xFFB9C2C6)); "water" -> jar(Color(0xFF9FD8F2), Color(0xFFB9C2C6)); "yellow cap" -> jar(Color(0xFFE6E2D8), Color(0xFFF2C52B)); "white cap" -> jar(Color(0xFFE6E2D8), Color.White)
        else -> { drawRoundRect(Color(0xFF7CC0F2), c - Offset(16 * u, 16 * u), Size(32 * u, 32 * u), CornerRadius(8 * u)); drawRoundRect(ink, c - Offset(16 * u, 16 * u), Size(32 * u, 32 * u), CornerRadius(8 * u), w); when (face) { "paid app" -> for (i in 0..1) drawCircle(Color(0xFFF2C52B), 6 * u, c + Offset((i * 8 - 4) * u, 0f)); "free app" -> drawCircle(Color.White, 6 * u, c); "asks first" -> { drawCircle(ink, 2 * u, c + Offset(0f, 9 * u)); drawArc(ink, 180f, 230f, false, c - Offset(6 * u, 10 * u), Size(12 * u, 12 * u), style = w) }; else -> no(c) } } } }
private fun DrawScope.no(c: Offset) = drawLine(Color(0xFFC01F3A), c + Offset(-24f, 19f) * density, c + Offset(24f, -19f) * density, 4 * density, StrokeCap.Round)

/** Two rows of two cards, in the order given, as high as the place allows. */
@Composable internal fun FourCards(order: List<String>, modifier: Modifier, card: @Composable (String, Modifier) -> Unit) = Column(modifier.heightIn(max = 460.dp).fillMaxSize().padding(horizontal = 14.dp), Arrangement.spacedBy(12.dp)) { for (two in order.chunked(2)) Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(12.dp)) { for (f in two) card(f, Modifier.weight(1f).fillMaxHeight()) } }

/** The bunk: padded blue vinyl with buttons, a window ledge above. */
internal fun DrawScope.bunk() { val s = 60.dp.toPx(); var y = s * 1.7f; var odd = false; while (y < size.height) { var x = if (odd) s / 2 else 0f; while (x < size.width + s) { drawCircle(Color(0x22103A5C), 4.dp.toPx(), Offset(x, y)); drawCircle(Color(0x22FFFFFF), 2.dp.toPx(), Offset(x - 1.dp.toPx(), y - 1.dp.toPx())); x += s }; y += s * 0.62f; odd = !odd } }

/** The rule on the guard's own badge. */
@Composable internal fun RuleStrip(rule: Rule) { val g = LocalGround.current; Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp).background(g.go, RoundedCornerShape(10.dp)).heightIn(min = 56.dp).padding(horizontal = 12.dp, vertical = 7.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
    Canvas(Modifier.size(34.dp)) { val u = density; val c = center; drawCircle(Color(0xFFE8B53A), 14 * u, c + Offset(0f, 2 * u)); drawArc(Color(0xFF14304A), 180f, 180f, true, c - Offset(15 * u, 17 * u), Size(30 * u, 22 * u)); drawRect(Color(0xFFB3202C), c + Offset(-15 * u, -7 * u), Size(30 * u, 4 * u)); drawCircle(Color(0xFF14304A), 1.8f * u, c + Offset(-5 * u, 3 * u)); drawCircle(Color(0xFF14304A), 1.8f * u, c + Offset(5 * u, 3 * u)); drawLine(Color(0xFF6B2A1A), c + Offset(-6 * u, 9 * u), c + Offset(6 * u, 9 * u), 3 * u, StrokeCap.Round) }
    T(rule.say, sans(17.sp, g.goInk, FontWeight.SemiBold)) } }

/** Why a card need or need not be turned. */
internal fun cardWhy(rule: Rule, face: String): String { val b = rule.backs(face); val bad = b.firstOrNull { rule.broken(face, it) }; return if (bad != null) "“$face” could hide “$bad”: that 'breaks' the rule." else "Whatever is behind “$face”, it 'cannot' break the rule." }

/** Choose, turn, and see what was missed or wasted. Goes on when exactly the right cards were turned. */
@Composable internal fun CardAct(stage: Stage, rule: Rule, ask: String, go: String, first: Boolean = false, next: () -> Unit) { val order = remember { rule.faces.shuffled(stage.rng) }; var on by remember { mutableStateOf(setOf<String>()) }; var turned by remember { mutableIntStateOf(0) }; val run by rememberRun(if (turned > 0) turned else null, stage.still, 1300); val sound = LocalSounds.current; val must = remember { rule.must }
    val missed = must.firstOrNull { it !in on }; val waste = on.firstOrNull { it !in must }; val good = missed == null && waste == null; val shown = turned > 0 && run >= 1f; LaunchedEffect(shown, turned) { if (shown) if (good) sound.good() else sound.thud() }
    // One of the two that matter hides a rule breaker and the other does not: nobody can know before turning. A missed card turns itself over, and shows who got away.
    fun back(f: String) = rule.backs(f).let { b -> if (f == (missed ?: must[turned % 2])) b.first { rule.broken(f, it) } else if (f in must) b.first { !rule.broken(f, it) } else b[(f.length + turned) % 2] }
    Place(Rooms.coach, when { turned == 0 -> ask; !shown -> "Over they go."; good -> "Right: only these two could 'hide' a rule breaker."; missed != null -> "You left “$missed”. Behind it is “${back(missed)}”: that one 'got away'."; else -> cardWhy(rule, waste!!) }, when { turned == 0 -> if (first) "Each has its other half on the back." else ""; shown && good -> "Behind the other two, nothing can break it."; else -> "" }, high = 72, back = { bunk() },
        pad = { if (turned == 0) Go("Turn them", on.isNotEmpty()) { turned++ } else if (shown && good) Go(go) { next() } else Go("Choose again", shown) { on = emptySet(); turned = 0 } }) {
        Column(Modifier.fillMaxSize().padding(vertical = 8.dp), Arrangement.spacedBy(14.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) { RuleStrip(rule)
            FourCards(order, Modifier.weight(1f, false)) { f, m -> val i = on.indexOf(f); val mine = f in on; val late = turned > 0 && f == missed; val flip = if (turned == 0) 0f else if (mine) part(run, 0.1f * i, 0.1f * i + 0.4f) else if (late) part(run, 0.55f, 0.95f) else 0f
                FlipCard(f, back(f), flip, mine, turned == 0, if (turned == 0) (if (mine) Foot36("turn this one") else null) else if (shown && flip > 0f) whole(rule, f, back(f)) else null, m) { on = if (mine) on - f else on + f } } } } }

/** The same puzzle twice: which card of the train plays the part of this card about triangles? */
@Composable internal fun PairAct(stage: Stage, shapes: Rule, people: Rule, next: () -> Unit) { val asks = remember { listOf(shapes.bad to people.bad, shapes.good to people.good) }; var at by remember { mutableIntStateOf(0) }; var tapped by remember { mutableStateOf<String?>(null) }; val (from, to) = asks[at]; val right = tapped == to; val order = remember { people.faces.shuffled(stage.rng) }; val sound = LocalSounds.current
    Place(Rooms.coach, if (right) (if (at == 0) "Yes: both 'spoil' the 'then', so each could hide a breaker." else "Yes: both 'keep' the 'then', so nothing bad can hide there.") else "Which 'train card' plays the part of “$from”?", if (right) "" else if (tapped != null) "“$tapped” is the part of “${shapes.faces[people.faces.indexOf(tapped!!)]}”." else shapes.say, high = 72, back = { bunk() },
        pad = { Go(if (at == 0) "One more" else "Now you", right) { if (at == 0) { at = 1; tapped = null } else next() } }) {
        Column(Modifier.fillMaxSize().padding(vertical = 8.dp), Arrangement.spacedBy(14.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) { RuleStrip(people); FourCards(order, Modifier.weight(1f, false)) { f, m -> FlipCard(f, "", 0f, tapped == f, !right, if (right && f == to) Foot36("same as “$from”", true) else null, m) { tapped = f; if (f == to) sound.good() else sound.thud() } } } } }

@Composable internal fun MustTurn(stage: Stage) { var step by remember { mutableIntStateOf(0) }; val shapes = remember { Rules.of(Claim(Prop.WIDE, Prop.TWO)) }; val keep = Keepsake("To test 'if A, then B', look at the A cards and the not-B cards. The others cannot break it.", "breaker: A, not B", "No ticket, and age 9: those two could hide a rule breaker.")
    if (stage.depth <= 2) when (step) { 0 -> key(0) { CardAct(stage, Rules.TRAIN, "Which cards 'must' the guard turn, to check his rule?", "Now triangles", true) { step = 1 } }
        1 -> key(1) { CardAct(stage, shapes, "Same game. Each card: corners on one side, 'sides' on the other.", "Now you") { step = 2 } }
        else -> Question(stage, remember { Make.turn(Rules.SHAPES.filter { it.claim != shapes.claim }.random(stage.rng), stage.rng) }) { stage.done(keep) } }
    else when (step) { 0 -> key(0) { CardAct(stage, shapes, "Each card is a triangle, half of it on the back. Which 'must' you turn?", "Now a train") { step = 1 } }
        1 -> key(1) { CardAct(stage, Rules.TRAIN, "A train guard has a rule too. Which cards 'must' he turn?", "Compare them") { step = 2 } }
        2 -> PairAct(stage, shapes, Rules.TRAIN) { step = 3 }
        else -> Question(stage, remember { Make.turn(Rules.of(Claim(Prop.DIFF, Prop.SQUARE)), stage.rng) }) { stage.done(keep) } } }
