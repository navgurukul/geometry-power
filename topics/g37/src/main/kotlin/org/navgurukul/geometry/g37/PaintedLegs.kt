package org.navgurukul.geometry.g37

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.rememberTilt
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.abs
import kotlin.math.max

// Which legs are paint? A shelf of claims, all with fine legs. Some legs are real, and some are painted on the wall behind.

@Composable internal fun PaintedLegs(stage: Stage) { val deep = stage.depth; var round by remember { mutableIntStateOf(0) }; val rounds = 2
    val models = when (deep) { 1 -> listOf(listOf(Model.KITE), listOf(Model.TENT)); 2 -> listOf(listOf(Model.LEAN), listOf(Model.BOW, Model.POSTS)); else -> listOf(listOf(Model.EVEN), listOf(Model.WINGS, Model.LEAN)) }
    var clean by remember { mutableStateOf<Certain?>(null) }
    key(round) { val q = remember { shelf(stage, models[round], deep) }; Shelf(stage, q, round) { ok -> if (ok || clean == null) clean = q; if (round < rounds - 1) round++ else { val c = clean!!; stage.done(Keepsake("From a picture, read only what is shared or on one line. Equal looks prove nothing.", "given ${c.cast.list(c.given)}: certain ${c.cast.list(c.right)}", "Painted legs do not hold: ${c.cast.said[c.facts.first { it !in c.right }]} only looked right.")) } } } }
/** Four or five claims: something given, something shared, and at least one that only looks right. Deeper, one follows by steps. */
private fun shelf(stage: Stage, ms: List<Model>, deep: Int): Certain { val rng = stage.rng; while (true) { val q = Make.certain(rng, stage.pose(), ms) ?: continue; val m = q.cast.model; val steps = q.right.count { it !in q.given && it != m.seen }; if (m.seen in q.facts && when (deep) { 1 -> q.given.size == 1 && steps == 0; 2 -> q.right.size in 2..4; else -> q.given.size == 2 && steps >= 1 && q.right.size <= 4 }) return if (deep == 1) Certain(q.cast, q.given, q.facts.filter { it in q.right } + q.facts.filter { it !in q.right }.take(2), 0.1) else q } }

