package com.astra.studio.mixin;

import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin({GameRenderer.class})
public class GameRendererMixin {
   @ModifyArg(
      method = {"render"},
      index = 2,
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/GlobalSettingsUniform;update(IIDJLnet/minecraft/client/DeltaTracker;ILnet/minecraft/client/Camera;Z)V"
      )}
   )
   private double astra$glintStrength(double strength) {
      return AccessControl.isAllowed() ? strength * ModConfig.get().glintStrength : strength;
   }
}
