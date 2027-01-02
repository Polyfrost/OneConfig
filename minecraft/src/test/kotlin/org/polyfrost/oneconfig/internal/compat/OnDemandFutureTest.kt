package org.polyfrost.oneconfig.internal.compat

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.concurrent.CompletableFuture

class OnDemandFutureTest {

    @Test
    fun loadsOnceAFutureMadeFromItIsLookedAt() {
        var loads = 0
        val loading = CompletableFuture<String>()
        val shown = OnDemandFuture {
            loads++
            loading
        }.thenApply { "$it shown" }
        assertEquals(0, loads)

        assertEquals(false, shown.isDone)
        assertEquals(1, loads)

        loading.complete("image")
        assertEquals("image shown", shown.join())
        assertEquals(1, loads)
    }
}
