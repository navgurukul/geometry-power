package org.navgurukul.geometry.g15

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.learn.Drag
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Awake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.MathKeys
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.axes
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.dot
import org.navgurukul.geometry.kit.geo.grid
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.shape
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.wakes

// One question at a time, each family with a way of answering of its own. After the answer the picture shows what it would mean.

@Composable internal fun AskView(stage: Stage, quest: Quest, onDone: () -> Unit) { remember(quest) { stage.asked() }
    when (quest) { is FindTwin -> AskTwin(stage, quest, onDone); is HangMirror -> AskHang(stage, quest, onDone); is FlipStick -> AskStick(stage, quest, onDone); is Address -> if (quest.name) AskName(stage, quest, onDone) else AskAddress(stage, quest, onDone); is Bounce -> AskBounce(stage, quest, onDone); is HowMuch -> AskHowMuch(stage, quest, onDone); is TwinTruth -> AskTruth(stage, quest, onDone) } }

internal const val ALONG_PAGE = "That runs along the 'page'. Go 'square' to the leaning mirror."
/** What a place put by hand would mean. */
internal fun tellTwin(s: Said, g: Glass, p: P, put: P): String { val a = abs(g.off(p)); val b = abs(g.off(put)); val crossed = g.off(p) * g.off(put) < 0; val deg = lean(g, p, put).roundToInt()
    return when { s.right -> "'Square' to the mirror, and as far behind as in front."; s.bug == Bug.PAGE -> ALONG_PAGE; s.bug == Bug.GLASS -> "The twin is not 'on' the mirror. Go just as far again 'behind' it."; !crossed -> "The twin lies on the 'other' side, as far behind."; abs(g.along(put) - g.along(p)) > abs(a - b) -> "Your thread meets the mirror at $deg°. It should be 'square'."; else -> "${num(a)} in front, but yours is ${num(b)} behind. It must be just 'as far'." } }

@Composable private fun AskTwin(stage: Stage, asked: FindTwin, onDone: () -> Unit) { val t = Hue.page; val q = remember(asked) { if (asked.tiles) asked else asked.posed(stage.pose(), stage.rng) }; val toy = remember { Toy.of(stage.world, stage.rng) }; val lie = remember { Pose(q.p, stage.rng.nextDouble(360.0)) }; val sounds = LocalSounds.current; val names = rememberNames(); val awake = rememberAwake(); val breath = rememberBreath(stage.still, awake)
    var put by remember { mutableStateOf<P?>(null) }; var said by remember { mutableStateOf<Said?>(null) }; var held by remember { mutableStateOf(false) }; val show = rememberEase(0.0, stage.still); fun to(p: P) { put = if (q.tiles) whole(p).let { P(it.x.coerceIn(-5.0, 5.0), it.y.coerceIn(-5.0, 5.0)) } else p }
    val word = if (stage.depth >= 3) "'reflection'" else "'twin'"
    Place(t, said?.let { tellTwin(it, q.g, q.p, put!!) } ?: "Where is the ${toy.word}'s $word in this mirror?", if (said == null && put == null) "Tap the place." else "", pad = { if (said == null) { Nudges(t, "Mark") { d -> to((put ?: q.g.foot(q.p)) + if (q.tiles) d else d * 0.5) }; Go(t, "Here", put != null && !held) { val s = read(put!!, q.truth, q.others + (Bug.PAGE to q.pages.minBy { it far put!! }), if (q.tiles) 0.3 else stage.slack(Sense.LENGTH, abs(q.g.off(q.p))).coerceIn(0.4, 0.9)); if (!q.tiles) stage.estimated(Sense.LENGTH, abs(q.g.off(put!!)), abs(q.g.off(q.p)))
            val fixed = if (s.bug == Bug.PAGE) q.bugAnswers.getValue(Bug.PAGE) else s.text; stage.answered(q, fixed, s.right, look = Look.of(listOf(q.p, q.truth), closed = false), stage = 2, turned = abs(q.g.lean - 90)); said = s; if (s.right) sounds.good() else sounds.thud(); awake.stir(); show.go(1.0, 900) } } else Go(t, "Next", !show.busy) { onDone() } }) { s ->
        val d = LocalDensity.current.density; val plot = remember(s) { if (q.tiles) Plot.fit(Span(P(-5.6, -5.6), P(5.6, 5.6)), s, 4 * d) else Plot.fit(listOf(q.p, q.truth) + q.pages, s, 58 * d) }
        Scene("A mirror and a ${toy.word} on one side of it", Seen(if (said == null) "TWIN" else "TOLD", plot::at, q, put), Modifier.strokes(said == null, onDown = { o -> if (said == null) { held = true; to(plot.back(o)); true } else false }, onMove = { o, _ -> to(plot.back(o)) }, onUp = { _, _ -> held = false }).wakes(awake)) { plot.ink.clear(); if (q.tiles) grid(plot, 1.0, Color(0xFFB493C0)); mirror(plot, q.g, if (q.g.off(q.p) > 0) -1 else 1, dark = false); val k = if (q.tiles) 34 * d else 54 * d; val g = Things.of(toy); val tags = ArrayList<Tag>()
            if (said == null) { if (put == null) halo(plot.at(q.p), 34 * d, t.glow, breath.value * 0.6f); put(g, plot, lie, k); put?.let { ghostRing(plot.at(it), 19 * d, t.key); dot(plot, it, t.key, 6.dp); halo(plot.at(it), 14 * d, t.key, if (held) 1f else 0f) } }
            else { put(g, plot, lie.twin(q.g), k, Hue.twinDeep, show.f); if (show.v < 1) folded(plot, q.g, show.v) { put(g, plot, lie, k) }; put(g, plot, lie, k); thread(plot, q.g, q.p, q.truth, t, square = true, color = Hue.goodDeep); val x = q.g.foot(q.p); val l = num(abs(q.g.off(q.p))); tags += onSide(l, q.p, x, color = Hue.goodDeep, size = 18f); tags += onSide(l, x, q.truth, color = Hue.goodDeep, size = 18f); if (!said!!.right) { thread(plot, q.g, q.p, put!!, t, color = Hue.missDeep); dot(plot, put!!, Hue.missDeep, 7.dp); tags += near("yours", put!!, 0.0, Hue.missDeep, 16f) } }
            names(plot, names, tags, Color(0xFFEEE4EF)) } } }

