package com.astra.studio.mixin;

import com.astra.studio.view.OwnSky;
import com.astra.studio.view.RealSky;
import com.astra.studio.view.SkyPacks;
import net.minecraft.client.renderer.SkyRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({SkyRenderer.class})
public abstract class SkyBodiesMixin {
   @Inject(
      method = {"renderSun"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void astra$sun(CallbackInfo ci) {
      if (OwnSky.sun() || RealSky.replaceSun() || SkyPacks.hidesSun()) {
         ci.cancel();
      }
   }

   @Inject(
      method = {"renderMoon"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void astra$moon(CallbackInfo ci) {
      if (OwnSky.moon() || RealSky.replaceMoon() || SkyPacks.hidesMoon()) {
         ci.cancel();
      }
   }

   @Inject(
      method = {"renderStars"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void astra$stars(CallbackInfo ci) {
      if (RealSky.replaceStars() || SkyPacks.hidesStars()) {
         ci.cancel();
      }
   }

   @Inject(
      method = {"renderSunriseAndSunset"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void astra$sunset(CallbackInfo ci) {
      if (RealSky.replaceColors()) {
         ci.cancel();
      }
   }
}
