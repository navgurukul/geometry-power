package org.navgurukul.geometry.g36

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.shape
import org.navgurukul.geometry.kit.sans

// The proof: claims about notes, about one straight cut, or in words alone. No sheet, no tape, no lamps, no hints.

@Composable internal fun Proof(stage: Stage) { val which = remember { if (stage.rng.nextInt(3) == 0) 2 else if (stage.depth <= 2) 0 else 1 }; when (which) { 0 -> SixNotes(stage); 1 -> OneCut(stage); else -> Asha(stage) } }
private val KEEP = Keepsake("A claim speaks about every case its 'if' lets in. One breaker ends it. To finish it, check every case or give a reason.", "A → B breaks at: A, not B")

// ---- Six notes

/** Value, length and width in millimetres, and the colour of the paper. */
internal class Note(val rupees: Int, val long: Int, val wide: Int, val paper: Color)
internal val NOTES = listOf(Note(10, 123, 63, Color(0xFFB9855E)), Note(20, 129, 63, Color(0xFFC6C94A)), Note(50, 135, 66, Color(0xFF5CC0D6)), Note(100, 142, 66, Color(0xFFB9A6DC)), Note(200, 146, 66, Color(0xFFF0A836)), Note(500, 150, 66, Color(0xFFA9ABA1)))
/** Whether these two break "a longer note is wider". */
internal fun narrowPair(a: Note, b: Note) = (a.long - b.long) * (a.wide - b.wide) <= 0

@Composable private fun SixNotes(stage: Stage) { val q = remember { stage.asked(); Make.now(Task.Now("", "", "triangles", 500, 0, null)) }; var step by remember { mutableIntStateOf(0) }; var first by remember { mutableStateOf("") }; var two by remember { mutableStateOf(listOf<Int>()) }; var none by remember { mutableStateOf(false) }; var last by remember { mutableStateOf("") }; val sound = LocalSounds.current; val pair = !none && two.size == 2 && narrowPair(NOTES[two[0]], NOTES[two[1]]); val good = first == CERTAIN && pair && last == OPEN
    fun close(s: String) { last = s; val ok = first == CERTAIN && pair && s == OPEN; stage.answered(q, if (s != OPEN) s else if (ok) OPEN else "notes: $first, ${if (pair) "broken" else "not broken"}", ok, guess = 1 / 20.0, stage = 2); step = 3; if (ok) sound.good() else sound.thud() }
    val paperSay = when (step) { 0 -> "“A note worth 'more' is 'longer'.” What can be said of it, for 'these six'?"; 1 -> "“A 'longer' note is 'wider'.” Tap two notes that break it, or say that none do."; 2 -> "A claim about triangles fits 'all 500' that were tried. What can be said?"; else -> if (good) "Yes: six notes can 'all' be checked, but triangles have no end." else if (last != OPEN) "500 fits do not settle it: there is no end of triangles." else if (first != CERTAIN) "The six notes get longer each time, and 'all six' are here: that is certain." else "₹10 and ₹20: one is longer, and they are 'equally' wide. That breaks it." }
    Place(Rooms.paper, paperSay, "", high = 72, pad = { when (step) { 0, 2 -> Reach { for ((k, s) in listOf(CERTAIN to "It is certain", BROKEN to "It is broken", OPEN to "Not settled yet")) Pick(s) { if (step == 0) { first = k; step = 1 } else close(k) } }
        1 -> Reach { Pick("None do") { none = true; step = 2 }; Go("These two", two.size == 2) { step = 2 } }; else -> Go("Finish") { stage.done(KEEP) } } }) {
        if (step == 2) Canvas(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp).semantics { contentDescription = "500 triangles, each with a tick, and room for more" }) { crowd() }
        else Column(Modifier.fillMaxSize().padding(horizontal = 14.dp), Arrangement.spacedBy(7.dp, Alignment.CenterVertically)) { for ((i, n) in NOTES.withIndex()) { val on = i in two && !none; val lit = step == 3 && (if (two.size == 2 && pair) on else i < 2)
            Row(Modifier.weight(1f, false).fillMaxWidth().heightIn(max = 64.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Press({ two = if (on) two - i else (two + i).takeLast(2) }, Modifier.weight(n.long / 200f).height((n.wide * 0.86).dp).semantics { contentDescription = "₹${n.rupees}: ${n.long} by ${n.wide} mm" + if (on) ", chosen" else "" }, color = n.paper, shape = RoundedCornerShape(3.dp), border = if (on || lit) Color(0xFFA01B34) else Color(0x883A1A1C), borderWidth = if (on || lit) 3.dp else 1.dp, enabled = step == 1) {
                Box(Modifier.fillMaxSize()) { Canvas(Modifier.fillMaxSize()) { guilloche(i) }; T("₹${n.rupees}", display(21.sp, WAX), Modifier.align(Alignment.CenterStart).padding(start = 10.dp)) } }
                Box(Modifier.weight(1f - n.long / 200f)) { T("${n.long} × ${n.wide}", sans(15.sp, WAX, FontWeight.SemiBold)) } } }; T("Length × width, in millimetres", sans(14.sp, WAX), Modifier.padding(top = 2.dp)) } } }