@Composable private fun AskHang(stage: Stage, asked: HangMirror, onDone: () -> Unit) { val t = Hue.page; val q = remember(asked) { if (asked.tiles) asked else asked.posed(stage.pose(), stage.rng) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val names = rememberNames(); val awake = rememberAwake(); val breath = rememberBreath(stage.still, awake)
    val home = remember { val m = mid(q.p, q.q); m }; var a by remember { mutableStateOf(if (q.tiles) P(-3.0, -5.5) else home + P(-3.0, -4.6)) }; var b by remember { mutableStateOf(if (q.tiles) P(3.0, -5.5) else home + P(3.0, -4.6)) }; var moved by remember { mutableIntStateOf(0) }; var pick by remember { mutableIntStateOf(0) }; var held by remember { mutableStateOf(false) }; var right by remember { mutableStateOf<Boolean?>(null) }
    fun move(i: Int, to: P) { val p = if (q.tiles) whole(to, 0.5).let { P(it.x.coerceIn(-5.5, 5.5), it.y.coerceIn(-5.5, 5.5)) } else to; if (p far (if (i == 1) b else a) < 1.4 || p == if (i == 1) a else b) return; if (i == 1) a = p else b = p; moved = moved or i; if (q.tiles) buzz() }
    val mine = Glass(a, b - a); fun like(g: Glass): Boolean { val turn = abs(((mine.lean - g.lean) + 90).mod(180.0) - 90); return if (q.tiles) mine.same(g, 0.05) else turn <= stage.slack(Sense.ANGLE, 45.0).coerceIn(4.0, 10.0) && abs(mine.off(mid(q.p, q.q))) <= stage.slack(Sense.LENGTH, 3.0).coerceIn(0.35, 0.8) }
    fun tell(): String { val m = mid(q.p, q.q); return if (right == true) "Through the place 'halfway', and 'square' to the line between them." else if (like(q.page)) "Halfway, yes. But it must be 'square' to the line between them." else if (abs(mine.off(m)) > 0.4) "The mirror must pass 'halfway' between the two dots." else "It passes halfway, but not 'square' to the line between them." }
    Place(t, if (right != null) tell() else if (stage.depth >= 3) "One dot is the other's 'reflection'. Hang the 'mirror line'." else "These two are 'twins'. Hang the mirror between them.", if (right == null && moved == 0) "Pull its two rings." else "", pad = { if (right == null) { Nudges(t, "Ring", pick > 0) { d -> move(pick, (if (pick == 1) a else b) + d * 0.5) }; Go(t, "It hangs", moved == 3 && !held) { val ok = like(q.truth); if (!q.tiles) stage.estimated(Sense.ANGLE, mine.lean, q.truth.lean.let { if (abs(it - mine.lean) > 90) it + 180 * sign(mine.lean - it) else it }); val name = Glass(neat(mine.at), neat(mine.run)).name(); val given = if (ok) q.answer else if (like(q.page) && q.page.name() != q.answer) q.page.name() else if (name == q.answer) "about $name" else name; stage.answered(q, given, ok, look = Look.of(listOf(q.p, q.q), closed = false), stage = 2, turned = abs(q.truth.lean - 90)); right = ok; if (ok) sounds.good() else sounds.thud() } } else Go(t, "Next") { onDone() } }) { s ->
        val d = LocalDensity.current.density; val plot = remember(s) { if (q.tiles) Plot.fit(Span(P(-5.5, -5.5), P(5.5, 5.5)), s, 21 * d) else Plot.fit(listOf(q.p, q.q, home + P(-3.4, -4.8), home + P(3.4, 4.8)), s, 32 * d) }
        Scene("Two dots, twins of each other, and a mirror to hang", Seen(if (right == null) "HANG" else "TOLD", plot::at, q, a to b), Modifier.strokes(right == null, onDown = { o -> val i = if ((plot.at(a) - o).getDistance() < (plot.at(b) - o).getDistance()) 1 else 2; if (right != null) false else { val near = (plot.at(if (i == 1) a else b) - o).getDistance() < 40 * d; if (near) pick = i else if (pick > 0) move(pick, plot.back(o)); held = near; near } }, onMove = { o, _ -> move(pick, plot.back(o)) }, onUp = { _, _ -> held = false }).wakes(awake)) { plot.ink.clear(); if (q.tiles) grid(plot, 1.0, Color(0xFFB493C0)); val tags = ArrayList<Tag>()
            if (right != null) { side(plot, q.p, q.q, t.ink, 2.dp, dash = true); val m = mid(q.p, q.q); mirror(plot, q.truth, if (q.truth.off(q.p) > 0) -1 else 1, dark = false); corner(plot, q.p, m, m + q.truth.run, Hue.goodDeep, fill = false, size = 14.dp); if (right == false) { val w = mine.twin(q.p); drawLine(Hue.missDeep.copy(alpha = 0.7f), plot.at(mine.on(-30.0)), plot.at(mine.on(30.0)), 2 * d, pathEffect = DASH.on(d)); if (w far q.q > 0.4) { thread(plot, mine, q.p, w, t, color = Hue.missDeep); dot(plot, w, Hue.missDeep, 6.dp, open = true) } } }
            else { mirror(plot, a, b, mine.n * (if ((q.q - q.p) dot mine.n > 0) 1.0 else -1.0), dark = false); for ((i, p) in listOf(1 to a, 2 to b)) { val c = plot.at(p); if (moved and i == 0 || pick == i) halo(c, 19 * d, t.key, if (pick == i) 0.6f else breath.value); drawCircle(Color.White, 11 * d, c); drawCircle(t.key, 11 * d, c, style = Stroke(3.5f * d)); plot.ink.dot(c, 13 * d) } }
            dot(plot, q.p, Hue.warmDeep, 9.dp); dot(plot, q.q, Hue.twinDeep, 9.dp, open = true); if (right == false) tags += near("yours", mine.on(mine.along(mid(q.p, q.q)) + 2.4), mine.n.dir, Hue.missDeep, 16f); names(plot, names, tags, Color(0xFFEEE4EF)) }
        if (right == null) Box(Modifier.fillMaxSize()) { QuietSpot("First ring, at ${place(a)}", plot.at(a), 40.dp) { pick = 1 }; QuietSpot("Second ring, at ${place(b)}", plot.at(b), 40.dp) { pick = 2 } } } }

@Composable private fun AskStick(stage: Stage, asked: FlipStick, onDone: () -> Unit) { val t = Hue.page; val n = asked.ps.size; val tiles = n > 2 || asked.across; val q = remember(asked) { if (tiles) asked else asked.posed(stage.pose(), stage.rng) }; val abc = "ABCD"; val sounds = LocalSounds.current; val names = rememberNames(); val awake = rememberAwake(); val breath = rememberBreath(stage.still, awake); val put = remember { mutableStateListOf<P>() }; var hold by remember { mutableIntStateOf(-1) }; var said by remember { mutableStateOf<Said?>(null) }; val show = rememberEase(0.0, stage.still)
    fun snap(p: P) = if (tiles) whole(p).let { P(it.x.coerceIn(-6.0, 6.0), it.y.coerceIn(-6.0, 6.0)) } else p
    fun tell(s: Said): String = when { s.right -> if (q.across) "'Both' ends cross over. Only the place 'on' the mirror stays." else "Flipped 'over': 'square' through the mirror, and just as far."; s.bug == Bug.SLID -> "You 'slid' it over. In a flip, what is 'near' the mirror stays near."; s.bug == Bug.ONE -> "Every ${if (n == 2) "end" else "corner"}'s twin is on the 'other' side: 'both' sides cross."; s.bug == Bug.PAGE -> ALONG_PAGE; else -> { val i = q.truth.indices.maxBy { put[it] far q.truth[it] }; "${abc[i]} is ${num(abs(q.g.off(q.ps[i])))} in front, so ${abc[i]}′ is as far 'behind', square through." } }
    Place(t, said?.let { tell(it) } ?: (if (put.size < n) "Mark the ${if (stage.depth >= 3) "'reflection'" else "'twin'"} of ${if (n == 2) "end" else "corner"} ${abc[put.size]}." else "Is this the ${if (stage.depth >= 3) "'reflection'" else "'twin'"}?"), if (said == null && put.size == n) "Drag any mark to move it." else "", pad = { if (said == null) { Nudges(t, "Mark", put.isNotEmpty()) { d -> put[put.lastIndex] = snap(put.last() + if (tiles) d else d * 0.5) }; Line { if (put.isNotEmpty()) Card(t, "Take one back", size = 16) { put.removeAt(put.lastIndex) }; Go(t, "Here", put.size == n && hold < 0) { val s = q.read(put, if (tiles) 0.3 else stage.slack(Sense.LENGTH, 3.0).coerceIn(0.45, 0.9)); stage.answered(q, s.text, s.right, look = Look.of(q.ps, closed = n > 2), stage = 2, turned = abs(q.g.lean - 90)); said = s; if (s.right) sounds.good() else sounds.thud(); awake.stir(); show.go(1.0, 1000) } } } else Go(t, "Next", !show.busy) { onDone() } }) { s ->
        val d = LocalDensity.current.density; val plot = remember(s) { if (tiles) Plot.fit(Span(P(-6.0, -6.0), P(6.0, 6.0)), s, 8 * d) else Plot.fit(q.ps + q.truth + q.slid, s, 40 * d) }
        fun poly(ps: List<P>, scope: DrawScope, c: Color, fill: Color?, dash: Boolean = false) = with(scope) { if (ps.size > 2) shape(plot, ps, c, fill, 3.dp, dash) else if (ps.size == 2) side(plot, ps[0], ps[1], c, 6.dp, dash) }
        Scene("A mirror and a ${if (n == 2) "stick" else "shape with $n corners"}", Seen(if (said == null) "STICK" else "TOLD", plot::at, q, put.toList()), Modifier.strokes(said == null, onDown = { o -> if (said != null) false else { val reach = if (put.size == n) 34 * d else min(24 * d, (0.55 * plot.scale).toFloat()); val near = put.indices.filter { (plot.at(put[it]) - o).getDistance() < reach }.minByOrNull { (plot.at(put[it]) - o).getDistance() }; if (near != null) hold = near else if (put.size < n) { put += snap(plot.back(o)); hold = put.lastIndex } else hold = put.indices.minBy { (plot.at(put[it]) - o).getDistance() }; true } }, onMove = { o, _ -> if (hold in put.indices) put[hold] = snap(plot.back(o)) }, onUp = { _, _ -> hold = -1 }).wakes(awake)) { plot.ink.clear(); if (tiles) grid(plot, 1.0, Color(0xFFB493C0)); mirror(plot, q.g, if (q.g.off(q.ps[0]) > 0) -1 else 1, dark = false); val tags = ArrayList<Tag>()
            if (said != null) { if (show.v < 1) folded(plot, q.g, show.v) { poly(q.ps, this, Hue.warmDeep, Color(0x33C24A00)) } else { poly(q.truth, this, Hue.twinDeep, Color(0x3300718F)); for (i in 0 until n) thread(plot, q.g, q.ps[i], q.truth[i], t, square = i == 0, color = Hue.goodDeep.copy(alpha = 0.6f)); for (i in 0 until n) tags += name("${abc[i]}′", q.truth[i], Hue.twinDeep, 18f, "t$i") } }
            poly(q.ps, this, Hue.warmDeep, Color(0x33C24A00)); for (i in 0 until n) { dot(plot, q.ps[i], Hue.warmDeep, 5.dp); tags += name("${abc[i]}", q.ps[i], Hue.warmDeep, 19f, "p$i") }
            if (said?.right != true) { val c = if (said == null) t.key else Hue.missDeep; poly(put.toList(), this, c.copy(alpha = 0.7f), null, dash = true); for (i in put.indices) { dot(plot, put[i], c, 6.dp); if (hold == i) halo(plot.at(put[i]), 17 * d, c, 1f); if (said == null) tags += name("${abc[i]}′", put[i], c, 18f, "m$i") } }
            if (said == null && put.size < n) halo(plot.at(q.ps[put.size]), 17 * d, t.glow, breath.value); names(plot, names, tags, Color(0xFFEEE4EF)) } } }

/** Addresses on wheels; the paper comes out only after the answer. */
@Composable private fun AskAddress(stage: Stage, q: Address, onDone: () -> Unit) { val t = Hue.post; val sounds = LocalSounds.current; val awake = rememberAwake(); var x by remember { mutableIntStateOf(0) }; var y by remember { mutableIntStateOf(0) }; var turned by remember { mutableStateOf(false) }; var said by remember { mutableStateOf<Said?>(null) }
    fun tell(s: Said) = when { s.right -> "${place(q.p)} → ${q.answer}: the mirror is 'halfway'."; s.bug == Bug.NUMBER -> if (q.way == Address.Way.UP) "You go sideways through this mirror: the 'first' number changes." else "You go up or down through this one: the 'second' number changes."; s.bug == Bug.HOME -> "That is its twin in ${q.way.glass(0).name()}. Count from ${q.g.name()} instead."; s.bug == Bug.PAGE -> ALONG_PAGE; else -> "Its twin is ${q.answer}: 'square' through the mirror, and as far behind." }
    Place(t, said?.let { tell(it) } ?: "A dot at ${place(q.p)} looks into the mirror ${q.g.name()}. Where is its ${if (stage.depth >= 3) "'image'" else "'twin'"}?", "", low = 176, pad = { if (said == null) { Line(14) { Wheel(t, "First number", x, -13..13) { x = it; turned = true }; Wheel(t, "Second number", y, -13..13) { y = it; turned = true } }; Go(t, "There", turned) { val s = q.read(P(x, y), 0.1); stage.answered(q, s.text, s.right, stage = 3); said = s; if (s.right) sounds.good() else sounds.thud() } } else Go(t, "Next") { onDone() } }) { s ->
        if (said == null) Box(Modifier.fillMaxSize().testTag("scene").semantics { shows(Seen("WHEELS", { Offset.Zero }, q)) }, Alignment.Center) { Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) { Tablet(t, place(q.p), t.real); GlassTablet(t, q.g.name()); Tablet(t, if (turned) place(P(x, y)) else "(  ,  )", t.twin) } }
        else AddressMap(t, s, q, if (said!!.right) null else P(x, y), null, awake) } }
