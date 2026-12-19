package org.polyfrost.oneconfig.internal.legacy;

//? if = 1.8.9 {
/*import java.lang.reflect.Field;
import java.util.Arrays;

import org.lwjgl.input.Keyboard;
import org.lwjgl.sdl.SDLScancode;

import static org.lwjgl.input.Keyboard.KEY_ADD;
import static org.lwjgl.input.Keyboard.KEY_APPS;
import static org.lwjgl.input.Keyboard.KEY_BACK;
import static org.lwjgl.input.Keyboard.KEY_BACKSLASH;
import static org.lwjgl.input.Keyboard.KEY_CAPITAL;
import static org.lwjgl.input.Keyboard.KEY_CONVERT;
import static org.lwjgl.input.Keyboard.KEY_DECIMAL;
import static org.lwjgl.input.Keyboard.KEY_DIVIDE;
import static org.lwjgl.input.Keyboard.KEY_KANA;
import static org.lwjgl.input.Keyboard.KEY_LBRACKET;
import static org.lwjgl.input.Keyboard.KEY_LCONTROL;
import static org.lwjgl.input.Keyboard.KEY_LMENU;
import static org.lwjgl.input.Keyboard.KEY_LMETA;
import static org.lwjgl.input.Keyboard.KEY_MULTIPLY;
import static org.lwjgl.input.Keyboard.KEY_NEXT;
import static org.lwjgl.input.Keyboard.KEY_NOCONVERT;
import static org.lwjgl.input.Keyboard.KEY_NONE;
import static org.lwjgl.input.Keyboard.KEY_NUMLOCK;
import static org.lwjgl.input.Keyboard.KEY_NUMPAD0;
import static org.lwjgl.input.Keyboard.KEY_NUMPAD1;
import static org.lwjgl.input.Keyboard.KEY_NUMPAD2;
import static org.lwjgl.input.Keyboard.KEY_NUMPAD3;
import static org.lwjgl.input.Keyboard.KEY_NUMPAD4;
import static org.lwjgl.input.Keyboard.KEY_NUMPAD5;
import static org.lwjgl.input.Keyboard.KEY_NUMPAD6;
import static org.lwjgl.input.Keyboard.KEY_NUMPAD7;
import static org.lwjgl.input.Keyboard.KEY_NUMPAD8;
import static org.lwjgl.input.Keyboard.KEY_NUMPAD9;
import static org.lwjgl.input.Keyboard.KEY_NUMPADCOMMA;
import static org.lwjgl.input.Keyboard.KEY_NUMPADENTER;
import static org.lwjgl.input.Keyboard.KEY_NUMPADEQUALS;
import static org.lwjgl.input.Keyboard.KEY_PRINT_SCREEN;
import static org.lwjgl.input.Keyboard.KEY_PRIOR;
import static org.lwjgl.input.Keyboard.KEY_RBRACKET;
import static org.lwjgl.input.Keyboard.KEY_RCONTROL;
import static org.lwjgl.input.Keyboard.KEY_RMENU;
import static org.lwjgl.input.Keyboard.KEY_RMETA;
import static org.lwjgl.input.Keyboard.KEY_SCROLL;
import static org.lwjgl.input.Keyboard.KEY_SUBTRACT;
import static org.lwjgl.input.Keyboard.KEY_WORLD_1;
import static org.lwjgl.input.Keyboard.KEY_YEN;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_APPLICATION;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_BACKSPACE;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_CAPSLOCK;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_COUNT;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_INTERNATIONAL2;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_INTERNATIONAL3;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_INTERNATIONAL4;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_INTERNATIONAL5;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_KP_0;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_KP_1;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_KP_2;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_KP_3;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_KP_4;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_KP_5;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_KP_6;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_KP_7;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_KP_8;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_KP_9;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_KP_COMMA;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_KP_DECIMAL;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_KP_DIVIDE;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_KP_ENTER;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_KP_EQUALS;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_KP_MINUS;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_KP_MULTIPLY;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_KP_PERIOD;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_KP_PLUS;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_LALT;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_LCTRL;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_LEFTBRACKET;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_LGUI;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_MENU;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_MODE;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_NONUSBACKSLASH;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_NONUSHASH;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_NUMLOCKCLEAR;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_PAGEDOWN;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_PAGEUP;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_PRINTSCREEN;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_RALT;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_RCTRL;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_RGUI;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_RIGHTBRACKET;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_SCROLLLOCK;
import static org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_UNKNOWN;

public class KeyCodes {
    static final int UNMAPPED = -1;
    private static final int[] SDL_TO_LWJGL = createMappings();
    private static final int[] LWJGL_TO_SDL = createReverseMappings();

    private KeyCodes() {}

    public static int toLegacy(int keyCode) {
        int translated = translate(keyCode);
        return translated == UNMAPPED ? Keyboard.KEY_NONE : translated;
    }

    // InputConstants.UNKNOWN is a shared sentinel
    @SuppressWarnings("ReferenceEquality")
    public static int toLegacy(InputConstants.Key key) {
        if (key == InputConstants.UNKNOWN) return Keyboard.KEY_NONE;
        if (key.getType() == InputConstants.Type.MOUSE) {
            int button = mouseToLegacy(key.getValue());
            return button < 0 ? Keyboard.KEY_NONE : button - 100;
        }
        return toLegacy(key.getValue());
    }

    public static InputConstants.Key fromLegacy(int keyCode) {
        if (keyCode == Keyboard.KEY_NONE) return InputConstants.UNKNOWN;
        if (keyCode < 0) {
            int button = mouseFromLegacy(keyCode + 100);
            return button == 0 ? InputConstants.UNKNOWN : InputConstants.Type.MOUSE.getOrCreate(button);
        }
        if (keyCode >= LWJGL_TO_SDL.length) return InputConstants.UNKNOWN;
        int scancode = LWJGL_TO_SDL[keyCode];
        return scancode == SDL_SCANCODE_UNKNOWN
            ? InputConstants.UNKNOWN
            : InputConstants.Type.KEYBOARD.getOrCreate(scancode);
    }

    public static int mouseToLegacy(int button) {
        return switch (button) {
            case InputConstants.MOUSE_BUTTON_LEFT -> 0;
            case InputConstants.MOUSE_BUTTON_RIGHT -> 1;
            case InputConstants.MOUSE_BUTTON_MIDDLE -> 2;
            default -> button >= 4 ? button - 1 : -1;
        };
    }

    public static int mouseFromLegacy(int button) {
        return switch (button) {
            case 0 -> InputConstants.MOUSE_BUTTON_LEFT;
            case 1 -> InputConstants.MOUSE_BUTTON_RIGHT;
            case 2 -> InputConstants.MOUSE_BUTTON_MIDDLE;
            default -> button >= 3 ? button + 1 : 0;
        };
    }

    static int translate(int scancode) {
        return scancode >= 0 && scancode < SDL_TO_LWJGL.length
            ? SDL_TO_LWJGL[scancode]
            : UNMAPPED;
    }

    private static int[] createMappings() {
        int[] mappings = new int[SDL_SCANCODE_COUNT];
        Arrays.fill(mappings, UNMAPPED);

        mapMatchingNames(mappings);

        map(mappings, SDL_SCANCODE_UNKNOWN, KEY_NONE);
        map(mappings, SDL_SCANCODE_LEFTBRACKET, KEY_LBRACKET);
        map(mappings, SDL_SCANCODE_RIGHTBRACKET, KEY_RBRACKET);
        map(mappings, SDL_SCANCODE_BACKSPACE, KEY_BACK);
        map(mappings, SDL_SCANCODE_PAGEUP, KEY_PRIOR);
        map(mappings, SDL_SCANCODE_PAGEDOWN, KEY_NEXT);
        map(mappings, SDL_SCANCODE_CAPSLOCK, KEY_CAPITAL);
        map(mappings, SDL_SCANCODE_SCROLLLOCK, KEY_SCROLL);
        map(mappings, SDL_SCANCODE_NUMLOCKCLEAR, KEY_NUMLOCK);
        map(mappings, SDL_SCANCODE_PRINTSCREEN, KEY_PRINT_SCREEN);

        map(mappings, SDL_SCANCODE_KP_0, KEY_NUMPAD0);
        map(mappings, SDL_SCANCODE_KP_1, KEY_NUMPAD1);
        map(mappings, SDL_SCANCODE_KP_2, KEY_NUMPAD2);
        map(mappings, SDL_SCANCODE_KP_3, KEY_NUMPAD3);
        map(mappings, SDL_SCANCODE_KP_4, KEY_NUMPAD4);
        map(mappings, SDL_SCANCODE_KP_5, KEY_NUMPAD5);
        map(mappings, SDL_SCANCODE_KP_6, KEY_NUMPAD6);
        map(mappings, SDL_SCANCODE_KP_7, KEY_NUMPAD7);
        map(mappings, SDL_SCANCODE_KP_8, KEY_NUMPAD8);
        map(mappings, SDL_SCANCODE_KP_9, KEY_NUMPAD9);
        map(mappings, SDL_SCANCODE_KP_PERIOD, KEY_DECIMAL);
        map(mappings, SDL_SCANCODE_KP_DECIMAL, KEY_DECIMAL);
        map(mappings, SDL_SCANCODE_KP_DIVIDE, KEY_DIVIDE);
        map(mappings, SDL_SCANCODE_KP_MULTIPLY, KEY_MULTIPLY);
        map(mappings, SDL_SCANCODE_KP_MINUS, KEY_SUBTRACT);
        map(mappings, SDL_SCANCODE_KP_PLUS, KEY_ADD);
        map(mappings, SDL_SCANCODE_KP_ENTER, KEY_NUMPADENTER);
        map(mappings, SDL_SCANCODE_KP_EQUALS, KEY_NUMPADEQUALS);
        map(mappings, SDL_SCANCODE_KP_COMMA, KEY_NUMPADCOMMA);

        map(mappings, SDL_SCANCODE_LCTRL, KEY_LCONTROL);
        map(mappings, SDL_SCANCODE_LALT, KEY_LMENU);
        map(mappings, SDL_SCANCODE_LGUI, KEY_LMETA);
        map(mappings, SDL_SCANCODE_RCTRL, KEY_RCONTROL);
        map(mappings, SDL_SCANCODE_RALT, KEY_RMENU);
        map(mappings, SDL_SCANCODE_MODE, KEY_RMENU);
        map(mappings, SDL_SCANCODE_RGUI, KEY_RMETA);
        map(mappings, SDL_SCANCODE_APPLICATION, KEY_APPS);
        map(mappings, SDL_SCANCODE_MENU, KEY_APPS);

        map(mappings, SDL_SCANCODE_NONUSBACKSLASH, KEY_WORLD_1);
        map(mappings, SDL_SCANCODE_NONUSHASH, KEY_BACKSLASH);
        map(mappings, SDL_SCANCODE_INTERNATIONAL2, KEY_KANA);
        map(mappings, SDL_SCANCODE_INTERNATIONAL3, KEY_YEN);
        map(mappings, SDL_SCANCODE_INTERNATIONAL4, KEY_CONVERT);
        map(mappings, SDL_SCANCODE_INTERNATIONAL5, KEY_NOCONVERT);

        return mappings;
    }

    private static void mapMatchingNames(int[] mappings) {
        for (Field lwjglKey : Keyboard.class.getFields()) {
            if (!lwjglKey.getName().startsWith("KEY_") || lwjglKey.getType() != int.class) {
                continue;
            }

            try {
                Field sdlScancode = SDLScancode.class.getField("SDL_SCANCODE_" + lwjglKey.getName().substring(4));
                map(mappings, sdlScancode.getInt(null), lwjglKey.getInt(null));
            } catch (NoSuchFieldException ignored) {
                // SDL has no scancode with this name, so the key keeps its default mapping
            } catch (IllegalAccessException exception) {
                throw new ExceptionInInitializerError(exception);
            }
        }
    }

    private static void map(int[] mappings, int scancode, int lwjglKey) {
        mappings[scancode] = lwjglKey;
    }

    private static int[] createReverseMappings() {
        int[] mappings = new int[Keyboard.KEYBOARD_SIZE];
        for (int scancode = 1; scancode < SDL_TO_LWJGL.length; scancode++) {
            int lwjglKey = SDL_TO_LWJGL[scancode];
            if (lwjglKey > KEY_NONE && lwjglKey < mappings.length && mappings[lwjglKey] == SDL_SCANCODE_UNKNOWN) {
                mappings[lwjglKey] = scancode;
            }
        }
        return mappings;
    }
}
*///?}