/** Fine rings, so that a note looks like paper money and like no real one. */
private fun DrawScope.guilloche(k: Int) { val c = Offset(size.width * 0.72f, size.height / 2); for (i in 0..6) drawCircle(Color(0x33000000), size.height * (0.12f + 0.055f * i), c + Offset(((i + k) % 3 - 1) * 5.dp.toPx(), 0f), style = Stroke(1.dp.toPx())); drawRect(Color(0x33FFFFFF), Offset(size.width * 0.93f, 0f), Size(3.dp.toPx(), size.height)); drawRect(Color(0x33000000), Offset(5.dp.toPx(), 5.dp.toPx()), Size(size.width - 10.dp.toPx(), size.height - 10.dp.toPx()), style = Stroke(1.dp.toPx())) }
private fun DrawScope.crowd() { val n = 540; val across = 20; val s = minOf(size.width / across, size.height / (n / across)); val x0 = (size.width - s * across) / 2; val path = androidx.compose.ui.graphics.Path(); for (i in 0 until n) { val o = Offset(x0 + (i % across + 0.5f) * s, (i / across + 0.5f) * s); val r = s * 0.36f; val a = i * 2.4f; fun at(k: Float, m: Float) = Offset(o.x + r * m * kotlin.math.cos(a + k), o.y + r * m * kotlin.math.sin(a + k))
        val p = at(0f, 1f); val q = at(1.7f + (i % 7) * 0.13f, 0.9f); val w = at(3.6f + (i % 5) * 0.2f, 1f); path.moveTo(p.x, p.y); path.lineTo(q.x, q.y); path.lineTo(w.x, w.y); path.close(); if (i == 499) { drawPath(path, Color(0xFFD99A17)); drawPath(path, WAX, style = Stroke(0.8.dp.toPx())); path.rewind() } }; drawPath(path, Color(0xFFA98A66), style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f)))) }

// ---- One straight cut

