package org.navgurukul.geometry.g23

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans

// Three doorsteps: every neighbour wants a kolam, all stencils must be used, and nothing shows until the sun is up.

internal val NEIGHBOURS = listOf("Meena", "Karim", "Rosa")
private val WALLS = listOf(Color(0xFF2E8C84), Color(0xFFC98A1B), Color(0xFFB8467A))

/** Why the stencils [a] and [b] do not draw what [w] asks for; null when they do. */
internal fun fault(w: Want, a: Stencil, b: Stencil): String? { if (w.kind in drawn(a, b)) return null; val u = a.step; val v = b.step
    if (a.shows == Stencil.Shows.ACROSS) { if (a.mid2 != b.mid2) return "The two lines have 'different middles': ${halves(a.mid2)} and ${halves(b.mid2)}."; if (u cross v == 0) return "Both lines run the 'same way'."
        return if (u.sq != v.sq && w != Want.RHOMBUS) "Corner to corner is ${u.long} one way and ${v.long} the other: 'not equal'." else "The two lines cross at '${degrees(u, v).let { d -> if (corner(u, v) > 90) degrees(u, -v) else d }}', not square-on." }
    if (u cross v == 0) return "Both steps run the 'same way': there is no shape at all."; return if (u dot v != 0 && w != Want.RHOMBUS) "This corner is '${degrees(u, v)}', not square." else "The sides are '${u.long}' and '${v.long}': not equal." }

/** What a player holds: [plan] says which stencils lie at each door. */
internal data class Deal(val street: Street, val plan: List<List<Int>> = street.wants.map { emptyList() }, val held: Int? = null) { val full get() = plan.all { it.size == 2 }; val free get() = street.stencils.indices.filter { i -> plan.none { i in it } }; val sets get() = plan.map { it.toSet() }
    fun take(i: Int) = if (i in free) copy(held = if (held == i) null else i) else copy(plan = plan.map { it - i }, held = i)
    /** Puts the held stencil down at [door]; a full door gives its older one back. */
    fun put(door: Int): Deal { val h = held ?: return this; return copy(plan = plan.mapIndexed { d, p -> if (d == door) (if (p.size == 2) p.drop(1) else p) + h else p - h }, held = null) }
    fun fault(door: Int) = plan[door].let { (a, b) -> fault(street.wants[door], street.stencils[a], street.stencils[b]) }
    /** Whether the doors that are right now can stay as they are while the others are still served. */
    fun open(): Boolean { val good = street.wants.indices.filter { fault(it) == null }; return street.ways().any { w -> good.all { d -> w.indices.any { e -> street.wants[e] == street.wants[d] && w[e] == sets[d] } } } } }

private enum class Turn { NIGHT, DAY, SET }
private const val STREETS = 3; private const val SUNS = 3

