package org.polyfrost.oneconfig.internal.compat

import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.function.Supplier

class OnDemandFuture<T> private constructor(
    private val source: OnDemandFuture<*>?,
    private val load: Supplier<CompletableFuture<T>>?,
) : CompletableFuture<T>() {
    private val started = AtomicBoolean(false)

    constructor(load: Supplier<CompletableFuture<T>>) : this(null, load)

    private fun start() {
        source?.start()
        val load = load ?: return
        if (!started.compareAndSet(false, true)) return
        runCatching { load.get() }
            .onSuccess { loading ->
                loading.whenComplete { value, error ->
                    if (error == null) complete(value) else completeExceptionally(error)
                }
            }
            .onFailure(::completeExceptionally)
    }

    override fun isDone(): Boolean {
        start()
        return super.isDone()
    }

    override fun get(): T {
        start()
        return super.get()
    }

    override fun get(timeout: Long, unit: TimeUnit): T {
        start()
        return super.get(timeout, unit)
    }

    override fun getNow(valueIfAbsent: T): T {
        start()
        return super.getNow(valueIfAbsent)
    }

    override fun join(): T {
        start()
        return super.join()
    }

    override fun <U> newIncompleteFuture(): CompletableFuture<U> = OnDemandFuture(this, null)
}
