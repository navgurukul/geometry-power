package org.navgurukul.geometry

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.navgurukul.geometry.core.learn.Around
import org.navgurukul.geometry.core.learn.Course
import org.navgurukul.geometry.core.learn.Diagnose
import org.navgurukul.geometry.core.learn.Director
import org.navgurukul.geometry.core.learn.Evidence
import org.navgurukul.geometry.core.learn.Find
import org.navgurukul.geometry.core.learn.Here
import org.navgurukul.geometry.core.learn.Learner
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.Moment
import org.navgurukul.geometry.core.learn.Note
import org.navgurukul.geometry.core.learn.Placement
import org.navgurukul.geometry.core.learn.Session
import org.navgurukul.geometry.core.learn.Shake
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.Mode
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.Topic
import java.util.TimeZone
import kotlin.random.Random

/** Where the learner is in the app. */
sealed interface Place {
    data object Opening : Place
    data object Placing : Place
    data object Table : Place
    /** Something from the table, being done. [step] counts problems inside it. */
    data class Doing(val moment: Moment, val step: Int = 0) : Place
    /** What just happened, in one line, before the table comes back. */
    data class Closing(val moment: Moment, val keep: Keepsake?, val went: Went = Went()) : Place
    data object Book : Place
    data object Noticed : Place
    /** The ideas that have stayed, as lit stars. */
    data object Sky : Place
    /** Finding something in their own words. */
    data object Asking : Place
    /** The learning log, to read before deciding to hand it over. */
    data object Log : Place
}

/** How something went: answers given, how many were right with no help, how many whole days since this topic was last met, and whether the rule was new to the Rule Book. */
data class Went(val tried: Int = 0, val right: Int = 0, val days: Int = 0, val new: Boolean = false)

/** What the first minutes hold, in order. Each is one screen with one thing to do, and each can be skipped. */
enum class Beat { KEYS, GROUPS, HALVES, LIKES, THERE, WHY, BEFORE }

/** Holds the learner and joins the topics to the engine. No screen decides anything about learning; it asks here. */
class Brain(val topics: List<Topic>, private val store: Store, val rng: Random = Random.Default, private val clock: () -> Long = System::currentTimeMillis) {
    private val byId = topics.associateBy { it.info.id }
    // Topics missing from this build simply don't exist for the engine.
    val course = Course(topics.map { t -> t.info.copy(prereqs = t.info.prereqs.filter { it in byId }) })
    private val director = Director(course, rng)
    var shelf by mutableStateOf(store.shelf().let { it.copy(rate = it.rate.copy(opens = it.rate.opens + 1)) }); private set
    var learner by mutableStateOf(store.learner() ?: mended(shelf)); private set
    var place by mutableStateOf<Place>(if (learner.placed) Place.Table else Place.Opening); private set
    var doors by mutableStateOf<List<Moment>>(emptyList()); private set
    var placing by mutableStateOf<Placement?>(null); private set
    var turn by mutableIntStateOf(0); private set
    /** Something to tell the learner once, such as what came of opening a saved copy. */
    var word by mutableStateOf<String?>(null); private set
    /** A saved copy that can be opened, waiting for a yes, because it would take the place of what is here. */
    var offered by mutableStateOf<Copy.Whole?>(null); private set
    /** True while the phone is being shaken about by a walk or a bus. */
    var moving by mutableStateOf(false); private set
    private var session = Session()
    private var began = clock()
    private var wrongHere = 0; private var triedHere = 0; private var rightHere = 0; private var away = 0
    private val shake = Shake()
    // This sitting: what was known of their habits when it began, when that was, and when the app was last put away.
    private var habits = store.around(); private var since = habits; private var sat = clock(); private var gone = 0L

    init { store.save(shelf); if (learner.placed) deal() }
    /** Nothing readable is left of what the app believed. The Rule Book still says what they have done, so nobody who has one starts from the door again. */
    private fun mended(s: Shelf): Learner { val new = Learner.fresh(store.params); val had = s.pages.map { it.topic }.filter { course.has(it) }.toSet(); if (had.isEmpty() && s.rate.finished == 0) return new
        val from = Placement.begin(course, -0.4); return Placement(course, from.known.mapValues { (id, p) -> if (id in had) maxOf(p, 0.7) else p }, had.toList()).into(new, now).copy(met = had) }
    val now get() = clock() / 86_400_000.0
    operator fun get(id: String) = byId.getValue(id)

