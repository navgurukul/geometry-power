package org.navgurukul.geometry.g02

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.roundToInt
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans

/** A small theatre: dark red curtains, a honey floor, a dancer in green and gold. */
private object House { val ground = Brush.verticalGradient(listOf(Color(0xFF4A1526), Color(0xFF270A14))); val floor = Color(0xFFDFA257); val board = Color(0xFFC98A41); val film = Color(0xFF14090D); val frame = Color(0xFFF7E7C8); val skirt = Color(0xFF14866A); val pleat = Color(0xFF0C6650); val gold = Color(0xFFFFCB4D); val ribbon = Color(0xFFE0246A) }

/** One path for all pleats of all skirts, filled anew for each. */
private val PLEATS = Path()
/** The dancer from above, pointing in direction [dir]. Her skirt opens and trails as she spins: [swirl] is 0 at rest, about 1 at full speed, below 0 the other way. */
private fun DrawScope.dancer(at: Offset, dir: Double, u: Float, swirl: Float = 0f, alpha: Float = 1f) { fun Color.a() = copy(alpha = this.alpha * alpha)
    val r = 27 * u * (1 + 0.38f * abs(swirl).coerceAtMost(1.2f)); drawCircle(Color(0x40000000).a(), r, at + Offset(0f, 3 * u)); drawCircle(House.skirt.a(), r, at)
    PLEATS.rewind(); for (i in 0 until 12) { val d = dir + i * 30; val m = at + ray(d - swirl * 14) * r * 0.62f; val e = at + ray(d - swirl * 34) * r; PLEATS.moveTo(at.x, at.y); PLEATS.quadraticTo(m.x, m.y, e.x, e.y) }
    drawPath(PLEATS, House.pleat.a(), style = Stroke(1.8f * u))
    drawCircle(House.gold.a(), r - 1.5f * u, at, style = Stroke(2.6f * u))
    drawLine(House.skirt.a(), at, at + ray(dir) * 13f * u, 9 * u, StrokeCap.Round); drawLine(Hue.skin.a(), at + ray(dir) * 14f * u, at + ray(dir) * 37f * u, 5.5f * u, StrokeCap.Round)
    drawLine(Hue.skin.a(), at + ray(dir + 180) * 10f * u, at + ray(dir + 205) * 22f * u, 5.5f * u, StrokeCap.Round)
    drawCircle(Hue.skin.a(), 8.5f * u, at + ray(dir) * 2.5f * u); drawCircle(Hue.hair.a(), 9f * u, at + ray(dir + 180) * 1f * u); drawCircle(Hue.hair.a(), 5f * u, at + ray(dir + 180) * 10f * u); drawCircle(House.gold.a(), 2f * u, at + ray(dir + 180) * 10f * u); drawCircle(Hue.skin.a(), 2.2f * u, at + ray(dir) * 11f * u) }

/** Eight pictures of a film. Only the ends are there until [full] grows from 0 to 1; then the others come in one by one. */
private fun DrawScope.strip(top: Offset, w: Float, s: Double, turn: Double, full: Float, lit: Int = -1) { val h = w / 8 * 1.34f; val f = w / 8
    drawRoundRect(House.film, top - Offset(6.dp.toPx(), 0f), Size(w + 12.dp.toPx(), h), CornerRadius(4.dp.toPx())); val hole = f * 0.1f
    for (i in 0 until 24) for (y in listOf(hole * 0.7f, h - hole * 1.7f)) drawRect(House.frame.copy(alpha = 0.5f), Offset(top.x + (i + 0.33f) * w / 24, top.y + y), Size(w / 72, hole))
    for (i in 0..7) { val o = top + Offset(i * f + f * 0.05f, h * 0.17f); val b = Size(f * 0.9f, h * 0.66f); val a = if (i == 0 || i == 7) 1f else ramp(full, (i - 1) / 6f, i / 6f)
        drawRect(if (a > 0) House.floor.copy(alpha = 0.25f + 0.75f * a) else Color(0xFF2C171D), o, b); if (a < 0.5f && i in 1..6) { val m = o + Offset(b.width / 2, b.height / 2); drawCircle(House.frame.copy(alpha = 0.25f), 1.6.dp.toPx(), m) }
        if (a > 0) clipRect(o.x, o.y, o.x + b.width, o.y + b.height) { dancer(o + Offset(b.width / 2, b.height / 2), s + turn * i / 7, f / 88f, 0f, a) }
        if (i == lit || lit < 0 && (i == 0 || i == 7) && full == 0f) drawRect(House.gold, o, b, style = Stroke(2.dp.toPx())) } }
