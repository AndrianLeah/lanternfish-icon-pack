package io.github.andrianleah.lanternfish.iconpack

import io.github.andrianleah.lanternfish.iconpack.report.Report
import io.github.andrianleah.lanternfish.iconpack.report.Reports
import java.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow

/** Reports that stand where a test puts them, and remember which were shown and left. */
internal class FakeReports(override val waiting: Boolean = false, last: Report? = null) : Reports {
    override val last = MutableStateFlow(last)

    /** What a start finds, once it has. */
    val found = CompletableDeferred<Report?>()
    val shown = mutableSetOf<Report>()
    val left = mutableListOf<Report>()

    override suspend fun toShow(): Report? = found.await()

    override fun shown(report: Report) {
        shown += report
    }

    override fun left(report: Report) {
        left += report
    }

    override suspend fun now() = NOTHING_CRASHED

    companion object {
        private const val PAGE = "https://andrianleah.github.io/lanternfish-icon-pack/report/#"

        /** The links of the drawings, as long as theirs: a crash on 28 December at 21:14 in Italy, and none. */
        val CRASHED = Report(PAGE + "7".repeat(559), Instant.parse("2026-12-28T20:14:00Z"))
        val NOTHING_CRASHED = Report(PAGE + "7".repeat(121), crashedAt = null)
    }
}
