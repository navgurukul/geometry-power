package org.navgurukul.geometry.g07

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.LocalRoomy
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.QuietButton
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans

/** The station gate: concrete, graphite, amber lamps, and a yellow card with a slate back. */
private object Hall { val ground = Color(0xFFE4EAEC); val gate = Color(0xFF283238); val rim = Color(0xFF3F4D55); val card = Color(0xFFFFD35C); val cardLine = Color(0xFFC08A12); val back = Color(0xFF5E7F93); val lamp = Color(0xFFFFB02E); val go = Color(0xFF5BE0A0); val stop = Color(0xFFFF7A5C); val ink = Color(0xFF26343B); val glow = Color(0xFF0E6170) }
@Composable private fun HallRoom(say: String, under: String = "", hands: Dp = mainHigh(), pad: @Composable ColumnScope.() -> Unit, content: @Composable () -> Unit) = Table(say, under, Hall.ground, Hall.ink, Hall.glow, hands, pad, content)

private fun DrawScope.shape(path: Path, p: Plot, ps: List<P>, move: Move? = null): Path { path.rewind(); ps.forEachIndexed { i, q -> val o = p.at(move?.apply(q) ?: q); if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }; path.close(); return path }
/** The round hole in a cell: big in a square, smaller in a triangle. */
private fun Card.bore() = if (id == "6") 0.21 else 0.29
private fun Card.rim(): List<P> = if (id == "6") List(6) { P.polar(2.16, 60.0 * it) } else (size.let { kotlin.math.sqrt(it.toDouble()) } / 2 + 0.12).let { r -> listOf(P(-r, -r), P(r, -r), P(r, r), P(-r, r)) }

/**
 * The card on the gate. [holes] are punched, [plan] are the pale dots of the learner. With [way], the holes of the card pushed in that way are laid over it
 * as rings: a ring over yellow card is a traveller stopped.
 */
