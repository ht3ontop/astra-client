package com.astra.mixin;

import com.astra.fastquit.FastQuit;
import com.mojang.realmsclient.client.worldupload.RealmsUploadWorldPacker;
import java.io.File;
import java.nio.file.Path;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fast Quit (FastQuit port): uploading a world that is still saving to Realms waits for it first. */
@Mixin(RealmsUploadWorldPacker.class)
public abstract class FastQuitRealmsUploadWorldPackerMixin {
   @Shadow
   @Final
   private Path directoryToPack;

   @Inject(method = "tarGzipArchive", at = @At("HEAD"))
   private void astra$fastquitWaitOnRealmsUpload(CallbackInfoReturnable<File> cir) {
      if (FastQuit.engaged()) {
         FastQuit.getSavingWorld(this.directoryToPack).ifPresent(FastQuit::wait);
      }
   }
}
