package org.navgurukul.geometry.g15

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Awake
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.MathKeys
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.wakes

// "How much mirror do you need?": the phone's own dark screen, then a tailor's shop seen from the side.

private enum class Look2 { GUESS, NEAR, FAR, SLIDE, SHOP, NUMBER, TOLD }
@Composable internal fun BlackGlass(stage: Stage) { val rng = stage.rng; val deep = stage.depth.coerceIn(1, 3); val sounds = LocalSounds.current; val awake = rememberAwake(); val breath = rememberBreath(stage.still, awake)
    val plan = remember { when (deep) { 1 -> listOf(Look2.NEAR, Look2.GUESS, Look2.FAR, Look2.SLIDE, Look2.SHOP); 2 -> listOf(Look2.GUESS, Look2.NEAR, Look2.FAR, Look2.SLIDE, Look2.SHOP, Look2.NUMBER, Look2.TOLD); else -> listOf(Look2.SHOP, Look2.SLIDE, Look2.GUESS, Look2.NEAR, Look2.FAR, Look2.NUMBER, Look2.TOLD) } }
    var at by remember { mutableIntStateOf(0) }; val beat = plan[at]; val t = if (beat <= Look2.FAR) Hue.off else Hue.tailor; val stand = remember { Stand(160.0, 150.0) }; val quest = remember { Make.howMuch(rng, if (deep == 3) HowMuch.What.LOW else HowMuch.What.GLASS) }
    var near by remember { mutableStateOf<String?>(null) }; var far by remember { mutableStateOf<String?>(null) }; var guess by remember { mutableStateOf<String?>(null) }; var gap by remember { mutableIntStateOf(6) }
    var d by remember { mutableDoubleStateOf(60.0) }; var least by remember { mutableDoubleStateOf(60.0) }; var most by remember { mutableDoubleStateOf(60.0) }; var low by remember { mutableDoubleStateOf(100.0) }; var high by remember { mutableDoubleStateOf(130.0) }; var typed by remember { mutableStateOf("") }
    remember { stage.asked() }
    fun next() { if (at < plan.lastIndex) { at++; awake.stir(); stage.asked() } else stage.done(Keepsake("Half your height of glass shows 'all' of you, from near or far.", "glass = height ÷ 2", "160 cm of person, 80 cm of glass.")) }
    fun step(by: Double) { d = (d + by).coerceIn(50.0, FAR); least = min(least, d); most = max(most, d) }
    fun edge(top: Boolean, to: Double) { val v = round(to.coerceIn(0.0, 175.0) / 5) * 5; if (top) high = max(v, low + 10) else low = min(v, high - 10) }
    val dark = near == NONE || far == NONE; val close = abs(FACE.indexOf(near) - FACE.indexOf(far)) < 2; val seen = stand.sees(low, high); val whole = seen.first <= 0.0 && seen.second >= stand.tall; val spare = high - low - stand.need; val told = beat == Look2.TOLD
    val (task, under) = when (beat) {
        Look2.NEAR -> "In this dark 'mirror', put your 'chin' on the lower line." to "One hand away: what is at the upper line?"
        Look2.GUESS -> if (guess == null) "Will 'more' of your face fit between the lines from 'twice' as far away?" to "Your dark screen is a 'mirror'." else "Let's find out." to ""
        Look2.FAR -> if (far == null) "Stretch your arm out, 'chin' on the line. What is at the upper one?" to "" else (if (dark) "The view from the side will show it." else if (near == far) "The 'same', from near and from far!" else if (close) "Nearly the 'same': a face is hard to hold still." else "A face is hard to hold still. The view from the side will show it.") to (if (dark || !close) "" else "$gap cm between the lines show ${gap * 2} cm of you.")
        Look2.SLIDE -> if (most - least < 50) "This 'glass' shows all of her. Does she need more from farther off?" to "" else "Her 'twin' steps back too. The glass is still 'halfway'." to ""
        Look2.SHOP -> if (whole && spare <= 0.5) "All ${num(stand.tall)} cm of her, in only ${num(high - low)} cm of glass: 'half' her height." to "" else (if (deep == 3) "Find the 'smallest' mirror that shows this woman from hair to shoes." else "Now cut the 'smallest' mirror that still shows all of her.") to (if (whole) "She sees all. Some glass is wasted." else "Pull its two edges.")
        Look2.NUMBER -> (if (quest.ask == HowMuch.What.GLASS) "The next customer is ${quest.a} cm tall. How long must the mirror be?" else "How high may the 'lower edge' hang, for her to see her shoes?") to (if (quest.ask == HowMuch.What.GLASS) "" else "Her eyes are ${quest.a} cm above the floor.")
        Look2.TOLD -> tellHowMuch(quest, typed) to "" }
    Place(t, task, under, pad = { when (beat) {
        Look2.NEAR, Look2.FAR -> if (beat == Look2.NEAR || far == null) Line(7) { for (w in FACE + NONE) Card(t, w, size = 16) { if (beat == Look2.NEAR) { near = w; next() } else far = w } } else Go(t, "Why?") { next() }
        Look2.GUESS -> if (guess == null) Line { for (w in listOf("More", "The same", "Less")) Card(t, w) { guess = w; val q = HowMuch(HowMuch.What.BACK, gap, 20, 40); stage.answered(q, when (w) { "More" -> q.bugAnswers.getValue(Bug.BACK); "Less" -> num(gap.toDouble()); else -> q.answer }, w == "The same", guess = 0.33, stage = deep) } } else Go(t, "Look") { next() }
        Look2.SLIDE -> { Line { Key(t, "Away from the glass", Icon.LEFT, d < FAR) { step(10.0) }; Plate(t, "glass ${num(stand.need)} cm"); Key(t, "Nearer to the glass", Icon.RIGHT, d > 50) { step(-10.0) } }; Go(t, "Next", most - least >= 50) { next() } }
        Look2.SHOP -> { val row = @Composable { name: String, keys: @Composable () -> Unit -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { Geo(name, style = sans(16.sp, t.ink, FontWeight.SemiBold)); keys() } }
            Line(14) { row("Top") { Key(t, "Top edge up", Icon.UP) { edge(true, high + 5) }; Key(t, "Top edge down", Icon.DOWN) { edge(true, high - 5) } }; row("Bottom") { Key(t, "Bottom edge up", Icon.UP) { edge(false, low + 5) }; Key(t, "Bottom edge down", Icon.DOWN) { edge(false, low - 5) } } }; Go(t, "Next", whole && spare <= 0.5) { sounds.good(); next() } }
        Look2.NUMBER -> { Line { Typed(t, typed, "cm"); Go(t, "Hang it", typed.isNotEmpty()) { val ok = quest.right(typed); stage.answered(quest, num(typed.toDouble()), ok, stage = deep); if (ok) sounds.good() else sounds.pop(); next() } }; MathKeys(typed, { typed = it }, keys = DIGITS, max = 3) }
        Look2.TOLD -> Go(t, "Keep this") { next() } } }) { s -> val dp = LocalDensity.current.density
        if (beat <= Look2.FAR) { val dpi = LocalContext.current.resources.displayMetrics.ydpi.takeIf { it > 60 } ?: (160 * dp); val cm = dpi / 2.54f; val fit = min(6, ((s.height - 24 * dp) / cm).toInt()).coerceAtLeast(3); LaunchedEffect(fit) { gap = fit }
            Scene("A dark screen with two level lines, about $fit centimetres apart", Seen(beat.name, { Offset.Zero })) { val y = center.y; val h = fit * cm / 2; for (k in listOf(-h, h)) drawLine(Color(0xFF8C939B), Offset(20 * dp, y + k), Offset(size.width - 20 * dp, y + k), 1.5f * dp) } }
        else { val who = if (beat < Look2.NUMBER) stand else if (quest.ask == HowMuch.What.GLASS) Stand(quest.a.toDouble(), quest.a - 10.0) else Stand(quest.a + 10.0, quest.a.toDouble()); val len = typed.toDoubleOrNull() ?: 0.0
            val piece = when (beat) { Look2.SHOP -> low to high; Look2.TOLD -> if (quest.ask == HowMuch.What.GLASS) (if (len >= who.need) who.high - len else who.low) to (if (len >= who.need) who.high else who.low + len) else len to max(who.high, len + 10); Look2.NUMBER -> null; else -> who.low to who.high }
            SideView(s, who, if (beat == Look2.SLIDE) d else 80.0, piece, beat.name, awake, breath.value, edges = beat == Look2.SHOP && !(whole && spare <= 0.5), slides = beat == Look2.SLIDE, numbers = beat != Look2.NUMBER, room = if (beat == Look2.SLIDE) FAR else 80.0, steps = beat == Look2.SLIDE, onEdge = ::edge) { step(it) } } } }
