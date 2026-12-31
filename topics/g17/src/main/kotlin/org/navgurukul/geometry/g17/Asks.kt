package org.navgurukul.geometry.g17

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.MathKeys
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.area
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.dot
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.path
import org.navgurukul.geometry.kit.geo.ray
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.ring
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.geo.ticks
import kotlin.random.Random

// One question at a time, a different scene for each family. The same scenes close the repairs, with a question of the same kind.

/** Why a set of tight parts allows as many triangles as it does. */
internal fun because(t: Tri, s: Set<Part>, names: String): String { val poles = s.filter { it.pole }; val corners = s.filter { !it.pole }; val c = builds(t, s)
    return when { poles.isEmpty() -> if (corners.size >= 2) "Corners alone never fix the size." else "One corner leaves almost everything free."; c == Count.ENDLESS -> "Two tight parts still let it move."
        poles.size == 3 -> "Three sides allow one triangle."; poles.size == 1 -> "Two corners settle the third, and one side settles the size."
        corners.size > 1 -> "Four tight parts are more than enough."
        poles.none { it.i == corners[0].i } -> "${corners[0].say(names)} lies between the two sides."
        c == Count.TWO -> "${corners[0].say(names)} faces the shorter side, and that side can meet the line in two places."; kotlin.math.abs(t[corners[0]] - 90) < 1e-6 -> "${corners[0].say(names)} is square, so there is only one place to meet."; else -> "${corners[0].say(names)} faces the longer side, so there is only one place to meet." } }

/** The ground of the asking screens: a plain workshop floor in the colour of the place. */
@Composable internal fun Floor(t: Tone) = Box(Modifier.fillMaxSize().drawWithCache { val u = 1.dp.toPx(); onDrawBehind { val w = 52 * u; var y = 0f; var k = 0; while (y < size.height) { drawLine(t.ink.copy(alpha = 0.07f), Offset(0f, y), Offset(size.width, y), 1.5f * u); var x = if (k % 2 == 0) 0f else -w * 0.8f; while (x < size.width) { drawLine(t.ink.copy(alpha = 0.07f), Offset(x, y), Offset(x, y + w), 1.5f * u); x += w * 1.6f }; y += w; k++ } } })

/** Facts on slips of paper, for questions without a picture. */
@Composable internal fun BoxScope.Slips(facts: List<String>) = Column(Modifier.align(Alignment.Center).testTag("scene").padding(horizontal = 18.dp), Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally) { facts.forEachIndexed { i, f -> Box(Modifier.rotate(listOf(-2.2f, 1.6f, -1f, 2f)[i % 4]).background(Color(0xFFFFFDF5), RoundedCornerShape(6.dp)).padding(horizontal = 24.dp, vertical = 10.dp)) { Geo(f, style = display(25.sp, Hue.dark, FontWeight.Bold)) } } }

/** A frame with its tight parts and, once [open], every other frame that keeps them. */
@Composable internal fun BoxScope.Frames(size: Size, t: Tri, ps: List<P>, tight: Set<Part>, names: String, open: Boolean, tone: Tone, beat: String, others: List<List<P>>, sizes: (Part) -> String? = { if (it in tight) t.show(it) else null }, over: Set<Part> = emptySet()) { val put = rememberNames(); val pad = with(LocalDensity.current) { 44.dp.toPx() }; val plot = remember(size, ps, open) { Plot.fit(if (open) (listOf(ps) + others).flatten() else ps, size, pad) }
    Floor(tone); Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Triangle $names. Tight: ${listed(tight.sorted().map { "${it.say(names)} ${t.show(it)}" })}." + if (open && others.isNotEmpty()) " Another triangle that keeps them is drawn over it." else ""; shows(Seen(beat, plot::at, t, others)) }) { plot.ink.clear(); area(plot, ps, Color(0x66FFFDF5)); if (open) others.forEach { area(plot, it, Hue.roseDark.copy(alpha = 0.13f)); path(plot, it, Hue.roseDark.copy(alpha = 0.75f), 3.dp, closed = true) }
        frame(plot, ps, tight + over, alpha = 1f); val tags = ArrayList(frameTags(plot, ps, names, tone.ink, sizes, over)); if (open) others.take(1).forEach { o -> val u = Tri.of(o); if (others.size == 1) for (p in Part.entries) if (p.pole && kotlin.math.abs(u[p] - t[p]) > 0.05) tags += onSide(u.show(p), o[(p.i + 1) % 3], o[(p.i + 2) % 3], null, Hue.roseDark, 19f, "o$p") }; names(plot, put, tags, tone.top) } }
