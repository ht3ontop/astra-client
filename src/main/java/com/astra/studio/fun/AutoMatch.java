package com.astra.studio.fun;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import com.astra.studio.StudioClient;
import com.astra.studio.StyleArchive;
import com.astra.studio.StyleCatalog;
import com.astra.studio.config.ModConfig;

public final class AutoMatch {
   public static List<StyleCatalog.Category> targets() {
      ModConfig c = ModConfig.get();
      List<StyleCatalog.Category> out = new ArrayList<>(List.of(StyleCatalog.Category.ANCHOR, StyleCatalog.Category.FIRE));
      if (c.autoMatchArmor) {
         out.addAll(List.of(StyleCatalog.Category.NETHERITE_ARMOR, StyleCatalog.Category.DIAMOND_ARMOR));
      }

      if (c.autoMatchExtras) {
         out.addAll(List.of(StyleCatalog.Category.OBSIDIAN, StyleCatalog.Category.GLOWSTONE, StyleCatalog.Category.TOTEM, StyleCatalog.Category.PEARL));
      }

      return out;
   }

   public static boolean active() {
      return ModConfig.get().autoMatchOn;
   }

   public static CompletableFuture<Map<StyleCatalog.Category, StyleCatalog.Style>> suggest(StyleCatalog.Style crystal) {
      List<StyleCatalog.Category> cats = targets();
      return CompletableFuture.supplyAsync(() -> compute(crystal, cats), StyleColors.WORKER);
   }

   private static Map<StyleCatalog.Category, StyleCatalog.Style> compute(StyleCatalog.Style crystal, List<StyleCatalog.Category> cats) {
      Map<StyleCatalog.Category, StyleCatalog.Style> out = new EnumMap<>(StyleCatalog.Category.class);
      int color = StyleColors.of(crystal);
      if (color == 0) {
         return out;
      } else {
         String base = baseId(crystal);

         for (StyleCatalog.Category cat : cats) {
            StyleCatalog.Style best = null;
            StyleCatalog.Style samePack = null;
            double bestD = Double.MAX_VALUE;
            double sameD = Double.MAX_VALUE;

            for (StyleCatalog.Style s : StyleCatalog.of(cat)) {
               if (StudioClient.isAvailable(s) && !StyleArchive.isArchived(s)) {
                  int sc = StyleColors.of(s);
                  if (sc != 0) {
                     double d = StyleColors.distance(sc, color);
                     if (d < bestD) {
                        bestD = d;
                        best = s;
                     }

                     if (base.equals(baseId(s))) {
                        samePack = s;
                        sameD = d;
                     }
                  }
               }
            }

            if (samePack != null && sameD <= bestD + 0.3) {
               best = samePack;
            }

            if (best != null) {
               out.put(cat, best);
            }
         }

         return out;
      }
   }

   static String baseId(StyleCatalog.Style s) {
      String name = s.packName();
      String id = s.category().id;
      if (name.startsWith("astra_" + id + "_")) {
         return "imp:" + name.substring(("astra_" + id + "_").length());
      } else {
         return name.startsWith(id + "_") ? name.substring(id.length() + 1) : name;
      }
   }

   private AutoMatch() {
   }
}