@Composable private fun PunchCard(card: Card, holes: Int, plan: Int, modifier: Modifier = Modifier, way: Int? = null, best: Int = 0, onCell: ((Int) -> Unit)? = null) { val path = remember { Path() }; var box by remember { mutableStateOf(IntSize.Zero) }; val dp = LocalDensity.current.density; val set = rememberGeo(); val r = card.rim().maxOf { it.x }; val still = LocalStill.current; val t = remember { Animatable(1f) }
    LaunchedEffect(way) { if (way != null && !still) { t.snapTo(0f); t.animateTo(1f, tween(420)) } else t.snapTo(1f) }
    fun plot(s: Size) = Plot.fit(Span(P(-r, -r), P(r, r)), s, 15 * dp)
    Box(modifier) { Canvas(Modifier.matchParentSize().onSizeChanged { box = it }.testTag("card").semantics { contentDescription = "Holes at " + Card.bits(holes).joinToString(", ") { card.name(it) } + (if (plan != 0) ". Dots at " + Card.bits(plan).joinToString(", ") { card.name(it) } else "") + (if (best != 0) ". Rings at " + Card.bits(best and holes.inv()).joinToString(", ") { card.name(it) } else "") }.finger(onDown = { at -> val go = onCell; if (go != null) { val q = plot(Size(box.width.toFloat(), box.height.toFloat())).back(at); val i = card.mids.indices.minBy { card.mids[it] far q }; if (card.mids[i] far q < 0.72) go(i) }; onCell != null })) {
            drawRoundRect(Hall.gate, cornerRadius = CornerRadius(18 * density)); drawRoundRect(Hall.rim, Offset(3 * density, 3 * density), Size(size.width - 6 * density, size.height - 6 * density), CornerRadius(15 * density), style = Stroke(2 * density)); val p = plot(size)
            for (k in listOf(Offset(12f, 12f), Offset(size.width / density - 12, 12f), Offset(12f, size.height / density - 12), Offset(size.width / density - 12, size.height / density - 12))) { drawCircle(Hall.rim, 4.5f * density, k * density); drawCircle(Hall.gate, 1.6f * density, k * density) }
            val body = shape(path, p, card.rim()); drawPath(body, Hall.card); drawPath(body, Hall.cardLine, style = Stroke(2 * density, join = StrokeJoin.Round)); for (c in card.cells) drawPath(shape(path, p, c), Hall.cardLine.copy(alpha = 0.45f), style = Stroke(1.1f * density))
            val b = p.px(card.bore())
            for (i in 0 until card.size) { val o = p.at(card.mids[i]); if (holes shr i and 1 == 1) { drawCircle(Hall.gate, b, o); drawCircle(Hall.cardLine, b, o, style = Stroke(2 * density)) }
                else if (plan shr i and 1 == 1) { drawCircle(Color.White.copy(alpha = 0.92f), b, o); drawCircle(Hall.ink, b, o, style = Stroke(2.4f * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5 * density, 4 * density)))) }
                if (best and holes.inv() shr i and 1 == 1) { drawCircle(Color.White, b, o); drawCircle(Hall.glow, b * 1.08f, o, style = Stroke(3.4f * density)); tickMark(o, b * 0.62f, Hall.glow) } }
            if (way != null) { val all = holes or plan; val m = card.ways[way]
                for (i in Card.bits(all)) { val s = p.at(card.mids[i]); val e = p.at(m.apply(card.mids[i])); val o = s + (e - s) * t.value; val ok = all shr card.goes(i, way) and 1 == 1; val tone = if (ok) Hall.go else Color(0xFFD23A1A)
                    drawCircle(Color.White, b * 0.98f, o, style = Stroke(7 * density)); drawCircle(if (ok) Hall.glow else tone, b * 0.98f, o, style = Stroke(4 * density)); if (t.value > 0.99f && !ok) crossMark(o, b * 0.62f, tone) } } }
        if (box != IntSize.Zero && onCell != null) { val p = plot(Size(box.width.toFloat(), box.height.toFloat())); for (i in 0 until card.size) QuietSpot("cell ${card.name(i).removePrefix("cell ")}", p.at(card.mids[i]), if (card.id == "6") 40.dp else 54.dp) { onCell(i) } } } }

