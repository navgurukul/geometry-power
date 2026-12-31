package org.navgurukul.geometry.g18

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.holds
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.PI

// "Why don't the sides bend?": one triangle, its nail at the corner C, is laid again and again until it fills the bigger one.

/** The three corners of a tile have three colours and three kinds of mark, so that they are told apart without colour too. */
private val CORNER = listOf(Color(0xFFD93A24), Color(0xFF1F6FD0), Color(0xFF1E8A4C))
private val FACE = listOf(Color(0xFFF6C65B), Color(0xFF8FD3C8))

/** The nail corner and the two sides out of it, [u] to A and [v] to B, as this learner's eye needs them turned. */
internal class Lay(stage: Stage) { private val l = stage.pose(); private val deg = 62 - 14 * l.thin; private val turn = stage.rng.nextDouble(-16.0, 16.0) * (0.4 + l.tilt); val u: P = spin(P(1.0, 0.0), P.O, turn); val v: P = spin(P.polar(0.92 - 0.12 * l.thin, deg), P.O, turn); val look = Look.of(listOf(P.O, u, v)) }

/** The tile in hand: where its middle is and how far it is turned. */
private fun handAt(m: P, deg: Double, u: P, v: P): List<P> { val c = (u + v) / 3.0; return listOf(P.O, u, v).map { spin(it - c, P.O, deg) + m } }

private fun DrawScope.tile(path: Path, plot: Plot, ps: List<P>, up: Boolean, glow: Boolean = false, corners: Boolean = true) { shaped(path, plot, ps, FACE[if (up) 0 else 1], Color(0xFF3B2B18), 1.8f); val m = centroid(ps); for (i in 0..2) { val a = ps[i]; val b = ps[(i + 1) % 3]; drawLine(Color.White.copy(alpha = 0.5f), plot.at(mix(a, m, 0.13)), plot.at(mix(b, m, 0.13)), 1.6.dp.toPx()) }
    if (corners) for (i in 0..2) cornerMark(plot, ps, i); if (glow) shaped(path, plot, ps, null, Color.White, 3.4f) }
/** One, two or three arcs, in the colour of that corner. */
private fun DrawScope.cornerMark(plot: Plot, ps: List<P>, i: Int) { val o = ps[i]; val a = ps[(i + 1) % 3] - o; val b = ps[(i + 2) % 3] - o; val d0 = Math.atan2(a.y, a.x) * 180 / PI; var by = Math.atan2(b.y, b.x) * 180 / PI - d0; if (by > 180) by -= 360; if (by < -180) by += 360; val c = plot.at(o)
    for (n in 0..i) { val r = (9 + 5 * n).dp.toPx() * (plot.scale / 60.dp.toPx()).coerceIn(0.5f, 1.15f); drawArc(CORNER[i], (-d0).toFloat(), (-by).toFloat(), false, c - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(2.6.dp.toPx())) } }
/** A place beside the nail at the start, for its letter: the head of the nail would hide one written on the spot. */
private fun Plot.beside(px: Float) = back(at(P.O) + Offset(-px, -0.4f * px))
/** Square paving stones under the work. */
private fun DrawScope.paving() { val g = 58.dp.toPx(); var y = 0f; while (y < size.height) { var x = 0f; while (x < size.width) { drawRoundRect(Color.White.copy(alpha = 0.32f), Offset(x + 2, y + 2), Size(g - 4, g - 4), CornerRadius(5.dp.toPx())); x += g }; y += g } }

@Composable
internal fun NineTiles(stage: Stage) { val lay = remember { Lay(stage) }; var step by remember { mutableIntStateOf(if (stage.depth >= 4) -1 else 0) }; var n by remember { mutableIntStateOf(3) }; var guess by remember { mutableIntStateOf(0) }
    when (step) { -1 -> HowMany(stage, lay) { guess = it; step = 0 }; 0 -> LayTiles(stage, lay, 3, ella = stage.depth < 4, guess = guess) { step = 1 }; 1 -> FarSide(stage, lay) { step = 2 }; 2 -> { n = 4; LayTiles(stage, lay, 4, ella = false, done = 3) { step = 3 } }
        else -> HalfTiles(stage, lay) { stage.done(Keepsake("Sides stay straight and keep their direction, because the big shape is filled by equal copies of the small one.", "A′B′ = k × AB, and A′B′ ∥ AB", "9 tiles filled ×3. Along the far side lie 3 copies of AB.")) } } }

