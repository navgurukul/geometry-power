package org.navgurukul.geometry

import android.content.Context
import org.navgurukul.geometry.core.Json
import org.navgurukul.geometry.core.l
import org.navgurukul.geometry.core.learn.Around
import org.navgurukul.geometry.core.learn.Learner
import org.navgurukul.geometry.core.learn.Params
import org.navgurukul.geometry.core.learn.RateCard
import org.navgurukul.geometry.core.n
import org.navgurukul.geometry.core.s
import org.navgurukul.geometry.kit.Keepsake
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

/** A rule the learner found, and the topic it came from. */
data class Page(val topic: String, val keep: Keepsake)

/** Everything besides what the app believes about the learner. */
data class Shelf(val pages: List<Page> = emptyList(), val sound: Boolean = true, val rate: RateCard = RateCard(), /** How far into the first minutes someone is. */ val beat: Int = 0) {
    fun json() = Json.write(mapOf("pages" to pages.map { mapOf("t" to it.topic, "w" to it.keep.words, "s" to it.keep.symbols, "e" to it.keep.example) }, "sound" to sound, "beat" to beat,
        "rate" to listOf(rate.opens, rate.finished, rate.closed, if (rate.rated) 1 else 0, rate.waitUntil)))
    companion object {
        /** A damaged part costs only itself: one spoilt page never takes the rest of the Rule Book with it. Null means it is no shelf at all, and the caller looks for an older one. */
        fun read(json: String): Shelf? = try { val o = Json.obj(json); val r = o.l("rate").map { (it as? Number)?.toInt() }
            fun page(p: Any?): Page? { val m = p as? Map<*, *> ?: return null; val (t, w, s, e) = listOf("t", "w", "s", "e").map { m[it] as? String ?: "" }; return if (t.isBlank() || w.isBlank()) null else Page(t, Keepsake(w, s, e)) }
            if (o["pages"] !is List<*>) null else Shelf(o.l("pages").mapNotNull(::page),
                o["sound"] != false, if (r.size == 5 && null !in r) RateCard(r[0]!!, r[1]!!, r[2]!!, r[3] == 1, r[4]!!) else RateCard(), o.n("beat")) } catch (_: RuntimeException) { null }
    }
}

/** What came of opening a saved copy. [says] is for the learner. */
sealed class Copy(val says: String) {
    class Whole(val learner: Learner, val shelf: Shelf, says: String = "Here is your copy, just as you left it.") : Copy(says)
    data object FromAlgebra : Copy("This copy is from Algebra Power, so open it in that app. Nothing here has changed.")
    data object FromLater : Copy("This copy is from a newer Geometry Power. Update the app, then open it again.")
    data object NotOurs : Copy("I can't read this file, so nothing here has changed. A copy from this app is called 'geometry-power'.")
}

/**
 * Files on the phone, private to the app. Each save goes to a new file that then replaces the old one, and the one before is kept,
 * so a phone that dies mid-save loses one step, not everything.
 */
class Store(private val dir: File, private val asset: (String) -> String?) {
    constructor(ctx: Context) : this(ctx.filesDir, { n -> try { ctx.assets.open(n).bufferedReader().use { it.readText() } } catch (_: IOException) { null } })
    private val io = Executors.newSingleThreadExecutor()
    private val log = File(dir, "learning-log.jsonl")
    val params: Params by lazy { asset("params.json")?.let(Params::read) ?: Params() }

    /** The newest file that can still be read: the save itself, one that was finished but not yet moved into place, or the one before. */
    private fun <T> load(name: String, read: (String) -> T?): T? = listOf(name, "$name.new", "$name.old").map { File(dir, it) }.firstNotNullOfOrNull { f -> try { if (f.exists()) read(f.readText()) else null } catch (_: IOException) { null } }
    /** What still waits to be written. A second save of the same thing before the first is written takes its place. */
    private val waiting = ConcurrentHashMap<String, String>()
    private fun save(name: String, text: String) { waiting[name] = text; io.execute { val t = waiting.remove(name) ?: return@execute; try {
        val f = File(dir, name); val new = File(dir, "$name.new")
        // On the disk for certain before the old one makes way: a battery that dies here must not leave an empty file.
        FileOutputStream(new).use { it.write(t.toByteArray()); it.flush(); it.fd.sync() }
        if (f.exists()) { File(dir, "$name.old").delete(); f.renameTo(File(dir, "$name.old")) }; new.renameTo(f)
    } catch (_: IOException) { /* the phone is full: carry on, the next save may fit */ } } }
    /** Waits until all that was saved is on the disk. */
    fun settle() { io.submit { }.get() }

    fun learner() = load("learner.json") { Learner.read(it, params) }
    fun save(l: Learner) = save("learner.json", l.json())
    fun shelf() = load("shelf.json", Shelf::read) ?: Shelf()
    fun save(s: Shelf) = save("shelf.json", s.json())
    /** The hours someone keeps: in a file of their own, in neither the log nor a saved copy. */
    fun around() = load("around.json", Around::read) ?: Around()
    fun save(a: Around) = save("around.json", a.json())

    fun log(line: String) = io.execute { try {
        // Keeps the newest 2 MB or so: months of learning.
        if (log.length() > 2_500_000) { val ls = log.readLines(); log.writeText(ls.drop(ls.size / 4).joinToString("\n", postfix = "\n")) }
        log.appendText(line + "\n")
    } catch (_: IOException) { } }
    /** The log to share, in mixed order so it doesn't tell a story of someone's days. */
    fun logToShare(): String { settle(); return if (log.exists()) log.readLines().shuffled().joinToString("\n") else "" }

    /** One file holding everything, to move to another phone. */
    fun backup(l: Learner, s: Shelf) = Json.write(mapOf(KEY to FORMAT, "learner" to l.json(), "shelf" to s.json()))
    /** Reads a saved copy. One from Algebra Power looks much the same inside, but its topics are other topics, so it is never opened here. */
    fun restore(text: String): Copy = try { val o = Json.obj(text); when {
        KEY !in o -> if (SISTER in o) Copy.FromAlgebra else Copy.NotOurs
        o.n(KEY) > FORMAT -> Copy.FromLater
        else -> { val l = Learner.read(o.s("learner"), params); val s = Shelf.read(o.s("shelf"))
            if (l == null) Copy.NotOurs else if (s == null) Copy.Whole(l, Shelf(), "Here is your copy. Its Rule Book was damaged, so that part is empty.") else Copy.Whole(l, s) } } } catch (_: RuntimeException) { Copy.NotOurs }
    fun erase() { waiting.clear(); io.submit { listOf("learner.json", "shelf.json", "around.json").flatMap { listOf(it, "$it.old", "$it.new") }.forEach { File(dir, it).delete() }; log.delete() }.get() }

    private companion object { const val KEY = "geometry-power"; const val FORMAT = 1
        /** The key our sister app writes: known here only so that its copies can be turned away kindly. */
        const val SISTER = "algebra-power" }
}
