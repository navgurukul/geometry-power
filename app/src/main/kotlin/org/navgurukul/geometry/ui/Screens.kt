package org.navgurukul.geometry.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import kotlinx.coroutines.delay
import org.navgurukul.geometry.Beat
import org.navgurukul.geometry.Brain
import org.navgurukul.geometry.Place
import org.navgurukul.geometry.Went
import org.navgurukul.geometry.core.learn.Moment
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.EllaMood
import org.navgurukul.geometry.kit.EllaSays
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.Mode
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.QuietButton
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.Sounds
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.rememberTilt
import org.navgurukul.geometry.kit.sans
import kotlin.math.min

/** What the screens may ask the phone to do. */
interface Phone { fun shareRule(words: String, symbols: String); fun shareLog(); fun saveBackup(); fun openBackup(); fun rate(); fun privacy(); fun moreApps() }

@Composable
fun App(brain: Brain, phone: Phone, still: Boolean) {
    val sounds = remember(brain.shelf.sound) { Sounds(brain.shelf.sound) }
    CompositionLocalProvider(LocalStill provides still, LocalSounds provides sounds) {
        val p = brain.place; val doors = p == Place.Opening && brain.beat == Beat.KEYS
        val night = doors || p == Place.Sky; val view = LocalView.current; val window = LocalActivity.current?.window
        LaunchedEffect(night, window) { window?.let { WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = !night } }
        if (!doors && (p == Place.Opening || p == Place.Table || p is Place.Closing)) Feel(brain)
        Box(Modifier.fillMaxSize().background(when { doors -> DOOR; p == Place.Sky -> NIGHTFALL; else -> Ella.bg }).windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))) {
            when (p) {
                Place.Opening -> { BackHandler(!doors) { brain.earlier() }; if (doors) Opening(brain) else Page { Fit(670f) { Box(Modifier.imePadding()) { Opening(brain) } } } }
                Place.Placing -> Page { Placing(brain, still) }
                Place.Table -> Table(brain, phone)
                is Place.Doing -> Page { Box(Modifier.imePadding()) { Doing(brain, p, still) } }
                is Place.Closing -> Page { Closing(brain, p) }
                Place.Book -> Book(brain, phone)
                Place.Noticed -> Page { Box(Modifier.imePadding()) { Noticed(brain, phone) } }
                Place.Sky -> Sky(brain)
                Place.Asking -> Page { Box(Modifier.imePadding()) { Asking(brain) } }
                Place.Log -> Page { LogPage(brain, phone) }
            }
        }
    }
}

/** On a tablet or an open folding phone, things stay as wide as a hand can reach and an eye can read, in the middle. */
@Composable
internal fun Page(content: @Composable () -> Unit) = Box(Modifier.fillMaxSize(), Alignment.TopCenter) { Box(Modifier.fillMaxHeight().widthIn(max = WIDEST).fillMaxWidth()) { content() } }
internal val WIDEST = 560.dp

/** Quiet words, dark enough to read in the sun: 6 to 1 on every ground they stand on. */
internal val Soft = Color(0xFF585858)

/** Where a list goes under a button, it fades out, so that nobody takes a cut line for the end. */
internal fun Modifier.fades(ground: Color = Ella.bg) = drawWithContent { drawContent(); val h = 22.dp.toPx(); drawRect(Brush.verticalGradient(listOf(ground.copy(alpha = 0f), ground), size.height - h, size.height), Offset(0f, size.height - h), Size(size.width, h)) }

/** Listens for a walk or a bus: five seconds in every thirty, and only between activities, so it costs next to no battery. */
@Composable
private fun Feel(brain: Brain) {
    var on by remember { mutableStateOf(true) }; LaunchedEffect(Unit) { while (true) { on = true; delay(5_000); on = false; delay(25_000) } }
    if (on) { val tilt = rememberTilt(); LaunchedEffect(Unit) { while (true) { delay(50); tilt.value?.let { brain.feel(System.nanoTime() / 1_000_000, it.roll, it.pitch) } } } } }

