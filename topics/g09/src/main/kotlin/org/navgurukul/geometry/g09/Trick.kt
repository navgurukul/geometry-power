package org.navgurukul.geometry.g09

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Drawn
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.EllaMood
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.SketchPad
import org.navgurukul.geometry.kit.geo.rememberGeo
import kotlin.math.abs
import kotlin.math.max

// "Draw it. I won't look." The learner draws any triangle and crowns its widest corner. Ella, eyes covered, names the longest side, and then they swap.

private const val ABC = "ABC"
/** The three corners of someone's own triangle: how wide each is, and how long the side it faces. */
internal class Own(val o: List<Offset>) { private val p = o.map { P(it.x.toDouble(), -it.y.toDouble()) }; val deg = List(3) { angle(p[(it + 1) % 3], p[it], p[(it + 2) % 3]) }; val side = List(3) { p[(it + 1) % 3] far p[(it + 2) % 3] }; val widest = deg.indices.maxBy { deg[it] }; val longest = side.indices.maxBy { side[it] } }

/** The band over Ella's eyes. */
private fun DrawScope.blindfold() { val w = size.width; val h = size.height; drawPath(shape { moveTo(w * 0.27f, h * 0.50f); quadraticTo(w * 0.5f, h * 0.42f, w * 0.73f, h * 0.50f); lineTo(w * 0.75f, h * 0.66f); quadraticTo(w * 0.5f, h * 0.58f, w * 0.25f, h * 0.66f); close() }, Hue.tomatoDeep); drawLine(Hue.tomatoDeep, Offset(w * 0.74f, h * 0.57f), Offset(w * 0.90f, h * 0.50f), h * 0.07f, StrokeCap.Round); drawLine(Hue.tomatoDeep, Offset(w * 0.74f, h * 0.58f), Offset(w * 0.88f, h * 0.68f), h * 0.07f, StrokeCap.Round) }

