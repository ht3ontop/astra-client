package com.astra;

import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;

/**
 * An empty tooltip line that stands for a picture (AppleSkin's food icons, Shulker Box Tooltip's
 * preview): {@link com.astra.mixin.AppleSkinTooltipMixin} turns it into {@link #image()}.
 */
public interface TooltipImageLine {
   ClientTooltipComponent image();
}
