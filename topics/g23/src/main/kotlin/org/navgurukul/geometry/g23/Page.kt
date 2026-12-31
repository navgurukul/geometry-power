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
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import org.navgurukul.geometry.core.geo.Kind
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.rememberNames


import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.sans

// Rain on the notebook: a page that names a shape from its addresses. First every line is there, then rain takes some, then all but the addresses.

/** What a line of the page is about, so that it can light up on the picture. */
internal enum class Part { AB, BC, TEST, LONG, NAME }
/** A page of work about [q]. [u] and [v] are the steps it uses, true or not. [rain]: the lines that cannot be read. */
internal class Work(val q: NameQ, val u: S = q.u, val v: S = q.v, val rain: Boolean = false) { val c = q.corners
    fun line(p: Part, open: Boolean): String = when (p) { Part.AB -> "A to B: '$u'"; Part.BC -> if (open) "B to C: ( ?, ? )" else "B to C: '$v'"
        Part.TEST -> "${test(u, v)} = ${if (open) "?" else "'${n(u dot v)}'"}"; Part.LONG -> "Sides: '√${u.sq}' and ${if (open) "√ ?" else "'√${v.sq}'"}"; Part.NAME -> if (open) "So it is a ..." else "So it is ${closest(made(u, v))!!.a}" }
    /** What a line says, in few words. */
    fun about(p: Part) = when (p) { Part.AB -> "B take away A, and the same from D to C."; Part.BC -> "C take away B, and the same from A to D."; Part.TEST -> "'0' means that the corner at B is 'square'."; Part.LONG -> "${root(u)}, and ${root(v)}."; Part.NAME -> "The name comes last, when all is checked." }
    private fun root(s: S) = "${abs(s.x)} × ${abs(s.x)} + ${abs(s.y)} × ${abs(s.y)} = ${s.sq}"
    companion object {
        /** A rectangle whose step along the side [ab] (else BC) was taken with a minus lost, so that the test, the sides and the name all went wrong with it. */
        fun wrong(rng: kotlin.random.Random, ab: Boolean): Work { while (true) { val q = Make.name(rng, Kind.RECTANGLE, false, true, false); val (a, b) = q.corners.drop(if (ab) 0 else 1); val s = Wrong.lost(a, b); val other = if (ab) q.v else q.u
            if (s == b - a || s.flat || s cross other == 0 || s dot other == 0 || s.sq == (b - a).sq || s.sq > 90) continue; return if (ab) Work(q, u = s) else Work(q, v = s) } } } }
private enum class Pg { READ, WHICH, FOUND, STEP, SUM, ROOT, NAME, FULL, WRONG, FIX, FIXED, LAST }

