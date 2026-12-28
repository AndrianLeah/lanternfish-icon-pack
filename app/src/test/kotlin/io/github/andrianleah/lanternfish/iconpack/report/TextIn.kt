package io.github.andrianleah.lanternfish.iconpack.report

import java.io.File
import java.math.BigInteger
import java.util.zip.Inflater
import java.util.zip.InflaterInputStream

val words = File("../site/report/words/words-1.txt").readBytes()

/** The report that the page of the site reads in this link. */
fun textIn(link: String): String {
    val packed = BigInteger(link.substringAfter('#')).toByteArray()
    val inflater = Inflater(true).apply { setDictionary(words) }
    return InflaterInputStream(packed.inputStream(1, packed.size - 1), inflater).readBytes().decodeToString()
}
