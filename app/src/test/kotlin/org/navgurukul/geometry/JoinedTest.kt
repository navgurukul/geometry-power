package org.navgurukul.geometry

import android.graphics.Bitmap
import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.navgurukul.geometry.core.fleet.Event
import org.navgurukul.geometry.core.learn.Moment
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.Mode
import org.navgurukul.geometry.ui.App
import org.navgurukul.geometry.ui.Phone
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.random.Random

/** The real topics, joined in the real app. Each topic's own faults are caught in its own module; this catches faults between them. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi")
class JoinedTest {
    @get:Rule(order = 0) val host = org.navgurukul.geometry.bench.Host()
    @get:Rule(order = 1) val rule = createComposeRule()
    @get:Rule(order = 2) val files = TemporaryFolder()
    private val topics = AllTopics.list
    private var time = 1_766_000_000_000L
    private val phone = object : Phone { override fun shareRule(words: String, symbols: String) = Unit; override fun shareLog() = Unit; override fun saveBackup() = Unit; override fun openBackup() = Unit; override fun rate() = Unit; override fun privacy() = Unit; override fun moreApps() = Unit }
    private fun brain(seed: Int) = Brain(topics, Store(files.newFolder()) { null }, Random(seed)) { time }

    /** Topics are built one by one, so some may still be missing. What is here must be in the plan, and whatever has a finished module must have joined the app. */
    @Test fun everyTopicBuiltIsHereAndMatchesThePlan() {
        val rows = Regex("\"id\":\\s*\"(g\\d\\d)\".*?\"world\":\\s*\"([^\"]+)\",\\s*\"title\":\\s*\"([^\"]+)\".*?\"prereqs\":\\s*\\[([^]]*)]", RegexOption.DOT_MATCHES_ALL).findAll(File("../docs/topics.json").readText()).associate { it.groupValues[1] to it.groupValues.drop(2) }
        assertEquals(38, rows.size); val built = File("../topics").listFiles().orEmpty().filter { File(it, "build.gradle.kts").exists() }.map { it.name }.toSet(); val here = topics.map { it.info.id }
        assertTrue("not in the plan: ${built - rows.keys}", rows.keys.containsAll(built)); assertTrue(rows.keys.containsAll(here)); if (System.getProperty("partial") != "yes") assertEquals("built, but not in the app", built, here.toSet()); println("    SAY ${here.size} of ${rows.size} topics are in this build")
        for (t in topics) { val (world, title, pre) = rows.getValue(t.info.id); assertEquals(world, t.info.world); assertEquals(title, t.info.title); assertEquals(t.info.id, Regex("g\\d\\d").findAll(pre).map { it.value }.toSet(), t.info.prereqs.toSet()); assertTrue(t.info.prereqs.all { it < t.info.id }) }
        assertEquals("two topics ask the same opening question", topics.size, topics.map { it.hook }.toSet().size)
    }
    @Test fun eachTopicIsFoundByItsOwnTitle() { val b = brain(1); for (t in topics) assertTrue("'${t.info.title}' finds ${b.find(t.info.title).toList()}", t.info.id in b.find(t.info.title)) }

    /** Made-up learners going through real problems, with no screens: the engine and every topic's generator together. One gets nearly a third of the answers wrong for ever. All of them
     *  still meet every topic, and nobody waits long for something new. How fast they go is theirs, so no day is named by which so much must be met. */
    @Test fun aLongLearningLifeWithRealProblems() {
        if (topics.isEmpty()) return
        for ((seed, good) in listOf(1 to 0.78, 2 to 0.7, 3 to 0.9)) { val b = brain(seed); val r = Random(seed); b.startPlacing(0.0); var n = 0
            while (b.placing?.next() != null && n++ < 40) b.placingAnswer(b.placing!!.next()!!, r.nextDouble() < 0.3)
            assertEquals(Place.Table, b.place); val met = HashSet<String>(); val kinds = java.util.TreeMap<String, Int>(); var day = 0; var new = 0; var wait = 0
            while (met.size < topics.size && day < 10 + 4 * topics.size) { day++; val had = met.size; repeat(12) { val m = b.doors[if (r.nextInt(4) == 0) r.nextInt(b.doors.size) else 0]; kinds.merge(m::class.simpleName!!, 1, Int::plus); b.open(m)
                    while (b.place is Place.Doing) { val d = b.place as Place.Doing; val id = b.topicAt(d); met += id
                        val s = b.stage(id, if (m is Moment.Teach) Mode.TEACH else Mode.ASK, true) { b.finished(d, it) }
                        repeat(if (m is Moment.Teach) 3 else 1) { val p = b.problem(id); time += r.nextLong(4_000, 40_000); val right = r.nextDouble() < good; s.answered(p, if (right) p.answer else p.bugAnswers.values.filter { it != p.answer }.randomOrNull(r) ?: "no idea") }
                        s.done(Keepsake("rule ${met.size}")) }
                    b.go(Place.Table) }; if (met.size > had) new = day; wait = maxOf(wait, day - new); time += 86_400_000L }
            println("    SAY learner $seed, right ${(good * 100).toInt()} times in 100: met ${met.size} of ${topics.size} topics in $day days, waited at most $wait days for a new one, can do ${b.canDo().size}, $kinds")
            assertEquals("never met ${topics.map { it.info.id } - met}", topics.size, met.size); assertTrue("$wait days with nothing new", wait <= 7); assertTrue(b.logToShare().lines().all { Event.read(it) != null }) }
    }

    /** The Rule Book with rules the topics really give, read from their own code (only those written out in full there). Also the store's picture of it. */
    private fun realRules(id: String) = File("../topics/$id/src/main").walkTopDown().filter { it.extension == "kt" }.sorted().flatMap { f ->
        Regex("""Keepsake\("((?:[^"\\$]|\\.)+)",\s*"((?:[^"\\$]|\\.)*)",\s*"((?:[^"\\$]|\\.)*)"\)""").findAll(f.readText()).map { m -> m.groupValues.drop(1).map { it.replace("\\n", "\n").replace("\\\"", "\"") } } }.map { (w, s, e) -> Keepsake(w, s, e) }.toList()

    /** Every topic inside the app's own frame, and the table with real pictures on it. */
    @Test fun topicsFitTheAppsFrame() {
        if (topics.isEmpty()) return
        lateinit var view: View; var b by mutableStateOf(brain(7)); rule.mainClock.autoAdvance = false; rule.setContent { view = LocalView.current; key(b) { App(b, phone, false) } }
        fun tick(ms: Long) { var n = ms; while (n > 0) { rule.mainClock.advanceTimeBy(64); n -= 64 }; repeat(2) { rule.waitForIdle(); org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); rule.mainClock.advanceTimeByFrame() } }
        fun shoot(n: String) { val p = Bitmap.createBitmap(view.rootView.width, view.rootView.height, Bitmap.Config.ARGB_8888); rule.runOnUiThread { view.rootView.draw(android.graphics.Canvas(p)) }; File(System.getProperty("shots") ?: "build/shots", "joined-$n.png").also { it.parentFile!!.mkdirs() }.outputStream().use { p.compress(Bitmap.CompressFormat.PNG, 90, it) } }
        rule.runOnUiThread { b.startPlacing(0.0); b.placed() }; tick(900); shoot("table")
        for (t in topics) { rule.runOnUiThread { b.ask(t.info.id) }; tick(1200); assertTrue(b.place is Place.Doing); shoot(t.info.id) }
        val rules = topics.associate { it.info.id to realRules(it.info.id) }; val told = rules.values.sumOf { it.size }; if (told == 0) return
        rule.runOnUiThread { b = brain(8); b.startPlacing(0.0); b.placed(); for ((id, ks) in rules) ks.minByOrNull { it.words.length }?.let { k -> b.ask(id); val d = b.place as Place.Doing; b.finished(d, k); b.go(Place.Table) } }
        assertEquals(rules.count { it.value.isNotEmpty() }, b.shelf.pages.size); rule.runOnUiThread { b.go(Place.Book) }; tick(900); shoot("book")
    }
}
