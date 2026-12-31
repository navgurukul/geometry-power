package org.navgurukul.geometry.g35

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.math.Rat
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.sans
import androidx.compose.ui.graphics.lerp
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.min

// One question at a time. What was answered is then built, one way after the other, so that anyone can see where it stopped short.

/** A question in words alone, at the end of a way in: nothing to lean on but the idea. */
@Composable internal fun WordsOnly(stage: Stage, q: Quest, light: Light, onEnd: (Boolean) -> Unit) = AskView(stage, q, light, onEnd)

/** What the answer means for the thing itself: at most two short sentences. */
internal fun told(q: Quest, given: String, right: Boolean): String { val bug = q.bugAnswers.entries.firstOrNull { it.value == given && !right }?.key
    fun chain(m: Rat, k: Rat, n: Int) = listOf(num(m)).filter { m != 1.r }.plus(List(n) { num(k) }).joinToString(" × ")
    return when (q) {
        is HowMuchClay -> { val sum = "${chain(q.m.r, q.k, 3)} = '${big(q.truth)} ${unitFor(q.thing.unit, q.truth)}'"; val shrinks = q.k < 1.r; when { right -> "Yes, up, long and wide: $sum."; bug == Bug.DOUBLE || bug == Bug.BOXES -> "That is enough for 'one way' only. It ${if (shrinks) "shrinks" else "grows"} three ways: $sum."
            bug == Bug.SQUARE -> "That one looks right from one side, and is as ${if (shrinks) "fat" else "thin"} as before. The third way: $sum."; bug == Bug.COUNT -> "Each way works on 'all' there is so far, so do not add them: $sum."; else -> "One way after the other, up, long and wide: $sum." } }
        is HowMuchCover -> { val sum = "${chain(q.s.r, q.k, 2)} = '${big(q.truth)} ${unitFor(q.thing.unit, q.truth)}'"; val shrinks = q.k < 1.r; when { right -> "Yes, once each way: $sum."; bug == Bug.DOUBLE || bug == Bug.BOXES -> "That ${if (shrinks) "shrinks" else "stretches"} it one way only. A cover ${if (shrinks) "shrinks" else "grows"} 'two' ways: $sum."; bug == Bug.COUNT -> "The second way works on 'all' there is after the first: $sum."; else -> "A cover grows 'two' ways, one after the other: $sum." } }
        is ThreeAtOnce -> { val k = num(q.k); when { right -> "Yes: the line once, the cover twice, the filling 'three' times ×$k."; bug == Bug.EDGE -> "The ${q.set.line.first} is only a 'line': it grows one way, ×$k."; bug == Bug.SQUARE -> "The ${q.set.fill.first} fills it up, so it grows 'three' ways: ×$k ×$k ×$k."; bug == Bug.DOUBLE -> "Only a 'line' grows once. A cover takes ×$k twice, a filling three times."; else -> "A line takes ×$k 'once', a cover twice, a filling three times." } }
        is HowMuchTaller -> { val sum = "${List(if (q.clay) 3 else 2) { num(q.k) }.joinToString(" × ")} = ${big(q.n)}"; if (right) "Yes: $sum, so it is '${asMuch(q.k, q.thing.how)}'." else if (bug == Bug.BACK) "One ${big(q.n)} times as ${q.thing.how} takes far more: ${List(if (q.clay) 3 else 2) { big(q.n) }.joinToString(" × ")} times. Here $sum, so '${num(q.k)} times'." else "Which number goes in ${if (q.clay) "three times" else "twice"}? $sum, so '${num(q.k)} times'." }
        is WillItStand -> when (q.ask) { WillItStand.Ask35.LEGS -> { val all = q.body + q.leg * 4.r; if (right) "Yes: ${big(all)} bags now stand on ${big(q.spread)} tiles, so '${num(q.truth)}' on each." else "The body is ${big(q.body)} bags, the legs 4 × ${big(q.leg)}. That is ${big(all)} on ${big(q.spread)} tiles: '${num(q.truth)}' on each." }
            WillItStand.Ask35.TALLEST -> "${if (right) "Yes" else "Each tile carries as many times more as it is tall"}: ${num(q.p)} × ${num(q.truth)} = ${q.h}, so '${num(q.truth)} times' as tall."
            else -> { val each = if (q.p == 1.r) "'${num(q.truth)}'" else "${num(q.p)} × ${num(q.k)} = '${num(q.truth)}'"; "${if (right) "Yes" else if (bug != null) "The tiles did not keep up" else "Clay grows three ways, tiles two"}: ${big(Grow.fill(q.k))} times the clay on ${big(Grow.cover(q.k))} times the tiles. So $each on each." } }
        is WhichWays -> { val f = listOf(q.up, q.long, q.wide).filter { it > 1 }; val sum = if (f.size == 1) "'${f[0]} times'" else "${f.joinToString(" × ")} = '${q.answer} times'"; if (right) "Yes, only the ways that grew count: $sum." else if (bug == Bug.CUBE) "One way 'stayed' as it was. Count only the ways that grew: $sum." else "Count each way that grew, one after the other: $sum." }
        is BetterBuy -> { val win = if (q.bigWins) "'${q.b} cm' wins" else "'${q.a} cm' wins"; "${if (right) "Yes: the" else "The"} big one is ${num(q.times)} times as much, for ${num(q.dear)} times the money. So $win." } } }

