package org.navgurukul.geometry.g13

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.corners
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.core.geo.regular
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.sans

// Proof of learning: a guard's log told in words, and a football laid flat. No foam, no pieces, no hints.

/** Three regular patches that meet at every corner of a ball. Laid flat they leave a gap, and that gap is why a ball is round. */
internal class Flat(val set: List<Int>) : Problem { val cs = set.map { wholeCorner(it)!! }; val gap = 360 - cs.sum(); override val family = Fam.POST; override val difficulty = 0.6; override val answer = "$gap"
    override val bugAnswers = mapOf(Bug.SWAP to 360 - set.sumOf { 360 / it }).filterValues { it > 0 && it != gap }.mapValues { "${it.value}" }
    val said get() = if (set.toSet().size == 1) "three patches with ${set[0]} sides" else if (set[1] == set[2]) "one patch with ${set[0]} sides and two with ${set[1]}" else "patches with ${set[0]}, ${set[1]} and ${set[2]} sides"
    companion object { val ALL = listOf(listOf(5, 6, 6), listOf(5, 6, 6), listOf(5, 5, 5), listOf(4, 6, 6), listOf(3, 10, 10), listOf(3, 8, 8), listOf(4, 6, 8), listOf(4, 6, 10)); fun make(rng: Random) = Flat(ALL.random(rng)) } }

private val PAPER = Color(0xFFFFFCF2)
@Composable
internal fun ProveIt(stage: Stage) { var ball by remember { mutableStateOf(false) }; if (!ball) GuardsLog(stage) { ball = true } else FlatBall(stage) { stage.done(Keep.home("6 corners, one of them the other way: still 360°")) } }

@Composable private fun androidx.compose.foundation.layout.BoxScope.Told(text: String) = Say(text, Modifier.align(Alignment.Center).padding(horizontal = 26.dp).widthIn(max = 420.dp).background(PAPER, RoundedCornerShape(12.dp)).padding(18.dp), sans(19.sp, Hue.ink, FontWeight.Medium, TextAlign.Start), Hue.coral)

@Composable
private fun GuardsLog(stage: Stage, next: () -> Unit) { val q = remember { Make.turning(6, 1, true, true, 0.0, Skin.TILE, stage.rng) }; val corner = remember { Missing(q.ps, 0, 0.0, Skin.TILE) }; val last = q.ts[0]; var typed by remember { mutableStateOf("") }; var one by remember { mutableStateOf<Int?>(null) }; var two by remember { mutableStateOf<Int?>(null) }; val sounds = LocalSounds.current; LaunchedEffect(Unit) { stage.asked() }; val k by rememberRun(one, stage.still, 1700, one != null); val fig = remember { fitted(q.ps, 190.0) }
    val log = remember { q.ts.drop(1).joinToString(", ") { if (it < 0) "'right' ${-it}°" else "left $it°" }.let { if (it.startsWith("'right'")) "'Right'" + it.drop(7) else it.replaceFirstChar { c -> c.uppercase() } } }
    val say = when { two != null -> if (two == 180 - last) "Yes. That turn and the corner inside make a 'half' turn." else "Inside it is '${180 - last}°'. Turn and corner make a half turn together."; one != null -> (if (one == last) "Yes, '$last°'. " else "It was '$last°': his turns make 360°. ") + "And the corner 'inside' there?"; else -> "How big was his 'last' turn?" }
    Deck(say, Ground.YARD, lines = 2, pad = { when { one == null -> Typing(typed, "°", { typed = it }) { one = it; typed = ""; val ok = it == last; if (ok) sounds.good() else sounds.thud(); stage.answered(q, "$it", ok, look = Look.PLAIN, stage = 3, turned = 0.0) }
        two == null -> Typing(typed, "°", { typed = it }) { two = it; val ok = it == 180 - last; if (ok) sounds.good() else sounds.thud(); stage.answered(corner, "$it", ok, look = Look.of(fig), stage = 3, turned = 0.0) }; else -> { Sum("180° − $last° = ${180 - last}°"); Go("Go on", onClick = next) } } }) {
        if (one == null) Told("A guard's walk round a building:\n\n$log\n\nThen one last turn, and he faces as he 'began'.")
        else { val set = rememberGeo(); Canvas(Modifier.fillMaxSize().semantics { contentDescription = "The way he walked, with every turn marked" }) { val u = density; val v = View.fit(fig, Rect(Offset.Zero, size), 58 * u, 1.3f * u); val o = fig.map(v::at); drawPath(pathOf(o), Color(0xFFB9A98F)); drawPath(pathOf(o), Color(0xFF6B5B45), style = Stroke(3 * u, join = StrokeJoin.Round)); val n = 6; val way = ease(k / 0.7f) * n
            fans(fig, q.ts, 36 * u, u, set, only = { i -> way >= (if (i == 0) n else i).toFloat() - 0.3f }, over = { for (i in 0 until n) { val g = (way - i).coerceIn(0f, 1f); if (g > 0) drawLine(Hue.ink, o[i], mix(o[i], o[(i + 1) % n], g), 4 * u, StrokeCap.Round) } }, at = v::at)
            if (two != null) cornerMark(fig, 0, v, u, set, "${180 - last}°") else if (k > 0.9f) cornerMark(fig, 0, v, u, set, "?"); val i = way.toInt().coerceAtMost(n - 1); val c = mix(o[i], o[(i + 1) % n], (way - i).coerceIn(0f, 1f)); drawCircle(Hue.coral, 8 * u, c); drawCircle(Color.White, 3 * u, c) } } } }