/** Deep learners guess first how many tiles ×3 needs. It is only a guess, so it is not reported; the tiles will tell. */
@Composable
private fun HowMany(stage: Stage, lay: Lay, onNext: (Int) -> Unit) { val t = Hue.floor; val names = rememberNames(); val path = remember { Path() }; var said by remember { mutableIntStateOf(0) }
    Place(t, "The dashed triangle's sides are '3 times' as long as the tile's. How many tiles will fill it: what do you guess?", low = 122, pad = { Stepper(t, if (said == 0) "tiles: ?" else "tiles: $said", "Fewer", "More", said != 2, said < 14) { said = if (said == 0) 3 else said + it }; Go(t, "Now let us lay them", said > 0) { onNext(said) } }) { area ->
        val tri = listOf(P.O, lay.u * 3.0, lay.v * 3.0); val pad = with(LocalDensity.current) { 40.dp.toPx() }; val plot = remember(area) { Plot.fit(tri, area, pad) }; Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "One tile with its corner at the nail C, and a dashed triangle three times as long"; shows(Seen("GUESS", plot::at, lay)) }) { paving(); val p = Plot(plot.rect, plot.bounds); dashed(path, p, tri); tile(path, p, listOf(P.O, lay.u, lay.v), true); nail(p.at(P.O)); names(p, names, name("C", p.beside(25.dp.toPx())), name("A", lay.u), name("B", lay.v)) } } }
private fun DrawScope.dashed(path: Path, plot: Plot, ps: List<P>) { path.again(3, true) { plot.at(ps[it]) }; drawPath(path, Color.White.copy(alpha = 0.55f)); drawPath(path, Hue.floor.ink, style = Stroke(2.6.dp.toPx(), join = StrokeJoin.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(9.dp.toPx(), 7.dp.toPx()))))
    for (i in ps.indices) plot.ink.line(plot.at(ps[i]), plot.at(ps[(i + 1) % ps.size]), 1.3f.dp.toPx()) }

