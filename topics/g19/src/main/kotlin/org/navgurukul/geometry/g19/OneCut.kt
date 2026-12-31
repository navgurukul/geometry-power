package org.navgurukul.geometry.g19

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.carry
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.foot
import org.navgurukul.geometry.core.geo.signedArea
import org.navgurukul.geometry.core.math.r
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.grip
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.math.roundToInt

// "One cut, three alike": cut a square-cornered sheet straight to its long side, and nest all three triangles in one corner.

private val SMALL = Color(0xFFFF9F87); private val MIDDLE = Color(0xFF7ED6C5); private val WHOLE = Color(0xFFFFFDF6); private val TINT = listOf(SMALL, MIDDLE, WHOLE)

@Composable
internal fun OneCut(stage: Stage) { val sheet = remember { val m = stage.sits(Sheet3.FIRST.whole, 0.0); m to Sheet3.FIRST }; var part by remember { mutableStateOf("CUT") }; val s = sheet.second; val m = sheet.first
    fun end() = stage.done(Keepsake("Cut a right-angled triangle from its square corner straight to the long side: both pieces have the 'shape' of the whole.", if (stage.depth >= 3) "cut × cut = 9 × 16" else "△ACD ~ △CBD ~ △ABC", "15-20-25 falls into 9-12-15 and 12-16-20. The cut, 12, is the middle side of one and the short side of the other."))
    when (part) { "CUT" -> Cutting(stage, s, m) { part = "NEST" }; "NEST" -> Nesting(stage, s, m) { part = "TABLE" }; "TABLE" -> Listing(stage, s, m) { part = if (stage.depth >= 3) "BOTH" else "ASK" }; "BOTH" -> TwoJobs(stage) { end() }; else -> { NewSheet(stage) { end() } } } }

// ------------------------------------------------------------------------------------------------ the cut

