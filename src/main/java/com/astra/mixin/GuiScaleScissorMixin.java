package com.astra.mixin;

import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/** GUI scales between the whole steps: scissor boxes (scroll lists) follow the exact scale (Precise GUI Scale, MIT). */
@Mixin(GuiRenderer.class)
public abstract class GuiScaleScissorMixin {
   @ModifyArgs(method = "enableScissor", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderPass;enableScissor(IIII)V"), require = 0)
   private void astra$scissor(Args args) {
      args.set(0, com.astra.GuiScales.adjustedScissorSize((Integer)args.get(0)));
      args.set(1, com.astra.GuiScales.adjustedScissorY((Integer)args.get(1)));
      args.set(2, com.astra.GuiScales.adjustedScissorSize((Integer)args.get(2)));
      args.set(3, com.astra.GuiScales.adjustedScissorSize((Integer)args.get(3)));
   }
}
