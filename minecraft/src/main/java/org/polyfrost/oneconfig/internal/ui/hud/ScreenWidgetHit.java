package org.polyfrost.oneconfig.internal.ui.hud;

import net.minecraft.client.gui.screens.Screen;
import org.polyfrost.compose.minecraft.screen.ComposeScreen;
import org.polyfrost.oneconfig.api.hud.v1.HudClickInput.ScreenClick;
//? if > 1.8.9 {
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.polyfrost.oneconfig.internal.mixin.render.ContainerScreenAccessor;
//? if < 26.4 {
/*import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import org.polyfrost.oneconfig.internal.mixin.render.CreativeScreenAccessor;
*///?}
//?} else {
/*import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.game.BookEditScreen;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screen.game.inventory.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.game.inventory.InventoryMenuScreen;
import net.minecraft.client.gui.screen.menu.StatsScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ListWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.CreativeModeTab;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import org.lwjgl.input.Mouse;
import org.polyfrost.oneconfig.internal.mixin.render.CreativeScreenAccessor;
import org.polyfrost.oneconfig.internal.mixin.render.LegacyBookScreenAccessor;
import org.polyfrost.oneconfig.internal.mixin.render.LegacyButtonAccessor;
import org.polyfrost.oneconfig.internal.mixin.render.LegacyListWidgetAccessor;
import org.polyfrost.oneconfig.internal.mixin.render.LegacyMenuScreenAccessor;
import org.polyfrost.oneconfig.internal.mixin.render.LegacyScreenWidgetsAccessor;
import org.polyfrost.oneconfig.internal.mixin.render.LegacyStatsScreenAccessor;
import org.polyfrost.oneconfig.internal.mixin.render.LegacyTextFieldAccessor;
*///?}

public final class ScreenWidgetHit {
    private ScreenWidgetHit() {
    }

    public static ScreenClick at(Object current, float x, float y) {
        if (!(current instanceof Screen) || Float.isNaN(x) || Float.isNaN(y)) return ScreenClick.Hud;
        if (current instanceof ComposeScreen) return ((ComposeScreen) current).isPointerOverContent() ? ScreenClick.Screen : ScreenClick.Hud;
        //? if > 1.8.9 {
        if (!(current instanceof AbstractContainerScreen<?>)) return ScreenClick.Ask;
        return inContainer((AbstractContainerScreen<?>) current, x, y) ? ScreenClick.Screen : ScreenClick.Hud;
        //?} else
        //return legacyHit((Screen) current, x, y) ? ScreenClick.Screen : ScreenClick.Hud;
    }

    //? if > 1.8.9 {
    private static boolean inContainer(AbstractContainerScreen<?> screen, float x, float y) {
        if (screen.getChildAt(x, y).isPresent()) return true;
        ContainerScreenAccessor container = (ContainerScreenAccessor) screen;
        //? if < 26.4 {
        /*if (screen instanceof CreativeModeInventoryScreen) {
            CreativeScreenAccessor creative = (CreativeScreenAccessor) screen;
            float tabX = x - container.oneconfig$leftPos();
            float tabY = y - container.oneconfig$topPos();
            for (CreativeModeTab tab : CreativeModeTabs.tabs()) {
                if (creative.oneconfig$checkTabClicked(tab, tabX, tabY)) return true;
            }
        }
        *///?}
        //? if >= 26.4 {
        return !container.oneconfig$hasClickedOutside(x, y);
        //?} else if >= 1.21.9 {
        /*return !container.oneconfig$hasClickedOutside(x, y, container.oneconfig$leftPos(), container.oneconfig$topPos());
        *///?} else
        //return !container.oneconfig$hasClickedOutside(x, y, container.oneconfig$leftPos(), container.oneconfig$topPos(), 0);
    }
    //?} else {
    /*private static boolean legacyHit(Screen screen, float x, float y) {
        if (screen instanceof ChatScreen && clickable(Minecraft.getInstance().gui.getChat().getMessageAt(Mouse.getX(), Mouse.getY()))) return true;
        if (screen instanceof BookEditScreen && clickable(((LegacyBookScreenAccessor) screen).oneconfig$getHoveredText((int) x, (int) y))) return true;
        for (ButtonWidget button : ((LegacyScreenWidgetsAccessor) screen).oneconfig$buttons()) {
            if (button.active && button.visible && x >= button.x && y >= button.y && x < button.x + button.getWidth() && y < button.y + ((LegacyButtonAccessor) button).oneconfig$height()) return true;
        }
        if (screen instanceof InventoryMenuScreen) {
            LegacyMenuScreenAccessor menu = (LegacyMenuScreenAccessor) screen;
            int left = menu.oneconfig$x();
            int top = menu.oneconfig$y();
            if (x >= left && y >= top && x < left + menu.oneconfig$backgroundWidth() && y < top + menu.oneconfig$backgroundHeight()) return true;
            if (screen instanceof CreativeInventoryScreen) {
                for (CreativeModeTab tab : CreativeModeTab.ALL) {
                    if (((CreativeScreenAccessor) screen).oneconfig$checkTabClicked(tab, (int) x - left, (int) y - top)) return true;
                }
            }
        }
        if (screen instanceof StatsScreen) {
            ListWidget list = ((LegacyStatsScreenAccessor) screen).oneconfig$selectedStatsList();
            if (list != null && inList(list, x, y)) return true;
        }
        for (Object widget : ((LegacyScreenWidgetList) screen).oneconfig$widgets()) {
            if (widget instanceof ListWidget) {
                if (inList((ListWidget) widget, x, y)) return true;
            } else if (widget instanceof TextFieldWidget) {
                TextFieldWidget text = (TextFieldWidget) widget;
                LegacyTextFieldAccessor bounds = (LegacyTextFieldAccessor) text;
                if (text.isVisible() && x >= text.x && y >= text.y && x < text.x + bounds.oneconfig$width() && y < text.y + bounds.oneconfig$height()) return true;
            }
        }
        return false;
    }
    *///?}

    //? if = 1.8.9 {
    /*private static boolean clickable(Text text) {
        if (text == null) return false;
        Style style = text.getStyle();
        return style.getClickEvent() != null || (Screen.isShiftDown() && style.getInsertion() != null);
    }

    private static boolean inList(ListWidget list, float x, float y) {
        LegacyListWidgetAccessor bounds = (LegacyListWidgetAccessor) list;
        return x >= bounds.oneconfig$minX() && y >= bounds.oneconfig$minY() && x < bounds.oneconfig$maxX() && y < bounds.oneconfig$maxY();
    }

    private static LegacyScreenWidgetList building;

    public static LegacyScreenWidgetList beginInit(LegacyScreenWidgetList screen) {
        LegacyScreenWidgetList previous = building;
        building = screen;
        return previous;
    }

    public static void endInit(LegacyScreenWidgetList previous) {
        building = previous;
    }

    public static void created(Object widget) {
        LegacyScreenWidgetList screen = building;
        if (screen != null) screen.oneconfig$widgets().add(widget);
    }
    *///?}
}
