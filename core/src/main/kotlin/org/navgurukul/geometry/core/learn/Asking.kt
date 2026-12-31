package org.navgurukul.geometry.core.learn

/** When to show the small "rate this app" card: after it has really helped, never twice after a no-no. Kept plain so it can be tested. */
data class RateCard(val opens: Int = 0, val finished: Int = 0, val closed: Int = 0, val rated: Boolean = false, val waitUntil: Int = 3) {
    val show get() = !rated && closed < 2 && opens >= waitUntil && finished >= 2
    fun later() = copy(closed = closed + 1, waitUntil = opens + 6)
}

/** Finds topics from a learner's own words, on the phone: "circles confuse me", "how do i find the area". Allows small spelling slips. */
object Find {
    private val SKIP = setOf("the", "and", "for", "how", "what", "with", "can", "you", "are", "why", "does", "this", "that", "help", "learn", "want", "need", "confuse", "confuses", "understand", "dont", "don", "solve", "find", "maths", "math", "geometry")
    private fun words(s: String) = s.lowercase().split(Regex("[^\\p{L}\\d²°π√∠△∥⟂]+")).filter { it.isNotEmpty() }
    fun near(a: String, b: String): Boolean {
        if (a == b) return true
        if (minOf(a.length, b.length) < 4) return false
        if (a.startsWith(b.take(maxOf(4, b.length - 2))) || b.startsWith(a.take(maxOf(4, a.length - 2)))) return true
        val slips = if (minOf(a.length, b.length) >= 6) 2 else 1
        if (Math.abs(a.length - b.length) > slips || minOf(a.length, b.length) < 5) return false
        val d = Array(a.length + 1) { i -> IntArray(b.length + 1) { j -> if (i == 0) j else if (j == 0) i else 0 } }
        for (i in 1..a.length) for (j in 1..b.length) d[i][j] = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
        return d[a.length][b.length] <= slips
    }
    /** [texts] is topic id to the words that describe it. Best first; empty when nothing fits. */
    fun topics(said: String, texts: Map<String, String>): List<String> {
        val q = words(said).filter { it !in SKIP || said.trim().length < 9 }; if (q.isEmpty()) return emptyList()
        val sets = texts.mapValues { words(it.value).toSet() }
        fun rare(w: String) = 1.0 / (1 + sets.values.count { s -> s.any { near(w, it) } })
        return sets.map { (id, s) -> id to q.sumOf { w -> if (w in s) 2 * rare(w) else if (s.any { near(w, it) }) rare(w) else 0.0 } }.filter { it.second > 0 }.sortedByDescending { it.second }.map { it.first }
    }
}
