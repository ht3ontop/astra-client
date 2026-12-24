package com.astra.mixin;

import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Motion Blur: right after the world is drawn, before the HUD. */
@Mixin(GameRenderer.class)
public class MotionBlurMixin {
   @Shadow
   @Final
   private CrossFrameResourcePool resourcePool;

   //#if MC >= 26.3
   //$$ // 26.3: the world is drawn from a render state; post effects run at the end of it.
   //$$ @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;applyPostEffects()V", shift = At.Shift.AFTER))
   //$$ private void astra$motionBlur(CallbackInfo ci) {
   //$$    com.astra.MotionBlur.apply(this.resourcePool);
   //$$ }
   //#else
   @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;)V", shift = At.Shift.AFTER))
   private void astra$motionBlur(DeltaTracker tracker, boolean tick, CallbackInfo ci) {
      com.astra.MotionBlur.apply(this.resourcePool);
      com.astra.ColorSaturation.apply(this.resourcePool);
   }
   //#endif
}