/** Other triangles that keep the tight parts, laid on a shared part: one for "two", some for "endless". */
internal fun others(t: Tri, ps: List<P>, s: Set<Part>, rng: Random): List<List<P>> { val key = keyOf(s)
    val k = s.firstOrNull { !it.pole }; fun lay(u: Tri): List<P> = if (key.pole || k == null) layOn(u, ps, key) else layOn(u, ps, k)
    return when (builds(t, s)) { Count.ONE -> emptyList(); Count.TWO -> listOf(lay(twin(t, s))); Count.ENDLESS -> List(3) { extend(s.associateWith { t[it] }, t, rng) }.filterNotNull().map(::lay) } }

@Composable internal fun HowManyAsk(stage: Stage, q: HowMany, t: Tone, end: String = "Done", onDone: (Boolean) -> Unit) { var said by remember(q) { mutableStateOf<String?>(null) }; val sounds = LocalSounds.current; val ps = remember(q) { stage.pose().pose(q.t.ps, stage.rng) }; val rest = remember(q) { others(q.t, ps, q.tight, stage.rng) }; val truth = builds(q.t, q.tight)
    val facts = q.tight.sorted().map { "${it.say(q.names)} = ${q.t.show(it)}${if (it.pole) " ${q.kit.unit}" else ""}" }
    val say = when (said) { null -> if (q.words) "How many different triangles have these ${COUNT[q.tight.size]} parts of a ${q.kit.bare}?" else "How many different triangles keep the solid, tight parts of this ${q.kit.bare}?"
        else -> (if (said == q.answer) listOf("Yes, one.", "Yes, two.", "Yes, endless.") else listOf("Only one fits.", "Two fit.", "Endless ones fit."))[truth.ordinal] + " " + because(q.t, q.tight, q.names) }
    Place(t, say, if (said == null) "Turned over counts as the same." else "", 62, pad = { if (said == null) Line { for (c in Count.entries) Card(c.say) { said = c.say; stage.answered(q, c.say, guess = q.luck, look = if (q.words) null else Look.of(ps), stage = q.deep); if (c.say == q.answer) sounds.good() else sounds.thud() } } else Go(t, end) { onDone(said == q.answer) } }) { size ->
        if (q.words && said == null) { Floor(t); Slips(facts) } else Frames(size, q.t, ps, q.tight, q.names, said != null, t, if (said == null) "ASK" else "SHOWN", rest) } }

