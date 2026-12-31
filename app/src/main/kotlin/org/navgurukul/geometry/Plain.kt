package org.navgurukul.geometry

import org.navgurukul.geometry.core.fleet.Event
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sense
import kotlin.math.abs

/** The learning log in words anyone can read, line for line, so a person knows what they would be handing over. */
object Plain {
    /** Null for a line this version cannot read. [title] names a topic, [way] a way of teaching in it. */
    fun say(line: String, title: (String) -> String?, way: (String, String) -> String?): String? { val e = Event.read(line) ?: return null
        val about = title(e.topic)?.let { "'$it'" } ?: if (e.topic == "start") "the first few minutes" else "a topic"
        return when (e.kind) {
            "try" -> { val look = Look.NAMES.filter { e.v(it) >= 0.5 }.mapNotNull { LOOKS[it] }.take(2)
                "A question about $about: ${if (e.v("ok") > 0.5) "right" else "not right"}, ${took(e.v("sec"))}${if (e.v("h") > 0) ", with help" else ""}.${if (look.isEmpty()) "" else " The figure was ${look.joinToString(" and ")}."}" }
            "turn" -> "A figure turned by about ${Math.round(e.v("deg"))}°, seen through ${took(e.v("sec"))}."
            "eye" -> "${Sense.entries.find { it.name == e.t["sense"] }?.let { WHAT[it] } ?: "Something"} judged by eye in $about: ${miss(e.v("miss"))}."
            "worked" -> "Later, with no help, a question about $about: ${if (e.v("ok") > 0.5) "right" else "not right"}. It had been taught by '${way(e.topic, e.t["way"] ?: "") ?: "one of our ways"}'."
            "unjudged" -> "One way of teaching $about was never checked later."
            else -> null
        } }
    /** The log keeps times only as steps: 0, 3, 6, 12, 25, 50, 100, 200 seconds. */
    private fun took(sec: Double) = when { sec < 3 -> "in a moment"; sec < 6 -> "in a few seconds"; sec < 90 -> "in about ${Math.round(sec)} seconds"; else -> "after some minutes" }
    private fun miss(m: Double) = when { abs(m) < 0.03 -> "just right"; abs(m) < 0.12 -> "a little too ${if (m > 0) "big" else "small"}"; abs(m) < 0.4 -> "too ${if (m > 0) "big" else "small"}"; else -> "far too ${if (m > 0) "big" else "small"}" }
    private val WHAT = mapOf(Sense.ANGLE to "An angle", Sense.LENGTH to "A length", Sense.AREA to "An amount", Sense.VOLUME to "How much it holds")
    private val LOOKS = mapOf("tilt" to "turned", "thin" to "long and thin", "upsideDown" to "upside down", "noBase" to "standing on a corner", "small" to "small", "unmarked" to "without marks", "crowded" to "among other lines")
}
