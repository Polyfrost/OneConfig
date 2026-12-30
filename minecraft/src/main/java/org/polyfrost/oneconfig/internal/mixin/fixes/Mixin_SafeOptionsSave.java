package org.polyfrost.oneconfig.internal.mixin.fixes;

//? if > 1.8.9 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.client.Options;
import org.polyfrost.oneconfig.internal.utils.SafeOptionsFile;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintWriter;

@Mixin(Options.class)
public class Mixin_SafeOptionsSave {
    @Shadow
    @Final
    private File optionsFile;

    @WrapOperation(method = "save", at = @At(value = "NEW", target = "(Ljava/io/File;)Ljava/io/FileOutputStream;"))
    private FileOutputStream oneconfig$writeTemporaryFile(File file, Operation<FileOutputStream> original, @Share("temporary") LocalRef<File> temporary) {
        File replacement = SafeOptionsFile.temporary(file);
        temporary.set(replacement);
        return original.call(replacement == null ? file : replacement);
    }

    // the first close is the one reached without an exception
    @WrapOperation(method = "save", at = @At(value = "INVOKE", target = "Ljava/io/PrintWriter;close()V", ordinal = 0))
    private void oneconfig$replaceOptions(PrintWriter writer, Operation<Void> original, @Share("temporary") LocalRef<File> temporary) {
        original.call(writer);
        File written = temporary.get();
        if (written == null) return;
        temporary.set(null);
        SafeOptionsFile.commit(written, optionsFile, writer.checkError());
    }

    @Inject(method = "save", at = @At("RETURN"))
    private void oneconfig$discardUnfinished(CallbackInfo ci, @Share("temporary") LocalRef<File> temporary) {
        File unfinished = temporary.get();
        if (unfinished != null) SafeOptionsFile.discard(unfinished);
    }
}
//?}