/** The order and the travellers in one: a row for each face, a small card for each way in, and lamps when they have tried. */
@Composable private fun Travellers(card: Card, holes: Int, up: Int, down: Int, tried: Int, shown: Int?, modifier: Modifier = Modifier, order: Boolean = true, onTap: (Int) -> Unit) = Column(modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { val set = rememberGeo(); val path = remember { Path() }; val words = card.turns < 6 && LocalDensity.current.fontScale < 1.15f
    for (face in 0..1) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(3.dp), Alignment.CenterVertically) { val want = if (face == 0) up else down; val n = (0 until card.turns).count { val w = face * card.turns + it; w < tried && card.works(holes, w) }; val over = tried >= 2 * card.turns
        Canvas(Modifier.width(if (words) 104.dp else if (card.turns == 6) 62.dp else 72.dp).height(52.dp).semantics { contentDescription = (if (face == 0) "Face up: " else "Face down: ") + (if (order) "$want ways must work" else "") + (if (over) ", $n work" else "") }) { drawRoundRect(Hall.gate, cornerRadius = CornerRadius(12 * density)); val wide = words
            if (wide) { geo(set, if (face == 0) "face up" else "face down", Offset(size.width * 0.37f, center.y), sans(13.sp, Color(0xFFDCE6EA), FontWeight.SemiBold)) } else { val a = Offset(17 * density, center.y); val s = if (face == 0) -1f else 1f; drawLine(Color(0xFFDCE6EA), a - Offset(0f, 9 * density), a + Offset(0f, 9 * density), 2.6f * density, StrokeCap.Round); for (k in listOf(-1f, 1f)) drawLine(Color(0xFFDCE6EA), a + Offset(0f, s * 9 * density), a + Offset(k * 6 * density, s * 3 * density), 2.6f * density, StrokeCap.Round) }
            geo(set, if (order) "$want" else "?", Offset(size.width - 20 * density, center.y + 2 * density), display(27.sp, Hall.lamp)) }
        for (i in 0 until card.turns) { val w = face * card.turns + i; val ok = card.works(holes, w); val lit = w < tried
            Press({ if (lit) onTap(w) }, Modifier.weight(1f).height(52.dp).semantics { contentDescription = "way ${w + 1}" + if (lit) (if (ok) ", passes" else ", stopped") else "" }, color = if (shown == w) Color.White else Color(0xFFD3DCE0), shape = RoundedCornerShape(11.dp), border = if (shown == w) Hall.glow else Color(0xFFB9C6CC), borderWidth = if (shown == w) 2.5.dp else 1.dp, enabled = lit) {
                Canvas(Modifier.matchParentSize()) { val r = card.rim().maxOf { it.x } * 1.08; val side = kotlin.math.min(size.width, size.height) - 13 * density; val p = Plot(Rect(Offset(center.x - 2.5f * density - side / 2, center.y + 3.5f * density - side / 2), Size(side, side)), Span(P(-r, -r), P(r, r))); val m = card.ways[w]
                    val rim = shape(path, p, card.rim(), m); drawPath(rim, if (face == 0) Hall.card else Hall.back); drawPath(rim, if (face == 0) Hall.cardLine else Hall.ink, style = Stroke(1.2f * density)); for (h in Card.bits(holes)) drawCircle(Hall.gate, p.px(if (card.id == "6") 0.22 else 0.30), p.at(m.apply(card.mids[h])))
                    if (lit) { val o = Offset(size.width - 7.5f * density, 7.5f * density); drawCircle(Color.White, 8.5f * density, o); drawCircle(if (ok) Color(0xFF12805A) else Color(0xFFC23A18), 7.5f * density, o); if (ok) tickMark(o, 5 * density, Color.White) else crossMark(o, 5 * density, Color.White) } } } } } }

/** Six carriages, [w] by [h], one for each card, with people in it when the card worked. */
private fun DrawScope.carriages(filled: List<Boolean>, x0: Float, y0: Float, w: Float, h: Float, g: Float) { val u = h / 27
    for (i in 0 until Shift.CARDS) { val x = x0 + i * (w + g); val f = filled.getOrNull(i); drawRoundRect(if (f == null) Color(0xFFC3CED3) else Color(0xFF1E7F8E), Offset(x, y0), Size(w, h), CornerRadius(7 * u)); val y = y0 + h * 0.16f; drawRoundRect(if (f == true) Color(0xFFFFE9B0) else if (f == false) Color(0xFF0F4954) else Color(0xFFDCE4E7), Offset(x + 5 * u, y), Size(w - 10 * u, h * 0.5f), CornerRadius(3 * u))
        if (f == true) for (k in 0..2) { val o = Offset(x + w * (0.27f + 0.23f * k), y + h * 0.27f); drawCircle(Hall.ink, h * 0.105f, o); drawArc(Hall.ink, 180f, 180f, true, o + Offset(-h * 0.17f, h * 0.10f), Size(h * 0.34f, h * 0.26f)) }
        for (k in listOf(0.25f, 0.75f)) drawCircle(Hall.ink, 4 * u, Offset(x + w * k, y0 + h + u)) } }
private fun told(filled: List<Boolean>) = "${filled.count { it }} carriages with people, ${filled.count { !it }} empty, ${Shift.CARDS - filled.size} still open"
@Composable private fun Train(filled: List<Boolean>, modifier: Modifier = Modifier) = Canvas(modifier.fillMaxWidth().semantics { contentDescription = "The train: " + told(filled) }) { val g = 4 * density
    drawLine(Color(0xFF8C9AA1), Offset(0f, size.height - density), Offset(size.width, size.height - density), 2 * density); carriages(filled, 0f, 0f, (size.width - g * (Shift.CARDS - 1)) / Shift.CARDS, size.height - 7 * density, g) }

