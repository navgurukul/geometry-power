package org.navgurukul.geometry.kit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import org.navgurukul.geometry.core.learn.Evidence
import org.navgurukul.geometry.core.learn.Flow
import org.navgurukul.geometry.core.learn.Form
import org.navgurukul.geometry.core.learn.Gauge
import org.navgurukul.geometry.core.learn.Hand
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Scene
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.core.learn.Thing
import org.navgurukul.geometry.core.learn.TopicInfo
import org.navgurukul.geometry.core.learn.World
import kotlin.math.abs
import kotlin.random.Random

/**
 * One problem with its answer worked out by code. [answer] and [bugAnswers] use one text form, so they can be compared.
 * [bugAnswers] says what each wrong rule would give here; leave out rules that don't apply.
 */
interface Problem {
    val family: String
    /** 0 is the gentlest, 1 the hardest. */
    val difficulty: Double
    val answer: String
    val bugAnswers: Map<String, String>
}

/** Something the learner takes away, kept in their Rule Book: said in words, written in symbols, with the example that showed it. */
data class Keepsake(val words: String, val symbols: String = "", val example: String = "")

/** Why a topic is on screen. */
enum class Mode { TEACH, ASK, PROVE, REPAIR, PLAY }

/**
 * A topic's line to the app while it is on screen. A topic never decides what comes next and never stores anything about
 * the learner: it shows, listens, reports what happened here, and says when it is finished.
 */
