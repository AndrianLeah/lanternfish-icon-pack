package io.github.andrianleah.lanternfish.iconpack.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Glow
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.iconpack.R

/** The screen's sections, in the sidebar's order, and what a crash report calls each, whatever the TV's language. */
enum class PackSection(val inReport: String) { ICONS("Icons"), TO_DRAW("To draw"), UPDATES("Updates"), INFO("About") }

/** Test tags of the screen's parts. */
internal object PackTags {
    const val SCREEN_TITLE = "pack.screenTitle"
    const val TITLE = "pack.title"
    const val REQUEST = "pack.request"
    const val REQUEST_SHEET = "pack.requestSheet"
    const val QR = "pack.qr"
    const val CLOSE = "pack.close"
    const val CHECK = "pack.updates.check"
    const val UPDATE_ACTION = "pack.updates.action"
    const val PROGRESS = "pack.updates.progress"
    const val REPORT = "pack.report"
    fun section(section: PackSection) = "pack.section.${section.name}"

    /** The dot after a sidebar item's label, as on Updates when a newer version is out. */
    fun badge(section: PackSection) = "pack.badge.${section.name}"

    /** An Icons tile, by its icon's stem. */
    fun icon(stem: String) = "pack.icon.$stem"

    /** A To draw row, by its app's package. */
    fun app(packageName: String) = "pack.app.$packageName"
}

private class SidebarEntry(val section: PackSection, @DrawableRes val icon: Int, @StringRes val label: Int)

private val SidebarSections = listOf(
    SidebarEntry(PackSection.ICONS, R.drawable.ic_ui_apps, R.string.section_icons),
    SidebarEntry(PackSection.TO_DRAW, R.drawable.ic_ui_edit, R.string.section_to_draw),
    SidebarEntry(PackSection.UPDATES, R.drawable.ic_ui_update, R.string.section_updates),
    SidebarEntry(PackSection.INFO, R.drawable.ic_ui_info, R.string.section_info),
)

/** Focus moves made with the D-pad, as opposed to programmatic requests. */
internal val DpadDirections = setOf(
    FocusDirection.Up,
    FocusDirection.Down,
    FocusDirection.Left,
    FocusDirection.Right,
    FocusDirection.Next,
    FocusDirection.Previous,
)

/** As Lanternfish's `LauncherMotion.COLOR_FADE_MS`. */
private const val COLOR_FADE_MS = 250

/** Which section's sidebar item has focus, so that a section set from outside moves focus there. */
private class SidebarFocus {
    // A plain field, as nothing draws from it.
    var section: PackSection? = null
}

/** What a section's panel may ask of the screen around it. */
class PanelScope internal constructor(private val toSidebar: () -> Unit) {
    /** Moves focus to the open section's sidebar item: for a panel whose focused item left, with none to replace it. */
    fun focusSidebar() = toSidebar()
}

/**
 * The pack's screen, laid out and driven like Lanternfish's settings: the title, the sections on the left, the
 * open one's panel on the right. It opens on [section]'s sidebar item, and moving focus there switches the section;
 * → enters the panel at its first item and ← comes back to the open section. Back from the panel returns to the
 * sidebar, and from the sidebar it goes on to the activity, which closes the pack.
 *
 * [content] draws the panel of the section it is given, usually with [PackPanel]. [overlay] draws over the whole
 * screen, such as a sheet; Back reaches the activity's handlers from there too, the newest first. The sections in
 * [badges] show a dot after their label.
 */
