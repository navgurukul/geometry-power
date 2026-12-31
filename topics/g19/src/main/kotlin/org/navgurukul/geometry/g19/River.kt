package org.navgurukul.geometry.g19

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.carry
import org.navgurukul.geometry.core.learn.Drag
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.inCorner
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

// "The paper that knows the river": two corners on any sheet of paper make a small copy of the bank, and the copy can be measured.

private val WATER = Color(0xFF4C7FC4); private val WATER_LIT = Color(0xFFA9C8EC); private val CLAY = Color(0xFFD9A873); private val PAGE = Color(0xFFFFFBEE); private val PEN = Color(0xFF1F3F7A)

@Composable
internal fun PaperKnows(stage: Stage) { val t = Hue.bank; val river = remember { if (stage.depth <= 2) River.FIRST else River.make(stage.rng) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val names = rememberNames(); val set = rememberGeo(); val path = remember { Path() }; val trail = remember { ArrayList<Triple<Number, Number, Number>>() }
    var beat by remember { mutableStateOf(if (stage.depth >= 3) "SIGHT" else "LOOK") }; var first by remember { mutableStateOf<P?>(null) }; var a by remember { mutableStateOf(P.O) }; var b by remember { mutableStateOf(P.O) }; var drawn by remember { mutableStateOf(false) }; var over by remember { mutableStateOf(false) }; var round by remember { mutableIntStateOf(0) }
    var p by remember { mutableDoubleStateOf(River.START) }; var q by remember { mutableDoubleStateOf(River.START) }; var hand by remember { mutableIntStateOf(0) }; var stuck by remember { mutableStateOf(false) }; var bet by remember { mutableIntStateOf(-1) }
    val fit = rememberEase(0.0, stage.still); val fly = rememberEase(0.0, stage.still); var swing by remember { mutableDoubleStateOf(0.0) }; val help = rememberEase(0.0, stage.still); var text by remember { mutableStateOf("") }; var slipA by remember { mutableIntStateOf(0) }; var slipB by remember { mutableIntStateOf(0) }; var buy by remember { mutableIntStateOf((river.rope).roundToInt() - 2) }; var bought by remember { mutableIntStateOf(0) }
    val rope = Math.round(river.rope * 10) / 10.0; val quest = remember { Told("far-thing", 0.60, one(rope), emptyMap(), 2) }; val turn = remember { Turn(stage, quest) }
    fun goal(i: Int) = if (i == 0) river.p else river.q
    fun now(i: Int) = if (i == 0) p else q
    val settled = { i: Int -> now(i) == goal(i).toDouble() }
    fun put(i: Int, deg: Double) { val v = deg.coerceIn(4.0, 120.0); if (v.roundToInt() != now(i).roundToInt()) buzz(); if (i == 0) p = v else q = v }
    fun land(i: Int) { if (settled(i)) return; if (abs(now(i) - goal(i)) <= 1.6) { put(i, goal(i).toDouble()); sounds.pop(); if (!settled(1 - i)) hand = 1 - i else if (beat == "SIGHT") { beat = "SEEN" } else { beat = "TIP"; sounds.good(); fit.go(1.0, 600) { names.fresh() } } } }
    fun line(x: P, y: P) { a = x; b = y; drawn = true; first = null; p = River.START; q = River.START; hand = 0; if (round == 0) beat = "TURN" else { beat = "SELF"; fit.set(0.0); help.set(0.0); help.go(1.0, 1500) { p = river.p.toDouble(); q = river.q.toDouble(); fit.go(1.0, 500) { beat = "SAME"; names.fresh(); sounds.good() } } } }
    val bases = river.bases; val tol = "${one(river.least)} to ${one(river.most)}"
    val say = when (beat) { "SIGHT" -> "How long a rope reaches the tree? 'Sight' it first: swing a line onto it from each peg."; "SEEN" -> "Two corners: '${river.p}°' and '${river.q}°'. Nobody has crossed the river."; "LOOK" -> "A rope must reach the tree across the river. The two pegs see it at '${river.p}°' and '${river.q}°'."
        "BASE" -> if (round == 0) "Draw a line on the paper, 'any' line. It stands for the ${river.wide} m between the pegs." else "Now another one: bigger or smaller, and 'crooked'."; "TURN" -> "Swing a line from each end, until both corners are like the ones at the 'pegs'."; "TIP" -> "You drew two corners. The third came by itself: '${river.r}°'."; "FLY" -> if (fly.busy) "The paper triangle grows ..." else "Grown, its tip hits the 'tree'. Same corners, same shape."
        "SWING" -> if (swing < river.p - 0.5) "Your line is the ruler. Swing it up onto the 'rope's' side." else "The rope's side is '${one2(bases)} times' your line."; "TYPE" -> if (turn.told) (if (turn.right) "Yes: " else "") + "${one2(bases)} × ${river.wide} m is about '${one(rope)} m'. One degree off gives $tol." else "Your line stands for ${river.wide} m. How long must the 'rope' be?"
        "BET" -> "If you draw it again, bigger and crooked: will the paper say 'another' length?"; "SELF" -> "The same two corners ..."; "SAME" -> "Again '${one2(bases)}' lines, so ${one(rope)} m again. " + if (bet == 1) "Any size, any way round: the shape is the same." else "Just as you said."
        "SLIP" -> "Now let your hand 'slip' by one degree at a peg. What does it do to the rope?"; else -> when { bought == 0 -> "The rope is somewhere between $tol m. Which one do you 'take'?"; bought < river.least -> "'$bought m' ends in the water. Take a longer one."; bought < river.most -> "$bought m may end in the water, if your hand slipped. Take a longer one."; bought > river.most + 4 -> "It reaches, with ${one(bought - river.rope)} m to carry for nothing. ${ceil(river.most).toInt()} m would do."; else -> "'$bought m' reaches, even if your hand slipped by a degree." } }
    val under = when (beat) { "BASE" -> if (first != null) "Now tap where it ends." else "Drag, or tap its two ends."; "TURN", "SIGHT" -> if (stuck && !settled(hand)) (if (beat == "SIGHT") "The line must run through the trunk." else "Watch the number: it must say ${goal(hand)}°.") else if (beat == "SIGHT") "" else "Drag a line, or use the arrows."; "TYPE" -> if (turn.unread) "Write a number of metres." else ""; else -> "" }
    val turning = beat == "TURN" || beat == "SIGHT"
    Place(t, say, under, low = 330, pad = { when (beat) { "LOOK", "SEEN" -> Go(t, "Take a paper") { beat = "BASE" }; "BASE" -> Card("Draw one for me") { val k = if (round == 0) 1.0 else 0.62; line(P(70.0, 60.0), P(70.0, 60.0) + P.polar(150 * k, if (round == 0) 8.0 else 151.0).let { if (it.x < 0) P(-it.x, it.y) else it }) }
        "TURN", "SIGHT" -> Line { Key("Turn it down 1°", if (hand == 0) Icon.CLOCK else Icon.ANTI, !settled(hand)) { put(hand, now(hand).roundToInt() - 1.0); land(hand) }; Plate(if (beat == "SIGHT") "${now(hand).roundToInt()}°" else "${now(hand).roundToInt()}° of ${goal(hand)}°"); Key("Turn it up 1°", if (hand == 0) Icon.ANTI else Icon.CLOCK, !settled(hand)) { put(hand, now(hand).roundToInt() + 1.0); land(hand) } }
        "TIP" -> Go(t, "Lay it on the river", !fit.busy) { beat = "FLY"; fly.go(1.0, 1500) { sounds.good() } }; "FLY" -> Go(t, "Measure the paper", !fly.busy) { beat = "SWING"; fly.set(0.0) }
        "SWING" -> if (swing < river.p - 0.5) Go(t, "Swing it up", !help.busy) { help.set(0.0); help.go(1.0, 900) { swing = river.p.toDouble(); sounds.pop() } } else Go(t, "Next") { beat = "TYPE"; stage.asked() }
        "TYPE" -> if (turn.told) Go(t, "Next") { beat = if (stage.depth >= 3) "SLIP" else "BET" } else { Digits(text, "", "m") { text = it; turn.unread = false }; Go(t, "Check", text.isNotEmpty()) { val v = org.navgurukul.geometry.core.geo.Exact.parse(text)?.toDouble(); if (v == null) turn.unread = true else { turn.say(if (v >= river.least - 0.1 && v <= river.most + 0.1) quest.answer else tidy(text)); if (turn.right) sounds.good() else sounds.thud() } } }
        "BET" -> Line { Card("Yes, another") { bet = 1; round = 1; drawn = false; fit.set(0.0); beat = "BASE" }; Card("No, the same") { bet = 0; round = 1; drawn = false; fit.set(0.0); beat = "BASE" } }; "SELF" -> {}
        "SAME" -> Go(t, "Keep this") { stage.done(keep(river, rope)) }
        "SLIP" -> { Line { Key("First corner smaller", Icon.LESS, slipA > -1) { slipA-- }; Plate("${river.p + slipA}°"); Key("First corner bigger", Icon.MORE, slipA < 1) { slipA++ } }; Line { Key("Second corner smaller", Icon.LESS, slipB > -1) { slipB-- }; Plate("${river.q + slipB}°"); Key("Second corner bigger", Icon.MORE, slipB < 1) { slipB++ } }; Go(t, "Next") { slipA = 0; slipB = 0; beat = "BUY" } }
        else -> if (bought > river.most) Go(t, "Keep this") { stage.done(keep(river, rope)) } else { Stepper("$buy m", "One metre less", "One metre more", buy > 10, buy < 90) { buy += it }; Go(t, "Take this rope") { bought = buy; if (buy > river.most) sounds.good() else sounds.thud() } } } }) { area ->
        val dens = LocalDensity.current; val d = dens.density; val map = Rect(0f, 0f, area.width, area.height * 0.46f); val sheet = Rect(14 * d, map.bottom + 10 * d, area.width - 14 * d, area.height - 8 * d); val w = river.wide.toDouble(); val tree = remember { River.tip(P.O, P(w, 0.0), river.p.toDouble(), river.q.toDouble(), false)!! }
        val mp = remember(area) { fitIn(listOf(P(-w * 0.12, -w * 0.06), P(w * 1.12, tree.y * 1.12)), map, 16 * d) }; val raw = Span(P.O, P(sheet.width / d.toDouble(), sheet.height / d.toDouble()))
        val tip = if (drawn) River.tip(a, b, river.p.toDouble(), river.q.toDouble(), over) else null; val sp = if (tip == null) Plot(sheet, raw) else { val f = fitIn(listOf(a, b, tip), sheet, 36 * d, 2.2f * d); val half = P(sheet.width / f.scale / 2.0, sheet.height / f.scale / 2.0); val e = Span(f.bounds.mid - half, f.bounds.mid + half); val k = fit.v; Plot(sheet, Span(mix(raw.lo, e.lo, k), mix(raw.hi, e.hi, k))) }
        fun begin(x: P, y: P) { val l = River.tip(x, y, river.p.toDouble(), river.q.toDouble(), false)!!; val m = raw.mid; over = (l far m) > (River.tip(x, y, river.p.toDouble(), river.q.toDouble(), true)!! far m); line(x, y) }
        /** The direction of the line swung from end [i], [deg] up from the base. */
        fun ray(i: Int, x: P, y: P, deg: Double, flip: Boolean): P { val s = if (flip) -1 else 1; val dir = (y - x).dir; return if (i == 0) P.polar(1.0, dir + s * deg) else P.polar(1.0, dir + 180 - s * deg) }
        fun ends(sight: Boolean) = if (sight) P.O to P(w, 0.0) else a to b
        fun follow(o: Offset, pick: Boolean) { val sight = beat == "SIGHT"; val pl = if (sight) mp else sp; val (x, y) = ends(sight); val f = sight.let { if (it) false else over }; val at = pl.back(o); val turnOf = { i: Int -> val v = at - (if (i == 0) x else y); val u = if (i == 0) y - x else x - y; val s = (if (f) -1 else 1) * (if (i == 0) 1 else -1); Math.toDegrees(kotlin.math.atan2((u cross v) * s, u dot v)) }
            if (pick) { val near = (0..1).filter { !settled(it) }.minByOrNull { abs(turnOf(it) - now(it)) + if (((at - (if (it == 0) x else y)).len * pl.scale) < 20 * d) 90 else 0 }; if (near != null) hand = near }; if (!settled(hand)) put(hand, turnOf(hand)) }
        val lay = remember(area, beat) { if (beat == "FLY" && tip != null) carry(listOf(a, b, tip).map { sp.at(it).let { o -> P(o.x, o.y) } }, listOf(P.O, P(w, 0.0), tree).map { mp.at(it).let { o -> P(o.x, o.y) } }, mayGrow = true, slack = 0.02) else null }
        val up = if (help.busy && beat == "SWING") help.v * river.p else if (help.busy && beat == "SELF") -1.0 else swing; val ps = if (beat == "SELF") River.START + (river.p - River.START) * help.v else p; val qs = if (beat == "SELF") River.START + (river.q - River.START) * help.v else q
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Above, a river with two pegs on this bank and a tree on the other. Below, a sheet of paper" + if (drawn) " with a line, and corners of ${p.roundToInt()}° and ${q.roundToInt()}°" else ""; shows(Seen(beat, { x -> if (beat == "SIGHT") mp.at(x) else sp.at(x) }, listOf(a, b), listOf(river, sheet, over, swing))) }
            .fingerFor(beat to round, { o -> trail.clear(); when (beat) { "BASE" -> sheet.contains(o); "TURN", "SIGHT" -> { follow(o, true); true }; "SWING" -> swing < river.p - 0.5; else -> false } }, { o, _ -> trail += Triple(trail.size * 16, o.x / d, o.y / d); when (beat) { "BASE" -> { val x = raw.keep(Plot(sheet, raw).back(o)); if (first == null) first = x; if (!drawn && trail.size > 2) { a = first!!; b = x } }; "TURN", "SIGHT" -> follow(o, false)
                "SWING" -> { val v = sp.back(o) - a; val u = b - a; swing = Math.toDegrees(kotlin.math.atan2((u cross v) * (if (over) -1 else 1), u dot v)).coerceIn(0.0, river.p.toDouble()); if (swing > river.p - 2.5) { swing = river.p.toDouble(); sounds.pop() } } } },
                { o, tap -> when (beat) { "BASE" -> { val x = raw.keep(Plot(sheet, raw).back(o)); val s = first; if (tap && trail.size <= 2 || tap) { if (s == null || (s far x) < 40) first = x else begin(s, x) } else if (s != null && (s far x) >= 60) begin(s, x) else first = null }; "TURN", "SIGHT" -> { land(hand); if (!settled(hand)) stuck = stage.hand(trail).most.let { it == Drag.STUCK || it == Drag.TESTING } } } })) {
            riverMap(path, map, mp, river, tree); val pegs = listOf(P.O, P(w, 0.0)); if (beat != "SIGHT") for (i in 0..1) drawLine(PAGE, mp.at(pegs[i]), mp.at(tree), 2.dp.toPx()) else for (i in 0..1) { val e = pegs[i] + ray(i, P.O, P(w, 0.0), now(i), false) * (tree.len * 1.15); drawLine(if (i == hand) Hue.gold else PAGE, mp.at(pegs[i]), mp.at(e), 3.dp.toPx(), StrokeCap.Round) }
            corner(mp, pegs[1], pegs[0], if (beat == "SIGHT") pegs[0] + ray(0, P.O, P(w, 0.0), p, false) else tree, Hue.CORNER[0], 1, size = 20.dp); corner(mp, pegs[0], pegs[1], if (beat == "SIGHT") pegs[1] + ray(1, P.O, P(w, 0.0), q, false) else tree, Hue.CORNER[1], 2, size = 20.dp)
            if (beat == "TIP" || beat == "FLY") corner(mp, pegs[0], tree, pegs[1], Hue.CORNER[2], 3, size = 18.dp)
            names(mp, names, listOfNotNull(inCorner(if (beat == "SIGHT") "${p.roundToInt()}°" else "${river.p}°", pegs[1], pegs[0], if (beat == "SIGHT") P.polar(9.0, p) else tree, color = Hue.card, key = "p"), inCorner(if (beat == "SIGHT") "${q.roundToInt()}°" else "${river.q}°", pegs[0], pegs[1], if (beat == "SIGHT") pegs[1] + ray(1, P.O, P(w, 0.0), q, false) else tree, color = Hue.card, key = "q"), near("${river.wide} m", P(w / 2, 0.0), 270.0, Hue.card), null), paper = CLAY); if (turn.told || beat == "SWING" || beat == "TYPE") pill(set, if (turn.told) "${one(rope)} m" else "?", mp.at(tree * 0.56) - Offset(34 * d, 6 * d), Color(0xFF9C2511), Color.White, 18)
            if (beat == "SLIP") River.tip(P.O, P(w, 0.0), (river.p + slipA).toDouble(), (river.q + slipB).toDouble(), false)?.let { x -> for (g in pegs) dashed(mp.at(g), mp.at(x), Hue.gold, 2.5f); ringOn(mp.at(x), 7f, Hue.gold) }; if (beat == "BUY") { val e = tree.unit * (if (bought > 0) bought else buy).toDouble(); drawLine(Color(0xFF5A2F10), mp.at(P.O), mp.at(e), 6 * d, StrokeCap.Round); drawLine(Hue.gold, mp.at(P.O), mp.at(e), 3 * d, StrokeCap.Round); drawCircle(Color(0xFF9C2511), 6 * d, mp.at(e)) }
            drawRoundRect(Color(0x44000000), sheet.topLeft + Offset(3 * d, 5 * d), sheet.size, CornerRadius(5 * d)); drawRoundRect(PAGE, sheet.topLeft, sheet.size, CornerRadius(5 * d))
            clipRect(sheet.left, sheet.top, sheet.right, sheet.bottom) { val g = 16 * d; var y = sheet.top + g; while (y < sheet.bottom) { drawLine(Color(0x1F274F8F), Offset(sheet.left, y), Offset(sheet.right, y), 1 * d); y += g }
                if (first != null && !drawn && beat == "BASE") { drawCircle(PEN, 6 * d, sp.at(first!!)); if (b != P.O && trail.size > 2) drawLine(PEN, sp.at(first!!), sp.at(b), 3.5f * d, StrokeCap.Round) }
                if (drawn && beat != "SLIP" && beat != "BUY") { val full = tip != null && beat != "TURN" && beat != "SELF"; val x = sp.at(a); val y1 = sp.at(b); val ra = a + ray(0, a, b, ps, over) * (if (full) a far tip!! else 420.0); val rb = b + ray(1, a, b, qs, over) * (if (full) b far tip!! else 420.0); if (full) { path.again(3, true) { sp.at(if (it == 0) a else if (it == 1) b else tip!!) }; drawPath(path, Hue.sun.copy(alpha = 0.45f)) }
                    for ((i, r) in listOf(ra, rb).withIndex()) drawLine(if (turning && i == hand && !settled(i)) Color(0xFFB4530A) else PEN, if (i == 0) x else y1, sp.at(r), 3 * d, StrokeCap.Round); drawLine(PEN, x, y1, 4.5f * d, StrokeCap.Round); corner(sp, b, a, a + ray(0, a, b, ps, over), Hue.CORNER[0], 1, size = 24.dp); corner(sp, a, b, b + ray(1, a, b, qs, over), Hue.CORNER[1], 2, size = 24.dp); if (full) corner(sp, a, tip!!, b, Hue.CORNER[2], 3, size = 22.dp)
                    if (beat == "SWING" || beat == "TYPE" || beat == "SAME") { val l = a far b; val v = if (beat == "SWING") up else river.p.toDouble(); val e = a + ray(0, a, b, v, over) * l; drawLine(Hue.gold, sp.at(a), sp.at(e), 9 * d, StrokeCap.Round); drawLine(PEN, sp.at(a), sp.at(e), 2.5f * d, StrokeCap.Round); if (v < 1 || beat == "SWING" && v < river.p - 0.5) grab(sp.at(e), Offset(0f, 1f)); if (v > river.p - 0.5 && tip != null) { drawLine(Hue.coral, sp.at(e), sp.at(tip), 9 * d, StrokeCap.Butt); drawCircle(PEN, 5 * d, sp.at(e)) } }
                    names(sp, names, listOfNotNull(inCorner("${ps.roundToInt()}°", b, a, a + ray(0, a, b, ps, over) * 200.0, color = Hue.card, key = "sp"), inCorner("${qs.roundToInt()}°", a, b, b + ray(1, a, b, qs, over) * 200.0, color = Hue.card, key = "sq"), if (full && (beat == "TIP" || beat == "FLY")) inCorner("${river.r}°", a, tip!!, b, color = Hue.CORNER[2], key = "sr") else null, if (beat == "SWING" || beat == "TYPE" || beat == "SAME") onSide("1 line", a, b, tip, Hue.card, key = "one") else null, if ((beat == "SWING" && swing > river.p - 0.5 || beat == "TYPE" || beat == "SAME") && tip != null) onSide(one2(bases), a, tip, b, Color(0xFF9C2511), 20f, "many") else null), paper = PAGE) }
                if (beat == "SLIP" || beat == "BUY") slips(river, sheet, slipA, slipB, set, if (beat == "BUY") buy else null) }
            if (beat == "FLY" && lay != null && fly.v > 0) { val c = listOf(a, b, tip!!).map { lay.part(sp.at(it).let { o -> P(o.x, o.y) }, fly.v) }; path.again(3, true) { Offset(c[it].x.toFloat(), c[it].y.toFloat()) }; drawPath(path, Hue.sun.copy(alpha = 0.55f)); drawPath(path, PEN, style = Stroke(3 * d, join = StrokeJoin.Round)); if (!fly.busy) ringOn(mp.at(tree), 20f, Hue.gold) } }
        if (beat == "BASE") QuietSpot("The paper", sheet.center) {} } }