@Composable
private fun Cutting(stage: Stage, s: Sheet3, m: (P) -> P, onNext: () -> Unit) { val t = Hue.table; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val names = rememberNames(); val path = remember { Path() }; val ps = remember { s.whole.map(m) }; val d = remember { m(s.d) }; var k by remember { mutableDoubleStateOf(if (stage.rng.nextBoolean()) 0.30 else 0.90) }; var moved by remember { mutableStateOf(false) }; var cut by remember { mutableStateOf(false) }; var bad by remember { mutableStateOf(false) }; val open = rememberEase(0.0, stage.still)
    val e = if (cut) d else mix(ps[0], ps[1], k); val deg = angle(ps[0], e, ps[2]); val at = (s.a far s.d) / (s.a far s.b)
    fun to(x: Double) { if (cut) return; k = x.coerceIn(0.06, 0.94); moved = true; bad = false }
    fun snip() { if (abs(deg - 90) <= 3) { cut = true; sounds.pop(); open.go(1.0, 800) } else { bad = true; sounds.thud() } }
    val why = stage.depth >= 3
    Place(t, if (cut) (if (why) "Only here do both pieces get a 'square corner', like the sheet. So one cut may give three alike." else "One cut, two pieces. With the whole sheet that makes '3 triangles'.") else if (why) "Where must a cut from the square corner land, so that 'both' pieces have the shape of the whole sheet?" else "Cut from the square corner 'straight' to the long side, the shortest way.", if (cut) "" else if (bad) (if (why) "Here they get corners of ${deg.roundToInt()}° and ${180 - deg.roundToInt()}°, but the sheet has one of 90°." else "It meets the long side at ${deg.roundToInt()}°, but straight across is 90°.") else "Pull the end of the cut along the long side.", pad = {
        if (cut) Go(t, "Next", !open.busy, onNext) else { Line { Key("End towards the left", Icon.LEFT) { val r = ps[1].x > ps[0].x; to(k + if (r) -0.02 else 0.02); buzz() }; Plate("${deg.roundToInt()}°"); Key("End towards the right", Icon.RIGHT) { val r = ps[1].x > ps[0].x; to(k + if (r) 0.02 else -0.02); buzz() } }; Go(t, "Cut", moved) { snip() } } }) { area -> val dens = LocalDensity.current; val plot = remember(area) { fitIn(ps, Rect(Offset.Zero, area), 40 * dens.density) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A sheet with a square corner and sides 15, 20 and 25. The cut meets the long side at ${deg.roundToInt()}°"; shows(Seen("CUT", plot::at, listOf(ps[0], ps[1], d), e)) }.fingerFor(cut, { !cut }, { o, _ -> val f = foot(plot.back(o), ps[0], ps[1]); to(((f - ps[0]) dot (ps[1] - ps[0])) / (ps[1] - ps[0]).len.let { it * it }) })) { plot.ink.clear(); val c = centroid(ps)
            if (!cut) { piece(path, plot, ps, WHOLE); corner(plot, ps[0], ps[2], ps[1], Hue.CORNER[2]); val x = plot.at(ps[2]); val y = plot.at(e); dashed(x, y, Hue.coral, 3.5f, 9f, 7f); plot.ink.line(x, y, 6f); corner(plot, ps[0], e, ps[2], Hue.coral, square = abs(deg - 90) <= 1); grab(y, plot.at(ps[1]) - plot.at(ps[0])) }
            else { val u = (ps[1] - ps[0]).unit * (1.3 * open.v); val one = listOf(ps[2], ps[1], d).map { it + u }; val two = listOf(ps[0], ps[2], d).map { it - u }; piece(path, plot, one, SMALL); piece(path, plot, two, MIDDLE); corner(plot, one[0], one[2], one[1], Hue.CORNER[2]); corner(plot, two[0], two[2], two[1], Hue.CORNER[2]) }
            val u = if (cut) (ps[1] - ps[0]).unit * (1.3 * open.v) else P.O; names(plot, names, listOfNotNull(onSide("15", ps[1] + u, ps[2] + u, c, Hue.card), onSide("20", ps[0] - u, ps[2] - u, c, Hue.card), if (cut) onSide(num(s.cut), ps[2] + u, d + u, ps[1], Color(0xFFA8214F), 20f, "cut") else onSide("25", ps[0], ps[1], c, Hue.card)), t.mid) }
        if (!cut) QuietSpot("The end of the cut", plot.at(e)) {} } }

// ------------------------------------------------------------------------------------------------ nesting: turn, flip and pin until like sides lie on like sides