/** The sky down to the water line, which lies at 0.56 of the height. */
private val DUSK = androidx.compose.ui.graphics.Brush.verticalGradient(0f to Color(0xFF2B4A63), 0.56f to Color(0xFFF2A66B))
/** The same train at dusk, crossing a bridge over still water: the picture below the water line is the picture above it, flipped over that line. */
@Composable private fun Leaving(filled: List<Boolean>, modifier: Modifier = Modifier) { val t = remember { Animatable(0f) }; val still = LocalStill.current; val path = remember { Path() }; val clip = remember { Path() }; LaunchedEffect(Unit) { if (still) t.snapTo(1f) else t.animateTo(1f, tween(2200)) }
    Canvas(modifier.fillMaxWidth().semantics { contentDescription = "At dusk the train crosses a bridge: " + told(filled) + ". The water shows it upside down." }) { val d = density; val water = size.height * 0.56f; val round = CornerRadius(18 * d); clip.rewind(); clip.apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, 0f, size.width, size.height, round)) }
        fun above() { drawRect(DUSK, Offset.Zero, Size(size.width, water)); drawCircle(Color(0xFFFFE3A6), 21 * d, Offset(size.width * 0.74f, water * 0.44f))
            for ((k, tone) in listOf(Color(0xFF8A6A78), Color(0xFF5D5570)).withIndex()) { path.rewind(); path.moveTo(0f, water); val top = water * (0.52f + 0.15f * k); val step = size.width / 4; for (i in 0..4) { val x = i * step; if (i == 0) path.lineTo(0f, top + 14 * d * k) else path.quadraticTo(x - step / 2, top - (if ((i + k) % 2 == 0) 26 else -6) * d, x, top + 8 * d) }; path.lineTo(size.width, water); path.close(); drawPath(path, tone) }
            val g = 3 * d; val w = (size.width - 24 * d - g * 5) / 6; val h = w * 0.55f; val deck = water - 40 * d; carriages(filled, 12 * d - (1 - t.value) * size.width, deck - h - 5 * d, w, h, g)
            drawRect(Hall.ink, Offset(0f, deck), Size(size.width, 6 * d)); val span = size.width / 5; for (i in 0..5) { drawRect(Hall.ink, Offset(i * span - 5 * d, deck), Size(10 * d, water - deck)) }; for (i in 0 until 5) drawArc(Hall.ink, 180f, 180f, false, Offset(i * span + 5 * d, deck + 7 * d), Size(span - 10 * d, 44 * d), style = Stroke(4 * d)) }
        clipPath(clip) { clipRect(0f, 0f, size.width, water) { above() }; clipRect(0f, water, size.width, size.height) { scale(1f, -1f, Offset(size.width / 2, water)) { above() }; drawRect(Color(0xFF16384C).copy(alpha = 0.52f), Offset(0f, water), Size(size.width, size.height - water)); for (i in 0..4) { val y = water + (12 + 21 * i) * d; drawLine(Color.White.copy(alpha = 0.16f), Offset(size.width * (0.08f + 0.17f * ((i * 3) % 5)), y), Offset(size.width * (0.24f + 0.17f * ((i * 3) % 5)), y), 1.6f * d, StrokeCap.Round) } }; drawLine(Color.White.copy(alpha = 0.55f), Offset(0f, water), Offset(size.width, water), 1.4f * d) } } }

private fun order(card: Card, up: Int, down: Int) = "Make a card that works '$up' ${if (up == 1) "way" else "ways"} face up and '$down' face down."
/** What came out, in words. */
private fun came(card: Card, m: Int) = "${card.up(m)} up, ${card.down(m)} down"

