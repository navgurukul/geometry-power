package org.navgurukul.geometry.g22

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

// Five, Forty, Twenty. People order square trays by what they must hold; there is no ruler, only sticks and the square block.

internal val STALL = Brush.verticalGradient(listOf(Color(0xFF0B4F55), Color(0xFF0E6468), Color(0xFF13787A)))
private val MARI = Color(0xFFFFB52E)

@Composable
internal fun Sweets(stage: Stage) { var round by remember { mutableIntStateOf(0) }; var level by remember { mutableIntStateOf(Deal.level(stage.level())) }; key(round) { val deal = remember { Deal.make(stage.rng, level) }
    Stall(stage, deal, level, onMore = { level = max(Deal.level(stage.level()), min(7, level + if (it) 1 else 0)); round++ }) } }

@Composable
private fun Stall(stage: Stage, deal: Deal, level: Int, onMore: (Boolean) -> Unit) { val sounds = LocalSounds.current; val buzz = rememberBuzz(); val scope = rememberCoroutineScope(); val write = deal.kind == Deal.Kind.WRITE; val ever = deal.kind == Deal.Kind.EVER; val chain = deal.kind == Deal.Kind.CHAIN
    var till by remember { mutableStateOf(Till(deal)) }; var at by remember { mutableIntStateOf(0) }; var held by remember { mutableIntStateOf(-1) }; var pours by remember { mutableIntStateOf(0) }; var run by remember { mutableFloatStateOf(0f) }; var shown by remember { mutableStateOf(false) }; var told by remember { mutableStateOf(false) }; var note by remember { mutableStateOf("") }; var written by remember { mutableStateOf(List(deal.orders.size) { "" }) }; var gave by remember { mutableIntStateOf(0) }
    val leans = remember { List(deal.orders.size) { 90.0 * stage.rng.nextInt(4) + (6 + 22 * stage.pose().tilt) * (if (stage.rng.nextBoolean()) 1 else -1) } }; fun name(i: Int) = side(till.sq(i))
        val orders = if (write) written.map { read(it)?.toInt() ?: 0 } else deal.orders
    val won = shown && run >= 1f && orders.indices.all { till.right(it, orders) } || gave == 1
    fun free() { shown = false; run = 0f; note = "" }
    fun put(slot: Int, id: Int) { if (won || id in till.spent) return; free(); till = till.put(at, slot, id); if (write) written = written.mapIndexed { i, x -> if (i == at) "" else x }; held = -1; sounds.strikes(12.0, 500.0, 640.0); buzz() }
    fun back(id: Int) { if (won) return; free(); till = till.back(id); if (write) written = written.mapIndexed { i, x -> if (till.sets[i].full) x else "" }; held = -1; sounds.pop() }
    fun pour() { if (shown || !till.ready) return; pours++; shown = true; val bad = orders.indices.firstOrNull { !till.right(it, orders) }; if (!told) { told = true; val i = bad ?: orders.indices.firstOrNull { till.sets[it].lean } ?: 0
            if (write) { val h = till.holds(i)!!; val (x, y) = till.sets[i].ids.map(till::sq).sorted(); val q = ThirdSquare(x, y, till.sets[i].lean, true); stage.answered(q, q.hear(written[i]) ?: "$h", stage = 2) } else if (deal.kind != Deal.Kind.EVER || deal.orders[0] !in Deal.NEVER) till.evidence(i)?.let { (q, g) -> stage.answered(q, g, stage = 2) } }
        if (bad != null) at = bad; val s = till.sets[at]; val h = till.holds(at)!!; val ids = s.ids; val far = if (s.lean) s.d else -1; val other = ids.first { it != far }; val sum = if (s.lean) "${till.sq(far)} − ${till.sq(other)}" else ids.joinToString(" + ") { "${till.sq(it)}" }
        note = if (bad == null) "" else if (write) "$sum: this tray holds '$h', not ${orders[at]}. What will you write?" else if (s.lean) "The ${name(far)} leans over the ${name(other)}: $sum. It holds '$h', and the order is '${orders[at]}'." else "${name(ids[0])} and ${name(ids[1])} go along: $sum. It holds '$h', and the order is '${orders[at]}'."
        scope.launch { if (!stage.still) Animatable(0f).animateTo(1f, tween(1100)) { run = value }; run = 1f; if (bad == null) { sounds.good(); buzz() } else { sounds.thud(); if (write) { written = written.mapIndexed { i, x -> if (i == bad) "" else x }; shown = false } } } }
    fun never() { if (gave == 1) return; free(); till = Till(deal); held = -1; pours++; if (deal.orders[0] in Deal.NEVER) { gave = 1; sounds.good() } else { gave = 2; note = "It can be done: some two of these sticks make '${deal.orders[0]}'. Which two?"; sounds.thud() } }
    val set = till.sets[at]; val h = till.holds(at); val short = h != null && h <= 0
    val made = till.squares.size - 1
    val say = when { gave == 1 -> "True. No two whole sticks make '${deal.orders[0]}', not even longer ones."; won -> if (write) "Both are true. Can a friend find your pairs from the numbers alone?" else if (orders.size == 1) "Full to the rim: just '${orders[0]}'." else "${if (orders.size == 2) "Both" else "All three"} are full to the rim."; note.isNotEmpty() && (shown && run >= 1f || gave == 2 && !set.full || write && !shown) -> note; shown -> "Pouring…"
        short -> if (h == 0) "Just as long as the other, so it leaves no corner. Try a longer one." else "This one is too short to lean across the other."; held >= 0 -> "Now tap where the 'c:${name(held)}' goes: 'along' the block, or 'leaning' across."
        write && set.full && written[at].isEmpty() -> "The dashed side is the tray's. What will it hold? 'Write' the order."; write && !set.full -> "Make an order for a friend: set 'two' sticks at the block."; till.ready && (!write || written.all { it.isNotEmpty() }) && !(chain && till.spent.isEmpty()) -> if (orders.size == 1) "The 'dashed' line is the side of the tray. 'Pour' when you are sure." else "Every tray has its side. 'Pour' when you are sure."
        chain && till.spent.isNotEmpty() && set.ids.isEmpty() -> "A new stick: '${side(till.sq(made))}'. Its square holds '${till.sq(made)}'. What goes with it to make '${orders[0]}'?"
        chain && set.full -> "The new side can be a stick too: 'cut' it, and use it at the block again."; set.ids.size == 1 -> "And a second one: 'along' the other side, or 'leaning' across."; chain -> "A tray for '${orders[0]}'. No two sticks make it, but a new side can be a stick too."; ever -> "A tray for '${orders[0]}'. Can two of these sticks make it at 'all'?"
        orders.size == 1 -> "A tray for '${orders[0]}' ladles: 'two' sticks at the block give its side. Tap or pull a stick."; else -> "Two sticks for each tray, no stick twice. 'Tap' an order to set its sticks." }
    var typed by remember(at, written[at], set) { mutableStateOf("") }; val asks = write && set.full && !short && written[at].isEmpty() && !shown
    Hall(say, STALL, light = true, high = 76, pad = { when { won -> Reach { Pick("Another") { onMore(pours <= 1) }; Go("Done") { stage.done(if (gave == 1) Keep.never(deal.orders[0]) else Keep.game("You made " + orders.indices.joinToString(" and ") { i -> val s = till.sets[i]; val (x, y) = s.ids.map(till::sq).sorted(); if (s.lean) "$y − $x = ${orders[i]}" else "$x + $y = ${orders[i]}" }, till.sets.any { !it.lean }, till.sets.any { it.lean })) } }
        asks -> Keys(typed, { typed = it }, root = false) { v -> val n = read(v)?.takeIf { it % 1.0 == 0.0 && it > 0 } ?: return@Keys; written = written.mapIndexed { i, x -> if (i == at) num(n) else x }; if (written.any { it.isEmpty() }) at = written.indexOfFirst { it.isEmpty() }; sounds.pop() }
        else -> Reach { if (chain && set.full && !short && !till.right(at) && till.squares.size == deal.sticks.size) Pick("Cut this side") { free(); till = till.cut(at); sounds.pop() }; if (chain && till.spent.isNotEmpty()) Pick("Start over") { free(); till = Till(deal); held = -1 }; if (ever) Pick("It can't be done") { never() }; Go("Pour", till.ready && !shown && (!write || written.all { it.isNotEmpty() })) { pour() } } } }) {
        Column(Modifier.fillMaxWidth().align(Alignment.TopCenter)) { Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) { for (i in orders.indices) { val s = till.sets[i]; val done = shown && run >= 1f; val good = done && till.right(i, orders); val hold = if (done) till.holds(i) else null; val text = if (write) written[i].ifEmpty { "?" } else "${orders[i]}"
            Press({ if (!won) { at = i; held = -1; sounds.pop() } }, Modifier.heightIn(min = 52.dp).widthIn(min = 92.dp).semantics { contentDescription = "Order ${i + 1}: $text ladles" }, color = if (good) Color(0xFFD9F3C8) else Color(0xFFFFFAEC), shape = RoundedCornerShape(12.dp), border = if (i == at) MARI else Color(0x33000000), borderWidth = if (i == at) 3.dp else 1.dp) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).clearAndSetSemantics {}, horizontalAlignment = Alignment.CenterHorizontally) { T(text, display(23.sp, Hue.ink)); T(if (good) "full ✓" else if (hold != null) "holds $hold" else if (s.full) "2 sticks" else if (s.ids.size == 1) "1 stick" else "ladles", sans(13.sp, Hue.ink.copy(alpha = 0.8f))) } } } } }
        Board(till, at, leans[at], held, if (shown || note.isNotEmpty() && write) run else 0f, orders.getOrElse(at) { 0 }, !won, { if (!won) held = if (held == it) -1 else it; sounds.pop() }, ::put, ::back) } }

