package org.polyfrost.oneconfig.internal

//? if > 1.8.9 {
import java.util.UUID
import net.minecraft.client.DeltaTracker
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.components.LerpingBossEvent
import net.minecraft.network.chat.Component
import net.minecraft.world.BossEvent
import net.minecraft.world.scores.DisplaySlot
import net.minecraft.world.scores.Objective
import net.minecraft.world.scores.ScoreHolder
import net.minecraft.world.scores.Scoreboard
import net.minecraft.world.scores.criteria.ObjectiveCriteria
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.internal.ui.hud.VanillaHudFootprint

//? if >= 26.2 {
import net.minecraft.client.gui.Hud
//?} else
//import net.minecraft.client.gui.Gui

//? if >= 26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.renderer.state.gui.GuiRenderState

//?} else if >= 1.21.8 {
/*import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.render.state.GuiRenderState
*///?} else {
/*import net.minecraft.client.gui.GuiGraphics
*///?}

object VanillaHudSampler {
    private val LOGGER = LogManager.getLogger("OneConfig/VanillaHudSampler")
    private const val SAMPLE_INTERVAL = 10
    private const val SIDEBAR_LINES = 6
    private val SAMPLE_BOSS = UUID.fromString("6f6e6563-6f6e-6669-6773-616d706c6521")

    private var frame: Int = 0
    private var sampleObjective: Objective? = null
    private var warned: Boolean = false

    @JvmStatic
    //~ if < 26.2 'hud: Hud' -> 'hud: Gui'
    fun sample(hud: Hud) {
        if (!HudManager.isEditorOpen) {
            VanillaHudFootprint.clearSamples()
            return
        }
        if (frame++ % SAMPLE_INTERVAL != 0) return
        val minecraft = Minecraft.getInstance()
        val scoreboard = minecraft.level?.scoreboard ?: return
        //? if >= 26.1 {
        val graphics = GuiGraphicsExtractor(minecraft, GuiRenderState(), -1, -1)
        //?} else if >= 1.21.11 {
        /*val graphics = GuiGraphics(minecraft, GuiRenderState(), -1, -1)
        *///?} else {
        /*val graphics = GuiGraphics(minecraft, minecraft.renderBuffers().bufferSource())
        *///?}
        //? if >= 1.21.4 {
        val deltaTracker = minecraft.deltaTracker
        //?} else
        //val deltaTracker = minecraft.timer
        VanillaHudFootprint.begin(true)
        HudManager.isSamplingVanilla = true
        try {
            //? if >= 1.21.8 {
            attempt { sampleBossBar(hud, graphics, deltaTracker) }
            //?} else
            //attempt { sampleBossBar(hud, graphics) }
            attempt { sampleSidebar(hud, graphics, scoreboard) }
            attempt { sampleActionBar(hud, graphics, deltaTracker) }
        } finally {
            HudManager.isSamplingVanilla = false
            VanillaHudFootprint.end(HudManager.guiScreenWidth, HudManager.guiScreenHeight)
        }
    }

    private inline fun attempt(step: () -> Unit) {
        try {
            step()
        } catch (t: Throwable) {
            if (!warned) {
                warned = true
                LOGGER.warn("Failed to sample a vanilla HUD element for the HUD editor", t)
            }
        }
    }

    //? if >= 26.2 {
    @Suppress("UNUSED_PARAMETER") // only 26.4 draws this without the delta tracker
    private fun sampleBossBar(hud: Hud, graphics: GuiGraphicsExtractor, deltaTracker: DeltaTracker) {
    //?} else if >= 26.1 {
    /*private fun sampleBossBar(hud: Gui, graphics: GuiGraphicsExtractor, deltaTracker: DeltaTracker) {
    *///?} else if >= 1.21.8 {
    /*private fun sampleBossBar(hud: Gui, graphics: GuiGraphics, deltaTracker: DeltaTracker) {
    *///?} else {
    /*private fun sampleBossBar(hud: Gui, graphics: GuiGraphics) {
    *///?}
        val events = hud.bossOverlay.events
        if (events.isNotEmpty()) return
        events[SAMPLE_BOSS] = LerpingBossEvent(
            SAMPLE_BOSS, Component.literal("Boss bar"), 1f,
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS, false, false, false
        )
        try {
            //? if >= 26.1 {
            //~ if >= 26.4 '(graphics, deltaTracker)' -> '(graphics)'
            hud.extractBossOverlay(graphics)
            //?} else if >= 1.21.8 {
            /*hud.renderBossOverlay(graphics, deltaTracker)
            *///?} else
            //hud.bossOverlay.render(graphics)
        } finally {
            events.remove(SAMPLE_BOSS)
        }
    }

    //? if >= 26.2 {
    private fun sampleSidebar(hud: Hud, graphics: GuiGraphicsExtractor, scoreboard: Scoreboard) {
    //?} else if >= 26.1 {
    /*private fun sampleSidebar(hud: Gui, graphics: GuiGraphicsExtractor, scoreboard: Scoreboard) {
    *///?} else
    //private fun sampleSidebar(hud: Gui, graphics: GuiGraphics, scoreboard: Scoreboard) {
        if (scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR) != null) return
        hud.displayScoreboardSidebar(graphics, sampleObjective())
    }

    private fun sampleObjective(): Objective {
        sampleObjective?.let { return it }
        val scoreboard = Scoreboard()
        val objective = scoreboard.addObjective(
            "oneconfig_sample", ObjectiveCriteria.DUMMY, Component.literal("Scoreboard"),
            ObjectiveCriteria.RenderType.INTEGER, false, null
        )
        for (i in 1..SIDEBAR_LINES) {
            scoreboard.getOrCreatePlayerScore(ScoreHolder.forNameOnly("Scoreboard line " + i), objective).set(SIDEBAR_LINES - i)
        }
        sampleObjective = objective
        return objective
    }

    //? if >= 26.2 {
    @Suppress("UNUSED_PARAMETER") // only 26.4 draws this without the delta tracker
    private fun sampleActionBar(hud: Hud, graphics: GuiGraphicsExtractor, deltaTracker: DeltaTracker) {
    //?} else if >= 26.1 {
    /*private fun sampleActionBar(hud: Gui, graphics: GuiGraphicsExtractor, deltaTracker: DeltaTracker) {
    *///?} else
    //private fun sampleActionBar(hud: Gui, graphics: GuiGraphics, deltaTracker: DeltaTracker) {
        val time = hud.overlayMessageTime
        if (time > 0) return
        val message = hud.overlayMessageString
        val animate = hud.animateOverlayMessageColor
        hud.overlayMessageString = Component.literal("Action bar message")
        hud.overlayMessageTime = 60
        hud.animateOverlayMessageColor = false
        try {
            //? if >= 26.1 {
            //~ if >= 26.4 '(graphics, deltaTracker)' -> '(graphics)'
            hud.extractOverlayMessage(graphics)
            //?} else
            //hud.renderOverlayMessage(graphics, deltaTracker)
        } finally {
            hud.overlayMessageString = message
            hud.overlayMessageTime = time
            hud.animateOverlayMessageColor = animate
        }
    }
}
//?}
