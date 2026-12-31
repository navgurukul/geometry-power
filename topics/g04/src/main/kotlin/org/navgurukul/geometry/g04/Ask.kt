package org.navgurukul.geometry.g04

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.SketchPad
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.wakes
import kotlin.math.sin

/** What has been typed, large, on a slip of its own. */
@Composable internal fun Slip(value: String, light: Boolean = true) = Box(Modifier.widthIn(min = 92.dp).heightIn(min = 50.dp).background(Color(0xFFFFFDF6), RoundedCornerShape(14.dp)).border(2.dp, if (light) Hue.gold else Color(0xFF9A6A10), RoundedCornerShape(14.dp)).semantics { contentDescription = if (value.isEmpty()) "Nothing written yet" else "You wrote $value degrees" }, Alignment.Center) { T(if (value.isEmpty()) "  °" else "$value°", display(25.sp, if (value.isEmpty()) Hue.soft else Hue.ink)) }

/** Says that the sizes in a picture are not the true ones. */
@Composable internal fun BoxScope.NotToSize(light: Boolean) = Box(Modifier.align(Alignment.TopStart).padding(start = 12.dp, top = 6.dp).background(if (light) Color(0x33FFFFFF) else Color(0x14000000), RoundedCornerShape(9.dp)).padding(horizontal = 9.dp, vertical = 4.dp)) { T("Not to size", sans(14.sp, if (light) Hue.cream else Hue.ink, FontWeight.SemiBold)) }

