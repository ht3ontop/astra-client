package com.astra.studio.mixin;

import com.astra.studio.view.HitboxColor;
import net.minecraft.client.renderer.debug.EntityHitboxDebugRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({EntityHitboxDebugRenderer.class})
public abstract class HitboxFilterMixin {
   @Inject(
      method = {"showHitboxes"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void astra$filter(Entity entity, float partialTick, boolean server, CallbackInfo ci) {
      if (HitboxColor.hidden(entity)) {
         ci.cancel();
      }
   }
}
