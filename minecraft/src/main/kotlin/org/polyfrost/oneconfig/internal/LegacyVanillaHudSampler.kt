package org.polyfrost.oneconfig.internal

//? if = 1.8.9 {
/*import java.nio.FloatBuffer
import java.util.Arrays
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.BossBar
import net.minecraft.client.gui.Gui
import net.minecraft.client.render.Window
import net.minecraft.scoreboard.criterion.ScoreboardCriterion
import net.minecraft.world.scores.Objective
import net.minecraft.world.scores.PlayerTeam
import net.minecraft.world.scores.Scoreboard
import org.lwjgl.BufferUtils
import org.lwjgl.opengl.GL11
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.internal.ui.hud.VanillaHudFootprint
import org.slf4j.Logger
import org.slf4j.LoggerFactory

object LegacyVanillaHudSampler {
    private val LOGGER = LoggerFactory.getLogger("OneConfig/LegacyVanillaHudSampler")
    private const val SAMPLE_INTERVAL = 10
    private const val SIDEBAR_LINES = 6
    private const val MAX_INLINE_RECTS = 256
    private val MODELVIEW = BufferUtils.createFloatBuffer(16)

    private var frame: Int = 0
    private var sampleObjective: Objective? = null
    private var warned: Boolean = false

    private var inlineArmed: Boolean = false
    private var inlineRecording: Boolean = false
    private var inlineRects: FloatArray = FloatArray(32 * 4)
    private var inlineCount: Int = 0

    private var actionBarFaked: Boolean = false
    private var savedOverlayMessage: String? = null
    private var savedOverlayCooldown: Int = 0
    private var savedOverlayTinted: Boolean = false

    @JvmStatic
    fun isMeasuring(): Boolean = inlineRecording || (VanillaHudFootprint.isCapturing() && HudManager.isEditorOpen)

    @JvmStatic
    fun record(x1: Float, y1: Float, x2: Float, y2: Float): Boolean {
        val m = MODELVIEW
        m.clear()
        GL11.glGetFloatv(GL11.GL_MODELVIEW_MATRIX, m)
        val a = m.get(0)
        val b = m.get(1)
        val c = m.get(4)
        val d = m.get(5)
        val tx = m.get(12)
        val ty = m.get(13)
        val ax = a * x1 + c * y1 + tx
        val ay = b * x1 + d * y1 + ty
        val bx = a * x2 + c * y1 + tx
        val by = b * x2 + d * y1 + ty
        val cx = a * x1 + c * y2 + tx
        val cy = b * x1 + d * y2 + ty
        val dx = a * x2 + c * y2 + tx
        val dy = b * x2 + d * y2 + ty
        val left = Math.min(Math.min(ax, bx), Math.min(cx, dx))
        val top = Math.min(Math.min(ay, by), Math.min(cy, dy))
        val right = Math.max(Math.max(ax, bx), Math.max(cx, dx))
        val bottom = Math.max(Math.max(ay, by), Math.max(cy, dy))
        if (inlineRecording) {
            storeInline(left, top, right, bottom)
            return true
        }
        VanillaHudFootprint.add(left, top, right, bottom)
        return VanillaHudFootprint.isSampling()
    }

    private fun storeInline(left: Float, top: Float, right: Float, bottom: Float) {
        if (inlineCount >= MAX_INLINE_RECTS) return
        val i = inlineCount * 4
        if (i + 4 > inlineRects.size) inlineRects = Arrays.copyOf(inlineRects, inlineRects.size * 2)
        inlineRects[i] = left
        inlineRects[i + 1] = top
        inlineRects[i + 2] = right
        inlineRects[i + 3] = bottom
        inlineCount++
    }

    @JvmStatic
    fun beginInlineActionBar(gameGui: Gui) {
        restoreInline(gameGui)
        inlineCount = 0
        inlineArmed = HudManager.isEditorOpen && frame % SAMPLE_INTERVAL == 0
        if (!inlineArmed || gameGui.overlayMessageCooldown > 0) return
        savedOverlayMessage = gameGui.overlayMessage
        savedOverlayCooldown = gameGui.overlayMessageCooldown
        savedOverlayTinted = gameGui.overlayMessageTinted
        gameGui.overlayMessage = "Action bar message"
        gameGui.overlayMessageCooldown = 60
        gameGui.overlayMessageTinted = false
        actionBarFaked = true
        inlineRecording = true
        HudManager.isSamplingVanilla = true
    }

    @JvmStatic
    fun endInlineActionBar(gameGui: Gui) {
        restoreActionBar(gameGui)
        inlineRecording = false
        HudManager.isSamplingVanilla = false
    }

    @JvmStatic
    fun endInline(gameGui: Gui) {
        restoreInline(gameGui)
    }

    private fun restoreInline(gameGui: Gui) {
        inlineRecording = false
        HudManager.isSamplingVanilla = false
        restoreActionBar(gameGui)
    }

    private fun restoreActionBar(gameGui: Gui) {
        if (!actionBarFaked) return
        actionBarFaked = false
        gameGui.overlayMessage = savedOverlayMessage
        gameGui.overlayMessageCooldown = savedOverlayCooldown
        gameGui.overlayMessageTinted = savedOverlayTinted
        savedOverlayMessage = null
    }

    @JvmStatic
    fun sample(gameGui: Gui) {
        if (!HudManager.isEditorOpen) {
            inlineCount = 0
            VanillaHudFootprint.clearSamples()
            return
        }
        if (frame++ % SAMPLE_INTERVAL != 0) return
        val minecraft = Minecraft.getInstance()
        if (minecraft.level == null || minecraft.player == null) return
        restoreInline(gameGui)
        VanillaHudFootprint.begin(true)
        HudManager.isSamplingVanilla = true
        try {
            if (inlineArmed) {
                for (k in 0 until inlineCount) {
                    val i = k * 4
                    VanillaHudFootprint.add(inlineRects[i], inlineRects[i + 1], inlineRects[i + 2], inlineRects[i + 3])
                }
            }
            guarded { sampleBossBar(gameGui) }
            guarded { sampleSidebar(gameGui, minecraft) }
        } finally {
            HudManager.isSamplingVanilla = false
            inlineArmed = false
            inlineCount = 0
            VanillaHudFootprint.end(HudManager.guiScreenWidth, HudManager.guiScreenHeight)
        }
    }

    private fun guarded(step: Runnable) {
        try {
            step.run()
        } catch (t: Throwable) {
            if (!warned) {
                warned = true
                LOGGER.warn("Failed to sample a vanilla HUD element for the HUD editor", t)
            }
        }
    }

    private fun sampleBossBar(gameGui: Gui) {
        val name = BossBar.name
        val health = BossBar.health
        val timer = BossBar.timer
        if (name != null && timer > 0) return
        BossBar.name = "Boss bar"
        BossBar.health = 1f
        BossBar.timer = 100
        try {
            gameGui.renderBossBars()
        } finally {
            BossBar.name = name
            BossBar.health = health
            BossBar.timer = timer
        }
    }

    private fun sampleSidebar(gameGui: Gui, minecraft: Minecraft) {
        val scoreboard = minecraft.level.scoreboard
        if (scoreboard.getDisplayObjective(1) != null) return
        val team = scoreboard.getTeamOfMember(minecraft.player.name)
        if (team != null) {
            val color = team.color.id
            if (color >= 0 && scoreboard.getDisplayObjective(3 + color) != null) return
        }
        gameGui.renderScoreboardObjective(sampleObjective(), Window(minecraft))
    }

    private fun sampleObjective(): Objective {
        sampleObjective?.let { return it }
        val scoreboard = Scoreboard()
        val objective = scoreboard.createObjective("oneconfig_sample", ScoreboardCriterion.DUMMY)
        objective.displayName = "Scoreboard"
        for (i in 1..SIDEBAR_LINES) {
            scoreboard.getScore("Scoreboard line " + i, objective).set(SIDEBAR_LINES - i)
        }
        sampleObjective = objective
        return objective
    }
}
*///?}
