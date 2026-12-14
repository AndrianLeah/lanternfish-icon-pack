package io.github.andrianleah.lanternfish.iconpack.ui

import android.content.ComponentName
import android.content.pm.PackageManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.iconpack.R
import io.github.andrianleah.lanternfish.iconpack.data.LaunchableApp
import io.github.andrianleah.lanternfish.iconpack.data.MAX_REQUEST
import java.util.Locale
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** The To draw apps that are checked, by package: what a request is made of, [MAX_REQUEST] at most. */
@Stable
internal class CheckedApps(initial: Set<String> = emptySet()) {
    var checked: Set<String> by mutableStateOf(initial)
        private set

    /** Whether the last check was refused, [MAX_REQUEST] being checked already; until the checks change. */
    var refused: Boolean by mutableStateOf(false)
        private set

    fun toggle(packageName: String) {
        when {
            packageName in checked -> checked -= packageName
            checked.size >= MAX_REQUEST -> {
                refused = true
                return
            }
            else -> checked += packageName
        }
        refused = false
    }

    /** Forgets the checked apps that are no longer listed, such as one uninstalled meanwhile. */
    fun keepOnly(packageNames: Set<String>) {
        if (packageNames.containsAll(checked)) return
        checked = checked intersect packageNames
        refused = false
    }

    companion object {
        val Saver = listSaver<CheckedApps, String>(save = { it.checked.toList() }, restore = { CheckedApps(it.toSet()) })
    }
}

/** The checked apps, kept across a configuration change or the process being recreated. */
@Composable
internal fun rememberCheckedApps(): CheckedApps = rememberSaveable(saver = CheckedApps.Saver) { CheckedApps() }

/**
 * Where focus is in To draw and where it last was in the list, as Lanternfish's grids keep it; plain fields, as
 * nothing draws from them.
 */
private class ToDrawFocus {
    private val rows = HashMap<String, FocusRequester>()
    val request = FocusRequester()

    /** The row with focus, the last one that had it, and whether Request has it. */
    var focusedKey: String? = null
    var lastKey: String? = null
    var requestFocused = false

    /** Whether the request's sheet was open, so that focus comes back to Request when it closes. */
    var sheetWasOpen = false

    /** The rows as they were last listed. */
    private var keys: List<String> = emptyList()

    fun row(key: String): FocusRequester = rows.getOrPut(key) { FocusRequester() }

    /**
     * The row of [now] that takes [gone]'s place: the first one after it that is still listed, or else the last one
     * before it, or else the first of [now].
     */
    fun successor(gone: String, now: List<String>): String? {
        val staying = now.toSet()
        val at = keys.indexOf(gone)
        return keys.drop(at + 1).firstOrNull { it in staying } ?: keys.take(max(at, 0)).lastOrNull { it in staying } ?: now.firstOrNull()
    }

    /** Takes [now] as the list, forgetting the rows that left it. */
    fun update(now: List<String>) {
        keys = now
        rows.keys.retainAll(now.toSet())
    }
}

/**
 * To draw: the installed apps that have no icon in the pack, each with its own icon, label and package, and a check
 * mark when it is in [checked]; under them, Request and, when [refused], the hint that a request holds
 * [MAX_REQUEST] apps at most. OK on a row calls [onToggle] with its package, and OK on Request, enabled once an app
 * is checked, calls [onRequest]; Request stays lit while its sheet is open, as [requesting] says. [apps] is null
 * while the list loads.
 *
 * Coming back to the list lands on the row last focused. When the focused row's app leaves the list, focus moves to
 * the row that takes its place, or to the one before when it was last; with no row left, [focusSidebar] takes it.
 */