@Composable internal fun ThirdAsk(stage: Stage, q: ThirdPart, t: Tone, onDone: (Boolean) -> Unit) { var on by remember { mutableStateOf(emptySet<Part>()) }; var sent by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val ps = remember { stage.pose().pose(q.t.ps, stage.rng) }; val good = remember { q.answer.split(' ').map { Part.valueOf(it) }.toSet() }; val odd = q.loose.firstOrNull { (it in on) != (it in good) } ?: q.loose.firstOrNull { it !in good } ?: q.loose[0]
    val say = if (!sent) (if (q.words) "Two parts of this ${q.kit.bare} are known. Tap every third part that would leave only one triangle." else "Two parts of this ${q.kit.bare} are tight. Tap every third part that would leave only one triangle.") else (if (on == good) "Yes, exactly those. " else if (odd in good) "${odd.say(q.names)} would do it too. " else "Not ${odd.say(q.names)}. ") + (if (on == good) "Each of them, with the two tight ones, allows one triangle." else because(q.t, q.tight + odd, q.names))
    Place(t, say, "", 118, pad = { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { for (p in q.loose) { val name = p.say(q.names); PartChip(p, p in on, name, null, Modifier.weight(1f), !sent, if (sent) "$name ${if (p in good) "would do" else "would not do"}" else if (p in on) "Take back $name" else "Choose $name", sent && p in good) { on = if (p in on) on - p else on + p; sounds.pop() } } }
        fun send() { sent = true; val a = ThirdPart.told(on); stage.answered(q, a, guess = q.luck, look = if (q.words) null else Look.of(ps), stage = q.deep); if (a == q.answer) sounds.good() else sounds.thud() }
        if (!sent) { if (on.isEmpty()) Card("None of these would") { send() } else Go(t, "That is all of them") { send() } } else Go(t, "Done") { onDone(on == good) } }) { size ->
        if (q.words && !sent) { Floor(t); Slips(q.tight.sorted().map { "${it.say(q.names)} = ${q.t.show(it)}${if (it.pole) " ${q.kit.unit}" else ""}" }) } else Frames(size, q.t, ps, q.tight, q.names, sent, t, if (sent) "SHOWN" else "ASK", remember { if (odd in good) emptyList() else others(q.t, ps, q.tight + odd, stage.rng) }, { p -> if (p in q.tight) q.t.show(p) else null }) } }

@Composable internal fun MatchAsk(stage: Stage, q: WhatMatches, t: Tone, end: String = "Done", onDone: (Boolean) -> Unit) { var said by remember(q) { mutableStateOf<String?>(null) }; val sounds = LocalSounds.current; val twin = q.ask.say(q.twin); val own = q.ask.say(q.names)
    if (q.words) { Place(t, if (said == null) "No picture this time. Which ${if (q.ask.pole) "side" else "corner"} of the second one equals $own?" else if (said == q.answer) "Yes. Read both names in the same order." else "It is $twin. $own and $twin stand in the same places of the two names.", "", 62, pad = { if (said != null) Go(t, end) { onDone(said == q.answer) } }) { Names(q, t, said) { said = it; stage.answered(q, it, guess = q.luck, stage = q.deep); if (it == q.answer) sounds.good() else sounds.thud() } }; return }
    val l = remember(q) { Landing(q.tw, q.names, q.twin, stage.pose(), stage.rng) }; val fly = rememberEase(0.0, stage.still, q); val flight = remember(q) { Flight(l, listOf(0, 1, 2)) }; val show = if (q.crowded) Part.entries.toSet() else Part.entries.filter { it.pole == q.ask.pole }.toSet(); val parts = Part.entries.filter { it.pole == q.ask.pole }
    Place(t, if (said == null) "How ${if (q.ask.pole) "long is $twin" else "wide is $twin"}? The two are congruent, so tap the part of ${q.names} that it equals." else if (said == q.answer) "Yes: $twin lands on $own, so it is ${q.answer}." else if (said == q.bugAnswers[Bug.PLACE]) "$twin lands on $own, so it is ${q.answer}. The part you tapped only looks alike on the page." else "$twin lands on $own, so it is ${q.answer}. Read both names in the same order.", "", 112, pad = { Match(q.names, q.twin, 3, t); if (said != null) Go(t, end, !fly.busy) { onDone(said == q.answer) } }) { size ->
        PadScene(size, l, show, emptySet(), fly.v, flight, if (said == null) "ASK" else "SHOWN", q.ask, if (said != null) q.ask else null, null, if (said == null) { p -> said = q.tw.t.show(p); stage.answered(q, said!!, guess = q.luck, look = Look.of(l.plate, others = 1), stage = q.deep, turned = q.tw.turned); if (said == q.answer) sounds.good() else sounds.thud(); fly.go(3.0, 1700) } else null, parts) } }