private fun keep(river: River, rope: Double) = Keepsake("Copy two corners, and any small drawing is the same 'shape' as the real thing. Then one number measures what you cannot reach.", "△PQR ~ △ABC, so PR/AC = PQ/AB", "Pegs ${river.wide} m apart, corners ${river.p}° and ${river.q}°: ${one2(river.bases)} × ${river.wide} m is about ${one(rope)} m.")
/** Two decimals, for a length counted in base lines. */
internal fun one2(v: Double): String { val t = Math.round(v * 100); return "${t / 100}.${(t % 100).toString().padStart(2, '0')}".trimEnd('0').trimEnd('.') }

/** The bank with two pegs, the water, the tree on the far side. */
private fun DrawScope.riverMap(path: Path, map: Rect, mp: Plot, river: River, tree: P) { drawRect(CLAY, map.topLeft, map.size); val near = mp.at(P(0.0, tree.y * 0.26)).y; val far = mp.at(P(0.0, tree.y * 0.86)).y; val w = map.width
    path.rewind(); path.moveTo(0f, far + 6); path.cubicTo(w * 0.3f, far - 12, w * 0.6f, far + 16, w, far - 4); path.lineTo(w, near); path.cubicTo(w * 0.65f, near + 14, w * 0.35f, near - 12, 0f, near + 4); path.close(); drawPath(path, WATER); drawPath(path, Color(0xFF8A5A30), style = Stroke(2.dp.toPx()))
    for (i in 0..5) { val y = far + (near - far) * (0.16f + 0.13f * i); val x = w * ((i * 37 % 60) / 100f + 0.08f); drawLine(WATER_LIT.copy(alpha = 0.6f), Offset(x, y), Offset(x + w * 0.16f, y), 2.dp.toPx(), StrokeCap.Round) }
    val o = mp.at(tree); drawCircle(Color(0x33000000), 17.dp.toPx(), o + Offset(3.dp.toPx(), 4.dp.toPx())); for (i in 0..5) { val a = Math.toRadians(60.0 * i); drawCircle(Color(0xFF3F7F47), 7.dp.toPx(), o + Offset(kotlin.math.cos(a).toFloat(), kotlin.math.sin(a).toFloat()) * (9.dp.toPx())) }; drawCircle(Color(0xFF5FA35F), 9.dp.toPx(), o); drawCircle(Color(0xFF4A2D14), 3.dp.toPx(), o)
    drawLine(Hue.card, mp.at(P.O), mp.at(P(river.wide.toDouble(), 0.0)), 2.5f.dp.toPx()); for (x in listOf(0.0, river.wide.toDouble())) { drawCircle(Color(0xFF9C2511), 6.dp.toPx(), mp.at(P(x, 0.0))); drawCircle(Color.White, 2.5f.dp.toPx(), mp.at(P(x, 0.0))) } }
