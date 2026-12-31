package org.navgurukul.geometry.g29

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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// Way 1, the heart of it. A wet umbrella from above: the finger whirls it, and lifting the finger lets the drop go. The moment of lifting IS the touching line.

private enum class L { BET, FIRST, MORE, CARD, SHAPE, ALL, AIM, BACK, FOLD, THROW, CANE, FLAG, HOME, WORDS }
private val WHIRLS = setOf(L.FIRST, L.MORE, L.ALL, L.AIM, L.BACK, L.THROW)
/** How far out the friend stands: where drops land. */
private val FAR = Touch.ring(Touch.FLIGHT)
/** How far round a drop lands from the rib that let it go. */
private val ROUND = acos(1 / FAR) * 180 / PI

@Composable
internal fun LetGoWay(stage: Stage) { var ask by remember { mutableStateOf(false) }
    if (ask) { val q = remember { when { stage.depth <= 1 -> Make.fly(stage.rng, if (stage.rng.nextBoolean()) Task.Kind.DROP else Task.Kind.BALL, false); stage.depth == 2 -> Make.wet(stage.rng, false, 12, false); else -> Make.lean(stage.rng, false, false, false) } }; AskView(stage, q) { stage.done(Keep.letGo(stage.depth)) } }
    else Yard(stage) { ask = true } }

/** A pencil line that belongs to the rib: kept as if the rib were at 0 and turned ↺, and laid beside any throw. */
internal fun laid(line: List<P>, t: Throw): List<P> = line.map { p -> val q = if (t.way > 0) p else P(p.x, -p.y); P.polar(q.len, q.dir + t.a) }
internal fun kept(line: List<P>, t: Throw): List<P> = line.map { p -> val q = P.polar(p.len, p.dir - t.a); if (t.way > 0) q else P(q.x, -q.y) }
internal fun drawnBy(idea: Touch.Idea): List<P> { val t = Throw(0.0, 1); return List(13) { val s = it * Touch.FLIGHT / 12; when (idea) { Touch.Idea.OUT -> t.out(s); Touch.Idea.BEND -> t.bent(s); Touch.Idea.BACK -> Throw(0.0, -1).at(s); else -> t.at(s) } } }
/** Where a paper corner has to start so that it fits between the rib and the path. */
internal fun joint(t: Throw) = if (t.way > 0) t.dir else norm(t.a + 180)
internal val PATHS = listOf(Touch.Idea.OUT to "Straight out, along the rib", Touch.Idea.BEND to "Bending on, round the ring", Touch.Idea.ON to "Straight on, the way it was going", Touch.Idea.BACK to "Straight, but the other way")

