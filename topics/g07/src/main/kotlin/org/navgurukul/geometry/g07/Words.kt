package org.navgurukul.geometry.g07

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.QuietButton
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberTilt
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** The back of a painted truck: planks in loud colours, words in capitals. */
private object Truck { val ground = Color(0xFFFFF2D0); val frame = Color(0xFFF2A71B); val frameDeep = Color(0xFFB86E00); val cream = Color(0xFFFFF7E0); val dark = Color(0xFF35160B); val planks = listOf(Color(0xFFC5302B), Color(0xFF17704A), Color(0xFF22509F), Color(0xFF8A2C74)); val glow = Color(0xFF9A3B00) }

/** Draws a word, turned [deg] about its own middle, or flipped over its level line by [fold] of the way. [u]: pixels in one step. */
private fun DrawScope.word(strokes: List<List<P>>, c: Offset, u: Float, deg: Float, fold: Float, path: Path, ink: Color, rim: Color?) { val k = cos(PI * fold).toFloat(); val s = sin(deg * PI / 180).toFloat(); val d = cos(deg * PI / 180).toFloat()
    path.rewind(); for (st in strokes) st.forEachIndexed { i, p -> val x = p.x.toFloat() * u; val y = -p.y.toFloat() * u * k; val o = c + Offset(x * d - y * s, x * s + y * d); if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }
    if (rim != null) drawPath(path, rim, style = Stroke(u * 0.40f, cap = StrokeCap.Round, join = StrokeJoin.Round)); drawPath(path, ink, style = Stroke(u * 0.24f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }

@Composable private fun Tailgate(words: List<String>, on: Collection<String>, deg: () -> Float, fold: () -> Float, seen: (String) -> Boolean?, modifier: Modifier = Modifier, live: Boolean = true, onTap: (String) -> Unit) { val path = remember { Path() }; val laid = remember(words) { words.map { Letters.word(it) } }; var box by remember { mutableStateOf(IntSize.Zero) }; val n = words.size
    Box(modifier) { Canvas(Modifier.matchParentSize().onSizeChanged { box = it }.testTag("tailgate").semantics { contentDescription = "Painted planks: ${words.joinToString(", ")}" }) { drawRoundRect(Truck.frame, cornerRadius = CornerRadius(14 * density)); drawRoundRect(Truck.frameDeep, Offset(4 * density, 4 * density), Size(size.width - 8 * density, size.height - 8 * density), CornerRadius(11 * density), style = Stroke(1.6f * density))
            val e = 11 * density; val h = (size.height - 2 * e) / n; val spin = deg(); val t = fold()
            for (i in 0 until n) { val r = Rect(e, e + h * i + 3 * density, size.width - e, e + h * (i + 1) - 3 * density); val base = Truck.planks[i % 4]; drawRoundRect(base, r.topLeft, r.size, CornerRadius(8 * density)); drawRoundRect(Truck.cream.copy(alpha = 0.75f), r.topLeft + Offset(4 * density, 4 * density), Size(r.width - 8 * density, r.height - 8 * density), CornerRadius(6 * density), style = Stroke(1.6f * density))
                val w = words[i]; val chosen = w in on; val c = Offset(r.center.x - 14 * density, r.center.y); val long = laid[i].flatten().maxOf { abs(it.x) } * 2; val u = min((r.height - 20 * density) / 1.75f, ((r.width - 112 * density) / long).toFloat())
                if (spin > 0.5f || t > 0.01f) word(laid[i], c, u, 0f, 0f, path, Truck.cream.copy(alpha = 0.22f), null) // where it stood
                if (t > 0.001f) drawLine(Truck.cream.copy(alpha = 0.8f), Offset(r.left + 12 * density, c.y), Offset(r.right - 52 * density, c.y), 1.4f * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5 * density, 5 * density)))
                val turning = 1 - 0.5f * sin(spin / 180 * PI).toFloat(); word(laid[i], c, u * turning, spin, t, path, Truck.cream, Truck.dark.copy(alpha = 0.55f)) // smaller on the way, so that no word runs into the next
                // The learner's bet, and then what came of it.
                val got = seen(w); val o = Offset(r.right - 26 * density, r.center.y); drawCircle(if (chosen) Truck.cream else Truck.dark.copy(alpha = 0.25f), 14 * density, o); drawCircle(Truck.cream, 14 * density, o, style = Stroke(1.8f * density)); if (got == true) tickMark(o, 9 * density, if (chosen) Truck.dark else Truck.cream) else if (got == false) crossMark(o, 8 * density, if (chosen) Truck.planks[0] else Truck.cream) else if (chosen) drawCircle(Truck.dark, 6 * density, o) } }
        if (live) Column(Modifier.matchParentSize().padding(11.dp)) { for (w in words) Box(Modifier.fillMaxWidth().weight(1f).semantics { contentDescription = "plank $w" + if (w in on) ", chosen" else "" }.clickable(remember { MutableInteractionSource() }, null) { onTap(w) }) } } }

