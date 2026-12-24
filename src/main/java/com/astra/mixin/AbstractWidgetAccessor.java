package com.astra.mixin;

import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The fade (title screen fade-in) of a widget, so the glass buttons fade with their text. */
@Mixin(AbstractWidget.class)
public interface AbstractWidgetAccessor {
   @Accessor("alpha")
   float astra$alpha();
}
