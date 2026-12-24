package com.astra.mixin;

import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The GUI renderer (LiveStyles empties its item icon cache). */
@Mixin(GameRenderer.class)
public interface GameRendererGuiAccessor {
   @Accessor("guiRenderer")
   GuiRenderer astra$guiRenderer();
}
