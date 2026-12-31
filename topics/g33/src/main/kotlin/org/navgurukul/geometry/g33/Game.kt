package org.navgurukul.geometry.g33

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.sans
import kotlin.math.min

/** One page at the stall: which potato printed which order. */
@Stable
internal class Stall(val page: Page) { class Print(val order: Int, val sort: Sort, val face: List<P>)
    val prints = mutableStateMapOf<Int, Print>(); val left get() = page.potatoes.indices.filter { it !in prints }; val open get() = page.orders.indices.filter { o -> prints.values.none { it.order == o } }
    /** The order a finished cut serves, or -1. */
    fun serves(c: Cut) = open.filter { Page.meets(c, page.orders[it]) }.maxByOrNull { page.orders[it].wide ?: 0.0 } ?: -1
    fun print(potato: Int, c: Cut) { prints[potato] = Print(serves(c), c.sort, Outlines.seated(c)) }
    val won get() = open.isEmpty()
    /** An order that nothing left on the table can print. */
    val stuck: Int? get() = open.firstOrNull { o -> left.none { Page.can(page.potatoes[it], page.orders[o]) } }
    /** Fewer potatoes than orders are left, though each open one could still be printed alone. */
    val short get() = !won && stuck == null && left.size < open.size
    /** Potatoes, spent by now, that could have printed it. */
    fun could(o: Int) = page.potatoes.indices.filter { it in prints && Page.can(page.potatoes[it], page.orders[o]) }
    /** True when one of them went on the shape everybody expects of it. */
    fun usual(o: Int) = could(o).any { prints[it]!!.sort == page.potatoes[it].form.usual } }

private val SKIN = listOf(Color(0xFFC08A4E), Color(0xFFDDB37A), Color(0xFFCB9557), Color(0xFFB57D43), Color(0xFFD3A062), Color(0xFFC28C50)); internal val POTATO: (Int) -> Color = { SKIN[it.mod(6)] }
private val INKS = listOf(Color(0xFF1F4FB0), Color(0xFFC21F4A), Color(0xFF12784A), Color(0xFF7B2C9E), Color(0xFFB65A00), Color(0xFF0C7C86)); private val CREAM = Color(0xFFFFF7E3); private val NAVY = Color(0xFF14264A)
private fun brief(s: Sort) = when (s) { Sort.ARCH -> "one side, one curve"; Sort.LONG -> "long rectangle"; else -> s.word }
private fun Body.size() = if (form == Form3.BALL || form == Form3.CUBE) listOf("${num(w)} cm wide") else listOf("${num(w)} cm wide", "${num(h)} cm tall")
internal fun Body.says() = "${form.a.cap()}, ${size().joinToString(" and ")}"

/** One Cut Each: carved potatoes print the orders of the day, and every potato gets one cut. */
@Composable internal fun PrintGame(stage: Stage) { var step by remember { mutableIntStateOf(stage.level().let { if (it < 0.35) 0 else if (it < 0.65) 1 else 2 }) }; var page by remember { mutableStateOf(Page.make(stage.rng, step)) }; var tries by remember { mutableIntStateOf(0) }; var pages by remember { mutableIntStateOf(0) }; val stall = remember(page, tries) { Stall(page) }; var cutting by remember { mutableStateOf<Int?>(null) }; var fresh by remember { mutableStateOf<Int?>(null) }; var setting by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; var own by remember { mutableStateOf(false) }
    /** Only the first go at a page says what someone knew. */
    fun tell(won: Boolean, o: Int) { if (tries > 0 || own) return; val q = Plain(Make.CAN, 0.32 + 0.05 * page.potatoes.size + if (page.orders.any { it.wide != null }) 0.05 else 0.0, "the one sharing", mapOf(Bug.KNOWN to "each its usual shape")); stage.answered(q, if (won) q.answer else if (stall.usual(o)) "each its usual shape" else "another sharing", won, stage = 3) }
    if (setting) { SetPage(stage, onBack = { setting = false }) { p -> page = p; tries = 0; own = true; fresh = null; setting = false; stage.asked() }; return }
    val i = cutting; if (i != null) { OneCut(stage, stall, i) { c -> cutting = null; if (c != null) { stall.print(i, c); fresh = i; if (stall.prints[i]!!.order >= 0) sounds.pop() else sounds.thud(); if (stall.won) { sounds.good(); tell(true, 0); pages++ } else if (stall.stuck != null || stall.short) tell(false, stall.stuck ?: stall.open.first()) } }; return }
    PageView(stage, stall, fresh, onPick = { cutting = it }, onAgain = { tries++; fresh = null; stage.asked() }, onNext = { step = min(5, step + 1); page = Page.make(stage.rng, step); tries = 0; own = false; fresh = null; stage.asked() }, onFriend = if (pages > 0) ({ setting = true }) else null) { stage.done(Keep.game(page.potatoes.size, page.orders)) } }

