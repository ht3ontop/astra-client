package com.astra;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;

/** Archive: styles you don't want to see in the list (right-click a card). Type "hidden" in the style search to see them again. */
public final class StyleArchive {
   private static Set<String> hidden;

   private StyleArchive() {
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("archived_styles.json");
   }

   private static Set<String> set() {
      if (hidden == null) {
         hidden = new LinkedHashSet<>();
         try {
            if (Files.isRegularFile(file())) {
               for (var e : JsonParser.parseString(Files.readString(file(), StandardCharsets.UTF_8)).getAsJsonArray()) {
                  hidden.add(e.getAsString());
               }
            }
         } catch (Exception e) {
            AstraClient.LOGGER.warn("Couldn't read the archived styles: {}", e.toString());
         }
      }
      return hidden;
   }

   private static String key(Category c, Variant v) {
      return c.name() + "|" + v.id;
   }

   public static boolean canArchive(Variant v) {
      return v != null && !v.isVanilla() && !(v instanceof Variant.RecolourVariant) && !(v instanceof Variant.GuiGradientVariant) && !(v instanceof Variant.SizeVariant);
   }

   public static boolean isArchived(Category c, Variant v) {
      return c != null && v != null && set().contains(key(c, v));
   }

   public static int count(Category c) {
      String p = c.name() + "|";
      return (int)set().stream().filter(k -> k.startsWith(p)).count();
   }

   /** Hides it, or shows it again. Returns true when it is hidden now. */
   public static boolean toggle(Category c, Variant v) {
      String k = key(c, v);
      boolean now = !set().remove(k);
      if (now) {
         set().add(k);
      }
      JsonArray a = new JsonArray();
      set().forEach(a::add);
      try {
         AtomicIo.writeString(file(), a.toString());
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't save the archived styles: {}", e.toString());
      }
      return now;
   }
}
