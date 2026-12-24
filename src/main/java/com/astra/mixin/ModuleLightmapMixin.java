package com.astra.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.astra.Effects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Fullbright: the brightness (gamma) the light map is built with, turned all the way up. */
//#if MC >= 26.1
//$$ @Mixin(net.minecraft.client.renderer.LightmapRenderStateExtractor.class)
//#else
@Mixin(net.minecraft.client.renderer.LightTexture.class)
//#endif
public class ModuleLightmapMixin {
   //#if MC >= 26.1
   //$$ @ModifyExpressionValue(method = "extract", at = @At(value = "INVOKE", target = "Ljava/lang/Double;floatValue()F", ordinal = 0))
   //#else
   @ModifyExpressionValue(method = "updateLightTexture", at = @At(value = "INVOKE", target = "Ljava/lang/Double;floatValue()F", ordinal = 1))
   //#endif
   private float astra$fullbright(float gamma) {
      return Effects.fullbright ? 16.0F : gamma;
   }

   //#if MC < 26.1
   // The Darkness effect (Warden, sculk) darkens the light map to pure black before the brightness is applied;
   // pure black cannot be brightened, so Fullbright used to "stop working" near a Warden or with Darkness.
   @com.llamalad7.mixinextras.injector.ModifyReturnValue(method = "calculateDarknessScale", at = @At("RETURN"))
   private float astra$noDarkness(float scale) {
      return Effects.fullbright ? 0.0F : scale;
   }
   //#endif
}