    private fun keep(l: Learner) { learner = l; store.save(l) }
    private fun keep(s: Shelf) { shelf = s; store.save(s) }
    private fun deal() { doors = if (topics.isEmpty()) emptyList() else director.table(learner, session, now, here()) }
    /** The hour of the day on this phone, 0 to 24. Used here and forgotten: it is in no log. */
    private fun hour(at: Long) = ((at + TimeZone.getDefault().getOffset(at)) % 86_400_000L) / 3_600_000.0
    private fun here() = Here(habits.stay(hour(clock()), (clock() - sat) / 60_000.0), shake.moving)

    // Coming and going

    /** The app was put away. The sitting is noted at once, since the phone may close the app for good. */
    fun left() { gone = clock(); since = habits.after(hour(sat).toInt(), (gone - sat) / 60_000.0); store.save(since) }
    /** The app is back. After a few minutes away it is the same sitting; after longer a new one, with a new table. */
    fun back() { if (gone == 0L) return; val apart = clock() - gone; gone = 0L; if (apart in 0..5 * 60_000L) return
        habits = since; sat = clock(); session = Session(); if (place == Place.Table) deal() }
    /** One reading of how the phone is held. */
    fun feel(ms: Long, roll: Double, pitch: Double) { shake.hear(ms, roll, pitch); if (shake.moving != moving) moving = shake.moving }

    /** The doors stay as they were for someone who only looked at the Rule Book or the sky. After doing something, there are new ones. */
    fun go(p: Place) { val looked = place in LOOKS; if (p == Place.Table && (!looked || doors.isEmpty())) deal(); word = null; offered = null; place = p }
    /** Something the screens learnt from the phone and the learner should know. */
    fun tell(words: String) { word = words }

    // The first five minutes

    val beat get() = Beat.entries[shelf.beat.coerceIn(0, Beat.entries.size - 1)].let { if (it == Beat.THERE && likes().isEmpty()) Beat.WHY else it }
    /** On to the next thing, whether this one was done or skipped. With nothing said about their world there is nothing to show from it. */
    fun onward() { var n = beat.ordinal + 1; if (Beat.entries.getOrNull(n) == Beat.THERE && likes().isEmpty()) n++; if (n < Beat.entries.size) keep(shelf.copy(beat = n)) else beginner() }
    /** The phone's back button: to the thing before. */
    fun earlier() { var n = beat.ordinal - 1; if (Beat.entries.getOrNull(n) == Beat.THERE && likes().isEmpty()) n--; keep(shelf.copy(beat = n.coerceAtLeast(0))) }
    fun turnedKeys(turns: List<Double>, thought: List<Long>, short: List<Boolean>) = keep(Keys.learn(learner, turns, thought, short))
    fun grouped(seen: List<Groups.Rule>) = keep(Groups.learn(learner, seen))
    fun halved(parts: Halves.Parts) = keep(Halves.learn(learner, parts) { store.log(it.line()) })
    fun came(why: Why) = keep(learner.copy(world = learner.world.copy(goal = why.name)))
    val why get() = Why.entries.find { it.name == learner.world.goal }