@Composable
private fun Nesting(stage: Stage, s: Sheet3, m: (P) -> P, onNext: () -> Unit) { val t = Hue.table; val sounds = LocalSounds.current; val names = rememberNames(); val path = remember { Path() }; val whole = remember { s.whole.map(m) }; val pieces = remember { listOf(s.small.map(m), s.middle.map(m)) }; val home = remember { listOf(listOf(s.nearB, s.cut, s.short.r), listOf(s.cut, s.nearA, s.mid.r)).map { row -> val k = row[2].toDouble() / s.long; whole.map { whole[0] + (it - whole[0]) * k } } }
    var which by remember { mutableIntStateOf(if (stage.depth >= 3) 1 else 0) }; var pin by remember { mutableIntStateOf(1) }; var turn by remember { mutableDoubleStateOf(stage.rng.nextInt(80, 150).toDouble()) }; var flip by remember { mutableStateOf(false) }; val fly = rememberEase(0.0, stage.still); val given = stage.depth < 3; var started by remember { mutableStateOf(false) }; var told by remember { mutableStateOf("") }; val placed = remember { mutableStateListOf<Int>() }; val held = remember { Held() }; var settle by remember { mutableStateOf<Pair<List<P>, List<P>>?>(null) }; var path1 by remember { mutableStateOf<Move?>(null) }
    /** Piece [i] with its corner [pin] on corner A of the whole, turned by [turn] and perhaps flipped. */
    fun now(i: Int): List<P> { val p = pieces[i]; val q = p[pin]; val f = if (flip) Move.flip(q, q + P(0.0, 1.0)) else Move.STAY; val g = f then Move.spin(q, turn); return p.map { g.apply(it) - q + whole[0] } }
    fun free() { pin = 1; turn = 100.0; flip = false; told = "" }
    /** Does the piece fill corner A? And do its like sides lie on like sides, so that the last ones face the same way? */
    fun land() { val i = which; val x = now(i); val u = (0..2).filter { it != pin }.map { x[it] - whole[0] }; val a = whole[1] - whole[0]; val b = whole[2] - whole[0]; fun off(p: P, q: P) = angle(whole[0] + p, whole[0], whole[0] + q)
        val fits = off(u[0], a) < 9 && off(u[1], b) < 9 || off(u[0], b) < 9 && off(u[1], a) < 9; val right = pin == 0 && off(x[1] - x[0], a) < 9 && off(x[2] - x[0], b) < 9
        if (right) { val step = home[i]; fly.set(0.0); val from = x; settle = from to step; fly.go(1.0, 260) { placed += i; settle = null; sounds.good(); told = ""; if (i == 1 && !given && 0 !in placed) { which = 0; free(); turn = 200.0 } } }
        else if (fits) { told = "This corner fits, but the far sides 'cross'. Flip the piece over."; sounds.thud() } else told = "" }
    val done = placed.size == 2; val auto = given && 0 !in placed
    fun send() { started = true; val mv = carry(pieces[0], home[0], mayGrow = false, slack = 0.02); settle = pieces[0] to home[0]; path1 = mv; fly.go(1.0, 1500) { placed += 0; settle = null; path1 = null; which = 1; sounds.pop() } }
    Place(t, if (done) "All three sit in 'one corner', and their far sides face the same way. Three sizes, 'one shape'." else if (auto) "Do the pieces have the 'shape' of the whole sheet? Watch the small one: turned, then laid in its corner." else told.ifEmpty { "Now ${if (which == 1) "the bigger" else "the small"} piece. Turn it and flip it until it nests in the 'same corner'." }, if (done || auto) "" else if (told.isEmpty()) "Tap a corner of it to pin that one." else "", low = 260, pad = {
        if (done) Go(t, "Next", !fly.busy, onNext) else if (auto) Go(t, "Lay it in", !started) { send() } else Line { Key("Turn it left", Icon.ANTI) { turn += 5; land() }; Key("Turn it right", Icon.CLOCK) { turn -= 5; land() }; Key("Flip it over", Icon.FLIP, repeats = false) { flip = !flip; land() }; Card("Next corner") { pin = (pin + 1) % 3; land() } } }) { area -> val dens = LocalDensity.current
        val plot = remember(area) { val r = s.mid.toDouble() * 0.68; fitIn(whole + (0..7).map { whole[0] + P.polar(r, it * 45.0) }, Rect(Offset.Zero, area), 12 * dens.density) }; val live = !done && !auto && settle == null
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "The whole sheet, and ${if (done) "both pieces nested in one corner" else "a piece pinned at that corner, turned"}"; shows(Seen("NEST", plot::at, listOf(whole, pieces[which.coerceAtMost(1)]), listOf(which, pin, flip, turn))) }
            .grip({ plot }, one = true, onEnd = { g -> if (live) { val o = plot.at(g.to[0]); val x = now(which); val tapped = !g.two && (o - plot.at(g.from[0])).getDistance() < 6 * dens.density; val j = (0..2).filter { it != pin }.minByOrNull { (plot.at(x[it]) - o).getDistance() }?.takeIf { tapped && (plot.at(x[it]) - o).getDistance() < 30 * dens.density }; if (j != null) { pin = j; sounds.pop() }; land() } }) { g -> if (live) { val f = g.from.first(); val o = g.to.first(); held.take(g.from, turn); turn = held.turn + if (g.from.size > 1) g.turn else (o - whole[0]).dir - (f - whole[0]).dir } }) { plot.ink.clear()
            piece(path, plot, whole, WHOLE, shade = 3f); corner(plot, whole[1], whole[0], whole[2], Hue.CORNER[0], 1, size = 26.dp)
            for (i in placed.sortedDescending()) { piece(path, plot, home[i], TINT[i], shade = 2f); corner(plot, home[i][1], home[i][0], home[i][2], Hue.CORNER[0], 1, size = 26.dp) }
            val st = settle; if (st != null) { val x = path1?.let { mv -> pieces[0].map { p -> mv.part(p, fly.v) } } ?: List(3) { mix(st.first[it], st.second[it], fly.v) }; piece(path, plot, x, TINT[which]) } else if (auto) { piece(path, plot, pieces[0], TINT[0]); piece(path, plot, pieces[1], TINT[1].copy(alpha = 0.5f)) }
            else if (!done) { val x = now(which); piece(path, plot, x, TINT[which].copy(alpha = 0.92f)); for (j in 0..2) corner(plot, x[(j + 1) % 3], x[j], x[(j + 2) % 3], Hue.CORNER[j], j + 1, size = 19.dp); ringOn(plot.at(whole[0]), 10f); val far = (0..2).filter { it != pin }.maxBy { x[it] far whole[0] }; val room = Rect(Offset.Zero, area).deflate(24.dp.toPx()); val hold = listOf(0.72, 0.62, 0.52, 0.42, 0.34).firstOrNull { room.contains(plot.at(mix(x[pin], x[far], it))) } ?: 0.3; grab(plot.at(mix(x[pin], x[far], hold)), (plot.at(x[far]) - plot.at(x[pin])).let { Offset(-it.y, it.x) }) } }
        if (live) { val x = now(which); for (j in 0..2) if (j != pin && Rect(Offset.Zero, area).contains(plot.at(x[j]))) QuietSpot("Pin corner ${j + 1} of the piece", plot.at(x[j]), 44.dp) { pin = j; land() } } } }

