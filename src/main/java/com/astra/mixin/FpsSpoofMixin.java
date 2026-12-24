package com.astra.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * FPS Spoof (admins only): every FPS counter that asks Minecraft (F3, Astra's FPS display, the pause
 * menu, other mods) shows the frame rate times the chosen factor. Only the number changes.
 */
@Mixin(Minecraft.class)
public abstract class FpsSpoofMixin {
   @Inject(method = "getFps", at = @At("RETURN"), cancellable = true)
   private void astra$spoof(CallbackInfoReturnable<Integer> cir) {
      double f = com.astra.Effects.fpsSpoof;
      if (f > 1.001 && com.astra.Vip.admin()) {
         cir.setReturnValue((int)Math.round(cir.getReturnValue() * f));
      }
   }
}
