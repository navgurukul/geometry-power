package org.navgurukul.geometry.g08

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.area
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.geo.perimeter
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.inCorner
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

// Cut to Order. One pane, a few cuts, and slips that name corners of the pieces. Where a cut lands is never shown: that is the maths. Pencil in every cut, then snap.

private val WORKSHOP = Brush.verticalGradient(listOf(Color(0xFFF3EFE6), Color(0xFFD9D3C6))); private val PAPER = Color(0xFFFFFCF2); private val WINDOW = Color(0xFF3A4350)
private val GLASSES = listOf(Tint.AMBER, Tint.BLUE, Tint.ROSE, Tint.GREEN)

/** A plan on one board: the pencil lines, and the pieces they would make. */
internal class Plan(val board: Board) { var cuts by mutableStateOf(emptyList<Cut>()); private set; var picked by mutableIntStateOf(-1); val pieces: List<Slab> get() = board.pane.after(cuts)!!; val full get() = cuts.size == board.cuts
    /** Which corners a new cut may leave from. */
    fun open(): List<Pair<Int, Int>> = if (full) emptyList() else pieces.indices.flatMap { i -> (0..2).filter { k -> pieces[i].deg[k] >= 10 && (board.corner < 0 || k == board.corner) }.map { i to it } }
    fun add(slab: Int, corner: Int, x: Int? = null) { if (full) return; val s = pieces[slab]; val most = s.deg[corner] - 5; cuts = cuts + Cut(slab, corner, x?.coerceIn(5, most) ?: Orders.first(s.deg[corner])); picked = cuts.size - 1 }
    /** The pane a cut was made in, as it was then. */
    fun slab(i: Int): Slab = board.pane.after(cuts.take(i))!![cuts[i].slab]
    /** Moves a line. Later lines that no longer fit are rubbed out. */
    fun move(i: Int, x: Int): Boolean { val c = cuts.getOrNull(i) ?: return false; val now = x.coerceIn(5, slab(i).deg[c.corner] - 5); if (now == c.x) return false; var next = cuts.toMutableList().also { it[i] = c.copy(x = now) }.toList(); while (board.pane.after(next) == null) next = next.dropLast(1); cuts = next; picked = i; return true }
    /** The number on the cutter: from the pane's own side where that corner is not known, so nothing is given away. */
    fun shown(i: Int): Pair<Int?, Int?> { val s = slab(i); val c = cuts[i]; val k = s.known[c.corner]; val near = k || s.outer[c.corner]; return (if (near) c.x else null) to (if (k || !near) s.deg[c.corner] - c.x else null) }
    fun step(i: Int, by: Int): Boolean { if (i !in cuts.indices) return false; val s = slab(i); val c = cuts[i]; val near = s.known[c.corner] || s.outer[c.corner]; return move(i, c.x + if (near) by else -by) }
    fun rub() { if (picked in cuts.indices) cuts = cuts.take(picked); picked = cuts.size - 1 }
    fun line(i: Int): Pair<P, P> { val s = slab(i); val c = cuts[i]; return s.ps[c.corner] to s.cut(c.corner, c.x)!!.first.ps[2] }
    /** Where the first cut landed, written out. */
    val sum: String get() { val c = cuts.firstOrNull() ?: return ""; val (x, a, land) = board.pane.cut(c.corner, c.x)!!.first.deg; return "180° − $a° − $x° = $land°" } }

@Composable
internal fun CutToOrder(stage: Stage) { var level by remember { mutableIntStateOf((1 + stage.level() * 5).roundToInt().coerceIn(1, Orders.LAST)) }; var turn by remember { mutableIntStateOf(0) }; var write by remember { mutableStateOf(false) }
    if (write) WriteOrder(stage) { stage.done(Keep.order(it)) } else key(turn) { val board = remember { Orders.make(stage.rng, level) }; OneOrder(stage, board, { step -> level = (level + step).coerceIn(1, Orders.LAST); turn++ }, { write = true }) } }