@Composable internal fun Tablet(t: Tone, text: String, ink: Color) = Box(Modifier.background(Color(0xFFFFFCF4), RoundedCornerShape(10.dp)).border(1.dp, Color(0x40553A08), RoundedCornerShape(10.dp)).padding(horizontal = 26.dp, vertical = 10.dp), Alignment.Center) { Geo(text, style = display(28.sp, ink)) }
/** The mirror as a strip with its name on it. */
@Composable internal fun GlassTablet(t: Tone, text: String) = Box(Modifier.fillMaxWidth(0.72f).background(Brush.verticalGradient(listOf(Color(0xFFDDEBEF), Color(0xFFFFFFFF), Color(0xFFB9D0D8))), RoundedCornerShape(4.dp)).border(1.dp, Hue.glassDeep, RoundedCornerShape(4.dp)).padding(vertical = 5.dp), Alignment.Center) { Geo(text, style = display(23.sp, t.ink)) }
@Composable private fun BoxScope.AddressMap(t: Tone, s: Size, q: Address, mine: P?, glass: Glass?, awake: Awake) { val d = LocalDensity.current.density; val geo = rememberGeo(); val names = rememberNames(); val far = max(5.0, (listOf(q.p, q.truth) + listOfNotNull(mine)).maxOf { max(abs(it.x), abs(it.y)) }) + 1; val plot = remember(s, far) { Plot.fit(Span(P(-far, -far), P(far, far)), s, 4 * d) }
    Scene("Squared paper with the mirror ${q.g.name()}", Seen("TOLD", plot::at, q, mine), Modifier.wakes(awake)) { plot.ink.clear(); drawRect(Color(0xFFFFFCF4)); grid(plot, 1.0, Color(0xFFB9975C)); axes(plot, geo, if (far > 8) 2.0 else 1.0, t.ink.copy(alpha = 0.5f), sans(11.sp, t.ink.copy(alpha = 0.7f))); mirror(plot, q.g, if (q.g.off(q.p) > 0) -1 else 1, dark = false); thread(plot, q.g, q.p, q.truth, t, square = true, color = Hue.goodDeep); if (glass != null) drawLine(Hue.missDeep, plot.at(glass.on(-40.0)), plot.at(glass.on(40.0)), 2.5f * d, pathEffect = DASH.on(d)); val tags = arrayListOf(name(place(q.p), q.p, Hue.warmDeep, 16f), name(place(q.truth), q.truth, Hue.twinDeep, 16f)); if (mine != null) { side(plot, q.p, mine, Hue.missDeep.copy(alpha = 0.6f), 1.5.dp, dash = true); dot(plot, mine, Hue.missDeep, 6.dp); tags += name("yours", mine, Hue.missDeep, 15f) }; dot(plot, q.p, Hue.warmDeep, 7.dp); dot(plot, q.truth, Hue.twinDeep, 7.dp, open = true); names(plot, names, tags, Color(0xFFFFFCF4)) } }