/** One question about one meeting of lines: a number, "It can't be told", or the same, bigger, smaller. Then the answer is laid on the figure as a cloth, and the figure is drawn true. */
@Composable
internal fun AskView(stage: Stage, q: Quest, look: Boolean = true, onEnd: (right: Boolean) -> Unit) { if (q.form == Form.CHAIN) return ChainView(stage, q, onEnd)
    val g = q.skin.ground; val turn = remember(q) { stage.turnFor(q.drawn, q.asked[0]) }; var typed by remember(q) { mutableStateOf("") }; var said by remember(q) { mutableStateOf<String?>(null) }; val sounds = LocalSounds.current; val set = rememberGeo()
    val morph = remember(q) { Animatable(0f) }; val lay = remember(q) { Animatable(0f) }; val swing = remember(q) { Animatable(0f) }; val awake = rememberAwake(); val t = rememberFrames(!stage.still && said == null, awake); val two = remember(q) { if (q.known || q.form == Form.APART) null else q.meet.other(q.given, q.asked[0]) }
    LaunchedEffect(q) { stage.asked() }
    LaunchedEffect(said) { val s = said ?: return@LaunchedEffect; val right = s == q.answer; if (stage.still) { morph.snapTo(1f); lay.snapTo(1f); if (!q.known) swing.snapTo(1f) } else { if (!q.toSize || q.form == Form.SAME) morph.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) else morph.snapTo(1f); if (q.known) lay.animateTo(1f, tween(650, easing = FastOutSlowInEasing)) else repeat(2) { swing.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)); swing.animateTo(0f, tween(1100, easing = FastOutSlowInEasing)) }; if (!q.known) swing.animateTo(1f, tween(900)) }; if (right) sounds.good() else sounds.thud() }
    fun answer(s: String) { if (said != null) return; said = s; stage.answered(q, s, guess = when { q.form == Form.SAME -> 1 / 3.0; s == OPEN -> 0.25; else -> 0.0 }, look = if (look && q.figure) lookOf(q.drawn, turn, q.asked, { q.arms[it.mod(q.arms.size)] }) else null, stage = q.stage) }
    val now = if (said == null) q.words(stage.depth) else verdict(q, said!!, two)
    Shore(now.say, g.sky, Modifier.wakes(awake), g.light, now.more, lines = 3, ink = g.words, glow = g.glow, foot = 166.dp, pad = {
        if (said != null) { now.sum?.let { Sum(it, g.light) }; Go("Go on", light = g.light) { onEnd(said == q.answer) } }
        else if (q.form == Form.SAME) Bar { for ((w, id) in listOf("Smaller" to "smaller", "The same" to "same", "Bigger" to "bigger")) Card(w, Modifier.widthIn(min = 92.dp), size = 18f) { answer(id) } }
        else { Bar { Slip(typed, g.light); if (q.mayBeOpen) Card("It can't be told", size = 15f) { answer(OPEN) }; Go("Done", (typed.toIntOrNull() ?: 0) in 1..360, g.light, 96.dp) { answer("${typed.toInt()}") } }; Digits(typed) { typed = it.trimStart('0') } } }) { w, h ->
        val dens = LocalDensity.current; val d = dens.density; val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val u = fitU(W, H, 146f, d); val c = Offset(W / 2, H / 2)
        if (q.form == Form.TIMES && !q.figure && said == null) SketchPad({}, Modifier.fillMaxSize(), tidy = false, color = g.mark, says = "Paper to draw on, if you like", under = { word(set, "No picture this time. Draw one here if you like.", Offset(size.width / 2, 18.dp.toPx()), 14f, g.words.copy(alpha = 0.75f), false) })
        else Canvas(Modifier.fillMaxSize().testTag("figure").semantics { shows(q); contentDescription = q.spoken() }) { val pulse = if (said == null) sin(t.value * 2.4f) else 0f
            if (q.form == Form.APART) { val x = mix(q.drawn.sizes[1].toDouble(), if (q.drawn.sizes[1] > 90) 50.0 else 130.0, swing.value); val b = bends(Offset(c.x, c.y) - ray(turn + 90) * (46 * u), 138 * u, u, turn, mix(q.drawn.sizes[0].toDouble(), q.meet.sizes[0].toDouble(), morph.value), x); bends(b, q.skin); bendTag(set, g, b.one, b.turn, b.p, deg(q.meet.sizes[0]), false, u, q.skin.side); bendTag(set, g, b.two, b.turn + 180 - b.x, b.x, "?", true, u, q.skin.side); return@Canvas }
            val arms = q.arms.map { if (q.skin == Skin.ROTI) 1.0 else if (q.form == Form.SAME) mix(it, 1.0, morph.value) else it }; val l = if (two != null && swing.value > 0) Lines.of(c, 134 * u, u, q.meet, turn, arms, two, swing.value, q.skin.side) else Lines.of(c, 134 * u, u, q.drawn, turn, arms, q.meet, morph.value, q.skin.side); val to = q.asked.last() + 1
            under(l, q.skin); val s = said?.toIntOrNull()
            if (said != null && q.known && s != null) cloth(c, 88 * u, u, l.dir(q.asked[0]), l.open(q.asked[0], to), s.toDouble(), g.ask.copy(alpha = 0.55f), lay.value) else wanted(l, q.asked[0], to, g, pulse)
            lines(l, q.skin); if (said != null) grounds(l, q.meet, q.grounds, 104f, g.mark, lay.value)
            for (i in q.given) told(l, i, g, set, if (q.form == Form.SAME && said == null) "" else deg(q.meet.sizes[i]))
            if (q.form == Form.TIMES) { val big = q.asked[0]; number(l, big, set, if (said == null) "?" else deg(q.number), 23f, g.ink, g.patch); if (said != null) told(l, 1 - big, g, set, deg(q.meet.sizes[1 - big])) }
            else { val room = if (said == null || !q.known) "?" else deg(q.number); val pair = q.asked.size > 1; number(l, if (pair) q.asked.maxBy { l.open(it) } else q.asked[0], set, room, 23f, g.ink, g.patch, least = if (pair) 84f else 54f) } } // two corners share one arc, and the number sits on it, clear of the line between them
        if (!q.toSize && (said == null || !q.known)) NotToSize(g.light) } }