// ------------------------------------------------------------------------------------------------ the table

@Composable
private fun Cell(text: String, on: Boolean, lit: Boolean, says: String, onTap: () -> Unit) = Press(onTap, Modifier.widthIn(min = 66.dp).heightIn(min = 48.dp).semantics { contentDescription = says }, color = if (lit) Hue.sun else Hue.paper, shape = RoundedCornerShape(10.dp), border = if (lit) Hue.card else Color(0x33000000), borderWidth = if (lit) 2.5.dp else 1.dp, enabled = on) { Geo(text, style = display(20.sp, Hue.card)) }

@Composable
private fun Listing(stage: Stage, s: Sheet3, m: (P) -> P, onNext: () -> Unit) { val t = Hue.table; val sounds = LocalSounds.current; val names = rememberNames(); val path = remember { Path() }; val found = remember { mutableStateListOf<Pair<Int, Int>>() }; var miss by remember { mutableStateOf(false) }; val ps = remember { s.whole.map(m) }; val d = remember { m(s.d) }; val heads = listOf("small", "bigger", "whole"); val cols = listOf("short", "middle", "long"); val done = found.size == 2
    Place(t, if (done) "The same cut has 'two jobs': the middle side of one piece, the short side of the other." else "The cut is '12' long. Find it 'twice' in the table, once for each piece.", if (miss) "That side is not the cut." else if (done) "In every row: times 1⅓, then times 1¼." else "", low = 170, pad = {
        Column(Modifier.widthIn(max = 380.dp).fillMaxWidth(), Arrangement.spacedBy(5.dp)) { Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly, Alignment.CenterVertically) { Box(Modifier.widthIn(min = 66.dp)); for (c in cols) Box(Modifier.widthIn(min = 66.dp), Alignment.Center) { Geo(c, style = sans(15.sp, t.ink, FontWeight.SemiBold, TextAlign.Center)) } }
            for (i in 0..2) Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly, Alignment.CenterVertically) { Box(Modifier.widthIn(min = 66.dp).heightIn(min = 40.dp).background(TINT[i], RoundedCornerShape(10.dp)).border(1.dp, Color(0x55000000), RoundedCornerShape(10.dp)), Alignment.Center) { Geo(heads[i], style = sans(15.sp, Hue.card, FontWeight.SemiBold)) }
                for (j in 0..2) { val v = num(s.table[i][j]); Cell(v, !done, (i to j) in found, "${heads[i]} triangle, ${cols[j]} side, $v") { if (s.table[i][j] == s.cut) { if ((i to j) !in found) { found += i to j; miss = false; if (found.size == 2) sounds.good() else sounds.pop() } } else { miss = true; sounds.thud() } } } } }
        if (done) Go(t, "Next", onTap = onNext) }) { area -> val dens = LocalDensity.current; val u = (ps[1] - ps[0]).unit * 1.2; val one = listOf(ps[2], ps[1], d).map { it + u }; val two = listOf(ps[0], ps[2], d).map { it - u }; val plot = remember(area) { fitIn(one + two, Rect(Offset.Zero, area), 30 * dens.density) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "The two pieces, 9-12-15 and 12-16-20"; shows(Seen("TABLE", plot::at)) }) { plot.ink.clear(); piece(path, plot, one, SMALL); piece(path, plot, two, MIDDLE); for ((x, on) in listOf(one to ((0 to 1) in found), two to ((1 to 0) in found))) { for (j in 0..2) corner(plot, x[(j + 1) % 3], x[j], x[(j + 2) % 3], Hue.CORNER[j], j + 1, size = 17.dp); if (on) { val (p, q) = if (x === one) x[0] to x[2] else x[1] to x[2]; drawLine(Hue.sun, plot.at(p), plot.at(q), 6.dp.toPx(), StrokeCap.Round) } }
            val c1 = centroid(one); val c2 = centroid(two); names(plot, names, onSide("9", one[1], one[2], c1, Hue.card), onSide("12", one[0], one[2], one[0] + one[2] - c1, Hue.card, key = "x"), onSide("15", one[0], one[1], c1, Hue.card), onSide("12", two[1], two[2], two[1] + two[2] - c2, Hue.card, key = "y"), onSide("16", two[0], two[2], c2, Hue.card), onSide("20", two[0], two[1], c2, Hue.card), paper = t.mid) } } }

