package org.navgurukul.geometry.g04

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.rememberGeo
import kotlin.math.min

private object Desk { val wood = Brush.verticalGradient(listOf(Color(0xFF3E5B52), Color(0xFF2B423C))); val page = Color(0xFFFBF6E6); val rule = Color(0xFFBFD3DB); val pen = Color(0xFF2B3F73); val red = Color(0xFFC63B3B); val steel = Brush.verticalGradient(listOf(Color(0xFFF1F5F8), Color(0xFFAAB8C2), Color(0xFFDCE5EA)))
    val slips = listOf(Color(0xFFF2B84B), Color(0xFF6FC3A6), Color(0xFFE98A8A), Color(0xFF7FB2E5), Color(0xFFC79BE0), Color(0xFFB9CF6A)) }

/**
 * A surveyor's note on some roads, with one number written down wrong. Corners laid side by side on a straight bar must fill it exactly: the liar is the one in every misfit.
 * Someone who comes back starts from the other end: the liar no longer matches its twin across, and as three corners in a row hold just one of the two, a single go on the bar settles which it is.
 */
@Composable
internal fun LyingWay(stage: Stage) { val notes = remember { if (stage.depth <= 2) listOf(Notes.make(2, stage.rng), Notes.make(3, stage.rng)) else listOf(Notes.make(3, stage.rng), Notes.make(3, stage.rng)) }; val duel = stage.depth >= 3; var i by remember { mutableIntStateOf(0) }
    if (i < notes.size) key(i) { Survey(stage, notes[i], duel && i == 0) { i++ } } else LaunchedEffect(Unit) { stage.done(keep(notes.last().truth)) } }

