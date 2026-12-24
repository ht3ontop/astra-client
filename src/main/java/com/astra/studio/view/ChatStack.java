package com.astra.studio.view;

import java.util.List;
import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import com.astra.studio.mixin.ChatComponentAccessor;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.client.GuiMessage;

public final class ChatStack {
   private static String lastText;
   private static String lastShown;
   private static int count;

   public static Component stack(Component message, Object chat) {
      if (message != null && ModConfig.get().chatStack && AccessControl.isAllowed()) {
         String text = message.getString();
         if (text.isBlank()) {
            return message;
         } else {
            ChatComponentAccessor acc = (ChatComponentAccessor)chat;
            List<GuiMessage> all = acc.astra$allMessages();
            if (text.equals(lastText) && !all.isEmpty() && all.get(0).content().getString().equals(lastShown)) {
               count++;
               all.remove(0);
               acc.astra$refreshTrimmedMessages();
               Component out = message.copy().append(Component.literal(" ×" + count).withStyle(ChatFormatting.GRAY));
               lastShown = out.getString();
               return out;
            } else {
               lastText = text;
               lastShown = text;
               count = 1;
               return message;
            }
         }
      } else {
         lastText = null;
         return message;
      }
   }

   private ChatStack() {
   }
}
