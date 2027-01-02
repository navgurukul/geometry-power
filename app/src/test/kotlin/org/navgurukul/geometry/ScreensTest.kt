package org.navgurukul.geometry

import android.graphics.Bitmap
import android.view.View
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.regular
import org.navgurukul.geometry.core.learn.*
import org.navgurukul.geometry.kit.*
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.shape
import org.navgurukul.geometry.ui.App
import org.navgurukul.geometry.ui.Phone
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** A stand-in topic, so the app's own flow can be tested without any real one. */
class Dummy(id: String, pre: List<String> = emptyList(), world: String? = null, private val rule: String = "The three corners of a 'triangle' always make a straight line.") : Topic {
    private val n = id.drop(1).toInt()
    override val info = TopicInfo(id, "Topic $id", world ?: listOf("Look", "Shapes", "Moves", "Measure")[n % 4], pre, listOf(Approach("a", "Another way", setOf(Trait.HANDS)), Approach("b", "And another", setOf(Trait.STORY))), listOf("slip"))
    override val hook = "What is hiding in $id?"; override val words = "word$id"; override val can = "You can do $id."
    data class P(override val difficulty: Double) : Problem { override val family = "f"; override val answer = "1"; override val bugAnswers = mapOf("slip" to "2") }
    @Composable override fun Poster(modifier: Modifier) = Canvas(modifier) { drawRect(listOf(Ella.lilac, Ella.sunWash, Ella.blueWash, Ella.doneWash)[n % 4]); val ps = regular(3 + n % 4, from = 90.0 + 17 * n); shape(Plot.fit(ps, size, size.minDimension * 0.2f), ps, Ella.purpleDark, Color(0xFFC79BF0)) }
    @Composable private fun One(s: Stage, p: Problem, keep: Keepsake? = null) { QuietButton("right", { s.answered(p, "1"); s.done(keep) }) }
    @Composable override fun Teach(stage: Stage, approach: String) = One(stage, P(0.4), Keepsake("$rule $n", "∠A + ∠B + ∠C = 180°", "50° + 60° + 70°"))
    @Composable override fun Repair(stage: Stage, bug: String) = One(stage, P(0.4))
    @Composable override fun Play(stage: Stage) = One(stage, P(0.4))
    override fun problem(rng: Random, difficulty: Double, world: World) = P(difficulty)
    @Composable override fun Ask(stage: Stage, problem: Problem) = One(stage, problem)
    @Composable override fun Prove(stage: Stage) = One(stage, P(0.5))
}

