package io.github.andrianleah.lanternfish.iconpack.report

/** Writes down an error that nobody caught, then leaves it to whoever closed the pack for it until now. */
internal class Catcher(private val notes: RunNotes, private val freeMb: () -> Int) {
    fun install() {
        val before = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                notes.crashed(traceOf(error), free())
            } catch (_: Throwable) {
                // No memory even for this. The pack closes all the same.
            }
            before?.uncaughtException(thread, error)
        }
    }

    /** An endless recursion can have more places than the memory holds: its name is still worth writing down. */
    private fun traceOf(error: Throwable) = try {
        error.trace()
    } catch (_: OutOfMemoryError) {
        Trace(listOf(error.javaClass.name))
    }

    /** With no memory left, asking how much there is fails too: the error is still worth writing down. */
    private fun free(): Int = try {
        freeMb()
    } catch (_: Throwable) {
        0
    }
}
