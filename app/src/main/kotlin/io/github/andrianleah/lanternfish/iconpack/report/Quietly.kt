package io.github.andrianleah.lanternfish.iconpack.report

import kotlinx.coroutines.CancellationException

/** What [block] gives, or null where it fails: for what a report is better without than not there at all. */
internal inline fun <T> quietly(block: () -> T): T? = try {
    block()
} catch (e: CancellationException) {
    throw e
} catch (_: Exception) {
    null
}