    /** What they picked, and what they said in their own words. [dropped] was picked before and is no longer. Saying the same twice changes nothing. */
    fun heardAbout(said: String, picked: Set<Life>, dropped: Set<Life> = emptySet()) { val w = learner.world; keep(learner.copy(world = w.copy(weights = w.weights + picked.associateWith { maxOf(w.weight(it), LIKED) } + dropped.associateWith { 0.3 }).let { if (said.trim().take(120) == it.loves) it else it.hear(said) })) }
    fun likes(l: Life) = learner.world.weight(l) >= 2
    /** The parts of life that matter most to them, as far as they have said: at most three. */
    fun likes() = Life.entries.filter(::likes).sortedByDescending { learner.world.weight(it) }.take(3)
    fun like(l: Life, on: Boolean) = keep(learner.copy(world = learner.world.copy(weights = learner.world.weights + (l to if (on) LIKED else 0.3))))
    /** New to all this: straight to the table, with the first things first. */
    fun beginner() { placing = Placement.begin(course, -0.4); placed() }
    fun startPlacing(start: Double) { placing = Placement.begin(course, start); place = Place.Placing; if (placing?.next() == null) placed() }
    /** One placing answer; null means "not sure", which is a real answer. */
    fun placingAnswer(id: String, right: Boolean) { placing = placing?.after(id, right); turn++; if (placing?.next() == null) placed() }
    /** Back out of the questions, to say again what they have met. Nothing answered so far is held against them. */
    fun unplaced() { placing = null; place = Place.Opening }
    /** Enough is known, or enough was asked. */
    fun placed() { val p = placing ?: Placement.begin(course, 0.0); keep(p.into(learner, now)); placing = null; go(Place.Table) }

    // Doing things

    fun open(m: Moment) {
        triedHere = 0; wrongHere = 0; rightHere = 0; began = clock(); turn++; word = null
        // Only what they once got right can be "still there".
        away = learner.skill(m.topic).let { if (it.right + it.kept == 0 || it.last.isNaN()) 0 else (now - it.last).toInt().coerceAtLeast(0) }
        if (m is Moment.Teach) { keep(Director.begun(learner, m, course, now) { store.log(it.line()) }) }
        place = Place.Doing(m)
    }
    fun ask(id: String) = open(director.teach(learner, id, session, now, "You asked for this.", here()))
    /** Topics that fit a learner's own words. */
    fun find(said: String) = Find.topics(said, topics.associate { it.info.id to "${it.info.title} ${it.words} ${it.can}" }).take(4)

    private fun rounds(m: Moment) = when (m) { is Moment.Recall -> 3; is Moment.Mix -> 4; else -> 1 }
    fun topicAt(d: Place.Doing) = d.moment.let { if (it is Moment.Mix && d.step % 2 == 1) it.other else it.topic }

    /** Of four candidate problems, the one whose answer would tell the app most about this learner. */
    fun problem(id: String): Problem { val t = this[id]; val d = learner.difficulty(course, id, now)
        return Diagnose.mostTelling(List(4) { t.problem(rng, d, learner.world) }, t.info.bugs.associateWith { learner.bug(id, it) }) { it.answer to it.bugAnswers }!! }

    /** The look the present activity is meant to work on, when it has one. */
    private val lean get() = (place as? Place.Doing)?.moment.let { (it as? Moment.Repair)?.look ?: (it as? Moment.Recall)?.look }
    fun stage(id: String, mode: Mode, still: Boolean, onEvidence: (Evidence) -> Unit = ::heard, onDone: (Keepsake?) -> Unit) = Stage(mode, learner.world, rng, still, 1 - learner.firm(id, now, Learner.READY),
        level = { learner.difficulty(course, id, now, stretch = if (mode == Mode.PROVE) -0.05 else 0.0) }, mood = { learner.mood.flow }, doubt = { learner.bug(id, it) }, report = onEvidence, finish = onDone, topic = id, clock = clock,
        depth = learner.depth(course, id).at, poser = { stretch -> learner.sight.next(rng, stretch, lean) }, room = { s, truth -> learner.gauge(s).slack(truth) },
        estimate = { s, said, truth -> keep(learner.estimated(id, s, said, truth) { store.log(it.line()) }) }, tracing = { learner.turning.helps }, shaken = { moving }, firm = { course.has(it) && learner.firm(it, now, Learner.READY) > 0.75 })

    private fun heard(e: Evidence) { triedHere++; if (!e.correct) wrongHere++ else if (e.hints == 0) rightHere++; keep(learner.after(e, course, now) { store.log(it.line()) }) }