@Composable
internal fun SectionToDraw(
    apps: List<LaunchableApp>?,
    checked: Set<String>,
    onToggle: (String) -> Unit,
    refused: Boolean,
    requesting: Boolean,
    onRequest: () -> Unit,
    focusSidebar: () -> Unit,
) {
    val focus = remember { ToDrawFocus() }
    val listState = rememberLazyListState()
    val keys = apps?.map { it.packageName }
    val listed = !keys.isNullOrEmpty()
    val currentFocusSidebar by rememberUpdatedState(focusSidebar)

    if (keys != null) {
        // Read now, while the old list's rows are still there: whether the focused row, or Request with the whole
        // list, is about to go, and which row takes over.
        val gone = focus.focusedKey?.takeIf { it !in keys }
        val leaving = gone != null || (focus.requestFocused && keys.isEmpty())
        val successor = gone?.let { focus.successor(it, keys) }
        LaunchedEffect(keys) {
            focus.update(keys)
            if (!leaving) return@LaunchedEffect
            if (successor == null) {
                currentFocusSidebar()
                return@LaunchedEffect
            }
            if (listState.layoutInfo.visibleItemsInfo.none { it.key == successor }) listState.scrollToItem(keys.indexOf(successor))
            snapshotFlow { listState.layoutInfo.visibleItemsInfo.any { it.key == successor } }.first { it }
            focus.row(successor).requestFocus()
        }
    }

    // The sheet took focus from Request; when it closes, Request has it back, or the sidebar when the list emptied.
    LaunchedEffect(requesting) {
        if (requesting) {
            focus.sheetWasOpen = true
        } else if (focus.sheetWasOpen) {
            focus.sheetWasOpen = false
            if (listed) focus.request.requestFocus() else currentFocusSidebar()
        }
    }

    PackPanel(
        title = stringResource(R.string.section_to_draw),
        description = stringResource(R.string.to_draw_description),
    ) {
        when {
            apps == null -> Unit
            apps.isEmpty() -> InfoBox(ImageVector.vectorResource(R.drawable.ic_ui_info), stringResource(R.string.to_draw_empty))
            else -> {
                val pm = LocalContext.current.packageManager
                val icons = remember(pm) { AppIcons(pm) }
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        // Whatever comes under the list keeps its place: the list scrolls in the height left.
                        .weight(1f, fill = false)
                        .focusProperties {
                            onEnter = {
                                val last = focus.lastKey
                                if (last != null && listState.layoutInfo.visibleItemsInfo.any { it.key == last }) {
                                    focus.row(last).requestFocus()
                                }
                            }
                        }
                        .focusGroup(),
                    // With the column's gap, the mockup's 24 between the last row and Request.
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(apps, key = { it.packageName }) { app ->
                        val key = app.packageName
                        AppRow(
                            app = app,
                            checked = key in checked,
                            icons = icons,
                            onClick = { onToggle(key) },
                            modifier = Modifier
                                .focusRequester(focus.row(key))
                                .onFocusChanged { state ->
                                    if (state.isFocused) {
                                        focus.focusedKey = key
                                        focus.lastKey = key
                                    } else if (focus.focusedKey == key) {
                                        focus.focusedKey = null
                                    }
                                }
                                .testTag(PackTags.app(key)),
                        )
                    }
                }
                Row(
                    Modifier.padding(bottom = 40.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PillButton(
                        label = stringResource(R.string.request),
                        onClick = onRequest,
                        enabled = checked.isNotEmpty(),
                        highlighted = requesting,
                        modifier = Modifier
                            .focusRequester(focus.request)
                            .onFocusChanged { focus.requestFocused = it.isFocused }
                            .testTag(PackTags.REQUEST),
                    )
                    if (refused) {
                        Text(
                            stringResource(R.string.request_cap, MAX_REQUEST),
                            style = PackType.Secondary,
                            color = PackColors.ContentSecondary,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    }
                }
            }
        }
    }
}

/** A row of the list: the app's icon, label and package, then its check box; dark on light when focused. */
@Composable
private fun AppRow(app: LaunchableApp, checked: Boolean, icons: AppIcons, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    FlatSurface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        container = stateTile(focused),
        content = stateOnMenu(focused),
        interactionSource = interaction,
        modifier = modifier
            .width(1080.dp)
            .height(89.dp)
            .semantics { toggleableState = ToggleableState(checked) },
    ) {
        Row(
            Modifier.fillMaxSize().padding(PaddingValues(start = 20.dp, top = 12.dp, end = 28.dp, bottom = 12.dp)),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(app, icons, focused)
            Column(Modifier.weight(1f)) {
                Text(app.label, style = PackType.Menu, color = stateOnMenu(focused), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    app.packageName,
                    style = PackType.Secondary,
                    color = stateOnTile(focused),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            CheckBox(checked, focused)
        }
    }
}

/** The app's own icon in a circle, or its initial when it has none; empty for the moment it takes to read. */
@Composable
private fun AppIcon(app: LaunchableApp, icons: AppIcons, focused: Boolean) {
    val icon by produceState(icons.known(app), app) { value = icons.read(app) }
    val circle = Modifier.size(56.dp).clip(CircleShape)
    when (val shown = icon) {
        null -> Spacer(Modifier.size(56.dp))
        is RowIcon.Picture -> Image(shown.bitmap, contentDescription = null, modifier = circle)
        RowIcon.Initial -> Box(circle.background(stateLine(focused)), contentAlignment = Alignment.Center) {
            Text(initial(app.label), style = PackType.Secondary.copy(fontSize = 25.sp), color = stateTile(focused))
        }
    }
}

/** As Lanternfish's monogram: the first letter or digit, upper case. */
private fun initial(label: String): String =
    label.firstOrNull { it.isLetterOrDigit() }?.toString()?.uppercase(Locale.getDefault()) ?: "?"

/** The mockup's check box: a rounded square outline, filled and ticked when checked, in the row's colours. */
@Composable
private fun CheckBox(checked: Boolean, focused: Boolean) {
    val ink = stateOnMenu(focused)
    val tick = stateTile(focused)
    Canvas(Modifier.size(28.dp)) {
        val corner = Offset(1.5.dp.toPx(), 1.5.dp.toPx())
        val box = Size(25.dp.toPx(), 25.dp.toPx())
        val radius = CornerRadius(7.dp.toPx())
        if (checked) drawRoundRect(ink, corner, box, radius)
        drawRoundRect(ink, corner, box, radius, style = Stroke(2.5.dp.toPx()))
        if (checked) {
            val path = Path().apply {
                moveTo(7.5.dp.toPx(), 14.5.dp.toPx())
                lineTo(12.dp.toPx(), 19.dp.toPx())
                lineTo(20.5.dp.toPx(), 9.5.dp.toPx())
            }
            drawPath(path, tick, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/** Lanternfish's notice box: an icon and a line of secondary text, which nothing can focus. */
@Composable
private fun InfoBox(icon: ImageVector, text: String) {
    Row(
        Modifier
            .width(1080.dp)
            .background(PackColors.SurfaceContainer, RoundedCornerShape(24.dp))
            .padding(horizontal = 28.dp, vertical = 22.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = PackColors.ContentSecondary, modifier = Modifier.size(32.dp))
        Text(text, style = PackType.Secondary, color = PackColors.ContentSecondary)
    }
}

/** An app's icon as its row draws it. */
private sealed interface RowIcon {
    class Picture(val bitmap: ImageBitmap) : RowIcon

    data object Initial : RowIcon
}

/** The apps' own icons, each read once off the main thread while the list is shown. */
private class AppIcons(private val pm: PackageManager) {
    // Only touched on the main thread: reading happens elsewhere, storing back here.
    private val cache = HashMap<String, RowIcon>()

    fun known(app: LaunchableApp): RowIcon? = cache[app.key]

    suspend fun read(app: LaunchableApp): RowIcon = cache.getOrPut(app.key) { withContext(Dispatchers.IO) { load(app) } }

    private fun load(app: LaunchableApp): RowIcon = try {
        val icon = pm.getActivityIcon(ComponentName(app.packageName, app.activity))
        RowIcon.Picture(icon.toBitmap(ICON_PX, ICON_PX).asImageBitmap())
    } catch (_: Exception) {
        RowIcon.Initial
    }

    private val LaunchableApp.key get() = "$packageName/$activity"

    private companion object {
        /** As Lanternfish's icons: enough for 56 at 4K. */
        const val ICON_PX = 128
    }
}
