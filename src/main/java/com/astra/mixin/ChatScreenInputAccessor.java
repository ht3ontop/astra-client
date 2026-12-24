package com.astra.mixin;

import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The chat's text field (Command Keys checks whether the chat was just opened empty by a key). */
@Mixin(ChatScreen.class)
public interface ChatScreenInputAccessor {
   @Accessor("input")
   EditBox astra$input();
}