@Composable private fun AskName(stage: Stage, q: Address, onDone: () -> Unit) { val t = Hue.post; val sounds = LocalSounds.current; val awake = rememberAwake(); var way by remember { mutableStateOf<Address.Way?>(null) }; var k by remember { mutableIntStateOf(0) }; var said by remember { mutableStateOf<String?>(null) }; val live = way?.glass(k)
    fun tell(): String { val g = live!!; return if (said == q.answer) "Halfway is ${place(mid(q.p, q.truth))}, and ${q.answer} goes through it, 'square' to the thread." else "In $said the twin of ${place(q.p)} would be ${place(g.twin(q.p))}." }
    Place(t, if (said != null) tell() else "${place(q.p)} and ${place(q.truth)} are 'twins'. Which mirror hangs between them?", if (said == null && way == null) "Pick its kind, then its number." else if (said != null && said != q.answer) "The place 'halfway' is ${place(mid(q.p, q.truth))}." else "", low = 186, pad = { if (said == null) { Line(6) { for ((w, s) in listOf(Address.Way.UP to "x = …", Address.Way.ACROSS to "y = …", Address.Way.RISING to "y = x …", Address.Way.FALLING to "y = −x …")) Card(t, s, picked = way == w, size = 16) { way = w } }; Line(12) { Wheel(t, "Mirror number", k, -6..6, way != null) { k = it }; Go(t, "This one", live != null) { val s = live!!.name(); stage.answered(q, s, s == q.answer, stage = 3); said = s; if (s == q.answer) sounds.good() else sounds.thud() } } } else Go(t, "Next") { onDone() } }) { s ->
        if (said == null) Box(Modifier.fillMaxSize().testTag("scene").semantics { shows(Seen("NAME", { Offset.Zero }, q)) }, Alignment.Center) { Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) { Tablet(t, place(q.p), t.real); GlassTablet(t, live?.name() ?: "?"); Tablet(t, place(q.truth), t.twin) } } else AddressMap(t, s, q, null, if (said == q.answer) null else live, awake) } }