/** Two cut plates at the same scale. Would one cover the other? Then it is tried. */
@Composable internal fun SameAsk(stage: Stage, q: SameOrNot, t: Tone, end: String = "Done", onDone: (Boolean) -> Unit) { var said by remember(q) { mutableStateOf<String?>(null) }; val sounds = LocalSounds.current; val put = rememberNames(); val pa = remember { Path() }; val pb = remember { Path() }; val lay = rememberEase(0.0, stage.still, q)
    // The first plate stands in a fresh pose; the second keeps its own turn from it.
    val pose = remember(q) { stage.pose().posing(q.a, stage.rng) }; val a = remember(q) { q.a.map(pose) }; val b = remember(q) { Landing.beside(a, q.b.map(pose)) }
    val to = remember(q) { val k = (a[0] far a[1]) / (q.a[0] far q.a[1]); fun big(t: Tri) = Tri(t.a * k, t.b * k, t.c * k)
        when (q.how) { SameOrNot.How.TURNED, SameOrNot.How.FLIPPED -> a; SameOrNot.How.TWOWAY -> layOn(big(q.two), a, keyOf(q.shown)); SameOrNot.How.FIVE -> layOn(big(q.two), a, Part.C) } }; val glide = remember(q) { Glide(b, to) }; val same = q.answer == "same"
    val why = when (q.how) { SameOrNot.How.TURNED -> "Every tight part has its match in the same place."; SameOrNot.How.FLIPPED -> "A triangle turned over is still the same triangle."; SameOrNot.How.TWOWAY -> "The known corner does not lie between the two sides, and two triangles fit."; SameOrNot.How.FIVE -> "Five parts are equal, but the equal sides do not face equal corners." }
    fun send(it: String) { said = it; stage.answered(q, it, guess = q.luck, look = Look.of(a, others = 1), stage = q.deep, turned = minOf(q.turn, 360 - q.turn)); if (it == q.answer) sounds.good() else sounds.thud(); lay.go(1.0, 1300) }
    Place(t, if (said == null) "Would one of these plates cover the other exactly? You may turn it, and turn it over." else (if (same) "It covers. " else "It does not cover. ") + why, "", 62, pad = { if (said == null) Line { Card("It would cover") { send("same") }; Card("They differ") { send("different") } } else Go(t, end, !lay.busy && lay.v > 0) { onDone(said == q.answer) } }) { size -> val u = with(LocalDensity.current) { 40.dp.toPx() }; val plot = remember(size, q) { Plot.fit(a + b + to, size, u) }
        val now = glide.at(lay.v); val onlyTight = q.how != SameOrNot.How.FIVE; val list = if (onlyTight) q.shown else Part.entries.toSet(); Floor(t)
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Two plates. The first: ${list.sorted().joinToString { "${if (it.pole) "side" else "corner"} ${q.one.show(it)}" }}. The second: ${list.sorted().joinToString { "${if (it.pole) "side" else "corner"} ${q.two.show(it)}" }}."; shows(Seen(if (said == null) "ASK" else "SHOWN", plot::at, q)) }) { plot.ink.clear(); val top = lay.v > 0 && !same && q.two.c > q.one.c + 0.01; if (top) steel(plot, now, pb, warm = true); steel(plot, a, pa, if (top) 0.8f else 1f); if (!top) steel(plot, now, pb, if (lay.v > 0) 0.72f else 1f, warm = true); val ink = t.ink
            val tags = ArrayList<Tag>(); if (lay.v < 1 || !same) tags += steelTags(plot, a, q.one, "a", if (lay.v > 0) list.filter { it.pole } else list, ink); if (lay.v == 0.0) tags += steelTags(plot, now, q.two, "b", list, ink, Color(0xFF3F2B08)); if (lay.v >= 1 && same) tags += steelTags(plot, a, q.one, "a", list, ink, Color(0xFF3F2B08)); if (q.how == SameOrNot.How.TWOWAY && lay.v >= 1) Part.entries.filter { it.pole && it !in q.shown }.forEach { p -> tags += onSide(q.two.show(p), now[(p.i + 1) % 3], now[(p.i + 2) % 3], null, Hue.bad, 19f, "t"); tags += onSide(q.one.show(p), a[(p.i + 1) % 3], a[(p.i + 2) % 3], null, ink, 19f, "o") }; if (q.how == SameOrNot.How.FIVE && lay.v >= 1) Part.entries.filter { it.pole }.forEach { p -> if (p.i == 2) tags += onSide(q.two.show(p), now[(p.i + 1) % 3], now[(p.i + 2) % 3], now[p.i], Hue.bad, 19f, "t") }; names(plot, put, tags, t.top) } } }