/** A quiet way out, always in the same corner, with room for a few words beside it. */
@Composable
internal fun Leave(text: String, beside: String = "", onClick: () -> Unit) = Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
    T(beside, sans(15.sp, Soft, FontWeight.SemiBold), Modifier.weight(1f).padding(start = 6.dp)); Quiet(text, onClick) }
@Composable
private fun Quiet(text: String, onClick: () -> Unit) = Press(onClick, Modifier.heightIn(min = 48.dp), color = Ella.white, shape = RoundedCornerShape(24.dp)) { T(text, sans(15.sp, Soft, FontWeight.SemiBold), Modifier.padding(horizontal = 16.dp, vertical = 13.dp)) }

/** A topic always gets at least 360 by 600 dp, and the first minutes a little more height. On a smaller screen everything in it is drawn a little smaller, so nothing is cut off. */
@Composable
private fun Fit(height: Float = 600f, content: @Composable () -> Unit) = BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()) { val d = LocalDensity.current; val k = min(1f, min(maxWidth.value / 360, maxHeight.value / height)).coerceAtLeast(0.6f)
    if (k > 0.995f) content() else CompositionLocalProvider(LocalDensity provides Density(d.density * k, d.fontScale)) { content() } }

/** A handful of things to try, so nobody has to begin with what they know. It can be ended at any moment, and nothing says how it went. */
@Composable
private fun Placing(brain: Brain, still: Boolean) {
    BackHandler { brain.unplaced() }
    val id = brain.placing?.next() ?: return; val first = brain.placing!!.asked.isEmpty()
    Column(Modifier.fillMaxSize()) {
        if (first) Leave("Not sure", "A few to try, so I know where we can start.") { brain.placingAnswer(id, false) }
        else Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), Arrangement.SpaceBetween) { Quiet("That's enough") { brain.placed() }; Quiet("Not sure") { brain.placingAnswer(id, false) } }
        key(id, brain.turn) {
            var right by remember { mutableStateOf(false) }
            val problem = remember { brain[id].problem(brain.rng, 0.45, brain.learner.world) }
            val stage = remember { brain.stage(id, Mode.ASK, still, { right = it.correct && it.hints == 0 }) { brain.placingAnswer(id, right) } }
            Box(Modifier.weight(1f)) { Fit { brain[id].Ask(stage, problem) } }
        }
    }
}

@Composable
private fun Doing(brain: Brain, d: Place.Doing, still: Boolean) {
    BackHandler { brain.stop(d) }
    Column(Modifier.fillMaxSize()) {
        Leave("Leave this") { brain.stop(d) }
        Box(Modifier.weight(1f).fillMaxWidth()) { key(brain.turn) {
            val id = remember { brain.topicAt(d) }; val m = d.moment; val topic = brain[id]
            val mode = when (m) { is Moment.Teach -> Mode.TEACH; is Moment.Recall, is Moment.Mix -> Mode.ASK; is Moment.Repair -> Mode.REPAIR; is Moment.Play -> Mode.PLAY; is Moment.Prove -> Mode.PROVE }
            val stage = remember { brain.stage(id, mode, still) { brain.finished(d, it) } }
            Fit { when (m) { is Moment.Teach -> topic.Teach(stage, m.pick.approach.id); is Moment.Repair -> topic.Repair(stage, m.bug); is Moment.Play -> topic.Play(stage); is Moment.Prove -> topic.Prove(stage)
                is Moment.Recall, is Moment.Mix -> { val p = remember { brain.problem(id) }; topic.Ask(stage, p) } } }
        } }
    }
}

