package org.navgurukul.geometry.g23

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.rememberBuzz


import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.kit.geo.Plot

// Will it always swap? First try to break the rule, then find the reason that covers every elbow there is.

private enum class Why { LETTERS, BREAK, SAME, TOGETHER, REST, ALL, STAND, NEVER, REASON, LAST }

@Composable internal fun AnyElbow(stage: Stage) { val t = Hue.slate; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val names = rememberNames(); val deep = stage.depth >= 4
    var beat by remember { mutableStateOf(if (deep) Why.LETTERS else Why.BREAK) }; var end by remember { mutableStateOf(if (deep) S(4, 2) else S(2, 1)) }; var tried by remember { mutableStateOf(if (deep) emptySet<S>() else setOf(S(2, 1))) }; var typed by remember { mutableStateOf(listOf("", "")) }; var at by remember { mutableIntStateOf(0) }; var slips by remember { mutableIntStateOf(0) }; var right by remember { mutableStateOf(false) }; var sizes by remember { mutableStateOf(setOf<Int>()) }; var never by remember { mutableStateOf(setOf<Int>()) }; val move = rememberEase(); val open = rememberEase()
    if (beat == Why.LAST) { AskView(stage, remember { if (deep) Make.last(stage.rng, true, false) else Make.squareOn(stage.rng, true, false) }, "Done") { stage.done(if (deep) Keepsake("A quarter turn always swaps the rods, whatever they are. So a square on dots has size a × a + b × b.", "(a, b) → (−b, a)", "No square on dots has size 3, 6 or 7") else Keepsake("The two slim corners make 90°, the row is 180°, so 90° is always left between the lines.", "p + q = 90°, so 180° − 90° = 90°", "$end, and every other elbow too")) }; return }
    val u = end; val a = abs(u.x); val h = abs(u.y); val la = if (deep) "a" else "$a"; val lb = if (deep) "b" else "$h"
    fun put(e: S) { if (e == end || e.still || abs(e.x) > 5 || abs(e.y) > 5) return; end = e; buzz(); if (beat == Why.BREAK) tried = tried + e else if (e.sq <= 10 && e.sq !in sizes) { sizes = sizes + e.sq; sounds.note(330.0 + 30 * e.sq) } }
    fun prove() { if (!deep) { val w = tried.filter { it.x in 2..4 && it.y in 1..3 && it.x != it.y }; end = if (end in w) end else w.lastOrNull() ?: S(4, 2) } else end = S(4, 2); slips = 0; typed = listOf("", ""); at = 0; beat = Why.SAME; move.set(0.0) }
    fun pickTwin(top: Boolean) { if (top) { beat = Why.TOGETHER; sounds.good(); slips = 0 } else { slips++; sounds.thud() } }
    val say = when (beat) { Why.LETTERS -> if (slips == 0) "'$la across', '$lb up', turned a quarter to the left. What is the new step?" else if (right) "That is a turn to the 'right'. It is square-on too! And to the 'left'?" else "'a across' becomes 'a up'. 'b up' becomes 'b back'. Across comes first."
        Why.BREAK -> if (tried.size < 5) "Swap the numbers, change one sign: always 90°? Try to 'break' it." else "'${tried.size} elbows', always 90°. But there are endless ones: we need a 'reason'."
        Why.SAME -> if (slips == 0) "Where is the 'yellow corner' in the turned twin?" else "Yellow 'faces' the rod '$lb'. Which corner of the twin faces its rod $lb?"
        Why.TOGETHER -> if (move.v < 1) "Put both slim corners side by side. How much do they 'fill'?" else "Yellow and red together make '90°'."
        Why.REST -> if (slips == 0) "Yellow at one side, red at the other. How much is 'left' between the lines?" else "180° take away yellow and red. Together those two are '90°'."
        Why.ALL -> if (slips == 0) "So the corner is 90°. Did it matter that the rods were '$la' and '$lb'?" else "Look back: we never used the numbers, only the 'same triangle' twice."
        Why.STAND -> "Which 'sizes' of square can stand on dots? This one covers '${u.sq}'."
        Why.NEVER -> if (slips == 0) "Tap each size from 1 to 10 that can 'never' stand on dots." else "Which of them is no sum of two from '0, 1, 4, 9'? 5 is, as 1 + 4."
        else -> "A size adds two of '0, 1, 4, 9'. No two of them make 3, 6 or 7." }
    val under = when (beat) { Why.BREAK -> if (tried.size < 5) "$u and ${u.left}: '90°'  (${tried.size} tried)" else "$u and ${u.left}: '90°'"; Why.LETTERS -> if (slips == 0) "Write it with a, b and minus." else ""; Why.STAND -> "Found: ${sizes.sorted().joinToString(", ").ifEmpty { "none yet" }}"; Why.SAME -> "The 'same triangle' twice: rods $la and $lb."; Why.TOGETHER -> if (move.v < 1) "" else "The square corner takes the other 90° of the 180°."; Why.REST -> "The whole row is '180°'."; else -> "" }
    Yard(t, say, under, pad = { when (beat) {
        Why.LETTERS -> { Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Boxes(t, typed, at) { at = it }; Go(t, "Check", on = typed.all { it.isNotEmpty() && it != "−" }) { right = typed == listOf("b", "−a"); if (typed == listOf("−b", "a")) { sounds.good(); prove() } else { slips++; if (right) sounds.pop() else sounds.thud(); if (slips >= 3) typed = listOf("−b", "a") } } }; Keys(typed[at], listOf("a b − del"), 2) { v -> typed = typed.toMutableList().also { it[at] = v }; if (at == 0 && v.last0() in "ab" && typed[1].isEmpty()) at = 1 } }
        Why.BREAK -> { Arrows(t, "End") { put(end + it) }; if (tried.size >= 5) Go(t, "Find the reason") { prove() } }
        Why.SAME -> Line { Card(t, "Top corner") { pickTwin(true) }; Card(t, "Bottom corner") { pickTwin(false) } }
        Why.TOGETHER -> if (move.v < 1) Go(t, "Put them together", on = !move.busy) { move.go(1.0, 1300) { sounds.pop() } } else Go(t, "Back to the row") { beat = Why.REST; typed = listOf("", ""); at = 0 }
        Why.REST -> { Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Blank(t, typed[0], "°".takeIf { typed[0].isNotEmpty() } ?: ""); Go(t, "Check", on = typed[0].isNotEmpty()) { if (wholeOf(typed[0]) == 90) { beat = Why.ALL; slips = 0; open.go(1.0, 700); sounds.good() } else { slips++; typed = listOf("", ""); sounds.thud() } } }; Keys(typed[0], listOf("1 2 3 4 5", "6 7 8 9 0 del"), 3) { typed = listOf(it, "") } }
        Why.ALL -> Line { Card(t, "Any rods will do") { sounds.good(); if (deep) { beat = Why.STAND; end = S(2, 1); sizes = setOf(5) } else beat = Why.LAST }; Card(t, "Only these two") { slips++; sounds.thud() } }
        Why.STAND -> { Arrows(t, "End") { put(end + it) }; if (sizes.size == 7) Go(t, "Why not the rest?") { beat = Why.REASON; sounds.good() } else if (sizes.size >= 4) Go(t, "I think that is all") { beat = Why.NEVER; slips = 0 } }
        Why.NEVER -> { Line { for (k in (1..10).filter { it !in sizes }) Card(t, "$k", picked = k in never, size = 22) { never = if (k in never) never - k else never + k } }; Go(t, "Check", on = never.isNotEmpty()) { if (never == (1..10).toSet() - standing(10).toSet()) { beat = Why.REASON; sounds.good() } else { slips++; never = emptySet(); sounds.thud() } } }
        else -> Go(t, "One question") { beat = Why.LAST } } }) { area -> val free = beat == Why.BREAK || beat == Why.STAND || beat == Why.NEVER || beat == Why.REASON; val r = maxOf(a, h, 3).toDouble(); val plot = if (free) rememberFloor(area) else rememberFloor(area, r + 0.6, P((a - h) / 2.0, r / 2 - 0.1), r / 2 + 1.0); val yellow = Hue.turmeric; val red = Color(0xFFFF8A7A)
        val hands = Modifier.finger(onDown = { o -> when (beat) { Why.BREAK, Why.STAND -> { put(plot.near(o)); true }; Why.SAME -> { val x = plot.back(o); val top = P(-h, a); val m = listOf(top, P.O, P(-h, 0)).minBy { it far x }; if (m far x < 1.2) pickTwin(m == top); true }; else -> false } }, onMove = { o, _ -> if (beat == Why.BREAK || beat == Why.STAND) put(plot.near(o)) })
        Floor(t, plot, if (free) "Dots, with an elbow to pull" else "An elbow and its turned twin on one row", Seen(beat.name, plot::at, u, sizes), dots = if (free) 0.8f else 0.35f, lamp = false, hands = hands) { p -> val tags = ArrayList<Tag>()
            when { beat == Why.BREAK -> { elbow(p, P.O, u.p, t, wide = 6.dp); flour(p, P.O, u.p, t.line); turned(p, S.O, u, 90.0, t); squareMark(p, P.O, u.p, u.left.p, t.good, 0.6); tags += near("$u", u.p, u.p.dir, t.ink, 17f, "u"); tags += near("${u.left}", u.left.p, u.left.p.dir, t.ink, 17f, "l"); cap(p, u.p, t) }
                free -> { val q = ring(S.O, u, u.left).map { it.p }; val path = androidx.compose.ui.graphics.Path(); q.map(p::at).forEachIndexed { i, o -> if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }; path.close(); drawPath(path, yellow.copy(alpha = 0.22f)); elbow(p, P.O, u.p, t, wide = 6.dp); for (i in 0..3) flour(p, q[i], q[(i + 1) % 4], t.line, wide = 4.dp); tags += org.navgurukul.geometry.kit.geo.inside("${u.sq}", q, t.ink, 22f); if (beat == Why.STAND) cap(p, u.p, t) }
                else -> { val e = P(a, h); val top = P(-h, a); val pd = e.dir; flour(p, P(-h - 1.2, 0.0), P(a + 1.2, 0.0), t.line, wide = 3.dp, alpha = 0.7f); elbow(p, P.O, e, t); tags += near(la, P(a / 2.0, 0.0), -90.0, t.across, 20f, "a1"); tags += near(lb, P(a.toDouble(), h / 2.0), 0.0, t.up, 20f, "b1"); wedge(p, P.O, 0.0, pd, yellow)
                    if (beat == Why.LETTERS) { flour(p, P.O, e, t.line) } else { if (beat != Why.TOGETHER) { rod(p, P(-h, 0), P.O, true, t); rod(p, P(-h, 0), top, false, t); flour(p, P.O, top, t.line); tags += near(lb, P(-h / 2.0, 0.0), -90.0, t.up, 20f, "b2"); tags += near(la, P(-h.toDouble(), a / 2.0), 180.0, t.across, 20f, "a2"); squareMark(p, P(-h, 0), P(1, 0), P(0, 1), t.soft, 0.35) }; squareMark(p, P(a, 0), P(-1, 0), P(0, 1), t.soft, 0.35)
                        flour(p, P.O, e, t.line); val k = move.v
                        if (beat == Why.TOGETHER) { val w = e * (1 - k); wedge(p, w, 180 + pd + 180 * k, 270 + 180 * k, red); if (k == 1.0) { thread(p, P.O, P(0, h + 0.6), t.line); tags += near("90°", P(0.35, 0.8), 60.0, t.good, 22f, "s") } } else { wedge(p, e, 180 + pd, 270.0, red); if (beat >= Why.REST) { wedge(p, P.O, 90 + pd, 180.0, red); wedge(p, top, 270.0, 270 + pd, yellow) }; if (beat == Why.REST) tags += near("?", (e.unit + top.unit).unit * 0.9, 90.0, t.ink, 24f, "q"); if (beat == Why.ALL) { squareMark(p, P.O, e, top, t.good, 0.7, open.f); tags += near("90°", (e.unit + top.unit).unit * 1.0, 90.0, t.good, 22f, "q") } } } } }
            names(p, names, tags, t.paper()) } } }
private fun String.last0() = lastOrNull() ?: ' '
/** A slim corner, filled: from one direction to another, against the clock. */
internal fun DrawScope.wedge(p: Plot, at: P, from: Double, to: Double, color: Color, r: Double = 0.95) { val o = p.at(at); val k = p.px(r); val by = norm(to - from); drawArc(color.copy(alpha = 0.55f), -from.toFloat(), -by.toFloat(), true, o - Offset(k, k), Size(2 * k, 2 * k)); drawArc(color, -from.toFloat(), -by.toFloat(), false, o - Offset(k, k), Size(2 * k, 2 * k), style = Stroke(2.5.dp.toPx())); p.ink.arc(o, k, -from.toFloat(), -by.toFloat(), 2.dp.toPx()) }
