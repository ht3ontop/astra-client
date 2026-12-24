package com.astra;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Drop Guard: items you locked can't be thrown away with Q by accident. Dragging the item out of the
 * inventory (a click outside the window) still drops it, so it always stays possible on purpose.
 */
public final class DropGuard {
   private static long lastNotice;
   /** True while the hotbar is being drawn (the lock mixin reads it). */
   public static boolean inHotbar;

   private DropGuard() {
   }

   /** One config: the servers it belongs to (empty = any) and the items it locks. */
   public static final class Profile {
      public String name;
      public final java.util.List<String> items;
      public final java.util.List<String> servers;

      public Profile(String name) {
         this(name, new java.util.ArrayList<>(), new java.util.ArrayList<>());
      }

      Profile(String name, java.util.List<String> items, java.util.List<String> servers) {
         this.name = name;
         this.items = items;
         this.servers = servers;
      }

      boolean matches(String cur) {
         if (cur.isEmpty()) {
            return false;
         }

         for (String s : this.servers) {
            if (cur.contains(s.toLowerCase(java.util.Locale.ROOT))) {
               return true;
            }
         }

         return false;
      }
   }

   /** The default config (the original locked items and server list). */
   public static final Profile DEFAULT = new Profile("Default", Effects.dropGuardItems, Effects.dropGuardServers);

   public static java.util.List<Profile> all() {
      java.util.List<Profile> l = new java.util.ArrayList<>();
      l.add(DEFAULT);
      l.addAll(Effects.dropGuardProfiles);
      return l;
   }

   /** The server you're on (lower case), or "" in singleplayer. */
   public static String currentServer() {
      var s = net.minecraft.client.Minecraft.getInstance().getCurrentServer();
      return s == null || s.ip == null ? "" : s.ip.toLowerCase(java.util.Locale.ROOT);
   }

   /** The config that counts right now: a profile for this server, else the default (if it covers this server); null = none. */
   public static Profile current() {
      if (!Effects.dropGuard) {
         return null;
      }

      String cur = currentServer();
      for (Profile p : Effects.dropGuardProfiles) {
         if (p.matches(cur)) {
            return p;
         }
      }

      return DEFAULT.servers.isEmpty() || DEFAULT.matches(cur) ? DEFAULT : null;
   }

   public static boolean active() {
      return current() != null;
   }

   public static boolean isLockedIn(Profile p, String id) {
      return p.items.contains(id);
   }

   public static void toggleIn(Profile p, String id) {
      if (!p.items.remove(id)) {
         p.items.add(id);
      }

      Effects.save();
   }

   public static void toggleServerIn(Profile p, String ip) {
      ip = ip.trim().toLowerCase(java.util.Locale.ROOT);
      if (ip.isEmpty()) {
         return;
      }

      if (!p.servers.remove(ip)) {
         p.servers.add(ip);
      }

      Effects.save();
   }

   public static String id(Item item) {
      return BuiltInRegistries.ITEM.getKey(item).toString();
   }

   public static boolean isLocked(ItemStack stack) {
      Profile p = current();
      return p != null && !stack.isEmpty() && p.items.contains(id(stack.getItem()));
   }

   public static boolean isLockedId(String id) {
      return DEFAULT.items.contains(id);
   }

   public static void toggle(String id) {
      toggleIn(DEFAULT, id);
   }

   /**
    * Alt + left click on an inventory item: locks or unlocks it in the config that counts here (the default one when
    * no config covers this server). Only while Drop Guard is on, and not when Inventory Tools' slot locks own Alt + click.
    * True = the click was used.
    */
   public static boolean altClick(ItemStack stack) {
      if (!Effects.dropGuard || stack.isEmpty() || Effects.invTools && Effects.invToolsLocks) {
         return false;
      }

      Profile p = current();
      if (p == null) {
         p = DEFAULT;
      }

      String id = id(stack.getItem());
      toggleIn(p, id);
      var mc = net.minecraft.client.Minecraft.getInstance();
      if (mc.player != null) {
         boolean on = p.items.contains(id);
         mc.player.displayClientMessage(Component.literal("Drop Guard: " + stack.getHoverName().getString() + (on ? " locked" : " unlocked")), true);
      }

      return true;
   }

   /** Q (or Ctrl+Q) with this item in the hand: true = don't throw it. */
   public static boolean blocks(Player player, ItemStack stack) {
      if (!isLocked(stack)) {
         return false;
      }

      notice(player);
      return true;
   }

   /** Q over a slot of the open container screen. */
   public static boolean blocksSlot(Player player, int containerId, int slotId) {
      if (!active() || player == null || player.containerMenu == null || player.containerMenu.containerId != containerId
         || slotId < 0 || slotId >= player.containerMenu.slots.size()) {
         return false;
      }

      return blocks(player, player.containerMenu.slots.get(slotId).getItem());
   }

   /** A tiny padlock (steel shackle, brass body, keyhole), 5 x 7 pixels, no background; top left corner at x, y. */
   public static void drawLock(net.minecraft.client.gui.GuiGraphics ctx, int x, int y) {
      int steel = 0xFFD4D8E0;
      int steelDark = 0xFF8C919C;
      // shackle: an arch narrower than the body
      ctx.fill(x + 1, y, x + 4, y + 1, steel);
      ctx.fill(x + 1, y + 1, x + 2, y + 3, steel);
      ctx.fill(x + 3, y + 1, x + 4, y + 3, steelDark);
      // body: brass with a lighter top edge and a darker bottom / right edge
      ctx.fill(x, y + 3, x + 5, y + 7, 0xFFE3A82F);
      ctx.fill(x, y + 3, x + 5, y + 4, 0xFFF5CB5C);
      ctx.fill(x, y + 6, x + 5, y + 7, 0xFF9A6A14);
      ctx.fill(x + 4, y + 4, x + 5, y + 6, 0xFFB98220);
      // keyhole
      ctx.fill(x + 2, y + 4, x + 3, y + 6, 0xFF3A2400);
   }

   private static void notice(Player player) {
      long now = System.currentTimeMillis();
      if (now - lastNotice > 1500L) {
         lastNotice = now;
         player.displayClientMessage(Component.literal("Drop Guard: this item is locked - drag it out of your inventory to drop it"), true);
      }
   }

   /** The item for an id, or null. */
   public static Item item(String id) {
      Identifier key = Identifier.tryParse(id);
      return key == null ? null : BuiltInRegistries.ITEM.getOptional(key).orElse(null);
   }
}
