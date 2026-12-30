package org.polyfrost.oneconfig.internal.mixin.fixes;

//? if = 1.8.9 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import org.apache.logging.log4j.Logger;
import org.jspecify.annotations.Nullable;
import org.polyfrost.oneconfig.api.ui.v1.keybind.internal.MinecraftKeybindBridgeImpl;
import org.lwjgl.opengl.DisplayMode;
import org.polyfrost.oneconfig.internal.legacy.LegacyOptionsFormat;
import org.polyfrost.oneconfig.internal.utils.ArgentumFullscreen;
import org.polyfrost.oneconfig.internal.utils.LegacyVideoModeFormat;
import org.polyfrost.oneconfig.internal.utils.MacExclusiveFullscreenReset;
import pl.tomgirl.pylon.window.DisplaySdl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Mixin(Options.class)
public abstract class Mixin_RememberUnknownOptions {
    @Unique
    private static final String oneconfig$KEY_PREFIX = "key_";

    @Unique
    private static final String oneconfig$SKIPPED_PREFIX = "Skipping bad option:";

    @Unique
    private static final String oneconfig$LEGACY_PACKS_PREFIX = "oneconfig_legacy_";

    @Shadow
    private File optionsFile;

    @Shadow
    public KeyMapping[] keyMappings;

    @Shadow
    public abstract void save();

    @Unique
    private final List<String> oneconfig$loadedLines = new ArrayList<>();

    @Unique
    private final Set<String> oneconfig$rejectedKeys = new HashSet<>();

    @Unique
    private final Set<String> oneconfig$legacyPackKeys = new HashSet<>();

    @Unique
    private int oneconfig$dataVersion;