/** An outline the size it was cut, or a pale one waiting. */
private fun DrawScope.slot(set: GeoSetter, path: Path, r: Rect, o: Order, print: Stall.Print?, ink: Color, px: Float, t: Float, lit: Boolean) { drawRoundRect(if (lit) Color(0xFFFFE08A) else Color(0xFFF7ECCF), r.topLeft, r.size, CornerRadius(12 * px)); if (lit) drawRoundRect(Color(0xFFC21F4A), r.topLeft, r.size, CornerRadius(12 * px), style = Stroke(2.4f * px)); val words = r.height * 0.24f + 6 * px; val room = Rect(r.left, r.top + 4 * px, r.right, r.bottom - words)
    if (print == null) { val ps = Outlines.plain(o.sort); val plot = plotIn(ps, room, 0.66f); path.shape(ps.map(plot::at)); drawPath(path, NAVY.copy(alpha = 0.45f), style = Stroke(2 * px, join = StrokeJoin.Round, pathEffect = dash(px))) }
    else { val plot = plotIn(print.face, room, 0.92f * (1.5f - 0.5f * t), min(room.width, room.height) / 6.6f * (1.5f - 0.5f * t)); path.shape(print.face.map(plot::at)); drawPath(path, ink.copy(alpha = 0.2f + 0.72f * t)); if (t >= 1f) { val b = path.getBounds(); drawContext.canvas.save(); drawContext.canvas.clipPath(path); for (k in 0 until 34) { val f = FLECKS[k]; drawCircle(CREAM.copy(alpha = 0.5f), f[2] * 0.8f * px, Offset(b.left + f[0] * b.width, b.top + f[1] * b.height)) }; drawContext.canvas.restore() } }
    val w = o.wide; val two = if (w != null) listOf(brief(o.sort), "${num(w)} cm wide") else if (o.sort == Sort.ARCH) listOf("one side,", "one curve") else listOf(brief(o.sort)); fun st(sp: Float) = sans(sp.sp, NAVY, androidx.compose.ui.text.font.FontWeight.SemiBold)
    // Big letters shrink just enough to stay in their slot.
    val need = two.maxOf { set.set(it, st(14f)).w }; val style = st(14f * min(1f, min((r.width - 6 * px) / need, words / (two.size * 17 * px * fontScale)).coerceAtLeast(0.6f))); val y = r.bottom - words * 0.5f - 1 * px; val gap = style.fontSize.toPx() * 1.14f
    two.forEachIndexed { i, l -> geo(set, l, Offset(r.center.x, y + (i - (two.size - 1) / 2f) * gap), style) } }

