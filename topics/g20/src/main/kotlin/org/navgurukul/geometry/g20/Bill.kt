package org.navgurukul.geometry.g20

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo

// Who wrote this bill? A roof in the evening, a yellow bill pad, and two clerks. One of them made the slip this learner is likeliest to make.

internal val DUSK = Brush.verticalGradient(listOf(Color(0xFF3B2A5E), Color(0xFF7B4470), Color(0xFFD9805F)))
private val PADPAPER = Color(0xFFFFE680); private val PADLINE = Color(0xFFE0B93B); private val PENCIL = Color(0xFF3C3427)

/** The flat roof from above, with what has been tapped on it: metres of lights, or squares. */
@Composable
internal fun BoxWithConstraintsScope.Roof(l: Int, w: Int, turn: Double, top: Float, bottom: Float, sides: Set<Int>, rows: Set<Int>, rim: Set<At>, grid: Boolean, on: String, onPaint: (At) -> Unit = {}, onTap: (Int, At?) -> Unit) { val d = LocalDensity.current.density; val big = LocalDensity.current.fontScale.coerceAtLeast(1f); val pw = constraints.maxWidth.toFloat(); val v = remember(pw, top, bottom, l, w) { V.fit(V.box(l, w), Rect(50 * big * d, top + 32 * d, pw - 50 * big * d, bottom - 32 * d), turn, 44 * d) }; val set = rememberGeo(); val box = V.box(l, w); val path = remember { Path() }
    fun side(i: Int) = box[i] to box[(i + 1) % 4]
    fun tap(p: Offset) { val q = v.back(p); if (on == "sides") { val i = (0..3).minBy { gapToPiece(q, side(it).first, side(it).second) }; if (gapToPiece(q, side(i).first, side(i).second) * v.u < 34 * d) onTap(i, null) } else if (q.x > 0 && q.y > 0 && q.x < l && q.y < w) onTap(-1, At(q.x.toInt(), q.y.toInt())) }
    Canvas(Modifier.fillMaxSize().testTag("roof").semantics { contentDescription = "A flat roof, $l m by $w m, seen from above." + (if (sides.isNotEmpty()) " Lights along ${sides.size} sides." else "") + (if (rows.isNotEmpty()) " ${rows.size} rows filled." else "") + if (rim.isNotEmpty()) " ${rim.size} squares marked." else "" }.fingerFor(on, onDown = { on.isNotEmpty() }, onMove = { p, _ -> if (on == "rim") { val q = v.back(p); if (q.x > 0 && q.y > 0 && q.x < l && q.y < w) onPaint(At(q.x.toInt(), q.y.toInt())) } }, onUp = { p, tapped -> if (tapped) tap(p) })) { val u = d
        path.trace(box.map { v.at(it) }); drawContext.canvas.save(); drawContext.canvas.translate(4 * u, 10 * u); drawPath(path, Color.Black.copy(alpha = 0.28f)); drawContext.canvas.restore(); drawPath(path, Color(0xFFE9DCD2))
        for (j in rows) { path.trace(listOf(P(0, j), P(l, j), P(l, j + 1), P(0, j + 1)).map { v.at(it) }); drawPath(path, Hue.weedLight) }; for (c in rim) { path.trace(V.box(1, 1).map { v.at(it + c.p) }); drawPath(path, Color(0xFFFFC27A)) }
        if (grid || rows.isNotEmpty() || rim.isNotEmpty()) { val c = Color(0xFF8B7468); for (i in 1 until l) drawLine(c, v.at(i.toDouble(), 0.0), v.at(i.toDouble(), w.toDouble()), 1.3f * u); for (j in 1 until w) drawLine(c, v.at(0.0, j.toDouble()), v.at(l.toDouble(), j.toDouble()), 1.3f * u) }
        path.trace(box.map { v.at(it) }); drawPath(path, Color(0xFF6B4A3E), style = Stroke(6 * u)); for (i in sides) { val (a, b) = side(i); lights(v, a, b, u) }
        for (i in 0..3) { val (a, b) = side(i); if (i < 2 || i in sides) beside(set, v, a, b, "${(a far b).toInt()} m", u, 24f, gap = 10f) } }
    if (on == "sides") for (i in 0..3) QuietSpot("Side ${i + 1}, ${(side(i).first far side(i).second).toInt()} m", v.at((side(i).first + side(i).second) * 0.5)) { onTap(i, null) } else if (on == "rows") for (j in 0 until w) QuietSpot("Row ${j + 1}", v.at(l / 2.0, j + 0.5)) { onTap(-1, At(l / 2, j)) } else if (on == "rim") for (c in Loop.box(l, w)) QuietSpot("Square ${c.x + 1} along, ${c.y + 1} up", v.at(c.middle)) { onTap(-1, c) } }