private enum class Now { PLAN, RUN, SHOWN, STAMPED }
/** "Any way up": punch cards for a station gate until the train goes. */
@Composable internal fun GateGame(stage: Stage) { val shift = remember { Shift(stage.rng, Shift.startAt(stage.level())) }; var n by remember { mutableIntStateOf(0) }; var end by remember { mutableStateOf(false) }
    fun next(won: Boolean) { shift.settle(won); n++; if (shift.over) end = true }
    if (end) HallRoom(if (shift.filled.size >= Shift.CARDS) "The train leaves." else "You go home early. The train waits for more cards.", "Down is always 0, or the same as up.", pad = { if (shift.filled.size >= Shift.CARDS) QuietButton("Another train", { shift.again(); n++; end = false }); MainButton("Done", { stage.done(Keepsake("A card that works once face down works face down in every way it works face up.", "down = 0 or down = up", "4 up, 2 down: no such card.")) }) }) { Leaving(shift.filled.toList(), Modifier.tall(300, 1.25f)) }
    else key(n) { if (shift.step == 7) YourOrder(stage, shift, ::next) { end = true } else Order(stage, shift, ::next) { end = true } } }

@Composable private fun Order(stage: Stage, shift: Shift, onNext: (Boolean) -> Unit, onStop: () -> Unit) { val b = shift.board; val card = b.card; var plan by remember { mutableIntStateOf(0) }; var now by remember { mutableStateOf(Now.PLAN) }; var tried by remember { mutableIntStateOf(0) }; var way by remember { mutableStateOf<Int?>(null) }; var best by remember { mutableIntStateOf(0) }; val sound = LocalSounds.current; val buzz = rememberBuzz(); val still = LocalStill.current; val left = b.punches - Integer.bitCount(plan); val all = b.holes or plan; val stamps = shift.step >= 4
    LaunchedEffect(Unit) { stage.asked() }
    val won = if (now == Now.STAMPED) !b.possible else shift.judge(plan)
    fun open() { now = Now.RUN; if (b.possible) { val p = FewestMore(b); stage.answered(p, p.said(plan), correct = shift.judge(plan), guess = if (b.short == 1) 0.08 else 0.02, stage = 2) } else stage.answered(CanItBe(b), "can be", guess = 0.5, stage = 3) }
    fun stamp() { now = Now.STAMPED; sound.thud(); stage.answered(CanItBe(b), "no such card", guess = 0.5, stage = 3); if (b.possible) best = b.best!!.cards[0] }
    LaunchedEffect(now) { if (now == Now.RUN) { for (i in 0 until 2 * card.turns) { way = i; if (!still) delay(560); tried = i + 1; if (card.works(all, i)) sound.pop() else sound.thud() }; way = (0 until 2 * card.turns).firstOrNull { !card.works(all, it) && !won }; now = Now.SHOWN; if (won) sound.good() } }
    val say = when (now) { Now.PLAN -> order(card, b.up, b.down); Now.RUN -> "They push it in every way."
        Now.STAMPED -> if (won) "Right: 'no such card'. Down is always 0, or the same as up." .let { if (card.can(b.up, b.up)) it else "Right: 'no such card'. On this card, turns never give ${b.up}." } else "There is one: the rings show it."
        Now.SHOWN -> if (won) "It works: ${came(card, all)}. They are on the train." else if (!b.possible) "This one gives ${came(card, all)}, and no card gives ${b.up} up, ${b.down} down." else if (best != 0) "The rings show a card that does it." else "This one gives ${came(card, all)}, but the order was ${b.up} up, ${b.down} down." }
    val under = when (now) { Now.PLAN -> if (left > 0) "Punch $left more ${if (left == 1) "hole" else "holes"}." else "All punched: open the gate."; Now.SHOWN -> if (won || best != 0) "" else "Tap a traveller to see what stopped them."; Now.STAMPED -> if (won) "" else "It needs ${b.short} more ${if (b.short == 1) "hole" else "holes"}."; else -> "" }
    HallRoom(say, under, pad = { when (now) {
        Now.PLAN -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { if (stamps) QuietButton("No such card", { stamp() }) else if (shift.filled.isNotEmpty()) QuietButton("Stop here", onStop); if (!stamps || left == 0) MainButton(if (stamps || shift.filled.isNotEmpty()) "Open it" else "Open the gate", { open() }, enabled = left == 0) else QuietButton("Stop here", onStop) }
        Now.RUN -> {}
        else -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { if (!won && b.possible && best == 0) QuietButton("Show me one", { best = b.best!!.cards.maxBy { Integer.bitCount(it and plan) }; way = null }); MainButton(if (shift.filled.size + 1 < Shift.CARDS) "Next" else if (!won && b.possible && best == 0) "Send it" else "Send the train", { onNext(won) }) } } }) {
        Train(shift.filled.toList(), Modifier.height(34.dp))
        PunchCard(card, b.holes, plan, Modifier.square(if (LocalRoomy.current < 0.9f) 264.dp else if (LocalDensity.current.fontScale > 1.15f) 296.dp else 330.dp, 1.05f), way = way, best = best, onCell = if (now == Now.PLAN) { i -> if (b.holes shr i and 1 == 0) { if (plan shr i and 1 == 1) { plan = plan xor (1 shl i); buzz() } else if (left > 0) { plan = plan or (1 shl i); buzz() } } } else null)
        Travellers(card, all, b.up, b.down, if (now == Now.PLAN || now == Now.STAMPED) 0 else tried, way) { way = it; best = 0 } } }