private fun stripHigh(w: Float) = w / 8 * 1.34f

private enum class Reel { DANCE, WIND, PLAY, CAPTION, NEXT, MANY, END }
/** What a caption would look like, danced. */
private fun danced(left: Boolean, rounds: Int, n: Name, short: Int) = (if (left) 1 else -1) * (rounds * 360 + when (n) { Name.RIGHT -> 90; Name.ACUTE -> if (short < 90) short else 45; Name.OBTUSE -> if (short in 91..179) short else 135; else -> 360 - short })

/** Only the first and last pictures of a dance are left. What happened between them? For someone who comes back it is the other way about: only the words are left, and they dance them. */
@Composable
internal fun LostMiddle(stage: Stage) {
    val still = stage.still; val set = rememberGeo(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val dens = LocalDensity.current
    val who = remember { World.NAMES.filter { it in listOf("Asha", "Meera", "Noor", "Lina", "Tara", "Zoya", "Maya") }.random(stage.rng) }
    // The two end pictures: [short] degrees apart, the last one to the left or to the right of the first.
    // Someone who dances from the notes makes them.
    val deep = stage.depth >= 3; var short by remember { mutableIntStateOf(90) }; var way by remember { mutableIntStateOf(if (stage.rng.nextBoolean()) 1 else -1) }; val s = remember { Corner(short, 100, 30, way = way).sat(stage.pose(), stage.rng).s }
    val need = if (deep) 3 else 2; val notes = remember { Notes.make(stage.rng) }; var miss by remember { mutableStateOf<Notes?>(null) }; var asked by remember { mutableStateOf(false) }; var misses by remember { mutableIntStateOf(0) }
    var reel by remember { mutableStateOf(if (deep) Reel.DANCE else Reel.WIND) }; val spin = rememberSpin(0.0, still); val fill = rememberGlide(still); val films = remember { mutableStateListOf<Int>() }; var now by remember { mutableDoubleStateOf(0.0) }
    var left by remember { mutableStateOf<Boolean?>(null) }; var extra by remember { mutableStateOf(false) }; var word by remember { mutableStateOf<Name?>(null) }; var told by remember { mutableStateOf(false) }; var wrong by remember { mutableStateOf(false) }; val ghost = rememberSpin(0.0, still); var twice by remember { mutableStateOf(false) }; var many by remember { mutableStateOf<Boolean?>(null) }
    val fits by remember { derivedStateOf { !spin.busy && abs(spin.at) > 14 && abs(stepFrom(norm(spin.at), norm((way * short).toDouble()))) < 1.5 } }

    // The skirt swings only while something moves, then the loop stops.
    var swirl by remember { mutableFloatStateOf(0f) }; var awake by remember { mutableStateOf(false) }; val was = remember { doubleArrayOf(0.0) }
    rememberFrames(awake && !still) { dt -> if (dt > 0f) { val v = ((spin.at - was[0]) / dt / 420).toFloat().coerceIn(-1.2f, 1.2f); swirl += (v - swirl) * (1 - exp(-9 * dt)); was[0] = spin.at; if (abs(swirl) < 0.004f && !spin.busy) { swirl = 0f; awake = false } } else was[0] = spin.at }

    fun heard(before: Double) { awake = true; if ((before / 90).toInt() != (spin.at / 90).toInt()) buzz(); twice = false }
    /** From wherever she is to the next step of 15°, so that taps reach the last picture even when they begin in the middle of a move. */
    fun step(k: Int) { val b = spin.at; spin.set((((b / 15).roundToInt() + k) * 15.0).coerceIn(-690.0, 690.0)); heard(b) }
    fun play(then: () -> Unit = {}) { awake = true; val t = now; spin.set(0.0); was[0] = 0.0; if (still) { spin.set(t); then() } else spin.walk(t, 2200) { then() } }
    fun cut() { val t = Math.round(spin.at).toInt(); if (t in films) { twice = true; sounds.thud(); return }; now = t.toDouble(); reel = Reel.PLAY; sounds.pop(); fill.run(1200) { play { reel = Reel.CAPTION; stage.asked() } } }
    /** The turn is as the notes say: now it is a film, and its two ends are the ones to go on with. */
    fun keep(t: Int) { val d = stepFrom(0.0, norm(t.toDouble())).roundToInt(); short = abs(d); way = if (d < 0) -1 else 1; now = t.toDouble(); left = t > 0; extra = abs(t) > 360; word = nameOf(abs(t) % 360); films += t; reel = Reel.NEXT; fill.run(1200); sounds.good() }
    fun dance() { val t = Math.round(spin.at).toInt(); val p = notes.copy(made = t); if (!asked) stage.tell(p, p.given, look = Corner(abs(t).coerceIn(1, 359), 100, 30, s, if (t > 0) 1 else -1).look()); asked = true; if (p.given == p.answer) keep(t) else { miss = p; sounds.thud() } }
    fun show() { miss = null; reel = Reel.PLAY; val t = danced(notes.left, notes.rounds, notes.name, 60); spin.set(0.0); awake = true; spin.walk(t.toDouble()) { keep(t) } }
    fun again() { left = null; extra = false; word = null; told = false; wrong = false; misses = 0; fill.set(0.0); reel = Reel.WIND; spin.walk(0.0); awake = true }
    fun caption() { val p = Film(now.toInt()); val said = Film.say(left!!, if (extra) 1 else 0, word!!); if (!told) stage.tell(p, said, look = Corner(minOf(abs(p.turn), 359), 100, 30, s, if (p.left) 1 else -1).look(), turned = short.toDouble()); told = true
        if (said == p.answer) { wrong = false; films += p.turn; reel = Reel.NEXT; sounds.good() } else { wrong = true; misses++; ghost.set(0.0); ghost.walk(danced(left!!, if (extra) 1 else 0, word!!, short).toDouble(), 2200) } }
    val line = if (left == null && word == null && !extra) "$who turns …" else "$who turns ${if (left == null) "…" else if (left!!) "'to her left'" else "'to her right'"}, ${if (extra) "a 'full turn' and " else ""}${word?.let { "'${it.one}'" } ?: "…"}."

    // What to look at, for someone whose words were wrong more than once. The pale dancer's arc lies beside hers.
    val look = if (!wrong || misses < 2) null else if (left != now > 0) "Which way does her 'arrow' go?" else if (extra != abs(now) > 360) "How often does she come past the white line?" else if (abs(now) % 360 > abs(danced(left!!, 0, word!!, short))) "Her own arc is 'longer' than the pale one." else "Her own arc is 'shorter' than the pale one."
    val say = when (reel) {
        Reel.DANCE -> miss.let { m -> if (m == null) "This film is lost, but its notes are left. Turn $who as they say." else if (m.given == NO_ANGLE) "She has not turned yet." else if (m.made > 0 != m.left) "She turned to her '${if (m.left) "right" else "left"}'. The notes say to her '${if (m.left) "left" else "right"}'."
            else if (abs(m.made) / 360 < m.rounds) "The notes say a 'full turn' first, and then ${m.name.one}." else if (abs(m.made) / 360 > m.rounds) "That is more than the notes say. They have no 'full turn'." else nameOf(abs(m.made) % 360).let { n -> if (n == null) "That is a 'full turn' and no more. The notes go on." else "${if (m.rounds > 0) "Then she" else "She"} made '${n.one}'. The notes say '${m.name.one}'." } }
        Reel.WIND -> if (twice) "You have that film already. Go the 'other way', or once more round." else if (films.isEmpty()) "The middle of this film is lost. Turn $who to point as in the last picture." else "Now make a 'different' film with the same two ends."
        Reel.PLAY -> "The middle comes back."
        Reel.CAPTION -> if (wrong) "The pale dancer does what your words say." else "What did she do? Tap the words."
        Reel.NEXT -> line
        Reel.MANY -> if (many == null) "How many films can have these two ends?" else "She can always go round 'once more' first. There is no last film."
        Reel.END -> "Same two lines, different turns. Only the 'arc' tells which." }
    val more = if (reel == Reel.CAPTION) look ?: line else if (reel == Reel.NEXT && deep && films.size == 1) "Just as the notes say." else null
    Place(say, House.ground, light = true, more = more, lines = 3, pad = {
        when (reel) {
            Reel.DANCE -> if (miss != null) Bar { Go("Once more", light = true) { miss = null; spin.walk(0.0); awake = true }; Slip("Show me") { show() } }
                else Bar { TurnButton(true, light = true) { step(1) }; Go("Stop here", !spin.busy && abs(spin.at) > 14, true) { dance() }; TurnButton(false, light = true) { step(-1) } }
            Reel.WIND -> Bar { TurnButton(true, light = true) { step(1) }; Go("Stop here", fits, true) { cut() }; TurnButton(false, light = true) { step(-1) } }
            Reel.CAPTION -> { Bar(gap = 7.dp) { Slip("to her left", left == true, size = 16f) { left = true; wrong = false }; Slip("to her right", left == false, size = 16f) { left = false; wrong = false }; Slip("a full turn and", extra, size = 16f) { extra = !extra; wrong = false } }
                Bar(gap = 6.dp) { for (n in listOf(Name.ACUTE, Name.RIGHT, Name.OBTUSE, Name.REFLEX)) Slip(if (n == Name.RIGHT) "right angle" else n.word, word == n, size = 16f) { word = n; wrong = false } }
                Go("Write it", left != null && word != null && !wrong, true) { caption() } }
            Reel.NEXT -> Go("Next", light = true) { if (films.size < need) again() else reel = if (deep) Reel.MANY else Reel.END }
            Reel.MANY -> if (many == null) Bar { Slip("Only these ${films.size}") { many = false }; Slip("No end to them") { many = true } } else Go("Next", light = true) { reel = Reel.END }
            Reel.END -> Go("Keep this", light = true) { stage.done(Keepsake("Two lines do not say how far something turned. The 'arc' between them does.", example = films.joinToString(" ") { "$who turns ${Film(it).answer}." })) }
            Reel.PLAY -> Go("Next", false, true) {} }
    }) { w, h ->
        val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val d = dens.density; val sw = W - 36 * d; val sh = stripHigh(sw); val c = Offset(W / 2, sh + 8 * d + (H - sh - 8 * d) / 2); val u = min(W / 2 - 14 * d, (H - sh - 24 * d) / 2) / 150f
        if (reel == Reel.END || reel == Reel.MANY) Canvas(Modifier.fillMaxSize().semantics { contentDescription = "Your films: " + films.joinToString("; ") { Film(it).answer } }) { val step = min(size.height / films.size, 190.dp.toPx()); val rr = min(34.dp.toPx(), (step - sh - 44.dp.toPx()) / 2)
            films.forEachIndexed { i, t -> val y = (size.height - step * films.size) / 2 + i * step; strip(Offset(18 * d, y + 14.dp.toPx()), sw, s, t.toDouble(), 1f); val p = Film(t); geo(set, "She turns ${p.answer}.", Offset(W / 2, y + 14.dp.toPx() + sh + 14.dp.toPx()), sans(15.sp, House.frame, FontWeight.SemiBold))
                // Without its pictures, a film is two lines and an arc.
                val m = Offset(W / 2, y + 14.dp.toPx() + sh + 28.dp.toPx() + rr); wedge(m, rr * 0.55f, s, t.toDouble(), Hue.turn.copy(alpha = 0.25f)); drawLine(Color.White, m, m + ray(s) * rr, 2.dp.toPx(), StrokeCap.Round); drawCircle(Color.White, 3.dp.toPx(), m + ray(s) * rr); drawLine(Color.White, m, m + ray(s + t) * rr, 4.dp.toPx(), StrokeCap.Round); turnArc(m, rr * 0.55f, s, t.toDouble(), Hue.turn, 3.dp, pitch = 6.dp) } }
        else Canvas(Modifier.fillMaxSize().testTag("floor").semantics { contentDescription = "$who from above, on a stage. " + if (reel == Reel.WIND) "The last picture points ${if (way > 0) "to the left of" else "to the right of"} the first." else "" }.finger(
            onDown = { p -> if ((reel == Reel.WIND || reel == Reel.DANCE && miss == null) && (p - c).getDistance() < 170 * u) { spin.hold(); true } else false },
            onMove = { p, by -> val b = spin.at; spin.by(turned(c, p - by, p, 22 * u), -690.0, 690.0); heard(b) },
            onUp = { at, tapped -> if (tapped && at.y < sh + 12 * d) return@finger; val off = stepFrom(norm(spin.at), norm((way * short).toDouble())); if (reel == Reel.WIND && abs(off) < 14 && abs(spin.at + off) > 14) { spin.to(spin.at + off); buzz() } else spin.settle(15.0, -690.0, 690.0) })) {
            drawCircle(Color(0x66000000), 152 * u, c + Offset(0f, 6 * u)); drawCircle(House.floor, 150 * u, c); for (i in 1..4) drawCircle(House.board, 150 * u * i / 5 + 14 * u, c, style = Stroke(1.2.dp.toPx()))
            val t = spin.at; val mark = 128 * u
            // Where the first picture pointed, in chalk on the floor, and where the last one did.
            drawLine(Color.White, c, c + ray(s) * mark, 3.dp.toPx(), StrokeCap.Round); drawCircle(Color.White, 5.dp.toPx(), c + ray(s) * mark)
            if (reel == Reel.WIND) dots(c + ray(s + way * short) * 46f * u, c + ray(s + way * short) * mark, House.film, 4.dp.toPx())
            wedge(c, 58 * u, s, t, House.ribbon.copy(alpha = 0.16f)); drawLine(House.film, c, c + ray(s + t) * mark, 5.dp.toPx(), StrokeCap.Round); turnArc(c, 58 * u, s, t, House.ribbon, 6.dp, pitch = 13.dp)
            if (reel == Reel.CAPTION && wrong) { drawLine(Color.White.copy(alpha = 0.55f), c, c + ray(s + ghost.at) * mark, 4.dp.toPx(), StrokeCap.Round); turnArc(c, 98 * u, s, ghost.at, Color.White.copy(alpha = 0.7f), 4.dp, pitch = 9.dp); dancer(c, s + ghost.at, 1.25f * u, 0f, 0.38f) }
            dancer(c, s + t, 1.25f * u, swirl, if (wrong) 0.55f else 1f) }
        // The film lies in a layer of its own, so its eight dancers are not drawn again on each frame that the big one turns.
        val lit by remember { derivedStateOf { if (reel == Reel.PLAY && fill.at > 0.99f && now != 0.0) (abs(spin.at / now) * 7).toInt().coerceIn(0, 7) else -1 } }
        if (reel == Reel.DANCE) Box(Modifier.align(Alignment.TopCenter).padding(horizontal = 18.dp).fillMaxWidth().heightIn(min = with(dens) { sh.toDp() }).background(House.frame, RoundedCornerShape(6.dp)).padding(horizontal = 10.dp, vertical = 6.dp).semantics { shows(notes) }, Alignment.Center) {
            Say("She turns to her '${if (notes.left) "left" else "right"}', ${if (notes.rounds > 0) "a 'full turn' and " else ""}'${notes.name.one}'.", style = sans(17.sp, Hue.ink, FontWeight.SemiBold, TextAlign.Center), glow = Color(0xFF9A2A00)) }
        else if (reel != Reel.END && reel != Reel.MANY) Canvas(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(with(dens) { sh.toDp() } + 10.dp).graphicsLayer()) { strip(Offset(18 * d, 4 * d), sw, s, if (reel == Reel.WIND) (way * short).toDouble() else now, fill.at, lit) }
        if (reel == Reel.NEXT) Here { Hush("Play the film again", Offset(W / 2, 4 * d + sh / 2), 60.dp) { play() } }
    }
}
