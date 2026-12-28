package io.github.andrianleah.lanternfish.iconpack.report

import android.app.Activity
import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.os.Bundle
import android.os.Process
import android.os.SystemClock
import java.io.File
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Keeps [notes] as the pack's screen comes, shows its sections and goes, with the memory that is free on the TV. That is
 * asked for and written down in the [background], one thing after another: on the main thread the screen may be moving.
 */
class RunWatch internal constructor(
    internal val notes: RunNotes,
    private val freeMb: () -> Int,
    private val background: CoroutineScope,
) {
    private var showing = 0
    private var asking: Job? = null

    internal fun follow(app: Application) = app.registerActivityLifecycleCallbacks(Comings())

    /** A section shows, by its [name] alone: never what it lists. */
    fun section(name: String) {
        notes.section(name)
        keep()
    }

    private fun keep() = background.launch { keepNow() }

    private fun keepNow() {
        notes.memory(freeMb())
        notes.save()
    }

    /** `ThemeActivity` ends before it starts: a launcher that asks for the pack leaves the notes as they are. */
    private inner class Comings : Application.ActivityLifecycleCallbacks {
        override fun onActivityStarted(activity: Activity) {
            showing++
            notes.shown()
            keep()
            if (asking == null) {
                asking = background.launch {
                    while (isActive) {
                        delay(BETWEEN)
                        keepNow()
                    }
                }
            }
        }

        override fun onActivityStopped(activity: Activity) {
            showing--
            if (showing > 0) return
            asking?.cancel()
            asking = null
            notes.left()
            keep()
        }

        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
        override fun onActivityResumed(activity: Activity) = Unit
        override fun onActivityPaused(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
        override fun onActivityDestroyed(activity: Activity) = Unit
    }

    private companion object {
        val BETWEEN = 30.seconds
    }
}

/**
 * Reads how the last run went, and has this one written down for the next, its errors too. To be called before anything else
 * of [app], with the [version] that runs.
 */
fun watchRun(app: Application, version: String): RunWatch {
    val notes = RunNotes(reportFolder(app), System::currentTimeMillis, SystemClock::elapsedRealtime)
    notes.begin(Process.myPid(), version)
    val freeMb = { memoryOf(app).availMem.inMb() }
    Catcher(notes, freeMb).install()
    return RunWatch(notes, freeMb, CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))).also { it.follow(app) }
}

/** What the pack keeps of how it ran: it stays on this TV. */
internal fun reportFolder(context: Context) = File(context.noBackupFilesDir, "report")

/** The TV's memory, not the pack's share of it. */
internal fun memoryOf(context: Context) =
    ActivityManager.MemoryInfo().also { context.getSystemService(ActivityManager::class.java).getMemoryInfo(it) }

internal fun Long.inMb() = (this shr 20).toInt()
