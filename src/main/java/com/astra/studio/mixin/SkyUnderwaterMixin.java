package com.astra.studio.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.astra.studio.view.ClearView;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({LevelRenderer.class})
public abstract class SkyUnderwaterMixin {
   @WrapOperation(
      method = {"addSkyPass"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/LevelRenderer;doesMobEffectBlockSky(Lnet/minecraft/client/Camera;)Z"
      )}
   )
   private boolean astra$skyUnderwater(LevelRenderer self, Camera camera, Operation<Boolean> original) {
      return ClearView.skyUnderwater() ? ClearView.effectBlocksSky() : (Boolean)original.call(new Object[]{self, camera});
   }
}
