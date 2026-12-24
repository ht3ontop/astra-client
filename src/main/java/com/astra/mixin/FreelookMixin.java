package com.astra.mixin;

import com.astra.Freelook;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Freelook: the camera takes its angles from Freelook instead of from your player. */
@Mixin(Camera.class)
public class FreelookMixin {
   @WrapOperation(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewYRot(F)F"))
   private float astra$freeYaw(Entity entity, float tickDelta, Operation<Float> original) {
      return Freelook.active() && entity == Minecraft.getInstance().player ? Freelook.yaw() : original.call(entity, tickDelta);
   }

   @WrapOperation(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewXRot(F)F"))
   private float astra$freePitch(Entity entity, float tickDelta, Operation<Float> original) {
      return Freelook.active() && entity == Minecraft.getInstance().player ? Freelook.pitch() : original.call(entity, tickDelta);
   }
}
