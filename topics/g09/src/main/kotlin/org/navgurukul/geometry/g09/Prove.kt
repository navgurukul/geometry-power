package org.navgurukul.geometry.g09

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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.rememberGeo
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.min

// Proof of learning: no sticks, no strip, no hints. Distances between people, then four sticks; or, for someone at home here, words only.

@Composable internal fun ProveIt(stage: Stage) { val late = remember { stage.novice < 0.4 || List(5) { stage.rng.nextInt(3) }.last() == 0 }; if (late) WordsOnly(stage) else LostPhone(stage) }

private val PEOPLE = listOf(Triple("Asif", "Bela", "Rani"), Triple("Meena", "Tashi", "Omar"), Triple("Farid", "Lata", "Joya"), Triple("Neel", "Sara", "Imran"))
private fun DrawScope.streets(u: Float) = clipRect { val c = Color(0x99FFFFFF); for ((a, b) in listOf(Offset(-0.1f, 0.22f) to Offset(1.1f, 0.10f), Offset(0.16f, -0.1f) to Offset(0.30f, 1.1f), Offset(0.78f, -0.1f) to Offset(0.70f, 1.1f), Offset(-0.1f, 0.84f) to Offset(1.1f, 0.90f))) drawLine(c, Offset(a.x * size.width, a.y * size.height), Offset(b.x * size.width, b.y * size.height), 11 * u); drawCircle(Color(0x5586B9C9), 46 * u, Offset(size.width * 0.93f, size.height * 0.93f)); drawCircle(Color(0x4470A060), 34 * u, Offset(size.width * 0.05f, size.height * 0.05f)) }
private fun DrawScope.person(p: Offset, c: Color, u: Float) { drawPath(shape { moveTo(p.x, p.y); cubicTo(p.x - 4 * u, p.y - 12 * u, p.x - 14 * u, p.y - 16 * u, p.x - 14 * u, p.y - 28 * u); arcTo(Rect(p.x - 14 * u, p.y - 42 * u, p.x + 14 * u, p.y - 14 * u), 180f, 180f, false); cubicTo(p.x + 14 * u, p.y - 16 * u, p.x + 4 * u, p.y - 12 * u, p.x, p.y); close() }, c); drawCircle(Color.White, 5.4f * u, Offset(p.x, p.y - 28 * u)) }

private enum class Find { BOTH, SEEN, FAR, TOLD, WHERE, FOUR }
@Composable internal fun LostPhone(stage: Stage) { val rng = stage.rng; val q = remember { Make.lost(rng) }; val (one, two, lost) = remember { PEOPLE.random(rng) }; val second = remember { q.d - q.r - rng.nextInt(4, 9) * 10 }; val first = remember { Close(listOf(q.d, q.r, second)) }; val four = remember { Make.four(rng) }; var step by remember { mutableStateOf(Find.BOTH) }; var said by remember { mutableStateOf("") }; var typed by remember { mutableStateOf(listOf("", "")) }; var at by remember { mutableIntStateOf(0) }; var way by remember { mutableStateOf(115.0) }; var spots by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current; val g by rememberRun(step, stage.still, 1500, step == Find.SEEN || step == Find.TOLD); LaunchedEffect(step) { stage.asked() }
    if (step == Find.FOUR) { FourSticks(stage, four, Keep.people.copy(example = "${q.d} m and ${q.r} m: from ${q.d - q.r} m to ${q.d + q.r} m")); return }
    val near = q.d - q.r; val far = q.d + q.r; val home = abs(shortWay(way, 0.0)) < 7; val right = said == first.answer
    fun both(x: String) { said = x; stage.answered(first, x, guess = 0.5, stage = 3); if (x == first.answer) sounds.good() else sounds.thud(); step = Find.SEEN }
    val say = when (step) { Find.BOTH -> "$lost says: ${q.r} m to $one, $second m to $two. Can 'both' be right?"; Find.SEEN -> (if (right) "Right, they can't. " else "They can't both be right. ") + "${q.r} and $second make only ${q.r + second}, 'less' than ${q.d}."
        Find.FAR -> "$lost is ${q.r} m away from $one. How 'near' $two could that be, and how 'far'?"; Find.TOLD -> (if (said == q.answer) "Yes: between" else "Between") + " them, $near m from $two. On the other side, $far m."; else -> if (home) "Right 'between' them. People can stand in one line, a triangle can't." else "$lost is exactly $near m from $two. 'Drag' $lost to where that is." }
    Place(say, Hue.wall, high = pad(1), pad = { when (step) { Find.BOTH -> Bar { Tab("Yes, both can") { both("yes") }; Tab("No, they can't") { both("no") } }; Find.SEEN -> { Sum("${q.r} + $second < ${q.d}"); Go("Go on") { step = Find.FAR } }
        Find.FAR -> Numbers(typed, at, { at = it }, { v -> typed = typed.toMutableList().also { it[at] = v } }, listOf("Nearest", "Farthest"), zero = true) { ns -> said = ns.sorted().joinToString(" "); if (said == q.answer) sounds.good() else sounds.thud(); stage.answered(q, said, stage = 3); step = Find.TOLD }
        Find.TOLD -> { Bar { Sum("${q.d} − ${q.r} = $near"); Sum("${q.d} + ${q.r} = $far") }; Go("Go on") { step = Find.WHERE } }; else -> if (home) Go("One more") { step = Find.FOUR } else Tab("Put $lost there", enabled = spots > 0) { way = 0.0 } } }) { StreetMap(q, second, one, two, lost, step, g, way) { way = it; spots++; if (abs(shortWay(it, 0.0)) < 7) { way = 0.0; sounds.good() } } } }