/** Walks through every screen of the app's own as a person would, and photographs each one into app/build/shots. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi")
class ScreensTest {
    @get:Rule(order = 0) val host = org.navgurukul.geometry.bench.Host()
    @get:Rule(order = 1) val rule = createComposeRule()
    @get:Rule(order = 2) val files = TemporaryFolder()
    private lateinit var view: View
    private var brain by mutableStateOf<Brain?>(null); private val b get() = brain!!
    private var still by mutableStateOf(false); private var letters by mutableStateOf(1f)
    private var time = 1_766_000_000_000L
    private val asked = ArrayList<String>()
    private val phone = object : Phone { override fun shareRule(words: String, symbols: String) { asked += "rule $words" }; override fun shareLog() { asked += "log" }; override fun saveBackup() { asked += "save" }; override fun openBackup() { asked += "open" }; override fun rate() { asked += "rate" }; override fun privacy() = Unit; override fun moreApps() = Unit }
    private val topics = listOf(Dummy("g01"), Dummy("g02"), Dummy("g03", listOf("g01")), Dummy("g04", listOf("g02", "g03")), Dummy("g05", listOf("g04")), Dummy("g06", listOf("g01")))

    private fun start(seed: Int = 2) { rule.mainClock.autoAdvance = false; brain = make(seed); rule.setContent { view = LocalView.current; val d = LocalDensity.current; CompositionLocalProvider(LocalDensity provides Density(d.density, letters)) { androidx.compose.runtime.key(b, still) { App(b, phone, still) } } }; tick() }
    /** Waits until everything is on the disk, however busy the machine: reading the log waits for every save before it. */
    private fun saved() { b.logToShare() }
    private fun make(seed: Int) = Brain(topics, Store(files.root) { null }, Random(seed)) { time }
    private fun tick(ms: Long = 900) { var n = ms; while (n > 0) { rule.mainClock.advanceTimeBy(64); n -= 64 }; repeat(2) { rule.waitForIdle(); org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); rule.mainClock.advanceTimeByFrame() } }
    private fun words() = rule.onAllNodes(SemanticsMatcher("text") { it.config.getOrNull(SemanticsProperties.Text) != null }).fetchSemanticsNodes().joinToString(" | ") { it.config[SemanticsProperties.Text].joinToString(" ") }
    private fun sees(t: String) = rule.onAllNodes(hasText(t, substring = true) or hasContentDescription(t, substring = true)).fetchSemanticsNodes().isNotEmpty()
    private fun tap(text: String, ms: Long = 900) { val m = hasText(text, substring = true) or hasContentDescription(text, substring = true); val tappable = SemanticsMatcher("tappable") { SemanticsActions.OnClick in it.config && SemanticsProperties.Disabled !in it.config }
        val nodes = rule.onAllNodes(m and tappable); if (nodes.fetchSemanticsNodes().isEmpty()) fail("nothing to tap called '$text' among: ${words()}"); nodes.onFirst().performSemanticsAction(SemanticsActions.OnClick); tick(ms) }
    private fun shoot(n: String) { val p = Bitmap.createBitmap(view.rootView.width, view.rootView.height, Bitmap.Config.ARGB_8888); rule.runOnUiThread { view.rootView.draw(android.graphics.Canvas(p)) }
        File(System.getProperty("shots") ?: "build/shots", "$n.png").also { it.parentFile!!.mkdirs() }.outputStream().use { p.compress(Bitmap.CompressFormat.PNG, 90, it) } }
    private fun back() = act { (generateSequence(view.context) { (it as? android.content.ContextWrapper)?.baseContext }.first { it is androidx.activity.ComponentActivity } as androidx.activity.ComponentActivity).onBackPressedDispatcher.onBackPressed() }
    /** Brings something on a scrolling page into sight, for the photograph. */
    private fun show(text: String) { val at = rule.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().first(); var up = at.parent; while (up != null && SemanticsActions.ScrollBy !in up.config) up = up.parent
        val by = at.positionInRoot.y - view.height * 0.6f; act { up!!.config[SemanticsActions.ScrollBy].action!!(0f, by) } }
    /** Whether something can be seen whole on the screen. */
    private fun inSight(text: String): Boolean { val n = rule.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().single(); return n.boundsInRoot.let { it.height > 0 && it.top >= 0 && it.bottom <= view.height && it.left >= 0 && it.right <= view.width } && n.boundsInRoot.height >= n.size.height - 1 }
    private fun act(f: () -> Unit) { rule.runOnUiThread(f); tick() }
    /** A finger from place to place, in dp on the whole screen. */
    private fun drag(at: List<Offset>, lift: Boolean = true) { val k = 2f; rule.onRoot().performTouchInput { down(at[0] * k) }; for (p in at.drop(1)) { rule.onRoot().performTouchInput { moveTo(p * k) }; rule.mainClock.advanceTimeByFrame() }; if (lift) { rule.onRoot().performTouchInput { up() }; tick() } }
    /** How far the key on screen is from its hole, as a screen reader hears it: above 0 when it must go clockwise. */
    private fun away() = rule.onAllNodes(hasContentDescription("keyhole", substring = true)).fetchSemanticsNodes().single().config[SemanticsProperties.ContentDescription].first().let { val d = Regex("(\\d+)°").find(it)!!.groupValues[1].toInt(); if ("left" in it) d else -d }

    // ---- the first five minutes ----

    @Test fun theFirstFiveMinutes() {
        start(); assertEquals("nothing to read yet", "", words()); shoot("01-key"); tick(3000); shoot("01-key-waiting")
        for (n in 0..2) { val a = away(); val c = Offset(180f, 740 * 0.47f); val from = 0.6f; val steps = 24; fun p(i: Int) = (from + Math.toRadians(a.toDouble()).toFloat() * i / steps).let { c + Offset(cos(it), sin(it)) * 100f }
            drag(List(steps / 2) { p(it) }, lift = n != 1); if (n == 1) { shoot("02-key-turning"); rule.onRoot().performTouchInput { up() } }; val rest = away(); assertTrue("$a then $rest", Math.abs(rest) < Math.abs(a))
            drag(List(steps + 1) { i -> (from + Math.toRadians(rest.toDouble()).toFloat() * i / steps).let { c + Offset(cos(it), sin(it)) * 100f } }); if (n < 2) tick(600) }
        tick(1500); shoot("03-in"); assertTrue(words(), sees("short way")); assertEquals(0, b.learner.turning.seen); tap("Go on"); assertEquals(2, b.learner.turning.seen); assertEquals("finger turns are not logged as turns of the mind", "", b.logToShare())

        assertEquals(Beat.GROUPS, b.beat); shoot("04-groups"); tap("small triangle, turned"); drag(listOf(Offset(180f, 240f), Offset(180f, 260f), Offset(90f, 480f), Offset(88f, 560f)), lift = false); shoot("04-groups-held"); rule.onRoot().performTouchInput { up() }; tick()
        // Everything three-sided to the left, the rest to the right.
        for ((name, left) in listOf("small triangle, turned" to true, "small level triangle" to true, "long thin triangle" to true, "long rectangle" to false, "small kite" to false, "big diamond" to false)) repeat(3) { if (!sees("$name") || !rule.onAllNodes(hasContentDescription(name, substring = true)).fetchSemanticsNodes().any { n -> n.config[SemanticsProperties.ContentDescription].any { (if (left) "left" else "right") in it } }) tap(name, 200) }
        tick(); shoot("05-groups-made"); tap("That's my way"); shoot("06-groups-read"); assertTrue(words(), sees("how many sides")); tap("another way"); shoot("06-groups-again")
        for ((name, left) in listOf("small triangle, turned" to true, "small level triangle" to false, "long thin triangle" to false, "long rectangle" to true, "small kite" to false, "big diamond" to false)) repeat(if (left) 1 else 2) { tap(name, 200) }
        tick(); tap("That's my way"); shoot("07-groups-square"); assertTrue(words(), sees("square corners")); tap("Go on"); assertTrue("g06" in b.learner.depths)

        assertEquals(Beat.HALVES, b.beat); shoot("08-half"); drag(listOf(Offset(40f, 300f), Offset(100f, 290f), Offset(200f, 280f), Offset(300f, 262f)), lift = false); shoot("08-half-swipe"); rule.onRoot().performTouchInput { up() }; tick(250); shoot("09-half-falling"); tick(1500); shoot("10-half-weighed"); assertEquals(1, b.learner.gauge(Sense.AREA).seen)
        tap("Cut again"); drag(listOf(Offset(170f, 150f), Offset(180f, 300f), Offset(190f, 430f))); assertEquals("only the first cut is a guess by eye", 1, b.learner.gauge(Sense.AREA).seen); tap("Next shape"); shoot("11-half-second"); tap("four-sider"); tick(1200); shoot("12-half-second-weighed"); tap("Next shape"); drag(listOf(Offset(40f, 250f), Offset(320f, 300f))); tick(1200); shoot("13-half-third"); tap("Look closer"); shoot("14-every-line"); assertFalse(sees("No triangle"))
        drag(listOf(Offset(280f, 300f), Offset(270f, 340f), Offset(230f, 380f), Offset(180f, 390f), Offset(130f, 380f), Offset(90f, 330f), Offset(90f, 280f))); shoot("15-every-line-turned"); assertTrue(words(), sees("No triangle")); tap("Go on")

        assertEquals(Beat.LIKES, b.beat); shoot("16-likes"); tap("Music"); tap("Farming"); tap("Games"); shoot("17-likes-picked"); tap("That's me", 200); shoot("18-there-first"); tick(2600); shoot("19-there"); tap("Go on"); shoot("20-why"); tap("understand it at last"); assertEquals(Why.SEE, b.why); shoot("21-before"); tap("I'm learning it now"); shoot("22-placing"); var n = 0
        back(); assertEquals("back to what they said of themselves", Beat.BEFORE to Place.Opening, b.beat to b.place); back(); assertEquals(Beat.WHY, b.beat); back(); assertEquals(Beat.THERE, b.beat); back(); shoot("17-likes-again"); assertTrue(sees("Music and dance, picked")); tap("That's me"); tap("Go on"); tap("understand it at last"); tap("I'm learning it now"); tap("Not sure"); shoot("23-placing-later"); assertTrue(sees("That's enough"))
        while (b.place is Place.Placing && n++ < 10) tap(if (n % 2 == 0) "Not sure" else "right"); assertTrue("$n questions", n <= 7); assertEquals(Place.Table, b.place); assertTrue(b.learner.placed); assertEquals(3.5, b.learner.world.weight(Life.MUSIC), 0.01)
    }
    @Test fun everyStepCanBeSkippedAndWorksWithTapsAlone() {
        start(); var n = 0; while (b.place == Place.Opening && n++ < 9) { val was = b.beat; tap("Skip"); assertTrue("$was", b.place != Place.Opening || b.beat != was) }; assertEquals(Place.Table, b.place); assertEquals(6, n); act { b.erase() }
        fun turn(name: String) { val node = rule.onAllNodes(hasContentDescription("keyhole", substring = true)).fetchSemanticsNodes().single(); rule.runOnUiThread { node.config[SemanticsActions.CustomActions].single { it.label == name }.action() }; tick(120) }
        repeat(3) { var k = 0; while (Math.abs(away()) > 9 && k++ < 14) turn(if (away() > 0) "Turn right" else "Turn left"); tick(1100) }; tick(1200); assertTrue(words(), sees("Come in")); tap("Go on"); tap("Skip"); assertEquals(Beat.HALVES, b.beat)
        repeat(2) { tap(if (it == 0) "slanted triangle" else "four-sider"); tick(900); tap("Next shape") }; tap("four-sider"); tick(900); tap("Look closer"); repeat(5) { tap("The cut, turned", 200) }; tap("Go on"); assertEquals(Beat.LIKES, b.beat) }
    /** All thirteen worlds, plain and with their geometry, six to a sheet. */
    @Test fun everyWorldIsDrawn() { start(); still = true; for (three in Life.entries.chunked(3).map { if (it.size == 1) it + Life.COOKING else it }) { act { b.erase() }; act { repeat(3) { b.onward() } }; act { b.heardAbout("", three.toSet()); b.onward() }
            for (l in three) { tap(l.label); shoot("world-${l.name.lowercase()}"); assertTrue(sees(l.label)) } } }

    // ---- the room ----

    private fun live(days: Int) { repeat(days) { d -> repeat(5) { val m = b.doors[it % b.doors.size]; b.open(m); while (b.place is Place.Doing) { val at = b.place as Place.Doing; val id = b.topicAt(at); val s = b.stage(id, Mode.TEACH, true) { k -> b.finished(at, k) }; time += 12_000
                s.answered(Dummy.P(0.4), if ((d + it) % 9 == 8) "2" else "1", look = Look(tilt = (d % 2).toDouble()), turned = 40.0 * (d % 4)); s.estimated(Sense.ANGLE, 40.0 + d % 3, 52.0); s.done(if (m is Moment.Teach) Keepsake("The corners of a 'triangle' always make a straight line. ${m.topic}", "∠A + ∠B + ∠C = 180°") else null) }; b.go(Place.Table) }; time += 5 * 60_000; b.left(); time += 86_400_000L; b.back() } }
    @Test fun theRoomAndEverythingInIt() {
        start(); act { b.heardAbout("music", setOf(Life.FARM)); b.beginner() }; shoot("30-table"); assertEquals(3, b.doors.map { it.topic }.toSet().size); act { b.open(b.doors[0]) }; shoot("31-doing"); tap("right"); assertTrue("${b.place}", b.place is Place.Closing); shoot("32-closing"); tap("What's next")
        tap("Ideas that have stayed"); shoot("33-sky-dark"); tap("Close"); tap("What you noticed"); shoot("34-noticed-new"); tap("What the app learned"); shoot("34-log"); tap("Back"); tap("Close")
        act { live(16) }; assertTrue(b.shelf.pages.isNotEmpty()); act { b.go(Place.Table) }; shoot("35-table-later"); assertTrue(b.shelf.rate.finished > 2)
        tap("My Rule Book"); shoot("36-book"); tap("Share"); assertTrue(asked.last().startsWith("rule") && "'" !in asked.last()); tap("Close"); tap("Ideas that have stayed"); assertTrue(b.canDo().isNotEmpty()); tap("Topic g01"); shoot("37-sky"); tap("Close")
        tap("What you noticed"); shoot("38-noticed"); val before = b.notes(); println("    SAY " + before.joinToString(" / ") { it.words }); assertTrue(before.any { it.about == "eye.ANGLE" } && before.any { it.about == "hours" }); tap("That's not me"); shoot("39-not-me"); assertEquals(before.size - 1, b.notes().size)
        tap("Save a copy"); tap("Open a copy"); assertEquals(listOf("save", "open"), asked.takeLast(2)); act { b.restore("{\"algebra-power\":1}") }; show("Algebra Power"); shoot("40-other-copy"); act { b.restore(b.backup()) }; show("Open this copy?"); shoot("44-open-copy"); tap("Keep what is here"); assertTrue(!sees("Open this copy?")); act { b.restore("{\"algebra-power\":1}") }; assertTrue(sees("Algebra Power")); tap("What the app learned"); shoot("41-log"); tap("Send the file"); assertEquals("log", asked.last()); tap("Back"); tap("Close"); tap("I came for something"); shoot("42-find"); tap("Back")
        // A new start reads everything back.
        saved(); val again = make(3); assertEquals(Place.Table, again.place); assertEquals(b.learner.json(), again.learner.json()); assertEquals(b.shelf.pages, again.shelf.pages); tap("What you noticed"); tap("Forget everything"); tap("Erase"); assertEquals(Place.Opening, b.place); assertEquals("", b.logToShare())
    }
    @Test fun itFitsWithBigLettersAndWithoutMovement() { start(); letters = 1.3f; still = true; tick(); shoot("big-1-key"); act { b.onward() }; shoot("big-2-groups"); act { b.onward() }; shoot("big-3-half"); act { b.onward() }; shoot("big-4-likes"); act { b.heardAbout("", setOf(Life.PHONE)); b.onward() }; shoot("big-5-there"); act { b.onward() }; act { b.came(Why.CHILD); b.onward() }; shoot("big-6-before"); act { b.beginner() }; shoot("big-7-table"); act { b.go(Place.Noticed) }; shoot("big-8-noticed") }

    /** How much of the ghost finger's ring is on the screen. */
    private fun ghost(): Int { val p = Bitmap.createBitmap(view.rootView.width, view.rootView.height, Bitmap.Config.ARGB_8888); rule.runOnUiThread { view.rootView.draw(android.graphics.Canvas(p)) }; val all = IntArray(p.width * p.height); p.getPixels(all, 0, p.width, 0, 0, p.width, p.height); val pink = Ella.pink.toArgb(); return all.count { it == pink } }
    /** Someone whose finger roams about without turning the key home is shown the turn again; the ghost goes the moment they touch. */
    @Test fun aLostFingerIsShownTheTurnAgain() { start(); tick(3000); assertTrue(ghost() > 0); val c = Offset(180f, 740 * 0.47f)
        val roam = List(90) { i -> val a = i * 0.21; c + Offset((cos(a * 1.7) * 90).toFloat(), (sin(a * 2.3) * 90).toFloat()) }; drag(roam, lift = false); assertEquals(0, ghost()); rule.onRoot().performTouchInput { up() }; tick(200)
        if (Math.abs(away()) >= 25) { var most = 0; repeat(12) { tick(200); most = maxOf(most, ghost()) }; shoot("02-key-lost"); assertTrue("the ghost finger came back", most > 0) } else fail("the roaming finger went home by luck; choose another path") }
    /** The rating note, pinned up only for someone who has come back and finished things. It goes for good once used. */
    @Test fun theRatingNoteIsQuiet() { start(); act { b.beginner() }; assertTrue(!sees("Rate on Play")); act { live(3) }; repeat(4) { act { b.go(Place.Table); b.sound(true) }; saved(); act { brain = make(5) } }; shoot("43-rate"); assertTrue(words(), sees("Rate on Play")); tap("Rate on Play"); assertEquals("rate", asked.last()); assertTrue(!sees("Rate on Play")) }

    /** An old, short phone: everything still fits, drawn a little smaller. */
    @Config(sdk = [35], qualifiers = "w320dp-h568dp-xhdpi")
    @Test fun itFitsOnASmallPhone() { start(); shoot("small-1-key"); act { b.onward() }; for (n in listOf("small triangle, turned", "small level", "long thin", "long rectangle", "small kite", "big diamond")) tap(n, 200); tap("big diamond"); shoot("small-2-groups"); act { b.onward() }; tap("slanted triangle"); tick(900); shoot("small-3-half"); act { b.onward() }; act { b.heardAbout("", setOf(Life.ART, Life.FARM)); b.onward() }; shoot("small-4-there"); act { b.onward() }; shoot("small-5-why"); act { b.beginner() }; shoot("small-6-table") }

    /** The longest rule a topic may give, in big letters: the way on is still in sight. */
    @Config(sdk = [35], qualifiers = "w320dp-h568dp-xhdpi")
    @Test fun theWayOnIsNeverPushedOffTheScreen() { letters = 1.3f; rule.mainClock.autoAdvance = false; brain = Brain(listOf(Dummy("g01", rule = "In a triangle with a square corner, the squares on the two short sides together cover as much as the square on the long side, however it is turned.")), Store(files.root) { null }, Random(1)) { time }
        rule.setContent { view = LocalView.current; val d = LocalDensity.current; CompositionLocalProvider(LocalDensity provides Density(d.density, letters)) { App(b, phone, false) } }; tick(); act { b.beginner() }; act { b.open(b.doors[0]) }; tap("right"); shoot("small-7-closing"); assertTrue(b.place is Place.Closing); assertTrue(inSight("What's next?")); tap("What's next?"); assertEquals(Place.Table, b.place) }

    /** A tablet lying on its side: nothing is stretched across it, and nothing is lost. */
    @Config(sdk = [35], qualifiers = "w1280dp-h800dp-xhdpi")
    @Test fun aTabletKeepsThingsWithinReach() { start(); shoot("wide-1-key"); act { b.onward() }; shoot("wide-2-groups"); act { b.onward(); b.onward() }; shoot("wide-3-likes"); act { b.beginner() }; shoot("wide-4-table"); act { b.open(b.doors[0]) }; tap("right"); shoot("wide-5-closing"); act { b.go(Place.Book) }; shoot("wide-6-book"); act { b.go(Place.Noticed) }; shoot("wide-7-noticed") }

    /** With the phone's keyboard up, the letters keep their size, and what is being typed and the way on stay in sight. */
    @Test fun theKeyboardHidesNothing() { start(); act { repeat(3) { b.onward() } }; assertEquals(Beat.LIKES, b.beat); fun tall(t: String) = rule.onAllNodes(hasText(t, substring = true)).fetchSemanticsNodes().first().size.height
        val was = tall("That's me")
        fun keys(px: Int) = act { androidx.core.view.ViewCompat.dispatchApplyWindowInsets(view, androidx.core.view.WindowInsetsCompat.Builder().setInsets(androidx.core.view.WindowInsetsCompat.Type.ime(), androidx.core.graphics.Insets.of(0, 0, 0, px)).setVisible(androidx.core.view.WindowInsetsCompat.Type.ime(), px > 0).build()) }
        keys(600); rule.onAllNodes(androidx.compose.ui.test.hasSetTextAction()).onFirst().performSemanticsAction(SemanticsActions.RequestFocus); tick(); rule.onAllNodes(androidx.compose.ui.test.hasSetTextAction()).onFirst().performSemanticsAction(SemanticsActions.SetText) { it(androidx.compose.ui.text.AnnotatedString("I drive a bus")) }; tick(); shoot("45-keyboard")
        assertEquals(was, tall("That's me")); for (t in listOf("I drive a bus", "That's me")) { val n = rule.onAllNodes(hasText(t, substring = true)).fetchSemanticsNodes().first().boundsInRoot; assertTrue("$t $n", n.bottom <= view.height - 600 && n.height > 20) }; keys(0); tap("That's me"); assertEquals("I drive a bus", b.learner.world.loves) }

    /** Someone who has been here for years. */
    @Test fun aSkyFullOfStars() { val plan = Regex("\"id\":\\s*\"(g\\d\\d)\".*?\"world\":\\s*\"([^\"]+)\"", RegexOption.DOT_MATCHES_ALL).findAll(File("../docs/topics.json").readText()).map { Dummy(it.groupValues[1], world = it.groupValues[2]) }.toList(); val day = time / 86_400_000.0
        Store(files.root) { null }.also { s -> s.save(Learner.fresh().copy(placed = true, skills = plan.filter { it.info.id !in listOf("g09", "g23", "g28", "g38") }.associate { it.info.id to Skill(2.2, 0.3, 40.0, day - 1, 14, 13, 5) })); s.settle() }
        rule.mainClock.autoAdvance = false; brain = Brain(plan, Store(files.root) { null }, Random(1)) { time }; rule.setContent { view = LocalView.current; App(b, phone, false) }; tick(); act { b.go(Place.Sky) }; assertEquals(34, b.canDo().size); tap("Topic g10"); shoot("37-sky-full") }

    // ---- the picture people share ----

    @Test fun theSharedPictureIsWhole() { val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        for ((n, c) in listOf("a" to Card("A rule I found", listOf("The three corners of a triangle always make a straight line.", "∠A + ∠B + ∠C = 180°")), "b" to Card("A rule I found", listOf("In a triangle with a square corner, the squares on the two short sides together cover as much as the square on the long side, however the triangle is turned and however thin it gets.", "a² + b² = c², so c = √(a² + b²)")), "c" to Card("A rule I found", listOf("A circle is every point at one distance."))))
            File(System.getProperty("shots") ?: "build/shots", "share-$n.png").also { it.parentFile!!.mkdirs() }.outputStream().use { o -> val p = ShareCard.draw(ctx, c); assertEquals(ShareCard.W, p.width); p.compress(Bitmap.CompressFormat.PNG, 90, o) }
        assertTrue(ctx.packageName in ShareCard.message(ctx, "x")) }
}
