package com.astra.mixin;

import com.astra.Effects;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.feature.NameTagFeatureRenderer;
import net.minecraft.network.chat.Component;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Nametag look: every nametag (players, mobs, armor stands) with your own size, height, background
 * colour and opacity, and an optional text shadow. Applied where the game finally draws the tags.
 */
@Mixin(NameTagFeatureRenderer.class)
public class NametagLookMixin {
   @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;drawInBatch(Lnet/minecraft/network/chat/Component;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)V"))
   private void astra$look(Font font, Component text, float x, float y, int colour, boolean shadow, Matrix4f pose, MultiBufferSource buffers, Font.DisplayMode mode, int background, int light, Operation<Void> original) {
      if (!Effects.nametagStyle) {
         original.call(font, text, x, y, colour, shadow, pose, buffers, mode, background, light);
         return;
      }

      Matrix4f m = new Matrix4f(pose);
      // text space: 1 unit = 1/40 block, y points down
      m.translate(0.0F, -Effects.nametagHeight * 40.0F / 100.0F, 0.0F);
      float s = Math.max(25, Math.min(300, Effects.nametagScale)) / 100.0F;
      m.scale(s, s, s);
      int bg = background;
      if (background != 0) {
         int a = Math.max(0, Math.min(100, Effects.nametagBgOpacity)) * 255 / 100;
         bg = Effects.nametagBg ? a << 24 | Effects.nametagBgColor & 0xFFFFFF : 0;
      }

      original.call(font, text, x, y, colour, shadow || Effects.nametagShadow && mode != Font.DisplayMode.SEE_THROUGH, m, buffers, mode, bg, light);
   }
}