/** What the answer did, in the words of the scene, and then the reason. */
internal fun verdict(q: Quest, said: String, two: Meet? = null): Told { val right = said == q.answer; val m = q.meet; val a = q.skin.line
    if (q.form == Form.SAME) return Told("Longer arms do not open a corner. These two always match.", sum = "${deg(m.sizes[0])} = ${deg(m.sizes[2])}")
    if (q.form == Form.TIMES) { val one = deg(m.sizes[0]); val parts = q.times + 1; val v = said.toInt(); val wide = q.asked[0] == 1; val share = "${q.times} parts and 1 part make $parts equal parts of 180°."; val lo = if (wide) 180 - v else v
        return Told(if (right) share else if (v == m.sizes[1 - q.asked[0]]) "${deg(v)} is the ${if (wide) "smaller" else "wider"} one." else if (v >= 180) "One side of a line holds only 180°, and these two share it." else "Beside ${deg(v)} lies ${deg(180 - v)}, and ${deg(180 - lo)} is not ${times(q.times)} ${deg(lo)}.", if (right) null else share, if (q.asked[0] == 1) "180° ÷ $parts = $one,  ${q.times} × $one = ${deg(q.number)}" else "180° ÷ $parts = $one") }
    if (!q.known) { if (q.form == Form.APART) return Told((if (right) "Yes: the" else "The") + " second $a can swing, and nothing told would change.", "They sit at two points, and share nothing.")
        val p = m.sizes[q.asked[0]]; val o = two?.sizes?.get(q.asked[0]); return Told(if (right) "Yes: more than one size fits what is told." else "More than one size fits what is told.", sum = if (o == null) null else "${deg(p)} or ${deg(o)} or …") }
    val why = if (q.asked.size > 1) Told("Each of them matches the corner straight across.", sum = q.asked.map { m.across(it) ?: it }.joinToString(" + ") { deg(m.sizes[it]) } + " = ${deg(q.number)}") else because(m, m.shortest(q.given, q.asked[0])!!.last(), a)
    return if (right) Told(why.say, if (q.toSize) null else "Now it is drawn true.", why.sum) else Told(if (said == OPEN) "It can be told." else meant(said.toInt(), q.number), why.say, why.sum) }
internal fun Quest.spoken(): String = "${meet.pairs.size} straight ${skin.lines} and ${meet.n - 2 * meet.pairs.size} that stop at the point. " + (if (toSize) "" else "Not to size. ") + "Corners, going round: " + (if (form == Form.APART) "${deg(meet.sizes[0])} at one point, a question mark at another" else meet.sizes.indices.joinToString(", ") { if (it in given && form != Form.SAME) deg(meet.sizes[it]) else if (it in asked) "question mark" else "not told" })

