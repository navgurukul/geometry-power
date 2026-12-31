package org.navgurukul.geometry.g18

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.rememberGeo
import kotlin.math.min
import kotlin.math.roundToInt

// "The road didn't grow": lay a thread along a winding road, pull it straight beside the bar of the map, count bars. Then zoom, and see which number still tells the truth.

/** Steps of the glass across the map, and up the part where the roads are. One step is one mark of the ruler. */
private const val W = 7.5
private const val H = 6.3
/** Where the straight thread and the bars lie, below the roads. */
private const val LOW = -2.2
/** The bar of the map before it is zoomed: one mark. */
private val PLACES = listOf("Rampur", "Hillside", "Lake Town", "Old Fort", "Green Farm", "Riverbank", "Bridge End", "Mango Town")

/** A little drawn land under the roads, made once: a lake, a river, woods, fields. It grows with the map. */
private class Land(rng: kotlin.random.Random) { val lake = P(rng.nextDouble(5.2, 6.8), rng.nextDouble(0.3, 1.2)); val bend = rng.nextDouble(0.0, 6.0); val trees = List(22) { P(rng.nextDouble(-0.3, W + 0.3), rng.nextDouble(-0.2, H + 4)) }; val fields = List(7) { P(rng.nextDouble(0.0, W - 1.4), -0.2 + it * 1.3) to rng.nextInt(3) }
    fun draw(s: DrawScope, at: (P) -> Offset, unit: Float, path: Path) = with(s) { for ((p, k) in fields) { val o = at(p + P(0.0, 1.0)); drawRoundRect(listOf(Color(0xFFDDEBB2), Color(0xFFF1E5AE), Color(0xFFCFE6BC))[k], o, Size(1.7f * unit, 1.0f * unit), CornerRadius(0.12f * unit)); for (i in 1..4) drawLine(Color(0x22506010), o + Offset(0.34f * unit * i, 0.08f * unit), o + Offset(0.34f * unit * i, 0.92f * unit), 0.03f * unit) }
        path.again(40, false) { i -> val x = -1.0 + (W + 2) * i / 39; at(P(x, 6.6 + 0.55 * kotlin.math.sin(x * 0.9 + bend) - 0.12 * x)) }; drawPath(path, Color(0xFF8CC8E4), style = Stroke(0.32f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawOval(Color(0xFF8CC8E4), at(lake + P(-0.95, 0.6)), Size(1.9f * unit, 1.2f * unit)); drawOval(Color(0xFFB5DEF0), at(lake + P(-0.7, 0.42)), Size(1.0f * unit, 0.4f * unit))
        for (t in trees) { drawCircle(Color(0xFF7DB27A), 0.15f * unit, at(t)); drawCircle(Color(0xFF9CCB92), 0.09f * unit, at(t) - Offset(0.03f * unit, 0.04f * unit)) } } }

/** What the learner has laid, straightened and counted on one road. */
private enum class Job { LAY, PULL, BARS, SAID }

/** The map, the road, the thread and the bars. [z] is how far it is zoomed about the start of the thread. */
@Composable
internal fun ThreadRoad(stage: Stage) { val t = Hue.map; val rng = stage.rng; val world = remember { stage.scene(Life.TRAVEL, Life.PHONE, Life.SPORT) }; val deep = stage.depth >= 3
    /** How many bars each road is long, and what one bar stands for. Ella's road, one to finish, one's own; the deep way starts with one's own. */
    val trips = remember { val per = listOf(5, 2, 10).shuffled(rng); if (deep) listOf(per[0] to rng.nextInt(3, 6)) else listOf(per[0] to 3, per[0] to 4, per[1] to 5) }
    val towns = remember { PLACES.shuffled(rng) }; val roads = remember { trips.map { (_, n) -> Road.make(rng, n.toDouble(), 0.8, 0.9, W - 0.8, H - 0.4) } }; val lands = remember { trips.map { Land(rng) } }
    var i by remember { mutableIntStateOf(0) }; var beat by remember { mutableStateOf("ROAD") }
    if (beat == "ROAD") OneRoad(stage, i, trips[i].first, trips[i].second, roads[i], lands[i], towns[2 * i], towns[2 * i + 1], ella = !deep && i == 0, half = !deep && i == 1) { if (i < trips.size - 1) i++ else beat = "ZOOM" }
    else ZoomTheMap(stage, trips[i].first, trips[i].second, roads[i], lands[i], towns[2 * i], towns[2 * i + 1], world.who) { stage.done(Keepsake("A map may grow or shrink. The bar on it changes in the same way, so a length counted in bars stays true.", "true length = bars × one bar", "${trips[i].second} bars of ${trips[i].first} km are ${trips[i].first * trips[i].second} km, before the zoom and after it.")) } }

/** Whether a town's name stands above it: on the side its road does not take. */
private fun above(ps: List<P>, i: Int): Boolean { val near = if (i == 0) ps.subList(3, 22) else ps.subList(ps.size - 22, ps.size - 3); return near.sumOf { it.y } / near.size <= ps[i].y }
private fun DrawScope.townAt(set: GeoSetter, name: String, o: Offset, z: Float, up: Boolean) { val r = 7.dp.toPx() * z.coerceAtMost(1.3f); drawCircle(Color.White, r, o); drawCircle(Hue.map.key, r, o, style = Stroke(3.dp.toPx())); pill(set, name, o + Offset(0f, if (up) -24.dp.toPx() else 24.dp.toPx()), Color.White, Hue.map.ink, 14, Hue.map.ink) }
/** The road: a dark edge, a light face, a dashed middle. */
private fun DrawScope.paved(path: Path, w: Float) { drawPath(path, Color(0xFF7D8894), style = Stroke(w * 1.35f, cap = StrokeCap.Round, join = StrokeJoin.Round)); drawPath(path, Color(0xFFFFF6DE), style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
private fun DrawScope.string(path: Path) { drawPath(path, Color(0xFF7C1206), style = Stroke(5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)); drawPath(path, Color(0xFFF0482F), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) }
/** The bar of the map, [n] times in a row from [from], each [long] steps. */
private fun DrawScope.bars(set: GeoSetter, plot: Plot, from: P, n: Int, long: Double, says: String, ghost: Int = 0) { val h = 11.dp.toPx(); for (i in 0 until n) { val a = plot.at(from + P(i * long, 0.0)); val b = plot.at(from + P((i + 1) * long, 0.0)); drawRect(if (i % 2 == 0) Hue.map.ink else Color.White, a, Size(b.x - a.x, h)); drawRect(Hue.map.ink, a, Size(b.x - a.x, h), style = Stroke(1.8f.dp.toPx())) }
    for (i in n until ghost) { val a = plot.at(from + P(i * long, 0.0)); val b = plot.at(from + P((i + 1) * long, 0.0)); drawRect(Hue.map.ink.copy(alpha = 0.35f), a, Size(b.x - a.x, h), style = Stroke(1.4f.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())))) }
    if (says.isNotEmpty()) pill(set, says, plot.at(from) + Offset(minOf(plot.px(maxOf(n, 1) * long / 2), 62.dp.toPx()), 27.dp.toPx()), Hue.map.ink, Color.White, 15) }
private fun mapPlot(area: Size, pad: Float): Plot { val s = min((area.width - 2 * pad) / W.toFloat(), (area.height - 2 * pad) / (H - LOW).toFloat()); val high = ((area.height - 2 * pad) / s).toDouble(); val w = (W * s).toFloat(); return Plot(Rect(Offset((area.width - w) / 2, pad), Size(w, area.height - 2 * pad)), Span(P(0.0, LOW), P(W, LOW + high))) }

@Composable
private fun OneRoad(stage: Stage, i: Int, per: Int, n: Int, road: Road, land: Land, a: String, b: String, ella: Boolean, half: Boolean, onNext: () -> Unit) { val t = Hue.map; val sounds = LocalSounds.current; val set = rememberGeo(); val path = remember { Path() }; val string = remember { Path() }
    var job by remember(i) { mutableStateOf(Job.LAY) }; val laid = rememberEase(if (half) 0.45 else 0.0, stage.still, i); var bend by remember(i) { mutableDoubleStateOf(1.0) }; val straight = rememberEase(1.0, stage.still, i); var bars by remember(i) { mutableIntStateOf(0) }; var km by remember(i) { mutableIntStateOf(0) }; val from = P((W - n) / 2, LOW + 1.1); val curl = if (straight.busy || job != Job.PULL) straight.v else bend; val truth = per * n
    fun done(to: Double) { if (to >= 0.985) { laid.set(1.0); job = Job.PULL; sounds.pop() } }
    fun pulled() { if (job == Job.PULL && !straight.busy) { straight.set(bend); straight.go(0.0, 500) { bend = 0.0; job = Job.BARS; sounds.pop() } } }
    fun bar() { if (job != Job.BARS || bars > n) return; bars++; sounds.note(330.0 + 40 * bars, 120); if (bars == n) sounds.good() }
    // Ella does the first road from beginning to end: one press for each step.
    fun say(it: Int) { km = it; job = Job.SAID; if (!ella) { val q = Told("map-way", 0.20 + if (half) 0.0 else 0.05, "$truth", mapOf(Bug.BACK to num(rat(n, per)))); stage.answered(q, "$it", stage = 2) }; if (it == truth) sounds.good() else sounds.thud() }
    val pick = remember(i) { (listOf(truth) + listOf(n + per, n, per * (n + 1), per * (n - 1)).filter { it != truth }.distinct().take(2)).sorted() }
    Place(t, when (job) { Job.LAY -> if (ella) "How long is the road from $a to $b? Ella lays a 'thread' on it." else if (half) "Ella began, and now it is your turn: take the thread on to '$b'." else "Now all by you: lay the thread from '$a' to '$b'."
        Job.PULL -> "The thread is as long as the road. Pull it down, until it is 'straight'."; Job.BARS -> if (bars < n) "This bar of the map is '$per km'. Lay bars along the thread." else "'$n bars' fit. So how long is the road?"
        Job.SAID -> if (km == truth) "$n bars of $per km: the road is '$truth km'." else "Each of the $n bars is $per km, so go $n steps of $per: '$truth km'." },
        when { job == Job.LAY && !ella -> "Follow the road with a finger, or tap its bends."; else -> "" }, low = 124, pad = {
        when { job == Job.LAY && ella -> Go(t, "Lay the thread", !laid.busy) { laid.go(1.0, 1900) { done(1.0) } }; job == Job.LAY -> Card("To the next bend") { if (!laid.busy) { val to = road.bends.firstOrNull { it > laid.v + 0.02 } ?: 1.0; laid.go(to, 500) { done(to) } } }
            job == Job.PULL -> Go(t, "Pull it straight", !straight.busy) { straight.set(bend); straight.go(0.0, 1500) { bend = 0.0; job = Job.BARS; sounds.pop() } }
            job == Job.BARS && bars < n -> { Plate(t, "$bars ${if (bars == 1) "bar" else "bars"}"); Go(t, "One more bar", onTap = ::bar) }
            job == Job.BARS && ella -> Go(t, "$n × $per km = $truth km") { say(truth) }
            job == Job.BARS -> Line { for (v in pick) Card("$v km", size = 19) { say(v) } }
            else -> { Plate(t, "$n × $per km = $truth km"); Go(t, "Next", onTap = onNext) } } }) { area ->
        val d = LocalDensity.current; val plot = remember(area) { mapPlot(area, with(d) { 6.dp.toPx() }) }; val whole = remember(i) { road.thread() }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A map with a winding road from $a to $b" + if (job == Job.BARS || job == Job.SAID) ". The straight thread lies below, with $bars bars along it" else ""; shows(Seen("ROAD-$job", plot::at, road, listOf(laid.v, bend, bars, truth))) }.fingerFor(job to i, { o -> !ella && (job == Job.LAY || job == Job.PULL) && !laid.busy && !straight.busy }, { o, by -> val p = plot.back(o)
            if (job == Job.LAY) { // only a little way ahead of the end counts: the finger must follow the road
                val at = (laid.v * road.n).roundToInt(); val near = (at..min(at + 14, road.n)).minBy { whole[it] far p }; if (whole[near] far p < 0.75 && near > at) { laid.set(near / road.n.toDouble()); if (near / 6 != at / 6) sounds.note(300.0 + near * 3, 50, 0.12f) }; done(laid.v) }
            else { bend = (bend - by.y / (area.height * 0.42)).coerceIn(0.0, 1.0); if (bend < 0.04) pulled() } }, { o, tap -> if (job == Job.LAY && tap) { val p = plot.back(o); val to = (1..road.n).filter { it > laid.v * road.n }.minByOrNull { whole[it] far p } ?: road.n; if (whole[to] far p < 0.8 && to - laid.v * road.n < road.n * 0.45) laid.go(to / road.n.toDouble(), 450) { done(to / road.n.toDouble()) } } else if (job == Job.PULL && bend < 0.6) pulled() })) { val p = Plot(plot.rect, plot.bounds)
            val box = Rect(p.at(P(0.0, p.bounds.hi.y)), Size(p.px(W), p.px(p.bounds.hi.y + 0.2))); drawRoundRect(Color(0xFFF1F7EA), box.topLeft, box.size, CornerRadius(10.dp.toPx())); within(box) { land.draw(this, p::at, p.px(1.0), path); path.again(whole.size, false) { p.at(whole[it]) }; paved(path, 12.dp.toPx()); townAt(set, a, p.at(whole.first()), 1f, above(whole, 0)); townAt(set, b, p.at(whole.last()), 1f, above(whole, whole.size - 1)) }
            if (laid.v > 0) { val s = mix(from, road.start, smooth(curl)); val ps = road.thread(curl, s, laid.v); string.again(ps.size, false) { p.at(ps[it]) }; string(string); drawCircle(Color(0xFF7C1206), 5.dp.toPx(), p.at(ps.first())); val e = p.at(ps.last()); drawCircle(Color(0xFF7C1206), 6.5f.dp.toPx(), e); drawCircle(Color(0xFFFFC9BE), 3.dp.toPx(), e); if (job == Job.LAY && !ella && !laid.busy) ringOn(e, 15f, Hue.map.glow) }
            else if (!ella) ringOn(p.at(whole.first()), 17f, Hue.map.glow)
            if (job == Job.BARS || job == Job.SAID) bars(set, p, from - P(0.0, 0.25), bars, 1.0, if (bars == 0) "" else if (bars == 1) "$per km" else "$bars bars", n) else { val x = p.at(P(0.45, LOW + 1.0)); drawRect(t.ink, x, Size(p.px(1.0), 9.dp.toPx())); pill(set, "$per km", x + Offset(p.px(1.0) + 34.dp.toPx(), 5.dp.toPx()), Color.White, t.ink, 15, t.ink) } }
        if (job == Job.LAY && !ella) for (u in road.bends) if (u > laid.v + 0.02 && u < 1.0) QuietSpot("A bend in the road", plot.at(whole[(u * road.n).roundToInt()]), 48.dp) { if (!laid.busy) laid.go(u, 450) } } }

