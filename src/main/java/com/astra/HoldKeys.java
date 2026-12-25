package com.astra;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * Keys that modules use while you hold them (they used to be fixed): Shulker Box Tooltip (Shift / Alt / Ctrl),
 * Inventory Tools and Drop Guard (Alt + click), the food tooltip and Tooltip Scroll (Shift). Each is a normal key
 * mapping (saved in options.txt, also under Controls › Astra Module Keys) and is set on the module's page. The
 * defaults are the old keys, so nothing changes for players who never touch them.
 *
 * A Shift, Ctrl or Alt key also counts with its other side (Left Ctrl = either Ctrl), like the fixed keys did.
 */
public final class HoldKeys {
   public static KeyMapping shulkerContents;
   public static KeyMapping shulkerEverySlot;
   public static KeyMapping shulkerHold;
   public static KeyMapping invToolsLock;
   public static KeyMapping dropGuardLock;
   public static KeyMapping foodTooltip;
   public static KeyMapping tooltipSideways;
   private static final List<KeyMapping> ALL = new ArrayList<>();

   private HoldKeys() {
   }

   /** At client start (key mappings can only be added then). */
   public static void register() {
      if (!ALL.isEmpty()) {
         return;
      }

      KeyMapping.Category cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("astra", "module_keys"));
      shulkerContents = add("key.astra.hold.shulker_contents", 340, cat);
      shulkerEverySlot = add("key.astra.hold.shulker_every_slot", 342, cat);
      shulkerHold = add("key.astra.hold.shulker_hold", 341, cat);
      invToolsLock = add("key.astra.hold.inv_tools_lock", 342, cat);
      dropGuardLock = add("key.astra.hold.drop_guard_lock", 342, cat);
      foodTooltip = add("key.astra.hold.food_tooltip", 340, cat);
      tooltipSideways = add("key.astra.hold.tooltip_sideways", 340, cat);
   }

   private static KeyMapping add(String name, int glfw, KeyMapping.Category cat) {
      KeyMapping k = KeyBindingHelper.registerKeyBinding(new KeyMapping(name, InputConstants.Type.KEYSYM, com.astra.compat.Keys.of(glfw), cat));
      ALL.add(k);
      return k;
   }

   /** Whether the key is held right now (also inside inventories, where key mappings aren't updated). Unbound = never. */
   public static boolean down(KeyMapping k) {
      if (k == null) {
         return false;
      }

      InputConstants.Key key = KeyBindingHelper.getBoundKeyOf(k);
      if (key == null || key.getType() != InputConstants.Type.KEYSYM || key.getValue() < 0) {
         return false;
      }

      int v = key.getValue();
      if (com.astra.compat.Keys.down(v)) {
         return true;
      }

      int other = mirror(v);
      return other >= 0 && com.astra.compat.Keys.down(other);
   }

   /** The other side of a Shift, Ctrl or Alt key, or -1. */
   private static int mirror(int v) {
      int[][] pairs = {{340, 344}, {341, 345}, {342, 346}};
      for (int[] p : pairs) {
         int a = com.astra.compat.Keys.of(p[0]);
         int b = com.astra.compat.Keys.of(p[1]);
         if (v == a) {
            return b;
         }

         if (v == b) {
            return a;
         }
      }

      return -1;
   }

   /** The key's name for texts ("Left Shift"), "none" when unbound. */
   public static String name(KeyMapping k) {
      return k == null || k.isUnbound() ? "none" : k.getTranslatedKeyMessage().getString();
   }

   /**
    * The other keys (Astra's and Minecraft's) on the same key, by name, for a warning; null when there are none.
    * A key still on its default isn't flagged (the defaults are the keys these features always had).
    */
   public static String clash(KeyMapping k) {
      if (k == null || k.isUnbound() || k.isDefault()) {
         return null;
      }

      List<String> names = new ArrayList<>();
      for (KeyMapping o : Minecraft.getInstance().options.keyMappings) {
         if (o != k && !o.isUnbound() && o.same(k)) {
            names.add(net.minecraft.network.chat.Component.translatable(o.getName()).getString());
         }
      }

      return names.isEmpty() ? null : String.join(", ", names);
   }
}
