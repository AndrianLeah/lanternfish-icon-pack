package io.github.andrianleah.lanternfish.iconpack

import android.app.Activity
import android.os.Bundle

/** Only answers the launchers' icon pack queries; there is nothing to show. */
class ThemeActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        finish()
    }
}
