package com.astra.gametest;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Game test: shows one item's real tooltip in the middle of the screen (AppleSkin's food image). */
final class TooltipTestScreen extends Screen {
   private final ItemStack stack;

   TooltipTestScreen(ItemStack stack) {
      super(Component.literal("Tooltip test"));
      this.stack = stack;
   }

   @Override
   public void render(GuiGraphics ctx, int mx, int my, float delta) {
      super.render(ctx, mx, my, delta);
      ctx.setTooltipForNextFrame(this.font, this.stack, this.width / 2 - 40, this.height / 2 - 20);
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
