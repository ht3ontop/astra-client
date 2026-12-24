package com.astra.mixin;

import com.astra.Effects;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Clean View: no dark vignette, no pumpkin overlay. */
@Mixin(Gui.class)
public class ModuleGuiMixin {
   @Inject(method = "renderVignette", at = @At("HEAD"), cancellable = true)
   private void astra$noVignette(GuiGraphics ctx, Entity entity, CallbackInfo ci) {
      if (Effects.noVignette) {
         ci.cancel();
      }
   }

   @Inject(method = "renderTextureOverlay", at = @At("HEAD"), cancellable = true)
   private void astra$noPumpkin(GuiGraphics ctx, Identifier texture, float alpha, CallbackInfo ci) {
      if (Effects.noPumpkin && texture.getPath().contains("pumpkin")) {
         ci.cancel();
      }
   }
}