private const val KNIFE = 2.5
private class If(val say: String, val truth: Boolean)
@Composable private fun OneCut(stage: Stage) { val q = remember { stage.asked(); Q("both-ways", 0.8, Task.Judge(Claim.K), "always, always", emptyMap(), 3, 1 / 27.0) }; var ps by remember { mutableStateOf(listOf(P(1, 0), P(5, 0), P(6, 3), P(3, 5), P(0, 3))) }; var step by remember { mutableIntStateOf(0) } // cut and pull, save it, turn it round, told
    var cut by remember { mutableStateOf<List<List<P>>?>(null) }; var broke by remember { mutableStateOf(false) }; var saved by remember { mutableStateOf<If?>(null) }; val sound = LocalSounds.current; val run by rememberRun(cut, stage.still, 700); val pieces = cut?.size ?: 0; val ifs = remember { listOf(If("If it has no dent", true), If("If it has four corners", false), If("If all its sides are the same", false)).shuffled(stage.rng) }; var said by remember { mutableStateOf<Verdict?>(null) }; val good = broke && saved?.truth == true && said == Verdict.ALWAYS
    val say = when (step) { 0 -> when { pieces > 2 -> "$pieces pieces! That breaks it."; pieces == 2 -> "Two pieces: this shape 'fits' the claim."; cut != null -> "The knife missed it: put corners on both sides of the line."; else -> "Can you 'break' this claim, with one level cut?" }; 1 -> "Which 'if' would make the claim 'always' true?"; 2 -> "Now turned round: is this one 'always', 'sometimes' or 'never' true?"
        else -> if (good) "Yes, it works both ways: at any 'dent', some cut goes in twice." else if (!broke) "A shape with a 'dent' can fall into three pieces." else if (saved?.truth != true) "Those can have a dent too. With 'no dent', a cut goes in once and out once." else "'Always': where there is a dent, some cut goes in 'twice'." }
    fun close(v: Verdict) { said = v; val ok = broke && saved?.truth == true && v == Verdict.ALWAYS; stage.answered(q, (if (!broke) "not broken, " else "") + "${if (saved?.truth == true) "always" else "sometimes"}, ${v.say}", ok, guess = q.luck, stage = 3); step = 3; if (ok) sound.good() else sound.thud() }
    Place(Rooms.paper, say, if (step == 0 && cut == null) amiss(ps, 5) ?: "Drag a corner, or tap a dot for it." else "", high = 72, pad = { when (step) { 0 -> if (cut == null) Reach { Pick("Nothing breaks it") { step = 1 }; Go("Cut", proper(ps, 5)) { cut = if (ps.all { it.y > KNIFE } || ps.all { it.y < KNIFE }) listOf(ps) else sliced(ps, KNIFE); if (cut!!.size > 2) { broke = true; sound.good() } else sound.thud() } } else if (broke) Go("Mend the claim") { step = 1 } else Reach { Pick("Nothing breaks it") { step = 1 }; Go("Another shape") { cut = null } }
        1 -> Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) { for (i in ifs) Pick(i.say) { saved = i; step = 2 } }; 2 -> Stamps { close(it) }; else -> Go("Finish") { stage.done(KEEP) } } }) {
        Column(Modifier.fillMaxSize().padding(horizontal = 14.dp), Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) {
            if (step == 0) Paper36("One straight cut makes two pieces."); if (step == 1) Paper36("…, one straight cut always makes two pieces.") else if (step >= 2) { Paper36("If it has no dent, every straight cut makes two pieces.", if (step == 3) Verdict.ALWAYS else null); Paper36("If every straight cut makes two pieces, it has no dent.", if (step == 3) Verdict.ALWAYS else null) }
            Box(Modifier.weight(1f).fillMaxWidth()) { val shown = if (step == 3) DENTED else ps; val apart = if (step == 3) sliced(DENTED, KNIFE) else cut
                if (apart == null) DotCloth(shown, 5, Modifier.fillMaxSize(), step, step == 0, measures = false, ink = WAX, thread = Color(0xFFA01B34), paper = Color(0xFFFBF3E3), ground = { knife(it) }) { ps = it }
                else Canvas(Modifier.fillMaxSize().semantics { contentDescription = "${apart.size} pieces" }) { val p = Plot.fit(DOTS, size, 34.dp.toPx()); val d = (if (step == 3) 1f else run) * 12.dp.toPx(); for ((i, piece) in apart.withIndex()) { val up = piece.sumOf { it.y } / piece.size > KNIFE; val left = (piece.sumOf { it.x } / piece.size - 3).toFloat(); val o = Plot(p.rect.translate(left * d * 0.25f, if (up) -d else d), p.bounds); shape(o, piece, WAX, listOf(Color(0x88F2B632), Color(0x887AC0E6), Color(0x88E88A8A), Color(0x889AD08A), Color(0x88C5A6E0))[i % 5], 3.dp) }; knife(p) } } } } }
private val DENTED = listOf(P(1, 0), P(5, 0), P(5, 5), P(3, 1), P(1, 5))
private fun DrawScope.knife(p: Plot) { val y = p.at(P(0.0, KNIFE)).y; drawLine(Color(0xFF6A7178), Offset(0f, y), Offset(size.width, y), 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 5.dp.toPx()))); drawRoundRect(Color(0xFF3A1A1C), Offset(0f, y - 5.dp.toPx()), Size(16.dp.toPx(), 10.dp.toPx()), CornerRadius(3.dp.toPx())) }
@Composable internal fun Paper36(text: String, stamp: Verdict? = null) = Box { Box(Modifier.fillMaxWidth().background(CREAM, RoundedCornerShape(7.dp)).border(1.dp, Color(0x553A1A1C), RoundedCornerShape(7.dp)).padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = if (stamp == null) 10.dp else 16.dp)) { T(text, sans(17.sp, WAX, FontWeight.SemiBold)) }; if (stamp != null) Imprint(stamp, Modifier.align(Alignment.BottomEnd).padding(end = 6.dp)) }

// ---- In words alone

