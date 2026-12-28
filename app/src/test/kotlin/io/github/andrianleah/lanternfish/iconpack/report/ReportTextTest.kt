package io.github.andrianleah.lanternfish.iconpack.report

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.util.Locale

/** The report as whoever sends it reads it. */
class ReportTextTest {
    private val language = Locale.getDefault()

    @After fun asItWas() = Locale.setDefault(language)

    @Test
    fun anErrorComesAfterTheFacts() = assertEquals("""
        Lanternfish Icon Pack 1.2.0
        TV: Amazon AFTKA, Android 9, 32-bit
        Memory: 214 MB free of 1.9 GB
        Section: To draw, 13 s after the start
        When: 27 Dec 2026, 08:16

        java.lang.IllegalStateException
        at com.example.Card.draw:12
        """.trimIndent(), reportOf(FACTS, Trace(listOf("java.lang.IllegalStateException", "at com.example.Card.draw:12"))))

    @Test
    fun withoutOneTheFactsAreAll() = assertEquals("""
        Lanternfish Icon Pack 1.2.0
        TV: Amazon AFTKA, Android 9, 32-bit
        Memory: 214 MB free of 1.9 GB
        When: 27 Dec 2026, 08:16
        """.trimIndent(), reportOf(FACTS.copy(section = null, secondsIn = null), trace = null))

    @Test
    fun itIsInEnglishOnATVInAnyLanguage() {
        for (tag in listOf("ar-EG", "it-IT", "ja-JP", "fa-IR")) {
            Locale.setDefault(Locale.forLanguageTag(tag))
            val lines = reportOf(FACTS, trace = null).lines()
            assertEquals(tag, "Memory: 214 MB free of 1.9 GB", lines[2])
            assertEquals(tag, "When: 27 Dec 2026, 08:16", lines[4])
        }
    }

    @Test
    fun howLongItHadRunIsSaidInWhatOneCountsIn() {
        fun section(section: String?, seconds: Int) = reportOf(FACTS.copy(section = section, secondsIn = seconds), trace = null).lines()[3]
        assertEquals("Section: Updates, 119 s after the start", section("Updates", 119))
        assertEquals("Section: Updates, 2 min after the start", section("Updates", 120))
        assertEquals("Section: Updates, 119 min after the start", section("Updates", 7199))
        assertEquals("Section: Updates, 2 h after the start", section("Updates", 7200))
        assertEquals("Section: none, 0 s after the start", section(null, 0))
    }

    @Test
    fun aMakersNameWithALineBreakInItStaysOnItsLine() =
        assertEquals("TV: Some TV, Android 9, 32-bit", reportOf(FACTS.copy(tv = " Some\n TV\t"), trace = null).lines()[1])

    @Test
    fun aLineHasNoMoreLettersThanThePageShows() {
        val long = "at libplayer.so " + "a".repeat(300)
        assertEquals(long.take(200), reportOf(FACTS, Trace(listOf("SIGSEGV", long))).lines().last())
    }

    @Test
    fun linesThatGoGoFromTheMiddleAndAreCounted() {
        val trace = Trace(listOf("java.lang.Error") + (1..11).map { "at com.example.Card.draw:$it" })
        fun kept(count: Int) = reportOf(FACTS, trace, count).lines().drop(6)
        assertEquals(trace.lines, kept(12))
        assertEquals(trace.lines.take(6) + "… 4 more lines" + trace.lines.takeLast(2), kept(8))
        assertEquals(listOf("java.lang.Error", "… 11 more lines"), kept(1))
        assertEquals(trace.lines.take(9) + "… 1 more line" + trace.lines.takeLast(2), kept(11))
    }
}

internal val FACTS = Facts(
    version = "1.2.0", tv = "Amazon AFTKA", android = "9", bits = 32, freeMb = 214, totalMb = 1946,
    section = "To draw", secondsIn = 13, at = LocalDateTime.of(2026, 12, 27, 8, 16),
)
