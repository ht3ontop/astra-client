package com.astra.mixin;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Performance › entity distances and hiding entities behind walls (before any render state is built). */
@Mixin(EntityRenderDispatcher.class)
public abstract class PerfEntityMixin {
   @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
   //#if MC >= 26.3
   //$$ private <E extends Entity> void astra$limits(E entity, Frustum frustum, double x, double y, double z, float partial, CallbackInfoReturnable<Boolean> cir) {
   //#else
   private <E extends Entity> void astra$limits(E entity, Frustum frustum, double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
   //#endif
      if (com.astra.PerfLimits.cullEntity(entity, x, y, z)) {
         cir.setReturnValue(false);
      }
   }
}