/** A string of bulbs, four to a metre. */
internal fun DrawScope.lights(v: V, a: P, b: P, u: Float) { drawLine(Color(0xFF3A2A20), v.at(a), v.at(b), 2 * u); val n = ((a far b) * 3).toInt(); for (i in 0..n) { val c = v.at(mix(a, b, i / n.toDouble())); drawCircle(Color(0xFFFFE27A).copy(alpha = 0.45f), 6.5f * u, c); drawCircle(Color(0xFFFFF4C2), 3.2f * u, c) } }

/** One page of a bill pad. */
internal fun DrawScope.bill(set: GeoSetter, r: Rect, u: Float, who: String, lights: String, mats: String, on: Boolean, fixed: Int = 0) { drawRoundRect(Color.Black.copy(alpha = 0.22f), r.topLeft + Offset(2 * u, 5 * u), r.size, CornerRadius(6 * u)); drawRoundRect(PADPAPER, r.topLeft, r.size, CornerRadius(6 * u)); drawRect(Color(0xFFB8442F), r.topLeft + Offset(0f, 5 * u), Size(r.width, 4 * u)); for (i in 1..3) drawLine(PADLINE, Offset(r.left + 8 * u, r.top + (18 + 23 * i) * u), Offset(r.right - 8 * u, r.top + (18 + 23 * i) * u), 1 * u); if (on) drawRoundRect(Hue.edge, r.topLeft, r.size, CornerRadius(6 * u), style = Stroke(3 * u))
    val c = r.center.x; val st = display(14.sp, PENCIL); geo(set, who, Offset(c, r.top + 28 * u), display(15.sp, Color(0xFF8E2F1C))); geo(set, "lights  $lights", Offset(c, r.top + 52 * u), if (fixed > 0) display(16.sp, Hue.edge) else st); geo(set, "mats  $mats", Offset(c, r.top + 75 * u), if (fixed > 1) display(16.sp, Hue.inside) else st) }

private const val PADHIGH = 98
@Composable
private fun BoxWithConstraintsScope.Bills(l: Int, w: Int, bug: String, wrongLeft: Boolean, picked: Int, mended: Int, both: Boolean, on: Boolean, onPick: (Int) -> Unit) { val d = LocalDensity.current.density; val pw = constraints.maxWidth.toFloat(); val set = rememberGeo(); val wide = minOf(150 * d, (pw - 44 * d) / 2); fun left(i: Int) = if (both) pw / 2 + (if (i == 0) -wide - 8 * d else 8 * d) else pw / 2 - wide / 2
    val wrong = if (wrongLeft) 0 else 1; fun words(i: Int) = if (i == wrong && mended < 2) listOf("${Clerk.lights(bug.takeIf { mended < 1 }, l, w)} m", "${Clerk.mats(bug, l, w)} m²") else listOf("${Clerk.lights(null, l, w)} m", "${Clerk.mats(null, l, w)} m²")
    val shown = if (both) listOf(0, 1) else listOf(wrong)
    Canvas(Modifier.fillMaxSize()) { val u = d; for (i in shown) { val (a, b) = words(i); bill(set, Rect(left(i), 4 * u, left(i) + wide, (4 + PADHIGH - 10) * u), u, NAMES[i], a, b, picked == i, if (i == wrong) mended else 0) } }
    for (i in shown) { val (a, b) = words(i); org.navgurukul.geometry.kit.Spot("${NAMES[i]}'s bill: lights $a, mats $b", Offset(left(i) + wide / 2, (PADHIGH / 2) * d), androidx.compose.ui.unit.Dp(PADHIGH - 14f), enabled = on) { onPick(i) } } }
private val NAMES = listOf("Bala", "Tara")

