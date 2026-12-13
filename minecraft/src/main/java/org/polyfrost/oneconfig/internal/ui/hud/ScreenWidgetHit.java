package org.polyfrost.oneconfig.internal.ui.hud;

import net.minecraft.client.gui.screens.Screen;
import org.polyfrost.compose.minecraft.screen.ComposeScreen;
//? if > 1.8.9 {
//? if >= 26.4 {
import net.minecraft.client.InputType;
import net.minecraft.client.Minecraft;
//?}
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.polyfrost.oneconfig.internal.mixin.render.ContainerScreenAccessor;
//?} else {
/*import net.minecraft.client.gui.screen.game.inventory.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.game.inventory.InventoryMenuScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ListWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import org.polyfrost.oneconfig.internal.mixin.render.LegacyButtonAccessor;
import org.polyfrost.oneconfig.internal.mixin.render.LegacyListWidgetAccessor;
import org.polyfrost.oneconfig.internal.mixin.render.LegacyMenuScreenAccessor;
import org.polyfrost.oneconfig.internal.mixin.render.LegacyScreenWidgetsAccessor;
import org.polyfrost.oneconfig.internal.mixin.render.LegacyTextFieldAccessor;
*///?}

public final class ScreenWidgetHit {
    private ScreenWidgetHit() {
    }

    public static boolean at(Object current, float x, float y) {
        if (!(current instanceof Screen) || Float.isNaN(x) || Float.isNaN(y)) return false;
        if (current instanceof ComposeScreen) return ((ComposeScreen) current).isPointerOverContent();
        Screen screen = (Screen) current;
        //? if > 1.8.9 {
        //? if >= 26.4
        Minecraft.getInstance().setLastInputType(InputType.MOUSE);
        if (screen.getChildAt(x, y).isPresent()) return true;
        if (screen instanceof AbstractContainerScreen<?>) {
            ContainerScreenAccessor container = (ContainerScreenAccessor) screen;
            //? if >= 26.4 {
            return !container.oneconfig$hasClickedOutside(x, y);
            //?} else if >= 1.21.9 {
            /*return !container.oneconfig$hasClickedOutside(x, y, container.oneconfig$leftPos(), container.oneconfig$topPos());
            *///?} else
            //return !container.oneconfig$hasClickedOutside(x, y, container.oneconfig$leftPos(), container.oneconfig$topPos(), 0);
        }
        return false;
        //?} else {
        /*for (ButtonWidget button : ((LegacyScreenWidgetsAccessor) screen).oneconfig$buttons()) {
            if (button.visible && x >= button.x && y >= button.y && x < button.x + button.getWidth() && y < button.y + ((LegacyButtonAccessor) button).oneconfig$height()) return true;
        }
        if (screen instanceof InventoryMenuScreen) {
            LegacyMenuScreenAccessor menu = (LegacyMenuScreenAccessor) screen;
            int left = menu.oneconfig$x();
            int top = menu.oneconfig$y();
            int width = menu.oneconfig$backgroundWidth();
            int height = menu.oneconfig$backgroundHeight();
            if (screen instanceof CreativeInventoryScreen) {
                top -= CREATIVE_TAB_HEIGHT;
                width += 3;
                height += 2 * CREATIVE_TAB_HEIGHT + 1;
            }
            if (x >= left && y >= top && x < left + width && y < top + height) return true;
        }
        for (Object widget : ((LegacyScreenWidgetList) screen).oneconfig$widgets()) {
            if (widget instanceof ListWidget) {
                LegacyListWidgetAccessor bounds = (LegacyListWidgetAccessor) widget;
                if (x >= bounds.oneconfig$minX() && y >= bounds.oneconfig$minY() && x < bounds.oneconfig$maxX() && y < bounds.oneconfig$maxY()) return true;
            } else if (widget instanceof TextFieldWidget) {
                TextFieldWidget text = (TextFieldWidget) widget;
                LegacyTextFieldAccessor bounds = (LegacyTextFieldAccessor) text;
                if (text.isVisible() && x >= text.x && y >= text.y && x < text.x + bounds.oneconfig$width() && y < text.y + bounds.oneconfig$height()) return true;
            }
        }
        return false;
        *///?}
    }

    //? if = 1.8.9 {
    /*private static final int CREATIVE_TAB_HEIGHT = 32;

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