/** Lays an n-fold triangle row by row. The pile lies below on the right; some places want the tile turned half round. */
@Composable
private fun LayTiles(stage: Stage, lay: Lay, n: Int, ella: Boolean, done: Int = 1, guess: Int = 0, onNext: () -> Unit) { val t = Hue.floor; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val names = rememberNames(); val path = remember { Path() }; val u = lay.u; val v = lay.v; val cells = remember { (1..n).flatMap(Cell::row) }; val put = remember { mutableStateListOf<Cell>().also { l -> l += cells.filter { it.row <= done } } }; var up by remember { mutableStateOf(true) }; val turn = rememberEase(0.0, stage.still); var hand by remember { mutableStateOf<P?>(null) }; val fly = rememberEase(1.0, stage.still); var flying by remember { mutableStateOf<Pair<Cell, P>?>(null) }; var odd by remember { mutableStateOf(false) }
    val row = cells.firstOrNull { it !in put }?.row ?: 0; val mine = !(ella && row == 2); val all = put.size == cells.size
    fun lay(c: Cell, from: P) { flying = c to from; put += c; fly.set(0.0); odd = false; fly.go(1.0, 260) { flying = null }; sounds.note(300.0 + 24 * put.size, 110); buzz(); if (put.size == cells.size) sounds.good() }
    fun flip() { up = !up; turn.go(if (up) 0.0 else 180.0, 260); sounds.pop() }
    fun drop(m: P, from: P) { val c = cells.filter { it.row == row && it !in put && it.up == up }.minByOrNull { centroid(it.corners(u, v)) far m }; if (c != null && centroid(c.corners(u, v)) far m < 0.62) { lay(c, m); hand = null } else { odd = cells.any { it.row == row && it !in put && it.up != up && centroid(it.corners(u, v)) far m < 0.62 }; hand = null; sounds.thud() } }
    val inRow = put.count { it.row == row }; val want = 2 * row - 1
    Place(t, when { all -> if (n == 3) (if (guess == 0) "'9 tiles': 1 + 3 + 5." else if (guess == 9) "Just as you guessed, '9 tiles': 1 + 3 + 5." else "You guessed $guess, but it takes '9 tiles': 1 + 3 + 5.") + " No gap, nothing left over, and every edge is straight." else "'16 tiles': 1 + 3 + 5 + 7. The sides are 4 tiles long now."; ella && row == 2 -> "The nail holds corner C. Ella lays the second row: that makes '×2'."; row == n && n == 3 -> "Now you: lay the third row, for '×3'."; n == 4 -> "All alone now: one more row, for '×4'."; else -> "Lay the ${if (row == 2) "second" else "third"} row, below the first." },
        when { all -> ""; odd -> "It must be turned 'half round' to fit there."; mine -> "Drag tiles from the pile, and turn some."; else -> "" }, low = 122, pad = {
        if (!all && !mine) Go(t, "Lay a tile", !fly.busy) { cells.firstOrNull { it.row == row && it !in put }?.let { c -> if (c.up != up) { up = c.up; turn.set(if (up) 0.0 else 180.0) }; lay(c, centroid(c.corners(u, v)) + P(1.2, -1.2)); if (put.none { it.row == 3 } && put.size == 4) { up = true; turn.set(0.0) } } }
        else if (!all) { Plate(t, "row $row: $inRow ${if (inRow == 1) "tile" else "tiles"}"); Line { Card("Turn it half round") { flip() }; Card("Put it down") { cells.firstOrNull { it.row == row && it !in put && it.up == up }?.let { c -> lay(c, centroid(c.corners(u, v)) + P(0.6, -0.6)) } ?: run { odd = true; sounds.thud() } } } }
        else { Plate(t, if (n == 3) "sides ×3, tiles ×9" else "sides ×4, tiles ×16"); Go(t, "Next", !fly.busy, onNext) } }) { area ->
        val d = LocalDensity.current; val big = listOf(P.O, u * n.toDouble(), v * n.toDouble()); val pad = with(d) { 34.dp.toPx() }; val pile = with(d) { Offset(area.width - 64.dp.toPx(), 76.dp.toPx()) }
        // The nail is above and the far side below, so the new row is always nearest to the hand.
        val down = remember { val far = (u + v).unit; -90 - Math.atan2(far.y, far.x) * 180 / PI }; val view = remember(area) { val ps = big.map { spin(it, P.O, down) }; Plot.fit(ps, Size(area.width, area.height), pad) }
        val see = { p: P -> spin(p, P.O, down) }; val back = { o: Offset -> spin(view.back(o), P.O, -down) }; val home = back(pile)
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Tiles in rows from the nail C. ${put.size} lie, and the row in hand is number $row"; shows(Seen(if (all) "FULL" else "LAY", { view.at(see(it)) }, listOf(put.toList(), cells, home, up), lay)) }.fingerFor(row to all, { o -> if (mine && !all && !turn.busy && (o - pile).getDistance() < with(d) { 62.dp.toPx() }) { hand = back(o); odd = false; true } else false }, { o, _ -> hand = back(o) }, { o, tap -> if (tap) { hand = null; flip() } else hand?.let { drop(it, home) } })) { paving(); val p = Plot(view.rect, view.bounds)
            dashed(path, p, big.map(see)); for (c in put) { val f = flying; val ps = c.corners(u, v); val s = if (f != null && f.first == c) { val m = centroid(ps); ps.map { it + (f.second - m) * (1 - smooth(fly.v)) } } else ps; tile(path, p, s.map(see), c.up, corners = n < 4 || c.row == 4) }
            nail(p.at(P.O)); if (!all && mine) { val at = hand; for (i in 2 downTo if (at == null) 0 else 1) tile(path, p, handAt(home + spin(P(0.05, 0.06), P.O, -down) * i.toDouble(), turn.v, u, v).map(see), up, corners = i == 0); if (at != null) tile(path, p, handAt(at, turn.v, u, v).map(see), up, glow = true) }
            names(p, names, name("C", p.beside(25.dp.toPx()))) } } }