@Composable private fun PageView(stage: Stage, s: Stall, fresh: Int?, onPick: (Int) -> Unit, onAgain: () -> Unit, onNext: () -> Unit, onFriend: (() -> Unit)?, onKeep: () -> Unit) { val light = Light.FAIR; val stuck = if (s.won) null else s.stuck; val over = stuck != null || s.short; val lit = stuck?.let { s.could(it) }.orEmpty(); val run = rememberRun(fresh?.let { it to s.prints.size }, stage.still, 420); val last = fresh?.let { s.prints[it] }
    val say = when { s.won -> "Every order is printed, 'one cut' each."; s.short -> "'${s.open.size} orders' are open, and only ${s.left.size} ${if (s.left.size == 1) "potato is" else "potatoes are"} left."; stuck != null -> if (lit.isEmpty()) "Nothing here can print '${s.page.orders[stuck].say}'." else "Nothing left can print '${s.page.orders[stuck].say}'. ${if (lit.size == 1) "The bright one" else "The bright ones"} could have."
        last == null -> "Print every order. Each potato gets 'one cut': tap one to begin."; last.order < 0 -> "Nobody ordered ${last.sort.a}. Which potato 'next'?"; else -> "'${brief(last.sort).cap()}' is printed. Which potato next?" }
    Place(say, light, high = 74, pad = { if (s.won) Reach { if (onFriend != null) Pick("Set one for a friend", light) { onFriend() }; Pick("Another page", light) { onNext() }; Go("Keep it", light) { onKeep() } } else if (over) Go("Start again", light) { onAgain() } }) { val px = dp(1.dp); val sz = constraints.box(); val set = rememberGeo(); val path = remember { Path() }; val n = s.page.orders.size; val m = s.page.potatoes.size; val models = remember(s) { s.page.potatoes.map { Model(it.solid) } }
        val cols = if (n == 4) 2 else 3; val rows = (n + cols - 1) / cols; val sheet = Rect(12 * px, 4 * px, sz.width - 12 * px, sz.height * (if (rows == 1) 0.40f else 0.56f)); val gap = 8 * px; val cw = (sheet.width - gap * (cols + 1)) / cols; val ch = (sheet.height - gap * (rows + 1)) / rows
        fun slotAt(i: Int): Rect { val r = i / cols; val inRow = if (r == rows - 1) n - r * cols else cols; val x0 = sheet.left + (sheet.width - inRow * cw - (inRow - 1) * gap) / 2; return Rect(Offset(x0 + (i % cols) * (cw + gap), sheet.top + gap + r * (ch + gap)), Size(cw, ch)) }
        val pc = if (m <= 4) m else 3; val pr = (m + pc - 1) / pc; val top = sheet.bottom + 10 * px; val pw = (sz.width - 16 * px) / pc; val ph = (sz.height - top) / pr
        fun cell(i: Int): Rect { val r = i / pc; val inRow = if (r == pr - 1) m - r * pc else pc; val x0 = (sz.width - inRow * pw) / 2; return Rect(Offset(x0 + (i % pc) * pw, top + r * ph), Size(pw, ph)) }
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = "The page: " + s.page.orders.indices.joinToString("; ") { o -> s.page.orders[o].say + if (o in s.open) "" else ", printed" } + "." }) {
            // Boards of the stall, then the page.
            for (k in 1..5) drawLine(Color(0x1FFFFFFF), Offset(0f, size.height * k / 5.5f), Offset(size.width, size.height * k / 5.5f), 1.4f * px); rotate(-0.6f, sheet.center) { drawRoundRect(Color(0x55061431), sheet.topLeft + Offset(0f, 5 * px), sheet.size, CornerRadius(10 * px)); drawRoundRect(CREAM, sheet.topLeft, sheet.size, CornerRadius(10 * px)) }
            for (o in 0 until n) { val e = s.prints.entries.firstOrNull { it.value.order == o }; slot(set, path, slotAt(o), s.page.orders[o], e?.value, INKS[o % 6], px, if (e != null && e.key == fresh) run.value else 1f, o == stuck) }
            for ((i, b) in s.page.potatoes.withIndex()) { val r = cell(i); val gone = i in s.prints; val on = i in lit; val rad = min(r.width * 0.42f, (r.height - 40 * px) * 0.46f); val c = Offset(r.center.x, r.center.y - 20 * px); if (on) { drawCircle(Color(0x66FFDC5C), rad * 1.36f, c); drawCircle(light.hot, rad * 1.36f, c, style = Stroke(3 * px)) } else if (!gone) drawOval(Color(0x44061431), Offset(c.x - rad * 0.95f, c.y + rad * 0.60f), Size(rad * 1.9f, rad * 0.6f))
                val v = sight(26.0, 20.0, b.solid.middle, c, rad / 4.8f); body(v, models[i], ink = NAVY.copy(alpha = if (gone && !on) 0.35f else 1f), width = 2.2f, see = if (gone && !on) 0.28f else 1f, paint = POTATO)
                val lines = if (gone) (when (val o = s.prints[i]!!.sort) { Sort.ARCH -> listOf("cut: side", "and curve"); Sort.LONG -> listOf("cut: long", "rectangle"); else -> listOf("cut:", brief(o)) }) else b.size(); fun ink(sp: Float) = sans(sp.sp, light.ink.copy(alpha = if (gone && !on) 0.85f else 1f), androidx.compose.ui.text.font.FontWeight.SemiBold)
                val st = ink(14f * min(1f, (r.width - 7 * px) / lines.maxOf { set.set(it, ink(14f)).w }).coerceAtLeast(0.6f)); lines.forEachIndexed { j, l -> geo(set, l, Offset(r.center.x, c.y + rad + (if (lines.size == 1) 18 else 13) * px + j * 16 * px * fontScale), st) } } }
        if (!s.won && !over) for (i in s.left) { val r = cell(i); Spot(s.page.potatoes[i].says(), Offset(r.center.x, r.center.y - 4 * px), with(androidx.compose.ui.platform.LocalDensity.current) { min(r.width, r.height).toDp() - 4.dp }) { onPick(i) } } } }

