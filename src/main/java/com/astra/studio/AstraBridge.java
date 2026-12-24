package com.astra.studio;

import com.astra.AstraConfig;
import com.astra.Category;
import com.astra.ExternalPack;
import com.astra.PackBuilder;
import com.astra.Variant;
import com.astra.VariantRegistry;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;

/**
 * Puts Astra's own styles (the packs Astra knows) into the Studio styles menu: every pack becomes one card per
 * Studio category, its pictures come straight from the pack, and choosing one sets Astra's look and rebuilds Astra's pack.
 */
public final class AstraBridge {
   /** Studio category -> the Astra categories it stands for. */
   private static final Map<StyleCatalog.Category, List<Category>> MAP = new EnumMap<>(StyleCatalog.Category.class);
   private static final String MARK = "astra~";

   private static int builtFor = -1;
   private static Map<StyleCatalog.Category, List<StyleCatalog.Style>> styles = new EnumMap<>(StyleCatalog.Category.class);
   /** packName -> the pack behind it. */
   private static Map<String, ExternalPack> packs = new HashMap<>();
   /** packName -> Astra's variant id ("pack:<file>", "style:crimson", ...). */
   private static Map<String, String> variantIds = new HashMap<>();
   /** packName -> the Astra looks it stands for (for styles that are made by Astra, not read from a pack). */
   private static Map<String, List<Map.Entry<Category, Variant>>> made = new HashMap<>();
   /** Made styles already written to the preview folder in this session. */
   private static final java.util.Set<String> WRITTEN = java.util.concurrent.ConcurrentHashMap.newKeySet();

   static {
      map(StyleCatalog.Category.OBSIDIAN, Category.OBSIDIAN);
      map(StyleCatalog.Category.CRYSTAL, Category.END_CRYSTAL);
      map(StyleCatalog.Category.ANCHOR, Category.RESPAWN_ANCHOR);
      map(StyleCatalog.Category.GLOWSTONE, Category.GLOWSTONE);
      map(StyleCatalog.Category.SNOW, Category.SNOW);
      map(StyleCatalog.Category.STONE, Category.STONE);
      map(StyleCatalog.Category.DEEPSLATE, Category.DEEPSLATE);
      map(StyleCatalog.Category.TOTEM, Category.TOTEM);
      map(StyleCatalog.Category.PEARL, Category.ENDER_PEARL);
      map(StyleCatalog.Category.XPBOTTLE, Category.XP_BOTTLE);
      map(StyleCatalog.Category.GAPPLE, Category.GOLDEN_APPLE);
      map(StyleCatalog.Category.NETHERITE_SWORD, Category.NETHERITE_SWORD);
      map(StyleCatalog.Category.DIAMOND_SWORD, Category.DIAMOND_SWORD);
      map(StyleCatalog.Category.NETHERITE_AXE, Category.NETHERITE_AXE);
      map(StyleCatalog.Category.DIAMOND_AXE, Category.DIAMOND_AXE);
      map(StyleCatalog.Category.NETHERITE_PICKAXE, Category.NETHERITE_PICKAXE);
      map(StyleCatalog.Category.DIAMOND_PICKAXE, Category.DIAMOND_PICKAXE);
      map(StyleCatalog.Category.NETHERITE_SHOVEL, Category.NETHERITE_SHOVEL);
      map(StyleCatalog.Category.DIAMOND_SHOVEL, Category.DIAMOND_SHOVEL);
      map(StyleCatalog.Category.MACE, Category.MACE);
      map(StyleCatalog.Category.TRIDENT, Category.TRIDENT);
      map(StyleCatalog.Category.BOW, Category.BOW);
      map(StyleCatalog.Category.WINDCHARGE, Category.WIND_CHARGE);
      map(StyleCatalog.Category.COBWEB, Category.COBWEB);
      map(StyleCatalog.Category.BLOCKBREAK, Category.BLOCK_BREAKING);
      map(StyleCatalog.Category.FIRE, Category.FIRE);
      map(StyleCatalog.Category.NETHERITE_ARMOR, Category.NETHERITE_HELMET, Category.NETHERITE_CHESTPLATE, Category.NETHERITE_LEGGINGS, Category.NETHERITE_BOOTS);
      map(StyleCatalog.Category.DIAMOND_ARMOR, Category.DIAMOND_HELMET, Category.DIAMOND_CHESTPLATE, Category.DIAMOND_LEGGINGS, Category.DIAMOND_BOOTS);
      map(StyleCatalog.Category.ELYTRA, Category.ELYTRA);
      map(StyleCatalog.Category.GLINT, Category.GLINT);
      map(StyleCatalog.Category.SHIELD, Category.SHIELD);
      map(StyleCatalog.Category.INVENTORY, Category.GUI);
      map(StyleCatalog.Category.GUI, Category.BUTTONS);
      map(StyleCatalog.Category.HOTBAR, Category.HOTBAR);
      map(StyleCatalog.Category.HEARTS, Category.HEARTS);
      map(StyleCatalog.Category.HUNGER, Category.HUNGER);
      map(StyleCatalog.Category.CROSSHAIR, Category.CROSSHAIR);
      map(StyleCatalog.Category.FONT, Category.FONT);
      map(StyleCatalog.Category.ORE, Category.ORES);
      map(StyleCatalog.Category.PARTICLE, Category.PARTICLES);
      map(StyleCatalog.Category.ARROW, Category.ARROWS);
      map(StyleCatalog.Category.LIQUID, Category.WATER_LAVA);
      map(StyleCatalog.Category.POTION, Category.POTIONS);
      map(StyleCatalog.Category.TNT, Category.TNT, Category.TNT_MINECART);
      map(StyleCatalog.Category.LEVER, Category.LEVER);
   }

