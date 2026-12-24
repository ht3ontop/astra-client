package com.astra.mixin;

import com.astra.MiniMods;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Chat Tools: a longer chat history, and the chat search (only matching messages are shown). */
@Mixin(ChatComponent.class)
public abstract class ChatToolsMixin {
   @ModifyConstant(method = {"addMessageToQueue", "addMessageToDisplayQueue"}, constant = @Constant(intValue = 100))
   private int astra$longerHistory(int vanilla) {
      return MiniMods.historyLimit(vanilla);
   }

   @Inject(method = "addMessageToDisplayQueue", at = @At("HEAD"), cancellable = true)
   private void astra$search(GuiMessage message, CallbackInfo ci) {
      if (!MiniMods.shownBySearch(message)) {
         ci.cancel();
      }
   }

   /** Restored messages were logged already when they first came: not again (a slow disk froze the game). */
   @Inject(method = "logChatMessage", at = @At("HEAD"), cancellable = true)
   private void astra$noRelog(GuiMessage message, CallbackInfo ci) {
      if (com.astra.ChatToolsX.restoring) {
         ci.cancel();
      }
   }

   /** Chat Tools › restore chat: what was there before a disconnect clears it. */
   @Inject(method = "clearMessages", at = @At("HEAD"))
   private void astra$keepForRestore(boolean history, CallbackInfo ci) {
      com.astra.ChatToolsX.saveBeforeClear(((ChatComponentAccessor)(Object)this).astra$allMessages());
   }
}