@Composable
internal fun AskView(stage: Stage, q: Quest, light: Light = Light.SLATE, onEnd: (right: Boolean) -> Unit) { val sounds = LocalSounds.current; val dp = LocalDensity.current.density; val three = q as? ThreeAtOnce; val buy = q as? BetterBuy
    val wrote = remember(q) { mutableStateListOf("", "", "") }; var row by remember(q) { mutableIntStateOf(0) }; var hints by remember(q) { mutableIntStateOf(0) }; var given by remember(q) { mutableStateOf<String?>(null) }; var right by remember(q) { mutableStateOf(false) }; var chosen by remember(q) { mutableStateOf<String?>(null) }
    val grows = rememberEase(0.0, stage.still); val turn = rememberEase(30.0, stage.still); val set = rememberGeo(); val art = remember { Draw35(dp) }; LaunchedEffect(q) { stage.asked() }
    // A flat thing lies as this learner's eye needs it; the two never lie alike.
    val flat = remember(q) { val f = when { q is HowMuchCover && q.picture -> Flat.of(q.thing.form); q is HowMuchTaller && q.picture && !q.clay -> Flat.of(q.thing.form); else -> null }; f?.let { val a = stage.pose().pose(it, stage.rng); val b = stage.pose().pose(it, stage.rng); a to b } }; val look = remember(q) { flat?.let { Look.of(it.second) } }
    fun answer(text: String, ok: Boolean, guess: Double = 0.0) { if (given != null) return; given = text; right = ok; stage.answered(q, if (ok) q.answer else text, ok, hints, guess, look = look, stage = q.stage); if (ok) sounds.good() else sounds.thud(); grows.go(3.0, 2100) }
    val truths = three?.truths; val ready = when { buy != null -> chosen != null; three != null -> wrote.zip(truths!!).all { (w, t) -> isRight(w, t) != null }; else -> isRight(wrote[0], truthOf(q)) != null }
    fun check() { when { buy != null -> answer(chosen!!, chosen == q.answer, 0.5); three != null -> { val oks = wrote.zip(truths!!).map { (w, t) -> isRight(w, t) == true }; answer(wrote.mapIndexed { i, w -> if (oks[i]) num(truths[i]) else asWritten(w) }.joinToString(", "), oks.all { it }) }; else -> { val ok = isRight(wrote[0], truthOf(q)) == true; answer(asWritten(wrote[0]), ok) } } }
    val done = given != null; val helped = !done && hints > 0; val slate = !q.picture || helped && (three != null || q is WhichWays); val parts = !(when (q) { is HowMuchClay -> q.k; is HowMuchCover -> q.k; is ThreeAtOnce -> q.k; is HowMuchTaller -> q.n; is WillItStand -> q.p; else -> 1.r }).isInt
    Place(if (done) told(q, given!!, right) else if (helped) q.brief else q.text, light, high = if (done || buy != null) 84 else 236, lines = if (done) 2 else 3, under = if (!done && hints > 0) q.hints[hints - 1] else "", pad = {
        if (done) Go("Next", light, !grows.busy) { onEnd(right) } else {
            if (three != null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { three.rows.forEachIndexed { i, (name, unit, _) -> Column(Modifier.clickable(remember { MutableInteractionSource() }, null) { row = i }, horizontalAlignment = Alignment.CenterHorizontally) { Tell(name, light, style = sans(14.sp, light.ink)); Line(wrote[i], light, on = row == i); Tell(unit, light, style = sans(14.sp, light.ink)) } } }
            else if (buy == null) Line(wrote[0], light, after = unitOf(q))
            if (buy == null) Keys(wrote[row], { wrote[row] = it }, light, parts = parts)
            Reach { if (hints < q.hints.size) Pick("Hint", light) { hints++ }; val more = three != null && wrote[row].isNotEmpty() && wrote.any { it.isEmpty() }; if (more) Go("Next one", light) { row = (1..2).map { (row + it) % 3 }.first { wrote[it].isEmpty() } } else Go(if (buy != null) "Buy this one" else "Check", light, ready) { check() } } } }) { area ->
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = sceneSays(q); shown = Seen(if (done) "TOLD" else "ASK", q, given) }.fingerFor(done, { !done && flat == null && !slate }, { _, by -> turn.set(turn.v - by.x / dp * 0.5) })) {
            if (done) explain(art, q, area, grows.v, if (right) null else given, set, light, dp) else if (!slate) picture(art, q, area, turn.v, flat, set, light, dp, chosen) else notes(q, area, set, light, dp) }
        if (buy != null && !done) { val (a, b) = stalls(area); Spot("The ${buy.a} cm one for ${buy.money}${buy.pa}", a, 130.dp) { chosen = "${buy.a} cm"; sounds.pop() }; Spot("The ${buy.b} cm one for ${buy.money}${buy.pb}", b, 150.dp) { chosen = "${buy.b} cm"; sounds.pop() } } } }