/** Four planks and a bet on each, then every word turns (or flips over its level line) at once. A phone that is really turned round does it too. */
@Composable internal fun WordAsk(stage: Stage, p: WordBet, button: String, after: () -> Unit) { val on = remember(p) { mutableStateListOf<String>() }; var done by remember(p) { mutableStateOf(false) }; var byPhone by remember(p) { mutableStateOf(false) }; val t = remember(p) { Animatable(0f) }; val still = LocalStill.current; val sound = LocalSounds.current; val scope = rememberCoroutineScope(); val tilt = rememberTilt()
    fun show() { scope.launch { if (still) t.snapTo(1f) else { t.snapTo(0f); t.animateTo(1f, tween(1500)) } } }
    fun hand() { if (done) return; done = true; val g = p.write(on); if (g == p.answer) sound.good() else sound.thud(); stage.answered(p, g, guess = 1.0 / 16, stage = 2, turned = if (p.level) null else 180.0) }
    val round by remember { derivedStateOf { (tilt.value?.turn ?: 0.0).let { abs(it) > 150 } } }; val turned = round && !p.level && !stage.moving
    LaunchedEffect(turned) { if (turned && on.isNotEmpty() && !done) { byPhone = true; hand() } }
    val there by remember(p) { derivedStateOf { t.value > 0.99f } }; val end = done && (byPhone || there); val miss = p.stay.firstOrNull { it !in on }; val extra = on.firstOrNull { it !in p.stay }; val both = remember(p) { p.words.firstOrNull { Letters.survives(it, Letters.HALF) && Letters.survives(it, Letters.LEVEL) } }
    val say = when { !done && p.level -> "Which words stay the same, folded over their 'level line'?"; !done -> "Which words read the same 'upside down'?"; !end -> if (p.level) "Down they fold." else "Round they go."; p.stay.isEmpty() -> "Not one of them."; p.stay.size == 1 -> "'${p.stay[0]}' stays the same."; else -> "'${p.stay.dropLast(1).joinToString("', '")}' and '${p.stay.last()}' stay the same." }
    val under = when { !done -> if (on.isEmpty()) "Tap the ones you would bet on." else if (p.level || stage.moving) "" else "Turn your phone over, or tap below."; !end -> ""; p.level && extra != null -> if (Letters.survives(extra, Letters.HALF)) "$extra turns onto itself, but it does not fold." else if (Letters.survives(extra, Letters.UP)) "$extra has an upright fold, not a level one." else "$extra does not fold onto itself."; p.level && both != null -> "$both does both: it folds, and it turns."; !p.level && extra != null && Letters.turned(extra) != null -> "$extra becomes ${Letters.turned(extra)}."; !p.level && extra != null && (Letters.survives(extra, Letters.LEVEL) || Letters.survives(extra, Letters.UP)) -> "$extra folds, but a 'half turn' spoils it."; !p.level && extra != null -> "$extra looks different upside down."; miss != null -> "$miss does it too: follow each letter."; else -> "That is 'turn symmetry of order 2'.".takeIf { !p.level } ?: "The top half matches the bottom half." }
    TruckRoom(say, under, pad = { if (done) { if (byPhone && !turned) QuietButton("Half turn", { show() }); MainButton(button, after, enabled = end) } else MainButton(if (p.level) "Fold them" else "Half turn", { hand(); show() }, enabled = on.isNotEmpty()) }) {
        Tailgate(p.words, on, { if (p.level) 0f else 180f * t.value }, { if (p.level) t.value else 0f }, { w -> if (!end) null else w in p.stay }, Modifier.fillMaxWidth().tall(350), live = !done) { w -> if (!on.remove(w)) on += w } } }
