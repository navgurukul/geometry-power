package org.navgurukul.geometry.bench

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.junit.Assert.*
import org.junit.Test
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Approach
import org.navgurukul.geometry.core.learn.TopicInfo
import org.navgurukul.geometry.core.learn.Trait
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.*
import org.navgurukul.geometry.kit.geo.*
import org.robolectric.annotation.Config
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt
import kotlin.random.Random

/** A topic that teaches nothing: its screens show what a hand did to them. */
private object Pretend : Topic {
    override val info = TopicInfo("g99", "Pretend", "none", emptyList(), listOf("grow", "dial", "tilt", "grip", "tall", "wordy").mapIndexed { i, s -> Approach(s, s, setOf(Trait.entries[i]), depth = if (i > 3) 3..4 else 1..3) }, listOf("a", "b", "c", "d"))
    override val hook = "What did the hand do?"; override val words = "test"; override val can = "You can trust a test"
    private data class Sum(val n: Int) : Problem { override val family = "f${n % 4}"; override val difficulty = n / 100.0; override val answer = "$n"; override val bugAnswers = mapOf("a" to "${n + 1}") }
    override fun problem(rng: Random, difficulty: Double, world: World): Problem = Sum((difficulty * 100).roundToInt())
    @Composable override fun Poster(modifier: Modifier) = Box(modifier)
    @Composable override fun Repair(stage: Stage, bug: String) = Teach(stage, "grow")
    @Composable override fun Play(stage: Stage) = Teach(stage, "dial")
    @Composable override fun Prove(stage: Stage) = Ask(stage, Sum(1))
    @Composable override fun Ask(stage: Stage, problem: Problem) = MainButton(problem.answer, { stage.answered(problem, problem.answer); stage.done() })
    @Composable override fun Teach(stage: Stage, approach: String) { when (approach) {
        "grow" -> { var on by remember { mutableStateOf(false) }; val far = remember { Animatable(0f) }; LaunchedEffect(on) { if (on) far.animateTo(1f, tween(300, easing = LinearEasing)) }; Column { Say("${(far.value * 100).roundToInt()} percent"); MainButton("Grow", { on = true }) } }
        "dial" -> { var sum by remember { mutableDoubleStateOf(0.0) }; var was by remember { mutableDoubleStateOf(0.0) }; var mid by remember { mutableStateOf(Offset.Zero) }; fun dir(o: Offset) = Math.toDegrees(atan2((mid.y - o.y).toDouble(), (o.x - mid.x).toDouble()))
            Column { Say("turned ${sum.roundToInt()}"); Box(Modifier.size(300.dp).testTag("dial").onSizeChanged { mid = Offset(it.width / 2f, it.height / 2f) }.finger({ was = dir(it); true }, { at, _ -> val d = dir(at); sum += (d - was + 540).mod(360.0) - 180; was = d })) } }
        "tilt" -> { val t by rememberTilt(); Say("rolled ${t?.roll?.roundToInt()}, firm in g22: ${stage.knows("g22")}") }
        "grip" -> { var turn by remember { mutableDoubleStateOf(0.0) }; var grow by remember { mutableDoubleStateOf(1.0) }; val plot = remember { Plot(Rect(0f, 0f, 720f, 1200f), Span(P(0, 0), P(18, 30))) }
            Box(Modifier.fillMaxSize().testTag("sheet").grip({ plot }) { turn = it.turn; grow = it.grow }) { Say("turned ${turn.roundToInt()}, grown ${(grow * 100).roundToInt()}") } }
        "wordy" -> { var hit by remember { mutableStateOf("") }; Column { Say("Look here. Now there. Is it 5? Yes, 5."); Say("1. ? cm $hit"); MainButton("anticlockwise", { hit = "anti" }); MainButton("clockwise", { hit = "plain"; stage.done(Keepsake("w", "Done")) }); Box(Modifier.size(28.dp, 200.dp)) { QuietButton("Squeezed", {}) } } }
        else -> { var low by remember { mutableIntStateOf(0) }; Column { MainButton("Lower", { low += 90 }); Box(Modifier.height((440 + low).dp)); MainButton("At the end", {}) } }
    } }
}