@Composable private fun Shelf(stage: Stage, q: Certain, round: Int, end: (Boolean) -> Unit) { val cast = q.cast; val m = cast.model; val d = px(); val names = rememberNames(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val facts = remember { q.facts.let { if (stage.depth == 1) it.shuffled(stage.rng) else it } }
    var step by remember { mutableStateOf("doubt") }; var doubt by remember { mutableStateOf(emptySet<Int>()) }; var none by remember { mutableStateOf(false) }; LaunchedEffect(Unit) { stage.asked() }; var push by remember { mutableFloatStateOf(0f) }; var most by remember { mutableFloatStateOf(0f) }; val tilt = rememberTilt(); val lean = rememberRun(stage.still); var home by remember { mutableStateOf<Double?>(null) }
    val slide by remember { derivedStateOf { if (step == "doubt") 0f else { val t = tilt.value; val h = home; (push + (if (t != null && h != null && !stage.moving) (t.roll - h).toFloat().coerceIn(-14f, 14f) else 0f)).coerceIn(-22f, 22f) } } }
    LaunchedEffect(slide, step) { if (step == "tilt") { most = max(most, abs(slide)); if (most >= 9f) { step = "seen"; sounds.good(); lean.go(1100) } } }
    val fake = facts.filter { it !in q.right }; val bend = remember { fake.map { m.bend(maskOf(q.given), it)!! }.maxBy { b -> fake.count { b.off[it] > Model.CLEAR } } }; val to = remember { cast.at(bend.ps) }; val shown = fake.filter { bend.off[it] > Model.CLEAR }
    val right = doubt == fake.toSet(); val given = cast.both(q.given)
    val say = when (step) { "doubt" -> if (stage.depth == 1) "One thing was measured: '$given'. Tap the planks whose legs are only 'paint'." else if (stage.depth == 2) "Only ${cast.told(q.given)}. Tap the planks whose legs must be 'paint'." else "${cast.told(q.given)}, and some planks 'follow' from that. Tap those that do not."
        "tilt" -> if (tilt.value == null) "Now push the shelf sideways, and look at the legs." else "Tilt the phone, or push the shelf sideways, and look at the legs."
        else -> { val missed = fake.filter { it !in doubt }; val over = doubt.filter { it !in fake }; when { right -> "You saw every one. The picture can lean, and '${cast.said[shown.first()]}' is no longer true."; over.isNotEmpty() -> "'${cast.said[over.first()]}' stands: ${standing(q, over.first())}."; else -> "'${cast.said[missed.first()]}' only looked right. Nothing given holds it up." } } }
    Place(say, Air.PAINT, high = 74, pad = { when (step) { "doubt" -> Reach { Soft("All real", Air.PAINT, none, says = "All the legs are real") { none = !none; doubt = emptySet() }; Go("Look from the side", enabled = none || doubt.isNotEmpty()) { val said = facts.filter { it !in doubt }; stage.answered(q, q.say(said), doubt == fake.toSet(), guess = 1.0 / (1 shl facts.size), look = q.look, stage = 2); home = tilt.value?.roll; step = "tilt" } }
        "tilt" -> Go("Push the shelf") { push = 16f }; else -> Go(if (round == 0) "Next wall" else "Go on", enabled = !lean.busy) { end(right) } } }) { val size = constraints.box()
        val rows = (facts.size + 1) / 2; val cell = (if (size.height > 440 * d) 88 else 78) * d; val wall = Rect(Offset(12 * d, 2 * d), Size(size.width - 24 * d, size.height - rows * cell - 12 * d)); val w = (size.width - 54 * d) / 2
        val boxes = remember(size) { facts.indices.map { i -> val alone = i == facts.lastIndex && facts.size % 2 == 1; Rect(Offset(if (alone) (size.width - w) / 2 else 20 * d + (i % 2) * (w + 14 * d), wall.bottom + 14 * d + (i / 2) * cell), Size(w, 38 * d)) } }
        val plot = remember(size) { Plot.fit(Span.of(cast.even + to), Size(wall.width - 40 * d, wall.height), 30 * d).let { Plot(it.rect.translate(wall.topLeft + Offset(20 * d, 0f)), it.bounds) } }
        val now = if (step != "seen") cast.even else if (lean.v == 1f) to else cast.even.zip(to) { a, b -> a + (b - a) * lean.v.toDouble() }; val fig = remember(now) { Drawn2(cast, now) }
        fun mark(f: Int) { if (step == "doubt") { none = false; doubt = if (f in doubt) doubt - f else doubt + f; buzz(); sounds.pop() } }
        Studio(size, wall, size.height, Air.PAINT, Color(0xFFFFF9E8) to Color(0xFFFFEBC0), Color(0xFFF6D691), lamps = false)
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A shelf of ${facts.size} planks: " + facts.joinToString(", ") { cast.facts[it].spoken() }; shows(Seen(step, q) { o -> boxes[facts.indexOf(o as Int)].center }) }
            .fingerFor(step, onDown = { true }, onMove = { _, by -> if (step != "doubt") push = (push + by.x / d * 0.6f).coerceIn(-22f, 22f) }, onUp = { o, tapped -> if (tapped) facts.indices.firstOrNull { boxes[it].let { b -> Rect(b.left, b.top - 4 * d, b.right, b.bottom + 34 * d) }.contains(o) }?.let { mark(facts[it]) } })) { val s = slide * d
            plot.ink.clear(); figureOn(plot, names, fig, q.given, bad = if (step == "seen" && lean.v == 1f) shown.take(1).flatMap { cast.facts[it].parts() } else emptyList(), hidden = lean.busy, paper = Color(0xFFFFF3D6), fill = Color(0x59E88F2A))
            for (r in 0 until rows) { val y = boxes[r * 2].bottom + 34 * d; drawRect(Color(0x33000000), Offset(12 * d + s, y + 8 * d), Size(size.width - 24 * d, 4 * d)); drawRect(Color(0xFF8A4B1C), Offset(10 * d + s, y), Size(size.width - 20 * d, 8 * d)); drawRect(Color(0xFFB66A2E), Offset(10 * d + s, y), Size(size.width - 20 * d, 3 * d)) }
            for ((i, f) in facts.withIndex()) { val b = boxes[i]; for (x in listOf(b.left + 26 * d, b.right - 26 * d)) if (f in q.right) post(Offset(x + s, b.bottom + 34 * d), Offset(x + s, b.bottom - 2 * d), 11f) else paintedPost(Offset(x, b.bottom + 34 * d), Offset(x, b.bottom - 2 * d), if (step == "doubt") 0f else (abs(slide) / 9f).coerceIn(0f, 1f).let { if (step == "seen") 1f else it * 0.8f }, 11f)
                plank(names.set, b.translate(Offset(s, 0f)), cast.said[f], lit = f in doubt, size = 17f); if (f in doubt) brush(Offset(b.center.x + s, b.bottom + 16 * d)); if (step == "seen") verdict(Offset(if (s > 0) b.left + 4 * d + s else b.right - 4 * d + s, b.top + 2 * d), f in q.right) } }
        if (step == "doubt") for ((i, f) in facts.withIndex()) QuietSpot("Plank ${cast.said[f]}" + if (f in doubt) ", painted legs" else "", boxes[i].center) { mark(f) } } }