@Composable internal fun OtherAsk(stage: Stage, q: OtherOne, t: Tone, onDone: (Boolean) -> Unit) { var v by remember { mutableStateOf("") }; var said by remember { mutableStateOf<String?>(null) }; val sounds = LocalSounds.current; val put = rememberNames(); val tri = q.t; val u = remember { twin(tri, setOf(Part.AB, Part.BC, Part.A)) }; val ps = remember { stage.pose().pose(tri.ps, stage.rng) }; val two = remember { layOn(u, ps, Part.AB) }; val show = rememberEase(0.0, stage.still)
    fun send(s: String) { said = s; stage.answered(q, s, guess = q.luck, look = if (q.words) null else Look.of(ps), stage = q.deep); if (s == q.answer) sounds.good() else sounds.thud(); show.go(1.0, 900) }
    val say = if (said == null) (if (q.words) "In triangle ABC, AC is ${q.x} ${q.kit.unit}. Another triangle has these three parts too: how long is its AC?" else "This triangle has AC = ${q.x}. Another one keeps AB, BC and corner A: how long is its AC?") else (if (said == q.answer) "Yes, ${q.answer}. " else "There is another: ${q.answer}. ") + "BC swings from B and meets the line from A twice, at ${minOf(q.x, q.q - q.x)} and at ${maxOf(q.x, q.q - q.x)}."
    val now = LocalDensity.current
    Place(t, say, "", 0, pad = { if (said == null) { Line { Card("No other one") { send("none") }; Box(Modifier.background(Color(0xFFFFFDF8), RoundedCornerShape(12.dp)).padding(horizontal = 18.dp, vertical = 7.dp).semantics { contentDescription = if (v.isEmpty()) "Nothing written yet" else v }) { Geo(v.ifEmpty { "?" }, style = display(24.sp, Hue.dark)) }; Go(t, "Check", v.toIntOrNull() != null) { send("${v.toInt()}") } }; MathKeys(v, { v = it }, keys = listOf("1 2 3 4 5 6", "7 8 9 0 del"), max = 2) } else Go(t, "Done", !show.busy) { onDone(said == q.answer) } }) { size -> val plot = remember(size, said != null) { Plot.fit(ps + (if (said != null) two else emptyList()), size, with(now) { 40.dp.toPx() }) }
        if (q.words && said == null) { Floor(t); Slips(listOf("AB = ${q.q} ${q.kit.unit}", "BC = ${q.p} ${q.kit.unit}", "∠A = 60°")) } else { Floor(t); Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Triangle ABC. AB ${q.q}, BC ${q.p}, corner A 60°, AC ${q.x}."; shows(Seen(if (said == null) "ASK" else "SHOWN", plot::at, q)) }) { plot.ink.clear(); val dir = (ps[2] - ps[0]).unit; area(plot, ps, Color(0x66FFFDF5)); ray(plot, ps[0], ps[0] + dir, t.ink.copy(alpha = 0.55f), 2.5.dp, dash = true); val tags = ArrayList<Tag>()
            if (show.v > 0) { ring(plot, Circle(ps[1], tri.a), t.ink.copy(alpha = 0.45f * show.f), 2.dp, dash = true); val a = (ps[2] - ps[1]).dir; var by = (two[2] - ps[1]).dir - a; while (by > 180) by -= 360; while (by < -180) by += 360; val tip = ps[1] + P.polar(tri.a, a + by * show.v); pole(plot, ps[1], tip, true, 7.dp, Hue.roseDark, clamp = false); if (show.v >= 1) { dot(plot, tip, Hue.roseDark, 7.dp); tags += near(num(u.b), tip, dir.dir - 90, Hue.roseDark, 21f, "o") } }
            frame(plot, ps, setOf(Part.AB, Part.BC, Part.A)); tags += frameTags(plot, ps, "ABC", t.ink, { p -> if (p == Part.B || p == Part.C) null else tri.show(p) }); names(plot, put, tags, t.top) } } } }

