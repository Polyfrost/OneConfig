package org.polyfrost.oneconfig.internal.ui.hud;

import net.minecraft.client.gui.screens.Screen;
import org.polyfrost.compose.minecraft.screen.ComposeScreen;
import org.polyfrost.oneconfig.api.hud.v1.HudClickInput.ScreenClick;
//? if > 1.8.9 {
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.polyfrost.oneconfig.internal.mixin.render.ContainerScreenAccessor;
//?}
//? if > 1.8.9 && < 26.4 {
/*import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import org.polyfrost.oneconfig.internal.mixin.render.CreativeScreenAccessor;
*///?}
//? if = 1.8.9 {
/*import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.game.inventory.CreativeInventoryScreen;
import net.minecraft.item.CreativeModeTab;
import org.polyfrost.oneconfig.internal.mixin.render.CreativeScreenAccessor;
import org.polyfrost.oneconfig.internal.mixin.render.LegacyMenuScreenAccessor;
import net.minecraft.client.gui.screen.game.inventory.InventoryMenuScreen;
import net.minecraft.client.gui.screen.menu.GameMenuScreen;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import org.lwjgl.input.Mouse;
import org.polyfrost.oneconfig.internal.mixin.render.LegacyChatScreenAccessor;
import org.polyfrost.oneconfig.internal.mixin.render.LegacyScreenWidgetsAccessor;
import org.polyfrost.oneconfig.internal.mixin.render.LegacyTextFieldAccessor;
*///?}

public final class ScreenWidgetHit {
    private ScreenWidgetHit() {
    }

    //? if = 1.8.9
    //public static boolean legacyButtonPressed;

    public static ScreenClick at(Object current, float x, float y) {
        if (!(current instanceof Screen) || Float.isNaN(x) || Float.isNaN(y)) return ScreenClick.Hud;
        if (current instanceof ComposeScreen) return ((ComposeScreen) current).isPointerOverContent() ? ScreenClick.Screen : ScreenClick.Hud;
        //? if > 1.8.9 {
        return ScreenClick.Ask;
        //?} else {
        /*if (current instanceof InventoryMenuScreen) return ScreenClick.Ask;
        return legacyHudGetsClick((Screen) current, x, y) ? ScreenClick.Hud : ScreenClick.Screen;
        *///?}
    }

    public static boolean screenTakesPointer(Object current, float x, float y) {
        if (!(current instanceof Screen) || Float.isNaN(x) || Float.isNaN(y)) return false;
        //? if > 1.8.9 {
        Screen screen = (Screen) current;
        if (screen.getChildAt(x, y).isPresent()) return true;
        if (!(screen instanceof AbstractContainerScreen<?>)) return false;
        AbstractContainerScreen<?> container = (AbstractContainerScreen<?>) screen;
        if (!container.getMenu().getCarried().isEmpty()) return true;
        ContainerScreenAccessor bounds = (ContainerScreenAccessor) container;
        int left = bounds.oneconfig$leftPos();
        int top = bounds.oneconfig$topPos();
        //? if < 26.4 {
        /*if (bounds.oneconfig$hoveredSlot() != null) return true;
        if (screen instanceof CreativeModeInventoryScreen) {
            CreativeScreenAccessor creative = (CreativeScreenAccessor) screen;
            for (CreativeModeTab tab : CreativeModeTabs.tabs()) {
                if (creative.oneconfig$checkTabClicked(tab, x - left, y - top)) return true;
            }
        }
        *///?}
        return x >= left && y >= top && x < left + bounds.oneconfig$imageWidth() && y < top + bounds.oneconfig$imageHeight();
        //?} else {
        /*if (!(current instanceof InventoryMenuScreen)) return false;
        Screen screen = (Screen) current;
        for (ButtonWidget button : ((LegacyScreenWidgetsAccessor) screen).oneconfig$buttons()) {
            if (button.active && button.visible && button.isHovered()) return true;
        }
        if (Minecraft.getInstance().player.inventory.getCursorItem() != null) return true;
        LegacyMenuScreenAccessor bounds = (LegacyMenuScreenAccessor) screen;
        int left = bounds.oneconfig$x();
        int top = bounds.oneconfig$y();
        if (screen instanceof CreativeInventoryScreen) {
            CreativeScreenAccessor creative = (CreativeScreenAccessor) screen;
            for (CreativeModeTab tab : CreativeModeTab.ALL) {
                if (tab != null && creative.oneconfig$checkTabClicked(tab, (int) x - left, (int) y - top)) return true;
            }
        }
        return x >= left && y >= top && x < left + bounds.oneconfig$backgroundWidth() && y < top + bounds.oneconfig$backgroundHeight();
        *///?}
    }

    //? if = 1.8.9 {
    /*private static boolean legacyHudGetsClick(Screen screen, float x, float y) {
        if (!(screen instanceof ChatScreen) && screen.getClass() != GameMenuScreen.class) return false;
        for (ButtonWidget button : ((LegacyScreenWidgetsAccessor) screen).oneconfig$buttons()) {
            if (button.active && button.visible && button.isHovered()) return false;
        }
        if (screen instanceof ChatScreen) {
            if (clickable(Minecraft.getInstance().gui.getChat().getMessageAt(Mouse.getX(), Mouse.getY()))) return false;
            TextFieldWidget field = ((LegacyChatScreenAccessor) screen).oneconfig$chatField();
            LegacyTextFieldAccessor bounds = (LegacyTextFieldAccessor) field;
            return field == null || x < field.x || y < field.y || x >= field.x + bounds.oneconfig$width() || y >= field.y + bounds.oneconfig$height();
        }
        return true;
    }

    private static boolean clickable(Text text) {
        if (text == null) return false;
        Style style = text.getStyle();
        return style.getClickEvent() != null || (Screen.isShiftDown() && style.getInsertion() != null);
    }
    *///?}
}