internal fun truthsOf(q: Quest): List<Rat> = when (q) { is ThreeAtOnce -> q.truths; is BetterBuy -> listOf(1.r); else -> listOf(truthOf(q)) }
internal fun truthOf(q: Quest): Rat = when (q) { is HowMuchClay -> q.truth; is HowMuchCover -> q.truth; is HowMuchTaller -> q.k; is WillItStand -> q.truth; is WhichWays -> q.times.r; else -> 1.r }
private fun unitOf(q: Quest) = when (q) { is HowMuchClay -> q.thing.unit; is HowMuchCover -> q.thing.unit; is HowMuchTaller, is WhichWays -> "times"; is WillItStand -> if (q.ask == WillItStand.Ask35.TALLEST) "times" else "bags on a tile"; else -> "" }
private fun sceneSays(q: Quest) = when (q) { is HowMuchClay -> if (q.picture) "The two of them, one ${asMuch(q.k, q.thing.how)}. Drag to walk round them." else "Notes on a slate"; is HowMuchCover -> if (q.picture) "The two of them, one ${asMuch(q.k, q.thing.how)}" else "Notes on a slate"; is BetterBuy -> "Two on a stall, with their prices"; is WillItStand -> if (q.picture) "The two elephants, and what each puts on a tile" else "Notes on a slate"; else -> if (q.picture) "The things in the question" else "Notes on a slate" }
private fun stalls(a: Size) = Offset(a.width * 0.25f, a.height * 0.54f) to Offset(a.width * 0.69f, a.height * 0.48f)

/** The question in chalk marks, for those without a picture: what is known, and what is not. */
private fun DrawScope.notes(q: Quest, a: Size, set: GeoSetter, light: Light, dp: Float) { val rows: List<Pair<String, String>> = when (q) {
        is HowMuchClay -> listOf("the first" to "${num(q.m.r)} ${unitFor(q.thing.unit, q.m.r)}", asMuch(q.k, q.thing.how) to "?"); is HowMuchCover -> listOf("the first" to "${num(q.s.r)} ${unitFor(q.thing.unit, q.s.r)}", asMuch(q.k, q.thing.how) to "?")
        is ThreeAtOnce -> q.rows.map { (n, u, v) -> n to "${num(v)} ${unitFor(u, v)}  →  ?" }; is HowMuchTaller -> listOf(q.thing.what to "${big(q.n)} times", q.thing.how to "? times"); is WhichWays -> q.ways.map { (w, n) -> w to if (n == 1) "just as $w" else asMuch(n.r, w) } + (q.item.what to "?")
        is WillItStand -> when (q.ask) { WillItStand.Ask35.LOAD -> listOf("the first" to "${q.bags} a tile", asMuch(q.k, "tall") to "?"); WillItStand.Ask35.TALLEST -> listOf("the first" to "${q.bags} a tile", "the clay holds" to "${q.h} bags a tile", "how tall" to "? times"); else -> listOf("the first" to "${q.bags} a tile", "its legs" to "a fifth of it", asMuch(q.k, "tall") to "legs twice as thick", "on each tile" to "?") }; else -> emptyList() }
    val h = min(a.height / (rows.size + 0.6f), 58 * dp); val top = (a.height - h * rows.size) / 2; val ink = light.ink; val dash = PathEffect.dashPathEffect(floatArrayOf(7 * dp, 6 * dp))
    rows.forEachIndexed { i, (l, r) -> val y = top + h * (i + 0.5f); geo(set, l, Offset(a.width * 0.29f, y), sans(18.sp, ink.copy(alpha = 0.85f))); geo(set, r, Offset(a.width * 0.73f, y), display((if (r.length > 14) 17 else if (r.length > 9) 20 else 24).sp, if ("?" in r) light.hot else ink)); if (i > 0) drawLine(ink.copy(alpha = 0.30f), Offset(a.width * 0.08f, y - h / 2), Offset(a.width * 0.92f, y - h / 2), 1.4f * dp, pathEffect = dash) }; drawLine(ink.copy(alpha = 0.30f), Offset(a.width * 0.50f, top), Offset(a.width * 0.50f, top + h * rows.size), 1.4f * dp, pathEffect = dash) }

