package org.polyfrost.oneconfig.internal.mixin;

//? if > 1.8.9 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Options.class)
public class Mixin_VersionedResourcePacks {
    @Shadow
    public List<String> resourcePacks;

    @Shadow
    public List<String> incompatibleResourcePacks;

    @Unique
    private final Map<String, String> oneconfig$legacyPacks = new HashMap<>();

    @Unique
    private List<String> oneconfig$loadedPacks = new ArrayList<>();

    @Unique
    private final Set<String> oneconfig$heldPacks = new LinkedHashSet<>();

    @Unique
    private List<String> oneconfig$loadedIncompatiblePacks = new ArrayList<>();

    @Unique
    private final Set<String> oneconfig$compatibleHerePacks = new LinkedHashSet<>();

    @Inject(method = "loadSelectedResourcePacks", at = @At("HEAD"))
    private void oneconfig$rememberLoadedPacks(PackRepository repository, CallbackInfo ci) {
        oneconfig$loadedPacks = new ArrayList<>(resourcePacks);
        oneconfig$loadedIncompatiblePacks = new ArrayList<>(incompatibleResourcePacks);
    }

    @Inject(method = "loadSelectedResourcePacks", at = @At("TAIL"))
    private void oneconfig$holdIncompatiblePacks(PackRepository repository, CallbackInfo ci) {
        oneconfig$heldPacks.clear();
        for (String id : oneconfig$loadedPacks) {
            if (resourcePacks.contains(id)) continue;
            Pack pack = repository.getPack(id);
            if (pack == null && !id.startsWith("file/")) pack = repository.getPack("file/" + id);
            if (pack != null ? !pack.getCompatibility().isCompatible() : oneconfig$packFileExists(id)) oneconfig$heldPacks.add(id);
        }
        oneconfig$compatibleHerePacks.clear();
        for (String id : oneconfig$loadedIncompatiblePacks) {
            if (!incompatibleResourcePacks.contains(id) && resourcePacks.contains(id)) oneconfig$compatibleHerePacks.add(id);
        }
        if (oneconfig$compatibleHerePacks.isEmpty()) return;
        Set<String> selected = new LinkedHashSet<>();
        for (String id : resourcePacks) {
            Pack pack = repository.getPack(id);
            if (pack == null && !id.startsWith("file/")) pack = repository.getPack("file/" + id);
            if (pack != null) selected.add(pack.getId());
        }
        repository.setSelected(selected);
    }

    @Inject(method = "updateResourcePacks", at = @At("TAIL"))
    private void oneconfig$releaseReselectedPacks(PackRepository repository, CallbackInfo ci) {
        oneconfig$heldPacks.removeIf(id -> oneconfig$indexOf(resourcePacks, id) >= 0);
        oneconfig$compatibleHerePacks.removeIf(id -> !resourcePacks.contains(id));
    }

    @WrapOperation(
            method = "processOptions",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Options$FieldAccess;process(Ljava/lang/String;Ljava/lang/Object;Ljava/util/function/Function;Ljava/util/function/Function;)Ljava/lang/Object;"))
    // saving returns the list it was given, so the same instance means nothing was read
    @SuppressWarnings("ReferenceEquality")
    private Object oneconfig$carryLegacyPackLists(Options.FieldAccess access, String name, Object value, Function<String, Object> reader, Function<Object, String> writer, Operation<Object> original) {
        Object result;
        if (name.equals("resourcePacks") && !oneconfig$heldPacks.isEmpty()) {
            List<String> withHeld = oneconfig$withHeldPacks(resourcePacks);
            result = original.call(access, name, withHeld, reader, writer);
            if (result == withHeld) result = value;
        } else if (name.equals("incompatibleResourcePacks") && !(oneconfig$compatibleHerePacks.isEmpty() && oneconfig$heldPacks.isEmpty())) {
            List<String> withCompatibleHere = new ArrayList<>(incompatibleResourcePacks);
            for (String id : oneconfig$compatibleHerePacks) {
                if (resourcePacks.contains(id) && !withCompatibleHere.contains(id)) withCompatibleHere.add(id);
            }
            for (String id : oneconfig$heldPacks) {
                if (oneconfig$loadedIncompatiblePacks.contains(id) && !withCompatibleHere.contains(id)) withCompatibleHere.add(id);
            }
            result = original.call(access, name, withCompatibleHere, reader, writer);
            if (result == withCompatibleHere) result = value;
        } else {
            result = original.call(access, name, value, reader, writer);
        }
        if (name.equals("resourcePacks") || name.equals("incompatibleResourcePacks")) {
            String key = "oneconfig_legacy_" + name;
            // the legacy key is OneConfig's own, so it goes to the field access directly rather than through other mods' wraps
            oneconfig$legacyPacks.put(key, access.process(key, oneconfig$legacyPacks.getOrDefault(key, writer.apply(result)), Function.identity(), Function.identity()));
        }
        return result;
    }

    @Unique
    private List<String> oneconfig$withHeldPacks(List<String> selected) {
        List<String> merged = new ArrayList<>(selected);
        for (int i = 0; i < oneconfig$loadedPacks.size(); i++) {
            String id = oneconfig$loadedPacks.get(i);
            if (!oneconfig$heldPacks.contains(id) || oneconfig$indexOf(merged, id) >= 0) continue;
            int at = 0;
            for (int j = i - 1; j >= 0; j--) {
                int below = oneconfig$indexOf(merged, oneconfig$loadedPacks.get(j));
                if (below >= 0) {
                    at = below + 1;
                    break;
                }
            }
            merged.add(at, id);
        }
        return merged;
    }

    @Unique
    private static boolean oneconfig$packFileExists(String id) {
        try {
            return Files.exists(Minecraft.getInstance().getResourcePackDirectory().resolve(id.startsWith("file/") ? id.substring("file/".length()) : id));
        } catch (InvalidPathException e) {
            return false;
        }
    }

    @Unique
    private static int oneconfig$indexOf(List<String> packs, String id) {
        String bare = id.startsWith("file/") ? id.substring("file/".length()) : id;
        for (int i = 0; i < packs.size(); i++) {
            String pack = packs.get(i);
            if (pack.equals(bare) || pack.equals("file/" + bare)) return i;
        }
        return -1;
    }
}
//?}
