package com.astra.studio;

import java.util.List;
import com.astra.studio.config.ModConfig;

public final class StyleArchive {
   public static boolean isArchived(StyleCatalog.Style style) {
      return style != null && ModConfig.get().archived.contains(style.packName());
   }

   public static void toggle(StyleCatalog.Style style) {
      if (style != null) {
         List<String> list = ModConfig.get().archived;
         if (!list.remove(style.packName())) {
            list.add(style.packName());
         }

         ModConfig.get().save();
      }
   }

   public static int count() {
      List<String> list = ModConfig.get().archived;
      if (list.isEmpty()) {
         return 0;
      } else {
         int n = 0;

         for (StyleCatalog.Style s : StyleCatalog.all()) {
            if (list.contains(s.packName()) && StudioClient.isAvailable(s)) {
               n++;
            }
         }

         return n;
      }
   }

   private StyleArchive() {
   }
}
