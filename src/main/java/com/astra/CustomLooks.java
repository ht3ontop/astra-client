package com.astra;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Looks › Add Item: any item that has no look page of its own. You pick it from a list of every item
 * (like Pixel Edit), it joins the Looks list, and its page offers that item's textures from your
 * resource packs (and the colour styles). Saved in config/astra_custom_looks.json; the pack is built
 * together with the other looks.
 */
public final class CustomLooks {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   /** item id ("minecraft:bow") -> picked look id ("vanilla" = none). In the order they were added. */
   private static final Map<String, String> PICKS = new LinkedHashMap<>();
   private static final Map<String, List<Variant>> VARIANTS = new ConcurrentHashMap<>();
   private static int variantsGeneration = -1;
   private static boolean loaded;
   /** The item whose page is open (null = the item list to add one). */
   public static volatile String opened;

   private CustomLooks() {
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra_custom_looks.json");
   }

   private static synchronized void load() {
      if (loaded) {
         return;
      }

      loaded = true;
      try {
         if (Files.isRegularFile(file())) {
            JsonObject root = JsonParser.parseString(Files.readString(file(), StandardCharsets.UTF_8)).getAsJsonObject();
            for (JsonElement e : root.getAsJsonArray("items")) {
               JsonObject o = e.getAsJsonObject();
               PICKS.put(o.get("id").getAsString(), o.has("look") ? o.get("look").getAsString() : Variant.VANILLA_ID);
            }
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't read the added item looks: {}", e.toString());
      }
   }

   private static synchronized void save() {
      JsonArray items = new JsonArray();
      PICKS.forEach((id, look) -> {
         JsonObject o = new JsonObject();
         o.addProperty("id", id);
         o.addProperty("look", look);
         items.add(o);
      });
      JsonObject root = new JsonObject();
      root.add("items", items);
      try {
         Files.createDirectories(file().getParent());
         com.astra.AtomicIo.writeString(file(), GSON.toJson(root), StandardCharsets.UTF_8);
      } catch (Exception e) {
         AstraClient.LOGGER.error("Couldn't save the added item looks", e);
      }
   }

   public static synchronized List<String> items() {
      load();
      return new ArrayList<>(PICKS.keySet());
   }

   public static synchronized Map<String, String> picks() {
      load();
      return new LinkedHashMap<>(PICKS);
   }

   public static synchronized void add(String itemId) {
      load();
      if (!PICKS.containsKey(itemId)) {
         PICKS.put(itemId, Variant.VANILLA_ID);
         save();
      }
   }

   public static synchronized void remove(String itemId) {
      load();
      if (PICKS.remove(itemId) != null) {
         save();
      }
   }

   public static synchronized String picked(String itemId) {
      load();
      return PICKS.getOrDefault(itemId, Variant.VANILLA_ID);
   }

   public static synchronized void select(String itemId, String look) {
      load();
      PICKS.put(itemId, look);
      save();
   }

   public static Item item(String itemId) {
      Identifier id = Identifier.tryParse(itemId);
      return id == null ? Items.AIR : BuiltInRegistries.ITEM.getValue(id);
   }

   public static String name(String itemId) {
      return new ItemStack(item(itemId)).getHoverName().getString();
   }

   /** Name of an added item's card in the Looks list (made unique next to the other looks). */
   public static String moduleName(String itemId, java.util.Set<String> taken) {
      String n = name(itemId);
      return taken.contains(n) ? n + " (item)" : n;
   }

   /** The textures an item's look changes: its item picture, or the block's when it is a block. */
   public static List<Category.Target> targets(String itemId) {
      String p = Identifier.tryParse(itemId) == null ? itemId : Identifier.tryParse(itemId).getPath();
      return List.of(
         new Category.Target("item/" + p + ".png", List.of("items/" + p + ".png"), null),
         new Category.Target("block/" + p + ".png", List.of("blocks/" + p + ".png"), null)
      );
   }

   /** Original, every pack that has this item's texture, then the colour styles. */
   public static List<Variant> variants(String itemId) {
      if (variantsGeneration != VariantRegistry.generation()) {
         VARIANTS.clear();
         variantsGeneration = VariantRegistry.generation();
      }

      return VARIANTS.computeIfAbsent(itemId, id -> {
         List<Variant> list = new ArrayList<>();
         list.add(new Variant.Vanilla("Original"));
         java.util.Set<String> seen = new java.util.HashSet<>();
         List<Category.Target> targets = targets(id);
         for (ExternalPack p : VariantRegistry.packs()) {
            Variant.PackVariant v = Variant.PackVariant.ofTargets(p, targets);
            if (v != null && seen.add(p.key)) {
               list.add(v);
            }
         }

         list.add(new Variant.RecolourVariant(10320895));
         for (Styles.Style s : Styles.ALL) {
            list.add(new Variant.StyleVariant(s));
         }

         return List.copyOf(list);
      });
   }

   /** Writes the picked looks into Astra's pack (called while it is built); how many files. */
   static int writeInto(Path textures) {
      int written = 0;
      for (Map.Entry<String, String> e : picks().entrySet()) {
         if (Variant.VANILLA_ID.equals(e.getValue())) {
            continue;
         }

         Variant v = VariantRegistry.find(variants(e.getKey()), e.getValue());
         if (v == null || v.isVanilla()) {
            continue;
         }

         for (Category.Target t : targets(e.getKey())) {
            try (com.mojang.blaze3d.platform.NativeImage img = v.loadImage(t)) {
               if (img == null) {
                  continue;
               }

               Path dest = textures.resolve(t.path());
               Files.createDirectories(dest.getParent());
               img.writeToFile(dest);
               byte[] meta = v.loadMeta(t);
               if (meta != null) {
                  com.astra.AtomicIo.write(dest.resolveSibling(dest.getFileName() + ".mcmeta"), meta);
               }

               written++;
            } catch (Exception ex) {
               AstraClient.LOGGER.warn("Couldn't write the look of {}: {}", e.getKey(), ex.toString());
            }
         }
      }

      return written;
   }

   /** Game test: start empty. */
   public static synchronized void resetForTest() {
      PICKS.clear();
      loaded = true;
      opened = null;
   }
}