/** Why the far side is straight, how long it is, and which way it runs. */
@Composable
private fun FarSide(stage: Stage, lay: Lay, onNext: () -> Unit) { val t = Hue.floor; val sounds = LocalSounds.current; val names = rememberNames(); val path = remember { Path() }; val set = rememberGeo(); val u = lay.u; val v = lay.v; val cells = remember { (1..3).flatMap(Cell::row) }; var beat by remember { mutableStateOf("COUNT") }; var said by remember { mutableIntStateOf(-1) }; val glow = remember { mutableStateListOf<Int>() }
    // A spot on the far side where three tiles meet: an up tile's A corner, the turned tile's C corner, and the next up tile's B corner.
    val spot = u * 2.0 + v; val at = remember { cells.flatMap { c -> c.corners(u, v).mapIndexedNotNull { i, q -> if (q.near(spot) && c.row == 3) Triple(c, i, c.corners(u, v)) else null } } }; val angles = remember { listOf(angle(u, P.O, v), angle(P.O, u, v), angle(P.O, v, u)).map { Math.round(it).toInt() } }.let { (a, b, _) -> listOf(a, b, 180 - a - b) }
    fun touch(i: Int) { if (i !in glow) { glow += i; sounds.note(392.0 + 110 * glow.size, 200); if (glow.size == 3) { beat = "HALF"; sounds.good() } } }
    val q = remember { Told("what-keeps", 0.45, "parallel", mapOf(Bug.CORNERS to "it opens wider")) }
    Place(t, when (beat) { "COUNT" -> "The far side is made of copies of AB. How many?"; "COUNTED" -> (if (said == 3) "Yes, 3" else "Count the dark edges: 3") + " copies in one row, so 'A′B′\u00A0=\u00A03\u00A0×\u00A0AB'. But is that row really 'straight'?"; "MEET" -> "Look at one spot in the row. Tap the 'three corners' that meet there."; "HALF" -> "They are the three corners of one triangle: 180°, a 'half turn'. So the row is straight."; "WAY" -> "The corner at A and the one at A′ are the same. So how does A′B′ run?"; else -> (if (said == 1) "Yes, 'parallel'" else "They are 'parallel'") + ": equal corners on the same line. The big side never turned." },
        "", low = 122, pad = { when (beat) { "COUNT" -> Line { for (k in 2..5) Card("$k", size = 20) { said = k; stage.answered(Told("other-side", 0.25, "3"), "$k", look = lay.look, stage = 4, guess = 0.25); beat = "COUNTED"; if (k == 3) sounds.good() else sounds.thud() } }
            "COUNTED" -> Go(t, "Look closer") { beat = "MEET" }; "MEET" -> Plate(t, if (glow.isEmpty()) "corners: ?" else glow.map { at[it].second }.joinToString(" + ") { "${angles[it]}°" }); "HALF" -> { Plate(t, angles.joinToString(" + ") { "$it°" } + " = 180°"); Go(t, "Next") { beat = "WAY"; stage.asked() } }
            "WAY" -> Line { Card("It opens wider than AB") { said = 0; stage.answered(q, "it opens wider", look = lay.look, stage = 4, guess = 0.5); beat = "PAR"; sounds.thud() }; Card("Parallel to AB") { said = 1; stage.answered(q, "parallel", look = lay.look, stage = 4, guess = 0.5); beat = "PAR"; sounds.good() } }
            else -> { Plate(t, "A′B′ ∥ AB"); Go(t, "Next", onTap = onNext) } } }) { area ->
        val d = LocalDensity.current; val big = listOf(P.O, u * 3.0, v * 3.0); val down = remember { val far = (u + v).unit; -90 - Math.atan2(far.y, far.x) * 180 / PI }; val see = { p: P -> spin(p, P.O, down) }; val closer = beat == "MEET" || beat == "HALF"; val zoom = rememberEase(0.0, stage.still); LaunchedEffect(closer) { zoom.go(if (closer) 1.0 else 0.0, 700) }
        val view = remember(area, zoom.v) { val pad = with(d) { 40.dp.toPx() }; val ps = big.map(see); val c = see(spot); Plot.fit(ps.map { mix(it, c + (it - ps.reduce(P::plus) / 3.0) * 0.42, zoom.v) }, area, pad) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Nine tiles in rows of 1, 3 and 5, with the far side from A′ to B′"; shows(Seen(beat, { view.at(see(it)) }, at.map { (_, _, ps) -> centroid(ps) }, lay)) }.fingerFor(beat, { beat == "MEET" }, onUp = { o, tap -> if (tap) { val p = spin(view.back(o), P.O, -down); at.indexOfFirst { holds(it.third, p) }.takeIf { it >= 0 }?.let(::touch) } })) { paving(); val p = Plot(view.rect, view.bounds); for (c in cells) tile(path, p, c.corners(u, v).map(see), c.up, corners = !closer)
            if (closer) for ((j, x) in at.withIndex()) { val (_, i, ps) = x; val s = ps.map(see); if (j in glow || beat == "HALF") { val o = s[i]; val a = s[(i + 1) % 3] - o; val b = s[(i + 2) % 3] - o; path.again(12, true) { k -> if (k == 0) p.at(o) else { val f = (k - 1) / 10.0; val w = (a.unit * (1 - f) + b.unit * f).unit; p.at(o + w * 0.42) } }; drawPath(path, CORNER[i]); val m = p.at(o + (a.unit + b.unit).unit * 0.62); pill(set, "${angles[i]}°", m, CORNER[i], Color.White, 16) } else { val m = p.at(mix(s[i], centroid(s), 0.75)); ringOn(m, 13f, Hue.floor.glow) } }
            val w = 5.dp.toPx(); if (beat != "COUNT") for (i in 0 until 3) { val a = see(u * (3.0 - i) + v * i.toDouble()); val b = see(u * (2.0 - i) + v * (i + 1.0)); drawLine(if (i % 2 == 0) t.ink else t.glow, p.at(a), p.at(b), w, StrokeCap.Butt) } else drawLine(t.ink, p.at(see(u * 3.0)), p.at(see(v * 3.0)), w); drawLine(t.glow, p.at(see(u)), p.at(see(v)), w, StrokeCap.Round); if (!closer) nail(p.at(P.O))
            if (!closer) { val sb = big.map(see); val one = listOf(P.O, see(u), see(v)); names(p, names, name("C", p.beside(25.dp.toPx())), name("A′", sb[1]), name("B′", sb[2]), name("A", one[1]), name("B", one[2])) } }
        if (beat == "MEET") for ((i, x) in at.withIndex()) QuietSpot("Corner ${i + 1} at the spot", view.at(see(centroid(x.third)))) { touch(i) } } }