private enum class Act { COVERED, DRAW, CROWN, CLAIM, MEASURE, SECRET, SWAP }
@Composable internal fun TrickWay(stage: Stage) { val rng = stage.rng; val sounds = LocalSounds.current; var act by remember { mutableStateOf(if (stage.depth >= 3) Act.COVERED else Act.DRAW) }; val hidden = remember { Make.widest(rng, true, true, true) }; var own by remember { mutableStateOf<Own?>(null) }; var crown by remember { mutableIntStateOf(-1) }; var note by remember { mutableStateOf("") }; var round by remember { mutableIntStateOf(0) }; var asked by remember { mutableIntStateOf(0) }
    val swaps = remember { if (stage.depth == 1) listOf(Make.widest(rng, true, false, false)) else if (stage.depth == 2) listOf(Make.widest(rng, true, false, true), Make.widest(rng, true, false, false)) else listOf(Make.widest(rng, true, false, true), Make.widest(rng, false, true, true)) }
    if (act == Act.SWAP) { key(asked) { AskView(stage, swaps[asked], if (asked == swaps.size - 1) "Done" else "Another") { if (asked < swaps.size - 1) asked++ else stage.done(Keep.from(swaps[asked])) } }; return }
    if (act == Act.COVERED) { Covered(stage, hidden) { act = Act.DRAW }; return }
    val t = own; val near = t != null && crown >= 0 && t.deg[t.widest] - t.deg[crown] <= stage.gap(Sense.ANGLE, t.deg[t.widest]) / 2; val fair = t != null && crown == t.longest; fun side(i: Int) = "${ABC[(i + 1) % 3]}${ABC[(i + 2) % 3]}"
    val say = when (act) { Act.DRAW -> note.ifEmpty { if (round == 0) "Draw any triangle. Ella's eyes are 'covered'." else "Try to 'beat' her. Draw a triangle of a very different shape." }; Act.CROWN -> note.ifEmpty { "Tap its 'widest' corner, to give it the crown." }; Act.CLAIM -> "Ella hears only: 'The crown is on ${ABC[crown]}'. She names a side."
        Act.MEASURE -> if (fair) "Right! ${side(crown)} is the 'longest'." else if (near) "So close! ${side(t!!.longest)} is only a 'little' longer than ${side(crown)}." else "${side(t!!.longest)} is longer. Was the crown really on the 'widest' corner?"; else -> "She never looks. She picks the side 'opposite' the crown." }
    Place(say, Hue.desk, pad = { when (act) { Act.DRAW -> Tab("Make one for me") { own = null; note = ""; crown = -2; round++ }; Act.CROWN -> Tab("Draw another") { own = null; crown = -1; note = ""; act = Act.DRAW }; Act.CLAIM -> Go("Measure the sides") { act = Act.MEASURE; if (fair) sounds.good() else sounds.pop() }
        Act.MEASURE -> Bar { if (!fair && !near) Go("Move the crown") { note = "Which corner is open the 'widest'?"; crown = -1; act = Act.CROWN } else { Tab("Try to beat her") { own = null; crown = -1; note = ""; round++; act = Act.DRAW }; Go("How does she do it?") { act = Act.SECRET } } }
        else -> Go("Now you be Ella") { act = Act.SWAP } } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val low = 104 * d; val paper = Rect(14 * d, 6 * d, w - 14 * d, h - low); val set = rememberGeo(); val g by rememberRun(act == Act.MEASURE, stage.still, 1300, act == Act.MEASURE)
        fun take(o: List<Offset>) { val n = Own(o); note = if (n.deg.min() < 9) "That is almost a straight line. 'Open' it up a little." else if (n.side.max() < 80 * d) "Draw it 'bigger', so that Ella has a chance." else ""; if (note.isEmpty()) { own = n; act = Act.CROWN; sounds.pop() } }
        LaunchedEffect(crown) { if (crown != -2) return@LaunchedEffect; val q = Make.widest(rng, false, false, false); val ps = stage.sit(q.ps); val p = plotIn(ps, Rect(Offset.Zero, paper.size), 60 * d); own = Own(ps.map(p::at)); crown = -1; act = Act.CROWN }
        Canvas(Modifier.fillMaxSize()) { val u = density; drawRoundRect(Color.Black.copy(alpha = 0.10f), paper.topLeft + Offset(2 * u, 4 * u), paper.size, CornerRadius(14 * u)); drawRoundRect(Color(0xFFFFFCF3), paper.topLeft, paper.size, CornerRadius(14 * u)) }
        Box(Modifier.offset(14.dp, 6.dp).size((paper.width / d).dp, (paper.height / d).dp)) { if (act == Act.DRAW) key(round) { SketchPad({ x -> val c = x as? Drawn.Poly; if (c != null && c.closed && c.ps.size == 3) take(c.ps.map { Offset((it.x * d).toFloat(), paper.height - (it.y * d).toFloat()) }) else if (c != null && c.closed) note = "That has ${c.ps.size} corners. Draw one with 'three'." else if (c != null && c.ps.size >= 4 || x is Drawn.Round) note = "Make three 'straight' sides that come back to the start." }, says = "Paper for your triangle") }
            else if (t != null) { val o = t.o; val mid = (o[0] + o[1] + o[2]) / 3f; Canvas(Modifier.fillMaxSize().testTag("own").semantics { contentDescription = "Your triangle, corners A, B and C." + if (crown >= 0) " The crown is on ${ABC[crown]}." else "" }) { val u = density; drawPath(pathOf(o), Color(0x22F2B432)); val open = act == Act.CROWN && note.isNotEmpty(); if (open) for (i in 0..2) arcAt(o, i, u)
                if (act >= Act.CLAIM && crown >= 0) halo(o[(crown + 1) % 3], o[(crown + 2) % 3], u, wide = 22f); drawPath(pathOf(o), Ella.purpleDark, style = Stroke(5 * u, join = StrokeJoin.Round, cap = StrokeCap.Round)); if (act >= Act.MEASURE) for (i in 0..2) drawLine(Woods.three[i].body, o[(i + 1) % 3], o[(i + 2) % 3], 5 * u, StrokeCap.Round); for (i in 0..2) { val out = unit(o[i] - mid); drawCircle(Ella.purpleDark, 5 * u, o[i]); if (i == crown) crown(o[i] + out * (7 * u), out, u); val name = o[i] + out * ((if (i == crown) 46 else 19) * u); val fits = name.x in 12 * u..size.width - 12 * u && name.y in 14 * u..size.height - 14 * u; stamp(set, "${ABC[i]}", if (fits) name else o[i] + inward(o, i) * (30 * u), u, ground = Color.Transparent, size = 19f) }; if (act == Act.SECRET) thread(o[crown], o[(crown + 1) % 3], o[(crown + 2) % 3], u) }
                if (act == Act.CROWN) for (i in 0..2) Spot("Corner ${ABC[i]}", o[i], 60.dp) { crown = i; note = ""; act = Act.CLAIM; sounds.pop() } } }
        Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(100.dp)) { val measured = act == Act.MEASURE; val covered = act != Act.SECRET
            Ella(Modifier.align(Alignment.CenterStart).padding(start = 14.dp).size(92.dp, 50.dp).drawWithContent { drawContent(); if (covered) blindfold() }, if (act == Act.SECRET) EllaMood.PROUD else if (measured && fair) EllaMood.CHEER else if (act == Act.CLAIM) EllaMood.THINKING else EllaMood.HAPPY)
            if (act == Act.CLAIM) Box(Modifier.align(Alignment.CenterStart).padding(start = 118.dp)) { Sum("It's ${side(crown)}!") } else if (measured && t != null) Canvas(Modifier.fillMaxSize().padding(start = 116.dp, end = 16.dp).semantics { contentDescription = (0..2).joinToString(". ") { "${side(it)} is ${Math.round(t.side[it] / t.side.max() * 100)} parts long" } }) { val u = density; val k = (size.width - 40 * u) / t.side.max().toFloat(); for ((n, i) in t.side.indices.sortedByDescending { t.side[it] }.withIndex()) { val y = (22 + 28 * n) * u; val a = Offset(36 * u, y); stamp(set, side(i), Offset(12 * u, y), u, ground = Color.Transparent, size = 15f); stick(a, a + Offset(max(1f, t.side[i].toFloat() * k * ease(g)), 0f), Woods.three[i], 10 * u, u, holes = false) } } } } }
/** How far a corner is open, washed in. */
internal fun DrawScope.arcAt(o: List<Offset>, i: Int, u: Float, color: Color = Hue.brass.copy(alpha = 0.5f), r: Float = 34f) { val a = o[(i + 1) % 3] - o[i]; val c = o[(i + 2) % 3] - o[i]; val f = Math.toDegrees(kotlin.math.atan2(a.y, a.x).toDouble()); val t = shortWay(f, Math.toDegrees(kotlin.math.atan2(c.y, c.x).toDouble())); if (abs(t) > 0) drawArc(color, f.toFloat(), t.toFloat(), true, o[i] - Offset(r * u, r * u), Size(2 * r * u, 2 * r * u)) }