private const val NONE = "too dark here"
private val FACE = listOf("mouth", "nose", "eyes", "forehead")
/** The farthest anyone steps back from the glass, in cm: twice the first 60. */
internal const val FAR = 120.0
internal val DIGITS = listOf("1 2 3 4 5 6", "7 8 9 0 del")

internal fun tellHowMuch(q: HowMuch, typed: String): String { val v = typed.toDoubleOrNull() ?: 0.0; val ok = q.right(typed)
    return when (q.ask) { HowMuch.What.GLASS -> if (ok) "${num(v)} cm: 'half' of ${q.a}. The glass stands halfway to the twin." else if (2 * v < q.a) "${num(v)} cm of glass shows only ${num(2 * v)} cm of someone. 'Half' of ${q.a} is ${q.answer}." else "That shows more than all of them. ${q.answer} cm is enough: 'half' of ${q.a}."
        HowMuch.What.LOW -> if (ok) "Yes: 'halfway' between her eyes and her shoes." else if (2 * v - q.a >= q.a + 10) "That high, she sees nothing of herself. 'Halfway' to her eyes is ${q.answer} cm." else if (v > q.answer.toDouble()) "Then she sees only down to ${num(2 * v - q.a)} cm. 'Halfway' to her eyes is ${q.answer} cm." else "She sees her shoes, but it may hang higher: 'halfway' to her eyes, ${q.answer} cm."
        HowMuch.What.SEEN -> if (ok) "${q.answer} cm: a mirror shows 'twice' its own height." else "The glass is halfway to her twin, so it shows 'twice' its height: ${q.answer} cm."
        HowMuch.What.BACK -> if (ok) "Still ${q.answer} cm: from any distance it shows 'twice' its height." else "The twin steps back too: still 'twice' ${q.a}, so ${q.answer} cm." } }