   private AstraBridge() {
   }

   private static void map(StyleCatalog.Category studio, Category... astra) {
      MAP.put(studio, List.of(astra));
   }

   public static boolean isAstra(String packName) {
      return packName != null && packName.contains("_" + MARK);
   }

   public static boolean isAstra(StyleCatalog.Style style) {
      return style != null && style.id().startsWith(MARK);
   }

   /** Astra's styles for one Studio category, in Astra's own order. */
   public static synchronized List<StyleCatalog.Style> styles(StyleCatalog.Category category) {
      refresh();
      return styles.getOrDefault(category, List.of());
   }

   public static Path root(String packName) {
      ExternalPack p;
      List<Map.Entry<Category, Variant>> looks;
      synchronized (AstraBridge.class) {
         refresh();
         p = packs.get(packName);
         looks = made.get(packName);
      }

      if (p != null) {
         return p.root();
      }

      return looks == null ? null : write(packName, looks);
   }

   private static Path previewDir() {
      return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("studio_previews");
   }

   /** Writes the pictures of a style Astra makes itself into a small pack folder, so the menu can show it like any pack. */
   private static Path write(String packName, List<Map.Entry<Category, Variant>> looks) {
      Path dir = previewDir().resolve(packName);
      if (WRITTEN.contains(packName)) {
         return dir;
      }

      synchronized (WRITTEN) {
         if (WRITTEN.contains(packName)) {
            return dir;
         }

         try {
            java.nio.file.Files.createDirectories(dir);
            java.nio.file.Files.writeString(dir.resolve("pack.mcmeta"), "{\"pack\":{\"pack_format\":75,\"description\":\"Astra\"}}");
            Path tex = dir.resolve("assets/minecraft/textures");
            for (Map.Entry<Category, Variant> e : looks) {
               for (Category.Target t : e.getKey().targets) {
                  if (t.region() != null) {
                     continue;
                  }

                  try (com.mojang.blaze3d.platform.NativeImage img = e.getValue().loadImage(t)) {
                     if (img == null) {
                        continue;
                     }

                     Path out = tex.resolve(t.path());
                     java.nio.file.Files.createDirectories(out.getParent());
                     img.writeToFile(out);
                  } catch (Exception ignored) {
                  }

                  try {
                     byte[] meta = e.getValue().loadMeta(t);
                     if (meta != null) {
                        java.nio.file.Files.write(tex.resolve(t.path() + ".mcmeta"), meta);
                     }
                  } catch (Exception ignored) {
                  }
               }

               for (String m : e.getKey().models) {
                  try {
                     byte[] b = e.getValue().loadModel(m);
                     if (b != null) {
                        Path out = dir.resolve("assets/minecraft").resolve(m);
                        java.nio.file.Files.createDirectories(out.getParent());
                        java.nio.file.Files.write(out, b);
                     }
                  } catch (Exception ignored) {
                  }
               }
            }
         } catch (Exception e) {
            return null;
         }

         WRITTEN.add(packName);
         return dir;
      }
   }