/** Step 7: the learner orders, Ella punches, and sometimes she is wrong. */
@Composable private fun YourOrder(stage: Stage, shift: Shift, onNext: (Boolean) -> Unit, onStop: () -> Unit) { var up by remember { mutableIntStateOf(2) }; var down by remember { mutableIntStateOf(0) }; var card by remember { mutableStateOf<EllaCard?>(null) }; var said by remember { mutableStateOf<Boolean?>(null) }; var way by remember { mutableStateOf<Int?>(null) }; var tried by remember { mutableIntStateOf(0) }; val sound = LocalSounds.current; val still = LocalStill.current; val c = card; val four = Card.FOUR; val won = said != null && said == c?.fine
    LaunchedEffect(said) { if (said != null && c?.holes != null) { for (i in 0..7) { way = i; if (!still) delay(420); tried = i + 1; if (four.works(c.holes, i)) sound.pop() else sound.thud() }; way = null } }
    fun judge(ok: Boolean) { said = ok; val p = CheckElla(c!!); stage.answered(p, if (ok) "let it through" else "stop it", guess = 0.5, stage = 3) }
    val say = when { c == null -> "Now you give Ella an order. She punches it, and she makes mistakes."; said == null && c.holes == null -> "Ella says there is 'no such card' for $up up, $down down. Is she right?"; said == null -> "Ella's card for $up up, $down down: is it right?"
        c.holes == null -> if (c.fine) "She is right: nobody can make that card." else "There is such a card: down may be 0, or the same as up."; tried < 8 -> "They push it in every way."; c.fine -> "It gives ${came(four, c.holes)}: just what you ordered."; else -> "It gives ${came(four, c.holes)}, but you ordered $up up, $down down." }
    HallRoom(say, if (c != null && said == null && c.holes != null) "Turn it over in your mind first." else if (said != null && (c?.holes == null || tried == 8)) (if (won) "You saw it." else if (c?.fine == true) "This one was good." else "This one slipped past you.") else "", pad = {
        if (c == null) MainButton("Punch it, Ella", { card = shift.order(up, down); stage.asked() }) else if (said == null) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { QuietButton("Stop it", { judge(false) }); QuietButton("Let it through", { judge(true) }) }
        else if (c.holes == null || tried == 8) Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { if (shift.filled.size + 1 < Shift.CARDS) QuietButton("Stop here", onStop); MainButton(if (shift.filled.size + 1 >= Shift.CARDS) "Send the train" else "Next", { onNext(won) }) } }) {
        Train(shift.filled.toList(), Modifier.height(34.dp))
        if (c == null) { val set = rememberGeo(); for (face in 0..1) { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { T(if (face == 0) "Ways face up" else "Ways face down", sans(17.sp, Hall.ink, FontWeight.SemiBold)); Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { for (v in (if (face == 0) 1..4 else 0..4)) { val on = v == (if (face == 0) up else down); Press({ if (face == 0) up = v else down = v }, Modifier.weight(1f).height(60.dp).semantics { contentDescription = (if (face == 0) "up $v" else "down $v") + if (on) ", chosen" else "" }, color = if (on) Hall.gate else Color.White, shape = RoundedCornerShape(14.dp), border = if (on) Hall.lamp else Ella.edge, borderWidth = if (on) 2.5.dp else 1.dp) { T("$v", display(27.sp, if (on) Hall.lamp else Hall.ink)) } } } } } }
        else if (c.holes == null) { val set = rememberGeo(); Canvas(Modifier.fillMaxWidth().tall(210).semantics { contentDescription = "Ella's slip: no such card" }) { drawRoundRect(Hall.gate, cornerRadius = CornerRadius(18 * density)); drawRoundRect(Color.White, Offset(30 * density, 34 * density), Size(size.width - 60 * density, size.height - 68 * density), CornerRadius(8 * density)); drawRoundRect(Color(0xFFC23A18), Offset(46 * density, 50 * density), Size(size.width - 92 * density, size.height - 100 * density), CornerRadius(8 * density), style = Stroke(3 * density)); geo(set, "No such card", center, display(28.sp, Color(0xFFC23A18))) } }
        else { PunchCard(four, c.holes, 0, Modifier.square(300.dp, 1.05f), way = way); Travellers(four, c.holes, up, down, tried, way) { way = it } } } }