/** A plank that things stand on. */
private fun DrawScope.plank(y: Float, dp: Float) { drawRect(Color(0xFF8C5A3C), Offset(0f, y - 3 * dp), Size(size.width, 10 * dp)); drawRect(Color(0x33000000), Offset(0f, y + 7 * dp), Size(size.width, 4 * dp)); drawLine(Color(0x33FFFFFF), Offset(0f, y - 3 * dp), Offset(size.width, y - 3 * dp), 1.2f * dp) }
/** Two of one shape, to one scale and never standing alike. Drag to walk round them. */
private fun DrawScope.pair(art: Draw35, form: Form35, k: Double, a: Size, turn: Double, one: String, two: String, scaled: Boolean, set: GeoSetter, light: Light, dp: Float, legs: Double = 1.0) = with(art) { val r = if (scaled) k else if (k < 1) 0.55 else 2.6; val room = a.height - 38 * dp; val b = Figures.of(form)!!; val hi = if (form == Form35.BUS || form == Form35.BALL || form == Form35.BLOCK) 1.25 else 1.12; val wd = maxOf(b.length.toDouble(), 2.0 * b.wide) * (if (form == Form35.BLOCK) 1.35 else 1.0)
    val u = min(a.width * 0.90f / (wd * (1 + r) + 0.25 * maxOf(1.0, r)).toFloat(), (room - 26 * dp) / (maxOf(1.0, r) * hi).toFloat()); val line = min(room, (a.height + (maxOf(1.0, r) * hi * u).toFloat()) / 2 - 6 * dp); val gap = (a.width - (wd * (1 + r) * u).toFloat()) / 3; val x1 = gap + (wd / 2 * u).toFloat(); val x2 = a.width - gap - (wd * r / 2 * u).toFloat(); val off = (b.back + b.front) / 2; plank(line, dp); val dip = if (form == Form35.BLOCK) 0.155f else if (form == Form35.BUS) 0.10f else if (form == Form35.BALL) 0f else 0.05f
    for ((x, s, t) in listOf(Triple(x1, 1.0, turn), Triple(x2, r, -turn - 6))) { shade(Offset(x, line + 2 * dp - (dip * s * u * 0.5f).toFloat()), (wd * s * u * 0.44f).toFloat()); val see = Look3(t, 13.0, Offset(x - (off * s * u * cos(t * Math.PI / 180)).toFloat(), line + 3 * dp - (dip * s * u).toFloat()), u); brush.beast(this@pair, b, see, Pull.all(s).copy(legs = if (s == r) legs else 1.0)) }
    for ((t, x, c) in listOf(Triple(one, x1, light.ink), Triple(two, x2, light.hot))) geo(set, t, Offset(x.coerceIn(t.length * 4.6f * dp + 6 * dp, a.width - t.length * 4.6f * dp - 6 * dp), line + 25 * dp), display(17.sp, c)); if (!scaled) geo(set, "Not to scale", Offset(a.width - 54 * dp, 12 * dp), sans(13.sp, light.ink.copy(alpha = 0.8f))) }
