package org.navgurukul.geometry.g32

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Solid
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Scene3
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo

private enum class Step { PRESS, OPEN, GAP, REACH, JOIN, LAY, COUNT, WRONG, SEEN, LAST, SUM }
/** The corners of a carton as beads: red where a cut has come, hollow and glowing where none has. Where panels have swung apart, a cut corner has come apart too. */
internal fun DrawScope.beads(v: Scene3, c: Carton, strong: Boolean = false) { val px = 1.dp.toPx(); val hit = c.shell.reached(c.cut); val fs = c.faces(); val at = HashMap<Int, ArrayList<Offset>>(); for (f in c.shell.faces) c.solid.faces[f].forEachIndexed { k, i -> val p = v.at(fs[f][k]); val l = at.getOrPut(i) { ArrayList(3) }; if (l.none { (it - p).getDistance() < 5 * px }) l += p }
    for ((i, l) in at) for (p in l) if (i in hit) { drawCircle(Color(0xFF7A1C12), 7 * px, p); drawCircle(Color(0xFFFF8D78), 4.5f * px, p) } else { if (strong) drawCircle(Color(0x73FFC02E), 20 * px, p); drawCircle(Color(0xFFFFF6DC), 8 * px, p); drawCircle(Color(0xFF8A5200), 8 * px, p, style = Stroke(2.6f * px)) } }