/** One card and one order: how few punches will do? The learner makes them. */
@Composable internal fun CardAsk(stage: Stage, p: FewestMore, button: String, after: () -> Unit) { val b = p.board; val card = b.card; var plan by remember(p) { mutableIntStateOf(0) }; var tried by remember(p) { mutableIntStateOf(0) }; var way by remember(p) { mutableStateOf<Int?>(null) }; var open by remember(p) { mutableStateOf(false) }; var best by remember(p) { mutableIntStateOf(0) }; val sound = LocalSounds.current; val buzz = rememberBuzz(); val still = LocalStill.current; val all = b.holes or plan; val given = p.said(plan); val ok = given == p.answer; val end = tried >= 2 * card.turns; val meets = b.meets(all)
    LaunchedEffect(open) { if (open) { for (i in 0 until 2 * card.turns) { way = i; if (!still) delay(400); tried = i + 1; if (card.works(all, i)) sound.pop() else sound.thud() }; if (ok) { sound.good(); way = null } else { way = if (meets) null else (0 until 2 * card.turns).firstOrNull { !card.works(all, it) }; } } }
    val more = Integer.bitCount(plan)
    HallRoom(if (!open) order(card, b.up, b.down) else if (!end) "They push it in every way." else if (ok) "It works, with just $more more ${if (more == 1) "hole" else "holes"}." else if (best != 0) "The rings show it: ${b.short} more ${if (b.short == 1) "hole" else "holes"}." else if (meets) "It works, but ${b.short} more ${if (b.short == 1) "hole" else "holes"} would have done." else "This one gives ${came(card, all)}.", if (!open) "Tap to punch as few holes as you can." else if (end && !ok && best == 0) "The order was ${b.up} up, ${b.down} down." else "",
        pad = { if (!open) MainButton("Open the gate", { open = true; stage.answered(p, given, guess = 0.02, look = null, stage = 2) }, enabled = plan != 0) else if (end) Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { if (!ok && best == 0) QuietButton("Show me one", { best = b.best!!.cards.maxBy { Integer.bitCount(it and plan) }; way = null }); MainButton(button, after) } }) {
        PunchCard(card, b.holes, plan, Modifier.square(340.dp, 1.05f), way = way, best = best, onCell = if (!open) { i -> if (b.holes shr i and 1 == 0) { plan = plan xor (1 shl i); buzz() } } else null); Travellers(card, all, b.up, b.down, tried, way) { way = it; best = 0 } } }
