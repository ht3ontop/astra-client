package com.astra.studio.mixin;

import com.astra.studio.swing.SwingAnimations;
import net.minecraft.world.entity.HumanoidArm;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ItemInHandRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ItemInHandRenderer.class})
public abstract class SwingArmMixin {
   @Inject(
      method = {"swingArm(FLcom/mojang/blaze3d/vertex/PoseStack;ILnet/minecraft/world/entity/HumanoidArm;)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void astra$swing(float swingProgress, PoseStack matrices, int side, HumanoidArm arm, CallbackInfo ci) {
      if (SwingAnimations.apply(matrices, arm, swingProgress)) {
         ci.cancel();
      }
   }
}
