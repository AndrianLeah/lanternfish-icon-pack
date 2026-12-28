package io.github.andrianleah.lanternfish.iconpack

import android.app.Application
import android.content.Context
import io.github.andrianleah.lanternfish.iconpack.report.Reports
import io.github.andrianleah.lanternfish.iconpack.report.RunWatch
import io.github.andrianleah.lanternfish.iconpack.report.reportsOf
import io.github.andrianleah.lanternfish.iconpack.report.watchRun

/** The pack while its own code runs: a launcher that only reads the pack's resources never starts it. */
class IconPackApp : Application() {
    /** How this run goes, for the next to tell. */
    lateinit var run: RunWatch
        private set

    /** Made as the screen starts, before anything of this run is written over the last. */
    val reports: Reports by lazy { reportsOf(this, run, installedVersion()) }

    /** Before all else, so that an error in what starts the pack is written down too. */
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        run = watchRun(this, base.installedVersion())
    }
}
