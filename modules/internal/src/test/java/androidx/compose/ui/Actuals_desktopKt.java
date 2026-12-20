package androidx.compose.ui;

import kotlin.coroutines.CoroutineContext;
import kotlinx.coroutines.Dispatchers;

// visibility callbacks dispatch on MainUIDispatcher, which tests don't have
public final class Actuals_desktopKt {
    public static CoroutineContext getPostDelayedDispatcher() {
        return Dispatchers.getUnconfined();
    }
}