/** Why something stands, in a few words. */
internal fun standing(q: Certain, f: Int): String { val c = q.cast; val m = c.model; return if (f in q.given) "it was given" else if (f == m.seen) (if (c.facts[f].let { it is org.navgurukul.geometry.core.geo.SameLength }) "it is one side, in both triangles" else "two straight lines cross there, or it is one corner").let { if (m.rows.size == 2 && m.id != "wings") "two straight lines cross there" else if (m.id == "wings") "it is one corner, in both triangles" else it } else m.prove(maskOf(q.given), f)!!.let { p -> if (p.size == 1) p[0].br.plain else "the triangles match (${p.first { it.br.twins }.br.code})" } }
/** A dab of a brush: "I say this is paint". */
private fun DrawScope.brush(c: Offset) { val d = 1.dp.toPx(); drawLine(Color(0xFFC4272F), c - Offset(20 * d, 3 * d), c + Offset(16 * d, 4 * d), 11 * d, StrokeCap.Round); drawLine(Color(0xFFE8646A), c - Offset(16 * d, 4 * d), c + Offset(8 * d, 0f), 3 * d, StrokeCap.Round); drawLine(Color(0xFF5D3A12), c + Offset(18 * d, 3 * d), c + Offset(38 * d, -11 * d), 5 * d, StrokeCap.Round) }
/** Stands or not: a tick in a disc, or a drip. Told apart by shape, not only by colour. */
internal fun DrawScope.verdict(c: Offset, ok: Boolean) { val d = 1.dp.toPx(); drawCircle(Color.White, 11 * d, c); drawCircle(if (ok) Hue.good else Hue.bad, 9.5f * d, c); val w = 2.6f * d; if (ok) { drawLine(Color.White, c + Offset(-4.5f * d, 0.5f * d), c + Offset(-1f * d, 4 * d), w, StrokeCap.Round); drawLine(Color.White, c + Offset(-1f * d, 4 * d), c + Offset(5 * d, -4 * d), w, StrokeCap.Round) } else { drawLine(Color.White, c + Offset(-3.6f * d, -3.6f * d), c + Offset(3.6f * d, 3.6f * d), w, StrokeCap.Round); drawLine(Color.White, c + Offset(3.6f * d, -3.6f * d), c + Offset(-3.6f * d, 3.6f * d), w, StrokeCap.Round) } }
