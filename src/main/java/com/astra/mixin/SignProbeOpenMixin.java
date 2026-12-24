package com.astra.mixin;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A server's mod check sign is answered in the background instead of popping up (see SignProbeGuard). */
@Mixin(LocalPlayer.class)
public class SignProbeOpenMixin {
   @Inject(method = "openTextEdit", at = @At("HEAD"), cancellable = true)
   private void astra$checkSign(SignBlockEntity sign, boolean front, CallbackInfo ci) {
      if (com.astra.SignProbeGuard.answerInBackground(sign, front)) {
         ci.cancel();
      }
   }
}