@Composable
internal fun OneOrder(stage: Stage, order: Board, /** How much harder the next should be: 1 after a win in a snap or two, 0 after a longer one, -1 after giving up. */ next: (Int) -> Unit, write: () -> Unit) { val b = remember { order.lying(stage.sit(order.pane.ps, room = 0.0)) }; val plan = remember { Plan(b) }; /* Whose piece is held close to the eye, by its slip. */ var close by remember { mutableIntStateOf(-1) }; var snaps by remember { mutableIntStateOf(0) }; var snapped by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val pieces = plan.pieces; val won = snapped && fills(b.slips, pieces.map { it.deg }); val who = remember(plan.cuts, snapped) { if (plan.full) share(b.slips, pieces.map { it.deg }) else emptyList() }
    LaunchedEffect(Unit) { stage.asked() }
    fun snap() { if (!plan.full) return; snapped = true; snaps++; sounds.pop(); buzz(); val ok = fills(b.slips, plan.pieces.map { it.deg }); if (snaps == 1) { val (p, given, right) = b.judged(plan.pieces, plan.cuts); stage.answered(p, given, right, look = looks(b.pane.ps, others = b.cuts), stage = 3, turned = 0.0) } }
    fun look(i: Int) { close = if (close == i) -1 else i; sounds.note(660.0, 60, 0.12f) }
    val out = b.slips.any { it.outside >= 0 }; val cuts = b.cuts
    val say = when { snapped && close >= 0 -> "Slip ${close + 1}'s piece, held close: its 'corners' stay the same."; won -> if (snaps == 1) "Every slip is filled, at the 'first' snap!" else "Every slip is filled, and no glass is left over."; snapped -> misses(b, pieces, who); plan.cuts.isEmpty() -> if (b.level == 1) "Cut the pane in two from the 'marked' corner, to fill both slips." else "${if (cuts == 1) "One cut" else if (cuts == 2) "Two cuts" else "Three cuts"} must make a piece for 'every' slip. " + if (b.blank >= 0) "One stamp is 'lost'." else "Tap a corner."
        !plan.full -> "Now the next line. It may start where the last one 'landed'."; else -> "Set the ${if (cuts == 1) "line" else "lines"}, then 'snap'. " + if (out) "An 'outside' corner is beside its piece." else "Where will ${if (cuts == 1) "it" else "each"} land?" }
    Floor(say, WORKSHOP, high = ONE, pad = { if (won) Bar { if (b.level >= 3) Tab("Write one for Ella") { write() }; Tab("Enough") { stage.done(Keep.order(plan.sum)) }; Go("Next order") { next(if (snaps <= 2) 1 else 0) } } else if (snapped) Bar { Tab("Enough") { stage.done(Keep.order(plan.sum)) }; Tab("New order") { next(-1) }; Go("Move a line") { snapped = false; close = -1 } }
        else { val i = plan.picked; val any = i in plan.cuts.indices; Bar { Tab("−5°", enabled = any, says = "Turn the cutter 5 degrees less") { if (plan.step(i, -5)) sounds.note(500.0, 30, 0.08f) }; Tab("+5°", enabled = any, says = "Turn the cutter 5 degrees more") { if (plan.step(i, 5)) sounds.note(560.0, 30, 0.08f) }; Tab("Rub out", enabled = any) { plan.rub() }; Go("Snap", plan.full) { snap() } } } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val n = b.slips.size; val shelf = min(150 * d, h * 0.40f); val v = remember(b, w, h) { View.fit(b.pane.ps, Rect(0f, 0f, w, h - shelf), 46 * d, d * 1.5f) }; val set = rememberGeo(); val told = rememberNames(); val run by rememberRun(snapped to snaps, stage.still || !snapped, 1300); val gapX = 8 * d; val each = min(118 * d, (w - 20 * d - gapX * (n - 1)) / n); val left = (w - each * n - gapX * (n - 1)) / 2
        fun slot(i: Int) = Rect(left + i * (each + gapX), h - shelf + 2 * d, left + i * (each + gapX) + each, h - 6 * d)
        fun seatOf(s: Slab, k: Int): Offset { val a = v.at(s.ps[k]); val c = s.ps; val dir = ray((c[(k + 1) % 3] - c[k]).dir + c.inside(k) / 2); return a + dir * (25 * d) }
        fun angleAt(s: Slab, k: Int, p: Offset): Int { val a = norm((v.back(p) - s.ps[k]).dir - (s.ps[(k + 1) % 3] - s.ps[k]).dir); return ((if (a > 270) 0.0 else a) / 5).roundToInt() * 5 }
        val hold = remember { intArrayOf(-1, -1, -1) }
        fun corner(p: Offset) = plan.open().map { it to min((seatOf(pieces[it.first], it.second) - p).getDistance(), (v.at(pieces[it.first].ps[it.second]) - p).getDistance() + 4 * d) }.filter { it.second < 40 * d }.minByOrNull { it.second }?.first
        fun lineNear(p: Offset) = plan.cuts.indices.map { i -> val (x, y) = plan.line(i); i to gapToPiece(v.back(p), x, y) * v.u }.filter { it.second < 30 * d }.minByOrNull { it.second }?.first
        Canvas(Modifier.fillMaxSize().testTag("bench").semantics { contentDescription = if (snapped && close in who.indices) "Slip ${close + 1}'s piece, held close, with corners ${pieces[who[close]].deg.joinToString(", ")} degrees." else "A pane with corners " + b.pane.deg.indices.joinToString(", ") { if (b.pane.known[it]) "${b.pane.deg[it]}" else "unknown" } + " degrees, and ${plan.cuts.size} of $cuts cuts pencilled in." }.finger(
            onDown = { p -> if (snapped) return@finger true; hold[0] = -1; hold[1] = -1; hold[2] = -1; val l = lineNear(p); val c = corner(p); if (l != null && (c == null || (v.at(plan.line(l).second) - p).getDistance() < 30 * d)) { hold[2] = l; plan.picked = l } else if (c != null) { hold[0] = c.first; hold[1] = c.second }; hold[0] >= 0 || hold[2] >= 0 },
            onMove = { p, _ -> if (snapped) return@finger; if (hold[2] < 0 && hold[0] >= 0) { val s = plan.pieces[hold[0]]; val k = hold[1]; if ((p - v.at(s.ps[k])).getDistance() > 46 * d) { plan.add(hold[0], k, angleAt(s, k, p)); hold[2] = plan.cuts.size - 1; sounds.note(520.0, 40, 0.1f) } } else if (hold[2] in plan.cuts.indices) { val i = hold[2]; val s = plan.slab(i); val k = plan.cuts[i].corner; if ((p - v.at(s.ps[k])).getDistance() > 24 * d && plan.move(i, angleAt(s, k, p))) sounds.note(480.0 + plan.cuts[i].x * 4, 30, 0.07f) } },
            onUp = { p, tapped -> if (snapped) { if (tapped) { val i = b.slips.indices.firstOrNull { slot(it).contains(p) } ?: if (close >= 0) close else who.indices.firstOrNull { within(v.back(p), pieces[who[it]].ps) } ?: -1; if (i >= 0) look(i) } } else if (tapped && hold[2] < 0 && hold[0] >= 0) { plan.add(hold[0], hold[1]); sounds.note(520.0, 40, 0.1f) } })) { val u = d; val g = ease(run); daylight(u); tickets(b, ::slot, u, set, snapped)
            if (!snapped) { val ps = b.pane.ps; glass(pathOf(ps.map(v::at)), Tint.CLEAR, u); for (i in plan.cuts.indices) { val (x, y) = plan.line(i); val s = plan.slab(i); val on = i == plan.picked; val k = plan.cuts[i].corner; if (on) { val r = 40 * u; val a = (s.ps[(k + 1) % 3] - s.ps[k]).dir; drawPath(wedge(v.at(x), a, plan.cuts[i].x.toDouble(), r), Tint.AMBER.glass.copy(alpha = 0.55f)); drawPath(wedge(v.at(x), a + plan.cuts[i].x, (s.deg[k] - plan.cuts[i].x).toDouble(), r), Tint.BLUE.glass.copy(alpha = 0.55f)) }; pencil(v.at(x), v.at(y), u, if (on) Hue.ruby else Hue.ink, 2.8f); drawCircle(if (on) Hue.ruby else Hue.ink, 6 * u, v.at(y)); drawCircle(Color.White, 3 * u, v.at(y)) }
                stamps(b, plan, v, u, set); for ((i, k) in plan.open()) if (b.corner >= 0 || plan.cuts.isEmpty() || (0 until plan.cuts.size).any { v.at(plan.line(it).second) == v.at(pieces[i].ps[k]) }) drawCircle(Hue.ruby.copy(alpha = 0.55f), 13 * u, v.at(pieces[i].ps[k]), style = Stroke(2.2f * u)) }
            else if (close >= 0) { val s = pieces[who[close]]; val miss = b.slips[close].miss(s.deg); val bad = if (miss == null) -1 else s.deg.indexOf(miss.second); val at = View.fit(s.ps, Rect(0f, 0f, w, h - shelf), 34 * u, 20 * u); drawPath(pathOf(b.pane.ps.map(v::at)), Hue.lead.copy(alpha = 0.10f))
                glass(pathOf(s.ps.map(at::at)), if (miss == null) GLASSES[close % 4] else Tint.CLEAR, u, lift = 16f); plotOf(at).let { plot -> plot.sides(s.ps); names(plot, told, (0..2).map { k -> inCorner("${s.deg[k]}°", s.ps[(k + 2) % 3], s.ps[k], s.ps[(k + 1) % 3], color = if (k == bad) Hue.ruby else Hue.ink, size = if (k == bad) 21f else 18f, key = "c$close$k") }, paper = Color(0xFFF1EDE4)) } }
            else { val apart = min(1f, g * 4)
                // The pieces stay on the bench with all their corners told, so the learner can see where each line really landed.
                val tags = pieces.indices.flatMap { o -> val s = pieces[o]; val i = who.indexOf(o); val good = i < 0 || b.slips[i].miss(s.deg) == null; val bad = if (good) -1 else s.deg.indexOf(b.slips[i].miss(s.deg)!!.second); val ps = s.ps.map { it + (centroid(s.ps) - centroid(b.pane.ps)).unit * (9.0 * apart) }; glass(pathOf(ps.map(v::at)), if (good) GLASSES[maxOf(i, 0) % 4] else Tint.CLEAR, u); val room = 2 * area(ps) / perimeter(ps) * v.u; if (i >= 0 && !good && room in 9 * u..27 * u && run > 0.9f) stamp(set, "${i + 1}", v.at(centroid(ps)), u, Color.White, WINDOW, size = 13f)
                    if (room < 27 * u) emptyList() else (0..2).map { k -> inCorner("${s.deg[k]}°", ps[(k + 2) % 3], ps[k], ps[(k + 1) % 3], color = if (k == bad) Hue.ruby else Hue.ink, size = if (k == bad) 18f else 15f, key = "$o$k") } }
                if (run > 0.5f) names(plotOf(v), told, tags, paper = Color(0xFFF1EDE4)) }
            if (snapped) for ((i, o) in who.withIndex()) { val s = pieces[o]; val pane = slot(i).let { Rect(it.left + 7 * u, it.top + 7 * u, it.right - 7 * u, it.top + (it.height - 14 * u) * 0.60f) }; val at = View.fit(s.ps, pane, 9 * u, 9f * u); val mid = centroid(b.pane.ps); val apart = (centroid(s.ps) - mid).unit * 10.0; val ps = s.ps.map { mix(v.at(it + apart * min(1.0, g * 5.0)), at.at(it), part(run, 0.25f, 0.95f)) }; val miss = b.slips[i].miss(s.deg); glass(pathOf(ps), if (miss == null) GLASSES[i % 4] else Tint.CLEAR, u, lift = 14 * 4 * run * (1 - run))
                if (run > 0.96f && miss != null) { val k = s.deg.indexOf(miss.second); val a = (s.ps[(k + 1) % 3] - s.ps[k]).dir; val r = 26 * u; if (miss.first > miss.second) bare(ps[k], a + miss.second, (miss.first - miss.second).toDouble(), r, u) else bare(ps[k], a + miss.first, (miss.second - miss.first).toDouble(), r, u); drawCircle(Hue.ruby, 3 * u, ps[k]) }
                // A small lens on every slip: its piece can be held close.
                if (run > 0.96f) { val c = Offset(pane.right - 6 * u, pane.top + 6 * u); drawCircle(PAPER, 10 * u, c); drawCircle(if (close == i) Hue.ruby else WINDOW, 5 * u, c - Offset(1.4f * u, 1.4f * u), style = Stroke(2.2f * u)); drawLine(if (close == i) Hue.ruby else WINDOW, c + Offset(2.4f * u, 2.4f * u), c + Offset(6.5f * u, 6.5f * u), 2.8f * u, androidx.compose.ui.graphics.StrokeCap.Round) } } }
        if (!snapped) { for ((i, k) in plan.open()) QuietSpot(if (pieces[i].known[k]) "Corner of ${pieces[i].deg[k]} degrees" else "Corner not yet known, piece ${i + 1}", seatOf(pieces[i], k), 44.dp) { plan.add(i, k); sounds.note(520.0, 40, 0.1f) }; for (i in plan.cuts.indices) if (i != plan.picked) QuietSpot("Line ${i + 1}", v.at(plan.line(i).let { (it.first + it.second) / 2.0 }), 40.dp) { plan.picked = i } }
        for ((i, s) in b.slips.withIndex()) QuietSpot(spokenSlip(i, s) + if (snapped) (if (s.miss(pieces[who[i]].deg) == null) ", filled" else ", not filled") + ". Look at its piece" else "", slot(i).center, 48.dp) { if (snapped) look(i) } } }

internal fun spokenSlip(i: Int, s: Slip) = "Slip ${i + 1}: " + s.want.withIndex().joinToString(" and ") { (k, a) -> if (k == s.outside) "${180 - a} degrees outside" else "$a degrees" }
/** What the first misfit means, in degrees that stay bare or stick out. */
private fun misses(b: Board, pieces: List<Slab>, who: List<Int>): String { val bad = b.slips.indices.filter { !b.slips[it].fits(pieces[who[it]].deg) }; val (want, have) = b.slips[bad[0]].miss(pieces[who[bad[0]]].deg)!!; val o = abs(want - have); return "Slip ${bad[0] + 1} wants '$want°' and got $have°: " + (if (have < want) "$o° stays bare." else "$o° too much.") }
/** The slips: paper under a small window frame. */
private fun DrawScope.tickets(b: Board, slot: (Int) -> Rect, u: Float, set: GeoSetter, snapped: Boolean) { for ((i, s) in b.slips.withIndex()) { val r = slot(i); val o = CornerRadius(9 * u); drawRoundRect(Color.Black.copy(alpha = 0.14f), r.topLeft + Offset(2 * u, 4 * u), r.size, o); drawRoundRect(PAPER, r.topLeft, r.size, o); val pane = Rect(r.left + 7 * u, r.top + 7 * u, r.right - 7 * u, r.top + (r.height - 14 * u) * 0.60f); drawRoundRect(if (snapped) Color(0xFFFFF6DC) else Color(0xFFE6E3DA), pane.topLeft, pane.size, CornerRadius(5 * u)); drawRoundRect(WINDOW, pane.topLeft, pane.size, CornerRadius(5 * u), style = Stroke(3 * u))
        if (!snapped) stamp(set, "${i + 1}", pane.center, u, Color.White, WINDOW, size = 15f); val room = r.bottom - 7 * u - pane.bottom; val texts = s.want.withIndex().map { (k, a) -> if (k == s.outside) "${180 - a}° outside" else "$a°" }; val narrow = r.width < 92 * u || s.outside >= 0
        if (!narrow && texts.size == 2) stamp(set, texts.joinToString(" & "), Offset(r.center.x, pane.bottom + room * 0.52f), u, ground = Color.Transparent, size = 16f) else if (texts.size == 3) { stamp(set, "${texts[0]} & ${texts[1]}", Offset(r.center.x, pane.bottom + room * 0.30f), u, ground = Color.Transparent, size = 15f); stamp(set, "& ${texts[2]}", Offset(r.center.x, pane.bottom + room * 0.76f), u, ground = Color.Transparent, size = 15f) } else for (k in 0..1) stamp(set, texts[k], Offset(r.center.x, pane.bottom + room * (0.30f + 0.46f * k)), u, ground = Color.Transparent, size = 15f) } }
/** The numbers someone at the bench has: the pane's stamps, and what the cutter was set to. Where a line lands there is a question mark. */
private fun DrawScope.stamps(b: Board, plan: Plan, v: View, u: Float, set: GeoSetter) { val ps = b.pane.ps; fun away(p: P, c: P) = v.at(p) + (v.at(p) - v.at(c)).let { it / it.getDistance() } * (27 * u)
    val c = centroid(ps); for (i in 0..2) stamp(set, if (b.pane.known[i]) deg(b.pane.deg[i]) else "?", away(ps[i], c), u, if (b.pane.known[i]) Hue.ink else Hue.ruby, size = 16f)
    for (i in plan.cuts.indices) { val s = plan.slab(i); val k = plan.cuts[i].corner; val x = plan.cuts[i].x; val (m, n) = plan.shown(i); val a = (s.ps[(k + 1) % 3] - s.ps[k]).dir; val at = v.at(s.ps[k]); val on = i == plan.picked; val (_, y) = plan.line(i); if (on) { m?.let { stamp(set, deg(it), at + ray(a + x / 2.0) * seat(x.toDouble(), 15 * u, 42 * u, 74 * u), u, Tint.AMBER.deep, size = 15f) }; n?.let { stamp(set, deg(it), at + ray(a + x + (s.deg[k] - x) / 2.0) * seat((s.deg[k] - x).toDouble(), 15 * u, 42 * u, 74 * u), u, Tint.BLUE.deep, size = 15f) } }
        val far = (y - s.ps[k]).unit; stamp(set, "?", v.at(y + far * (16.0 * u / v.u)), u, Hue.ruby, size = 15f) } }

/** Level seven: cut a pane, choose what each slip tells, and the phone counts in how many ways it could be filled. */
@Composable
internal fun WriteOrder(stage: Stage, done: (String) -> Unit) { val pane = remember { listOf(Slab.of(60, 40), Slab.of(50, 70), Slab.of(45, 75)).random(stage.rng).let { it.lying(stage.sit(it.ps, room = 0.0)) } }; val plan = remember { Plan(Board(3, pane, emptyList(), listOf(Cut(0, 2, 5), Cut(0, 2, 5)))) }; var snapped by remember { mutableStateOf(false) }; var told by remember { mutableStateOf(emptyMap<Int, Set<Int>>()) }; var ways by remember { mutableIntStateOf(-1) }; val pieces = plan.pieces; val sounds = LocalSounds.current; val ready = snapped && pieces.indices.all { told[it].orEmpty().size == 2 }
    val say = when { ways == 1 -> "Ella finds just 'one' way. That is a real order!"; ways > 1 -> "Ella could fill it in '$ways' ways. Hide other corners: are fewer left?"; ready -> "Each slip hides one corner. How many ways will Ella find?"; snapped -> "For 'each' piece tap the two corners that go on its slip."; plan.full -> "Set both lines, then snap your own pieces."; else -> "Now 'you' write the order. Tap a corner and pencil in two cuts." }
    Floor(say, WORKSHOP, high = ONE, pad = { if (snapped) { for (i in pieces.indices) { val s = pieces[i]; Bar { for (k in 0..2) Tab(deg(s.deg[k]), on = k in told[i].orEmpty(), says = "Piece ${i + 1}, corner of ${s.deg[k]} degrees") { val now = told[i].orEmpty(); told = told + (i to if (k in now) now - k else (now + k).toList().takeLast(2).toSet()); ways = -1 } } }
        Bar { if (ways >= 0) Tab("Enough") { done(plan.sum) }; Go("Give it to Ella", ready && ways < 0) { ways = solutions(pane.deg, 2, pieces.indices.map { i -> Slip(told[i]!!.map { pieces[i].deg[it] }) }).size; if (ways == 1) sounds.good() else sounds.note(600.0) } } }
        else { val i = plan.picked; val any = i in plan.cuts.indices; Bar { Tab("−5°", enabled = any, says = "Turn the cutter 5 degrees less") { plan.step(i, -5) }; Tab("+5°", enabled = any, says = "Turn the cutter 5 degrees more") { plan.step(i, 5) }; Tab("Rub out", enabled = any) { plan.rub() }; Go("Snap", plan.full) { snapped = true; sounds.pop() } } } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val v = remember(w, h) { View.fit(pane.ps, Rect(0f, 0f, w, h), 46 * d, d * 1.5f) }; val set = rememberGeo(); fun seatOf(s: Slab, k: Int) = v.at(s.ps[k]) + ray((s.ps[(k + 1) % 3] - s.ps[k]).dir + s.ps.inside(k) / 2) * (25 * d)
        fun angleAt(s: Slab, k: Int, p: Offset): Int { val a = norm((v.back(p) - s.ps[k]).dir - (s.ps[(k + 1) % 3] - s.ps[k]).dir); return ((if (a > 270) 0.0 else a) / 5).roundToInt() * 5 }
        fun corner(p: Offset) = plan.open().minByOrNull { (seatOf(pieces[it.first], it.second) - p).getDistance() }?.takeIf { near(seatOf(pieces[it.first], it.second), p, 42 * d) }
        val hold = remember { intArrayOf(-1) }
        Canvas(Modifier.fillMaxSize().testTag("bench").semantics { contentDescription = "A pane with corners ${pane.deg.joinToString(", ")} degrees." }.finger(onDown = { p -> hold[0] = if (snapped) -1 else plan.cuts.indices.firstOrNull { val (_, y) = plan.line(it); near(v.at(y), p, 30 * d) } ?: -1; !snapped }, onMove = { p, _ -> val i = hold[0]; if (i in plan.cuts.indices) { val s = plan.slab(i); plan.move(i, angleAt(s, plan.cuts[i].corner, p)) } }, onUp = { p, tapped -> if (tapped && hold[0] < 0) corner(p)?.let { plan.add(it.first, it.second) } })) { val u = d; daylight(u)
            if (!snapped) { glass(pathOf(pane.ps.map(v::at)), Tint.CLEAR, u); for (i in plan.cuts.indices) { val (x, y) = plan.line(i); pencil(v.at(x), v.at(y), u, if (i == plan.picked) Hue.ruby else Hue.ink, 2.8f); drawCircle(Hue.ink, 4 * u, v.at(y)) }; stamps(plan.board, plan, v, u, set) }
            else for ((i, s) in pieces.withIndex()) { val ps = s.ps.map { it + (centroid(s.ps) - centroid(pane.ps)).unit * 8.0 }; glass(pathOf(ps.map(v::at)), GLASSES[i], u); stamp(set, "${i + 1}", v.at(centroid(ps)), u, Color.White, WINDOW, size = 15f) } }
        if (!snapped) for ((i, k) in plan.open()) QuietSpot(if (pieces[i].known[k]) "Corner of ${pieces[i].deg[k]} degrees" else "Corner not yet known, piece ${i + 1}", seatOf(pieces[i], k), 44.dp) { plan.add(i, k) } } }
