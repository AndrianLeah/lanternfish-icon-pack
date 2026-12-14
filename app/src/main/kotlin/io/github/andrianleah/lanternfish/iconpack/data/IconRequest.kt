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

/**
 * The link that opens a new icon request on GitHub, filled in with [apps]: the title names them, and the form's `apps`
 * field holds one line per app, `Label — package/activity`. Takes 1 to [MAX_REQUEST] apps, in the order given.
 */
fun requestUrl(apps: List<LaunchableApp>): String {
    require(apps.size in 1..MAX_REQUEST) { "A request names 1 to $MAX_REQUEST apps, not ${apps.size}" }
    val title = TITLE_PREFIX + apps.joinToString(", ") { it.label }
    val lines = apps.joinToString("\n") { "${it.label} — ${it.packageName}/${it.activity}" }
    return "$NEW_ISSUE?template=$TEMPLATE&title=${encode(title)}&apps=${encode(lines)}"
}

/** Percent-encodes [text] as UTF-8, spaces included, so that no reader can take a `+` for a space or the reverse. */
private fun encode(text: String): String = URLEncoder.encode(text, "UTF-8").replace("+", "%20")
