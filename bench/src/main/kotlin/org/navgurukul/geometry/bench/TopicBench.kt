package org.navgurukul.geometry.bench

import android.graphics.Bitmap
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.navgurukul.geometry.core.learn.Evidence
import org.navgurukul.geometry.core.learn.Gauge
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.core.learn.Sight
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.Mode
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.Topic
import org.navgurukul.geometry.kit.geo.LocalGlide
import org.navgurukul.geometry.kit.geo.LocalTilt
import org.navgurukul.geometry.kit.geo.Tilt
import org.navgurukul.geometry.kit.onSlip
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.random.Random

/** What a topic told the app while it was open. */
class Heard { val answers = ArrayList<Evidence>(); var done = false; var keep: Keepsake? = null
    /** Estimates by eye: what was judged, what was said, what is true. */
    val estimates = ArrayList<Triple<Sense, Double, Double>>()
    /** How many times the topic asked how a figure should sit. */
    var poses = 0
    /** The same, when the last answer was given: a figure posed after it belongs to the next task. */
    var posesThen = 0
    /** The question that [TopicBench.open] asked, in Mode.ASK. */
    var problem: Problem? = null
    /** How it was opened: how deep the learner thinks (1..4), and whether movement is off. A play-through may need to know. */
    var depth = 2; var still = false }

