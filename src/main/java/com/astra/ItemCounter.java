package com.astra;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Item Counter: how many of each listed item you carry, as icon + number on the HUD (moveable in the HUD editor). */
public final class ItemCounter {
   private static final List<ItemStack> ICONS = new ArrayList<>();
   private static final List<Item> ITEMS = new ArrayList<>();
   private static int[] counts = new int[0];
   private static String[] labels = new String[0];
   private static int sourceHash = -1;
   private static int sourceSize = -1;

   private ItemCounter() {
   }

   /** The item for an id like minecraft:golden_apple, or null. */
   public static Item item(String id) {
      Identifier key = Identifier.tryParse(id);
      return key == null ? null : BuiltInRegistries.ITEM.getOptional(key).orElse(null);
   }

   public static void toggle(String id) {
      if (!Effects.itemCounterItems.remove(id)) {
         Effects.itemCounterItems.add(id);
      }

      Effects.save();
   }

   private static void rebuild() {
      int h = Effects.itemCounterItems.hashCode();
      if (h == sourceHash && Effects.itemCounterItems.size() == sourceSize) {
         return;
      }

      sourceHash = h;
      sourceSize = Effects.itemCounterItems.size();
      ICONS.clear();
      ITEMS.clear();
      for (String id : Effects.itemCounterItems) {
         Item it = item(id);
         if (it != null) {
            ITEMS.add(it);
            ICONS.add(new ItemStack(it));
         }
      }

      counts = new int[ITEMS.size()];
      labels = new String[ITEMS.size()];
      java.util.Arrays.fill(counts, -1);
   }

   public static void render(GuiGraphics ctx, Minecraft mc) {
      rebuild();
      var font = mc.font;
      int n = ITEMS.size();
      boolean editor = mc.screen instanceof com.astra.gui.HudEditorScreen;
      if (mc.player == null || mc.options.hideGui) {
         return;
      }

      if (n == 0) {
         if (editor) {
            int[] at = HudLayout.place("itemcounter", ctx, 96, 18, 4, 40);
            ctx.fill(at[0], at[1], at[0] + 96, at[1] + 18, 0x70000000);
            ctx.drawString(font, "Item Counter: no items", at[0] + 4, at[1] + 5, 0xFFAAAAAA, false);
         }

         return;
      }

      Inventory inv = mc.player.getInventory();
      int size = inv.getContainerSize();
      int widest = 0;
      for (int i = 0; i < n; i++) {
         Item it = ITEMS.get(i);
         int c = 0;
         for (int s = 0; s < size; s++) {
            ItemStack st = inv.getItem(s);
            if (!st.isEmpty() && st.getItem() == it) {
               c += st.getCount();
            }
         }

         if (c != counts[i] || labels[i] == null) {
            counts[i] = c;
            labels[i] = Integer.toString(c);
         }

         widest = Math.max(widest, font.width(labels[i]));
      }

      int w = 22 + widest + 6;
      int h = n * 18 + 2;
      int[] at = HudLayout.place("itemcounter", ctx, w, h, 4, 40);
      int x = at[0];
      int y = at[1];
      if (Effects.itemCounterBg) {
         ctx.fill(x, y, x + w, y + h, 0x70000000);
      }

      for (int i = 0; i < n; i++) {
         int ry = y + 1 + i * 18;
         ctx.renderItem(ICONS.get(i), x + 3, ry + 1);
         int col = counts[i] == 0 ? 0xFFFF6B6B : 0xFFFFFFFF;
         ctx.drawString(font, labels[i], x + 22, ry + 5, col, true);
      }
   }
}