/** ×1½ has no whole number of tiles along a side, until the tiles are half as big. */
@Composable
private fun HalfTiles(stage: Stage, lay: Lay, onNext: () -> Unit) { val t = Hue.floor; val sounds = LocalSounds.current; val names = rememberNames(); val path = remember { Path() }; var cut by remember { mutableIntStateOf(1) }; var beat by remember { mutableStateOf("CUT") }; var said by remember { mutableStateOf("") }; val grow = rememberEase(0.0, stage.still); val q = remember { Told("name-number", 0.60, "3 ÷ 2", mapOf(Bug.BACK to "2 ÷ 3", Bug.ADD to "3 − 2")) }; val cells = remember(cut) { (1..(cut * 3 / 2).coerceAtLeast(1)).flatMap(Cell::row) }
    Place(t, when (beat) { "CUT" -> when (cut) { 1 -> "For '×1½', whole tiles do not fit the dashed triangle. Cut them smaller."; 3 -> "Thirds: 3 along AB, but the far side needs '4½'. Try another size."; else -> "Tiles 'half' as long: now they fit. Fill it." }; "SAY" -> "2 small edges along AB, 3 along A′B′. Which gives '×1½'?"; else -> (if (said == q.answer) "Yes, " else "New ÷ old: ") + "'3 ÷ 2 = 1½'. Cut the tiles small enough, and any fraction works the same way." }, "", low = 122, pad = {
        when (beat) { "CUT" -> { Stepper(t, if (cut == 1) "whole tiles" else if (cut == 2) "cut in halves" else if (cut == 3) "cut in thirds" else "cut in quarters", "Bigger tiles", "Smaller tiles", cut > 1 && !grow.busy, cut < 4 && !grow.busy) { cut += it; sounds.pop() }; Go(t, "Fill it", cut % 2 == 0 && !grow.busy) { grow.go(1.0, 1500) { cut = 2; beat = "SAY"; sounds.good(); stage.asked() } } }
            "SAY" -> Line { for (c in listOf("2 ÷ 3", "3 ÷ 2", "3 − 2")) Card(c, size = 19) { said = c; stage.answered(q, c, look = lay.look, stage = 4, guess = 0.33); beat = "END"; if (c == q.answer) sounds.good() else sounds.thud() } }; else -> { Plate(t, "k = 3 ÷ 2 = 1½"); Go(t, "Keep this", onTap = onNext) } } }) { area ->
        val u = lay.u; val v = lay.v; val down = remember { val far = (u + v).unit; -90 - Math.atan2(far.y, far.x) * 180 / PI }; val see = { p: P -> spin(p, P.O, down) }; val big = listOf(P.O, u * 1.5, v * 1.5).map(see); val pad = with(LocalDensity.current) { 42.dp.toPx() }; val view = remember(area) { Plot.fit(big, area, pad) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A tile at the nail C cut into $cut along each side, inside a dashed triangle one and a half times as long"; shows(Seen(beat, { view.at(see(it)) }, cut, lay)) }) { paving(); val p = Plot(view.rect, view.bounds); dashed(path, p, big); val s = 1.0 / cut; val full = cut * 3 / 2; val lit = if (beat == "CUT" && !grow.busy) cut else full; val first = (1..cut).sumOf { 2 * it - 1 }
            for ((i, c) in cells.withIndex()) if (c.row <= cut || c.row <= lit && turnOf(grow.v, i - first, cells.size - first) > 0) { val f = if (c.row <= cut) 1.0 else turnOf(grow.v, i - first, cells.size - first); val ps = c.corners(u * s, v * s).map(see); val m = centroid(ps); tile(path, p, ps.map { m + (it - m) * f }, c.up, corners = cut <= 2) }
            val w = 5.dp.toPx(); for (i in 0 until cut) drawLine(if (i % 2 == 0) t.glow else lerp(t.glow, Color.White, 0.45f), p.at(see(u * (1.0 - i * s) + v * (i * s))), p.at(see(u * (1.0 - (i + 1) * s) + v * ((i + 1) * s))), w); if (beat != "CUT") for (i in 0 until 3) drawLine(if (i % 2 == 0) t.ink else Color(0xFF8A9AA2), p.at(see(u * (1.5 - i * 0.5) + v * (i * 0.5))), p.at(see(u * (1.0 - i * 0.5) + v * ((i + 1) * 0.5))), w)
            nail(p.at(P.O)); val one = listOf(P.O, see(u), see(v)); names(p, names, name("C", p.beside(25.dp.toPx())), name("A′", big[1]), name("B′", big[2]), name("A", one[1]), name("B", one[2])) } } }