/** One line about what really happened, said only as far as the app has seen it. */
internal fun closing(m: Moment, w: Went, keep: Boolean): String { val ago = when { w.days < 1 -> ""; w.days == 1 -> "a day"; w.days < 14 -> "${w.days} days"; w.days < 60 -> "${w.days / 7} weeks"; else -> "months" }; val most = w.tried > 0 && w.right * 2 > w.tried
    return when (m) {
        is Moment.Teach -> if (w.new) "You found this rule. It's in your Rule Book now." else if (keep) "The same rule, from another side." else "A good place to stop. We'll meet this again."
        is Moment.Recall, is Moment.Mix -> if (most && ago.isNotEmpty()) "After $ago, it was still there." else if (most) "You did that from memory. That's what makes it stay." else if (w.tried == 0) "You've seen it once more. We'll come back to it." else "Things slip away from everyone. We'll come back to this one soon."
        is Moment.Repair -> if (m.look != null) "Now you know how that trick works. It fools many eyes." else "That one catches many people. Now you've had a good look at it."
        is Moment.Play -> "Come back to this one any time. It changes as you do."
        is Moment.Prove -> if (w.right > 0) "A new kind of problem, with no help from me. You did that." else "That one was hard on purpose. Now I know what to show you next."
    } }

/** The words may be long and the letters big, so they scroll. The way on always stays in reach. */
@Composable
private fun Closing(brain: Brain, c: Place.Closing) = Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
    BackHandler { brain.go(Place.Table) }; val well = c.went.right > 0 || c.keep != null
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().fades()) { Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(20.dp), Arrangement.spacedBy(22.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
        Box(Modifier.size(150.dp).clip(if (well) Arch else Eight)) { Small(brain[c.moment.topic], 150) }
        EllaSays(closing(c.moment, c.went, c.keep != null), mood = if (well) EllaMood.PROUD else EllaMood.HAPPY)
        c.keep?.let { Paper(it) } } }
    MainButton("What's next?", { brain.go(Place.Table) }, Modifier.padding(top = 8.dp, bottom = 28.dp))
}

@Composable
internal fun Typing(value: String, onValue: (String) -> Unit, hint: String) = BasicTextField(value, { onValue(it.take(160)) }, Modifier.fillMaxWidth(), textStyle = sans(17.sp), cursorBrush = SolidColor(Ella.purple), decorationBox = { inner ->
    Box(Modifier.fillMaxWidth().background(Ella.white, RoundedCornerShape(20.dp)).border(1.dp, Ella.edge, RoundedCornerShape(20.dp)).padding(16.dp)) { if (value.isEmpty()) T(hint, sans(17.sp, Soft)); inner() } })

/** Something people say when they want geometry: shown only when this build has a topic for it. */
private val WANTED = listOf("how do I read an angle?", "area of a circle", "parallel lines", "is a square a rectangle?", "right angled triangles", "folding a shape in half", "volume of a box", "turning shapes", "maps and scale")

@Composable
private fun Asking(brain: Brain) {
    var said by rememberSaveable { mutableStateOf("") }; val found = remember(said) { brain.find(said) }; val offers = remember { WANTED.filter { brain.find(it).isNotEmpty() }.take(4) }
    BackHandler { brain.go(Place.Table) }
    Column(Modifier.fillMaxSize()) { Leave("Back") { brain.go(Place.Table) }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 20.dp), Arrangement.spacedBy(12.dp)) {
            EllaSays("What do you need? Say it any way you like.", mood = EllaMood.CURIOUS)
            Typing(said, { said = it }, "circles confuse me")
            if (said.isBlank()) offers.forEach { s -> QuietButton(s.replaceFirstChar { it.uppercase() }, { said = s }, Modifier.fillMaxWidth()) }
            else if (found.isEmpty()) Say("I don't know those words yet. Try one word, like 'angle' or 'circle'.", style = sans(16.sp, Soft))
            found.forEach { id -> Press({ brain.ask(id) }, Modifier.fillMaxWidth()) { Row(Modifier.fillMaxWidth().padding(10.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                Box(Modifier.size(80.dp).clip(Eight)) { Small(brain[id], 80) }
                Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) { T(brain[id].info.title, sans(17.sp, weight = FontWeight.Bold)); Say(brain[id].hook, style = sans(15.sp, Soft)) } } } }
        } }
}

/** A topic's picture in a place only [side] dp wide. Its lines, dots and words shrink with it, as if it were drawn 190 wide and then made smaller. */
@Composable
internal fun Small(topic: org.navgurukul.geometry.kit.Topic, side: Int) { val d = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(d.density * minOf(1f, side / 190f), 1f)) { topic.Poster(Modifier.fillMaxSize()) } }
