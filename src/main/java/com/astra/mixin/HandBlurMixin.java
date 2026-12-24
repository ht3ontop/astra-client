package com.astra.mixin;

import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Motion Blur › Blur hand off: the blur runs before the hand is drawn, so the hand stays sharp. */
@Mixin(GameRenderer.class)
public class HandBlurMixin {
   @Shadow
   @Final
   private CrossFrameResourcePool resourcePool;

   @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;renderItemInHand(FZLorg/joml/Matrix4f;)V"))
   private void astra$blurBeforeHand(CallbackInfo ci) {
      com.astra.MotionBlur.applyBeforeHand(this.resourcePool);
   }
}
