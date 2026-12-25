package org.polyfrost.oneconfig.internal.legacy.compat

//? if = 1.8.9 {
/*import net.minecraft.client.Minecraft
import com.mojang.blaze3d.platform.TextInputManager
import com.mojang.authlib.GameProfile
import net.ornithemc.osl.resource.loader.api.resource.manager.ResourceManager
import org.lwjgl.opengl.Display
import org.polyfrost.oneconfig.internal.legacy.User
import org.polyfrost.oneconfig.internal.legacy.Window

import java.io.IOException
import java.io.InputStream
import java.util.concurrent.CompletableFuture
import java.util.concurrent.FutureTask
import java.util.function.Supplier

@JvmDefaultWithoutCompatibility
interface MinecraftCompat {
    val window: Window
        get() = Window(this as Any as Minecraft)

    val isWindowActive: Boolean
        get() = Display.isActive()

    fun textInputManager(): TextInputManager = TextInputManager.getInstance()

    val debugOverlay: DebugOverlay
        get() {
            val minecraft = this as Any as Minecraft
            return MinecraftCompat.DebugOverlay { minecraft.options.debugEnabled }
        }

    val gameProfile: GameProfile
        get() {
            return SessionCache.get(this as Any as Minecraft).first
        }

    val user: User
        get() {
            return SessionCache.get(this as Any as Minecraft).second
        }

    object SessionCache {
        private var session: Any? = null
        private var cached: Pair<GameProfile, User>? = null

        // the session instance says whether the user was swapped
        internal fun get(minecraft: Minecraft): Pair<GameProfile, User> {
            val current = minecraft.session
            cached?.let { if (current === session) return it }
            val profile = current.profile
            return Pair(profile, User(profile)).also {
                cached = it
                session = current
            }
        }
    }

    val isLocalServer: Boolean
        get() = (this as Any as Minecraft).isIntegratedServerRunning

    val fps: Int
        get() = Minecraft.getCurrentFps()

    fun reloadResourcePacks(): CompletableFuture<Void> {
        (this as Any as Minecraft).reloadResources()
        return CompletableFuture.completedFuture(null)
    }

    val vanillaPackResources: VanillaPackResources
        get() = MinecraftCompat.VanillaPackResources { path ->
            val joined = path.joinToString("/")
            val resources = ResourceManager.client()
            if (resources.hasResource(joined)) MinecraftCompat.ResourceSupplier { resources.getResource(joined) } else null
        }

    fun tell(task: Runnable) {
        val minecraft = this as Any as Minecraft
        val future = FutureTask<Void>(task, null)
        synchronized(minecraft.tasks) {
            minecraft.tasks.add(future)
        }
    }

    fun schedule(task: Runnable) {
        tell(task)
    }

    // the returned future is completed from the task, so the executor's own is not needed
    fun <T> submit(task: Supplier<T>): CompletableFuture<T> {
        val minecraft = this as Any as Minecraft
        if (minecraft.isSameThread) {
            return CompletableFuture.completedFuture(task.get())
        }

        val future = CompletableFuture<T>()
        minecraft.execute {
            try {
                future.complete(task.get())
            } catch (throwable: Throwable) {
                future.completeExceptionally(throwable)
            }
        }
        return future
    }

    fun interface VanillaPackResources {
        fun getRootResource(vararg path: String): ResourceSupplier?
    }

    fun interface DebugOverlay {
        fun showDebugScreen(): Boolean
    }

    fun interface ResourceSupplier {
        @Throws(IOException::class)
        fun get(): InputStream
    }
}
*///?}
