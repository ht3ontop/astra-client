package com.astra.mixin;

import com.astra.TooltipScroll;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tooltip Scroll: moves the tooltip by the scrolled amount. */
@Mixin(GuiGraphics.class)
public class TooltipScrollMixin {
   @Unique
   private boolean astra$pushed;

   @Inject(method = "renderTooltip", at = @At("HEAD"))
   private void astra$begin(Font font, List<ClientTooltipComponent> lines, int x, int y, ClientTooltipPositioner pos, Identifier bg, CallbackInfo ci) {
      float[] o = TooltipScroll.offset(lines);
      this.astra$pushed = o != null;
      if (o != null) {
         GuiGraphics self = (GuiGraphics)(Object)this;
         com.astra.compat.Gui.push(self);
         com.astra.compat.Gui.translate(self, o[0], o[1]);
      }
   }

   @Inject(method = "renderTooltip", at = @At("RETURN"))
   private void astra$end(Font font, List<ClientTooltipComponent> lines, int x, int y, ClientTooltipPositioner pos, Identifier bg, CallbackInfo ci) {
      if (this.astra$pushed) {
         com.astra.compat.Gui.pop((GuiGraphics)(Object)this);
         this.astra$pushed = false;
      }
   }
}