// ------------------------------------------------------------------------------------------------ depth 2: another sheet. depth 3: the cut from the two parts of the long side

@Composable
private fun NewSheet(stage: Stage, onEnd: () -> Unit) { val s = remember { listOf(Sheet3(30, 40, 50), Sheet3(6, 8, 10), Sheet3(9, 12, 15), Sheet3(21, 28, 35)).random(stage.rng) }; val q = remember { Told("which-side", 0.55, num(s.cut), mapOf(Bug.ADD to num(s.short.r + 12.r - 15.r)).filterValues { !it.startsWith("−") }) }
    CutQuestion(stage, q, s, "A new sheet of the same shape, ${s.short}-${s.mid}-${s.long}. How long is the 'cut' from its square corner?", "Every side is ${num(s.long.r / 25.r)} times the first sheet's, so the cut is too: 12 ${times(s.long.r / 25.r)} = '${num(s.cut)}'.", true, onEnd) }
@Composable
private fun TwoJobs(stage: Stage, onEnd: () -> Unit) { var why by remember { mutableStateOf(true) }; val pair = remember { listOf(4 to 9, 9 to 16, 4 to 16, 9 to 25, 3 to 12, 5 to 20, 16 to 25).filter { it != (9 to 16) }.random(stage.rng) }; val cut = kotlin.math.sqrt(pair.first * pair.second.toDouble()).roundToInt(); val s = remember { Loose(pair.first, pair.second, cut) }
    val q = remember { Told("which-side", 0.80, "$cut", mapOf(Bug.ADD to num(rat(pair.first + pair.second, 2))), 3) }
    if (why) CutPicture(stage, Loose(9, 16, 12), "In the small piece, short to middle is 9 to 12. In the bigger one it is '12 to 16'.", "9 → 12 → 16: times 1⅓, and times 1⅓ again.", "12") { Go(Hue.table, "Use it") { why = false } }
    else CutQuestion(stage, q, s, "Another right-angled sheet. The cut parts its long side into ${pair.first} and ${pair.second}. How long is the 'cut'?", "From ${pair.first} to the cut, and from the cut to ${pair.second}: the 'same' number of times.|${pair.first} → '$cut' → ${pair.second}, each ${times(rat(cut, pair.first))}", false, onEnd) }

