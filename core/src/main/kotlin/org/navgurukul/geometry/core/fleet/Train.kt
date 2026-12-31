package org.navgurukul.geometry.core.fleet

import org.navgurukul.geometry.core.learn.Params
import java.io.File

/** Laptop or server side: `tools/train.sh logs-folder`. Reads shared logs, writes better starting numbers only if they are better. */
fun main(args: Array<String>) {
    val out = File(args[0]); val now = out.takeIf { it.exists() }?.let { Params.read(it.readText()) } ?: Params()
    val files = args.drop(1).map(::File).flatMap { f -> if (f.isDirectory) f.walk().filter { it.isFile }.toList() else listOf(f) }
    // The same file sent twice counts once. Odd lines are skipped, and one file can't outweigh a crowd.
    val events = files.map { it.readLines() }.distinctBy { it.sorted().hashCode() }.flatMapIndexed { i, ls -> ls.mapNotNull(Event::read).take(5000).map { it to i } }
    val r = Trainer.train(now, events.map { it.first }, events.map { it.second }) // one file is one phone
    println("${files.size} files, ${r.events} lines."); r.notes.forEach(::println)
    r.params?.let { out.writeText(it.toJson()); println("Wrote version ${it.version} to $out. Run the tests, then ship it in the next release.") }
}
