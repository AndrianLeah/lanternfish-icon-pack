package io.github.andrianleah.lanternfish.iconpack.data

import java.net.URLEncoder

/** The most apps one request can name, so that its QR code stays easy to scan from across the room. */
const val MAX_REQUEST = 10

/** GitHub's page for a new issue in the pack's repository. */
private const val NEW_ISSUE = "https://github.com/AndrianLeah/lanternfish-icon-pack/issues/new"

/** The issue form, `.github/ISSUE_TEMPLATE/icon-request.yml`; GitHub fills its fields from parameters named after their ids. */
private const val TEMPLATE = "icon-request.yml"

/** The form's own title, which the request's title starts with. English, whatever the TV's language. */
private const val TITLE_PREFIX = "Icon: "

/** The longest title GitHub accepts. */
private const val MAX_TITLE = 256

/**
 * The request's title: [TITLE_PREFIX] and the labels joined with `, `. When that passes [MAX_TITLE] it names as many
 * of the first labels as fit and counts the rest: `Icon: Netflix, Plex and 8 more`. The form's `apps` field keeps them all.
 */
private fun requestTitle(labels: List<String>): String {
    fun title(named: Int): String {
        val list = TITLE_PREFIX + labels.take(named).joinToString(", ")
        return if (named == labels.size) list else "$list and ${labels.size - named} more"
    }
    for (named in labels.size downTo 1) {
        title(named).let { if (it.length <= MAX_TITLE) return it }
    }
    // Not even the first label fits whole: cut it, rather than let GitHub refuse the title.
    val rest = if (labels.size > 1) " and ${labels.size - 1} more" else ""
    var room = MAX_TITLE - TITLE_PREFIX.length - rest.length - 1
    // Never leave half of a surrogate pair at the cut.
    if (Character.isHighSurrogate(labels.first()[room - 1])) room--
    return TITLE_PREFIX + labels.first().take(room) + "…" + rest
}

/**
 * The link that opens a new icon request on GitHub, filled in with [apps]: the title names them (as many as fit GitHub's limit), and the form's `apps`
 * field holds one line per app, `Label — package/activity`. Takes 1 to [MAX_REQUEST] apps, in the order given.
 */
fun requestUrl(apps: List<LaunchableApp>): String {
    require(apps.size in 1..MAX_REQUEST) { "A request names 1 to $MAX_REQUEST apps, not ${apps.size}" }
    val lines = apps.joinToString("\n") { "${it.label} — ${it.packageName}/${it.activity}" }
    return "$NEW_ISSUE?template=$TEMPLATE&title=${encode(requestTitle(apps.map { it.label }))}&apps=${encode(lines)}"
}

/** Percent-encodes [text] as UTF-8, spaces included, so that no reader can take a `+` for a space or the reverse. */
private fun encode(text: String): String = URLEncoder.encode(text, "UTF-8").replace("+", "%20")
