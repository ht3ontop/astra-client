package com.astra.mixin;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Item Shadows: items on the ground get a bigger, darker shadow, so they're easy to see. */
@Mixin(EntityRenderer.class)
public abstract class ItemShadowMixin {
   @Inject(method = "getShadowRadius", at = @At("RETURN"), cancellable = true, require = 0)
   private void astra$radius(CallbackInfoReturnable<Float> cir) {
      if (com.astra.Effects.itemShadows && (Object)this instanceof ItemEntityRenderer) {
         cir.setReturnValue(0.15F + 0.25F * com.astra.Effects.itemShadowSize / 100.0F);
      }
   }

   @Inject(method = "getShadowStrength", at = @At("RETURN"), cancellable = true, require = 0)
   private void astra$strength(CallbackInfoReturnable<Float> cir) {
      if (com.astra.Effects.itemShadows && (Object)this instanceof ItemEntityRenderer) {
         cir.setReturnValue(1.0F);
      }
   }
}