@Composable
fun PackScreen(
    section: PackSection,
    onSection: (PackSection) -> Unit,
    overlay: @Composable () -> Unit = {},
    badges: Set<PackSection> = emptySet(),
    content: @Composable PanelScope.(PackSection) -> Unit,
) {
    val sidebar = remember { PackSection.entries.associateWith { FocusRequester() } }
    val panel = remember { FocusRequester() }
    var inPanel by remember { mutableStateOf(false) }
    val sidebarFocus = remember { SidebarFocus() }
    val currentSection by rememberUpdatedState(section)
    val panelScope = remember { PanelScope { sidebar.getValue(currentSection).requestFocus() } }

    // On opening, and when the section comes from outside; moving focus in the sidebar is already there.
    LaunchedEffect(section) {
        if (sidebarFocus.section != section) sidebar.getValue(section).requestFocus()
    }

    // Every Back reaches this, from the remote's key below or from the system's back gesture.
    BackHandler(enabled = inPanel) { sidebar.getValue(section).requestFocus() }

    /** A focus group of the screen: D-pad focus comes in through [enter] and leaves only towards [exitsTo]. */
    fun Modifier.screenGroup(enter: () -> Unit, exitsTo: FocusDirection) = this
        .focusProperties {
            onEnter = { if (requestedFocusDirection in DpadDirections) enter() }
            onExit = {
                val direction = requestedFocusDirection
                if (direction in DpadDirections && direction != exitsTo) cancelFocusChange()
            }
        }
        .focusGroup()

    Box(
        Modifier
            .fillMaxSize()
            // OLED black whatever the window shows.
            .background(PackColors.Background)
            .then(backToHandlers()),
    ) {
        Text(
            stringResource(R.string.app_name),
            style = PackType.ScreenTitle,
            color = PackColors.ContentPrimary,
            modifier = Modifier.padding(start = 120.dp, top = 92.dp).testTag(PackTags.SCREEN_TITLE),
        )

        Column(
            Modifier
                .padding(start = 104.dp, top = 220.dp)
                .width(460.dp)
                .screenGroup(enter = { sidebar.getValue(section).requestFocus() }, exitsTo = FocusDirection.Right),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SidebarSections.forEach { entry ->
                SidebarItem(
                    icon = ImageVector.vectorResource(entry.icon),
                    label = stringResource(entry.label),
                    selected = entry.section == section,
                    badge = entry.section in badges,
                    section = entry.section,
                    onClick = { panel.requestFocus() },
                    modifier = Modifier
                        .focusRequester(sidebar.getValue(entry.section))
                        .onFocusChanged {
                            if (it.isFocused) {
                                sidebarFocus.section = entry.section
                                if (entry.section != section) onSection(entry.section)
                            } else if (sidebarFocus.section == entry.section) {
                                sidebarFocus.section = null
                            }
                        }
                        .testTag(PackTags.section(entry.section)),
                )
            }
        }

        Box(
            Modifier
                .padding(start = 660.dp, top = 212.dp)
                .width(1080.dp)
                .onFocusChanged { inPanel = it.hasFocus }
                .focusRequester(panel)
                // Requesting the group itself enters it at its top-left item: a grid's first tile, a list's first row.
                .screenGroup(enter = { panel.requestFocus() }, exitsTo = FocusDirection.Left),
        ) {
            panelScope.content(section)
        }

        overlay()
    }
}

/** Sends the remote's Back to the activity's handlers, the newest first. */
@Composable
internal fun backToHandlers(): Modifier {
    val dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher ?: return Modifier
    return Modifier.onPreviewKeyEvent { event ->
        if (event.key != Key.Back) return@onPreviewKeyEvent false
        // Both halves are consumed, so Compose never turns Back into a focus move.
        if (event.type == KeyEventType.KeyUp) dispatcher.onBackPressed()
        true
    }
}

/** For what covers the screen: no key of the D-pad takes focus out of it. */
internal fun Modifier.keepsFocus(): Modifier = this
    .focusProperties { onExit = { if (requestedFocusDirection in DpadDirections) cancelFocusChange() } }
    .focusGroup()

/** A section's panel: its title and description, then its body. */
@Composable
internal fun PackPanel(title: String, description: String, body: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            title,
            style = PackType.SectionTitle,
            color = PackColors.ContentPrimary,
            modifier = Modifier.testTag(PackTags.TITLE),
        )
        PanelDescription(description)
        // The extra space between the header and the body.
        Spacer(Modifier.height(12.dp))
        body()
    }
}

/** A line of secondary text in a panel, as its description under the title. */
@Composable
internal fun PanelDescription(text: String) {
    Text(text, style = PackType.Secondary, color = PackColors.ContentSecondary)
}

