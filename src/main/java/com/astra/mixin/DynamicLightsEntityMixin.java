package com.astra.mixin;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Dynamic Lights: mobs and players near a light are lit too. */
@Mixin(EntityRenderer.class)
public class DynamicLightsEntityMixin {
   @Inject(method = "getBlockLightLevel", at = @At("RETURN"), cancellable = true)
   private void astra$dynamic(Entity entity, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
      if (com.astra.DynamicLights.active()) {
         cir.setReturnValue(Math.max(cir.getReturnValueI(), com.astra.DynamicLights.at(pos)));
      }
   }
}