@Composable
private fun Survey(stage: Stage, q: Note, duel: Boolean, next: () -> Unit) { var twins by remember { mutableStateOf(listOf<Int>()) }; var met by remember { mutableStateOf(!duel) }; val sounds = LocalSounds.current; val set = rememberGeo(); val n = q.n; val plan = remember { q.truth.plan() }; val turn = remember { stage.rng.nextInt(8, 82) + 90.0 * stage.rng.nextInt(4) }; var on by remember { mutableStateOf(listOf<Int>()) }; val tried = remember { mutableStateMapOf<Int, Boolean>() }; var blame by remember { mutableStateOf(false) }; var who by remember { mutableStateOf<Int?>(null) }; var typed by remember { mutableStateOf("") }; var said by remember { mutableStateOf<Int?>(null) }; val drop = remember { Animatable(1f) }
    LaunchedEffect(on, said) { if ((on.isNotEmpty() || said != null) && !stage.still) { drop.snapTo(0f); drop.animateTo(1f, spring(0.62f, 420f)) } else drop.snapTo(1f) }
    val start = if (on.size == q.half) q.start(on) else null; val total = q.total(on); val caught = who == q.at; val roads = if (n == 4) "two" else "three"; val need = if (n == 4) "two" else "three"
    fun lay(i: Int) { if (said != null || caught) return
        if (!met) { twins = if (twins.size == 2 || i in twins) listOf(i) else twins + i; if (twins.size == 1) sounds.note(300.0, 150, 0.2f) else if ((twins[0] - i).mod(n) == q.half && q.says[twins[0]] != q.says[i]) { met = true; sounds.good() } else sounds.thud(); return }
        if (blame) { who = i; if (i == q.at) { sounds.good(); stage.asked(); on = emptyList() } else sounds.thud(); return }
        on = if (on.size == q.half || i in on) listOf(i) else on + i; sounds.note(262.0 + 40 * on.size, 160, 0.2f); if (on.size == q.half) q.start(on)?.let { s -> val ok = q.total(on) == 180; tried[s] = ok; if (duel) blame = true; if (ok) sounds.pop() else sounds.thud() } }
    fun answer() { val v = typed.toInt(); said = v; val t = q.truth.sizes[q.at]; stage.answered(Small("one-side", if (n == 4) 0.15 else 0.25, "$t", slips(q.truth, q.truth.sizes.indices.toSet() - q.at, q.at).filterKeys { it != Bug.ACROSS }.mapValues { "${it.value}" } + (Bug.TOTAL to "${180 + t}")), "$v", stage = if (duel) 3 else 2); if (v == t) sounds.good() else sounds.thud() }
    val inFit = who?.let { w -> tried.entries.firstOrNull { (s, ok) -> ok && w in q.side(s) } }
    val say = when { said != null -> { val t = q.truth.sizes[q.at]; if (said == t) Told("Now every side of every road fills the bar.") else Told(meant(said!!, t), "Beside it on the road lie ${(q.side(q.at) - q.at).joinToString(" and ") { deg(q.truth.sizes[it]) }}.") }
        !met -> if (twins.size < 2) Told(if (twins.isEmpty()) "One number here is wrong. Which two corners across do not match?" else "And which one across from it?") else if ((twins[0] - twins[1]).mod(n) != q.half) Told("Those two are not straight across from each other.") else Told("${deg(q.says[twins[0]])} and ${deg(q.says[twins[1]])} match. Try another two.")
        duel && caught -> Told("Yes, ${deg(q.wrong)} is the wrong one. What should the note say?")
        duel && blame -> { val fits = total == 180; val pair = twins.sorted().joinToString(" or ") { deg(q.says[it]) }; val w = who; if (w == null) Told((if (fits) "They fill the bar exactly." else if (total < 180) "They leave ${deg(180 - total)} of the bar empty." else "They run ${deg(total - 180)} past the bar.") + " So which is wrong, $pair?") else if (w !in twins) Told("Only one number is wrong, and it is $pair.") else Told(if (fits) "But ${deg(q.says[w])} was on the bar, and the bar was full." else "But ${deg(q.says[w])} was not on the bar, and the bar did not fit.") }
        duel && on.isEmpty() -> Told("So one of these two is wrong.", "Lay three side by side on the bar to settle it.")
        caught -> Told("${deg(q.wrong)} is in every set that did not fit. What should the note say?"); blame && who != null -> Told(if (inFit != null) "But ${deg(q.says[who!!])} was in a set that filled the bar." else "But a set without ${deg(q.says[who!!])} did not fit either.", "Which is in every set that did not fit?"); blame -> Told("Tap the number that is wrong.")
        start != null && total == 180 -> Told("They fill the bar exactly, so none of these is wrong.", if (q.suspects(tried).size == 1) null else "Try other corners side by side."); start != null -> Told(if (total < 180) "They leave ${deg(180 - total)} of the bar empty, so one of these is wrong." else "They run ${deg(total - 180)} past the bar, so one of these is wrong.", if (q.suspects(tried).size > 1) "Try others, to find out which." else null)
        on.size == q.half -> Told("Only corners side by side lie along one road. Pick $need in a row."); on.isNotEmpty() -> Told("Now a corner right beside it."); tried.isEmpty() -> Told("One number in this note on $roads straight roads is wrong.", "Test $need corners side by side on the bar."); else -> Told("Tap $need corners side by side.") }
    Shore(say.say, Desk.wood, more = say.more, lines = 3, foot = if (said != null) 112.dp else if (caught) 166.dp else 56.dp, pad = { if (said != null) { val s = q.side(q.at); Sum(s.joinToString(" + ") { deg(q.truth.sizes[it]) } + " = 180°"); Go("Go on", onClick = next) } else if (caught) { Bar { Slip(typed); Go("Correct it", (typed.toIntOrNull() ?: 0) in 1..360, wide = 96.dp, onClick = ::answer) }; Digits(typed) { typed = it.trimStart('0') } }
        else if (!duel && q.suspects(tried).size == 1) { if (blame) Card("Test more first") { blame = false; who = null; on = emptyList() } else Go("I know which one") { blame = true; who = null } } }) { w, h ->
        val dens = LocalDensity.current; val d = dens.density; val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val bench = if (caught && said == null) 0f else min(150 * d, H * 0.36f); val u = min(min(W / 300f, (H - bench - 8 * d) / 244f), 1.3f * d); val spare = (H - bench - 244 * u).coerceAtLeast(0f); val c = Offset(W / 2, 4 * d + 118 * u + min(spare * 0.3f, 14 * d)); val l = remember(W, H, bench) { Lines.of(c, 104 * u, u, plan, turn) }; val past = said.let { v -> v != null && q.side(q.at).sumOf { if (it == q.at) v else q.says[it] } > 195 }
        // A number far too wide turns on below the bar, so then the bar moves up to leave room for all of it.
        val br = if (past) (H - c.y - 118 * u - 22 * d) / 2 else min(bench - 34 * d, W / 2 - 24 * d); val bar = if (past) Offset(W / 2, H - br - 8 * d) else Offset(W / 2, H - 22 * d - spare * 0.35f)
        Canvas(Modifier.fillMaxSize().testTag("note").semantics { shows(q); contentDescription = "The note. Corners, going round: " + q.says.joinToString { deg(it) } }.finger({ close(it, c, 116 * u) }, onUp = { p, tap -> if (tap) l.at(p)?.let(::lay) })) { page(c, u, d)
            for (i in 0 until n) { val hot = i in on || i == who || duel && i in twins && (!met || on.isEmpty() || blame); wedge(c, 78 * u, l.dir(i), l.open(i), Desk.slips[i].copy(alpha = if (hot) 0.85f else 0.34f)); if (hot) arcLine(c, 78 * u, l.dir(i), l.open(i), if (i == who) (if (said != null) Color(0xFF2C8A5B) else Desk.red) else Desk.pen, 2.6f * u) }
            for ((a, b) in l.pairs) { drawLine(Desk.pen, l.tip(a), l.tip(b), 2.6f * u, StrokeCap.Round) }; drawCircle(Desk.pen, 4 * u, c)
            // What has been laid on the bar stays noted along the edge: a tick where a side fits, a cross where it does not.
            for ((s, fitted) in tried) { val ok = fitted || said != null; val from = l.dir(s); val by = l.open(s, s + q.half); val r = (90 + 6 * (s % q.half)) * u; arcLine(c, r, from + 4, by - 8, (if (ok) Color(0xFF2C8A5B) else Desk.red).copy(alpha = 0.8f), 2 * u, !ok); val at = c + ray(from + by / 2) * r; drawCircle(Desk.page, 9 * u, at); if (ok) tick(at, 0.75f * u, Color(0xFF2C8A5B)) else { drawLine(Desk.red, at - Offset(5 * u, 5 * u), at + Offset(5 * u, 5 * u), 2.6f * u, StrokeCap.Round); drawLine(Desk.red, at - Offset(5 * u, -5 * u), at + Offset(5 * u, -5 * u), 2.6f * u, StrokeCap.Round) } }
            for (i in 0 until n) { val v = if (i == q.at && said != null) q.truth.sizes[i] else q.says[i]; val at = c + ray(l.mid(i)) * (54 * u); tag(set, deg(v), at, 20f, Desk.pen, Color(0xCCFBF6E6)); if (i == q.at && caught) drawLine(Desk.red, at - Offset(17 * u, -7 * u), at + Offset(17 * u, -7 * u), if (said == null) 2.6f * u else 0.01f, StrokeCap.Round) }
            if (bench > 0) { val k = drop.value; var a = 0.0; val order = if (said != null) q.side(q.at) else start?.let { q.side(it) } ?: if (on.size < q.half) on else emptyList(); val late = if (said != null) q.at else on.lastOrNull()
                arcLine(bar, br, 0.0, 180.0, Color(0x66FFFFFF), 1.6f * d, true); drawRoundRect(Color(0x55000000), bar + Offset(-br - 14 * d, 2 * d), Size(2 * br + 28 * d, 13 * d), CornerRadius(3 * d)); drawRoundRect(Desk.steel, bar + Offset(-br - 14 * d, 0f), Size(2 * br + 28 * d, 11 * d), CornerRadius(3 * d))
                for (i in order) { val v = if (i == q.at) said ?: q.says[i] else q.says[i]; val lift = Offset(0f, -(1 - k) * 60 * d * (if (i == late) 1 else 0)); wedge(bar + lift, br - 4 * d, a, v.toDouble(), Desk.slips[i].copy(alpha = 0.92f)); drawLine(Desk.page, bar + lift, bar + lift + ray(a + v) * (br - 4 * d), 2 * d); tag(set, deg(v), bar + lift + ray(a + v / 2.0) * (br * 0.66f), 17f, Hue.ink, Color.Transparent); a += v }
                if ((start != null || said != null) && k > 0.9f) { if (a < 180) { wedge(bar, br - 4 * d, a, 180 - a, Color(0x33FF6A6A)); arcLine(bar, br, a, 180 - a, Color(0xFFFF9A9A), 3 * d) } else if (a > 180) { val over = minOf(a - 180, 178.0); wedge(bar, br - 4 * d, 180.0, over, Color(0x99C63B3B)); arcLine(bar, br - 4 * d, 180.0, over, Color(0xFFFF9A9A), 3 * d) } else tick(bar + Offset(br + 4 * d, -br * 0.8f), 1.2f * d, Color(0xFF8DE0B4)) }
                if (on.isEmpty() && said == null) word(set, "the straight bar", bar + Offset(0f, -br * 0.42f), 14f, Hue.cream.copy(alpha = 0.7f), false) } }
        if (!caught) Here { for (i in 0 until n) QuietSpot("Corner ${i + 1}, ${deg(q.says[i])}" + if (i in on) ", on the bar" else if (!met && i in twins) ", chosen" else "", c + ray(l.mid(i)) * (56 * u), if (n == 4) 52.dp else 44.dp) { lay(i) } } } }
private fun DrawScope.page(c: Offset, u: Float, d: Float) { val s = Size(276 * u, 236 * u); val o = c - Offset(138 * u, 118 * u); drawRoundRect(Color(0x55000000), o + Offset(3 * d, 5 * d), s, CornerRadius(8 * u)); drawRoundRect(Desk.page, o, s, CornerRadius(8 * u)); var y = o.y + 20 * u; while (y < o.y + s.height - 6 * u) { drawLine(Desk.rule.copy(alpha = 0.5f), Offset(o.x + 8 * u, y), Offset(o.x + s.width - 8 * u, y), 1 * u); y += 18 * u }; drawLine(Color(0x66E08A8A), Offset(o.x + 22 * u, o.y), Offset(o.x + 22 * u, o.y + s.height), 1.2f * u); for (k in 0..5) drawCircle(Color(0xFF2B423C), 3.4f * u, Offset(o.x + 10 * u, o.y + (24 + 38 * k) * u)); drawRoundRect(Color(0x22000000), o, s, CornerRadius(8 * u), style = Stroke(1 * u)) }