/** The potato on the turntable. The wire may be lifted off again until it has cut. */
@Composable private fun OneCut(stage: Stage, stall: Stall, i: Int, onDone: (Cut?) -> Unit) { val light = Light.FAIR; val b = stall.page.potatoes[i]; val s = remember { Soap(b, 28.0, stage.still, dye = POTATO, numbered = false) }; val set = rememberGeo(); val path = remember { Path() }; val c = s.cut; val o = if (c != null && s.ready) stall.serves(c) else -1; val near = if (c != null && s.ready && o < 0) stall.open.firstOrNull { stall.page.orders[it].sort == c.sort } else null
    val say = when { s.ready && o >= 0 -> "'${(if (c!!.sort == Sort.ARCH) "One side, one curve" else c.sort.word.cap())}'. That is on the list!"; s.ready && near != null -> "${c!!.sort.a.cap()}, but '${num(Page.wide(c))} cm' wide. The order says ${num(stall.page.orders[near].wide ?: 0.0)}."; s.ready -> "'${c!!.sort.a.cap()}'. Nobody needs one now."; s.step == Soap.Step.OPEN -> "One cut."; c != null -> "The wire lies there. 'Cut', or lift it off and try another way."
        s.missed -> s.miss("the potato"); s.marks -> if (s.first == null) "Tap where the wire goes 'in'." else "Now tap where it comes 'out'."; else -> "${b.form.a.cap()}, ${b.size().joinToString(", ")}. Which 'order' is it for?" }
    Place(say, light, high = 74, pad = { when { s.ready -> Go(if (o >= 0) "Print it" else "Put it down", light) { onDone(c) }; s.step == Soap.Step.OPEN -> {}; c != null -> Reach { Pick("Lift the wire", light) { s.mend() }; Go("Cut", light) { s.openUp() } }; else -> Reach { Pick("Not this one", light) { onDone(null) }; Pick(if (s.marks) "Pull by hand" else "Tap marks instead", light) { s.useMarks(!s.marks) } } } }) {
        SoapBench(s, light, still = stage.still, set = set) { l, _ -> val px = l.px; val open = stall.open; val w = min(54 * px, (size.width - 24 * px) / open.size); val x0 = size.width / 2 - w * open.size / 2
            for ((j, k) in open.withIndex()) { val q = stall.page.orders[k]; val r = Rect(Offset(x0 + j * w + 2 * px, 2 * px), Size(w - 4 * px, 56 * px)); val on = k == o; drawRoundRect(if (on) Color(0xFFFFE08A) else CREAM, r.topLeft, r.size, CornerRadius(10 * px)); val ps = Outlines.plain(q.sort); val plot = plotIn(ps, Rect(r.left, r.top, r.right, r.bottom - (if (q.wide != null) 16 else 0) * px), 0.62f); path.shape(ps.map(plot::at)); drawPath(path, NAVY, style = Stroke(2.2f * px, join = StrokeJoin.Round)); q.wide?.let { geo(set, "${num(it)} cm", Offset(r.center.x, r.bottom - 10 * px), sans(12.sp, NAVY, androidx.compose.ui.text.font.FontWeight.SemiBold)) } } } } }

