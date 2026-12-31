package org.navgurukul.geometry.core.learn

import kotlin.math.exp
import kotlin.random.Random

/** The next thing to do. [why] is said to the learner, so it must be true and plain. */
sealed interface Moment {
    val topic: String; val why: String
    /** Meet or go deeper in a topic through one way of teaching. */
    data class Teach(override val topic: String, val pick: Taste.Pick, val again: Boolean, override val why: String) : Moment
    /** Bring something back just as it starts to fade. With [look], the same questions on figures that lean into the look that fools this learner. */
    data class Recall(override val topic: String, override val why: String, val look: String? = null) : Moment
    /** Two topics that lean on each other, turn about. */
    data class Mix(override val topic: String, val other: String, override val why: String) : Moment
    /** An experience built to break one wrong rule, or, with [look], the hold of a look that fools this learner. */
    data class Repair(override val topic: String, val bug: String, override val why: String, val look: String? = null) : Moment
    data class Play(override val topic: String, override val why: String) : Moment
    /** An unaided task unlike the practice. It judges the teaching, not the learner. */
    data class Prove(override val topic: String, override val why: String) : Moment
}

/** What has happened since the learner opened the app. */
data class Session(val minutes: Double = 0.0, val done: List<String> = emptyList(), val failed: Map<String, Int> = emptyMap(), val last: Moment? = null)

/**
 * Picks each next moment by what it is worth to this learner right now: what they are ready for, what is fading, which
 * wrong rule is in the way, and how they are doing. There is no fixed path through the app.
 */
class Director(private val course: Course, private val rng: Random = Random.Default) {
    data class Option(val moment: Moment, val worth: Double)

    fun ready(l: Learner, id: String, now: Double) = course[id].prereqs.all { p -> l.firm(p, now, Learner.READY) > 1 - 0.5 * l.params.link(id, p) }
    fun solid(l: Learner, id: String, now: Double) = l.skill(id).let { it.tries > 0 && l.firm(id, now, Learner.SOLID) > 0.75 || it.kept >= 2 && l.firm(id, now, Learner.READY) > 0.8 }

    /** Whether the topic's Prove task is within reach: at most one stage above where they think now. Above that it would only show them failing. */
    fun mayProve(l: Learner, id: String) = course[id].prove <= l.depth(course, id).at + 1

    /** The topics open to this learner now, most useful first. */
    fun frontier(l: Learner, now: Double) = course.topics.filter { !solid(l, it.id, now) && ready(l, it.id, now) && l.firm(it.id, now, Learner.SOLID) < 0.75 }
        .sortedByDescending { 1.0 * (course.reach.getValue(it.id)) / course.topics.size + if (l.skill(it.id).tries > 0) 0.35 else 0.0 }
        .ifEmpty { course.topics.filter { !solid(l, it.id, now) }.take(1) }

    /** The four topics worth most now. One of them is always new, if a new one is open: half-learned topics must not fill every place. */
    private fun nearest(l: Learner, now: Double): List<TopicInfo> { val open = frontier(l, now); val near = open.take(4); if (near.size < 4 || near.any { it.id !in l.met }) return near
        return near.take(3) + (open.firstOrNull { it.id !in l.met } ?: near[3]) }

    /**
     * Someone who keeps slipping, however easy the questions, would stand before closed doors for weeks. More of the same seldom helps by then, and an idea may
     * come clear where it is used. So after [DRY] answers with nothing new, the nearest new topic opens anyway, and is worth more with every answer.
     */
    private fun overdue(l: Learner, now: Double): TopicInfo? = if (l.since < DRY) null else course.topics.filter { t -> t.id !in l.met && !solid(l, t.id, now) && t.prereqs.all { it in l.met || l.firm(it, now, Learner.READY) > 0.6 } }
        .maxByOrNull { t -> t.prereqs.minOfOrNull { l.firm(it, now, Learner.READY) } ?: 1.0 }