/** The same for flat things, each lying its own way. */
private fun DrawScope.flats(art: Draw35, two: Pair<List<P>, List<P>>, k: Double, form: Form35, a: Size, one: String, other: String, scaled: Boolean, set: GeoSetter, light: Light, dp: Float) = with(art) { val r = if (scaled) k else if (k < 1) 0.55 else 2.6; val head = if (scaled) 0f else 24 * dp; val high = a.height - 34 * dp - head
    fun w(p: List<P>) = p.maxOf { it.x } - p.minOf { it.x }
    fun h(p: List<P>) = p.maxOf { it.y } - p.minOf { it.y }
    val (p, q) = two; val u = min(a.width * 0.84f / (w(p) + w(q) * r).toFloat(), high * 0.94f / maxOf(h(p), h(q) * r).toFloat()); val gap = (a.width - ((w(p) + w(q) * r) * u).toFloat()) / 3; val c = Flat.colour(form); val ink = lerp(c, Color(0xFF1C0B14), 0.62f)
    fun put(ps: List<P>, s: Double, left: Float): Float { val m = P((ps.minOf { it.x } + ps.maxOf { it.x }) / 2, (ps.minOf { it.y } + ps.maxOf { it.y }) / 2); val x = left + (w(ps) * s * u / 2).toFloat(); val o = Offset(x, head + high * 0.5f); poly(ps.map { (it - m) * s }, o + Offset(3 * dp, 5 * dp), u, Color(0x33000000)); poly(ps.map { (it - m) * s }, o, u, c, ink); return x }
    val x1 = put(p, 1.0, gap); val x2 = put(q, r, 2 * gap + (w(p) * u).toFloat()); for ((t, x, col) in listOf(Triple(one, x1, light.ink), Triple(other, x2, light.hot))) geo(set, t, Offset(x.coerceIn(t.length * 4.6f * dp + 6 * dp, a.width - t.length * 4.6f * dp - 6 * dp), a.height - 14 * dp), display(17.sp, col)); if (!scaled) geo(set, "Not to scale", Offset(a.width - 54 * dp, 12 * dp), sans(13.sp, light.ink.copy(alpha = 0.8f))) }