    /** The topic says its activity is over. */
    fun finished(d: Place.Doing, keepsake: Keepsake?) {
        if (place != d) return
        if (d.step + 1 < rounds(d.moment)) { turn++; place = d.copy(step = d.step + 1); return }
        val m = d.moment
        if (m is Moment.Repair) keep(learner.copy(bugs = learner.bugs + ("${m.topic}.${m.bug}" to learner.bug(m.topic, m.bug) * 0.5)))
        keep(Director.looked(learner, m))
        leave(m)
        val new = keepsake != null && shelf.pages.none { it.keep.words == keepsake.words }
        if (new) keep(shelf.copy(pages = shelf.pages + Page(m.topic, keepsake!!)))
        keep(shelf.copy(rate = shelf.rate.copy(finished = shelf.rate.finished + 1)))
        place = Place.Closing(m, keepsake, Went(triedHere, rightHere, away, new))
    }
    /** The learner chose to stop. That is fine, and says little. */
    fun stop(d: Place.Doing) { leave(d.moment); go(Place.Table) }
    private fun leave(m: Moment) {
        val mins = ((clock() - began) / 60_000.0).coerceIn(0.0, 30.0); val bad = triedHere >= 2 && wrongHere * 2 > triedHere
        session = Session(session.minutes + mins, session.done + Director.key(m), if (bad) session.failed + (m.topic to (session.failed[m.topic] ?: 0) + 1) else session.failed, m)
    }

    // What the learner can see and change

    /** Ideas that have stayed: firm, and shown at least once without help after a day or more away. A good first day is not yet that. */
    fun canDo() = topics.filter { director.solid(learner, it.info.id, now) && learner.skill(it.info.id).kept > 0 }
    fun quiet(id: String) = learner.skill(id).recall(now) < 0.8
    /** What the app has noticed, each with the belief behind it. */
    fun notes(): List<Note> = learner.notes() + listOfNotNull(habits.note(hour(clock()))?.let { Note(HOURS, it) })
    /** "That's not me." */
    fun notMe(n: Note) { if (n.about == HOURS) { habits = habits.forget(hour(clock())); store.save(habits) } else keep(learner.notMe(n)) }
    fun sound(on: Boolean) = keep(shelf.copy(sound = on))
    fun rated() = keep(shelf.copy(rate = shelf.rate.copy(rated = true)))
    fun rateLater() = keep(shelf.copy(rate = shelf.rate.later()))
    fun logToShare() = store.logToShare()
    fun backup() = store.backup(learner, shelf)
    /** True when it was a copy this app can open. Either way [word] says what happened. Over anything already learnt here, it asks first. */
    fun restore(text: String): Boolean { val c = store.restore(text); offered = null
        if (c !is Copy.Whole) word = c.says else if (shelf.pages.isEmpty() && learner.skills.values.none { it.tries > 0 }) accept(c) else { word = null; offered = c }
        return c is Copy.Whole }
    /** Puts the copy in the place of what is here. */
    fun accept(c: Copy.Whole) { keep(c.learner.copy(placed = true)); keep(c.shelf); session = Session(); go(Place.Table); deal(); word = c.says }
    fun decline() { offered = null }
    fun erase() { store.erase(); learner = Learner.fresh(store.params); shelf = Shelf(); session = Session(); habits = Around(); sat = clock(); placing = null; word = null; offered = null; doors = emptyList(); place = Place.Opening }
    /** Some of the log in plain words, and a few lines just as they are, so nobody has to guess what is in it. */
    fun logInWords(): Pair<List<String>, List<String>> { val ls = store.logToShare().lines().filter { it.isNotBlank() }
        return ls.mapNotNull { l -> Plain.say(l, { byId[it]?.info?.title }, { t, w -> byId[t]?.info?.approaches?.find { it.id == w }?.title }) }.distinct().take(12) to ls.take(3) }

    private companion object { const val HOURS = "hours"
        /** How much a part of life counts once they have picked it. Untouched it is 0.5. */
        const val LIKED = 3.5
        /** Places to look at things, where nothing about the learner's knowing changes. */
        val LOOKS = setOf(Place.Book, Place.Noticed, Place.Sky, Place.Asking, Place.Log, Place.Table) }
}
