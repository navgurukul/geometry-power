package org.navgurukul.geometry.core.learn

import org.navgurukul.geometry.core.Json
import org.navgurukul.geometry.core.d
import org.navgurukul.geometry.core.m
import org.navgurukul.geometry.core.n

/** What a way of teaching is made of. The app learns which of these help THIS learner, so what it finds in one topic carries to the next. */
enum class Trait { HANDS, SEE, STORY, PREDICT, COMPARE, GUIDED, DISCOVER, MAKE, PLAY, EXPLAIN }

/** One way into a topic. [title] is an invitation the learner reads, e.g. "Fold it and see". [depth] is the stages of [Depth] it speaks to: 1..2 for one that shows and names, 3..4 for one that asks why. */
data class Approach(val id: String, val title: String, val traits: Set<Trait>, val minutes: Int = 4, val depth: IntRange = 1..4)

/** What the engine needs to know about a topic. The screens live in the topic's own module. */
data class TopicInfo(
    val id: String, val title: String, val world: String, val prereqs: List<String>,
    val approaches: List<Approach>, val bugs: List<String>, val hasGame: Boolean = true,
    /** The stage of [Depth] its Prove task needs. The task is held back from someone two or more stages below. */
    val prove: Int = 2,
    /** Which of [bugs] comes from being fooled by a look, by the look's name: "tilt" to "mustSitFlat". That bug's repair is then used for the look. */
    val looks: Map<String, String> = emptyMap(),
)

/**
 * Every number the algorithms start from. Ships with the app; better values, worked out from many learners' anonymous
 * logs, can replace it. A learner's own evidence always sits on top and outweighs it as it grows.
 */
data class Params(
    val version: Int = 0,
    /** Added to a topic's or a "topic.family" difficulty, in logits. */
    val difficulty: Map<String, Double> = emptyMap(),
    /** Multiplies how long a topic is remembered at first. */
    val memory: Map<String, Double> = emptyMap(),
    /** Starting belief that a wrong rule is held, by "topic.bug". */
    val bugs: Map<String, Double> = emptyMap(),
    /** Starting value of an approach in a topic, by "topic|approach". */
    val approach: Map<String, Double> = emptyMap(),
    /** Starting value of each [Trait] for a new learner. */
    val traits: Map<String, Double> = emptyMap(),
    /** How much a prerequisite matters, by "topic<prereq", 0 to 1. */
    val links: Map<String, Double> = emptyMap(),
    val targetSuccess: Double = 0.78,
    /** Logits a look costs a new learner, by "tilt" and so on, and how much more it costs in one topic, by "g06.tilt". */
    val looks: Map<String, Double> = emptyMap(),
    /** The usual eye: its bias by "ANGLE", its typical miss by "ANGLE.spread", its pull towards 90° by "ANGLE.bend". Shares, as in [Gauge]. */
    val eye: Map<String, Double> = emptyMap(),
    /** Turning in the mind: "base" (seconds), "rate" (seconds for 100°), "slip" (logits for 100°). */
    val turning: Map<String, Double> = emptyMap(),
    /** The depth a problem family really needs, by "topic.family", 1 to 4. */
    val stage: Map<String, Double> = emptyMap(),
) {
    fun hard(topic: String, family: String, d: Double) = (d.coerceIn(0.0, 1.0) * 5 - 2.5) + (difficulty[topic] ?: 0.0) + (difficulty["$topic.$family"] ?: 0.0)
    fun link(topic: String, pre: String) = links["$topic<$pre"] ?: 0.7
    fun need(topic: String, family: String, said: Int) = stage["$topic.$family"] ?: said.toDouble()
    fun bugPrior(id: String) = bugs[id] ?: 0.15

    fun toJson() = Json.write(mapOf("version" to version, "difficulty" to difficulty, "memory" to memory, "bugs" to bugs, "approach" to approach,
        "traits" to traits, "links" to links, "targetSuccess" to targetSuccess, "looks" to looks, "eye" to eye, "turning" to turning, "stage" to stage))

    companion object {
        /** Reads and clamps: a bad file can make the app a little less sharp, never broken. Null if it isn't a params file. */
        fun read(json: String): Params? = try {
            val o = Json.obj(json)
            fun map(k: String, lo: Double, hi: Double) = o.m(k).mapNotNull { (id, v) -> (v as? Number)?.toDouble()?.takeIf { it.isFinite() }?.let { id to it.coerceIn(lo, hi) } }.toMap()
            if (o["version"] !is Number) null else Params(o.n("version"), map("difficulty", -2.0, 2.0), map("memory", 0.4, 2.5), map("bugs", 0.02, 0.6), map("approach", -0.4, 0.4),
                map("traits", -0.4, 0.4), map("links", 0.1, 1.0), o.d("targetSuccess", 0.78).coerceIn(0.65, 0.9),
                map("looks", -1.0, 3.0), map("eye", -0.4, 0.8).filter { (k, v) -> !k.endsWith(".spread") || v >= 0.03 }.mapValues { (k, v) -> if (k.endsWith(".spread")) v else v.coerceAtMost(0.4) }, map("turning", 0.0, 20.0).mapValues { (k, v) -> when (k) { "base" -> v.coerceAtLeast(1.0); "rate" -> v.coerceAtMost(8.0); else -> v.coerceAtMost(2.0) } }, map("stage", 1.0, 4.0))
        } catch (_: IllegalArgumentException) { null } catch (_: IndexOutOfBoundsException) { null }
    }
}