/** Clamps are taken from a box, one by one. */
@Composable internal fun FewestAsk(stage: Stage, q: Fewest, t: Tone, end: String = "Done", onDone: (Boolean) -> Unit) { var n by remember(q) { mutableIntStateOf(0) }; var touched by remember(q) { mutableStateOf(false) }; var said by remember(q) { mutableStateOf<String?>(null) }; val sounds = LocalSounds.current; val put = rememberNames(); val s = remember(q) { q.strip?.let { posed(it, stage.rng, 1.05) } }; val loop = remember(q) { q.loop?.let { stage.pose().pose(it, stage.rng) } }; val look = (s?.pts ?: loop)?.let { Look.of(it) }
    val say = if (said == null) (if (s != null) "How few ${if (q.tight.isEmpty()) "" else "more "}clamps until nothing in this roof can move?" else "How few ${if (q.polesTight) "more " else ""}clamps, on poles or corners, until nothing can move?")
        else (if (said == q.answer) "Yes, ${q.answer}. " else "It takes ${q.answer}. ") + if (s != null) "The first triangle needs 3, and each next one 2: ${2 * q.k + 1} in all" + (if (q.tight.isEmpty()) "." else ", and ${q.tight.size} ${if (q.tight.size == 1) "was" else "were"} there.") else if (!q.polesTight) "One for each pole, and ${COUNT[q.n - 3]} more to stop it leaning." else "${if (q.n == 4) "One cross pole makes" else "${COUNT[q.n - 3].replaceFirstChar { it.uppercase() }} cross poles make"} triangles of it, and a corner clamp can do the same work."
    val under = if (said != null) "" else if (s != null) "${COUNT[q.k].replaceFirstChar { it.uppercase() }} ${if (q.k == 1) "triangle" else "triangles"}, and ${if (q.tight.isEmpty()) "nothing is tight." else "${COUNT[q.tight.size]} ${if (q.tight.size == 1) "part is" else "parts are"} tight."}" else "A bare frame of ${COUNT[q.n]} poles${if (q.polesTight) ", all of them tight." else ", and nothing is tight."}"
    Place(t, say, under, 122, pad = { if (said == null) { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) { Card("Put back", on = n > 0) { n--; touched = true; sounds.pop() }; Canvas(Modifier.weight(1f).height(54.dp).background(Color(0x40FFFFFF), RoundedCornerShape(12.dp)).semantics { contentDescription = "$n clamps taken" }) { val w = size.width / 7; for (k in 0 until n) clampOn(Offset(w * (k % 7 + 0.5f), size.height * (if (n > 7) (if (k < 7) 0.27f else 0.73f) else 0.5f)), Offset(1f, 0f), 11.dp.toPx()) }; Card("Take one", on = n < Fewest.TRAY) { n++; touched = true; sounds.pop() } }
            Line { if (!touched) Card("None are needed") { said = "0"; stage.answered(q, "0", guess = q.luck, look = look, stage = q.deep); if (q.answer == "0") sounds.good() else sounds.thud() }; if (touched) Go(t, if (n == 0) "None" else if (n == 1) "This one" else "These $n") { said = "$n"; stage.answered(q, "$n", guess = q.luck, look = look, stage = q.deep); if (said == q.answer) sounds.good() else sounds.thud() } } } else Go(t, end) { onDone(said == q.answer) } }) { size -> val pad = with(LocalDensity.current) { 34.dp.toPx() }; val pts = s?.pts ?: loop!!; val plot = remember(size, q) { Plot.fit(pts, size, pad) }; Floor(t)
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = if (s != null) "A strip of ${q.k} triangles that share poles, ${q.tight.size} parts tight." else "A frame with ${q.n} poles and nothing across it."; shows(Seen(if (said == null) "ASK" else "SHOWN", plot::at, q)) }) { plot.ink.clear(); val m = pts.indices.toList(); val tags = ArrayList<Tag>()
            if (s != null) { s.tris.indices.forEach { area(plot, s.at(it), Color(if (it % 2 == 0) 0x66FFFDF5 else 0x40FFFDF5)) }; for (b in s.bits) { val c = s.tris[b.tri]; val x = pts[c[(b.part.i + 1) % 3]]; val y = pts[c[(b.part.i + 2) % 3]]; if (!b.part.pole && b in q.tight) hinge(plot, x, pts[c[b.part.i]], y, true, 8.dp, r = 20.dp) }; for (b in s.bits) if (b.part.pole) { val c = s.tris[b.tri]; pole(plot, pts[c[(b.part.i + 1) % 3]], pts[c[(b.part.i + 2) % 3]], b in q.tight, 8.dp) } }
            else { area(plot, pts, Color(0x66FFFDF5)); for (i in m) pole(plot, pts[i], pts[(i + 1) % pts.size], q.polesTight, 9.dp); if (said != null) for (j in 2..pts.size - 2) pole(plot, pts[0], pts[j], true, 7.dp, Hue.roseDark) }
            for (i in m) { knob(plot, pts[i], false, 8.dp); tags += name("${Strip.LETTERS[i]}", pts[i], t.ink, 18f, "n$i") }; names(plot, put, tags, t.top) } } }

