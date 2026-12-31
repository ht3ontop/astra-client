package com.astra.mixin;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;

/** Performance › entity distances and hiding entities behind walls (before any render state is built). */
@Mixin(EntityRenderDispatcher.class)
public abstract class PerfEntityMixin {
   // The cheap checks (distances, item piles) run for every entity as before (the pile count depends on it); the
   // wall rays only for entities vanilla would draw (on screen), not for the ones behind the camera.
   @ModifyReturnValue(method = "shouldRender", at = @At("RETURN"))
   //#if MC >= 26.3
   //$$ private boolean astra$limits(boolean visible, Entity entity, Frustum frustum, double x, double y, double z, float partial) {
   //#else
   private boolean astra$limits(boolean visible, Entity entity, Frustum frustum, double x, double y, double z) {
   //#endif
      if (com.astra.PerfLimits.cullEntityEarly(entity, x, y, z)) {
         return false;
      }

      return visible && !com.astra.PerfLimits.cullEntityHidden(entity, x, y, z);
   }
}