   private static void refresh() {
      int gen = VariantRegistry.generation();
      if (gen == builtFor && !styles.isEmpty()) {
         return;
      }

      Map<Category, List<Variant>> all;
      try {
         all = VariantRegistry.get();
      } catch (Exception e) {
         return;
      }

      Map<StyleCatalog.Category, List<StyleCatalog.Style>> out = new EnumMap<>(StyleCatalog.Category.class);
      Map<String, ExternalPack> outPacks = new HashMap<>();
      Map<String, String> outIds = new HashMap<>();
      Map<String, List<Map.Entry<Category, Variant>>> outMade = new HashMap<>();
      for (Map.Entry<StyleCatalog.Category, List<Category>> e : MAP.entrySet()) {
         Map<String, StyleCatalog.Style> seen = new LinkedHashMap<>();
         for (Category c : e.getValue()) {
            for (Variant v : all.getOrDefault(c, List.of())) {
               if (v.isVanilla() || Variant.VANILLA_ID.equals(v.id)) {
                  continue;
               }

               if (v instanceof Variant.PackVariant pv) {
                  if (pv.pack.root() == null) {
                     continue;
                  }

                  String id = MARK + slug(pv.pack.key);
                  StyleCatalog.Style s = new StyleCatalog.Style(e.getKey(), id, v.name);
                  if (seen.putIfAbsent(id, s) == null) {
                     outPacks.put(s.packName(), pv.pack);
                     outIds.put(s.packName(), v.id);
                  }
               } else {
                  String id = MARK + slug(v.id);
                  StyleCatalog.Style s = new StyleCatalog.Style(e.getKey(), id, v.name);
                  if (seen.putIfAbsent(id, s) == null) {
                     outIds.put(s.packName(), v.id);
                  }

                  outMade.computeIfAbsent(s.packName(), k -> new ArrayList<>()).add(Map.entry(c, v));
               }
            }
         }

         out.put(e.getKey(), List.copyOf(seen.values()));
      }

      styles = out;
      packs = outPacks;
      variantIds = outIds;
      made = outMade;
      WRITTEN.clear();
      builtFor = gen;
   }

   private static String slug(String key) {
      return key.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
   }

   /** The chosen Astra style in this category ("" if Astra shows the normal look there). */
   public static synchronized String activeIn(StyleCatalog.Category category) {
      refresh();
      List<Category> cats = MAP.get(category);
      if (cats == null) {
         return "";
      }

      for (Category c : cats) {
         String chosen = AstraConfig.get(c);
         for (Map.Entry<String, String> e : variantIds.entrySet()) {
            if (e.getValue().equals(chosen) && e.getKey().startsWith(category.id + "_" + MARK)) {
               return e.getKey();
            }
         }
      }

      return "";
   }

   public static boolean isActive(StyleCatalog.Style style) {
      return style.packName().equals(activeIn(style.category()));
   }

   /** Sets Astra's look for these categories (packName, or "" for the normal look) and rebuilds Astra's pack once. */
   public static synchronized void apply(Map<StyleCatalog.Category, String> choice) {
      refresh();
      boolean any = false;
      Map<Category, List<Variant>> all = VariantRegistry.get();
      for (Map.Entry<StyleCatalog.Category, String> e : choice.entrySet()) {
         List<Category> cats = MAP.get(e.getKey());
         if (cats == null) {
            continue;
         }

         String variant = e.getValue() == null || e.getValue().isEmpty() ? Variant.VANILLA_ID : variantIds.get(e.getValue());
         if (variant == null) {
            continue;
         }

         for (Category c : cats) {
            boolean has = variant.equals(Variant.VANILLA_ID) || VariantRegistry.find(all.getOrDefault(c, List.of()), variant) != null
               && VariantRegistry.find(all.getOrDefault(c, List.of()), variant).id.equals(variant);
            AstraConfig.select(c, has ? variant : Variant.VANILLA_ID);
            any = true;
         }
      }

      if (any) {
         Minecraft.getInstance().execute(() -> PackBuilder.applyAsync(
            AstraConfig.all(), VariantRegistry.get(), AstraConfig.toggles(), AstraConfig.shieldColor(), AstraConfig.disabledShieldColor(), AstraConfig.cobwebOpacity()
         ));
      }
   }

   /** Splits a selection: Astra's styles are applied here and taken out; the rest is returned for the normal pack switch. */
   public static Map<StyleCatalog.Category, String> applyAndRemove(Map<StyleCatalog.Category, String> selection) {
      Map<StyleCatalog.Category, String> astra = new EnumMap<>(StyleCatalog.Category.class);
      Map<StyleCatalog.Category, String> rest = new EnumMap<>(StyleCatalog.Category.class);
      for (Map.Entry<StyleCatalog.Category, String> e : selection.entrySet()) {
         String v = e.getValue();
         if (isAstra(v) || (v == null || v.isEmpty()) && !activeIn(e.getKey()).isEmpty()) {
            astra.put(e.getKey(), v == null ? "" : v);
         }

         rest.put(e.getKey(), isAstra(v) ? "" : v);
      }

      if (!astra.isEmpty()) {
         apply(astra);
      }

      return rest;
   }

   public static List<StyleCatalog.Category> mappedCategories() {
      return new ArrayList<>(MAP.keySet());
   }
}
