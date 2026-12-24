package com.astra.mixin;

import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Smooth Hotbar: the selection frame glides to the new slot instead of jumping. */
@Mixin(Gui.class)
public abstract class SmoothHotbarMixin {
   @Unique
   private static float astra$x = Float.NaN;
   @Unique
   private static long astra$last;

   @ModifyArg(
      method = "renderItemHotbar",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V", ordinal = 1),
      index = 2,
      require = 0
   )
   private int astra$glide(int target) {
      long now = System.nanoTime();
      float dt = astra$last == 0L ? 0.0F : Math.min(0.1F, (now - astra$last) / 1.0E9F);
      astra$last = now;
      if (!com.astra.Effects.smoothHotbar || Float.isNaN(astra$x) || Math.abs(astra$x - target) > 400.0F) {
         astra$x = target;
         return target;
      }

      // eased glide: about 90 % of the way in a tenth of a second, speed from the setting
      float k = 1.0F - (float)Math.exp(-dt * (8.0F + com.astra.Effects.smoothHotbarSpeed * 0.32F));
      astra$x += (target - astra$x) * k;
      if (Math.abs(target - astra$x) < 0.25F) {
         astra$x = target;
      }

      return Math.round(astra$x);
   }
}