/** A true claim, and a triangle that does not have its 'if' but has its 'then'. It breaks the reverse. */
internal class Shown36(val claim: Claim, val sides: Triple<Int, Int, Int>, val also: String)
internal val SHOWN = listOf(Shown36(Claim(Prop.THREE, Prop.SHARP), Triple(5, 6, 7), "all corners sharp"), Shown36(Claim(Prop.SQUARE, Prop.NO_WIDE), Triple(6, 7, 8), "all corners sharp"), Shown36(Claim(Prop.THREE, Prop.NOT_LANKY), Triple(4, 5, 6), "not lanky"))
@Composable private fun Asha(stage: Stage) { val it = remember { SHOWN.random(stage.rng) }; val claim = it.claim; val back = remember { claim.reverse }; val q = remember { stage.asked(); Make.both(claim, stage.rng, false) }; var on by remember { mutableStateOf(setOf<Int>()) }; var done by remember { mutableStateOf(false) }; val sound = LocalSounds.current; val (a, b, c) = it.sides; val ps = remember(done) { if (done) posed(stage, tri(c.toDouble(), b.toDouble(), a.toDouble())).ps else emptyList() }; val good = on == setOf(1)
    fun word(i: Int) = if (i in on) "sometimes" else "always"
    Place(Rooms.paper, if (!done) "Asha makes a triangle with sides $a, $b and $c: ${it.also}." else if (good) "Yes: it does not have the first 'if', so it breaks only the claim 'turned round'." else if (0 in on) "Hers does not have the first 'if', so it cannot break that claim." else "It has the 'if' of the second claim and not its 'then', so it breaks that one.", if (done) "" else "Tap each claim that it 'breaks'." + if (claim.lanky) " $LANKY_IS" else "", high = 72,
        pad = { if (done) Go("Finish") { stage.done(KEEP) } else Go(if (on.isEmpty()) "It breaks neither" else if (on.size == 2) "It breaks both" else "It breaks this one") { done = true; val given = "${word(0)}, ${word(1)}"; stage.answered(q, given, given == q.answer, guess = 0.25, stage = 3); if (given == q.answer) sound.good() else sound.thud() } }) {
        Column(Modifier.fillMaxSize().padding(horizontal = 14.dp), Arrangement.spacedBy(16.dp, Alignment.CenterVertically)) { for ((i, k) in listOf(claim, back).withIndex()) { val hit = if (done) i == 1 else i in on
            Press({ on = if (i in on) on - i else on + i }, Modifier.fillMaxWidth().semantics { contentDescription = k.say() + if (i in on) " Chosen" else "" }, color = if (hit) Color(0xFFFFDC8C) else CREAM, shape = RoundedCornerShape(8.dp), border = if (hit) Color(0xFFA01B34) else Color(0x773A1A1C), borderWidth = if (hit) 3.dp else 1.dp, enabled = !done) { Column(Modifier.fillMaxWidth().padding(14.dp), Arrangement.spacedBy(4.dp)) { T(k.say(), sans(19.sp, WAX, FontWeight.SemiBold)); if (done) T(if (i == 1) "broken by it" else "not touched by it", sans(16.sp, if (i == 1) Color(0xFFA01B34) else Color(0xFF5A6B3A), FontWeight.Bold)) } } }
            if (done) Figure36(ps, Modifier.weight(1f).fillMaxWidth()) else { val set = rememberGeo(); Canvas(Modifier.weight(1f, false).fillMaxWidth().heightIn(max = 190.dp).fillMaxSize().semantics { contentDescription = "Three sticks, $a, $b and $c long" }) { val unit = (size.width - 70.dp.toPx()) / 8f; for ((i, n) in listOf(a, b, c).withIndex()) { val y = size.height * (i + 0.5f) / 3; val x0 = 44.dp.toPx() + i * 7.dp.toPx(); val tilt = listOf(-7f, 5f, -4f)[i].dp.toPx(); val p = Offset(x0, y - tilt / 2); val e = Offset(x0 + kotlin.math.sqrt(n * unit * n * unit - tilt * tilt), y + tilt / 2); drawLine(WAX, p, e, 13.dp.toPx(), StrokeCap.Round); drawLine(Color(0xFFD9A860), p, e, 10.dp.toPx(), StrokeCap.Round); for (k in 1 until n) { val m = p + (e - p) * (k / n.toFloat()); drawLine(WAX, m - Offset(0f, 5.dp.toPx()), m + Offset(0f, 5.dp.toPx()), 1.5.dp.toPx()) }; geo(set, "$n", Offset(18.dp.toPx(), y), display(21.sp, WAX)) } } } } } }
