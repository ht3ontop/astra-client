package com.astra.studio.mixin;

import com.astra.studio.view.RealSky;
import com.astra.studio.view.SkyPacks;
import net.minecraft.client.Options;
import net.minecraft.client.CloudStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Options.class})
public abstract class CloudsOffMixin {
   @Inject(
      method = {"getCloudsType()Lnet/minecraft/client/CloudStatus;"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void astra$cloudsOff(CallbackInfoReturnable<CloudStatus> cir) {
      if (RealSky.hideVanillaClouds() || SkyPacks.hidesClouds()) {
         cir.setReturnValue(CloudStatus.OFF);
      }
   }
}
