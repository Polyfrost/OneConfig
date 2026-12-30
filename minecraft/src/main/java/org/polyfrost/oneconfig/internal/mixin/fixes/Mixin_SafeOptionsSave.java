package org.polyfrost.oneconfig.internal.mixin.fixes;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.client.Options;
import org.polyfrost.oneconfig.internal.utils.SafeOptionsFile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.File;
//~ if = 1.8.9 'FileOutputStream' -> 'FileWriter'
import java.io.FileOutputStream;
import java.io.PrintWriter;

//? if > 1.8.9
import org.spongepowered.asm.mixin.Final;

@Mixin(Options.class)
public class Mixin_SafeOptionsSave {
    //? if > 1.8.9
    @Final
    @Shadow
    private File optionsFile;

    //~ if = 1.8.9 'FileOutputStream' -> 'FileWriter' {
    @WrapOperation(method = "save", at = @At(value = "NEW", target = "(Ljava/io/File;)Ljava/io/FileOutputStream;"))
    private FileOutputStream oneconfig$writeTemporaryFile(File file, Operation<FileOutputStream> original, @Share("temporary") LocalRef<File> temporary) {
        File replacement = SafeOptionsFile.temporary(file);
        temporary.set(replacement);
        return original.call(replacement == null ? file : replacement);
    }
    //~}

    // the first close is the one reached without an exception
    @WrapOperation(method = "save", at = @At(value = "INVOKE", target = "Ljava/io/PrintWriter;close()V", ordinal = 0))
    private void oneconfig$replaceOptions(PrintWriter writer, Operation<Void> original, @Share("temporary") LocalRef<File> temporary, @Share(value = "saved", namespace = "oneconfig") LocalBooleanRef saved) {
        original.call(writer);
        boolean failed = writer.checkError();
        File written = temporary.get();
        temporary.set(null);
        saved.set(written == null ? !failed : SafeOptionsFile.commit(written, optionsFile, failed));
    }

    @Inject(method = "save", at = @At("RETURN"))
    private void oneconfig$discardUnfinished(CallbackInfo ci, @Share("temporary") LocalRef<File> temporary) {
        File unfinished = temporary.get();
        if (unfinished != null) SafeOptionsFile.discard(unfinished);
    }
}
