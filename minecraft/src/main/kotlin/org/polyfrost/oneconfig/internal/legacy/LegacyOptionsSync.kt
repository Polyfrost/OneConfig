package org.polyfrost.oneconfig.internal.legacy

//? if = 1.8.9 {
/*import java.io.IOException
import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import org.polyfrost.oneconfig.utils.v1.Multithreading

// flushes once saves have stopped, as a dragged slider saves options.txt every frame
object LegacyOptionsSync {
    private const val QUIET_SECONDS = 1L
    private var unsynced: Path? = null
    private var pending: ScheduledFuture<*>? = null

    init {
        Runtime.getRuntime().addShutdownHook(Thread({ sync() }, "OneConfig options sync"))
    }

    @JvmStatic
    @Synchronized
    @Throws(IOException::class)
    fun replace(temp: Path, file: Path) {
        Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING)
        unsynced = file
        pending?.cancel(false)
        pending = Multithreading.submitScheduled({ sync() }, QUIET_SECONDS, TimeUnit.SECONDS)
    }

    @Synchronized
    private fun sync() {
        val file = unsynced ?: return
        unsynced = null
        try {
            FileChannel.open(file, StandardOpenOption.WRITE).use { it.force(true) }
        } catch (_: IOException) {
            // some network and virtual file systems can't flush
        }
    }
}
*///?}
