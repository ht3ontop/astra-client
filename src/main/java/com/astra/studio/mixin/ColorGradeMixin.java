package com.astra.studio.mixin;

import com.astra.studio.view.ColorGrade;
import net.minecraft.client.renderer.GameRenderer;
import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({GameRenderer.class})
public abstract class ColorGradeMixin {
   @Shadow
   @Final
   private CrossFrameResourcePool resourcePool;

   @Inject(
      method = {"render"},
      at = {@At(
         value = "INVOKE",
         shift = Shift.AFTER,
         target = "Lnet/minecraft/client/renderer/GameRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;)V"
      )}
   )
   private void astra$colorGrade(CallbackInfo ci) {
      ColorGrade.apply(this.resourcePool);
   }
}
