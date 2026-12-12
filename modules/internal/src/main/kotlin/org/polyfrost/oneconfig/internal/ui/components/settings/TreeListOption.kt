package org.polyfrost.oneconfig.internal.ui.components.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.IconButton
import org.polyfrost.design.ui.components.control
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.TreeList
import org.polyfrost.oneconfig.internal.ui.api.settings.BooleanOptionData
import org.polyfrost.oneconfig.internal.ui.api.settings.TreeListOptionData
import org.polyfrost.oneconfig.internal.ui.components.Text
import org.polyfrost.oneconfig.internal.ui.components.translated
import org.polyfrost.oneconfig.internal.ui.navigation.graph.ModConfigRoute
import org.polyfrost.oneconfig.internal.ui.screens.LocalConfigId
import org.polyfrost.oneconfig.internal.ui.screens.LocalOpenConfigPage
import org.polyfrost.oneconfig.internal.ui.screens.LocalSubmenuPath
import org.polyfrost.oneconfig.internal.ui.screens.rememberDisplay
import org.polyfrost.oneconfig.internal.ui.search.entryPath
import org.polyfrost.oneconfig.internal.ui.search.rowHead
import org.polyfrost.oneconfig.internal.ui.shell.LocalShell

@Composable
fun TreeListOption(data: TreeListOptionData) {
    val list = data.list
    val configId = LocalConfigId.current
    val pagePath = LocalSubmenuPath.current
    val navigation = LocalShell.current.navigation
    val openPage = LocalOpenConfigPage.current ?: { route -> navigation.navigate(route) }
    val enabled = LocalOptionEnabled.current

    // the entries the rows were last made from, so an edit made on rows the mod has replaced since is not written back
    val basis = remember(data.prop) { arrayOf<List<Any?>>(ArrayList(list.entries())) }
    val state = remember(data.prop) {
        var created: ListEntriesState<Any?>? = null
        val rows = ListEntriesState(basis[0]) { values ->
            val owner = created ?: return@ListEntriesState
            if (!sameEntries(list.entries(), basis[0])) {
                basis[0] = ArrayList(list.entries())
                owner.sync(basis[0])
                return@ListEntriesState
            }
            if (!list.replace(values) || !sameEntries(list.entries(), owner.values)) owner.sync(list.entries())
            basis[0] = ArrayList(list.entries())
        }
        created = rows
        rows
    }
    val changes = rememberTreeListChanges(remember(list) { listOf(list) })
    LaunchedEffect(changes) {
        val current = list.entries()
        if (sameEntries(current, basis[0])) return@LaunchedEffect
        basis[0] = ArrayList(current)
        state.sync(current)
    }

    val max = list.maxEntries
    ListOptionContainer(
        state = state,
        reorderable = true,
        maxEntries = if (max == Int.MAX_VALUE) 0 else max,
        addText = data.addText,
        onAdd = { state.add(list.newEntry()) },
        minEntries = list.minEntries,
        duplicable = false,
    ) { entry, ctx ->
        val title = list.title(state.indexOf(entry.id))
        val open: (() -> Unit)? = configId?.let { id ->
            {
                val index = list.indexOf(entry.value)
                if (index >= 0) openPage(ModConfigRoute(id, submenu = entryPath(pagePath, data.prop, index)))
            }
        }
        Text(
            title,
            style = LocalTheme.current.typography.label,
            modifier = Modifier.weight(1f).then(if (open != null) Modifier.control(title, open, enabled = enabled, indication = false) else Modifier),
            color = ctx.contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        list.treeOf(entry.value)?.let(::rowHead)?.let { head ->
            val display = rememberDisplay(head)
            if (display != Property.Display.HIDDEN) {
                BooleanOption(BooleanOptionData(Property.recast<Boolean>(head), BooleanOptionData.Style.Switch), enabled && display != Property.Display.DISABLED)
            }
        }
        if (open != null) {
            IconButton(
                "settings",
                translated("oneconfig.list.edit", "Edit"),
                open,
                size = ControlSize.Compact,
                enabled = enabled,
            )
        }
    }
}

private fun sameEntries(a: List<Any?>, b: List<Any?>): Boolean = a.size == b.size && a.indices.all { a[it] === b[it] }

/**
 * Counts changes to [lists], both those made through their properties and lists a mod swapped on its own, which are
 * looked for once a frame while this is composed
 */
@Composable
internal fun rememberTreeListChanges(lists: List<TreeList<*>>): Int {
    var revision by remember(lists) { mutableIntStateOf(0) }
    DisposableEffect(lists) {
        val listener = Runnable { revision++ }
        lists.forEach { it.addListener(listener) }
        onDispose { lists.forEach { it.removeListener(listener) } }
    }
    LaunchedEffect(lists) {
        while (true) withFrameNanos { lists.forEach { it.pollChanges() } }
    }
    return revision
}
