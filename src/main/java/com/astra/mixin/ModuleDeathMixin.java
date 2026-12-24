package com.astra.mixin;

import com.astra.Effects;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Death Animation: players and mobs stay upright when they die (no falling over). */
@Mixin(LivingEntityRenderer.class)
public class ModuleDeathMixin {
   @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
   private void astra$noDeathFlop(LivingEntity entity, LivingEntityRenderState state, float tickDelta, CallbackInfo ci) {
      if (Effects.noDeathAnim) {
         state.deathTime = 0.0F;
      }
   }
}
