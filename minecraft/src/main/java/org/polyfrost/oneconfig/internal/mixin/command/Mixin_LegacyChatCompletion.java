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

import java.util.ArrayDeque;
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
    private ArrayDeque<CompletableFuture<String[]>> oneconfig$clientSuggestions;

    @Unique
    @Nullable
    private ArrayDeque<String> oneconfig$suggestionInputs;

    @Unique
    @Nullable
    private ArrayDeque<Integer> oneconfig$suggestionRequests;

    @Unique
    private int oneconfig$suggestionRequest;

    @Inject(
            method = "goThroughHistory(Ljava/lang/String;Ljava/lang/String;)V",
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/client/gui/screen/game/ChatScreen;completed:Z",
                    opcode = Opcodes.PUTFIELD
            )
    )
    private void oneconfig$prepareClientSuggestions(String text, String cursor, CallbackInfo ci) {
        if (oneconfig$clientSuggestions == null) {
            oneconfig$clientSuggestions = new ArrayDeque<>();
            oneconfig$suggestionInputs = new ArrayDeque<>();
            oneconfig$suggestionRequests = new ArrayDeque<>();
        }

        oneconfig$suggestionRequest++;
        oneconfig$clientSuggestions.addLast(ClientCommandInternals.getCompletions(text));
        oneconfig$suggestionInputs.addLast(text);
        oneconfig$suggestionRequests.addLast(oneconfig$suggestionRequest);
    }

    @WrapMethod(method = "setMessageHistory")
    // the callback only applies the suggestions, and the open screen must still be this instance
    @SuppressWarnings({"FutureReturnValueIgnored", "ReferenceEquality"})
    private void oneconfig$addClientSuggestions(String[] serverSuggestions, Operation<Void> original) {
        if (oneconfig$clientSuggestions == null || oneconfig$clientSuggestions.isEmpty()) {
            original.call((Object) serverSuggestions);
            return;
        }

        CompletableFuture<String[]> future = oneconfig$clientSuggestions.removeFirst();
        String input = oneconfig$suggestionInputs.removeFirst();
        int request = oneconfig$suggestionRequests.removeFirst();
        future.whenCompleteAsync((clientSuggestions, throwable) -> {
            //noinspection ConstantValue
            if (request != oneconfig$suggestionRequest || !completed || Minecraft.getInstance().screen != (Object) this) return;
            int cursor = chatField.getCursor();
            if (cursor != input.length() || !chatField.getText().startsWith(input)) return;
            if (throwable != null) clientSuggestions = new String[0];
            original.call((Object) ClientCommandInternals.mergeSuggestions(serverSuggestions, clientSuggestions));
        }, Minecraft.getInstance()::executeTask);
    }
}
*///?}
