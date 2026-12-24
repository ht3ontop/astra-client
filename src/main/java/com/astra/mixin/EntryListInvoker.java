package com.astra.mixin;

import java.util.Collection;
import net.minecraft.client.gui.components.AbstractSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Swaps all rows of a list at once (key binds search). */
@Mixin(AbstractSelectionList.class)
public interface EntryListInvoker {
   @Invoker("replaceEntries")
   void astra$replaceEntries(Collection<?> entries);

   /** The row under the mouse (pack folders: which pack is dragged). */
   @Invoker("getEntryAtPosition")
   AbstractSelectionList.Entry<?> astra$entryAt(double x, double y);
}