@Composable internal fun SmudgedPage(stage: Stage) { val t = Hue.desk; val sounds = LocalSounds.current; val deep = stage.depth >= 3
    val read = remember { Work(Make.name(stage.rng, Kind.RECTANGLE, false, true, false)) }; val wet = remember { Work(Make.name(stage.rng, Kind.RHOMBUS, false, true, false), rain = true) }; val inAB = remember { stage.rng.nextBoolean() }; val bad = remember { Work.wrong(stage.rng, inAB) }; val broken = if (inAB) Part.AB else Part.BC
    var beat by remember { mutableStateOf(if (deep) Pg.WRONG else Pg.READ) }; var lit by remember { mutableStateOf<Part?>(null) }; var looked by remember { mutableStateOf(setOf<Part>()) }; var typed by remember { mutableStateOf(listOf("", "")) }; var at by remember { mutableIntStateOf(0) }; var slips by remember { mutableIntStateOf(0) }; var loose by remember { mutableStateOf(false) }; var named by remember { mutableStateOf(false) }
    if (beat == Pg.LAST) { AskView(stage, remember { Make.name(stage.rng, listOf(Kind.RECTANGLE, Kind.RHOMBUS, Kind.SQUARE, Kind.PARALLELOGRAM).random(stage.rng), false, false, false) }, "Done") { val q = (if (deep) bad else read).q; stage.done(Keepsake("When opposite sides match, two steps give the name: is their test 0, and are they equally long?", "a × p + b × q = 0", "${q.u}, ${q.v}: ${sum(q.u.x * q.v.x, q.u.y * q.v.y)} = 0, so square corners")) }; return }
    val w = when (beat) { Pg.READ, Pg.WHICH, Pg.FOUND -> read; Pg.WRONG, Pg.FIX -> bad; Pg.FIXED -> remember { Work(bad.q) }; else -> wet }
    fun fresh(b: Pg) { beat = b; typed = listOf("", ""); at = 0; slips = 0; if (b == Pg.STEP || b == Pg.FIX || b == Pg.NAME) stage.asked() }
    fun tap(p: Part) { if (beat != Pg.READ && beat != Pg.WHICH && beat != Pg.WRONG) return; lit = p; when (beat) { Pg.READ -> { looked = looked + p; sounds.pop() }; Pg.WHICH -> if (p == Part.LONG) { beat = Pg.FOUND; sounds.good() } else { slips++; sounds.thud() }; else -> if (p == broken) { fresh(Pg.FIX); sounds.good() } else { slips++; sounds.thud() } } }
    val from = if (beat == Pg.FIX && inAB) 0 else 1; val b = w.c[from]; val c = w.c[from + 1]; val (bn, cn) = if (from == 0) "A" to "B" else "B" to "C"; val right = when (beat) { Pg.STEP, Pg.FIX -> (c - b).let { listOf(it.x, it.y) }; Pg.SUM -> listOf(w.u dot w.v); Pg.ROOT -> listOf(w.v.sq); else -> emptyList() }
    fun check() { val g = typed.take(right.size).map(::wholeOf); val ok = g == right; if ((beat == Pg.STEP || beat == Pg.FIX) && slips == 0) stage.answered(StepQ(b, c, false, true), "(${n(g[0]!!)}, ${n(g[1]!!)})", ok, hints = 1, look = Look.of(listOf(b.p, c.p), closed = false), stage = 2)
        if (ok) { sounds.good(); fresh(when (beat) { Pg.STEP -> Pg.SUM; Pg.SUM -> Pg.ROOT; Pg.ROOT -> Pg.NAME; else -> Pg.FIXED }) } else { slips++; sounds.thud(); typed = listOf("", ""); at = 0 } }
    /** The first name that is not simply a true one that says less is the answer; the page has already helped. */
    fun name(k: Kind) { if (k != w.q.best && k in w.q.has) { loose = true; sounds.pop(); return }; loose = false; if (!named) { named = true; stage.answered(w.q, k.say, k == w.q.best, hints = 1, guess = 0.25, look = Look.of(w.c.map { it.p }), stage = 3) }; if (k == w.q.best) { beat = Pg.FULL; sounds.good() } else { slips++; sounds.thud() } }
    val take = "Take $bn from $cn: '${n(c.x)} − ${b(b.x)}' and '${n(c.y)} − ${b(b.y)}'."
    val say = when (beat) { Pg.READ -> if (looked.isEmpty()) "Meena named this shape from its addresses. 'Tap a line' to see what it says." else "'Tap the lines' to see what each one says."; Pg.WHICH -> if (slips > 0 && lit != null) (when (lit) { Part.TEST -> "That line proves 'square corners'. A square has them too."; Part.NAME -> "That is what she found. Which line gives the 'reason'?"; else -> "One step shows how 'one' side runs. You need to compare." }) else "Which line shows that it is 'not a square'?"
        Pg.FOUND -> "Yes: √${w.u.sq} and √${w.v.sq} are 'not equal', so it is only a 'rectangle'."
        Pg.STEP -> if (slips == 0) "Rain fell on this page. What was the 'step' from B to C?" else take
        Pg.SUM -> if (slips == 0) "What does this line 'add up' to?" else "'${n(w.u.x * w.v.x)}' and '${n(w.u.y * w.v.y)}'. What do they make together?"
        Pg.ROOT -> if (slips == 0) "How long is BC? Which number stands under the 'root'?" else "'${abs(w.v.x)} × ${abs(w.v.x)}' and '${abs(w.v.y)} × ${abs(w.v.y)}'. Add them."
        Pg.NAME -> if (loose) "True, it is a parallelogram as well. Which name says 'more'?" else if (slips == 0) "And the last word? The two lines above it tell." else "The test gives ${n(w.u dot w.v)}, 'not 0': no square corners. But look at the sides."
        Pg.FULL -> "The page is whole: equal sides, leaning corners. It is a 'rhombus'."
        Pg.WRONG -> if (slips == 0) "One line went wrong, and later lines 'followed' it. Which one was it?" else if (lit == Part.AB || lit == Part.BC) (if (lit == Part.AB) Triple("B", "A", w.c[1] to w.c[0]) else Triple("C", "B", w.c[2] to w.c[1])).let { (p, o, d) -> "$p take away $o: ${d.first} − ${d.second} = ${d.first - d.second}. That line is 'right'." } else "That line only follows from an 'earlier' one. Look higher up."
        Pg.FIX -> if (slips == 0) "A 'minus' got lost there. Write the true step from $bn to $cn." else take; else -> "With ${mended(w, inAB)} the test gives '0'. It was a 'rectangle' all along." }
    val under = when (beat) { Pg.READ -> lit?.let(w::about) ?: ""; Pg.STEP, Pg.FIX -> if (slips == 0) "$bn is $b and $cn is $c." else ""; Pg.FULL -> "On the last page only the 'addresses' are left."; Pg.FOUND -> "On the next page, rain has fallen."; Pg.FIXED -> "One lost minus made three more lines wrong."; else -> "" }
    // Beside a keypad only the line to mend stands under the picture, with the line it is made from. So a page never has to be pushed up to be read.
    val lines = when (beat) { Pg.STEP -> listOf(Part.BC); Pg.FIX -> listOf(broken); Pg.SUM -> listOf(Part.BC, Part.TEST); Pg.ROOT -> listOf(Part.BC, Part.LONG); Pg.NAME -> listOf(Part.TEST, Part.LONG, Part.NAME); else -> Part.entries }
    Yard(t, say, under, low = 60, pad = { when (beat) {
        Pg.READ -> Go(t, "I have read it", on = looked.size >= 3) { beat = Pg.WHICH; lit = null }; Pg.WHICH, Pg.WRONG -> {}
        Pg.FOUND -> Go(t, "Turn the page") { lit = null; fresh(Pg.STEP) }
        Pg.NAME -> Line { for (k in NameQ.CHOICES) Card(t, k.say.replaceFirstChar { it.uppercase() }, on = !(loose && k == Kind.PARALLELOGRAM), size = 17) { name(k) } }
        Pg.FULL, Pg.FIXED -> Go(t, "Only addresses") { beat = Pg.LAST }
        else -> { Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { if (right.size == 2) Boxes(t, typed, at) { at = it } else Blank(t, if (beat == Pg.ROOT && typed[0].isNotEmpty()) "√${typed[0]}" else typed[0]); Go(t, "Write", on = typed.take(right.size).all { wholeOf(it) != null }) { check() } }; Keys(typed[at], WHOLE_KEYS) { v -> typed = typed.toMutableList().also { it[at] = v }; if (right.size == 2 && at == 0 && v.length >= n(right[0]).length && typed[1].isEmpty() && v != "−") at = 1 } } } }) { _ -> val p = Hue.page
        Column(Modifier.fillMaxSize().padding(horizontal = 12.dp).clip(RoundedCornerShape(6.dp)).background(p.ground(0f)).drawBehind { val x = 34.dp.toPx(); drawLine(Color(0x66D0455A), Offset(x, 0f), Offset(x, size.height), 1.5.dp.toPx()) }) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) { val plot = rememberPicture(Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()), w.c); val names = rememberNames()
                Floor(p, plot, "The shape: ${w.c.joinToString(", ")}", Seen(beat.name, plot::at, w.q, if (deep) bad else w), dots = 0.45f, lamp = false) { pl -> val ps = w.c.map { it.p }; val l = lit; val mid = org.navgurukul.geometry.core.geo.centroid(ps); val tags = w.c.mapIndexed { i, x -> near("${'A' + i} $x", x.p, (x.p - mid).dir, p.ink, 15f) }
                    for (i in 0..3) { val on = when (l) { Part.AB -> i == 0; Part.BC -> i == 1; Part.LONG -> i < 2; Part.NAME -> true; else -> false }; flour(pl, ps[i], ps[(i + 1) % 4], if (on) p.glow else p.line, wide = if (on) 5.dp else 3.dp, grains = false) }
                    if (l == Part.AB) elbow(pl, ps[0], w.q.u.p, p, wide = 5.dp); if (l == Part.BC) elbow(pl, ps[1], w.q.v.p, p, wide = 5.dp); if (l == Part.TEST) { if (w.q.u dot w.q.v == 0) squareMark(pl, ps[1], ps[0] - ps[1], ps[2] - ps[1], p.glow, 0.8) else arcMark(pl, ps[1], ps[0] - ps[1], ps[2] - ps[1], p.glow) }; names(pl, names, tags, p.paper()) } }
            for (x in lines) { val gone = w.rain && when (x) { Part.BC -> beat == Pg.STEP; Part.TEST -> beat <= Pg.SUM; Part.LONG -> beat <= Pg.ROOT; Part.NAME -> beat <= Pg.NAME; else -> false }
                PageLine(p, w.line(x, gone), lit == x, gone) { tap(x) } } } } }
