package com.astra.mixin;

import com.astra.fastquit.FastQuit;
import com.mojang.datafixers.DataFixer;
import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.worldselection.OptimizeWorldScreen;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fast Quit (FastQuit port): optimizing a world that is still saving waits for it first. */
@Mixin(OptimizeWorldScreen.class)
public abstract class FastQuitOptimizeWorldScreenMixin {
   @Inject(method = "create", at = @At("HEAD"))
   private static void astra$fastquitWaitOnOptimize(Minecraft client, BooleanConsumer callback, DataFixer dataFixer,
         LevelStorageSource.LevelStorageAccess session, boolean eraseCache, CallbackInfoReturnable<OptimizeWorldScreen> cir) {
      if (FastQuit.engaged()) {
         FastQuit.getSavingWorld(session).ifPresent(FastQuit::wait);
      }
   }
}