@Stable
class Stage(
    val mode: Mode,
    val world: World,
    val rng: Random = Random.Default,
    /** True when the phone asks for less movement. Show end states instead of long animations. */
    val still: Boolean = false,
    /** 1 for someone new to this topic, 0 for someone at home in it. */
    val novice: Double = 0.5,
    private val level: () -> Double = { 0.4 },
    private val mood: () -> Flow = { Flow.SMOOTH },
    private val doubt: (String) -> Double = { 0.0 },
    private val report: (Evidence) -> Unit = {},
    private val finish: (Keepsake?) -> Unit = {},
    private val topic: String = "",
    private val clock: () -> Long = System::currentTimeMillis,
    /** How deep to talk and ask, fixed while this is on screen: 1 how things look, 2 what is true of them, 3 how those truths link, 4 why it must be so. */
    val depth: Int = 2,
    private val poser: (stretch: Double) -> Look = { Look(tilt = 0.4) },
    private val room: (Sense, Double) -> Double = { s, truth -> Gauge(s).slack(truth) },
    private val estimate: (Sense, Double, Double) -> Unit = { _, _, _ -> },
    private val tracing: () -> Boolean = { false },
    private val shaken: () -> Boolean = { false },
    private val firm: (String) -> Boolean = { false },
) {
    private var since = clock()
    private var ended = false

    /** The difficulty to aim for right now. Read it again before each new problem: it moves with the learner. */
    fun level() = level.invoke()
    /** How it is going. Use it to change the picture or offer help. Never show it. */
    fun flow() = mood.invoke()
    /** How strongly the app suspects one of this topic's wrong rules, 0 to 1. */
    fun suspects(bug: String) = doubt(bug)
    /** A real-feeling setting from the learner's own world. Pass only parts of life that suit the idea. */
    fun scene(vararg allowed: Life): Scene = world.scene(world.pick(rng, allowed.toList()), rng)

    /** A real thing of this shape with true-to-life sizes, from the learner's own world when it has one: a plate, a field, a ramp. [rough]: one that only looks so, as a samosa looks like a triangle. */
    fun thing(form: Form, rough: Boolean = false): Thing = world.thing(form, rng, rough)

    /**
     * How the next figure should sit, chosen to stretch this learner's eye a little. Take a new one for every figure:
     * `val ps = stage.pose().pose(corners, stage.rng)`. Report what was really drawn: `answered(…, look = Look.of(ps))`.
     */
    fun pose(): Look = poser(when (flow()) { Flow.STUCK -> 0.1; Flow.STRETCHED -> 0.35; Flow.BORED -> 0.9; else -> 0.55 })
    /** How far from [truth] an honest estimate by this learner may be and still be right. In degrees for ANGLE, else in the units of [truth]. */
    fun slack(sense: Sense, truth: Double) = room(sense, truth)
    /** How far apart choices must be for this learner's eye. */
    fun gap(sense: Sense, truth: Double) = 2 * room(sense, truth)
    /** Call once for every estimate by eye. True when it is close enough for this learner. The answer itself still goes to [answered], when it was one. */
    fun estimated(sense: Sense, said: Double, truth: Double): Boolean { val near = abs(said - truth) <= slack(sense, truth) + 1e-9; estimate(sense, said, truth); return near }
    /** Whether to put tracing paper within reach. */
    val offersTracing: Boolean get() = tracing() || flow() == Flow.STUCK
    /** True while the phone is being shaken by a walk or a bus. Then don't ask for a tilt of the phone, and give the finger larger grips. */
    val moving: Boolean get() = shaken()
    /** Whether this learner already stands firm in another topic, such as "g22". Keep a way in or a problem that leans on it back until then. */
    fun knows(topicId: String): Boolean = firm(topicId)
    /** What a drag seems to be for: a list of (milliseconds, x, y), with the play area [size] wide in the same units. */
    fun hand(trail: List<Triple<Number, Number, Number>>, size: Double = 320.0) = Hand.read(trail, size)

    /** Call when a question appears, so thinking time is measured from there. */
    fun asked() { since = clock() }

    /**
     * Call once per real answer. [given] in the same text form as the problem's answers. [guess] is the chance of being right by luck.
     * [look]: how the figure was drawn, whenever the question was about a figure. [stage]: how deep the question goes, 1 to 4, as in [depth].
     * [turned]: degrees something had to be turned in the mind. These three keep the app from blaming the topic for a hard look, a deep question or a big turn.
     */
    fun answered(p: Problem, given: String, correct: Boolean = given == p.answer, hints: Int = 0, guess: Double = 0.0, sure: Double? = null, look: Look? = null, stage: Int? = null, turned: Double? = null) {
        report(Evidence(topic, p.family, p.difficulty, correct, clock() - since, hints, given, p.answer, p.bugAnswers, guess, sure, mode == Mode.PROVE || mode == Mode.ASK, look, stage?.coerceIn(1, 4), turned))
        since = clock()
    }
    /** Call once, when the learner taps to leave a finished activity. */
    fun done(keep: Keepsake? = null) { if (!ended) { ended = true; finish(keep) } }
}

/** One sub-topic of geometry, taught in its own ways. Each lives in its own module with interactions made for its idea alone. */
interface Topic {
    val info: TopicInfo
    /** A question that makes someone want to touch this, with no topic name in it. Shown on the table. */
    val hook: String
    /** Plain words people might type when they want this: "round, wheel, circle, radius". */
    val words: String
    /** "You can …" once this is firm, in the learner's terms. */
    val can: String

    /** A small living picture of the idea for the table. Fills [modifier]; no text; must be calm. */
    @Composable fun Poster(modifier: Modifier)
    /** One way in, by its id from [info]. Ends with stage.done(Keepsake(…)). */
    @Composable fun Teach(stage: Stage, approach: String)
    /** The experience that breaks one wrong rule. */
    @Composable fun Repair(stage: Stage, bug: String)
    /** The game. */
    @Composable fun Play(stage: Stage)

    /** A fresh problem near [difficulty]. */
    fun problem(rng: Random, difficulty: Double, world: World): Problem
    /** One problem, no teaching: answer it, see why, tap on. Calls answered() once and then done(). */
    @Composable fun Ask(stage: Stage, problem: Problem)
    /** A transfer task, unlike the practice, with no hints. Calls answered() and then done(). */
    @Composable fun Prove(stage: Stage)
}