@Composable
private fun FlatBall(stage: Stage, next: () -> Unit) { val f = remember { Flat.make(stage.rng) }; var typed by remember { mutableStateOf("") }; var said by remember { mutableStateOf<Int?>(null) }; var six by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val turn = remember { stage.rng.nextDouble() * 360 }; LaunchedEffect(Unit) { stage.asked() }; val k by rememberRun(said, stage.still, 1300, said != null); val z by rememberRun("six", stage.still, 1100, six)
    val say = when { six -> "No gap, and so 'no ball': it stays flat for ever."; said == null -> "Laid 'flat' round one point, how much stays 'bare'?"; said == f.gap -> "Yes, '${f.gap}°'. Sew that gap shut, and the leather must bend: a 'ball'."; else -> "'${f.gap}°' stay bare. Sew it shut, and the leather bends: a 'ball'." }
    Deck(say, Ground.YARD, lines = 2, pad = { if (said == null) Typing(typed, "°", { typed = it }) { said = it; val ok = it == f.gap; if (ok) sounds.good() else sounds.thud(); stage.answered(f, "$it", ok, look = Look.PLAIN, stage = 3, turned = 0.0) } else if (!six) { Sum("360° − ${f.cs.joinToString(" − ") { "$it°" }} = ${f.gap}°"); Go("What if all had six sides?") { six = true } } else { Sum("3 × 120° = 360°"); Go("Go on", onClick = next) } }) {
        if (said == null) Told("At every corner of a ball meet ${f.said}, each with equal corners.")
        else { val set = rememberGeo(); Canvas(Modifier.fillMaxSize().semantics { contentDescription = if (six) "Three six-sided patches round a point, with no gap" else "Three patches laid flat round a point, with ${f.gap} degrees bare" }) { val u = density; val m = min(size.width, size.height); val c = Offset(size.width / 2, size.height / 2); val r = m * 0.44f; medallion(c, r, u); val v = View(c, P.O, r * 0.56f)
            clipPath(Path().apply { addOval(square(c, r)) }) { val now = if (six) listOf(6, 6, 6) else f.set; val g = if (six) z else k; ring(now, 1.0, turn).forEachIndexed { i, t -> val a = part(g, 0.2f * i, 0.2f * i + 0.35f); val dark = now[i] == 5; val p = pathOf(t.map { v.at(it) }); if (a > 0) { drawPath(p, if (dark) Color(0xFF2B2B33) else Color(0xFFF9F6EE), alpha = a); clipPath(p) { drawPath(p, (if (dark) Color.White else Color(0xFF8C7F6A)).copy(alpha = 0.55f * a), style = Stroke(13 * u, pathEffect = dashes(u, 5f, 4f))); drawPath(p, (if (dark) Color(0xFF2B2B33) else Color(0xFFF9F6EE)).copy(alpha = a), style = Stroke(9 * u)) }; drawPath(p, Color(0xFF3A3226).copy(alpha = a), style = Stroke(2.2f * u, join = StrokeJoin.Round)) } }
                if (!six) empty(c, turn + f.cs.sum(), f.gap.toDouble(), r * 0.92f, u, alpha = part(k, 0.7f, 1f)) }
            var a = turn; for (x in if (six) listOf(120, 120, 120) else f.cs) { stamp(set, "$x°", c + ray(a + x / 2.0) * (r * 0.5f), u, size = 16f, alpha = if (six) z else k); a += x }; if (!six) stamp(set, "${f.gap}°", c + ray(a + f.gap / 2.0) * (r * 1.02f), u, Hue.coral, size = 17f, alpha = part(k, 0.7f, 1f)); post(c, u) } } } }
