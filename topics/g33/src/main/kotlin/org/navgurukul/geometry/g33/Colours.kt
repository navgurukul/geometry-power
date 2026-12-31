package org.navgurukul.geometry.g33

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Drag
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo

/** Something asked along the way that is not one of the usual questions, reported under the family it is nearest to. */
internal class Plain(override val family: String, difficulty: Double, override val answer: String, bugs: Map<String, String> = emptyMap()) : Problem { override val difficulty = difficulty.coerceIn(0.0, 1.0); override val bugAnswers = bugs.filterValues { it.isNotEmpty() && it != answer } }

/** What the next cut should open. */
internal enum class Aim { FREE, THREE, SIX, EVEN, SEVEN, CAN;
    fun met(c: Cut) = when (this) { FREE -> true; THREE -> c.skins.size == 3; SIX -> c.skins.size == 6; EVEN -> c.skins.size == 6 && even(c); CAN -> c.sort == Sort.ARCH; SEVEN -> false }
    companion object { fun even(c: Cut): Boolean { val l = c.sides.map { s -> s.ps.first() far s.ps.last() }; return l.max() < 1.03 * l.min() }
        /** Two marks of the outline that would do it from here, the clearest pair; null when the block has to be turned first. */
        fun marks(s: Soap, aim: Aim): List<P>? { val e = s.edge; var best: List<P>? = null; var most = 0.0; for (a in e.marks) for (b in e.marks) if (a !== b) { val (p, q) = e.settle(a.at, b.at, 0.01) ?: continue; val c = Cut(s.body, e.blade(p, q)); if (c.empty || !aim.met(c)) continue; val least = c.sides.minOf { x -> x.ps.zipWithNext { u, v -> u far v }.sum() }; if (least > most + 1e-9) { most = least; best = listOf(a.at, b.at) } }; return best } } }