/** Lay out a page for somebody else: it is a good one when it can be printed in just one way. */
@Composable private fun SetPage(stage: Stage, onBack: () -> Unit, onPlay: (Page) -> Unit) { val light = Light.FAIR; val ps = remember { mutableStateListOf(Form3.CUBE, Form3.TENT) }; val os = remember { mutableStateListOf(Sort.SQUARE, Sort.TRIANGLE) }; val shown = remember { Page.SORTS.map { Shown(it, Outlines.plain(it), Outlines.read(it)) } }; val page = Page(Body.SIX.filter { it.form in ps }, os.map { Order(it) }); val same = ps.size == os.size && ps.size >= 2; val ways = if (same) page.ways.size else 0
    val say = if (!same) "Choose as many 'orders' as potatoes. A good page has just one way." else if (ways == 1) "Just 'one way'. A good page: hand it to a friend!" else if (ways == 0) "'No way' to print this page. Change an order or a potato." else "'$ways ways' to print this one. Can you leave only one?"
    Place(say, light, high = 74, pad = { Solids(light, ps.toSet(), face = Color(0xFFD3A062)) { f -> if (f in ps) ps -= f else ps += f }; Reach { Pick("Back", light) { onBack() }; Go("Play it", light, enabled = same && ways == 1) { onPlay(page.let { Page(it.potatoes.shuffled(stage.rng), it.orders.shuffled(stage.rng)) }) } } }) {
        Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 4.dp), Arrangement.spacedBy(8.dp, Alignment.CenterVertically)) { Row(Modifier.fillMaxWidth(), Arrangement.Center) { Sum("${ps.size} potatoes, ${os.size} orders", light) }; for (four in shown.chunked(4)) Row(Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = 132.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { for (o in four) { val on = o.sort in os; Order33(o, light, on, Modifier.weight(1f).fillMaxHeight()) { if (on) os -= o.sort else os += o.sort } } } } } }
@Composable private fun Order33(o: Shown, light: Light, on: Boolean, modifier: Modifier, onTap: () -> Unit) = org.navgurukul.geometry.kit.Press(onTap, modifier.semantics { contentDescription = "Order ${o.sort.a}" + if (on) ", on the page" else "" }, color = if (on) Color(0xFFFFE08A) else Color(0xFF9DB6E2), shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp), border = if (on) light.hot else null, borderWidth = 3.dp) { val p = remember { Path() }; Canvas(Modifier.fillMaxSize()) { val plot = plotIn(o.ps, Rect(Offset.Zero, size), 0.62f); p.shape(o.ps.map(plot::at)); drawPath(p, if (on) CREAM else Color(0x33FFFFFF)); drawPath(p, NAVY, style = Stroke(3.dp.toPx(), join = StrokeJoin.Round, cap = StrokeCap.Round)); if (on) { val c = Offset(size.width - 15.dp.toPx(), 15.dp.toPx()); val u = 1.dp.toPx(); drawCircle(NAVY, 9 * u, c); drawLine(Color.White, c + Offset(-4 * u, 0f), c + Offset(-1 * u, 3 * u), 2 * u, StrokeCap.Round); drawLine(Color.White, c + Offset(-1 * u, 3 * u), c + Offset(4 * u, -3 * u), 2 * u, StrokeCap.Round) } } }
