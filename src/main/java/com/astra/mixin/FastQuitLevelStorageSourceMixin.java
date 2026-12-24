package com.astra.mixin;

import com.astra.fastquit.FastQuit;
import com.astra.fastquit.FastQuitSettings;
import java.nio.file.Path;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.LevelSummary;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fast Quit (FastQuit port): opening a session of a world that is still saving waits for it, and
 * worlds that are still saving (locked) still show up properly in the world list.
 */
@Mixin(LevelStorageSource.class)
public abstract class FastQuitLevelStorageSourceMixin {
   @Shadow
   @Final
   private Path baseDir;

   @Inject(method = "validateAndCreateAccess", at = @At("HEAD"))
   private void astra$fastquitWaitOnSessionCreation(String levelName, CallbackInfoReturnable<LevelStorageSource.LevelStorageAccess> cir) {
      if (!FastQuit.engaged()) {
         return;
      }
      if (!FastQuitSettings.allowMultipleServers()) {
         FastQuit.wait(FastQuit.savingWorlds.keySet());
      }
      FastQuit.getSavingWorld(this.baseDir.resolve(levelName)).ifPresent(FastQuit::wait);
      if (!FastQuit.savingWorlds.isEmpty()) {
         FastQuit.warn("FastQuit is allowing a world to load while another is currently being saved, which may cause problems with mod compatibility. "
            + "Try disabling \"Allow multiple running worlds\" in Fast Quit settings if you are experiencing issues.");
      }
   }

   // Lambda in loadLevelSummaries (no Mojang name), at the "failed to read, locked" warning.
   @Inject(method = "method_43418", remap = false, cancellable = true,
      at = @At(value = "INVOKE", target = "Lorg/slf4j/Logger;warn(Ljava/lang/String;Ljava/lang/Object;Ljava/lang/Object;)V", remap = false))
   private void astra$fastquitListSavingWorlds(LevelStorageSource.LevelDirectory levelSave, CallbackInfoReturnable<LevelSummary> cir) {
      if (!FastQuit.engaged()) {
         return;
      }
      FastQuit.getSession(levelSave.path()).ifPresent(session -> {
         try (LevelStorageSource.LevelStorageAccess s = session) {
            cir.setReturnValue(s.getSummary(s.getDataTag()));
         } catch (Exception e) {
            FastQuit.error("Failed to load level summary from saving server!", e);
         }
      });
   }
}