class BenchTest : TopicBench(Pretend) {
    /** A 300 ms movement started by a tap is over 400 ms after it, and halfway after 150. */
    @Test fun aTapIsNoticedBeforeTimePasses() { open(Mode.TEACH, "grow"); tapOn("Grow"); assertTrue(words(), sees("100 percent")); open(Mode.TEACH, "grow"); tapOn("Grow", ms = 150); val at = words().substringBefore(" percent").toInt(); assertTrue("$at", at in 45..75) }
    @Test fun aFingerGoesRoundADial() { for (by in listOf(400.0, -90.0, 7.0)) { open(Mode.TEACH, "dial"); roundOn("dial", by, from = 90.0); val got = words().substringAfter("turned ").toInt(); assertTrue("$by: $got", abs(got - by) <= 1) }
        open(Mode.TEACH, "dial"); roundOn("dial", 30.0, r = 100f, hold = true); letGo(); roundOn("dial", 30.0, r = 200f); assertTrue(words(), sees("turned 60")) }
    @Test fun twoFingersTwist() { open(Mode.TEACH, "grip"); twistOn("sheet", turn = 50.0, grow = 1.4); assertTrue(words(), sees("turned 50, grown 140")); twoOn("sheet", first = { center to center }, second = { center + Offset(100f, 0f) to center + Offset(200f, 0f) }); assertTrue(words(), sees("turned 0, grown 200")) }
    @Test fun thePhoneCanBeTiltedWhileAScenePlays() { val tilt = mutableStateOf<Tilt?>(Tilt(5.0, 40.0)); open(Mode.TEACH, "tilt", tilting = tilt, knows = setOf("g22")); assertTrue(words(), sees("rolled 5, firm in g22: true")); tilt.value = Tilt(-20.0, 40.0); tick(); assertTrue(words(), sees("rolled -20")); open(Mode.TEACH, "tilt", tilt = Tilt(9.0, 0.0)); assertTrue(words(), sees("rolled 9, firm in g22: false")) }
    @Test fun hintsNameWhatIsWrong() { open(Mode.TEACH, "wordy"); val all = faults(2f); assertTrue("$all", all.any { it.startsWith("4 sentences") } && all.any { "Squeezed" in it && "middle of a word" in it }); open(Mode.TEACH, "grow"); assertEquals(emptyList<String>(), faults(2f)) }
    @Test fun theExactNameIsTappedFirst() { val h = open(Mode.TEACH, "wordy"); assertTrue(offers("clockwise") && !offers("clock") && sees("clock")); tapOn("clockwise"); assertTrue(words(), sees("plain") && h.done); tapOn("anti"); assertTrue(sees("cm anti")) }
    @Test fun aQuestionCanBeChosen() { val q = Pretend.problem(Random(1), 0.77, World()); assertEquals("77", open(Mode.ASK, problem = q).problem!!.answer); assertTrue(sees("77")); assertEquals("40", open(Mode.ASK).problem!!.answer) }
    /** Work done aside must come back on the main thread, as on a phone. Otherwise a tap at that very moment now and then shows too late. */
    @Test fun workDoneAsideComesBackOnTheMainThread() { val main = Thread.currentThread(); val back = java.util.concurrent.ConcurrentLinkedQueue<Thread>()
        put { repeat(20) { LaunchedEffect(Unit) { withContext(Dispatchers.Default) { Thread.sleep(30) }; back += Thread.currentThread() } } }
        var k = 0; while (back.size < 20 && k++ < 200) { Thread.sleep(10); tick(16) }
        assertEquals(20, back.size); assertEquals(setOf(main), back.toSet()) }
    /** Fits when it opens, and no longer after something was done: only a test that plays on can see that. */
    @Config(qualifiers = SHORT) @Test fun whatFallsOffAShortPhoneIsSeen() { open(Mode.TEACH, "tall"); fits("at first", "Lower", "At the end"); tapOn("Lower"); assertThrows("squeezed flat", AssertionError::class.java) { fits("later") }; assertThrows("not whole", AssertionError::class.java) { fits("later", "At the end") } }
}
