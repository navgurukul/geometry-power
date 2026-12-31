package org.navgurukul.geometry.bench

import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement
import kotlin.concurrent.thread

/**
 * Names a test that never ends. A loop that runs for ever cannot be interrupted, so after [minutes] the whole test run is stopped, but first it says which test it was and where it is.
 * Without this, all one sees after a long wait is that something timed out.
 */
class Watch(private val minutes: Int = if (System.getenv("CI") == null) 4 else 16) : TestRule {
    override fun apply(base: Statement, d: Description) = object : Statement() { override fun evaluate() { val me = Thread.currentThread(); var over = false
        val dog = thread(isDaemon = true, name = "watch") { try { Thread.sleep(minutes * 60_000L) } catch (_: InterruptedException) { return@thread }
            if (!over) { println("STUCK ${d.displayName} has run for $minutes minutes. It is here:"); me.stackTrace.filter { "navgurukul" in it.className }.take(12).forEach { println("STUCK     at $it") }; System.out.flush(); Runtime.getRuntime().halt(3) } }
        try { base.evaluate() } finally { over = true; dog.interrupt() } } }
}