/** The same map under a zoom. A ruler lies on the glass and does not grow. */
@Composable
private fun ZoomTheMap(stage: Stage, per: Int, n: Int, road: Road, land: Land, a: String, b: String, who: String, onNext: () -> Unit) { val t = Hue.map; val sounds = LocalSounds.current; val set = rememberGeo(); val path = remember { Path() }; val k = when (n) { 3 -> 2.r; 5 -> rat(4, 3); else -> rat(3, 2) }; var beat by remember { mutableStateOf("RULER") }; val z = rememberEase(1.0, stage.still); val truth = per * n; val marks = k * n.r; val now = per.r / k; val wrong = per.r * k; val same = per.r
    var said by remember { mutableStateOf("") }; val flag = remember { (2 until n).random(stage.rng) }; var at by remember { mutableDoubleStateOf(0.0) }; val deep = stage.depth >= 3
    val long = n * k.toDouble(); val picks = remember { listOf(now, same, wrong).sortedBy { it.toDouble() } }
    fun told(q: Told, given: String, guess: Double = 0.0) { said = given; stage.answered(q, given, stage = 3, guess = guess); if (given == q.answer) sounds.good() else sounds.thud() }
    Place(t, when (beat) { "RULER" -> "A ruler on the glass says $n marks, and $who writes: '1 mark is $per km'. Now zoom the map."; "GROWN" -> "Now the thread is ${num(marks)} marks. Is the road ${num(marks * per.r)} km now?"; "HELD" -> (if (said == "$truth km") "Right: the bar grew too, so it is still '$n bars'." else "But look, the bar grew too. The road is still '$n bars', $truth km."); "NOTE" -> "The road is as long as before, so only the note is wrong. How many km is 1 mark on the glass now?"
        "MENDED" -> (if (said == num(now)) "Yes. " else "") + "$truth km ÷ ${num(marks)} marks = '${num(now)} km' for 1 mark."; "FLAG" -> "One more job: put the flag '${flag * per} km' from $a."; else -> if (at == flag * k.toDouble()) "'$flag bars' of $per km. You read the bar, not the glass." else "${flag * per} ÷ $per = '$flag bars'. That is where the flag must stand." },
        when (beat) { "FLAG" -> "Slide it along the thread."; else -> "" }, low = 124, pad = {
        when (beat) { "RULER" -> Go(t, "Zoom ${times(k)}", !z.busy) { z.go(k.toDouble(), 1500) { beat = "GROWN" } }
            "GROWN" -> Line { for (v in listOf("$truth km", "${num(marks * per.r)} km")) Card(if (v == "$truth km") "No, still $v" else "Yes, $v", size = 17) { told(Told("map-way", 0.35, "$truth km", mapOf(Bug.BACK to "${num(marks * per.r)} km")), v, 0.5); beat = "HELD" } }
            "HELD" -> Go(t, "Next") { beat = "NOTE"; stage.asked() }; "NOTE" -> Line { for (v in picks) Card("${num(v)} km", size = 19) { told(Told("map-way", 0.55, num(now), mapOf(Bug.BACK to num(wrong))), num(v), 0.33); beat = "MENDED" } }
            "MENDED" -> Go(t, if (deep) "Next" else "Keep this") { if (deep) { beat = "FLAG"; stage.asked() } else onNext() }
            "FLAG" -> { Line(8) { Key(t, "Flag back", Icon.LEFT, at > 0) { at = (at - 0.5).coerceAtLeast(0.0) }; Plate(t, "flag"); Key(t, "Flag on", Icon.RIGHT, at < long) { at = (at + 0.5).coerceAtMost(long) } }; Go(t, "Here", at > 0) { val q = Told("map-way", 0.55, "$flag bars", mapOf(Bug.BACK to "${num(flag.r / k)} bars")); val bars = at / k.toDouble(); val near = kotlin.math.abs(bars - flag) < 0.13; if (near) at = flag * k.toDouble(); told(q, if (near) q.answer else "${soft(bars)} bars"); beat = "FLAGGED" } }
            else -> { Plate(t, "${flag * per} ÷ $per = $flag bars"); Go(t, "Keep this", onTap = onNext) } } }) { area ->
        val d = LocalDensity.current; val plot = remember(area) { mapPlot(area, with(d) { 6.dp.toPx() }) }; val whole = remember { road.thread() }; val flat = beat != "RULER" || z.busy; val x0 = (W - long) / 2; val from = P(x0, LOW + 1.1)
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "The map, ${if (flat) "zoomed ${times(k)}" else "not zoomed yet"}. The thread is ${soft(n * z.v)} marks of the ruler long, and $n bars"; shows(Seen(beat, plot::at, listOf(from, k), listOf(at, flag, n, now))) }.fingerFor(beat, { beat == "FLAG" }, { o, _ -> at = (Math.round((plot.back(o).x - x0) * 4) / 4.0).coerceIn(0.0, long) }, { o, tap -> if (tap) at = (Math.round((plot.back(o).x - x0) * 4) / 4.0).coerceIn(0.0, long) })) { val p = Plot(plot.rect, plot.bounds)
            val box = Rect(p.at(P(0.0, p.bounds.hi.y)), Size(p.px(W), p.px(p.bounds.hi.y + 0.2))); val c = P(W / 2, H / 2); val q = { x: P -> p.at(Rule.truth(c, x, z.v)) }; drawRoundRect(Color(0xFFF1F7EA), box.topLeft, box.size, CornerRadius(10.dp.toPx())); within(box) { land.draw(this, q, p.px(z.v), path); path.again(whole.size, false) { q(whole[it]) }; paved(path, 12.dp.toPx() * z.v.toFloat()); drawPath(path, Color(0xFFF0482F), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)); townAt(set, a, q(whole.first()), z.v.toFloat(), above(whole, 0)); townAt(set, b, q(whole.last()), z.v.toFloat(), above(whole, whole.size - 1)) }
            // The ruler on the glass, above the thread. It never changes.
            val step = p.px(1.0); val o = p.at(from); val top = o.y - 34.dp.toPx(); drawRoundRect(Color(0xFFFFE08A), Offset(o.x - 5.dp.toPx(), top), Size(step * long.toFloat() + 10.dp.toPx(), 25.dp.toPx()), CornerRadius(4.dp.toPx())); drawRoundRect(Color(0xFF8A6A10), Offset(o.x - 5.dp.toPx(), top), Size(step * long.toFloat() + 10.dp.toPx(), 25.dp.toPx()), CornerRadius(4.dp.toPx()), style = Stroke(1.2.dp.toPx()))
            for (i in 0..long.toInt()) { val x = o.x + step * i; drawLine(Color(0xFF3A2C05), Offset(x, top + 25.dp.toPx()), Offset(x, top + 15.dp.toPx()), 1.8.dp.toPx()); if (i > 0) { val g = set.set("$i", org.navgurukul.geometry.kit.sans(12.sp18, Color(0xFF3A2C05), androidx.compose.ui.text.font.FontWeight.Bold)); g.draw(this, Offset(x - g.w / 2, top)) } }
            string(path.again(2, false) { j -> Offset(o.x + step * (if (j == 0) 0f else (n * z.v).toFloat()), o.y) }); for (j in 0..1) drawCircle(Color(0xFF7C1206), 4.5f.dp.toPx(), Offset(o.x + step * (if (j == 0) 0f else (n * z.v).toFloat()), o.y))
            if (beat != "GROWN") bars(set, p, from - P(0.0, 0.25), n, z.v, if (beat == "FLAG") "" else "$n bars of $per km") else bars(set, p, from - P(0.0, 0.25), 1, z.v, "$per km")
            if (beat != "FLAG" && beat != "FLAGGED") pill(set, "1 mark is " + (if (beat == "NOTE") "?" else if (beat == "MENDED") num(now) else "$per") + " km", Offset(size.width - 80.dp.toPx(), p.at(P(0.0, LOW + 0.2)).y), Color(0xFFFFE08A), Color(0xFF3A2C05), 16, Color(0xFF8A6A10))
            if (beat == "FLAG" || beat == "FLAGGED") { val x = o.x + step * at.toFloat(); val y = o.y; drawLine(t.ink, Offset(x, y + 4.dp.toPx()), Offset(x, y - 58.dp.toPx()), 3.dp.toPx(), StrokeCap.Round); path.rewind(); path.moveTo(x, y - 58.dp.toPx()); path.lineTo(x + 24.dp.toPx(), y - 49.dp.toPx()); path.lineTo(x, y - 40.dp.toPx()); path.close(); drawPath(path, Hue.pink); if (beat == "FLAG") ringOn(Offset(x, y), 13f, Hue.map.glow); if (beat == "FLAGGED") { val r = o.x + step * (flag * k.toDouble()).toFloat(); drawLine(Hue.good, Offset(r, y - 40.dp.toPx()), Offset(r, y + 14.dp.toPx()), 3.dp.toPx(), StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(12f, 8f))) } } } } }
private val Int.sp18 get() = androidx.compose.ui.unit.TextUnit(toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)
