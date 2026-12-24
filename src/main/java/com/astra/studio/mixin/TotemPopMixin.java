package com.astra.studio.mixin;

import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin({ScreenEffectRenderer.class})
public abstract class TotemPopMixin {
   @ModifyConstant(
      method = {"renderItemActivationAnimation"},
      constant = {@Constant(
         floatValue = 0.8F
      )}
   )
   private float astra$totemPopSize(float scale) {
      return !AccessControl.isAllowed() ? scale : scale * Math.max(1.0E-4F, ModConfig.get().totemPopSize);
   }
}
