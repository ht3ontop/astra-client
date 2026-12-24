package com.astra.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Clear Background: the dark strip behind chat lines is not drawn. */
@Mixin(ChatComponent.class)
public abstract class ClearBgChatMixin {
   @WrapOperation(method = "render(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IIZ)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;fill(IIIII)V"))
   private void astra$noStrip(ChatComponent.ChatGraphicsAccess access, int x0, int y0, int x1, int y1, int colour, Operation<Void> original) {
      if (com.astra.Effects.clearBg && com.astra.Effects.clearBgChat) {
         return;
      }

      original.call(access, x0, y0, x1, y1, colour);
   }
}