    /** [around] is how long the learner will likely stay and whether the phone is on the move: what would be cut short is worth less, and a cold test waits for a steady hand. */
    fun options(l: Learner, s: Session, now: Double, around: Here = Here()): List<Option> {
        val out = ArrayList<Option>()
        val tired = (s.minutes / 25).coerceIn(0.0, 1.0)
        val here = Taste.Now(0.5, tired, l.world.clear)
        nearest(l, now).forEachIndexed { i, t ->
            val sk = l.skill(t.id); val fails = s.failed[t.id] ?: 0
            // Two failed tries at one topic in a sitting: strengthen what it stands on instead of pushing again.
            val weak = t.prereqs.minByOrNull { l.firm(it, now, Learner.READY) }
            if (fails >= 2 && weak != null && l.firm(weak, now, Learner.SOLID) < 0.9) {
                val p = pick(l, course[weak], here, now, s, around); out += Option(Moment.Teach(weak, p, true, "A little time here will make '${t.title}' easier."), 1.0); return@forEachIndexed
            }
            val p = pick(l, t, here, now, s, around)
            val fresh = t.id !in l.met
            out += Option(Moment.Teach(t.id, p, !fresh, when { fails > 0 -> "Let's come at it from another side."; fresh && t.prereqs.isEmpty() -> "A good place to start."; fresh && t.prereqs.all { l.skill(it).tries > 0 && l.firm(it, now, Learner.READY) > 0.6 } -> "You have everything you need for this."; fresh -> "Something new, if you like."; else -> "You started this. Here is another way in." }),
                0.85 - 0.12 * i - 0.25 * fails + 0.1 * l.world.clear - 0.25 * tired)
            if (!fresh && l.firm(t.id, now, Learner.READY) > 0.6 && mayProve(l, t.id)) out += Option(Moment.Prove(t.id, "Try this one with no help. It is a little different on purpose."), 0.6 + if (l.credits.any { it.topic == t.id && it.soon < 3 }) 0.25 else 0.0)
        }
        overdue(l, now)?.let { t -> out += Option(Moment.Teach(t.id, pick(l, t, here, now, s, around), false, if (ready(l, t.id, now)) "Something new, if you like." else "Something new. It uses ideas you are still working on."), (0.5 + PULL * (l.since - DRY)).coerceAtMost(1.3)) }
        for ((id, sk) in l.skills) if (course.has(id) && sk.tries + sk.kept > 0) {
            val r = sk.recall(now)
            if (r < 0.92) out += Option(if ((r < 0.75 || l.credits.any { it.topic == id }) && mayProve(l, id)) Moment.Prove(id, if (sk.right + sk.kept > 0 && now - sk.last >= 2) "It has been some days. See if this is still there." else "Try this one with no help. It is a little different on purpose.") else Moment.Recall(id, "Bringing this back now makes it last."),
                (1 - r) * 3.0 * (0.6 + 0.4 * course.reach.getValue(id) / course.topics.size))
            course[id].bugs.map { it to l.bug(id, it) }.filter { it.second > 0.6 }.maxByOrNull { it.second }?.let { (b, p) -> out += Option(Moment.Repair(id, b, "I noticed something in your answers. This will show it to you."), 0.55 + 0.7 * p) }
            if (id in l.met && course[id].hasGame) out += Option(Moment.Play(id, if (l.mood.flow == Flow.BORED) "Want more of a challenge? Here is a game." else "Time to play."),
                // Play is practice in disguise, so it is worth most on something half learned, and little once it is firm.
                0.15 + 0.4 * l.mood.chance(Flow.BORED) + 0.25 * tired + (if (solid(l, id, now)) -0.25 else if (l.firm(id, now, Learner.READY) > 0.6) 0.25 else -0.2) - 0.5 * s.done.count { it.startsWith("Play") })
        }
        // A look that fools someone spoils answers in every topic with figures, so it gets work of its own: a repair made for it
        // where a topic has one, else the topic where it last cost an answer, with figures that lean into it.
        l.sight.worst()?.let { look -> val worth = 0.45 + 0.8 * l.sight.fooled(Look.only(look)); val why = "${Sight.SAY[look]} have fooled your eye before. Let's see how they do it."
            val made = l.met.filter { course.has(it) && look in course[it].looks }.maxByOrNull { if (it == l.sight.where) 99 else course.reach.getValue(it) }
            if (made != null) out += Option(Moment.Repair(made, course[made].looks.getValue(look), why, look), worth) else l.sight.where.takeIf { course.has(it) && it in l.met }?.let { out += Option(Moment.Recall(it, why, look), worth) } }
        val known = l.met.filter { course.has(it) && l.firm(it, now, Learner.READY) > 0.75 }
        for (a in known) for (b in known) if (a < b && a in course[b].prereqs) out += Option(Moment.Mix(b, a, "You know both of these. Switching between them makes them stay longer."), 0.45 - TIRES * s.done.count { it.startsWith("Mix") })
        return out.map { o -> o.copy(worth = o.worth - repeated(o.moment, s) - FITS * around.cut(minutes(o.moment)) - if (around.moving && o.moment is Moment.Prove) 0.4 else 0.0) }.sortedByDescending { it.worth }
    }

    private fun repeated(m: Moment, s: Session): Double {
        val key = key(m); val n = s.done.count { it == key }
        return 0.3 * n + if (s.last != null && s.last::class == m::class && m !is Moment.Teach) 0.18 else 0.0
    }

    /** Teaching a topic the learner asked for, in the way most likely to help them. */
    fun teach(l: Learner, id: String, s: Session, now: Double, why: String, around: Here = Here()) = Moment.Teach(id, pick(l, course[id], Taste.Now(0.5, (s.minutes / 25).coerceIn(0.0, 1.0), l.world.clear), now, s, around), id in l.met, why)