private fun DrawScope.picture(art: Draw35, q: Quest, a: Size, turn: Double, flat: Pair<List<P>, List<P>>?, set: GeoSetter, light: Light, dp: Float, chosen: String?) { when (q) {
    is HowMuchClay -> pair(art, q.thing.form, q.k.toDouble(), a, turn, "${num(q.m.r)} ${unitFor(q.thing.unit, q.m.r)}", "? ${q.thing.unit}", q.k.toDouble() <= 3.01, set, light, dp)
    is HowMuchTaller -> { val two = if (q.clay) "${big(q.n)} times as heavy" else "${big(q.n)} times the ${q.thing.what}"; if (q.clay) pair(art, q.thing.form, 2.2, a, turn, "first", two, false, set, light, dp) else flats(art, flat!!, 2.2, q.thing.form, a, "first", two, false, set, light, dp) }
    is HowMuchCover -> flats(art, flat!!, q.k.toDouble(), q.thing.form, a, "${num(q.s.r)} ${unitFor(q.thing.unit, q.s.r)}", "? ${q.thing.unit}", q.k.toDouble() <= 3.01, set, light, dp)
    is ThreeAtOnce -> pair(art, q.set.form, q.k.toDouble(), a, turn, "first", asMuch(q.k, q.set.how), q.k.toDouble() <= 3.01, set, light, dp)
    is WillItStand -> { val p = "${num(q.p)} on a tile"; when (q.ask) { WillItStand.Ask35.LOAD -> pair(art, Form35.ELEPHANT, q.k.toDouble(), a, turn, p, "? on a tile", q.k.toDouble() <= 3.01, set, light, dp); WillItStand.Ask35.TALLEST -> pair(art, Form35.ELEPHANT, 2.0, a, turn, p, "at most ${q.h} on a tile", false, set, light, dp); else -> pair(art, Form35.ELEPHANT, 2.0, a, turn, p, "? on a tile", false, set, light, dp, 1.5) } }
    is WhichWays -> with(art) { val m = maxOf(q.up, q.long, q.wide); val see0 = 24.0; val thick = if (q.item.keeps.isEmpty()) 1.0 else 0.22; val u = min(a.width * 0.86f / (1.35f + (q.long + q.wide * 0.55f) * 1.0f + 0.8f), (a.height - 60 * dp) / (q.up * (if (q.item.up) 1f else thick.toFloat()) + (q.long + q.wide) * 0.36f))
        fun p(up: Int, l: Int, w: Int) = Pull(if (q.item.up) up.toDouble() else thick, if (q.item.long) l.toDouble() else 1.0, if (q.item.wide) w.toDouble() else thick)
        fun slab(x: Float, p: Pull, dye: Dye) { val see = Look3(turn, see0, Offset(x, a.height - 38 * dp - ((p.long + p.wide) * 0.17 * u).toFloat()), u); brush.box(this@picture, see, (-p.long / 2).toFloat(), (-p.wide / 2).toFloat(), 0f, p.long.toFloat(), p.wide.toFloat(), p.up.toFloat(), dye) }
        val x1 = u * 0.72f + a.width * 0.05f; val x2 = (x1 + u * 0.7f + a.width) / 2; slab(x1, p(1, 1, 1), Dye.BAG); slab(x2, p(q.up, q.long, q.wide), Dye.CLAY); geo(set, "before", Offset(x1.coerceAtLeast(34 * dp), a.height - 14 * dp), display(17.sp, light.ink)); geo(set, "after", Offset(x2, a.height - 14 * dp), display(17.sp, light.hot)) }
    is BetterBuy -> with(art) { val (p, s) = stalls(a); val r = min(a.width * 0.235f, a.height * 0.27f); val r1 = r * q.a / q.b; val base = a.height * 0.46f + r; for ((c, rad, w) in listOf(Triple(p, r1, q.a), Triple(s, r, q.b))) { if (w == q.a) plank(base, dp); if (chosen == "$w cm") drawRoundRect(light.hot.copy(alpha = 0.28f), Offset(c.x - r * 1.10f, base - r * 2.2f), Size(r * 2.2f, r * 2.2f + 72 * dp), CornerRadius(18 * dp))
        shade(Offset(c.x, base + 2 * dp), rad); if (q.flat) disc(Offset(c.x, base - rad * 0.42f), rad, 9 * dp, Color(0xFFE9B466), Color(0xFFA66A2C)) else { val melon = "melon" in q.thing; brush.beast(this@picture, Figures.BALL, Look3(if (w == q.a) 20.0 else -35.0, 18.0, Offset(c.x, base - rad * 0.05f), 2 * rad), Pull(), { if (melon) it else if (it === Dye.GREEN) Dye.GOLD else Dye.PAPER }) }
        geo(set, "$w cm", Offset(c.x, base + 24 * dp), display(18.sp, light.ink)); drawRoundRect(Color(0xFFFFF3D6), Offset(c.x - 38 * dp, base + 38 * dp), Size(76 * dp, 27 * dp), CornerRadius(6 * dp)); geo(set, "${q.money}${big(if (w == q.a) q.pa else q.pb)}", Offset(c.x, base + 52 * dp), display(18.sp, Color(0xFF6B1E12))) } } } }

