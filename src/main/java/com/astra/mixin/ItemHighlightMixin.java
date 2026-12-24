package com.astra.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Item Highlighter: the border under the item in every inventory / container slot. */
@Mixin(AbstractContainerScreen.class)
public abstract class ItemHighlightMixin {
   @Inject(method = "renderSlot(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/inventory/Slot;II)V", at = @At("HEAD"))
   private void astra$border(GuiGraphics ctx, Slot slot, int mx, int my, CallbackInfo ci) {
      com.astra.SlotColours.draw(ctx, slot.getItem(), slot.x, slot.y, false);
      com.astra.ItemHighlighter.draw(ctx, slot.getItem(), slot.x, slot.y);
      com.astra.ItemHighlighter.drawListed(ctx, slot.getItem(), slot.x, slot.y);
   }
}