/** The block with its two rails, and the rack of sticks below. A stick is dragged to its place, or tapped and then the place. */
@Composable
private fun BoxWithConstraintsScope.Board(till: Till, at: Int, lean: Double, held: Int, run: Float, order: Int, on: Boolean, onPick: (Int) -> Unit, onPut: (Int, Int) -> Unit, onBack: (Int) -> Unit) {
    val d = LocalDensity.current.density; val font = LocalDensity.current.fontScale; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val geo = rememberGeo(); val path = remember { Path() }; val top = (46 + 22 * font) * d; val rack = (74 + 22 * font) * d; val n = till.squares.size; val e = remember(lean) { P.polar(1.0, lean) }; val f = remember(lean) { P.polar(1.0, lean + 90) }
    val long = max(6.0, till.squares.maxOf { sqrt(it.toDouble()) }) * 1.04; val rails = Span.of(listOf(P.O, e * long, f * long)); fun len(i: Int) = sqrt(till.sq(i).toDouble())
        val s = till.sets[at]
    // Where the ends of the three sides stand: on the one rail, and on the other.
    val x: Double? = if (s.l >= 0) len(s.l) else if (s.u >= 0 && s.lean) (len(s.d).let { it * it } - len(s.u).let { it * it }).let { if (it > 0) sqrt(it) else null } else null
    val y: Double? = if (s.u >= 0) len(s.u) else if (s.l >= 0 && s.lean) (len(s.d).let { it * it } - len(s.l).let { it * it }).let { if (it > 0) sqrt(it) else null } else null
    val third = if (!s.full || x == null || y == null) null else if (!s.lean) Triple(e * x, f * y, P.O) else if (s.l >= 0) Triple(P.O, f * y, e * x) else Triple(P.O, e * x, f * y); val tray = third?.let { squareOn(it.first, it.second, it.third) }
    val span = if (tray != null && run > 0) mix(rails, Span.of(listOf(P.O, e * x!!, f * y!!) + tray), ease(run * 2).toDouble()) else rails; val plot = Plot(Rect(30 * d, top + 22 * d, w - 30 * d, h - rack - 18 * d), span)
    val slots = listOf(e * (long * 0.88), f * (long * 0.88), (e + f) * (long * 0.44)); val names = listOf("Along the block, one side", "Along the block, the other side", "Leaning across"); var finger by remember { mutableStateOf<Offset?>(null) }; var drag by remember { mutableIntStateOf(-1) }
    fun home(i: Int) = Offset(w * (i + 0.5f) / n, h - 22 * font * d - 12 * d)
        val per = min(66 * d / 12f, 66 * d / long.toFloat()); val out = till.used + till.spent
    fun piece(i: Int): Pair<P, P> = if (i == s.l) P.O to e * len(i) else if (i == s.u) P.O to f * len(i) else { val foot = if (s.l >= 0) e * len(s.l) else if (s.u >= 0) f * len(s.u) else e * (len(i) * 0.7071); if (s.full && third != null) foot to (if (s.l >= 0) f * y!! else e * x!!) else if (s.full) foot to foot + ((if (s.l >= 0) f - e * 0.35 else e - f * 0.35).unit * len(i)) else foot to (if (s.u >= 0) e else f) * (len(i).let { l -> if (s.ids.size == 1) l * 0.7071 else l }) }
    fun slot(p: Offset): Int { if (p.y > h - rack) return -1; val z = plot.back(p); return (0..2).minBy { if (it < 2) gapToPiece(z, P.O, (if (it == 0) e else f) * long) else gapToPiece(z, e * (long * 0.62), f * (long * 0.62)) } }
    Canvas(Modifier.fillMaxSize().testTag("stall").semantics { contentDescription = "The block with two rails. " + s.ids.joinToString(" ") { "The ${side(till.sq(it))} " + if (it == s.d) "leans across." else "lies along it." } }.stroke(Triple(at, held, on), onDown = { p -> drag = if (!on) -1 else if (p.y > h - rack) (p.x / w * n).toInt().coerceIn(0, n - 1).takeIf { it !in out } ?: -1 else s.ids.minByOrNull { val (a, b) = piece(it); gapToPiece(plot.back(p), a, b) }?.takeIf { val (a, b) = piece(it); held < 0 && gapToPiece(plot.back(p), a, b) * plot.scale < 30 * d } ?: -1; finger = null; on && p.y > top },
        onMove = { p, by -> if (drag >= 0 && (finger != null || by.getDistance() > 0f)) finger = p }, onUp = { p, tapped -> val i = drag; drag = -1; finger = null; if (tapped) { if (i >= 0 && p.y > h - rack) onPick(i) else if (held >= 0) slot(p).let { if (it >= 0) onPut(it, held) } else if (i >= 0) onBack(i) } else if (i >= 0) slot(p).let { if (it >= 0) onPut(it, i) else if (i in till.used) onBack(i) } })) { val u = d; stall(u, h - rack)
        val aim = if (finger != null) slot(finger!!) else -1; val glow = held >= 0 || finger != null; val o = plot.at(P.O)
        for (i in 0..1) { val v = plot.at((if (i == 0) e else f) * long); drawLine(Color(0xFF083B40), o, v, 13 * u, StrokeCap.Round); drawLine(if (aim == i) MARI else if (glow) Color(0xFFBDEFE6) else Color(0xFF4FA7A2), o, v, 2f * u, StrokeCap.Round) }
        if (glow) drawLine(if (aim == 2) MARI else if (glow) Color(0xFFBDEFE6) else Color(0xFF4FA7A2).copy(alpha = 0.6f), plot.at(e * (long * 0.62)), plot.at(f * (long * 0.62)), 2.4f * u, StrokeCap.Round, dash(u))
        if (glow) for (i in 0..2) label(geo, if (i < 2) "along" else "leaning", plot.at(slots[i]), u, Hue.ink, if (aim == i) MARI else Color(0xFFE6FBF6), 15f)
        if (tray != null && run > 0) { val hold = till.holds(at) ?: 0; val k = part(run, 0.35f, 1f); tray(plot, tray, Side.C, path, u, k, sqrt(hold.toDouble()), faint = ease(run * 2).coerceAtLeast(0.01f)); if (run >= 1f) label(geo, "$hold", plot.at(centroid(tray)), u, if (hold == order) Color(0xFF256B2E) else Hue.c, Color.White, 22f) }
        if (third != null) { path.trace(plot, listOf(P.O, e * x!!, f * y!!)); drawPath(path, Color(0xFFFFE9BF).copy(alpha = 0.18f)); drawLine(Hue.cLight, plot.at(third.first), plot.at(third.second), 5 * u, StrokeCap.Round, dash(u, 10f, 9f)) }
        block(Block.into(e, P.O, f, min(26 * u / plot.scale.toDouble(), if (third != null) x!! * y!! / (x + y) * 0.9 else 1e9)).corners.map(plot::at), path, u, true)
        for (i in s.ids) if (!(i == drag && finger != null)) { val (a, b) = piece(i); stick(plot.at(a), plot.at(b), if (i == s.d) Color(0xFFFF7A59) else Color(0xFFF7D774), u, 11f); label(geo, side(till.sq(i)), plot.at(mid(a, b)), u, Hue.ink, Color.White, 16f) }
        shelf(u, h - rack)
        for (i in 0 until n) { val b = home(i); if (i in out) { if (i !in till.spent) drawLine(Color.White.copy(alpha = 0.14f), b, b - Offset(0f, len(i).toFloat() * per), 9 * u, StrokeCap.Round); continue }; if (i == drag && finger != null) continue; val lift = if (i == held) 10 * u else 0f; if (i == held) drawCircle(MARI.copy(alpha = 0.45f), 22 * u, b - Offset(0f, len(i).toFloat() * per / 2)); stick(b - Offset(0f, lift), b - Offset(0f, len(i).toFloat() * per + lift), if (i >= till.deal.sticks.size) Hue.cRim else Color(0xFFF7D774), u, 10f); label(geo, side(till.sq(i)), b + Offset(0f, (8 + 9 * font) * u), u, if (i == held) Hue.ink else Color.White, if (i == held) MARI else null, 16f) }
        finger?.let { p -> if (drag >= 0) { val way = when (aim) { 0 -> plot.at(e) - o; 1 -> plot.at(f) - o; 2 -> plot.at(f) - plot.at(e); else -> Offset(0f, -1f) }.let(::unit) * (len(drag) * plot.scale / 2); val c = p - Offset(0f, 34 * u); stick(c - way, c + way, Color(0xFFF7D774), u, 12f); label(geo, side(till.sq(drag)), c, u, Hue.ink, Color.White, 16f) } } }
    if (on) { for (i in 0 until n) if (i !in out) QuietSpot("Stick ${side(till.sq(i))}", home(i) - Offset(0f, 24 * d)) { onPick(i) }; if (held >= 0) for (i in 0..2) QuietSpot(names[i], plot.at(slots[i])) { onPut(i, held) } else for (i in s.ids) QuietSpot("Take away the ${side(till.sq(i))}", plot.at(mid(piece(i).first, piece(i).second))) { onBack(i) } } }
private fun DrawScope.stall(u: Float, y: Float) { for (i in 0..9) { val x = size.width * i / 9f; drawLine(Color.White.copy(alpha = 0.03f), Offset(x, 0f), Offset(x - 30 * u, y), 14 * u) } }
/** The shelf the sticks stand on. It lies over whatever of the board reaches down so far. */
private fun DrawScope.shelf(u: Float, y: Float) { drawRect(Color(0xFF7A4319), Offset(0f, y), Size(size.width, size.height - y)); drawRect(Color(0xFF9A5A26), Offset(0f, y), Size(size.width, 7 * u)); for (i in 1..3) drawLine(Color(0xFF5E3211).copy(alpha = 0.5f), Offset(0f, y + i * (size.height - y) / 4), Offset(size.width, y + i * (size.height - y) / 4), 1.4f * u) }
