package com.astra;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Inventory Tools: a search box that dims every non-matching slot, slots you can lock, and the match count. */
public final class InvTools {
   private static final Map<Item, Boolean> CACHE = new HashMap<>();
   private static String query = "";
   private static String lowered = "";
   private static int found;
   public static EditBox box;

   private InvTools() {
   }

   public static boolean searchOn(Object screen) {
      return Effects.invTools && Effects.invToolsSearch && !(screen instanceof CreativeModeInventoryScreen);
   }

   /** The search box for a container screen (called from its init). */
   public static EditBox create(Font font, int x, int y) {
      EditBox b = new EditBox(font, x, y, 112, 14, Component.literal("Search"));
      b.setMaxLength(32);
      b.setHint(Component.literal("Search items..."));
      b.setValue(query);
      b.setResponder(s -> setQuery(s));
      box = b;
      return b;
   }

   public static void setQuery(String q) {
      query = q == null ? "" : q;
      lowered = query.trim().toLowerCase(Locale.ROOT);
      CACHE.clear();
   }

   public static boolean searching() {
      return !lowered.isEmpty();
   }

   public static boolean matches(ItemStack stack) {
      if (stack.isEmpty()) {
         return false;
      }

      if (stack.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME)) {
         return stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(lowered);
      }

      Item it = stack.getItem();
      Boolean b = CACHE.get(it);
      if (b == null) {
         b = stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(lowered) || DropGuard.id(it).contains(lowered);
         CACHE.put(it, b);
      }

      return b;
   }

   /** Counts the matching slots of the open screen (for the label next to the box). */
   public static void countFor(AbstractContainerScreen<?> screen) {
      int n = 0;
      if (searching()) {
         for (Slot s : screen.getMenu().slots) {
            if (s.isActive() && matches(s.getItem())) {
               n++;
            }
         }
      }

      found = n;
   }

   public static int found() {
      return found;
   }

   // --- locked slots ------------------------------------------------------------------------------------

   public static boolean lockedIndex(int containerSlot) {
      return Effects.invTools && Effects.invToolsLocks && Effects.invLockedSlots.contains(containerSlot);
   }

   public static boolean locked(Slot slot) {
      return slot != null && slot.container instanceof Inventory && lockedIndex(slot.getContainerSlot());
   }

   public static void toggle(Slot slot) {
      if (slot == null || !(slot.container instanceof Inventory)) {
         return;
      }

      Integer i = slot.getContainerSlot();
      if (!Effects.invLockedSlots.remove(i)) {
         Effects.invLockedSlots.add(i);
      }

      Effects.save();
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         mc.player.displayClientMessage(Component.literal("Inventory Tools: slot " + (Effects.invLockedSlots.contains(i) ? "locked" : "unlocked")), true);
      }
   }

   public static boolean altDown() {
      Minecraft mc = Minecraft.getInstance();
      return com.mojang.blaze3d.platform.InputConstants.isKeyDown(mc.getWindow(), 342) || com.mojang.blaze3d.platform.InputConstants.isKeyDown(mc.getWindow(), 346);
   }
}
