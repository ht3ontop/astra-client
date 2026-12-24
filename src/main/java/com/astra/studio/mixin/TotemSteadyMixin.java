package com.astra.studio.mixin;

import com.astra.studio.view.TotemSteady;
import net.minecraft.client.renderer.ItemInHandRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ItemInHandRenderer.class})
public abstract class TotemSteadyMixin {
   private static final String HANDS = "renderHandsWithItems(FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/player/LocalPlayer;I)V";
   private static final String TURN = "Lcom/mojang/math/Axis;rotationDegrees(F)Lorg/joml/Quaternionf;";

   @ModifyArg(
      method = {"renderHandsWithItems(FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/player/LocalPlayer;I)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lcom/mojang/math/Axis;rotationDegrees(F)Lorg/joml/Quaternionf;",
         ordinal = 0
      )}
   )
   private float astra$swayX(float angle) {
      return TotemSteady.swayX(angle);
   }

   @ModifyArg(
      method = {"renderHandsWithItems(FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/player/LocalPlayer;I)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lcom/mojang/math/Axis;rotationDegrees(F)Lorg/joml/Quaternionf;",
         ordinal = 1
      )}
   )
   private float astra$swayY(float angle) {
      return TotemSteady.swayY(angle);
   }

   @Inject(
      method = {"renderHandsWithItems(FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/player/LocalPlayer;I)V"},
      at = {@At("RETURN")}
   )
   private void astra$done(CallbackInfo ci) {
      TotemSteady.done();
   }
}