@Composable private fun TruckRoom(say: String, under: String, hands: Dp = mainHigh(), pad: @Composable ColumnScope.() -> Unit, content: @Composable () -> Unit) = Table(say, under, Truck.ground, glow = Truck.glow, hands = hands, pad = pad, content = content)

/** "Words that survive": bet, turn the phone, then paint a word of your own that a half turn cannot change. Whoever comes back finds half a word, and has to finish it. */
@Composable internal fun UpsideWords(stage: Stage) { var at by remember { mutableIntStateOf(0) }; val used = remember { mutableStateListOf<String>() }; val deep = stage.depth > 1
    val first = remember { WordBet(listOf("SWIMS", "MOM", "NOON", "DICE").shuffled(stage.rng)) }; val folds = remember { WordBet(listOf("HOH", "KID", "SIS", "TOOT").shuffled(stage.rng), level = true) }; val half = remember { HalfWord(HalfWord.ALL.random(stage.rng)) }
    LaunchedEffect(at) { if (at < 2) stage.asked() }
    key(at) { when (at) { 0 -> if (deep) PaintWord(stage, half, "Next") { used += half.answer; at = 1 } else WordAsk(stage, first, "Next") { used += first.words; at = 2 }; 1 -> WordAsk(stage, folds, "Next") { used += folds.words; at = 2 }; 2 -> PaintWord(stage, null, "One last bet") { at = 3 }
        else -> { val p = remember { WordBet.deal(stage.rng, used.toSet()) }; Question(stage, p, "Keep this") { stage.done(Keepsake("A half turn can leave a thing the same even when no 'fold' does.", "half turn = 180°", if (deep) "${half.answer} reads the same upside down: each letter turns, too." else "NOON and SWIMS read the same upside down.")) } } } } }