/** A sheet by the two parts of its long side and the cut. */
internal class Loose(val nearB: Int, val nearA: Int, val cut: Int) { val ps = listOf(P(nearA.toDouble(), 0.0), P(-nearB.toDouble(), 0.0), P(0.0, cut.toDouble())); val d = P.O; val turns = signedArea(ps) > 0 }
@Composable
private fun CutPicture(stage: Stage, s: Loose, say: String, under: String, cut: String, labels: Boolean = false, sheet: Sheet3? = null, pad: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) { val t = Hue.table; val names = rememberNames(); val path = remember { Path() }; val fig = remember(s) { val m = stage.sits(s.ps, 0.0); (s.ps + s.d).map(m) }
    Place(t, say, under, pad = pad) { area -> val dens = LocalDensity.current; val plot = remember(area, fig) { fitIn(fig, Rect(Offset.Zero, area), 36 * dens.density) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A right-angled sheet with a straight cut from its square corner" }) { plot.ink.clear(); val (a, b, c, d) = fig; piece(path, plot, listOf(c, b, d), SMALL); piece(path, plot, listOf(a, c, d), MIDDLE); corner(plot, a, c, b, Hue.CORNER[2], size = 15.dp); corner(plot, a, d, c, Hue.CORNER[2], size = 15.dp); val m = centroid(listOf(a, b, c))
            names(plot, names, (if (sheet == null) listOf(onSide("${s.nearB}", b, d, m, Hue.card), onSide("${s.nearA}", d, a, m, Hue.card)) else listOf(onSide("${sheet.short}", b, c, m, Hue.card), onSide("${sheet.mid}", a, c, m, Hue.card), onSide("${sheet.long}", a, b, m, Hue.card))) + onSide(cut, c, d, a, t.glow, 22f), t.mid) } } }
@Composable
private fun CutQuestion(stage: Stage, q: Told, s: Any, task: String, after: String, whole: Boolean, onEnd: () -> Unit) { val t = Hue.table; val turn = remember { stage.asked(); Turn(stage, q) }; var text by remember { mutableStateOf("") }; val sounds = LocalSounds.current; val shape = remember { if (s is Sheet3) Loose(9, 16, 12) else s as Loose }; val truth = remember { org.navgurukul.geometry.core.geo.Exact.parse(q.answer)!!.rational!! }
    CutPicture(stage, shape, if (turn.told) after.substringBefore("|") else task, if (turn.unread) "Write a number." else if (turn.told) after.substringAfter("|", "") else "", if (turn.told) q.answer else "?", sheet = s as? Sheet3) { if (turn.told) Go(t, "Keep this", onTap = onEnd) else { Digits(text, "") { text = it; turn.unread = false }; Go(t, "Check", text.isNotEmpty()) { turn.type(text, truth); if (turn.right) sounds.good() else if (turn.told) sounds.thud() } } } }