/** Where the rope ends when a corner is one degree off: metres along a line, from all nine pairs of slips. */
private fun DrawScope.slips(river: River, sheet: Rect, sa: Int, sb: Int, set: org.navgurukul.geometry.kit.geo.GeoSetter, buy: Int?) { val lo = river.least - 3; val hi = river.most + 5; val y = sheet.center.y + 10.dp.toPx(); fun x(v: Double) = sheet.left + 26.dp.toPx() + ((v - lo) / (hi - lo)).toFloat().coerceIn(-0.05f, 1.05f) * (sheet.width - 52.dp.toPx())
    drawRect(WATER.copy(alpha = 0.25f), Offset(sheet.left, sheet.top), Size(x(river.least) - sheet.left, sheet.height)); drawLine(PEN, Offset(sheet.left, y), Offset(sheet.right, y), 2.dp.toPx()); drawLine(Hue.sun, Offset(x(river.least), y), Offset(x(river.most), y), 12.dp.toPx(), StrokeCap.Butt); var m = ceil(lo).toInt(); while (m <= hi) { drawLine(PEN, Offset(x(m.toDouble()), y), Offset(x(m.toDouble()), y + (if (m % 5 == 0) 12 else 7).dp.toPx()), 1.5f.dp.toPx()); if (m % 5 == 0) pill(set, "$m m", Offset(x(m.toDouble()), y + 28.dp.toPx()), Color.Transparent, Hue.card, 15); m++ }
    val now = if (buy != null) buy.toDouble() else river.wide * River.bases((river.p + sa).toDouble(), (river.q + sb).toDouble()); drawLine(Color(0xFF9C2511), Offset(x(now), y - 26.dp.toPx()), Offset(x(now), y + 4.dp.toPx()), 4.dp.toPx(), StrokeCap.Round); pill(set, "${one(now)} m", Offset(x(now), y - 42.dp.toPx()), Color(0xFF9C2511), Color.White, 18) }
