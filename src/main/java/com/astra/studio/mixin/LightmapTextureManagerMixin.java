package com.astra.studio.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.astra.studio.view.WorldTweaks;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin({LightTexture.class})
public abstract class LightmapTextureManagerMixin {
   @ModifyExpressionValue(
      method = {"updateLightTexture"},
      slice = {@Slice(
         from = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/Options;gamma()Lnet/minecraft/client/OptionInstance;"
         )
      )},
      at = {@At(
         value = "INVOKE",
         ordinal = 0,
         target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;"
      )}
   )
   private Object astra$fullbright(Object gamma) {
      return gamma instanceof Double d ? WorldTweaks.gamma(d) : gamma;
   }
}