@Composable internal fun ThreeDoorsteps(stage: Stage) { val t = Hue.street; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val light = rememberEase()
    var level by remember { mutableIntStateOf((1 + stage.level() * 5).toInt().coerceIn(1, 5)) }; var no by remember { mutableIntStateOf(1) }; var deal by remember { mutableStateOf(Deal(Street.make(level, stage.rng))) }; var suns by remember { mutableIntStateOf(0) }; var won by remember { mutableIntStateOf(0) }; var helps by remember { mutableIntStateOf(0) }; var turn by remember { mutableStateOf(Turn.NIGHT) }; var told by remember { mutableStateOf(false) }; var last by remember { mutableStateOf(Street.KNOWN) }; var pushes by remember { mutableIntStateOf(0) }
    val s = deal.street; val hints = if (s.level == 5) listOf("First find lines with the 'same middle': add the ends, then halve.", "Equal lines make a rectangle. Square-on lines make a rhombus. Both make a square.") else listOf("Square-on: 'across × across + up × up' is 0.", "Serve the square first. Do its two steps leave enough for the others?")
    fun rise() { suns++; val ok = s.works(deal.sets); if (suns == 1) stage.answered(StreetQ(s), s.say(deal.sets), ok, hints = helps, guess = s.luck, stage = 3); turn = Turn.DAY; light.go(1.0, 1500) { if (ok) sounds.good() else sounds.thud() } }
    fun next() { val clean = suns == 1 && !told; if (clean) won++; if (no == STREETS) { if (level >= 4 && won >= 2) { turn = Turn.SET; light.go(0.0, 500); last = s; deal = Deal(Street.broken(stage.rng)) } else stage.done(kept(s)); return }; no++; if (clean) level = (level + 1).coerceAtMost(5) else if (told) level = (level - 1).coerceAtLeast(1); deal = Deal(Street.make(level, stage.rng)); suns = 0; helps = 0; told = false; turn = Turn.NIGHT; light.go(0.0, 500); stage.asked() }
    val ok = turn == Turn.DAY && s.works(deal.sets); val bad = if (turn == Turn.DAY) s.wants.indices.firstOrNull { deal.fault(it) != null } else null; val ways = if (turn == Turn.SET) remember(s) { s.ways().size } else 0
    val say = when { turn == Turn.SET -> if (ways == 0) "This street 'cannot be won'. Tap the stencil that spoils it, and mend its step." else "You mended the street: now it can be 'won'."; told -> "The sun is too high now. This is how it could be done."; ok -> (if (s.wants.size == 2) "Both" else "All ${s.wants.size}") + " doors are happy" + if (suns == 1) ", 'at first light'." else "."
        bad != null -> "${NEIGHBOURS[bad]} asked for ${s.wants[bad].a}. ${deal.fault(bad)}"
        helps > 0 -> hints[helps - 1]
        deal.held != null -> "Which door gets '${s.stencils[deal.held!!].text}'?"; deal.full -> "Every door has two. Check in your mind, then let the 'sun' rise."
        else -> when (s.level) { 3 -> "These stencils give 'two addresses': find the step first. Two for each door."; 5 -> "These lines run from 'corner to corner'. Two for each door."; else -> "A stencil draws two sides: its step 'there and back'. Give each door 'two' stencils." } }
    val under = when { turn == Turn.SET -> if (ways == 0) "One square, one rectangle, one rhombus." else if (ways == 1) "Just '1 way' works: a fair, hard street." else "'$ways ways' work."; told || ok -> ""
        bad != null -> if (!deal.open()) "And one door has stencils that another door 'needs'." else "Which stencil should 'move'?"; deal.held == null && !deal.full && helps == 0 -> "Street $no of $STREETS"; else -> "" }
    Yard(t, say, under, light.f, low = 66, pad = { when { turn == Turn.SET -> { Arrows(t, "Step", on = deal.held != null) { d -> val i = deal.held!!; val st = s.stencils[i].step + d; if (!st.still && abs(st.x) <= 6 && abs(st.y) <= 6) { pushes++; deal = deal.copy(street = s.copy(stencils = s.stencils.mapIndexed { k, x -> if (k == i) Stencil.of(st) else x })); buzz(); if (ways == 0 && deal.street.ways().isNotEmpty()) sounds.good() } }; Go(t, if (ways == 0 && pushes >= 8) "Leave it" else "Done", on = ways > 0 || pushes >= 8) { stage.done(kept(last)) } }
        turn == Turn.NIGHT -> Line { if (helps < hints.size) Card(t, if (helps == 0) "Hint" else "More", size = 17) { helps++; sounds.pop() }; Go(t, "Let the sun rise", on = deal.full && !light.busy) { rise() } }
        ok || told -> Go(t, if (no < STREETS) "Next street" else if (level >= 4 && won + (if (suns == 1 && !told) 1 else 0) >= 2) "Set a street" else "Done", on = !light.busy) { next() }
        else -> Line { if (suns >= SUNS) Card(t, "Show me", size = 17) { val w = s.ways()[0]; deal = Deal(s, w.map { it.toList() }); told = true }; Go(t, "Change it", on = !light.busy) { turn = Turn.NIGHT; light.go(0.0, 500) } } } }) { area -> val dawn = light.f
        Column(Modifier.fillMaxSize().padding(horizontal = 12.dp).semantics { this[Shown] = Seen(turn.name, { Offset.Zero }, deal, s) }.testTag("scene"), Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally)) { for (d in s.wants.indices) Door(t, d, s.wants[d], deal, dawn, turn == Turn.DAY, turn == Turn.NIGHT, Modifier.weight(1f, fill = true).fillMaxHeight(), onDoor = { if (deal.held != null && turn == Turn.NIGHT) { deal = deal.put(d); sounds.pop(); buzz() } }, onTake = { if (turn == Turn.NIGHT) deal = deal.take(it) }) }
            val rows = s.stencils.indices.chunked(if (s.stencils.size == 4) 2 else 3); if (turn != Turn.DAY || dawn < 0.5f) Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { for (r in rows) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(9.dp)) { for (i in r) StencilCard(t, s.stencils[i], held = deal.held == i, away = i !in deal.free, Modifier.weight(1f)) { deal = deal.take(i); sounds.pop() } } } } } }
