package com.astra.mixin;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Inventory Tools: Q cannot throw the item of a locked hotbar slot. */
@Mixin(LocalPlayer.class)
public abstract class InvToolsPlayerMixin {
   @Inject(method = "drop", at = @At("HEAD"), cancellable = true)
   private void astra$lockedSlot(boolean all, CallbackInfoReturnable<Boolean> cir) {
      LocalPlayer self = (LocalPlayer)(Object)this;
      if (com.astra.InvTools.lockedIndex(self.getInventory().getSelectedSlot())) {
         cir.setReturnValue(false);
      }
   }
}