@Composable
internal fun BillWay(stage: Stage) { val l = 6; val w = 4; val bug = remember { Clerk.SLIPS.maxByOrNull { stage.suspects(it) } ?: Bug.SWAP }; val left = remember { stage.rng.nextBoolean() }; val turn = remember { stage.sit(V.box(l, w)).turn.let { t -> ((t + 45).mod(90.0) - 45) * 0.45 } }; val wrong = if (left) 0 else 1; val name = NAMES[wrong]; val deep = stage.depth >= 3
    var step by remember { mutableIntStateOf(if (stage.depth >= 3) 1 else 0) }; var picked by remember { mutableIntStateOf(-1) }; var sides by remember { mutableStateOf(emptySet<Int>()) }; var rows by remember { mutableStateOf(emptySet<Int>()) }; var rim by remember { mutableStateOf(emptySet<At>()) }; var typed by remember { mutableStateOf("") }; var note by remember { mutableStateOf("") }; val sounds = LocalSounds.current
    val his = Clerk.lights(bug, l, w); val hisMats = Clerk.mats(bug, l, w); val q = remember { Make.catching(stage.rng, bug, stage.level(), stage.world) }; val next = 5 to 3; val nextHis = Clerk.lights(bug, next.first, next.second); val nextTrue = Clerk.lights(null, next.first, next.second)
    // What has been marked on the roof, as a number: this is how the clerk got his.
    val box = V.box(l, w); val rims = remember { Loop.box(l, w) - Loop.box(l - 2, w - 2, 1, 1) }; val marked = when (bug) { Bug.SWAP -> rows.size * l; Bug.WRITTEN -> sides.sumOf { (box[it] far box[(it + 1) % 4]).toInt() }; else -> rim.size }; val sum = when (bug) { Bug.SWAP -> if (rows.isEmpty()) "" else "${rows.size} × $l = $marked squares"; Bug.WRITTEN -> if (sides.isEmpty()) "" else sides.sorted().joinToString(" + ") { "${(box[it] far box[(it + 1) % 4]).toInt()}" } + " = $marked m"; else -> if (rim.isEmpty()) "" else "$marked squares marked" }; val found = marked == his && (bug != Bug.CORNER || rim == rims)
    val say = when (step) { 0 -> "Lights 'round' the roof, mats to 'cover' it. Whose bill do you trust?"; 1 -> if (picked == wrong) "$name's $his m is not right. 'Mark' on the roof where $his came from." else if (deep) "Lights go 'round'. $name wrote $his m: 'mark' where that came from." else "Yes, $name went wrong. 'Mark' on the roof where $his m came from."
        2 -> when (bug) { Bug.SWAP -> "$name counted the squares 'inside'. Lights go along the edge."; Bug.WRITTEN -> "$name added two sides. The lights must go all the way 'round'."; else -> "$name counted 'squares' on the rim. A corner square has two sides." }; 3 -> note.ifEmpty { "Mend $name's bill. How many metres of 'lights' go round?" }; 4 -> note.ifEmpty { "And how many square metres of 'mats' cover it?" }
        5 -> "Next roof: ${next.first} m by ${next.second} m. With that mistake, what will '$name' write?"; 6 -> (if (note == "$nextHis") "You know this mistake well. " else "$name would write '$nextHis m'. ") + "The true walk is '$nextTrue m'."
        else -> "" }
    // A first try at each number is a real answer. After that the lights and the mats lie on the roof for all to see.
    var tried by remember { mutableIntStateOf(0) }; val walk = remember { Walk(l, w, Walk.Form.TWO) }; val fill = remember { Rows(l, 2 * w, Rows.Form.BARE) }; val shown = if (deep) 0 else 1; LaunchedEffect(step) { stage.asked() }
    fun first(q: Q, said: String, n: Int) { if (tried < n) { tried = n; stage.answered(q, said, hints = shown, stage = 2) } }
    if (step >= 9) return AskView(stage, q) { stage.done(Keep.bill(l, w)) }
    if (step == 7) return Lucky(stage, bug, name) { step = 9 }
    fun trust(i: Int) { if (step != 0) return; stage.answered(Proof.bills(l, w, bug), "${Clerk.lights(bug.takeIf { i == wrong }, l, w)}", guess = 0.5, stage = 2); picked = i; step = 1; sounds.pop() }
    Ground(say, DUSK, light = true, high = 125, pad = { when (step) { 0 -> Reach { for (i in 0..1) Pick("I trust ${NAMES[i]}", says = "Trust ${NAMES[i]}") { trust(i) } }
        1 -> { Sum(sum.ifEmpty { when (bug) { Bug.SWAP -> "Tap rows"; Bug.WRITTEN -> "Tap sides"; else -> "Tap squares" } }, light = true); Reach { Pick("Clear", enabled = sum.isNotEmpty()) { sides = emptySet(); rows = emptySet(); rim = emptySet() }; Go("That is how", found) { step = 2; sounds.good() } } }
        2 -> { Sum(sum, light = true); Go("Mend it") { step = 3; sides = emptySet(); rows = emptySet(); rim = emptySet() } }
        3 -> Keys(typed, { typed = it }, "m") { typed = ""; first(walk, it, 1); if (it == "${2 * (l + w)}") { step = 4; note = ""; sides = setOf(0, 1, 2, 3); sounds.good() } else { sounds.thud(); sides = setOf(0, 1, 2, 3); note = "Follow the lights: $l + $w + $l + $w. That is not $it." } }
        4 -> Keys(typed, { typed = it }, "m²") { typed = ""; first(fill, it, 2); if (it == "${l * w}") { step = 5; note = ""; rows = (0 until w).toSet(); sounds.good() } else { sounds.thud(); rows = (0 until w).toSet(); note = "The mats lie in $w 'rows' of $l. That is not $it." } }
        5 -> Keys(typed, { typed = it }, "m") { typed = ""; note = it; step = 6; if (it == "$nextHis") sounds.good() else sounds.thud() }; 6 -> Go("Go on") { note = ""; step = if (deep) 7 else 9 } } }) {
        val d = LocalDensity.current.density; val h = constraints.maxHeight.toFloat(); val nl = if (step >= 5) next.first else l; val nw = if (step >= 5) next.second else w; val what = if (step != 1) "" else when (bug) { Bug.SWAP -> "rows"; Bug.WRITTEN -> "sides"; else -> "rim" }
        Roof(nl, nw, turn, if (step >= 5) 0f else PADHIGH * d, h, if (step >= 6) setOf(0, 1, 2, 3) else if (step == 5) emptySet() else sides, if (step >= 5) emptySet() else rows, if (step >= 5) emptySet() else rim, step in 1..2, what, onPaint = { c -> if (c !in rim) { rim = rim + c; sounds.pop() } }) { i, c -> sounds.pop(); when (bug) { Bug.WRITTEN -> if (i >= 0) sides = if (i in sides) sides - i else sides + i; Bug.SWAP -> if (c != null) rows = if (c.y in rows) rows - c.y else rows + c.y; else -> if (c != null) rim = if (c in rim) rim - c else rim + c } }
        if (step < 5) Bills(l, w, bug, left, picked, if (step == 4) 1 else 0, step == 0, step == 0) { trust(it) } } }

