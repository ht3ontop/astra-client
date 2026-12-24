package com.astra.mixin;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Key binds screen search: what a row binds (its name and key). */
@Mixin(KeyBindsList.KeyEntry.class)
public interface KeyEntryAccess {
   @Accessor("key")
   KeyMapping astra$key();

   @Accessor("name")
   Component astra$name();
}
