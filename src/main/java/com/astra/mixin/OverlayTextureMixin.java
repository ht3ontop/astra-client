package com.astra.mixin;

import com.astra.DamageTint;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(OverlayTexture.class)
public class OverlayTextureMixin {
   @Shadow
   @Final
   private DynamicTexture texture;

   @Inject(method = "<init>", at = @At("TAIL"))
   private void astra$remember(CallbackInfo ci) {
      DamageTint.texture = this.texture;
      DamageTint.refresh();
   }
}