/** Someone before a mirror on a wall, and the twin behind it. The light from the twin's hair and shoes comes through the glass to the eye. [piece]: the glass, from its lower to its upper edge. [room]: the farthest she will stand; the view is no wider than it must be. [steps]: write how far she and her twin stand. */
@Composable internal fun BoxScope.SideView(s: Size, who: Stand, d: Double, piece: Pair<Double, Double>?, beat: String, awake: Awake, breath: Float, edges: Boolean = false, slides: Boolean = false, numbers: Boolean = true, room: Double = 80.0, steps: Boolean = false, onEdge: (Boolean, Double) -> Unit = { _, _ -> }, onSlide: (Double) -> Unit = {}) { val dp = LocalDensity.current.density; val names = rememberNames(); var top by remember { mutableStateOf(true) }
    // As wide as the two of them and as high as she is; what is left over goes to the wall above her more than to the floor.
    val plot = remember(s, room, who.tall) { val half = room + 34; val low = if (steps) 26.0 else 12.0; val high = who.tall + 22; val more = max(0.0, 2 * half * s.height / s.width - low - high); Plot.fit(Span(P(-half, -low - more * 0.35), P(half, high + more * 0.65)), s, 0f) }; val floor = plot.at(P.O).y; val boards = remember(plot) { Path().apply { var x = -20 * dp; while (x < s.width + 40 * dp) { moveTo(x, floor); lineTo(x - 26 * dp, s.height); x += 44 * dp }; } }
    val sees = piece?.let { who.sees(it.first, it.second) }
    Scene("From the side: a person, a wall with a mirror, and the twin behind it", Seen(beat, plot::at, who, piece), Modifier.strokes(beat, onDown = { o -> val p = plot.back(o); if (edges && piece != null) { val a = (plot.at(P(0.0, piece.second)) - o).getDistance(); val b = (plot.at(P(0.0, piece.first)) - o).getDistance(); top = a < b; min(a, b) < 52 * dp } else slides && p.x < 0 }, onMove = { o, by -> if (edges) onEdge(top, plot.back(o).y) else if (slides) onSlide(-by.x / plot.scale.toDouble()) }).wakes(awake)) { plot.ink.clear(); val x0 = plot.at(P.O).x
        drawRect(Color(0xFF20141F), Offset(x0, 0f), Size(size.width - x0, size.height)); drawRect(Color(0xFF6B4630), Offset(0f, floor), Size(x0, size.height - floor)); clipRect(right = x0) { drawPath(boards, Color(0x40000000), style = Stroke(1.5f * dp)) }; drawRect(Color(0xFF3A2C33), Offset(x0, floor), Size(size.width - x0, size.height - floor)); drawLine(Color(0xFF8A6A7E), Offset(x0, 0f), Offset(x0, floor), 7 * dp)
        shop(plot, who.tall + 34, dp)
        val eye = P(-d + 8, who.eye); val k = plot.scale * 100 * (who.tall / 160).toFloat(); val me = plot.at(P(-d, 0.0)); val it = plot.at(P(d, 0.0))
        put(Things.person, it, k, 180.0, true, Hue.twin, 0.30f)
        if (piece != null && sees != null && sees.second > sees.first) { val a = plot.at(P(d, sees.second)).y; val b = plot.at(P(d, sees.first)).y; clipRect(left = x0, top = a, bottom = b + 1) { put(Things.person, it, k, 180.0, true, Hue.twin, 0.85f) }
            for ((g, h) in listOf(piece.second to sees.second, piece.first to sees.first)) { val clear = abs((2 * g - who.eye) - h) < 0.5; val e = P(0.0, g); if (clear) { side(plot, P(d - 8, h), e, Hue.warm.copy(alpha = 0.8f), 2.dp, dash = true); side(plot, e, eye, Hue.warm, 2.5.dp) } else { val far = eye + (e - eye) * 2.2; side(plot, e, far, Hue.warm.copy(alpha = 0.35f), 1.5.dp, dash = true); side(plot, e, eye, Hue.warm.copy(alpha = 0.5f), 2.dp) } } }
        if (slides) halo(plot.at(P(-d, 80.0)), 32 * dp, Color.White, breath); put(Things.person, me, k)
        val tags = ArrayList<Tag>(); if (piece != null) { mirror(plot, P(0.0, piece.first), P(0.0, piece.second), P(1, 0), wide = 1.4f); if (edges) for (y in listOf(piece.first, piece.second)) { val c = plot.at(P(0.0, y)); halo(c, 15 * dp, Color.White, breath); drawCircle(Color.White, 7 * dp, c) }
            if (numbers) { tags += onSide("${num(piece.second - piece.first)} cm", P(0.0, piece.first), P(0.0, piece.second), away = P(-50, 60), color = Hue.silver, size = 19f); if (edges || beat == "TOLD") { tags += near(num(piece.second), P(0.0, piece.second), 20.0, Hue.silver, 15f); tags += near(num(piece.first), P(0.0, piece.first), -20.0, Hue.silver, 15f) } } }
        val back = P(-d - 26, 0.0); side(plot, back, back + P(0.0, who.tall), Color(0x99FFF1E6), 1.5.dp); for (y in listOf(0.0, who.tall)) side(plot, back + P(-4.0, y), back + P(4.0, y), Color(0x99FFF1E6), 1.5.dp); tags += near("${num(who.tall)} cm", P(-d, who.tall + 5), 90.0, Color(0xFFFFF1E6), 16f, "tall")
        if (steps) for ((from, to, c) in listOf(Triple(-d, -4.0, Hue.warm), Triple(d, 4.0, Hue.twin))) { val y = -9.0; side(plot, P(from, y), P(to, y), c, 1.5.dp); for (x in listOf(from, to)) side(plot, P(x, y - 3), P(x, y + 3), c, 1.5.dp); tags += near("${num(round(d))} cm", P((from + to) / 2, y), -90.0, c, 16f, "far$from") }
        names(plot, names, tags, Color(0xFF3A2838)) } }

