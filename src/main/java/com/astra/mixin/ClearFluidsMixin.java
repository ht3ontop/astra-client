package com.astra.mixin;

import com.astra.Effects;
import com.astra.MiniMods;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.LavaFogEnvironment;
import net.minecraft.client.renderer.fog.environment.PowderedSnowFogEnvironment;
import net.minecraft.client.renderer.fog.environment.WaterFogEnvironment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Clear Water & Lava: no thick fog under water, in lava or in powder snow — you see as far as on land. */
@Mixin({WaterFogEnvironment.class, LavaFogEnvironment.class, PowderedSnowFogEnvironment.class})
public abstract class ClearFluidsMixin {
   @Inject(method = "setupFog", at = @At("TAIL"))
   private void astra$clear(FogData fog, Camera camera, ClientLevel level, float renderDistance, DeltaTracker tracker, CallbackInfo ci) {
      if (!MiniMods.clearFluids()) {
         return;
      }

      Object self = this;
      boolean on = self instanceof WaterFogEnvironment ? Effects.clearWater : self instanceof LavaFogEnvironment ? Effects.clearLava : Effects.clearSnow;
      if (on) {
         fog.environmentalStart = renderDistance;
         fog.environmentalEnd = renderDistance * 2.0F;
      }
   }
}
