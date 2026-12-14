package org.polyfrost.oneconfig.internal.ui.hud;

import net.minecraft.client.gui.screens.Screen;
import org.polyfrost.compose.minecraft.screen.ComposeScreen;
import org.polyfrost.oneconfig.api.hud.v1.HudClickInput.ScreenClick;
//? if = 1.8.9 {
/*import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.game.inventory.ChestScreen;
import net.minecraft.client.gui.screen.game.inventory.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.game.inventory.SurvivalInventoryScreen;
import net.minecraft.client.gui.screen.menu.GameMenuScreen;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.CreativeModeTab;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import org.lwjgl.input.Mouse;
import org.polyfrost.oneconfig.internal.mixin.render.CreativeScreenAccessor;
import org.polyfrost.oneconfig.internal.mixin.render.LegacyChatScreenAccessor;
import org.polyfrost.oneconfig.internal.mixin.render.LegacyMenuScreenAccessor;
import org.polyfrost.oneconfig.internal.mixin.render.LegacyScreenWidgetsAccessor;
import org.polyfrost.oneconfig.internal.mixin.render.LegacyTextFieldAccessor;
*///?}

public final class ScreenWidgetHit {
    private ScreenWidgetHit() {
    }

    public static ScreenClick at(Object current, float x, float y) {
        if (!(current instanceof Screen) || Float.isNaN(x) || Float.isNaN(y)) return ScreenClick.Hud;
        if (current instanceof ComposeScreen) return ((ComposeScreen) current).isPointerOverContent() ? ScreenClick.Screen : ScreenClick.Hud;
        //? if > 1.8.9 {
        return ScreenClick.Ask;
        //?} else
        //return legacyHudGetsClick((Screen) current, x, y) ? ScreenClick.Hud : ScreenClick.Screen;
    }

    //? if = 1.8.9 {
    /*private static boolean legacyHudGetsClick(Screen screen, float x, float y) {
        Class<?> type = screen.getClass();
        boolean container = type == SurvivalInventoryScreen.class || type == CreativeInventoryScreen.class || type == ChestScreen.class;
        if (!(screen instanceof ChatScreen) && type != GameMenuScreen.class && !container) return false;
        for (ButtonWidget button : ((LegacyScreenWidgetsAccessor) screen).oneconfig$buttons()) {
            if (button.active && button.visible && button.isHovered()) return false;
        }
        if (screen instanceof ChatScreen) {
            if (clickable(Minecraft.getInstance().gui.getChat().getMessageAt(Mouse.getX(), Mouse.getY()))) return false;
            TextFieldWidget field = ((LegacyChatScreenAccessor) screen).oneconfig$chatField();
            LegacyTextFieldAccessor bounds = (LegacyTextFieldAccessor) field;
            return field == null || x < field.x || y < field.y || x >= field.x + bounds.oneconfig$width() || y >= field.y + bounds.oneconfig$height();
        }
        if (!container) return true;
        LegacyMenuScreenAccessor menu = (LegacyMenuScreenAccessor) screen;
        int left = menu.oneconfig$x();
        int top = menu.oneconfig$y();
        if (x >= left && y >= top && x < left + menu.oneconfig$backgroundWidth() && y < top + menu.oneconfig$backgroundHeight()) return false;
        if (screen instanceof CreativeInventoryScreen) {
            for (CreativeModeTab tab : CreativeModeTab.ALL) {
                if (((CreativeScreenAccessor) screen).oneconfig$checkTabClicked(tab, (int) x - left, (int) y - top)) return false;
            }
        }
        return Minecraft.getInstance().player == null || Minecraft.getInstance().player.inventory.getCursorItem() == null;
    }

    private static boolean clickable(Text text) {
        if (text == null) return false;
        Style style = text.getStyle();
        return style.getClickEvent() != null || (Screen.isShiftDown() && style.getInsertion() != null);
    }
    *///?}
}
