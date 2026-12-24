package com.astra.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LoadingOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * RRLS module: Minecraft queues a reload while the loading overlay is up ("overlay instanceof
 * LoadingOverlay"). A background reload has no overlay, so without this a second reload (for example
 * the server resource pack while joining) would start next to the running one and one of them would
 * never finish - the server then never gets the "pack loaded" answer and the join hangs.
 */
@Mixin(Minecraft.class)
public abstract class BackgroundReloadQueueMixin {
   @ModifyExpressionValue(
      method = {"runTick", "reloadResourcePacks(ZLnet/minecraft/client/Minecraft$GameLoadCookie;)Ljava/util/concurrent/CompletableFuture;"},
      at = @At(value = "CONSTANT", args = "classValue=net/minecraft/client/gui/screens/LoadingOverlay")
   )
   private boolean astra$backgroundReloadIsOverlay(boolean isOverlay) {
      return isOverlay || com.astra.BackgroundReload.running();
   }
}