@Composable private fun AskHowMuch(stage: Stage, q: HowMuch, onDone: () -> Unit) { val t = Hue.tailor; val sounds = LocalSounds.current; val awake = rememberAwake(); var typed by remember { mutableStateOf("") }; var told by remember { mutableStateOf(false) }; val back = rememberEase(0.0, stage.still)
    val who = when (q.ask) { HowMuch.What.GLASS -> Stand(q.a.toDouble(), q.a - 10.0); HowMuch.What.LOW -> Stand(q.a + 10.0, q.a.toDouble()); else -> Stand(160.0, 150.0) }; val v = typed.toDoubleOrNull() ?: 0.0
    val piece = when (q.ask) { HowMuch.What.GLASS -> if (!told) null else (if (v >= who.need) who.high - v else who.low) to (if (v >= who.need) who.high else who.low + v); HowMuch.What.LOW -> if (!told) null else v to max(who.high, v + 10); else -> 75.0 to 75.0 + q.a }
    val walks = q.ask == HowMuch.What.BACK; val far = if (walks) q.b + (q.c - q.b) * back.v else 80.0
    Place(t, if (told) tellHowMuch(q, typed) else when (q.ask) { HowMuch.What.GLASS -> "Someone is ${q.a} cm tall. How long a mirror shows 'all' of them?"; HowMuch.What.LOW -> "How high may the mirror's 'lower edge' hang, to show her shoes?"; HowMuch.What.SEEN -> "This mirror is ${q.a} cm high. How many cm of herself can she see?"; HowMuch.What.BACK -> "From ${q.b} cm away she sees ${2 * q.a} cm of herself. How much from ${q.c} cm?" }, if (told) "" else when (q.ask) { HowMuch.What.LOW -> "Her eyes are ${q.a} cm above the floor."; HowMuch.What.BACK -> "The mirror is ${q.a} cm high."; else -> "" }, pad = { if (!told) { Line { Typed(t, typed, "cm"); Go(t, "That is it", typed.isNotEmpty()) { val ok = q.right(typed); stage.answered(q, num(typed.toDouble()), ok, stage = 2); told = true; if (ok) sounds.good() else sounds.pop(); awake.stir(); back.go(1.0, 1000) } }; MathKeys(typed, { typed = it }, keys = DIGITS, max = 3) } else Go(t, "Next") { onDone() } }) { s -> SideView(s, who, far, piece, if (told) "TOLD" else "NUMBER", awake, 0f, room = if (walks) max(80, q.c).toDouble() else 80.0, steps = walks) } }

