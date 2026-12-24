package com.astra.mixin;

import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Live style changes: the GUI keeps item icons in a cache of its own; this empties it so they are drawn anew. */
@Mixin(GuiRenderer.class)
public interface GuiRendererInvoker {
   @Invoker("invalidateItemAtlas")
   void astra$clearItemIcons();
}