@Composable private fun BoxWithConstraintsScope.StreetMap(q: Lost, second: Int, one: String, two: String, lost: String, step: Find, g: Float, way: Double, turn: (Double) -> Unit) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val left = if (step == Find.BOTH || step == Find.FAR) 40 * d else 30 * d + 0f; val wide = q.d + q.r + 0.0; val k = min((w - left - 52 * d) / wide.toFloat(), (h / 2 - 26 * d) / q.r).coerceAtMost((w - 100 * d) / q.d); val y = h * 0.55f; val a = Offset((w - (q.d - q.r) * k) / 2 + 0f, y).let { Offset(maxOf(q.r * k + 24 * d, (w - q.d * k + q.r * k * 0.4f) / 2), y) }; val b = a + Offset(q.d * k, 0f); val r = q.r * k; val p = a + ray(way) * r
    Canvas(Modifier.fillMaxSize().testTag("map").semantics { contentDescription = "A map. $one and $two stand ${q.d} metres apart." }.finger(onDown = { step == Find.WHERE && (it - p).getDistance() < 70 * d || step == Find.WHERE && abs((it - a).getDistance() - r) < 30 * d }, onMove = { o, _ -> turn(atan2(-(o.y - a.y), o.x - a.x) * 180 / PI) }, onUp = { o, tapped -> if (tapped) turn(atan2(-(o.y - a.y), o.x - a.x) * 180 / PI) })) { val u = density; streets(u); drawLine(Hue.ink.copy(alpha = 0.55f), a, b, 2.4f * u, StrokeCap.Round, dots(6 * u, 6 * u)); bracket(a, b, Offset(0f, 42 * u), u, Hue.ink.copy(alpha = 0.6f))
        if (step == Find.SEEN) { drawCircle(Hue.tomato.copy(alpha = 0.18f), r * g, a); drawCircle(Hue.tomatoDeep, r * g, a, style = Stroke(2.4f * u)); drawCircle(Hue.teal.copy(alpha = 0.18f), second * k * g, b); drawCircle(Hue.tealDeep, second * k * g, b, style = Stroke(2.4f * u)); if (g >= 1f) bracket(a + Offset(r, 0f), b - Offset(second * k, 0f), Offset(0f, -14 * u), u, Hue.tomatoDeep).also { stamp(set, "${q.d - q.r - second} m missing", (a + Offset(r, 0f) + b - Offset(second * k, 0f)) / 2f + Offset(0f, -36 * u), u, Color.White, Hue.tomatoDeep, 14f) } }
        if (step == Find.TOLD || step == Find.WHERE) { drawCircle(Hue.tomatoDeep, r, a, style = Stroke(2.4f * u, pathEffect = dots(6 * u, 6 * u))) }; if (step == Find.TOLD) for ((n, s) in listOf(0.0, 180.0).withIndex()) if (g > 0.45f * n) { val e = a + ray(s) * r; person(e, Hue.brassDeep, u) }
        stamp(set, "${q.d} m", (a + b) / 2f + Offset(0f, 42 * u), u)
        for ((o, c, n) in listOf(Triple(a, Hue.tomatoDeep, one), Triple(b, Hue.tealDeep, two))) { person(o, c, u); stamp(set, n, o + Offset(0f, 16 * u + if (step == Find.TOLD) 0f else 0f), u, size = 15f) }
        if (step == Find.WHERE) { drawLine(Hue.brassDeep, a, p, 2 * u); person(p, Hue.brassDeep, u); stamp(set, lost, p + Offset(0f, -54 * u), u, size = 15f) } }
    if (step == Find.WHERE) QuietSpot("$lost, on a circle round $one", p) { turn(0.0) } }

