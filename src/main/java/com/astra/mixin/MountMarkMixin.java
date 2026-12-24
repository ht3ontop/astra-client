package com.astra.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Mount Opacity: remembers which render state belongs to the animal you are riding. */
@Mixin(LivingEntityRenderer.class)
public class MountMarkMixin {
   @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
   private void astra$markMount(LivingEntity entity, LivingEntityRenderState state, float tickDelta, CallbackInfo ci) {
      var p = Minecraft.getInstance().player;
      com.astra.MountOpacity.mark(state, p != null && p.getVehicle() == entity);
   }
}
