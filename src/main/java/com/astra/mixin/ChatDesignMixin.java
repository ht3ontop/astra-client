package com.astra.mixin;

import com.astra.ChatDesign;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Chat Design: new messages push the chat up smoothly. */
@Mixin(ChatComponent.class)
public class ChatDesignMixin {
   @Unique
   private boolean astra$pushed;

   @Inject(method = "addMessageToDisplayQueue", at = @At("TAIL"))
   private void astra$added(GuiMessage message, CallbackInfo ci) {
      ChatDesign.messageAdded();
   }

   @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;IIIZZ)V", at = @At("HEAD"))
   private void astra$begin(GuiGraphics ctx, Font font, int ticks, int mx, int my, boolean focused, boolean insert, CallbackInfo ci) {
      float s = ChatDesign.slide();
      this.astra$pushed = s > 0.0F;
      if (this.astra$pushed) {
         double scale = net.minecraft.client.Minecraft.getInstance().options.chatScale().get();
         double spacing = net.minecraft.client.Minecraft.getInstance().options.chatLineSpacing().get();
         float line = (float)(9.0 * (spacing + 1.0) * scale);
         com.astra.compat.Gui.push(ctx);
         com.astra.compat.Gui.translate(ctx, 0.0F, s * line);
      }
   }

   @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;IIIZZ)V", at = @At("RETURN"))
   private void astra$end(GuiGraphics ctx, Font font, int ticks, int mx, int my, boolean focused, boolean insert, CallbackInfo ci) {
      if (this.astra$pushed) {
         com.astra.compat.Gui.pop(ctx);
         this.astra$pushed = false;
      }
   }
}