/** A tick or a cross on the corner of a card. */
@Composable private fun Verdict(yes: Boolean, modifier: Modifier) = Canvas(modifier.size(24.dp).semantics { contentDescription = if (yes) "would do" else "would not do" }) { val u = 1.dp.toPx(); val c = center + Offset(3 * u, -3 * u); drawCircle(if (yes) Hue.good else Hue.bad, 10 * u, c); drawCircle(Color.White, 10 * u, c, style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f * u)); val w = 2.4f * u
    fun line(ax: Float, ay: Float, bx: Float, by: Float) = drawLine(Color.White, c + Offset(ax * u, ay * u), c + Offset(bx * u, by * u), w, androidx.compose.ui.graphics.StrokeCap.Round)
    if (yes) { line(-4.5f, 0.5f, -1.2f, 3.8f); line(-1.2f, 3.8f, 4.6f, -3.6f) } else { line(-3.4f, -3.4f, 3.4f, 3.4f); line(-3.4f, 3.4f, 3.4f, -3.4f) } }

/** Two triangles that share something, what is given, and facts on tags. */
@Composable internal fun FinishAsk(stage: Stage, q: WhatFinishes, t: Tone, onDone: (Boolean) -> Unit) { val p = q.plan; var on by remember { mutableStateOf(emptySet<Int>()) }; var sent by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val put = rememberNames(); val pose = remember { stage.pose().posing(p.first + p.second, stage.rng, closed = false) }; val a = remember { p.first.map(pose) }; val b = remember { p.second.map(pose).let { if (p.how == Plan.How.APART) Landing.beside(a, it) else it } }; val good = remember { q.answer.split(' ').map { it.toInt() - 1 }.toSet() }
    val goal = if (p.goal != null) "${p.say(p.goal, p.one)} = ${p.say(p.goal, p.two)}" else "△${p.one} ≅ △${p.two}"; val given = p.given.joinToString(" and ") { "${p.say(it, p.one)} = ${p.say(it, p.two)}" }; val shares = when (p.how) { Plan.How.KITE, Plan.How.SHED -> "${p.say(Part.CA, p.one)} is a side of both, and "; Plan.How.BOW -> "Two lines cross at ${p.one[0]}, and "; Plan.How.APART -> "" }
    val odd = p.offers.indices.firstOrNull { (it in on) != (it in good) } ?: p.offers.indices.firstOrNull { it !in good }; fun why(i: Int): String { val o = p.offers[i]; val f = o.say(p); if (i in good) { val s = p.known + o.part; val w = if (o.right) "RHS" else if (s.count { it.pole } == 2) "SAS" else nameOf(s); return "With $f you have $w." }; if (!o.matches) return "$f would not do: those two are not in matching places."; return if ((p.known + o.part).none { it.pole }) "$f would not do: no length is known." else if (p.how == Plan.How.SHED) "$f would not do: nothing says that ${p.say(Part.B, p.one)} is square." else "$f would not do: the corner is not between the two sides, so two may fit." }
    val say = if (!sent) "Which of these facts, each on its own, would prove that $goal?" else (if (on == good) "Yes. " else if (odd != null && odd in good) "One more would do. " else "") + (odd?.let(::why) ?: "")
    Place(t, say, if (!sent) "$shares$given." else "", 172, pad = { for (row in p.offers.indices.chunked(2)) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { for (i in row) Box(Modifier.weight(1f)) { Card(p.offers[i].say(p), Modifier.fillMaxWidth(), i in on, !sent) { on = if (i in on) on - i else on + i; sounds.pop() }; if (sent) Verdict(i in good, Modifier.align(Alignment.TopEnd)) } }
        if (!sent) Go(t, "Check these", on.isNotEmpty()) { sent = true; val g = p.offers.indices.filter { it in on }.joinToString(" ") { "${it + 1}" }; stage.answered(q, g, guess = q.luck, look = Look.of(a, others = 1), stage = q.deep); if (g == q.answer) sounds.good() else sounds.thud() } else Go(t, "Done") { onDone(on == good) } }) { size -> val pad = with(LocalDensity.current) { 34.dp.toPx() }; val plot = remember(size) { Plot.fit(a + b, size, pad) }; Floor(t)
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Triangles ${p.one} and ${p.two}. $shares$given."; shows(Seen(if (sent) "SHOWN" else "ASK", plot::at, q)) }) { plot.ink.clear(); area(plot, a, Color(0x4D0A7480)); area(plot, b, Color(0x4DE0708A)); for (ps in listOf(a, b)) { for (i in 0..2) side(plot, ps[(i + 1) % 3], ps[(i + 2) % 3], t.ink, 3.5.dp); var n = 1; for (x in p.given) { val u = ps[(x.i + 1) % 3]; val w = ps[(x.i + 2) % 3]; if (x.pole) ticks(plot, u, w, n, Hue.roseDark) else corner(plot, u, ps[x.i], w, Hue.roseDark, arcs = n); n++ } }
            val tags = ArrayList<Tag>(); val seen = HashSet<Char>(); for ((ps, l) in listOf(a to p.one, b to p.two)) for (i in 0..2) if (seen.add(l[i])) { tags += name("${l[i]}", ps[i], t.ink, 20f, "n${l[i]}"); dot(plot, ps[i], t.ink, 4.dp) }; names(plot, put, tags, t.top) } } }

@Composable internal fun Asking(stage: Stage, q: Q) { val t = when (q) { is WhatMatches -> Hue.pad; is SameOrNot, is WhatFinishes -> Hue.glass; is Fewest -> Hue.field; is OtherOne -> Hue.yard; else -> Hue.fair }; val done: (Boolean) -> Unit = { stage.done() }
    when (q) { is HowMany -> HowManyAsk(stage, q, t, onDone = done); is ThirdPart -> ThirdAsk(stage, q, t, done); is WhatMatches -> MatchAsk(stage, q, t, onDone = done); is SameOrNot -> SameAsk(stage, q, t, onDone = done); is OtherOne -> OtherAsk(stage, q, t, done); is Fewest -> FewestAsk(stage, q, t, onDone = done); is WhatFinishes -> FinishAsk(stage, q, t, done); else -> stage.done() } }