@Composable
private fun Yard(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val still = stage.still
    val steps = remember { when { stage.depth <= 1 -> listOf(L.BET, L.FIRST, L.MORE, L.CARD, L.SHAPE, L.ALL); stage.depth == 2 -> listOf(L.AIM, L.BACK, L.CARD, L.FOLD); else -> listOf(L.THROW, L.CANE, L.FLAG, L.HOME, L.WORDS) } }
    var nth by remember { mutableIntStateOf(0) }; val step = steps[nth]; val scene = remember { stage.scene(Life.NATURE, Life.TRAVEL, Life.ART) }; val her = if (scene.girl) "her" else "him"
    val look = remember { stage.pose() }; val start = remember { 15.0 * ((look.tilt * 3).toInt() * 2 + stage.rng.nextInt(24)) }; val first = remember { if (stage.rng.nextBoolean()) 1 else -1 }
    var angle by remember { mutableDoubleStateOf(start) }; var goal by remember { mutableStateOf<Double?>(null) }; var way by remember { mutableIntStateOf(first) }; var held by remember { mutableStateOf(false) }; var gone by remember { mutableDoubleStateOf(0.0) }; var coast by remember { mutableDoubleStateOf(0.0) }
    var line by remember { mutableStateOf<List<P>>(emptyList()) }; var idea by remember { mutableStateOf<Touch.Idea?>(null) }; var stroke by remember { mutableStateOf<List<P>>(emptyList()) }; var note by remember { mutableStateOf<String?>(null) }
    var fly by remember { mutableStateOf<Throw?>(null) }; var s by remember { mutableDoubleStateOf(0.0) }; var good by remember { mutableStateOf(listOf<Throw>()) }; var lost by remember { mutableStateOf(listOf<Throw>()) }
    var fitted by remember { mutableStateOf(setOf<Int>()) }; var card by remember { mutableStateOf<Offset?>(null) }; var shape by remember { mutableIntStateOf(-1) }; var all by remember { mutableStateOf<Throw?>(null) }; var fold by remember { mutableDoubleStateOf(0.0) }; var foldTo by remember { mutableDoubleStateOf(0.0) }
    // She stands where taps of 15° can reach her, for both ways round.
    val friend = remember { norm(start + first * (15.0 * (5 + stage.rng.nextInt(4)) + ROUND)) }
    var lean by remember { mutableDoubleStateOf(0.0) }; var leanTo by remember { mutableStateOf<Double?>(null) }; var seen by remember { mutableStateOf(listOf<Int>()) }; var flag by remember { mutableIntStateOf(0) }; var tried by remember { mutableStateOf(false) }; var named by remember { mutableIntStateOf(0) }
    val want = if (step == L.BACK) -first else if (step == L.AIM) first else 0; val aim = step == L.AIM || step == L.BACK

    fun land(t: Throw) { fly = null; val at = t.at(Touch.FLIGHT); sound.pop()
        if (aim) { val off = swing(friend, at.dir) * t.way; if (t.way != want) { lost = (lost + t).takeLast(2); note = "That was ${sign(t.way)}. Whirl it ${sign(want)} this time." } else if (abs(off) < 0.5) { good = good + t; lost = emptyList(); note = null; sound.good(); buzz() }
            else { lost = (lost + t).takeLast(2); note = if (abs(swing(friend, t.a)) < 22) "The r'rib' pointed at $her, and the drop went p'past'. Let go earlier." else if (off > 0) "It landed too far round. Let go 'earlier'." else "It landed too soon. Let go a little 'later'." } }
        else if (step == L.ALL) { sound.good(); buzz() } else if (good.any { abs(swing(it.a, t.a)) < 30 }) { lost = listOf(t); note = "Almost the same place. Let go somewhere 'else'." } else { good = good + t; lost = emptyList(); note = null } }
    fun ready() = step in WHIRLS && fly == null && !(step == L.FIRST && good.isNotEmpty() || step == L.MORE && good.size >= 3 || step == L.ALL && all != null || step == L.THROW && good.isNotEmpty() || aim && good.any { it.way == want })
    fun turn(by: Double) { if (by == 0.0) return; angle += by; gone += abs(by); if (abs(by) > 0.02) way = if (by > 0) 1 else -1 }
    fun release() { goal?.let { angle = it }; goal = null; if (!ready()) return; if (gone < 14) { note = "It needs a whirl first. Pull the knob 'round'."; return }; gone = 0.0; var t = Throw(norm(angle), way)
        if (aim && t.way == want) { val off = swing(friend, t.at(Touch.FLIGHT).dir); if (abs(off) <= 8) { t = Throw(norm(t.a - off), t.way); angle -= off } }
        note = null; coast = if (still) 0.0 else 150.0 * way; fly = t; if (step == L.ALL) all = t; s = 0.0; if (still) { s = Touch.FLIGHT; land(t) } else awake.stir() }
    fun nudge(w: Int) { if (!ready()) return; coast = 0.0; val to = (goal ?: angle) + 15.0 * w; way = w; gone += 15; note = null; if (still) angle = to else { goal = to; awake.stir() } }
    fun leanBy(x: Double) { lean = x.coerceIn(-70.0, 70.0) }
    fun saw() { val n = abs(lean).roundToInt(); if (step == L.CANE && n >= 5 && seen.none { abs(it - n) < 5 } && seen.size < 3) { seen = seen + n; sound.pop() }; if (step == L.HOME && abs(lean) < 0.01 && !tried) { tried = true; buzz(); sound.good() } }
    val t by rememberFrames(!still, awake) { dt -> val g = goal; if (g != null) { val n = angle + (g - angle) * (1 - exp(-12.0 * dt)); angle = if (abs(g - n) < 0.2) { goal = null; g } else n; awake.stir() } else if (!held && abs(coast) > 3) { angle += coast * dt; coast *= exp(-1.5 * dt); awake.stir() }
        fly?.let { f -> s += dt * Touch.FLIGHT / 0.95; awake.stir(); if (s >= Touch.FLIGHT) { s = Touch.FLIGHT; land(f) } }
        if (foldTo > fold && !held) { fold = min(foldTo, fold + dt * 1.1); awake.stir(); if (fold >= 1) sound.good() }
        leanTo?.let { g2 -> val n = lean + (g2 - lean) * (1 - exp(-6.0 * dt)); if (abs(g2 - n) < 0.25) { lean = g2; leanTo = null; if (step == L.FLAG) tried = true; saw() } else lean = n; awake.stir() } }
    fun goLean(x: Double) { if (still) { lean = x; if (step == L.FLAG) tried = true; saw() } else { leanTo = x; awake.stir() } }
    fun fit(i: Int) { if (i !in fitted) { fitted = fitted + i; buzz(); if (fitted.size == good.size) sound.good() else sound.pop() }; card = null }

    val ask = remember(seen) { listOf(35, 25, 40, 30).first { x -> seen.none { it == x } } }
    val ended = when (step) { L.BET -> idea != null; L.FIRST, L.THROW -> good.isNotEmpty(); L.MORE -> good.size >= 3; L.CARD -> fitted.size == good.size; L.SHAPE -> shape >= 0; L.ALL -> all != null && fly == null; L.AIM -> good.isNotEmpty(); L.BACK -> good.size >= 2; L.FOLD -> fold >= 1; L.CANE -> seen.size >= 3; L.FLAG -> tried; L.HOME -> tried; L.WORDS -> named >= 3 }
    fun next() { if (nth == steps.lastIndex) { onDone(); return }; nth++; gone = 0.0; coast = 0.0; goal = null; note = null; lost = emptyList(); tried = false; card = null
        if (steps[nth] == L.FLAG) { lean = 0.0; flag = 0 }; if (steps[nth] == L.WORDS) lean = 28.0 }
    fun drew(ps: List<P>) { val at = Throw(norm(angle), way); val i = Touch.read(ps, at) ?: return; idea = i; line = kept(ps, at); sound.pop() }
    val said = when (idea) { Touch.Idea.OUT -> "p'straight out'"; Touch.Idea.BEND -> "p'bending on'"; Touch.Idea.BACK -> "p'backwards'"; Touch.Idea.SLANT -> "at a p'slant'"; else -> "" }
    val words = note ?: when (step) {
        L.BET -> if (idea == null) "${scene.who} spins a wet umbrella ${sign(way)}. This drop lets go: 'draw' its p'path'." else if (stroke.isEmpty() || idea != null) "Your pencil line stays. Now whirl it and see." else ""
        L.FIRST -> if (fly != null) "It is p'free'…" else if (!ended) "Pull the knob round. 'Lift your finger' to let the drop go." else if (idea == Touch.Idea.ON) "As you drew it: p'dead straight', the way the rim was going." else "You drew it $said. It went p'dead straight', the way the rim was going."
        L.MORE -> if (!ended) "Let ${if (good.size == 1) "two more" else "one more"} go, from other places." else "Three drops, three p'paths'. Is anything the 'same' each time?"
        L.CARD -> if (!ended) (if (fitted.isEmpty()) "Here is a q'paper corner'. Does it fit between r'rib' and p'path'?" else "It fits! Try ${if (good.size - fitted.size > 1) "the others" else "the other one"}, too.") else if (step == L.CARD && good.size == 2) "Both times the p'path' is q'square' to the r'rib' that held it." else "Every time! The p'path' is q'square' to the r'rib' that held it."
        L.SHAPE -> "Now a drop on 'every' rib. If all let go at once, what do they make?"
        L.ALL -> if (fly != null) "All of them, at once…" else if (!ended) "Whirl it, and let them 'all' go." else if (shape == 1) "A 'ring', as you said! None flew 'outwards', yet all got equally far." else "Not a ${if (shape == 0) "star" else "scatter"}: a 'ring'! None flew 'outwards', yet all got equally far."
        L.AIM -> if (fly != null) "It is p'free'…" else if (!ended) "${scene.who} wants a splash. Whirl it ${sign(want)} and let go to 'hit $her'." else "Splash! And the r'rib' did not point at $her at all."
        L.BACK -> if (fly != null) "It is p'free'…" else if (!ended) "Now wet $her again, spinning the 'other way', ${sign(want)}." else "'Two' ribs can wet $her: one for each way round."
        L.FOLD -> if (!ended) (if (fold > 0) "Go on, right over." else "Fold the yard along the line from ${scene.who} to the middle.") else "One lies on the other. Both ways to the rim are p'equally long'."
        L.THROW -> if (fly != null) "It is p'free'…" else if (!ended) "Whirl the umbrella and let go. Look only at the p'wet line'." else "The p'wet line' just touches the ring. Now lay a 'cane' on it."
        L.CANE -> if (!ended) (if (seen.isEmpty()) "'Lean' the cane at T. Where does it come out of the ring?" else "Lean ${seen.last()}°: it comes out ${2 * seen.last()}° round. Try 'another' lean.") else "Look at the pairs. What does the lean do to the 'piece of ring'?"
        L.FLAG -> if (!tried) "Say it leans $ask°. How far round will it come out? 'Plant your flag'." else if (abs(flag - 2 * ask) <= 5) "Right at your flag! It comes out at ${2 * ask}°, 'twice' the lean." else "Your flag says $flag°. It comes out at ${2 * ask}°, 'twice' the lean."
        L.HOME -> if (!tried) "Now bring the cane back, until the two beads are 'one'." else "One bead, no lean, and a q'square corner' at the rib."
        L.WORDS -> when (named) { 0 -> "A line that meets the ring once and stays outside is a 'tangent'. Tap it."; 1 -> "Where it touches is the 'point of contact'. Tap it."; 2 -> "The piece of a line inside the ring is a 'chord'. Tap it."; else -> "'Tangent' and 'chord': the lean between them is half of the arc." } }

    Place(words, { Stones() }, high = 134, pad = { when {
        step == L.BET -> { Reach { for ((i, says) in PATHS) Pick("", on = idea == i, says = says, icon = pathIcon(Throw(norm(angle), way), i), wide = 46) { idea = i; line = drawnBy(i); sound.pop() } }; Go("Whirl and see", ended) { next() } }
        step in WHIRLS -> { Reach { Pick("", says = "Turn a little, anticlockwise", enabled = ready(), icon = spinIcon(1)) { nudge(1) }; Pick("Let go", enabled = ready()) { release() }; Pick("", says = "Turn a little, clockwise", enabled = ready(), icon = spinIcon(-1)) { nudge(-1) } }; Go("Go on", ended) { next() } }
        step == L.CARD -> { if (!ended) Pick("Lay the paper there") { good.indices.firstOrNull { it !in fitted }?.let(::fit) } else Reach { Sum("rib ⟂ path", 21, true) }; Go("Go on", ended) { next() } }
        step == L.SHAPE -> { Reach { for ((i, n) in listOf("A star", "A ring", "A scatter").withIndex()) Pick(n, on = shape == i, icon = shapeIcon(i)) { shape = i; sound.pop() } }; Go("Let them go", ended) { next() } }
        step == L.FOLD -> { if (!ended) Pick("Fold it over") { foldTo = min(1.0, max(fold, foldTo) + 0.5); if (still) { fold = foldTo; if (fold >= 1) sound.good() } else awake.stir() } else Reach { Sum("XA = XB", 21, true) }; Go("Go on", ended) { next() } }
        step == L.CANE -> { Reach { if (!ended) { Pick("−10°", says = "Lean it 10 degrees less") { goLean(((leanTo ?: lean) - 10).coerceIn(-70.0, 70.0)) }; Pick("+10°", says = "Lean it 10 degrees more") { goLean(((leanTo ?: lean) + 10).coerceIn(-70.0, 70.0)) } }; for (x in seen) Sum("$x° → ${2 * x}°", 17) }; Go("Go on", ended) { next() } }
        step == L.FLAG -> { if (!tried) Reach { Pick("−", says = "Flag 10 degrees back") { flag = max(0, flag - 10); sound.pop() }; Sum(if (flag == 0) "?" else "$flag°", 20); Pick("+", says = "Flag 10 degrees on") { flag = min(150, flag + 10); sound.pop() } } else Reach { Sum("lean = arc ÷ 2", 19, true) }; if (tried) Go("Go on") { next() } else Go("Lean it", flag > 0 && leanTo == null) { goLean(ask.toDouble()) } }
        step == L.HOME -> { if (!tried) Reach { Pick("Lean it back") { goLean(max(0.0, (leanTo ?: lean) - 15)) } } else Reach { Sum("0° → 0°", 19, true) }; Go("Go on", ended) { next() } }
        else -> { if (ended) Reach { Sum("lean = arc ÷ 2", 19, true) }; Go("Go on", ended) { next() } } } }) {
        val size = constraints.box(); val d = k.d; val c = Offset(size.width / 2, size.height / 2); val u = min(size.width, size.height) / 2 / 2.88f; val v = View(c, u); val base = good.firstOrNull()
        val tray = Offset(size.width - 58 * d, size.height - 54 * d); val grip = { a: Double -> c.toward(a, 1.62f * u) }; val knobAt = { l: Double -> base?.let { v.at(it.tip + P.polar(1.75, it.dir + l)) } ?: c }; val bead = { l: Double -> base?.let { v.at(P.polar(1.0, it.a + 2 * l)) } ?: c }
        val x = P.polar(FAR, friend); val pair = if (good.size >= 2) good[0].tip to good[1].tip else null
        fun foldAt(q: Double): P { val (a, _) = pair ?: return P.O; val m = x.unit * (a dot x.unit); return m + (a - m) * cos(PI * q) }
        var last = remember { doubleArrayOf(0.0) }
        Canvas(Modifier.fillMaxSize().testTag("yard").wakes(awake).semantics { contentDescription = when { step == L.BET -> "An umbrella from above. The drop is on the gold rib, which points to ${angle.let(::norm).roundToInt()} degrees. It spins ${if (way > 0) "anticlockwise" else "clockwise"}"; step == L.CANE || step == L.FLAG || step == L.HOME -> "A cane through T on the rim, leaning ${abs(lean).roundToInt()} degrees"; else -> "An umbrella from above, its gold rib at ${norm(angle).roundToInt()} degrees. ${good.size} wet lines on the stones" + if (aim) ". ${scene.who} stands at ${friend.roundToInt()} degrees; it should spin ${if (want > 0) "anticlockwise" else "clockwise"}" else "" } }
            .fingerFor(step, onDown = { q -> when (step) { L.BET -> { stroke = listOf(v.back(q)); true }
                    in WHIRLS -> { val far = (q - c).getDistance(); if (ready() && far > 0.3f * u && far < 2.3f * u) { held = true; coast = 0.0; goal = null; gone = 0.0; last[0] = c.dirTo(q); true } else false }
                    L.CARD -> { card = q; !ended }; L.FOLD -> if (!ended && near(q, v.at(foldAt(fold)), 70 * d)) { held = true; true } else false
                    L.CANE, L.HOME -> if (!ended && near(q, knobAt(lean), 60 * d)) { held = true; leanTo = null; true } else false; L.FLAG -> !tried && leanTo == null && abs((q - c).getDistance() - u) < 0.75f * u; else -> false } },
                onMove = { q, _ -> when (step) { L.BET -> stroke = stroke + v.back(q); in WHIRLS -> { val a = c.dirTo(q); if ((q - c).getDistance() > 0.2f * u) turn(swing(last[0], a)); last[0] = a }; L.CARD -> card = q
                    L.FOLD -> { val m = x.unit * (foldAt(0.0) dot x.unit); val arm = foldAt(0.0) - m; val w = (((v.back(q) - m) dot arm) / (arm dot arm)).coerceIn(-1.0, 1.0); fold = max(fold, acos(w) / PI).let { if (it > 0.94) 1.0 else it }; foldTo = fold }
                    L.CANE, L.HOME -> base?.let { b -> val w = Math.round(swing(b.dir, v.at(b.tip).dirTo(q))).toDouble(); leanBy(if (step == L.HOME && abs(w) <= 2) 0.0 else w); if (step == L.HOME) saw() }
                    L.FLAG -> base?.let { b -> flag = (Math.round(swing(b.a, c.dirTo(q)) / 5) * 5).toInt().coerceIn(0, 150) }; else -> Unit } },
                onUp = { q, tapped -> held = false; when (step) { L.BET -> { if (!tapped) drew(stroke + v.back(q)); stroke = emptyList() }; in WHIRLS -> if (!tapped) release(); L.CARD -> { val i = good.indices.filter { it !in fitted }.minByOrNull { (v.at(good[it].tip) - q).getDistance() }; if (i != null && near(v.at(good[i].tip), q, 52 * d)) fit(i); card = null }
                    L.FOLD -> if (tapped) { foldTo = min(1.0, fold + 0.5) } else if (fold >= 1) sound.good(); L.CANE -> saw(); L.FLAG -> { base?.let { b -> flag = (Math.round(swing(b.a, c.dirTo(q)) / 5) * 5).toInt().coerceIn(0, 150) }; sound.pop() }; else -> Unit } })) {
            val time = t; val quiet = still || awake.asleep; val cane = step == L.CANE || step == L.FLAG || step == L.HOME || step == L.WORDS
            if (aim || step == L.FOLD || step == L.CARD && stage.depth == 2) { person(k, v.at(x), 14 * d, who("", scene.girl), friend + 180, if (good.isNotEmpty() && fly == null) 1f else 0f) }
            for (f in lost) { print(k, c, v.at(f.tip), 0.25f); wet(k, v.at(f.tip), v.at(f.at(Touch.FLIGHT)), 0.3f, 1f) }
            if (step != L.SHAPE && step != L.ALL) for (f in good) wet(k, v.at(f.tip), v.at(f.at(Touch.FLIGHT)), if (cane) 0.75f else 1f, if (aim || step == L.FOLD || cane || stage.depth == 2) 0f else 1f)
            if (idea != null && line.isNotEmpty() && (step == L.BET || step == L.FIRST)) { val on = fly ?: good.firstOrNull() ?: Throw(norm(angle), way); pencil(k, laid(line, on).map(v::at)) }; if (stroke.size > 1) pencil(k, stroke.map(v::at))
            all?.let { a -> val far = v.px(Touch.ring(s)); drawCircle(Hue.path.copy(alpha = 0.10f), far, c); for (i in 0..7) { val one = Throw(a.a + 45 * i, a.way); rod(k, v.at(one.tip), v.at(one.at(s)), Hue.path.copy(alpha = 0.35f), 3f) }; drawCircle(Hue.pathDark, far, c, style = if (fly == null) k.flat(3f) else k.dashed(2.4f)) }
            umbrella(k, c, u, if (cane && base != null) base.a else angle)
            if (step != L.SHAPE && step != L.ALL) for ((i, f) in good.withIndex()) { print(k, c, v.at(f.tip)); if (i in fitted && step == L.CARD) paper(k, v.at(f.tip), joint(f), 30f) else if (i in fitted) corner(k, v.at(f.tip), joint(f), 90.0, Hue.square, 24f) }
            all?.let { a -> for (i in 0..7) { val one = Throw(a.a + 45 * i, a.way); if (fly == null) splash(k, v.at(one.at(s)), 0.8f) else drop(k, v.at(one.at(s)), 6f) } }
            if (step in WHIRLS || step == L.BET || step == L.SHAPE) { val g = grip(angle); if (step != L.SHAPE && (step == L.BET || ready())) { rod(k, c.toward(angle, u + 4 * d), g, Color.White.copy(alpha = 0.9f), 5f); rod(k, c.toward(angle, u + 4 * d), g, Hue.ink.copy(alpha = 0.55f), 2f) }
                if (step in WHIRLS && ready()) knob(k, g, held, time, quiet); if (fly == null && (ready() || step == L.BET || step == L.SHAPE)) { if (step == L.SHAPE || step == L.ALL) for (i in 0..7) drop(k, c.toward(angle + 45 * i, u), 6f) else drop(k, c.toward(angle, u), 8f) }
                if (step == L.BET && idea == null) around(k, c, u * 0.62f, angle + way * 26, way, Color.White) else if (want != 0 && ready() && !held) around(k, c, u * 0.62f, angle + want * 26, want, Color.White) }
            fly?.let { f -> if (step != L.ALL) { print(k, c, v.at(f.tip)); wet(k, v.at(f.tip), v.at(f.at(s))); drop(k, v.at(f.at(s)), 8f) } }
            if (step == L.CARD) { val at = card; if (!ended) { if (at != null) paper(k, at, good.indices.filter { it !in fitted }.minByOrNull { (v.at(good[it].tip) - at).getDistance() }?.let { joint(good[it]) } ?: 0.0, 38f, up = true) else { drawCircle(Color.White.copy(alpha = 0.5f + 0.2f * pulse(time, quiet)), 38 * d, tray); paper(k, tray + Offset(-17 * d, 17 * d), 0.0, 34f, up = true) } } }
            if (step == L.FOLD && pair != null) { val a = v.at(foldAt(fold)); val o = c; val e = v.at(x); val p = k.path; p.rewind(); p.moveTo(o.x, o.y); p.lineTo(a.x, a.y); p.lineTo(e.x, e.y); p.close(); drawPath(p, (if (fold > 0.5) Color(0xFFE8F1FA) else Color(0xFFFFFDF2)).copy(alpha = 0.72f)); rod(k, o, e, Hue.ink.copy(alpha = 0.6f), 2f, true); rod(k, o, a, Hue.rib, 4f); rod(k, e, a, Hue.path, 5f)
                rod(k, o, v.at(pair.second), Hue.rib, 4f); corner(k, v.at(pair.second), joint(good[1]), 90.0, Hue.square, 22f); if (!ended) knob(k, a, held, time, quiet, Hue.path); person(k, e, 14 * d, who("", scene.girl), friend + 180, 1f); tag(k, "A", v.at(pair.first * 1.0).toward(good[0].a, 0f) + (v.at(pair.first) - o) * 0.32f, Hue.ribDark, 17f); tag(k, "B", v.at(pair.second) + (v.at(pair.second) - o) * 0.32f, Hue.ribDark, 17f); tag(k, "X", v.at(x * 0.80), Hue.ink, 17f) }
            if (cane && base != null) { val at = v.at(base.tip); val dir = base.dir + lean; rod(k, at.toward(dir + 180, 1.45f * u), at.toward(dir, 2.2f * u), Color(0xFF5B3B1E), 8f); rod(k, at.toward(dir + 180, 1.45f * u), at.toward(dir, 2.2f * u), Color(0xFFC08A4E), 5f)
                val b = bead(lean); val on = abs(lean) > 0.4; if (on) { bow(c, u + 7 * d, base.a, 2 * lean, Hue.cut, k.pen(6f)); rod(k, at, b, Hue.cut, 3.4f) }
                if (step == L.FLAG) { val f = c.toward(base.a + flag, u); val top = c.toward(base.a + flag, u + 34 * d); rod(k, f, top, Hue.ink, 3f); val p = k.path; p.rewind(); p.moveTo(top.x, top.y); val n = c.toward(base.a + flag, u + 20 * d); val m = mix(top, n, 0.5f).toward(base.a + flag - 90, 19 * d); p.lineTo(m.x, m.y); p.lineTo(n.x, n.y); p.close(); drawPath(p, Hue.cloth); if (flag == 0) drawCircle(Hue.cloth.copy(alpha = 0.15f + 0.15f * pulse(time, quiet)), 26 * d, mix(f, top, 0.6f)) }
                if (on && step != L.WORDS) { corner(k, at, if (lean > 0) base.dir else dir, abs(lean), Hue.pathDark, 0.85f * u / d, wash = 0.25f); tag(k, "${abs(lean).roundToInt()}°", at.toward(base.dir + lean / 2, (if (step == L.FLAG) 1.66f else 1.28f) * u), Hue.pathDark, 17f); tag(k, "${(2 * abs(lean)).roundToInt()}°", c.toward(base.a + lean, u + 33 * d), Hue.cut, 17f) }
                if (!on) corner(k, at, joint(base), 90.0, Hue.square, 26f); if (on) { drawCircle(Color.White, 8.5f * d, b); drawCircle(Hue.cut, 6.5f * d, b) }; drawCircle(Color.White, 8.5f * d, at); drawCircle(Hue.square, 6.5f * d, at)
                if (step == L.CANE && !ended || step == L.HOME && !tried) knob(k, knobAt(lean), held, time, quiet, Color(0xFF8A5A2B)); if (step != L.WORDS) tag(k, "T", c.toward(base.a, u - 21 * d), Hue.squareDark, 16f)
                if (step == L.WORDS) { if (named > 0) tag(k, "tangent", at.toward(base.dir, 1.9f * u), Hue.pathDark, 16f); if (named > 1) tag(k, "point of contact", c.toward(base.a, u + 26 * d), Hue.squareDark, 16f); if (named > 2) tag(k, "chord", mix(at, b, 0.55f).toward(base.a + lean + 180, 22 * d), Hue.cut, 16f) } } }
        if (step == L.WORDS && base != null && named < 3) { val at = v.at(base.tip); val spots = listOf("The wet line" to at.toward(base.dir, 1.5f * u), "The place where both lines meet" to at, "The piece of cane inside the ring" to mix(at, bead(lean), 0.62f)); for ((i, x2) in spots.withIndex()) Spot(x2.first, x2.second, enabled = named < 3) { if (i == named) { named++; note = null; if (named == 3) sound.good() else sound.pop() } else { sound.thud(); note = when (i) { 0 -> "That line touches 'once' and stays outside."; 1 -> "That is only one 'place', not a line."; else -> "That piece runs 'inside', from rim to rim." } } } }
        if (step == L.CARD && !ended) for ((i, g) in good.withIndex()) if (i !in fitted) QuietSpot("Rib and path number ${i + 1}", v.at(g.tip)) { fit(i) } } }

private fun shapeIcon(kind: Int): DrawScope.() -> Unit = { val r = size.minDimension; val c = center; val w = r * 0.09f; when (kind) { 0 -> for (i in 0..7) drawLine(Hue.path, c.toward(i * 45.0, r * 0.14f), c.toward(i * 45.0, r * 0.48f), w, StrokeCap.Round); 1 -> { drawCircle(Hue.path, r * 0.4f, c, style = androidx.compose.ui.graphics.drawscope.Stroke(w)); for (i in 0..7) drawCircle(Hue.pathDark, r * 0.08f, c.toward(i * 45.0, r * 0.4f)) }
    else -> for ((a, q) in listOf(10.0 to 0.4f, 70.0 to 0.2f, 130.0 to 0.45f, 170.0 to 0.15f, 215.0 to 0.42f, 280.0 to 0.28f, 330.0 to 0.46f)) drawCircle(Hue.path, r * 0.08f, c.toward(a, r * q)) } }