/** Why seven, and never six: every corner needs a cut, the cuts hang together, and no loop is allowed. */
@Composable internal fun WhyWay(stage: Stage) { val hour = Hour.GLASS; val top = stage.depth >= 4; val rng = stage.rng; val sounds = LocalSounds.current; val set = rememberGeo(); val who = remember { stage.scene().who }
    val cube = remember { Shell(Solid.cube(1)) }; val nook = remember { Shell(Solid.cube(1), setOf(1, 3, 4)) }; val pose = remember { stage.pose() }; val turn = remember { (if (rng.nextBoolean()) 27.0 else -29.0) + (pose.tilt - 0.5) * 10 }
    var c by remember { mutableStateOf(if (top) Carton(cube, turn, 24.0, stage.still, shut = true) else Carton(nook, 141.0, 36.0, stage.still)) }; var now by remember { mutableStateOf(if (top) Step.REACH else Step.PRESS) }; var note by remember { mutableStateOf("") }; var chosen by remember { mutableStateOf<Int?>(null) }; var ring by remember { mutableStateOf(emptySet<Int>()) }; var mishap by remember { mutableIntStateOf(0) }; var fell by remember { mutableStateOf<Set<Int>?>(null) }
    val faults = remember { (if (top) Shell.Fault.entries else listOf(Shell.Fault.CORNER, Shell.Fault.APART)).shuffled(rng) }; var case by remember { mutableIntStateOf(0) }; var said by remember { mutableStateOf<Shell.Fault?>(null) }; var num by remember { mutableStateOf("") }; var right by remember { mutableStateOf(false) }; var best by remember { mutableIntStateOf(0) }
    fun last() = Make.count(Body(top, if (top) 6 else 4, false), if (top) What.EDGES else What.CUTS, true, c.eye.turn, c.eye.lift)
    Mishap(c, mishap.takeIf { it > 0 }, fell) { fell = null }
    fun press() { chosen = null; fell = null; ring = c.shell.ring(c.cut); mishap++ }
    fun slit(e: Int) { chosen = null; ring = emptySet(); if (e in c.cut || fell != null) return; val next = c.cut + e; val ps = c.shell.pieces(next); if (ps.size > 1) { fell = ps.minByOrNull { it.size }; mishap++; note = "That closed a 'loop' of cuts, and a piece fell out. So never a loop: the tape goes back."; return }
        c.put(next); note = ""; if (now == Step.OPEN) now = Step.LAY else if (c.done) { sounds.good(); c.hold(false); now = Step.LAY } else if (now == Step.REACH && c.shell.reached(next).size == 8) { best = next.size; now = Step.JOIN } }
    fun show() { val f = faults[case]; c = Carton(cube, turn + 25 * case, 24.0, stage.still, cube.broken(f, rng), shut = true); said = null; ring = emptySet(); now = Step.WRONG; stage.asked() }
    val hit = c.shell.reached(c.cut).size
    fun word(f: Shell.Fault) = when (f) { Shell.Fault.CORNER -> "One corner has no cut"; Shell.Fault.APART -> "The cuts are in two parts"; Shell.Fault.LOOP -> "The cuts make a loop" }
    val say = when (now) { Step.PRESS -> "One corner of a box: three panels, all still taped. Press it 'flat'."
        Step.OPEN -> note.ifEmpty { "3 × 90° is only '270°', and flat needs 360°. So c'cut' one of its edges." }
        Step.GAP -> "Flat, with a gap of '90°'. So a cut must reach 'every' corner of a box."
        Step.REACH -> note.ifEmpty { if (hit == 0) "Each of the 8 corners needs a c'cut'. Reach them 'all' with few cuts." else "'${8 - hit}' to go, and the fewer cuts the better." }
        Step.JOIN -> note.ifEmpty { if (c.cut.size == best) "All eight reached with c'$best cuts'! Will it lie flat? Press it." else if (c.shell.cutGroups(c.cut) > 1) "Your cuts are in '${c.shell.cutGroups(c.cut)}' separate parts. Join them all." else "Go on until nothing holds a ring." }
        Step.LAY -> if (c.shell === nook) "Now it can open. 'Slide down' to lay it flat." else "All corners reached, all cuts 'joined', no loop. Slide down."
        Step.COUNT -> "The first cut reaches 2 corners, each later one '1 more'. So 8 corners need c'7 cuts'."
        Step.WRONG -> "$who made c'${c.cut.size} cuts' in a closed box. Why won't it lie flat 'in one piece'?"
        Step.SEEN -> { val f = faults[case]; (if (said == f) "Yes. " else "") + when (f) { Shell.Fault.CORNER -> "Six joined cuts reach only '7' corners, so the glowing one can't open."; Shell.Fault.APART -> "Every corner is cut, but a 'ring' of panels holds between the two parts."; Shell.Fault.LOOP -> "A 'loop' of cuts goes right round a piece, so it falls off." } }
        Step.LAST -> note.ifEmpty { if (top) "A box with six-sided ends: 12 corners, 8 faces. How many 'edges'?" else "A square pyramid has 5 corners. How many c'cuts' lay it flat?" }
        Step.SUM -> if (top) "${if (right) "Yes, '18'" else "'18', not $num"}: every edge is a cut or a fold, c'11 cuts' and f'7 folds'." else "${if (right) "Yes, c'4 cuts'" else "c'4 cuts', not $num"}. The 5 faces hang on f'4 folds'." }
    Place(say, hour, high = 128, pad = { when (now) {
        Step.PRESS -> Go("Press flat") { press(); now = Step.OPEN }
        Step.OPEN -> { Sum("3 × 90° = '270°'", hour); Go("Cut", enabled = chosen != null) { chosen?.let { sounds.pop(); slit(it) } } }
        Step.REACH -> { Sum("c'cuts ${c.cut.size}'   corners '$hit of 8'", hour); Go("Cut", enabled = chosen != null && fell == null) { chosen?.let { sounds.pop(); slit(it) } } }
        Step.JOIN -> { Sum("c'cuts ${c.cut.size}'   in ${c.shell.cutGroups(c.cut).let { if (it == 1) "one part" else "$it parts" }}", hour); Reach { Pick("Press flat", enabled = fell == null) { press(); note = if (c.shell.cutGroups(c.cut) > 1) "No: a 'ring' of panels holds between your separate cuts. Join them." else "No: a 'ring' of panels still holds." }; Go("Cut", enabled = chosen != null && fell == null) { chosen?.let { sounds.pop(); slit(it) } } } }
        Step.LAY -> Go("Lay it flat", enabled = c.goal == null && c.flat < 1f) { c.go(1f) }
        Step.GAP -> { Sum("360° − 3 × 90° = '90°'", hour); Go("Go on") { c = Carton(cube, turn, 24.0, stage.still, shut = true); note = ""; now = Step.REACH } }
        Step.COUNT -> { Sum("2 + 1 + 1 + 1 + 1 + 1 + 1 = 8 corners", hour, size = 17); Go("Go on") { show() } }
        Step.WRONG -> { Reach { for (f in Shell.Fault.entries) Pick(word(f), on = said == f) { said = f } }; Go("That is it", enabled = said != null) { stage.answered(Plain(Make.CUTS, 0.45, faults[case].name.lowercase()), said!!.name.lowercase(), guess = 1.0 / 3, look = lookOf(c.sight(androidx.compose.ui.geometry.Size(300f, 300f)), c.solid.corners), stage = 3); now = Step.SEEN; when (faults[case]) { Shell.Fault.CORNER -> c.hold(false); Shell.Fault.APART -> press(); Shell.Fault.LOOP -> { fell = c.shell.pieces(c.cut).minByOrNull { it.size }; mishap++ }; else -> {} } } }
        Step.SEEN -> Go(if (case < faults.size - 1) "Another box" else "Go on") { if (case < faults.size - 1) { case++; show() } else { note = ""; num = ""; now = Step.LAST; ring = emptySet(); c = if (top) Carton(Shell(Body(true, 6, false).solid), 17.0, 24.0, stage.still) else Carton(Shell(Body(false, 4, false).solid), 24.0, 22.0, stage.still); stage.asked() } }
        Step.LAST -> { Sum(if (num.isEmpty()) "?" else "'$num'", hour); Keys(num, { num = it }) { v -> val q = last(); right = v == q.answer; stage.answered(q, v, look = lookOf(c.sight(androidx.compose.ui.geometry.Size(300f, 300f)), c.solid.corners), stage = 4); c.put(c.shell.star()); now = Step.SUM; c.go(1f) } }
        Step.SUM -> { Sum("edges = (corners − 1) + (faces − 1)", hour, size = 16); Sum(if (top) "18 = c'11' + f'7'" else "8 = c'4' + f'4'", hour); Go("Go on") { stage.done(Keep.why(top)) } } } }) {
        val glass = c.shell !== nook; val f = faults.getOrNull(case)
        key(c) { CartonBench(c, when (now) { Step.OPEN, Step.REACH, Step.JOIN -> if (fell == null) Act.CUT else Act.LOOK; Step.LAY -> Act.LAY; else -> Act.LOOK }, hour, card = if (glass) Card.GLASS else Card.WHITE, chosen = chosen, onChoose = { chosen = it }, onSlit = ::slit, glow = ring, see = if (glass) 0.62f else 1f, prints = false, light = false, turns = now != Step.PRESS && !(now == Step.LAST && top), onLaid = { down -> if (down && now == Step.LAY) now = if (c.shell === nook) Step.GAP else Step.COUNT }) { v ->
            val px = 1.dp.toPx(); if (!glass) { val fs = c.faces(); val hub = c.solid.faces[0].first { i -> i in c.solid.faces[2] && i in c.solid.faces[5] }; for (q in listOf(0, 2, 5)) { val k = c.solid.faces[q].indexOf(hub); val p = fs[q][k]; val a = fs[q][(k + 1) % 4] - p; val b = fs[q][(k + 3) % 4] - p; if (kotlin.math.abs(outward(fs[q]) dot v.toward) > 0.12) geo(set, "90°", v.at(p + (a + b) * 0.36), display(17.sp, Color(0xFF3A2C12))) }; if (c.flat < 0.02f) { val at = v.at(c.solid.corners[hub]); drawCircle(Color(0x73FFC02E), 18 * px, at); drawCircle(Color(0xFF8A5200), 6 * px, at) } }
            else if (c.flat < 0.02f && now != Step.LAST && now != Step.SUM) beads(v, c, strong = now == Step.SEEN && f == Shell.Fault.CORNER || now == Step.JOIN) } } }
    LaunchedEffect(now, mishap) { if (now == Step.SEEN && faults[case] != Shell.Fault.CORNER) ring = if (faults[case] == Shell.Fault.APART) c.shell.ring(c.cut) else emptySet() }
}
