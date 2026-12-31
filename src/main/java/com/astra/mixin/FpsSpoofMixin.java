package com.astra.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;

/**
 * FPS Spoof (admins only): every FPS counter that asks Minecraft (F3, Astra's FPS display, the pause
 * menu, other mods) shows the frame rate times the chosen factor. Only the number changes.
 */
@Mixin(Minecraft.class)
public abstract class FpsSpoofMixin {
   @ModifyReturnValue(method = "getFps", at = @At("RETURN"))
   private int astra$spoof(int fps) {
      double f = com.astra.Effects.fpsSpoof;
      return f > 1.001 && com.astra.Vip.admin() ? (int)Math.round(fps * f) : fps;
   }
}
