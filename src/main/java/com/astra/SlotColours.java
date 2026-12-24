package com.astra;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Highlighter: a coloured square behind important items (totems, pearls, crystals, crossbows with
 * Piercing / Multishot, maces with Breach / Density …) in inventories and, if switched on, the hotbar.
 * Colours are chosen per item in the module page. Saved in config/astra/highlighter.json.
 */
public final class SlotColours {
   public static final String[] NAMES = {"Piercing crossbow", "Multishot crossbow", "Breach mace", "Density mace", "Totem", "Elytra", "Firework rocket",
      "Ender pearl", "Golden apple", "XP bottle", "End crystal", "Obsidian", "Respawn anchor", "Glowstone"};
   private static final String[] IDS = {"piercing", "multishot", "breach", "density", "totem", "elytra", "rocket", "pearl", "gaps", "xp", "crystal", "obsidian", "anchor", "glowstone"};
   /** RGB per entry (the defaults of the Highlighter mod this replaces). */
   public static final int[] COLOURS = {0xFF0000, 0x00FF00, 0x00FFD9, 0x00AAFF, 0xFFD700, 0xDBDBDB, 0xF2E539, 0x13A889, 0xF7AC09, 0xAFE56A, 0xF2E375, 0x2D2B2B, 0x8F1AE5, 0xFFDD00};
   /** Per entry: highlighted at all (each item can be switched off, e.g. XP bottles). */
   public static final boolean[] ENABLED = new boolean[NAMES.length];

   static {
      java.util.Arrays.fill(ENABLED, true);
   }

   /** Also on the hotbar (off by default, like the mod). */
   public static boolean hotbar;
   private static boolean loaded;

   private SlotColours() {
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("highlighter.json");
   }

   public static synchronized void load() {
      if (loaded) {
         return;
      }

      loaded = true;
      try {
         if (Files.isRegularFile(file())) {
            JsonObject o = JsonParser.parseString(Files.readString(file(), StandardCharsets.UTF_8)).getAsJsonObject();
            hotbar = o.has("hotbar") && o.get("hotbar").getAsBoolean();
            for (int i = 0; i < IDS.length; i++) {
               if (o.has(IDS[i])) {
                  COLOURS[i] = o.get(IDS[i]).getAsInt() & 0xFFFFFF;
               }

               ENABLED[i] = !o.has(IDS[i] + "_on") || o.get(IDS[i] + "_on").getAsBoolean();
            }
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't read highlighter.json: {}", e.toString());
      }
   }

   public static synchronized void save() {
      try {
         JsonObject o = new JsonObject();
         o.addProperty("hotbar", hotbar);
         for (int i = 0; i < IDS.length; i++) {
            o.addProperty(IDS[i], COLOURS[i]);
            o.addProperty(IDS[i] + "_on", ENABLED[i]);
         }

         Files.createDirectories(file().getParent());
         AtomicIo.writeString(file(), o.toString(), StandardCharsets.UTF_8);
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't save highlighter.json: {}", e.toString());
      }
   }

   private static boolean has(ItemStack stack, String name) {
      var ench = stack.get(DataComponents.ENCHANTMENTS);
      if (ench == null) {
         return false;
      }

      for (var h : ench.keySet()) {
         if (h.unwrapKey().map(k -> k.identifier().getPath().equals(name)).orElse(false)) {
            return true;
         }
      }

      return false;
   }

   /** Index into COLOURS for this stack, -1 = nothing to highlight. */
   static int index(ItemStack stack) {
      Item t = stack.getItem();
      if (t == Items.CROSSBOW) {
         return has(stack, "multishot") ? 1 : has(stack, "piercing") ? 0 : -1;
      } else if (t == Items.MACE) {
         return has(stack, "breach") ? 2 : has(stack, "density") ? 3 : -1;
      } else if (t == Items.TOTEM_OF_UNDYING) {
         return 4;
      } else if (t == Items.ELYTRA) {
         return 5;
      } else if (t == Items.FIREWORK_ROCKET) {
         return 6;
      } else if (t == Items.ENDER_PEARL) {
         return 7;
      } else if (t == Items.GOLDEN_APPLE) {
         return 8;
      } else if (t == Items.EXPERIENCE_BOTTLE) {
         return 9;
      } else if (t == Items.END_CRYSTAL) {
         return 10;
      } else if (t == Items.OBSIDIAN) {
         return 11;
      } else if (t == Items.RESPAWN_ANCHOR) {
         return 12;
      } else if (t == Items.GLOWSTONE) {
         return 13;
      }

      return -1;
   }

   /** The square behind the item at x, y (called before the item is drawn). */
   public static void draw(GuiGraphics ctx, ItemStack stack, int x, int y, boolean hotbarSlot) {
      if (!Effects.slotHighlight || stack == null || stack.isEmpty() || Minecraft.getInstance().level == null) {
         return;
      }

      load();
      if (hotbarSlot && !hotbar) {
         return;
      }

      int i = index(stack);
      if (i >= 0 && ENABLED[i]) {
         ctx.fill(x, y, x + 16, y + 16, 0xFF000000 | COLOURS[i]);
      }
   }
}
