@file:JvmName("Actuals_desktopKt")

package androidx.compose.ui

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Runnable
import kotlin.coroutines.CoroutineContext

// visibility callbacks dispatch on MainUIDispatcher, which tests don't have
val PostDelayedDispatcher: CoroutineContext = object : CoroutineDispatcher() {
    override fun dispatch(context: CoroutineContext, block: Runnable) = Unit
}
