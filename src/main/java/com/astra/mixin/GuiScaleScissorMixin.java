package com.astra.mixin;

import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/**
 * GUI scales between the whole steps: scissor boxes (scroll lists) follow the exact scale (Precise GUI Scale, MIT).
 * The box is then kept inside the window: the game clamps only the right and bottom edge, so a box starting above or
 * left of the screen (or one grown by the fractional scale) went past the window, and since 26.x
 * RenderPass.enableScissor throws "Scissor ... is out of bounds" for that (and for an empty box).
 */
@Mixin(GuiRenderer.class)
public abstract class GuiScaleScissorMixin {
   @ModifyArgs(method = "enableScissor", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderPass;enableScissor(IIII)V"), require = 0)
   private void astra$scissor(Args args) {
      int x = com.astra.GuiScales.adjustedScissorSize((Integer)args.get(0));
      int y = com.astra.GuiScales.adjustedScissorY((Integer)args.get(1));
      int w = com.astra.GuiScales.adjustedScissorSize((Integer)args.get(2));
      int h = com.astra.GuiScales.adjustedScissorSize((Integer)args.get(3));
      com.mojang.blaze3d.platform.Window win = net.minecraft.client.Minecraft.getInstance().getWindow();
      int ww = Math.max(1, win.getWidth());
      int wh = Math.max(1, win.getHeight());
      // y counts from the bottom of the window here; the same clamp works for both axes (at least 1 pixel)
      int x1 = Math.min(Math.max(x, 0), ww - 1);
      int x2 = Math.min(Math.max(x + w, x1 + 1), ww);
      int y1 = Math.min(Math.max(y, 0), wh - 1);
      int y2 = Math.min(Math.max(y + h, y1 + 1), wh);
      args.set(0, x1);
      args.set(1, y1);
      args.set(2, x2 - x1);
      args.set(3, y2 - y1);
   }
}