/** The true step where the minus was lost. */
private fun mended(w: Work, ab: Boolean) = if (ab) w.q.u else w.q.v
/** The picture on the page: only the shape and its addresses, as large as they fit. The lamp may lie outside. */
@Composable private fun rememberPicture(area: Size, c: List<S>): Plot { val d = androidx.compose.ui.platform.LocalDensity.current.density; return remember(area, c) { val s = Span.of(c.map { it.p }); val k = minOf((area.width - 2 * minOf(62 * d, area.width / 4)) / s.w, (area.height - 2 * minOf(30 * d, area.height / 5)) / s.h); val h = P(area.width / k / 2, area.height / k / 2); Plot(Rect(Offset.Zero, area), Span(s.mid - h, s.mid + h)) } }
/** One written line. Where the rain fell, the ink has run. */
@Composable private fun PageLine(t: Tone, text: String, on: Boolean, gone: Boolean, onTap: () -> Unit) = Press(onTap, Modifier.fillMaxWidth().heightIn(min = 48.dp), color = if (on) Color(0x33F7B733) else Color.Transparent, shape = RoundedCornerShape(4.dp), border = null) {
    Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).drawBehind { drawLine(Color(0x552F6FB5), Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx()); if (gone) for (i in 0 until 7) { val x = size.width * (0.52f + 0.065f * i); drawCircle(Color(0xFF6D8FC9).copy(alpha = 0.13f + 0.03f * (i % 3)), (13 + 6 * (i * 5 % 3)).dp.toPx(), Offset(x, size.height * (0.4f + 0.1f * (i * 3 % 4)))) } }.padding(start = 44.dp, end = 8.dp, top = 6.dp, bottom = 6.dp), Alignment.CenterStart) { Say(tied(text), style = sans(17.sp, t.ink, FontWeight.SemiBold), glow = t.glow) } }