/** Three sticks and one longer one close into a four-sided shape. How long can the fourth be? */
@Composable private fun FourSticks(stage: Stage, q: Four, keep: Keepsake) { var typed by remember { mutableStateOf("") }; var said by remember { mutableStateOf<Int?>(null) }; val n = said; val g by rememberRun(n, stage.still, 1600, n != null); val sounds = LocalSounds.current; val set = rememberGeo(); val all = q.a + q.b + q.c; LaunchedEffect(Unit) { stage.asked() }
    val say = if (n == null) "Sticks of ${q.a}, ${q.b}, ${q.c} and a longer one close. Find its greatest 'whole' length." else if (n == q.most) "Yes. The other three make $all, and one less leaves an 'inside'." else if (n == all) "At $all all four lie 'flat'. One less, and there is an inside." else if (n > all) "The other three reach only '$all'. So the longest can be ${q.most}." else "$n closes, but all three others help: they reach $all. So it can be '${q.most}'."
    Place(say, Hue.wall, high = pad(1), pad = { if (n == null) Numbers(listOf(typed), 0, {}, { typed = it }) { ns -> said = ns[0]; if (ns[0] == q.most) sounds.good() else sounds.thud(); stage.answered(q, "${ns[0]}", stage = 3) } else { Sum("${q.a} + ${q.b} + ${q.c} > ${q.most}"); Go("Done") { stage.done(keep) } } }) {
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = "Four sticks: ${q.a}, ${q.b}, ${q.c} and one more." }) { val u = density; val k = min((size.width - 60 * u) / all, 26 * u); val v = listOf(q.a, q.b, q.c); val woods = Woods.three; if (n == null) { val lies = scattered(Rect(0f, 0f, size.width, size.height), v.map { it * k } + (all * k * 0.8f), u, kotlin.random.Random(all)); for (i in 0..2) { val a = lies[i].a(v[i] * k); val b = lies[i].b(v[i] * k); stick(a, b, woods[i], 14 * u, u); if (v[i] * k < 58 * u) stamp(set, "${v[i]}", b + Offset(24 * u, 0f), u) else stamp(set, "${v[i]}", (a + b) / 2f, u) }; val l = lies[3]; drawLine(Hue.tomatoDeep, l.a(all * k * 0.8f), l.b(all * k * 0.8f), 3 * u, StrokeCap.Round, dots(8 * u, 8 * u)); stamp(set, "?", l.mid, u, Color.White, Hue.tomatoDeep) }
            else { val l = all - part(g, 0.3f, 0.9f).toDouble(); val ps = q.shape(if (all - l < 1e-3) all - 1e-3 else l); val high = ps.maxOf { it.y }; val o = Offset(size.width / 2 - (l * k / 2).toFloat(), size.height / 2 + (high * k / 2).toFloat()); fun at(p: P) = o + Offset((p.x * k).toFloat(), -(p.y * k).toFloat())
                val e = ps.map(::at); drawPath(pathOf(e), Hue.brass.copy(alpha = 0.3f)); stick(e[0], e[3], Woods.cream, 17 * u, u); for (i in 0..2) { stick(e[i], e[i + 1], woods[i], 12 * u, u); stamp(set, "${v[i]}", (e[i] + e[i + 1]) / 2f + upper(e[i], e[i + 1]) * (24 * u), u) }; for (p in e) pin(p, u); if (g >= 1f) stamp(set, "${q.most}", (e[0] + e[3]) / 2f + Offset(0f, 26 * u), u) } } } }

/** A week later: no picture at all. */
@Composable private fun WordsOnly(stage: Stage) { val rng = stage.rng; val q = remember { Make.widest(rng, false, true, true) }; val cut = remember { spare(q.v[0], q.v[1], q.v[2]).let { s -> if (s < q.v.min() && rng.nextInt(4) > 0) s else max1(min(s - 1, q.v.min() - 1)) } }; val then = remember { Close(q.v.map { it - cut }) }; var step by remember { mutableIntStateOf(0) }; var said by remember { mutableStateOf<String?>(null) }; val s = said; val g by rememberRun(s, stage.still, 2200, s != null); val sounds = LocalSounds.current; val set = rememberGeo()
    if (step == 0) { AskView(stage, q, quiet = true) { step = 1; stage.asked() }; return }
    fun answer(x: String) { said = x; if (x == then.answer) sounds.good() else sounds.thud(); stage.answered(then, x, guess = 0.5, stage = 3) }
    Place(if (s == null) "Now make 'every' side of ${q.n} $cut shorter. Does it still close?" else told(then, s), Hue.wall, high = pad(1), pad = { if (s == null) Bar { Tab("It closes") { answer("yes") }; Tab("It doesn't") { answer("no") } } else { Sum(check(then.t)); Go("Done") { stage.done(Keep.from(q)) } } }) { Canvas(Modifier.fillMaxSize().semantics { contentDescription = if (s == null) (0..2).joinToString(", ") { "${Widest.side(q.n, it).toList().joinToString(" ")} was ${q.v[it]}" } else "" }) { val u = density; if (s == null) for (i in 0..2) stamp(set, "${Widest.side(q.n, i)} = ${q.v[i]} − $cut", Offset(size.width / 2, size.height / 2 + (i - 1) * 52 * u), u, size = 21f) else if (then.t.min() > 0) laying(set, Seat(then.t.map { it.toDouble() }, Rect(Offset.Zero, size), u, 4.0, 30f), g, u) } } }
private fun max1(x: Int) = if (x < 1) 1 else x
