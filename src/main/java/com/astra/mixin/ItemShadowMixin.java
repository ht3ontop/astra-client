package com.astra.mixin;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;

/** Item Shadows: items on the ground get a bigger, darker shadow, so they're easy to see. */
@Mixin(EntityRenderer.class)
public abstract class ItemShadowMixin {
   @ModifyReturnValue(method = "getShadowRadius", at = @At("RETURN"), require = 0)
   private float astra$radius(float radius) {
      return com.astra.Effects.itemShadows && (Object)this instanceof ItemEntityRenderer ? 0.15F + 0.25F * com.astra.Effects.itemShadowSize / 100.0F : radius;
   }

   @ModifyReturnValue(method = "getShadowStrength", at = @At("RETURN"), require = 0)
   private float astra$strength(float strength) {
      return com.astra.Effects.itemShadows && (Object)this instanceof ItemEntityRenderer ? 1.0F : strength;
   }
}