@Composable private fun AskTruth(stage: Stage, q: TwinTruth, onDone: () -> Unit) { val t = Hue.page; val sounds = LocalSounds.current; val names = rememberNames(); val awake = rememberAwake(); val breath = rememberBreath(stage.still, awake); val k = q.claim; val rng = stage.rng
    var g by remember { mutableStateOf(Glass(P.O, P.polar(1.0, listOf(62.0, 118.0, 35.0).random(rng)))) }; var a by remember { mutableStateOf(g.n * 3.2 + g.run.unit * 1.8) }; var b by remember { mutableStateOf(g.n * 1.2 - g.run.unit * 1.6) }; var x by remember { mutableDoubleStateOf(-2.4) }; var moved by remember { mutableStateOf(false) }; var hold by remember { mutableIntStateOf(0) }; var said by remember { mutableStateOf<String?>(null) }; var show by remember { mutableIntStateOf(0) }
    val now = Stick(a, b, g, x); val holds = k.holds(now); val bead = k == TwinTruth.Kind.NEARER
    val why = when (k) { TwinTruth.Kind.SAME_WAY -> "only when the stick runs 'along' the mirror."; TwinTruth.Kind.SAME_LONG -> "a flip keeps every length."; TwinTruth.Kind.SQUARE -> "that is what makes it the twin."; TwinTruth.Kind.LEVEL -> "only when the 'mirror' stands upright or lies level."; TwinTruth.Kind.NEARER -> "it is just 'as far' from both."; TwinTruth.Kind.ONE_SIDE -> "but not when the stick 'crosses' the mirror."; TwinTruth.Kind.ON_IT -> "only when A itself lies 'on' it." }
    // Two pictures to show after the answer: one where it holds and one where it does not.
    val shows = remember { val yes = when (k) { TwinTruth.Kind.SAME_WAY -> Stick(P(2, 3), P(2, -2), Glass(P.O, P(0, 1))); TwinTruth.Kind.LEVEL -> Stick(P(3, 2), P(1.5, -2.0), Glass(P.O, P(0, 1))); TwinTruth.Kind.ONE_SIDE -> Stick(P(3, 2), P(1.5, -2.0), Glass(P.O, P(1, 3))); TwinTruth.Kind.ON_IT -> Stick(P(1, 3), P(3.5, -1.0), Glass(P.O, P(1, 3))); else -> null }; val no = when (k) { TwinTruth.Kind.SAME_WAY, TwinTruth.Kind.LEVEL -> Stick(P(3, 2), P(1.5, -2.0), Glass(P.O, P(1, 2))); TwinTruth.Kind.ONE_SIDE -> Stick(P(3, 1), P(-3.0, -1.5), Glass(P.O, P(1, 3))); TwinTruth.Kind.ON_IT -> Stick(P(3, 2), P(1.5, -2.0), Glass(P.O, P(1, 3))); else -> null }; listOfNotNull(yes, no) }
    fun set(s: Stick) { a = s.a; b = s.b; g = s.g }
    fun move(i: Int, p: P) { val e = P(p.x.coerceIn(-5.0, 5.0), p.y.coerceIn(-5.0, 5.0)); moved = true; when (i) { 1 -> if (e far b > 0.8) a = e; 2 -> if (e far a > 0.8) b = e; 3 -> x = g.along(e).coerceIn(-5.0, 5.0) } }
    Place(t, if (said != null) "'${q.answer.replaceFirstChar { it.uppercase() }}': $why" else k.say, if (said != null) (if (shows.isNotEmpty()) (if (holds) "Here it is so." else "Here it is not so.") else "Pull it about: it never fails.".let { if (q.answer == "never") "Pull it about: it never happens." else it }) else if (!moved) (if (bead) "Try it: slide the dot along the mirror." else "Try it: pull the ends, turn the mirror.") else "", pad = { Line { Key(t, "Turn the mirror anticlockwise", Icon.ANTI) { g = Glass(P.O, P.polar(1.0, g.run.dir + 5)); moved = true }; if (said != null && shows.isNotEmpty()) Card(t, "Another case", size = 16) { show = 1 - show; set(shows[show]) }; Key(t, "Turn the mirror clockwise", Icon.CLOCK) { g = Glass(P.O, P.polar(1.0, g.run.dir - 5)); moved = true } }
        if (said == null) Line { for (w in listOf("always", "sometimes", "never")) Card(t, w.replaceFirstChar { it.uppercase() }, on = moved) { said = w; stage.answered(q, w, w == q.answer, guess = 0.33, look = Look.of(listOf(a, b), closed = false), stage = 3); if (w == q.answer) sounds.good() else sounds.thud(); if (shows.isNotEmpty()) { show = if (w == "always") 1 else 0; set(shows[show]) } } } else Go(t, "Next") { onDone() } }) { s ->
        val d = LocalDensity.current.density; val plot = remember(s) { Plot.fit(Span(P(-5.4, -5.4), P(5.4, 5.4)), s, 4 * d) }; val beadAt = g.on(x)
        Scene("A stick AB, a mirror and the stick's twin", Seen(if (said == null) "TRUTH" else "TOLD", plot::at, now, q), Modifier.finger(onDown = { o -> val all = listOf(1 to a, 2 to b) + if (bead) listOf(3 to beadAt) else emptyList(); val w = all.minBy { (plot.at(it.second) - o).getDistance() }; hold = if ((plot.at(w.second) - o).getDistance() < 42 * d) w.first else 0; hold > 0 }, onMove = { o, _ -> move(hold, plot.back(o)) }, onUp = { _, _ -> hold = 0 }).wakes(awake)) { plot.ink.clear(); mirror(plot, g, if (g.off(a) > 0) -1 else 1, dark = false); val tags = arrayListOf(name("A", a, Hue.warmDeep), name("B", b, Hue.warmDeep), name("A′", now.c, Hue.twinDeep), name("B′", now.d, Hue.twinDeep))
            if (k == TwinTruth.Kind.SQUARE || k == TwinTruth.Kind.LEVEL || k == TwinTruth.Kind.ON_IT) thread(plot, g, a, now.c, t, square = said != null)
            if (bead) { side(plot, beadAt, a, Hue.warmDeep, 2.dp); side(plot, beadAt, now.c, Hue.twinDeep, 2.dp, dash = true); dot(plot, beadAt, t.key, 8.dp); if (said != null) { val l = num(beadAt far a); tags += onSide(l, beadAt, a, color = Hue.warmDeep, size = 17f, key = "l"); tags += onSide(l, beadAt, now.c, color = Hue.twinDeep, size = 17f, key = "m") } }
            side(plot, now.c, now.d, Hue.twinDeep, 5.dp, dash = true); for (p in listOf(now.c, now.d)) dot(plot, p, Hue.twinDeep, 5.dp, open = true); side(plot, a, b, Hue.warmDeep, 6.dp); for ((i, p) in listOf(1 to a, 2 to b)) { halo(plot.at(p), 16 * d, Hue.warmDeep, if (hold == i) 1f else if (moved) 0f else breath.value); dot(plot, p, Hue.warmDeep, 8.dp) }
            names(plot, names, tags, Color(0xFFEEE4EF)) } } }
