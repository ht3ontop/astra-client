package com.astra.mixin;

import com.astra.Effects;
import com.astra.MenuTheme;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Chat Design: the typing box as a rounded card with an accent edge. */
@Mixin(ChatScreen.class)
public class ChatInputDesignMixin {
   @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;fill(IIIII)V", ordinal = 0))
   private void astra$box(GuiGraphics ctx, int x0, int y0, int x1, int y1, int colour, Operation<Void> original) {
      if (!Effects.chatDesign || !Effects.chatRoundInput) {
         original.call(ctx, x0, y0, x1, y1, colour);
         return;
      }

      int bg = Effects.chatBgOpacity < 0 ? colour : (Math.round(Math.max(40, Effects.chatBgOpacity) * 2.55F) << 24 | Effects.chatBgColor & 0xFFFFFF);
      MenuTheme.roundR(ctx, x0, y0 - 1, x1 - x0, y1 - y0 + 2, 4, bg);
      MenuTheme.outlineR(ctx, x0, y0 - 1, x1 - x0, y1 - y0 + 2, 4, 0xA0000000 | MenuTheme.accent() & 0xFFFFFF);
   }
}
