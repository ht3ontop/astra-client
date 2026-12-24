package com.astra.mixin;

import com.astra.Badges;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ChatComponent.class)
public class ChatHudMixin {
   @org.spongepowered.asm.mixin.Shadow
   @org.spongepowered.asm.mixin.Final
   private java.util.List<net.minecraft.client.GuiMessage> allMessages;

   @org.spongepowered.asm.mixin.Shadow
   private void refreshTrimmedMessages() {
      throw new AssertionError();
   }

   // Every chat line, player or server-formatted, ends up in addMessage(Component, signature, tag).
   @ModifyVariable(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
   private Component astra$starInChat(Component message) {
      try {
         Component line = com.astra.ChatExtras.onLine(Badges.inChat(com.astra.Modules.antiAltName(message)));
         // Chat Heads + Chat Tools (time, the same message again = one line with "x2").
         boolean[] repeat = {false};
         line = com.astra.MiniMods.decorate(line, repeat);
         if (repeat[0] && !this.allMessages.isEmpty()) {
            this.allMessages.remove(0);
            this.refreshTrimmedMessages();
         }

         return line;
      } catch (RuntimeException e) {
         return message;
      }
   }

   /** Hidden chat (key on the Chat settings): nothing over the game, but an open chat screen shows it. */
   //#if MC >= 26.1
   //$$ @org.spongepowered.asm.mixin.injection.Inject(method = "extractRenderState(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V", at = @At("HEAD"), cancellable = true)
   //$$ private void astra$hideChat(net.minecraft.client.gui.components.ChatComponent.ChatGraphicsAccess access, int tick, int mouseY, net.minecraft.client.gui.components.ChatComponent.DisplayMode mode, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
   //#else
   @org.spongepowered.asm.mixin.injection.Inject(method = "render(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IIZ)V", at = @At("HEAD"), cancellable = true)
   private void astra$hideChat(net.minecraft.client.gui.components.ChatComponent.ChatGraphicsAccess access, int tick, int mouseY, boolean open, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
   //#endif
      if (com.astra.Effects.chatHidden && !(net.minecraft.client.Minecraft.getInstance().screen instanceof net.minecraft.client.gui.screens.ChatScreen)) {
         ci.cancel();
      }
   }
}