/** What a tailor keeps on the wall: a rail with shirts, hung [up] cm above the floor, and its twin behind the glass. Left out when there is no room above the head. */
private fun DrawScope.shop(plot: Plot, up: Double, dp: Float) { val y = plot.at(P(0.0, up + 52)).y; if (y < 6 * dp) return; val k = plot.scale; val x0 = plot.at(P.O).x
    for (way in listOf(-1, 1)) { val a = if (way < 0) 1f else 0.28f; drawLine(Color(0xFFC79A5B), Offset(x0 + way * 14 * k, y), Offset(x0 + way * 104 * k, y), 3 * dp, StrokeCap.Round, alpha = a)
        for ((i, c) in SHIRTS.withIndex()) withTransform({ translate(x0 + way * (30 + 20 * i) * k, y); scale(k * way, k, Offset.Zero) }) { drawPath(SHIRT, if (way < 0) c else Hue.twin, a) } } }
private val SHIRTS = listOf(Color(0xFFE8B04A), Color(0xFF5FA39A), Color(0xFFD9697A), Color(0xFF8E7CC3))
/** A shirt on a hanger, seen a little from the side, in cm. */
private val SHIRT by lazy { Path().apply { moveTo(-1f, 0f); lineTo(1f, 0f); lineTo(1.4f, 6f); lineTo(8f, 10f); lineTo(9.5f, 26f); lineTo(6f, 26.5f); lineTo(6.4f, 46f); lineTo(-6.4f, 46f); lineTo(-6f, 26.5f); lineTo(-9.5f, 26f); lineTo(-8f, 10f); lineTo(-1.4f, 6f); close() } }
