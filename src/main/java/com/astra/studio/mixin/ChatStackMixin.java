package com.astra.studio.mixin;

import com.astra.studio.view.ChatStack;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin({ChatComponent.class})
public abstract class ChatStackMixin {
   @ModifyVariable(
      method = {"addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V"},
      at = {@At("HEAD")},
      argsOnly = true,
      ordinal = 0
   )
   private Component astra$stack(Component message) {
      try {
         return ChatStack.stack(message, this);
      } catch (RuntimeException var3) {
         return message;
      }
   }
}
