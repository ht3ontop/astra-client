package com.astra;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;

/**
 * Simple Shulker Preview, its behaviour rebuilt (the mod is LGPL, no code taken): on a shulker box
 * icon a small copy of the first item inside (top right, 10/16 size) and a thin bar how full it is
 * (blue, red when full). A box named like an item id ("minecraft:diamond") shows that item.
 */
public final class ShulkerPreview {
   private static final float SCALE = 10.0F / 16.0F;
   private static final int BAR = 0xFF7087FF;
   private static final int BAR_FULL = 0xFFFF5454;
   private static boolean drawing;

   private ShulkerPreview() {
   }

   public static boolean on() {
      return Effects.shulkerPreview && !MiniMods.installed("simpleshulkerpreview");
   }

   /** Called before Minecraft draws a slot's count / durability (GuiGraphics.renderItemDecorations). */
   public static void draw(GuiGraphics ctx, ItemStack stack, int x, int y) {
      if (drawing || !on() || stack == null || stack.isEmpty() || !(stack.getItem() instanceof BlockItem bi) || !(bi.getBlock() instanceof ShulkerBoxBlock)) {
         return;
      }

      ItemContainerContents contents = stack.get(DataComponents.CONTAINER);
      if (contents == null) {
         return;
      }

      ItemStack shown = named(stack);
      float total = 0.0F;
      //#if MC >= 26.1
      //$$ for (ItemStack s : contents.nonEmptyItemCopyStream().toList()) {
      //#else
      for (ItemStack s : contents.nonEmptyItems()) {
      //#endif
         if (shown == null) {
            shown = s.copyWithCount(1);
         }

         total += s.getCount() / (float)Math.max(1, s.getMaxStackSize()) * 64.0F;
      }

      drawing = true;
      try {
         if (shown != null && !shown.isEmpty()) {
            com.astra.compat.Gui.push(ctx);
            com.astra.compat.Gui.translate(ctx, x + 12 - 8 * SCALE, y + 4 - 8 * SCALE);
            com.astra.compat.Gui.scale(ctx, SCALE, SCALE);
            ctx.renderItem(shown, 0, 0);
            com.astra.compat.Gui.pop(ctx);
         }

         if (Effects.shulkerPreviewBar && total > 0.0F) {
            float fill = Math.min(1.0F, total / (27.0F * 64.0F));
            int len = Math.max(1, Math.round(13 * fill));
            ctx.fill(x + 2, y + 13, x + 2 + 13, y + 15, 0xFF000000);
            ctx.fill(x + 2, y + 13, x + 2 + len, y + 14, fill >= 1.0F ? BAR_FULL : BAR);
         }
      } finally {
         drawing = false;
      }
   }

   /** A box called like an item id shows that item instead. */
   private static ItemStack named(ItemStack stack) {
      Component name = stack.get(DataComponents.CUSTOM_NAME);
      if (name == null) {
         return null;
      }

      Identifier id = Identifier.tryParse(name.getString().trim().toLowerCase(java.util.Locale.ROOT));
      if (id == null) {
         return null;
      }

      Item item = BuiltInRegistries.ITEM.getOptional(id).orElse(null);
      return item == null || item == net.minecraft.world.item.Items.AIR ? null : new ItemStack(item);
   }
}
