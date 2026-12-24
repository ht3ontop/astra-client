package com.astra.mixin;

import com.astra.fastquit.FastQuit;
import net.minecraft.client.gui.screens.worldselection.EditWorldScreen;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fast Quit (FastQuit port): "Make Backup" / "Optimize World" wait for a world that is still saving (cancellable). */
@Mixin(EditWorldScreen.class)
public abstract class FastQuitEditWorldScreenMixin {
   @Shadow
   @Final
   private LevelStorageSource.LevelStorageAccess levelAccess;

   // Lambdas of the backup and optimize buttons: no Mojang name, the intermediary name is used in both namespaces.
   @Inject(method = {"method_54595", "method_54596"}, at = @At("HEAD"), remap = false, cancellable = true)
   private void astra$fastquitWaitOnBackupOrOptimize(CallbackInfo ci) {
      if (FastQuit.engaged()) {
         FastQuit.getSavingWorld(this.levelAccess).ifPresent(server -> FastQuit.wait(server, ci));
      }
   }
}