/** The soap maker's bench: one cut, and count the colours round the new face. */
@Composable internal fun ColoursWay(stage: Stage) { val light = Light.SOAP; val aims = remember { when (stage.depth) { 1 -> listOf(Aim.FREE, Aim.THREE, Aim.SIX); 2 -> listOf(Aim.THREE, Aim.SIX, Aim.SEVEN); else -> listOf(Aim.EVEN, Aim.SEVEN, Aim.CAN) } }
    var at by remember { mutableIntStateOf(0) }; val aim = aims[at]; val cube = remember { Soap(Body(Form3.CUBE, 5.0), if (stage.depth == 3) 15.0 else 30.0, stage.still, draws = true) }; val can = remember { Soap(Body(Form3.CAN, 5.0, 7.0), 0.0, stage.still, draws = true, dye = Dye::can) }
    val s = if (aim == Aim.CAN) can else cube; var tries by remember(at) { mutableIntStateOf(0) }; var most by remember { mutableIntStateOf(0) }; var bet by remember { mutableStateOf<Boolean?>(null) }; var picking by remember { mutableStateOf(false) }; var picked by remember { mutableStateOf(false) }; var said by remember { mutableStateOf<Int?>(null) }; val sounds = LocalSounds.current; val set = rememberGeo()
    // The first cut of an easy aim is drawn; for six sides a number is said; later tries just open.
    val c = s.cut; val draws = tries == 0 && aim in listOf(Aim.FREE, Aim.THREE, Aim.CAN); val counts = tries == 0 && aim in listOf(Aim.SIX, Aim.EVEN); val met = c != null && aim.met(c)
    val help = remember(tries, s.turn, aim, s.step, s.moving) { if (tries < 2 || s.step != Soap.Step.CUT || s.moving) null else Aim.marks(s, aim) }
    fun open() { val k = s.cut ?: return; val view = View3(s.turn, s.lift); val d = s.drawn
        if (draws && d != null) { val q = Make.shape(s.body, k.blade, view); val ok = d.fits(k); stage.answered(q, if (ok) q.answer else d.sort.word, ok, guess = if (picked) 0.25 else 0.0, look = lookOf(s), stage = 1) }
        picking = false; s.openUp() }
    fun again() { tries += if (stage.hand(s.trail).most in listOf(Drag.WANDERING, Drag.STUCK)) 2 else 1; said = null; picked = false; s.mend(); stage.asked() }
    fun next() { val was = aim; if (at + 1 == aims.size) { stage.done(Keep.colours(stage.depth, most)); return }; at++; picked = false; said = null; if (aims[at] != Aim.SEVEN && aims[at] != Aim.CAN || was == Aim.FREE) cube.mend(); stage.asked() }
    LaunchedEffect(s.ready) { if (s.ready) { s.cut?.let { most = maxOf(most, it.skins.size) }; if (met) sounds.good() else sounds.thud() } }
    val open = s.cut?.takeIf { s.ready }
    val say = when { aim == Aim.SEVEN && bet == null -> "Six sides from a block of squares. Could one cut ever give 'seven'?"
        aim == Aim.SEVEN -> if (bet == false) "'Never'. Each flat face leaves one side at most, and there are six." else "Each flat face leaves one side at most, and there are only 'six'."
        open != null -> { val sum = if (s.solid.round) "'${open.sum}'." else "'${open.skins.size} colours, ${open.sum}'."
            if (met) "$sum " + when (aim) { Aim.FREE -> s.drawn?.takeIf { tries == 0 && !it.fits(open) }?.let { "You drew ${it.sum}: look at the rim." } ?: "Each colour left one side."; Aim.THREE -> "A corner came off."; Aim.SIX -> if (said == null || said == open.straight) "No face here has six. Where was it hiding?" else "You said $said. Some were behind."; Aim.EVEN -> if (said == null || said == open.straight) "All equal, from a block of squares." else "You said $said. Some were behind."; else -> "The lid left the straight one." }
            else "$sum " + when (aim) { Aim.THREE -> "Try to touch only three."; Aim.SIX -> "Which ${if (open.skins.size == 5) "colour" else "colours"} did it miss?"; Aim.EVEN -> if (open.skins.size == 6) "But they are not all equal." else "Which colours did it miss?"; else -> "Now one straight side and one curve." } }
        c != null && s.step == Soap.Step.HELD && draws -> if (s.ink.isNotEmpty() && s.drawn == null) "Bring your line back to where it began." else if (s.solid.round) "Draw the 'new face', looked at straight." else "Draw the 'new face', looked at straight. How many sides?"
        c != null && s.step == Soap.Step.HELD && counts -> "How many 'sides' will the new face have? Look behind, too."
        c != null -> "Up it comes."
        s.missed -> s.miss("the ${if (aim == Aim.CAN) "can" else "soap"}")
        s.marks -> if (s.first == null) "Tap where the wire goes 'in'." else "Now tap where it comes 'out'."
        tries >= 2 && help == null && aim in listOf(Aim.THREE, Aim.SIX, Aim.EVEN) -> "First turn the block. Let an upright 'edge' face you."
        tries >= 2 -> "Pull the wire through the two bright marks."
        else -> when (aim) { Aim.FREE -> "One straight cut. Pull the wire right across the soap."; Aim.THREE -> if (at == 0) "Touch only 'three colours' with one cut." else "Now touch only 'three colours' with one cut."; Aim.SIX -> if (tries == 0) "Touch 'every colour' with one cut. All six!" else "In through the top, out through the bottom. Cross an upright edge."; Aim.EVEN -> if (tries == 0) "One cut, 'six equal sides'. Can this block do it?" else "Use 'quarter marks': in at the top, out at the bottom."; else -> "A can now. One 'straight side' and one 'curve', please." } }
    Place(say, light, high = if (counts || aim == Aim.SEVEN) 70 else 70, pad = {
        when { aim == Aim.SEVEN && bet == null -> Reach { Pick("Yes, seven", light) { bet = true; stage.answered(Plain(Make.CAN, 0.55, "never"), "yes", guess = 0.5, stage = 3) }; Pick("Never", light) { bet = false; sounds.good(); stage.answered(Plain(Make.CAN, 0.55, "never"), "never", guess = 0.5, stage = 3) } }
            aim == Aim.SEVEN -> Go("Go on", light) { next() }
            open != null -> if (met) Go(if (at + 1 == aims.size) "Keep it" else "Go on", light) { next() } else Go("Mend it", light) { again() }
            s.step == Soap.Step.HELD && draws -> Reach { Pick(if (picking) "Draw it" else "Pick a shape", light) { picking = !picking; if (picking) s.wipe() }; Go("Open it", light, enabled = s.drawn != null) { open() } }
            s.step == Soap.Step.HELD && counts -> Counts(3..8, said, "sides", light) { n -> if (said == null) { said = n; val k = s.cut!!; val q = Make.count(s.body, k.blade, View3(s.turn, s.lift)); stage.answered(q, "$n", look = lookOf(s), stage = 2); open() } }
            s.step == Soap.Step.HELD -> Go("Open it", light) { open() }
            s.step == Soap.Step.OPEN -> {}
            else -> Pick(if (s.marks) "Pull by hand" else "Tap marks instead", light) { s.useMarks(!s.marks) } } }) {
        val four = remember(c, picking) { if (picking && c != null) Outlines.four(c, s.body.form, View3(s.turn, s.lift), stage.rng) else null }
        SoapBench(s, light, demo = at == 0 && tries == 0, glow = help.orEmpty(), still = stage.still, choices = four, onChosen = { picking = false; picked = true }, paper = draws, arrows = aim != Aim.SEVEN, onCut = { stage.asked() }) { l, _ -> if (aim == Aim.SEVEN) slots(set, l, bet, light) } }
}
/** Six filled places and one that waits. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.slots(set: org.navgurukul.geometry.kit.geo.GeoSetter, l: Lay, bet: Boolean?, light: Light) { val px = l.px; val gap = 40 * px; val x = size.width / 2 - 3 * gap; val y = l.paper.top - 20 * px
    for (i in 0..6) { val c = Offset(x + i * gap, y); if (i < 6) { drawCircle(Dye.INK, 16.5f * px, c); drawCircle(Dye.of(i), 14 * px, c); geo(set, "${i + 1}", c, display(17.sp, Color.White)) } else { drawCircle(Color.White.copy(alpha = 0.7f), 15 * px, c); drawCircle(light.ink, 15 * px, c, style = Stroke(2 * px, pathEffect = dash(px))); geo(set, if (bet == null) "?" else "×", c, display(17.sp, light.ink)) } } }
