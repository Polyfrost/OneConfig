package org.polyfrost.oneconfig.api.hud.v1

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.snapshots.Snapshot
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File
import java.net.URLClassLoader
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.function.BooleanSupplier
import kotlin.concurrent.thread

class HudInitDeadlockTest {
    class WriteDuringHudInit : BooleanSupplier {
        override fun getAsBoolean(): Boolean {
            val state = mutableIntStateOf(0)
            val wrote = CountDownLatch(1)
            val started = AtomicBoolean()
            Snapshot.registerApplyObserver { _, _ ->
                if (Thread.currentThread().name == INIT_THREAD && started.compareAndSet(false, true)) {
                    thread(isDaemon = true) {
                        state.intValue++
                        wrote.countDown()
                    }
                    wrote.await(5, TimeUnit.SECONDS)
                }
            }
            state.intValue++
            val initThread = thread(isDaemon = true, name = INIT_THREAD) {
                Class.forName("org.polyfrost.oneconfig.api.hud.v1.Hud", true, javaClass.classLoader)
            }
            initThread.join(TimeUnit.SECONDS.toMillis(20))
            return started.get() && wrote.count == 0L && !initThread.isAlive
        }
    }

    @Test
    fun `state written on another thread while Hud initializes does not deadlock`() {
        val classpath = System.getProperty("java.class.path").split(File.pathSeparator)
            .map { File(it).toURI().toURL() }.toTypedArray()
        val loader = URLClassLoader(classpath, ClassLoader.getSystemClassLoader().parent)
        val scenario = loader.loadClass(WriteDuringHudInit::class.java.name)
            .getDeclaredConstructor().newInstance() as BooleanSupplier
        assertTrue(scenario.asBoolean)
    }

    private companion object {
        const val INIT_THREAD = "hud-init"
    }
}
