package androidx.compose.ui;

import kotlin.coroutines.CoroutineContext;
import kotlinx.coroutines.CoroutineDispatcher;

// visibility callbacks dispatch on MainUIDispatcher, which tests don't have
public final class Actuals_desktopKt {
    private static final CoroutineDispatcher DROP = new CoroutineDispatcher() {
        @Override
        public void dispatch(CoroutineContext context, Runnable block) {
        }
    };

    public static CoroutineContext getPostDelayedDispatcher() {
        return DROP;
    }
}
