/*
 * This file is part of OneConfig.
 * OneConfig - Next Generation Config Library for Minecraft: Java Edition
 * Copyright (C) 2021~2026 Polyfrost.
 *   <https://polyfrost.org> <https://github.com/Polyfrost/>
 *
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 *   OneConfig is licensed under the terms of version 3 of the GNU Lesser
 * General Public License as published by the Free Software Foundation, AND
 * under the Additional Terms Applicable to OneConfig, as published by Polyfrost,
 * either version 1.0 of the Additional Terms, or (at your option) any later
 * version.
 *
 *   This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 *   You should have received a copy of the GNU Lesser General Public
 * License.  If not, see <https://www.gnu.org/licenses/>. You should
 * have also received a copy of the Additional Terms Applicable
 * to OneConfig, as published by Polyfrost. If not, see
 * <https://polyfrost.org/legal/oneconfig/additional-terms>
 */

package org.polyfrost.oneconfig.utils.v1

import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.ThreadFactory
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * Allows for easy multithreading
 *
 * Modified from Seraph by Scherso under LGPL-2.1
 * <a href="https://github.com/Scherso/Seraph/blob/master/LICENSE">https://github.com/Scherso/Seraph/blob/master/LICENSE</a>
 *
 */
public object Multithreading {

    /**
     * Runs the provided runnables asynchronously
     *
     * @param runnables The runnables to run
     * @see Multithreading.submit
     */
    @JvmStatic
    public fun submit(vararg runnables: Runnable) {
        for (runnable in runnables) {
            submit(runnable)
        }
    }

    /**
     * Submits the Runnable to the executor so it runs asynchronously
     *
     * @param runnable The runnable to run
     * @return The future representing the submitted runnable
     * @see ExecutorService.submit
     */
    @JvmStatic
    public fun submit(runnable: Runnable): Future<*> = getExecutor().submit(runnable)

    /**
     * Schedules the runnable to run asynchronously after the specified delay
     *
     * @param runnable The runnable to run
     * @param delay    The delay before the runnable is run
     * @param timeUnit The [TimeUnit] of the delay
     * @see Multithreading.submitScheduled
     */
    @JvmStatic
    public fun schedule(runnable: Runnable, delay: Long, timeUnit: TimeUnit) {
        submitScheduled(runnable, delay, timeUnit)
    }

    /**
     * Submits the Runnable to the executor after a delay so it runs asynchronously
     *
     * @param runnable The runnable to run
     * @param delay    The delay before the runnable is run
     * @param timeUnit The [TimeUnit] of the delay
     * @return The future representing the submitted runnable
     * @see ScheduledExecutorService.schedule
     */
    @JvmStatic
    public fun submitScheduled(runnable: Runnable, delay: Long, timeUnit: TimeUnit): ScheduledFuture<*> = getScheduledExecutor().schedule(runnable, delay, timeUnit)

    @JvmStatic
    public fun getExecutor(): ExecutorService = SharedPool.INSTANCE

    @JvmStatic
    public fun getScheduledExecutor(): ScheduledExecutorService = ScheduledPool.INSTANCE

    private object SharedPool {
        @JvmField val INSTANCE: ExecutorService = Executors.newCachedThreadPool(threadFactory("OneConfig-"))
    }

    private object ScheduledPool {
        @JvmField val INSTANCE: ScheduledExecutorService = Executors.newScheduledThreadPool(
                Math.max(1, Runtime.getRuntime().availableProcessors() - 2),
                threadFactory("OneConfig-Scheduled-"))
    }

    private fun threadFactory(prefix: String): ThreadFactory {
        val counter = AtomicInteger()
        return ThreadFactory { r ->
            val t = Executors.defaultThreadFactory().newThread(r)
            t.name = prefix + counter.getAndIncrement()
            t.isDaemon = true
            t
        }
    }
}
