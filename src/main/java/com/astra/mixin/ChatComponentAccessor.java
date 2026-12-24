package com.astra.mixin;

import java.util.List;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Chat Tools: the lines on screen (right-click copies one) and re-filtering for the search. */
@Mixin(ChatComponent.class)
public interface ChatComponentAccessor {
   @Accessor("allMessages")
   List<GuiMessage> astra$allMessages();

   @Accessor("trimmedMessages")
   List<GuiMessage.Line> astra$trimmedMessages();

   @Accessor("chatScrollbarPos")
   int astra$scrollPos();

   @Invoker("refreshTrimmedMessages")
   void astra$refresh();

   @Invoker("getScale")
   double astra$scale();

   @Invoker("getLineHeight")
   int astra$lineHeight();
}
