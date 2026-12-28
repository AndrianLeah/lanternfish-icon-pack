package io.github.andrianleah.lanternfish.iconpack.report

/** Writes down an error that nobody caught, then leaves it to whoever closed the pack for it until now. */
internal class Catcher(private val notes: RunNotes, private val freeMb: () -> Int) {
    fun install() {
        val before = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                notes.crashed(error.trace(), free())
            } catch (_: Throwable) {
                // No memory even for this. The pack closes all the same.
            }
            before?.uncaughtException(thread, error)
        }
    }

    /** With no memory left, asking how much there is fails too: the error is still worth writing down. */
    private fun free(): Int = try {
        freeMb()
    } catch (_: Throwable) {
        0
    }
}