/** Lanternfish's menu item: an icon and a label, light when focused, grey when it is the open section. */
@Composable
private fun SidebarItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    badge: Boolean,
    section: PackSection,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val ink = stateOnMenu(focused)
    val fill = when {
        focused -> PackColors.FocusSurface
        selected -> PackColors.SurfaceShape
        else -> PackColors.SurfaceShape.copy(alpha = 0f)
    }
    FlatSurface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        container = fill,
        content = ink,
        interactionSource = interaction,
        modifier = modifier.width(460.dp).height(70.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(32.dp))
            Text(label, style = PackType.Menu, color = ink, maxLines = 1)
            if (badge) {
                // 12 after the label: the row's 18 spacing, less 6.
                Box(
                    Modifier
                        .offset(x = (-6).dp)
                        .size(10.dp)
                        .background(ink, CircleShape)
                        .testTag(PackTags.badge(section)),
                )
            }
        }
    }
}

/**
 * The tv-material Surface with Lanternfish's rules: no scale, border or glow on focus, and one fill and content
 * colour per state that the caller works out from its own focus state, disabled or not.
 */
@Composable
internal fun FlatSurface(
    onClick: () -> Unit,
    shape: Shape,
    container: Color,
    content: Color,
    interactionSource: MutableInteractionSource,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    body: @Composable BoxScope.() -> Unit,
) {
    val fill by animateColorAsState(container, tween(COLOR_FADE_MS), label = "fill")
    val ink by animateColorAsState(content, tween(COLOR_FADE_MS), label = "ink")
    Surface(
        onClick = onClick,
        modifier = modifier,
        // Disabled, it can still take focus, as on any TV, but OK does nothing.
        enabled = enabled,
        shape = ClickableSurfaceDefaults.shape(shape, shape, shape, shape, shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = fill,
            contentColor = ink,
            focusedContainerColor = fill,
            focusedContentColor = ink,
            pressedContainerColor = fill,
            pressedContentColor = ink,
            disabledContainerColor = fill,
            disabledContentColor = ink,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border.None,
            focusedBorder = Border.None,
            pressedBorder = Border.None,
            disabledBorder = Border.None,
            focusedDisabledBorder = Border.None,
        ),
        glow = ClickableSurfaceDefaults.glow(Glow.None, Glow.None, Glow.None),
        interactionSource = interactionSource,
        content = body,
    )
}

/** How much of a disabled button shows. */
internal const val DISABLED_ALPHA = 0.4f

/**
 * The mockup's Button: a pill with a label, grey at rest and light when focused or [highlighted], as the button
 * whose sheet is open. Disabled, it fades but can still take focus.
 */
@Composable
internal fun PillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    highlighted: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val lit = focused || highlighted
    val ink = stateOnMenu(lit)
    FlatSurface(
        onClick = onClick,
        shape = RoundedCornerShape(34.dp),
        container = if (lit) PackColors.FocusSurface else PackColors.SurfaceShape,
        content = ink,
        interactionSource = interaction,
        enabled = enabled,
        modifier = modifier.height(68.dp).alpha(if (enabled) 1f else DISABLED_ALPHA),
    ) {
        Text(
            label,
            style = PackType.Toolbar,
            color = ink,
            maxLines = 1,
            modifier = Modifier.align(Alignment.Center).padding(horizontal = 36.dp),
        )
    }
}

/**
 * Lanternfish's setting row of kind Value: a label, its [value] if it has one, and the chevron; faded and inert while
 * [enabled] is off.
 */
@Composable
internal fun ValueRow(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, value: String? = null, enabled: Boolean = true) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    FlatSurface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        container = stateTile(focused),
        content = stateOnMenu(focused),
        interactionSource = interaction,
        enabled = enabled,
        modifier = modifier.width(1080.dp).height(74.dp).alpha(if (enabled) 1f else DISABLED_ALPHA),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 32.dp, end = 28.dp).align(Alignment.CenterStart),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = PackType.Menu, color = stateOnMenu(focused), maxLines = 1, modifier = Modifier.weight(1f))
            if (value != null) Text(value, style = PackType.Secondary, color = stateOnTile(focused), maxLines = 1)
            Icon(ImageVector.vectorResource(R.drawable.ic_ui_chevron), contentDescription = null, tint = stateOnTile(focused), modifier = Modifier.size(28.dp))
        }
    }
}
