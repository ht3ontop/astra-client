package com.astra.mixin;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;

/** Dynamic Lights: mobs and players near a light are lit too. */
@Mixin(EntityRenderer.class)
public class DynamicLightsEntityMixin {
   @ModifyReturnValue(method = "getBlockLightLevel", at = @At("RETURN"))
   private int astra$dynamic(int level, Entity entity, BlockPos pos) {
      return com.astra.DynamicLights.active() ? Math.max(level, com.astra.DynamicLights.at(pos)) : level;
   }
}
