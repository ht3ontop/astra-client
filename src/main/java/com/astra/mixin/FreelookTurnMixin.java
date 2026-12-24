package com.astra.mixin;

import com.astra.Freelook;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Freelook: while it is active, the mouse turns the free camera instead of your player. */
@Mixin(Entity.class)
public class FreelookTurnMixin {
   @Inject(method = "turn", at = @At("HEAD"), cancellable = true)
   private void astra$freeTurn(double dx, double dy, CallbackInfo ci) {
      if ((Object)this == Minecraft.getInstance().player && Freelook.turn(dx, dy)) {
         ci.cancel();
      }
   }
}
