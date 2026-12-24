package com.astra.mixin;

import com.astra.shield.ShieldStatus;
import com.astra.shield.ShieldStatusRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.object.equipment.ShieldModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.special.ShieldSpecialRenderer;
import net.minecraft.client.resources.model.MaterialSet;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Shield Status: draws the shield tinted with its state colour instead of the vanilla shield.
 * Port of ShieldSpecialRendererMixin from ShieldStatus by Walksy (MIT). While Shield Status is active it takes
 * over the whole shield drawing (so Astra's own disabled-shield texture from ShieldModelRendererMixin is not
 * used then; the disabled colour shows that state instead). Inactive: vanilla / Astra as before.
 */
@Mixin(ShieldSpecialRenderer.class)
public class ShieldStatusSpecialRendererMixin {
   @Shadow
   @Final
   private MaterialSet materials;
   @Shadow
   @Final
   private ShieldModel model;

   @Inject(
      method = "submit(Lnet/minecraft/core/component/DataComponentMap;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;IIZI)V",
      at = @At("HEAD"),
      cancellable = true
   )
   private void astra$shieldStatus(DataComponentMap components, ItemDisplayContext context, PoseStack poseStack, SubmitNodeCollector collector,
                                   int light, int overlay, boolean hasFoil, int outlineColor, CallbackInfo ci) {
      if (!ShieldStatus.active()) {
         return;
      }
      poseStack.pushPose();
      poseStack.scale(1.0F, -1.0F, -1.0F);
      ShieldStatusRenderer.submit(this.model, this.materials, context, components, poseStack, collector, light, overlay, hasFoil);
      poseStack.popPose();
      ci.cancel();
   }
}
