package com.astra.mixin;

import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Key binds screen search: the list on the screen. */
@Mixin(KeyBindsScreen.class)
public interface KeybindListAccess {
   @Accessor("keyBindsList")
   KeyBindsList astra$list();
}
