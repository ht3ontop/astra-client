package com.astra.studio.mixin;

import com.astra.studio.Safe;
import com.astra.studio.view.SkyPacks;
import net.minecraft.world.level.MoonPhase;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SkyRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({SkyRenderer.class})
public abstract class SkyPackMixin {
   private static final float TURN = (float) (Math.PI * 2);

   @Inject(
      method = {"renderSunMoonAndStars"},
      at = {@At("HEAD")}
   )
   private void astra$skyPacks(
      PoseStack poseStack,
      float sunAngle,
      float moonAngle,
      float starAngle,
      MoonPhase moonPhase,
      float rainBrightness,
      float starBrightness,
      CallbackInfo ci
   ) {
      Safe.run("SkyPacks", () -> SkyPacks.render(null, sunAngle / (float) (Math.PI * 2), sunAngle, moonAngle, moonPhase.index(), rainBrightness));
   }
}
