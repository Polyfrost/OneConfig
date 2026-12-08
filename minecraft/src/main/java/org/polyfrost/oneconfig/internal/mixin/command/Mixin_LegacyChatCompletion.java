package org.polyfrost.oneconfig.internal.mixin.command;

//? if = 1.8.9 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import org.jetbrains.annotations.Nullable;
import org.objectweb.asm.Opcodes;
import org.polyfrost.oneconfig.internal.legacy.command.ClientCommandInternals;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.concurrent.CompletableFuture;

// Apply above default mixin priority
@Mixin(value = ChatScreen.class, priority = 1100)
public abstract class Mixin_LegacyChatCompletion {
    @Shadow
    private boolean completed;

    @Shadow
    protected TextFieldWidget chatField;

    @Unique
    @Nullable
    private CompletableFuture<String[]> ocfg$clientSuggestions;

    @Unique
    @Nullable
    private String ocfg$suggestionInput;

    @Unique
    private int ocfg$suggestionRequest;

    @Inject(
            method = "goThroughHistory(Ljava/lang/String;Ljava/lang/String;)V",
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/client/gui/screen/game/ChatScreen;completed:Z",
                    opcode = Opcodes.PUTFIELD
            )
    )
    private void ocfg$prepareClientSuggestions(String text, String cursor, CallbackInfo ci) {
        ocfg$suggestionRequest++;
        ocfg$clientSuggestions = ClientCommandInternals.getCompletions(text);
        ocfg$suggestionInput = text;
    }

    @Inject(
            method = "keyPressed(CI)V",
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/client/gui/screen/game/ChatScreen;completed:Z",
                    opcode = Opcodes.PUTFIELD
            )
    )
    private void ocfg$clearClientSuggestions(char chr, int key, CallbackInfo ci) {
        ocfg$clientSuggestions = null;
        ocfg$suggestionInput = null;
    }

    @WrapMethod(method = "setMessageHistory")
    private void ocfg$addClientSuggestions(String[] serverSuggestions, Operation<Void> original) {
        CompletableFuture<String[]> future = ocfg$clientSuggestions;
        String input = ocfg$suggestionInput;
        if (future == null || input == null) {
            original.call((Object) serverSuggestions);
            return;
        }

        int request = ocfg$suggestionRequest;
        future.whenCompleteAsync((clientSuggestions, throwable) -> {
            //noinspection ConstantValue
            if (request != ocfg$suggestionRequest || !completed || Minecraft.getInstance().screen != (Object) this) return;
            int cursor = chatField.getCursor();
            if (cursor != input.length() || !chatField.getText().startsWith(input)) return;
            if (throwable != null) clientSuggestions = new String[0];
            original.call((Object) ClientCommandInternals.mergeSuggestions(serverSuggestions, clientSuggestions));
        }, Minecraft.getInstance()::executeTask);
    }
}
*///?}
