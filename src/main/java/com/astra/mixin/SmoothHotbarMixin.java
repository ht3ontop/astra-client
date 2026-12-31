package com.astra.mixin;

import com.astra.HotbarGlide;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Smooth Hotbar: the selection frame glides to the new slot instead of jumping. The position is kept in slots
 * (HotbarGlide) and drawn at sub-pixel steps snapped to real screen pixels, so it never wobbles or blurs; 9 -> 1
 * wraps around the bar's edge.
 */
@Mixin(Gui.class)
public abstract class SmoothHotbarMixin {
   /** Where the hotbar background was drawn this frame (the selection is placed relative to it). */
   @Unique
   private static int astra$barX = Integer.MIN_VALUE;

   @WrapOperation(
      method = "renderItemHotbar",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"),
      require = 0
   )
   private void astra$glide(GuiGraphics ctx, RenderPipeline pipeline, Identifier sprite, int x, int y, int w, int h, Operation<Void> original) {
      String path = sprite.getPath();
      if (path.endsWith("hud/hotbar")) {
         astra$barX = x;
      }

      if (!path.endsWith("hud/hotbar_selection") || !HotbarGlide.on() || astra$barX == Integer.MIN_VALUE) {
         original.call(ctx, pipeline, sprite, x, y, w, h);
         return;
      }

      // the selection sits one pixel left of the bar: bar - 1 + slot * 20
      int bar = astra$barX - 1;
      int off = x - bar;
      if (off < 0 || off > 160 || off % 20 != 0) {
         original.call(ctx, pipeline, sprite, x, y, w, h);
         return;
      }

      float pos = HotbarGlide.GAME.step(off / 20);
      if (pos == off / 20) {
         original.call(ctx, pipeline, sprite, x, y, w, h);
         return;
      }

      boolean around = pos < 0.0F || pos > 8.0F;
      if (around) {
         // kept on the screen: the selection frame reaches past the bottom edge, and 26.x throws for a scissor outside the window
         ctx.enableScissor(Math.max(0, bar), Math.max(0, y - 2), Math.min(ctx.guiWidth(), bar + 184), Math.min(ctx.guiHeight(), y + h + 2));
      }

      astra$at(ctx, pipeline, sprite, bar, pos, y, w, h, original);
      if (around) {
         astra$at(ctx, pipeline, sprite, bar, pos < 0.0F ? pos + 9.0F : pos - 9.0F, y, w, h, original);
         ctx.disableScissor();
      }
   }

   @Unique
   private static void astra$at(GuiGraphics ctx, RenderPipeline pipeline, Identifier sprite, int bar, float pos, int y, int w, int h, Operation<Void> original) {
      // snapped to real pixels (GUI scale x any HUD scale), so the frame stays sharp while it moves
      float px = Math.max(1.0F, (float)Minecraft.getInstance().getWindow().getGuiScale() * Math.abs(ctx.pose().m00()));
      float fx = Math.round((bar + pos * 20.0F) * px) / px;
      int base = (int)Math.floor(fx);
      ctx.pose().pushMatrix();
      ctx.pose().translate(fx - base, 0.0F);
      original.call(ctx, pipeline, sprite, base, y, w, h);
      ctx.pose().popMatrix();
   }
}