private val COVER = Color(0xFFF6BC3A); private val THREAD = Color(0xFFFF8A5C); private val SEAM = Color(0xFF6B3A10)
/** The true answer built one way after the other: [v] runs from 0 to 3. */
private fun DrawScope.explain(art: Draw35, q: Quest, a: Size, v: Double, given: String?, set: GeoSetter, light: Light, dp: Float) = with(art) { fun at(i: Int, k: Double) = mix(1.0, k, smooth(v - i))
    // Of the true amount, the part that a wrong rule would have paid for is coloured: a row, a slab, or so many pieces.
    val bug = given?.let { g -> q.bugAnswers.entries.firstOrNull { it.value == g }?.key }; val kn = when (q) { is HowMuchClay -> q.k; is HowMuchCover -> q.k; else -> 1.r }.toDouble()
    val inBlock: ((Int, Int, Int) -> Boolean)? = if (q !is HowMuchClay || bug == null || kn < 1 || bug == Bug.COUNT && kn < 2) null else when (bug) { Bug.DOUBLE, Bug.BOXES -> { i, j, _ -> i == 0 && j == 0 }; Bug.SQUARE -> { _, j, _ -> j == 0 }; Bug.COUNT -> { i, j, _ -> j == 0 && i < 3 || j == 1 && i < 3 - kn && kn < 3 }; else -> null }
    val inCover: ((Int, Int) -> Boolean)? = if (q !is HowMuchCover || bug == null || kn < 1 || bug == Bug.COUNT && kn < 2) null else if (bug == Bug.COUNT) { _, j -> j < 2 } else { _, j -> j == 0 }
    fun yours() { val n = when (q) { is HowMuchClay -> if (inBlock != null && kn <= 5.01) q.thing.unit else null; is HowMuchCover -> if (inCover != null) q.thing.unit else null; else -> null } ?: return; val t = "Yours: $given ${if (given == "1") unitFor(n, 1.r) else n}"; val w = t.length * 9.2f * dp + 26 * dp; val x = (a.width - w) / 2; drawRoundRect(MINE, Offset(x, 6 * dp), Size(16 * dp, 16 * dp), CornerRadius(4 * dp)); geo(set, t, Offset(x + 26 * dp + (w - 26 * dp) / 2, 14 * dp), display(18.sp, light.ink)) }
    fun words(t: String, y: Float, size: Int = 23, c: Color = light.ink) = geo(set, t, Offset(a.width / 2, y), display(size.sp, c))
    /** A block that grows up, long and wide, with the sum so far. */
    fun grow(up: Double, long: Double, wide: Double, one: Rat, unit: String) { val m = maxOf(up, long, wide, 1.0); val u = min(a.width * 0.72f / (m * 1.42f).toFloat(), (a.height - 92 * dp) / (up.coerceAtLeast(1.0) * 0.92 + (maxOf(long, 1.0) + maxOf(wide, 1.0)) * 0.27).toFloat()).coerceAtMost(104 * dp); val p = Pull(at(0, up), at(1, long), at(2, wide))
        block(Look3(-34.0, 24.0, Offset(a.width / 2, a.height - 52 * dp - (0.19 * (maxOf(long, 1.0) + maxOf(wide, 1.0)) * u).toFloat()), u), p, mine = inBlock); yours(); val all = listOf(up, long, wide); val ks = all.take(if (v < 1) 1 else if (v < 2) 2 else 3).filter { !near(it, 1.0) }; var sum = one.toDouble(); for (k in ks) sum *= k
        words((if (one == 1.r && ks.isNotEmpty()) "" else num(one) + " ") + ks.joinToString(" ") { "× ${soft(it)}" }.let { if (one == 1.r) it.removePrefix("× ") else it } + (if (ks.size > (if (one == 1.r) 1 else 0)) " = ${big(rat(kotlin.math.round(sum * 8).toInt(), 8))}" else "") + " ${unitFor(unit, rat(kotlin.math.round(sum * 8).toInt(), 8))}", a.height - 20 * dp) }
    when (q) { is HowMuchClay -> grow(q.k.toDouble(), q.k.toDouble(), q.k.toDouble(), q.m.r, q.thing.unit)
        is HowMuchTaller -> if (q.clay) grow(q.k.toDouble(), q.k.toDouble(), q.k.toDouble(), 1.r, "times") else square(art, q.k.toDouble(), 1.r, "times", a, v, set, light, dp)
        is HowMuchCover -> { square(art, q.k.toDouble(), q.s.r, q.thing.unit, a, v, set, light, dp, inCover); yours() }
        is WhichWays -> grow(q.up.toDouble(), q.long.toDouble(), q.wide.toDouble(), 1.r, "times")
        is ThreeAtOnce -> { val k = q.k.toDouble(); val h = a.height / 3; val m = maxOf(1.0, k); q.order.forEachIndexed { i, sort -> val y = h * i; val box = min(h * 0.74f, a.width * 0.34f); val one = (box / m).toFloat(); val x = a.width * 0.12f; val g = smooth(v - 0.0); val k1 = mix(1.0, k, smooth(v)); val k2 = mix(1.0, k, smooth(v - 1)); val k3 = mix(1.0, k, smooth(v - 2)); if (i > 0) drawLine(light.ink.copy(alpha = 0.18f), Offset(a.width * 0.06f, y), Offset(a.width * 0.94f, y), 1.2f * dp)
            when (sort) { 0 -> line(Offset(x, y + h / 2), one, k1, THREAD); 1 -> cover(Offset(x, y + (h - one * m.toFloat()) / 2), one, k1, k2, COVER, SEAM); else -> { val s = one * 0.66f; block(Look3(-34.0, 24.0, Offset(x + box * 0.52f, y + h / 2 + (0.28 * m * s).toFloat() + 2 * dp), s), Pull(k1, k2, k3)) } }
            val n = sort + 1; val (_, unit, small) = q.rows[i]; val ks = List(n) { num(q.k) }.joinToString(" × "); if (v >= n - 0.2) geo(set, "${if (small == 1.r) "" else num(small) + " × "}$ks = ${big(q.truths[i])}", Offset(a.width * 0.70f, y + h * 0.36f), display((if (q.k.isInt) 21 else 19).sp, light.ink)); geo(set, "${unitFor(unit, q.truths[i])} of ${q.rows[i].first}", Offset(a.width * 0.70f, y + h * 0.66f), sans(15.sp, light.ink.copy(alpha = 0.85f))) } }
        is WillItStand -> { val n = q.truth.toDouble() * smooth(v / 2.2); val most = maxOf(q.truth.toDouble(), if (q.ask == WillItStand.Ask35.TALLEST) q.h.toDouble() else 0.0, 3.0); val floor = a.height - 44 * dp; val t = if (q.ask == WillItStand.Ask35.TALLEST) q.p.toDouble() * n else n; val e = min((floor - 30 * dp) / most.toFloat(), 44 * dp); for ((x, bags, name) in listOf(Triple(a.width * 0.28f, q.p.toDouble(), "before"), Triple(a.width * 0.70f, t, "now"))) { drawRoundRect(COVER, Offset(x - 46 * dp, floor), Size(92 * dp, 13 * dp), CornerRadius(3 * dp)); val w = 60 * dp / e
                val full = ceil(bags - 1e-6).toInt(); for (i in 0 until full) brush.bag(this@explain, Look3(0.0, 12.0, Offset(x, floor - i * e), e), -w / 2, -0.3f, 0f, w, 0.6f, min(1.0, bags - i).toFloat()); geo(set, name, Offset(x, floor + 28 * dp), display(17.sp, light.ink)); geo(set, soft(bags), Offset(x + 62 * dp, floor - (bags * e / 2).toFloat()), display(24.sp, light.hot)) }
            if (q.ask == WillItStand.Ask35.TALLEST) { val y = floor - q.h * e; drawLine(Color(0xFFFF6B5E), Offset(a.width * 0.50f, y), Offset(a.width * 0.94f, y), 3 * dp, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8 * dp, 6 * dp))) } }
        is BetterBuy -> { val top = maxOf(q.times.toDouble(), q.dear.toDouble()); val full = a.width * 0.80f; val x = a.width * 0.10f; val h = min(a.height / 5.2f, 50 * dp); val s = smooth(v / 2.4); listOf(Triple("money", q.dear.toDouble(), COVER), Triple("to eat".takeIf { q.flat || "melon" in q.thing || "cheese" in q.thing } ?: "to use", q.times.toDouble(), Color(0xFF7CC36A))).forEachIndexed { i, (n, r, c) -> val y = a.height * 0.5f + (i * 112 - 100) * dp; geo(set, "$n: ${num(if (i == 0) q.dear else q.times)} times", Offset(a.width / 2, y), display(20.sp, light.ink))
            val one = (full / top).toFloat(); drawRoundRect(c, Offset(x, y + 16 * dp), Size((one * mix(1.0, r, s)).toFloat(), h), CornerRadius(5 * dp)); drawRoundRect(Color(0x40000000), Offset(x, y + 16 * dp), Size(one, h), CornerRadius(5 * dp)) } } } }
private fun DrawScope.square(art: Draw35, k: Double, one: Rat, unit: String, a: Size, v: Double, set: GeoSetter, light: Light, dp: Float, mine: ((Int, Int) -> Boolean)? = null) = with(art) { val m = maxOf(1.0, k); val u = min(a.width * 0.8f, a.height - 84 * dp) / m.toFloat(); val w = mix(1.0, k, smooth(v)); val h = mix(1.0, k, smooth(v - 1)); cover(Offset((a.width - u * m.toFloat()) / 2, (a.height - 20 * dp - u * m.toFloat()) / 2), u, w, h, COVER, SEAM, mine)
    val ks = if (v < 1) 1 else 2; val sum = one.toDouble() * (if (ks == 1) k else k * k); geo(set, "${if (one == 1.r) "" else num(one) + " × "}${List(ks) { soft(k) }.joinToString(" × ")}${if (ks == 1 && one == 1.r) "" else " = " + big(rat(kotlin.math.round(sum * 4).toInt(), 4))} ${unitFor(unit, rat(kotlin.math.round(sum * 4).toInt(), 4))}", Offset(a.width / 2, a.height - 20 * dp), display(23.sp, light.ink)) }
