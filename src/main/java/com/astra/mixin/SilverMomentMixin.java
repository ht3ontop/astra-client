package com.astra.mixin;

import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Silver Moment: drawn over the world right before the hand (the world's depth is still there). */
@Mixin(GameRenderer.class)
public class SilverMomentMixin {
   @Shadow
   @Final
   private CrossFrameResourcePool resourcePool;

   @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/CommandEncoder;clearDepthTexture(Lcom/mojang/blaze3d/textures/GpuTexture;D)V"), require = 0)
   private void astra$silverBeforeHand(CallbackInfo ci) {
      com.astra.SilverMoment.beforeHand(this.resourcePool);
   }

   //#if MC >= 26.3
   //$$ @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;applyPostEffects()V", shift = At.Shift.AFTER), require = 0)
   //#else
   @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;)V", shift = At.Shift.AFTER), require = 0)
   //#endif
   private void astra$silverFallback(CallbackInfo ci) {
      com.astra.SilverMoment.afterLevel(this.resourcePool);
   }
}