/** What to keep from [s]: its own first door, as it can be served. */
internal fun kept(s: Street): Keepsake { val (a, b) = s.ways()[0][0].toList().map { s.stencils[it] }; val what = s.wants[0].a
    return if (s.level == 5) Keepsake("Two lines from corner to corner tell the shape: same middle, then equal, then square-on.", "(x₁ + x₂) ÷ 2, (y₁ + y₂) ÷ 2", "${a.text} and ${b.text}: $what about ${halves(a.mid2)}") else Keepsake("Two steps, there and back, are enough to know the shape, even in the dark.", "a × p + b × q = 0, and equal lengths", "${a.step} and ${b.step}: $what") }

/** A brass plate with holes: what the stencil draws is only told, never shown. */
@Composable private fun StencilCard(t: Tone, s: Stencil, held: Boolean, away: Boolean, modifier: Modifier, onTap: () -> Unit) = Press(onTap, modifier.height(58.dp).semantics { contentDescription = "Stencil ${s.text}" }, color = if (held) Hue.turmeric else if (away) Color(0x18FFFFFF) else Hue.brass, shape = RoundedCornerShape(9.dp), border = if (held) Color.White else if (away) Color(0x33FFFFFF) else Color(0xFFF6D58A), borderWidth = 2.dp, enabled = !away) {
    Box(Modifier.fillMaxSize(), Alignment.Center) { if (!away) { Canvas(Modifier.fillMaxSize()) { val r = 2.2.dp.toPx(); for (x in listOf(8.dp.toPx(), size.width - 8.dp.toPx())) for (y in listOf(8.dp.toPx(), size.height - 8.dp.toPx())) drawCircle(Color(0xFF5B3A10), r, Offset(x, y)) }
        Geo(if (s.shows == Stencil.Shows.STEP) s.text else "${s.from}\n${if (s.shows == Stencil.Shows.ACROSS) "↔" else "to"} ${s.to}", style = sans(if (s.shows == Stencil.Shows.STEP) 20.sp else 15.sp, Color(0xFF2B1A1F), FontWeight.Bold, TextAlign.Center)) } } }

/** One neighbour: a door in a coloured wall, and the swept step before it. By night the stencils lie on the step; by day the kolam does. */
@Composable private fun Door(t: Tone, d: Int, w: Want, deal: Deal, dawn: Float, day: Boolean, armed: Boolean, modifier: Modifier, onDoor: () -> Unit, onTake: (Int) -> Unit) { val two = deal.plan[d]; val dens = androidx.compose.ui.platform.LocalDensity.current.fontScale; val s = deal.street; val fine = day && deal.fault(d) == null
    Press(onDoor, modifier.semantics(mergeDescendants = false) { contentDescription = "${NEIGHBOURS[d]}: ${w.kind.say}" }, color = Color.Transparent, shape = RoundedCornerShape(12.dp), border = if (deal.held != null && armed) t.glow else null, borderWidth = 2.dp) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().weight(0.4f)) { Canvas(Modifier.fillMaxSize()) { front(WALLS[d], dawn, if (day) (if (fine) 1 else -1) else 0) } }
            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) { Geo(NEIGHBOURS[d], style = sans(14.sp, t.soft, FontWeight.SemiBold, TextAlign.Center)); Geo(w.kind.say, style = sans(17.sp, t.glow, FontWeight.Bold, TextAlign.Center)) }
            Box(Modifier.fillMaxWidth().weight(0.6f)) { Canvas(Modifier.fillMaxSize()) { val r = CornerRadius(10.dp.toPx()); drawRoundRect(androidx.compose.ui.graphics.lerp(Color(0xFF17112B), Color(0xFF6E3524), dawn), cornerRadius = r); drawRoundRect(Color.White.copy(alpha = 0.16f), cornerRadius = r, style = Stroke(1.5.dp.toPx())); if (day && two.size == 2) clipRect { shape(s.stencils[two[0]], s.stencils[two[1]], fine, dawn, t, 40.dp.toPx() * dens) } }
                if (day && dawn >= 0.4f && two.size == 2) Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) { for (i in two) Geo("${s.stencils[i].step}", style = sans(14.sp, Color.White.copy(alpha = 0.92f * dawn), FontWeight.SemiBold, TextAlign.Center)) }
                if (!day || dawn < 0.4f) Column(Modifier.fillMaxSize().padding(5.dp), Arrangement.spacedBy(5.dp, Alignment.CenterVertically)) { for (i in two) { val x = s.stencils[i]; Press({ onTake(i) }, Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(min = 48.dp).semantics { contentDescription = "Take back ${x.text}" }, color = Hue.brass, shape = RoundedCornerShape(7.dp), border = Color(0xFFF6D58A), borderWidth = 1.5.dp, enabled = !day) { Geo(if (x.shows == Stencil.Shows.STEP) x.text else "${x.from}\n${x.to}", Modifier.padding(2.dp), sans(if (x.shows == Stencil.Shows.STEP) 17.sp else 14.sp, Color(0xFF2B1A1F), FontWeight.Bold, TextAlign.Center)) } } } } } } }