    @Inject(method = "load", at = @At("HEAD"))
    private void oneconfig$rememberLines(CallbackInfo ci) {
        oneconfig$loadedLines.clear();
        oneconfig$rejectedKeys.clear();
        oneconfig$legacyPackKeys.clear();
        oneconfig$dataVersion = 0;
        if (optionsFile == null || !optionsFile.exists()) return;
        // vanilla 1.8.9 reads and writes options.txt in the platform charset
        try (BufferedReader reader = new BufferedReader(new FileReader(optionsFile, Charset.defaultCharset()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                oneconfig$loadedLines.add(line);
                if (line.startsWith(oneconfig$LEGACY_PACKS_PREFIX)) {
                    oneconfig$legacyPackKeys.add(oneconfig$keyOf(line.substring(oneconfig$LEGACY_PACKS_PREFIX.length())));
                }
                if (line.startsWith("version:")) {
                    try {
                        oneconfig$dataVersion = Integer.parseInt(line.substring("version:".length()).trim());
                    } catch (NumberFormatException ignored) {
                        // a malformed version line leaves the data version unknown
                    }
                }
            }
        } catch (IOException ignored) {
            // without a readable options file there are no lines to remember
        }
    }

    @Unique
    private void oneconfig$rewriteStaleFormats() {
        for (String line : oneconfig$loadedLines) {
            if (!LegacyOptionsFormat.toModernLine(line, oneconfig$dataVersion).equals(line)) {
                save();
                return;
            }
        }
    }

    @Inject(method = "<init>(Lnet/minecraft/client/Minecraft;Ljava/io/File;)V", at = @At("RETURN"))
    private void oneconfig$applyFullscreenResolution(CallbackInfo ci) {
        int[] size = null;
        Boolean exclusive = null;
        int exclusiveLine = -1;
        for (int i = 0; i < oneconfig$loadedLines.size(); i++) {
            String line = oneconfig$loadedLines.get(i);
            if (line.startsWith(LegacyVideoModeFormat.OPTION_PREFIX)) {
                size = LegacyVideoModeFormat.toSize(line.substring(LegacyVideoModeFormat.OPTION_PREFIX.length()));
            } else if (line.startsWith("exclusiveFullscreen:")) {
                exclusive = "true".equals(line.substring("exclusiveFullscreen:".length()).trim());
                exclusiveLine = i;
            }
        }
        if (MacExclusiveFullscreenReset.pending(optionsFile)) {
            if (Boolean.TRUE.equals(exclusive)) {
                exclusive = false;
                oneconfig$loadedLines.set(exclusiveLine, "exclusiveFullscreen:false");
            }
            MacExclusiveFullscreenReset.reset(optionsFile);
        }
        DisplaySdl display = DisplaySdl.instance();
        if (size != null) display.setFullscreenDisplayMode(new DisplayMode(size[0], size[1], 0, size[2]));
        if (exclusive != null) {
            oneconfig$setExclusive(display, exclusive);
            ArgentumFullscreen.setExclusive(exclusive);
        } else if (size != null && !System.getProperty("os.name", "").startsWith("Mac")) {
            oneconfig$setExclusive(display, true);
            ArgentumFullscreen.setExclusive(true);
        }
        oneconfig$rewriteStaleFormats();
    }

    // setFullscreenMode needs Pylon 0.2.9, and OneConfig still supports 0.2.4
    @SuppressWarnings("deprecation")
    @Unique
    private static void oneconfig$setExclusive(DisplaySdl display, boolean exclusive) {
        display.setExclusiveFullscreen(exclusive);
    }

    @ModifyExpressionValue(
        method = "load",
        at = @At(value = "INVOKE", target = "Ljava/io/BufferedReader;readLine()Ljava/lang/String;", remap = false)
    )
    @Nullable
    private String oneconfig$readModernFormats(@Nullable String line) {
        if (line == null) return null;
        if (line.startsWith(oneconfig$LEGACY_PACKS_PREFIX)) return line.substring(oneconfig$LEGACY_PACKS_PREFIX.length());
        if (oneconfig$legacyPackKeys.contains(oneconfig$keyOf(line))) return "";
        return LegacyOptionsFormat.toLegacyLine(line);
    }

    @WrapOperation(
        method = "load",
        at = @At(value = "INVOKE", target = "Ljava/lang/String;split(Ljava/lang/String;)[Ljava/lang/String;", remap = false)
    )
    private String[] oneconfig$splitKeyOnLastColon(String line, String regex, Operation<String[]> original) {
        if (!line.startsWith(oneconfig$KEY_PREFIX) || !":".equals(regex)) return original.call(line, regex);
        int colon = line.lastIndexOf(':');
        if (colon < 0) return original.call(line, regex);
        return new String[]{line.substring(0, colon), line.substring(colon + 1)};
    }

    @WrapWithCondition(
        method = "load",
        at = @At(value = "INVOKE", target = "Lorg/apache/logging/log4j/Logger;warn(Ljava/lang/String;)V", remap = false)
    )
    private boolean oneconfig$noteRejectedOption(Logger logger, String message) {
        if (message.startsWith(oneconfig$SKIPPED_PREFIX)) {
            String key = oneconfig$keyOf(message.substring(oneconfig$SKIPPED_PREFIX.length()).trim());
            if (key != null) oneconfig$rejectedKeys.add(key);
        }
        return false;
    }

    @Inject(method = "save", at = @At("RETURN"))
    private void oneconfig$writeRememberedLines(CallbackInfo ci, @Share(value = "saved", namespace = "oneconfig") LocalBooleanRef vanillaSaved) {
        // after a failed save the file still holds merged lines, which must not be merged again
        if (!vanillaSaved.get()) return;
        if (oneconfig$loadedLines.isEmpty() || optionsFile == null || !optionsFile.exists()) return;

        Map<String, String> saved = new LinkedHashMap<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(optionsFile, Charset.defaultCharset()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String key = oneconfig$keyOf(line);
                if ("resourcePacks".equals(key) || "incompatibleResourcePacks".equals(key)) {
                    key = oneconfig$LEGACY_PACKS_PREFIX + key;
                    line = oneconfig$LEGACY_PACKS_PREFIX + line;
                }
                if (key != null) saved.put(key, LegacyOptionsFormat.toModernLine(line, oneconfig$dataVersion));
            }
        } catch (IOException e) {
            return;
        }
        if (saved.isEmpty()) return;
        Boolean argentumExclusive = ArgentumFullscreen.isExclusive();
        if (argentumExclusive != null) saved.put("exclusiveFullscreen", "exclusiveFullscreen:" + argentumExclusive);

        Map<String, KeyMapping> mappings = oneconfig$mappingsByKey();
        Set<String> mirrors = oneconfig$mirrorKeys(mappings);
        List<String> merged = new ArrayList<>(oneconfig$loadedLines.size() + saved.size());
        Set<String> emitted = new HashSet<>();

        for (String line : oneconfig$loadedLines) {
            String key = oneconfig$keyOf(line);
            if (key == null) {
                merged.add(line);
                continue;
            }
            if (!emitted.add(key)) continue;

            String fresh = saved.remove(key);
            if (fresh == null) {
                if (!mirrors.contains(key)) merged.add(LegacyOptionsFormat.toModernLine(line, oneconfig$dataVersion));
            } else if (oneconfig$rejectedKeys.contains(key) && !oneconfig$changedThisSession(key, mappings)) {
                merged.add(line);
            } else {
                merged.add(fresh);
            }
        }

        merged.addAll(saved.values());

        File temp = new File(optionsFile.getParentFile(), optionsFile.getName() + ".ocfg-tmp");
        try (PrintWriter writer = new PrintWriter(new FileWriter(temp, Charset.defaultCharset()))) {
            for (String line : merged) {
                writer.println(line);
            }
            if (writer.checkError()) throw new IOException("Could not write " + temp);
        } catch (IOException e) {
            temp.delete();
            return;
        }
        try {
            Files.move(temp.toPath(), optionsFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            temp.delete();
        }
    }

    @Unique
    private boolean oneconfig$changedThisSession(String key, Map<String, KeyMapping> mappings) {
        KeyMapping mapping = mappings.get(key);
        return mapping != null && mapping.getKeyCode() != mapping.getDefaultKeyCode();
    }

    @Unique
    private Map<String, KeyMapping> oneconfig$mappingsByKey() {
        Map<String, KeyMapping> byKey = new HashMap<>();
        if (keyMappings == null) return byKey;
        for (KeyMapping mapping : keyMappings) {
            byKey.put(oneconfig$KEY_PREFIX + mapping.getName(), mapping);
        }
        return byKey;
    }

    @Unique
    private Set<String> oneconfig$mirrorKeys(Map<String, KeyMapping> mappings) {
        Set<String> keys = new HashSet<>();
        MinecraftKeybindBridgeImpl bridge = MinecraftKeybindBridgeImpl.instance();
        if (bridge == null) return keys;
        for (Map.Entry<String, KeyMapping> entry : mappings.entrySet()) {
            if (bridge.bindFor(entry.getValue()) != null) keys.add(entry.getKey());
        }
        return keys;
    }

    @Unique
    @Nullable
    private static String oneconfig$keyOf(String line) {
        int colon = line.startsWith(oneconfig$KEY_PREFIX) ? line.lastIndexOf(':') : line.indexOf(':');
        return colon > 0 ? line.substring(0, colon) : null;
    }
}
*///?}
