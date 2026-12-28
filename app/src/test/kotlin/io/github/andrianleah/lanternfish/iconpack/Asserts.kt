package io.github.andrianleah.lanternfish.iconpack

import org.junit.Assert.assertTrue

/** Says what there was instead when [part] isn't in [whole]. */
internal fun assertContains(whole: String, part: String) = assertTrue("«$part» isn't in:\n$whole", part in whole)
