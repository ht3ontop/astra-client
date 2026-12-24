package com.astra.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.world.level.MoonPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Moon: the sky draws your chosen (or the real) moon phase. Only the picture changes. */
@Mixin(SkyRenderer.class)
public class MoonPhaseMixin {
   @ModifyVariable(method = "renderSunMoonAndStars", at = @At("HEAD"), argsOnly = true)
   private MoonPhase astra$moon(MoonPhase phase) {
      int m = com.astra.TimeMoon.moon();
      return m >= 0 ? MoonPhase.values()[m % MoonPhase.values().length] : phase;
   }
}