    /** Three doors onto three different topics: the one worth most, and two real alternatives. */
    fun table(l: Learner, s: Session, now: Double, around: Here = Here()): List<Moment> {
        val out = ArrayList<Moment>(); out += next(l, s, now, around)
        for (o in options(l, s, now, around)) if (out.size < 3 && out.none { it.topic == o.moment.topic } && (out.size < 2 || out.any { it::class != o.moment::class } || out[0]::class != o.moment::class)) out += o.moment
        for (o in options(l, s, now, around)) if (out.size < 3 && out.none { it.topic == o.moment.topic }) out += o.moment
        // On the first day little is open yet: what comes nearest to it makes up the three.
        val soon = course.topics.filter { t -> out.none { it.topic == t.id } && !solid(l, t.id, now) }.sortedByDescending { t -> t.prereqs.minOfOrNull { l.firm(it, now, Learner.READY) } ?: 1.0 }
        for (t in soon) if (out.size < 3) out += teach(l, t.id, s, now, "This comes a little later. Have a look now if you like.", around)
        return out
    }

    fun next(l: Learner, s: Session, now: Double, around: Here = Here()): Moment {
        val os = options(l, s, now, around).take(4)
        // Nearly always the best one; close calls are allowed to vary, so days don't feel the same.
        val w = os.map { exp((it.worth - os[0].worth) / 0.07) }; var r = rng.nextDouble() * w.sum()
        for (i in os.indices) { r -= w[i]; if (r <= 0) return os[i].moment }
        return os[0].moment
    }

    private fun pick(l: Learner, t: TopicInfo, here: Taste.Now, now: Double, s: Session, around: Here): Taste.Pick {
        val stale = HashMap<String, Double>()
        // A way in that would be cut short costs a little, so a short stay gets a short way in.
        for (a in t.approaches) around.cut(a.minutes.toDouble()).let { if (it > 0) stale[a.id] = 0.3 * it }
        l.lately.takeLast(12).forEachIndexed { i, k -> val (topic, a) = k.split('|'); if (topic == t.id) stale[a] = (stale[a] ?: 0.0) + 0.10 + 0.02 * i }
        return l.taste.choose(t.id, t.approaches, here.copy(novice = 1 - l.firm(t.id, now, Learner.READY)), l.params, stale, rng, l.depth(course, t.id).at)
    }

    companion object {
        /** Answers with nothing new before the next topic opens by itself, and how much more it is worth with each answer after that. */
        private const val DRY = 90; private const val PULL = 0.005
        /** Mixing helps, but each further mix in a sitting is worth this much less, so it cannot crowd out games, challenges and new ideas. */
        private const val TIRES = 0.06
        /** What it costs, on the scale of [Option.worth], to be cut short for certain. */
        private const val FITS = 0.45
        /** About how long each kind of moment takes. A guess, until sittings say otherwise. */
        fun minutes(m: Moment) = when (m) { is Moment.Teach -> m.pick.approach.minutes.toDouble(); is Moment.Recall -> 1.5; is Moment.Mix, is Moment.Prove -> 2.0; is Moment.Play, is Moment.Repair -> 3.0 }
        /** The kind of a moment, in a word of its own: the release build renames classes, so their names cannot be counted by. */
        fun kind(m: Moment) = when (m) { is Moment.Teach -> "Teach"; is Moment.Recall -> "Recall"; is Moment.Mix -> "Mix"; is Moment.Prove -> "Prove"; is Moment.Play -> "Play"; is Moment.Repair -> "Repair" }
        fun key(m: Moment) = kind(m) + ":" + m.topic
        /** Call when a moment built for a look is over: the app hopes it helped, and watches again. */
        fun looked(l: Learner, m: Moment) = (m as? Moment.Repair)?.look.let { it ?: (m as? Moment.Recall)?.look }?.let { l.copy(sight = l.sight.taught(it)) } ?: l
        /** Call when teaching starts, so it can be credited later. */
        fun begun(l: Learner, m: Moment.Teach, course: Course, now: Double, log: (org.navgurukul.geometry.core.fleet.Event) -> Unit = {}) = l.also { x -> x.credits.filter { it.topic == m.topic && now - it.day > 7 }.forEach { log(org.navgurukul.geometry.core.fleet.Event.unjudged(x, it)) } }.copy(met = l.met + m.topic, since = if (m.topic in l.met) l.since else 0, skills = l.skills + (m.topic to l.skill(m.topic).taught()), depths = if (m.topic in l.depths) l.depths + (m.topic to l.depths.getValue(m.topic).rise(0.04)) else l.depths, lately = (l.lately + "${m.topic}|${m.pick.approach.id}").takeLast(24),
            // A later answer judges the latest teaching of its topic, so two lessons never share one piece of credit.
            credits = (l.credits.filter { it.topic != m.topic } + Credit(m.topic, m.pick.approach.id, m.pick.chance, m.pick.x.asList(), l.skill(m.topic).at(now), l.skill(m.topic).spread, now)).takeLast(60))
    }
}
