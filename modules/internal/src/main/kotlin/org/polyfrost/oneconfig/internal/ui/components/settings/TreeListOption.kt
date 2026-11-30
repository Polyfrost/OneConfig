package org.polyfrost.oneconfig.internal.ui.components.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.ui.v1.components.ControlSize
import org.polyfrost.oneconfig.api.ui.v1.components.IconButton
import org.polyfrost.oneconfig.api.ui.v1.components.Text
import org.polyfrost.oneconfig.api.ui.v1.components.oneConfigClickable
import org.polyfrost.oneconfig.internal.ui.api.settings.BooleanOptionData
import org.polyfrost.oneconfig.internal.ui.api.settings.TreeListOptionData
import org.polyfrost.oneconfig.internal.ui.components.translated
import org.polyfrost.oneconfig.internal.ui.navigation.graph.ModConfigRoute
import org.polyfrost.oneconfig.internal.ui.screens.LocalConfigId
import org.polyfrost.oneconfig.internal.ui.screens.LocalSubmenuPath
import org.polyfrost.oneconfig.internal.ui.search.entryPath
import org.polyfrost.oneconfig.internal.ui.shell.LocalShell
import org.polyfrost.oneconfig.internal.ui.themes.LocalTheme
import java.util.function.Predicate

@Composable
fun TreeListOption(data: TreeListOptionData) {
    val list = data.list
    val configId = LocalConfigId.current
    val pagePath = LocalSubmenuPath.current
    val navigation = LocalShell.current.navigation
    val enabled = LocalOptionEnabled.current

    val state = remember(data.prop) {
        var created: ListEntriesState<Any?>? = null
        val rows = ListEntriesState(list.entries()) { values ->
            val owner = created
            if (owner != null && (!list.replace(values) || !sameEntries(list.entries(), owner.values))) owner.sync(list.entries())
        }
        created = rows
        rows
    }
    DisposableEffect(data.prop) {
        val prop = Property.recast<Any?>(data.prop)
        val listener = Predicate<Any?> {
            val current = list.entries()
            if (!sameEntries(current, state.values)) state.sync(current)
            false
        }
        prop.addCallback(listener)
        onDispose { prop.removeCallback(listener) }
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
                if (index >= 0) navigation.navigate(ModConfigRoute(id, submenu = entryPath(pagePath, data.prop, index)))
            }
        }
        Text(
            title,
            Modifier.weight(1f).then(if (open != null) Modifier.oneConfigClickable(title, open, enabled = enabled, indication = false) else Modifier),
            color = ctx.contentColor,
            style = LocalTheme.current.typography.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        list.toggleOf(entry.value)?.let { toggle ->
            BooleanOption(BooleanOptionData(toggle, BooleanOptionData.Style.Switch), enabled)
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
