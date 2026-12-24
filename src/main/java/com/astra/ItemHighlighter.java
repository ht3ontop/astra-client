package com.astra;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.ItemStack;

/**
 * Item Highlighter (behaviour like the Item Borders mod, its code is not used): a thin border in the
 * item's rarity / name colour on inventory and hotbar slots, fading in from the bottom.
 */
public final class ItemHighlighter {
   private ItemHighlighter() {
   }

   public static boolean on() {
      return Effects.itemHighlight && Effects.itemHighlightRarity && !MiniMods.installed("itemborders");
   }

   private static final int[] LIST_COLOURS = {0xFFD25C, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF7AD9, 0xFFFFFF};

   /** Is this item on the user's list (and the list mode on)? */
   public static boolean listed(ItemStack stack) {
      if (!Effects.itemHighlight || !Effects.itemHighlightList || stack == null || stack.isEmpty() || Effects.itemHighlightItems.isEmpty()) {
         return false;
      }

      return set().contains(stack.getItem());
   }

   private static final java.util.Set<net.minecraft.world.item.Item> SET = new java.util.HashSet<>();
   private static int setHash = -1;

   /** The listed items as objects (rebuilt only when the list changes). */
   public static java.util.Set<net.minecraft.world.item.Item> set() {
      int h = Effects.itemHighlightItems.hashCode();
      if (h != setHash) {
         setHash = h;
         SET.clear();
         for (String id : Effects.itemHighlightItems) {
            net.minecraft.world.item.Item it = DropGuard.item(id);
            if (it != null) {
               SET.add(it);
            }
         }
      }

      return SET;
   }

   public static int listColour() {
      return LIST_COLOURS[Math.max(0, Math.min(LIST_COLOURS.length - 1, Effects.itemHighlightColour))];
   }

   public static void toggle(String id) {
      if (!Effects.itemHighlightItems.remove(id)) {
         Effects.itemHighlightItems.add(id);
      }

      Effects.save();
   }

   /** A pulsing frame and a soft tint on a listed item's slot (16x16 at x, y). */
   public static void drawListed(GuiGraphics ctx, ItemStack stack, int x, int y) {
      if (!listed(stack)) {
         return;
      }

      int rgb = listColour();
      float pulse = 0.75F + 0.25F * (float)Math.sin(System.currentTimeMillis() / 220.0);
      int a = (int)(0xFF * pulse);
      ctx.fill(x, y, x + 16, y + 16, 0x30 << 24 | rgb);
      int c = a << 24 | rgb;
      ctx.fill(x - 1, y - 1, x + 17, y, c);
      ctx.fill(x - 1, y + 16, x + 17, y + 17, c);
      ctx.fill(x - 1, y, x, y + 16, c);
      ctx.fill(x + 16, y, x + 17, y + 16, c);
   }

   /** The border colour of an item (RGB), or -1 for none. */
   static int colour(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return -1;
      }

      TextColor named = stack.getHoverName().getStyle().getColor();
      int rgb;
      if (named != null) {
         rgb = named.getValue();
      } else {
         ChatFormatting f = stack.getRarity().color();
         Integer c = com.astra.compat.Fmt.color(f);
         rgb = c == null ? 0xFFFFFF : c;
      }

      if ((rgb & 0xFFFFFF) == 0xFFFFFF && !Effects.itemHighlightCommon) {
         return -1;
      }

      return rgb & 0xFFFFFF;
   }

   /** A 16x16 slot at x, y. */
   public static void draw(GuiGraphics ctx, ItemStack stack, int x, int y) {
      if (!on()) {
         return;
      }

      int rgb = colour(stack);
      if (rgb < 0) {
         return;
      }

      int bottom = 0xEE;
      int top = Effects.itemHighlightFull ? 0xEE : 0x00;
      int cTop = top << 24 | rgb;
      int cBottom = bottom << 24 | rgb;
      // sides: gradient from the top colour to the bottom colour
      ctx.fillGradient(x, y + 1, x + 1, y + 15, cTop, cBottom);
      ctx.fillGradient(x + 15, y + 1, x + 16, y + 15, cTop, cBottom);
      ctx.fill(x, y + 15, x + 16, y + 16, cBottom);
      if (top > 0) {
         ctx.fill(x, y, x + 16, y + 1, cTop);
      }

      if (Effects.itemHighlightGlow) {
         int gTop = (top / 3) << 24 | rgb;
         int gBottom = (bottom / 3) << 24 | rgb;
         ctx.fillGradient(x + 1, y + 1, x + 2, y + 14, gTop, gBottom);
         ctx.fillGradient(x + 14, y + 1, x + 15, y + 14, gTop, gBottom);
         ctx.fill(x + 1, y + 14, x + 15, y + 15, gBottom);
      }
   }
}