/** Depth 3: a wrong way that is sometimes right. */
@Composable
private fun Lucky(stage: Stage, bug: String, name: String, onDone: () -> Unit) { var l by remember { mutableIntStateOf(5) }; var w by remember { mutableIntStateOf(3) }; var gave by remember { mutableStateOf(false) }; var tries by remember { mutableIntStateOf(0) }; val his = Clerk.lights(bug, l, w); val real = Clerk.lights(null, l, w); val luck = Clerk.lucky(bug); val hit = his == real; val sounds = LocalSounds.current
    val say = when { hit -> "$name is right, by luck: '$real m' round, and '$real squares' inside."; gave && luck.isEmpty() -> "None. " + (if (bug == Bug.WRITTEN) "Two sides are left out of every roof, however big." else "$name misses a side at each 'corner': always too few."); gave -> "There are two: '4 × 4' and '6 × 3'. A wrong way can be right by luck."; else -> "Is there a roof where $name is 'right' by luck? Pull the corner." }
    Ground(say, DUSK, light = true, pad = { Sum("$name: $his m     true: '$real m'", light = true); if (hit || gave) Go("Go on", onClick = onDone) else { Nudge4(l, w, 9, 8) { a, b -> l = a; w = b; tries++ }; Pick("There is none", enabled = tries >= 3) { gave = true; if (luck.isEmpty()) sounds.good() else sounds.thud() } } }) {
        Pull(l, w, 9, 8, !hit && !gave, "A roof:", field = Color(0xFFE9DCD2), line = Color(0xFFFFE27A), dots = Color(0xFFE7C9CF), unit = " m") { a, b -> l = a; w = b; tries++ } } }
