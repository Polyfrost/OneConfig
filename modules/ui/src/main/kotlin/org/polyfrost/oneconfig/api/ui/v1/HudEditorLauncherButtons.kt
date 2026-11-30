package org.polyfrost.oneconfig.api.ui.v1

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import org.apache.logging.log4j.LogManager

@ExperimentalOneConfigUiApi
public enum class HudEditorLauncherSlot { Start, End }

@ExperimentalOneConfigUiApi
public class HudEditorLauncherButton(
    public val slot: HudEditorLauncherSlot,
    public val icon: String,
    public val label: String,
    public val onClick: () -> Unit,
)

@ExperimentalOneConfigUiApi
public object HudEditorLauncherButtons {
    private val LOGGER = LogManager.getLogger("OneConfig/HudEditorLauncherButtons")
    private val lock = Any()

    private var entries by mutableStateOf(emptyList<HudEditorLauncherButton>())

    @JvmStatic
    public fun register(button: HudEditorLauncherButton) {
        synchronized(lock) {
            if (button in entries) {
                LOGGER.debug("Ignoring HUD editor launcher button {} that is already registered", button.label)
                return
            }
            Snapshot.withMutableSnapshot { entries = entries + button }
        }
    }

    @JvmStatic
    public fun unregister(button: HudEditorLauncherButton): Boolean = synchronized(lock) {
        if (button !in entries) return false
        Snapshot.withMutableSnapshot { entries = entries - button }
        true
    }

    @JvmStatic
    public fun all(): List<HudEditorLauncherButton> = entries
}
