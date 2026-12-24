package com.astra.mixin;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Item Highlighter: the borders on the hotbar too. */
@Mixin(Gui.class)
public abstract class ItemHighlightHotbarMixin {
   @Inject(method = "renderSlot", at = @At("HEAD"))
   private void astra$border(GuiGraphics ctx, int x, int y, DeltaTracker delta, Player player, ItemStack stack, int seed, CallbackInfo ci) {
      com.astra.SlotColours.draw(ctx, stack, x, y, true);
      if (com.astra.Effects.itemHighlightHotbar) {
         com.astra.ItemHighlighter.draw(ctx, stack, x, y);
         com.astra.ItemHighlighter.drawListed(ctx, stack, x, y);
      }
   }
}