/** Several steps to one corner, each with a reason. Any true route counts, and so does any true reason. */
@Composable
private fun ChainView(stage: Stage, q: Quest, onEnd: (Boolean) -> Unit) { val g = q.skin.ground; val goal = q.asked[0]; val m = q.meet; val turn = remember(q) { stage.turnFor(q.drawn, goal) }; val set = rememberGeo(); val sounds = LocalSounds.current
    val wrote = remember(q) { mutableStateMapOf<Int, Pair<Int, Why?>>() }; var on by remember(q) { mutableStateOf(goal) }; var typed by remember(q) { mutableStateOf("") }; var asking by remember(q) { mutableStateOf(false) }; var said by remember(q) { mutableStateOf<Pair<Int, Why>?>(null) }; val morph = remember(q) { Animatable(0f) }; var shown by remember(q) { mutableStateOf(0) }
    val awake = rememberAwake(); val t = rememberFrames(!stage.still && said == null, awake)
    LaunchedEffect(q) { stage.asked() }
    LaunchedEffect(said) { if (said == null) return@LaunchedEffect; if (stage.still) morph.snapTo(1f) else morph.animateTo(1f, tween(if (q.toSize) 1 else 900)); for (i in 1..q.chain.size) { if (!stage.still) delay(650); shown = i; sounds.pop() } }
    val known = remember(q) { m.solve(q.given).map { it.at }.toSet() + q.given - goal }
    fun put(why: Why?) { val v = typed.toInt(); typed = ""; asking = false; if (on != goal) { wrote[on] = v to why; on = goal; sounds.note(420.0, 160, 0.2f); return }
        val y = why ?: return; val s = if (wrote.values.any { it.second == Why.LOOKS }) "$v ${Why.LOOKS.id}" else q.said(v, y, known); said = v to y; stage.answered(q, s, guess = 0.0, look = lookOf(q.drawn, turn, listOf(goal), { q.arms[it] }), stage = 4) }
    val s = said; val looked = s?.second == Why.LOOKS || wrote.values.any { it.second == Why.LOOKS }; val ok = s != null && s.first == q.number && !looked
    /** A corner on the way that was written down wrong: the place where a wrong answer began. */
    val slip = (q.chain.map { it.at } + wrote.keys).firstOrNull { i -> wrote[i]?.let { it.first != m.sizes[i] } == true }; val should = slip?.let { "The ${deg(wrote[it]!!.first)} you wrote should be ${deg(m.sizes[it])}." }
    val say = if (s == null) (if (asking) Told("${deg(typed.toInt())} for this corner. What makes it sure?") else q.words(stage.depth)) else { val last = because(m, q.chain[(shown - 1).coerceAtLeast(0)], q.skin.line); if (ok) Told(last.say, should, last.sum) else Told(if (looked) "A picture can be drawn wrong, so a look settles nothing." else should ?: meant(s.first, q.number), last.say, last.sum) }
    Shore(say.say, g.sky, Modifier.wakes(awake), g.light, say.more, lines = 3, ink = g.words, glow = g.glow, foot = 166.dp, pad = {
        if (s != null) say.sum?.let { Sum(it, g.light) }
        if (s != null) Go("Go on", shown >= q.chain.size, g.light) { onEnd(ok) }
        else if (asking) Bar { for (y in listOf(Why.STRAIGHT, Why.ACROSS, Why.LOOKS, Why.ROUND)) Card(y.tile, size = 16f) { put(y) } }
        else { Bar { Slip(typed, g.light); Go(if (on == goal) "Now say why" else "Write it in", (typed.toIntOrNull() ?: 0) in 1..359, g.light, 96.dp) { if (on == goal || q.everyStep) asking = true else put(null) } }; Digits(typed) { typed = it.trimStart('0') } } }) { w, h ->
        val dens = LocalDensity.current; val d = dens.density; val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val u = fitU(W, H, 146f, d); val c = Offset(W / 2, H / 2); val arms = if (q.skin == Skin.ROTI) List(m.n) { 1.0 } else q.arms; fun now() = Lines.of(c, 134 * u, u, q.drawn, turn, arms, m, morph.value, q.skin.side)
        fun pick(i: Int) { if (said == null && !asking && i !in q.given) { on = i; typed = ""; sounds.note(360.0, 120, 0.15f) } }
        Canvas(Modifier.fillMaxSize().testTag("figure").semantics { shows(q); contentDescription = q.spoken() }.finger({ p -> close(p, c, 150 * u) }, onUp = { p, tap -> if (tap) now().at(p)?.let { pick(it) } })) { val l = now(); under(l, q.skin); val pulse = sin(t.value * 2.4f)
            if (said == null) wanted(l, on, on + 1, g, pulse); if (on != goal) arcLine(c, 84 * u, l.dir(goal), l.open(goal), g.ask, 2 * u, true); lines(l, q.skin); for (i in q.given) told(l, i, g, set, deg(m.sizes[i]), 19f)
            val steps = q.chain.take(shown); for ((i, v) in wrote) if (said == null) number(l, i, set, deg(v.first), 19f, g.mark, g.patch) else if (i == slip && steps.none { it.at == i }) number(l, i, set, deg(m.sizes[i]), 19f, g.ink, g.patch)
            for (f in steps) { wedge(c, 84 * u, l.dir(f.at), l.open(f.at), g.mark.copy(alpha = if (f == steps.last()) 0.42f else 0.2f)); if (f == steps.last()) grounds(l, m, f.from.toSet() + f.at, 104f, g.mark); number(l, f.at, set, deg(f.size), 20f, g.ink, g.patch) }
            if (said != null && slip != null) wrong(c + ray(l.mid(slip)) * (134 * u), u, Color(0xFFC2326B))
            if (steps.none { it.at == goal }) number(l, goal, set, "?", 23f, g.ink, g.patch) }
        if (!q.toSize && said == null) NotToSize(g.light)
        if (said == null && !asking) Here { val l = now(); for (i in 0 until m.n) if (i !in q.given) QuietSpot("Corner ${i + 1}" + (if (i == goal) ", the one asked" else "") + (wrote[i]?.let { ", you wrote ${it.first}" } ?: "") + if (i == on) ", chosen" else "", l.seat(set.box("90°", 19f, d), i), if (l.open(i) < 40) 34.dp else 48.dp) { pick(i) } } } }