/** The front of a house: wall, arch, door leaves, and a lamp that is lit while it is dark. [how]: 1 pleased, −1 not. */
private fun DrawScope.front(wall: Color, dawn: Float, how: Int) { val dim = 0.55f + 0.45f * dawn; fun c(x: Color) = androidx.compose.ui.graphics.lerp(Color(0xFF120C22), x, dim)
    drawRoundRect(c(wall), cornerRadius = CornerRadius(10.dp.toPx())); val w = size.width * 0.5f; val l = (size.width - w) / 2; val top = size.height * 0.2f; fun arch(g: Float) = Path().apply { moveTo(l - g, size.height); lineTo(l - g, top + w * 0.42f); cubicTo(l - g, top + w * 0.1f - g, l + w * 0.36f, top - g, l + w / 2, top - w * 0.12f - g); cubicTo(l + w * 0.64f, top - g, l + w + g, top + w * 0.1f - g, l + w + g, top + w * 0.42f); lineTo(l + w + g, size.height); close() }
    drawPath(arch(5.dp.toPx()), c(Color(0xFFF4E3C1))); drawPath(arch(0f), c(Color(0xFF6B3A1E))); drawLine(c(Color(0xFF3A1D0E)), Offset(size.width / 2, top), Offset(size.width / 2, size.height), 2.dp.toPx()); for (k in 0..2) for (x in listOf(0.27f, 0.73f)) drawCircle(c(Hue.brass), 2.dp.toPx(), Offset(l + w * x, top + w * 0.5f + k * (size.height - top - w * 0.5f) / 3))
    for (x in listOf(size.width * 0.12f, size.width * 0.88f)) { val y = size.height * 0.55f; if (dawn < 1) drawCircle(Brush.radialGradient(listOf(Color(0xFFFFC46B).copy(alpha = 0.7f * (1 - dawn)), Color.Transparent), Offset(x, y), 16.dp.toPx()), 16.dp.toPx(), Offset(x, y)); drawCircle(Color(0xFFFFE3A1).copy(alpha = 1 - 0.7f * dawn), 2.6.dp.toPx(), Offset(x, y)) }
    if (how != 0 && dawn > 0.8f) { val r = 11.dp.toPx(); val o = Offset(size.width - r - 4.dp.toPx(), r + 4.dp.toPx()); drawCircle(if (how > 0) Color(0xFF2F7A1E) else Color(0xFFB3301C), r, o); drawCircle(Color.White, r, o, style = Stroke(1.6.dp.toPx())); val p = Path(); if (how > 0) { p.moveTo(o.x - r * 0.45f, o.y); p.lineTo(o.x - r * 0.1f, o.y + r * 0.38f); p.lineTo(o.x + r * 0.5f, o.y - r * 0.36f) } else { p.moveTo(o.x - r * 0.4f, o.y - r * 0.4f); p.lineTo(o.x + r * 0.4f, o.y + r * 0.4f); p.moveTo(o.x + r * 0.4f, o.y - r * 0.4f); p.lineTo(o.x - r * 0.4f, o.y + r * 0.4f) }; drawPath(p, Color.White, style = Stroke(2.6.dp.toPx())) } }
/** What two stencils really draw, as large as the step allows. */
private fun DrawScope.shape(a: Stencil, b: Stencil, fine: Boolean, dawn: Float, t: Tone, low: Float) { val q = outline(a, b).map { it.p }; val pad = 17.dp.toPx(); val p = Plot.fit(Span.of(q), Size(size.width, size.height - low), pad); val k = ((dawn - 0.45f) / 0.55f).coerceIn(0f, 1f); if (k <= 0) return; val flat = a.step cross b.step == 0
    if (a.shows == Stencil.Shows.ACROSS) { flour(p, a.from.p, a.to.p, t.line, k, 3.dp, grains = false); flour(p, b.from.p, b.to.p, t.line, k, 3.dp, grains = false); for (i in 0..3) thread(p, q[i], q[(i + 1) % 4], if (fine) t.good.copy(alpha = k) else t.miss.copy(alpha = k), 2.5.dp, dash = false) }
    else { for (i in 0..3) flour(p, q[i], q[(i + 1) % 4], if (fine) t.line else t.miss, k, 4.dp); if (fine) kolam(p, q, ((k - 0.4f) / 0.6f).coerceIn(0f, 1f), rich = false) else if (!flat) { if (a.step dot b.step != 0) arcMark(p, q[0], a.step.p, b.step.p, t.glow, p.steps(16.dp.toPx())) else squareMark(p, q[0], a.step.p, b.step.p, t.glow, p.steps(12.dp.toPx())) } } }
