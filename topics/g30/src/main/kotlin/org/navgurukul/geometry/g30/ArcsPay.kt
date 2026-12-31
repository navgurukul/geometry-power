package org.navgurukul.geometry.g30

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.area
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.glow
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.side

/** What the arcs promise, and what only looks so. Of all threes, [PROMISED] alone makes the corners at O equal: LogicTest asks the reasoner. */
internal val PROMISED = listOf("OP = OQ", "PR = QR", "OR = OR"); internal val LOOKS = listOf("OP = PR", "OQ = QR")

/** "Every arc is a promise": arcs hand over facts, and three of them pay for the equal corners. Then the learner invents a square-on line. */
@Composable internal fun ArcsPay(stage: Stage) { val deep = stage.depth >= 4; val key = remember { stage.rng.nextInt() }; val w = remember { val raw = Window(mapOf("O" to P(42, 164), "P" to P(42, 164) + P.polar(140.0, 34.0), "Q" to P(42, 164) + P.polar(140.0, -34.0)), emptyList()); val p = raw["P"]; val far = org.navgurukul.geometry.core.geo.meet(Circle(p, 151.0), Circle(raw["Q"], 151.0)).maxBy { it.x }; posed(stage, Window(raw.marks + ("R" to far), emptyList())).window }; val at = w.marks
    var part by remember { mutableIntStateOf(0) }; var got by remember { mutableStateOf(emptyList<String>()) }; var swept by remember { mutableStateOf(emptySet<Int>()) }; var said by remember { mutableStateOf<String?>(null) }; var picked by remember { mutableStateOf(emptySet<String>()) }; val sounds = LocalSounds.current; val order = remember { (PROMISED + LOOKS).shuffled(stage.rng) }
    val job = remember { posed(stage, Make.line(if (deep) 86.0 else 0.0, Make.beside(stage.rng))).window }; val q = remember { Make.facts(stage.rng, corner = true, same = false, wide = stage.rng.nextBoolean()) }
    if (part == 2) { Workshop(stage, Goal.SQUARE, job, "Now 'invent' a line through P, square-on to AB.", hints = listOf("Which two marks on AB could be 'equally far' from P?", "What place is 'one opening' from both of those?"), key = key, good = "Your arcs 'pay' for it: two fair marks, and a place fair to both.") { _, s -> part = if (s) 4 else 3 }; return }
    if (part >= 3) { Question(stage, q, "Finish") { _, _ -> stage.done(Keepsake("Every arc promises equal gaps. Three pairs of equal sides make twin triangles, so the corners are equal.", "OP = OQ, PR = QR, OR = OR  ⟹  ∠POR = ∠ROQ", if (part == 3) "Then you invented a square-on line from the same idea." else "The same idea makes a square-on line.")) }; return }
    val o = at.getValue("O"); val p = at.getValue("P"); val r = at.getValue("R"); val z = at.getValue("Q"); val all = got.containsAll(PROMISED); val run by rememberRun(if (part == 1) 1 else null, stage.still, 900)
    fun take(i: Int) { if (part > 0) return; swept = swept + i; val new = if (i == 0) "OP = OQ" else if (swept.containsAll(setOf(1, 2))) "PR = QR" else null; said = if (i == 0) "One swing from O made P and Q, so 'OP = OQ'." else if (new != null) "The opening did not change from P to Q, so 'PR = QR'." else "${if (i == 1) "PR" else "QR"} is that opening. Which other arc has the 'same' one?"; if (!deep && new != null && new !in got) { got = got + new; sounds.pop() } }
    fun spine() { if (part > 0 || deep) return; said = "OR is a side of 'both' triangles."; if ("OR = OR" !in got) { got = got + "OR = OR"; sounds.pop() } }
    val enough = if (deep) picked.size == 3 else all
    val corners = listOf("QOR", "OPR", "PRO", "QRO")
    val say = when { part == 1 -> "The triangles are twins, so '∠POR = ∠ROQ'."; said != null && !(all && !deep) -> said!!; deep -> "Which 'three' facts pay for halving the corner at O?"; all && picked.isNotEmpty() -> "∠POR is between OP and OR. Which one is between their 'twins'?"; all -> "Which corner 'must' be as big as ∠POR?"; got.isEmpty() -> "Every 'arc' here promises something. Tap one."; else -> "Tap another." }
    Place(say, if (part == 1) "No one measured: the 'arcs' made it so." else if (all && !deep) (if (picked.isEmpty()) "Three pairs of equal sides make 'twins'." else "") else if (deep) (if (said == null) "Tap an arc to hear its promise." else "") else if (!all && got.size == 2 && "OR = OR" !in got) "One 'side' belongs to both triangles." else "", high = if (deep) 176 else 124, pad = {
        if (deep) { Reach { for (f in order) Pick(f, on = f in picked, tight = true, enabled = part == 0) { said = null; picked = if (f in picked) picked - f else (picked.toList() + f).takeLast(3).toSet() } }
            if (part == 1) Go("Now invent") { part = 2 } else Go("These three", enough) { val lie = picked.firstOrNull { it in LOOKS }; if (lie != null) { said = "No arc promises $lie. It only 'looks' so."; sounds.thud() } else { part = 1; sounds.good() } } }
        else { if (got.isNotEmpty()) Reach { for (f in PROMISED) if (f in got) Sum(f, all) }; if (part == 1) Go("Now invent") { part = 2 } } }) {
        val taps = ArrayList<Touchable>(); if (part == 0) { if (!all || deep) { taps += Touchable("The arc from O", o + (mid(p, z) - o).unit * (o far p)) { take(0) }; taps += Touchable("The arc from P", r + (r - p).unit.left * 20.0) { take(1) }; taps += Touchable("The arc from Q", r - (r - z).unit.left * 20.0) { take(2) }; if (!deep) taps += Touchable("The side OR", o + (r - o) * 0.62) { spine() } }
            else for (c in corners) { val (f, v, s) = c.map { at.getValue("$it") }; taps += Touchable("Corner $c", v + ((f - v).unit + (s - v).unit).unit * 40.0) { if (c == "QOR") { part = 1; sounds.good() } else { sounds.thud(); picked = setOf(c) } } } }
        Leaf("A corner at O. One arc from O makes P and Q. An arc from P and one from Q cross at R.", taps, reach = 30f, tags = { at.map { (n, x) -> name(n, x, Hue.ink) } }) { plot -> val lit = if (part == 1) run else if (all && !deep) 0.55f else 0f
            if (lit > 0f) { area(plot, listOf(o, p, r), Hue.one.copy(alpha = 0.20f * lit)); area(plot, listOf(o, z, r), Hue.two.copy(alpha = 0.20f * lit)) }
            val told = if (deep) PROMISED.filter { (it == "OP = OQ" && 0 in swept) || (it == "PR = QR" && swept.containsAll(setOf(1, 2))) } else got
            if ("OP = OQ" in told) { glow(plot, o, p, Hue.glow, 13.dp); glow(plot, o, z, Hue.glow, 13.dp) }; if ("PR = QR" in told) { glow(plot, p, r, Color(0xFF9FD8F0), 13.dp); glow(plot, z, r, Color(0xFF9FD8F0), 13.dp) }; if ("OR = OR" in told) glow(plot, o, r, Color(0xFFBFE8C8), 13.dp)
            if (part == 1) { corner(plot, p, o, r, Hue.good, square = false, size = 44.dp); corner(plot, r, o, z, Hue.good, square = false, size = 44.dp) } else if (all && !deep) { corner(plot, p, o, r, Hue.one, square = false, size = 44.dp); for (c in picked) { val (f, v, s) = c.map { at.getValue("$it") }; corner(plot, f, v, s, Hue.miss, square = false, size = 34.dp) } }
            for ((a, b) in listOf(o to p, o to z, p to r, z to r)) side(plot, a, b, Hue.ink, 3.dp); side(plot, o, r, Hue.lath, 3.dp)
            swung(plot, Circle(o, o far p), (z - o).dir - 9, 68.0 + 18, if (0 in swept) Hue.one else Hue.ink, width = 3.dp); for ((i, c) in listOf(1 to p, 2 to z)) swung(plot, Circle(c, c far r), (r - c).dir - 14, 28.0, if (i in swept) Hue.two else Hue.ink, width = 3.dp)
            if ("OP = OQ" in told) { equalTick(plot, o, p, 1, Hue.ink); equalTick(plot, o, z, 1, Hue.ink) }; if ("PR = QR" in told) { equalTick(plot, p, r, 2, Hue.ink); equalTick(plot, z, r, 2, Hue.ink) }
            for (x in at.values) mark(plot, x, big = false) } } }
