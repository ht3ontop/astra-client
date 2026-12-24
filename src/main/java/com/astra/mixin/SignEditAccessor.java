package com.astra.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.world.level.block.entity.SignText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The sign editor's lines (what goes back to the server). */
@Mixin(AbstractSignEditScreen.class)
public interface SignEditAccessor {
   @Accessor("messages")
   String[] astra$messages();

   @Accessor("text")
   SignText astra$text();

   @Accessor("isFrontText")
   boolean astra$front();
}
