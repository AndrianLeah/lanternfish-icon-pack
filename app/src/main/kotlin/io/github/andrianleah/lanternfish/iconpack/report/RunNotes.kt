package io.github.andrianleah.lanternfish.iconpack.report

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * How a run was when it last wrote: the [section] that showed, for how many [seconds] it had run, how much memory was free, and
 * whether it was [onScreen]. With a [trace] an error closed it.
 */
data class LastRun(
    val pid: Int,
    val version: String,
    val section: String?,
    val seconds: Int,
    val freeMb: Int,
    val at: Long,
    val onScreen: Boolean,
    val trace: Trace?,
)

/**
 * What this run writes down for the next, in one small file of [folder]; and what the last one did, in [before]. Reading and
 * writing never fail: what can't be read is as if it weren't there. Called from several threads, and only [save] and
 * [crashed] wait for the disk.
 */
internal class RunNotes(
    private val folder: File,
    private val now: () -> Long,
    private val elapsed: () -> Long,
) {
    private val file = File(folder, "run")

    /** Held while the file is written. Whoever holds it may take this object's own lock, never the other way round. */
    private val writing = Any()
    private var run: LastRun? = null
    private var began = 0L
    private var hasShown = false

    /** The last run that showed anything, once this one has begun. */
    var before: LastRun? = null
        private set

    @Synchronized
    fun begin(pid: Int, version: String) {
        before = quietly { read(file.readText()) }
        began = elapsed()
        run = LastRun(pid, version, section = null, seconds = 0, freeMb = 0, at = now(), onScreen = false, trace = null)
    }

    /** The screen is about to show. */
    fun shown() = change { it.copy(onScreen = true) }

    /** A section shows, by its [name] alone. */
    fun section(name: String) = change { it.copy(section = name, onScreen = true) }

    fun memory(freeMb: Int) = change { it.copy(freeMb = freeMb) }

    /** Nothing of the pack shows any more. */
    fun left() = change { it.copy(onScreen = false) }

    /** An error closes the pack: it is written down at once, and nothing after it. */
    fun crashed(trace: Trace, freeMb: Int) {
        change { it.copy(trace = trace, freeMb = freeMb) }
        save()
    }

    @Synchronized
    private fun change(to: (LastRun) -> LastRun) {
        val before = run?.takeIf { it.trace == null } ?: return
        val after = to(before).copy(seconds = ((elapsed() - began) / 1000).toInt(), at = now())
        hasShown = hasShown || after.onScreen
        run = after
    }

    /**
     * A run that showed nothing, as when a launcher asks for the pack or an update ends, leaves the file as it is: the next one that a person
     * opens has still to hear of the last that they saw.
     */
    fun save() {
        synchronized(writing) {
            val run = worthSaving() ?: return
            try {
                folder.mkdirs()
                file.writeWhole(textOf(run))
            } catch (_: IOException) {
                // A full disk: the next start knows nothing of this run.
            }
        }
    }

    @Synchronized
    private fun worthSaving() = run?.takeIf { hasShown || it.trace != null }
}

/** Whole or not at all: the TV may be unplugged at any time, and its disk full. */
internal fun File.writeWhole(text: String) {
    val new = File(parentFile, "$name.new")
    try {
        new.writeText(text)
        Files.move(new.toPath(), toPath(), StandardCopyOption.REPLACE_EXISTING)
    } finally {
        new.delete()
    }
}

private const val FORM = "1"
private const val END = "end"

private fun textOf(run: LastRun) = buildList {
    add(FORM)
    add(run.pid)
    add(run.version)
    add(run.section.orEmpty())
    add(run.seconds)
    add(run.freeMb)
    add(run.at)
    add(run.onScreen)
    addAll(run.trace?.lines.orEmpty())
    add(END)
}.joinToString("\n")

private fun read(text: String): LastRun? {
    val lines = text.split('\n')
    if (lines.first() != FORM || lines.last() != END) return null
    val (pid, version, section, seconds, free) = lines.drop(1)
    val (at, onScreen) = lines.drop(6)
    return LastRun(
        pid.toInt(), version, section.ifEmpty { null }, seconds.toInt(), free.toInt(), at.toLong(), onScreen.toBooleanStrict(),
        lines.subList(8, lines.lastIndex).takeIf { it.isNotEmpty() }?.let(::Trace),
    )
}