private const val KEYS = "HINOSXZMW"
/** How wide an open place for one letter is, with the gap before it. */
private const val SLOT = 1.37
/** Letters laid one after another. The line below shows what the plank would say upside down, as it grows. */
@Composable private fun PaintWord(stage: Stage, p: HalfWord?, button: String, after: () -> Unit) { val given = p?.given ?: ""; val most = p?.size ?: 7; var told by remember { mutableStateOf(false) }; var w by remember { mutableStateOf(given) }; val t = remember { Animatable(0f) }; val scope = rememberCoroutineScope(); val still = LocalStill.current; val sound = LocalSounds.current; var tried by remember { mutableStateOf(false) }; val ok = remember(w) { w.length >= 3 && Letters.survives(w, Letters.HALF) }; val up by remember { derivedStateOf { t.value > 0.99f } }; val flat by remember { derivedStateOf { t.value == 0f } }; val won = tried && ok && up; val path = remember { Path() }; val ink = remember(w) { Letters.word(w) }
    fun to(v: Float) { scope.launch { if (still) t.snapTo(v) else t.animateTo(v, tween(if (v > 0) 1300 else 250)); if (v > 0) { if (ok) sound.good() else sound.thud() } } }
    val turned = remember(w) { Letters.turned(w) }
    val hint = if (p != null && tried && up && !ok) p.hint(w) else null
    TruckRoom(if (won) (if (p == null) "'$w' reads the same: your own word survives." else "'$w' reads the same 'upside down'.") else if (tried && up) "Upside down it says '$turned'." + (if (hint == null) " Change a letter." else "") else if (p == null) "Now paint your own word that a 'half turn' leaves the same." else "Finish the word, so that it reads the same 'upside down'.", if (won) "The last letter is the first one, turned." else if (hint != null) "Turned round, ${hint.first} " + (if ("${hint.first}" == hint.second) "stays ${hint.second}." else "becomes ${hint.second}.") else if (tried && up) "" else if (p != null) "It may mean nothing." else if (w.length < 3) "Three letters or more; it may mean nothing." else "", pad = {
        if (won) MainButton(button, after) else Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { QuietButton("Rub out", { if (w.length > given.length) { w = w.dropLast(1); to(0f) } }); MainButton("Half turn", { tried = true; if (p != null && !told) { told = true; stage.answered(p, w, guess = 0.02, stage = 2, turned = 180.0) }; to(1f) }, enabled = (if (p == null) w.length >= 3 else w.length == most) && flat) } }) {
        Canvas(Modifier.fillMaxWidth().tall(190).testTag("plank").semantics { contentDescription = "Your plank says $w" }) { drawRoundRect(Truck.frame, cornerRadius = CornerRadius(14 * density)); val e = 11 * density; drawRoundRect(Truck.planks[2], Offset(e, e), Size(size.width - 2 * e, size.height - 2 * e), CornerRadius(8 * density)); drawRoundRect(Truck.cream.copy(alpha = 0.75f), Offset(e + 5 * density, e + 5 * density), Size(size.width - 2 * e - 10 * density, size.height - 2 * e - 10 * density), CornerRadius(6 * density), style = Stroke(1.8f * density))
            if (w.isNotEmpty()) { val open = if (p == null) 0 else most - w.length; val long = ink.flatten().maxOf { abs(it.x) } * 2 + open * SLOT; val u = min((size.height - 70 * density) / 1.75f, ((size.width - 74 * density) / long).toFloat()); val center = center - Offset((open * SLOT / 2 * u).toFloat(), 0f)
                for (i in 0 until open) { val x = this.center.x + ((long / 2 - (open - i) * SLOT) * u).toFloat(); drawRoundRect(Truck.cream.copy(alpha = 0.8f), Offset(x + 0.42f * u, center.y - 0.78f * u), Size(0.95f * u, 1.56f * u), CornerRadius(7 * density), style = Stroke(2 * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6 * density, 6 * density)))) }
                if (t.value > 0f) word(ink, center, u, 0f, 0f, path, Truck.cream.copy(alpha = 0.22f), null); word(ink, center, u, 180f * t.value, 0f, path, Truck.cream, Truck.dark.copy(alpha = 0.55f)) }
            else for (i in -1..1) drawRoundRect(Truck.cream.copy(alpha = 0.7f), center + Offset((i * 62 - 23) * density, -34 * density), Size(46 * density, 68 * density), CornerRadius(8 * density), style = Stroke(2 * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6 * density, 6 * density)))) }
        for (row in listOf(KEYS.take(5), KEYS.drop(5))) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) { for (c in row) Press({ if (!won && w.length < most) { w += c; tried = false; to(0f) } }, Modifier.size(58.dp).semantics { contentDescription = "letter $c" }, color = Truck.cream, shape = RoundedCornerShape(12.dp), border = Truck.frameDeep, borderWidth = 1.6.dp) { val path2 = remember { Path() }; Canvas(Modifier.size(38.dp)) { word(listOf(Letters.pens.getValue(c)).flatten(), center, size.height / 1.85f, 0f, 0f, path2, Truck.dark, null) } } } } }
