@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import org.polyfrost.design.ui.host.DesignUi
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import java.util.Locale

internal fun layoutString(key: String, fallback: String, vararg args: Any?): String =
    runCatching { DesignUi.host.translate(key, *args) }.getOrNull() ?: if (args.isEmpty()) fallback else fallback.format(Locale.getDefault(Locale.Category.FORMAT), *args)
