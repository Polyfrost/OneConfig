package org.polyfrost.oneconfig.internal.mixin.events;

//? if sdl {
import org.lwjgl.sdl.SDL_DropEvent;
import org.lwjgl.sdl.SDL_Event;
import org.polyfrost.oneconfig.api.platform.v1.Platform;
import org.polyfrost.oneconfig.api.platform.v1.internal.ScreenPlatformImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
//?}

//? if >= 26.3 {
import com.mojang.blaze3d.platform.SDLEventHandler;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}

//? if = 1.8.9 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import org.lwjgl.sdl.SDLEvents;
import org.spongepowered.asm.mixin.Unique;
*///?}

//? if >= 26.3 {
@Mixin(SDLEventHandler.class)
public class Mixin_FileDrop {
    // 26.4 no longer passes the event to the complete handler, but every file event carries the same position
    //~ if >= 26.4 'handleDropCompleteEvent' -> 'handleDropFileEvent'
    @Inject(method = "handleDropFileEvent", at = @At("HEAD"))
    private void oneconfig$recordDropPosition(SDL_Event event, CallbackInfo ci) {
        SDL_DropEvent drop = event.drop();
        ((ScreenPlatformImpl) Platform.screen()).recordDropPosition(drop.x(), drop.y());
    }
}
//?} elif = 1.8.9 {
/*@Mixin(targets = "pl.tomgirl.pylon.window.DisplaySdl", remap = false)
public class Mixin_FileDrop {
    @Unique
    private final List<Path> oneconfig$droppedFiles = new ArrayList<>();

    @WrapOperation(
        method = "pollEvents",
        at = @At(value = "INVOKE", target = "Lorg/lwjgl/sdl/SDLEvents;SDL_PollEvent(Lorg/lwjgl/sdl/SDL_Event;)Z"),
        remap = false
    )
    private boolean oneconfig$collectDroppedFiles(SDL_Event event, Operation<Boolean> original) {
        boolean polled = original.call(event);
        if (polled) oneconfig$handleDropEvent(event);
        return polled;
    }

    @Unique
    private void oneconfig$handleDropEvent(SDL_Event event) {
        switch (event.type()) {
            case SDLEvents.SDL_EVENT_DROP_BEGIN -> oneconfig$droppedFiles.clear();
            case SDLEvents.SDL_EVENT_DROP_FILE -> {
                String data = event.drop().dataString();
                if (data == null) return;
                try {
                    oneconfig$droppedFiles.add(Paths.get(data));
                } catch (InvalidPathException ignored) {
                    // a path this platform can't represent is skipped
                }
            }
            case SDLEvents.SDL_EVENT_DROP_COMPLETE -> {
                if (oneconfig$droppedFiles.isEmpty()) return;
                SDL_DropEvent drop = event.drop();
                List<Path> paths = List.copyOf(oneconfig$droppedFiles);
                oneconfig$droppedFiles.clear();
                ((ScreenPlatformImpl) Platform.screen()).dispatchFileDrop(paths, drop.x(), drop.y());
            }
            default -> {
            }
        }
    }
}
*///?}