/**
 * Every topic's test class extends this. It checks the problems, opens every screen on a small phone, takes a picture of
 * each into build/shots, taps about at random to find crashes, and checks nothing runs off the side. Add your own
 * tests that play through your interactions with [open], [tick], [rule] and [shoot].
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi")
abstract class TopicBench(protected val topic: Topic) {
    @get:Rule(order = 0) val host = Host()
    @get:Rule(order = 2) val watch = Watch()
    /** From junit4.v2: with the older one, work done aside (Dispatchers.Default) ends on its own thread, not on the main one, and now and then a tap shows too late. */
    @get:Rule(order = 1) val rule = createComposeRule()
    private var show by mutableStateOf<@Composable () -> Unit>({})
    private var turn by mutableIntStateOf(0)
    /** How big the learner has set the letters: 1.3 to play on with large ones. */
    protected var font by mutableStateOf(1f)
    /**
     * For each way in, by id, a play-through to its end: `mapOf("ring" to { h -> tapOn("Rings"); …; tapToTheEnd(h, "Go on") })`. Give one for every way:
     * [m_everyWayCanBeFinished] then plays each with and without movement, at the shallowest and the deepest it says it speaks to.
     */
    protected open val walks: Map<String, (Heard) -> Unit> = emptyMap()
    private var started = false; private val slipped = HashSet<String>()
    private lateinit var view: View

    /** Puts a screen up fresh and lets [ms] pass. */
    fun put(ms: Long = 1200, content: @Composable () -> Unit) {
        show = content; turn++
        if (!started) { started = true; rule.mainClock.autoAdvance = false
            onSlip = { px -> val w = words().take(90); if (slipped.add(w)) println("SAY slip: the scene moved ${(px / view.resources.displayMetrics.density).toInt()}dp on the screen under the finger, so what it aims at slides away: $w") }
            rule.setContent { view = LocalView.current; val d = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(d.density, font), LocalGlide provides false) { key(turn) { Box(Modifier.fillMaxSize().background(Ella.bg)) { show() } } } } }
        settle(); tick(ms) // the new screen must exist before its time starts
    }
    /** Lets time pass, frame by frame. What was just done is noticed first, so whatever it sets moving has the whole of [ms]. */
    fun tick(ms: Long = 400) { notice(); var left = ms; while (left > 0) { rule.mainClock.advanceTimeBy(minOf(64, left)); left -= 64 }; settle() }
    /** Lets the last change be measured and drawn; without it a picture shows the screen before. */
    private fun settle() = repeat(2) { notice(); rule.mainClock.advanceTimeByFrame() }
    private fun notice() { rule.waitForIdle(); org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle() }
    /** Every word on screen. Words drawn on a Canvas by hand are not among them. */
    fun words(): String = rule.onAllNodes(SemanticsMatcher("text") { it.config.getOrNull(SemanticsProperties.Text) != null }).fetchSemanticsNodes().joinToString(" | ") { it.config[SemanticsProperties.Text].joinToString { t -> t.text } }
    /** The same, and in brackets what a screen reader would say of the rest: to read in a failure message. */
    fun onScreen(): String = rule.onAllNodes(SemanticsMatcher("text") { it.config.getOrNull(SemanticsProperties.Text) != null || it.config.getOrNull(SemanticsProperties.ContentDescription) != null }).fetchSemanticsNodes().joinToString(" | ") { it.config.getOrNull(SemanticsProperties.Text)?.joinToString { t -> t.text } ?: "[${it.config[SemanticsProperties.ContentDescription].joinToString()}]" }

    /**
     * Opens part of the topic with a made-up learner. [level] is the difficulty the app would ask for, [depth] how deep they think (1..4),
     * [look] how every figure should sit (null: the usual mix), [slack] how far off an estimate may be (null: a new learner's own),
     * [problem] the question to ask in Mode.ASK (null: one the topic makes up; either way it is in [Heard.problem]),
     * [tilt] how the phone is pretended to be held ([tilting]: the same, for a test that tilts it while the scene runs), [tracing] whether they need tracing paper, [knows] the other topics they are firm in.
     */
    fun open(mode: Mode, way: String = "", level: Double = 0.4, seed: Int = 1, ms: Long = 1200, suspect: String? = null, still: Boolean = false, depth: Int = 2, look: Look? = null, slack: Double? = null, tilt: Tilt? = null, tracing: Boolean = false, knows: Set<String> = emptySet(), tilting: State<Tilt?>? = null, problem: Problem? = null): Heard {
        val heard = Heard().also { it.depth = depth; it.still = still }; val r = Random(seed); val w = World(mapOf(Life.entries.random(r) to 6.0))
        val s = Stage(mode, w, r, still, 0.6, { level }, doubt = { if (it == suspect) 0.8 else 0.1 }, report = { heard.answers += it; heard.posesThen = heard.poses }, finish = { heard.done = true; heard.keep = it }, topic = topic.info.id,
            depth = depth, poser = { stretch -> heard.poses++; look ?: Sight.fresh().next(r, stretch) }, room = { q, truth -> slack ?: Gauge.fresh(q).slack(truth) }, estimate = { q, said, truth -> heard.estimates += Triple(q, said, truth) }, tracing = { tracing }, firm = { it in knows })
        put(ms) { CompositionLocalProvider(LocalStill provides still, LocalTilt provides if (tilting != null) tilting.value else tilt) { when (mode) { Mode.TEACH -> topic.Teach(s, way); Mode.REPAIR -> topic.Repair(s, way); Mode.PLAY -> topic.Play(s); Mode.PROVE -> topic.Prove(s); Mode.ASK -> topic.Ask(s, androidx.compose.runtime.remember { (problem ?: topic.problem(r, level, w)).also { heard.problem = it } }) } } }
        return heard
    }
    /** Saves what is on screen to build/shots/<name>.png and prints what looks wrong with it as SAY lines. Look at the picture. */
    fun shoot(name: String): File {
        faults(view.resources.displayMetrics.density).forEach { println("SAY $name: $it") }
        val b = Bitmap.createBitmap(view.rootView.width, view.rootView.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.rootView.draw(android.graphics.Canvas(b)) }
        val f = File(System.getProperty("shots") ?: "build/shots", "$name.png"); f.parentFile!!.mkdirs(); f.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 90, it) }
        return f
    }
    private val tappable = SemanticsMatcher("can be tapped") { it.config.getOrNull(SemanticsActions.OnClick) != null && !it.config.contains(SemanticsProperties.Disabled) }
    /** Taps things at random. Finds crashes and dead ends, not teaching faults. */
    fun wander(steps: Int, r: Random, until: () -> Boolean = { false }) { repeat(steps) {
        if (until()) return
        val n = rule.onAllNodes(tappable).fetchSemanticsNodes().size; if (n == 0) { tick(600); return@repeat }
        rule.onAllNodes(tappable)[r.nextInt(n)].performSemanticsAction(SemanticsActions.OnClick); tick(260) } }
    private fun nothingOffTheSide(where: String) { val w = view.width.toFloat()
        rule.onAllNodes(SemanticsMatcher("has text") { it.config.getOrNull(SemanticsProperties.Text) != null }).fetchSemanticsNodes().forEach { n ->
            val x = n.positionInRoot.x; assertTrue("$where: '${n.config[SemanticsProperties.Text].joinToString()}' runs off the side", x >= -2 && x + n.size.width <= w + 2) } }

    @Test fun a_problemsAreSound() {
        val r = Random(11); val fams = HashSet<String>(); var trap = 0; val n = 1500; var gap = 0.0
        repeat(n) { i -> val want = i / (n - 1.0); val p = topic.problem(r, want, World()); fams += p.family
            assertTrue("difficulty ${p.difficulty}", p.difficulty in 0.0..1.0); assertTrue("empty answer", p.answer.isNotBlank()); gap += Math.abs(p.difficulty - want)
            assertTrue("unknown bug in ${p.bugAnswers.keys}", topic.info.bugs.containsAll(p.bugAnswers.keys)); if (p.bugAnswers.any { it.value != p.answer }) trap++ }
        assertTrue("only ${fams.size} families", fams.size >= 4); assertTrue("problems that can reveal a wrong rule: $trap of $n", trap > n / 3); assertTrue("asked-for difficulty is ignored: off by ${gap / n}", gap / n < 0.22)
    }
    @Test fun b_infoIsComplete() {
        assertTrue(topic.info.approaches.size >= 4); assertEquals(topic.info.approaches.size, topic.info.approaches.map { it.id }.toSet().size); assertTrue("approaches too alike", topic.info.approaches.map { it.traits }.toSet().size >= 4)
        assertTrue("a topic id is g01 to g99", Regex("g\\d\\d").matches(topic.info.id)); assertTrue("the depth of a way in runs from 1 to 4", topic.info.approaches.all { !it.depth.isEmpty() && it.depth.first >= 1 && it.depth.last <= 4 } && topic.info.prove in 1..4)
        assertTrue("no way in for someone who goes by looks", topic.info.approaches.any { it.depth.first == 1 }); assertTrue("no way in for someone who asks why", topic.info.approaches.any { it.depth.last >= 3 })
        assertTrue("looks point at unknown looks or bugs: ${topic.info.looks}", topic.info.looks.all { (l, b) -> l in Look.NAMES && b in topic.info.bugs })
        assertTrue(topic.info.bugs.size >= 4); assertTrue(topic.hook.isNotBlank() && topic.words.isNotBlank() && topic.can.startsWith("You can"))
    }
    @Test fun c_everyWayInOpens() { topic.info.approaches.forEach { a -> open(Mode.TEACH, a.id); shoot("teach-${a.id}"); nothingOffTheSide(a.id); wander(25, Random(3)); shoot("teach-${a.id}-later") } }
    @Test fun d_everyRepairOpens() { topic.info.bugs.forEach { b -> open(Mode.REPAIR, b, suspect = b); shoot("repair-$b"); nothingOffTheSide(b); wander(12, Random(4)) } }
    @Test fun e_gameOpens() { open(Mode.PLAY); shoot("play"); nothingOffTheSide("game"); wander(60, Random(5)); shoot("play-later"); open(Mode.PLAY, level = 0.9, seed = 2); shoot("play-hard"); wander(30, Random(6)) }
    @Test fun f_asksAndProves() {
        for ((i, l) in listOf(0.1, 0.5, 0.95).withIndex()) { val h = open(Mode.ASK, level = l, seed = i + 7); shoot("ask-$i"); nothingOffTheSide("ask"); wander(40, Random(i)) { h.done }; assertTrue("ask reports at most one answer, got ${h.answers.size}", h.answers.size <= 1); looksAreTold(h, "ask") }
        val h = open(Mode.PROVE, depth = topic.info.prove); shoot("prove"); nothingOffTheSide("prove"); wander(40, Random(8)); shoot("prove-later"); looksAreTold(h, "prove")
    }
    /** A topic that asks how a figure should sit must say how it sat, or the app blames the topic for what the look did. */
    private fun looksAreTold(h: Heard, where: String) { if (h.posesThen > 0) assertTrue("$where: stage.pose() was used, but no answer says look = Look.of(…)", h.answers.any { it.look != null }) }
    /** The same questions with figures turned, upside down, thin and tiny: nothing may run off the side or crash. */
    @Test fun j_oddLooksFit() { for ((n, k) in WILD) { for (seed in 1..2) { open(Mode.ASK, level = 0.4 * seed, seed = seed, look = k); shoot("look-$n${if (seed == 1) "" else "-$seed"}"); nothingOffTheSide("look $n"); wander(6, Random(seed)) }; for ((i, seed) in APART.take(3).withIndex()) { open(Mode.PROVE, look = k, seed = seed, depth = topic.info.prove); shoot("look-$n-prove${if (i == 0) "" else "-${i + 1}"}"); nothingOffTheSide("prove, look $n") } } }
    /** Ways in and repairs lean too, for a learner whose eye needs it: what sits on a line must still sit on it when the line is steep. */
    @Test fun j_oddLooksFitWhileLearning() { val (n, k) = WILD[0]; for (a in topic.info.approaches) { open(Mode.TEACH, a.id, look = k); shoot("look-$n-${a.id}"); nothingOffTheSide("${a.id}, look $n"); wander(6, Random(2)) }
        for (b in topic.info.bugs) { open(Mode.REPAIR, b, suspect = b, look = k); shoot("look-$n-repair-$b"); nothingOffTheSide("repair $b, look $n") } }
    /** Every way in, at the shallowest and the deepest it says it speaks to. */
    @Test fun k_everyDepthOpens() { for (a in topic.info.approaches) { val said = HashSet<String>(); val ds = setOf(a.depth.first, a.depth.last)
        for (d in ds) { open(Mode.TEACH, a.id, depth = d); said += onScreen(); shoot("depth$d-${a.id}"); nothingOffTheSide("${a.id} at depth $d"); wander(8, Random(d)) }
        if (ds.size > 1 && said.size == 1) println("SAY depth-${a.id}: opens with the same words at depth ${ds.first()} and ${ds.last()}. Someone who already asks why needs a first task of their own") } }
    /** Held flat, upright and on its side: whatever listens to the tilt sensor must cope, and with no sensor there is always a finger way. */
    @Test fun l_anyWayOfHoldingThePhone() { for (t in listOf(Tilt(0.0, 0.0), Tilt(0.0, 85.0), Tilt(-80.0, 10.0), Tilt(35.0, 40.0))) { for (a in topic.info.approaches) { open(Mode.TEACH, a.id, tilt = t, ms = 500); wander(3, Random(1)) }; open(Mode.PLAY, tilt = t, ms = 500); wander(5, Random(2)) } }
    /** Every way in can be played to an honest end, with movement and without, by the play-throughs in [walks]. */
    @Test fun m_everyWayCanBeFinished() { if (walks.isEmpty()) return; assertEquals("a play-through for every way in", topic.info.approaches.map { it.id }.toSet(), walks.keys)
        for (a in topic.info.approaches) for (d in setOf(a.depth.first, a.depth.last)) for (still in listOf(false, true)) { val h = open(Mode.TEACH, a.id, depth = d, still = still); val where = "${a.id} at depth $d${if (still) " with less movement" else ""}"
            try { walks.getValue(a.id)(h) } catch (e: AssertionError) { throw AssertionError("$where: ${e.message}", e) }; assertTrue("$where never finished. On screen: ${onScreen()}", h.done); assertTrue("$where: no keepsake", h.keep != null) } }
    companion object { /** Four seeds whose first draws differ, so that a topic which begins by choosing one of two, three or four things shows them all. */
        private val APART: List<Int> = run { fun first(s: Int) = Random(s).let { r -> Life.entries.random(r); listOf(2, 3, 4).map { n -> Random(s).also { x -> Life.entries.random(x) }.nextInt(n) } }
            generateSequence(1) { it + 1 }.map { a -> (a until a + 12).toList() }.firstNotNullOf { w -> w.indices.flatMap { i -> w.indices.filter { it > i }.flatMap { j -> w.indices.filter { it > j }.flatMap { k -> w.indices.filter { it > k }.map { l -> listOf(w[i], w[j], w[k], w[l]) } } } }
                .firstOrNull { q -> val f = q.map(::first); f.map { it[0] }.toSet().size == 2 && f.map { it[1] }.toSet().size == 3 && f.map { it[2] }.toSet().size == 4 } } }
        /** The smallest space the app ever gives a topic, for `@Config(qualifiers = SHORT)`. */ const val SHORT = "w360dp-h600dp-xhdpi"
        private val WILD = listOf("corner" to Look(tilt = 1.0, noBase = 1.0), "upside" to Look(upsideDown = 1.0, noBase = 1.0, unmarked = 1.0), "thin" to Look(tilt = 0.3, thin = 0.9, crowded = 0.8), "tiny" to Look(tilt = 0.5, small = 1.0)) }
    @Test fun g_bigLettersFit() { font = 1.3f; topic.info.approaches.forEach { a -> open(Mode.TEACH, a.id); shoot("big-${a.id}"); nothingOffTheSide("big ${a.id}") }; open(Mode.PLAY); shoot("big-play"); nothingOffTheSide("big game")
        topic.info.bugs.forEach { b -> open(Mode.REPAIR, b, suspect = b); shoot("big-repair-$b"); nothingOffTheSide("big $b") }
        for ((i, l) in listOf(0.1, 0.5, 0.95).withIndex()) { open(Mode.ASK, level = l, seed = i + 7); shoot("big-ask-$i"); nothingOffTheSide("big ask") }
        for ((i, seed) in APART.withIndex()) { open(Mode.PROVE, seed = seed, depth = topic.info.prove); shoot("big-prove${if (i == 0) "" else "-${i + 1}"}"); nothingOffTheSide("big prove") } }
    /** On a short phone nothing may be cut off at the bottom, unless it can be scrolled to. The app never gives a topic less than 600dp. */
    private fun nothingOffTheEnd(where: String) { val h = view.height; val dp = view.resources.displayMetrics.density
        rule.onAllNodes(tappable).fetchSemanticsNodes().forEach { n -> val y = n.positionInRoot.y + n.size.height
            // A full column does not push its last button off the screen: it squeezes it flat against the edge.
            if ((y > h + 2 || y >= h - 2 && n.size.height < 24 * dp) && generateSequence(n.parent) { it.parent }.none { SemanticsActions.ScrollBy in it.config }) throw AssertionError("$where: '${n.config.getOrNull(SemanticsProperties.Text) ?: n.config.getOrNull(SemanticsProperties.ContentDescription)}' is cut off at the bottom of a short phone") } }
    /**
     * For a test of your own that plays on where [j_fitsAShortPhone] stops: put `@Config(qualifiers = SHORT)` on it, play as usual, and call this after each step. Nothing that can be pressed may be cut off at
     * the bottom unless it can be scrolled to, no words may run off the side, and the words in [whole] must be on screen in full.
     */
    fun fits(where: String, vararg whole: String) { nothingOffTheSide(where); nothingOffTheEnd(where)
        for (t in whole) { val at = rule.onAllNodes(hasText(t, substring = true)).fetchSemanticsNodes(); assertTrue("$where: '$t' is not whole on a short phone. On screen: ${onScreen()}", at.any { val b = it.boundsInRoot; b.height > 12 * view.resources.displayMetrics.density && b.bottom <= view.height + 2 && b.height + 1 >= it.size.height }) } }
    @Config(qualifiers = SHORT) @Test fun j_fitsAShortPhone() {
        topic.info.approaches.forEach { a -> open(Mode.TEACH, a.id); shoot("short-${a.id}"); nothingOffTheEnd(a.id) }; topic.info.bugs.forEach { b -> open(Mode.REPAIR, b, suspect = b); shoot("short-repair-$b"); nothingOffTheEnd("repair $b") }
        for ((i, l) in listOf(0.1, 0.5, 0.95).withIndex()) { open(Mode.ASK, level = l, seed = i + 7); shoot("short-ask-$i"); nothingOffTheEnd("ask") }; for ((i, seed) in APART.withIndex()) { open(Mode.PROVE, seed = seed, depth = topic.info.prove); shoot("short-prove${if (i == 0) "" else "-${i + 1}"}"); nothingOffTheEnd("prove") }; open(Mode.PLAY); shoot("short-play"); nothingOffTheEnd("game")
    }
    /** With "less movement" switched on, everything still opens and works, and shows where things end up. */
    @Test fun i_worksWithLessMovement() { topic.info.approaches.forEach { a -> open(Mode.TEACH, a.id, still = true); shoot("still-${a.id}"); wander(10, Random(9)) }; open(Mode.PLAY, still = true); shoot("still-play"); wander(20, Random(10)) }
    @Test fun h_poster() { put { Box(Modifier.fillMaxSize()) { topic.Poster(Modifier.fillMaxSize()) } }; shoot("poster") }
}
