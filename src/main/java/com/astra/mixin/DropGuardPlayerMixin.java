package com.astra.mixin;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Drop Guard: Q (and Ctrl+Q) with a locked item in your hand throws nothing. */
@Mixin(LocalPlayer.class)
public abstract class DropGuardPlayerMixin {
   @Inject(method = "drop", at = @At("HEAD"), cancellable = true)
   private void astra$dropGuard(boolean all, CallbackInfoReturnable<Boolean> cir) {
      LocalPlayer self = (LocalPlayer)(Object)this;
      if (com.astra.DropGuard.blocks(self, self.getMainHandItem())) {
         cir.setReturnValue(false);
      }
   }
}
