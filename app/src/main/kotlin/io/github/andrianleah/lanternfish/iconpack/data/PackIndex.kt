package io.github.andrianleah.lanternfish.iconpack.data

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.XmlResourceParser
import androidx.annotation.DrawableRes
import io.github.andrianleah.lanternfish.iconpack.R
import org.xmlpull.v1.XmlPullParser

/** One of the pack's icons: its file's [stem], the [name] of the app it is for, and its white glyph. */
data class PackIcon(val stem: String, val name: String, @DrawableRes val drawable: Int)

/** What the pack holds: its [icons], in the order of their names, and the packages its appfilter gives an icon. */
class PackIndex(val icons: List<PackIcon>, val covered: Set<String>) {
    companion object {
        /** Reads the pack's own `icon_names.xml` and `appfilter.xml`, both written by the generator. */
        fun read(context: Context): PackIndex {
            val res = context.resources
            val stems = res.getStringArray(R.array.icon_set)
            val names = res.getStringArray(R.array.icon_names)
            check(stems.size == names.size) { "icon_set and icon_names differ in length" }
            val icons = stems.zip(names) { stem, name -> PackIcon(stem, name, context.drawable(stem)) }
            val covered = res.getXml(R.xml.appfilter).use { coveredPackages(it.components()) }
            return PackIndex(icons.sortedWith(compareBy(nameOrder()) { it.name }), covered)
        }

        // The generator lists the icons by file name, as appfilter does, so they are looked up by name.
        @SuppressLint("DiscouragedApi")
        private fun Context.drawable(stem: String): Int = resources.getIdentifier(stem, "drawable", packageName)

        /** The `component` of every `<item>`, read while the sequence is consumed. */
        private fun XmlResourceParser.components(): Sequence<String> = sequence {
            while (next() != XmlPullParser.END_DOCUMENT) {
                if (eventType == XmlPullParser.START_TAG && name == "item") yield(getAttributeValue(null, "component").orEmpty())
            }
        }
    }
}

private const val COMPONENT_PREFIX = "ComponentInfo{"

/**
 * The packages that [appfilterItems], appfilter's `ComponentInfo{package/activity}` strings, give an icon to. A
 * package-level entry, `ComponentInfo{package/}`, counts as much as an activity's; malformed ones count for nothing.
 */
fun coveredPackages(appfilterItems: Sequence<String>): Set<String> = appfilterItems.mapNotNullTo(HashSet()) { item ->
    val component = item.trim()
    if (!component.startsWith(COMPONENT_PREFIX) || !component.endsWith("}")) return@mapNotNullTo null
    component.substring(COMPONENT_PREFIX.length, component.length - 1)
        .substringBefore('/', missingDelimiterValue = "")
        .ifEmpty { null }
}
